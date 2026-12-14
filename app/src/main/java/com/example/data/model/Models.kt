package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole {
    STUDENT, INSTRUCTOR, ADMIN, SUPER_ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class CourseLevel {
    BEGINNER, INTERMEDIATE, ADVANCED, PROFESSIONAL;

    companion object {
        fun fromRaw(raw: String?): CourseLevel =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class CertificateTier(val defaultPriceNgn: Long, val label: String) {
    STANDARD(1500L, "Standard Certificate"),
    PREMIUM(3000L, "Premium Certificate"),
    PROFESSIONAL(5000L, "Professional Certificate");

    companion object {
        fun fromRaw(raw: String?): CertificateTier =
            entries.firstOrNull { it.name == raw } ?: STANDARD
    }
}

enum class CertificateStatus {
    VALID, REVOKED, SUSPENDED;

    companion object {
        fun fromRaw(raw: String?): CertificateStatus =
            entries.firstOrNull { it.name == raw } ?: VALID
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val country: String = "Nigeria",
    val photoUrl: String? = null,
    val bio: String? = null,
    val role: String = UserRole.STUDENT.name,
    val accountStatus: String = "ACTIVE",
    val streakDays: Long = 1L,
    val achievementPoints: Long = 50L,
    val emailNotifications: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserRoleRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val role: String = UserRole.STUDENT.name,
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Academy(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val iconName: String = "school",
    val topics: List<String> = emptyList(),
    val published: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val academyId: String = "",
    val academyName: String = "",
    val courseCode: String = "",
    val title: String = "",
    val summary: String = "",
    val category: String = "",
    val thumbnailUrl: String = "",
    val learningObjectives: List<String> = emptyList(),
    val status: String = "PUBLISHED",
    val level: String = CourseLevel.BEGINNER.name,
    val durationHours: Long = 12L,
    val priceNgn: Long = 0L,
    val certificateTier: String = CertificateTier.STANDARD.name,
    val instructorId: String = "",
    val instructorName: String = "",
    val prerequisites: String = "None",
    val lessonCount: Long = 4L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseLesson(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val sectionTitle: String = "",
    val title: String = "",
    val contentType: String = "TEXT",
    val bodyMarkdown: String = "",
    val codeSnippet: String = "",
    val videoUrl: String = "",
    val attachmentName: String = "",
    val durationMinutes: Long = 15L,
    val orderIndex: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PracticalLab(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val academyId: String = "",
    val instructorId: String = "",
    val title: String = "",
    val domain: String = "PROGRAMMING",
    val prompt: String = "",
    val starterCode: String = "",
    val expectedKeywords: List<String> = emptyList(),
    val isolatedModeNote: String = "Runs in isolated local educational sandbox.",
    val maxPoints: Long = 100L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UnitLabActivity(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val unitId: String = "",
    val unitTitle: String = "",
    val activityNumber: Long = 1L,
    val title: String = "",
    val instruction: String = "",
    val starterPrompt: String = "",
    val expectedKeyword: String = "",
    val domain: String = "PROGRAMMING",
    val adminPlanned: Boolean = false,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Examination(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val instructorId: String = "",
    val title: String = "",
    val durationMinutes: Long = 30L,
    val passMarkPercent: Long = 70L,
    val maxAttempts: Long = 3L,
    val randomizeQuestions: Boolean = true,
    val randomizeOptions: Boolean = true,
    val scheduledAtText: String = "On-Demand",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamQuestion(
    @DocumentId val id: String = "",
    val examId: String = "",
    val prompt: String = "",
    val questionType: String = "MCQ",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Long = 0L,
    val correctAnswerText: String = "",
    val points: Long = 10L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PricingPlan(
    @DocumentId val id: String = "",
    val tier: String = CertificateTier.STANDARD.name,
    val title: String = "",
    val priceNgn: Long = 1500L,
    val features: List<String> = emptyList(),
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CmsContent(
    @DocumentId val id: String = "",
    val contentType: String = "PAGE",
    val slug: String = "",
    val title: String = "",
    val subtitle: String = "",
    val body: String = "",
    val authorName: String = "Debels ICT Solutions",
    val published: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Enrollment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val academyId: String = "",
    val progressPercent: Long = 0L,
    val completedLessonsCount: Long = 0L,
    val totalLessonsCount: Long = 0L,
    val completedLabIds: List<String> = emptyList(),
    val lastLessonId: String = "",
    val examPassed: Boolean = false,
    val bestExamScore: Long = 0L,
    val certEligible: Boolean = false,
    val certPaid: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val lessonId: String = "",
    val completed: Boolean = false,
    val quizScorePercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "ANNOUNCEMENT",
    val unread: Boolean = true,
    val emailDispatched: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LabSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val labId: String = "",
    val courseId: String = "",
    val instructorId: String = "",
    val submissionText: String = "",
    val autoScore: Long = 0L,
    val instructorScore: Long = 0L,
    val feedback: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamAttempt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val examId: String = "",
    val courseId: String = "",
    val instructorId: String = "",
    val attemptNumber: Long = 1L,
    val objectiveScorePercent: Long = 0L,
    val finalScorePercent: Long = 0L,
    val passed: Boolean = false,
    val status: String = "AUTO_GRADED",
    val feedback: String = "",
    val shortAnswersSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val paymentType: String = "CERTIFICATION",
    val tier: String = "STANDARD",
    val amountNgn: Long = 1500L,
    val currency: String = "NGN",
    val reference: String = "",
    val channel: String = "BANK_TRANSFER",
    val bankName: String = "Moniepoint MFB",
    val accountName: String = "Debels ICT Solutions",
    val accountNumber: String = "8224910078",
    val payerName: String = "",
    val payerBank: String = "",
    val transferReference: String = "",
    val receiptFileName: String = "",
    val receiptImageBase64: String = "",
    val verificationNote: String = "",
    val status: String = "PENDING",
    val verifiedOnBackend: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CertificateRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseName: String = "",
    val academyName: String = "",
    val certificateNumber: String = "",
    val verificationCode: String = "",
    val verifyUrl: String = "",
    val finalScore: Long = 0L,
    val certificateLevel: String = "STANDARD",
    val organizationName: String = "DEBELS ICT SOLUTIONS",
    val issuedDateText: String = "",
    val status: String = "VALID",
    val revocationReason: String = "",
    val publicVerifiable: Boolean = true,
    val paymentReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderName: String = "",
    val senderEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "NEW",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
