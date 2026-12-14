package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AssessmentAttemptRecord
import com.example.data.model.AssessmentQuestion
import com.example.data.model.Course
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
import com.example.data.model.GeneratedVideo
import com.example.data.model.LearningMaterial
import com.example.data.model.LessonAssessment
import com.example.data.model.LessonScript
import com.example.data.model.LessonTranscript
import com.example.data.model.ModuleCompletionRecord
import com.example.data.model.StudentSubmoduleProgress
import com.example.data.model.StudentVideoProgress
import com.example.data.model.VideoGenerationJob
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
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

/**
 * Typed Firestore synchronization layer for Modular Course Management, AI Video Generation
 * metadata/jobs, 5-type submodule assessments, and student resume/completion progress.
 */
class ModularCourseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun observeModulesForCourse(courseId: String, includeUnpublished: Boolean): Flow<List<CourseModule>> = flow {
        requireUid()
        if (courseId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = if (includeUnpublished) {
            db.collection("course_modules").whereEqualTo("courseId", courseId)
        } else {
            db.collection("course_modules").whereEqualTo("courseId", courseId).whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(CourseModule::class.java, ServerTimestampBehavior.ESTIMATE).sortedBy { it.sortOrder } }
                .catch { err ->
                    logStreamError("course_modules", OperationType.LIST, err)
                    throw err
                }
        )
    }

    fun observeSubmodulesForCourse(courseId: String, includeUnpublished: Boolean): Flow<List<CourseSubmodule>> = flow {
        requireUid()
        if (courseId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = if (includeUnpublished) {
            db.collection("course_submodules").whereEqualTo("courseId", courseId)
        } else {
            db.collection("course_submodules").whereEqualTo("courseId", courseId).whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(CourseSubmodule::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<CourseSubmodule> { it.moduleId }.thenBy { it.sortOrder })
                }
                .catch { err ->
                    logStreamError("course_submodules", OperationType.LIST, err)
                    throw err
                }
        )
    }

    fun observeUserVideoProgress(userId: String): Flow<List<StudentVideoProgress>> = flow {
        requireUid()
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("video_progress")
                .snapshots()
                .map { it.toObjects(StudentVideoProgress::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { err ->
                    logStreamError("users/$userId/video_progress", OperationType.LIST, err)
                    throw err
                }
        )
    }

    fun observeUserSubmoduleProgress(userId: String): Flow<List<StudentSubmoduleProgress>> = flow {
        requireUid()
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("submodule_progress")
                .snapshots()
                .map { it.toObjects(StudentSubmoduleProgress::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { err ->
                    logStreamError("users/$userId/submodule_progress", OperationType.LIST, err)
                    throw err
                }
        )
    }

    fun observeUserModuleCompletions(userId: String): Flow<List<ModuleCompletionRecord>> = flow {
        requireUid()
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("module_completions")
                .snapshots()
                .map { it.toObjects(ModuleCompletionRecord::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { err ->
                    logStreamError("users/$userId/module_completions", OperationType.LIST, err)
                    throw err
                }
        )
    }

    suspend fun upsertCourseMetadata(course: Course): Result<Unit> {
        requireUid()
        val path = "courses/${course.id}"
        return runCatchingWrite(path) {
            val docRef = db.document(path)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to course.title.take(150),
                        "summary" to course.summary.take(1500),
                        "level" to course.level,
                        "durationHours" to course.durationHours.coerceIn(1L, 1000L),
                        "priceNgn" to course.priceNgn.coerceAtLeast(0L),
                        "certificateTier" to course.certificateTier,
                        "prerequisites" to course.prerequisites.take(300),
                        "lessonCount" to course.lessonCount.coerceIn(0L, 500L),
                        "published" to course.published,
                        "courseCode" to course.courseCode.take(40),
                        "category" to course.category.take(120),
                        "thumbnailUrl" to course.thumbnailUrl.take(500),
                        "learningObjectives" to course.learningObjectives.take(20),
                        "status" to course.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "academyId" to course.academyId,
                        "academyName" to course.academyName.take(120),
                        "title" to course.title.take(150),
                        "summary" to course.summary.take(1500),
                        "level" to course.level,
                        "durationHours" to course.durationHours.coerceIn(1L, 1000L),
                        "priceNgn" to course.priceNgn.coerceAtLeast(0L),
                        "certificateTier" to course.certificateTier,
                        "instructorId" to course.instructorId.ifBlank { requireUid() },
                        "instructorName" to course.instructorName.take(120),
                        "prerequisites" to course.prerequisites.take(300),
                        "lessonCount" to course.lessonCount.coerceIn(0L, 500L),
                        "published" to course.published,
                        "courseCode" to course.courseCode.take(40),
                        "category" to course.category.take(120),
                        "thumbnailUrl" to course.thumbnailUrl.take(500),
                        "learningObjectives" to course.learningObjectives.take(20),
                        "status" to course.status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun upsertModule(module: CourseModule): Result<Unit> {
        requireUid()
        val path = "course_modules/${module.id}"
        return runCatchingWrite(path) {
            val docRef = db.document(path)
            val snap = docRef.get().await()
            val common = mapOf(
                "title" to module.title.take(150),
                "description" to module.description.take(1500),
                "learningObjectives" to module.learningObjectives.take(20),
                "sortOrder" to module.sortOrder.coerceIn(1L, 500L),
                "published" to module.published,
                "requireAllSubmodules" to module.requireAllSubmodules,
                "requiredSubmoduleIds" to module.requiredSubmoduleIds.take(100),
                "requireAssessmentPass" to module.requireAssessmentPass,
                "minAssessmentScore" to module.minAssessmentScore.coerceIn(0L, 100L),
                "completionRuleSummary" to module.completionRuleSummary.take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(
                    common + mapOf(
                        "courseId" to module.courseId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun deleteModule(moduleId: String): Result<Unit> {
        requireUid()
        return runCatchingWrite("course_modules/$moduleId") {
            db.collection("course_modules").document(moduleId).delete().await()
        }
    }

    suspend fun upsertSubmodule(sub: CourseSubmodule): Result<Unit> {
        requireUid()
        val path = "course_submodules/${sub.id}"
        return runCatchingWrite(path) {
            val docRef = db.document(path)
            val snap = docRef.get().await()
            val common = mapOf(
                "moduleId" to sub.moduleId,
                "title" to sub.title.take(180),
                "description" to sub.description.take(1500),
                "learningObjectives" to sub.learningObjectives.take(20),
                "estimatedMinutes" to sub.estimatedMinutes.coerceIn(1L, 600L),
                "sortOrder" to sub.sortOrder.coerceIn(1L, 500L),
                "published" to sub.published,
                "keyLearningPoints" to sub.keyLearningPoints.take(25),
                "practiceExercises" to sub.practiceExercises.take(25),
                "studyNotesMarkdown" to sub.studyNotesMarkdown.take(20000),
                "codeSnippet" to sub.codeSnippet.take(8000),
                "legacyLessonId" to sub.legacyLessonId.take(128),
                "videoReviewStatus" to sub.videoReviewStatus,
                "activeVideoId" to sub.activeVideoId.take(128),
                "activeScriptId" to sub.activeScriptId.take(128),
                "activeJobId" to sub.activeJobId.take(128),
                "requiredForModuleCompletion" to sub.requiredForModuleCompletion,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(common).await()
            } else {
                docRef.set(
                    common + mapOf(
                        "courseId" to sub.courseId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun deleteSubmodule(submoduleId: String): Result<Unit> {
        requireUid()
        return runCatchingWrite("course_submodules/$submoduleId") {
            db.collection("course_submodules").document(submoduleId).delete().await()
        }
    }

    suspend fun upsertLearningMaterial(mat: LearningMaterial): Result<Unit> {
        requireUid()
        val path = "learning_materials/${mat.id}"
        return runCatchingWrite(path) {
            db.document(path).set(
                mapOf(
                    "courseId" to mat.courseId,
                    "moduleId" to mat.moduleId,
                    "submoduleId" to mat.submoduleId,
                    "fileName" to mat.fileName.take(200),
                    "fileFormat" to mat.fileFormat,
                    "mimeType" to mat.mimeType.take(120),
                    "localFilePath" to mat.localFilePath.take(500),
                    "downloadUrl" to mat.downloadUrl.take(500),
                    "fileSizeBytes" to mat.fileSizeBytes.coerceIn(0L, 26_214_400L),
                    "extractedText" to mat.extractedText.take(30000),
                    "extractedHeadings" to mat.extractedHeadings.take(50),
                    "extractedSummary" to mat.extractedSummary.take(2000),
                    "downloadableByStudents" to mat.downloadableByStudents,
                    "uploadedBy" to mat.uploadedBy.take(150),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun upsertAiGenerationBundle(
        script: LessonScript,
        video: GeneratedVideo,
        transcript: LessonTranscript,
        job: VideoGenerationJob
    ): Result<Unit> {
        requireUid()
        return runCatchingWrite("generated_videos/${video.id}") {
            db.collection("lesson_scripts").document(script.id).set(
                mapOf(
                    "courseId" to script.courseId,
                    "moduleId" to script.moduleId,
                    "submoduleId" to script.submoduleId,
                    "sourceMaterialId" to script.sourceMaterialId,
                    "title" to script.title.take(200),
                    "fullNarrationScript" to script.fullNarrationScript.take(30000),
                    "recapSummary" to script.recapSummary.take(3000),
                    "keyTermsGlossary" to script.keyTermsGlossary.take(40),
                    "slidesJson" to script.slidesJson.take(40000),
                    "groundedInSourceOnly" to script.groundedInSourceOnly,
                    "editedByInstructor" to script.editedByInstructor,
                    "approved" to script.approved,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("generated_videos").document(video.id).set(
                mapOf(
                    "courseId" to video.courseId,
                    "moduleId" to video.moduleId,
                    "submoduleId" to video.submoduleId,
                    "scriptId" to video.scriptId,
                    "title" to video.title.take(200),
                    "localMp4Path" to video.localMp4Path.take(500),
                    "remoteVideoUrl" to video.remoteVideoUrl.take(500),
                    "thumbnailPath" to video.thumbnailPath.take(500),
                    "durationSeconds" to video.durationSeconds.coerceIn(0L, 36000L),
                    "slideCount" to video.slideCount.coerceIn(0L, 200L),
                    "hasAudioTrack" to video.hasAudioTrack,
                    "audioNotice" to video.audioNotice.take(500),
                    "voiceGender" to video.voiceGender,
                    "accentCode" to video.accentCode.take(30),
                    "speakingRate" to video.speakingRate.coerceIn(0.5, 2.5),
                    "reviewStatus" to video.reviewStatus,
                    "published" to video.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("lesson_transcripts").document(transcript.id).set(
                mapOf(
                    "courseId" to transcript.courseId,
                    "moduleId" to transcript.moduleId,
                    "submoduleId" to transcript.submoduleId,
                    "videoId" to transcript.videoId,
                    "fullText" to transcript.fullText.take(35000),
                    "cuesJson" to transcript.cuesJson.take(40000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            upsertJob(job).getOrThrow()
        }
    }

    suspend fun upsertScriptOnly(script: LessonScript): Result<Unit> {
        requireUid()
        val path = "lesson_scripts/${script.id}"
        return runCatchingWrite(path) {
            db.document(path).set(
                mapOf(
                    "courseId" to script.courseId,
                    "moduleId" to script.moduleId,
                    "submoduleId" to script.submoduleId,
                    "sourceMaterialId" to script.sourceMaterialId,
                    "title" to script.title.take(200),
                    "fullNarrationScript" to script.fullNarrationScript.take(30000),
                    "recapSummary" to script.recapSummary.take(3000),
                    "keyTermsGlossary" to script.keyTermsGlossary.take(40),
                    "slidesJson" to script.slidesJson.take(40000),
                    "groundedInSourceOnly" to script.groundedInSourceOnly,
                    "editedByInstructor" to script.editedByInstructor,
                    "approved" to script.approved,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun upsertJob(job: VideoGenerationJob): Result<Unit> {
        requireUid()
        val path = "video_generation_jobs/${job.id}"
        return runCatchingWrite(path) {
            db.document(path).set(
                mapOf(
                    "courseId" to job.courseId,
                    "moduleId" to job.moduleId,
                    "submoduleId" to job.submoduleId,
                    "materialId" to job.materialId,
                    "scriptId" to job.scriptId.take(128),
                    "failedStage" to job.failedStage.take(80),
                    "status" to job.status,
                    "stageLabel" to job.stageLabel.take(300),
                    "progressPercent" to job.progressPercent.coerceIn(0L, 100L),
                    "providerMode" to job.providerMode.take(80),
                    "voiceGender" to job.voiceGender,
                    "accentCode" to job.accentCode.take(30),
                    "voiceName" to job.voiceName.take(100),
                    "speakingRate" to job.speakingRate.coerceIn(0.5, 2.5),
                    "pronunciationHints" to job.pronunciationHints.take(500),
                    "autoPublish" to job.autoPublish,
                    "retryCount" to job.retryCount.coerceIn(0L, 50L),
                    "errorMessage" to job.errorMessage.take(1000),
                    "outputVideoId" to job.outputVideoId.take(128),
                    "triggeredBy" to job.triggeredBy.take(150),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun upsertAssessmentAndQuestions(
        assessment: LessonAssessment,
        questions: List<AssessmentQuestion>
    ): Result<Unit> {
        requireUid()
        return runCatchingWrite("lesson_assessments/${assessment.id}") {
            db.collection("lesson_assessments").document(assessment.id).set(
                mapOf(
                    "courseId" to assessment.courseId,
                    "moduleId" to assessment.moduleId,
                    "submoduleId" to assessment.submoduleId,
                    "title" to assessment.title.take(180),
                    "passMarkPercent" to assessment.passMarkPercent.coerceIn(1L, 100L),
                    "maxAttempts" to assessment.maxAttempts.coerceIn(1L, 50L),
                    "aiGenerated" to assessment.aiGenerated,
                    "published" to assessment.published,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            questions.forEach { q ->
                db.collection("assessment_questions").document(q.id).set(
                    mapOf(
                        "assessmentId" to q.assessmentId,
                        "courseId" to q.courseId,
                        "moduleId" to q.moduleId,
                        "submoduleId" to q.submoduleId,
                        "prompt" to q.prompt.take(1200),
                        "questionType" to q.questionType,
                        "options" to q.options.take(6),
                        "correctOptionIndex" to q.correctOptionIndex.coerceIn(-1L, 5L),
                        "correctAnswerText" to q.correctAnswerText.take(800),
                        "explanation" to q.explanation.take(1200),
                        "points" to q.points.coerceIn(1L, 100L),
                        "sortOrder" to q.sortOrder.coerceIn(1L, 200L),
                        "published" to q.published,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun saveStudentVideoProgress(progress: StudentVideoProgress): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/video_progress/${progress.id.ifBlank { "vp_${progress.submoduleId}" }}"
        return runCatchingWrite(path) {
            val docRef = db.document(path)
            val exists = docRef.get().await().exists()
            val mutable = mapOf(
                "videoId" to progress.videoId,
                "lastPositionMs" to progress.lastPositionMs.coerceAtLeast(0L),
                "durationMs" to progress.durationMs.coerceAtLeast(0L),
                "watchPercent" to progress.watchPercent.coerceIn(0L, 100L),
                "completedVideo" to progress.completedVideo,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (exists) {
                docRef.update(mutable).await()
            } else {
                docRef.set(
                    mutable + mapOf(
                        "userId" to uid,
                        "courseId" to progress.courseId,
                        "moduleId" to progress.moduleId,
                        "submoduleId" to progress.submoduleId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun saveStudentSubmoduleAndModuleProgress(
        subProgress: StudentSubmoduleProgress,
        moduleRecord: ModuleCompletionRecord?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val spPath = "users/$uid/submodule_progress/${subProgress.id.ifBlank { "sp_${subProgress.submoduleId}" }}"
        return runCatchingWrite(spPath) {
            val spRef = db.document(spPath)
            val spExists = spRef.get().await().exists()
            val spMutable = mapOf(
                "completed" to subProgress.completed,
                "videoWatchedPercent" to subProgress.videoWatchedPercent.coerceIn(0L, 100L),
                "bestAssessmentScore" to subProgress.bestAssessmentScore.coerceIn(0L, 100L),
                "assessmentPassed" to subProgress.assessmentPassed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (spExists) {
                spRef.update(spMutable).await()
            } else {
                spRef.set(
                    spMutable + mapOf(
                        "userId" to uid,
                        "courseId" to subProgress.courseId,
                        "moduleId" to subProgress.moduleId,
                        "submoduleId" to subProgress.submoduleId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (moduleRecord != null) {
                val mcPath = "users/$uid/module_completions/${moduleRecord.moduleId}"
                val mcRef = db.document(mcPath)
                val mcExists = mcRef.get().await().exists()
                val mcMutable = mapOf(
                    "completedSubmodulesCount" to moduleRecord.completedSubmodulesCount.coerceIn(0L, 500L),
                    "totalSubmodulesCount" to moduleRecord.totalSubmodulesCount.coerceIn(0L, 500L),
                    "progressPercent" to moduleRecord.progressPercent.coerceIn(0L, 100L),
                    "completed" to moduleRecord.completed,
                    "gateNote" to moduleRecord.gateNote.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (mcExists) {
                    mcRef.update(mcMutable).await()
                } else {
                    mcRef.set(
                        mcMutable + mapOf(
                            "userId" to uid,
                            "courseId" to moduleRecord.courseId,
                            "moduleId" to moduleRecord.moduleId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    suspend fun recordAssessmentAttempt(attempt: AssessmentAttemptRecord): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "assessment_attempts/${attempt.id}"
        return runCatchingWrite(path) {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "studentName" to attempt.studentName.take(120),
                    "assessmentId" to attempt.assessmentId,
                    "courseId" to attempt.courseId,
                    "moduleId" to attempt.moduleId,
                    "submoduleId" to attempt.submoduleId,
                    "attemptNumber" to attempt.attemptNumber.coerceIn(1L, 50L),
                    "scorePercent" to attempt.scorePercent.coerceIn(0L, 100L),
                    "passed" to attempt.passed,
                    "breakdownJson" to attempt.breakdownJson.take(30000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private suspend inline fun runCatchingWrite(path: String, block: () -> Unit): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(path: String, op: OperationType, error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val exception = fsErr ?: (error as? Exception)
        if (exception != null && auth.currentUser != null) {
            handleFirestoreError(exception, op, path)
        }
    }
}
