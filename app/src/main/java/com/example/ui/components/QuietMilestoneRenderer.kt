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
import android.net.Uri
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.SessionStampStore
import com.example.data.StampAspectFormat
import com.example.domain.MilestoneAccent
import com.example.domain.QuietMilestone
import com.example.domain.TrustCenterContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Off-thread high-resolution PNG renderer for Quiet Milestone Keepsake cards
 * in Instagram Story 9:16 (1080×1920) and Square 1:1 (1080×1080) formats.
 */
suspend fun renderQuietMilestoneKeepsake(
    stampStore: SessionStampStore,
    milestone: QuietMilestone,
    format: StampAspectFormat,
    dateLabel: String
): File? = withContext(Dispatchers.IO) {
    runCatching {
        val w = format.widthPx
        val h = format.heightPx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        drawQuietMilestonePoster(c, w, h, format, milestone, dateLabel)

        val safeId = milestone.id.replace(Regex("[^0-9a-zA-Z_-]"), "")
        val suffix = "${format.shortLabel.replace(':', 'x')}_milestone"
        val outFile = stampStore.newExportedCardFile("milestone_$safeId", suffix)
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
        }
        bmp.recycle()
        outFile
    }.getOrNull()
}

fun shareQuietMilestoneFile(
    context: Context,
    file: File,
    milestone: QuietMilestone,
    onError: (String) -> Unit
) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, milestone.shareCaption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Milestone Keepsake"))
    }.onFailure {
        onError("Unable to open the share sheet right now.")
    }
}

fun openMilestoneFeedbackEmail(
    context: Context,
    milestone: QuietMilestone,
    onUnavailable: (String) -> Unit
) {
    val body = buildString {
        appendLine(
            TrustCenterContent.buildFeedbackMailBody(
                appVersion = BuildConfig.VERSION_NAME,
                sdkInt = Build.VERSION.SDK_INT,
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty()
            )
        )
        appendLine("Milestone reached: ${milestone.eyebrow} (${milestone.headline})")
    }
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(TrustCenterContent.SUPPORT_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, "Cadence Feedback · ${milestone.eyebrow}")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        onUnavailable("No email app found. You can write to ${TrustCenterContent.SUPPORT_EMAIL}.")
    }
}

private fun accentColorArgb(accent: MilestoneAccent): Int = when (accent) {
    MilestoneAccent.EMERALD -> AndroidColor.parseColor("#8ED4B0")
    MilestoneAccent.GOLD -> AndroidColor.parseColor("#E6C58B")
    MilestoneAccent.SLATE_BLUE -> AndroidColor.parseColor("#9DC5E0")
}

private fun accentGlowArgb(accent: MilestoneAccent): Int = when (accent) {
    MilestoneAccent.EMERALD -> AndroidColor.argb(102, 118, 198, 158)
    MilestoneAccent.GOLD -> AndroidColor.argb(100, 219, 184, 118)
    MilestoneAccent.SLATE_BLUE -> AndroidColor.argb(100, 126, 174, 210)
}

