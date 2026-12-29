package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.domain.BotanicalStage
import com.example.domain.GamificationEngine
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.viewmodel.CompletionFeedback
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class PollenMote(
    val angleRad: Float,
    val startDistFraction: Float,
    val driftFraction: Float,
    val radiusDp: Float,
    val isGold: Boolean
)

/**
 * Choreographed botanical awakening card displayed right after completing a focus session.
 * Shows the dormant seed/plant springing to life, animated daily study goal ring sweep,
 * and XP / level progression bar.
 */
@Composable
fun BotanicalAwakeningCelebration(
    feedback: CompletionFeedback,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current

    var displayStage by remember(feedback.stampCode) {
        mutableStateOf(if (reduced) feedback.stageAfter else feedback.stageBefore)
    }
    var animationStarted by remember(feedback.stampCode) { mutableStateOf(reduced) }
    val bloomProgress = remember(feedback.stampCode) { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(feedback.stampCode) {
        if (!reduced) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            animationStarted = true
            if (feedback.stageEvolved) {
                delay(420L)
                displayStage = feedback.stageAfter
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else {
                displayStage = feedback.stageAfter
            }
            bloomProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1100, easing = FastOutSlowInEasing)
            )
        }
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (animationStarted) 1f else 0.78f,
        animationSpec = if (reduced) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "plant_pop"
    )

    val goalBefore = (feedback.todayMinutesBefore.toFloat() / feedback.dailyGoalMinutes.coerceAtLeast(15)).coerceIn(0f, 1f)
    val goalAfter = (feedback.todayMinutesAfter.toFloat() / feedback.dailyGoalMinutes.coerceAtLeast(15)).coerceIn(0f, 1f)
    val animatedGoalSweep by animateFloatAsState(
        targetValue = if (animationStarted) goalAfter else goalBefore,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 1050, delayMillis = 220, easing = FastOutSlowInEasing),
        label = "goal_ring_sweep"
    )

    val xpBeforeFrac = GamificationEngine.xpProgressFraction(feedback.xpTotalBefore)
    val xpAfterFrac = GamificationEngine.xpProgressFraction(feedback.xpTotalAfter)
    val xpBarTarget = if (feedback.leveledUp) 1f else xpAfterFrac
    val animatedXpFrac by animateFloatAsState(
        targetValue = if (animationStarted) xpBarTarget else xpBeforeFrac,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 950, delayMillis = 360, easing = FastOutSlowInEasing),
        label = "xp_bar_sweep"
    )

    val animatedMinutes by animateFloatAsState(
        targetValue = if (animationStarted) feedback.todayMinutesAfter.toFloat() else feedback.todayMinutesBefore.toFloat(),
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 900, delayMillis = 200, easing = FastOutSlowInEasing),
        label = "minutes_count"
    )

    val animatedXpGain by animateFloatAsState(
        targetValue = if (animationStarted) feedback.xpEarned.toFloat() else 0f,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 800, delayMillis = 260, easing = FastOutSlowInEasing),
        label = "xp_count"
    )

    val ambientShimmer = if (reduced) 0.5f else {
        val inf = rememberInfiniteTransition(label = "hub_awakening_shimmer")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
            label = "shimmer_alpha"
        )
        v
    }

    val motes = remember(feedback.stampCode) {
        List(12) { idx ->
            val angle = ((idx * 30f) - 180f + (idx % 3) * 9f) * (PI.toFloat() / 180f)
            PollenMote(
                angleRad = angle,
                startDistFraction = 0.14f + (idx % 3) * 0.05f,
                driftFraction = 0.24f + (idx % 4) * 0.055f,
                radiusDp = 2.6f + (idx % 3) * 1.1f,
                isGold = idx % 2 == 0
            )
        }
    }

    val isQualifying = GamificationEngine.qualifiesForRewards(feedback.minutesFocused)
    val badgeText = when {
        !isQualifying -> "Warm-up Logged · ${feedback.minutesFocused}m"
        feedback.stageEvolved -> "Stage Evolved · ${feedback.stageAfter.label}"
        feedback.leveledUp -> "Ranked Up · Level ${feedback.levelAfter}"
        feedback.dailyGoalJustMet -> "Daily Goal Reached"
        feedback.isFirstSessionOfDay -> "Hub Awakened · ${feedback.streakAfter}d Streak"
        else -> "Hub Tended · +${feedback.minutesFocused}m"
    }
    val badgeIcon = when {
        !isQualifying -> Icons.Outlined.AutoAwesome
        feedback.stageEvolved -> Icons.Outlined.Eco
        feedback.leveledUp -> Icons.Outlined.TrendingUp
        feedback.dailyGoalJustMet -> Icons.Outlined.CheckCircle
        else -> Icons.Outlined.AutoAwesome
    }

    val leafColor = if (isDark) Color(0xFF7DC2A2) else Color(0xFF2D6A52)
    val goldColor = if (isDark) Color(0xFFE6C58B) else Color(0xFFB36B30)
    val accentTint = if (isQualifying && (feedback.stageEvolved || feedback.leveledUp || feedback.dailyGoalJustMet)) goldColor else leafColor

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Milestone eyebrow pill
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(accentTint.copy(alpha = if (isDark) 0.18f else 0.11f))
                .border(1.dp, accentTint.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = badgeIcon,
                contentDescription = null,
                tint = accentTint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = badgeText.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = accentTint
            )
        }

        // Botanical awakening stage hero with expanding dawn ripple & pollen motes
        Box(
            modifier = Modifier.size(196.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.50f)
                val progress = bloomProgress.value
                val maxR = size.minDimension * 0.48f

                // Warm radial sanctuary glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            leafColor.copy(alpha = 0.16f + 0.08f * ambientShimmer),
                            accentTint.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxR
                    ),
                    radius = maxR,
                    center = center
                )

                // Expanding awakening ripple ring
                if (progress > 0f && progress < 1f) {
                    val rippleR = maxR * (0.36f + 0.62f * progress)
                    val rippleAlpha = (1f - progress) * 0.55f
                    drawCircle(
                        color = accentTint.copy(alpha = rippleAlpha),
                        radius = rippleR,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Soft steady halo ring behind the living plant
                drawCircle(
                    color = leafColor.copy(alpha = 0.16f + 0.10f * ambientShimmer),
                    radius = maxR * 0.72f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Rising organic leaf/pollen motes
                val moteAlpha = when {
                    reduced -> 0f
                    progress < 0.25f -> progress / 0.25f
                    else -> (1f - ((progress - 0.25f) / 0.75f)).coerceIn(0f, 1f)
                }
                if (moteAlpha > 0.02f) {
                    motes.forEach { mote ->
                        val dist = maxR * (mote.startDistFraction + mote.driftFraction * progress)
                        val lift = maxR * 0.28f * progress
                        val mx = center.x + cos(mote.angleRad) * dist
                        val my = center.y + sin(mote.angleRad) * dist - lift
                        drawCircle(
                            color = (if (mote.isGold) goldColor else leafColor).copy(alpha = moteAlpha * 0.85f),
                            radius = mote.radiusDp.dp.toPx(),
                            center = Offset(mx, my)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = displayStage,
                transitionSpec = {
                    (fadeIn(tween(340)) + scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 0.72f)) togetherWith
                        fadeOut(tween(180))
                },
                label = "celebration_stage_morph"
            ) { stageToDraw ->
                BotanicalGrowthCanvas(
                    stage = stageToDraw,
                    modifier = Modifier
                        .size(148.dp)
                        .scale(pulseScale)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = when {
                    !isQualifying -> "Warm-up saved"
                    feedback.stageEvolved -> "Your ${feedback.stageAfter.label} grew"
                    else -> "Session complete"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "${DateUtils.formatDuration(feedback.minutesFocused)} · ${feedback.subjectName}",
                style = ChronoNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary
            )
            if (feedback.description.isNotBlank()) {
                Text(
                    text = feedback.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Compact Before → After Hub Progress Card (Daily Goal Ring + XP/Streak)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val primary = MaterialTheme.colorScheme.primary
            val track = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
            Box(
                modifier = Modifier.size(68.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 6.dp.toPx()
                    drawArc(
                        color = track,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = if (goalAfter >= 1f) goldColor else primary,
                        startAngle = -90f,
                        sweepAngle = (animatedGoalSweep * 360f).coerceIn(0f, 360f),
                        useCenter = false,
                        topLeft = Offset(stroke / 2f, stroke / 2f),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${(animatedGoalSweep * 100f).roundToInt()}%",
                    style = ChronoNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Goal",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${DateUtils.formatDuration(animatedMinutes.roundToInt())} / ${DateUtils.formatDuration(feedback.dailyGoalMinutes)}",
                        style = ChronoNumberStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                MinimalProgressBar(
                    progress = animatedXpFrac.coerceIn(0f, 1f),
                    height = 6.dp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isQualifying) {
                            "+${animatedXpGain.roundToInt()} XP · L${feedback.levelAfter}"
                        } else {
                            "0 XP · Focus ${GamificationEngine.MIN_QUALIFYING_FOCUS_MINUTES}+ min for XP"
                        },
                        style = ChronoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = if (isQualifying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${feedback.streakAfter}d streak",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Reusable card showing today's study goal progress with an accessible edit button.
 */
@Composable
fun DailyStudyGoalCard(
    todayMinutes: Int,
    dailyGoalMinutes: Int,
    onEditGoal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeGoal = dailyGoalMinutes.coerceAtLeast(15)
    val progress = (todayMinutes.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val remaining = (safeGoal - todayMinutes).coerceAtLeast(0)
    val met = todayMinutes >= safeGoal
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                drawArc(
                    color = track,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = primary,
                    startAngle = -90f,
                    sweepAngle = progress * 360f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${(progress * 100f).roundToInt()}%",
                style = ChronoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Daily Study Goal",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${DateUtils.formatDuration(todayMinutes)} of ${DateUtils.formatDuration(safeGoal)}",
                style = ChronoNumberStyle.copy(fontSize = 14.sp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (met) "Daily target reached — great rhythm"
                else "${DateUtils.formatDuration(remaining)} left to hit today's target",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                .clickable(onClick = onEditGoal)
                .padding(horizontal = 12.dp)
                .testTag("edit_daily_goal_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = "Edit daily study goal",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Set",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Polished daily study goal picker dialog with quick preset chips, 15-min slider,
 * and weekly study pace preview.
 */
@Composable
fun DailyStudyGoalDialog(
    currentGoalMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var editedGoal by remember(currentGoalMinutes) {
        mutableIntStateOf(currentGoalMinutes.coerceIn(15, 480))
    }
    val presets = listOf(30, 60, 90, 120, 180, 240)
    val pomodoros = (editedGoal / 25).coerceAtLeast(1)
    val weeklyHoursText = DateUtils.formatDuration(editedGoal * 5)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily study goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = DateUtils.formatDuration(editedGoal),
                        style = ChronoNumberStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "≈ $weeklyHoursText per 5-day week · ~$pomodoros focus blocks/day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Quick presets in 2 clean rows of 3
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.chunked(3).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                val selected = editedGoal == preset
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                        )
                                        .clickable { editedGoal = preset }
                                        .testTag("daily_goal_preset_$preset"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = DateUtils.formatDuration(preset),
                                        style = ChronoNumberStyle.copy(
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Slider(
                        value = editedGoal.toFloat(),
                        onValueChange = {
                            val snapped = ((it / 15f).roundToInt() * 15).coerceIn(15, 480)
                            editedGoal = snapped
                        },
                        valueRange = 15f..480f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("daily_goal_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("15m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("8h max", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(editedGoal) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("daily_goal_dialog_save_button")
            ) {
                Text("Save goal", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
