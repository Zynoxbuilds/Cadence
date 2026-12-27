package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.StampAspectFormat
import com.example.domain.BotanicalSpecies
import com.example.domain.SpecimenGrowthTier
import com.example.domain.WeeklyRecapSnapshot
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.abs

internal fun accentColorForSpecies(species: BotanicalSpecies): Color = when (species) {
    BotanicalSpecies.EMERALD_FERN -> Color(0xFF8FD4B2)
    BotanicalSpecies.BLUE_EUCALYPTUS -> Color(0xFF9AC4E0)
    BotanicalSpecies.GOLDEN_OLIVE -> Color(0xFFDFC48A)
    BotanicalSpecies.ROSE_CAMELLIA -> Color(0xFFE3A6B0)
    BotanicalSpecies.SKY_SAGE -> Color(0xFF9ED0CC)
}

internal val WrappedIvory = Color(0xFFF5F2EA)
internal val WrappedSoftText = Color(0xFFD5E0DA)
internal val WrappedMutedText = Color(0xFFA2B5AC)

@Composable
internal fun RecapCoverSlide(
    snapshot: WeeklyRecapSnapshot,
    isActive: Boolean
) {
    val accent = accentColorForSpecies(snapshot.specimen.species)
    val reducedMotion = LocalReducedMotion.current
    var entered by remember(snapshot.weekStartKey, isActive) { mutableStateOf(reducedMotion) }
    LaunchedEffect(snapshot.weekStartKey, isActive) { if (isActive) entered = true }
    val heroMinutes by animateFloatAsState(
        targetValue = if (entered) snapshot.totalMinutes.toFloat() else 0f,
        animationSpec = if (reducedMotion) tween(0) else tween(720, easing = FastOutSlowInEasing),
        label = "recap_cover_minutes"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (snapshot.isCurrentWeek) "WEEKLY WRAPPED · IN PROGRESS" else "WEEKLY WRAPPED · ARCHIVE",
                style = ChronoNumberStyle.copy(fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
                color = accent
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = snapshot.weekRangeLabel,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DisplaySerifFamily),
            color = WrappedSoftText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Text(
            text = DateUtils.formatDuration(heroMinutes.toInt()),
            style = ChronoNumberStyle.copy(fontSize = 58.sp, fontWeight = FontWeight.Bold),
            color = WrappedIvory,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (snapshot.hasActivity) {
                "${snapshot.sessionCount} focused session${if (snapshot.sessionCount == 1) "" else "s"} across ${snapshot.activeDays} day${if (snapshot.activeDays == 1) "" else "s"}"
            } else {
                "No completed sessions yet this week"
            },
            style = MaterialTheme.typography.bodyLarge,
            color = WrappedMutedText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(26.dp))
        val deltaLabel = when {
            snapshot.previousWeekMinutes > 0 && snapshot.deltaMinutes > 0 ->
                "+${DateUtils.formatDuration(snapshot.deltaMinutes)} vs last week"
            snapshot.previousWeekMinutes > 0 && snapshot.deltaMinutes < 0 ->
                "${DateUtils.formatDuration(abs(snapshot.deltaMinutes))} quieter than last week"
            snapshot.previousWeekMinutes > 0 ->
                "Matched last week's exact pace"
            snapshot.hasActivity ->
                "First calm week planted"
            else ->
                "Start a 5m Zero-Risk session to sprout"
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(text = deltaLabel, style = MaterialTheme.typography.labelLarge, color = WrappedIvory)
        }
        Spacer(Modifier.height(40.dp))
        Text(
            text = "Swipe or tap right to open your week →",
            style = MaterialTheme.typography.labelMedium,
            color = WrappedMutedText.copy(alpha = 0.85f)
        )
    }
}

