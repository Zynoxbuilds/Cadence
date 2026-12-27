package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DesiredOutcome
import com.example.domain.DistractionLeak
import com.example.domain.FocusArchetype
import com.example.domain.HardestWindow
import com.example.domain.OnboardingInsightEngine
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Regain-inspired Screen-Time Mirror: transparent years-of-life estimate based on self-reported
 * daily hours, immediately flipped into hopeful reclaimed life years.
 */
@Composable
fun LifeYearsCalculatorStep(
    dailyScreenHours: Float,
    dailyReclaimHours: Float,
    onScreenHoursChange: (Float) -> Unit,
    onReclaimHoursChange: (Float) -> Unit
) {
    val projection = remember(dailyScreenHours, dailyReclaimHours) {
        OnboardingInsightEngine.calculateProjection(dailyScreenHours, dailyReclaimHours)
    }
    val tensionRatio = (dailyScreenHours / 8f).coerceIn(0f, 1f)
    val mirrorColor by animateColorAsState(
        targetValue = if (tensionRatio >= 0.55f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
        animationSpec = tween(260),
        label = "mirror_color"
    )

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "How much of your life goes to your screen?",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Move the sliders to see an honest estimate across the next ${projection.remainingHorizonYears} years.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LifeYearsDotGrid(
            estimatedYearsLost = projection.estimatedYearsLost,
            estimatedReclaimedYears = projection.estimatedReclaimedYears,
            remainingHorizonYears = projection.remainingHorizonYears
        )

        // Screen-time mirror card (tension)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, mirrorColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "DAILY NON-WORK SCREEN TIME",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = mirrorColor
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", projection.estimatedYearsLost)} yrs",
                    style = ChronoNumberStyle.copy(fontSize = 44.sp, fontWeight = FontWeight.Medium),
                    color = mirrorColor
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", dailyScreenHours)}h / day\n≈ ${String.format(Locale.US, "%.1f", projection.monthsPerYearOnScreen)} mo / yr",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End
                )
            }
            Slider(
                value = dailyScreenHours,
                onValueChange = { next ->
                    val snapped = (next * 2f).toInt() / 2f
                    onScreenHoursChange(snapped.coerceIn(1f, 12f))
                    if (dailyReclaimHours > snapped) onReclaimHoursChange(snapped)
                },
                valueRange = 1f..12f,
                colors = SliderDefaults.colors(
                    thumbColor = mirrorColor,
                    activeTrackColor = mirrorColor
                ),
                modifier = Modifier.testTag("screen_hours_slider")
            )
        }

        // Reclaimed life card (hope!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(
                    text = "TIME YOU CAN RECLAIM",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "+${String.format(Locale.US, "%.1f", projection.estimatedReclaimedYears)} yrs",
                    style = ChronoNumberStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", projection.dailyReclaimHours)}h / day back\n+${projection.hoursReclaimedPerMonth} hrs / month",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.End
                )
            }
            Slider(
                value = dailyReclaimHours.coerceAtMost(dailyScreenHours),
                onValueChange = { next ->
                    val snapped = (next * 2f).toInt() / 2f
                    onReclaimHoursChange(snapped.coerceIn(0.5f, dailyScreenHours.coerceAtLeast(1f)))
                },
                valueRange = 0.5f..dailyScreenHours.coerceAtLeast(1f),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("reclaim_hours_slider")
            )
        }

        Text(
            text = "Estimated conservatively from your self-reported hours over 50 calendar years (no background data collected yet).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 3-prompt distraction habit quiz that reveals a tailored Focus Archetype diagnosis.
 */
@Composable
fun HabitQuizDiagnosisStep(
    leak: DistractionLeak,
    hardestWindow: HardestWindow,
    outcome: DesiredOutcome,
    onSelectLeak: (DistractionLeak) -> Unit,
    onSelectWindow: (HardestWindow) -> Unit,
    onSelectOutcome: (DesiredOutcome) -> Unit
) {
    val archetype = remember(leak, hardestWindow) {
        OnboardingInsightEngine.diagnose(leak, hardestWindow)
    }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "Let's name the pattern.",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Three quick taps shape your personalized daily focus plan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        QuizGroup(
            prompt = "1. What steals the most focus?",
            items = DistractionLeak.entries.map { Triple(it.label, it.subtitle, it == leak) },
            onSelectIndex = { idx -> onSelectLeak(DistractionLeak.entries[idx]) }
        )

        QuizGroup(
            prompt = "2. When is discipline hardest?",
            items = HardestWindow.entries.map { Triple(it.label, it.subtitle, it == hardestWindow) },
            onSelectIndex = { idx -> onSelectWindow(HardestWindow.entries[idx]) }
        )

        QuizGroup(
            prompt = "3. What do you want most?",
            items = DesiredOutcome.entries.map { Triple(it.label, it.subtitle, it == outcome) },
            onSelectIndex = { idx -> onSelectOutcome(DesiredOutcome.entries[idx]) }
        )

        // Instant Diagnosis card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "YOUR DIAGNOSIS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = archetype.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = archetype.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Plan: ${archetype.recommendedDailyFocusMin}m focus · ${archetype.recommendedScreenBudgetMin}m screen budget · Starter rule: ${archetype.starterPresetLabel}",
                style = ChronoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun QuizGroup(
    prompt: String,
    items: List<Triple<String, String, Boolean>>,
    onSelectIndex: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = prompt,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        items.forEachIndexed { idx, (title, subtitle, selected) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        else MaterialTheme.colorScheme.surface
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable { onSelectIndex(idx) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selected) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Tactile hold-to-sign commitment ritual with circular ink progress, escalating haptics,
 * and animated Bezier signature stroke upon sealing.
 */
@Composable
fun HoldToSignPledgeStep(
    name: String,
    reclaimHours: Float,
    outcome: DesiredOutcome,
    archetype: FocusArchetype,
    pledgeSigned: Boolean,
    onPledgeSigned: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    var holding by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(if (pledgeSigned) 1f else 0f) }
    val sealRipple = remember { Animatable(0f) }
    val displayProgress by animateFloatAsState(
        targetValue = holdProgress,
        animationSpec = tween(60),
        label = "pledge_hold_ring"
    )
    val signatureProgress by animateFloatAsState(
        targetValue = if (pledgeSigned) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(720, easing = FastOutSlowInEasing),
        label = "signature_draw"
    )

    LaunchedEffect(pledgeSigned) {
        if (pledgeSigned && !reduced) {
            sealRipple.snapTo(0f)
            sealRipple.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
    }

    val projection = remember(reclaimHours) {
        OnboardingInsightEngine.calculateProjection(reclaimHours + 2.5f, reclaimHours)
    }

    LaunchedEffect(holding, pledgeSigned) {
        if (pledgeSigned) {
            holdProgress = 1f
            return@LaunchedEffect
        }
        if (holding) {
            var lastTick = 0
            while (holdProgress < 1f && holding) {
                delay(24L)
                holdProgress = (holdProgress + 0.016f).coerceAtMost(1f)
                val tick = (holdProgress * 4).toInt()
                if (tick > lastTick) {
                    lastTick = tick
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
            if (holdProgress >= 1f) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onPledgeSigned()
            }
        } else if (!pledgeSigned && holdProgress > 0f) {
            while (holdProgress > 0f && !holding) {
                delay(16L)
                holdProgress = (holdProgress - 0.04f).coerceAtLeast(0f)
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Seal your quiet commitment.",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Press and hold the seal below for a moment to make this intention real.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Linen pledge parchment card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = if (pledgeSigned) 1.5.dp else 1.dp,
                    color = if (pledgeSigned) primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = archetype.title.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = primary
                )
                if (pledgeSigned) {
                    Icon(
                        Icons.Outlined.Verified,
                        contentDescription = "Pledge sealed",
                        tint = primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = "I, ${name.trim().ifBlank { "Student" }}, choose calm presence over automatic scrolling.",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "I'm reclaiming ~${String.format(Locale.US, "%.1f", reclaimHours)}h a day (${projection.estimatedReclaimedYears}+ years over a lifetime) for ${outcome.label.lowercase()}.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Animated ink signature stroke
            Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                drawLine(
                    color = track,
                    start = Offset(0f, size.height * 0.84f),
                    end = Offset(size.width, size.height * 0.84f),
                    strokeWidth = 1.dp.toPx()
                )
                if (signatureProgress > 0f) {
                    val fullPath = Path().apply {
                        moveTo(0f, size.height * 0.68f)
                        quadraticTo(size.width * 0.14f, size.height * 0.10f, size.width * 0.26f, size.height * 0.62f)
                        quadraticTo(size.width * 0.36f, size.height * 0.90f, size.width * 0.48f, size.height * 0.38f)
                        quadraticTo(size.width * 0.58f, size.height * 0.06f, size.width * 0.72f, size.height * 0.60f)
                        quadraticTo(size.width * 0.82f, size.height * 0.74f, size.width * 0.92f, size.height * 0.48f)
                    }
                    val measure = PathMeasure()
                    measure.setPath(fullPath, false)
                    val segment = Path()
                    measure.getSegment(0f, measure.length * signatureProgress, segment, true)
                    drawPath(segment, primary, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }

        // Tactile Hold-to-Sign seal
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .pointerInput(pledgeSigned) {
                    if (!pledgeSigned) {
                        detectTapGestures(
                            onPress = {
                                holding = true
                                try {
                                    awaitRelease()
                                } finally {
                                    holding = false
                                }
                            }
                        )
                    }
                }
                .testTag("pledge_hold_seal"),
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
                    color = primary,
                    startAngle = -90f,
                    sweepAngle = displayProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                if (sealRipple.value > 0f && sealRipple.value < 1f) {
                    val maxR = size.minDimension * 0.50f
                    drawCircle(
                        color = primary.copy(alpha = (1f - sealRipple.value) * 0.55f),
                        radius = maxR * (0.72f + 0.30f * sealRipple.value),
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(if (pledgeSigned) primary else primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (pledgeSigned) Icons.Outlined.Check else Icons.Outlined.Fingerprint,
                    contentDescription = if (pledgeSigned) "Signed" else "Hold to sign pledge",
                    tint = if (pledgeSigned) MaterialTheme.colorScheme.onPrimary else primary,
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Text(
            text = when {
                pledgeSigned -> "Pledge sealed — you're ready to begin."
                holding -> "Keep holding…"
                else -> "Press & hold to sign"
            },
            style = MaterialTheme.typography.labelLarge,
            color = if (pledgeSigned) primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
