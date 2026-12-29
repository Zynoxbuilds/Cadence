package com.example.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.MainActivity
import com.example.data.FeedGuardTarget

/**
 * Deterministic, local-only AccessibilityService for Cadence Shield.
 * - Never sets isAccessibilityTool=true (not a disability tool).
 * - Never logs, stores, or transmits text, passwords, messages, or unrelated app UI trees.
 * - Only inspects view resource IDs inside the 4 user-enabled short-form feed packages
 *   AFTER the user explicitly accepts the prominent in-app privacy disclosure.
 */
class DisciplineAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var pendingFeedCheck: Runnable? = null
    private var lastInterceptAtMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        StrictLockBridge.isAccessibilityConnected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val lock = StrictLockBridge.state.value
        val now = System.currentTimeMillis()
        if (now < lock.emergencyPauseUntilMs) return

        // 1. Focus Mode, Strict Focus, Scheduled Block, and Daily Quota app-level checks
        var effectiveLock = lock
        if (effectiveLock.active && effectiveLock.activeEndEpochMs > 0L && now >= effectiveLock.activeEndEpochMs) {
            StrictLockBridge.clearExpiredFocusLock()
            effectiveLock = StrictLockBridge.state.value
        }

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val blockedByFocus = effectiveLock.active && pkg in effectiveLock.blockedPackages
            val blockedBySchedule = effectiveLock.scheduledBlockingActive &&
                (pkg in effectiveLock.scheduledBlockPackages || (effectiveLock.scheduledBlockPackages.isEmpty() && pkg in effectiveLock.blockedPackages))
            val blockedByQuota = pkg in effectiveLock.limitReachedPackages

            if (blockedByFocus || blockedBySchedule || blockedByQuota) {
                val reason = when {
                    blockedByQuota -> "Daily app limit reached"
                    blockedByFocus && effectiveLock.strictFocusMode -> "Strict focus session active"
                    blockedByFocus -> "Focus session active"
                    else -> effectiveLock.scheduledBlockTitle.ifBlank { "Scheduled blocking window" }
                }
                intercept(pkg, reason, pressBackFirst = false)
                return
            }
        }

        // 2. Scoped local Feed Guard (Shorts / Reels / Spotlight) — strictly gated by explicit consent
        if (!lock.feedGuardDisclosureAccepted || lock.enabledFeedGuards.isEmpty()) return
        if (pkg !in FeedGuardRules.TARGET_PACKAGES) return
        val target = FeedGuardRules.targetForPackage(pkg) ?: return
        if (target !in lock.enabledFeedGuards) return

        // Avoid rapid double-intercept loops
        if (now - lastInterceptAtMs < INTERCEPT_DEBOUNCE_MS) return

        val className = event.className?.toString()
        val matchedImmediate = checkActiveTreeForFeed(pkg, className, lock.enabledFeedGuards)
        if (matchedImmediate != null) {
            intercept(pkg, "${matchedImmediate.label} paused by Feed Guard", pressBackFirst = true)
            return
        }

        // Async retry (300ms) for feeds rendered after initial window transition
        pendingFeedCheck?.let { handler.removeCallbacks(it) }
        val retry = Runnable {
            val currentLock = StrictLockBridge.state.value
            if (!currentLock.feedGuardDisclosureAccepted) return@Runnable
            if (System.currentTimeMillis() < currentLock.emergencyPauseUntilMs) return@Runnable
            if (System.currentTimeMillis() - lastInterceptAtMs < INTERCEPT_DEBOUNCE_MS) return@Runnable
            val matchedRetry = checkActiveTreeForFeed(pkg, className, currentLock.enabledFeedGuards)
            if (matchedRetry != null) {
                intercept(pkg, "${matchedRetry.label} paused by Feed Guard", pressBackFirst = true)
            }
        }
        pendingFeedCheck = retry
        handler.postDelayed(retry, 300L)
    }

    private fun checkActiveTreeForFeed(
        pkg: String,
        className: String?,
        enabledTargets: Set<FeedGuardTarget>
    ): FeedGuardTarget? {
        val resourceIds = mutableListOf<String>()
        val root = runCatching { rootInActiveWindow }.getOrNull()
        if (root != null) {
            try {
                if (root.packageName?.toString() == pkg) {
                    collectResourceIdsBounded(root, resourceIds, maxNodes = 80, depth = 0)
                }
            } finally {
                runCatching { root.recycle() }
            }
        }
        return FeedGuardRules.isShortFormFeedDetected(pkg, className, resourceIds, enabledTargets)
    }

    /** Only reads structural view resource IDs — never reads text or contentDescription fields. */
    private fun collectResourceIdsBounded(
        node: AccessibilityNodeInfo,
        out: MutableList<String>,
        maxNodes: Int,
        depth: Int
    ) {
        if (out.size >= maxNodes || depth > 10) return
        node.viewIdResourceName?.let { out.add(it) }
        val count = node.childCount.coerceAtMost(24)
        for (i in 0 until count) {
            if (out.size >= maxNodes) break
            val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
            try {
                collectResourceIdsBounded(child, out, maxNodes, depth + 1)
            } finally {
                runCatching { child.recycle() }
            }
        }
    }

    private fun intercept(pkg: String, reason: String, pressBackFirst: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastInterceptAtMs < 600L) return
        lastInterceptAtMs = now

        val label = try {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            pkg.substringAfterLast('.')
        }

        if (pressBackFirst) {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
        StrictLockBridge.recordBlockedAttempt(pkg, label, reason, isFeedGuard = pressBackFirst)

        val shieldIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_SHOW_FOCUS_SHIELD, true)
        }
        startActivity(shieldIntent)
    }

    override fun onInterrupt() {
        pendingFeedCheck?.let { handler.removeCallbacks(it) }
    }

    override fun onDestroy() {
        pendingFeedCheck?.let { handler.removeCallbacks(it) }
        StrictLockBridge.isAccessibilityConnected = false
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SHOW_FOCUS_SHIELD = "show_focus_shield"
        private const val INTERCEPT_DEBOUNCE_MS = 1400L
    }
}
