package com.example

import com.example.data.FocusSession
import com.example.data.SessionStatus
import com.example.domain.BotanicalGardenEngine
import com.example.domain.BotanicalSpecies
import com.example.domain.SpecimenGrowthTier
import com.example.domain.WillpowerDipEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BotanicalGardenTest {

    @Test
    fun speciesMappingFollowsDominantSubject() {
        assertEquals(BotanicalSpecies.EMERALD_FERN, BotanicalSpecies.forSubject("Study"))
        assertEquals(BotanicalSpecies.EMERALD_FERN, BotanicalSpecies.forSubject("Biology Exam"))
        assertEquals(BotanicalSpecies.BLUE_EUCALYPTUS, BotanicalSpecies.forSubject("Deep Work"))
        assertEquals(BotanicalSpecies.GOLDEN_OLIVE, BotanicalSpecies.forSubject("Reading"))
        assertEquals(BotanicalSpecies.ROSE_CAMELLIA, BotanicalSpecies.forSubject("Journal"))
        assertEquals(BotanicalSpecies.SKY_SAGE, BotanicalSpecies.forSubject("Spanish"))
    }

    @Test
    fun weeklySpecimenReflectsDominantSubjectAndZeroRiskSprouts() {
        val sessions = listOf(
            FocusSession(
                dateKey = "2026-12-22", // Tuesday
                subjectName = "Reading",
                actualMinutes = 120L,
                status = SessionStatus.COMPLETED.name
            ),
            FocusSession(
                dateKey = "2026-12-23", // Wednesday
                subjectName = "Study",
                actualMinutes = 70L,
                status = SessionStatus.COMPLETED.name
            ),
            FocusSession(
                dateKey = "2026-12-15", // Previous week Tuesday
                subjectName = "Study",
                actualMinutes = 5L,
                status = SessionStatus.COMPLETED.name,
                note = WillpowerDipEngine.tagZeroRiskNote("Quick win")
            )
        )
        val garden = BotanicalGardenEngine.buildGarden(sessions, todayKey = "2026-12-26")
        assertEquals(2, garden.totalWeeksGrown)
        assertEquals(1, garden.bloomCount)

        // Current week: 190m total, Reading dominant -> Golden Olive at BLOOM
        val current = garden.currentSpecimen
        assertEquals(BotanicalSpecies.GOLDEN_OLIVE, current.species)
        assertEquals(SpecimenGrowthTier.BLOOM, current.growthTier)
        assertEquals(190, current.totalMinutes)
        assertEquals(2, current.sessionCount)

        // Previous week: 5m Zero-Risk win -> promoted to Tender Sprout (not dormant seed!)
        val prev = garden.specimens.first { !it.isCurrentWeek }
        assertEquals(SpecimenGrowthTier.SPROUT, prev.growthTier)
        assertEquals(1, prev.zeroRiskCount)
    }

    @Test
    fun restingMistSettlesOnlyAfterMissedDaysWithPriorHistory() {
        // Brand-new user -> ready to plant, no mist
        val empty = BotanicalGardenEngine.buildGarden(emptyList(), todayKey = "2026-12-26")
        assertFalse(empty.isMistActive)
        assertEquals("Ready to plant", empty.mistStatusLabel)

        // Missed both yesterday (25th) and today (26th) with prior session -> resting mist
        val stale = BotanicalGardenEngine.buildGarden(
            sessions = listOf(FocusSession(dateKey = "2026-12-20", actualMinutes = 30L, status = SessionStatus.COMPLETED.name)),
            todayKey = "2026-12-26"
        )
        assertTrue(stale.isMistActive)
        assertEquals("Resting mist", stale.mistStatusLabel)

        // Sub-10m normal warm-up does not clear resting mist
        val warmUpOnly = BotanicalGardenEngine.buildGarden(
            sessions = listOf(
                FocusSession(dateKey = "2026-12-20", actualMinutes = 30L, status = SessionStatus.COMPLETED.name),
                FocusSession(dateKey = "2026-12-26", actualMinutes = 5L, status = SessionStatus.COMPLETED.name)
            ),
            todayKey = "2026-12-26"
        )
        assertTrue(warmUpOnly.isMistActive)
        assertEquals("Resting mist", warmUpOnly.mistStatusLabel)

        // Qualifying 10m+ focus today -> sunlight lifts mist
        val activeToday = BotanicalGardenEngine.buildGarden(
            sessions = listOf(FocusSession(dateKey = "2026-12-26", actualMinutes = 10L, status = SessionStatus.COMPLETED.name)),
            todayKey = "2026-12-26"
        )
        assertFalse(activeToday.isMistActive)
        assertEquals("Sunlit glass", activeToday.mistStatusLabel)
    }

    @Test
    fun mondayWeekAlignmentGroupsSundayWithSameWeek() {
        assertEquals("2026-12-21", BotanicalGardenEngine.weekStartKeyFor("2026-12-21")) // Mon
        assertEquals("2026-12-21", BotanicalGardenEngine.weekStartKeyFor("2026-12-26")) // Sat
        assertEquals("2026-12-21", BotanicalGardenEngine.weekStartKeyFor("2026-12-27")) // Sun
        assertEquals("2026-12-28", BotanicalGardenEngine.weekStartKeyFor("2026-12-28")) // Next Mon
    }
}
