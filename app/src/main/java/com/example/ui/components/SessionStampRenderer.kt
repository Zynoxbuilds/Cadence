package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.core.DateUtils
import com.example.data.SessionStampRecord
import com.example.data.SessionStampStore
import com.example.data.StampAspectFormat
import com.example.data.StampTemplateStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** Pure-Kotlin center-crop source bounds so geometry math is JVM unit-testable. */
data class StampCropRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)
}

fun computeCenterCropSrcRect(
    srcWidth: Int,
    srcHeight: Int,
    dstWidth: Float,
    dstHeight: Float
): StampCropRect {
    if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0f || dstHeight <= 0f) {
        return StampCropRect(0, 0, srcWidth.coerceAtLeast(0), srcHeight.coerceAtLeast(0))
    }
    val srcRatio = srcWidth.toFloat() / srcHeight.toFloat()
    val dstRatio = dstWidth / dstHeight
    return if (srcRatio > dstRatio) {
        val cropW = (srcHeight * dstRatio).roundToInt().coerceIn(1, srcWidth)
        val left = ((srcWidth - cropW) / 2f).roundToInt().coerceAtLeast(0)
        StampCropRect(left, 0, (left + cropW).coerceAtMost(srcWidth), srcHeight)
    } else {
        val cropH = (srcWidth / dstRatio).roundToInt().coerceIn(1, srcHeight)
        val top = ((srcHeight - cropH) / 2f).roundToInt().coerceAtLeast(0)
        StampCropRect(0, top, srcWidth, (top + cropH).coerceAtMost(srcHeight))
    }
}

/** Decode local photo upright using EXIF orientation and bounded sampling to avoid OOMs. */
fun decodeOrientedStampBitmap(path: String, maxDimPx: Int = 1440): Bitmap? = runCatching {
    val file = File(path)
    if (!file.exists() || file.length() == 0L) return@runCatching null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

    var sample = 1
    while (bounds.outWidth / sample > maxDimPx || bounds.outHeight / sample > maxDimPx) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = BitmapFactory.decodeFile(path, decodeOpts) ?: return@runCatching null

    val orientation = runCatching {
        ExifInterface(path).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.preScale(-1f, 1f)
        }
        else -> return@runCatching raw
    }

    val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    if (rotated != raw) raw.recycle()
    rotated
}.getOrNull()

suspend fun renderAndSaveStampBitmap(
    stampStore: SessionStampStore,
    record: SessionStampRecord,
    style: StampTemplateStyle = StampTemplateStyle.safeParse(record.templateStyle),
    format: StampAspectFormat = StampAspectFormat.safeParse(record.aspectFormat)
): File? = withContext(Dispatchers.IO) {
    runCatching {
        val w = format.widthPx
        val h = format.heightPx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        val photo = record.photoPath?.let { decodeOrientedStampBitmap(it, maxDimPx = 1600) }

        try {
            when (style) {
                StampTemplateStyle.GLASS_OVERLAY -> drawGlassOverlayCard(c, w, h, format, record, photo)
                StampTemplateStyle.MINIMAL_EDITORIAL -> drawMinimalEditorialCard(c, w, h, format, record, photo)
                StampTemplateStyle.BOTANICAL_FILM -> drawBotanicalFilmCard(c, w, h, format, record, photo)
            }
        } finally {
            photo?.recycle()
        }

        val suffix = "${style.name.lowercase()}_${format.shortLabel.replace(':', 'x')}"
        val outFile = stampStore.newExportedCardFile(record.stampCode, suffix)
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
        }
        bmp.recycle()
        outFile
    }.getOrNull()
}

