package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.AttendanceEntity
import com.example.data.local.BatchEntity
import com.example.data.local.FeeRecordEntity
import com.example.data.local.HomeworkSubmissionEntity
import com.example.data.local.SessionLogEntity
import com.example.data.local.StudentEntity
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val PREF_CLOUD_PREFIX = "bindu_cloud_prefs_"
private const val KEY_JOINED_ACADEMY = "joined_academy_id"
private const val KEY_STUDENT_DISPLAY_NAME = "joined_student_name"

@OptIn(ExperimentalCoroutinesApi::class)
class CloudSyncRepository(
    context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
) {
    private val appContext = context.applicationContext

    private fun userPrefs(uid: String) =
        appContext.getSharedPreferences("${PREF_CLOUD_PREFIX}$uid", Context.MODE_PRIVATE)

    fun getSavedJoinedAcademyId(uid: String): String? =
        userPrefs(uid).getString(KEY_JOINED_ACADEMY, null)?.takeIf { it.isNotBlank() }

    fun saveJoinedAcademyId(uid: String, academyId: String?, studentName: String? = null) {
        userPrefs(uid).edit().apply {
            if (academyId.isNullOrBlank()) remove(KEY_JOINED_ACADEMY)
            else putString(KEY_JOINED_ACADEMY, academyId.trim().uppercase())
            if (!studentName.isNullOrBlank()) putString(KEY_STUDENT_DISPLAY_NAME, studentName.trim())
        }.apply()
    }

    fun getSavedJoinedStudentName(uid: String): String =
        userPrefs(uid).getString(KEY_STUDENT_DISPLAY_NAME, null) ?: ""

    private fun currentUid(): String? = auth.currentUser?.uid

    fun generateDefaultAcademyCode(uid: String): String {
        val clean = uid.filter { it.isLetterOrDigit() }.uppercase()
        val suffix = if (clean.length >= 5) clean.take(5) else clean.padEnd(5, 'X')
        return "BND$suffix"
    }

    // --- Observers ---

    fun observeOwnedAcademy(uid: String): Flow<CloudAcademy?> {
        val path = "academies"
        return firestore.collection(path)
            .whereEqualTo("ownerUid", uid)
            .limit(1)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.firstOrNull()?.toObjectWithEstimate(CloudAcademy::class.java)
            }
            .catch { error ->
                val fsEx = error.unwrapFirestoreException()
                if (fsEx != null) {
                    handleFirestoreError(fsEx, OperationType.LIST, path)
                    emit(null)
                } else {
                    throw error
                }
            }
    }

    fun observeAcademyById(academyId: String): Flow<CloudAcademy?> {
        if (academyId.isBlank()) return flowOf(null)
        val path = "academies/$academyId"
        return firestore.document(path)
            .snapshots()
            .map { doc ->
                if (doc.exists()) doc.toObjectWithEstimate(CloudAcademy::class.java) else null
            }
            .catch { error ->
                val fsEx = error.unwrapFirestoreException()
                if (fsEx != null) {
                    handleFirestoreError(fsEx, OperationType.GET, path)
                    emit(null)
                } else {
                    throw error
                }
            }
    }

    fun observeTutorWorkspace(uid: String, academyId: String): Flow<CloudClassroomState> {
        val batchesFlow = observeCollectionByOwner(
            path = "academies/$academyId/batches",
            uid = uid,
            clazz = CloudBatch::class.java
        )
        val logsFlow = observeCollectionByOwner(
            path = "academies/$academyId/session_logs",
            uid = uid,
            clazz = CloudSessionLog::class.java
        )
        val submissionsFlow = observeCollectionByOwner(
            path = "academies/$academyId/submissions",
            uid = uid,
            clazz = CloudSubmission::class.java
        )
        val enrollmentsFlow = observeCollectionByOwner(
            path = "academies/$academyId/enrollments",
            uid = uid,
            clazz = CloudEnrollment::class.java
        )
        val studentsFlow = observeCollectionByOwner(
            path = "academies/$academyId/students",
            uid = uid,
            clazz = CloudStudent::class.java
        )

        return combine(
            observeAcademyById(academyId),
            batchesFlow,
            logsFlow,
            submissionsFlow,
            enrollmentsFlow,
            studentsFlow
        ) { args ->
            val academy = args[0] as CloudAcademy?
            @Suppress("UNCHECKED_CAST")
            val batches = args[1] as List<CloudBatch>
            @Suppress("UNCHECKED_CAST")
            val logs = args[2] as List<CloudSessionLog>
            @Suppress("UNCHECKED_CAST")
            val submissions = args[3] as List<CloudSubmission>
            @Suppress("UNCHECKED_CAST")
            val enrollments = args[4] as List<CloudEnrollment>
            @Suppress("UNCHECKED_CAST")
            val students = args[5] as List<CloudStudent>

            CloudClassroomState(
                ownedAcademy = academy,
                cloudBatches = batches.filter { it.active }.sortedBy { it.localBatchId },
                cloudSessionLogs = logs.sortedByDescending { it.dateIso },
                cloudSubmissions = submissions,
                cloudEnrollments = enrollments,
                cloudStudents = students
            )
        }
    }

    fun observeStudentJoinedClassroom(uid: String, academyId: String): Flow<CloudClassroomState> {
        if (academyId.isBlank()) return flowOf(CloudClassroomState())
        return observeAcademyById(academyId).flatMapLatest { academy ->
            if (academy == null || uid !in academy.memberUids) {
                flowOf(CloudClassroomState(joinedAcademy = academy, joinedAcademyId = academyId))
            } else {
                val batchFlows = observeDocsByIds(
                    basePath = "academies/$academyId/batches",
                    ids = academy.batchIds,
                    clazz = CloudBatch::class.java
                )
                val logFlows = observeDocsByIds(
                    basePath = "academies/$academyId/session_logs",
                    ids = academy.sessionLogIds,
                    clazz = CloudSessionLog::class.java
                )
                val mySubmissionsFlow = observeCollectionByField(
                    path = "academies/$academyId/submissions",
                    field = "studentUid",
                    value = uid,
                    clazz = CloudSubmission::class.java
                )
                val myAttendanceFlow = observeCollectionByField(
                    path = "academies/$academyId/attendance",
                    field = "studentUid",
                    value = uid,
                    clazz = CloudAttendance::class.java
                )
                val myStudentsFlow = observeCollectionByField(
                    path = "academies/$academyId/students",
                    field = "linkedUid",
                    value = uid,
                    clazz = CloudStudent::class.java
                )
                val myFeesFlow = observeCollectionByField(
                    path = "academies/$academyId/fees",
                    field = "studentUid",
                    value = uid,
                    clazz = CloudFeeRecord::class.java
                )

                combine(
                    batchFlows,
                    logFlows,
                    mySubmissionsFlow,
                    myAttendanceFlow,
                    myStudentsFlow,
                    myFeesFlow
                ) { args ->
                    @Suppress("UNCHECKED_CAST")
                    val batches = args[0] as List<CloudBatch>
                    @Suppress("UNCHECKED_CAST")
                    val logs = args[1] as List<CloudSessionLog>
                    @Suppress("UNCHECKED_CAST")
                    val subs = args[2] as List<CloudSubmission>
                    @Suppress("UNCHECKED_CAST")
                    val att = args[3] as List<CloudAttendance>
                    @Suppress("UNCHECKED_CAST")
                    val students = args[4] as List<CloudStudent>
                    @Suppress("UNCHECKED_CAST")
                    val fees = args[5] as List<CloudFeeRecord>

                    CloudClassroomState(
                        joinedAcademy = academy,
                        joinedAcademyId = academyId,
                        cloudBatches = batches.filter { it.active }.sortedBy { it.localBatchId },
                        cloudSessionLogs = logs.sortedByDescending { it.dateIso },
                        cloudSubmissions = subs,
                        cloudAttendance = att.sortedByDescending { it.dateIso },
                        cloudStudents = students,
                        cloudFees = fees
                    )
                }
            }
        }
    }

    private fun <T> observeCollectionByOwner(
        path: String,
        uid: String,
        clazz: Class<T>
    ): Flow<List<T>> = observeCollectionByField(path, "ownerUid", uid, clazz)

    private fun <T> observeCollectionByField(
        path: String,
        field: String,
        value: String,
        clazz: Class<T>
    ): Flow<List<T>> {
        return firestore.collection(path)
            .whereEqualTo(field, value)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { it.toObjectWithEstimate(clazz) }
            }
            .catch { error ->
                val fsEx = error.unwrapFirestoreException()
                if (fsEx != null) {
                    handleFirestoreError(fsEx, OperationType.LIST, path)
                    emit(emptyList())
                } else {
                    throw error
                }
            }
    }

    private inline fun <reified T> observeDocsByIds(
        basePath: String,
        ids: List<String>,
        clazz: Class<T>
    ): Flow<List<T>> {
        val cleanIds = ids.distinct().filter { it.matches(VALID_ID_REGEX) }
        if (cleanIds.isEmpty()) return flowOf(emptyList())
        val docFlows = cleanIds.map { docId ->
            val docPath = "$basePath/$docId"
            firestore.document(docPath)
                .snapshots()
                .map { doc ->
                    if (doc.exists()) doc.toObjectWithEstimate(clazz) else null
                }
                .catch { error ->
                    val fsEx = error.unwrapFirestoreException()
                    if (fsEx != null) {
                        handleFirestoreError(fsEx, OperationType.GET, docPath)
                        emit(null)
                    } else {
                        throw error
                    }
                }
        }
        return combine(docFlows) { items ->
            items.filterNotNull()
        }
    }

    private fun <T> DocumentSnapshot.toObjectWithEstimate(clazz: Class<T>): T? {
        return toObject(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    }

    // --- Tutor Cloud Mutations ---

    suspend fun ensureOrCreateTutorAcademy(
        academyName: String = "Bindu's Academy",
        tutorName: String = "Bindu"
    ): Result<CloudAcademy> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val existing = try {
                firestore.collection("academies")
                    .whereEqualTo("ownerUid", uid)
                    .limit(1)
                    .get(Source.SERVER)
                    .await()
            } catch (_: Exception) {
                firestore.collection("academies")
                    .whereEqualTo("ownerUid", uid)
                    .limit(1)
                    .get()
                    .await()
            }
                .documents
                .firstOrNull()
                ?.toObjectWithEstimate(CloudAcademy::class.java)
            if (existing != null) {
                return Result.success(existing)
            }

            val code = generateDefaultAcademyCode(uid)
            val path = "academies/$code"
            val existingByCode = try {
                firestore.document(path).get(Source.SERVER).await()
            } catch (_: Exception) {
                firestore.document(path).get().await()
            }
            if (existingByCode.exists()) {
                val parsed = existingByCode.toObjectWithEstimate(CloudAcademy::class.java)
                if (parsed != null && parsed.ownerUid == uid) {
                    return Result.success(parsed)
                }
            }

            val payload = hashMapOf(
                "ownerUid" to uid,
                "academyName" to academyName.trim().take(80).ifEmpty { "Bindu's Academy" },
                "tutorName" to tutorName.trim().take(80).ifEmpty { "Tutor" },
                "memberUids" to emptyList<String>(),
                "batchIds" to emptyList<String>(),
                "sessionLogIds" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            firestore.document(path).set(payload).await()
            val created = firestore.document(path).get().await()
                .toObjectWithEstimate(CloudAcademy::class.java)
                ?: CloudAcademy(id = code, ownerUid = uid, academyName = academyName, tutorName = tutorName)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "academies")
            Result.failure(e)
        }
    }

    suspend fun syncFullLocalWorkspaceToCloud(
        academyId: String,
        batches: List<BatchEntity>,
        students: List<StudentEntity>,
        attendance: List<AttendanceEntity>,
        logs: List<SessionLogEntity>,
        fees: List<FeeRecordEntity>,
        existingLinkedUids: Map<String, String>
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val batchDocIds = mutableListOf<String>()
            val logDocIds = mutableListOf<String>()

            for (batch in batches.take(50)) {
                val bId = "b_${batch.id}"
                batchDocIds.add(bId)
                upsertBatch(academyId, batch).getOrThrow()
            }
            for (student in students.take(100)) {
                val sDocId = "s_${student.id}"
                val linkedUid = existingLinkedUids[sDocId] ?: ""
                upsertStudent(academyId, student, linkedUid).getOrThrow()
            }
            for (log in logs.take(250)) {
                val lId = sessionLogDocId(log.batchId, log.dateIso)
                logDocIds.add(lId)
                upsertSessionLog(academyId, log).getOrThrow()
            }
            for (att in attendance) {
                val sDocId = "s_${att.studentId}"
                val linkedUid = existingLinkedUids[sDocId] ?: ""
                upsertAttendance(academyId, att, linkedUid).getOrThrow()
            }
            for (fee in fees) {
                val sDocId = "s_${fee.studentId}"
                val linkedUid = existingLinkedUids[sDocId] ?: ""
                upsertFee(academyId, fee, linkedUid).getOrThrow()
            }

            firestore.document("academies/$academyId").update(
                mapOf(
                    "batchIds" to batchDocIds.distinct().take(50),
                    "sessionLogIds" to logDocIds.distinct().take(250),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "academies/$academyId")
            Result.failure(e)
        }
    }

    suspend fun upsertBatch(academyId: String, batch: BatchEntity): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val bId = "b_${batch.id}"
        val path = "academies/$academyId/batches/$bId"
        return try {
            val doc = firestore.document(path).get().await()
            if (doc.exists()) {
                firestore.document(path).update(
                    mapOf(
                        "localBatchId" to batch.id,
                        "name" to batch.name.trim().take(80).ifEmpty { "Batch" },
                        "subject" to batch.subject.trim().take(80).ifEmpty { "Subject" },
                        "daysCsv" to batch.daysCsv.trim().take(40).ifEmpty { "MON,WED,FRI" },
                        "timeSlot" to batch.timeSlot.trim().take(60).ifEmpty { "5:00 PM" },
                        "meetingLink" to batch.meetingLink.trim().take(300),
                        "defaultMonthlyFee" to batch.defaultMonthlyFee.coerceIn(0.0, 1000000.0),
                        "colorIndex" to batch.colorIndex.coerceIn(0, 20),
                        "active" to batch.isActive,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = hashMapOf(
                    "ownerUid" to uid,
                    "academyId" to academyId,
                    "localBatchId" to batch.id,
                    "name" to batch.name.trim().take(80).ifEmpty { "Batch" },
                    "subject" to batch.subject.trim().take(80).ifEmpty { "Subject" },
                    "daysCsv" to batch.daysCsv.trim().take(40).ifEmpty { "MON,WED,FRI" },
                    "timeSlot" to batch.timeSlot.trim().take(60).ifEmpty { "5:00 PM" },
                    "meetingLink" to batch.meetingLink.trim().take(300),
                    "defaultMonthlyFee" to batch.defaultMonthlyFee.coerceIn(0.0, 1000000.0),
                    "colorIndex" to batch.colorIndex.coerceIn(0, 20),
                    "active" to batch.isActive,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.document(path).set(payload).await()
                firestore.document("academies/$academyId").update(
                    mapOf(
                        "batchIds" to FieldValue.arrayUnion(bId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBatch(academyId: String, localBatchId: Long): Result<Unit> {
        val bId = "b_$localBatchId"
        val path = "academies/$academyId/batches/$bId"
        return try {
            firestore.document(path).delete().await()
            firestore.document("academies/$academyId").update(
                mapOf(
                    "batchIds" to FieldValue.arrayRemove(bId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertStudent(
        academyId: String,
        student: StudentEntity,
        linkedUid: String = ""
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val sId = "s_${student.id}"
        val bId = "b_${student.batchId}"
        val path = "academies/$academyId/students/$sId"
        return try {
            val doc = firestore.document(path).get().await()
            if (doc.exists()) {
                val existingLinked = doc.getString("linkedUid") ?: ""
                val resolvedUid = linkedUid.ifBlank { existingLinked }
                firestore.document(path).update(
                    mapOf(
                        "localStudentId" to student.id,
                        "batchId" to bId,
                        "localBatchId" to student.batchId,
                        "name" to student.name.trim().take(80).ifEmpty { "Student" },
                        "phone" to student.phone.trim().take(30),
                        "monthlyFee" to student.monthlyFee.coerceIn(0.0, 1000000.0),
                        "active" to student.isActive,
                        "linkedUid" to resolvedUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = hashMapOf(
                    "ownerUid" to uid,
                    "academyId" to academyId,
                    "localStudentId" to student.id,
                    "batchId" to bId,
                    "localBatchId" to student.batchId,
                    "name" to student.name.trim().take(80).ifEmpty { "Student" },
                    "phone" to student.phone.trim().take(30),
                    "monthlyFee" to student.monthlyFee.coerceIn(0.0, 1000000.0),
                    "active" to student.isActive,
                    "linkedUid" to linkedUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.document(path).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudent(academyId: String, localStudentId: Long): Result<Unit> {
        val path = "academies/$academyId/students/s_$localStudentId"
        return try {
            firestore.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSessionLog(academyId: String, log: SessionLogEntity): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val lId = sessionLogDocId(log.batchId, log.dateIso)
        val bId = "b_${log.batchId}"
        val path = "academies/$academyId/session_logs/$lId"
        return try {
            val doc = firestore.document(path).get().await()
            val safeImg = log.homeworkImageBase64.take(250000)
            if (doc.exists()) {
                firestore.document(path).update(
                    mapOf(
                        "batchId" to bId,
                        "localBatchId" to log.batchId,
                        "dateIso" to log.dateIso.take(10),
                        "topicTaught" to log.topicTaught.take(500),
                        "homeworkAssigned" to log.homeworkAssigned.take(1000),
                        "homeworkStatus" to log.homeworkStatus,
                        "cancelled" to log.isCancelled,
                        "cancellationNote" to log.cancellationNote.take(300),
                        "homeworkImageBase64" to safeImg,
                        "homeworkImageOriginalKb" to log.homeworkImageOriginalKb.coerceIn(0, 100000),
                        "homeworkImageCompressedKb" to log.homeworkImageCompressedKb.coerceIn(0, 1000),
                        "homeworkImageCleared" to log.homeworkImageCleared,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = hashMapOf(
                    "ownerUid" to uid,
                    "academyId" to academyId,
                    "batchId" to bId,
                    "localBatchId" to log.batchId,
                    "dateIso" to log.dateIso.take(10),
                    "topicTaught" to log.topicTaught.take(500),
                    "homeworkAssigned" to log.homeworkAssigned.take(1000),
                    "homeworkStatus" to log.homeworkStatus,
                    "cancelled" to log.isCancelled,
                    "cancellationNote" to log.cancellationNote.take(300),
                    "homeworkImageBase64" to safeImg,
                    "homeworkImageOriginalKb" to log.homeworkImageOriginalKb.coerceIn(0, 100000),
                    "homeworkImageCompressedKb" to log.homeworkImageCompressedKb.coerceIn(0, 1000),
                    "homeworkImageCleared" to log.homeworkImageCleared,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.document(path).set(payload).await()
                firestore.document("academies/$academyId").update(
                    mapOf(
                        "sessionLogIds" to FieldValue.arrayUnion(lId),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSessionLog(academyId: String, batchId: Long, dateIso: String): Result<Unit> {
        val lId = sessionLogDocId(batchId, dateIso)
        val path = "academies/$academyId/session_logs/$lId"
        return try {
            firestore.document(path).delete().await()
            firestore.document("academies/$academyId").update(
                mapOf(
                    "sessionLogIds" to FieldValue.arrayRemove(lId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAttendance(
        academyId: String,
        att: AttendanceEntity,
        studentUid: String
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val aId = "att_${att.batchId}_${att.dateIso}_${att.studentId}"
        val path = "academies/$academyId/attendance/$aId"
        return try {
            val doc = firestore.document(path).get().await()
            if (doc.exists()) {
                firestore.document(path).update(
                    mapOf(
                        "batchId" to "b_${att.batchId}",
                        "studentId" to "s_${att.studentId}",
                        "studentUid" to studentUid,
                        "dateIso" to att.dateIso.take(10),
                        "status" to att.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = hashMapOf(
                    "ownerUid" to uid,
                    "academyId" to academyId,
                    "batchId" to "b_${att.batchId}",
                    "studentId" to "s_${att.studentId}",
                    "studentUid" to studentUid,
                    "dateIso" to att.dateIso.take(10),
                    "status" to att.status,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.document(path).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertFee(
        academyId: String,
        fee: FeeRecordEntity,
        studentUid: String
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val fId = "fee_${fee.studentId}_${fee.monthKey}"
        val path = "academies/$academyId/fees/$fId"
        return try {
            val doc = firestore.document(path).get().await()
            if (doc.exists()) {
                firestore.document(path).update(
                    mapOf(
                        "studentId" to "s_${fee.studentId}",
                        "studentUid" to studentUid,
                        "monthKey" to fee.monthKey.take(7),
                        "amount" to fee.amount.coerceIn(0.0, 1000000.0),
                        "status" to fee.status,
                        "paidDateIso" to (fee.paidDateIso ?: "").take(10),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = hashMapOf(
                    "ownerUid" to uid,
                    "academyId" to academyId,
                    "studentId" to "s_${fee.studentId}",
                    "studentUid" to studentUid,
                    "monthKey" to fee.monthKey.take(7),
                    "amount" to fee.amount.coerceIn(0.0, 1000000.0),
                    "status" to fee.status,
                    "paidDateIso" to (fee.paidDateIso ?: "").take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.document(path).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun linkEnrollmentToStudent(
        academyId: String,
        studentUid: String,
        localStudentId: Long,
        attendanceForStudent: List<AttendanceEntity>,
        feesForStudent: List<FeeRecordEntity>
    ): Result<Unit> {
        val studentDocId = "s_$localStudentId"
        return try {
            firestore.document("academies/$academyId/enrollments/$studentUid").update(
                mapOf(
                    "linkedStudentId" to studentDocId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            firestore.document("academies/$academyId/students/$studentDocId").update(
                mapOf(
                    "linkedUid" to studentUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            for (att in attendanceForStudent) {
                upsertAttendance(academyId, att, studentUid)
            }
            for (fee in feesForStudent) {
                upsertFee(academyId, fee, studentUid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "academies/$academyId/enrollments/$studentUid")
            Result.failure(e)
        }
    }

    suspend fun markCloudSubmissionCheckedAndClear(
        academyId: String,
        submissionId: String,
        tutorRemark: String,
        clearImageNow: Boolean
    ): Result<Unit> {
        val path = "academies/$academyId/submissions/$submissionId"
        return try {
            val updates = mutableMapOf<String, Any>(
                "checked" to true,
                "tutorRemark" to tutorRemark.trim().take(300).ifEmpty { "Checked" },
                "checkedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (clearImageNow) {
                updates["answerImageBase64"] = ""
                updates["imageCompressedKb"] = 0
                updates["imageCleared"] = true
            }
            firestore.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Student Cloud Actions ---

    suspend fun joinAcademyByCode(
        rawCode: String,
        studentName: String
    ): Result<CloudAcademy> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val code = rawCode.trim().uppercase()
        if (!code.matches(VALID_ID_REGEX)) {
            return Result.failure(IllegalArgumentException("Enter a valid Academy Code (e.g. BND...)."))
        }
        val cleanName = studentName.trim().take(80)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your name so your tutor can match your profile."))
        }

        val academyPath = "academies/$code"
        return try {
            val academyDoc = try {
                firestore.document(academyPath).get(Source.SERVER).await()
            } catch (_: Exception) {
                firestore.document(academyPath).get().await()
            }
            if (!academyDoc.exists()) {
                return Result.failure(
                    IllegalArgumentException(
                        "Academy '$code' was not found. Make sure your tutor tapped Sync Now and sent you the BND... Academy Join Code."
                    )
                )
            }
            val academy = academyDoc.toObjectWithEstimate(CloudAcademy::class.java)
                ?: return Result.failure(IllegalStateException("Could not load academy details."))

            if (uid !in academy.memberUids) {
                firestore.document(academyPath).update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val enrollmentPath = "academies/$code/enrollments/$uid"
            val enrollmentDoc = firestore.document(enrollmentPath).get().await()
            if (enrollmentDoc.exists()) {
                firestore.document(enrollmentPath).update(
                    mapOf(
                        "studentName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val enrollPayload = hashMapOf(
                    "ownerUid" to academy.ownerUid,
                    "academyId" to code,
                    "studentUid" to uid,
                    "studentName" to cleanName,
                    "batchId" to (academy.batchIds.firstOrNull() ?: ""),
                    "linkedStudentId" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.document(enrollmentPath).set(enrollPayload).await()
            }

            saveJoinedAcademyId(uid, code, cleanName)
            val refreshed = firestore.document(academyPath).get().await()
                .toObjectWithEstimate(CloudAcademy::class.java) ?: academy
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, academyPath)
            Result.failure(e)
        }
    }

    suspend fun submitCloudHomeworkAnswer(
        academyId: String,
        ownerUid: String,
        sessionLogId: String,
        studentName: String,
        linkedStudentId: String,
        answerText: String,
        answerImageBase64: String,
        imageOriginalKb: Int,
        imageCompressedKb: Int
    ): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        val subId = "${sessionLogId}_$uid"
        val path = "academies/$academyId/submissions/$subId"
        return try {
            val safeImg = answerImageBase64.take(250000)
            val existing = firestore.document(path).get().await()
            if (existing.exists()) {
                firestore.document(path).update(
                    mapOf(
                        "studentName" to studentName.trim().take(80).ifEmpty { "Student" },
                        "studentId" to linkedStudentId.take(64),
                        "answerText" to answerText.trim().take(2000),
                        "answerImageBase64" to safeImg,
                        "imageOriginalKb" to imageOriginalKb.coerceIn(0, 100000),
                        "imageCompressedKb" to imageCompressedKb.coerceIn(0, 1000),
                        "imageCleared" to false,
                        "submittedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = hashMapOf(
                    "ownerUid" to ownerUid,
                    "academyId" to academyId,
                    "sessionLogId" to sessionLogId.take(80),
                    "studentUid" to uid,
                    "studentId" to linkedStudentId.take(64),
                    "studentName" to studentName.trim().take(80).ifEmpty { "Student" },
                    "answerText" to answerText.trim().take(2000),
                    "answerImageBase64" to safeImg,
                    "imageOriginalKb" to imageOriginalKb.coerceIn(0, 100000),
                    "imageCompressedKb" to imageCompressedKb.coerceIn(0, 1000),
                    "checked" to false,
                    "tutorRemark" to "",
                    "imageCleared" to false,
                    "submittedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                firestore.document(path).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveJoinedAcademy(academyId: String): Result<Unit> {
        val uid = currentUid() ?: return Result.failure(IllegalStateException("Not signed in"))
        saveJoinedAcademyId(uid, null, null)
        return try {
            val doc = firestore.document("academies/$academyId").get().await()
            val members = doc.get("memberUids") as? List<*>
            if (members != null && uid in members) {
                firestore.document("academies/$academyId").update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "academies/$academyId")
            Result.success(Unit)
        }
    }

    companion object {
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{3,128}$")

        fun sessionLogDocId(batchId: Long, dateIso: String): String {
            return "log_${batchId}_${dateIso}"
        }
    }
}
