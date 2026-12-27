package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.DuoPair
import com.example.data.ParticipantFocusStatus
import com.example.domain.DuoDayProgress
import com.example.domain.DuoStreakEngine
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * Calm, living focus presence dot for silent body-doubling.
 * Honors [LocalReducedMotion] by settling to a crisp static indicator.
 */
@Composable
fun LiveFocusDot(
    status: ParticipantFocusStatus,
    modifier: Modifier = Modifier,
    dotSize: Dp = 10.dp
) {
    val reduced = LocalReducedMotion.current
    val primary = MaterialTheme.colorScheme.primary
    val breakAmber = Color(0xFFD99A2B)
    val muted = MaterialTheme.colorScheme.outlineVariant

    val coreColor = when (status) {
        ParticipantFocusStatus.FOCUSING -> primary
        ParticipantFocusStatus.BREAK -> breakAmber
        ParticipantFocusStatus.DONE -> primary.copy(alpha = 0.72f)
        ParticipantFocusStatus.READY -> Color.Transparent
    }
    val pulseActive = status == ParticipantFocusStatus.FOCUSING && !reduced
    val haloScale: Float
    val haloAlpha: Float
    if (pulseActive) {
        val transition = rememberInfiniteTransition(label = "live_focus_dot")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dot_halo"
        )
        haloScale = 1f + p * 1.15f
        haloAlpha = (1f - p) * 0.36f
    } else {
        haloScale = 1f
        haloAlpha = 0f
    }

    Canvas(modifier = modifier.size(dotSize * 2f)) {
        val r = (dotSize.toPx() / 2f)
        if (haloAlpha > 0f) {
            drawCircle(
                color = primary.copy(alpha = haloAlpha),
                radius = r * haloScale,
                center = center
            )
        }
        if (status == ParticipantFocusStatus.READY) {
            drawCircle(
                color = muted,
                radius = r * 0.85f,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
            )
        } else {
            drawCircle(color = coreColor, radius = r * 0.88f, center = center)
        }
    }
}

private fun copyDuoCode(context: Context, code: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Cadence Duo Code", code))
}

private fun shareDuoCode(context: Context, code: String) {
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "Let's start a Cadence Duo Streak! Both focus 15 minutes a day to grow it. Enter code: $code"
        )
    }
    context.startActivity(Intent.createChooser(share, "Share Duo Invite Code"))
}

private fun statusCaption(status: ParticipantFocusStatus): String = when (status) {
    ParticipantFocusStatus.FOCUSING -> "Focusing now"
    ParticipantFocusStatus.BREAK -> "On a short break"
    ParticipantFocusStatus.DONE -> "Finished a block"
    ParticipantFocusStatus.READY -> "Ready when you are"
}

@Composable
private fun DuoGoalMiniBar(
    label: String,
    minutes: Int,
    goal: Int,
    tint: Color,
    trailingIcon: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val targetFraction = (minutes.toFloat() / goal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "duo_goal_bar"
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) trailingIcon()
            }
            Text(
                text = "${minutes.coerceAtMost(999)}/${goal}m",
                style = ChronoNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                color = if (minutes >= goal) tint else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(tint.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceAtLeast(if (minutes > 0) 0.06f else 0f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(tint)
            )
        }
    }
}

/**
 * Compact Duo Streak card displayed on the Home screen.
 * Shows unpaired invite CTA, waiting 6-character code, or live mutual 15m streak progress + Wave button.
 */
