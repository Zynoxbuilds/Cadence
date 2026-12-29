package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.core.DateUtils
import com.example.domain.BotanicalStage
import com.example.domain.DesiredOutcome
import com.example.domain.FocusArchetype
import com.example.ui.components.BotanicalGrowthCanvas
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.ErrorBanner
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.staggerReveal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Curated pre-login distraction categories so users enjoy the tactile "pack into box"
 * ritual without requesting QUERY_ALL_PACKAGES or reading installed apps before trust is earned.
 */
enum class DistractionBoxItem(
    val id: String,
    val label: String,
    val icon: ImageVector
) {
    SHORT_VIDEOS("SHORT_VIDEOS", "Short Videos", Icons.Outlined.PlayCircleOutline),
    SOCIAL_FEEDS("SOCIAL_FEEDS", "Social Feeds", Icons.Outlined.Forum),
    CHATS("CHATS", "Endless Chats", Icons.Outlined.ChatBubbleOutline),
    MOBILE_GAMES("MOBILE_GAMES", "Mobile Games", Icons.Outlined.SportsEsports),
    LATE_SCROLL("LATE_SCROLL", "Night Scrolling", Icons.Outlined.Bedtime),
    STREAMING("STREAMING", "Binge Streams", Icons.Outlined.Tv)
}

/**
 * Step 0: Living botanical welcome with breathing halo, gently drifting leaves,
 * optional name entry, and a quiet returning-user Sign-In link.
 */
