package com.example.domain

import com.example.data.AppBlocklist
import com.example.data.StudySchedule
import com.example.data.StudyTask
import com.example.data.TaskStatus
import java.util.Calendar
import java.util.Locale

enum class NotificationCategory(
    val label: String,
    val description: String,
    val channelId: String
) {
    FOCUS(
        label = "Focus & breaks",
        description = "Live timer controls, break transitions, and session completion",
        channelId = "cadence_focus_timer"
    ),
    TASKS_SCHEDULES(
        label = "Tasks & schedules",
        description = "Task due reminders, study routines, and calendar Focus Blocks",
        channelId = "cadence_calendar_blocks"
    ),
    STREAK_WILLPOWER(
        label = "Streak & willpower",
        description = "Evening streak protection and daily afternoon dip nudges",
        channelId = "cadence_willpower_nudges"
    ),
    SHIELD_LIMITS(
        label = "Shield & app limits",
        description = "80% warnings, daily app limit alerts, and quiet Shield rollups",
        channelId = "cadence_shield_limits"
    );

    companion object {
        fun safeParse(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: FOCUS
    }
}

enum class AlertActionType(val defaultLabel: String) {
    OPEN_FOCUS("Open Focus"),
    START_FOCUS_25("Start 25m"),
    START_ZERO_RISK_5("Start 5m"),
    START_BREAK("Start break"),
    SAVE_STAMP("Save stamp"),
    OPEN_SHIELD("Open Shield"),
    OPEN_PLANNER("Open Planner"),
    MARK_TASK_DONE("Mark done"),
    SNOOZE_15("Snooze 15m"),
    NONE("");

    companion object {
        fun safeParse(raw: String?): AlertActionType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class DeliveryDecision {
    ALLOW,
    SUPPRESSED_MASTER_OFF,
    SUPPRESSED_CATEGORY_OFF,
    SUPPRESSED_QUIET_HOURS,
    SUPPRESSED_ACTIVE_FOCUS,
    SUPPRESSED_DAILY_CAP,
    SUPPRESSED_DUPLICATE
}

data class NotificationPreferences(
    val masterEnabled: Boolean = true,
    val focusEnabled: Boolean = true,
    val tasksSchedulesEnabled: Boolean = true,
    val streakWillpowerEnabled: Boolean = true,
    val shieldLimitsEnabled: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietStartMinutes: Int = NotificationPolicyEngine.DEFAULT_QUIET_START_MIN,
    val quietEndMinutes: Int = NotificationPolicyEngine.DEFAULT_QUIET_END_MIN,
    val dailyCap: Int = NotificationPolicyEngine.DEFAULT_DAILY_CAP,
    val sentTodayCount: Int = 0,
    val sentTodayDateKey: String = "",
    val dedupKeys: Set<String> = emptySet(),
    val lastStreakCheckDateKey: String = ""
) {
    fun isCategoryEnabled(category: NotificationCategory): Boolean = when (category) {
        NotificationCategory.FOCUS -> focusEnabled
        NotificationCategory.TASKS_SCHEDULES -> tasksSchedulesEnabled
        NotificationCategory.STREAK_WILLPOWER -> streakWillpowerEnabled
        NotificationCategory.SHIELD_LIMITS -> shieldLimitsEnabled
    }

    fun withCategoryEnabled(category: NotificationCategory, enabled: Boolean): NotificationPreferences =
        when (category) {
            NotificationCategory.FOCUS -> copy(focusEnabled = enabled)
            NotificationCategory.TASKS_SCHEDULES -> copy(tasksSchedulesEnabled = enabled)
            NotificationCategory.STREAK_WILLPOWER -> copy(streakWillpowerEnabled = enabled)
            NotificationCategory.SHIELD_LIMITS -> copy(shieldLimitsEnabled = enabled)
        }
}

data class AlertRecord(
    val id: String,
    val category: NotificationCategory,
    val title: String,
    val body: String,
    val createdAtEpochMs: Long,
    val unread: Boolean = true,
    val primaryAction: AlertActionType = AlertActionType.NONE,
    val actionLabel: String = primaryAction.defaultLabel,
    val targetId: String = "",
    val targetTitle: String = "",
    val durationMinutes: Int = 25
)

enum class ReminderKind {
    TASK,
    SCHEDULE
}

data class ScheduledReminderTarget(
    val id: String,
    val kind: ReminderKind,
    val title: String,
    val subtitle: String,
    val triggerEpochMs: Long,
    val durationMinutes: Int,
    val taskId: String = ""
)

data class AppQuotaAlert(
    val blocklistId: String,
    val blocklistName: String,
    val usedMinutes: Int,
    val limitMinutes: Int,
    val isReached: Boolean,
    val dedupKey: String,
    val title: String,
    val body: String
)

object NotificationPolicyEngine {
    const val DEFAULT_QUIET_START_MIN = 22 * 60 // 10:00 PM
    const val DEFAULT_QUIET_END_MIN = 7 * 60    // 7:00 AM
    const val DEFAULT_DAILY_CAP = 4
    const val MIN_DAILY_CAP = 2
    const val MAX_DAILY_CAP = 8
    const val STREAK_CHECK_HOUR = 20            // 8:00 PM
    const val MAX_ALERT_HISTORY = 50
    const val SNOOZE_MINUTES = 15
    const val QUOTA_WARNING_RATIO = 0.80f

    fun isInQuietHours(
        minuteOfDay: Int,
        startMinutes: Int,
        endMinutes: Int,
        enabled: Boolean
    ): Boolean {
        if (!enabled) return false
        val current = ((minuteOfDay % 1440) + 1440) % 1440
        val start = ((startMinutes % 1440) + 1440) % 1440
        val end = ((endMinutes % 1440) + 1440) % 1440
        if (start == end) return false
        return if (start < end) {
            current in start until end
        } else {
            // Wraps across midnight (e.g., 22:00 -> 07:00)
            current >= start || current < end
        }
    }

    fun effectiveSentToday(prefs: NotificationPreferences, todayKey: String): Int =
        if (prefs.sentTodayDateKey == todayKey) prefs.sentTodayCount.coerceAtLeast(0) else 0

    fun effectiveDedupKeys(prefs: NotificationPreferences, todayKey: String): Set<String> =
        if (prefs.sentTodayDateKey == todayKey) prefs.dedupKeys else emptySet()

    fun evaluateDelivery(
        prefs: NotificationPreferences,
        category: NotificationCategory,
        todayKey: String,
        minuteOfDay: Int,
        isFocusSessionActive: Boolean,
        dedupKey: String = "",
        bypassQuietAndCap: Boolean = false
    ): DeliveryDecision {
        if (!prefs.masterEnabled) return DeliveryDecision.SUPPRESSED_MASTER_OFF
        if (!prefs.isCategoryEnabled(category)) return DeliveryDecision.SUPPRESSED_CATEGORY_OFF

        val todayKeys = effectiveDedupKeys(prefs, todayKey)
        if (dedupKey.isNotBlank() && dedupKey in todayKeys) {
            return DeliveryDecision.SUPPRESSED_DUPLICATE
        }

        if (bypassQuietAndCap) return DeliveryDecision.ALLOW

        if (isInQuietHours(minuteOfDay, prefs.quietStartMinutes, prefs.quietEndMinutes, prefs.quietHoursEnabled)) {
            return DeliveryDecision.SUPPRESSED_QUIET_HOURS
        }
        if (isFocusSessionActive && category != NotificationCategory.FOCUS) {
            return DeliveryDecision.SUPPRESSED_ACTIVE_FOCUS
        }
        val sentToday = effectiveSentToday(prefs, todayKey)
        if (sentToday >= prefs.dailyCap.coerceIn(MIN_DAILY_CAP, MAX_DAILY_CAP)) {
            return DeliveryDecision.SUPPRESSED_DAILY_CAP
        }
        return DeliveryDecision.ALLOW
    }

    fun recordDelivery(
        prefs: NotificationPreferences,
        todayKey: String,
        dedupKey: String = "",
        countsTowardCap: Boolean = true
    ): NotificationPreferences {
        val baseCount = effectiveSentToday(prefs, todayKey)
        val baseKeys = effectiveDedupKeys(prefs, todayKey)
        return prefs.copy(
            sentTodayDateKey = todayKey,
            sentTodayCount = if (countsTowardCap) baseCount + 1 else baseCount,
            dedupKeys = if (dedupKey.isNotBlank()) baseKeys + dedupKey else baseKeys
        )
    }

    fun shouldSendStreakProtection(
        currentStreakDays: Int,
        todayFocusedMinutes: Int,
        qualifyingThresholdMinutes: Int,
        alreadySentToday: Boolean
    ): Boolean {
        if (alreadySentToday) return false
        if (currentStreakDays <= 0) return false
        return todayFocusedMinutes < qualifyingThresholdMinutes.coerceAtLeast(1)
    }

    fun nextStreakCheckEpochMs(
        nowEpochMs: Long,
        targetHour: Int = STREAK_CHECK_HOUR
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(0, 23))
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowEpochMs + 60_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun nextTaskOrScheduleReminder(
        tasks: List<StudyTask>,
        schedules: List<StudySchedule>,
        nowEpochMs: Long,
        todayKey: String,
        todayIsoDayOfWeek: Int
    ): ScheduledReminderTarget? {
        val candidates = mutableListOf<ScheduledReminderTarget>()
        val baseDayCal = Calendar.getInstance().apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dayStartMs = baseDayCal.timeInMillis

        // 1. Today's scheduled pending tasks with a start time
        tasks.forEach { task ->
            if (TaskStatus.safeParse(task.status) == TaskStatus.COMPLETED) return@forEach
            val startMin = task.scheduledStartMinutes?.toInt() ?: return@forEach
            if (task.scheduledDate != todayKey) return@forEach
            val leadMin = (task.reminderMinutesBefore?.toInt() ?: 5).coerceIn(0, 60)
            val triggerMs = dayStartMs + (startMin - leadMin).coerceAtLeast(0) * 60_000L
            if (triggerMs > nowEpochMs + 30_000L) {
                val est = task.estimatedMinutes.toInt().coerceIn(5, 180)
                candidates += ScheduledReminderTarget(
                    id = "task_${task.id}_$todayKey",
                    kind = ReminderKind.TASK,
                    title = task.title.ifBlank { "Scheduled study task" },
                    subtitle = if (leadMin > 0) "Starts in ${leadMin}m · ${est}m planned" else "Scheduled now · ${est}m planned",
                    triggerEpochMs = triggerMs,
                    durationMinutes = est,
                    taskId = task.id
                )
            }
        }

        // 2. Recurring enabled study schedules for today (within next 24h)
        schedules.forEach { sched ->
            if (!sched.enabled) return@forEach
            if (todayIsoDayOfWeek.toLong() !in sched.daysOfWeek) return@forEach
            val startMin = sched.startMinutes.toInt().coerceIn(0, 1439)
            val triggerMs = dayStartMs + (startMin - 5).coerceAtLeast(0) * 60_000L
            if (triggerMs > nowEpochMs + 30_000L) {
                val dur = sched.durationMinutes.toInt().coerceIn(5, 180)
                val label = sched.subjectName.ifBlank { "Study" }
                candidates += ScheduledReminderTarget(
                    id = "sched_${sched.id}_$todayKey",
                    kind = ReminderKind.SCHEDULE,
                    title = sched.title.ifBlank { "$label session" },
                    subtitle = "Scheduled $label block (${dur}m) starts soon",
                    triggerEpochMs = triggerMs,
                    durationMinutes = dur
                )
            }
        }

        return candidates.minByOrNull { it.triggerEpochMs }
    }

    fun evaluateAppQuotaWarnings(
        blocklists: List<AppBlocklist>,
        usageMinutesByPkg: Map<String, Int>,
        todayKey: String,
        existingDedupKeys: Set<String>
    ): List<AppQuotaAlert> {
        val alerts = mutableListOf<AppQuotaAlert>()
        blocklists.filter { it.active && it.dailyLimitMinutes > 0L }.forEach { list ->
            val limit = list.dailyLimitMinutes.toInt()
            val used = list.packageNames.sumOf { usageMinutesByPkg[it] ?: 0 }
            if (used >= limit) {
                val key = "quota_100_${list.id}_$todayKey"
                if (key !in existingDedupKeys) {
                    alerts += AppQuotaAlert(
                        blocklistId = list.id,
                        blocklistName = list.name.ifBlank { "App group" },
                        usedMinutes = used,
                        limitMinutes = limit,
                        isReached = true,
                        dedupKey = key,
                        title = "${list.name.ifBlank { "App group" }} limit reached",
                        body = "You've used ${used}m of your ${limit}m daily limit. Shield is ready to help you pause."
                    )
                }
            } else if (used.toFloat() >= limit * QUOTA_WARNING_RATIO) {
                val key = "quota_80_${list.id}_$todayKey"
                if (key !in existingDedupKeys) {
                    val left = (limit - used).coerceAtLeast(1)
                    alerts += AppQuotaAlert(
                        blocklistId = list.id,
                        blocklistName = list.name.ifBlank { "App group" },
                        usedMinutes = used,
                        limitMinutes = limit,
                        isReached = false,
                        dedupKey = key,
                        title = "${left}m left for ${list.name.ifBlank { "App group" }}",
                        body = "You're at ${used}m of ${limit}m today. A calm heads-up before Shield locks this group."
                    )
                }
            }
        }
        return alerts
    }

    fun buildShieldSummaryCopy(appLabel: String, attemptsToday: Int): Pair<String, String> {
        val cleanLabel = appLabel.ifBlank { "distracting apps" }
        return if (attemptsToday <= 1) {
            "Shield paused $cleanLabel" to "Took a calm breath instead of scrolling. Tap to return to Focus."
        } else {
            "Shield stepped in $attemptsToday times today" to "Most recently paused $cleanLabel. Every pause strengthens focus."
        }
    }

    fun appendAlert(
        history: List<AlertRecord>,
        record: AlertRecord,
        maxItems: Int = MAX_ALERT_HISTORY
    ): List<AlertRecord> = (listOf(record) + history.filterNot { it.id == record.id }).take(maxItems.coerceAtLeast(1))

    fun formatMinutesOfDay(minutes: Int): String {
        val normalized = ((minutes % 1440) + 1440) % 1440
        val h24 = normalized / 60
        val m = normalized % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return if (m == 0) "$h12 $amPm" else String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun formatRelativeTime(epochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): String {
        val diffMs = (nowEpochMs - epochMs).coerceAtLeast(0L)
        val mins = diffMs / 60_000L
        return when {
            mins < 1 -> "Just now"
            mins < 60 -> "${mins}m ago"
            mins < 24 * 60 -> "${mins / 60}h ago"
            mins < 48 * 60 -> "Yesterday"
            else -> "${mins / (24 * 60)}d ago"
        }
    }

    fun summarySubtitle(prefs: NotificationPreferences, osPermissionGranted: Boolean): String {
        if (!osPermissionGranted) return "Permission off · tap to enable"
        if (!prefs.masterEnabled) return "All notifications paused"
        val enabledCount = NotificationCategory.entries.count { prefs.isCategoryEnabled(it) }
        val quietLabel = if (prefs.quietHoursEnabled) {
            "Quiet ${formatMinutesOfDay(prefs.quietStartMinutes)}–${formatMinutesOfDay(prefs.quietEndMinutes)}"
        } else {
            "No quiet hours"
        }
        return "$enabledCount/4 categories · $quietLabel"
    }
}
