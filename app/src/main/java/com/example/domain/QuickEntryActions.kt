package com.example.domain

/**
 * Pure Kotlin contract for Zero-Friction Entry (Quick Settings Tile + App Shortcuts).
 * Decouples shortcut / tile intent parsing and tile copy formatting from Android framework classes.
 */
enum class QuickEntryAction(
    val notifActionKey: String,
    val intentAction: String
) {
    QUICK_FOCUS_25(
        notifActionKey = "QUICK_FOCUS_25",
        intentAction = "com.aistudio.cadence.kqvzmr.ACTION_SHORTCUT_FOCUS_25"
    ),
    QUICK_STARTER_5(
        notifActionKey = "QUICK_STARTER_5",
        intentAction = "com.aistudio.cadence.kqvzmr.ACTION_SHORTCUT_STARTER_5"
    ),
    QUICK_STOPWATCH(
        notifActionKey = "QUICK_STOPWATCH",
        intentAction = "com.aistudio.cadence.kqvzmr.ACTION_SHORTCUT_STOPWATCH"
    ),
    QUICK_SHIELD(
        notifActionKey = "QUICK_SHIELD",
        intentAction = "com.aistudio.cadence.kqvzmr.ACTION_SHORTCUT_SHIELD"
    );

    companion object {
        const val DEFAULT_FOCUS_MINUTES = 25
        const val DEFAULT_STARTER_MINUTES = 5

        fun fromIntent(intentAction: String?, extraNotifAction: String?): QuickEntryAction? {
            if (!extraNotifAction.isNullOrBlank()) {
                entries.firstOrNull { it.notifActionKey == extraNotifAction }?.let { return it }
            }
            if (!intentAction.isNullOrBlank()) {
                entries.firstOrNull { it.intentAction == intentAction }?.let { return it }
            }
            return null
        }
    }
}

data class QuickTileSnapshot(
    val running: Boolean = false,
    val paused: Boolean = false,
    val isStopwatch: Boolean = false,
    val endEpochMs: Long = 0L,
    val startedEpochMs: Long = 0L,
    val remainingOrElapsedMs: Long = 0L,
    val phaseLabel: String = "Focus",
    val subjectName: String = "Study"
)

data class QuickTileDisplay(
    val isActive: Boolean,
    val label: String,
    val subtitle: String,
    val targetAction: String
)

object QuickTileFormatter {
    fun formatDisplay(
        snapshot: QuickTileSnapshot,
        nowEpochMs: Long
    ): QuickTileDisplay {
        if (!snapshot.running) {
            return QuickTileDisplay(
                isActive = false,
                label = "Cadence Focus",
                subtitle = "${QuickEntryAction.DEFAULT_FOCUS_MINUTES}m Focus",
                targetAction = QuickEntryAction.QUICK_FOCUS_25.notifActionKey
            )
        }
        val cleanSubject = snapshot.subjectName.trim().ifBlank { "Study" }
        if (snapshot.paused) {
            return QuickTileDisplay(
                isActive = true,
                label = "Paused",
                subtitle = "$cleanSubject · Resume",
                targetAction = "OPEN_FOCUS"
            )
        }
        val timeText = if (snapshot.isStopwatch) {
            val elapsed = if (snapshot.startedEpochMs > 0L) {
                (nowEpochMs - snapshot.startedEpochMs).coerceAtLeast(0L)
            } else {
                snapshot.remainingOrElapsedMs.coerceAtLeast(0L)
            }
            "${formatCompactDuration(elapsed)} elapsed"
        } else {
            val rem = if (snapshot.endEpochMs > 0L) {
                (snapshot.endEpochMs - nowEpochMs).coerceAtLeast(0L)
            } else {
                snapshot.remainingOrElapsedMs.coerceAtLeast(0L)
            }
            if (rem <= 0L) "Finishing" else "${formatCompactDuration(rem)} left"
        }
        val cleanPhase = snapshot.phaseLabel.trim().ifBlank { "Focus" }
        return QuickTileDisplay(
            isActive = true,
            label = cleanPhase,
            subtitle = "$timeText · $cleanSubject",
            targetAction = "OPEN_FOCUS"
        )
    }

    internal fun formatCompactDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            mins > 0L -> "${mins}m"
            else -> "<1m"
        }
    }
}
