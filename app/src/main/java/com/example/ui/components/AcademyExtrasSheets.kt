package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.auth.TutorAcademySettings
import com.example.data.cloud.CloudNotification
import com.example.data.cloud.CloudPaymentClaim
import com.example.data.local.BatchEntity
import com.example.data.local.BillingMode
import com.example.data.local.FeeStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTutorColors
import com.example.util.ExportFormatter
import com.example.util.ImageCompressor
import com.example.util.IntentHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AcademySettingsDialog(
    initialSettings: TutorAcademySettings,
    onDismiss: () -> Unit,
    onSave: (TutorAcademySettings) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
    var academyName by remember { mutableStateOf(initialSettings.academyName) }
    var tutorName by remember { mutableStateOf(initialSettings.tutorName) }
    var phone by remember { mutableStateOf(initialSettings.phone) }
    var whatsapp by remember { mutableStateOf(initialSettings.whatsapp) }
    var email by remember { mutableStateOf(initialSettings.email) }
    var callingHours by remember { mutableStateOf(initialSettings.callingHours) }
    var upiId by remember { mutableStateOf(initialSettings.upiId) }
    var qrBase64 by remember { mutableStateOf(initialSettings.paymentQrBase64) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var isCompressing by remember { mutableStateOf(false) }

    val qrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        isCompressing = true
        try {
            val result = ImageCompressor.compressFromUri(context, uri, enhanceReadability = false)
            qrBase64 = result.base64
        } catch (e: Exception) {
            Toast.makeText(context, e.message ?: "Failed to load QR photo", Toast.LENGTH_SHORT).show()
        } finally {
            isCompressing = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Academy Contact & Payment Setup") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = academyName,
                    onValueChange = { academyName = it },
                    label = { Text("Academy Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_academy_name_input")
                )
                OutlinedTextField(
                    value = tutorName,
                    onValueChange = { tutorName = it },
                    label = { Text("Tutor Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number (Call Tutor)") },
                    placeholder = { Text("+91 98100 12345") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_phone_input")
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("WhatsApp Number") },
                    placeholder = { Text("+91 98100 12345") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_whatsapp_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = callingHours,
                    onValueChange = { callingHours = it },
                    label = { Text("Available Calling Hours") },
                    placeholder = { Text("e.g. Mon–Sat, 4 PM – 8 PM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text("Alternative UPI ID") },
                    placeholder = { Text("e.g. binduacademy@okicici") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_upi_input")
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Payment QR Code", style = MaterialTheme.typography.labelLarge)
                        }
                        if (isCompressing) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        if (qrBase64.isNotBlank()) {
                            CompressedThumbnailPreview(
                                imageBase64 = qrBase64,
                                contentDescription = "Tutor payment QR code",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(MaterialTheme.shapes.small)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    qrPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isCompressing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("upload_payment_qr_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (qrBase64.isBlank()) "Upload QR" else "Replace QR")
                            }
                            if (qrBase64.isNotBlank()) {
                                TextButton(
                                    onClick = { qrBase64 = ""; selectedUri = null },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialSettings.copy(
                            academyName = academyName,
                            tutorName = tutorName,
                            phone = phone,
                            whatsapp = whatsapp,
                            email = email,
                            callingHours = callingHours,
                            upiId = upiId,
                            paymentQrBase64 = qrBase64
                        )
                    )
                },
                enabled = !isCompressing,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_academy_settings_button")
            ) {
                Text("Save & Sync")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SendReminderDialog(
    batches: List<BatchEntity>,
    initialBatchId: Long? = null,
    onDismiss: () -> Unit,
    onSend: (title: String, message: String, category: String, batchId: Long?) -> Unit
) {
    val categories = listOf(
        "REMINDER" to "Reminder",
        "LIVE_CLASS" to "Live Class",
        "HOMEWORK" to "Homework",
        "FEE" to "Fee Alert"
    )
    var category by remember { mutableStateOf("REMINDER") }
    var selectedBatchId by remember { mutableStateOf(initialBatchId) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Send Student Alert")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Alert Type", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.forEach { (key, label) ->
                        FilterChip(
                            selected = category == key,
                            onClick = { category = key },
                            label = { Text(label) }
                        )
                    }
                }
                if (batches.isNotEmpty()) {
                    Text("Target Audience", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedBatchId == null,
                            onClick = { selectedBatchId = null },
                            label = { Text("All Students") }
                        )
                        batches.forEach { batch ->
                            FilterChip(
                                selected = selectedBatchId == batch.id,
                                onClick = { selectedBatchId = batch.id },
                                label = { Text(batch.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Alert Title") },
                    placeholder = { Text("e.g. Extra Revision Class at 6 PM") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_title_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message") },
                    placeholder = { Text("Write details for students & parents...") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSend(
                        title.trim().ifEmpty { "Academy Reminder" },
                        message.trim(),
                        category,
                        selectedBatchId
                    )
                },
                enabled = message.isNotBlank() || title.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("send_reminder_confirm_button")
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send Alert")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterBottomSheet(
    notifications: List<CloudNotification>,
    systemAlertsEnabled: Boolean,
    hasNotificationPermission: Boolean,
    onToggleSystemAlerts: (Boolean) -> Unit,
    onRequestPermission: () -> Unit,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalTutorColors.current
    val timeFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Notifications Inbox", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close notifications")
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Android System Alerts", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Notify for live links, new homework & fee updates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = systemAlertsEnabled,
                            onCheckedChange = onToggleSystemAlerts
                        )
                    }
                    if (!hasNotificationPermission && systemAlertsEnabled) {
                        OutlinedButton(
                            onClick = onRequestPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("grant_notif_permission_button")
                        ) {
                            Text("Allow Device Notifications")
                        }
                    }
                }
            }

            if (notifications.isNotEmpty()) {
                TextButton(
                    onClick = onMarkAllRead,
                    modifier = Modifier
                        .align(Alignment.End)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Mark All Read")
                }
            }

            if (notifications.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.NotificationsActive,
                    title = "No Alerts Yet",
                    subtitle = "Live class updates, homework posts, fee alerts, and tutor reminders appear here in real time."
                )
            } else {
                notifications.forEach { notif ->
                    val ts = notif.createdAt?.toDate()?.let { timeFormatter.format(Date(it.time)) } ?: "Just now"
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = notif.category.replace("_", " "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = ts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleSmall
                            )
                            if (notif.message.isNotBlank()) {
                                Text(
                                    text = notif.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentPayFeesBottomSheet(
    academyName: String,
    upiId: String,
    paymentQrBase64: String,
    monthKey: String,
    amountDue: Double,
    billingMode: BillingMode,
    attendedClasses: Int,
    ratePerClass: Double,
    feeStatus: FeeStatus,
    latestClaim: CloudPaymentClaim?,
    isBusy: Boolean,
    onPreviewQr: (String) -> Unit,
    onSubmitClaim: (monthKey: String, amount: Double, upiUsed: String, note: String, proofBase64: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var transactionNote by remember { mutableStateOf("") }
    var proofBase64 by remember { mutableStateOf("") }
    var selectedProofUri by remember { mutableStateOf<Uri?>(null) }
    var isCompressing by remember { mutableStateOf(false) }

    val proofPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedProofUri = uri
    }

    LaunchedEffect(selectedProofUri) {
        val uri = selectedProofUri ?: return@LaunchedEffect
        isCompressing = true
        try {
            val result = ImageCompressor.compressFromUri(context, uri, enhanceReadability = false)
            proofBase64 = result.base64
        } catch (e: Exception) {
            Toast.makeText(context, e.message ?: "Could not load payment screenshot", Toast.LENGTH_SHORT).show()
        } finally {
            isCompressing = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pay Tuition Fees", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "$academyName • $monthKey",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FeeStatusBadge(status = feeStatus)
            }

            // Breakdown Summary
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Total Payable: ₹${ExportFormatter.formatCurrency(amountDue)}",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (billingMode == BillingMode.PER_CLASS) {
                            "Per-Class Billing: $attendedClasses attended × ₹${ExportFormatter.formatCurrency(ratePerClass)}/class"
                        } else {
                            "Monthly Fixed Fee Plan"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (paymentQrBase64.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Scan Tutor's Payment QR", style = MaterialTheme.typography.titleSmall)
                        CompressedThumbnailPreview(
                            imageBase64 = paymentQrBase64,
                            contentDescription = "Academy Payment QR",
                            modifier = Modifier
                                .size(180.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onPreviewQr(paymentQrBase64) }
                        )
                        OutlinedButton(
                            onClick = {
                                val saved = IntentHelper.saveBase64ImageToGallery(context, paymentQrBase64)
                                Toast.makeText(
                                    context,
                                    if (saved) "QR Code saved to Pictures/BinduAcademy" else "Could not save QR image",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("save_qr_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download / Save QR Code")
                        }
                    }
                }
            }

            if (upiId.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Alternative UPI ID", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = upiId,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    IntentHelper.copyToClipboard(context, "Tutor UPI ID", upiId)
                                    Toast.makeText(context, "UPI ID copied", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_upi_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy UPI")
                            }
                            Button(
                                onClick = {
                                    val launched = IntentHelper.openUpiPayment(
                                        context = context,
                                        upiId = upiId,
                                        payeeName = academyName,
                                        amount = amountDue,
                                        transactionNote = "$academyName Fee $monthKey"
                                    )
                                    if (!launched) {
                                        Toast.makeText(context, "No UPI app found on device", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pay_via_upi_app_button")
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pay UPI App")
                            }
                        }
                    }
                }
            } else if (paymentQrBase64.isBlank()) {
                Text(
                    text = "Your tutor hasn't uploaded a QR code or UPI ID yet. You can still upload a fee payment screenshot below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (latestClaim != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (latestClaim.status == "APPROVED") ext.presentBg else ext.lateBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Latest confirmation (${latestClaim.monthKey}): ${latestClaim.status}" +
                            if (latestClaim.tutorNote.isNotBlank()) " • ${latestClaim.tutorNote}" else "",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Mark Paid / Upload Screenshot Verification Section
            if (feeStatus != FeeStatus.PAID) {
                Text("Already Paid? Send Proof to Tutor", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = transactionNote,
                    onValueChange = { transactionNote = it },
                    label = { Text("Transaction Ref / Note (Optional)") },
                    placeholder = { Text("e.g. Paid via GPay UTR 1234...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isCompressing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (proofBase64.isNotBlank()) {
                    CompressedThumbnailPreview(
                        imageBase64 = proofBase64,
                        contentDescription = "Payment screenshot preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(MaterialTheme.shapes.small)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            proofPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isCompressing,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("upload_payment_proof_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (proofBase64.isBlank()) "Attach Screenshot" else "Change Photo")
                    }
                    Button(
                        onClick = {
                            onSubmitClaim(monthKey, amountDue, upiId, transactionNote, proofBase64)
                            onDismiss()
                        },
                        enabled = !isBusy && !isCompressing && (proofBase64.isNotBlank() || transactionNote.isNotBlank()),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("mark_fee_paid_claim_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark as Paid")
                    }
                }
            }
        }
    }
}
