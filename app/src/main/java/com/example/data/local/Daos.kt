package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BatchDao {
    @Query("SELECT * FROM batches ORDER BY createdAt ASC, id ASC")
    fun observeAllBatches(): Flow<List<BatchEntity>>

    @Query("SELECT * FROM batches ORDER BY id ASC")
    suspend fun getAllBatchesOnce(): List<BatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: BatchEntity): Long

    @Update
    suspend fun updateBatch(batch: BatchEntity)

    @Delete
    suspend fun deleteBatch(batch: BatchEntity)

    @Query("UPDATE batches SET meetingLink = :link WHERE id = :batchId")
    suspend fun updateMeetingLink(batchId: Long, link: String)

    @Query("DELETE FROM batches")
    suspend fun deleteAll()
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students ORDER BY name ASC, id ASC")
    fun observeAllStudents(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students ORDER BY id ASC")
    suspend fun getAllStudentsOnce(): List<StudentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentEntity): Long

    @Update
    suspend fun updateStudent(student: StudentEntity)

    @Delete
    suspend fun deleteStudent(student: StudentEntity)

    @Query("DELETE FROM students")
    suspend fun deleteAll()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records ORDER BY dateIso DESC, id ASC")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY id ASC")
    suspend fun getAllAttendanceOnce(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendanceList(records: List<AttendanceEntity>)

    @Query("DELETE FROM attendance_records WHERE batchId = :batchId AND dateIso = :dateIso")
    suspend fun deleteForBatchAndDate(batchId: Long, dateIso: String)

    @Query("DELETE FROM attendance_records")
    suspend fun deleteAll()
}

@Dao
interface SessionLogDao {
    @Query("SELECT * FROM session_logs ORDER BY dateIso DESC, updatedAt DESC")
    fun observeAllLogs(): Flow<List<SessionLogEntity>>

    @Query("SELECT * FROM session_logs ORDER BY id ASC")
    suspend fun getAllLogsOnce(): List<SessionLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: SessionLogEntity): Long

    @Query("SELECT * FROM session_logs WHERE batchId = :batchId AND dateIso = :dateIso LIMIT 1")
    suspend fun getLogForBatchAndDate(batchId: Long, dateIso: String): SessionLogEntity?

    @Delete
    suspend fun deleteLog(log: SessionLogEntity)

    @Query("UPDATE session_logs SET homeworkImageBase64 = '', homeworkImagesJson = '[]', homeworkImageCompressedKb = 0, homeworkImageCleared = 1 WHERE id = :logId")
    suspend fun clearLogHomeworkImage(logId: Long)

    @Query("UPDATE session_logs SET homeworkImageBase64 = '', homeworkImagesJson = '[]', homeworkImageCompressedKb = 0, homeworkImageCleared = 1 WHERE homeworkStatus = 'COMPLETED' AND (homeworkImageBase64 != '' OR homeworkImagesJson != '[]')")
    suspend fun clearCompletedHomeworkImages()

    @Query("DELETE FROM session_logs")
    suspend fun deleteAll()
}

@Dao
interface HomeworkSubmissionDao {
    @Query("SELECT * FROM homework_submissions ORDER BY submittedAt DESC, id DESC")
    fun observeAllSubmissions(): Flow<List<HomeworkSubmissionEntity>>

    @Query("SELECT * FROM homework_submissions ORDER BY id ASC")
    suspend fun getAllSubmissionsOnce(): List<HomeworkSubmissionEntity>

    @Query("SELECT * FROM homework_submissions WHERE sessionLogId = :sessionLogId AND studentId = :studentId LIMIT 1")
    suspend fun getBySessionAndStudent(sessionLogId: Long, studentId: Long): HomeworkSubmissionEntity?

    @Query("SELECT * FROM homework_submissions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): HomeworkSubmissionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubmission(submission: HomeworkSubmissionEntity): Long

    @Query("UPDATE homework_submissions SET answerImageBase64 = '', answerImagesJson = '[]', imageCompressedKb = 0, imageCleared = 1 WHERE isChecked = 1 AND (answerImageBase64 != '' OR answerImagesJson != '[]')")
    suspend fun clearCheckedSubmissionImages()

    @Query("DELETE FROM homework_submissions")
    suspend fun deleteAll()
}

@Dao
interface FeeDao {
    @Query("SELECT * FROM fee_records ORDER BY monthKey DESC, id ASC")
    fun observeAllFees(): Flow<List<FeeRecordEntity>>

    @Query("SELECT * FROM fee_records ORDER BY id ASC")
    suspend fun getAllFeesOnce(): List<FeeRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFee(fee: FeeRecordEntity): Long

    @Query("SELECT * FROM fee_records WHERE studentId = :studentId AND monthKey = :monthKey LIMIT 1")
    suspend fun getFeeForStudentAndMonth(studentId: Long, monthKey: String): FeeRecordEntity?

    @Query("DELETE FROM fee_records")
    suspend fun deleteAll()
}
