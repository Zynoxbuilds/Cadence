package com.example.system

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.DateUtils
import com.example.data.LocalPreferences
import com.example.domain.AlertActionType
import com.example.domain.AlertRecord
import com.example.domain.DeliveryDecision
import com.example.domain.NotificationCategory
import com.example.domain.NotificationPolicyEngine
import com.example.domain.ScheduledReminderTarget
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.UUID

/**
 * Unified local notification gateway for Cadence.
 * Enforces NotificationPolicyEngine (master/category toggles, quiet hours, active-focus
 * suppression, daily caps, and deduplication), manages the 4 OS channels, attaches
 * one-tap actions, and mirrors every delivered alert into the in-app Alert Center.
 */
object CadenceNotificationCenter {
    const val CHANNEL_SHIELD_ID = "cadence_shield_limits"

    const val ACTION_NOTIF_START_BREAK = "START_BREAK_FROM_NOTIF"
    const val ACTION_NOTIF_SAVE_STAMP = "SAVE_STAMP_FROM_NOTIF"
    const val ACTION_NOTIF_OPEN_SHIELD = "OPEN_SHIELD_FROM_NOTIF"
    const val ACTION_NOTIF_OPEN_PLANNER = "OPEN_PLANNER_FROM_NOTIF"
    const val ACTION_NOTIF_START_TASK_FOCUS = "START_TASK_FOCUS_FROM_NOTIF"

    const val EXTRA_TASK_ID = "extra_notif_task_id"
    const val EXTRA_TARGET_TITLE = "extra_notif_target_title"
    const val EXTRA_DURATION_MINUTES = "extra_notif_duration_minutes"
    const val EXTRA_ALERT_ID = "extra_notif_alert_id"

    private const val ALARM_TASK_SCHEDULE_RC = 4401
    private const val ALARM_STREAK_CHECK_RC = 4402
    private const val ALARM_SNOOZE_RC = 4403
    private const val WINDOW_MS = 5 * 60_000L

    private const val NOTIF_ID_TASK_SCHEDULE = 4501
    private const val NOTIF_ID_STREAK = 4502
    private const val NOTIF_ID_SHIELD_BASE = 4510
    private const val NOTIF_ID_TEST = 4599