private fun drawGlassOverlayCard(
    c: AndroidCanvas,
    w: Int,
    h: Int,
    format: StampAspectFormat,
    record: SessionStampRecord,
    photo: Bitmap?
) {
    val isStory = format == StampAspectFormat.STORY_9_16
    val fullRect = RectF(0f, 0f, w.toFloat(), h.toFloat())

    if (photo != null) {
        drawCroppedBitmap(c, photo, fullRect, 0f)
        // Soft top & rich bottom gradient scrim for legible frosted typography
        val topScrim = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.28f,
                AndroidColor.argb(145, 11, 16, 15),
                AndroidColor.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h * 0.28f, topScrim)

        val bottomScrim = Paint().apply {
            shader = LinearGradient(
                0f, h * 0.36f, 0f, h.toFloat(),
                AndroidColor.TRANSPARENT,
                AndroidColor.argb(215, 10, 15, 13),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, h * 0.36f, w.toFloat(), h.toFloat(), bottomScrim)
    } else {
        drawBotanicalBackdrop(c, w, h, seed = record.stampCode.hashCode())
    }

    val padX = if (isStory) 72f else 64f
    val topY = if (isStory) 118f else 76f

    // Top masthead
    val wordmarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(242, 244, 246, 242)
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textSize = if (isStory) 56f else 48f
    }
    c.drawText("Cadence", padX, topY, wordmarkPaint)

    val pillText = "${record.stampCode} · ${DateUtils.formatStampDate(record.dateKey)}"
    val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(235, 226, 238, 231)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 24f
    }
    val pillW = pillTextPaint.measureText(pillText) + 44f
    val pillH = 54f
    val pillRect = RectF(w - padX - pillW, topY - 40f, w - padX, topY - 40f + pillH)
    c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(72, 17, 25, 22)
    })
    c.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(80, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    })
    c.drawText(pillText, pillRect.left + 22f, pillRect.centerY() + 8f, pillTextPaint)

    // Bottom frosted glass overlay card
    val cardH = if (isStory) 620f else 490f
    val bottomMargin = if (isStory) 112f else 64f
    val cardRect = RectF(padX, h - bottomMargin - cardH, w - padX, h - bottomMargin)

    c.drawRoundRect(cardRect, 44f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(if (photo != null) 142 else 112, 16, 24, 21)
    })
    c.drawRoundRect(cardRect, 44f, 44f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(78, 224, 239, 231)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    })

    val innerL = cardRect.left + 54f
    val innerR = cardRect.right - 54f
    var cursorY = cardRect.top + if (isStory) 78f else 66f

    // Subject eyebrow tag
    val tagText = record.activityCategory.uppercase()
    val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#8ED0B0")
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = if (isStory) 26f else 24f
        letterSpacing = 0.14f
    }
    c.drawText(tagText, innerL, cursorY, tagPaint)

    val timeStr = DateUtils.formatTimestampTime(record.completedAtEpochMs)
    val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(190, 229, 237, 232)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = 24f
        textAlign = Paint.Align.RIGHT
    }
    c.drawText(timeStr, innerR, cursorY, timePaint)

    // Hero Duration
    cursorY += if (isStory) 148f else 120f
    val heroPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#F7FAF7")
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = if (isStory) 142f else 114f
    }
    c.drawText(DateUtils.formatDuration(record.durationMinutes), innerL, cursorY, heroPaint)

    val heroLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(185, 220, 232, 225)
        typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        textSize = if (isStory) 34f else 28f
    }
    cursorY += if (isStory) 56f else 44f
    c.drawText("Deep focus completed", innerL, cursorY, heroLabel)

    // Optional caption (wrapped max 2 lines)
    if (record.description.isNotBlank()) {
        cursorY += if (isStory) 62f else 48f
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(228, 240, 244, 241)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = if (isStory) 31f else 27f
        }
        val lines = wrapText(record.description.trim(), captionPaint, innerR - innerL, maxLines = 2)
        lines.forEachIndexed { idx, line ->
            c.drawText(line, innerL, cursorY + idx * 40f, captionPaint)
        }
    }

    // Divider line before 3-stat strip
    val divY = cardRect.bottom - if (isStory) 156f else 132f
    c.drawLine(innerL, divY, innerR, divY, Paint().apply {
        color = AndroidColor.argb(66, 225, 240, 232)
        strokeWidth = 2f
    })

    // 3-stat strip: Streak / XP / Urges Resisted
    val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#F5F9F6")
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = if (isStory) 42f else 36f
    }
    val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(175, 212, 226, 218)
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textSize = 23f
    }
    val colW = (innerR - innerL) / 3f
    val stats = listOf(
        "${record.streakDays.coerceAtLeast(0)}d" to "STREAK",
        "+${record.xpEarned.coerceAtLeast(0)}" to "XP EARNED",
        "${record.urgesResisted.coerceAtLeast(0)}" to "URGES PAUSED"
    )
    stats.forEachIndexed { i, (valText, lblText) ->
        val x = innerL + colW * i
        if (i > 0) {
            c.drawLine(x - 20f, divY + 26f, x - 20f, cardRect.bottom - 34f, Paint().apply {
                color = AndroidColor.argb(46, 225, 240, 232)
                strokeWidth = 2f
            })
        }
        val textX = if (i == 0) x else x + 8f
        c.drawText(valText, textX, divY + if (isStory) 76f else 62f, statValPaint)
        c.drawText(lblText, textX, divY + if (isStory) 114f else 98f, statLabelPaint)
    }
}

