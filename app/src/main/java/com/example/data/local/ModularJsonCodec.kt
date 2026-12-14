package com.example.data.local

import com.example.data.model.AssessmentAttemptRecord
import com.example.data.model.AssessmentQuestion
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
import com.example.data.model.GeneratedVideo
import com.example.data.model.LearningMaterial
import com.example.data.model.LessonAssessment
import com.example.data.model.LessonScript
import com.example.data.model.LessonTranscript
import com.example.data.model.ModuleCompletionRecord
import com.example.data.model.QuestionAnswerOutcome
import com.example.data.model.ScriptSlideSegment
import com.example.data.model.StudentSubmoduleProgress
import com.example.data.model.StudentVideoProgress
import com.example.data.model.TranscriptCue
import com.example.data.model.VideoGenerationJob
import org.json.JSONArray
import org.json.JSONObject

data class ModularLmsStateSlice(
    val modulesByCourse: Map<String, List<CourseModule>> = emptyMap(),
    val submodulesByCourse: Map<String, List<CourseSubmodule>> = emptyMap(),
    val materialsBySubmodule: Map<String, List<LearningMaterial>> = emptyMap(),
    val scriptsBySubmodule: Map<String, LessonScript> = emptyMap(),
    val jobsBySubmodule: Map<String, VideoGenerationJob> = emptyMap(),
    val videosBySubmodule: Map<String, GeneratedVideo> = emptyMap(),
    val transcriptsBySubmodule: Map<String, LessonTranscript> = emptyMap(),
    val assessmentsBySubmodule: Map<String, LessonAssessment> = emptyMap(),
    val questionsByAssessment: Map<String, List<AssessmentQuestion>> = emptyMap(),
    val videoProgressByUser: Map<String, Map<String, StudentVideoProgress>> = emptyMap(),
    val submoduleProgressByUser: Map<String, Map<String, StudentSubmoduleProgress>> = emptyMap(),
    val moduleCompletionsByUser: Map<String, Map<String, ModuleCompletionRecord>> = emptyMap(),
    val assessmentAttempts: List<AssessmentAttemptRecord> = emptyList()
)

object ModularJsonCodec {

