package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.backup.BackupAttendance
import com.example.data.backup.BackupBatch
import com.example.data.backup.BackupFeeRecord
import com.example.data.backup.BackupHomeworkSubmission
import com.example.data.backup.BackupSessionLog
import com.example.data.backup.BackupStudent
import com.example.data.backup.RestoreSummary
import com.example.data.backup.TuitionBackupPayload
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
import com.example.util.CalendarDate
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.Flow

class TuitionRepository(private val db: AppDatabase) {
    private val batchDao = db.batchDao()
    private val studentDao = db.studentDao()
    private val attendanceDao = db.attendanceDao()
    private val sessionLogDao = db.sessionLogDao()
    private val homeworkSubmissionDao = db.homeworkSubmissionDao()
    private val feeDao = db.feeDao()

    private val moshi = Moshi.Builder().build()
    private val backupAdapter = moshi.adapter(TuitionBackupPayload::class.java).indent("  ")

    val allBatches: Flow<List<BatchEntity>> = batchDao.observeAllBatches()
    val allStudents: Flow<List<StudentEntity>> = studentDao.observeAllStudents()
    val allAttendance: Flow<List<AttendanceEntity>> = attendanceDao.observeAllAttendance()
    val allSessionLogs: Flow<List<SessionLogEntity>> = sessionLogDao.observeAllLogs()
    val allHomeworkSubmissions: Flow<List<HomeworkSubmissionEntity>> = homeworkSubmissionDao.observeAllSubmissions()
    val allFeeRecords: Flow<List<FeeRecordEntity>> = feeDao.observeAllFees()

    suspend fun saveBatch(batch: BatchEntity): Long {
        return if (batch.id == 0L) {
            batchDao.insertBatch(batch)
        } else {
            batchDao.updateBatch(batch)
            batch.id
        }
    }

    suspend fun deleteBatch(batch: BatchEntity) {
        batchDao.deleteBatch(batch)
    }

    suspend fun updateBatchMeetingLink(batchId: Long, link: String) {
        batchDao.updateMeetingLink(batchId, link.trim())
    }

    suspend fun saveStudent(student: StudentEntity): Long {
        return if (student.id == 0L) {
            studentDao.insertStudent(student)
        } else {
            studentDao.updateStudent(student)
            student.id
        }
    }

    suspend fun deleteStudent(student: StudentEntity) {
        studentDao.deleteStudent(student)
    }

