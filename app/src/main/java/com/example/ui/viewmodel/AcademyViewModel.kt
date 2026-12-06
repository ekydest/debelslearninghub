package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.model.Academy
import com.example.data.model.AuditLog
import com.example.data.model.CertificateRecord
import com.example.data.model.CertificateTier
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
import com.example.data.model.PracticalLab
import com.example.data.model.PricingPlan
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.AcademyRepository
import com.example.data.remote.AdminRepository
import com.example.data.remote.BankPaymentConfig
import com.example.data.seed.DefaultCatalog
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AcademyDashboardState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val role: UserRole = UserRole.STUDENT,
    val academies: List<Academy> = DefaultCatalog.academies,
    val courses: List<Course> = DefaultCatalog.courses,
    val labs: List<PracticalLab> = DefaultCatalog.labs,
    val exams: List<Examination> = DefaultCatalog.examinations,
    val pricingPlans: List<PricingPlan> = DefaultCatalog.pricingPlans,
    val cmsContent: List<CmsContent> = DefaultCatalog.cmsContent,
    val enrollments: List<Enrollment> = emptyList(),
    val lessonProgress: List<LessonProgress> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val labSubmissions: List<LabSubmission> = emptyList(),
    val examAttempts: List<ExamAttempt> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val certificates: List<CertificateRecord> = emptyList(),
    val adminUsers: List<UserProfile> = emptyList(),
    val adminPayments: List<PaymentRecord> = emptyList(),
    val adminCertificates: List<CertificateRecord> = emptyList(),
    val adminLabSubmissions: List<LabSubmission> = emptyList(),
    val adminExamAttempts: List<ExamAttempt> = emptyList(),
    val adminMessages: List<ContactMessage> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val isDarkMode: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null
)

