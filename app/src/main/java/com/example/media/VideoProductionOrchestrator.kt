package com.example.media

import android.content.Context
import android.util.Log
import com.example.ai.AiLessonArchitectService
import com.example.data.local.ModularJsonCodec
import com.example.data.local.ModularLocalStoreManager
import com.example.data.model.Course
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
import com.example.data.model.GeneratedVideo
import com.example.data.model.LearningMaterial
import com.example.data.model.LessonScript
import com.example.data.model.LessonTranscript
import com.example.data.model.ScriptSlideSegment
import com.example.data.model.VideoGenerationJob
import com.example.data.model.VideoJobStatus
import com.example.data.model.VideoReviewStatus
import com.example.data.model.VoicePreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Coordinates the automated AI teaching video pipeline:
 * 1. Pending -> Processing: Extract notes & synthesize grounded instructional script via Firebase AI Logic
 *    (saved immediately to prevent losing generated script content if downstream steps fail)
 * 2. Generating narration: Synthesize classroom voice narration (gender, accent, speed, pronunciation hints)
 * 3. Rendering video: Render presentation slides & mux H.264/AAC MP4 (via optional backend relay or on-device renderer)
 * 4. Completed: Save assets cleanly without clobbering existing APPROVED/PUBLISHED videos on failure.
 */
