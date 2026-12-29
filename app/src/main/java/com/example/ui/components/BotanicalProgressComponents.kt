package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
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
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.domain.BotanicalStage
import com.example.domain.LeagueBoardSnapshot
import com.example.domain.MedalMetal
import com.example.domain.RankedStanding
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalReducedMotion
import java.util.Locale

/**
 * Minimal animated botanical growth emblem evolving smoothly across 6 streak tiers:
 * Seed → Sprout → Sapling → Steady Tree → Blooming Canopy → Ancient Cedar.
 */
@Composable
fun BotanicalGrowthCanvas(
    stage: BotanicalStage,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val isDark = LocalIsDarkTheme.current
    val sway = if (reduced) 0f else {
        val inf = rememberInfiniteTransition(label = "botanical_sway")
        val angle by inf.animateFloat(
            initialValue = -2.4f,
            targetValue = 2.4f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
            label = "breeze"
        )
        angle
    }

    val leafMain = if (isDark) Color(0xFF7DC2A2) else Color(0xFF2D6A52)
    val leafLight = if (isDark) Color(0xFFA7DBC3) else Color(0xFF4F8E73)
    val leafDeep = if (isDark) Color(0xFF4D8A70) else Color(0xFF1E4C3B)
    val trunk = if (isDark) Color(0xFF8C735B) else Color(0xFF6B533E)
    val soil = if (isDark) Color(0xFF28332E) else Color(0xFFDFE4DD)
    val halo = leafMain.copy(alpha = if (isDark) 0.14f else 0.09f)
    val blossom = if (isDark) Color(0xFFE6C58B) else Color(0xFFB36B30)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val groundY = h * 0.80f

        // Soft botanical greenhouse halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(halo, Color.Transparent),
                center = Offset(cx, h * 0.44f),
                radius = w * 0.44f
            ),
            radius = w * 0.44f,
            center = Offset(cx, h * 0.44f)
        )

        // Subtle arched planter base / soil horizon
        drawRoundRect(
            color = soil,
            topLeft = Offset(w * 0.22f, groundY),
            size = Size(w * 0.56f, h * 0.045f),
            cornerRadius = CornerRadius(h * 0.03f, h * 0.03f)
        )

        withTransform({
            rotate(degrees = if (stage == BotanicalStage.SEED) 0f else sway, pivot = Offset(cx, groundY))
        }) {
            when (stage) {
                BotanicalStage.SEED -> {
                    val seedPath = Path().apply {
                        moveTo(cx, groundY - h * 0.16f)
                        cubicTo(cx + w * 0.09f, groundY - h * 0.10f, cx + w * 0.08f, groundY - h * 0.01f, cx, groundY - h * 0.01f)
                        cubicTo(cx - w * 0.08f, groundY - h * 0.01f, cx - w * 0.09f, groundY - h * 0.10f, cx, groundY - h * 0.16f)
                        close()
                    }
                    drawPath(seedPath, color = blossom.copy(alpha = 0.85f))
                    // Tiny emerging spark
                    drawLine(
                        color = leafLight,
                        start = Offset(cx, groundY - h * 0.16f),
                        end = Offset(cx, groundY - h * 0.23f),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                BotanicalStage.SPROUT -> {
                    drawStem(Offset(cx, groundY), Offset(cx, groundY - h * 0.28f), 4.dp.toPx(), leafDeep)
                    drawLeaf(Offset(cx, groundY - h * 0.22f), w * 0.14f, h * 0.08f, -38f, leafMain)
                    drawLeaf(Offset(cx, groundY - h * 0.25f), w * 0.13f, h * 0.075f, 34f, leafLight)
                }

                BotanicalStage.SAPLING -> {
                    drawStem(Offset(cx, groundY), Offset(cx, groundY - h * 0.42f), 5.dp.toPx(), trunk)
                    drawLeaf(Offset(cx, groundY - h * 0.22f), w * 0.16f, h * 0.085f, -45f, leafDeep)
                    drawLeaf(Offset(cx, groundY - h * 0.26f), w * 0.16f, h * 0.085f, 44f, leafMain)
                    drawLeaf(Offset(cx, groundY - h * 0.36f), w * 0.15f, h * 0.08f, -32f, leafLight)
                    drawLeaf(Offset(cx, groundY - h * 0.39f), w * 0.14f, h * 0.075f, 28f, leafMain)
                    drawLeaf(Offset(cx, groundY - h * 0.42f), w * 0.12f, h * 0.065f, -8f, leafLight)
                }

                BotanicalStage.YOUNG_TREE -> {
                    drawStem(Offset(cx, groundY), Offset(cx, groundY - h * 0.46f), 7.dp.toPx(), trunk)
                    drawStem(Offset(cx, groundY - h * 0.28f), Offset(cx - w * 0.14f, groundY - h * 0.40f), 3.5.dp.toPx(), trunk)
                    drawStem(Offset(cx, groundY - h * 0.31f), Offset(cx + w * 0.14f, groundY - h * 0.42f), 3.5.dp.toPx(), trunk)
                    drawCircle(leafDeep, w * 0.13f, Offset(cx - w * 0.13f, groundY - h * 0.44f))
                    drawCircle(leafMain, w * 0.13f, Offset(cx + w * 0.13f, groundY - h * 0.46f))
                    drawCircle(leafLight, w * 0.16f, Offset(cx, groundY - h * 0.51f))
                }

                BotanicalStage.BLOOMING_CANOPY -> {
                    drawStem(Offset(cx, groundY), Offset(cx, groundY - h * 0.48f), 9.dp.toPx(), trunk)
                    drawStem(Offset(cx, groundY - h * 0.28f), Offset(cx - w * 0.18f, groundY - h * 0.42f), 4.5.dp.toPx(), trunk)
                    drawStem(Offset(cx, groundY - h * 0.30f), Offset(cx + w * 0.18f, groundY - h * 0.44f), 4.5.dp.toPx(), trunk)
                    drawCircle(leafDeep, w * 0.15f, Offset(cx - w * 0.17f, groundY - h * 0.46f))
                    drawCircle(leafDeep, w * 0.14f, Offset(cx + w * 0.17f, groundY - h * 0.47f))
                    drawCircle(leafMain, w * 0.18f, Offset(cx - w * 0.06f, groundY - h * 0.55f))
                    drawCircle(leafMain, w * 0.16f, Offset(cx + w * 0.09f, groundY - h * 0.53f))
                    drawCircle(leafLight, w * 0.14f, Offset(cx, groundY - h * 0.60f))
                    // Subtle warm ochre blossoms
                    drawCircle(blossom, 4.5.dp.toPx(), Offset(cx - w * 0.13f, groundY - h * 0.52f))
                    drawCircle(blossom, 3.8.dp.toPx(), Offset(cx + w * 0.11f, groundY - h * 0.58f))
                    drawCircle(blossom, 4.dp.toPx(), Offset(cx + w * 0.02f, groundY - h * 0.48f))
                }

                BotanicalStage.ANCIENT_CEDAR -> {
                    // Subtle golden dawn aura ring
                    drawCircle(
                        color = blossom.copy(alpha = 0.28f),
                        radius = w * 0.33f,
                        center = Offset(cx, h * 0.38f),
                        style = Stroke(1.5.dp.toPx())
                    )
                    drawStem(Offset(cx, groundY), Offset(cx, groundY - h * 0.50f), 11.dp.toPx(), trunk)
                    // Layered architectural cedar tiers
                    drawCedarTier(cx, groundY - h * 0.34f, w * 0.52f, h * 0.14f, leafDeep)
                    drawCedarTier(cx, groundY - h * 0.46f, w * 0.42f, h * 0.14f, leafMain)
                    drawCedarTier(cx, groundY - h * 0.57f, w * 0.30f, h * 0.13f, leafLight)
                    drawCircle(blossom, 4.5.dp.toPx(), Offset(cx, groundY - h * 0.70f))
                    drawCircle(blossom.copy(alpha = 0.75f), 3.dp.toPx(), Offset(cx - w * 0.18f, groundY - h * 0.42f))
                    drawCircle(blossom.copy(alpha = 0.75f), 3.dp.toPx(), Offset(cx + w * 0.19f, groundY - h * 0.40f))
                }
            }
        }
    }
}

