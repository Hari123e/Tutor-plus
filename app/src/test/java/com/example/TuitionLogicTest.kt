package com.example

import com.example.data.local.AttendanceEntity
import com.example.data.local.AttendanceStatus
import com.example.data.local.BatchEntity
import com.example.data.local.HomeworkStatus
import com.example.data.local.SessionLogEntity
import com.example.data.local.StudentEntity
import com.example.util.CalendarDate
import com.example.util.DayOfWeekHelper
import com.example.util.ExportFormatter
import com.example.util.YearMonthKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TuitionLogicTest {

    @Test
    fun calendarDateAndYearMonth_roundTripAndMonthShift() {
        val date = CalendarDate(2026, 12, 12)
        assertEquals("2026-12-12", date.toIso())
        assertEquals(date, CalendarDate.fromIso("2026-12-12"))

        val dec = YearMonthKey(2026, 12)
        assertEquals(31, dec.daysInMonth())
        val jan = dec.plusMonths(1)
        assertEquals(YearMonthKey(2027, 1), jan)
        assertEquals("2027-01", jan.toKey())
    }

    @Test
    fun dayOfWeekHelper_formatsAndParsesCsv() {
        val parsed = DayOfWeekHelper.parseCsv("mon, wed, fri")
        assertEquals(setOf("MON", "WED", "FRI"), parsed)
        assertEquals("Mon, Wed, Fri", DayOfWeekHelper.formatReadable("FRI,MON,WED"))
    }

    @Test
    fun exportFormatter_buildsWhatsAppAndCsvCorrectly() {
        val batch = BatchEntity(
            id = 1L,
            name = "Grade 10 Math",
            subject = "Mathematics",
            daysCsv = "MON,WED,FRI",
            timeSlot = "5:00 PM - 6:00 PM",
            meetingLink = "https://meet.google.com/abc-defg-hij",
            defaultMonthlyFee = 1500.0
        )
        val student = StudentEntity(
            id = 10L,
            batchId = 1L,
            name = "Aarav Sharma",
            phone = "+91 98100 11223",
            monthlyFee = 1500.0
        )
        val month = YearMonthKey(2026, 12)
        val records = listOf(
            AttendanceEntity(1L, 1L, 10L, "2026-12-01", AttendanceStatus.PRESENT.name),
            AttendanceEntity(2L, 1L, 10L, "2026-12-03", AttendanceStatus.ABSENT.name)
        )
        val logs = listOf(
            SessionLogEntity(
                id = 1L,
                batchId = 1L,
                dateIso = "2026-12-01",
                topicTaught = "Quadratic Equations",
                homeworkAssigned = "Ex 4.2",
                homeworkStatus = HomeworkStatus.ASSIGNED.name
            )
        )

        val liveMsg = ExportFormatter.buildLiveClassWhatsAppMessage(
            batch = batch,
            topic = "Quadratic Equations",
            homework = "Ex 4.2"
        )
        assertTrue(liveMsg.contains("Batch: Grade 10 Math"))
        assertTrue(liveMsg.contains("Time: 5:00 PM - 6:00 PM"))
        assertTrue(liveMsg.contains("Topic: Quadratic Equations"))
        assertTrue(liveMsg.contains("https://meet.google.com/abc-defg-hij"))

        val csv = ExportFormatter.buildBatchMonthlyCsv(
            batch = batch,
            month = month,
            students = listOf(student),
            attendanceRecords = records,
            sessionLogs = logs
        )
        assertTrue(csv.contains("Aarav Sharma,Grade 10 Math,1,0,1,0,50%,P,A"))
    }
}
