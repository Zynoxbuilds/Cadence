package com.example

import com.example.domain.HomeClarityEngine
import com.example.domain.HomeTimelySlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class HomeClarityTest {

    @Test
    fun capsTimelySlotsAtThreeInPriorityOrder() {
        val slots = HomeClarityEngine.selectTimelySlots(
            nowMinutesOfDay = 16 * 60,
            calendarDayOfWeek = Calendar.MONDAY,
            hasActiveRoom = true,
            hasUpcomingSchedule = true,
            willpowerDipHour = 16,
            partnerIsFocusing = true,
            hasRecapActivity = true
        )
        assertEquals(
            listOf(
                HomeTimelySlot.ACTIVE_ROOM,
                HomeTimelySlot.UP_NEXT_BLOCK,
                HomeTimelySlot.WILLPOWER_DIP
            ),
            slots
        )
    }

    @Test
    fun dipWindowMatchesExpectedBoundsAndWrapsMidnight() {
        // Anchor = 16:00 (960): valid range is 15:00 (900) through 17:30 (1050)
        assertFalse(HomeClarityEngine.isWithinDipWindow(14 * 60 + 59, 16))
        assertTrue(HomeClarityEngine.isWithinDipWindow(15 * 60, 16))
        assertTrue(HomeClarityEngine.isWithinDipWindow(16 * 60 + 30, 16))
        assertTrue(HomeClarityEngine.isWithinDipWindow(17 * 60 + 30, 16))
        assertFalse(HomeClarityEngine.isWithinDipWindow(17 * 60 + 31, 16))

        // Midnight wrap: anchor = 0:00 should match 23:30 and 0:45
        assertTrue(HomeClarityEngine.isWithinDipWindow(23 * 60 + 30, 0))
        assertTrue(HomeClarityEngine.isWithinDipWindow(45, 0))
        assertFalse(HomeClarityEngine.isWithinDipWindow(12 * 60, 0))
    }

    @Test
    fun recapOnlySurfacesOnSundayOrMondayAndQuietMidWeekIsEmpty() {
        val sunday = HomeClarityEngine.selectTimelySlots(
            nowMinutesOfDay = 10 * 60,
            calendarDayOfWeek = Calendar.SUNDAY,
            hasActiveRoom = false,
            hasUpcomingSchedule = false,
            willpowerDipHour = 16,
            partnerIsFocusing = false,
            hasRecapActivity = true
        )
        assertEquals(listOf(HomeTimelySlot.FRESH_RECAP), sunday)

        val wednesdayQuiet = HomeClarityEngine.selectTimelySlots(
            nowMinutesOfDay = 10 * 60,
            calendarDayOfWeek = Calendar.WEDNESDAY,
            hasActiveRoom = false,
            hasUpcomingSchedule = false,
            willpowerDipHour = 16,
            partnerIsFocusing = false,
            hasRecapActivity = true
        )
        assertTrue(wednesdayQuiet.isEmpty())
    }
}
