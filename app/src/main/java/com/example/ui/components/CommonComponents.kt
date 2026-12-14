package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CertificateTier
import com.example.data.model.Course
import com.example.data.remote.BankPaymentConfig
import com.example.security.AppSecurityHardening
import com.example.ui.theme.AcademicGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldVerified
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SubtlePurple
import com.example.ui.viewmodel.BankPaymentModalState
import com.example.util.QrAndPdfGenerator
import com.example.util.ReceiptImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun academyIconFor(iconName: String): ImageVector = when (iconName.lowercase()) {
    "computer" -> Icons.Default.Computer
    "code" -> Icons.Default.Code
    "security" -> Icons.Default.Security
    "memory" -> Icons.Default.Memory
    "router" -> Icons.Default.Router
    "psychology" -> Icons.Default.Psychology
    "cloud" -> Icons.Default.Cloud
    else -> Icons.Default.School
}

@DrawableRes
fun courseImageFor(courseId: String, academyId: String = ""): Int = when {
    courseId.contains("ict", ignoreCase = true) || academyId == "acad_a" -> R.drawable.img_course_ict
    courseId.contains("python", ignoreCase = true) || academyId == "acad_b" -> R.drawable.img_course_code
    courseId.contains("cyber", ignoreCase = true) || academyId == "acad_c" -> R.drawable.img_lab_banner
    courseId.contains("arduino", ignoreCase = true) || courseId.contains("embedded", ignoreCase = true) || academyId == "acad_d" -> R.drawable.img_course_hardware
    courseId.contains("net", ignoreCase = true) || academyId == "acad_e" -> R.drawable.img_hero_banner
    courseId.contains("ai", ignoreCase = true) || academyId == "acad_f" -> R.drawable.img_course_ai
    courseId.contains("cloud", ignoreCase = true) || courseId.contains("postgres", ignoreCase = true) || academyId == "acad_g" -> R.drawable.img_students_campus
    else -> R.drawable.img_course_code
}

@Composable
fun DebelsLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF0B1723),
        shape = CircleShape,
        modifier = modifier
            .size(size)
            .border(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.7f), CircleShape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.debels_logo_mark),
            contentDescription = "Debels ICT Solutions emblem",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        )
    }
}

data class StudentShowcaseHighlight(
    val title: String,
    val subtitle: String,
    val tag: String,
    @DrawableRes val imageRes: Int,
    val courseId: String
)

val debelsStudentHighlights: List<StudentShowcaseHighlight> = listOf(
    StudentShowcaseHighlight(
        title = "Collaborative Coding Cohorts",
        subtitle = "Students building real backend & web projects",
        tag = "CAMPUS LIFE",
        imageRes = R.drawable.img_students_campus,
        courseId = "course_cloud_postgres"
    ),
    StudentShowcaseHighlight(
        title = "Full-Stack Pair Programming",
        subtitle = "Python, React & REST APIs in active mentorship",
        tag = "ACADEMY B",
        imageRes = R.drawable.img_course_code,
        courseId = "course_python_fullstack"
    ),
    StudentShowcaseHighlight(
        title = "Embedded & Robotics Bench",
        subtitle = "Arduino sensors, multimeters & PC diagnostics",
        tag = "ACADEMY D",
        imageRes = R.drawable.img_course_hardware,
        courseId = "course_embedded_arduino"
    ),
    StudentShowcaseHighlight(
        title = "Applied AI & Data Workflows",
        subtitle = "Neural models & structured prompt engineering",
        tag = "ACADEMY F",
        imageRes = R.drawable.img_course_ai,
        courseId = "course_ai_applied"
    ),
    StudentShowcaseHighlight(
        title = "Workplace ICT & Analytics",
        subtitle = "Excel dashboards, docs & digital operations",
        tag = "ACADEMY A",
        imageRes = R.drawable.img_course_ict,
        courseId = "course_ict_office"
    )
)

