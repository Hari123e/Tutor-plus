package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class CalendarDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<CalendarDate> {

    fun toIso(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun toYearMonth(): YearMonthKey = YearMonthKey(year, month)

    fun toCalendar(): Calendar = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, 12, 0, 0)
    }

    fun dayOfWeekCode(): String {
        return when (toCalendar().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MON"
            Calendar.TUESDAY -> "TUE"
            Calendar.WEDNESDAY -> "WED"
            Calendar.THURSDAY -> "THU"
            Calendar.FRIDAY -> "FRI"
            Calendar.SATURDAY -> "SAT"
            else -> "SUN"
        }
    }

    fun displayShort(): String {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        return fmt.format(toCalendar().time)
    }

    fun displayFull(): String {
        val fmt = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault())
        return fmt.format(toCalendar().time)
    }

    override fun compareTo(other: CalendarDate): Int {
        return compareValuesBy(this, other, { it.year }, { it.month }, { it.day })
    }

    companion object {
        fun today(): CalendarDate {
            val cal = Calendar.getInstance()
            return CalendarDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun fromIso(iso: String): CalendarDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return CalendarDate(y, m, d)
        }
    }
}

data class YearMonthKey(
    val year: Int,
    val month: Int // 1..12
) : Comparable<YearMonthKey> {

    fun toKey(): String = String.format(Locale.US, "%04d-%02d", year, month)

    fun plusMonths(delta: Int): YearMonthKey {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1, 12, 0, 0)
            add(Calendar.MONTH, delta)
        }
        return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun daysInMonth(): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1, 12, 0, 0)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** 0 = Sunday, 1 = Monday ... 6 = Saturday */
    fun firstDayOfWeekOffsetSunday(): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1, 12, 0, 0)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun displayTitle(): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1, 12, 0, 0)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return fmt.format(cal.time)
    }

    fun allDates(): List<CalendarDate> {
        val total = daysInMonth()
        return (1..total).map { day -> CalendarDate(year, month, day) }
    }

    override fun compareTo(other: YearMonthKey): Int {
        return compareValuesBy(this, other, { it.year }, { it.month })
    }

    companion object {
        fun current(): YearMonthKey = CalendarDate.today().toYearMonth()

        fun fromKey(key: String): YearMonthKey? {
            val parts = key.trim().split("-")
            if (parts.size != 2) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            if (m !in 1..12) return null
            return YearMonthKey(y, m)
        }
    }
}

object DayOfWeekHelper {
    val ALL_DAYS = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

    fun shortLabel(code: String): String = when (code.uppercase(Locale.US)) {
        "MON" -> "Mon"
        "TUE" -> "Tue"
        "WED" -> "Wed"
        "THU" -> "Thu"
        "FRI" -> "Fri"
        "SAT" -> "Sat"
        "SUN" -> "Sun"
        else -> code
    }

    fun parseCsv(csv: String): Set<String> {
        return csv.split(",")
            .map { it.trim().uppercase(Locale.US) }
            .filter { it in ALL_DAYS }
            .toSet()
    }

    fun formatReadable(csv: String): String {
        val set = parseCsv(csv)
        if (set.size == 7) return "Daily"
        if (set == setOf("MON", "TUE", "WED", "THU", "FRI")) return "Mon - Fri"
        return ALL_DAYS.filter { it in set }.joinToString(", ") { shortLabel(it) }
    }
}
