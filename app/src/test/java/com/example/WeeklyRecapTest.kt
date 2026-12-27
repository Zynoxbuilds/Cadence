package com.example

import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.FocusSession
import com.example.data.SessionStatus
import com.example.domain.TimeOfDayWindow
import com.example.domain.WeeklyFocusArchetype
import com.example.domain.WeeklyRecapEngine
import com.example.domain.WillpowerDipEngine
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class WeeklyRecapTest {

    private fun session(
        dateKey: String,
        minutes: Long,
        subject: String = "Math",
        note: String = "",
        hourOfDay: Int = 10,
        status: String = SessionStatus.COMPLETED.name
    ): FocusSession {
        val cal = Calendar.getInstance(Locale.US).apply {
            val parts = dateKey.split("-").map { it.toInt() }
            set(parts[0], parts[1] - 1, parts[2], hourOfDay, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return FocusSession(
            id = "${dateKey}_${subject}_$minutes",
            subjectName = subject,
            actualMinutes = minutes,
            note = note,
            status = status,
            dateKey = dateKey,
            startedAt = Timestamp(cal.time)
        )
    }

    @Test
    fun emptyHistoryReturnsGracefulCurrentWeekSnapshot() {
        val archive = WeeklyRecapEngine.buildArchive(
            sessions = emptyList(),
            blockingEvents = emptyList(),
            todayKey = "2026-12-26",
            currentStreakDays = 0
        )

        assertEquals(1, archive.snapshots.size)
        val current = archive.currentSnapshot
        assertTrue(current.isCurrentWeek)
        assertFalse(current.hasActivity)
        assertEquals(0, current.totalMinutes)
        assertEquals(0, current.sessionCount)
        assertEquals(7, current.dailyBars.size)
        assertEquals(0, current.urgesResisted)
    }

    @Test
    fun archiveComputesWeekOverWeekDeltaPeakDaySubjectsAndZeroRisk() {
        val sessions = listOf(
            // Current week (Mon 2026-12-21 .. Sun 2026-12-27)
            session("2026-12-21", 30, "Math", hourOfDay = 9),
            session("2026-12-23", 60, "Math", hourOfDay = 10),
            session("2026-12-23", 25, "Writing", hourOfDay = 11),
            session("2026-12-25", 5, "Writing", note = "${WillpowerDipEngine.ZERO_RISK_NOTE_PREFIX} Short start", hourOfDay = 16),
            session("2026-12-25", 45, "Math", status = SessionStatus.CANCELLED.name), // excluded
            // Previous week (Mon 2026-12-14 .. Sun 2026-12-20)
            session("2026-12-16", 50, "Reading", hourOfDay = 20)
        )
        val events = listOf(
            BlockingEvent(id = "1", dateKey = "2026-12-22", eventType = BlockingEventType.BLOCKED.name),
            BlockingEvent(id = "2", dateKey = "2026-12-23", eventType = BlockingEventType.SHORTS_INTERCEPTED.name),
            BlockingEvent(id = "3", dateKey = "2026-12-24", eventType = BlockingEventType.LIMIT_REACHED.name),
            BlockingEvent(id = "4", dateKey = "2026-12-25", eventType = BlockingEventType.EXCEPTION_GRANTED.name) // excluded
        )

        val archive = WeeklyRecapEngine.buildArchive(
            sessions = sessions,
            blockingEvents = events,
            todayKey = "2026-12-26",
            currentStreakDays = 4
        )

        assertEquals(2, archive.snapshots.size)
        val current = archive.currentSnapshot
        assertEquals(120, current.totalMinutes)
        assertEquals(50, current.previousWeekMinutes)
        assertEquals(70, current.deltaMinutes)
        assertEquals(4, current.sessionCount)
        assertEquals(3, current.activeDays)
        assertEquals(1, current.zeroRiskCount)
        assertEquals(3, current.urgesResisted)
        assertEquals(4, current.streakSnapshotDays)

        assertNotNull(current.peakDay)
        assertEquals("2026-12-23", current.peakDay?.dateKey)
        assertEquals(85, current.peakDay?.minutes)

        assertEquals("Math", current.subjectBreakdown.first().subjectName)
        assertEquals(90, current.subjectBreakdown.first().minutes)
        assertEquals(TimeOfDayWindow.MORNING, current.dominantWindow)

        // Past week is preserved in archive order
        val previous = archive.snapshots[1]
        assertFalse(previous.isCurrentWeek)
        assertEquals("2026-12-14", previous.weekStartKey)
        assertEquals(50, previous.totalMinutes)
    }

    @Test
    fun classifyArchetypeRespectsPriorityRules() {
        // Sparse / early week stays neutral BUILDING_RHYTHM
        assertEquals(
            WeeklyFocusArchetype.BUILDING_RHYTHM,
            WeeklyRecapEngine.classifyArchetype(
                totalMinutes = 20, sessionCount = 2, activeDays = 2,
                averageMinutes = 10, zeroRiskCount = 1, urgesResisted = 0,
                dominantWindow = TimeOfDayWindow.AFTERNOON
            )
        )
        assertEquals(
            WeeklyFocusArchetype.GENTLE_STARTER,
            WeeklyRecapEngine.classifyArchetype(
                totalMinutes = 20, sessionCount = 2, activeDays = 2,
                averageMinutes = 10, zeroRiskCount = 2, urgesResisted = 0,
                dominantWindow = TimeOfDayWindow.AFTERNOON
            )
        )
        assertEquals(
            WeeklyFocusArchetype.STORM_NAVIGATOR,
            WeeklyRecapEngine.classifyArchetype(
                totalMinutes = 90, sessionCount = 3, activeDays = 3,
                averageMinutes = 30, zeroRiskCount = 0, urgesResisted = 5,
                dominantWindow = TimeOfDayWindow.MORNING
            )
        )
        assertEquals(
            WeeklyFocusArchetype.STEADY_BOTANIST,
            WeeklyRecapEngine.classifyArchetype(
                totalMinutes = 150, sessionCount = 6, activeDays = 6,
                averageMinutes = 25, zeroRiskCount = 0, urgesResisted = 1,
                dominantWindow = TimeOfDayWindow.EVENING
            )
        )
        assertEquals(
            WeeklyFocusArchetype.DAWN_ARCHITECT,
            WeeklyRecapEngine.classifyArchetype(
                totalMinutes = 90, sessionCount = 3, activeDays = 2,
                averageMinutes = 30, zeroRiskCount = 0, urgesResisted = 0,
                dominantWindow = TimeOfDayWindow.MORNING
            )
        )
        assertEquals(
            WeeklyFocusArchetype.NIGHT_SCHOLAR,
            WeeklyRecapEngine.classifyArchetype(
                totalMinutes = 75, sessionCount = 3, activeDays = 2,
                averageMinutes = 25, zeroRiskCount = 0, urgesResisted = 0,
                dominantWindow = TimeOfDayWindow.LATE_NIGHT
            )
        )
        assertEquals(
            WeeklyFocusArchetype.DEEP_DIVER,
            WeeklyRecapEngine.classifyArchetype(
                totalMinutes = 120, sessionCount = 3, activeDays = 2,
                averageMinutes = 40, zeroRiskCount = 0, urgesResisted = 0,
                dominantWindow = TimeOfDayWindow.AFTERNOON
            )
        )
    }
}
