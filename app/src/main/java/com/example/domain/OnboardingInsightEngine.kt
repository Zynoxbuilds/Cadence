package com.example.domain

import kotlin.math.roundToInt

enum class DistractionLeak(val label: String, val subtitle: String) {
    SHORT_VIDEO("Short videos", "Reels, Shorts, Spotlight loops"),
    LATE_NIGHT("Late-night scrolling", "Picking up the phone in bed"),
    APP_SWITCHING("Constant switching", "Checking pings every few minutes"),
    PROCRASTINATION("Hard starts", "Opening distractions before studying");

    companion object {
        fun safeParse(raw: String?): DistractionLeak =
            entries.firstOrNull { it.name == raw } ?: SHORT_VIDEO
    }
}

enum class HardestWindow(val label: String, val subtitle: String) {
    MORNING("First hour awake", "Scrolling before the day begins"),
    MIDDAY("Mid-study slump", "Losing rhythm after 20 minutes"),
    EVENING("Evening wind-down", "Doomscrolling past bedtime");

    companion object {
        fun safeParse(raw: String?): HardestWindow =
            entries.firstOrNull { it.name == raw } ?: MIDDAY
    }
}

enum class DesiredOutcome(val label: String, val subtitle: String) {
    CALM_CONTROL("Calm control", "Use my phone intentionally again"),
    DEEP_EXAMS("Deep focus", "Finish study blocks without guilt"),
    PRESENT_OFFLINE("More real life", "Sleep better and stay present");

    companion object {
        fun safeParse(raw: String?): DesiredOutcome =
            entries.firstOrNull { it.name == raw } ?: CALM_CONTROL
    }
}

enum class FocusArchetype(
    val title: String,
    val summary: String,
    val strategyTip: String,
    val recommendedDailyFocusMin: Int,
    val recommendedScreenBudgetMin: Int,
    val recommendedStartHour: Int,
    val recommendedEndHour: Int,
    val starterPresetLabel: String
) {
    REEL_DRIFTER(
        title = "The Loop Breaker",
        summary = "Quick hits of short-form video quietly pull minutes into hours.",
        strategyTip = "Pair 25-minute countdown blocks with Feed Guard so DMs stay open while endless loops pause.",
        recommendedDailyFocusMin = 90,
        recommendedScreenBudgetMin = 150,
        recommendedStartHour = 9,
        recommendedEndHour = 19,
        starterPresetLabel = "Short Video"
    ),
    NIGHT_SCROLLER(
        title = "The Midnight Mind",
        summary = "Your willpower is sharpest early, and fatigue triggers late scrolling.",
        strategyTip = "Schedule an evening wind-down Shield window and keep a serene Rain or Obsidian desk clock nearby.",
        recommendedDailyFocusMin = 90,
        recommendedScreenBudgetMin = 160,
        recommendedStartHour = 8,
        recommendedEndHour = 20,
        starterPresetLabel = "Social"
    ),
    TAB_SWITCHER(
        title = "The Context Juggler",
        summary = "Frequent small glances fragment attention even when total time seems modest.",
        strategyTip = "Run Pomodoro cycles in full-screen dark ambient mode to protect uninterrupted deep stretches.",
        recommendedDailyFocusMin = 120,
        recommendedScreenBudgetMin = 140,
        recommendedStartHour = 9,
        recommendedEndHour = 18,
        starterPresetLabel = "Social"
    ),
    SLOW_STARTER(
        title = "The Momentum Seeker",
        summary = "Once you begin, you can focus well—the friction lives in the first 5 minutes.",
        strategyTip = "Start with the Stopwatch or a tiny 10-minute dial pull to make starting effortless.",
        recommendedDailyFocusMin = 120,
        recommendedScreenBudgetMin = 180,
        recommendedStartHour = 10,
        recommendedEndHour = 19,
        starterPresetLabel = "News"
    );

    companion object {
        fun safeParse(raw: String?): FocusArchetype =
            entries.firstOrNull { it.name == raw } ?: REEL_DRIFTER
    }
}

data class LifeTimeProjection(
    val dailyScreenHours: Float,
    val dailyReclaimHours: Float,
    val estimatedYearsLost: Float,
    val estimatedReclaimedYears: Float,
    val monthsPerYearOnScreen: Float,
    val hoursReclaimedPerMonth: Int,
    val remainingHorizonYears: Int = 50
)

data class OnboardingInsightRecord(
    val reportedDailyScreenHours: Float = 4.5f,
    val dailyReclaimGoalHours: Float = 2.0f,
    val biggestLeak: DistractionLeak = DistractionLeak.SHORT_VIDEO,
    val hardestWindow: HardestWindow = HardestWindow.EVENING,
    val desiredOutcome: DesiredOutcome = DesiredOutcome.CALM_CONTROL,
    val archetype: FocusArchetype = FocusArchetype.REEL_DRIFTER,
    val pledgeSignedAtEpochMs: Long = 0L
) {
    val isPledgeSigned: Boolean get() = pledgeSignedAtEpochMs > 0L
}

object OnboardingInsightEngine {
    const val DEFAULT_HORIZON_YEARS = 50

    /**
     * Transparent, honest projection based on user's self-reported daily screen hours
     * across a 50-year horizon (16 waking hours/day ~ or raw 24h calendar years).
     * Uses calendar-year ratio (dailyHours / 24 * horizonYears) for conservative honesty.
     */
    fun calculateProjection(
        dailyScreenHours: Float,
        dailyReclaimHours: Float,
        horizonYears: Int = DEFAULT_HORIZON_YEARS
    ): LifeTimeProjection {
        val safeDaily = dailyScreenHours.coerceIn(0f, 16f)
        val safeReclaim = dailyReclaimHours.coerceIn(0f, safeDaily)
        val yearsLost = (safeDaily / 24f) * horizonYears
        val yearsReclaimed = (safeReclaim / 24f) * horizonYears
        val monthsPerYear = (safeDaily / 24f) * 12f
        val hoursPerMonth = (safeReclaim * 30f).roundToInt()

        return LifeTimeProjection(
            dailyScreenHours = safeDaily,
            dailyReclaimHours = safeReclaim,
            estimatedYearsLost = (yearsLost * 10f).roundToInt() / 10f,
            estimatedReclaimedYears = (yearsReclaimed * 10f).roundToInt() / 10f,
            monthsPerYearOnScreen = (monthsPerYear * 10f).roundToInt() / 10f,
            hoursReclaimedPerMonth = hoursPerMonth,
            remainingHorizonYears = horizonYears
        )
    }

    fun diagnose(
        leak: DistractionLeak,
        window: HardestWindow
    ): FocusArchetype = when {
        leak == DistractionLeak.SHORT_VIDEO -> FocusArchetype.REEL_DRIFTER
        leak == DistractionLeak.LATE_NIGHT || window == HardestWindow.EVENING -> FocusArchetype.NIGHT_SCROLLER
        leak == DistractionLeak.APP_SWITCHING -> FocusArchetype.TAB_SWITCHER
        else -> FocusArchetype.SLOW_STARTER
    }

    fun totalReclaimedHoursSince(pledgeSignedAtEpochMs: Long, totalFocusMinutesAfterPledge: Int): Float {
        if (pledgeSignedAtEpochMs <= 0L) return (totalFocusMinutesAfterPledge / 60f)
        return totalFocusMinutesAfterPledge / 60f
    }
}
