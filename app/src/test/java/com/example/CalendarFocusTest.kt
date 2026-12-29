package com.example

import com.example.domain.CalendarEventItem
import com.example.domain.CalendarFocusEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarFocusTest {

    @Test
    fun parseKeywordsNormalizesAndFallsBackToDefaultsWhenBlank() {
        val parsed = CalendarFocusEngine.parseKeywords(" #focus , Study; DEEP WORK\nstudy ")
        assertEquals(listOf("#focus", "Study", "DEEP WORK"), parsed)

        val fallback = CalendarFocusEngine.parseKeywords("   , ;  ")
        assertTrue(fallback.contains("#focus"))
        assertTrue(fallback.contains("study"))
    }

    @Test
    fun matchFocusBlocksFiltersAllDayPastAndUnmatchedEventsAndClampsDuration() {
        val now = 1_766_000_000_000L
        val minute = 60_000L
        val events = listOf(
            // Past event — excluded
            CalendarEventItem(1, "#focus Past block", "", now - 60 * minute, now - 5 * minute),
            // All-day event — excluded
            CalendarEventItem(2, "Exam day", "", now, now + 24 * 60 * minute, allDay = true),
            // Unmatched event — excluded
            CalendarEventItem(3, "Grocery run", "Pick up fruit", now + 10 * minute, now + 45 * minute),
            // Short 5m matched event — clamped to 10m minimum
            CalendarEventItem(4, "Quick study check", "", now + 15 * minute, now + 20 * minute),
            // Active 3h matched event via description tag — clamped to 120m max and marked active
            CalendarEventItem(5, "Architecture Sprint", "Block with #focus tag", now - 10 * minute, now + 170 * minute),
            // Future 45m matched event
            CalendarEventItem(6, "Deep Work: Chapter 4", "", now + 90 * minute, now + 135 * minute)
        )

        val matched = CalendarFocusEngine.matchFocusBlocks(
            events = events,
            keywords = CalendarFocusEngine.parseKeywords(CalendarFocusEngine.DEFAULT_KEYWORDS_CSV),
            nowEpochMs = now
        )

        assertEquals(3, matched.size)
        assertEquals(5L, matched[0].event.id)
        assertTrue(matched[0].isActiveNow)
        assertEquals(120, matched[0].durationMinutes)
        assertEquals("#focus", matched[0].matchedKeyword)

        assertEquals(4L, matched[1].event.id)
        assertFalse(matched[1].isActiveNow)
        assertEquals(10, matched[1].durationMinutes)

        assertEquals(6L, matched[2].event.id)
        assertEquals(45, matched[2].durationMinutes)
    }

    @Test
    fun nextReminderBlockSkipsAlreadyStartedBlocks() {
        val now = 1_766_000_000_000L
        val minute = 60_000L
        val events = listOf(
            CalendarEventItem(10, "Study now", "", now - 5 * minute, now + 20 * minute),
            CalendarEventItem(11, "Deep Work later", "", now + 30 * minute, now + 75 * minute)
        )
        val matched = CalendarFocusEngine.matchFocusBlocks(events, listOf("study", "deep work"), now)
        val next = CalendarFocusEngine.nextReminderBlock(matched, now)
        assertNotNull(next)
        assertEquals(11L, next?.event?.id)

        val noneLeft = CalendarFocusEngine.nextReminderBlock(matched.take(1), now)
        assertNull(noneLeft)
    }
}
