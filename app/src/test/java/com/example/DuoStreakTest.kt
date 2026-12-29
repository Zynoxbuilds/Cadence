package com.example

import com.example.data.DuoPair
import com.example.data.ParticipantFocusStatus
import com.example.domain.DuoStreakEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DuoStreakTest {

    @Test
    fun generateAndValidateDuoCodeFormat() {
        repeat(20) {
            val code = DuoStreakEngine.generateDuoCode()
            assertEquals(6, code.length)
            assertTrue(DuoStreakEngine.isValidDuoCode(code))
            assertFalse(code.contains('0'))
            assertFalse(code.contains('O'))
            assertFalse(code.contains('1'))
            assertFalse(code.contains('I'))
        }
        assertEquals("AB23CD", DuoStreakEngine.normalizeDuoCode(" ab-23 cd! "))
        assertFalse(DuoStreakEngine.isValidDuoCode("AB12"))
    }

    @Test
    fun duoStreakGrowsOnlyWhenBothPartnersHit15MinutesSameDay() {
        val today = "2026-12-24"
        val yesterday = "2026-12-23"
        val initial = DuoPair(
            inviteCode = "K7M2P9",
            status = "ACTIVE",
            memberUids = listOf("u1", "u2"),
            hostUid = "u1",
            hostName = "Alice",
            guestUid = "u2",
            guestName = "Bob",
            dailyGoalMinutes = 15L,
            streakDays = 2L,
            longestStreak = 4L,
            lastBothMetDate = yesterday
        )

        // Alice focuses 15m alone -> streak does NOT increment yet
        val afterAlice = DuoStreakEngine.applyFocusContribution(initial, "u1", 15, today, yesterday)
        assertEquals(15L, afterAlice.newHostMinutes)
        assertEquals(0L, afterAlice.newGuestMinutes)
        assertEquals(2L, afterAlice.newStreakDays)
        assertFalse(afterAlice.justCompletedDuoDay)

        val pairWithAlice = initial.copy(
            hostTodayMinutes = afterAlice.newHostMinutes,
            hostLastDateKey = afterAlice.newHostDateKey,
            streakDays = afterAlice.newStreakDays,
            lastBothMetDate = afterAlice.newLastBothMetDate
        )

        // Bob focuses 10m -> still short of 15m
        val afterBobPartial = DuoStreakEngine.applyFocusContribution(pairWithAlice, "u2", 10, today, yesterday)
        assertEquals(10L, afterBobPartial.newGuestMinutes)
        assertEquals(2L, afterBobPartial.newStreakDays)
        assertFalse(afterBobPartial.justCompletedDuoDay)

        val pairWithBobPartial = pairWithAlice.copy(
            guestTodayMinutes = afterBobPartial.newGuestMinutes,
            guestLastDateKey = afterBobPartial.newGuestDateKey
        )

        // Bob adds 5m more (total 15m) -> BOTH met 15m -> streak grows to 3!
        val afterBobDone = DuoStreakEngine.applyFocusContribution(pairWithBobPartial, "u2", 5, today, yesterday)
        assertEquals(15L, afterBobDone.newGuestMinutes)
        assertEquals(3L, afterBobDone.newStreakDays)
        assertEquals(today, afterBobDone.newLastBothMetDate)
        assertTrue(afterBobDone.justCompletedDuoDay)

        // Second session same day is idempotent (no double increment)
        val pairDoneToday = pairWithBobPartial.copy(
            guestTodayMinutes = afterBobDone.newGuestMinutes,
            guestLastDateKey = afterBobDone.newGuestDateKey,
            streakDays = afterBobDone.newStreakDays,
            lastBothMetDate = afterBobDone.newLastBothMetDate
        )
        val afterExtra = DuoStreakEngine.applyFocusContribution(pairDoneToday, "u1", 25, today, yesterday)
        assertEquals(40L, afterExtra.newHostMinutes)
        assertEquals(3L, afterExtra.newStreakDays)
        assertFalse(afterExtra.justCompletedDuoDay)
    }

    @Test
    fun missedDayResetsEffectiveStreakGracefully() {
        val today = "2026-12-24"
        val yesterday = "2026-12-23"
        val stalePair = DuoPair(
            inviteCode = "Q4R8T2",
            status = "ACTIVE",
            memberUids = listOf("u1", "u2"),
            hostUid = "u1",
            hostName = "Alice",
            guestUid = "u2",
            guestName = "Bob",
            hostFocusStatus = ParticipantFocusStatus.FOCUSING.name,
            guestFocusStatus = ParticipantFocusStatus.BREAK.name,
            hostTodayMinutes = 30L,
            hostLastDateKey = "2026-12-20", // stale day
            guestTodayMinutes = 20L,
            guestLastDateKey = today,
            dailyGoalMinutes = 15L,
            streakDays = 7L,
            longestStreak = 7L,
            lastBothMetDate = "2026-12-20"
        )

        val progress = DuoStreakEngine.computeProgress(stalePair, "u1", today, yesterday)
        assertEquals(0, progress.myMinutesToday)
        assertEquals(20, progress.partnerMinutesToday)
        assertEquals(0, progress.effectiveStreakDays)
        assertEquals(7, progress.longestStreakDays)
        assertFalse(progress.bothGoalMet)
        assertEquals(ParticipantFocusStatus.BREAK, progress.partnerStatus)

        // When Alice hits 15m today, streak cleanly restarts at 1 (preserving longestStreak 7)
        val restarted = DuoStreakEngine.applyFocusContribution(stalePair, "u1", 15, today, yesterday)
        assertEquals(1L, restarted.newStreakDays)
        assertEquals(7L, restarted.newLongestStreak)
        assertTrue(restarted.justCompletedDuoDay)
    }

    @Test
    fun waveCooldownAndAgeFormattingWork() {
        val now = 10_000_000L
        assertTrue(DuoStreakEngine.canSendWave(0L, now))
        assertFalse(DuoStreakEngine.canSendWave(now - 3_000L, now))
        assertTrue(DuoStreakEngine.canSendWave(now - 10_000L, now))

        assertEquals("just now", DuoStreakEngine.formatWaveAge(now - 5_000L, now))
        assertEquals("2m ago", DuoStreakEngine.formatWaveAge(now - 125_000L, now))
        assertEquals("1h ago", DuoStreakEngine.formatWaveAge(now - 3_700_000L, now))
    }
}