private fun drawMinimalEditorialCard(
    c: AndroidCanvas,
    w: Int,
    h: Int,
    format: StampAspectFormat,
    record: SessionStampRecord,
    photo: Bitmap?
) {
    val isStory = format == StampAspectFormat.STORY_9_16
    val paperBg = AndroidColor.parseColor("#F4EFE4")
    val plateBg = AndroidColor.parseColor("#EAE3D3")
    val ink = AndroidColor.parseColor("#1A1D19")
    val muted = AndroidColor.parseColor("#65635B")
    val forest = AndroidColor.parseColor("#2D5A44")
    val ruleColor = AndroidColor.parseColor("#D0C8B8")

    c.drawColor(paperBg)

    val outerMargin = if (isStory) 56f else 44f
    val borderRect = RectF(outerMargin, outerMargin, w - outerMargin, h - outerMargin)
    c.drawRoundRect(borderRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ruleColor
        style = Paint.Style.STROKE
        strokeWidth = 3f
    })

    val padX = outerMargin + if (isStory) 58f else 50f
    val rightX = w - padX
    val rulePaint = Paint().apply { color = ruleColor; strokeWidth = 2.5f }

    // Masthead
    val mastY = outerMargin + if (isStory) 114f else 84f
    c.drawText("Cadence", padX, mastY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textSize = if (isStory) 66f else 52f
    })
    val codePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = forest
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = if (isStory) 28f else 24f
        textAlign = Paint.Align.RIGHT
    }
    c.drawText(record.stampCode, rightX, mastY - 12f, codePaint)
    val subMastPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = muted
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = 21f
        textAlign = Paint.Align.RIGHT
    }
    c.drawText("SESSION STAMP", rightX, mastY + 20f, subMastPaint)

    val topRuleY = mastY + if (isStory) 54f else 38f
    c.drawLine(padX, topRuleY, rightX, topRuleY, rulePaint)

    // Photo or calm duration plate
    val plateTop = topRuleY + if (isStory) 48f else 34f
    val plateHeight = if (isStory) 820f else 430f
    val plateRect = RectF(padX, plateTop, rightX, plateTop + plateHeight)

    if (photo != null) {
        drawCroppedBitmap(c, photo, plateRect, 8f)
    } else {
        c.drawRoundRect(plateRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = plateBg })
        // Subtle editorial concentric arc watermark
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(36, 45, 90, 68)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val radius = min(plateRect.width(), plateRect.height()) * 0.34f
        c.drawCircle(plateRect.centerX(), plateRect.centerY(), radius, arcPaint)
        c.drawCircle(plateRect.centerX(), plateRect.centerY(), radius * 0.72f, arcPaint)

        val durPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = forest
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = if (isStory) 144f else 112f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(
            DateUtils.formatDuration(record.durationMinutes),
            plateRect.centerX(),
            plateRect.centerY() + (if (isStory) 44f else 36f),
            durPaint
        )
        c.drawText(
            "DEEP FOCUS",
            plateRect.centerX(),
            plateRect.centerY() + (if (isStory) 98f else 82f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                textSize = 24f
                letterSpacing = 0.18f
                textAlign = Paint.Align.CENTER
            }
        )
    }

    // Subject & caption
    var cursorY = plateRect.bottom + if (isStory) 114f else 78f
    c.drawText(record.activityCategory, padX, cursorY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textSize = if (isStory) 76f else 58f
    })

    if (photo != null) {
        c.drawText(
            DateUtils.formatDuration(record.durationMinutes),
            rightX,
            cursorY - 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = forest
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = if (isStory) 50f else 42f
                textAlign = Paint.Align.RIGHT
            }
        )
    }

    if (record.description.isNotBlank()) {
        cursorY += if (isStory) 62f else 44f
        val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textSize = if (isStory) 36f else 28f
        }
        val lines = wrapText(record.description.trim(), descPaint, rightX - padX, maxLines = 2)
        lines.forEachIndexed { idx, line ->
            c.drawText(line, padX, cursorY + idx * (if (isStory) 48f else 38f), descPaint)
        }
    }

    // Bottom ruled stats ledger
    val ledgerTop = h - outerMargin - if (isStory) 368f else 224f
    c.drawLine(padX, ledgerTop, rightX, ledgerTop, rulePaint)

    val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = muted
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = 21f
        letterSpacing = 0.08f
    }
    val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = if (isStory) 44f else 34f
    }
    val forestValPaint = Paint(valPaint).apply { color = forest }

    val statCols = (rightX - padX) / 4f
    val row1Y = ledgerTop + if (isStory) 58f else 44f
    val metrics = listOf(
        Triple("DURATION", DateUtils.formatDuration(record.durationMinutes), forestValPaint),
        Triple("STREAK", "${record.streakDays.coerceAtLeast(0)}d", valPaint),
        Triple("XP", "+${record.xpEarned.coerceAtLeast(0)}", valPaint),
        Triple("URGES", "${record.urgesResisted.coerceAtLeast(0)}", valPaint)
    )
    metrics.forEachIndexed { i, (label, value, p) ->
        val x = padX + statCols * i
        c.drawText(label, x, row1Y, lblPaint)
        c.drawText(value, x, row1Y + if (isStory) 58f else 46f, p)
    }

    val footerRuleY = ledgerTop + if (isStory) 168f else 122f
    c.drawLine(padX, footerRuleY, rightX, footerRuleY, rulePaint)

    val footerY = footerRuleY + if (isStory) 72f else 54f
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = muted
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = 24f
    }
    c.drawText(DateUtils.formatStampDate(record.dateKey), padX, footerY, footerPaint)
    val timeTxt = DateUtils.formatTimestampTime(record.completedAtEpochMs)
    footerPaint.textAlign = Paint.Align.RIGHT
    c.drawText(timeTxt, rightX, footerY, footerPaint)
}

