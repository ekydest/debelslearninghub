package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CourseStatus {
    DRAFT, PUBLISHED, ARCHIVED;

    companion object {
        fun fromRaw(raw: String?): CourseStatus =
            entries.firstOrNull { it.name == raw } ?: PUBLISHED
    }
}

enum class VideoJobStatus(val displayLabel: String) {
    PENDING("Pending"),
    PROCESSING("Processing"),
    GENERATING_NARRATION("Generating narration"),
    RENDERING_VIDEO("Rendering video"),
    COMPLETED("Completed"),
    FAILED("Failed");

    companion object {
        fun fromRaw(raw: String?): VideoJobStatus {
            val normalized = raw?.trim().orEmpty()
            entries.firstOrNull {
                it.name.equals(normalized, ignoreCase = true) ||
                    it.displayLabel.equals(normalized, ignoreCase = true)
            }?.let { return it }
            return when (normalized.uppercase()) {
                "QUEUED" -> PENDING
                "EXTRACTING", "SCRIPTING" -> PROCESSING
                "NARRATING" -> GENERATING_NARRATION
                "RENDERING" -> RENDERING_VIDEO
                "READY" -> COMPLETED
                else -> PENDING
            }
        }
    }
}

enum class VideoReviewStatus {
    NONE, DRAFT, APPROVED, PUBLISHED;

