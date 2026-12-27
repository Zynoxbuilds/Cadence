package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DateUtils
import com.example.data.AiConversation
import com.example.data.AiMode
import com.example.data.AiNotesResult
import com.example.data.AiPlanItem
import com.example.data.AiStudyRepository
import com.example.data.ArtifactType
import com.example.data.BlockingEvent
import com.example.data.CadenceRepository
import com.example.data.FocusSession
import com.example.data.LocalPreferences
import com.example.data.StudyArtifact
import com.example.data.StudyTask
import com.example.data.TaskStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.domain.CoachBriefingEngine
import com.example.domain.DisciplineRuleEngine
import com.example.domain.WeeklyBriefing
import com.example.system.UsageSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val AI_VM_TAG = "AiAssistantVM"

data class ChatTurn(
    val role: String, // USER or MODEL
    val content: String,
    val streaming: Boolean = false
)

class AiAssistantViewModel(
    private val aiRepository: AiStudyRepository,
    private val cadenceRepository: CadenceRepository,
    private val localPrefs: LocalPreferences? = null
) : ViewModel() {

    private val _selectedMode = MutableStateFlow(AiMode.COACH)
    val selectedMode: StateFlow<AiMode> = _selectedMode.asStateFlow()

    private val _chatTurns = MutableStateFlow<List<ChatTurn>>(emptyList())
    val chatTurns: StateFlow<List<ChatTurn>> = _chatTurns.asStateFlow()

    private val _chatState = MutableStateFlow<UiState<String>>(UiState.Success(""))
    val chatState: StateFlow<UiState<String>> = _chatState.asStateFlow()

    private val _notesState = MutableStateFlow<UiState<AiNotesResult>?>(null)
    val notesState: StateFlow<UiState<AiNotesResult>?> = _notesState.asStateFlow()

    private val _planState = MutableStateFlow<UiState<Pair<String, List<AiPlanItem>>>?>(null)
    val planState: StateFlow<UiState<Pair<String, List<AiPlanItem>>>?> = _planState.asStateFlow()

    private val _briefingState = MutableStateFlow<UiState<WeeklyBriefing>?>(null)
    val briefingState: StateFlow<UiState<WeeklyBriefing>?> = _briefingState.asStateFlow()

    private val _addedPlanKeys = MutableStateFlow<Set<String>>(emptySet())
    val addedPlanKeys: StateFlow<Set<String>> = _addedPlanKeys.asStateFlow()

    private val _dailyTipState = MutableStateFlow<UiState<String>?>(null)
    val dailyTipState: StateFlow<UiState<String>?> = _dailyTipState.asStateFlow()

    init {
        if (localPrefs != null) {
            viewModelScope.launch {
                localPrefs.cachedBriefingJsonFlow.collect { raw ->
                    if (_briefingState.value == null && raw.isNotBlank()) {
                        CoachBriefingEngine.decodeBriefing(raw)?.let { decoded ->
                            _briefingState.value = UiState.Success(decoded)
                        }
                    }
                }
            }
        }
    }

    val savedConversations: StateFlow<List<AiConversation>> =
        cadenceRepository.observeAiConversations()
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedArtifacts: StateFlow<List<StudyArtifact>> =
        cadenceRepository.observeStudyArtifacts()
            .catch { error ->
                val fs = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fs == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var activeConvId: String? = null
    private var lastRequestMs: Long = 0L

    fun selectMode(mode: AiMode) {
        if (_selectedMode.value == mode) return
        _selectedMode.value = mode
        activeConvId = null
        _chatTurns.value = emptyList()
        _chatState.value = UiState.Success("")
    }

    fun startNewChat() {
        activeConvId = null
        _chatTurns.value = emptyList()
        _chatState.value = UiState.Success("")
    }

    private fun checkRateLimit(): Boolean {
        val now = System.currentTimeMillis()
        if (now - lastRequestMs < 1500L) return false
        lastRequestMs = now
        return true
    }

    fun markPlanBlockAdded(item: AiPlanItem) {
        _addedPlanKeys.value = _addedPlanKeys.value + CoachBriefingEngine.blockKey(item)
    }

    fun sendTutorOrCoachMessage(
        message: String,
        profile: UserProfile?,
        subjectName: String,
        sessions: List<FocusSession>,
        tasks: List<StudyTask>,
        blockingEvents: List<BlockingEvent> = emptyList(),
        usageSnapshot: UsageSnapshot? = null
    ) {
        val trimmed = message.trim()
        if (trimmed.isEmpty() || !checkRateLimit()) return

        val mode = _selectedMode.value
        val existingHistory = _chatTurns.value.map { it.role to it.content }
        _chatTurns.value = _chatTurns.value + ChatTurn("USER", trimmed) + ChatTurn("MODEL", "", streaming = true)
        _chatState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val reply = if (mode == AiMode.COACH) {
                    val context = buildTelemetrySummary(profile, sessions, tasks, blockingEvents, usageSnapshot)
                    aiRepository.streamCoachInsight(context, trimmed) { partial ->
                        replaceLastModelTurn(partial, streaming = true)
                    }
                } else {
                    aiRepository.streamTutorReply(
                        academicLevel = profile?.academicLevel ?: "HIGH_SCHOOL",
                        subjectName = subjectName,
                        history = existingHistory,
                        userMessage = trimmed
                    ) { partial ->
                        replaceLastModelTurn(partial, streaming = true)
                    }
                }

                if (reply.isBlank()) {
                    dropLastEmptyStreamingTurn()
                    _chatState.value = UiState.Error("The AI assistant returned an empty reply. Please try again.")
                    return@launch
                }

                replaceLastModelTurn(reply, streaming = false)
                _chatState.value = UiState.Success(reply)

                // Persist conversation in Firestore
                val savedId = cadenceRepository.saveAiExchange(
                    existingConvId = activeConvId,
                    mode = mode,
                    subjectName = subjectName,
                    userPrompt = trimmed,
                    modelReply = reply
                )
                savedId.onSuccess { activeConvId = it }
            } catch (e: TimeoutCancellationException) {
                dropLastEmptyStreamingTurn()
                Log.e(AI_VM_TAG, "AI chat timed out", e)
                _chatState.value = UiState.Error("Request timed out. Check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                dropLastEmptyStreamingTurn()
                Log.e(AI_VM_TAG, "AI chat failed", e)
                _chatState.value = UiState.Error(e.localizedMessage ?: "AI request failed. Please retry.")
            }
        }
    }

    fun generateNotesKit(
        academicLevel: String,
        subjectName: String,
        notesText: String,
        attachedBitmap: Bitmap?
    ) {
        if (notesText.isBlank() && attachedBitmap == null) return
        if (!checkRateLimit()) return
        _notesState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val result = aiRepository.generateNotesStudyKit(
                    academicLevel = academicLevel,
                    rawNotes = notesText.trim(),
                    attachedBitmap = attachedBitmap
                )
                _notesState.value = UiState.Success(result)

                // Save artifact JSON for cross-platform access & active recall review
                val payload = JSONObject().apply {
                    put("title", result.title)
                    put("summary", result.summary)
                    put("keyPoints", JSONArray(result.keyPoints))
                    put("flashcards", JSONArray(result.flashcards.map {
                        JSONObject().put("front", it.front).put("back", it.back)
                    }))
                }.toString()
                cadenceRepository.saveStudyArtifact(
                    artifactType = ArtifactType.FLASHCARD_DECK,
                    title = result.title,
                    subjectName = subjectName,
                    payloadText = payload,
                    currentArtifactsCount = savedArtifacts.value.size
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Notes generation timed out", e)
                _notesState.value = UiState.Error("Notes generation timed out. Try shorter notes or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Notes generation failed", e)
                _notesState.value = UiState.Error(e.localizedMessage ?: "Failed to generate study kit.")
            }
        }
    }

    fun generateAiStudyPlan(
        profile: UserProfile?,
        tasks: List<StudyTask>,
        customConstraint: String
    ) {
        if (!checkRateLimit()) return
        _planState.value = UiState.Loading
        val pendingSummary = tasks
            .filter { TaskStatus.safeParse(it.status) != TaskStatus.COMPLETED }
            .take(12)
            .joinToString("\n") {
                "- ${it.title} (${it.subjectName.ifBlank { "General" }}, ${it.estimatedMinutes}m, priority=${it.priority}, due=${it.dueDate.ifBlank { "none" }}, status=${it.status})"
            }
            .ifBlank { "- No pending tasks yet; suggest a balanced starter study rhythm." }

        val context = """
            Academic level: ${profile?.academicLevel ?: "HIGH_SCHOOL"}
            Daily study goal: ${profile?.dailyGoalMinutes ?: 120} minutes
            School/busy hours: ${profile?.schoolStartHour ?: 8}:00 to ${profile?.schoolEndHour ?: 15}:00
            Preferred study window: ${profile?.preferredStudyWindow ?: "EVENING"}
            Pending items:
            $pendingSummary
            Student note: ${customConstraint.ifBlank { "Balance focus blocks with short breaks." }}
        """.trimIndent()

        viewModelScope.launch {
            try {
                val result = aiRepository.generateSmartPlan(context)
                _planState.value = UiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "AI plan timed out", e)
                _planState.value = UiState.Error("Plan generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "AI plan failed", e)
                _planState.value = UiState.Error(e.localizedMessage ?: "Could not generate AI study plan.")
            }
        }
    }

    fun refreshWeeklyBriefing(
        profile: UserProfile?,
        sessions: List<FocusSession>,
        tasks: List<StudyTask>,
        blockingEvents: List<BlockingEvent> = emptyList(),
        usageSnapshot: UsageSnapshot? = null
    ) {
        if (_briefingState.value is UiState.Loading) return
        if (!checkRateLimit()) return
        _briefingState.value = UiState.Loading
        val summary = buildTelemetrySummary(profile, sessions, tasks, blockingEvents, usageSnapshot)
        viewModelScope.launch {
            try {
                val briefing = aiRepository.generateWeeklyBriefing(summary)
                _briefingState.value = UiState.Success(briefing)
                localPrefs?.saveCachedBriefingJson(CoachBriefingEngine.encodeBriefing(briefing))
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_VM_TAG, "Weekly briefing timed out", e)
                _briefingState.value = UiState.Error("Kora took too long to reflect. Tap retry in a moment.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Weekly briefing failed", e)
                _briefingState.value = UiState.Error(e.localizedMessage ?: "Could not generate your weekly briefing.")
            }
        }
    }

    fun refreshDailyTip(
        profile: UserProfile?,
        sessions: List<FocusSession>,
        tasks: List<StudyTask>,
        blockingEvents: List<BlockingEvent> = emptyList(),
        usageSnapshot: UsageSnapshot? = null
    ) {
        if (_dailyTipState.value is UiState.Loading) return
        _dailyTipState.value = UiState.Loading
        val summary = buildTelemetrySummary(profile, sessions, tasks, blockingEvents, usageSnapshot)
        viewModelScope.launch {
            try {
                val tip = aiRepository.generateQuickDailyTip(summary)
                _dailyTipState.value = if (tip.isNotBlank()) UiState.Success(tip) else UiState.Error("No recommendation available.")
            } catch (e: TimeoutCancellationException) {
                _dailyTipState.value = UiState.Error("Daily tip timed out. Tap to retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_VM_TAG, "Daily tip failed", e)
                _dailyTipState.value = UiState.Error("Could not load recommendation.")
            }
        }
    }

    private fun buildTelemetrySummary(
        profile: UserProfile?,
        sessions: List<FocusSession>,
        tasks: List<StudyTask>,
        blockingEvents: List<BlockingEvent> = emptyList(),
        usageSnapshot: UsageSnapshot? = null
    ): String {
        val today = DateUtils.todayKey()
        val urgeSummary = DisciplineRuleEngine.summarizeUrges(blockingEvents, today)
        return CoachBriefingEngine.buildTelemetrySummary(
            profile = profile,
            sessions = sessions,
            tasks = tasks,
            urgeSummary = urgeSummary,
            usageGranted = usageSnapshot?.permissionGranted == true,
            usageTotalMinutes = usageSnapshot?.totalMinutes ?: 0,
            usageDistractionMinutes = usageSnapshot?.distractionMinutes ?: 0,
            todayKey = today,
            last7Keys = DateUtils.lastNDaysKeys(7).toSet()
        )
    }

    private fun replaceLastModelTurn(content: String, streaming: Boolean) {
        val list = _chatTurns.value.toMutableList()
        if (list.isNotEmpty() && list.last().role == "MODEL") {
            list[list.lastIndex] = ChatTurn("MODEL", content, streaming)
            _chatTurns.value = list
        }
    }

    private fun dropLastEmptyStreamingTurn() {
        val list = _chatTurns.value.toMutableList()
        if (list.isNotEmpty() && list.last().role == "MODEL" && list.last().content.isBlank()) {
            list.removeAt(list.lastIndex)
            _chatTurns.value = list
        }
    }
}
