package com.example

import com.example.data.FeedGuardTarget
import com.example.system.CadenceBudgetWidgetProvider
import com.example.system.FeedGuardRules
import com.example.system.OemReliabilityHelper
import com.example.ui.components.DialMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class RenovationDomainTest {

    @Test
    fun feedGuardDetectsYouTubeShortsAndIgnoresSearch() {
        val enabled = setOf(FeedGuardTarget.YOUTUBE_SHORTS)

        val hit = FeedGuardRules.isShortFormFeedDetected(
            pkg = FeedGuardRules.PKG_YOUTUBE,
            className = "com.google.android.apps.youtube.app.watchwhile.WatchWhileActivity",
            resourceIds = listOf("com.google.android.youtube:id/reel_player_page_container"),
            enabledTargets = enabled
        )
        assertEquals(FeedGuardTarget.YOUTUBE_SHORTS, hit)

        val searchSafe = FeedGuardRules.isShortFormFeedDetected(
            pkg = FeedGuardRules.PKG_YOUTUBE,
            className = "com.google.android.apps.youtube.app.watchwhile.WatchWhileActivity",
            resourceIds = listOf(
                "com.google.android.youtube:id/search_edit_text",
                "com.google.android.youtube:id/reel_player_page_container"
            ),
            enabledTargets = enabled
        )
        assertNull(searchSafe)
    }

    @Test
    fun feedGuardDetectsInstagramReelsAndKeepsDmsSafe() {
        val enabled = setOf(FeedGuardTarget.INSTAGRAM_REELS)

        val reelsHit = FeedGuardRules.isShortFormFeedDetected(
            pkg = FeedGuardRules.PKG_INSTAGRAM,
            className = "com.instagram.clips.intf.ClipsViewerFragment",
            resourceIds = emptyList(),
            enabledTargets = enabled
        )
        assertEquals(FeedGuardTarget.INSTAGRAM_REELS, reelsHit)

        val dmSafe = FeedGuardRules.isShortFormFeedDetected(
            pkg = FeedGuardRules.PKG_INSTAGRAM,
            className = "com.instagram.direct.fragment.thread.DirectThreadFragment",
            resourceIds = listOf("com.instagram.android:id/direct_thread_container"),
            enabledTargets = enabled
        )
        assertNull(dmSafe)
    }

    @Test
    fun feedGuardDetectsFacebookAndSnapchatWhenEnabledOnly() {
        val fbHit = FeedGuardRules.isShortFormFeedDetected(
            pkg = FeedGuardRules.PKG_FACEBOOK,
            className = "com.facebook.fbshorts.FbShortsActivity",
            resourceIds = emptyList(),
            enabledTargets = setOf(FeedGuardTarget.FACEBOOK_REELS)
        )
        assertEquals(FeedGuardTarget.FACEBOOK_REELS, fbHit)

        val disabledSnap = FeedGuardRules.isShortFormFeedDetected(
            pkg = FeedGuardRules.PKG_SNAPCHAT,
            className = "com.snapchat.android.SpotlightActivity",
            resourceIds = listOf("com.snapchat.android:id/spotlight_player"),
            enabledTargets = setOf(FeedGuardTarget.FACEBOOK_REELS)
        )
        assertNull(disabledSnap)

        val snapHit = FeedGuardRules.isShortFormFeedDetected(
            pkg = FeedGuardRules.PKG_SNAPCHAT,
            className = "com.snapchat.android.SpotlightActivity",
            resourceIds = listOf("com.snapchat.android:id/spotlight_player"),
            enabledTargets = setOf(FeedGuardTarget.SNAPCHAT_SPOTLIGHT)
        )
        assertEquals(FeedGuardTarget.SNAPCHAT_SPOTLIGHT, snapHit)

        val unrelated = FeedGuardRules.isShortFormFeedDetected(
            pkg = "com.android.settings",
            className = "com.android.settings.Settings",
            resourceIds = listOf("spotlight_player"),
            enabledTargets = FeedGuardTarget.entries.toSet()
        )
        assertNull(unrelated)
    }

    @Test
    fun dialMathAngleToMinutesSnapsAndClamps() {
        assertEquals(1, DialMath.angleToMinutes(-PI / 2.0, maxMinutes = 120))
        assertEquals(30, DialMath.angleToMinutes(0.0, maxMinutes = 120))
        assertEquals(60, DialMath.angleToMinutes(PI / 2.0, maxMinutes = 120))
        assertEquals(90, DialMath.angleToMinutes(PI, maxMinutes = 120))
        assertEquals(45, DialMath.angleToMinutes(0.0, maxMinutes = 180))
    }

    @Test
    fun dialMathFormatsCountdownStopwatchAndLapDelta() {
        val (cdMain, cdTenths) = DialMath.formatTimerDisplay(25 * 60_000L, isStopwatch = false, showTenths = false)
        assertEquals("25:00", cdMain)
        assertNull(cdTenths)

        val (cdLong, _) = DialMath.formatTimerDisplay(90 * 60_000L + 5_000L, isStopwatch = false)
        assertEquals("01:30:05", cdLong)

        val (swMain, swTenths) = DialMath.formatTimerDisplay(65_400L, isStopwatch = true, showTenths = true)
        assertEquals("00:01:05", swMain)
        assertEquals(".4", swTenths)

        assertEquals("+02:35", DialMath.formatLapDelta(155_000L))
    }

    @Test
    fun budgetWidgetFormatsReadableRemainingTime() {
        assertEquals("1h 25m left · 2 guards on", CadenceBudgetWidgetProvider.formatBudgetLine(85, "2 guards on"))
        assertEquals("2h left · Shield ready", CadenceBudgetWidgetProvider.formatBudgetLine(120, "Shield ready"))
        assertEquals("18m left · 4 guards on", CadenceBudgetWidgetProvider.formatBudgetLine(18, "4 guards on"))
    }

    @Test
    fun oemGuideMatchesMajorManufacturersAndFallsBack() {
        assertTrue(OemReliabilityHelper.guideForManufacturer("Xiaomi").manufacturerLabel.contains("Xiaomi"))
        assertTrue(OemReliabilityHelper.guideForManufacturer("samsung").manufacturerLabel.contains("Samsung"))
        assertTrue(OemReliabilityHelper.guideForManufacturer("OnePlus").manufacturerLabel.contains("OnePlus"))
        assertTrue(OemReliabilityHelper.guideForManufacturer("Google").candidateComponents.isEmpty())
    }
}
