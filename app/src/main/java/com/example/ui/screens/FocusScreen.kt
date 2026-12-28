package com.example.ui.screens

import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.findActivity
import com.example.core.DateUtils
import com.example.data.AmbientPreset
import com.example.data.AmbientScene
import com.example.data.DefaultActivityCategories
import com.example.data.DisciplineMode
import com.example.data.DuoPair
import com.example.data.DurationPickerStyle
import com.example.data.FocusLap
import com.example.data.FocusRoom
import com.example.data.FocusSession
import com.example.data.FocusTimerMode
import com.example.data.LeaderboardEntry
import com.example.data.LocalFocusTimerState
import com.example.data.RoomParticipant
import com.example.data.RoomVisibility
import com.example.data.RoomWave
import com.example.data.SessionStampRecord
import com.example.data.SessionStampStore
import com.example.data.SessionStatus
import com.example.data.TimerVisualStyle
import com.example.system.UsageStatsHelper
import com.example.ui.components.AmbientSceneBackdrop
import com.example.ui.components.AmbientTimerFace
import com.example.ui.components.ActiveZeroRiskBadge
import com.example.domain.AmbientMixRecipe
import com.example.domain.AmbientMixState
import com.example.ui.components.AmbientMixerSheet
import com.example.ui.components.FocusZeroRiskToggleCard
import com.example.ui.components.ZeroRiskSafeExitDialog
import com.example.ui.components.DailyStudyGoalDialog
import com.example.ui.components.DialMath
import com.example.ui.components.InteractiveFocusDial
import com.example.ui.components.MinuteWheelPicker
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.ObsidianRoomAccent
import com.example.ui.theme.ObsidianRoomGlass
import com.example.ui.theme.ObsidianRoomGlassBorder
import com.example.ui.theme.ObsidianRoomInk
import com.example.ui.theme.ObsidianRoomMuted
import com.example.viewmodel.CompletionFeedback

