package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.BotanicalSpecies
import com.example.domain.GardenSnapshot
import com.example.domain.SpecimenGrowthTier
import com.example.domain.WeeklySpecimen
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalReducedMotion
import kotlin.math.sin

private data class SpeciesPalette(
    val leafDeep: Color,
    val leafMid: Color,
    val leafLight: Color,
    val stem: Color,
    val bloom: Color,
    val potBody: Color,
    val potRim: Color
)

private fun paletteFor(species: BotanicalSpecies, isDark: Boolean): SpeciesPalette = when (species) {
    BotanicalSpecies.EMERALD_FERN -> SpeciesPalette(
        leafDeep = if (isDark) Color(0xFF396D59) else Color(0xFF1F4E3C),
        leafMid = if (isDark) Color(0xFF63A88A) else Color(0xFF2E6F55),
        leafLight = if (isDark) Color(0xFF9AD2B8) else Color(0xFF5A9A7D),
        stem = if (isDark) Color(0xFF5E7E6C) else Color(0xFF3D5E4C),
        bloom = if (isDark) Color(0xFFE5C48D) else Color(0xFFC98A42),
        potBody = if (isDark) Color(0xFF7B5644) else Color(0xFFC17B58),
        potRim = if (isDark) Color(0xFF946954) else Color(0xFFD49270)
    )
    BotanicalSpecies.BLUE_EUCALYPTUS -> SpeciesPalette(
        leafDeep = if (isDark) Color(0xFF39596F) else Color(0xFF2E546E),
        leafMid = if (isDark) Color(0xFF6290AE) else Color(0xFF477492),
        leafLight = if (isDark) Color(0xFF9CC2D9) else Color(0xFF79A4BF),
        stem = if (isDark) Color(0xFF836F5E) else Color(0xFF715B48),
        bloom = if (isDark) Color(0xFFDAE6EE) else Color(0xFFEAF1F5),
        potBody = if (isDark) Color(0xFF4A5962) else Color(0xFF9EB0B8),
        potRim = if (isDark) Color(0xFF5E717C) else Color(0xFFB4C5CD)
    )
    BotanicalSpecies.GOLDEN_OLIVE -> SpeciesPalette(
        leafDeep = if (isDark) Color(0xFF53633D) else Color(0xFF495A33),
        leafMid = if (isDark) Color(0xFF869964) else Color(0xFF6D804D),
        leafLight = if (isDark) Color(0xFFB7C695) else Color(0xFF95A872),
        stem = if (isDark) Color(0xFF8C735B) else Color(0xFF6B533E),
        bloom = if (isDark) Color(0xFFE8B979) else Color(0xFFCE8438),
        potBody = if (isDark) Color(0xFF7E6648) else Color(0xFFC8A67D),
        potRim = if (isDark) Color(0xFF997E5C) else Color(0xFFD9BC98)
    )
    BotanicalSpecies.ROSE_CAMELLIA -> SpeciesPalette(
        leafDeep = if (isDark) Color(0xFF3A5C4D) else Color(0xFF2B5241),
        leafMid = if (isDark) Color(0xFF5E8A74) else Color(0xFF477861),
        leafLight = if (isDark) Color(0xFF87B39C) else Color(0xFF6FA088),
        stem = if (isDark) Color(0xFF7E6557) else Color(0xFF634D40),
        bloom = if (isDark) Color(0xFFDF9AA4) else Color(0xFFC7727F),
        potBody = if (isDark) Color(0xFF6B5658) else Color(0xFFB89E9A),
        potRim = if (isDark) Color(0xFF826A6D) else Color(0xFFCBB4B0)
    )
    BotanicalSpecies.SKY_SAGE -> SpeciesPalette(
        leafDeep = if (isDark) Color(0xFF406562) else Color(0xFF36605D),
        leafMid = if (isDark) Color(0xFF6C9E9A) else Color(0xFF528581),
        leafLight = if (isDark) Color(0xFFA0CCC8) else Color(0xFF84B4B0),
        stem = if (isDark) Color(0xFF756C63) else Color(0xFF5F564E),
        bloom = if (isDark) Color(0xFFD9CBE8) else Color(0xFF9C84BA),
        potBody = if (isDark) Color(0xFF5C625B) else Color(0xFFA5AEA2),
        potRim = if (isDark) Color(0xFF727971) else Color(0xFFBAC2B7)
    )
}

