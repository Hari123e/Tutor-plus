package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VideoCall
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.cloud.CloudAcademy
import com.example.data.cloud.CloudBatch
import com.example.data.cloud.CloudClassroomState
import com.example.data.cloud.CloudPaymentClaim
import com.example.data.cloud.CloudSessionLog
import com.example.data.cloud.CloudSubmission
import com.example.data.local.AttendanceStatus
import com.example.data.local.BillingMode
import com.example.data.local.FeeStatus
import com.example.data.local.HomeworkStatus
import com.example.data.local.SubmissionReviewStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeeStatusBadge
import com.example.ui.components.MonoMetricText
import com.example.ui.components.batchAccentColor
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTutorColors
import com.example.util.CalendarDate
import com.example.util.DayOfWeekHelper
import com.example.util.ExportFormatter
import com.example.util.IntentHelper
import com.example.util.YearMonthKey
import com.example.viewmodel.StudentTab
import com.example.viewmodel.TuitionUiState

@Composable
fun CloudStudentPortalView(
    uiState: TuitionUiState,
    cloudState: CloudClassroomState,
    studentName: String,
    onSelectStudentTab: (StudentTab) -> Unit,
    onSelectBatch: (String) -> Unit,
    onLeaveAcademy: () -> Unit,
    onJoinLiveClass: (CloudBatch) -> Unit,
    onCopyMeetingLink: (CloudBatch) -> Unit,
    onOpenCloudAnswerDialog: (CloudSessionLog, CloudSubmission?) -> Unit,
    onOpenPayFees: (
        monthKey: String,
        amountDue: Double,
        billingMode: BillingMode,
        attendedClasses: Int,
        ratePerClass: Double,
        feeStatus: FeeStatus,
        latestClaim: CloudPaymentClaim?
    ) -> Unit,
    onPreviewImages: (title: String, subtitle: String, images: List<String>, initialIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    val academy = cloudState.joinedAcademy ?: return
    val batchById = cloudState.cloudBatches.associateBy { it.id }
    val myStudent = cloudState.cloudStudents.firstOrNull()
    val myEnrollment = cloudState.cloudEnrollments.firstOrNull()
    val selectedBatchId = myStudent?.batchId?.takeIf { it.isNotBlank() }
        ?: myEnrollment?.batchId?.takeIf { it.isNotBlank() }
        ?: cloudState.cloudBatches.firstOrNull()?.id.orEmpty()
    val selectedBatch = batchById[selectedBatchId] ?: cloudState.cloudBatches.firstOrNull()

    val currentMonthKey = YearMonthKey.current().toKey()
    val currentFeeRec = cloudState.cloudFees.firstOrNull { it.monthKey == currentMonthKey }
        ?: cloudState.cloudFees.firstOrNull()
    val attendedThisMonth = cloudState.cloudAttendance.count {
        it.dateIso.startsWith(currentMonthKey) &&
            AttendanceStatus.fromString(it.status).let { st ->
                st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE || st == AttendanceStatus.EXCUSED
            }
    }
    val effectiveBillingMode = when {
        myStudent?.billingMode == BillingMode.PER_CLASS.name -> BillingMode.PER_CLASS
        myStudent?.billingMode == BillingMode.MONTHLY.name -> BillingMode.MONTHLY
        currentFeeRec?.billingMode == BillingMode.PER_CLASS.name -> BillingMode.PER_CLASS
        selectedBatch?.billingMode == BillingMode.PER_CLASS.name -> BillingMode.PER_CLASS
        else -> BillingMode.MONTHLY
    }
    val effectiveRate = when {
        (myStudent?.perClassRate ?: 0.0) > 0.0 -> myStudent!!.perClassRate
        (currentFeeRec?.ratePerClass ?: 0.0) > 0.0 -> currentFeeRec!!.ratePerClass
        else -> selectedBatch?.perClassRate ?: 200.0
    }
    val feeStatus = currentFeeRec?.let { FeeStatus.fromString(it.status) } ?: FeeStatus.PENDING
    val computedAmountDue = when {
        feeStatus == FeeStatus.PAID && currentFeeRec != null -> currentFeeRec.amount
        effectiveBillingMode == BillingMode.PER_CLASS -> attendedThisMonth * effectiveRate
        currentFeeRec != null && currentFeeRec.amount > 0.0 -> currentFeeRec.amount
        (myStudent?.monthlyFee ?: 0.0) > 0.0 -> myStudent!!.monthlyFee
        else -> selectedBatch?.defaultMonthlyFee ?: 0.0
    }
    val latestClaim = cloudState.cloudPaymentClaims.firstOrNull { it.monthKey == currentMonthKey }
        ?: cloudState.cloudPaymentClaims.firstOrNull()

    val cloudLogs = cloudState.cloudSessionLogs.filter { log ->
        !log.cancelled &&
            (selectedBatchId.isBlank() || log.batchId == selectedBatchId || cloudState.cloudBatches.size <= 1) &&
            (log.topicTaught.isNotBlank() || log.homeworkAssigned.isNotBlank() || log.allHomeworkImages().isNotEmpty())
    }

    val totalAttCount = cloudState.cloudAttendance.size
    val attendedTotal = cloudState.cloudAttendance.count {
        val st = AttendanceStatus.fromString(it.status)
        st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE || st == AttendanceStatus.EXCUSED
    }
    val overallPct = if (totalAttCount > 0) (attendedTotal * 100) / totalAttCount else 0

    when (uiState.studentTab) {
        StudentTab.DASHBOARD -> {
            CloudStudentDashboardTab(
                academy = academy,
                studentName = studentName,
                cloudBatches = cloudState.cloudBatches,
                selectedBatch = selectedBatch,
                selectedBatchId = selectedBatchId,
                cloudLogs = cloudState.cloudSessionLogs,
                latestHomework = cloudLogs.firstOrNull(),
                attendedTotal = attendedTotal,
                totalAttCount = totalAttCount,
                overallPct = overallPct,
                currentMonthKey = currentMonthKey,
                computedAmountDue = computedAmountDue,
                effectiveBillingMode = effectiveBillingMode,
                attendedThisMonth = attendedThisMonth,
                effectiveRate = effectiveRate,
                feeStatus = feeStatus,
                latestClaim = latestClaim,
                onSelectBatch = onSelectBatch,
                onLeaveAcademy = onLeaveAcademy,
                onJoinLiveClass = onJoinLiveClass,
                onCopyMeetingLink = onCopyMeetingLink,
                onViewAttendance = { onSelectStudentTab(StudentTab.ATTENDANCE) },
                onViewHomework = { onSelectStudentTab(StudentTab.HOMEWORK) },
                onOpenPayFees = {
                    onOpenPayFees(
                        currentMonthKey,
                        computedAmountDue,
                        effectiveBillingMode,
                        attendedThisMonth,
                        effectiveRate,
                        feeStatus,
                        latestClaim
                    )
                },
                modifier = modifier
            )
        }

        StudentTab.ATTENDANCE -> {
            CloudStudentAttendanceTab(
                studentName = studentName,
                isLinkedToStudentDoc = cloudState.cloudStudents.isNotEmpty(),
                selectedBatch = selectedBatch,
                attendance = cloudState.cloudAttendance,
                sessionLogs = cloudState.cloudSessionLogs,
                overallPct = overallPct,
                attendedTotal = attendedTotal,
                totalAttCount = totalAttCount,
                modifier = modifier
            )
        }

        StudentTab.HOMEWORK -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column {
                        Text("Homework & Answers", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Tap any worksheet photo to zoom, then upload up to 4 answer photos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (cloudLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.Assignment,
                            title = "No Homework Posted Yet",
                            subtitle = "Topics, compressed worksheets, and assignments logged by your tutor sync here automatically."
                        )
                    }
                } else {
                    items(items = cloudLogs.take(30), key = { "cloud_hw_${it.id}" }) { log ->
                        val batchName = batchById[log.batchId]?.name ?: "Class"
                        val hwStatus = HomeworkStatus.fromString(log.homeworkStatus)
                        val mySub = cloudState.cloudSubmissions.firstOrNull { it.sessionLogId == log.id }
                        val reviewStatus = mySub?.let {
                            SubmissionReviewStatus.fromString(it.reviewStatus, it.checked)
                        } ?: SubmissionReviewStatus.SUBMITTED
                        HomeworkPortalCard(
                            dateIso = log.dateIso,
                            batchName = batchName,
                            topicTaught = log.topicTaught,
                            homeworkAssigned = log.homeworkAssigned,
                            hwStatus = hwStatus,
                            homeworkImages = log.allHomeworkImages(),
                            homeworkImageCompressedKb = log.homeworkImageCompressedKb,
                            homeworkImageCleared = log.homeworkImageCleared,
                            submissionReviewStatus = reviewStatus,
                            submissionText = mySub?.answerText ?: "",
                            submissionRemark = mySub?.tutorRemark ?: "",
                            submissionImages = mySub?.allAnswerImages().orEmpty(),
                            submissionImageCompressedKb = mySub?.imageCompressedKb ?: 0,
                            submissionImageCleared = mySub?.imageCleared == true,
                            hasSubmission = mySub != null,
                            submitTag = "cloud_submit_answer_${log.id}",
                            onPreviewImages = onPreviewImages,
                            onSendAnswer = { onOpenCloudAnswerDialog(log, mySub) }
                        )
                    }
                }
            }
        }

        StudentTab.FEES -> {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("Tuition Fees & Payment", style = MaterialTheme.typography.titleLarge)
                }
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Current Cycle ($currentMonthKey)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    MonoMetricText(
                                        text = "₹${ExportFormatter.formatCurrency(computedAmountDue)}",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSizeSp = 28
                                    )
                                }
                                FeeStatusBadge(status = feeStatus)
                            }

                            Text(
                                text = if (effectiveBillingMode == BillingMode.PER_CLASS) {
                                    "Per-Class Rate: $attendedThisMonth classes attended × ₹${ExportFormatter.formatCurrency(effectiveRate)}/class"
                                } else {
                                    "Monthly Fixed Fee Plan"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (latestClaim != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (latestClaim.status == "APPROVED") ext.presentBg else ext.lateBg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Payment Proof (${latestClaim.monthKey}): ${latestClaim.status}" +
                                            if (latestClaim.tutorNote.isNotBlank()) " • ${latestClaim.tutorNote}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onOpenPayFees(
                                        currentMonthKey,
                                        computedAmountDue,
                                        effectiveBillingMode,
                                        attendedThisMonth,
                                        effectiveRate,
                                        feeStatus,
                                        latestClaim
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("student_fees_tab_pay_button")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (feeStatus == FeeStatus.PAID) "View QR / Receipt" else "Pay Fees (QR / UPI / Upload Proof)")
                            }
                        }
                    }
                }

                item {
                    DirectTutorContactCard(academy = academy, studentName = studentName)
                }

                if (cloudState.cloudFees.isNotEmpty()) {
                    item {
                        Text("Fee History", style = MaterialTheme.typography.titleMedium)
                    }
                    items(items = cloudState.cloudFees.sortedByDescending { it.monthKey }, key = { "fee_hist_${it.id}" }) { fee ->
                        val st = FeeStatus.fromString(fee.status)
                        Surface(
                            shape = MaterialTheme.shapes.medium,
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
                                Column {
                                    Text(fee.monthKey, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (fee.billingMode == BillingMode.PER_CLASS.name) {
                                            "₹${ExportFormatter.formatCurrency(fee.amount)} (${fee.attendedClasses} classes)"
                                        } else {
                                            "₹${ExportFormatter.formatCurrency(fee.amount)} • Monthly"
                                        },
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (fee.paidDateIso.isNotBlank()) {
                                        Text(
                                            text = "Paid on ${fee.paidDateIso}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.presentFg
                                        )
                                    }
                                }
                                FeeStatusBadge(status = st)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudStudentDashboardTab(
    academy: CloudAcademy,
    studentName: String,
    cloudBatches: List<CloudBatch>,
    selectedBatch: CloudBatch?,
    selectedBatchId: String,
    cloudLogs: List<CloudSessionLog>,
    latestHomework: CloudSessionLog?,
    attendedTotal: Int,
    totalAttCount: Int,
    overallPct: Int,
    currentMonthKey: String,
    computedAmountDue: Double,
    effectiveBillingMode: BillingMode,
    attendedThisMonth: Int,
    effectiveRate: Double,
    feeStatus: FeeStatus,
    latestClaim: CloudPaymentClaim?,
    onSelectBatch: (String) -> Unit,
    onLeaveAcademy: () -> Unit,
    onJoinLiveClass: (CloudBatch) -> Unit,
    onCopyMeetingLink: (CloudBatch) -> Unit,
    onViewAttendance: () -> Unit,
    onViewHomework: () -> Unit,
    onOpenPayFees: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    val today = CalendarDate.today()
    val todayIso = today.toIso()
    val todayCode = today.dayOfWeekCode()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Welcome Header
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
                        Text("${academy.academyName} (${academy.id})", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Real-Time Sync • $studentName",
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

        // Batch Selector when >1 batch exists
        if (cloudBatches.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("My Batch", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        cloudBatches.forEach { batch ->
                            FilterChip(
                                selected = batch.id == selectedBatchId,
                                onClick = { onSelectBatch(batch.id) },
                                label = { Text("${batch.name} (${batch.timeSlot})") }
                            )
                        }
                    }
                }
            }
        }

        // Prominent Live Class Card
        if (selectedBatch == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.School,
                    title = "Waiting for Batches",
                    subtitle = "Batches and live Meet/Zoom links created on your tutor's phone appear here automatically."
                )
            }
        } else {
            item {
                val isScheduledToday = todayCode in DayOfWeekHelper.parseCsv(selectedBatch.daysCsv)
                val todayLog = cloudLogs.firstOrNull { it.batchId == selectedBatch.id && it.dateIso == todayIso }
                val isCancelledToday = todayLog?.cancelled == true
                val accent = batchAccentColor(selectedBatch.colorIndex)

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
                                    Text(selectedBatch.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${selectedBatch.subject} • ${selectedBatch.timeSlot}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val (statusLabel, fg, bg) = when {
                                isCancelledToday -> Triple("Cancelled Today", ext.absentFg, ext.absentBg)
                                isScheduledToday -> Triple("Today", ext.presentFg, ext.presentBg)
                                else -> Triple(DayOfWeekHelper.formatReadable(selectedBatch.daysCsv), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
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
                                    onClick = { onJoinLiveClass(selectedBatch) },
                                    enabled = selectedBatch.meetingLink.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("student_cloud_join_live_button")
                                ) {
                                    Icon(Icons.Default.VideoCall, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (selectedBatch.meetingLink.isNotBlank()) "Join Live Class" else "Link Not Posted",
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onCopyMeetingLink(selectedBatch) },
                                    enabled = selectedBatch.meetingLink.isNotBlank(),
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

        // Attendance KPI Snapshot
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
                        Text("Attendance Snapshot", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (totalAttCount > 0) "$attendedTotal of $totalAttCount classes attended" else "Awaiting tutor attendance mark",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onViewAttendance,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Text("View Calendar ->")
                        }
                    }
                    MonoMetricText(
                        text = "$overallPct%",
                        color = MaterialTheme.colorScheme.primary,
                        fontSizeSp = 28
                    )
                }
            }
        }

        // Fee Due Snapshot + Pay Fees CTA
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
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
                        Column {
                            Text("Fees ($currentMonthKey)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (effectiveBillingMode == BillingMode.PER_CLASS) {
                                    "$attendedThisMonth attended × ₹${ExportFormatter.formatCurrency(effectiveRate)} = ₹${ExportFormatter.formatCurrency(computedAmountDue)}"
                                } else {
                                    "Monthly Fixed: ₹${ExportFormatter.formatCurrency(computedAmountDue)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FeeStatusBadge(status = feeStatus)
                    }
                    if (latestClaim != null && latestClaim.status == "PENDING") {
                        Text(
                            text = "Payment proof submitted — awaiting tutor approval",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.lateFg
                        )
                    }
                    Button(
                        onClick = onOpenPayFees,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("student_dashboard_pay_fees_button")
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (feeStatus == FeeStatus.PAID) "Fee Receipt & QR" else "Pay Fees")
                    }
                }
            }
        }

        // Latest Homework Snippet
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Latest Class & Homework", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onViewHomework, modifier = Modifier.heightIn(min = 40.dp)) {
                            Text("Open Homework ->")
                        }
                    }
                    if (latestHomework == null) {
                        Text(
                            text = "No topics or homework posted yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val imgsCount = latestHomework.allHomeworkImages().size
                        Text(
                            text = CalendarDate.fromIso(latestHomework.dateIso)?.displayShort() ?: latestHomework.dateIso,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (latestHomework.topicTaught.isNotBlank()) {
                            Text("Topic: ${latestHomework.topicTaught}", style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (latestHomework.homeworkAssigned.isNotBlank()) {
                            Text(
                                text = "Homework: ${latestHomework.homeworkAssigned}" + if (imgsCount > 0) " • $imgsCount photo(s)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Direct Tutor Contact Card
        item {
            DirectTutorContactCard(academy = academy, studentName = studentName)
        }
    }
}

@Composable
private fun DirectTutorContactCard(
    academy: CloudAcademy,
    studentName: String
) {
    val context = LocalContext.current
    val ext = LocalTutorColors.current
    val whatsappTarget = academy.tutorWhatsapp.ifBlank { academy.tutorPhone }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Contact ${academy.tutorName}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = academy.academyName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (academy.callingHours.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "Calling Hours: ${academy.callingHours}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (academy.tutorPhone.isBlank() && whatsappTarget.isBlank() && academy.tutorEmail.isBlank()) {
                Text(
                    text = "Tutor hasn't added direct phone or WhatsApp contact details yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (academy.tutorPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = { IntentHelper.dialPhone(context, academy.tutorPhone) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("contact_tutor_call_button")
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call Tutor", maxLines = 1)
                        }
                    }
                    if (whatsappTarget.isNotBlank()) {
                        Button(
                            onClick = {
                                IntentHelper.openWhatsAppChat(
                                    context,
                                    whatsappTarget,
                                    "Hi ${academy.tutorName}, this is $studentName from ${academy.academyName}."
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ext.whatsappBg,
                                contentColor = ext.whatsappFg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("contact_tutor_whatsapp_button")
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp", maxLines = 1)
                        }
                    }
                }
                if (academy.tutorEmail.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            IntentHelper.sendEmail(
                                context,
                                academy.tutorEmail,
                                subject = "${academy.academyName} Query from $studentName"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("contact_tutor_email_button")
                    ) {
                        Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Email: ${academy.tutorEmail}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun CloudStudentAttendanceTab(
    studentName: String,
    isLinkedToStudentDoc: Boolean,
    selectedBatch: CloudBatch?,
    attendance: List<com.example.data.cloud.CloudAttendance>,
    sessionLogs: List<CloudSessionLog>,
    overallPct: Int,
    attendedTotal: Int,
    totalAttCount: Int,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    var monthKey by remember { mutableStateOf(YearMonthKey.current()) }
    var selectedDateIso by remember { mutableStateOf(CalendarDate.today().toIso()) }

    val presentCount = attendance.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.PRESENT }
    val lateCount = attendance.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.LATE }
    val absentCount = attendance.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.ABSENT }
    val excusedCount = attendance.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.EXCUSED }

    val attByDate = attendance.associateBy { it.dateIso }
    val logByDate = sessionLogs.associateBy { it.dateIso }
    val scheduledCodes = selectedBatch?.let { DayOfWeekHelper.parseCsv(it.daysCsv) }.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("My Attendance Record", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "$attendedTotal of $totalAttCount classes attended",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        MonoMetricText(
                            text = "$overallPct%",
                            color = MaterialTheme.colorScheme.primary,
                            fontSizeSp = 28
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusMiniChip("Present", presentCount, ext.presentFg, ext.presentBg, Modifier.weight(1f))
                        StatusMiniChip("Late", lateCount, ext.lateFg, ext.lateBg, Modifier.weight(1f))
                        StatusMiniChip("Absent", absentCount, ext.absentFg, ext.absentBg, Modifier.weight(1f))
                        StatusMiniChip("Excused", excusedCount, ext.excusedFg, ext.excusedBg, Modifier.weight(1f))
                    }
                    if (!isLinkedToStudentDoc && attendance.isEmpty()) {
                        Text(
                            text = "Waiting for your tutor to link your name ($studentName) or mark attendance. Records update live once marked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Interactive Color-Coded Monthly Calendar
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { monthKey = monthKey.plusMonths(-1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                        }
                        Text(monthKey.displayTitle(), style = MaterialTheme.typography.titleMedium)
                        IconButton(
                            onClick = { monthKey = monthKey.plusMonths(1) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                        }
                    }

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

                    val offset = monthKey.firstDayOfWeekOffsetSunday()
                    val daysInMonth = monthKey.daysInMonth()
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
                                    Spacer(modifier = Modifier.weight(1f).height(40.dp))
                                } else {
                                    val calDate = CalendarDate(monthKey.year, monthKey.month, dayNum)
                                    val iso = calDate.toIso()
                                    val attRec = attByDate[iso]
                                    val logRec = logByDate[iso]
                                    val status = attRec?.let { AttendanceStatus.fromString(it.status) }
                                    val cancelled = logRec?.cancelled == true
                                    val isScheduled = calDate.dayOfWeekCode() in scheduledCodes
                                    val isSelected = iso == selectedDateIso

                                    val (bg, fg) = when {
                                        status == AttendanceStatus.PRESENT -> ext.presentBg to ext.presentFg
                                        status == AttendanceStatus.LATE -> ext.lateBg to ext.lateFg
                                        status == AttendanceStatus.ABSENT -> ext.absentBg to ext.absentFg
                                        status == AttendanceStatus.EXCUSED -> ext.excusedBg to ext.excusedFg
                                        cancelled -> ext.absentBg.copy(alpha = 0.45f) to ext.absentFg
                                        isScheduled -> ext.subtleSurface to MaterialTheme.colorScheme.primary
                                        else -> Color.Transparent to MaterialTheme.colorScheme.onSurface
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bg)
                                            .then(
                                                if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                                else Modifier
                                            )
                                            .clickable { selectedDateIso = iso },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (status != null || isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Selected Day Details Card
                    val selAtt = attByDate[selectedDateIso]
                    val selLog = logByDate[selectedDateIso]
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = ext.subtleSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = CalendarDate.fromIso(selectedDateIso)?.displayFull() ?: selectedDateIso,
                                style = MaterialTheme.typography.titleSmall
                            )
                            val stLabel = selAtt?.let { AttendanceStatus.fromString(it.status).label }
                                ?: if (selLog?.cancelled == true) "Class Cancelled" else "No attendance recorded"
                            Text(
                                text = "Status: $stLabel",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (!selLog?.topicTaught.isNullOrBlank()) {
                                Text("Topic: ${selLog!!.topicTaught}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (!selLog?.homeworkAssigned.isNullOrBlank()) {
                                Text(
                                    text = "Homework: ${selLog!!.homeworkAssigned}",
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

@Composable
private fun StatusMiniChip(
    label: String,
    count: Int,
    fg: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = count.toString(),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            color = fg
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg)
    }
}
