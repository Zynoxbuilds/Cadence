package com.example.domain

import com.example.data.FocusSession
import com.example.data.SessionStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class BotanicalSpecies(
    val displayName: String,
    val scientificName: String,
    val lore: String,
    val accentKey: String
) {
    EMERALD_FERN(
        displayName = "Emerald Fern",
        scientificName = "Nephrolepis calma",
        lore = "Unfurls frond by frond through patient study blocks and steady review.",
        accentKey = "MINT"
    ),
    BLUE_EUCALYPTUS(
        displayName = "Blue Eucalyptus",
        scientificName = "Eucalyptus focusia",
        lore = "Clear, aromatic leaves shaped by sustained craft and deep work sprints.",
        accentKey = "PERIWINKLE"
    ),
    GOLDEN_OLIVE(
        displayName = "Golden Olive",
        scientificName = "Olea serena",
        lore = "Warm sunlit branches rooted in quiet reading and long reflection.",
        accentKey = "AMBER"
    ),
    ROSE_CAMELLIA(
        displayName = "Garden Camellia",
        scientificName = "Camellia mitis",
        lore = "Soft layered petals nurtured by creative and personal habits.",
        accentKey = "ROSE"
    ),
    SKY_SAGE(
        displayName = "Conservatory Sage",
        scientificName = "Salvia lucens",
        lore = "Hardy silver-green sprigs that thrive on versatile curiosity.",
        accentKey = "SKY"
    );

    companion object {
        fun forSubject(subjectName: String): BotanicalSpecies {
            val normalized = subjectName.trim().lowercase(Locale.US)
            return when {
                normalized.isEmpty() ||
                    normalized.contains("study") ||
                    normalized.contains("math") ||
                    normalized.contains("science") ||
                    normalized.contains("bio") ||
                    normalized.contains("chem") ||
                    normalized.contains("exam") ||
                    normalized.contains("general") -> EMERALD_FERN
                normalized.contains("work") ||
                    normalized.contains("code") ||
                    normalized.contains("design") ||
                    normalized.contains("project") ||
                    normalized.contains("deep") -> BLUE_EUCALYPTUS
                normalized.contains("read") ||
                    normalized.contains("book") ||
                    normalized.contains("lit") ||
                    normalized.contains("write") ||
                    normalized.contains("essay") -> GOLDEN_OLIVE
                normalized.contains("art") ||
                    normalized.contains("music") ||
                    normalized.contains("journal") ||
                    normalized.contains("habit") -> ROSE_CAMELLIA
                else -> SKY_SAGE
            }
        }
    }
}

