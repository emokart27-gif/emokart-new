package com.example.model

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure schedule evaluation & formatting engine for Vendor Automatic Store Opening/Closing
 * times, weekly open/closed days, and Order Preparation Time bounds.
 *
 * Uses local calendar evaluation (zero background alarm permissions required — Play Policy safe).
 */
object VendorScheduleUtils {

    const val DEFAULT_OPENING_MINUTES = 9 * 60      // 09:00 AM
    const val DEFAULT_CLOSING_MINUTES = 23 * 60     // 11:00 PM
    const val MIN_PREP_MINUTES = 5
    const val MAX_PREP_MINUTES = 180
    const val DEFAULT_PREP_MINUTES = 20

    val ALL_DAYS: List<String> = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

    val PREP_TIME_PRESETS: List<Int> = listOf(10, 15, 20, 30, 45, 60)

    private val DAY_SHORT_LABELS: Map<String, String> = mapOf(
        "MON" to "Mon",
        "TUE" to "Tue",
        "WED" to "Wed",
        "THU" to "Thu",
        "FRI" to "Fri",
        "SAT" to "Sat",
        "SUN" to "Sun"
    )

    fun dayShortLabel(code: String): String =
        DAY_SHORT_LABELS[code.trim().uppercase(Locale.ROOT)] ?: code

    fun clampTimeMinutes(minutes: Int): Int = minutes.coerceIn(0, 1439)

    fun clampPrepMinutes(minutes: Int): Int = minutes.coerceIn(MIN_PREP_MINUTES, MAX_PREP_MINUTES)

    /**
     * Normalizes stored day codes into canonical Mon..Sun order.
     * Note: An explicit empty list means "closed all week" ONLY when [allowEmpty] is true;
     * for legacy Firestore documents that did not store `openDaysOfWeek`, callers pass
     * `allowEmpty = false` so existing stores stay open all 7 days by default.
     */
    fun normalizeOpenDays(rawDays: List<String>, allowEmpty: Boolean = false): List<String> {
        val validSet = rawDays
            .map { it.trim().uppercase(Locale.ROOT) }
            .filter { it in ALL_DAYS }
            .toSet()
        if (validSet.isEmpty() && !allowEmpty) return ALL_DAYS
        return ALL_DAYS.filter { it in validSet }
    }

    fun closedDaysOfWeek(openDays: List<String>): List<String> {
        val openSet = normalizeOpenDays(openDays, allowEmpty = true).toSet()
        return ALL_DAYS.filter { it !in openSet }
    }