private fun DrawScope.drawStem(start: Offset, end: Offset, width: Float, color: Color) {
    drawLine(color = color, start = start, end = end, strokeWidth = width, cap = StrokeCap.Round)
}

private fun DrawScope.drawLeaf(pivot: Offset, length: Float, thickness: Float, angleDeg: Float, color: Color) {
    withTransform({ rotate(degrees = angleDeg, pivot = pivot) }) {
        val path = Path().apply {
            moveTo(pivot.x, pivot.y)
            quadraticTo(pivot.x + length * 0.5f, pivot.y - thickness, pivot.x + length, pivot.y)
            quadraticTo(pivot.x + length * 0.5f, pivot.y + thickness, pivot.x, pivot.y)
            close()
        }
        drawPath(path, color = color)
    }
}

private fun DrawScope.drawCedarTier(cx: Float, baseY: Float, width: Float, height: Float, color: Color) {
    val path = Path().apply {
        moveTo(cx, baseY - height)
        lineTo(cx + width / 2f, baseY)
        lineTo(cx - width / 2f, baseY)
        close()
    }
    drawPath(
        path = path,
        color = color,
        style = androidx.compose.ui.graphics.drawscope.Fill
    )
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 6.dp.toPx(), join = StrokeJoin.Round)
    )
}

