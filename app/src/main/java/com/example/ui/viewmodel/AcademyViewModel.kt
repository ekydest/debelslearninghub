package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiLessonArchitectService
import com.example.ai.DocumentExtractorService
import com.example.auth.LocalAuthManager
import com.example.data.local.LocalLmsStore
import com.example.data.local.ModularLmsStateSlice
import com.example.data.local.ModularLocalStoreManager
import com.example.data.local.PreferencesRepository
import com.example.data.model.Academy
import com.example.data.model.AuditLog
import com.example.data.model.CertificateRecord
import com.example.data.model.CertificateTier
import com.example.data.model.CmsContent
import com.example.data.model.ContactMessage
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.CourseModule
import com.example.data.model.CourseSubmodule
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
import com.example.data.remote.AcademyRepository
import com.example.data.remote.AdminRepository
import com.example.data.remote.BankPaymentConfig
import com.example.data.remote.ModularCourseRepository
import com.example.data.seed.DefaultCatalog
import com.example.data.seed.DefaultLabCurriculum
import com.example.data.seed.ModularCurriculumMapper
import com.example.media.VideoProductionOrchestrator
import com.example.util.CertificateIssuerService
import com.google.firebase.auth.FirebaseAuth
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class AcademyDashboardState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val role: UserRole = UserRole.STUDENT,
    val isCloudSynced: Boolean = false,
    val academies: List<Academy> = DefaultCatalog.academies,
    val courses: List<Course> = DefaultCatalog.courses,
    val labs: List<PracticalLab> = DefaultCatalog.labs,
    val exams: List<Examination> = DefaultCatalog.examinations,
    val pricingPlans: List<PricingPlan> = DefaultCatalog.pricingPlans,
    val cmsContent: List<CmsContent> = DefaultCatalog.cmsContent,
    val customLessonsByCourse: Map<String, List<CourseLesson>> = emptyMap(),
    val unitLabActivities: List<UnitLabActivity> = emptyList(),
    val completedUnitActivityIds: Set<String> = emptySet(),
    val unitActivityResponses: Map<String, String> = emptyMap(),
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
    val errorMessage: String? = null,
    val isIssuingCertificate: Boolean = false,
    val certificateIssuanceError: String? = null,
    val modularState: ModularLmsStateSlice = ModularLmsStateSlice(),
    val isExtractingDocument: Boolean = false,
    val activeAiGenerationMessage: String? = null
)

