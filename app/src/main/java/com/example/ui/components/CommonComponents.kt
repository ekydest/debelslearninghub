package com.example.ui.components

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Course
import com.example.data.remote.BankPaymentConfig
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

@Composable
fun CourseCard(
    course: Course,
    isEnrolled: Boolean,
    progressPercent: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("course_card_${course.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(text = course.academyName, color = ElectricBlue)
                StatusBadge(
                    text = course.level,
                    color = when (course.level) {
                        "BEGINNER" -> EmeraldVerified
                        "INTERMEDIATE" -> ElectricBlue
                        "ADVANCED" -> SubtlePurple
                        else -> AcademicGold
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = course.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = course.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${course.durationHours}h • ${course.instructorName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (course.priceNgn == 0L) "Free Tuition" else BankPaymentConfig.formatNgn(course.priceNgn),
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldVerified
                )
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

@Composable
fun QrCodePreview(
    verificationCode: String,
    modifier: Modifier = Modifier
) {
    val url = remember(verificationCode) { QrAndPdfGenerator.verificationUrlFor(verificationCode) }
    val bitmap = remember(url) { QrAndPdfGenerator.generateQrBitmap(url, 320) }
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
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Certificate verification QR code for $verificationCode",
                modifier = Modifier.size(148.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = url,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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

@Composable
fun BankTransferCheckoutDialog(
    state: BankPaymentModalState,
    defaultPayerName: String,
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

    val receiptBitmap = remember(receiptBase64) {
        if (receiptBase64.isNotBlank()) ReceiptImageHelper.decodeBase64Bitmap(receiptBase64) else null
    }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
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
                    localError = "Unable to process selected image. Try a JPG/PNG receipt screenshot."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AccountBalance, contentDescription = null, tint = EmeraldVerified)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Bank Transfer & Deposit", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = state.course?.title ?: "Certification Fee",
                    style = MaterialTheme.typography.titleMedium
                )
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

                OutlinedButton(
                    onClick = {
                        receiptPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isEncodingReceipt && !state.isProcessing,
                    modifier = Modifier.fillMaxWidth().testTag("upload_receipt_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (receiptFileName.isBlank()) "Upload Payment Receipt Image *" else "Change Receipt ($receiptFileName)")
                }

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
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, EmeraldVerified, RoundedCornerShape(10.dp))
                    )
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
