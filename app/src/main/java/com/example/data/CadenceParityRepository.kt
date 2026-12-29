package com.example.data

import com.example.core.DateUtils
import com.example.domain.DisciplineRuleEngine
import com.example.domain.DuoStreakEngine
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
import java.util.Calendar
import java.util.Locale

/**
 * Modular repository handling Cadence v2 parity collections:
 * Schedules, App/Website Blocklists, YouTube Allowlist, Blocking Events,
 * Active Timer Cross-Device Sync, Notifications, Multiplayer Focus Rooms, and Leaderboards.
 */
class CadenceParityRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleStreamErrors(uid: String, path: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, OperationType.LIST, path)
            }
            throw error
        }

    // --- Real-Time Private Parity Streams ---

    fun observeSchedules(): Flow<List<StudySchedule>> = flow {
        val uid = requireUserId()
        emitAll(
            userDoc(uid).collection("schedules").snapshots()
                .map { snap ->
                    snap.toObjects(StudySchedule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.startMinutes }
                }
                .handleStreamErrors(uid, "users/$uid/schedules")
        )
    }

    fun observeAppBlocklists(): Flow<List<AppBlocklist>> = flow {
        val uid = requireUserId()
        emitAll(
            userDoc(uid).collection("appBlocklists").snapshots()
                .map { snap ->
                    snap.toObjects(AppBlocklist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase(Locale.US) }
                }
                .handleStreamErrors(uid, "users/$uid/appBlocklists")
        )
    }

    fun observeBlockingEvents(): Flow<List<BlockingEvent>> = flow {
        val uid = requireUserId()
        emitAll(
            userDoc(uid).collection("blockingEvents").snapshots()
                .map { snap ->
                    snap.toObjects(BlockingEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .take(60)
                }
                .handleStreamErrors(uid, "users/$uid/blockingEvents")
        )
    }

    fun observeWebsiteBlocklists(): Flow<List<WebsiteBlocklist>> = flow {
        val uid = requireUserId()
        emitAll(
            userDoc(uid).collection("websiteBlocklists").snapshots()
                .map { snap ->
                    snap.toObjects(WebsiteBlocklist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase(Locale.US) }
                }
                .handleStreamErrors(uid, "users/$uid/websiteBlocklists")
        )
    }

    fun observeYouTubeAllowlist(): Flow<List<YouTubeAllowlistEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            userDoc(uid).collection("youtubeAllowlist").snapshots()
                .map { snap ->
                    snap.toObjects(YouTubeAllowlistEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(uid, "users/$uid/youtubeAllowlist")
        )
    }

    fun observeNotifications(): Flow<List<InAppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            userDoc(uid).collection("notifications").snapshots()
                .map { snap ->
                    snap.toObjects(InAppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                        .take(30)
                }
                .handleStreamErrors(uid, "users/$uid/notifications")
        )
    }

    // --- Real-Time Social Streams (Public Rooms + Own Joined Private Rooms) ---

    fun observePublicFocusRooms(): Flow<List<FocusRoom>> = flow {
        val uid = requireUserId()
        // Query matches security rule: visibility == 'PUBLIC'
        emitAll(
            db.collection("focusRooms")
                .whereEqualTo("visibility", RoomVisibility.PUBLIC.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FocusRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.memberCount }
                }
                .handleStreamErrors(uid, "focusRooms(PUBLIC)")
        )
    }

    fun observeMyFocusRooms(): Flow<List<FocusRoom>> = flow {
        val uid = requireUserId()
        // Query matches security rule: request.auth.uid in memberUids
        emitAll(
            db.collection("focusRooms")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FocusRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(uid, "focusRooms(member)")
        )
    }

    fun observeRoomParticipants(roomId: String): Flow<List<RoomParticipant>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("focusRooms").document(roomId).collection("participants").snapshots()
                .map { snap ->
                    snap.toObjects(RoomParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.role == "HOST" }
                }
                .handleStreamErrors(uid, "focusRooms/$roomId/participants")
        )
    }

    fun observeLeaderboard(periodKey: String): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboards").document(periodKey).collection("entries").snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.focusMinutes }
                        .take(50)
                }
                .handleStreamErrors(uid, "leaderboards/$periodKey/entries")
        )
    }

    fun observeMyDuoPairs(): Flow<List<DuoPair>> = flow {
        val uid = requireUserId()
        // Query matches security rule: request.auth.uid in resource.data.memberUids
        emitAll(
            db.collection("duoPairs")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DuoPair::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .handleStreamErrors(uid, "duoPairs(member)")
        )
    }

    fun observeRoomWaves(roomId: String): Flow<List<RoomWave>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("focusRooms").document(roomId).collection("waves").snapshots()
                .map { snap ->
                    snap.toObjects(RoomWave::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAtEpochMs }
                        .take(30)
                }
                .handleStreamErrors(uid, "focusRooms/$roomId/waves")
        )
    }

    // --- Schedules ---

    suspend fun addSchedule(
        title: String,
        scheduleType: ScheduleType,
        subjectName: String,
        linkedBlocklistId: String,
        daysOfWeek: List<Int>,
        startMinutes: Int,
        durationMinutes: Int,
        disciplineMode: DisciplineMode
    ): Result<Unit> {
        var path = "users/unknown/schedules"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("schedules").document()
            path = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "title" to title.trim().ifBlank { scheduleType.label }.take(80),
                "scheduleType" to scheduleType.name,
                "subjectName" to subjectName.take(60).ifBlank { null },
                "linkedBlocklistId" to linkedBlocklistId.take(128).ifBlank { null },
                "daysOfWeek" to daysOfWeek.map { it.coerceIn(1, 7).toLong() }.distinct().ifEmpty { listOf(1L, 2L, 3L, 4L, 5L) },
                "startMinutes" to startMinutes.coerceIn(0, 1439).toLong(),
                "durationMinutes" to durationMinutes.coerceIn(10, 720).toLong(),
                "disciplineMode" to disciplineMode.name,
                "enabled" to true,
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

    suspend fun toggleScheduleEnabled(scheduleId: String, enabled: Boolean): Result<Unit> = runCatching {
        val uid = requireUserId()
        userDoc(uid).collection("schedules").document(scheduleId)
            .update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
    }.map { }

    suspend fun deleteSchedule(scheduleId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        userDoc(uid).collection("schedules").document(scheduleId).delete().await()
    }.map { }

    // --- Cross-Device Active Timer Sync ---

    suspend fun syncActiveTimer(state: LocalFocusTimerState): Result<Unit> {
        var path = "users/unknown/activeTimer/current"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("activeTimer").document("current")
            path = ref.path
            val phaseStr = when {
                !state.running -> "IDLE"
                state.paused -> "PAUSED"
                else -> state.phase
            }
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "phase" to phaseStr,
                "timerMode" to state.timerMode,
                "subjectName" to state.subjectName.ifBlank { "General Study" }.take(60),
                "plannedSeconds" to (state.plannedMinutes * 60).coerceIn(0, 21600).toLong(),
                "pausedRemainingSeconds" to (state.remainingMsWhenPaused / 1000L).coerceIn(0L, 21600L),
                "endsAtEpochMs" to state.endEpochMs.coerceAtLeast(0L),
                "roomId" to state.roomId.take(128).ifBlank { null },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- App Blocklists & Events ---

    suspend fun addAppBlocklist(
        name: String,
        category: BlockCategory,
        packageNames: List<String>,
        dailyLimitMinutes: Int,
        cooldownSeconds: Int,
        strictLockEnabled: Boolean
    ): Result<Unit> {
        var path = "users/unknown/appBlocklists"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("appBlocklists").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().ifBlank { "${category.label} Shield" }.take(60),
                    "category" to category.name,
                    "packageNames" to packageNames.distinct().take(80),
                    "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(0, 720).toLong(),
                    "cooldownSeconds" to cooldownSeconds.coerceIn(0, 300).toLong(),
                    "strictLockEnabled" to strictLockEnabled,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAppBlocklist(list: AppBlocklist, active: Boolean, dailyLimitMinutes: Long, packages: List<String>): Result<Unit> = runCatching {
        val uid = requireUserId()
        userDoc(uid).collection("appBlocklists").document(list.id).update(
            mapOf(
                "active" to active,
                "dailyLimitMinutes" to dailyLimitMinutes.coerceIn(0L, 720L),
                "packageNames" to packages.distinct().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }.map { }

    suspend fun deleteAppBlocklist(listId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        userDoc(uid).collection("appBlocklists").document(listId).delete().await()
    }.map { }

    suspend fun logBlockingEvent(
        blocklistName: String,
        targetLabel: String,
        eventType: BlockingEventType,
        exceptionMinutes: Int? = null
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val payload = mapOf<String, Any?>(
            "userId" to uid,
            "blocklistName" to blocklistName.ifBlank { "Shield" }.take(60),
            "targetLabel" to targetLabel.ifBlank { "App" }.take(80),
            "eventType" to eventType.name,
            "exceptionMinutes" to exceptionMinutes?.coerceIn(0, 60)?.toLong(),
            "dateKey" to DateUtils.todayKey(),
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        userDoc(uid).collection("blockingEvents").document().set(payload).await()
    }.map { }

    // --- Website Blocklists ---

    suspend fun addWebsiteBlocklist(
        name: String,
        mode: WebListMode,
        category: WebCategory,
        domains: List<String>,
        keywords: List<String>
    ): Result<Unit> {
        var path = "users/unknown/websiteBlocklists"
        return try {
            val uid = requireUserId()
            val normalizedDomains = domains.map { DisciplineRuleEngine.normalizeDomain(it) }
                .filter { it.isNotBlank() }.distinct().take(150)
            val normalizedKeywords = keywords.map { it.trim().lowercase(Locale.US) }
                .filter { it.isNotBlank() }.distinct().take(50)
            val ref = userDoc(uid).collection("websiteBlocklists").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().ifBlank { category.label }.take(60),
                    "mode" to mode.name,
                    "category" to category.name,
                    "domains" to normalizedDomains,
                    "keywords" to normalizedKeywords,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWebsiteBlocklist(listId: String, active: Boolean): Result<Unit> = runCatching {
        val uid = requireUserId()
        userDoc(uid).collection("websiteBlocklists").document(listId)
            .update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
    }.map { }

    suspend fun deleteWebsiteBlocklist(listId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        userDoc(uid).collection("websiteBlocklists").document(listId).delete().await()
    }.map { }

    // --- YouTube Study Mode Allowlist ---

    suspend fun addYouTubeAllowlistEntry(
        entryType: YouTubeEntryType,
        externalId: String,
        title: String,
        channelTitle: String = "",
        subjectName: String = ""
    ): Result<Unit> {
        var path = "users/unknown/youtubeAllowlist"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("youtubeAllowlist").document()
            path = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "entryType" to entryType.name,
                "externalId" to externalId.trim().take(80),
                "title" to title.trim().ifBlank { "Study Resource" }.take(120),
                "channelTitle" to channelTitle.trim().take(80).ifBlank { null },
                "subjectName" to subjectName.trim().take(60).ifBlank { null },
                "enabled" to true,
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

    suspend fun toggleYouTubeEntry(entryId: String, enabled: Boolean): Result<Unit> = runCatching {
        val uid = requireUserId()
        userDoc(uid).collection("youtubeAllowlist").document(entryId)
            .update(mapOf("enabled" to enabled, "updatedAt" to FieldValue.serverTimestamp())).await()
    }.map { }

    suspend fun deleteYouTubeEntry(entryId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        userDoc(uid).collection("youtubeAllowlist").document(entryId).delete().await()
    }.map { }

    // --- Multiplayer Focus Rooms ---

    suspend fun createFocusRoom(
        hostName: String,
        photoUrl: String?,
        title: String,
        description: String,
        visibility: RoomVisibility,
        examTag: String,
        targetMinutes: Int,
        groupGoalMinutes: Int,
        maxMembers: Int
    ): Result<FocusRoom> {
        var path = "focusRooms"
        return try {
            val uid = requireUserId()
            val code = DisciplineRuleEngine.generateRoomCode()
            val ref = db.collection("focusRooms").document()
            path = ref.path
            val cleanHost = hostName.trim().ifBlank { "Student" }.take(80)
            val payload = mapOf<String, Any?>(
                "hostUid" to uid,
                "hostName" to cleanHost,
                "title" to title.trim().ifBlank { "Focus Room" }.take(80),
                "description" to description.trim().take(240).ifBlank { null },
                "visibility" to visibility.name,
                "inviteCode" to code,
                "examTag" to examTag.trim().take(40).ifBlank { null },
                "maxMembers" to maxMembers.coerceIn(2, 50).toLong(),
                "memberCount" to 1L,
                "memberUids" to listOf(uid),
                "status" to RoomStatus.LOBBY.name,
                "targetMinutes" to targetMinutes.coerceIn(5, 240).toLong(),
                "groupGoalMinutes" to groupGoalMinutes.coerceIn(10, 10000).toLong(),
                "totalFocusedMinutes" to 0L,
                "sessionEndsAtEpochMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()

            val participant = mapOf<String, Any?>(
                "uid" to uid,
                "displayName" to cleanHost,
                "photoUrl" to photoUrl?.take(500)?.ifBlank { null },
                "role" to "HOST",
                "focusStatus" to ParticipantFocusStatus.READY.name,
                "minutesThisSession" to 0L,
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.collection("participants").document(uid).set(participant).await()

            val snap = ref.get().await()
            val created = snap.toObject(FocusRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FocusRoom(id = ref.id, hostUid = uid, hostName = cleanHost, title = title, inviteCode = code)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinPublicRoom(room: FocusRoom, displayName: String, photoUrl: String?): Result<Unit> {
        val path = "focusRooms/${room.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("focusRooms").document(room.id)
            if (uid !in room.memberUids) {
                ref.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "memberCount" to (room.memberCount + 1L).coerceAtMost(room.maxMembers),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val cleanName = displayName.trim().ifBlank { "Student" }.take(80)
            val participant = mapOf<String, Any?>(
                "uid" to uid,
                "displayName" to cleanName,
                "photoUrl" to photoUrl?.take(500)?.ifBlank { null },
                "role" to if (uid == room.hostUid) "HOST" else "MEMBER",
                "focusStatus" to ParticipantFocusStatus.READY.name,
                "minutesThisSession" to 0L,
                "joinedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.collection("participants").document(uid).set(participant).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(room: FocusRoom): Result<Unit> {
        val path = "focusRooms/${room.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("focusRooms").document(room.id)
            ref.collection("participants").document(uid).delete().await()
            if (uid in room.memberUids) {
                ref.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "memberCount" to (room.memberCount - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startRoomSession(roomId: String, minutes: Int): Result<Long> {
        val path = "focusRooms/$roomId"
        return try {
            requireUserId()
            val endsAt = System.currentTimeMillis() + minutes.coerceIn(5, 240) * 60_000L
            db.collection("focusRooms").document(roomId).update(
                mapOf(
                    "status" to RoomStatus.FOCUSING.name,
                    "targetMinutes" to minutes.coerceIn(5, 240).toLong(),
                    "sessionEndsAtEpochMs" to endsAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(endsAt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateParticipantStatus(
        roomId: String,
        displayName: String,
        photoUrl: String?,
        role: String,
        status: ParticipantFocusStatus,
        minutesThisSession: Int
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val payload = mapOf<String, Any?>(
            "uid" to uid,
            "displayName" to displayName.trim().ifBlank { "Student" }.take(80),
            "photoUrl" to photoUrl?.take(500)?.ifBlank { null },
            "role" to role,
            "focusStatus" to status.name,
            "minutesThisSession" to minutesThisSession.coerceIn(0, 360).toLong(),
            "joinedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("focusRooms").document(roomId)
            .collection("participants").document(uid).set(payload).await()
    }.map { }

    suspend fun contributeRoomMinutes(roomId: String, currentTotal: Long, addedMinutes: Int): Result<Unit> = runCatching {
        requireUserId()
        val clampedAdd = addedMinutes.coerceIn(1, 240).toLong()
        db.collection("focusRooms").document(roomId).update(
            mapOf(
                "totalFocusedMinutes" to (currentTotal + clampedAdd),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }.map { }

    suspend fun reportRoomUser(roomId: String, reportedUid: String, reason: String, details: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val payload = mapOf<String, Any?>(
            "reporterUid" to uid,
            "reportedUid" to reportedUid.take(128),
            "reason" to reason.trim().ifBlank { "Inappropriate behavior" }.take(80),
            "details" to details.trim().take(500).ifBlank { null },
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("focusRooms").document(roomId).collection("reports").document().set(payload).await()
    }.map { }

    suspend fun sendRoomWave(
        roomId: String,
        fromName: String,
        toUid: String
    ): Result<Unit> {
        val path = "focusRooms/$roomId/waves"
        return try {
            val uid = requireUserId()
            val payload = mapOf<String, Any>(
                "fromUid" to uid,
                "fromName" to fromName.trim().ifBlank { "Student" }.take(80),
                "toUid" to toUid.take(128),
                "createdAtEpochMs" to System.currentTimeMillis(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("focusRooms").document(roomId).collection("waves").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Shared Duo Streaks (6-Char Invite Code Pairing + Silent Waves) ---

    suspend fun createDuoPair(hostName: String, photoUrl: String?): Result<DuoPair> {
        var path = "duoPairs"
        return try {
            val uid = requireUserId()
            val cleanName = hostName.trim().ifBlank { "Student" }.take(80)
            var chosenCode = DuoStreakEngine.generateDuoCode()
            var ref = db.collection("duoPairs").document(chosenCode)
            // Retry once or twice if a random 6-char code already exists
            repeat(3) {
                val snap = ref.get().await()
                if (!snap.exists()) return@repeat
                chosenCode = DuoStreakEngine.generateDuoCode()
                ref = db.collection("duoPairs").document(chosenCode)
            }
            path = ref.path
            val payload = mapOf<String, Any?>(
                "inviteCode" to chosenCode,
                "status" to "WAITING",
                "memberUids" to listOf(uid),
                "hostUid" to uid,
                "hostName" to cleanName,
                "hostPhotoUrl" to photoUrl?.take(500)?.ifBlank { null },
                "hostFocusStatus" to ParticipantFocusStatus.READY.name,
                "hostFocusEndsAtEpochMs" to 0L,
                "hostTodayMinutes" to 0L,
                "hostLastDateKey" to DateUtils.todayKey(),
                "dailyGoalMinutes" to DuoStreakEngine.DAILY_TARGET_MINUTES.toLong(),
                "streakDays" to 0L,
                "longestStreak" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            val created = ref.get().await()
                .toObject(DuoPair::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: DuoPair(id = chosenCode, inviteCode = chosenCode, hostUid = uid, hostName = cleanName, memberUids = listOf(uid))
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinDuoByCode(rawCode: String, guestName: String, photoUrl: String?): Result<DuoPair> {
        val code = DuoStreakEngine.normalizeDuoCode(rawCode)
        if (!DuoStreakEngine.isValidDuoCode(code)) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character invite code."))
        }
        val path = "duoPairs/$code"
        return try {
            val uid = requireUserId()
            val ref = db.collection("duoPairs").document(code)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No Duo invite matches code $code."))
            }
            val existing = snap.toObject(DuoPair::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Could not read Duo invite."))
            if (uid in existing.memberUids) {
                return Result.success(existing)
            }
            if (existing.status != "WAITING" || existing.memberUids.size >= 2) {
                return Result.failure(IllegalStateException("That Duo code already has two partners."))
            }
            val cleanName = guestName.trim().ifBlank { "Student" }.take(80)
            val updates = mutableMapOf<String, Any>(
                "guestUid" to uid,
                "guestName" to cleanName,
                "guestFocusStatus" to ParticipantFocusStatus.READY.name,
                "guestFocusEndsAtEpochMs" to 0L,
                "guestTodayMinutes" to 0L,
                "guestLastDateKey" to DateUtils.todayKey(),
                "memberUids" to listOf(existing.hostUid, uid),
                "status" to "ACTIVE",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) updates["guestPhotoUrl"] = photoUrl.take(500)
            ref.update(updates).await()
            val updated = ref.get().await()
                .toObject(DuoPair::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: existing.copy(guestUid = uid, guestName = cleanName, status = "ACTIVE", memberUids = listOf(existing.hostUid, uid))
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDuoPresence(
        pair: DuoPair,
        status: ParticipantFocusStatus,
        focusEndsAtEpochMs: Long
    ): Result<Unit> {
        val code = pair.inviteCode.ifBlank { pair.id }
        val path = "duoPairs/$code"
        return try {
            val uid = requireUserId()
            if (uid !in pair.memberUids) return Result.success(Unit)
            val isHost = pair.hostUid == uid
            val updates = if (isHost) {
                mapOf<String, Any>(
                    "hostFocusStatus" to status.name,
                    "hostFocusEndsAtEpochMs" to focusEndsAtEpochMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf<String, Any>(
                    "guestFocusStatus" to status.name,
                    "guestFocusEndsAtEpochMs" to focusEndsAtEpochMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            db.collection("duoPairs").document(code).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun contributeDuoMinutes(pair: DuoPair, addedMinutes: Int): Result<Boolean> {
        val code = pair.inviteCode.ifBlank { pair.id }
        val path = "duoPairs/$code"
        return try {
            val uid = requireUserId()
            if (uid !in pair.memberUids || addedMinutes < 1) return Result.success(false)
            val today = DateUtils.todayKey()
            val yesterday = DateUtils.offsetDateKey(-1)
            val snap = db.collection("duoPairs").document(code).get().await()
            val latest = snap.toObject(DuoPair::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: pair
            val next = DuoStreakEngine.applyFocusContribution(latest, uid, addedMinutes, today, yesterday)
            val updates = mutableMapOf<String, Any>(
                "streakDays" to next.newStreakDays,
                "longestStreak" to next.newLongestStreak,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (latest.hostUid == uid) {
                updates["hostTodayMinutes"] = next.newHostMinutes
                updates["hostLastDateKey"] = next.newHostDateKey
                updates["hostFocusStatus"] = ParticipantFocusStatus.DONE.name
                updates["hostFocusEndsAtEpochMs"] = 0L
            } else {
                updates["guestTodayMinutes"] = next.newGuestMinutes
                updates["guestLastDateKey"] = next.newGuestDateKey
                updates["guestFocusStatus"] = ParticipantFocusStatus.DONE.name
                updates["guestFocusEndsAtEpochMs"] = 0L
            }
            if (next.newLastBothMetDate.isNotBlank()) {
                updates["lastBothMetDate"] = next.newLastBothMetDate
            }
            db.collection("duoPairs").document(code).update(updates).await()
            Result.success(next.justCompletedDuoDay)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDuoWave(pair: DuoPair, senderName: String): Result<Unit> {
        val code = pair.inviteCode.ifBlank { pair.id }
        val path = "duoPairs/$code"
        return try {
            val uid = requireUserId()
            val now = System.currentTimeMillis()
            val cleanSender = senderName.trim().substringBefore(' ').ifBlank { "Partner" }.take(80)
            db.collection("duoPairs").document(code).update(
                mapOf(
                    "lastWaveByUid" to uid,
                    "lastWaveByName" to cleanSender,
                    "lastWaveAtEpochMs" to now,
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

    suspend fun leaveDuoPair(pair: DuoPair): Result<Unit> {
        val code = pair.inviteCode.ifBlank { pair.id }
        val path = "duoPairs/$code"
        return try {
            requireUserId()
            db.collection("duoPairs").document(code).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Leaderboards (Bounded Monotonic Owner Updates) ---

    suspend fun recordLeaderboardSession(
        displayName: String,
        photoUrl: String?,
        addedMinutes: Int,
        streakDays: Int,
        examTag: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val safeMinutes = addedMinutes.coerceIn(1, 240).toLong()
        val periods = listOf("global_all", currentWeeklyLeaderboardKey())
        val cleanName = displayName.trim().ifBlank { "Student" }.take(80)

        for (period in periods) {
            val ref = db.collection("leaderboards").document(period).collection("entries").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                val curMin = (snap.getLong("focusMinutes") ?: 0L).coerceAtLeast(0L)
                val curSess = (snap.getLong("sessionsCompleted") ?: 0L).coerceAtLeast(0L)
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "focusMinutes" to curMin + safeMinutes,
                    "sessionsCompleted" to curSess + 1L,
                    "streakDays" to streakDays.coerceIn(0, 10000).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) updates["photoUrl"] = photoUrl.take(500)
                if (examTag.isNotBlank()) updates["examTag"] = examTag.take(40)
                ref.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "uid" to uid,
                    "displayName" to cleanName,
                    "photoUrl" to photoUrl?.take(500)?.ifBlank { null },
                    "focusMinutes" to safeMinutes,
                    "sessionsCompleted" to 1L,
                    "streakDays" to streakDays.coerceIn(0, 10000).toLong(),
                    "examTag" to examTag.take(40).ifBlank { null },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
        }
    }.map { }

    companion object {
        fun currentWeeklyLeaderboardKey(): String {
            val cal = Calendar.getInstance()
            val year = cal.get(Calendar.YEAR)
            val week = cal.get(Calendar.WEEK_OF_YEAR)
            return String.format(Locale.US, "weekly_%04d_W%02d", year, week)
        }
    }
}