data class BankPaymentModalState(
    val isOpen: Boolean = false,
    val existingPaymentId: String? = null,
    val allowCourseSelection: Boolean = false,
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
    private val academyRepo: AcademyRepository?,
    private val adminRepo: AdminRepository?,
    private val prefsRepo: PreferencesRepository,
    private val localStore: LocalLmsStore,
    private val localAuth: LocalAuthManager,
    val currentUserId: String,
    val currentUserEmail: String,
    private val currentUserDisplayName: String?,
    private val firebaseAuth: FirebaseAuth?,
    val cloudUserId: String? = null,
    private val modularCourseRepo: ModularCourseRepository? = null,
    private val appContext: Context? = null
) : ViewModel() {

    private val effectiveCloudUid: String
        get() = cloudUserId?.takeIf { it.isNotBlank() } ?: firebaseAuth?.currentUser?.uid ?: currentUserId

    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _verifiedCertResult = MutableStateFlow<CertificateRecord?>(null)
    val verifiedCertResult: StateFlow<CertificateRecord?> = _verifiedCertResult.asStateFlow()

    private val _verifySearched = MutableStateFlow(false)
    val verifySearched: StateFlow<Boolean> = _verifySearched.asStateFlow()

    private val _bankPaymentModal = MutableStateFlow(BankPaymentModalState())
    val bankPaymentModal: StateFlow<BankPaymentModalState> = _bankPaymentModal.asStateFlow()

    private val _isIssuingCertificate = MutableStateFlow(false)
    private val _certificateIssuanceError = MutableStateFlow<String?>(null)
    private var pendingCertificateRetryPayment: PaymentRecord? = null

    private fun hasFirebaseSession(): Boolean =
        academyRepo != null && adminRepo != null && firebaseAuth?.currentUser != null

    val modularStore: ModularLocalStoreManager = ModularLocalStoreManager(localStore)
    private val aiArchitectService: AiLessonArchitectService by lazy { AiLessonArchitectService() }
    val modular: ModularCourseController by lazy {
        val safeContext = appContext?.applicationContext
        val extractor = safeContext?.let { DocumentExtractorService(it, aiArchitectService) }
        val orchestrator = safeContext?.let { VideoProductionOrchestrator(it, modularStore, aiArchitectService) }
        ModularCourseController(
            scope = viewModelScope,
            localStore = localStore,
            modularStore = modularStore,
            modularRepoProvider = { modularCourseRepo },
            documentExtractor = extractor,
            aiArchitect = aiArchitectService,
            orchestrator = orchestrator,
            currentUserId = currentUserId,
            currentUserEmail = currentUserEmail,
            currentUserNameProvider = {
                uiState.value.profile?.fullName?.ifBlank { null }
                    ?: currentUserDisplayName?.ifBlank { null }
                    ?: LocalAuthManager.defaultDisplayName(currentUserEmail)
            },
            hasCloudSession = { hasFirebaseSession() },
            onBanner = { _bannerMessage.value = it },
            onError = { _errorMessage.value = it }
        )
    }

    init {
        localStore.ensureUserBootstrapped(currentUserId, currentUserEmail, currentUserDisplayName)
        viewModelScope.launch {
            val repo = academyRepo
            val adm = adminRepo
            if (repo != null && adm != null && firebaseAuth?.currentUser != null) {
                val result = repo.ensureUserBootstrapped()
                result.onSuccess {
                    if (localAuth.isSuperAdminEmail(currentUserEmail) && firebaseAuth.currentUser?.isEmailVerified == true) {
                        adm.seedCatalogIfAdmin()
                    }
                }.onFailure { err ->
                    Log.w("AcademyVM", "Cloud bootstrap fallback to local store: ${err.localizedMessage}")
                }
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

    private val localProfileFlow = localStore.observeProfile(currentUserId)
    private val cloudProfileFlow = if (hasFirebaseSession()) {
        academyRepo?.observeUserProfile(effectiveCloudUid)?.safeCatch(null, "profile") ?: flowOf(null)
    } else {
        flowOf(null)
    }

    private val profileFlow: Flow<UserProfile?> = combine(localProfileFlow, cloudProfileFlow) { local, cloud ->
        val chosen = local ?: cloud
        val resolvedEmail = chosen?.email?.takeIf { it.isNotBlank() } ?: currentUserEmail
        val cloudRole = cloud?.role?.let { UserRole.fromRaw(it) }
        val localRole = local?.role?.let { UserRole.fromRaw(it) }
        val accountRole = localAuth.getAccount(resolvedEmail)?.role
        val effectiveRole = when {
            localAuth.isSuperAdminEmail(resolvedEmail) && localAuth.isSuperAdminEmail(currentUserEmail) -> UserRole.SUPER_ADMIN.name
            cloudRole == UserRole.ADMIN || cloudRole == UserRole.INSTRUCTOR -> cloudRole.name
            localRole == UserRole.ADMIN || localRole == UserRole.INSTRUCTOR -> localRole.name
            accountRole == UserRole.ADMIN || accountRole == UserRole.INSTRUCTOR -> accountRole.name
            else -> UserRole.STUDENT.name
        }
        val immutableId = if (localAuth.isSuperAdminEmail(resolvedEmail)) {
            LocalAuthManager.CANONICAL_SUPER_ADMIN_ID
        } else {
            currentUserId
        }
        (chosen ?: cloud)?.copy(
            id = immutableId,
            userId = immutableId,
            email = resolvedEmail,
            role = effectiveRole,
            fullName = (chosen?.fullName?.takeIf { it.isNotBlank() }
                ?: cloud?.fullName?.takeIf { it.isNotBlank() }
                ?: currentUserDisplayName?.takeIf { it.isNotBlank() }
                ?: LocalAuthManager.defaultDisplayName(resolvedEmail))
        ) ?: UserProfile(
            id = immutableId,
            userId = immutableId,
            fullName = currentUserDisplayName?.takeIf { it.isNotBlank() } ?: LocalAuthManager.defaultDisplayName(resolvedEmail),
            email = resolvedEmail,
            role = effectiveRole
        )
    }

    private val roleFlow: Flow<UserRole> = profileFlow.map { profile ->
        val email = profile?.email?.takeIf { it.isNotBlank() } ?: currentUserEmail
        if (localAuth.isSuperAdminEmail(email) && localAuth.isSuperAdminEmail(currentUserEmail)) {
            UserRole.SUPER_ADMIN
        } else {
            when (UserRole.fromRaw(profile?.role)) {
                UserRole.ADMIN -> UserRole.ADMIN
                UserRole.INSTRUCTOR -> UserRole.INSTRUCTOR
                else -> UserRole.STUDENT
            }
        }
    }

    private val catalogFlow: Flow<CatalogBundle> = combine(
        academyRepo?.takeIf { hasFirebaseSession() }?.observePublishedAcademies()?.safeCatch(emptyList(), "academies") ?: flowOf(emptyList<Academy>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observePublishedCourses()?.safeCatch(emptyList(), "courses") ?: flowOf(emptyList<Course>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observePublishedLabs()?.safeCatch(emptyList(), "labs") ?: flowOf(emptyList<PracticalLab>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observePublishedExams()?.safeCatch(emptyList(), "exams") ?: flowOf(emptyList<Examination>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observePublishedPricing()?.safeCatch(emptyList(), "pricing") ?: flowOf(emptyList<PricingPlan>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observePublishedCms()?.safeCatch(emptyList(), "cms") ?: flowOf(emptyList<CmsContent>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observePublishedUnitLabActivities()?.safeCatch(emptyList(), "unitLabs") ?: flowOf(emptyList<UnitLabActivity>()),
        localStore.observeCustomAcademies(),
        localStore.observeCustomCourses(),
        localStore.observePricingOverrides(),
        localStore.observeCustomCms(),
        localStore.observeAllCustomLessons(),
        localStore.observeCustomExams(),
        localStore.observePlannedUnitActivities()
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val cloudAcads = arr[0] as List<Academy>
        @Suppress("UNCHECKED_CAST")
        val cloudCourses = arr[1] as List<Course>
        @Suppress("UNCHECKED_CAST")
        val cloudLabs = arr[2] as List<PracticalLab>
        @Suppress("UNCHECKED_CAST")
        val cloudExams = arr[3] as List<Examination>
        @Suppress("UNCHECKED_CAST")
        val cloudPricing = arr[4] as List<PricingPlan>
        @Suppress("UNCHECKED_CAST")
        val cloudCms = arr[5] as List<CmsContent>
        @Suppress("UNCHECKED_CAST")
        val cloudUnitActivities = arr[6] as List<UnitLabActivity>
        @Suppress("UNCHECKED_CAST")
        val customAcads = arr[7] as List<Academy>
        @Suppress("UNCHECKED_CAST")
        val customCourses = arr[8] as List<Course>
        @Suppress("UNCHECKED_CAST")
        val pricingOverrides = arr[9] as Map<String, Long>
        @Suppress("UNCHECKED_CAST")
        val customCms = arr[10] as List<CmsContent>
        @Suppress("UNCHECKED_CAST")
        val customLessons = arr[11] as Map<String, List<CourseLesson>>
        @Suppress("UNCHECKED_CAST")
        val customExams = arr[12] as List<Examination>
        @Suppress("UNCHECKED_CAST")
        val localUnitActivities = arr[13] as List<UnitLabActivity>

        val academies = (DefaultCatalog.academies + cloudAcads + customAcads)
            .associateBy { it.id }
            .values
            .sortedBy { it.sortOrder }
        val courses = (DefaultCatalog.courses + cloudCourses + customCourses)
            .associateBy { it.id }
            .values
            .mapIndexed { idx, crs -> ModularCurriculumMapper.enrichCourse(crs, idx + 1) }
            .toList()
        val labs = (DefaultCatalog.labs + cloudLabs)
            .associateBy { it.id }
            .values
            .toList()
        val exams = (DefaultCatalog.examinations + cloudExams + customExams)
            .associateBy { it.courseId }
            .values
            .toList()
        val pricing = cloudPricing.ifEmpty { DefaultCatalog.pricingPlans }.map { plan ->
            val override = pricingOverrides[plan.tier]
            if (override != null) plan.copy(priceNgn = override) else plan
        }
        val cms = (DefaultCatalog.cmsContent + cloudCms + customCms)
            .associateBy { it.id }
            .values
            .sortedBy { it.sortOrder }
        val unitLabActivities = (cloudUnitActivities + localUnitActivities)
            .associateBy { "${it.courseId}_${it.unitId}_${it.activityNumber}" }
            .values
            .toList()

        CatalogBundle(academies, courses, labs, exams, pricing, cms, customLessons, unitLabActivities)
    }

    private fun <T> mergeByKey(cloud: List<T>, local: List<T>, key: (T) -> String): List<T> =
        if (!hasFirebaseSession() || cloud.isEmpty()) local else (cloud + local).distinctBy(key)

    private val studentDataFlow: Flow<StudentBundle> = combine(
        academyRepo?.takeIf { hasFirebaseSession() }?.observeEnrollments(effectiveCloudUid)?.safeCatch(emptyList(), "enrollments") ?: flowOf(emptyList<Enrollment>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observeLessonProgress(effectiveCloudUid)?.safeCatch(emptyList(), "progress") ?: flowOf(emptyList<LessonProgress>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observeNotifications(effectiveCloudUid)?.safeCatch(emptyList(), "notifications") ?: flowOf(emptyList<NotificationItem>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observeUserLabSubmissions(effectiveCloudUid)?.safeCatch(emptyList(), "labSubs") ?: flowOf(emptyList<LabSubmission>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observeUserExamAttempts(effectiveCloudUid)?.safeCatch(emptyList(), "examAttempts") ?: flowOf(emptyList<ExamAttempt>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observeUserPayments(effectiveCloudUid)?.safeCatch(emptyList(), "payments") ?: flowOf(emptyList<PaymentRecord>()),
        academyRepo?.takeIf { hasFirebaseSession() }?.observeUserCertificates(effectiveCloudUid)?.safeCatch(emptyList(), "certs") ?: flowOf(emptyList<CertificateRecord>()),
        localStore.observeEnrollments(currentUserId),
        localStore.observeLessonProgress(currentUserId),
        localStore.observeNotifications(currentUserId),
        localStore.observeUserLabSubmissions(currentUserId),
        localStore.observeUserExamAttempts(currentUserId),
        localStore.observeUserPayments(currentUserId),
        localStore.observeUserCertificates(currentUserId),
        localStore.observeUserCompletedUnitActivities(currentUserId)
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val enr = mergeByKey(arr[0] as List<Enrollment>, arr[7] as List<Enrollment>) { it.courseId }
        @Suppress("UNCHECKED_CAST")
        val prog = mergeByKey(arr[1] as List<LessonProgress>, arr[8] as List<LessonProgress>) { "${it.courseId}_${it.lessonId}" }
        @Suppress("UNCHECKED_CAST")
        val notifs = mergeByKey(arr[2] as List<NotificationItem>, arr[9] as List<NotificationItem>) { it.id.ifBlank { it.title } }
        @Suppress("UNCHECKED_CAST")
        val labs = mergeByKey(arr[3] as List<LabSubmission>, arr[10] as List<LabSubmission>) { it.labId }
        @Suppress("UNCHECKED_CAST")
        val exams = mergeByKey(arr[4] as List<ExamAttempt>, arr[11] as List<ExamAttempt>) { it.id.ifBlank { "${it.examId}_${it.attemptNumber}" } }
        @Suppress("UNCHECKED_CAST")
        val pays = mergeByKey(arr[5] as List<PaymentRecord>, arr[12] as List<PaymentRecord>) { it.reference }
        @Suppress("UNCHECKED_CAST")
        val certs = mergeByKey(arr[6] as List<CertificateRecord>, arr[13] as List<CertificateRecord>) { it.certificateNumber }
        @Suppress("UNCHECKED_CAST")
        val unitActivityResponses = arr[14] as Map<String, String>
        StudentBundle(enr, prog, notifs, labs, exams, pays, certs, unitActivityResponses)
    }

    private fun mergeDirectoryUsers(cloudUsers: List<UserProfile>, localUsers: List<UserProfile>): List<UserProfile> {
        if (cloudUsers.isNotEmpty()) {
            localStore.mergeCloudUsers(cloudUsers)
        }
        val combined = linkedMapOf<String, UserProfile>()
        (localUsers + cloudUsers).forEach { rawUser ->
            val cleanEmail = LocalAuthManager.normalizeEmail(rawUser.email)
            val key = cleanEmail.ifBlank { rawUser.userId }
            if (key.isBlank()) return@forEach
            val isAdmin = localAuth.isSuperAdminEmail(cleanEmail)
            val canonicalId = if (isAdmin) {
                LocalAuthManager.CANONICAL_SUPER_ADMIN_ID
            } else {
                combined[key]?.userId ?: LocalAuthManager.deterministicUid(cleanEmail).takeIf { cleanEmail.isNotBlank() } ?: rawUser.userId
            }
            val parsedRawRole = UserRole.fromRaw(rawUser.role)
            val parsedExistingRole = combined[key]?.role?.let { UserRole.fromRaw(it) }
            val effectiveRole = when {
                isAdmin -> UserRole.SUPER_ADMIN.name
                parsedRawRole == UserRole.ADMIN || parsedRawRole == UserRole.INSTRUCTOR -> parsedRawRole.name
                parsedExistingRole == UserRole.ADMIN || parsedExistingRole == UserRole.INSTRUCTOR -> parsedExistingRole.name
                else -> UserRole.STUDENT.name
            }
            val existing = combined[key]
            combined[key] = if (existing == null) {
                rawUser.copy(
                    id = canonicalId,
                    userId = canonicalId,
                    email = cleanEmail.ifBlank { rawUser.email },
                    role = effectiveRole,
                    fullName = rawUser.fullName.ifBlank { LocalAuthManager.defaultDisplayName(cleanEmail) }
                )
            } else {
                existing.copy(
                    id = canonicalId,
                    userId = canonicalId,
                    email = cleanEmail.ifBlank { existing.email },
                    role = effectiveRole,
                    fullName = existing.fullName.ifBlank { rawUser.fullName },
                    country = existing.country.ifBlank { rawUser.country },
                    accountStatus = rawUser.accountStatus.ifBlank { existing.accountStatus },
                    streakDays = maxOf(existing.streakDays, rawUser.streakDays),
                    achievementPoints = maxOf(existing.achievementPoints, rawUser.achievementPoints)
                )
            }
        }
        return combined.values.sortedWith(
            compareByDescending<UserProfile> { localAuth.isSuperAdminEmail(it.email) }
                .thenBy { LocalAuthManager.normalizeEmail(it.email) }
        )
    }

    private val adminBundleFlow: Flow<AdminBundle> = roleFlow.flatMapLatest { role ->
        when (role) {
            UserRole.ADMIN, UserRole.SUPER_ADMIN -> combine(
                adminRepo?.takeIf { hasFirebaseSession() }?.observeAllUsers()?.safeCatch(emptyList(), "allUsers") ?: flowOf(emptyList<UserProfile>()),
                adminRepo?.takeIf { hasFirebaseSession() }?.observeAllPayments()?.safeCatch(emptyList(), "allPayments") ?: flowOf(emptyList<PaymentRecord>()),
                adminRepo?.takeIf { hasFirebaseSession() }?.observeAllCertificates()?.safeCatch(emptyList(), "allCerts") ?: flowOf(emptyList<CertificateRecord>()),
                adminRepo?.takeIf { hasFirebaseSession() }?.observeAllLabSubmissions()?.safeCatch(emptyList(), "allLabs") ?: flowOf(emptyList<LabSubmission>()),
                adminRepo?.takeIf { hasFirebaseSession() }?.observeAllExamAttempts()?.safeCatch(emptyList(), "allExams") ?: flowOf(emptyList<ExamAttempt>()),
                adminRepo?.takeIf { hasFirebaseSession() }?.observeAllContactMessages()?.safeCatch(emptyList(), "allMsgs") ?: flowOf(emptyList<ContactMessage>()),
                adminRepo?.takeIf { hasFirebaseSession() }?.observeAuditLogs()?.safeCatch(emptyList(), "auditLogs") ?: flowOf(emptyList<AuditLog>()),
                localStore.observeAllUsers(),
                localStore.observeAllPayments(),
                localStore.observeAllCertificates(),
                localStore.observeAllLabSubmissions(),
                localStore.observeAllExamAttempts(),
                localStore.observeAllMessages(),
                localStore.observeAuditLogs()
            ) { arr ->
                @Suppress("UNCHECKED_CAST")
                AdminBundle(
                    users = mergeDirectoryUsers(arr[0] as List<UserProfile>, arr[7] as List<UserProfile>),
                    payments = mergeByKey(arr[1] as List<PaymentRecord>, arr[8] as List<PaymentRecord>) { it.reference },
                    certificates = mergeByKey(arr[2] as List<CertificateRecord>, arr[9] as List<CertificateRecord>) { it.certificateNumber },
                    labSubs = mergeByKey(arr[3] as List<LabSubmission>, arr[10] as List<LabSubmission>) { it.id.ifBlank { "${it.userId}_${it.labId}" } },
                    examAttempts = mergeByKey(arr[4] as List<ExamAttempt>, arr[11] as List<ExamAttempt>) { it.id.ifBlank { "${it.userId}_${it.examId}_${it.attemptNumber}" } },
                    messages = mergeByKey(arr[5] as List<ContactMessage>, arr[12] as List<ContactMessage>) { it.id.ifBlank { it.subject } },
                    auditLogs = mergeByKey(arr[6] as List<AuditLog>, arr[13] as List<AuditLog>) { it.id.ifBlank { "${it.action}_${it.targetId}" } }
                )
            }
            UserRole.INSTRUCTOR -> combine(
                adminRepo?.takeIf { hasFirebaseSession() }?.observeInstructorLabSubmissions(effectiveCloudUid)?.safeCatch(emptyList(), "instLabs") ?: flowOf(emptyList<LabSubmission>()),
                adminRepo?.takeIf { hasFirebaseSession() }?.observeInstructorExamAttempts(effectiveCloudUid)?.safeCatch(emptyList(), "instExams") ?: flowOf(emptyList<ExamAttempt>()),
                localStore.observeAllLabSubmissions(),
                localStore.observeAllExamAttempts()
            ) { cLabs, cExams, lLabs, lExams ->
                AdminBundle(
                    labSubs = mergeByKey(cLabs, lLabs) { it.id },
                    examAttempts = mergeByKey(cExams, lExams) { it.id }
                )
            }
            UserRole.STUDENT -> flowOf(AdminBundle())
        }
    }

    private val modularBundleFlow: Flow<Triple<ModularLmsStateSlice, Boolean, String?>> = combine(
        localStore.observeModularState(),
        modular.isExtractingDocument,
        modular.activeAiGenerationMessage
    ) { slice, extracting, aiMsg ->
        Triple(slice, extracting, aiMsg)
    }

    private val coreDashboardStateFlow: Flow<AcademyDashboardState> = combine(
        profileFlow,
        roleFlow,
        catalogFlow,
        studentDataFlow,
        adminBundleFlow,
        prefsRepo.isDarkMode,
        _bannerMessage,
        _errorMessage,
        _isIssuingCertificate,
        _certificateIssuanceError
    ) { arr ->
        val profile = arr[0] as UserProfile?
        val role = arr[1] as UserRole
        val catalog = arr[2] as CatalogBundle
        val student = arr[3] as StudentBundle
        val admin = arr[4] as AdminBundle
        val darkMode = arr[5] as Boolean
        val banner = arr[6] as String?
        val err = arr[7] as String?
        val isIssuingCert = arr[8] as Boolean
        val certError = arr[9] as String?

        AcademyDashboardState(
            isLoading = false,
            profile = profile,
            role = role,
            isCloudSynced = hasFirebaseSession(),
            academies = catalog.academies,
            courses = catalog.courses,
            labs = catalog.labs,
            exams = catalog.exams,
            pricingPlans = catalog.pricing,
            cmsContent = catalog.cms,
            customLessonsByCourse = catalog.customLessons,
            unitLabActivities = catalog.unitLabActivities,
            completedUnitActivityIds = student.unitActivityResponses.keys,
            unitActivityResponses = student.unitActivityResponses,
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
            errorMessage = err,
            isIssuingCertificate = isIssuingCert,
            certificateIssuanceError = certError
        )
    }

    val uiState: StateFlow<AcademyDashboardState> = combine(
        coreDashboardStateFlow,
        modularBundleFlow
    ) { dash, modTriple ->
        dash.copy(
            modularState = modTriple.first,
            isExtractingDocument = modTriple.second,
            activeAiGenerationMessage = modTriple.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AcademyDashboardState(
            role = if (localAuth.isSuperAdminEmail(currentUserEmail)) UserRole.SUPER_ADMIN else UserRole.STUDENT,
            isCloudSynced = hasFirebaseSession()
        )
    )

    fun observeLessonsForCourse(courseId: String): Flow<List<CourseLesson>> {
        val cloudFlow = academyRepo?.takeIf { hasFirebaseSession() }?.observeCourseLessons(courseId)
            ?.safeCatch(emptyList(), "lessons_$courseId")
            ?: flowOf(emptyList())
        return combine(cloudFlow, localStore.observeCustomLessonsForCourse(courseId)) { cloud, local ->
            (DefaultCatalog.lessonsByCourse[courseId].orEmpty() + cloud + local)
                .associateBy { it.id }
                .values
                .sortedBy { it.orderIndex }
        }
    }

    fun observeQuestionsForExam(examId: String): Flow<List<ExamQuestion>> {
        val cloudFlow = academyRepo?.takeIf { hasFirebaseSession() }?.observeExamQuestions(examId)
            ?.safeCatch(emptyList(), "questions_$examId")
            ?: flowOf(emptyList())
        return combine(
            cloudFlow,
            localStore.observeCustomQuestionsForExam(examId),
            localStore.observeDeletedQuestionIdsForExam(examId)
        ) { cloud, local, deleted ->
            (DefaultCatalog.questionsByExam[examId].orEmpty() + cloud + local)
                .associateBy { it.id }
                .values
                .filter { it.id !in deleted }
                .toList()
        }
    }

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
            localStore.updateProfile(currentUserId, currentUserEmail, fullName, phone, country, bio, photoUrl, emailNotifications)
            if (hasFirebaseSession()) {
                academyRepo?.updateProfile(fullName, phone, country, bio, photoUrl, emailNotifications)
            }
            _bannerMessage.value = "Profile updated successfully."
        }
    }

    fun enrollInCourse(course: Course, totalLessons: Int) {
        viewModelScope.launch {
            val mergedCount = (DefaultCatalog.lessonsByCourse[course.id].orEmpty() +
                uiState.value.customLessonsByCourse[course.id].orEmpty())
                .distinctBy { it.id }
                .size
                .coerceAtLeast(totalLessons)
                .coerceAtLeast(1)
            localStore.enrollInCourse(currentUserId, course, mergedCount)
            if (hasFirebaseSession()) {
                academyRepo?.enrollInCourse(course, mergedCount)
            }
            _bannerMessage.value = "Enrolled in ${course.title}!"
        }
    }

    fun completeLesson(course: Course, lessonId: String, allLessonIds: List<String>, enrollment: Enrollment?) {
        viewModelScope.launch {
            localStore.enrollInCourse(currentUserId, course, allLessonIds.size)
            localStore.markLessonCompleted(currentUserId, course, lessonId, allLessonIds)
            if (hasFirebaseSession()) {
                if (enrollment == null) {
                    academyRepo?.enrollInCourse(course, allLessonIds.size)
                }
                academyRepo?.markLessonCompleted(
                    course = course,
                    lessonId = lessonId,
                    allLessonIds = allLessonIds,
                    completedLabIds = enrollment?.completedLabIds.orEmpty(),
                    examPassed = enrollment?.examPassed ?: false,
                    bestExamScore = enrollment?.bestExamScore ?: 0L
                )
            }
            _bannerMessage.value = "Lesson marked completed (+20 XP)!"
            val verifiedPayment = uiState.value.payments.firstOrNull {
                it.courseId == course.id && it.status == "VERIFIED" && it.verifiedOnBackend
            }
            val alreadyCertified = uiState.value.certificates.any { it.courseId == course.id && it.verifyUrl.isNotBlank() }
            val updatedEnrollment = localStore.observeEnrollments(currentUserId).first().firstOrNull { it.courseId == course.id }
            if (!alreadyCertified && verifiedPayment != null && updatedEnrollment?.certEligible == true) {
                issueCertificateFromVerifiedPayment(verifiedPayment)
            }
        }
    }

    fun evaluateAndSubmitLab(lab: PracticalLab, submissionText: String, enrollment: Enrollment?) {
        if (submissionText.isBlank()) {
            _errorMessage.value = "Please enter your solution before submitting."
            return
        }
        val studentName = uiState.value.profile?.fullName?.ifBlank { null } ?: LocalAuthManager.defaultDisplayName(currentUserEmail)
        val keywords = lab.expectedKeywords
        val matched = if (keywords.isEmpty()) 1 else keywords.count { kw ->
            submissionText.contains(kw, ignoreCase = true)
        }
        val autoScore = if (keywords.isEmpty()) 100L else ((matched * 100L) / keywords.size).coerceIn(20L, 100L)
        viewModelScope.launch {
            localStore.submitPracticalLab(
                userId = currentUserId,
                labId = lab.id,
                courseId = lab.courseId,
                instructorId = lab.instructorId,
                studentName = studentName,
                submissionText = submissionText,
                autoScore = autoScore
            )
            if (hasFirebaseSession()) {
                academyRepo?.submitPracticalLab(lab, studentName, submissionText, autoScore, enrollment)
            }
            _bannerMessage.value = if (autoScore >= 60L) {
                "Lab passed automated sandbox check ($autoScore/100)!"
            } else {
                "Lab submitted ($autoScore/100). Include key requirements for passing credit."
            }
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
        val studentName = uiState.value.profile?.fullName?.ifBlank { null } ?: LocalAuthManager.defaultDisplayName(currentUserEmail)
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
                val expectedWords = q.correctAnswerText.split(" ").filter { it.length >= 2 }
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
            val targetCourse = uiState.value.courses.firstOrNull { it.id == exam.courseId }
            if (targetCourse != null) {
                val lessonCount = DefaultCatalog.lessonsByCourse[targetCourse.id]?.size ?: targetCourse.lessonCount.toInt()
                localStore.enrollInCourse(currentUserId, targetCourse, lessonCount)
            }
            localStore.recordExamAttempt(
                userId = currentUserId,
                exam = exam,
                studentName = studentName,
                attemptNumber = attemptNum,
                objectiveScorePercent = pct,
                finalScorePercent = pct,
                passed = passed,
                hasShortAnswers = hasShort,
                shortAnswersSummary = summaryBuilder.toString()
            )
            if (hasFirebaseSession()) {
                academyRepo?.recordExamAttempt(
                    exam = exam,
                    studentName = studentName,
                    attemptNumber = attemptNum,
                    objectiveScorePercent = pct,
                    finalScorePercent = pct,
                    passed = passed,
                    hasShortAnswers = hasShort,
                    shortAnswersSummary = summaryBuilder.toString(),
                    enrollment = enrollment
                )
            }
            _bannerMessage.value = if (passed) {
                "Congratulations! You passed ${exam.title} with $pct%."
            } else {
                "Exam scored $pct% (Pass mark: ${exam.passMarkPercent}%). Review materials and retry."
            }
            if (passed) {
                val verifiedPayment = uiState.value.payments.firstOrNull {
                    it.courseId == exam.courseId && it.status == "VERIFIED" && it.verifiedOnBackend
                }
                val alreadyCertified = uiState.value.certificates.any { it.courseId == exam.courseId && it.verifyUrl.isNotBlank() }
                val latestEnrollment = localStore.observeEnrollments(currentUserId).first().firstOrNull { it.courseId == exam.courseId }
                if (!alreadyCertified && verifiedPayment != null && (latestEnrollment?.progressPercent ?: 0L) >= 100L) {
                    issueCertificateFromVerifiedPayment(verifiedPayment)
                }
            }
        }
    }

    fun openGeneralPaymentModal(preselectedCourse: Course? = null) {
        val defaultCourse = preselectedCourse
            ?: uiState.value.courses.firstOrNull { c -> uiState.value.enrollments.any { it.courseId == c.id } }
            ?: uiState.value.courses.firstOrNull()
            ?: DefaultCatalog.courses.first()
        val enrollment = uiState.value.enrollments.firstOrNull { it.courseId == defaultCourse.id }
        val tier = CertificateTier.fromRaw(defaultCourse.certificateTier)
        val configuredPlan = uiState.value.pricingPlans.firstOrNull { it.tier == tier.name }
        val amount = configuredPlan?.priceNgn ?: tier.defaultPriceNgn
        val reference = BankPaymentConfig.generateTransferReference()
        _bankPaymentModal.value = BankPaymentModalState(
            isOpen = true,
            allowCourseSelection = true,
            course = defaultCourse,
            enrollment = enrollment,
            tier = tier,
            amountNgn = amount,
            reference = reference,
            channel = BankPaymentConfig.CHANNEL_BANK_TRANSFER,
            statusNote = "Transfer or deposit ${BankPaymentConfig.formatNgn(amount)} to Moniepoint MFB (${BankPaymentConfig.ACCOUNT_NUMBER}) and upload your payment receipt below."
        )
    }

    fun selectModalCourseAndTier(course: Course, tier: CertificateTier) {
        val configuredPlan = uiState.value.pricingPlans.firstOrNull { it.tier == tier.name }
        val amount = configuredPlan?.priceNgn ?: tier.defaultPriceNgn
        val enrollment = uiState.value.enrollments.firstOrNull { it.courseId == course.id }
        _bankPaymentModal.value = _bankPaymentModal.value.copy(
            course = course,
            enrollment = enrollment,
            tier = tier,
            amountNgn = amount,
            statusNote = "Transfer or deposit ${BankPaymentConfig.formatNgn(amount)} to Moniepoint MFB (${BankPaymentConfig.ACCOUNT_NUMBER}) and upload your payment receipt below."
        )
    }

    fun openCertificationCheckout(course: Course, enrollment: Enrollment) {
        if (enrollment.progressPercent < 100L || !enrollment.examPassed) {
            _errorMessage.value = "Complete all lessons and pass the final exam before claiming your certificate. You can still upload payment receipts anytime in the Payments tab."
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
            allowCourseSelection = false,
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
            allowCourseSelection = false,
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
        val course = modal.course ?: uiState.value.courses.firstOrNull() ?: DefaultCatalog.courses.first()
        val studentName = uiState.value.profile?.fullName?.ifBlank { null }
            ?: currentUserDisplayName?.takeIf { it.isNotBlank() }
            ?: LocalAuthManager.defaultDisplayName(currentUserEmail)
        val studentEmail = uiState.value.profile?.email?.ifBlank { null } ?: currentUserEmail

        if (payerName.trim().length < 2) {
            _bankPaymentModal.value = modal.copy(statusNote = "Please enter the sender or depositor account name.")
            return
        }
        if (receiptImageBase64.isBlank()) {
            _bankPaymentModal.value = modal.copy(statusNote = "Please select or upload an image of your bank transfer receipt or deposit slip.")
            return
        }

        viewModelScope.launch {
            _bankPaymentModal.value = modal.copy(isProcessing = true, statusNote = "Uploading payment receipt for verification...")
            val existingId = modal.existingPaymentId
            if (!existingId.isNullOrBlank()) {
                localStore.resubmitPaymentReceipt(
                    paymentId = existingId,
                    channel = channel,
                    payerName = payerName,
                    payerBank = payerBank,
                    transferReference = transferReference,
                    receiptFileName = receiptFileName,
                    receiptImageBase64 = receiptImageBase64
                )
                if (hasFirebaseSession()) {
                    academyRepo?.resubmitPaymentReceipt(
                        paymentId = existingId,
                        channel = channel,
                        payerName = payerName,
                        payerBank = payerBank,
                        transferReference = transferReference,
                        receiptFileName = receiptFileName,
                        receiptImageBase64 = receiptImageBase64
                    )
                }
                _bankPaymentModal.value = BankPaymentModalState()
                _bannerMessage.value = "Updated receipt (${modal.reference}) uploaded! Awaiting Admin verification."
            } else {
                localStore.submitBankPaymentWithReceipt(
                    userId = currentUserId,
                    studentName = studentName,
                    studentEmail = studentEmail,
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
                )
                if (hasFirebaseSession()) {
                    academyRepo?.submitBankPaymentWithReceipt(
                        studentName = studentName,
                        studentEmail = studentEmail,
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
                    )
                }
                _bankPaymentModal.value = BankPaymentModalState()
                _bannerMessage.value = "Receipt uploaded! Awaiting Admin verification against Moniepoint MFB (${BankPaymentConfig.ACCOUNT_NUMBER})."
            }
        }
    }

    fun issueCertificateFromVerifiedPayment(payment: PaymentRecord) {
        if (_isIssuingCertificate.value) return
        val course = uiState.value.courses.firstOrNull { it.id == payment.courseId } ?: return
        val enrollment = uiState.value.enrollments.firstOrNull { it.courseId == payment.courseId }
        if (enrollment == null || enrollment.progressPercent < 100L || !enrollment.examPassed) {
            _errorMessage.value = "Complete all course lessons and pass the final exam before issuing your certificate."
            return
        }
        val studentName = uiState.value.profile?.fullName?.ifBlank { null }
            ?: payment.studentName.ifBlank { LocalAuthManager.defaultDisplayName(currentUserEmail) }
        val examIdsForCourse = uiState.value.exams.filter { it.courseId == course.id }.map { it.id }.toSet()
        val bestAttemptScore = uiState.value.examAttempts
            .filter { it.courseId == course.id || it.examId in examIdsForCourse }
            .maxOfOrNull { it.finalScorePercent }
        val finalScore = (bestAttemptScore ?: enrollment.bestExamScore).coerceIn(0L, 100L)
        val issueDate = CertificateIssuerService.todayIsoDate()

        pendingCertificateRetryPayment = payment
        _certificateIssuanceError.value = null
        _isIssuingCertificate.value = true

        viewModelScope.launch {
            val remoteRes = CertificateIssuerService.issueCertificate(
                fullName = studentName,
                courseName = course.title,
                issueDate = issueDate,
                score = finalScore
            )
            if (remoteRes.isFailure) {
                _isIssuingCertificate.value = false
                _certificateIssuanceError.value = CertificateIssuerService.ISSUANCE_FAILED_MESSAGE
                _errorMessage.value = CertificateIssuerService.ISSUANCE_FAILED_MESSAGE
                return@launch
            }

            val issuedPayload = remoteRes.getOrThrow()
            val cloudRepo = academyRepo?.takeIf { hasFirebaseSession() }
            val persistRes = if (cloudRepo != null) {
                val cloudRes = cloudRepo.issueCertificateAfterVerification(
                    studentName = studentName,
                    course = course,
                    enrollment = enrollment,
                    tier = payment.tier,
                    paymentReference = payment.reference,
                    certificateCode = issuedPayload.certificateCode,
                    verifyUrl = issuedPayload.verifyUrl,
                    issueDate = issueDate,
                    finalScore = finalScore
                )
                localStore.issueCertificateAfterVerification(
                    userId = currentUserId,
                    studentName = studentName,
                    course = course,
                    tier = payment.tier,
                    paymentReference = payment.reference,
                    certificateCode = issuedPayload.certificateCode,
                    verifyUrl = issuedPayload.verifyUrl,
                    issueDate = issueDate,
                    finalScore = finalScore
                ).let { localRes ->
                    if (cloudRes.isSuccess) cloudRes else localRes
                }
            } else {
                localStore.issueCertificateAfterVerification(
                    userId = currentUserId,
                    studentName = studentName,
                    course = course,
                    tier = payment.tier,
                    paymentReference = payment.reference,
                    certificateCode = issuedPayload.certificateCode,
                    verifyUrl = issuedPayload.verifyUrl,
                    issueDate = issueDate,
                    finalScore = finalScore
                )
            }

            _isIssuingCertificate.value = false
            persistRes.onSuccess { cert ->
                pendingCertificateRetryPayment = null
                _certificateIssuanceError.value = null
                _bannerMessage.value = "Certificate ${cert.certificateNumber} issued!"
            }.onFailure { err ->
                _certificateIssuanceError.value = CertificateIssuerService.ISSUANCE_FAILED_MESSAGE
                _errorMessage.value = err.localizedMessage ?: CertificateIssuerService.ISSUANCE_FAILED_MESSAGE
            }
        }
    }

    fun retryCertificateIssuance() {
        val payment = pendingCertificateRetryPayment
            ?: uiState.value.payments.firstOrNull { pay ->
                pay.status == "VERIFIED" &&
                    pay.verifiedOnBackend &&
                    uiState.value.certificates.none { it.courseId == pay.courseId && it.verifyUrl.isNotBlank() }
            }
        if (payment != null) {
            issueCertificateFromVerifiedPayment(payment)
        } else {
            _certificateIssuanceError.value = CertificateIssuerService.ISSUANCE_FAILED_MESSAGE
        }
    }

    fun dismissCertificateIssuanceError() {
        _certificateIssuanceError.value = null
    }

    fun verifyCertificate(query: String) {
        if (query.isBlank()) {
            _errorMessage.value = "Enter a Certificate Code or Verify URL."
            return
        }
        viewModelScope.launch {
            _verifySearched.value = true
            val localMatch = localStore.verifyCertificate(query)
            if (localMatch != null) {
                _verifiedCertResult.value = localMatch
                return@launch
            }
            val cloudRepo = academyRepo?.takeIf { hasFirebaseSession() }
            if (cloudRepo != null) {
                cloudRepo.verifyCertificatePublic(query)
                    .onSuccess { found -> _verifiedCertResult.value = found }
                    .onFailure { _verifiedCertResult.value = null }
            } else {
                _verifiedCertResult.value = null
            }
        }
    }

    fun submitContactInquiry(subject: String, message: String) {
        val senderName = uiState.value.profile?.fullName?.ifBlank { null } ?: LocalAuthManager.defaultDisplayName(currentUserEmail)
        val senderEmail = uiState.value.profile?.email?.ifBlank { null } ?: currentUserEmail
        if (subject.isBlank() || message.isBlank()) {
            _errorMessage.value = "Please enter both subject and message."
            return
        }
        viewModelScope.launch {
            localStore.submitContactMessage(currentUserId, senderName, senderEmail, subject, message)
            if (hasFirebaseSession()) {
                academyRepo?.submitContactMessage(senderName, senderEmail, subject, message)
            }
            _bannerMessage.value = "Message sent to Debels ICT Solutions support."
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            localStore.markNotificationRead(currentUserId, notificationId)
            if (hasFirebaseSession() && notificationId != "*") {
                academyRepo?.markNotificationRead(notificationId)
            }
        }
    }

    // --- Admin & Instructor Actions ---
    fun changeSuperAdminPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        if (newPassword.length < 6) {
            onResult(false, "New password must be at least 6 characters long.")
            return
        }
        if (newPassword != confirmPassword) {
            onResult(false, "New password and confirmation do not match.")
            return
        }
        val targetEmail = if (localAuth.isSuperAdminEmail(currentUserEmail)) {
            currentUserEmail
        } else {
            LocalAuthManager.SUPER_ADMIN_EMAIL
        }
        viewModelScope.launch {
            val localRes = localAuth.changePassword(targetEmail, currentPassword, newPassword)
            if (localRes.isFailure) {
                onResult(false, localRes.exceptionOrNull()?.localizedMessage ?: "Current password is incorrect.")
                return@launch
            }
            val fbUser = firebaseAuth?.currentUser
            if (fbUser != null) {
                try {
                    fbUser.updatePassword(newPassword).await()
                } catch (e: Exception) {
                    onResult(true, "Local admin password updated. Note: Firebase cloud password requires recent login (${e.localizedMessage ?: "re-auth needed"}). ")
                    return@launch
                }
            }
            _bannerMessage.value = "Super Admin password successfully updated!"
            onResult(true, "Super Admin password successfully updated! Use your new password next time you sign in.")
        }
    }

    fun createAcademy(code: String, title: String, description: String, topicsCsv: String) {
        val topics = topicsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        viewModelScope.launch {
            localStore.createAcademy(currentUserEmail, code, title, description, topics)
            if (hasFirebaseSession()) {
                adminRepo?.createAcademy(code, title, description, topics)
            }
            _bannerMessage.value = "Academy '$title' created!"
        }
    }

    fun createCourse(academy: Academy, title: String, summary: String, level: String, hours: Long, priceNgn: Long, tier: String) {
        val name = uiState.value.profile?.fullName ?: "Debels Instructor"
        viewModelScope.launch {
            localStore.createCourse(currentUserEmail, currentUserId, academy, title, summary, level, hours, priceNgn, tier, name)
            if (hasFirebaseSession()) {
                adminRepo?.createCourse(academy, title, summary, level, hours, priceNgn, tier, name)
            }
            _bannerMessage.value = "Course '$title' published!"
        }
    }

    fun updateUserRoleAndStatus(target: UserProfile, newRole: String, newStatus: String) {
        viewModelScope.launch {
            localStore.updateUserRoleAndStatus(currentUserEmail, target.userId, target.email, newRole, newStatus)
            if (hasFirebaseSession()) {
                adminRepo?.updateUserRoleAndStatus(target.userId, target.email, newRole, newStatus)
            }
            _bannerMessage.value = "Updated ${target.fullName} ($newRole / $newStatus)."
        }
    }

    fun updatePricingPlan(plan: PricingPlan, newPriceNgn: Long) {
        viewModelScope.launch {
            localStore.updatePricingPlan(currentUserEmail, plan, newPriceNgn)
            if (hasFirebaseSession()) {
                adminRepo?.updatePricingPlan(plan, newPriceNgn)
            }
            _bannerMessage.value = "Updated ${plan.title} to ${BankPaymentConfig.formatNgn(newPriceNgn)}."
        }
    }

    fun updateCertificateStatus(certId: String, newStatus: String, reason: String) {
        viewModelScope.launch {
            localStore.updateCertificateStatus(currentUserEmail, certId, newStatus, reason)
            if (hasFirebaseSession()) {
                adminRepo?.updateCertificateStatus(certId, newStatus, reason)
            }
            _bannerMessage.value = "Certificate status updated to $newStatus."
        }
    }

    fun adminReviewBankPayment(payment: PaymentRecord, newStatus: String, verified: Boolean, note: String) {
        viewModelScope.launch {
            localStore.reviewBankPayment(currentUserEmail, payment, newStatus, verified, note)
            if (hasFirebaseSession()) {
                adminRepo?.reviewBankPayment(payment, newStatus, verified, note)
            }
            _bannerMessage.value = "Payment ${payment.reference} marked $newStatus."
        }
    }

    fun upsertCms(docId: String?, type: String, slug: String, title: String, subtitle: String, body: String) {
        viewModelScope.launch {
            localStore.upsertCms(currentUserEmail, docId, type, slug, title, subtitle, body)
            if (hasFirebaseSession()) {
                adminRepo?.upsertCmsContent(docId, type, slug, title, subtitle, body)
            }
            _bannerMessage.value = "Website content published."
        }
    }

    fun gradeLabSubmission(submissionId: String, score: Long, feedback: String) {
        viewModelScope.launch {
            localStore.gradeLabSubmission(submissionId, score, feedback)
            if (hasFirebaseSession()) {
                adminRepo?.gradeLabSubmission(submissionId, score, feedback)
            }
            _bannerMessage.value = "Lab graded ($score/100)."
        }
    }

    fun gradeExamAttempt(attemptId: String, score: Long, feedback: String) {
        viewModelScope.launch {
            localStore.gradeExamAttempt(attemptId, score, 70L, feedback)
            if (hasFirebaseSession()) {
                adminRepo?.gradeExamAttempt(attemptId, score, 70L, feedback)
            }
            _bannerMessage.value = "Exam attempt graded ($score%)."
        }
    }

    fun saveCourseLesson(
        courseId: String,
        existingLessonId: String?,
        sectionTitle: String,
        title: String,
        contentType: String,
        bodyMarkdown: String,
        codeSnippet: String,
        videoUrl: String,
        attachmentName: String,
        durationMinutes: Long
    ) {
        if (title.trim().length < 2 || bodyMarkdown.trim().length < 5) {
            _errorMessage.value = "Enter a lesson title and study material notes before publishing."
            return
        }
        val existingList = (DefaultCatalog.lessonsByCourse[courseId].orEmpty() +
            uiState.value.customLessonsByCourse[courseId].orEmpty())
            .associateBy { it.id }
        val existing = existingLessonId?.let { existingList[it] }
        val lessonId = existing?.id ?: "les_${courseId.takeLast(6)}_${UUID.randomUUID().toString().take(6)}"
        val nextOrder = existing?.orderIndex ?: ((existingList.values.maxOfOrNull { it.orderIndex } ?: 0L) + 1L)
        val lesson = CourseLesson(
            id = lessonId,
            courseId = courseId,
            sectionTitle = sectionTitle.trim().ifBlank { "Unit ${nextOrder.coerceAtLeast(1L)}" }.take(120),
            title = title.trim().take(150),
            contentType = contentType.ifBlank { if (videoUrl.isNotBlank()) "VIDEO" else "TEXT" },
            bodyMarkdown = bodyMarkdown.trim().take(10000),
            codeSnippet = codeSnippet.trim().take(5000),
            videoUrl = videoUrl.trim().take(500),
            attachmentName = attachmentName.trim().take(200),
            durationMinutes = durationMinutes.coerceIn(1L, 600L),
            orderIndex = nextOrder,
            published = true
        )
        viewModelScope.launch {
            localStore.upsertCourseLesson(currentUserEmail, lesson)
            if (hasFirebaseSession()) {
                adminRepo?.upsertCourseLesson(lesson)
            }
            _bannerMessage.value = "Study notes & video lesson '${lesson.title}' published to Student Portal!"
        }
    }

    fun saveExaminationSettings(
        courseId: String,
        examTitle: String,
        durationMinutes: Long,
        passMarkPercent: Long,
        maxAttempts: Long,
        randomizeQuestions: Boolean
    ) {
        if (examTitle.trim().length < 2) {
            _errorMessage.value = "Enter a valid examination title."
            return
        }
        val existing = uiState.value.exams.firstOrNull { it.courseId == courseId }
        val exam = Examination(
            id = existing?.id ?: "exam_$courseId",
            courseId = courseId,
            instructorId = existing?.instructorId?.ifBlank { currentUserId } ?: currentUserId,
            title = examTitle.trim().take(150),
            durationMinutes = durationMinutes.coerceIn(5L, 360L),
            passMarkPercent = passMarkPercent.coerceIn(1L, 100L),
            maxAttempts = maxAttempts.coerceIn(1L, 20L),
            randomizeQuestions = randomizeQuestions,
            randomizeOptions = existing?.randomizeOptions ?: false,
            scheduledAtText = existing?.scheduledAtText?.ifBlank { "On-Demand" } ?: "On-Demand",
            published = true
        )
        viewModelScope.launch {
            localStore.upsertExamination(currentUserEmail, exam)
            if (hasFirebaseSession()) {
                adminRepo?.upsertExamination(exam)
            }
            _bannerMessage.value = "Exam settings saved for '${exam.title}'."
        }
    }

    fun saveExamQuestion(
        examId: String,
        courseId: String,
        existingQuestionId: String?,
        prompt: String,
        questionType: String,
        options: List<String>,
        correctOptionIndex: Long,
        correctAnswerText: String,
        points: Long
    ) {
        if (prompt.trim().length < 2) {
            _errorMessage.value = "Enter the exam question prompt based on your study material."
            return
        }
        val resolvedExamId = examId.ifBlank { "exam_$courseId" }
        val cleanOptions = when (questionType) {
            "MCQ" -> options.map { it.trim() }.filter { it.isNotBlank() }.take(6)
            "TRUE_FALSE" -> listOf("True", "False")
            else -> emptyList()
        }
        if (questionType == "MCQ" && cleanOptions.size < 2) {
            _errorMessage.value = "Provide at least 2 answer options for a multiple-choice question."
            return
        }
        if ((questionType == "SHORT_ANSWER" || questionType == "PRACTICAL") && correctAnswerText.isBlank()) {
            _errorMessage.value = "Enter expected grading keywords for this short-answer question."
            return
        }
        val qId = existingQuestionId ?: "q_${resolvedExamId.takeLast(6)}_${UUID.randomUUID().toString().take(6)}"
        val resolvedIndex = when (questionType) {
            "MCQ", "TRUE_FALSE" -> correctOptionIndex.coerceIn(0L, (cleanOptions.size - 1).coerceAtLeast(0).toLong())
            else -> -1L
        }
        val question = ExamQuestion(
            id = qId,
            examId = resolvedExamId,
            prompt = prompt.trim().take(1000),
            questionType = questionType,
            options = cleanOptions,
            correctOptionIndex = resolvedIndex,
            correctAnswerText = correctAnswerText.trim().take(500),
            points = points.coerceIn(1L, 100L),
            published = true
        )
        viewModelScope.launch {
            if (uiState.value.exams.none { it.courseId == courseId }) {
                val courseTitle = uiState.value.courses.firstOrNull { it.id == courseId }?.title ?: "Course"
                val defaultExam = Examination(
                    id = resolvedExamId,
                    courseId = courseId,
                    instructorId = currentUserId,
                    title = "$courseTitle Certification Examination",
                    durationMinutes = 30L,
                    passMarkPercent = 70L,
                    maxAttempts = 3L,
                    randomizeQuestions = false,
                    randomizeOptions = false,
                    scheduledAtText = "On-Demand",
                    published = true
                )
                localStore.upsertExamination(currentUserEmail, defaultExam)
                if (hasFirebaseSession()) adminRepo?.upsertExamination(defaultExam)
            }
            localStore.addOrUpdateExamQuestion(currentUserEmail, question)
            if (hasFirebaseSession()) {
                adminRepo?.upsertExamQuestion(question)
            }
            _bannerMessage.value = "Exam question published from study material!"
        }
    }

    fun deleteExamQuestion(examId: String, questionId: String) {
        viewModelScope.launch {
            localStore.deleteExamQuestion(currentUserEmail, examId, questionId)
            if (hasFirebaseSession()) {
                adminRepo?.deleteExamQuestion(examId, questionId)
            }
            _bannerMessage.value = "Exam question removed."
        }
    }

    fun planUnitLabActivity(
        course: Course,
        lesson: CourseLesson,
        activityNumber: Long,
        title: String,
        instruction: String,
        starterPrompt: String,
        expectedKeyword: String
    ) {
        if (title.trim().length < 2 || instruction.trim().length < 2) {
            _errorMessage.value = "Enter both activity title and practical instruction."
            return
        }
        val actId = "uact_${lesson.id}_${activityNumber.coerceIn(1L, 30L)}"
        val activity = UnitLabActivity(
            id = actId,
            courseId = course.id,
            unitId = lesson.id,
            unitTitle = lesson.title,
            activityNumber = activityNumber.coerceIn(1L, 30L),
            title = title.trim().take(150),
            instruction = instruction.trim().take(2000),
            starterPrompt = starterPrompt.trim().take(1000),
            expectedKeyword = expectedKeyword.trim().take(200),
            domain = DefaultLabCurriculum.domainForCourse(course),
            adminPlanned = true,
            published = true
        )
        viewModelScope.launch {
            localStore.upsertUnitLabActivity(currentUserEmail, activity)
            if (hasFirebaseSession()) {
                adminRepo?.upsertUnitLabActivity(activity)
            }
            _bannerMessage.value = "Live Lab Step #$activityNumber updated for '${lesson.title}'!"
        }
    }

    fun completeUnitLabActivity(
        course: Course,
        lesson: CourseLesson,
        activity: UnitLabActivity,
        responseText: String,
        totalUnitsInCourse: Int
    ) {
        if (responseText.isBlank()) {
            _errorMessage.value = "Enter your practical response or command before running verification."
            return
        }
        if (activity.expectedKeyword.isNotBlank() &&
            !responseText.contains(activity.expectedKeyword, ignoreCase = true)
        ) {
            _errorMessage.value = "Hint: include '${activity.expectedKeyword}' in your practical response for Step #${activity.activityNumber}."
            return
        }
        viewModelScope.launch {
            localStore.enrollInCourse(currentUserId, course, totalUnitsInCourse.coerceAtLeast(1))
            val isNew = localStore.completeUnitLabActivity(currentUserId, activity, responseText.trim())
            _bannerMessage.value = if (isNew) {
                "Unit '${lesson.title}' • Activity #${activity.activityNumber}/10 completed (+5 XP)!"
            } else {
                "Unit '${lesson.title}' • Activity #${activity.activityNumber} response updated."
            }
        }
    }

    fun seedCatalogNow() {
        viewModelScope.launch {
            val adm = adminRepo?.takeIf { hasFirebaseSession() }
            if (adm != null) {
                adm.seedCatalogIfAdmin()
                    .onSuccess { _bannerMessage.value = "Default Academies A–G and courses synced to Firestore." }
                    .onFailure { _errorMessage.value = it.localizedMessage ?: "Catalog sync requires Google/verified admin cloud session; local catalog is already active." }
            } else {
                _bannerMessage.value = "Default Academies A–G and all 7 courses are active in your local LMS vault."
            }
        }
    }

    private data class CatalogBundle(
        val academies: List<Academy>,
        val courses: List<Course>,
        val labs: List<PracticalLab>,
        val exams: List<Examination>,
        val pricing: List<PricingPlan>,
        val cms: List<CmsContent>,
        val customLessons: Map<String, List<CourseLesson>>,
        val unitLabActivities: List<UnitLabActivity>
    )

    private data class StudentBundle(
        val enrollments: List<Enrollment>,
        val progress: List<LessonProgress>,
        val notifications: List<NotificationItem>,
        val labSubs: List<LabSubmission>,
        val examAttempts: List<ExamAttempt>,
        val payments: List<PaymentRecord>,
        val certificates: List<CertificateRecord>,
        val unitActivityResponses: Map<String, String>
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
