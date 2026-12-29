package com.example

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.findActivity
import com.example.auth.signOutUser
import com.example.core.DateUtils
import com.example.core.configureAppCheck
import com.example.data.AcademicLevel
import com.example.data.AiMode
import com.example.data.AiStudyRepository
import com.example.data.BlockingEventType
import com.example.data.CadenceParityRepository
import com.example.data.CadenceRepository
import com.example.data.DifficultyLevel
import com.example.data.DisciplineMode
import com.example.data.FocusTimerMode
import com.example.data.LocalPreferences
import com.example.data.PendingOnboardingDraft
import com.example.data.PriorityLevel
import com.example.data.RecurrenceType
import com.example.data.ScheduleType
import com.example.data.StudyWindow
import com.example.data.TaskStatus
import com.example.data.TaskType
import com.example.data.UiState
import com.example.domain.CalendarFocusEngine
import com.example.domain.DisciplineRuleEngine
import com.example.domain.NotificationPolicyEngine
import com.example.domain.OnboardingInsightRecord
import com.example.domain.RitualSoundCue
import com.example.domain.WeeklyRecapEngine
import com.example.domain.WillpowerDipEngine
import com.example.domain.QuickEntryAction
import com.example.domain.QuickTileSnapshot
import com.example.system.CalendarBlockScheduler
import com.example.system.CadenceBudgetWidgetProvider
import com.example.system.CadenceFocusTileService
import com.example.system.CadenceFocusWidgetProvider
import com.example.system.CadenceNotificationCenter
import com.example.system.DisciplineAccessibilityService
import com.example.system.FocusTimerService
import com.example.system.StrictLockBridge
import com.example.system.WillpowerNudgeScheduler
import com.example.core.LaunchReadinessPolicy
import com.example.ui.components.AlertCenterSheet
import com.example.ui.components.AppShellShimmerSkeleton
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.CenteredLoading
import com.example.ui.components.ErrorBanner
import com.example.ui.components.PlantingSeedState
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.components.QuietMilestoneSheet
import com.example.ui.components.WeeklyRecapOverlay
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CadenceTutorialFlow
import com.example.ui.screens.FocusScreen
import com.example.ui.screens.FocusShieldOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ProgressHubScreen
import com.example.ui.screens.SessionStampsArchiveScreen
import com.example.ui.screens.ShieldScreen
import com.example.ui.components.DonationCenterSheet
import com.example.ui.components.UpdateAvailableSheet
import com.example.ui.screens.TrustCenterScreen
import com.example.ui.theme.CadenceTheme
import com.example.ui.theme.LocalRitualSoundPlayer
import com.example.ui.theme.isReducedMotionEnabled
import com.example.viewmodel.AiAssistantViewModel
import com.example.viewmodel.CadenceParityViewModel
import com.example.viewmodel.CadenceViewModel
import kotlinx.coroutines.launch
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar

private enum class CadenceTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME("today", "Today", Icons.Outlined.Home, Icons.Filled.Home),
    FOCUS("focus", "Focus", Icons.Outlined.Timer, Icons.Filled.Timer),
    PLAN("schedule", "Schedule", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    SHIELD("shield", "Shield", Icons.Outlined.Shield, Icons.Filled.Shield),
    INSIGHTS("analytics", "Analytics", Icons.Outlined.BarChart, Icons.Filled.BarChart)
}

private data class NotifIntentPayload(
    val action: String,
    val alertId: String = "",
    val taskId: String = "",
    val title: String = "",
    val durationMinutes: Int = 0
)

class MainActivity : ComponentActivity() {
    private val openFocusSignal = mutableIntStateOf(0)
    private val openStopwatchSignal = mutableIntStateOf(0)
    private val openShieldSignal = mutableIntStateOf(0)
    private val pendingNotifAction = mutableStateOf<NotifIntentPayload?>(null)
    private val pendingCalendarBlock = mutableStateOf<Pair<String, Int>?>(null)
    private val multiWindowState = mutableStateOf(false)
    private val authOrProfileReady = mutableStateOf(false)
    private var launchStartMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        launchStartMs = SystemClock.elapsedRealtime()
        splashScreen.setKeepOnScreenCondition {
            LaunchReadinessPolicy.shouldKeepSplash(
                authOrProfileReady = authOrProfileReady.value,
                elapsedMs = SystemClock.elapsedRealtime() - launchStartMs
            )
        }
        splashScreen.setOnExitAnimationListener { provider ->
            if (isReducedMotionEnabled(this)) {
                provider.remove()
                return@setOnExitAnimationListener
            }
            val durationMs = LaunchReadinessPolicy.EXIT_ANIMATION_DURATION_MS
            val fade = ObjectAnimator.ofFloat(provider.view, View.ALPHA, 1f, 0f).apply {
                interpolator = DecelerateInterpolator()
                duration = durationMs
            }
            val iconScaleX = ObjectAnimator.ofFloat(provider.iconView, View.SCALE_X, 1f, 0.92f).apply {
                interpolator = DecelerateInterpolator()
                duration = durationMs
            }
            val iconScaleY = ObjectAnimator.ofFloat(provider.iconView, View.SCALE_Y, 1f, 0.92f).apply {
                interpolator = DecelerateInterpolator()
                duration = durationMs
            }
            fade.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    provider.remove()
                }
            })
            fade.start()
            iconScaleX.start()
            iconScaleY.start()
        }
        super.onCreate(savedInstanceState)

        configureAppCheck(this, intent)
        FocusTimerService.ensureChannels(this)
        handleLaunchIntent(intent)
        multiWindowState.value = isInMultiWindowMode
        enableEdgeToEdge()

        setContent {
            CadenceRootApp(
                openFocusTrigger = openFocusSignal.intValue,
                openStopwatchTrigger = openStopwatchSignal.intValue,
                openShieldTrigger = openShieldSignal.intValue,
                isInMultiWindow = multiWindowState.value,
                notifAction = pendingNotifAction.value,
                onNotifActionHandled = { pendingNotifAction.value = null },
                calendarBlockPayload = pendingCalendarBlock.value,
                onCalendarBlockHandled = { pendingCalendarBlock.value = null },
                onLaunchReady = { authOrProfileReady.value = true }
            )
        }
    }

    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        multiWindowState.value = isInMultiWindowMode
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val rawNotifAction = intent?.getStringExtra(FocusTimerService.EXTRA_NOTIF_ACTION)
        val alertId = intent?.getStringExtra(CadenceNotificationCenter.EXTRA_ALERT_ID).orEmpty()
        val taskId = intent?.getStringExtra(CadenceNotificationCenter.EXTRA_TASK_ID).orEmpty()
        val targetTitle = intent?.getStringExtra(CadenceNotificationCenter.EXTRA_TARGET_TITLE).orEmpty()
        val durationMinutes = intent?.getIntExtra(CadenceNotificationCenter.EXTRA_DURATION_MINUTES, 0) ?: 0
        when (QuickEntryAction.fromIntent(intent?.action, rawNotifAction)) {
            QuickEntryAction.QUICK_FOCUS_25 -> {
                openFocusSignal.intValue += 1
                pendingNotifAction.value = NotifIntentPayload(QuickEntryAction.QUICK_FOCUS_25.notifActionKey, alertId)
                return
            }
            QuickEntryAction.QUICK_STARTER_5 -> {
                openFocusSignal.intValue += 1
                pendingNotifAction.value = NotifIntentPayload(QuickEntryAction.QUICK_STARTER_5.notifActionKey, alertId)
                return
            }
            QuickEntryAction.QUICK_STOPWATCH -> {
                openStopwatchSignal.intValue += 1
                return
            }
            QuickEntryAction.QUICK_SHIELD -> {
                openShieldSignal.intValue += 1
                return
            }
            null -> Unit
        }
        when (rawNotifAction) {
            FocusTimerService.ACTION_OPEN_FOCUS,
            CadenceFocusWidgetProvider.ACTION_WIDGET_OPEN_FOCUS -> {
                if (alertId.isNotBlank()) {
                    pendingNotifAction.value = NotifIntentPayload(FocusTimerService.ACTION_OPEN_FOCUS, alertId)
                }
                openFocusSignal.intValue += 1
            }
            CadenceFocusWidgetProvider.ACTION_WIDGET_OPEN_STOPWATCH -> openStopwatchSignal.intValue += 1
            CadenceBudgetWidgetProvider.ACTION_WIDGET_OPEN_SHIELD -> openShieldSignal.intValue += 1
            CalendarBlockScheduler.ACTION_START_CALENDAR_BLOCK -> {
                val title = intent.getStringExtra(CalendarBlockScheduler.EXTRA_BLOCK_TITLE).orEmpty()
                val mins = intent.getIntExtra(CalendarBlockScheduler.EXTRA_BLOCK_MINUTES, 25)
                pendingCalendarBlock.value = title to mins
                openFocusSignal.intValue += 1
            }
            FocusTimerService.ACTION_NOTIF_PAUSE,
            FocusTimerService.ACTION_NOTIF_RESUME,
            FocusTimerService.ACTION_NOTIF_FINISH,
            WillpowerNudgeScheduler.ACTION_START_ZERO_RISK_STARTER,
            CadenceNotificationCenter.ACTION_NOTIF_START_BREAK,
            CadenceNotificationCenter.ACTION_NOTIF_SAVE_STAMP,
            CadenceNotificationCenter.ACTION_NOTIF_START_TASK_FOCUS -> {
                openFocusSignal.intValue += 1
                pendingNotifAction.value = NotifIntentPayload(
                    action = rawNotifAction,
                    alertId = alertId,
                    taskId = taskId,
                    title = targetTitle,
                    durationMinutes = durationMinutes
                )
            }
            CadenceNotificationCenter.ACTION_NOTIF_OPEN_SHIELD -> {
                openShieldSignal.intValue += 1
                pendingNotifAction.value = NotifIntentPayload(rawNotifAction, alertId)
            }
            CadenceNotificationCenter.ACTION_NOTIF_OPEN_PLANNER -> {
                pendingNotifAction.value = NotifIntentPayload(rawNotifAction, alertId)
            }
        }
        if (intent?.getBooleanExtra(DisciplineAccessibilityService.EXTRA_SHOW_FOCUS_SHIELD, false) == true) {
            val current = StrictLockBridge.state.value
            if (current.active || current.limitReachedPackages.isNotEmpty() || current.scheduledBlockingActive) {
                StrictLockBridge.recordBlockedAttempt(
                    current.lastBlockedPackage.ifBlank { "app" },
                    current.lastBlockedLabel.ifBlank { "Blocked app" },
                    current.lastBlockReason
                )
            }
        }
    }
}