data class BankPaymentModalState(
    val isOpen: Boolean = false,
    val existingPaymentId: String? = null,
    val course: Course? = null,
    val enrollment: Enrollment? = null,
    val tier: CertificateTier = CertificateTier.STANDARD,
    val amountNgn: Long = 1500L,
    val reference: String = "",
    val channel: String = BankPaymentConfig.CHANNEL_BANK_TRANSFER,
    val statusNote: String = "",
    val isProcessing: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class AcademyViewModel(
    private val academyRepo: AcademyRepository,
    private val adminRepo: AdminRepository,
    private val prefsRepo: PreferencesRepository,
    val currentUserId: String
) : ViewModel() {

    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _verifiedCertResult = MutableStateFlow<CertificateRecord?>(null)
    val verifiedCertResult: StateFlow<CertificateRecord?> = _verifiedCertResult.asStateFlow()

    private val _verifySearched = MutableStateFlow(false)
    val verifySearched: StateFlow<Boolean> = _verifySearched.asStateFlow()

    private val _bankPaymentModal = MutableStateFlow(BankPaymentModalState())
    val bankPaymentModal: StateFlow<BankPaymentModalState> = _bankPaymentModal.asStateFlow()

    init {
        viewModelScope.launch {
            val result = academyRepo.ensureUserBootstrapped()
            result.onSuccess { profile ->
                val role = UserRole.fromRaw(profile.role)
                if (role == UserRole.ADMIN || role == UserRole.SUPER_ADMIN) {
                    adminRepo.seedCatalogIfAdmin()
                }
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Failed to initialize account"
            }
        }
    }

    private fun <T> Flow<T>.safeCatch(fallback: T, label: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("AcademyVM", "Stream error in $label", rootError)
        emit(fallback)
    }

    private val profileFlow = academyRepo.observeUserProfile(currentUserId).safeCatch(null, "profile")
    private val roleFlow = profileFlow.map { profile ->
        val email = profile?.email
        if (email.equals("debelstutorials@gmail.com", ignoreCase = true) || email.equals("destinyabels@gmail.com", ignoreCase = true) || currentUserId.contains("debelstutorials", ignoreCase = true)) {
            UserRole.SUPER_ADMIN
        } else {
            UserRole.fromRaw(profile?.role)
        }
    }

    private val catalogFlow = combine(
        academyRepo.observePublishedAcademies().safeCatch(emptyList(), "academies"),
        academyRepo.observePublishedCourses().safeCatch(emptyList(), "courses"),
        academyRepo.observePublishedLabs().safeCatch(emptyList(), "labs"),
        academyRepo.observePublishedExams().safeCatch(emptyList(), "exams"),
        academyRepo.observePublishedPricing().safeCatch(emptyList(), "pricing"),
        academyRepo.observePublishedCms().safeCatch(emptyList(), "cms")
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val academies = (arr[0] as List<Academy>).ifEmpty { DefaultCatalog.academies }.sortedBy { it.sortOrder }
        @Suppress("UNCHECKED_CAST")
        val courses = (arr[1] as List<Course>).ifEmpty { DefaultCatalog.courses }
        @Suppress("UNCHECKED_CAST")
        val labs = (arr[2] as List<PracticalLab>).ifEmpty { DefaultCatalog.labs }
        @Suppress("UNCHECKED_CAST")
        val exams = (arr[3] as List<Examination>).ifEmpty { DefaultCatalog.examinations }
        @Suppress("UNCHECKED_CAST")
        val pricing = (arr[4] as List<PricingPlan>).ifEmpty { DefaultCatalog.pricingPlans }
        @Suppress("UNCHECKED_CAST")
        val cms = (arr[5] as List<CmsContent>).ifEmpty { DefaultCatalog.cmsContent }.sortedBy { it.sortOrder }
        CatalogBundle(academies, courses, labs, exams, pricing, cms)
    }

    private val studentDataFlow = combine(
        academyRepo.observeEnrollments(currentUserId).safeCatch(emptyList(), "enrollments"),
        academyRepo.observeLessonProgress(currentUserId).safeCatch(emptyList(), "progress"),
        academyRepo.observeNotifications(currentUserId).safeCatch(emptyList(), "notifications"),
        academyRepo.observeUserLabSubmissions(currentUserId).safeCatch(emptyList(), "labSubs"),
        academyRepo.observeUserExamAttempts(currentUserId).safeCatch(emptyList(), "examAttempts"),
        academyRepo.observeUserPayments(currentUserId).safeCatch(emptyList(), "payments"),
        academyRepo.observeUserCertificates(currentUserId).safeCatch(emptyList(), "certs")
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        StudentBundle(
            enrollments = arr[0] as List<Enrollment>,
            progress = arr[1] as List<LessonProgress>,
            notifications = arr[2] as List<NotificationItem>,
            labSubs = arr[3] as List<LabSubmission>,
            examAttempts = arr[4] as List<ExamAttempt>,
            payments = arr[5] as List<PaymentRecord>,
            certificates = arr[6] as List<CertificateRecord>
        )
    }

    private val adminBundleFlow: Flow<AdminBundle> = roleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN, UserRole.SUPER_ADMIN -> combine(
                adminRepo.observeAllUsers().safeCatch(emptyList(), "allUsers"),
                adminRepo.observeAllPayments().safeCatch(emptyList(), "allPayments"),
                adminRepo.observeAllCertificates().safeCatch(emptyList(), "allCerts"),
                adminRepo.observeAllLabSubmissions().safeCatch(emptyList(), "allLabs"),
                adminRepo.observeAllExamAttempts().safeCatch(emptyList(), "allExams"),
                adminRepo.observeAllContactMessages().safeCatch(emptyList(), "allMsgs"),
                adminRepo.observeAuditLogs().safeCatch(emptyList(), "auditLogs")
            ) { arr ->
                @Suppress("UNCHECKED_CAST")
                AdminBundle(
                    users = arr[0] as List<UserProfile>,
                    payments = arr[1] as List<PaymentRecord>,
                    certificates = arr[2] as List<CertificateRecord>,
                    labSubs = arr[3] as List<LabSubmission>,
                    examAttempts = arr[4] as List<ExamAttempt>,
                    messages = arr[5] as List<ContactMessage>,
                    auditLogs = arr[6] as List<AuditLog>
                )
            }
            UserRole.INSTRUCTOR -> combine(
                adminRepo.observeInstructorLabSubmissions(currentUserId).safeCatch(emptyList(), "instLabs"),
                adminRepo.observeInstructorExamAttempts(currentUserId).safeCatch(emptyList(), "instExams")
            ) { labSubs, attempts ->
                AdminBundle(labSubs = labSubs, examAttempts = attempts)
            }
            UserRole.STUDENT -> flowOf(AdminBundle())
        }
    }

    val uiState: StateFlow<AcademyDashboardState> = combine(
        profileFlow,
        catalogFlow,
        studentDataFlow,
        adminBundleFlow,
        prefsRepo.isDarkMode,
        _bannerMessage,
        _errorMessage
    ) { arr ->
        val profile = arr[0] as UserProfile?
        val catalog = arr[1] as CatalogBundle
        val student = arr[2] as StudentBundle
        val admin = arr[3] as AdminBundle
        val darkMode = arr[4] as Boolean
        val banner = arr[5] as String?
        val err = arr[6] as String?

        AcademyDashboardState(
            isLoading = false,
            profile = profile,
            role = UserRole.fromRaw(profile?.role),
            academies = catalog.academies,
            courses = catalog.courses,
            labs = catalog.labs,
            exams = catalog.exams,
            pricingPlans = catalog.pricing,
            cmsContent = catalog.cms,
            enrollments = student.enrollments,
            lessonProgress = student.progress,
            notifications = student.notifications,
            labSubmissions = student.labSubs,
            examAttempts = student.examAttempts,
            payments = student.payments,
            certificates = student.certificates,
            adminUsers = admin.users,
            adminPayments = admin.payments,
            adminCertificates = admin.certificates,
            adminLabSubmissions = admin.labSubs,
            adminExamAttempts = admin.examAttempts,
            adminMessages = admin.messages,
            auditLogs = admin.auditLogs,
            isDarkMode = darkMode,
            bannerMessage = banner,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AcademyDashboardState()
    )

    fun observeLessonsForCourse(courseId: String): Flow<List<CourseLesson>> =
        academyRepo.observeCourseLessons(courseId)
            .map { it.ifEmpty { DefaultCatalog.lessonsByCourse[courseId].orEmpty() } }
            .safeCatch(DefaultCatalog.lessonsByCourse[courseId].orEmpty(), "lessons_$courseId")

    fun observeQuestionsForExam(examId: String): Flow<List<ExamQuestion>> =
        academyRepo.observeExamQuestions(examId)
            .map { it.ifEmpty { DefaultCatalog.questionsByExam[examId].orEmpty() } }
            .safeCatch(DefaultCatalog.questionsByExam[examId].orEmpty(), "questions_$examId")

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkMode(enabled) }
    }

    fun clearBanner() {
        _bannerMessage.value = null
        _errorMessage.value = null
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        country: String,
        bio: String,
        photoUrl: String?,
        emailNotifications: Boolean
    ) {
        if (fullName.isBlank()) {
            _errorMessage.value = "Full name is required."
            return
        }
        viewModelScope.launch {
            academyRepo.updateProfile(fullName, phone, country, bio, photoUrl, emailNotifications)
                .onSuccess { _bannerMessage.value = "Profile updated successfully." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update profile." }
        }
    }

    fun enrollInCourse(course: Course, totalLessons: Int) {
        viewModelScope.launch {
            academyRepo.enrollInCourse(course, totalLessons)
                .onSuccess { _bannerMessage.value = "Enrolled in ${course.title}!" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Enrollment failed." }
        }
    }

    fun completeLesson(course: Course, lessonId: String, allLessonIds: List<String>, enrollment: Enrollment?) {
        viewModelScope.launch {
            if (enrollment == null) {
                academyRepo.enrollInCourse(course, allLessonIds.size)
            }
            academyRepo.markLessonCompleted(
                course = course,
                lessonId = lessonId,
                allLessonIds = allLessonIds,
                completedLabIds = enrollment?.completedLabIds.orEmpty(),
                examPassed = enrollment?.examPassed ?: false,
                bestExamScore = enrollment?.bestExamScore ?: 0L
            ).onSuccess {
                _bannerMessage.value = "Lesson marked completed (+20 XP)!"
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "Could not save lesson progress."
            }
        }
    }

    fun evaluateAndSubmitLab(lab: PracticalLab, submissionText: String, enrollment: Enrollment?) {
        if (submissionText.isBlank()) {
            _errorMessage.value = "Please enter your solution before submitting."
            return
        }
        val studentName = uiState.value.profile?.fullName ?: "Debels Scholar"
        val keywords = lab.expectedKeywords
        val matched = if (keywords.isEmpty()) 1 else keywords.count { kw ->
            submissionText.contains(kw, ignoreCase = true)
        }
        val autoScore = if (keywords.isEmpty()) 100L else ((matched * 100L) / keywords.size).coerceIn(20L, 100L)
        viewModelScope.launch {
            academyRepo.submitPracticalLab(lab, studentName, submissionText, autoScore, enrollment)
                .onSuccess {
                    _bannerMessage.value = if (autoScore >= 60L) {
                        "Lab passed automated sandbox check ($autoScore/100)!"
                    } else {
                        "Lab submitted ($autoScore/100). Include key requirements for passing credit."
                    }
                }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Lab submission failed." }
        }
    }

    fun submitExamAttempt(
        exam: Examination,
        questions: List<ExamQuestion>,
        selectedOptions: Map<String, Int>,
        shortAnswers: Map<String, String>,
        existingAttempts: List<ExamAttempt>,
        enrollment: Enrollment?
    ) {
        val studentName = uiState.value.profile?.fullName ?: "Debels Scholar"
        val attemptNum = (existingAttempts.size + 1).toLong()
        if (attemptNum > exam.maxAttempts) {
            _errorMessage.value = "Maximum exam attempts (${exam.maxAttempts}) reached."
            return
        }

        var earnedPoints = 0L
        var totalPoints = 0L
        var hasShort = false
        val summaryBuilder = StringBuilder()

        questions.forEach { q ->
            totalPoints += q.points
            if (q.questionType == "SHORT_ANSWER" || q.questionType == "PRACTICAL") {
                hasShort = true
                val ans = shortAnswers[q.id].orEmpty().trim()
                summaryBuilder.append("${q.prompt.take(50)}: $ans\n")
                val expectedWords = q.correctAnswerText.split(" ").filter { it.length >= 3 }
                if (expectedWords.isNotEmpty() && expectedWords.any { ans.contains(it, ignoreCase = true) }) {
                    earnedPoints += q.points
                }
            } else {
                val chosen = selectedOptions[q.id] ?: -1
                if (chosen.toLong() == q.correctOptionIndex) {
                    earnedPoints += q.points
                }
            }
        }
        val pct = if (totalPoints > 0L) ((earnedPoints * 100L) / totalPoints).coerceIn(0L, 100L) else 0L
        val passed = pct >= exam.passMarkPercent

        viewModelScope.launch {
            academyRepo.recordExamAttempt(
                exam = exam,
                studentName = studentName,
                attemptNumber = attemptNum,
                objectiveScorePercent = pct,
                finalScorePercent = pct,
                passed = passed,
                hasShortAnswers = hasShort,
                shortAnswersSummary = summaryBuilder.toString(),
                enrollment = enrollment
            ).onSuccess {
                _bannerMessage.value = if (passed) {
                    "Congratulations! You passed ${exam.title} with $pct%."
                } else {
                    "Exam scored $pct% (Pass mark: ${exam.passMarkPercent}%). Review and retry."
                }
            }.onFailure {
                _errorMessage.value = it.localizedMessage ?: "Failed to record exam attempt."
            }
        }
    }

    fun openCertificationCheckout(course: Course, enrollment: Enrollment) {
        if (enrollment.progressPercent < 100L || !enrollment.examPassed) {
            _errorMessage.value = "Complete all lessons and pass the final exam before submitting certification payment."
            return
        }
        val existingCert = uiState.value.certificates.firstOrNull { it.courseId == course.id }
        if (existingCert != null) {
            _bannerMessage.value = "Certificate ${existingCert.certificateNumber} is already issued for this course."
            return
        }
        val existingPending = uiState.value.payments.firstOrNull {
            it.courseId == course.id && (it.status == "PENDING" || it.status == "REJECTED")
        }
        val tier = CertificateTier.fromRaw(course.certificateTier)
        val configuredPlan = uiState.value.pricingPlans.firstOrNull { it.tier == tier.name }
        val amount = configuredPlan?.priceNgn ?: tier.defaultPriceNgn
        val reference = existingPending?.reference?.ifBlank { null } ?: BankPaymentConfig.generateTransferReference()
        _bankPaymentModal.value = BankPaymentModalState(
            isOpen = true,
            existingPaymentId = existingPending?.id?.ifBlank { "pay_${existingPending.reference}" },
            course = course,
            enrollment = enrollment,
            tier = tier,
            amountNgn = amount,
            reference = reference,
            channel = existingPending?.channel ?: BankPaymentConfig.CHANNEL_BANK_TRANSFER,
            statusNote = if (existingPending != null) {
                "Existing submission (${existingPending.status}): ${existingPending.verificationNote.ifBlank { "Update your receipt below if needed." }}"
            } else {
                "Transfer or deposit ${BankPaymentConfig.formatNgn(amount)} to Moniepoint MFB (${BankPaymentConfig.ACCOUNT_NUMBER}) and upload your receipt."
            }
        )
    }

    fun openReceiptResubmitModal(payment: PaymentRecord) {
        val course = uiState.value.courses.firstOrNull { it.id == payment.courseId }
            ?: Course(id = payment.courseId, title = payment.courseTitle, certificateTier = payment.tier)
        val enrollment = uiState.value.enrollments.firstOrNull { it.courseId == payment.courseId }
        _bankPaymentModal.value = BankPaymentModalState(
            isOpen = true,
            existingPaymentId = payment.id.ifBlank { "pay_${payment.reference}" },
            course = course,
            enrollment = enrollment,
            tier = CertificateTier.fromRaw(payment.tier),
            amountNgn = payment.amountNgn,
            reference = payment.reference,
            channel = payment.channel,
            statusNote = payment.verificationNote.ifBlank { "Upload an updated receipt for ${payment.reference}." }
        )
    }

    fun closeBankPaymentModal() {
        _bankPaymentModal.value = BankPaymentModalState()
    }

    fun submitBankPaymentReceipt(
        channel: String,
        payerName: String,
        payerBank: String,
        transferReference: String,
        receiptFileName: String,
        receiptImageBase64: String
    ) {
        val modal = _bankPaymentModal.value
        val course = modal.course ?: return
        val profile = uiState.value.profile ?: return
        if (payerName.trim().length < 2) {
            _bankPaymentModal.value = modal.copy(statusNote = "Please enter the sender or depositor account name.")
            return
        }
        if (receiptImageBase64.isBlank()) {
            _bankPaymentModal.value = modal.copy(statusNote = "Please upload an image of your bank transfer receipt or deposit slip.")
            return
        }

        viewModelScope.launch {
            _bankPaymentModal.value = modal.copy(isProcessing = true, statusNote = "Uploading payment receipt for verification...")
            val existingId = modal.existingPaymentId
            if (!existingId.isNullOrBlank()) {
                academyRepo.resubmitPaymentReceipt(
                    paymentId = existingId,
                    channel = channel,
                    payerName = payerName,
                    payerBank = payerBank,
                    transferReference = transferReference,
                    receiptFileName = receiptFileName,
                    receiptImageBase64 = receiptImageBase64
                ).onSuccess {
                    _bankPaymentModal.value = BankPaymentModalState()
                    _bannerMessage.value = "Updated receipt (${modal.reference}) uploaded! Awaiting Admin verification."
                }.onFailure { err ->
                    _bankPaymentModal.value = modal.copy(isProcessing = false, statusNote = err.localizedMessage ?: "Receipt update failed.")
                }
            } else {
                academyRepo.submitBankPaymentWithReceipt(
                    studentName = profile.fullName,
                    studentEmail = profile.email,
                    courseId = course.id,
                    courseTitle = course.title,
                    paymentType = "CERTIFICATION",
                    tier = modal.tier.name,
                    amountNgn = modal.amountNgn,
                    reference = modal.reference,
                    channel = channel,
                    payerName = payerName,
                    payerBank = payerBank,
                    transferReference = transferReference,
                    receiptFileName = receiptFileName,
                    receiptImageBase64 = receiptImageBase64
                ).onSuccess {
                    _bankPaymentModal.value = BankPaymentModalState()
                    _bannerMessage.value = "Receipt uploaded! Awaiting Admin verification against Moniepoint MFB (${BankPaymentConfig.ACCOUNT_NUMBER})."
                }.onFailure { err ->
                    _bankPaymentModal.value = modal.copy(isProcessing = false, statusNote = err.localizedMessage ?: "Receipt upload failed.")
                }
            }
        }
    }

    fun issueCertificateFromVerifiedPayment(payment: PaymentRecord) {
        val course = uiState.value.courses.firstOrNull { it.id == payment.courseId } ?: return
        val enrollment = uiState.value.enrollments.firstOrNull { it.courseId == payment.courseId } ?: return
        val studentName = uiState.value.profile?.fullName ?: payment.studentName
        viewModelScope.launch {
            academyRepo.issueCertificateAfterVerification(
                studentName = studentName,
                course = course,
                enrollment = enrollment,
                tier = payment.tier,
                paymentReference = payment.reference
            ).onSuccess { cert ->
                _bannerMessage.value = "Certificate ${cert.certificateNumber} issued!"
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "Cannot issue certificate."
            }
        }
    }

    fun verifyCertificate(query: String) {
        if (query.isBlank()) {
            _errorMessage.value = "Enter a Certificate Number (e.g. DTA-2026-...) or Verification Code."
            return
        }
        viewModelScope.launch {
            _verifySearched.value = true
            academyRepo.verifyCertificatePublic(query)
                .onSuccess { found ->
                    _verifiedCertResult.value = found
                }
                .onFailure {
                    _errorMessage.value = it.localizedMessage ?: "Verification lookup failed."
                }
        }
    }

    fun submitContactInquiry(subject: String, message: String) {
        val profile = uiState.value.profile ?: return
        if (subject.isBlank() || message.isBlank()) {
            _errorMessage.value = "Please enter both subject and message."
            return
        }
        viewModelScope.launch {
            academyRepo.submitContactMessage(profile.fullName, profile.email, subject, message)
                .onSuccess { _bannerMessage.value = "Message sent to Debels ICT Solutions support." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to send inquiry." }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { academyRepo.markNotificationRead(notificationId) }
    }

    // --- Admin & Instructor Actions ---
    fun createAcademy(code: String, title: String, description: String, topicsCsv: String) {
        val topics = topicsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        viewModelScope.launch {
            adminRepo.createAcademy(code, title, description, topics)
                .onSuccess { _bannerMessage.value = "Academy '$title' created!" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to create academy." }
        }
    }

    fun createCourse(academy: Academy, title: String, summary: String, level: String, hours: Long, priceNgn: Long, tier: String) {
        val name = uiState.value.profile?.fullName ?: "Debels Instructor"
        viewModelScope.launch {
            adminRepo.createCourse(academy, title, summary, level, hours, priceNgn, tier, name)
                .onSuccess { _bannerMessage.value = "Course '$title' published!" }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to create course." }
        }
    }

    fun updateUserRoleAndStatus(target: UserProfile, newRole: String, newStatus: String) {
        viewModelScope.launch {
            adminRepo.updateUserRoleAndStatus(target.userId, target.email, newRole, newStatus)
                .onSuccess { _bannerMessage.value = "Updated ${target.fullName} ($newRole / $newStatus)." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update user." }
        }
    }

    fun updatePricingPlan(plan: PricingPlan, newPriceNgn: Long) {
        viewModelScope.launch {
            adminRepo.updatePricingPlan(plan, newPriceNgn)
                .onSuccess { _bannerMessage.value = "Updated ${plan.title} to ${BankPaymentConfig.formatNgn(newPriceNgn)}." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update pricing." }
        }
    }

    fun updateCertificateStatus(certId: String, newStatus: String, reason: String) {
        viewModelScope.launch {
            adminRepo.updateCertificateStatus(certId, newStatus, reason)
                .onSuccess { _bannerMessage.value = "Certificate status updated to $newStatus." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update certificate." }
        }
    }

    fun adminReviewBankPayment(payment: PaymentRecord, newStatus: String, verified: Boolean, note: String) {
        viewModelScope.launch {
            adminRepo.reviewBankPayment(payment, newStatus, verified, note)
                .onSuccess { _bannerMessage.value = "Payment ${payment.reference} marked $newStatus." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Failed to update payment." }
        }
    }

    fun upsertCms(docId: String?, type: String, slug: String, title: String, subtitle: String, body: String) {
        viewModelScope.launch {
            adminRepo.upsertCmsContent(docId, type, slug, title, subtitle, body)
                .onSuccess { _bannerMessage.value = "Website content published." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "CMS save failed." }
        }
    }

    fun gradeLabSubmission(submissionId: String, score: Long, feedback: String) {
        viewModelScope.launch {
            adminRepo.gradeLabSubmission(submissionId, score, feedback)
                .onSuccess { _bannerMessage.value = "Lab graded ($score/100)." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Grading failed." }
        }
    }

    fun gradeExamAttempt(attemptId: String, score: Long, feedback: String) {
        viewModelScope.launch {
            adminRepo.gradeExamAttempt(attemptId, score, 70L, feedback)
                .onSuccess { _bannerMessage.value = "Exam attempt graded ($score%)." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Grading failed." }
        }
    }

    fun seedCatalogNow() {
        viewModelScope.launch {
            adminRepo.seedCatalogIfAdmin()
                .onSuccess { _bannerMessage.value = "Default Academies A–G and courses synced to Firestore." }
                .onFailure { _errorMessage.value = it.localizedMessage ?: "Catalog sync failed." }
        }
    }

    private data class CatalogBundle(
        val academies: List<Academy>,
        val courses: List<Course>,
        val labs: List<PracticalLab>,
        val exams: List<Examination>,
        val pricing: List<PricingPlan>,
        val cms: List<CmsContent>
    )

    private data class StudentBundle(
        val enrollments: List<Enrollment>,
        val progress: List<LessonProgress>,
        val notifications: List<NotificationItem>,
        val labSubs: List<LabSubmission>,
        val examAttempts: List<ExamAttempt>,
        val payments: List<PaymentRecord>,
        val certificates: List<CertificateRecord>
    )

    private data class AdminBundle(
        val users: List<UserProfile> = emptyList(),
        val payments: List<PaymentRecord> = emptyList(),
        val certificates: List<CertificateRecord> = emptyList(),
        val labSubs: List<LabSubmission> = emptyList(),
        val examAttempts: List<ExamAttempt> = emptyList(),
        val messages: List<ContactMessage> = emptyList(),
        val auditLogs: List<AuditLog> = emptyList()
    )
}
