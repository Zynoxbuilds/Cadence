package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.cos
import kotlin.math.sin

/**
 * Distinct minimal botanical line-art motifs for calm first-run and empty states.
 * All artwork is rendered directly in Compose Canvas using MaterialTheme semantic tokens.
 */
enum class BotanicalEmptyMotif(val semanticLabel: String) {
    /** Sprouting stem and horizon arc — Insights / Focus Log. */
    SPROUT("Sprouting botanical stem"),

    /** Sunlit olive branch and stepping stone — Planner / Schedule. */
    BRANCH("Quiet botanical branch"),

    /** Twin leaves cradling a minimalist time arc — Calendar Sync. */
    CALENDAR("Linked leaves beside a clock arc"),

    /** Protective fern canopy over a gentle shield arc — Shield / Blocklists. */
    SHIELD("Protective botanical canopy"),

    /** Pressed circular botanical seal — Session Stamps archive. */
    SEAL("Pressed botanical seal"),

    /** Ascending budding branch along a stem — Progress Hub / Milestones. */
    MILESTONE("Ascending budding branch"),

    /** Twin interlocking stems representing silent company — Focus Rooms / Duo. */
    DUO("Twin interlocking botanical stems")
}

/**
 * Bespoke fine-stroke botanical illustration drawn in Compose Canvas.
 * Honors [LocalReducedMotion] by skipping the one-time reveal animation when disabled.
 */
@Composable
fun BotanicalLineIllustration(
    motif: BotanicalEmptyMotif,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    washColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
    lineColor: Color = MaterialTheme.colorScheme.outline
) {
    val reduced = LocalReducedMotion.current
    var revealed by remember(motif) { mutableStateOf(reduced) }
    LaunchedEffect(motif, reduced) {
        if (!reduced) revealed = true
    }
    val reveal by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = if (reduced) tween(0) else tween(520, easing = FastOutSlowInEasing),
        label = "botanical_reveal"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = motif.semanticLabel }
            .graphicsLayer {
                alpha = 0.35f + 0.65f * reveal
                translationY = (1f - reveal) * 8f
            }
    ) {
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val fineStroke = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (motif) {
            BotanicalEmptyMotif.SPROUT -> drawSproutMotif(accentColor, washColor, lineColor, stroke, fineStroke)
            BotanicalEmptyMotif.BRANCH -> drawBranchMotif(accentColor, washColor, lineColor, stroke, fineStroke)
            BotanicalEmptyMotif.CALENDAR -> drawCalendarMotif(accentColor, washColor, lineColor, stroke, fineStroke)
            BotanicalEmptyMotif.SHIELD -> drawShieldMotif(accentColor, washColor, lineColor, stroke, fineStroke)
            BotanicalEmptyMotif.SEAL -> drawSealMotif(accentColor, washColor, lineColor, stroke, fineStroke)
            BotanicalEmptyMotif.MILESTONE -> drawMilestoneMotif(accentColor, washColor, lineColor, stroke, fineStroke)
            BotanicalEmptyMotif.DUO -> drawDuoMotif(accentColor, washColor, lineColor, stroke, fineStroke)
        }
    }
}

private fun DrawScope.drawLeaf(
    base: Offset,
    tip: Offset,
    controlOffset: Float,
    wash: Color,
    accent: Color,
    stroke: Stroke
) {
    val dx = tip.x - base.x
    val dy = tip.y - base.y
    val len = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val midX = (base.x + tip.x) * 0.5f
    val midY = (base.y + tip.y) * 0.5f

    val path = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(midX + nx * controlOffset, midY + ny * controlOffset, tip.x, tip.y)
        quadraticTo(midX - nx * controlOffset, midY - ny * controlOffset, base.x, base.y)
        close()
    }
    drawPath(path, color = wash)
    drawPath(path, color = accent, style = stroke)
    drawLine(
        color = accent.copy(alpha = 0.5f),
        start = base,
        end = Offset(base.x + dx * 0.72f, base.y + dy * 0.72f),
        strokeWidth = stroke.width * 0.65f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawSproutMotif(
    accent: Color,
    wash: Color,
    line: Color,
    stroke: Stroke,
    fineStroke: Stroke
) {
    val w = size.width
    val h = size.height
    // Quiet horizon halo
    drawCircle(color = wash.copy(alpha = 0.45f), radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.52f))
    // Horizon arc
    drawLine(line.copy(alpha = 0.75f), Offset(w * 0.16f, h * 0.78f), Offset(w * 0.84f, h * 0.78f), fineStroke.width, StrokeCap.Round)
    // Main curving stem
    val stem = Path().apply {
        moveTo(w * 0.5f, h * 0.78f)
        cubicTo(w * 0.49f, h * 0.58f, w * 0.52f, h * 0.46f, w * 0.5f, h * 0.32f)
    }
    drawPath(stem, accent, style = stroke)
    // Two balanced leaves
    drawLeaf(Offset(w * 0.5f, h * 0.56f), Offset(w * 0.24f, h * 0.40f), w * 0.11f, wash, accent, stroke)
    drawLeaf(Offset(w * 0.5f, h * 0.48f), Offset(w * 0.77f, h * 0.31f), -w * 0.12f, wash, accent, stroke)
    // Tiny seed bead at base
    drawCircle(color = accent.copy(alpha = 0.75f), radius = w * 0.032f, center = Offset(w * 0.5f, h * 0.78f))
}

