package com.example.domain

import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.FocusSession
import com.example.data.SessionStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class TimeOfDayWindow(
    val label: String,
    val hourHint: String
) {
    MORNING("Morning Light", "5 AM – 11 AM"),
    AFTERNOON("Midday Craft", "12 PM – 4 PM"),
    EVENING("Golden Hour", "5 PM – 9 PM"),
    LATE_NIGHT("Quiet Hours", "10 PM – 4 AM");

    companion object {
        fun forHour(hour: Int): TimeOfDayWindow = when (((hour % 24) + 24) % 24) {
            in 5..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..21 -> EVENING
            else -> LATE_NIGHT
        }
    }
}

enum class WeeklyFocusArchetype(
    val title: String,
    val eyebrow: String,
    val summary: String,
    val nextWeekNudge: String
) {
    DAWN_ARCHITECT(
        title = "Dawn Architect",
        eyebrow = "MORNING RHYTHM",
        summary = "You claimed the quietest hours before the noise started and built real momentum early.",
        nextWeekNudge = "Protect one 25m morning block before checking messages."
    ),
    DEEP_DIVER(
        title = "Deep-Work Diver",
        eyebrow = "SUSTAINED CRAFT",
        summary = "When you dropped in, you stayed under the surface long enough to finish meaningful work.",
        nextWeekNudge = "Pair your longest block with a calm 5-minute walk afterward."
    ),
    STEADY_BOTANIST(
        title = "Steady Botanist",
        eyebrow = "QUIET CONSISTENCY",
        summary = "You watered your focus almost every day, turning small calm blocks into lasting roots.",
        nextWeekNudge = "Keep the rhythm gentle—showing up matters more than chasing marathons."
    ),
    STORM_NAVIGATOR(
        title = "Storm Navigator",
        eyebrow = "STEADY WILLPOWER",
        summary = "Distractions knocked repeatedly this week, and you kept choosing to pause and return.",
        nextWeekNudge = "Use the Urge Pause whenever your hardest hour rolls around."
    ),
    GENTLE_STARTER(
        title = "Gentle Starter",
        eyebrow = "LOW-FRICTION WINS",
        summary = "Even on heavy days, you chose tiny Zero-Risk starts over giving up completely.",
        nextWeekNudge = "Stack one extra 5-minute sprout whenever energy feels thin."
    ),
    NIGHT_SCHOLAR(
        title = "Night Owl Scholar",
        eyebrow = "AFTER-HOURS FOCUS",
        summary = "You found stillness after dark and turned quiet late evenings into unhurried progress.",
        nextWeekNudge = "Close with a brief note so tomorrow starts light and clear."
    ),
    BUILDING_RHYTHM(
        title = "Building Rhythm",
        eyebrow = "EARLY MOMENTUM",
        summary = "Your weekly profile unlocks once you finish a few steady 10-minute focus sessions.",
        nextWeekNudge = "Complete 3 focused blocks of 10+ minutes to reveal your rhythm tag."
    )
}

data class DailyBarStat(
    val dateKey: String,
    val shortLabel: String,
    val dayFullLabel: String,
    val minutes: Int,
    val isPeak: Boolean
)

data class SubjectShareStat(
    val subjectName: String,
    val minutes: Int,
    val share: Float,
    val sessionCount: Int
)

data class WeeklyRecapSnapshot(
    val weekStartKey: String,
    val weekRangeLabel: String,
    val shortWeekLabel: String,
    val isCurrentWeek: Boolean,
    val totalMinutes: Int,
    val previousWeekMinutes: Int,
    val deltaMinutes: Int,
    val sessionCount: Int,
    val activeDays: Int,
    val averageSessionMinutes: Int,
    val peakDay: DailyBarStat?,
    val dailyBars: List<DailyBarStat>,
    val dominantWindow: TimeOfDayWindow?,
    val subjectBreakdown: List<SubjectShareStat>,
    val zeroRiskCount: Int,
    val urgesResisted: Int,
    val estimatedXp: Int,
    val streakSnapshotDays: Int,
    val specimen: WeeklySpecimen,
    val archetype: WeeklyFocusArchetype
) {
    val hasActivity: Boolean get() = sessionCount > 0 || totalMinutes > 0
}

data class WeeklyRecapArchive(
    val snapshots: List<WeeklyRecapSnapshot>,
    val currentWeekKey: String
) {
    val currentSnapshot: WeeklyRecapSnapshot
        get() = snapshots.firstOrNull { it.isCurrentWeek } ?: snapshots.first()

    fun snapshotFor(weekStartKey: String): WeeklyRecapSnapshot =
        snapshots.firstOrNull { it.weekStartKey == weekStartKey } ?: currentSnapshot
}

