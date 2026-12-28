package com.example.domain

import com.example.data.AppBlocklist
import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.StudySchedule
import com.example.data.StudyTask
import com.example.data.WebListMode
import com.example.data.WebsiteBlocklist
import com.example.data.YouTubeEntryType
import java.net.URI
import java.util.Locale

data class ParsedYouTubeLink(
    val entryType: YouTubeEntryType,
    val externalId: String,
    val defaultTitle: String
)

data class ScheduleConflict(
    val firstTitle: String,
    val secondTitle: String,
    val dateKey: String,
    val overlapMinutes: Int
)

data class UrgesResistedSummary(
    val totalResisted: Int,
    val resistedToday: Int,
    val passesTotal: Int,
    val passesToday: Int,
    val shortFormResisted: Int
) {
    val resistRatePercent: Int
        get() {
            val attempts = totalResisted + passesTotal
            return if (attempts <= 0) 100 else ((totalResisted * 100f) / attempts).toInt().coerceIn(0, 100)
        }
}

object DisciplineRuleEngine {

    /** Normalize user-entered URL or hostname into a bare lowercase domain (no path/query/scheme). */
    fun normalizeDomain(raw: String): String {
        val trimmed = raw.trim().lowercase(Locale.US)
        if (trimmed.isBlank()) return ""
        val withScheme = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val host = runCatching { URI(withScheme).host }.getOrNull()
            ?: trimmed.substringBefore('/').substringBefore('?').substringBefore(':')
        return host.removePrefix("www.").removeSuffix(".")
            .takeIf { it.contains('.') && it.length in 4..120 && !it.contains(' ') }
            .orEmpty()
    }

    /** Check whether a target URL should be blocked by active website blocklists / allowlists. */
    fun isUrlBlocked(url: String, lists: List<WebsiteBlocklist>): Pair<Boolean, String> {
        val domain = normalizeDomain(url)
        if (domain.isBlank()) return false to ""
        val loweredUrl = url.lowercase(Locale.US)
        val activeLists = lists.filter { it.active }

        // Study-only allowlists take strict precedence when enabled
        val allowlists = activeLists.filter { WebListMode.safeParse(it.mode) == WebListMode.ALLOWLIST }
        if (allowlists.isNotEmpty()) {
            val allowedDomains = allowlists.flatMap { it.domains }.map { normalizeDomain(it) }.filter { it.isNotBlank() }
            val isAllowed = allowedDomains.any { allowed ->
                domain == allowed || domain.endsWith(".$allowed")
            }
            if (!isAllowed) {
                return true to allowlists.first().name
            }
        }

        // Standard blocklists & keyword guards
        for (list in activeLists.filter { WebListMode.safeParse(it.mode) == WebListMode.BLOCKLIST }) {
            val matchedDomain = list.domains.map { normalizeDomain(it) }.any { blocked ->
                blocked.isNotBlank() && (domain == blocked || domain.endsWith(".$blocked"))
            }
            val matchedKeyword = list.keywords.any { kw ->
                kw.isNotBlank() && loweredUrl.contains(kw.trim().lowercase(Locale.US))
            }
            if (matchedDomain || matchedKeyword) {
                return true to list.name
            }
        }
        return false to ""
    }

    /** Parse YouTube video, playlist, or channel URLs/IDs into safe structured metadata. */
    fun parseYouTubeInput(raw: String): ParsedYouTubeLink? {
        val input = raw.trim()
        if (input.isBlank()) return null

        // Direct video ID (11 chars)
        if (input.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) {
            return ParsedYouTubeLink(YouTubeEntryType.VIDEO, input, "Study Video ($input)")
        }
        // Direct channel ID (UC...)
        if (input.matches(Regex("^UC[a-zA-Z0-9_-]{20,30}$"))) {
            return ParsedYouTubeLink(YouTubeEntryType.CHANNEL, input, "Study Channel")
        }

        val uri = runCatching {
            URI(if (input.contains("://")) input else "https://$input")
        }.getOrNull() ?: return null

        val host = uri.host?.lowercase(Locale.US).orEmpty()
        if (!host.contains("youtube.com") && !host.contains("youtu.be")) return null

        val path = uri.path.orEmpty()
        val query = uri.rawQuery.orEmpty().split('&').mapNotNull { part ->
            val idx = part.indexOf('=')
            if (idx > 0) part.substring(0, idx) to part.substring(idx + 1) else null
        }.toMap()

        query["list"]?.takeIf { it.length >= 10 }?.let { listId ->
            return ParsedYouTubeLink(YouTubeEntryType.PLAYLIST, listId, "Study Playlist")
        }

        query["v"]?.takeIf { it.matches(Regex("^[a-zA-Z0-9_-]{11}$")) }?.let { vid ->
            return ParsedYouTubeLink(YouTubeEntryType.VIDEO, vid, "Study Video")
        }

        if (host.contains("youtu.be")) {
            val vid = path.trim('/').take(11)
            if (vid.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) {
                return ParsedYouTubeLink(YouTubeEntryType.VIDEO, vid, "Study Video")
            }
        }

        if (path.startsWith("/shorts/")) {
            val vid = path.removePrefix("/shorts/").substringBefore('/').take(11)
            if (vid.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) {
                return ParsedYouTubeLink(YouTubeEntryType.VIDEO, vid, "Study Video")
            }
        }

        if (path.startsWith("/channel/")) {
            val ch = path.removePrefix("/channel/").substringBefore('/')
            if (ch.length >= 10) {
                return ParsedYouTubeLink(YouTubeEntryType.CHANNEL, ch, "Study Channel")
            }
        }

        if (path.startsWith("/@")) {
            val handle = path.substringBefore('?').removePrefix("/")
            if (handle.length >= 3) {
                return ParsedYouTubeLink(YouTubeEntryType.CHANNEL, handle, handle)
            }
        }

        return null
    }

