package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiErrorCategory
import com.example.ai.AiLessonArchitectService
import com.example.ai.DocumentExtractorService
import com.example.auth.LocalAuthManager
import com.example.data.local.LocalLmsStore
import com.example.data.local.ModularLocalStoreManager
import com.example.data.model.AssessmentQuestion
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
import com.example.data.model.GeneratedVideo
import com.example.data.model.LessonAssessment
import com.example.data.model.LessonScript
import com.example.data.model.LessonTranscript
import com.example.data.model.ScriptSlideSegment
import com.example.data.model.StudentSubmoduleProgress
import com.example.data.model.UserRole
import com.example.data.model.VideoGenerationJob
import com.example.data.model.VideoJobStatus
import com.example.data.model.VideoReviewStatus
import com.example.data.seed.DefaultCatalog
import com.example.data.seed.ModularCurriculumMapper
import com.example.domain.ModularProgressCalculator
import com.example.media.SlideDeckRenderer
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ModularLmsSystemTest {

    @Test
    fun `embedded systems curriculum maps to 6 modules and Module 3 contains Submodules 3_1 to 3_8`() {
        val rawCourse = DefaultCatalog.courses.first { it.id == "course_embedded_arduino" }
        val enriched = ModularCurriculumMapper.enrichCourse(rawCourse)
        val lessons = DefaultCatalog.lessonsByCourse[rawCourse.id].orEmpty()
        val modules = ModularCurriculumMapper.defaultModulesForCourse(enriched, lessons)
        val submodules = ModularCurriculumMapper.defaultSubmodulesForCourse(enriched, lessons)

        assertEquals("DTA-401", enriched.courseCode)
        assertTrue(enriched.learningObjectives.isNotEmpty())
        assertEquals(6, modules.size)
        assertTrue(modules.any { it.title.contains("Introduction to Embedded Systems") })
        assertTrue(modules.any { it.title.contains("Microcontrollers and Microprocessors") })
        assertTrue(modules.any { it.title.contains("Arduino Programming") })
        assertTrue(modules.any { it.title.contains("Electronic Components and Circuit Design") })
        assertTrue(modules.any { it.title.contains("Sensors and Actuators") })
        assertTrue(modules.any { it.title.contains("Hardware Engineering Projects") })

        val module3 = modules.first { it.title.contains("Arduino Programming") }
        val mod3Subs = submodules.filter { it.moduleId == module3.id }.sortedBy { it.sortOrder }
        assertEquals(8, mod3Subs.size)
        assertTrue(mod3Subs.first().title.contains("3.1"))
        assertTrue(mod3Subs.last().title.contains("3.8"))
    }

    @Test
    fun `document extractor validates formats and parses TXT DOCX and PPTX notes accurately`() {
        val txtResult = DocumentExtractorService.extractPlainText(
            "Digital I/O on Arduino\n# digitalWrite and pinMode\nUse 220 Ohm resistors with LEDs.".toByteArray()
        )
        assertEquals("TXT", txtResult.fileFormat)
        assertTrue(txtResult.extractedText.contains("digitalWrite"))
        assertTrue(txtResult.headings.isNotEmpty())

        val docxBytes = buildZipBytes(
            "word/document.xml" to """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:body>
                    <w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Microcontroller Architecture</w:t></w:r></w:p>
                    <w:p><w:r><w:t>ATmega328P integrates 32KB Flash, 2KB SRAM, and 14 digital GPIO pins.</w:t></w:r></w:p>
                  </w:body>
                </w:document>
            """.trimIndent()
        )
        val docxRes = DocumentExtractorService.extractDocx(docxBytes)
        assertEquals("DOCX", docxRes.fileFormat)
        assertTrue(docxRes.extractedText.contains("ATmega328P"))
        assertTrue(docxRes.headings.contains("Microcontroller Architecture"))

        val pptxBytes = buildZipBytes(
            "ppt/slides/slide1.xml" to """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
                  <p:cSld><p:spTree><p:sp><p:txBody>
                    <a:p><a:r><a:t>Arduino PWM Signals</a:t></a:r></a:p>
                    <a:p><a:r><a:t>analogWrite generates 490Hz PWM output on pins 3, 5, 6, 9, 10, and 11.</a:t></a:r></a:p>
                  </p:txBody></p:sp></p:spTree></p:cSld>
                </p:sld>
            """.trimIndent()
        )
        val pptxRes = DocumentExtractorService.extractPptx(pptxBytes)
        assertEquals("PPTX", pptxRes.fileFormat)
        assertTrue(pptxRes.extractedText.contains("analogWrite"))

        val rejectedBadExt = runCatching {
            DocumentExtractorService.validateInputFile("malware.exe", "application/octet-stream", 1024L)
        }
        assertTrue(rejectedBadExt.isFailure)

        val rejectedEmpty = runCatching {
            DocumentExtractorService.validateInputFile("empty.pdf", "application/pdf", 0L)
        }
        assertTrue(rejectedEmpty.isFailure)
    }

    @Test
    fun `5-type assessment grading and configurable module completion rules enforce thresholds`() {
        val assessment = LessonAssessment(
            id = "asmt_1",
            courseId = "c1",
            moduleId = "m1",
            submoduleId = "s1",
            title = "Arduino Check",
            passMarkPercent = 70L,
            maxAttempts = 3L
        )
        val questions = listOf(
            AssessmentQuestion("q1", "asmt_1", "c1", "m1", "s1", "Which function configures a pin?", "MCQ", listOf("pinMode()", "analogRead()", "delay()"), 0L, "", "pinMode sets INPUT or OUTPUT", 20L, 1L),
            AssessmentQuestion("q2", "asmt_1", "c1", "m1", "s1", "Arduino Uno operates at 5V logic.", "TRUE_FALSE", listOf("True", "False"), 0L, "", "ATmega328P on Uno runs at 5V", 20L, 2L),
            AssessmentQuestion("q3", "asmt_1", "c1", "m1", "s1", "____ stops program execution briefly in milliseconds.", "FILL_IN_BLANK", emptyList(), -1L, "delay", "delay(ms) pauses execution", 20L, 3L),
            AssessmentQuestion("q4", "asmt_1", "c1", "m1", "s1", "Explain why an LED needs a resistor.", "SHORT_ANSWER", emptyList(), -1L, "current|ohms", "Limits forward current safely", 20L, 4L),
            AssessmentQuestion("q5", "asmt_1", "c1", "m1", "s1", "Write setup code for pin 13 output.", "PRACTICAL", emptyList(), -1L, "pinMode|OUTPUT", "Call pinMode(13, OUTPUT);", 20L, 5L)
        )

        val graded = ModularProgressCalculator.gradeAssessment(
            assessment = assessment,
            questions = questions,
            selectedOptions = mapOf("q1" to 0, "q2" to 0),
            textAnswers = mapOf(
                "q3" to "delay",
                "q4" to "A resistor limits current according to Ohms law",
                "q5" to "pinMode(13, OUTPUT);"
            )
        )
        assertEquals(100L, graded.scorePercent)
        assertTrue(graded.passed)
        assertEquals(5, graded.outcomes.size)
        assertTrue(graded.outcomes.all { it.explanation.isNotBlank() })

        val gatedModule = CourseModule(
            id = "m1",
            courseId = "c1",
            title = "Module 1",
            requireAllSubmodules = true,
            requireAssessmentPass = true,
            minAssessmentScore = 70L
        )
        val subs = listOf(
            CourseSubmodule(id = "s1", courseId = "c1", moduleId = "m1", title = "Sub 1", published = true),
            CourseSubmodule(id = "s2", courseId = "c1", moduleId = "m1", title = "Sub 2", published = true)
        )

        // Submodule completed, but s1 assessment not passed yet -> module NOT completed
        val blockedRecord = ModularProgressCalculator.computeModuleCompletion(
            userId = "u1",
            module = gatedModule,
            submodules = subs,
            progressBySubmoduleId = mapOf(
                "s1" to StudentSubmoduleProgress("sp1", "u1", "c1", "m1", "s1", completed = true, bestAssessmentScore = 50L, assessmentPassed = false),
                "s2" to StudentSubmoduleProgress("sp2", "u1", "c1", "m1", "s2", completed = true, bestAssessmentScore = 85L, assessmentPassed = true)
            )
        )
        assertFalse(blockedRecord.completed)
        assertEquals(50L, blockedRecord.progressPercent)

        // Both passed -> module COMPLETED (100%)
        val passedRecord = ModularProgressCalculator.computeModuleCompletion(
            userId = "u1",
            module = gatedModule,
            submodules = subs,
            progressBySubmoduleId = mapOf(
                "s1" to StudentSubmoduleProgress("sp1", "u1", "c1", "m1", "s1", completed = true, bestAssessmentScore = 100L, assessmentPassed = true),
                "s2" to StudentSubmoduleProgress("sp2", "u1", "c1", "m1", "s2", completed = true, bestAssessmentScore = 85L, assessmentPassed = true)
            )
        )
        assertTrue(passedRecord.completed)
        assertEquals(100L, passedRecord.progressPercent)
    }

    @Test
    fun `failed AI video job never clobbers published video and RBAC honors INSTRUCTOR while blocking student SUPER_ADMIN`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalLmsStore(context)
        val modStore = ModularLocalStoreManager(store)

        val courseId = "course_embedded_arduino"
        val moduleId = "mod_emb_3"
        val subId = "sub_emb_3_1"

        val publishedVideo = GeneratedVideo(
            id = "vid_live_1",
            courseId = courseId,
            moduleId = moduleId,
            submoduleId = subId,
            scriptId = "scr_1",
            title = "Arduino Intro",
            localMp4Path = "/tmp/live_intro.mp4",
            durationSeconds = 45L,
            slideCount = 4L,
            reviewStatus = VideoReviewStatus.PUBLISHED.name,
            published = true
        )
        modStore.saveGeneratedAssets(
            actorEmail = LocalAuthManager.SUPER_ADMIN_EMAIL,
            script = LessonScript(id = "scr_1", courseId = courseId, moduleId = moduleId, submoduleId = subId, title = "Arduino Intro", approved = true),
            video = publishedVideo,
            transcript = LessonTranscript(id = "tr_1", courseId = courseId, moduleId = moduleId, submoduleId = subId, videoId = "vid_live_1", fullText = "Hello"),
            job = VideoGenerationJob(id = "vjob_ok", courseId = courseId, moduleId = moduleId, submoduleId = subId, scriptId = "scr_1", status = VideoJobStatus.COMPLETED.name, progressPercent = 100L, outputVideoId = "vid_live_1")
        )

        // Subsequent intermediate script + failed narration job preserves both saved script and published video
        val newScript = LessonScript(id = "scr_2", courseId = courseId, moduleId = moduleId, submoduleId = subId, title = "Arduino Intro v2", approved = false)
        val midJob = VideoGenerationJob(id = "vjob_2", courseId = courseId, moduleId = moduleId, submoduleId = subId, scriptId = "scr_2", status = VideoJobStatus.GENERATING_NARRATION.name, progressPercent = 65L)
        modStore.saveIntermediateScript(LocalAuthManager.SUPER_ADMIN_EMAIL, newScript, midJob)

        modStore.upsertVideoJob(
            midJob.copy(
                status = VideoJobStatus.FAILED.name,
                failedStage = VideoJobStatus.GENERATING_NARRATION.name,
                progressPercent = 65L,
                errorMessage = "Simulated TTS voice missing"
            )
        )

        val slice = store.currentModularState()
        val preservedVideo = slice.videosBySubmodule[subId]
        assertNotNull(preservedVideo)
        assertEquals("vid_live_1", preservedVideo?.id)
        assertTrue(preservedVideo?.published == true)
        assertEquals("scr_2", slice.scriptsBySubmodule[subId]?.id)
        assertEquals("scr_2", slice.jobsBySubmodule[subId]?.scriptId)
        assertEquals(VideoJobStatus.FAILED.name, slice.jobsBySubmodule[subId]?.status)

        // RBAC check on LocalAuthManager
        val auth = LocalAuthManager(context)
        val reg = auth.registerAccount("Ada Instructor", "ada.lecturer@example.com", "teachPass123")
        assertTrue(reg.isSuccess)
        auth.updateRole("ada.lecturer@example.com", UserRole.INSTRUCTOR)
        assertEquals(UserRole.INSTRUCTOR, auth.getAccount("ada.lecturer@example.com")?.role)

        // Attempting to escalate a non-official email to SUPER_ADMIN must safely fall back to STUDENT
        auth.updateRole("ada.lecturer@example.com", UserRole.SUPER_ADMIN)
        assertEquals(UserRole.STUDENT, auth.getAccount("ada.lecturer@example.com")?.role)
    }

    @Test
    fun `canonical VideoJobStatus mapping, BuildConfig security, AI error classifier, and 16px-aligned slide rendering`() {
        assertEquals(VideoJobStatus.PENDING, VideoJobStatus.fromRaw("Pending"))
        assertEquals(VideoJobStatus.PENDING, VideoJobStatus.fromRaw("QUEUED"))
        assertEquals(VideoJobStatus.PROCESSING, VideoJobStatus.fromRaw("Processing"))
        assertEquals(VideoJobStatus.PROCESSING, VideoJobStatus.fromRaw("SCRIPTING"))
        assertEquals(VideoJobStatus.GENERATING_NARRATION, VideoJobStatus.fromRaw("Generating narration"))
        assertEquals(VideoJobStatus.GENERATING_NARRATION, VideoJobStatus.fromRaw("NARRATING"))
        assertEquals(VideoJobStatus.RENDERING_VIDEO, VideoJobStatus.fromRaw("Rendering video"))
        assertEquals(VideoJobStatus.RENDERING_VIDEO, VideoJobStatus.fromRaw("RENDERING"))
        assertEquals(VideoJobStatus.COMPLETED, VideoJobStatus.fromRaw("Completed"))
        assertEquals(VideoJobStatus.COMPLETED, VideoJobStatus.fromRaw("READY"))
        assertEquals(VideoJobStatus.FAILED, VideoJobStatus.fromRaw("Failed"))

        // Security audit: external secrets and GEMINI_API_KEY must NEVER exist on Android client BuildConfig
        val fieldNames = BuildConfig::class.java.declaredFields.map { it.name }.toSet()
        assertFalse("AI_VIDEO_PROVIDER_API_KEY leaked into BuildConfig!", "AI_VIDEO_PROVIDER_API_KEY" in fieldNames)
        assertFalse("MEDIA_STORAGE_API_KEY leaked into BuildConfig!", "MEDIA_STORAGE_API_KEY" in fieldNames)
        assertFalse("GEMINI_API_KEY leaked into BuildConfig!", "GEMINI_API_KEY" in fieldNames)

        // Error classifier mapping check
        assertEquals(AiErrorCategory.TIMEOUT, AiLessonArchitectService.classifyError(java.net.SocketTimeoutException("timeout")).category)
        assertEquals(AiErrorCategory.NETWORK, AiLessonArchitectService.classifyError(java.net.UnknownHostException("offline")).category)
        assertEquals(AiErrorCategory.APP_CHECK, AiLessonArchitectService.classifyError(IllegalStateException("HTTP 403 App Check token invalid")).category)
        assertEquals(AiErrorCategory.QUOTA, AiLessonArchitectService.classifyError(IllegalStateException("429 RESOURCE_EXHAUSTED quota")).category)
        assertEquals(AiErrorCategory.MODEL, AiLessonArchitectService.classifyError(org.json.JSONException("bad json")).category)

        // SlideDeckRenderer must produce dimensions divisible by 16 for H.264/AVC compatibility
        assertEquals(0, SlideDeckRenderer.WIDTH % 16)
        assertEquals(0, SlideDeckRenderer.HEIGHT % 16)
        val bmp = SlideDeckRenderer.renderSlideBitmap(
            courseTitle = "Embedded Systems",
            moduleTitle = "Module 3",
            submoduleTitle = "PWM Control",
            slide = ScriptSlideSegment(1, "INTRO", "Introduction to PWM", listOf("Duty cycle", "Frequency"), listOf("PWM"), captionText = "Welcome to PWM"),
            totalSlides = 5
        )
        assertEquals(960, bmp.width)
        assertEquals(544, bmp.height)
        bmp.recycle()
    }

    private fun buildZipBytes(vararg entries: Pair<String, String>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }
}
