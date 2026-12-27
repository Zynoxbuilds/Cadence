package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.AiPlanItem
import com.example.data.UiState
import com.example.domain.CoachBriefingEngine
import com.example.domain.WeeklyBriefing
import com.example.ui.theme.ChronoNumberStyle

@Composable
fun KoraWeeklyBriefingCard(
    briefingState: UiState<WeeklyBriefing>?,
    addedPlanKeys: Set<String>,
    onRefresh: () -> Unit,
    onAddBlock: (AiPlanItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Card header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(secondary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = secondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column {
                    Text(
                        text = "Weekly briefing",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val subtitle = when (briefingState) {
                        is UiState.Success -> "Updated ${DateUtils.friendlyDateLabel(briefingState.data.generatedDateKey)}"
                        is UiState.Loading -> "Reflecting on your real week..."
                        is UiState.Error -> "Could not load briefing"
                        null -> "Honest summary from your real stats"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (briefingState is UiState.Success || briefingState is UiState.Error) {
                TextButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("kora_refresh_briefing_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Refresh", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        AnimatedContent(
            targetState = briefingState,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
            label = "kora_briefing_state"
        ) { state ->
            when (state) {
                null -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Kora reads your last 7 days of focus sessions, tasks, streaks, and urges resisted to write a calm, honest check-in — plus realistic blocks ready for Planner.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        EditorialPrimaryButton(
                            text = "Generate Weekly Briefing",
                            icon = Icons.Outlined.AutoAwesome,
                            onClick = onRefresh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("kora_generate_briefing_button")
                        )
                    }
                }

                is UiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeBriefingShimmer()
                        Text(
                            text = "Looking at your focus rhythm, tasks, and urges resisted...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is UiState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ErrorBanner(state.message)
                        EditorialSecondaryButton(
                            text = "Try again",
                            onClick = onRefresh,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                is UiState.Success -> {
                    val b = state.data
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = b.headline,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = b.warmSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (b.strongestWin.isNotBlank()) {
                            BriefingHighlightPill(
                                label = "Strongest win",
                                body = b.strongestWin,
                                tint = primary,
                                icon = Icons.Outlined.Eco
                            )
                        }
                        if (b.gentleFocusArea.isNotBlank()) {
                            BriefingHighlightPill(
                                label = "Gentle focus area",
                                body = b.gentleFocusArea,
                                tint = secondary,
                                icon = Icons.Outlined.Lightbulb
                            )
                        }

                        if (b.nextSteps.isNotEmpty()) {
                            EditorialRule()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Next steps",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Steady pace: ${DateUtils.formatDuration(b.suggestedFocusMinutes)}/day",
                                        style = ChronoNumberStyle.copy(fontSize = 11.sp),
                                        color = primary
                                    )
                                }
                                b.nextSteps.forEachIndexed { idx, step ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            style = ChronoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                            color = secondary,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                        }

                        if (b.recommendedBlocks.isNotEmpty()) {
                            EditorialRule()
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Suggested for Planner",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                b.recommendedBlocks.forEach { block ->
                                    val key = CoachBriefingEngine.blockKey(block)
                                    PlanBlockPreviewCard(
                                        item = block,
                                        added = key in addedPlanKeys,
                                        onAdd = { onAddBlock(block) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BriefingHighlightPill(
    label: String,
    body: String,
    tint: androidx.compose.ui.graphics.Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.08f))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp).padding(top = 1.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = tint
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

/**
 * Calm rounded preview card for study blocks proposed by Kora Coach or Planner.
 * Flips smoothly from "Add" to "Added" once added to the user's Planner.
 */
@Composable
fun PlanBlockPreviewCard(
    item: AiPlanItem,
    added: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(
                1.dp,
                if (added) primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${DateUtils.friendlyDateLabel(DateUtils.offsetDateKey(item.dayOffset))} · ${DateUtils.formatMinutesOfDay(item.startMinutesOfDay)} · ${item.estimatedMinutes}m",
                style = ChronoNumberStyle.copy(fontSize = 11.sp),
                color = primary
            )
            Text(
                text = item.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Button(
            onClick = {
                if (!added) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAdd()
                }
            },
            enabled = !added,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (added) primary.copy(alpha = 0.14f) else primary,
                contentColor = if (added) primary else MaterialTheme.colorScheme.onPrimary,
                disabledContainerColor = primary.copy(alpha = 0.12f),
                disabledContentColor = primary
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("plan_block_add_${CoachBriefingEngine.blockKey(item)}")
        ) {
            Icon(
                imageVector = if (added) Icons.Outlined.Check else Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (added) "Added" else "Add",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}
