package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.Achievement
import com.example.data.FocusSession
import com.example.data.SessionStatus
import com.example.data.StudyTask
import com.example.data.UsagePeriod
import com.example.data.UserProfile
import com.example.system.UsageSnapshot
import com.example.system.UsageStatsHelper
import com.example.ui.components.AppIconImage
import com.example.ui.components.EditorialMasthead
import com.example.ui.components.EditorialRow
import com.example.ui.components.EditorialRule
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricStatTile
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.activityColorFor

@Composable
fun InsightsScreen(
    profile: UserProfile,
    sessions: List<FocusSession>,
    tasks: List<StudyTask>,
    achievements: List<Achievement>,
    usageSnapshot: UsageSnapshot,
    xpEarnedToday: Int,
    distractionLimitMinutes: Int,
    onRefreshUsage: () -> Unit,
    onOpenSettings: () -> Unit,
    screenTimeGoalMinutes: Int = 180,
    onUpdateScreenTimeGoal: (Int) -> Unit = {},
    onUpdateFocusGoals: (daily: Int, weekly: Int) -> Unit = { _, _ -> },
    selectedPeriod: UsagePeriod = UsagePeriod.WEEK,
    onSelectPeriod: (UsagePeriod) -> Unit = {},
    distractionEventsCount: Int = 0
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    var showFocusGoalDialog by remember { mutableStateOf(false) }
    var showScreenGoalDialog by remember { mutableStateOf(false) }

    val periodKeys = remember(selectedPeriod) {
        when (selectedPeriod) {
            UsagePeriod.TODAY -> listOf(DateUtils.todayKey())
            UsagePeriod.WEEK -> DateUtils.currentWeekKeysMonToSun()
            UsagePeriod.MONTH -> DateUtils.currentMonthKeys()
        }
    }
    val completedSessions = remember(sessions, periodKeys) {
        val keySet = periodKeys.toSet()
        sessions.filter { it.status == SessionStatus.COMPLETED.name && it.dateKey in keySet }
    }
    val totalFocusMinutes = remember(completedSessions) { completedSessions.sumOf { it.actualMinutes.toInt() } }
    val sessionCount = completedSessions.size
    val avgMinutes = if (sessionCount > 0) totalFocusMinutes / sessionCount else 0

    val dailyGoal = profile.dailyGoalMinutes.toInt().coerceAtLeast(15)
    val weeklyGoal = profile.weeklyGoalMinutes.toInt().coerceAtLeast(60)
    val targetForPeriod = when (selectedPeriod) {
        UsagePeriod.TODAY -> dailyGoal
        UsagePeriod.WEEK -> weeklyGoal
        UsagePeriod.MONTH -> weeklyGoal * 4
    }
    val goalPercent = ((totalFocusMinutes.toFloat() / targetForPeriod.toFloat()) * 100f).toInt().coerceAtMost(999)

    val byActivity = remember(completedSessions) {
        completedSessions
            .groupBy { it.subjectName.ifBlank { "Study" } }
            .mapValues { (_, list) -> list.sumOf { it.actualMinutes.toInt() } }
            .entries
            .sortedByDescending { it.value }
    }

    val chartSeries = remember(completedSessions, periodKeys, selectedPeriod) {
        when (selectedPeriod) {
            UsagePeriod.TODAY -> listOf("Today" to totalFocusMinutes)
            UsagePeriod.WEEK -> periodKeys.map { k ->
                DateUtils.dayShortLabel(k).take(1) to completedSessions.filter { it.dateKey == k }.sumOf { it.actualMinutes.toInt() }
            }
            UsagePeriod.MONTH -> periodKeys.chunked(7).mapIndexed { idx, chunk ->
                "W${idx + 1}" to completedSessions.filter { it.dateKey in chunk }.sumOf { it.actualMinutes.toInt() }
            }
        }
    }

    val bestDay = remember(completedSessions, periodKeys) {
        periodKeys.map { k -> k to completedSessions.filter { it.dateKey == k }.sumOf { it.actualMinutes.toInt() } }
            .maxByOrNull { it.second }
            ?.takeIf { it.second > 0 }
    }

    val periodScreenGoal = when (selectedPeriod) {
        UsagePeriod.TODAY -> screenTimeGoalMinutes
        UsagePeriod.WEEK -> screenTimeGoalMinutes * 7
        UsagePeriod.MONTH -> screenTimeGoalMinutes * 30
    }.coerceAtLeast(30)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            EditorialMasthead(
                indexLabel = DateUtils.periodRangeLabel(selectedPeriod),
                title = "Analytics"
            )
        }

        // Today | Week | Month switcher
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UsagePeriod.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { onSelectPeriod(period) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = period.shortLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // --- SECTION 1: FOCUS ANALYTICS (Forest Primary) ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionHeader(
                    title = "Focus analytics",
                    actionLabel = "Edit goals",
                    onActionClick = { showFocusGoalDialog = true }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    MetricStatTile(
                        label = "Focused",
                        value = DateUtils.formatDuration(totalFocusMinutes),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = "Sessions",
                        value = "$sessionCount",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricStatTile(
                        label = "Average",
                        value = DateUtils.formatDuration(avgMinutes),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
                MinimalProgressBar(progress = (totalFocusMinutes.toFloat() / targetForPeriod.toFloat()).coerceIn(0f, 1f))
                Text(
                    text = "$goalPercent% of ${DateUtils.formatDuration(targetForPeriod)} ${selectedPeriod.shortLabel.lowercase()} target" +
                        (bestDay?.let { " · Peak: ${DateUtils.friendlyDateLabel(it.first)} (${DateUtils.formatDuration(it.second)})" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Calm bar trend chart
                if (chartSeries.size > 1) {
                    val maxBar = (chartSeries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                    val primary = MaterialTheme.colorScheme.primary
                    val track = MaterialTheme.colorScheme.outlineVariant
                    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
                        val colW = size.width / chartSeries.size
                        val barW = (colW * 0.44f).coerceAtMost(32.dp.toPx())
                        chartSeries.forEachIndexed { idx, (_, mins) ->
                            val r = if (mins > 0) (mins.toFloat() / maxBar.toFloat()).coerceIn(0.08f, 1f) else 0.04f
                            val h = size.height * r
                            drawRoundRect(
                                color = if (mins > 0) primary else track,
                                topLeft = Offset(idx * colW + (colW - barW) / 2f, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        chartSeries.forEach { (lbl, _) ->
                            Text(
                                lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }

                // Activity breakdown
                if (byActivity.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("By activity", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    byActivity.forEach { (activity, mins) ->
                        val frac = if (totalFocusMinutes > 0) mins.toFloat() / totalFocusMinutes.toFloat() else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(activity, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground)
                                Text(
                                    "${DateUtils.formatDuration(mins)} (${(frac * 100).toInt()}%)",
                                    style = ChronoNumberStyle.copy(fontSize = 12.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            MinimalProgressBar(
                                progress = frac,
                                activeColor = activityColorFor(activity, isDark),
                                height = 4.dp
                            )
                        }
                    }
                }
            }
        }

        // Streak & milestones summary
        item {
            EditorialRow(
                title = "${profile.currentStreak}-day focus streak",
                subtitle = "Longest: ${profile.longestStreak} days · ${profile.streakFreezesAvailable} freezes available",
                leading = {
                    androidx.compose.material3.Icon(
                        Icons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                },
                showDivider = true
            )
        }

        // --- SECTION 2: SCREEN-TIME ANALYTICS (Strictly Separated — Muted Slate Blue) ---
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Screen-time analytics (separate)",
                    actionLabel = "Budget",
                    onActionClick = { showScreenGoalDialog = true }
                )
                if (!usageSnapshot.permissionGranted) {
                    EmptyStateCard(
                        icon = Icons.Outlined.BarChart,
                        title = "Usage Access needed",
                        subtitle = "Real device screen time stays separate from focus sessions. Grant Usage Access to view ${selectedPeriod.label.lowercase()} usage.",
                        actionLabel = "Grant Usage Access",
                        onAction = {
                            UsageStatsHelper.openUsageAccessSettings(context)
                            onRefreshUsage()
                        },
                        motif = com.example.ui.components.BotanicalEmptyMotif.SPROUT
                    )
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        MetricStatTile(
                            label = "Total screen",
                            value = DateUtils.formatDuration(usageSnapshot.totalMinutes),
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatTile(
                            label = "Productive",
                            value = DateUtils.formatDuration(usageSnapshot.studyMinutes),
                            accent = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricStatTile(
                            label = "Distracting",
                            value = DateUtils.formatDuration(usageSnapshot.distractionMinutes),
                            accent = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    MinimalProgressBar(
                        progress = (usageSnapshot.totalMinutes.toFloat() / periodScreenGoal.toFloat()).coerceIn(0f, 1f),
                        activeColor = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "${DateUtils.formatDuration(usageSnapshot.totalMinutes)} of ${DateUtils.formatDuration(periodScreenGoal)} ${selectedPeriod.shortLabel.lowercase()} budget · $distractionEventsCount shield pauses logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (usageSnapshot.permissionGranted && usageSnapshot.entries.isNotEmpty()) {
            item {
                Text("Top apps (${selectedPeriod.label})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(usageSnapshot.entries.take(10), key = { it.packageName }) { app ->
                EditorialRow(
                    title = app.appName,
                    subtitle = app.category,
                    leading = {
                        AppIconImage(packageName = app.packageName, contentDescription = app.appName, size = 34.dp)
                    },
                    trailing = {
                        Text(
                            DateUtils.formatDuration(app.minutesToday),
                            style = ChronoNumberStyle.copy(fontSize = 13.sp),
                            color = if (app.category == "Distraction") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    }
                )
            }
        }
    }

    if (showFocusGoalDialog) {
        var daily by remember { mutableIntStateOf(dailyGoal) }
        var weekly by remember { mutableIntStateOf(weeklyGoal) }
        AlertDialog(
            onDismissRequest = { showFocusGoalDialog = false },
            title = { Text("Focus goals") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Daily: ${DateUtils.formatDuration(daily)}", style = MaterialTheme.typography.labelLarge)
                    Slider(value = daily.toFloat(), onValueChange = { daily = (it.toInt() / 15) * 15 }, valueRange = 15f..360f)
                    Text("Weekly: ${DateUtils.formatDuration(weekly)}", style = MaterialTheme.typography.labelLarge)
                    Slider(value = weekly.toFloat(), onValueChange = { weekly = (it.toInt() / 30) * 30 }, valueRange = 60f..2400f)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateFocusGoals(daily, weekly)
                    showFocusGoalDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showFocusGoalDialog = false }) { Text("Cancel") } }
        )
    }

    if (showScreenGoalDialog) {
        var stGoal by remember { mutableIntStateOf(screenTimeGoalMinutes) }
        AlertDialog(
            onDismissRequest = { showScreenGoalDialog = false },
            title = { Text("Daily screen-time budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(DateUtils.formatDuration(stGoal), style = ChronoNumberStyle.copy(fontSize = 28.sp), color = MaterialTheme.colorScheme.secondary)
                    Slider(value = stGoal.toFloat(), onValueChange = { stGoal = (it.toInt() / 15) * 15 }, valueRange = 30f..480f)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateScreenTimeGoal(stGoal)
                    showScreenGoalDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showScreenGoalDialog = false }) { Text("Cancel") } }
        )
    }
}