class VideoProductionOrchestrator(
    private val context: Context,
    private val modularStore: ModularLocalStoreManager,
    private val aiArchitect: AiLessonArchitectService = AiLessonArchitectService(),
    private val voiceEngine: VoiceNarrationEngine = VoiceNarrationEngine(context)
) {

    suspend fun runFullVideoGeneration(
        actorEmail: String,
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        material: LearningMaterial,
        voicePrefs: VoicePreferences,
        previousRetryCount: Long = 0L,
        existingScript: LessonScript? = null,
        resumeFromSavedScript: Boolean = false,
        onScriptReady: (LessonScript) -> Unit = {},
        onJobProgress: (VideoGenerationJob) -> Unit = {},
        onComplete: (GeneratedVideo, LessonScript, LessonTranscript, VideoGenerationJob) -> Unit = { _, _, _, _ -> }
    ): Result<GeneratedVideo> {
        val jobId = "vjob_${submodule.id.takeLast(6)}_${UUID.randomUUID().toString().take(6)}"
        val relayActive = BackendVideoRelayConfig.isRelayConfigured(context)
        var lastStage = VideoJobStatus.PENDING
        var savedScriptId = if (resumeFromSavedScript && existingScript != null) existingScript.id else ""

        var currentJob = VideoGenerationJob(
            id = jobId,
            courseId = course.id,
            moduleId = module.id,
            submoduleId = submodule.id,
            materialId = material.id,
            scriptId = savedScriptId,
            failedStage = "",
            status = VideoJobStatus.PENDING.name,
            stageLabel = if (resumeFromSavedScript && existingScript != null) {
                "Resuming from saved AI script without regeneration"
            } else {
                "Pending AI lesson preparation"
            },
            progressPercent = 8L,
            providerMode = if (relayActive) "BACKEND_RELAY" else "FIREBASE_AI_AND_STUDIO",
            voiceGender = voicePrefs.voiceGender,
            accentCode = voicePrefs.accentCode,
            voiceName = voicePrefs.voiceName,
            speakingRate = voicePrefs.speakingRate,
            pronunciationHints = voicePrefs.pronunciationHints,
            autoPublish = voicePrefs.autoPublish,
            retryCount = previousRetryCount,
            triggeredBy = actorEmail
        )
        emitProgress(currentJob, onJobProgress)

        return try {
            val sourceText = material.extractedText.ifBlank { submodule.studyNotesMarkdown }
            val script: LessonScript
            val slides: List<ScriptSlideSegment>
            val keyPoints: List<String>
            val exercises: List<String>

            if (resumeFromSavedScript && existingScript != null) {
                script = existingScript
                slides = decodeSlidesWithFallback(existingScript, submodule)
                keyPoints = submodule.keyLearningPoints
                exercises = submodule.practiceExercises
                onScriptReady(script)
            } else {
                lastStage = VideoJobStatus.PROCESSING
                currentJob = currentJob.copy(
                    status = VideoJobStatus.PROCESSING.name,
                    stageLabel = "Processing notes & synthesizing Firebase AI teaching script (${material.fileFormat})",
                    progressPercent = 30L
                )
                emitProgress(currentJob, onJobProgress)

                require(sourceText.isNotBlank()) {
                    "No readable educational text found in material '${material.fileName}'."
                }

                val lessonPkg = aiArchitect.generateTeachingScript(
                    courseTitle = course.title,
                    moduleTitle = module.title,
                    submoduleTitle = submodule.title,
                    learningObjectives = submodule.learningObjectives,
                    sourceText = sourceText,
                    headings = material.extractedHeadings,
                    voicePrefs = voicePrefs
                )

                val scriptId = "scr_${submodule.id.takeLast(6)}_${UUID.randomUUID().toString().take(6)}"
                savedScriptId = scriptId
                script = LessonScript(
                    id = scriptId,
                    courseId = course.id,
                    moduleId = module.id,
                    submoduleId = submodule.id,
                    sourceMaterialId = material.id,
                    title = lessonPkg.title,
                    fullNarrationScript = lessonPkg.narrationScript,
                    recapSummary = lessonPkg.recapSummary,
                    keyTermsGlossary = lessonPkg.keyTerms,
                    slidesJson = ModularJsonCodec.encodeSlides(lessonPkg.slides),
                    groundedInSourceOnly = true,
                    editedByInstructor = false,
                    approved = voicePrefs.autoPublish
                )
                slides = lessonPkg.slides
                keyPoints = lessonPkg.keyLearningPoints
                exercises = lessonPkg.practiceExercises

                currentJob = currentJob.copy(
                    scriptId = script.id,
                    progressPercent = 50L,
                    stageLabel = "Saved grounded AI lesson script & slide deck"
                )
                modularStore.saveIntermediateScript(
                    actorEmail = actorEmail,
                    script = script,
                    job = currentJob,
                    keyLearningPoints = keyPoints,
                    practiceExercises = exercises,
                    studyNotesMarkdown = sourceText.take(15_000)
                )
                onScriptReady(script)
                onJobProgress(currentJob)
            }

            val (video, transcript, finalJob) = produceMediaFromScript(
                actorEmail = actorEmail,
                course = course,
                module = module,
                submodule = submodule,
                script = script,
                slides = slides,
                voicePrefs = voicePrefs,
                activeJob = currentJob,
                keyLearningPoints = keyPoints,
                practiceExercises = exercises,
                studyNotesMarkdown = sourceText.take(15_000),
                onStageChange = { stage -> lastStage = stage },
                onJobProgress = onJobProgress
            )
            onComplete(video, script, transcript, finalJob)
            Result.success(video)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI video generation failed at stage=${lastStage.name} for submodule=${submodule.id}", e)
            val failedJob = currentJob.copy(
                scriptId = savedScriptId.ifBlank { currentJob.scriptId },
                failedStage = lastStage.name,
                status = VideoJobStatus.FAILED.name,
                stageLabel = if (savedScriptId.isNotBlank()) {
                    "Failed during ${lastStage.displayLabel} — saved script preserved for retry"
                } else {
                    "Failed during ${lastStage.displayLabel} — tap Retry"
                },
                errorMessage = e.localizedMessage ?: "Failed to generate video lesson.",
                retryCount = previousRetryCount
            )
            modularStore.upsertVideoJob(failedJob)
            onJobProgress(failedJob)
            Result.failure(e)
        }
    }

    suspend fun regenerateVideoFromEditedScript(
        actorEmail: String,
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        editedScript: LessonScript,
        voicePrefs: VoicePreferences,
        onJobProgress: (VideoGenerationJob) -> Unit = {},
        onComplete: (GeneratedVideo, LessonTranscript, VideoGenerationJob) -> Unit = { _, _, _ -> }
    ): Result<GeneratedVideo> {
        val slides = decodeSlidesWithFallback(editedScript, submodule)
        var lastStage = VideoJobStatus.GENERATING_NARRATION
        val job = VideoGenerationJob(
            id = "vjob_regen_${UUID.randomUUID().toString().take(6)}",
            courseId = course.id,
            moduleId = module.id,
            submoduleId = submodule.id,
            materialId = editedScript.sourceMaterialId,
            scriptId = editedScript.id,
            failedStage = "",
            status = VideoJobStatus.GENERATING_NARRATION.name,
            stageLabel = "Generating narration from edited script",
            progressPercent = 60L,
            providerMode = if (BackendVideoRelayConfig.isRelayConfigured(context)) "BACKEND_RELAY" else "FIREBASE_AI_AND_STUDIO",
            voiceGender = voicePrefs.voiceGender,
            accentCode = voicePrefs.accentCode,
            voiceName = voicePrefs.voiceName,
            speakingRate = voicePrefs.speakingRate,
            pronunciationHints = voicePrefs.pronunciationHints,
            autoPublish = voicePrefs.autoPublish,
            triggeredBy = actorEmail
        )
        emitProgress(job, onJobProgress)

        return try {
            val (video, transcript, finalJob) = produceMediaFromScript(
                actorEmail = actorEmail,
                course = course,
                module = module,
                submodule = submodule,
                script = editedScript,
                slides = slides,
                voicePrefs = voicePrefs,
                activeJob = job,
                keyLearningPoints = submodule.keyLearningPoints,
                practiceExercises = submodule.practiceExercises,
                studyNotesMarkdown = submodule.studyNotesMarkdown,
                onStageChange = { stage -> lastStage = stage },
                onJobProgress = onJobProgress
            )
            onComplete(video, transcript, finalJob)
            Result.success(video)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Script regeneration failed at stage=${lastStage.name}", e)
            val failed = job.copy(
                failedStage = lastStage.name,
                status = VideoJobStatus.FAILED.name,
                stageLabel = "Failed during ${lastStage.displayLabel} — script preserved for retry",
                errorMessage = e.localizedMessage ?: "Could not render updated video."
            )
            modularStore.upsertVideoJob(failed)
            onJobProgress(failed)
            Result.failure(e)
        }
    }

    private fun decodeSlidesWithFallback(script: LessonScript, submodule: CourseSubmodule): List<ScriptSlideSegment> {
        return ModularJsonCodec.decodeSlides(script.slidesJson).ifEmpty {
            listOf(
                ScriptSlideSegment(
                    slideIndex = 1,
                    slideType = "CONCEPT",
                    title = submodule.title,
                    bulletPoints = submodule.keyLearningPoints.take(4),
                    captionText = script.fullNarrationScript.take(120),
                    narrationText = script.fullNarrationScript,
                    durationSeconds = 18
                )
            )
        }
    }

    private suspend fun produceMediaFromScript(
        actorEmail: String,
        course: Course,
        module: CourseModule,
        submodule: CourseSubmodule,
        script: LessonScript,
        slides: List<ScriptSlideSegment>,
        voicePrefs: VoicePreferences,
        activeJob: VideoGenerationJob,
        keyLearningPoints: List<String>,
        practiceExercises: List<String>,
        studyNotesMarkdown: String,
        onStageChange: (VideoJobStatus) -> Unit,
        onJobProgress: (VideoGenerationJob) -> Unit
    ): Triple<GeneratedVideo, LessonTranscript, VideoGenerationJob> = withContext(Dispatchers.IO) {
        onStageChange(VideoJobStatus.GENERATING_NARRATION)
        val narrateJob = activeJob.copy(
            scriptId = script.id,
            status = VideoJobStatus.GENERATING_NARRATION.name,
            stageLabel = "Generating ${voicePrefs.voiceGender} AI voice narration (${voicePrefs.accentCode})",
            progressPercent = 65L
        )
        emitProgress(narrateJob, onJobProgress)

        val workDir = File(context.cacheDir, "tts_work_${submodule.id}_${System.currentTimeMillis()}")
        val narrationResult = voiceEngine.synthesizeNarration(workDir, slides, voicePrefs)

        onStageChange(VideoJobStatus.RENDERING_VIDEO)
        val renderJob = narrateJob.copy(
            status = VideoJobStatus.RENDERING_VIDEO.name,
            stageLabel = "Rendering ${slides.size} synchronized slides & audio into MP4 video",
            progressPercent = 85L
        )
        emitProgress(renderJob, onJobProgress)

        val videoDir = File(context.filesDir, "generated_videos").apply { mkdirs() }
        val safeSubId = submodule.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val outMp4 = File(videoDir, "${safeSubId}_${System.currentTimeMillis()}.mp4")
        val thumbFile = File(videoDir, "${safeSubId}_thumb.jpg")

        val renderedAssets = mutableListOf<RenderedSlideAsset>()
        try {
            slides.forEachIndexed { idx, slide ->
                val bmp = SlideDeckRenderer.renderSlideBitmap(
                    courseTitle = course.title,
                    moduleTitle = module.title,
                    submoduleTitle = submodule.title,
                    slide = slide,
                    totalSlides = slides.size
                )
                if (idx == 0) {
                    SlideDeckRenderer.saveThumbnailJpeg(bmp, thumbFile)
                }
                val seg = narrationResult.segments.getOrNull(idx)
                renderedAssets.add(
                    RenderedSlideAsset(
                        slideIndex = slide.slideIndex,
                        bitmap = bmp,
                        wavFile = seg?.wavFile,
                        durationMs = seg?.durationMs ?: (slide.durationSeconds * 1000L)
                    )
                )
            }

            // Try optional authenticated backend external video provider first; fallback smoothly to local MP4 muxer
            val remoteRenderedFile = voiceEngine.requestExternalVideoRender(
                courseTitle = course.title,
                moduleTitle = module.title,
                submoduleId = submodule.id,
                slides = slides,
                voicePrefs = voicePrefs,
                destMp4File = outMp4
            )

            val assembly = if (remoteRenderedFile != null) {
                Mp4AssemblyResult(
                    mp4File = remoteRenderedFile,
                    totalDurationSeconds = (renderedAssets.sumOf { it.durationMs } / 1000L).coerceAtLeast(1L),
                    hasAudioTrack = true
                )
            } else {
                Mp4VideoAssembler.assembleSlidesAndAudioToMp4(renderedAssets, outMp4)
            }

            val remoteUrl = voiceEngine.uploadGeneratedVideoIfConfigured(assembly.mp4File, submodule.id)

            val videoId = "vid_${submodule.id.takeLast(6)}_${UUID.randomUUID().toString().take(6)}"
            val reviewStatus = if (voicePrefs.autoPublish) {
                VideoReviewStatus.PUBLISHED.name
            } else {
                VideoReviewStatus.DRAFT.name
            }
            val video = GeneratedVideo(
                id = videoId,
                courseId = course.id,
                moduleId = module.id,
                submoduleId = submodule.id,
                scriptId = script.id,
                title = script.title,
                localMp4Path = assembly.mp4File.absolutePath,
                remoteVideoUrl = remoteUrl,
                thumbnailPath = thumbFile.absolutePath,
                durationSeconds = assembly.totalDurationSeconds,
                slideCount = slides.size.toLong(),
                hasAudioTrack = assembly.hasAudioTrack,
                audioNotice = narrationResult.audioNotice,
                voiceGender = voicePrefs.voiceGender,
                accentCode = voicePrefs.accentCode,
                speakingRate = voicePrefs.speakingRate,
                reviewStatus = reviewStatus,
                published = voicePrefs.autoPublish
            )

            // Update cues to align accurately with final synthesized durations
            var cursorSec = 0
            val syncedCues = slides.mapIndexed { idx, seg ->
                val durSec = ((renderedAssets.getOrNull(idx)?.durationMs ?: 10_000L) / 1000L).toInt().coerceAtLeast(3)
                val cue = com.example.data.model.TranscriptCue(
                    startSec = cursorSec,
                    endSec = cursorSec + durSec,
                    slideIndex = seg.slideIndex,
                    heading = seg.title,
                    text = seg.narrationText.ifBlank { seg.captionText }
                )
                cursorSec += durSec
                cue
            }

            val transcript = LessonTranscript(
                id = "tr_${submodule.id.takeLast(6)}_${UUID.randomUUID().toString().take(6)}",
                courseId = course.id,
                moduleId = module.id,
                submoduleId = submodule.id,
                videoId = videoId,
                fullText = script.fullNarrationScript,
                cuesJson = ModularJsonCodec.encodeCues(syncedCues)
            )

            val completedJob = renderJob.copy(
                scriptId = script.id,
                failedStage = "",
                status = VideoJobStatus.COMPLETED.name,
                stageLabel = if (voicePrefs.autoPublish) "Video completed & published" else "Video completed — ready for review",
                progressPercent = 100L,
                errorMessage = "",
                outputVideoId = videoId
            )

            modularStore.saveGeneratedAssets(
                actorEmail = actorEmail,
                script = script,
                video = video,
                transcript = transcript,
                job = completedJob,
                keyLearningPoints = keyLearningPoints,
                practiceExercises = practiceExercises,
                studyNotesMarkdown = studyNotesMarkdown
            )
            onJobProgress(completedJob)
            Triple(video, transcript, completedJob)
        } finally {
            renderedAssets.forEach { it.bitmap.recycle() }
            runCatching { workDir.deleteRecursively() }
        }
    }

    private fun emitProgress(job: VideoGenerationJob, onProgress: (VideoGenerationJob) -> Unit) {
        modularStore.upsertVideoJob(job)
        onProgress(job)
    }

    companion object {
        private const val TAG = "VideoProductionOrchestrator"
    }
}
