package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.CertificateRecord
import com.example.data.model.Course
import com.example.data.model.Enrollment
import com.example.data.model.PaymentRecord
import com.example.data.remote.BankPaymentConfig
import com.example.ui.components.CertificateIssuanceErrorBanner
import com.example.ui.components.MoniepointBankDetailsCard
import com.example.ui.components.QrCodePreview
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.AcademyDashboardState
import com.example.util.QrAndPdfGenerator
import com.example.util.ReceiptImageHelper

private enum class StudentTab(val label: String) {
    OVERVIEW("My Learning"),
    EXAMS("Exams"),
    PAYMENTS("Payments & Receipts"),
    CERTIFICATES("Certificates"),
    UPDATES("Updates & Issues"),
    NOTIFICATIONS("Alerts")
}

@Composable
fun StudentDashboardScreen(
    state: AcademyDashboardState,
    onOpenCourseAtTab: (Course, Int) -> Unit,
    onEnrollCourse: (Course) -> Unit,
    onOpenCertificationCheckout: (Course, Enrollment) -> Unit,
    onOpenUploadReceipt: (Course?) -> Unit,
    onResubmitReceipt: (PaymentRecord) -> Unit,
    onIssueFromVerifiedPayment: (PaymentRecord) -> Unit,
    onRetryIssueCertificate: () -> Unit = {},
    onUpdateProfile: (String, String, String, String, String?, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    releaseIssuesCatalog: com.example.util.ReleaseIssuesCatalog = com.example.util.AppUpdateChecker.bundledFallbackCatalog(),
    isCheckingUpdates: Boolean = false,
    hasAvailableUpdate: Boolean = false,
    onLoadUpdateIssuesAndCheck: () -> Unit = {},
    onInstallAvailableUpdate: (com.example.util.ReleaseInfo) -> Unit = {}
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(StudentTab.OVERVIEW) }
    var showEditProfile by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(modifier = Modifier.widthIn(max = 1040.dp).fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(StudentTab.entries) { tab ->
                    val badgeCount = when (tab) {
                        StudentTab.NOTIFICATIONS -> state.notifications.count { it.unread }
                        StudentTab.PAYMENTS -> state.payments.count { it.status == "PENDING" }
                        StudentTab.UPDATES -> if (hasAvailableUpdate) 1 else 0
                        else -> 0
                    }
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                if (badgeCount > 0) "${tab.label} ($badgeCount)" else tab.label
                            )
                        },
                        modifier = Modifier.testTag("student_tab_${tab.name.lowercase()}")
                    )
                }
            }

            when (activeTab) {
                StudentTab.OVERVIEW -> StudentOverviewList(
                    state = state,
                    hasAvailableUpdate = hasAvailableUpdate,
                    isCheckingUpdates = isCheckingUpdates,
                    releaseIssuesCatalog = releaseIssuesCatalog,
                    onOpenUpdatesTab = { activeTab = StudentTab.UPDATES },
                    onLoadUpdateIssuesAndCheck = onLoadUpdateIssuesAndCheck,
                    onInstallAvailableUpdate = onInstallAvailableUpdate,
                    onEditProfile = { showEditProfile = true },
                    onOpenCourseAtTab = onOpenCourseAtTab,
                    onEnrollCourse = onEnrollCourse,
                    onOpenCheckout = onOpenCertificationCheckout,
                    onOpenUploadReceipt = onOpenUploadReceipt,
                    onIssueFromVerifiedPayment = onIssueFromVerifiedPayment,
                    onRetryIssueCertificate = onRetryIssueCertificate
                )
                StudentTab.EXAMS -> ExamHistoryTabList(
                    state = state,
                    onOpenCourseExam = { course -> onOpenCourseAtTab(course, 2) },
                    onEnrollAndStartExam = { course ->
                        onEnrollCourse(course)
                        onOpenCourseAtTab(course, 2)
                    }
                )
                StudentTab.PAYMENTS -> PaymentHistoryTabList(
                    state = state,
                    onOpenUploadReceipt = { onOpenUploadReceipt(null) },
                    onResubmitReceipt = onResubmitReceipt,
                    onIssueFromPayment = onIssueFromVerifiedPayment,
                    onRetryIssueCertificate = onRetryIssueCertificate
                )
                StudentTab.CERTIFICATES -> CertificatesTabList(
                    state = state,
                    onDownloadPdf = { cert -> QrAndPdfGenerator.shareCertificatePdf(context, cert) },
                    onIssueFromPayment = onIssueFromVerifiedPayment,
                    onRetryIssueCertificate = onRetryIssueCertificate
                )
                StudentTab.UPDATES -> AppUpdatesIssuesTabList(
                    catalog = releaseIssuesCatalog,
                    isCheckingUpdates = isCheckingUpdates,
                    onLoadUpdateIssuesAndCheck = onLoadUpdateIssuesAndCheck,
                    onInstallAvailableUpdate = onInstallAvailableUpdate
                )
                StudentTab.NOTIFICATIONS -> NotificationsTabList(
                    state = state,
                    onMarkRead = onMarkNotificationRead
                )
            }
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            state = state,
            onDismiss = { showEditProfile = false },
            onSave = { name, phone, country, bio, photoUri, emailNotif ->
                onUpdateProfile(name, phone, country, bio, photoUri, emailNotif)
                showEditProfile = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentOverviewList(
    state: AcademyDashboardState,
    hasAvailableUpdate: Boolean,
    isCheckingUpdates: Boolean,
    releaseIssuesCatalog: com.example.util.ReleaseIssuesCatalog,
    onOpenUpdatesTab: () -> Unit,
    onLoadUpdateIssuesAndCheck: () -> Unit,
    onInstallAvailableUpdate: (com.example.util.ReleaseInfo) -> Unit,
    onEditProfile: () -> Unit,
    onOpenCourseAtTab: (Course, Int) -> Unit,
    onEnrollCourse: (Course) -> Unit,
    onOpenCheckout: (Course, Enrollment) -> Unit,
    onOpenUploadReceipt: (Course?) -> Unit,
    onIssueFromVerifiedPayment: (PaymentRecord) -> Unit,
    onRetryIssueCertificate: () -> Unit
) {
    val profile = state.profile
    val completedLessonsTotal = state.lessonProgress.count { it.completed }
    val examsPassedCount = state.enrollments.count { it.examPassed }
    val unenrolledCourses = remember(state.courses, state.enrollments) {
        val enrolledIds = state.enrollments.map { it.courseId }.toSet()
        state.courses.filter { it.id !in enrolledIds }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Welcome Header
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = DeepNavy),
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!profile?.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profile?.photoUrl,
                            contentDescription = "Profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(60.dp).clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(60.dp).clip(CircleShape).background(ElectricBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = "Avatar", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome, ${profile?.fullName ?: "Scholar"}",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${profile?.email ?: ""} • ${profile?.country ?: "Nigeria"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF93C5FD)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = "Streak", tint = AcademicGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${profile?.streakDays ?: 1}d streak", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = "Points", tint = Color(0xFFA78BFA), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${profile?.achievementPoints ?: 50} XP", color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (state.isCloudSynced) Icons.Default.CloudDone else Icons.Default.Storage,
                                    contentDescription = "Sync status",
                                    tint = if (state.isCloudSynced) EmeraldVerified else Color(0xFF93C5FD),
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (state.isCloudSynced) "Cloud Synced" else "Local LMS Vault",
                                    color = Color(0xFFCBD5E1),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                    IconButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_button")) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit profile", tint = Color.White)
                    }
                }
            }
        }

        // 4 LMS Metrics
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth < 460.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniCard("Courses", "${state.enrollments.size}", ElectricBlue, Modifier.weight(1f))
                            MetricMiniCard("Lessons Done", "$completedLessonsTotal", SubtlePurple, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricMiniCard("Exams Passed", "$examsPassedCount", AcademicGold, Modifier.weight(1f))
                            MetricMiniCard("Certificates", "${state.certificates.size}", EmeraldVerified, Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricMiniCard("Courses", "${state.enrollments.size}", ElectricBlue, Modifier.weight(1f))
                        MetricMiniCard("Lessons Done", "$completedLessonsTotal", SubtlePurple, Modifier.weight(1f))
                        MetricMiniCard("Exams Passed", "$examsPassedCount", AcademicGold, Modifier.weight(1f))
                        MetricMiniCard("Certificates", "${state.certificates.size}", EmeraldVerified, Modifier.weight(1f))
                    }
                }
            }
        }

        // Startup Auto-Update & Student Update Issues Card
        item {
            val latest = releaseIssuesCatalog.latestUpdate
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("student_overview_updates_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Startup Auto-Update & Release Issues", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Installed v${com.example.BuildConfig.VERSION_NAME} • ${releaseIssuesCatalog.statusDetail}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(
                            text = if (isCheckingUpdates) "CHECKING..." else if (hasAvailableUpdate) "UPDATE READY" else "STARTUP CHECK",
                            color = if (hasAvailableUpdate) EmeraldVerified else ElectricBlue
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onLoadUpdateIssuesAndCheck,
                            enabled = !isCheckingUpdates,
                            modifier = Modifier.testTag("overview_load_update_issues_button")
                        ) {
                            Text(if (isCheckingUpdates) "Loading Issues..." else "Load Update Issues")
                        }
                        if (latest != null) {
                            Button(
                                onClick = { onInstallAvailableUpdate(latest) },
                                modifier = Modifier.testTag("overview_install_update_button")
                            ) {
                                Text("Update to v${latest.versionName}")
                            }
                        } else {
                            TextButton(
                                onClick = onOpenUpdatesTab,
                                modifier = Modifier.testTag("overview_view_release_notes_button")
                            ) {
                                Text("View Release Notes (${releaseIssuesCatalog.entries.size})")
                            }
                        }
                    }
                }
            }
        }

        // Certificate issuance status / retry banner
        if (state.isIssuingCertificate || !state.certificateIssuanceError.isNullOrBlank()) {
            item {
                CertificateIssuanceErrorBanner(
                    errorMessage = state.certificateIssuanceError,
                    isIssuing = state.isIssuingCertificate,
                    onRetry = onRetryIssueCertificate
                )
            }
        }

        // Enrolled Courses
        item {
            Text("Enrolled Courses & Progress", style = MaterialTheme.typography.titleLarge)
        }

        if (state.enrollments.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(40.dp))
                        Text("No courses enrolled yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Enroll directly below or browse Academies A–G in the Explore tab to start video lessons, labs, and final exams.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.enrollments, key = { it.courseId }) { enr ->
                val course = state.courses.firstOrNull { it.id == enr.courseId }
                val hasCert = state.certificates.any { it.courseId == enr.courseId }
                val userId = state.profile?.userId.orEmpty()
                val modSummary = remember(course, state.modularState, state.customLessonsByCourse, userId) {
                    if (course == null) null
                    else {
                        val custom = state.customLessonsByCourse[course.id].orEmpty()
                        val legacy = com.example.data.seed.DefaultCatalog.lessonsByCourse[course.id].orEmpty()
                        val mergedLessons = (legacy + custom).distinctBy { it.id }
                        val mods = (state.modularState.modulesByCourse[course.id]?.takeIf { it.isNotEmpty() }
                            ?: com.example.data.seed.ModularCurriculumMapper.defaultModulesForCourse(course, mergedLessons))
                            .filter { it.published }
                        val subs = (state.modularState.submodulesByCourse[course.id]?.takeIf { it.isNotEmpty() }
                            ?: com.example.data.seed.ModularCurriculumMapper.defaultSubmodulesForCourse(course, mergedLessons))
                            .filter { it.published }
                        val subMap = mods.associate { m -> m.id to subs.filter { it.moduleId == m.id } }
                        val progMap = state.modularState.submoduleProgressByUser[userId].orEmpty()
                        val modComps = mods.associate { m ->
                            m.id to com.example.domain.ModularProgressCalculator.computeModuleCompletion(
                                userId = userId,
                                module = m,
                                submodules = subMap[m.id].orEmpty(),
                                progressBySubmoduleId = progMap
                            )
                        }
                        com.example.domain.ModularProgressCalculator.computeCourseProgressSummary(
                            modules = mods,
                            submodulesByModule = subMap,
                            progressBySubmoduleId = progMap,
                            moduleCompletions = modComps
                        )
                    }
                }
                val displayPercent = maxOf(enr.progressPercent, modSummary?.overallPercent ?: 0L)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(enr.courseTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(
                                text = if (hasCert) "CERTIFIED" else if (enr.certEligible) "ELIGIBLE" else "$displayPercent%",
                                color = if (hasCert || enr.certEligible) EmeraldVerified else ElectricBlue
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (displayPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                        )
                        Text(
                            text = if (modSummary != null && modSummary.totalModules > 0) {
                                "Modules: ${modSummary.completedModules}/${modSummary.totalModules} • Submodules: ${modSummary.completedSubmodules}/${modSummary.totalSubmodules} • Exam: ${if (enr.examPassed) "Passed (${enr.bestExamScore}%)" else "Pending"}"
                            } else {
                                "Lessons: ${enr.completedLessonsCount}/${enr.totalLessonsCount} • Labs: ${enr.completedLabIds.size} • Exam: ${if (enr.examPassed) "Passed (${enr.bestExamScore}%)" else "Pending"}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (course != null) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpenCourseAtTab(course, 0) },
                                    modifier = Modifier.testTag("resume_course_${course.id}")
                                ) {
                                    Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Modules")
                                }
                                OutlinedButton(
                                    onClick = { onOpenCourseAtTab(course, 1) },
                                    modifier = Modifier.testTag("open_labs_${course.id}")
                                ) {
                                    Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Labs")
                                }
                                OutlinedButton(
                                    onClick = { onOpenCourseAtTab(course, 2) },
                                    modifier = Modifier.testTag("open_exam_${course.id}")
                                ) {
                                    Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (enr.examPassed) "Exam (${enr.bestExamScore}%)" else "Take Exam")
                                }
                                if (!hasCert) {
                                    val verifiedPayment = state.payments.firstOrNull {
                                        it.courseId == course.id && it.status == "VERIFIED" && it.verifiedOnBackend
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            when {
                                                enr.certEligible && verifiedPayment != null -> onIssueFromVerifiedPayment(verifiedPayment)
                                                enr.certEligible -> onOpenCheckout(course, enr)
                                                else -> onOpenUploadReceipt(course)
                                            }
                                        },
                                        enabled = !state.isIssuingCertificate,
                                        modifier = Modifier.testTag("pay_cert_${course.id}")
                                    ) {
                                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            when {
                                                enr.certEligible && verifiedPayment != null -> "Issue Certificate"
                                                enr.certEligible -> "Claim Certificate"
                                                else -> "Upload Receipt"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (unenrolledCourses.isNotEmpty()) {
            item {
                Text("Available Courses to Enroll (${unenrolledCourses.size})", style = MaterialTheme.typography.titleLarge)
            }
            items(unenrolledCourses, key = { "enroll_${it.id}" }) { course ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(course.title, style = MaterialTheme.typography.titleMedium)
                            Text("${course.academyName} • ${course.lessonCount} lessons • ${course.durationHours}h", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onEnrollCourse(course)
                                onOpenCourseAtTab(course, 0)
                            },
                            modifier = Modifier.testTag("quick_enroll_${course.id}")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Start")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricMiniCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CertificatesTabList(
    state: AcademyDashboardState,
    onDownloadPdf: (CertificateRecord) -> Unit,
    onIssueFromPayment: (PaymentRecord) -> Unit,
    onRetryIssueCertificate: () -> Unit
) {
    var inspectedCert by remember { mutableStateOf<CertificateRecord?>(null) }
    val pendingReadyPayments = remember(state.payments, state.enrollments, state.certificates) {
        state.payments.filter { pay ->
            val enr = state.enrollments.firstOrNull { it.courseId == pay.courseId }
            val hasCert = state.certificates.any { it.courseId == pay.courseId && it.verifyUrl.isNotBlank() }
            pay.status == "VERIFIED" && pay.verifiedOnBackend && enr?.certEligible == true && !hasCert
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("University Diplomas & Certificates", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Official senate-sealed academic credentials with QR verification & printable degree PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (state.isIssuingCertificate || !state.certificateIssuanceError.isNullOrBlank()) {
            item {
                CertificateIssuanceErrorBanner(
                    errorMessage = state.certificateIssuanceError,
                    isIssuing = state.isIssuingCertificate,
                    onRetry = onRetryIssueCertificate
                )
            }
        }
        if (pendingReadyPayments.isNotEmpty()) {
            items(pendingReadyPayments, key = { "ready_${it.reference}" }) { pay ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(pay.courseTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Course completed and payment verified. Tap below to issue your official certificate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onIssueFromPayment(pay) },
                            enabled = !state.isIssuingCertificate,
                            modifier = Modifier.fillMaxWidth().testTag("certs_tab_issue_${pay.reference}")
                        ) {
                            Text("Issue Certificate")
                        }
                    }
                }
            }
        }
        if (state.certificates.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = Color(0xFF0A192F),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(92.dp)
                                .border(2.dp, Color(0xFFB8860B), CircleShape)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.debels_logo_mark),
                                contentDescription = "Debels ICT Solutions Seal",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(10.dp)
                            )
                        }
                        Text("No Academic Diplomas Conferred Yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Complete all course units, pass the final exam, and upload your Moniepoint MFB receipt for verification to unlock your university-grade degree certificate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(state.certificates, key = { it.certificateNumber }) { cert ->
                val valid = cert.status == "VALID"
                val parchment = Color(0xFFFCF8EE)
                val navyInk = Color(0xFF0A192F)
                val goldBorder = Color(0xFFB8860B)
                val crimsonWax = Color(0xFF7F1D1D)

                Surface(
                    color = parchment,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(4.dp, navyInk, RoundedCornerShape(14.dp))
                        .padding(4.dp)
                        .border(1.5.dp, goldBorder, RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                color = Color(0xFF0B1723),
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(44.dp)
                                    .border(1.5.dp, goldBorder, CircleShape)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.debels_logo_mark),
                                    contentDescription = "Debels Crest",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(5.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "DEBELS TECH ACADEMY",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    color = navyInk,
                                    fontSize = 15.sp,
                                    letterSpacing = 1.4.sp
                                )
                                Text(
                                    text = "CONFERMENT OF ${cert.certificateLevel} DIPLOMA",
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.Bold,
                                    color = crimsonWax,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }

                        HorizontalDivider(color = goldBorder.copy(alpha = 0.7f), thickness = 1.dp)

                        Text(
                            text = cert.studentName,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            color = navyInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = cert.courseName,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = Color(0xFF132D54),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "School of ${cert.academyName}  •  Registry: ${cert.certificateNumber}",
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center
                        )

                        StatusBadge(
                            text = "${cert.certificateLevel} HONOURS • ${cert.status}",
                            color = if (valid) EmeraldVerified else CrimsonAlert
                        )

                        QrCodePreview(
                            certificateCode = cert.certificateNumber,
                            verifyUrl = cert.verifyUrl
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { inspectedCert = cert },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("view_diploma_${cert.certificateNumber}")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("View Diploma")
                            }
                            Button(
                                onClick = { onDownloadPdf(cert) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("download_pdf_${cert.certificateNumber}")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Download PDF")
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedCert?.let { cert ->
        UniversityDegreeCertificateDialog(
            cert = cert,
            onDismiss = { inspectedCert = null },
            onDownloadPdf = { onDownloadPdf(cert) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UniversityDegreeCertificateDialog(
    cert: CertificateRecord,
    onDismiss: () -> Unit,
    onDownloadPdf: () -> Unit
) {
    val dialogContext = LocalContext.current
    val navyDark = Color(0xFF0A192F)
    val navyRich = Color(0xFF132D54)
    val burnishedGold = Color(0xFFB8860B)
    val brightGold = Color(0xFFD4AF37)
    val crimsonSeal = Color(0xFF7F1D1D)
    val parchment = Color(0xFFFCF8EE)
    val verifyUrl = remember(cert.verifyUrl) { cert.verifyUrl.trim() }
    val qrBitmap = remember(verifyUrl, cert.certificateNumber) {
        val qrContent = verifyUrl.ifBlank { cert.certificateNumber.trim() }
        if (qrContent.isNotBlank()) QrAndPdfGenerator.generateQrBitmap(qrContent, 220) else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF071019).copy(alpha = 0.94f),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .background(
                            Brush.radialGradient(
                                listOf(parchment, Color(0xFFF6EEDB))
                            ),
                            RoundedCornerShape(8.dp)
                        )
                        .border(6.dp, navyDark, RoundedCornerShape(8.dp))
                        .padding(6.dp)
                        .border(2.dp, burnishedGold, RoundedCornerShape(4.dp))
                        .padding(5.dp)
                        .border(1.dp, navyDark, RoundedCornerShape(2.dp))
                ) {
                    // Ornamental corner filigree & academic wax seal backdrop
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val corners = listOf(
                            Offset(14.dp.toPx(), 14.dp.toPx()),
                            Offset(size.width - 14.dp.toPx(), 14.dp.toPx()),
                            Offset(14.dp.toPx(), size.height - 14.dp.toPx()),
                            Offset(size.width - 14.dp.toPx(), size.height - 14.dp.toPx())
                        )
                        corners.forEach { c ->
                            drawCircle(burnishedGold, radius = 7.dp.toPx(), center = c, style = Stroke(1.4.dp.toPx()))
                            drawCircle(navyDark, radius = 3.5.dp.toPx(), center = c)
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top University Crest
                        Surface(
                            color = Color(0xFF0B1723),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(68.dp)
                                .border(2.dp, burnishedGold, CircleShape)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.debels_logo_mark),
                                contentDescription = "Debels Tech Academy Official Crest",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(8.dp)
                            )
                        }

                        Text(
                            text = "DEBELS TECH ACADEMY",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            letterSpacing = 2.sp,
                            color = navyDark,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${cert.organizationName.uppercase()}  •  ACADEMIC SENATE & EXAMINATION BOARD",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            color = Color(0xFF8B6508),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "CONFERMENT OF ${cert.certificateLevel} ACADEMIC DIPLOMA",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.1.sp,
                            color = crimsonSeal,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Upon the recommendation of the Faculty and by authority of the Academic Senate, be it known that",
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = cert.studentName,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            color = navyDark,
                            textAlign = TextAlign.Center
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.74f)
                                .height(2.dp)
                                .background(burnishedGold)
                        )

                        Text(
                            text = "having fulfilled all prescribed lectures, laboratory practicums, and comprehensive examinations, is hereby conferred this credential in",
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                            color = Color(0xFF334155),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = cert.courseName,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = navyRich,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Faculty of ${cert.academyName}   •   Honours Tier: ${cert.certificateLevel}",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = Color(0xFF78350F),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "REGISTRY NO: ${cert.certificateNumber}   |   CONFERRED: ${cert.issuedDateText}   |   ${cert.status}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (cert.status == "VALID") Color(0xFF065F46) else CrimsonAlert,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Signatures + Scalloped Academic Wax Seal + QR Block
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.widthIn(min = 136.dp)
                            ) {
                                Canvas(modifier = Modifier.width(120.dp).height(26.dp)) {
                                    val sig = Path().apply {
                                        moveTo(8f, size.height * 0.8f)
                                        cubicTo(30f, 2f, 52f, size.height, 74f, size.height * 0.3f)
                                        cubicTo(90f, 4f, 102f, size.height * 0.7f, 114f, size.height * 0.45f)
                                    }
                                    drawPath(sig, Color(0xFF1E3A8A), style = Stroke(2.2f, cap = StrokeCap.Round))
                                }
                                HorizontalDivider(color = navyDark, thickness = 1.dp, modifier = Modifier.width(130.dp))
                                Text("Engr. Destiny Abels", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = navyDark)
                                Text("Director of Academic Affairs", fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 9.sp, color = Color(0xFF475569))
                            }

                            // Embossed Scalloped University Wax Seal
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(76.dp)) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        val pts = 24
                                        val outerR = size.minDimension * 0.46f
                                        val innerR = size.minDimension * 0.39f
                                        val p = Path()
                                        for (i in 0 until pts * 2) {
                                            val ang = i * Math.PI / pts
                                            val r = if (i % 2 == 0) outerR else innerR
                                            val px = cx + (r * kotlin.math.cos(ang)).toFloat()
                                            val py = cy + (r * kotlin.math.sin(ang)).toFloat()
                                            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                                        }
                                        p.close()
                                        drawPath(p, burnishedGold)
                                        drawCircle(brightGold, radius = size.minDimension * 0.34f, style = Stroke(2f))
                                        drawCircle(crimsonSeal, radius = size.minDimension * 0.29f)
                                    }
                                    Text(
                                        text = "DEBELS\nSENATE",
                                        fontFamily = FontFamily.Serif,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 7.sp,
                                        lineHeight = 9.sp,
                                        color = Color(0xFFFEF3C7),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.widthIn(min = 136.dp)
                            ) {
                                Canvas(modifier = Modifier.width(120.dp).height(26.dp)) {
                                    val sig = Path().apply {
                                        moveTo(10f, size.height * 0.72f)
                                        cubicTo(32f, 4f, 54f, size.height * 0.9f, 76f, size.height * 0.25f)
                                        cubicTo(94f, 6f, 104f, size.height * 0.75f, 114f, size.height * 0.5f)
                                    }
                                    drawPath(sig, Color(0xFF1E3A8A), style = Stroke(2.2f, cap = StrokeCap.Round))
                                }
                                HorizontalDivider(color = navyDark, thickness = 1.dp, modifier = Modifier.width(130.dp))
                                Text("Office of the Registrar", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = navyDark)
                                Text("Chief Examination Officer", fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 9.sp, color = Color(0xFF475569))
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .background(Color.White)
                                        .border(1.5.dp, burnishedGold)
                                        .clickable(enabled = verifyUrl.isNotBlank()) {
                                            QrAndPdfGenerator.openVerifyUrl(dialogContext, verifyUrl)
                                        }
                                        .padding(4.dp)
                                ) {
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = "Diploma verification QR",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Verify this certificate",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = navyDark,
                                    textAlign = TextAlign.Center
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .widthIn(max = 180.dp)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable(enabled = verifyUrl.isNotBlank(), role = Role.Button) {
                                            QrAndPdfGenerator.openVerifyUrl(dialogContext, verifyUrl)
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("diploma_verify_this_certificate_link")
                                ) {
                                    Text(
                                        text = cert.certificateNumber,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ElectricBlue,
                                        textDecoration = if (verifyUrl.isNotBlank()) TextDecoration.Underline else TextDecoration.None,
                                        textAlign = TextAlign.Center
                                    )
                                    if (verifyUrl.isNotBlank()) {
                                        Text(
                                            text = verifyUrl,
                                            fontSize = 7.5.sp,
                                            lineHeight = 10.sp,
                                            color = ElectricBlue,
                                            textDecoration = TextDecoration.Underline,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                FlowRow(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).testTag("close_diploma_preview_button")
                    ) {
                        Text("Close", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = { QrAndPdfGenerator.openVerifyUrl(dialogContext, verifyUrl) },
                        enabled = verifyUrl.isNotBlank(),
                        modifier = Modifier.weight(1f).testTag("verify_diploma_website_button")
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verify Online", color = Color.White)
                    }
                    Button(
                        onClick = onDownloadPdf,
                        modifier = Modifier.weight(1f).testTag("share_diploma_pdf_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save PDF")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamHistoryTabList(
    state: AcademyDashboardState,
    onOpenCourseExam: (Course) -> Unit,
    onEnrollAndStartExam: (Course) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Course Examinations & Assessments", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Launch any course examination below or review your past graded attempts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(state.exams, key = { "avail_${it.id}" }) { exam ->
            val course = state.courses.firstOrNull { it.id == exam.courseId }
            val enrollment = state.enrollments.firstOrNull { it.courseId == exam.courseId }
            val examAttempts = state.examAttempts.filter { it.examId == exam.id }
            val bestScore = examAttempts.maxOfOrNull { it.finalScorePercent } ?: enrollment?.bestExamScore ?: 0L
            val passed = examAttempts.any { it.passed } || (enrollment?.examPassed == true)

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exam.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${course?.title ?: exam.courseId} • ${exam.durationMinutes} mins • Pass ${exam.passMarkPercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(
                            text = if (passed) "PASSED $bestScore%" else "Attempts ${examAttempts.size}/${exam.maxAttempts}",
                            color = if (passed) EmeraldVerified else ElectricBlue
                        )
                    }
                    if (course != null) {
                        Button(
                            onClick = {
                                if (enrollment != null) onOpenCourseExam(course)
                                else onEnrollAndStartExam(course)
                            },
                            enabled = examAttempts.size < exam.maxAttempts,
                            modifier = Modifier.fillMaxWidth().testTag("student_launch_exam_${exam.id}")
                        ) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    examAttempts.size >= exam.maxAttempts -> "Maximum Attempts Reached"
                                    examAttempts.isEmpty() -> "Start Examination"
                                    else -> "Open Exam & Attempt Again"
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Examination Attempt History (${state.examAttempts.size})", style = MaterialTheme.typography.titleLarge)
        }

        if (state.examAttempts.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Quiz, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("You have not submitted any examination attempts yet. Tap Start Examination above to begin.")
                    }
                }
            }
        } else {
            items(state.examAttempts, key = { it.id.ifBlank { "${it.examId}_${it.attemptNumber}" } }) { att ->
                val color = if (att.passed) EmeraldVerified else CrimsonAlert
                val examTitle = state.exams.firstOrNull { it.id == att.examId }?.title ?: att.examId
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Attempt #${att.attemptNumber} • $examTitle", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(if (att.passed) "PASSED (${att.finalScorePercent}%)" else "FAILED (${att.finalScorePercent}%)", color)
                        }
                        Text("Status: ${att.status}", style = MaterialTheme.typography.bodySmall)
                        if (att.feedback.isNotBlank()) {
                            Text(att.feedback, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PaymentHistoryTabList(
    state: AcademyDashboardState,
    onOpenUploadReceipt: () -> Unit,
    onResubmitReceipt: (PaymentRecord) -> Unit,
    onIssueFromPayment: (PaymentRecord) -> Unit,
    onRetryIssueCertificate: () -> Unit
) {
    var previewPayment by remember { mutableStateOf<PaymentRecord?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Payments & Receipt Upload (NGN)", style = MaterialTheme.typography.headlineMedium) }
        if (state.isIssuingCertificate || !state.certificateIssuanceError.isNullOrBlank()) {
            item {
                CertificateIssuanceErrorBanner(
                    errorMessage = state.certificateIssuanceError,
                    isIssuing = state.isIssuingCertificate,
                    onRetry = onRetryIssueCertificate
                )
            }
        }
        item { MoniepointBankDetailsCard() }

        // Always-available Payment Receipt Upload Space
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Surface(
                    color = ElectricBlue.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, ElectricBlue.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .clickable { onOpenUploadReceipt() }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.CloudUpload,
                            contentDescription = "Upload payment receipt",
                            tint = ElectricBlue,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "Upload Payment Receipt / Deposit Slip",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Made a bank transfer or direct deposit to Debels ICT Solutions (8224910078, Moniepoint MFB)? Tap below to select your course, enter payer details, and upload your receipt image.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenUploadReceipt,
                            modifier = Modifier.fillMaxWidth().testTag("open_upload_receipt_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload New Payment Receipt")
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Submitted Receipts (${state.payments.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (state.payments.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Payment, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("No receipts submitted yet. Use the upload button above once you transfer.")
                    }
                }
            }
        } else {
            items(state.payments, key = { it.reference }) { pay ->
                val statusColor = when (pay.status) {
                    "VERIFIED" -> EmeraldVerified
                    "PENDING" -> AcademicGold
                    else -> CrimsonAlert
                }
                val alreadyIssued = state.certificates.any { it.courseId == pay.courseId }
                val receiptThumb = remember(pay.receiptImageBase64) {
                    ReceiptImageHelper.decodeBase64Bitmap(pay.receiptImageBase64)
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(pay.courseTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(pay.status, statusColor)
                        }
                        Text(
                            "${BankPaymentConfig.formatNgn(pay.amountNgn)} (${pay.tier}) • ${pay.channel}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Paid by ${pay.payerName} (${pay.payerBank.ifBlank { "Bank Transfer" }}) • Ref: ${pay.reference}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (pay.verificationNote.isNotBlank()) {
                            Text(
                                text = "Verification Note: ${pay.verificationNote}",
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColor
                            )
                        }
                        if (receiptThumb != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { previewPayment = pay }
                                    .padding(top = 4.dp)
                            ) {
                                Image(
                                    bitmap = receiptThumb.asImageBitmap(),
                                    contentDescription = "Receipt thumbnail for ${pay.reference}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pay.receiptFileName.ifBlank { "Uploaded Receipt" }, style = MaterialTheme.typography.labelMedium)
                                    Text("Tap to view full receipt", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (pay.status == "PENDING" || pay.status == "REJECTED") {
                                OutlinedButton(
                                    onClick = { onResubmitReceipt(pay) },
                                    modifier = Modifier.testTag("resubmit_receipt_${pay.reference}")
                                ) {
                                    Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Re-upload Receipt")
                                }
                            }
                            if (pay.status == "VERIFIED" && pay.verifiedOnBackend && !alreadyIssued) {
                                Button(
                                    onClick = { onIssueFromPayment(pay) },
                                    enabled = !state.isIssuingCertificate,
                                    modifier = Modifier.testTag("issue_from_payment_${pay.reference}")
                                ) {
                                    Text("Generate Digital Certificate")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewPayment?.let { pay ->
        ReceiptPreviewDialog(
            receiptBase64 = pay.receiptImageBase64,
            title = "Receipt • ${pay.reference}",
            onDismiss = { previewPayment = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppUpdatesIssuesTabList(
    catalog: com.example.util.ReleaseIssuesCatalog,
    isCheckingUpdates: Boolean,
    onLoadUpdateIssuesAndCheck: () -> Unit,
    onInstallAvailableUpdate: (com.example.util.ReleaseInfo) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("App Updates & Release Issues", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Debels Tech Academy automatically checks for new releases at startup. Load the latest release issues below to review fixes and update immediately.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = DeepNavy)) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Installed Build: v${com.example.BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                "Source: github.com/${catalog.activeRepository}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                catalog.statusDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF93C5FD)
                            )
                        }
                        StatusBadge(
                            text = if (catalog.latestUpdate != null) "v${catalog.latestUpdate.versionName} NEW" else "STARTUP SYNC",
                            color = if (catalog.latestUpdate != null) EmeraldVerified else ElectricBlue
                        )
                    }
                    if (isCheckingUpdates) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onLoadUpdateIssuesAndCheck,
                            enabled = !isCheckingUpdates,
                            modifier = Modifier.testTag("student_load_update_issues_button")
                        ) {
                            Text(if (isCheckingUpdates) "Checking Startup Updates..." else "Load Update Issues & Check Startup Update")
                        }
                        catalog.latestUpdate?.let { latest ->
                            OutlinedButton(
                                onClick = { onInstallAvailableUpdate(latest) },
                                modifier = Modifier.testTag("student_install_startup_update_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Install v${latest.versionName} Now", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        items(catalog.entries, key = { it.tagName }) { entry ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${entry.tagName} • ${entry.publishedAt}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(
                            text = when {
                                entry.isNewerThanInstalled -> "UPDATE AVAILABLE"
                                entry.isCurrentVersion -> "INSTALLED"
                                else -> "ARCHIVED"
                            },
                            color = when {
                                entry.isNewerThanInstalled -> EmeraldVerified
                                entry.isCurrentVersion -> ElectricBlue
                                else -> AcademicGold
                            }
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = entry.summaryNotes.replace("\\n", "\n"),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (entry.isNewerThanInstalled) {
                        Button(
                            onClick = { onInstallAvailableUpdate(entry.releaseInfo) },
                            modifier = Modifier.fillMaxWidth().testTag("install_release_${entry.tagName}")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download & Install ${entry.tagName}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationsTabList(
    state: AcademyDashboardState,
    onMarkRead: (String) -> Unit
) {
    val unreadExists = state.notifications.any { it.unread }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications & Alerts", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                if (unreadExists) {
                    TextButton(onClick = { onMarkRead("*") }, modifier = Modifier.testTag("mark_all_notifications_read")) {
                        Text("Mark all read")
                    }
                }
            }
        }
        if (state.notifications.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("You're all caught up!")
                    }
                }
            }
        } else {
            items(state.notifications, key = { it.id.ifBlank { it.title } }) { n ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (n.unread) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(n.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(n.category, ElectricBlue)
                        }
                        Text(n.message, style = MaterialTheme.typography.bodySmall)
                        if (n.unread && n.id.isNotBlank()) {
                            TextButton(onClick = { onMarkRead(n.id) }) { Text("Mark as read") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditProfileDialog(
    state: AcademyDashboardState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String?, Boolean) -> Unit
) {
    val profile = state.profile
    var fullName by remember { mutableStateOf(profile?.fullName ?: "") }
    var phone by remember { mutableStateOf(profile?.phone ?: "") }
    var country by remember { mutableStateOf(profile?.country ?: "Nigeria") }
    var bio by remember { mutableStateOf(profile?.bio ?: "") }
    var photoUri by remember { mutableStateOf(profile?.photoUrl) }
    var emailNotifs by remember { mutableStateOf(profile?.emailNotifications ?: true) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Student Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (photoUri == null) "Select Profile Picture (Photo Picker)" else "Change Selected Picture")
                }
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number (+234...)") }, singleLine = true)
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true)
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio / Career Goal") }, maxLines = 2)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Email Notifications", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = emailNotifs, onCheckedChange = { emailNotifs = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(fullName, phone, country, bio, photoUri, emailNotifs) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
