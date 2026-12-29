package com.example

import com.example.data.AppBlocklist
import com.example.data.StudySchedule
import com.example.data.StudyTask
import com.example.data.WebListMode
import com.example.data.WebsiteBlocklist
import com.example.data.YouTubeEntryType
import com.example.domain.DisciplineRuleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DisciplineRuleEngineTest {

    @Test
    fun normalizeDomain_stripsSchemeWwwAndPath() {
        assertEquals("youtube.com", DisciplineRuleEngine.normalizeDomain("https://www.YouTube.com/watch?v=abc"))
        assertEquals("scholar.google.com", DisciplineRuleEngine.normalizeDomain("http://scholar.google.com/scholar?q=ai"))
        assertEquals("reddit.com", DisciplineRuleEngine.normalizeDomain("reddit.com/r/studying"))
        assertEquals("", DisciplineRuleEngine.normalizeDomain("not a domain"))
        assertEquals("", DisciplineRuleEngine.normalizeDomain("   "))
    }

    @Test
    fun isUrlBlocked_allowlistTakesPrecedenceOverBlocklist() {
        val lists = listOf(
            WebsiteBlocklist(
                id = "1",
                name = "Study Only",
                mode = WebListMode.ALLOWLIST.name,
                domains = listOf("khanacademy.org", "wikipedia.org"),
                active = true
            ),
            WebsiteBlocklist(
                id = "2",
                name = "Social",
                mode = WebListMode.BLOCKLIST.name,
                domains = listOf("instagram.com"),
                active = true
            )
        )
        assertFalse(DisciplineRuleEngine.isUrlBlocked("https://www.khanacademy.org/math", lists).first)
        assertFalse(DisciplineRuleEngine.isUrlBlocked("https://en.wikipedia.org/wiki/Calculus", lists).first)
        val blocked = DisciplineRuleEngine.isUrlBlocked("https://example.com/news", lists)
        assertTrue(blocked.first)
        assertEquals("Study Only", blocked.second)
    }

    @Test
    fun isUrlBlocked_matchesSubdomainAndKeyword() {
        val lists = listOf(
            WebsiteBlocklist(
                id = "1",
                name = "Distractions",
                mode = WebListMode.BLOCKLIST.name,
                domains = listOf("reddit.com"),
                keywords = listOf("shorts", "reels"),
                active = true
            )
        )
        assertTrue(DisciplineRuleEngine.isUrlBlocked("https://old.reddit.com/r/all", lists).first)
        assertTrue(DisciplineRuleEngine.isUrlBlocked("https://example.org/watch/reels-123", lists).first)
        assertFalse(DisciplineRuleEngine.isUrlBlocked("https://mit.edu/lectures", lists).first)
    }

    @Test
    fun parseYouTubeInput_handlesVideoPlaylistChannelShortsAndHandles() {
        val video = DisciplineRuleEngine.parseYouTubeInput("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertNotNull(video)
        assertEquals(YouTubeEntryType.VIDEO, video?.entryType)
        assertEquals("dQw4w9WgXcQ", video?.externalId)

        val shortUrl = DisciplineRuleEngine.parseYouTubeInput("https://youtu.be/abc123_DEF0")
        assertEquals(YouTubeEntryType.VIDEO, shortUrl?.entryType)
        assertEquals("abc123_DEF0", shortUrl?.externalId)

        val playlist = DisciplineRuleEngine.parseYouTubeInput("https://youtube.com/playlist?list=PL1234567890AB")
        assertEquals(YouTubeEntryType.PLAYLIST, playlist?.entryType)

        val handle = DisciplineRuleEngine.parseYouTubeInput("https://www.youtube.com/@3blue1brown")
        assertEquals(YouTubeEntryType.CHANNEL, handle?.entryType)
        assertEquals("@3blue1brown", handle?.externalId)

        val shorts = DisciplineRuleEngine.parseYouTubeInput("https://www.youtube.com/shorts/abc123_DEF0")
        assertEquals(YouTubeEntryType.VIDEO, shorts?.entryType)

        assertNull(DisciplineRuleEngine.parseYouTubeInput("https://evil.example.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun isScheduleActiveNow_respectsDayWindowAndEnabled() {
        val sch = StudySchedule(
            daysOfWeek = listOf(1L, 3L, 5L),
            startMinutes = 1020L, // 17:00
            durationMinutes = 60L, // until 18:00
            enabled = true
        )
        assertTrue(DisciplineRuleEngine.isScheduleActiveNow(sch, 1, 1020))
        assertTrue(DisciplineRuleEngine.isScheduleActiveNow(sch, 3, 1079))
        assertFalse(DisciplineRuleEngine.isScheduleActiveNow(sch, 3, 1080))
        assertFalse(DisciplineRuleEngine.isScheduleActiveNow(sch, 2, 1030))
        assertFalse(DisciplineRuleEngine.isScheduleActiveNow(sch.copy(enabled = false), 1, 1030))
    }

    @Test
    fun quotaHelpers_clampAndDetectExceeded() {
        assertEquals(12, DisciplineRuleEngine.remainingAllowanceMinutes(30, 18))
        assertEquals(0, DisciplineRuleEngine.remainingAllowanceMinutes(30, 45))

        val list = AppBlocklist(dailyLimitMinutes = 30L, active = true)
        assertFalse(DisciplineRuleEngine.isDailyQuotaExceeded(list, 29))
        assertTrue(DisciplineRuleEngine.isDailyQuotaExceeded(list, 30))
        assertFalse(DisciplineRuleEngine.isDailyQuotaExceeded(list.copy(active = false), 60))
    }

    @Test
    fun detectTaskConflicts_findsOverlappingSameDayTasks() {
        val tasks = listOf(
            StudyTask(id = "a", title = "Calc", scheduledDate = "2026-05-01", scheduledStartMinutes = 600L, estimatedMinutes = 60L, status = "PENDING"),
            StudyTask(id = "b", title = "Physics", scheduledDate = "2026-05-01", scheduledStartMinutes = 640L, estimatedMinutes = 45L, status = "PENDING"),
            StudyTask(id = "c", title = "History", scheduledDate = "2026-05-01", scheduledStartMinutes = 640L, estimatedMinutes = 30L, status = "COMPLETED")
        )
        val conflicts = DisciplineRuleEngine.detectTaskConflicts(tasks)
        assertEquals(1, conflicts.size)
        assertEquals(20, conflicts.first().overlapMinutes)
    }

    @Test
    fun generateRoomCode_producesSixSafeUppercaseChars() {
        val code = DisciplineRuleEngine.generateRoomCode(Random(42))
        assertEquals(6, code.length)
        assertTrue(code.all { it in "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" })
    }
}
