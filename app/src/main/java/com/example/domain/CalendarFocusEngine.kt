package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class CalendarEventItem(
    val id: Long,
    val title: String,
    val description: String = "",
    val startEpochMs: Long,
    val endEpochMs: Long,
    val allDay: Boolean = false,
    val calendarName: String = "",
    val calendarColor: Int = 0,
    val dateKey: String = ""
)

data class CalendarFocusBlock(
    val event: CalendarEventItem,
    val matchedKeyword: String,
    val durationMinutes: Int,
    val startTimeLabel: String,
    val endTimeLabel: String,
    val isActiveNow: Boolean
) {
    val stableKey: String get() = "${event.id}_${event.startEpochMs}"
}

data class CalendarSyncSnapshot(
    val permissionGranted: Boolean = false,
    val syncEnabled: Boolean = false,
    val autoShieldEnabled: Boolean = true,
    val keywordsCsv: String = CalendarFocusEngine.DEFAULT_KEYWORDS_CSV,
    val matchedBlocks: List<CalendarFocusBlock> = emptyList(),
    val isLoading: Boolean = false,
    val lastSyncedEpochMs: Long = 0L
) {
    val keywords: List<String> get() = CalendarFocusEngine.parseKeywords(keywordsCsv)
    val nextUpcomingBlock: CalendarFocusBlock? get() = matchedBlocks.firstOrNull()
    val activeNowBlock: CalendarFocusBlock? get() = matchedBlocks.firstOrNull { it.isActiveNow }
}

/**
 * Pure Kotlin keyword matcher and duration calculator for read-only Calendar Sync.
 * Zero Android dependencies so matching logic is 100% JVM unit-testable.
 */
object CalendarFocusEngine {
    const val DEFAULT_KEYWORDS_CSV = "#focus, study, deep work, focus block, exam"
    const val MIN_BLOCK_MINUTES = 10
    const val MAX_BLOCK_MINUTES = 120
    const val SYNC_WINDOW_DAYS = 7

    fun parseKeywords(rawCsv: String): List<String> {
        val parsed = rawCsv
            .split(",", ";", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
        return if (parsed.isEmpty()) {
            DEFAULT_KEYWORDS_CSV.split(",").map { it.trim() }
        } else {
            parsed
        }
    }

    fun matchFocusBlocks(
        events: List<CalendarEventItem>,
        keywords: List<String>,
        nowEpochMs: Long
    ): List<CalendarFocusBlock> {
        if (events.isEmpty() || keywords.isEmpty()) return emptyList()
        val timeFmt = SimpleDateFormat("h:mm a", Locale.US)

        return events
            .asSequence()
            .filter { !it.allDay && it.endEpochMs > nowEpochMs && it.endEpochMs > it.startEpochMs }
            .distinctBy { "${it.id}_${it.startEpochMs}" }
            .mapNotNull { event ->
                val haystack = "${event.title} ${event.description}".lowercase(Locale.US)
                val matched = keywords.firstOrNull { kw ->
                    val normalizedKw = kw.trim().lowercase(Locale.US)
                    normalizedKw.isNotEmpty() && haystack.contains(normalizedKw)
                } ?: return@mapNotNull null

                val rawMins = ((event.endEpochMs - event.startEpochMs) / 60_000.0).roundToInt()
                val clampedMins = rawMins.coerceIn(MIN_BLOCK_MINUTES, MAX_BLOCK_MINUTES)
                val activeNow = nowEpochMs in event.startEpochMs..event.endEpochMs

                CalendarFocusBlock(
                    event = event,
                    matchedKeyword = matched,
                    durationMinutes = clampedMins,
                    startTimeLabel = timeFmt.format(Date(event.startEpochMs)),
                    endTimeLabel = timeFmt.format(Date(event.endEpochMs)),
                    isActiveNow = activeNow
                )
            }
            .sortedBy { it.event.startEpochMs }
            .toList()
    }

    fun blocksForDate(blocks: List<CalendarFocusBlock>, dateKey: String): List<CalendarFocusBlock> =
        blocks.filter { it.event.dateKey == dateKey }

    /** Picks the next future block eligible for a quiet reminder alarm. */
    fun nextReminderBlock(blocks: List<CalendarFocusBlock>, nowEpochMs: Long): CalendarFocusBlock? =
        blocks.firstOrNull { it.event.startEpochMs > nowEpochMs + 15_000L }

    /** Short subject/title label safe to pre-fill into the Focus timer draft. */
    fun cleanBlockTitle(rawTitle: String): String =
        rawTitle.trim().ifBlank { "Focus Block" }.take(40)
}
