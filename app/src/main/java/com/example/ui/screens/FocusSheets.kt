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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AmbientPreset
import com.example.data.AmbientScene
import com.example.data.DurationPickerStyle
import com.example.data.FocusTimerMode
import com.example.data.LocalFocusTimerState
import com.example.data.TimerVisualStyle
import com.example.ui.components.EditorialRow
import com.example.ui.components.sceneDrawableRes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientSceneSheet(
    currentScene: AmbientScene,
    onSelect: (AmbientScene) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Focus Room Scene", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            Text("Sets the atmosphere when your session goes full-screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.height(320.dp)
            ) {
                items(AmbientScene.entries) { scene ->
                    val selected = scene == currentScene
                    val resId = sceneDrawableRes(scene)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(98.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                onSelect(scene)
                                onDismiss()
                            }
                    ) {
                        if (resId != null) {
                            val preview = if (LocalInspectionMode.current) painterResource(resId) else null
                            AsyncImage(
                                model = resId,
                                contentDescription = scene.label,
                                placeholder = preview,
                                error = preview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.linearGradient(listOf(Color(0xFF0E1413), Color(0xFF1A2521))))
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(scene.label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                                Text(scene.subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusAudioSheet(
    currentPreset: AmbientPreset,
    volume: Int,
    audioPlaying: Boolean,
    customAudioUri: String,
    onSelectPreset: (AmbientPreset) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onTogglePreview: () -> Unit,
    onPickCustomAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Soundscapes", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                if (currentPreset != AmbientPreset.SILENT) {
                    TextButton(onClick = onTogglePreview, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (audioPlaying) "Mute" else "Preview")
                    }
                }
            }
            Text("Offline synthesized focus audio — zero copyright risk.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (currentPreset != AmbientPreset.SILENT) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Volume · $volume%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = volume.toFloat(),
                        onValueChange = { onVolumeChange(it.toInt()) },
                        valueRange = 5f..100f
                    )
                }
            }

            AmbientPreset.entries.forEach { preset ->
                val selected = preset == currentPreset
                EditorialRow(
                    title = preset.label,
                    subtitle = if (preset == AmbientPreset.CUSTOM && customAudioUri.isNotBlank()) "Custom local file loaded" else preset.subtitle,
                    trailing = {
                        if (selected) {
                            Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        } else if (preset == AmbientPreset.CUSTOM) {
                            Icon(Icons.Outlined.AudioFile, contentDescription = "Pick audio", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    onClick = {
                        if (preset == AmbientPreset.CUSTOM && customAudioUri.isBlank()) {
                            onPickCustomAudio()
                        } else {
                            onSelectPreset(preset)
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusFaceStyleSheet(
    currentStyle: TimerVisualStyle,
    onSelect: (TimerVisualStyle) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Timer & Clock Face", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(4.dp))
            TimerVisualStyle.entries.forEach { style ->
                EditorialRow(
                    title = style.label,
                    subtitle = style.subtitle,
                    trailing = {
                        if (style == currentStyle) {
                            Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    onClick = {
                        onSelect(style)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FocusOptionsSheet(
    timerState: LocalFocusTimerState,
    pickerStyle: DurationPickerStyle,
    keepScreenOn: Boolean,
    stopwatchTenths: Boolean,
    sessionNote: String,
    allActivities: List<String>,
    activeActivity: String,
    onNoteChange: (String) -> Unit,
    onSelectActivity: (String) -> Unit,
    onAddActivity: (String) -> Unit,
    onPickerStyleChange: (DurationPickerStyle) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onStopwatchTenthsChange: (Boolean) -> Unit,
    onPomodoroChange: (focusMin: Int, shortBreak: Int, longBreak: Int, cycles: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var showAddActivity by remember { mutableStateOf(false) }
    var newActivity by remember { mutableStateOf("") }
    val mode = FocusTimerMode.safeParse(timerState.timerMode)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Session Options", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Activity tag", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allActivities.forEach { act ->
                        val selected = act.equals(activeActivity, true)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onSelectActivity(act) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                act,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(999.dp))
                            .clickable { showAddActivity = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add activity", modifier = Modifier.size(16.dp))
                            Text("New", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = sessionNote,
                onValueChange = { onNoteChange(it.take(120)) },
                label = { Text("Session intention or note") },
                placeholder = { Text("e.g., Chapter 4 problems, draft intro") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (mode == FocusTimerMode.POMODORO) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Pomodoro rhythm", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Short break: ${timerState.breakMinutes}m", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = timerState.breakMinutes.toFloat(),
                        onValueChange = { onPomodoroChange(timerState.plannedMinutes, it.toInt().coerceIn(1, 30), timerState.longBreakMinutes, timerState.totalCycles) },
                        valueRange = 1f..30f
                    )
                    Text("Long break: ${timerState.longBreakMinutes}m", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = timerState.longBreakMinutes.toFloat(),
                        onValueChange = { onPomodoroChange(timerState.plannedMinutes, timerState.breakMinutes, it.toInt().coerceIn(5, 45), timerState.totalCycles) },
                        valueRange = 5f..45f
                    )
                    Text("Cycles before long break: ${timerState.totalCycles}", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = timerState.totalCycles.toFloat(),
                        onValueChange = { onPomodoroChange(timerState.plannedMinutes, timerState.breakMinutes, timerState.longBreakMinutes, it.toInt().coerceIn(1, 8)) },
                        valueRange = 1f..8f
                    )
                }
            }

            EditorialRow(
                title = "Duration picker style",
                subtitle = "Current: ${pickerStyle.label} (switch anytime)",
                trailing = {
                    TextButton(
                        onClick = {
                            onPickerStyleChange(if (pickerStyle == DurationPickerStyle.DIAL) DurationPickerStyle.WHEEL else DurationPickerStyle.DIAL)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (pickerStyle == DurationPickerStyle.DIAL) "Use Wheel" else "Use Dial")
                    }
                },
                showDivider = true
            )
            EditorialRow(
                title = "Keep screen awake",
                subtitle = "Ideal for desk clock and landscape focus",
                trailing = { Switch(checked = keepScreenOn, onCheckedChange = onKeepScreenOnChange) },
                showDivider = true
            )
            EditorialRow(
                title = "Show stopwatch tenths",
                subtitle = "Display crisp .1 second precision",
                trailing = { Switch(checked = stopwatchTenths, onCheckedChange = onStopwatchTenthsChange) },
                showDivider = false
            )
        }
    }

    if (showAddActivity) {
        AlertDialog(
            onDismissRequest = { showAddActivity = false },
            title = { Text("New activity category") },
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
                    if (newActivity.isNotBlank()) onAddActivity(newActivity.trim())
                    newActivity = ""
                    showAddActivity = false
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddActivity = false }) { Text("Cancel") } }
        )
    }
}
