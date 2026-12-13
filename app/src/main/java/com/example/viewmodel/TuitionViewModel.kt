package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.auth.TutorAcademySettings
import com.example.data.auth.TutorAcademySettingsStore
import com.example.data.auth.TutorAuthStore
import com.example.data.backup.RestoreSummary
import com.example.data.cloud.CloudClassroomState
import com.example.data.cloud.CloudEnrollment
import com.example.data.cloud.CloudNotification
import com.example.data.cloud.CloudPaymentClaim
import com.example.data.cloud.CloudSubmission
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.friendlyFirestoreMessage
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.BatchEntity
import com.example.data.local.BillingMode
import com.example.data.local.FeeRecordEntity
import com.example.data.local.FeeStatus
import com.example.data.local.HomeworkStatus
import com.example.data.local.HomeworkSubmissionEntity
import com.example.data.local.PhotoListCodec
import com.example.data.local.SessionLogEntity
import com.example.data.local.StudentEntity
import com.example.data.local.SubmissionReviewStatus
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

enum class StudentTab(val label: String) {
    DASHBOARD("Dashboard"),
    ATTENDANCE("Attendance"),
    HOMEWORK("Homework"),
    FEES("Fees")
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
    val homeworkImages: List<String> = emptyList(),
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
    val totalMarkedClasses: Int,
    val effectiveBillingMode: BillingMode = BillingMode.MONTHLY,
    val attendedClassesInMonth: Int = 0,
    val ratePerClass: Double = 0.0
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
    val currentFeeAmount: Double,
    val effectiveBillingMode: BillingMode = BillingMode.MONTHLY,
    val attendedClassesInMonth: Int = 0,
    val ratePerClass: Double = 0.0
)

data class TuitionUiState(
    val appMode: AppMode = AppMode.TUTOR,
    val activeTab: TutorTab = TutorTab.DASHBOARD,
    val studentTab: StudentTab = StudentTab.DASHBOARD,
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

    // Academy Profile, Contact & Payment Settings
    val academySettings: TutorAcademySettings = TutorAcademySettings(),
    val prefilledInviteCode: String = "",

    // Cloud Sync (Firebase Firestore across Tutor & Student phones)
    val cloudAcademyCode: String? = null,
    val cloudMemberCount: Int = 0,
    val cloudSubmissions: List<CloudSubmission> = emptyList(),
    val cloudEnrollments: List<CloudEnrollment> = emptyList(),
    val cloudPaymentClaims: List<CloudPaymentClaim> = emptyList(),
    val cloudNotifications: List<CloudNotification> = emptyList(),
    val pendingPaymentClaimsCount: Int = 0,
    val unreadNotificationsCount: Int = 0,
    val joinedCloudState: CloudClassroomState? = null,
    val cloudStudentName: String = "",
    val cloudJoinError: String? = null,
    val isCloudBusy: Boolean = false
)

private data class NavFilterParams(
    val appMode: AppMode,
    val activeTab: TutorTab,
    val studentTab: StudentTab,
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
    val academySettings: TutorAcademySettings,
    val prefilledInviteCode: String,
    val lastReadNotifMs: Long,
    val cloudJoinError: String?,
    val isCloudBusy: Boolean
)

