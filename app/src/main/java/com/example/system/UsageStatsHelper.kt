package com.example.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.example.data.UsagePeriod
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val minutesToday: Int,
    val category: String
)

data class LaunchableAppEntry(
    val packageName: String,
    val appName: String,
    val suggestedDistraction: Boolean,
    val suggestedCategory: String = "CUSTOM"
)

data class UsageSnapshot(
    val permissionGranted: Boolean,
    val totalMinutes: Int,
    val studyMinutes: Int,
    val distractionMinutes: Int,
    val topDistractionCategory: String,
    val entries: List<AppUsageEntry>,
    val period: UsagePeriod = UsagePeriod.TODAY
)

object UsageStatsHelper {
    private val iconCache = ConcurrentHashMap<String, Drawable>()

    private val socialKeywords = listOf(
        "instagram", "facebook", "twitter", "x.", "snapchat", "threads", "reddit",
        "pinterest", "linkedin", "discord", "telegram", "whatsapp", "signal"
    )
    private val videoKeywords = listOf(
        "youtube", "tiktok", "netflix", "twitch", "reels", "shorts", "hulu",
        "primevideo", "disney", "hotstar", "vimeo"
    )
    private val gameKeywords = listOf(
        "game", "clash", "pubg", "roblox", "minecraft", "freefire", "cod",
        "brawl", "candy", "genshin", "fortnite", "chess"
    )
    private val newsKeywords = listOf(
        "news", "flipboard", "substack", "medium", "times", "guardian", "bbc", "cnn"
    )
    private val distractionKeywords = socialKeywords + videoKeywords + gameKeywords + newsKeywords

    private val studyKeywords = listOf(
        "docs", "notion", "obsidian", "anki", "khan", "duolingo", "coursera",
        "classroom", "pdf", "reader", "kindle", "wikipedia", "calculator",
        "calendar", "notes", "scholar", "udemy", "edx", "cadence", "word",
        "excel", "drive", "slack", "zoom", "teams", "keep"
    )

    fun hasUsageAccessPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        if (StrictLockBridge.isAccessibilityConnected) return true
        val expected = ComponentName(context, DisciplineAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    fun loadAppIcon(context: Context, packageName: String): Drawable? {
        iconCache[packageName]?.let { return it }
        return runCatching {
            val icon = context.packageManager.getApplicationIcon(packageName)
            iconCache[packageName] = icon
            icon
        }.getOrNull()
    }

    fun queryTodayUsage(context: Context, blockedPackages: Set<String>): UsageSnapshot =
        queryUsageForPeriod(context, blockedPackages, UsagePeriod.TODAY)

    fun queryUsageForPeriod(
        context: Context,
        blockedPackages: Set<String>,
        period: UsagePeriod
    ): UsageSnapshot {
        if (!hasUsageAccessPermission(context)) {
            return UsageSnapshot(
                permissionGranted = false,
                totalMinutes = 0,
                studyMinutes = 0,
                distractionMinutes = 0,
                topDistractionCategory = "",
                entries = emptyList(),
                period = period
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return UsageSnapshot(true, 0, 0, 0, "", emptyList(), period)

        val cal = Calendar.getInstance()
        val intervalType: Int
        when (period) {
            UsagePeriod.TODAY -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                intervalType = UsageStatsManager.INTERVAL_DAILY
            }
            UsagePeriod.WEEK -> {
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                val diff = if (dow == Calendar.SUNDAY) -6 else (Calendar.MONDAY - dow)
                cal.add(Calendar.DAY_OF_YEAR, diff)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                intervalType = UsageStatsManager.INTERVAL_WEEKLY
            }
            UsagePeriod.MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                intervalType = UsageStatsManager.INTERVAL_MONTHLY
            }
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()

        val rawStats = if (period == UsagePeriod.TODAY) {
            usm.queryUsageStats(intervalType, start, end).orEmpty()
        } else {
            val aggregated = usm.queryAndAggregateUsageStats(start, end)
            if (aggregated.isNotEmpty()) aggregated.values.toList()
            else usm.queryUsageStats(intervalType, start, end).orEmpty()
        }

        val pm = context.packageManager
        val grouped = rawStats
            .filter { it.totalTimeInForeground >= 60_000L }
            .groupBy { it.packageName }
            .mapValues { (_, list) -> list.maxOf { it.totalTimeInForeground } }
            .entries
            .sortedByDescending { it.value }
            .take(30)

        var total = 0
        var study = 0
        var distraction = 0
        val entries = grouped.mapNotNull { (pkg, ms) ->
            if (pkg.contains("launcher", ignoreCase = true) || pkg == "com.android.systemui") return@mapNotNull null
            val minutes = (ms / 60_000L).toInt().coerceAtLeast(1)
            val appName = try {
                val info = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(info).toString()
            } catch (_: Exception) {
                pkg.substringAfterLast('.')
            }
            val category = classifyPackage(pkg, appName, blockedPackages)
            total += minutes
            when (category) {
                "Study" -> study += minutes
                "Distraction" -> distraction += minutes
            }
            AppUsageEntry(pkg, appName, minutes, category)
        }

        val topCat = when {
            distraction > 0 -> "Distracting apps"
            entries.isNotEmpty() -> entries.first().category
            else -> ""
        }

        return UsageSnapshot(
            permissionGranted = true,
            totalMinutes = total,
            studyMinutes = study,
            distractionMinutes = distraction,
            topDistractionCategory = topCat,
            entries = entries,
            period = period
        )
    }

    fun queryLaunchableApps(context: Context): List<LaunchableAppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        return resolved
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val appInfo: ApplicationInfo? = ri.activityInfo?.applicationInfo
                val label = appInfo?.let { pm.getApplicationLabel(it).toString() } ?: pkg
                val lower = "$pkg $label".lowercase()
                val category = when {
                    socialKeywords.any { it in lower } -> "SOCIAL"
                    videoKeywords.any { it in lower } -> "VIDEO"
                    gameKeywords.any { it in lower } -> "GAMES"
                    newsKeywords.any { it in lower } -> "NEWS"
                    else -> "CUSTOM"
                }
                val suggested = category != "CUSTOM"
                LaunchableAppEntry(pkg, label, suggested, category)
            }
            .distinctBy { it.packageName }
            .sortedWith(compareByDescending<LaunchableAppEntry> { it.suggestedDistraction }.thenBy { it.appName.lowercase() })
    }

    private fun classifyPackage(pkg: String, appName: String, blockedPackages: Set<String>): String {
        if (pkg in blockedPackages) return "Distraction"
        val lower = "$pkg $appName".lowercase()
        return when {
            studyKeywords.any { it in lower } -> "Study"
            distractionKeywords.any { it in lower } -> "Distraction"
            else -> "Utility"
        }
    }
}