private fun drawBotanicalFilmCard(
    c: AndroidCanvas,
    w: Int,
    h: Int,
    format: StampAspectFormat,
    record: SessionStampRecord,
    photo: Bitmap?
) {
    val isStory = format == StampAspectFormat.STORY_9_16
    val outerSage = AndroidColor.parseColor("#E3E8E1")
    val filmPaper = AndroidColor.parseColor("#FAF8F2")
    val ink = AndroidColor.parseColor("#1B211C")
    val muted = AndroidColor.parseColor("#636B64")
    val forest = AndroidColor.parseColor("#2D6A52")
    val badgeBg = AndroidColor.parseColor("#EAF1EC")

    c.drawColor(outerSage)

    // Soft botanical corner arcs on outer mat
    val matArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(42, 45, 106, 82)
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    c.drawCircle(w * 0.92f, h * 0.08f, 260f, matArcPaint)
    c.drawCircle(w * 0.08f, h * 0.94f, 300f, matArcPaint)

    // Instant film frame dimensions
    val frameLeft = if (isStory) 84f else 90f
    val frameTop = if (isStory) 148f else 68f
    val frameRight = w - frameLeft
    val frameBottom = h - if (isStory) 152f else 68f
    val frameRect = RectF(frameLeft, frameTop, frameRight, frameBottom)

    // Grounded subtle shadow under frame
    c.drawRoundRect(
        RectF(frameRect.left + 8f, frameRect.top + 18f, frameRect.right + 8f, frameRect.bottom + 18f),
        22f, 22f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(30, 20, 32, 26) }
    )
    c.drawRoundRect(frameRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = filmPaper })
    c.drawRoundRect(frameRect, 22f, 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#D8DDD6")
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    })

    val inset = if (isStory) 50f else 42f
    val photoH = if (isStory) 1010f else 560f
    val photoRect = RectF(
        frameRect.left + inset,
        frameRect.top + inset,
        frameRect.right - inset,
        frameRect.top + inset + photoH
    )

    if (photo != null) {
        drawCroppedBitmap(c, photo, photoRect, 14f)
        // Small translucent corner film badge with duration
        val badgeW = 240f
        val badgeH = 74f
        val bRect = RectF(photoRect.left + 26f, photoRect.bottom - 26f - badgeH, photoRect.left + 26f + badgeW, photoRect.bottom - 26f)
        c.drawRoundRect(bRect, 37f, 37f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(180, 17, 25, 22)
        })
        c.drawText(
            DateUtils.formatDuration(record.durationMinutes),
            bRect.centerX(),
            bRect.centerY() + 14f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.parseColor("#F5F9F6")
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = 38f
                textAlign = Paint.Align.CENTER
            }
        )
    } else {
        drawBotanicalPlate(c, photoRect, record)
    }

    // Bottom film margin
    val textL = frameRect.left + inset
    val textR = frameRect.right - inset
    var cursorY = photoRect.bottom + if (isStory) 88f else 66f

    c.drawText(record.activityCategory, textL, cursorY, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        textSize = if (isStory) 68f else 52f
    })
    c.drawText(
        "Cadence",
        textR,
        cursorY - 8f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = forest
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textSize = if (isStory) 36f else 30f
            textAlign = Paint.Align.RIGHT
        }
    )

    if (record.description.isNotBlank()) {
        cursorY += if (isStory) 56f else 42f
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textSize = if (isStory) 31f else 25f
        }
        val lines = wrapText(record.description.trim(), notePaint, textR - textL, maxLines = 2)
        lines.forEachIndexed { i, line ->
            c.drawText(line, textL, cursorY + i * 38f, notePaint)
        }
    }

    // Quiet metric pills row near bottom of film frame
    val pillRowY = frameRect.bottom - if (isStory) 190f else 132f
    val pills = listOf(
        DateUtils.formatDuration(record.durationMinutes),
        "${record.streakDays.coerceAtLeast(0)}d streak",
        "+${record.xpEarned.coerceAtLeast(0)} XP",
        "${record.urgesResisted.coerceAtLeast(0)} urged"
    )
    val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = forest
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = if (isStory) 24f else 21f
    }
    val pillFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBg }
    var px = textL
    val ph = if (isStory) 54f else 46f
    pills.forEach { label ->
        val pw = pillTextPaint.measureText(label) + (if (isStory) 38f else 30f)
        if (px + pw <= textR + 8f) {
            c.drawRoundRect(RectF(px, pillRowY, px + pw, pillRowY + ph), ph / 2f, ph / 2f, pillFillPaint)
            c.drawText(label, px + (if (isStory) 19f else 15f), pillRowY + ph / 2f + 8f, pillTextPaint)
            px += pw + 12f
        }
    }

    // Stamp signature line
    val sigY = frameRect.bottom - if (isStory) 58f else 40f
    val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = muted
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        textSize = if (isStory) 24f else 21f
    }
    c.drawText("${DateUtils.formatStampDate(record.dateKey)} · ${DateUtils.formatTimestampTime(record.completedAtEpochMs)}", textL, sigY, sigPaint)
    sigPaint.textAlign = Paint.Align.RIGHT
    c.drawText(record.stampCode, textR, sigY, sigPaint)
}

