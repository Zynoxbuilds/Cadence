package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WavingHand
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DuoPair
import com.example.data.FocusRoom
import com.example.data.LeaderboardEntry
import com.example.data.ParticipantFocusStatus
import com.example.data.RoomParticipant
import com.example.data.RoomStatus
import com.example.data.RoomVisibility
import com.example.data.RoomWave
import com.example.domain.DuoStreakEngine
import com.example.domain.LeagueEngine
import com.example.ui.components.DuoPartnerHeroCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LeaguePodiumView
import com.example.ui.components.LeagueStandingRow
import com.example.ui.components.LiveFocusDot
import com.example.ui.components.PersonalRankBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ChronoNumberStyle
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun RoomsHubSection(
    currentUid: String,
    displayName: String,
    photoUrl: String?,
    publicRooms: List<FocusRoom>,
    myRooms: List<FocusRoom>,
    selectedRoom: FocusRoom?,
    participants: List<RoomParticipant>,
    weeklyLeaderboard: List<LeaderboardEntry>,
    globalLeaderboard: List<LeaderboardEntry>,
    onOpenRoom: (FocusRoom) -> Unit,
    onCloseRoom: () -> Unit,
    onCreateRoom: (String, String, RoomVisibility, String, Int, Int, Int) -> Unit,
    onJoinRoom: (FocusRoom) -> Unit,
    onJoinByCode: (String) -> Unit,
    onLeaveRoom: (FocusRoom) -> Unit,
    onStartRoomCountdown: (FocusRoom, Int) -> Unit,
    onReportParticipant: (String, String, String) -> Unit,
    duoPair: DuoPair? = null,
    roomWaves: List<RoomWave> = emptyList(),
    onCreateDuo: () -> Unit = {},
    onJoinDuoCode: (String) -> Unit = {},
    onWaveDuo: () -> Unit = {},
    onLeaveDuo: () -> Unit = {},
    onWaveRoomParticipant: (String, String, String) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    var subMode by remember { mutableIntStateOf(0) } // 0=Duo & Rooms, 1=League
    var boardPeriod by remember { mutableIntStateOf(0) } // 0=Weekly, 1=All-Time
    var showCreateDialog by remember { mutableStateOf(false) }
    var joinCode by remember { mutableStateOf("") }
    var reportingUser by remember { mutableStateOf<RoomParticipant?>(null) }

    if (selectedRoom != null) {
        ActiveRoomView(
            room = selectedRoom,
            currentUid = currentUid,
            participants = participants,
            waves = roomWaves,
            onBack = onCloseRoom,
            onShare = {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Join my Cadence focus room \"${selectedRoom.title}\" with code: ${selectedRoom.inviteCode}"
                    )
                }
                context.startActivity(Intent.createChooser(share, "Share Focus Room Code"))
            },
            onStartSharedTimer = { mins -> onStartRoomCountdown(selectedRoom, mins) },
            onLeave = { onLeaveRoom(selectedRoom) },
            onWave = { target -> onWaveRoomParticipant(selectedRoom.id, target.uid, target.displayName) },
            onReport = { reportingUser = it }
        )
        reportingUser?.let { target ->
            var reason by remember { mutableStateOf("Disruptive name or behavior") }
            AlertDialog(
                onDismissRequest = { reportingUser = null },
                title = { Text("Report ${target.displayName}") },
                text = {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                },
                confirmButton = {
                    Button(
                        shape = RoundedCornerShape(12.dp),
                        onClick = {
                            onReportParticipant(selectedRoom.id, target.uid, reason)
                            reportingUser = null
                        }
                    ) { Text("Submit") }
                },
                dismissButton = {
                    TextButton(onClick = { reportingUser = null }) { Text("Cancel") }
                }
            )
        }
        return
    }

    val board = remember(boardPeriod, weeklyLeaderboard, globalLeaderboard, currentUid) {
        LeagueEngine.buildBoard(
            rawEntries = if (boardPeriod == 0) weeklyLeaderboard else globalLeaderboard,
            currentUid = currentUid,
            isWeekly = boardPeriod == 0
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Soft rounded segmented control
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(4.dp)
            ) {
                listOf("Duo & Rooms", "League").forEachIndexed { i, lbl ->
                    val active = subMode == i
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                            .clickable { subMode = i },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (subMode == 0) {
            // Dedicated Shared Duo Streak hero card
            item {
                DuoPartnerHeroCard(
                    pair = duoPair,
                    currentUid = currentUid,
                    onCreateDuo = onCreateDuo,
                    onJoinByCode = onJoinDuoCode,
                    onWave = onWaveDuo,
                    onLeaveDuo = onLeaveDuo
                )
            }

            // Quiet Focus Room entry card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LiveFocusDot(status = ParticipantFocusStatus.FOCUSING, dotSize = 8.dp)
                        Text(
                            text = "Silent study rooms",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Only your display name, live focus state, and minutes are visible. Tasks and screen time stay private.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it.uppercase().take(8) },
                            label = { Text("Room code") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = {
                                if (joinCode.isNotBlank()) {
                                    onJoinByCode(joinCode)
                                    joinCode = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp).testTag("join_room_code_btn")
                        ) { Text("Join") }
                    }
                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_room_btn")
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create a room")
                    }
                }
            }

            if (myRooms.isNotEmpty()) {
                item { SectionHeader("Your rooms") }
                items(myRooms, key = { "my_${it.id}" }) { room ->
                    FocusRoomCard(
                        room = room,
                        joined = true,
                        onAction = { onOpenRoom(room) }
                    )
                }
            }

            item { SectionHeader("Open study rooms") }
            val discover = publicRooms.filter { r -> myRooms.none { it.id == r.id } }
            if (discover.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Groups,
                        title = "No open rooms right now",
                        subtitle = "Create a calm public or private room and invite friends with its code.",
                        actionLabel = "Create room",
                        onAction = { showCreateDialog = true },
                        motif = com.example.ui.components.BotanicalEmptyMotif.DUO
                    )
                }
            } else {
                items(discover, key = { "pub_${it.id}" }) { room ->
                    FocusRoomCard(
                        room = room,
                        joined = false,
                        onAction = { onJoinRoom(room) }
                    )
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = boardPeriod == 0,
                        shape = RoundedCornerShape(999.dp),
                        onClick = { boardPeriod = 0 },
                        label = { Text("This week") }
                    )
                    FilterChip(
                        selected = boardPeriod == 1,
                        shape = RoundedCornerShape(999.dp),
                        onClick = { boardPeriod = 1 },
                        label = { Text("All-time") }
                    )
                }
            }

            if (board.standings.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.EmojiEvents,
                        title = "League warming up",
                        subtitle = "Complete a focus block to appear on the ${if (boardPeriod == 0) "weekly" else "global"} podium.",
                        motif = com.example.ui.components.BotanicalEmptyMotif.MILESTONE
                    )
                }
            } else {
                item { LeaguePodiumView(podium = board.podium) }
                item { PersonalRankBar(board = board) }
                itemsIndexed(board.rest, key = { _, s -> s.entry.uid }) { _, standing ->
                    LeagueStandingRow(standing = standing)
                }
            }
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var examTag by remember { mutableStateOf("") }
        var visibility by remember { mutableStateOf(RoomVisibility.PUBLIC) }
        var targetMin by remember { mutableStateOf("45") }
        var goalMin by remember { mutableStateOf("180") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create focus room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Room title") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Short note (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = examTag,
                        onValueChange = { examTag = it },
                        label = { Text("Subject / exam tag") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoomVisibility.entries.forEach { v ->
                            FilterChip(
                                selected = visibility == v,
                                shape = RoundedCornerShape(999.dp),
                                onClick = { visibility = v },
                                label = { Text(v.label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = targetMin,
                            onValueChange = { targetMin = it.filter(Char::isDigit).take(3) },
                            label = { Text("Block (m)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = goalMin,
                            onValueChange = { goalMin = it.filter(Char::isDigit).take(4) },
                            label = { Text("Goal (m)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        showCreateDialog = false
                        onCreateRoom(
                            title.ifBlank { "$displayName's Room" },
                            desc,
                            visibility,
                            examTag,
                            targetMin.toIntOrNull() ?: 45,
                            goalMin.toIntOrNull() ?: 180,
                            16
                        )
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun FocusRoomCard(room: FocusRoom, joined: Boolean, onAction: () -> Unit) {
    val isPrivate = RoomVisibility.safeParse(room.visibility) == RoomVisibility.PRIVATE
    val accent = if (joined) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onAction)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    if (isPrivate) Icons.Outlined.Lock else Icons.Outlined.Public,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = accent
                )
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${room.memberCount}/${room.maxMembers} inside · ${room.targetMinutes}m block · Code ${room.inviteCode}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        if (joined) {
            Button(
                shape = RoundedCornerShape(12.dp),
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Open") }
        } else {
            OutlinedButton(
                shape = RoundedCornerShape(12.dp),
                onClick = onAction,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Join") }
        }
    }
}

@Composable
private fun ActiveRoomView(
    room: FocusRoom,
    currentUid: String,
    participants: List<RoomParticipant>,
    waves: List<RoomWave>,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onStartSharedTimer: (Int) -> Unit,
    onLeave: () -> Unit,
    onWave: (RoomParticipant) -> Unit,
    onReport: (RoomParticipant) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(room.sessionEndsAtEpochMs) {
        while (room.sessionEndsAtEpochMs > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val remSec = ((room.sessionEndsAtEpochMs - nowMs).coerceAtLeast(0L) / 1000L)
    val isHost = room.hostUid == currentUid
    val goalProgress = (room.totalFocusedMinutes.toFloat() / room.groupGoalMinutes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val latestWaveForMe = remember(waves, currentUid, nowMs) {
        waves.firstOrNull {
            it.toUid == currentUid && (nowMs - it.createdAtEpochMs) <= DuoStreakEngine.RECENT_WAVE_WINDOW_MS
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to rooms")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Code ${room.inviteCode}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.sp
                        ),
                        color = primary
                    )
                }
                IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Share, "Share room code")
                }
            }
        }

        // Calm rounded shared countdown hero card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveFocusDot(
                        status = if (remSec > 0) ParticipantFocusStatus.FOCUSING else ParticipantFocusStatus.READY,
                        dotSize = 9.dp
                    )
                    Text(
                        text = RoomStatus.safeParse(room.status).label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (remSec > 0) primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (remSec > 0) {
                        String.format(Locale.US, "%02d:%02d", remSec / 60, remSec % 60)
                    } else {
                        "${room.targetMinutes}:00"
                    },
                    style = ChronoNumberStyle.copy(fontSize = 52.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(primary.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(goalProgress.coerceAtLeast(if (room.totalFocusedMinutes > 0) 0.04f else 0f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(primary)
                        )
                    }
                    Text(
                        text = "Group goal · ${room.totalFocusedMinutes}m / ${room.groupGoalMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (latestWaveForMe != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(secondary.copy(alpha = 0.1f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.WavingHand, null, tint = secondary, modifier = Modifier.size(15.dp))
                        Text(
                            text = "${latestWaveForMe.fromName.substringBefore(' ')} waved · ${DuoStreakEngine.formatWaveAge(latestWaveForMe.createdAtEpochMs, nowMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = secondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isHost) {
                        Button(
                            onClick = { onStartSharedTimer(room.targetMinutes.toInt()) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Start shared timer") }
                    }
                    OutlinedButton(
                        onClick = onLeave,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Leave") }
                }
            }
        }

        item { SectionHeader("Inside right now (${participants.size})") }
        items(participants, key = { it.uid }) { p ->
            val pStatus = ParticipantFocusStatus.safeParse(p.focusStatus)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveFocusDot(status = pStatus, dotSize = 9.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = p.displayName + if (p.uid == currentUid) " (You)" else "",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pStatus.label} · ${if (p.role == "HOST") "Host" else "Member"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (p.uid != currentUid) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onWave(p)
                        },
                        modifier = Modifier.size(48.dp).testTag("room_wave_${p.uid}")
                    ) {
                        Icon(
                            Icons.Outlined.WavingHand,
                            contentDescription = "Send silent wave to ${p.displayName}",
                            tint = secondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = { onReport(p) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Flag,
                            contentDescription = "Report user",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