    fun ensureAllChannels(context: Context) {
        FocusTimerService.ensureChannels(context)
        WillpowerNudgeScheduler.ensureChannel(context)
        CalendarBlockScheduler.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_SHIELD_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_SHIELD_ID,
                        context.getString(R.string.shield_notification_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = context.getString(R.string.shield_notification_channel_desc)
                        enableVibration(false)
                        setShowBadge(true)
                    }
                )
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    /**
     * Evaluates policy rules, posts the OS notification when permitted, and persists
     * the alert into the local Alert Center history.
     */
    suspend fun postAlert(
        context: Context,
        category: NotificationCategory,
        title: String,
        body: String,
        notificationId: Int,
        primaryAction: AlertActionType = AlertActionType.OPEN_FOCUS,
        secondaryAction: AlertActionType? = null,
        targetId: String = "",
        targetTitle: String = title,
        durationMinutes: Int = 25,
        dedupKey: String = "",
        bypassQuietAndCap: Boolean = false,
        countsTowardCap: Boolean = !bypassQuietAndCap,
        silent: Boolean = true,
        isTestPreview: Boolean = false
    ): DeliveryDecision {
        val appContext = context.applicationContext
        val prefsStore = LocalPreferences(appContext)
        val prefs = prefsStore.notificationPrefsFlow.first()
        val timer = prefsStore.timerStateFlow.first()
        val nowMs = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val todayKey = DateUtils.todayKey()
        val focusActive = timer.running && !timer.paused && timer.phase == "FOCUS"

        val decision = if (isTestPreview) {
            DeliveryDecision.ALLOW
        } else {
            NotificationPolicyEngine.evaluateDelivery(
                prefs = prefs,
                category = category,
                todayKey = todayKey,
                minuteOfDay = minuteOfDay,
                isFocusSessionActive = focusActive,
                dedupKey = dedupKey,
                bypassQuietAndCap = bypassQuietAndCap
            )
        }
        if (decision != DeliveryDecision.ALLOW) return decision

        val alertId = "alert_${UUID.randomUUID().toString().take(8)}"
        val record = AlertRecord(
            id = alertId,
            category = category,
            title = title,
            body = body,
            createdAtEpochMs = nowMs,
            unread = true,
            primaryAction = primaryAction,
            actionLabel = primaryAction.defaultLabel,
            targetId = targetId,
            targetTitle = targetTitle,
            durationMinutes = durationMinutes
        )

        // Always record in Alert Center if allowed by policy (even if OS permission isn't granted yet).
        prefsStore.recordAlertAndDelivery(
            record = record,
            todayKey = todayKey,
            dedupKey = if (isTestPreview) "" else dedupKey,
            countsTowardCap = if (isTestPreview) false else countsTowardCap
        )

        if (!hasNotificationPermission(appContext)) return decision
        ensureAllChannels(appContext)

        val contentPi = buildActivityPendingIntent(
            context = appContext,
            requestCode = notificationId * 10 + 1,
            action = primaryAction,
            alertId = alertId,
            taskId = targetId,
            title = targetTitle,
            durationMinutes = durationMinutes
        )

        val builder = NotificationCompat.Builder(appContext, category.channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setSilent(silent)
            .setContentIntent(contentPi)
            .setCategory(
                when (category) {
                    NotificationCategory.FOCUS -> NotificationCompat.CATEGORY_PROGRESS
                    NotificationCategory.TASKS_SCHEDULES -> NotificationCompat.CATEGORY_EVENT
                    NotificationCategory.STREAK_WILLPOWER -> NotificationCompat.CATEGORY_REMINDER
                    NotificationCategory.SHIELD_LIMITS -> NotificationCompat.CATEGORY_STATUS
                }
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        if (primaryAction != AlertActionType.NONE) {
            builder.addAction(0, primaryAction.defaultLabel, contentPi)
        }
        if (secondaryAction != null && secondaryAction != AlertActionType.NONE) {
            val secPi = if (secondaryAction == AlertActionType.SNOOZE_15) {
                buildSnoozePendingIntent(
                    context = appContext,
                    requestCode = notificationId * 10 + 2,
                    notificationId = notificationId,
                    title = targetTitle,
                    durationMinutes = durationMinutes,
                    taskId = targetId
                )
            } else {
                buildActivityPendingIntent(
                    context = appContext,
                    requestCode = notificationId * 10 + 2,
                    action = secondaryAction,
                    alertId = alertId,
                    taskId = targetId,
                    title = targetTitle,
                    durationMinutes = durationMinutes
                )
            }
            builder.addAction(0, secondaryAction.defaultLabel, secPi)
        }

        appContext.getSystemService(NotificationManager::class.java)
            ?.notify(notificationId, builder.build())

        return decision
    }

    suspend fun postTestPreview(context: Context): Boolean {
        postAlert(
            context = context,
            category = NotificationCategory.TASKS_SCHEDULES,
            title = "Quiet check-in · Preview",
            body = "Calm wording, gentle delivery, and one-tap actions — right when you need them.",
            notificationId = NOTIF_ID_TEST,
            primaryAction = AlertActionType.START_FOCUS_25,
            secondaryAction = AlertActionType.SNOOZE_15,
            targetTitle = "Calm Preview",
            durationMinutes = 25,
            bypassQuietAndCap = true,
            countsTowardCap = false,
            silent = false,
            isTestPreview = true
        )
        return hasNotificationPermission(context)
    }

    suspend fun postTaskOrScheduleReminder(
        context: Context,
        title: String,
        body: String,
        durationMinutes: Int,
        taskId: String = "",
        dedupKey: String = ""
    ): DeliveryDecision = postAlert(
        context = context,
        category = NotificationCategory.TASKS_SCHEDULES,
        title = title,
        body = body,
        notificationId = NOTIF_ID_TASK_SCHEDULE,
        primaryAction = if (taskId.isNotBlank()) AlertActionType.START_FOCUS_25 else AlertActionType.OPEN_FOCUS,
        secondaryAction = AlertActionType.SNOOZE_15,
        targetId = taskId,
        targetTitle = title,
        durationMinutes = durationMinutes,
        dedupKey = dedupKey
    )

    suspend fun postStreakProtection(
        context: Context,
        streakDays: Int,
        todayKey: String
    ): DeliveryDecision {
        val label = if (streakDays == 1) "1-day" else "$streakDays-day"
        return postAlert(
            context = context,
            category = NotificationCategory.STREAK_WILLPOWER,
            title = "Keep your $label streak alive",
            body = "A calm 5-minute starter tonight protects your momentum — no pressure to do more.",
            notificationId = NOTIF_ID_STREAK,
            primaryAction = AlertActionType.START_ZERO_RISK_5,
            secondaryAction = AlertActionType.OPEN_FOCUS,
            targetTitle = "Streak starter",
            durationMinutes = 5,
            dedupKey = "streak_protect_$todayKey"
        )
    }

    suspend fun postAppQuotaAlert(
        context: Context,
        blocklistId: String,
        title: String,
        body: String,
        dedupKey: String
    ): DeliveryDecision = postAlert(
        context = context,
        category = NotificationCategory.SHIELD_LIMITS,
        title = title,
        body = body,
        notificationId = NOTIF_ID_SHIELD_BASE + (blocklistId.hashCode() and 0x7F),
        primaryAction = AlertActionType.OPEN_SHIELD,
        secondaryAction = AlertActionType.START_ZERO_RISK_5,
        targetId = blocklistId,
        targetTitle = title,
        dedupKey = dedupKey
    )

    fun scheduleNextTaskOrScheduleReminder(context: Context, target: ScheduledReminderTarget?) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val existingPi = reminderAlarmPendingIntent(context, title = "", subtitle = "", durationMinutes = 25, taskId = "", id = "")
        runCatching { am.cancel(existingPi) }
        if (target == null) return
        val pi = reminderAlarmPendingIntent(
            context = context,
            title = target.title,
            subtitle = target.subtitle,
            durationMinutes = target.durationMinutes,
            taskId = target.taskId,
            id = target.id
        )
        val triggerMs = target.triggerEpochMs.coerceAtLeast(System.currentTimeMillis() + 15_000L)
        runCatching {
            am.setWindow(AlarmManager.RTC_WAKEUP, triggerMs, WINDOW_MS, pi)
        }
    }

    fun cancelTaskOrScheduleReminder(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching {
            am.cancel(reminderAlarmPendingIntent(context, "", "", 25, "", ""))
        }
    }

    fun scheduleSnoozeReminder(
        context: Context,
        title: String,
        durationMinutes: Int,
        taskId: String = "",
        snoozeMinutes: Int = NotificationPolicyEngine.SNOOZE_MINUTES
    ) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, CadenceReminderReceiver::class.java).apply {
            action = CadenceReminderReceiver.ACTION_FIRE_SNOOZED
            putExtra(EXTRA_TARGET_TITLE, title)
            putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
            putExtra(EXTRA_TASK_ID, taskId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_SNOOZE_RC,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMs = System.currentTimeMillis() + snoozeMinutes.coerceIn(5, 60) * 60_000L
        runCatching {
            am.cancel(pi)
            am.setWindow(AlarmManager.RTC_WAKEUP, triggerMs, 2 * 60_000L, pi)
        }
    }

    fun scheduleDailyStreakCheck(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerMs = NotificationPolicyEngine.nextStreakCheckEpochMs(System.currentTimeMillis())
        val pi = streakAlarmPendingIntent(context)
        runCatching {
            am.cancel(pi)
            am.setWindow(AlarmManager.RTC_WAKEUP, triggerMs, 15 * 60_000L, pi)
        }
    }

    fun cancelDailyStreakCheck(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching { am.cancel(streakAlarmPendingIntent(context)) }
    }

    fun dismissNotification(context: Context, notificationId: Int) {
        context.getSystemService(NotificationManager::class.java)?.cancel(notificationId)
    }

    fun notifActionKeyFor(action: AlertActionType): String = when (action) {
        AlertActionType.OPEN_FOCUS -> FocusTimerService.ACTION_OPEN_FOCUS
        AlertActionType.START_FOCUS_25 -> ACTION_NOTIF_START_TASK_FOCUS
        AlertActionType.START_ZERO_RISK_5 -> WillpowerNudgeScheduler.ACTION_START_ZERO_RISK_STARTER
        AlertActionType.START_BREAK -> ACTION_NOTIF_START_BREAK
        AlertActionType.SAVE_STAMP -> ACTION_NOTIF_SAVE_STAMP
        AlertActionType.OPEN_SHIELD -> ACTION_NOTIF_OPEN_SHIELD
        AlertActionType.OPEN_PLANNER -> ACTION_NOTIF_OPEN_PLANNER
        AlertActionType.MARK_TASK_DONE -> ACTION_NOTIF_OPEN_PLANNER
        AlertActionType.SNOOZE_15 -> ""
        AlertActionType.NONE -> FocusTimerService.ACTION_OPEN_FOCUS
    }

    private fun buildActivityPendingIntent(
        context: Context,
        requestCode: Int,
        action: AlertActionType,
        alertId: String,
        taskId: String,
        title: String,
        durationMinutes: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(FocusTimerService.EXTRA_NOTIF_ACTION, notifActionKeyFor(action))
            putExtra(EXTRA_ALERT_ID, alertId)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TARGET_TITLE, title)
            putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildSnoozePendingIntent(
        context: Context,
        requestCode: Int,
        notificationId: Int,
        title: String,
        durationMinutes: Int,
        taskId: String
    ): PendingIntent {
        val intent = Intent(context, CadenceReminderReceiver::class.java).apply {
            action = CadenceReminderReceiver.ACTION_SNOOZE_15M
            putExtra(CadenceReminderReceiver.EXTRA_NOTIF_ID, notificationId)
            putExtra(EXTRA_TARGET_TITLE, title)
            putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
            putExtra(EXTRA_TASK_ID, taskId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun reminderAlarmPendingIntent(
        context: Context,
        title: String,
        subtitle: String,
        durationMinutes: Int,
        taskId: String,
        id: String
    ): PendingIntent {
        val intent = Intent(context, CadenceReminderReceiver::class.java).apply {
            action = CadenceReminderReceiver.ACTION_FIRE_REMINDER
            putExtra(EXTRA_TARGET_TITLE, title)
            putExtra(EXTRA_DURATION_MINUTES, durationMinutes)
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(CadenceReminderReceiver.EXTRA_SUBTITLE, subtitle)
            putExtra(CadenceReminderReceiver.EXTRA_REMINDER_ID, id)
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_TASK_SCHEDULE_RC,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun streakAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, CadenceReminderReceiver::class.java).apply {
            action = CadenceReminderReceiver.ACTION_FIRE_STREAK_CHECK
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_STREAK_CHECK_RC,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
