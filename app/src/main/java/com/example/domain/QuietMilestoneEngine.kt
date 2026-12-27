package com.example.domain

enum class MilestoneCategory(val priorityOrder: Int) {
    FIRST_SESSION(priorityOrder = 3),
    STREAK(priorityOrder = 2),
    TOTAL_HOURS(priorityOrder = 1)
}

enum class MilestoneAccent {
    EMERALD,
    GOLD,
    SLATE_BLUE
}

data class QuietMilestone(
    val id: String,
    val category: MilestoneCategory,
    val threshold: Int,
    val eyebrow: String,
    val heroValue: String,
    val heroUnit: String,
    val headline: String,
    val reflection: String,
    val shareCaption: String,
    val accent: MilestoneAccent
)

data class MilestoneMetrics(
    val completedSessions: Int,
    val streakDays: Int,
    val totalFocusedMinutes: Int
)

data class MilestoneEvaluationResult(
    val celebration: QuietMilestone?,
    val allNewlyUnlockedIds: Set<String>
)

/**
 * Pure Kotlin engine for Quiet Milestone Moments.
 * Recognizes first completed session, streak landmarks, and cumulative deep-focus hours.
 * Picks a single highest-significance celebration per session so users are never stacked with popups.
 */
object QuietMilestoneEngine {

    val catalog: List<QuietMilestone> = listOf(
        // First completed focus session
        QuietMilestone(
            id = "first_session",
            category = MilestoneCategory.FIRST_SESSION,
            threshold = 1,
            eyebrow = "FIRST STEP",
            heroValue = "1",
            heroUnit = "session",
            headline = "Your rhythm began",
            reflection = "Showing up once changes the slope of the whole day. One quiet block is all it takes to begin.",
            shareCaption = "Completed my first quiet focus session with Cadence.",
            accent = MilestoneAccent.EMERALD
        ),

        // Streak milestones (days)
        QuietMilestone(
            id = "streak_3d",
            category = MilestoneCategory.STREAK,
            threshold = 3,
            eyebrow = "3-DAY RHYTHM",
            heroValue = "3",
            heroUnit = "days",
            headline = "Three days in a row",
            reflection = "A spark is turning into a habit. Notice how returning feels a little lighter today.",
            shareCaption = "3 days of steady focus with Cadence.",
            accent = MilestoneAccent.EMERALD
        ),
        QuietMilestone(
            id = "streak_7d",
            category = MilestoneCategory.STREAK,
            threshold = 7,
            eyebrow = "7-DAY CADENCE",
            heroValue = "7",
            heroUnit = "days",
            headline = "One steady week",
            reflection = "Seven straight days of making room for what matters. Quiet consistency compounds.",
            shareCaption = "7 days of steady focus with Cadence.",
            accent = MilestoneAccent.GOLD
        ),
        QuietMilestone(
            id = "streak_14d",
            category = MilestoneCategory.STREAK,
            threshold = 14,
            eyebrow = "14-DAY ROOT",
            heroValue = "14",
            heroUnit = "days",
            headline = "Two weeks rooted",
            reflection = "Fortnight focus builds deep roots. You are protecting your attention with grace.",
            shareCaption = "14 consecutive days of calm focus with Cadence.",
            accent = MilestoneAccent.GOLD
        ),
        QuietMilestone(
            id = "streak_30d",
            category = MilestoneCategory.STREAK,
            threshold = 30,
            eyebrow = "30-DAY CANOPY",
            heroValue = "30",
            heroUnit = "days",
            headline = "A month of calm focus",
            reflection = "Thirty days of choosing presence over noise. This rhythm belongs to you now.",
            shareCaption = "30 days of steady focus with Cadence.",
            accent = MilestoneAccent.GOLD
        ),
        QuietMilestone(
            id = "streak_60d",
            category = MilestoneCategory.STREAK,
            threshold = 60,
            eyebrow = "60-DAY ANCIENT CEDAR",
            heroValue = "60",
            heroUnit = "days",
            headline = "Two months unshaken",
            reflection = "Sixty days of patient craft. Rare focus grows into an enduring way of working.",
            shareCaption = "60 days of deep focus with Cadence.",
            accent = MilestoneAccent.GOLD
        ),

        // Total focus hour milestones
        QuietMilestone(
            id = "hours_1",
            category = MilestoneCategory.TOTAL_HOURS,
            threshold = 1,
            eyebrow = "FIRST HOUR",
            heroValue = "1",
            heroUnit = "hour",
            headline = "Your first full hour",
            reflection = "Sixty minutes reclaimed from drift and distraction. Keep the pace kind and steady.",
            shareCaption = "Reached 1 focused hour with Cadence.",
            accent = MilestoneAccent.SLATE_BLUE
        ),
        QuietMilestone(
            id = "hours_5",
            category = MilestoneCategory.TOTAL_HOURS,
            threshold = 5,
            eyebrow = "5 DEEP HOURS",
            heroValue = "5",
            heroUnit = "hours",
            headline = "Five hours reclaimed",
            reflection = "Five hours of undivided attention adds up to real momentum you can feel.",
            shareCaption = "Reached 5 hours of deep focus with Cadence.",
            accent = MilestoneAccent.SLATE_BLUE
        ),
        QuietMilestone(
            id = "hours_10",
            category = MilestoneCategory.TOTAL_HOURS,
            threshold = 10,
            eyebrow = "10 DEEP HOURS",
            heroValue = "10",
            heroUnit = "hours",
            headline = "Ten quiet hours",
            reflection = "Double digits of deliberate work. Every calm session stacked cleanly on the last.",
            shareCaption = "Reached 10 focused hours with Cadence.",
            accent = MilestoneAccent.GOLD
        ),
        QuietMilestone(
            id = "hours_25",
            category = MilestoneCategory.TOTAL_HOURS,
            threshold = 25,
            eyebrow = "25 DEEP HOURS",
            heroValue = "25",
            heroUnit = "hours",
            headline = "Twenty-five hours of craft",
            reflection = "More than a full day of pure, chosen focus. Quiet effort leaves a lasting mark.",
            shareCaption = "Reached 25 hours of deep focus with Cadence.",
            accent = MilestoneAccent.GOLD
        ),
        QuietMilestone(
            id = "hours_50",
            category = MilestoneCategory.TOTAL_HOURS,
            threshold = 50,
            eyebrow = "50 DEEP HOURS",
            heroValue = "50",
            heroUnit = "hours",
            headline = "Fifty hours anchored",
            reflection = "Fifty hours invested in what truly moves your life forward.",
            shareCaption = "Reached 50 hours of deep focus with Cadence.",
            accent = MilestoneAccent.GOLD
        ),
        QuietMilestone(
            id = "hours_100",
            category = MilestoneCategory.TOTAL_HOURS,
            threshold = 100,
            eyebrow = "100 DEEP HOURS",
            heroValue = "100",
            heroUnit = "hours",
            headline = "One hundred quiet hours",
            reflection = "A century of deep focus hours—built gently, one intentional block at a time.",
            shareCaption = "Reached 100 hours of deep focus with Cadence.",
            accent = MilestoneAccent.GOLD
        )
    )

