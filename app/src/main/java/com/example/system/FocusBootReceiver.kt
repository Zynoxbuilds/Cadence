package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.FocusTimerMode
import com.example.data.LocalPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restores active focus session state notifications after device reboot or app update.
 * Uses persisted epoch timestamps so remaining duration remains accurate.
 */
class FocusBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = LocalPreferences(context.applicationContext)
                val timer = prefs.timerStateFlow.first()
                if (timer.running && !timer.paused) {
                    val isStopwatch = timer.timerMode == FocusTimerMode.STOPWATCH.name
                    if (isStopwatch || timer.endEpochMs > System.currentTimeMillis()) {
                        runCatching {
                            FocusTimerService.start(
                                context = context.applicationContext,
                                endEpochMs = timer.endEpochMs,
                                subject = timer.subjectName,
                                phase = when (timer.phase) {
                                    "SHORT_BREAK" -> "Short Break"
                                    "LONG_BREAK" -> "Long Break"
                                    else -> "Focus"
                                },
                                timerMode = timer.timerMode,
                                startedEpochMs = timer.startedEpochMs
                            )
                        }
                    } else {
                        FocusTimerService.postCompletionNotification(
                            context = context.applicationContext,
                            phase = "Focus",
                            subject = timer.subjectName
                        )
                    }
                }
                if (prefs.willpowerNudgeEnabledFlow.first()) {
                    val useAuto = prefs.willpowerUseAutoWindowFlow.first()
                    val targetHour = if (useAuto) {
                        prefs.detectedDipHourFlow.first()
                    } else {
                        prefs.willpowerCustomHourFlow.first()
                    }
                    WillpowerNudgeScheduler.scheduleDailyNudge(context.applicationContext, targetHour)
                }
                if (prefs.calendarSyncEnabledFlow.first() &&
                    prefs.calendarAutoShieldEnabledFlow.first() &&
                    CalendarSyncHelper.hasReadCalendarPermission(context.applicationContext)
                ) {
                    val now = System.currentTimeMillis()
                    val keywords = com.example.domain.CalendarFocusEngine.parseKeywords(prefs.calendarKeywordsFlow.first())
                    val events = CalendarSyncHelper.loadUpcomingEvents(context.applicationContext, nowEpochMs = now)
                    val blocks = com.example.domain.CalendarFocusEngine.matchFocusBlocks(events, keywords, now)
                    val next = com.example.domain.CalendarFocusEngine.nextReminderBlock(blocks, now)
                    CalendarBlockScheduler.scheduleNextBlockReminder(context.applicationContext, next)
                }
                val notifPrefs = prefs.notificationPrefsFlow.first()
                if (notifPrefs.masterEnabled && notifPrefs.streakWillpowerEnabled) {
                    CadenceNotificationCenter.scheduleDailyStreakCheck(context.applicationContext)
                }
                if (notifPrefs.masterEnabled && notifPrefs.tasksSchedulesEnabled) {
                    val cachedNext = prefs.cachedNextReminderFlow.first()
                    if (cachedNext != null && cachedNext.triggerEpochMs > System.currentTimeMillis() + 30_000L) {
                        CadenceNotificationCenter.scheduleNextTaskOrScheduleReminder(context.applicationContext, cachedNext)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