@Composable
private fun CadenceRootApp(
    openFocusTrigger: Int,
    openStopwatchTrigger: Int,
    openShieldTrigger: Int,
    isInMultiWindow: Boolean,
    notifAction: NotifIntentPayload?,
    onNotifActionHandled: () -> Unit,
    calendarBlockPayload: Pair<String, Int>?,
    onCalendarBlockHandled: () -> Unit,
    onLaunchReady: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localPrefs = remember(context) { LocalPreferences(context.applicationContext) }
    val pendingDraft by localPrefs.pendingOnboardingDraftFlow.collectAsStateWithLifecycle(initialValue = PendingOnboardingDraft())
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showReturningSignIn by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        LaunchedEffect(Unit) { onLaunchReady() }
        CadenceTheme(darkTheme = false) {
            if (showReturningSignIn) {
                AuthScreen(
                    onAuthSuccess = {
                        showReturningSignIn = false
                        currentUser = Firebase.auth.currentUser
                    },
                    onBack = { showReturningSignIn = false }
                )
            } else {
                OnboardingScreen(
                    initialDisplayName = pendingDraft.displayName,
                    initialDraft = pendingDraft,
                    requireGoogleAuthAtEnd = true,
                    onDraftChanged = { draft ->
                        scope.launch { localPrefs.savePendingOnboardingDraft(draft) }
                    },
                    onReturningSignIn = { showReturningSignIn = true },
                    onAuthCompleted = { currentUser = Firebase.auth.currentUser },
                    onComplete = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
    } else {
        val uid = signedInUser.uid
        key(uid) {
            AuthenticatedCadenceApp(
                uid = uid,
                displayName = signedInUser.displayName.orEmpty(),
                email = signedInUser.email,
                photoUrl = signedInUser.photoUrl?.toString(),
                openFocusTrigger = openFocusTrigger,
                openStopwatchTrigger = openStopwatchTrigger,
                openShieldTrigger = openShieldTrigger,
                isInMultiWindow = isInMultiWindow,
                notifAction = notifAction,
                onNotifActionHandled = onNotifActionHandled,
                calendarBlockPayload = calendarBlockPayload,
                onCalendarBlockHandled = onCalendarBlockHandled,
                onLaunchReady = onLaunchReady
            )
        }
    }
}

@Composable
private fun AuthenticatedCadenceApp(
    uid: String,
    displayName: String,
    email: String?,
    photoUrl: String?,
    openFocusTrigger: Int,
    openStopwatchTrigger: Int,
    openShieldTrigger: Int,
    isInMultiWindow: Boolean,
    notifAction: NotifIntentPayload?,
    onNotifActionHandled: () -> Unit,
    calendarBlockPayload: Pair<String, Int>?,
    onCalendarBlockHandled: () -> Unit,
    onLaunchReady: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(appContext) {
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }
    val repository = remember(db) { CadenceRepository(db) }
    val parityRepo = remember(db) { CadenceParityRepository(db) }
    val aiRepository = remember { AiStudyRepository() }
    val localPrefs = remember(appContext) { LocalPreferences(appContext) }

    val mainVm: CadenceViewModel = viewModel(
        key = "cadence_main_$uid",
        factory = viewModelFactory {
            initializer { CadenceViewModel(appContext, repository, localPrefs, parityRepo) }
        }
    )

    val parityVm: CadenceParityViewModel = viewModel(
        key = "cadence_parity_$uid",
        factory = viewModelFactory {
            initializer { CadenceParityViewModel(appContext, parityRepo, localPrefs) }
        }
    )

    val aiVm: AiAssistantViewModel = viewModel(
        key = "cadence_ai_$uid",
        factory = viewModelFactory {
            initializer { AiAssistantViewModel(aiRepository, repository, localPrefs) }
        }
    )

    val darkTheme by mainVm.darkTheme.collectAsStateWithLifecycle()
    val profileState by mainVm.profileState.collectAsStateWithLifecycle()
    LaunchedEffect(profileState) {
        if (profileState !is UiState.Loading) {
            onLaunchReady()
        }
    }
    val subjectsState by mainVm.subjectsState.collectAsStateWithLifecycle()
    val tasksState by mainVm.tasksState.collectAsStateWithLifecycle()
    val sessionsState by mainVm.sessionsState.collectAsStateWithLifecycle()
    val achievementsState by mainVm.achievementsState.collectAsStateWithLifecycle()
    val timerState by mainVm.timerState.collectAsStateWithLifecycle()
    val remainingMs by mainVm.remainingMs.collectAsStateWithLifecycle()
    val completionFeedback by mainVm.completionFeedback.collectAsStateWithLifecycle()
    val pendingMilestone by mainVm.pendingMilestone.collectAsStateWithLifecycle()
    val proposedSchedule by mainVm.proposedSchedule.collectAsStateWithLifecycle()
    val usageSnapshot by mainVm.usageSnapshot.collectAsStateWithLifecycle()
    val periodUsageSnapshot by mainVm.periodUsageSnapshot.collectAsStateWithLifecycle()
    val usagePeriod by mainVm.usagePeriod.collectAsStateWithLifecycle()
    val launchableApps by mainVm.launchableApps.collectAsStateWithLifecycle()
    val blockedPackages by mainVm.blockedPackages.collectAsStateWithLifecycle()
    val blockAppsDuringFocus by mainVm.blockAppsDuringFocus.collectAsStateWithLifecycle()
    val accessibilityEnabled by mainVm.accessibilityEnabled.collectAsStateWithLifecycle()
    val distractionLimit by mainVm.distractionLimitMinutes.collectAsStateWithLifecycle()
    val selectedDate by mainVm.selectedPlannerDate.collectAsStateWithLifecycle()
    val exportJsonState by mainVm.exportJsonState.collectAsStateWithLifecycle()
    val snackbarMessage by mainVm.snackbarMessage.collectAsStateWithLifecycle()
    val stamps by mainVm.stamps.collectAsStateWithLifecycle()
    val customActivities by mainVm.customActivities.collectAsStateWithLifecycle()
    val updateCheckState by mainVm.updateCheckState.collectAsStateWithLifecycle()
    val pendingUpdateRelease by mainVm.pendingUpdateRelease.collectAsStateWithLifecycle()
    val lockState by StrictLockBridge.state.collectAsStateWithLifecycle()
    val notificationPrefs by mainVm.notificationPrefs.collectAsStateWithLifecycle()
    val alertHistory by mainVm.alertHistory.collectAsStateWithLifecycle()
    val pendingNotifRoute by mainVm.pendingNotifRoute.collectAsStateWithLifecycle()
    val unreadAlertCount = remember(alertHistory) { alertHistory.count { it.unread } }
    var notifPermissionGranted by remember {
        mutableStateOf(CadenceNotificationCenter.hasNotificationPermission(appContext))
    }
    var showDonationCenter by remember { mutableStateOf(false) }

    val themeId by parityVm.themeId.collectAsStateWithLifecycle()
    val ambientScene by parityVm.ambientScene.collectAsStateWithLifecycle()
    val pickerStyle by parityVm.pickerStyle.collectAsStateWithLifecycle()
    val keepScreenOn by parityVm.keepScreenOn.collectAsStateWithLifecycle()
    val stopwatchTenths by parityVm.stopwatchTenths.collectAsStateWithLifecycle()
    val timerStyle by parityVm.timerStyle.collectAsStateWithLifecycle()
    val ambientPreset by parityVm.ambientPreset.collectAsStateWithLifecycle()
    val ambientMix by parityVm.ambientMix.collectAsStateWithLifecycle()
    val ambientVolume by parityVm.ambientVolume.collectAsStateWithLifecycle()
    val completionChimeEnabled by parityVm.completionChimeEnabled.collectAsStateWithLifecycle()
    val uiSoundsEnabled by parityVm.uiSoundsEnabled.collectAsStateWithLifecycle()
    val uiSoundsVolume by parityVm.uiSoundsVolume.collectAsStateWithLifecycle()
    val customAudioUri by parityVm.customAudioUri.collectAsStateWithLifecycle()
    val audioPlaying by parityVm.audioPreviewPlaying.collectAsStateWithLifecycle()
    val calendarSyncState by parityVm.calendarSyncState.collectAsStateWithLifecycle()
    val shortsGuardEnabled by parityVm.shortsGuardEnabled.collectAsStateWithLifecycle()
    val enabledFeedGuards by parityVm.enabledFeedGuards.collectAsStateWithLifecycle()
    val feedGuardDisclosureAccepted by parityVm.shortsGuardDisclosed.collectAsStateWithLifecycle()
    val strictBlockMultiWindow by parityVm.strictBlockMultiWindow.collectAsStateWithLifecycle()
    val oemGuideCompleted by parityVm.oemGuideCompleted.collectAsStateWithLifecycle()
    val screenTimeGoalMinutes by parityVm.screenTimeGoalMinutes.collectAsStateWithLifecycle()
    val onboardingInsight by parityVm.onboardingInsight.collectAsStateWithLifecycle()
    val schedules by parityVm.schedules.collectAsStateWithLifecycle()
    val appBlocklists by parityVm.appBlocklists.collectAsStateWithLifecycle()
    val blockingEvents by parityVm.blockingEvents.collectAsStateWithLifecycle()
    val websiteBlocklists by parityVm.websiteBlocklists.collectAsStateWithLifecycle()
    val youtubeAllowlist by parityVm.youtubeAllowlist.collectAsStateWithLifecycle()
    val publicRooms by parityVm.publicRooms.collectAsStateWithLifecycle()
    val myRooms by parityVm.myRooms.collectAsStateWithLifecycle()
    val selectedRoom by parityVm.selectedRoom.collectAsStateWithLifecycle()
    val roomParticipants by parityVm.roomParticipants.collectAsStateWithLifecycle()
    val roomWaves by parityVm.roomWaves.collectAsStateWithLifecycle()
    val duoPairs by parityVm.duoPairs.collectAsStateWithLifecycle()
    val activeDuoPair = duoPairs.firstOrNull()
    val weeklyLeaderboard by parityVm.weeklyLeaderboard.collectAsStateWithLifecycle()
    val globalLeaderboard by parityVm.globalLeaderboard.collectAsStateWithLifecycle()
    val parityBanner by parityVm.statusBanner.collectAsStateWithLifecycle()

    val willpowerNudgesEnabled by mainVm.localPrefs.willpowerNudgeEnabledFlow.collectAsStateWithLifecycle(initialValue = true)
    val willpowerUseAutoWindow by mainVm.localPrefs.willpowerUseAutoWindowFlow.collectAsStateWithLifecycle(initialValue = true)
    val willpowerCustomHour by mainVm.localPrefs.willpowerCustomHourFlow.collectAsStateWithLifecycle(initialValue = 16)
    val zeroRiskDefaultEnabled by mainVm.localPrefs.zeroRiskDefaultEnabledFlow.collectAsStateWithLifecycle(initialValue = false)

    val aiMode by aiVm.selectedMode.collectAsStateWithLifecycle()
    val chatTurns by aiVm.chatTurns.collectAsStateWithLifecycle()
    val chatState by aiVm.chatState.collectAsStateWithLifecycle()
    val notesState by aiVm.notesState.collectAsStateWithLifecycle()
    val planState by aiVm.planState.collectAsStateWithLifecycle()
    val dailyTipState by aiVm.dailyTipState.collectAsStateWithLifecycle()
    val briefingState by aiVm.briefingState.collectAsStateWithLifecycle()
    val addedPlanKeys by aiVm.addedPlanKeys.collectAsStateWithLifecycle()
    val savedArtifacts by aiVm.savedArtifacts.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(CadenceTab.HOME) }
    var showProfileSettings by remember { mutableStateOf(false) }
    var showNotificationSettings by remember { mutableStateOf(false) }
    var showAlertCenter by remember { mutableStateOf(false) }
    var showTrustCenter by remember { mutableStateOf(false) }
    var showKoraAi by remember { mutableStateOf(false) }
    var showStampsArchive by remember { mutableStateOf(false) }
    var showProgressHub by remember { mutableStateOf(false) }
    var showWeeklyRecap by remember { mutableStateOf(false) }
    var showTutorialReplay by remember { mutableStateOf(false) }
    var isFocusImmersive by remember { mutableStateOf(false) }
    var openRoomsSignal by remember { mutableIntStateOf(0) }
    var openAudioMixerSignal by remember { mutableIntStateOf(0) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            mainVm.clearSnackbar()
        }
    }
    LaunchedEffect(parityBanner) {
        parityBanner?.let {
            snackbarHostState.showSnackbar(it)
            parityVm.clearBanner()
        }
    }

    LaunchedEffect(openFocusTrigger) {
        if (openFocusTrigger > 0) {
            showProfileSettings = false
            showNotificationSettings = false
            showAlertCenter = false
            showDonationCenter = false
            showTrustCenter = false
            showKoraAi = false
            showStampsArchive = false
            showProgressHub = false
            showWeeklyRecap = false
            showTutorialReplay = false
            currentTab = CadenceTab.FOCUS
        }
    }

    LaunchedEffect(openStopwatchTrigger) {
        if (openStopwatchTrigger > 0) {
            showProfileSettings = false
            showNotificationSettings = false
            showAlertCenter = false
            showDonationCenter = false
            showTrustCenter = false
            showKoraAi = false
            showStampsArchive = false
            showTutorialReplay = false
            if (!timerState.running) {
                mainVm.configureTimerDraft(
                    plannedMinutes = timerState.plannedMinutes,
                    breakMinutes = timerState.breakMinutes,
                    phase = "FOCUS",
                    timerMode = FocusTimerMode.STOPWATCH
                )
            }
            currentTab = CadenceTab.FOCUS
        }
    }

    LaunchedEffect(openShieldTrigger) {
        if (openShieldTrigger > 0) {
            showProfileSettings = false
            showNotificationSettings = false
            showAlertCenter = false
            showDonationCenter = false
            showTrustCenter = false
            showKoraAi = false
            showStampsArchive = false
            showWeeklyRecap = false
            showTutorialReplay = false
            currentTab = CadenceTab.SHIELD
        }
    }

    LaunchedEffect(isInMultiWindow, timerState.running, timerState.strictCommitted, strictBlockMultiWindow) {
        if (isInMultiWindow && timerState.running && timerState.strictCommitted && strictBlockMultiWindow) {
            StrictLockBridge.recordBlockedAttempt(
                pkg = "split_screen",
                label = "Split-screen view",
                reason = "Return to full-screen to stay inside Strict Focus"
            )
        }
    }

    LaunchedEffect(notifAction) {
        val payload = notifAction ?: return@LaunchedEffect
        mainVm.handleNotificationIntentPayload(
            action = payload.action,
            alertId = payload.alertId,
            taskId = payload.taskId,
            title = payload.title,
            durationMinutes = payload.durationMinutes
        )
        onNotifActionHandled()
    }

    LaunchedEffect(pendingNotifRoute) {
        val route = pendingNotifRoute ?: return@LaunchedEffect
        showAlertCenter = false
        showNotificationSettings = false
        showProfileSettings = false
        showTrustCenter = false
        showKoraAi = false
        showStampsArchive = false
        showProgressHub = false
        showWeeklyRecap = false
        showTutorialReplay = false
        showDonationCenter = false
        when (route) {
            "FOCUS" -> currentTab = CadenceTab.FOCUS
            "SHIELD" -> currentTab = CadenceTab.SHIELD
            "PLAN" -> currentTab = CadenceTab.PLAN
        }
        mainVm.consumeNotifRoute()
    }

    LaunchedEffect(Unit) {
        CadenceNotificationCenter.ensureAllChannels(appContext)
        parityVm.refreshCalendarSync()
    }

    LaunchedEffect(calendarBlockPayload, accessibilityEnabled) {
        if (calendarBlockPayload != null) {
            val (rawTitle, mins) = calendarBlockPayload
            val cleanTitle = CalendarFocusEngine.cleanBlockTitle(rawTitle)
            if (!timerState.running) {
                mainVm.configureTimerDraft(
                    plannedMinutes = mins.coerceIn(CalendarFocusEngine.MIN_BLOCK_MINUTES, CalendarFocusEngine.MAX_BLOCK_MINUTES),
                    breakMinutes = 5,
                    phase = "FOCUS",
                    subjectName = cleanTitle,
                    taskTitle = cleanTitle,
                    disciplineMode = if (accessibilityEnabled) DisciplineMode.STRICT else DisciplineMode.MANUAL,
                    timerMode = FocusTimerMode.COUNTDOWN
                )
            }
            currentTab = CadenceTab.FOCUS
            onCalendarBlockHandled()
        }
    }

    val sessionsForDip = (sessionsState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(sessionsState is UiState.Success, profileState is UiState.Success) {
        val loadedSessions = (sessionsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val loadedProfile = (profileState as? UiState.Success)?.data ?: return@LaunchedEffect
        mainVm.seedHistoricalMilestonesIfNeeded(loadedSessions, loadedProfile.currentStreak.toInt())
        mainVm.checkForUpdatesIfDue()
    }
    val willpowerInsight = remember(sessionsForDip, blockingEvents, onboardingInsight.hardestWindow, willpowerUseAutoWindow, willpowerCustomHour) {
        WillpowerDipEngine.detectDipWindow(
            sessions = sessionsForDip,
            blockingEvents = blockingEvents,
            hardestWindow = onboardingInsight.hardestWindow,
            useAutoWindow = willpowerUseAutoWindow,
            customHour = willpowerCustomHour
        )
    }

    LaunchedEffect(willpowerInsight.startHour, willpowerNudgesEnabled, willpowerUseAutoWindow, willpowerCustomHour) {
        if (willpowerNudgesEnabled) {
            mainVm.syncWillpowerNudgeSchedule(willpowerInsight.startHour)
        }
    }

    LaunchedEffect(timerState.running, timerState.paused) {
        parityVm.ensureAudioForFocus(timerState.running && !timerState.paused)
    }

    // Play ritual focus cues cleanly on state transitions (handles UI, tile, and shortcut starts alike)
    var previousTimerSnapshot by remember { mutableStateOf<Triple<Boolean, Boolean, String>?>(null) }
    LaunchedEffect(timerState.running, timerState.paused, timerState.phase) {
        val current = Triple(timerState.running, timerState.paused, timerState.phase)
        val prev = previousTimerSnapshot
        previousTimerSnapshot = current
        if (prev == null || prev == current) return@LaunchedEffect
        val (prevRun, prevPaused, prevPhase) = prev
        val (run, paused, phase) = current
        when {
            !prevRun && run && !paused -> parityVm.playRitualCue(
                if (phase == "FOCUS") RitualSoundCue.FOCUS_START else RitualSoundCue.BREAK_START
            )
            prevRun && prevPaused && run && !paused -> parityVm.playRitualCue(RitualSoundCue.FOCUS_RESUME)
            prevRun && !prevPaused && run && paused -> parityVm.playRitualCue(RitualSoundCue.FOCUS_PAUSE)
            prevRun && run && !paused && prevPhase != phase -> parityVm.playRitualCue(
                if (phase == "FOCUS") RitualSoundCue.FOCUS_START else RitualSoundCue.BREAK_START
            )
        }
    }

    LaunchedEffect(
        timerState.running,
        timerState.paused,
        timerState.timerMode,
        timerState.endEpochMs,
        timerState.startedEpochMs,
        timerState.remainingMsWhenPaused,
        timerState.elapsedMsWhenPaused,
        timerState.phase,
        timerState.subjectName
    ) {
        val isStopwatch = timerState.timerMode == FocusTimerMode.STOPWATCH.name
        val phaseLabel = when (timerState.phase) {
            "SHORT_BREAK" -> "Break"
            "LONG_BREAK" -> "Long Break"
            else -> "Focus"
        }
        CadenceFocusTileService.updateTileCache(
            appContext,
            QuickTileSnapshot(
                running = timerState.running,
                paused = timerState.paused,
                isStopwatch = isStopwatch,
                endEpochMs = timerState.endEpochMs,
                startedEpochMs = timerState.startedEpochMs,
                remainingOrElapsedMs = if (isStopwatch) timerState.elapsedMsWhenPaused else timerState.remainingMsWhenPaused,
                phaseLabel = phaseLabel,
                subjectName = timerState.subjectName
            )
        )
    }

    LaunchedEffect(activeDuoPair?.inviteCode, timerState.running, timerState.paused, timerState.phase, timerState.endEpochMs) {
        if (activeDuoPair != null) {
            parityVm.syncDuoPresence(
                pair = activeDuoPair,
                running = timerState.running,
                paused = timerState.paused,
                phase = timerState.phase,
                endEpochMs = timerState.endEpochMs
            )
        }
    }

    // Sync daily quotas, scheduled BLOCK_SCHEDULE windows, Feed Guard targets, and anti-bypass flags into StrictLockBridge
    LaunchedEffect(
        appBlocklists, usageSnapshot, shortsGuardEnabled, enabledFeedGuards,
        feedGuardDisclosureAccepted, strictBlockMultiWindow, blockedPackages, schedules,
        blockAppsDuringFocus, timerState.running, timerState.paused, timerState.phase,
        timerState.disciplineMode, timerState.timerMode, timerState.endEpochMs
    ) {
        val usageMap = usageSnapshot.entries.associate { it.packageName to it.minutesToday }
        val limitReached = appBlocklists
            .filter { list ->
                val used = list.packageNames.sumOf { usageMap[it] ?: 0 }
                DisciplineRuleEngine.isDailyQuotaExceeded(list, used)
            }
            .flatMap { it.packageNames }
            .toSet()

        val cal = Calendar.getInstance()
        val isoDay = DateUtils.todayIsoDayOfWeek().toInt()
        val minsOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val activeBlockSched = schedules.firstOrNull { s ->
            s.scheduleType == ScheduleType.BLOCK_SCHEDULE.name &&
                DisciplineRuleEngine.isScheduleActiveNow(s, isoDay, minsOfDay)
        }
        val scheduledPkgs = activeBlockSched?.let { sched ->
            if (sched.linkedBlocklistId.isNotBlank()) {
                appBlocklists.firstOrNull { it.id == sched.linkedBlocklistId }?.packageNames?.toSet().orEmpty()
            } else {
                blockedPackages
            }
        }.orEmpty()

        val effectiveFocusPackages = DisciplineRuleEngine.resolveFocusBlockedPackages(blockedPackages, appBlocklists)
        val focusLockLive = DisciplineRuleEngine.shouldBlockDuringFocus(
            running = timerState.running,
            paused = timerState.paused,
            phase = timerState.phase,
            autoBlockDuringFocus = blockAppsDuringFocus,
            strictMode = timerState.disciplineMode == DisciplineMode.STRICT.name,
            isStopwatch = timerState.timerMode == FocusTimerMode.STOPWATCH.name,
            activeEndEpochMs = timerState.endEpochMs,
            nowEpochMs = System.currentTimeMillis()
        )
        mainVm.syncFocusBlockedRules(effectiveFocusPackages - blockedPackages)
        StrictLockBridge.updateLock(
            active = focusLockLive,
            blockedPackages = effectiveFocusPackages,
            activeEndEpochMs = if (focusLockLive) timerState.endEpochMs else 0L,
            limitReachedPackages = limitReached,
            shortsGuardEnabled = shortsGuardEnabled || enabledFeedGuards.isNotEmpty(),
            scheduledBlockingActive = activeBlockSched != null,
            scheduledBlockPackages = scheduledPkgs,
            scheduledBlockTitle = activeBlockSched?.title.orEmpty(),
            enabledFeedGuards = enabledFeedGuards,
            feedGuardDisclosureAccepted = feedGuardDisclosureAccepted,
            strictBlockMultiWindow = strictBlockMultiWindow,
            strictFocusMode = focusLockLive && timerState.disciplineMode == DisciplineMode.STRICT.name
        )
    }

    val resolvedName = (profileState as? UiState.Success)?.data?.displayName?.ifBlank { displayName } ?: displayName
    LaunchedEffect(completionFeedback) {
        val fb = completionFeedback ?: return@LaunchedEffect
        parityVm.playCompletionForMinutes(fb.minutesFocused)
        val prof = (profileState as? UiState.Success)?.data
        parityVm.recordSessionToSocial(
            displayName = resolvedName.ifBlank { "Student" },
            photoUrl = photoUrl,
            minutesFocused = fb.minutesFocused,
            streakDays = prof?.currentStreak?.toInt() ?: 0,
            examTag = prof?.academicLevel.orEmpty(),
            activeRoom = selectedRoom ?: myRooms.firstOrNull(),
            activeDuoPair = activeDuoPair
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted || CadenceNotificationCenter.hasNotificationPermission(appContext)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifPermissionGranted = CadenceNotificationCenter.hasNotificationPermission(appContext)
                mainVm.refreshSystemPermissionsAndUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !CadenceNotificationCenter.hasNotificationPermission(appContext)
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        notifPermissionGranted = CadenceNotificationCenter.hasNotificationPermission(appContext)
        mainVm.refreshSystemPermissionsAndUsage()
    }

    var showUrgePausePreview by remember { mutableStateOf(false) }

    CadenceTheme(darkTheme = darkTheme, themeId = themeId) {
        CompositionLocalProvider(
            LocalRitualSoundPlayer provides { cue -> parityVm.playRitualCue(cue) }
        ) {
        val realShieldActive = lockState.showShieldScreen && (
            lockState.active ||
                lockState.limitReachedPackages.isNotEmpty() ||
                lockState.scheduledBlockingActive ||
                lockState.enabledFeedGuards.isNotEmpty()
            )
        if (realShieldActive || showUrgePausePreview) {
            val isPractice = showUrgePausePreview && !realShieldActive
            val shieldRemMs = if (!isPractice && lockState.activeEndEpochMs > 0L) {
                (lockState.activeEndEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
            } else 0L
            val targetLabel = if (isPractice) {
                "Short-form feed"
            } else {
                lockState.lastBlockedLabel.ifBlank { "Distracting app" }
            }
            FocusShieldOverlay(
                blockedAppPackage = if (isPractice) "" else lockState.lastBlockedPackage,
                blockedAppLabel = targetLabel,
                reason = if (isPractice) "Practice preview — real blocks trigger this breath automatically." else lockState.lastBlockReason,
                attempts = if (isPractice) 0 else lockState.distractionAttempts,
                remainingFocusMs = shieldRemMs,
                isPractice = isPractice,
                onReturnToStudy = {
                    if (isPractice) {
                        showUrgePausePreview = false
                        mainVm.emitMessage("Practice breath complete — real intercepts earn +15 XP.")
                    } else {
                        val eventType = if (lockState.lastBlockIsFeedGuard) {
                            BlockingEventType.SHORTS_INTERCEPTED
                        } else {
                            BlockingEventType.BLOCKED
                        }
                        StrictLockBridge.dismissShield()
                        parityVm.logBlockingEvent("Urge Pause", targetLabel, eventType)
                        mainVm.awardUrgeResistedReward(targetLabel)
                        parityVm.playRitualCue(RitualSoundCue.URGE_RESISTED)
                        currentTab = CadenceTab.FOCUS
                    }
                },
                onEmergencyPause = {
                    if (isPractice) {
                        showUrgePausePreview = false
                    } else {
                        StrictLockBridge.grantEmergencyPause(300_000L)
                        parityVm.logBlockingEvent("Urge Pause", targetLabel, BlockingEventType.EXCEPTION_GRANTED, 5)
                        mainVm.emitMessage("5-minute intentional pass granted.")
                    }
                }
            )
            return@CompositionLocalProvider
        }

        if (showTutorialReplay) {
            CadenceTutorialFlow(
                onSkip = { showTutorialReplay = false },
                onDone = { showTutorialReplay = false }
            )
            return@CompositionLocalProvider
        }

        when (val pState = profileState) {
            is UiState.Loading -> {
                AtmosphericBackdrop(
                    modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    AppShellShimmerSkeleton()
                }
            }

            is UiState.Error -> {
                AtmosphericBackdrop(
                    modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    Box(modifier = Modifier.padding(24.dp)) {
                        ErrorBanner(
                            message = pState.message,
                            onRetry = { signOutUser(credentialManager, scope) }
                        )
                    }
                }
            }

            is UiState.Success -> {
                val profile = pState.data
                val pendingDraft by mainVm.localPrefs.pendingOnboardingDraftFlow.collectAsStateWithLifecycle(initialValue = PendingOnboardingDraft())
                if (profile == null || !profile.onboardingComplete) {
                    if (pendingDraft.hasPendingDraft) {
                        LaunchedEffect(pendingDraft.hasPendingDraft, uid) {
                            val derivedWindow = when {
                                pendingDraft.focusStartHour < 11 -> StudyWindow.MORNING
                                pendingDraft.focusStartHour < 16 -> StudyWindow.AFTERNOON
                                else -> StudyWindow.EVENING
                            }
                            parityVm.saveOnboardingInsight(
                                OnboardingInsightRecord(
                                    reportedDailyScreenHours = pendingDraft.reportedDailyScreenHours,
                                    dailyReclaimGoalHours = pendingDraft.dailyReclaimGoalHours,
                                    biggestLeak = pendingDraft.biggestLeak,
                                    hardestWindow = pendingDraft.hardestWindow,
                                    desiredOutcome = pendingDraft.desiredOutcome,
                                    archetype = pendingDraft.archetype,
                                    pledgeSignedAtEpochMs = pendingDraft.pledgeSignedAtEpochMs
                                )
                            )
                            mainVm.completeOnboarding(
                                displayName = pendingDraft.displayName.ifBlank { displayName.ifBlank { "Student" } },
                                level = AcademicLevel.HIGH_SCHOOL,
                                dailyGoalMinutes = pendingDraft.dailyGoalMinutes,
                                weeklyGoalMinutes = pendingDraft.weeklyGoalMinutes,
                                dailyScreenTimeGoalMinutes = pendingDraft.screenTimeGoalMinutes,
                                schoolStartHour = pendingDraft.focusStartHour,
                                schoolEndHour = pendingDraft.focusEndHour,
                                wakeUpMinutes = pendingDraft.wakeUpMinutes,
                                focusDaysOfWeek = listOf(1L, 2L, 3L, 4L, 5L),
                                window = derivedWindow,
                                disciplineMode = DisciplineMode.MANUAL,
                                subjects = emptyList(),
                                onboardingGoals = listOf("Study"),
                                tutorialCompleted = true
                            )
                            mainVm.localPrefs.clearPendingOnboardingDraft()
                        }
                        AtmosphericBackdrop(
                            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            PlantingSeedState("Planting your seed…")
                        }
                    } else {
                        OnboardingScreen(
                            initialDisplayName = displayName,
                            initialDraft = pendingDraft,
                            requireGoogleAuthAtEnd = false,
                            onComplete = { name, level, dailyGoal, weeklyGoal, stGoal, startH, endH, wakeUp, days, window, mode, subs, goals, tutDone ->
                                mainVm.completeOnboarding(
                                    displayName = name,
                                    level = level,
                                    dailyGoalMinutes = dailyGoal,
                                    weeklyGoalMinutes = weeklyGoal,
                                    dailyScreenTimeGoalMinutes = stGoal,
                                    schoolStartHour = startH,
                                    schoolEndHour = endH,
                                    wakeUpMinutes = wakeUp,
                                    focusDaysOfWeek = days,
                                    window = window,
                                    disciplineMode = mode,
                                    subjects = subs,
                                    onboardingGoals = goals,
                                    tutorialCompleted = tutDone
                                )
                            },
                            onSaveInsight = { parityVm.saveOnboardingInsight(it) }
                        )
                    }
                } else {
                    // Existing user with completed profile: silently clear any stale guest draft
                    LaunchedEffect(profile.onboardingComplete, pendingDraft.hasPendingDraft) {
                        if (pendingDraft.hasPendingDraft) {
                            mainVm.localPrefs.clearPendingOnboardingDraft()
                        }
                    }
                    val subjects = (subjectsState as? UiState.Success)?.data.orEmpty()
                    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
                    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
                    val achievements = (achievementsState as? UiState.Success)?.data.orEmpty()

                    LaunchedEffect(tasks, schedules, appBlocklists, usageSnapshot, profile.currentStreak, sessions, notificationPrefs.masterEnabled, notificationPrefs.tasksSchedulesEnabled, notificationPrefs.streakWillpowerEnabled, notificationPrefs.shieldLimitsEnabled) {
                        val todayKeyNow = DateUtils.todayKey()
                        val todayMin = sessions
                            .filter { it.status == com.example.data.SessionStatus.COMPLETED.name && it.dateKey == todayKeyNow }
                            .sumOf { it.actualMinutes.toInt() }
                        mainVm.syncNotificationTriggers(
                            tasks = tasks,
                            schedules = schedules,
                            blocklists = appBlocklists,
                            usageSnapshot = usageSnapshot,
                            currentStreakDays = profile.currentStreak.toInt(),
                            todayFocusedMinutes = todayMin
                        )
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavRail = maxWidth >= 600.dp
                        val immersiveActive = isFocusImmersive &&
                            currentTab == CadenceTab.FOCUS &&
                            !showProfileSettings && !showNotificationSettings && !showTrustCenter && !showKoraAi && !showStampsArchive && !showProgressHub
                        val showChrome = !immersiveActive && !showProfileSettings && !showNotificationSettings && !showTrustCenter && !showKoraAi && !showStampsArchive && !showProgressHub

                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = if (immersiveActive) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
                            bottomBar = {
                                if (!useNavRail && showChrome) {
                                    CadenceBottomBar(
                                        currentTab = currentTab,
                                        onSelect = { currentTab = it }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            val contentModifier = if (immersiveActive) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier.fillMaxSize().padding(innerPadding)
                            }
                            AtmosphericBackdrop(modifier = contentModifier) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    if (useNavRail && showChrome) {
                                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                            CadenceTab.entries.forEach { tab ->
                                                val selected = currentTab == tab
                                                NavigationRailItem(
                                                    selected = selected,
                                                    onClick = { currentTab = tab },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                                                            contentDescription = tab.label
                                                        )
                                                    },
                                                    label = { Text(tab.label) },
                                                    modifier = Modifier.testTag("rail_${tab.route}")
                                                )
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                        val screenKey = when {
                                            showProgressHub -> "PROGRESS"
                                            showStampsArchive -> "STAMPS"
                                            showTrustCenter -> "TRUST_CENTER"
                                            showNotificationSettings -> "NOTIFICATIONS"
                                            showProfileSettings -> "SETTINGS"
                                            showKoraAi -> "KORA"
                                            else -> currentTab.route
                                        }
                                        val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
                                        AnimatedContent(
                                            targetState = screenKey,
                                            transitionSpec = {
                                                if (reducedMotion) {
                                                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                                } else {
                                                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                                        slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 32 }) togetherWith
                                                        fadeOut(tween(130))
                                                }
                                            },
                                            label = "main_nav_transition"
                                        ) { activeKey ->
                                            when (activeKey) {
                                                "PROGRESS" -> ProgressHubScreen(
                                                    profile = profile,
                                                    sessions = sessions,
                                                    achievements = achievements,
                                                    xpEarnedToday = mainVm.xpEarnedToday(),
                                                    weeklyLeaderboard = weeklyLeaderboard,
                                                    globalLeaderboard = globalLeaderboard,
                                                    currentUid = uid,
                                                    insightRecord = onboardingInsight,
                                                    blockingEvents = blockingEvents,
                                                    onRenewPledge = { parityVm.renewFocusPledge() },
                                                    onUpdateDailyGoal = { newGoal ->
                                                        mainVm.updatePreferences(
                                                            mapOf(
                                                                "dailyGoalMinutes" to newGoal.toLong(),
                                                                "weeklyGoalMinutes" to (newGoal * 5).toLong()
                                                            ),
                                                            "Daily study goal updated"
                                                        )
                                                    },
                                                    onFocusSubject = { subject ->
                                                        if (!timerState.running) {
                                                            mainVm.configureTimerDraft(
                                                                plannedMinutes = timerState.plannedMinutes,
                                                                breakMinutes = timerState.breakMinutes,
                                                                phase = "FOCUS",
                                                                subjectName = subject
                                                            )
                                                        }
                                                        showProgressHub = false
                                                        currentTab = CadenceTab.FOCUS
                                                    },
                                                    onOpenWeeklyRecap = { showWeeklyRecap = true },
                                                    onBack = { showProgressHub = false }
                                                )

                                                "STAMPS" -> SessionStampsArchiveScreen(
                                                    stamps = stamps,
                                                    stampStore = mainVm.stampStore,
                                                    onDeletePhoto = { mainVm.deleteStampPhoto(it) },
                                                    onDeleteStamp = { mainVm.deleteStamp(it) },
                                                    onBack = { showStampsArchive = false },
                                                    onUpdateStamp = {
                                                        parityVm.playRitualCue(RitualSoundCue.STAMP_SEAL)
                                                        mainVm.saveSessionStamp(it)
                                                    }
                                                )

                                                "TRUST_CENTER" -> TrustCenterScreen(
                                                    accessibilityEnabled = accessibilityEnabled,
                                                    exportJsonState = exportJsonState,
                                                    onBack = { showTrustCenter = false },
                                                    onRequestExport = { mainVm.generateDataExport() },
                                                    onClearExport = { mainVm.clearExportState() },
                                                    onDeleteAllStampPhotos = { mainVm.deleteAllStampPhotos() },
                                                    onDeleteAllData = {
                                                        mainVm.deleteAllDataAndSignOut {
                                                            signOutUser(credentialManager, scope)
                                                        }
                                                    },
                                                    onNotifyMessage = { mainVm.emitMessage(it) },
                                                    onOpenDonationCenter = { showDonationCenter = true },
                                                    updateCheckState = updateCheckState,
                                                    onCheckForUpdates = { mainVm.checkForUpdatesManual() }
                                                )

                                                "SETTINGS" -> ProfileSettingsScreen(
                                                    profile = profile,
                                                    email = email,
                                                    photoUrl = photoUrl,
                                                    darkTheme = darkTheme,
                                                    usageGranted = usageSnapshot.permissionGranted,
                                                    accessibilityEnabled = accessibilityEnabled,
                                                    distractionLimitMinutes = distractionLimit,
                                                    exportJsonState = exportJsonState,
                                                    customActivities = customActivities,
                                                    onAddCustomActivity = { mainVm.addCustomActivity(it) },
                                                    onRemoveCustomActivity = { mainVm.removeCustomActivity(it) },
                                                    onDeleteAllStampPhotos = { mainVm.deleteAllStampPhotos() },
                                                    onReplayTutorial = { showTutorialReplay = true },
                                                    onOpenStampsArchive = {
                                                        showProfileSettings = false
                                                        showStampsArchive = true
                                                    },
                                                    onBack = { showProfileSettings = false },
                                                    onOpenTrustCenter = { showTrustCenter = true },
                                                    onToggleTheme = { mainVm.updateTheme(it) },
                                                    onUpdatePrefs = { updates, msg -> mainVm.updatePreferences(updates, msg) },
                                                    onSetDistractionLimit = { mainVm.setDistractionLimit(it) },
                                                    onRequestExport = { mainVm.generateDataExport() },
                                                    onClearExport = { mainVm.clearExportState() },
                                                    onSignOut = {
                                                        showProfileSettings = false
                                                        showTrustCenter = false
                                                        signOutUser(credentialManager, scope)
                                                    },
                                                    onDeleteAllData = {
                                                        mainVm.deleteAllDataAndSignOut {
                                                            signOutUser(credentialManager, scope)
                                                        }
                                                    },
                                                    themeId = themeId,
                                                    timerStyle = timerStyle,
                                                    screenTimeGoalMinutes = screenTimeGoalMinutes,
                                                    shortsGuardEnabled = shortsGuardEnabled,
                                                    onSelectThemeId = { parityVm.selectTheme(it) },
                                                    onSelectTimerStyle = { parityVm.selectTimerStyle(it) },
                                                    onSetScreenTimeGoal = { parityVm.setScreenTimeGoal(it) },
                                                    willpowerInsight = willpowerInsight,
                                                    willpowerNudgesEnabled = willpowerNudgesEnabled,
                                                    willpowerUseAutoWindow = willpowerUseAutoWindow,
                                                    willpowerCustomHour = willpowerCustomHour,
                                                    zeroRiskDefaultEnabled = zeroRiskDefaultEnabled,
                                                    onToggleWillpowerNudges = { enabled ->
                                                        mainVm.setWillpowerNudgeEnabled(enabled, willpowerInsight.startHour)
                                                    },
                                                    onToggleWillpowerAutoWindow = { auto ->
                                                        val resolved = if (auto) willpowerInsight.startHour else willpowerCustomHour
                                                        mainVm.setWillpowerUseAutoWindow(auto, resolved)
                                                    },
                                                    onOpenDonationCenter = { showDonationCenter = true },
                                                    updateCheckState = updateCheckState,
                                                    onCheckForUpdates = { mainVm.checkForUpdatesManual() },
                                                    onSelectWillpowerCustomHour = { hour ->
                                                        mainVm.setWillpowerCustomHour(hour)
                                                    },
                                                    onToggleZeroRiskDefault = { enabled ->
                                                        mainVm.setZeroRiskDefaultEnabled(enabled)
                                                    },
                                                    onPreviewWillpowerNudge = {
                                                        mainVm.previewWillpowerNudge(willpowerInsight.windowLabel)
                                                    },
                                                    onQuickAccessMessage = { msg -> mainVm.emitMessage(msg) },
                                                    uiSoundsEnabled = uiSoundsEnabled,
                                                    uiSoundsVolume = uiSoundsVolume,
                                                    onToggleUiSounds = { parityVm.setUiSoundsEnabled(it) },
                                                    onUiSoundsVolumeChange = { parityVm.setUiSoundsVolume(it) },
                                                    onPreviewUiSounds = { parityVm.previewRitualPack() },
                                                    notificationSummary = NotificationPolicyEngine.summarySubtitle(notificationPrefs, notifPermissionGranted),
                                                    onOpenNotifications = { showNotificationSettings = true }
                                                )

                                                "NOTIFICATIONS" -> NotificationSettingsScreen(
                                                    prefs = notificationPrefs,
                                                    osPermissionGranted = notifPermissionGranted,
                                                    unreadCount = unreadAlertCount,
                                                    onBack = { showNotificationSettings = false },
                                                    onRequestPermission = {
                                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                        } else {
                                                            notifPermissionGranted = true
                                                        }
                                                    },
                                                    onToggleMaster = { mainVm.setNotificationMasterEnabled(it) },
                                                    onToggleCategory = { cat, on -> mainVm.setNotificationCategoryEnabled(cat, on) },
                                                    onUpdateQuietHours = { on, start, end -> mainVm.setQuietHours(on, start, end) },
                                                    onDailyCapChange = { mainVm.setNotificationDailyCap(it) },
                                                    onSendTestAlert = { mainVm.sendTestNotification() },
                                                    onOpenAlertCenter = { showAlertCenter = true }
                                                )

                                                "KORA" -> AiAssistantScreen(
                                                    selectedMode = aiMode,
                                                    profile = profile,
                                                    subjects = subjects,
                                                    tasks = tasks,
                                                    sessions = sessions,
                                                    chatTurns = chatTurns,
                                                    chatState = chatState,
                                                    notesState = notesState,
                                                    planState = planState,
                                                    savedArtifacts = savedArtifacts,
                                                    briefingState = briefingState,
                                                    addedPlanKeys = addedPlanKeys,
                                                    onRefreshBriefing = {
                                                        aiVm.refreshWeeklyBriefing(profile, sessions, tasks, blockingEvents, usageSnapshot)
                                                    },
                                                    onSelectMode = { aiVm.selectMode(it) },
                                                    onNewChat = { aiVm.startNewChat() },
                                                    onSendChat = { msg, subName ->
                                                        aiVm.sendTutorOrCoachMessage(
                                                            msg,
                                                            profile,
                                                            subName,
                                                            sessions,
                                                            tasks,
                                                            blockingEvents,
                                                            usageSnapshot
                                                        )
                                                    },
                                                    onGenerateNotes = { subName, text, bmp ->
                                                        aiVm.generateNotesKit(profile.academicLevel, subName, text, bmp)
                                                    },
                                                    onGeneratePlan = { constraint ->
                                                        aiVm.generateAiStudyPlan(profile, tasks, constraint)
                                                    },
                                                    onAddPlanBlockToPlanner = { item ->
                                                        val matchedSubject = subjects.firstOrNull {
                                                            it.name.equals(item.subject, ignoreCase = true)
                                                        }
                                                        aiVm.markPlanBlockAdded(item)
                                                        mainVm.addTask(
                                                            title = item.title,
                                                            notes = item.rationale,
                                                            subject = matchedSubject,
                                                            taskType = TaskType.TASK,
                                                            priority = PriorityLevel.MEDIUM,
                                                            difficulty = DifficultyLevel.MEDIUM,
                                                            estimatedMinutes = item.estimatedMinutes,
                                                            dueDate = DateUtils.offsetDateKey(item.dayOffset),
                                                            scheduledDate = DateUtils.offsetDateKey(item.dayOffset),
                                                            scheduledStartMinutes = item.startMinutesOfDay,
                                                            recurrence = RecurrenceType.NONE
                                                        )
                                                    },
                                                    onBack = { showKoraAi = false }
                                                )

                                                else -> when (currentTab) {
                                                    CadenceTab.HOME -> HomeScreen(
                                                        profile = profile,
                                                        photoUrl = photoUrl,
                                                        tasks = tasks,
                                                        sessions = sessions,
                                                        stamps = stamps,
                                                        schedules = schedules,
                                                        dailyTipState = dailyTipState,
                                                        onRequestDailyTip = { aiVm.refreshDailyTip(profile, sessions, tasks) },
                                                        onQuickStartFocus = { task ->
                                                            if (task != null) {
                                                                mainVm.configureTimerDraft(
                                                                    plannedMinutes = task.estimatedMinutes.toInt().coerceIn(15, 90),
                                                                    breakMinutes = 5,
                                                                    phase = "FOCUS",
                                                                    subjectId = task.subjectId,
                                                                    subjectName = task.subjectName.ifBlank { "Study" },
                                                                    taskId = task.id,
                                                                    taskTitle = task.title,
                                                                    disciplineMode = DisciplineMode.safeParse(profile.defaultDisciplineMode)
                                                                )
                                                            }
                                                            currentTab = CadenceTab.FOCUS
                                                        },
                                                        onToggleTask = { task ->
                                                            if (TaskStatus.safeParse(task.status) != TaskStatus.COMPLETED) {
                                                                parityVm.playRitualCue(RitualSoundCue.TASK_COMPLETE)
                                                            }
                                                            mainVm.toggleTaskDone(task)
                                                        },
                                                        onOpenPlanner = { currentTab = CadenceTab.PLAN },
                                                        onOpenAi = { showKoraAi = true },
                                                        onOpenProfile = { showProfileSettings = true },
                                                        onUpdateDailyGoal = { newGoal ->
                                                            mainVm.updatePreferences(
                                                                mapOf(
                                                                    "dailyGoalMinutes" to newGoal.toLong(),
                                                                    "weeklyGoalMinutes" to (newGoal * 5).toLong()
                                                                ),
                                                                "Daily study goal updated"
                                                            )
                                                        },
                                                        onOpenStampsArchive = { showStampsArchive = true },
                                                        subjects = subjects,
                                                        activeRoom = myRooms.firstOrNull(),
                                                        usageSnapshot = usageSnapshot,
                                                        screenTimeGoalMinutes = screenTimeGoalMinutes,
                                                        onOpenShield = { currentTab = CadenceTab.SHIELD },
                                                        onOpenRooms = {
                                                            myRooms.firstOrNull()?.let { parityVm.openRoom(it) }
                                                            openRoomsSignal += 1
                                                            currentTab = CadenceTab.FOCUS
                                                        },
                                                        onQuickStartStopwatch = {
                                                            if (!timerState.running) {
                                                                mainVm.configureTimerDraft(
                                                                    plannedMinutes = timerState.plannedMinutes,
                                                                    breakMinutes = timerState.breakMinutes,
                                                                    phase = "FOCUS",
                                                                    timerMode = FocusTimerMode.STOPWATCH
                                                                )
                                                            }
                                                            currentTab = CadenceTab.FOCUS
                                                        },
                                                        onOpenProgressHub = { showProgressHub = true },
                                                        briefingState = briefingState,
                                                        onGenerateBriefing = {
                                                            aiVm.selectMode(AiMode.COACH)
                                                            aiVm.refreshWeeklyBriefing(profile, sessions, tasks, blockingEvents, usageSnapshot)
                                                            showKoraAi = true
                                                        },
                                                        currentUid = uid,
                                                        duoPair = activeDuoPair,
                                                        onWaveDuo = {
                                                            activeDuoPair?.let {
                                                                parityVm.sendDuoWave(it, resolvedName.ifBlank { "Student" }, uid)
                                                            }
                                                        },
                                                        onCreateDuo = {
                                                            parityVm.createDuoStreak(resolvedName.ifBlank { "Student" }, photoUrl)
                                                        },
                                                        onJoinDuoCode = { code ->
                                                            parityVm.joinDuoStreak(code, resolvedName.ifBlank { "Student" }, photoUrl)
                                                        },
                                                        willpowerInsight = willpowerInsight,
                                                        willpowerNudgesEnabled = willpowerNudgesEnabled,
                                                        onStartZeroRiskStarter = {
                                                            mainVm.startZeroRiskStarter(WillpowerDipEngine.STARTER_MINUTES)
                                                            currentTab = CadenceTab.FOCUS
                                                        },
                                                        onOpenWillpowerSettings = { showProfileSettings = true },
                                                        blockingEvents = blockingEvents,
                                                        onOpenWeeklyRecap = { showWeeklyRecap = true },
                                                        ambientMix = ambientMix,
                                                        audioPlaying = audioPlaying,
                                                        onToggleSoundscapePlay = { parityVm.toggleAudioPlayback() },
                                                        onOpenSoundscapeMixer = {
                                                            openAudioMixerSignal += 1
                                                            currentTab = CadenceTab.FOCUS
                                                        },
                                                        unreadAlertCount = unreadAlertCount,
                                                        onOpenAlertCenter = { showAlertCenter = true }
                                                    )

                                                    CadenceTab.FOCUS -> FocusScreen(
                                                        timerState = timerState,
                                                        remainingMs = remainingMs,
                                                        sessions = sessions,
                                                        customActivities = customActivities,
                                                        blockedPackages = blockedPackages,
                                                        accessibilityEnabled = accessibilityEnabled,
                                                        timerStyle = timerStyle,
                                                        ambientScene = ambientScene,
                                                        pickerStyle = pickerStyle,
                                                        keepScreenOn = keepScreenOn,
                                                        stopwatchTenths = stopwatchTenths,
                                                        ambientPreset = ambientPreset,
                                                        ambientVolume = ambientVolume,
                                                        customAudioUri = customAudioUri,
                                                        audioPlaying = audioPlaying,
                                                        completionFeedback = completionFeedback,
                                                        stampStore = mainVm.stampStore,
                                                        currentUid = uid,
                                                        displayName = resolvedName.ifBlank { "Student" },
                                                        photoUrl = photoUrl,
                                                        publicRooms = publicRooms,
                                                        myRooms = myRooms,
                                                        selectedRoom = selectedRoom,
                                                        roomParticipants = roomParticipants,
                                                        weeklyLeaderboard = weeklyLeaderboard,
                                                        globalLeaderboard = globalLeaderboard,
                                                        onConfigureDraft = { plan, brk, phase, sId, sName, mode, tMode, longBrk, cycles ->
                                                            mainVm.configureTimerDraft(
                                                                plannedMinutes = plan,
                                                                breakMinutes = brk,
                                                                phase = phase,
                                                                subjectId = sId,
                                                                subjectName = sName,
                                                                taskId = timerState.taskId,
                                                                taskTitle = timerState.taskTitle,
                                                                disciplineMode = mode,
                                                                timerMode = tMode,
                                                                longBreakMinutes = longBrk,
                                                                totalCycles = cycles
                                                            )
                                                        },
                                                        onStart = { strict -> mainVm.startFocusTimer(strict) },
                                                        onPause = { mainVm.pauseFocusTimer() },
                                                        onRestart = { mainVm.restartFocusTimer() },
                                                        onStopCancel = { note -> mainVm.stopAndCancelFocusTimer(note) },
                                                        onCompleteNow = { note -> mainVm.completeCurrentSession(false, note) },
                                                        onRecordLap = { label -> mainVm.recordStopwatchLap(label) },
                                                        onUpdateLapLabel = { lapId, label -> mainVm.updateStopwatchLapLabel(lapId, label) },
                                                        onAddActivity = { mainVm.addCustomActivity(it) },
                                                        onSaveSessionStamp = {
                                                            parityVm.playRitualCue(RitualSoundCue.STAMP_SEAL)
                                                            mainVm.saveSessionStamp(it)
                                                        },
                                                        onDeleteStampPhoto = { mainVm.deleteStampPhoto(it) },
                                                        onDismissFeedback = { mainVm.dismissCompletionFeedback() },
                                                        onOpenShield = { currentTab = CadenceTab.SHIELD },
                                                        onSelectTimerStyle = { parityVm.selectTimerStyle(it) },
                                                        onSelectAmbientScene = { parityVm.selectAmbientScene(it) },
                                                        onSelectPickerStyle = { parityVm.selectPickerStyle(it) },
                                                        onSetKeepScreenOn = { parityVm.setKeepScreenOn(it) },
                                                        onSetStopwatchTenths = { parityVm.setStopwatchTenths(it) },
                                                        onSelectAmbientPreset = { preset -> parityVm.selectAmbientPreset(preset, playNow = timerState.running) },
                                                        onAmbientVolumeChange = { parityVm.setAmbientVolume(it) },
                                                        onToggleAudioPreview = { parityVm.toggleAudioPlayback() },
                                                        onPickCustomAudio = { parityVm.setCustomAudioUri(it) },
                                                        onMarkAccessibilityDisclosed = { mainVm.markAccessibilityDisclosed() },
                                                        onRefreshPermissions = { mainVm.refreshSystemPermissionsAndUsage() },
                                                        onOpenRoom = { parityVm.openRoom(it) },
                                                        onCloseRoom = { parityVm.closeRoom() },
                                                        onCreateRoom = { title, desc, vis, tag, tMin, gMin, max ->
                                                            parityVm.createRoom(resolvedName.ifBlank { "Student" }, photoUrl, title, desc, vis, tag, tMin, gMin, max)
                                                        },
                                                        onJoinRoom = { parityVm.joinRoom(it, resolvedName.ifBlank { "Student" }, photoUrl) },
                                                        onJoinByCode = { parityVm.joinByInviteCode(it, resolvedName.ifBlank { "Student" }, photoUrl) },
                                                        onLeaveRoom = { parityVm.leaveRoom(it) },
                                                        onStartRoomCountdown = { room, mins ->
                                                            parityVm.startRoomCountdown(room, mins, resolvedName.ifBlank { "Student" }, photoUrl)
                                                        },
                                                        onReportParticipant = { rId, repUid, reason ->
                                                            parityVm.reportParticipant(rId, repUid, reason)
                                                        },
                                                        onImmersiveChange = { isFocusImmersive = it },
                                                        openRoomsSignal = openRoomsSignal,
                                                        ambientMix = ambientMix,
                                                        onApplyAmbientRecipe = { recipe ->
                                                            parityVm.applyAmbientRecipe(recipe, playNow = true)
                                                        },
                                                        onToggleAmbientLayer = { preset ->
                                                            parityVm.toggleAmbientLayer(preset, autoPlayIfActive = true)
                                                        },
                                                        onAmbientLayerVolumeChange = { preset, vol ->
                                                            parityVm.setAmbientLayerVolume(preset, vol, autoPlayIfActive = false)
                                                        },
                                                        onClearAmbientMix = { parityVm.clearAmbientMix() },
                                                        completionChimeEnabled = completionChimeEnabled,
                                                        onToggleCompletionChime = { parityVm.setCompletionChimeEnabled(it) },
                                                        onPreviewCompletionChime = { parityVm.previewCompletionChime() },
                                                        openAudioMixerSignal = openAudioMixerSignal,
                                                        dailyGoalMinutes = profile.dailyGoalMinutes.toInt().coerceAtLeast(15),
                                                        onUpdateDailyGoal = { newGoal ->
                                                            mainVm.updatePreferences(
                                                                mapOf(
                                                                    "dailyGoalMinutes" to newGoal.toLong(),
                                                                    "weeklyGoalMinutes" to (newGoal * 5).toLong()
                                                                ),
                                                                "Daily study goal updated"
                                                            )
                                                        },
                                                        onOpenProgressHub = { showProgressHub = true },
                                                        duoPair = activeDuoPair,
                                                        roomWaves = roomWaves,
                                                        onCreateDuo = {
                                                            parityVm.createDuoStreak(resolvedName.ifBlank { "Student" }, photoUrl)
                                                        },
                                                        onJoinDuoCode = { code ->
                                                            parityVm.joinDuoStreak(code, resolvedName.ifBlank { "Student" }, photoUrl)
                                                        },
                                                        onWaveDuo = {
                                                            activeDuoPair?.let {
                                                                parityVm.sendDuoWave(it, resolvedName.ifBlank { "Student" }, uid)
                                                            }
                                                        },
                                                        onLeaveDuo = {
                                                            activeDuoPair?.let { parityVm.leaveDuoStreak(it) }
                                                        },
                                                        onWaveRoomParticipant = { rId, toUid, targetName ->
                                                            parityVm.sendRoomWave(rId, resolvedName.ifBlank { "Student" }, toUid, targetName)
                                                        },
                                                        urgesResistedToday = DisciplineRuleEngine.summarizeUrges(
                                                            events = blockingEvents,
                                                            todayKey = DateUtils.todayKey()
                                                        ).resistedToday,
                                                        onToggleZeroRisk = { mainVm.setZeroRiskMode(it) },
                                                        blockAppsDuringFocus = blockAppsDuringFocus,
                                                        guardedAppsCount = remember(blockedPackages, appBlocklists) {
                                                            DisciplineRuleEngine.resolveFocusBlockedPackages(blockedPackages, appBlocklists).size
                                                        }
                                                    )

                                                    CadenceTab.SHIELD -> ShieldScreen(
                                                        usageSnapshot = usageSnapshot,
                                                        accessibilityEnabled = accessibilityEnabled,
                                                        launchableApps = launchableApps,
                                                        blockedPackages = blockedPackages,
                                                        appBlocklists = appBlocklists,
                                                        blockingEvents = blockingEvents,
                                                        websiteBlocklists = websiteBlocklists,
                                                        youtubeAllowlist = youtubeAllowlist,
                                                        shortsGuardEnabled = shortsGuardEnabled,
                                                        enabledFeedGuards = enabledFeedGuards,
                                                        feedGuardDisclosureAccepted = feedGuardDisclosureAccepted,
                                                        strictBlockMultiWindow = strictBlockMultiWindow,
                                                        oemGuideCompleted = oemGuideCompleted,
                                                        onToggleBlockedApp = { mainVm.toggleBlockedApp(it) },
                                                        onAddAppBlocklist = { n, c, pkgs, lim, cd, st ->
                                                            parityVm.addAppBlocklist(n, c, pkgs, lim, cd, st)
                                                        },
                                                        onToggleAppBlocklist = { parityVm.toggleAppBlocklist(it) },
                                                        onUpdateAppBlocklist = { list, lim, pkgs ->
                                                            parityVm.updateAppBlocklistDetails(list, lim, pkgs)
                                                        },
                                                        onDeleteAppBlocklist = { parityVm.deleteAppBlocklist(it) },
                                                        onAddWebsiteList = { n, m, c, dom, kw ->
                                                            parityVm.addWebsiteList(n, m, c, dom, kw)
                                                        },
                                                        onToggleWebsiteList = { parityVm.toggleWebsiteList(it) },
                                                        onDeleteWebsiteList = { parityVm.deleteWebsiteList(it) },
                                                        onAddYouTubeEntry = { raw, title, ch, sub ->
                                                            parityVm.addYouTubeEntry(raw, title, ch, sub)
                                                        },
                                                        onToggleYouTubeEntry = { parityVm.toggleYouTubeEntry(it) },
                                                        onDeleteYouTubeEntry = { parityVm.deleteYouTubeEntry(it) },
                                                        onToggleShortsGuard = { parityVm.setShortsGuardEnabled(it) },
                                                        onToggleFeedGuardTarget = { target, on -> parityVm.setFeedGuardTarget(target, on) },
                                                        onAcceptFeedGuardDisclosure = { parityVm.acceptFeedGuardDisclosure() },
                                                        onSetStrictBlockMultiWindow = { parityVm.setStrictBlockMultiWindow(it) },
                                                        onMarkOemGuideCompleted = { parityVm.markOemGuideCompleted() },
                                                        onTryUrgePause = { showUrgePausePreview = true },
                                                        onLogBlockEvent = { list, target, type, ex ->
                                                            parityVm.logBlockingEvent(list, target, type, ex)
                                                        },
                                                        calendarSyncState = calendarSyncState,
                                                        onToggleCalendarAutoShield = { parityVm.setCalendarAutoShieldEnabled(it) },
                                                        onOpenPlannerForCalendar = { currentTab = CadenceTab.PLAN },
                                                        blockAppsDuringFocus = blockAppsDuringFocus,
                                                        focusSessionActive = timerState.running && !timerState.paused && timerState.phase == "FOCUS",
                                                        focusSessionPausedOrBreak = timerState.running && (timerState.paused || timerState.phase != "FOCUS"),
                                                        onToggleBlockAppsDuringFocus = { mainVm.setBlockAppsDuringFocus(it) }
                                                    )

                                                    CadenceTab.PLAN -> PlannerScreen(
                                                        selectedDate = selectedDate,
                                                        subjects = subjects,
                                                        tasks = tasks,
                                                        proposedSchedule = proposedSchedule,
                                                        customActivities = customActivities,
                                                        onSelectDate = { mainVm.selectPlannerDate(it) },
                                                        onAddTask = { title, notes, sub, type, prio, diff, est, due, sched, startMin, rec ->
                                                            mainVm.addTask(title, notes, sub, type, prio, diff, est, due, sched, startMin, rec)
                                                        },
                                                        onToggleTask = { task ->
                                                            if (TaskStatus.safeParse(task.status) != TaskStatus.COMPLETED) {
                                                                parityVm.playRitualCue(RitualSoundCue.TASK_COMPLETE)
                                                            }
                                                            mainVm.toggleTaskDone(task)
                                                        },
                                                        onDeleteTask = { mainVm.deleteTask(it) },
                                                        onStartFocus = { task ->
                                                            mainVm.configureTimerDraft(
                                                                plannedMinutes = task.estimatedMinutes.toInt().coerceIn(15, 90),
                                                                breakMinutes = 5,
                                                                phase = "FOCUS",
                                                                subjectId = task.subjectId,
                                                                subjectName = task.subjectName.ifBlank { "Study" },
                                                                taskId = task.id,
                                                                taskTitle = task.title,
                                                                disciplineMode = DisciplineMode.safeParse(profile.defaultDisciplineMode)
                                                            )
                                                            currentTab = CadenceTab.FOCUS
                                                        },
                                                        onAddSubject = { n, c, t, p, e -> mainVm.addSubject(n, c, t, p, e) },
                                                        onDeleteSubject = { mainVm.deleteSubject(it) },
                                                        onGenerateSmartPlan = { missed -> mainVm.generateSmartSchedulePreview(missed) },
                                                        onApplySchedule = { mainVm.applyScheduleProposals() },
                                                        onClearSchedulePreview = { mainVm.clearSchedulePreview() },
                                                        schedules = schedules,
                                                        onAddSchedule = { t, ty, s, d, sm, dm, m ->
                                                            parityVm.addSchedule(t, ty, s, d, sm, dm, m)
                                                        },
                                                        onToggleSchedule = { parityVm.toggleSchedule(it) },
                                                        onDeleteSchedule = { parityVm.deleteSchedule(it) },
                                                        onStartScheduledSession = { sched ->
                                                            mainVm.configureTimerDraft(
                                                                plannedMinutes = sched.durationMinutes.toInt().coerceIn(5, 180),
                                                                breakMinutes = 5,
                                                                phase = "FOCUS",
                                                                subjectId = "",
                                                                subjectName = sched.subjectName.ifBlank { "Study" },
                                                                taskId = "",
                                                                taskTitle = sched.title,
                                                                disciplineMode = DisciplineMode.safeParse(sched.disciplineMode),
                                                                timerMode = FocusTimerMode.COUNTDOWN
                                                            )
                                                            currentTab = CadenceTab.FOCUS
                                                            mainVm.startFocusTimer(strictCommitted = sched.disciplineMode == DisciplineMode.STRICT.name)
                                                        },
                                                        calendarSyncState = calendarSyncState,
                                                        onSetCalendarSyncEnabled = { parityVm.setCalendarSyncEnabled(it) },
                                                        onRefreshCalendarSync = { parityVm.refreshCalendarSync() },
                                                        onUpdateCalendarKeywords = { parityVm.setCalendarKeywords(it) },
                                                        onStartCalendarBlock = { block ->
                                                            val cleanTitle = CalendarFocusEngine.cleanBlockTitle(block.event.title)
                                                            mainVm.configureTimerDraft(
                                                                plannedMinutes = block.durationMinutes,
                                                                breakMinutes = 5,
                                                                phase = "FOCUS",
                                                                subjectName = cleanTitle,
                                                                taskTitle = cleanTitle,
                                                                disciplineMode = if (accessibilityEnabled) DisciplineMode.STRICT else DisciplineMode.MANUAL,
                                                                timerMode = FocusTimerMode.COUNTDOWN
                                                            )
                                                            currentTab = CadenceTab.FOCUS
                                                        }
                                                    )

                                                    CadenceTab.INSIGHTS -> InsightsScreen(
                                                        profile = profile,
                                                        sessions = sessions,
                                                        tasks = tasks,
                                                        achievements = achievements,
                                                        usageSnapshot = periodUsageSnapshot,
                                                        xpEarnedToday = mainVm.xpEarnedToday(),
                                                        distractionLimitMinutes = distractionLimit,
                                                        onRefreshUsage = { mainVm.refreshSystemPermissionsAndUsage() },
                                                        onOpenSettings = { showProfileSettings = true },
                                                        screenTimeGoalMinutes = screenTimeGoalMinutes,
                                                        onUpdateScreenTimeGoal = { parityVm.setScreenTimeGoal(it) },
                                                        onUpdateFocusGoals = { daily, weekly ->
                                                            mainVm.updatePreferences(
                                                                mapOf(
                                                                    "dailyGoalMinutes" to daily.toLong(),
                                                                    "weeklyGoalMinutes" to weekly.toLong()
                                                                ),
                                                                "Focus goals updated"
                                                            )
                                                        },
                                                        selectedPeriod = usagePeriod,
                                                        onSelectPeriod = { mainVm.selectUsagePeriod(it) },
                                                        distractionEventsCount = blockingEvents.size
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showWeeklyRecap) {
                            val todayKey = remember { DateUtils.todayKey() }
                            val recapArchive = remember(sessions, blockingEvents, todayKey, profile.currentStreak) {
                                WeeklyRecapEngine.buildArchive(
                                    sessions = sessions,
                                    blockingEvents = blockingEvents,
                                    todayKey = todayKey,
                                    currentStreakDays = profile.currentStreak.toInt()
                                )
                            }
                            WeeklyRecapOverlay(
                                archive = recapArchive,
                                stampStore = mainVm.stampStore,
                                onDismiss = { showWeeklyRecap = false }
                            )
                        }

                        val activeMilestone = pendingMilestone
                        if (activeMilestone != null && completionFeedback == null && !showWeeklyRecap) {
                            QuietMilestoneSheet(
                                milestone = activeMilestone,
                                stampStore = mainVm.stampStore,
                                onDismiss = { mainVm.dismissPendingMilestone() },
                                onStatusMessage = { msg -> mainVm.emitMessage(msg) }
                            )
                        }

                        if (showDonationCenter) {
                            DonationCenterSheet(
                                onDismiss = { showDonationCenter = false },
                                onNotify = { msg -> mainVm.emitMessage(msg) }
                            )
                        }

                        if (showAlertCenter) {
                            AlertCenterSheet(
                                alerts = alertHistory,
                                onDismiss = { showAlertCenter = false },
                                onActionClick = { alert -> mainVm.performAlertAction(alert) },
                                onMarkRead = { id -> mainVm.markAlertRead(id) },
                                onMarkAllRead = { mainVm.markAllAlertsRead() },
                                onClearAll = { mainVm.clearAlertHistory() },
                                onOpenSettings = {
                                    showAlertCenter = false
                                    showNotificationSettings = true
                                }
                            )
                        }

                        val availableRelease = pendingUpdateRelease
                        if (availableRelease != null &&
                            activeMilestone == null &&
                            completionFeedback == null &&
                            !showWeeklyRecap &&
                            !showDonationCenter &&
                            !showAlertCenter
                        ) {
                            UpdateAvailableSheet(
                                release = availableRelease,
                                onDismissLater = { mainVm.dismissPendingUpdateLater() },
                                onNotify = { msg -> mainVm.emitMessage(msg) }
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun CadenceBottomBar(
    currentTab: CadenceTab,
    onSelect: (CadenceTab) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = com.example.ui.theme.LocalReducedMotion.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CadenceTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val interaction = remember { MutableInteractionSource() }
                val tint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = if (reducedMotion) tween(0) else tween(190),
                    label = "nav_tint"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (selected && !reducedMotion) 1.07f else 1f,
                    animationSpec = if (reducedMotion) tween(0) else spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "nav_scale"
                )
                val indicatorAlpha by animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = if (reducedMotion) tween(0) else tween(190),
                    label = "nav_indicator_alpha"
                )
                val indicatorScaleX by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.4f,
                    animationSpec = if (reducedMotion) tween(0) else spring(
                        dampingRatio = 0.85f,
                        stiffness = 380f
                    ),
                    label = "nav_indicator_scale"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(),
                            onClick = {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelect(tab)
                            }
                        )
                        .testTag("nav_${tab.route}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp)
                            .width(22.dp)
                            .height(2.5.dp)
                            .graphicsLayer {
                                alpha = indicatorAlpha
                                scaleX = indicatorScaleX
                            }
                            .background(
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(999.dp)
                            )
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontFamily = MaterialTheme.typography.labelMedium.fontFamily,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                letterSpacing = 0.1.sp
                            ),
                            color = tint
                        )
                    }
                }
            }
        }
    }
}
