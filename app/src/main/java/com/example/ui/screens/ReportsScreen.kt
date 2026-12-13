package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RestorePage
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudEnrollment
import com.example.data.cloud.CloudSyncRepository
import com.example.data.local.BatchEntity
import com.example.data.local.HomeworkStatus
import com.example.data.local.SessionLogEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SubmissionReviewStatus
import com.example.ui.components.CloudAcademyBannerCard
import com.example.ui.components.CloudSubmissionItemCard
import com.example.ui.components.CompressedThumbnailPreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTutorColors
import com.example.util.CalendarDate
import com.example.util.ExportFormatter
import com.example.util.YearMonthKey
import com.example.viewmodel.TuitionUiState

private enum class ReportScope(val label: String) {
    BATCH("By Batch"),
    STUDENT("By Student")
}

@Composable
fun ReportsScreen(
    uiState: TuitionUiState,
    onSaveBatchCsv: (BatchEntity, YearMonthKey) -> Unit,
    onShareBatchCsv: (BatchEntity, YearMonthKey) -> Unit,
    onShareBatchWhatsApp: (BatchEntity, YearMonthKey) -> Unit,
    onSaveStudentCsv: (StudentEntity, YearMonthKey) -> Unit,
    onShareStudentCsv: (StudentEntity, YearMonthKey) -> Unit,
    onShareStudentWhatsApp: (StudentEntity, YearMonthKey) -> Unit,
    onExportJsonBackup: () -> Unit,
    onRestoreJsonBackup: () -> Unit,
    onLoadSampleData: () -> Unit,
    onAddOrEditLog: (BatchEntity, CalendarDate, SessionLogEntity?) -> Unit,
    onDeleteLog: (SessionLogEntity) -> Unit,
    onClearLogImage: (Long) -> Unit,
    onCheckSubmission: (
        submissionId: Long,
        tutorRemark: String,
        clearImageNow: Boolean,
        reviewStatus: SubmissionReviewStatus
    ) -> Unit,
    onCheckCloudSubmission: (
        submissionId: String,
        tutorRemark: String,
        reviewStatus: SubmissionReviewStatus,
        clearImageNow: Boolean
    ) -> Unit = { _, _, _, _ -> },
    onLinkCloudEnrollment: (CloudEnrollment, StudentEntity) -> Unit = { _, _ -> },
    onSyncCloudNow: () -> Unit = {},
    onCopyAcademyCode: (String) -> Unit = {},
    onShareAcademyCode: (String) -> Unit = {},
    onOpenAcademySettings: () -> Unit = {},
    onOpenSendAlert: () -> Unit = {},
    onClearAllCheckedStorage: () -> Unit,
    onPreviewImages: (title: String, subtitle: String, images: List<String>, initialIndex: Int) -> Unit,
    onOpenChangeCredentials: () -> Unit,
    onLockTutorSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    var reportMonth by remember { mutableStateOf(YearMonthKey.current()) }
    var scope by remember { mutableStateOf(ReportScope.BATCH) }
    var selectedBatchId by remember(uiState.batches) {
        mutableStateOf(uiState.batches.firstOrNull()?.id)
    }
    var selectedStudentId by remember(uiState.students) {
        mutableStateOf(uiState.students.firstOrNull()?.id)
    }
    var logBatchFilterId by remember { mutableStateOf<Long?>(null) }

    val selectedBatch = uiState.batches.firstOrNull { it.id == selectedBatchId } ?: uiState.batches.firstOrNull()
    val selectedStudent = uiState.students.firstOrNull { it.id == selectedStudentId } ?: uiState.students.firstOrNull()

    val previewText = when (scope) {
        ReportScope.BATCH -> selectedBatch?.let { batch ->
            ExportFormatter.buildBatchWhatsAppSummary(
                batch = batch,
                month = reportMonth,
                students = uiState.students.filter { it.batchId == batch.id && it.isActive },
                attendanceRecords = uiState.attendanceRecords,
                sessionLogs = uiState.sessionLogs
            )
        } ?: "Create a batch to generate monthly reports."
        ReportScope.STUDENT -> selectedStudent?.let { student ->
            val batch = uiState.batches.firstOrNull { it.id == student.batchId }
            ExportFormatter.buildStudentWhatsAppSummary(
                student = student,
                batch = batch,
                month = reportMonth,
                attendanceRecords = uiState.attendanceRecords
            )
        } ?: "Add students to generate individual reports."
    }

    val filteredLogs = uiState.sessionLogs
        .filter { !it.isCancelled && (it.topicTaught.isNotBlank() || it.homeworkAssigned.isNotBlank() || it.allHomeworkImages().isNotEmpty()) }
        .filter { logBatchFilterId == null || it.batchId == logBatchFilterId }
    val batchById = uiState.batches.associateBy { it.id }
    val studentById = uiState.students.associateBy { it.id }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            CloudAcademyBannerCard(
                academyCode = uiState.cloudAcademyCode,
                memberCount = uiState.cloudMemberCount,
                isBusy = uiState.isCloudBusy,
                onSyncNow = onSyncCloudNow,
                onCopyCode = onCopyAcademyCode,
                onShareCode = onShareAcademyCode,
                onOpenSettings = onOpenAcademySettings,
                onOpenSendAlert = onOpenSendAlert
            )
        }

        if (uiState.cloudEnrollments.any { it.linkedStudentId.isBlank() } && uiState.students.any { it.isActive }) {
            item {
                val unlinked = uiState.cloudEnrollments.filter { it.linkedStudentId.isBlank() }
                val activeStudents = uiState.students.filter { it.isActive }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Link Joined Student Phones (${unlinked.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap a student name to sync their attendance record to their phone:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        unlinked.forEach { enroll ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Phone joined as \"${enroll.studentName}\"",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    activeStudents.forEach { st ->
                                        OutlinedButton(
                                            onClick = { onLinkCloudEnrollment(enroll, st) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Link to ${st.name}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 1: Monthly Attendance Reports & Export
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Monthly Attendance Export",
                        style = MaterialTheme.typography.titleLarge
                    )

                    // Month Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { reportMonth = reportMonth.plusMonths(-1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = reportMonth.displayTitle(),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(
                            onClick = { reportMonth = reportMonth.plusMonths(1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }

                    // Scope Toggle
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportScope.entries.forEach { s ->
                            FilterChip(
                                selected = scope == s,
                                onClick = { scope = s },
                                label = { Text(s.label) },
                                modifier = Modifier.testTag("report_scope_${s.name.lowercase()}")
                            )
                        }
                    }

                    // Target Selector Chips
                    if (scope == ReportScope.BATCH && uiState.batches.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.batches.forEach { b ->
                                FilterChip(
                                    selected = selectedBatch?.id == b.id,
                                    onClick = { selectedBatchId = b.id },
                                    label = { Text(b.name) }
                                )
                            }
                        }
                    } else if (scope == ReportScope.STUDENT && uiState.students.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.students.forEach { st ->
                                FilterChip(
                                    selected = selectedStudent?.id == st.id,
                                    onClick = { selectedStudentId = st.id },
                                    label = { Text(st.name) }
                                )
                            }
                        }
                    }

                    // WhatsApp Text Report Preview
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = ext.subtleSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = previewText,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    val canExport = (scope == ReportScope.BATCH && selectedBatch != null) ||
                        (scope == ReportScope.STUDENT && selectedStudent != null)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (scope == ReportScope.BATCH && selectedBatch != null) {
                                    onSaveBatchCsv(selectedBatch, reportMonth)
                                } else if (scope == ReportScope.STUDENT && selectedStudent != null) {
                                    onSaveStudentCsv(selectedStudent, reportMonth)
                                }
                            },
                            enabled = canExport,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_csv_save_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Save CSV", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                if (scope == ReportScope.BATCH && selectedBatch != null) {
                                    onShareBatchCsv(selectedBatch, reportMonth)
                                } else if (scope == ReportScope.STUDENT && selectedStudent != null) {
                                    onShareStudentCsv(selectedStudent, reportMonth)
                                }
                            },
                            enabled = canExport,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_csv_share_button"),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Share CSV", maxLines = 1)
                        }
                    }

                    Button(
                        onClick = {
                            if (scope == ReportScope.BATCH && selectedBatch != null) {
                                onShareBatchWhatsApp(selectedBatch, reportMonth)
                            } else if (scope == ReportScope.STUDENT && selectedStudent != null) {
                                onShareStudentWhatsApp(selectedStudent, reportMonth)
                            }
                        },
                        enabled = canExport,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.whatsappFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("export_whatsapp_report_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Formatted Report on WhatsApp")
                    }
                }
            }
        }

        // Section 2: Offline JSON Backup & Restore
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Offline Backup & Restore",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "All tuition data is stored locally on your device. Export a JSON backup anytime or restore from a saved file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onExportJsonBackup,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_export_json_button")
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Backup JSON", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onRestoreJsonBackup,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("backup_restore_json_button")
                        ) {
                            Icon(Icons.Default.RestorePage, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore JSON", maxLines = 1)
                        }
                    }

                    if (uiState.batches.isEmpty()) {
                        TextButton(
                            onClick = onLoadSampleData,
                            modifier = Modifier
                                .align(Alignment.End)
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Load Sample Tuition Data")
                        }
                    }
                }
            }
        }

        // Section 2b: Homework Image Storage & Cleanup
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Homework Storage & Cleanup",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Photos are auto-compressed for readability (${uiState.homeworkStorageUsedKb} KB used). Clear images once homework is checked to keep storage minimal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onClearAllCheckedStorage,
                        enabled = uiState.clearableCheckedKb > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("clear_checked_storage_button")
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.clearableCheckedKb > 0) {
                                "Clear Checked Homework Images (${uiState.clearableCheckedKb} KB)"
                            } else {
                                "No Checked Images to Clear"
                            }
                        )
                    }
                }
            }
        }

        // Section 2c: Tutor Account & Security
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tutor Account & Security",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Signed in as Tutor ID: ${uiState.configuredTutorId ?: "Not set"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenChangeCredentials,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("change_tutor_credentials_button")
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Update ID / Pass", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onLockTutorSession,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lock_tutor_session_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lock Tutor", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Section 3: Homework & Topic Log History
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Homework & Topic Log",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Daily lessons and assignments across batches",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (uiState.batches.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            val targetBatch = (logBatchFilterId?.let { id ->
                                uiState.batches.firstOrNull { it.id == id }
                            }) ?: uiState.batches.first()
                            onAddOrEditLog(targetBatch, CalendarDate.today(), null)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_topic_log_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Log Topic")
                    }
                }
            }
        }

        if (uiState.batches.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = logBatchFilterId == null,
                        onClick = { logBatchFilterId = null },
                        label = { Text("All Batches") }
                    )
                    uiState.batches.forEach { b ->
                        FilterChip(
                            selected = logBatchFilterId == b.id,
                            onClick = { logBatchFilterId = b.id },
                            label = { Text(b.name) }
                        )
                    }
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.MenuBook,
                    title = "No Topics or Homework Logged",
                    subtitle = "Record what you taught each session and track homework progress for students."
                )
            }
        } else {
            items(
                items = filteredLogs,
                key = { "topic_log_${it.id}" }
            ) { log ->
                val batch = batchById[log.batchId]
                val hwStatus = HomeworkStatus.fromString(log.homeworkStatus)
                val hwColors = when (hwStatus) {
                    HomeworkStatus.COMPLETED -> ext.presentFg to ext.presentBg
                    HomeworkStatus.IN_REVIEW -> ext.lateFg to ext.lateBg
                    HomeworkStatus.ASSIGNED -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
                    HomeworkStatus.NONE -> MaterialTheme.colorScheme.onSurfaceVariant to ext.subtleSurface
                }

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = batch?.name ?: "Batch",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = CalendarDate.fromIso(log.dateIso)?.displayFull() ?: log.dateIso,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = hwColors.second
                            ) {
                                Text(
                                    text = hwStatus.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = hwColors.first,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (log.topicTaught.isNotBlank()) {
                            Text(
                                text = "Topic: ${log.topicTaught}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (log.homeworkAssigned.isNotBlank()) {
                            Text(
                                text = "Homework: ${log.homeworkAssigned}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val logImages = log.allHomeworkImages()
                        if (logImages.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                logImages.forEachIndexed { idx, imgB64 ->
                                    Box(
                                        modifier = Modifier
                                            .width(if (logImages.size == 1) 240.dp else 150.dp)
                                            .height(120.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable {
                                                onPreviewImages(
                                                    "Homework Worksheet",
                                                    "${batch?.name ?: "Batch"} • ${log.homeworkImageCompressedKb} KB (${logImages.size} page(s))",
                                                    logImages,
                                                    idx
                                                )
                                            }
                                    ) {
                                        CompressedThumbnailPreview(
                                            imageBase64 = imgB64,
                                            contentDescription = "Homework worksheet page ${idx + 1}",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(120.dp)
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.65f),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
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
                                                    text = if (logImages.size > 1) "${idx + 1}/${logImages.size}" else "${log.homeworkImageCompressedKb} KB • Zoom",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (log.homeworkImageCleared) {
                            Text(
                                text = "Worksheet photos cleared.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Student Submissions for this session log (local + Cloud from student phones)
                        val submissions = uiState.homeworkSubmissions.filter { it.sessionLogId == log.id }
                        val cloudLogId = CloudSyncRepository.sessionLogDocId(log.batchId, log.dateIso)
                        val cloudSubs = uiState.cloudSubmissions.filter { it.sessionLogId == cloudLogId }
                        if (submissions.isNotEmpty() || cloudSubs.isNotEmpty()) {
                            Text(
                                text = "Student Answers (${submissions.size + cloudSubs.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            cloudSubs.forEach { cloudSub ->
                                CloudSubmissionItemCard(
                                    submission = cloudSub,
                                    onPreviewImages = onPreviewImages,
                                    onReviewSubmission = onCheckCloudSubmission
                                )
                            }
                            submissions.forEach { sub ->
                                val stName = studentById[sub.studentId]?.name ?: "Student"
                                val revStatus = SubmissionReviewStatus.fromString(sub.reviewStatus, sub.isChecked)
                                val ansImages = sub.allAnswerImages()
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (revStatus == SubmissionReviewStatus.REVIEWED) ext.presentBg else ext.subtleSurface,
                                    modifier = Modifier.fillMaxWidth()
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
                                                text = stName,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = when (revStatus) {
                                                    SubmissionReviewStatus.REVIEWED -> ext.presentFg.copy(alpha = 0.14f)
                                                    SubmissionReviewStatus.NEEDS_REVISION -> ext.absentBg
                                                    SubmissionReviewStatus.SUBMITTED -> MaterialTheme.colorScheme.primaryContainer
                                                }
                                            ) {
                                                Text(
                                                    text = revStatus.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = when (revStatus) {
                                                        SubmissionReviewStatus.REVIEWED -> ext.presentFg
                                                        SubmissionReviewStatus.NEEDS_REVISION -> ext.absentFg
                                                        SubmissionReviewStatus.SUBMITTED -> MaterialTheme.colorScheme.primary
                                                    },
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        if (sub.answerText.isNotBlank()) {
                                            Text(
                                                text = sub.answerText,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        if (ansImages.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                ansImages.forEachIndexed { idx, imgB64 ->
                                                    Box(
                                                        modifier = Modifier
                                                            .width(130.dp)
                                                            .height(96.dp)
                                                            .clip(MaterialTheme.shapes.small)
                                                            .clickable {
                                                                onPreviewImages(
                                                                    "$stName's Answer",
                                                                    "${sub.imageCompressedKb} KB (${ansImages.size} photo(s))",
                                                                    ansImages,
                                                                    idx
                                                                )
                                                            }
                                                    ) {
                                                        CompressedThumbnailPreview(
                                                            imageBase64 = imgB64,
                                                            contentDescription = "Answer photo ${idx + 1} by $stName",
                                                            modifier = Modifier
                                                                .width(130.dp)
                                                                .height(96.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        } else if (sub.imageCleared) {
                                            Text(
                                                text = "Answer photos cleared after checking.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (revStatus != SubmissionReviewStatus.REVIEWED || ansImages.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = {
                                                        onCheckSubmission(sub.id, "Please revise", false, SubmissionReviewStatus.NEEDS_REVISION)
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                ) {
                                                    Text("Needs Revision", maxLines = 1)
                                                }
                                                Button(
                                                    onClick = {
                                                        onCheckSubmission(sub.id, "Checked", true, SubmissionReviewStatus.REVIEWED)
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .testTag("check_and_clear_sub_${sub.id}")
                                                ) {
                                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = if (ansImages.isNotEmpty()) "Approve & Clear" else "Approve",
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (logImages.isNotEmpty()) {
                                TextButton(
                                    onClick = { onClearLogImage(log.id) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Clear Photos")
                                }
                            }
                            if (batch != null) {
                                IconButton(
                                    onClick = {
                                        val d = CalendarDate.fromIso(log.dateIso) ?: CalendarDate.today()
                                        onAddOrEditLog(batch, d, log)
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit topic log")
                                }
                            }
                            IconButton(
                                onClick = { onDeleteLog(log) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Delete topic log",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
