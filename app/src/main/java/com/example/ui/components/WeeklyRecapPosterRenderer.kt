package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.core.DateUtils
import com.example.data.SessionStampStore
import com.example.data.StampAspectFormat
import com.example.domain.BotanicalSpecies
import com.example.domain.SpecimenGrowthTier
import com.example.domain.WeeklyRecapSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Off-thread high-resolution PNG renderer for Weekly Recap Wrapped share cards
 * in both Instagram Story 9:16 (1080×1920) and Square 1:1 (1080×1080) formats.
 */
suspend fun renderWeeklyRecapPosterBitmap(
    stampStore: SessionStampStore,
    snapshot: WeeklyRecapSnapshot,
    format: StampAspectFormat
): File? = withContext(Dispatchers.IO) {
    runCatching {
        val w = format.widthPx
        val h = format.heightPx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)

        drawWeeklyRecapPoster(c, w, h, format, snapshot)

        val safeWeek = snapshot.weekStartKey.replace(Regex("[^0-9a-zA-Z_-]"), "")
        val suffix = "${format.shortLabel.replace(':', 'x')}_wrapped"
        val outFile = stampStore.newExportedCardFile("recap_$safeWeek", suffix)
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
        }
        bmp.recycle()
        outFile
    }.getOrNull()
}

fun shareWeeklyRecapFile(context: Context, file: File, weekRangeLabel: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "My Cadence Weekly Recap · $weekRangeLabel")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Weekly Recap"))
    }
}

private fun speciesGlowArgb(species: BotanicalSpecies): Int = when (species) {
    BotanicalSpecies.EMERALD_FERN -> AndroidColor.argb(105, 118, 198, 158)
    BotanicalSpecies.BLUE_EUCALYPTUS -> AndroidColor.argb(105, 128, 174, 210)
    BotanicalSpecies.GOLDEN_OLIVE -> AndroidColor.argb(105, 214, 184, 118)
    BotanicalSpecies.ROSE_CAMELLIA -> AndroidColor.argb(105, 214, 148, 158)
    BotanicalSpecies.SKY_SAGE -> AndroidColor.argb(105, 136, 194, 190)
}

private fun speciesAccentHex(species: BotanicalSpecies): Int = when (species) {
    BotanicalSpecies.EMERALD_FERN -> AndroidColor.parseColor("#92D6B4")
    BotanicalSpecies.BLUE_EUCALYPTUS -> AndroidColor.parseColor("#9EC6E0")
    BotanicalSpecies.GOLDEN_OLIVE -> AndroidColor.parseColor("#DFC58B")
    BotanicalSpecies.ROSE_CAMELLIA -> AndroidColor.parseColor("#E3A7B1")
    BotanicalSpecies.SKY_SAGE -> AndroidColor.parseColor("#9FD0CC")
}

