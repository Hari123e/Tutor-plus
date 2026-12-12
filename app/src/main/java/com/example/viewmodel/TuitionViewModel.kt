package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.auth.TutorAuthStore
import com.example.data.backup.RestoreSummary
import com.example.data.cloud.CloudClassroomState
import com.example.data.cloud.CloudEnrollment
import com.example.data.cloud.CloudSubmission
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.friendlyFirestoreMessage
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.BatchEntity
import com.example.data.local.FeeRecordEntity
import com.example.data.local.FeeStatus
import com.example.data.local.HomeworkStatus
import com.example.data.local.HomeworkSubmissionEntity
import com.example.data.local.SessionLogEntity
import com.example.data.local.StudentEntity
import com.example.data.repository.TuitionRepository
import com.example.util.CalendarDate
import com.example.util.DayOfWeekHelper
import com.example.util.ExportFormatter
import com.example.util.YearMonthKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppMode {
    TUTOR,
    STUDENT
}

enum class TutorTab(val label: String) {
    DASHBOARD("Dashboard"),
    ATTENDANCE("Attendance"),
    BATCHES("Batches"),
    STUDENTS("Students"),
    REPORTS("Reports")
}

enum class CalendarDayIndicator {
    NONE,
    FULL_ATTENDANCE,    // Green
    PARTIAL_ATTENDANCE, // Yellow / Amber
    CANCELLED,          // Red
    SCHEDULED           // Upcoming / scheduled with no records yet
}

enum class FeeFilter(val label: String) {
    ALL("All"),
    PAID("Paid"),
    PENDING("Pending"),
    OVERDUE("Overdue")
}

data class DayBatchSummary(
    val batch: BatchEntity,
    val totalStudents: Int,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int,
    val excusedCount: Int,
    val isCancelled: Boolean,
    val cancellationNote: String,
    val topicTaught: String,
    val homeworkAssigned: String,
    val homeworkStatus: HomeworkStatus,
    val homeworkImageBase64: String = "",
    val homeworkImageOriginalKb: Int = 0,
    val homeworkImageCompressedKb: Int = 0,
    val homeworkImageCleared: Boolean = false
) {
    val markedCount: Int get() = presentCount + lateCount + absentCount + excusedCount
}

data class StudentFeeItem(
    val student: StudentEntity,
    val batch: BatchEntity?,
    val feeStatus: FeeStatus,
    val feeAmount: Double,
    val paidDateIso: String?,
    val overallAttendancePct: Int,
    val totalMarkedClasses: Int
)

data class StudentHistoryDetail(
    val student: StudentEntity,
    val batch: BatchEntity?,
    val month: YearMonthKey,
    val dayStatusMap: Map<String, AttendanceStatus>,
    val cancelledDates: Set<String>,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int,
    val excusedCount: Int,
    val overallPercentage: Int,
    val currentFeeStatus: FeeStatus,
    val currentFeeAmount: Double
)

data class TuitionUiState(
    val appMode: AppMode = AppMode.TUTOR,
    val activeTab: TutorTab = TutorTab.DASHBOARD,
    val batches: List<BatchEntity> = emptyList(),
    val students: List<StudentEntity> = emptyList(),
    val attendanceRecords: List<AttendanceEntity> = emptyList(),
    val sessionLogs: List<SessionLogEntity> = emptyList(),
    val homeworkSubmissions: List<HomeworkSubmissionEntity> = emptyList(),
    val feeRecords: List<FeeRecordEntity> = emptyList(),

    // Homework image storage tracking
    val homeworkStorageUsedKb: Int = 0,
    val clearableCheckedKb: Int = 0,

    // KPI Metrics
    val totalActiveStudents: Int = 0,
    val todayClassesCount: Int = 0,
    val overallAttendancePct: Int = 0,
    val pendingFeesCount: Int = 0,
    val pendingFeesAmount: Double = 0.0,

    // Dashboard Calendar
    val calendarMonth: YearMonthKey = YearMonthKey.current(),
    val selectedDate: CalendarDate = CalendarDate.today(),
    val monthDayIndicators: Map<String, CalendarDayIndicator> = emptyMap(),
    val selectedDayBatches: List<DayBatchSummary> = emptyList(),
    val todayBatches: List<DayBatchSummary> = emptyList(),

    // Attendance tab
    val attendanceBatchId: Long? = null,
    val attendanceDate: CalendarDate = CalendarDate.today(),

    // Students & Fee Tracker
    val feeMonth: YearMonthKey = YearMonthKey.current(),
    val feeFilter: FeeFilter = FeeFilter.ALL,
    val studentSearchQuery: String = "",
    val studentBatchFilterId: Long? = null,
    val studentFeeItems: List<StudentFeeItem> = emptyList(),

    // Student Profile & Personal Calendar Sheet
    val inspectedStudentId: Long? = null,
    val studentHistoryMonth: YearMonthKey = YearMonthKey.current(),
    val inspectedStudentDetail: StudentHistoryDetail? = null,

    // Student Join Mode & Auth
    val portalStudentId: Long? = null,
    val loggedInStudentId: Long? = null,
    val studentLoginMatches: List<StudentEntity> = emptyList(),
    val studentLoginError: String? = null,

    // Tutor ID & Password Auth
    val isTutorConfigured: Boolean = false,
    val configuredTutorId: String? = null,
    val isTutorAuthenticated: Boolean = false,
    val tutorAuthError: String? = null,

    // Cloud Sync (Firebase Firestore across Tutor & Student phones)
    val cloudAcademyCode: String? = null,
    val cloudMemberCount: Int = 0,
    val cloudSubmissions: List<CloudSubmission> = emptyList(),
    val cloudEnrollments: List<CloudEnrollment> = emptyList(),
    val joinedCloudState: CloudClassroomState? = null,
    val cloudStudentName: String = "",
    val cloudJoinError: String? = null,
    val isCloudBusy: Boolean = false
)

