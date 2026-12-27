package com.example.domain

import com.example.data.LeaderboardEntry

enum class LeagueTier(
    val id: String,
    val label: String,
    val subtitle: String,
    val minMinutes: Long,
    val maxMinutesExclusive: Long
) {
    SEED("SEED", "Seed League", "First roots taking hold", 0L, 60L),
    SPROUT("SPROUT", "Sprout League", "Building daily momentum", 60L, 180L),
    TIMBER("TIMBER", "Timber League", "Steady and grounded", 180L, 360L),
    CANOPY("CANOPY", "Canopy League", "Sustained deep work", 360L, 600L),
    GROVE("GROVE", "Grove League", "Consistent leadership", 600L, 1000L),
    SOLSTICE("SOLSTICE", "Solstice League", "Peak focused rhythm", 1000L, Long.MAX_VALUE);

    val nextTier: LeagueTier?
        get() = entries.getOrNull(ordinal + 1)

    fun progressFraction(minutes: Long): Float {
        if (nextTier == null) return 1f
        val span = (maxMinutesExclusive - minMinutes).coerceAtLeast(1L)
        return ((minutes - minMinutes).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun minutesToNextTier(minutes: Long): Long =
        if (nextTier == null) 0L else (maxMinutesExclusive - minutes).coerceAtLeast(0L)

    companion object {
        fun tierForMinutes(minutes: Long): LeagueTier =
            entries.lastOrNull { minutes >= it.minMinutes } ?: SEED
    }
}

data class RankedStanding(
    val rank: Int,
    val entry: LeaderboardEntry,
    val tier: LeagueTier,
    val isCurrentUser: Boolean,
    val inPromotionZone: Boolean
)

data class LeagueBoardSnapshot(
    val standings: List<RankedStanding>,
    val podium: List<RankedStanding>,
    val rest: List<RankedStanding>,
    val myStanding: RankedStanding?,
    val myTier: LeagueTier,
    val myMinutes: Long,
    val minutesToNextRank: Long?,
    val rankAheadName: String?,
    val isWeekly: Boolean
)

object LeagueEngine {
    const val PROMOTION_SLOTS = 3

    fun buildBoard(
        rawEntries: List<LeaderboardEntry>,
        currentUid: String,
        isWeekly: Boolean
    ): LeagueBoardSnapshot {
        val sorted = rawEntries.sortedWith(
            compareByDescending<LeaderboardEntry> { it.focusMinutes }
                .thenByDescending { it.streakDays }
                .thenByDescending { it.sessionsCompleted }
                .thenBy { it.displayName.lowercase() }
        )

        val standings = sorted.mapIndexed { idx, entry ->
            val rank = idx + 1
            RankedStanding(
                rank = rank,
                entry = entry,
                tier = LeagueTier.tierForMinutes(entry.focusMinutes),
                isCurrentUser = entry.uid == currentUid,
                inPromotionZone = isWeekly && rank <= PROMOTION_SLOTS
            )
        }

        val myStanding = standings.firstOrNull { it.isCurrentUser }
        val myMinutes = myStanding?.entry?.focusMinutes ?: 0L
        val myTier = LeagueTier.tierForMinutes(myMinutes)

        val above = if (myStanding != null && myStanding.rank > 1) {
            standings.getOrNull(myStanding.rank - 2)
        } else null
        val gapMinutes = above?.let { (it.entry.focusMinutes - myMinutes).coerceAtLeast(0L) + if (it.entry.focusMinutes == myMinutes) 1L else 0L }

        return LeagueBoardSnapshot(
            standings = standings,
            podium = standings.take(3),
            rest = if (standings.size > 3) standings.drop(3) else emptyList(),
            myStanding = myStanding,
            myTier = myTier,
            myMinutes = myMinutes,
            minutesToNextRank = gapMinutes,
            rankAheadName = above?.entry?.displayName,
            isWeekly = isWeekly
        )
    }

    /** Formats a calm countdown until Monday 00:00 local time for weekly league reset. */
    fun weeklyResetLabel(nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowEpochMs }
        val dow = cal.get(java.util.Calendar.DAY_OF_WEEK) // 1=Sun, 2=Mon..7=Sat
        val daysUntilMonday = when (dow) {
            java.util.Calendar.MONDAY -> 7
            java.util.Calendar.SUNDAY -> 1
            else -> java.util.Calendar.SATURDAY - dow + 2
        }
        return if (daysUntilMonday == 1) "Resets tomorrow" else "Resets in ${daysUntilMonday}d"
    }
}
