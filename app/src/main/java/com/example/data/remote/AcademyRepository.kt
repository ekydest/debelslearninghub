package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.Academy
import com.example.data.model.CertificateRecord
import com.example.data.model.CmsContent
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.Enrollment
import com.example.data.model.ExamAttempt
import com.example.data.model.ExamQuestion
import com.example.data.model.Examination
import com.example.data.model.LabSubmission
import com.example.data.model.LessonProgress
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentRecord
import com.example.data.model.PracticalLab
import com.example.data.model.PricingPlan
import com.example.data.model.UnitLabActivity
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AcademyRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isSuperAdminEmail(email: String?): Boolean =
        email.equals("debelstutorials@gmail.com", ignoreCase = true)

    suspend fun ensureUserBootstrapped(): Result<UserProfile> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val roleRef = db.collection("user_roles").document(uid)
        return try {
            val userSnap = userRef.get().await()
            val roleSnap = roleRef.get().await()
            val isVerifiedSuperAdmin = isSuperAdminEmail(user.email) && user.isEmailVerified
            val existingStoredRoleRecord = roleSnap.getString("role")?.uppercase()
            val assignedRole = when {
                isVerifiedSuperAdmin -> UserRole.SUPER_ADMIN.name
                existingStoredRoleRecord == UserRole.ADMIN.name || existingStoredRoleRecord == UserRole.INSTRUCTOR.name -> existingStoredRoleRecord
                else -> UserRole.STUDENT.name
            }

            if (!roleSnap.exists() || isVerifiedSuperAdmin) {
                val rolePayload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: "student@debelsacademy.com"),
                    "role" to assignedRole,
                    "assignedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                roleRef.set(rolePayload, com.google.firebase.firestore.SetOptions.merge()).await()
            }

            if (!userSnap.exists()) {
                val profilePayload = mapOf(
                    "userId" to uid,
                    "fullName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "Debels Scholar"),
                    "email" to (user.email ?: "student@debelsacademy.com"),
                    "phone" to "",
                    "country" to "Nigeria",
                    "photoUrl" to user.photoUrl?.toString(),
                    "bio" to "Aspiring Technologist at Debels Tech Academy",
                    "role" to assignedRole,
                    "accountStatus" to "ACTIVE",
                    "streakDays" to 1L,
                    "achievementPoints" to 50L,
                    "emailNotifications" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                userRef.set(profilePayload).await()
                createNotificationInternal(
                    uid = uid,
                    title = "Welcome to Debels Tech Academy",
                    message = "Registration confirmed! Explore our 7 academies and start learning.",
                    category = "ANNOUNCEMENT"
                )
            } else {
                val currentStoredRole = userSnap.getString("role") ?: UserRole.STUDENT.name
                if (isVerifiedSuperAdmin && currentStoredRole != UserRole.SUPER_ADMIN.name) {
                    userRef.update(
                        mapOf(
                            "role" to UserRole.SUPER_ADMIN.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            val effectiveRole = assignedRole
            val refreshed = (userRef.get().await().toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid, fullName = user.displayName ?: "Debels Scholar", email = user.email ?: "", role = effectiveRole))
                .copy(role = effectiveRole)
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) return@flow
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observePublishedAcademies(): Flow<List<Academy>> =
        observePublishedCollection("academies", Academy::class.java)

    fun observePublishedCourses(): Flow<List<Course>> =
        observePublishedCollection("courses", Course::class.java)

    fun observePublishedLabs(): Flow<List<PracticalLab>> =
        observePublishedCollection("practical_labs", PracticalLab::class.java)

    fun observePublishedExams(): Flow<List<Examination>> =
        observePublishedCollection("examinations", Examination::class.java)

    fun observePublishedPricing(): Flow<List<PricingPlan>> =
        observePublishedCollection("pricing_plans", PricingPlan::class.java)

    fun observePublishedCms(): Flow<List<CmsContent>> =
        observePublishedCollection("cms_content", CmsContent::class.java)

    fun observePublishedUnitLabActivities(): Flow<List<UnitLabActivity>> =
        observePublishedCollection("unit_lab_activities", UnitLabActivity::class.java)

    fun observeCourseLessons(courseId: String): Flow<List<CourseLesson>> = flow {
        if (courseId.isBlank()) return@flow
        val path = "courses/$courseId/lessons"
        emitAll(
            db.collection("courses").document(courseId).collection("lessons")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap -> snap.toObjects(CourseLesson::class.java, ServerTimestampBehavior.ESTIMATE).sortedBy { it.orderIndex } }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeExamQuestions(examId: String): Flow<List<ExamQuestion>> = flow {
        if (examId.isBlank()) return@flow
        val path = "examinations/$examId/questions"
        emitAll(
            db.collection("examinations").document(examId).collection("questions")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap -> snap.toObjects(ExamQuestion::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    fun observeEnrollments(userId: String): Flow<List<Enrollment>> = flow {
        if (userId.isBlank()) return@flow
        val path = "users/$userId/enrollments"
        emitAll(
            db.collection("users").document(userId).collection("enrollments")
                .snapshots()
                .map { it.toObjects(Enrollment::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeLessonProgress(userId: String): Flow<List<LessonProgress>> = flow {
        if (userId.isBlank()) return@flow
        val path = "users/$userId/lesson_progress"
        emitAll(
            db.collection("users").document(userId).collection("lesson_progress")
                .snapshots()
                .map { it.toObjects(LessonProgress::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        if (userId.isBlank()) return@flow
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeUserLabSubmissions(userId: String): Flow<List<LabSubmission>> = flow {
        if (userId.isBlank()) return@flow
        val path = "lab_submissions"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { it.toObjects(LabSubmission::class.java, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeUserExamAttempts(userId: String): Flow<List<ExamAttempt>> = flow {
        if (userId.isBlank()) return@flow
        val path = "exam_attempts"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamAttempt::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeUserPayments(userId: String): Flow<List<PaymentRecord>> = flow {
        if (userId.isBlank()) return@flow
        val path = "payments"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PaymentRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeUserCertificates(userId: String): Flow<List<CertificateRecord>> = flow {
        if (userId.isBlank()) return@flow
        val path = "certificates"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CertificateRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun verifyCertificatePublic(queryCodeOrNumber: String): Result<CertificateRecord?> {
        val clean = queryCodeOrNumber.trim()
        if (clean.isBlank()) return Result.success(null)
        return try {
            requireUserId()
            val byCode = db.collection("certificates")
                .whereEqualTo("publicVerifiable", true)
                .whereEqualTo("verificationCode", clean)
                .limit(1)
                .get()
                .await()
                .toObjects(CertificateRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                .firstOrNull()
            if (byCode != null) return Result.success(byCode)

            val byNum = db.collection("certificates")
                .whereEqualTo("publicVerifiable", true)
                .whereEqualTo("certificateNumber", clean)
                .limit(1)
                .get()
                .await()
                .toObjects(CertificateRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                .firstOrNull()
            if (byNum != null) return Result.success(byNum)

            val byUrl = db.collection("certificates")
                .whereEqualTo("publicVerifiable", true)
                .whereEqualTo("verifyUrl", clean)
                .limit(1)
                .get()
                .await()
                .toObjects(CertificateRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                .firstOrNull()
            Result.success(byUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "certificates")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        fullName: String,
        phone: String,
        country: String,
        bio: String,
        photoUrl: String?,
        emailNotifications: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val payload = mutableMapOf<String, Any>(
                "fullName" to fullName.trim().take(100),
                "phone" to phone.trim().take(30),
                "country" to country.trim().ifBlank { "Nigeria" }.take(80),
                "bio" to bio.trim().take(400),
                "emailNotifications" to emailNotifications,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!photoUrl.isNullOrBlank()) {
                payload["photoUrl"] = photoUrl.take(500)
            }
            db.document(path).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun enrollInCourse(course: Course, totalLessonsCount: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val enrollmentId = "enr_${course.id}"
        val path = "users/$uid/enrollments/$enrollmentId"
        return try {
            val ref = db.document(path)
            if (ref.get().await().exists()) {
                return Result.success(Unit)
            }
            val payload = mapOf(
                "userId" to uid,
                "courseId" to course.id,
                "courseTitle" to course.title.take(150),
                "academyId" to course.academyId,
                "progressPercent" to 0L,
                "completedLessonsCount" to 0L,
                "totalLessonsCount" to totalLessonsCount.coerceAtLeast(1).toLong(),
                "completedLabIds" to emptyList<String>(),
                "lastLessonId" to "",
                "examPassed" to false,
                "bestExamScore" to 0L,
                "certEligible" to false,
                "certPaid" to false,
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            createNotificationInternal(
                uid = uid,
                title = "Enrolled: ${course.title}",
                message = "You have enrolled in ${course.title}. Complete lessons, labs, and the final exam to earn certification.",
                category = "ENROLLMENT"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markLessonCompleted(
        course: Course,
        lessonId: String,
        allLessonIds: List<String>,
        completedLabIds: List<String>,
        examPassed: Boolean,
        bestExamScore: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val progressId = "${course.id}_$lessonId"
        val progressPath = "users/$uid/lesson_progress/$progressId"
        val enrPath = "users/$uid/enrollments/enr_${course.id}"
        return try {
            val progRef = db.document(progressPath)
            val existingProg = progRef.get().await()
            if (!existingProg.exists()) {
                progRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to course.id,
                        "lessonId" to lessonId,
                        "completed" to true,
                        "quizScorePercent" to 100L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                progRef.update(
                    mapOf(
                        "completed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val allProg = db.collection("users").document(uid).collection("lesson_progress")
                .whereEqualTo("courseId", course.id)
                .get()
                .await()
                .toObjects(LessonProgress::class.java, ServerTimestampBehavior.ESTIMATE)
            val completedCount = allProg.count { it.completed }.coerceAtLeast(1)
            val total = allLessonIds.size.coerceAtLeast(1)
            val pct = ((completedCount * 100L) / total).coerceIn(0L, 100L)
            val eligible = pct >= 100L && examPassed

            db.document(enrPath).update(
                mapOf(
                    "completedLessonsCount" to completedCount.toLong(),
                    "totalLessonsCount" to total.toLong(),
                    "progressPercent" to pct,
                    "lastLessonId" to lessonId,
                    "completedLabIds" to completedLabIds.take(50),
                    "examPassed" to examPassed,
                    "bestExamScore" to bestExamScore,
                    "certEligible" to eligible,
                    "status" to if (eligible) "COMPLETED" else "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "achievementPoints" to FieldValue.increment(20L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, enrPath)
            Result.failure(e)
        }
    }

    suspend fun submitPracticalLab(
        lab: PracticalLab,
        studentName: String,
        submissionText: String,
        autoScore: Long,
        enrollment: Enrollment?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val subId = "lab_${uid.take(8)}_${lab.id}"
        val path = "lab_submissions/$subId"
        return try {
            val ref = db.document(path)
            val exists = ref.get().await().exists()
            if (!exists) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "studentName" to studentName.take(120),
                        "labId" to lab.id,
                        "courseId" to lab.courseId,
                        "instructorId" to lab.instructorId,
                        "submissionText" to submissionText.take(8000),
                        "autoScore" to autoScore.coerceIn(0L, 100L),
                        "instructorScore" to autoScore.coerceIn(0L, 100L),
                        "feedback" to "Automated sandbox verification score: $autoScore/100.",
                        "status" to "SUBMITTED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "submissionText" to submissionText.take(8000),
                        "autoScore" to autoScore.coerceIn(0L, 100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (enrollment != null && autoScore >= 60L) {
                val updatedLabs = (enrollment.completedLabIds + lab.id).distinct().take(50)
                db.collection("users").document(uid).collection("enrollments")
                    .document(enrollment.id.ifBlank { "enr_${lab.courseId}" })
                    .update(
                        mapOf(
                            "completedLabIds" to updatedLabs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordExamAttempt(
        exam: Examination,
        studentName: String,
        attemptNumber: Long,
        objectiveScorePercent: Long,
        finalScorePercent: Long,
        passed: Boolean,
        hasShortAnswers: Boolean,
        shortAnswersSummary: String,
        enrollment: Enrollment?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val attemptId = "att_${uid.take(8)}_${exam.id}_$attemptNumber"
        val path = "exam_attempts/$attemptId"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName.take(120),
                    "examId" to exam.id,
                    "courseId" to exam.courseId,
                    "instructorId" to exam.instructorId,
                    "attemptNumber" to attemptNumber,
                    "objectiveScorePercent" to objectiveScorePercent.coerceIn(0L, 100L),
                    "finalScorePercent" to finalScorePercent.coerceIn(0L, 100L),
                    "passed" to passed,
                    "status" to if (hasShortAnswers && !passed) "PENDING_REVIEW" else "AUTO_GRADED",
                    "feedback" to if (passed) "Passed certification threshold (${exam.passMarkPercent}%)." else "Below pass mark (${exam.passMarkPercent}%). Review materials and retry.",
                    "shortAnswersSummary" to shortAnswersSummary.take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (enrollment != null) {
                val best = maxOf(enrollment.bestExamScore, finalScorePercent)
                val nowPassed = enrollment.examPassed || passed
                val eligible = enrollment.progressPercent >= 100L && nowPassed
                db.collection("users").document(uid).collection("enrollments")
                    .document(enrollment.id.ifBlank { "enr_${exam.courseId}" })
                    .update(
                        mapOf(
                            "examPassed" to nowPassed,
                            "bestExamScore" to best,
                            "certEligible" to eligible,
                            "status" to if (eligible) "COMPLETED" else "ACTIVE",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            createNotificationInternal(
                uid = uid,
                title = if (passed) "Exam Passed: ${exam.title}" else "Exam Result: ${exam.title}",
                message = "Score: $finalScorePercent%. ${if (passed) "You now qualify for digital certification once all lessons are complete." else "Pass mark is ${exam.passMarkPercent}%."}",
                category = "EXAM"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitBankPaymentWithReceipt(
        studentName: String,
        studentEmail: String,
        courseId: String,
        courseTitle: String,
        paymentType: String,
        tier: String,
        amountNgn: Long,
        reference: String,
        channel: String,
        payerName: String,
        payerBank: String,
        transferReference: String,
        receiptFileName: String,
        receiptImageBase64: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanRef = reference.replace(Regex("[^A-Za-z0-9_-]"), "")
        val payId = "pay_$cleanRef"
        val path = "payments/$payId"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "studentName" to studentName.trim().ifBlank { "Debels Scholar" }.take(120),
                    "studentEmail" to studentEmail.trim().ifBlank { "student@debelsacademy.com" }.take(150),
                    "courseId" to courseId,
                    "courseTitle" to courseTitle.take(150),
                    "paymentType" to paymentType,
                    "tier" to tier,
                    "amountNgn" to amountNgn.coerceAtLeast(0L),
                    "currency" to BankPaymentConfig.CURRENCY,
                    "reference" to cleanRef.take(120),
                    "channel" to channel,
                    "bankName" to BankPaymentConfig.BANK_NAME,
                    "accountName" to BankPaymentConfig.ACCOUNT_NAME,
                    "accountNumber" to BankPaymentConfig.ACCOUNT_NUMBER,
                    "payerName" to payerName.trim().take(120),
                    "payerBank" to payerBank.trim().take(100),
                    "transferReference" to transferReference.trim().take(120),
                    "receiptFileName" to receiptFileName.trim().ifBlank { "receipt.jpg" }.take(150),
                    "receiptImageBase64" to receiptImageBase64.take(450_000),
                    "verificationNote" to "",
                    "status" to "PENDING",
                    "verifiedOnBackend" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotificationInternal(
                uid = uid,
                title = "Payment Receipt Uploaded ($cleanRef)",
                message = "Your ${BankPaymentConfig.formatNgn(amountNgn)} receipt for $courseTitle has been submitted for Moniepoint MFB (${BankPaymentConfig.ACCOUNT_NUMBER}) verification.",
                category = "PAYMENT"
            )
            Result.success(payId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resubmitPaymentReceipt(
        paymentId: String,
        channel: String,
        payerName: String,
        payerBank: String,
        transferReference: String,
        receiptFileName: String,
        receiptImageBase64: String
    ): Result<Unit> {
        requireUserId()
        val path = "payments/$paymentId"
        return try {
            db.document(path).update(
                mapOf(
                    "channel" to channel,
                    "payerName" to payerName.trim().take(120),
                    "payerBank" to payerBank.trim().take(100),
                    "transferReference" to transferReference.trim().take(120),
                    "receiptFileName" to receiptFileName.trim().ifBlank { "receipt_updated.jpg" }.take(150),
                    "receiptImageBase64" to receiptImageBase64.take(450_000),
                    "status" to "PENDING",
                    "verificationNote" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun issueCertificateAfterVerification(
        studentName: String,
        course: Course,
        enrollment: Enrollment,
        tier: String,
        paymentReference: String,
        certificateCode: String,
        verifyUrl: String,
        issueDate: String,
        finalScore: Long
    ): Result<CertificateRecord> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (certificateCode.isBlank() || verifyUrl.isBlank()) {
            return Result.failure(IllegalStateException("Could not issue certificate, please try again"))
        }
        // Enforce non-bypassable qualification check:
        if (enrollment.progressPercent < 100L || !enrollment.examPassed) {
            return Result.failure(IllegalStateException("Course completion and passing exam are required before certificate issuance."))
        }
        val cleanRef = paymentReference.replace(Regex("[^A-Za-z0-9_-]"), "")
        val paySnap = try {
            db.collection("payments").document("pay_$cleanRef").get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "payments/pay_$cleanRef")
            return Result.failure(e)
        }
        val payStatus = paySnap.getString("status")
        val payVerified = paySnap.getBoolean("verifiedOnBackend") == true
        if (!paySnap.exists() || payStatus != "VERIFIED" || !payVerified) {
            return Result.failure(IllegalStateException("Your transfer receipt must be verified by an Administrator before certificate issuance."))
        }
        // Prevent duplicate certificate issuance for the same qualification:
        val certId = "cert_${uid.take(10)}_${course.id}"
        val path = "certificates/$certId"
        return try {
            val existing = db.document(path).get().await()
            if (existing.exists()) {
                val existingRecord = existing.toObject(CertificateRecord::class.java, ServerTimestampBehavior.ESTIMATE)!!
                if (existingRecord.verifyUrl.isNotBlank()) {
                    return Result.success(existingRecord)
                }
            }
            val cleanCode = certificateCode.trim().take(100)
            val cleanUrl = verifyUrl.trim().take(500)
            val cleanDate = issueDate.trim().take(40)
            val cleanScore = finalScore.coerceIn(0L, 100L)
            val payload = mapOf(
                "userId" to uid,
                "studentName" to studentName.take(120),
                "courseId" to course.id,
                "courseName" to course.title.take(150),
                "academyName" to course.academyName.take(120),
                "certificateNumber" to cleanCode,
                "verificationCode" to cleanCode,
                "verifyUrl" to cleanUrl,
                "finalScore" to cleanScore,
                "certificateLevel" to tier,
                "organizationName" to "DEBELS ICT SOLUTIONS",
                "issuedDateText" to cleanDate,
                "status" to "VALID",
                "revocationReason" to "",
                "publicVerifiable" to true,
                "paymentReference" to paymentReference.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            db.collection("users").document(uid).collection("enrollments")
                .document(enrollment.id.ifBlank { "enr_${course.id}" })
                .update(
                    mapOf(
                        "certPaid" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            createNotificationInternal(
                uid = uid,
                title = "Certificate Issued: $cleanCode",
                message = "Your $tier certificate for ${course.title} is ready for PDF download and QR verification.",
                category = "CERTIFICATE"
            )
            val created = db.document(path).get().await().toObject(CertificateRecord::class.java, ServerTimestampBehavior.ESTIMATE)!!
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitContactMessage(senderName: String, senderEmail: String, subject: String, message: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val msgId = "msg_${UUID.randomUUID().toString().take(12)}"
        val path = "contact_messages/$msgId"
        return try {
            db.document(path).set(
                mapOf(
                    "userId" to uid,
                    "senderName" to senderName.take(100),
                    "senderEmail" to senderEmail.take(150),
                    "subject" to subject.take(150),
                    "message" to message.take(2000),
                    "status" to "NEW",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.document(path).update(mapOf("unread" to false)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun createNotificationInternal(uid: String, title: String, message: String, category: String) {
        val notifId = "ntf_${UUID.randomUUID().toString().take(10)}"
        db.collection("users").document(uid).collection("notifications").document(notifId).set(
            mapOf(
                "userId" to uid,
                "title" to title.take(150),
                "message" to message.take(600),
                "category" to category,
                "unread" to true,
                "emailDispatched" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun <T : Any> observePublishedCollection(collection: String, clazz: Class<T>): Flow<List<T>> = flow {
        requireUserId()
        emitAll(
            db.collection(collection)
                .whereEqualTo("published", true)
                .snapshots()
                .map { it.toObjects(clazz, ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, collection, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfActive(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && expectedUid != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
