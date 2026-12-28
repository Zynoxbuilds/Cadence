package com.example.system

import com.example.data.FeedGuardTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class StrictLockSnapshot(
    val active: Boolean = false,
    val strictFocusMode: Boolean = false,
    val activeEndEpochMs: Long = 0L,
    val blockedPackages: Set<String> = emptySet(),
    val limitReachedPackages: Set<String> = emptySet(),
    val scheduledBlockingActive: Boolean = false,
    val scheduledBlockPackages: Set<String> = emptySet(),
    val scheduledBlockTitle: String = "",
    val shortsGuardEnabled: Boolean = false,
    val enabledFeedGuards: Set<FeedGuardTarget> = emptySet(),
    val feedGuardDisclosureAccepted: Boolean = false,
    val strictBlockMultiWindow: Boolean = true,
    val lastBlockedPackage: String = "",
    val lastBlockedLabel: String = "",
    val lastBlockReason: String = "Strict focus session active",
    val lastBlockIsFeedGuard: Boolean = false,
    val distractionAttempts: Int = 0,
    val showShieldScreen: Boolean = false,
    val emergencyPauseUntilMs: Long = 0L
)

object StrictLockBridge {
    private val _state = MutableStateFlow(StrictLockSnapshot())
    val state: StateFlow<StrictLockSnapshot> = _state.asStateFlow()

    @Volatile
    var isAccessibilityConnected: Boolean = false

    fun updateLock(
        active: Boolean,
        blockedPackages: Set<String>,
        pauseUntilMs: Long = _state.value.emergencyPauseUntilMs,
        limitReachedPackages: Set<String> = _state.value.limitReachedPackages,
        shortsGuardEnabled: Boolean = _state.value.shortsGuardEnabled,
        activeEndEpochMs: Long = _state.value.activeEndEpochMs,
        scheduledBlockingActive: Boolean = _state.value.scheduledBlockingActive,
        scheduledBlockPackages: Set<String> = _state.value.scheduledBlockPackages,
        scheduledBlockTitle: String = _state.value.scheduledBlockTitle,
        enabledFeedGuards: Set<FeedGuardTarget> = _state.value.enabledFeedGuards,
        feedGuardDisclosureAccepted: Boolean = _state.value.feedGuardDisclosureAccepted,
        strictBlockMultiWindow: Boolean = _state.value.strictBlockMultiWindow,
        strictFocusMode: Boolean = _state.value.strictFocusMode
    ) {
        val anyBlocking = active || limitReachedPackages.isNotEmpty() || scheduledBlockingActive
        _state.value = _state.value.copy(
            active = active,
            strictFocusMode = if (active) strictFocusMode else false,
            activeEndEpochMs = if (active) activeEndEpochMs else 0L,
            blockedPackages = blockedPackages,
            limitReachedPackages = limitReachedPackages,
            scheduledBlockingActive = scheduledBlockingActive,
            scheduledBlockPackages = scheduledBlockPackages,
            scheduledBlockTitle = scheduledBlockTitle,
            shortsGuardEnabled = shortsGuardEnabled || enabledFeedGuards.isNotEmpty(),
            enabledFeedGuards = enabledFeedGuards,
            feedGuardDisclosureAccepted = feedGuardDisclosureAccepted,
            strictBlockMultiWindow = strictBlockMultiWindow,
            emergencyPauseUntilMs = pauseUntilMs,
            showShieldScreen = if (!anyBlocking && enabledFeedGuards.isEmpty()) false else _state.value.showShieldScreen
        )
    }

    /** Clears an expired focus lock even if the UI process was killed before the timer finished. */
    fun clearExpiredFocusLock() {
        val current = _state.value
        if (!current.active) return
        val anyOtherBlocking = current.limitReachedPackages.isNotEmpty() || current.scheduledBlockingActive
        _state.value = current.copy(
            active = false,
            strictFocusMode = false,
            activeEndEpochMs = 0L,
            showShieldScreen = if (!anyOtherBlocking && current.enabledFeedGuards.isEmpty()) false else current.showShieldScreen
        )
    }

    fun recordBlockedAttempt(
        pkg: String,
        label: String,
        reason: String = "Strict focus session active",
        isFeedGuard: Boolean = false
    ) {
        val current = _state.value
        _state.value = current.copy(
            lastBlockedPackage = pkg,
            lastBlockedLabel = label,
            lastBlockReason = reason,
            lastBlockIsFeedGuard = isFeedGuard,
            distractionAttempts = current.distractionAttempts + 1,
            showShieldScreen = true
        )
    }

    fun dismissShield() {
        _state.value = _state.value.copy(showShieldScreen = false)
    }

    fun grantEmergencyPause(durationMs: Long = 300_000L) {
        _state.value = _state.value.copy(
            showShieldScreen = false,
            emergencyPauseUntilMs = System.currentTimeMillis() + durationMs
        )
    }

    fun resetSessionCounters() {
        _state.value = _state.value.copy(
            distractionAttempts = 0,
            lastBlockedPackage = "",
            lastBlockedLabel = "",
            lastBlockReason = "Strict focus session active",
            lastBlockIsFeedGuard = false,
            showShieldScreen = false
        )
    }
}
