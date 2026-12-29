package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AmbientScene
import com.example.data.TimerVisualStyle
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ObsidianRoomAccent
import com.example.ui.theme.ObsidianRoomBg
import com.example.ui.theme.ObsidianRoomInk
import com.example.ui.theme.ObsidianRoomMuted
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object DialMath {
    val WHEEL_MINUTES: List<Int> = listOf(1, 2, 3, 5) + (10..180 step 5).toList()

    fun angleToMinutes(angleRad: Double, maxMinutes: Int = 120): Int {
        // 0 rad = 12 o'clock, increases clockwise in [0, 2*PI)
        var norm = angleRad + PI / 2.0
        if (norm < 0.0) norm += 2.0 * PI
        if (norm >= 2.0 * PI) norm -= 2.0 * PI
        val raw = ((norm / (2.0 * PI)) * maxMinutes).roundToInt()
        val snapped = if (raw <= 10) raw.coerceAtLeast(1) else ((raw + 2) / 5) * 5
        return snapped.coerceIn(1, maxMinutes)
    }

    fun formatTimerDisplay(ms: Long, isStopwatch: Boolean, showTenths: Boolean = false): Pair<String, String?> {
        val safe = ms.coerceAtLeast(0L)
        val totalSec = safe / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        val main = when {
            h > 0 || isStopwatch -> String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
            else -> String.format(Locale.US, "%02d:%02d", m, s)
        }
        val tenths = if (isStopwatch && showTenths) ".${(safe % 1000L) / 100L}" else null
        return main to tenths
    }

    fun formatLapDelta(deltaMs: Long): String {
        val sec = (deltaMs / 1000L).coerceAtLeast(0L)
        val m = sec / 60L
        val s = sec % 60L
        return String.format(Locale.US, "+%02d:%02d", m, s)
    }
}

fun sceneDrawableRes(scene: AmbientScene): Int? = when (scene) {
    AmbientScene.RAIN_WINDOW -> R.drawable.img_scene_rain_window_1798096844503
    AmbientScene.MISTY_FOREST -> R.drawable.img_scene_misty_forest_1798096820370
    AmbientScene.DEEP_SPACE -> R.drawable.img_scene_deep_space_1798096844359
    AmbientScene.LIBRARY_LAMP -> R.drawable.img_scene_library_lamp_1798096844673
    AmbientScene.NIGHT_LAKE -> R.drawable.img_scene_night_lake_1798096822577
    AmbientScene.OBSIDIAN -> null
}

/**
 * Full-bleed dark atmospheric focus room backdrop using Coil AsyncImage + gentle Ken Burns drift.
 */
@Composable
fun AmbientSceneBackdrop(
    scene: AmbientScene,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.48f,
    animateParticles: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val reduced = LocalReducedMotion.current
    val drift = if (reduced) 1f else {
        val inf = rememberInfiniteTransition(label = "scene_drift")
        val s by inf.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing), RepeatMode.Reverse),
            label = "ken_burns"
        )
        s
    }

    Box(modifier = modifier.background(ObsidianRoomBg)) {
        Crossfade(targetState = scene, animationSpec = tween(520), label = "scene_crossfade") { target ->
            val resId = sceneDrawableRes(target)
            if (resId != null) {
                val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
                AsyncImage(
                    model = resId,
                    contentDescription = target.label,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = drift
                            scaleY = drift
                        }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF16201D), ObsidianRoomBg)
                            )
                        )
                )
            }
        }
        // Subtle vertical vignette scrim guarantees high contrast numerals on every photo
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = (scrimAlpha + 0.14f).coerceAtMost(0.85f)),
                            Color.Black.copy(alpha = scrimAlpha),
                            Color.Black.copy(alpha = (scrimAlpha + 0.24f).coerceAtMost(0.9f))
                        )
                    )
                )
        )
        SceneParticleOverlay(
            scene = scene,
            active = animateParticles,
            modifier = Modifier.fillMaxSize()
        )
        content()
    }
}

/**
 * Interactive circular touch-drag dial for setting focus duration effortlessly.
 */