/**
 * Interactive painterly soft botanical conservatory Canvas showing weekly specimens on two
 * stepped timber shelves, arched glasshouse muntins, sunbeams, pollen motes, and resting mist.
 */
@Composable
fun ConservatoryGardenScene(
    snapshot: GardenSnapshot,
    selectedWeekKey: String?,
    onSelectSpecimen: (WeeklySpecimen) -> Unit,
    modifier: Modifier = Modifier,
    compactPreview: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val reduced = LocalReducedMotion.current
    val inf = rememberInfiniteTransition(label = "conservatory_ambient")
    val breezePhase by if (reduced) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
            label = "breeze_phase"
        )
    }

    val specimens = snapshot.specimens
    val frontShelfList = if (compactPreview) listOf(snapshot.currentSpecimen) else specimens.take(4)
    val backShelfList = if (compactPreview) emptyList() else specimens.drop(4).take(4)

    BoxWithConstraints(modifier = modifier) {
        val boxW = maxWidth
        val boxH = maxHeight

        // Background + glasshouse + stepped shelves + procedural plants + resting mist
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawGlasshouseBackdrop(w, h, isDark, snapshot.isMistActive, breezePhase)

            if (compactPreview) {
                val shelfY = h * 0.80f
                drawTimberShelf(w * 0.14f, w * 0.86f, shelfY, h * 0.055f, isDark, depthAlpha = 1f)
                val potSize = minOf(w * 0.42f, h * 0.72f)
                val sway = if (reduced) 0f else sin(breezePhase * Math.PI * 2).toFloat() * 2.1f
                drawPottedSpecimen(
                    centerX = w * 0.50f,
                    shelfY = shelfY,
                    boxSize = potSize,
                    specimen = snapshot.currentSpecimen,
                    isDark = isDark,
                    swayDeg = sway,
                    highlighted = true,
                    dimmed = false
                )
            } else {
                // Back elevated shelf (earlier weeks)
                val backShelfY = h * 0.46f
                val frontShelfY = h * 0.84f
                drawTimberShelf(w * 0.08f, w * 0.92f, backShelfY, h * 0.036f, isDark, depthAlpha = 0.78f)
                if (backShelfList.isNotEmpty()) {
                    val count = backShelfList.size
                    val spacing = w * 0.76f / count.coerceAtLeast(1)
                    val startX = w * 0.12f + spacing / 2f
                    val backSize = minOf(spacing * 0.96f, h * 0.34f)
                    backShelfList.forEachIndexed { idx, spec ->
                        val sway = if (reduced) 0f else sin((breezePhase + idx * 0.23f) * Math.PI * 2).toFloat() * 1.8f
                        drawPottedSpecimen(
                            centerX = startX + idx * spacing,
                            shelfY = backShelfY,
                            boxSize = backSize,
                            specimen = spec,
                            isDark = isDark,
                            swayDeg = sway,
                            highlighted = selectedWeekKey == spec.weekStartKey,
                            dimmed = selectedWeekKey != null && selectedWeekKey != spec.weekStartKey
                        )
                    }
                }

                // Front primary shelf (most recent 4 weeks, current week spotlighted)
                drawTimberShelf(w * 0.04f, w * 0.96f, frontShelfY, h * 0.046f, isDark, depthAlpha = 1f)
                if (frontShelfList.isNotEmpty()) {
                    val count = frontShelfList.size
                    val span = if (count == 1) w * 0.36f else w * 0.82f
                    val spacing = span / count.coerceAtLeast(1)
                    val startX = (w - span) / 2f + spacing / 2f
                    val frontSize = minOf(spacing * 0.95f, h * 0.40f)
                    frontShelfList.forEachIndexed { idx, spec ->
                        val sway = if (reduced) 0f else sin((breezePhase + idx * 0.17f + 0.1f) * Math.PI * 2).toFloat() * 2.2f
                        drawPottedSpecimen(
                            centerX = startX + idx * spacing,
                            shelfY = frontShelfY,
                            boxSize = frontSize,
                            specimen = spec,
                            isDark = isDark,
                            swayDeg = sway,
                            highlighted = spec.isCurrentWeek || selectedWeekKey == spec.weekStartKey,
                            dimmed = selectedWeekKey != null && selectedWeekKey != spec.weekStartKey
                        )
                    }
                }
            }

            // Soft resting mist veil when user missed both yesterday and today
            if (snapshot.isMistActive) {
                drawRestingMistVeil(w, h, isDark, breezePhase, reduced)
            } else {
                drawPollenMotes(w, h, isDark, breezePhase, reduced)
            }

            // Arched glasshouse outer mullion frame overlay
            drawGlasshouseFrame(w, h, isDark)
        }

        // Accessible >=48.dp interactive tap targets over every potted specimen on the shelves
        if (!compactPreview) {
            if (backShelfList.isNotEmpty()) {
                val count = backShelfList.size
                val slotFraction = 0.76f / count.coerceAtLeast(1)
                val targetW = (boxW * slotFraction).coerceAtLeast(48.dp)
                val targetH = (boxH * 0.36f).coerceAtLeast(48.dp)
                backShelfList.forEachIndexed { idx, spec ->
                    val cx = boxW * (0.12f + slotFraction * (idx + 0.5f))
                    Box(
                        modifier = Modifier
                            .offset(x = cx - targetW / 2, y = boxH * 0.46f - targetH * 0.88f)
                            .size(width = targetW, height = targetH)
                            .semantics {
                                contentDescription = "${spec.species.displayName}, ${spec.weekLabel}, ${spec.totalMinutes} minutes focused"
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 32.dp),
                                role = Role.Button,
                                onClick = { onSelectSpecimen(spec) }
                            )
                            .testTag("garden_pot_${spec.weekStartKey}")
                    )
                }
            }

            if (frontShelfList.isNotEmpty()) {
                val count = frontShelfList.size
                val spanFrac = if (count == 1) 0.36f else 0.82f
                val slotFraction = spanFrac / count.coerceAtLeast(1)
                val startFrac = (1f - spanFrac) / 2f
                val targetW = (boxW * slotFraction).coerceAtLeast(48.dp)
                val targetH = (boxH * 0.42f).coerceAtLeast(48.dp)
                frontShelfList.forEachIndexed { idx, spec ->
                    val cx = boxW * (startFrac + slotFraction * (idx + 0.5f))
                    Box(
                        modifier = Modifier
                            .offset(x = cx - targetW / 2, y = boxH * 0.84f - targetH * 0.88f)
                            .size(width = targetW, height = targetH)
                            .semantics {
                                contentDescription = "${spec.species.displayName}, ${spec.weekLabel}, ${spec.totalMinutes} minutes focused"
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = false, radius = 36.dp),
                                role = Role.Button,
                                onClick = { onSelectSpecimen(spec) }
                            )
                            .testTag("garden_pot_${spec.weekStartKey}")
                    )
                }
            }
        }
    }
}

