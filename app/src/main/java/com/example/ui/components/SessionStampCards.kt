package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.SessionStampRecord
import com.example.data.StampAspectFormat
import com.example.data.StampTemplateStyle
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

/**
 * Interactive Session Stamp studio featuring a swipeable HorizontalPager of the 3 card styles,
 * 9:16 Story vs 1:1 Square toggle, and optional caption editor.
 */
@Composable
fun StampStudioPager(
    record: SessionStampRecord,
    selectedStyle: StampTemplateStyle,
    selectedFormat: StampAspectFormat,
    onSelectStyle: (StampTemplateStyle) -> Unit,
    onSelectFormat: (StampAspectFormat) -> Unit,
    caption: String,
    onCaptionChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val styles = remember { StampTemplateStyle.entries }
    val initialPage = remember(selectedStyle) { styles.indexOf(selectedStyle).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { styles.size })
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current

    val photoBitmap = remember(record.photoPath) {
        record.photoPath?.let { path ->
            decodeOrientedStampBitmap(path, maxDimPx = 1080)?.asImageBitmap()
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        val style = styles[pagerState.currentPage]
        if (style != selectedStyle) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectStyle(style)
        }
    }

    LaunchedEffect(selectedStyle) {
        val target = styles.indexOf(selectedStyle).coerceAtLeast(0)
        if (pagerState.currentPage != target) {
            if (reduced) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Aspect ratio segmented switcher (9:16 Story vs 1:1 Square)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StampAspectFormat.entries.forEach { fmt ->
                val active = fmt == selectedFormat
                val container by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                    animationSpec = tween(if (reduced) 0 else 180),
                    label = "aspectChip"
                )
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFormat(fmt)
                    },
                    shape = RoundedCornerShape(20.dp),
                    color = container,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("stamp_format_${fmt.shortLabel.replace(':', 'x')}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (fmt == StampAspectFormat.STORY_9_16) {
                                Icons.Outlined.StayCurrentPortrait
                            } else {
                                Icons.Outlined.CropSquare
                            },
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = fmt.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Swipeable live preview pager
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = if (selectedFormat == StampAspectFormat.STORY_9_16) 44.dp else 18.dp),
            pageSpacing = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stamp_style_pager")
        ) { page ->
            val style = styles[page]
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                SessionStampPreviewCard(
                    record = record.copy(description = caption),
                    style = style,
                    format = selectedFormat,
                    photoBitmap = photoBitmap,
                    modifier = Modifier
                        .widthIn(max = if (selectedFormat == StampAspectFormat.STORY_9_16) 272.dp else 330.dp)
                        .fillMaxWidth()
                )
            }
        }

        // Style selector chips & pagination dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            styles.forEachIndexed { idx, style ->
                val active = idx == pagerState.currentPage
                Surface(
                    onClick = {
                        scope.launch {
                            if (reduced) pagerState.scrollToPage(idx)
                            else pagerState.animateScrollToPage(idx)
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("stamp_style_chip_${style.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (active) 8.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (idx < styles.lastIndex) Spacer(Modifier.width(4.dp))
            }
        }

        // Optional inline caption editor
        OutlinedTextField(
            value = caption,
            onValueChange = { if (it.length <= 90) onCaptionChange(it) },
            label = { Text("Caption (optional)") },
            placeholder = { Text("e.g. Quiet chapter before sunrise") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stamp_caption_input")
        )
    }
}

/** Crisp Compose preview matching the high-res PNG templates across 9:16 and 1:1. */
@Composable
fun SessionStampPreviewCard(
    record: SessionStampRecord,
    style: StampTemplateStyle,
    format: StampAspectFormat,
    photoBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val isStory = format == StampAspectFormat.STORY_9_16
    Box(
        modifier = modifier
            .aspectRatio(format.aspectRatio)
            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.14f))
            .clip(RoundedCornerShape(16.dp))
    ) {
        when (style) {
            StampTemplateStyle.GLASS_OVERLAY -> GlassOverlayPreview(record, isStory, photoBitmap)
            StampTemplateStyle.MINIMAL_EDITORIAL -> MinimalEditorialPreview(record, isStory, photoBitmap)
            StampTemplateStyle.BOTANICAL_FILM -> BotanicalFilmPreview(record, isStory, photoBitmap)
        }
    }
}

