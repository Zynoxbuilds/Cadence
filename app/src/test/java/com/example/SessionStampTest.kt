package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SessionStampRecord
import com.example.data.SessionStampStore
import com.example.data.StampAspectFormat
import com.example.data.StampTemplateStyle
import com.example.ui.components.computeCenterCropSrcRect
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SessionStampTest {

    @Test
    fun templateAndAspectSafeParseFallBackCleanly() {
        assertEquals(StampTemplateStyle.GLASS_OVERLAY, StampTemplateStyle.safeParse(null))
        assertEquals(StampTemplateStyle.GLASS_OVERLAY, StampTemplateStyle.safeParse("UNKNOWN"))
        assertEquals(StampTemplateStyle.MINIMAL_EDITORIAL, StampTemplateStyle.safeParse("minimal_editorial"))
        assertEquals(StampTemplateStyle.BOTANICAL_FILM, StampTemplateStyle.safeParse("BOTANICAL_FILM"))

        assertEquals(StampAspectFormat.STORY_9_16, StampAspectFormat.safeParse(null))
        assertEquals(StampAspectFormat.STORY_9_16, StampAspectFormat.safeParse("4:5"))
        assertEquals(StampAspectFormat.SQUARE_1_1, StampAspectFormat.safeParse("square_1_1"))
        assertEquals(1080, StampAspectFormat.STORY_9_16.widthPx)
        assertEquals(1920, StampAspectFormat.STORY_9_16.heightPx)
        assertEquals(1080, StampAspectFormat.SQUARE_1_1.widthPx)
        assertEquals(1080, StampAspectFormat.SQUARE_1_1.heightPx)
    }

    @Test
    fun centerCropMathHandlesLandscapePortraitAndSquare() {
        // Wide landscape photo into 9:16 story -> crops horizontally, keeps full height
        val wideToStory = computeCenterCropSrcRect(srcWidth = 2000, srcHeight = 1000, dstWidth = 1080f, dstHeight = 1920f)
        assertEquals(0, wideToStory.top)
        assertEquals(1000, wideToStory.bottom)
        assertTrue(wideToStory.left > 0)
        assertTrue(wideToStory.width < 2000)

        // Tall portrait photo into 1:1 square -> crops vertically, keeps full width
        val tallToSquare = computeCenterCropSrcRect(srcWidth = 1000, srcHeight = 2000, dstWidth = 1080f, dstHeight = 1080f)
        assertEquals(0, tallToSquare.left)
        assertEquals(1000, tallToSquare.right)
        assertEquals(500, tallToSquare.top)
        assertEquals(1500, tallToSquare.bottom)
        assertEquals(1000, tallToSquare.width)
        assertEquals(1000, tallToSquare.height)

        // Matching square -> exact full frame
        val exact = computeCenterCropSrcRect(srcWidth = 800, srcHeight = 800, dstWidth = 1080f, dstHeight = 1080f)
        assertEquals(0, exact.left)
        assertEquals(0, exact.top)
        assertEquals(800, exact.right)
        assertEquals(800, exact.bottom)
    }

    @Test
    fun storeReadsLegacyEightFieldRecordsAndRoundTripsExtendedFields() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stampsDir = File(context.filesDir, "stamps").apply { mkdirs() }
        val indexFile = File(stampsDir, "stamps_index.json")

        // Write legacy 8-field JSON record
        val legacyArr = JSONArray().put(
            JSONObject().apply {
                put("stampCode", "CAD-LEGACY-01")
                put("dateKey", "2026-12-20")
                put("activityCategory", "Reading")
                put("description", "Old chapter")
                put("durationMinutes", 40)
                put("completedAtEpochMs", 1734700000000L)
                put("photoPath", "")
                put("exportedCardPath", "")
            }
        )
        indexFile.writeText(legacyArr.toString())

        val store = SessionStampStore(context)
        store.load()
        val loadedLegacy = store.stamps.value.first { it.stampCode == "CAD-LEGACY-01" }
        assertEquals(0, loadedLegacy.streakDays)
        assertEquals(0, loadedLegacy.xpEarned)
        assertEquals(0, loadedLegacy.urgesResisted)
        assertEquals(StampTemplateStyle.GLASS_OVERLAY.name, loadedLegacy.templateStyle)
        assertEquals(StampAspectFormat.STORY_9_16.name, loadedLegacy.aspectFormat)

        // Save extended 13-field record and verify round-trip
        val extended = SessionStampRecord(
            stampCode = "CAD-NEW-99",
            dateKey = "2026-12-26",
            activityCategory = "Study",
            description = "Sunrise calculus",
            durationMinutes = 50,
            completedAtEpochMs = 1735200000000L,
            streakDays = 7,
            xpEarned = 145,
            urgesResisted = 3,
            templateStyle = StampTemplateStyle.BOTANICAL_FILM.name,
            aspectFormat = StampAspectFormat.SQUARE_1_1.name
        )
        store.saveStamp(extended)
        store.load()
        val reloaded = store.stamps.value.first { it.stampCode == "CAD-NEW-99" }
        assertEquals(7, reloaded.streakDays)
        assertEquals(145, reloaded.xpEarned)
        assertEquals(3, reloaded.urgesResisted)
        assertEquals(StampTemplateStyle.BOTANICAL_FILM.name, reloaded.templateStyle)
        assertEquals(StampAspectFormat.SQUARE_1_1.name, reloaded.aspectFormat)

        // Suffixed export file creation and cleanup on delete
        val variant = store.newExportedCardFile("CAD-NEW-99", "botanical_film_1x1")
        variant.writeText("png")
        assertTrue(variant.exists())
        store.deleteStamp("CAD-NEW-99")
        assertFalse(variant.exists())
    }
}
