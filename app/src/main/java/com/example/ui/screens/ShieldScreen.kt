package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.example.core.DateUtils
import com.example.data.AppBlocklist
import com.example.data.BlockCategory
import com.example.data.BlockingEvent
import com.example.data.BlockingEventType
import com.example.data.FeedGuardTarget
import com.example.data.WebCategory
import com.example.data.WebListMode
import com.example.data.WebsiteBlocklist
import com.example.data.YouTubeAllowlistEntry
import com.example.domain.CalendarSyncSnapshot
import com.example.domain.DisciplineRuleEngine
import com.example.system.LaunchableAppEntry
import com.example.system.OemReliabilityHelper
import com.example.system.UsageSnapshot
import com.example.system.UsageStatsHelper
import com.example.ui.components.AppIconImage
import com.example.ui.components.EditorialMasthead
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.EditorialRow
import com.example.ui.components.EditorialRule
import com.example.ui.components.EditorialSecondaryButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.ShieldCalendarAutoCard
import com.example.ui.theme.ChronoNumberStyle

private enum class ShieldTab(val label: String) {
    APPS("Apps"),
    FEEDS("Feeds"),
    WEB("Web"),
    YOUTUBE("Video"),
    HISTORY("Log")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShieldScreen(
    usageSnapshot: UsageSnapshot,
    accessibilityEnabled: Boolean,
    launchableApps: List<LaunchableAppEntry>,
    blockedPackages: Set<String>,
    appBlocklists: List<AppBlocklist>,
    blockingEvents: List<BlockingEvent>,
    websiteBlocklists: List<WebsiteBlocklist>,
    youtubeAllowlist: List<YouTubeAllowlistEntry>,
    shortsGuardEnabled: Boolean,
    enabledFeedGuards: Set<FeedGuardTarget> = emptySet(),
    feedGuardDisclosureAccepted: Boolean = false,
    strictBlockMultiWindow: Boolean = true,
    oemGuideCompleted: Boolean = false,
    onToggleBlockedApp: (String) -> Unit,
    onAddAppBlocklist: (String, BlockCategory, List<String>, Int, Int, Boolean) -> Unit,
    onToggleAppBlocklist: (AppBlocklist) -> Unit,
    onUpdateAppBlocklist: (AppBlocklist, Long, List<String>) -> Unit = { _, _, _ -> },
    onDeleteAppBlocklist: (String) -> Unit,
    onAddWebsiteList: (String, WebListMode, WebCategory, String, String) -> Unit,
    onToggleWebsiteList: (WebsiteBlocklist) -> Unit,
    onDeleteWebsiteList: (String) -> Unit,
    onAddYouTubeEntry: (String, String, String, String) -> Unit,
    onToggleYouTubeEntry: (YouTubeAllowlistEntry) -> Unit,
    onDeleteYouTubeEntry: (String) -> Unit,
    onToggleShortsGuard: (Boolean) -> Unit,
    onToggleFeedGuardTarget: (FeedGuardTarget, Boolean) -> Unit = { _, _ -> },
    onAcceptFeedGuardDisclosure: () -> Unit = {},
    onSetStrictBlockMultiWindow: (Boolean) -> Unit = {},
    onMarkOemGuideCompleted: () -> Unit = {},
    onTryUrgePause: () -> Unit = {},
    onLogBlockEvent: (String, String, BlockingEventType, Int?) -> Unit,
    calendarSyncState: CalendarSyncSnapshot = CalendarSyncSnapshot(),
    onToggleCalendarAutoShield: (Boolean) -> Unit = {},
    onOpenPlannerForCalendar: () -> Unit = {},
    blockAppsDuringFocus: Boolean = true,
    focusSessionActive: Boolean = false,
    focusSessionPausedOrBreak: Boolean = false,
    onToggleBlockAppsDuringFocus: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(ShieldTab.APPS) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<AppBlocklist?>(null) }
    var showAddWebDialog by remember { mutableStateOf(false) }
    var showAddYouTubeDialog by remember { mutableStateOf(false) }
    var showBrowserDialog by remember { mutableStateOf(false) }
    var activeYouTubeEntry by remember { mutableStateOf<YouTubeAllowlistEntry?>(null) }
    var showShortsDisclosure by remember { mutableStateOf(false) }
    var pendingFeedTarget by remember { mutableStateOf<FeedGuardTarget?>(null) }
    var openA11yAfterDisclosure by remember { mutableStateOf(false) }