/** Close-up animated portrait used inside the Specimen Detail Sheet. */
@Composable
fun SpecimenPortraitCanvas(
    specimen: WeeklySpecimen,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val reduced = LocalReducedMotion.current
    val inf = rememberInfiniteTransition(label = "specimen_portrait")
    val phase by if (reduced) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
            label = "portrait_sway"
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val palette = paletteFor(specimen.species, isDark)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.leafLight.copy(alpha = if (isDark) 0.20f else 0.24f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.5f, h * 0.45f)
        )
        val sway = if (reduced) 0f else sin(phase * Math.PI * 2).toFloat() * 2.0f
        drawPottedSpecimen(
            centerX = w * 0.5f,
            shelfY = h * 0.88f,
            boxSize = minOf(w, h) * 0.90f,
            specimen = specimen,
            isDark = isDark,
            swayDeg = sway,
            highlighted = true,
            dimmed = false
        )
    }
}

private fun DrawScope.drawGlasshouseBackdrop(
    w: Float,
    h: Float,
    isDark: Boolean,
    mistActive: Boolean,
    phase: Float
) {
    val topColor = when {
        isDark && mistActive -> Color(0xFF1A2422)
        isDark -> Color(0xFF152520)
        mistActive -> Color(0xFFE5EAE7)
        else -> Color(0xFFEAF2EC)
    }
    val bottomColor = when {
        isDark && mistActive -> Color(0xFF202A28)
        isDark -> Color(0xFF1C2924)
        mistActive -> Color(0xFFDCE3DF)
        else -> Color(0xFFF6F1E6)
    }
    drawRect(Brush.verticalGradient(listOf(topColor, bottomColor)))

    // Soft glasshouse window arch panes behind shelves
    val archColor = if (isDark) Color(0x28A7C8BA) else Color(0x456C8579)
    val archStroke = Stroke(width = 1.6.dp.toPx())
    val paneCols = 3
    val paneW = w / paneCols
    for (i in 1 until paneCols) {
        drawLine(archColor, Offset(i * paneW, 0f), Offset(i * paneW, h), strokeWidth = 1.4.dp.toPx())
    }
    drawArc(
        color = archColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.06f, h * 0.04f),
        size = Size(w * 0.88f, h * 0.42f),
        style = archStroke
    )

    // Warm sunlit beams drifting softly across the glass (dimmed slightly under resting mist)
    val beamAlpha = if (mistActive) 0.05f else if (isDark) 0.09f else 0.22f
    val beamShift = sin(phase * Math.PI * 2).toFloat() * w * 0.02f
    val beamColor = if (isDark) Color(0xFFE3C895).copy(alpha = beamAlpha) else Color(0xFFFFF5DA).copy(alpha = beamAlpha)
    val beam1 = Path().apply {
        moveTo(w * 0.14f + beamShift, 0f)
        lineTo(w * 0.34f + beamShift, 0f)
        lineTo(w * 0.62f + beamShift, h)
        lineTo(w * 0.32f + beamShift, h)
        close()
    }
    drawPath(beam1, color = beamColor)

    val beam2 = Path().apply {
        moveTo(w * 0.56f - beamShift, 0f)
        lineTo(w * 0.72f - beamShift, 0f)
        lineTo(w * 0.96f - beamShift, h)
        lineTo(w * 0.74f - beamShift, h)
        close()
    }
    drawPath(beam2, color = beamColor.copy(alpha = beamAlpha * 0.6f))
}

