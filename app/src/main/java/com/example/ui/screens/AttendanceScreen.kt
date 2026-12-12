package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Restore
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceStatus
import com.example.data.local.BatchEntity
import com.example.data.local.HomeworkStatus
import com.example.data.local.StudentEntity
import com.example.ui.components.AttendanceStatusChip
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalTutorColors
import com.example.util.CalendarDate
import com.example.viewmodel.TuitionUiState
import java.util.Calendar

@Composable
fun AttendanceScreen(
    uiState: TuitionUiState,
    onSelectBatch: (Long) -> Unit,
    onSelectDate: (CalendarDate) -> Unit,
    onMarkStatus: (Long, Long, CalendarDate, AttendanceStatus) -> Unit,
    onMarkAllPresent: (Long, CalendarDate) -> Unit,
    onToggleCancelled: (Long, CalendarDate, Boolean) -> Unit,
    onOpenSessionLog: (BatchEntity, CalendarDate, String, String, HomeworkStatus) -> Unit,
    onOpenStudentHistory: (Long) -> Unit,
    onCreateBatchClick: () -> Unit,
    onAddStudentClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
    val activeBatches = uiState.batches.filter { it.isActive }
    val selectedBatch = activeBatches.firstOrNull { it.id == uiState.attendanceBatchId } ?: activeBatches.firstOrNull()
    val date = uiState.attendanceDate
    val dateIso = date.toIso()

    if (selectedBatch == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                icon = Icons.Default.FactCheck,
                title = "No Batches Yet",
                subtitle = "Create a batch and add students to start taking one-tap daily attendance.",
                primaryActionLabel = "Create Batch",
                onPrimaryAction = onCreateBatchClick
            )
        }
        return
    }

    val batchStudents = uiState.students.filter { it.batchId == selectedBatch.id && it.isActive }
    val attendanceByStudent = uiState.attendanceRecords
        .filter { it.batchId == selectedBatch.id && it.dateIso == dateIso }
        .associateBy { it.studentId }
    val sessionLog = uiState.sessionLogs
        .firstOrNull { it.batchId == selectedBatch.id && it.dateIso == dateIso }
    val isCancelled = sessionLog?.isCancelled == true

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Batch Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Select Batch",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeBatches.forEach { batch ->
                        FilterChip(
                            selected = batch.id == selectedBatch.id,
                            onClick = { onSelectBatch(batch.id) },
                            label = { Text(batch.name) },
                            modifier = Modifier.testTag("att_batch_chip_${batch.id}")
                        )
                    }
                }
            }
        }

        // Date Selector Card
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val cal = date.toCalendar().apply { add(Calendar.DAY_OF_MONTH, -1) }
                            onSelectDate(
                                CalendarDate(
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH) + 1,
                                    cal.get(Calendar.DAY_OF_MONTH)
                                )
                            )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
                    }

                    Row(
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .heightIn(min = 48.dp)
                            .clickable {
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d -> onSelectDate(CalendarDate(y, m + 1, d)) },
                                    date.year,
                                    date.month - 1,
                                    date.day
                                ).show()
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Pick date",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = date.displayFull(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = {
                            val cal = date.toCalendar().apply { add(Calendar.DAY_OF_MONTH, 1) }
                            onSelectDate(
                                CalendarDate(
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH) + 1,
                                    cal.get(Calendar.DAY_OF_MONTH)
                                )
                            )
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
            }
        }

        // Quick Actions Bar: Mark All Present, Topic/Homework, Cancel Class
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onMarkAllPresent(selectedBatch.id, date) },
                            enabled = batchStudents.isNotEmpty() && !isCancelled,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mark_all_present_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.presentFg
                            )
                        ) {
                            Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark All Present", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { onToggleCancelled(selectedBatch.id, date, !isCancelled) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("cancel_class_button"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isCancelled) MaterialTheme.colorScheme.primary else ext.absentFg
                            )
                        ) {
                            Icon(
                                imageVector = if (isCancelled) Icons.Default.Restore else Icons.Default.Cancel,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isCancelled) "Restore" else "Cancel Class")
                        }
                    }

                    // Session Topic & Homework quick box
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = ext.subtleSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onOpenSessionLog(
                                    selectedBatch,
                                    date,
                                    sessionLog?.topicTaught ?: "",
                                    sessionLog?.homeworkAssigned ?: "",
                                    sessionLog?.let { HomeworkStatus.fromString(it.homeworkStatus) } ?: HomeworkStatus.NONE
                                )
                            }
                            .testTag("attendance_topic_hw_box")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sessionLog?.topicTaught?.takeIf { it.isNotBlank() }
                                        ?: "Tap to log today's topic & homework",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!sessionLog?.homeworkAssigned.isNullOrBlank()) {
                                    Text(
                                        text = "HW (${HomeworkStatus.fromString(sessionLog!!.homeworkStatus).label}): ${sessionLog.homeworkAssigned}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = "Edit topic and homework",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        // Cancelled banner or Student Roster
        if (isCancelled) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Cancel,
                    title = "Class Cancelled for ${date.displayShort()}",
                    subtitle = "This date appears in Red on the monthly calendar. Tap Restore above to resume attendance marking."
                )
            }
        } else if (batchStudents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.PersonAdd,
                    title = "No Students in ${selectedBatch.name}",
                    subtitle = "Add students to this batch so you can mark their daily attendance.",
                    primaryActionLabel = "Add Student",
                    onPrimaryAction = { onAddStudentClick(selectedBatch.id) }
                )
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Student Roster (${batchStudents.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = { onAddStudentClick(selectedBatch.id) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Student")
                    }
                }
            }

            items(
                items = batchStudents,
                key = { "att_student_${it.id}" }
            ) { student ->
                val currentStatus = attendanceByStudent[student.id]?.let {
                    AttendanceStatus.fromString(it.status)
                }
                StudentAttendanceCard(
                    student = student,
                    currentStatus = currentStatus,
                    onSelectStatus = { status ->
                        onMarkStatus(selectedBatch.id, student.id, date, status)
                    },
                    onInspectStudent = { onOpenStudentHistory(student.id) }
                )
            }
        }
    }
}

@Composable
private fun StudentAttendanceCard(
    student: StudentEntity,
    currentStatus: AttendanceStatus?,
    onSelectStatus: (AttendanceStatus) -> Unit,
    onInspectStudent: () -> Unit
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInspectStudent),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap name for monthly calendar history",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (currentStatus != null) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Marked ${currentStatus.label}",
                        tint = when (currentStatus) {
                            AttendanceStatus.PRESENT -> ext.presentFg
                            AttendanceStatus.LATE -> ext.lateFg
                            AttendanceStatus.ABSENT -> ext.absentFg
                            AttendanceStatus.EXCUSED -> ext.excusedFg
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AttendanceStatus.entries.forEach { status ->
                    AttendanceStatusChip(
                        status = status,
                        selected = currentStatus == status,
                        onClick = { onSelectStatus(status) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
