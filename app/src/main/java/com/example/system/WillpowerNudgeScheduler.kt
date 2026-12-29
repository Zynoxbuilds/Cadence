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
import com.example.domain.WillpowerDipEngine

/**
 * Policy-compliant inexact scheduler and quiet notification publisher for Willpower-Dip Nudges.
 * Uses AlarmManager.setWindow (no SCHEDULE_EXACT_ALARM permission required).
 */
object WillpowerNudgeScheduler {
    const val CHANNEL_WILLPOWER_ID = "cadence_willpower_nudges"
    const val ACTION_START_ZERO_RISK_STARTER = "START_ZERO_RISK_STARTER"
    const val ACTION_FIRE_WILLPOWER_NUDGE = "com.example.willpower.FIRE_NUDGE"
    private const val NOTIFICATION_ID = 4201
    private const val ALARM_REQUEST_CODE = 4202
    private const val WINDOW_LENGTH_MS = 15 * 60_000L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_WILLPOWER_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_WILLPOWER_ID,
                        context.getString(R.string.willpower_notification_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = context.getString(R.string.willpower_notification_channel_desc)
                        enableVibration(false)
                        setShowBadge(false)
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

    fun scheduleDailyNudge(context: Context, targetHour: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val triggerMs = WillpowerDipEngine.nextTriggerEpochMs(targetHour)
        val pi = alarmPendingIntent(context)
        runCatching {
            am.cancel(pi)
            am.setWindow(AlarmManager.RTC_WAKEUP, triggerMs, WINDOW_LENGTH_MS, pi)
        }
    }

    fun cancelDailyNudge(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        runCatching { am.cancel(alarmPendingIntent(context)) }
    }

    fun postQuietDipNotification(
        context: Context,
        windowLabel: String? = null,
        isPreview: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val starterIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(FocusTimerService.EXTRA_NOTIF_ACTION, ACTION_START_ZERO_RISK_STARTER)
        }
        val pi = PendingIntent.getActivity(
            context,
            4203,
            starterIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isPreview) {
            "Energy dipping? Preview nudge"
        } else {
            "Energy dipping? Try 5 calm minutes"
        }
        val body = if (!windowLabel.isNullOrBlank()) {
            "Around $windowLabel, momentum gets harder. Tap to start a 5-min Zero-Risk block — exit anytime and keep your streak."
        } else {
            "Tap to start a 5-min Zero-Risk block. Stop anytime and keep your streak safe."
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_WILLPOWER_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setSilent(!isPreview)
            .setContentIntent(pi)
            .addAction(0, "Start 5m", pi)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        context.getSystemService(NotificationManager::class.java)?.notify(NOTIFICATION_ID, notif)
        return true
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WillpowerNudgeReceiver::class.java).apply {
            action = ACTION_FIRE_WILLPOWER_NUDGE
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
