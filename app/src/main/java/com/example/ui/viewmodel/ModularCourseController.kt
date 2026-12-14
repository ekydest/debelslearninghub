package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import com.example.ai.AiLessonArchitectService
import com.example.ai.DocumentExtractorService
import com.example.ai.LessonSummaryResult
import com.example.ai.TeachingExplanationResult
import com.example.data.local.LocalLmsStore
import com.example.data.local.ModularJsonCodec
import com.example.data.local.ModularLocalStoreManager
import com.example.data.model.AssessmentAttemptRecord
import com.example.data.model.AssessmentQuestion
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
import com.example.data.model.LearningMaterial
import com.example.data.model.LessonAssessment
import com.example.data.model.LessonScript
import com.example.data.model.ScriptSlideSegment
import com.example.data.model.StudentVideoProgress
import com.example.data.model.VideoGenerationJob
import com.example.data.model.VideoJobStatus
import com.example.data.model.VideoReviewStatus
import com.example.data.model.VoicePreferences
import com.example.data.remote.ModularCourseRepository
import com.example.data.seed.ModularCurriculumMapper
import com.example.domain.GradedAssessmentResult
import com.example.domain.ModularProgressCalculator
import com.example.media.VideoProductionOrchestrator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Coordinates Modular Course Management (Level 1 Course, Level 2 Module, Level 3 Submodule),
 * document upload & extraction, automated AI teaching video generation, 5-type submodule assessments,
 * and student learning/resume progress across local persistence and Firestore.
 */
