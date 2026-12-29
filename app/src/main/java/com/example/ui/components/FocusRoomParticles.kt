package com.example.ui.components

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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AmbientScene
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ObsidianRoomAccent
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class AmbientParticle(
    val xFrac: Float,
    val yFrac: Float,
    val speed: Float,
    val sizeDp: Float,
    val alpha: Float,
    val phase: Float
)

/**
 * Single lightweight hardware-accelerated particle layer tailored to each Focus Room backdrop.
 * Automatically pauses when [active] is false or system reduced-motion is enabled.
 */
@Composable
fun SceneParticleOverlay(
    scene: AmbientScene,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    if (reduced) return

    val particles = remember(scene) {
        val rng = Random(scene.ordinal * 9973 + 42)
        val count = when (scene) {
            AmbientScene.RAIN_WINDOW -> 26
            AmbientScene.DEEP_SPACE -> 32
            AmbientScene.MISTY_FOREST -> 18
            AmbientScene.LIBRARY_LAMP -> 16
            AmbientScene.NIGHT_LAKE -> 10
            AmbientScene.OBSIDIAN -> 8
        }
        List(count) {
            AmbientParticle(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                speed = 0.55f + rng.nextFloat() * 0.9f,
                sizeDp = when (scene) {
                    AmbientScene.RAIN_WINDOW -> 1.1f + rng.nextFloat() * 0.7f
                    AmbientScene.DEEP_SPACE -> 1.0f + rng.nextFloat() * 1.6f
                    AmbientScene.NIGHT_LAKE -> 18f + rng.nextFloat() * 28f
                    else -> 1.8f + rng.nextFloat() * 2.4f
                },
                alpha = 0.14f + rng.nextFloat() * 0.24f,
                phase = rng.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    val clock = if (!active) 0f else {
        val inf = rememberInfiniteTransition(label = "scene_particles_clock")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
            label = "particle_t"
        )
        v
    }

    val pulse = if (!active) 0.4f else {
        val inf = rememberInfiniteTransition(label = "obsidian_halo_pulse")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "halo_t"
        )
        v
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tRad = clock * 2f * PI.toFloat()

        when (scene) {
            AmbientScene.RAIN_WINDOW -> {
                val slant = 10.dp.toPx()
                val streakLen = 20.dp.toPx()
                particles.forEach { p ->
                    val yLoop = ((p.yFrac + clock * p.speed * 3.0f) % 1.15f) - 0.1f
                    val xLoop = (p.xFrac + yLoop * 0.04f) % 1.05f
                    val start = Offset(xLoop * w, yLoop * h)
                    drawLine(
                        color = Color(0xFFD6E6E2).copy(alpha = p.alpha),
                        start = start,
                        end = Offset(start.x - slant, start.y + streakLen),
                        strokeWidth = p.sizeDp.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            AmbientScene.MISTY_FOREST -> {
                particles.forEach { p ->
                    val yLoop = (1.08f - ((p.yFrac + clock * p.speed * 0.55f) % 1.16f))
                    val swayX = sin(tRad + p.phase) * 14.dp.toPx()
                    val alpha = p.alpha * (0.65f + 0.35f * sin(tRad * 1.5f + p.phase))
                    drawCircle(
                        color = Color(0xFFAADBC2).copy(alpha = alpha.coerceIn(0.05f, 0.38f)),
                        radius = p.sizeDp.dp.toPx(),
                        center = Offset(p.xFrac * w + swayX, yLoop * h)
                    )
                }
            }

            AmbientScene.DEEP_SPACE -> {
                particles.forEach { p ->
                    val twinkle = (0.35f + 0.65f * ((sin(tRad * (1f + p.speed) + p.phase) + 1f) * 0.5f))
                    drawCircle(
                        color = Color(0xFFE6EDF7).copy(alpha = (p.alpha * twinkle).coerceIn(0.05f, 0.42f)),
                        radius = p.sizeDp.dp.toPx(),
                        center = Offset(p.xFrac * w, p.yFrac * h)
                    )
                }
            }

            AmbientScene.LIBRARY_LAMP -> {
                particles.forEach { p ->
                    val yLoop = ((p.yFrac + clock * p.speed * 0.28f) % 1.1f) - 0.05f
                    val swayX = sin(tRad * 0.8f + p.phase) * 10.dp.toPx()
                    val glow = 0.6f + 0.4f * sin(tRad + p.phase)
                    drawCircle(
                        color = Color(0xFFECC68A).copy(alpha = (p.alpha * glow).coerceIn(0.06f, 0.36f)),
                        radius = p.sizeDp.dp.toPx(),
                        center = Offset(p.xFrac * w + swayX, yLoop * h)
                    )
                }
            }

            AmbientScene.NIGHT_LAKE -> {
                particles.forEach { p ->
                    val yPos = h * (0.60f + p.yFrac * 0.36f)
                    val swayX = sin(tRad * 0.65f + p.phase) * 18.dp.toPx()
                    val rippleAlpha = p.alpha * (0.45f + 0.55f * ((sin(tRad + p.phase) + 1f) * 0.5f))
                    val len = p.sizeDp.dp.toPx()
                    drawLine(
                        color = Color(0xFFBFD4DF).copy(alpha = rippleAlpha.coerceIn(0.04f, 0.26f)),
                        start = Offset(p.xFrac * w + swayX - len / 2f, yPos),
                        end = Offset(p.xFrac * w + swayX + len / 2f, yPos),
                        strokeWidth = 1.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            AmbientScene.OBSIDIAN -> {
                val c = Offset(w / 2f, h * 0.46f)
                val maxR = size.minDimension * (0.42f + 0.08f * pulse)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ObsidianRoomAccent.copy(alpha = 0.09f + 0.06f * pulse),
                            Color.Transparent
                        ),
                        center = c,
                        radius = maxR
                    ),
                    radius = maxR,
                    center = c
                )
            }
        }
    }
}

/**
 * Celebratory task row featuring soft haptic detent tick, animated checkmark draw-on,
 * strikethrough sweep, restrained 6-dot emerald spark burst, and floating "+25 XP" pill.
 */
@Composable
fun AnimatedTaskRow(
    title: String,
    subtitle: String,
    done: Boolean,
    onToggle: () -> Unit,
    onStartFocus: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)

    val burstAnim = remember { Animatable(0f) }
    var celebrateActive by remember { mutableStateOf(false) }

    val checkProgress by animateFloatAsState(
        targetValue = if (done) 1f else 0f,
        animationSpec = if (reduced) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "task_check_progress"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (done) 0.58f else 1f,
        animationSpec = tween(if (reduced) 0 else 220),
        label = "task_text_alpha"
    )

    LaunchedEffect(celebrateActive) {
        if (celebrateActive) {
            if (!reduced) {
                burstAnim.snapTo(0f)
                burstAnim.animateTo(1f, tween(durationMillis = 780, easing = FastOutSlowInEasing))
            }
            celebrateActive = false
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Animated checkbox with 6-dot spark burst
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!done) celebrateActive = true
                            onToggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(40.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = 11.dp.toPx()

                        // Soft 6-dot emerald burst on check
                        if (celebrateActive && burstAnim.value > 0f && burstAnim.value < 1f) {
                            val t = burstAnim.value
                            val burstAlpha = (1f - t) * 0.9f
                            repeat(6) { i ->
                                val angle = (i * 60f - 30f) * (PI.toFloat() / 180f)
                                val dist = r + 12.dp.toPx() * t
                                drawCircle(
                                    color = primary.copy(alpha = burstAlpha),
                                    radius = (2.6f * (1f - 0.5f * t)).dp.toPx(),
                                    center = Offset(c.x + cos(angle) * dist, c.y + sin(angle) * dist)
                                )
                            }
                        }

                        // Circle background/outline
                        if (checkProgress > 0.05f) {
                            drawCircle(
                                color = primary.copy(alpha = checkProgress),
                                radius = r * (0.85f + 0.15f * checkProgress),
                                center = c
                            )
                        }
                        drawCircle(
                            color = if (checkProgress > 0.5f) primary else outline,
                            radius = r,
                            center = c,
                            style = Stroke(width = 1.8.dp.toPx())
                        )

                        // Animated checkmark stroke
                        if (checkProgress > 0.2f) {
                            val p = ((checkProgress - 0.2f) / 0.8f).coerceIn(0f, 1f)
                            val x1 = c.x - 4.5.dp.toPx()
                            val y1 = c.y + 0.4.dp.toPx()
                            val x2 = c.x - 1.2.dp.toPx()
                            val y2 = c.y + 3.8.dp.toPx()
                            val x3 = c.x + 4.8.dp.toPx()
                            val y3 = c.y - 3.6.dp.toPx()
                            val s1 = (p * 2f).coerceIn(0f, 1f)
                            val s2 = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
                            drawLine(
                                color = Color.White,
                                start = Offset(x1, y1),
                                end = Offset(x1 + (x2 - x1) * s1, y1 + (y2 - y1) * s1),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            if (s2 > 0f) {
                                drawLine(
                                    color = Color.White,
                                    start = Offset(x2, y2),
                                    end = Offset(x2 + (x3 - x2) * s2, y2 + (y3 - y2) * s2),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(contentAlpha),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!done) {
                        IconButton(onClick = onStartFocus, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Outlined.PlayArrow,
                                contentDescription = "Focus on task",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete task",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            EditorialRule()
        }

        // Floating "+25 XP" pill drifting smoothly upward on completion
        if (celebrateActive && burstAnim.value > 0f && burstAnim.value < 1f) {
            val t = burstAnim.value
            val liftPx = (-30f * t).roundToInt()
            val chipAlpha = when {
                t < 0.2f -> t / 0.2f
                else -> (1f - ((t - 0.2f) / 0.8f)).coerceIn(0f, 1f)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 34.dp)
                    .offset { IntOffset(0, liftPx) }
                    .alpha(chipAlpha)
                    .clip(RoundedCornerShape(999.dp))
                    .background(primary)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "+25 XP",
                    style = ChronoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

/**
 * Subtle metallic sheen sweep modifier used on unlocked sculpted medals.
 */
@Composable
fun Modifier.metallicShimmer(enabled: Boolean): Modifier {
    val reduced = LocalReducedMotion.current
    if (!enabled || reduced) return this
    val inf = rememberInfiniteTransition(label = "medal_shimmer")
    val shift by inf.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "medal_shimmer_shift"
    )
    return this.graphicsLayer { clip = true }.drawBehind {
        if (shift in -0.4f..1.4f) {
            val startX = size.width * shift
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    start = Offset(startX - size.width * 0.28f, 0f),
                    end = Offset(startX + size.width * 0.28f, size.height)
                )
            )
        }
    }
}