private fun drawWeeklyRecapPoster(
    c: AndroidCanvas,
    w: Int,
    h: Int,
    format: StampAspectFormat,
    snapshot: WeeklyRecapSnapshot
) {
    val isStory = format == StampAspectFormat.STORY_9_16
    val accent = speciesAccentHex(snapshot.specimen.species)
    val ivory = AndroidColor.parseColor("#F5F2EA")
    val softIvory = AndroidColor.argb(200, 232, 237, 232)
    val mutedIvory = AndroidColor.argb(150, 206, 217, 210)

    // Deep botanical forest-to-slate tonal canvas
    c.drawRect(
        0f, 0f, w.toFloat(), h.toFloat(),
        Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    AndroidColor.parseColor("#0E1A16"),
                    AndroidColor.parseColor("#183228"),
                    AndroidColor.parseColor("#101D1B")
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    )

    // Species-tinted atmospheric glow behind specimen
    val glowCx = w * 0.5f
    val glowCy = if (isStory) h * 0.36f else h * 0.33f
    c.drawRect(
        0f, 0f, w.toFloat(), h.toFloat(),
        Paint().apply {
            shader = RadialGradient(
                glowCx, glowCy, w * 0.68f,
                speciesGlowArgb(snapshot.specimen.species),
                AndroidColor.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
    )

    // Delicate concentric conservatory arcs
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(34, 230, 240, 234)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    val ringBase = min(w, h) * 0.36f
    c.drawCircle(glowCx, glowCy, ringBase, ringPaint)
    c.drawCircle(glowCx, glowCy, ringBase * 0.74f, ringPaint)

    // Hairline editorial frame
    val framePad = if (isStory) 56f else 44f
    c.drawRoundRect(
        RectF(framePad, framePad, w - framePad, h - framePad),
        28f, 28f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(56, 224, 236, 229)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
    )

    val padX = framePad + if (isStory) 54f else 46f
    val rightX = w - padX
    val mastY = framePad + if (isStory) 104f else 74f

    // Top masthead
    c.drawText(
        "Cadence",
        padX, mastY,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ivory
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textSize = if (isStory) 56f else 44f
        }
    )
    c.drawText(
        "WEEKLY RECAP",
        rightX, mastY - 12f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = if (isStory) 24f else 20f
            letterSpacing = 0.14f
            textAlign = Paint.Align.RIGHT
        }
    )
    c.drawText(
        snapshot.weekRangeLabel.uppercase(),
        rightX, mastY + 20f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedIvory
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = if (isStory) 21f else 18f
            textAlign = Paint.Align.RIGHT
        }
    )

    // Botanical emblem silhouette centered in glow
    val emblemRadius = if (isStory) 168f else 108f
    drawPosterBotanicalEmblem(
        c = c,
        cx = w * 0.5f,
        cy = if (isStory) h * 0.34f else h * 0.31f,
        radius = emblemRadius,
        tier = snapshot.specimen.growthTier,
        accentColor = accent
    )

    // Hero duration centered underneath emblem
    val heroY = if (isStory) h * 0.525f else h * 0.505f
    c.drawText(
        DateUtils.formatDuration(snapshot.totalMinutes),
        w * 0.5f,
        heroY,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ivory
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = if (isStory) 138f else 98f
            textAlign = Paint.Align.CENTER
        }
    )
    val deltaText = when {
        snapshot.previousWeekMinutes > 0 && snapshot.deltaMinutes > 0 ->
            "+${DateUtils.formatDuration(snapshot.deltaMinutes)} vs last week"
        snapshot.previousWeekMinutes > 0 && snapshot.deltaMinutes < 0 ->
            "${DateUtils.formatDuration(kotlin.math.abs(snapshot.deltaMinutes))} quieter than last week"
        snapshot.hasActivity -> "${snapshot.specimen.species.displayName} · ${snapshot.specimen.growthTier.label}"
        else -> "A gentle new week ready to sprout"
    }
    c.drawText(
        deltaText,
        w * 0.5f,
        heroY + (if (isStory) 54f else 42f),
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textSize = if (isStory) 34f else 26f
            textAlign = Paint.Align.CENTER
        }
    )

    // Archetype frosted card
    val cardTop = if (isStory) heroY + 126f else heroY + 86f
    val cardH = if (isStory) 276f else 174f
    val cardRect = RectF(padX, cardTop, rightX, cardTop + cardH)
    c.drawRoundRect(
        cardRect, 32f, 32f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(66, 255, 255, 255) }
    )
    c.drawRoundRect(
        cardRect, 32f, 32f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(72, 232, 242, 236)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
    )
    val innerL = cardRect.left + 44f
    val innerR = cardRect.right - 44f
    c.drawText(
        snapshot.archetype.eyebrow,
        innerL, cardRect.top + (if (isStory) 62f else 46f),
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = if (isStory) 22f else 18f
            letterSpacing = 0.14f
        }
    )
    c.drawText(
        snapshot.archetype.title,
        innerL, cardRect.top + (if (isStory) 132f else 98f),
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ivory
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textSize = if (isStory) 58f else 44f
        }
    )
    val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = softIvory
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textSize = if (isStory) 28f else 21f
    }
    val lines = wrapPosterText(snapshot.archetype.summary, descPaint, innerR - innerL, maxLines = 2)
    lines.forEachIndexed { idx, line ->
        c.drawText(
            line,
            innerL,
            cardRect.top + (if (isStory) 186f else 134f) + idx * (if (isStory) 38f else 26f),
            descPaint
        )
    }

    // Mini 7-day bar strip inside Story format for extra Strava-like visual rhythm
    if (isStory) {
        val barAreaTop = cardRect.bottom + 72f
        val barAreaH = 128f
        val maxMins = (snapshot.dailyBars.maxOfOrNull { it.minutes } ?: 1).coerceAtLeast(15)
        val colW = (rightX - padX) / 7f
        val barW = 46f
        snapshot.dailyBars.forEachIndexed { idx, bar ->
            val ratio = (bar.minutes.toFloat() / maxMins.toFloat()).coerceIn(0.08f, 1f)
            val bh = barAreaH * ratio
            val cx = padX + colW * idx + colW / 2f
            val rect = RectF(cx - barW / 2f, barAreaTop + barAreaH - bh, cx + barW / 2f, barAreaTop + barAreaH)
            c.drawRoundRect(
                rect, 10f, 10f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when {
                        bar.isPeak -> accent
                        bar.minutes > 0 -> AndroidColor.argb(145, 224, 236, 229)
                        else -> AndroidColor.argb(46, 224, 236, 229)
                    }
                }
            )
            c.drawText(
                bar.shortLabel,
                cx,
                barAreaTop + barAreaH + 38f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (bar.isPeak) accent else mutedIvory
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textSize = 24f
                    textAlign = Paint.Align.CENTER
                }
            )
        }
    }

    // Bottom 4-stat ledger
    val ledgerDivY = h - framePad - if (isStory) 244f else 174f
    c.drawLine(
        padX, ledgerDivY, rightX, ledgerDivY,
        Paint().apply { color = AndroidColor.argb(66, 228, 240, 233); strokeWidth = 2f }
    )

    val statY = ledgerDivY + if (isStory) 76f else 56f
    val labelY = statY + if (isStory) 38f else 28f
    val colSpan = (rightX - padX) / 4f
    val statItems = listOf(
        "${snapshot.sessionCount}" to "SESSIONS",
        "${snapshot.activeDays}/7" to "ACTIVE DAYS",
        "${snapshot.urgesResisted}" to "URGES PAUSED",
        "${snapshot.streakSnapshotDays}d" to "STREAK"
    )
    statItems.forEachIndexed { i, (value, label) ->
        val x = padX + colSpan * i
        c.drawText(
            value, x, statY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ivory
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = if (isStory) 46f else 36f
            }
        )
        c.drawText(
            label, x, labelY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedIvory
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textSize = if (isStory) 20f else 17f
            }
        )
    }

    // Bottom signature line
    val topSubject = snapshot.subjectBreakdown.firstOrNull()?.subjectName ?: snapshot.specimen.dominantSubject
    val footY = h - framePad - if (isStory) 52f else 36f
    c.drawText(
        "Top subject · $topSubject",
        padX, footY,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = softIvory
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textSize = if (isStory) 26f else 22f
        }
    )
    c.drawText(
        "+${snapshot.estimatedXp} XP",
        rightX, footY,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = if (isStory) 26f else 22f
            textAlign = Paint.Align.RIGHT
        }
    )
}

