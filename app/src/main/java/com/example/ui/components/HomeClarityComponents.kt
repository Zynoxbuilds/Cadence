package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.DuoPair
import com.example.data.FocusRoom
import com.example.data.StudySchedule
import com.example.data.UiState
import com.example.domain.AmbientMixState
import com.example.domain.GardenSnapshot
import com.example.domain.HomeTimelySlot
import com.example.domain.WeeklyBriefing
import com.example.domain.WeeklyRecapArchive
import com.example.domain.WillpowerDipInsight
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion

/**
 * Quiet timely row surfaced automatically below Today's Balance only when relevant right now.
 */
@Composable
fun HomeTimelyRowItem(
    slot: HomeTimelySlot,
    activeRoom: FocusRoom?,
    nextSchedule: StudySchedule?,
    willpowerInsight: WillpowerDipInsight?,
    duoPair: DuoPair?,
    partnerName: String,
    recapArchive: WeeklyRecapArchive,
    onStartFocus: () -> Unit,
    onStartZeroRiskStarter: () -> Unit,
    onOpenRooms: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenWeeklyRecap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    when (slot) {
        HomeTimelySlot.ACTIVE_ROOM -> {
            val room = activeRoom ?: return
            CalmTimelyBanner(
                icon = Icons.Outlined.Group,
                accent = primary,
                eyebrow = "Live room",
                title = room.title,
                subtitle = "${room.memberCount} focusing quietly right now",
                actionLabel = "Join",
                onRowClick = onOpenRooms,
                onActionClick = onOpenRooms,
                testTag = "home_timely_room",
                modifier = modifier
            )
        }
        HomeTimelySlot.UP_NEXT_BLOCK -> {
            val sched = nextSchedule ?: return
            CalmTimelyBanner(
                icon = if (sched.disciplineMode == "STRICT") Icons.Outlined.Shield else Icons.Outlined.Schedule,
                accent = if (sched.disciplineMode == "STRICT") secondary else primary,
                eyebrow = "Up next · ${DateUtils.formatMinutesOfDay(sched.startMinutes.toInt())}",
                title = sched.title,
                subtitle = "${DateUtils.formatDuration(sched.durationMinutes.toInt())} · ${sched.subjectName.ifBlank { "Focus" }}",
                actionLabel = "Start",
                onRowClick = onOpenPlanner,
                onActionClick = onStartFocus,
                testTag = "home_timely_up_next",
                modifier = modifier
            )
        }
        HomeTimelySlot.WILLPOWER_DIP -> {
            val insight = willpowerInsight ?: return
            CalmTimelyBanner(
                icon = Icons.Outlined.NightlightRound,
                accent = tertiary,
                eyebrow = "Energy dip · ${insight.windowLabel}",
                title = "Gentle 5m starter ready",
                subtitle = "Low-pressure mode to keep momentum",
                actionLabel = "Start",
                onRowClick = onStartZeroRiskStarter,
                onActionClick = onStartZeroRiskStarter,
                testTag = "home_timely_dip",
                modifier = modifier
            )
        }
        HomeTimelySlot.LIVE_DUO_PARTNER -> {
            val pair = duoPair ?: return
            CalmTimelyBanner(
                icon = Icons.Outlined.LocalFireDepartment,
                accent = primary,
                eyebrow = "Duo live",
                title = "$partnerName is focusing now",
                subtitle = "${pair.streakDays}d shared streak",
                actionLabel = "Open",
                onRowClick = onOpenRooms,
                onActionClick = onOpenRooms,
                testTag = "home_timely_duo",
                modifier = modifier
            )
        }
        HomeTimelySlot.FRESH_RECAP -> {
            val snap = recapArchive.snapshots.firstOrNull { !it.isCurrentWeek && it.hasActivity }
                ?: recapArchive.currentSnapshot
            CalmTimelyBanner(
                icon = Icons.Outlined.Spa,
                accent = primary,
                eyebrow = "Weekly story ready",
                title = snap.archetype.title,
                subtitle = "${DateUtils.formatDuration(snap.totalMinutes)} · ${snap.shortWeekLabel}",
                actionLabel = "View",
                onRowClick = onOpenWeeklyRecap,
                onActionClick = onOpenWeeklyRecap,
                testTag = "home_timely_recap",
                modifier = modifier
            )
        }
    }
}

@Composable
private fun CalmTimelyBanner(
    icon: ImageVector,
    accent: Color,
    eyebrow: String,
    title: String,
    subtitle: String,
    actionLabel: String,
    onRowClick: () -> Unit,
    onActionClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onRowClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.11f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
        }
    }
}

