package com.example

import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.FocusSession
import com.example.data.SessionStatus
import com.example.domain.HardestWindow
import com.example.domain.WillpowerDipEngine
import com.example.domain.WillpowerDipSource
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class WillpowerDipTest {

    private fun timestampAtHour(hour: Int): Timestamp {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return Timestamp(cal.time)
    }

    @Test
    fun fallsBackToOnboardingProfileWhenHistoryIsSparse() {
        val insight = WillpowerDipEngine.detectDipWindow(
            sessions = emptyList(),
            blockingEvents = emptyList(),
            hardestWindow = HardestWindow.EVENING,
            useAutoWindow = true,
            nowHour = 21
        )
        assertEquals(WillpowerDipSource.PROFILE, insight.source)
        assertEquals(20, insight.startHour)
        assertEquals(22, insight.endHour)
        assertTrue(insight.isActiveNow)
    }

    @Test
    fun detectsPeakFrictionWindowFromCancelledSessionsAndBlocks() {
        val sessions = listOf(
            FocusSession(status = SessionStatus.CANCELLED.name, endedAt = timestampAtHour(15)),
            FocusSession(status = SessionStatus.CANCELLED.name, endedAt = timestampAtHour(16))
        )
        val events = listOf(
            BlockingEvent(eventType = BlockingEventType.BLOCKED.name, createdAt = timestampAtHour(16))
        )
        val insight = WillpowerDipEngine.detectDipWindow(
            sessions = sessions,
            blockingEvents = events,
            hardestWindow = HardestWindow.MORNING,
            useAutoWindow = true,
            nowHour = 15
        )
        assertEquals(WillpowerDipSource.HISTORY, insight.source)
        assertEquals(15, insight.startHour)
        assertEquals(17, insight.endHour)
        assertTrue(insight.isActiveNow)
        assertEquals(8, insight.frictionScore)
    }

    @Test
    fun customWindowOverridesHistoryDetection() {
        val insight = WillpowerDipEngine.detectDipWindow(
            sessions = listOf(FocusSession(status = SessionStatus.CANCELLED.name, endedAt = timestampAtHour(16))),
            blockingEvents = emptyList(),
            useAutoWindow = false,
            customHour = 19,
            nowHour = 18
        )
        assertEquals(WillpowerDipSource.CUSTOM, insight.source)
        assertEquals(19, insight.startHour)
        assertEquals(21, insight.endHour)
        assertFalse(insight.isActiveNow)
    }

    @Test
    fun suppressionRulesBlockDuplicateActiveOrRecentNudges() {
        assertTrue(
            WillpowerDipEngine.shouldSendQuietNudge(
                enabled = true,
                isTimerRunning = false,
                todayKey = "2026-12-26",
                lastNudgeDateKey = "2026-12-25",
                minutesSinceLastCompleted = 180
            )
        )
        assertFalse(
            WillpowerDipEngine.shouldSendQuietNudge(
                enabled = false,
                isTimerRunning = false,
                todayKey = "2026-12-26",
                lastNudgeDateKey = "",
                minutesSinceLastCompleted = null
            )
        )
        assertFalse(
            WillpowerDipEngine.shouldSendQuietNudge(
                enabled = true,
                isTimerRunning = true,
                todayKey = "2026-12-26",
                lastNudgeDateKey = "",
                minutesSinceLastCompleted = null
            )
        )
        assertFalse(
            WillpowerDipEngine.shouldSendQuietNudge(
                enabled = true,
                isTimerRunning = false,
                todayKey = "2026-12-26",
                lastNudgeDateKey = "2026-12-26",
                minutesSinceLastCompleted = null
            )
        )
        assertFalse(
            WillpowerDipEngine.shouldSendQuietNudge(
                enabled = true,
                isTimerRunning = false,
                todayKey = "2026-12-26",
                lastNudgeDateKey = "",
                minutesSinceLastCompleted = 45
            )
        )
    }

    @Test
    fun safeExitLogsPartialMinutesAndTagsNoteCleanly() {
        val zeroMin = WillpowerDipEngine.computeSafeExitOutcome(0)
        assertFalse(zeroMin.shouldLogPartial)
        assertTrue(zeroMin.streakPreserved)

        val partial = WillpowerDipEngine.computeSafeExitOutcome(4)
        assertTrue(partial.shouldLogPartial)
        assertEquals(4, partial.minutesToSave)
        assertTrue(partial.streakPreserved)

        val tagged = WillpowerDipEngine.tagZeroRiskNote("Biology review")
        assertTrue(WillpowerDipEngine.isZeroRiskSafeExit(tagged))
        assertEquals(tagged, WillpowerDipEngine.tagZeroRiskNote(tagged))
    }
}