    companion object {
        fun fromRaw(raw: String?): VideoReviewStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class SubmoduleQuestionType(val label: String) {
    MCQ("Multiple Choice"),
    TRUE_FALSE("True / False"),
    FILL_IN_BLANK("Fill in the Gap"),
    SHORT_ANSWER("Short Answer"),
    PRACTICAL("Practical Task");

    companion object {
        fun fromRaw(raw: String?): SubmoduleQuestionType =
            entries.firstOrNull { it.name == raw } ?: MCQ
    }
}

@Keep
@IgnoreExtraProperties
data class CourseModule(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val title: String = "",
    val description: String = "",
    val learningObjectives: List<String> = emptyList(),
    val sortOrder: Long = 1L,
    val published: Boolean = true,
    val requireAllSubmodules: Boolean = true,
    val requiredSubmoduleIds: List<String> = emptyList(),
    val requireAssessmentPass: Boolean = false,
    val minAssessmentScore: Long = 70L,
    val completionRuleSummary: String = "Complete all published submodules",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseSubmodule(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val title: String = "",
    val description: String = "",
    val learningObjectives: List<String> = emptyList(),
    val estimatedMinutes: Long = 20L,
    val sortOrder: Long = 1L,
    val published: Boolean = true,
    val keyLearningPoints: List<String> = emptyList(),
    val practiceExercises: List<String> = emptyList(),
    val studyNotesMarkdown: String = "",
    val codeSnippet: String = "",
    val legacyLessonId: String = "",
    val videoReviewStatus: String = VideoReviewStatus.NONE.name,
    val activeVideoId: String = "",
    val activeScriptId: String = "",
    val activeJobId: String = "",
    val requiredForModuleCompletion: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningMaterial(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val fileName: String = "",
    val fileFormat: String = "TXT",
    val mimeType: String = "text/plain",
    val localFilePath: String = "",
    val downloadUrl: String = "",
    val fileSizeBytes: Long = 0L,
    val extractedText: String = "",
    val extractedHeadings: List<String> = emptyList(),
    val extractedSummary: String = "",
    val downloadableByStudents: Boolean = true,
    val uploadedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ScriptSlideSegment(
    val slideIndex: Int = 1,
    val slideType: String = "CONCEPT",
    val title: String = "",
    val bulletPoints: List<String> = emptyList(),
    val highlightedKeywords: List<String> = emptyList(),
    val diagramSketch: String = "",
    val practicalExample: String = "",
    val captionText: String = "",
    val narrationText: String = "",
    val durationSeconds: Int = 12
)

@Keep
@IgnoreExtraProperties
data class LessonScript(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val sourceMaterialId: String = "",
    val title: String = "",
    val fullNarrationScript: String = "",
    val recapSummary: String = "",
    val keyTermsGlossary: List<String> = emptyList(),
    val slidesJson: String = "[]",
    val groundedInSourceOnly: Boolean = true,
    val editedByInstructor: Boolean = false,
    val approved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoicePreferences(
    val voiceGender: String = "FEMALE",
    val accentCode: String = "en-NG",
    val voiceName: String = "Classroom Instructor",
    val speakingRate: Double = 1.0,
    val pronunciationHints: String = "",
    val autoPublish: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class VideoGenerationJob(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val materialId: String = "",
    val scriptId: String = "",
    val failedStage: String = "",
    val status: String = VideoJobStatus.PENDING.name,
    val stageLabel: String = "Pending AI lesson synthesis",
    val progressPercent: Long = 0L,
    val providerMode: String = "FIREBASE_AI_AND_STUDIO",
    val voiceGender: String = "FEMALE",
    val accentCode: String = "en-NG",
    val voiceName: String = "Classroom Instructor",
    val speakingRate: Double = 1.0,
    val pronunciationHints: String = "",
    val autoPublish: Boolean = false,
    val retryCount: Long = 0L,
    val errorMessage: String = "",
    val outputVideoId: String = "",
    val triggeredBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GeneratedVideo(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val scriptId: String = "",
    val title: String = "",
    val localMp4Path: String = "",
    val remoteVideoUrl: String = "",
    val thumbnailPath: String = "",
    val durationSeconds: Long = 0L,
    val slideCount: Long = 0L,
    val hasAudioTrack: Boolean = false,
    val audioNotice: String = "",
    val voiceGender: String = "FEMALE",
    val accentCode: String = "en-NG",
    val speakingRate: Double = 1.0,
    val reviewStatus: String = VideoReviewStatus.DRAFT.name,
    val published: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TranscriptCue(
    val startSec: Int = 0,
    val endSec: Int = 10,
    val slideIndex: Int = 1,
    val heading: String = "",
    val text: String = ""
)

@Keep
@IgnoreExtraProperties
data class LessonTranscript(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val videoId: String = "",
    val fullText: String = "",
    val cuesJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonAssessment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val title: String = "",
    val passMarkPercent: Long = 70L,
    val maxAttempts: Long = 5L,
    val aiGenerated: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssessmentQuestion(
    @DocumentId val id: String = "",
    val assessmentId: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val prompt: String = "",
    val questionType: String = "MCQ",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Long = 0L,
    val correctAnswerText: String = "",
    val explanation: String = "",
    val points: Long = 10L,
    val sortOrder: Long = 1L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentVideoProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val videoId: String = "",
    val lastPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val watchPercent: Long = 0L,
    val completedVideo: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentSubmoduleProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val completed: Boolean = false,
    val videoWatchedPercent: Long = 0L,
    val bestAssessmentScore: Long = 0L,
    val assessmentPassed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModuleCompletionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val completedSubmodulesCount: Long = 0L,
    val totalSubmodulesCount: Long = 0L,
    val progressPercent: Long = 0L,
    val completed: Boolean = false,
    val gateNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuestionAnswerOutcome(
    val questionId: String = "",
    val prompt: String = "",
    val questionType: String = "MCQ",
    val userAnswer: String = "",
    val correctAnswer: String = "",
    val correct: Boolean = false,
    val explanation: String = "",
    val earnedPoints: Long = 0L,
    val maxPoints: Long = 10L
)

@Keep
@IgnoreExtraProperties
data class AssessmentAttemptRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val assessmentId: String = "",
    val courseId: String = "",
    val moduleId: String = "",
    val submoduleId: String = "",
    val attemptNumber: Long = 1L,
    val scorePercent: Long = 0L,
    val passed: Boolean = false,
    val breakdownJson: String = "[]",
    @ServerTimestamp val createdAt: Timestamp? = null
)
