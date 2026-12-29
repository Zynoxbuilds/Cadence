package com.example.domain

import com.example.data.DuoPair
import com.example.data.ParticipantFocusStatus
import kotlin.random.Random

data class DuoDayProgress(
    val myMinutesToday: Int,
    val partnerMinutesToday: Int,
    val dailyGoalMinutes: Int,
    val myGoalMet: Boolean,
    val partnerGoalMet: Boolean,
    val bothGoalMet: Boolean,
    val effectiveStreakDays: Int,
    val longestStreakDays: Int,
    val myStatus: ParticipantFocusStatus,
    val partnerName: String,
    val partnerPhotoUrl: String,
    val partnerStatus: ParticipantFocusStatus,
    val partnerFocusEndsAtMs: Long,
    val isWaitingForPartner: Boolean,
    val lastWaveFromPartnerAtMs: Long,
    val lastWaveFromPartnerName: String,
    val lastWaveSentByMeAtMs: Long
)

data class DuoContributionResult(
    val newHostMinutes: Long,
    val newHostDateKey: String,
    val newGuestMinutes: Long,
    val newGuestDateKey: String,
    val newStreakDays: Long,
    val newLongestStreak: Long,
    val newLastBothMetDate: String,
    val justCompletedDuoDay: Boolean
)

/**
 * Pure domain logic for Shared "Duo Streaks" & silent body-doubling presence.
 * Rule: Both partners must focus >= 15 minutes on the same calendar day to increment the shared streak.
 */
object DuoStreakEngine {
    const val DAILY_TARGET_MINUTES = 15
    const val CODE_LENGTH = 6
    const val WAVE_COOLDOWN_MS = 10_000L
    const val RECENT_WAVE_WINDOW_MS = 15 * 60_000L

    // Omits look-alike characters (0, O, 1, I) for calm, error-free code sharing.
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val CODE_REGEX = Regex("^[A-Z0-9]{6}$")

    fun generateDuoCode(random: Random = Random.Default): String = buildString(CODE_LENGTH) {
        repeat(CODE_LENGTH) {
            append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
        }
    }

    fun normalizeDuoCode(raw: String): String =
        raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(CODE_LENGTH)

    fun isValidDuoCode(raw: String): Boolean = CODE_REGEX.matches(raw.trim().uppercase())

    fun computeProgress(
        pair: DuoPair,
        currentUid: String,
        todayKey: String,
        yesterdayKey: String
    ): DuoDayProgress {
        val isHost = pair.hostUid == currentUid
        val goal = pair.dailyGoalMinutes.toInt().coerceIn(5, 180)
        val waiting = pair.status == "WAITING" || pair.guestUid.isBlank()

        val myRawMin = if (isHost) {
            if (pair.hostLastDateKey == todayKey) pair.hostTodayMinutes.toInt() else 0
        } else {
            if (pair.guestLastDateKey == todayKey) pair.guestTodayMinutes.toInt() else 0
        }.coerceAtLeast(0)

        val partnerRawMin = if (isHost) {
            if (pair.guestLastDateKey == todayKey) pair.guestTodayMinutes.toInt() else 0
        } else {
            if (pair.hostLastDateKey == todayKey) pair.hostTodayMinutes.toInt() else 0
        }.coerceAtLeast(0)

        val effectiveStreak = if (
            pair.lastBothMetDate == todayKey || pair.lastBothMetDate == yesterdayKey
        ) {
            pair.streakDays.toInt().coerceAtLeast(0)
        } else {
            0
        }

        val myStatus = ParticipantFocusStatus.safeParse(
            if (isHost) pair.hostFocusStatus else pair.guestFocusStatus
        )
        val partnerStatus = ParticipantFocusStatus.safeParse(
            if (isHost) pair.guestFocusStatus else pair.hostFocusStatus
        )
        val partnerName = (if (isHost) pair.guestName else pair.hostName)
            .ifBlank { if (waiting) "Waiting for partner" else "Study partner" }
        val partnerPhoto = if (isHost) pair.guestPhotoUrl else pair.hostPhotoUrl
        val partnerEndsAt = if (isHost) pair.guestFocusEndsAtEpochMs else pair.hostFocusEndsAtEpochMs

        val waveFromPartnerAt = if (pair.lastWaveByUid.isNotBlank() && pair.lastWaveByUid != currentUid) {
            pair.lastWaveAtEpochMs
        } else 0L
        val waveFromPartnerName = if (waveFromPartnerAt > 0L) {
            pair.lastWaveByName.ifBlank { partnerName.substringBefore(' ') }
        } else ""
        val waveSentByMeAt = if (pair.lastWaveByUid == currentUid) pair.lastWaveAtEpochMs else 0L

        return DuoDayProgress(
            myMinutesToday = myRawMin,
            partnerMinutesToday = partnerRawMin,
            dailyGoalMinutes = goal,
            myGoalMet = myRawMin >= goal,
            partnerGoalMet = !waiting && partnerRawMin >= goal,
            bothGoalMet = !waiting && myRawMin >= goal && partnerRawMin >= goal,
            effectiveStreakDays = effectiveStreak,
            longestStreakDays = maxOf(pair.longestStreak.toInt(), effectiveStreak),
            myStatus = myStatus,
            partnerName = partnerName,
            partnerPhotoUrl = partnerPhoto,
            partnerStatus = if (waiting) ParticipantFocusStatus.READY else partnerStatus,
            partnerFocusEndsAtMs = partnerEndsAt,
            isWaitingForPartner = waiting,
            lastWaveFromPartnerAtMs = waveFromPartnerAt,
            lastWaveFromPartnerName = waveFromPartnerName,
            lastWaveSentByMeAtMs = waveSentByMeAt
        )
    }