    fun encodeSlides(slides: List<ScriptSlideSegment>): String {
        val arr = JSONArray()
        slides.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("slideIndex", s.slideIndex)
                    put("slideType", s.slideType)
                    put("title", s.title)
                    put("bulletPoints", JSONArray(s.bulletPoints))
                    put("highlightedKeywords", JSONArray(s.highlightedKeywords))
                    put("diagramSketch", s.diagramSketch)
                    put("practicalExample", s.practicalExample)
                    put("captionText", s.captionText)
                    put("narrationText", s.narrationText)
                    put("durationSeconds", s.durationSeconds)
                }
            )
        }
        return arr.toString()
    }

    fun decodeSlides(json: String): List<ScriptSlideSegment> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ScriptSlideSegment(
                    slideIndex = o.optInt("slideIndex", i + 1),
                    slideType = o.optString("slideType", "CONCEPT"),
                    title = o.optString("title"),
                    bulletPoints = o.optStringList("bulletPoints"),
                    highlightedKeywords = o.optStringList("highlightedKeywords"),
                    diagramSketch = o.optString("diagramSketch"),
                    practicalExample = o.optString("practicalExample"),
                    captionText = o.optString("captionText"),
                    narrationText = o.optString("narrationText"),
                    durationSeconds = o.optInt("durationSeconds", 12)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeCues(cues: List<TranscriptCue>): String {
        val arr = JSONArray()
        cues.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("startSec", c.startSec)
                    put("endSec", c.endSec)
                    put("slideIndex", c.slideIndex)
                    put("heading", c.heading)
                    put("text", c.text)
                }
            )
        }
        return arr.toString()
    }

    fun decodeCues(json: String): List<TranscriptCue> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                TranscriptCue(
                    startSec = o.optInt("startSec", 0),
                    endSec = o.optInt("endSec", 10),
                    slideIndex = o.optInt("slideIndex", i + 1),
                    heading = o.optString("heading"),
                    text = o.optString("text")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeOutcomes(outcomes: List<QuestionAnswerOutcome>): String {
        val arr = JSONArray()
        outcomes.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("questionId", item.questionId)
                    put("prompt", item.prompt)
                    put("questionType", item.questionType)
                    put("userAnswer", item.userAnswer)
                    put("correctAnswer", item.correctAnswer)
                    put("correct", item.correct)
                    put("explanation", item.explanation)
                    put("earnedPoints", item.earnedPoints)
                    put("maxPoints", item.maxPoints)
                }
            )
        }
        return arr.toString()
    }

    fun decodeOutcomes(json: String): List<QuestionAnswerOutcome> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                QuestionAnswerOutcome(
                    questionId = o.optString("questionId"),
                    prompt = o.optString("prompt"),
                    questionType = o.optString("questionType", "MCQ"),
                    userAnswer = o.optString("userAnswer"),
                    correctAnswer = o.optString("correctAnswer"),
                    correct = o.optBoolean("correct", false),
                    explanation = o.optString("explanation"),
                    earnedPoints = o.optLong("earnedPoints", 0L),
                    maxPoints = o.optLong("maxPoints", 10L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun writeModularSlice(root: JSONObject, slice: ModularLmsStateSlice) {
        val wrap = JSONObject()

        wrap.put("modulesByCourse", JSONObject().apply {
            slice.modulesByCourse.forEach { (cid, list) ->
                put(cid, JSONArray().apply {
                    list.forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("courseId", m.courseId)
                            put("title", m.title)
                            put("description", m.description)
                            put("learningObjectives", JSONArray(m.learningObjectives))
                            put("sortOrder", m.sortOrder)
                            put("published", m.published)
                            put("requireAllSubmodules", m.requireAllSubmodules)
                            put("requiredSubmoduleIds", JSONArray(m.requiredSubmoduleIds))
                            put("requireAssessmentPass", m.requireAssessmentPass)
                            put("minAssessmentScore", m.minAssessmentScore)
                            put("completionRuleSummary", m.completionRuleSummary)
                        })
                    }
                })
            }
        })

        wrap.put("submodulesByCourse", JSONObject().apply {
            slice.submodulesByCourse.forEach { (cid, list) ->
                put(cid, JSONArray().apply {
                    list.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("courseId", s.courseId)
                            put("moduleId", s.moduleId)
                            put("title", s.title)
                            put("description", s.description)
                            put("learningObjectives", JSONArray(s.learningObjectives))
                            put("estimatedMinutes", s.estimatedMinutes)
                            put("sortOrder", s.sortOrder)
                            put("published", s.published)
                            put("keyLearningPoints", JSONArray(s.keyLearningPoints))
                            put("practiceExercises", JSONArray(s.practiceExercises))
                            put("studyNotesMarkdown", s.studyNotesMarkdown)
                            put("codeSnippet", s.codeSnippet)
                            put("legacyLessonId", s.legacyLessonId)
                            put("videoReviewStatus", s.videoReviewStatus)
                            put("activeVideoId", s.activeVideoId)
                            put("activeScriptId", s.activeScriptId)
                            put("activeJobId", s.activeJobId)
                            put("requiredForModuleCompletion", s.requiredForModuleCompletion)
                        })
                    }
                })
            }
        })

        wrap.put("materialsBySubmodule", JSONObject().apply {
            slice.materialsBySubmodule.forEach { (sid, list) ->
                put(sid, JSONArray().apply {
                    list.forEach { mat ->
                        put(JSONObject().apply {
                            put("id", mat.id)
                            put("courseId", mat.courseId)
                            put("moduleId", mat.moduleId)
                            put("submoduleId", mat.submoduleId)
                            put("fileName", mat.fileName)
                            put("fileFormat", mat.fileFormat)
                            put("mimeType", mat.mimeType)
                            put("localFilePath", mat.localFilePath)
                            put("downloadUrl", mat.downloadUrl)
                            put("fileSizeBytes", mat.fileSizeBytes)
                            put("extractedText", mat.extractedText)
                            put("extractedHeadings", JSONArray(mat.extractedHeadings))
                            put("extractedSummary", mat.extractedSummary)
                            put("downloadableByStudents", mat.downloadableByStudents)
                            put("uploadedBy", mat.uploadedBy)
                        })
                    }
                })
            }
        })

        wrap.put("scriptsBySubmodule", JSONObject().apply {
            slice.scriptsBySubmodule.forEach { (sid, sc) ->
                put(sid, JSONObject().apply {
                    put("id", sc.id)
                    put("courseId", sc.courseId)
                    put("moduleId", sc.moduleId)
                    put("submoduleId", sc.submoduleId)
                    put("sourceMaterialId", sc.sourceMaterialId)
                    put("title", sc.title)
                    put("fullNarrationScript", sc.fullNarrationScript)
                    put("recapSummary", sc.recapSummary)
                    put("keyTermsGlossary", JSONArray(sc.keyTermsGlossary))
                    put("slidesJson", sc.slidesJson)
                    put("groundedInSourceOnly", sc.groundedInSourceOnly)
                    put("editedByInstructor", sc.editedByInstructor)
                    put("approved", sc.approved)
                })
            }
        })

        wrap.put("jobsBySubmodule", JSONObject().apply {
            slice.jobsBySubmodule.forEach { (sid, job) ->
                put(sid, JSONObject().apply {
                    put("id", job.id)
                    put("courseId", job.courseId)
                    put("moduleId", job.moduleId)
                    put("submoduleId", job.submoduleId)
                    put("materialId", job.materialId)
                    put("scriptId", job.scriptId)
                    put("failedStage", job.failedStage)
                    put("status", job.status)
                    put("stageLabel", job.stageLabel)
                    put("progressPercent", job.progressPercent)
                    put("providerMode", job.providerMode)
                    put("voiceGender", job.voiceGender)
                    put("accentCode", job.accentCode)
                    put("voiceName", job.voiceName)
                    put("speakingRate", job.speakingRate)
                    put("pronunciationHints", job.pronunciationHints)
                    put("autoPublish", job.autoPublish)
                    put("retryCount", job.retryCount)
                    put("errorMessage", job.errorMessage)
                    put("outputVideoId", job.outputVideoId)
                    put("triggeredBy", job.triggeredBy)
                })
            }
        })

        wrap.put("videosBySubmodule", JSONObject().apply {
            slice.videosBySubmodule.forEach { (sid, v) ->
                put(sid, JSONObject().apply {
                    put("id", v.id)
                    put("courseId", v.courseId)
                    put("moduleId", v.moduleId)
                    put("submoduleId", v.submoduleId)
                    put("scriptId", v.scriptId)
                    put("title", v.title)
                    put("localMp4Path", v.localMp4Path)
                    put("remoteVideoUrl", v.remoteVideoUrl)
                    put("thumbnailPath", v.thumbnailPath)
                    put("durationSeconds", v.durationSeconds)
                    put("slideCount", v.slideCount)
                    put("hasAudioTrack", v.hasAudioTrack)
                    put("audioNotice", v.audioNotice)
                    put("voiceGender", v.voiceGender)
                    put("accentCode", v.accentCode)
                    put("speakingRate", v.speakingRate)
                    put("reviewStatus", v.reviewStatus)
                    put("published", v.published)
                })
            }
        })

        wrap.put("transcriptsBySubmodule", JSONObject().apply {
            slice.transcriptsBySubmodule.forEach { (sid, tr) ->
                put(sid, JSONObject().apply {
                    put("id", tr.id)
                    put("courseId", tr.courseId)
                    put("moduleId", tr.moduleId)
                    put("submoduleId", tr.submoduleId)
                    put("videoId", tr.videoId)
                    put("fullText", tr.fullText)
                    put("cuesJson", tr.cuesJson)
                })
            }
        })

        wrap.put("assessmentsBySubmodule", JSONObject().apply {
            slice.assessmentsBySubmodule.forEach { (sid, ass) ->
                put(sid, JSONObject().apply {
                    put("id", ass.id)
                    put("courseId", ass.courseId)
                    put("moduleId", ass.moduleId)
                    put("submoduleId", ass.submoduleId)
                    put("title", ass.title)
                    put("passMarkPercent", ass.passMarkPercent)
                    put("maxAttempts", ass.maxAttempts)
                    put("aiGenerated", ass.aiGenerated)
                    put("published", ass.published)
                })
            }
        })

        wrap.put("questionsByAssessment", JSONObject().apply {
            slice.questionsByAssessment.forEach { (aid, list) ->
                put(aid, JSONArray().apply {
                    list.forEach { q ->
                        put(JSONObject().apply {
                            put("id", q.id)
                            put("assessmentId", q.assessmentId)
                            put("courseId", q.courseId)
                            put("moduleId", q.moduleId)
                            put("submoduleId", q.submoduleId)
                            put("prompt", q.prompt)
                            put("questionType", q.questionType)
                            put("options", JSONArray(q.options))
                            put("correctOptionIndex", q.correctOptionIndex)
                            put("correctAnswerText", q.correctAnswerText)
                            put("explanation", q.explanation)
                            put("points", q.points)
                            put("sortOrder", q.sortOrder)
                            put("published", q.published)
                        })
                    }
                })
            }
        })

        wrap.put("videoProgressByUser", JSONObject().apply {
            slice.videoProgressByUser.forEach { (uid, map) ->
                put(uid, JSONObject().apply {
                    map.forEach { (sid, vp) ->
                        put(sid, JSONObject().apply {
                            put("id", vp.id)
                            put("userId", vp.userId)
                            put("courseId", vp.courseId)
                            put("moduleId", vp.moduleId)
                            put("submoduleId", vp.submoduleId)
                            put("videoId", vp.videoId)
                            put("lastPositionMs", vp.lastPositionMs)
                            put("durationMs", vp.durationMs)
                            put("watchPercent", vp.watchPercent)
                            put("completedVideo", vp.completedVideo)
                        })
                    }
                })
            }
        })

        wrap.put("submoduleProgressByUser", JSONObject().apply {
            slice.submoduleProgressByUser.forEach { (uid, map) ->
                put(uid, JSONObject().apply {
                    map.forEach { (sid, sp) ->
                        put(sid, JSONObject().apply {
                            put("id", sp.id)
                            put("userId", sp.userId)
                            put("courseId", sp.courseId)
                            put("moduleId", sp.moduleId)
                            put("submoduleId", sp.submoduleId)
                            put("completed", sp.completed)
                            put("videoWatchedPercent", sp.videoWatchedPercent)
                            put("bestAssessmentScore", sp.bestAssessmentScore)
                            put("assessmentPassed", sp.assessmentPassed)
                        })
                    }
                })
            }
        })

        wrap.put("moduleCompletionsByUser", JSONObject().apply {
            slice.moduleCompletionsByUser.forEach { (uid, map) ->
                put(uid, JSONObject().apply {
                    map.forEach { (mid, mc) ->
                        put(mid, JSONObject().apply {
                            put("id", mc.id)
                            put("userId", mc.userId)
                            put("courseId", mc.courseId)
                            put("moduleId", mc.moduleId)
                            put("completedSubmodulesCount", mc.completedSubmodulesCount)
                            put("totalSubmodulesCount", mc.totalSubmodulesCount)
                            put("progressPercent", mc.progressPercent)
                            put("completed", mc.completed)
                            put("gateNote", mc.gateNote)
                        })
                    }
                })
            }
        })

        wrap.put("assessmentAttempts", JSONArray().apply {
            slice.assessmentAttempts.forEach { att ->
                put(JSONObject().apply {
                    put("id", att.id)
                    put("userId", att.userId)
                    put("studentName", att.studentName)
                    put("assessmentId", att.assessmentId)
                    put("courseId", att.courseId)
                    put("moduleId", att.moduleId)
                    put("submoduleId", att.submoduleId)
                    put("attemptNumber", att.attemptNumber)
                    put("scorePercent", att.scorePercent)
                    put("passed", att.passed)
                    put("breakdownJson", att.breakdownJson)
                })
            }
        })

        root.put("modularLms", wrap)
    }

    fun readModularSlice(root: JSONObject): ModularLmsStateSlice {
        val wrap = root.optJSONObject("modularLms") ?: return ModularLmsStateSlice()

        val modulesByCourse = mutableMapOf<String, List<CourseModule>>()
        wrap.optJSONObject("modulesByCourse")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val cid = keys.next()
                val arr = obj.optJSONArray(cid) ?: continue
                modulesByCourse[cid] = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    CourseModule(
                        id = o.optString("id"),
                        courseId = o.optString("courseId", cid),
                        title = o.optString("title"),
                        description = o.optString("description"),
                        learningObjectives = o.optStringList("learningObjectives"),
                        sortOrder = o.optLong("sortOrder", (i + 1).toLong()),
                        published = o.optBoolean("published", true),
                        requireAllSubmodules = o.optBoolean("requireAllSubmodules", true),
                        requiredSubmoduleIds = o.optStringList("requiredSubmoduleIds"),
                        requireAssessmentPass = o.optBoolean("requireAssessmentPass", false),
                        minAssessmentScore = o.optLong("minAssessmentScore", 70L),
                        completionRuleSummary = o.optString("completionRuleSummary", "Complete all published submodules")
                    )
                }
            }
        }

        val submodulesByCourse = mutableMapOf<String, List<CourseSubmodule>>()
        wrap.optJSONObject("submodulesByCourse")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val cid = keys.next()
                val arr = obj.optJSONArray(cid) ?: continue
                submodulesByCourse[cid] = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    CourseSubmodule(
                        id = o.optString("id"),
                        courseId = o.optString("courseId", cid),
                        moduleId = o.optString("moduleId"),
                        title = o.optString("title"),
                        description = o.optString("description"),
                        learningObjectives = o.optStringList("learningObjectives"),
                        estimatedMinutes = o.optLong("estimatedMinutes", 20L),
                        sortOrder = o.optLong("sortOrder", (i + 1).toLong()),
                        published = o.optBoolean("published", true),
                        keyLearningPoints = o.optStringList("keyLearningPoints"),
                        practiceExercises = o.optStringList("practiceExercises"),
                        studyNotesMarkdown = o.optString("studyNotesMarkdown"),
                        codeSnippet = o.optString("codeSnippet"),
                        legacyLessonId = o.optString("legacyLessonId"),
                        videoReviewStatus = o.optString("videoReviewStatus", "NONE"),
                        activeVideoId = o.optString("activeVideoId"),
                        activeScriptId = o.optString("activeScriptId"),
                        activeJobId = o.optString("activeJobId"),
                        requiredForModuleCompletion = o.optBoolean("requiredForModuleCompletion", true)
                    )
                }
            }
        }

        val materialsBySubmodule = mutableMapOf<String, List<LearningMaterial>>()
        wrap.optJSONObject("materialsBySubmodule")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val sid = keys.next()
                val arr = obj.optJSONArray(sid) ?: continue
                materialsBySubmodule[sid] = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    LearningMaterial(
                        id = o.optString("id"),
                        courseId = o.optString("courseId"),
                        moduleId = o.optString("moduleId"),
                        submoduleId = o.optString("submoduleId", sid),
                        fileName = o.optString("fileName"),
                        fileFormat = o.optString("fileFormat", "TXT"),
                        mimeType = o.optString("mimeType", "text/plain"),
                        localFilePath = o.optString("localFilePath"),
                        downloadUrl = o.optString("downloadUrl"),
                        fileSizeBytes = o.optLong("fileSizeBytes", 0L),
                        extractedText = o.optString("extractedText"),
                        extractedHeadings = o.optStringList("extractedHeadings"),
                        extractedSummary = o.optString("extractedSummary"),
                        downloadableByStudents = o.optBoolean("downloadableByStudents", true),
                        uploadedBy = o.optString("uploadedBy")
                    )
                }
            }
        }

        val scriptsBySubmodule = mutableMapOf<String, LessonScript>()
        wrap.optJSONObject("scriptsBySubmodule")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val sid = keys.next()
                val o = obj.optJSONObject(sid) ?: continue
                scriptsBySubmodule[sid] = LessonScript(
                    id = o.optString("id"),
                    courseId = o.optString("courseId"),
                    moduleId = o.optString("moduleId"),
                    submoduleId = o.optString("submoduleId", sid),
                    sourceMaterialId = o.optString("sourceMaterialId"),
                    title = o.optString("title"),
                    fullNarrationScript = o.optString("fullNarrationScript"),
                    recapSummary = o.optString("recapSummary"),
                    keyTermsGlossary = o.optStringList("keyTermsGlossary"),
                    slidesJson = o.optString("slidesJson", "[]"),
                    groundedInSourceOnly = o.optBoolean("groundedInSourceOnly", true),
                    editedByInstructor = o.optBoolean("editedByInstructor", false),
                    approved = o.optBoolean("approved", false)
                )
            }
        }

        val jobsBySubmodule = mutableMapOf<String, VideoGenerationJob>()
        wrap.optJSONObject("jobsBySubmodule")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val sid = keys.next()
                val o = obj.optJSONObject(sid) ?: continue
                jobsBySubmodule[sid] = VideoGenerationJob(
                    id = o.optString("id"),
                    courseId = o.optString("courseId"),
                    moduleId = o.optString("moduleId"),
                    submoduleId = o.optString("submoduleId", sid),
                    materialId = o.optString("materialId"),
                    scriptId = o.optString("scriptId"),
                    failedStage = o.optString("failedStage"),
                    status = o.optString("status", "PENDING"),
                    stageLabel = o.optString("stageLabel"),
                    progressPercent = o.optLong("progressPercent", 0L),
                    providerMode = o.optString("providerMode", "FIREBASE_AI_AND_STUDIO"),
                    voiceGender = o.optString("voiceGender", "FEMALE"),
                    accentCode = o.optString("accentCode", "en-NG"),
                    voiceName = o.optString("voiceName", "Classroom Instructor"),
                    speakingRate = o.optDouble("speakingRate", 1.0),
                    pronunciationHints = o.optString("pronunciationHints"),
                    autoPublish = o.optBoolean("autoPublish", false),
                    retryCount = o.optLong("retryCount", 0L),
                    errorMessage = o.optString("errorMessage"),
                    outputVideoId = o.optString("outputVideoId"),
                    triggeredBy = o.optString("triggeredBy")
                )
            }
        }

        val videosBySubmodule = mutableMapOf<String, GeneratedVideo>()
        wrap.optJSONObject("videosBySubmodule")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val sid = keys.next()
                val o = obj.optJSONObject(sid) ?: continue
                videosBySubmodule[sid] = GeneratedVideo(
                    id = o.optString("id"),
                    courseId = o.optString("courseId"),
                    moduleId = o.optString("moduleId"),
                    submoduleId = o.optString("submoduleId", sid),
                    scriptId = o.optString("scriptId"),
                    title = o.optString("title"),
                    localMp4Path = o.optString("localMp4Path"),
                    remoteVideoUrl = o.optString("remoteVideoUrl"),
                    thumbnailPath = o.optString("thumbnailPath"),
                    durationSeconds = o.optLong("durationSeconds", 0L),
                    slideCount = o.optLong("slideCount", 0L),
                    hasAudioTrack = o.optBoolean("hasAudioTrack", false),
                    audioNotice = o.optString("audioNotice"),
                    voiceGender = o.optString("voiceGender", "FEMALE"),
                    accentCode = o.optString("accentCode", "en-NG"),
                    speakingRate = o.optDouble("speakingRate", 1.0),
                    reviewStatus = o.optString("reviewStatus", "DRAFT"),
                    published = o.optBoolean("published", false)
                )
            }
        }

        val transcriptsBySubmodule = mutableMapOf<String, LessonTranscript>()
        wrap.optJSONObject("transcriptsBySubmodule")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val sid = keys.next()
                val o = obj.optJSONObject(sid) ?: continue
                transcriptsBySubmodule[sid] = LessonTranscript(
                    id = o.optString("id"),
                    courseId = o.optString("courseId"),
                    moduleId = o.optString("moduleId"),
                    submoduleId = o.optString("submoduleId", sid),
                    videoId = o.optString("videoId"),
                    fullText = o.optString("fullText"),
                    cuesJson = o.optString("cuesJson", "[]")
                )
            }
        }

        val assessmentsBySubmodule = mutableMapOf<String, LessonAssessment>()
        wrap.optJSONObject("assessmentsBySubmodule")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val sid = keys.next()
                val o = obj.optJSONObject(sid) ?: continue
                assessmentsBySubmodule[sid] = LessonAssessment(
                    id = o.optString("id"),
                    courseId = o.optString("courseId"),
                    moduleId = o.optString("moduleId"),
                    submoduleId = o.optString("submoduleId", sid),
                    title = o.optString("title"),
                    passMarkPercent = o.optLong("passMarkPercent", 70L),
                    maxAttempts = o.optLong("maxAttempts", 5L),
                    aiGenerated = o.optBoolean("aiGenerated", false),
                    published = o.optBoolean("published", true)
                )
            }
        }

        val questionsByAssessment = mutableMapOf<String, List<AssessmentQuestion>>()
        wrap.optJSONObject("questionsByAssessment")?.let { obj ->
            val keys = obj.keys()
            while (keys.hasNext()) {
                val aid = keys.next()
                val arr = obj.optJSONArray(aid) ?: continue
                questionsByAssessment[aid] = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    AssessmentQuestion(
                        id = o.optString("id"),
                        assessmentId = o.optString("assessmentId", aid),
                        courseId = o.optString("courseId"),
                        moduleId = o.optString("moduleId"),
                        submoduleId = o.optString("submoduleId"),
                        prompt = o.optString("prompt"),
                        questionType = o.optString("questionType", "MCQ"),
                        options = o.optStringList("options"),
                        correctOptionIndex = o.optLong("correctOptionIndex", 0L),
                        correctAnswerText = o.optString("correctAnswerText"),
                        explanation = o.optString("explanation"),
                        points = o.optLong("points", 10L),
                        sortOrder = o.optLong("sortOrder", (i + 1).toLong()),
                        published = o.optBoolean("published", true)
                    )
                }
            }
        }

        val videoProgressByUser = mutableMapOf<String, Map<String, StudentVideoProgress>>()
        wrap.optJSONObject("videoProgressByUser")?.let { obj ->
            val uKeys = obj.keys()
            while (uKeys.hasNext()) {
                val uid = uKeys.next()
                val uObj = obj.optJSONObject(uid) ?: continue
                val inner = mutableMapOf<String, StudentVideoProgress>()
                val sKeys = uObj.keys()
                while (sKeys.hasNext()) {
                    val sid = sKeys.next()
                    val o = uObj.optJSONObject(sid) ?: continue
                    inner[sid] = StudentVideoProgress(
                        id = o.optString("id"),
                        userId = o.optString("userId", uid),
                        courseId = o.optString("courseId"),
                        moduleId = o.optString("moduleId"),
                        submoduleId = o.optString("submoduleId", sid),
                        videoId = o.optString("videoId"),
                        lastPositionMs = o.optLong("lastPositionMs", 0L),
                        durationMs = o.optLong("durationMs", 0L),
                        watchPercent = o.optLong("watchPercent", 0L),
                        completedVideo = o.optBoolean("completedVideo", false)
                    )
                }
                videoProgressByUser[uid] = inner
            }
        }

        val submoduleProgressByUser = mutableMapOf<String, Map<String, StudentSubmoduleProgress>>()
        wrap.optJSONObject("submoduleProgressByUser")?.let { obj ->
            val uKeys = obj.keys()
            while (uKeys.hasNext()) {
                val uid = uKeys.next()
                val uObj = obj.optJSONObject(uid) ?: continue
                val inner = mutableMapOf<String, StudentSubmoduleProgress>()
                val sKeys = uObj.keys()
                while (sKeys.hasNext()) {
                    val sid = sKeys.next()
                    val o = uObj.optJSONObject(sid) ?: continue
                    inner[sid] = StudentSubmoduleProgress(
                        id = o.optString("id"),
                        userId = o.optString("userId", uid),
                        courseId = o.optString("courseId"),
                        moduleId = o.optString("moduleId"),
                        submoduleId = o.optString("submoduleId", sid),
                        completed = o.optBoolean("completed", false),
                        videoWatchedPercent = o.optLong("videoWatchedPercent", 0L),
                        bestAssessmentScore = o.optLong("bestAssessmentScore", 0L),
                        assessmentPassed = o.optBoolean("assessmentPassed", false)
                    )
                }
                submoduleProgressByUser[uid] = inner
            }
        }

        val moduleCompletionsByUser = mutableMapOf<String, Map<String, ModuleCompletionRecord>>()
        wrap.optJSONObject("moduleCompletionsByUser")?.let { obj ->
            val uKeys = obj.keys()
            while (uKeys.hasNext()) {
                val uid = uKeys.next()
                val uObj = obj.optJSONObject(uid) ?: continue
                val inner = mutableMapOf<String, ModuleCompletionRecord>()
                val mKeys = uObj.keys()
                while (mKeys.hasNext()) {
                    val mid = mKeys.next()
                    val o = uObj.optJSONObject(mid) ?: continue
                    inner[mid] = ModuleCompletionRecord(
                        id = o.optString("id"),
                        userId = o.optString("userId", uid),
                        courseId = o.optString("courseId"),
                        moduleId = o.optString("moduleId", mid),
                        completedSubmodulesCount = o.optLong("completedSubmodulesCount", 0L),
                        totalSubmodulesCount = o.optLong("totalSubmodulesCount", 0L),
                        progressPercent = o.optLong("progressPercent", 0L),
                        completed = o.optBoolean("completed", false),
                        gateNote = o.optString("gateNote")
                    )
                }
                moduleCompletionsByUser[uid] = inner
            }
        }

        val assessmentAttempts = mutableListOf<AssessmentAttemptRecord>()
        wrap.optJSONArray("assessmentAttempts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                assessmentAttempts.add(
                    AssessmentAttemptRecord(
                        id = o.optString("id"),
                        userId = o.optString("userId"),
                        studentName = o.optString("studentName"),
                        assessmentId = o.optString("assessmentId"),
                        courseId = o.optString("courseId"),
                        moduleId = o.optString("moduleId"),
                        submoduleId = o.optString("submoduleId"),
                        attemptNumber = o.optLong("attemptNumber", 1L),
                        scorePercent = o.optLong("scorePercent", 0L),
                        passed = o.optBoolean("passed", false),
                        breakdownJson = o.optString("breakdownJson", "[]")
                    )
                )
            }
        }

        return ModularLmsStateSlice(
            modulesByCourse = modulesByCourse,
            submodulesByCourse = submodulesByCourse,
            materialsBySubmodule = materialsBySubmodule,
            scriptsBySubmodule = scriptsBySubmodule,
            jobsBySubmodule = jobsBySubmodule,
            videosBySubmodule = videosBySubmodule,
            transcriptsBySubmodule = transcriptsBySubmodule,
            assessmentsBySubmodule = assessmentsBySubmodule,
            questionsByAssessment = questionsByAssessment,
            videoProgressByUser = videoProgressByUser,
            submoduleProgressByUser = submoduleProgressByUser,
            moduleCompletionsByUser = moduleCompletionsByUser,
            assessmentAttempts = assessmentAttempts
        )
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }
}