@Composable
internal fun RecapRhythmSlide(
    snapshot: WeeklyRecapSnapshot,
    isActive: Boolean
) {
    val accent = accentColorForSpecies(snapshot.specimen.species)
    val reducedMotion = LocalReducedMotion.current
    var entered by remember(snapshot.weekStartKey, isActive) { mutableStateOf(reducedMotion) }
    LaunchedEffect(snapshot.weekStartKey, isActive) { if (isActive) entered = true }
    val barAnim by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else tween(800, easing = FastOutSlowInEasing),
        label = "recap_rhythm_bars"
    )
    val maxMins = (snapshot.dailyBars.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(15)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "DAILY RHYTHM",
            style = ChronoNumberStyle.copy(fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
            color = accent
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (snapshot.peakDay != null) {
                "${snapshot.peakDay.dayFullLabel} was your brightest day."
            } else {
                "Your weekly canvas is waiting."
            },
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = DisplaySerifFamily),
            color = WrappedIvory
        )
        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .padding(horizontal = 18.dp, vertical = 22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Canvas(modifier = Modifier.fillMaxWidth().height(152.dp)) {
                    val colW = size.width / 7f
                    val barW = (colW * 0.56f).coerceAtMost(28.dp.toPx())
                    snapshot.dailyBars.forEachIndexed { idx, bar ->
                        val ratio = if (bar.minutes > 0) (bar.minutes.toFloat() / maxMins.toFloat()).coerceIn(0.10f, 1f) else 0.06f
                        val delay = idx * 0.06f
                        val localT = ((barAnim - delay) / (1f - delay)).coerceIn(0f, 1f)
                        val barH = (size.height * ratio * localT).coerceAtLeast(4.dp.toPx())
                        val x = idx * colW + (colW - barW) / 2f
                        drawRoundRect(
                            color = when {
                                bar.isPeak -> accent
                                bar.minutes > 0 -> Color.White.copy(alpha = 0.65f)
                                else -> Color.White.copy(alpha = 0.18f)
                            },
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    snapshot.dailyBars.forEach { bar ->
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = bar.shortLabel,
                                style = ChronoNumberStyle.copy(
                                    fontSize = 12.sp,
                                    fontWeight = if (bar.isPeak) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (bar.isPeak) accent else WrappedMutedText
                            )
                            Text(
                                text = if (bar.minutes > 0) "${bar.minutes}m" else "·",
                                style = ChronoNumberStyle.copy(fontSize = 10.sp),
                                color = if (bar.isPeak) WrappedIvory else WrappedMutedText.copy(alpha = 0.7f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RecapMiniTile(
                icon = Icons.Outlined.Schedule,
                label = "Peak window",
                value = snapshot.dominantWindow?.label ?: "Balanced",
                subvalue = snapshot.dominantWindow?.hourHint ?: "Any hour",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            RecapMiniTile(
                icon = Icons.Outlined.LocalFireDepartment,
                label = "Consistency",
                value = "${snapshot.activeDays} of 7",
                subvalue = "Active days",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun RecapSubjectsSlide(
    snapshot: WeeklyRecapSnapshot,
    isActive: Boolean
) {
    val accent = accentColorForSpecies(snapshot.specimen.species)
    val reducedMotion = LocalReducedMotion.current
    var entered by remember(snapshot.weekStartKey, isActive) { mutableStateOf(reducedMotion) }
    LaunchedEffect(snapshot.weekStartKey, isActive) { if (isActive) entered = true }
    val fillAnim by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reducedMotion) tween(0) else tween(700, easing = FastOutSlowInEasing),
        label = "recap_subject_bars"
    )
    val topSubjects = snapshot.subjectBreakdown.take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "TOP SUBJECTS",
            style = ChronoNumberStyle.copy(fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
            color = accent
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (topSubjects.isNotEmpty()) {
                "${topSubjects.first().subjectName} led your attention."
            } else {
                "Choose a subject to plant this week."
            },
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = DisplaySerifFamily),
            color = WrappedIvory
        )
        Spacer(Modifier.height(24.dp))

        if (topSubjects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Once you finish a session, your subject split and average block length will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WrappedMutedText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                topSubjects.forEachIndexed { idx, stat ->
                    val pct = (stat.share * 100f).toInt().coerceIn(1, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stat.subjectName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = WrappedIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${DateUtils.formatDuration(stat.minutes)} · $pct%",
                                style = ChronoNumberStyle.copy(fontSize = 12.sp),
                                color = if (idx == 0) accent else WrappedSoftText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((stat.share * fillAnim).coerceIn(0.03f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (idx == 0) accent else Color.White.copy(alpha = 0.62f))
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RecapMiniTile(
                icon = Icons.Outlined.Schedule,
                label = "Avg block",
                value = if (snapshot.averageSessionMinutes > 0) "${snapshot.averageSessionMinutes}m" else "—",
                subvalue = "Per session",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
            RecapMiniTile(
                icon = Icons.Outlined.Eco,
                label = "Zero-Risk",
                value = "${snapshot.zeroRiskCount}",
                subvalue = "Gentle sprouts",
                accent = accent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun RecapWillpowerSlide(
    snapshot: WeeklyRecapSnapshot,
    isActive: Boolean
) {
    val accent = accentColorForSpecies(snapshot.specimen.species)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "STEADINESS & WILLPOWER",
            style = ChronoNumberStyle.copy(fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
            color = accent
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = when {
                snapshot.urgesResisted >= 4 -> "You kept choosing calm over distraction."
                snapshot.urgesResisted > 0 -> "Every paused urge protected your attention."
                snapshot.hasActivity -> "Quiet consistency builds real strength."
                else -> "Rest is part of the rhythm too."
            },
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = DisplaySerifFamily),
            color = WrappedIvory
        )
        Spacer(Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            RecapLargeStatBand(
                icon = Icons.Outlined.Shield,
                value = "${snapshot.urgesResisted}",
                label = "Urges paused & distractions shielded",
                accent = accent
            )
            RecapLargeStatBand(
                icon = Icons.Outlined.AutoAwesome,
                value = "+${snapshot.estimatedXp} XP",
                label = "Healthy weekly XP earned (daily-capped)",
                accent = accent
            )
            RecapLargeStatBand(
                icon = Icons.Outlined.LocalFireDepartment,
                value = "${snapshot.streakSnapshotDays} days",
                label = "Current focus streak standing",
                accent = accent
            )
        }
    }
}

@Composable
internal fun RecapSpecimenSlide(
    snapshot: WeeklyRecapSnapshot
) {
    val accent = accentColorForSpecies(snapshot.specimen.species)
    val specimen = snapshot.specimen

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "WEEKLY SPECIMEN",
            style = ChronoNumberStyle.copy(fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
            color = accent
        )
        Spacer(Modifier.height(20.dp))

        Box(
            modifier = Modifier
                .size(214.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center
        ) {
            SpecimenPortraitCanvas(
                specimen = specimen,
                modifier = Modifier.size(192.dp)
            )
        }

        Spacer(Modifier.height(22.dp))
        Text(
            text = specimen.species.displayName,
            style = MaterialTheme.typography.displaySmall.copy(fontFamily = DisplaySerifFamily),
            color = WrappedIvory,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = specimen.species.scientificName,
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = accent
        )
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = "${specimen.growthTier.label} · ${specimen.dominantSubject}",
                style = MaterialTheme.typography.labelMedium,
                color = WrappedIvory
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = specimen.species.lore,
            style = MaterialTheme.typography.bodyMedium,
            color = WrappedMutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        if (specimen.zeroRiskCount > 0 && specimen.growthTier == SpecimenGrowthTier.SPROUT) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Sprouted with care from your Zero-Risk win.",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun RecapArchetypePosterSlide(
    snapshot: WeeklyRecapSnapshot,
    selectedFormat: StampAspectFormat,
    onSelectFormat: (StampAspectFormat) -> Unit,
    isExporting: Boolean,
    exportMessage: String?,
    onShare: () -> Unit,
    onSave: () -> Unit
) {
    val accent = accentColorForSpecies(snapshot.specimen.species)
    val isStory = selectedFormat == StampAspectFormat.STORY_9_16

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = snapshot.archetype.eyebrow,
            style = ChronoNumberStyle.copy(fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold),
            color = accent
        )
        Text(
            text = snapshot.archetype.title,
            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplaySerifFamily),
            color = WrappedIvory,
            textAlign = TextAlign.Center
        )

        // Live poster preview reflecting 9:16 vs 1:1 format
        Box(
            modifier = Modifier
                .fillMaxWidth(if (isStory) 0.64f else 0.84f)
                .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                .aspectRatio(if (isStory) 9f / 16f else 1f)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0E1A16), Color(0xFF19352B), Color(0xFF101D1B))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(22.dp))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cadence",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = DisplaySerifFamily),
                        color = WrappedIvory
                    )
                    Text(
                        text = snapshot.weekRangeLabel,
                        style = ChronoNumberStyle.copy(fontSize = 9.sp),
                        color = accent
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SpecimenPortraitCanvas(
                        specimen = snapshot.specimen,
                        modifier = Modifier.size(if (isStory) 76.dp else 64.dp)
                    )
                    Text(
                        text = DateUtils.formatDuration(snapshot.totalMinutes),
                        style = ChronoNumberStyle.copy(
                            fontSize = if (isStory) 28.sp else 24.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = WrappedIvory
                    )
                    Text(
                        text = snapshot.archetype.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = DisplaySerifFamily),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isStory) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = snapshot.archetype.summary,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = WrappedSoftText,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PosterMicroStat("${snapshot.sessionCount}", "SESSIONS")
                    PosterMicroStat("${snapshot.activeDays}/7", "DAYS")
                    PosterMicroStat("${snapshot.urgesResisted}", "URGES")
                    PosterMicroStat("${snapshot.streakSnapshotDays}d", "STREAK")
                }
            }
        }

        // Format switcher: 9:16 Story / 1:1 Square
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StampAspectFormat.entries.forEach { format ->
                val selected = selectedFormat == format
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selected) accent else Color.White.copy(alpha = 0.09f))
                        .border(
                            1.dp,
                            if (selected) accent else Color.White.copy(alpha = 0.18f),
                            RoundedCornerShape(999.dp)
                        )
                        .clickable { onSelectFormat(format) }
                        .padding(horizontal = 18.dp)
                        .testTag("recap_format_${format.shortLabel.replace(':', 'x')}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (format == StampAspectFormat.STORY_9_16) "Story 9:16" else "Square 1:1",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) Color(0xFF0E1A16) else WrappedIvory
                    )
                }
            }
        }

        // Share & Save action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onShare,
                enabled = !isExporting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color(0xFF0E1A16)
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("recap_share_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF0E1A16))
                } else {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text("Share")
            }
            OutlinedButton(
                onClick = onSave,
                enabled = !isExporting,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WrappedIvory),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("recap_save_button")
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save")
            }
        }

        if (!exportMessage.isNullOrBlank()) {
            Text(
                text = exportMessage,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = "Next week: ${snapshot.archetype.nextWeekNudge}",
            style = MaterialTheme.typography.bodySmall,
            color = WrappedMutedText,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 10.dp)
        )
    }
}

@Composable
private fun RecapMiniTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    subvalue: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = WrappedMutedText)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = WrappedIvory,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(text = subvalue, style = MaterialTheme.typography.labelSmall, color = WrappedMutedText.copy(alpha = 0.8f))
    }
}

@Composable
private fun RecapLargeStatBand(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                style = ChronoNumberStyle.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                color = WrappedIvory
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = WrappedSoftText
            )
        }
    }
}

@Composable
private fun PosterMicroStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = ChronoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = WrappedIvory
        )
        Text(
            text = label,
            style = ChronoNumberStyle.copy(fontSize = 7.sp),
            color = WrappedMutedText
        )
    }
}