class ModularCourseController(
    private val scope: CoroutineScope,
    private val localStore: LocalLmsStore,
    private val modularStore: ModularLocalStoreManager,
    private val modularRepoProvider: () -> ModularCourseRepository?,
    private val documentExtractor: DocumentExtractorService?,
    private val aiArchitect: AiLessonArchitectService,
    private val orchestrator: VideoProductionOrchestrator?,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val currentUserNameProvider: () -> String,
    private val hasCloudSession: () -> Boolean,
    private val onBanner: (String) -> Unit,
    private val onError: (String) -> Unit
) {

    private val _isExtractingDocument = MutableStateFlow(false)
    val isExtractingDocument: StateFlow<Boolean> = _isExtractingDocument.asStateFlow()

    private val _activeAiGenerationMessage = MutableStateFlow<String?>(null)
    val activeAiGenerationMessage: StateFlow<String?> = _activeAiGenerationMessage.asStateFlow()

    private val _lastAssessmentResults = MutableStateFlow<Map<String, GradedAssessmentResult>>(emptyMap())
    val lastAssessmentResults: StateFlow<Map<String, GradedAssessmentResult>> = _lastAssessmentResults.asStateFlow()

    private val _aiSummariesBySubmodule = MutableStateFlow<Map<String, LessonSummaryResult>>(emptyMap())
    val aiSummariesBySubmodule: StateFlow<Map<String, LessonSummaryResult>> = _aiSummariesBySubmodule.asStateFlow()

    private val _aiSummaryLoading = MutableStateFlow(false)
    val aiSummaryLoading: StateFlow<Boolean> = _aiSummaryLoading.asStateFlow()

    private val _aiSummaryError = MutableStateFlow<String?>(null)
    val aiSummaryError: StateFlow<String?> = _aiSummaryError.asStateFlow()

    private val _aiExplanationsBySubmodule = MutableStateFlow<Map<String, TeachingExplanationResult>>(emptyMap())
    val aiExplanationsBySubmodule: StateFlow<Map<String, TeachingExplanationResult>> = _aiExplanationsBySubmodule.asStateFlow()

    private val _aiExplanationLoading = MutableStateFlow(false)
    val aiExplanationLoading: StateFlow<Boolean> = _aiExplanationLoading.asStateFlow()

    private val _aiExplanationError = MutableStateFlow<String?>(null)
    val aiExplanationError: StateFlow<String?> = _aiExplanationError.asStateFlow()

    fun resolveModules(course: Course, customLessons: List<CourseLesson>): List<CourseModule> =
        modularStore.resolvedModulesForCourse(course, localStore.currentModularState(), customLessons)

    fun resolveSubmodules(course: Course, customLessons: List<CourseLesson>): List<CourseSubmodule> =
        modularStore.resolvedSubmodulesForCourse(course, localStore.currentModularState(), customLessons)

    fun updateCourseMetadata(updatedCourse: Course) {
        if (updatedCourse.title.trim().length < 2) {
            onError("Enter a valid course title.")
            return
        }
        scope.launch {
            localStore.upsertCourseDetails(currentUserEmail, updatedCourse)
            if (hasCloudSession()) {
                modularRepoProvider()?.upsertCourseMetadata(updatedCourse)
            }
            onBanner("Saved course details for '${updatedCourse.title}'.")
        }
    }

    fun saveCourseModule(
        courseId: String,
        existingModuleId: String?,
        title: String,
        description: String,
        objectivesCsv: String,
        published: Boolean,
        requireAllSubmodules: Boolean,
        requiredSubmoduleIds: List<String>,
        requireAssessmentPass: Boolean,
        minAssessmentScore: Long,
        customLessons: List<CourseLesson> = emptyList(),
        course: Course? = null
    ) {
        if (title.trim().length < 2) {
            onError("Enter a module title before saving.")
            return
        }
        val slice = localStore.currentModularState()
        val existingList = if (course != null) {
            modularStore.resolvedModulesForCourse(course, slice, customLessons)
        } else {
            slice.modulesByCourse[courseId].orEmpty()
        }
        val existing = existingModuleId?.let { id -> existingList.firstOrNull { it.id == id } }
        val moduleId = existing?.id ?: "mod_${courseId.takeLast(6)}_${UUID.randomUUID().toString().take(6)}"
        val sortOrder = existing?.sortOrder ?: ((existingList.maxOfOrNull { it.sortOrder } ?: 0L) + 1L)
        val objectives = objectivesCsv.split("\n", ",").map { it.trim() }.filter { it.isNotBlank() }.take(20)
        val clampedMin = minAssessmentScore.coerceIn(0L, 100L)
        val ruleSummary = buildString {
            append(if (requireAllSubmodules) "All required submodules" else "${requiredSubmoduleIds.size} selected submodule(s)")
            if (requireAssessmentPass) append(" + Assessment >= $clampedMin%")
        }
        val module = CourseModule(
            id = moduleId,
            courseId = courseId,
            title = title.trim().take(150),
            description = description.trim().take(1500),
            learningObjectives = objectives,
            sortOrder = sortOrder,
            published = published,
            requireAllSubmodules = requireAllSubmodules,
            requiredSubmoduleIds = requiredSubmoduleIds.distinct().take(100),
            requireAssessmentPass = requireAssessmentPass,
            minAssessmentScore = clampedMin,
            completionRuleSummary = ruleSummary.take(300)
        )
        scope.launch {
            modularStore.upsertModule(currentUserEmail, module)
            if (hasCloudSession()) {
                modularRepoProvider()?.upsertModule(module)
            }
            onBanner("Module '${module.title}' saved.")
        }
    }

    fun toggleModulePublished(module: CourseModule, published: Boolean) {
        val updated = module.copy(published = published)
        scope.launch {
            modularStore.upsertModule(currentUserEmail, updated)
            if (hasCloudSession()) {
                modularRepoProvider()?.upsertModule(updated)
            }
            onBanner(if (published) "Published '${updated.title}'." else "Unpublished '${updated.title}'.")
        }
    }

    fun deleteModule(courseId: String, moduleId: String) {
        scope.launch {
            modularStore.deleteModule(currentUserEmail, courseId, moduleId)
            if (hasCloudSession()) {
                modularRepoProvider()?.deleteModule(moduleId)
            }
            onBanner("Module removed.")
        }
    }

    fun reorderModules(courseId: String, orderedIds: List<String>) {
        scope.launch {
            modularStore.reorderModules(currentUserEmail, courseId, orderedIds)
            if (hasCloudSession()) {
                val updated = localStore.currentModularState().modulesByCourse[courseId].orEmpty()
                updated.forEach { mod -> modularRepoProvider()?.upsertModule(mod) }
            }
        }
    }

    fun saveCourseSubmodule(
        course: Course,
        moduleId: String,
        existingSubmoduleId: String?,
        title: String,
        description: String,
        objectivesCsv: String,
        estimatedMinutes: Long,
        studyNotesMarkdown: String,
        codeSnippet: String,
        keyPointsCsv: String,
        exercisesCsv: String,
        published: Boolean,
        requiredForModule: Boolean,
        customLessons: List<CourseLesson> = emptyList()
    ) {
        if (title.trim().length < 2) {
            onError("Enter a submodule title before saving.")
            return
        }
        val slice = localStore.currentModularState()
        val existingSubs = modularStore.resolvedSubmodulesForCourse(course, slice, customLessons)
        val existing = existingSubmoduleId?.let { id -> existingSubs.firstOrNull { it.id == id } }
        val moduleSubs = existingSubs.filter { it.moduleId == moduleId }
        val subId = existing?.id ?: "sub_${moduleId.takeLast(6)}_${UUID.randomUUID().toString().take(6)}"
        val sortOrder = existing?.sortOrder ?: ((moduleSubs.maxOfOrNull { it.sortOrder } ?: 0L) + 1L)

        val objectives = objectivesCsv.split("\n", ",").map { it.trim() }.filter { it.isNotBlank() }.take(20)
        val keyPoints = keyPointsCsv.split("\n", ";").map { it.trim() }.filter { it.isNotBlank() }.take(25)
        val exercises = exercisesCsv.split("\n", ";").map { it.trim() }.filter { it.isNotBlank() }.take(25)

        val updated = CourseSubmodule(
            id = subId,
            courseId = course.id,
            moduleId = moduleId,
            title = title.trim().take(180),
            description = description.trim().take(1500),
            learningObjectives = objectives,
            estimatedMinutes = estimatedMinutes.coerceIn(1L, 600L),
            sortOrder = sortOrder,
            published = published,
            keyLearningPoints = keyPoints,
            practiceExercises = exercises,
            studyNotesMarkdown = studyNotesMarkdown.trim().take(20000),
            codeSnippet = codeSnippet.trim().take(8000),
            legacyLessonId = existing?.legacyLessonId.orEmpty(),
            videoReviewStatus = existing?.videoReviewStatus ?: VideoReviewStatus.NONE.name,
            activeVideoId = existing?.activeVideoId.orEmpty(),
            activeScriptId = existing?.activeScriptId.orEmpty(),
            activeJobId = existing?.activeJobId.orEmpty(),
            requiredForModuleCompletion = requiredForModule
        )

        scope.launch {
            modularStore.upsertSubmodule(currentUserEmail, updated)
            if (hasCloudSession()) {
                modularRepoProvider()?.upsertSubmodule(updated)
            }
            onBanner("Submodule '${updated.title}' saved.")
        }
    }

    fun toggleSubmodulePublished(submodule: CourseSubmodule, published: Boolean) {
        val updated = submodule.copy(published = published)
        scope.launch {
            modularStore.upsertSubmodule(currentUserEmail, updated)
            if (hasCloudSession()) {
                modularRepoProvider()?.upsertSubmodule(updated)
            }
            onBanner(if (published) "Submodule published." else "Submodule set to draft.")
        }
    }

    fun deleteSubmodule(courseId: String, submoduleId: String) {
        scope.launch {
            modularStore.deleteSubmodule(currentUserEmail, courseId, submoduleId)
            if (hasCloudSession()) {
                modularRepoProvider()?.deleteSubmodule(submoduleId)
            }
            onBanner("Submodule deleted.")
        }
    }

    fun importMaterialAndAutoGenerateVideo(
        uri: Uri,
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        voicePrefs: VoicePreferences
    ) {
        val extractor = documentExtractor
        val runner = orchestrator
        if (extractor == null || runner == null) {
            onError("Document extraction engine is unavailable in this environment.")
            return
        }
        scope.launch {
            _isExtractingDocument.value = true
            _activeAiGenerationMessage.value = "Reading & extracting uploaded notes..."
            try {
                val extractRes = extractor.importAndExtractFromUri(
                    uri = uri,
                    courseId = course.id,
                    moduleId = module.id,
                    submoduleId = submodule.id,
                    uploadedBy = currentUserEmail
                )
                if (extractRes.isFailure) {
                    val msg = extractRes.exceptionOrNull()?.localizedMessage ?: "Failed to extract document."
                    _activeAiGenerationMessage.value = null
                    onError(msg)
                    return@launch
                }

                val material = extractRes.getOrThrow()
                modularStore.saveLearningMaterial(
                    actorEmail = currentUserEmail,
                    material = material,
                    updatedNotesSummary = material.extractedText
                )
                if (hasCloudSession()) {
                    modularRepoProvider()?.upsertLearningMaterial(material)
                }

                _isExtractingDocument.value = false
                _activeAiGenerationMessage.value = "Notes extracted (${material.fileFormat}). Starting automatic AI teaching video synthesis..."

                executeVideoGenerationInternal(
                    course = course,
                    module = module,
                    submodule = submodule,
                    material = material,
                    voicePrefs = voicePrefs,
                    retryCount = 0L
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ModularCtrl", "Import & AI video pipeline error", e)
                _activeAiGenerationMessage.value = null
                onError(e.localizedMessage ?: "Failed to process uploaded notes.")
            } finally {
                _isExtractingDocument.value = false
            }
        }
    }

    fun triggerOrRetryVideoGeneration(
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        voicePrefs: VoicePreferences,
        previousRetryCount: Long = 0L,
        forceRegenerateScript: Boolean = false
    ) {
        val slice = localStore.currentModularState()
        val existingJob = slice.jobsBySubmodule[submodule.id]
        val savedScript = slice.scriptsBySubmodule[submodule.id]
        val canResumeFromScript = !forceRegenerateScript &&
            existingJob != null &&
            VideoJobStatus.fromRaw(existingJob.status) == VideoJobStatus.FAILED &&
            savedScript != null &&
            existingJob.scriptId.isNotBlank() &&
            existingJob.scriptId == savedScript.id &&
            existingJob.failedStage in listOf(
                VideoJobStatus.GENERATING_NARRATION.name,
                VideoJobStatus.RENDERING_VIDEO.name
            )

        val latestMaterial = slice.materialsBySubmodule[submodule.id].orEmpty().firstOrNull()
            ?: run {
                val fallbackNotes = submodule.studyNotesMarkdown.trim().ifBlank {
                    savedScript?.fullNarrationScript.orEmpty().trim()
                }
                if (fallbackNotes.length < 10) {
                    onError("Upload lesson notes (PDF, DOCX, PPTX, TXT, or Image) or enter study notes before generating an AI video.")
                    return
                }
                LearningMaterial(
                    id = "mat_notes_${submodule.id.takeLast(8)}",
                    courseId = course.id,
                    moduleId = module.id,
                    submoduleId = submodule.id,
                    fileName = "${submodule.title.take(40)}_notes.txt",
                    fileFormat = "TXT",
                    mimeType = "text/plain",
                    fileSizeBytes = fallbackNotes.toByteArray().size.toLong(),
                    extractedText = fallbackNotes,
                    extractedHeadings = submodule.learningObjectives.ifEmpty { listOf(submodule.title) },
                    extractedSummary = submodule.description.ifBlank { fallbackNotes.take(240) },
                    downloadableByStudents = true,
                    uploadedBy = currentUserEmail
                )
            }

        scope.launch {
            modularStore.saveLearningMaterial(currentUserEmail, latestMaterial)
            executeVideoGenerationInternal(
                course = course,
                module = module,
                submodule = submodule,
                material = latestMaterial,
                voicePrefs = voicePrefs,
                retryCount = previousRetryCount,
                existingScript = if (canResumeFromScript) savedScript else null,
                resumeFromSavedScript = canResumeFromScript
            )
        }
    }

    fun summarizeSubmoduleNotes(
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule
    ) {
        val slice = localStore.currentModularState()
        val notes = slice.materialsBySubmodule[submodule.id].orEmpty().firstOrNull()?.extractedText
            ?.ifBlank { null }
            ?: submodule.studyNotesMarkdown.ifBlank { slice.scriptsBySubmodule[submodule.id]?.fullNarrationScript.orEmpty() }

        if (notes.isBlank()) {
            val msg = "Add study notes or upload a document before requesting an AI summary."
            _aiSummaryError.value = msg
            onError(msg)
            return
        }

        scope.launch {
            _aiSummaryLoading.value = true
            _aiSummaryError.value = null
            try {
                val res = aiArchitect.summarizeLessonNotes(
                    courseTitle = course.title,
                    moduleTitle = module.title,
                    submoduleTitle = submodule.title,
                    sourceNotes = notes
                )
                _aiSummariesBySubmodule.value = _aiSummariesBySubmodule.value + (submodule.id to res)
                onBanner("AI summary ready for '${submodule.title}'.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Could not summarize lesson notes."
                _aiSummaryError.value = msg
                onError(msg)
            } finally {
                _aiSummaryLoading.value = false
            }
        }
    }

    fun askAiTeachingExplanation(
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        topicOrQuestion: String
    ) {
        val slice = localStore.currentModularState()
        val notes = slice.materialsBySubmodule[submodule.id].orEmpty().firstOrNull()?.extractedText
            ?.ifBlank { null }
            ?: submodule.studyNotesMarkdown.ifBlank { slice.scriptsBySubmodule[submodule.id]?.fullNarrationScript.orEmpty() }

        if (notes.isBlank()) {
            val msg = "No lesson notes found in '${submodule.title}' for the AI tutor."
            _aiExplanationError.value = msg
            onError(msg)
            return
        }

        scope.launch {
            _aiExplanationLoading.value = true
            _aiExplanationError.value = null
            try {
                val res = aiArchitect.generateTeachingExplanation(
                    courseTitle = course.title,
                    moduleTitle = module.title,
                    submoduleTitle = submodule.title,
                    topicOrQuestion = topicOrQuestion,
                    sourceNotes = notes
                )
                _aiExplanationsBySubmodule.value = _aiExplanationsBySubmodule.value + (submodule.id to res)
                onBanner("AI explanation generated for '${res.conceptTitle}'.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Could not generate teaching explanation."
                _aiExplanationError.value = msg
                onError(msg)
            } finally {
                _aiExplanationLoading.value = false
            }
        }
    }

    private suspend fun executeVideoGenerationInternal(
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        material: LearningMaterial,
        voicePrefs: VoicePreferences,
        retryCount: Long,
        existingScript: LessonScript? = null,
        resumeFromSavedScript: Boolean = false
    ) {
        val runner = orchestrator ?: run {
            onError("AI video studio unavailable.")
            return
        }
        val repo = if (hasCloudSession()) modularRepoProvider() else null

        var intermediateScript: LessonScript? = existingScript
        var capturedScript: LessonScript? = null
        var capturedTranscript: com.example.data.model.LessonTranscript? = null
        var capturedJob: VideoGenerationJob? = null

        val result = runner.runFullVideoGeneration(
            actorEmail = currentUserEmail,
            course = course,
            module = module,
            submodule = submodule,
            material = material,
            voicePrefs = voicePrefs,
            previousRetryCount = retryCount,
            existingScript = existingScript,
            resumeFromSavedScript = resumeFromSavedScript,
            onScriptReady = { sc ->
                intermediateScript = sc
            },
            onJobProgress = { job ->
                _activeAiGenerationMessage.value = "${job.progressPercent}% — ${job.stageLabel}"
            },
            onComplete = { _, script, transcript, job ->
                capturedScript = script
                capturedTranscript = transcript
                capturedJob = job
            }
        )

        result.onSuccess { video ->
            if (repo != null && capturedScript != null && capturedTranscript != null && capturedJob != null) {
                repo.upsertAiGenerationBundle(capturedScript!!, video, capturedTranscript!!, capturedJob!!)
                val refreshedSub = localStore.currentModularState()
                    .submodulesByCourse[course.id].orEmpty()
                    .firstOrNull { it.id == submodule.id }
                if (refreshedSub != null) {
                    repo.upsertSubmodule(refreshedSub)
                }
            }
            _activeAiGenerationMessage.value = null
            onBanner("AI teaching video '${video.title}' completed (${video.reviewStatus})!")
        }.onFailure { err ->
            val job = localStore.currentModularState().jobsBySubmodule[submodule.id]
            if (repo != null) {
                intermediateScript?.let { sc -> repo.upsertScriptOnly(sc) }
                if (job != null) {
                    repo.upsertJob(job)
                }
            }
            _activeAiGenerationMessage.value = null
            onError(err.localizedMessage ?: "AI video generation failed. Tap Retry to resume.")
        }
    }

    fun saveScriptAndOptionallyRegenerate(
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        script: LessonScript,
        updatedNarration: String,
        updatedRecap: String,
        updatedSlides: List<ScriptSlideSegment>,
        voicePrefs: VoicePreferences,
        regenerateVideoNow: Boolean
    ) {
        val edited = script.copy(
            fullNarrationScript = updatedNarration.trim().take(30000),
            recapSummary = updatedRecap.trim().take(3000),
            slidesJson = ModularJsonCodec.encodeSlides(updatedSlides),
            editedByInstructor = true
        )
        scope.launch {
            modularStore.saveScriptEdit(currentUserEmail, edited, approved = edited.approved)
            if (!regenerateVideoNow) {
                onBanner("Saved updated AI teaching script.")
                return@launch
            }
            val runner = orchestrator ?: return@launch
            val repo = if (hasCloudSession()) modularRepoProvider() else null
            var capturedTranscript: com.example.data.model.LessonTranscript? = null
            var capturedJob: VideoGenerationJob? = null
            val res = runner.regenerateVideoFromEditedScript(
                actorEmail = currentUserEmail,
                course = course,
                module = module,
                submodule = submodule,
                editedScript = edited,
                voicePrefs = voicePrefs,
                onJobProgress = { job ->
                    _activeAiGenerationMessage.value = "${job.progressPercent}% — ${job.stageLabel}"
                },
                onComplete = { _, tr, job ->
                    capturedTranscript = tr
                    capturedJob = job
                }
            )
            res.onSuccess { video ->
                if (repo != null && capturedTranscript != null && capturedJob != null) {
                    repo.upsertAiGenerationBundle(edited, video, capturedTranscript!!, capturedJob!!)
                }
                _activeAiGenerationMessage.value = null
                onBanner("Re-rendered AI teaching video from edited script!")
            }.onFailure { err ->
                _activeAiGenerationMessage.value = null
                onError(err.localizedMessage ?: "Failed to regenerate video from edited script.")
            }
        }
    }

    fun updateVideoReviewStatus(courseId: String, submoduleId: String, status: VideoReviewStatus) {
        scope.launch {
            modularStore.updateVideoReviewStatus(currentUserEmail, courseId, submoduleId, status)
            if (hasCloudSession()) {
                val slice = localStore.currentModularState()
                val video = slice.videosBySubmodule[submoduleId]
                val script = slice.scriptsBySubmodule[submoduleId]
                val tr = slice.transcriptsBySubmodule[submoduleId]
                val job = slice.jobsBySubmodule[submoduleId]
                val sub = slice.submodulesByCourse[courseId].orEmpty().firstOrNull { it.id == submoduleId }
                if (video != null && script != null && tr != null && job != null) {
                    modularRepoProvider()?.upsertAiGenerationBundle(script, video, tr, job)
                }
                if (sub != null) {
                    modularRepoProvider()?.upsertSubmodule(sub)
                }
            }
            onBanner("Video status updated to ${status.name}.")
        }
    }

    fun generateAiAssessmentForSubmodule(
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        passMarkPercent: Long = 70L,
        maxAttempts: Long = 5L
    ) {
        val slice = localStore.currentModularState()
        val sourceText = slice.materialsBySubmodule[submodule.id]
            ?.firstOrNull()
            ?.extractedText
            ?.ifBlank { null }
            ?: submodule.studyNotesMarkdown

        if (sourceText.isBlank()) {
            onError("Upload lesson notes or add study text to generate grounded AI assessment questions.")
            return
        }

        scope.launch {
            _activeAiGenerationMessage.value = "Generating 5-type knowledge assessment from uploaded notes..."
            try {
                val assessmentId = "asmt_${submodule.id}"
                val generatedQuestions = aiArchitect.generateGroundedAssessmentQuestions(
                    assessmentId = assessmentId,
                    courseId = course.id,
                    moduleId = module.id,
                    submoduleId = submodule.id,
                    courseTitle = course.title,
                    moduleTitle = module.title,
                    submoduleTitle = submodule.title,
                    sourceText = sourceText
                )
                val assessment = LessonAssessment(
                    id = assessmentId,
                    courseId = course.id,
                    moduleId = module.id,
                    submoduleId = submodule.id,
                    title = "${submodule.title} Knowledge Check",
                    passMarkPercent = passMarkPercent.coerceIn(1L, 100L),
                    maxAttempts = maxAttempts.coerceIn(1L, 50L),
                    aiGenerated = true,
                    published = true
                )
                modularStore.saveAssessmentAndQuestions(
                    actorEmail = currentUserEmail,
                    assessment = assessment,
                    questions = generatedQuestions,
                    replaceAll = true
                )
                if (hasCloudSession()) {
                    modularRepoProvider()?.upsertAssessmentAndQuestions(assessment, generatedQuestions)
                }
                _activeAiGenerationMessage.value = null
                onBanner("Generated ${generatedQuestions.size} grounded questions for '${submodule.title}'!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _activeAiGenerationMessage.value = null
                onError(e.localizedMessage ?: "Could not generate AI assessment.")
            }
        }
    }

    fun saveManualAssessmentQuestion(
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        passMarkPercent: Long,
        maxAttempts: Long,
        existingQuestionId: String?,
        prompt: String,
        questionType: String,
        options: List<String>,
        correctOptionIndex: Long,
        correctAnswerText: String,
        explanation: String,
        points: Long
    ) {
        if (prompt.trim().length < 2) {
            onError("Enter the assessment question prompt.")
            return
        }
        val assessmentId = "asmt_${submodule.id}"
        val cleanOpts = when (questionType) {
            "MCQ" -> options.map { it.trim() }.filter { it.isNotBlank() }.take(6)
            "TRUE_FALSE" -> listOf("True", "False")
            else -> emptyList()
        }
        if (questionType == "MCQ" && cleanOpts.size < 2) {
            onError("Provide at least 2 answer choices for multiple-choice questions.")
            return
        }
        val existingQuestions = localStore.currentModularState().questionsByAssessment[assessmentId].orEmpty()
        val qId = existingQuestionId ?: "aq_${submodule.id.takeLast(6)}_${UUID.randomUUID().toString().take(6)}"
        val q = AssessmentQuestion(
            id = qId,
            assessmentId = assessmentId,
            courseId = course.id,
            moduleId = module.id,
            submoduleId = submodule.id,
            prompt = prompt.trim().take(1200),
            questionType = questionType,
            options = cleanOpts,
            correctOptionIndex = if (cleanOpts.isNotEmpty()) correctOptionIndex.coerceIn(0L, (cleanOpts.size - 1).toLong()) else -1L,
            correctAnswerText = correctAnswerText.trim().take(800),
            explanation = explanation.trim().ifBlank { "Grounded in ${submodule.title} lesson notes." }.take(1200),
            points = points.coerceIn(1L, 100L),
            sortOrder = existingQuestions.firstOrNull { it.id == qId }?.sortOrder ?: (existingQuestions.size + 1L),
            published = true
        )
        val assessment = localStore.currentModularState().assessmentsBySubmodule[submodule.id]?.copy(
            passMarkPercent = passMarkPercent.coerceIn(1L, 100L),
            maxAttempts = maxAttempts.coerceIn(1L, 50L)
        ) ?: LessonAssessment(
            id = assessmentId,
            courseId = course.id,
            moduleId = module.id,
            submoduleId = submodule.id,
            title = "${submodule.title} Assessment",
            passMarkPercent = passMarkPercent.coerceIn(1L, 100L),
            maxAttempts = maxAttempts.coerceIn(1L, 50L),
            aiGenerated = false,
            published = true
        )
        scope.launch {
            modularStore.saveAssessmentAndQuestions(currentUserEmail, assessment, listOf(q), replaceAll = false)
            if (hasCloudSession()) {
                val allQs = localStore.currentModularState().questionsByAssessment[assessmentId].orEmpty()
                modularRepoProvider()?.upsertAssessmentAndQuestions(assessment, allQs)
            }
            onBanner("Submodule assessment question saved.")
        }
    }

    fun deleteSubmoduleQuestion(assessmentId: String, questionId: String) {
        scope.launch {
            modularStore.deleteAssessmentQuestion(currentUserEmail, assessmentId, questionId)
            onBanner("Assessment question removed.")
        }
    }

    fun saveStudentVideoPosition(
        courseId: String,
        moduleId: String,
        submoduleId: String,
        videoId: String,
        positionMs: Long,
        durationMs: Long
    ) {
        scope.launch {
            modularStore.saveStudentVideoProgress(
                userId = currentUserId,
                courseId = courseId,
                moduleId = moduleId,
                submoduleId = submoduleId,
                videoId = videoId,
                positionMs = positionMs,
                durationMs = durationMs
            )
            if (hasCloudSession()) {
                val updated = localStore.currentModularState().videoProgressByUser[currentUserId]?.get(submoduleId)
                if (updated != null) {
                    modularRepoProvider()?.saveStudentVideoProgress(updated)
                }
            }
        }
    }

    fun markSubmoduleCompleted(course: Course, moduleId: String, submoduleId: String, completed: Boolean = true) {
        scope.launch {
            val moduleRec = modularStore.markSubmoduleCompleted(currentUserId, course, moduleId, submoduleId, completed)
            val subProg = localStore.currentModularState().submoduleProgressByUser[currentUserId]?.get(submoduleId)
            if (hasCloudSession() && subProg != null) {
                modularRepoProvider()?.saveStudentSubmoduleAndModuleProgress(subProg, moduleRec)
            }
            onBanner(if (completed) "Submodule completed (+15 XP)!" else "Submodule marked incomplete.")
        }
    }

    fun submitSubmoduleAssessment(
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        assessment: LessonAssessment,
        questions: List<AssessmentQuestion>,
        selectedOptions: Map<String, Int>,
        textAnswers: Map<String, String>
    ) {
        if (questions.isEmpty()) {
            onError("No questions are available in this assessment yet.")
            return
        }
        val existingAttempts = localStore.currentModularState().assessmentAttempts
            .filter { it.userId == currentUserId && it.submoduleId == submodule.id }
        val attemptNum = existingAttempts.size + 1L
        if (attemptNum > assessment.maxAttempts) {
            onError("Maximum attempts (${assessment.maxAttempts}) reached for this submodule assessment.")
            return
        }

        val graded = ModularProgressCalculator.gradeAssessment(
            assessment = assessment,
            questions = questions,
            selectedOptions = selectedOptions,
            textAnswers = textAnswers
        )
        _lastAssessmentResults.value = _lastAssessmentResults.value + (submodule.id to graded)

        val attempt = AssessmentAttemptRecord(
            id = "att_${currentUserId.take(6)}_${submodule.id.takeLast(6)}_$attemptNum",
            userId = currentUserId,
            studentName = currentUserNameProvider(),
            assessmentId = assessment.id,
            courseId = course.id,
            moduleId = module.id,
            submoduleId = submodule.id,
            attemptNumber = attemptNum,
            scorePercent = graded.scorePercent,
            passed = graded.passed,
            breakdownJson = ModularJsonCodec.encodeOutcomes(graded.outcomes)
        )

        scope.launch {
            modularStore.recordSubmoduleAssessmentAttempt(currentUserId, currentUserNameProvider(), attempt)
            val moduleRec = if (graded.passed) {
                modularStore.markSubmoduleCompleted(currentUserId, course, module.id, submodule.id, completed = true)
            } else {
                localStore.currentModularState().moduleCompletionsByUser[currentUserId]?.get(module.id)
            }
            val subProg = localStore.currentModularState().submoduleProgressByUser[currentUserId]?.get(submodule.id)
            if (hasCloudSession()) {
                modularRepoProvider()?.recordAssessmentAttempt(attempt)
                if (subProg != null) {
                    modularRepoProvider()?.saveStudentSubmoduleAndModuleProgress(subProg, moduleRec)
                }
            }
            onBanner(
                if (graded.passed) {
                    "Passed assessment (${graded.scorePercent}%)! Module progress updated."
                } else {
                    "Scored ${graded.scorePercent}% (Pass mark: ${assessment.passMarkPercent}%). Review explanations and retake."
                }
            )
        }
    }
}