@Composable
fun InteractiveFocusDial(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxMinutes: Int = 120,
    diameter: Dp = 264.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val haptic = LocalHapticFeedback.current
    val playCue = com.example.ui.theme.LocalRitualSoundPlayer.current
    var lastHapticMin by remember { mutableIntStateOf(minutes) }
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val progress by animateFloatAsState(
        targetValue = (minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.02f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "dial_progress"
    )

    Box(
        modifier = modifier
            .size(diameter)
            .pointerInput(maxMinutes) {
                detectTapGestures { offset ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val angle = atan2((offset.y - cy).toDouble(), (offset.x - cx).toDouble())
                    val next = DialMath.angleToMinutes(angle, maxMinutes)
                    if (next != minutes) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        playCue(com.example.domain.RitualSoundCue.DIAL_TICK)
                        lastHapticMin = next
                        onMinutesChange(next)
                    }
                }
            }
            .pointerInput(maxMinutes) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val angle = atan2((change.position.y - cy).toDouble(), (change.position.x - cx).toDouble())
                    val next = DialMath.angleToMinutes(angle, maxMinutes)
                    if (next != lastHapticMin) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        playCue(com.example.domain.RitualSoundCue.DIAL_TICK)
                        lastHapticMin = next
                        onMinutesChange(next)
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 10.dp.toPx()
            val inset = 22.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.width / 2f) - inset

            // Delicate outer tick marks (every 5 minutes around the 120m ring)
            val tickCount = 24
            for (i in 0 until tickCount) {
                val theta = (i.toDouble() / tickCount) * 2.0 * PI - PI / 2.0
                val isMajor = i % 6 == 0
                val rOuter = radius + (if (isMajor) 14.dp.toPx() else 10.dp.toPx())
                val rInner = radius + 6.dp.toPx()
                drawLine(
                    color = if (isMajor) muted.copy(alpha = 0.55f) else trackColor,
                    start = Offset(center.x + (rInner * cos(theta)).toFloat(), center.y + (rInner * sin(theta)).toFloat()),
                    end = Offset(center.x + (rOuter * cos(theta)).toFloat(), center.y + (rOuter * sin(theta)).toFloat()),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Track ring
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Active sweep
            val sweep = (progress * 360f).coerceIn(4f, 360f)
            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Tactile draggable thumb knob
            val knobAngle = ((sweep - 90f) * PI / 180.0)
            val kx = center.x + (radius * cos(knobAngle)).toFloat()
            val ky = center.y + (radius * sin(knobAngle)).toFloat()
            drawCircle(color = accentColor.copy(alpha = 0.18f), radius = 17.dp.toPx(), center = Offset(kx, ky))
            drawCircle(color = accentColor, radius = 9.dp.toPx(), center = Offset(kx, ky))
            drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = Offset(kx, ky))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%02d:00", minutes),
                style = ChronoNumberStyle.copy(fontSize = 48.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1.5).sp),
                color = onBg
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Drag ring to adjust",
                style = MaterialTheme.typography.labelSmall,
                color = muted
            )
        }
    }
}

/**
 * Flickable horizontal ruler/wheel picker for rapid minute selection.
 */