    fun formatTime12Hour(minutes: Int): String {
        val safe = clampTimeMinutes(minutes)
        val hour24 = safe / 60
        val min = safe % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, min, amPm)
    }

    fun formatDailyHoursRange(openingMinutes: Int, closingMinutes: Int): String {
        val open = clampTimeMinutes(openingMinutes)
        val close = clampTimeMinutes(closingMinutes)
        if (open == close) return "Open 24 Hours"
        return "${formatTime12Hour(open)} - ${formatTime12Hour(close)}"
    }

    fun formatOperatingHoursSummary(
        openingMinutes: Int,
        closingMinutes: Int,
        openDays: List<String>
    ): String {
        val range = formatDailyHoursRange(openingMinutes, closingMinutes)
        val normalized = normalizeOpenDays(openDays, allowEmpty = true)
        val closed = closedDaysOfWeek(normalized)
        return when {
            normalized.isEmpty() -> "Weekly Closed"
            closed.isEmpty() -> "$range • Daily"
            closed.size == 1 -> "$range • Closed ${dayShortLabel(closed.first())}"
            closed.size <= 3 -> "$range • Off ${closed.joinToString(", ") { dayShortLabel(it) }}"
            else -> "$range • Open ${normalized.joinToString(", ") { dayShortLabel(it) }}"
        }
    }

    fun closedDaysSummary(openDays: List<String>): String {
        val normalized = normalizeOpenDays(openDays, allowEmpty = true)
        val closed = closedDaysOfWeek(normalized)
        return when {
            normalized.isEmpty() -> "Closed all week"
            closed.isEmpty() -> "Open all 7 days"
            closed.size == 1 -> "Weekly Off: ${dayShortLabel(closed.first())}"
            else -> "Weekly Off: ${closed.joinToString(", ") { dayShortLabel(it) }}"
        }
    }

    fun calendarDayToCode(calendarDayOfWeek: Int): String = when (calendarDayOfWeek) {
        Calendar.MONDAY -> "MON"
        Calendar.TUESDAY -> "TUE"
        Calendar.WEDNESDAY -> "WED"
        Calendar.THURSDAY -> "THU"
        Calendar.FRIDAY -> "FRI"
        Calendar.SATURDAY -> "SAT"
        Calendar.SUNDAY -> "SUN"
        else -> "MON"
    }

    /**
     * Evaluates whether the store is currently open according to its automatic opening/closing
     * time and weekly open days. Supports regular same-day hours, 24-hour schedules
     * (`opening == closing`), and overnight schedules (`closing < opening`, e.g. 06:00 PM - 02:00 AM).
     */
    fun isWithinSchedule(
        openingMinutes: Int,
        closingMinutes: Int,
        openDays: List<String>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val normalizedOpen = normalizeOpenDays(openDays, allowEmpty = true)
        if (normalizedOpen.isEmpty()) return false
        val openSet = normalizedOpen.toSet()

        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val todayCode = calendarDayToCode(cal.get(Calendar.DAY_OF_WEEK))
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val openMin = clampTimeMinutes(openingMinutes)
        val closeMin = clampTimeMinutes(closingMinutes)

        return when {
            // 24-hour operation on enabled days
            openMin == closeMin -> todayCode in openSet
            // Standard same-day window (e.g., 09:00 AM - 11:00 PM)
            openMin < closeMin -> todayCode in openSet && nowMinutes in openMin until closeMin
            // Overnight window crossing midnight (e.g., 06:00 PM - 02:00 AM)
            else -> {
                if (nowMinutes >= openMin) {
                    todayCode in openSet
                } else if (nowMinutes < closeMin) {
                    val yesterdayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                    val yesterdayCode = calendarDayToCode(yesterdayCal.get(Calendar.DAY_OF_WEEK))
                    yesterdayCode in openSet
                } else {
                    false
                }
            }
        }
    }

    /**
     * Returns a concise, customer- and vendor-friendly status string explaining when the store
     * will automatically open next (or close next if currently open).
     */
    fun nextTransitionLabel(
        openingMinutes: Int,
        closingMinutes: Int,
        openDays: List<String>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        val normalizedOpen = normalizeOpenDays(openDays, allowEmpty = true)
        if (normalizedOpen.isEmpty()) return "Weekly Closed"

        val openMin = clampTimeMinutes(openingMinutes)
        val closeMin = clampTimeMinutes(closingMinutes)
        if (isWithinSchedule(openMin, closeMin, normalizedOpen, nowMillis, timeZone)) {
            return if (openMin == closeMin) {
                "Open 24 Hours"
            } else {
                "Open • Closes at ${formatTime12Hour(closeMin)}"
            }
        }

        val openSet = normalizedOpen.toSet()
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val todayCode = calendarDayToCode(cal.get(Calendar.DAY_OF_WEEK))
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val openTimeText = formatTime12Hour(openMin)

        // If today is an open day and we haven't reached opening time yet
        if (todayCode in openSet && nowMinutes < openMin) {
            return "Opens today at $openTimeText"
        }

        // Look ahead 1..7 days to find the next enabled open day
        for (offset in 1..7) {
            val probe = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val probeCode = calendarDayToCode(probe.get(Calendar.DAY_OF_WEEK))
            if (probeCode in openSet) {
                return if (offset == 1) {
                    "Opens tomorrow at $openTimeText"
                } else {
                    "Opens ${dayShortLabel(probeCode)} at $openTimeText"
                }
            }
        }
        return "Closed"
    }

    fun isWeeklyOffToday(
        openDays: List<String>,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val normalized = normalizeOpenDays(openDays, allowEmpty = true)
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val todayCode = calendarDayToCode(cal.get(Calendar.DAY_OF_WEEK))
        return todayCode !in normalized
    }
}
