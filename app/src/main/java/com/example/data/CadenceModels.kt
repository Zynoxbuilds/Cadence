package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AcademicLevel(val label: String, val subtitle: String, val defaultGoalMinutes: Int, val defaultFocusMinutes: Int) {
    SCHOOL("School / K–12", "Structured homework & shorter blocks", 90, 25),
    HIGH_SCHOOL("High School / Exams", "Syllabus balance & revision sprints", 150, 45),
    UNIVERSITY("University / College", "Courses, labs & deep research", 180, 50),
    SELF_DIRECTED("Self-Directed", "Flexible skill tracks & habits", 90, 30);

    companion object {
        fun safeParse(raw: String?): AcademicLevel =
            entries.firstOrNull { it.name == raw } ?: HIGH_SCHOOL
    }
}

enum class StudyWindow(val label: String, val startHour: Int, val endHour: Int) {
    MORNING("Morning", 6, 11),
    AFTERNOON("Afternoon", 13, 17),
    EVENING("Evening", 17, 22),
    FLEXIBLE("Flexible", 8, 21);

    companion object {
        fun safeParse(raw: String?): StudyWindow =
            entries.firstOrNull { it.name == raw } ?: EVENING
    }
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light");

    companion object {
        fun safeParse(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class CadenceThemeId(
    val label: String,
    val subtitle: String,
    val isDarkDefault: Boolean,
    val proPreview: Boolean
) {
    DAYLIGHT_PAPER("Warm Paper", "Warm off-white editorial light default", false, false),
    NOCTURNAL_MINT("Deep Charcoal", "Muted dark charcoal with soft sage", true, false),
    FOREST_CANOPY("Linen & Olive", "Quiet warm linen with olive accents", false, true),
    SLATE_HORIZON("Dusk Slate", "Calm twilight blue-grey dark mode", true, true),
    WARM_TWILIGHT("Evening Cedar", "Soft espresso dark mode & sandstone", true, true);

    companion object {
        fun safeParse(raw: String?): CadenceThemeId =
            entries.firstOrNull { it.name == raw } ?: DAYLIGHT_PAPER
    }
}

enum class UsagePeriod(val label: String, val shortLabel: String) {
    TODAY("Today", "Today"),
    WEEK("This Week", "Week"),
    MONTH("This Month", "Month");

    companion object {
        fun safeParse(raw: String?): UsagePeriod =
            entries.firstOrNull { it.name == raw } ?: TODAY
    }
}

object DefaultActivityCategories {
    val BASE = listOf("Study", "Work", "Reading", "Other")
    val ONBOARDING_GOALS = listOf(
        "Study",
        "Work",
        "Reading",
        "Personal productivity",
        "Better digital habits",
        "Other"
    )
}

enum class StampTemplateStyle(val label: String, val subtitle: String) {
    GLASS_OVERLAY("Glass", "Frosted badge over photo or forest gradient"),
    MINIMAL_EDITORIAL("Editorial", "Warm archival paper & hairline rules"),
    BOTANICAL_FILM("Film", "Instant-frame botanical border & margin");

    companion object {
        fun safeParse(raw: String?): StampTemplateStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GLASS_OVERLAY
    }
}

enum class StampAspectFormat(
    val label: String,
    val shortLabel: String,
    val widthPx: Int,
    val heightPx: Int,
    val aspectRatio: Float
) {
    STORY_9_16("Story 9:16", "9:16", 1080, 1920, 9f / 16f),
    SQUARE_1_1("Square 1:1", "1:1", 1080, 1080, 1f);

    companion object {
        fun safeParse(raw: String?): StampAspectFormat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STORY_9_16
    }
}

data class SessionStampRecord(
    val stampCode: String,
    val dateKey: String,
    val activityCategory: String,
    val description: String,
    val durationMinutes: Int,
    val completedAtEpochMs: Long,
    val photoPath: String? = null,
    val exportedCardPath: String? = null,
    val streakDays: Int = 0,
    val xpEarned: Int = 0,
    val urgesResisted: Int = 0,
    val templateStyle: String = StampTemplateStyle.GLASS_OVERLAY.name,
    val aspectFormat: String = StampAspectFormat.STORY_9_16.name
)

enum class TimerVisualStyle(val label: String, val subtitle: String, val proPreview: Boolean) {
    ORBITAL("Orbital Ring", "Smooth breathing circular halo", false),
    MINIMAL("Minimal Chrono", "Giant ultra-clean tabular clock", false),
    FLIP_CLOCK("Flip Clock", "Classic split-card desk timer", false),
    ARC("Arc Horizon", "Wide sweeping focus horizon", false),
    DOT_MATRIX("Cadence Dots", "Rhythmic progress beads", false);

    /** Maps local-only styles to existing Firestore allowlisted enum names for cloud sync safety. */
    fun toFirestoreSafeName(): String = when (this) {
        FLIP_CLOCK -> MINIMAL.name
        else -> name
    }

    companion object {
        fun safeParse(raw: String?): TimerVisualStyle =
            entries.firstOrNull { it.name == raw } ?: ORBITAL
    }
}

enum class AmbientScene(
    val label: String,
    val subtitle: String,
    val drawableResName: String?
) {
    RAIN_WINDOW("Rain Window", "Midnight glass & amber bokeh", "img_scene_rain_window_1798096844503"),
    MISTY_FOREST("Misty Forest", "Quiet twilight pines", "img_scene_misty_forest_1798096820370"),
    DEEP_SPACE("Deep Space", "Stars & subtle horizon aurora", "img_scene_deep_space_1798096844359"),
    LIBRARY_LAMP("Study Lamp", "Warm evening desk glow", "img_scene_library_lamp_1798096844673"),
    NIGHT_LAKE("Night Lake", "Still moonlit alpine water", "img_scene_night_lake_1798096822577"),
    OBSIDIAN("Pure Obsidian", "Minimal matte dark canvas", null);

    companion object {
        fun safeParse(raw: String?): AmbientScene =
            entries.firstOrNull { it.name == raw } ?: RAIN_WINDOW
    }
}

enum class DurationPickerStyle(val label: String) {
    DIAL("Dial"),
    WHEEL("Wheel");

    companion object {
        fun safeParse(raw: String?): DurationPickerStyle =
            entries.firstOrNull { it.name == raw } ?: DIAL
    }
}

data class FocusLap(
    val id: String,
    val elapsedMs: Long,
    val deltaMs: Long,
    val label: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

enum class FeedGuardTarget(
    val label: String,
    val packageName: String,
    val subtitle: String
) {
    YOUTUBE_SHORTS("YouTube Shorts", "com.google.android.youtube", "Blocks Shorts player; keeps search & long videos"),
    INSTAGRAM_REELS("Instagram Reels", "com.instagram.android", "Blocks Reels feed; keeps DMs & profile search"),
    FACEBOOK_REELS("Facebook Reels", "com.facebook.katana", "Blocks Reels player; keeps groups & messages"),
    SNAPCHAT_SPOTLIGHT("Snapchat Spotlight", "com.snapchat.android", "Blocks Spotlight feed; keeps chats & camera");
}

enum class FocusTimerMode(val label: String, val shortLabel: String) {
    COUNTDOWN("Timer", "Timer"),
    POMODORO("Pomodoro", "Pomo"),
    STOPWATCH("Stopwatch", "Open");

    companion object {
        fun safeParse(raw: String?): FocusTimerMode =
            entries.firstOrNull { it.name == raw } ?: COUNTDOWN
    }
}

enum class AmbientPreset(val label: String, val subtitle: String, val proPreview: Boolean) {
    SILENT("Silent", "Pure quiet focus", false),
    RAIN("Soft Rain", "Layered rain on dark glass", false),
    DEEP_SPACE("Space Drift", "Deep cosmic ambient wash", false),
    LOFI_CHORD("Warm Rhodes", "Soft filtered study chords", false),
    BROWN_NOISE("Brown Noise", "Deep low-end calm rumble", false),
    PINK_NOISE("Pink Noise", "Balanced natural hiss", false),
    WHITE_NOISE("White Noise", "Mask room distractions", false),
    SOFT_PAD("Harmonic Pad", "Gentle warm drone", false),
    CUSTOM("Custom Audio", "Your local audio file", false);

    /** Maps new local audio presets to existing Firestore allowlisted enum names for cloud sync safety. */
    fun toFirestoreSafeName(): String = when (this) {
        DEEP_SPACE, LOFI_CHORD -> SOFT_PAD.name
        else -> name
    }

    companion object {
        fun safeParse(raw: String?): AmbientPreset =
            entries.firstOrNull { it.name == raw } ?: SILENT
    }
}

enum class DisciplineMode(val label: String, val shortLabel: String, val summary: String) {
    MANUAL("Manual Focus", "Manual", "Zero special permissions. Pure calm timer."),
    NUDGE("Usage & Nudges", "Nudge", "UsageStats insights with gentle reminders."),
    STRICT("Strict Blocking", "Strict", "Opt-in Accessibility shield for distracting apps.");

    companion object {
        fun safeParse(raw: String?): DisciplineMode =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class SubjectColorKey(val label: String) {
    MINT("Mint"),
    PERIWINKLE("Indigo"),
    AMBER("Amber"),
    CORAL("Coral"),
    SKY("Sky"),
    ROSE("Rose");

    companion object {
        fun safeParse(raw: String?): SubjectColorKey =
            entries.firstOrNull { it.name == raw } ?: MINT
    }
}

enum class PriorityLevel(val label: String, val weight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3);

    companion object {
        fun safeParse(raw: String?): PriorityLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class DifficultyLevel(val label: String, val weight: Int) {
    EASY("Easy", 1),
    MEDIUM("Medium", 2),
    HARD("Hard", 3);

    companion object {
        fun safeParse(raw: String?): DifficultyLevel =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class TaskType(val label: String) {
    TASK("Task"),
    ASSIGNMENT("Assignment"),
    EXAM("Exam");

    companion object {
        fun safeParse(raw: String?): TaskType =
            entries.firstOrNull { it.name == raw } ?: TASK
    }
}

enum class RecurrenceType(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKLY("Weekly");

    companion object {
        fun safeParse(raw: String?): RecurrenceType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class TaskStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED("Completed"),
    MISSED("Missed");

    companion object {
        fun safeParse(raw: String?): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ScheduleType(val label: String) {
    STUDY_ROUTINE("Study Routine"),
    BLOCK_SCHEDULE("App Block Window");

    companion object {
        fun safeParse(raw: String?): ScheduleType =
            entries.firstOrNull { it.name == raw } ?: STUDY_ROUTINE
    }
}

enum class BlockCategory(val label: String) {
    SOCIAL("Social"),
    VIDEO("Video"),
    GAMES("Games"),
    NEWS("News"),
    CUSTOM("Custom");

    companion object {
        fun safeParse(raw: String?): BlockCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class WebListMode(val label: String) {
    BLOCKLIST("Blocklist"),
    ALLOWLIST("Allowlist (Study Only)");

    companion object {
        fun safeParse(raw: String?): WebListMode =
            entries.firstOrNull { it.name == raw } ?: BLOCKLIST
    }
}

enum class WebCategory(val label: String) {
    SOCIAL("Social"),
    ENTERTAINMENT("Entertainment"),
    ADULT("Adult Filter"),
    STUDY("Study Sites"),
    CUSTOM("Custom");

    companion object {
        fun safeParse(raw: String?): WebCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class YouTubeEntryType(val label: String) {
    CHANNEL("Channel"),
    VIDEO("Video"),
    PLAYLIST("Playlist");

    companion object {
        fun safeParse(raw: String?): YouTubeEntryType =
            entries.firstOrNull { it.name == raw } ?: VIDEO
    }
}

enum class BlockingEventType(val label: String) {
    BLOCKED("Blocked"),
    LIMIT_REACHED("Daily limit reached"),
    EXCEPTION_GRANTED("Intentional pause"),
    SHORTS_INTERCEPTED("Shorts/Reels blocked");

    companion object {
        fun safeParse(raw: String?): BlockingEventType =
            entries.firstOrNull { it.name == raw } ?: BLOCKED
    }
}

enum class SessionStatus {
    COMPLETED,
    CANCELLED;

    companion object {
        fun safeParse(raw: String?): SessionStatus =
            entries.firstOrNull { it.name == raw } ?: COMPLETED
    }
}

enum class XpSource {
    FOCUS,
    TASK,
    CHALLENGE,
    STREAK,
    AI_STUDY,
    GROUP_GOAL
}

enum class AiMode(val label: String, val subtitle: String) {
    TUTOR("Tutor", "Socratic step-by-step teaching with Kora"),
    PLANNER("Planner", "Preview-first AI schedule proposals"),
    NOTES("Notes", "Summaries, flashcards & practice quiz"),
    COACH("Coach", "Honest habit & streak reflections")
}

enum class ArtifactType(val label: String) {
    SUMMARY("Summary"),
    FLASHCARD_DECK("Flashcards"),
    QUIZ("Quiz"),
    PLAN("Study Plan")
}

enum class RoomVisibility(val label: String) {
    PUBLIC("Public"),
    PRIVATE("Private");

    companion object {
        fun safeParse(raw: String?): RoomVisibility =
            entries.firstOrNull { it.name == raw } ?: PUBLIC
    }
}

enum class RoomStatus(val label: String) {
    LOBBY("Waiting"),
    FOCUSING("Focusing"),
    BREAK("On Break"),
    ENDED("Ended");

    companion object {
        fun safeParse(raw: String?): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: LOBBY
    }
}

enum class ParticipantFocusStatus(val label: String) {
    READY("Ready"),
    FOCUSING("Focusing"),
    BREAK("Break"),
    DONE("Done");

    companion object {
        fun safeParse(raw: String?): ParticipantFocusStatus =
            entries.firstOrNull { it.name == raw } ?: READY
    }
}

// --- Private User-Scoped Firestore Models ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val academicLevel: String = AcademicLevel.HIGH_SCHOOL.name,
    val dailyGoalMinutes: Long = 120L,
    val weeklyGoalMinutes: Long = 600L,
    val dailyScreenTimeGoalMinutes: Long = 180L,
    val schoolStartHour: Long = 8L,
    val schoolEndHour: Long = 15L,
    val wakeUpMinutes: Long = 450L,
    val focusStartHour: Long = 9L,
    val focusEndHour: Long = 18L,
    val focusDaysOfWeek: List<Long> = listOf(1L, 2L, 3L, 4L, 5L),
    val preferredStudyWindow: String = StudyWindow.EVENING.name,
    val themeMode: String = ThemeMode.LIGHT.name,
    val themeId: String = CadenceThemeId.DAYLIGHT_PAPER.name,
    val timerStyle: String = TimerVisualStyle.ORBITAL.name,
    val defaultFocusMode: String = FocusTimerMode.POMODORO.name,
    val pomodoroCycles: Long = 4L,
    val shortBreakMinutes: Long = 5L,
    val longBreakMinutes: Long = 15L,
    val ambientPreset: String = AmbientPreset.SILENT.name,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val defaultDisciplineMode: String = DisciplineMode.MANUAL.name,
    val shareScreenTimeTotals: Boolean = false,
    val socialOptIn: Boolean = true,
    val focusNotificationsEnabled: Boolean = true,
    val nudgeNotificationsEnabled: Boolean = true,
    val xpTotal: Long = 0L,
    val level: Long = 1L,
    val currentStreak: Long = 0L,
    val longestStreak: Long = 0L,
    val streakFreezesAvailable: Long = 2L,
    val lastActiveDate: String = "",
    val onboardingComplete: Boolean = false,
    val tutorialCompleted: Boolean = false,
    val onboardingGoals: List<String> = emptyList(),
    val customActivities: List<String> = emptyList(),
    val companionName: String = "Kora",
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Subject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorKey: String = SubjectColorKey.MINT.name,
    val weeklyTargetMinutes: Long = 180L,
    val examDate: String = "",
    val priority: String = PriorityLevel.MEDIUM.name,
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val subjectId: String = "",
    val subjectName: String = "",
    val taskType: String = TaskType.TASK.name,
    val priority: String = PriorityLevel.MEDIUM.name,
    val difficulty: String = DifficultyLevel.MEDIUM.name,
    val estimatedMinutes: Long = 30L,
    val dueDate: String = "",
    val scheduledDate: String = "",
    val scheduledStartMinutes: Long? = null,
    val scheduledDurationMinutes: Long? = null,
    val reminderMinutesBefore: Long? = null,
    val recurrence: String = RecurrenceType.NONE.name,
    val status: String = TaskStatus.PENDING.name,
    val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudySchedule(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val scheduleType: String = ScheduleType.STUDY_ROUTINE.name,
    val subjectName: String = "",
    val linkedBlocklistId: String = "",
    val daysOfWeek: List<Long> = listOf(1L, 2L, 3L, 4L, 5L),
    val startMinutes: Long = 1020L,
    val durationMinutes: Long = 60L,
    val disciplineMode: String = DisciplineMode.MANUAL.name,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subjectId: String = "",
    val subjectName: String = "General Study",
    val taskId: String = "",
    val taskTitle: String = "",
    val plannedMinutes: Long = 25L,
    val actualMinutes: Long = 0L,
    val breakMinutes: Long = 5L,
    val disciplineMode: String = DisciplineMode.MANUAL.name,
    val timerMode: String = FocusTimerMode.POMODORO.name,
    val cycleCount: Long = 1L,
    val ambientPreset: String = AmbientPreset.SILENT.name,
    val roomId: String = "",
    val strictCompleted: Boolean = false,
    val distractionAttempts: Long = 0L,
    val note: String = "",
    val stampCode: String = "",
    val status: String = SessionStatus.COMPLETED.name,
    val dateKey: String = "",
    val startedAt: Timestamp? = null,
    val endedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActiveTimerSync(
    @DocumentId val id: String = "",
    val userId: String = "",
    val phase: String = "IDLE",
    val timerMode: String = FocusTimerMode.POMODORO.name,
    val subjectName: String = "General Study",
    val plannedSeconds: Long = 0L,
    val pausedRemainingSeconds: Long? = null,
    val endsAtEpochMs: Long? = null,
    val roomId: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppBlocklist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = BlockCategory.SOCIAL.name,
    val packageNames: List<String> = emptyList(),
    val dailyLimitMinutes: Long = 30L,
    val cooldownSeconds: Long = 15L,
    val strictLockEnabled: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockingEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val blocklistName: String = "",
    val targetLabel: String = "",
    val eventType: String = BlockingEventType.BLOCKED.name,
    val exceptionMinutes: Long? = null,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebsiteBlocklist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mode: String = WebListMode.BLOCKLIST.name,
    val category: String = WebCategory.SOCIAL.name,
    val domains: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class YouTubeAllowlistEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = YouTubeEntryType.VIDEO.name,
    val externalId: String = "",
    val title: String = "",
    val channelTitle: String = "",
    val subjectName: String = "",
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScreenTimeDaily(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val totalScreenMinutes: Long = 0L,
    val studyAppsMinutes: Long = 0L,
    val distractionMinutes: Long = 0L,
    val topDistractionCategory: String = "",
    val distractionAttemptsCount: Long? = null,
    val goalMet: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class XpEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val amount: Long = 0L,
    val source: String = XpSource.FOCUS.name,
    val description: String = "",
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Achievement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val title: String = "",
    val progressCurrent: Long = 0L,
    val progressTarget: Long = 1L,
    val unlocked: Boolean = false,
    val unlockedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InAppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "WELLBEING",
    val title: String = "",
    val body: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = AiMode.TUTOR.name,
    val title: String = "",
    val subjectName: String = "",
    val preview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "USER",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyArtifact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artifactType: String = ArtifactType.SUMMARY.name,
    val title: String = "",
    val subjectName: String = "",
    val payloadText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// --- Social / Multiplayer Models ---

@Keep
@IgnoreExtraProperties
data class FocusRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val title: String = "",
    val description: String = "",
    val visibility: String = RoomVisibility.PUBLIC.name,
    val inviteCode: String = "",
    val examTag: String = "",
    val maxMembers: Long = 12L,
    val memberCount: Long = 1L,
    val memberUids: List<String> = emptyList(),
    val status: String = RoomStatus.LOBBY.name,
    val targetMinutes: Long = 25L,
    val groupGoalMinutes: Long = 120L,
    val totalFocusedMinutes: Long = 0L,
    val sessionEndsAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val role: String = "MEMBER",
    val focusStatus: String = ParticipantFocusStatus.READY.name,
    val minutesThisSession: Long = 0L,
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val focusMinutes: Long = 0L,
    val sessionsCompleted: Long = 0L,
    val streakDays: Long = 0L,
    val examTag: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DuoPair(
    @DocumentId val id: String = "",
    val inviteCode: String = "",
    val status: String = "WAITING",
    val memberUids: List<String> = emptyList(),
    val hostUid: String = "",
    val hostName: String = "",
    val hostPhotoUrl: String = "",
    val hostFocusStatus: String = ParticipantFocusStatus.READY.name,
    val hostFocusEndsAtEpochMs: Long = 0L,
    val hostTodayMinutes: Long = 0L,
    val hostLastDateKey: String = "",
    val guestUid: String = "",
    val guestName: String = "",
    val guestPhotoUrl: String = "",
    val guestFocusStatus: String = ParticipantFocusStatus.READY.name,
    val guestFocusEndsAtEpochMs: Long = 0L,
    val guestTodayMinutes: Long = 0L,
    val guestLastDateKey: String = "",
    val dailyGoalMinutes: Long = 15L,
    val streakDays: Long = 0L,
    val longestStreak: Long = 0L,
    val lastBothMetDate: String = "",
    val lastWaveByUid: String = "",
    val lastWaveByName: String = "",
    val lastWaveAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomWave(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val createdAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

// Shared UI state wrapper
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