    fun eligibleMilestones(metrics: MilestoneMetrics): List<QuietMilestone> {
        val totalHours = metrics.totalFocusedMinutes.coerceAtLeast(0) / 60
        return catalog.filter { spec ->
            when (spec.category) {
                MilestoneCategory.FIRST_SESSION -> metrics.completedSessions >= spec.threshold
                MilestoneCategory.STREAK -> metrics.streakDays >= spec.threshold
                MilestoneCategory.TOTAL_HOURS -> totalHours >= spec.threshold
            }
        }
    }

    /**
     * Evaluates newly crossed milestones against [alreadyCelebratedIds].
     * When multiple milestones unlock at once, returns the single highest-priority milestone
     * (First Session -> largest Streak -> largest Total Hours) while marking all newly unlocked IDs seen.
     */
    fun evaluate(
        metrics: MilestoneMetrics,
        alreadyCelebratedIds: Set<String>
    ): MilestoneEvaluationResult {
        val newlyUnlocked = eligibleMilestones(metrics).filterNot { it.id in alreadyCelebratedIds }
        if (newlyUnlocked.isEmpty()) {
            return MilestoneEvaluationResult(celebration = null, allNewlyUnlockedIds = emptySet())
        }
        val top = newlyUnlocked.maxWithOrNull(
            compareBy<QuietMilestone> { it.category.priorityOrder }
                .thenBy { it.threshold }
        )
        return MilestoneEvaluationResult(
            celebration = top,
            allNewlyUnlockedIds = newlyUnlocked.map { it.id }.toSet()
        )
    }

    /**
     * Returns all currently eligible IDs so veteran accounts updating to this version
     * can silently mark historical milestones as seen without showing old celebrations.
     */
    fun seedIdsForExistingHistory(metrics: MilestoneMetrics): Set<String> =
        eligibleMilestones(metrics).map { it.id }.toSet()
}
