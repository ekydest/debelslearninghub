package com.example.data.local

import android.content.Context
import com.example.auth.LocalAuthManager
import com.example.data.model.Academy
import com.example.data.model.AuditLog
import com.example.data.model.CertificateRecord
import com.example.data.model.CmsContent
import com.example.data.model.ContactMessage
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
import com.example.data.model.PricingPlan
import com.example.data.model.UnitLabActivity
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.BankPaymentConfig
import com.example.data.seed.DefaultCatalog
import com.example.security.AppSecurityHardening
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class LocalLmsSnapshot(
    val users: Map<String, UserProfile> = emptyMap(),
    val enrollmentsByUser: Map<String, List<Enrollment>> = emptyMap(),
    val progressByUser: Map<String, List<LessonProgress>> = emptyMap(),
    val notificationsByUser: Map<String, List<NotificationItem>> = emptyMap(),
    val labSubmissions: List<LabSubmission> = emptyList(),
    val examAttempts: List<ExamAttempt> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val certificates: List<CertificateRecord> = emptyList(),
    val customAcademies: List<Academy> = emptyList(),
    val customCourses: List<Course> = emptyList(),
    val pricingOverrides: Map<String, Long> = emptyMap(),
    val customCms: List<CmsContent> = emptyList(),
    val contactMessages: List<ContactMessage> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val customLessonsByCourse: Map<String, List<CourseLesson>> = emptyMap(),
    val customExams: List<Examination> = emptyList(),
    val customQuestionsByExam: Map<String, List<ExamQuestion>> = emptyMap(),
    val deletedQuestionIdsByExam: Map<String, List<String>> = emptyMap(),
    val plannedUnitActivities: List<UnitLabActivity> = emptyList(),
    val completedUnitActivitiesByUser: Map<String, Map<String, String>> = emptyMap(),
    val modularLms: ModularLmsStateSlice = ModularLmsStateSlice()
)

/**
 * Thread-safe JSON-backed LMS store for offline/local-auth persistence and instant caching.
 * Ensures every student and super-admin action (enrollment, lessons, labs, exams, receipt upload,
 * payment verification, certificate issuance, and user/catalog management) persists across restarts.
 */
class LocalLmsStore(context: Context) {

    private val appContext = context.applicationContext
    private val storeFile = File(appContext.filesDir, "debels_lms_store_v1.json")
    private val backupStoreFile = File(appContext.filesDir, "debels_lms_store_v1.json.bak")
    private val durableStoreFile = File(appContext.filesDir, "debels_lms_store_durable_v2.bak")
    private val vaultPrefs = appContext.getSharedPreferences("debels_lms_vault_meta", Context.MODE_PRIVATE)
    private val localAuth = LocalAuthManager(appContext)
    private val lock = Any()
    private val _snapshot = MutableStateFlow(loadFromDisk())

    fun observeProfile(userId: String): Flow<UserProfile?> =
        _snapshot.map { it.users[userId] }

    fun observeEnrollments(userId: String): Flow<List<Enrollment>> =
        _snapshot.map { it.enrollmentsByUser[userId].orEmpty() }

    fun observeLessonProgress(userId: String): Flow<List<LessonProgress>> =
        _snapshot.map { it.progressByUser[userId].orEmpty() }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> =
        _snapshot.map { it.notificationsByUser[userId].orEmpty() }

    fun observeUserLabSubmissions(userId: String): Flow<List<LabSubmission>> =
        _snapshot.map { snap -> snap.labSubmissions.filter { it.userId == userId } }

    fun observeUserExamAttempts(userId: String): Flow<List<ExamAttempt>> =
        _snapshot.map { snap -> snap.examAttempts.filter { it.userId == userId } }

    fun observeUserPayments(userId: String): Flow<List<PaymentRecord>> =
        _snapshot.map { snap -> snap.payments.filter { it.userId == userId } }

    fun observeUserCertificates(userId: String): Flow<List<CertificateRecord>> =
        _snapshot.map { snap -> snap.certificates.filter { it.userId == userId } }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        _snapshot.map { it.users.values.sortedBy { u -> u.email } }

    fun observeAllPayments(): Flow<List<PaymentRecord>> =
        _snapshot.map { it.payments }

    fun observeAllCertificates(): Flow<List<CertificateRecord>> =
        _snapshot.map { it.certificates }

    fun observeAllLabSubmissions(): Flow<List<LabSubmission>> =
        _snapshot.map { it.labSubmissions }

    fun observeAllExamAttempts(): Flow<List<ExamAttempt>> =
        _snapshot.map { it.examAttempts }

    fun observeAllMessages(): Flow<List<ContactMessage>> =
        _snapshot.map { it.contactMessages }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        _snapshot.map { it.auditLogs }

    fun observeCustomAcademies(): Flow<List<Academy>> =
        _snapshot.map { it.customAcademies }

    fun observeCustomCourses(): Flow<List<Course>> =
        _snapshot.map { it.customCourses }

    fun observePricingOverrides(): Flow<Map<String, Long>> =
        _snapshot.map { it.pricingOverrides }

    fun observeCustomCms(): Flow<List<CmsContent>> =
        _snapshot.map { it.customCms }

    fun observeCustomLessonsForCourse(courseId: String): Flow<List<CourseLesson>> =
        _snapshot.map { it.customLessonsByCourse[courseId].orEmpty() }

    fun observeAllCustomLessons(): Flow<Map<String, List<CourseLesson>>> =
        _snapshot.map { it.customLessonsByCourse }

    fun observeCustomExams(): Flow<List<Examination>> =
        _snapshot.map { it.customExams }

    fun observeCustomQuestionsForExam(examId: String): Flow<List<ExamQuestion>> =
        _snapshot.map { it.customQuestionsByExam[examId].orEmpty() }

    fun observeDeletedQuestionIdsForExam(examId: String): Flow<Set<String>> =
        _snapshot.map { it.deletedQuestionIdsByExam[examId].orEmpty().toSet() }

    fun observePlannedUnitActivities(): Flow<List<UnitLabActivity>> =
        _snapshot.map { it.plannedUnitActivities }

    fun observeUserCompletedUnitActivities(userId: String): Flow<Map<String, String>> =
        _snapshot.map { it.completedUnitActivitiesByUser[userId].orEmpty() }

    fun observeModularState(): Flow<ModularLmsStateSlice> =
        _snapshot.map { it.modularLms }

    internal fun currentModularState(): ModularLmsStateSlice = _snapshot.value.modularLms

    internal fun currentEnrollmentsForUser(userId: String): List<Enrollment> =
        _snapshot.value.enrollmentsByUser[userId].orEmpty()

    internal fun <R> mutateModular(
        actorEmail: String? = null,
        auditAction: String? = null,
        targetType: String? = null,
        targetId: String? = null,
        auditDetails: String? = null,
        transform: (LocalLmsSnapshot) -> Pair<LocalLmsSnapshot, R>
    ): R = updateSnapshot { snap ->
        val (mutated, res) = transform(snap)
        val logs = if (!actorEmail.isNullOrBlank() && !auditAction.isNullOrBlank() && !targetId.isNullOrBlank()) {
            addAuditLog(
                mutated.auditLogs,
                actorEmail,
                auditAction,
                targetType.orEmpty().ifBlank { "modular_lms" },
                targetId,
                auditDetails.orEmpty()
            )
        } else mutated.auditLogs
        mutated.copy(auditLogs = logs) to res
    }

    fun ensureUserBootstrapped(userId: String, email: String, displayName: String?): UserProfile {
        return updateSnapshot { rawSnap ->
            val snap = canonicalizeSnapshot(rawSnap)
            val users = snap.users.toMutableMap()
            val emailToKey = mutableMapOf<String, String>()
            users.forEach { (k, u) ->
                val clean = LocalAuthManager.normalizeEmail(u.email)
                if (clean.isNotBlank()) emailToKey[clean] = k
            }

            // Merge any registered LocalAuth accounts into admin users directory without creating duplicates
            localAuth.getAllAccounts().forEach { acct ->
                val cleanAcctEmail = LocalAuthManager.normalizeEmail(acct.email)
                val targetId = if (localAuth.isSuperAdminEmail(cleanAcctEmail)) {
                    LocalAuthManager.CANONICAL_SUPER_ADMIN_ID
                } else {
                    emailToKey[cleanAcctEmail] ?: acct.uid
                }
                if (!users.containsKey(targetId)) {
                    users[targetId] = UserProfile(
                        id = targetId,
                        userId = targetId,
                        fullName = acct.fullName,
                        email = cleanAcctEmail,
                        country = "Nigeria",
                        bio = if (acct.role == UserRole.SUPER_ADMIN) {
                            "Super Administrator — Debels ICT Solutions"
                        } else {
                            "Aspiring Technologist at Debels Tech Academy"
                        },
                        role = acct.role.name,
                        accountStatus = "ACTIVE",
                        streakDays = 1L,
                        achievementPoints = 50L,
                        emailNotifications = true
                    )
                    emailToKey[cleanAcctEmail] = targetId
                }
            }

            val cleanEmail = LocalAuthManager.normalizeEmail(email)
            val canonicalTargetId = when {
                localAuth.isSuperAdminEmail(cleanEmail) -> LocalAuthManager.CANONICAL_SUPER_ADMIN_ID
                cleanEmail.isNotBlank() -> emailToKey[cleanEmail] ?: userId
                else -> userId
            }
            val existing = users[canonicalTargetId]
            val localAccountRole = localAuth.getAccount(cleanEmail)?.role
            val resolvedRole = when {
                localAuth.isSuperAdminEmail(cleanEmail) -> UserRole.SUPER_ADMIN.name
                existing != null && UserRole.fromRaw(existing.role) != UserRole.SUPER_ADMIN ->
                    UserRole.fromRaw(existing.role).name
                localAccountRole != null && localAccountRole != UserRole.SUPER_ADMIN ->
                    localAccountRole.name
                else -> UserRole.STUDENT.name
            }
            val notifs = snap.notificationsByUser.toMutableMap()

            val finalProfile = if (existing == null) {
                val created = UserProfile(
                    id = canonicalTargetId,
                    userId = canonicalTargetId,
                    fullName = displayName?.takeIf { it.isNotBlank() }
                        ?: localAuth.getAccount(cleanEmail)?.fullName
                        ?: LocalAuthManager.defaultDisplayName(cleanEmail),
                    email = cleanEmail.ifBlank { "scholar@debelsacademy.com" },
                    country = "Nigeria",
                    bio = if (resolvedRole == UserRole.SUPER_ADMIN.name) {
                        "Super Administrator — Debels ICT Solutions"
                    } else {
                        "Aspiring Technologist at Debels Tech Academy"
                    },
                    role = resolvedRole,
                    accountStatus = "ACTIVE",
                    streakDays = 1L,
                    achievementPoints = 50L,
                    emailNotifications = true
                )
                users[canonicalTargetId] = created
                val userNotifs = notifs[canonicalTargetId].orEmpty().toMutableList()
                if (userNotifs.isEmpty()) {
                    userNotifs.add(
                        0,
                        NotificationItem(
                            id = "ntf_${UUID.randomUUID().toString().take(8)}",
                            userId = canonicalTargetId,
                            title = "Welcome to Debels Tech Academy",
                            message = "Your LMS portal is ready! Explore Academies A–G, complete practical labs, and take certification exams.",
                            category = "ANNOUNCEMENT",
                            unread = true
                        )
                    )
                    notifs[canonicalTargetId] = userNotifs
                }
                created
            } else {
                val updated = existing.copy(
                    id = canonicalTargetId,
                    userId = canonicalTargetId,
                    role = resolvedRole,
                    fullName = existing.fullName.ifBlank {
                        displayName?.takeIf { it.isNotBlank() } ?: LocalAuthManager.defaultDisplayName(cleanEmail)
                    }
                )
                users[canonicalTargetId] = updated
                updated
            }

            canonicalizeSnapshot(snap.copy(users = users, notificationsByUser = notifs)) to finalProfile
        }
    }

