package com.example.system

import com.example.data.FeedGuardTarget

/**
 * Pure deterministic local rules for short-form feed detection (Play-policy minimal scope).
 * Only evaluates known player container resource IDs & view class names for 4 target apps;
 * never reads messages, emails, passwords, or unrelated app content.
 */
object FeedGuardRules {

    const val PKG_YOUTUBE = "com.google.android.youtube"
    const val PKG_INSTAGRAM = "com.instagram.android"
    const val PKG_FACEBOOK = "com.facebook.katana"
    const val PKG_SNAPCHAT = "com.snapchat.android"

    val TARGET_PACKAGES: Set<String> = setOf(PKG_YOUTUBE, PKG_INSTAGRAM, PKG_FACEBOOK, PKG_SNAPCHAT)

    private val youtubeShortIds = listOf(
        "reel_recycler",
        "reel_player_page_container",
        "shorts_player_view_container",
        "reel_watch_fragment_root",
        "shorts_shelf"
    )
    private val instagramReelIds = listOf(
        "clips_viewer_view_pager",
        "clips_viewer_container",
        "clips_media_component",
        "reels_viewer",
        "clips_video_container"
    )
    private val facebookReelIds = listOf(
        "fb_shorts_viewer",
        "reels_viewer_container",
        "short_form_video"
    )
    private val snapchatSpotlightIds = listOf(
        "spotlight_view",
        "spotlight_player",
        "spotlight_feed"
    )

    private val directMessageSafeMarkers = listOf(
        "direct_thread",
        "direct_inbox",
        "thread_fragment",
        "messaging",
        "chat_input",
        "search_edit_text",
        "search_bar"
    )

    fun targetForPackage(pkg: String): FeedGuardTarget? = when (pkg) {
        PKG_YOUTUBE -> FeedGuardTarget.YOUTUBE_SHORTS
        PKG_INSTAGRAM -> FeedGuardTarget.INSTAGRAM_REELS
        PKG_FACEBOOK -> FeedGuardTarget.FACEBOOK_REELS
        PKG_SNAPCHAT -> FeedGuardTarget.SNAPCHAT_SPOTLIGHT
        else -> null
    }

    fun isSafeExcludedScreen(className: String?, resourceIds: Collection<String>): Boolean {
        val cls = className.orEmpty().lowercase()
        if (directMessageSafeMarkers.any { cls.contains(it) }) return true
        return resourceIds.any { id ->
            val low = id.lowercase()
            directMessageSafeMarkers.any { low.contains(it) }
        }
    }

    fun isShortFormFeedDetected(
        pkg: String,
        className: String?,
        resourceIds: Collection<String>,
        enabledTargets: Set<FeedGuardTarget>
    ): FeedGuardTarget? {
        val target = targetForPackage(pkg) ?: return null
        if (target !in enabledTargets) return null
        if (isSafeExcludedScreen(className, resourceIds)) return null

        val cls = className.orEmpty().lowercase()
        val ids = resourceIds.map { it.lowercase() }

        val matched = when (target) {
            FeedGuardTarget.YOUTUBE_SHORTS -> {
                cls.contains("reelwatchactivity") ||
                    cls.contains("shorts") ||
                    ids.any { id -> youtubeShortIds.any { marker -> id.contains(marker) } }
            }
            FeedGuardTarget.INSTAGRAM_REELS -> {
                cls.contains("clipsviewer") ||
                    cls.contains("reelviewer") ||
                    ids.any { id -> instagramReelIds.any { marker -> id.contains(marker) } }
            }
            FeedGuardTarget.FACEBOOK_REELS -> {
                cls.contains("fbshorts") ||
                    cls.contains("reelsviewer") ||
                    ids.any { id -> facebookReelIds.any { marker -> id.contains(marker) } }
            }
            FeedGuardTarget.SNAPCHAT_SPOTLIGHT -> {
                cls.contains("spotlight") ||
                    ids.any { id -> snapchatSpotlightIds.any { marker -> id.contains(marker) } }
            }
        }
        return if (matched) target else null
    }
}