private fun DrawScope.drawBranchMotif(
    accent: Color,
    wash: Color,
    line: Color,
    stroke: Stroke,
    fineStroke: Stroke
) {
    val w = size.width
    val h = size.height
    // Soft sun disc behind branch
    drawCircle(color = wash.copy(alpha = 0.55f), radius = w * 0.2f, center = Offset(w * 0.68f, h * 0.30f))
    drawCircle(color = line.copy(alpha = 0.5f), radius = w * 0.24f, center = Offset(w * 0.68f, h * 0.30f), style = fineStroke)
    // Sweeping branch
    val branch = Path().apply {
        moveTo(w * 0.14f, h * 0.72f)
        cubicTo(w * 0.34f, h * 0.56f, w * 0.52f, h * 0.52f, w * 0.80f, h * 0.40f)
    }
    drawPath(branch, accent, style = stroke)
    // Three calm leaves along branch
    drawLeaf(Offset(w * 0.33f, h * 0.60f), Offset(w * 0.22f, h * 0.38f), w * 0.09f, wash, accent, stroke)
    drawLeaf(Offset(w * 0.52f, h * 0.53f), Offset(w * 0.48f, h * 0.27f), w * 0.09f, wash, accent, stroke)
    drawLeaf(Offset(w * 0.64f, h * 0.47f), Offset(w * 0.83f, h * 0.58f), w * 0.085f, wash, accent, stroke)
    // Grounding hairline
    drawLine(line.copy(alpha = 0.65f), Offset(w * 0.16f, h * 0.80f), Offset(w * 0.62f, h * 0.80f), fineStroke.width, StrokeCap.Round)
}

private fun DrawScope.drawCalendarMotif(
    accent: Color,
    wash: Color,
    line: Color,
    stroke: Stroke,
    fineStroke: Stroke
) {
    val w = size.width
    val h = size.height
    // Minimal time arc frame
    drawArc(
        color = wash.copy(alpha = 0.55f),
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = true,
        topLeft = Offset(w * 0.22f, h * 0.22f),
        size = Size(w * 0.56f, h * 0.56f)
    )
    drawArc(
        color = line,
        startAngle = -125f,
        sweepAngle = 250f,
        useCenter = false,
        topLeft = Offset(w * 0.2f, h * 0.2f),
        size = Size(w * 0.6f, h * 0.6f),
        style = fineStroke
    )
    // Clock hands
    drawLine(accent, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.5f, h * 0.34f), stroke.width, StrokeCap.Round)
    drawLine(accent, Offset(w * 0.5f, h * 0.5f), Offset(w * 0.63f, h * 0.55f), stroke.width, StrokeCap.Round)
    drawCircle(accent, radius = w * 0.028f, center = Offset(w * 0.5f, h * 0.5f))
    // Twin leaves hugging bottom-left & top-right
    drawLeaf(Offset(w * 0.29f, h * 0.72f), Offset(w * 0.13f, h * 0.56f), w * 0.085f, wash, accent, stroke)
    drawLeaf(Offset(w * 0.71f, h * 0.28f), Offset(w * 0.87f, h * 0.18f), -w * 0.075f, wash, accent, stroke)
}

