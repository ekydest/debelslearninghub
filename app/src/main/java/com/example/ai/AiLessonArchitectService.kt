package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.ModularJsonCodec
import com.example.data.model.AssessmentQuestion
import com.example.data.model.ScriptSlideSegment
import com.example.data.model.VoicePreferences
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.google.firebase.app
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import javax.net.ssl.SSLException

enum class AiErrorCategory {
    FIREBASE_INIT,
    AUTH,
    APP_CHECK,
    QUOTA,
    NETWORK,
    TIMEOUT,
    MODEL,
    INVALID_INPUT
}

class FirebaseAiException(
    val category: AiErrorCategory,
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause)

data class GeneratedLessonPackage(
    val title: String,
    val narrationScript: String,
    val recapSummary: String,
    val keyTerms: List<String>,
    val keyLearningPoints: List<String>,
    val practiceExercises: List<String>,
    val slides: List<ScriptSlideSegment>
)

data class LessonSummaryResult(
    val summary: String,
    val keyConcepts: List<String>,
    val studyOutline: List<String>
)

data class TeachingExplanationResult(
    val conceptTitle: String,
    val explanation: String,
    val practicalExample: String,
    val keyRuleOrFormula: String,
    val commonMistake: String
)

/**
 * Powered by Firebase AI Logic (`Firebase.ai` + App Check; no API key required).
 * Uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with split-timeout failover to
 * `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) on transient overload/timeouts.
 */
class AiLessonArchitectService {

