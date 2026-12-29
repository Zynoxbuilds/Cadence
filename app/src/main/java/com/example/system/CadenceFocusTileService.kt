package com.example.system

import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.QuickTileFormatter
import com.example.domain.QuickTileSnapshot

/**
 * Play-Policy compliant Quick Settings Tile for one-tap focus entry.
 * Launches MainActivity in foreground (avoids background foreground-service start restrictions)
 * and reflects live timer state from a lightweight SharedPreferences cache.
 */
class CadenceFocusTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val display = QuickTileFormatter.formatDisplay(
            snapshot = readCache(this),
            nowEpochMs = System.currentTimeMillis()
        )
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(FocusTimerService.EXTRA_NOTIF_ACTION, display.targetAction)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                TILE_REQUEST_CODE,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(launchIntent)
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val display = QuickTileFormatter.formatDisplay(
            snapshot = readCache(this),
            nowEpochMs = System.currentTimeMillis()
        )
        tile.state = if (display.isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = display.label
        tile.icon = Icon.createWithResource(this, R.drawable.ic_qs_cadence_focus)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = display.subtitle
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tile.stateDescription = "${display.label}. ${display.subtitle}"
        }
        tile.updateTile()
    }

    companion object {
        private const val PREFS_NAME = "cadence_qs_tile_cache"
        private const val KEY_RUNNING = "running"
        private const val KEY_PAUSED = "paused"
        private const val KEY_STOPWATCH = "is_stopwatch"
        private const val KEY_END_EPOCH = "end_epoch_ms"
        private const val KEY_STARTED_EPOCH = "started_epoch_ms"
        private const val KEY_REM_OR_ELAPSED = "rem_or_elapsed_ms"
        private const val KEY_PHASE = "phase_label"
        private const val KEY_SUBJECT = "subject_name"
        private const val TILE_REQUEST_CODE = 7201

        fun updateTileCache(
            context: Context,
            snapshot: QuickTileSnapshot
        ) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_RUNNING, snapshot.running)
                .putBoolean(KEY_PAUSED, snapshot.paused)
                .putBoolean(KEY_STOPWATCH, snapshot.isStopwatch)
                .putLong(KEY_END_EPOCH, snapshot.endEpochMs)
                .putLong(KEY_STARTED_EPOCH, snapshot.startedEpochMs)
                .putLong(KEY_REM_OR_ELAPSED, snapshot.remainingOrElapsedMs)
                .putString(KEY_PHASE, snapshot.phaseLabel)
                .putString(KEY_SUBJECT, snapshot.subjectName)
                .apply()

            runCatching {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, CadenceFocusTileService::class.java)
                )
            }
        }

        fun readCache(context: Context): QuickTileSnapshot {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val running = prefs.getBoolean(KEY_RUNNING, false)
            val endEpoch = prefs.getLong(KEY_END_EPOCH, 0L)
            val isStopwatch = prefs.getBoolean(KEY_STOPWATCH, false)
            val paused = prefs.getBoolean(KEY_PAUSED, false)
            val expiredCountdown = running && !paused && !isStopwatch && endEpoch > 0L && endEpoch <= System.currentTimeMillis()
            return if (expiredCountdown) {
                QuickTileSnapshot(running = false)
            } else {
                QuickTileSnapshot(
                    running = running,
                    paused = paused,
                    isStopwatch = isStopwatch,
                    endEpochMs = endEpoch,
                    startedEpochMs = prefs.getLong(KEY_STARTED_EPOCH, 0L),
                    remainingOrElapsedMs = prefs.getLong(KEY_REM_OR_ELAPSED, 0L),
                    phaseLabel = prefs.getString(KEY_PHASE, "Focus") ?: "Focus",
                    subjectName = prefs.getString(KEY_SUBJECT, "Study") ?: "Study"
                )
            }
        }

        fun requestPinTile(
            context: Context,
            onMessage: (String) -> Unit
        ) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                onMessage("Swipe down twice, tap Edit, and drag Cadence Focus into Quick Settings.")
                return
            }
            val sbm = context.getSystemService(StatusBarManager::class.java)
            if (sbm == null) {
                onMessage("Open Quick Settings edit mode to add Cadence Focus.")
                return
            }
            val component = ComponentName(context, CadenceFocusTileService::class.java)
            val icon = Icon.createWithResource(context, R.drawable.ic_qs_cadence_focus)
            sbm.requestAddTileService(
                component,
                context.getString(R.string.qs_tile_focus_label),
                icon,
                ContextCompat.getMainExecutor(context)
            ) { resultCode ->
                val message = when (resultCode) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                        "Cadence Focus tile added to Quick Settings."
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                        "Cadence Focus is already in your Quick Settings."
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED ->
                        "No worries — you can add it anytime from Quick Settings edit."
                    else ->
                        "Open Quick Settings edit mode to add Cadence Focus."
                }
                onMessage(message)
            }
        }
    }
}