@Composable
private fun GlassOverlayPreview(
    record: SessionStampRecord,
    isStory: Boolean,
    photoBitmap: ImageBitmap?
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (photoBitmap != null) {
            Image(
                bitmap = photoBitmap,
                contentDescription = "Session stamp photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x900B100F),
                            0.28f to Color.Transparent,
                            0.55f to Color(0x550A0F0D),
                            1f to Color(0xD80A0F0D)
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0D1C17), Color(0xFF1B3F31), Color(0xFF12241E))
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width * 0.5f, size.height * 0.36f)
                    drawCircle(
                        color = Color(0x28D2ECE0),
                        radius = size.width * 0.34f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0x22D2ECE0),
                        radius = size.width * 0.24f,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (isStory) 22.dp else 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cadence",
                fontFamily = DisplaySerifFamily,
                fontSize = if (isStory) 16.sp else 15.sp,
                color = Color(0xFFF3F6F3)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x4A111916))
                    .border(0.75.dp, Color(0x52FFFFFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = record.stampCode,
                    style = ChronoNumberStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFFE3EFE8),
                    maxLines = 1
                )
            }
        }

        // Bottom frosted glass metric card
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (isStory) 18.dp else 14.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (photoBitmap != null) Color(0x90101815) else Color(0x70101815))
                .border(0.75.dp, Color(0x52E0EFE7), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = if (isStory) 16.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (isStory) 8.dp else 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.activityCategory.uppercase(),
                    style = ChronoNumberStyle.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                    color = Color(0xFF8ED0B0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = DateUtils.formatTimestampTime(record.completedAtEpochMs),
                    style = ChronoNumberStyle.copy(fontSize = 8.sp),
                    color = Color(0xBFE5EDE8)
                )
            }

            Text(
                text = DateUtils.formatDuration(record.durationMinutes),
                style = ChronoNumberStyle.copy(
                    fontSize = if (isStory) 34.sp else 28.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFF7FAF7)
            )
            Text(
                text = "Deep focus completed",
                fontFamily = DisplaySerifFamily,
                fontStyle = FontStyle.Italic,
                fontSize = if (isStory) 10.sp else 9.sp,
                color = Color(0xB8DCE8E1)
            )

            if (record.description.isNotBlank()) {
                Text(
                    text = record.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp, lineHeight = 12.sp),
                    color = Color(0xE6F0F4F1),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(Modifier.fillMaxWidth().height(0.75.dp).background(Color(0x42E1F0E8)))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassMetric("${record.streakDays.coerceAtLeast(0)}d", "STREAK")
                GlassMetric("+${record.xpEarned.coerceAtLeast(0)}", "XP")
                GlassMetric("${record.urgesResisted.coerceAtLeast(0)}", "URGES")
            }
        }
    }
}

@Composable
private fun GlassMetric(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = ChronoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold),
            color = Color(0xFFF5F9F6)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp, letterSpacing = 0.5.sp),
            color = Color(0xB0D4E2DA)
        )
    }
}