/**
 * Uniform-height horizontal quick-glance shelf placing secondary live companions
 * (Garden, Soundscapes with live play/pause, Weekly Recap, and Duo Streak) within one swipe.
 */
@Composable
fun HomeGlanceShelf(
    gardenSnapshot: GardenSnapshot,
    ambientMix: AmbientMixState,
    audioPlaying: Boolean,
    recapArchive: WeeklyRecapArchive,
    duoPair: DuoPair?,
    onOpenGarden: () -> Unit,
    onToggleSoundscapePlay: () -> Unit,
    onOpenSoundscapeMixer: () -> Unit,
    onOpenWeeklyRecap: () -> Unit,
    onOpenRooms: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(
            title = "At a glance",
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Soundscapes tile with direct inline Play/Pause toggle
            item(key = "glance_soundscape") {
                GlanceShelfTile(
                    icon = Icons.Outlined.GraphicEq,
                    accent = secondary,
                    eyebrow = "Soundscape",
                    headline = ambientMix.summaryLabel,
                    meta = if (audioPlaying) "Playing calmly" else "Tap to listen",
                    onClick = onOpenSoundscapeMixer,
                    testTag = "home_glance_soundscape",
                    trailingHeader = {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleSoundscapePlay()
                            },
                            modifier = Modifier.testTag("home_glance_soundscape_toggle")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (audioPlaying) secondary else secondary.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (audioPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = if (audioPlaying) "Pause soundscape" else "Play soundscape",
                                    tint = if (audioPlaying) MaterialTheme.colorScheme.onSecondary else secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                )
            }

            // Botanical Garden tile
            item(key = "glance_garden") {
                val specimen = gardenSnapshot.currentSpecimen
                GlanceShelfTile(
                    icon = Icons.Outlined.Eco,
                    accent = primary,
                    eyebrow = "Garden",
                    headline = specimen.species.displayName,
                    meta = "${specimen.growthTier.label} · ${gardenSnapshot.bloomCount} bloom${if (gardenSnapshot.bloomCount == 1) "" else "s"}",
                    onClick = onOpenGarden,
                    testTag = "home_botanical_garden_card"
                )
            }

            // Weekly Recap tile
            item(key = "glance_recap") {
                val snap = recapArchive.currentSnapshot
                GlanceShelfTile(
                    icon = Icons.Outlined.Spa,
                    accent = primary,
                    eyebrow = "Weekly recap",
                    headline = DateUtils.formatDuration(snap.totalMinutes),
                    meta = snap.archetype.title,
                    onClick = onOpenWeeklyRecap,
                    testTag = "home_weekly_recap_card"
                )
            }

            // Duo Streak tile
            item(key = "glance_duo") {
                val duoHeadline = if (duoPair != null) "${duoPair.streakDays}d streak" else "Pair up"
                val duoMeta = if (duoPair != null) "Shared focus pact" else "Silent study partner"
                GlanceShelfTile(
                    icon = Icons.Outlined.LocalFireDepartment,
                    accent = tertiary,
                    eyebrow = "Duo",
                    headline = duoHeadline,
                    meta = duoMeta,
                    onClick = onOpenRooms,
                    testTag = "home_glance_duo"
                )
            }
        }
    }
}