    /**
     * Merges Cloud Firestore user records into local storage non-destructively so
     * students are never lost across APK updates or reinstalls, while keeping Admin ID immutable.
     */
    fun mergeCloudUsers(cloudUsers: List<UserProfile>) {
        if (cloudUsers.isEmpty()) return
        val cloudDirectoryEntries = mutableListOf<Triple<String, String, String>>()
        updateSnapshot { snap ->
            val users = snap.users.toMutableMap()
            val emailToKey = mutableMapOf<String, String>()
            users.forEach { (k, u) ->
                val clean = LocalAuthManager.normalizeEmail(u.email)
                if (clean.isNotBlank()) emailToKey[clean] = k
            }
            var changed = false

            cloudUsers.forEach { cloud ->
                val cleanEmail = LocalAuthManager.normalizeEmail(cloud.email)
                if (cleanEmail.isBlank()) return@forEach
                val isAdmin = localAuth.isSuperAdminEmail(cleanEmail)
                val targetId = if (isAdmin) {
                    LocalAuthManager.CANONICAL_SUPER_ADMIN_ID
                } else {
                    emailToKey[cleanEmail] ?: LocalAuthManager.deterministicUid(cleanEmail)
                }
                val existing = users[targetId]
                val cloudRole = UserRole.fromRaw(cloud.role)
                val existingRole = existing?.let { UserRole.fromRaw(it.role) }
                val effectiveRole = when {
                    isAdmin -> UserRole.SUPER_ADMIN.name
                    cloudRole == UserRole.ADMIN || cloudRole == UserRole.INSTRUCTOR -> cloudRole.name
                    existingRole == UserRole.ADMIN || existingRole == UserRole.INSTRUCTOR -> existingRole.name
                    else -> UserRole.STUDENT.name
                }

                if (existing == null) {
                    users[targetId] = cloud.copy(
                        id = targetId,
                        userId = targetId,
                        email = cleanEmail,
                        role = effectiveRole,
                        fullName = cloud.fullName.ifBlank { LocalAuthManager.defaultDisplayName(cleanEmail) }
                    )
                    emailToKey[cleanEmail] = targetId
                    changed = true
                } else {
                    val merged = existing.copy(
                        id = targetId,
                        userId = targetId,
                        email = cleanEmail,
                        role = effectiveRole,
                        fullName = existing.fullName.ifBlank { cloud.fullName },
                        phone = existing.phone.ifBlank { cloud.phone },
                        country = existing.country.ifBlank { cloud.country },
                        photoUrl = existing.photoUrl ?: cloud.photoUrl,
                        accountStatus = cloud.accountStatus.ifBlank { existing.accountStatus },
                        streakDays = maxOf(existing.streakDays, cloud.streakDays),
                        achievementPoints = maxOf(existing.achievementPoints, cloud.achievementPoints)
                    )
                    if (merged != existing) {
                        users[targetId] = merged
                        changed = true
                    }
                }
                if (!isAdmin) {
                    cloudDirectoryEntries.add(Triple(cleanEmail, cloud.fullName, cloud.userId))
                }
            }

            if (changed) {
                canonicalizeSnapshot(snap.copy(users = users)) to Unit
            } else {
                snap to Unit
            }
        }
        if (cloudDirectoryEntries.isNotEmpty()) {
            localAuth.upsertDirectoryStudentsFromCloud(cloudDirectoryEntries)
        }
    }

    fun updateProfile(
        userId: String,
        email: String,
        fullName: String,
        phone: String,
        country: String,
        bio: String,
        photoUrl: String?,
        emailNotifications: Boolean
    ) {
        updateSnapshot { snap ->
            val users = snap.users.toMutableMap()
            val cur = users[userId] ?: UserProfile(
                id = userId,
                userId = userId,
                email = email,
                role = if (localAuth.isSuperAdminEmail(email)) UserRole.SUPER_ADMIN.name else UserRole.STUDENT.name
            )
            users[userId] = cur.copy(
                fullName = fullName.trim().take(100),
                phone = phone.trim().take(30),
                country = country.trim().ifBlank { "Nigeria" }.take(80),
                bio = bio.trim().take(400),
                photoUrl = photoUrl ?: cur.photoUrl,
                emailNotifications = emailNotifications
            )
            snap.copy(users = users) to Unit
        }
    }

    fun enrollInCourse(userId: String, course: Course, totalLessons: Int) {
        updateSnapshot { snap ->
            val enrMap = snap.enrollmentsByUser.toMutableMap()
            val list = enrMap[userId].orEmpty().toMutableList()
            if (list.none { it.courseId == course.id }) {
                list.add(
                    Enrollment(
                        id = "enr_${course.id}",
                        userId = userId,
                        courseId = course.id,
                        courseTitle = course.title.take(150),
                        academyId = course.academyId,
                        progressPercent = 0L,
                        completedLessonsCount = 0L,
                        totalLessonsCount = totalLessons.coerceAtLeast(1).toLong(),
                        status = "ACTIVE"
                    )
                )
                enrMap[userId] = list
                val notifs = addNotification(
                    snap.notificationsByUser,
                    userId,
                    "Enrolled: ${course.title}",
                    "You enrolled in ${course.title}. Complete all lessons, practical labs, and the final exam to qualify for certification.",
                    "ENROLLMENT"
                )
                snap.copy(enrollmentsByUser = enrMap, notificationsByUser = notifs) to Unit
            } else {
                snap to Unit
            }
        }
    }

    fun markLessonCompleted(
        userId: String,
        course: Course,
        lessonId: String,
        allLessonIds: List<String>
    ) {
        updateSnapshot { snap ->
            val progMap = snap.progressByUser.toMutableMap()
            val userProg = progMap[userId].orEmpty().toMutableList()
            val progId = "${course.id}_$lessonId"
            if (userProg.none { it.courseId == course.id && it.lessonId == lessonId }) {
                userProg.add(
                    LessonProgress(
                        id = progId,
                        userId = userId,
                        courseId = course.id,
                        lessonId = lessonId,
                        completed = true,
                        quizScorePercent = 100L
                    )
                )
                progMap[userId] = userProg
            }

            val completedIds = userProg.filter { it.courseId == course.id && it.completed }.map { it.lessonId }.toSet()
            val total = allLessonIds.size.coerceAtLeast(1)
            val completedCount = completedIds.size.coerceAtLeast(1)
            val pct = ((completedCount * 100L) / total).coerceIn(0L, 100L)

            val enrMap = snap.enrollmentsByUser.toMutableMap()
            val enrList = enrMap[userId].orEmpty().toMutableList()
            val idx = enrList.indexOfFirst { it.courseId == course.id }
            val existing = if (idx >= 0) enrList[idx] else Enrollment(
                id = "enr_${course.id}",
                userId = userId,
                courseId = course.id,
                courseTitle = course.title,
                academyId = course.academyId
            )
            val eligible = pct >= 100L && existing.examPassed
            val updated = existing.copy(
                completedLessonsCount = completedCount.toLong(),
                totalLessonsCount = total.toLong(),
                progressPercent = pct,
                lastLessonId = lessonId,
                certEligible = eligible,
                status = if (eligible) "COMPLETED" else "ACTIVE"
            )
            if (idx >= 0) enrList[idx] = updated else enrList.add(updated)
            enrMap[userId] = enrList

            val users = snap.users.toMutableMap()
            users[userId]?.let { u ->
                users[userId] = u.copy(achievementPoints = u.achievementPoints + 20L)
            }
            snap.copy(users = users, enrollmentsByUser = enrMap, progressByUser = progMap) to Unit
        }
    }

    fun submitPracticalLab(
        userId: String,
        labId: String,
        courseId: String,
        instructorId: String,
        studentName: String,
        submissionText: String,
        autoScore: Long
    ) {
        updateSnapshot { snap ->
            val subId = "lab_${userId.take(8)}_$labId"
            val subs = snap.labSubmissions.toMutableList()
            val idx = subs.indexOfFirst { it.id == subId || (it.userId == userId && it.labId == labId) }
            val record = LabSubmission(
                id = subId,
                userId = userId,
                studentName = studentName.take(120),
                labId = labId,
                courseId = courseId,
                instructorId = instructorId,
                submissionText = submissionText.take(8000),
                autoScore = autoScore.coerceIn(0L, 100L),
                instructorScore = autoScore.coerceIn(0L, 100L),
                feedback = "Automated sandbox verification score: $autoScore/100.",
                status = "SUBMITTED"
            )
            if (idx >= 0) subs[idx] = record else subs.add(0, record)

            val enrMap = snap.enrollmentsByUser.toMutableMap()
            if (autoScore >= 60L) {
                val enrList = enrMap[userId].orEmpty().toMutableList()
                val eIdx = enrList.indexOfFirst { it.courseId == courseId }
                if (eIdx >= 0) {
                    val cur = enrList[eIdx]
                    enrList[eIdx] = cur.copy(completedLabIds = (cur.completedLabIds + labId).distinct().take(50))
                    enrMap[userId] = enrList
                }
            }
            snap.copy(labSubmissions = subs, enrollmentsByUser = enrMap) to Unit
        }
    }

