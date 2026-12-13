package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.data.local.SubmissionReviewStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTutorColors
import com.example.util.ImageCompressor
import com.example.util.IntentHelper

@Composable
fun CloudAcademyBannerCard(
    academyCode: String?,
    memberCount: Int,
    isBusy: Boolean,
    onSyncNow: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    onOpenSendAlert: (() -> Unit)? = null,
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
                            text = if (academyCode != null) "Real-Time Cloud Sync Active" else "Bindu's Cloud Sync",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (academyCode != null) {
                                "$memberCount student phone(s) joined • Share link below"
                            } else {
                                "Sync classes, attendance & fees to student phones"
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                                Text(
                                    text = IntentHelper.buildAcademyInviteUrl(academyCode),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    Text("Invite")
                                }
                            }
                        }

                        if (onOpenSettings != null || onOpenSendAlert != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (onOpenSettings != null) {
                                    OutlinedButton(
                                        onClick = onOpenSettings,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("academy_settings_button")
                                    ) {
                                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("UPI & Contact", maxLines = 1)
                                    }
                                }
                                if (onOpenSendAlert != null) {
                                    OutlinedButton(
                                        onClick = onOpenSendAlert,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("academy_send_alert_button")
                                    ) {
                                        Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Send Alert", maxLines = 1)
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
fun CloudSubmissionItemCard(
    submission: CloudSubmission,
    onPreviewImages: (title: String, subtitle: String, images: List<String>, initialIndex: Int) -> Unit,
    onReviewSubmission: (
        submissionId: String,
        remark: String,
        reviewStatus: SubmissionReviewStatus,
        clearImage: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    val status = SubmissionReviewStatus.fromString(submission.reviewStatus, submission.checked)
    val images = submission.allAnswerImages()
    var remarkText by remember(submission.id, submission.tutorRemark) {
        mutableStateOf(submission.tutorRemark)
    }

    val (badgeText, badgeFg, badgeBg) = when (status) {
        SubmissionReviewStatus.REVIEWED -> Triple("Reviewed", ext.presentFg, ext.presentBg)
        SubmissionReviewStatus.NEEDS_REVISION -> Triple("Needs Revision", ext.absentFg, ext.absentBg)
        SubmissionReviewStatus.SUBMITTED -> Triple("Submitted", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
    }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (status == SubmissionReviewStatus.REVIEWED) ext.presentBg else ext.subtleSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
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

            if (images.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    images.forEachIndexed { idx, imgB64 ->
                        Box(
                            modifier = Modifier
                                .width(130.dp)
                                .height(96.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable {
                                    onPreviewImages(
                                        "${submission.studentName}'s Cloud Answer",
                                        "${submission.imageCompressedKb} KB (${images.size} photo(s))",
                                        images,
                                        idx
                                    )
                                }
                        ) {
                            CompressedThumbnailPreview(
                                imageBase64 = imgB64,
                                contentDescription = "Cloud answer photo ${idx + 1} by ${submission.studentName}",
                                modifier = Modifier
                                    .width(130.dp)
                                    .height(96.dp)
                            )
                        }
                    }
                }
            } else if (submission.imageCleared) {
                Text(
                    text = "Cloud answer photos cleared after checking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (status != SubmissionReviewStatus.REVIEWED || images.isNotEmpty()) {
                OutlinedTextField(
                    value = remarkText,
                    onValueChange = { remarkText = it },
                    label = { Text("Tutor Feedback / Remark") },
                    placeholder = { Text("Optional feedback...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onReviewSubmission(
                                submission.id,
                                remarkText.ifBlank { "Please revise and re-upload." },
                                SubmissionReviewStatus.NEEDS_REVISION,
                                false
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cloud_needs_revision_${submission.id}")
                    ) {
                        Text("Needs Revision", maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onReviewSubmission(
                                submission.id,
                                remarkText.ifBlank { "Well done!" },
                                SubmissionReviewStatus.REVIEWED,
                                true
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("cloud_check_clear_${submission.id}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (images.isNotEmpty()) "Approve & Clear" else "Approve",
                            maxLines = 1
                        )
                    }
                }
            } else if (submission.tutorRemark.isNotBlank()) {
                Text(
                    text = "Remark: ${submission.tutorRemark}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = ext.presentFg
                )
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
    onPreviewImages: (title: String, subtitle: String, images: List<String>, initialIndex: Int) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (
        answerText: String,
        imagesBase64: List<String>,
        originalKb: Int,
        compressedKb: Int
    ) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
    var answerText by remember(existingSubmission?.id) {
        mutableStateOf(existingSubmission?.answerText ?: "")
    }
    var imagesBase64 by remember(existingSubmission?.id) {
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
            val remainingSlots = (4 - imagesBase64.size).coerceAtLeast(1)
            val urisToProcess = pendingUris.take(remainingSlots)
            val newImages = mutableListOf<String>()
            var addedOrig = 0
            var addedComp = 0
            for (uri in urisToProcess) {
                val res = ImageCompressor.compressFromUri(context, uri, enhanceReadability)
                newImages.add(res.base64)
                addedOrig += res.originalKb
                addedComp += res.compressedKb
            }
            imagesBase64 = (imagesBase64 + newImages).take(4)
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
                                Text("Readable Notebook Photos (${imagesBase64.size}/4)", style = MaterialTheme.typography.labelLarge)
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
                                text = "Compressing pages without losing handwriting clarity...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        compressError?.let { err ->
                            Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        if (imagesBase64.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                imagesBase64.forEachIndexed { idx, imgB64 ->
                                    Box(
                                        modifier = Modifier
                                            .width(120.dp)
                                            .height(110.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable {
                                                onPreviewImages(
                                                    "Your Cloud Answer",
                                                    "${compressedKb} KB (from ${originalKb} KB)",
                                                    imagesBase64,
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
                                                    imagesBase64 = imagesBase64.filterIndexed { i, _ -> i != idx }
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
                                enabled = !isCompressing && imagesBase64.size < 4,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("cloud_attach_answer_photo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (imagesBase64.isEmpty()) "Attach Photos (Up to 4)" else "Add More (${imagesBase64.size}/4)")
                            }
                            if (imagesBase64.isNotEmpty()) {
                                TextButton(
                                    onClick = {
                                        imagesBase64 = emptyList()
                                        compressedKb = 0
                                    },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Clear All")
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(answerText, imagesBase64, originalKb, compressedKb) },
                enabled = !isCompressing && (answerText.isNotBlank() || imagesBase64.isNotEmpty()),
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
