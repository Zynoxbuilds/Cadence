package com.example.domain

import com.example.core.DateUtils
import com.example.data.UserProfile

data class XpRewardResult(
    val grantedXp: Int,
    val capped: Boolean,
    val newTotalXp: Long,
    val newLevel: Long,
    val newStreak: Long,
    val newLongestStreak: Long,
    val freezesUsed: Long,
    val remainingFreezes: Long
)

enum class MedalCollection(val label: String) {
    RHYTHM("Rhythm & Streaks"),
    CRAFT("Deep Craft"),
    SHIELD("Mindful Shield")
}

enum class MedalMetal {
    BRONZE,
    SILVER,
    EMERALD_GOLD
}

data class AchievementSpec(
    val code: String,
    val title: String,
    val subtitle: String,
    val target: Int,
    val collection: MedalCollection = MedalCollection.RHYTHM,
    val metal: MedalMetal = MedalMetal.BRONZE
)

enum class BotanicalStage(
    val label: String,
    val subtitle: String,
    val minStreakDays: Int,
    val nextMilestoneDays: Int?
) {
    SEED("Dormant Seed", "Plant your first steady focus block", 0, 3),
    SPROUT("Tender Sprout", "Two green shoots pushing upward", 3, 7),
    SAPLING("Young Sapling", "Roots deepening through weekly rhythm", 7, 14),
    YOUNG_TREE("Steady Tree", "Branching outward with calm momentum", 14, 30),
    BLOOMING_CANOPY("Blooming Canopy", "Full foliage shaped by daily care", 30, 60),
    ANCIENT_CEDAR("Ancient Cedar", "An unshakeable habit built to last", 60, null);

    companion object {
        fun stageForStreak(streakDays: Int): BotanicalStage =
            entries.lastOrNull { streakDays >= it.minStreakDays } ?: SEED

        fun progressToNext(streakDays: Int): Float {
            val stage = stageForStreak(streakDays)
            val next = stage.nextMilestoneDays ?: return 1f
            val span = (next - stage.minStreakDays).coerceAtLeast(1)
            return ((streakDays - stage.minStreakDays).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        fun daysRemainingToNext(streakDays: Int): Int {
            val next = stageForStreak(streakDays).nextMilestoneDays ?: return 0
            return (next - streakDays).coerceAtLeast(0)
        }
    }
}

object GamificationEngine {
    const val MIN_QUALIFYING_FOCUS_MINUTES = 10
    const val DAILY_HEALTHY_XP_CAP = 320
    const val XP_PER_LEVEL = 250

    fun qualifiesForRewards(minutesFocused: Int): Boolean =
        minutesFocused >= MIN_QUALIFYING_FOCUS_MINUTES

    fun rawFocusXp(minutesFocused: Int): Int {
        if (!qualifiesForRewards(minutesFocused)) return 0
        return (minutesFocused.coerceIn(MIN_QUALIFYING_FOCUS_MINUTES, 90) * 1.2)
            .toInt()
            .coerceIn(12, 108)
    }

    val rankTitles = listOf(
        1 to "Initiate",
        3 to "Steady",
        6 to "Scholar",
        10 to "Deep Worker",
        15 to "Architect",
        22 to "Sage",
        30 to "Luminary"
    )

    val defaultAchievements = listOf(
        // Rhythm & Streaks
        AchievementSpec("FIRST_FOCUS", "First Focus Block", "Complete your very first session", 1, MedalCollection.RHYTHM, MedalMetal.BRONZE),
        AchievementSpec("STEADY_THREE", "3-Day Rhythm", "Build a 3-day focus streak", 3, MedalCollection.RHYTHM, MedalMetal.BRONZE),
        AchievementSpec("WEEK_CONSISTENCY", "Weekly Cadence", "Maintain a 7-day focus streak", 7, MedalCollection.RHYTHM, MedalMetal.SILVER),
        AchievementSpec("FORTNIGHT_ROOT", "14-Day Root", "Hold your streak for two full weeks", 14, MedalCollection.RHYTHM, MedalMetal.SILVER),
        AchievementSpec("MONTH_CANOPY", "30-Day Canopy", "Reach a 30-day blooming streak", 30, MedalCollection.RHYTHM, MedalMetal.EMERALD_GOLD),
        AchievementSpec("DAWN_STARTER", "Dawn Starter", "Finish a focus session before 9 AM", 1, MedalCollection.RHYTHM, MedalMetal.BRONZE),

        // Deep Craft
        AchievementSpec("FIRST_HOUR", "First Hour", "Accumulate 60 focused minutes", 60, MedalCollection.CRAFT, MedalMetal.BRONZE),
        AchievementSpec("TEN_DEEP_HOURS", "Ten Deep Hours", "Accumulate 600 focused minutes", 600, MedalCollection.CRAFT, MedalMetal.SILVER),
        AchievementSpec("CENTURY_SCHOLAR", "Century Scholar", "Complete 100 focus sessions", 100, MedalCollection.CRAFT, MedalMetal.EMERALD_GOLD),
        AchievementSpec("PLANNER_BUILDER", "Planner Builder", "Complete 10 planned tasks", 10, MedalCollection.CRAFT, MedalMetal.SILVER),

        // Mindful Shield
        AchievementSpec("DISTRACTION_SHIELD", "Calm Shield", "Finish 5 Nudge or Strict sessions", 5, MedalCollection.SHIELD, MedalMetal.SILVER),
        AchievementSpec("CURIOUS_MIND", "Active Learner", "Save 3 AI study summaries or decks", 3, MedalCollection.SHIELD, MedalMetal.EMERALD_GOLD)
    )

    fun levelForXp(totalXp: Long): Long = (totalXp / XP_PER_LEVEL) + 1L

    fun rankTitleForLevel(level: Long): String =
        rankTitles.lastOrNull { level >= it.first }?.second ?: "Initiate"

    fun xpIntoCurrentLevel(totalXp: Long): Long = totalXp % XP_PER_LEVEL

    fun xpProgressFraction(totalXp: Long): Float =
        (xpIntoCurrentLevel(totalXp).toFloat() / XP_PER_LEVEL.toFloat()).coerceIn(0f, 1f)

    /**
     * Awards healthy XP with a daily soft cap so students are rewarded for
     * sustainable consistency instead of burnout marathon sessions.
     */
    fun computeFocusReward(
        profile: UserProfile,
        minutesFocused: Int,
        xpAlreadyEarnedToday: Int,
        todayKey: String = DateUtils.todayKey()
    ): XpRewardResult {
        if (!qualifiesForRewards(minutesFocused)) {
            return XpRewardResult(
                grantedXp = 0,
                capped = false,
                newTotalXp = profile.xpTotal,
                newLevel = levelForXp(profile.xpTotal),
                newStreak = profile.currentStreak,
                newLongestStreak = profile.longestStreak,
                freezesUsed = 0L,
                remainingFreezes = profile.streakFreezesAvailable
            )
        }
        val rawXp = rawFocusXp(minutesFocused)
        val remainingCap = (DAILY_HEALTHY_XP_CAP - xpAlreadyEarnedToday).coerceAtLeast(0)
        val granted = rawXp.coerceAtMost(remainingCap)
        val newTotal = profile.xpTotal + granted
        val newLevel = levelForXp(newTotal)

        val baseDate = DateUtils.parseDateKey(todayKey) ?: java.util.Date()
        val yesterdayKey = DateUtils.offsetDateKey(-1, baseDate)
        val twoDaysAgoKey = DateUtils.offsetDateKey(-2, baseDate)

        var newStreak = profile.currentStreak
        var freezesUsed = 0L
        var remainingFreezes = profile.streakFreezesAvailable

        when (profile.lastActiveDate) {
            todayKey -> Unit
            yesterdayKey -> newStreak += 1L
            twoDaysAgoKey -> {
                if (remainingFreezes > 0L && profile.currentStreak > 0L) {
                    remainingFreezes -= 1L
                    freezesUsed = 1L
                    newStreak += 1L
                } else {
                    newStreak = 1L
                }
            }
            else -> newStreak = 1L
        }

        val longest = maxOf(profile.longestStreak, newStreak)
        return XpRewardResult(
            grantedXp = granted,
            capped = granted < rawXp,
            newTotalXp = newTotal,
            newLevel = newLevel,
            newStreak = newStreak,
            newLongestStreak = longest,
            freezesUsed = freezesUsed,
            remainingFreezes = remainingFreezes
        )
    }

    fun computeTaskReward(
        profile: UserProfile,
        xpAlreadyEarnedToday: Int
    ): Pair<Int, Long> {
        val rawXp = 25
        val remainingCap = (DAILY_HEALTHY_XP_CAP - xpAlreadyEarnedToday).coerceAtLeast(0)
        val granted = rawXp.coerceAtMost(remainingCap)
        val newTotal = profile.xpTotal + granted
        return granted to newTotal
    }

    const val URGE_RESISTED_XP = 15

    /**
     * Awards calm positive-reinforcement XP when a user returns to focus after an
     * Urge Pause interception, bounded by the same healthy daily XP cap.
     */
    fun computeUrgeResistedReward(
        profile: UserProfile,
        xpAlreadyEarnedToday: Int
    ): Pair<Int, Long> {
        val remainingCap = (DAILY_HEALTHY_XP_CAP - xpAlreadyEarnedToday).coerceAtLeast(0)
        val granted = URGE_RESISTED_XP.coerceAtMost(remainingCap)
        val newTotal = profile.xpTotal + granted
        return granted to newTotal
    }
}
