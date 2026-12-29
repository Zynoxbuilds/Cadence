package com.example

import com.example.domain.QuickEntryAction
import com.example.domain.QuickTileFormatter
import com.example.domain.QuickTileSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickEntryActionsTest {

    @Test
    fun fromIntent_resolvesAllShortcutIntentActions() {
        assertEquals(
            QuickEntryAction.QUICK_FOCUS_25,
            QuickEntryAction.fromIntent("com.aistudio.cadence.kqvzmr.ACTION_SHORTCUT_FOCUS_25", null)
        )
        assertEquals(
            QuickEntryAction.QUICK_STARTER_5,
            QuickEntryAction.fromIntent("com.aistudio.cadence.kqvzmr.ACTION_SHORTCUT_STARTER_5", null)
        )
        assertEquals(
            QuickEntryAction.QUICK_STOPWATCH,
            QuickEntryAction.fromIntent("com.aistudio.cadence.kqvzmr.ACTION_SHORTCUT_STOPWATCH", null)
        )
        assertEquals(
            QuickEntryAction.QUICK_SHIELD,
            QuickEntryAction.fromIntent("com.aistudio.cadence.kqvzmr.ACTION_SHORTCUT_SHIELD", null)
        )
        assertNull(QuickEntryAction.fromIntent("com.example.UNKNOWN", null))
        assertNull(QuickEntryAction.fromIntent(null, null))
    }

    @Test
    fun fromIntent_prefersNotifActionExtraWhenPresent() {
        assertEquals(
            QuickEntryAction.QUICK_FOCUS_25,
            QuickEntryAction.fromIntent(null, "QUICK_FOCUS_25")
        )
        assertEquals(
            QuickEntryAction.QUICK_STARTER_5,
            QuickEntryAction.fromIntent("android.intent.action.MAIN", "QUICK_STARTER_5")
        )
    }

    @Test
    fun formatDisplay_idleStateInvites25mFocus() {
        val display = QuickTileFormatter.formatDisplay(
            snapshot = QuickTileSnapshot(running = false),
            nowEpochMs = 1_000_000L
        )
        assertFalse(display.isActive)
        assertEquals("Cadence Focus", display.label)
        assertEquals("25m Focus", display.subtitle)
        assertEquals(QuickEntryAction.QUICK_FOCUS_25.notifActionKey, display.targetAction)
    }

    @Test
    fun formatDisplay_runningCountdownAndPausedAndStopwatch() {
        val now = 10_000_000_000L

        val countdown = QuickTileFormatter.formatDisplay(
            snapshot = QuickTileSnapshot(
                running = true,
                paused = false,
                isStopwatch = false,
                endEpochMs = now + 14 * 60_000L,
                phaseLabel = "Focus",
                subjectName = "Physics"
            ),
            nowEpochMs = now
        )
        assertTrue(countdown.isActive)
        assertEquals("Focus", countdown.label)
        assertEquals("14m left · Physics", countdown.subtitle)
        assertEquals("OPEN_FOCUS", countdown.targetAction)

        val paused = QuickTileFormatter.formatDisplay(
            snapshot = QuickTileSnapshot(
                running = true,
                paused = true,
                subjectName = "Essay"
            ),
            nowEpochMs = now
        )
        assertTrue(paused.isActive)
        assertEquals("Paused", paused.label)
        assertEquals("Essay · Resume", paused.subtitle)
        assertEquals("OPEN_FOCUS", paused.targetAction)

        val stopwatch = QuickTileFormatter.formatDisplay(
            snapshot = QuickTileSnapshot(
                running = true,
                paused = false,
                isStopwatch = true,
                startedEpochMs = now - 75 * 60_000L,
                phaseLabel = "Focus",
                subjectName = "Coding"
            ),
            nowEpochMs = now
        )
        assertTrue(stopwatch.isActive)
        assertEquals("1h 15m elapsed · Coding", stopwatch.subtitle)
    }

    @Test
    fun formatCompactDuration_handlesSubMinuteAndHours() {
        assertEquals("<1m", QuickTileFormatter.formatCompactDuration(30_000L))
        assertEquals("5m", QuickTileFormatter.formatCompactDuration(5 * 60_000L))
        assertEquals("2h", QuickTileFormatter.formatCompactDuration(120 * 60_000L))
        assertEquals("1h 5m", QuickTileFormatter.formatCompactDuration(65 * 60_000L))
    }
}