/**
 * Pure Kotlin analyzer transforming existing FocusSession logs, BlockingEvent logs,
 * and BotanicalGardenEngine output into rich Weekly Recap Wrapped stories.
 * Zero network or Firestore schema changes required.
 */
object WeeklyRecapEngine {
    private const val DATE_PATTERN = "yyyy-MM-dd"
    private const val MAX_ARCHIVE_WEEKS = 12

    fun buildArchive(
        sessions: List<FocusSession>,
        blockingEvents: List<BlockingEvent>,
        todayKey: String,
        currentStreakDays: Int,
        maxWeeks: Int = MAX_ARCHIVE_WEEKS
    ): WeeklyRecapArchive {
        val currentWeekStart = BotanicalGardenEngine.weekStartKeyFor(todayKey)
        val completedSessions = sessions.filter {
            it.status == SessionStatus.COMPLETED.name && it.dateKey.isNotBlank()
        }
        val sessionsByWeek = completedSessions.groupBy { BotanicalGardenEngine.weekStartKeyFor(it.dateKey) }
        val urgesByWeek = blockingEvents
            .filter { event ->
                event.dateKey.isNotBlank() && isResistedEvent(event.eventType)
            }
            .groupBy { BotanicalGardenEngine.weekStartKeyFor(it.dateKey) }

        val garden = BotanicalGardenEngine.buildGarden(
            sessions = sessions,
            todayKey = todayKey,
            maxShelfSpecimens = maxWeeks.coerceIn(1, 12)
        )
        val specimenByWeek = garden.specimens.associateBy { it.weekStartKey }

        // Keep current week always present, plus up to maxWeeks-1 recent weeks with sessions or urges.
        val allWeekStarts = (sessionsByWeek.keys + urgesByWeek.keys + currentWeekStart)
            .distinct()
            .sortedDescending()
            .take(maxWeeks.coerceIn(1, 12))

        val snapshots = allWeekStarts.map { weekStart ->
            val prevWeekStart = offsetDateKey(weekStart, -7)
            val weekSessions = sessionsByWeek[weekStart].orEmpty()
            val prevSessions = sessionsByWeek[prevWeekStart].orEmpty()
            val urgesResisted = urgesByWeek[weekStart].orEmpty().size
            val specimen = specimenByWeek[weekStart] ?: buildFallbackSpecimen(
                weekSessions = weekSessions,
                weekStart = weekStart,
                isCurrentWeek = weekStart == currentWeekStart
            )

            buildSnapshot(
                weekStartKey = weekStart,
                isCurrentWeek = weekStart == currentWeekStart,
                weekSessions = weekSessions,
                previousWeekMinutes = prevSessions.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) },
                urgesResisted = urgesResisted,
                streakSnapshotDays = currentStreakDays.coerceAtLeast(0),
                specimen = specimen
            )
        }

        return WeeklyRecapArchive(
            snapshots = snapshots,
            currentWeekKey = currentWeekStart
        )
    }

    internal fun buildSnapshot(
        weekStartKey: String,
        isCurrentWeek: Boolean,
        weekSessions: List<FocusSession>,
        previousWeekMinutes: Int,
        urgesResisted: Int,
        streakSnapshotDays: Int,
        specimen: WeeklySpecimen
    ): WeeklyRecapSnapshot {
        val totalMinutes = weekSessions.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) }
        val sessionCount = weekSessions.size
        val averageMinutes = if (sessionCount > 0) (totalMinutes.toFloat() / sessionCount).roundToInt() else 0
        val zeroRiskCount = weekSessions.count { WillpowerDipEngine.isZeroRiskSafeExit(it.note) }

        val minutesByDate = weekSessions
            .groupBy { it.dateKey }
            .mapValues { (_, list) -> list.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) } }
        val activeDays = minutesByDate.values.count { it > 0 }

        val weekKeys = (0..6).map { offsetDateKey(weekStartKey, it) }
        val maxDayMinutes = weekKeys.maxOfOrNull { minutesByDate[it] ?: 0 } ?: 0
        val peakDateKey = if (maxDayMinutes > 0) {
            weekKeys.firstOrNull { (minutesByDate[it] ?: 0) == maxDayMinutes }
        } else null

        val dailyBars = weekKeys.map { key ->
            val mins = minutesByDate[key] ?: 0
            DailyBarStat(
                dateKey = key,
                shortLabel = weekdayLetter(key),
                dayFullLabel = weekdayFullName(key),
                minutes = mins,
                isPeak = key == peakDateKey
            )
        }
        val peakDay = dailyBars.firstOrNull { it.isPeak }

        val subjectBreakdown = if (totalMinutes > 0) {
            weekSessions
                .groupBy { it.subjectName.trim().ifBlank { "Study" } }
                .entries
                .map { (name, list) ->
                    val mins = list.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) }
                    SubjectShareStat(
                        subjectName = name,
                        minutes = mins,
                        share = (mins.toFloat() / totalMinutes.toFloat()).coerceIn(0f, 1f),
                        sessionCount = list.size
                    )
                }
                .sortedWith(compareByDescending<SubjectShareStat> { it.minutes }.thenBy { it.subjectName.lowercase(Locale.US) })
        } else emptyList()

        val windowCounts = mutableMapOf<TimeOfDayWindow, Int>()
        weekSessions.forEach { session ->
            val ts = session.startedAt ?: session.endedAt
            val hour = ts?.toDate()?.let { date ->
                Calendar.getInstance().apply { time = date }.get(Calendar.HOUR_OF_DAY)
            }
            if (hour != null) {
                val window = TimeOfDayWindow.forHour(hour)
                windowCounts[window] = (windowCounts[window] ?: 0) + 1
            }
        }
        val dominantWindow = windowCounts.maxByOrNull { it.value }?.key

        // Daily-capped XP matching GamificationEngine.computeFocusReward (10+ min qualifying blocks only)
        val estimatedXp = weekSessions
            .groupBy { it.dateKey }
            .values
            .sumOf { daySessions ->
                val rawDay = daySessions.sumOf { s ->
                    GamificationEngine.rawFocusXp(s.actualMinutes.toInt())
                }
                rawDay.coerceAtMost(GamificationEngine.DAILY_HEALTHY_XP_CAP)
            }

        val qualifyingSessions = weekSessions.filter {
            GamificationEngine.qualifiesForRewards(it.actualMinutes.toInt())
        }
        val qualifyingMinutes = qualifyingSessions.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) }
        val qualifyingCount = qualifyingSessions.size
        val qualifyingAvg = if (qualifyingCount > 0) {
            (qualifyingMinutes.toFloat() / qualifyingCount).roundToInt()
        } else 0
        val qualifyingActiveDays = qualifyingSessions
            .map { it.dateKey }
            .distinct()
            .size

        val archetype = classifyArchetype(
            totalMinutes = qualifyingMinutes,
            sessionCount = qualifyingCount,
            activeDays = qualifyingActiveDays,
            averageMinutes = qualifyingAvg,
            zeroRiskCount = zeroRiskCount,
            urgesResisted = urgesResisted,
            dominantWindow = dominantWindow
        )

        val endKey = offsetDateKey(weekStartKey, 6)
        return WeeklyRecapSnapshot(
            weekStartKey = weekStartKey,
            weekRangeLabel = formatWeekRange(weekStartKey, endKey),
            shortWeekLabel = formatShortWeekPill(weekStartKey, isCurrentWeek),
            isCurrentWeek = isCurrentWeek,
            totalMinutes = totalMinutes,
            previousWeekMinutes = previousWeekMinutes,
            deltaMinutes = totalMinutes - previousWeekMinutes,
            sessionCount = sessionCount,
            activeDays = activeDays,
            averageSessionMinutes = averageMinutes,
            peakDay = peakDay,
            dailyBars = dailyBars,
            dominantWindow = dominantWindow,
            subjectBreakdown = subjectBreakdown,
            zeroRiskCount = zeroRiskCount,
            urgesResisted = urgesResisted,
            estimatedXp = estimatedXp,
            streakSnapshotDays = streakSnapshotDays,
            specimen = specimen,
            archetype = archetype
        )
    }

    internal fun classifyArchetype(
        totalMinutes: Int,
        sessionCount: Int,
        activeDays: Int,
        averageMinutes: Int,
        zeroRiskCount: Int,
        urgesResisted: Int,
        dominantWindow: TimeOfDayWindow?
    ): WeeklyFocusArchetype {
        // Require real qualifying focus effort before awarding any weekly personality tag.
        if (sessionCount < 2 && totalMinutes < 30) {
            return WeeklyFocusArchetype.BUILDING_RHYTHM
        }
        return when {
            urgesResisted >= 5 && totalMinutes >= 60 && sessionCount >= 2 ->
                WeeklyFocusArchetype.STORM_NAVIGATOR
            activeDays >= 4 && totalMinutes >= 60 ->
                WeeklyFocusArchetype.STEADY_BOTANIST
            averageMinutes >= 40 && sessionCount >= 3 ->
                WeeklyFocusArchetype.DEEP_DIVER
            dominantWindow == TimeOfDayWindow.MORNING && totalMinutes >= 60 && sessionCount >= 3 ->
                WeeklyFocusArchetype.DAWN_ARCHITECT
            dominantWindow == TimeOfDayWindow.LATE_NIGHT && totalMinutes >= 60 && sessionCount >= 3 ->
                WeeklyFocusArchetype.NIGHT_SCHOLAR
            zeroRiskCount >= 2 && totalMinutes >= 20 ->
                WeeklyFocusArchetype.GENTLE_STARTER
            sessionCount >= 2 && totalMinutes >= 30 ->
                WeeklyFocusArchetype.GENTLE_STARTER
            else ->
                WeeklyFocusArchetype.BUILDING_RHYTHM
        }
    }

    private fun isResistedEvent(eventType: String): Boolean = when (eventType) {
        BlockingEventType.BLOCKED.name,
        BlockingEventType.LIMIT_REACHED.name,
        BlockingEventType.SHORTS_INTERCEPTED.name -> true
        else -> false
    }

    private fun buildFallbackSpecimen(
        weekSessions: List<FocusSession>,
        weekStart: String,
        isCurrentWeek: Boolean
    ): WeeklySpecimen {
        val totalMins = weekSessions.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) }
        val zeroRisk = weekSessions.count { WillpowerDipEngine.isZeroRiskSafeExit(it.note) }
        val subject = weekSessions
            .groupBy { it.subjectName.trim().ifBlank { "Study" } }
            .maxByOrNull { (_, list) -> list.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) } }
            ?.key ?: "Study"
        val baseTier = SpecimenGrowthTier.forMinutes(totalMins)
        val tier = if (zeroRisk > 0 && baseTier == SpecimenGrowthTier.SEED) {
            SpecimenGrowthTier.SPROUT
        } else baseTier
        return WeeklySpecimen(
            weekStartKey = weekStart,
            weekLabel = formatShortWeekPill(weekStart, isCurrentWeek),
            dominantSubject = subject,
            species = BotanicalSpecies.forSubject(subject),
            growthTier = tier,
            totalMinutes = totalMins,
            sessionCount = weekSessions.size,
            zeroRiskCount = zeroRisk,
            isCurrentWeek = isCurrentWeek
        )
    }

    private fun offsetDateKey(dateKey: String, daysOffset: Int): String {
        val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val parsed = runCatching { sdf.parse(dateKey) }.getOrNull() ?: return dateKey
        val cal = Calendar.getInstance(Locale.US).apply {
            time = parsed
            add(Calendar.DAY_OF_MONTH, daysOffset)
        }
        return sdf.format(cal.time)
    }

    private fun weekdayLetter(dateKey: String): String {
        val parser = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val parsed = runCatching { parser.parse(dateKey) }.getOrNull() ?: return "?"
        return SimpleDateFormat("EEEEE", Locale.US).format(parsed)
    }

    private fun weekdayFullName(dateKey: String): String {
        val parser = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val parsed = runCatching { parser.parse(dateKey) }.getOrNull() ?: return dateKey
        return SimpleDateFormat("EEEE", Locale.US).format(parsed)
    }

    private fun formatWeekRange(startKey: String, endKey: String): String {
        val parser = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val s = runCatching { parser.parse(startKey) }.getOrNull() ?: return startKey
        val e = runCatching { parser.parse(endKey) }.getOrNull() ?: return startKey
        val startFmt = SimpleDateFormat("MMM d", Locale.US)
        val endFmt = SimpleDateFormat("MMM d", Locale.US)
        return "${startFmt.format(s)} – ${endFmt.format(e)}"
    }

    private fun formatShortWeekPill(weekStartKey: String, isCurrent: Boolean): String {
        if (isCurrent) return "This week"
        val parser = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val parsed = runCatching { parser.parse(weekStartKey) }.getOrNull() ?: return weekStartKey
        val fmt = SimpleDateFormat("MMM d", Locale.US)
        return "Wk of ${fmt.format(parsed)}"
    }
}
