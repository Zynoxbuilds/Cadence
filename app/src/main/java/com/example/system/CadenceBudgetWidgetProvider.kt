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
 * Play-Policy compliant Screen-Time Budget Home-Screen Widget.
 * Displays remaining daily screen-time budget and opens Shield directly on tap.
 */
class CadenceBudgetWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val usedMin = prefs.getInt(KEY_USED_MIN, 0)
        val goalMin = prefs.getInt(KEY_GOAL_MIN, 180).coerceAtLeast(1)
        val guardCount = prefs.getInt(KEY_GUARD_COUNT, 0)
        val remaining = (goalMin - usedMin).coerceAtLeast(0)
        val pct = ((usedMin * 100) / goalMin).coerceIn(0, 100)

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_cadence_budget)
            val guardLabel = if (guardCount > 0) "$guardCount guards on" else "Shield ready"
            views.setTextViewText(R.id.budget_widget_title, "Screen-Time Budget")
            views.setTextViewText(
                R.id.budget_widget_value,
                formatBudgetLine(remaining, guardLabel)
            )
            views.setProgressBar(R.id.budget_widget_progress, 100, pct, false)

            val launchShield = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(FocusTimerService.EXTRA_NOTIF_ACTION, ACTION_WIDGET_OPEN_SHIELD)
            }
            val pi = PendingIntent.getActivity(
                context, id + 500, launchShield, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.budget_widget_root, pi)
            views.setOnClickPendingIntent(R.id.budget_widget_shield_btn, pi)
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    companion object {
        const val ACTION_WIDGET_OPEN_SHIELD = "OPEN_SHIELD"
        private const val PREFS = "cadence_budget_widget_cache"
        private const val KEY_USED_MIN = "used_min"
        private const val KEY_GOAL_MIN = "goal_min"
        private const val KEY_GUARD_COUNT = "guard_count"

        fun formatBudgetLine(remainingMinutes: Int, suffix: String): String {
            val time = if (remainingMinutes >= 60) {
                val h = remainingMinutes / 60
                val m = remainingMinutes % 60
                if (m > 0) "${h}h ${m}m left" else "${h}h left"
            } else {
                "${remainingMinutes}m left"
            }
            return "$time · $suffix"
        }

        fun updateCache(context: Context, usedMinutes: Int, goalMinutes: Int, activeGuardCount: Int) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt(KEY_USED_MIN, usedMinutes)
                .putInt(KEY_GOAL_MIN, goalMinutes)
                .putInt(KEY_GUARD_COUNT, activeGuardCount)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CadenceBudgetWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, CadenceBudgetWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }
}
