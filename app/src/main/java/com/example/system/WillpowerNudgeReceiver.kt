package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.DateUtils
import com.example.data.LocalPreferences
import com.example.domain.WillpowerDipEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Evaluates smart suppression rules when a daily willpower-dip window arrives,
 * posts at most one quiet notification per day, and schedules the next day's window.
 */
class WillpowerNudgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != WillpowerNudgeScheduler.ACTION_FIRE_WILLPOWER_NUDGE) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val prefs = LocalPreferences(appContext)
                val enabled = prefs.willpowerNudgeEnabledFlow.first()
                val useAuto = prefs.willpowerUseAutoWindowFlow.first()
                val customHour = prefs.willpowerCustomHourFlow.first()
                val detectedHour = prefs.detectedDipHourFlow.first()
                val targetHour = if (useAuto) detectedHour else customHour

                if (enabled) {
                    val timer = prefs.timerStateFlow.first()
                    val lastNudgeDate = prefs.lastWillpowerNudgeDateFlow.first()
                    val lastCompletedMs = prefs.lastCompletedFocusEpochFlow.first()
                    val todayKey = DateUtils.todayKey()
                    val minutesSinceCompleted = if (lastCompletedMs > 0L) {
                        ((System.currentTimeMillis() - lastCompletedMs) / 60_000L).toInt().coerceAtLeast(0)
                    } else null

                    val shouldSend = WillpowerDipEngine.shouldSendQuietNudge(
                        enabled = enabled,
                        isTimerRunning = timer.running,
                        todayKey = todayKey,
                        lastNudgeDateKey = lastNudgeDate,
                        minutesSinceLastCompleted = minutesSinceCompleted
                    )
                    if (shouldSend) {
                        val windowLabel = WillpowerDipEngine.formatWindowLabel(targetHour, (targetHour + 2) % 24)
                        val posted = WillpowerNudgeScheduler.postQuietDipNotification(
                            context = appContext,
                            windowLabel = windowLabel,
                            isPreview = false
                        )
                        if (posted) {
                            prefs.setLastWillpowerNudgeDate(todayKey)
                        }
                    }
                    WillpowerNudgeScheduler.scheduleDailyNudge(appContext, targetHour)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
