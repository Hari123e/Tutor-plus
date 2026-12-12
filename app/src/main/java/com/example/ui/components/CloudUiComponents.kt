package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudSubmission
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTutorColors
import com.example.util.ImageCompressor

@Composable
fun CloudAcademyBannerCard(
    academyCode: String?,
    memberCount: Int,
    isBusy: Boolean,
    onSyncNow: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (academyCode != null) Icons.Default.CloudDone else Icons.Default.CloudSync,
                        contentDescription = null,
                        tint = if (academyCode != null) ext.presentFg else MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (academyCode != null) "External Cloud Active" else "External Cloud Sync",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (academyCode != null) {
                                "$memberCount student phone(s) joined • Share code below"
                            } else {
                                "Sync homework & schedules to student phones"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSyncNow,
                    enabled = !isBusy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_sync_now_button")
                ) {
                    Text(if (academyCode != null) "Sync Now" else "Enable Cloud")
                }
            }

            if (academyCode != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = ext.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Academy Join Code",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = academyCode,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("cloud_academy_code_text")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onCopyCode(academyCode) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_academy_code_button")
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy")
                            }
                            Button(
                                onClick = { onShareCode(academyCode) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("share_academy_code_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CloudSubmissionItemCard(
    submission: CloudSubmission,
    onPreviewImage: (title: String, subtitle: String, base64: String) -> Unit,
    onCheckAndClear: (submissionId: String, remark: String, clearImage: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (submission.checked) ext.presentBg else ext.subtleSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${submission.studentName} (Cloud)",
                    style = MaterialTheme.typography.labelLarge
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (submission.checked) ext.presentFg.copy(alpha = 0.14f) else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (submission.checked) "Checked" else "New Cloud Answer",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (submission.checked) ext.presentFg else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (submission.answerText.isNotBlank()) {
                Text(
                    text = submission.answerText,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (submission.answerImageBase64.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            onPreviewImage(
                                "${submission.studentName}'s Cloud Answer",
                                "${submission.imageCompressedKb} KB (from ${submission.imageOriginalKb} KB)",
                                submission.answerImageBase64
                            )
                        }
                ) {
                    CompressedThumbnailPreview(
                        imageBase64 = submission.answerImageBase64,
                        contentDescription = "Cloud answer photo by ${submission.studentName}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    )
                }
            } else if (submission.imageCleared) {
                Text(
                    text = "Cloud answer photo cleared after checking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!submission.checked || submission.answerImageBase64.isNotBlank()) {
                OutlinedButton(
                    onClick = { onCheckAndClear(submission.id, "Checked", true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("cloud_check_clear_${submission.id}")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (submission.answerImageBase64.isNotBlank()) {
                            "Check & Clear Cloud Photo"
                        } else {
                            "Mark Cloud Answer Checked"
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun CloudStudentAnswerDialog(
    batchName: String,
    dateLabel: String,
    homeworkText: String,
    studentName: String,
    existingSubmission: CloudSubmission?,
    onPreviewImage: (title: String, subtitle: String, base64: String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        answerText: String,
        imageBase64: String,
        originalKb: Int,
        compressedKb: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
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
        title = { Text("Send Homework Answer to Cloud") },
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
                Text(
                    text = "Submitting as: $studentName",
                    style = MaterialTheme.typography.labelLarge
                )
                OutlinedTextField(
                    value = answerText,
                    onValueChange = { answerText = it },
                    label = { Text("Answer / Notes") },
                    placeholder = { Text("Type your solution or notes here...") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cloud_student_answer_input")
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
                                Text("Readable Notebook Photo", style = MaterialTheme.typography.labelLarge)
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
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        if (imageBase64.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        onPreviewImage(
                                            "Your Cloud Answer Photo",
                                            "${compressedKb} KB (from ${originalKb} KB)",
                                            imageBase64
                                        )
                                    }
                            ) {
                                CompressedThumbnailPreview(
                                    imageBase64 = imageBase64,
                                    contentDescription = "Answer photo preview",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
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
                                    .testTag("cloud_attach_answer_photo_button")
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
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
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
                onClick = { onSubmit(answerText, imageBase64, originalKb, compressedKb) },
                enabled = !isCompressing && (answerText.isNotBlank() || imageBase64.isNotBlank()),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cloud_submit_answer_confirm_button")
            ) {
                Text("Upload Answer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
