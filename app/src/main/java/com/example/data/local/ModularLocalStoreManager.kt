package com.example.data.local

import com.example.data.model.AssessmentAttemptRecord
import com.example.data.model.AssessmentQuestion
import com.example.data.model.Course
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
import com.example.data.model.Enrollment
import com.example.data.model.GeneratedVideo
import com.example.data.model.LearningMaterial
import com.example.data.model.LessonAssessment
import com.example.data.model.LessonScript
import com.example.data.model.LessonTranscript
import com.example.data.model.ModuleCompletionRecord
import com.example.data.model.StudentSubmoduleProgress
import com.example.data.model.StudentVideoProgress
import com.example.data.model.VideoGenerationJob
import com.example.data.model.VideoJobStatus
import com.example.data.model.VideoReviewStatus
import com.example.data.seed.DefaultCatalog
import com.example.data.seed.ModularCurriculumMapper
import com.example.domain.ModularProgressCalculator

/**
 * Clean facade managing Level 2 Modules, Level 3 Submodules, materials, scripts, AI video jobs,
 * transcripts, submodule assessments, and student progress rollups atop LocalLmsStore.
 */
class ModularLocalStoreManager(private val store: LocalLmsStore) {

    fun resolvedModulesForCourse(course: Course, slice: ModularLmsStateSlice, customLessons: List<com.example.data.model.CourseLesson>): List<CourseModule> {
        val stored = slice.modulesByCourse[course.id]
        if (!stored.isNullOrEmpty()) return stored.sortedBy { it.sortOrder }
        val combinedLessons = (DefaultCatalog.lessonsByCourse[course.id].orEmpty() + customLessons)
            .distinctBy { it.id }
            .sortedBy { it.orderIndex }
        return ModularCurriculumMapper.defaultModulesForCourse(course, combinedLessons)
    }

    fun resolvedSubmodulesForCourse(course: Course, slice: ModularLmsStateSlice, customLessons: List<com.example.data.model.CourseLesson>): List<CourseSubmodule> {
        val stored = slice.submodulesByCourse[course.id]
        if (!stored.isNullOrEmpty()) return stored.sortedBy { it.sortOrder }
        val combinedLessons = (DefaultCatalog.lessonsByCourse[course.id].orEmpty() + customLessons)
            .distinctBy { it.id }
            .sortedBy { it.orderIndex }
        return ModularCurriculumMapper.defaultSubmodulesForCourse(course, combinedLessons)
    }

    private fun materializeCourseIfNeeded(snap: LocalLmsSnapshot, courseId: String): Pair<List<CourseModule>, List<CourseSubmodule>> {
        val slice = snap.modularLms
        val existingMods = slice.modulesByCourse[courseId]
        val existingSubs = slice.submodulesByCourse[courseId]
        if (!existingMods.isNullOrEmpty() && !existingSubs.isNullOrEmpty()) {
            return existingMods to existingSubs
        }
        val course = (DefaultCatalog.courses + snap.customCourses).firstOrNull { it.id == courseId }
            ?: Course(id = courseId, title = "Course", academyName = "Debels Academy")
        val lessons = (DefaultCatalog.lessonsByCourse[courseId].orEmpty() + snap.customLessonsByCourse[courseId].orEmpty())
            .distinctBy { it.id }
        val mods = existingMods?.takeIf { it.isNotEmpty() } ?: ModularCurriculumMapper.defaultModulesForCourse(course, lessons)
        val subs = existingSubs?.takeIf { it.isNotEmpty() } ?: ModularCurriculumMapper.defaultSubmodulesForCourse(course, lessons)
        return mods to subs
    }