private fun DrawScope.drawShieldMotif(
    accent: Color,
    wash: Color,
    line: Color,
    stroke: Stroke,
    fineStroke: Stroke
) {
    val w = size.width
    val h = size.height
    // Quiet shield outline
    val shield = Path().apply {
        moveTo(w * 0.5f, h * 0.16f)
        lineTo(w * 0.78f, h * 0.26f)
        cubicTo(w * 0.78f, h * 0.56f, w * 0.68f, h * 0.73f, w * 0.5f, h * 0.84f)
        cubicTo(w * 0.32f, h * 0.73f, w * 0.22f, h * 0.56f, w * 0.22f, h * 0.26f)
        close()
    }
    drawPath(shield, color = wash.copy(alpha = 0.5f))
    drawPath(shield, color = line, style = fineStroke)
    // Inner botanical stem & pair of guardian leaves
    drawLine(accent, Offset(w * 0.5f, h * 0.72f), Offset(w * 0.5f, h * 0.32f), stroke.width, StrokeCap.Round)
    drawLeaf(Offset(w * 0.5f, h * 0.60f), Offset(w * 0.32f, h * 0.44f), w * 0.09f, wash, accent, stroke)
    drawLeaf(Offset(w * 0.5f, h * 0.54f), Offset(w * 0.68f, h * 0.38f), -w * 0.09f, wash, accent, stroke)
}

private fun DrawScope.drawSealMotif(
    accent: Color,
    wash: Color,
    line: Color,
    stroke: Stroke,
    fineStroke: Stroke
) {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.5f)
    // Pressed circular stamp rings
    drawCircle(wash.copy(alpha = 0.55f), radius = w * 0.34f, center = c)
    drawCircle(accent.copy(alpha = 0.85f), radius = w * 0.34f, center = c, style = stroke)
    drawCircle(line.copy(alpha = 0.75f), radius = w * 0.26f, center = c, style = fineStroke)
    // Delicate rosette of 4 petals
    for (i in 0 until 4) {
        val angle = Math.toRadians(i * 90.0 - 45.0)
        val tip = Offset(
            c.x + (cos(angle) * w * 0.19f).toFloat(),
            c.y + (sin(angle) * h * 0.19f).toFloat()
        )
        drawLeaf(c, tip, w * 0.06f, wash, accent, stroke)
    }
    drawCircle(accent, radius = w * 0.032f, center = c)
}

private fun DrawScope.drawMilestoneMotif(
    accent: Color,
    wash: Color,
    line: Color,
    stroke: Stroke,
    fineStroke: Stroke
) {
    val w = size.width
    val h = size.height
    // Subtle baseline arc
    drawLine(line.copy(alpha = 0.65f), Offset(w * 0.18f, h * 0.80f), Offset(w * 0.82f, h * 0.80f), fineStroke.width, StrokeCap.Round)
    // Ascending stem
    val stem = Path().apply {
        moveTo(w * 0.34f, h * 0.80f)
        cubicTo(w * 0.38f, h * 0.56f, w * 0.54f, h * 0.42f, w * 0.68f, h * 0.22f)
    }
    drawPath(stem, accent, style = stroke)
    // Stepped budding leaves along stem
    drawLeaf(Offset(w * 0.39f, h * 0.66f), Offset(w * 0.20f, h * 0.58f), w * 0.075f, wash, accent, stroke)
    drawLeaf(Offset(w * 0.49f, h * 0.51f), Offset(w * 0.72f, h * 0.49f), -w * 0.075f, wash, accent, stroke)
    drawLeaf(Offset(w * 0.58f, h * 0.36f), Offset(w * 0.42f, h * 0.24f), w * 0.07f, wash, accent, stroke)
    drawCircle(accent, radius = w * 0.034f, center = Offset(w * 0.68f, h * 0.22f))
}

private fun DrawScope.drawDuoMotif(
    accent: Color,
    wash: Color,
    line: Color,
    stroke: Stroke,
    fineStroke: Stroke
) {
    val w = size.width
    val h = size.height
    drawCircle(wash.copy(alpha = 0.42f), radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.48f))
    drawLine(line.copy(alpha = 0.65f), Offset(w * 0.18f, h * 0.80f), Offset(w * 0.82f, h * 0.80f), fineStroke.width, StrokeCap.Round)
    // Left stem
    val leftStem = Path().apply {
        moveTo(w * 0.38f, h * 0.80f)
        cubicTo(w * 0.38f, h * 0.56f, w * 0.48f, h * 0.48f, w * 0.42f, h * 0.28f)
    }
    // Right stem
    val rightStem = Path().apply {
        moveTo(w * 0.62f, h * 0.80f)
        cubicTo(w * 0.62f, h * 0.56f, w * 0.52f, h * 0.48f, w * 0.58f, h * 0.28f)
    }
    drawPath(leftStem, accent, style = stroke)
    drawPath(rightStem, line.copy(alpha = 0.9f), style = stroke)
    drawLeaf(Offset(w * 0.42f, h * 0.42f), Offset(w * 0.22f, h * 0.28f), w * 0.09f, wash, accent, stroke)
    drawLeaf(Offset(w * 0.58f, h * 0.42f), Offset(w * 0.78f, h * 0.28f), -w * 0.09f, wash, accent, stroke)
}

