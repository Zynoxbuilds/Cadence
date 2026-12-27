package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * Play-Policy compliant Home-Screen Focus Widget.
 * Launches MainActivity directly into Focus Timer or Stopwatch mode (avoids background FGS start errors).
 */
class CadenceFocusWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        val focusedMin = prefs.getInt(KEY_TODAY_MIN, 0)
        val goalMin = prefs.getInt(KEY_GOAL_MIN, 120).coerceAtLeast(1)
        val streak = prefs.getInt(KEY_STREAK, 0)
        val pct = ((focusedMin * 100) / goalMin).coerceIn(0, 100)

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_cadence_focus)
            views.setTextViewText(R.id.widget_title, "Cadence Focus")
            views.setTextViewText(R.id.widget_stats, "${focusedMin}m / ${goalMin}m · ${streak}d streak")
            views.setProgressBar(R.id.widget_progress, 100, pct, false)

            val launchFocus = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(FocusTimerService.EXTRA_NOTIF_ACTION, ACTION_WIDGET_OPEN_FOCUS)
            }
            val focusPi = PendingIntent.getActivity(
                context, id * 10 + 1, launchFocus, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val launchStopwatch = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(FocusTimerService.EXTRA_NOTIF_ACTION, ACTION_WIDGET_OPEN_STOPWATCH)
            }
            val stopwatchPi = PendingIntent.getActivity(
                context, id * 10 + 2, launchStopwatch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.widget_root, focusPi)
            views.setOnClickPendingIntent(R.id.widget_start_btn, focusPi)
            views.setOnClickPendingIntent(R.id.widget_stopwatch_btn, stopwatchPi)
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    companion object {
        const val ACTION_WIDGET_OPEN_FOCUS = "OPEN_FOCUS"
        const val ACTION_WIDGET_OPEN_STOPWATCH = "OPEN_STOPWATCH"

        private const val WIDGET_PREFS = "cadence_widget_cache"
        private const val KEY_TODAY_MIN = "today_min"
        private const val KEY_GOAL_MIN = "goal_min"
        private const val KEY_STREAK = "streak"

        fun updateWidgetCache(context: Context, todayMinutes: Int, goalMinutes: Int, streakDays: Int) {
            context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit()
                .putInt(KEY_TODAY_MIN, todayMinutes)
                .putInt(KEY_GOAL_MIN, goalMinutes)
                .putInt(KEY_STREAK, streakDays)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CadenceFocusWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, CadenceFocusWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