    fun recordExamAttempt(
        userId: String,
        exam: Examination,
        studentName: String,
        attemptNumber: Long,
        objectiveScorePercent: Long,
        finalScorePercent: Long,
        passed: Boolean,
        hasShortAnswers: Boolean,
        shortAnswersSummary: String
    ) {
        updateSnapshot { snap ->
            val attId = "att_${userId.take(8)}_${exam.id}_$attemptNumber"
            val attempts = snap.examAttempts.toMutableList()
            val attempt = ExamAttempt(
                id = attId,
                userId = userId,
                studentName = studentName.take(120),
                examId = exam.id,
                courseId = exam.courseId,
                instructorId = exam.instructorId,
                attemptNumber = attemptNumber,
                objectiveScorePercent = objectiveScorePercent.coerceIn(0L, 100L),
                finalScorePercent = finalScorePercent.coerceIn(0L, 100L),
                passed = passed,
                status = if (hasShortAnswers && !passed) "PENDING_REVIEW" else "AUTO_GRADED",
                feedback = if (passed) {
                    "Passed certification threshold (${exam.passMarkPercent}%)."
                } else {
                    "Below pass mark (${exam.passMarkPercent}%). Review materials and retry."
                },
                shortAnswersSummary = shortAnswersSummary.take(4000)
            )
            attempts.add(0, attempt)

            val enrMap = snap.enrollmentsByUser.toMutableMap()
            val enrList = enrMap[userId].orEmpty().toMutableList()
            val eIdx = enrList.indexOfFirst { it.courseId == exam.courseId }
            if (eIdx >= 0) {
                val cur = enrList[eIdx]
                val best = maxOf(cur.bestExamScore, finalScorePercent)
                val nowPassed = cur.examPassed || passed
                val eligible = cur.progressPercent >= 100L && nowPassed
                enrList[eIdx] = cur.copy(
                    examPassed = nowPassed,
                    bestExamScore = best,
                    certEligible = eligible,
                    status = if (eligible) "COMPLETED" else "ACTIVE"
                )
                enrMap[userId] = enrList
            }

            val notifs = addNotification(
                snap.notificationsByUser,
                userId,
                if (passed) "Exam Passed: ${exam.title}" else "Exam Result: ${exam.title}",
                "Score: $finalScorePercent%. ${if (passed) "You qualify for digital certification once all lessons are completed." else "Pass mark is ${exam.passMarkPercent}%."}",
                "EXAM"
            )

            snap.copy(examAttempts = attempts, enrollmentsByUser = enrMap, notificationsByUser = notifs) to Unit
        }
    }

    fun submitBankPaymentWithReceipt(
        userId: String,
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
    ): String {
        val cleanRef = reference.replace(Regex("[^A-Za-z0-9_-]"), "")
        val payId = "pay_$cleanRef"
        updateSnapshot { snap ->
            val list = snap.payments.toMutableList()
            val record = PaymentRecord(
                id = payId,
                userId = userId,
                studentName = studentName.trim().ifBlank { "Debels Scholar" }.take(120),
                studentEmail = studentEmail.trim().ifBlank { "student@debelsacademy.com" }.take(150),
                courseId = courseId,
                courseTitle = courseTitle.take(150),
                paymentType = paymentType,
                tier = tier,
                amountNgn = amountNgn.coerceAtLeast(0L),
                currency = BankPaymentConfig.CURRENCY,
                reference = cleanRef.take(120),
                channel = channel,
                bankName = BankPaymentConfig.BANK_NAME,
                accountName = BankPaymentConfig.ACCOUNT_NAME,
                accountNumber = BankPaymentConfig.ACCOUNT_NUMBER,
                payerName = payerName.trim().take(120),
                payerBank = payerBank.trim().take(100),
                transferReference = transferReference.trim().take(120),
                receiptFileName = receiptFileName.trim().ifBlank { "receipt.jpg" }.take(150),
                receiptImageBase64 = receiptImageBase64.take(450_000),
                verificationNote = "",
                status = "PENDING",
                verifiedOnBackend = false
            )
            list.add(0, record)
            val notifs = addNotification(
                snap.notificationsByUser,
                userId,
                "Payment Receipt Uploaded ($cleanRef)",
                "Your ${BankPaymentConfig.formatNgn(amountNgn)} receipt for $courseTitle was submitted for Moniepoint MFB (${BankPaymentConfig.ACCOUNT_NUMBER}) verification.",
                "PAYMENT"
            )
            snap.copy(payments = list, notificationsByUser = notifs) to payId
        }
        return payId
    }

    fun resubmitPaymentReceipt(
        paymentId: String,
        channel: String,
        payerName: String,
        payerBank: String,
        transferReference: String,
        receiptFileName: String,
        receiptImageBase64: String
    ) {
        updateSnapshot { snap ->
            val list = snap.payments.toMutableList()
            val idx = list.indexOfFirst { it.id == paymentId || "pay_${it.reference}" == paymentId }
            if (idx >= 0) {
                list[idx] = list[idx].copy(
                    channel = channel,
                    payerName = payerName.trim().take(120),
                    payerBank = payerBank.trim().take(100),
                    transferReference = transferReference.trim().take(120),
                    receiptFileName = receiptFileName.trim().ifBlank { "receipt_updated.jpg" }.take(150),
                    receiptImageBase64 = receiptImageBase64.take(450_000),
                    status = "PENDING",
                    verificationNote = "",
                    verifiedOnBackend = false
                )
            }
            snap.copy(payments = list) to Unit
        }
    }

    fun reviewBankPayment(
        actorEmail: String,
        payment: PaymentRecord,
        newStatus: String,
        verified: Boolean,
        note: String
    ) {
        val paymentId = payment.id.ifBlank { "pay_${payment.reference}" }
        updateSnapshot { snap ->
            val list = snap.payments.toMutableList()
            val idx = list.indexOfFirst { it.id == paymentId || it.reference == payment.reference }
            if (idx >= 0) {
                list[idx] = list[idx].copy(
                    status = newStatus,
                    verifiedOnBackend = verified,
                    verificationNote = note.trim().take(400)
                )
            }
            val logs = addAuditLog(
                snap.auditLogs,
                actorEmail,
                "PAYMENT_$newStatus",
                "payment",
                paymentId,
                "Updated ${payment.reference} (${BankPaymentConfig.formatNgn(payment.amountNgn)}) to $newStatus"
            )
            val notifs = if (payment.userId.isNotBlank()) {
                addNotification(
                    snap.notificationsByUser,
                    payment.userId,
                    if (newStatus == "VERIFIED") "Payment Verified: ${payment.courseTitle}" else "Payment Update: ${payment.reference}",
                    if (newStatus == "VERIFIED") {
                        "Your Moniepoint MFB payment (${payment.reference}) was verified! Open My LMS > Payments to generate your certificate."
                    } else {
                        "Your receipt (${payment.reference}) status: $newStatus. ${note.ifBlank { "" }}"
                    },
                    "PAYMENT"
                )
            } else {
                snap.notificationsByUser
            }
            snap.copy(payments = list, auditLogs = logs, notificationsByUser = notifs) to Unit
        }
    }

    fun issueCertificateAfterVerification(
        userId: String,
        studentName: String,
        course: Course,
        tier: String,
        paymentReference: String,
        certificateCode: String,
        verifyUrl: String,
        issueDate: String,
        finalScore: Long
    ): Result<CertificateRecord> {
        if (certificateCode.isBlank() || verifyUrl.isBlank()) {
            return Result.failure(IllegalStateException("Could not issue certificate, please try again"))
        }
        val snap = _snapshot.value
        val enrollment = snap.enrollmentsByUser[userId].orEmpty().firstOrNull { it.courseId == course.id }
        if (enrollment == null || enrollment.progressPercent < 100L || !enrollment.examPassed) {
            return Result.failure(IllegalStateException("Complete all course lessons and pass the final exam before certificate issuance."))
        }
        val cleanRef = paymentReference.replace(Regex("[^A-Za-z0-9_-]"), "")
        val pay = snap.payments.firstOrNull { it.reference == cleanRef || it.id == "pay_$cleanRef" }
        if (pay == null || pay.status != "VERIFIED" || !pay.verifiedOnBackend) {
            return Result.failure(IllegalStateException("Your transfer receipt must be verified by an Administrator before certificate issuance."))
        }

        val existing = snap.certificates.firstOrNull { it.userId == userId && it.courseId == course.id }
        if (existing != null && existing.verifyUrl.isNotBlank()) return Result.success(existing)

        val cleanCode = certificateCode.trim().take(100)
        val cleanUrl = verifyUrl.trim().take(500)
        val cleanDate = issueDate.trim().take(40)
        val cleanScore = finalScore.coerceIn(0L, 100L)
        val certId = "cert_${userId.take(10)}_${course.id}"
        val created = CertificateRecord(
            id = certId,
            userId = userId,
            studentName = studentName.take(120),
            courseId = course.id,
            courseName = course.title.take(150),
            academyName = course.academyName.take(120),
            certificateNumber = cleanCode,
            verificationCode = cleanCode,
            verifyUrl = cleanUrl,
            finalScore = cleanScore,
            certificateLevel = tier,
            organizationName = "DEBELS ICT SOLUTIONS",
            issuedDateText = cleanDate,
            status = "VALID",
            publicVerifiable = true,
            paymentReference = paymentReference.take(120)
        )

        updateSnapshot { cur ->
            val certs = cur.certificates.filterNot { it.id == certId }.toMutableList().apply { add(0, created) }
            val enrMap = cur.enrollmentsByUser.toMutableMap()
            val enrList = enrMap[userId].orEmpty().toMutableList()
            val eIdx = enrList.indexOfFirst { it.courseId == course.id }
            if (eIdx >= 0) {
                enrList[eIdx] = enrList[eIdx].copy(certPaid = true)
                enrMap[userId] = enrList
            }
            val notifs = addNotification(
                cur.notificationsByUser,
                userId,
                "Certificate Issued: $cleanCode",
                "Your $tier certificate for ${course.title} is ready for PDF download and QR verification.",
                "CERTIFICATE"
            )
            cur.copy(certificates = certs, enrollmentsByUser = enrMap, notificationsByUser = notifs) to Unit
        }
        return Result.success(created)
    }

