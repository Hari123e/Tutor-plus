package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AttendanceStatus(val label: String, val shortCode: String) {
    PRESENT("Present", "P"),
    LATE("Late", "L"),
    ABSENT("Absent", "A"),
    EXCUSED("Excused", "E");

    companion object {
        fun fromString(value: String): AttendanceStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PRESENT
        }
    }
}

enum class FeeStatus(val label: String) {
    PAID("Paid"),
    PENDING("Pending"),
    OVERDUE("Overdue");

    companion object {
        fun fromString(value: String): FeeStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PENDING
        }
    }
}

enum class HomeworkStatus(val label: String) {
    ASSIGNED("Assigned"),
    IN_REVIEW("In Review"),
    COMPLETED("Completed"),
    NONE("No Homework");

    companion object {
        fun fromString(value: String): HomeworkStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ASSIGNED
        }
    }
}

@Entity(tableName = "batches")
data class BatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subject: String,
    val daysCsv: String,
    val timeSlot: String,
    val meetingLink: String = "",
    val defaultMonthlyFee: Double = 0.0,
    val colorIndex: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "students",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["batchId"])]
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val name: String,
    val phone: String = "",
    val monthlyFee: Double = 0.0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "attendance_records",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["batchId"]),
        Index(value = ["studentId"]),
        Index(value = ["dateIso"]),
        Index(value = ["batchId", "studentId", "dateIso"], unique = true)
    ]
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val studentId: Long,
    val dateIso: String,
    val status: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "session_logs",
    foreignKeys = [
        ForeignKey(
            entity = BatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["batchId"]),
        Index(value = ["dateIso"]),
        Index(value = ["batchId", "dateIso"], unique = true)
    ]
)
data class SessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val dateIso: String,
    val topicTaught: String = "",
    val homeworkAssigned: String = "",
    val homeworkStatus: String = HomeworkStatus.NONE.name,
    val isCancelled: Boolean = false,
    val cancellationNote: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val homeworkImageBase64: String = "",
    val homeworkImageOriginalKb: Int = 0,
    val homeworkImageCompressedKb: Int = 0,
    val homeworkImageCleared: Boolean = false
)

@Entity(
    tableName = "homework_submissions",
    foreignKeys = [
        ForeignKey(
            entity = SessionLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionLogId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionLogId"]),
        Index(value = ["studentId"]),
        Index(value = ["sessionLogId", "studentId"], unique = true)
    ]
)
data class HomeworkSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionLogId: Long,
    val studentId: Long,
    val answerText: String = "",
    val answerImageBase64: String = "",
    val imageOriginalKb: Int = 0,
    val imageCompressedKb: Int = 0,
    val isChecked: Boolean = false,
    val tutorRemark: String = "",
    val imageCleared: Boolean = false,
    val submittedAt: Long = System.currentTimeMillis(),
    val checkedAt: Long? = null
)

@Entity(
    tableName = "fee_records",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["studentId"]),
        Index(value = ["monthKey"]),
        Index(value = ["studentId", "monthKey"], unique = true)
    ]
)
data class FeeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val monthKey: String,
    val amount: Double,
    val status: String,
    val paidDateIso: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