@Composable
fun TechStudentsGalleryCarousel(
    courses: List<Course>,
    onCourseClick: (Course) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val cardWidth = (maxWidth * 0.72f).coerceIn(220.dp, 310.dp)
        val cardHeight = (cardWidth * 0.64f).coerceIn(152.dp, 192.dp)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            items(debelsStudentHighlights, key = { it.title }) { item ->
                val targetCourse = courses.firstOrNull { it.id == item.courseId }
                Card(
                    modifier = Modifier
                        .width(cardWidth)
                        .height(cardHeight)
                        .clickable(enabled = targetCourse != null) {
                            targetCourse?.let(onCourseClick)
                        }
                        .testTag("student_showcase_${item.courseId}"),
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = item.imageRes),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xFF0B1723).copy(alpha = 0.35f),
                                        Color(0xFF0B1723).copy(alpha = 0.92f)
                                    )
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Surface(
                            color = ElectricBlue.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.TopStart)
                        ) {
                            Text(
                                text = item.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CourseCard(
    course: Course,
    isEnrolled: Boolean,
    progressPercent: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val levelColor = when (course.level) {
        "BEGINNER" -> EmeraldVerified
        "INTERMEDIATE" -> ElectricBlue
        "ADVANCED" -> SubtlePurple
        else -> AcademicGold
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("course_card_${course.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column {
            // Visual Course Header Graphic
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                Image(
                    painter = painterResource(id = courseImageFor(course.id, course.academyId)),
                    contentDescription = "${course.title} visual cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF0B1723).copy(alpha = 0.25f),
                                    Color(0xFF0B1723).copy(alpha = 0.88f)
                                )
                            )
                        )
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.TopStart),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xFF0B1723).copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = course.academyName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF93C5FD),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            color = levelColor.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = course.level,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = course.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = course.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${course.durationHours}h • ${course.instructorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    Surface(
                        color = EmeraldVerified.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (course.priceNgn == 0L) "Free Tuition" else BankPaymentConfig.formatNgn(course.priceNgn),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldVerified,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isEnrolled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = "Enrolled",
                            tint = EmeraldVerified,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Enrolled • $progressPercent% Complete",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldVerified
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QrCodePreview(
    certificateCode: String,
    verifyUrl: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanUrl = remember(verifyUrl) { verifyUrl.trim() }
    val qrPayload = remember(cleanUrl, certificateCode) { cleanUrl.ifBlank { certificateCode.trim() } }
    val bitmap = remember(qrPayload) {
        if (qrPayload.isNotBlank()) QrAndPdfGenerator.generateQrBitmap(qrPayload, 320) else null
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                .clickable(enabled = cleanUrl.isNotBlank()) {
                    QrAndPdfGenerator.openVerifyUrl(context, cleanUrl)
                }
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Certificate verification QR code for $certificateCode",
                    modifier = Modifier.size(148.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Verify this certificate",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0A192F),
            textAlign = TextAlign.Center
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = cleanUrl.isNotBlank(), role = Role.Button) {
                    QrAndPdfGenerator.openVerifyUrl(context, cleanUrl)
                }
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag("open_qr_verify_url_button")
        ) {
            if (certificateCode.isNotBlank()) {
                Text(
                    text = certificateCode,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = ElectricBlue,
                    textDecoration = if (cleanUrl.isNotBlank()) TextDecoration.Underline else TextDecoration.None,
                    textAlign = TextAlign.Center
                )
            }
            if (cleanUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cleanUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue,
                    textDecoration = TextDecoration.Underline,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun CertificateIssuanceErrorBanner(
    errorMessage: String?,
    isIssuing: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isIssuing) {
        Surface(
            color = ElectricBlue.copy(alpha = 0.10f),
            shape = RoundedCornerShape(14.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.4.dp)
                Text(
                    text = "Issuing official certificate...",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    } else if (!errorMessage.isNullOrBlank()) {
        Surface(
            color = CrimsonAlert.copy(alpha = 0.10f),
            shape = RoundedCornerShape(14.dp),
            modifier = modifier
                .fillMaxWidth()
                .border(1.dp, CrimsonAlert.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .testTag("certificate_issue_error_banner")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrimsonAlert,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = onRetry,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("retry_issue_certificate_button")
                ) {
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
fun MoniepointBankDetailsCard(modifier: Modifier = Modifier) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    Surface(
        color = DeepNavy,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountBalance, contentDescription = null, tint = Color(0xFF60A5FA), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Official Payment Account",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF93C5FD)
                )
            }
            Text(
                text = "Bank Name: ${BankPaymentConfig.BANK_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
            Text(
                text = "Account Name: ${BankPaymentConfig.ACCOUNT_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Account No: ${BankPaymentConfig.ACCOUNT_NUMBER}",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = AcademicGold,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(BankPaymentConfig.ACCOUNT_NUMBER))
                        Toast.makeText(context, "Copied account number ${BankPaymentConfig.ACCOUNT_NUMBER}", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("copy_moniepoint_account_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy account number", tint = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BankTransferCheckoutDialog(
    state: BankPaymentModalState,
    defaultPayerName: String,
    courses: List<Course> = emptyList(),
    onSelectCourseAndTier: (Course, CertificateTier) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onSubmitReceipt: (
        channel: String,
        payerName: String,
        payerBank: String,
        transferReference: String,
        receiptFileName: String,
        receiptImageBase64: String
    ) -> Unit
) {
    if (!state.isOpen) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedChannel by remember(state.reference) { mutableStateOf(state.channel) }
    var payerName by remember(state.reference) { mutableStateOf(defaultPayerName) }
    var payerBank by remember(state.reference) { mutableStateOf("") }
    var transferRef by remember(state.reference) { mutableStateOf("") }
    var receiptFileName by remember(state.reference) { mutableStateOf("") }
    var receiptBase64 by remember(state.reference) { mutableStateOf("") }
    var isEncodingReceipt by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var courseDropdownExpanded by remember { mutableStateOf(false) }

    val receiptBitmap = remember(receiptBase64) {
        if (receiptBase64.isNotBlank()) ReceiptImageHelper.decodeBase64Bitmap(receiptBase64) else null
    }

    fun handlePickedUri(uri: android.net.Uri?) {
        if (uri != null) {
            isEncodingReceipt = true
            localError = null
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    ReceiptImageHelper.encodeReceiptFromUri(context, uri)
                }
                isEncodingReceipt = false
                if (encoded != null) {
                    receiptFileName = encoded.fileName
                    receiptBase64 = encoded.base64
                } else {
                    localError = "Unable to process selected image. Please choose a JPG or PNG receipt screenshot."
                }
            }
        }
    }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> handlePickedUri(uri) }

    val fallbackFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> handlePickedUri(uri) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountBalance, contentDescription = null, tint = EmeraldVerified)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Payment & Receipt Upload", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.allowCourseSelection && courses.isNotEmpty()) {
                    val activeCourse = state.course ?: courses.first()
                    Text("Select Course & Certificate Tier:", style = MaterialTheme.typography.labelLarge)
                    ExposedDropdownMenuBox(
                        expanded = courseDropdownExpanded,
                        onExpandedChange = { courseDropdownExpanded = !courseDropdownExpanded }
                    ) {
                        OutlinedTextField(
                            value = activeCourse.title,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Course") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseDropdownExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .testTag("payment_course_selector")
                        )
                        ExposedDropdownMenu(
                            expanded = courseDropdownExpanded,
                            onDismissRequest = { courseDropdownExpanded = false }
                        ) {
                            courses.forEach { courseItem ->
                                DropdownMenuItem(
                                    text = { Text("${courseItem.title} (${courseItem.academyName})") },
                                    onClick = {
                                        onSelectCourseAndTier(courseItem, state.tier)
                                        courseDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CertificateTier.entries.forEach { tierOption ->
                            FilterChip(
                                selected = state.tier == tierOption,
                                onClick = { onSelectCourseAndTier(activeCourse, tierOption) },
                                label = {
                                    Text(
                                        "${tierOption.name.lowercase().replaceFirstChar { it.uppercase() }} (${BankPaymentConfig.formatNgn(tierOption.defaultPriceNgn)})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("payment_tier_${tierOption.name.lowercase()}")
                            )
                        }
                    }
                } else {
                    Text(
                        text = state.course?.title ?: "Certification Fee",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Text(
                            text = "${state.tier.label} — ${BankPaymentConfig.formatNgn(state.amountNgn)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Portal Ref: ${state.reference}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                MoniepointBankDetailsCard()

                Text("Payment Method:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        BankPaymentConfig.CHANNEL_BANK_TRANSFER to "Bank Transfer",
                        BankPaymentConfig.CHANNEL_DIRECT_DEPOSIT to "Bank Deposit"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = selectedChannel == id,
                            onClick = { selectedChannel = id },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f).testTag("pay_channel_$id")
                        )
                    }
                }

                OutlinedTextField(
                    value = payerName,
                    onValueChange = { payerName = it },
                    label = { Text("Sender / Depositor Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payer_name_input")
                )
                OutlinedTextField(
                    value = payerBank,
                    onValueChange = { payerBank = it },
                    label = {
                        Text(
                            if (selectedChannel == BankPaymentConfig.CHANNEL_BANK_TRANSFER) "Sender Bank (e.g. GTBank, OPay, Kuda)"
                            else "Bank Branch / Deposit Location"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("payer_bank_input")
                )
                OutlinedTextField(
                    value = transferRef,
                    onValueChange = { transferRef = it },
                    label = { Text("Transfer Session ID / Teller No. (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("transfer_ref_input")
                )

                // Dedicated Payment Receipt Upload Space
                Surface(
                    color = if (receiptBitmap != null) {
                        EmeraldVerified.copy(alpha = 0.08f)
                    } else {
                        ElectricBlue.copy(alpha = 0.06f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.5.dp,
                            color = if (receiptBitmap != null) EmeraldVerified else ElectricBlue.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(enabled = !isEncodingReceipt && !state.isProcessing) {
                            receiptPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("receipt_upload_dropzone")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (receiptBitmap != null) Icons.Default.CheckCircle else Icons.Default.CloudUpload,
                            contentDescription = "Receipt upload zone",
                            tint = if (receiptBitmap != null) EmeraldVerified else ElectricBlue,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (receiptFileName.isBlank()) {
                                "Payment Receipt Upload Space *"
                            } else {
                                "Receipt Attached: $receiptFileName"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (receiptFileName.isBlank()) {
                                "Tap below to attach a clear screenshot or photo of your bank transfer receipt or deposit slip."
                            } else {
                                "Preview ready below. Tap Submit Receipt to send for verification."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        if (isEncodingReceipt) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Preparing receipt image...", style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        if (receiptBitmap != null) {
                            Image(
                                bitmap = receiptBitmap.asImageBitmap(),
                                contentDescription = "Selected payment receipt preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, EmeraldVerified, RoundedCornerShape(10.dp))
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    receiptPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isEncodingReceipt && !state.isProcessing,
                                modifier = Modifier.testTag("upload_receipt_button")
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (receiptFileName.isBlank()) "Photo Gallery" else "Replace Receipt")
                            }
                            TextButton(
                                onClick = { fallbackFilePicker.launch("image/*") },
                                enabled = !isEncodingReceipt && !state.isProcessing,
                                modifier = Modifier.testTag("browse_receipt_file_button")
                            ) {
                                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Browse Files")
                            }
                        }
                    }
                }

                val messageToShow = localError ?: state.statusNote
                if (messageToShow.isNotBlank()) {
                    Text(
                        text = messageToShow,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (localError != null) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.isProcessing) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uploading receipt to verification portal...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (payerName.trim().length < 2) {
                        localError = "Enter the name on the transfer or bank teller."
                        return@Button
                    }
                    if (receiptBase64.isBlank()) {
                        localError = "Please select your receipt screenshot or deposit slip photo."
                        return@Button
                    }
                    localError = null
                    onSubmitReceipt(
                        selectedChannel,
                        payerName,
                        payerBank,
                        transferRef,
                        receiptFileName,
                        receiptBase64
                    )
                },
                enabled = !state.isProcessing && !isEncodingReceipt,
                modifier = Modifier.testTag("submit_receipt_button")
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Submit Receipt")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
fun ReceiptPreviewDialog(
    receiptBase64: String,
    title: String,
    onDismiss: () -> Unit
) {
    val bitmap = remember(receiptBase64) { ReceiptImageHelper.decodeBase64Bitmap(receiptBase64) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Uploaded payment receipt",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Text("Unable to decode receipt preview image.", color = CrimsonAlert)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateAvailableDialog(
    releaseInfo: com.example.util.ReleaseInfo,
    currentVersionName: String = com.example.BuildConfig.VERSION_NAME,
    isDownloading: Boolean = false,
    downloadProgress: Float = 0f,
    statusMessage: String? = null,
    isError: Boolean = false,
    needsInstallPermission: Boolean = false,
    onDismiss: () -> Unit,
    onSkipVersion: () -> Unit = onDismiss,
    onOpenSettingsForInstall: () -> Unit = {},
    onOpenInBrowser: () -> Unit = {},
    onUpdateClick: () -> Unit
) {
    val sizeMbText = remember(releaseInfo.assetSizeBytes) {
        if (releaseInfo.assetSizeBytes > 0L) {
            String.format(java.util.Locale.US, "%.1f MB APK", releaseInfo.assetSizeBytes / (1024f * 1024f))
        } else {
            "Verified Release"
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.SystemUpdate, contentDescription = "App update icon", tint = ElectricBlue)
                Spacer(modifier = Modifier.width(8.dp))
                Text("App Update v${releaseInfo.versionName}")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusBadge("v$currentVersionName → v${releaseInfo.versionName}", EmeraldVerified)
                    StatusBadge(sizeMbText, ElectricBlue)
                }

                Text(
                    text = "A newer release of Debels Tech Academy is ready from GitHub Releases. Package integrity and application ID are verified automatically before installation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = releaseInfo.releaseNotes.replace("\\n", "\n"),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                if (isDownloading) {
                    val pct = (downloadProgress * 100).toInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                        )
                        Text(
                            text = "Downloading & verifying update... $pct%",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricBlue
                        )
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) CrimsonAlert else EmeraldVerified
                    )
                }

                if (needsInstallPermission) {
                    OutlinedButton(
                        onClick = onOpenSettingsForInstall,
                        modifier = Modifier.fillMaxWidth().testTag("grant_install_permission_button")
                    ) {
                        Text("Allow App Installs in Settings")
                    }
                }

                TextButton(
                    onClick = onOpenInBrowser,
                    enabled = !isDownloading,
                    modifier = Modifier.align(Alignment.End).testTag("open_github_release_button")
                ) {
                    Text("Open Release in Browser")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateClick,
                enabled = !isDownloading,
                modifier = Modifier.testTag("download_install_update_button")
            ) {
                Text(
                    if (isDownloading) "Downloading..."
                    else if (releaseInfo.isDirectApk) "Download & Install"
                    else "Get Update"
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    onClick = onSkipVersion,
                    enabled = !isDownloading,
                    modifier = Modifier.testTag("skip_update_version_button")
                ) {
                    Text("Skip")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isDownloading,
                    modifier = Modifier.testTag("dismiss_update_dialog_button")
                ) {
                    Text("Later")
                }
            }
        }
    )
}

@Composable
fun VisitWebsiteFooterBanner(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val label = stringResource(id = R.string.visit_website_here_label)
    val hostLink = stringResource(id = R.string.official_website_host)
    val targetUrl = "https://debelsictsolutions.com.ng"
    val shape = if (compact) RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp) else RoundedCornerShape(14.dp)

    val statementAnnotated = remember(label, hostLink) {
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append(label)
            }
            append("  •  ")
            withStyle(
                SpanStyle(
                    color = ElectricBlue,
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline
                )
            ) {
                append(hostLink)
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
        shape = shape,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .border(
                width = 1.dp,
                color = ElectricBlue.copy(alpha = 0.30f),
                shape = shape
            )
            .clickable(role = Role.Button) {
                val safeUrl = if (AppSecurityHardening.verifyOfficialWebsiteUrl(targetUrl)) {
                    targetUrl
                } else {
                    "https://debelsictsolutions.com.ng"
                }
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }.onFailure {
                    Toast.makeText(context, "Unable to open browser for $hostLink", Toast.LENGTH_SHORT).show()
                }
            }
            .testTag("visit_website_link")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 14.dp else 16.dp,
                    vertical = if (compact) 10.dp else 12.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Public,
                contentDescription = "Visit official Debels ICT Solutions website",
                tint = ElectricBlue,
                modifier = Modifier.size(if (compact) 18.dp else 20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = statementAnnotated,
                style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open external website",
                tint = ElectricBlue,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}



