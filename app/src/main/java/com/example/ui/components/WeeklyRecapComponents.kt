package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.SessionStampStore
import com.example.data.StampAspectFormat
import com.example.domain.WeeklyRecapArchive
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

private const val RECAP_SLIDE_COUNT = 6

/**
 * Editorial Home feed card launching the full-screen Weekly Recap Wrapped deck.
 */
@Composable
fun HomeWeeklyRecapCard(
    archive: WeeklyRecapArchive,
    onOpenRecap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val current = archive.currentSnapshot
    val pastWeeksCount = (archive.snapshots.size - 1).coerceAtLeast(0)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenRecap)
            .testTag("home_weekly_recap_card"),
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF10221C), Color(0xFF1C3B30), Color(0xFF132522))
                    )
                )
                .border(1.dp, accentColorForSpecies(current.specimen.species).copy(alpha = 0.34f), RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            val accent = accentColorForSpecies(current.specimen.species)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.36f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (pastWeeksCount > 0) {
                            "WEEKLY WRAPPED · $pastWeeksCount PAST"
                        } else {
                            "WEEKLY WRAPPED"
                        },
                        style = ChronoNumberStyle.copy(fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                    Text(
                        text = "${DateUtils.formatDuration(current.totalMinutes)} · ${current.archetype.title}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplaySerifFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        color = WrappedIvory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${current.specimen.species.displayName} · ${current.weekRangeLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WrappedMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Open Weekly Recap",
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Quiet Growth-tab entry banner opening Weekly Recap Wrapped with past-week browsing.
 */
@Composable
fun ProgressHubRecapBanner(
    archive: WeeklyRecapArchive,
    onOpenRecap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val current = archive.currentSnapshot
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenRecap)
            .testTag("progress_hub_weekly_recap_button"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f), RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weekly Recap Wrapped",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${archive.snapshots.size} week${if (archive.snapshots.size == 1) "" else "s"} ready · ${current.archetype.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "Open →",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Full-screen swipeable Weekly Recap Wrapped story deck overlay with past-week selector,
 * tap-left/right navigation, safe drawing insets, and 9:16 / 1:1 PNG share & save.
 */
@Composable
fun WeeklyRecapOverlay(
    archive: WeeklyRecapArchive,
    stampStore: SessionStampStore,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current

    var selectedWeekKey by remember(archive.currentWeekKey) { mutableStateOf(archive.currentWeekKey) }
    val activeSnapshot = remember(archive, selectedWeekKey) { archive.snapshotFor(selectedWeekKey) }
    val accent = accentColorForSpecies(activeSnapshot.specimen.species)

    var selectedFormat by remember { mutableStateOf(StampAspectFormat.STORY_9_16) }
    var isExporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { RECAP_SLIDE_COUNT })

    LaunchedEffect(selectedWeekKey) {
        exportMessage = null
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0C1713), Color(0xFF162F26), Color(0xFF0E1B18))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("weekly_recap_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Segmented story progress bars
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(RECAP_SLIDE_COUNT) { idx ->
                    val targetFill = when {
                        idx < pagerState.currentPage -> 1f
                        idx == pagerState.currentPage -> 1f
                        else -> 0f
                    }
                    val fill by animateFloatAsState(
                        targetValue = targetFill,
                        animationSpec = if (reducedMotion) tween(0) else tween(260),
                        label = "recap_progress_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fill)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (idx == pagerState.currentPage) accent else WrappedIvory)
                        )
                    }
                }
            }

            // Header bar with past-week pill selector & close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    archive.snapshots.forEach { snap ->
                        val selected = snap.weekStartKey == activeSnapshot.weekStartKey
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                                .border(
                                    1.dp,
                                    if (selected) accent else Color.White.copy(alpha = 0.14f),
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    if (!selected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedWeekKey = snap.weekStartKey
                                    }
                                }
                                .padding(horizontal = 14.dp)
                                .testTag("recap_week_pill_${snap.weekStartKey}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = snap.shortWeekLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (selected) accent else WrappedSoftText,
                                maxLines = 1
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("weekly_recap_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close Weekly Recap",
                        tint = WrappedIvory,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Story deck pager (tap left 35% / right 65% on slides 0..4; slide 5 keeps buttons interactive)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(pagerState.currentPage) {
                        detectTapGestures { offset ->
                            if (pagerState.currentPage == RECAP_SLIDE_COUNT - 1) return@detectTapGestures
                            val tapFraction = if (size.width > 0) offset.x / size.width.toFloat() else 0.5f
                            scope.launch {
                                if (tapFraction < 0.35f && pagerState.currentPage > 0) {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                } else if (tapFraction >= 0.35f && pagerState.currentPage < RECAP_SLIDE_COUNT - 1) {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        }
                    }
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val isActive = pagerState.currentPage == page
                    when (page) {
                        0 -> RecapCoverSlide(snapshot = activeSnapshot, isActive = isActive)
                        1 -> RecapRhythmSlide(snapshot = activeSnapshot, isActive = isActive)
                        2 -> RecapSubjectsSlide(snapshot = activeSnapshot, isActive = isActive)
                        3 -> RecapWillpowerSlide(snapshot = activeSnapshot, isActive = isActive)
                        4 -> RecapSpecimenSlide(snapshot = activeSnapshot)
                        else -> RecapArchetypePosterSlide(
                            snapshot = activeSnapshot,
                            selectedFormat = selectedFormat,
                            onSelectFormat = { fmt ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedFormat = fmt
                                exportMessage = null
                            },
                            isExporting = isExporting,
                            exportMessage = exportMessage,
                            onShare = {
                                if (isExporting) return@RecapArchetypePosterSlide
                                isExporting = true
                                exportMessage = null
                                scope.launch {
                                    val file = renderWeeklyRecapPosterBitmap(stampStore, activeSnapshot, selectedFormat)
                                    isExporting = false
                                    if (file != null) {
                                        shareWeeklyRecapFile(context, file, activeSnapshot.weekRangeLabel)
                                    } else {
                                        exportMessage = "Could not prepare image right now."
                                    }
                                }
                            },
                            onSave = {
                                if (isExporting) return@RecapArchetypePosterSlide
                                isExporting = true
                                exportMessage = null
                                scope.launch {
                                    val file = renderWeeklyRecapPosterBitmap(stampStore, activeSnapshot, selectedFormat)
                                    val ok = if (file != null) {
                                        val cleanName = "Cadence_Recap_${activeSnapshot.weekStartKey}_${selectedFormat.shortLabel.replace(':', 'x')}.png"
                                        saveStampToGallery(context, file, cleanName)
                                    } else false
                                    isExporting = false
                                    if (ok) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        exportMessage = "Saved to Pictures/Cadence"
                                    } else {
                                        exportMessage = "Could not save image right now."
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Quiet bottom slide indicator caption
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / $RECAP_SLIDE_COUNT",
                    style = ChronoNumberStyle.copy(fontSize = 11.sp),
                    color = WrappedMutedText
                )
                if (pagerState.currentPage < RECAP_SLIDE_COUNT - 1) {
                    Text(
                        text = if (pagerState.currentPage == 0) "Tap right or swipe" else "Tap edges to navigate",
                        style = MaterialTheme.typography.labelSmall,
                        color = WrappedMutedText
                    )
                } else {
                    Text(
                        text = "${selectedFormat.shortLabel} export ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
        }
    }
}