@Composable
fun MinuteWheelPicker(
    minutes: Int,
    onMinutesChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val values = DialMath.WHEEL_MINUTES
    val haptic = LocalHapticFeedback.current
    val playCue = com.example.ui.theme.LocalRitualSoundPlayer.current
    val initialIndex = remember(minutes) {
        values.indices.minByOrNull { kotlin.math.abs(values[it] - minutes) } ?: 6
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val fling = rememberSnapFlingBehavior(lazyListState = listState)

    val centerIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset / 2
            layoutInfo.visibleItemsInfo.minByOrNull { info ->
                kotlin.math.abs((info.offset + info.size / 2) - viewportCenter)
            }?.index ?: initialIndex
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { centerIndex }
            .distinctUntilChanged()
            .collect { idx ->
                val v = values.getOrNull(idx) ?: return@collect
                if (v != minutes) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    playCue(com.example.domain.RitualSoundCue.DIAL_TICK)
                    onMinutesChange(v)
                }
            }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = String.format(Locale.US, "%02d:00", minutes),
            style = ChronoNumberStyle.copy(fontSize = 62.sp, fontWeight = FontWeight.Medium, letterSpacing = (-2).sp),
            color = MaterialTheme.colorScheme.onBackground
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp),
            contentAlignment = Alignment.Center
        ) {
            val itemWidth = 64.dp
            val sidePad = (maxWidth - itemWidth) / 2
            LazyRow(
                state = listState,
                flingBehavior = fling,
                contentPadding = PaddingValues(horizontal = sidePad),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(values) { idx, v ->
                    val selected = idx == centerIndex
                    Column(
                        modifier = Modifier
                            .width(itemWidth)
                            .height(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onMinutesChange(v) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "$v",
                            style = ChronoNumberStyle.copy(
                                fontSize = if (selected) 24.sp else 16.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                        Text(
                            text = "min",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                    }
                }
            }
            // Delicate center marker pill frame
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(64.dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            )
        }
    }
}

/**
 * Full-screen Ambient Timer & Stopwatch renderer with 5 distinct faces including classic Flip Clock.
 */
@Composable
fun AmbientTimerFace(
    style: TimerVisualStyle,
    progress: Float,
    timeText: String,
    tenthsText: String?,
    subtitle: String,
    isPaused: Boolean,
    isDeskMode: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = ObsidianRoomAccent
) {
    val reduced = LocalReducedMotion.current
    val pulse = if (reduced || isPaused) 1f else {
        val inf = rememberInfiniteTransition(label = "ambient_pulse")
        val a by inf.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
            label = "halo_alpha"
        )
        a
    }
    val smoothProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 200f),
        label = "face_progress"
    )
    val mainFontSize = if (isDeskMode) {
        if (timeText.length >= 8) 92.sp else 118.sp
    } else {
        if (timeText.length >= 8) 48.sp else 64.sp
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        when (style) {
            TimerVisualStyle.FLIP_CLOCK -> {
                FlipClockReadout(timeText = timeText, tenthsText = tenthsText, isDeskMode = isDeskMode, accentColor = accentColor)
                Spacer(Modifier.height(if (isDeskMode) 14.dp else 18.dp))
                Text(subtitle, style = MaterialTheme.typography.labelLarge, color = ObsidianRoomMuted)
            }
            TimerVisualStyle.MINIMAL -> {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText,
                        style = ChronoNumberStyle.copy(
                            fontSize = mainFontSize,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-2).sp
                        ),
                        color = ObsidianRoomInk
                    )
                    if (tenthsText != null) {
                        Text(
                            text = tenthsText,
                            style = ChronoNumberStyle.copy(fontSize = (mainFontSize.value * 0.42f).sp),
                            color = ObsidianRoomMuted,
                            modifier = Modifier.padding(bottom = if (isDeskMode) 14.dp else 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .width(if (isDeskMode) 280.dp else 190.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(smoothProgress.coerceAtLeast(0.02f))
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(subtitle, style = MaterialTheme.typography.labelLarge, color = ObsidianRoomMuted)
            }
            TimerVisualStyle.ARC -> {
                val boxSize = if (isDeskMode) 240.dp else 290.dp
                Box(modifier = Modifier.width(boxSize + 40.dp).height(boxSize * 0.72f), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 7.dp.toPx()
                        val pad = 18.dp.toPx()
                        val arcRect = Size(size.width - pad * 2f, size.height * 1.45f)
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = 195f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcRect,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor.copy(alpha = pulse),
                            startAngle = 195f,
                            sweepAngle = 150f * smoothProgress.coerceAtLeast(0.02f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcRect,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 28.dp)) {
                        TimeWithTenths(timeText, tenthsText, if (isDeskMode) 68.sp else if (timeText.length >= 8) 44.sp else 58.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(subtitle, style = MaterialTheme.typography.labelLarge, color = ObsidianRoomMuted)
                    }
                }
            }
            TimerVisualStyle.DOT_MATRIX -> {
                val sizeDp = if (isDeskMode) 250.dp else 290.dp
                Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dots = 24
                        val r = size.minDimension / 2f - 14.dp.toPx()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val activeDots = (smoothProgress * dots).roundToInt().coerceIn(0, dots)
                        for (i in 0 until dots) {
                            val theta = (i.toDouble() / dots) * 2.0 * PI - PI / 2.0
                            val dx = center.x + (r * cos(theta)).toFloat()
                            val dy = center.y + (r * sin(theta)).toFloat()
                            val filled = i < activeDots
                            drawCircle(
                                color = if (filled) accentColor else Color.White.copy(alpha = 0.2f),
                                radius = if (filled) 5.dp.toPx() else 3.dp.toPx(),
                                center = Offset(dx, dy)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TimeWithTenths(timeText, tenthsText, if (isDeskMode) 48.sp else if (timeText.length >= 8) 38.sp else 52.sp)
                        Spacer(Modifier.height(6.dp))
                        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = ObsidianRoomMuted)
                    }
                }
            }
            TimerVisualStyle.ORBITAL -> {
                val sizeDp = if (isDeskMode) 250.dp else 294.dp
                Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 5.dp.toPx()
                        val pad = 16.dp.toPx()
                        val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                        // Soft ambient halo glow
                        drawCircle(
                            color = accentColor.copy(alpha = 0.08f * pulse),
                            radius = size.minDimension / 2f - 6.dp.toPx()
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * smoothProgress.coerceAtLeast(0.015f),
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TimeWithTenths(timeText, tenthsText, if (isDeskMode) 48.sp else if (timeText.length >= 8) 40.sp else 54.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(subtitle, style = MaterialTheme.typography.labelMedium, color = ObsidianRoomMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeWithTenths(timeText: String, tenthsText: String?, fontSize: androidx.compose.ui.unit.TextUnit) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = timeText,
            style = ChronoNumberStyle.copy(fontSize = fontSize, fontWeight = FontWeight.Normal, letterSpacing = (-1.5).sp),
            color = ObsidianRoomInk
        )
        if (tenthsText != null) {
            Text(
                text = tenthsText,
                style = ChronoNumberStyle.copy(fontSize = (fontSize.value * 0.42f).sp),
                color = ObsidianRoomMuted,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun FlipClockReadout(
    timeText: String,
    tenthsText: String?,
    isDeskMode: Boolean,
    accentColor: Color
) {
    val parts = timeText.split(":")
    val cardW = if (isDeskMode) 128.dp else 88.dp
    val cardH = if (isDeskMode) 142.dp else 102.dp
    val digitSp = if (isDeskMode) 76.sp else 50.sp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (isDeskMode) 14.dp else 8.dp)
    ) {
        parts.forEachIndexed { idx, segment ->
            Box(
                modifier = Modifier
                    .width(cardW)
                    .height(cardH)
                    .clip(RoundedCornerShape(if (isDeskMode) 20.dp else 14.dp))
                    .background(Color(0xD9121716))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(if (isDeskMode) 20.dp else 14.dp)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = segment,
                    transitionSpec = {
                        (slideInVertically { -it / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically { it / 3 } + fadeOut(tween(140)))
                    },
                    label = "flip_seg_$idx"
                ) { target ->
                    Text(
                        text = target,
                        style = ChronoNumberStyle.copy(fontSize = digitSp, fontWeight = FontWeight.Medium),
                        color = ObsidianRoomInk
                    )
                }
                // Classic horizontal flip-card crease line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(Color.Black.copy(alpha = 0.55f))
                )
            }
            if (idx < parts.lastIndex) {
                Text(
                    ":",
                    style = ChronoNumberStyle.copy(fontSize = digitSp * 0.72f),
                    color = accentColor.copy(alpha = 0.8f)
                )
            }
        }
        if (tenthsText != null) {
            Text(
                tenthsText,
                style = ChronoNumberStyle.copy(fontSize = digitSp * 0.36f),
                color = ObsidianRoomMuted,
                modifier = Modifier.align(Alignment.Bottom).padding(bottom = 12.dp)
            )
        }
    }
}
