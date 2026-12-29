package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FocusTimerMode
import com.example.domain.QuickTileSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class FocusTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var endEpochMs: Long = 0L
    private var startedEpochMs: Long = 0L
    private var isStopwatch: Boolean = false
    private var subjectName: String = "Study"
    private var phaseLabel: String = "Focus"
    private var isPaused: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannels(this)
        when (intent?.action) {
            ACTION_START -> {
                endEpochMs = intent.getLongExtra(EXTRA_END_EPOCH_MS, 0L)
                startedEpochMs = intent.getLongExtra(EXTRA_STARTED_EPOCH_MS, System.currentTimeMillis())
                isStopwatch = intent.getBooleanExtra(EXTRA_IS_STOPWATCH, false)
                subjectName = intent.getStringExtra(EXTRA_SUBJECT) ?: "Study"
                phaseLabel = intent.getStringExtra(EXTRA_PHASE) ?: "Focus"
                isPaused = false
                CadenceFocusTileService.updateTileCache(
                    this,
                    QuickTileSnapshot(
                        running = true,
                        paused = false,
                        isStopwatch = isStopwatch,
                        endEpochMs = endEpochMs,
                        startedEpochMs = startedEpochMs,
                        phaseLabel = phaseLabel,
                        subjectName = subjectName
                    )
                )
                startForegroundSafe(buildNotification(formatCurrentTick(), paused = false))
                startTicker()
            }
            ACTION_UPDATE_PAUSED -> {
                isPaused = true
                tickJob?.cancel()
                val remMs = intent.getLongExtra(EXTRA_REMAINING_MS, 0L)
                CadenceFocusTileService.updateTileCache(
                    this,
                    QuickTileSnapshot(
                        running = true,
                        paused = true,
                        isStopwatch = isStopwatch,
                        remainingOrElapsedMs = remMs,
                        phaseLabel = phaseLabel,
                        subjectName = subjectName
                    )
                )
                val notif = buildNotification(formatMs(remMs) + " · Paused", paused = true)
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(NOTIFICATION_ID, notif)
            }
            ACTION_STOP -> {
                tickJob?.cancel()
                CadenceFocusTileService.updateTileCache(this, QuickTileSnapshot(running = false))
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            val nm = getSystemService(NotificationManager::class.java)
            while (!isPaused) {
                if (isStopwatch) {
                    val elapsed = (System.currentTimeMillis() - startedEpochMs).coerceAtLeast(0L)
                    nm?.notify(NOTIFICATION_ID, buildNotification(formatMs(elapsed) + " elapsed", paused = false))
                } else {
                    val rem = (endEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    nm?.notify(NOTIFICATION_ID, buildNotification(formatMs(rem), paused = false))
                    if (rem <= 0L) {
                        StrictLockBridge.clearExpiredFocusLock()
                        CadenceFocusTileService.updateTileCache(this@FocusTimerService, QuickTileSnapshot(running = false))
                        postCompletionNotification(this@FocusTimerService, phaseLabel, subjectName)
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        break
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun formatCurrentTick(): String = if (isStopwatch) {
        formatMs((System.currentTimeMillis() - startedEpochMs).coerceAtLeast(0L)) + " elapsed"
    } else {
        formatMs((endEpochMs - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    private fun actionPendingIntent(requestCode: Int, actionKey: String): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIF_ACTION, actionKey)
        }
        return PendingIntent.getActivity(
            this, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(statusText: String, paused: Boolean = false): Notification {
        val openPi = actionPendingIntent(0, ACTION_OPEN_FOCUS)
        val togglePi = actionPendingIntent(1, if (paused) ACTION_NOTIF_RESUME else ACTION_NOTIF_PAUSE)
        val finishPi = actionPendingIntent(2, ACTION_NOTIF_FINISH)
        return NotificationCompat.Builder(this, CHANNEL_FOCUS_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$phaseLabel · $subjectName")
            .setContentText(statusText)
            .setOngoing(!paused)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, if (paused) "Resume" else "Pause", togglePi)
            .addAction(0, "Finish", finishPi)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_FOCUS_ID = "cadence_focus_timer"
        const val CHANNEL_NUDGE_ID = "cadence_focus_nudges"
        private const val NOTIFICATION_ID = 4101
        private const val COMPLETION_NOTIFICATION_ID = 4102
        private val serviceIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        const val ACTION_START = "com.example.focus.START"
        const val ACTION_UPDATE_PAUSED = "com.example.focus.PAUSED"
        const val ACTION_STOP = "com.example.focus.STOP"
        const val ACTION_OPEN_FOCUS = "OPEN_FOCUS"
        const val ACTION_NOTIF_PAUSE = "PAUSE_FOCUS"
        const val ACTION_NOTIF_RESUME = "RESUME_FOCUS"
        const val ACTION_NOTIF_FINISH = "FINISH_FOCUS"
        const val EXTRA_END_EPOCH_MS = "end_epoch_ms"
        const val EXTRA_STARTED_EPOCH_MS = "started_epoch_ms"
        const val EXTRA_IS_STOPWATCH = "is_stopwatch"
        const val EXTRA_REMAINING_MS = "remaining_ms"
        const val EXTRA_SUBJECT = "subject"
        const val EXTRA_PHASE = "phase"
        const val EXTRA_NOTIF_ACTION = "notif_action"

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(NotificationManager::class.java) ?: return
                if (nm.getNotificationChannel(CHANNEL_FOCUS_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_FOCUS_ID,
                            context.getString(R.string.focus_notification_channel_name),
                            NotificationManager.IMPORTANCE_LOW
                        ).apply {
                            description = context.getString(R.string.focus_notification_channel_desc)
                        }
                    )
                }
                if (nm.getNotificationChannel(CHANNEL_NUDGE_ID) == null) {
                    nm.createNotificationChannel(
                        NotificationChannel(
                            CHANNEL_NUDGE_ID,
                            context.getString(R.string.nudge_notification_channel_name),
                            NotificationManager.IMPORTANCE_DEFAULT
                        ).apply {
                            description = context.getString(R.string.nudge_notification_channel_desc)
                        }
                    )
                }
            }
        }

        fun postCompletionNotification(context: Context, phase: String, subject: String) {
            val appContext = context.applicationContext
            ensureChannels(appContext)
            val isFocusPhase = phase.equals("Focus", ignoreCase = true)
            val title = "$phase complete"
            val body = if (isFocusPhase) {
                "$subject finished. Save your session stamp or take a quiet break."
            } else {
                "Break finished. Ready to ease back into calm focus?"
            }
            serviceIoScope.launch {
                val prefsStore = com.example.data.LocalPreferences(appContext)
                val prefs = runCatching { prefsStore.notificationPrefsFlow.first() }.getOrNull()
                if (prefs != null && (!prefs.masterEnabled || !prefs.focusEnabled)) {
                    return@launch
                }
                if (CadenceNotificationCenter.hasNotificationPermission(appContext)) {
                    val openIntent = Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_NOTIF_ACTION, if (isFocusPhase) CadenceNotificationCenter.ACTION_NOTIF_SAVE_STAMP else ACTION_OPEN_FOCUS)
                    }
                    val pi = PendingIntent.getActivity(
                        appContext, 3, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val breakIntent = Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_NOTIF_ACTION, CadenceNotificationCenter.ACTION_NOTIF_START_BREAK)
                    }
                    val breakPi = PendingIntent.getActivity(
                        appContext, 5, breakIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val builder = NotificationCompat.Builder(appContext, CHANNEL_NUDGE_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(title)
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setAutoCancel(true)
                        .setContentIntent(pi)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    if (isFocusPhase) {
                        builder.addAction(0, "Start break", breakPi)
                        builder.addAction(0, "Save stamp", pi)
                    } else {
                        builder.addAction(0, "Open Focus", pi)
                    }
                    appContext.getSystemService(NotificationManager::class.java)
                        ?.notify(COMPLETION_NOTIFICATION_ID, builder.build())
                }
                runCatching {
                    prefsStore.recordAlertAndDelivery(
                        record = com.example.domain.AlertRecord(
                            id = "alert_complete_${System.currentTimeMillis()}",
                            category = com.example.domain.NotificationCategory.FOCUS,
                            title = title,
                            body = body,
                            createdAtEpochMs = System.currentTimeMillis(),
                            unread = true,
                            primaryAction = if (isFocusPhase) com.example.domain.AlertActionType.START_BREAK else com.example.domain.AlertActionType.OPEN_FOCUS,
                            targetTitle = subject
                        ),
                        todayKey = com.example.core.DateUtils.todayKey(),
                        countsTowardCap = false
                    )
                }
            }
        }

        fun postScheduleReminder(context: Context, title: String, activity: String) {
            val appContext = context.applicationContext
            ensureChannels(appContext)
            serviceIoScope.launch {
                val prefsStore = com.example.data.LocalPreferences(appContext)
                val prefs = runCatching { prefsStore.notificationPrefsFlow.first() }.getOrNull()
                if (prefs != null && (!prefs.masterEnabled || !prefs.tasksSchedulesEnabled)) {
                    return@launch
                }
                if (!CadenceNotificationCenter.hasNotificationPermission(appContext)) return@launch
                val openIntent = Intent(appContext, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(EXTRA_NOTIF_ACTION, ACTION_OPEN_FOCUS)
                }
                val pi = PendingIntent.getActivity(
                    appContext, 4, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(appContext, CHANNEL_NUDGE_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Upcoming: $title")
                    .setContentText("Your scheduled $activity session begins soon.")
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .build()
                appContext.getSystemService(NotificationManager::class.java)
                    ?.notify(title.hashCode(), notif)
            }
        }

        fun start(
            context: Context,
            endEpochMs: Long,
            subject: String,
            phase: String,
            timerMode: String = FocusTimerMode.POMODORO.name,
            startedEpochMs: Long = System.currentTimeMillis()
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_END_EPOCH_MS, endEpochMs)
                putExtra(EXTRA_STARTED_EPOCH_MS, startedEpochMs)
                putExtra(EXTRA_IS_STOPWATCH, timerMode == FocusTimerMode.STOPWATCH.name)
                putExtra(EXTRA_SUBJECT, subject)
                putExtra(EXTRA_PHASE, phase)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun pause(context: Context, remainingMs: Long) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_UPDATE_PAUSED
                putExtra(EXTRA_REMAINING_MS, remainingMs)
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
