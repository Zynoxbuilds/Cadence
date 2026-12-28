package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.data.CadenceThemeId
import com.example.data.DefaultActivityCategories
import com.example.data.TimerVisualStyle
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.system.CadenceFocusTileService
import com.example.system.UsageStatsHelper
import com.example.ui.components.EditorialRow
import com.example.ui.components.EditorialRule
import com.example.BuildConfig
import com.example.domain.RitualSoundPack
import com.example.domain.UpdateCheckState
import com.example.domain.WillpowerDipInsight
import com.example.ui.components.SectionHeader
import com.example.ui.components.WillpowerSettingsSection
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSettingsScreen(
    profile: UserProfile?,
    email: String?,
    photoUrl: String?,
    darkTheme: Boolean,
    usageGranted: Boolean,
    accessibilityEnabled: Boolean,
    distractionLimitMinutes: Int,
    exportJsonState: UiState<String>?,
    customActivities: List<String> = emptyList(),
    onAddCustomActivity: (String) -> Unit = {},
    onRemoveCustomActivity: (String) -> Unit = {},
    onDeleteAllStampPhotos: () -> Unit = {},
    onReplayTutorial: () -> Unit = {},
    onOpenStampsArchive: () -> Unit = {},
    onBack: () -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onUpdatePrefs: (Map<String, Any>, String?) -> Unit,
    onSetDistractionLimit: (Int) -> Unit,
    onRequestExport: () -> Unit,
    onClearExport: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAllData: () -> Unit,
    themeId: CadenceThemeId = CadenceThemeId.DAYLIGHT_PAPER,
    timerStyle: TimerVisualStyle = TimerVisualStyle.ORBITAL,
    screenTimeGoalMinutes: Int = 180,
    shortsGuardEnabled: Boolean = false,
    onSelectThemeId: (CadenceThemeId) -> Unit = {},
    onSelectTimerStyle: (TimerVisualStyle) -> Unit = {},
    onSetScreenTimeGoal: (Int) -> Unit = {},
    willpowerInsight: WillpowerDipInsight? = null,
    willpowerNudgesEnabled: Boolean = true,
    willpowerUseAutoWindow: Boolean = true,
    willpowerCustomHour: Int = 16,
    zeroRiskDefaultEnabled: Boolean = false,
    onToggleWillpowerNudges: (Boolean) -> Unit = {},
    onToggleWillpowerAutoWindow: (Boolean) -> Unit = {},
    onSelectWillpowerCustomHour: (Int) -> Unit = {},
    onToggleZeroRiskDefault: (Boolean) -> Unit = {},
    onPreviewWillpowerNudge: () -> Unit = {},
    onOpenTrustCenter: () -> Unit = {},
    onQuickAccessMessage: (String) -> Unit = {},
    onOpenDonationCenter: () -> Unit = {},
    updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    onCheckForUpdates: () -> Unit = {},
    uiSoundsEnabled: Boolean = true,
    uiSoundsVolume: Int = RitualSoundPack.DEFAULT_UI_VOLUME_PERCENT,
    onToggleUiSounds: (Boolean) -> Unit = {},
    onUiSoundsVolumeChange: (Int) -> Unit = {},
    onPreviewUiSounds: () -> Unit = {},
    notificationSummary: String = "Calm alerts & quiet hours",
    onOpenNotifications: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDeletePhotosConfirm by remember { mutableStateOf(false) }
    var showAddActivity by remember { mutableStateOf(false) }
    var newActivity by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            }
        }

        // Clean profile header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = "Profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp).clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier.size(54.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Person, contentDescription = null)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(profile?.displayName.orEmpty().ifBlank { "Cadence member" }, style = MaterialTheme.typography.titleLarge)
                    Text(email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            EditorialRule()
        }

        // Appearance
        item {
            SectionHeader(title = "Appearance")
            EditorialRow(
                title = "Dark charcoal mode",
                subtitle = if (darkTheme) "Deep charcoal dark theme active" else "Warm off-white light theme active",
                trailing = {
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = { wantDark ->
                            onToggleTheme(wantDark)
                            onSelectThemeId(if (wantDark) CadenceThemeId.NOCTURNAL_MINT else CadenceThemeId.DAYLIGHT_PAPER)
                        }
                    )
                }
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CadenceThemeId.entries.forEach { t ->
                    val sel = themeId == t
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                            .clickable { onSelectThemeId(t) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            t.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Ritual & UI sounds
        item {
            SectionHeader(title = "Ritual & UI sounds")
            EditorialRow(
                title = "Gentle sound cues",
                subtitle = if (uiSoundsEnabled) {
                    "Auto-mutes in Silent & Vibrate mode"
                } else {
                    "All focus, milestone, and dial cues muted"
                },
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.VolumeUp,
                        contentDescription = null,
                        tint = if (uiSoundsEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailing = {
                    Switch(
                        checked = uiSoundsEnabled,
                        onCheckedChange = onToggleUiSounds,
                        modifier = Modifier.testTag("settings_ui_sounds_toggle")
                    )
                },
                showDivider = false
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cue volume · ${uiSoundsVolume}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiSoundsEnabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onPreviewUiSounds,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_ui_sounds_preview_button")
                    ) {
                        Text("Preview")
                    }
                }
                Slider(
                    value = uiSoundsVolume.toFloat(),
                    onValueChange = { onUiSoundsVolumeChange(it.roundToInt()) },
                    valueRange = RitualSoundPack.MIN_UI_VOLUME_PERCENT.toFloat()..RitualSoundPack.MAX_UI_VOLUME_PERCENT.toFloat(),
                    enabled = uiSoundsEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_ui_sounds_volume_slider")
                )
            }
            EditorialRow(
                title = "Notifications",
                subtitle = notificationSummary,
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                showDivider = false,
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("settings_notifications_row")
            )
            EditorialRule()
        }

        // Activity Categories Manager
        item {
            SectionHeader(
                title = "Activity categories",
                actionLabel = "+ Add",
                onActionClick = { showAddActivity = true }
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DefaultActivityCategories.BASE.forEach { base ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(base, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                customActivities.forEach { custom ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { onRemoveCustomActivity(custom) }
                            .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(custom, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Icon(Icons.Outlined.Close, contentDescription = "Remove $custom", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }

        // Guide & Stamps
        item {
            SectionHeader(title = "Stamps & guide")
            EditorialRow(
                title = "Session Stamps archive",
                subtitle = "View, share, or remove your saved local stamps",
                onClick = onOpenStampsArchive
            )
            EditorialRow(
                title = "Replay onboarding tutorial",
                subtitle = "Walk through focus sessions, blocking, stamps, and analytics",
                leading = { Icon(Icons.Outlined.School, contentDescription = null, modifier = Modifier.size(20.dp)) },
                onClick = onReplayTutorial
            )
        }

        if (willpowerInsight != null) {
            item {
                WillpowerSettingsSection(
                    nudgesEnabled = willpowerNudgesEnabled,
                    useAutoWindow = willpowerUseAutoWindow,
                    customHour = willpowerCustomHour,
                    zeroRiskDefault = zeroRiskDefaultEnabled,
                    detectedInsight = willpowerInsight,
                    onToggleNudges = onToggleWillpowerNudges,
                    onToggleAutoWindow = onToggleWillpowerAutoWindow,
                    onSelectCustomHour = onSelectWillpowerCustomHour,
                    onToggleZeroRiskDefault = onToggleZeroRiskDefault,
                    onPreviewNudge = onPreviewWillpowerNudge
                )
            }
        }

        // Zero-Friction Entry (Quick Settings tile + Launcher App Shortcuts)
        item {
            SectionHeader(title = "Quick access")
            EditorialRow(
                title = "Quick Settings tile",
                subtitle = "Add Cadence Focus to your shade for one-tap focus sessions",
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.DashboardCustomize,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailing = {
                    TextButton(
                        onClick = {
                            CadenceFocusTileService.requestPinTile(context, onQuickAccessMessage)
                        },
                        modifier = Modifier.testTag("settings_add_qs_tile_button")
                    ) {
                        Text("Add")
                    }
                },
                onClick = {
                    CadenceFocusTileService.requestPinTile(context, onQuickAccessMessage)
                },
                modifier = Modifier.testTag("settings_qs_tile_row")
            )
            EditorialRow(
                title = "App shortcuts",
                subtitle = "Long-press the Cadence icon for 25m Focus, 5m Starter, Stopwatch, or Shield",
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                showDivider = false,
                modifier = Modifier.testTag("settings_app_shortcuts_row")
            )
        }

        // Trust Center entry (live summary across all 5 optional permissions)
        item {
            val trustSnapshot = remember(context, usageGranted, accessibilityEnabled) {
                readLivePermissionSnapshot(context, accessibilityEnabled)
            }
            SectionHeader(title = "Privacy & permissions")
            EditorialRow(
                title = "Trust Center",
                subtitle = "${trustSnapshot.summaryLabel} · Legal, feedback & data controls",
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                showDivider = false,
                onClick = onOpenTrustCenter,
                modifier = Modifier.testTag("settings_trust_center_row")
            )
        }

        // Indie Support & Direct Updates
        item {
            val updateSubtitle = when (updateCheckState) {
                UpdateCheckState.Checking -> "Checking GitHub Releases…"
                is UpdateCheckState.UpToDate -> "Up to date · v${updateCheckState.currentVersion}"
                is UpdateCheckState.UpdateAvailable -> "v${updateCheckState.release.displayVersion} ready to download"
                UpdateCheckState.NotConfigured -> "v${BuildConfig.VERSION_NAME} · link your GitHub repo to enable checks"
                is UpdateCheckState.Error -> updateCheckState.message
                UpdateCheckState.Idle -> "Current version v${BuildConfig.VERSION_NAME} · check GitHub Releases"
            }
            SectionHeader(title = "Support & updates")
            EditorialRow(
                title = "Support Cadence",
                subtitle = "Optional UPI tip · help fund the $25 Google Play launch",
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = onOpenDonationCenter,
                modifier = Modifier.testTag("settings_support_cadence_row")
            )
            EditorialRow(
                title = "Check for updates",
                subtitle = updateSubtitle,
                leading = {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = if (updateCheckState is UpdateCheckState.UpdateAvailable) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailing = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                },
                showDivider = false,
                onClick = onCheckForUpdates,
                modifier = Modifier.testTag("settings_check_updates_row")
            )
        }

        // Read-only Free vs Cadence Pro preview (no fake checkout!)
        item {
            SectionHeader(title = "Plans (informational)")
            EditorialRow(
                title = "Free",
                subtitle = "Focus timer, starter blocking rules, Usage Access analytics, local Session Stamps, and cloud sync.",
                trailing = {
                    Text("Active", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            )
            EditorialRow(
                title = "Cadence Pro (preview)",
                subtitle = "Future plan for extended themes, unlimited schedules, and advanced insights. No payment required today.",
                showDivider = false
            )
        }

        // Data & Account
        item {
            SectionHeader(title = "Data & account")
            EditorialRow(
                title = "Export my data (JSON)",
                subtitle = "Prepare a portable copy of your Cadence records",
                leading = { Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(20.dp)) },
                onClick = onRequestExport
            )
            EditorialRow(
                title = "Sign out",
                leading = { Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(20.dp)) },
                onClick = onSignOut
            )
            EditorialRow(
                title = "Delete all account data",
                subtitle = "Removes cloud records and local stamp photos permanently",
                leading = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp)) },
                showDivider = false,
                onClick = { showDeleteConfirm = true }
            )
        }
    }

    if (showAddActivity) {
        AlertDialog(
            onDismissRequest = { showAddActivity = false },
            title = { Text("Add activity category") },
            text = {
                OutlinedTextField(
                    value = newActivity,
                    onValueChange = { newActivity = it.take(24) },
                    label = { Text("Category name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newActivity.isNotBlank()) onAddCustomActivity(newActivity.trim())
                    newActivity = ""
                    showAddActivity = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddActivity = false }) { Text("Cancel") } }
        )
    }

    if (showDeletePhotosConfirm) {
        AlertDialog(
            onDismissRequest = { showDeletePhotosConfirm = false },
            title = { Text("Remove all local photos?") },
            text = { Text("This deletes every Session Stamp photo stored on this device. Your focus history and text stamps remain.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAllStampPhotos()
                    showDeletePhotosConfirm = false
                }) { Text("Delete photos", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeletePhotosConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete all account data?") },
            text = { Text("This permanently deletes your Cadence cloud records, local preferences, and saved Session Stamp photos.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteAllData()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }

    if (exportJsonState is UiState.Success) {
        AlertDialog(
            onDismissRequest = onClearExport,
            title = { Text("Export ready") },
            text = { Text(exportJsonState.data.take(600) + if (exportJsonState.data.length > 600) "\n..." else "") },
            confirmButton = { TextButton(onClick = onClearExport) { Text("Done") } }
        )
    }
}
