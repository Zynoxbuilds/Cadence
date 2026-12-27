package com.example.domain

enum class TrustPermissionKind(
    val title: String,
    val shortPurpose: String,
    val privacyNote: String,
    val actionLabel: String
) {
    USAGE_ACCESS(
        title = "Usage Access",
        shortPurpose = "Shows real daily screen time alongside your focus goals.",
        privacyNote = "Calculated on device only · separate from focus logs.",
        actionLabel = "Grant"
    ),
    ACCESSIBILITY_SHIELD(
        title = "Accessibility Shield",
        shortPurpose = "Optional Strict Mode guard to pause distracting apps.",
        privacyNote = "Reads app package names only · never messages, passwords, or text.",
        actionLabel = "Enable"
    ),
    CALENDAR_READ(
        title = "Calendar (Read-Only)",
        shortPurpose = "Turns #focus events on your device calendar into Focus Blocks.",
        privacyNote = "Read-only on device · never edits, creates, or uploads events.",
        actionLabel = "Allow"
    ),
    NOTIFICATIONS(
        title = "Notifications",
        shortPurpose = "Live focus timer controls and quiet block start reminders.",
        privacyNote = "Silent by default · opt out any time.",
        actionLabel = "Allow"
    ),
    CAMERA(
        title = "Camera",
        shortPurpose = "Captures optional photos for your Session Stamps.",
        privacyNote = "Stored privately on device · never auto-uploaded.",
        actionLabel = "Manage"
    )
}

data class PermissionStatusSnapshot(
    val usageGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val calendarGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val cameraGranted: Boolean = false
) {
    val activeCount: Int
        get() = listOf(
            usageGranted,
            accessibilityEnabled,
            calendarGranted,
            notificationsGranted,
            cameraGranted
        ).count { it }

    val totalCount: Int = TrustPermissionKind.entries.size

    val summaryLabel: String
        get() = "$activeCount of $totalCount optional permissions active"

    fun isGranted(kind: TrustPermissionKind): Boolean = when (kind) {
        TrustPermissionKind.USAGE_ACCESS -> usageGranted
        TrustPermissionKind.ACCESSIBILITY_SHIELD -> accessibilityEnabled
        TrustPermissionKind.CALENDAR_READ -> calendarGranted
        TrustPermissionKind.NOTIFICATIONS -> notificationsGranted
        TrustPermissionKind.CAMERA -> cameraGranted
    }
}

data class TrustPromiseItem(
    val title: String,
    val detail: String
)

data class LegalSection(
    val heading: String,
    val body: String
)

object TrustCenterContent {
    const val SUPPORT_EMAIL = "ayushdev677@gmail.com"
    const val FEEDBACK_SUBJECT = "Cadence Feedback"
    const val LEGAL_LAST_UPDATED = "December 2026"

    val privacyPromises: List<TrustPromiseItem> = listOf(
        TrustPromiseItem(
            title = "Local-first media & calendar",
            detail = "Session Stamp photos and calendar event scans remain privately on your phone and are never uploaded automatically."
        ),
        TrustPromiseItem(
            title = "Only your focus logs sync",
            detail = "Your profile, tasks, focus sessions, schedules, and Duo streaks sync to your signed-in account so progress stays intact."
        ),
        TrustPromiseItem(
            title = "Zero ads or data brokers",
            detail = "Cadence never sells personal information, never embeds ad trackers, and never builds behavioral ad profiles."
        ),
        TrustPromiseItem(
            title = "No screen text or keystrokes",
            detail = "Optional Accessibility Shield checks foreground app package names only — it never reads messages, forms, or passwords."
        )
    )

    val privacyPolicySections: List<LegalSection> = listOf(
        LegalSection(
            heading = "What stays on your device",
            body = "Device screen-time stats (Usage Access), read-only calendar Focus Block scans, Session Stamp photos, audio mix settings, and quiet reminder schedules stay locally on your device. You can clear Session Stamp photos or revoke any permission at any time."
        ),
        LegalSection(
            heading = "What syncs to your account",
            body = "When signed in with Google, Cadence stores your profile preferences, subjects, tasks, focus sessions, schedules, achievements, and optional Focus Room or Duo streak state in your Firebase database so you can keep progress across reinstalls."
        ),
        LegalSection(
            heading = "Optional permissions",
            body = "Every Android permission in Cadence is optional. Core focus timing, ambient soundscapes, tasks, and local progress work without granting Usage Access, Accessibility Shield, Calendar, Notifications, or Camera."
        ),
        LegalSection(
            heading = "AI coaching features",
            body = "When you actively ask Kora Coach for a weekly briefing or study help, only the context needed for that request is processed to generate your response. Nothing is sent in the background without your action."
        ),
        LegalSection(
            heading = "Export & deletion",
            body = "You can export a portable JSON copy of your records or permanently delete all cloud records, local preferences, and saved Session Stamp photos directly from Trust Center."
        )
    )

    val termsOfUseSections: List<LegalSection> = listOf(
        LegalSection(
            heading = "Using Cadence",
            body = "Cadence is a personal focus timer and digital wellbeing tool. You are responsible for keeping your signed-in Google account secure and for choosing which optional blocking rules fit your daily routine."
        ),
        LegalSection(
            heading = "Respectful rooms & Duo",
            body = "Shared Focus Rooms and Duo streaks are designed for quiet, encouraging company. Harassment, spam, or disruptive room names may be removed or restricted."
        ),
        LegalSection(
            heading = "Wellbeing guidance",
            body = "Insights, willpower-dip windows, and AI coaching suggestions are supportive productivity reflections — not medical, clinical, or academic guarantees."
        ),
        LegalSection(
            heading = "Changes & contact",
            body = "If these terms change materially, we will update the date shown here. Questions or concerns can be sent anytime using the Send Feedback button in Trust Center."
        )
    )

    /** Builds a clean, non-PII diagnostic footer for user-initiated email feedback. */
    fun buildFeedbackMailBody(
        appVersion: String,
        sdkInt: Int,
        manufacturer: String,
        model: String
    ): String = buildString {
        appendLine("Hi Cadence team,")
        appendLine()
        appendLine("Here's what I wanted to share:")
        appendLine()
        appendLine()
        appendLine("---")
        appendLine("App version: $appVersion")
        appendLine("Android API: $sdkInt")
        appendLine("Device: ${manufacturer.trim()} ${model.trim()}".trim())
    }
}