private fun drawPosterBotanicalEmblem(
    c: AndroidCanvas,
    cx: Float,
    cy: Float,
    radius: Float,
    tier: SpecimenGrowthTier,
    accentColor: Int
) {
    // Stem
    val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        strokeWidth = radius * 0.045f
        style = Paint.Style.STROKE
        strokeCap = StrokeCapCompatRound
    }
    val bottomY = cy + radius * 0.72f
    val topY = cy - radius * (when (tier) {
        SpecimenGrowthTier.SEED -> 0.12f
        SpecimenGrowthTier.SPROUT -> 0.35f
        SpecimenGrowthTier.FOLIAGE -> 0.56f
        SpecimenGrowthTier.BLOOM -> 0.68f
        SpecimenGrowthTier.CROWN -> 0.76f
    })
    c.drawLine(cx, bottomY, cx, topY, stemPaint)

    // Pot saucer base
    val potPath = Path().apply {
        moveTo(cx - radius * 0.34f, bottomY)
        lineTo(cx + radius * 0.34f, bottomY)
        lineTo(cx + radius * 0.24f, bottomY + radius * 0.32f)
        lineTo(cx - radius * 0.24f, bottomY + radius * 0.32f)
        close()
    }
    c.drawPath(potPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(95, 212, 162, 128)
    })

    // Layered paired leaves according to growth tier
    val pairs = when (tier) {
        SpecimenGrowthTier.SEED -> 1
        SpecimenGrowthTier.SPROUT -> 1
        SpecimenGrowthTier.FOLIAGE -> 2
        SpecimenGrowthTier.BLOOM -> 3
        SpecimenGrowthTier.CROWN -> 4
    }
    val leafFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        alpha = 215
    }
    for (i in 0 until pairs) {
        val frac = (i + 1).toFloat() / (pairs + 0.6f)
        val ly = bottomY - (bottomY - topY) * frac * 0.92f
        val leafLen = radius * (0.48f - i * 0.06f).coerceAtLeast(0.24f)
        val leafW = leafLen * 0.38f
        listOf(-1f, 1f).forEach { dir ->
            val p = Path().apply {
                moveTo(cx, ly)
                quadTo(cx + dir * leafLen * 0.5f, ly - leafW * 1.15f, cx + dir * leafLen, ly - leafLen * 0.28f)
                quadTo(cx + dir * leafLen * 0.48f, ly + leafW * 0.45f, cx, ly)
                close()
            }
            c.drawPath(p, leafFill)
        }
    }

    // Crown bloom petals for Bloom & Crown tiers
    if (tier == SpecimenGrowthTier.BLOOM || tier == SpecimenGrowthTier.CROWN) {
        val petalCount = if (tier == SpecimenGrowthTier.CROWN) 7 else 5
        val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F5F2EA")
            alpha = 230
        }
        val petalR = radius * 0.14f
        for (i in 0 until petalCount) {
            val angle = (2.0 * Math.PI * i) / petalCount
            val px = cx + (cos(angle) * petalR * 1.1).toFloat()
            val py = topY + (sin(angle) * petalR * 1.1).toFloat()
            c.drawCircle(px, py, petalR * 0.72f, petalPaint)
        }
        c.drawCircle(cx, topY, petalR * 0.62f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#E3C27A")
        })
    }
}

private val StrokeCapCompatRound = Paint.Cap.ROUND

private fun wrapPosterText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
    if (text.isBlank()) return emptyList()
    val words = text.split(Regex("\\s+"))
    val lines = mutableListOf<String>()
    var current = ""
    for (word in words) {
        val candidate = if (current.isEmpty()) word else "$current $word"
        if (paint.measureText(candidate) <= maxWidth) {
            current = candidate
        } else {
            if (current.isNotEmpty()) lines.add(current)
            current = word
            if (lines.size >= maxLines - 1) break
        }
    }
    if (current.isNotEmpty() && lines.size < maxLines) lines.add(current)
    if (lines.size == maxLines && lines.joinToString(" ").length < text.length) {
        var trimmed = lines.last()
        while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        lines[lines.lastIndex] = "$trimmed…"
    }
    return lines
}