    fun verifyCertificate(query: String): CertificateRecord? {
        val clean = query.trim()
        if (clean.isBlank()) return null
        return _snapshot.value.certificates.firstOrNull {
            it.publicVerifiable && (
                it.verificationCode.equals(clean, ignoreCase = true) ||
                    it.certificateNumber.equals(clean, ignoreCase = true) ||
                    it.verifyUrl.equals(clean, ignoreCase = true)
                )
        }
    }

    fun markNotificationRead(userId: String, notificationId: String) {
        updateSnapshot { snap ->
            val map = snap.notificationsByUser.toMutableMap()
            val list = map[userId].orEmpty().map {
                if (notificationId == "*" || it.id == notificationId) it.copy(unread = false) else it
            }
            map[userId] = list
            snap.copy(notificationsByUser = map) to Unit
        }
    }

    fun submitContactMessage(userId: String, senderName: String, senderEmail: String, subject: String, message: String) {
        updateSnapshot { snap ->
            val list = snap.contactMessages.toMutableList()
            list.add(
                0,
                ContactMessage(
                    id = "msg_${UUID.randomUUID().toString().take(8)}",
                    userId = userId,
                    senderName = senderName.take(100),
                    senderEmail = senderEmail.take(150),
                    subject = subject.take(150),
                    message = message.take(2000),
                    status = "NEW"
                )
            )
            snap.copy(contactMessages = list) to Unit
        }
    }

    fun updateUserRoleAndStatus(actorEmail: String, targetUserId: String, targetEmail: String, newRole: String, newStatus: String) {
        localAuth.updateRole(targetEmail, UserRole.fromRaw(newRole))
        updateSnapshot { snap ->
            val users = snap.users.toMutableMap()
            users[targetUserId]?.let { cur ->
                users[targetUserId] = cur.copy(role = newRole, accountStatus = newStatus)
            }
            val logs = addAuditLog(snap.auditLogs, actorEmail, "UPDATE_USER_ROLE", "user", targetUserId, "Set role=$newRole status=$newStatus")
            snap.copy(users = users, auditLogs = logs) to Unit
        }
    }

    fun createAcademy(actorEmail: String, code: String, title: String, description: String, topics: List<String>) {
        updateSnapshot { snap ->
            val id = "acad_${UUID.randomUUID().toString().take(8)}"
            val list = snap.customAcademies.toMutableList()
            list.add(
                Academy(
                    id = id,
                    code = code.trim().take(10),
                    title = title.trim().take(120),
                    description = description.trim().take(600),
                    iconName = "school",
                    topics = topics.take(30),
                    published = true,
                    sortOrder = 10L + list.size
                )
            )
            val logs = addAuditLog(snap.auditLogs, actorEmail, "CREATE_ACADEMY", "academy", id, "Created academy $title")
            snap.copy(customAcademies = list, auditLogs = logs) to Unit
        }
    }

    fun createCourse(
        actorEmail: String,
        actorId: String,
        academy: Academy,
        title: String,
        summary: String,
        level: String,
        durationHours: Long,
        priceNgn: Long,
        certificateTier: String,
        instructorName: String,
        courseCode: String = "",
        category: String = "",
        thumbnailUrl: String = "",
        learningObjectives: List<String> = emptyList(),
        status: String = "PUBLISHED"
    ): Course {
        return updateSnapshot { snap ->
            val id = "crs_${UUID.randomUUID().toString().take(8)}"
            val list = snap.customCourses.toMutableList()
            val course = Course(
                id = id,
                academyId = academy.id,
                academyName = academy.title,
                courseCode = courseCode.trim().ifBlank { "DTA-${200 + list.size}" }.take(24),
                title = title.trim().take(150),
                summary = summary.trim().take(1500),
                category = category.trim().ifBlank { academy.title }.take(100),
                thumbnailUrl = thumbnailUrl.trim().take(400),
                learningObjectives = learningObjectives.take(10),
                status = status.ifBlank { "PUBLISHED" },
                level = level,
                durationHours = durationHours.coerceIn(1L, 1000L),
                priceNgn = priceNgn.coerceAtLeast(0L),
                certificateTier = certificateTier,
                instructorId = actorId,
                instructorName = instructorName.ifBlank { "Debels Faculty" }.take(120),
                prerequisites = "None",
                lessonCount = 1L,
                published = status != "DRAFT" && status != "ARCHIVED"
            )
            list.add(course)
            val logs = addAuditLog(snap.auditLogs, actorEmail, "CREATE_COURSE", "course", id, "Created course $title")
            snap.copy(customCourses = list, auditLogs = logs) to course
        }
    }

    fun upsertCourseDetails(actorEmail: String, course: Course) {
        updateSnapshot { snap ->
            val list = snap.customCourses.toMutableList()
            val idx = list.indexOfFirst { it.id == course.id }
            val normalized = course.copy(
                published = course.status != "DRAFT" && course.status != "ARCHIVED"
            )
            if (idx >= 0) list[idx] = normalized else list.add(normalized)
            val logs = addAuditLog(
                snap.auditLogs,
                actorEmail,
                "UPDATE_COURSE",
                "course",
                course.id,
                "Updated course '${course.title}' (${course.status})"
            )
            snap.copy(customCourses = list, auditLogs = logs) to Unit
        }
    }

    fun updatePricingPlan(actorEmail: String, plan: PricingPlan, newPriceNgn: Long) {
        updateSnapshot { snap ->
            val overrides = snap.pricingOverrides.toMutableMap()
            overrides[plan.tier] = newPriceNgn.coerceAtLeast(0L)
            val logs = addAuditLog(snap.auditLogs, actorEmail, "UPDATE_PRICING", "pricing_plan", plan.id, "Updated ${plan.title} to ₦$newPriceNgn")
            snap.copy(pricingOverrides = overrides, auditLogs = logs) to Unit
        }
    }

    fun updateCertificateStatus(actorEmail: String, certId: String, newStatus: String, reason: String) {
        updateSnapshot { snap ->
            val list = snap.certificates.map {
                if (it.id == certId || it.certificateNumber == certId) {
                    it.copy(status = newStatus, revocationReason = reason.take(400))
                } else it
            }
            val logs = addAuditLog(snap.auditLogs, actorEmail, "CERT_STATUS_$newStatus", "certificate", certId, reason)
            snap.copy(certificates = list, auditLogs = logs) to Unit
        }
    }

    fun upsertCms(actorEmail: String, docId: String?, contentType: String, slug: String, title: String, subtitle: String, body: String) {
        updateSnapshot { snap ->
            val targetId = docId ?: "cms_${UUID.randomUUID().toString().take(8)}"
            val list = snap.customCms.toMutableList()
            val idx = list.indexOfFirst { it.id == targetId }
            val item = CmsContent(
                id = targetId,
                contentType = contentType,
                slug = slug.trim().take(100),
                title = title.trim().take(200),
                subtitle = subtitle.trim().take(300),
                body = body.trim().take(10000),
                authorName = "Super Admin",
                published = true,
                sortOrder = 20L
            )
            if (idx >= 0) list[idx] = item else list.add(0, item)
            val logs = addAuditLog(snap.auditLogs, actorEmail, "UPSERT_CMS", "cms_content", targetId, "Saved CMS item $title")
            snap.copy(customCms = list, auditLogs = logs) to Unit
        }
    }

    fun gradeLabSubmission(submissionId: String, score: Long, feedback: String) {
        updateSnapshot { snap ->
            val list = snap.labSubmissions.map {
                if (it.id == submissionId) {
                    it.copy(instructorScore = score.coerceIn(0L, 100L), feedback = feedback.trim().take(1000), status = "GRADED")
                } else it
            }
            snap.copy(labSubmissions = list) to Unit
        }
    }

    fun gradeExamAttempt(attemptId: String, finalScore: Long, passMark: Long, feedback: String) {
        updateSnapshot { snap ->
            val list = snap.examAttempts.map {
                if (it.id == attemptId) {
                    it.copy(
                        finalScorePercent = finalScore.coerceIn(0L, 100L),
                        passed = finalScore >= passMark,
                        status = "GRADED",
                        feedback = feedback.trim().take(1000)
                    )
                } else it
            }
            snap.copy(examAttempts = list) to Unit
        }
    }

    fun upsertCourseLesson(actorEmail: String, lesson: CourseLesson) {
        updateSnapshot { snap ->
            val map = snap.customLessonsByCourse.toMutableMap()
            val list = map[lesson.courseId].orEmpty().toMutableList()
            val idx = list.indexOfFirst { it.id == lesson.id }
            if (idx >= 0) list[idx] = lesson else list.add(lesson)
            map[lesson.courseId] = list.sortedBy { it.orderIndex }
            val logs = addAuditLog(
                snap.auditLogs,
                actorEmail,
                "UPSERT_LESSON",
                "course_lesson",
                lesson.id,
                "Published study note & video lesson '${lesson.title}' for ${lesson.courseId}"
            )
            snap.copy(customLessonsByCourse = map, auditLogs = logs) to Unit
        }
    }

    fun upsertExamination(actorEmail: String, exam: Examination) {
        updateSnapshot { snap ->
            val list = snap.customExams.toMutableList()
            val idx = list.indexOfFirst { it.id == exam.id || it.courseId == exam.courseId }
            if (idx >= 0) list[idx] = exam else list.add(exam)
            val logs = addAuditLog(
                snap.auditLogs,
                actorEmail,
                "UPSERT_EXAM",
                "examination",
                exam.id,
                "Configured examination '${exam.title}' (${exam.durationMinutes}m, pass ${exam.passMarkPercent}%)"
            )
            snap.copy(customExams = list, auditLogs = logs) to Unit
        }
    }

    fun addOrUpdateExamQuestion(actorEmail: String, question: ExamQuestion) {
        updateSnapshot { snap ->
            val map = snap.customQuestionsByExam.toMutableMap()
            val list = map[question.examId].orEmpty().toMutableList()
            val idx = list.indexOfFirst { it.id == question.id }
            if (idx >= 0) list[idx] = question else list.add(question)
            map[question.examId] = list

            val delMap = snap.deletedQuestionIdsByExam.toMutableMap()
            val curDel = delMap[question.examId].orEmpty().filter { it != question.id }
            delMap[question.examId] = curDel

            val logs = addAuditLog(
                snap.auditLogs,
                actorEmail,
                "UPSERT_EXAM_QUESTION",
                "exam_question",
                question.id,
                "Saved exam question for ${question.examId}: ${question.prompt.take(80)}"
            )
            snap.copy(customQuestionsByExam = map, deletedQuestionIdsByExam = delMap, auditLogs = logs) to Unit
        }
    }

