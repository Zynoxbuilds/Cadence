package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.SessionStampStore
import com.example.data.StampAspectFormat
import com.example.domain.MilestoneAccent
import com.example.domain.QuietMilestone
import com.example.domain.RitualSoundCue
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalRitualSoundPlayer
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * Subtle post-session celebratory bottom sheet for Quiet Milestone Moments.
 * Features a live keepsake card preview, 9:16 / 1:1 export toggle, off-thread PNG share,
 * and an optional non-gated email feedback link.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuietMilestoneSheet(
    milestone: QuietMilestone,
    stampStore: SessionStampStore,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val playCue = LocalRitualSoundPlayer.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedFormat by remember(milestone.id) { mutableStateOf(StampAspectFormat.STORY_9_16) }
    var isSharing by remember(milestone.id) { mutableStateOf(false) }
    var revealed by remember(milestone.id) { mutableStateOf(reduced) }
    val dateLabel = remember { DateUtils.formatStampDate(DateUtils.todayKey()) }

    LaunchedEffect(milestone.id) {
        playCue(RitualSoundCue.MILESTONE_BLOOM)
        if (!reduced) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            revealed = true
        }
    }

    val cardScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.94f,
        animationSpec = if (reduced) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "milestone_card_scale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(320, easing = FastOutSlowInEasing),
        label = "milestone_card_alpha"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("quiet_milestone_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Subtle header
            Text(
                text = "A quiet milestone",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Live keepsake card preview
            MilestoneKeepsakePreviewCard(
                milestone = milestone,
                format = selectedFormat,
                dateLabel = dateLabel,
                reducedMotion = reduced,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                    }
            )

            // 9:16 Story vs 1:1 Square segmented toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    StampAspectFormat.STORY_9_16 to "Story 9:16",
                    StampAspectFormat.SQUARE_1_1 to "Square 1:1"
                ).forEach { (fmt, label) ->
                    val selected = selectedFormat == fmt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.surface
                                else Color.Transparent
                            )
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
                                shape = RoundedCornerShape(11.dp)
                            )
                            .clickable { selectedFormat = fmt }
                            .testTag("milestone_format_${fmt.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onBackground
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Primary share button
            Button(
                onClick = {
                    if (isSharing) return@Button
                    isSharing = true
                    scope.launch {
                        val file = renderQuietMilestoneKeepsake(
                            stampStore = stampStore,
                            milestone = milestone,
                            format = selectedFormat,
                            dateLabel = dateLabel
                        )
                        isSharing = false
                        if (file != null) {
                            shareQuietMilestoneFile(context, file, milestone, onStatusMessage)
                        } else {
                            onStatusMessage("Could not prepare keepsake image. Please try again.")
                        }
                    }
                },
                enabled = !isSharing,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("milestone_share_button")
            ) {
                if (isSharing) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Preparing keepsake…")
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Share keepsake")
                }
            }

            // Optional feedback & dismiss actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { openMilestoneFeedbackEmail(context, milestone, onStatusMessage) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("milestone_feedback_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MailOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Share feedback")
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("milestone_dismiss_button")
                ) {
                    Text(
                        text = "Keep going",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun MilestoneKeepsakePreviewCard(
    milestone: QuietMilestone,
    format: StampAspectFormat,
    dateLabel: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = when (milestone.accent) {
        MilestoneAccent.EMERALD -> Color(0xFF8ED4B0)
        MilestoneAccent.GOLD -> Color(0xFFE6C58B)
        MilestoneAccent.SLATE_BLUE -> Color(0xFF9DC5E0)
    }
    val glowAlpha = if (reducedMotion) 0.22f else {
        val transition = rememberInfiniteTransition(label = "milestone_glow")
        val pulse by transition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "milestone_glow_alpha"
        )
        pulse
    }
    val isStory = format == StampAspectFormat.STORY_9_16
    val cardHeight = if (isStory) 336.dp else 284.dp

    Box(
        modifier = modifier
            .height(cardHeight)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0D1915),
                        Color(0xFF183228),
                        Color(0xFF0F1D1A)
                    )
                )
            )
            .border(
                width = 1.dp,
                color = Color(0xFFF5F2EA).copy(alpha = 0.14f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(20.dp)
    ) {
        // Subtle radial glow behind emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.42f)
            val maxR = size.minDimension * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top eyebrow pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = milestone.eyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.2.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = accent
                )
            }

            // Open Cadence ring crest around hero figure
            Box(
                modifier = Modifier.size(if (isStory) 128.dp else 112.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 4.5.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    drawCircle(
                        color = accent.copy(alpha = 0.16f),
                        radius = size.minDimension * 0.49f,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawArc(
                        color = accent,
                        startAngle = -50f,
                        sweepAngle = 295f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    val dotAngle = Math.toRadians(-72.0)
                    val r = diameter / 2f
                    val dx = size.width / 2f + (r * cos(dotAngle)).toFloat()
                    val dy = size.height / 2f + (r * sin(dotAngle)).toFloat()
                    drawCircle(
                        color = accent,
                        radius = 4.5.dp.toPx(),
                        center = Offset(dx, dy)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = milestone.heroValue,
                        style = ChronoNumberStyle.copy(
                            fontSize = if (isStory) 40.sp else 34.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = Color(0xFFF5F2EA)
                    )
                    Text(
                        text = milestone.heroUnit.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                        color = Color(0xFFE8EDE8).copy(alpha = 0.80f)
                    )
                }
            }

            // Headline + calm reflection + date stamp
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = milestone.headline,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color(0xFFF5F2EA),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = milestone.reflection,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE8EDE8).copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$dateLabel · CADENCE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                    color = Color(0xFFCED9D2).copy(alpha = 0.65f)
                )
            }
        }
    }
}
