package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AmbientPreset
import com.example.domain.AmbientMixEngine
import com.example.domain.AmbientMixRecipe
import com.example.domain.AmbientMixState
import com.example.domain.CalendarFocusEngine
import com.example.domain.CalendarSyncSnapshot
import com.example.system.CalendarBlockScheduler
import com.example.system.CalendarSyncHelper
import com.example.data.AmbientScene
import com.example.data.AppBlocklist
import com.example.data.BlockCategory
import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.CadenceParityRepository
import com.example.data.CadenceThemeId
import com.example.data.DisciplineMode
import com.example.data.DuoPair
import com.example.data.DurationPickerStyle
import com.example.data.FeedGuardTarget
import com.example.data.FocusRoom
import com.example.data.LeaderboardEntry
import com.example.data.LocalPreferences
import com.example.data.ParticipantFocusStatus
import com.example.data.RoomParticipant
import com.example.data.RoomVisibility
import com.example.data.RoomWave
import com.example.data.ScheduleType
import com.example.data.StudySchedule
import com.example.data.TimerVisualStyle
import com.example.data.WebCategory
import com.example.data.WebListMode
import com.example.data.WebsiteBlocklist
import com.example.data.YouTubeAllowlistEntry
import com.example.data.YouTubeEntryType
import com.example.data.friendlyFirestoreMessage
import com.example.domain.DisciplineRuleEngine
import com.example.domain.DuoStreakEngine
import com.example.domain.GamificationEngine
import com.example.domain.OnboardingInsightRecord
import com.example.domain.RitualSoundCue
import com.example.domain.RitualSoundPack
import com.example.system.ProceduralAudioEngine
import com.example.system.StrictLockBridge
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CadenceParityViewModel(
    appContext: Context,
    private val parityRepo: CadenceParityRepository,
    private val localPrefs: LocalPreferences
) : ViewModel() {

    private val applicationContext: Context = appContext.applicationContext
    private val audioEngine = ProceduralAudioEngine(appContext)

    private fun <T> Flow<List<T>>.safeListState(): StateFlow<List<T>> =
        this.catch { error ->
            val fs = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val schedules: StateFlow<List<StudySchedule>> = parityRepo.observeSchedules().safeListState()
    val appBlocklists: StateFlow<List<AppBlocklist>> = parityRepo.observeAppBlocklists().safeListState()
    val blockingEvents: StateFlow<List<BlockingEvent>> = parityRepo.observeBlockingEvents().safeListState()
    val websiteBlocklists: StateFlow<List<WebsiteBlocklist>> = parityRepo.observeWebsiteBlocklists().safeListState()
    val youtubeAllowlist: StateFlow<List<YouTubeAllowlistEntry>> = parityRepo.observeYouTubeAllowlist().safeListState()
    val publicRooms: StateFlow<List<FocusRoom>> = parityRepo.observePublicFocusRooms().safeListState()
    val myRooms: StateFlow<List<FocusRoom>> = parityRepo.observeMyFocusRooms().safeListState()
    val duoPairs: StateFlow<List<DuoPair>> = parityRepo.observeMyDuoPairs().safeListState()

    val weeklyLeaderboard: StateFlow<List<LeaderboardEntry>> =
        parityRepo.observeLeaderboard(CadenceParityRepository.currentWeeklyLeaderboardKey()).safeListState()
    val globalLeaderboard: StateFlow<List<LeaderboardEntry>> =
        parityRepo.observeLeaderboard("global_all").safeListState()

    val themeId: StateFlow<CadenceThemeId> = localPrefs.themeIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CadenceThemeId.DAYLIGHT_PAPER)
    val ambientScene: StateFlow<AmbientScene> = localPrefs.ambientSceneFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AmbientScene.RAIN_WINDOW)
    val pickerStyle: StateFlow<DurationPickerStyle> = localPrefs.pickerStyleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DurationPickerStyle.DIAL)
    val keepScreenOn: StateFlow<Boolean> = localPrefs.keepScreenOnFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)
    val stopwatchTenths: StateFlow<Boolean> = localPrefs.stopwatchTenthsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)
    val timerStyle: StateFlow<TimerVisualStyle> = localPrefs.timerStyleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), TimerVisualStyle.ORBITAL)
    val ambientPreset: StateFlow<AmbientPreset> = localPrefs.ambientPresetFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AmbientPreset.SILENT)

    val ambientMix: StateFlow<AmbientMixState> = localPrefs.ambientMixFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AmbientMixState())
    val ambientVolume: StateFlow<Int> = localPrefs.ambientVolumeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 55)
    val completionChimeEnabled: StateFlow<Boolean> = localPrefs.completionChimeEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)
    val uiSoundsEnabled: StateFlow<Boolean> = localPrefs.uiSoundsEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)
    val uiSoundsVolume: StateFlow<Int> = localPrefs.uiSoundsVolumeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), RitualSoundPack.DEFAULT_UI_VOLUME_PERCENT)
    val customAudioUri: StateFlow<String> = localPrefs.customAudioUriFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "")
    val shortsGuardEnabled: StateFlow<Boolean> = localPrefs.shortsGuardEnabledFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)
    val enabledFeedGuards: StateFlow<Set<FeedGuardTarget>> = localPrefs.enabledFeedGuardsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())
    val strictBlockMultiWindow: StateFlow<Boolean> = localPrefs.strictBlockMultiWindowFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)
    val oemGuideCompleted: StateFlow<Boolean> = localPrefs.oemGuideCompletedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)
    val shortsGuardDisclosed: StateFlow<Boolean> = localPrefs.shortsGuardDisclosedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)
    val screenTimeGoalMinutes: StateFlow<Int> = localPrefs.screenTimeGoalMinutesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 180)
    val onboardingInsight: StateFlow<OnboardingInsightRecord> = localPrefs.onboardingInsightFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), OnboardingInsightRecord())

    private val _selectedRoom = MutableStateFlow<FocusRoom?>(null)
    val selectedRoom: StateFlow<FocusRoom?> = _selectedRoom.asStateFlow()

    private val _roomParticipants = MutableStateFlow<List<RoomParticipant>>(emptyList())
    val roomParticipants: StateFlow<List<RoomParticipant>> = _roomParticipants.asStateFlow()
    private val _roomWaves = MutableStateFlow<List<RoomWave>>(emptyList())
    val roomWaves: StateFlow<List<RoomWave>> = _roomWaves.asStateFlow()
    private var participantJob: Job? = null
    private var wavesJob: Job? = null

    private val _audioPreviewPlaying = MutableStateFlow(false)
    val audioPreviewPlaying: StateFlow<Boolean> = _audioPreviewPlaying.asStateFlow()

    private val _calendarSyncState = MutableStateFlow(CalendarSyncSnapshot())
    val calendarSyncState: StateFlow<CalendarSyncSnapshot> = _calendarSyncState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearBanner() { _statusBanner.value = null }

    // --- Theme, Timer Style & Procedural Audio ---

    fun selectTheme(id: CadenceThemeId) {
        viewModelScope.launch { localPrefs.setThemeId(id) }
    }

    fun selectAmbientScene(scene: AmbientScene) {
        viewModelScope.launch { localPrefs.setAmbientScene(scene) }
    }

    fun selectPickerStyle(style: DurationPickerStyle) {
        viewModelScope.launch { localPrefs.setPickerStyle(style) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { localPrefs.setKeepScreenOn(enabled) }
    }

    fun setStopwatchTenths(enabled: Boolean) {
        viewModelScope.launch { localPrefs.setStopwatchTenths(enabled) }
    }

    fun selectTimerStyle(style: TimerVisualStyle) {
        viewModelScope.launch { localPrefs.setTimerStyle(style) }
    }

    fun setScreenTimeGoal(minutes: Int) {
        viewModelScope.launch {
            localPrefs.setScreenTimeGoalMinutes(minutes)
            _statusBanner.value = "Daily screen-time goal set to ${minutes}m"
        }
    }

    fun saveOnboardingInsight(record: OnboardingInsightRecord) {
        viewModelScope.launch {
            localPrefs.saveOnboardingInsight(record)
        }
    }

    fun renewFocusPledge() {
        viewModelScope.launch {
            val updated = onboardingInsight.value.copy(pledgeSignedAtEpochMs = System.currentTimeMillis())
            localPrefs.saveOnboardingInsight(updated)
            _statusBanner.value = "Focus pledge sealed"
        }
    }

    fun selectAmbientPreset(preset: AmbientPreset, playNow: Boolean = false) {
        val next = AmbientMixEngine.fromSinglePreset(preset)
        viewModelScope.launch {
            localPrefs.setAmbientMix(next)
            if (next.isSilent) {
                audioEngine.stop()
                _audioPreviewPlaying.value = false
            } else if (playNow || _audioPreviewPlaying.value) {
                audioEngine.startMix(next, ambientVolume.value, customAudioUri.value)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            }
        }
    }

    fun applyAmbientRecipe(recipe: AmbientMixRecipe, playNow: Boolean = true) {
        val next = AmbientMixEngine.applyRecipe(recipe, preserveCustomVolume = ambientMix.value.volumeFor(AmbientPreset.CUSTOM))
        viewModelScope.launch {
            localPrefs.setAmbientMix(next)
            if (playNow || _audioPreviewPlaying.value) {
                audioEngine.startMix(next, ambientVolume.value, customAudioUri.value)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            }
        }
    }

    fun setAmbientLayerVolume(preset: AmbientPreset, volume: Int, autoPlayIfActive: Boolean = false) {
        val next = AmbientMixEngine.setLayerVolume(ambientMix.value, preset, volume)
        viewModelScope.launch {
            localPrefs.setAmbientMix(next)
            if (next.isSilent) {
                audioEngine.stop()
                _audioPreviewPlaying.value = false
            } else if (audioEngine.isPlaying()) {
                audioEngine.updateMixLive(next, ambientVolume.value, customAudioUri.value)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            } else if (autoPlayIfActive) {
                audioEngine.startMix(next, ambientVolume.value, customAudioUri.value)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            }
        }
    }

    fun toggleAmbientLayer(preset: AmbientPreset, autoPlayIfActive: Boolean = true) {
        val next = AmbientMixEngine.toggleLayer(ambientMix.value, preset)
        viewModelScope.launch {
            localPrefs.setAmbientMix(next)
            if (next.isSilent) {
                audioEngine.stop()
                _audioPreviewPlaying.value = false
            } else if (audioEngine.isPlaying()) {
                audioEngine.updateMixLive(next, ambientVolume.value, customAudioUri.value)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            } else if (autoPlayIfActive) {
                audioEngine.startMix(next, ambientVolume.value, customAudioUri.value)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            }
        }
    }

    fun clearAmbientMix() {
        viewModelScope.launch {
            localPrefs.setAmbientMix(AmbientMixState())
            audioEngine.stop()
            _audioPreviewPlaying.value = false
        }
    }

    fun setAmbientVolume(volume: Int) {
        viewModelScope.launch {
            localPrefs.setAmbientVolume(volume)
            audioEngine.setVolume(volume)
        }
    }

    fun setCompletionChimeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setCompletionChimeEnabled(enabled)
        }
    }

    fun setUiSoundsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setUiSoundsEnabled(enabled)
        }
    }

    fun setUiSoundsVolume(volume: Int) {
        val clamped = volume.coerceIn(
            RitualSoundPack.MIN_UI_VOLUME_PERCENT,
            RitualSoundPack.MAX_UI_VOLUME_PERCENT
        )
        viewModelScope.launch {
            localPrefs.setUiSoundsVolume(clamped)
        }
    }

    fun playRitualCue(cue: RitualSoundCue, respectRingerMode: Boolean = true) {
        if (!uiSoundsEnabled.value) return
        audioEngine.playCue(
            cue = cue,
            volumePercent = uiSoundsVolume.value,
            respectRingerMode = respectRingerMode
        )
    }

    fun previewRitualPack() {
        val vol = uiSoundsVolume.value
        viewModelScope.launch {
            audioEngine.playCue(
                cue = RitualSoundCue.FOCUS_START,
                volumePercent = vol,
                respectRingerMode = false
            )
            delay(520L)
            audioEngine.playCue(
                cue = RitualSoundCue.MILESTONE_BLOOM,
                volumePercent = vol,
                respectRingerMode = false
            )
        }
    }

    fun playCompletionForMinutes(minutesFocused: Int) {
        if (!completionChimeEnabled.value) return
        if (GamificationEngine.qualifiesForRewards(minutesFocused)) {
            audioEngine.playCue(
                cue = RitualSoundCue.QUALIFYING_COMPLETE,
                volumePercent = ambientVolume.value.coerceAtLeast(60),
                respectRingerMode = true
            )
        } else if (uiSoundsEnabled.value) {
            audioEngine.playCue(
                cue = RitualSoundCue.WARMUP_COMPLETE,
                volumePercent = uiSoundsVolume.value,
                respectRingerMode = true
            )
        }
    }

    fun playCompletionChime() {
        if (completionChimeEnabled.value) {
            audioEngine.playCompletionChime(ambientVolume.value.coerceAtLeast(60), respectRingerMode = true)
        }
    }

    fun previewCompletionChime() {
        audioEngine.playCompletionChime(ambientVolume.value.coerceAtLeast(65), respectRingerMode = false)
    }

    fun setCustomAudioUri(uri: String) {
        viewModelScope.launch {
            localPrefs.setCustomAudioUri(uri)
            val next = AmbientMixEngine.setLayerVolume(ambientMix.value, AmbientPreset.CUSTOM, 60)
            localPrefs.setAmbientMix(next)
            if (_audioPreviewPlaying.value || audioEngine.isPlaying()) {
                audioEngine.startMix(next, ambientVolume.value, uri)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            }
            _statusBanner.value = "Custom focus audio added to mix"
        }
    }

    fun toggleAudioPlayback(preset: AmbientPreset = ambientPreset.value) {
        if (audioEngine.isPlaying()) {
            audioEngine.stop()
            _audioPreviewPlaying.value = false
        } else {
            val activeMix = ambientMix.value.let { mix ->
                if (mix.isSilent && preset != AmbientPreset.SILENT) AmbientMixEngine.fromSinglePreset(preset)
                else mix
            }
            if (!activeMix.isSilent) {
                audioEngine.startMix(activeMix, ambientVolume.value, customAudioUri.value)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            }
        }
    }

    fun ensureAudioForFocus(running: Boolean) {
        if (!running) {
            audioEngine.stop()
            _audioPreviewPlaying.value = false
        } else {
            val mix = ambientMix.value
            if (!mix.isSilent && !audioEngine.isPlaying()) {
                audioEngine.startMix(mix, ambientVolume.value, customAudioUri.value)
                _audioPreviewPlaying.value = audioEngine.isPlaying()
            }
        }
    }

    // --- Shorts / Reels Opt-In Guard ---

    fun setShortsGuardEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled) localPrefs.setShortsGuardDisclosed(true)
            localPrefs.setShortsGuardEnabled(enabled)
            val nextSet = if (enabled) setOf(FeedGuardTarget.YOUTUBE_SHORTS, FeedGuardTarget.INSTAGRAM_REELS) else emptySet()
            StrictLockBridge.updateLock(
                active = StrictLockBridge.state.value.active,
                blockedPackages = StrictLockBridge.state.value.blockedPackages,
                shortsGuardEnabled = enabled,
                enabledFeedGuards = nextSet,
                feedGuardDisclosureAccepted = if (enabled) true else shortsGuardDisclosed.value
            )
            _statusBanner.value = if (enabled) "Shorts/Reels guard enabled (best-effort)" else "Shorts/Reels guard paused"
        }
    }

    fun setFeedGuardTarget(target: FeedGuardTarget, enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setFeedGuardTarget(target, enabled)
            val updated = enabledFeedGuards.value.toMutableSet().apply {
                if (enabled) add(target) else remove(target)
            }
            StrictLockBridge.updateLock(
                active = StrictLockBridge.state.value.active,
                blockedPackages = StrictLockBridge.state.value.blockedPackages,
                shortsGuardEnabled = updated.isNotEmpty(),
                enabledFeedGuards = updated,
                feedGuardDisclosureAccepted = shortsGuardDisclosed.value
            )
            _statusBanner.value = if (enabled) "${target.label} guard enabled" else "${target.label} guard turned off"
        }
    }

    fun acceptFeedGuardDisclosure() {
        viewModelScope.launch {
            localPrefs.setShortsGuardDisclosed(true)
            localPrefs.setAccessibilityDisclosed(true)
            StrictLockBridge.updateLock(
                active = StrictLockBridge.state.value.active,
                blockedPackages = StrictLockBridge.state.value.blockedPackages,
                feedGuardDisclosureAccepted = true
            )
        }
    }

    fun setStrictBlockMultiWindow(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setStrictBlockMultiWindow(enabled)
            StrictLockBridge.updateLock(
                active = StrictLockBridge.state.value.active,
                blockedPackages = StrictLockBridge.state.value.blockedPackages,
                strictBlockMultiWindow = enabled
            )
        }
    }

    fun markOemGuideCompleted() {
        viewModelScope.launch {
            localPrefs.setOemGuideCompleted(true)
            _statusBanner.value = "Reliability checkup saved"
        }
    }

    // --- Schedules ---

    fun addSchedule(
        title: String,
        type: ScheduleType,
        subjectName: String,
        daysOfWeek: List<Int>,
        startMinutes: Int,
        durationMinutes: Int,
        mode: DisciplineMode
    ) {
        viewModelScope.launch {
            parityRepo.addSchedule(title, type, subjectName, "", daysOfWeek, startMinutes, durationMinutes, mode)
                .onSuccess { _statusBanner.value = "${type.label} saved" }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not save schedule.") }
        }
    }

    fun toggleSchedule(schedule: StudySchedule) {
        viewModelScope.launch {
            parityRepo.toggleScheduleEnabled(schedule.id, !schedule.enabled)
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not update schedule.") }
        }
    }

    fun deleteSchedule(id: String) {
        viewModelScope.launch { parityRepo.deleteSchedule(id) }
    }

    // --- App Blocklists & Events ---

    fun addAppBlocklist(
        name: String,
        category: BlockCategory,
        packages: List<String>,
        dailyLimitMinutes: Int,
        cooldownSeconds: Int,
        strictLockEnabled: Boolean
    ) {
        viewModelScope.launch {
            parityRepo.addAppBlocklist(name, category, packages, dailyLimitMinutes, cooldownSeconds, strictLockEnabled)
                .onSuccess { _statusBanner.value = "Blocklist created" }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not create blocklist.") }
        }
    }

    fun toggleAppBlocklist(list: AppBlocklist) {
        viewModelScope.launch {
            parityRepo.updateAppBlocklist(list, !list.active, list.dailyLimitMinutes, list.packageNames)
        }
    }

    fun updateAppBlocklistDetails(list: AppBlocklist, dailyLimitMinutes: Long, packages: List<String>) {
        viewModelScope.launch {
            parityRepo.updateAppBlocklist(list, list.active, dailyLimitMinutes, packages)
                .onSuccess { _statusBanner.value = "${list.name} updated" }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not update blocklist.") }
        }
    }

    fun deleteAppBlocklist(id: String) {
        viewModelScope.launch { parityRepo.deleteAppBlocklist(id) }
    }

    fun logBlockingEvent(blocklistName: String, targetLabel: String, type: BlockingEventType, exceptionMinutes: Int? = null) {
        viewModelScope.launch {
            parityRepo.logBlockingEvent(blocklistName, targetLabel, type, exceptionMinutes)
        }
    }

    // --- Website Blocklists ---

    fun addWebsiteList(
        name: String,
        mode: WebListMode,
        category: WebCategory,
        domainsRaw: String,
        keywordsRaw: String
    ) {
        val domains = domainsRaw.split(',', '\n', ';').map { DisciplineRuleEngine.normalizeDomain(it) }.filter { it.isNotBlank() }
        val keywords = keywordsRaw.split(',', '\n').map { it.trim() }.filter { it.isNotBlank() }
        if (domains.isEmpty() && keywords.isEmpty()) {
            _statusBanner.value = "Enter at least one valid domain or keyword."
            return
        }
        viewModelScope.launch {
            parityRepo.addWebsiteBlocklist(name, mode, category, domains, keywords)
                .onSuccess { _statusBanner.value = "${mode.label} saved" }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not save website list.") }
        }
    }

    fun toggleWebsiteList(list: WebsiteBlocklist) {
        viewModelScope.launch { parityRepo.toggleWebsiteBlocklist(list.id, !list.active) }
    }

    fun deleteWebsiteList(id: String) {
        viewModelScope.launch { parityRepo.deleteWebsiteBlocklist(id) }
    }

    // --- YouTube Study Mode Allowlist ---

    fun addYouTubeEntry(rawUrlOrId: String, title: String, channelTitle: String, subjectName: String) {
        val parsed = DisciplineRuleEngine.parseYouTubeInput(rawUrlOrId)
        if (parsed == null) {
            _statusBanner.value = "Paste a valid YouTube video, playlist, or channel URL/ID."
            return
        }
        viewModelScope.launch {
            parityRepo.addYouTubeAllowlistEntry(
                entryType = parsed.entryType,
                externalId = parsed.externalId,
                title = title.ifBlank { parsed.defaultTitle },
                channelTitle = channelTitle,
                subjectName = subjectName
            ).onSuccess {
                _statusBanner.value = "Added to YouTube Study Mode"
            }.onFailure {
                _statusBanner.value = friendlyFirestoreMessage(it, "Could not add YouTube entry.")
            }
        }
    }

    fun toggleYouTubeEntry(entry: YouTubeAllowlistEntry) {
        viewModelScope.launch { parityRepo.toggleYouTubeEntry(entry.id, !entry.enabled) }
    }

    fun deleteYouTubeEntry(id: String) {
        viewModelScope.launch { parityRepo.deleteYouTubeEntry(id) }
    }

    // --- Multiplayer Focus Rooms & Leaderboards ---

    fun openRoom(room: FocusRoom) {
        _selectedRoom.value = room
        participantJob?.cancel()
        participantJob = viewModelScope.launch {
            parityRepo.observeRoomParticipants(room.id)
                .catch { emit(emptyList()) }
                .collect { _roomParticipants.value = it }
        }
        wavesJob?.cancel()
        wavesJob = viewModelScope.launch {
            parityRepo.observeRoomWaves(room.id)
                .catch { emit(emptyList()) }
                .collect { _roomWaves.value = it }
        }
    }

    fun closeRoom() {
        _selectedRoom.value = null
        participantJob?.cancel()
        wavesJob?.cancel()
        _roomParticipants.value = emptyList()
        _roomWaves.value = emptyList()
    }

    fun createRoom(
        hostName: String,
        photoUrl: String?,
        title: String,
        description: String,
        visibility: RoomVisibility,
        examTag: String,
        targetMinutes: Int,
        groupGoalMinutes: Int,
        maxMembers: Int
    ) {
        viewModelScope.launch {
            parityRepo.createFocusRoom(
                hostName, photoUrl, title, description, visibility, examTag, targetMinutes, groupGoalMinutes, maxMembers
            ).onSuccess { room ->
                _statusBanner.value = "Room created · Code ${room.inviteCode}"
                openRoom(room)
            }.onFailure {
                _statusBanner.value = friendlyFirestoreMessage(it, "Could not create room.")
            }
        }
    }

    fun joinRoom(room: FocusRoom, displayName: String, photoUrl: String?) {
        viewModelScope.launch {
            parityRepo.joinPublicRoom(room, displayName, photoUrl)
                .onSuccess {
                    _statusBanner.value = "Joined ${room.title}"
                    openRoom(room)
                }
                .onFailure {
                    _statusBanner.value = friendlyFirestoreMessage(it, "Could not join room.")
                }
        }
    }

    fun joinByInviteCode(code: String, displayName: String, photoUrl: String?) {
        val clean = code.trim().uppercase()
        val match = (publicRooms.value + myRooms.value).firstOrNull { it.inviteCode.equals(clean, ignoreCase = true) }
        if (match == null) {
            _statusBanner.value = "No active public or joined room matches code $clean."
            return
        }
        joinRoom(match, displayName, photoUrl)
    }

    fun leaveRoom(room: FocusRoom) {
        viewModelScope.launch {
            parityRepo.leaveRoom(room)
                .onSuccess {
                    closeRoom()
                    _statusBanner.value = "Left ${room.title}"
                }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not leave room.") }
        }
    }

    fun startRoomCountdown(room: FocusRoom, minutes: Int, displayName: String, photoUrl: String?) {
        viewModelScope.launch {
            parityRepo.startRoomSession(room.id, minutes)
                .onSuccess { endsAt ->
                    _selectedRoom.value = room.copy(status = "FOCUSING", sessionEndsAtEpochMs = endsAt, targetMinutes = minutes.toLong())
                    parityRepo.updateParticipantStatus(room.id, displayName, photoUrl, "HOST", ParticipantFocusStatus.FOCUSING, 0)
                    _statusBanner.value = "Shared ${minutes}m countdown started!"
                }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not start room timer.") }
        }
    }

    fun reportParticipant(roomId: String, reportedUid: String, reason: String) {
        viewModelScope.launch {
            parityRepo.reportRoomUser(roomId, reportedUid, reason, "")
                .onSuccess { _statusBanner.value = "Report submitted for review. Thank you for keeping Cadence calm." }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not submit report.") }
        }
    }

    fun sendRoomWave(roomId: String, senderName: String, toUid: String, targetName: String) {
        viewModelScope.launch {
            parityRepo.sendRoomWave(roomId, senderName, toUid)
                .onSuccess { _statusBanner.value = "Sent a quiet wave to ${targetName.substringBefore(' ')}" }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not send wave.") }
        }
    }

    // --- Shared Duo Streaks ---

    fun createDuoStreak(hostName: String, photoUrl: String?) {
        viewModelScope.launch {
            parityRepo.createDuoPair(hostName, photoUrl)
                .onSuccess { pair -> _statusBanner.value = "Duo invite ready · Code ${pair.inviteCode}" }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not create Duo invite.") }
        }
    }

    fun joinDuoStreak(rawCode: String, guestName: String, photoUrl: String?) {
        val code = DuoStreakEngine.normalizeDuoCode(rawCode)
        if (!DuoStreakEngine.isValidDuoCode(code)) {
            _statusBanner.value = "Enter a 6-character invite code."
            return
        }
        viewModelScope.launch {
            parityRepo.joinDuoByCode(code, guestName, photoUrl)
                .onSuccess { pair ->
                    val partner = pair.hostName.substringBefore(' ').ifBlank { "your partner" }
                    _statusBanner.value = "Paired with $partner · both focus 15m daily!"
                }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not join Duo code.") }
        }
    }

    fun sendDuoWave(pair: DuoPair, senderName: String, currentUid: String) {
        val now = System.currentTimeMillis()
        val lastSent = if (pair.lastWaveByUid == currentUid) pair.lastWaveAtEpochMs else 0L
        if (!DuoStreakEngine.canSendWave(lastSent, now)) {
            _statusBanner.value = "Wave sent moments ago — give it a quiet beat."
            return
        }
        viewModelScope.launch {
            parityRepo.sendDuoWave(pair, senderName)
                .onSuccess {
                    val partner = (if (pair.hostUid == currentUid) pair.guestName else pair.hostName)
                        .substringBefore(' ').ifBlank { "your partner" }
                    _statusBanner.value = "Quiet wave sent to $partner"
                }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not send wave.") }
        }
    }

    fun syncDuoPresence(
        pair: DuoPair?,
        running: Boolean,
        paused: Boolean,
        phase: String,
        endEpochMs: Long
    ) {
        val active = pair ?: return
        val status = when {
            !running -> ParticipantFocusStatus.READY
            paused -> ParticipantFocusStatus.BREAK
            phase == "FOCUS" -> ParticipantFocusStatus.FOCUSING
            else -> ParticipantFocusStatus.BREAK
        }
        viewModelScope.launch {
            parityRepo.updateDuoPresence(active, status, if (running && !paused) endEpochMs else 0L)
        }
    }

    fun leaveDuoStreak(pair: DuoPair) {
        viewModelScope.launch {
            parityRepo.leaveDuoPair(pair)
                .onSuccess { _statusBanner.value = "Left Duo Streak" }
                .onFailure { _statusBanner.value = friendlyFirestoreMessage(it, "Could not leave Duo Streak.") }
        }
    }

    fun recordSessionToSocial(
        displayName: String,
        photoUrl: String?,
        minutesFocused: Int,
        streakDays: Int,
        examTag: String,
        activeRoom: FocusRoom?,
        activeDuoPair: DuoPair? = null
    ) {
        if (!GamificationEngine.qualifiesForRewards(minutesFocused)) return
        viewModelScope.launch {
            parityRepo.recordLeaderboardSession(displayName, photoUrl, minutesFocused, streakDays, examTag)
            if (activeRoom != null) {
                parityRepo.contributeRoomMinutes(activeRoom.id, activeRoom.totalFocusedMinutes, minutesFocused)
            }
            if (activeDuoPair != null) {
                parityRepo.contributeDuoMinutes(activeDuoPair, minutesFocused)
                    .onSuccess { justCompleted ->
                        if (justCompleted) {
                            _statusBanner.value = "Duo Streak grew! Both hit 15m today."
                        }
                    }
            }
        }
    }

    // --- Read-Only Device Calendar Sync & Focus-Block Auto-Shield ---

    fun refreshCalendarSync() {
        viewModelScope.launch {
            val hasPerm = CalendarSyncHelper.hasReadCalendarPermission(applicationContext)
            val syncEnabled = localPrefs.calendarSyncEnabledFlow.first()
            val autoShieldEnabled = localPrefs.calendarAutoShieldEnabledFlow.first()
            val keywordsCsv = localPrefs.calendarKeywordsFlow.first()

            if (!hasPerm || !syncEnabled) {
                CalendarBlockScheduler.cancelReminder(applicationContext)
                _calendarSyncState.value = CalendarSyncSnapshot(
                    permissionGranted = hasPerm,
                    syncEnabled = syncEnabled,
                    autoShieldEnabled = autoShieldEnabled,
                    keywordsCsv = keywordsCsv,
                    matchedBlocks = emptyList(),
                    isLoading = false
                )
                return@launch
            }

            _calendarSyncState.value = _calendarSyncState.value.copy(
                permissionGranted = true,
                syncEnabled = true,
                autoShieldEnabled = autoShieldEnabled,
                keywordsCsv = keywordsCsv,
                isLoading = true
            )

            val now = System.currentTimeMillis()
            val events = CalendarSyncHelper.loadUpcomingEvents(applicationContext, nowEpochMs = now)
            val matched = CalendarFocusEngine.matchFocusBlocks(
                events = events,
                keywords = CalendarFocusEngine.parseKeywords(keywordsCsv),
                nowEpochMs = now
            )

            if (autoShieldEnabled) {
                CalendarBlockScheduler.scheduleNextBlockReminder(
                    applicationContext,
                    CalendarFocusEngine.nextReminderBlock(matched, now)
                )
            } else {
                CalendarBlockScheduler.cancelReminder(applicationContext)
            }

            _calendarSyncState.value = CalendarSyncSnapshot(
                permissionGranted = true,
                syncEnabled = true,
                autoShieldEnabled = autoShieldEnabled,
                keywordsCsv = keywordsCsv,
                matchedBlocks = matched,
                isLoading = false,
                lastSyncedEpochMs = now
            )
        }
    }

    fun setCalendarSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setCalendarSyncEnabled(enabled)
            if (enabled) {
                _statusBanner.value = "Calendar Sync enabled"
            } else {
                CalendarBlockScheduler.cancelReminder(applicationContext)
                _statusBanner.value = "Calendar Sync paused"
            }
            refreshCalendarSync()
        }
    }

    fun setCalendarAutoShieldEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localPrefs.setCalendarAutoShieldEnabled(enabled)
            if (!enabled) CalendarBlockScheduler.cancelReminder(applicationContext)
            refreshCalendarSync()
            _statusBanner.value = if (enabled) "Calendar Auto-Shield reminders on" else "Calendar Auto-Shield paused"
        }
    }

    fun setCalendarKeywords(rawCsv: String) {
        viewModelScope.launch {
            localPrefs.setCalendarKeywords(rawCsv)
            refreshCalendarSync()
            _statusBanner.value = "Focus keywords updated"
        }
    }

    override fun onCleared() {
        participantJob?.cancel()
        wavesJob?.cancel()
        audioEngine.stop()
        super.onCleared()
    }
}
