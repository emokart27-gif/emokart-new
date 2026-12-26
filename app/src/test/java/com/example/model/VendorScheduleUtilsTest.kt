package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class VendorScheduleUtilsTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    private fun timeMillis(dayOfWeek: Int, hour24: Int, minute: Int): Long {
        val cal = Calendar.getInstance(utc).apply {
            clear()
            set(2026, Calendar.DECEMBER, 21, hour24, minute, 0) // 2026-12-21 is a Monday
            val offset = when (dayOfWeek) {
                Calendar.MONDAY -> 0
                Calendar.TUESDAY -> 1
                Calendar.WEDNESDAY -> 2
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 4
                Calendar.SATURDAY -> 5
                Calendar.SUNDAY -> 6
                else -> 0
            }
            add(Calendar.DAY_OF_MONTH, offset)
        }
        return cal.timeInMillis
    }

    @Test
    fun daytimeScheduleOpensAndClosesAutomatically() {
        val openMin = 9 * 60   // 09:00 AM
        val closeMin = 22 * 60 // 10:00 PM
        val days = VendorScheduleUtils.ALL_DAYS

        assertFalse(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, days, timeMillis(Calendar.MONDAY, 8, 59), utc))
        assertTrue(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, days, timeMillis(Calendar.MONDAY, 9, 0), utc))
        assertTrue(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, days, timeMillis(Calendar.MONDAY, 21, 59), utc))
        assertFalse(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, days, timeMillis(Calendar.MONDAY, 22, 0), utc))
    }

    @Test
    fun weeklyClosedDayMarksStoreClosedAndComputesNextOpenDay() {
        val openMin = 9 * 60
        val closeMin = 23 * 60
        val monToSat = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT")

        val sundayNoon = timeMillis(Calendar.SUNDAY, 12, 0)
        assertFalse(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, monToSat, sundayNoon, utc))
        assertTrue(VendorScheduleUtils.isWeeklyOffToday(monToSat, sundayNoon, utc))
        assertEquals("Opens tomorrow at 09:00 AM", VendorScheduleUtils.nextTransitionLabel(openMin, closeMin, monToSat, sundayNoon, utc))
        assertEquals("Weekly Off: Sun", VendorScheduleUtils.closedDaysSummary(monToSat))
        assertEquals("09:00 AM - 11:00 PM • Closed Sun", VendorScheduleUtils.formatOperatingHoursSummary(openMin, closeMin, monToSat))

        // Closed on both Saturday & Sunday -> from Friday night next open is Monday
        val weekdays = listOf("MON", "TUE", "WED", "THU", "FRI")
        val fridayLate = timeMillis(Calendar.FRIDAY, 23, 30)
        assertEquals("Opens Mon at 09:00 AM", VendorScheduleUtils.nextTransitionLabel(openMin, closeMin, weekdays, fridayLate, utc))
    }

    @Test
    fun overnightScheduleSpansMidnightUsingYesterdayOpenDay() {
        val openMin = 18 * 60 // 06:00 PM
        val closeMin = 2 * 60 // 02:00 AM
        val monToSat = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT") // Sunday is closed

        // Saturday 11:30 PM -> Open
        assertTrue(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, monToSat, timeMillis(Calendar.SATURDAY, 23, 30), utc))
        // Sunday 01:30 AM -> Still open from Saturday night shift!
        assertTrue(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, monToSat, timeMillis(Calendar.SUNDAY, 1, 30), utc))
        // Sunday 02:00 AM -> Closed
        assertFalse(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, monToSat, timeMillis(Calendar.SUNDAY, 2, 0), utc))
        // Monday 01:00 AM -> Closed because Sunday was a Weekly Off day
        assertFalse(VendorScheduleUtils.isWithinSchedule(openMin, closeMin, monToSat, timeMillis(Calendar.MONDAY, 1, 0), utc))
    }

    @Test
    fun vendorEffectivelyOpenRespectsAutoScheduleAndAdminOverride() {
        val baseVendor = Vendor(
            id = "v_sched_1",
            shopName = "Aaharee Kitchen",
            approved = true,
            active = true,
            blocked = false,
            vendorStatus = "ACTIVE",
            autoScheduleEnabled = true,
            openingTimeMinutes = 9 * 60,
            closingTimeMinutes = 22 * 60,
            openDaysOfWeek = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT"),
            defaultPrepTimeMinutes = 25
        )

        // With default timezone, construct local Sunday noon & Monday noon
        val localCal = Calendar.getInstance()
        localCal.set(2026, Calendar.DECEMBER, 21, 12, 0, 0) // Monday 12:00 PM local
        val mondayNoonLocal = localCal.timeInMillis
        localCal.set(2026, Calendar.DECEMBER, 21, 23, 15, 0) // Monday 11:15 PM local
        val mondayNightLocal = localCal.timeInMillis
        localCal.set(2026, Calendar.DECEMBER, 27, 12, 0, 0) // Sunday 12:00 PM local
        val sundayNoonLocal = localCal.timeInMillis

        assertTrue(baseVendor.isEffectivelyOpen(mondayNoonLocal))
        assertFalse(baseVendor.isEffectivelyOpen(mondayNightLocal))
        assertTrue(baseVendor.storeAvailabilityLabel(mondayNightLocal).startsWith("Closed"))
        assertFalse(baseVendor.isEffectivelyOpen(sundayNoonLocal))
        assertTrue(baseVendor.storeAvailabilityLabel(sundayNoonLocal).startsWith("Weekly Off"))

        // Legacy adminStatusOverride values do not override Vendor's automatic schedule
        assertFalse(baseVendor.copy(adminStatusOverride = "FORCE_OPEN").isEffectivelyOpen(sundayNoonLocal))
        assertTrue(baseVendor.copy(adminStatusOverride = "FORCE_CLOSED").isEffectivelyOpen(mondayNoonLocal))
        // Admin suspension still closes store regardless of schedule
        assertFalse(baseVendor.copy(vendorStatus = "SUSPENDED", blocked = true).isEffectivelyOpen(mondayNoonLocal))
        // Manual mode ignores schedule window
        assertTrue(baseVendor.copy(autoScheduleEnabled = false).isEffectivelyOpen(sundayNoonLocal))
    }

    @Test
    fun prepTimeAndTimeFormattingClampCleanly() {
        assertEquals(5, VendorScheduleUtils.clampPrepMinutes(0))
        assertEquals(180, VendorScheduleUtils.clampPrepMinutes(500))
        assertEquals(25, VendorScheduleUtils.clampPrepMinutes(25))
        assertEquals("12:00 AM", VendorScheduleUtils.formatTime12Hour(0))
        assertEquals("12:00 PM", VendorScheduleUtils.formatTime12Hour(720))
        assertEquals("11:59 PM", VendorScheduleUtils.formatTime12Hour(1439))
        assertEquals("Open 24 Hours", VendorScheduleUtils.formatDailyHoursRange(0, 0))
    }
}
