package com.example.domain

import java.util.Calendar

/**
 * Prioritized timely moments that may auto-surface directly below Home's hero card.
 * Keeping the surfaced list strictly capped preserves Cadence's calm, breathable studio feel.
 */
enum class HomeTimelySlot {
    ACTIVE_ROOM,
    UP_NEXT_BLOCK,
    WILLPOWER_DIP,
    LIVE_DUO_PARTNER,
    FRESH_RECAP
}

/**
 * Pure Kotlin policy selecting at most [MAX_TIMELY_SLOTS] timely rows for Home.
 * Zero Android UI dependencies so surfacing rules are directly unit-testable on the JVM.
 */
object HomeClarityEngine {
    const val MAX_TIMELY_SLOTS = 3
    private const val DIP_LEAD_MINUTES = 60
    private const val DIP_TAIL_MINUTES = 90
    private const val MINUTES_PER_DAY = 24 * 60

    fun isWithinDipWindow(nowMinutesOfDay: Int, dipStartHour: Int?): Boolean {
        if (dipStartHour == null) return false
        val safeHour = dipStartHour.coerceIn(0, 23)
        val anchor = safeHour * 60
        val current = ((nowMinutesOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val deltaFromAnchor = shortestSignedMinuteDelta(current, anchor)
        return deltaFromAnchor in -DIP_LEAD_MINUTES..DIP_TAIL_MINUTES
    }

    /** Returns signed difference (current - anchor) wrapped cleanly across midnight into [-720, +720]. */
    private fun shortestSignedMinuteDelta(current: Int, anchor: Int): Int {
        var diff = current - anchor
        if (diff > MINUTES_PER_DAY / 2) diff -= MINUTES_PER_DAY
        if (diff < -MINUTES_PER_DAY / 2) diff += MINUTES_PER_DAY
        return diff
    }

    /**
     * Sunday (Calendar.SUNDAY = 1) or Monday (Calendar.MONDAY = 2) are natural reflection windows
     * for surfacing a completed Weekly Recap Wrapped deck automatically on Home.
     */
    fun isRecapFreshWindow(calendarDayOfWeek: Int): Boolean =
        calendarDayOfWeek == Calendar.SUNDAY || calendarDayOfWeek == Calendar.MONDAY

    fun selectTimelySlots(
        nowMinutesOfDay: Int,
        calendarDayOfWeek: Int,
        hasActiveRoom: Boolean,
        hasUpcomingSchedule: Boolean,
        willpowerDipHour: Int?,
        partnerIsFocusing: Boolean,
        hasRecapActivity: Boolean,
        maxSlots: Int = MAX_TIMELY_SLOTS
    ): List<HomeTimelySlot> {
        val candidates = buildList {
            if (hasActiveRoom) add(HomeTimelySlot.ACTIVE_ROOM)
            if (hasUpcomingSchedule) add(HomeTimelySlot.UP_NEXT_BLOCK)
            if (isWithinDipWindow(nowMinutesOfDay, willpowerDipHour)) add(HomeTimelySlot.WILLPOWER_DIP)
            if (partnerIsFocusing) add(HomeTimelySlot.LIVE_DUO_PARTNER)
            if (hasRecapActivity && isRecapFreshWindow(calendarDayOfWeek)) add(HomeTimelySlot.FRESH_RECAP)
        }
        return candidates.take(maxSlots.coerceAtLeast(0))
    }
}