private data class NavFilterParams(
    val appMode: AppMode,
    val activeTab: TutorTab,
    val calendarMonth: YearMonthKey,
    val selectedDate: CalendarDate,
    val attendanceBatchId: Long?,
    val attendanceDate: CalendarDate,
    val feeMonth: YearMonthKey,
    val feeFilter: FeeFilter,
    val studentSearchQuery: String,
    val studentBatchFilterId: Long?,
    val inspectedStudentId: Long?,
    val studentHistoryMonth: YearMonthKey,
    val portalStudentId: Long?,
    val loggedInStudentId: Long?,
    val studentLoginMatches: List<StudentEntity>,
    val studentLoginError: String?,
    val isTutorConfigured: Boolean,
    val configuredTutorId: String?,
    val isTutorAuthenticated: Boolean,
    val tutorAuthError: String?,
    val cloudJoinError: String?,
    val isCloudBusy: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class TuitionViewModel(
    application: Application,
    private val userUid: String,
    private val cloudRepo: CloudSyncRepository
) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val repository = TuitionRepository(db)
    private val authStore = TutorAuthStore(application)

    private val joinedAcademyIdFlow = MutableStateFlow(cloudRepo.getSavedJoinedAcademyId(userUid))

    private val navParams = MutableStateFlow(
        NavFilterParams(
            appMode = if (cloudRepo.getSavedJoinedAcademyId(userUid) != null) AppMode.STUDENT else AppMode.TUTOR,
            activeTab = TutorTab.DASHBOARD,
            calendarMonth = YearMonthKey.current(),
            selectedDate = CalendarDate.today(),
            attendanceBatchId = null,
            attendanceDate = CalendarDate.today(),
            feeMonth = YearMonthKey.current(),
            feeFilter = FeeFilter.ALL,
            studentSearchQuery = "",
            studentBatchFilterId = null,
            inspectedStudentId = null,
            studentHistoryMonth = YearMonthKey.current(),
            portalStudentId = null,
            loggedInStudentId = null,
            studentLoginMatches = emptyList(),
            studentLoginError = null,
            isTutorConfigured = authStore.isConfigured(),
            configuredTutorId = authStore.getConfiguredTutorId(),
            isTutorAuthenticated = false,
            tutorAuthError = null,
            cloudJoinError = null,
            isCloudBusy = false
        )
    )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val ownedAcademyFlow = cloudRepo.observeOwnedAcademy(userUid)

    private val tutorCloudStateFlow = ownedAcademyFlow.flatMapLatest { academy ->
        if (academy == null) flowOf(CloudClassroomState())
        else cloudRepo.observeTutorWorkspace(userUid, academy.id)
    }

    private val studentCloudStateFlow = joinedAcademyIdFlow.flatMapLatest { academyId ->
        if (academyId.isNullOrBlank()) flowOf<CloudClassroomState?>(null)
        else cloudRepo.observeStudentJoinedClassroom(userUid, academyId)
    }

    private val coreDbSnapshot = combine(
        repository.allBatches,
        repository.allStudents,
        repository.allAttendance,
        repository.allSessionLogs,
        repository.allFeeRecords
    ) { batches, students, attendance, logs, fees ->
        DbSnapshot(batches, students, attendance, logs, emptyList(), fees)
    }

    private val dbSnapshot = combine(
        coreDbSnapshot,
        repository.allHomeworkSubmissions
    ) { core, submissions ->
        core.copy(submissions = submissions)
    }

    val uiState: StateFlow<TuitionUiState> = combine(
        dbSnapshot,
        navParams,
        tutorCloudStateFlow,
        studentCloudStateFlow
    ) { snap, params, tutorCloud, studentCloud ->
        buildUiState(snap, params, tutorCloud, studentCloud)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TuitionUiState()
    )

    private val autoLinkedUids = mutableSetOf<String>()

    init {
        // Automatically link joined cloud student accounts matching Tutor's enrolled student names
        viewModelScope.launch {
            combine(tutorCloudStateFlow, dbSnapshot) { cloud, snap -> cloud to snap }
                .collect { (cloud, snap) ->
                    val academy = cloud.ownedAcademy ?: return@collect
                    for (enrollment in cloud.cloudEnrollments) {
                        if (enrollment.linkedStudentId.isBlank() &&
                            enrollment.studentUid.isNotBlank() &&
                            enrollment.studentUid !in autoLinkedUids
                        ) {
                            val match = snap.students.firstOrNull { st ->
                                st.isActive && st.name.trim().equals(enrollment.studentName.trim(), ignoreCase = true)
                            }
                            if (match != null) {
                                autoLinkedUids.add(enrollment.studentUid)
                                cloudRepo.linkEnrollmentToStudent(
                                    academyId = academy.id,
                                    studentUid = enrollment.studentUid,
                                    localStudentId = match.id,
                                    attendanceForStudent = snap.attendance.filter { it.studentId == match.id },
                                    feesForStudent = snap.fees.filter { it.studentId == match.id }
                                )
                            }
                        }
                    }
                }
        }
    }

    private data class DbSnapshot(
        val batches: List<BatchEntity>,
        val students: List<StudentEntity>,
        val attendance: List<AttendanceEntity>,
        val logs: List<SessionLogEntity>,
        val submissions: List<HomeworkSubmissionEntity>,
        val fees: List<FeeRecordEntity>
    )

    private fun buildUiState(
        snap: DbSnapshot,
        params: NavFilterParams,
        tutorCloud: CloudClassroomState,
        studentCloud: CloudClassroomState?
    ): TuitionUiState {
        val today = CalendarDate.today()
        val activeBatches = snap.batches.filter { it.isActive }
        val activeStudents = snap.students.filter { it.isActive }
        val batchById = snap.batches.associateBy { it.id }

        val totalMarked = snap.attendance.size
        val totalAttended = snap.attendance.count {
            val s = AttendanceStatus.fromString(it.status)
            s == AttendanceStatus.PRESENT || s == AttendanceStatus.LATE || s == AttendanceStatus.EXCUSED
        }
        val overallPct = if (totalMarked > 0) (totalAttended * 100) / totalMarked else 0

        val currentMonthKey = params.feeMonth.toKey()
        val feeByStudentForMonth = snap.fees
            .filter { it.monthKey == currentMonthKey }
            .associateBy { it.studentId }

        var pendingCount = 0
        var pendingAmount = 0.0
        for (student in activeStudents) {
            val rec = feeByStudentForMonth[student.id]
            val status = rec?.let { FeeStatus.fromString(it.status) } ?: FeeStatus.PENDING
            val amount = rec?.amount ?: student.monthlyFee
            if (status == FeeStatus.PENDING || status == FeeStatus.OVERDUE) {
                pendingCount++
                pendingAmount += amount
            }
        }

        val todayBatches = buildDayBatches(
            date = today,
            batches = activeBatches,
            students = activeStudents,
            attendance = snap.attendance,
            logs = snap.logs
        )
        val todayActiveCount = todayBatches.count { !it.isCancelled }

        val monthIndicators = buildMonthIndicators(
            month = params.calendarMonth,
            today = today,
            batches = activeBatches,
            students = activeStudents,
            attendance = snap.attendance,
            logs = snap.logs
        )

        val selectedDayBatches = buildDayBatches(
            date = params.selectedDate,
            batches = activeBatches,
            students = activeStudents,
            attendance = snap.attendance,
            logs = snap.logs
        )

        val effectiveAttendanceBatchId = params.attendanceBatchId
            ?.takeIf { id -> snap.batches.any { it.id == id } }
            ?: activeBatches.firstOrNull()?.id

        val studentFeeItems = activeStudents.map { student ->
            val batch = batchById[student.batchId]
            val feeRec = feeByStudentForMonth[student.id]
            val feeStatus = feeRec?.let { FeeStatus.fromString(it.status) } ?: FeeStatus.PENDING
            val feeAmt = feeRec?.amount ?: student.monthlyFee
            val sAttendance = snap.attendance.filter { it.studentId == student.id }
            val sAttended = sAttendance.count {
                val st = AttendanceStatus.fromString(it.status)
                st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE || st == AttendanceStatus.EXCUSED
            }
            val sPct = if (sAttendance.isNotEmpty()) (sAttended * 100) / sAttendance.size else 0
            StudentFeeItem(
                student = student,
                batch = batch,
                feeStatus = feeStatus,
                feeAmount = feeAmt,
                paidDateIso = feeRec?.paidDateIso,
                overallAttendancePct = sPct,
                totalMarkedClasses = sAttendance.size
            )
        }.filter { item ->
            val matchesFilter = when (params.feeFilter) {
                FeeFilter.ALL -> true
                FeeFilter.PAID -> item.feeStatus == FeeStatus.PAID
                FeeFilter.PENDING -> item.feeStatus == FeeStatus.PENDING
                FeeFilter.OVERDUE -> item.feeStatus == FeeStatus.OVERDUE
            }
            val matchesBatch = params.studentBatchFilterId == null ||
                item.student.batchId == params.studentBatchFilterId
            val query = params.studentSearchQuery.trim()
            val matchesQuery = query.isEmpty() ||
                item.student.name.contains(query, ignoreCase = true) ||
                (item.batch?.name?.contains(query, ignoreCase = true) == true)
            matchesFilter && matchesBatch && matchesQuery
        }

        val inspectedDetail = params.inspectedStudentId?.let { sId ->
            snap.students.firstOrNull { it.id == sId }?.let { student ->
                val batch = batchById[student.batchId]
                val monthPrefix = params.studentHistoryMonth.toKey()
                val studentAllRecords = snap.attendance.filter { it.studentId == student.id }
                val monthDayStatus = studentAllRecords
                    .filter { it.dateIso.startsWith(monthPrefix) }
                    .associate { it.dateIso to AttendanceStatus.fromString(it.status) }
                val cancelledDates = snap.logs
                    .filter { it.batchId == student.batchId && it.dateIso.startsWith(monthPrefix) && it.isCancelled }
                    .map { it.dateIso }
                    .toSet()

                val p = studentAllRecords.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.PRESENT }
                val l = studentAllRecords.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.LATE }
                val a = studentAllRecords.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.ABSENT }
                val e = studentAllRecords.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.EXCUSED }
                val total = studentAllRecords.size
                val pct = if (total > 0) ((p + l + e) * 100) / total else 0

                val feeRec = feeByStudentForMonth[student.id]
                val fStatus = feeRec?.let { FeeStatus.fromString(it.status) } ?: FeeStatus.PENDING
                val fAmt = feeRec?.amount ?: student.monthlyFee

                StudentHistoryDetail(
                    student = student,
                    batch = batch,
                    month = params.studentHistoryMonth,
                    dayStatusMap = monthDayStatus,
                    cancelledDates = cancelledDates,
                    presentCount = p,
                    lateCount = l,
                    absentCount = a,
                    excusedCount = e,
                    overallPercentage = pct,
                    currentFeeStatus = fStatus,
                    currentFeeAmount = fAmt
                )
            }
        }

        val logImagesKb = snap.logs.sumOf { if (it.homeworkImageBase64.isNotBlank()) it.homeworkImageCompressedKb else 0 }
        val submissionImagesKb = snap.submissions.sumOf { if (it.answerImageBase64.isNotBlank()) it.imageCompressedKb else 0 }
        val cloudSubmissionKb = tutorCloud.cloudSubmissions.sumOf {
            if (it.answerImageBase64.isNotBlank()) it.imageCompressedKb else 0
        }
        val clearableLogKb = snap.logs
            .filter { HomeworkStatus.fromString(it.homeworkStatus) == HomeworkStatus.COMPLETED && it.homeworkImageBase64.isNotBlank() }
            .sumOf { it.homeworkImageCompressedKb }
        val clearableSubKb = snap.submissions
            .filter { it.isChecked && it.answerImageBase64.isNotBlank() }
            .sumOf { it.imageCompressedKb }
        val clearableCloudSubKb = tutorCloud.cloudSubmissions
            .filter { it.checked && it.answerImageBase64.isNotBlank() }
            .sumOf { it.imageCompressedKb }

        return TuitionUiState(
            appMode = params.appMode,
            activeTab = params.activeTab,
            batches = snap.batches,
            students = snap.students,
            attendanceRecords = snap.attendance,
            sessionLogs = snap.logs,
            homeworkSubmissions = snap.submissions,
            feeRecords = snap.fees,
            homeworkStorageUsedKb = logImagesKb + submissionImagesKb + cloudSubmissionKb,
            clearableCheckedKb = clearableLogKb + clearableSubKb + clearableCloudSubKb,
            totalActiveStudents = activeStudents.size,
            todayClassesCount = todayActiveCount,
            overallAttendancePct = overallPct,
            pendingFeesCount = pendingCount,
            pendingFeesAmount = pendingAmount,
            calendarMonth = params.calendarMonth,
            selectedDate = params.selectedDate,
            monthDayIndicators = monthIndicators,
            selectedDayBatches = selectedDayBatches,
            todayBatches = todayBatches,
            attendanceBatchId = effectiveAttendanceBatchId,
            attendanceDate = params.attendanceDate,
            feeMonth = params.feeMonth,
            feeFilter = params.feeFilter,
            studentSearchQuery = params.studentSearchQuery,
            studentBatchFilterId = params.studentBatchFilterId,
            studentFeeItems = studentFeeItems,
            inspectedStudentId = params.inspectedStudentId,
            studentHistoryMonth = params.studentHistoryMonth,
            inspectedStudentDetail = inspectedDetail,
            portalStudentId = params.portalStudentId ?: activeStudents.firstOrNull()?.id,
            loggedInStudentId = params.loggedInStudentId?.takeIf { id -> activeStudents.any { it.id == id } },
            studentLoginMatches = params.studentLoginMatches,
            studentLoginError = params.studentLoginError,
            isTutorConfigured = params.isTutorConfigured,
            configuredTutorId = params.configuredTutorId,
            isTutorAuthenticated = params.isTutorAuthenticated,
            tutorAuthError = params.tutorAuthError,
            cloudAcademyCode = tutorCloud.ownedAcademy?.id,
            cloudMemberCount = tutorCloud.ownedAcademy?.memberUids?.size ?: 0,
            cloudSubmissions = tutorCloud.cloudSubmissions,
            cloudEnrollments = tutorCloud.cloudEnrollments,
            joinedCloudState = studentCloud,
            cloudStudentName = cloudRepo.getSavedJoinedStudentName(userUid),
            cloudJoinError = params.cloudJoinError,
            isCloudBusy = params.isCloudBusy
        )
    }

    private fun buildDayBatches(
        date: CalendarDate,
        batches: List<BatchEntity>,
        students: List<StudentEntity>,
        attendance: List<AttendanceEntity>,
        logs: List<SessionLogEntity>
    ): List<DayBatchSummary> {
        val dateIso = date.toIso()
        val dayCode = date.dayOfWeekCode()
        val dayAttendance = attendance.filter { it.dateIso == dateIso }
        val dayLogs = logs.filter { it.dateIso == dateIso }.associateBy { it.batchId }

        val relevantBatches = batches.filter { batch ->
            val scheduled = dayCode in DayOfWeekHelper.parseCsv(batch.daysCsv)
            val hasLog = dayLogs.containsKey(batch.id)
            val hasAtt = dayAttendance.any { it.batchId == batch.id }
            scheduled || hasLog || hasAtt
        }

        return relevantBatches.map { batch ->
            val batchStudents = students.filter { it.batchId == batch.id }
            val batchAtt = dayAttendance.filter { it.batchId == batch.id }
            val log = dayLogs[batch.id]
            val p = batchAtt.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.PRESENT }
            val l = batchAtt.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.LATE }
            val a = batchAtt.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.ABSENT }
            val e = batchAtt.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.EXCUSED }

            DayBatchSummary(
                batch = batch,
                totalStudents = batchStudents.size,
                presentCount = p,
                lateCount = l,
                absentCount = a,
                excusedCount = e,
                isCancelled = log?.isCancelled == true,
                cancellationNote = log?.cancellationNote ?: "",
                topicTaught = log?.topicTaught ?: "",
                homeworkAssigned = log?.homeworkAssigned ?: "",
                homeworkStatus = log?.let { HomeworkStatus.fromString(it.homeworkStatus) } ?: HomeworkStatus.NONE,
                homeworkImageBase64 = log?.homeworkImageBase64 ?: "",
                homeworkImageOriginalKb = log?.homeworkImageOriginalKb ?: 0,
                homeworkImageCompressedKb = log?.homeworkImageCompressedKb ?: 0,
                homeworkImageCleared = log?.homeworkImageCleared ?: false
            )
        }
    }

    private fun buildMonthIndicators(
        month: YearMonthKey,
        today: CalendarDate,
        batches: List<BatchEntity>,
        students: List<StudentEntity>,
        attendance: List<AttendanceEntity>,
        logs: List<SessionLogEntity>
    ): Map<String, CalendarDayIndicator> {
        val result = mutableMapOf<String, CalendarDayIndicator>()
        val monthPrefix = month.toKey()
        val monthAtt = attendance.filter { it.dateIso.startsWith(monthPrefix) }.groupBy { it.dateIso }
        val monthLogs = logs.filter { it.dateIso.startsWith(monthPrefix) }.groupBy { it.dateIso }

        for (date in month.allDates()) {
            val dateIso = date.toIso()
            val dayLogs = monthLogs[dateIso].orEmpty()
            val dayAtt = monthAtt[dateIso].orEmpty()
            val dayCode = date.dayOfWeekCode()
            val scheduledBatches = batches.filter { dayCode in DayOfWeekHelper.parseCsv(it.daysCsv) }

            if (dayAtt.isEmpty() && dayLogs.isEmpty()) {
                if (scheduledBatches.isNotEmpty() && date >= today) {
                    result[dateIso] = CalendarDayIndicator.SCHEDULED
                }
                continue
            }

            val anyCancelled = dayLogs.any { it.isCancelled }
            val allCancelled = dayLogs.isNotEmpty() &&
                dayLogs.all { it.isCancelled } &&
                dayAtt.isEmpty() &&
                scheduledBatches.all { b -> dayLogs.any { it.batchId == b.id && it.isCancelled } }

            if (allCancelled) {
                result[dateIso] = CalendarDayIndicator.CANCELLED
                continue
            }

            if (dayAtt.isEmpty()) {
                result[dateIso] = if (anyCancelled) CalendarDayIndicator.CANCELLED else CalendarDayIndicator.PARTIAL_ATTENDANCE
                continue
            }

            val hasAbsent = dayAtt.any { AttendanceStatus.fromString(it.status) == AttendanceStatus.ABSENT }
            val hasLate = dayAtt.any { AttendanceStatus.fromString(it.status) == AttendanceStatus.LATE }

            val markedBatchIds = dayAtt.map { it.batchId }.toSet()
            val expectedCount = markedBatchIds.sumOf { bId -> students.count { it.batchId == bId } }
            val allAccounted = dayAtt.size >= expectedCount && expectedCount > 0

            result[dateIso] = when {
                anyCancelled -> CalendarDayIndicator.PARTIAL_ATTENDANCE
                !hasAbsent && !hasLate && allAccounted -> CalendarDayIndicator.FULL_ATTENDANCE
                dayAtt.none { AttendanceStatus.fromString(it.status) != AttendanceStatus.ABSENT } -> CalendarDayIndicator.CANCELLED
                else -> CalendarDayIndicator.PARTIAL_ATTENDANCE
            }
        }
        return result
    }

    // --- Navigation & Mode Actions ---

    fun setAppMode(mode: AppMode) {
        navParams.update { current ->
            if (mode == AppMode.STUDENT && current.appMode == AppMode.TUTOR) {
                current.copy(
                    appMode = AppMode.STUDENT,
                    isTutorAuthenticated = false,
                    tutorAuthError = null,
                    studentLoginError = null,
                    cloudJoinError = null
                )
            } else {
                current.copy(
                    appMode = mode,
                    tutorAuthError = null,
                    studentLoginError = null,
                    cloudJoinError = null
                )
            }
        }
    }

    fun setupTutorCredentials(tutorId: String, password: String, confirmPassword: String) {
        val cleanId = tutorId.trim()
        if (cleanId.isEmpty()) {
            navParams.update { it.copy(tutorAuthError = "Please enter a Tutor ID.") }
            return
        }
        if (password.length < 4) {
            navParams.update { it.copy(tutorAuthError = "Password must be at least 4 characters.") }
            return
        }
        if (password != confirmPassword) {
            navParams.update { it.copy(tutorAuthError = "Passwords do not match.") }
            return
        }
        authStore.saveCredentials(cleanId, password)
        navParams.update {
            it.copy(
                isTutorConfigured = true,
                configuredTutorId = cleanId,
                isTutorAuthenticated = true,
                tutorAuthError = null
            )
        }
        _events.tryEmit("Tutor ID created & signed in")
        syncWorkspaceToCloud(quiet = false)
    }

    fun loginTutor(tutorId: String, password: String) {
        if (tutorId.isBlank() || password.isBlank()) {
            navParams.update { it.copy(tutorAuthError = "Enter both Tutor ID and Password.") }
            return
        }
        if (authStore.verifyCredentials(tutorId, password)) {
            navParams.update {
                it.copy(
                    isTutorAuthenticated = true,
                    tutorAuthError = null,
                    loggedInStudentId = null,
                    studentLoginMatches = emptyList()
                )
            }
            _events.tryEmit("Signed in as Tutor")
            syncWorkspaceToCloud(quiet = true)
        } else {
            navParams.update { it.copy(tutorAuthError = "Invalid Tutor ID or Password.") }
        }
    }

    fun updateTutorCredentials(currentPassword: String, newTutorId: String, newPassword: String) {
        val currentId = authStore.getConfiguredTutorId() ?: ""
        if (!authStore.verifyCredentials(currentId, currentPassword)) {
            _events.tryEmit("Current password is incorrect")
            return
        }
        val cleanId = newTutorId.trim()
        if (cleanId.isEmpty() || newPassword.length < 4) {
            _events.tryEmit("Enter a valid Tutor ID and 4+ character password")
            return
        }
        authStore.saveCredentials(cleanId, newPassword)
        navParams.update {
            it.copy(
                isTutorConfigured = true,
                configuredTutorId = cleanId,
                tutorAuthError = null
            )
        }
        _events.tryEmit("Tutor ID & password updated")
    }

    fun lockTutorSession() {
        navParams.update {
            it.copy(
                isTutorAuthenticated = false,
                tutorAuthError = null
            )
        }
        _events.tryEmit("Tutor workspace locked")
    }

    fun loginStudentByName(rawName: String) {
        val query = rawName.trim()
        if (query.isEmpty()) {
            navParams.update {
                it.copy(studentLoginError = "Please enter your name to sign in.", studentLoginMatches = emptyList())
            }
            return
        }
        val activeStudents = uiState.value.students.filter { it.isActive }
        if (activeStudents.isEmpty()) {
            navParams.update {
                it.copy(
                    studentLoginError = "No local students yet. Enter your Tutor's Academy Code above to sync from Cloud.",
                    studentLoginMatches = emptyList()
                )
            }
            return
        }
        val exactMatches = activeStudents.filter { it.name.trim().equals(query, ignoreCase = true) }
        val matches = if (exactMatches.isNotEmpty()) {
            exactMatches
        } else {
            activeStudents.filter { it.name.contains(query, ignoreCase = true) }
        }

        when {
            matches.isEmpty() -> {
                navParams.update {
                    it.copy(
                        studentLoginError = "No student found matching \"$query\". Check spelling or use Academy Code.",
                        studentLoginMatches = emptyList()
                    )
                }
            }
            matches.size == 1 -> {
                val student = matches.first()
                navParams.update {
                    it.copy(
                        loggedInStudentId = student.id,
                        portalStudentId = student.id,
                        studentLoginMatches = emptyList(),
                        studentLoginError = null
                    )
                }
            }
            else -> {
                navParams.update {
                    it.copy(
                        studentLoginMatches = matches,
                        studentLoginError = null
                    )
                }
            }
        }
    }

    fun selectMatchedStudent(studentId: Long) {
        navParams.update {
            it.copy(
                loggedInStudentId = studentId,
                portalStudentId = studentId,
                studentLoginMatches = emptyList(),
                studentLoginError = null
            )
        }
    }

    fun logoutStudent() {
        navParams.update {
            it.copy(
                loggedInStudentId = null,
                studentLoginMatches = emptyList(),
                studentLoginError = null
            )
        }
    }

    // --- Cloud Sync Actions ---

    fun syncWorkspaceToCloud(quiet: Boolean = false) {
        viewModelScope.launch {
            navParams.update { it.copy(isCloudBusy = true) }
            val tutorName = authStore.getConfiguredTutorId()?.takeIf { it.isNotBlank() } ?: "Bindu"
            val academyResult = cloudRepo.ensureOrCreateTutorAcademy("Bindu's Academy", tutorName)
            academyResult.fold(
                onSuccess = { academy ->
                    val state = uiState.value
                    val linkedMap = linkedUidByStudentDocId(state.cloudEnrollments)
                    val syncRes = cloudRepo.syncFullLocalWorkspaceToCloud(
                        academyId = academy.id,
                        batches = state.batches,
                        students = state.students,
                        attendance = state.attendanceRecords,
                        logs = state.sessionLogs,
                        fees = state.feeRecords,
                        existingLinkedUids = linkedMap
                    )
                    syncRes.onFailure { err ->
                        _events.tryEmit(err.friendlyFirestoreMessage("Cloud sync failed"))
                    }
                    if (!quiet && syncRes.isSuccess) {
                        _events.tryEmit("Cloud synced! Academy Code: ${academy.id}")
                    }
                },
                onFailure = { err ->
                    _events.tryEmit(err.friendlyFirestoreMessage("Could not enable Cloud Academy"))
                }
            )
            navParams.update { it.copy(isCloudBusy = false) }
        }
    }

    fun joinCloudAcademy(code: String, studentName: String) {
        viewModelScope.launch {
            navParams.update { it.copy(isCloudBusy = true, cloudJoinError = null) }
            val res = cloudRepo.joinAcademyByCode(code, studentName)
            res.fold(
                onSuccess = { academy ->
                    joinedAcademyIdFlow.value = academy.id
                    navParams.update { it.copy(isCloudBusy = false, cloudJoinError = null) }
                    _events.tryEmit("Joined ${academy.academyName} (${academy.id})")
                },
                onFailure = { err ->
                    navParams.update {
                        it.copy(
                            isCloudBusy = false,
                            cloudJoinError = err.friendlyFirestoreMessage("Could not join academy")
                        )
                    }
                }
            )
        }
    }

    fun leaveCloudAcademy() {
        val currentCode = joinedAcademyIdFlow.value ?: return
        viewModelScope.launch {
            cloudRepo.leaveJoinedAcademy(currentCode)
            joinedAcademyIdFlow.value = null
            navParams.update { it.copy(cloudJoinError = null) }
            _events.tryEmit("Left Cloud Academy")
        }
    }

    fun submitCloudHomeworkAnswer(
        sessionLogId: String,
        answerText: String,
        answerImageBase64: String,
        imageOriginalKb: Int,
        imageCompressedKb: Int
    ) {
        val cloudState = uiState.value.joinedCloudState ?: return
        val academy = cloudState.joinedAcademy ?: return
        val studentName = uiState.value.cloudStudentName.ifBlank {
            cloudState.cloudStudents.firstOrNull()?.name ?: "Student"
        }
        val linkedStudentId = cloudState.cloudStudents.firstOrNull()?.id ?: ""
        viewModelScope.launch {
            navParams.update { it.copy(isCloudBusy = true) }
            val res = cloudRepo.submitCloudHomeworkAnswer(
                academyId = academy.id,
                ownerUid = academy.ownerUid,
                sessionLogId = sessionLogId,
                studentName = studentName,
                linkedStudentId = linkedStudentId,
                answerText = answerText,
                answerImageBase64 = answerImageBase64,
                imageOriginalKb = imageOriginalKb,
                imageCompressedKb = imageCompressedKb
            )
            navParams.update { it.copy(isCloudBusy = false) }
            res.fold(
                onSuccess = { _events.tryEmit("Answer uploaded to Cloud") },
                onFailure = { err -> _events.tryEmit(err.friendlyFirestoreMessage("Failed to submit answer")) }
            )
        }
    }

    fun markCloudSubmissionChecked(
        submissionId: String,
        tutorRemark: String,
        clearImageNow: Boolean
    ) {
        val academyId = uiState.value.cloudAcademyCode ?: return
        viewModelScope.launch {
            val res = cloudRepo.markCloudSubmissionCheckedAndClear(
                academyId = academyId,
                submissionId = submissionId,
                tutorRemark = tutorRemark,
                clearImageNow = clearImageNow
            )
            res.fold(
                onSuccess = {
                    _events.tryEmit(
                        if (clearImageNow) "Checked & cloud image cleared"
                        else "Submission marked checked"
                    )
                },
                onFailure = { err -> _events.tryEmit(err.friendlyFirestoreMessage("Update failed")) }
            )
        }
    }

    fun linkCloudEnrollmentManually(enrollment: CloudEnrollment, student: StudentEntity) {
        val academyId = uiState.value.cloudAcademyCode ?: return
        viewModelScope.launch {
            val state = uiState.value
            val res = cloudRepo.linkEnrollmentToStudent(
                academyId = academyId,
                studentUid = enrollment.studentUid,
                localStudentId = student.id,
                attendanceForStudent = state.attendanceRecords.filter { it.studentId == student.id },
                feesForStudent = state.feeRecords.filter { it.studentId == student.id }
            )
            res.fold(
                onSuccess = { _events.tryEmit("Linked ${enrollment.studentName} to ${student.name}") },
                onFailure = { err -> _events.tryEmit(err.friendlyFirestoreMessage("Could not link student")) }
            )
        }
    }

    private fun linkedUidByStudentDocId(enrollments: List<CloudEnrollment>): Map<String, String> {
        return enrollments
            .filter { it.linkedStudentId.isNotBlank() && it.studentUid.isNotBlank() }
            .associate { it.linkedStudentId to it.studentUid }
    }

    private fun linkedUidForLocalStudent(localStudentId: Long): String {
        val targetDocId = "s_$localStudentId"
        return uiState.value.cloudEnrollments
            .firstOrNull { it.linkedStudentId == targetDocId }
            ?.studentUid ?: ""
    }

    fun setActiveTab(tab: TutorTab) {
        navParams.update { it.copy(activeTab = tab) }
    }

    fun selectCalendarDate(date: CalendarDate) {
        navParams.update { it.copy(selectedDate = date, calendarMonth = date.toYearMonth()) }
    }

    fun shiftCalendarMonth(delta: Int) {
        navParams.update { it.copy(calendarMonth = it.calendarMonth.plusMonths(delta)) }
    }

    fun openAttendanceFor(batchId: Long, date: CalendarDate) {
        navParams.update {
            it.copy(
                appMode = AppMode.TUTOR,
                activeTab = TutorTab.ATTENDANCE,
                attendanceBatchId = batchId,
                attendanceDate = date
            )
        }
    }

    fun setAttendanceBatch(batchId: Long) {
        navParams.update { it.copy(attendanceBatchId = batchId) }
    }

    fun setAttendanceDate(date: CalendarDate) {
        navParams.update { it.copy(attendanceDate = date) }
    }

    fun setFeeMonth(month: YearMonthKey) {
        navParams.update { it.copy(feeMonth = month) }
    }

    fun shiftFeeMonth(delta: Int) {
        navParams.update { it.copy(feeMonth = it.feeMonth.plusMonths(delta)) }
    }

    fun setFeeFilter(filter: FeeFilter) {
        navParams.update { it.copy(feeFilter = filter) }
    }

    fun setStudentSearchQuery(query: String) {
        navParams.update { it.copy(studentSearchQuery = query) }
    }

    fun setStudentBatchFilter(batchId: Long?) {
        navParams.update { it.copy(studentBatchFilterId = batchId) }
    }

    fun openStudentHistory(studentId: Long) {
        navParams.update {
            it.copy(
                inspectedStudentId = studentId,
                studentHistoryMonth = it.calendarMonth
            )
        }
    }

    fun closeStudentHistory() {
        navParams.update { it.copy(inspectedStudentId = null) }
    }

    fun shiftStudentHistoryMonth(delta: Int) {
        navParams.update { it.copy(studentHistoryMonth = it.studentHistoryMonth.plusMonths(delta)) }
    }

    fun setPortalStudent(studentId: Long?) {
        navParams.update { it.copy(portalStudentId = studentId) }
    }

    // --- Persistence Actions (Local Room + Cloud Firestore) ---

    fun saveBatch(
        existingId: Long = 0L,
        name: String,
        subject: String,
        days: Set<String>,
        timeSlot: String,
        meetingLink: String,
        defaultMonthlyFee: Double,
        colorIndex: Int
    ) {
        if (name.isBlank() || subject.isBlank()) return
        viewModelScope.launch {
            val daysCsv = DayOfWeekHelper.ALL_DAYS.filter { it in days }.joinToString(",")
                .ifBlank { "MON,WED,FRI" }
            val entity = BatchEntity(
                id = existingId,
                name = name.trim(),
                subject = subject.trim(),
                daysCsv = daysCsv,
                timeSlot = timeSlot.trim().ifBlank { "5:00 PM - 6:00 PM" },
                meetingLink = meetingLink.trim(),
                defaultMonthlyFee = defaultMonthlyFee,
                colorIndex = colorIndex
            )
            val savedId = repository.saveBatch(entity)
            uiState.value.cloudAcademyCode?.let { academyId ->
                cloudRepo.upsertBatch(academyId, entity.copy(id = savedId))
            }
            _events.tryEmit(if (existingId == 0L) "Batch created" else "Batch updated")
        }
    }

    fun deleteBatch(batch: BatchEntity) {
        viewModelScope.launch {
            repository.deleteBatch(batch)
            uiState.value.cloudAcademyCode?.let { academyId ->
                cloudRepo.deleteBatch(academyId, batch.id)
            }
            _events.tryEmit("Deleted ${batch.name}")
        }
    }

    fun updateMeetingLink(batchId: Long, link: String) {
        viewModelScope.launch {
            repository.updateBatchMeetingLink(batchId, link)
            val updated = uiState.value.batches.firstOrNull { it.id == batchId }
                ?.copy(meetingLink = link.trim())
            val academyId = uiState.value.cloudAcademyCode
            if (academyId != null && updated != null) {
                cloudRepo.upsertBatch(academyId, updated)
            }
            _events.tryEmit("Live class link saved")
        }
    }

    fun saveStudent(
        existingId: Long = 0L,
        batchId: Long,
        name: String,
        phone: String,
        monthlyFee: Double
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val entity = StudentEntity(
                id = existingId,
                batchId = batchId,
                name = name.trim(),
                phone = phone.trim(),
                monthlyFee = monthlyFee
            )
            val savedId = repository.saveStudent(entity)
            uiState.value.cloudAcademyCode?.let { academyId ->
                cloudRepo.upsertStudent(
                    academyId = academyId,
                    student = entity.copy(id = savedId),
                    linkedUid = linkedUidForLocalStudent(savedId)
                )
            }
            _events.tryEmit(if (existingId == 0L) "Student added" else "Student updated")
        }
    }

    fun deleteStudent(student: StudentEntity) {
        viewModelScope.launch {
            repository.deleteStudent(student)
            uiState.value.cloudAcademyCode?.let { academyId ->
                cloudRepo.deleteStudent(academyId, student.id)
            }
            if (navParams.value.inspectedStudentId == student.id) {
                closeStudentHistory()
            }
            _events.tryEmit("Removed ${student.name}")
        }
    }

    fun markStudentAttendance(
        batchId: Long,
        studentId: Long,
        date: CalendarDate,
        status: AttendanceStatus
    ) {
        viewModelScope.launch {
            val dateIso = date.toIso()
            repository.markStudentAttendance(batchId, studentId, dateIso, status)
            uiState.value.cloudAcademyCode?.let { academyId ->
                cloudRepo.upsertAttendance(
                    academyId = academyId,
                    att = AttendanceEntity(
                        batchId = batchId,
                        studentId = studentId,
                        dateIso = dateIso,
                        status = status.name
                    ),
                    studentUid = linkedUidForLocalStudent(studentId)
                )
            }
        }
    }

    fun markAllPresent(batchId: Long, date: CalendarDate) {
        viewModelScope.launch {
            val studentIds = uiState.value.students
                .filter { it.batchId == batchId && it.isActive }
                .map { it.id }
            if (studentIds.isEmpty()) {
                _events.tryEmit("No students enrolled in this batch")
                return@launch
            }
            val dateIso = date.toIso()
            repository.markAllPresent(batchId, studentIds, dateIso)
            uiState.value.cloudAcademyCode?.let { academyId ->
                for (sId in studentIds) {
                    cloudRepo.upsertAttendance(
                        academyId = academyId,
                        att = AttendanceEntity(
                            batchId = batchId,
                            studentId = sId,
                            dateIso = dateIso,
                            status = AttendanceStatus.PRESENT.name
                        ),
                        studentUid = linkedUidForLocalStudent(sId)
                    )
                }
            }
            _events.tryEmit("Marked ${studentIds.size} students Present")
        }
    }

    fun toggleClassCancelled(
        batchId: Long,
        date: CalendarDate,
        cancelled: Boolean,
        note: String = ""
    ) {
        viewModelScope.launch {
            val dateIso = date.toIso()
            repository.toggleClassCancelled(batchId, dateIso, cancelled, note)
            val academyId = uiState.value.cloudAcademyCode
            if (academyId != null) {
                val existing = uiState.value.sessionLogs.firstOrNull {
                    it.batchId == batchId && it.dateIso == dateIso
                }
                val updatedLog = (existing ?: SessionLogEntity(batchId = batchId, dateIso = dateIso))
                    .copy(
                        isCancelled = cancelled,
                        cancellationNote = if (cancelled) note.trim() else ""
                    )
                cloudRepo.upsertSessionLog(academyId, updatedLog)
            }
            _events.tryEmit(if (cancelled) "Class marked cancelled" else "Class restored")
        }
    }

    fun saveSessionLog(
        batchId: Long,
        date: CalendarDate,
        topicTaught: String,
        homeworkAssigned: String,
        homeworkStatus: HomeworkStatus,
        homeworkImageBase64: String = "",
        homeworkImageOriginalKb: Int = 0,
        homeworkImageCompressedKb: Int = 0,
        homeworkImageCleared: Boolean = false
    ) {
        viewModelScope.launch {
            val dateIso = date.toIso()
            repository.saveSessionLog(
                batchId = batchId,
                dateIso = dateIso,
                topicTaught = topicTaught,
                homeworkAssigned = homeworkAssigned,
                homeworkStatus = homeworkStatus,
                homeworkImageBase64 = homeworkImageBase64,
                homeworkImageOriginalKb = homeworkImageOriginalKb,
                homeworkImageCompressedKb = homeworkImageCompressedKb,
                homeworkImageCleared = homeworkImageCleared
            )
            uiState.value.cloudAcademyCode?.let { academyId ->
                val clearOnComplete = homeworkStatus == HomeworkStatus.COMPLETED && homeworkImageBase64.isNotBlank()
                cloudRepo.upsertSessionLog(
                    academyId,
                    SessionLogEntity(
                        batchId = batchId,
                        dateIso = dateIso,
                        topicTaught = topicTaught.trim(),
                        homeworkAssigned = homeworkAssigned.trim(),
                        homeworkStatus = homeworkStatus.name,
                        homeworkImageBase64 = if (clearOnComplete) "" else homeworkImageBase64,
                        homeworkImageOriginalKb = homeworkImageOriginalKb,
                        homeworkImageCompressedKb = if (clearOnComplete) 0 else homeworkImageCompressedKb,
                        homeworkImageCleared = homeworkImageCleared || clearOnComplete
                    )
                )
            }
            val msg = if (homeworkStatus == HomeworkStatus.COMPLETED && homeworkImageBase64.isNotBlank()) {
                "Homework marked completed & image cleared"
            } else {
                "Topic & homework saved"
            }
            _events.tryEmit(msg)
        }
    }

    fun deleteSessionLog(log: SessionLogEntity) {
        viewModelScope.launch {
            repository.deleteSessionLog(log)
            uiState.value.cloudAcademyCode?.let { academyId ->
                cloudRepo.deleteSessionLog(academyId, log.batchId, log.dateIso)
            }
            _events.tryEmit("Session log deleted")
        }
    }

    fun clearLogHomeworkImage(logId: Long) {
        viewModelScope.launch {
            val targetLog = uiState.value.sessionLogs.firstOrNull { it.id == logId }
            repository.clearLogHomeworkImage(logId)
            val academyId = uiState.value.cloudAcademyCode
            if (academyId != null && targetLog != null) {
                cloudRepo.upsertSessionLog(
                    academyId,
                    targetLog.copy(
                        homeworkImageBase64 = "",
                        homeworkImageCompressedKb = 0,
                        homeworkImageCleared = true
                    )
                )
            }
            _events.tryEmit("Homework photo cleared to save space")
        }
    }

    fun submitHomeworkAnswer(
        sessionLogId: Long,
        studentId: Long,
        answerText: String,
        answerImageBase64: String,
        imageOriginalKb: Int,
        imageCompressedKb: Int
    ) {
        viewModelScope.launch {
            repository.submitHomeworkAnswer(
                sessionLogId = sessionLogId,
                studentId = studentId,
                answerText = answerText,
                answerImageBase64 = answerImageBase64,
                imageOriginalKb = imageOriginalKb,
                imageCompressedKb = imageCompressedKb
            )
            _events.tryEmit("Answer submitted")
        }
    }

    fun markSubmissionChecked(
        submissionId: Long,
        tutorRemark: String,
        clearImageNow: Boolean
    ) {
        viewModelScope.launch {
            repository.markSubmissionChecked(submissionId, tutorRemark, clearImageNow)
            _events.tryEmit(
                if (clearImageNow) "Checked & answer image cleared"
                else "Submission marked checked"
            )
        }
    }

    fun clearAllCheckedStorage() {
        viewModelScope.launch {
            var freedKb = repository.clearCheckedHomeworkStorage()
            val academyId = uiState.value.cloudAcademyCode
            if (academyId != null) {
                val clearableCloud = uiState.value.cloudSubmissions
                    .filter { it.checked && it.answerImageBase64.isNotBlank() }
                for (sub in clearableCloud) {
                    val res = cloudRepo.markCloudSubmissionCheckedAndClear(
                        academyId = academyId,
                        submissionId = sub.id,
                        tutorRemark = sub.tutorRemark.ifBlank { "Checked" },
                        clearImageNow = true
                    )
                    if (res.isSuccess) {
                        freedKb += sub.imageCompressedKb
                    }
                }
                val completedLogs = uiState.value.sessionLogs.filter {
                    HomeworkStatus.fromString(it.homeworkStatus) == HomeworkStatus.COMPLETED &&
                        it.homeworkImageBase64.isNotBlank()
                }
                for (log in completedLogs) {
                    cloudRepo.upsertSessionLog(
                        academyId,
                        log.copy(
                            homeworkImageBase64 = "",
                            homeworkImageCompressedKb = 0,
                            homeworkImageCleared = true
                        )
                    )
                }
            }
            _events.tryEmit(
                if (freedKb > 0) "Cleared ${freedKb} KB from checked homework"
                else "No checked images left to clear"
            )
        }
    }

    fun setFeeStatus(studentId: Long, monthKey: String, amount: Double, status: FeeStatus) {
        viewModelScope.launch {
            repository.setFeeStatus(studentId, monthKey, amount, status)
            uiState.value.cloudAcademyCode?.let { academyId ->
                val paidIso = if (status == FeeStatus.PAID) CalendarDate.today().toIso() else null
                cloudRepo.upsertFee(
                    academyId = academyId,
                    fee = FeeRecordEntity(
                        studentId = studentId,
                        monthKey = monthKey,
                        amount = amount,
                        status = status.name,
                        paidDateIso = paidIso
                    ),
                    studentUid = linkedUidForLocalStudent(studentId)
                )
            }
            _events.tryEmit("Fee marked ${status.label}")
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repository.loadSampleTuitionData()
            _events.tryEmit("Sample batches, students, and logs loaded")
            if (uiState.value.cloudAcademyCode != null) {
                syncWorkspaceToCloud(quiet = true)
            }
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            try {
                val summary: RestoreSummary = repository.importBackupJson(json)
                _events.tryEmit(
                    "Restored ${summary.batchCount} batches & ${summary.studentCount} students"
                )
                if (uiState.value.cloudAcademyCode != null) {
                    syncWorkspaceToCloud(quiet = true)
                }
            } catch (e: Exception) {
                _events.tryEmit("Restore failed: ${e.message ?: "Invalid backup JSON"}")
            }
        }
    }

    fun generateBatchCsv(batch: BatchEntity, month: YearMonthKey): String {
        val state = uiState.value
        val batchStudents = state.students.filter { it.batchId == batch.id && it.isActive }
        return ExportFormatter.buildBatchMonthlyCsv(
            batch = batch,
            month = month,
            students = batchStudents,
            attendanceRecords = state.attendanceRecords,
            sessionLogs = state.sessionLogs
        )
    }

    fun generateStudentCsv(student: StudentEntity, month: YearMonthKey): String {
        val state = uiState.value
        val batch = state.batches.firstOrNull { it.id == student.batchId }
        return ExportFormatter.buildStudentMonthlyCsv(
            student = student,
            batch = batch,
            month = month,
            attendanceRecords = state.attendanceRecords,
            sessionLogs = state.sessionLogs
        )
    }

    fun generateBatchWhatsAppReport(batch: BatchEntity, month: YearMonthKey): String {
        val state = uiState.value
        val batchStudents = state.students.filter { it.batchId == batch.id && it.isActive }
        return ExportFormatter.buildBatchWhatsAppSummary(
            batch = batch,
            month = month,
            students = batchStudents,
            attendanceRecords = state.attendanceRecords,
            sessionLogs = state.sessionLogs
        )
    }

    fun generateStudentWhatsAppReport(student: StudentEntity, month: YearMonthKey): String {
        val state = uiState.value
        val batch = state.batches.firstOrNull { it.id == student.batchId }
        return ExportFormatter.buildStudentWhatsAppSummary(
            student = student,
            batch = batch,
            month = month,
            attendanceRecords = state.attendanceRecords
        )
    }

    companion object {
        fun provideFactory(
            application: Application,
            userUid: String,
            cloudRepo: CloudSyncRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TuitionViewModel(application, userUid, cloudRepo) as T
            }
        }
    }
}
