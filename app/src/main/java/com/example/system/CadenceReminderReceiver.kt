package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.DateUtils
import com.example.data.LocalPreferences
import com.example.domain.GamificationEngine
import com.example.domain.NotificationPolicyEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Handles inexact scheduled task/study-block reminders, daily 8 PM streak protection checks,
 * and background 15-minute snooze actions without launching the app UI.
 */
class CadenceReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val appContext = context.applicationContext

        if (action == ACTION_SNOOZE_15M) {
            val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, 0)
            val title = intent.getStringExtra(CadenceNotificationCenter.EXTRA_TARGET_TITLE).orEmpty()
                .ifBlank { "Study session" }
            val duration = intent.getIntExtra(CadenceNotificationCenter.EXTRA_DURATION_MINUTES, 25)
            val taskId = intent.getStringExtra(CadenceNotificationCenter.EXTRA_TASK_ID).orEmpty()
            if (notifId != 0) CadenceNotificationCenter.dismissNotification(appContext, notifId)
            CadenceNotificationCenter.scheduleSnoozeReminder(
                context = appContext,
                title = title,
                durationMinutes = duration,
                taskId = taskId
            )
            return
        }

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_FIRE_REMINDER -> {
                        val title = intent.getStringExtra(CadenceNotificationCenter.EXTRA_TARGET_TITLE).orEmpty()
                            .ifBlank { "Upcoming study block" }
                        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
                            .ifBlank { "Ready for a calm session whenever you are." }
                        val duration = intent.getIntExtra(CadenceNotificationCenter.EXTRA_DURATION_MINUTES, 25)
                        val taskId = intent.getStringExtra(CadenceNotificationCenter.EXTRA_TASK_ID).orEmpty()
                        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID).orEmpty()
                        CadenceNotificationCenter.postTaskOrScheduleReminder(
                            context = appContext,
                            title = title,
                            body = subtitle,
                            durationMinutes = duration,
                            taskId = taskId,
                            dedupKey = reminderId
                        )
                    }

                    ACTION_FIRE_SNOOZED -> {
                        val title = intent.getStringExtra(CadenceNotificationCenter.EXTRA_TARGET_TITLE).orEmpty()
                            .ifBlank { "Snoozed study block" }
                        val duration = intent.getIntExtra(CadenceNotificationCenter.EXTRA_DURATION_MINUTES, 25)
                        val taskId = intent.getStringExtra(CadenceNotificationCenter.EXTRA_TASK_ID).orEmpty()
                        CadenceNotificationCenter.postTaskOrScheduleReminder(
                            context = appContext,
                            title = "Back to $title",
                            body = "Your 15-minute snooze is up. Ready for ${duration}m of calm focus?",
                            durationMinutes = duration,
                            taskId = taskId,
                            dedupKey = "" // Allow snoozed reminder to fire once
                        )
                    }

                    ACTION_FIRE_STREAK_CHECK -> {
                        val prefsStore = LocalPreferences(appContext)
                        val prefs = prefsStore.notificationPrefsFlow.first()
                        val todayKey = DateUtils.todayKey()
                        val (streakDays, todayMin, snapKey) = prefsStore.cachedStreakSnapshotFlow.first()
                        val effectiveTodayMin = if (snapKey == todayKey) todayMin else 0
                        val shouldSend = NotificationPolicyEngine.shouldSendStreakProtection(
                            currentStreakDays = streakDays,
                            todayFocusedMinutes = effectiveTodayMin,
                            qualifyingThresholdMinutes = GamificationEngine.MIN_QUALIFYING_FOCUS_MINUTES,
                            alreadySentToday = prefs.lastStreakCheckDateKey == todayKey
                        )
                        if (shouldSend) {
                            CadenceNotificationCenter.postStreakProtection(
                                context = appContext,
                                streakDays = streakDays,
                                todayKey = todayKey
                            )
                            prefsStore.setLastStreakCheckDate(todayKey)
                        }
                        if (prefs.masterEnabled && prefs.streakWillpowerEnabled) {
                            CadenceNotificationCenter.scheduleDailyStreakCheck(appContext)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE_REMINDER = "com.example.notifications.FIRE_REMINDER"
        const val ACTION_FIRE_SNOOZED = "com.example.notifications.FIRE_SNOOZED"
        const val ACTION_FIRE_STREAK_CHECK = "com.example.notifications.FIRE_STREAK_CHECK"
        const val ACTION_SNOOZE_15M = "com.example.notifications.SNOOZE_15M"
        const val EXTRA_SUBTITLE = "extra_notif_subtitle"
        const val EXTRA_REMINDER_ID = "extra_notif_reminder_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