private fun DrawScope.drawGlasshouseFrame(w: Float, h: Float, isDark: Boolean) {
    val frameColor = if (isDark) Color(0x3695B8A8) else Color(0x38576D62)
    drawRoundRect(
        color = frameColor,
        cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )
}

private fun DrawScope.drawTimberShelf(
    left: Float,
    right: Float,
    y: Float,
    thickness: Float,
    isDark: Boolean,
    depthAlpha: Float
) {
    val woodTop = (if (isDark) Color(0xFF473A2F) else Color(0xFFD2B99C)).copy(alpha = depthAlpha)
    val woodBottom = (if (isDark) Color(0xFF332921) else Color(0xFFB49676)).copy(alpha = depthAlpha)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(woodTop, woodBottom), startY = y, endY = y + thickness),
        topLeft = Offset(left, y),
        size = Size(right - left, thickness),
        cornerRadius = CornerRadius(thickness * 0.4f, thickness * 0.4f)
    )
    // Soft underside shadow
    drawRect(
        color = Color.Black.copy(alpha = if (isDark) 0.24f else 0.08f * depthAlpha),
        topLeft = Offset(left + 6.dp.toPx(), y + thickness),
        size = Size((right - left - 12.dp.toPx()).coerceAtLeast(0f), thickness * 0.45f)
    )
}