private fun drawQuietMilestonePoster(
    c: AndroidCanvas,
    w: Int,
    h: Int,
    format: StampAspectFormat,
    milestone: QuietMilestone,
    dateLabel: String
) {
    val isStory = format == StampAspectFormat.STORY_9_16
    val accent = accentColorArgb(milestone.accent)
    val ivory = AndroidColor.parseColor("#F5F2EA")
    val softIvory = AndroidColor.argb(205, 232, 237, 232)
    val mutedIvory = AndroidColor.argb(148, 206, 217, 210)

    // Nocturnal botanical gradient backdrop matching Weekly Recap posters
    c.drawRect(
        0f, 0f, w.toFloat(), h.toFloat(),
        Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    AndroidColor.parseColor("#0D1915"),
                    AndroidColor.parseColor("#183228"),
                    AndroidColor.parseColor("#0F1D1A")
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    )

    // Soft radial halo behind hero emblem
    val cx = w * 0.5f
    val cy = if (isStory) h * 0.40f else h * 0.42f
    val glowRadius = min(w, h) * 0.56f
    c.drawRect(
        0f, 0f, w.toFloat(), h.toFloat(),
        Paint().apply {
            shader = RadialGradient(
                cx, cy, glowRadius,
                intArrayOf(accentGlowArgb(milestone.accent), AndroidColor.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    )

    // Fine stationery inner border
    val inset = w * 0.065f
    c.drawRoundRect(
        RectF(inset, inset, w - inset, h - inset),
        34f, 34f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = AndroidColor.argb(46, 245, 242, 234)
        }
    )

    // Top wordmark
    val wordmarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = softIvory
        textSize = if (isStory) 36f else 30f
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.22f
    }
    c.drawText("CADENCE", cx, if (isStory) h * 0.12f else h * 0.145f, wordmarkPaint)

    // Eyebrow pill
    val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        textSize = if (isStory) 28f else 24f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.18f
    }
    val pillY = if (isStory) h * 0.185f else h * 0.22f
    val pillW = (eyebrowPaint.measureText(milestone.eyebrow) + 76f).coerceAtLeast(240f)
    val pillH = if (isStory) 62f else 54f
    val pillRect = RectF(cx - pillW / 2f, pillY - pillH / 2f, cx + pillW / 2f, pillY + pillH / 2f)
    c.drawRoundRect(
        pillRect,
        pillH / 2f, pillH / 2f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(38, 255, 255, 255) }
    )
    c.drawRoundRect(
        pillRect,
        pillH / 2f, pillH / 2f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = accent
            alpha = 115
        }
    )
    val fm = eyebrowPaint.fontMetrics
    c.drawText(milestone.eyebrow, cx, pillY - (fm.ascent + fm.descent) / 2f, eyebrowPaint)

    // Cadence signature open ring crest around hero figure
    val ringR = if (isStory) w * 0.24f else w * 0.175f
    val ringRect = RectF(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
    c.drawCircle(
        cx, cy, ringR * 1.16f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = accent
            alpha = 46
        }
    )
    c.drawArc(
        ringRect,
        -50f,
        295f,
        false,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (isStory) 16f else 13f
            strokeCap = Paint.Cap.ROUND
            color = accent
        }
    )
    // Rhythm beat dot at ring opening
    val dotAngle = Math.toRadians(-72.0)
    val dotX = cx + (ringR * kotlin.math.cos(dotAngle)).toFloat()
    val dotY = cy + (ringR * kotlin.math.sin(dotAngle)).toFloat()
    c.drawCircle(
        dotX, dotY, if (isStory) 14f else 11f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
    )

    // Subtle botanical leaf pair at the base of the ring
    val leafBaseY = cy + ringR + (if (isStory) 26f else 18f)
    val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        alpha = 165
        style = Paint.Style.STROKE
        strokeWidth = 3f
        strokeCap = Paint.Cap.ROUND
    }
    val leftLeaf = Path().apply {
        moveTo(cx, leafBaseY)
        quadTo(cx - 24f, leafBaseY - 14f, cx - 34f, leafBaseY - 2f)
        quadTo(cx - 18f, leafBaseY + 10f, cx, leafBaseY)
    }
    val rightLeaf = Path().apply {
        moveTo(cx, leafBaseY)
        quadTo(cx + 24f, leafBaseY - 14f, cx + 34f, leafBaseY - 2f)
        quadTo(cx + 18f, leafBaseY + 10f, cx, leafBaseY)
    }
    c.drawPath(leftLeaf, leafPaint)
    c.drawPath(rightLeaf, leafPaint)

    // Hero numeral inside the crest
    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ivory
        textSize = if (isStory) 196f else 136f
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    val numFm = numPaint.fontMetrics
    c.drawText(
        milestone.heroValue,
        cx,
        cy - (numFm.ascent + numFm.descent) / 2f - (if (isStory) 16f else 10f),
        numPaint
    )
    val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = softIvory
        textSize = if (isStory) 38f else 28f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.08f
    }
    c.drawText(milestone.heroUnit.uppercase(), cx, cy + (if (isStory) 94f else 68f), unitPaint)

    // Headline
    val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ivory
        textSize = if (isStory) 66f else 50f
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    val headlineY = if (isStory) h * 0.635f else h * 0.695f
    c.drawText(milestone.headline, cx, headlineY, headlinePaint)

    // Wrapped reflection copy
    val textWidth = (w * 0.74f).toInt()
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = softIvory
        textSize = if (isStory) 36f else 26f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val layout = StaticLayout.Builder.obtain(
        milestone.reflection,
        0,
        milestone.reflection.length,
        bodyPaint,
        textWidth
    )
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(6f, 1.18f)
        .build()

    c.save()
    c.translate((w - textWidth) / 2f, headlineY + (if (isStory) 48f else 34f))
    layout.draw(c)
    c.restore()

    // Footer rule & date stamp
    val footerY = if (isStory) h * 0.895f else h * 0.89f
    c.drawLine(
        w * 0.28f, footerY - 36f, w * 0.72f, footerY - 36f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.argb(60, 245, 242, 234)
            strokeWidth = 1.5f
        }
    )
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mutedIvory
        textSize = if (isStory) 27f else 22f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.08f
    }
    c.drawText("$dateLabel · Quiet focus rhythm", cx, footerY, footerPaint)
}
