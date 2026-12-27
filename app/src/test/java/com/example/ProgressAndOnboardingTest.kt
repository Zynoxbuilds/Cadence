package com.example

import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.LeaderboardEntry
import com.example.data.UserProfile
import com.example.domain.BotanicalStage
import com.example.domain.DisciplineRuleEngine
import com.example.domain.DistractionLeak
import com.example.domain.FocusArchetype
import com.example.domain.GamificationEngine
import com.example.domain.HardestWindow
import com.example.domain.LeagueEngine
import com.example.domain.LeagueTier
import com.example.domain.OnboardingInsightEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressAndOnboardingTest {

    @Test
    fun lifeYearsProjectionCalculatesHonestlyAndClampsReclaim() {
        val proj = OnboardingInsightEngine.calculateProjection(dailyScreenHours = 4.8f, dailyReclaimHours = 2.4f, horizonYears = 50)
        assertEquals(10.0f, proj.estimatedYearsLost, 0.1f)
        assertEquals(5.0f, proj.estimatedReclaimedYears, 0.1f)
        assertEquals(72, proj.hoursReclaimedPerMonth)

        val clamped = OnboardingInsightEngine.calculateProjection(dailyScreenHours = 2.0f, dailyReclaimHours = 9.0f, horizonYears = 50)
        assertEquals(2.0f, clamped.dailyReclaimHours, 0.01f)
        assertEquals(clamped.estimatedYearsLost, clamped.estimatedReclaimedYears, 0.01f)
    }

    @Test
    fun habitQuizDiagnosesAllArchetypesCorrectly() {
        assertEquals(FocusArchetype.REEL_DRIFTER, OnboardingInsightEngine.diagnose(DistractionLeak.SHORT_VIDEO, HardestWindow.MIDDAY))
        assertEquals(FocusArchetype.NIGHT_SCROLLER, OnboardingInsightEngine.diagnose(DistractionLeak.LATE_NIGHT, HardestWindow.MORNING))
        assertEquals(FocusArchetype.NIGHT_SCROLLER, OnboardingInsightEngine.diagnose(DistractionLeak.APP_SWITCHING, HardestWindow.EVENING))
        assertEquals(FocusArchetype.TAB_SWITCHER, OnboardingInsightEngine.diagnose(DistractionLeak.APP_SWITCHING, HardestWindow.MIDDAY))
        assertEquals(FocusArchetype.SLOW_STARTER, OnboardingInsightEngine.diagnose(DistractionLeak.PROCRASTINATION, HardestWindow.MORNING))
    }

    @Test
    fun botanicalStagesAndRankTitlesProgressCleanly() {
        assertEquals(BotanicalStage.SEED, BotanicalStage.stageForStreak(0))
        assertEquals(BotanicalStage.SPROUT, BotanicalStage.stageForStreak(3))
        assertEquals(BotanicalStage.SAPLING, BotanicalStage.stageForStreak(7))
        assertEquals(BotanicalStage.YOUNG_TREE, BotanicalStage.stageForStreak(14))
        assertEquals(BotanicalStage.BLOOMING_CANOPY, BotanicalStage.stageForStreak(30))
        assertEquals(BotanicalStage.ANCIENT_CEDAR, BotanicalStage.stageForStreak(60))
        assertEquals(0, BotanicalStage.daysRemainingToNext(75))

        assertEquals("Initiate", GamificationEngine.rankTitleForLevel(1))
        assertEquals("Scholar", GamificationEngine.rankTitleForLevel(6))
        assertEquals("Luminary", GamificationEngine.rankTitleForLevel(35))
        assertEquals(12, GamificationEngine.defaultAchievements.size)
    }

    @Test
    fun leagueEngineBuildsPodiumPromotionZoneAndRankGap() {
        val raw = listOf(
            LeaderboardEntry(uid = "u4", displayName = "Maya", focusMinutes = 120L, streakDays = 2L, sessionsCompleted = 4L),
            LeaderboardEntry(uid = "u1", displayName = "Aria", focusMinutes = 420L, streakDays = 10L, sessionsCompleted = 14L),
            LeaderboardEntry(uid = "u3", displayName = "Leo", focusMinutes = 260L, streakDays = 6L, sessionsCompleted = 8L),
            LeaderboardEntry(uid = "u2", displayName = "Sam", focusMinutes = 350L, streakDays = 8L, sessionsCompleted = 11L)
        )
        val board = LeagueEngine.buildBoard(raw, currentUid = "u4", isWeekly = true)

        assertEquals(3, board.podium.size)
        assertEquals(1, board.rest.size)
        assertEquals("u1", board.podium[0].entry.uid)
        assertTrue(board.podium[0].inPromotionZone)
        assertFalse(board.rest[0].inPromotionZone)
        assertEquals(LeagueTier.SPROUT, board.myTier)
        assertEquals(140L, board.minutesToNextRank)
        assertEquals("Leo", board.rankAheadName)
        assertEquals(LeagueTier.CANOPY, LeagueTier.tierForMinutes(420L))
    }

    @Test
    fun urgeResistedXpRespectsDailyHealthyCap() {
        val profile = UserProfile(xpTotal = 100L)
        val (fullXp, fullTotal) = GamificationEngine.computeUrgeResistedReward(profile, xpAlreadyEarnedToday = 80)
        assertEquals(15, fullXp)
        assertEquals(115L, fullTotal)

        val (partialXp, partialTotal) = GamificationEngine.computeUrgeResistedReward(
            profile,
            xpAlreadyEarnedToday = GamificationEngine.DAILY_HEALTHY_XP_CAP - 6
        )
        assertEquals(6, partialXp)
        assertEquals(106L, partialTotal)

        val (cappedXp, cappedTotal) = GamificationEngine.computeUrgeResistedReward(
            profile,
            xpAlreadyEarnedToday = GamificationEngine.DAILY_HEALTHY_XP_CAP
        )
        assertEquals(0, cappedXp)
        assertEquals(100L, cappedTotal)
    }

    @Test
    fun summarizeUrgesSeparatesResistedFeedsAndPasses() {
        val events = listOf(
            BlockingEvent(eventType = BlockingEventType.BLOCKED.name, dateKey = "2026-12-24"),
            BlockingEvent(eventType = BlockingEventType.SHORTS_INTERCEPTED.name, dateKey = "2026-12-24"),
            BlockingEvent(eventType = BlockingEventType.EXCEPTION_GRANTED.name, dateKey = "2026-12-24"),
            BlockingEvent(eventType = BlockingEventType.SHORTS_INTERCEPTED.name, dateKey = "2026-12-23")
        )
        val summary = DisciplineRuleEngine.summarizeUrges(events, todayKey = "2026-12-24")
        assertEquals(3, summary.totalResisted)
        assertEquals(2, summary.resistedToday)
        assertEquals(2, summary.shortFormResisted)
        assertEquals(1, summary.passesTotal)
        assertEquals(1, summary.passesToday)
        assertEquals(75, summary.resistRatePercent)

        val empty = DisciplineRuleEngine.summarizeUrges(emptyList(), todayKey = "2026-12-24")
        assertEquals(100, empty.resistRatePercent)
    }
}
