package com.example

import com.example.core.DateUtils
import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.FocusSession
import com.example.data.SessionStatus
import com.example.data.UserProfile
import com.example.domain.GamificationEngine
import com.example.domain.WeeklyFocusArchetype
import com.example.domain.WeeklyRecapEngine
import com.example.ui.screens.isAllowedYouTubeEmbedUrl
import com.example.ui.screens.isValidYouTubeId
import com.example.ui.screens.normalizeSafeBrowserUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreLaunchHardeningTest {

    @Test
    fun tenMinuteThresholdGatesXpStreakAndFreezes() {
        assertFalse(GamificationEngine.qualifiesForRewards(0))
        assertFalse(GamificationEngine.qualifiesForRewards(2))
        assertFalse(GamificationEngine.qualifiesForRewards(9))
        assertTrue(GamificationEngine.qualifiesForRewards(10))
        assertTrue(GamificationEngine.qualifiesForRewards(25))

        val profile = UserProfile(
            xpTotal = 120L,
            level = 2L,
            currentStreak = 3L,
            longestStreak = 5L,
            streakFreezesAvailable = 1L,
            lastActiveDate = "2026-12-24"
        )

        val warmUp = GamificationEngine.computeFocusReward(
            profile = profile,
            minutesFocused = 4,
            xpAlreadyEarnedToday = 0,
            todayKey = "2026-12-26"
        )
        assertEquals(0, warmUp.grantedXp)
        assertEquals(120L, warmUp.newTotalXp)
        assertEquals(3L, warmUp.newStreak)
        assertEquals(0L, warmUp.freezesUsed)

        val qualified = GamificationEngine.computeFocusReward(
            profile = profile,
            minutesFocused = 10,
            xpAlreadyEarnedToday = 0,
            todayKey = "2026-12-26"
        )
        assertTrue(qualified.grantedXp > 0)
        assertTrue(qualified.newTotalXp > 120L)
        assertEquals(4L, qualified.newStreak)
        assertEquals(1L, qualified.freezesUsed)
    }

    @Test
    fun shortSessionsNeverEarnStormNavigatorOrEstimatedXp() {
        val sessions = listOf(
            FocusSession(id = "s1", dateKey = "2026-12-22", actualMinutes = 3L, status = SessionStatus.COMPLETED.name),
            FocusSession(id = "s2", dateKey = "2026-12-23", actualMinutes = 4L, status = SessionStatus.COMPLETED.name)
        )
        val events = (1..8).map {
            BlockingEvent(id = "e$it", dateKey = "2026-12-23", eventType = BlockingEventType.BLOCKED.name)
        }
        val archive = WeeklyRecapEngine.buildArchive(
            sessions = sessions,
            blockingEvents = events,
            todayKey = "2026-12-26",
            currentStreakDays = 0
        )
        val current = archive.currentSnapshot
        assertEquals(WeeklyFocusArchetype.BUILDING_RHYTHM, current.archetype)
        assertEquals(0, current.estimatedXp)
        assertEquals(7, current.totalMinutes)
    }

    @Test
    fun zeroMinutesWithBlockedUrgesReturnsBuildingRhythm() {
        val events = (1..10).map {
            BlockingEvent(id = "e$it", dateKey = "2026-12-25", eventType = BlockingEventType.SHORTS_INTERCEPTED.name)
        }
        val archive = WeeklyRecapEngine.buildArchive(
            sessions = emptyList(),
            blockingEvents = events,
            todayKey = "2026-12-26",
            currentStreakDays = 0
        )
        assertEquals(WeeklyFocusArchetype.BUILDING_RHYTHM, archive.currentSnapshot.archetype)
    }

    @Test
    fun generateStampCodeHandlesAllIntSeedsWithoutBiasOrOverflow() {
        val seeds = listOf(0, 1, 999, 8999, 9000, -1, -9001, Int.MAX_VALUE, Int.MIN_VALUE)
        val regex = Regex("^CD-2026-[1-9][0-9]{3}$")
        seeds.forEach { seed ->
            val code = DateUtils.generateStampCode("2026-12-26", seed)
            assertTrue("Unexpected code $code for seed $seed", regex.matches(code))
        }
        assertEquals("CD-2026-1000", DateUtils.generateStampCode("2026-12-26", 0))
        assertEquals("CD-2026-9999", DateUtils.generateStampCode("2026-12-26", 8999))
        assertEquals("CD-2026-9999", DateUtils.generateStampCode("2026-12-26", -1))
    }

    @Test
    fun youTubeAndBrowserValidatorsBlockInjectionAndUnsafeSchemes() {
        // Video / playlist IDs
        assertTrue(isValidYouTubeId("dQw4w9WgXcQ"))
        assertTrue(isValidYouTubeId("PL1234567890_abc-def"))
        assertFalse(isValidYouTubeId("abc"))
        assertFalse(isValidYouTubeId("abc\"><script>alert(1)</script>"))
        assertFalse(isValidYouTubeId("abc&foo=bar"))

        // Embed URL checks
        assertTrue(isAllowedYouTubeEmbedUrl("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?rel=0"))
        assertTrue(isAllowedYouTubeEmbedUrl("https://www.youtube.com/embed/videoseries?list=PL123456"))
        assertFalse(isAllowedYouTubeEmbedUrl("http://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"))
        assertFalse(isAllowedYouTubeEmbedUrl("https://evil.example/https://www.youtube-nocookie.com/embed/abc"))
        assertFalse(isAllowedYouTubeEmbedUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(isAllowedYouTubeEmbedUrl("javascript:alert(1)"))

        // Study Browser URL checks
        assertEquals("https://khanacademy.org", normalizeSafeBrowserUrl("khanacademy.org"))
        assertEquals("https://scholar.google.com/scholar?q=focus", normalizeSafeBrowserUrl("https://scholar.google.com/scholar?q=focus"))
        assertNotNull(normalizeSafeBrowserUrl("http://example.com"))
        assertNull(normalizeSafeBrowserUrl("javascript:alert(1)"))
        assertNull(normalizeSafeBrowserUrl("file:///etc/passwd"))
        assertNull(normalizeSafeBrowserUrl("content://com.android.contacts/data"))
        assertNull(normalizeSafeBrowserUrl("data:text/html,<script>alert(1)</script>"))
        assertNull(normalizeSafeBrowserUrl("   "))
    }
}