private data class ResolvedFeeCalculation(
    val effectiveMode: BillingMode,
    val attendedClassesInMonth: Int,
    val ratePerClass: Double,
    val computedAmount: Double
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
    private val settingsStore = TutorAcademySettingsStore(application)

    private val joinedAcademyIdFlow = MutableStateFlow(cloudRepo.getSavedJoinedAcademyId(userUid))

    private val navParams = MutableStateFlow(
        NavFilterParams(
            appMode = if (cloudRepo.getSavedJoinedAcademyId(userUid) != null) AppMode.STUDENT else AppMode.TUTOR,
            activeTab = TutorTab.DASHBOARD,
            studentTab = StudentTab.DASHBOARD,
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
            academySettings = settingsStore.load(),
            prefilledInviteCode = "",
            lastReadNotifMs = cloudRepo.getLastReadNotificationMs(userUid),
            cloudJoinError = null,
            isCloudBusy = false
        )
    )

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val ownedAcademyFlow = cloudRepo.observeOwnedAcademy(userUid)

    private val tutorCloudStateFlow: StateFlow<CloudClassroomState> = ownedAcademyFlow.flatMapLatest { academy ->
        if (academy == null) flowOf(CloudClassroomState())
        else cloudRepo.observeTutorWorkspace(userUid, academy.id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CloudClassroomState()
    )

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

    private val linkedSyncInFlight = mutableSetOf<String>()

    init {
        // Automatically link joined cloud student accounts matching Tutor's enrolled student names
        // and backfill any unlinked attendance/fee records for linked students.
        viewModelScope.launch {
            combine(tutorCloudStateFlow, dbSnapshot) { cloud, snap -> cloud to snap }
                .collect { (cloud, snap) ->
                    val academy = cloud.ownedAcademy ?: return@collect
                    for (enrollment in cloud.cloudEnrollments) {
                        if (enrollment.studentUid.isBlank()) continue
                        val alreadyLinkedStudentDoc = cloud.cloudStudents.firstOrNull {
                            it.linkedUid == enrollment.studentUid
                        }
                        if (enrollment.linkedStudentId.isBlank() || alreadyLinkedStudentDoc == null) {
                            val normalizedEnrollName = normalizeName(enrollment.studentName)
                            val candidates = snap.students.filter {
                                it.isActive && normalizeName(it.name) == normalizedEnrollName
                            }
                            val match = if (candidates.size <= 1) {
                                candidates.firstOrNull()
                            } else {
                                val enrollBatchLocalId = enrollment.batchId.removePrefix("b_").toLongOrNull()
                                candidates.firstOrNull { it.batchId == enrollBatchLocalId } ?: candidates.firstOrNull()
                            }
                            if (match != null && enrollment.studentUid !in linkedSyncInFlight) {
                                linkedSyncInFlight.add(enrollment.studentUid)
                                try {
                                    cloudRepo.linkEnrollmentToStudent(
                                        academyId = academy.id,
                                        studentUid = enrollment.studentUid,
                                        localStudentId = match.id,
                                        localBatchId = match.batchId,
                                        attendanceForStudent = snap.attendance.filter { it.studentId == match.id },
                                        feesForStudent = snap.fees.filter { it.studentId == match.id }
                                    )
                                } finally {
                                    linkedSyncInFlight.remove(enrollment.studentUid)
                                }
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

    private fun normalizeName(raw: String): String =
        raw.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun resolveFeeCalculation(
        student: StudentEntity,
        batch: BatchEntity?,
        monthKey: String,
        attendance: List<AttendanceEntity>
    ): ResolvedFeeCalculation {
        val effectiveMode = when (student.billingMode) {
            BillingMode.PER_CLASS.name -> BillingMode.PER_CLASS
            BillingMode.MONTHLY.name -> BillingMode.MONTHLY
            else -> BillingMode.fromString(batch?.billingMode ?: BillingMode.MONTHLY.name)
        }
        val attendedInMonth = attendance.count {
            it.studentId == student.id &&
                it.dateIso.startsWith(monthKey) &&
                AttendanceStatus.fromString(it.status).let { st ->
                    st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE || st == AttendanceStatus.EXCUSED
                }
        }
        val effectiveRate = if (student.billingMode == BillingMode.PER_CLASS.name && student.perClassRate > 0.0) {
            student.perClassRate
        } else {
            batch?.perClassRate ?: student.perClassRate
        }
        val monthlyAmt = if (student.monthlyFee > 0.0) student.monthlyFee else (batch?.defaultMonthlyFee ?: 0.0)
        val computed = if (effectiveMode == BillingMode.PER_CLASS) {
            attendedInMonth * effectiveRate
        } else {
            monthlyAmt
        }
        return ResolvedFeeCalculation(
            effectiveMode = effectiveMode,
            attendedClassesInMonth = attendedInMonth,
            ratePerClass = effectiveRate,
            computedAmount = computed
        )
    }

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
            val batch = batchById[student.batchId]
            val calc = resolveFeeCalculation(student, batch, currentMonthKey, snap.attendance)
            val rec = feeByStudentForMonth[student.id]
            val status = rec?.let { FeeStatus.fromString(it.status) } ?: FeeStatus.PENDING
            val amount = when {
                status == FeeStatus.PAID && rec != null -> rec.amount
                calc.effectiveMode == BillingMode.PER_CLASS -> calc.computedAmount
                else -> rec?.amount ?: calc.computedAmount
            }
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
            val calc = resolveFeeCalculation(student, batch, currentMonthKey, snap.attendance)
            val feeRec = feeByStudentForMonth[student.id]
            val feeStatus = feeRec?.let { FeeStatus.fromString(it.status) } ?: FeeStatus.PENDING
            val feeAmt = when {
                feeStatus == FeeStatus.PAID && feeRec != null -> feeRec.amount
                calc.effectiveMode == BillingMode.PER_CLASS -> calc.computedAmount
                else -> feeRec?.amount ?: calc.computedAmount
            }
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
                totalMarkedClasses = sAttendance.size,
                effectiveBillingMode = calc.effectiveMode,
                attendedClassesInMonth = calc.attendedClassesInMonth,
                ratePerClass = calc.ratePerClass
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

                val calc = resolveFeeCalculation(student, batch, currentMonthKey, snap.attendance)
                val feeRec = feeByStudentForMonth[student.id]
                val fStatus = feeRec?.let { FeeStatus.fromString(it.status) } ?: FeeStatus.PENDING
                val fAmt = when {
                    fStatus == FeeStatus.PAID && feeRec != null -> feeRec.amount
                    calc.effectiveMode == BillingMode.PER_CLASS -> calc.computedAmount
                    else -> feeRec?.amount ?: calc.computedAmount
                }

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
                    currentFeeAmount = fAmt,
                    effectiveBillingMode = calc.effectiveMode,
                    attendedClassesInMonth = calc.attendedClassesInMonth,
                    ratePerClass = calc.ratePerClass
                )
            }
        }

        val logImagesKb = snap.logs.sumOf { if (it.allHomeworkImages().isNotEmpty()) it.homeworkImageCompressedKb else 0 }
        val submissionImagesKb = snap.submissions.sumOf { if (it.allAnswerImages().isNotEmpty()) it.imageCompressedKb else 0 }
        val cloudSubmissionKb = tutorCloud.cloudSubmissions.sumOf {
            if (it.allAnswerImages().isNotEmpty()) it.imageCompressedKb else 0
        }
        val clearableLogKb = snap.logs
            .filter { HomeworkStatus.fromString(it.homeworkStatus) == HomeworkStatus.COMPLETED && it.allHomeworkImages().isNotEmpty() }
            .sumOf { it.homeworkImageCompressedKb }
        val clearableSubKb = snap.submissions
            .filter { it.isChecked && it.allAnswerImages().isNotEmpty() }
            .sumOf { it.imageCompressedKb }
        val clearableCloudSubKb = tutorCloud.cloudSubmissions
            .filter { it.checked && it.allAnswerImages().isNotEmpty() }
            .sumOf { it.imageCompressedKb }

        val activeCloudNotifications = if (params.appMode == AppMode.STUDENT) {
            studentCloud?.cloudNotifications.orEmpty()
        } else {
            tutorCloud.cloudNotifications
        }
        val unreadNotifCount = activeCloudNotifications.count { notif ->
            val createdMs = notif.createdAt?.toDate()?.time ?: Long.MAX_VALUE
            createdMs > params.lastReadNotifMs
        }
        val pendingClaimsCount = tutorCloud.cloudPaymentClaims.count { it.status == "PENDING" }

        return TuitionUiState(
            appMode = params.appMode,
            activeTab = params.activeTab,
            studentTab = params.studentTab,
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
            academySettings = params.academySettings,
            prefilledInviteCode = params.prefilledInviteCode,
            cloudAcademyCode = tutorCloud.ownedAcademy?.id,
            cloudMemberCount = tutorCloud.ownedAcademy?.memberUids?.size ?: 0,
            cloudSubmissions = tutorCloud.cloudSubmissions,
            cloudEnrollments = tutorCloud.cloudEnrollments,
            cloudPaymentClaims = tutorCloud.cloudPaymentClaims,
            cloudNotifications = activeCloudNotifications,
            pendingPaymentClaimsCount = pendingClaimsCount,
            unreadNotificationsCount = unreadNotifCount,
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
            val images = log?.allHomeworkImages().orEmpty()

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
                homeworkImageBase64 = images.firstOrNull() ?: (log?.homeworkImageBase64 ?: ""),
                homeworkImages = images,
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

    fun handleIncomingInviteCode(rawCode: String?) {
        val cleaned = rawCode?.trim()?.uppercase().orEmpty()
        if (cleaned.isBlank()) return
        navParams.update {
            it.copy(
                appMode = AppMode.STUDENT,
                prefilledInviteCode = cleaned,
                cloudJoinError = null
            )
        }
        _events.tryEmit("Academy invite code $cleaned pre-filled")
    }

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

    fun setStudentTab(tab: StudentTab) {
        navParams.update { it.copy(studentTab = tab) }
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
        val updatedSettings = settingsStore.load().copy(tutorName = cleanId)
        settingsStore.save(updatedSettings)
        navParams.update {
            it.copy(
                isTutorConfigured = true,
                configuredTutorId = cleanId,
                isTutorAuthenticated = true,
                academySettings = updatedSettings,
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

    fun saveAcademySettings(settings: TutorAcademySettings) {
        val clean = settings.copy(
            academyName = settings.academyName.trim().ifEmpty { "Bindu's Academy" },
            tutorName = settings.tutorName.trim().ifEmpty { authStore.getConfiguredTutorId() ?: "Bindu" },
            phone = settings.phone.trim(),
            whatsapp = settings.whatsapp.trim(),
            email = settings.email.trim(),
            callingHours = settings.callingHours.trim(),
            upiId = settings.upiId.trim()
        )
        settingsStore.save(clean)
        navParams.update { it.copy(academySettings = clean) }
        viewModelScope.launch {
            val existingCode = uiState.value.cloudAcademyCode
            val academyId = existingCode ?: cloudRepo.ensureOrCreateTutorAcademy(
                academyName = clean.academyName,
                tutorName = clean.tutorName,
                settings = clean
            ).getOrNull()?.id
            if (academyId != null) {
                cloudRepo.updateAcademySettings(academyId, clean)
                    .onSuccess { _events.tryEmit("Academy contact & UPI settings synced") }
                    .onFailure { err -> _events.tryEmit(err.friendlyFirestoreMessage("Settings saved locally")) }
            } else {
                _events.tryEmit("Academy settings saved")
            }
        }
    }

    fun updateSystemAlertsEnabled(enabled: Boolean) {
        settingsStore.setSystemAlertsEnabled(enabled)
        navParams.update {
            it.copy(academySettings = it.academySettings.copy(systemAlertsEnabled = enabled))
        }
    }

    fun markNotificationsRead() {
        val now = System.currentTimeMillis()
        cloudRepo.setLastReadNotificationMs(userUid, now)
        navParams.update { it.copy(lastReadNotifMs = now) }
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
            val settings = uiState.value.academySettings
            val tutorName = settings.tutorName.takeIf { it.isNotBlank() }
                ?: authStore.getConfiguredTutorId()?.takeIf { it.isNotBlank() }
                ?: "Bindu"
            val academyResult = cloudRepo.ensureOrCreateTutorAcademy(
                academyName = settings.academyName.ifBlank { "Bindu's Academy" },
                tutorName = tutorName,
                settings = settings
            )
            academyResult.fold(
                onSuccess = { academy ->
                    val state = uiState.value
                    val linkedMap = linkedUidByStudentDocId(
                        enrollments = state.cloudEnrollments,
                        cloudStudents = tutorCloudStateFlow.value.cloudStudents
                    )
                    // Build effective fees for current month so PER_CLASS fees are also up to date
                    val monthKey = state.feeMonth.toKey()
                    val existingFeeKeys = state.feeRecords.map { "${it.studentId}_${it.monthKey}" }.toSet()
                    val enrichedFees = state.feeRecords.map { rec ->
                        val student = state.students.firstOrNull { it.id == rec.studentId }
                        val batch = student?.let { st -> state.batches.firstOrNull { it.id == st.batchId } }
                        if (student != null) {
                            val calc = resolveFeeCalculation(student, batch, rec.monthKey, state.attendanceRecords)
                            if (calc.effectiveMode == BillingMode.PER_CLASS && rec.status != FeeStatus.PAID.name) {
                                rec.copy(
                                    amount = calc.computedAmount,
                                    billingMode = BillingMode.PER_CLASS.name,
                                    attendedClasses = calc.attendedClassesInMonth,
                                    ratePerClass = calc.ratePerClass
                                )
                            } else rec
                        } else rec
                    } + state.students.filter { it.isActive && "${it.id}_$monthKey" !in existingFeeKeys }
                        .map { st ->
                            val batch = state.batches.firstOrNull { it.id == st.batchId }
                            val calc = resolveFeeCalculation(st, batch, monthKey, state.attendanceRecords)
                            FeeRecordEntity(
                                studentId = st.id,
                                monthKey = monthKey,
                                amount = calc.computedAmount,
                                status = FeeStatus.PENDING.name,
                                billingMode = calc.effectiveMode.name,
                                attendedClasses = calc.attendedClassesInMonth,
                                ratePerClass = calc.ratePerClass
                            )
                        }

                    val syncRes = cloudRepo.syncFullLocalWorkspaceToCloud(
                        academyId = academy.id,
                        batches = state.batches,
                        students = state.students,
                        attendance = state.attendanceRecords,
                        logs = state.sessionLogs,
                        fees = enrichedFees,
                        existingLinkedUids = linkedMap
                    )
                    cloudRepo.updateAcademySettings(academy.id, settings)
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

    fun joinCloudAcademy(code: String, studentName: String, preferredBatchId: String = "") {
        viewModelScope.launch {
            navParams.update { it.copy(isCloudBusy = true, cloudJoinError = null) }
            val res = cloudRepo.joinAcademyByCode(code, studentName, preferredBatchId)
            res.fold(
                onSuccess = { academy ->
                    joinedAcademyIdFlow.value = academy.id
                    navParams.update {
                        it.copy(
                            isCloudBusy = false,
                            cloudJoinError = null,
                            studentTab = StudentTab.DASHBOARD
                        )
                    }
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

    fun selectStudentCloudBatch(batchId: String) {
        val academyId = uiState.value.joinedCloudState?.joinedAcademyId ?: return
        viewModelScope.launch {
            cloudRepo.updateEnrollmentBatch(academyId, batchId)
                .onSuccess { _events.tryEmit("Batch selection updated") }
                .onFailure { err -> _events.tryEmit(err.friendlyFirestoreMessage("Could not change batch")) }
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
        answerImages: List<String>,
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
                answerImagesBase64 = answerImages,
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
        reviewStatus: SubmissionReviewStatus = SubmissionReviewStatus.REVIEWED,
        clearImageNow: Boolean
    ) {
        val academyId = uiState.value.cloudAcademyCode ?: return
        val sub = uiState.value.cloudSubmissions.firstOrNull { it.id == submissionId }
        viewModelScope.launch {
            val res = cloudRepo.markCloudSubmissionCheckedAndClear(
                academyId = academyId,
                submissionId = submissionId,
                tutorRemark = tutorRemark,
                reviewStatus = reviewStatus,
                clearImageNow = clearImageNow
            )
            res.fold(
                onSuccess = {
                    if (sub != null && sub.studentUid.isNotBlank()) {
                        cloudRepo.sendCloudNotification(
                            academyId = academyId,
                            title = "Homework ${reviewStatus.label}",
                            message = tutorRemark.trim().ifBlank {
                                "Your tutor marked your homework as ${reviewStatus.label}."
                            },
                            category = "HOMEWORK",
                            targetStudentUid = sub.studentUid
                        )
                    }
                    _events.tryEmit(
                        if (clearImageNow) "${reviewStatus.label} & cloud photos cleared"
                        else "Marked ${reviewStatus.label}"
                    )
                },
                onFailure = { err -> _events.tryEmit(err.friendlyFirestoreMessage("Update failed")) }
            )
        }
    }

    fun submitStudentPaymentClaim(
        monthKey: String,
        amount: Double,
        upiIdUsed: String,
        transactionNote: String,
        proofImageBase64: String
    ) {
        val cloudState = uiState.value.joinedCloudState ?: return
        val academy = cloudState.joinedAcademy ?: return
        val studentName = uiState.value.cloudStudentName.ifBlank {
            cloudState.cloudStudents.firstOrNull()?.name ?: "Student"
        }
        val linkedStudentId = cloudState.cloudStudents.firstOrNull()?.id ?: ""
        viewModelScope.launch {
            navParams.update { it.copy(isCloudBusy = true) }
            val res = cloudRepo.submitPaymentClaim(
                academyId = academy.id,
                ownerUid = academy.ownerUid,
                studentId = linkedStudentId,
                studentName = studentName,
                monthKey = monthKey,
                amount = amount,
                upiIdUsed = upiIdUsed,
                transactionNote = transactionNote,
                proofImageBase64 = proofImageBase64
            )
            navParams.update { it.copy(isCloudBusy = false) }
            res.fold(
                onSuccess = { _events.tryEmit("Payment confirmation sent to Tutor for verification") },
                onFailure = { err -> _events.tryEmit(err.friendlyFirestoreMessage("Failed to submit payment claim")) }
            )
        }
    }

    fun approveOrRejectPaymentClaim(
        claim: CloudPaymentClaim,
        approve: Boolean,
        tutorNote: String = ""
    ) {
        val academyId = uiState.value.cloudAcademyCode ?: return
        viewModelScope.launch {
            val res = cloudRepo.reviewPaymentClaim(
                academyId = academyId,
                claimId = claim.id,
                approve = approve,
                tutorNote = tutorNote,
                clearProofImage = approve
            )
            res.fold(
                onSuccess = {
                    val localStudentId = claim.studentId.removePrefix("s_").toLongOrNull()
                        ?: uiState.value.cloudEnrollments
                            .firstOrNull { it.studentUid == claim.studentUid }
                            ?.linkedStudentId?.removePrefix("s_")?.toLongOrNull()
                    if (approve && localStudentId != null) {
                        val state = uiState.value
                        val student = state.students.firstOrNull { it.id == localStudentId }
                        val batch = student?.let { st -> state.batches.firstOrNull { it.id == st.batchId } }
                        val calc = student?.let { resolveFeeCalculation(it, batch, claim.monthKey, state.attendanceRecords) }
                        repository.setFeeStatus(
                            studentId = localStudentId,
                            monthKey = claim.monthKey,
                            amount = claim.amount,
                            status = FeeStatus.PAID,
                            billingMode = calc?.effectiveMode ?: BillingMode.MONTHLY,
                            attendedClasses = calc?.attendedClassesInMonth ?: 0,
                            ratePerClass = calc?.ratePerClass ?: 0.0
                        )
                        cloudRepo.upsertFee(
                            academyId = academyId,
                            fee = FeeRecordEntity(
                                studentId = localStudentId,
                                monthKey = claim.monthKey,
                                amount = claim.amount,
                                status = FeeStatus.PAID.name,
                                paidDateIso = CalendarDate.today().toIso(),
                                billingMode = calc?.effectiveMode?.name ?: BillingMode.MONTHLY.name,
                                attendedClasses = calc?.attendedClassesInMonth ?: 0,
                                ratePerClass = calc?.ratePerClass ?: 0.0
                            ),
                            studentUid = claim.studentUid
                        )
                    }
                    if (claim.studentUid.isNotBlank()) {
                        cloudRepo.sendCloudNotification(
                            academyId = academyId,
                            title = if (approve) "Fee Payment Approved" else "Payment Claim Needs Check",
                            message = if (approve) {
                                "Your fee payment for ${claim.monthKey} has been verified and marked Paid."
                            } else {
                                tutorNote.ifBlank { "Please verify your fee receipt for ${claim.monthKey}." }
                            },
                            category = "FEE",
                            targetStudentUid = claim.studentUid
                        )
                    }
                    _events.tryEmit(if (approve) "Payment approved & marked Paid" else "Payment claim declined")
                },
                onFailure = { err -> _events.tryEmit(err.friendlyFirestoreMessage("Could not review claim")) }
            )
        }
    }

    fun sendNotification(
        title: String,
        message: String,
        category: String = "REMINDER",
        batchId: Long? = null,
        targetStudentUid: String = ""
    ) {
        val academyId = uiState.value.cloudAcademyCode
        if (academyId == null) {
            _events.tryEmit("Tap Sync Now first to activate Cloud Alerts")
            return
        }
        viewModelScope.launch {
            val res = cloudRepo.sendCloudNotification(
                academyId = academyId,
                title = title,
                message = message,
                category = category,
                batchId = batchId?.let { "b_$it" } ?: "",
                targetStudentUid = targetStudentUid
            )
            res.fold(
                onSuccess = { _events.tryEmit("Alert sent to students") },
                onFailure = { err -> _events.tryEmit(err.friendlyFirestoreMessage("Failed to send alert")) }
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
                localBatchId = student.batchId,
                attendanceForStudent = state.attendanceRecords.filter { it.studentId == student.id },
                feesForStudent = state.feeRecords.filter { it.studentId == student.id }
            )
            res.fold(
                onSuccess = { _events.tryEmit("Linked ${enrollment.studentName} to ${student.name}") },
                onFailure = { err -> _events.tryEmit(err.friendlyFirestoreMessage("Could not link student")) }
            )
        }
    }

    private fun linkedUidByStudentDocId(
        enrollments: List<CloudEnrollment>,
        cloudStudents: List<com.example.data.cloud.CloudStudent> = emptyList()
    ): Map<String, String> {
        val map = mutableMapOf<String, String>()
        for (st in cloudStudents) {
            if (st.id.isNotBlank() && st.linkedUid.isNotBlank()) {
                map[st.id] = st.linkedUid
            }
        }
        for (enr in enrollments) {
            if (enr.linkedStudentId.isNotBlank() && enr.studentUid.isNotBlank()) {
                map.putIfAbsent(enr.linkedStudentId, enr.studentUid)
            }
        }
        return map
    }

    private fun linkedUidForLocalStudent(localStudentId: Long): String {
        val targetDocId = "s_$localStudentId"
        val fromEnroll = uiState.value.cloudEnrollments
            .firstOrNull { it.linkedStudentId == targetDocId && it.studentUid.isNotBlank() }
            ?.studentUid
        if (!fromEnroll.isNullOrBlank()) return fromEnroll
        return tutorCloudStateFlow.value.cloudStudents
            .firstOrNull { (it.id == targetDocId || it.localStudentId == localStudentId) && it.linkedUid.isNotBlank() }
            ?.linkedUid ?: ""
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
        billingMode: BillingMode = BillingMode.MONTHLY,
        perClassRate: Double = 200.0,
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
                billingMode = billingMode.name,
                perClassRate = perClassRate,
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

    fun updateMeetingLink(batchId: Long, link: String, notifyStudents: Boolean = false) {
        viewModelScope.launch {
            repository.updateBatchMeetingLink(batchId, link)
            val updated = uiState.value.batches.firstOrNull { it.id == batchId }
                ?.copy(meetingLink = link.trim())
            val academyId = uiState.value.cloudAcademyCode
            if (academyId != null && updated != null) {
                cloudRepo.upsertBatch(academyId, updated)
                if (notifyStudents && updated.meetingLink.isNotBlank()) {
                    cloudRepo.sendCloudNotification(
                        academyId = academyId,
                        title = "Live Class Link Ready • ${updated.name}",
                        message = "Join ${updated.subject} (${updated.timeSlot}). Link: ${updated.meetingLink}",
                        category = "LIVE_CLASS",
                        batchId = "b_$batchId"
                    )
                }
            }
            _events.tryEmit(if (notifyStudents) "Live class link saved & alert sent" else "Live class link saved")
        }
    }

    fun saveStudent(
        existingId: Long = 0L,
        batchId: Long,
        name: String,
        phone: String,
        monthlyFee: Double,
        billingMode: String = "INHERIT",
        perClassRate: Double = 0.0
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val entity = StudentEntity(
                id = existingId,
                batchId = batchId,
                name = name.trim(),
                phone = phone.trim(),
                monthlyFee = monthlyFee,
                billingMode = billingMode,
                perClassRate = perClassRate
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

    private suspend fun syncPerClassFeeAfterAttendance(
        academyId: String,
        studentId: Long,
        dateIso: String,
        latestStatus: AttendanceStatus
    ) {
        val state = uiState.value
        val student = state.students.firstOrNull { it.id == studentId } ?: return
        val batch = state.batches.firstOrNull { it.id == student.batchId }
        val monthKey = dateIso.take(7)
        val existingRec = state.feeRecords.firstOrNull { it.studentId == studentId && it.monthKey == monthKey }
        if (existingRec?.status == FeeStatus.PAID.name) return

        // Recompute including this newly marked status
        val updatedAtt = state.attendanceRecords
            .filterNot { it.batchId == student.batchId && it.studentId == studentId && it.dateIso == dateIso } +
            AttendanceEntity(batchId = student.batchId, studentId = studentId, dateIso = dateIso, status = latestStatus.name)
        val calc = resolveFeeCalculation(student, batch, monthKey, updatedAtt)
        if (calc.effectiveMode == BillingMode.PER_CLASS) {
            cloudRepo.upsertFee(
                academyId = academyId,
                fee = FeeRecordEntity(
                    studentId = studentId,
                    monthKey = monthKey,
                    amount = calc.computedAmount,
                    status = existingRec?.status ?: FeeStatus.PENDING.name,
                    paidDateIso = existingRec?.paidDateIso,
                    billingMode = BillingMode.PER_CLASS.name,
                    attendedClasses = calc.attendedClassesInMonth,
                    ratePerClass = calc.ratePerClass
                ),
                studentUid = linkedUidForLocalStudent(studentId)
            )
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
                syncPerClassFeeAfterAttendance(academyId, studentId, dateIso, status)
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
                    syncPerClassFeeAfterAttendance(academyId, sId, dateIso, AttendanceStatus.PRESENT)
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
        homeworkImages: List<String> = emptyList(),
        homeworkImageOriginalKb: Int = 0,
        homeworkImageCompressedKb: Int = 0,
        homeworkImageCleared: Boolean = false,
        notifyStudents: Boolean = false
    ) {
        viewModelScope.launch {
            val dateIso = date.toIso()
            val cleanImages = homeworkImages.filter { it.isNotBlank() }.take(4)
            repository.saveSessionLog(
                batchId = batchId,
                dateIso = dateIso,
                topicTaught = topicTaught,
                homeworkAssigned = homeworkAssigned,
                homeworkStatus = homeworkStatus,
                homeworkImageBase64 = cleanImages.firstOrNull() ?: "",
                homeworkImages = cleanImages,
                homeworkImageOriginalKb = homeworkImageOriginalKb,
                homeworkImageCompressedKb = homeworkImageCompressedKb,
                homeworkImageCleared = homeworkImageCleared
            )
            uiState.value.cloudAcademyCode?.let { academyId ->
                val clearOnComplete = homeworkStatus == HomeworkStatus.COMPLETED && cleanImages.isNotEmpty()
                val finalImages = if (clearOnComplete) emptyList() else cleanImages
                cloudRepo.upsertSessionLog(
                    academyId,
                    SessionLogEntity(
                        batchId = batchId,
                        dateIso = dateIso,
                        topicTaught = topicTaught.trim(),
                        homeworkAssigned = homeworkAssigned.trim(),
                        homeworkStatus = homeworkStatus.name,
                        homeworkImageBase64 = finalImages.firstOrNull() ?: "",
                        homeworkImagesJson = PhotoListCodec.encode(finalImages),
                        homeworkImageOriginalKb = homeworkImageOriginalKb,
                        homeworkImageCompressedKb = if (clearOnComplete) 0 else homeworkImageCompressedKb,
                        homeworkImageCleared = homeworkImageCleared || clearOnComplete
                    )
                )
                if (notifyStudents && (homeworkAssigned.isNotBlank() || topicTaught.isNotBlank())) {
                    val bName = uiState.value.batches.firstOrNull { it.id == batchId }?.name ?: "Class"
                    cloudRepo.sendCloudNotification(
                        academyId = academyId,
                        title = if (homeworkAssigned.isNotBlank()) "New Homework • $bName" else "Class Summary • $bName",
                        message = buildString {
                            if (topicTaught.isNotBlank()) append("Topic: ${topicTaught.trim()}. ")
                            if (homeworkAssigned.isNotBlank()) append("Homework: ${homeworkAssigned.trim()}")
                            if (cleanImages.isNotEmpty()) append(" (${cleanImages.size} photo(s) attached)")
                        },
                        category = "HOMEWORK",
                        batchId = "b_$batchId"
                    )
                }
            }
            val msg = if (homeworkStatus == HomeworkStatus.COMPLETED && cleanImages.isNotEmpty()) {
                "Homework marked completed & photos cleared"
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
                        homeworkImagesJson = "[]",
                        homeworkImageCompressedKb = 0,
                        homeworkImageCleared = true
                    )
                )
            }
            _events.tryEmit("Homework photos cleared to save space")
        }
    }

    fun submitHomeworkAnswer(
        sessionLogId: Long,
        studentId: Long,
        answerText: String,
        answerImages: List<String>,
        imageOriginalKb: Int,
        imageCompressedKb: Int
    ) {
        val clean = answerImages.filter { it.isNotBlank() }.take(4)
        viewModelScope.launch {
            repository.submitHomeworkAnswer(
                sessionLogId = sessionLogId,
                studentId = studentId,
                answerText = answerText,
                answerImageBase64 = clean.firstOrNull() ?: "",
                answerImages = clean,
                imageOriginalKb = imageOriginalKb,
                imageCompressedKb = imageCompressedKb
            )
            _events.tryEmit("Answer submitted")
        }
    }

    fun markSubmissionChecked(
        submissionId: Long,
        tutorRemark: String,
        clearImageNow: Boolean,
        reviewStatus: SubmissionReviewStatus = SubmissionReviewStatus.REVIEWED
    ) {
        viewModelScope.launch {
            repository.markSubmissionChecked(submissionId, tutorRemark, clearImageNow, reviewStatus)
            _events.tryEmit(
                if (clearImageNow) "${reviewStatus.label} & answer photos cleared"
                else "Marked ${reviewStatus.label}"
            )
        }
    }

    fun clearAllCheckedStorage() {
        viewModelScope.launch {
            var freedKb = repository.clearCheckedHomeworkStorage()
            val academyId = uiState.value.cloudAcademyCode
            if (academyId != null) {
                val clearableCloud = uiState.value.cloudSubmissions
                    .filter { it.checked && it.allAnswerImages().isNotEmpty() }
                for (sub in clearableCloud) {
                    val res = cloudRepo.markCloudSubmissionCheckedAndClear(
                        academyId = academyId,
                        submissionId = sub.id,
                        tutorRemark = sub.tutorRemark.ifBlank { "Checked" },
                        reviewStatus = SubmissionReviewStatus.fromString(sub.reviewStatus, sub.checked),
                        clearImageNow = true
                    )
                    if (res.isSuccess) {
                        freedKb += sub.imageCompressedKb
                    }
                }
                val completedLogs = uiState.value.sessionLogs.filter {
                    HomeworkStatus.fromString(it.homeworkStatus) == HomeworkStatus.COMPLETED &&
                        it.allHomeworkImages().isNotEmpty()
                }
                for (log in completedLogs) {
                    cloudRepo.upsertSessionLog(
                        academyId,
                        log.copy(
                            homeworkImageBase64 = "",
                            homeworkImagesJson = "[]",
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
            val state = uiState.value
            val student = state.students.firstOrNull { it.id == studentId }
            val batch = student?.let { st -> state.batches.firstOrNull { it.id == st.batchId } }
            val calc = student?.let { resolveFeeCalculation(it, batch, monthKey, state.attendanceRecords) }
            val mode = calc?.effectiveMode ?: BillingMode.MONTHLY
            val attended = calc?.attendedClassesInMonth ?: 0
            val rate = calc?.ratePerClass ?: 0.0

            repository.setFeeStatus(
                studentId = studentId,
                monthKey = monthKey,
                amount = amount,
                status = status,
                billingMode = mode,
                attendedClasses = attended,
                ratePerClass = rate
            )
            val studentUid = linkedUidForLocalStudent(studentId)
            uiState.value.cloudAcademyCode?.let { academyId ->
                val paidIso = if (status == FeeStatus.PAID) CalendarDate.today().toIso() else null
                cloudRepo.upsertFee(
                    academyId = academyId,
                    fee = FeeRecordEntity(
                        studentId = studentId,
                        monthKey = monthKey,
                        amount = amount,
                        status = status.name,
                        paidDateIso = paidIso,
                        billingMode = mode.name,
                        attendedClasses = attended,
                        ratePerClass = rate
                    ),
                    studentUid = studentUid
                )
                if (status == FeeStatus.OVERDUE && studentUid.isNotBlank()) {
                    cloudRepo.sendCloudNotification(
                        academyId = academyId,
                        title = "Fee Reminder • $monthKey",
                        message = "Tuition fee of Rs.${amount.toInt()} is marked ${status.label}. Pay anytime from the Fees tab.",
                        category = "FEE",
                        targetStudentUid = studentUid
                    )
                }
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
