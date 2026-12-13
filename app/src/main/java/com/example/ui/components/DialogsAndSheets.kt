package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceStatus
import com.example.data.local.BatchEntity
import com.example.data.local.BillingMode
import com.example.data.local.FeeStatus
import com.example.data.local.HomeworkStatus
import com.example.data.local.HomeworkSubmissionEntity
import com.example.data.local.StudentEntity
import com.example.ui.theme.BatchAccentPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTutorColors
import com.example.util.CalendarDate
import com.example.util.DayOfWeekHelper
import com.example.util.ExportFormatter
import com.example.util.ImageCompressor
import com.example.viewmodel.StudentHistoryDetail

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchEditorDialog(
    initialBatch: BatchEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        subject: String,
        days: Set<String>,
        timeSlot: String,
        meetingLink: String,
        monthlyFee: Double,
        billingMode: BillingMode,
        perClassRate: Double,
        colorIndex: Int
    ) -> Unit
) {
    var name by remember { mutableStateOf(initialBatch?.name ?: "") }
    var subject by remember { mutableStateOf(initialBatch?.subject ?: "") }
    var selectedDays by remember {
        mutableStateOf(
            initialBatch?.let { DayOfWeekHelper.parseCsv(it.daysCsv) }
                ?: setOf("MON", "WED", "FRI")
        )
    }
    var timeSlot by remember { mutableStateOf(initialBatch?.timeSlot ?: "5:00 PM - 6:00 PM") }
    var meetingLink by remember { mutableStateOf(initialBatch?.meetingLink ?: "") }
    var billingMode by remember {
        mutableStateOf(
            initialBatch?.let { BillingMode.fromString(it.billingMode) } ?: BillingMode.MONTHLY
        )
    }
    var feeText by remember {
        mutableStateOf(
            initialBatch?.defaultMonthlyFee?.takeIf { it > 0 }?.toInt()?.toString() ?: "1500"
        )
    }
    var perClassRateText by remember {
        mutableStateOf(
            initialBatch?.perClassRate?.takeIf { it > 0 }?.toInt()?.toString() ?: "200"
        )
    }
    var colorIndex by remember { mutableIntStateOf(initialBatch?.colorIndex ?: 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialBatch == null) "Create Batch" else "Edit Batch")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Batch Name") },
                    placeholder = { Text("e.g. Grade 10 Mathematics") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_name_input")
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g. Mathematics") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_subject_input")
                )
                Text(
                    text = "Recurring Days",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DayOfWeekHelper.ALL_DAYS.forEach { day ->
                        val active = day in selectedDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedDays = if (active && selectedDays.size > 1) {
                                    selectedDays - day
                                } else {
                                    selectedDays + day
                                }
                            },
                            label = { Text(DayOfWeekHelper.shortLabel(day)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = timeSlot,
                    onValueChange = { timeSlot = it },
                    label = { Text("Class Timing") },
                    placeholder = { Text("e.g. 5:00 PM - 6:00 PM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = meetingLink,
                    onValueChange = { meetingLink = it },
                    label = { Text("Google Meet / Zoom Link") },
                    placeholder = { Text("https://meet.google.com/...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("batch_link_input")
                )

                Text(
                    text = "Fee Billing Mode",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BillingMode.entries.forEach { mode ->
                        FilterChip(
                            selected = billingMode == mode,
                            onClick = { billingMode = mode },
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (billingMode == BillingMode.MONTHLY) {
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Default Monthly Fee (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = perClassRateText,
                        onValueChange = { perClassRateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Rate Per Class Attended (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "Batch Color",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BatchAccentPalette.forEachIndexed { idx, color ->
                        val selected = colorIndex == idx
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorIndex = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fee = feeText.toDoubleOrNull() ?: 0.0
                    val rate = perClassRateText.toDoubleOrNull() ?: 200.0
                    onSave(name, subject, selectedDays, timeSlot, meetingLink, fee, billingMode, rate, colorIndex)
                },
                enabled = name.isNotBlank() && subject.isNotBlank(),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_batch_button")
            ) {
                Text(if (initialBatch == null) "Create" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditMeetingLinkDialog(
    batch: BatchEntity,
    onDismiss: () -> Unit,
    onSave: (link: String, notifyStudents: Boolean) -> Unit
) {
    var link by remember { mutableStateOf(batch.meetingLink) }
    var notifyStudents by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Live Class Link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a Google Meet or Zoom URL for ${batch.name}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it },
                    label = { Text("Meeting URL") },
                    placeholder = { Text("https://meet.google.com/abc-defg-hij") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_link_field")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Send live class alert to students",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = notifyStudents,
                        onCheckedChange = { notifyStudents = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(link, notifyStudents) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_link_button")
            ) {
                Text("Save Link")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentEditorDialog(
    batches: List<BatchEntity>,
    initialStudent: StudentEntity? = null,
    defaultBatchId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (
        batchId: Long,
        name: String,
        phone: String,
        monthlyFee: Double,
        billingMode: String,
        perClassRate: Double
    ) -> Unit
) {
    val initialBatch = batches.firstOrNull {
        it.id == (initialStudent?.batchId ?: defaultBatchId)
    } ?: batches.firstOrNull()

    var selectedBatch by remember { mutableStateOf(initialBatch) }
    var batchDropdownExpanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(initialStudent?.name ?: "") }
    var phone by remember { mutableStateOf(initialStudent?.phone ?: "") }
    var billingOverride by remember { mutableStateOf(initialStudent?.billingMode ?: "INHERIT") }
    var feeText by remember {
        mutableStateOf(
            (initialStudent?.monthlyFee ?: initialBatch?.defaultMonthlyFee ?: 1500.0)
                .takeIf { it > 0 }?.toInt()?.toString() ?: "1500"
        )
    }
    var rateText by remember {
        mutableStateOf(
            (initialStudent?.perClassRate?.takeIf { it > 0 } ?: initialBatch?.perClassRate ?: 200.0)
                .toInt().toString()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialStudent == null) "Add Student" else "Edit Student") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Student Name") },
                    placeholder = { Text("e.g. Aarav Sharma") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_name_input")
                )

                ExposedDropdownMenuBox(
                    expanded = batchDropdownExpanded,
                    onExpandedChange = { batchDropdownExpanded = !batchDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedBatch?.name ?: "Select Batch",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Batch") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = batchDropdownExpanded)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = batchDropdownExpanded,
                        onDismissRequest = { batchDropdownExpanded = false }
                    ) {
                        batches.forEach { batch ->
                            DropdownMenuItem(
                                text = { Text("${batch.name} (${batch.subject})") },
                                onClick = {
                                    selectedBatch = batch
                                    if (initialStudent == null) {
                                        if (batch.defaultMonthlyFee > 0) {
                                            feeText = batch.defaultMonthlyFee.toInt().toString()
                                        }
                                        if (batch.perClassRate > 0) {
                                            rateText = batch.perClassRate.toInt().toString()
                                        }
                                    }
                                    batchDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone / Parent Contact") },
                    placeholder = { Text("+91 98100 12345") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Student Fee Plan", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "INHERIT" to "Use Batch Plan",
                        BillingMode.MONTHLY.name to "Monthly",
                        BillingMode.PER_CLASS.name to "Per Class"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = billingOverride == key,
                            onClick = { billingOverride = key },
                            label = { Text(label) }
                        )
                    }
                }

                val showPerClass = billingOverride == BillingMode.PER_CLASS.name ||
                    (billingOverride == "INHERIT" && selectedBatch?.billingMode == BillingMode.PER_CLASS.name)

                if (showPerClass) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Per-Class Rate (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { feeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Monthly Fee (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bId = selectedBatch?.id ?: return@Button
                    onSave(
                        bId,
                        name,
                        phone,
                        feeText.toDoubleOrNull() ?: 0.0,
                        billingOverride,
                        rateText.toDoubleOrNull() ?: 0.0
                    )
                },
                enabled = name.isNotBlank() && selectedBatch != null,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_student_button")
            ) {
                Text(if (initialStudent == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionLogDialog(
    batchName: String,
    date: CalendarDate,
    initialTopic: String,
    initialHomework: String,
    initialHomeworkStatus: HomeworkStatus,
    initialImages: List<String> = emptyList(),
    initialOriginalKb: Int = 0,
    initialCompressedKb: Int = 0,
    initialImageCleared: Boolean = false,
    onPreviewImages: (title: String, subtitle: String, images: List<String>, initialIndex: Int) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit,
    onSave: (
        topic: String,
        homework: String,
        status: HomeworkStatus,
        images: List<String>,
        originalKb: Int,
        compressedKb: Int,
        imageCleared: Boolean,
        notifyStudents: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
    var topic by remember { mutableStateOf(initialTopic) }
    var homework by remember { mutableStateOf(initialHomework) }
    var hwStatus by remember { mutableStateOf(initialHomeworkStatus) }
    var imagesList by remember { mutableStateOf(initialImages.filter { it.isNotBlank() }.take(4)) }
    var originalKb by remember { mutableIntStateOf(initialOriginalKb) }
    var compressedKb by remember { mutableIntStateOf(initialCompressedKb) }
    var imageCleared by remember { mutableStateOf(initialImageCleared) }
    var enhanceReadability by remember { mutableStateOf(true) }
    var notifyStudents by remember { mutableStateOf(true) }
    var pendingUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var isCompressing by remember { mutableStateOf(false) }
    var compressError by remember { mutableStateOf<String?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pendingUris = uris
            compressError = null
        }
    }

    LaunchedEffect(pendingUris) {
        if (pendingUris.isEmpty()) return@LaunchedEffect
        isCompressing = true
        compressError = null
        try {
            val remainingSlots = (4 - imagesList.size).coerceAtLeast(1)
            val newImgs = mutableListOf<String>()
            var addedOrig = 0
            var addedComp = 0
            for (uri in pendingUris.take(remainingSlots)) {
                val res = ImageCompressor.compressFromUri(context, uri, enhanceReadability)
                newImgs.add(res.base64)
                addedOrig += res.originalKb
                addedComp += res.compressedKb
            }
            imagesList = (imagesList + newImgs).take(4)
            originalKb += addedOrig
            compressedKb += addedComp
            imageCleared = false
            if (hwStatus == HomeworkStatus.NONE) {
                hwStatus = HomeworkStatus.ASSIGNED
            }
        } catch (e: Exception) {
            compressError = e.message ?: "Failed to compress image"
        } finally {
            pendingUris = emptyList()
            isCompressing = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Topic & Homework Log") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$batchName • ${date.displayShort()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Topic Taught") },
                    placeholder = { Text("e.g. Quadratic Equations") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_topic_input")
                )
                OutlinedTextField(
                    value = homework,
                    onValueChange = {
                        homework = it
                        if (it.isNotBlank() && hwStatus == HomeworkStatus.NONE) {
                            hwStatus = HomeworkStatus.ASSIGNED
                        }
                    },
                    label = { Text("Homework Assigned") },
                    placeholder = { Text("e.g. Worksheet #4 Q1-Q10") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_homework_input")
                )

                // Multi-photo Homework Worksheet Attachment (Up to 4 photos)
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
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoFixHigh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Enhance & Compress (${imagesList.size}/4)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "Attach up to 4 readable pages",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = enhanceReadability,
                                onCheckedChange = { enhanceReadability = it },
                                modifier = Modifier.testTag("homework_readability_switch")
                            )
                        }

                        if (isCompressing) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Compressing pages while preserving text clarity...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        compressError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (imagesList.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                imagesList.forEachIndexed { idx, imgB64 ->
                                    Box(
                                        modifier = Modifier
                                            .width(120.dp)
                                            .height(110.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable {
                                                onPreviewImages(
                                                    "Homework Worksheet",
                                                    "$batchName • ${compressedKb} KB (${imagesList.size} page(s))",
                                                    imagesList,
                                                    idx
                                                )
                                            }
                                    ) {
                                        CompressedThumbnailPreview(
                                            imageBase64 = imgB64,
                                            contentDescription = "Homework page ${idx + 1}",
                                            modifier = Modifier
                                                .width(120.dp)
                                                .height(110.dp)
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.65f),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    imagesList = imagesList.filterIndexed { i, _ -> i != idx }
                                                    if (imagesList.isEmpty()) {
                                                        compressedKb = 0
                                                        imageCleared = true
                                                    }
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove page",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (imageCleared) {
                            Text(
                                text = "Previous worksheet photos were cleared after completion.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    multiPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isCompressing && imagesList.size < 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("attach_homework_photo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (imagesList.isEmpty()) "Attach Photos" else "Add More (${imagesList.size}/4)")
                            }
                            if (imagesList.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        imagesList = emptyList()
                                        compressedKb = 0
                                        imageCleared = true
                                    },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Homework Status",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HomeworkStatus.entries.forEach { st ->
                        FilterChip(
                            selected = hwStatus == st,
                            onClick = { hwStatus = st },
                            label = { Text(st.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Notify students in Cloud Inbox",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = notifyStudents,
                        onCheckedChange = { notifyStudents = it }
                    )
                }

                if (hwStatus == HomeworkStatus.COMPLETED && imagesList.isNotEmpty()) {
                    Text(
                        text = "Note: Saving as Completed automatically clears attached photos to keep storage light.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(topic, homework, hwStatus, imagesList, originalKb, compressedKb, imageCleared, notifyStudents)
                },
                enabled = !isCompressing,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_session_log_button")
            ) {
                Text("Save Log")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentAnswerDialog(
    batchName: String,
    dateLabel: String,
    homeworkText: String,
    students: List<StudentEntity>,
    initialStudentId: Long?,
    existingSubmission: HomeworkSubmissionEntity?,
    onPreviewImages: (title: String, subtitle: String, images: List<String>, initialIndex: Int) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        studentId: Long,
        answerText: String,
        images: List<String>,
        originalKb: Int,
        compressedKb: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
    val initialStudent = students.firstOrNull { it.id == initialStudentId } ?: students.firstOrNull()
    var selectedStudent by remember { mutableStateOf(initialStudent) }
    var studentMenuExpanded by remember { mutableStateOf(false) }

    var answerText by remember(existingSubmission?.id) {
        mutableStateOf(existingSubmission?.answerText ?: "")
    }
    var imagesList by remember(existingSubmission?.id) {
        mutableStateOf(existingSubmission?.allAnswerImages().orEmpty())
    }
    var originalKb by remember(existingSubmission?.id) {
        mutableIntStateOf(existingSubmission?.imageOriginalKb ?: 0)
    }
    var compressedKb by remember(existingSubmission?.id) {
        mutableIntStateOf(existingSubmission?.imageCompressedKb ?: 0)
    }
    var enhanceReadability by remember { mutableStateOf(true) }
    var pendingUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var isCompressing by remember { mutableStateOf(false) }
    var compressError by remember { mutableStateOf<String?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pendingUris = uris
            compressError = null
        }
    }

    LaunchedEffect(pendingUris) {
        if (pendingUris.isEmpty()) return@LaunchedEffect
        isCompressing = true
        compressError = null
        try {
            val remainingSlots = (4 - imagesList.size).coerceAtLeast(1)
            val newImgs = mutableListOf<String>()
            var addedOrig = 0
            var addedComp = 0
            for (uri in pendingUris.take(remainingSlots)) {
                val res = ImageCompressor.compressFromUri(context, uri, enhanceReadability)
                newImgs.add(res.base64)
                addedOrig += res.originalKb
                addedComp += res.compressedKb
            }
            imagesList = (imagesList + newImgs).take(4)
            originalKb += addedOrig
            compressedKb += addedComp
        } catch (e: Exception) {
            compressError = e.message ?: "Failed to compress image"
        } finally {
            pendingUris = emptyList()
            isCompressing = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Submit Homework Answer") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$batchName • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (homeworkText.isNotBlank()) {
                    Text(
                        text = homeworkText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (students.isEmpty()) {
                    Text(
                        text = "No students enrolled in this batch yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (initialStudentId == null && students.size > 1) {
                    ExposedDropdownMenuBox(
                        expanded = studentMenuExpanded,
                        onExpandedChange = { studentMenuExpanded = !studentMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedStudent?.name ?: "Select Your Name",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Student") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentMenuExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = studentMenuExpanded,
                            onDismissRequest = { studentMenuExpanded = false }
                        ) {
                            students.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.name) },
                                    onClick = {
                                        selectedStudent = st
                                        studentMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                } else if (selectedStudent != null) {
                    Text(
                        text = "Submitting as: ${selectedStudent!!.name}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    label = { Text("Answer / Notes") },
                    placeholder = { Text("Type your solution or notes here...") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_answer_text_input")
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Readable Answer Photos (${imagesList.size}/4)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "Auto-compressed & sharpened for clarity",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = enhanceReadability,
                                onCheckedChange = { enhanceReadability = it }
                            )
                        }

                        if (isCompressing) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Compressing without losing handwriting clarity...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        compressError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (imagesList.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                imagesList.forEachIndexed { idx, imgB64 ->
                                    Box(
                                        modifier = Modifier
                                            .width(120.dp)
                                            .height(110.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable {
                                                onPreviewImages(
                                                    "Your Answer Photo",
                                                    "${compressedKb} KB (from ${originalKb} KB)",
                                                    imagesList,
                                                    idx
                                                )
                                            }
                                    ) {
                                        CompressedThumbnailPreview(
                                            imageBase64 = imgB64,
                                            contentDescription = "Answer photo ${idx + 1}",
                                            modifier = Modifier
                                                .width(120.dp)
                                                .height(110.dp)
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.65f),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    imagesList = imagesList.filterIndexed { i, _ -> i != idx }
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove photo",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    multiPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isCompressing && imagesList.size < 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("attach_answer_photo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (imagesList.isEmpty()) "Attach Photos (Up to 4)" else "Add More (${imagesList.size}/4)")
                            }
                            if (imagesList.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        imagesList = emptyList()
                                        compressedKb = 0
                                    },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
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
                    val st = selectedStudent ?: return@Button
                    onSubmit(st.id, answerText, imagesList, originalKb, compressedKb)
                },
                enabled = selectedStudent != null && !isCompressing && (answerText.isNotBlank() || imagesList.isNotEmpty()),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("submit_answer_confirm_button")
            ) {
                Text("Submit Answer")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentHistoryBottomSheet(
    detail: StudentHistoryDetail,
    onDismiss: () -> Unit,
    onShiftMonth: (Int) -> Unit,
    onChangeFeeStatus: (FeeStatus) -> Unit,
    onShareWhatsAppSummary: () -> Unit,
    onShareFeeReminder: () -> Unit,
    onDeleteStudent: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = LocalTutorColors.current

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = detail.student.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${detail.batch?.name ?: "Unassigned"} • ${detail.student.phone.ifBlank { "No phone saved" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close student history")
                }
            }

            // Attendance Summary Strip
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Overall Attendance",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MonoMetricText(
                            text = "${detail.overallPercentage}%",
                            color = MaterialTheme.colorScheme.primary,
                            fontSizeSp = 26
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniCountPill("P", detail.presentCount, ext.presentFg, ext.presentBg)
                        MiniCountPill("L", detail.lateCount, ext.lateFg, ext.lateBg)
                        MiniCountPill("A", detail.absentCount, ext.absentFg, ext.absentBg)
                        MiniCountPill("E", detail.excusedCount, ext.excusedFg, ext.excusedBg)
                    }
                }
            }

            // Personal Monthly Calendar
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onShiftMonth(-1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = detail.month.displayTitle(),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(
                            onClick = { onShiftMonth(1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }

                    // Weekday headers
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val offset = detail.month.firstDayOfWeekOffsetSunday()
                    val daysInMonth = detail.month.daysInMonth()
                    val totalCells = ((offset + daysInMonth + 6) / 7) * 7
                    for (week in 0 until totalCells / 7) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (col in 0 until 7) {
                                val cellIndex = week * 7 + col
                                val dayNum = cellIndex - offset + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Spacer(modifier = Modifier.weight(1f).height(34.dp))
                                } else {
                                    val dateIso = CalendarDate(detail.month.year, detail.month.month, dayNum).toIso()
                                    val status = detail.dayStatusMap[dateIso]
                                    val cancelled = dateIso in detail.cancelledDates
                                    val (bg, fg) = when {
                                        status == AttendanceStatus.PRESENT -> ext.presentBg to ext.presentFg
                                        status == AttendanceStatus.LATE -> ext.lateBg to ext.lateFg
                                        status == AttendanceStatus.ABSENT -> ext.absentBg to ext.absentFg
                                        status == AttendanceStatus.EXCUSED -> ext.excusedBg to ext.excusedFg
                                        cancelled -> ext.absentBg.copy(alpha = 0.4f) to ext.absentFg
                                        else -> Color.Transparent to MaterialTheme.colorScheme.onSurface
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (status != null) FontWeight.Bold else FontWeight.Normal,
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Monthly Fee Tracker Section
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Fee Status (${detail.month.displayTitle()})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (detail.effectiveBillingMode == BillingMode.PER_CLASS) {
                                    "${detail.attendedClassesInMonth} classes × ₹${ExportFormatter.formatCurrency(detail.ratePerClass)} = ₹${ExportFormatter.formatCurrency(detail.currentFeeAmount)}"
                                } else {
                                    "Monthly Fixed: ₹${ExportFormatter.formatCurrency(detail.currentFeeAmount)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FeeStatusBadge(status = detail.currentFeeStatus)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FeeStatus.entries.forEach { fs ->
                            val selected = detail.currentFeeStatus == fs
                            FilterChip(
                                selected = selected,
                                onClick = { onChangeFeeStatus(fs) },
                                label = { Text(fs.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onShareWhatsAppSummary,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Report", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onShareFeeReminder,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Fee Msg", maxLines = 1)
                }
            }

            TextButton(
                onClick = onDeleteStudent,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Remove Student")
            }
        }
    }
}

@Composable
private fun MiniCountPill(label: String, count: Int, fg: Color, bg: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = count.toString(),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            color = fg
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg
        )
    }
}
