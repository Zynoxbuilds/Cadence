package com.example.core

/**
 * Pure policy governing how long the Android 12+ system splash screen remains visible
 * before smoothly revealing the app shell (prevents indefinite hangs on slow networks).
 */
object LaunchReadinessPolicy {
    const val DEFAULT_MAX_HOLD_MS: Long = 1_200L
    const val EXIT_ANIMATION_DURATION_MS: Long = 360L

    fun shouldKeepSplash(
        authOrProfileReady: Boolean,
        elapsedMs: Long,
        maxHoldMs: Long = DEFAULT_MAX_HOLD_MS
    ): Boolean {
        if (authOrProfileReady) return false
        return elapsedMs < maxHoldMs.coerceAtLeast(0L)
    }
}
