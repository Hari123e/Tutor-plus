package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudBatch
import com.example.data.cloud.CloudClassroomState
import com.example.data.cloud.CloudSessionLog
import com.example.data.cloud.CloudSubmission
import com.example.data.local.AttendanceStatus
import com.example.data.local.BatchEntity
import com.example.data.local.HomeworkStatus
import com.example.data.local.HomeworkSubmissionEntity
import com.example.data.local.SessionLogEntity
import com.example.ui.components.CompressedThumbnailPreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MonoMetricText
import com.example.ui.components.batchAccentColor
import com.example.ui.theme.LocalTutorColors
import com.example.util.CalendarDate
import com.example.util.DayOfWeekHelper
import com.example.viewmodel.TuitionUiState

@Composable
fun StudentPortalScreen(
    uiState: TuitionUiState,
    onJoinCloudAcademy: (academyCode: String, studentName: String) -> Unit,
    onLeaveCloudAcademy: () -> Unit,
    onOpenCloudAnswerDialog: (CloudSessionLog, CloudSubmission?) -> Unit,
    onLoginWithName: (String) -> Unit,
    onSelectMatchedStudent: (Long) -> Unit,
    onLogoutStudent: () -> Unit,
    onJoinLiveClass: (BatchEntity) -> Unit,
    onCopyMeetingLink: (BatchEntity) -> Unit,
    onOpenAnswerDialog: (SessionLogEntity, HomeworkSubmissionEntity?) -> Unit,
    onPreviewImage: (title: String, subtitle: String, base64: String) -> Unit,
    onSwitchToTutor: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Priority 1: Cloud Classroom Mode when student joined Tutor's Academy across phones
    val joinedCloud = uiState.joinedCloudState
    if (joinedCloud?.joinedAcademy != null) {
        CloudStudentPortalView(
            cloudState = joinedCloud,
            studentName = uiState.cloudStudentName.ifBlank {
                joinedCloud.cloudStudents.firstOrNull()?.name ?: "Student"
            },
            onLeaveAcademy = onLeaveCloudAcademy,
            onJoinLiveClass = { cloudBatch ->
                onJoinLiveClass(cloudBatch.toBatchEntity())
            },
            onCopyMeetingLink = { cloudBatch ->
                onCopyMeetingLink(cloudBatch.toBatchEntity())
            },
            onOpenCloudAnswerDialog = onOpenCloudAnswerDialog,
            onPreviewImage = onPreviewImage,
            modifier = modifier
        )
        return
    }

    val ext = LocalTutorColors.current
    val activeStudents = uiState.students.filter { it.isActive }
    val loggedInStudent = activeStudents.firstOrNull { it.id == uiState.loggedInStudentId }

    // Priority 2: Student Portal Entry (Cloud Academy Join + optional Local Name Sign-In)
    if (loggedInStudent == null) {
        var academyCodeInput by remember { mutableStateOf("") }
        var cloudNameInput by remember { mutableStateOf(uiState.cloudStudentName) }
        var studentNameInput by remember { mutableStateOf("") }
        val batchById = uiState.batches.associateBy { it.id }

        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cloud Join Card (Primary cross-phone student workflow)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = "Join Cloud Academy",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Enter the Academy Code shared by your tutor to view live classes, homework worksheets, and send answers from your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = academyCodeInput,
                        onValueChange = { academyCodeInput = it.uppercase() },
                        label = { Text("Academy Code") },
                        placeholder = { Text("e.g. BND1A2B3") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_academy_code_input")
                    )

                    OutlinedTextField(
                        value = cloudNameInput,
                        onValueChange = { cloudNameInput = it },
                        label = { Text("Your Full Name") },
                        placeholder = { Text("e.g. Aarav Sharma") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = { onJoinCloudAcademy(academyCodeInput, cloudNameInput) }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_cloud_name_input")
                    )

                    if (!uiState.cloudJoinError.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ext.absentBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.cloudJoinError,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.absentFg,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onJoinCloudAcademy(academyCodeInput, cloudNameInput) },
                        enabled = !uiState.isCloudBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("student_join_cloud_button")
                    ) {
                        if (uiState.isCloudBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Connecting to Academy...")
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Join Academy & Sync")
                        }
                    }
                }
            }

            // Optional Local-Device Lookup (only shown when local Room students exist on the same phone)
            if (activeStudents.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Column {
                                Text("Or Sign In Locally on This Device", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Look up an enrolled student saved directly on this phone.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = studentNameInput,
                            onValueChange = { studentNameInput = it },
                            label = { Text("Student Name") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onLoginWithName(studentNameInput) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("student_login_name_input")
                        )

                        if (!uiState.studentLoginError.isNullOrBlank()) {
                            Text(
                                text = uiState.studentLoginError,
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.absentFg
                            )
                        }

                        OutlinedButton(
                            onClick = { onLoginWithName(studentNameInput) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("student_login_submit_button")
                        ) {
                            Text("Open Local Profile")
                        }

                        if (uiState.studentLoginMatches.size > 1) {
                            uiState.studentLoginMatches.forEach { matched ->
                                val batchName = batchById[matched.batchId]?.name ?: "Batch"
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = ext.subtleSurface,
                                    border = BorderStroke(1.dp, ext.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectMatchedStudent(matched.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(matched.name, style = MaterialTheme.typography.titleSmall)
                                        Text(batchName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                TextButton(
                    onClick = onSwitchToTutor,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Are you the tutor? Switch to Tutor Admin")
                }
            }
        }
        return
    }

    // Priority 3: Signed-in Local Student Portal View
    val studentBatch = uiState.batches.firstOrNull { it.id == loggedInStudent.batchId }
    val today = CalendarDate.today()
    val todayIso = today.toIso()
    val todayCode = today.dayOfWeekCode()

    val portalBatches = if (studentBatch != null && studentBatch.isActive) {
        listOf(studentBatch)
    } else {
        emptyList()
    }

    val homeworkLogs = uiState.sessionLogs
        .filter { log ->
            !log.isCancelled &&
                (log.topicTaught.isNotBlank() || log.homeworkAssigned.isNotBlank() || log.homeworkImageBase64.isNotBlank()) &&
                (studentBatch == null || log.batchId == studentBatch.id)
        }
        .take(15)

    val studentAttendance = uiState.attendanceRecords
        .filter { it.studentId == loggedInStudent.id }
        .sortedByDescending { it.dateIso }

    val attendedCount = studentAttendance.count {
        val st = AttendanceStatus.fromString(it.status)
        st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE || st == AttendanceStatus.EXCUSED
    }
    val studentPct = if (studentAttendance.isNotEmpty()) {
        (attendedCount * 100) / studentAttendance.size
    } else 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Welcome, ${loggedInStudent.name}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = studentBatch?.let { "${it.name} • ${it.subject}" } ?: "Enrolled Student",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onLogoutStudent,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("student_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign out student",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        item {
            Text(text = "My Live Class & Schedule", style = MaterialTheme.typography.titleLarge)
        }

        if (portalBatches.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "No Active Batch Found",
                    subtitle = "Your batch is currently inactive or not yet assigned. Ask your tutor for an update."
                )
            }
        } else {
            items(items = portalBatches, key = { "portal_batch_${it.id}" }) { batch ->
                val isScheduledToday = todayCode in DayOfWeekHelper.parseCsv(batch.daysCsv)
                val todayLog = uiState.sessionLogs.firstOrNull { it.batchId == batch.id && it.dateIso == todayIso }
                val isCancelledToday = todayLog?.isCancelled == true
                val latestTopic = todayLog?.topicTaught?.takeIf { it.isNotBlank() }
                    ?: uiState.sessionLogs.firstOrNull { it.batchId == batch.id && it.topicTaught.isNotBlank() }?.topicTaught
                val accent = batchAccentColor(batch.colorIndex)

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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent)
                                )
                                Column {
                                    Text(text = batch.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${batch.subject} • ${batch.timeSlot}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            val (statusLabel, fg, bg) = when {
                                isCancelledToday -> Triple("Cancelled Today", ext.absentFg, ext.absentBg)
                                isScheduledToday -> Triple("Today", ext.presentFg, ext.presentBg)
                                else -> Triple(DayOfWeekHelper.formatReadable(batch.daysCsv), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            }
                            Surface(shape = RoundedCornerShape(50), color = bg) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (!latestTopic.isNullOrBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = ext.subtleSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Topic: $latestTopic",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (!isCancelledToday) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onJoinLiveClass(batch) },
                                    enabled = batch.meetingLink.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("student_join_class_${batch.id}")
                                ) {
                                    Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (batch.meetingLink.isNotBlank()) "Join Live Class" else "Link Not Posted",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onCopyMeetingLink(batch) },
                                    enabled = batch.meetingLink.isNotBlank(),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("student_copy_link_${batch.id}")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy meeting link", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(text = "My Attendance Record", style = MaterialTheme.typography.titleLarge)
        }
        item {
            AttendanceSummaryCard(
                studentName = loggedInStudent.name,
                attendedCount = attendedCount,
                totalCount = studentAttendance.size,
                pct = studentPct,
                records = studentAttendance.take(8).map { it.dateIso to AttendanceStatus.fromString(it.status) },
                emptyNote = "No attendance records recorded yet."
            )
        }

        item {
            Text(text = "Homework & Answer Submissions", style = MaterialTheme.typography.titleLarge)
        }

        if (homeworkLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Assignment,
                    title = "No Homework Posted",
                    subtitle = "Topics, worksheet photos, and homework assignments logged by your tutor will appear here."
                )
            }
        } else {
            items(items = homeworkLogs, key = { "portal_hw_${it.id}" }) { log ->
                val hwStatus = HomeworkStatus.fromString(log.homeworkStatus)
                val mySubmission = uiState.homeworkSubmissions.firstOrNull {
                    it.sessionLogId == log.id && it.studentId == loggedInStudent.id
                }
                HomeworkPortalCard(
                    dateIso = log.dateIso,
                    batchName = studentBatch?.name ?: "Class",
                    topicTaught = log.topicTaught,
                    homeworkAssigned = log.homeworkAssigned,
                    hwStatus = hwStatus,
                    homeworkImageBase64 = log.homeworkImageBase64,
                    homeworkImageCompressedKb = log.homeworkImageCompressedKb,
                    homeworkImageCleared = log.homeworkImageCleared,
                    submissionChecked = mySubmission?.isChecked == true,
                    submissionText = mySubmission?.answerText ?: "",
                    submissionRemark = mySubmission?.tutorRemark ?: "",
                    submissionImageBase64 = mySubmission?.answerImageBase64 ?: "",
                    submissionImageCompressedKb = mySubmission?.imageCompressedKb ?: 0,
                    submissionImageCleared = mySubmission?.imageCleared == true,
                    hasSubmission = mySubmission != null,
                    submitTag = "submit_answer_button_${log.id}",
                    onPreviewImage = onPreviewImage,
                    onSendAnswer = { onOpenAnswerDialog(log, mySubmission) }
                )
            }
        }
    }
}

@Composable
private fun CloudStudentPortalView(
    cloudState: CloudClassroomState,
    studentName: String,
    onLeaveAcademy: () -> Unit,
    onJoinLiveClass: (CloudBatch) -> Unit,
    onCopyMeetingLink: (CloudBatch) -> Unit,
    onOpenCloudAnswerDialog: (CloudSessionLog, CloudSubmission?) -> Unit,
    onPreviewImage: (title: String, subtitle: String, base64: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    val academy = cloudState.joinedAcademy ?: return
    val batchById = cloudState.cloudBatches.associateBy { it.id }
    val today = CalendarDate.today()
    val todayIso = today.toIso()
    val todayCode = today.dayOfWeekCode()

    val cloudLogs = cloudState.cloudSessionLogs
        .filter { !it.cancelled && (it.topicTaught.isNotBlank() || it.homeworkAssigned.isNotBlank() || it.homeworkImageBase64.isNotBlank()) }
        .take(25)

    val attendedCount = cloudState.cloudAttendance.count {
        val st = AttendanceStatus.fromString(it.status)
        st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE || st == AttendanceStatus.EXCUSED
    }
    val attendancePct = if (cloudState.cloudAttendance.isNotEmpty()) {
        (attendedCount * 100) / cloudState.cloudAttendance.size
    } else 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${academy.academyName} (${academy.id})",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Cloud Synced • $studentName",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.presentFg,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    OutlinedButton(
                        onClick = onLeaveAcademy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("student_leave_cloud_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Leave")
                    }
                }
            }
        }

        item {
            Text(text = "Live Classes & Batches", style = MaterialTheme.typography.titleLarge)
        }

        if (cloudState.cloudBatches.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "Waiting for Batches",
                    subtitle = "Batches and live Meet/Zoom links created on your tutor's phone will appear here automatically."
                )
            }
        } else {
            items(items = cloudState.cloudBatches, key = { "cloud_batch_${it.id}" }) { batch ->
                val isScheduledToday = todayCode in DayOfWeekHelper.parseCsv(batch.daysCsv)
                val todayLog = cloudState.cloudSessionLogs.firstOrNull { it.batchId == batch.id && it.dateIso == todayIso }
                val isCancelledToday = todayLog?.cancelled == true
                val accent = batchAccentColor(batch.colorIndex)

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.cardBorder),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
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
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent)
                                )
                                Column {
                                    Text(batch.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${batch.subject} • ${batch.timeSlot}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val (statusLabel, fg, bg) = when {
                                isCancelledToday -> Triple("Cancelled Today", ext.absentFg, ext.absentBg)
                                isScheduledToday -> Triple("Today", ext.presentFg, ext.presentBg)
                                else -> Triple(DayOfWeekHelper.formatReadable(batch.daysCsv), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            }
                            Surface(shape = RoundedCornerShape(50), color = bg) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = fg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (!isCancelledToday) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onJoinLiveClass(batch) },
                                    enabled = batch.meetingLink.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (batch.meetingLink.isNotBlank()) "Join Live Class" else "Link Not Posted",
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onCopyMeetingLink(batch) },
                                    enabled = batch.meetingLink.isNotBlank(),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy meeting link", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(text = "My Attendance Record", style = MaterialTheme.typography.titleLarge)
        }
        item {
            AttendanceSummaryCard(
                studentName = studentName,
                attendedCount = attendedCount,
                totalCount = cloudState.cloudAttendance.size,
                pct = attendancePct,
                records = cloudState.cloudAttendance.take(8).map { it.dateIso to AttendanceStatus.fromString(it.status) },
                emptyNote = if (cloudState.cloudStudents.isEmpty()) {
                    "Your attendance appears once your tutor links your name ($studentName) in Bindu's Academy."
                } else {
                    "No attendance marked yet."
                }
            )
        }

        item {
            Text(text = "Homework & Cloud Answer Uploads", style = MaterialTheme.typography.titleLarge)
        }

        if (cloudLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Assignment,
                    title = "No Homework Posted Yet",
                    subtitle = "Topics, compressed worksheets, and homework uploaded by your tutor will sync here."
                )
            }
        } else {
            items(items = cloudLogs, key = { "cloud_hw_${it.id}" }) { log ->
                val batchName = batchById[log.batchId]?.name ?: "Class"
                val hwStatus = HomeworkStatus.fromString(log.homeworkStatus)
                val mySub = cloudState.cloudSubmissions.firstOrNull { it.sessionLogId == log.id }
                HomeworkPortalCard(
                    dateIso = log.dateIso,
                    batchName = batchName,
                    topicTaught = log.topicTaught,
                    homeworkAssigned = log.homeworkAssigned,
                    hwStatus = hwStatus,
                    homeworkImageBase64 = log.homeworkImageBase64,
                    homeworkImageCompressedKb = log.homeworkImageCompressedKb,
                    homeworkImageCleared = log.homeworkImageCleared,
                    submissionChecked = mySub?.checked == true,
                    submissionText = mySub?.answerText ?: "",
                    submissionRemark = mySub?.tutorRemark ?: "",
                    submissionImageBase64 = mySub?.answerImageBase64 ?: "",
                    submissionImageCompressedKb = mySub?.imageCompressedKb ?: 0,
                    submissionImageCleared = mySub?.imageCleared == true,
                    hasSubmission = mySub != null,
                    submitTag = "cloud_submit_answer_${log.id}",
                    onPreviewImage = onPreviewImage,
                    onSendAnswer = { onOpenCloudAnswerDialog(log, mySub) }
                )
            }
        }
    }
}

