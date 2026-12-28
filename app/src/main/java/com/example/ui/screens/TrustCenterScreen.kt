package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.data.UiState
import com.example.domain.LegalSection
import com.example.domain.PermissionStatusSnapshot
import com.example.domain.TrustCenterContent
import com.example.domain.TrustPermissionKind
import com.example.domain.UpdateCheckState
import com.example.system.UsageStatsHelper
import com.example.ui.components.CadencePillBadge
import com.example.ui.components.EditorialRow
import com.example.ui.components.EditorialRule
import com.example.ui.components.SectionHeader

private enum class LegalSheetType {
    PRIVACY, TERMS
}

fun readLivePermissionSnapshot(
    context: Context,
    accessibilityEnabled: Boolean
): PermissionStatusSnapshot {
    val usageGranted = UsageStatsHelper.hasUsageAccessPermission(context)
    val calendarGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val cameraGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    return PermissionStatusSnapshot(
        usageGranted = usageGranted,
        accessibilityEnabled = accessibilityEnabled,
        calendarGranted = calendarGranted,
        notificationsGranted = notifGranted,
        cameraGranted = cameraGranted
    )
}

/**
 * Dedicated Trust Center screen surfacing live optional permission statuses,
 * plain-English privacy commitments, in-app legal readers, email feedback,
 * and working export / delete data controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrustCenterScreen(
    accessibilityEnabled: Boolean,
    exportJsonState: UiState<String>?,
    onBack: () -> Unit,
    onRequestExport: () -> Unit,
    onClearExport: () -> Unit,
    onDeleteAllStampPhotos: () -> Unit,
    onDeleteAllData: () -> Unit,
    onNotifyMessage: (String) -> Unit = {},
    onOpenDonationCenter: () -> Unit = {},
    updateCheckState: UpdateCheckState = UpdateCheckState.Idle,
    onCheckForUpdates: () -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var snapshot by remember(accessibilityEnabled) {
        mutableStateOf(readLivePermissionSnapshot(context, accessibilityEnabled))
    }
    var activeLegalSheet by remember { mutableStateOf<LegalSheetType?>(null) }
    var showDeletePhotosConfirm by remember { mutableStateOf(false) }
    var showDeleteAccountConfirm by remember { mutableStateOf(false) }

    // Re-evaluate all optional permissions every time the user returns from Android Settings
    DisposableEffect(lifecycleOwner, accessibilityEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                snapshot = readLivePermissionSnapshot(context, accessibilityEnabled)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val calendarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        snapshot = readLivePermissionSnapshot(context, accessibilityEnabled)
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        snapshot = readLivePermissionSnapshot(context, accessibilityEnabled)
    }

    fun openAppDetailsSettings() {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    fun launchEmailFeedback() {
        val body = TrustCenterContent.buildFeedbackMailBody(
            appVersion = BuildConfig.VERSION_NAME,
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty()
        )
        val uri = Uri.parse(
            "mailto:${TrustCenterContent.SUPPORT_EMAIL}" +
                "?subject=${Uri.encode(TrustCenterContent.FEEDBACK_SUBJECT)}" +
                "&body=${Uri.encode(body)}"
        )
        val intent = Intent(Intent.ACTION_SENDTO, uri)
        val opened = runCatching {
            context.startActivity(intent)
        }.isSuccess
        if (!opened) {
            onNotifyMessage("No email app found — write to ${TrustCenterContent.SUPPORT_EMAIL}")
        }
    }

    fun shareExportJson(json: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Cadence data export")
            putExtra(Intent.EXTRA_TEXT, json)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share Cadence export"))
        }.onFailure {
            onNotifyMessage("Could not open share sheet right now.")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("trust_center_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Trust Center",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Calm live permission summary banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trust_center_summary_card"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = snapshot.summaryLabel,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Every permission is optional. Core focus timing works even with all switches off.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Live optional permissions audit
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Optional permissions")
                TrustPermissionKind.entries.forEachIndexed { idx, kind ->
                    val granted = snapshot.isGranted(kind)
                    EditorialRow(
                        title = kind.title,
                        subtitle = "${kind.shortPurpose}\n${kind.privacyNote}",
                        trailing = {
                            if (granted) {
                                CadencePillBadge(
                                    text = "On",
                                    color = MaterialTheme.colorScheme.primary,
                                    icon = Icons.Outlined.Check
                                )
                            } else {
                                TextButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when (kind) {
                                            TrustPermissionKind.USAGE_ACCESS -> {
                                                UsageStatsHelper.openUsageAccessSettings(context)
                                            }
                                            TrustPermissionKind.ACCESSIBILITY_SHIELD -> {
                                                UsageStatsHelper.openAccessibilitySettings(context)
                                            }
                                            TrustPermissionKind.CALENDAR_READ -> {
                                                calendarLauncher.launch(Manifest.permission.READ_CALENDAR)
                                            }
                                            TrustPermissionKind.NOTIFICATIONS -> {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    openAppDetailsSettings()
                                                }
                                            }
                                            TrustPermissionKind.CAMERA -> {
                                                openAppDetailsSettings()
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("trust_perm_${kind.name.lowercase()}")
                                ) {
                                    Text(kind.actionLabel)
                                }
                            }
                        },
                        showDivider = idx < TrustPermissionKind.entries.lastIndex,
                        onClick = {
                            if (granted) openAppDetailsSettings()
                        }
                    )
                }
            }
        }

        // Plain-English privacy promises
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "How Cadence protects your privacy")
                TrustCenterContent.privacyPromises.forEachIndexed { idx, promise ->
                    EditorialRow(
                        title = promise.title,
                        subtitle = promise.detail,
                        leading = {
                            Icon(
                                imageVector = if (idx == 0) Icons.Outlined.Lock else Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        showDivider = idx < TrustCenterContent.privacyPromises.lastIndex
                    )
                }
            }
        }

        // Legal reader & email feedback
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Legal & feedback")
                EditorialRow(
                    title = "Privacy Policy",
                    subtitle = "Plain-English summary · Updated ${TrustCenterContent.LEGAL_LAST_UPDATED}",
                    leading = { Icon(Icons.Outlined.Article, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeLegalSheet = LegalSheetType.PRIVACY
                    },
                    modifier = Modifier.testTag("trust_privacy_policy_row")
                )
                EditorialRow(
                    title = "Terms of Use",
                    subtitle = "Fair use & wellbeing notes · Updated ${TrustCenterContent.LEGAL_LAST_UPDATED}",
                    leading = { Icon(Icons.Outlined.Article, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeLegalSheet = LegalSheetType.TERMS
                    },
                    modifier = Modifier.testTag("trust_terms_row")
                )
                EditorialRow(
                    title = "Send feedback or report a bug",
                    subtitle = "Opens your email app with version & device info only",
                    leading = { Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    showDivider = false,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        launchEmailFeedback()
                    },
                    modifier = Modifier.testTag("trust_feedback_row")
                )
            }
        }

        // Independent support & app updates
        item {
            val updateSubtitle = when (updateCheckState) {
                UpdateCheckState.Checking -> "Checking GitHub Releases…"
                is UpdateCheckState.UpToDate -> "Up to date · v${updateCheckState.currentVersion}"
                is UpdateCheckState.UpdateAvailable -> "v${updateCheckState.release.displayVersion} ready to download"
                UpdateCheckState.NotConfigured -> "v${BuildConfig.VERSION_NAME} · link your GitHub repo to enable checks"
                is UpdateCheckState.Error -> updateCheckState.message
                UpdateCheckState.Idle -> "Current version v${BuildConfig.VERSION_NAME} · check GitHub Releases"
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Support & updates")
                EditorialRow(
                    title = "Support Cadence",
                    subtitle = "100% optional UPI tip · helps keep Cadence ad-free",
                    leading = {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenDonationCenter()
                    },
                    modifier = Modifier.testTag("trust_support_cadence_row")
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
                    trailing = { Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    showDivider = false,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCheckForUpdates()
                    },
                    modifier = Modifier.testTag("trust_check_updates_row")
                )
            }
        }

        // Data controls
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(title = "Your data")
                EditorialRow(
                    title = "Export my data (JSON)",
                    subtitle = "Create a portable copy you can review or share",
                    leading = { Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    onClick = onRequestExport,
                    modifier = Modifier.testTag("trust_export_row")
                )
                EditorialRow(
                    title = "Clear local stamp photos",
                    subtitle = "Deletes photos stored on this device · keeps text stamps",
                    leading = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    onClick = { showDeletePhotosConfirm = true },
                    modifier = Modifier.testTag("trust_clear_photos_row")
                )
                EditorialRow(
                    title = "Delete all account data",
                    subtitle = "Permanently deletes cloud records, preferences, and local photos",
                    leading = {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    showDivider = false,
                    onClick = { showDeleteAccountConfirm = true },
                    modifier = Modifier.testTag("trust_delete_account_row")
                )
            }
        }
    }

    activeLegalSheet?.let { sheetType ->
        LegalReaderSheet(
            title = if (sheetType == LegalSheetType.PRIVACY) "Privacy Policy" else "Terms of Use",
            sections = if (sheetType == LegalSheetType.PRIVACY) {
                TrustCenterContent.privacyPolicySections
            } else {
                TrustCenterContent.termsOfUseSections
            },
            onDismiss = { activeLegalSheet = null }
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
            dismissButton = {
                TextButton(onClick = { showDeletePhotosConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            title = { Text("Delete all account data?") },
            text = { Text("This permanently deletes your Cadence cloud records, local preferences, and saved Session Stamp photos.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteAccountConfirm = false
                    onDeleteAllData()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (exportJsonState is UiState.Success) {
        AlertDialog(
            onDismissRequest = onClearExport,
            title = { Text("Export ready") },
            text = {
                Text(
                    exportJsonState.data.take(600) +
                        if (exportJsonState.data.length > 600) "\n..." else ""
                )
            },
            confirmButton = {
                TextButton(onClick = { shareExportJson(exportJsonState.data) }) {
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = onClearExport) { Text("Done") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegalReaderSheet(
    title: String,
    sections: List<LegalSection>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Updated ${TrustCenterContent.LEGAL_LAST_UPDATED} · Plain-English summary",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            EditorialRule()
            sections.forEach { sec ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = sec.heading,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = sec.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Done")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}
