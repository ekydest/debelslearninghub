package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Course
import com.example.data.model.Enrollment
import com.example.data.model.PaymentRecord
import com.example.data.remote.BankPaymentConfig
import com.example.ui.components.MoniepointBankDetailsCard
import com.example.ui.components.QrCodePreview
import com.example.ui.components.ReceiptPreviewDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.AcademyDashboardState
import com.example.util.QrAndPdfGenerator
import com.example.util.ReceiptImageHelper

private enum class StudentTab(val label: String) {
    OVERVIEW("My Learning"),
    CERTIFICATES("My Certificates"),
    EXAMS("Exam Scores"),
    PAYMENTS("Payments"),
    NOTIFICATIONS("Notifications")
}

@Composable
fun StudentDashboardScreen(
    state: AcademyDashboardState,
    onOpenCourse: (Course) -> Unit,
    onOpenCertificationCheckout: (Course, Enrollment) -> Unit,
    onResubmitReceipt: (PaymentRecord) -> Unit,
    onIssueFromVerifiedPayment: (PaymentRecord) -> Unit,
    onUpdateProfile: (String, String, String, String, String?, Boolean) -> Unit,
    onMarkNotificationRead: (String) -> Unit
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
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("student_tab_${tab.name.lowercase()}")
                    )
                }
            }

            when (activeTab) {
                StudentTab.OVERVIEW -> StudentOverviewList(
                    state = state,
                    onEditProfile = { showEditProfile = true },
                    onOpenCourse = onOpenCourse,
                    onOpenCheckout = onOpenCertificationCheckout
                )
                StudentTab.CERTIFICATES -> CertificatesTabList(
                    state = state,
                    onDownloadPdf = { cert -> QrAndPdfGenerator.shareCertificatePdf(context, cert) }
                )
                StudentTab.EXAMS -> ExamHistoryTabList(state)
                StudentTab.PAYMENTS -> PaymentHistoryTabList(
                    state = state,
                    onResubmitReceipt = onResubmitReceipt,
                    onIssueFromPayment = onIssueFromVerifiedPayment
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
    onEditProfile: () -> Unit,
    onOpenCourse: (Course) -> Unit,
    onOpenCheckout: (Course, Enrollment) -> Unit
) {
    val profile = state.profile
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
                            text = "${profile?.country ?: "Nigeria"} • ${profile?.role ?: "STUDENT"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF93C5FD)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        }
                    }
                    IconButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_button")) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit profile", tint = Color.White)
                    }
                }
            }
        }

        // Quick Metrics
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricMiniCard("Enrolled", "${state.enrollments.size}", ElectricBlue, Modifier.weight(1f))
                MetricMiniCard("Exams", "${state.examAttempts.size}", SubtlePurple, Modifier.weight(1f))
                MetricMiniCard("Certificates", "${state.certificates.size}", EmeraldVerified, Modifier.weight(1f))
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
                            "Visit the Explore tab to browse Academies A–G and enroll in any course.",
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
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(enr.courseTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadge(
                                text = if (hasCert) "CERTIFIED" else if (enr.certEligible) "ELIGIBLE" else "${enr.progressPercent}%",
                                color = if (hasCert || enr.certEligible) EmeraldVerified else ElectricBlue
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (enr.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                        )
                        Text(
                            text = "Lessons: ${enr.completedLessonsCount}/${enr.totalLessonsCount} • Labs: ${enr.completedLabIds.size} • Exam: ${if (enr.examPassed) "Passed (${enr.bestExamScore}%)" else "Pending"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (course != null) {
                                Button(
                                    onClick = { onOpenCourse(course) },
                                    modifier = Modifier.testTag("resume_course_${course.id}")
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Resume Course")
                                }
                                if (!hasCert && enr.certEligible) {
                                    OutlinedButton(
                                        onClick = { onOpenCheckout(course, enr) },
                                        modifier = Modifier.testTag("pay_cert_${course.id}")
                                    ) {
                                        Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Get Certificate")
                                    }
                                }
                            }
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

@Composable
private fun CertificatesTabList(
    state: AcademyDashboardState,
    onDownloadPdf: (com.example.data.model.CertificateRecord) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("My Digital Certificates", style = MaterialTheme.typography.headlineMedium) }
        if (state.certificates.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = R.drawable.debels_logo_mark),
                            contentDescription = "Debels ICT Solutions Seal",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(88.dp).clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No Certificates Earned Yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Complete all course lessons, pass the final exam, and upload your bank transfer/deposit receipt for Moniepoint MFB verification to unlock your official PDF & QR certificate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.certificates, key = { it.certificateNumber }) { cert ->
                val color = if (cert.status == "VALID") EmeraldVerified else CrimsonAlert
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge("${cert.certificateLevel} • ${cert.status}", color)
                        Text(cert.courseName, style = MaterialTheme.typography.titleLarge)
                        Text("${cert.studentName} • ${cert.academyName}", style = MaterialTheme.typography.bodyMedium)
                        Text("Cert No: ${cert.certificateNumber} • Issued ${cert.issuedDateText}", style = MaterialTheme.typography.labelSmall)
                        QrCodePreview(verificationCode = cert.verificationCode)
                        Button(
                            onClick = { onDownloadPdf(cert) },
                            modifier = Modifier.fillMaxWidth().testTag("download_pdf_${cert.certificateNumber}")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download / Share PDF Certificate")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamHistoryTabList(state: AcademyDashboardState) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Examination History & Scores", style = MaterialTheme.typography.headlineMedium) }
        if (state.examAttempts.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Quiz, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("You have not attempted any examinations yet.")
                    }
                }
            }
        } else {
            items(state.examAttempts, key = { it.id.ifBlank { "${it.examId}_${it.attemptNumber}" } }) { att ->
                val color = if (att.passed) EmeraldVerified else CrimsonAlert
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Attempt #${att.attemptNumber} • ${att.examId}", style = MaterialTheme.typography.titleMedium)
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
    onResubmitReceipt: (PaymentRecord) -> Unit,
    onIssueFromPayment: (PaymentRecord) -> Unit
) {
    var previewPayment by remember { mutableStateOf<PaymentRecord?>(null) }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Bank Transfer & Deposit History (NGN)", style = MaterialTheme.typography.headlineMedium) }
        item { MoniepointBankDetailsCard() }
        if (state.payments.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Payment, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("No bank transfer or deposit receipts uploaded yet.")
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

@Composable
private fun NotificationsTabList(
    state: AcademyDashboardState,
    onMarkRead: (String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Notifications & Email Alerts", style = MaterialTheme.typography.headlineMedium) }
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