private fun drawBotanicalBackdrop(c: AndroidCanvas, w: Int, h: Int, seed: Int) {
    val bgPaint = Paint().apply {
        shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(
                AndroidColor.parseColor("#0D1C17"),
                AndroidColor.parseColor("#1B3F31"),
                AndroidColor.parseColor("#12241E")
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val shift = (abs(seed) % 100) / 100f
    val glow = Paint().apply {
        shader = RadialGradient(
            w * (0.28f + shift * 0.4f),
            h * 0.34f,
            w * 0.72f,
            AndroidColor.argb(95, 125, 194, 162),
            AndroidColor.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)

    // Delicate orbital cadence rings
    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(40, 210, 236, 224)
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    c.drawCircle(w * 0.5f, h * 0.36f, w * 0.34f, ringPaint)
    c.drawCircle(w * 0.5f, h * 0.36f, w * 0.25f, ringPaint)
    c.drawCircle(w * 0.5f, h * 0.36f, w * 0.16f, ringPaint)
}

private fun drawBotanicalPlate(c: AndroidCanvas, rect: RectF, record: SessionStampRecord) {
    val path = Path().apply { addRoundRect(rect, 14f, 14f, Path.Direction.CW) }
    c.save()
    c.clipPath(path)

    val bg = Paint().apply {
        shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            AndroidColor.parseColor("#234739"),
            AndroidColor.parseColor("#13261F"),
            Shader.TileMode.CLAMP
        )
    }
    c.drawRect(rect, bg)

    val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(46, 178, 220, 198)
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    val cx = rect.centerX()
    val cy = rect.centerY()
    val r = min(rect.width(), rect.height()) * 0.36f
    c.drawCircle(cx, cy, r, ringPaint)
    c.drawCircle(cx, cy, r * 0.7f, ringPaint)

    c.drawText(
        DateUtils.formatDuration(record.durationMinutes),
        cx,
        cy + 36f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F2F7F4")
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = 128f
            textAlign = Paint.Align.CENTER
        }
    )
    c.drawText(
        "QUIET FOCUS",
        cx,
        cy + 92f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#9CCBB5")
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            textSize = 24f
            letterSpacing = 0.2f
            textAlign = Paint.Align.CENTER
        }
    )
    c.restore()
}