    val batteryUnrestricted = remember(activeTab, accessibilityEnabled) {
        OemReliabilityHelper.isIgnoringBatteryOptimizations(context)
    }
    val notificationsEnabled = remember(activeTab) {
        runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(true)
    }
    val oemGuide = remember { OemReliabilityHelper.guideForManufacturer() }

    if (activeYouTubeEntry != null) {
        YouTubeStudyPlayerDialog(
            entry = activeYouTubeEntry!!,
            onClose = { activeYouTubeEntry = null }
        )
        return
    }
    if (showBrowserDialog) {
        CadenceStudyBrowserDialog(
            websiteLists = websiteBlocklists,
            onBlockedSite = { listName, host ->
                onLogBlockEvent(listName, host, BlockingEventType.BLOCKED, null)
            },
            onClose = { showBrowserDialog = false }
        )
        return
    }

    val usageMap = remember(usageSnapshot) {
        usageSnapshot.entries.associate { it.packageName to it.minutesToday }
    }
    val urgeSummary = remember(blockingEvents) {
        DisciplineRuleEngine.summarizeUrges(blockingEvents, DateUtils.todayKey())
    }
    val filteredApps = remember(launchableApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) launchableApps
        else launchableApps.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            EditorialMasthead(
                indexLabel = if (accessibilityEnabled) "Shield active" else "Setup optional",
                title = "Shield",
                accentColor = if (accessibilityEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                trailing = {
                    if (activeTab == ShieldTab.APPS) {
                        TextButton(
                            onClick = { showCreateListDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("new_blocklist_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Rule", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            )
        }

        // Honest protection status banner with disclosure-gated Accessibility setup
        item {
            val activeGuardCount = enabledFeedGuards.size + if (accessibilityEnabled) 1 else 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .border(
                        1.dp,
                        if (accessibilityEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(16.dp)
                    )
                    .clickable {
                        if (!accessibilityEnabled) {
                            if (feedGuardDisclosureAccepted) {
                                UsageStatsHelper.openAccessibilitySettings(context)
                            } else {
                                openA11yAfterDisclosure = true
                                pendingFeedTarget = null
                                showShortsDisclosure = true
                            }
                        } else {
                            activeTab = ShieldTab.FEEDS
                        }
                    }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (accessibilityEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = if (accessibilityEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (accessibilityEnabled) "Shield active · $activeGuardCount ready" else "Set up App & Feed Shield",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (accessibilityEnabled) {
                            "Local-only protection. Zero messages or screen text read."
                        } else {
                            "Review our privacy disclosure before turning on Accessibility."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    if (accessibilityEnabled) "Checkup" else "Review",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Calendar Focus-Block Auto-Shield status toggle
        item {
            ShieldCalendarAutoCard(
                snapshot = calendarSyncState,
                onToggleAutoShield = onToggleCalendarAutoShield,
                onOpenPlanner = onOpenPlannerForCalendar
            )
        }

        // Live Urges Resisted metrics + one-tap Try Pause rehearsal button
        item {
            UrgesResistedCard(
                summary = urgeSummary,
                actionLabel = "Try Pause",
                onAction = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTryUrgePause()
                }
            )
        }

        // Clean hairline tab selector
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ShieldTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                            .clickable { activeTab = tab }
                            .testTag("shield_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        when (activeTab) {
            ShieldTab.APPS -> {
                // Focus-Only App Blocking card
                item {
                    val effectiveBlockedCount = remember(blockedPackages, appBlocklists) {
                        DisciplineRuleEngine.resolveFocusBlockedPackages(blockedPackages, appBlocklists).size
                    }
                    val isActivelyBlocking = focusSessionActive && blockAppsDuringFocus && accessibilityEnabled && effectiveBlockedCount > 0
                    val statusLabel = when {
                        isActivelyBlocking -> "Blocking now"
                        focusSessionPausedOrBreak && blockAppsDuringFocus -> "Unlocked"
                        !blockAppsDuringFocus -> "Off"
                        effectiveBlockedCount > 0 -> "$effectiveBlockedCount guarded"
                        else -> "Pick apps"
                    }
                    val statusBg = if (isActivelyBlocking) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                    val statusFg = if (isActivelyBlocking) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                1.dp,
                                if (isActivelyBlocking) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(16.dp)
                            .testTag("shield_focus_only_card"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Block only in Focus",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(statusBg)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = statusFg
                                        )
                                    }
                                }
                                Text(
                                    text = "Guarded apps and active rules lock only while a Focus session runs, then unlock on pause, break, or finish.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = blockAppsDuringFocus,
                                onCheckedChange = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleBlockAppsDuringFocus(it)
                                },
                                modifier = Modifier.testTag("shield_focus_only_toggle")
                            )
                        }
                        if (blockAppsDuringFocus && !accessibilityEnabled) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (feedGuardDisclosureAccepted) {
                                            UsageStatsHelper.openAccessibilitySettings(context)
                                        } else {
                                            openA11yAfterDisclosure = true
                                            pendingFeedTarget = null
                                            showShortsDisclosure = true
                                        }
                                    }
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Accessibility Shield required to pause apps",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Enable →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else if (blockAppsDuringFocus && effectiveBlockedCount == 0) {
                            Text(
                                text = "Select apps below or add a rule to start guarding them during Focus.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // One-tap starter rule presets when clean (Phase 1 decision #4!)
                if (appBlocklists.isEmpty()) {
                    item {
                        SectionHeader(title = "Starter rule presets")
                    }
                    item {
                        Text(
                            "Start clean, or add a one-tap rule built from apps installed on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("Social", BlockCategory.SOCIAL, 30),
                                Triple("Short Video", BlockCategory.VIDEO, 20),
                                Triple("Games", BlockCategory.GAMES, 30),
                                Triple("News", BlockCategory.NEWS, 25)
                            ).forEach { (label, cat, limitMin) ->
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                                        .clickable {
                                            val matched = launchableApps
                                                .filter { it.suggestedCategory == cat.name }
                                                .map { it.packageName }
                                            onAddAppBlocklist(label, cat, matched, limitMin, 15, false)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "+ $label (${limitMin}m)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        SectionHeader(title = "Active rules · ${appBlocklists.size}")
                    }
                    items(appBlocklists, key = { it.id }) { list ->
                        val usedMin = list.packageNames.sumOf { usageMap[it] ?: 0 }
                        val limitMin = list.dailyLimitMinutes.toInt()
                        val remaining = DisciplineRuleEngine.remainingAllowanceMinutes(limitMin, usedMin)
                        val progress = if (limitMin > 0) (usedMin.toFloat() / limitMin.toFloat()).coerceIn(0f, 1f) else 0f

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(list.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                    Text(
                                        "${list.packageNames.size} apps · ${if (limitMin > 0) "${remaining}m left of ${limitMin}m" else "Focus sessions only"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { editingList = list }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit rule", modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteAppBlocklist(list.id) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete rule", modifier = Modifier.size(18.dp))
                                }
                                Switch(checked = list.active, onCheckedChange = { onToggleAppBlocklist(list) })
                            }
                            if (limitMin > 0) {
                                MinimalProgressBar(
                                    progress = progress,
                                    activeColor = if (remaining == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                )
                            }
                            EditorialRule()
                        }
                    }
                }

                // Quick jump to granular Feed Guard
                item {
                    EditorialRow(
                        title = "Feed Guard · ${enabledFeedGuards.size} of 4 on",
                        subtitle = "Block YouTube Shorts, Instagram Reels, Facebook Reels & Spotlight while keeping DMs and search.",
                        leading = {
                            Icon(
                                Icons.Outlined.VideoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailing = {
                            Text("Manage →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        },
                        onClick = { activeTab = ShieldTab.FEEDS }
                    )
                }

                // Full searchable installed apps picker with real icons (no .take(12)!)
                item {
                    SectionHeader(title = "All apps · ${blockedPackages.size} guarded")
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search installed apps...") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("shield_app_search")
                    )
                }

                if (filteredApps.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Search,
                            title = "No matching apps",
                            subtitle = "Try clearing your search filter.",
                            motif = com.example.ui.components.BotanicalEmptyMotif.SHIELD
                        )
                    }
                } else {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isBlocked = app.packageName in blockedPackages
                        val mins = usageMap[app.packageName] ?: 0
                        EditorialRow(
                            title = app.appName,
                            subtitle = if (mins > 0) "${DateUtils.formatDuration(mins)} today" else if (app.suggestedDistraction) "Suggested distraction" else null,
                            leading = {
                                AppIconImage(
                                    packageName = app.packageName,
                                    contentDescription = app.appName,
                                    size = 38.dp
                                )
                            },
                            trailing = {
                                Checkbox(
                                    checked = isBlocked,
                                    onCheckedChange = { onToggleBlockedApp(app.packageName) }
                                )
                            },
                            onClick = { onToggleBlockedApp(app.packageName) }
                        )
                    }
                }
            }

            ShieldTab.FEEDS -> {
                item {
                    SectionHeader(title = "Short-form feed guards")
                }
                item {
                    Text(
                        "Inspects structural view IDs locally on only the 4 selected apps below. Messages, search, passwords, and unrelated apps are never read.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(FeedGuardTarget.entries, key = { it.name }) { target ->
                    val enabled = target in enabledFeedGuards
                    EditorialRow(
                        title = target.label,
                        subtitle = target.subtitle,
                        leading = {
                            Icon(
                                imageVector = Icons.Outlined.VideoLibrary,
                                contentDescription = null,
                                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailing = {
                            Switch(
                                checked = enabled,
                                onCheckedChange = { turnOn ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (turnOn && !feedGuardDisclosureAccepted) {
                                        pendingFeedTarget = target
                                        openA11yAfterDisclosure = !accessibilityEnabled
                                        showShortsDisclosure = true
                                    } else {
                                        onToggleFeedGuardTarget(target, turnOn)
                                        if (turnOn && !accessibilityEnabled) {
                                            UsageStatsHelper.openAccessibilitySettings(context)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("feed_guard_${target.name.lowercase()}")
                            )
                        },
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val turnOn = !enabled
                            if (turnOn && !feedGuardDisclosureAccepted) {
                                pendingFeedTarget = target
                                openA11yAfterDisclosure = !accessibilityEnabled
                                showShortsDisclosure = true
                            } else {
                                onToggleFeedGuardTarget(target, turnOn)
                                if (turnOn && !accessibilityEnabled) {
                                    UsageStatsHelper.openAccessibilitySettings(context)
                                }
                            }
                        }
                    )
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader(title = "Strict anti-bypass")
                }
                item {
                    EditorialRow(
                        title = "Block split-screen during Strict Mode",
                        subtitle = "Warns and brings you back to full-screen focus if multi-window is opened during a locked session.",
                        leading = {
                            Icon(
                                Icons.Outlined.Splitscreen,
                                contentDescription = null,
                                tint = if (strictBlockMultiWindow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailing = {
                            Switch(
                                checked = strictBlockMultiWindow,
                                onCheckedChange = { next ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetStrictBlockMultiWindow(next)
                                },
                                modifier = Modifier.testTag("toggle_strict_multi_window")
                            )
                        }
                    )
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    SectionHeader(title = "Protection & reliability checkup")
                }
                item {
                    ReliabilityCheckRow(
                        icon = Icons.Outlined.Tune,
                        title = "Usage Access",
                        subtitle = if (usageSnapshot.permissionGranted) "Granted · Screen-time budgets live" else "Required to track real app usage & daily limits",
                        ready = usageSnapshot.permissionGranted,
                        actionLabel = if (usageSnapshot.permissionGranted) "Ready" else "Grant",
                        onClick = { UsageStatsHelper.openUsageAccessSettings(context) }
                    )
                    ReliabilityCheckRow(
                        icon = Icons.Outlined.Shield,
                        title = "Accessibility Shield",
                        subtitle = if (accessibilityEnabled) "Active · Local package & feed guard" else "Needed for automatic pause overlays & feed guards",
                        ready = accessibilityEnabled,
                        actionLabel = if (accessibilityEnabled) "Ready" else "Enable",
                        onClick = {
                            if (feedGuardDisclosureAccepted) {
                                UsageStatsHelper.openAccessibilitySettings(context)
                            } else {
                                pendingFeedTarget = null
                                openA11yAfterDisclosure = true
                                showShortsDisclosure = true
                            }
                        }
                    )
                    ReliabilityCheckRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Notifications",
                        subtitle = if (notificationsEnabled) "Allowed · Timer & break alerts ready" else "Enable alerts so completed sessions stay visible",
                        ready = notificationsEnabled,
                        actionLabel = if (notificationsEnabled) "Ready" else "Allow",
                        onClick = { OemReliabilityHelper.openAppDetailsSettings(context) }
                    )
                    ReliabilityCheckRow(
                        icon = Icons.Outlined.BatteryChargingFull,
                        title = "Battery optimization",
                        subtitle = if (batteryUnrestricted) "Unrestricted · Survives background idle" else "Set to Unrestricted so Shield keeps running overnight",
                        ready = batteryUnrestricted,
                        actionLabel = if (batteryUnrestricted) "Ready" else "Open",
                        onClick = { OemReliabilityHelper.openBatteryOptimizationSettings(context) }
                    )
                }
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${oemGuide.manufacturerLabel} setup",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            if (oemGuideCompleted) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Text(
                            oemGuide.stepsSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditorialPrimaryButton(
                                text = "Open Auto-Start",
                                onClick = {
                                    OemReliabilityHelper.openOemAutoStartSettings(context)
                                    onMarkOemGuideCompleted()
                                },
                                modifier = Modifier.weight(1f).testTag("open_oem_autostart_button")
                            )
                            if (!oemGuideCompleted) {
                                EditorialSecondaryButton(
                                    text = "Mark Done",
                                    onClick = onMarkOemGuideCompleted,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            ShieldTab.WEB -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EditorialPrimaryButton(
                            text = "Study Browser",
                            icon = Icons.Outlined.Language,
                            onClick = { showBrowserDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        EditorialSecondaryButton(
                            text = "Add Site List",
                            icon = Icons.Outlined.Add,
                            onClick = { showAddWebDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (websiteBlocklists.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Language,
                            title = "No website lists yet",
                            subtitle = "Block distracting domains or switch to a study-only allowlist inside Cadence's Study Browser.",
                            actionLabel = "Add starter social list",
                            onAction = {
                                onAddWebsiteList(
                                    "Social Sites",
                                    WebListMode.BLOCKLIST,
                                    WebCategory.SOCIAL,
                                    DisciplineRuleEngine.starterSocialDomains.joinToString(", "),
                                    ""
                                )
                            },
                            motif = com.example.ui.components.BotanicalEmptyMotif.SHIELD
                        )
                    }
                } else {
                    items(websiteBlocklists, key = { it.id }) { list ->
                        EditorialRow(
                            title = list.name,
                            subtitle = "${list.mode.lowercase().replaceFirstChar { it.uppercase() }} · ${list.domains.size} domains",
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onDeleteWebsiteList(list.id) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                                    }
                                    Switch(checked = list.active, onCheckedChange = { onToggleWebsiteList(list) })
                                }
                            }
                        )
                    }
                }
            }

            ShieldTab.YOUTUBE -> {
                item {
                    EditorialPrimaryButton(
                        text = "Add Video or Playlist",
                        icon = Icons.Outlined.Add,
                        onClick = { showAddYouTubeDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Text(
                        "Study Video plays allowlisted educational videos using the official embedded player — no home feed, Shorts, or algorithmic rabbit holes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (youtubeAllowlist.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.PlayCircle,
                            title = "Allowlist is empty",
                            subtitle = "Paste any YouTube lecture, tutorial, or playlist URL to watch distraction-free.",
                            motif = com.example.ui.components.BotanicalEmptyMotif.SHIELD
                        )
                    }
                } else {
                    items(youtubeAllowlist, key = { it.id }) { entry ->
                        EditorialRow(
                            title = entry.title,
                            subtitle = entry.channelTitle.ifBlank { entry.entryType.lowercase().replaceFirstChar { it.uppercase() } },
                            leading = {
                                Icon(
                                    Icons.Outlined.PlayCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onDeleteYouTubeEntry(entry.id) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                    }
                                    TextButton(onClick = { activeYouTubeEntry = entry }, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text("Watch")
                                    }
                                }
                            },
                            onClick = { activeYouTubeEntry = entry }
                        )
                    }
                }
            }

            ShieldTab.HISTORY -> {
                if (blockingEvents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Shield,
                            title = "Quiet so far",
                            subtitle = "When Shield pauses a distracting app or website, it will appear here.",
                            motif = com.example.ui.components.BotanicalEmptyMotif.SHIELD
                        )
                    }
                } else {
                    items(blockingEvents.take(40), key = { it.id }) { evt ->
                        EditorialRow(
                            title = evt.targetLabel,
                            subtitle = "${evt.blocklistName} · ${BlockingEventType.safeParse(evt.eventType).label}",
                            trailing = {
                                Text(
                                    DateUtils.friendlyDateLabel(evt.dateKey),
                                    style = ChronoNumberStyle.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateListDialog) {
        CreateEditBlocklistDialog(
            title = "Create blocking rule",
            existing = null,
            launchableApps = launchableApps,
            onDismiss = { showCreateListDialog = false },
            onSave = { name, cat, pkgs, limitMin, cooldownSec, strict ->
                onAddAppBlocklist(name, cat, pkgs, limitMin, cooldownSec, strict)
                showCreateListDialog = false
            }
        )
    }

    editingList?.let { current ->
        CreateEditBlocklistDialog(
            title = "Edit ${current.name}",
            existing = current,
            launchableApps = launchableApps,
            onDismiss = { editingList = null },
            onSave = { _, _, pkgs, limitMin, _, _ ->
                onUpdateAppBlocklist(current, limitMin.toLong(), pkgs)
                editingList = null
            }
        )
    }

    if (showAddWebDialog) {
        var name by remember { mutableStateOf("") }
        var domains by remember { mutableStateOf("") }
        var mode by remember { mutableStateOf(WebListMode.BLOCKLIST) }
        AlertDialog(
            onDismissRequest = { showAddWebDialog = false },
            title = { Text("Website list") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("List name") }, singleLine = true)
                    OutlinedTextField(value = domains, onValueChange = { domains = it }, label = { Text("Domains (comma separated)") }, placeholder = { Text("reddit.com, x.com") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WebListMode.entries.forEach { m ->
                            TextButton(onClick = { mode = m }) {
                                if (mode == m) Icon(Icons.Outlined.Check, null, modifier = Modifier.size(14.dp))
                                Text(m.label)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddWebsiteList(name.ifBlank { mode.label }, mode, WebCategory.CUSTOM, domains, "")
                    showAddWebDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddWebDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddYouTubeDialog) {
        var url by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var channel by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddYouTubeDialog = false },
            title = { Text("Allowlist study video") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("YouTube URL or Video ID") }, singleLine = true)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (optional)") }, singleLine = true)
                    OutlinedTextField(value = channel, onValueChange = { channel = it }, label = { Text("Channel (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddYouTubeEntry(url, title, channel, "Study")
                    showAddYouTubeDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddYouTubeDialog = false }) { Text("Cancel") } }
        )
    }

    if (showShortsDisclosure) {
        AlertDialog(
            onDismissRequest = {
                showShortsDisclosure = false
                pendingFeedTarget = null
                openA11yAfterDisclosure = false
            },
            icon = {
                Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            title = { Text("Accessibility Privacy Disclosure") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Cadence uses the Android Accessibility API solely for two user-requested features:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Detecting when you open a blocked app or an enabled short-form feed (YouTube Shorts, Instagram Reels, Facebook Reels, or Snapchat Spotlight) using only foreground package names and structural view IDs.\n• Pressing Back and showing the Cadence Shield pause card when matched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Privacy guarantee: Cadence never reads your messages, emails, passwords, typed text, or unrelated app content, and sends zero accessibility data off your device. Feed detection is best-effort and may vary after third-party app updates.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAcceptFeedGuardDisclosure()
                        val target = pendingFeedTarget
                        val openSettings = openA11yAfterDisclosure
                        if (target != null) {
                            onToggleFeedGuardTarget(target, true)
                        } else {
                            onToggleShortsGuard(true)
                        }
                        showShortsDisclosure = false
                        pendingFeedTarget = null
                        openA11yAfterDisclosure = false
                        if (openSettings && !accessibilityEnabled) {
                            UsageStatsHelper.openAccessibilitySettings(context)
                        }
                    },
                    modifier = Modifier.testTag("accept_feed_disclosure_button")
                ) { Text("Accept & Continue") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showShortsDisclosure = false
                        pendingFeedTarget = null
                        openA11yAfterDisclosure = false
                    }
                ) { Text("Not now") }
            }
        )
    }
}

@Composable
private fun ReliabilityCheckRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ready: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    EditorialRow(
        title = title,
        subtitle = subtitle,
        leading = {
            Icon(
                imageVector = if (ready) Icons.Outlined.CheckCircle else icon,
                contentDescription = null,
                tint = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        },
        trailing = {
            Text(
                actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            )
        },
        onClick = onClick
    )
}

@Composable
private fun CreateEditBlocklistDialog(
    title: String,
    existing: AppBlocklist?,
    launchableApps: List<LaunchableAppEntry>,
    onDismiss: () -> Unit,
    onSave: (String, BlockCategory, List<String>, Int, Int, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(BlockCategory.safeParse(existing?.category)) }
    var dailyLimit by remember { mutableIntStateOf(existing?.dailyLimitMinutes?.toInt() ?: 30) }
    var search by remember { mutableStateOf("") }
    val picked = remember {
        mutableStateListOf<String>().apply {
            existing?.packageNames?.let { addAll(it) }
        }
    }
    val matches = remember(launchableApps, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) launchableApps
        else launchableApps.filter { it.appName.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (existing == null) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(40) },
                        label = { Text("Rule name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("Daily limit: ${if (dailyLimit == 0) "Focus only" else "${dailyLimit}m"}", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = dailyLimit.toFloat(),
                    onValueChange = { dailyLimit = (it.toInt() / 5) * 5 },
                    valueRange = 0f..180f
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search apps (${picked.size} selected)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(modifier = Modifier.height(200.dp)) {
                    items(matches, key = { it.packageName }) { app ->
                        val checked = app.packageName in picked
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) picked.remove(app.packageName) else picked.add(app.packageName)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppIconImage(packageName = app.packageName, contentDescription = app.appName, size = 28.dp)
                            Text(app.appName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (checked) picked.remove(app.packageName) else picked.add(app.packageName)
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(name.trim().ifBlank { category.label }, category, picked.toList(), dailyLimit, 15, false)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
