package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateUtils
import com.example.data.AcademicLevel
import com.example.data.Achievement
import com.example.data.CadenceParityRepository
import com.example.data.CadenceRepository
import com.example.data.DifficultyLevel
import com.example.data.DisciplineMode
import com.example.data.FocusSession
import com.example.data.FocusTimerMode
import com.example.data.LocalFocusTimerState
import com.example.data.LocalPreferences
import com.example.data.PriorityLevel
import com.example.data.RecurrenceType
import com.example.data.ScreenTimeDaily
import com.example.data.SessionStatus
import com.example.data.StudyArtifact
import com.example.data.StudyTask
import com.example.data.StudyWindow
import com.example.data.Subject
import com.example.data.SubjectColorKey
import com.example.data.TaskStatus
import com.example.data.TaskType
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.XpEvent
import com.example.data.friendlyFirestoreMessage
import com.example.BuildConfig
import com.example.domain.AlertActionType
import com.example.domain.AlertRecord
import com.example.domain.AppReleaseInfo
import com.example.domain.AppUpdateEngine
import com.example.domain.BotanicalStage
import com.example.domain.DisciplineRuleEngine
import com.example.domain.GamificationEngine
import com.example.domain.MilestoneMetrics
import com.example.domain.NotificationCategory
import com.example.domain.NotificationPolicyEngine
import com.example.domain.NotificationPreferences
import com.example.domain.ProposedSlot
import com.example.domain.QuietMilestone
import com.example.domain.QuietMilestoneEngine
import com.example.domain.SmartSchedulerEngine
import com.example.domain.UpdateCheckState
import com.example.system.CadenceFocusWidgetProvider
import com.example.system.CadenceNotificationCenter
import com.example.system.FocusTimerService
import com.example.system.LaunchableAppEntry
import com.example.system.StrictLockBridge
import com.example.system.UsageSnapshot
import com.example.system.UsageStatsHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.data.FocusLap
import com.example.data.SessionStampRecord
import com.example.data.SessionStampStore
import com.example.data.UsagePeriod
import com.example.domain.WillpowerDipEngine
import com.example.system.CadenceBudgetWidgetProvider
import com.example.system.WillpowerNudgeScheduler
import java.util.UUID

data class CompletionFeedback(
    val minutesFocused: Int,
    val xpEarned: Int,
    val subjectName: String,
    val description: String = "",
    val disciplineMode: DisciplineMode,
    val stampCode: String = "",
    val completedAtEpochMs: Long = System.currentTimeMillis(),
    val streakBefore: Int = 0,
    val streakAfter: Int = 0,
    val xpTotalBefore: Long = 0L,
    val xpTotalAfter: Long = 0L,
    val levelBefore: Long = 1L,
    val levelAfter: Long = 1L,
    val todayMinutesBefore: Int = 0,
    val todayMinutesAfter: Int = 0,
    val dailyGoalMinutes: Int = 120,
    val stageBefore: BotanicalStage = BotanicalStage.SEED,
    val stageAfter: BotanicalStage = BotanicalStage.SEED,
    val isFirstSessionOfDay: Boolean = false,
    val dailyGoalJustMet: Boolean = false,
    val stageEvolved: Boolean = false,
    val leveledUp: Boolean = false
)