@Composable
private fun GlanceShelfTile(
    icon: ImageVector,
    accent: Color,
    eyebrow: String,
    headline: String,
    meta: String,
    onClick: () -> Unit,
    testTag: String,
    trailingHeader: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .width(176.dp)
            .height(126.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                .padding(start = 14.dp, end = if (trailingHeader != null) 4.dp else 14.dp, top = if (trailingHeader != null) 4.dp else 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.11f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (trailingHeader != null) trailingHeader()
            }
            Column(
                modifier = Modifier.padding(end = if (trailingHeader != null) 10.dp else 0.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Lighter, borderless 7-day weekly rhythm spark strip honoring system reduced motion.
 */
@Composable
fun HomeWeeklyRhythmStrip(
    weekKeys: List<String>,
    weekTotals: List<Pair<String, Int>>,
    todayKey: String,
    dailyGoal: Int,
    weekTotalMinutes: Int,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    var entered by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { if (!reduced) entered = true }
    val chartAnim by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(720, easing = FastOutSlowInEasing),
        label = "home_rhythm_bars"
    )
    val animatedTotal by animateFloatAsState(
        targetValue = if (entered) weekTotalMinutes.toFloat() else 0f,
        animationSpec = if (reduced) tween(0) else tween(620, easing = FastOutSlowInEasing),
        label = "home_rhythm_total"
    )
    val maxMin = (weekTotals.maxOfOrNull { it.second } ?: 1).coerceAtLeast(dailyGoal)
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(title = "This week · ${DateUtils.formatDuration(animatedTotal.toInt())}")
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            val count = weekTotals.size.coerceAtLeast(1)
            val colW = size.width / count
            val barW = (colW * 0.4f).coerceAtMost(24.dp.toPx())
            weekTotals.forEachIndexed { i, (key, mins) ->
                val ratio = (mins.toFloat() / maxMin.toFloat()).coerceIn(0.08f, 1f)
                val barH = (size.height * ratio * chartAnim).coerceAtLeast(3.dp.toPx())
                val x = i * colW + (colW - barW) / 2f
                drawRoundRect(
                    color = if (key == todayKey || mins > 0) primary else track,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            weekKeys.forEach { key ->
                Text(
                    text = DateUtils.dayShortLabel(key).take(1),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (key == todayKey) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (key == todayKey) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Quiet typography-led Explore directory giving 1-tap access to every deeper Cadence space
 * without crowding the primary Home feed with tall cards.
 */
@Composable
fun HomeExploreDirectory(
    briefingState: UiState<WeeklyBriefing>?,
    weekTotalMinutes: Int,
    activeRoom: FocusRoom?,
    stampsCount: Int,
    onOpenAi: () -> Unit,
    onGenerateBriefing: () -> Unit,
    onOpenRooms: () -> Unit,
    onOpenStampsArchive: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenShield: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Column(modifier = modifier.fillMaxWidth()) {
        SectionHeader(title = "Explore")

        // Kora AI Coach row with live shimmer / summary preview
        Column(modifier = Modifier.fillMaxWidth()) {
            EditorialRow(
                title = "Kora · Weekly Coach",
                subtitle = when (briefingState) {
                    is UiState.Success -> briefingState.data.headline
                    is UiState.Loading -> "Reflecting on your focus rhythm…"
                    is UiState.Error -> briefingState.message
                    null -> "${DateUtils.formatDuration(weekTotalMinutes)} focused this week"
                },
                leading = {
                    DirectoryLeadingIcon(Icons.Outlined.AutoAwesome, secondary)
                },
                trailing = {
                    TextButton(
                        onClick = {
                            if (briefingState is UiState.Success) onOpenAi() else onGenerateBriefing()
                        },
                        enabled = briefingState !is UiState.Loading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_kora_briefing_action")
                    ) {
                        Text(
                            text = if (briefingState is UiState.Success) "Open" else "Brief me",
                            style = MaterialTheme.typography.labelLarge,
                            color = primary
                        )
                    }
                },
                showDivider = briefingState !is UiState.Loading,
                onClick = onOpenAi,
                modifier = Modifier.testTag("home_kora_briefing_card")
            )
            if (briefingState is UiState.Loading) {
                HomeBriefingShimmer(modifier = Modifier.padding(bottom = 14.dp))
                EditorialRule()
            }
        }

        EditorialRow(
            title = "Study rooms & league",
            subtitle = if (activeRoom != null) {
                "${activeRoom.title} · ${activeRoom.memberCount} inside"
            } else {
                "Silent body-doubling & weekly standings"
            },
            leading = { DirectoryLeadingIcon(Icons.Outlined.Group, primary) },
            trailing = { ChevronTrailing() },
            onClick = onOpenRooms,
            modifier = Modifier.testTag("home_study_rooms_card")
        )

        EditorialRow(
            title = "Session stamps",
            subtitle = if (stampsCount > 0) {
                "$stampsCount saved milestone${if (stampsCount == 1) "" else "s"}"
            } else {
                "Collectable proofs after each session"
            },
            leading = { DirectoryLeadingIcon(Icons.Outlined.Style, primary) },
            trailing = { ChevronTrailing() },
            onClick = onOpenStampsArchive,
            modifier = Modifier.testTag("home_explore_stamps")
        )

        EditorialRow(
            title = "Calendar & schedule",
            subtitle = "Synced focus blocks & recurring plans",
            leading = { DirectoryLeadingIcon(Icons.Outlined.CalendarMonth, secondary) },
            trailing = { ChevronTrailing() },
            onClick = onOpenPlanner,
            modifier = Modifier.testTag("home_explore_planner")
        )

        EditorialRow(
            title = "Focus shield & limits",
            subtitle = "App guards, quotas & Auto-Shield",
            leading = { DirectoryLeadingIcon(Icons.Outlined.Shield, secondary) },
            trailing = { ChevronTrailing() },
            showDivider = false,
            onClick = onOpenShield,
            modifier = Modifier.testTag("home_explore_shield")
        )
    }
}

@Composable
private fun DirectoryLeadingIcon(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ChevronTrailing() {
    Icon(
        imageVector = Icons.Outlined.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp)
    )
}
