package com.example.domain

import com.example.core.DateUtils
import com.example.data.AiPlanItem
import com.example.data.FocusSession
import com.example.data.SessionStatus
import com.example.data.StudyTask
import com.example.data.TaskStatus
import com.example.data.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class WeeklyBriefing(
    val headline: String,
    val warmSummary: String,
    val strongestWin: String,
    val gentleFocusArea: String,
    val suggestedFocusMinutes: Int,
    val nextSteps: List<String>,
    val recommendedBlocks: List<AiPlanItem>,
    val generatedDateKey: String,
    val generatedAtMs: Long
)

object CoachBriefingEngine {

    fun blockKey(item: AiPlanItem): String =
        "${item.title.trim().lowercase(Locale.US)}|${item.dayOffset}|${item.startMinutesOfDay}"

    /**
     * Builds an honest, grounded summary of the student's real weekly telemetry
     * (including Shield Urges Resisted and optional UsageStats screen-time total)
     * for Kora Coach prompts and Weekly Briefing generation.
     */
    fun buildTelemetrySummary(
        profile: UserProfile?,
        sessions: List<FocusSession>,
        tasks: List<StudyTask>,
        urgeSummary: UrgesResistedSummary,
        usageGranted: Boolean = false,
        usageTotalMinutes: Int = 0,
        usageDistractionMinutes: Int = 0,
        todayKey: String = DateUtils.todayKey(),
        last7Keys: Set<String> = DateUtils.lastNDaysKeys(7).toSet()
    ): String {
        val completedSessions = sessions.filter { it.status == SessionStatus.COMPLETED.name }
        val minsToday = completedSessions.filter { it.dateKey == todayKey }.sumOf { it.actualMinutes }
        val recentSessions = completedSessions.filter { it.dateKey in last7Keys }
        val mins7d = recentSessions.sumOf { it.actualMinutes }
        val activeDays7d = recentSessions.map { it.dateKey }.distinct().size
        val topSubject = recentSessions
            .groupBy { it.subjectName.ifBlank { "General" } }
            .maxByOrNull { (_, list) -> list.sumOf { it.actualMinutes } }
            ?.key ?: "None yet"

        val pendingCount = tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.PENDING }
        val missedCount = tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.MISSED }
        val completedCount = tasks.count { TaskStatus.safeParse(it.status) == TaskStatus.COMPLETED }
        val nextDue = tasks
            .filter { TaskStatus.safeParse(it.status) == TaskStatus.PENDING && it.dueDate.isNotBlank() }
            .minByOrNull { it.dueDate }

        val dailyGoal = profile?.dailyGoalMinutes ?: 120L
        val screenLine = if (usageGranted) {
            "Screen time today: ${usageTotalMinutes}m total (${usageDistractionMinutes}m in distracting apps)"
        } else {
            "Screen time access: not enabled"
        }

        val upcomingLine = if (nextDue != null) {
            "Nearest deadline: ${nextDue.title} (${nextDue.subjectName.ifBlank { "General" }}, due ${nextDue.dueDate})"
        } else {
            "Nearest deadline: none set"
        }

        return """
            Academic level: ${profile?.academicLevel ?: "HIGH_SCHOOL"}
            Daily focus goal: ${dailyGoal} min
            Preferred study window: ${profile?.preferredStudyWindow ?: "FLEXIBLE"} (busy hours: ${profile?.schoolStartHour ?: 8}:00 to ${profile?.schoolEndHour ?: 15}:00)
            Focus today: ${minsToday} min
            Focus last 7 days: ${mins7d} min across ${recentSessions.size} sessions on ${activeDays7d}/7 days
            Most studied subject: $topSubject
            Current streak: ${profile?.currentStreak ?: 0} days (best: ${profile?.longestStreak ?: 0}, freezes left: ${profile?.streakFreezesAvailable ?: 0})
            Tasks: $pendingCount pending, $missedCount missed, $completedCount completed
            $upcomingLine
            Urges resisted via Shield: ${urgeSummary.resistedToday} today, ${urgeSummary.totalResisted} total (${urgeSummary.shortFormResisted} short-form feeds paused, ${urgeSummary.passesTotal} 5-min passes taken)
            $screenLine
        """.trimIndent()
    }

    fun encodeBriefing(briefing: WeeklyBriefing): String {
        val steps = JSONArray().apply {
            briefing.nextSteps.forEach { put(it) }
        }
        val blocks = JSONArray().apply {
            briefing.recommendedBlocks.forEach { b ->
                put(
                    JSONObject()
                        .put("title", b.title)
                        .put("subject", b.subject)
                        .put("estimatedMinutes", b.estimatedMinutes)
                        .put("dayOffset", b.dayOffset)
                        .put("startMinutesOfDay", b.startMinutesOfDay)
                        .put("rationale", b.rationale)
                )
            }
        }
        return JSONObject()
            .put("headline", briefing.headline)
            .put("warmSummary", briefing.warmSummary)
            .put("strongestWin", briefing.strongestWin)
            .put("gentleFocusArea", briefing.gentleFocusArea)
            .put("suggestedFocusMinutes", briefing.suggestedFocusMinutes)
            .put("nextSteps", steps)
            .put("recommendedBlocks", blocks)
            .put("generatedDateKey", briefing.generatedDateKey)
            .put("generatedAtMs", briefing.generatedAtMs)
            .toString()
    }

    fun decodeBriefing(raw: String, fallbackDateKey: String = DateUtils.todayKey()): WeeklyBriefing? {
        if (raw.isBlank()) return null
        return runCatching {
            val json = JSONObject(raw)
            val headline = json.optString("headline").trim()
            val warmSummary = json.optString("warmSummary").trim()
            if (headline.isEmpty() || warmSummary.isEmpty()) return null

            val stepsArr = json.optJSONArray("nextSteps")
            val steps = if (stepsArr != null) {
                (0 until stepsArr.length())
                    .map { stepsArr.optString(it).trim() }
                    .filter { it.isNotEmpty() }
            } else emptyList()

            val blocksArr = json.optJSONArray("recommendedBlocks")
            val blocks = if (blocksArr != null) {
                (0 until blocksArr.length()).mapNotNull { i ->
                    val o = blocksArr.optJSONObject(i) ?: return@mapNotNull null
                    val title = o.optString("title").trim().ifBlank { return@mapNotNull null }
                    AiPlanItem(
                        title = title,
                        subject = o.optString("subject").trim().ifBlank { "Focus" },
                        estimatedMinutes = o.optInt("estimatedMinutes", 30).coerceIn(15, 90),
                        dayOffset = o.optInt("dayOffset", 0).coerceIn(0, 6),
                        startMinutesOfDay = o.optInt("startMinutesOfDay", 1020).coerceIn(360, 1320),
                        rationale = o.optString("rationale").trim().ifBlank { "Balanced weekly step" }
                    )
                }
            } else emptyList()

            WeeklyBriefing(
                headline = headline,
                warmSummary = warmSummary,
                strongestWin = json.optString("strongestWin").trim(),
                gentleFocusArea = json.optString("gentleFocusArea").trim(),
                suggestedFocusMinutes = json.optInt("suggestedFocusMinutes", 60).coerceIn(15, 360),
                nextSteps = steps,
                recommendedBlocks = blocks,
                generatedDateKey = json.optString("generatedDateKey").ifBlank { fallbackDateKey },
                generatedAtMs = json.optLong("generatedAtMs", 0L)
            )
        }.getOrNull()
    }
}