private fun DrawScope.drawPottedSpecimen(
    centerX: Float,
    shelfY: Float,
    boxSize: Float,
    specimen: WeeklySpecimen,
    isDark: Boolean,
    swayDeg: Float,
    highlighted: Boolean,
    dimmed: Boolean
) {
    val palette = paletteFor(specimen.species, isDark)
    val alpha = if (dimmed) 0.58f else 1f
    val potW = boxSize * 0.46f
    val potH = boxSize * 0.28f
    val potTopY = shelfY - potH
    val soilY = potTopY + potH * 0.14f

    // Spotlight halo behind current week or selected specimen
    if (highlighted) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.leafLight.copy(alpha = if (isDark) 0.20f else 0.24f), Color.Transparent),
                center = Offset(centerX, shelfY - boxSize * 0.48f),
                radius = boxSize * 0.48f
            ),
            radius = boxSize * 0.48f,
            center = Offset(centerX, shelfY - boxSize * 0.48f)
        )
    }

    // Ground contact shadow on shelf
    drawOval(
        color = Color.Black.copy(alpha = (if (isDark) 0.28f else 0.12f) * alpha),
        topLeft = Offset(centerX - potW * 0.52f, shelfY - 3.dp.toPx()),
        size = Size(potW * 1.04f, 7.dp.toPx())
    )

    // Foliage layer swaying gently above soil
    withTransform({
        rotate(degrees = if (specimen.growthTier == SpecimenGrowthTier.SEED) 0f else swayDeg, pivot = Offset(centerX, soilY))
    }) {
        when (specimen.growthTier) {
            SpecimenGrowthTier.SEED -> {
                val seedPath = Path().apply {
                    moveTo(centerX, soilY - boxSize * 0.13f)
                    cubicTo(centerX + boxSize * 0.08f, soilY - boxSize * 0.06f, centerX + boxSize * 0.06f, soilY + 2f, centerX, soilY + 2f)
                    cubicTo(centerX - boxSize * 0.06f, soilY + 2f, centerX - boxSize * 0.08f, soilY - boxSize * 0.06f, centerX, soilY - boxSize * 0.13f)
                    close()
                }
                drawPath(seedPath, color = palette.bloom.copy(alpha = 0.85f * alpha))
                drawLine(
                    color = palette.leafLight.copy(alpha = alpha),
                    start = Offset(centerX, soilY - boxSize * 0.13f),
                    end = Offset(centerX, soilY - boxSize * 0.19f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            SpecimenGrowthTier.SPROUT -> {
                drawLine(palette.stem.copy(alpha = alpha), Offset(centerX, soilY), Offset(centerX, soilY - boxSize * 0.26f), 3.dp.toPx(), StrokeCap.Round)
                drawBotanicalLeaf(Offset(centerX, soilY - boxSize * 0.18f), boxSize * 0.18f, boxSize * 0.09f, -42f, palette.leafMid.copy(alpha = alpha))
                drawBotanicalLeaf(Offset(centerX, soilY - boxSize * 0.22f), boxSize * 0.16f, boxSize * 0.08f, 36f, palette.leafLight.copy(alpha = alpha))
            }
            SpecimenGrowthTier.FOLIAGE -> drawSpeciesCanopy(centerX, soilY, boxSize, specimen.species, palette, alpha, isMature = false, showCrown = false)
            SpecimenGrowthTier.BLOOM -> drawSpeciesCanopy(centerX, soilY, boxSize, specimen.species, palette, alpha, isMature = true, showCrown = false)
            SpecimenGrowthTier.CROWN -> drawSpeciesCanopy(centerX, soilY, boxSize, specimen.species, palette, alpha, isMature = true, showCrown = true)
        }
    }

    // Handcrafted terracotta / ceramic pot
    val potPath = Path().apply {
        moveTo(centerX - potW * 0.5f, potTopY)
        lineTo(centerX + potW * 0.5f, potTopY)
        lineTo(centerX + potW * 0.36f, shelfY)
        lineTo(centerX - potW * 0.36f, shelfY)
        close()
    }
    drawPath(
        path = potPath,
        brush = Brush.horizontalGradient(
            listOf(
                palette.potBody.copy(alpha = 0.86f * alpha),
                palette.potRim.copy(alpha = alpha),
                palette.potBody.copy(alpha = 0.78f * alpha)
            ),
            startX = centerX - potW * 0.5f,
            endX = centerX + potW * 0.5f
        )
    )
    // Rim lip
    drawRoundRect(
        color = palette.potRim.copy(alpha = alpha),
        topLeft = Offset(centerX - potW * 0.54f, potTopY - potH * 0.14f),
        size = Size(potW * 1.08f, potH * 0.24f),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    if (specimen.isCurrentWeek) {
        drawCircle(
            color = palette.bloom.copy(alpha = 0.9f),
            radius = 3.2.dp.toPx(),
            center = Offset(centerX, potTopY + potH * 0.52f)
        )
    }
}

private fun DrawScope.drawSpeciesCanopy(
    cx: Float,
    soilY: Float,
    s: Float,
    species: BotanicalSpecies,
    p: SpeciesPalette,
    alpha: Float,
    isMature: Boolean,
    showCrown: Boolean
) {
    if (showCrown) {
        drawCircle(
            color = p.bloom.copy(alpha = 0.32f * alpha),
            radius = s * 0.36f,
            center = Offset(cx, soilY - s * 0.36f),
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
    when (species) {
        BotanicalSpecies.EMERALD_FERN -> {
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.04f), s * 0.38f, s * 0.11f, -126f, p.leafDeep.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.04f), s * 0.36f, s * 0.11f, -54f, p.leafDeep.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.08f), s * 0.42f, s * 0.12f, -108f, p.leafMid.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.08f), s * 0.40f, s * 0.12f, -72f, p.leafMid.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.10f), s * 0.46f, s * 0.12f, -90f, p.leafLight.copy(alpha = alpha))
            if (isMature) {
                drawCircle(p.bloom.copy(alpha = alpha), s * 0.032f, Offset(cx - s * 0.12f, soilY - s * 0.36f))
                drawCircle(p.bloom.copy(alpha = alpha), s * 0.036f, Offset(cx + s * 0.09f, soilY - s * 0.42f))
                if (showCrown) drawCircle(p.bloom.copy(alpha = alpha), s * 0.042f, Offset(cx, soilY - s * 0.56f))
            }
        }
        BotanicalSpecies.BLUE_EUCALYPTUS -> {
            val hTop = if (isMature) s * 0.54f else s * 0.42f
            drawLine(p.stem.copy(alpha = alpha), Offset(cx, soilY), Offset(cx - s * 0.04f, soilY - hTop), 3.dp.toPx(), StrokeCap.Round)
            drawLine(p.stem.copy(alpha = alpha), Offset(cx, soilY - s * 0.14f), Offset(cx + s * 0.16f, soilY - hTop * 0.85f), 2.5.dp.toPx(), StrokeCap.Round)
            val offsets = listOf(
                Triple(cx - s * 0.11f, soilY - s * 0.22f, p.leafDeep),
                Triple(cx + s * 0.12f, soilY - s * 0.26f, p.leafMid),
                Triple(cx - s * 0.09f, soilY - s * 0.36f, p.leafMid),
                Triple(cx + s * 0.14f, soilY - s * 0.40f, p.leafLight),
                Triple(cx - s * 0.03f, soilY - hTop, p.leafLight)
            )
            offsets.forEach { (ox, oy, c) -> drawCircle(c.copy(alpha = alpha), s * 0.09f, Offset(ox, oy)) }
            if (isMature) {
                drawCircle(p.bloom.copy(alpha = 0.9f * alpha), s * 0.038f, Offset(cx + s * 0.16f, soilY - hTop * 0.86f))
                if (showCrown) drawCircle(p.bloom.copy(alpha = alpha), s * 0.042f, Offset(cx - s * 0.04f, soilY - hTop - s * 0.06f))
            }
        }
        BotanicalSpecies.GOLDEN_OLIVE -> {
            val hTop = if (isMature) s * 0.52f else s * 0.40f
            drawLine(p.stem.copy(alpha = alpha), Offset(cx, soilY), Offset(cx, soilY - hTop * 0.6f), 4.5.dp.toPx(), StrokeCap.Round)
            drawLine(p.stem.copy(alpha = alpha), Offset(cx, soilY - s * 0.20f), Offset(cx - s * 0.18f, soilY - hTop * 0.92f), 3.dp.toPx(), StrokeCap.Round)
            drawLine(p.stem.copy(alpha = alpha), Offset(cx, soilY - s * 0.24f), Offset(cx + s * 0.18f, soilY - hTop * 0.90f), 3.dp.toPx(), StrokeCap.Round)
            drawBotanicalLeaf(Offset(cx - s * 0.06f, soilY - s * 0.28f), s * 0.24f, s * 0.08f, -150f, p.leafDeep.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx + s * 0.06f, soilY - s * 0.30f), s * 0.24f, s * 0.08f, -30f, p.leafMid.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx - s * 0.12f, soilY - s * 0.38f), s * 0.22f, s * 0.075f, -110f, p.leafLight.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx + s * 0.12f, soilY - s * 0.39f), s * 0.22f, s * 0.075f, -70f, p.leafLight.copy(alpha = alpha))
            if (isMature) {
                drawCircle(p.bloom.copy(alpha = alpha), s * 0.04f, Offset(cx - s * 0.14f, soilY - s * 0.34f))
                drawCircle(p.bloom.copy(alpha = alpha), s * 0.04f, Offset(cx + s * 0.13f, soilY - s * 0.38f))
                if (showCrown) drawCircle(p.bloom.copy(alpha = alpha), s * 0.044f, Offset(cx, soilY - hTop - s * 0.04f))
            }
        }
        BotanicalSpecies.ROSE_CAMELLIA -> {
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.12f), s * 0.26f, s * 0.10f, -135f, p.leafDeep.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.12f), s * 0.26f, s * 0.10f, -45f, p.leafDeep.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.22f), s * 0.28f, s * 0.11f, -110f, p.leafMid.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.22f), s * 0.28f, s * 0.11f, -70f, p.leafMid.copy(alpha = alpha))
            drawCircle(p.bloom.copy(alpha = alpha), if (isMature) s * 0.11f else s * 0.08f, Offset(cx, soilY - s * 0.36f))
            drawCircle(Color.White.copy(alpha = 0.28f * alpha), s * 0.045f, Offset(cx - s * 0.02f, soilY - s * 0.38f))
            if (isMature) {
                drawCircle(p.bloom.copy(alpha = 0.92f * alpha), s * 0.07f, Offset(cx - s * 0.16f, soilY - s * 0.28f))
                drawCircle(p.bloom.copy(alpha = 0.92f * alpha), s * 0.068f, Offset(cx + s * 0.16f, soilY - s * 0.30f))
            }
        }
        BotanicalSpecies.SKY_SAGE -> {
            drawLine(p.stem.copy(alpha = alpha), Offset(cx, soilY), Offset(cx - s * 0.10f, soilY - s * 0.40f), 2.5.dp.toPx(), StrokeCap.Round)
            drawLine(p.stem.copy(alpha = alpha), Offset(cx, soilY), Offset(cx, soilY - s * 0.48f), 2.8.dp.toPx(), StrokeCap.Round)
            drawLine(p.stem.copy(alpha = alpha), Offset(cx, soilY), Offset(cx + s * 0.11f, soilY - s * 0.38f), 2.5.dp.toPx(), StrokeCap.Round)
            drawBotanicalLeaf(Offset(cx - s * 0.06f, soilY - s * 0.20f), s * 0.22f, s * 0.07f, -125f, p.leafDeep.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx + s * 0.06f, soilY - s * 0.22f), s * 0.22f, s * 0.07f, -55f, p.leafMid.copy(alpha = alpha))
            drawBotanicalLeaf(Offset(cx, soilY - s * 0.28f), s * 0.24f, s * 0.075f, -90f, p.leafLight.copy(alpha = alpha))
            if (isMature) {
                drawCircle(p.bloom.copy(alpha = alpha), s * 0.042f, Offset(cx, soilY - s * 0.50f))
                drawCircle(p.bloom.copy(alpha = 0.9f * alpha), s * 0.036f, Offset(cx - s * 0.11f, soilY - s * 0.42f))
                drawCircle(p.bloom.copy(alpha = 0.9f * alpha), s * 0.036f, Offset(cx + s * 0.12f, soilY - s * 0.40f))
            }
        }
    }
}

