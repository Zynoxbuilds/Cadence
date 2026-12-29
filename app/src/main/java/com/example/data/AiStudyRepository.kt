package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.core.DateUtils
import com.example.domain.CoachBriefingEngine
import com.example.domain.WeeklyBriefing
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "AiStudyRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand",
    "resource exhausted", "resource_exhausted", "quota",
    "rate limit", "too many requests", "deadline exceeded"
)

data class FlashcardItem(val front: String, val back: String)
data class QuizQuestion(val question: String, val options: List<String>, val correctIndex: Int, val explanation: String)
data class AiNotesResult(
    val title: String,
    val summary: String,
    val keyPoints: List<String>,
    val flashcards: List<FlashcardItem>,
    val quiz: List<QuizQuestion>
)

data class AiPlanItem(
    val title: String,
    val subject: String,
    val estimatedMinutes: Int,
    val dayOffset: Int,
    val startMinutesOfDay: Int,
    val rationale: String
)

class AiStudyRepository {

    private val studyNotesSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise topic title"),
            "summary" to Schema.string(description = "Clear 2-4 sentence summary tailored to the student level"),
            "keyPoints" to Schema.array(items = Schema.string(), description = "3 to 6 concise revision points"),
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Active-recall prompt or term"),
                        "back" to Schema.string(description = "Concise accurate answer")
                    )
                ),
                description = "4 to 6 flashcards"
            ),
            "quiz" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(),
                        "options" to Schema.array(items = Schema.string(), description = "Exactly 4 choices"),
                        "correctIndex" to Schema.integer(description = "Zero-based index 0..3"),
                        "explanation" to Schema.string(description = "Brief teaching explanation")
                    )
                ),
                description = "3 practice questions"
            )
        )
    )

    private val planSchema = Schema.obj(
        properties = mapOf(
            "overview" to Schema.string(description = "Encouraging 1-2 sentence plan rationale"),
            "blocks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "subject" to Schema.string(),
                        "estimatedMinutes" to Schema.integer(description = "Duration 20 to 75 minutes"),
                        "dayOffset" to Schema.integer(description = "0 for today, 1 for tomorrow, 2 for day after"),
                        "startMinutesOfDay" to Schema.integer(description = "Start time in minutes from midnight, e.g. 1020 for 5:00 PM"),
                        "rationale" to Schema.string()
                    )
                ),
                description = "3 to 6 realistic study blocks"
            )
        )
    )

    private val weeklyBriefingSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Warm, concise 4 to 8 word headline reflecting the student's real week"),
            "warmSummary" to Schema.string(description = "2 calm, honest mentor sentences grounded only in the provided numbers"),
            "strongestWin" to Schema.string(description = "1 specific positive observation from the student's real focus, streak, tasks, or urges resisted"),
            "gentleFocusArea" to Schema.string(description = "1 kind, honest area to tighten next week without shame or guilt"),
            "suggestedFocusMinutes" to Schema.integer(description = "Realistic daily focus target in minutes between 20 and 240"),
            "nextSteps" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 crisp, actionable steps for the next few days"
            ),
            "recommendedBlocks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "subject" to Schema.string(),
                        "estimatedMinutes" to Schema.integer(description = "Duration 20 to 60 minutes"),
                        "dayOffset" to Schema.integer(description = "0 for today, 1 for tomorrow, 2 for day after"),
                        "startMinutesOfDay" to Schema.integer(description = "Start time in minutes from midnight, respecting busy hours"),
                        "rationale" to Schema.string(description = "Short warm reason why this block fits")
                    )
                ),
                description = "2 to 3 realistic study blocks ready to add to Planner"
            )
        )
    )

    private fun createTextModel(name: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private fun createNotesModel(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studyNotesSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text("You are Kora, Cadence's AI Notes Assistant. Transform student notes or textbook photos into clear revision material that teaches actively. Always follow the JSON schema strictly.")
            }
        )

    private fun createPlannerModel(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = planSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text("You are Kora, Cadence's AI Study Planner. Build realistic, sustainable study schedules with breaks, respecting school hours and daily energy limits. Never prescribe burnout marathons.")
            }
        )

    private fun createBriefingModel(name: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = weeklyBriefingSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are Kora, Cadence's warm, calm, and honest study mentor. " +
                        "Write strictly from the student's real telemetry provided — never invent productivity scores or claim data you do not see. " +
                        "Celebrate effort including streaks and Urges Resisted, name weak spots gently without guilt, and suggest realistic blocks with healthy breaks. " +
                        "Always follow the JSON schema strictly."
                )
            }
        )

    private val tutorSystem = """
        You are Kora, Cadence's calm and encouraging AI study companion.
        Adapt explanations to the student's academic level.
        Teach step-by-step using Socratic hints, intuition, and concrete examples before giving final answers.
        Keep formatting clean with short paragraphs and bullet points (no markdown clutter).
    """.trimIndent()

    private val coachSystem = """
        You are Kora, Cadence's warm, calm, and honest study mentor.
        Analyze the student's real study patterns, streaks, and Urges Resisted honestly without shame or guilt.
        Never invent scientifically validated "productivity scores".
        Encourage sustainable consistency, healthy breaks, and realistic daily goals.
        Give 2-3 clear, practical recommendations in short, reassuring prose.
    """.trimIndent()

    private val primaryTutor by lazy { createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, tutorSystem) }
    private val fallbackTutor by lazy { createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, tutorSystem) }

    private val primaryCoach by lazy { createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, coachSystem) }
    private val fallbackCoach by lazy { createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, coachSystem) }

    private val primaryBriefing by lazy { createBriefingModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackBriefing by lazy { createBriefingModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryNotes by lazy { createNotesModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackNotes by lazy { createNotesModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val primaryPlanner by lazy { createPlannerModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackPlanner by lazy { createPlannerModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(AI_TAG, "Primary model transient error; failing over to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamTutorReply(
        academicLevel: String,
        subjectName: String,
        history: List<Pair<String, String>>,
        userMessage: String,
        onPartial: (String) -> Unit
    ): String {
        val contextPrefix = "[Student Level: $academicLevel | Subject: ${subjectName.ifBlank { "General" }}]\n"
        val chatHistory: List<Content> = history.takeLast(8).map { (role, text) ->
            content(if (role == "MODEL") "model" else "user") { text(text) }
        }
        return runWithFallback(primaryTutor, fallbackTutor) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(contextPrefix + userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamCoachInsight(
        summaryContext: String,
        userQuestion: String,
        onPartial: (String) -> Unit
    ): String {
        val prompt = "Student real telemetry:\n$summaryContext\n\nQuestion: $userQuestion"
        return runWithFallback(primaryCoach, fallbackCoach) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateQuickDailyTip(summaryContext: String): String {
        val prompt = "Give ONE calm, practical 1-sentence study recommendation for today based on:\n$summaryContext"
        return runWithFallback(fallbackCoach, primaryCoach) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.text?.let { buffer.append(it) }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateWeeklyBriefing(
        telemetrySummary: String,
        todayKey: String = DateUtils.todayKey(),
        nowMs: Long = System.currentTimeMillis()
    ): WeeklyBriefing {
        val prompt = """
            Create a warm, honest weekly study coaching briefing based ONLY on this real student telemetry:
            $telemetrySummary
            If the student is just getting started with zero sessions, warmly acknowledge the fresh start and suggest gentle starter blocks.
        """.trimIndent()
        val jsonStr = runWithFallback(primaryBriefing, fallbackBriefing) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        require(jsonStr.isNotBlank()) { "Kora returned an empty briefing. Please try again." }
        val json = JSONObject(jsonStr)
        val normalized = JSONObject(json.toString())
            .put("generatedDateKey", todayKey)
            .put("generatedAtMs", nowMs)
            .toString()
        return CoachBriefingEngine.decodeBriefing(normalized, todayKey)
            ?: throw IllegalStateException("Could not read Kora's briefing response. Please retry.")
    }

    suspend fun generateNotesStudyKit(
        academicLevel: String,
        rawNotes: String,
        attachedBitmap: Bitmap?
    ): AiNotesResult {
        val inputContent = content {
            if (attachedBitmap != null) image(attachedBitmap)
            text(
                "Academic level: $academicLevel.\n" +
                    "Generate a crisp summary, key points, 4-6 flashcards, and 3 multiple-choice practice questions from these notes/image:\n" +
                    rawNotes.ifBlank { "Analyze the attached study image." }
            )
        }
        val jsonStr = runWithFallback(primaryNotes, fallbackNotes) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        require(jsonStr.isNotBlank()) { "AI returned an empty study kit." }
        val json = JSONObject(jsonStr)
        val keyPointsArr = json.optJSONArray("keyPoints")
        val keyPoints = if (keyPointsArr != null) {
            (0 until keyPointsArr.length()).map { keyPointsArr.optString(it) }.filter { it.isNotBlank() }
        } else emptyList()

        val cardsArr = json.optJSONArray("flashcards")
        val cards = if (cardsArr != null) {
            (0 until cardsArr.length()).mapNotNull { i ->
                val obj = cardsArr.optJSONObject(i) ?: return@mapNotNull null
                FlashcardItem(obj.optString("front"), obj.optString("back"))
            }
        } else emptyList()

        val quizArr = json.optJSONArray("quiz")
        val quiz = if (quizArr != null) {
            (0 until quizArr.length()).mapNotNull { i ->
                val obj = quizArr.optJSONObject(i) ?: return@mapNotNull null
                val optArr = obj.optJSONArray("options") ?: return@mapNotNull null
                val options = (0 until optArr.length()).map { optArr.optString(it) }
                if (options.size < 2) return@mapNotNull null
                QuizQuestion(
                    question = obj.optString("question"),
                    options = options,
                    correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, options.lastIndex),
                    explanation = obj.optString("explanation")
                )
            }
        } else emptyList()

        return AiNotesResult(
            title = json.optString("title", "Study Revision Kit"),
            summary = json.optString("summary", ""),
            keyPoints = keyPoints,
            flashcards = cards,
            quiz = quiz
        )
    }

    suspend fun generateSmartPlan(
        planningContext: String
    ): Pair<String, List<AiPlanItem>> {
        val jsonStr = runWithFallback(primaryPlanner, fallbackPlanner) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(planningContext).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        require(jsonStr.isNotBlank()) { "AI returned an empty study plan." }
        val json = JSONObject(jsonStr)
        val overview = json.optString("overview", "Balanced study schedule tailored to your goals.")
        val arr = json.optJSONArray("blocks")
        val blocks = if (arr != null) {
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                AiPlanItem(
                    title = obj.optString("title").ifBlank { "Focused Study Block" },
                    subject = obj.optString("subject").ifBlank { "General" },
                    estimatedMinutes = obj.optInt("estimatedMinutes", 40).coerceIn(15, 90),
                    dayOffset = obj.optInt("dayOffset", 0).coerceIn(0, 6),
                    startMinutesOfDay = obj.optInt("startMinutesOfDay", 1020).coerceIn(360, 1320),
                    rationale = obj.optString("rationale", "Balanced load")
                )
            }
        } else emptyList()
        return overview to blocks
    }
}
