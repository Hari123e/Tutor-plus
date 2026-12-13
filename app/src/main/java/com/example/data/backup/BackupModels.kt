package com.example.data.backup

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TuitionBackupPayload(
    val schemaVersion: Int = 3,
    val exportedAtIso: String,
    val batches: List<BackupBatch> = emptyList(),
    val students: List<BackupStudent> = emptyList(),
    val attendance: List<BackupAttendance> = emptyList(),
    val sessionLogs: List<BackupSessionLog> = emptyList(),
    val homeworkSubmissions: List<BackupHomeworkSubmission> = emptyList(),
    val feeRecords: List<BackupFeeRecord> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupBatch(
    val id: Long,
    val name: String,
    val subject: String,
    val daysCsv: String,
    val timeSlot: String,
    val meetingLink: String,
    val defaultMonthlyFee: Double,
    val colorIndex: Int,
    val isActive: Boolean,
    val createdAt: Long,
    val billingMode: String = "MONTHLY",
    val perClassRate: Double = 200.0
)

@JsonClass(generateAdapter = true)
data class BackupStudent(
    val id: Long,
    val batchId: Long,
    val name: String,
    val phone: String,
    val monthlyFee: Double,
    val isActive: Boolean,
    val createdAt: Long,
    val billingMode: String = "INHERIT",
    val perClassRate: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class BackupAttendance(
    val id: Long,
    val batchId: Long,
    val studentId: Long,
    val dateIso: String,
    val status: String,
    val updatedAt: Long
)

@JsonClass(generateAdapter = true)
data class BackupSessionLog(
    val id: Long,
    val batchId: Long,
    val dateIso: String,
    val topicTaught: String,
    val homeworkAssigned: String,
    val homeworkStatus: String,
    val isCancelled: Boolean,
    val cancellationNote: String,
    val updatedAt: Long,
    val homeworkImageBase64: String = "",
    val homeworkImageOriginalKb: Int = 0,
    val homeworkImageCompressedKb: Int = 0,
    val homeworkImageCleared: Boolean = false,
    val homeworkImagesJson: String = "[]"
)

@JsonClass(generateAdapter = true)
data class BackupHomeworkSubmission(
    val id: Long,
    val sessionLogId: Long,
    val studentId: Long,
    val answerText: String,
    val answerImageBase64: String = "",
    val imageOriginalKb: Int = 0,
    val imageCompressedKb: Int = 0,
    val isChecked: Boolean = false,
    val tutorRemark: String = "",
    val imageCleared: Boolean = false,
    val submittedAt: Long = 0L,
    val checkedAt: Long? = null,
    val answerImagesJson: String = "[]",
    val reviewStatus: String = "SUBMITTED"
)

@JsonClass(generateAdapter = true)
data class BackupFeeRecord(
    val id: Long,
    val studentId: Long,
    val monthKey: String,
    val amount: Double,
    val status: String,
    val paidDateIso: String?,
    val updatedAt: Long,
    val billingMode: String = "MONTHLY",
    val attendedClasses: Int = 0,
    val ratePerClass: Double = 0.0
)

data class RestoreSummary(
    val batchCount: Int,
    val studentCount: Int,
    val attendanceCount: Int,
    val sessionLogCount: Int,
    val feeRecordCount: Int
)