    fun applyFocusContribution(
        pair: DuoPair,
        contributorUid: String,
        addedMinutes: Int,
        todayKey: String,
        yesterdayKey: String
    ): DuoContributionResult {
        val safeAdd = addedMinutes.coerceIn(1, 360).toLong()
        val goal = pair.dailyGoalMinutes.coerceIn(5L, 180L)
        val isHost = pair.hostUid == contributorUid

        val baseHost = if (pair.hostLastDateKey == todayKey) pair.hostTodayMinutes.coerceAtLeast(0L) else 0L
        val baseGuest = if (pair.guestLastDateKey == todayKey) pair.guestTodayMinutes.coerceAtLeast(0L) else 0L

        val newHost = if (isHost) (baseHost + safeAdd).coerceAtMost(1440L) else baseHost
        val newGuest = if (!isHost) (baseGuest + safeAdd).coerceAtMost(1440L) else baseGuest
        val newHostDate = if (isHost) todayKey else pair.hostLastDateKey
        val newGuestDate = if (!isHost) todayKey else pair.guestLastDateKey

        val alreadyMetToday = pair.lastBothMetDate == todayKey
        val activePair = pair.status == "ACTIVE" && pair.guestUid.isNotBlank()
        val priorEffective = when (pair.lastBothMetDate) {
            todayKey, yesterdayKey -> pair.streakDays.coerceAtLeast(0L)
            else -> 0L
        }

        val bothMetNow = activePair && newHost >= goal && newGuest >= goal
        val newStreak: Long
        val newLastBothDate: String
        val justCompleted: Boolean

        if (bothMetNow && !alreadyMetToday) {
            newStreak = priorEffective + 1L
            newLastBothDate = todayKey
            justCompleted = true
        } else {
            newStreak = priorEffective
            newLastBothDate = if (alreadyMetToday) todayKey else pair.lastBothMetDate
            justCompleted = false
        }

        return DuoContributionResult(
            newHostMinutes = newHost,
            newHostDateKey = newHostDate,
            newGuestMinutes = newGuest,
            newGuestDateKey = newGuestDate,
            newStreakDays = newStreak,
            newLongestStreak = maxOf(pair.longestStreak.coerceAtLeast(0L), newStreak),
            newLastBothMetDate = newLastBothDate,
            justCompletedDuoDay = justCompleted
        )
    }

    fun canSendWave(
        lastSentByMeAtMs: Long,
        nowMs: Long,
        cooldownMs: Long = WAVE_COOLDOWN_MS
    ): Boolean = lastSentByMeAtMs <= 0L || (nowMs - lastSentByMeAtMs) >= cooldownMs

    fun formatWaveAge(waveAtMs: Long, nowMs: Long): String {
        if (waveAtMs <= 0L) return ""
        val deltaSec = ((nowMs - waveAtMs).coerceAtLeast(0L) / 1000L)
        return when {
            deltaSec < 45L -> "just now"
            deltaSec < 3600L -> "${(deltaSec / 60L).coerceAtLeast(1L)}m ago"
            deltaSec < 86_400L -> "${deltaSec / 3600L}h ago"
            else -> "${deltaSec / 86_400L}d ago"
        }
    }
}
