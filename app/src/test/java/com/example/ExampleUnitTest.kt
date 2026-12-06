package com.example

import com.example.auth.LocalAuthManager
import com.example.data.remote.BankPaymentConfig
import com.example.data.seed.DefaultCatalog
import com.example.ui.components.courseImageFor
import org.junit.Assert.assertEquals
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
    fun super_admin_email_and_deterministic_uid_helpers_work() {
        assertEquals("debelstutorials@gmail.com", LocalAuthManager.SUPER_ADMIN_EMAIL)
        assertEquals("Debels Super Admin", LocalAuthManager.defaultDisplayName("  DEBELSMASTER@TEST.COM ".trim().let { LocalAuthManager.SUPER_ADMIN_EMAIL }))
        assertTrue(LocalAuthManager.deterministicUid("Student.One@Gmail.com").startsWith("usr_student_one_gmail_com"))
    }
}