@Composable
private fun MinimalEditorialPreview(
    record: SessionStampRecord,
    isStory: Boolean,
    photoBitmap: ImageBitmap?
) {
    val paperBg = Color(0xFFF4EFE4)
    val plateBg = Color(0xFFEAE3D3)
    val ink = Color(0xFF1A1D19)
    val muted = Color(0xFF65635B)
    val forest = Color(0xFF2D5A44)
    val rule = Color(0xFFD0C8B8)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBg)
            .padding(if (isStory) 12.dp else 10.dp)
            .border(0.8.dp, rule, RoundedCornerShape(6.dp))
            .padding(if (isStory) 14.dp else 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(if (isStory) 10.dp else 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cadence",
                        fontFamily = DisplaySerifFamily,
                        fontSize = if (isStory) 17.sp else 15.sp,
                        color = ink
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = record.stampCode,
                            style = ChronoNumberStyle.copy(fontSize = 7.5.sp, fontWeight = FontWeight.Bold),
                            color = forest
                        )
                        Text(
                            text = "SESSION STAMP",
                            style = ChronoNumberStyle.copy(fontSize = 5.5.sp, letterSpacing = 0.6.sp),
                            color = muted
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(0.8.dp).background(rule))

                if (photoBitmap != null) {
                    Image(
                        bitmap = photoBitmap,
                        contentDescription = "Session photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (isStory) 0.92f else 1.85f)
                            .clip(RoundedCornerShape(4.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (isStory) 0.92f else 1.9f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(plateBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = minOf(size.width, size.height) * 0.36f
                            drawCircle(
                                color = Color(0x222D5A44),
                                radius = r,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateUtils.formatDuration(record.durationMinutes),
                                style = ChronoNumberStyle.copy(
                                    fontSize = if (isStory) 30.sp else 26.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = forest
                            )
                            Text(
                                text = "DEEP FOCUS",
                                style = ChronoNumberStyle.copy(fontSize = 6.5.sp, letterSpacing = 1.sp),
                                color = muted
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = record.activityCategory,
                        fontFamily = DisplaySerifFamily,
                        fontSize = if (isStory) 19.sp else 16.sp,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (photoBitmap != null) {
                        Text(
                            text = DateUtils.formatDuration(record.durationMinutes),
                            style = ChronoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = forest
                        )
                    }
                }
                if (record.description.isNotBlank()) {
                    Text(
                        text = record.description,
                        fontFamily = DisplaySerifFamily,
                        fontStyle = FontStyle.Italic,
                        fontSize = if (isStory) 10.sp else 9.sp,
                        lineHeight = 13.sp,
                        color = muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(if (isStory) 8.dp else 6.dp)) {
                Box(Modifier.fillMaxWidth().height(0.8.dp).background(rule))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EditorialMetric("DURATION", DateUtils.formatDuration(record.durationMinutes), forest, muted)
                    EditorialMetric("STREAK", "${record.streakDays.coerceAtLeast(0)}d", ink, muted)
                    EditorialMetric("XP", "+${record.xpEarned.coerceAtLeast(0)}", ink, muted)
                    EditorialMetric("URGES", "${record.urgesResisted.coerceAtLeast(0)}", ink, muted)
                }
                Box(Modifier.fillMaxWidth().height(0.8.dp).background(rule))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = DateUtils.formatStampDate(record.dateKey),
                        style = ChronoNumberStyle.copy(fontSize = 7.sp),
                        color = muted
                    )
                    Text(
                        text = DateUtils.formatTimestampTime(record.completedAtEpochMs),
                        style = ChronoNumberStyle.copy(fontSize = 7.sp),
                        color = muted
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorialMetric(label: String, value: String, valueColor: Color, labelColor: Color) {
    Column {
        Text(
            text = label,
            style = ChronoNumberStyle.copy(fontSize = 5.8.sp, letterSpacing = 0.4.sp),
            color = labelColor
        )
        Text(
            text = value,
            style = ChronoNumberStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
            color = valueColor
        )
    }
}

@Composable
private fun BotanicalFilmPreview(
    record: SessionStampRecord,
    isStory: Boolean,
    photoBitmap: ImageBitmap?
) {
    val outerSage = Color(0xFFE3E8E1)
    val filmPaper = Color(0xFFFAF8F2)
    val ink = Color(0xFF1B211C)
    val muted = Color(0xFF636B64)
    val forest = Color(0xFF2D6A52)
    val badgeBg = Color(0xFFEAF1EC)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(outerSage)
            .padding(horizontal = if (isStory) 16.dp else 20.dp, vertical = if (isStory) 26.dp else 14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .shadow(4.dp, RoundedCornerShape(8.dp), ambientColor = Color.Black.copy(alpha = 0.12f))
                .clip(RoundedCornerShape(8.dp))
                .background(filmPaper)
                .border(0.75.dp, Color(0xFFD8DDD6), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
            ) {
                if (photoBitmap != null) {
                    Image(
                        bitmap = photoBitmap,
                        contentDescription = "Session film photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xB8111916))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = DateUtils.formatDuration(record.durationMinutes),
                            style = ChronoNumberStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                            color = Color(0xFFF5F9F6)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF234739), Color(0xFF13261F))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = Color(0x2CB2DCC6),
                                radius = minOf(size.width, size.height) * 0.34f,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = DateUtils.formatDuration(record.durationMinutes),
                                style = ChronoNumberStyle.copy(
                                    fontSize = if (isStory) 28.sp else 24.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color(0xFFF2F7F4)
                            )
                            Text(
                                text = "QUIET FOCUS",
                                style = ChronoNumberStyle.copy(fontSize = 6.5.sp, letterSpacing = 1.sp),
                                color = Color(0xFF9CCBB5)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(if (isStory) 10.dp else 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.activityCategory,
                    fontFamily = DisplaySerifFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = if (isStory) 16.sp else 14.sp,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Cadence",
                    fontFamily = DisplaySerifFamily,
                    fontSize = 9.5.sp,
                    color = forest
                )
            }

            if (record.description.isNotBlank()) {
                Text(
                    text = record.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 8.sp, lineHeight = 11.sp),
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilmPill("${record.streakDays.coerceAtLeast(0)}d streak", badgeBg, forest)
                FilmPill("+${record.xpEarned.coerceAtLeast(0)} XP", badgeBg, forest)
                FilmPill("${record.urgesResisted.coerceAtLeast(0)} urged", badgeBg, forest)
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${DateUtils.formatStampDate(record.dateKey)} · ${DateUtils.formatTimestampTime(record.completedAtEpochMs)}",
                    style = ChronoNumberStyle.copy(fontSize = 6.2.sp),
                    color = muted
                )
                Text(
                    text = record.stampCode,
                    style = ChronoNumberStyle.copy(fontSize = 6.2.sp),
                    color = muted
                )
            }
        }
    }
}

@Composable
private fun FilmPill(text: String, bg: Color, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = ChronoNumberStyle.copy(fontSize = 6.5.sp, fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1
        )
    }
}

/** Compact visual thumbnail tile used in the customizable Stamp Archive grid. */
@Composable
fun StampArchiveGridTile(
    record: SessionStampRecord,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = remember(record.templateStyle) { StampTemplateStyle.safeParse(record.templateStyle) }
    val thumbBitmap = remember(record.photoPath) {
        record.photoPath?.let { path ->
            decodeOrientedStampBitmap(path, maxDimPx = 420)?.asImageBitmap()
        }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("stamp_archive_tile_${record.stampCode}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                SessionStampPreviewCard(
                    record = record,
                    style = style,
                    format = StampAspectFormat.SQUARE_1_1,
                    photoBitmap = thumbBitmap,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = record.activityCategory,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateUtils.formatDuration(record.durationMinutes),
                        style = ChronoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = DateUtils.formatStampDate(record.dateKey),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
