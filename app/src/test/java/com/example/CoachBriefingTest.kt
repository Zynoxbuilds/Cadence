package com.example

import com.example.data.AiPlanItem
import com.example.data.FocusSession
import com.example.data.SessionStatus
import com.example.data.StudyTask
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.example.domain.CoachBriefingEngine
import com.example.domain.UrgesResistedSummary
import com.example.domain.WeeklyBriefing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CoachBriefingTest {

    @Test
    fun briefingCodecRoundTripsAndRejectsCorruptInput() {
        val sample = WeeklyBriefing(
            headline = "Steady mornings kept your rhythm alive",
            warmSummary = "You focused across four days and paused reels twice when it counted. Tomorrow looks lighter if we start with one focused block.",
            strongestWin = "2 urges resisted during evening study.",
            gentleFocusArea = "Two tasks stayed pending past mid-week.",
            suggestedFocusMinutes = 75,
            nextSteps = listOf("Start with a 25m warm-up", "Schedule Calculus before dinner"),
            recommendedBlocks = listOf(
                AiPlanItem(
                    title = "Calculus practice set",
                    subject = "Math",
                    estimatedMinutes = 40,
                    dayOffset = 1,
                    startMinutesOfDay = 1020,
                    rationale = "Matches your preferred study window"
                )
            ),
            generatedDateKey = "2026-12-24",
            generatedAtMs = 1766560000000L
        )
        val encoded = CoachBriefingEngine.encodeBriefing(sample)
        val decoded = CoachBriefingEngine.decodeBriefing(encoded)

        assertEquals(sample.headline, decoded?.headline)
        assertEquals(sample.strongestWin, decoded?.strongestWin)
        assertEquals(75, decoded?.suggestedFocusMinutes)
        assertEquals(2, decoded?.nextSteps?.size)
        assertEquals(1, decoded?.recommendedBlocks?.size)
        assertEquals("Calculus practice set", decoded?.recommendedBlocks?.first()?.title)

        assertNull(CoachBriefingEngine.decodeBriefing(""))
        assertNull(CoachBriefingEngine.decodeBriefing("not-json"))
        assertNull(CoachBriefingEngine.decodeBriefing("{\"headline\":\"Only headline\"}"))
    }

    @Test
    fun buildTelemetrySummaryIncludesRealSessionsTasksUrgesAndUsage() {
        val profile = UserProfile(
            academicLevel = "UNIVERSITY",
            dailyGoalMinutes = 90L,
            currentStreak = 5L,
            longestStreak = 9L,
            streakFreezesAvailable = 2L
        )
        val sessions = listOf(
            FocusSession(subjectName = "Biology", actualMinutes = 45L, dateKey = "2026-12-24", status = SessionStatus.COMPLETED.name),
            FocusSession(subjectName = "Biology", actualMinutes = 30L, dateKey = "2026-12-22", status = SessionStatus.COMPLETED.name),
            FocusSession(subjectName = "History", actualMinutes = 20L, dateKey = "2026-12-23", status = SessionStatus.CANCELLED.name)
        )
        val tasks = listOf(
            StudyTask(title = "Cell diagram", subjectName = "Biology", dueDate = "2026-12-26", status = TaskStatus.PENDING.name),
            StudyTask(title = "Chapter 3 quiz", subjectName = "History", status = TaskStatus.COMPLETED.name)
        )
        val urges = UrgesResistedSummary(
            totalResisted = 6,
            resistedToday = 2,
            passesTotal = 1,
            passesToday = 0,
            shortFormResisted = 4
        )

        val summary = CoachBriefingEngine.buildTelemetrySummary(
            profile = profile,
            sessions = sessions,
            tasks = tasks,
            urgeSummary = urges,
            usageGranted = true,
            usageTotalMinutes = 140,
            usageDistractionMinutes = 35,
            todayKey = "2026-12-24",
            last7Keys = setOf("2026-12-24", "2026-12-23", "2026-12-22")
        )

        assertTrue(summary.contains("Focus today: 45 min"))
        assertTrue(summary.contains("Focus last 7 days: 75 min across 2 sessions on 2/7 days"))
        assertTrue(summary.contains("Most studied subject: Biology"))
        assertTrue(summary.contains("Urges resisted via Shield: 2 today, 6 total (4 short-form feeds paused, 1 5-min passes taken)"))
        assertTrue(summary.contains("Screen time today: 140m total (35m in distracting apps)"))
    }

    @Test
    fun blockKeyNormalizesTitleCaseAndWhitespace() {
        val a = AiPlanItem("  Review Notes ", "Physics", 30, 1, 960, "Warm-up")
        val b = AiPlanItem("review notes", "Physics", 45, 1, 960, "Longer")
        assertEquals(CoachBriefingEngine.blockKey(a), CoachBriefingEngine.blockKey(b))
    }
}