enum class SpecimenGrowthTier(
    val label: String,
    val minMinutes: Int,
    val nextMilestoneMinutes: Int?
) {
    SEED("Dormant Seed", 0, 15),
    SPROUT("Tender Sprout", 15, 60),
    FOLIAGE("Rooted Foliage", 60, 180),
    BLOOM("Full Bloom", 180, 360),
    CROWN("Conservatory Crown", 360, null);

    companion object {
        fun forMinutes(totalMinutes: Int): SpecimenGrowthTier =
            entries.lastOrNull { totalMinutes >= it.minMinutes } ?: SEED

        fun progressToNext(totalMinutes: Int): Float {
            val tier = forMinutes(totalMinutes)
            val next = tier.nextMilestoneMinutes ?: return 1f
            val span = (next - tier.minMinutes).coerceAtLeast(1)
            return ((totalMinutes - tier.minMinutes).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }

        fun minutesToNext(totalMinutes: Int): Int {
            val next = forMinutes(totalMinutes).nextMilestoneMinutes ?: return 0
            return (next - totalMinutes).coerceAtLeast(0)
        }
    }
}

data class WeeklySpecimen(
    val weekStartKey: String,
    val weekLabel: String,
    val dominantSubject: String,
    val species: BotanicalSpecies,
    val growthTier: SpecimenGrowthTier,
    val totalMinutes: Int,
    val sessionCount: Int,
    val zeroRiskCount: Int,
    val isCurrentWeek: Boolean
)

data class GardenSnapshot(
    val specimens: List<WeeklySpecimen>,
    val currentSpecimen: WeeklySpecimen,
    val totalWeeksGrown: Int,
    val bloomCount: Int,
    val isMistActive: Boolean,
    val mistStatusLabel: String,
    val mistMessage: String
)

/**
 * Pure Kotlin engine deriving the Interactive Botanical Garden from existing FocusSession history.
 * Zero extra Firestore schema or storage needed.
 */
object BotanicalGardenEngine {
    private const val DATE_PATTERN = "yyyy-MM-dd"

    fun buildGarden(
        sessions: List<FocusSession>,
        todayKey: String,
        maxShelfSpecimens: Int = 8
    ): GardenSnapshot {
        val completed = sessions.filter { it.status == SessionStatus.COMPLETED.name && it.dateKey.isNotBlank() }
        val currentWeekStart = weekStartKeyFor(todayKey)

        val byWeek = completed.groupBy { weekStartKeyFor(it.dateKey) }
        val allWeekStarts = (byWeek.keys + currentWeekStart).distinct().sortedDescending()

        val allSpecimens = allWeekStarts.map { weekStart ->
            val weekSessions = byWeek[weekStart].orEmpty()
            val totalMinutes = weekSessions.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) }
            val zeroRiskCount = weekSessions.count { WillpowerDipEngine.isZeroRiskSafeExit(it.note) }
            val dominantSubject = weekSessions
                .groupBy { it.subjectName.trim().ifBlank { "Study" } }
                .entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, List<FocusSession>>> { entry ->
                        entry.value.sumOf { it.actualMinutes.toInt().coerceAtLeast(0) }
                    }.thenBy { it.key.lowercase(Locale.US) }
                )
                .firstOrNull()
                ?.key ?: "Study"
            val species = BotanicalSpecies.forSubject(dominantSubject)
            val zeroRiskMinutes = weekSessions
                .filter { WillpowerDipEngine.isZeroRiskSafeExit(it.note) }
                .sumOf { it.actualMinutes.toInt().coerceAtLeast(0) }
            // Zero-Risk partial wins of 5+ minutes guarantee a tender sprout appears instead of a dormant seed.
            val baseTier = SpecimenGrowthTier.forMinutes(totalMinutes)
            val resolvedTier = if (zeroRiskMinutes >= 5 && baseTier == SpecimenGrowthTier.SEED) {
                SpecimenGrowthTier.SPROUT
            } else {
                baseTier
            }

            WeeklySpecimen(
                weekStartKey = weekStart,
                weekLabel = formatWeekLabel(weekStart, weekStart == currentWeekStart),
                dominantSubject = dominantSubject,
                species = species,
                growthTier = resolvedTier,
                totalMinutes = totalMinutes,
                sessionCount = weekSessions.size,
                zeroRiskCount = zeroRiskCount,
                isCurrentWeek = weekStart == currentWeekStart
            )
        }

        val currentSpecimen = allSpecimens.first { it.isCurrentWeek }
        val shelfSpecimens = allSpecimens.take(maxShelfSpecimens.coerceIn(1, 12))
        val bloomCount = allSpecimens.count {
            it.growthTier == SpecimenGrowthTier.BLOOM || it.growthTier == SpecimenGrowthTier.CROWN
        }
        val weeksWithFocus = allSpecimens.count { it.sessionCount > 0 }

        val meaningfulSessions = completed.filter {
            it.actualMinutes >= GamificationEngine.MIN_QUALIFYING_FOCUS_MINUTES ||
                (WillpowerDipEngine.isZeroRiskSafeExit(it.note) && it.actualMinutes >= 5)
        }
        val yesterdayKey = offsetDateKey(todayKey, -1)
        val focusedToday = meaningfulSessions.any { it.dateKey == todayKey }
        val focusedYesterday = meaningfulSessions.any { it.dateKey == yesterdayKey }
        val hasPriorHistory = meaningfulSessions.isNotEmpty()
        val isMistActive = hasPriorHistory && !focusedToday && !focusedYesterday

        val mistStatusLabel = when {
            focusedToday -> "Sunlit glass"
            isMistActive -> "Resting mist"
            !hasPriorHistory -> "Ready to plant"
            else -> "Morning dew"
        }
        val mistMessage = when {
            focusedToday -> "Clear sunlight across your shelves — today's focus is nourishing this week's specimen."
            isMistActive -> "A soft mist is keeping your plants rested. Any 10m+ focus or 5m Zero-Risk block lifts it."
            !hasPriorHistory -> "Complete your first 10-minute focus session to sprout your inaugural weekly specimen."
            else -> "Your plants stayed warm overnight. A 10m session keeps the sunlight flowing today."
        }

        return GardenSnapshot(
            specimens = shelfSpecimens,
            currentSpecimen = currentSpecimen,
            totalWeeksGrown = weeksWithFocus,
            bloomCount = bloomCount,
            isMistActive = isMistActive,
            mistStatusLabel = mistStatusLabel,
            mistMessage = mistMessage
        )
    }

    /** Returns the Monday yyyy-MM-dd key for any given yyyy-MM-dd dateKey. */
    fun weekStartKeyFor(dateKey: String): String {
        val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val parsed = runCatching { sdf.parse(dateKey) }.getOrNull() ?: return dateKey
        val cal = Calendar.getInstance(Locale.US).apply {
            firstDayOfWeek = Calendar.MONDAY
            time = parsed
            val dayOfWeek = get(Calendar.DAY_OF_WEEK)
            val diff = when (dayOfWeek) {
                Calendar.SUNDAY -> -6
                else -> Calendar.MONDAY - dayOfWeek
            }
            add(Calendar.DAY_OF_MONTH, diff)
        }
        return sdf.format(cal.time)
    }

    private fun offsetDateKey(dateKey: String, daysOffset: Int): String {
        val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val parsed = runCatching { sdf.parse(dateKey) }.getOrNull() ?: return dateKey
        val cal = Calendar.getInstance(Locale.US).apply {
            time = parsed
            add(Calendar.DAY_OF_MONTH, daysOffset)
        }
        return sdf.format(cal.time)
    }

    private fun formatWeekLabel(weekStartKey: String, isCurrent: Boolean): String {
        val parser = SimpleDateFormat(DATE_PATTERN, Locale.US)
        val parsed = runCatching { parser.parse(weekStartKey) }.getOrNull()
        val display = SimpleDateFormat("MMM d", Locale.US)
        val formatted = if (parsed != null) "Week of ${display.format(parsed)}" else weekStartKey
        return if (isCurrent) "This week · ${if (parsed != null) display.format(parsed) else ""}".trimEnd(' ', '·') else formatted
    }
}