/**
 * Calm, low-contrast horizontal sheen brush for shimmer placeholders.
 * Returns a solid muted brush when [LocalReducedMotion] is enabled.
 */
@Composable
fun rememberCalmShimmerBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val highlight = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
    val reduced = LocalReducedMotion.current
    if (reduced) {
        return remember(base) { Brush.linearGradient(colors = listOf(base, base)) }
    }
    val transition = rememberInfiniteTransition(label = "calm_shimmer")
    val offsetX by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(offsetX - 240f, 0f),
        end = Offset(offsetX + 240f, 180f)
    )
}

@Composable
fun ShimmerLine(
    modifier: Modifier = Modifier,
    height: Dp = 12.dp,
    brush: Brush = rememberCalmShimmerBrush()
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(brush)
    )
}

@Composable
fun ShimmerBlock(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    brush: Brush = rememberCalmShimmerBrush()
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

/**
 * Calm full-screen app-shell skeleton displayed briefly when profile data is still loading
 * after the Android 12+ splash exit handoff.
 */
@Composable
fun AppShellShimmerSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberCalmShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Masthead placeholder
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShimmerLine(modifier = Modifier.width(88.dp), height = 10.dp, brush = brush)
            ShimmerLine(modifier = Modifier.fillMaxWidth(0.56f), height = 28.dp, brush = brush)
            Spacer(Modifier.height(4.dp))
            EditorialRule()
        }
        // Hero focus card placeholder
        ShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp),
            cornerRadius = 18.dp,
            brush = brush
        )
        // Two side-by-side metric tile placeholders
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShimmerBlock(
                modifier = Modifier
                    .weight(1f)
                    .height(78.dp),
                cornerRadius = 14.dp,
                brush = brush
            )
            ShimmerBlock(
                modifier = Modifier
                    .weight(1f)
                    .height(78.dp),
                cornerRadius = 14.dp,
                brush = brush
            )
        }
        // Quiet row list placeholders
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(3) {
                ListRowShimmer(brush = brush)
            }
        }
    }
}

/** Calm 3-line editorial shimmer for Home daily briefing and Kora Coach reflection cards. */
@Composable
fun HomeBriefingShimmer(modifier: Modifier = Modifier) {
    val brush = rememberCalmShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ShimmerLine(modifier = Modifier.fillMaxWidth(0.92f), height = 12.dp, brush = brush)
        ShimmerLine(modifier = Modifier.fillMaxWidth(0.78f), height = 12.dp, brush = brush)
        ShimmerLine(modifier = Modifier.fillMaxWidth(0.52f), height = 12.dp, brush = brush)
    }
}

/** Calm multi-block shimmer for AI Assistant generated notes and study plans. */
@Composable
fun PanelContentShimmer(
    modifier: Modifier = Modifier,
    rowCount: Int = 3
) {
    val brush = rememberCalmShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        repeat(rowCount) { idx ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShimmerLine(
                    modifier = Modifier.fillMaxWidth(if (idx == 0) 0.48f else 0.62f),
                    height = 14.dp,
                    brush = brush
                )
                ShimmerLine(modifier = Modifier.fillMaxWidth(0.94f), height = 11.dp, brush = brush)
                ShimmerLine(modifier = Modifier.fillMaxWidth(0.72f), height = 11.dp, brush = brush)
            }
        }
    }
}

/** Quiet single-row skeleton for Calendar Sync blocks and list refreshes. */
@Composable
fun ListRowShimmer(
    modifier: Modifier = Modifier,
    brush: Brush = rememberCalmShimmerBrush()
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(brush)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            ShimmerLine(modifier = Modifier.fillMaxWidth(0.68f), height = 13.dp, brush = brush)
            ShimmerLine(modifier = Modifier.fillMaxWidth(0.42f), height = 10.dp, brush = brush)
        }
        ShimmerBlock(
            modifier = Modifier
                .width(56.dp)
                .height(28.dp),
            cornerRadius = 999.dp,
            brush = brush
        )
    }
}

/** Serene onboarding completion handoff pairing a sprouting botanical illustration with a calm caption. */
@Composable
fun PlantingSeedState(
    label: String = "Planting your seed…",
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val pulse = if (reduced) 1f else {
        val inf = rememberInfiniteTransition(label = "seed_pulse")
        val a by inf.animateFloat(
            initialValue = 0.65f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "seed_alpha"
        )
        a
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BotanicalLineIllustration(
            motif = BotanicalEmptyMotif.SPROUT,
            size = 92.dp
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = pulse),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Preparing your calm workspace",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
