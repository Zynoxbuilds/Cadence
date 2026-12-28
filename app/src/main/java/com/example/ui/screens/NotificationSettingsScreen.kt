package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.DateUtils
import com.example.domain.NotificationCategory
import com.example.domain.NotificationPolicyEngine
import com.example.domain.NotificationPreferences
import com.example.ui.components.EditorialRow
import com.example.ui.components.EditorialRule
import com.example.ui.components.SectionHeader
import kotlin.math.roundToInt

@Composable
fun NotificationSettingsScreen(
    prefs: NotificationPreferences,
    osPermissionGranted: Boolean,
    unreadCount: Int,
    onBack: () -> Unit,
    onRequestPermission: () -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onToggleCategory: (NotificationCategory, Boolean) -> Unit,
    onUpdateQuietHours: (enabled: Boolean, startMinutes: Int, endMinutes: Int) -> Unit,
    onDailyCapChange: (Int) -> Unit,
    onSendTestAlert: () -> Unit,
    onOpenAlertCenter: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val todayKey = remember { DateUtils.todayKey() }
    val sentToday = remember(prefs, todayKey) { NotificationPolicyEngine.effectiveSentToday(prefs, todayKey) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 44.dp),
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
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // OS Permission Status Banner when not granted
        if (!osPermissionGranted) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "System notifications are paused",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = "Allow notifications so Cadence can show live timer controls, gentle study nudges, and daily app-limit warnings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onRequestPermission,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("notif_permission_allow_button")
                            ) {
                                Text("Allow")
                            }
                            TextButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("App settings")
                            }
                        }
                    }
                }
            }
        }

        // Master Switch
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (prefs.masterEnabled) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (prefs.masterEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = if (prefs.masterEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Cadence notifications",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (prefs.masterEnabled) {
                                "Calm alerts with one-tap actions"
                            } else {
                                "All alerts and scheduled nudges paused"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.masterEnabled,
                        onCheckedChange = onToggleMaster,
                        modifier = Modifier.testTag("notif_master_toggle")
                    )
                }
            }
        }

        // Categories
        item {
            SectionHeader(title = "Categories")
            NotificationCategory.entries.forEachIndexed { idx, cat ->
                val icon = when (cat) {
                    NotificationCategory.FOCUS -> Icons.Outlined.Timer
                    NotificationCategory.TASKS_SCHEDULES -> Icons.Outlined.CalendarToday
                    NotificationCategory.STREAK_WILLPOWER -> Icons.Outlined.Bolt
                    NotificationCategory.SHIELD_LIMITS -> Icons.Outlined.Shield
                }
                val checked = prefs.isCategoryEnabled(cat)
                EditorialRow(
                    title = cat.label,
                    subtitle = cat.description,
                    leading = {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (checked && prefs.masterEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailing = {
                        Switch(
                            checked = checked,
                            enabled = prefs.masterEnabled,
                            onCheckedChange = { onToggleCategory(cat, it) },
                            modifier = Modifier.testTag("notif_cat_${cat.name.lowercase()}")
                        )
                    },
                    showDivider = idx != NotificationCategory.entries.lastIndex
                )
            }
            EditorialRule()
        }

        // Quiet Hours & Anti-Fatigue
        item {
            SectionHeader(title = "Quiet hours & pacing")
            EditorialRow(
                title = "Quiet hours",
                subtitle = if (prefs.quietHoursEnabled) {
                    "Silences nudges ${NotificationPolicyEngine.formatMinutesOfDay(prefs.quietStartMinutes)} – ${NotificationPolicyEngine.formatMinutesOfDay(prefs.quietEndMinutes)}"
                } else {
                    "Nudges allowed anytime"
                },
                leading = {
                    Icon(
                        Icons.Outlined.Bedtime,
                        contentDescription = null,
                        tint = if (prefs.quietHoursEnabled && prefs.masterEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailing = {
                    Switch(
                        checked = prefs.quietHoursEnabled,
                        enabled = prefs.masterEnabled,
                        onCheckedChange = { onUpdateQuietHours(it, prefs.quietStartMinutes, prefs.quietEndMinutes) },
                        modifier = Modifier.testTag("notif_quiet_hours_toggle")
                    )
                },
                showDivider = false
            )

            if (prefs.quietHoursEnabled && prefs.masterEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HourStepperCard(
                        label = "Starts",
                        minutesOfDay = prefs.quietStartMinutes,
                        onStep = { deltaHours ->
                            val next = ((prefs.quietStartMinutes + deltaHours * 60) % 1440 + 1440) % 1440
                            onUpdateQuietHours(true, next, prefs.quietEndMinutes)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    HourStepperCard(
                        label = "Ends",
                        minutesOfDay = prefs.quietEndMinutes,
                        onStep = { deltaHours ->
                            val next = ((prefs.quietEndMinutes + deltaHours * 60) % 1440 + 1440) % 1440
                            onUpdateQuietHours(true, prefs.quietStartMinutes, next)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Smart daily cap · ${prefs.dailyCap}/day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (prefs.masterEnabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$sentToday of ${prefs.dailyCap} sent today",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Slider(
                    value = prefs.dailyCap.toFloat(),
                    onValueChange = { onDailyCapChange(it.roundToInt()) },
                    valueRange = NotificationPolicyEngine.MIN_DAILY_CAP.toFloat()..NotificationPolicyEngine.MAX_DAILY_CAP.toFloat(),
                    steps = NotificationPolicyEngine.MAX_DAILY_CAP - NotificationPolicyEngine.MIN_DAILY_CAP - 1,
                    enabled = prefs.masterEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notif_daily_cap_slider")
                )
                Text(
                    text = "Live focus timer and session completions always bypass quiet hours and the daily cap.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            EditorialRule()
        }

        // Actions: Test Preview & Alert Center
        item {
            SectionHeader(title = "Preview & history")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onSendTestAlert,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("notif_send_test_button")
                ) {
                    Text("Send test alert")
                }
                OutlinedButton(
                    onClick = onOpenAlertCenter,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("notif_open_alert_center_button")
                ) {
                    Text(if (unreadCount > 0) "Alerts ($unreadCount)" else "Alert center")
                }
            }
        }
    }
}

@Composable
private fun HourStepperCard(
    label: String,
    minutesOfDay: Int,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onStep(-1) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease $label hour", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = NotificationPolicyEngine.formatMinutesOfDay(minutesOfDay),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = { onStep(1) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Increase $label hour", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