@Composable
fun LivingWelcomeStep(
    name: String,
    onNameChange: (String) -> Unit,
    showReturningSignIn: Boolean,
    onReturningSignIn: () -> Unit
) {
    val reduced = LocalReducedMotion.current
    val isDark = LocalIsDarkTheme.current
    val breathe = if (reduced) 0.5f else {
        val inf = rememberInfiniteTransition(label = "welcome_living_breathe")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "breathe"
        )
        p
    }
    val drift = if (reduced) 0f else {
        val inf = rememberInfiniteTransition(label = "welcome_leaf_drift")
        val d by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
            label = "drift"
        )
        d
    }

    val leafColor = if (isDark) Color(0xFF7DC2A2) else Color(0xFF2D6A52)
    val warmColor = if (isDark) Color(0xFFE6C58B) else Color(0xFFB36B30)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .staggerReveal(0),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height * 0.50f)
                val maxR = size.minDimension * 0.48f

                // Soft breathing sanctuary aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            leafColor.copy(alpha = 0.14f + 0.08f * breathe),
                            warmColor.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = c,
                        radius = maxR * (0.95f + 0.10f * breathe)
                    ),
                    radius = maxR * (0.95f + 0.10f * breathe),
                    center = c
                )

                // Hairline orbital rings
                drawCircle(
                    color = leafColor.copy(alpha = 0.14f),
                    radius = maxR * 0.88f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawArc(
                    color = leafColor.copy(alpha = 0.40f),
                    startAngle = -90f + 22f * breathe,
                    sweepAngle = 120f + 36f * breathe,
                    useCenter = false,
                    topLeft = Offset(c.x - maxR * 0.72f, c.y - maxR * 0.72f),
                    size = Size(maxR * 1.44f, maxR * 1.44f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )

                // Quiet drifting botanical motes
                if (!reduced) {
                    repeat(6) { idx ->
                        val angle = (idx / 6f) * (2f * PI.toFloat()) + drift * (2f * PI.toFloat()) * 0.18f
                        val r = maxR * (0.62f + (idx % 3) * 0.15f)
                        val px = c.x + cos(angle) * r
                        val py = c.y + sin(angle) * r * 0.76f
                        val alpha = 0.25f + 0.30f * ((sin(drift * 2f * PI.toFloat() + idx) + 1f) * 0.5f)
                        drawCircle(
                            color = (if (idx % 2 == 0) leafColor else warmColor).copy(alpha = alpha),
                            radius = (2.8f + (idx % 2) * 1.2f).dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }

            BotanicalGrowthCanvas(
                stage = BotanicalStage.SPROUT,
                modifier = Modifier.size(112.dp)
            )
        }

        Column(
            modifier = Modifier.staggerReveal(1),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Reclaim your\nquiet hours.",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp, lineHeight = 48.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Answer a few calm questions to map your focus pattern, pack away distractions, and build a rhythm that actually sticks.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = name,
            onValueChange = { onNameChange(it.take(36)) },
            label = { Text("What should we call you? (optional)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .staggerReveal(2)
                .testTag("onboarding_name_input")
        )

        if (showReturningSignIn) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggerReveal(3),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Already have an account?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onReturningSignIn,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("welcome_returning_sign_in_link")
                ) {
                    Text(
                        text = "Sign in",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

/**
 * Animated 10×10 symbolic life-years dot grid showing time spent on screens (terracotta)
 * vs. time reclaimed (emerald) vs. unallocated waking horizon (soft outline).
 */
@Composable
fun LifeYearsDotGrid(
    estimatedYearsLost: Float,
    estimatedReclaimedYears: Float,
    remainingHorizonYears: Int = 50,
    modifier: Modifier = Modifier
) {
    val totalDots = 100
    val horizon = remainingHorizonYears.coerceAtLeast(1).toFloat()
    val lostDots = ((estimatedYearsLost / horizon) * totalDots).roundToInt().coerceIn(0, totalDots)
    val reclaimedDots = ((estimatedReclaimedYears / horizon) * totalDots).roundToInt().coerceIn(0, lostDots)
    val keptLostDots = (lostDots - reclaimedDots).coerceAtLeast(0)

    val lostColor = MaterialTheme.colorScheme.error
    val reclaimColor = MaterialTheme.colorScheme.primary
    val idleColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "YOUR 50-YEAR HORIZON",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "1 dot ≈ 0.5 yr",
                style = ChronoNumberStyle.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (row in 0 until 10) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (col in 0 until 10) {
                        val idx = row * 10 + col
                        val targetColor = when {
                            idx < keptLostDots -> lostColor.copy(alpha = 0.85f)
                            idx < keptLostDots + reclaimedDots -> reclaimColor
                            else -> idleColor
                        }
                        val dotColor by animateColorAsState(
                            targetValue = targetColor,
                            animationSpec = tween(durationMillis = 280),
                            label = "dot_$idx"
                        )
                        val dotScale by animateFloatAsState(
                            targetValue = if (idx < keptLostDots + reclaimedDots) 1.0f else 0.78f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                            label = "dot_scale_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .scale(dotScale)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = lostColor.copy(alpha = 0.85f), label = "Screen time")
            LegendDot(color = reclaimColor, label = "Reclaimed")
            LegendDot(color = idleColor, label = "Life lived")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Step 3: Signature "Pack distracting apps into a Shield Box" interaction.
 * Tapping a distraction tile smoothly flies a glowing token along a curved arc
 * into the Shield Box with soft haptic lock feedback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackDistractionsBoxStep(
    packedItems: Set<String>,
    onTogglePacked: (DistractionBoxItem) -> Unit
) {
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var containerOrigin by remember { mutableStateOf(Offset.Zero) }
    var boxCenter by remember { mutableStateOf(Offset.Zero) }
    val tileCenters = remember { mutableStateMapOf<String, Offset>() }

    var flyingItem by remember { mutableStateOf<DistractionBoxItem?>(null) }
    var flyStart by remember { mutableStateOf(Offset.Zero) }
    val flyProgress = remember { Animatable(0f) }
    val boxBounce = remember { Animatable(1f) }
    var boxPulse by remember { mutableStateOf(false) }

    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val outline = MaterialTheme.colorScheme.outlineVariant

    val lidAngle by animateFloatAsState(
        targetValue = if (packedItems.isNotEmpty()) 0f else -16f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "shield_box_lid"
    )

    fun triggerPack(item: DistractionBoxItem) {
        val alreadyPacked = item.id in packedItems
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (!alreadyPacked && !reduced) {
            val start = tileCenters[item.id]
            if (start != null && boxCenter != Offset.Zero) {
                flyingItem = item
                flyStart = start - containerOrigin
                scope.launch {
                    flyProgress.snapTo(0f)
                    flyProgress.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
                    flyingItem = null
                    boxPulse = true
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    boxBounce.snapTo(1.06f)
                    boxBounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
                    delay(260L)
                    boxPulse = false
                }
            }
        }
        onTogglePacked(item)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                containerOrigin = coords.boundsInRoot().topLeft
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pack away your distractions.",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Tap the habits that pull you off track to tuck them safely into your focus box. You'll link real apps later inside Shield.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Selectable distraction tiles (2 columns of 3)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DistractionBoxItem.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            val isPacked = item.id in packedItems
                            val tileScale by animateFloatAsState(
                                targetValue = if (isPacked) 0.96f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "tile_scale_${item.id}"
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 58.dp)
                                    .scale(tileScale)
                                    .onGloballyPositioned { coords ->
                                        tileCenters[item.id] = coords.boundsInRoot().center
                                    }
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isPacked) primary.copy(alpha = 0.08f) else surface)
                                    .border(
                                        width = if (isPacked) 1.5.dp else 1.dp,
                                        color = if (isPacked) primary.copy(alpha = 0.5f) else outline,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { triggerPack(item) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("pack_tile_${item.id.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (isPacked) primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPacked) Icons.Outlined.Check else item.icon,
                                        contentDescription = null,
                                        tint = if (isPacked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isPacked) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (isPacked) primary else MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Calm animated Shield Box receiver
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(boxBounce.value)
                    .onGloballyPositioned { coords ->
                        boxCenter = coords.boundsInRoot().center
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (boxPulse) primary.copy(alpha = 0.10f) else surface)
                    .border(
                        width = if (packedItems.isNotEmpty()) 1.5.dp else 1.dp,
                        color = if (packedItems.isNotEmpty()) primary.copy(alpha = 0.4f) else outline,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(vertical = 20.dp, horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val bodyTop = h * 0.36f
                        val bodyH = h * 0.50f
                        val bodyW = w * 0.78f
                        val bodyLeft = (w - bodyW) / 2f

                        // Soft glow inside open box
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(primary.copy(alpha = if (packedItems.isNotEmpty()) 0.22f else 0.10f), Color.Transparent),
                                center = Offset(w / 2f, bodyTop + bodyH * 0.2f),
                                radius = w * 0.46f
                            ),
                            radius = w * 0.46f,
                            center = Offset(w / 2f, bodyTop + bodyH * 0.2f)
                        )

                        // Box body
                        drawRoundRect(
                            color = primary.copy(alpha = if (packedItems.isNotEmpty()) 0.18f else 0.08f),
                            topLeft = Offset(bodyLeft, bodyTop),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        )
                        drawRoundRect(
                            color = primary.copy(alpha = 0.65f),
                            topLeft = Offset(bodyLeft, bodyTop),
                            size = Size(bodyW, bodyH),
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )

                        // Animated gently hinging lid
                        withTransform({
                            rotate(degrees = lidAngle, pivot = Offset(bodyLeft, bodyTop))
                        }) {
                            drawRoundRect(
                                color = primary,
                                topLeft = Offset(bodyLeft - 4.dp.toPx(), bodyTop - 10.dp.toPx()),
                                size = Size(bodyW + 8.dp.toPx(), 11.dp.toPx()),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }

                    Icon(
                        imageVector = if (packedItems.isNotEmpty()) Icons.Outlined.Lock else Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier
                            .offset(y = 10.dp)
                            .size(22.dp)
                    )
                }

                Text(
                    text = when (packedItems.size) {
                        0 -> "Your Shield Box is waiting"
                        1 -> "1 distraction tucked away"
                        else -> "${packedItems.size} distractions tucked away"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (packedItems.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DistractionBoxItem.entries.filter { it.id in packedItems }.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(primary.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(item.icon, contentDescription = null, tint = primary, modifier = Modifier.size(12.dp))
                                Text(item.label, style = MaterialTheme.typography.labelSmall, color = primary)
                            }
                        }
                    }
                }
            }
        }

        // Flying curved-arc token overlay
        val activeFly = flyingItem
        if (activeFly != null && boxCenter != Offset.Zero) {
            val end = boxCenter - containerOrigin
            val t = flyProgress.value
            val ctrl = Offset((flyStart.x + end.x) / 2f, minOf(flyStart.y, end.y) - with(density) { 80.dp.toPx() })
            val inv = 1f - t
            val fx = inv * inv * flyStart.x + 2f * inv * t * ctrl.x + t * t * end.x
            val fy = inv * inv * flyStart.y + 2f * inv * t * ctrl.y + t * t * end.y
            val tokenScale = 1.05f - 0.35f * t
            val half = with(density) { 20.dp.toPx() }

            Box(
                modifier = Modifier
                    .offset { IntOffset((fx - half).roundToInt(), (fy - half).roundToInt()) }
                    .size(40.dp)
                    .scale(tokenScale)
                    .clip(CircleShape)
                    .background(primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = activeFly.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Step 4: Choreographed "Building your personal plan" synthesis screen.
 * Concentric arcs draw gently while 4 personalized insights tick into view.
 */
@Composable
fun BuildingYourPlanStep(
    archetype: FocusArchetype,
    dailyGoalMinutes: Int,
    screenTimeGoalMinutes: Int,
    packedCount: Int,
    onRevealComplete: () -> Unit
) {
    val reduced = LocalReducedMotion.current
    var revealStage by remember { mutableIntStateOf(if (reduced) 4 else 0) }
    val sweepAnim = remember { Animatable(if (reduced) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (reduced) {
            onRevealComplete()
            return@LaunchedEffect
        }
        launch {
            sweepAnim.animateTo(1f, tween(durationMillis = 2200, easing = FastOutSlowInEasing))
        }
        delay(450L); revealStage = 1
        delay(500L); revealStage = 2
        delay(500L); revealStage = 3
        delay(500L); revealStage = 4
        onRevealComplete()
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.outlineVariant

    val items = listOf(
        "Focus profile: ${archetype.title}",
        "Daily target: ${DateUtils.formatDuration(dailyGoalMinutes)} deep study",
        "Screen budget: ${DateUtils.formatDuration(screenTimeGoalMinutes)} / day",
        if (packedCount > 0) "$packedCount distractions noted for Shield" else "Calm Shield presets ready"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(modifier = Modifier.size(164.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                val pad = stroke
                drawArc(
                    color = track.copy(alpha = 0.45f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = Size(size.width - pad * 2, size.height - pad * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = primary,
                    startAngle = -90f,
                    sweepAngle = sweepAnim.value * 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = Size(size.width - pad * 2, size.height - pad * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                val innerPad = pad + 18.dp.toPx()
                drawArc(
                    color = secondary.copy(alpha = 0.65f),
                    startAngle = 90f,
                    sweepAngle = sweepAnim.value * 290f,
                    useCenter = false,
                    topLeft = Offset(innerPad, innerPad),
                    size = Size(size.width - innerPad * 2, size.height - innerPad * 2),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = "${(sweepAnim.value * 100f).roundToInt()}%",
                style = ChronoNumberStyle.copy(fontSize = 28.sp, fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (revealStage >= 4) "Your plan is ready." else "Crafting your plan…",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = archetype.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items.forEachIndexed { idx, line ->
                val visible = revealStage >= idx + 1
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 2 }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
    }
}

/**
 * Step 7: Final rewarding step — shows the user's personalized plan & planted seed
 * and lets them save & sync cleanly with real Google Sign-In via Credential Manager.
 */
@Composable
fun SavePlanAuthStep(
    name: String,
    archetype: FocusArchetype,
    dailyGoalMinutes: Int,
    reclaimHours: Float,
    outcome: DesiredOutcome,
    packedCount: Int,
    pledgeSigned: Boolean,
    isAlreadySignedIn: Boolean,
    onAuthSuccess: () -> Unit,
    onCommitDirectly: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        BotanicalGrowthCanvas(
            stage = if (pledgeSigned) BotanicalStage.SPROUT else BotanicalStage.SEED,
            modifier = Modifier.size(116.dp)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isAlreadySignedIn) "Ready to begin, ${name.trim().ifBlank { "friend" }}."
                else "Save your plan &\nplant your seed.",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isAlreadySignedIn) "Everything is prepared and synced to your Cadence account."
                else "Sign in with Google to protect your streak, sync across devices, and start your first focus block.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        // Personalized plan recap card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = archetype.title.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = MaterialTheme.colorScheme.primary
                )
                if (pledgeSigned) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                        Text("Pledged", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            RecapMetricRow("Daily study goal", DateUtils.formatDuration(dailyGoalMinutes))
            RecapMetricRow("Daily reclaim goal", "${String.format(Locale.US, "%.1f", reclaimHours)} hrs / day")
            RecapMetricRow("Focus intention", outcome.label)
            if (packedCount > 0) {
                RecapMetricRow("Shield box", "$packedCount categories packed")
            }
        }

        errorMessage?.let { msg ->
            ErrorBanner(message = msg)
        }

        if (isAlreadySignedIn) {
            EditorialPrimaryButton(
                text = "Enter Cadence",
                icon = Icons.Outlined.Eco,
                onClick = onCommitDirectly,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("finish_onboarding_enter_button")
            )
        } else if (isSigningIn) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(999.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Saving your plan…",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        } else {
            EditorialPrimaryButton(
                text = "Continue with Google",
                onClick = {
                    errorMessage = null
                    isSigningIn = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isSigningIn = false
                            onAuthSuccess()
                        },
                        onAuthError = { err ->
                            isSigningIn = false
                            errorMessage = err
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isSigningIn = false
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_google_sign_in_button")
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = "Your answers stay saved if you pause or retry sign-in.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecapMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = ChronoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onBackground)
    }
}
