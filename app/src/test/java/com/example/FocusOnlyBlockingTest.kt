package com.example

import com.example.data.AppBlocklist
import com.example.domain.DisciplineRuleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusOnlyBlockingTest {

    @Test
    fun blocksDuringActiveNormalFocusWhenAutoBlockEnabled() {
        val result = DisciplineRuleEngine.shouldBlockDuringFocus(
            running = true,
            paused = false,
            phase = "FOCUS",
            autoBlockDuringFocus = true,
            strictMode = false,
            isStopwatch = false,
            activeEndEpochMs = 10_000L,
            nowEpochMs = 5_000L
        )
        assertTrue(result)
    }

    @Test
    fun unlocksWhenIdlePausedOrOnBreak() {
        assertFalse(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = false, paused = false, phase = "FOCUS",
                autoBlockDuringFocus = true, strictMode = true,
                isStopwatch = false, activeEndEpochMs = 10_000L, nowEpochMs = 5_000L
            )
        )
        assertFalse(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = true, paused = true, phase = "FOCUS",
                autoBlockDuringFocus = true, strictMode = true,
                isStopwatch = false, activeEndEpochMs = 10_000L, nowEpochMs = 5_000L
            )
        )
        assertFalse(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = true, paused = false, phase = "SHORT_BREAK",
                autoBlockDuringFocus = true, strictMode = true,
                isStopwatch = false, activeEndEpochMs = 10_000L, nowEpochMs = 5_000L
            )
        )
        assertFalse(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = true, paused = false, phase = "LONG_BREAK",
                autoBlockDuringFocus = true, strictMode = true,
                isStopwatch = false, activeEndEpochMs = 10_000L, nowEpochMs = 5_000L
            )
        )
    }

    @Test
    fun unlocksAutomaticallyWhenCountdownExpiresEvenIfFlagStillRunning() {
        assertFalse(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = true, paused = false, phase = "FOCUS",
                autoBlockDuringFocus = true, strictMode = false,
                isStopwatch = false, activeEndEpochMs = 10_000L, nowEpochMs = 10_000L
            )
        )
        assertFalse(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = true, paused = false, phase = "FOCUS",
                autoBlockDuringFocus = true, strictMode = true,
                isStopwatch = false, activeEndEpochMs = 10_000L, nowEpochMs = 12_000L
            )
        )
    }

    @Test
    fun stopwatchStaysLockedWhileRunningAndStrictOverridesDisabledAutoBlock() {
        assertTrue(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = true, paused = false, phase = "FOCUS",
                autoBlockDuringFocus = true, strictMode = false,
                isStopwatch = true, activeEndEpochMs = 0L, nowEpochMs = 999_999L
            )
        )
        assertFalse(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = true, paused = false, phase = "FOCUS",
                autoBlockDuringFocus = false, strictMode = false,
                isStopwatch = false, activeEndEpochMs = 10_000L, nowEpochMs = 5_000L
            )
        )
        assertTrue(
            DisciplineRuleEngine.shouldBlockDuringFocus(
                running = true, paused = false, phase = "FOCUS",
                autoBlockDuringFocus = false, strictMode = true,
                isStopwatch = false, activeEndEpochMs = 10_000L, nowEpochMs = 5_000L
            )
        )
    }

    @Test
    fun resolvesQuickSelectedAppsAndActiveBlocklistRulesOnly() {
        val rules = listOf(
            AppBlocklist(
                id = "1",
                name = "Focus only social",
                packageNames = listOf("com.instagram.android", "com.zhiliaoapp.musically"),
                dailyLimitMinutes = 0L,
                active = true
            ),
            AppBlocklist(
                id = "2",
                name = "Disabled games",
                packageNames = listOf("com.supercell.clashroyale"),
                dailyLimitMinutes = 0L,
                active = false
            )
        )
        val merged = DisciplineRuleEngine.resolveFocusBlockedPackages(
            selectedPackages = setOf("com.twitter.android"),
            blocklists = rules
        )
        assertEquals(
            setOf("com.twitter.android", "com.instagram.android", "com.zhiliaoapp.musically"),
            merged
        )
    }
}