@Composable
fun FocusScreen(
    timerState: LocalFocusTimerState,
    remainingMs: Long,
    sessions: List<FocusSession>,
    customActivities: List<String>,
    blockedPackages: Set<String>,
    accessibilityEnabled: Boolean,
    timerStyle: TimerVisualStyle,
    ambientScene: AmbientScene,
    pickerStyle: DurationPickerStyle,
    keepScreenOn: Boolean,
    stopwatchTenths: Boolean,
    ambientPreset: AmbientPreset,
    ambientVolume: Int,
    customAudioUri: String,
    audioPlaying: Boolean,
    completionFeedback: CompletionFeedback?,
    stampStore: SessionStampStore,
    currentUid: String,
    displayName: String,
    photoUrl: String?,
    publicRooms: List<FocusRoom>,
    myRooms: List<FocusRoom>,
    selectedRoom: FocusRoom?,
    roomParticipants: List<RoomParticipant>,
    weeklyLeaderboard: List<LeaderboardEntry>,
    globalLeaderboard: List<LeaderboardEntry>,
    onConfigureDraft: (Int, Int, String, String, String, DisciplineMode, FocusTimerMode, Int, Int) -> Unit,
    onStart: (Boolean) -> Unit,
    onPause: () -> Unit,
    onRestart: () -> Unit,
    onStopCancel: (String) -> Unit,
    onCompleteNow: (String) -> Unit,
    onRecordLap: (String) -> Unit,
    onUpdateLapLabel: (String, String) -> Unit,
    onAddActivity: (String) -> Unit,
    onSaveSessionStamp: (SessionStampRecord) -> Unit,
    onDeleteStampPhoto: (String) -> Unit,
    onDismissFeedback: () -> Unit,
    onOpenShield: () -> Unit,
    onSelectTimerStyle: (TimerVisualStyle) -> Unit,
    onSelectAmbientScene: (AmbientScene) -> Unit,
    onSelectPickerStyle: (DurationPickerStyle) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onSetStopwatchTenths: (Boolean) -> Unit,
    onSelectAmbientPreset: (AmbientPreset) -> Unit,
    onAmbientVolumeChange: (Int) -> Unit,
    onToggleAudioPreview: () -> Unit,
    onPickCustomAudio: (String) -> Unit,
    onMarkAccessibilityDisclosed: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onOpenRoom: (FocusRoom) -> Unit,
    onCloseRoom: () -> Unit,
    onCreateRoom: (String, String, RoomVisibility, String, Int, Int, Int) -> Unit,
    onJoinRoom: (FocusRoom) -> Unit,
    onJoinByCode: (String) -> Unit,
    onLeaveRoom: (FocusRoom) -> Unit,
    onStartRoomCountdown: (FocusRoom, Int) -> Unit,
    onReportParticipant: (String, String, String) -> Unit,
    onImmersiveChange: (Boolean) -> Unit = {},
    openRoomsSignal: Int = 0,
    ambientMix: AmbientMixState = AmbientMixState(),
    onApplyAmbientRecipe: (AmbientMixRecipe) -> Unit = {},
    onToggleAmbientLayer: (AmbientPreset) -> Unit = {},
    onAmbientLayerVolumeChange: (AmbientPreset, Int) -> Unit = { _, _ -> },
    onClearAmbientMix: () -> Unit = {},
    openAudioMixerSignal: Int = 0,
    dailyGoalMinutes: Int = 120,
    onUpdateDailyGoal: (Int) -> Unit = {},
    onOpenProgressHub: () -> Unit = {},
    duoPair: DuoPair? = null,
    roomWaves: List<RoomWave> = emptyList(),
    onCreateDuo: () -> Unit = {},
    onJoinDuoCode: (String) -> Unit = {},
    onWaveDuo: () -> Unit = {},
    onLeaveDuo: () -> Unit = {},
    onWaveRoomParticipant: (String, String, String) -> Unit = { _, _, _ -> },
    urgesResistedToday: Int = 0,
    onToggleZeroRisk: (Boolean) -> Unit = {},
    completionChimeEnabled: Boolean = true,
    onToggleCompletionChime: (Boolean) -> Unit = {},
    onPreviewCompletionChime: () -> Unit = {},
    blockAppsDuringFocus: Boolean = true,
    guardedAppsCount: Int = blockedPackages.size
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showRooms by remember { mutableStateOf(false) }
    var sessionNote by remember { mutableStateOf(timerState.taskTitle) }
    var showStrictDialog by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showAmbienceSheet by remember { mutableStateOf(false) }
    var showStyleSheet by remember { mutableStateOf(false) }
    var showSceneSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }
    var editingLap by remember { mutableStateOf<FocusLap?>(null) }
    var lapLabelInput by remember { mutableStateOf("") }
    var deskModeLocked by remember { mutableStateOf(false) }
    var controlsVisibleInDesk by remember { mutableStateOf(true) }

    LaunchedEffect(openRoomsSignal) {
        if (openRoomsSignal > 0) showRooms = true
    }

    LaunchedEffect(openAudioMixerSignal) {
        if (openAudioMixerSignal > 0) showAmbienceSheet = true
    }

    // Tell MainActivity to collapse bottom nav bar during active focus session
    val isImmersive = timerState.running && completionFeedback == null && !showRooms
    LaunchedEffect(isImmersive) { onImmersiveChange(isImmersive) }
    DisposableEffect(Unit) { onDispose { onImmersiveChange(false) } }

    // Keep screen awake when focusing in ambient mode
    DisposableEffect(isImmersive, keepScreenOn, view) {
        if (isImmersive && keepScreenOn) view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Safe landscape desk-clock toggle (restores orientation when leaving active focus)
    DisposableEffect(isImmersive, deskModeLocked) {
        val act = context.findActivity()
        if (isImmersive && deskModeLocked) {
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onPickCustomAudio(uri.toString())
        }
    }

    val allActivities = remember(customActivities) {
        (DefaultActivityCategories.BASE + customActivities).distinctBy { it.lowercase() }
    }
    val activeActivity = remember(timerState.subjectName, allActivities) {
        if (allActivities.any { it.equals(timerState.subjectName, true) }) timerState.subjectName
        else DefaultActivityCategories.BASE.first()
    }
    val currentMode = FocusTimerMode.safeParse(timerState.timerMode)
    val currentDiscipline = DisciplineMode.safeParse(timerState.disciplineMode)
    val blockingEnabled = currentDiscipline == DisciplineMode.STRICT
    val autoShieldReady = blockAppsDuringFocus && guardedAppsCount > 0 && accessibilityEnabled
    val focusShieldLive = if (timerState.running) {
        !timerState.paused && timerState.phase == "FOCUS" && (blockingEnabled || autoShieldReady)
    } else {
        blockingEnabled || autoShieldReady
    }
    val todayKey = remember { DateUtils.todayKey() }
    val todayMinutes = remember(sessions, todayKey) {
        sessions.filter { it.dateKey == todayKey && it.status == SessionStatus.COMPLETED.name }
            .sumOf { it.actualMinutes.toInt() }
    }

    // 1. Session Stamp Modal on completion
    if (completionFeedback != null) {
        SessionStampModalFlow(
            feedback = completionFeedback,
            stampStore = stampStore,
            onSaveRecord = onSaveSessionStamp,
            onDeletePhoto = onDeleteStampPhoto,
            onDismiss = onDismissFeedback,
            onOpenProgressHub = {
                onDismissFeedback()
                onOpenProgressHub()
            },
            urgesResistedToday = urgesResistedToday
        )
        return
    }

    // 2. Full Study Rooms Hub (promoted from Focus screen)
    if (showRooms) {
        BackHandler { showRooms = false }
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = { showRooms = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("← Back to Focus", style = MaterialTheme.typography.labelLarge)
                }
                Text("Study Rooms", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RoomsHubSection(
                currentUid = currentUid,
                displayName = displayName,
                photoUrl = photoUrl,
                publicRooms = publicRooms,
                myRooms = myRooms,
                selectedRoom = selectedRoom,
                participants = roomParticipants,
                weeklyLeaderboard = weeklyLeaderboard,
                globalLeaderboard = globalLeaderboard,
                onOpenRoom = onOpenRoom,
                onCloseRoom = onCloseRoom,
                onCreateRoom = onCreateRoom,
                onJoinRoom = onJoinRoom,
                onJoinByCode = onJoinByCode,
                onLeaveRoom = onLeaveRoom,
                onStartRoomCountdown = onStartRoomCountdown,
                onReportParticipant = onReportParticipant,
                duoPair = duoPair,
                roomWaves = roomWaves,
                onCreateDuo = onCreateDuo,
                onJoinDuoCode = onJoinDuoCode,
                onWaveDuo = onWaveDuo,
                onLeaveDuo = onLeaveDuo,
                onWaveRoomParticipant = onWaveRoomParticipant
            )
        }
        return
    }

    // 3. ACTIVE FULL-SCREEN AMBIENT DARK FOCUS ROOM
    if (timerState.running) {
        BackHandler {
            if (deskModeLocked) deskModeLocked = false else showCancelConfirm = true
        }
        val totalPhaseMs = when (timerState.phase) {
            "SHORT_BREAK" -> timerState.breakMinutes * 60_000L
            "LONG_BREAK" -> timerState.longBreakMinutes * 60_000L
            else -> timerState.plannedMinutes * 60_000L
        }.coerceAtLeast(1L)
        val isStopwatch = currentMode == FocusTimerMode.STOPWATCH
        val dialProgress = if (isStopwatch) {
            ((remainingMs % 3_600_000L) / 3_600_000f).coerceIn(0f, 1f)
        } else {
            (1f - remainingMs.toFloat() / totalPhaseMs.toFloat()).coerceIn(0f, 1f)
        }
        val (timeText, tenthsText) = DialMath.formatTimerDisplay(remainingMs, isStopwatch, stopwatchTenths)
        val statusSubtitle = when {
            timerState.paused -> "Paused"
            timerState.phase == "SHORT_BREAK" -> "Short break · breathe"
            timerState.phase == "LONG_BREAK" -> "Long break · reset"
            currentMode == FocusTimerMode.POMODORO -> "Cycle ${timerState.currentCycle} of ${timerState.totalCycles}"
            isStopwatch -> "Today · ${DateUtils.formatDuration(todayMinutes + (remainingMs / 60_000L).toInt())}"
            else -> "Deep focus"
        }

        AmbientSceneBackdrop(
            scene = ambientScene,
            scrimAlpha = 0.44f,
            animateParticles = !timerState.paused,
            modifier = Modifier
                .fillMaxSize()
                .clickable { controlsVisibleInDesk = !controlsVisibleInDesk }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                val isLandscape = maxWidth > maxHeight
                if (isLandscape) {
                    // Landscape Desk-Clock Mode
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedVisibility(visible = controlsVisibleInDesk, enter = fadeIn(), exit = fadeOut()) {
                            AmbientTopBar(
                                activity = activeActivity,
                                shieldActive = focusShieldLive,
                                onScene = { showSceneSheet = true },
                                onSound = { showAmbienceSheet = true },
                                onFace = { showStyleSheet = true },
                                onRotate = { deskModeLocked = !deskModeLocked },
                                isLandscape = true
                            )
                        }
                        AmbientTimerFace(
                            style = timerStyle,
                            progress = dialProgress,
                            timeText = timeText,
                            tenthsText = tenthsText,
                            subtitle = statusSubtitle,
                            isPaused = timerState.paused,
                            isDeskMode = true
                        )
                        AnimatedVisibility(visible = controlsVisibleInDesk, enter = fadeIn(), exit = fadeOut()) {
                            AmbientBottomControls(
                                paused = timerState.paused,
                                isStopwatch = isStopwatch,
                                onPauseToggle = { if (timerState.paused) onStart(timerState.strictCommitted) else onPause() },
                                onFinish = { onCompleteNow(sessionNote.trim()) },
                                onLap = { onRecordLap("") },
                                onRestart = onRestart,
                                onEndEarly = { showCancelConfirm = true },
                                compact = true
                            )
                        }
                    }
                } else {
                    // Portrait Full-Screen Ambient Room
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AmbientTopBar(
                            activity = activeActivity,
                            shieldActive = focusShieldLive,
                            onScene = { showSceneSheet = true },
                            onSound = { showAmbienceSheet = true },
                            onFace = { showStyleSheet = true },
                            onRotate = { deskModeLocked = !deskModeLocked },
                            isLandscape = false
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) {
                            Spacer(Modifier.weight(1f))
                            AmbientTimerFace(
                                style = timerStyle,
                                progress = dialProgress,
                                timeText = timeText,
                                tenthsText = tenthsText,
                                subtitle = statusSubtitle,
                                isPaused = timerState.paused,
                                isDeskMode = false
                            )
                            if (timerState.zeroRiskMode && timerState.phase == "FOCUS") {
                                ActiveZeroRiskBadge()
                            }
                            if (sessionNote.isNotBlank()) {
                                Text(
                                    text = sessionNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ObsidianRoomMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isStopwatch && timerState.stopwatchLaps.isNotEmpty()) {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .widthIn(max = 360.dp)
                                        .heightIn(max = 128.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(ObsidianRoomGlass)
                                        .border(1.dp, ObsidianRoomGlassBorder, RoundedCornerShape(16.dp)),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    itemsIndexed(timerState.stopwatchLaps.asReversed()) { revIdx, lap ->
                                        val lapNum = timerState.stopwatchLaps.size - revIdx
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 36.dp)
                                                .clickable {
                                                    editingLap = lap
                                                    lapLabelInput = lap.label
                                                },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (lap.label.isNotBlank()) "#$lapNum · ${lap.label}" else "Milestone #$lapNum",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ObsidianRoomInk.copy(alpha = 0.88f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = DialMath.formatLapDelta(lap.deltaMs),
                                                style = ChronoNumberStyle.copy(fontSize = 12.sp),
                                                color = ObsidianRoomAccent
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = DialMath.formatTimerDisplay(lap.elapsedMs, true, false).first,
                                                style = ChronoNumberStyle.copy(fontSize = 12.sp),
                                                color = ObsidianRoomMuted
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                        }

                        AmbientBottomControls(
                            paused = timerState.paused,
                            isStopwatch = isStopwatch,
                            onPauseToggle = { if (timerState.paused) onStart(timerState.strictCommitted) else onPause() },
                            onFinish = { onCompleteNow(sessionNote.trim()) },
                            onLap = { onRecordLap("") },
                            onRestart = onRestart,
                            onEndEarly = { showCancelConfirm = true },
                            compact = false
                        )
                    }
                }
            }
        }
    } else {
        // 4. CLEAN, UNCLUTTERED DAYLIGHT IDLE FOCUS STUDIO
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Focus Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showDailyGoalDialog = true }
                                .padding(vertical = 4.dp, horizontal = 2.dp)
                                .testTag("focus_daily_goal_chip"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${DateUtils.formatDuration(todayMinutes)} / ${DateUtils.formatDuration(dailyGoalMinutes)} today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Set daily study goal",
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showSceneSheet = true }) {
                            Icon(Icons.Outlined.Wallpaper, contentDescription = "Ambient scene", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { showOptionsSheet = true }, modifier = Modifier.testTag("focus_options_button")) {
                            Icon(Icons.Outlined.Tune, contentDescription = "Focus options", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Sleek segmented mode pill (Timer | Pomodoro | Stopwatch)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp)
                ) {
                    FocusTimerMode.entries.forEach { mode ->
                        val selected = mode == currentMode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable {
                                    onConfigureDraft(
                                        timerState.plannedMinutes,
                                        timerState.breakMinutes,
                                        "FOCUS",
                                        "",
                                        activeActivity,
                                        currentDiscipline,
                                        mode,
                                        timerState.longBreakMinutes,
                                        timerState.totalCycles
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Interactive centerpiece (Dial / Wheel / Stopwatch Ready)
                Spacer(Modifier.height(4.dp))
                when {
                    currentMode == FocusTimerMode.STOPWATCH -> {
                        Column(
                            modifier = Modifier.padding(vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "00:00:00",
                                style = ChronoNumberStyle.copy(fontSize = 58.sp, fontWeight = FontWeight.Light, letterSpacing = (-1.5).sp),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Open-ended stopwatch with lap milestones",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    pickerStyle == DurationPickerStyle.WHEEL -> {
                        MinuteWheelPicker(
                            minutes = timerState.plannedMinutes,
                            onMinutesChange = { m ->
                                onConfigureDraft(m, timerState.breakMinutes, "FOCUS", "", activeActivity, currentDiscipline, currentMode, timerState.longBreakMinutes, timerState.totalCycles)
                            },
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    else -> {
                        InteractiveFocusDial(
                            minutes = timerState.plannedMinutes,
                            onMinutesChange = { m ->
                                onConfigureDraft(m, timerState.breakMinutes, "FOCUS", "", activeActivity, currentDiscipline, currentMode, timerState.longBreakMinutes, timerState.totalCycles)
                            }
                        )
                    }
                }

                // Tiny Dial/Wheel toggle when not stopwatch
                if (currentMode != FocusTimerMode.STOPWATCH) {
                    TextButton(
                        onClick = {
                            onSelectPickerStyle(if (pickerStyle == DurationPickerStyle.DIAL) DurationPickerStyle.WHEEL else DurationPickerStyle.DIAL)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (pickerStyle == DurationPickerStyle.DIAL) "Switch to wheel picker" else "Switch to dial ring",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Single compact pill strip: Activity · Shield · Sound
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IdleControlPill(
                        label = activeActivity,
                        active = false,
                        icon = Icons.Outlined.Tune,
                        onClick = { showOptionsSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    IdleControlPill(
                        label = when {
                            blockingEnabled -> "Strict On"
                            autoShieldReady -> "$guardedAppsCount guarded"
                            blockAppsDuringFocus && guardedAppsCount > 0 -> "Set Shield"
                            else -> "Shield"
                        },
                        active = blockingEnabled || autoShieldReady,
                        icon = Icons.Outlined.Shield,
                        onClick = {
                            if (guardedAppsCount == 0 && !blockingEnabled) {
                                onOpenShield()
                            } else {
                                val next = if (blockingEnabled) DisciplineMode.MANUAL else DisciplineMode.STRICT
                                onConfigureDraft(timerState.plannedMinutes, timerState.breakMinutes, "FOCUS", "", activeActivity, next, currentMode, timerState.longBreakMinutes, timerState.totalCycles)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IdleControlPill(
                        label = ambientMix.shortPillLabel,
                        active = !ambientMix.isSilent,
                        icon = Icons.Outlined.MusicNote,
                        onClick = { showAmbienceSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Zero-Risk Study Mode toggle card
                FocusZeroRiskToggleCard(
                    enabled = timerState.zeroRiskMode,
                    onToggle = onToggleZeroRisk
                )

                // Primary Start Focus CTA
                Button(
                    onClick = { if (blockingEnabled) showStrictDialog = true else onStart(false) },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("start_focus_button")
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (currentMode == FocusTimerMode.STOPWATCH) "Start Stopwatch" else "Start ${timerState.plannedMinutes}m Focus",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                // Promoted Live Study Rooms Strip directly on the Focus screen
                Spacer(Modifier.height(4.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Group, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("Live Study Rooms", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                        TextButton(
                            onClick = { showRooms = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("open_rooms_button")
                        ) {
                            Text("View all", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    val previewRooms = remember(myRooms, publicRooms) {
                        (myRooms + publicRooms).distinctBy { it.id }.take(6)
                    }
                    if (previewRooms.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                .clickable { showRooms = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Focus together live", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                                Text("Create or join a shared room with real-time leaderboards.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Open →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(previewRooms, key = { it.id }) { room ->
                                Column(
                                    modifier = Modifier
                                        .width(196.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                        .clickable {
                                            if (myRooms.any { it.id == room.id }) {
                                                onOpenRoom(room)
                                            } else {
                                                onJoinRoom(room)
                                            }
                                            showRooms = true
                                        }
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(room.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${room.memberCount} studying · ${room.targetMinutes}m", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = if (myRooms.any { it.id == room.id }) "Rejoin room" else "Join room",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }

    // Shared Sheets & Dialogs
    if (showSceneSheet) AmbientSceneSheet(ambientScene, onSelectAmbientScene) { showSceneSheet = false }
    if (showStyleSheet) FocusFaceStyleSheet(timerStyle, onSelectTimerStyle) { showStyleSheet = false }
    if (showAmbienceSheet) {
        AmbientMixerSheet(
            mixState = ambientMix,
            masterVolume = ambientVolume,
            audioPlaying = audioPlaying,
            customAudioUri = customAudioUri,
            onApplyRecipe = onApplyAmbientRecipe,
            onToggleLayer = onToggleAmbientLayer,
            onLayerVolumeChange = onAmbientLayerVolumeChange,
            onMasterVolumeChange = onAmbientVolumeChange,
            onTogglePreview = onToggleAudioPreview,
            onClearMix = onClearAmbientMix,
            onPickCustomAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
            completionChimeEnabled = completionChimeEnabled,
            onToggleCompletionChime = onToggleCompletionChime,
            onPreviewCompletionChime = onPreviewCompletionChime,
            onDismiss = { showAmbienceSheet = false }
        )
    }
    if (showOptionsSheet) {
        FocusOptionsSheet(
            timerState = timerState,
            pickerStyle = pickerStyle,
            keepScreenOn = keepScreenOn,
            stopwatchTenths = stopwatchTenths,
            sessionNote = sessionNote,
            allActivities = allActivities,
            activeActivity = activeActivity,
            onNoteChange = { sessionNote = it },
            onSelectActivity = { act ->
                onConfigureDraft(timerState.plannedMinutes, timerState.breakMinutes, "FOCUS", "", act, currentDiscipline, currentMode, timerState.longBreakMinutes, timerState.totalCycles)
            },
            onAddActivity = onAddActivity,
            onPickerStyleChange = onSelectPickerStyle,
            onKeepScreenOnChange = onSetKeepScreenOn,
            onStopwatchTenthsChange = onSetStopwatchTenths,
            onPomodoroChange = { f, s, l, c ->
                onConfigureDraft(f, s, "FOCUS", "", activeActivity, currentDiscipline, currentMode, l, c)
            },
            onDismiss = { showOptionsSheet = false }
        )
    }

    if (showStrictDialog) {
        AlertDialog(
            onDismissRequest = { showStrictDialog = false },
            title = { Text("Begin strict focus?") },
            text = {
                Text(
                    if (accessibilityEnabled) {
                        "Your ${blockedPackages.size} guarded apps stay paused until this session finishes. An intentional 2-minute pause remains available for urgent situations."
                    } else {
                        "Accessibility Shield isn't enabled yet. You can start as a calm timer or enable Shield first."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { showStrictDialog = false; onStart(true) }) { Text("Start session") }
            },
            dismissButton = {
                if (!accessibilityEnabled) {
                    TextButton(onClick = {
                        showStrictDialog = false
                        onMarkAccessibilityDisclosed()
                        UsageStatsHelper.openAccessibilitySettings(context)
                        onRefreshPermissions()
                    }) { Text("Enable Shield") }
                } else {
                    TextButton(onClick = { showStrictDialog = false; onOpenShield() }) { Text("Review Shield") }
                }
            }
        )
    }

    if (showCancelConfirm) {
        if (timerState.zeroRiskMode && timerState.phase == "FOCUS") {
            val elapsedMin = remember(timerState.startedEpochMs, timerState.plannedMinutes, remainingMs) {
                if (timerState.timerMode == FocusTimerMode.STOPWATCH.name) {
                    (remainingMs / 60_000L).toInt().coerceAtLeast(0)
                } else {
                    val plannedMs = timerState.plannedMinutes * 60_000L
                    ((plannedMs - remainingMs).coerceAtLeast(0L) / 60_000L).toInt()
                }
            }
            ZeroRiskSafeExitDialog(
                elapsedMinutes = elapsedMin,
                onKeepFocusing = { showCancelConfirm = false },
                onConfirmSafeExit = {
                    showCancelConfirm = false
                    onStopCancel(sessionNote.trim())
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { showCancelConfirm = false },
                title = { Text(if (timerState.strictCommitted) "Leave strict session early?" else "End session early?") },
                text = {
                    Text(
                        if (timerState.strictCommitted) "You committed to this focus session. Stay a bit longer to protect your streak, or confirm ending early."
                        else "Sessions under 2 minutes won't be saved to your history."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showCancelConfirm = false }) { Text("Keep focusing") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showCancelConfirm = false
                        onStopCancel(sessionNote.trim())
                    }) { Text("End session", color = MaterialTheme.colorScheme.error) }
                }
            )
        }
    }

    if (editingLap != null) {
        val target = editingLap!!
        AlertDialog(
            onDismissRequest = { editingLap = null },
            title = { Text("Name this milestone") },
            text = {
                OutlinedTextField(
                    value = lapLabelInput,
                    onValueChange = { lapLabelInput = it.take(40) },
                    label = { Text("Label (e.g., Finished chapter 3)") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateLapLabel(target.id, lapLabelInput)
                    editingLap = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingLap = null }) { Text("Cancel") } }
        )
    }

    if (showDailyGoalDialog) {
        DailyStudyGoalDialog(
            currentGoalMinutes = dailyGoalMinutes,
            onDismiss = { showDailyGoalDialog = false },
            onSave = { newGoal ->
                onUpdateDailyGoal(newGoal)
                showDailyGoalDialog = false
            }
        )
    }
}

@Composable
private fun IdleControlPill(
    label: String,
    active: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AmbientTopBar(
    activity: String,
    shieldActive: Boolean,
    onScene: () -> Unit,
    onSound: () -> Unit,
    onFace: () -> Unit,
    onRotate: () -> Unit,
    isLandscape: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(ObsidianRoomGlass)
                .border(1.dp, ObsidianRoomGlassBorder, RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (shieldActive) ObsidianRoomAccent else Color.White.copy(alpha = 0.6f))
            )
            Text(
                text = if (shieldActive) "$activity · Shield on" else activity,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = ObsidianRoomInk
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(onClick = onScene) { Icon(Icons.Outlined.Wallpaper, contentDescription = "Scene", tint = ObsidianRoomInk) }
            IconButton(onClick = onFace) { Icon(Icons.Outlined.Palette, contentDescription = "Clock face", tint = ObsidianRoomInk) }
            IconButton(onClick = onSound) { Icon(Icons.Outlined.MusicNote, contentDescription = "Sound", tint = ObsidianRoomInk) }
            IconButton(onClick = onRotate) {
                Icon(
                    Icons.Outlined.ScreenRotation,
                    contentDescription = if (isLandscape) "Exit desk clock" else "Landscape desk clock",
                    tint = if (isLandscape) ObsidianRoomAccent else ObsidianRoomInk
                )
            }
        }
    }
}

@Composable
private fun AmbientBottomControls(
    paused: Boolean,
    isStopwatch: Boolean,
    onPauseToggle: () -> Unit,
    onFinish: () -> Unit,
    onLap: () -> Unit,
    onRestart: () -> Unit,
    onEndEarly: () -> Unit,
    compact: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            if (isStopwatch) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(ObsidianRoomGlass)
                        .border(1.dp, ObsidianRoomGlassBorder, CircleShape)
                        .clickable(onClick = onLap)
                        .testTag("stopwatch_lap_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Flag, contentDescription = "Mark lap", tint = ObsidianRoomInk)
                }
            }
            Button(
                onClick = onPauseToggle,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianRoomAccent, contentColor = Color(0xFF0A1D15)),
                modifier = Modifier.weight(1f).height(54.dp).testTag("pause_resume_focus_button")
            ) {
                Icon(if (paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (paused) "Resume" else "Pause", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            }
            Button(
                onClick = onFinish,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianRoomGlass, contentColor = ObsidianRoomInk),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .border(1.dp, ObsidianRoomGlassBorder, RoundedCornerShape(999.dp))
                    .testTag("finish_focus_button")
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Finish", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
            }
        }
        if (!compact) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TextButton(onClick = onRestart, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, tint = ObsidianRoomMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Restart", color = ObsidianRoomMuted, style = MaterialTheme.typography.labelMedium)
                }
                TextButton(onClick = onEndEarly, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Stop, contentDescription = null, tint = Color(0xFFE58C86), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("End early", color = Color(0xFFE58C86), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
