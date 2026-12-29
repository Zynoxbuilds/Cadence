package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.domain.GardenSnapshot
import com.example.domain.SpecimenGrowthTier
import com.example.domain.WeeklySpecimen
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.DisplaySerifFamily

/**
 * Interactive conservatory hero card inside the Progress Hub replacing the static single emblem.
 * Shows weekly subject-shaped specimens across two shelves, mist state, and tap-to-inspect.
 */
@Composable
fun ProgressHubGardenHero(
    snapshot: GardenSnapshot,
    streakDays: Int,
    longestStreak: Long,
    totalFocusMinutes: Int,
    selectedWeekKey: String?,
    onSelectSpecimen: (WeeklySpecimen) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val current = snapshot.currentSpecimen
    val tierProgress = SpecimenGrowthTier.progressToNext(current.totalMinutes)
    val minsToNext = SpecimenGrowthTier.minutesToNext(current.totalMinutes)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("progress_hub_garden_hero"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top editorial header & mist status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Botanical Conservatory",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplaySerifFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${current.species.displayName} · ${current.growthTier.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (snapshot.isMistActive) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (snapshot.isMistActive) Icons.Outlined.CloudQueue else Icons.Outlined.WbSunny,
                        contentDescription = null,
                        tint = if (snapshot.isMistActive) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = snapshot.mistStatusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (snapshot.isMistActive) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Full painterly glasshouse conservatory
            ConservatoryGardenScene(
                snapshot = snapshot,
                selectedWeekKey = selectedWeekKey,
                onSelectSpecimen = { spec ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectSpecimen(spec)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(238.dp)
                    .clip(RoundedCornerShape(20.dp)),
                compactPreview = false
            )

            Text(
                text = snapshot.mistMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // Conservatory stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GardenMiniStat("Weeks", "${snapshot.totalWeeksGrown}")
                GardenMiniStat("Blooms", "${snapshot.bloomCount}")
                GardenMiniStat("Streak", "${streakDays}d")
                GardenMiniStat("Total", DateUtils.formatDuration(totalFocusMinutes))
            }

            MinimalProgressBar(progress = tierProgress, height = 6.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (minsToNext > 0) {
                        "${minsToNext}m more this week for next growth tier"
                    } else {
                        "Full Conservatory Crown reached this week"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Tap any pot",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun GardenMiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = ChronoNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Compact sunlit/misted conservatory preview card on Home opening the Progress Hub garden.
 */
@Composable
fun HomeGardenPreviewCard(
    snapshot: GardenSnapshot,
    onOpenGarden: () -> Unit,
    modifier: Modifier = Modifier
) {
    val current = snapshot.currentSpecimen
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenGarden)
            .testTag("home_botanical_garden_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ConservatoryGardenScene(
                snapshot = snapshot,
                selectedWeekKey = null,
                onSelectSpecimen = { onOpenGarden() },
                compactPreview = true,
                modifier = Modifier
                    .size(width = 92.dp, height = 98.dp)
                    .clip(RoundedCornerShape(14.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (snapshot.isMistActive) Icons.Outlined.CloudQueue else Icons.Outlined.Eco,
                        contentDescription = null,
                        tint = if (snapshot.isMistActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = snapshot.mistStatusLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (snapshot.isMistActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = current.species.displayName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DisplaySerifFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${current.growthTier.label} · ${DateUtils.formatDuration(current.totalMinutes)} this week",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Open conservatory →",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/**
 * Editorial detail sheet displayed when tapping any potted specimen inside the conservatory.
 */
@Composable
fun SpecimenDetailDialog(
    specimen: WeeklySpecimen,
    onFocusSubject: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = null,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(156.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    SpecimenPortraitCanvas(
                        specimen = specimen,
                        modifier = Modifier.size(144.dp)
                    )
                }
                Text(
                    text = specimen.weekLabel,
                    style = ChronoNumberStyle.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = specimen.species.displayName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = DisplaySerifFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = specimen.species.scientificName,
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = specimen.species.lore,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    GardenMiniStat("Focus", DateUtils.formatDuration(specimen.totalMinutes))
                    GardenMiniStat("Sessions", "${specimen.sessionCount}")
                    GardenMiniStat("Sprouts", "${specimen.zeroRiskCount}")
                }
                Text(
                    text = "Dominant subject: ${specimen.dominantSubject} · ${specimen.growthTier.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                MinimalProgressBar(
                    progress = SpecimenGrowthTier.progressToNext(specimen.totalMinutes),
                    height = 5.dp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onFocusSubject(specimen.dominantSubject) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("specimen_focus_subject_button")
            ) {
                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Focus ${specimen.dominantSubject}")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Close")
            }
        }
    )
}