    /** Check whether a block schedule window is currently active. */
    fun isScheduleActiveNow(
        schedule: StudySchedule,
        dayOfWeekIso: Int, // 1 = Mon .. 7 = Sun
        minutesOfDay: Int
    ): Boolean {
        if (!schedule.enabled) return false
        if (dayOfWeekIso.toLong() !in schedule.daysOfWeek) return false
        val start = schedule.startMinutes.toInt()
        val end = start + schedule.durationMinutes.toInt()
        return minutesOfDay in start until end
    }

    /** Compute remaining daily allowance in minutes for an app blocklist. */
    fun remainingAllowanceMinutes(limitMinutes: Int, usedMinutes: Int): Int =
        (limitMinutes - usedMinutes).coerceAtLeast(0)

    /** Return whether a blocklist has exhausted its daily quota. */
    fun isDailyQuotaExceeded(list: AppBlocklist, usedMinutes: Int): Boolean =
        list.active && list.dailyLimitMinutes > 0L && usedMinutes >= list.dailyLimitMinutes.toInt()

    /**
     * Determine whether app-level focus blocking should be enforced right now.
     * Unlocks automatically on pause, breaks, session finish, or countdown expiry.
     */
    fun shouldBlockDuringFocus(
        running: Boolean,
        paused: Boolean,
        phase: String,
        autoBlockDuringFocus: Boolean,
        strictMode: Boolean,
        isStopwatch: Boolean,
        activeEndEpochMs: Long,
        nowEpochMs: Long
    ): Boolean {
        if (!running || paused) return false
        if (phase != "FOCUS") return false
        if (!autoBlockDuringFocus && !strictMode) return false
        if (!isStopwatch && activeEndEpochMs > 0L && nowEpochMs >= activeEndEpochMs) return false
        return true
    }

    /**
     * Union individually guarded packages with packages belonging to active AppBlocklist rules
     * so both quick app checkboxes and "Focus sessions only" rules are enforced together.
     */
    fun resolveFocusBlockedPackages(
        selectedPackages: Set<String>,
        blocklists: List<AppBlocklist>
    ): Set<String> = buildSet {
        addAll(selectedPackages)
        blocklists.forEach { list ->
            if (list.active) addAll(list.packageNames)
        }
    }

    /** Detect overlapping scheduled tasks on the same day. */
    fun detectTaskConflicts(tasks: List<StudyTask>): List<ScheduleConflict> {
        val scheduled = tasks.filter {
            it.scheduledDate.isNotBlank() && it.scheduledStartMinutes != null && it.status != "COMPLETED"
        }.groupBy { it.scheduledDate }

        val conflicts = mutableListOf<ScheduleConflict>()
        for ((date, dayTasks) in scheduled) {
            val sorted = dayTasks.sortedBy { it.scheduledStartMinutes ?: 0L }
            for (i in 0 until sorted.size - 1) {
                val a = sorted[i]
                val b = sorted[i + 1]
                val aStart = (a.scheduledStartMinutes ?: 0L).toInt()
                val aEnd = aStart + (a.scheduledDurationMinutes ?: a.estimatedMinutes).toInt()
                val bStart = (b.scheduledStartMinutes ?: 0L).toInt()
                if (aEnd > bStart) {
                    conflicts.add(
                        ScheduleConflict(
                            firstTitle = a.title,
                            secondTitle = b.title,
                            dateKey = date,
                            overlapMinutes = aEnd - bStart
                        )
                    )
                }
            }
        }
        return conflicts
    }

    /** Build a short, readable, uppercase room invite code. */
    fun generateRoomCode(seedRandom: kotlin.random.Random = kotlin.random.Random): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(alphabet[seedRandom.nextInt(alphabet.length)]) }
        }
    }

    /**
     * Aggregate real resisted-urge vs intentional-pass counts directly from logged
     * blockingEvents (zero extra Firestore schema required).
     */
    fun summarizeUrges(events: List<BlockingEvent>, todayKey: String): UrgesResistedSummary {
        var totalResisted = 0
        var resistedToday = 0
        var passesTotal = 0
        var passesToday = 0
        var shortFormResisted = 0
        for (evt in events) {
            val type = BlockingEventType.safeParse(evt.eventType)
            val isToday = evt.dateKey == todayKey
            if (type == BlockingEventType.EXCEPTION_GRANTED) {
                passesTotal++
                if (isToday) passesToday++
            } else {
                totalResisted++
                if (isToday) resistedToday++
                if (type == BlockingEventType.SHORTS_INTERCEPTED) shortFormResisted++
            }
        }
        return UrgesResistedSummary(
            totalResisted = totalResisted,
            resistedToday = resistedToday,
            passesTotal = passesTotal,
            passesToday = passesToday,
            shortFormResisted = shortFormResisted
        )
    }

    /** Curated starter distracting domains users can add with one tap. */
    val starterSocialDomains = listOf("instagram.com", "tiktok.com", "x.com", "twitter.com", "facebook.com", "reddit.com")
    val starterEntertainmentDomains = listOf("netflix.com", "twitch.tv", "9gag.com", "imgur.com", "discord.com")
    val starterStudyDomains = listOf("khanacademy.org", "wikipedia.org", "scholar.google.com", "coursera.org", "mit.edu", "ocw.mit.edu", "arxiv.org")
    val adultFilterKeywords = listOf("nsfw", "xxx", "porn", "adult")
}