    fun upsertModule(actorEmail: String, module: CourseModule) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "UPSERT_MODULE",
            targetType = "course_module",
            targetId = module.id,
            auditDetails = "Saved module '${module.title}'"
        ) { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, module.courseId)
            val list = mods.toMutableList()
            val idx = list.indexOfFirst { it.id == module.id }
            if (idx >= 0) list[idx] = module else list.add(module)
            val sorted = list.sortedBy { it.sortOrder }
            val nextSlice = snap.modularLms.copy(
                modulesByCourse = snap.modularLms.modulesByCourse + (module.courseId to sorted),
                submodulesByCourse = snap.modularLms.submodulesByCourse + (module.courseId to subs)
            )
            snap.copy(modularLms = nextSlice) to Unit
        }
    }

    fun deleteModule(actorEmail: String, courseId: String, moduleId: String) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "DELETE_MODULE",
            targetType = "course_module",
            targetId = moduleId,
            auditDetails = "Deleted module $moduleId from $courseId"
        ) { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, courseId)
            val nextMods = mods.filter { it.id != moduleId }
                .mapIndexed { idx, m -> m.copy(sortOrder = (idx + 1).toLong()) }
            val nextSubs = subs.filter { it.moduleId != moduleId }
            val nextSlice = snap.modularLms.copy(
                modulesByCourse = snap.modularLms.modulesByCourse + (courseId to nextMods),
                submodulesByCourse = snap.modularLms.submodulesByCourse + (courseId to nextSubs)
            )
            snap.copy(modularLms = nextSlice) to Unit
        }
    }

    fun reorderModules(actorEmail: String, courseId: String, orderedModuleIds: List<String>) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "REORDER_MODULES",
            targetType = "course",
            targetId = courseId,
            auditDetails = "Reordered ${orderedModuleIds.size} modules"
        ) { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, courseId)
            val byId = mods.associateBy { it.id }
            val reordered = orderedModuleIds.mapIndexedNotNull { idx, id ->
                byId[id]?.copy(sortOrder = (idx + 1).toLong())
            }.toMutableList()
            mods.filter { it.id !in orderedModuleIds.toSet() }.forEach { leftover ->
                reordered.add(leftover.copy(sortOrder = (reordered.size + 1).toLong()))
            }
            val nextSlice = snap.modularLms.copy(
                modulesByCourse = snap.modularLms.modulesByCourse + (courseId to reordered),
                submodulesByCourse = snap.modularLms.submodulesByCourse + (courseId to subs)
            )
            snap.copy(modularLms = nextSlice) to Unit
        }
    }

    fun upsertSubmodule(actorEmail: String, submodule: CourseSubmodule) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "UPSERT_SUBMODULE",
            targetType = "course_submodule",
            targetId = submodule.id,
            auditDetails = "Saved submodule '${submodule.title}'"
        ) { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, submodule.courseId)
            val list = subs.toMutableList()
            val idx = list.indexOfFirst { it.id == submodule.id }
            if (idx >= 0) list[idx] = submodule else list.add(submodule)
            val sorted = list.sortedWith(compareBy<CourseSubmodule> { it.moduleId }.thenBy { it.sortOrder })
            val nextSlice = snap.modularLms.copy(
                modulesByCourse = snap.modularLms.modulesByCourse + (submodule.courseId to mods),
                submodulesByCourse = snap.modularLms.submodulesByCourse + (submodule.courseId to sorted)
            )
            snap.copy(modularLms = nextSlice) to Unit
        }
    }

    fun deleteSubmodule(actorEmail: String, courseId: String, submoduleId: String) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "DELETE_SUBMODULE",
            targetType = "course_submodule",
            targetId = submoduleId,
            auditDetails = "Deleted submodule $submoduleId"
        ) { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, courseId)
            val nextSubs = subs.filter { it.id != submoduleId }
            val nextSlice = snap.modularLms.copy(
                modulesByCourse = snap.modularLms.modulesByCourse + (courseId to mods),
                submodulesByCourse = snap.modularLms.submodulesByCourse + (courseId to nextSubs)
            )
            snap.copy(modularLms = nextSlice) to Unit
        }
    }

    fun saveLearningMaterial(actorEmail: String, material: LearningMaterial, updatedNotesSummary: String? = null) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "UPLOAD_MATERIAL",
            targetType = "learning_material",
            targetId = material.id,
            auditDetails = "Uploaded '${material.fileName}' (${material.fileFormat}) to ${material.submoduleId}"
        ) { snap ->
            val existing = snap.modularLms.materialsBySubmodule[material.submoduleId].orEmpty().toMutableList()
            val idx = existing.indexOfFirst { it.id == material.id }
            if (idx >= 0) existing[idx] = material else existing.add(0, material)

            var nextSubsMap = snap.modularLms.submodulesByCourse
            if (!updatedNotesSummary.isNullOrBlank()) {
                val (mods, subs) = materializeCourseIfNeeded(snap, material.courseId)
                val updatedSubs = subs.map { sub ->
                    if (sub.id == material.submoduleId && sub.studyNotesMarkdown.isBlank()) {
                        sub.copy(studyNotesMarkdown = updatedNotesSummary.take(15000))
                    } else sub
                }
                nextSubsMap = nextSubsMap + (material.courseId to updatedSubs)
            }

            snap.copy(
                modularLms = snap.modularLms.copy(
                    materialsBySubmodule = snap.modularLms.materialsBySubmodule + (material.submoduleId to existing),
                    submodulesByCourse = nextSubsMap
                )
            ) to Unit
        }
    }

    fun upsertVideoJob(job: VideoGenerationJob) {
        store.mutateModular { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, job.courseId)
            val updatedSubs = subs.map { sub ->
                if (sub.id == job.submoduleId) sub.copy(activeJobId = job.id) else sub
            }
            snap.copy(
                modularLms = snap.modularLms.copy(
                    modulesByCourse = snap.modularLms.modulesByCourse + (job.courseId to mods),
                    submodulesByCourse = snap.modularLms.submodulesByCourse + (job.courseId to updatedSubs),
                    jobsBySubmodule = snap.modularLms.jobsBySubmodule + (job.submoduleId to job)
                )
            ) to Unit
        }
    }

    fun saveIntermediateScript(
        actorEmail: String,
        script: LessonScript,
        job: VideoGenerationJob,
        keyLearningPoints: List<String> = emptyList(),
        practiceExercises: List<String> = emptyList(),
        studyNotesMarkdown: String = ""
    ) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "AI_SCRIPT_SAVED",
            targetType = "lesson_script",
            targetId = script.id,
            auditDetails = "Saved generated script '${script.title}' for ${script.submoduleId}"
        ) { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, script.courseId)
            val updatedSubs = subs.map { sub ->
                if (sub.id == script.submoduleId) {
                    sub.copy(
                        activeScriptId = script.id,
                        activeJobId = job.id,
                        keyLearningPoints = keyLearningPoints.ifEmpty { sub.keyLearningPoints },
                        practiceExercises = practiceExercises.ifEmpty { sub.practiceExercises },
                        studyNotesMarkdown = studyNotesMarkdown.ifBlank { sub.studyNotesMarkdown }
                    )
                } else sub
            }
            snap.copy(
                modularLms = snap.modularLms.copy(
                    modulesByCourse = snap.modularLms.modulesByCourse + (script.courseId to mods),
                    submodulesByCourse = snap.modularLms.submodulesByCourse + (script.courseId to updatedSubs),
                    scriptsBySubmodule = snap.modularLms.scriptsBySubmodule + (script.submoduleId to script),
                    jobsBySubmodule = snap.modularLms.jobsBySubmodule + (script.submoduleId to job.copy(scriptId = script.id))
                )
            ) to Unit
        }
    }

    fun saveGeneratedAssets(
        actorEmail: String,
        script: LessonScript,
        video: GeneratedVideo,
        transcript: LessonTranscript,
        job: VideoGenerationJob,
        keyLearningPoints: List<String> = emptyList(),
        practiceExercises: List<String> = emptyList(),
        studyNotesMarkdown: String = ""
    ) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "AI_VIDEO_GENERATED",
            targetType = "generated_video",
            targetId = video.id,
            auditDetails = "Generated '${video.title}' (${video.reviewStatus}) for ${video.submoduleId}"
        ) { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, video.courseId)
            val updatedSubs = subs.map { sub ->
                if (sub.id == video.submoduleId) {
                    sub.copy(
                        activeVideoId = video.id,
                        activeScriptId = script.id,
                        activeJobId = job.id,
                        videoReviewStatus = video.reviewStatus,
                        keyLearningPoints = keyLearningPoints.ifEmpty { sub.keyLearningPoints },
                        practiceExercises = practiceExercises.ifEmpty { sub.practiceExercises },
                        studyNotesMarkdown = studyNotesMarkdown.ifBlank { sub.studyNotesMarkdown }
                    )
                } else sub
            }
            snap.copy(
                modularLms = snap.modularLms.copy(
                    modulesByCourse = snap.modularLms.modulesByCourse + (video.courseId to mods),
                    submodulesByCourse = snap.modularLms.submodulesByCourse + (video.courseId to updatedSubs),
                    scriptsBySubmodule = snap.modularLms.scriptsBySubmodule + (video.submoduleId to script),
                    videosBySubmodule = snap.modularLms.videosBySubmodule + (video.submoduleId to video),
                    transcriptsBySubmodule = snap.modularLms.transcriptsBySubmodule + (video.submoduleId to transcript),
                    jobsBySubmodule = snap.modularLms.jobsBySubmodule + (video.submoduleId to job.copy(
                        scriptId = script.id,
                        failedStage = "",
                        status = VideoJobStatus.COMPLETED.name,
                        progressPercent = 100L,
                        errorMessage = "",
                        outputVideoId = video.id
                    ))
                )
            ) to Unit
        }
    }

    fun saveScriptEdit(actorEmail: String, script: LessonScript, approved: Boolean = script.approved) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "EDIT_AI_SCRIPT",
            targetType = "lesson_script",
            targetId = script.id,
            auditDetails = "Updated AI script for ${script.submoduleId} (approved=$approved)"
        ) { snap ->
            val updatedScript = script.copy(editedByInstructor = true, approved = approved)
            val existingTr = snap.modularLms.transcriptsBySubmodule[script.submoduleId]
            val nextTr = existingTr?.copy(fullText = script.fullNarrationScript)
            snap.copy(
                modularLms = snap.modularLms.copy(
                    scriptsBySubmodule = snap.modularLms.scriptsBySubmodule + (script.submoduleId to updatedScript),
                    transcriptsBySubmodule = if (nextTr != null) {
                        snap.modularLms.transcriptsBySubmodule + (script.submoduleId to nextTr)
                    } else snap.modularLms.transcriptsBySubmodule
                )
            ) to Unit
        }
    }

    fun updateVideoReviewStatus(actorEmail: String, courseId: String, submoduleId: String, status: VideoReviewStatus) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "VIDEO_REVIEW_${status.name}",
            targetType = "generated_video",
            targetId = submoduleId,
            auditDetails = "Set video status=${status.name} for $submoduleId"
        ) { snap ->
            val existingVideo = snap.modularLms.videosBySubmodule[submoduleId] ?: return@mutateModular snap to Unit
            val nextVideo = existingVideo.copy(
                reviewStatus = status.name,
                published = status == VideoReviewStatus.PUBLISHED
            )
            val existingScript = snap.modularLms.scriptsBySubmodule[submoduleId]
            val nextScripts = if (existingScript != null && (status == VideoReviewStatus.APPROVED || status == VideoReviewStatus.PUBLISHED)) {
                snap.modularLms.scriptsBySubmodule + (submoduleId to existingScript.copy(approved = true))
            } else snap.modularLms.scriptsBySubmodule

            val (mods, subs) = materializeCourseIfNeeded(snap, courseId)
            val nextSubs = subs.map { sub ->
                if (sub.id == submoduleId) sub.copy(videoReviewStatus = status.name) else sub
            }
            snap.copy(
                modularLms = snap.modularLms.copy(
                    modulesByCourse = snap.modularLms.modulesByCourse + (courseId to mods),
                    submodulesByCourse = snap.modularLms.submodulesByCourse + (courseId to nextSubs),
                    videosBySubmodule = snap.modularLms.videosBySubmodule + (submoduleId to nextVideo),
                    scriptsBySubmodule = nextScripts
                )
            ) to Unit
        }
    }

    fun saveAssessmentAndQuestions(
        actorEmail: String,
        assessment: LessonAssessment,
        questions: List<AssessmentQuestion>,
        replaceAll: Boolean
    ) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "UPSERT_SUBMODULE_ASSESSMENT",
            targetType = "lesson_assessment",
            targetId = assessment.id,
            auditDetails = "Saved ${questions.size} question(s) for ${assessment.submoduleId}"
        ) { snap ->
            val currentQuestions = if (replaceAll) {
                questions
            } else {
                val list = snap.modularLms.questionsByAssessment[assessment.id].orEmpty().toMutableList()
                questions.forEach { q ->
                    val idx = list.indexOfFirst { it.id == q.id }
                    if (idx >= 0) list[idx] = q else list.add(q)
                }
                list.sortedBy { it.sortOrder }
            }
            snap.copy(
                modularLms = snap.modularLms.copy(
                    assessmentsBySubmodule = snap.modularLms.assessmentsBySubmodule + (assessment.submoduleId to assessment),
                    questionsByAssessment = snap.modularLms.questionsByAssessment + (assessment.id to currentQuestions)
                )
            ) to Unit
        }
    }

    fun deleteAssessmentQuestion(actorEmail: String, assessmentId: String, questionId: String) {
        store.mutateModular(
            actorEmail = actorEmail,
            auditAction = "DELETE_SUBMODULE_QUESTION",
            targetType = "assessment_question",
            targetId = questionId,
            auditDetails = "Deleted question $questionId from $assessmentId"
        ) { snap ->
            val remaining = snap.modularLms.questionsByAssessment[assessmentId].orEmpty().filter { it.id != questionId }
            snap.copy(
                modularLms = snap.modularLms.copy(
                    questionsByAssessment = snap.modularLms.questionsByAssessment + (assessmentId to remaining)
                )
            ) to Unit
        }
    }

    fun saveStudentVideoProgress(
        userId: String,
        courseId: String,
        moduleId: String,
        submoduleId: String,
        videoId: String,
        positionMs: Long,
        durationMs: Long
    ) {
        store.mutateModular { snap ->
            val safeDur = durationMs.coerceAtLeast(1L)
            val watchPct = ((positionMs.coerceAtLeast(0L) * 100L) / safeDur).coerceIn(0L, 100L)
            val prevUserMap = snap.modularLms.videoProgressByUser[userId].orEmpty()
            val prev = prevUserMap[submoduleId]
            val completedVideo = (prev?.completedVideo == true) || watchPct >= 85L
            val nextVideoProg = StudentVideoProgress(
                id = "vp_${userId}_$submoduleId",
                userId = userId,
                courseId = courseId,
                moduleId = moduleId,
                submoduleId = submoduleId,
                videoId = videoId,
                lastPositionMs = positionMs.coerceAtLeast(0L),
                durationMs = safeDur,
                watchPercent = maxOf(prev?.watchPercent ?: 0L, watchPct),
                completedVideo = completedVideo
            )

            val prevSubMap = snap.modularLms.submoduleProgressByUser[userId].orEmpty()
            val prevSub = prevSubMap[submoduleId] ?: StudentSubmoduleProgress(
                id = "sp_${userId}_$submoduleId",
                userId = userId,
                courseId = courseId,
                moduleId = moduleId,
                submoduleId = submoduleId
            )
            val nextSub = prevSub.copy(videoWatchedPercent = nextVideoProg.watchPercent)

            snap.copy(
                modularLms = snap.modularLms.copy(
                    videoProgressByUser = snap.modularLms.videoProgressByUser + (userId to (prevUserMap + (submoduleId to nextVideoProg))),
                    submoduleProgressByUser = snap.modularLms.submoduleProgressByUser + (userId to (prevSubMap + (submoduleId to nextSub)))
                )
            ) to Unit
        }
    }

    fun recordSubmoduleAssessmentAttempt(
        userId: String,
        studentName: String,
        attempt: AssessmentAttemptRecord
    ) {
        store.mutateModular { snap ->
            val prevSubMap = snap.modularLms.submoduleProgressByUser[userId].orEmpty()
            val prevSub = prevSubMap[attempt.submoduleId] ?: StudentSubmoduleProgress(
                id = "sp_${userId}_${attempt.submoduleId}",
                userId = userId,
                courseId = attempt.courseId,
                moduleId = attempt.moduleId,
                submoduleId = attempt.submoduleId
            )
            val updatedSub = prevSub.copy(
                bestAssessmentScore = maxOf(prevSub.bestAssessmentScore, attempt.scorePercent),
                assessmentPassed = prevSub.assessmentPassed || attempt.passed
            )
            val nextSubMap = prevSubMap + (attempt.submoduleId to updatedSub)

            val (mods, subs) = materializeCourseIfNeeded(snap, attempt.courseId)
            val mod = mods.firstOrNull { it.id == attempt.moduleId }
            val nextModCompletions = if (mod != null) {
                val record = ModularProgressCalculator.computeModuleCompletion(
                    userId = userId,
                    module = mod,
                    submodules = subs.filter { it.moduleId == mod.id },
                    progressBySubmoduleId = nextSubMap
                )
                val userMods = snap.modularLms.moduleCompletionsByUser[userId].orEmpty()
                snap.modularLms.moduleCompletionsByUser + (userId to (userMods + (mod.id to record)))
            } else {
                snap.modularLms.moduleCompletionsByUser
            }

            val updatedAttempts = listOf(attempt.copy(studentName = studentName)) + snap.modularLms.assessmentAttempts
            snap.copy(
                modularLms = snap.modularLms.copy(
                    submoduleProgressByUser = snap.modularLms.submoduleProgressByUser + (userId to nextSubMap),
                    moduleCompletionsByUser = nextModCompletions,
                    assessmentAttempts = updatedAttempts.take(500)
                )
            ) to Unit
        }
    }

    fun markSubmoduleCompleted(
        userId: String,
        course: Course,
        moduleId: String,
        submoduleId: String,
        completed: Boolean = true
    ): ModuleCompletionRecord? {
        return store.mutateModular { snap ->
            val (mods, subs) = materializeCourseIfNeeded(snap, course.id)
            val prevSubMap = snap.modularLms.submoduleProgressByUser[userId].orEmpty()
            val prevSub = prevSubMap[submoduleId] ?: StudentSubmoduleProgress(
                id = "sp_${userId}_$submoduleId",
                userId = userId,
                courseId = course.id,
                moduleId = moduleId,
                submoduleId = submoduleId
            )
            val nextSubMap = prevSubMap + (submoduleId to prevSub.copy(completed = completed))

            val nextUserModCompletions = snap.modularLms.moduleCompletionsByUser[userId].orEmpty().toMutableMap()
            var targetModRecord: ModuleCompletionRecord? = null
            mods.filter { it.published }.forEach { mod ->
                val modSubs = subs.filter { it.moduleId == mod.id }
                val rec = ModularProgressCalculator.computeModuleCompletion(
                    userId = userId,
                    module = mod,
                    submodules = modSubs,
                    progressBySubmoduleId = nextSubMap
                )
                nextUserModCompletions[mod.id] = rec
                if (mod.id == moduleId) targetModRecord = rec
            }

            val summary = ModularProgressCalculator.computeCourseProgressSummary(
                modules = mods,
                submodulesByModule = subs.groupBy { it.moduleId },
                progressBySubmoduleId = nextSubMap,
                moduleCompletions = nextUserModCompletions
            )

            val enrollments = snap.enrollmentsByUser[userId].orEmpty().toMutableList()
            val enrIdx = enrollments.indexOfFirst { it.courseId == course.id }
            if (enrIdx >= 0) {
                val cur = enrollments[enrIdx]
                enrollments[enrIdx] = cur.copy(
                    completedLessonsCount = summary.completedSubmodules.toLong(),
                    totalLessonsCount = summary.totalSubmodules.coerceAtLeast(1).toLong(),
                    progressPercent = summary.overallPercent,
                    lastLessonId = submoduleId,
                    status = if (summary.overallPercent >= 100L) "COMPLETED" else cur.status
                )
            } else {
                enrollments.add(
                    Enrollment(
                        id = "enr_${userId}_${course.id}",
                        userId = userId,
                        courseId = course.id,
                        courseTitle = course.title,
                        academyId = course.academyId,
                        progressPercent = summary.overallPercent,
                        completedLessonsCount = summary.completedSubmodules.toLong(),
                        totalLessonsCount = summary.totalSubmodules.coerceAtLeast(1).toLong(),
                        lastLessonId = submoduleId,
                        status = if (summary.overallPercent >= 100L) "COMPLETED" else "ACTIVE"
                    )
                )
            }

            val nextUsers = snap.users.toMutableMap()
            if (completed && !prevSub.completed) {
                nextUsers[userId]?.let { u ->
                    nextUsers[userId] = u.copy(achievementPoints = u.achievementPoints + 15L)
                }
            }

            snap.copy(
                users = nextUsers,
                enrollmentsByUser = snap.enrollmentsByUser + (userId to enrollments),
                modularLms = snap.modularLms.copy(
                    modulesByCourse = snap.modularLms.modulesByCourse + (course.id to mods),
                    submodulesByCourse = snap.modularLms.submodulesByCourse + (course.id to subs),
                    submoduleProgressByUser = snap.modularLms.submoduleProgressByUser + (userId to nextSubMap),
                    moduleCompletionsByUser = snap.modularLms.moduleCompletionsByUser + (userId to nextUserModCompletions)
                )
            ) to targetModRecord
        }
    }
}
