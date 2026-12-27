package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AmbientPreset
import com.example.domain.AmbientMixEngine
import com.example.domain.AmbientMixRecipe
import com.example.domain.AmbientMixState
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.LocalReducedMotion

private fun iconForLayer(preset: AmbientPreset): ImageVector = when (preset) {
    AmbientPreset.RAIN -> Icons.Outlined.WaterDrop
    AmbientPreset.BROWN_NOISE, AmbientPreset.PINK_NOISE, AmbientPreset.WHITE_NOISE -> Icons.Outlined.Waves
    AmbientPreset.LOFI_CHORD -> Icons.Outlined.MusicNote
    AmbientPreset.SOFT_PAD -> Icons.Outlined.GraphicEq
    AmbientPreset.DEEP_SPACE -> Icons.Outlined.BlurOn
    AmbientPreset.CUSTOM -> Icons.Outlined.AudioFile
    AmbientPreset.SILENT -> Icons.Outlined.VolumeOff
}

/**
 * Multi-layer Focus Audio Mixer sheet with curated one-tap recipes, master output volume,
 * independent per-channel faders, and optional local audio track layering.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientMixerSheet(
    mixState: AmbientMixState,
    masterVolume: Int,
    audioPlaying: Boolean,
    customAudioUri: String,
    onApplyRecipe: (AmbientMixRecipe) -> Unit,
    onToggleLayer: (AmbientPreset) -> Unit,
    onLayerVolumeChange: (AmbientPreset, Int) -> Unit,
    onMasterVolumeChange: (Int) -> Unit,
    onTogglePreview: () -> Unit,
    onClearMix: () -> Unit,
    onPickCustomAudio: () -> Unit,
    completionChimeEnabled: Boolean = true,
    onToggleCompletionChime: (Boolean) -> Unit = {},
    onPreviewCompletionChime: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val pulseTransition = rememberInfiniteTransition(label = "mixer_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mixer_pulse_alpha"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with live summary, Play/Pause, and Clear
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Soundscapes Mixer",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplaySerifFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${mixState.summaryLabel} · offline synthesis",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mixState.isSilent) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.primary
                    )
                }

                if (!mixState.isSilent) {
                    TextButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClearMix()
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("mixer_clear_button")
                    ) {
                        Text("Clear")
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePreview()
                        },
                        modifier = Modifier.testTag("mixer_preview_toggle")
                    ) {
                        Icon(
                            imageVector = if (audioPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (audioPlaying) "Pause preview" else "Play preview",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Master volume bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Master output",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "$masterVolume%",
                            style = ChronoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = masterVolume.toFloat(),
                        onValueChange = { onMasterVolumeChange(it.toInt()) },
                        valueRange = 5f..100f,
                        modifier = Modifier.testTag("mixer_master_slider")
                    )
                }
            }

            // Curated one-tap recipes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MIX RECIPES",
                    style = ChronoNumberStyle.copy(fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AmbientMixRecipe.entries.forEach { recipe ->
                        val selected = mixState.activeRecipe == recipe
                        Column(
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                )
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onApplyRecipe(recipe)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("mixer_recipe_${recipe.name.lowercase()}"),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = recipe.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = recipe.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Individual channel faders
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "BLEND LAYERS",
                    style = ChronoNumberStyle.copy(fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                AmbientMixEngine.mixableLayers.forEach { preset ->
                    val vol = mixState.volumeFor(preset)
                    val active = vol > 0
                    val isCustom = preset == AmbientPreset.CUSTOM
                    val customMissing = isCustom && customAudioUri.isBlank()
                    val dotAlpha = when {
                        active && audioPlaying && !reducedMotion -> pulseAlpha
                        active -> 1f
                        else -> 0.25f
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surface
                            )
                            .border(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
                                else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (customMissing) onPickCustomAudio() else onToggleLayer(preset)
                                }
                                .testTag("mixer_layer_${preset.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconForLayer(preset),
                                    contentDescription = preset.label,
                                    tint = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    if (active) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = dotAlpha))
                                        )
                                    }
                                }
                                Text(
                                    text = if (isCustom && customAudioUri.isNotBlank()) "Local file layered"
                                    else preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isCustom && customMissing) {
                                TextButton(
                                    onClick = onPickCustomAudio,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Pick")
                                }
                            } else {
                                Text(
                                    text = if (active) "$vol%" else "Off",
                                    style = ChronoNumberStyle.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!customMissing) {
                            Slider(
                                value = vol.toFloat(),
                                onValueChange = { onLayerVolumeChange(preset, it.toInt()) },
                                valueRange = 0f..100f,
                                colors = SliderDefaults.colors(
                                    activeTrackColor = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp)
                                    .testTag("mixer_slider_${preset.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            EditorialRule()
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Completion chime",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Warm singing bowl when a session ends",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPreviewCompletionChime()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mixer_chime_preview_button")
                ) {
                    Text("Preview")
                }
                androidx.compose.material3.Switch(
                    checked = completionChimeEnabled,
                    onCheckedChange = { enabled ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleCompletionChime(enabled)
                    },
                    modifier = Modifier.testTag("mixer_chime_toggle")
                )
            }
        }
    }
}

/**
 * Compact quiet Home feed card displaying the active soundscape blend with quick Play/Mute
 * and one-tap jump straight into the Focus tab mixer.
 */
@Composable
fun HomeSoundscapeCard(
    mixState: AmbientMixState,
    audioPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onOpenMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenMixer)
            .testTag("home_soundscape_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .border(
                    1.dp,
                    if (audioPlaying && !mixState.isSilent) MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(18.dp)
                )
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (!mixState.isSilent) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.GraphicEq,
                    contentDescription = null,
                    tint = if (!mixState.isSilent) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Focus Soundscapes",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = when {
                        mixState.isSilent -> "Tap to blend rain, brown noise & pads"
                        audioPlaying -> "Playing · ${mixState.summaryLabel}"
                        else -> "${mixState.summaryLabel} · tap to mix"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (audioPlaying && !mixState.isSilent) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!mixState.isSilent) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTogglePlay()
                    },
                    modifier = Modifier.testTag("home_soundscape_toggle_button")
                ) {
                    Icon(
                        imageVector = if (audioPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (audioPlaying) "Pause soundscape" else "Play soundscape",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                Text(
                    text = "Mix →",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
        }
    }
}
