package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.RitualSoundCue
import com.example.domain.UrgesResistedSummary
import com.example.ui.components.AppIconImage
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.EditorialRule
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.LocalRitualSoundPlayer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val URGE_PAUSE_DURATION_MS = 5000
private const val INHALE_FRACTION = 0.6f // 3s inhale, 2s exhale

private enum class UrgeBreathPhase {
    INHALE,
    EXHALE,
    UNLOCKED
}

@Composable
fun FocusShieldOverlay(
    blockedAppPackage: String = "",
    blockedAppLabel: String,
    reason: String,
    attempts: Int,
    remainingFocusMs: Long = 0L,
    isPractice: Boolean = false,
    xpReward: Int = 15,
    onReturnToStudy: () -> Unit,
    onEmergencyPause: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val playCue = LocalRitualSoundPlayer.current
    val haptics = LocalHapticFeedback.current
    val breathProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val unlockRipple = remember { Animatable(if (reducedMotion) 1f else 0f) }
    var phase by remember { mutableStateOf(if (reducedMotion) UrgeBreathPhase.UNLOCKED else UrgeBreathPhase.INHALE) }
    var exhaledTickSent by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        playCue(RitualSoundCue.SHIELD_INTERCEPT)
    }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            breathProgress.snapTo(1f)
            unlockRipple.snapTo(1f)
            phase = UrgeBreathPhase.UNLOCKED
            return@LaunchedEffect
        }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        breathProgress.snapTo(0f)
        unlockRipple.snapTo(0f)
        exhaledTickSent = false
        phase = UrgeBreathPhase.INHALE
        breathProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = URGE_PAUSE_DURATION_MS, easing = LinearEasing)
        ) {
            if (value >= INHALE_FRACTION && !exhaledTickSent) {
                exhaledTickSent = true
                phase = UrgeBreathPhase.EXHALE
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        phase = UrgeBreathPhase.UNLOCKED
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        unlockRipple.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
        )
    }

    // Back press never silently bypasses a real block; once unlocked it returns to Focus (or closes preview).
    BackHandler {
        if (isPractice) {
            onEmergencyPause()
        } else if (phase == UrgeBreathPhase.UNLOCKED) {
            onReturnToStudy()
        }
    }

    val remainingText = remember(remainingFocusMs) {
        if (remainingFocusMs <= 0L) ""
        else {
            val sec = (remainingFocusMs / 1000L).coerceAtLeast(0L)
            val m = sec / 60L
            val s = sec % 60L
            String.format(Locale.US, "%02d:%02d focus left", m, s)
        }
    }

    val progress = breathProgress.value.coerceIn(0f, 1f)
    val secondsLeft = (((1f - progress) * (URGE_PAUSE_DURATION_MS / 1000f)) + 0.99f)
        .toInt()
        .coerceIn(0, 5)

    // Smooth expansion on inhale (0..0.6), calm settle on exhale (0.6..1.0)
    val breathDepth = remember(progress) {
        when {
            progress < INHALE_FRACTION -> FastOutSlowInEasing.transform((progress / INHALE_FRACTION).coerceIn(0f, 1f))
            else -> {
                val exhaleT = ((progress - INHALE_FRACTION) / (1f - INHALE_FRACTION)).coerceIn(0f, 1f)
                1f - FastOutSlowInEasing.transform(exhaleT) * 0.72f
            }
        }
    }

    val haloCalmAlpha by animateFloatAsState(
        targetValue = if (phase == UrgeBreathPhase.UNLOCKED) 0.22f else 0.14f + breathDepth * 0.12f,
        animationSpec = tween(320),
        label = "urge_halo_alpha"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val rippleValue = unlockRipple.value

    AtmosphericBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .align(Alignment.Center)
                .padding(horizontal = 28.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top eyebrow + guarded app emblem
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isPractice) secondaryColor.copy(alpha = 0.12f)
                            else primaryColor.copy(alpha = 0.10f)
                        )
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isPractice) "Practice Urge Pause" else "Urge Pause",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isPractice) secondaryColor else primaryColor
                    )
                }

                if (blockedAppPackage.isNotBlank()) {
                    AppIconImage(
                        packageName = blockedAppPackage,
                        contentDescription = blockedAppLabel,
                        size = 44.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = "Cadence Shield",
                            tint = primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Centerpiece: breathing halo with gentle organic wave + radial 5s sweep
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier.size(240.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension / 2f
                        val baseCore = maxRadius * 0.42f
                        val haloRadius = baseCore + maxRadius * 0.30f * breathDepth

                        // Expanding dawn ripple when the 5s breath finishes
                        if (phase == UrgeBreathPhase.UNLOCKED && rippleValue in 0.01f..0.99f) {
                            drawCircle(
                                color = primaryColor.copy(alpha = (1f - rippleValue) * 0.28f),
                                radius = haloRadius + maxRadius * 0.28f * rippleValue,
                                center = center,
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }

                        // Outer ambient radial halo glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = haloCalmAlpha),
                                    secondaryColor.copy(alpha = haloCalmAlpha * 0.45f),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = (haloRadius * 1.38f).coerceAtLeast(1f)
                            ),
                            radius = haloRadius * 1.38f,
                            center = center
                        )

                        // Soft harmonic breathing wave ring
                        val wavePath = Path()
                        val points = 96
                        val wavePhase = progress * (2f * PI.toFloat()) * 1.4f
                        val waveAmp = if (reducedMotion || phase == UrgeBreathPhase.UNLOCKED) {
                            1.5.dp.toPx()
                        } else {
                            (3.dp + 4.dp * breathDepth).toPx()
                        }
                        for (i in 0..points) {
                            val angle = (i.toFloat() / points.toFloat()) * (2f * PI.toFloat())
                            val harmonic = sin(angle * 4f + wavePhase) * 0.65f +
                                cos(angle * 3f - wavePhase * 1.2f) * 0.35f
                            val r = haloRadius + waveAmp * harmonic
                            val x = center.x + r * cos(angle)
                            val y = center.y + r * sin(angle)
                            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                        }
                        wavePath.close()

                        drawPath(
                            path = wavePath,
                            color = primaryColor.copy(alpha = if (phase == UrgeBreathPhase.UNLOCKED) 0.14f else 0.12f)
                        )
                        drawPath(
                            path = wavePath,
                            color = primaryColor.copy(alpha = if (phase == UrgeBreathPhase.UNLOCKED) 0.50f else 0.42f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )

                        // Secondary quiet slate counter-wave
                        val outerWavePath = Path()
                        val outerRadius = haloRadius + 10.dp.toPx()
                        for (i in 0..points) {
                            val angle = (i.toFloat() / points.toFloat()) * (2f * PI.toFloat())
                            val harmonic = cos(angle * 5f - wavePhase * 0.9f)
                            val r = outerRadius + (waveAmp * 0.6f) * harmonic
                            val x = center.x + r * cos(angle)
                            val y = center.y + r * sin(angle)
                            if (i == 0) outerWavePath.moveTo(x, y) else outerWavePath.lineTo(x, y)
                        }
                        outerWavePath.close()
                        drawPath(
                            path = outerWavePath,
                            color = secondaryColor.copy(alpha = 0.24f),
                            style = Stroke(width = 1.1.dp.toPx())
                        )

                        // Precision hairline 5-second progress track & sweep
                        val arcInset = 6.dp.toPx()
                        val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                        val arcTopLeft = Offset(arcInset, arcInset)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = primaryColor,
                            startAngle = -90f,
                            sweepAngle = progress * 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // Calm solid core disc
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.16f + breathDepth * 0.08f),
                            radius = baseCore * (0.86f + breathDepth * 0.18f),
                            center = center
                        )
                    }

                    // Center breath numeral or calm ready mark
                    AnimatedContent(
                        targetState = phase == UrgeBreathPhase.UNLOCKED,
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                        label = "urge_center_label"
                    ) { unlocked ->
                        if (unlocked) {
                            Text(
                                text = "Ready",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = primaryColor
                            )
                        } else {
                            Text(
                                text = "${secondsLeft}s",
                                style = ChronoNumberStyle.copy(fontSize = 30.sp, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                // Breath phase prompt
                AnimatedContent(
                    targetState = phase,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                    label = "urge_prompt_copy"
                ) { currentPhase ->
                    val (headline, subline) = when (currentPhase) {
                        UrgeBreathPhase.INHALE -> "Inhale slowly." to "Give $blockedAppLabel five quiet seconds."
                        UrgeBreathPhase.EXHALE -> "Exhale and notice." to "Most scrolling urges pass right here."
                        UrgeBreathPhase.UNLOCKED -> "Good — now choose." to if (isPractice) {
                            "Practice breath complete. Real intercepts award +$xpReward XP."
                        } else {
                            reason
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = subline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (remainingText.isNotBlank() || (!isPractice && attempts > 1)) {
                    EditorialRule(modifier = Modifier.padding(horizontal = 44.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (remainingText.isNotBlank()) {
                            Text(
                                text = remainingText,
                                style = ChronoNumberStyle.copy(fontSize = 14.sp),
                                color = primaryColor
                            )
                        }
                        if (!isPractice && attempts > 1) {
                            Text(
                                text = "$attempts pauses today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bottom action slot — held quietly during the 5s breath, silky reveal once unlocked
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 118.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = phase == UrgeBreathPhase.UNLOCKED,
                    enter = fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 4 },
                    exit = fadeOut(tween(150))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorialPrimaryButton(
                            text = if (isPractice) "Back to Shield" else "Return to Focus · +$xpReward XP",
                            onClick = onReturnToStudy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("urge_pause_return_button")
                        )
                        TextButton(
                            onClick = onEmergencyPause,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("urge_pause_pass_button")
                        ) {
                            Text(
                                text = if (isPractice) "Close practice preview" else "Take a 5-min pass",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = phase != UrgeBreathPhase.UNLOCKED,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(160))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Choices unlock after this breath",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isPractice) {
                            TextButton(
                                onClick = onEmergencyPause,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("urge_pause_skip_practice_button")
                            ) {
                                Text(
                                    text = "Exit preview",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared calm metric card displaying real Urges Resisted stats inside both
 * Shield and Progress Hub.
 */
@Composable
fun UrgesResistedCard(
    summary: UrgesResistedSummary,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "Urges resisted",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (summary.totalResisted == 0 && summary.passesTotal == 0) {
                            "Every breath back to focus adds +15 XP"
                        } else {
                            "${summary.resistRatePercent}% returned to focus"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (actionLabel != null && onAction != null) {
                TextButton(
                    onClick = onAction,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("shield_try_pause_button")
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        EditorialRule()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            UrgeStatMetric(label = "Today", value = "${summary.resistedToday}")
            UrgeStatMetric(label = "All time", value = "${summary.totalResisted}")
            UrgeStatMetric(label = "Feeds", value = "${summary.shortFormResisted}")
            UrgeStatMetric(label = "5m passes", value = "${summary.passesTotal}")
        }
    }
}

@Composable
private fun UrgeStatMetric(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = ChronoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
