package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.BatchEntity
import com.example.ui.components.CloudAcademyBannerCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LiveClassActionBar
import com.example.ui.components.MonoMetricText
import com.example.ui.components.batchAccentColor
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalTutorColors
import com.example.util.CalendarDate
import com.example.util.ExportFormatter
import com.example.viewmodel.CalendarDayIndicator
import com.example.viewmodel.DayBatchSummary
import com.example.viewmodel.TuitionUiState

@Composable
fun DashboardScreen(
    uiState: TuitionUiState,
    isWideScreen: Boolean,
    onSelectDate: (CalendarDate) -> Unit,
    onShiftCalendarMonth: (Int) -> Unit,
    onOpenAttendance: (Long, CalendarDate) -> Unit,
    onJoinLiveClass: (BatchEntity) -> Unit,
    onCopyMeetingLink: (BatchEntity) -> Unit,
    onShareWhatsApp: (DayBatchSummary) -> Unit,
    onEditMeetingLink: (BatchEntity) -> Unit,
    onOpenSessionLog: (DayBatchSummary) -> Unit,
    onToggleCancelled: (Long, CalendarDate, Boolean) -> Unit,
    onCreateBatchClick: () -> Unit,
    onLoadSampleData: () -> Unit,
    onSyncCloudNow: () -> Unit = {},
    onCopyAcademyCode: (String) -> Unit = {},
    onShareAcademyCode: (String) -> Unit = {},
    onOpenAcademySettings: () -> Unit = {},
    onOpenSendAlert: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val today = CalendarDate.today()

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

        // Editorial Classroom Header Banner when batches are empty or compact summary
        if (uiState.batches.isEmpty()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, LocalTutorColors.current.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_classroom_banner),
                            contentDescription = "Online tuition classroom desk illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                        EmptyStateCard(
                            icon = Icons.Default.School,
                            title = "Welcome to your Tuition Studio",
                            subtitle = "Create your first batch to schedule live classes, mark daily attendance, track monthly fees, and share Meet links on WhatsApp.",
                            primaryActionLabel = "Create Batch",
                            onPrimaryAction = onCreateBatchClick,
                            secondaryActionLabel = "Load Sample Data",
                            onSecondaryAction = onLoadSampleData
                        )
                    }
                }
            }
        }

        // KPI Summary Grid (2x2 on mobile, 4-across on tablet/expanded)
        item {
            DashboardKpiGrid(
                uiState = uiState,
                isWideScreen = isWideScreen
            )
        }

        // Interactive Monthly Calendar Widget + Selected Day Schedule (side-by-side on wide screens)
        if (isWideScreen) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    InteractiveMonthlyCalendarWidget(
                        uiState = uiState,
                        today = today,
                        onSelectDate = onSelectDate,
                        onShiftMonth = onShiftCalendarMonth,
                        modifier = Modifier.weight(1f)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SelectedDayHeader(
                            selectedDate = uiState.selectedDate,
                            isToday = uiState.selectedDate == today,
                            classCount = uiState.selectedDayBatches.size,
                            onCreateBatchClick = onCreateBatchClick
                        )
                        if (uiState.selectedDayBatches.isEmpty()) {
                            EmptyDayScheduleCard(selectedDate = uiState.selectedDate)
                        } else {
                            uiState.selectedDayBatches.forEach { summary ->
                                DayBatchCard(
                                    summary = summary,
                                    date = uiState.selectedDate,
                                    onOpenAttendance = { onOpenAttendance(summary.batch.id, uiState.selectedDate) },
                                    onJoinLiveClass = { onJoinLiveClass(summary.batch) },
                                    onCopyMeetingLink = { onCopyMeetingLink(summary.batch) },
                                    onShareWhatsApp = { onShareWhatsApp(summary) },
                                    onEditMeetingLink = { onEditMeetingLink(summary.batch) },
                                    onOpenSessionLog = { onOpenSessionLog(summary) },
                                    onToggleCancelled = { cancelled ->
                                        onToggleCancelled(summary.batch.id, uiState.selectedDate, cancelled)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                InteractiveMonthlyCalendarWidget(
                    uiState = uiState,
                    today = today,
                    onSelectDate = onSelectDate,
                    onShiftMonth = onShiftCalendarMonth
                )
            }

            item {
                SelectedDayHeader(
                    selectedDate = uiState.selectedDate,
                    isToday = uiState.selectedDate == today,
                    classCount = uiState.selectedDayBatches.size,
                    onCreateBatchClick = onCreateBatchClick
                )
            }

            if (uiState.selectedDayBatches.isEmpty()) {
                item {
                    EmptyDayScheduleCard(selectedDate = uiState.selectedDate)
                }
            } else {
                items(
                    items = uiState.selectedDayBatches,
                    key = { "day_batch_${it.batch.id}_${uiState.selectedDate.toIso()}" }
                ) { summary ->
                    DayBatchCard(
                        summary = summary,
                        date = uiState.selectedDate,
                        onOpenAttendance = { onOpenAttendance(summary.batch.id, uiState.selectedDate) },
                        onJoinLiveClass = { onJoinLiveClass(summary.batch) },
                        onCopyMeetingLink = { onCopyMeetingLink(summary.batch) },
                        onShareWhatsApp = { onShareWhatsApp(summary) },
                        onEditMeetingLink = { onEditMeetingLink(summary.batch) },
                        onOpenSessionLog = { onOpenSessionLog(summary) },
                        onToggleCancelled = { cancelled ->
                            onToggleCancelled(summary.batch.id, uiState.selectedDate, cancelled)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiGrid(
    uiState: TuitionUiState,
    isWideScreen: Boolean
) {
    val ext = LocalTutorColors.current
    val kpis = listOf(
        KpiSpec(
            title = "Active Students",
            value = uiState.totalActiveStudents.toString(),
            subtitle = "${uiState.batches.count { it.isActive }} batches",
            icon = Icons.Default.Groups,
            accentColor = MaterialTheme.colorScheme.primary,
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        KpiSpec(
            title = "Today's Classes",
            value = uiState.todayClassesCount.toString(),
            subtitle = CalendarDate.today().displayShort(),
            icon = Icons.Default.CalendarMonth,
            accentColor = MaterialTheme.colorScheme.secondary,
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        KpiSpec(
            title = "Attendance",
            value = "${uiState.overallAttendancePct}%",
            subtitle = "${uiState.attendanceRecords.size} logs total",
            icon = Icons.Default.CheckCircle,
            accentColor = ext.presentFg,
            containerColor = ext.presentBg
        ),
        KpiSpec(
            title = "Pending Fees",
            value = uiState.pendingFeesCount.toString(),
            subtitle = "Due: ${ExportFormatter.formatCurrency(uiState.pendingFeesAmount)}",
            icon = Icons.Default.Payments,
            accentColor = if (uiState.pendingFeesCount > 0) ext.lateFg else ext.presentFg,
            containerColor = if (uiState.pendingFeesCount > 0) ext.lateBg else ext.presentBg
        )
    )

    if (isWideScreen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            kpis.forEach { spec ->
                KpiCard(spec = spec, modifier = Modifier.weight(1f))
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(spec = kpis[0], modifier = Modifier.weight(1f))
                KpiCard(spec = kpis[1], modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(spec = kpis[2], modifier = Modifier.weight(1f))
                KpiCard(spec = kpis[3], modifier = Modifier.weight(1f))
            }
        }
    }
}

private data class KpiSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val containerColor: Color
)

@Composable
private fun KpiCard(
    spec: KpiSpec,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = modifier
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
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(spec.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = spec.title,
                        tint = spec.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            MonoMetricText(
                text = spec.value,
                color = MaterialTheme.colorScheme.onSurface,
                fontSizeSp = 24
            )
            Text(
                text = spec.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun InteractiveMonthlyCalendarWidget(
    uiState: TuitionUiState,
    today: CalendarDate,
    onSelectDate: (CalendarDate) -> Unit,
    onShiftMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTutorColors.current
    val month = uiState.calendarMonth

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_calendar_widget")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = month.displayTitle(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any day to inspect classes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onShiftMonth(-1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous month"
                        )
                    }
                    IconButton(
                        onClick = { onShiftMonth(1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next month"
                        )
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendItem("Full", ext.presentFg)
                CalendarLegendItem("Partial", ext.lateFg)
                CalendarLegendItem("Cancelled", ext.absentFg)
                CalendarLegendItem("Scheduled", MaterialTheme.colorScheme.primary)
            }

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar Grid
            val offset = month.firstDayOfWeekOffsetSunday()
            val daysInMonth = month.daysInMonth()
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
                            Spacer(modifier = Modifier.weight(1f).height(44.dp))
                        } else {
                            val cellDate = CalendarDate(month.year, month.month, dayNum)
                            val dateIso = cellDate.toIso()
                            val indicator = uiState.monthDayIndicators[dateIso] ?: CalendarDayIndicator.NONE
                            val isSelected = cellDate == uiState.selectedDate
                            val isToday = cellDate == today

                            val dotColor: Color? = when (indicator) {
                                CalendarDayIndicator.FULL_ATTENDANCE -> ext.presentFg
                                CalendarDayIndicator.PARTIAL_ATTENDANCE -> ext.lateFg
                                CalendarDayIndicator.CANCELLED -> ext.absentFg
                                CalendarDayIndicator.SCHEDULED -> MaterialTheme.colorScheme.primary
                                CalendarDayIndicator.NONE -> null
                            }
                            val cellBg = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                indicator == CalendarDayIndicator.FULL_ATTENDANCE -> ext.presentBg.copy(alpha = 0.65f)
                                indicator == CalendarDayIndicator.PARTIAL_ATTENDANCE -> ext.lateBg.copy(alpha = 0.65f)
                                indicator == CalendarDayIndicator.CANCELLED -> ext.absentBg.copy(alpha = 0.65f)
                                isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else -> Color.Transparent
                            }
                            val textColor = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isToday -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(cellBg)
                                    .then(
                                        if (isToday && !isSelected) {
                                            Modifier.border(
                                                1.5.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(12.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable { onSelectDate(cellDate) }
                                    .testTag("calendar_day_$dayNum"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = textColor
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    if (dotColor != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else dotColor)
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.height(6.dp))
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
private fun CalendarLegendItem(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedDayHeader(
    selectedDate: CalendarDate,
    isToday: Boolean,
    classCount: Int,
    onCreateBatchClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isToday) "Today's Classes" else "Classes on ${selectedDate.displayShort()}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (classCount == 0) "No classes scheduled" else "$classCount ${if (classCount == 1) "class" else "classes"} on this date",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(
            onClick = onCreateBatchClick,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("dashboard_add_batch_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Batch")
        }
    }
}

@Composable
private fun EmptyDayScheduleCard(selectedDate: CalendarDate) {
    val ext = LocalTutorColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "No classes scheduled for ${selectedDate.displayFull()}. Tap another calendar date or add a recurring batch.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun DayBatchCard(
    summary: DayBatchSummary,
    date: CalendarDate,
    onOpenAttendance: () -> Unit,
    onJoinLiveClass: () -> Unit,
    onCopyMeetingLink: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onEditMeetingLink: () -> Unit,
    onOpenSessionLog: () -> Unit,
    onToggleCancelled: (Boolean) -> Unit
) {
    val ext = LocalTutorColors.current
    val accent = batchAccentColor(summary.batch.colorIndex)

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
            // Title + Status Pill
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
                            .height(40.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accent)
                    )
                    Column {
                        Text(
                            text = summary.batch.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${summary.batch.subject} • ${summary.batch.timeSlot}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val (badgeText, badgeFg, badgeBg) = when {
                    summary.isCancelled -> Triple("Cancelled", ext.absentFg, ext.absentBg)
                    summary.markedCount == 0 -> Triple("${summary.totalStudents} Students", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                    summary.absentCount == 0 && summary.lateCount == 0 && summary.markedCount >= summary.totalStudents ->
                        Triple("Full (${summary.presentCount + summary.excusedCount}/${summary.totalStudents})", ext.presentFg, ext.presentBg)
                    else -> Triple("${summary.presentCount + summary.lateCount + summary.excusedCount}/${summary.totalStudents} Present", ext.lateFg, ext.lateBg)
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Topic & Homework Snippet
            if (summary.isCancelled) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ext.absentBg.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = summary.cancellationNote.ifBlank { "Class marked cancelled for ${date.displayShort()}." },
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.absentFg,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else if (summary.topicTaught.isNotBlank() || summary.homeworkAssigned.isNotBlank() || summary.homeworkImages.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = ext.subtleSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (summary.topicTaught.isNotBlank()) {
                            Text(
                                text = "Topic: ${summary.topicTaught}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (summary.homeworkAssigned.isNotBlank()) {
                            Text(
                                text = "HW (${summary.homeworkStatus.label}): ${summary.homeworkAssigned}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (summary.homeworkImages.isNotEmpty()) {
                            Text(
                                text = "${summary.homeworkImages.size} worksheet photo(s) attached",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Live Link Actions (when not cancelled)
            if (!summary.isCancelled) {
                LiveClassActionBar(
                    meetingLink = summary.batch.meetingLink,
                    onJoinClick = onJoinLiveClass,
                    onCopyLink = onCopyMeetingLink,
                    onShareWhatsApp = onShareWhatsApp,
                    onEditLink = onEditMeetingLink
                )
            }

            // Quick Management Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenAttendance,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("day_mark_attendance_${summary.batch.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Attendance", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenSessionLog,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("day_topic_hw_${summary.batch.id}"),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Topic / HW", maxLines = 1)
                }
                IconButton(
                    onClick = { onToggleCancelled(!summary.isCancelled) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .border(1.dp, ext.cardBorder, RoundedCornerShape(12.dp))
                        .testTag("day_cancel_toggle_${summary.batch.id}")
                ) {
                    Icon(
                        imageVector = if (summary.isCancelled) Icons.Default.Restore else Icons.Default.Cancel,
                        contentDescription = if (summary.isCancelled) "Restore class" else "Cancel class",
                        tint = if (summary.isCancelled) MaterialTheme.colorScheme.primary else ext.absentFg
                    )
                }
            }
        }
    }
}
