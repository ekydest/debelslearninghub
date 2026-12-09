package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.Academy
import com.example.data.model.AuditLog
import com.example.data.model.CertificateRecord
import com.example.data.model.CmsContent
import com.example.data.model.ContactMessage
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.ExamAttempt
import com.example.data.model.ExamQuestion
import com.example.data.model.Examination
import com.example.data.model.LabSubmission
import com.example.data.model.PaymentRecord
import com.example.data.model.PricingPlan
import com.example.data.model.UnitLabActivity
import com.example.data.model.UserProfile
import com.example.data.seed.DefaultCatalog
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
import java.util.UUID

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin or Instructor must be authenticated.")

    fun observeAllUsers(): Flow<List<UserProfile>> = observeAdminCollection("users", UserProfile::class.java)
    fun observeAllPayments(): Flow<List<PaymentRecord>> = observeAdminCollection("payments", PaymentRecord::class.java)
    fun observeAllCertificates(): Flow<List<CertificateRecord>> = observeAdminCollection("certificates", CertificateRecord::class.java)
    fun observeAllLabSubmissions(): Flow<List<LabSubmission>> = observeAdminCollection("lab_submissions", LabSubmission::class.java)
    fun observeAllExamAttempts(): Flow<List<ExamAttempt>> = observeAdminCollection("exam_attempts", ExamAttempt::class.java)
    fun observeInstructorLabSubmissions(instructorId: String): Flow<List<LabSubmission>> = flow {
        if (instructorId.isBlank()) return@flow
        emitAll(
            db.collection("lab_submissions")
                .whereEqualTo("instructorId", instructorId)
                .snapshots()
                .map { it.toObjects(LabSubmission::class.java, ServerTimestampBehavior.ESTIMATE) }
        )
    }
    fun observeInstructorExamAttempts(instructorId: String): Flow<List<ExamAttempt>> = flow {
        if (instructorId.isBlank()) return@flow
        emitAll(
            db.collection("exam_attempts")
                .whereEqualTo("instructorId", instructorId)
                .snapshots()
                .map { it.toObjects(ExamAttempt::class.java, ServerTimestampBehavior.ESTIMATE) }
        )
    }
    fun observeAllContactMessages(): Flow<List<ContactMessage>> = observeAdminCollection("contact_messages", ContactMessage::class.java)
    fun observeAuditLogs(): Flow<List<AuditLog>> = observeAdminCollection("audit_logs", AuditLog::class.java)

    suspend fun seedCatalogIfAdmin(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not authenticated"))
        return try {
            val existingAcads = db.collection("academies").limit(1).get().await()
            if (!existingAcads.isEmpty) return Result.success(Unit)

            DefaultCatalog.academies.forEach { a ->
                db.collection("academies").document(a.id).set(
                    mapOf(
                        "code" to a.code,
                        "title" to a.title,
                        "description" to a.description,
                        "iconName" to a.iconName,
                        "topics" to a.topics,
                        "published" to a.published,
                        "sortOrder" to a.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            DefaultCatalog.courses.forEach { c ->
                db.collection("courses").document(c.id).set(
                    mapOf(
                        "academyId" to c.academyId,
                        "academyName" to c.academyName,
                        "title" to c.title,
                        "summary" to c.summary,
                        "level" to c.level,
                        "durationHours" to c.durationHours,
                        "priceNgn" to c.priceNgn,
                        "certificateTier" to c.certificateTier,
                        "instructorId" to c.instructorId,
                        "instructorName" to c.instructorName,
                        "prerequisites" to c.prerequisites,
                        "lessonCount" to c.lessonCount,
                        "published" to c.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                DefaultCatalog.lessonsByCourse[c.id].orEmpty().forEach { l ->
                    db.collection("courses").document(c.id).collection("lessons").document(l.id).set(
                        mapOf(
                            "courseId" to c.id,
                            "sectionTitle" to l.sectionTitle,
                            "title" to l.title,
                            "contentType" to l.contentType,
                            "bodyMarkdown" to l.bodyMarkdown,
                            "codeSnippet" to l.codeSnippet,
                            "videoUrl" to l.videoUrl,
                            "attachmentName" to l.attachmentName,
                            "durationMinutes" to l.durationMinutes,
                            "orderIndex" to l.orderIndex,
                            "published" to l.published,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            DefaultCatalog.labs.forEach { lab ->
                db.collection("practical_labs").document(lab.id).set(
                    mapOf(
                        "courseId" to lab.courseId,
                        "academyId" to lab.academyId,
                        "instructorId" to lab.instructorId,
                        "title" to lab.title,
                        "domain" to lab.domain,
                        "prompt" to lab.prompt,
                        "starterCode" to lab.starterCode,
                        "expectedKeywords" to lab.expectedKeywords,
                        "isolatedModeNote" to lab.isolatedModeNote,
                        "maxPoints" to lab.maxPoints,
                        "published" to lab.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            DefaultCatalog.examinations.forEach { ex ->
                db.collection("examinations").document(ex.id).set(
                    mapOf(
                        "courseId" to ex.courseId,
                        "instructorId" to ex.instructorId,
                        "title" to ex.title,
                        "durationMinutes" to ex.durationMinutes,
                        "passMarkPercent" to ex.passMarkPercent,
                        "maxAttempts" to ex.maxAttempts,
                        "randomizeQuestions" to ex.randomizeQuestions,
                        "randomizeOptions" to ex.randomizeOptions,
                        "scheduledAtText" to ex.scheduledAtText,
                        "published" to ex.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                DefaultCatalog.questionsByExam[ex.id].orEmpty().forEach { q ->
                    db.collection("examinations").document(ex.id).collection("questions").document(q.id).set(
                        mapOf(
                            "examId" to ex.id,
                            "prompt" to q.prompt,
                            "questionType" to q.questionType,
                            "options" to q.options,
                            "correctOptionIndex" to q.correctOptionIndex,
                            "correctAnswerText" to q.correctAnswerText,
                            "points" to q.points,
                            "published" to q.published,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            DefaultCatalog.pricingPlans.forEach { p ->
                db.collection("pricing_plans").document(p.id).set(
                    mapOf(
                        "tier" to p.tier,
                        "title" to p.title,
                        "priceNgn" to p.priceNgn,
                        "features" to p.features,
                        "published" to p.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            DefaultCatalog.cmsContent.forEach { c ->
                db.collection("cms_content").document(c.id).set(
                    mapOf(
                        "contentType" to c.contentType,
                        "slug" to c.slug,
                        "title" to c.title,
                        "subtitle" to c.subtitle,
                        "body" to c.body,
                        "authorName" to c.authorName,
                        "published" to c.published,
                        "sortOrder" to c.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            writeAuditLog("SEED_CATALOG", "system", "all", "Initial Debels Tech Academy catalog seeded by $uid")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "academies")
            Result.failure(e)
        }
    }

    suspend fun createAcademy(code: String, title: String, description: String, topics: List<String>): Result<Unit> {
        val docId = "acad_${UUID.randomUUID().toString().take(8)}"
        return try {
            requireUserId()
            db.collection("academies").document(docId).set(
                mapOf(
                    "code" to code.trim().take(10),
                    "title" to title.trim().take(120),
                    "description" to description.trim().take(600),
                    "iconName" to "school",
                    "topics" to topics.take(30),
                    "published" to true,
                    "sortOrder" to 10L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("CREATE_ACADEMY", "academy", docId, "Created academy $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "academies/$docId")
            Result.failure(e)
        }
    }

    suspend fun createCourse(
        academy: Academy,
        title: String,
        summary: String,
        level: String,
        durationHours: Long,
        priceNgn: Long,
        certificateTier: String,
        instructorName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val courseId = "crs_${UUID.randomUUID().toString().take(8)}"
        return try {
            db.collection("courses").document(courseId).set(
                mapOf(
                    "academyId" to academy.id,
                    "academyName" to academy.title,
                    "title" to title.trim().take(150),
                    "summary" to summary.trim().take(1500),
                    "level" to level,
                    "durationHours" to durationHours.coerceIn(1L, 1000L),
                    "priceNgn" to priceNgn.coerceAtLeast(0L),
                    "certificateTier" to certificateTier,
                    "instructorId" to uid,
                    "instructorName" to instructorName.ifBlank { "Debels Faculty" }.take(120),
                    "prerequisites" to "None",
                    "lessonCount" to 1L,
                    "published" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("CREATE_COURSE", "course", courseId, "Created course $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "courses/$courseId")
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleAndStatus(targetUserId: String, targetEmail: String, newRole: String, newStatus: String): Result<Unit> {
        val actorId = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "role" to newRole,
                    "accountStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val roleRef = db.collection("user_roles").document(targetUserId)
            if (roleRef.get().await().exists()) {
                roleRef.update(
                    mapOf(
                        "role" to newRole,
                        "assignedBy" to actorId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                roleRef.set(
                    mapOf(
                        "userId" to targetUserId,
                        "email" to targetEmail,
                        "role" to newRole,
                        "assignedBy" to actorId,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("UPDATE_USER_ROLE", "user", targetUserId, "Set role=$newRole status=$newStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }
    }

    suspend fun updatePricingPlan(plan: PricingPlan, newPriceNgn: Long): Result<Unit> {
        return try {
            requireUserId()
            db.collection("pricing_plans").document(plan.id).update(
                mapOf(
                    "priceNgn" to newPriceNgn.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("UPDATE_PRICING", "pricing_plan", plan.id, "Updated ${plan.title} price to ₦$newPriceNgn")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "pricing_plans/${plan.id}")
            Result.failure(e)
        }
    }

    suspend fun updateCertificateStatus(certId: String, newStatus: String, reason: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("certificates").document(certId).update(
                mapOf(
                    "status" to newStatus,
                    "revocationReason" to reason.take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("CERT_STATUS_$newStatus", "certificate", certId, reason)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "certificates/$certId")
            Result.failure(e)
        }
    }

    suspend fun reviewBankPayment(
        payment: PaymentRecord,
        newStatus: String,
        verified: Boolean,
        note: String
    ): Result<Unit> {
        val paymentId = payment.id.ifBlank { "pay_${payment.reference}" }
        return try {
            requireUserId()
            db.collection("payments").document(paymentId).update(
                mapOf(
                    "status" to newStatus,
                    "verifiedOnBackend" to verified,
                    "verificationNote" to note.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                "PAYMENT_$newStatus",
                "payment",
                paymentId,
                "Updated ${payment.reference} (${BankPaymentConfig.formatNgn(payment.amountNgn)}) to $newStatus: $note"
            )
            if (payment.userId.isNotBlank()) {
                val ntfId = "ntf_${UUID.randomUUID().toString().take(10)}"
                val title = when (newStatus) {
                    "VERIFIED" -> "Payment Verified: ${payment.courseTitle}"
                    "REJECTED" -> "Receipt Requires Attention: ${payment.reference}"
                    else -> "Payment Updated: $newStatus"
                }
                val message = when (newStatus) {
                    "VERIFIED" -> "Your Moniepoint MFB payment (${payment.reference}) was verified! Open My LMS > Payments or Certificates to claim your PDF certificate."
                    "REJECTED" -> "Your receipt (${payment.reference}) was not approved: ${note.ifBlank { "Please upload a clearer receipt." }}"
                    else -> "Payment ${payment.reference} status changed to $newStatus."
                }
                db.collection("users").document(payment.userId)
                    .collection("notifications").document(ntfId)
                    .set(
                        mapOf(
                            "userId" to payment.userId,
                            "title" to title.take(150),
                            "message" to message.take(600),
                            "category" to "PAYMENT",
                            "unread" to true,
                            "emailDispatched" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "payments/$paymentId")
            Result.failure(e)
        }
    }

    suspend fun upsertCmsContent(docId: String?, contentType: String, slug: String, title: String, subtitle: String, body: String): Result<Unit> {
        val targetId = docId ?: "cms_${UUID.randomUUID().toString().take(8)}"
        return try {
            requireUserId()
            val ref = db.collection("cms_content").document(targetId)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "title" to title.trim().take(200),
                        "subtitle" to subtitle.trim().take(300),
                        "body" to body.trim().take(10000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "contentType" to contentType,
                        "slug" to slug.trim().take(100),
                        "title" to title.trim().take(200),
                        "subtitle" to subtitle.trim().take(300),
                        "body" to body.trim().take(10000),
                        "authorName" to (auth.currentUser?.displayName ?: "Super Admin"),
                        "published" to true,
                        "sortOrder" to 20L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("UPSERT_CMS", "cms_content", targetId, "Saved CMS item $title")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "cms_content/$targetId")
            Result.failure(e)
        }
    }

    suspend fun gradeLabSubmission(submissionId: String, score: Long, feedback: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("lab_submissions").document(submissionId).update(
                mapOf(
                    "instructorScore" to score.coerceIn(0L, 100L),
                    "feedback" to feedback.trim().take(1000),
                    "status" to "GRADED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "lab_submissions/$submissionId")
            Result.failure(e)
        }
    }

    suspend fun gradeExamAttempt(attemptId: String, finalScore: Long, passMark: Long, feedback: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("exam_attempts").document(attemptId).update(
                mapOf(
                    "finalScorePercent" to finalScore.coerceIn(0L, 100L),
                    "passed" to (finalScore >= passMark),
                    "status" to "GRADED",
                    "feedback" to feedback.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "exam_attempts/$attemptId")
            Result.failure(e)
        }
    }

    suspend fun upsertCourseLesson(lesson: CourseLesson): Result<Unit> {
        val path = "courses/${lesson.courseId}/lessons/${lesson.id}"
        return try {
            requireUserId()
            val ref = db.document(path)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "sectionTitle" to lesson.sectionTitle.trim().take(120),
                        "title" to lesson.title.trim().take(150),
                        "contentType" to lesson.contentType,
                        "bodyMarkdown" to lesson.bodyMarkdown.trim().take(10000),
                        "codeSnippet" to lesson.codeSnippet.take(5000),
                        "videoUrl" to lesson.videoUrl.take(500),
                        "attachmentName" to lesson.attachmentName.take(200),
                        "durationMinutes" to lesson.durationMinutes.coerceIn(1L, 600L),
                        "orderIndex" to lesson.orderIndex.coerceIn(0L, 500L),
                        "published" to lesson.published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "courseId" to lesson.courseId,
                        "sectionTitle" to lesson.sectionTitle.trim().take(120),
                        "title" to lesson.title.trim().take(150),
                        "contentType" to lesson.contentType,
                        "bodyMarkdown" to lesson.bodyMarkdown.trim().take(10000),
                        "codeSnippet" to lesson.codeSnippet.take(5000),
                        "videoUrl" to lesson.videoUrl.take(500),
                        "attachmentName" to lesson.attachmentName.take(200),
                        "durationMinutes" to lesson.durationMinutes.coerceIn(1L, 600L),
                        "orderIndex" to lesson.orderIndex.coerceIn(0L, 500L),
                        "published" to lesson.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("UPSERT_LESSON", "course_lesson", lesson.id, "Published lesson '${lesson.title}' for ${lesson.courseId}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertExamination(exam: Examination): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "examinations/${exam.id}"
        return try {
            val ref = db.document(path)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "title" to exam.title.trim().take(150),
                        "durationMinutes" to exam.durationMinutes.coerceIn(5L, 360L),
                        "passMarkPercent" to exam.passMarkPercent.coerceIn(1L, 100L),
                        "maxAttempts" to exam.maxAttempts.coerceIn(1L, 20L),
                        "randomizeQuestions" to exam.randomizeQuestions,
                        "randomizeOptions" to exam.randomizeOptions,
                        "scheduledAtText" to exam.scheduledAtText.take(80),
                        "published" to exam.published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "courseId" to exam.courseId,
                        "instructorId" to exam.instructorId.ifBlank { uid },
                        "title" to exam.title.trim().take(150),
                        "durationMinutes" to exam.durationMinutes.coerceIn(5L, 360L),
                        "passMarkPercent" to exam.passMarkPercent.coerceIn(1L, 100L),
                        "maxAttempts" to exam.maxAttempts.coerceIn(1L, 20L),
                        "randomizeQuestions" to exam.randomizeQuestions,
                        "randomizeOptions" to exam.randomizeOptions,
                        "scheduledAtText" to exam.scheduledAtText.take(80),
                        "published" to exam.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("UPSERT_EXAM", "examination", exam.id, "Updated exam '${exam.title}'")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertExamQuestion(question: ExamQuestion): Result<Unit> {
        val path = "examinations/${question.examId}/questions/${question.id}"
        return try {
            requireUserId()
            val ref = db.document(path)
            val cleanOptions = question.options.take(6).map { it.trim().take(200) }
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "prompt" to question.prompt.trim().take(1000),
                        "questionType" to question.questionType,
                        "options" to cleanOptions,
                        "correctOptionIndex" to question.correctOptionIndex.coerceIn(-1L, 5L),
                        "correctAnswerText" to question.correctAnswerText.trim().take(500),
                        "points" to question.points.coerceIn(1L, 100L),
                        "published" to question.published
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "examId" to question.examId,
                        "prompt" to question.prompt.trim().take(1000),
                        "questionType" to question.questionType,
                        "options" to cleanOptions,
                        "correctOptionIndex" to question.correctOptionIndex.coerceIn(-1L, 5L),
                        "correctAnswerText" to question.correctAnswerText.trim().take(500),
                        "points" to question.points.coerceIn(1L, 100L),
                        "published" to question.published,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("UPSERT_EXAM_QUESTION", "exam_question", question.id, "Saved question for ${question.examId}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExamQuestion(examId: String, questionId: String): Result<Unit> {
        val path = "examinations/$examId/questions/$questionId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            writeAuditLog("DELETE_EXAM_QUESTION", "exam_question", questionId, "Deleted question $questionId from $examId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertUnitLabActivity(activity: UnitLabActivity): Result<Unit> {
        val path = "unit_lab_activities/${activity.id}"
        return try {
            requireUserId()
            val ref = db.document(path)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "unitTitle" to activity.unitTitle.trim().take(150),
                        "activityNumber" to activity.activityNumber.coerceIn(1L, 30L),
                        "title" to activity.title.trim().take(150),
                        "instruction" to activity.instruction.trim().take(2000),
                        "starterPrompt" to activity.starterPrompt.take(1000),
                        "expectedKeyword" to activity.expectedKeyword.trim().take(200),
                        "domain" to activity.domain,
                        "adminPlanned" to true,
                        "published" to activity.published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "courseId" to activity.courseId,
                        "unitId" to activity.unitId,
                        "unitTitle" to activity.unitTitle.trim().take(150),
                        "activityNumber" to activity.activityNumber.coerceIn(1L, 30L),
                        "title" to activity.title.trim().take(150),
                        "instruction" to activity.instruction.trim().take(2000),
                        "starterPrompt" to activity.starterPrompt.take(1000),
                        "expectedKeyword" to activity.expectedKeyword.trim().take(200),
                        "domain" to activity.domain,
                        "adminPlanned" to true,
                        "published" to activity.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            writeAuditLog("PLAN_UNIT_LAB", "unit_lab_activity", activity.id, "Planned step #${activity.activityNumber} for ${activity.unitTitle}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUnitLabActivity(activityId: String): Result<Unit> {
        val path = "unit_lab_activities/$activityId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            writeAuditLog("DELETE_UNIT_LAB", "unit_lab_activity", activityId, "Removed custom lab activity $activityId")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun writeAuditLog(action: String, targetType: String, targetId: String, details: String) {
        val user = auth.currentUser ?: return
        val logId = "log_${UUID.randomUUID().toString().take(10)}"
        try {
            db.collection("audit_logs").document(logId).set(
                mapOf(
                    "actorId" to user.uid,
                    "actorEmail" to (user.email ?: "admin@debelsacademy.com"),
                    "action" to action.take(100),
                    "targetType" to targetType.take(80),
                    "targetId" to targetId.take(128),
                    "details" to details.take(1000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Best-effort audit log for non-admin callers
        }
    }

    private fun <T : Any> observeAdminCollection(collection: String, clazz: Class<T>): Flow<List<T>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(collection)
                .snapshots()
                .map { it.toObjects(clazz, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, collection)
                    }
                    throw error
                }
        )
    }
}