    private fun ensureFirebaseInitialized() {
        try {
            Firebase.app
        } catch (e: IllegalStateException) {
            throw FirebaseAiException(
                category = AiErrorCategory.FIREBASE_INIT,
                message = "Firebase is not initialized yet. Restart the app and verify google-services.json configuration.",
                cause = e
            )
        }
    }

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        systemHint: String
    ): GenerativeModel {
        ensureFirebaseInitialized()
        return Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemHint) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private val extractionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "extractedText" to Schema.string("Full structured text extracted accurately from the uploaded pages/image, preserving headings, formulas, tables, and diagram descriptions."),
                "headings" to Schema.array(Schema.string(), "Main section headings found in the material."),
                "summary" to Schema.string("Concise 2-3 sentence summary of the uploaded material.")
            )
        )
    }

    private val lessonSummarySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string("Clear, structured 3-5 sentence overview summarizing all core topics in the lesson notes."),
                "keyConcepts" to Schema.array(Schema.string(), "4 to 8 key technical concepts, laws, or terms defined in the notes."),
                "studyOutline" to Schema.array(Schema.string(), "3 to 6 ordered study milestones covering the notes logically.")
            )
        )
    }

    private val teachingExplanationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "conceptTitle" to Schema.string("Concise title of the concept or question being taught."),
                "explanation" to Schema.string("Clear, step-by-step intuitive classroom explanation grounded strictly in the lesson material."),
                "practicalExample" to Schema.string("Concrete worked numerical, code, hardware, or real-world classroom example."),
                "keyRuleOrFormula" to Schema.string("Key principle, rule, architecture pattern, or formula to remember."),
                "commonMistake" to Schema.string("Frequent student misconception and how to avoid it.")
            )
        )
    }

    private val lessonScriptSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "lessonTitle" to Schema.string("Clear instructional title for this teaching video."),
                "recapSummary" to Schema.string("Short recap summarizing only concepts taught from the source notes."),
                "keyTerms" to Schema.array(Schema.string(), "Technical terms defined strictly from the source notes."),
                "keyLearningPoints" to Schema.array(Schema.string(), "3 to 6 concrete student takeaways."),
                "practiceExercises" to Schema.array(Schema.string(), "2 to 3 hands-on exercises grounded in the notes."),
                "slides" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "slideIndex" to Schema.integer("1-based sequential slide number."),
                            "slideType" to Schema.enumeration(
                                listOf("INTRO", "CONCEPT", "DEFINITION", "DIAGRAM", "EXAMPLE", "SUMMARY", "CLOSING"),
                                "Instructional role of this slide."
                            ),
                            "title" to Schema.string("Slide heading."),
                            "bulletPoints" to Schema.array(Schema.string(), "2 to 4 crisp visual slide points."),
                            "highlightedKeywords" to Schema.array(Schema.string(), "2 to 5 technical keywords highlighted on screen."),
                            "diagramSketch" to Schema.string("Optional clean ASCII/text diagram or formula block, empty string if none."),
                            "practicalExample" to Schema.string("Concrete practical demonstration or example from the notes, empty string if none."),
                            "captionText" to Schema.string("Short synchronized lower-third caption displayed during narration."),
                            "narrationText" to Schema.string("Natural, warm classroom instructor spoken script for this slide with smooth transitions."),
                            "durationSeconds" to Schema.integer("Estimated narration duration between 8 and 30 seconds.")
                        ),
                        optionalProperties = listOf("diagramSketch", "practicalExample")
                    ),
                    description = "Ordered teaching presentation slides covering INTRO, concepts, definitions, visuals/diagrams, examples, SUMMARY, and CLOSING."
                )
            )
        )
    }

    private val assessmentSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "prompt" to Schema.string("Clear question grounded strictly in the lesson notes."),
                            "questionType" to Schema.enumeration(
                                listOf("MCQ", "TRUE_FALSE", "FILL_IN_BLANK", "SHORT_ANSWER", "PRACTICAL"),
                                "Question format."
                            ),
                            "options" to Schema.array(Schema.string(), "Answer options for MCQ (4 choices) or TRUE_FALSE (True, False). Empty for text/practical questions."),
                            "correctOptionIndex" to Schema.integer("0-based correct option index for MCQ/TRUE_FALSE, or -1 otherwise."),
                            "correctAnswerText" to Schema.string("Exact expected word/phrase for FILL_IN_BLANK, or pipe-separated grading keywords for SHORT_ANSWER/PRACTICAL."),
                            "explanation" to Schema.string("Clear explanation referencing the lesson material."),
                            "points" to Schema.integer("Point weight between 5 and 25.")
                        )
                    ),
                    description = "Balanced set of questions grounded strictly in the lesson material."
                )
            )
        )
    }

    private val primaryExtractionModel by lazy {
        createStructuredModel(
            modelName = MODEL_PRIMARY,
            level = ThinkingLevel.LOW,
            schema = extractionSchema,
            systemHint = "You are an academic optical document analyst. Transcribe headings, paragraphs, code snippets, tables, and visual diagrams accurately from uploaded educational notes without inventing facts."
        )
    }

    private val fallbackExtractionModel by lazy {
        createStructuredModel(
            modelName = MODEL_FALLBACK,
            level = ThinkingLevel.MINIMAL,
            schema = extractionSchema,
            systemHint = "You are an academic optical document analyst. Transcribe headings, paragraphs, code snippets, tables, and visual diagrams accurately from uploaded educational notes without inventing facts."
        )
    }

    private val primarySummaryModel by lazy {
        createStructuredModel(
            modelName = MODEL_PRIMARY,
            level = ThinkingLevel.LOW,
            schema = lessonSummarySchema,
            systemHint = "You are an expert technical curriculum summarizer at Debels Tech Academy. Summarize lesson notes concisely and accurately using only facts present in the source notes."
        )
    }

    private val fallbackSummaryModel by lazy {
        createStructuredModel(
            modelName = MODEL_FALLBACK,
            level = ThinkingLevel.MINIMAL,
            schema = lessonSummarySchema,
            systemHint = "You are an expert technical curriculum summarizer at Debels Tech Academy. Summarize lesson notes concisely and accurately using only facts present in the source notes."
        )
    }

    private val primaryExplanationModel by lazy {
        createStructuredModel(
            modelName = MODEL_PRIMARY,
            level = ThinkingLevel.LOW,
            schema = teachingExplanationSchema,
            systemHint = "You are a patient senior engineering instructor at Debels Tech Academy. Break down difficult technical concepts in simple step-by-step language with concrete worked examples grounded in the lesson notes."
        )
    }

    private val fallbackExplanationModel by lazy {
        createStructuredModel(
            modelName = MODEL_FALLBACK,
            level = ThinkingLevel.MINIMAL,
            schema = teachingExplanationSchema,
            systemHint = "You are a patient senior engineering instructor at Debels Tech Academy. Break down difficult technical concepts in simple step-by-step language with concrete worked examples grounded in the lesson notes."
        )
    }

    private val primaryScriptModel by lazy {
        createStructuredModel(
            modelName = MODEL_PRIMARY,
            level = ThinkingLevel.LOW,
            schema = lessonScriptSchema,
            systemHint = "You are an expert classroom lecturer at Debels Tech Academy. Transform uploaded source notes into a well-structured, engaging teaching video script and visual slide deck. Preserve original meaning, explain technical terms clearly, add smooth transitions, include practical examples and a recap, and NEVER invent facts unsupported by the source material."
        )
    }

    private val fallbackScriptModel by lazy {
        createStructuredModel(
            modelName = MODEL_FALLBACK,
            level = ThinkingLevel.MINIMAL,
            schema = lessonScriptSchema,
            systemHint = "You are an expert classroom lecturer at Debels Tech Academy. Transform uploaded source notes into a well-structured, engaging teaching video script and visual slide deck. Preserve original meaning, explain technical terms clearly, add smooth transitions, include practical examples and a recap, and NEVER invent facts unsupported by the source material."
        )
    }

    private val primaryAssessmentModel by lazy {
        createStructuredModel(
            modelName = MODEL_PRIMARY,
            level = ThinkingLevel.LOW,
            schema = assessmentSchema,
            systemHint = "You are a rigorous technical examiner. Create assessment questions strictly grounded in the provided submodule notes. Never ask about topics absent from the notes. Include explanations referencing the notes."
        )
    }

    private val fallbackAssessmentModel by lazy {
        createStructuredModel(
            modelName = MODEL_FALLBACK,
            level = ThinkingLevel.MINIMAL,
            schema = assessmentSchema,
            systemHint = "You are a rigorous technical examiner. Create assessment questions strictly grounded in the provided submodule notes. Never ask about topics absent from the notes. Include explanations referencing the notes."
        )
    }

    suspend fun extractFromVisualPages(
        pages: List<Bitmap>,
        fileName: String,
        formatLabel: String
    ): ExtractedDocumentResult {
        if (pages.isEmpty()) {
            throw FirebaseAiException(
                AiErrorCategory.INVALID_INPUT,
                "No readable visual pages found in '$fileName'."
            )
        }
        return try {
            val promptContent = content {
                pages.forEach { pageBitmap -> image(pageBitmap) }
                text(
                    """
                    Extract all educational content from this $formatLabel document ('$fileName').
                    1. Preserve all headings, technical terms, formulas, tables, code blocks, and diagram labels.
                    2. Describe any circuit, network, architecture, or flowchart diagrams in clear structured text.
                    3. Do not fabricate anything not visible in the document.
                    """.trimIndent()
                )
            }
            val rawJson = runStreamingJsonWithFallback(primaryExtractionModel, fallbackExtractionModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            val obj = JSONObject(rawJson)
            val headingsArr = obj.optJSONArray("headings") ?: JSONArray()
            val headings = (0 until headingsArr.length()).map { headingsArr.optString(it) }.filter { it.isNotBlank() }
            ExtractedDocumentResult(
                fileFormat = formatLabel,
                extractedText = obj.optString("extractedText"),
                headings = headings,
                summary = obj.optString("summary"),
                usedMultimodalVision = true
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw classifyError(e)
        }
    }

    suspend fun summarizeLessonNotes(
        courseTitle: String,
        moduleTitle: String,
        submoduleTitle: String,
        sourceNotes: String
    ): LessonSummaryResult {
        val safeSource = sourceNotes.trim().take(20_000)
        if (safeSource.isBlank()) {
            throw FirebaseAiException(
                AiErrorCategory.INVALID_INPUT,
                "Lesson notes are empty. Upload or add study text before generating an AI summary."
            )
        }
        return try {
            val prompt = """
                Summarize the following lesson notes for:
                Course: $courseTitle | Module: $moduleTitle | Submodule: $submoduleTitle

                Requirements:
                1. Write a clear 3-5 sentence executive summary grounded strictly in the notes.
                2. Extract 4 to 8 key technical concepts with crisp one-line definitions.
                3. Provide a 3 to 6 step logical study outline for students.

                LESSON NOTES:
                $safeSource
            """.trimIndent()

            val rawJson = runStreamingJsonWithFallback(primarySummaryModel, fallbackSummaryModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            val obj = JSONObject(rawJson)
            val summary = obj.optString("summary").trim()
            if (summary.isBlank()) {
                throw IllegalStateException("AI summary returned empty content.")
            }
            LessonSummaryResult(
                summary = summary,
                keyConcepts = obj.optStringList("keyConcepts"),
                studyOutline = obj.optStringList("studyOutline")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw classifyError(e)
        }
    }

    suspend fun generateTeachingExplanation(
        courseTitle: String,
        moduleTitle: String,
        submoduleTitle: String,
        topicOrQuestion: String,
        sourceNotes: String
    ): TeachingExplanationResult {
        val safeSource = sourceNotes.trim().take(20_000)
        if (safeSource.isBlank()) {
            throw FirebaseAiException(
                AiErrorCategory.INVALID_INPUT,
                "Lesson notes are required so the AI tutor can ground its explanation."
            )
        }
        val query = topicOrQuestion.trim().ifBlank { "Explain the core technical concepts and worked workflow of $submoduleTitle" }
        return try {
            val prompt = """
                A student/instructor requested a clear teaching breakdown and worked example.
                Course: $courseTitle | Module: $moduleTitle | Submodule: $submoduleTitle
                Focus Topic / Question: $query

                Requirements:
                1. Explain the topic in clear, plain instructional language.
                2. Provide a concrete worked example (practical scenario, circuit/code walkthrough, or step-by-step calculation).
                3. Highlight the core rule/formula and one common pitfall to avoid.
                4. Stay strictly faithful to the LESSON NOTES below.

                LESSON NOTES:
                $safeSource
            """.trimIndent()

            val rawJson = runStreamingJsonWithFallback(primaryExplanationModel, fallbackExplanationModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            val obj = JSONObject(rawJson)
            val explanation = obj.optString("explanation").trim()
            if (explanation.isBlank()) {
                throw IllegalStateException("AI explanation returned empty content.")
            }
            TeachingExplanationResult(
                conceptTitle = obj.optString("conceptTitle").ifBlank { query.take(90) },
                explanation = explanation,
                practicalExample = obj.optString("practicalExample").trim(),
                keyRuleOrFormula = obj.optString("keyRuleOrFormula").trim(),
                commonMistake = obj.optString("commonMistake").trim()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw classifyError(e)
        }
    }

    suspend fun generateTeachingScript(
        courseTitle: String,
        moduleTitle: String,
        submoduleTitle: String,
        learningObjectives: List<String>,
        sourceText: String,
        headings: List<String>,
        voicePrefs: VoicePreferences
    ): GeneratedLessonPackage {
        val safeSource = sourceText.trim().take(24_000)
        if (safeSource.isBlank()) {
            throw FirebaseAiException(
                AiErrorCategory.INVALID_INPUT,
                "Source study notes are empty; upload or enter notes first."
            )
        }

        return try {
            val prompt = """
                Prepare a complete instructional video script and visual presentation deck strictly from the uploaded notes below.

                Context:
                - Course: $courseTitle
                - Module: $moduleTitle
                - Submodule: $submoduleTitle
                - Learning Objectives: ${learningObjectives.joinToString("; ").ifBlank { "Master core concepts" }}
                - Detected Headings: ${headings.joinToString("; ").ifBlank { "Auto-detected from notes" }}
                - Presenter Style: ${voicePrefs.voiceName} (${voicePrefs.voiceGender}, accent ${voicePrefs.accentCode}, pace ${voicePrefs.speakingRate}x)

                Requirements:
                1. Start with Slide 1 (INTRO) introducing the course, module, and submodule clearly.
                2. Create 5 to 8 educational slides total covering concepts, technical definitions, diagram/formula visualization, worked practical examples, a SUMMARY recap slide, and a CLOSING slide.
                3. Write natural, warm classroom narration in `narrationText` with smooth transitions—not robotic reading of bullets.
                4. Keep every fact, number, formula, and definition strictly grounded in the SOURCE NOTES below. Do not invent facts outside the source material.

                SOURCE NOTES:
                $safeSource
            """.trimIndent()

            val rawJson = runStreamingJsonWithFallback(primaryScriptModel, fallbackScriptModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            parseLessonPackage(rawJson, submoduleTitle)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw classifyError(e)
        }
    }

    suspend fun generateGroundedAssessmentQuestions(
        assessmentId: String,
        courseId: String,
        moduleId: String,
        submoduleId: String,
        courseTitle: String,
        moduleTitle: String,
        submoduleTitle: String,
        sourceText: String,
        questionCount: Int = 5
    ): List<AssessmentQuestion> {
        val safeSource = sourceText.trim().take(20_000)
        if (safeSource.isBlank()) {
            throw FirebaseAiException(
                AiErrorCategory.INVALID_INPUT,
                "Submodule notes/script required to generate grounded assessment questions."
            )
        }

        return try {
            val targetCount = questionCount.coerceIn(5, 10)
            val prompt = """
                Generate $targetCount assessment questions strictly grounded in the lesson material below for:
                Course: $courseTitle | Module: $moduleTitle | Submodule: $submoduleTitle

                Include at least ONE question of each type:
                - MCQ (4 realistic options, 1 correctOptionIndex)
                - TRUE_FALSE (options: ["True", "False"], correctOptionIndex 0 or 1)
                - FILL_IN_BLANK (use ____ in prompt, exact missing term in correctAnswerText)
                - SHORT_ANSWER (pipe-separated grading keywords in correctAnswerText, e.g. "voltage|current|resistance")
                - PRACTICAL (applied task grounded in the lesson, pipe-separated expected terms in correctAnswerText)

                CRITICAL: Every question and explanation must be directly supported by the MATERIAL below. Do not ask unrelated trivia.

                MATERIAL:
                $safeSource
            """.trimIndent()

            val rawJson = runStreamingJsonWithFallback(primaryAssessmentModel, fallbackAssessmentModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }

            val root = JSONObject(rawJson)
            val arr = root.optJSONArray("questions") ?: JSONArray()
            val parsed = (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val qPrompt = o.optString("prompt").trim()
                if (qPrompt.isBlank()) return@mapNotNull null
                val qType = o.optString("questionType", "MCQ")
                val optsArr = o.optJSONArray("options") ?: JSONArray()
                val opts = (0 until optsArr.length()).map { optsArr.optString(it) }.filter { it.isNotBlank() }
                val finalOpts = when (qType) {
                    "TRUE_FALSE" -> listOf("True", "False")
                    "MCQ" -> opts
                    else -> emptyList()
                }
                AssessmentQuestion(
                    id = "aq_${submoduleId.takeLast(6)}_${UUID.randomUUID().toString().take(6)}",
                    assessmentId = assessmentId,
                    courseId = courseId,
                    moduleId = moduleId,
                    submoduleId = submoduleId,
                    prompt = qPrompt.take(1000),
                    questionType = qType,
                    options = finalOpts,
                    correctOptionIndex = o.optLong("correctOptionIndex", 0L).let {
                        if (finalOpts.isNotEmpty()) it.coerceIn(0L, (finalOpts.size - 1).toLong()) else -1L
                    },
                    correctAnswerText = o.optString("correctAnswerText").trim().take(500),
                    explanation = o.optString("explanation").trim().take(800),
                    points = o.optLong("points", 10L).coerceIn(5L, 25L),
                    sortOrder = (idx + 1).toLong(),
                    published = true
                )
            }
            if (parsed.isEmpty()) {
                throw IllegalStateException("AI returned zero valid assessment questions.")
            }
            parsed
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw classifyError(e)
        }
    }

    private fun parseLessonPackage(rawJson: String, fallbackTitle: String): GeneratedLessonPackage {
        val obj = JSONObject(rawJson)
        val title = obj.optString("lessonTitle").ifBlank { fallbackTitle }
        val recap = obj.optString("recapSummary")
        val keyTerms = obj.optStringList("keyTerms")
        val keyPoints = obj.optStringList("keyLearningPoints")
        val exercises = obj.optStringList("practiceExercises")
        val slidesArr = obj.optJSONArray("slides") ?: JSONArray()
        val slides = (0 until slidesArr.length()).mapNotNull { i ->
            val s = slidesArr.optJSONObject(i) ?: return@mapNotNull null
            val narration = s.optString("narrationText").trim()
            val slideTitle = s.optString("title").trim()
            if (slideTitle.isBlank() && narration.isBlank()) return@mapNotNull null
            ScriptSlideSegment(
                slideIndex = s.optInt("slideIndex", i + 1),
                slideType = s.optString("slideType", "CONCEPT"),
                title = slideTitle.ifBlank { "Slide ${i + 1}" },
                bulletPoints = s.optStringList("bulletPoints"),
                highlightedKeywords = s.optStringList("highlightedKeywords"),
                diagramSketch = s.optString("diagramSketch"),
                practicalExample = s.optString("practicalExample"),
                captionText = s.optString("captionText").ifBlank { narration.take(110) },
                narrationText = narration,
                durationSeconds = s.optInt("durationSeconds", 12).coerceIn(6, 40)
            )
        }
        if (slides.isEmpty()) {
            throw IllegalStateException("AI did not produce any lesson presentation slides.")
        }
        val fullNarration = slides.joinToString("\n\n") { seg ->
            "[${seg.slideType} — ${seg.title}]\n${seg.narrationText}"
        }
        return GeneratedLessonPackage(
            title = title,
            narrationScript = fullNarration,
            recapSummary = recap,
            keyTerms = keyTerms,
            keyLearningPoints = keyPoints,
            practiceExercises = exercises,
            slides = slides
        )
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).map { arr.optString(it).trim() }.filter { it.isNotBlank() }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun runStreamingJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> String
    ): String {
        val raw = try {
            withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $MODEL_FALLBACK", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Non-transient Firebase AI error", e)
                throw e
            }
            Log.w(TAG, "Primary model transient failure; failing over to $MODEL_FALLBACK", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
        }

        if (raw.isBlank()) {
            throw IllegalStateException("AI model returned an empty JSON payload.")
        }
        return raw
    }

    companion object {
        private const val TAG = "AiLessonArchitect"
        const val MODEL_PRIMARY = "gemini-4-hydrogen"
        const val MODEL_FALLBACK = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        fun classifyError(error: Throwable): FirebaseAiException {
            if (error is FirebaseAiException) return error
            if (error is CancellationException && error !is TimeoutCancellationException) {
                throw error
            }

            val root = generateSequence(error) { it.cause }.lastOrNull() ?: error
            val msg = buildString {
                append(error.message.orEmpty())
                if (!root.message.isNullOrBlank() && root.message != error.message) {
                    append(" | ")
                    append(root.message)
                }
            }.lowercase()

            return when {
                error is TimeoutCancellationException ||
                    error is RequestTimeoutException ||
                    error is SocketTimeoutException ||
                    root is SocketTimeoutException ||
                    "deadline exceeded" in msg ||
                    "timed out" in msg ->
                    FirebaseAiException(
                        category = AiErrorCategory.TIMEOUT,
                        message = "Firebase AI request timed out. Check your internet connection and tap Retry.",
                        cause = error
                    )

                error is QuotaExceededException ||
                    "429" in msg ||
                    "resource_exhausted" in msg ||
                    "resource exhausted" in msg ||
                    "quota" in msg ||
                    "rate limit" in msg ||
                    "too many requests" in msg ->
                    FirebaseAiException(
                        category = AiErrorCategory.QUOTA,
                        message = "Firebase AI quota or rate limit reached. Please wait a moment and tap Retry.",
                        cause = error
                    )

                "app check" in msg ||
                    "appcheck" in msg ||
                    "attestation" in msg ||
                    "403" in msg ||
                    "recaptcha" in msg ->
                    FirebaseAiException(
                        category = AiErrorCategory.APP_CHECK,
                        message = "Firebase App Check verification failed (403). Ensure Google Play Services/App Check is active and retry.",
                        cause = error
                    )

                "unauthenticated" in msg ||
                    "401" in msg ||
                    "firebaseauth" in msg ||
                    "permission_denied" in msg ||
                    "permission denied" in msg ->
                    FirebaseAiException(
                        category = AiErrorCategory.AUTH,
                        message = "Authentication token invalid or expired. Sign in again with Google or Academy credentials and retry.",
                        cause = error
                    )

                "firebaseapp" in msg ||
                    "not initialized" in msg ||
                    "google-services" in msg ->
                    FirebaseAiException(
                        category = AiErrorCategory.FIREBASE_INIT,
                        message = "Firebase is not properly initialized. Verify Firebase project configuration and restart the app.",
                        cause = error
                    )

                error is UnknownHostException ||
                    error is ConnectException ||
                    error is SSLException ||
                    error is IOException ||
                    root is UnknownHostException ||
                    root is ConnectException ||
                    root is IOException ||
                    "unable to resolve host" in msg ||
                    "failed to connect" in msg ||
                    "network" in msg ->
                    FirebaseAiException(
                        category = AiErrorCategory.NETWORK,
                        message = "Network connection error while reaching Firebase AI Logic. Reconnect to the internet and retry.",
                        cause = error
                    )

                error is IllegalArgumentException ->
                    FirebaseAiException(
                        category = AiErrorCategory.INVALID_INPUT,
                        message = error.localizedMessage ?: "Invalid lesson notes input provided.",
                        cause = error
                    )

                error is ResponseStoppedException ||
                    error is JSONException ||
                    root is JSONException ||
                    error is ServerException ||
                    "empty" in msg ||
                    "zero valid" in msg ||
                    "any lesson presentation slides" in msg ->
                    FirebaseAiException(
                        category = AiErrorCategory.MODEL,
                        message = "AI model returned an incomplete or unexpected response. Tap Retry to synthesize again.",
                        cause = error
                    )

                else ->
                    FirebaseAiException(
                        category = AiErrorCategory.MODEL,
                        message = error.localizedMessage?.ifBlank { null }
                            ?: "Firebase AI encountered an unexpected error. Please retry.",
                        cause = error
                    )
            }
        }

        fun buildTranscriptCues(slides: List<ScriptSlideSegment>): String {
            var cursorSec = 0
            val cues = slides.map { s ->
                val dur = s.durationSeconds.coerceAtLeast(6)
                val cue = com.example.data.model.TranscriptCue(
                    startSec = cursorSec,
                    endSec = cursorSec + dur,
                    slideIndex = s.slideIndex,
                    heading = s.title,
                    text = s.narrationText.ifBlank { s.captionText }
                )
                cursorSec += dur
                cue
            }
            return ModularJsonCodec.encodeCues(cues)
        }
    }
}
