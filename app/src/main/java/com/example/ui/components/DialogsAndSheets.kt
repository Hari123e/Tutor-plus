package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
    var feeText by remember {
        mutableStateOf(
            initialBatch?.defaultMonthlyFee?.takeIf { it > 0 }?.toInt()?.toString() ?: "1500"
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
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Default Monthly Fee") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                    onSave(name, subject, selectedDays, timeSlot, meetingLink, fee, colorIndex)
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
    onSave: (String) -> Unit
) {
    var link by remember { mutableStateOf(batch.meetingLink) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Live Class Link") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(link) },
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
    onSave: (batchId: Long, name: String, phone: String, monthlyFee: Double) -> Unit
) {
    val initialBatch = batches.firstOrNull {
        it.id == (initialStudent?.batchId ?: defaultBatchId)
    } ?: batches.firstOrNull()

    var selectedBatch by remember { mutableStateOf(initialBatch) }
    var batchDropdownExpanded by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf(initialStudent?.name ?: "") }
    var phone by remember { mutableStateOf(initialStudent?.phone ?: "") }
    var feeText by remember {
        mutableStateOf(
            (initialStudent?.monthlyFee ?: initialBatch?.defaultMonthlyFee ?: 1500.0)
                .takeIf { it > 0 }?.toInt()?.toString() ?: "1500"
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
                                    if (initialStudent == null && batch.defaultMonthlyFee > 0) {
                                        feeText = batch.defaultMonthlyFee.toInt().toString()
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

                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Monthly Fee") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bId = selectedBatch?.id ?: return@Button
                    onSave(bId, name, phone, feeText.toDoubleOrNull() ?: 0.0)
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
    initialImageBase64: String = "",
    initialOriginalKb: Int = 0,
    initialCompressedKb: Int = 0,
    initialImageCleared: Boolean = false,
    onPreviewImage: (title: String, subtitle: String, base64: String) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit,
    onSave: (
        topic: String,
        homework: String,
        status: HomeworkStatus,
        imageBase64: String,
        originalKb: Int,
        compressedKb: Int,
        imageCleared: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
    var topic by remember { mutableStateOf(initialTopic) }
    var homework by remember { mutableStateOf(initialHomework) }
    var hwStatus by remember { mutableStateOf(initialHomeworkStatus) }
    var imageBase64 by remember { mutableStateOf(initialImageBase64) }
    var originalKb by remember { mutableIntStateOf(initialOriginalKb) }
    var compressedKb by remember { mutableIntStateOf(initialCompressedKb) }
    var imageCleared by remember { mutableStateOf(initialImageCleared) }
    var enhanceReadability by remember { mutableStateOf(true) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var isCompressing by remember { mutableStateOf(false) }
    var compressError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            compressError = null
        }
    }

    LaunchedEffect(selectedUri, enhanceReadability) {
        val uri = selectedUri ?: return@LaunchedEffect
        isCompressing = true
        compressError = null
        try {
            val result = ImageCompressor.compressFromUri(context, uri, enhanceReadability)
            imageBase64 = result.base64
            originalKb = result.originalKb
            compressedKb = result.compressedKb
            imageCleared = false
            if (hwStatus == HomeworkStatus.NONE) {
                hwStatus = HomeworkStatus.ASSIGNED
            }
        } catch (e: Exception) {
            compressError = e.message ?: "Failed to compress image"
        } finally {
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

                // Readable Auto-Compressed Photo Attachment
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
                                        text = "Enhance Text Readability",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "Auto-compresses & sharpens notes",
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
                                text = "Compressing photo while preserving text clarity...",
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

                        if (imageBase64.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        onPreviewImage(
                                            "Homework Worksheet",
                                            "$batchName • ${compressedKb} KB (from ${originalKb} KB)",
                                            imageBase64
                                        )
                                    }
                            ) {
                                CompressedThumbnailPreview(
                                    imageBase64 = imageBase64,
                                    contentDescription = "Homework worksheet preview",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ZoomIn,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${originalKb} KB → ${compressedKb} KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        } else if (imageCleared) {
                            Text(
                                text = "Previous worksheet photo was cleared after completion.",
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
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isCompressing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("attach_homework_photo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (imageBase64.isBlank()) "Attach Photo" else "Replace")
                            }
                            if (imageBase64.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        selectedUri = null
                                        imageBase64 = ""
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

                if (hwStatus == HomeworkStatus.COMPLETED && imageBase64.isNotBlank()) {
                    Text(
                        text = "Note: Saving as Completed automatically clears the attached photo to keep storage light.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(topic, homework, hwStatus, imageBase64, originalKb, compressedKb, imageCleared)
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
    onPreviewImage: (title: String, subtitle: String, base64: String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        studentId: Long,
        answerText: String,
        imageBase64: String,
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
    var imageBase64 by remember(existingSubmission?.id) {
        mutableStateOf(existingSubmission?.answerImageBase64 ?: "")
    }
    var originalKb by remember(existingSubmission?.id) {
        mutableIntStateOf(existingSubmission?.imageOriginalKb ?: 0)
    }
    var compressedKb by remember(existingSubmission?.id) {
        mutableIntStateOf(existingSubmission?.imageCompressedKb ?: 0)
    }
    var enhanceReadability by remember { mutableStateOf(true) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var isCompressing by remember { mutableStateOf(false) }
    var compressError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            compressError = null
        }
    }

    LaunchedEffect(selectedUri, enhanceReadability) {
        val uri = selectedUri ?: return@LaunchedEffect
        isCompressing = true
        compressError = null
        try {
            val result = ImageCompressor.compressFromUri(context, uri, enhanceReadability)
            imageBase64 = result.base64
            originalKb = result.originalKb
            compressedKb = result.compressedKb
        } catch (e: Exception) {
            compressError = e.message ?: "Failed to compress image"
        } finally {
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
                                    text = "Readable Notebook Photo",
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

                        if (imageBase64.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        onPreviewImage(
                                            "Your Answer Photo",
                                            "${compressedKb} KB (compressed from ${originalKb} KB)",
                                            imageBase64
                                        )
                                    }
                            ) {
                                CompressedThumbnailPreview(
                                    imageBase64 = imageBase64,
                                    contentDescription = "Answer photo preview",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "${originalKb} KB → ${compressedKb} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isCompressing,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("attach_answer_photo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (imageBase64.isBlank()) "Attach Answer Photo" else "Replace")
                            }
                            if (imageBase64.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        selectedUri = null
                                        imageBase64 = ""
                                        compressedKb = 0
                                    },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Remove")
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
                    onSubmit(st.id, answerText, imageBase64, originalKb, compressedKb)
                },
                enabled = selectedStudent != null && !isCompressing && (answerText.isNotBlank() || imageBase64.isNotBlank()),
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
                                text = "Monthly Fee: ${ExportFormatter.formatCurrency(detail.currentFeeAmount)}",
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
