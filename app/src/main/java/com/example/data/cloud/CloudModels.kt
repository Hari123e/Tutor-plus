package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudAcademy(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyName: String = "Bindu's Academy",
    val tutorName: String = "Tutor",
    val memberUids: List<String> = emptyList(),
    val batchIds: List<String> = emptyList(),
    val sessionLogIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudBatch(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyId: String = "",
    val localBatchId: Long = 0L,
    val name: String = "",
    val subject: String = "",
    val daysCsv: String = "",
    val timeSlot: String = "",
    val meetingLink: String = "",
    val defaultMonthlyFee: Double = 0.0,
    val colorIndex: Int = 0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSessionLog(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyId: String = "",
    val batchId: String = "",
    val localBatchId: Long = 0L,
    val dateIso: String = "",
    val topicTaught: String = "",
    val homeworkAssigned: String = "",
    val homeworkStatus: String = "NONE",
    val cancelled: Boolean = false,
    val cancellationNote: String = "",
    val homeworkImageBase64: String = "",
    val homeworkImageOriginalKb: Int = 0,
    val homeworkImageCompressedKb: Int = 0,
    val homeworkImageCleared: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudEnrollment(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyId: String = "",
    val studentUid: String = "",
    val studentName: String = "",
    val batchId: String = "",
    val linkedStudentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudStudent(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyId: String = "",
    val localStudentId: Long = 0L,
    val batchId: String = "",
    val localBatchId: Long = 0L,
    val name: String = "",
    val phone: String = "",
    val monthlyFee: Double = 0.0,
    val active: Boolean = true,
    val linkedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAttendance(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyId: String = "",
    val batchId: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val dateIso: String = "",
    val status: String = "PRESENT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSubmission(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyId: String = "",
    val sessionLogId: String = "",
    val studentUid: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val answerText: String = "",
    val answerImageBase64: String = "",
    val imageOriginalKb: Int = 0,
    val imageCompressedKb: Int = 0,
    val checked: Boolean = false,
    val tutorRemark: String = "",
    val imageCleared: Boolean = false,
    @ServerTimestamp val submittedAt: Timestamp? = null,
    val checkedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudFeeRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val academyId: String = "",
    val studentId: String = "",
    val studentUid: String = "",
    val monthKey: String = "",
    val amount: Double = 0.0,
    val status: String = "PENDING",
    val paidDateIso: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudClassroomState(
    val ownedAcademy: CloudAcademy? = null,
    val joinedAcademy: CloudAcademy? = null,
    val joinedAcademyId: String? = null,
    val cloudBatches: List<CloudBatch> = emptyList(),
    val cloudSessionLogs: List<CloudSessionLog> = emptyList(),
    val cloudSubmissions: List<CloudSubmission> = emptyList(),
    val cloudAttendance: List<CloudAttendance> = emptyList(),
    val cloudEnrollments: List<CloudEnrollment> = emptyList(),
    val cloudStudents: List<CloudStudent> = emptyList(),
    val cloudFees: List<CloudFeeRecord> = emptyList(),
    val syncError: String? = null,
    val isSyncing: Boolean = false
)