    suspend fun markStudentAttendance(
        batchId: Long,
        studentId: Long,
        dateIso: String,
        status: AttendanceStatus
    ) {
        db.withTransaction {
            val existingLog = sessionLogDao.getLogForBatchAndDate(batchId, dateIso)
            if (existingLog != null && existingLog.isCancelled) {
                sessionLogDao.upsertLog(
                    existingLog.copy(
                        isCancelled = false,
                        cancellationNote = "",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            attendanceDao.upsertAttendance(
                AttendanceEntity(
                    batchId = batchId,
                    studentId = studentId,
                    dateIso = dateIso,
                    status = status.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun markAllPresent(
        batchId: Long,
        studentIds: List<Long>,
        dateIso: String
    ) {
        if (studentIds.isEmpty()) return
        db.withTransaction {
            val existingLog = sessionLogDao.getLogForBatchAndDate(batchId, dateIso)
            if (existingLog != null && existingLog.isCancelled) {
                sessionLogDao.upsertLog(
                    existingLog.copy(
                        isCancelled = false,
                        cancellationNote = "",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            val now = System.currentTimeMillis()
            val records = studentIds.map { studentId ->
                AttendanceEntity(
                    batchId = batchId,
                    studentId = studentId,
                    dateIso = dateIso,
                    status = AttendanceStatus.PRESENT.name,
                    updatedAt = now
                )
            }
            attendanceDao.upsertAttendanceList(records)
        }
    }

    suspend fun toggleClassCancelled(
        batchId: Long,
        dateIso: String,
        cancelled: Boolean,
        note: String = ""
    ) {
        db.withTransaction {
            val existing = sessionLogDao.getLogForBatchAndDate(batchId, dateIso)
            if (existing != null) {
                sessionLogDao.upsertLog(
                    existing.copy(
                        isCancelled = cancelled,
                        cancellationNote = if (cancelled) note.trim() else "",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                sessionLogDao.upsertLog(
                    SessionLogEntity(
                        batchId = batchId,
                        dateIso = dateIso,
                        isCancelled = cancelled,
                        cancellationNote = if (cancelled) note.trim() else "",
                        homeworkStatus = HomeworkStatus.NONE.name,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            if (cancelled) {
                attendanceDao.deleteForBatchAndDate(batchId, dateIso)
            }
        }
    }

    suspend fun saveSessionLog(
        batchId: Long,
        dateIso: String,
        topicTaught: String,
        homeworkAssigned: String,
        homeworkStatus: HomeworkStatus,
        isCancelled: Boolean = false,
        cancellationNote: String = "",
        homeworkImageBase64: String = "",
        homeworkImages: List<String> = emptyList(),
        homeworkImageOriginalKb: Int = 0,
        homeworkImageCompressedKb: Int = 0,
        homeworkImageCleared: Boolean = false
    ) {
        val mergedImages = if (homeworkImages.isNotEmpty()) {
            homeworkImages.filter { it.isNotBlank() }.take(4)
        } else if (homeworkImageBase64.isNotBlank()) {
            listOf(homeworkImageBase64)
        } else {
            emptyList()
        }
        val clearOnComplete = homeworkStatus == HomeworkStatus.COMPLETED && mergedImages.isNotEmpty()
        val finalList = if (clearOnComplete) emptyList() else mergedImages
        val finalBase64 = finalList.firstOrNull() ?: ""
        val finalJson = PhotoListCodec.encode(finalList)
        val finalCompressedKb = if (clearOnComplete) 0 else homeworkImageCompressedKb
        val finalCleared = homeworkImageCleared || clearOnComplete

        val existing = sessionLogDao.getLogForBatchAndDate(batchId, dateIso)
        sessionLogDao.upsertLog(
            SessionLogEntity(
                id = existing?.id ?: 0L,
                batchId = batchId,
                dateIso = dateIso,
                topicTaught = topicTaught.trim(),
                homeworkAssigned = homeworkAssigned.trim(),
                homeworkStatus = homeworkStatus.name,
                isCancelled = isCancelled,
                cancellationNote = cancellationNote.trim(),
                updatedAt = System.currentTimeMillis(),
                homeworkImageBase64 = finalBase64,
                homeworkImageOriginalKb = homeworkImageOriginalKb,
                homeworkImageCompressedKb = finalCompressedKb,
                homeworkImageCleared = finalCleared,
                homeworkImagesJson = finalJson
            )
        )
    }

    suspend fun deleteSessionLog(log: SessionLogEntity) {
        sessionLogDao.deleteLog(log)
    }

    suspend fun clearLogHomeworkImage(logId: Long) {
        sessionLogDao.clearLogHomeworkImage(logId)
    }

    suspend fun submitHomeworkAnswer(
        sessionLogId: Long,
        studentId: Long,
        answerText: String,
        answerImageBase64: String,
        answerImages: List<String> = emptyList(),
        imageOriginalKb: Int,
        imageCompressedKb: Int
    ) {
        val merged = if (answerImages.isNotEmpty()) {
            answerImages.filter { it.isNotBlank() }.take(4)
        } else if (answerImageBase64.isNotBlank()) {
            listOf(answerImageBase64)
        } else {
            emptyList()
        }
        val existing = homeworkSubmissionDao.getBySessionAndStudent(sessionLogId, studentId)
        homeworkSubmissionDao.upsertSubmission(
            HomeworkSubmissionEntity(
                id = existing?.id ?: 0L,
                sessionLogId = sessionLogId,
                studentId = studentId,
                answerText = answerText.trim(),
                answerImageBase64 = merged.firstOrNull() ?: "",
                answerImagesJson = PhotoListCodec.encode(merged),
                imageOriginalKb = imageOriginalKb,
                imageCompressedKb = imageCompressedKb,
                isChecked = false,
                reviewStatus = SubmissionReviewStatus.SUBMITTED.name,
                tutorRemark = existing?.tutorRemark ?: "",
                imageCleared = false,
                submittedAt = System.currentTimeMillis(),
                checkedAt = null
            )
        )
    }

    suspend fun markSubmissionChecked(
        submissionId: Long,
        tutorRemark: String,
        clearImageNow: Boolean,
        reviewStatus: SubmissionReviewStatus = SubmissionReviewStatus.REVIEWED
    ) {
        val existing = homeworkSubmissionDao.getById(submissionId) ?: return
        val existingImages = existing.allAnswerImages()
        val shouldClear = clearImageNow && existingImages.isNotEmpty()
        val isApproved = reviewStatus == SubmissionReviewStatus.REVIEWED
        homeworkSubmissionDao.upsertSubmission(
            existing.copy(
                isChecked = isApproved,
                reviewStatus = reviewStatus.name,
                tutorRemark = tutorRemark.trim(),
                answerImageBase64 = if (shouldClear) "" else existing.answerImageBase64,
                answerImagesJson = if (shouldClear) "[]" else PhotoListCodec.encode(existingImages),
                imageCompressedKb = if (shouldClear) 0 else existing.imageCompressedKb,
                imageCleared = existing.imageCleared || shouldClear,
                checkedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearCheckedHomeworkStorage(): Int {
        var freedKb = 0
        db.withTransaction {
            val checkedSubs = homeworkSubmissionDao.getAllSubmissionsOnce()
                .filter { it.isChecked && it.allAnswerImages().isNotEmpty() }
            freedKb += checkedSubs.sumOf { it.imageCompressedKb }
            val completedLogs = sessionLogDao.getAllLogsOnce()
                .filter {
                    HomeworkStatus.fromString(it.homeworkStatus) == HomeworkStatus.COMPLETED &&
                        it.allHomeworkImages().isNotEmpty()
                }
            freedKb += completedLogs.sumOf { it.homeworkImageCompressedKb }

            homeworkSubmissionDao.clearCheckedSubmissionImages()
            sessionLogDao.clearCompletedHomeworkImages()
        }
        return freedKb
    }

    suspend fun setFeeStatus(
        studentId: Long,
        monthKey: String,
        amount: Double,
        status: FeeStatus,
        billingMode: BillingMode = BillingMode.MONTHLY,
        attendedClasses: Int = 0,
        ratePerClass: Double = 0.0
    ) {
        val existing = feeDao.getFeeForStudentAndMonth(studentId, monthKey)
        val paidIso = if (status == FeeStatus.PAID) CalendarDate.today().toIso() else null
        feeDao.upsertFee(
            FeeRecordEntity(
                id = existing?.id ?: 0L,
                studentId = studentId,
                monthKey = monthKey,
                amount = amount,
                status = status.name,
                paidDateIso = paidIso,
                updatedAt = System.currentTimeMillis(),
                billingMode = billingMode.name,
                attendedClasses = attendedClasses,
                ratePerClass = ratePerClass
            )
        )
    }

    suspend fun exportBackupJson(): String {
        val payload = TuitionBackupPayload(
            schemaVersion = 3,
            exportedAtIso = CalendarDate.today().toIso(),
            batches = batchDao.getAllBatchesOnce().map {
                BackupBatch(
                    id = it.id,
                    name = it.name,
                    subject = it.subject,
                    daysCsv = it.daysCsv,
                    timeSlot = it.timeSlot,
                    meetingLink = it.meetingLink,
                    defaultMonthlyFee = it.defaultMonthlyFee,
                    colorIndex = it.colorIndex,
                    isActive = it.isActive,
                    createdAt = it.createdAt,
                    billingMode = it.billingMode,
                    perClassRate = it.perClassRate
                )
            },
            students = studentDao.getAllStudentsOnce().map {
                BackupStudent(
                    id = it.id,
                    batchId = it.batchId,
                    name = it.name,
                    phone = it.phone,
                    monthlyFee = it.monthlyFee,
                    isActive = it.isActive,
                    createdAt = it.createdAt,
                    billingMode = it.billingMode,
                    perClassRate = it.perClassRate
                )
            },
            attendance = attendanceDao.getAllAttendanceOnce().map {
                BackupAttendance(
                    id = it.id,
                    batchId = it.batchId,
                    studentId = it.studentId,
                    dateIso = it.dateIso,
                    status = it.status,
                    updatedAt = it.updatedAt
                )
            },
            sessionLogs = sessionLogDao.getAllLogsOnce().map {
                BackupSessionLog(
                    id = it.id,
                    batchId = it.batchId,
                    dateIso = it.dateIso,
                    topicTaught = it.topicTaught,
                    homeworkAssigned = it.homeworkAssigned,
                    homeworkStatus = it.homeworkStatus,
                    isCancelled = it.isCancelled,
                    cancellationNote = it.cancellationNote,
                    updatedAt = it.updatedAt,
                    homeworkImageBase64 = it.homeworkImageBase64,
                    homeworkImageOriginalKb = it.homeworkImageOriginalKb,
                    homeworkImageCompressedKb = it.homeworkImageCompressedKb,
                    homeworkImageCleared = it.homeworkImageCleared,
                    homeworkImagesJson = it.homeworkImagesJson
                )
            },
            homeworkSubmissions = homeworkSubmissionDao.getAllSubmissionsOnce().map {
                BackupHomeworkSubmission(
                    id = it.id,
                    sessionLogId = it.sessionLogId,
                    studentId = it.studentId,
                    answerText = it.answerText,
                    answerImageBase64 = it.answerImageBase64,
                    imageOriginalKb = it.imageOriginalKb,
                    imageCompressedKb = it.imageCompressedKb,
                    isChecked = it.isChecked,
                    tutorRemark = it.tutorRemark,
                    imageCleared = it.imageCleared,
                    submittedAt = it.submittedAt,
                    checkedAt = it.checkedAt,
                    answerImagesJson = it.answerImagesJson,
                    reviewStatus = it.reviewStatus
                )
            },
            feeRecords = feeDao.getAllFeesOnce().map {
                BackupFeeRecord(
                    id = it.id,
                    studentId = it.studentId,
                    monthKey = it.monthKey,
                    amount = it.amount,
                    status = it.status,
                    paidDateIso = it.paidDateIso,
                    updatedAt = it.updatedAt,
                    billingMode = it.billingMode,
                    attendedClasses = it.attendedClasses,
                    ratePerClass = it.ratePerClass
                )
            }
        )
        return backupAdapter.toJson(payload)
    }

    suspend fun importBackupJson(json: String): RestoreSummary {
        val payload = backupAdapter.fromJson(json)
            ?: throw IllegalArgumentException("Invalid backup file format.")

        db.withTransaction {
            homeworkSubmissionDao.deleteAll()
            feeDao.deleteAll()
            sessionLogDao.deleteAll()
            attendanceDao.deleteAll()
            studentDao.deleteAll()
            batchDao.deleteAll()

            val batchIdMap = mutableMapOf<Long, Long>()
            for (b in payload.batches) {
                val newId = batchDao.insertBatch(
                    BatchEntity(
                        id = 0L,
                        name = b.name,
                        subject = b.subject,
                        daysCsv = b.daysCsv,
                        timeSlot = b.timeSlot,
                        meetingLink = b.meetingLink,
                        defaultMonthlyFee = b.defaultMonthlyFee,
                        colorIndex = b.colorIndex,
                        isActive = b.isActive,
                        createdAt = b.createdAt,
                        billingMode = b.billingMode,
                        perClassRate = b.perClassRate
                    )
                )
                batchIdMap[b.id] = newId
            }

            val studentIdMap = mutableMapOf<Long, Long>()
            for (s in payload.students) {
                val mappedBatchId = batchIdMap[s.batchId] ?: continue
                val newId = studentDao.insertStudent(
                    StudentEntity(
                        id = 0L,
                        batchId = mappedBatchId,
                        name = s.name,
                        phone = s.phone,
                        monthlyFee = s.monthlyFee,
                        isActive = s.isActive,
                        createdAt = s.createdAt,
                        billingMode = s.billingMode,
                        perClassRate = s.perClassRate
                    )
                )
                studentIdMap[s.id] = newId
            }

            for (a in payload.attendance) {
                val mappedBatchId = batchIdMap[a.batchId] ?: continue
                val mappedStudentId = studentIdMap[a.studentId] ?: continue
                attendanceDao.upsertAttendance(
                    AttendanceEntity(
                        id = 0L,
                        batchId = mappedBatchId,
                        studentId = mappedStudentId,
                        dateIso = a.dateIso,
                        status = a.status,
                        updatedAt = a.updatedAt
                    )
                )
            }

            val logIdMap = mutableMapOf<Long, Long>()
            for (log in payload.sessionLogs) {
                val mappedBatchId = batchIdMap[log.batchId] ?: continue
                val newLogId = sessionLogDao.upsertLog(
                    SessionLogEntity(
                        id = 0L,
                        batchId = mappedBatchId,
                        dateIso = log.dateIso,
                        topicTaught = log.topicTaught,
                        homeworkAssigned = log.homeworkAssigned,
                        homeworkStatus = log.homeworkStatus,
                        isCancelled = log.isCancelled,
                        cancellationNote = log.cancellationNote,
                        updatedAt = log.updatedAt,
                        homeworkImageBase64 = log.homeworkImageBase64,
                        homeworkImageOriginalKb = log.homeworkImageOriginalKb,
                        homeworkImageCompressedKb = log.homeworkImageCompressedKb,
                        homeworkImageCleared = log.homeworkImageCleared,
                        homeworkImagesJson = log.homeworkImagesJson
                    )
                )
                logIdMap[log.id] = newLogId
            }

            for (sub in payload.homeworkSubmissions) {
                val mappedLogId = logIdMap[sub.sessionLogId] ?: continue
                val mappedStudentId = studentIdMap[sub.studentId] ?: continue
                homeworkSubmissionDao.upsertSubmission(
                    HomeworkSubmissionEntity(
                        id = 0L,
                        sessionLogId = mappedLogId,
                        studentId = mappedStudentId,
                        answerText = sub.answerText,
                        answerImageBase64 = sub.answerImageBase64,
                        imageOriginalKb = sub.imageOriginalKb,
                        imageCompressedKb = sub.imageCompressedKb,
                        isChecked = sub.isChecked,
                        tutorRemark = sub.tutorRemark,
                        imageCleared = sub.imageCleared,
                        submittedAt = sub.submittedAt,
                        checkedAt = sub.checkedAt,
                        answerImagesJson = sub.answerImagesJson,
                        reviewStatus = sub.reviewStatus
                    )
                )
            }

            for (fee in payload.feeRecords) {
                val mappedStudentId = studentIdMap[fee.studentId] ?: continue
                feeDao.upsertFee(
                    FeeRecordEntity(
                        id = 0L,
                        studentId = mappedStudentId,
                        monthKey = fee.monthKey,
                        amount = fee.amount,
                        status = fee.status,
                        paidDateIso = fee.paidDateIso,
                        updatedAt = fee.updatedAt,
                        billingMode = fee.billingMode,
                        attendedClasses = fee.attendedClasses,
                        ratePerClass = fee.ratePerClass
                    )
                )
            }
        }

        return RestoreSummary(
            batchCount = payload.batches.size,
            studentCount = payload.students.size,
            attendanceCount = payload.attendance.size,
            sessionLogCount = payload.sessionLogs.size,
            feeRecordCount = payload.feeRecords.size
        )
    }

    /**
     * Explicit user-triggered sample data loader so first-time evaluators can explore
     * calendar indicators, attendance history, fees, and live links on demand.
     */
    suspend fun loadSampleTuitionData() {
        val today = CalendarDate.today()
        val month = today.toYearMonth()
        val todayCode = today.dayOfWeekCode()

        db.withTransaction {
            val mathBatchId = batchDao.insertBatch(
                BatchEntity(
                    name = "Grade 10 Mathematics",
                    subject = "Mathematics",
                    daysCsv = listOf("MON", "WED", "FRI", todayCode).distinct().joinToString(","),
                    timeSlot = "5:00 PM - 6:00 PM",
                    meetingLink = "https://meet.google.com/abc-mnop-xyz",
                    defaultMonthlyFee = 1500.0,
                    colorIndex = 0
                )
            )
            val physicsBatchId = batchDao.insertBatch(
                BatchEntity(
                    name = "AP Physics Mechanics",
                    subject = "Physics",
                    daysCsv = listOf("TUE", "THU", "SAT", todayCode).distinct().joinToString(","),
                    timeSlot = "6:30 PM - 7:30 PM",
                    meetingLink = "https://zoom.us/j/98452103456",
                    defaultMonthlyFee = 1800.0,
                    colorIndex = 1
                )
            )
            val englishBatchId = batchDao.insertBatch(
                BatchEntity(
                    name = "Academic Writing Studio",
                    subject = "English",
                    daysCsv = "SAT,SUN",
                    timeSlot = "10:00 AM - 11:00 AM",
                    meetingLink = "https://meet.google.com/eng-stud-204",
                    defaultMonthlyFee = 1200.0,
                    colorIndex = 2
                )
            )

            val s1 = studentDao.insertStudent(StudentEntity(batchId = mathBatchId, name = "Aarav Sharma", phone = "+91 98100 11223", monthlyFee = 1500.0))
            val s2 = studentDao.insertStudent(StudentEntity(batchId = mathBatchId, name = "Maya Lin", phone = "+91 98100 44556", monthlyFee = 1500.0))
            val s3 = studentDao.insertStudent(StudentEntity(batchId = mathBatchId, name = "Rohan Verma", phone = "+91 98100 77889", monthlyFee = 1500.0))
            val s4 = studentDao.insertStudent(StudentEntity(batchId = physicsBatchId, name = "Elena Gomez", phone = "+91 98220 33445", monthlyFee = 1800.0))
            val s5 = studentDao.insertStudent(StudentEntity(batchId = physicsBatchId, name = "Kabir Patel", phone = "+91 98220 66778", monthlyFee = 1800.0))
            val s6 = studentDao.insertStudent(StudentEntity(batchId = englishBatchId, name = "Sofia Chen", phone = "+91 98330 99001", monthlyFee = 1200.0))

            // Fees for current month
            feeDao.upsertFee(FeeRecordEntity(studentId = s1, monthKey = month.toKey(), amount = 1500.0, status = FeeStatus.PAID.name, paidDateIso = today.toIso()))
            feeDao.upsertFee(FeeRecordEntity(studentId = s2, monthKey = month.toKey(), amount = 1500.0, status = FeeStatus.PENDING.name))
            feeDao.upsertFee(FeeRecordEntity(studentId = s3, monthKey = month.toKey(), amount = 1500.0, status = FeeStatus.OVERDUE.name))
            feeDao.upsertFee(FeeRecordEntity(studentId = s4, monthKey = month.toKey(), amount = 1800.0, status = FeeStatus.PAID.name, paidDateIso = today.toIso()))
            feeDao.upsertFee(FeeRecordEntity(studentId = s5, monthKey = month.toKey(), amount = 1800.0, status = FeeStatus.PENDING.name))
            feeDao.upsertFee(FeeRecordEntity(studentId = s6, monthKey = month.toKey(), amount = 1200.0, status = FeeStatus.PAID.name, paidDateIso = today.toIso()))

            // Past dates within current month (safe clamping to >= 1)
            val d1 = CalendarDate(month.year, month.month, maxOf(1, today.day - 6)).toIso()
            val d2 = CalendarDate(month.year, month.month, maxOf(1, today.day - 4)).toIso()
            val d3 = CalendarDate(month.year, month.month, maxOf(1, today.day - 2)).toIso()
            val dToday = today.toIso()

            // Full attendance day (Green)
            if (d1 != dToday) {
                sessionLogDao.upsertLog(
                    SessionLogEntity(
                        batchId = mathBatchId,
                        dateIso = d1,
                        topicTaught = "Quadratic Equations & Discriminant",
                        homeworkAssigned = "Exercise 4.2 Q1–Q10",
                        homeworkStatus = HomeworkStatus.COMPLETED.name
                    )
                )
                attendanceDao.upsertAttendanceList(
                    listOf(
                        AttendanceEntity(batchId = mathBatchId, studentId = s1, dateIso = d1, status = AttendanceStatus.PRESENT.name),
                        AttendanceEntity(batchId = mathBatchId, studentId = s2, dateIso = d1, status = AttendanceStatus.PRESENT.name),
                        AttendanceEntity(batchId = mathBatchId, studentId = s3, dateIso = d1, status = AttendanceStatus.PRESENT.name)
                    )
                )
            }

            // Partial attendance day (Yellow/Amber)
            if (d2 != dToday && d2 != d1) {
                sessionLogDao.upsertLog(
                    SessionLogEntity(
                        batchId = physicsBatchId,
                        dateIso = d2,
                        topicTaught = "Newton's Laws & Free Body Diagrams",
                        homeworkAssigned = "Solve 5 pulley problems",
                        homeworkStatus = HomeworkStatus.IN_REVIEW.name
                    )
                )
                attendanceDao.upsertAttendanceList(
                    listOf(
                        AttendanceEntity(batchId = physicsBatchId, studentId = s4, dateIso = d2, status = AttendanceStatus.PRESENT.name),
                        AttendanceEntity(batchId = physicsBatchId, studentId = s5, dateIso = d2, status = AttendanceStatus.ABSENT.name)
                    )
                )
            }

            // Cancelled class day (Red)
            if (d3 != dToday && d3 != d2 && d3 != d1) {
                sessionLogDao.upsertLog(
                    SessionLogEntity(
                        batchId = mathBatchId,
                        dateIso = d3,
                        topicTaught = "",
                        homeworkAssigned = "",
                        homeworkStatus = HomeworkStatus.NONE.name,
                        isCancelled = true,
                        cancellationNote = "Rescheduled due to school exam"
                    )
                )
            }

            // Today's active topic & homework
            sessionLogDao.upsertLog(
                SessionLogEntity(
                    batchId = mathBatchId,
                    dateIso = dToday,
                    topicTaught = "Trigonometric Identities & Proofs",
                    homeworkAssigned = "Prove 8 identities from Worksheet #5",
                    homeworkStatus = HomeworkStatus.ASSIGNED.name
                )
            )
            sessionLogDao.upsertLog(
                SessionLogEntity(
                    batchId = physicsBatchId,
                    dateIso = dToday,
                    topicTaught = "Work, Energy & Conservation Theorem",
                    homeworkAssigned = "Read Ch. 6 & attempt numericals 1-6",
                    homeworkStatus = HomeworkStatus.ASSIGNED.name
                )
            )
        }
    }
}
