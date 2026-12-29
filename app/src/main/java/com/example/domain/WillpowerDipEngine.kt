package com.example.domain

import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.FocusSession
import com.example.data.SessionStatus
import java.util.Calendar
import java.util.Locale

enum class WillpowerDipSource(val confidenceLabel: String) {
    HISTORY("From your history"),
    PROFILE("From your focus profile"),
    CUSTOM("Custom quiet window")
}

data class WillpowerDipInsight(
    val startHour: Int,
    val endHour: Int,
    val windowLabel: String,
    val reason: String,
    val source: WillpowerDipSource,
    val isActiveNow: Boolean,
    val frictionScore: Int = 0
)

data class SafeExitOutcome(
    val shouldLogPartial: Boolean,
    val minutesToSave: Int,
    val streakPreserved: Boolean,
    val summary: String
)

/**
 * Pure Kotlin analyzer for Willpower-Dip Nudges & Zero-Risk Study Mode.
 * Zero Android dependencies so detection and suppression rules are unit-testable on the JVM.
 */
object WillpowerDipEngine {
    const val STARTER_MINUTES = 5
    const val MIN_PARTIAL_MINUTES_FOR_SAFE_EXIT = 1
    const val RECENT_FOCUS_SUPPRESSION_MINUTES = 120
    const val ZERO_RISK_NOTE_PREFIX = "[Zero-Risk Safe Exit]"

    private const val MIN_HISTORY_FRICTION_SCORE = 3
    private const val CANCELLED_SESSION_WEIGHT = 3
    private const val URGE_OR_BLOCK_WEIGHT = 2

    fun detectDipWindow(
        sessions: List<FocusSession>,
        blockingEvents: List<BlockingEvent>,
        hardestWindow: HardestWindow = HardestWindow.EVENING,
        useAutoWindow: Boolean = true,
        customHour: Int = 16,
        nowHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): WillpowerDipInsight {
        val safeNow = ((nowHour % 24) + 24) % 24

        if (!useAutoWindow) {
            val start = ((customHour % 24) + 24) % 24
            val end = (start + 2) % 24
            return WillpowerDipInsight(
                startHour = start,
                endHour = end,
                windowLabel = formatWindowLabel(start, end),
                reason = "Scheduled by you for a gentle 5-minute nudge.",
                source = WillpowerDipSource.CUSTOM,
                isActiveNow = isHourInWindow(safeNow, start, end),
                frictionScore = 0
            )
        }

        val hourlyScores = IntArray(24)
        val hourlyCancels = IntArray(24)
        val hourlyBlocks = IntArray(24)

        sessions.forEach { session ->
            if (session.status == SessionStatus.CANCELLED.name) {
                val ts = session.endedAt ?: session.startedAt
                val hour = ts?.toDate()?.let { date ->
                    Calendar.getInstance().apply { time = date }.get(Calendar.HOUR_OF_DAY)
                }
                if (hour != null && hour in 0..23) {
                    hourlyScores[hour] += CANCELLED_SESSION_WEIGHT
                    hourlyCancels[hour] += 1
                }
            }
        }

        blockingEvents.forEach { event ->
            val countsAsFriction = when (event.eventType) {
                BlockingEventType.BLOCKED.name,
                BlockingEventType.LIMIT_REACHED.name,
                BlockingEventType.EXCEPTION_GRANTED.name,
                BlockingEventType.SHORTS_INTERCEPTED.name -> true
                else -> false
            }
            if (countsAsFriction) {
                val hour = event.createdAt?.toDate()?.let { date ->
                    Calendar.getInstance().apply { time = date }.get(Calendar.HOUR_OF_DAY)
                }
                if (hour != null && hour in 0..23) {
                    hourlyScores[hour] += URGE_OR_BLOCK_WEIGHT
                    hourlyBlocks[hour] += 1
                }
            }
        }

        var bestStart = 0
        var bestScore = -1
        for (h in 0..23) {
            val windowScore = hourlyScores[h] + hourlyScores[(h + 1) % 24]
            if (windowScore > bestScore) {
                bestScore = windowScore
                bestStart = h
            }
        }

        if (bestScore >= MIN_HISTORY_FRICTION_SCORE) {
            val end = (bestStart + 2) % 24
            val cancels = hourlyCancels[bestStart] + hourlyCancels[(bestStart + 1) % 24]
            val blocks = hourlyBlocks[bestStart] + hourlyBlocks[(bestStart + 1) % 24]
            val reason = when {
                cancels > 0 && blocks > 0 ->
                    "You paused $cancels session${if (cancels == 1) "" else "s"} and hit $blocks distraction${if (blocks == 1) "" else "s"} here."
                cancels > 0 ->
                    "Most early stops happen in this window ($cancels logged)."
                else ->
                    "App shield triggers peak around this time ($blocks logged)."
            }
            return WillpowerDipInsight(
                startHour = bestStart,
                endHour = end,
                windowLabel = formatWindowLabel(bestStart, end),
                reason = reason,
                source = WillpowerDipSource.HISTORY,
                isActiveNow = isHourInWindow(safeNow, bestStart, end),
                frictionScore = bestScore
            )
        }

        // Fallback cleanly to the user's onboarding focus profile window
        val (fallbackStart, fallbackEnd, fallbackReason) = when (hardestWindow) {
            HardestWindow.MORNING -> Triple(8, 10, "Matches your morning focus-friction profile.")
            HardestWindow.MIDDAY -> Triple(13, 15, "Matches your mid-study slump profile.")
            HardestWindow.EVENING -> Triple(20, 22, "Matches your evening wind-down profile.")
        }
        return WillpowerDipInsight(
            startHour = fallbackStart,
            endHour = fallbackEnd,
            windowLabel = formatWindowLabel(fallbackStart, fallbackEnd),
            reason = fallbackReason,
            source = WillpowerDipSource.PROFILE,
            isActiveNow = isHourInWindow(safeNow, fallbackStart, fallbackEnd),
            frictionScore = 0
        )
    }

