package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AlertActionType
import com.example.domain.AlertRecord
import com.example.domain.DesiredOutcome
import com.example.domain.DistractionLeak
import com.example.domain.FocusArchetype
import com.example.domain.HardestWindow
import com.example.domain.NotificationCategory
import com.example.domain.NotificationPolicyEngine
import com.example.domain.NotificationPreferences
import com.example.domain.OnboardingInsightRecord
import com.example.domain.ReminderKind
import com.example.domain.ScheduledReminderTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.cadenceDataStore: DataStore<Preferences> by preferencesDataStore(name = "cadence_prefs")

data class LocalFocusTimerState(
    val running: Boolean = false,
    val paused: Boolean = false,
    val phase: String = "FOCUS", // FOCUS, SHORT_BREAK, LONG_BREAK
    val timerMode: String = FocusTimerMode.COUNTDOWN.name, // COUNTDOWN, POMODORO, STOPWATCH
    val endEpochMs: Long = 0L,
    val remainingMsWhenPaused: Long = 0L,
    val elapsedMsWhenPaused: Long = 0L,
    val plannedMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val totalCycles: Int = 4,
    val currentCycle: Int = 1,
    val subjectId: String = "",
    val subjectName: String = "Study",
    val taskId: String = "",
    val taskTitle: String = "",
    val roomId: String = "",
    val disciplineMode: String = DisciplineMode.MANUAL.name,
    val ambientPreset: String = AmbientPreset.SILENT.name,
    val startedEpochMs: Long = 0L,
    val distractionAttempts: Int = 0,
    val strictCommitted: Boolean = false,
    val stopwatchLaps: List<FocusLap> = emptyList(),
    val zeroRiskMode: Boolean = false
)

data class PendingOnboardingDraft(
    val hasPendingDraft: Boolean = false,
    val displayName: String = "",
    val reportedDailyScreenHours: Float = 4.5f,
    val dailyReclaimGoalHours: Float = 2.0f,
    val biggestLeak: DistractionLeak = DistractionLeak.SHORT_VIDEO,
    val hardestWindow: HardestWindow = HardestWindow.EVENING,
    val desiredOutcome: DesiredOutcome = DesiredOutcome.CALM_CONTROL,
    val archetype: FocusArchetype = FocusArchetype.REEL_DRIFTER,
    val packedDistractions: Set<String> = emptySet(),
    val dailyGoalMinutes: Int = 120,
    val weeklyGoalMinutes: Int = 600,
    val screenTimeGoalMinutes: Int = 180,
    val wakeUpMinutes: Int = 450,
    val focusStartHour: Int = 9,
    val focusEndHour: Int = 18,
    val pledgeSignedAtEpochMs: Long = 0L
)

class LocalPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val THEME_ID = stringPreferencesKey("theme_id")
        val TIMER_STYLE = stringPreferencesKey("timer_style")
        val AMBIENT_SCENE = stringPreferencesKey("ambient_scene")
        val PICKER_STYLE = stringPreferencesKey("picker_style")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val STOPWATCH_TENTHS = booleanPreferencesKey("stopwatch_tenths")
        val AMBIENT_PRESET = stringPreferencesKey("ambient_preset")
        val AMBIENT_MIX_CSV = stringPreferencesKey("ambient_mix_csv")
        val AMBIENT_VOLUME = intPreferencesKey("ambient_volume")
        val COMPLETION_CHIME_ENABLED = booleanPreferencesKey("completion_chime_enabled")
        val UI_SOUNDS_ENABLED = booleanPreferencesKey("ui_sounds_enabled")
        val UI_SOUNDS_VOLUME = intPreferencesKey("ui_sounds_volume")
        val CUSTOM_AUDIO_URI = stringPreferencesKey("custom_audio_uri")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val BLOCKED_PACKAGES = stringSetPreferencesKey("blocked_packages")
        val BLOCK_APPS_DURING_FOCUS = booleanPreferencesKey("block_apps_during_focus")
        val DAILY_DISTRACTION_LIMIT_MIN = intPreferencesKey("daily_distraction_limit_min")
        val DAILY_SCREEN_TIME_GOAL_MIN = intPreferencesKey("daily_screen_time_goal_min")
        val ACCESSIBILITY_DISCLOSED = booleanPreferencesKey("accessibility_disclosed")
        val SHORTS_GUARD_DISCLOSED = booleanPreferencesKey("shorts_guard_disclosed")
        val SHORTS_GUARD_ENABLED = booleanPreferencesKey("shorts_guard_enabled")
        val FEED_GUARD_YT_SHORTS = booleanPreferencesKey("feed_guard_yt_shorts")
        val FEED_GUARD_IG_REELS = booleanPreferencesKey("feed_guard_ig_reels")
        val FEED_GUARD_FB_REELS = booleanPreferencesKey("feed_guard_fb_reels")
        val FEED_GUARD_SNAP_SPOTLIGHT = booleanPreferencesKey("feed_guard_snap_spotlight")
        val STRICT_BLOCK_MULTI_WINDOW = booleanPreferencesKey("strict_block_multi_window")
        val OEM_GUIDE_COMPLETED = booleanPreferencesKey("oem_guide_completed")
        val USAGE_DISCLOSED = booleanPreferencesKey("usage_disclosed")
        val TIMER_RUNNING = booleanPreferencesKey("timer_running")
        val TIMER_PAUSED = booleanPreferencesKey("timer_paused")
        val TIMER_PHASE = stringPreferencesKey("timer_phase")
        val TIMER_KIND = stringPreferencesKey("timer_kind")
        val TIMER_END_EPOCH = longPreferencesKey("timer_end_epoch")
        val TIMER_PAUSED_REMAINING = longPreferencesKey("timer_paused_remaining")
        val TIMER_PAUSED_ELAPSED = longPreferencesKey("timer_paused_elapsed")
        val TIMER_PLANNED_MIN = intPreferencesKey("timer_planned_min")
        val TIMER_BREAK_MIN = intPreferencesKey("timer_break_min")
        val TIMER_LONG_BREAK_MIN = intPreferencesKey("timer_long_break_min")
        val TIMER_TOTAL_CYCLES = intPreferencesKey("timer_total_cycles")
        val TIMER_CURRENT_CYCLE = intPreferencesKey("timer_current_cycle")
        val TIMER_SUBJECT_ID = stringPreferencesKey("timer_subject_id")
        val TIMER_SUBJECT_NAME = stringPreferencesKey("timer_subject_name")
        val TIMER_TASK_ID = stringPreferencesKey("timer_task_id")
        val TIMER_TASK_TITLE = stringPreferencesKey("timer_task_title")
        val TIMER_ROOM_ID = stringPreferencesKey("timer_room_id")
        val TIMER_MODE = stringPreferencesKey("timer_mode")
        val TIMER_AMBIENT = stringPreferencesKey("timer_ambient")
        val TIMER_STARTED_EPOCH = longPreferencesKey("timer_started_epoch")
        val TIMER_DISTRACTIONS = intPreferencesKey("timer_distractions")
        val TIMER_STRICT_COMMITTED = booleanPreferencesKey("timer_strict_committed")
        val TIMER_LAPS_JSON = stringPreferencesKey("timer_laps_json")
        val EMERGENCY_PAUSE_UNTIL = longPreferencesKey("emergency_pause_until")
        val TUTORIAL_COMPLETE = booleanPreferencesKey("tutorial_complete")
        val CUSTOM_ACTIVITIES = stringSetPreferencesKey("custom_activities")
        val INSIGHT_SCREEN_HOURS = stringPreferencesKey("insight_screen_hours")
        val INSIGHT_RECLAIM_HOURS = stringPreferencesKey("insight_reclaim_hours")
        val INSIGHT_LEAK = stringPreferencesKey("insight_leak")
        val INSIGHT_WINDOW = stringPreferencesKey("insight_window")
        val INSIGHT_OUTCOME = stringPreferencesKey("insight_outcome")
        val INSIGHT_ARCHETYPE = stringPreferencesKey("insight_archetype")
        val INSIGHT_PLEDGE_EPOCH = longPreferencesKey("insight_pledge_epoch")
        val DRAFT_PENDING = booleanPreferencesKey("onboarding_draft_pending")
        val DRAFT_NAME = stringPreferencesKey("onboarding_draft_name")
        val DRAFT_DAILY_GOAL_MIN = intPreferencesKey("onboarding_draft_daily_goal_min")
        val DRAFT_WEEKLY_GOAL_MIN = intPreferencesKey("onboarding_draft_weekly_goal_min")
        val DRAFT_SCREEN_GOAL_MIN = intPreferencesKey("onboarding_draft_screen_goal_min")
        val DRAFT_WAKE_UP_MIN = intPreferencesKey("onboarding_draft_wake_up_min")
        val DRAFT_START_HOUR = intPreferencesKey("onboarding_draft_start_hour")
        val DRAFT_END_HOUR = intPreferencesKey("onboarding_draft_end_hour")
        val DRAFT_PACKED_DISTRACTIONS = stringSetPreferencesKey("onboarding_draft_packed_distractions")
        val KORA_BRIEFING_JSON = stringPreferencesKey("kora_weekly_briefing_json")
        val TIMER_ZERO_RISK = booleanPreferencesKey("timer_zero_risk")
        val WILLPOWER_NUDGE_ENABLED = booleanPreferencesKey("willpower_nudge_enabled")
        val WILLPOWER_AUTO_WINDOW = booleanPreferencesKey("willpower_auto_window")
        val WILLPOWER_CUSTOM_HOUR = intPreferencesKey("willpower_custom_hour")
        val ZERO_RISK_DEFAULT_ENABLED = booleanPreferencesKey("zero_risk_default_enabled")
        val LAST_WILLPOWER_NUDGE_DATE = stringPreferencesKey("last_willpower_nudge_date")
        val DETECTED_DIP_HOUR = intPreferencesKey("detected_dip_hour")
        val LAST_COMPLETED_FOCUS_EPOCH = longPreferencesKey("last_completed_focus_epoch")
        val CALENDAR_SYNC_ENABLED = booleanPreferencesKey("calendar_sync_enabled")
        val CALENDAR_AUTO_SHIELD_ENABLED = booleanPreferencesKey("calendar_auto_shield_enabled")
        val CALENDAR_KEYWORDS_CSV = stringPreferencesKey("calendar_keywords_csv")
        val CELEBRATED_MILESTONE_IDS = stringSetPreferencesKey("celebrated_milestone_ids")
        val MILESTONES_SEEDED = booleanPreferencesKey("milestones_seeded")
        val LAST_UPDATE_CHECK_EPOCH = longPreferencesKey("last_update_check_epoch")
        val DISMISSED_UPDATE_VERSION = stringPreferencesKey("dismissed_update_version")
        val NOTIF_MASTER_ENABLED = booleanPreferencesKey("notif_master_enabled")
        val NOTIF_FOCUS_ENABLED = booleanPreferencesKey("notif_focus_enabled")
        val NOTIF_TASKS_ENABLED = booleanPreferencesKey("notif_tasks_enabled")
        val NOTIF_STREAK_ENABLED = booleanPreferencesKey("notif_streak_enabled")
        val NOTIF_SHIELD_ENABLED = booleanPreferencesKey("notif_shield_enabled")
        val NOTIF_QUIET_ENABLED = booleanPreferencesKey("notif_quiet_enabled")
        val NOTIF_QUIET_START_MIN = intPreferencesKey("notif_quiet_start_min")
        val NOTIF_QUIET_END_MIN = intPreferencesKey("notif_quiet_end_min")
        val NOTIF_DAILY_CAP = intPreferencesKey("notif_daily_cap")
        val NOTIF_SENT_TODAY_COUNT = intPreferencesKey("notif_sent_today_count")
        val NOTIF_SENT_TODAY_DATE = stringPreferencesKey("notif_sent_today_date")
        val NOTIF_DEDUP_KEYS = stringSetPreferencesKey("notif_dedup_keys")
        val NOTIF_LAST_STREAK_DATE = stringPreferencesKey("notif_last_streak_date")
        val NOTIF_ALERT_HISTORY_JSON = stringPreferencesKey("notif_alert_history_json")
        val NOTIF_NEXT_REMINDER_JSON = stringPreferencesKey("notif_next_reminder_json")
        val NOTIF_CACHED_STREAK_DAYS = intPreferencesKey("notif_cached_streak_days")
        val NOTIF_CACHED_TODAY_MIN = intPreferencesKey("notif_cached_today_min")
        val NOTIF_CACHED_TODAY_KEY = stringPreferencesKey("notif_cached_today_key")
    }

    val darkThemeFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: false
    }

    val celebratedMilestoneIdsFlow: Flow<Set<String>> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.CELEBRATED_MILESTONE_IDS] ?: emptySet()
    }

    val milestonesSeededFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.MILESTONES_SEEDED] ?: false
    }

    val lastUpdateCheckEpochFlow: Flow<Long> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.LAST_UPDATE_CHECK_EPOCH] ?: 0L
    }

    val dismissedUpdateVersionFlow: Flow<String> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.DISMISSED_UPDATE_VERSION].orEmpty()
    }

    val notificationPrefsFlow: Flow<NotificationPreferences> = context.cadenceDataStore.data.map { prefs ->
        NotificationPreferences(
            masterEnabled = prefs[Keys.NOTIF_MASTER_ENABLED] ?: true,
            focusEnabled = prefs[Keys.NOTIF_FOCUS_ENABLED] ?: true,
            tasksSchedulesEnabled = prefs[Keys.NOTIF_TASKS_ENABLED] ?: true,
            streakWillpowerEnabled = prefs[Keys.NOTIF_STREAK_ENABLED] ?: true,
            shieldLimitsEnabled = prefs[Keys.NOTIF_SHIELD_ENABLED] ?: true,
            quietHoursEnabled = prefs[Keys.NOTIF_QUIET_ENABLED] ?: true,
            quietStartMinutes = (prefs[Keys.NOTIF_QUIET_START_MIN] ?: NotificationPolicyEngine.DEFAULT_QUIET_START_MIN).coerceIn(0, 1439),
            quietEndMinutes = (prefs[Keys.NOTIF_QUIET_END_MIN] ?: NotificationPolicyEngine.DEFAULT_QUIET_END_MIN).coerceIn(0, 1439),
            dailyCap = (prefs[Keys.NOTIF_DAILY_CAP] ?: NotificationPolicyEngine.DEFAULT_DAILY_CAP)
                .coerceIn(NotificationPolicyEngine.MIN_DAILY_CAP, NotificationPolicyEngine.MAX_DAILY_CAP),
            sentTodayCount = (prefs[Keys.NOTIF_SENT_TODAY_COUNT] ?: 0).coerceAtLeast(0),
            sentTodayDateKey = prefs[Keys.NOTIF_SENT_TODAY_DATE].orEmpty(),
            dedupKeys = prefs[Keys.NOTIF_DEDUP_KEYS] ?: emptySet(),
            lastStreakCheckDateKey = prefs[Keys.NOTIF_LAST_STREAK_DATE].orEmpty()
        )
    }

    val alertHistoryFlow: Flow<List<AlertRecord>> = context.cadenceDataStore.data.map { prefs ->
        decodeAlerts(prefs[Keys.NOTIF_ALERT_HISTORY_JSON].orEmpty())
    }

    val cachedNextReminderFlow: Flow<ScheduledReminderTarget?> = context.cadenceDataStore.data.map { prefs ->
        decodeReminderTarget(prefs[Keys.NOTIF_NEXT_REMINDER_JSON].orEmpty())
    }

    val cachedStreakSnapshotFlow: Flow<Triple<Int, Int, String>> = context.cadenceDataStore.data.map { prefs ->
        Triple(
            prefs[Keys.NOTIF_CACHED_STREAK_DAYS] ?: 0,
            prefs[Keys.NOTIF_CACHED_TODAY_MIN] ?: 0,
            prefs[Keys.NOTIF_CACHED_TODAY_KEY].orEmpty()
        )
    }

    val themeIdFlow: Flow<CadenceThemeId> = context.cadenceDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_ID]
        if (raw == null) CadenceThemeId.DAYLIGHT_PAPER else CadenceThemeId.safeParse(raw)
    }

    val ambientSceneFlow: Flow<AmbientScene> = context.cadenceDataStore.data.map { prefs ->
        AmbientScene.safeParse(prefs[Keys.AMBIENT_SCENE])
    }

    val pickerStyleFlow: Flow<DurationPickerStyle> = context.cadenceDataStore.data.map { prefs ->
        DurationPickerStyle.safeParse(prefs[Keys.PICKER_STYLE])
    }

    val keepScreenOnFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.KEEP_SCREEN_ON] ?: true
    }

    val stopwatchTenthsFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.STOPWATCH_TENTHS] ?: false
    }

    val tutorialCompleteFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.TUTORIAL_COMPLETE] ?: false
    }

    val customActivitiesFlow: Flow<List<String>> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_ACTIVITIES]?.toList()?.sorted() ?: emptyList()
    }

    val timerStyleFlow: Flow<TimerVisualStyle> = context.cadenceDataStore.data.map { prefs ->
        TimerVisualStyle.safeParse(prefs[Keys.TIMER_STYLE])
    }

    val ambientPresetFlow: Flow<AmbientPreset> = context.cadenceDataStore.data.map { prefs ->
        AmbientPreset.safeParse(prefs[Keys.AMBIENT_PRESET])
    }

    val ambientMixFlow: Flow<com.example.domain.AmbientMixState> = context.cadenceDataStore.data.map { prefs ->
        val fallback = AmbientPreset.safeParse(prefs[Keys.AMBIENT_PRESET])
        com.example.domain.AmbientMixEngine.deserializeMix(prefs[Keys.AMBIENT_MIX_CSV], fallback)
    }

    val ambientVolumeFlow: Flow<Int> = context.cadenceDataStore.data.map { prefs ->
        (prefs[Keys.AMBIENT_VOLUME] ?: 55).coerceIn(5, 100)
    }

    val completionChimeEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.COMPLETION_CHIME_ENABLED] ?: true
    }

    val uiSoundsEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.UI_SOUNDS_ENABLED] ?: true
    }

    val uiSoundsVolumeFlow: Flow<Int> = context.cadenceDataStore.data.map { prefs ->
        (prefs[Keys.UI_SOUNDS_VOLUME] ?: com.example.domain.RitualSoundPack.DEFAULT_UI_VOLUME_PERCENT)
            .coerceIn(
                com.example.domain.RitualSoundPack.MIN_UI_VOLUME_PERCENT,
                com.example.domain.RitualSoundPack.MAX_UI_VOLUME_PERCENT
            )
    }

    val calendarSyncEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.CALENDAR_SYNC_ENABLED] ?: false
    }

    val calendarAutoShieldEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.CALENDAR_AUTO_SHIELD_ENABLED] ?: true
    }

    val calendarKeywordsFlow: Flow<String> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.CALENDAR_KEYWORDS_CSV] ?: com.example.domain.CalendarFocusEngine.DEFAULT_KEYWORDS_CSV
    }

    val customAudioUriFlow: Flow<String> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_AUDIO_URI] ?: ""
    }

    val soundEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.SOUND_ENABLED] ?: true
    }

    val hapticsEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.HAPTICS_ENABLED] ?: true
    }

    val blockedPackagesFlow: Flow<Set<String>> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.BLOCKED_PACKAGES] ?: emptySet()
    }

    val blockAppsDuringFocusFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.BLOCK_APPS_DURING_FOCUS] ?: true
    }

    val distractionLimitMinutesFlow: Flow<Int> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.DAILY_DISTRACTION_LIMIT_MIN] ?: 60
    }

    val screenTimeGoalMinutesFlow: Flow<Int> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.DAILY_SCREEN_TIME_GOAL_MIN] ?: 180
    }

    val accessibilityDisclosedFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.ACCESSIBILITY_DISCLOSED] ?: false
    }

    val shortsGuardDisclosedFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.SHORTS_GUARD_DISCLOSED] ?: false
    }

    val shortsGuardEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.SHORTS_GUARD_ENABLED] ?: false
    }

    val enabledFeedGuardsFlow: Flow<Set<FeedGuardTarget>> = context.cadenceDataStore.data.map { prefs ->
        val legacy = prefs[Keys.SHORTS_GUARD_ENABLED] ?: false
        buildSet {
            if (prefs[Keys.FEED_GUARD_YT_SHORTS] ?: legacy) add(FeedGuardTarget.YOUTUBE_SHORTS)
            if (prefs[Keys.FEED_GUARD_IG_REELS] ?: legacy) add(FeedGuardTarget.INSTAGRAM_REELS)
            if (prefs[Keys.FEED_GUARD_FB_REELS] ?: false) add(FeedGuardTarget.FACEBOOK_REELS)
            if (prefs[Keys.FEED_GUARD_SNAP_SPOTLIGHT] ?: false) add(FeedGuardTarget.SNAPCHAT_SPOTLIGHT)
        }
    }

    val strictBlockMultiWindowFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.STRICT_BLOCK_MULTI_WINDOW] ?: true
    }

    val oemGuideCompletedFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.OEM_GUIDE_COMPLETED] ?: false
    }

    val usageDisclosedFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.USAGE_DISCLOSED] ?: false
    }

    val emergencyPauseUntilFlow: Flow<Long> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.EMERGENCY_PAUSE_UNTIL] ?: 0L
    }

    val onboardingInsightFlow: Flow<OnboardingInsightRecord> = context.cadenceDataStore.data.map { prefs ->
        OnboardingInsightRecord(
            reportedDailyScreenHours = prefs[Keys.INSIGHT_SCREEN_HOURS]?.toFloatOrNull() ?: 4.5f,
            dailyReclaimGoalHours = prefs[Keys.INSIGHT_RECLAIM_HOURS]?.toFloatOrNull() ?: 2.0f,
            biggestLeak = DistractionLeak.safeParse(prefs[Keys.INSIGHT_LEAK]),
            hardestWindow = HardestWindow.safeParse(prefs[Keys.INSIGHT_WINDOW]),
            desiredOutcome = DesiredOutcome.safeParse(prefs[Keys.INSIGHT_OUTCOME]),
            archetype = FocusArchetype.safeParse(prefs[Keys.INSIGHT_ARCHETYPE]),
            pledgeSignedAtEpochMs = prefs[Keys.INSIGHT_PLEDGE_EPOCH] ?: 0L
        )
    }

    val pendingOnboardingDraftFlow: Flow<PendingOnboardingDraft> = context.cadenceDataStore.data.map { prefs ->
        PendingOnboardingDraft(
            hasPendingDraft = prefs[Keys.DRAFT_PENDING] ?: false,
            displayName = prefs[Keys.DRAFT_NAME].orEmpty(),
            reportedDailyScreenHours = prefs[Keys.INSIGHT_SCREEN_HOURS]?.toFloatOrNull() ?: 4.5f,
            dailyReclaimGoalHours = prefs[Keys.INSIGHT_RECLAIM_HOURS]?.toFloatOrNull() ?: 2.0f,
            biggestLeak = DistractionLeak.safeParse(prefs[Keys.INSIGHT_LEAK]),
            hardestWindow = HardestWindow.safeParse(prefs[Keys.INSIGHT_WINDOW]),
            desiredOutcome = DesiredOutcome.safeParse(prefs[Keys.INSIGHT_OUTCOME]),
            archetype = FocusArchetype.safeParse(prefs[Keys.INSIGHT_ARCHETYPE]),
            packedDistractions = prefs[Keys.DRAFT_PACKED_DISTRACTIONS] ?: emptySet(),
            dailyGoalMinutes = (prefs[Keys.DRAFT_DAILY_GOAL_MIN] ?: 120).coerceIn(15, 480),
            weeklyGoalMinutes = (prefs[Keys.DRAFT_WEEKLY_GOAL_MIN] ?: 600).coerceIn(60, 4200),
            screenTimeGoalMinutes = (prefs[Keys.DRAFT_SCREEN_GOAL_MIN] ?: 180).coerceIn(30, 600),
            wakeUpMinutes = prefs[Keys.DRAFT_WAKE_UP_MIN] ?: 450,
            focusStartHour = prefs[Keys.DRAFT_START_HOUR] ?: 9,
            focusEndHour = prefs[Keys.DRAFT_END_HOUR] ?: 18,
            pledgeSignedAtEpochMs = prefs[Keys.INSIGHT_PLEDGE_EPOCH] ?: 0L
        )
    }

    val cachedBriefingJsonFlow: Flow<String> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.KORA_BRIEFING_JSON].orEmpty()
    }

    val willpowerNudgeEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.WILLPOWER_NUDGE_ENABLED] ?: true
    }

    val willpowerUseAutoWindowFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.WILLPOWER_AUTO_WINDOW] ?: true
    }

    val willpowerCustomHourFlow: Flow<Int> = context.cadenceDataStore.data.map { prefs ->
        (prefs[Keys.WILLPOWER_CUSTOM_HOUR] ?: 16).coerceIn(0, 23)
    }

    val zeroRiskDefaultEnabledFlow: Flow<Boolean> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.ZERO_RISK_DEFAULT_ENABLED] ?: false
    }

    val lastWillpowerNudgeDateFlow: Flow<String> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.LAST_WILLPOWER_NUDGE_DATE].orEmpty()
    }

    val detectedDipHourFlow: Flow<Int> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.DETECTED_DIP_HOUR] ?: 20
    }

    val lastCompletedFocusEpochFlow: Flow<Long> = context.cadenceDataStore.data.map { prefs ->
        prefs[Keys.LAST_COMPLETED_FOCUS_EPOCH] ?: 0L
    }

    val timerStateFlow: Flow<LocalFocusTimerState> = context.cadenceDataStore.data.map { prefs ->
        LocalFocusTimerState(
            running = prefs[Keys.TIMER_RUNNING] ?: false,
            paused = prefs[Keys.TIMER_PAUSED] ?: false,
            phase = prefs[Keys.TIMER_PHASE] ?: "FOCUS",
            timerMode = prefs[Keys.TIMER_KIND] ?: FocusTimerMode.COUNTDOWN.name,
            endEpochMs = prefs[Keys.TIMER_END_EPOCH] ?: 0L,
            remainingMsWhenPaused = prefs[Keys.TIMER_PAUSED_REMAINING] ?: 0L,
            elapsedMsWhenPaused = prefs[Keys.TIMER_PAUSED_ELAPSED] ?: 0L,
            plannedMinutes = prefs[Keys.TIMER_PLANNED_MIN] ?: 25,
            breakMinutes = prefs[Keys.TIMER_BREAK_MIN] ?: 5,
            longBreakMinutes = prefs[Keys.TIMER_LONG_BREAK_MIN] ?: 15,
            totalCycles = prefs[Keys.TIMER_TOTAL_CYCLES] ?: 4,
            currentCycle = prefs[Keys.TIMER_CURRENT_CYCLE] ?: 1,
            subjectId = prefs[Keys.TIMER_SUBJECT_ID] ?: "",
            subjectName = prefs[Keys.TIMER_SUBJECT_NAME] ?: "Study",
            taskId = prefs[Keys.TIMER_TASK_ID] ?: "",
            taskTitle = prefs[Keys.TIMER_TASK_TITLE] ?: "",
            roomId = prefs[Keys.TIMER_ROOM_ID] ?: "",
            disciplineMode = prefs[Keys.TIMER_MODE] ?: DisciplineMode.MANUAL.name,
            ambientPreset = prefs[Keys.TIMER_AMBIENT] ?: AmbientPreset.SILENT.name,
            startedEpochMs = prefs[Keys.TIMER_STARTED_EPOCH] ?: 0L,
            distractionAttempts = prefs[Keys.TIMER_DISTRACTIONS] ?: 0,
            strictCommitted = prefs[Keys.TIMER_STRICT_COMMITTED] ?: false,
            stopwatchLaps = decodeLaps(prefs[Keys.TIMER_LAPS_JSON].orEmpty()),
            zeroRiskMode = prefs[Keys.TIMER_ZERO_RISK] ?: false
        )
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.cadenceDataStore.edit { it[Keys.DARK_THEME] = isDark }
    }

    suspend fun setThemeId(themeId: CadenceThemeId) {
        context.cadenceDataStore.edit {
            it[Keys.THEME_ID] = themeId.name
            it[Keys.DARK_THEME] = themeId.isDarkDefault
        }
    }

    suspend fun setAmbientScene(scene: AmbientScene) {
        context.cadenceDataStore.edit { it[Keys.AMBIENT_SCENE] = scene.name }
    }

    suspend fun setPickerStyle(style: DurationPickerStyle) {
        context.cadenceDataStore.edit { it[Keys.PICKER_STYLE] = style.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setStopwatchTenths(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.STOPWATCH_TENTHS] = enabled }
    }

    suspend fun setTimerStyle(style: TimerVisualStyle) {
        context.cadenceDataStore.edit { it[Keys.TIMER_STYLE] = style.name }
    }

    suspend fun setAmbientPreset(preset: AmbientPreset) {
        val migrated = com.example.domain.AmbientMixEngine.fromSinglePreset(preset)
        context.cadenceDataStore.edit {
            it[Keys.AMBIENT_PRESET] = preset.name
            it[Keys.AMBIENT_MIX_CSV] = com.example.domain.AmbientMixEngine.serializeMix(migrated)
        }
    }

    suspend fun setAmbientMix(state: com.example.domain.AmbientMixState) {
        context.cadenceDataStore.edit {
            it[Keys.AMBIENT_MIX_CSV] = com.example.domain.AmbientMixEngine.serializeMix(state)
            it[Keys.AMBIENT_PRESET] = state.primaryPreset.name
        }
    }

    suspend fun setAmbientVolume(volume: Int) {
        context.cadenceDataStore.edit { it[Keys.AMBIENT_VOLUME] = volume.coerceIn(5, 100) }
    }

    suspend fun setCompletionChimeEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.COMPLETION_CHIME_ENABLED] = enabled }
    }

    suspend fun setUiSoundsEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.UI_SOUNDS_ENABLED] = enabled }
    }

    suspend fun setUiSoundsVolume(volume: Int) {
        context.cadenceDataStore.edit {
            it[Keys.UI_SOUNDS_VOLUME] = volume.coerceIn(
                com.example.domain.RitualSoundPack.MIN_UI_VOLUME_PERCENT,
                com.example.domain.RitualSoundPack.MAX_UI_VOLUME_PERCENT
            )
        }
    }

    suspend fun setCalendarSyncEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.CALENDAR_SYNC_ENABLED] = enabled }
    }

    suspend fun setCalendarAutoShieldEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.CALENDAR_AUTO_SHIELD_ENABLED] = enabled }
    }

    suspend fun setCalendarKeywords(rawCsv: String) {
        val normalized = com.example.domain.CalendarFocusEngine.parseKeywords(rawCsv).joinToString(", ")
        context.cadenceDataStore.edit { it[Keys.CALENDAR_KEYWORDS_CSV] = normalized }
    }

    suspend fun setCustomAudioUri(uri: String) {
        context.cadenceDataStore.edit { it[Keys.CUSTOM_AUDIO_URI] = uri }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun toggleBlockedPackage(pkg: String) {
        context.cadenceDataStore.edit { prefs ->
            val current = prefs[Keys.BLOCKED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(pkg)) current.remove(pkg)
            prefs[Keys.BLOCKED_PACKAGES] = current
        }
    }

    suspend fun setBlockedPackages(packages: Set<String>) {
        context.cadenceDataStore.edit { it[Keys.BLOCKED_PACKAGES] = packages }
    }

    suspend fun setBlockAppsDuringFocus(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.BLOCK_APPS_DURING_FOCUS] = enabled }
    }

    suspend fun setDistractionLimitMinutes(minutes: Int) {
        context.cadenceDataStore.edit {
            it[Keys.DAILY_DISTRACTION_LIMIT_MIN] = minutes.coerceIn(15, 360)
        }
    }

    suspend fun setScreenTimeGoalMinutes(minutes: Int) {
        context.cadenceDataStore.edit {
            it[Keys.DAILY_SCREEN_TIME_GOAL_MIN] = minutes.coerceIn(30, 720)
        }
    }

    suspend fun setAccessibilityDisclosed(disclosed: Boolean) {
        context.cadenceDataStore.edit { it[Keys.ACCESSIBILITY_DISCLOSED] = disclosed }
    }

    suspend fun setShortsGuardDisclosed(disclosed: Boolean) {
        context.cadenceDataStore.edit { it[Keys.SHORTS_GUARD_DISCLOSED] = disclosed }
    }

    suspend fun setShortsGuardEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit {
            it[Keys.SHORTS_GUARD_ENABLED] = enabled
            it[Keys.FEED_GUARD_YT_SHORTS] = enabled
            it[Keys.FEED_GUARD_IG_REELS] = enabled
        }
    }

    suspend fun setFeedGuardTarget(target: FeedGuardTarget, enabled: Boolean) {
        context.cadenceDataStore.edit { prefs ->
            when (target) {
                FeedGuardTarget.YOUTUBE_SHORTS -> prefs[Keys.FEED_GUARD_YT_SHORTS] = enabled
                FeedGuardTarget.INSTAGRAM_REELS -> prefs[Keys.FEED_GUARD_IG_REELS] = enabled
                FeedGuardTarget.FACEBOOK_REELS -> prefs[Keys.FEED_GUARD_FB_REELS] = enabled
                FeedGuardTarget.SNAPCHAT_SPOTLIGHT -> prefs[Keys.FEED_GUARD_SNAP_SPOTLIGHT] = enabled
            }
            val anyEnabled =
                (prefs[Keys.FEED_GUARD_YT_SHORTS] ?: false) ||
                    (prefs[Keys.FEED_GUARD_IG_REELS] ?: false) ||
                    (prefs[Keys.FEED_GUARD_FB_REELS] ?: false) ||
                    (prefs[Keys.FEED_GUARD_SNAP_SPOTLIGHT] ?: false)
            prefs[Keys.SHORTS_GUARD_ENABLED] = anyEnabled
        }
    }

    suspend fun setStrictBlockMultiWindow(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.STRICT_BLOCK_MULTI_WINDOW] = enabled }
    }

    suspend fun setOemGuideCompleted(completed: Boolean) {
        context.cadenceDataStore.edit { it[Keys.OEM_GUIDE_COMPLETED] = completed }
    }

    suspend fun setUsageDisclosed(disclosed: Boolean) {
        context.cadenceDataStore.edit { it[Keys.USAGE_DISCLOSED] = disclosed }
    }

    suspend fun markMilestonesSeen(ids: Set<String>, markSeeded: Boolean = true) {
        context.cadenceDataStore.edit { prefs ->
            if (ids.isNotEmpty()) {
                val existing = prefs[Keys.CELEBRATED_MILESTONE_IDS] ?: emptySet()
                prefs[Keys.CELEBRATED_MILESTONE_IDS] = existing + ids
            }
            if (markSeeded) {
                prefs[Keys.MILESTONES_SEEDED] = true
            }
        }
    }

    suspend fun setEmergencyPauseUntil(epochMs: Long) {
        context.cadenceDataStore.edit { it[Keys.EMERGENCY_PAUSE_UNTIL] = epochMs }
    }

    suspend fun setTutorialComplete(complete: Boolean) {
        context.cadenceDataStore.edit { it[Keys.TUTORIAL_COMPLETE] = complete }
    }

    suspend fun setCustomActivities(activities: List<String>) {
        context.cadenceDataStore.edit {
            it[Keys.CUSTOM_ACTIVITIES] = activities
                .map { name -> name.trim() }
                .filter { name -> name.isNotEmpty() && DefaultActivityCategories.BASE.none { base -> base.equals(name, true) } }
                .take(12)
                .toSet()
        }
    }

    suspend fun saveOnboardingInsight(record: OnboardingInsightRecord) {
        context.cadenceDataStore.edit { prefs ->
            prefs[Keys.INSIGHT_SCREEN_HOURS] = record.reportedDailyScreenHours.toString()
            prefs[Keys.INSIGHT_RECLAIM_HOURS] = record.dailyReclaimGoalHours.toString()
            prefs[Keys.INSIGHT_LEAK] = record.biggestLeak.name
            prefs[Keys.INSIGHT_WINDOW] = record.hardestWindow.name
            prefs[Keys.INSIGHT_OUTCOME] = record.desiredOutcome.name
            prefs[Keys.INSIGHT_ARCHETYPE] = record.archetype.name
            prefs[Keys.INSIGHT_PLEDGE_EPOCH] = record.pledgeSignedAtEpochMs
        }
    }

    suspend fun savePendingOnboardingDraft(draft: PendingOnboardingDraft) {
        context.cadenceDataStore.edit { prefs ->
            prefs[Keys.DRAFT_PENDING] = draft.hasPendingDraft
            prefs[Keys.DRAFT_NAME] = draft.displayName
            prefs[Keys.INSIGHT_SCREEN_HOURS] = draft.reportedDailyScreenHours.toString()
            prefs[Keys.INSIGHT_RECLAIM_HOURS] = draft.dailyReclaimGoalHours.toString()
            prefs[Keys.INSIGHT_LEAK] = draft.biggestLeak.name
            prefs[Keys.INSIGHT_WINDOW] = draft.hardestWindow.name
            prefs[Keys.INSIGHT_OUTCOME] = draft.desiredOutcome.name
            prefs[Keys.INSIGHT_ARCHETYPE] = draft.archetype.name
            prefs[Keys.INSIGHT_PLEDGE_EPOCH] = draft.pledgeSignedAtEpochMs
            prefs[Keys.DRAFT_PACKED_DISTRACTIONS] = draft.packedDistractions
            prefs[Keys.DRAFT_DAILY_GOAL_MIN] = draft.dailyGoalMinutes.coerceIn(15, 480)
            prefs[Keys.DRAFT_WEEKLY_GOAL_MIN] = draft.weeklyGoalMinutes.coerceIn(60, 4200)
            prefs[Keys.DRAFT_SCREEN_GOAL_MIN] = draft.screenTimeGoalMinutes.coerceIn(30, 600)
            prefs[Keys.DRAFT_WAKE_UP_MIN] = draft.wakeUpMinutes
            prefs[Keys.DRAFT_START_HOUR] = draft.focusStartHour
            prefs[Keys.DRAFT_END_HOUR] = draft.focusEndHour
        }
    }

    suspend fun clearPendingOnboardingDraft() {
        context.cadenceDataStore.edit { prefs ->
            prefs[Keys.DRAFT_PENDING] = false
        }
    }

    suspend fun saveCachedBriefingJson(rawJson: String) {
        context.cadenceDataStore.edit { prefs ->
            prefs[Keys.KORA_BRIEFING_JSON] = rawJson
        }
    }

    suspend fun clearCachedBriefing() {
        context.cadenceDataStore.edit { prefs ->
            prefs.remove(Keys.KORA_BRIEFING_JSON)
        }
    }

    suspend fun setWillpowerNudgeEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.WILLPOWER_NUDGE_ENABLED] = enabled }
    }

    suspend fun setWillpowerUseAutoWindow(auto: Boolean) {
        context.cadenceDataStore.edit { it[Keys.WILLPOWER_AUTO_WINDOW] = auto }
    }

    suspend fun setWillpowerCustomHour(hour: Int) {
        context.cadenceDataStore.edit { it[Keys.WILLPOWER_CUSTOM_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setZeroRiskDefaultEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.ZERO_RISK_DEFAULT_ENABLED] = enabled }
    }

    suspend fun setLastWillpowerNudgeDate(dateKey: String) {
        context.cadenceDataStore.edit { it[Keys.LAST_WILLPOWER_NUDGE_DATE] = dateKey }
    }

    suspend fun setDetectedDipHour(hour: Int) {
        context.cadenceDataStore.edit { it[Keys.DETECTED_DIP_HOUR] = hour.coerceIn(0, 23) }
    }

    suspend fun setLastCompletedFocusEpoch(epochMs: Long) {
        context.cadenceDataStore.edit { it[Keys.LAST_COMPLETED_FOCUS_EPOCH] = epochMs }
    }

    suspend fun setLastUpdateCheckEpoch(epochMs: Long) {
        context.cadenceDataStore.edit { it[Keys.LAST_UPDATE_CHECK_EPOCH] = epochMs }
    }

    suspend fun setDismissedUpdateVersion(versionTag: String) {
        context.cadenceDataStore.edit { it[Keys.DISMISSED_UPDATE_VERSION] = versionTag.trim() }
    }

    suspend fun updateNotificationPrefs(updated: NotificationPreferences) {
        context.cadenceDataStore.edit { prefs ->
            prefs[Keys.NOTIF_MASTER_ENABLED] = updated.masterEnabled
            prefs[Keys.NOTIF_FOCUS_ENABLED] = updated.focusEnabled
            prefs[Keys.NOTIF_TASKS_ENABLED] = updated.tasksSchedulesEnabled
            prefs[Keys.NOTIF_STREAK_ENABLED] = updated.streakWillpowerEnabled
            prefs[Keys.NOTIF_SHIELD_ENABLED] = updated.shieldLimitsEnabled
            prefs[Keys.NOTIF_QUIET_ENABLED] = updated.quietHoursEnabled
            prefs[Keys.NOTIF_QUIET_START_MIN] = updated.quietStartMinutes.coerceIn(0, 1439)
            prefs[Keys.NOTIF_QUIET_END_MIN] = updated.quietEndMinutes.coerceIn(0, 1439)
            prefs[Keys.NOTIF_DAILY_CAP] = updated.dailyCap
                .coerceIn(NotificationPolicyEngine.MIN_DAILY_CAP, NotificationPolicyEngine.MAX_DAILY_CAP)
            prefs[Keys.NOTIF_SENT_TODAY_COUNT] = updated.sentTodayCount.coerceAtLeast(0)
            prefs[Keys.NOTIF_SENT_TODAY_DATE] = updated.sentTodayDateKey
            prefs[Keys.NOTIF_DEDUP_KEYS] = updated.dedupKeys
            prefs[Keys.NOTIF_LAST_STREAK_DATE] = updated.lastStreakCheckDateKey
        }
    }

    suspend fun setNotificationMasterEnabled(enabled: Boolean) {
        context.cadenceDataStore.edit { it[Keys.NOTIF_MASTER_ENABLED] = enabled }
    }

    suspend fun setNotificationCategoryEnabled(category: NotificationCategory, enabled: Boolean) {
        context.cadenceDataStore.edit { prefs ->
            when (category) {
                NotificationCategory.FOCUS -> prefs[Keys.NOTIF_FOCUS_ENABLED] = enabled
                NotificationCategory.TASKS_SCHEDULES -> prefs[Keys.NOTIF_TASKS_ENABLED] = enabled
                NotificationCategory.STREAK_WILLPOWER -> prefs[Keys.NOTIF_STREAK_ENABLED] = enabled
                NotificationCategory.SHIELD_LIMITS -> prefs[Keys.NOTIF_SHIELD_ENABLED] = enabled
            }
        }
    }

    suspend fun setQuietHours(enabled: Boolean, startMinutes: Int, endMinutes: Int) {
        context.cadenceDataStore.edit { prefs ->
            prefs[Keys.NOTIF_QUIET_ENABLED] = enabled
            prefs[Keys.NOTIF_QUIET_START_MIN] = startMinutes.coerceIn(0, 1439)
            prefs[Keys.NOTIF_QUIET_END_MIN] = endMinutes.coerceIn(0, 1439)
        }
    }

    suspend fun setNotificationDailyCap(cap: Int) {
        context.cadenceDataStore.edit {
            it[Keys.NOTIF_DAILY_CAP] = cap.coerceIn(
                NotificationPolicyEngine.MIN_DAILY_CAP,
                NotificationPolicyEngine.MAX_DAILY_CAP
            )
        }
    }

    suspend fun setLastStreakCheckDate(dateKey: String) {
        context.cadenceDataStore.edit { it[Keys.NOTIF_LAST_STREAK_DATE] = dateKey }
    }

    suspend fun saveCachedStreakSnapshot(streakDays: Int, todayFocusedMinutes: Int, todayKey: String) {
        context.cadenceDataStore.edit { prefs ->
            prefs[Keys.NOTIF_CACHED_STREAK_DAYS] = streakDays.coerceAtLeast(0)
            prefs[Keys.NOTIF_CACHED_TODAY_MIN] = todayFocusedMinutes.coerceAtLeast(0)
            prefs[Keys.NOTIF_CACHED_TODAY_KEY] = todayKey
        }
    }

    suspend fun saveCachedNextReminder(target: ScheduledReminderTarget?) {
        context.cadenceDataStore.edit { prefs ->
            if (target == null) {
                prefs.remove(Keys.NOTIF_NEXT_REMINDER_JSON)
            } else {
                prefs[Keys.NOTIF_NEXT_REMINDER_JSON] = encodeReminderTarget(target)
            }
        }
    }

    suspend fun recordAlertAndDelivery(
        record: AlertRecord,
        todayKey: String,
        dedupKey: String = "",
        countsTowardCap: Boolean = true
    ) {
        context.cadenceDataStore.edit { prefs ->
            val currentPrefs = NotificationPreferences(
                masterEnabled = prefs[Keys.NOTIF_MASTER_ENABLED] ?: true,
                focusEnabled = prefs[Keys.NOTIF_FOCUS_ENABLED] ?: true,
                tasksSchedulesEnabled = prefs[Keys.NOTIF_TASKS_ENABLED] ?: true,
                streakWillpowerEnabled = prefs[Keys.NOTIF_STREAK_ENABLED] ?: true,
                shieldLimitsEnabled = prefs[Keys.NOTIF_SHIELD_ENABLED] ?: true,
                quietHoursEnabled = prefs[Keys.NOTIF_QUIET_ENABLED] ?: true,
                quietStartMinutes = prefs[Keys.NOTIF_QUIET_START_MIN] ?: NotificationPolicyEngine.DEFAULT_QUIET_START_MIN,
                quietEndMinutes = prefs[Keys.NOTIF_QUIET_END_MIN] ?: NotificationPolicyEngine.DEFAULT_QUIET_END_MIN,
                dailyCap = prefs[Keys.NOTIF_DAILY_CAP] ?: NotificationPolicyEngine.DEFAULT_DAILY_CAP,
                sentTodayCount = prefs[Keys.NOTIF_SENT_TODAY_COUNT] ?: 0,
                sentTodayDateKey = prefs[Keys.NOTIF_SENT_TODAY_DATE].orEmpty(),
                dedupKeys = prefs[Keys.NOTIF_DEDUP_KEYS] ?: emptySet(),
                lastStreakCheckDateKey = prefs[Keys.NOTIF_LAST_STREAK_DATE].orEmpty()
            )
            val next = NotificationPolicyEngine.recordDelivery(
                prefs = currentPrefs,
                todayKey = todayKey,
                dedupKey = dedupKey,
                countsTowardCap = countsTowardCap
            )
            prefs[Keys.NOTIF_SENT_TODAY_DATE] = next.sentTodayDateKey
            prefs[Keys.NOTIF_SENT_TODAY_COUNT] = next.sentTodayCount
            prefs[Keys.NOTIF_DEDUP_KEYS] = next.dedupKeys
            val existing = decodeAlerts(prefs[Keys.NOTIF_ALERT_HISTORY_JSON].orEmpty())
            val merged = NotificationPolicyEngine.appendAlert(existing, record)
            prefs[Keys.NOTIF_ALERT_HISTORY_JSON] = encodeAlerts(merged)
        }
    }

    suspend fun markAlertRead(id: String) {
        context.cadenceDataStore.edit { prefs ->
            val updated = decodeAlerts(prefs[Keys.NOTIF_ALERT_HISTORY_JSON].orEmpty()).map {
                if (it.id == id) it.copy(unread = false) else it
            }
            prefs[Keys.NOTIF_ALERT_HISTORY_JSON] = encodeAlerts(updated)
        }
    }

    suspend fun markAllAlertsRead() {
        context.cadenceDataStore.edit { prefs ->
            val updated = decodeAlerts(prefs[Keys.NOTIF_ALERT_HISTORY_JSON].orEmpty()).map {
                it.copy(unread = false)
            }
            prefs[Keys.NOTIF_ALERT_HISTORY_JSON] = encodeAlerts(updated)
        }
    }

    suspend fun clearAlertHistory() {
        context.cadenceDataStore.edit { it.remove(Keys.NOTIF_ALERT_HISTORY_JSON) }
    }

    suspend fun saveTimerState(state: LocalFocusTimerState) {
        context.cadenceDataStore.edit { prefs ->
            prefs[Keys.TIMER_RUNNING] = state.running
            prefs[Keys.TIMER_PAUSED] = state.paused
            prefs[Keys.TIMER_PHASE] = state.phase
            prefs[Keys.TIMER_KIND] = state.timerMode
            prefs[Keys.TIMER_END_EPOCH] = state.endEpochMs
            prefs[Keys.TIMER_PAUSED_REMAINING] = state.remainingMsWhenPaused
            prefs[Keys.TIMER_PAUSED_ELAPSED] = state.elapsedMsWhenPaused
            prefs[Keys.TIMER_PLANNED_MIN] = state.plannedMinutes
            prefs[Keys.TIMER_BREAK_MIN] = state.breakMinutes
            prefs[Keys.TIMER_LONG_BREAK_MIN] = state.longBreakMinutes
            prefs[Keys.TIMER_TOTAL_CYCLES] = state.totalCycles
            prefs[Keys.TIMER_CURRENT_CYCLE] = state.currentCycle
            prefs[Keys.TIMER_SUBJECT_ID] = state.subjectId
            prefs[Keys.TIMER_SUBJECT_NAME] = state.subjectName
            prefs[Keys.TIMER_TASK_ID] = state.taskId
            prefs[Keys.TIMER_TASK_TITLE] = state.taskTitle
            prefs[Keys.TIMER_ROOM_ID] = state.roomId
            prefs[Keys.TIMER_MODE] = state.disciplineMode
            prefs[Keys.TIMER_AMBIENT] = state.ambientPreset
            prefs[Keys.TIMER_STARTED_EPOCH] = state.startedEpochMs
            prefs[Keys.TIMER_DISTRACTIONS] = state.distractionAttempts
            prefs[Keys.TIMER_STRICT_COMMITTED] = state.strictCommitted
            prefs[Keys.TIMER_LAPS_JSON] = encodeLaps(state.stopwatchLaps)
            prefs[Keys.TIMER_ZERO_RISK] = state.zeroRiskMode
        }
    }

    suspend fun clearAll() {
        context.cadenceDataStore.edit { it.clear() }
    }

    companion object {
        private fun encodeLaps(laps: List<FocusLap>): String {
            if (laps.isEmpty()) return ""
            val arr = JSONArray()
            laps.takeLast(50).forEach { lap ->
                arr.put(
                    JSONObject()
                        .put("id", lap.id)
                        .put("elapsedMs", lap.elapsedMs)
                        .put("deltaMs", lap.deltaMs)
                        .put("label", lap.label)
                        .put("createdAtMs", lap.createdAtMs)
                )
            }
            return arr.toString()
        }

        private fun decodeLaps(raw: String): List<FocusLap> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            FocusLap(
                                id = o.optString("id"),
                                elapsedMs = o.optLong("elapsedMs"),
                                deltaMs = o.optLong("deltaMs"),
                                label = o.optString("label"),
                                createdAtMs = o.optLong("createdAtMs")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun encodeAlerts(alerts: List<AlertRecord>): String {
            if (alerts.isEmpty()) return ""
            val arr = JSONArray()
            alerts.take(NotificationPolicyEngine.MAX_ALERT_HISTORY).forEach { a ->
                arr.put(
                    JSONObject()
                        .put("id", a.id)
                        .put("category", a.category.name)
                        .put("title", a.title)
                        .put("body", a.body)
                        .put("createdAtEpochMs", a.createdAtEpochMs)
                        .put("unread", a.unread)
                        .put("primaryAction", a.primaryAction.name)
                        .put("actionLabel", a.actionLabel)
                        .put("targetId", a.targetId)
                        .put("targetTitle", a.targetTitle)
                        .put("durationMinutes", a.durationMinutes)
                )
            }
            return arr.toString()
        }

        private fun decodeAlerts(raw: String): List<AlertRecord> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val action = AlertActionType.safeParse(o.optString("primaryAction"))
                        add(
                            AlertRecord(
                                id = o.optString("id"),
                                category = NotificationCategory.safeParse(o.optString("category")),
                                title = o.optString("title"),
                                body = o.optString("body"),
                                createdAtEpochMs = o.optLong("createdAtEpochMs"),
                                unread = o.optBoolean("unread", false),
                                primaryAction = action,
                                actionLabel = o.optString("actionLabel", action.defaultLabel),
                                targetId = o.optString("targetId"),
                                targetTitle = o.optString("targetTitle"),
                                durationMinutes = o.optInt("durationMinutes", 25)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

        private fun encodeReminderTarget(t: ScheduledReminderTarget): String =
            JSONObject()
                .put("id", t.id)
                .put("kind", t.kind.name)
                .put("title", t.title)
                .put("subtitle", t.subtitle)
                .put("triggerEpochMs", t.triggerEpochMs)
                .put("durationMinutes", t.durationMinutes)
                .put("taskId", t.taskId)
                .toString()

        private fun decodeReminderTarget(raw: String): ScheduledReminderTarget? {
            if (raw.isBlank()) return null
            return runCatching {
                val o = JSONObject(raw)
                ScheduledReminderTarget(
                    id = o.optString("id"),
                    kind = runCatching { ReminderKind.valueOf(o.optString("kind")) }.getOrDefault(ReminderKind.SCHEDULE),
                    title = o.optString("title"),
                    subtitle = o.optString("subtitle"),
                    triggerEpochMs = o.optLong("triggerEpochMs"),
                    durationMinutes = o.optInt("durationMinutes", 25),
                    taskId = o.optString("taskId")
                )
            }.getOrNull()
        }
    }
}
