package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.WillpowerDipEngine
import com.example.domain.WillpowerDipInsight
import com.example.system.WillpowerNudgeScheduler
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ObsidianRoomAccent
import com.example.ui.theme.ObsidianRoomGlass
import com.example.ui.theme.ObsidianRoomGlassBorder

/**
 * Proactive rounded botanical card on Home showing the user's willpower-dip window
 * and offering a one-tap 5-minute Zero-Risk starter session.
 */
@Composable
fun HomeWillpowerDipCard(
    insight: WillpowerDipInsight,
    nudgesEnabled: Boolean,
    onStartStarter: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = insight.isActiveNow
    val containerColor = if (active) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (active) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val accentColor = if (active) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_willpower_dip_card"),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (active) Icons.Outlined.HealthAndSafety else Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (active) "Dip window active" else "Zero-Risk safety net",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = insight.windowLabel,
                            style = ChronoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            color = accentColor
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (nudgesEnabled) insight.source.confidenceLabel else "Nudge off",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Text(
                text = if (active) {
                    "${insight.reason} Start a gentle 5-minute block — exit anytime and keep your streak."
                } else {
                    "${insight.reason} One quiet nudge awaits when momentum tends to dip."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStartStarter,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("home_start_zero_risk_button")
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Start 5m Zero-Risk",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_willpower_tune_button")
                ) {
                    Text("Tune", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Calm inline toggle strip on Focus Studio idle screen for enabling Zero-Risk Study Mode.
 */
@Composable
fun FocusZeroRiskToggleCard(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val reduced = LocalReducedMotion.current
    val bg by animateColorAsState(
        targetValue = if (enabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        else MaterialTheme.colorScheme.surface,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "zeroRiskBg"
    )
    val border by animateColorAsState(
        targetValue = if (enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.outlineVariant,
        animationSpec = tween(if (reduced) 0 else 180),
        label = "zeroRiskBorder"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(16.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle(!enabled)
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("focus_zero_risk_toggle"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.HealthAndSafety,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = if (enabled) "Zero-Risk Mode active" else "Zero-Risk Study Mode",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (enabled) "Safe exit saves partial minutes & protects your streak"
                else "Tap for low-pressure focus with Safe Exit",
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle(it)
            },
            modifier = Modifier.testTag("focus_zero_risk_switch")
        )
    }
}

/** Quiet pill displayed inside the ambient dark Focus room when Zero-Risk protection is active. */
@Composable
fun ActiveZeroRiskBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(ObsidianRoomGlass)
            .border(1.dp, ObsidianRoomGlassBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("active_zero_risk_badge"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.HealthAndSafety,
            contentDescription = null,
            tint = ObsidianRoomAccent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "Zero-Risk · Safe Exit ready",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = ObsidianRoomAccent
        )
    }
}

/** Reassuring Safe Exit dialog shown when stopping early during Zero-Risk Study Mode. */
@Composable
fun ZeroRiskSafeExitDialog(
    elapsedMinutes: Int,
    onKeepFocusing: () -> Unit,
    onConfirmSafeExit: () -> Unit
) {
    val outcome = WillpowerDipEngine.computeSafeExitOutcome(elapsedMinutes)
    AlertDialog(
        onDismissRequest = onKeepFocusing,
        icon = {
            Icon(
                imageVector = Icons.Outlined.HealthAndSafety,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Take a Safe Exit?") },
        text = {
            Text(
                text = if (outcome.shouldLogPartial) {
                    "You've already focused for ${outcome.minutesToSave} minute${if (outcome.minutesToSave == 1) "" else "s"}. " +
                        "We'll log that partial time, grant gentle XP, and keep your streak completely safe."
                } else {
                    "No worries at all — stopping under a minute leaves zero penalty on your streak."
                }
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmSafeExit,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("safe_exit_confirm_button")
            ) {
                Text(
                    if (outcome.shouldLogPartial) "Save ${outcome.minutesToSave}m & exit"
                    else "Exit safely"
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onKeepFocusing,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Keep going")
            }
        }
    )
}

/** Settings section controlling smart Willpower-Dip Nudges & default Zero-Risk Mode. */
@Composable
fun WillpowerSettingsSection(
    nudgesEnabled: Boolean,
    useAutoWindow: Boolean,
    customHour: Int,
    zeroRiskDefault: Boolean,
    detectedInsight: WillpowerDipInsight,
    onToggleNudges: (Boolean) -> Unit,
    onToggleAutoWindow: (Boolean) -> Unit,
    onSelectCustomHour: (Int) -> Unit,
    onToggleZeroRiskDefault: (Boolean) -> Unit,
    onPreviewNudge: () -> Unit
) {
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    val presetHours = listOf(8, 10, 13, 15, 16, 17, 18, 19, 20, 21, 22)

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleNudges(true)
        }
    }

    val previewPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onPreviewNudge()
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "Willpower-dip & Zero-Risk")

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Master nudge switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                "Quiet daily dip nudge",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                "Max 1 calm reminder to launch a 5m Zero-Risk block",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = nudgesEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !WillpowerNudgeScheduler.hasNotificationPermission(context)
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleNudges(enable)
                            }
                        },
                        modifier = Modifier.testTag("settings_willpower_nudge_switch")
                    )
                }

                // Auto detection vs custom quiet hour
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (useAutoWindow) Icons.Outlined.AutoMode else Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                if (useAutoWindow) "Smart history detection" else "Custom nudge hour",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                "Active window: ${detectedInsight.windowLabel} · ${detectedInsight.source.confidenceLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = useAutoWindow,
                        onCheckedChange = onToggleAutoWindow,
                        modifier = Modifier.testTag("settings_willpower_auto_switch")
                    )
                }

                AnimatedVisibility(
                    visible = !useAutoWindow,
                    enter = fadeIn(tween(if (reduced) 0 else 180)) + expandVertically(),
                    exit = fadeOut(tween(if (reduced) 0 else 120)) + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetHours.forEach { hour ->
                            val selected = hour == customHour
                            Surface(
                                onClick = { onSelectCustomHour(hour) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_dip_hour_$hour")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = WillpowerDipEngine.formatHour(hour).replace(":00 ", " "),
                                        style = ChronoNumberStyle.copy(
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Default Zero-Risk toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.HealthAndSafety,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                "Default to Zero-Risk Mode",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                "Start idle focus sessions with Safe Exit enabled",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = zeroRiskDefault,
                        onCheckedChange = onToggleZeroRiskDefault,
                        modifier = Modifier.testTag("settings_zero_risk_default_switch")
                    )
                }

                EditorialSecondaryButton(
                    text = "Preview quiet nudge",
                    icon = Icons.Outlined.NotificationsActive,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !WillpowerNudgeScheduler.hasNotificationPermission(context)
                        ) {
                            previewPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onPreviewNudge()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_preview_willpower_nudge_button")
                )
            }
        }
    }
}