class CadenceViewModel(
    private val appContext: Context,
    private val repository: CadenceRepository,
    val localPrefs: LocalPreferences,
    private val parityRepo: CadenceParityRepository? = null
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreErr == null && error is CancellationException) throw error
                val root = firestoreErr ?: error
                emit(UiState.Error(friendlyFirestoreMessage(root, fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeProfile().toUiState("Unable to load profile.")

    val subjectsState: StateFlow<UiState<List<Subject>>> =
        repository.observeSubjects().toUiState("Unable to load subjects.")

    val tasksState: StateFlow<UiState<List<StudyTask>>> =
        repository.observeTasks().toUiState("Unable to load tasks.")

    val sessionsState: StateFlow<UiState<List<FocusSession>>> =
        repository.observeFocusSessions().toUiState("Unable to load focus history.")

    val screenTimeHistoryState: StateFlow<UiState<List<ScreenTimeDaily>>> =
        repository.observeScreenTimeDaily().toUiState("Unable to load screen-time history.")

    val xpEventsState: StateFlow<UiState<List<XpEvent>>> =
        repository.observeXpEvents().toUiState("Unable to load XP ledger.")

    val achievementsState: StateFlow<UiState<List<Achievement>>> =
        repository.observeAchievements().toUiState("Unable to load achievements.")

    val artifactsState: StateFlow<UiState<List<StudyArtifact>>> =
        repository.observeStudyArtifacts().toUiState("Unable to load saved study kits.")

    val stampStore = SessionStampStore(appContext)
    val stamps: StateFlow<List<SessionStampRecord>> = stampStore.stamps

    val darkTheme: StateFlow<Boolean> = localPrefs.darkThemeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val customActivities: StateFlow<List<String>> = localPrefs.customActivitiesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedPackages: StateFlow<Set<String>> = localPrefs.blockedPackagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val blockAppsDuringFocus: StateFlow<Boolean> = localPrefs.blockAppsDuringFocusFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    private var activeRulePackages: Set<String> = emptySet()

    val distractionLimitMinutes: StateFlow<Int> = localPrefs.distractionLimitMinutesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 60)

    val accessibilityDisclosed: StateFlow<Boolean> = localPrefs.accessibilityDisclosedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val usageDisclosed: StateFlow<Boolean> = localPrefs.usageDisclosedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val notificationPrefs: StateFlow<NotificationPreferences> = localPrefs.notificationPrefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), NotificationPreferences())

    val alertHistory: StateFlow<List<AlertRecord>> = localPrefs.alertHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _pendingNotifRoute = MutableStateFlow<String?>(null)
    val pendingNotifRoute: StateFlow<String?> = _pendingNotifRoute.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _timerState = MutableStateFlow(LocalFocusTimerState())
    val timerState: StateFlow<LocalFocusTimerState> = _timerState.asStateFlow()

    private val _remainingMs = MutableStateFlow(25 * 60_000L)
    val remainingMs: StateFlow<Long> = _remainingMs.asStateFlow()

    private val _completionFeedback = MutableStateFlow<CompletionFeedback?>(null)
    val completionFeedback: StateFlow<CompletionFeedback?> = _completionFeedback.asStateFlow()

    private val _pendingMilestone = MutableStateFlow<QuietMilestone?>(null)
    val pendingMilestone: StateFlow<QuietMilestone?> = _pendingMilestone.asStateFlow()

    private val _updateCheckState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateCheckState: StateFlow<UpdateCheckState> = _updateCheckState.asStateFlow()

    private val _pendingUpdateRelease = MutableStateFlow<AppReleaseInfo?>(null)
    val pendingUpdateRelease: StateFlow<AppReleaseInfo?> = _pendingUpdateRelease.asStateFlow()

    private var autoUpdateCheckStarted = false

    private val _proposedSchedule = MutableStateFlow<List<ProposedSlot>>(emptyList())
    val proposedSchedule: StateFlow<List<ProposedSlot>> = _proposedSchedule.asStateFlow()

    private val _usageSnapshot = MutableStateFlow(
        UsageSnapshot(false, 0, 0, 0, "", emptyList())
    )
    val usageSnapshot: StateFlow<UsageSnapshot> = _usageSnapshot.asStateFlow()

    private val _launchableApps = MutableStateFlow<List<LaunchableAppEntry>>(emptyList())
    val launchableApps: StateFlow<List<LaunchableAppEntry>> = _launchableApps.asStateFlow()

    private val _accessibilityEnabled = MutableStateFlow(false)
    val accessibilityEnabled: StateFlow<Boolean> = _accessibilityEnabled.asStateFlow()

    private val _exportJsonState = MutableStateFlow<UiState<String>?>(null)
    val exportJsonState: StateFlow<UiState<String>?> = _exportJsonState.asStateFlow()

    private val _selectedPlannerDate = MutableStateFlow(DateUtils.todayKey())
    val selectedPlannerDate: StateFlow<String> = _selectedPlannerDate.asStateFlow()

    private val _usagePeriod = MutableStateFlow(UsagePeriod.TODAY)
    val usagePeriod: StateFlow<UsagePeriod> = _usagePeriod.asStateFlow()

    private val _periodUsageSnapshot = MutableStateFlow(
        UsageSnapshot(false, 0, 0, 0, "", emptyList(), UsagePeriod.TODAY)
    )
    val periodUsageSnapshot: StateFlow<UsageSnapshot> = _periodUsageSnapshot.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = localPrefs.timerStateFlow.first()
            _timerState.value = saved
            if (saved.running && !saved.paused) {
                if (saved.timerMode == FocusTimerMode.STOPWATCH.name) {
                    _remainingMs.value = (System.currentTimeMillis() - saved.startedEpochMs).coerceAtLeast(0L)
                    syncStrictLock(saved, true)
                    startTickerLoop()
                } else {
                    val rem = (saved.endEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    _remainingMs.value = rem
                    if (rem > 0L) {
                        syncStrictLock(saved, true)
                        startTickerLoop()
                    } else {
                        completeCurrentSession(autoCompleted = true, note = "")
                    }
                }
            } else if (saved.running && saved.paused) {
                _remainingMs.value = if (saved.timerMode == FocusTimerMode.STOPWATCH.name) {
                    saved.elapsedMsWhenPaused.coerceAtLeast(0L)
                } else {
                    saved.remainingMsWhenPaused.coerceAtLeast(0L)
                }
            } else {
                _remainingMs.value = if (saved.timerMode == FocusTimerMode.STOPWATCH.name) 0L else saved.plannedMinutes * 60_000L
            }
        }
        viewModelScope.launch { stampStore.load() }
        refreshSystemPermissionsAndUsage()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun emitMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun dismissCompletionFeedback() {
        _completionFeedback.value = null
    }

    fun dismissPendingMilestone() {
        _pendingMilestone.value = null
    }

    fun checkForUpdatesIfDue() {
        if (autoUpdateCheckStarted) return
        autoUpdateCheckStarted = true
        if (!AppUpdateEngine.isConfiguredRepo(AppUpdateEngine.DEFAULT_GITHUB_REPO)) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val lastCheck = localPrefs.lastUpdateCheckEpochFlow.first()
            if (!AppUpdateEngine.shouldAutoCheck(lastCheck, now)) return@launch
            val result = AppUpdateEngine.fetchLatestRelease(currentVersion = BuildConfig.VERSION_NAME)
            _updateCheckState.value = result
            if (result is UpdateCheckState.UpToDate || result is UpdateCheckState.UpdateAvailable) {
                localPrefs.setLastUpdateCheckEpoch(now)
            }
            if (result is UpdateCheckState.UpdateAvailable) {
                val dismissed = localPrefs.dismissedUpdateVersionFlow.first()
                if (AppUpdateEngine.shouldPromptUser(result.release, dismissed)) {
                    _pendingUpdateRelease.value = result.release
                }
            }
        }
    }

    fun checkForUpdatesManual() {
        val current = _updateCheckState.value
        if (current is UpdateCheckState.UpdateAvailable) {
            _pendingUpdateRelease.value = current.release
            return
        }
        if (current is UpdateCheckState.Checking) return
        viewModelScope.launch {
            _updateCheckState.value = UpdateCheckState.Checking
            val result = AppUpdateEngine.fetchLatestRelease(currentVersion = BuildConfig.VERSION_NAME)
            _updateCheckState.value = result
            when (result) {
                is UpdateCheckState.UpdateAvailable -> {
                    localPrefs.setLastUpdateCheckEpoch(System.currentTimeMillis())
                    _pendingUpdateRelease.value = result.release
                }
                is UpdateCheckState.UpToDate -> {
                    localPrefs.setLastUpdateCheckEpoch(System.currentTimeMillis())
                    _snackbarMessage.value = "You're on the latest version (v${result.currentVersion})."
                }
                is UpdateCheckState.NotConfigured -> {
                    _snackbarMessage.value = "Add your GitHub repo link in AppUpdateEngine to enable live checks."
                }
                is UpdateCheckState.Error -> {
                    _snackbarMessage.value = result.message
                }
                else -> Unit
            }
        }
    }

    fun dismissPendingUpdateLater() {
        val release = _pendingUpdateRelease.value ?: return
        _pendingUpdateRelease.value = null
        viewModelScope.launch {
            localPrefs.setDismissedUpdateVersion(release.tagName)
        }
    }

    fun seedHistoricalMilestonesIfNeeded(sessions: List<FocusSession>, streakDays: Int) {
        viewModelScope.launch {
            val alreadySeeded = localPrefs.milestonesSeededFlow.first()
            if (alreadySeeded) return@launch
            val completed = sessions.filter {
                it.status == SessionStatus.COMPLETED.name &&
                    GamificationEngine.qualifiesForRewards(it.actualMinutes.toInt())
            }
            val seedIds = QuietMilestoneEngine.seedIdsForExistingHistory(
                MilestoneMetrics(
                    completedSessions = completed.size,
                    streakDays = streakDays,
                    totalFocusedMinutes = completed.sumOf { it.actualMinutes.toInt() }
                )
            )
            localPrefs.markMilestonesSeen(ids = seedIds, markSeeded = true)
        }
    }

    fun selectPlannerDate(dateKey: String) {
        _selectedPlannerDate.value = dateKey
    }

    fun xpEarnedToday(): Int {
        val today = DateUtils.todayKey()
        val list = (xpEventsState.value as? UiState.Success)?.data.orEmpty()
        return list.filter { it.dateKey == today }.sumOf { it.amount.toInt() }
    }

    private fun currentProfile(): UserProfile? = (profileState.value as? UiState.Success)?.data

    // --- Onboarding & Profile ---

    fun completeOnboarding(
        displayName: String,
        level: AcademicLevel,
        dailyGoalMinutes: Int,
        weeklyGoalMinutes: Int = dailyGoalMinutes * 5,
        dailyScreenTimeGoalMinutes: Int = 180,
        schoolStartHour: Int,
        schoolEndHour: Int,
        wakeUpMinutes: Int = 450,
        focusDaysOfWeek: List<Long> = listOf(1L, 2L, 3L, 4L, 5L),
        window: StudyWindow,
        disciplineMode: DisciplineMode,
        subjects: List<String>,
        onboardingGoals: List<String> = emptyList(),
        tutorialCompleted: Boolean = true
    ) {
        viewModelScope.launch {
            localPrefs.setScreenTimeGoalMinutes(dailyScreenTimeGoalMinutes)
            localPrefs.setTutorialComplete(tutorialCompleted)
            val res = repository.createOrCompleteOnboarding(
                displayName = displayName,
                academicLevel = level,
                dailyGoalMinutes = dailyGoalMinutes,
                weeklyGoalMinutes = weeklyGoalMinutes,
                dailyScreenTimeGoalMinutes = dailyScreenTimeGoalMinutes,
                schoolStartHour = schoolStartHour,
                schoolEndHour = schoolEndHour,
                wakeUpMinutes = wakeUpMinutes,
                focusDaysOfWeek = focusDaysOfWeek,
                preferredWindow = window,
                defaultDisciplineMode = disciplineMode,
                initialSubjects = subjects,
                onboardingGoals = onboardingGoals,
                tutorialCompleted = tutorialCompleted
            )
            res.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not save onboarding.")
            }
        }
    }

    fun addCustomActivity(name: String) {
        val clean = name.trim().take(24)
        if (clean.isEmpty()) return
        if (com.example.data.DefaultActivityCategories.BASE.any { it.equals(clean, true) }) return
        viewModelScope.launch {
            val current = localPrefs.customActivitiesFlow.first().toMutableList()
            if (current.none { it.equals(clean, true) }) {
                current.add(clean)
                localPrefs.setCustomActivities(current)
                repository.updateProfilePreferences(mapOf("customActivities" to current.take(12)))
                _snackbarMessage.value = "Activity \"$clean\" added"
            }
        }
    }

    fun removeCustomActivity(name: String) {
        viewModelScope.launch {
            val updated = localPrefs.customActivitiesFlow.first().filterNot { it.equals(name, true) }
            localPrefs.setCustomActivities(updated)
            repository.updateProfilePreferences(mapOf("customActivities" to updated))
        }
    }

    fun saveSessionStamp(record: SessionStampRecord) {
        viewModelScope.launch {
            stampStore.saveStamp(record)
            _snackbarMessage.value = "Session stamp saved"
        }
    }

    fun deleteStampPhoto(stampCode: String) {
        viewModelScope.launch {
            stampStore.deleteStampPhoto(stampCode)
            _snackbarMessage.value = "Photo removed from device"
        }
    }

    fun deleteStamp(stampCode: String) {
        viewModelScope.launch {
            stampStore.deleteStamp(stampCode)
            _snackbarMessage.value = "Session stamp deleted"
        }
    }

    fun deleteAllStampPhotos() {
        viewModelScope.launch {
            stampStore.deleteAllPhotos()
            _snackbarMessage.value = "All local stamp photos removed"
        }
    }

    fun handleNotificationAction(action: String) {
        when (action) {
            FocusTimerService.ACTION_NOTIF_PAUSE -> pauseFocusTimer()
            FocusTimerService.ACTION_NOTIF_RESUME -> startFocusTimer(_timerState.value.strictCommitted)
            FocusTimerService.ACTION_NOTIF_FINISH -> {
                if (_timerState.value.running) completeCurrentSession(autoCompleted = false, note = "")
            }
            WillpowerNudgeScheduler.ACTION_START_ZERO_RISK_STARTER -> {
                if (!_timerState.value.running) {
                    startZeroRiskStarter(WillpowerDipEngine.STARTER_MINUTES)
                }
            }
            com.example.domain.QuickEntryAction.QUICK_STARTER_5.notifActionKey -> {
                if (!_timerState.value.running) {
                    startZeroRiskStarter(com.example.domain.QuickEntryAction.DEFAULT_STARTER_MINUTES)
                }
            }
            com.example.domain.QuickEntryAction.QUICK_FOCUS_25.notifActionKey -> {
                if (!_timerState.value.running) {
                    configureTimerDraft(
                        plannedMinutes = com.example.domain.QuickEntryAction.DEFAULT_FOCUS_MINUTES,
                        breakMinutes = _timerState.value.breakMinutes,
                        phase = "FOCUS",
                        timerMode = FocusTimerMode.COUNTDOWN
                    )
                    startFocusTimer(strictCommitted = false)
                    _snackbarMessage.value = "Started 25m Focus session"
                }
            }
            CadenceNotificationCenter.ACTION_NOTIF_START_BREAK -> {
                if (!_timerState.value.running) {
                    configureTimerDraft(
                        plannedMinutes = _timerState.value.breakMinutes.coerceIn(3, 30),
                        breakMinutes = _timerState.value.breakMinutes,
                        phase = "SHORT_BREAK",
                        timerMode = FocusTimerMode.COUNTDOWN
                    )
                    startFocusTimer(strictCommitted = false)
                    _snackbarMessage.value = "Started quiet break"
                }
                _pendingNotifRoute.value = "FOCUS"
            }
            CadenceNotificationCenter.ACTION_NOTIF_SAVE_STAMP -> {
                _pendingNotifRoute.value = "FOCUS"
            }
            CadenceNotificationCenter.ACTION_NOTIF_OPEN_SHIELD -> {
                _pendingNotifRoute.value = "SHIELD"
            }
            CadenceNotificationCenter.ACTION_NOTIF_OPEN_PLANNER -> {
                _pendingNotifRoute.value = "PLAN"
            }
            CadenceNotificationCenter.ACTION_NOTIF_START_TASK_FOCUS -> {
                if (!_timerState.value.running) {
                    configureTimerDraft(
                        plannedMinutes = _timerState.value.plannedMinutes.coerceIn(5, 180),
                        breakMinutes = _timerState.value.breakMinutes,
                        phase = "FOCUS",
                        timerMode = FocusTimerMode.COUNTDOWN
                    )
                    startFocusTimer(strictCommitted = false)
                }
                _pendingNotifRoute.value = "FOCUS"
            }
            FocusTimerService.ACTION_OPEN_FOCUS -> {
                _pendingNotifRoute.value = "FOCUS"
            }
        }
    }

    fun handleNotificationIntentPayload(
        action: String,
        alertId: String = "",
        taskId: String = "",
        title: String = "",
        durationMinutes: Int = 0
    ) {
        if (alertId.isNotBlank()) {
            viewModelScope.launch { localPrefs.markAlertRead(alertId) }
        }
        if (action == CadenceNotificationCenter.ACTION_NOTIF_START_TASK_FOCUS) {
            if (!_timerState.value.running) {
                val safeMinutes = if (durationMinutes > 0) durationMinutes.coerceIn(5, 180)
                else _timerState.value.plannedMinutes.coerceIn(5, 180)
                configureTimerDraft(
                    plannedMinutes = safeMinutes,
                    breakMinutes = _timerState.value.breakMinutes,
                    phase = "FOCUS",
                    taskId = taskId,
                    taskTitle = title,
                    timerMode = FocusTimerMode.COUNTDOWN
                )
                startFocusTimer(strictCommitted = false)
                val label = title.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                _snackbarMessage.value = "Started ${safeMinutes}m Focus$label"
            }
            _pendingNotifRoute.value = "FOCUS"
            return
        }
        handleNotificationAction(action)
    }

    fun consumeNotifRoute() {
        _pendingNotifRoute.value = null
    }

    fun setZeroRiskMode(enabled: Boolean) {
        val current = _timerState.value
        val updated = current.copy(zeroRiskMode = enabled)
        _timerState.value = updated
        viewModelScope.launch { localPrefs.saveTimerState(updated) }
    }

    fun startZeroRiskStarter(minutes: Int = WillpowerDipEngine.STARTER_MINUTES) {
        if (_timerState.value.running) return
        val safeMinutes = minutes.coerceIn(1, 30)
        val current = _timerState.value
        val starter = current.copy(
            phase = "FOCUS",
            timerMode = FocusTimerMode.COUNTDOWN.name,
            plannedMinutes = safeMinutes,
            disciplineMode = DisciplineMode.MANUAL.name,
            strictCommitted = false,
            zeroRiskMode = true,
            taskTitle = current.taskTitle.ifBlank { "Zero-Risk starter" }
        )
        _timerState.value = starter
        _remainingMs.value = safeMinutes * 60_000L
        startFocusTimer(strictCommitted = false)
        _snackbarMessage.value = "Started ${safeMinutes}m Zero-Risk session · Stop anytime and keep your streak"
    }

    fun setWillpowerNudgeEnabled(enabled: Boolean, targetHour: Int) {
        viewModelScope.launch {
            localPrefs.setWillpowerNudgeEnabled(enabled)
            if (enabled) {
                WillpowerNudgeScheduler.scheduleDailyNudge(appContext, targetHour)
                _snackbarMessage.value = "Quiet willpower-dip nudges enabled"
            } else {
                WillpowerNudgeScheduler.cancelDailyNudge(appContext)
                _snackbarMessage.value = "Willpower-dip nudges paused"
            }
        }
    }

    fun setWillpowerUseAutoWindow(auto: Boolean, resolvedHour: Int) {
        viewModelScope.launch {
            localPrefs.setWillpowerUseAutoWindow(auto)
            if (localPrefs.willpowerNudgeEnabledFlow.first()) {
                WillpowerNudgeScheduler.scheduleDailyNudge(appContext, resolvedHour)
            }
        }
    }

    fun setWillpowerCustomHour(hour: Int) {
        viewModelScope.launch {
            val safe = hour.coerceIn(0, 23)
            localPrefs.setWillpowerCustomHour(safe)
            localPrefs.setWillpowerUseAutoWindow(false)
            if (localPrefs.willpowerNudgeEnabledFlow.first()) {
                WillpowerNudgeScheduler.scheduleDailyNudge(appContext, safe)
            }
        }
    }

    fun setZeroRiskDefaultEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setZeroRiskDefaultEnabled(enabled)
            if (!_timerState.value.running) {
                val updated = _timerState.value.copy(zeroRiskMode = enabled)
                _timerState.value = updated
                localPrefs.saveTimerState(updated)
            }
        }
    }

    fun syncWillpowerNudgeSchedule(detectedHour: Int) {
        viewModelScope.launch {
            val safeHour = detectedHour.coerceIn(0, 23)
            localPrefs.setDetectedDipHour(safeHour)
            if (localPrefs.willpowerNudgeEnabledFlow.first()) {
                val useAuto = localPrefs.willpowerUseAutoWindowFlow.first()
                val targetHour = if (useAuto) safeHour else localPrefs.willpowerCustomHourFlow.first()
                WillpowerNudgeScheduler.scheduleDailyNudge(appContext, targetHour)
            }
        }
    }

    fun previewWillpowerNudge(windowLabel: String) {
        viewModelScope.launch {
            val posted = CadenceNotificationCenter.postAlert(
                context = appContext,
                category = NotificationCategory.STREAK_WILLPOWER,
                title = "Energy dipping? Preview nudge",
                body = if (windowLabel.isNotBlank()) {
                    "Around $windowLabel, momentum gets harder. Tap to start a 5-min Zero-Risk block — exit anytime."
                } else {
                    "Tap to start a 5-min Zero-Risk block. Stop anytime and keep your streak safe."
                },
                notificationId = 4201,
                primaryAction = AlertActionType.START_ZERO_RISK_5,
                secondaryAction = AlertActionType.SNOOZE_15,
                targetTitle = "5-min starter",
                durationMinutes = 5,
                bypassQuietAndCap = true,
                countsTowardCap = false,
                silent = false,
                isTestPreview = true
            )
            _snackbarMessage.value = if (posted == com.example.domain.DeliveryDecision.ALLOW &&
                CadenceNotificationCenter.hasNotificationPermission(appContext)
            ) {
                "Preview nudge sent — tap it to launch a 5m Zero-Risk start"
            } else {
                "Saved to Alert Center · enable notifications to see banners"
            }
        }
    }

    fun setNotificationMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setNotificationMasterEnabled(enabled)
            if (!enabled) {
                CadenceNotificationCenter.cancelTaskOrScheduleReminder(appContext)
                CadenceNotificationCenter.cancelDailyStreakCheck(appContext)
            } else {
                val p = localPrefs.notificationPrefsFlow.first()
                if (p.streakWillpowerEnabled) {
                    CadenceNotificationCenter.scheduleDailyStreakCheck(appContext)
                }
                if (p.tasksSchedulesEnabled) {
                    localPrefs.cachedNextReminderFlow.first()?.let {
                        if (it.triggerEpochMs > System.currentTimeMillis() + 30_000L) {
                            CadenceNotificationCenter.scheduleNextTaskOrScheduleReminder(appContext, it)
                        }
                    }
                }
            }
        }
    }

    fun setNotificationCategoryEnabled(category: NotificationCategory, enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setNotificationCategoryEnabled(category, enabled)
            when (category) {
                NotificationCategory.TASKS_SCHEDULES -> {
                    if (enabled) {
                        localPrefs.cachedNextReminderFlow.first()?.let {
                            if (it.triggerEpochMs > System.currentTimeMillis() + 30_000L) {
                                CadenceNotificationCenter.scheduleNextTaskOrScheduleReminder(appContext, it)
                            }
                        }
                    } else {
                        CadenceNotificationCenter.cancelTaskOrScheduleReminder(appContext)
                    }
                }
                NotificationCategory.STREAK_WILLPOWER -> {
                    if (enabled) CadenceNotificationCenter.scheduleDailyStreakCheck(appContext)
                    else CadenceNotificationCenter.cancelDailyStreakCheck(appContext)
                }
                else -> Unit
            }
        }
    }

    fun setQuietHours(enabled: Boolean, startMinutes: Int, endMinutes: Int) {
        viewModelScope.launch {
            localPrefs.setQuietHours(enabled, startMinutes, endMinutes)
        }
    }

    fun setNotificationDailyCap(cap: Int) {
        viewModelScope.launch {
            localPrefs.setNotificationDailyCap(cap)
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val hasPerm = CadenceNotificationCenter.postTestPreview(appContext)
            _snackbarMessage.value = if (hasPerm) {
                "Test alert sent — check your shade or Alert Center"
            } else {
                "Saved to Alert Center · grant notification permission for OS banners"
            }
        }
    }

    fun markAlertRead(id: String) {
        viewModelScope.launch { localPrefs.markAlertRead(id) }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch { localPrefs.markAllAlertsRead() }
    }

    fun clearAlertHistory() {
        viewModelScope.launch {
            localPrefs.clearAlertHistory()
            _snackbarMessage.value = "Alert history cleared"
        }
    }

    fun performAlertAction(alert: AlertRecord) {
        viewModelScope.launch {
            localPrefs.markAlertRead(alert.id)
            when (alert.primaryAction) {
                AlertActionType.START_ZERO_RISK_5 -> {
                    if (!_timerState.value.running) {
                        startZeroRiskStarter(WillpowerDipEngine.STARTER_MINUTES)
                    }
                    _pendingNotifRoute.value = "FOCUS"
                }
                AlertActionType.START_FOCUS_25 -> {
                    if (!_timerState.value.running) {
                        configureTimerDraft(
                            plannedMinutes = alert.durationMinutes.coerceIn(5, 180),
                            breakMinutes = _timerState.value.breakMinutes,
                            phase = "FOCUS",
                            taskId = alert.targetId,
                            taskTitle = alert.targetTitle,
                            timerMode = FocusTimerMode.COUNTDOWN
                        )
                        startFocusTimer(strictCommitted = false)
                    }
                    _pendingNotifRoute.value = "FOCUS"
                }
                AlertActionType.START_BREAK -> handleNotificationAction(CadenceNotificationCenter.ACTION_NOTIF_START_BREAK)
                AlertActionType.SAVE_STAMP, AlertActionType.OPEN_FOCUS -> _pendingNotifRoute.value = "FOCUS"
                AlertActionType.OPEN_SHIELD -> _pendingNotifRoute.value = "SHIELD"
                AlertActionType.OPEN_PLANNER, AlertActionType.MARK_TASK_DONE -> _pendingNotifRoute.value = "PLAN"
                AlertActionType.SNOOZE_15 -> {
                    CadenceNotificationCenter.scheduleSnoozeReminder(
                        context = appContext,
                        title = alert.targetTitle.ifBlank { alert.title },
                        durationMinutes = alert.durationMinutes,
                        taskId = alert.targetId
                    )
                    _snackbarMessage.value = "Snoozed for 15 minutes"
                }
                AlertActionType.NONE -> Unit
            }
        }
    }

    fun syncNotificationTriggers(
        tasks: List<StudyTask>,
        schedules: List<com.example.data.StudySchedule>,
        blocklists: List<com.example.data.AppBlocklist>,
        usageSnapshot: UsageSnapshot,
        currentStreakDays: Int,
        todayFocusedMinutes: Int
    ) {
        viewModelScope.launch {
            val todayKey = DateUtils.todayKey()
            val isoDay = DateUtils.todayIsoDayOfWeek().toInt()
            val nowMs = System.currentTimeMillis()
            val prefs = localPrefs.notificationPrefsFlow.first()

            localPrefs.saveCachedStreakSnapshot(currentStreakDays, todayFocusedMinutes, todayKey)

            val nextTarget = NotificationPolicyEngine.nextTaskOrScheduleReminder(
                tasks = tasks,
                schedules = schedules,
                nowEpochMs = nowMs,
                todayKey = todayKey,
                todayIsoDayOfWeek = isoDay
            )
            localPrefs.saveCachedNextReminder(nextTarget)
            if (prefs.masterEnabled && prefs.tasksSchedulesEnabled) {
                CadenceNotificationCenter.scheduleNextTaskOrScheduleReminder(appContext, nextTarget)
            } else {
                CadenceNotificationCenter.cancelTaskOrScheduleReminder(appContext)
            }

            if (prefs.masterEnabled && prefs.streakWillpowerEnabled) {
                CadenceNotificationCenter.scheduleDailyStreakCheck(appContext)
            } else {
                CadenceNotificationCenter.cancelDailyStreakCheck(appContext)
            }

            // Evaluate 80% & 100% daily app limit warnings once per app group per tier per day
            if (prefs.masterEnabled && prefs.shieldLimitsEnabled && usageSnapshot.permissionGranted) {
                val usageMap = usageSnapshot.entries.associate { it.packageName to it.minutesToday }
                val todayKeys = NotificationPolicyEngine.effectiveDedupKeys(prefs, todayKey)
                val quotaAlerts = NotificationPolicyEngine.evaluateAppQuotaWarnings(
                    blocklists = blocklists,
                    usageMinutesByPkg = usageMap,
                    todayKey = todayKey,
                    existingDedupKeys = todayKeys
                )
                quotaAlerts.forEach { qa ->
                    CadenceNotificationCenter.postAppQuotaAlert(
                        context = appContext,
                        blocklistId = qa.blocklistId,
                        title = qa.title,
                        body = qa.body,
                        dedupKey = qa.dedupKey
                    )
                }
            }
        }
    }

    fun updateTheme(dark: Boolean) {
        viewModelScope.launch {
            localPrefs.setDarkTheme(dark)
            repository.updateProfilePreferences(
                mapOf("themeMode" to if (dark) ThemeMode.DARK.name else ThemeMode.LIGHT.name)
            )
        }
    }

    fun updatePreferences(updates: Map<String, Any>, successMsg: String? = null) {
        viewModelScope.launch {
            val res = repository.updateProfilePreferences(updates)
            res.onSuccess {
                if ("dailyGoalMinutes" in updates || "dailyScreenTimeGoalMinutes" in updates) {
                    val overrideDaily = (updates["dailyGoalMinutes"] as? Number)?.toInt()
                    val overrideScreen = (updates["dailyScreenTimeGoalMinutes"] as? Number)?.toInt()
                    refreshWidgetSnapshot(
                        justAddedMinutes = 0,
                        overrideDailyGoal = overrideDaily,
                        overrideScreenGoal = overrideScreen
                    )
                }
                if (successMsg != null) _snackbarMessage.value = successMsg
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to update settings.")
            }
        }
    }

    // --- Subjects & Tasks ---

    fun addSubject(
        name: String,
        colorKey: SubjectColorKey,
        weeklyTargetMinutes: Int,
        priority: PriorityLevel,
        examDate: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.addSubject(name, colorKey, weeklyTargetMinutes, priority, examDate)
            res.onSuccess {
                _snackbarMessage.value = "Subject added"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not add subject.")
            }
        }
    }

    fun deleteSubject(subjectId: String) {
        viewModelScope.launch {
            repository.deleteSubject(subjectId).onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete subject.")
            }
        }
    }

    fun addTask(
        title: String,
        notes: String,
        subject: Subject?,
        taskType: TaskType,
        priority: PriorityLevel,
        difficulty: DifficultyLevel,
        estimatedMinutes: Int,
        dueDate: String,
        scheduledDate: String,
        scheduledStartMinutes: Int?,
        recurrence: RecurrenceType
    ) {
        viewModelScope.launch {
            val res = repository.addTask(
                title = title,
                notes = notes,
                subjectId = subject?.id.orEmpty(),
                subjectName = subject?.name.orEmpty(),
                taskType = taskType,
                priority = priority,
                difficulty = difficulty,
                estimatedMinutes = estimatedMinutes,
                dueDate = dueDate,
                scheduledDate = scheduledDate,
                scheduledStartMinutes = scheduledStartMinutes,
                recurrence = recurrence
            )
            res.onSuccess {
                _snackbarMessage.value = "${taskType.label} added to planner"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not save task.")
            }
        }
    }

    fun toggleTaskDone(task: StudyTask) {
        viewModelScope.launch {
            val res = repository.toggleTaskCompletion(task, currentProfile(), xpEarnedToday())
            res.onSuccess { grantedXp ->
                val wasDone = TaskStatus.safeParse(task.status) == TaskStatus.COMPLETED
                _snackbarMessage.value = when {
                    !wasDone && grantedXp > 0 -> "Completed · +$grantedXp XP"
                    !wasDone -> "Completed (daily XP cap reached — rest encouraged!)"
                    else -> "Moved back to pending"
                }
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not update task.")
            }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId).onSuccess {
                _snackbarMessage.value = "Task deleted"
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Could not delete task.")
            }
        }
    }

    // --- Smart Scheduling ---

    fun generateSmartSchedulePreview(missedOnly: Boolean = false) {
        val profile = currentProfile() ?: UserProfile()
        val tasks = (tasksState.value as? UiState.Success)?.data.orEmpty()
        val proposals = if (missedOnly) {
            SmartSchedulerEngine.suggestRescheduleForMissed(profile, tasks)
        } else {
            SmartSchedulerEngine.generateSchedule(profile, tasks)
        }
        _proposedSchedule.value = proposals
        if (proposals.isEmpty()) {
            _snackbarMessage.value = if (missedOnly) {
                "No missed sessions right now — great consistency!"
            } else {
                "Add pending tasks first to build a smart schedule."
            }
        }
    }

    fun clearSchedulePreview() {
        _proposedSchedule.value = emptyList()
    }

    fun applyScheduleProposals() {
        val proposals = _proposedSchedule.value
        if (proposals.isEmpty()) return
        viewModelScope.launch {
            var count = 0
            for (slot in proposals) {
                val res = repository.applyScheduledSlot(
                    taskId = slot.task.id,
                    scheduledDate = slot.scheduledDate,
                    startMinutes = slot.startMinutes,
                    durationMinutes = slot.durationMinutes
                )
                if (res.isSuccess) count++
            }
            _proposedSchedule.value = emptyList()
            _snackbarMessage.value = "Scheduled $count balanced study block${if (count == 1) "" else "s"}"
        }
    }

    // --- Focus Timer & 3 Discipline Modes ---

    fun configureTimerDraft(
        plannedMinutes: Int,
        breakMinutes: Int,
        phase: String = "FOCUS",
        subjectId: String = _timerState.value.subjectId,
        subjectName: String = _timerState.value.subjectName,
        taskId: String = _timerState.value.taskId,
        taskTitle: String = _timerState.value.taskTitle,
        disciplineMode: DisciplineMode = DisciplineMode.safeParse(_timerState.value.disciplineMode),
        timerMode: FocusTimerMode = FocusTimerMode.safeParse(_timerState.value.timerMode),
        longBreakMinutes: Int = _timerState.value.longBreakMinutes,
        totalCycles: Int = _timerState.value.totalCycles
    ) {
        if (_timerState.value.running) return
        val updated = _timerState.value.copy(
            phase = phase,
            timerMode = timerMode.name,
            plannedMinutes = plannedMinutes.coerceIn(1, 180),
            breakMinutes = breakMinutes.coerceIn(1, 30),
            longBreakMinutes = longBreakMinutes.coerceIn(5, 60),
            totalCycles = totalCycles.coerceIn(1, 12),
            subjectId = subjectId,
            subjectName = subjectName.ifBlank { "General Study" },
            taskId = taskId,
            taskTitle = taskTitle,
            disciplineMode = disciplineMode.name
        )
        _timerState.value = updated
        val durationMin = when (phase) {
            "SHORT_BREAK" -> updated.breakMinutes
            "LONG_BREAK" -> updated.longBreakMinutes
            else -> updated.plannedMinutes
        }
        _remainingMs.value = if (timerMode == FocusTimerMode.STOPWATCH) 0L else durationMin * 60_000L
        viewModelScope.launch { localPrefs.saveTimerState(updated) }
    }

    fun startFocusTimer(strictCommitted: Boolean = false) {
        val draft = _timerState.value
        val isStopwatch = draft.timerMode == FocusTimerMode.STOPWATCH.name
        val durationMin = when (draft.phase) {
            "SHORT_BREAK" -> draft.breakMinutes
            "LONG_BREAK" -> draft.longBreakMinutes
            else -> draft.plannedMinutes
        }
        val now = System.currentTimeMillis()
        val durationMs = if (draft.paused && draft.remainingMsWhenPaused > 0L) {
            draft.remainingMsWhenPaused
        } else {
            durationMin * 60_000L
        }
        val startedAt = if (isStopwatch && draft.paused) {
            now - draft.elapsedMsWhenPaused.coerceAtLeast(0L)
        } else if (draft.paused && draft.startedEpochMs > 0L) {
            draft.startedEpochMs
        } else {
            now
        }
        val endEpoch = if (isStopwatch) 0L else now + durationMs
        val active = draft.copy(
            running = true,
            paused = false,
            endEpochMs = endEpoch,
            remainingMsWhenPaused = 0L,
            elapsedMsWhenPaused = 0L,
            startedEpochMs = startedAt,
            strictCommitted = strictCommitted || draft.strictCommitted
        )
        _timerState.value = active
        _remainingMs.value = if (isStopwatch) (now - startedAt).coerceAtLeast(0L) else durationMs
        StrictLockBridge.resetSessionCounters()
        syncStrictLock(active, true)
        viewModelScope.launch {
            localPrefs.saveTimerState(active)
            parityRepo?.syncActiveTimer(active)
        }
        runCatching {
            FocusTimerService.start(
                context = appContext,
                endEpochMs = endEpoch,
                subject = active.subjectName,
                phase = phaseDisplayLabel(active.phase),
                timerMode = active.timerMode,
                startedEpochMs = startedAt
            )
        }
        startTickerLoop()
    }

    fun pauseFocusTimer() {
        val current = _timerState.value
        if (!current.running || current.paused) return
        timerJob?.cancel()
        val now = System.currentTimeMillis()
        val isStopwatch = current.timerMode == FocusTimerMode.STOPWATCH.name
        val remOrElapsed = if (isStopwatch) {
            (now - current.startedEpochMs).coerceAtLeast(0L)
        } else {
            (current.endEpochMs - now).coerceAtLeast(1000L)
        }
        val paused = if (isStopwatch) {
            current.copy(paused = true, elapsedMsWhenPaused = remOrElapsed)
        } else {
            current.copy(paused = true, remainingMsWhenPaused = remOrElapsed)
        }
        _timerState.value = paused
        _remainingMs.value = remOrElapsed
        syncStrictLock(paused, false)
        viewModelScope.launch {
            localPrefs.saveTimerState(paused)
            parityRepo?.syncActiveTimer(paused)
        }
        runCatching { FocusTimerService.pause(appContext, remOrElapsed) }
    }

    fun recordStopwatchLap(label: String = "") {
        val current = _timerState.value
        if (!current.running || current.timerMode != FocusTimerMode.STOPWATCH.name) return
        val elapsed = if (current.paused) {
            current.elapsedMsWhenPaused.coerceAtLeast(0L)
        } else {
            (System.currentTimeMillis() - current.startedEpochMs).coerceAtLeast(0L)
        }
        val prevElapsed = current.stopwatchLaps.lastOrNull()?.elapsedMs ?: 0L
        val lap = FocusLap(
            id = UUID.randomUUID().toString(),
            elapsedMs = elapsed,
            deltaMs = (elapsed - prevElapsed).coerceAtLeast(0L),
            label = label.trim().take(40)
        )
        val updated = current.copy(stopwatchLaps = (current.stopwatchLaps + lap).takeLast(50))
        _timerState.value = updated
        viewModelScope.launch { localPrefs.saveTimerState(updated) }
    }

    fun updateStopwatchLapLabel(lapId: String, label: String) {
        val current = _timerState.value
        val updatedLaps = current.stopwatchLaps.map {
            if (it.id == lapId) it.copy(label = label.trim().take(40)) else it
        }
        val updated = current.copy(stopwatchLaps = updatedLaps)
        _timerState.value = updated
        viewModelScope.launch { localPrefs.saveTimerState(updated) }
    }

    fun restartFocusTimer() {
        val current = _timerState.value
        timerJob?.cancel()
        val reset = current.copy(
            running = false,
            paused = false,
            endEpochMs = 0L,
            remainingMsWhenPaused = 0L,
            elapsedMsWhenPaused = 0L,
            startedEpochMs = 0L,
            distractionAttempts = 0,
            strictCommitted = false,
            stopwatchLaps = emptyList()
        )
        _timerState.value = reset
        val durationMin = when (reset.phase) {
            "SHORT_BREAK" -> reset.breakMinutes
            "LONG_BREAK" -> reset.longBreakMinutes
            else -> reset.plannedMinutes
        }
        _remainingMs.value = if (reset.timerMode == FocusTimerMode.STOPWATCH.name) 0L else durationMin * 60_000L
        syncStrictLock(reset, false)
        runCatching { FocusTimerService.stop(appContext) }
        viewModelScope.launch {
            localPrefs.saveTimerState(reset)
            parityRepo?.syncActiveTimer(reset)
        }
        startFocusTimer(strictCommitted = current.strictCommitted)
    }

    fun stopAndCancelFocusTimer(note: String = "") {
        val current = _timerState.value
        timerJob?.cancel()
        val elapsedMin = computeElapsedMinutes(current)
        val distractions = StrictLockBridge.state.value.distractionAttempts
        val mode = DisciplineMode.safeParse(current.disciplineMode)
        val reset = current.copy(
            running = false,
            paused = false,
            endEpochMs = 0L,
            remainingMsWhenPaused = 0L,
            elapsedMsWhenPaused = 0L,
            startedEpochMs = 0L,
            distractionAttempts = 0,
            strictCommitted = false,
            stopwatchLaps = emptyList()
        )
        _timerState.value = reset
        _remainingMs.value = if (reset.timerMode == FocusTimerMode.STOPWATCH.name) 0L else (if (reset.phase == "FOCUS") reset.plannedMinutes else reset.breakMinutes) * 60_000L
        syncStrictLock(reset, false)
        runCatching { FocusTimerService.stop(appContext) }
        viewModelScope.launch {
            localPrefs.saveTimerState(reset)
            if (current.phase == "FOCUS") {
                if (current.zeroRiskMode) {
                    val outcome = WillpowerDipEngine.computeSafeExitOutcome(elapsedMin)
                    if (outcome.shouldLogPartial) {
                        val safeNote = WillpowerDipEngine.tagZeroRiskNote(note.ifBlank { current.taskTitle })
                        val granted = logSessionInternal(
                            state = current,
                            actualMinutes = outcome.minutesToSave,
                            distractions = distractions,
                            note = safeNote,
                            completed = true,
                            mode = mode
                        )
                        localPrefs.setLastCompletedFocusEpoch(System.currentTimeMillis())
                        refreshWidgetSnapshot(outcome.minutesToSave)
                        _snackbarMessage.value = when {
                            outcome.minutesToSave >= GamificationEngine.MIN_QUALIFYING_FOCUS_MINUTES && granted > 0 ->
                                "Safe Exit · Saved ${outcome.minutesToSave}m, +$granted XP, streak kept safe"
                            outcome.minutesToSave >= GamificationEngine.MIN_QUALIFYING_FOCUS_MINUTES ->
                                "Safe Exit · Saved ${outcome.minutesToSave}m, streak kept safe"
                            else ->
                                "Safe Exit · Saved ${outcome.minutesToSave}m warm-up, streak kept safe"
                        }
                    } else {
                        _snackbarMessage.value = "Safe Exit · Zero streak penalty"
                    }
                } else if (elapsedMin >= 2) {
                    logSessionInternal(current, elapsedMin, distractions, note, completed = false, mode = mode)
                }
            }
        }
    }

    fun completeCurrentSession(autoCompleted: Boolean = false, note: String = "") {
        val current = _timerState.value
        timerJob?.cancel()
        val elapsedMin = if (autoCompleted && current.timerMode != FocusTimerMode.STOPWATCH.name) {
            when (current.phase) {
                "SHORT_BREAK" -> current.breakMinutes
                "LONG_BREAK" -> current.longBreakMinutes
                else -> current.plannedMinutes
            }
        } else {
            computeElapsedMinutes(current)
        }
        val distractions = StrictLockBridge.state.value.distractionAttempts
        val mode = DisciplineMode.safeParse(current.disciplineMode)

        // Advance Pomodoro cycle automatically when a focus block finishes
        val nextPhase: String
        val nextCycle: Int
        if (current.timerMode == FocusTimerMode.POMODORO.name && current.phase == "FOCUS") {
            if (current.currentCycle >= current.totalCycles) {
                nextPhase = "LONG_BREAK"
                nextCycle = 1
            } else {
                nextPhase = "SHORT_BREAK"
                nextCycle = current.currentCycle + 1
            }
        } else {
            nextPhase = "FOCUS"
            nextCycle = current.currentCycle
        }

        val reset = current.copy(
            running = false,
            paused = false,
            phase = nextPhase,
            currentCycle = nextCycle,
            endEpochMs = 0L,
            remainingMsWhenPaused = 0L,
            elapsedMsWhenPaused = 0L,
            startedEpochMs = 0L,
            distractionAttempts = 0,
            strictCommitted = false,
            stopwatchLaps = emptyList()
        )
        _timerState.value = reset
        val nextDuration = when (nextPhase) {
            "SHORT_BREAK" -> reset.breakMinutes
            "LONG_BREAK" -> reset.longBreakMinutes
            else -> reset.plannedMinutes
        }
        _remainingMs.value = if (reset.timerMode == FocusTimerMode.STOPWATCH.name) 0L else nextDuration * 60_000L
        syncStrictLock(reset, false)
        runCatching { FocusTimerService.stop(appContext) }

        val stampCode = if (current.phase == "FOCUS") DateUtils.generateStampCode(DateUtils.todayKey()) else ""
        val completedAtMs = System.currentTimeMillis()
        viewModelScope.launch {
            localPrefs.saveTimerState(reset)
            parityRepo?.syncActiveTimer(reset)
            if (current.phase == "FOCUS") {
                if (elapsedMin < 1) {
                    _snackbarMessage.value = "Session too short to log — focus at least 1 minute."
                    return@launch
                }
                val isQualifying = GamificationEngine.qualifiesForRewards(elapsedMin)
                val todayKey = DateUtils.todayKey()
                val sessionsSnapshot = (sessionsState.value as? UiState.Success)?.data.orEmpty()
                val todayMinutesBefore = sessionsSnapshot
                    .filter { it.dateKey == todayKey && it.status == SessionStatus.COMPLETED.name }
                    .sumOf { it.actualMinutes.toInt() }
                val profileBefore = currentProfile() ?: UserProfile()
                val xpEarnedTodayBefore = xpEarnedToday()
                val rewardPreview = GamificationEngine.computeFocusReward(
                    profile = profileBefore,
                    minutesFocused = elapsedMin,
                    xpAlreadyEarnedToday = xpEarnedTodayBefore,
                    todayKey = todayKey
                )
                val xp = logSessionInternal(
                    current, elapsedMin, distractions, note, completed = true, mode = mode, stampCode = stampCode
                )
                val streakBefore = profileBefore.currentStreak.toInt()
                val streakAfter = rewardPreview.newStreak.toInt()
                val xpBefore = profileBefore.xpTotal
                val xpAfter = xpBefore + xp.coerceAtLeast(0).toLong()
                val stampRecord = SessionStampRecord(
                    stampCode = stampCode,
                    dateKey = todayKey,
                    activityCategory = current.subjectName.ifBlank { "Study" },
                    description = note.ifBlank { current.taskTitle },
                    durationMinutes = elapsedMin,
                    completedAtEpochMs = completedAtMs,
                    streakDays = streakAfter,
                    xpEarned = xp.coerceAtLeast(0)
                )
                stampStore.saveStamp(stampRecord)
                localPrefs.setLastCompletedFocusEpoch(completedAtMs)
                refreshWidgetSnapshot(elapsedMin)

                val levelBefore = GamificationEngine.levelForXp(xpBefore)
                val levelAfter = GamificationEngine.levelForXp(xpAfter)
                val stageBefore = BotanicalStage.stageForStreak(streakBefore)
                val stageAfter = BotanicalStage.stageForStreak(streakAfter)
                val dailyGoal = profileBefore.dailyGoalMinutes.toInt().coerceAtLeast(15)
                val todayMinutesAfter = todayMinutesBefore + elapsedMin

                _completionFeedback.value = CompletionFeedback(
                    minutesFocused = elapsedMin,
                    xpEarned = xp,
                    subjectName = current.subjectName.ifBlank { "Study" },
                    description = note.ifBlank { current.taskTitle },
                    disciplineMode = mode,
                    stampCode = stampCode,
                    completedAtEpochMs = completedAtMs,
                    streakBefore = streakBefore,
                    streakAfter = streakAfter,
                    xpTotalBefore = xpBefore,
                    xpTotalAfter = xpAfter,
                    levelBefore = levelBefore,
                    levelAfter = levelAfter,
                    todayMinutesBefore = todayMinutesBefore,
                    todayMinutesAfter = todayMinutesAfter,
                    dailyGoalMinutes = dailyGoal,
                    stageBefore = stageBefore,
                    stageAfter = stageAfter,
                    isFirstSessionOfDay = isQualifying && profileBefore.lastActiveDate != todayKey,
                    dailyGoalJustMet = todayMinutesBefore < dailyGoal && todayMinutesAfter >= dailyGoal,
                    stageEvolved = stageAfter.ordinal > stageBefore.ordinal,
                    leveledUp = levelAfter > levelBefore
                )

                if (isQualifying) {
                    val qualifyingCompletedBefore = sessionsSnapshot.filter {
                        it.status == SessionStatus.COMPLETED.name &&
                            GamificationEngine.qualifiesForRewards(it.actualMinutes.toInt())
                    }
                    val totalMinutesAfter = qualifyingCompletedBefore.sumOf { it.actualMinutes.toInt() } + elapsedMin
                    val celebratedIds = localPrefs.celebratedMilestoneIdsFlow.first()
                    val evalResult = QuietMilestoneEngine.evaluate(
                        metrics = MilestoneMetrics(
                            completedSessions = qualifyingCompletedBefore.size + 1,
                            streakDays = streakAfter,
                            totalFocusedMinutes = totalMinutesAfter
                        ),
                        alreadyCelebratedIds = celebratedIds
                    )
                    if (evalResult.allNewlyUnlockedIds.isNotEmpty()) {
                        localPrefs.markMilestonesSeen(ids = evalResult.allNewlyUnlockedIds, markSeeded = true)
                    }
                    if (evalResult.celebration != null) {
                        _pendingMilestone.value = evalResult.celebration
                    }
                } else {
                    _snackbarMessage.value = "Warm-up saved (${elapsedMin}m) · Focus ${GamificationEngine.MIN_QUALIFYING_FOCUS_MINUTES}+ min to grow your streak and earn XP"
                }
            } else {
                _snackbarMessage.value = "Break complete — ready for cycle $nextCycle."
            }
        }
    }

    private fun refreshWidgetSnapshot(
        justAddedMinutes: Int = 0,
        overrideDailyGoal: Int? = null,
        overrideScreenGoal: Int? = null
    ) {
        val today = DateUtils.todayKey()
        val sessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
        val todayMins = sessions.filter { it.dateKey == today && it.status == SessionStatus.COMPLETED.name }
            .sumOf { it.actualMinutes.toInt() } + justAddedMinutes
        val profile = currentProfile()
        runCatching {
            CadenceFocusWidgetProvider.updateWidgetCache(
                context = appContext,
                todayMinutes = todayMins,
                goalMinutes = overrideDailyGoal ?: (profile?.dailyGoalMinutes ?: 120L).toInt(),
                streakDays = (profile?.currentStreak ?: 0L).toInt()
            )
            CadenceBudgetWidgetProvider.updateCache(
                context = appContext,
                usedMinutes = _usageSnapshot.value.totalMinutes,
                goalMinutes = overrideScreenGoal ?: (profile?.dailyScreenTimeGoalMinutes ?: 180L).toInt(),
                activeGuardCount = StrictLockBridge.state.value.enabledFeedGuards.size +
                    if (StrictLockBridge.state.value.active || StrictLockBridge.state.value.scheduledBlockingActive) 1 else 0
            )
        }
    }

    private suspend fun logSessionInternal(
        state: LocalFocusTimerState,
        actualMinutes: Int,
        distractions: Int,
        note: String,
        completed: Boolean,
        mode: DisciplineMode,
        stampCode: String = ""
    ): Int {
        val allSessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
        val shieldCount = allSessions.count {
            it.status == SessionStatus.COMPLETED.name &&
                it.disciplineMode != DisciplineMode.MANUAL.name &&
                GamificationEngine.qualifiesForRewards(it.actualMinutes.toInt())
        }
        val completedMinutesBefore = allSessions
            .filter { it.status == SessionStatus.COMPLETED.name }
            .sumOf { it.actualMinutes.toInt() }
        val completedCountBefore = allSessions.count {
            it.status == SessionStatus.COMPLETED.name &&
                GamificationEngine.qualifiesForRewards(it.actualMinutes.toInt())
        }
        val res = repository.logFocusSession(
            subjectId = state.subjectId,
            subjectName = state.subjectName,
            taskId = state.taskId,
            taskTitle = state.taskTitle,
            plannedMinutes = state.plannedMinutes,
            actualMinutes = actualMinutes,
            breakMinutes = state.breakMinutes,
            disciplineMode = mode,
            distractionAttempts = distractions,
            note = note,
            completed = completed,
            profile = currentProfile(),
            xpEarnedToday = xpEarnedToday(),
            allSessionsCount = completedCountBefore,
            shieldSessionsCount = shieldCount,
            stampCode = stampCode,
            totalMinutesBefore = completedMinutesBefore
        )
        return res.getOrDefault(0)
    }

    private fun computeElapsedMinutes(state: LocalFocusTimerState): Int {
        if (state.startedEpochMs <= 0L) return 0
        if (state.timerMode == FocusTimerMode.STOPWATCH.name) {
            val elapsed = if (state.paused) state.elapsedMsWhenPaused else (System.currentTimeMillis() - state.startedEpochMs).coerceAtLeast(0L)
            return (elapsed / 60_000L).toInt()
        }
        val durationMin = when (state.phase) {
            "SHORT_BREAK" -> state.breakMinutes
            "LONG_BREAK" -> state.longBreakMinutes
            else -> state.plannedMinutes
        }
        val totalPlannedMs = durationMin * 60_000L
        val rem = if (state.paused) state.remainingMsWhenPaused else (state.endEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
        return ((totalPlannedMs - rem).coerceAtLeast(0L) / 60_000L).toInt()
    }

    private fun startTickerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_timerState.value.running && !_timerState.value.paused) {
                val cur = _timerState.value
                val isStopwatch = cur.timerMode == FocusTimerMode.STOPWATCH.name
                if (isStopwatch) {
                    _remainingMs.value = (System.currentTimeMillis() - cur.startedEpochMs).coerceAtLeast(0L)
                } else {
                    val rem = (cur.endEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    _remainingMs.value = rem
                    if (rem <= 0L) {
                        completeCurrentSession(autoCompleted = true)
                        break
                    }
                }
                delay(if (isStopwatch) 100L else 500L)
            }
        }
    }

    private fun syncStrictLock(
        state: LocalFocusTimerState,
        active: Boolean,
        autoBlockOverride: Boolean = blockAppsDuringFocus.value,
        selectedOverride: Set<String> = blockedPackages.value
    ) {
        val strictMode = state.disciplineMode == DisciplineMode.STRICT.name
        val isStopwatch = state.timerMode == FocusTimerMode.STOPWATCH.name
        val shouldLock = DisciplineRuleEngine.shouldBlockDuringFocus(
            running = active && state.running,
            paused = state.paused,
            phase = state.phase,
            autoBlockDuringFocus = autoBlockOverride,
            strictMode = strictMode,
            isStopwatch = isStopwatch,
            activeEndEpochMs = state.endEpochMs,
            nowEpochMs = System.currentTimeMillis()
        )
        val mergedPackages = selectedOverride + activeRulePackages
        StrictLockBridge.updateLock(
            active = shouldLock,
            blockedPackages = mergedPackages,
            activeEndEpochMs = if (shouldLock) state.endEpochMs else 0L,
            strictFocusMode = shouldLock && strictMode
        )
    }

    private fun phaseDisplayLabel(phase: String): String = when (phase) {
        "SHORT_BREAK" -> "Short Break"
        "LONG_BREAK" -> "Long Break"
        else -> "Focus"
    }

    // --- Digital Discipline & System Permissions ---

    fun selectUsagePeriod(period: UsagePeriod) {
        _usagePeriod.value = period
        viewModelScope.launch {
            val blocked = localPrefs.blockedPackagesFlow.first()
            _periodUsageSnapshot.value = UsageStatsHelper.queryUsageForPeriod(appContext, blocked, period)
        }
    }

    fun refreshSystemPermissionsAndUsage() {
        viewModelScope.launch {
            val blocked = localPrefs.blockedPackagesFlow.first()
            val autoBlock = localPrefs.blockAppsDuringFocusFlow.first()
            val guards = localPrefs.enabledFeedGuardsFlow.first()
            val disclosed = localPrefs.shortsGuardDisclosedFlow.first()
            val multiWindow = localPrefs.strictBlockMultiWindowFlow.first()
            val snapshot = UsageStatsHelper.queryTodayUsage(appContext, blocked)
            _usageSnapshot.value = snapshot
            _periodUsageSnapshot.value = if (_usagePeriod.value == UsagePeriod.TODAY) {
                snapshot
            } else {
                UsageStatsHelper.queryUsageForPeriod(appContext, blocked, _usagePeriod.value)
            }
            _accessibilityEnabled.value = UsageStatsHelper.isAccessibilityServiceEnabled(appContext)
            val currentTimer = _timerState.value
            val strictMode = currentTimer.disciplineMode == DisciplineMode.STRICT.name
            val shouldLock = DisciplineRuleEngine.shouldBlockDuringFocus(
                running = currentTimer.running,
                paused = currentTimer.paused,
                phase = currentTimer.phase,
                autoBlockDuringFocus = autoBlock,
                strictMode = strictMode,
                isStopwatch = currentTimer.timerMode == FocusTimerMode.STOPWATCH.name,
                activeEndEpochMs = currentTimer.endEpochMs,
                nowEpochMs = System.currentTimeMillis()
            )
            StrictLockBridge.updateLock(
                active = shouldLock,
                blockedPackages = blocked + activeRulePackages,
                activeEndEpochMs = if (shouldLock) currentTimer.endEpochMs else 0L,
                enabledFeedGuards = guards,
                feedGuardDisclosureAccepted = disclosed,
                strictBlockMultiWindow = multiWindow,
                strictFocusMode = shouldLock && strictMode
            )
            refreshWidgetSnapshot(0)
            if (_launchableApps.value.isEmpty()) {
                _launchableApps.value = UsageStatsHelper.queryLaunchableApps(appContext)
            }
            val profile = currentProfile()
            if (snapshot.permissionGranted && profile?.shareScreenTimeTotals == true) {
                repository.syncDailyScreenTimeSummary(
                    dateKey = DateUtils.todayKey(),
                    totalMinutes = snapshot.totalMinutes,
                    studyMinutes = snapshot.studyMinutes,
                    distractionMinutes = snapshot.distractionMinutes,
                    topCategory = snapshot.topDistractionCategory
                )
            }
        }
    }

    fun toggleBlockedApp(pkg: String) {
        viewModelScope.launch {
            localPrefs.toggleBlockedPackage(pkg)
            val updated = localPrefs.blockedPackagesFlow.first()
            syncStrictLock(
                state = _timerState.value,
                active = _timerState.value.running && !_timerState.value.paused,
                selectedOverride = updated
            )
            refreshSystemPermissionsAndUsage()
        }
    }

    fun setBlockAppsDuringFocus(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setBlockAppsDuringFocus(enabled)
            syncStrictLock(
                state = _timerState.value,
                active = _timerState.value.running && !_timerState.value.paused,
                autoBlockOverride = enabled
            )
            _snackbarMessage.value = if (enabled) {
                "Selected apps will lock automatically during Focus sessions"
            } else {
                "Auto-blocking during Focus turned off (Strict mode still locks)"
            }
        }
    }

    fun syncFocusBlockedRules(rulePackages: Set<String>) {
        if (activeRulePackages == rulePackages) return
        activeRulePackages = rulePackages
        val cur = _timerState.value
        syncStrictLock(cur, cur.running && !cur.paused)
    }

    fun setDistractionLimit(minutes: Int) {
        viewModelScope.launch {
            localPrefs.setDistractionLimitMinutes(minutes)
            _snackbarMessage.value = "Daily distraction goal set to ${DateUtils.formatDuration(minutes)}"
        }
    }

    fun markAccessibilityDisclosed() {
        viewModelScope.launch { localPrefs.setAccessibilityDisclosed(true) }
    }

    fun markUsageDisclosed() {
        viewModelScope.launch { localPrefs.setUsageDisclosed(true) }
    }

    fun awardUrgeResistedReward(targetLabel: String) {
        viewModelScope.launch {
            val profile = currentProfile()
            val earnedToday = xpEarnedToday()
            repository.awardUrgeResistedXp(profile, earnedToday, targetLabel)
                .onSuccess { xp ->
                    _snackbarMessage.value = if (xp > 0) {
                        "Urge resisted — returned to focus (+$xp XP)"
                    } else {
                        "Urge resisted — daily healthy XP cap already reached"
                    }
                }
                .onFailure {
                    _snackbarMessage.value = "Returned to focus — urge logged."
                }
        }
    }

    // --- DPDP Export & Account Data Deletion ---

    fun generateDataExport() {
        viewModelScope.launch {
            _exportJsonState.value = UiState.Loading
            val res = repository.buildJsonExport()
            _exportJsonState.value = res.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(friendlyFirestoreMessage(it, "Could not export data.")) }
            )
        }
    }

    fun clearExportState() {
        _exportJsonState.value = null
    }

    fun deleteAllDataAndSignOut(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteAllUserData()
            res.onSuccess {
                localPrefs.clearAll()
                stampStore.clearAll()
                StrictLockBridge.updateLock(false, emptySet())
                runCatching { FocusTimerService.stop(appContext) }
                onDeleted()
            }.onFailure {
                _snackbarMessage.value = friendlyFirestoreMessage(it, "Failed to delete account data.")
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
