package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BatchEntity
import com.example.data.local.BillingMode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LiveClassActionBar
import com.example.ui.components.batchAccentColor
import com.example.ui.theme.LocalTutorColors
import com.example.util.CalendarDate
import com.example.util.DayOfWeekHelper
import com.example.util.ExportFormatter
import com.example.viewmodel.TuitionUiState

@Composable
fun BatchesScreen(
    uiState: TuitionUiState,
    onCreateBatchClick: () -> Unit,
    onEditBatchClick: (BatchEntity) -> Unit,
    onDeleteBatch: (BatchEntity) -> Unit,
    onAddStudentToBatch: (Long) -> Unit,
    onOpenAttendance: (Long, CalendarDate) -> Unit,
    onJoinLiveClass: (BatchEntity) -> Unit,
    onCopyMeetingLink: (BatchEntity) -> Unit,
    onShareWhatsApp: (BatchEntity) -> Unit,
    onEditMeetingLink: (BatchEntity) -> Unit,
    onNotifyBatch: (BatchEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    var pendingDeleteBatch by remember { mutableStateOf<BatchEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Batches & Schedules",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${uiState.batches.size} total batches configured",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onCreateBatchClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("create_batch_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Batch")
                }
            }
        }

        if (uiState.batches.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Class,
                    title = "No Batches Created",
                    subtitle = "Add your tuition subjects with recurring days, timings, monthly fee, and Google Meet / Zoom links.",
                    primaryActionLabel = "Create First Batch",
                    onPrimaryAction = onCreateBatchClick
                )
            }
        } else {
            items(
                items = uiState.batches,
                key = { "batch_card_${it.id}" }
            ) { batch ->
                val studentCount = uiState.students.count { it.batchId == batch.id && it.isActive }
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
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(accent)
                                )
                                Column {
                                    Text(
                                        text = batch.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    val feeLabel = if (BillingMode.fromString(batch.billingMode) == BillingMode.PER_CLASS) {
                                        "₹${ExportFormatter.formatCurrency(batch.perClassRate)}/class"
                                    } else {
                                        "₹${ExportFormatter.formatCurrency(batch.defaultMonthlyFee)}/mo"
                                    }
                                    Text(
                                        text = "${batch.subject} • $studentCount students • $feeLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row {
                                IconButton(
                                    onClick = { onEditBatchClick(batch) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit batch",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteBatch = batch },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete batch",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        // Schedule & Link Pill
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = ext.subtleSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${DayOfWeekHelper.formatReadable(batch.daysCsv)} • ${batch.timeSlot}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = batch.meetingLink.ifBlank { "No Google Meet / Zoom link attached" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (batch.meetingLink.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        LiveClassActionBar(
                            meetingLink = batch.meetingLink,
                            onJoinClick = { onJoinLiveClass(batch) },
                            onCopyLink = { onCopyMeetingLink(batch) },
                            onShareWhatsApp = { onShareWhatsApp(batch) },
                            onEditLink = { onEditMeetingLink(batch) }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenAttendance(batch.id, CalendarDate.today()) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Attendance", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onAddStudentToBatch(batch.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Student", maxLines = 1)
                            }
                            IconButton(
                                onClick = { onNotifyBatch(batch) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, ext.cardBorder, RoundedCornerShape(12.dp))
                                    .testTag("notify_batch_${batch.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Campaign,
                                    contentDescription = "Send alert to batch",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteBatch?.let { batch ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBatch = null },
            title = { Text("Delete ${batch.name}?") },
            text = {
                Text("This will permanently remove the batch, its enrolled students, attendance history, and session logs.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBatch(batch)
                        pendingDeleteBatch = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBatch = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