/**
 * Quiet 14-week editorial consistency heatmap (98 days, columns = weeks, rows = Mon..Sun).
 */
@Composable
fun FocusHeatmapGrid(
    minutesByDate: Map<String, Int>,
    weeks: Int = 14,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val base = if (isDark) Color(0xFF1F2624) else Color(0xFFEBEEEA)
    val c1 = if (isDark) Color(0xFF2D4D40) else Color(0xFFC8E0D4)
    val c2 = if (isDark) Color(0xFF427862) else Color(0xFF83B8A0)
    val c3 = if (isDark) Color(0xFF5FA386) else Color(0xFF4B8E73)
    val c4 = if (isDark) Color(0xFF7DC2A2) else Color(0xFF2D6A52)

    val days = remember(weeks) {
        val total = weeks * 7
        (total - 1 downTo 0).map { offset -> DateUtils.offsetDateKey(-offset) }
    }

    val reduced = LocalReducedMotion.current
    var rippleEntered by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { if (!reduced) rippleEntered = true }
    val rippleProgress by animateFloatAsState(
        targetValue = if (rippleEntered) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "heatmap_diagonal_ripple"
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val cols = remember(days) { days.chunked(7) }
            val maxDiag = (cols.size + 6).coerceAtLeast(1).toFloat()
            cols.forEachIndexed { colIdx, weekDays ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    weekDays.forEachIndexed { rowIdx, dateKey ->
                        val mins = minutesByDate[dateKey] ?: 0
                        val cellColor = when {
                            mins <= 0 -> base
                            mins < 25 -> c1
                            mins < 60 -> c2
                            mins < 120 -> c3
                            else -> c4
                        }
                        val diagStart = ((colIdx + rowIdx) / maxDiag) * 0.55f
                        val cellT = if (reduced) 1f else ((rippleProgress - diagStart) / 0.45f).coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(11.dp)
                                .scale(0.65f + 0.35f * cellT)
                                .alpha(cellT)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cellColor)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$weeks weeks ago",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(base, c1, c2, c3, c4).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(color)
                    )
                }
                Text("More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Sculpted circular medal disc with matte metallic rim, inner relief ring & progress arc when locked.
 */
@Composable
fun SculptedMedalDisc(
    code: String,
    metal: MedalMetal,
    unlocked: Boolean,
    progress: Float,
    size: Dp = 66.dp,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val rimColors = when {
        !unlocked -> if (isDark) listOf(Color(0xFF333C38), Color(0xFF232A27)) else listOf(Color(0xFFDADFD9), Color(0xFFC6CDC5))
        metal == MedalMetal.EMERALD_GOLD -> listOf(Color(0xFFD8AA67), Color(0xFF2D6A52))
        metal == MedalMetal.SILVER -> listOf(Color(0xFFAAB4AE), Color(0xFF6B7570))
        else -> listOf(Color(0xFFBA845F), Color(0xFF8F5E45))
    }
    val coreColor = when {
        !unlocked -> if (isDark) Color(0xFF1A201E) else Color(0xFFF0F2EE)
        metal == MedalMetal.EMERALD_GOLD -> if (isDark) Color(0xFF1D342B) else Color(0xFFEDF4F0)
        metal == MedalMetal.SILVER -> if (isDark) Color(0xFF252C29) else Color(0xFFF1F3F2)
        else -> if (isDark) Color(0xFF2E231D) else Color(0xFFF7F0E9)
    }
    val iconTint = when {
        !unlocked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        metal == MedalMetal.EMERALD_GOLD -> if (isDark) Color(0xFF9CD7BB) else Color(0xFF2D6A52)
        metal == MedalMetal.SILVER -> if (isDark) Color(0xFFD1DAD5) else Color(0xFF4A544F)
        else -> if (isDark) Color(0xFFD9A67E) else Color(0xFF8F5E45)
    }
    val arcColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .metallicShimmer(enabled = unlocked),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerR = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.linearGradient(rimColors),
                radius = outerR
            )
            drawCircle(
                color = coreColor,
                radius = outerR * 0.80f
            )
            drawCircle(
                color = rimColors.first().copy(alpha = if (unlocked) 0.5f else 0.25f),
                radius = outerR * 0.68f,
                style = Stroke(1.dp.toPx())
            )
            if (!unlocked && progress > 0f) {
                val stroke = 3.dp.toPx()
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = (progress.coerceIn(0f, 1f) * 360f),
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(this.size.width - stroke, this.size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = if (unlocked) iconForMedal(code) else Icons.Outlined.Lock,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(size * 0.36f)
        )
    }
}

fun iconForMedal(code: String): ImageVector = when (code) {
    "FIRST_FOCUS", "STEADY_THREE", "WEEK_CONSISTENCY", "FORTNIGHT_ROOT", "MONTH_CANOPY" -> Icons.Outlined.Eco
    "DAWN_STARTER" -> Icons.Outlined.WbTwilight
    "FIRST_HOUR", "TEN_DEEP_HOURS" -> Icons.Outlined.Schedule
    "CENTURY_SCHOLAR" -> Icons.Outlined.EmojiEvents
    "PLANNER_BUILDER" -> Icons.Outlined.TaskAlt
    "DISTRACTION_SHIELD" -> Icons.Outlined.Shield
    "CURIOUS_MIND" -> Icons.Outlined.AutoAwesome
    else -> Icons.Outlined.LocalFireDepartment
}

/**
 * Shared sculpted Top-3 League Podium reused in both Progress Hub and Study Rooms.
 */
@Composable
fun LeaguePodiumView(
    podium: List<RankedStanding>,
    modifier: Modifier = Modifier
) {
    if (podium.isEmpty()) return
    val reduced = LocalReducedMotion.current
    var showThird by remember { mutableStateOf(reduced) }
    var showSecond by remember { mutableStateOf(reduced) }
    var showFirst by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            showThird = true
            delay(90L)
            showSecond = true
            delay(90L)
            showFirst = true
        }
    }

    val first = podium.getOrNull(0)
    val second = podium.getOrNull(1)
    val third = podium.getOrNull(2)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        PodiumColumn(
            standing = second,
            targetHeight = if (showSecond) 74.dp else 14.dp,
            accent = Color(0xFF6B7570),
            avatarSize = 46.dp,
            modifier = Modifier.weight(1f)
        )
        PodiumColumn(
            standing = first,
            targetHeight = if (showFirst) 104.dp else 16.dp,
            accent = MaterialTheme.colorScheme.tertiary,
            avatarSize = 58.dp,
            isCrown = true,
            modifier = Modifier.weight(1.12f)
        )
        PodiumColumn(
            standing = third,
            targetHeight = if (showThird) 56.dp else 12.dp,
            accent = Color(0xFF8F5E45),
            avatarSize = 44.dp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PodiumColumn(
    standing: RankedStanding?,
    targetHeight: Dp,
    accent: Color,
    avatarSize: Dp,
    isCrown: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (standing == null) {
        Spacer(modifier = modifier.height(50.dp))
        return
    }
    val riserHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "podium_riser"
    )
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isCrown) {
            Icon(
                Icons.Outlined.EmojiEvents,
                contentDescription = "First place",
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(avatarSize + 6.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            LeaderboardAvatar(
                name = standing.entry.displayName,
                photoUrl = standing.entry.photoUrl,
                size = avatarSize
            )
        }
        Text(
            text = if (standing.isCurrentUser) "You" else standing.entry.displayName.substringBefore(' '),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = DateUtils.formatDuration(standing.entry.focusMinutes.toInt()),
            style = ChronoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(riserHeight)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.08f))
                    )
                )
                .border(
                    1.dp,
                    accent.copy(alpha = 0.28f),
                    RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Text(
                text = "#${standing.rank}",
                style = ChronoNumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                color = accent,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
fun LeagueStandingRow(
    standing: RankedStanding,
    modifier: Modifier = Modifier
) {
    val bg = if (standing.isCurrentUser) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.09f)
    } else {
        Color.Transparent
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%02d", standing.rank),
                style = ChronoNumberStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                color = if (standing.inPromotionZone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(28.dp)
            )
            LeaderboardAvatar(
                name = standing.entry.displayName,
                photoUrl = standing.entry.photoUrl,
                size = 36.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = if (standing.isCurrentUser) "${standing.entry.displayName} · You" else standing.entry.displayName,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (standing.isCurrentUser) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${standing.tier.label.removeSuffix(" League")} · ${standing.entry.streakDays}d streak",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = DateUtils.formatDuration(standing.entry.focusMinutes.toInt()),
                style = ChronoNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        EditorialRule()
    }
}

@Composable
fun PersonalRankBar(
    board: LeagueBoardSnapshot,
    modifier: Modifier = Modifier
) {
    val myRank = board.myStanding
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("personal_rank_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (myRank != null) "#${myRank.rank}" else "—",
                style = ChronoNumberStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (myRank != null) "${board.myTier.label} · ${DateUtils.formatDuration(board.myMinutes.toInt())}"
                else "Complete a session to join the board",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val gap = board.minutesToNextRank
            val ahead = board.rankAheadName?.substringBefore(' ')
            Text(
                text = when {
                    myRank == null -> "Focus minutes appear automatically"
                    myRank.rank == 1 -> "Leading the board this period"
                    gap != null && ahead != null -> "${DateUtils.formatDuration(gap.toInt())} to pass $ahead"
                    else -> board.myTier.subtitle
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (myRank?.inPromotionZone == true) {
            Icon(
                Icons.Outlined.TrendingUp,
                contentDescription = "Promotion zone",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LeaderboardAvatar(
    name: String,
    photoUrl: String?,
    size: Dp
) {
    if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(CircleShape)
        )
    } else {
        val initials = name.trim().split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "C" }
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
