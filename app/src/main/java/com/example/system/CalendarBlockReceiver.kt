package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.LocalPreferences
import com.example.domain.CalendarFocusEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Publishes a quiet Focus-Block reminder when a synced calendar block begins,
 * then chains the next upcoming matching calendar block.
 */
class CalendarBlockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != CalendarBlockScheduler.ACTION_FIRE_CALENDAR_BLOCK) return
        val appContext = context.applicationContext
        val title = intent.getStringExtra(CalendarBlockScheduler.EXTRA_BLOCK_TITLE).orEmpty()
        val minutes = intent.getIntExtra(CalendarBlockScheduler.EXTRA_BLOCK_MINUTES, 25)
        val pending = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = LocalPreferences(appContext)
                val syncEnabled = prefs.calendarSyncEnabledFlow.first()
                val autoShieldEnabled = prefs.calendarAutoShieldEnabledFlow.first()
                if (!syncEnabled || !autoShieldEnabled || !CalendarSyncHelper.hasReadCalendarPermission(appContext)) {
                    return@launch
                }

                val timer = prefs.timerStateFlow.first()
                if (!timer.running && title.isNotBlank()) {
                    val cleanTitle = CalendarFocusEngine.cleanBlockTitle(title)
                    val clampedMins = minutes.coerceIn(
                        CalendarFocusEngine.MIN_BLOCK_MINUTES,
                        CalendarFocusEngine.MAX_BLOCK_MINUTES
                    )
                    CadenceNotificationCenter.postAlert(
                        context = appContext,
                        category = com.example.domain.NotificationCategory.TASKS_SCHEDULES,
                        title = cleanTitle,
                        body = "${clampedMins}m Focus Block starting soon. Tap to open Focus with Shield ready.",
                        notificationId = 4301,
                        primaryAction = com.example.domain.AlertActionType.START_FOCUS_25,
                        secondaryAction = com.example.domain.AlertActionType.SNOOZE_15,
                        targetTitle = cleanTitle,
                        durationMinutes = clampedMins,
                        dedupKey = "cal_${cleanTitle}_${com.example.core.DateUtils.todayKey()}"
                    )
                }

                // Chain next future block so reminders keep rolling without polling services.
                val now = System.currentTimeMillis()
                val keywords = CalendarFocusEngine.parseKeywords(prefs.calendarKeywordsFlow.first())
                val events = CalendarSyncHelper.loadUpcomingEvents(appContext, nowEpochMs = now)
                val blocks = CalendarFocusEngine.matchFocusBlocks(events, keywords, now)
                val next = CalendarFocusEngine.nextReminderBlock(blocks, now + 60_000L)
                CalendarBlockScheduler.scheduleNextBlockReminder(appContext, next)
            } finally {
                pending.finish()
            }
        }
    }
}