@Composable
fun HomeDuoStreakCard(
    pair: DuoPair?,
    currentUid: String,
    onOpenRooms: () -> Unit,
    onWave: () -> Unit,
    onCreateDuo: () -> Unit,
    onJoinByCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var showPairDialog by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(pair?.lastWaveAtEpochMs) {
        while (pair != null && pair.lastWaveAtEpochMs > 0L) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clickable {
                if (pair == null) showPairDialog = true else onOpenRooms()
            }
            .padding(18.dp)
            .testTag("home_duo_streak_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pair == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.11f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.GroupAdd,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Duo Streak",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Pair with a friend via 6-character code · both focus 15m daily",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
                TextButton(
                    onClick = { showPairDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("home_duo_pair_button")
                ) {
                    Text("Pair up", style = MaterialTheme.typography.labelLarge, color = primary)
                }
            }
        } else {
            val today = remember { DateUtils.todayKey() }
            val yesterday = remember { DateUtils.offsetDateKey(-1) }
            val progress = remember(pair, currentUid, today, yesterday) {
                DuoStreakEngine.computeProgress(pair, currentUid, today, yesterday)
            }

            if (progress.isWaitingForPartner) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Waiting for partner",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Share your code so both of you can study silently together",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                copyDuoCode(context, pair.inviteCode)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, "Copy Duo code", modifier = Modifier.size(18.dp), tint = primary)
                        }
                        IconButton(
                            onClick = { shareDuoCode(context, pair.inviteCode) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, "Share Duo code", modifier = Modifier.size(18.dp), tint = primary)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(primary.copy(alpha = 0.08f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pair.inviteCode.chunked(3).joinToString(" · "),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = primary
                    )
                }
            } else {
                // Active paired Duo Streak view
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        LiveFocusDot(status = progress.partnerStatus, dotSize = 9.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "With ${progress.partnerName.substringBefore(' ')}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val recentWave = progress.lastWaveFromPartnerAtMs > 0L &&
                                (nowMs - progress.lastWaveFromPartnerAtMs) <= DuoStreakEngine.RECENT_WAVE_WINDOW_MS
                            Text(
                                text = if (recentWave) {
                                    "${progress.lastWaveFromPartnerName} waved · ${DuoStreakEngine.formatWaveAge(progress.lastWaveFromPartnerAtMs, nowMs)}"
                                } else {
                                    statusCaption(progress.partnerStatus)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (recentWave) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(primary.copy(alpha = 0.1f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (progress.bothGoalMet) Icons.Outlined.LocalFireDepartment else Icons.Outlined.Eco,
                                contentDescription = "Shared Duo Streak",
                                tint = primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${progress.effectiveStreakDays}d",
                                style = ChronoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = primary
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onWave()
                            },
                            modifier = Modifier.size(48.dp).testTag("home_duo_wave_button")
                        ) {
                            Icon(
                                Icons.Outlined.WavingHand,
                                contentDescription = "Send silent wave",
                                tint = secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DuoGoalMiniBar(
                        label = "You",
                        minutes = progress.myMinutesToday,
                        goal = progress.dailyGoalMinutes,
                        tint = primary,
                        trailingIcon = if (progress.myGoalMet) {
                            { Icon(Icons.Outlined.CheckCircle, null, tint = primary, modifier = Modifier.size(12.dp)) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                    DuoGoalMiniBar(
                        label = progress.partnerName.substringBefore(' '),
                        minutes = progress.partnerMinutesToday,
                        goal = progress.dailyGoalMinutes,
                        tint = secondary,
                        trailingIcon = if (progress.partnerGoalMet) {
                            { Icon(Icons.Outlined.CheckCircle, null, tint = secondary, modifier = Modifier.size(12.dp)) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showPairDialog) {
        DuoPairDialog(
            onDismiss = { showPairDialog = false },
            onCreate = {
                showPairDialog = false
                onCreateDuo()
            },
            onJoinByCode = { code ->
                showPairDialog = false
                onJoinByCode(code)
            }
        )
    }
}

/**
 * Full Duo Streak & Silent Body-Doubling hero card inside the renovated Rooms Hub.
 */
@Composable
fun DuoPartnerHeroCard(
    pair: DuoPair?,
    currentUid: String,
    onCreateDuo: () -> Unit,
    onJoinByCode: (String) -> Unit,
    onWave: () -> Unit,
    onLeaveDuo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var codeInput by remember { mutableStateOf("") }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(pair?.lastWaveAtEpochMs) {
        while (pair != null && pair.lastWaveAtEpochMs > 0L) {
            nowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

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
        if (pair == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.GroupAdd, null, tint = primary, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text(
                        text = "Shared Duo Streak",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Both focus 15 min daily to keep your streak growing",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = DuoStreakEngine.normalizeDuoCode(it) },
                    label = { Text("6-char code") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("duo_code_input")
                )
                Button(
                    onClick = {
                        if (DuoStreakEngine.isValidDuoCode(codeInput)) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onJoinByCode(codeInput)
                            codeInput = ""
                        }
                    },
                    enabled = DuoStreakEngine.isValidDuoCode(codeInput),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(52.dp).testTag("duo_join_btn")
                ) {
                    Text("Pair")
                }
            }

            OutlinedButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCreateDuo()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("duo_create_btn")
            ) {
                Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Generate invite code")
            }
        } else {
            val today = remember { DateUtils.todayKey() }
            val yesterday = remember { DateUtils.offsetDateKey(-1) }
            val progress: DuoDayProgress = remember(pair, currentUid, today, yesterday) {
                DuoStreakEngine.computeProgress(pair, currentUid, today, yesterday)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    LiveFocusDot(status = progress.partnerStatus, dotSize = 11.dp)
                    Column {
                        Text(
                            text = if (progress.isWaitingForPartner) "Duo invite ready" else progress.partnerName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (progress.isWaitingForPartner) {
                                "Send this 6-character code to your friend"
                            } else {
                                statusCaption(progress.partnerStatus)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!progress.isWaitingForPartner) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(primary.copy(alpha = 0.1f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                if (progress.bothGoalMet) Icons.Outlined.LocalFireDepartment else Icons.Outlined.Eco,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${progress.effectiveStreakDays}d",
                                style = ChronoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                                color = primary
                            )
                        }
                        Text(
                            text = "Best ${progress.longestStreakDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (progress.isWaitingForPartner) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(primary.copy(alpha = 0.08f))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = pair.inviteCode.chunked(3).joinToString(" · "),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = primary
                    )
                    Row {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                copyDuoCode(context, pair.inviteCode)
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, "Copy invite code", tint = primary)
                        }
                        IconButton(
                            onClick = { shareDuoCode(context, pair.inviteCode) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Outlined.Share, "Share invite code", tint = primary)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    DuoGoalMiniBar(
                        label = "You",
                        minutes = progress.myMinutesToday,
                        goal = progress.dailyGoalMinutes,
                        tint = primary,
                        trailingIcon = if (progress.myGoalMet) {
                            { Icon(Icons.Outlined.CheckCircle, null, tint = primary, modifier = Modifier.size(13.dp)) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                    DuoGoalMiniBar(
                        label = progress.partnerName.substringBefore(' '),
                        minutes = progress.partnerMinutesToday,
                        goal = progress.dailyGoalMinutes,
                        tint = secondary,
                        trailingIcon = if (progress.partnerGoalMet) {
                            { Icon(Icons.Outlined.CheckCircle, null, tint = secondary, modifier = Modifier.size(13.dp)) }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                }

                val summaryMessage = when {
                    progress.bothGoalMet -> "Both locked in today — your Duo Streak is safe."
                    progress.myGoalMet -> "You did your 15m! Waiting quietly on ${progress.partnerName.substringBefore(' ')}."
                    progress.partnerGoalMet -> "${progress.partnerName.substringBefore(' ')} hit 15m — ${progress.dailyGoalMinutes - progress.myMinutesToday}m left for you."
                    else -> "Both focus ${progress.dailyGoalMinutes}m today to grow your shared streak."
                }
                Text(
                    text = summaryMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (progress.bothGoalMet) primary else MaterialTheme.colorScheme.onSurfaceVariant
                )

                val recentWave = progress.lastWaveFromPartnerAtMs > 0L &&
                    (nowMs - progress.lastWaveFromPartnerAtMs) <= DuoStreakEngine.RECENT_WAVE_WINDOW_MS
                if (recentWave) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(secondary.copy(alpha = 0.09f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.WavingHand, null, tint = secondary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${progress.lastWaveFromPartnerName} sent a silent wave · ${DuoStreakEngine.formatWaveAge(progress.lastWaveFromPartnerAtMs, nowMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = secondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!progress.isWaitingForPartner) {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onWave()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primary),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("duo_wave_button")
                    ) {
                        Icon(Icons.Outlined.WavingHand, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send quiet wave")
                    }
                } else {
                    Button(
                        onClick = { shareDuoCode(context, pair.inviteCode) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Share code")
                    }
                }
                TextButton(
                    onClick = { showLeaveConfirm = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        if (progress.isWaitingForPartner) "Cancel" else "Leave",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            title = { Text("End Duo Streak?") },
            text = { Text("This closes the current invite code for both partners. You can pair again anytime with a new code.") },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveConfirm = false
                        onLeaveDuo()
                    },
                    shape = RoundedCornerShape(12.dp)
                ) { Text("End Duo") }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveConfirm = false }) { Text("Keep") }
            }
        )
    }
}

@Composable
fun DuoPairDialog(
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onJoinByCode: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start a Duo Streak") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Pair silently with one study partner. Both focus 15 minutes a day to grow your shared streak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = DuoStreakEngine.normalizeDuoCode(it) },
                    label = { Text("Enter friend's 6-char code") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("duo_dialog_code_input")
                )
                OutlinedButton(
                    onClick = onCreate,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("duo_dialog_create_btn")
                ) {
                    Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Or generate a new code")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoinByCode(code) },
                enabled = DuoStreakEngine.isValidDuoCode(code),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Pair") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