private fun drawCroppedBitmap(
    c: AndroidCanvas,
    photo: Bitmap,
    dst: RectF,
    cornerRadius: Float
) {
    val crop = computeCenterCropSrcRect(photo.width, photo.height, dst.width(), dst.height())
    val srcRect = Rect(crop.left, crop.top, crop.right, crop.bottom)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    if (cornerRadius > 0f) {
        val clipPath = Path().apply { addRoundRect(dst, cornerRadius, cornerRadius, Path.Direction.CW) }
        c.save()
        c.clipPath(clipPath)
        c.drawBitmap(photo, srcRect, dst, paint)
        c.restore()
    } else {
        c.drawBitmap(photo, srcRect, dst, paint)
    }
}

private fun wrapText(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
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
    if (current.isNotEmpty() && lines.size < maxLines) {
        lines.add(current)
    }
    if (lines.size == maxLines && lines.joinToString(" ").length < text.length) {
        val last = lines.last()
        var trimmed = last
        while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        lines[lines.lastIndex] = "$trimmed…"
    }
    return lines
}

fun shareStampFile(context: Context, file: File, stampCode: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Cadence Session Stamp · $stampCode")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Session Stamp"))
    }
}

suspend fun saveStampToGallery(context: Context, file: File, displayName: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Cadence")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }
