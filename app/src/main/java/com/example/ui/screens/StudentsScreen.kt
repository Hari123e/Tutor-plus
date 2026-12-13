package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudPaymentClaim
import com.example.data.local.BillingMode
import com.example.data.local.FeeStatus
import com.example.data.local.StudentEntity
import com.example.ui.components.CompressedThumbnailPreview
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeeStatusBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTutorColors
import com.example.util.ExportFormatter
import com.example.viewmodel.FeeFilter
import com.example.viewmodel.StudentFeeItem
import com.example.viewmodel.TuitionUiState

@Composable
fun StudentsScreen(
    uiState: TuitionUiState,
    onAddStudentClick: () -> Unit,
    onEditStudentClick: (StudentEntity) -> Unit = {},
    onCreateBatchClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFeeFilterChange: (FeeFilter) -> Unit,
    onBatchFilterChange: (Long?) -> Unit,
    onShiftFeeMonth: (Int) -> Unit,
    onSetFeeStatus: (Long, String, Double, FeeStatus) -> Unit,
    onShareFeeReminder: (StudentFeeItem) -> Unit,
    onInspectStudent: (Long) -> Unit,
    onReviewPaymentClaim: (CloudPaymentClaim, Boolean) -> Unit = { _, _ -> },
    onPreviewImages: (title: String, subtitle: String, images: List<String>, initialIndex: Int) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    val activeBatches = uiState.batches.filter { it.isActive }
    val monthKey = uiState.feeMonth.toKey()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Add Student Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Students & Fee Tracker",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Tap any student for personal attendance calendar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        if (activeBatches.isEmpty()) onCreateBatchClick() else onAddStudentClick()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_student_button")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (activeBatches.isEmpty()) "New Batch" else "Add Student")
                }
            }
        }

        // Fee Month Switcher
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
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onShiftFeeMonth(-1) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous fee month")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Fee Month: ${uiState.feeMonth.displayTitle()}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "${uiState.pendingFeesCount} pending/overdue • ${ExportFormatter.formatCurrency(uiState.pendingFeesAmount)} due",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onShiftFeeMonth(1) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next fee month")
                    }
                }
            }
        }

        // Search & Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.studentSearchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search student or batch...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (uiState.studentSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeeFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = uiState.feeFilter == filter,
                            onClick = { onFeeFilterChange(filter) },
                            label = { Text(filter.label) },
                            modifier = Modifier.testTag("fee_filter_${filter.name.lowercase()}")
                        )
                    }
                }

                if (activeBatches.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = uiState.studentBatchFilterId == null,
                            onClick = { onBatchFilterChange(null) },
                            label = { Text("All Batches") }
                        )
                        activeBatches.forEach { b ->
                            FilterChip(
                                selected = uiState.studentBatchFilterId == b.id,
                                onClick = { onBatchFilterChange(b.id) },
                                label = { Text(b.name) }
                            )
                        }
                    }
                }
            }
        }

        val pendingClaims = uiState.cloudPaymentClaims.filter { it.status == "PENDING" }
        if (pendingClaims.isNotEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = ext.lateBg,
                    border = BorderStroke(1.dp, ext.lateFg.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = ext.lateFg)
                            Text(
                                text = "Payment Proofs Pending Review (${pendingClaims.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.lateFg
                            )
                        }
                        pendingClaims.forEach { claim ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${claim.studentName} • ${claim.monthKey} • ₹${ExportFormatter.formatCurrency(claim.amount)}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (claim.transactionNote.isNotBlank()) {
                                        Text(
                                            text = "Ref: ${claim.transactionNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (claim.proofImageBase64.isNotBlank()) {
                                        CompressedThumbnailPreview(
                                            imageBase64 = claim.proofImageBase64,
                                            contentDescription = "Payment screenshot from ${claim.studentName}",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(110.dp)
                                                .clip(MaterialTheme.shapes.small)
                                                .clickable {
                                                    onPreviewImages(
                                                        "Payment Proof • ${claim.studentName}",
                                                        "₹${ExportFormatter.formatCurrency(claim.amount)} (${claim.monthKey})",
                                                        listOf(claim.proofImageBase64),
                                                        0
                                                    )
                                                }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onReviewPaymentClaim(claim, false) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("decline_claim_${claim.id}")
                                        ) {
                                            Text("Decline")
                                        }
                                        Button(
                                            onClick = { onReviewPaymentClaim(claim, true) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("approve_claim_${claim.id}")
                                        ) {
                                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Approve Paid")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.students.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Groups,
                    title = if (activeBatches.isEmpty()) "Create a Batch First" else "No Students Enrolled",
                    subtitle = if (activeBatches.isEmpty()) {
                        "Students belong to batches. Create a batch first to start adding your students."
                    } else {
                        "Add students to track their individual monthly attendance calendars and monthly fee status."
                    },
                    primaryActionLabel = if (activeBatches.isEmpty()) "Create Batch" else "Add Student",
                    onPrimaryAction = if (activeBatches.isEmpty()) onCreateBatchClick else onAddStudentClick
                )
            }
        } else if (uiState.studentFeeItems.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Search,
                    title = "No Matching Students",
                    subtitle = "Try clearing your search query or switching the fee filter back to All."
                )
            }
        } else {
            items(
                items = uiState.studentFeeItems,
                key = { "student_fee_${it.student.id}" }
            ) { item ->
                StudentFeeCard(
                    item = item,
                    onEditStudent = { onEditStudentClick(item.student) },
                    onSetFeeStatus = { status ->
                        onSetFeeStatus(item.student.id, monthKey, item.feeAmount, status)
                    },
                    onShareFeeReminder = { onShareFeeReminder(item) },
                    onInspect = { onInspectStudent(item.student.id) }
                )
            }
        }
    }
}

@Composable
private fun StudentFeeCard(
    item: StudentFeeItem,
    onEditStudent: () -> Unit,
    onSetFeeStatus: (FeeStatus) -> Unit,
    onShareFeeReminder: () -> Unit,
    onInspect: () -> Unit
) {
    val ext = LocalTutorColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onInspect)
            .testTag("student_card_${item.student.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.student.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val billingSubtitle = if (item.effectiveBillingMode == BillingMode.PER_CLASS) {
                        "${item.batch?.name ?: "Unassigned"} • ${item.attendedClassesInMonth} × ₹${ExportFormatter.formatCurrency(item.ratePerClass)} = ₹${ExportFormatter.formatCurrency(item.feeAmount)}"
                    } else {
                        "${item.batch?.name ?: "Unassigned"} • Fee ₹${ExportFormatter.formatCurrency(item.feeAmount)}"
                    }
                    Text(
                        text = billingSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${item.overallAttendancePct}%",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${item.totalMarkedClasses} classes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onEditStudent,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit student",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeeStatus.entries.forEach { fs ->
                        val selected = item.feeStatus == fs
                        FilterChip(
                            selected = selected,
                            onClick = { onSetFeeStatus(fs) },
                            label = { Text(fs.label) },
                            modifier = Modifier.testTag("student_${item.student.id}_fee_${fs.name.lowercase()}")
                        )
                    }
                }

                if (item.feeStatus != FeeStatus.PAID) {
                    IconButton(
                        onClick = onShareFeeReminder,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Send fee reminder on WhatsApp",
                            tint = ext.whatsappFg
                        )
                    }
                } else {
                    FeeStatusBadge(status = FeeStatus.PAID)
                }
            }
        }
    }
}
