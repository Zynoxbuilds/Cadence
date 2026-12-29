package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.domain.CalendarFocusBlock
import com.example.domain.CalendarFocusEngine
import com.example.domain.CalendarSyncSnapshot
import com.example.ui.theme.ChronoNumberStyle

/**
 * Planner-tab card managing read-only device Calendar Sync, custom focus keywords,
 * and displaying matched Focus Blocks ready to launch with Shield armed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerCalendarSyncCard(
    snapshot: CalendarSyncSnapshot,
    selectedDate: String,
    onSetSyncEnabled: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onUpdateKeywords: (String) -> Unit,
    onStartBlock: (CalendarFocusBlock) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    var showKeywordsDialog by remember { mutableStateOf(false) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionDeniedNote = !granted
        if (granted) {
            onSetSyncEnabled(true)
        }
    }

    val dayBlocks = remember(snapshot.matchedBlocks, selectedDate) {
        CalendarFocusEngine.blocksForDate(snapshot.matchedBlocks, selectedDate)
    }
    val visibleBlocks = if (dayBlocks.isNotEmpty()) dayBlocks else snapshot.matchedBlocks.take(3)
    val showingSelectedDay = dayBlocks.isNotEmpty()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("planner_calendar_sync_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Calendar Sync",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            !snapshot.permissionGranted -> "Read-only · stays strictly on your device"
                            !snapshot.syncEnabled -> "Paused · tap switch to resume"
                            snapshot.isLoading -> "Checking upcoming events…"
                            snapshot.matchedBlocks.isNotEmpty() -> "${snapshot.matchedBlocks.size} Focus Block${if (snapshot.matchedBlocks.size == 1) "" else "s"} in next 7 days"
                            else -> "Connected · no matching blocks yet"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (snapshot.permissionGranted) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRefresh()
                        },
                        modifier = Modifier.testTag("calendar_sync_refresh_button")
                    ) {
                        if (snapshot.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Refresh calendar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = snapshot.syncEnabled,
                        onCheckedChange = { enabled ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSetSyncEnabled(enabled)
                        },
                        modifier = Modifier.testTag("calendar_sync_toggle")
                    )
                }
            }

            if (!snapshot.permissionGranted) {
                Text(
                    text = "Connect your device calendar to pull events tagged ${snapshot.keywords.take(3).joinToString(", ")} into your schedule with quiet Shield reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (permissionDeniedNote) {
                    Text(
                        text = "Calendar permission was declined. You can allow it anytime in Android Settings to enable Focus-Block Sync.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.READ_CALENDAR) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("calendar_connect_button")
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Connect Calendar")
                }
            } else if (snapshot.syncEnabled) {
                // Active keyword chips + edit CTA
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        snapshot.keywords.take(4).forEach { kw ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = kw,
                                    style = ChronoNumberStyle.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (snapshot.keywords.size > 4) {
                            Text(
                                text = "+${snapshot.keywords.size - 4}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    TextButton(
                        onClick = { showKeywordsDialog = true },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("calendar_edit_keywords_button")
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Keywords")
                    }
                }

                if (snapshot.isLoading && visibleBlocks.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ListRowShimmer()
                        ListRowShimmer()
                    }
                } else if (visibleBlocks.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        BotanicalLineIllustration(
                            motif = BotanicalEmptyMotif.CALENDAR,
                            size = 52.dp
                        )
                        Text(
                            text = "No upcoming events match your keywords yet. Add #focus to a calendar title, or customize your keywords above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    if (!showingSelectedDay) {
                        Text(
                            text = "Upcoming Focus Blocks",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        visibleBlocks.forEach { block ->
                            SyncedCalendarBlockRow(
                                block = block,
                                showDate = !showingSelectedDay,
                                onStart = { onStartBlock(block) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showKeywordsDialog) {
        CalendarKeywordsDialog(
            initialCsv = snapshot.keywordsCsv,
            onSave = { csv ->
                onUpdateKeywords(csv)
                showKeywordsDialog = false
            },
            onDismiss = { showKeywordsDialog = false }
        )
    }
}

@Composable
private fun SyncedCalendarBlockRow(
    block: CalendarFocusBlock,
    showDate: Boolean,
    onStart: () -> Unit
) {
    val dotColor = if (block.event.calendarColor != 0) Color(block.event.calendarColor) else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (block.isActiveNow) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
            )
            .border(
                1.dp,
                if (block.isActiveNow) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(14.dp)
            )
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = block.event.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val datePrefix = if (showDate && block.event.dateKey.isNotBlank()) {
                "${DateUtils.friendlyDateLabel(block.event.dateKey)} · "
            } else ""
            Text(
                text = "$datePrefix${block.startTimeLabel} · ${block.durationMinutes}m · ${block.matchedKeyword}",
                style = ChronoNumberStyle.copy(fontSize = 11.sp),
                color = if (block.isActiveNow) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(
            onClick = onStart,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("calendar_start_block_${block.event.id}")
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(2.dp))
            Text(if (block.isActiveNow) "Shield" else "Start")
        }
    }
}

@Composable
private fun CalendarKeywordsDialog(
    initialCsv: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(initialCsv) { mutableStateOf(initialCsv) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Focus Block Keywords") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cadence matches any calendar event whose title or description contains one of these comma-separated words or tags.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Keywords") },
                    placeholder = { Text(CalendarFocusEngine.DEFAULT_KEYWORDS_CSV) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_keywords_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("calendar_keywords_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Compact status toggle card inside the Shield tab for Calendar Auto-Shield reminders.
 */
@Composable
fun ShieldCalendarAutoCard(
    snapshot: CalendarSyncSnapshot,
    onToggleAutoShield: (Boolean) -> Unit,
    onOpenPlanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val ready = snapshot.permissionGranted && snapshot.syncEnabled
    val nextBlock = snapshot.nextUpcomingBlock

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = !ready, onClick = onOpenPlanner)
            .testTag("shield_calendar_auto_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .border(
                    1.dp,
                    if (ready && snapshot.autoShieldEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (ready && snapshot.autoShieldEnabled) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = if (ready && snapshot.autoShieldEnabled) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Calendar Auto-Shield",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        !snapshot.permissionGranted -> "Connect device calendar in Planner"
                        !snapshot.syncEnabled -> "Calendar Sync is paused in Planner"
                        !snapshot.autoShieldEnabled -> "Block reminders paused"
                        nextBlock != null -> "Next: ${nextBlock.event.title} · ${nextBlock.startTimeLabel}"
                        else -> "Watching for tagged Focus Blocks"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (ready) {
                Switch(
                    checked = snapshot.autoShieldEnabled,
                    onCheckedChange = { enabled ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleAutoShield(enabled)
                    },
                    modifier = Modifier.testTag("shield_calendar_auto_toggle")
                )
            } else {
                OutlinedButton(
                    onClick = onOpenPlanner,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Set up")
                }
            }
        }
    }
}
