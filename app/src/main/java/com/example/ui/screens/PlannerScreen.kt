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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.DefaultActivityCategories
import com.example.data.DifficultyLevel
import com.example.data.DisciplineMode
import com.example.data.PriorityLevel
import com.example.data.RecurrenceType
import com.example.data.ScheduleType
import com.example.data.StudySchedule
import com.example.data.StudyTask
import com.example.data.Subject
import com.example.data.SubjectColorKey
import com.example.data.TaskStatus
import com.example.data.TaskType
import com.example.data.UsagePeriod
import com.example.domain.CalendarFocusBlock
import com.example.domain.CalendarSyncSnapshot
import com.example.domain.ProposedSlot
import com.example.ui.components.AnimatedTaskRow
import com.example.ui.components.EditorialMasthead
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.EditorialRow
import com.example.ui.components.EditorialRule
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PlannerCalendarSyncCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChronoNumberStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerScreen(
    selectedDate: String,
    subjects: List<Subject>,
    tasks: List<StudyTask>,
    proposedSchedule: List<ProposedSlot>,
    customActivities: List<String> = emptyList(),
    onSelectDate: (String) -> Unit,
    onAddTask: (
        title: String,
        notes: String,
        subject: Subject?,
        type: TaskType,
        prio: PriorityLevel,
        diff: DifficultyLevel,
        estMin: Int,
        dueDate: String,
        schedDate: String,
        startMin: Int?,
        recurrence: RecurrenceType
    ) -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onStartFocus: (StudyTask) -> Unit,
    onAddSubject: (String, SubjectColorKey, Int, PriorityLevel, String) -> Unit,
    onDeleteSubject: (String) -> Unit,
    onGenerateSmartPlan: (missedOnly: Boolean) -> Unit,
    onApplySchedule: () -> Unit,
    onClearSchedulePreview: () -> Unit,
    schedules: List<StudySchedule> = emptyList(),
    onAddSchedule: (String, ScheduleType, String, List<Int>, Int, Int, DisciplineMode) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleSchedule: (StudySchedule) -> Unit = {},
    onDeleteSchedule: (String) -> Unit = {},
    onStartScheduledSession: (StudySchedule) -> Unit = {},
    calendarSyncState: CalendarSyncSnapshot = CalendarSyncSnapshot(),
    onSetCalendarSyncEnabled: (Boolean) -> Unit = {},
    onRefreshCalendarSync: () -> Unit = {},
    onUpdateCalendarKeywords: (String) -> Unit = {},
    onStartCalendarBlock: (CalendarFocusBlock) -> Unit = {}
) {
    var viewMode by remember { mutableStateOf(UsagePeriod.TODAY) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var showAddScheduleDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }

    val allActivities = remember(customActivities) {
        (DefaultActivityCategories.BASE + customActivities).distinctBy { it.lowercase() }
    }
    val selectedIsoDay = remember(selectedDate) { DateUtils.isoDayOfWeek(selectedDate) }
    val dayTasks = remember(tasks, selectedDate) {
        tasks.filter {
            it.scheduledDate == selectedDate || (it.scheduledDate.isBlank() && it.dueDate == selectedDate)
        }.sortedBy { it.scheduledStartMinutes ?: 9999L }
    }
    val daySchedules = remember(schedules, selectedIsoDay) {
        schedules.filter { selectedIsoDay in it.daysOfWeek }
            .sortedBy { it.startMinutes }
    }
    val weekKeys = remember { DateUtils.currentWeekKeysMonToSun() }
    val monthCells = remember(monthOffset) { DateUtils.monthCalendarGrid(monthOffset) }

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
                indexLabel = DateUtils.friendlyDateLabel(selectedDate),
                title = "Schedule",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { showAddScheduleDialog = true },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("add_schedule_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Block", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            )
        }

        // Today | Week | Month segmented selector
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                UsagePeriod.entries.forEach { mode ->
                    val selected = viewMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { viewMode = mode },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.shortLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Read-only device Calendar Sync & Focus Blocks card
        item {
            PlannerCalendarSyncCard(
                snapshot = calendarSyncState,
                selectedDate = selectedDate,
                onSetSyncEnabled = onSetCalendarSyncEnabled,
                onRefresh = onRefreshCalendarSync,
                onUpdateKeywords = onUpdateCalendarKeywords,
                onStartBlock = onStartCalendarBlock
            )
        }

        // Week strip
        if (viewMode == UsagePeriod.WEEK) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekKeys.forEach { key ->
                        val isSelected = key == selectedDate
                        val hasScheduled = tasks.any { it.scheduledDate == key } ||
                            schedules.any { it.enabled && DateUtils.isoDayOfWeek(key) in it.daysOfWeek }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { onSelectDate(key) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = DateUtils.dayShortLabel(key).take(1),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateUtils.dayNumberLabel(key),
                                style = ChronoNumberStyle.copy(fontSize = 15.sp),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                            )
                            if (hasScheduled) {
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full real Month calendar grid with indicator dots
        if (viewMode == UsagePeriod.MONTH) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { monthOffset -= 1 }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month")
                        }
                        Text(
                            text = DateUtils.monthYearLabel(monthOffset),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        IconButton(onClick = { monthOffset += 1 }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    monthCells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { cell ->
                                val isSel = cell.dateKey == selectedDate
                                val hasCompleted = tasks.any { it.scheduledDate == cell.dateKey && it.status == TaskStatus.COMPLETED.name }
                                val hasBlock = schedules.any { it.enabled && DateUtils.isoDayOfWeek(cell.dateKey) in it.daysOfWeek }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSel -> MaterialTheme.colorScheme.primary
                                                cell.isToday -> MaterialTheme.colorScheme.surface
                                                else -> androidx.compose.ui.graphics.Color.Transparent
                                            }
                                        )
                                        .clickable { onSelectDate(cell.dateKey) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = cell.dayOfMonth.toString(),
                                        style = ChronoNumberStyle.copy(fontSize = 13.sp),
                                        color = when {
                                            isSel -> MaterialTheme.colorScheme.onPrimary
                                            !cell.inCurrentMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                            else -> MaterialTheme.colorScheme.onBackground
                                        }
                                    )
                                    if (hasCompleted || hasBlock) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSel -> MaterialTheme.colorScheme.onPrimary
                                                        hasCompleted -> MaterialTheme.colorScheme.primary
                                                        else -> MaterialTheme.colorScheme.secondary
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scheduled Focus & Blocking Windows for the selected day
        item {
            SectionHeader(
                title = "Scheduled blocks · ${daySchedules.size}",
                actionLabel = "+ Task",
                onActionClick = { showAddTaskDialog = true }
            )
        }

        if (daySchedules.isEmpty() && dayTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CalendarMonth,
                    title = "Open day",
                    subtitle = "Schedule recurring focus sessions or automatic app-blocking windows for ${DateUtils.friendlyDateLabel(selectedDate)}.",
                    actionLabel = "Schedule a focus block",
                    onAction = { showAddScheduleDialog = true },
                    motif = com.example.ui.components.BotanicalEmptyMotif.BRANCH
                )
            }
        } else {
            items(daySchedules, key = { it.id }) { sched ->
                val isBlockWindow = sched.scheduleType == ScheduleType.BLOCK_SCHEDULE.name
                val endMin = (sched.startMinutes + sched.durationMinutes).toInt().coerceAtMost(1439)
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.width(66.dp)) {
                            Text(
                                DateUtils.formatMinutesOfDay(sched.startMinutes.toInt()).replace(" AM", "a").replace(" PM", "p"),
                                style = ChronoNumberStyle.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                DateUtils.formatMinutesOfDay(endMin).replace(" AM", "a").replace(" PM", "p"),
                                style = ChronoNumberStyle.copy(fontSize = 11.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(36.dp)
                                .background(if (isBlockWindow) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(sched.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (sched.disciplineMode == DisciplineMode.STRICT.name || isBlockWindow) {
                                    Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                                }
                                Text(
                                    "${sched.subjectName.ifBlank { "Focus" }} · ${DateUtils.formatDuration(sched.durationMinutes.toInt())}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { onStartScheduledSession(sched) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = "Start scheduled session", tint = MaterialTheme.colorScheme.primary)
                        }
                        Switch(
                            checked = sched.enabled,
                            onCheckedChange = { onToggleSchedule(sched) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onDeleteSchedule(sched.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Remove", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    EditorialRule()
                }
            }

            if (dayTasks.isNotEmpty()) {
                item {
                    SectionHeader(title = "Tasks · ${dayTasks.size}")
                }
                items(dayTasks, key = { it.id }) { task ->
                    val done = task.status == TaskStatus.COMPLETED.name
                    AnimatedTaskRow(
                        title = task.title,
                        subtitle = buildString {
                            if (task.subjectName.isNotBlank()) append(task.subjectName).append(" · ")
                            append(DateUtils.formatDuration(task.estimatedMinutes.toInt()))
                            task.scheduledStartMinutes?.let {
                                append(" · ").append(DateUtils.formatMinutesOfDay(it.toInt()))
                            }
                        },
                        done = done,
                        onToggle = { onToggleTask(task) },
                        onStartFocus = { onStartFocus(task) },
                        onDelete = { onDeleteTask(task.id) }
                    )
                }
            }
        }

        // Smart suggestion link
        if (proposedSchedule.isEmpty()) {
            item {
                TextButton(
                    onClick = { onGenerateSmartPlan(false) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Suggest balanced slots for pending tasks", style = MaterialTheme.typography.labelLarge)
                }
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Suggested schedule (${proposedSchedule.size})", style = MaterialTheme.typography.titleMedium)
                    proposedSchedule.take(4).forEach { slot ->
                        Text(
                            "${DateUtils.friendlyDateLabel(slot.scheduledDate)} · ${DateUtils.formatMinutesOfDay(slot.startMinutes)} — ${slot.task.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EditorialPrimaryButton(text = "Apply", onClick = onApplySchedule, modifier = Modifier.weight(1f))
                        TextButton(onClick = onClearSchedulePreview) { Text("Dismiss") }
                    }
                }
            }
        }
    }

    if (showAddScheduleDialog) {
        var title by remember { mutableStateOf("") }
        var activity by remember { mutableStateOf(allActivities.firstOrNull() ?: "Study") }
        var startHour by remember { mutableIntStateOf(9) }
        var durationMin by remember { mutableIntStateOf(60) }
        var enableBlocking by remember { mutableStateOf(true) }
        val days = remember { mutableStateListOf(1, 2, 3, 4, 5) }
        val dayPairs = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")

        AlertDialog(
            onDismissRequest = { showAddScheduleDialog = false },
            title = { Text("Schedule focus block") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        label = { Text("Title") },
                        placeholder = { Text("Deep Work Morning") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        allActivities.take(6).forEach { act ->
                            val sel = activity == act
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                    .clickable { activity = act }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(act, style = MaterialTheme.typography.labelSmall, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground)
                            }
                        }
                    }
                    Text("Start: ${DateUtils.formatMinutesOfDay(startHour * 60)}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = startHour.toFloat(), onValueChange = { startHour = it.toInt() }, valueRange = 5f..22f)
                    Text("Duration: ${DateUtils.formatDuration(durationMin)}", style = MaterialTheme.typography.labelSmall)
                    Slider(value = durationMin.toFloat(), onValueChange = { durationMin = (it.toInt() / 15) * 15 }, valueRange = 15f..240f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        dayPairs.forEach { (num, lbl) ->
                            val sel = num in days
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable {
                                        if (sel) {
                                            if (days.size > 1) days.remove(num)
                                        } else days.add(num)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Block apps automatically", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = enableBlocking, onCheckedChange = { enableBlocking = it })
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val sType = if (enableBlocking) ScheduleType.BLOCK_SCHEDULE else ScheduleType.STUDY_ROUTINE
                    val dMode = if (enableBlocking) DisciplineMode.STRICT else DisciplineMode.MANUAL
                    onAddSchedule(
                        title.trim().ifBlank { "$activity Block" },
                        sType,
                        activity,
                        days.sorted(),
                        startHour * 60,
                        durationMin,
                        dMode
                    )
                    showAddScheduleDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddScheduleDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddTaskDialog) {
        var taskTitle by remember { mutableStateOf("") }
        var estMinutes by remember { mutableIntStateOf(30) }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Add task for ${DateUtils.friendlyDateLabel(selectedDate)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it.take(100) },
                        label = { Text("Task title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Estimate: ${estMinutes}m", style = MaterialTheme.typography.labelSmall)
                    Slider(value = estMinutes.toFloat(), onValueChange = { estMinutes = (it.toInt() / 5) * 5 }, valueRange = 10f..180f)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (taskTitle.isNotBlank()) {
                        onAddTask(
                            taskTitle.trim(),
                            "",
                            subjects.firstOrNull(),
                            TaskType.TASK,
                            PriorityLevel.MEDIUM,
                            DifficultyLevel.MEDIUM,
                            estMinutes,
                            selectedDate,
                            selectedDate,
                            null,
                            RecurrenceType.NONE
                        )
                    }
                    showAddTaskDialog = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") } }
        )
    }
}
