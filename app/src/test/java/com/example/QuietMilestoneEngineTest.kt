package com.example

import com.example.domain.MilestoneCategory
import com.example.domain.MilestoneMetrics
import com.example.domain.QuietMilestoneEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuietMilestoneEngineTest {

    @Test
    fun catalog_hasUniqueIdsAndMonotonicThresholdsPerCategory() {
        val ids = QuietMilestoneEngine.catalog.map { it.id }
        assertEquals(ids.size, ids.toSet().size)

        MilestoneCategory.entries.forEach { category ->
            val thresholds = QuietMilestoneEngine.catalog
                .filter { it.category == category }
                .map { it.threshold }
            assertEquals(thresholds.sorted(), thresholds)
        }
        assertTrue(QuietMilestoneEngine.catalog.all { it.shareCaption.isNotBlank() && it.reflection.isNotBlank() })
    }

    @Test
    fun evaluate_firstSessionTakesPriorityOverSimultaneousFirstHour() {
        val result = QuietMilestoneEngine.evaluate(
            metrics = MilestoneMetrics(
                completedSessions = 1,
                streakDays = 1,
                totalFocusedMinutes = 60
            ),
            alreadyCelebratedIds = emptySet()
        )
        assertNotNull(result.celebration)
        assertEquals("first_session", result.celebration?.id)
        assertEquals(setOf("first_session", "hours_1"), result.allNewlyUnlockedIds)
    }

    @Test
    fun evaluate_streakBeatsTotalHoursAndPicksHighestTier() {
        val result = QuietMilestoneEngine.evaluate(
            metrics = MilestoneMetrics(
                completedSessions = 12,
                streakDays = 7,
                totalFocusedMinutes = 300
            ),
            alreadyCelebratedIds = setOf("first_session", "streak_3d", "hours_1")
        )
        assertEquals("streak_7d", result.celebration?.id)
        assertEquals(setOf("streak_7d", "hours_5"), result.allNewlyUnlockedIds)
    }

    @Test
    fun evaluate_returnsNullWhenAllEligibleAlreadyCelebrated() {
        val metrics = MilestoneMetrics(
            completedSessions = 10,
            streakDays = 3,
            totalFocusedMinutes = 120
        )
        val seeded = QuietMilestoneEngine.seedIdsForExistingHistory(metrics)
        val result = QuietMilestoneEngine.evaluate(metrics, seeded)
        assertNull(result.celebration)
        assertTrue(result.allNewlyUnlockedIds.isEmpty())
    }

    @Test
    fun seedIdsForExistingHistory_doesNotIncludeFutureMilestones() {
        val seeded = QuietMilestoneEngine.seedIdsForExistingHistory(
            MilestoneMetrics(
                completedSessions = 4,
                streakDays = 4,
                totalFocusedMinutes = 180
            )
        )
        assertEquals(setOf("first_session", "streak_3d", "hours_1"), seeded)
    }
}
