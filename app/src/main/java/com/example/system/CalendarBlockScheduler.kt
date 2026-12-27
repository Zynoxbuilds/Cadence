package com.example.system

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.CalendarFocusBlock
import com.example.domain.CalendarFocusEngine

/**
 * Policy-compliant inexact scheduler for Calendar Focus-Block quiet reminders.
 * Uses AlarmManager.setWindow (no SCHEDULE_EXACT_ALARM permission required) and
 * provides a one-tap "Start Shield" action into Cadence's Focus screen.
 */
object CalendarBlockScheduler {
    const val CHANNEL_CALENDAR_ID = "cadence_calendar_blocks"
    const val ACTION_START_CALENDAR_BLOCK = "START_CALENDAR_BLOCK"
    const val ACTION_FIRE_CALENDAR_BLOCK = "com.example.calendar.FIRE_BLOCK_REMINDER"
    const val EXTRA_BLOCK_TITLE = "extra_cal_block_title"
    const val EXTRA_BLOCK_MINUTES = "extra_cal_block_minutes"

    private const val NOTIFICATION_ID = 4301
    private const val ALARM_REQUEST_CODE = 4302
    private const val CONTENT_PI_REQUEST_CODE = 4303
    private const val WINDOW_LENGTH_MS = 5 * 60_000L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_CALENDAR_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_CALENDAR_ID,
                        context.getString(R.string.calendar_notification_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = context.getString(R.string.calendar_notification_channel_desc)
                        enableVibration(false)
                        setShowBadge(false)
                    }
                )
            }
        }
    }

    fun scheduleNextBlockReminder(context: Context, block: CalendarFocusBlock?) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val existingPi = alarmPendingIntent(context, title = "", minutes = 25)
        runCatching { am.cancel(existingPi) }
        if (block == null) return

        val triggerMs = (block.event.startEpochMs - 60_000L).coerceAtLeast(System.currentTimeMillis() + 10_000L)
        val pi = alarmPendingIntent(
            context = context,
            title = CalendarFocusEngine.cleanBlockTitle(block.event.title),
            minutes = block.durationMinutes
        )
        runCatching {
            am.setWindow(AlarmManager.RTC_WAKEUP, triggerMs, WINDOW_LENGTH_MS, pi)
        }
    }

    fun cancelReminder(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching { am.cancel(alarmPendingIntent(context, title = "", minutes = 25)) }
    }

    fun postBlockReminderNotification(
        context: Context,
        title: String,
        durationMinutes: Int
    ): Boolean {
        if (!WillpowerNudgeScheduler.hasNotificationPermission(context)) return false
        ensureChannel(context)

        val cleanTitle = CalendarFocusEngine.cleanBlockTitle(title)
        val clampedMins = durationMinutes.coerceIn(
            CalendarFocusEngine.MIN_BLOCK_MINUTES,
            CalendarFocusEngine.MAX_BLOCK_MINUTES
        )

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(FocusTimerService.EXTRA_NOTIF_ACTION, ACTION_START_CALENDAR_BLOCK)
            putExtra(EXTRA_BLOCK_TITLE, cleanTitle)
            putExtra(EXTRA_BLOCK_MINUTES, clampedMins)
        }
        val pi = PendingIntent.getActivity(
            context,
            CONTENT_PI_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "${clampedMins}m Focus Block starting soon. Tap to open Focus with Shield ready."
        val notif = NotificationCompat.Builder(context, CHANNEL_CALENDAR_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(cleanTitle)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setSilent(true)
            .setContentIntent(pi)
            .addAction(0, "Start Shield", pi)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        context.getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notif)
        return true
    }

    private fun alarmPendingIntent(
        context: Context,
        title: String,
        minutes: Int
    ): PendingIntent {
        val intent = Intent(context, CalendarBlockReceiver::class.java).apply {
            action = ACTION_FIRE_CALENDAR_BLOCK
            putExtra(EXTRA_BLOCK_TITLE, title)
            putExtra(EXTRA_BLOCK_MINUTES, minutes)
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