@Composable
private fun AttendanceSummaryCard(
    studentName: String,
    attendedCount: Int,
    totalCount: Int,
    pct: Int,
    records: List<Pair<String, AttendanceStatus>>,
    emptyNote: String
) {
    val ext = LocalTutorColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = studentName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$attendedCount of $totalCount classes attended",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MonoMetricText(
                    text = "$pct%",
                    color = MaterialTheme.colorScheme.primary,
                    fontSizeSp = 26
                )
            }
            if (records.isEmpty()) {
                Text(
                    text = emptyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                records.forEach { (dateIso, status) ->
                    val (fg, bg) = when (status) {
                        AttendanceStatus.PRESENT -> ext.presentFg to ext.presentBg
                        AttendanceStatus.LATE -> ext.lateFg to ext.lateBg
                        AttendanceStatus.ABSENT -> ext.absentFg to ext.absentBg
                        AttendanceStatus.EXCUSED -> ext.excusedFg to ext.excusedBg
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = CalendarDate.fromIso(dateIso)?.displayFull() ?: dateIso,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Surface(shape = RoundedCornerShape(50), color = bg) {
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = fg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeworkPortalCard(
    dateIso: String,
    batchName: String,
    topicTaught: String,
    homeworkAssigned: String,
    hwStatus: HomeworkStatus,
    homeworkImageBase64: String,
    homeworkImageCompressedKb: Int,
    homeworkImageCleared: Boolean,
    submissionChecked: Boolean,
    submissionText: String,
    submissionRemark: String,
    submissionImageBase64: String,
    submissionImageCompressedKb: Int,
    submissionImageCleared: Boolean,
    hasSubmission: Boolean,
    submitTag: String,
    onPreviewImage: (title: String, subtitle: String, base64: String) -> Unit,
    onSendAnswer: () -> Unit
) {
    val ext = LocalTutorColors.current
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
                Text(
                    text = "$batchName • ${CalendarDate.fromIso(dateIso)?.displayShort() ?: dateIso}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Surface(shape = RoundedCornerShape(50), color = ext.subtleSurface) {
                    Text(
                        text = hwStatus.label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (topicTaught.isNotBlank()) {
                Text(text = "Topic: $topicTaught", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            if (homeworkAssigned.isNotBlank()) {
                Text(
                    text = "Homework: $homeworkAssigned",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (homeworkImageBase64.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            onPreviewImage(
                                "Homework Worksheet",
                                "$batchName • ${CalendarDate.fromIso(dateIso)?.displayShort() ?: dateIso}",
                                homeworkImageBase64
                            )
                        }
                ) {
                    CompressedThumbnailPreview(
                        imageBase64 = homeworkImageBase64,
                        contentDescription = "Homework attachment",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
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
                            Icon(Icons.Default.ZoomIn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Tap to Zoom ($homeworkImageCompressedKb KB)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            } else if (homeworkImageCleared) {
                Text(
                    text = "Worksheet photo cleared after checking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (hasSubmission) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (submissionChecked) ext.presentBg else ext.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (submissionChecked) ext.presentFg else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (submissionChecked) "Checked by Tutor" else "Answer Uploaded",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (submissionChecked) ext.presentFg else MaterialTheme.colorScheme.primary
                            )
                        }
                        if (submissionText.isNotBlank()) {
                            Text(text = submissionText, style = MaterialTheme.typography.bodySmall)
                        }
                        if (submissionRemark.isNotBlank()) {
                            Text(
                                text = "Tutor Remark: $submissionRemark",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.presentFg
                            )
                        }
                        if (submissionImageBase64.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable {
                                        onPreviewImage("Submitted Answer", "$submissionImageCompressedKb KB", submissionImageBase64)
                                    }
                            ) {
                                CompressedThumbnailPreview(
                                    imageBase64 = submissionImageBase64,
                                    contentDescription = "Submitted answer photo",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp)
                                )
                            }
                        } else if (submissionImageCleared) {
                            Text(
                                text = "Answer photo cleared after checking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (hwStatus != HomeworkStatus.COMPLETED && !submissionChecked) {
                OutlinedButton(
                    onClick = onSendAnswer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag(submitTag)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (!hasSubmission) "Send Answer" else "Update Answer")
                }
            }
        }
    }
}

private fun CloudBatch.toBatchEntity(): BatchEntity {
    return BatchEntity(
        id = localBatchId,
        name = name,
        subject = subject,
        daysCsv = daysCsv,
        timeSlot = timeSlot,
        meetingLink = meetingLink,
        defaultMonthlyFee = defaultMonthlyFee,
        colorIndex = colorIndex,
        isActive = active
    )
}