    fun deleteExamQuestion(actorEmail: String, examId: String, questionId: String) {
        updateSnapshot { snap ->
            val map = snap.customQuestionsByExam.toMutableMap()
            map[examId] = map[examId].orEmpty().filter { it.id != questionId }
            val delMap = snap.deletedQuestionIdsByExam.toMutableMap()
            delMap[examId] = (delMap[examId].orEmpty() + questionId).distinct()
            val logs = addAuditLog(
                snap.auditLogs,
                actorEmail,
                "DELETE_EXAM_QUESTION",
                "exam_question",
                questionId,
                "Removed question $questionId from $examId"
            )
            snap.copy(customQuestionsByExam = map, deletedQuestionIdsByExam = delMap, auditLogs = logs) to Unit
        }
    }

    fun upsertUnitLabActivity(actorEmail: String, activity: UnitLabActivity) {
        updateSnapshot { snap ->
            val list = snap.plannedUnitActivities.toMutableList()
            val idx = list.indexOfFirst {
                it.id == activity.id || (it.courseId == activity.courseId && it.unitId == activity.unitId && it.activityNumber == activity.activityNumber)
            }
            if (idx >= 0) list[idx] = activity else list.add(activity)
            val logs = addAuditLog(
                snap.auditLogs,
                actorEmail,
                "PLAN_UNIT_LAB",
                "unit_lab_activity",
                activity.id,
                "Planned Activity #${activity.activityNumber} ('${activity.title}') for ${activity.unitTitle}"
            )
            snap.copy(plannedUnitActivities = list, auditLogs = logs) to Unit
        }
    }

    fun completeUnitLabActivity(userId: String, activity: UnitLabActivity, responseText: String): Boolean {
        return updateSnapshot { snap ->
            val map = snap.completedUnitActivitiesByUser.toMutableMap()
            val userMap = map[userId].orEmpty().toMutableMap()
            val isNewCompletion = !userMap.containsKey(activity.id)
            userMap[activity.id] = responseText.take(2000)
            map[userId] = userMap

            val users = snap.users.toMutableMap()
            if (isNewCompletion) {
                users[userId]?.let { u ->
                    users[userId] = u.copy(achievementPoints = u.achievementPoints + 5L)
                }
            }
            snap.copy(completedUnitActivitiesByUser = map, users = users) to isNewCompletion
        }
    }

    private fun addNotification(
        map: Map<String, List<NotificationItem>>,
        userId: String,
        title: String,
        message: String,
        category: String
    ): Map<String, List<NotificationItem>> {
        val next = map.toMutableMap()
        val list = next[userId].orEmpty().toMutableList()
        list.add(
            0,
            NotificationItem(
                id = "ntf_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                title = title.take(150),
                message = message.take(600),
                category = category,
                unread = true
            )
        )
        next[userId] = list
        return next
    }

    private fun addAuditLog(
        logs: List<AuditLog>,
        actorEmail: String,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ): List<AuditLog> {
        val next = logs.toMutableList()
        next.add(
            0,
            AuditLog(
                id = "log_${UUID.randomUUID().toString().take(8)}",
                actorId = LocalAuthManager.deterministicUid(actorEmail),
                actorEmail = actorEmail.ifBlank { "admin@debelsacademy.com" },
                action = action.take(100),
                targetType = targetType.take(80),
                targetId = targetId.take(128),
                details = details.take(1000)
            )
        )
        return next.take(200)
    }

    private fun <R> updateSnapshot(block: (LocalLmsSnapshot) -> Pair<LocalLmsSnapshot, R>): R {
        synchronized(lock) {
            val (next, result) = block(_snapshot.value)
            _snapshot.value = next
            saveToDisk(next)
            return result
        }
    }

    private fun saveToDisk(snap: LocalLmsSnapshot) {
        runCatching {
            val root = JSONObject()
            val usersObj = JSONObject()
            snap.users.forEach { (k, u) ->
                usersObj.put(
                    k,
                    JSONObject().apply {
                        put("userId", u.userId)
                        put("fullName", u.fullName)
                        put("email", u.email)
                        put("phone", u.phone)
                        put("country", u.country)
                        put("photoUrl", u.photoUrl ?: "")
                        put("bio", u.bio ?: "")
                        put("role", u.role)
                        put("accountStatus", u.accountStatus)
                        put("streakDays", u.streakDays)
                        put("achievementPoints", u.achievementPoints)
                        put("emailNotifications", u.emailNotifications)
                    }
                )
            }
            root.put("users", usersObj)

            val enrObj = JSONObject()
            snap.enrollmentsByUser.forEach { (uid, list) ->
                val arr = JSONArray()
                list.forEach { e ->
                    arr.put(
                        JSONObject().apply {
                            put("id", e.id)
                            put("userId", e.userId)
                            put("courseId", e.courseId)
                            put("courseTitle", e.courseTitle)
                            put("academyId", e.academyId)
                            put("progressPercent", e.progressPercent)
                            put("completedLessonsCount", e.completedLessonsCount)
                            put("totalLessonsCount", e.totalLessonsCount)
                            put("completedLabIds", JSONArray(e.completedLabIds))
                            put("lastLessonId", e.lastLessonId)
                            put("examPassed", e.examPassed)
                            put("bestExamScore", e.bestExamScore)
                            put("certEligible", e.certEligible)
                            put("certPaid", e.certPaid)
                            put("status", e.status)
                        }
                    )
                }
                enrObj.put(uid, arr)
            }
            root.put("enrollmentsByUser", enrObj)

            val progObj = JSONObject()
            snap.progressByUser.forEach { (uid, list) ->
                val arr = JSONArray()
                list.forEach { p ->
                    arr.put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("userId", p.userId)
                            put("courseId", p.courseId)
                            put("lessonId", p.lessonId)
                            put("completed", p.completed)
                            put("quizScorePercent", p.quizScorePercent)
                        }
                    )
                }
                progObj.put(uid, arr)
            }
            root.put("progressByUser", progObj)

            val notifObj = JSONObject()
            snap.notificationsByUser.forEach { (uid, list) ->
                val arr = JSONArray()
                list.forEach { n ->
                    arr.put(
                        JSONObject().apply {
                            put("id", n.id)
                            put("userId", n.userId)
                            put("title", n.title)
                            put("message", n.message)
                            put("category", n.category)
                            put("unread", n.unread)
                        }
                    )
                }
                notifObj.put(uid, arr)
            }
            root.put("notificationsByUser", notifObj)

            val labsArr = JSONArray()
            snap.labSubmissions.forEach { l ->
                labsArr.put(
                    JSONObject().apply {
                        put("id", l.id)
                        put("userId", l.userId)
                        put("studentName", l.studentName)
                        put("labId", l.labId)
                        put("courseId", l.courseId)
                        put("instructorId", l.instructorId)
                        put("submissionText", l.submissionText)
                        put("autoScore", l.autoScore)
                        put("instructorScore", l.instructorScore)
                        put("feedback", l.feedback)
                        put("status", l.status)
                    }
                )
            }
            root.put("labSubmissions", labsArr)

            val examsArr = JSONArray()
            snap.examAttempts.forEach { a ->
                examsArr.put(
                    JSONObject().apply {
                        put("id", a.id)
                        put("userId", a.userId)
                        put("studentName", a.studentName)
                        put("examId", a.examId)
                        put("courseId", a.courseId)
                        put("instructorId", a.instructorId)
                        put("attemptNumber", a.attemptNumber)
                        put("objectiveScorePercent", a.objectiveScorePercent)
                        put("finalScorePercent", a.finalScorePercent)
                        put("passed", a.passed)
                        put("status", a.status)
                        put("feedback", a.feedback)
                        put("shortAnswersSummary", a.shortAnswersSummary)
                    }
                )
            }
            root.put("examAttempts", examsArr)

            val payArr = JSONArray()
            snap.payments.forEach { p ->
                payArr.put(
                    JSONObject().apply {
                        put("id", p.id)
                        put("userId", p.userId)
                        put("studentName", p.studentName)
                        put("studentEmail", p.studentEmail)
                        put("courseId", p.courseId)
                        put("courseTitle", p.courseTitle)
                        put("paymentType", p.paymentType)
                        put("tier", p.tier)
                        put("amountNgn", p.amountNgn)
                        put("currency", p.currency)
                        put("reference", p.reference)
                        put("channel", p.channel)
                        put("payerName", p.payerName)
                        put("payerBank", p.payerBank)
                        put("transferReference", p.transferReference)
                        put("receiptFileName", p.receiptFileName)
                        put("receiptImageBase64", p.receiptImageBase64)
                        put("verificationNote", p.verificationNote)
                        put("status", p.status)
                        put("verifiedOnBackend", p.verifiedOnBackend)
                    }
                )
            }
            root.put("payments", payArr)