private fun DrawScope.drawBotanicalLeaf(
    pivot: Offset,
    length: Float,
    thickness: Float,
    angleDeg: Float,
    color: Color
) {
    withTransform({ rotate(degrees = angleDeg, pivot = pivot) }) {
        val path = Path().apply {
            moveTo(pivot.x, pivot.y)
            quadraticTo(pivot.x + length * 0.52f, pivot.y - thickness, pivot.x + length, pivot.y)
            quadraticTo(pivot.x + length * 0.52f, pivot.y + thickness, pivot.x, pivot.y)
            close()
        }
        drawPath(path, color = color)
    }
}

private fun DrawScope.drawRestingMistVeil(
    w: Float,
    h: Float,
    isDark: Boolean,
    phase: Float,
    reduced: Boolean
) {
    val shift = if (reduced) 0f else sin(phase * Math.PI * 2).toFloat() * w * 0.06f
    val mistBase = if (isDark) Color(0xFFBBD0C7) else Color(0xFFF6F9F7)
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color.Transparent,
            0.45f to mistBase.copy(alpha = if (isDark) 0.14f else 0.36f),
            1f to mistBase.copy(alpha = if (isDark) 0.28f else 0.62f)
        )
    )
    drawOval(
        color = mistBase.copy(alpha = if (isDark) 0.16f else 0.42f),
        topLeft = Offset(-w * 0.15f + shift, h * 0.52f),
        size = Size(w * 0.85f, h * 0.32f)
    )
    drawOval(
        color = mistBase.copy(alpha = if (isDark) 0.14f else 0.38f),
        topLeft = Offset(w * 0.30f - shift, h * 0.44f),
        size = Size(w * 0.85f, h * 0.30f)
    )
}

private fun DrawScope.drawPollenMotes(
    w: Float,
    h: Float,
    isDark: Boolean,
    phase: Float,
    reduced: Boolean
) {
    val moteColor = if (isDark) Color(0xFFEBD3A0).copy(alpha = 0.42f) else Color(0xFFD9A85F).copy(alpha = 0.45f)
    val seeds = listOf(0.22f to 0.28f, 0.46f to 0.18f, 0.68f to 0.34f, 0.34f to 0.56f, 0.78f to 0.52f)
    seeds.forEachIndexed { idx, (fx, fy) ->
        val driftY = if (reduced) 0f else sin((phase + idx * 0.19f) * Math.PI * 2).toFloat() * 10.dp.toPx()
        val driftX = if (reduced) 0f else sin((phase + idx * 0.31f) * Math.PI * 2).toFloat() * 6.dp.toPx()
        drawCircle(
            color = moteColor,
            radius = (if (idx % 2 == 0) 2.2.dp else 1.6.dp).toPx(),
            center = Offset(w * fx + driftX, h * fy + driftY)
        )
    }
}
