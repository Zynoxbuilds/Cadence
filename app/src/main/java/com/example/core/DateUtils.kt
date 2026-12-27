package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CalendarDayCell(
    val dateKey: String,
    val dayOfMonth: Int,
    val inCurrentMonth: Boolean,
    val isToday: Boolean
)

object DateUtils {
    fun todayKey(): String = formatDateKey(Date())

    fun formatDateKey(date: Date): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(date)
    }

    fun offsetDateKey(daysOffset: Int, baseDate: Date = Date()): String {
        val cal = Calendar.getInstance()
        cal.time = baseDate
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return formatDateKey(cal.time)
    }

    fun parseDateKey(dateKey: String): Date? {
        if (dateKey.length != 10) return null
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.isLenient = false
            sdf.parse(dateKey)
        } catch (_: Exception) {
            null
        }
    }

    fun friendlyDateLabel(dateKey: String): String {
        val today = todayKey()
        val tomorrow = offsetDateKey(1)
        val yesterday = offsetDateKey(-1)
        return when (dateKey) {
            today -> "Today"
            tomorrow -> "Tomorrow"
            yesterday -> "Yesterday"
            else -> {
                val parsed = parseDateKey(dateKey) ?: return dateKey
                SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(parsed)
            }
        }
    }

    fun fullTodayHeader(): String =
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())

    fun monthYearLabel(monthOffset: Int = 0): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun dayShortLabel(dateKey: String): String {
        val parsed = parseDateKey(dateKey) ?: return ""
        return SimpleDateFormat("EEE", Locale.getDefault()).format(parsed)
    }

    fun dayNumberLabel(dateKey: String): String {
        val parsed = parseDateKey(dateKey) ?: return ""
        return SimpleDateFormat("d", Locale.getDefault()).format(parsed)
    }

    fun formatMinutesOfDay(minutesFromMidnight: Int): String {
        val clamped = minutesFromMidnight.coerceIn(0, 1439)
        val hour24 = clamped / 60
        val min = clamped % 60
        val amPm = if (hour24 >= 12) "PM" else "AM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
    }

    fun formatTimestampTime(epochMs: Long): String =
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(epochMs))

    fun formatStampDate(dateKey: String): String {
        val parsed = parseDateKey(dateKey) ?: return dateKey
        return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(parsed)
    }

    fun formatDuration(totalMinutes: Int): String {
        if (totalMinutes <= 0) return "0m"
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun greetingForCurrentHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Quiet evening"
        }
    }

    /** Returns ISO day-of-week matching existing Schedule models (1 = Mon .. 7 = Sun). */
    fun isoDayOfWeek(dateKey: String): Long {
        val parsed = parseDateKey(dateKey) ?: Date()
        val cal = Calendar.getInstance().apply { time = parsed }
        val raw = cal.get(Calendar.DAY_OF_WEEK)
        return if (raw == Calendar.SUNDAY) 7L else (raw - 1).toLong()
    }

    fun todayIsoDayOfWeek(): Long = isoDayOfWeek(todayKey())

    fun weekDateKeys(centerOffsetDays: Int = 0): List<String> =
        (-1..5).map { offsetDateKey(it + centerOffsetDays) }

    fun currentWeekKeysMonToSun(): List<String> {
        val cal = Calendar.getInstance()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val diffToMon = if (dow == Calendar.SUNDAY) -6 else (Calendar.MONDAY - dow)
        cal.add(Calendar.DAY_OF_YEAR, diffToMon)
        return (0..6).map {
            val k = formatDateKey(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            k
        }
    }

    fun currentMonthKeys(): List<String> {
        val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..maxDay).map {
            cal.set(Calendar.DAY_OF_MONTH, it)
            formatDateKey(cal.time)
        }
    }

    fun monthCalendarGrid(monthOffset: Int = 0): List<CalendarDayCell> {
        val today = todayKey()
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
        val targetMonth = cal.get(Calendar.MONTH)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val leadingOffset = if (dow == Calendar.SUNDAY) 6 else (dow - Calendar.MONDAY)
        cal.add(Calendar.DAY_OF_YEAR, -leadingOffset)

        val cells = mutableListOf<CalendarDayCell>()
        for (i in 0 until 42) {
            val key = formatDateKey(cal.time)
            cells.add(
                CalendarDayCell(
                    dateKey = key,
                    dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                    inCurrentMonth = cal.get(Calendar.MONTH) == targetMonth,
                    isToday = key == today
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return if (cells.takeLast(7).all { !it.inCurrentMonth }) cells.dropLast(7) else cells
    }

    fun lastNDaysKeys(days: Int): List<String> =
        ((days - 1) downTo 0).map { offsetDateKey(-it) }

    fun periodRangeLabel(period: com.example.data.UsagePeriod): String {
        val shortFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        return when (period) {
            com.example.data.UsagePeriod.TODAY -> fullTodayHeader()
            com.example.data.UsagePeriod.WEEK -> {
                val keys = currentWeekKeysMonToSun()
                val start = parseDateKey(keys.first())
                val end = parseDateKey(keys.last())
                if (start != null && end != null) "${shortFmt.format(start)} – ${shortFmt.format(end)}"
                else "This week"
            }
            com.example.data.UsagePeriod.MONTH -> monthYearLabel(0)
        }
    }

    fun generateStampCode(dateKey: String, seed: Int = (Math.random() * 9000).toInt() + 1000): String {
        val year = dateKey.take(4).ifBlank { SimpleDateFormat("yyyy", Locale.US).format(Date()) }
        val suffix = ((seed % 9000) + 9000) % 9000 + 1000
        return "CD-$year-$suffix"
    }
}