            val certArr = JSONArray()
            snap.certificates.forEach { c ->
                certArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("userId", c.userId)
                        put("studentName", c.studentName)
                        put("courseId", c.courseId)
                        put("courseName", c.courseName)
                        put("academyName", c.academyName)
                        put("certificateNumber", c.certificateNumber)
                        put("verificationCode", c.verificationCode)
                        put("verifyUrl", c.verifyUrl)
                        put("finalScore", c.finalScore)
                        put("certificateLevel", c.certificateLevel)
                        put("issuedDateText", c.issuedDateText)
                        put("status", c.status)
                        put("revocationReason", c.revocationReason)
                        put("publicVerifiable", c.publicVerifiable)
                        put("paymentReference", c.paymentReference)
                    }
                )
            }
            root.put("certificates", certArr)

            val acadArr = JSONArray()
            snap.customAcademies.forEach { a ->
                acadArr.put(
                    JSONObject().apply {
                        put("id", a.id)
                        put("code", a.code)
                        put("title", a.title)
                        put("description", a.description)
                        put("iconName", a.iconName)
                        put("topics", JSONArray(a.topics))
                        put("sortOrder", a.sortOrder)
                    }
                )
            }
            root.put("customAcademies", acadArr)

            val courseArr = JSONArray()
            snap.customCourses.forEach { c ->
                courseArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("academyId", c.academyId)
                        put("academyName", c.academyName)
                        put("courseCode", c.courseCode)
                        put("title", c.title)
                        put("summary", c.summary)
                        put("category", c.category)
                        put("thumbnailUrl", c.thumbnailUrl)
                        put("learningObjectives", JSONArray(c.learningObjectives))
                        put("status", c.status)
                        put("level", c.level)
                        put("durationHours", c.durationHours)
                        put("priceNgn", c.priceNgn)
                        put("certificateTier", c.certificateTier)
                        put("instructorId", c.instructorId)
                        put("instructorName", c.instructorName)
                        put("prerequisites", c.prerequisites)
                        put("lessonCount", c.lessonCount)
                        put("published", c.published)
                    }
                )
            }
            root.put("customCourses", courseArr)

            val priceObj = JSONObject()
            snap.pricingOverrides.forEach { (k, v) -> priceObj.put(k, v) }
            root.put("pricingOverrides", priceObj)

            val cmsArr = JSONArray()
            snap.customCms.forEach { c ->
                cmsArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("contentType", c.contentType)
                        put("slug", c.slug)
                        put("title", c.title)
                        put("subtitle", c.subtitle)
                        put("body", c.body)
                        put("authorName", c.authorName)
                    }
                )
            }
            root.put("customCms", cmsArr)

            val msgArr = JSONArray()
            snap.contactMessages.forEach { m ->
                msgArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("userId", m.userId)
                        put("senderName", m.senderName)
                        put("senderEmail", m.senderEmail)
                        put("subject", m.subject)
                        put("message", m.message)
                        put("status", m.status)
                    }
                )
            }
            root.put("contactMessages", msgArr)

            val logArr = JSONArray()
            snap.auditLogs.forEach { l ->
                logArr.put(
                    JSONObject().apply {
                        put("id", l.id)
                        put("actorId", l.actorId)
                        put("actorEmail", l.actorEmail)
                        put("action", l.action)
                        put("targetType", l.targetType)
                        put("targetId", l.targetId)
                        put("details", l.details)
                    }
                )
            }
            root.put("auditLogs", logArr)

            val lessonsObj = JSONObject()
            snap.customLessonsByCourse.forEach { (cid, list) ->
                val arr = JSONArray()
                list.forEach { l ->
                    arr.put(
                        JSONObject().apply {
                            put("id", l.id)
                            put("courseId", l.courseId)
                            put("sectionTitle", l.sectionTitle)
                            put("title", l.title)
                            put("contentType", l.contentType)
                            put("bodyMarkdown", l.bodyMarkdown)
                            put("codeSnippet", l.codeSnippet)
                            put("videoUrl", l.videoUrl)
                            put("attachmentName", l.attachmentName)
                            put("durationMinutes", l.durationMinutes)
                            put("orderIndex", l.orderIndex)
                            put("published", l.published)
                        }
                    )
                }
                lessonsObj.put(cid, arr)
            }
            root.put("customLessonsByCourse", lessonsObj)

            val customExamArr = JSONArray()
            snap.customExams.forEach { ex ->
                customExamArr.put(
                    JSONObject().apply {
                        put("id", ex.id)
                        put("courseId", ex.courseId)
                        put("instructorId", ex.instructorId)
                        put("title", ex.title)
                        put("durationMinutes", ex.durationMinutes)
                        put("passMarkPercent", ex.passMarkPercent)
                        put("maxAttempts", ex.maxAttempts)
                        put("randomizeQuestions", ex.randomizeQuestions)
                        put("randomizeOptions", ex.randomizeOptions)
                        put("scheduledAtText", ex.scheduledAtText)
                        put("published", ex.published)
                    }
                )
            }
            root.put("customExams", customExamArr)

            val customQObj = JSONObject()
            snap.customQuestionsByExam.forEach { (eid, list) ->
                val arr = JSONArray()
                list.forEach { q ->
                    arr.put(
                        JSONObject().apply {
                            put("id", q.id)
                            put("examId", q.examId)
                            put("prompt", q.prompt)
                            put("questionType", q.questionType)
                            put("options", JSONArray(q.options))
                            put("correctOptionIndex", q.correctOptionIndex)
                            put("correctAnswerText", q.correctAnswerText)
                            put("points", q.points)
                            put("published", q.published)
                        }
                    )
                }
                customQObj.put(eid, arr)
            }
            root.put("customQuestionsByExam", customQObj)

            val delQObj = JSONObject()
            snap.deletedQuestionIdsByExam.forEach { (eid, list) ->
                delQObj.put(eid, JSONArray(list))
            }
            root.put("deletedQuestionIdsByExam", delQObj)

            val plannedActsArr = JSONArray()
            snap.plannedUnitActivities.forEach { act ->
                plannedActsArr.put(
                    JSONObject().apply {
                        put("id", act.id)
                        put("courseId", act.courseId)
                        put("unitId", act.unitId)
                        put("unitTitle", act.unitTitle)
                        put("activityNumber", act.activityNumber)
                        put("title", act.title)
                        put("instruction", act.instruction)
                        put("starterPrompt", act.starterPrompt)
                        put("expectedKeyword", act.expectedKeyword)
                        put("domain", act.domain)
                        put("adminPlanned", act.adminPlanned)
                        put("published", act.published)
                    }
                )
            }
            root.put("plannedUnitActivities", plannedActsArr)

            val compActsObj = JSONObject()
            snap.completedUnitActivitiesByUser.forEach { (uid, m) ->
                val userObj = JSONObject()
                m.forEach { (aid, resp) -> userObj.put(aid, resp) }
                compActsObj.put(uid, userObj)
            }
            root.put("completedUnitActivitiesByUser", compActsObj)

            ModularJsonCodec.writeModularSlice(root, snap.modularLms)

            val serializedJson = root.toString()
            val sealedPayload = AppSecurityHardening.wrapSealedJson(serializedJson)
            val durablePayload = AppSecurityHardening.wrapDurableJson(serializedJson)

            // Rotate previous clean snapshot to .bak and commit atomically via temp file
            val tmpMain = File(appContext.filesDir, "${storeFile.name}.tmp")
            tmpMain.writeText(sealedPayload)
            if (storeFile.exists() && storeFile.length() > 0L) {
                runCatching { storeFile.copyTo(backupStoreFile, overwrite = true) }
            }
            if (!tmpMain.renameTo(storeFile)) {
                storeFile.writeText(sealedPayload)
                tmpMain.delete()
            }

            val tmpDurable = File(appContext.filesDir, "${durableStoreFile.name}.tmp")
            tmpDurable.writeText(durablePayload)
            if (!tmpDurable.renameTo(durableStoreFile)) {
                durableStoreFile.writeText(durablePayload)
                tmpDurable.delete()
            }

            vaultPrefs.edit().putBoolean("lms_vault_sealed_v1", true).commit()
        }
    }

    private fun loadFromDisk(): LocalLmsSnapshot {
        val allowLegacy = !vaultPrefs.getBoolean("lms_vault_sealed_v1", false)
        val candidates = listOf(storeFile, backupStoreFile, durableStoreFile)
        var recoveredSnapshot: LocalLmsSnapshot? = null
        var loadedFromBackupOrLegacy = false

        for ((index, candidate) in candidates.withIndex()) {
            if (!candidate.exists() || candidate.length() == 0L) continue
            val candidateRaw = runCatching { candidate.readText() }.getOrNull() ?: continue
            val allowPlain = allowLegacy && index == 0
            val unwrappedJson = AppSecurityHardening.unwrapSealedJson(candidateRaw, allowLegacyPlaintext = allowPlain)
                ?: continue
            val parsed = runCatching { parseSnapshotJson(JSONObject(unwrappedJson)) }.getOrNull()
            if (parsed != null) {
                recoveredSnapshot = parsed
                loadedFromBackupOrLegacy = index > 0 || (allowPlain && candidateRaw.trimStart().startsWith("{"))
                break
            }
        }

        val canonical = canonicalizeSnapshot(recoveredSnapshot ?: LocalLmsSnapshot())
        if (loadedFromBackupOrLegacy || (recoveredSnapshot != null && canonical != recoveredSnapshot)) {
            saveToDisk(canonical)
        }
        return canonical
    }

    private fun parseSnapshotJson(root: JSONObject): LocalLmsSnapshot {

            val users = mutableMapOf<String, UserProfile>()
            root.optJSONObject("users")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val u = obj.optJSONObject(k) ?: continue
                    val storedEmail = u.optString("email", "")
                    val storedRole = UserRole.fromRaw(u.optString("role", UserRole.STUDENT.name))
                    val cleanRole = when {
                        localAuth.isSuperAdminEmail(storedEmail) -> UserRole.SUPER_ADMIN.name
                        storedRole == UserRole.SUPER_ADMIN -> UserRole.STUDENT.name
                        else -> storedRole.name
                    }
                    users[k] = UserProfile(
                        id = k,
                        userId = u.optString("userId", k),
                        fullName = u.optString("fullName", "Debels Scholar"),
                        email = storedEmail,
                        phone = u.optString("phone", ""),
                        country = u.optString("country", "Nigeria"),
                        photoUrl = u.optString("photoUrl", "").ifBlank { null },
                        bio = u.optString("bio", "").ifBlank { null },
                        role = cleanRole,
                        accountStatus = u.optString("accountStatus", "ACTIVE"),
                        streakDays = u.optLong("streakDays", 1L),
                        achievementPoints = u.optLong("achievementPoints", 50L),
                        emailNotifications = u.optBoolean("emailNotifications", true)
                    )
                }
            }

            val enrollmentsByUser = mutableMapOf<String, List<Enrollment>>()
            root.optJSONObject("enrollmentsByUser")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val uid = keys.next()
                    val arr = obj.optJSONArray(uid) ?: continue
                    val list = mutableListOf<Enrollment>()
                    for (i in 0 until arr.length()) {
                        val e = arr.optJSONObject(i) ?: continue
                        val labs = mutableListOf<String>()
                        e.optJSONArray("completedLabIds")?.let { lArr ->
                            for (j in 0 until lArr.length()) labs.add(lArr.optString(j))
                        }
                        list.add(
                            Enrollment(
                                id = e.optString("id"),
                                userId = e.optString("userId", uid),
                                courseId = e.optString("courseId"),
                                courseTitle = e.optString("courseTitle"),
                                academyId = e.optString("academyId"),
                                progressPercent = e.optLong("progressPercent", 0L),
                                completedLessonsCount = e.optLong("completedLessonsCount", 0L),
                                totalLessonsCount = e.optLong("totalLessonsCount", 1L),
                                completedLabIds = labs,
                                lastLessonId = e.optString("lastLessonId"),
                                examPassed = e.optBoolean("examPassed", false),
                                bestExamScore = e.optLong("bestExamScore", 0L),
                                certEligible = e.optBoolean("certEligible", false),
                                certPaid = e.optBoolean("certPaid", false),
                                status = e.optString("status", "ACTIVE")
                            )
                        )
                    }
                    enrollmentsByUser[uid] = list
                }
            }

            val progressByUser = mutableMapOf<String, List<LessonProgress>>()
            root.optJSONObject("progressByUser")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val uid = keys.next()
                    val arr = obj.optJSONArray(uid) ?: continue
                    val list = mutableListOf<LessonProgress>()
                    for (i in 0 until arr.length()) {
                        val p = arr.optJSONObject(i) ?: continue
                        list.add(
                            LessonProgress(
                                id = p.optString("id"),
                                userId = p.optString("userId", uid),
                                courseId = p.optString("courseId"),
                                lessonId = p.optString("lessonId"),
                                completed = p.optBoolean("completed", false),
                                quizScorePercent = p.optLong("quizScorePercent", 100L)
                            )
                        )
                    }
                    progressByUser[uid] = list
                }
            }

            val notificationsByUser = mutableMapOf<String, List<NotificationItem>>()
            root.optJSONObject("notificationsByUser")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val uid = keys.next()
                    val arr = obj.optJSONArray(uid) ?: continue
                    val list = mutableListOf<NotificationItem>()
                    for (i in 0 until arr.length()) {
                        val n = arr.optJSONObject(i) ?: continue
                        list.add(
                            NotificationItem(
                                id = n.optString("id"),
                                userId = n.optString("userId", uid),
                                title = n.optString("title"),
                                message = n.optString("message"),
                                category = n.optString("category", "ANNOUNCEMENT"),
                                unread = n.optBoolean("unread", true)
                            )
                        )
                    }
                    notificationsByUser[uid] = list
                }
            }

            val labSubmissions = mutableListOf<LabSubmission>()
            root.optJSONArray("labSubmissions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val l = arr.optJSONObject(i) ?: continue
                    labSubmissions.add(
                        LabSubmission(
                            id = l.optString("id"),
                            userId = l.optString("userId"),
                            studentName = l.optString("studentName"),
                            labId = l.optString("labId"),
                            courseId = l.optString("courseId"),
                            instructorId = l.optString("instructorId"),
                            submissionText = l.optString("submissionText"),
                            autoScore = l.optLong("autoScore", 0L),
                            instructorScore = l.optLong("instructorScore", 0L),
                            feedback = l.optString("feedback"),
                            status = l.optString("status", "SUBMITTED")
                        )
                    )
                }
            }

            val examAttempts = mutableListOf<ExamAttempt>()
            root.optJSONArray("examAttempts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.optJSONObject(i) ?: continue
                    examAttempts.add(
                        ExamAttempt(
                            id = a.optString("id"),
                            userId = a.optString("userId"),
                            studentName = a.optString("studentName"),
                            examId = a.optString("examId"),
                            courseId = a.optString("courseId"),
                            instructorId = a.optString("instructorId"),
                            attemptNumber = a.optLong("attemptNumber", 1L),
                            objectiveScorePercent = a.optLong("objectiveScorePercent", 0L),
                            finalScorePercent = a.optLong("finalScorePercent", 0L),
                            passed = a.optBoolean("passed", false),
                            status = a.optString("status", "AUTO_GRADED"),
                            feedback = a.optString("feedback"),
                            shortAnswersSummary = a.optString("shortAnswersSummary")
                        )
                    )
                }
            }

            val payments = mutableListOf<PaymentRecord>()
            root.optJSONArray("payments")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    payments.add(
                        PaymentRecord(
                            id = p.optString("id"),
                            userId = p.optString("userId"),
                            studentName = p.optString("studentName"),
                            studentEmail = p.optString("studentEmail"),
                            courseId = p.optString("courseId"),
                            courseTitle = p.optString("courseTitle"),
                            paymentType = p.optString("paymentType", "CERTIFICATION"),
                            tier = p.optString("tier", "STANDARD"),
                            amountNgn = p.optLong("amountNgn", 1500L),
                            currency = p.optString("currency", "NGN"),
                            reference = p.optString("reference"),
                            channel = p.optString("channel", BankPaymentConfig.CHANNEL_BANK_TRANSFER),
                            payerName = p.optString("payerName"),
                            payerBank = p.optString("payerBank"),
                            transferReference = p.optString("transferReference"),
                            receiptFileName = p.optString("receiptFileName"),
                            receiptImageBase64 = p.optString("receiptImageBase64"),
                            verificationNote = p.optString("verificationNote"),
                            status = p.optString("status", "PENDING"),
                            verifiedOnBackend = p.optBoolean("verifiedOnBackend", false)
                        )
                    )
                }
            }

            val certificates = mutableListOf<CertificateRecord>()
            root.optJSONArray("certificates")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    certificates.add(
                        CertificateRecord(
                            id = c.optString("id"),
                            userId = c.optString("userId"),
                            studentName = c.optString("studentName"),
                            courseId = c.optString("courseId"),
                            courseName = c.optString("courseName"),
                            academyName = c.optString("academyName"),
                            certificateNumber = c.optString("certificateNumber"),
                            verificationCode = c.optString("verificationCode"),
                            verifyUrl = c.optString("verifyUrl"),
                            finalScore = c.optLong("finalScore", 0L),
                            certificateLevel = c.optString("certificateLevel", "STANDARD"),
                            issuedDateText = c.optString("issuedDateText"),
                            status = c.optString("status", "VALID"),
                            revocationReason = c.optString("revocationReason"),
                            publicVerifiable = c.optBoolean("publicVerifiable", true),
                            paymentReference = c.optString("paymentReference")
                        )
                    )
                }
            }

            val customAcademies = mutableListOf<Academy>()
            root.optJSONArray("customAcademies")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.optJSONObject(i) ?: continue
                    val topics = mutableListOf<String>()
                    a.optJSONArray("topics")?.let { tArr ->
                        for (j in 0 until tArr.length()) topics.add(tArr.optString(j))
                    }
                    customAcademies.add(
                        Academy(
                            id = a.optString("id"),
                            code = a.optString("code"),
                            title = a.optString("title"),
                            description = a.optString("description"),
                            iconName = a.optString("iconName", "school"),
                            topics = topics,
                            published = true,
                            sortOrder = a.optLong("sortOrder", 10L)
                        )
                    )
                }
            }

            val customCourses = mutableListOf<Course>()
            root.optJSONArray("customCourses")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    val objs = mutableListOf<String>()
                    c.optJSONArray("learningObjectives")?.let { oArr ->
                        for (j in 0 until oArr.length()) objs.add(oArr.optString(j))
                    }
                    val statusVal = c.optString("status", "PUBLISHED")
                    customCourses.add(
                        Course(
                            id = c.optString("id"),
                            academyId = c.optString("academyId"),
                            academyName = c.optString("academyName"),
                            courseCode = c.optString("courseCode"),
                            title = c.optString("title"),
                            summary = c.optString("summary"),
                            category = c.optString("category"),
                            thumbnailUrl = c.optString("thumbnailUrl"),
                            learningObjectives = objs,
                            status = statusVal,
                            level = c.optString("level", "BEGINNER"),
                            durationHours = c.optLong("durationHours", 20L),
                            priceNgn = c.optLong("priceNgn", 0L),
                            certificateTier = c.optString("certificateTier", "STANDARD"),
                            instructorId = c.optString("instructorId"),
                            instructorName = c.optString("instructorName"),
                            prerequisites = c.optString("prerequisites", "None"),
                            lessonCount = c.optLong("lessonCount", 4L),
                            published = c.optBoolean("published", statusVal == "PUBLISHED")
                        )
                    )
                }
            }

            val pricingOverrides = mutableMapOf<String, Long>()
            root.optJSONObject("pricingOverrides")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    pricingOverrides[k] = obj.optLong(k)
                }
            }

            val customCms = mutableListOf<CmsContent>()
            root.optJSONArray("customCms")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val c = arr.optJSONObject(i) ?: continue
                    customCms.add(
                        CmsContent(
                            id = c.optString("id"),
                            contentType = c.optString("contentType", "ANNOUNCEMENT"),
                            slug = c.optString("slug"),
                            title = c.optString("title"),
                            subtitle = c.optString("subtitle"),
                            body = c.optString("body"),
                            authorName = c.optString("authorName", "Super Admin"),
                            published = true
                        )
                    )
                }
            }

            val contactMessages = mutableListOf<ContactMessage>()
            root.optJSONArray("contactMessages")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val m = arr.optJSONObject(i) ?: continue
                    contactMessages.add(
                        ContactMessage(
                            id = m.optString("id"),
                            userId = m.optString("userId"),
                            senderName = m.optString("senderName"),
                            senderEmail = m.optString("senderEmail"),
                            subject = m.optString("subject"),
                            message = m.optString("message"),
                            status = m.optString("status", "NEW")
                        )
                    )
                }
            }

            val auditLogs = mutableListOf<AuditLog>()
            root.optJSONArray("auditLogs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val l = arr.optJSONObject(i) ?: continue
                    auditLogs.add(
                        AuditLog(
                            id = l.optString("id"),
                            actorId = l.optString("actorId"),
                            actorEmail = l.optString("actorEmail"),
                            action = l.optString("action"),
                            targetType = l.optString("targetType"),
                            targetId = l.optString("targetId"),
                            details = l.optString("details")
                        )
                    )
                }
            }

            val customLessonsByCourse = mutableMapOf<String, List<CourseLesson>>()
            root.optJSONObject("customLessonsByCourse")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val cid = keys.next()
                    val arr = obj.optJSONArray(cid) ?: continue
                    val list = mutableListOf<CourseLesson>()
                    for (i in 0 until arr.length()) {
                        val l = arr.optJSONObject(i) ?: continue
                        list.add(
                            CourseLesson(
                                id = l.optString("id"),
                                courseId = l.optString("courseId", cid),
                                sectionTitle = l.optString("sectionTitle"),
                                title = l.optString("title"),
                                contentType = l.optString("contentType", "VIDEO"),
                                bodyMarkdown = l.optString("bodyMarkdown"),
                                codeSnippet = l.optString("codeSnippet"),
                                videoUrl = l.optString("videoUrl"),
                                attachmentName = l.optString("attachmentName"),
                                durationMinutes = l.optLong("durationMinutes", 20L),
                                orderIndex = l.optLong("orderIndex", (i + 1).toLong()),
                                published = l.optBoolean("published", true)
                            )
                        )
                    }
                    customLessonsByCourse[cid] = list
                }
            }

            val customExams = mutableListOf<Examination>()
            root.optJSONArray("customExams")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val ex = arr.optJSONObject(i) ?: continue
                    customExams.add(
                        Examination(
                            id = ex.optString("id"),
                            courseId = ex.optString("courseId"),
                            instructorId = ex.optString("instructorId"),
                            title = ex.optString("title"),
                            durationMinutes = ex.optLong("durationMinutes", 30L),
                            passMarkPercent = ex.optLong("passMarkPercent", 70L),
                            maxAttempts = ex.optLong("maxAttempts", 5L),
                            randomizeQuestions = ex.optBoolean("randomizeQuestions", true),
                            randomizeOptions = ex.optBoolean("randomizeOptions", true),
                            scheduledAtText = ex.optString("scheduledAtText", "On-Demand"),
                            published = ex.optBoolean("published", true)
                        )
                    )
                }
            }

            val customQuestionsByExam = mutableMapOf<String, List<ExamQuestion>>()
            root.optJSONObject("customQuestionsByExam")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val eid = keys.next()
                    val arr = obj.optJSONArray(eid) ?: continue
                    val list = mutableListOf<ExamQuestion>()
                    for (i in 0 until arr.length()) {
                        val q = arr.optJSONObject(i) ?: continue
                        val opts = mutableListOf<String>()
                        q.optJSONArray("options")?.let { oArr ->
                            for (j in 0 until oArr.length()) opts.add(oArr.optString(j))
                        }
                        list.add(
                            ExamQuestion(
                                id = q.optString("id"),
                                examId = q.optString("examId", eid),
                                prompt = q.optString("prompt"),
                                questionType = q.optString("questionType", "MCQ"),
                                options = opts,
                                correctOptionIndex = q.optLong("correctOptionIndex", 0L),
                                correctAnswerText = q.optString("correctAnswerText"),
                                points = q.optLong("points", 20L),
                                published = q.optBoolean("published", true)
                            )
                        )
                    }
                    customQuestionsByExam[eid] = list
                }
            }

            val deletedQuestionIdsByExam = mutableMapOf<String, List<String>>()
            root.optJSONObject("deletedQuestionIdsByExam")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val eid = keys.next()
                    val arr = obj.optJSONArray(eid) ?: continue
                    val list = mutableListOf<String>()
                    for (i in 0 until arr.length()) list.add(arr.optString(i))
                    deletedQuestionIdsByExam[eid] = list
                }
            }

            val plannedUnitActivities = mutableListOf<UnitLabActivity>()
            root.optJSONArray("plannedUnitActivities")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val a = arr.optJSONObject(i) ?: continue
                    plannedUnitActivities.add(
                        UnitLabActivity(
                            id = a.optString("id"),
                            courseId = a.optString("courseId"),
                            unitId = a.optString("unitId"),
                            unitTitle = a.optString("unitTitle"),
                            activityNumber = a.optLong("activityNumber", 1L),
                            title = a.optString("title"),
                            instruction = a.optString("instruction"),
                            starterPrompt = a.optString("starterPrompt"),
                            expectedKeyword = a.optString("expectedKeyword"),
                            domain = a.optString("domain", "PROGRAMMING"),
                            adminPlanned = a.optBoolean("adminPlanned", true),
                            published = a.optBoolean("published", true)
                        )
                    )
                }
            }

            val completedUnitActivitiesByUser = mutableMapOf<String, Map<String, String>>()
            root.optJSONObject("completedUnitActivitiesByUser")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val uid = keys.next()
                    val userObj = obj.optJSONObject(uid) ?: continue
                    val m = mutableMapOf<String, String>()
                    val actKeys = userObj.keys()
                    while (actKeys.hasNext()) {
                        val aid = actKeys.next()
                        m[aid] = userObj.optString(aid)
                    }
                    completedUnitActivitiesByUser[uid] = m
                }
            }

            val modularLms = ModularJsonCodec.readModularSlice(root)

            return LocalLmsSnapshot(
                users = users,
                enrollmentsByUser = enrollmentsByUser,
                progressByUser = progressByUser,
                notificationsByUser = notificationsByUser,
                labSubmissions = labSubmissions,
                examAttempts = examAttempts,
                payments = payments,
                certificates = certificates,
                customAcademies = customAcademies,
                customCourses = customCourses,
                pricingOverrides = pricingOverrides,
                customCms = customCms,
                contactMessages = contactMessages,
                auditLogs = auditLogs,
                customLessonsByCourse = customLessonsByCourse,
                customExams = customExams,
                customQuestionsByExam = customQuestionsByExam,
                deletedQuestionIdsByExam = deletedQuestionIdsByExam,
                plannedUnitActivities = plannedUnitActivities,
                completedUnitActivitiesByUser = completedUnitActivitiesByUser,
                modularLms = modularLms
            )
    }

    companion object {
        /**
         * Canonicalizes user IDs by normalized email so switching between Email/Password and
         * Google Sign-In or applying an app update never changes Admin ID or splits/deletes students.
         */
        fun canonicalizeSnapshot(snap: LocalLmsSnapshot): LocalLmsSnapshot {
            val uidRemap = mutableMapOf<String, String>()
            val mergedUsers = linkedMapOf<String, UserProfile>()
            val emailToCanonicalId = mutableMapOf<String, String>()

            snap.users.entries.forEach { (key, profile) ->
                val cleanEmail = LocalAuthManager.normalizeEmail(profile.email)
                val targetId = if (cleanEmail.isNotBlank()) {
                    emailToCanonicalId[cleanEmail] ?: LocalAuthManager.deterministicUid(cleanEmail)
                } else {
                    profile.userId.ifBlank { key }
                }
                if (cleanEmail.isNotBlank()) {
                    emailToCanonicalId[cleanEmail] = targetId
                }
                if (key.isNotBlank()) uidRemap[key] = targetId
                if (profile.userId.isNotBlank()) uidRemap[profile.userId] = targetId

                val existingRole = UserRole.fromRaw(profile.role)
                val normalizedRole = when {
                    cleanEmail == LocalAuthManager.SUPER_ADMIN_EMAIL -> UserRole.SUPER_ADMIN.name
                    existingRole == UserRole.SUPER_ADMIN -> UserRole.STUDENT.name
                    else -> existingRole.name
                }
                val existing = mergedUsers[targetId]
                mergedUsers[targetId] = if (existing == null) {
                    profile.copy(
                        id = targetId,
                        userId = targetId,
                        email = cleanEmail.ifBlank { profile.email },
                        role = normalizedRole
                    )
                } else {
                    existing.copy(
                        id = targetId,
                        userId = targetId,
                        email = cleanEmail.ifBlank { existing.email },
                        role = normalizedRole,
                        fullName = existing.fullName.ifBlank { profile.fullName },
                        phone = existing.phone.ifBlank { profile.phone },
                        country = existing.country.ifBlank { profile.country },
                        photoUrl = existing.photoUrl ?: profile.photoUrl,
                        bio = existing.bio ?: profile.bio,
                        streakDays = maxOf(existing.streakDays, profile.streakDays),
                        achievementPoints = maxOf(existing.achievementPoints, profile.achievementPoints)
                    )
                }
            }

            fun resolveUid(rawUid: String): String = uidRemap[rawUid] ?: rawUid

            val mergedEnrollments = mutableMapOf<String, MutableList<Enrollment>>()
            snap.enrollmentsByUser.forEach { (uid, list) ->
                val target = resolveUid(uid)
                val dest = mergedEnrollments.getOrPut(target) { mutableListOf() }
                list.forEach { enr ->
                    val normalizedEnr = enr.copy(userId = target)
                    val idx = dest.indexOfFirst { it.courseId == normalizedEnr.courseId }
                    if (idx < 0) dest.add(normalizedEnr)
                    else if (normalizedEnr.progressPercent >= dest[idx].progressPercent) dest[idx] = normalizedEnr
                }
            }

            val mergedProgress = mutableMapOf<String, MutableList<LessonProgress>>()
            snap.progressByUser.forEach { (uid, list) ->
                val target = resolveUid(uid)
                val dest = mergedProgress.getOrPut(target) { mutableListOf() }
                list.forEach { prog ->
                    val norm = prog.copy(userId = target)
                    val idx = dest.indexOfFirst { it.courseId == norm.courseId && it.lessonId == norm.lessonId }
                    if (idx < 0) dest.add(norm)
                    else if (norm.completed && !dest[idx].completed) dest[idx] = norm
                }
            }

            val mergedNotifs = mutableMapOf<String, MutableList<NotificationItem>>()
            snap.notificationsByUser.forEach { (uid, list) ->
                val target = resolveUid(uid)
                val dest = mergedNotifs.getOrPut(target) { mutableListOf() }
                list.forEach { item ->
                    val norm = item.copy(userId = target)
                    if (dest.none { it.id == norm.id && it.title == norm.title }) {
                        dest.add(norm)
                    }
                }
            }

            val mergedCompletedUnits = mutableMapOf<String, MutableMap<String, String>>()
            snap.completedUnitActivitiesByUser.forEach { (uid, map) ->
                val target = resolveUid(uid)
                val dest = mergedCompletedUnits.getOrPut(target) { mutableMapOf() }
                dest.putAll(map)
            }

            return snap.copy(
                users = mergedUsers,
                enrollmentsByUser = mergedEnrollments,
                progressByUser = mergedProgress,
                notificationsByUser = mergedNotifs,
                labSubmissions = snap.labSubmissions.map { it.copy(userId = resolveUid(it.userId)) },
                examAttempts = snap.examAttempts.map { it.copy(userId = resolveUid(it.userId)) },
                payments = snap.payments.map { it.copy(userId = resolveUid(it.userId)) },
                certificates = snap.certificates.map { it.copy(userId = resolveUid(it.userId)) },
                completedUnitActivitiesByUser = mergedCompletedUnits
            )
        }
    }
}
