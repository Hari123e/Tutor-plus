package com.example.util

import com.example.data.local.AttendanceEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.BatchEntity
import com.example.data.local.FeeStatus
import com.example.data.local.SessionLogEntity
import com.example.data.local.StudentEntity
import java.text.NumberFormat
import java.util.Locale

object ExportFormatter {

    fun formatCurrency(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
            minimumFractionDigits = 0
        }
        return formatter.format(amount)
    }

    fun buildLiveClassWhatsAppMessage(
        batch: BatchEntity,
        topic: String?,
        homework: String?
    ): String {
        val cleanTopic = topic?.takeIf { it.isNotBlank() } ?: batch.subject
        val cleanLink = batch.meetingLink.trim().ifBlank { "(Link not set yet)" }
        return buildString {
            appendLine("*Live Class Reminder*")
            appendLine("Batch: ${batch.name}")
            appendLine("Time: ${batch.timeSlot}")
            appendLine("Topic: $cleanTopic")
            if (!homework.isNullOrBlank()) {
                appendLine("Homework: $homework")
            }
            append("Join Link: $cleanLink")
        }
    }

    fun buildFeeReminderMessage(
        student: StudentEntity,
        batchName: String,
        monthTitle: String,
        amount: Double,
        status: FeeStatus
    ): String {
        return buildString {
            appendLine("Hello,")
            appendLine("Tuition fee update for *${student.name}* ($batchName):")
            appendLine("Month: $monthTitle")
            appendLine("Amount: ${formatCurrency(amount)}")
            append("Status: ${status.label}")
        }
    }

    fun buildBatchMonthlyCsv(
        batch: BatchEntity,
        month: YearMonthKey,
        students: List<StudentEntity>,
        attendanceRecords: List<AttendanceEntity>,
        sessionLogs: List<SessionLogEntity>
    ): String {
        val monthPrefix = month.toKey()
        val monthAttendance = attendanceRecords.filter {
            it.batchId == batch.id && it.dateIso.startsWith(monthPrefix)
        }
        val monthDates = (monthAttendance.map { it.dateIso } +
            sessionLogs.filter { it.batchId == batch.id && it.dateIso.startsWith(monthPrefix) }
                .map { it.dateIso })
            .distinct()
            .sorted()

        val logByDate = sessionLogs.filter { it.batchId == batch.id }.associateBy { it.dateIso }
        val recordLookup = monthAttendance.associateBy { it.studentId to it.dateIso }

        val sb = StringBuilder()
        val headerCols = mutableListOf("Student Name", "Batch", "Present", "Late", "Absent", "Excused", "Attendance %")
        headerCols.addAll(monthDates)
        sb.appendLine(headerCols.joinToString(",") { csvEscape(it) })

        for (student in students) {
            var present = 0
            var late = 0
            var absent = 0
            var excused = 0
            val dayCells = mutableListOf<String>()

            for (dateIso in monthDates) {
                val log = logByDate[dateIso]
                if (log?.isCancelled == true) {
                    dayCells.add("CANCELLED")
                    continue
                }
                val record = recordLookup[student.id to dateIso]
                if (record == null) {
                    dayCells.add("-")
                } else {
                    when (AttendanceStatus.fromString(record.status)) {
                        AttendanceStatus.PRESENT -> {
                            present++
                            dayCells.add("P")
                        }
                        AttendanceStatus.LATE -> {
                            late++
                            dayCells.add("L")
                        }
                        AttendanceStatus.ABSENT -> {
                            absent++
                            dayCells.add("A")
                        }
                        AttendanceStatus.EXCUSED -> {
                            excused++
                            dayCells.add("E")
                        }
                    }
                }
            }
            val totalMarked = present + late + absent + excused
            val attended = present + late + excused
            val pct = if (totalMarked > 0) (attended * 100) / totalMarked else 0

            val row = mutableListOf(
                student.name,
                batch.name,
                present.toString(),
                late.toString(),
                absent.toString(),
                excused.toString(),
                "$pct%"
            )
            row.addAll(dayCells)
            sb.appendLine(row.joinToString(",") { csvEscape(it) })
        }
        return sb.toString()
    }

    fun buildStudentMonthlyCsv(
        student: StudentEntity,
        batch: BatchEntity?,
        month: YearMonthKey,
        attendanceRecords: List<AttendanceEntity>,
        sessionLogs: List<SessionLogEntity>
    ): String {
        val monthPrefix = month.toKey()
        val records = attendanceRecords
            .filter { it.studentId == student.id && it.dateIso.startsWith(monthPrefix) }
            .sortedBy { it.dateIso }
        val logByDate = sessionLogs
            .filter { it.batchId == student.batchId && it.dateIso.startsWith(monthPrefix) }
            .associateBy { it.dateIso }

        val sb = StringBuilder()
        sb.appendLine("Student Name,Batch,Date,Status,Topic Taught,Homework")
        for (rec in records) {
            val log = logByDate[rec.dateIso]
            val status = AttendanceStatus.fromString(rec.status).label
            val row = listOf(
                student.name,
                batch?.name ?: "",
                rec.dateIso,
                status,
                log?.topicTaught ?: "",
                log?.homeworkAssigned ?: ""
            )
            sb.appendLine(row.joinToString(",") { csvEscape(it) })
        }
        return sb.toString()
    }

    fun buildBatchWhatsAppSummary(
        batch: BatchEntity,
        month: YearMonthKey,
        students: List<StudentEntity>,
        attendanceRecords: List<AttendanceEntity>,
        sessionLogs: List<SessionLogEntity>
    ): String {
        val monthPrefix = month.toKey()
        val monthRecords = attendanceRecords.filter {
            it.batchId == batch.id && it.dateIso.startsWith(monthPrefix)
        }
        val cancelledCount = sessionLogs.count {
            it.batchId == batch.id && it.dateIso.startsWith(monthPrefix) && it.isCancelled
        }
        val heldDates = monthRecords.map { it.dateIso }.distinct().size

        return buildString {
            appendLine("*Monthly Attendance Report — ${month.displayTitle()}*")
            appendLine("Batch: ${batch.name} (${batch.subject})")
            appendLine("Classes Held: $heldDates | Cancelled: $cancelledCount")
            appendLine()
            if (students.isEmpty()) {
                appendLine("No students enrolled.")
            } else {
                for (student in students) {
                    val recs = monthRecords.filter { it.studentId == student.id }
                    val present = recs.count {
                        val s = AttendanceStatus.fromString(it.status)
                        s == AttendanceStatus.PRESENT || s == AttendanceStatus.LATE || s == AttendanceStatus.EXCUSED
                    }
                    val total = recs.size
                    val pct = if (total > 0) (present * 100) / total else 0
                    appendLine("• ${student.name}: $present/$total ($pct%)")
                }
            }
        }.trim()
    }

    fun buildStudentWhatsAppSummary(
        student: StudentEntity,
        batch: BatchEntity?,
        month: YearMonthKey,
        attendanceRecords: List<AttendanceEntity>
    ): String {
        val monthPrefix = month.toKey()
        val recs = attendanceRecords
            .filter { it.studentId == student.id && it.dateIso.startsWith(monthPrefix) }
            .sortedBy { it.dateIso }

        val present = recs.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.PRESENT }
        val late = recs.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.LATE }
        val absent = recs.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.ABSENT }
        val excused = recs.count { AttendanceStatus.fromString(it.status) == AttendanceStatus.EXCUSED }
        val total = recs.size
        val pct = if (total > 0) ((present + late + excused) * 100) / total else 0

        return buildString {
            appendLine("*Student Attendance Summary — ${month.displayTitle()}*")
            appendLine("Student: ${student.name}")
            if (batch != null) appendLine("Batch: ${batch.name}")
            appendLine("Attendance: $pct% (${present + late + excused}/$total classes)")
            appendLine("Present: $present | Late: $late | Absent: $absent | Excused: $excused")
        }.trim()
    }

    private fun csvEscape(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n")
        return if (needsQuotes) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}
