package com.example

import com.example.core.LaunchReadinessPolicy
import com.example.data.OperationType
import com.example.data.friendlyFirestoreMessage
import com.example.data.handleFirestoreError
import com.example.domain.AlertActionType
import com.example.domain.AppUpdateEngine
import com.example.domain.DeliveryDecision
import com.example.domain.NotificationCategory
import com.example.domain.NotificationPolicyEngine
import com.example.domain.NotificationPreferences
import com.example.system.CadenceNotificationCenter
import com.example.system.FocusTimerService
import com.example.system.WillpowerNudgeScheduler
import com.example.ui.screens.isAllowedYouTubeEmbedUrl
import com.example.ui.screens.isValidYouTubeId
import com.example.ui.screens.normalizeSafeBrowserUrl
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductionAuditRegressionTest {

    @Test
    fun firestoreErrorHandlerProducesValidJsonAndFriendlyMessages() {
        val rawJson = handleFirestoreError(
            exception = RuntimeException("PERMISSION_DENIED: Missing or insufficient permissions."),
            operationType = OperationType.GET,
            path = "users/test-uid"
        )
        val parsed = JSONObject(rawJson)
        assertEquals("get", parsed.getString("operationType"))
        assertEquals("users/test-uid", parsed.getString("path"))
        assertTrue(parsed.getString("error").contains("PERMISSION_DENIED"))

        assertEquals(
            "Permission denied while syncing. Please try signing in again.",
            friendlyFirestoreMessage(RuntimeException("PERMISSION_DENIED"), "Fallback")
        )
        assertEquals(
            "You appear to be offline. Changes will sync when reconnected.",
            friendlyFirestoreMessage(RuntimeException("UNAVAILABLE: network offline"), "Fallback")
        )
        assertEquals(
            "Daily cloud sync quota reached. Try again tomorrow.",
            friendlyFirestoreMessage(RuntimeException("Quota exceeded for project"), "Fallback")
        )
        assertEquals(
            "Safe fallback",
            friendlyFirestoreMessage(RuntimeException("opaque internal error"), "Safe fallback")
        )
    }

    @Test
    fun studyWebViewValidatorsRejectUnsafeSchemesAndInvalidEmbeds() {
        assertTrue(isValidYouTubeId("dQw4w9WgXcQ"))
        assertTrue(isValidYouTubeId("PL1234567890_abc-XYZ"))
        assertFalse(isValidYouTubeId("short"))
        assertFalse(isValidYouTubeId("abc\"><script>alert(1)</script>"))

        assertTrue(isAllowedYouTubeEmbedUrl("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"))
        assertTrue(isAllowedYouTubeEmbedUrl("https://www.youtube.com/embed/videoseries?list=PL12345"))
        assertFalse(isAllowedYouTubeEmbedUrl("http://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"))
        assertFalse(isAllowedYouTubeEmbedUrl("https://evil.example/embed/dQw4w9WgXcQ"))
        assertFalse(isAllowedYouTubeEmbedUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(isAllowedYouTubeEmbedUrl("javascript:alert(1)"))

        assertEquals("https://khanacademy.org", normalizeSafeBrowserUrl("khanacademy.org"))
        assertEquals("https://scholar.google.com", normalizeSafeBrowserUrl(" https://scholar.google.com "))
        assertNull(normalizeSafeBrowserUrl(""))
        assertNull(normalizeSafeBrowserUrl("javascript:alert(1)"))
        assertNull(normalizeSafeBrowserUrl("file:///etc/passwd"))
        assertNull(normalizeSafeBrowserUrl("data:text/html,<script>alert(1)</script>"))
        assertNull(normalizeSafeBrowserUrl("content://com.android.contacts/contacts"))
    }

    @Test
    fun launchReadinessPolicyNeverHoldsSplashIndefinitely() {
        assertTrue(LaunchReadinessPolicy.shouldKeepSplash(authOrProfileReady = false, elapsedMs = 200L))
        assertFalse(
            LaunchReadinessPolicy.shouldKeepSplash(
                authOrProfileReady = false,
                elapsedMs = LaunchReadinessPolicy.DEFAULT_MAX_HOLD_MS
            )
        )
        assertFalse(LaunchReadinessPolicy.shouldKeepSplash(authOrProfileReady = true, elapsedMs = 0L))
    }

    @Test
    fun appUpdateEngineMaintainsHonestUnconfiguredStateAndGitHubAllowlist() {
        assertFalse(AppUpdateEngine.isConfiguredRepo(""))
        assertNull(AppUpdateEngine.releasesPageUrlFor(""))
        assertTrue(AppUpdateEngine.isConfiguredRepo("ayushdev677/cadence"))
        assertEquals(
            "https://github.com/ayushdev677/cadence/releases/latest",
            AppUpdateEngine.releasesPageUrlFor("ayushdev677/cadence")
        )
        assertFalse(AppUpdateEngine.isConfiguredRepo("https://github.com/a/b"))
        assertTrue(AppUpdateEngine.isTrustedGitHubUrl("https://github.com/ayushdev677/cadence/releases/latest"))
        assertTrue(AppUpdateEngine.isTrustedGitHubUrl("https://objects.githubusercontent.com/file.apk"))
        assertFalse(AppUpdateEngine.isTrustedGitHubUrl("http://github.com/ayushdev677/cadence"))
        assertFalse(AppUpdateEngine.isTrustedGitHubUrl("https://evil.invalid/cadence.apk"))
        assertTrue(AppUpdateEngine.compareVersions("v1.2.0", "1.1.9") > 0)
        assertEquals(0, AppUpdateEngine.compareVersions("1.0", "1.0.0"))
        assertTrue(AppUpdateEngine.compareVersions("1.0.1", "1.1.0") < 0)
    }

    @Test
    fun notificationPolicySuppressesMutedFocusAndScheduleAlerts() {
        val focusMuted = NotificationPreferences(masterEnabled = true, focusEnabled = false)
        assertEquals(
            DeliveryDecision.SUPPRESSED_CATEGORY_OFF,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = focusMuted,
                category = NotificationCategory.FOCUS,
                todayKey = "2026-12-28",
                minuteOfDay = 12 * 60,
                isFocusSessionActive = false,
                bypassQuietAndCap = true
            )
        )

        val masterOff = NotificationPreferences(masterEnabled = false, focusEnabled = true)
        assertEquals(
            DeliveryDecision.SUPPRESSED_MASTER_OFF,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = masterOff,
                category = NotificationCategory.FOCUS,
                todayKey = "2026-12-28",
                minuteOfDay = 12 * 60,
                isFocusSessionActive = false,
                bypassQuietAndCap = true
            )
        )

        val scheduleMuted = NotificationPreferences(masterEnabled = true, tasksSchedulesEnabled = false)
        assertEquals(
            DeliveryDecision.SUPPRESSED_CATEGORY_OFF,
            NotificationPolicyEngine.evaluateDelivery(
                prefs = scheduleMuted,
                category = NotificationCategory.TASKS_SCHEDULES,
                todayKey = "2026-12-28",
                minuteOfDay = 12 * 60,
                isFocusSessionActive = false
            )
        )
    }

    @Test
    fun notificationActionKeysRoundTripEveryAlertActionType() {
        assertEquals(FocusTimerService.ACTION_OPEN_FOCUS, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.OPEN_FOCUS))
        assertEquals(CadenceNotificationCenter.ACTION_NOTIF_START_TASK_FOCUS, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.START_FOCUS_25))
        assertEquals(WillpowerNudgeScheduler.ACTION_START_ZERO_RISK_STARTER, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.START_ZERO_RISK_5))
        assertEquals(CadenceNotificationCenter.ACTION_NOTIF_START_BREAK, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.START_BREAK))
        assertEquals(CadenceNotificationCenter.ACTION_NOTIF_SAVE_STAMP, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.SAVE_STAMP))
        assertEquals(CadenceNotificationCenter.ACTION_NOTIF_OPEN_SHIELD, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.OPEN_SHIELD))
        assertEquals(CadenceNotificationCenter.ACTION_NOTIF_OPEN_PLANNER, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.OPEN_PLANNER))
        assertEquals(CadenceNotificationCenter.ACTION_NOTIF_OPEN_PLANNER, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.MARK_TASK_DONE))
        assertEquals("", CadenceNotificationCenter.notifActionKeyFor(AlertActionType.SNOOZE_15))
        assertEquals(FocusTimerService.ACTION_OPEN_FOCUS, CadenceNotificationCenter.notifActionKeyFor(AlertActionType.NONE))
        AlertActionType.entries.forEach { action ->
            assertNotNull(CadenceNotificationCenter.notifActionKeyFor(action))
        }
    }
}
