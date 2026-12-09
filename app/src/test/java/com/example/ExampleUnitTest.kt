package com.example

import com.example.auth.LocalAuthManager
import com.example.data.model.UnitLabActivity
import com.example.data.remote.BankPaymentConfig
import com.example.data.seed.DefaultCatalog
import com.example.data.seed.DefaultLabCurriculum
import com.example.ui.components.courseImageFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun moniepoint_bank_details_match_official_account() {
        assertEquals("Debels ICT Solutions", BankPaymentConfig.ACCOUNT_NAME)
        assertEquals("8224910078", BankPaymentConfig.ACCOUNT_NUMBER)
        assertEquals("Moniepoint MFB", BankPaymentConfig.BANK_NAME)
        assertEquals("₦1,500", BankPaymentConfig.formatNgn(1500L))
    }

    @Test
    fun default_catalog_contains_seven_academies_courses_lessons_labs_and_exams() {
        assertEquals(7, DefaultCatalog.academies.size)
        assertEquals(7, DefaultCatalog.courses.size)
        assertEquals(7, DefaultCatalog.examinations.size)
        assertTrue(DefaultCatalog.pricingPlans.isNotEmpty())

        val mappedImages = DefaultCatalog.courses.map { courseImageFor(it.id, it.academyId) }.toSet()
        assertEquals(7, mappedImages.size)

        DefaultCatalog.courses.forEach { course ->
            val lessons = DefaultCatalog.lessonsByCourse[course.id].orEmpty()
            assertTrue("Expected lessons for ${course.id}", lessons.isNotEmpty())
            lessons.forEach { lesson ->
                assertTrue("Expected comprehensive study notes for ${lesson.id}", lesson.bodyMarkdown.length >= 120)
                assertTrue("Expected video URL for ${lesson.id}", lesson.videoUrl.isNotBlank())
            }
            val labs = DefaultCatalog.labs.filter { it.courseId == course.id }
            assertTrue("Expected practical lab for ${course.id}", labs.isNotEmpty())
        }

        DefaultCatalog.examinations.forEach { exam ->
            val questions = DefaultCatalog.questionsByExam[exam.id].orEmpty()
            assertEquals("Expected 5 questions for ${exam.id}", 5, questions.size)
        }
    }

    @Test
    fun every_study_unit_generates_ten_live_practical_activities_and_merges_admin_plans() {
        DefaultCatalog.courses.forEach { course ->
            val lessons = DefaultCatalog.lessonsByCourse[course.id].orEmpty()
            lessons.forEach { unit ->
                val defaultActivities = DefaultLabCurriculum.defaultActivitiesForLesson(course, unit)
                assertEquals("Expected 10 activities for unit ${unit.id}", 10, defaultActivities.size)
                assertEquals((1L..10L).toList(), defaultActivities.map { it.activityNumber })
                defaultActivities.forEach { act ->
                    assertFalse("Default activity should not be flagged adminPlanned", act.adminPlanned)
                    assertTrue(act.title.isNotBlank())
                    assertTrue(act.instruction.isNotBlank())
                }
            }
        }

        val sampleCourse = DefaultCatalog.courses.first()
        val sampleUnit = DefaultCatalog.lessonsByCourse[sampleCourse.id]!!.first()
        val customStep = UnitLabActivity(
            id = "uact_${sampleUnit.id}_3",
            courseId = sampleCourse.id,
            unitId = sampleUnit.id,
            unitTitle = sampleUnit.title,
            activityNumber = 3L,
            title = "Custom Admin Lab Step",
            instruction = "Execute the instructor-planned workflow.",
            starterPrompt = "RUN CHECK",
            expectedKeyword = "CHECK",
            domain = DefaultLabCurriculum.domainForCourse(sampleCourse),
            adminPlanned = true,
            published = true
        )
        val merged = DefaultLabCurriculum.mergeUnitActivities(
            course = sampleCourse,
            lessons = listOf(sampleUnit),
            adminPlannedActivities = listOf(customStep)
        )
        assertEquals(10, merged.size)
        val replaced = merged.first { it.activityNumber == 3L }
        assertTrue(replaced.adminPlanned)
        assertEquals("Custom Admin Lab Step", replaced.title)
    }

    @Test
    fun single_super_admin_email_and_deterministic_uid_helpers_work() {
        assertEquals("debelstutorials@gmail.com", LocalAuthManager.SUPER_ADMIN_EMAIL)
        assertEquals("Debels Super Admin", LocalAuthManager.defaultDisplayName(LocalAuthManager.SUPER_ADMIN_EMAIL))
        assertTrue(LocalAuthManager.deterministicUid("Student.One@Gmail.com").startsWith("usr_student_one_gmail_com"))
        assertFalse("destinyabels@gmail.com".equals(LocalAuthManager.SUPER_ADMIN_EMAIL, ignoreCase = true))
    }

    @Test
    fun sealed_vault_and_session_signatures_reject_tampering() {
        val originalJson = """{"role":"STUDENT","paid":false}"""
        val sealed = com.example.security.AppSecurityHardening.wrapSealedJson(originalJson)
        assertEquals(originalJson, com.example.security.AppSecurityHardening.unwrapSealedJson(sealed, allowLegacyPlaintext = false))

        // Tampering any character in the sealed envelope invalidates verification
        val tampered = sealed.dropLast(2) + if (sealed.endsWith("A=")) "B=" else "A="
        assertEquals(null, com.example.security.AppSecurityHardening.unwrapSealedJson(tampered, allowLegacyPlaintext = false))
        assertEquals(null, com.example.security.AppSecurityHardening.unwrapSealedJson("""{"role":"SUPER_ADMIN"}""", allowLegacyPlaintext = false))

        val sig = com.example.security.AppSecurityHardening.signSessionEmail("student@example.com")
        assertTrue(com.example.security.AppSecurityHardening.verifySessionEmail("student@example.com", sig))
        assertFalse(com.example.security.AppSecurityHardening.verifySessionEmail(LocalAuthManager.SUPER_ADMIN_EMAIL, sig))
    }

    @Test
    fun app_updater_enforces_trusted_github_https_urls_and_semver() {
        assertTrue(com.example.security.AppSecurityHardening.verifyTrustedGitHubUrl("https://api.github.com/repos/destinyabels/debels-tech-academy/releases/latest"))
        assertTrue(com.example.security.AppSecurityHardening.verifyTrustedGitHubUrl("https://objects.githubusercontent.com/github-production-release-asset/app.apk"))
        assertFalse(com.example.security.AppSecurityHardening.verifyTrustedGitHubUrl("http://github.com/destinyabels/debels-tech-academy/releases"))
        assertFalse(com.example.security.AppSecurityHardening.verifyTrustedGitHubUrl("https://evil-mirror.example.com/app.apk"))
        assertFalse(com.example.security.AppSecurityHardening.verifyTrustedGitHubUrl("https://127.0.0.1/app.apk"))

        assertTrue(com.example.util.AppUpdateChecker.isVersionGreater("1.2.0", "1.1.1"))
        assertTrue(com.example.util.AppUpdateChecker.isVersionGreater("1.1.2", "1.1.1"))
        assertFalse(com.example.util.AppUpdateChecker.isVersionGreater("1.1.1", "1.1.1"))
        assertFalse(com.example.util.AppUpdateChecker.isVersionGreater("1.0.2", "1.1.1"))
    }

    @Test
    fun certificate_verification_connects_to_official_debelsictsolutions_website() {
        assertEquals("https://debelsictsolutions.com.ng", com.example.util.QrAndPdfGenerator.verificationUrlFor(""))
        assertEquals(
            "https://debelsictsolutions.com.ng/?verify=DTA-2026-001",
            com.example.util.QrAndPdfGenerator.verificationUrlFor("DTA-2026-001")
        )
        assertTrue(com.example.security.AppSecurityHardening.verifyOfficialWebsiteUrl("https://debelsictsolutions.com.ng/?verify=DTA-1"))
        assertTrue(com.example.security.AppSecurityHardening.verifyOfficialWebsiteUrl("https://www.debelsictsolutions.com.ng"))
        assertFalse(com.example.security.AppSecurityHardening.verifyOfficialWebsiteUrl("http://debelsictsolutions.com.ng"))
        assertFalse(com.example.security.AppSecurityHardening.verifyOfficialWebsiteUrl("https://evil.com/?next=debelsictsolutions.com.ng"))
    }
}
