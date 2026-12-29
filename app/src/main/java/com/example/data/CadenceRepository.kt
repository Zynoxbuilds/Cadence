package com.example.data

import com.example.core.DateUtils
import com.example.domain.GamificationEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class CadenceRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync your study data.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleStreamErrors(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- Real-Time Streams ---

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeSubjects(): Flow<List<Subject>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/subjects"
        emitAll(
            userDoc(uid).collection("subjects").snapshots()
                .map { snap ->
                    snap.toObjects(Subject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.archived }
                        .sortedBy { it.name.lowercase() }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeTasks(): Flow<List<StudyTask>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tasks"
        emitAll(
            userDoc(uid).collection("tasks").snapshots()
                .map { snap ->
                    snap.toObjects(StudyTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<StudyTask> { if (it.status == TaskStatus.COMPLETED.name) 1 else 0 }
                                .thenBy { it.scheduledDate.ifBlank { it.dueDate.ifBlank { "9999-12-31" } } }
                                .thenBy { it.scheduledStartMinutes ?: 9999L }
                        )
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeFocusSessions(): Flow<List<FocusSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/focusSessions"
        emitAll(
            userDoc(uid).collection("focusSessions").snapshots()
                .map { snap ->
                    snap.toObjects(FocusSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.endedAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeScreenTimeDaily(): Flow<List<ScreenTimeDaily>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/screenTimeDaily"
        emitAll(
            userDoc(uid).collection("screenTimeDaily").snapshots()
                .map { snap ->
                    snap.toObjects(ScreenTimeDaily::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dateKey }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeXpEvents(): Flow<List<XpEvent>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/xpEvents"
        emitAll(
            userDoc(uid).collection("xpEvents").snapshots()
                .map { snap ->
                    snap.toObjects(XpEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeAchievements(): Flow<List<Achievement>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/achievements"
        emitAll(
            userDoc(uid).collection("achievements").snapshots()
                .map { snap ->
                    snap.toObjects(Achievement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.unlocked }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeAiConversations(): Flow<List<AiConversation>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/aiConversations"
        emitAll(
            userDoc(uid).collection("aiConversations").snapshots()
                .map { snap ->
                    snap.toObjects(AiConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeAiMessages(convId: String): Flow<List<AiMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/aiConversations/$convId/messages"
        emitAll(
            userDoc(uid).collection("aiConversations").document(convId)
                .collection("messages").snapshots()
                .map { snap ->
                    snap.toObjects(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    fun observeStudyArtifacts(): Flow<List<StudyArtifact>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/studyArtifacts"
        emitAll(
            userDoc(uid).collection("studyArtifacts").snapshots()
                .map { snap ->
                    snap.toObjects(StudyArtifact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(uid, path)
        )
    }

    // --- Profile Mutations ---

    suspend fun createOrCompleteOnboarding(
        displayName: String,
        academicLevel: AcademicLevel,
        dailyGoalMinutes: Int,
        weeklyGoalMinutes: Int = dailyGoalMinutes * 5,
        dailyScreenTimeGoalMinutes: Int = 180,
        schoolStartHour: Int,
        schoolEndHour: Int,
        wakeUpMinutes: Int = 450,
        focusDaysOfWeek: List<Long> = listOf(1L, 2L, 3L, 4L, 5L),
        preferredWindow: StudyWindow,
        defaultDisciplineMode: DisciplineMode,
        initialSubjects: List<String>,
        onboardingGoals: List<String> = emptyList(),
        tutorialCompleted: Boolean = true
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim().ifBlank { "Student" }.take(80)
            val safeGoals = onboardingGoals.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(10)
            val safeDays = focusDaysOfWeek.filter { it in 1L..7L }.distinct().ifEmpty { listOf(1L, 2L, 3L, 4L, 5L) }
            val existing = userDoc(uid).get().await()
            if (existing.exists()) {
                userDoc(uid).update(
                    mapOf(
                        "displayName" to cleanName,
                        "academicLevel" to academicLevel.name,
                        "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(15, 600).toLong(),
                        "weeklyGoalMinutes" to weeklyGoalMinutes.coerceIn(60, 4200).toLong(),
                        "dailyScreenTimeGoalMinutes" to dailyScreenTimeGoalMinutes.coerceIn(30, 720).toLong(),
                        "schoolStartHour" to schoolStartHour.coerceIn(0, 23).toLong(),
                        "schoolEndHour" to schoolEndHour.coerceIn(0, 23).toLong(),
                        "wakeUpMinutes" to wakeUpMinutes.coerceIn(0, 1439).toLong(),
                        "focusStartHour" to schoolStartHour.coerceIn(0, 23).toLong(),
                        "focusEndHour" to schoolEndHour.coerceIn(0, 23).toLong(),
                        "focusDaysOfWeek" to safeDays,
                        "preferredStudyWindow" to preferredWindow.name,
                        "defaultDisciplineMode" to defaultDisciplineMode.name,
                        "onboardingGoals" to safeGoals,
                        "tutorialCompleted" to tutorialCompleted,
                        "onboardingComplete" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "academicLevel" to academicLevel.name,
                    "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(15, 600).toLong(),
                    "weeklyGoalMinutes" to weeklyGoalMinutes.coerceIn(60, 4200).toLong(),
                    "dailyScreenTimeGoalMinutes" to dailyScreenTimeGoalMinutes.coerceIn(30, 720).toLong(),
                    "schoolStartHour" to schoolStartHour.coerceIn(0, 23).toLong(),
                    "schoolEndHour" to schoolEndHour.coerceIn(0, 23).toLong(),
                    "wakeUpMinutes" to wakeUpMinutes.coerceIn(0, 1439).toLong(),
                    "focusStartHour" to schoolStartHour.coerceIn(0, 23).toLong(),
                    "focusEndHour" to schoolEndHour.coerceIn(0, 23).toLong(),
                    "focusDaysOfWeek" to safeDays,
                    "preferredStudyWindow" to preferredWindow.name,
                    "themeMode" to ThemeMode.LIGHT.name,
                    "themeId" to CadenceThemeId.DAYLIGHT_PAPER.name,
                    "defaultDisciplineMode" to defaultDisciplineMode.name,
                    "shareScreenTimeTotals" to false,
                    "focusNotificationsEnabled" to true,
                    "nudgeNotificationsEnabled" to true,
                    "xpTotal" to 0L,
                    "level" to 1L,
                    "currentStreak" to 0L,
                    "longestStreak" to 0L,
                    "streakFreezesAvailable" to 2L,
                    "onboardingGoals" to safeGoals,
                    "tutorialCompleted" to tutorialCompleted,
                    "onboardingComplete" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }

            // Seed starter subjects selected during onboarding
            val palette = SubjectColorKey.entries
            initialSubjects.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(8)
                .forEachIndexed { idx, subjectName ->
                    val subRef = userDoc(uid).collection("subjects").document()
                    subRef.set(
                        mapOf(
                            "userId" to uid,
                            "name" to subjectName.take(60),
                            "colorKey" to palette[idx % palette.size].name,
                            "weeklyTargetMinutes" to (dailyGoalMinutes.coerceIn(30, 300) * 2).toLong(),
                            "priority" to if (idx < 2) PriorityLevel.HIGH.name else PriorityLevel.MEDIUM.name,
                            "archived" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(updates: Map<String, Any>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val allowed = updates.filterKeys {
                it in setOf(
                    "displayName", "academicLevel", "dailyGoalMinutes", "weeklyGoalMinutes",
                    "dailyScreenTimeGoalMinutes", "schoolStartHour", "schoolEndHour",
                    "wakeUpMinutes", "focusStartHour", "focusEndHour", "focusDaysOfWeek",
                    "preferredStudyWindow", "themeMode", "themeId", "timerStyle", "defaultFocusMode",
                    "pomodoroCycles", "shortBreakMinutes", "longBreakMinutes",
                    "ambientPreset", "soundEnabled", "hapticsEnabled",
                    "defaultDisciplineMode", "shareScreenTimeTotals", "socialOptIn",
                    "focusNotificationsEnabled", "nudgeNotificationsEnabled",
                    "tutorialCompleted", "onboardingGoals", "customActivities", "blockedUserIds"
                )
            }.toMutableMap()
            allowed["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).update(allowed).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Subject CRUD ---

    suspend fun addSubject(
        name: String,
        colorKey: SubjectColorKey,
        weeklyTargetMinutes: Int,
        priority: PriorityLevel,
        examDate: String = ""
    ): Result<Unit> {
        var path = "users/unknown/subjects"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Subject name is required." }
            val ref = userDoc(uid).collection("subjects").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "colorKey" to colorKey.name,
                "weeklyTargetMinutes" to weeklyTargetMinutes.coerceIn(0, 2400).toLong(),
                "examDate" to examDate.take(10).takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) },
                "priority" to priority.name,
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSubject(subjectId: String): Result<Unit> {
        var path = "users/unknown/subjects/$subjectId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("subjects").document(subjectId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Task CRUD & Smart Schedule ---

    suspend fun addTask(
        title: String,
        notes: String = "",
        subjectId: String = "",
        subjectName: String = "",
        taskType: TaskType = TaskType.TASK,
        priority: PriorityLevel = PriorityLevel.MEDIUM,
        difficulty: DifficultyLevel = DifficultyLevel.MEDIUM,
        estimatedMinutes: Int = 30,
        dueDate: String = "",
        scheduledDate: String = DateUtils.todayKey(),
        scheduledStartMinutes: Int? = null,
        recurrence: RecurrenceType = RecurrenceType.NONE
    ): Result<String> {
        var path = "users/unknown/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(140)
            require(cleanTitle.isNotEmpty()) { "Title cannot be empty." }
            val ref = userDoc(uid).collection("tasks").document()
            path = ref.path
            val validDue = dueDate.takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }
            val validSched = scheduledDate.takeIf { it.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")) }
            val est = estimatedMinutes.coerceIn(5, 600).toLong()
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to cleanTitle,
                "notes" to notes.trim().take(1000).ifBlank { null },
                "subjectId" to subjectId.take(128).ifBlank { null },
                "subjectName" to subjectName.take(60).ifBlank { null },
                "taskType" to taskType.name,
                "priority" to priority.name,
                "difficulty" to difficulty.name,
                "estimatedMinutes" to est,
                "dueDate" to validDue,
                "scheduledDate" to validSched,
                "scheduledStartMinutes" to scheduledStartMinutes?.coerceIn(0, 1439)?.toLong(),
                "scheduledDurationMinutes" to (if (scheduledStartMinutes != null) est.coerceAtMost(480L) else null),
                "recurrence" to recurrence.name,
                "status" to TaskStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompletion(
        task: StudyTask,
        profile: UserProfile?,
        xpEarnedToday: Int
    ): Result<Int> {
        var path = "users/unknown/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(task.id)
            path = ref.path
            val markingDone = TaskStatus.safeParse(task.status) != TaskStatus.COMPLETED
            val updates = mutableMapOf<String, Any>(
                "status" to if (markingDone) TaskStatus.COMPLETED.name else TaskStatus.PENDING.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (markingDone) {
                updates["completedAt"] = FieldValue.serverTimestamp()
            }
            ref.update(updates).await()

            var granted = 0
            if (markingDone && profile != null) {
                val (xp, newTotal) = GamificationEngine.computeTaskReward(profile, xpEarnedToday)
                granted = xp
                if (xp > 0) {
                    awardXpAndProfileUpdate(
                        uid = uid,
                        profileUpdates = mapOf(
                            "xpTotal" to newTotal,
                            "level" to GamificationEngine.levelForXp(newTotal),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ),
                        amount = xp,
                        source = XpSource.TASK,
                        description = "Completed: ${task.title.take(80)}"
                    )
                }
            }
            Result.success(granted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyScheduledSlot(
        taskId: String,
        scheduledDate: String,
        startMinutes: Int,
        durationMinutes: Int
    ): Result<Unit> {
        var path = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.update(
                mapOf(
                    "scheduledDate" to scheduledDate,
                    "scheduledStartMinutes" to startMinutes.coerceIn(0, 1439).toLong(),
                    "scheduledDurationMinutes" to durationMinutes.coerceIn(5, 480).toLong(),
                    "status" to TaskStatus.PENDING.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var path = "users/unknown/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Focus Sessions & Healthy XP ---

    suspend fun logFocusSession(
        subjectId: String,
        subjectName: String,
        taskId: String,
        taskTitle: String,
        plannedMinutes: Int,
        actualMinutes: Int,
        breakMinutes: Int,
        disciplineMode: DisciplineMode,
        distractionAttempts: Int,
        note: String,
        completed: Boolean,
        profile: UserProfile?,
        xpEarnedToday: Int,
        allSessionsCount: Int,
        shieldSessionsCount: Int,
        stampCode: String = "",
        totalMinutesBefore: Int = 0
    ): Result<Int> {
        var path = "users/unknown/focusSessions"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("focusSessions").document()
            path = ref.path
            val today = DateUtils.todayKey()
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "subjectId" to subjectId.take(128).ifBlank { null },
                "subjectName" to subjectName.trim().ifBlank { "Study" }.take(60),
                "taskId" to taskId.take(128).ifBlank { null },
                "taskTitle" to taskTitle.take(140).ifBlank { null },
                "plannedMinutes" to plannedMinutes.coerceIn(1, 360).toLong(),
                "actualMinutes" to actualMinutes.coerceIn(0, 360).toLong(),
                "breakMinutes" to breakMinutes.coerceIn(0, 60).toLong(),
                "disciplineMode" to disciplineMode.name,
                "distractionAttempts" to distractionAttempts.coerceIn(0, 999).toLong(),
                "note" to note.trim().take(600).ifBlank { null },
                "stampCode" to stampCode.trim().take(24).ifBlank { null },
                "status" to if (completed) SessionStatus.COMPLETED.name else SessionStatus.CANCELLED.name,
                "dateKey" to today,
                "startedAt" to FieldValue.serverTimestamp(),
                "endedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()

            var granted = 0
            if (completed && GamificationEngine.qualifiesForRewards(actualMinutes) && profile != null) {
                val reward = GamificationEngine.computeFocusReward(
                    profile = profile,
                    minutesFocused = actualMinutes,
                    xpAlreadyEarnedToday = xpEarnedToday,
                    todayKey = today
                )
                granted = reward.grantedXp
                val profileUpdate = mapOf(
                    "xpTotal" to reward.newTotalXp,
                    "level" to reward.newLevel,
                    "currentStreak" to reward.newStreak,
                    "longestStreak" to reward.newLongestStreak,
                    "streakFreezesAvailable" to reward.remainingFreezes,
                    "lastActiveDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                awardXpAndProfileUpdate(
                    uid = uid,
                    profileUpdates = profileUpdate,
                    amount = reward.grantedXp,
                    source = XpSource.FOCUS,
                    description = "Focused ${actualMinutes}m on ${subjectName.take(50)}"
                )

                // Update all botanical rhythm, craft & shield medals
                val newSessionCount = allSessionsCount + 1
                val newTotalMinutes = totalMinutesBefore + actualMinutes
                val currentHour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                upsertAchievement(uid, "FIRST_FOCUS", "First Focus Block", newSessionCount, 1)
                upsertAchievement(uid, "STEADY_THREE", "3-Day Rhythm", reward.newStreak.toInt(), 3)
                upsertAchievement(uid, "WEEK_CONSISTENCY", "Weekly Cadence", reward.newStreak.toInt(), 7)
                upsertAchievement(uid, "FORTNIGHT_ROOT", "14-Day Root", reward.newStreak.toInt(), 14)
                upsertAchievement(uid, "MONTH_CANOPY", "30-Day Canopy", reward.newStreak.toInt(), 30)
                if (currentHour < 9) {
                    upsertAchievement(uid, "DAWN_STARTER", "Dawn Starter", 1, 1)
                }
                upsertAchievement(uid, "FIRST_HOUR", "First Hour", newTotalMinutes, 60)
                upsertAchievement(uid, "TEN_DEEP_HOURS", "Ten Deep Hours", newTotalMinutes, 600)
                upsertAchievement(uid, "CENTURY_SCHOLAR", "Century Scholar", newSessionCount, 100)
                if (disciplineMode != DisciplineMode.MANUAL) {
                    upsertAchievement(uid, "DISTRACTION_SHIELD", "Calm Shield", shieldSessionsCount + 1, 5)
                }
            }
            Result.success(granted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun awardXpAndProfileUpdate(
        uid: String,
        profileUpdates: Map<String, Any>,
        amount: Int,
        source: XpSource,
        description: String
    ) {
        userDoc(uid).update(profileUpdates).await()
        if (amount > 0) {
            val xpRef = userDoc(uid).collection("xpEvents").document()
            xpRef.set(
                mapOf(
                    "userId" to uid,
                    "amount" to amount.coerceIn(1, 500).toLong(),
                    "source" to source.name,
                    "description" to description.take(140),
                    "dateKey" to DateUtils.todayKey(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun awardUrgeResistedXp(
        profile: UserProfile?,
        xpEarnedToday: Int,
        targetLabel: String
    ): Result<Int> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = userDoc(uid).path
            if (profile == null) return Result.success(0)
            val (xp, newTotal) = GamificationEngine.computeUrgeResistedReward(profile, xpEarnedToday)
            if (xp > 0) {
                awardXpAndProfileUpdate(
                    uid = uid,
                    profileUpdates = mapOf(
                        "xpTotal" to newTotal,
                        "level" to GamificationEngine.levelForXp(newTotal),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    amount = xp,
                    source = XpSource.CHALLENGE,
                    description = "Resisted urge: ${targetLabel.trim().ifBlank { "Distraction" }.take(80)}"
                )
            }
            Result.success(xp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAchievement(
        uid: String,
        code: String,
        title: String,
        current: Int,
        target: Int
    ) {
        val docRef = userDoc(uid).collection("achievements").document("ach_${code.lowercase()}")
        val snap = docRef.get().await()
        val clamped = current.coerceIn(0, target)
        val unlocked = clamped >= target
        if (snap.exists()) {
            val updates = mutableMapOf<String, Any>(
                "progressCurrent" to clamped.toLong(),
                "unlocked" to unlocked,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (unlocked && snap.get("unlockedAt") == null) {
                updates["unlockedAt"] = FieldValue.serverTimestamp()
            }
            docRef.update(updates).await()
        } else {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "code" to code.take(60),
                "title" to title.take(80),
                "progressCurrent" to clamped.toLong(),
                "progressTarget" to target.coerceAtLeast(1).toLong(),
                "unlocked" to unlocked,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (unlocked) payload["unlockedAt"] = FieldValue.serverTimestamp()
            docRef.set(payload).await()
        }
    }

    // --- Opt-in Screen-Time Daily Summary ---

    suspend fun syncDailyScreenTimeSummary(
        dateKey: String,
        totalMinutes: Int,
        studyMinutes: Int,
        distractionMinutes: Int,
        topCategory: String
    ): Result<Unit> {
        var path = "users/unknown/screenTimeDaily/$dateKey"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("screenTimeDaily").document(dateKey)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "totalScreenMinutes" to totalMinutes.coerceIn(0, 1440).toLong(),
                    "studyAppsMinutes" to studyMinutes.coerceIn(0, 1440).toLong(),
                    "distractionMinutes" to distractionMinutes.coerceIn(0, 1440).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (topCategory.isNotBlank()) updates["topDistractionCategory"] = topCategory.take(60)
                ref.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "totalScreenMinutes" to totalMinutes.coerceIn(0, 1440).toLong(),
                    "studyAppsMinutes" to studyMinutes.coerceIn(0, 1440).toLong(),
                    "distractionMinutes" to distractionMinutes.coerceIn(0, 1440).toLong(),
                    "topDistractionCategory" to topCategory.take(60).ifBlank { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- AI Conversations & Study Artifacts ---

    suspend fun saveAiExchange(
        existingConvId: String?,
        mode: AiMode,
        subjectName: String,
        userPrompt: String,
        modelReply: String
    ): Result<String> {
        var path = "users/unknown/aiConversations"
        return try {
            val uid = requireUserId()
            val convRef = if (!existingConvId.isNullOrBlank()) {
                userDoc(uid).collection("aiConversations").document(existingConvId)
            } else {
                userDoc(uid).collection("aiConversations").document()
            }
            path = convRef.path
            val snap = convRef.get().await()
            if (snap.exists()) {
                convRef.update(
                    mapOf(
                        "preview" to modelReply.replace("\n", " ").take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "mode" to mode.name,
                    "title" to userPrompt.trim().take(80).ifBlank { "${mode.label} Session" },
                    "subjectName" to subjectName.take(60).ifBlank { null },
                    "preview" to modelReply.replace("\n", " ").take(200),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                convRef.set(payload).await()
            }

            val userMsgRef = convRef.collection("messages").document()
            userMsgRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to "USER",
                    "content" to userPrompt.take(12000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val modelMsgRef = convRef.collection("messages").document()
            modelMsgRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to "MODEL",
                    "content" to modelReply.take(12000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(convRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudyArtifact(
        artifactType: ArtifactType,
        title: String,
        subjectName: String,
        payloadText: String,
        currentArtifactsCount: Int
    ): Result<Unit> {
        var path = "users/unknown/studyArtifacts"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("studyArtifacts").document()
            path = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "artifactType" to artifactType.name,
                "title" to title.trim().ifBlank { artifactType.label }.take(120),
                "subjectName" to subjectName.take(60).ifBlank { null },
                "payloadText" to payloadText.take(20000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            upsertAchievement(uid, "CURIOUS_MIND", "Active Learner", currentArtifactsCount + 1, 3)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- DPDP Data Export & Full Account Data Deletion ---

    suspend fun buildJsonExport(): Result<String> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val root = JSONObject()
            root.put("exportedAt", DateUtils.fullTodayHeader())
            root.put("platform", "Cadence Android")

            val profileSnap = userDoc(uid).get().await()
            root.put("profile", JSONObject(profileSnap.data ?: emptyMap<String, Any>()))

            val subCollections = listOf(
                "subjects", "tasks", "schedules", "focusSessions",
                "appBlocklists", "blockingEvents", "websiteBlocklists",
                "youtubeAllowlist", "screenTimeDaily", "xpEvents",
                "achievements", "notifications", "studyArtifacts"
            )
            for (name in subCollections) {
                val arr = JSONArray()
                val docs = userDoc(uid).collection(name).get().await()
                docs.documents.forEach { d ->
                    val obj = JSONObject()
                    obj.put("id", d.id)
                    d.data?.forEach { (k, v) -> obj.put(k, v?.toString() ?: "") }
                    arr.put(obj)
                }
                root.put(name, arr)
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val convs = userDoc(uid).collection("aiConversations").get().await()
            for (conv in convs.documents) {
                val msgs = conv.reference.collection("messages").get().await()
                for (m in msgs.documents) m.reference.delete().await()
                conv.reference.delete().await()
            }
            val collections = listOf(
                "subjects", "tasks", "schedules", "focusSessions", "activeTimer",
                "appBlocklists", "blockingEvents", "websiteBlocklists",
                "youtubeAllowlist", "screenTimeDaily", "xpEvents",
                "achievements", "notifications", "studyArtifacts"
            )
            for (name in collections) {
                val docs = userDoc(uid).collection(name).get().await()
                for (d in docs.documents) d.reference.delete().await()
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
