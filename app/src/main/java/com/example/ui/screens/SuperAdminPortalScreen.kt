package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.security.AppSecurityHardening
import com.example.data.model.Academy
import com.example.data.model.Course
import com.example.data.model.CourseLesson
import com.example.data.model.ExamQuestion
import com.example.data.model.PaymentRecord
import com.example.data.model.PricingPlan
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.BankPaymentConfig
import com.example.ui.components.MoniepointBankDetailsCard
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.AcademyDashboardState
import com.example.ui.viewmodel.ModularCourseController
import com.example.util.AppUpdateChecker
import com.example.util.ReceiptImageHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

private enum class AdminModule(val label: String) {
    OVERVIEW("Overview"),
    MODULAR_STUDIO("Modules & AI Video"),
    LESSONS("Legacy Notes"),
    EXAMS("Exam Builder"),
    LAB_PLANNER("Lab Planner"),
    USERS("Users & Roles"),
    ACADEMIES("Academies & Courses"),
    CERTIFICATES("Certificates"),
    FINANCE("Finance & Receipts"),
    CMS("Website CMS"),
    ANALYTICS("Analytics & Audit")
}

@Composable
fun SuperAdminPortalScreen(
    state: AcademyDashboardState,
    modular: ModularCourseController,
    observeQuestionsForExam: (String) -> Flow<List<ExamQuestion>>,
    onSeedCatalog: () -> Unit,
    onChangeAdminPassword: (
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onUpdateUserRole: (UserProfile, String, String) -> Unit,
    onCreateAcademy: (String, String, String, String) -> Unit,
    onCreateCourse: (Academy, String, String, String, Long, Long, String) -> Unit,
    onSaveLesson: (String, String?, String, String, String, String, String, String, String, Long) -> Unit,
    onSaveExamSettings: (String, String, Long, Long, Long, Boolean) -> Unit,
    onSaveExamQuestion: (String, String, String?, String, String, List<String>, Long, String, Long) -> Unit,
    onDeleteExamQuestion: (String, String) -> Unit,
    onPlanUnitLabActivity: (Course, CourseLesson, Long, String, String, String, String) -> Unit,
    onUpdateCertStatus: (String, String, String) -> Unit,
    onUpdatePricing: (PricingPlan, Long) -> Unit,
    onReviewBankPayment: (PaymentRecord, String, Boolean, String) -> Unit,
    onUpsertCms: (String?, String, String, String, String, String) -> Unit
) {
    var activeModule by remember { mutableStateOf(AdminModule.OVERVIEW) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val isNarrow = maxWidth < 420.dp
        Column(modifier = Modifier.widthIn(max = 1080.dp).fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(AdminModule.entries) { mod ->
                    FilterChip(
                        selected = activeModule == mod,
                        onClick = { activeModule = mod },
                        label = { Text(mod.label) },
                        modifier = Modifier.testTag("admin_tab_${mod.name.lowercase()}")
                    )
                }
            }

            when (activeModule) {
                AdminModule.OVERVIEW -> AdminOverviewTab(state, isNarrow, onSeedCatalog, onChangeAdminPassword, onUpsertCms)
                AdminModule.MODULAR_STUDIO -> ModularCourseStudioScreen(state = state, modular = modular)
                AdminModule.LESSONS -> AdminCurriculumLessonsTab(state, onSaveLesson)
                AdminModule.EXAMS -> AdminExamBuilderTab(
                    state = state,
                    observeQuestionsForExam = observeQuestionsForExam,
                    onSaveExamSettings = onSaveExamSettings,
                    onSaveExamQuestion = onSaveExamQuestion,
                    onDeleteExamQuestion = onDeleteExamQuestion
                )
                AdminModule.LAB_PLANNER -> AdminLabPlannerTab(state, onPlanUnitLabActivity)
                AdminModule.USERS -> AdminUsersTab(state, onUpdateUserRole)
                AdminModule.ACADEMIES -> AdminAcademiesCoursesTab(state, onCreateAcademy, onCreateCourse)
                AdminModule.CERTIFICATES -> AdminCertificatesTab(state, onUpdateCertStatus)
                AdminModule.FINANCE -> AdminFinanceTab(state, isNarrow, onUpdatePricing, onReviewBankPayment)
                AdminModule.CMS -> AdminCmsTab(state, onUpsertCms)
                AdminModule.ANALYTICS -> AdminAnalyticsAuditTab(state)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOverviewTab(
    state: AcademyDashboardState,
    isNarrow: Boolean,
    onSeedCatalog: () -> Unit,
    onChangeAdminPassword: (String, String, String, (Boolean, String) -> Unit) -> Unit,
    onUpsertCms: (String?, String, String, String, String, String) -> Unit
) {
    val totalRevenue = state.adminPayments.filter { it.status == "VERIFIED" }.sumOf { it.amountNgn }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = ElectricBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("${state.role.name} Control Center", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "${state.profile?.email?.ifBlank { "debelstutorials@gmail.com" } ?: "debelstutorials@gmail.com"} • ID: ${state.profile?.userId?.ifBlank { com.example.auth.LocalAuthManager.CANONICAL_SUPER_ADMIN_ID } ?: com.example.auth.LocalAuthManager.CANONICAL_SUPER_ADMIN_ID}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusBadge(
                    text = if (state.isCloudSynced) "CLOUD + LOCAL" else "LOCAL SECURE",
                    color = if (state.isCloudSynced) EmeraldVerified else ElectricBlue
                )
            }
        }
        item {
            if (isNarrow) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard("Users", "${state.adminUsers.size}", ElectricBlue, Modifier.weight(1f))
                        KpiCard("Academies", "${state.academies.size}", SubtlePurple, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard("Courses", "${state.courses.size}", AcademicGold, Modifier.weight(1f))
                        KpiCard("Certificates", "${state.adminCertificates.size}", EmeraldVerified, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard("Payments", "${state.adminPayments.size}", ElectricBlue, Modifier.weight(1f))
                        KpiCard("Revenue", BankPaymentConfig.formatNgn(totalRevenue), EmeraldVerified, Modifier.weight(1f))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard("Users", "${state.adminUsers.size}", ElectricBlue, Modifier.weight(1f))
                        KpiCard("Academies", "${state.academies.size}", SubtlePurple, Modifier.weight(1f))
                        KpiCard("Courses", "${state.courses.size}", AcademicGold, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard("Certificates", "${state.adminCertificates.size}", EmeraldVerified, Modifier.weight(1f))
                        KpiCard("Payments", "${state.adminPayments.size}", ElectricBlue, Modifier.weight(1f))
                        KpiCard("Revenue", BankPaymentConfig.formatNgn(totalRevenue), EmeraldVerified, Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Button(
                onClick = onSeedCatalog,
                modifier = Modifier.fillMaxWidth().testTag("admin_seed_catalog_button")
            ) {
                Icon(Icons.Default.Sync, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sync / Initialize Default Academies A–G")
            }
        }
        item {
            var currentPassword by remember { mutableStateOf("") }
            var newPassword by remember { mutableStateOf("") }
            var confirmPassword by remember { mutableStateOf("") }
            var showPasswords by remember { mutableStateOf(false) }
            var passwordStatus by remember { mutableStateOf<String?>(null) }
            var isPasswordSuccess by remember { mutableStateOf(false) }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Super Admin Security & Password Management", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Update the Super Admin login password for debelstutorials@gmail.com to your private password (minimum 6 characters).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text("Current Password") },
                        singleLine = true,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPasswords = !showPasswords }) {
                                Icon(
                                    imageVector = if (showPasswords) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (showPasswords) "Hide passwords" else "Show passwords"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_current_password_input")
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("New Real Password (min 6 chars)") },
                        singleLine = true,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("admin_new_password_input")
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm New Password") },
                        singleLine = true,
                        visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("admin_confirm_password_input")
                    )
                    Button(
                        onClick = {
                            onChangeAdminPassword(currentPassword, newPassword, confirmPassword) { ok, msg ->
                                isPasswordSuccess = ok
                                passwordStatus = msg
                                if (ok) {
                                    currentPassword = ""
                                    newPassword = ""
                                    confirmPassword = ""
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_update_password_button")
                    ) {
                        Text("Update Super Admin Password")
                    }
                    if (!passwordStatus.isNullOrBlank()) {
                        Text(
                            text = passwordStatus!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isPasswordSuccess) EmeraldVerified else CrimsonAlert
                        )
                    }
                }
            }
        }
        item {
            val context = LocalContext.current
            val posture = remember(context) { AppSecurityHardening.inspectRuntimeIntegrity(context) }
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("admin_security_posture_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Default.VerifiedUser,
                                contentDescription = "Security Shield",
                                tint = if (posture.isIntegrityHealthy) EmeraldVerified else AcademicGold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("App Security & Anti-Tamper Shield", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusBadge(
                            text = if (posture.isIntegrityHealthy) "HARDENED" else "ALERT",
                            color = if (posture.isIntegrityHealthy) EmeraldVerified else AcademicGold
                        )
                    }
                    posture.activeProtections.forEach { itemText ->
                        Text(
                            text = "✓ $itemText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "APK Cert SHA-256: ${posture.signatureSha256.take(35)}...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (posture.warnings.isNotEmpty()) {
                        posture.warnings.forEach { warn ->
                            Text(
                                text = "• $warn",
                                style = MaterialTheme.typography.bodySmall,
                                color = AcademicGold
                            )
                        }
                    }
                }
            }
        }
        item {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var repoInput by remember(state.cmsContent) {
                mutableStateOf(
                    AppUpdateChecker.extractRepoOverrideFromCms(state.cmsContent)
                        ?: AppUpdateChecker.getConfiguredGitHubRepo(context)
                )
            }
            var checkingRepo by remember { mutableStateOf(false) }
            var repoStatus by remember { mutableStateOf<String?>(null) }
            var repoStatusOk by remember { mutableStateOf(true) }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth().testTag("admin_github_release_sync_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = "GitHub release sync", tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("GitHub Release & Auto-Update Source", style = MaterialTheme.typography.titleMedium)
                        }
                        StatusBadge("v${BuildConfig.VERSION_NAME}", ElectricBlue)
                    }
                    Text(
                        text = "Enter your public GitHub repository (owner/repo or URL) so every student device fetches Releases automatically without HTTP 404.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = { repoInput = it },
                        label = { Text("GitHub Repository (e.g. username/debels-tech-academy)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_github_repo_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val clean = AppUpdateChecker.setConfiguredGitHubRepo(context, repoInput)
                                if (clean == null) {
                                    repoStatusOk = false
                                    repoStatus = "Please enter a valid GitHub repo slug like owner/repository."
                                } else {
                                    repoInput = clean
                                    onUpsertCms(
                                        AppUpdateChecker.CMS_DOC_ID_GITHUB_REPO_CONFIG,
                                        "ANNOUNCEMENT",
                                        AppUpdateChecker.CMS_SLUG_GITHUB_REPO_CONFIG,
                                        clean,
                                        "GitHub Auto-Update Source",
                                        "Synced official GitHub repository $clean for student release updates."
                                    )
                                    repoStatusOk = true
                                    repoStatus = "Saved '$clean' & synced to Cloud Firestore for all students."
                                }
                            },
                            modifier = Modifier.testTag("admin_save_github_repo_button")
                        ) {
                            Text("Save & Sync Repo")
                        }
                        OutlinedButton(
                            enabled = !checkingRepo,
                            onClick = {
                                scope.launch {
                                    checkingRepo = true
                                    val clean = AppUpdateChecker.normalizeGitHubRepo(repoInput)
                                    val catalog = AppUpdateChecker.fetchReleaseIssuesAndUpdates(
                                        currentVersion = BuildConfig.VERSION_NAME,
                                        context = context,
                                        preferredRepo = clean,
                                        cmsEntries = state.cmsContent
                                    )
                                    repoStatusOk = !catalog.isOfflineFallback
                                    repoStatus = catalog.statusDetail
                                    checkingRepo = false
                                }
                            },
                            modifier = Modifier.testTag("admin_test_github_repo_button")
                        ) {
                            Text(if (checkingRepo) "Testing..." else "Test GitHub Releases")
                        }
                    }
                    if (!repoStatus.isNullOrBlank()) {
                        Text(
                            text = repoStatus!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (repoStatusOk) EmeraldVerified else CrimsonAlert
                        )
                    }
                }
            }
        }
        item { Text("Recent Contact Inquiries (${state.adminMessages.size})", style = MaterialTheme.typography.titleLarge) }
        items(state.adminMessages.take(5), key = { it.id.ifBlank { it.subject } }) { msg ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(msg.subject, style = MaterialTheme.typography.titleMedium)
                        StatusBadge(msg.status, ElectricBlue)
                    }
                    Text("${msg.senderName} (${msg.senderEmail})", style = MaterialTheme.typography.bodySmall)
                    Text(msg.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersTab(
    state: AcademyDashboardState,
    onUpdateUserRole: (UserProfile, String, String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Students & Single-Admin Governance", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Only debelstutorials@gmail.com holds Super Admin access. All other registered learners stay on the Student Portal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(state.adminUsers, key = { it.email.lowercase().ifBlank { it.userId } }) { u ->
            val isOfficialAdmin = u.email.equals("debelstutorials@gmail.com", ignoreCase = true)
            val resolvedRole = if (isOfficialAdmin) UserRole.SUPER_ADMIN else UserRole.fromRaw(u.role)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.fullName, style = MaterialTheme.typography.titleMedium)
                            Text("${u.email} • ${u.country}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Account ID: ${u.userId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge("${resolvedRole.name} / ${u.accountStatus}", if (u.accountStatus == "ACTIVE") EmeraldVerified else CrimsonAlert)
                    }
                    if (!isOfficialAdmin && state.role == UserRole.SUPER_ADMIN) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(UserRole.STUDENT, UserRole.INSTRUCTOR, UserRole.ADMIN).forEach { targetRole ->
                                FilterChip(
                                    selected = resolvedRole == targetRole,
                                    onClick = { onUpdateUserRole(u, targetRole.name, u.accountStatus) },
                                    label = { Text(targetRole.name) }
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    val nextStatus = if (u.accountStatus == "ACTIVE") "SUSPENDED" else "ACTIVE"
                                    onUpdateUserRole(u, resolvedRole.name, nextStatus)
                                }
                            ) { Text(if (u.accountStatus == "ACTIVE") "Suspend" else "Activate") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAcademiesCoursesTab(
    state: AcademyDashboardState,
    onCreateAcademy: (String, String, String, String) -> Unit,
    onCreateCourse: (Academy, String, String, String, Long, Long, String) -> Unit
) {
    var code by remember { mutableStateOf("H") }
    var acadTitle by remember { mutableStateOf("") }
    var acadDesc by remember { mutableStateOf("") }
    var acadTopics by remember { mutableStateOf("") }

    var selectedAcademyId by remember(state.academies) { mutableStateOf(state.academies.firstOrNull()?.id.orEmpty()) }
    var courseTitle by remember { mutableStateOf("") }
    var courseSummary by remember { mutableStateOf("") }
    var courseLevel by remember { mutableStateOf("BEGINNER") }
    var courseTier by remember { mutableStateOf("STANDARD") }
    var courseHours by remember { mutableStateOf("18") }
    var coursePrice by remember { mutableStateOf("0") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Create New Academy Category", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") }, singleLine = true, modifier = Modifier.width(80.dp))
                        OutlinedTextField(value = acadTitle, onValueChange = { acadTitle = it }, label = { Text("Academy Title") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = acadDesc, onValueChange = { acadDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = acadTopics, onValueChange = { acadTopics = it }, label = { Text("Topics (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (acadTitle.isNotBlank() && acadDesc.isNotBlank()) {
                                onCreateAcademy(code, acadTitle, acadDesc, acadTopics)
                                acadTitle = ""
                                acadDesc = ""
                                acadTopics = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("create_academy_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Academy")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publish New Course", style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.academies, key = { it.id }) { a ->
                            FilterChip(
                                selected = selectedAcademyId == a.id,
                                onClick = { selectedAcademyId = a.id },
                                label = { Text("${a.code}: ${a.title.take(18)}") }
                            )
                        }
                    }
                    OutlinedTextField(value = courseTitle, onValueChange = { courseTitle = it }, label = { Text("Course Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = courseSummary, onValueChange = { courseSummary = it }, label = { Text("Course Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("BEGINNER", "INTERMEDIATE", "ADVANCED", "PROFESSIONAL")) { lvl ->
                            FilterChip(selected = courseLevel == lvl, onClick = { courseLevel = lvl }, label = { Text(lvl) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("STANDARD", "PREMIUM", "PROFESSIONAL")) { t ->
                            FilterChip(selected = courseTier == t, onClick = { courseTier = t }, label = { Text(t) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = courseHours, onValueChange = { courseHours = it.filter { ch -> ch.isDigit() } }, label = { Text("Hours") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = coursePrice, onValueChange = { coursePrice = it.filter { ch -> ch.isDigit() } }, label = { Text("Tuition (NGN)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            val targetAcademy = state.academies.firstOrNull { it.id == selectedAcademyId } ?: state.academies.firstOrNull()
                            if (targetAcademy != null && courseTitle.isNotBlank() && courseSummary.isNotBlank()) {
                                onCreateCourse(
                                    targetAcademy,
                                    courseTitle,
                                    courseSummary,
                                    courseLevel,
                                    courseHours.toLongOrNull() ?: 12L,
                                    coursePrice.toLongOrNull() ?: 0L,
                                    courseTier
                                )
                                courseTitle = ""
                                courseSummary = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("create_course_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Publish Course")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Text("Published Academies (${state.academies.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp))
                    state.academies.forEach { a ->
                        Text("• Academy ${a.code}: ${a.title} (${a.topics.size} topics)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCertificatesTab(
    state: AcademyDashboardState,
    onUpdateCertStatus: (String, String, String) -> Unit
) {
    var reason by remember { mutableStateOf("Administrative verification audit") }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Issued Certificates Registry", style = MaterialTheme.typography.headlineMedium) }
        item {
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Audit Reason for Status Change") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(state.adminCertificates, key = { it.certificateNumber }) { cert ->
            val color = when (cert.status) {
                "VALID" -> EmeraldVerified
                "SUSPENDED" -> AcademicGold
                else -> CrimsonAlert
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${cert.studentName} • ${cert.certificateNumber}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        StatusBadge(cert.status, color)
                    }
                    Text("${cert.courseName} (${cert.certificateLevel})", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = { onUpdateCertStatus(cert.id, "VALID", "Reinstated by Admin") }) { Text("Valid") }
                        OutlinedButton(onClick = { onUpdateCertStatus(cert.id, "SUSPENDED", reason) }) { Text("Suspend") }
                        OutlinedButton(onClick = { onUpdateCertStatus(cert.id, "REVOKED", reason) }) { Text("Revoke") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminFinanceTab(
    state: AcademyDashboardState,
    isNarrow: Boolean,
    onUpdatePricing: (PricingPlan, Long) -> Unit,
    onReviewBankPayment: (PaymentRecord, String, Boolean, String) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var previewPayment by remember { mutableStateOf<PaymentRecord?>(null) }

    val filteredPayments = remember(state.adminPayments, statusFilter) {
        if (statusFilter == "ALL") state.adminPayments
        else state.adminPayments.filter { it.status == statusFilter }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Certification Pricing Configuration (NGN)", style = MaterialTheme.typography.headlineMedium) }
        items(state.pricingPlans, key = { it.id }) { plan ->
            var priceText by remember(plan.id, plan.priceNgn) { mutableStateOf(plan.priceNgn.toString()) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                if (isNarrow) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(plan.title, style = MaterialTheme.typography.titleMedium)
                        Text("Current: ${BankPaymentConfig.formatNgn(plan.priceNgn)}", style = MaterialTheme.typography.bodySmall)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = priceText,
                                onValueChange = { priceText = it },
                                label = { Text("NGN") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = { priceText.toLongOrNull()?.let { onUpdatePricing(plan, it) } }) {
                                Text("Save")
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium)
                            Text("Current: ${BankPaymentConfig.formatNgn(plan.priceNgn)}", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("NGN") },
                            singleLine = true,
                            modifier = Modifier.width(120.dp)
                        )
                        Button(onClick = { priceText.toLongOrNull()?.let { onUpdatePricing(plan, it) } }) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        item { MoniepointBankDetailsCard() }

        item {
            Text(
                "Bank Transfer & Deposit Receipts (${filteredPayments.size})",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "PENDING", "VERIFIED", "REJECTED", "REFUNDED")) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st) }
                    )
                }
            }
        }

        items(filteredPayments, key = { it.reference }) { pay ->
            var reviewNote by remember(pay.reference, pay.verificationNote) {
                mutableStateOf(
                    pay.verificationNote.ifBlank { "Confirmed inflow on Moniepoint MFB (8224910078)" }
                )
            }
            val thumb = remember(pay.receiptImageBase64) {
                ReceiptImageHelper.decodeBase64Bitmap(pay.receiptImageBase64)
            }
            val badgeColor = when (pay.status) {
                "VERIFIED" -> EmeraldVerified
                "PENDING" -> AcademicGold
                else -> CrimsonAlert
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${pay.studentName} • ${BankPaymentConfig.formatNgn(pay.amountNgn)}", style = MaterialTheme.typography.titleMedium)
                        StatusBadge(pay.status, badgeColor)
                    }
                    Text("${pay.courseTitle} (${pay.tier}) • ${pay.channel}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Sender: ${pay.payerName} (${pay.payerBank.ifBlank { "N/A" }}) • Bank Ref: ${pay.transferReference.ifBlank { "N/A" }} • Portal Ref: ${pay.reference}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (thumb != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { previewPayment = pay }
                        ) {
                            Image(
                                bitmap = thumb.asImageBitmap(),
                                contentDescription = "Uploaded receipt for ${pay.reference}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pay.receiptFileName, style = MaterialTheme.typography.labelMedium)
                                Text("Tap thumbnail to inspect full receipt", style = MaterialTheme.typography.bodySmall, color = ElectricBlue)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = reviewNote,
                        onValueChange = { reviewNote = it },
                        label = { Text("Verification / Rejection Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { onReviewBankPayment(pay, "VERIFIED", true, reviewNote) },
                            modifier = Modifier.testTag("admin_verify_${pay.reference}")
                        ) {
                            Text("Verify")
                        }
                        OutlinedButton(
                            onClick = { onReviewBankPayment(pay, "REJECTED", false, reviewNote) },
                            modifier = Modifier.testTag("admin_reject_${pay.reference}")
                        ) {
                            Text("Reject")
                        }
                        OutlinedButton(
                            onClick = { onReviewBankPayment(pay, "REFUNDED", false, reviewNote) }
                        ) {
                            Text("Refund")
                        }
                    }
                }
            }
        }
    }

    previewPayment?.let { pay ->
        ReceiptPreviewDialog(
            receiptBase64 = pay.receiptImageBase64,
            title = "Inspect Receipt • ${pay.reference}",
            onDismiss = { previewPayment = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCmsTab(
    state: AcademyDashboardState,
    onUpsertCms: (String?, String, String, String, String, String) -> Unit
) {
    var cmsType by remember { mutableStateOf("ANNOUNCEMENT") }
    var slug by remember { mutableStateOf("update-2026") }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Website Content Management (CMS)", style = MaterialTheme.typography.headlineMedium) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publish Website Page / Announcement / Blog / FAQ", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ANNOUNCEMENT", "BLOG", "FAQ", "PAGE").forEach { t ->
                            FilterChip(selected = cmsType == t, onClick = { cmsType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = slug, onValueChange = { slug = it }, label = { Text("Slug") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Body Content") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (title.isNotBlank() && body.isNotBlank()) {
                                onUpsertCms(null, cmsType, slug, title, subtitle, body)
                                title = ""
                                subtitle = ""
                                body = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("cms_publish_button")
                    ) {
                        Text("Publish to Live Website")
                    }
                }
            }
        }
        items(state.cmsContent, key = { it.id }) { doc ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    StatusBadge(doc.contentType, ElectricBlue)
                    Text(doc.title, style = MaterialTheme.typography.titleMedium)
                    Text(doc.body, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun AdminAnalyticsAuditTab(state: AcademyDashboardState) {
    val barValues = listOf(
        "Users" to state.adminUsers.size.coerceAtLeast(1),
        "Courses" to state.courses.size.coerceAtLeast(1),
        "Certs" to state.adminCertificates.size.coerceAtLeast(1),
        "Payments" to state.adminPayments.size.coerceAtLeast(1)
    )
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Platform Analytics & Audit Logs", style = MaterialTheme.typography.headlineMedium) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Key Activity Metrics", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                        val maxVal = barValues.maxOf { it.second }.toFloat().coerceAtLeast(1f)
                        val barWidth = size.width / (barValues.size * 2f)
                        val colors = listOf(ElectricBlue, SubtlePurple, EmeraldVerified, AcademicGold)
                        barValues.forEachIndexed { idx, (_, value) ->
                            val ratio = value / maxVal
                            val barH = size.height * ratio * 0.85f
                            val left = idx * barWidth * 2f + barWidth * 0.5f
                            drawRect(
                                color = colors[idx % colors.size],
                                topLeft = Offset(left, size.height - barH),
                                size = Size(barWidth, barH)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        barValues.forEach { (lbl, v) ->
                            Text("$lbl ($v)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        item { Text("Immutable Audit Logs (${state.auditLogs.size})", style = MaterialTheme.typography.titleLarge) }
        items(state.auditLogs, key = { it.id.ifBlank { "${it.action}_${it.targetId}" } }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("${log.action} • ${log.targetType}/${log.targetId}", style = MaterialTheme.typography.titleSmall, color = ElectricBlue)
                    Text("${log.actorEmail}: ${log.details}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