    fun isHourInWindow(hour: Int, startHour: Int, endHour: Int): Boolean {
        val h = ((hour % 24) + 24) % 24
        val s = ((startHour % 24) + 24) % 24
        val e = ((endHour % 24) + 24) % 24
        return if (s <= e) h in s until e else (h >= s || h < e)
    }

    fun shouldSendQuietNudge(
        enabled: Boolean,
        isTimerRunning: Boolean,
        todayKey: String,
        lastNudgeDateKey: String,
        minutesSinceLastCompleted: Int?
    ): Boolean {
        if (!enabled) return false
        if (isTimerRunning) return false
        if (lastNudgeDateKey == todayKey && todayKey.isNotBlank()) return false
        if (minutesSinceLastCompleted != null && minutesSinceLastCompleted < RECENT_FOCUS_SUPPRESSION_MINUTES) {
            return false
        }
        return true
    }

    fun computeSafeExitOutcome(elapsedMinutes: Int): SafeExitOutcome {
        val safeElapsed = elapsedMinutes.coerceAtLeast(0)
        return if (safeElapsed >= MIN_PARTIAL_MINUTES_FOR_SAFE_EXIT) {
            val summary = if (GamificationEngine.qualifiesForRewards(safeElapsed)) {
                "We'll save your $safeElapsed min with full XP and keep your streak safe."
            } else {
                "We'll save your $safeElapsed min as a warm-up — your streak stays safe."
            }
            SafeExitOutcome(
                shouldLogPartial = true,
                minutesToSave = safeElapsed,
                streakPreserved = true,
                summary = summary
            )
        } else {
            SafeExitOutcome(
                shouldLogPartial = false,
                minutesToSave = 0,
                streakPreserved = true,
                summary = "No worries — exit cleanly with zero streak penalty."
            )
        }
    }

    fun tagZeroRiskNote(note: String): String {
        val trimmed = note.trim()
        if (trimmed.startsWith(ZERO_RISK_NOTE_PREFIX)) return trimmed
        return if (trimmed.isEmpty()) ZERO_RISK_NOTE_PREFIX else "$ZERO_RISK_NOTE_PREFIX $trimmed"
    }

    fun isZeroRiskSafeExit(note: String?): Boolean =
        note?.startsWith(ZERO_RISK_NOTE_PREFIX) == true

    fun formatHour(hour: Int): String {
        val h = ((hour % 24) + 24) % 24
        val suffix = if (h < 12) "AM" else "PM"
        val display = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:00 %s", display, suffix)
    }

    fun formatWindowLabel(startHour: Int, endHour: Int): String =
        "${formatHour(startHour)} – ${formatHour(endHour)}"

    fun nextTriggerEpochMs(targetHour: Int, nowEpochMs: Long = System.currentTimeMillis()): Long {
        val safeHour = ((targetHour % 24) + 24) % 24
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, safeHour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowEpochMs + 60_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
