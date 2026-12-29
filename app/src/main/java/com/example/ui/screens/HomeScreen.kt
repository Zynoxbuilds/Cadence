package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.DateUtils
import com.example.data.BlockingEvent
import com.example.data.DuoPair
import com.example.data.FocusRoom
import com.example.data.FocusSession
import com.example.data.ParticipantFocusStatus
import com.example.data.SessionStampRecord
import com.example.data.SessionStatus
import com.example.data.StudySchedule
import com.example.data.StudyTask
import com.example.data.Subject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.domain.AmbientMixState
import com.example.domain.BotanicalGardenEngine
import com.example.domain.BotanicalStage
import com.example.domain.GamificationEngine
import com.example.domain.HomeClarityEngine
import com.example.domain.WeeklyBriefing
import com.example.domain.WeeklyRecapEngine
import com.example.domain.WillpowerDipInsight
import com.example.system.UsageSnapshot
import com.example.ui.components.DailyStudyGoalDialog
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.HomeExploreDirectory
import com.example.ui.components.HomeGlanceShelf
import com.example.ui.components.HomeTimelyRowItem
import com.example.ui.components.HomeWeeklyRhythmStrip
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.staggerReveal
import java.util.Calendar

@Composable
fun HomeScreen(
    profile: UserProfile,
    photoUrl: String?,
    tasks: List<StudyTask>,
    sessions: List<FocusSession>,
    stamps: List<SessionStampRecord> = emptyList(),
    schedules: List<StudySchedule> = emptyList(),
    dailyTipState: UiState<String>?,
    onRequestDailyTip: () -> Unit,
    onQuickStartFocus: (StudyTask?) -> Unit,
    onToggleTask: (StudyTask) -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenProfile: () -> Unit,
    onUpdateDailyGoal: (Int) -> Unit = {},
    onOpenStampsArchive: () -> Unit = {},
    subjects: List<Subject> = emptyList(),
    activeRoom: FocusRoom? = null,
    usageSnapshot: UsageSnapshot? = null,
    screenTimeGoalMinutes: Int = 180,
    onOpenShield: () -> Unit = {},
    onOpenRooms: () -> Unit = {},
    onQuickStartStopwatch: () -> Unit = {},
    onOpenProgressHub: () -> Unit = {},
    briefingState: UiState<WeeklyBriefing>? = null,
    onGenerateBriefing: () -> Unit = {},
    currentUid: String = "",
    duoPair: DuoPair? = null,
    onWaveDuo: () -> Unit = {},
    onCreateDuo: () -> Unit = {},
    onJoinDuoCode: (String) -> Unit = {},
    willpowerInsight: WillpowerDipInsight? = null,
    willpowerNudgesEnabled: Boolean = true,
    onStartZeroRiskStarter: () -> Unit = {},
    onOpenWillpowerSettings: () -> Unit = onOpenProfile,
    blockingEvents: List<BlockingEvent> = emptyList(),
    onOpenWeeklyRecap: () -> Unit = {},
    ambientMix: AmbientMixState = AmbientMixState(),
    audioPlaying: Boolean = false,
    onToggleSoundscapePlay: () -> Unit = {},
    onOpenSoundscapeMixer: () -> Unit = {},
    unreadAlertCount: Int = 0,
    onOpenAlertCenter: () -> Unit = {}
) {
    val todayKey = remember { DateUtils.todayKey() }
    val gardenSnapshot = remember(sessions, todayKey) {
        BotanicalGardenEngine.buildGarden(sessions, todayKey)
    }
    val recapArchive = remember(sessions, blockingEvents, todayKey, profile.currentStreak) {
        WeeklyRecapEngine.buildArchive(
            sessions = sessions,
            blockingEvents = blockingEvents,
            todayKey = todayKey,
            currentStreakDays = profile.currentStreak.toInt()
        )
    }
    val completedSessions = remember(sessions) {
        sessions.filter { it.status == SessionStatus.COMPLETED.name }
    }
    val todayMinutes = remember(completedSessions, todayKey) {
        completedSessions.filter { it.dateKey == todayKey }.sumOf { it.actualMinutes.toInt() }
    }
    val dailyGoal = profile.dailyGoalMinutes.toInt().coerceAtLeast(15)
    val dailyProgress = (todayMinutes.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)

    val weekKeys = remember { DateUtils.currentWeekKeysMonToSun() }
    val weekTotals = remember(completedSessions, weekKeys) {
        weekKeys.map { key ->
            key to completedSessions.filter { it.dateKey == key }.sumOf { it.actualMinutes.toInt() }
        }
    }
    val weekTotalMinutes = remember(weekTotals) { weekTotals.sumOf { it.second } }

    val todayIso = remember { DateUtils.todayIsoDayOfWeek() }
    val clockSnapshot = remember(schedules, todayIso) {
        val cal = Calendar.getInstance()
        Triple(
            cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE),
            cal.get(Calendar.DAY_OF_WEEK),
            schedules
                .filter { it.enabled && todayIso in it.daysOfWeek }
        )
    }
    val nowMinutesOfDay = clockSnapshot.first
    val calendarDayOfWeek = clockSnapshot.second
    val nextSchedule = remember(clockSnapshot) {
        clockSnapshot.third
            .filter { (it.startMinutes + it.durationMinutes) > nowMinutesOfDay }
            .minByOrNull { it.startMinutes }
    }

    val partnerIsHost = duoPair != null && duoPair.guestUid == currentUid
    val partnerName = remember(duoPair, partnerIsHost) {
        when {
            duoPair == null -> "Partner"
            partnerIsHost -> duoPair.hostName.substringBefore(' ').ifBlank { "Partner" }
            else -> duoPair.guestName.substringBefore(' ').ifBlank { "Partner" }
        }
    }
    val partnerIsFocusing = remember(duoPair, partnerIsHost) {
        val status = if (partnerIsHost) duoPair?.hostFocusStatus else duoPair?.guestFocusStatus
        status == ParticipantFocusStatus.FOCUSING.name
    }
    val hasRecapActivity = remember(recapArchive) {
        val last = recapArchive.snapshots.firstOrNull { !it.isCurrentWeek }
        (last?.hasActivity == true) || recapArchive.currentSnapshot.hasActivity
    }

    val timelySlots = remember(
        nowMinutesOfDay,
        calendarDayOfWeek,
        activeRoom,
        nextSchedule,
        willpowerInsight,
        willpowerNudgesEnabled,
        partnerIsFocusing,
        hasRecapActivity
    ) {
        HomeClarityEngine.selectTimelySlots(
            nowMinutesOfDay = nowMinutesOfDay,
            calendarDayOfWeek = calendarDayOfWeek,
            hasActiveRoom = activeRoom != null,
            hasUpcomingSchedule = nextSchedule != null,
            willpowerDipHour = if (willpowerNudgesEnabled) willpowerInsight?.startHour else null,
            partnerIsFocusing = partnerIsFocusing,
            hasRecapActivity = hasRecapActivity
        )
    }

    var showGoalEditor by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        // [1] Compact 2-line editorial greeting header
        item(key = "home_greeting") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .staggerReveal(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = DateUtils.fullTodayHeader(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${DateUtils.greetingForCurrentHour()}, ${profile.displayName.substringBefore(' ').ifBlank { "friend" }}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onOpenAlertCenter,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_alert_center_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = if (unreadAlertCount > 0) "Alerts ($unreadAlertCount unread)" else "Alerts",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                            if (unreadAlertCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("open_profile_button")
                    ) {
                    val imgUrl = photoUrl ?: profile.photoUrl.ifBlank { null }
                    if (!imgUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = imgUrl,
                            contentDescription = "Profile & Settings",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Person,
                                contentDescription = "Profile & Settings",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    }
                }
            }
        }

        // [2] Today's Balance Hero Card
        item(key = "home_hero_balance") {
            val stTotal = usageSnapshot?.totalMinutes ?: 0
            val stGoal = screenTimeGoalMinutes.coerceAtLeast(30)
            val stProgress = (stTotal.toFloat() / stGoal.toFloat()).coerceIn(0f, 1f)
            val usageGranted = usageSnapshot?.permissionGranted == true

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .staggerReveal(1)
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Today's balance",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val xpFraction = GamificationEngine.xpProgressFraction(profile.xpTotal)
                    val levelNum = GamificationEngine.levelForXp(profile.xpTotal)
                    val stage = BotanicalStage.stageForStreak(profile.currentStreak.toInt())
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.09f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenProgressHub)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("home_progress_hub_pill"),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Eco,
                                contentDescription = stage.label,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${profile.currentStreak}d",
                                style = ChronoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "· L$levelNum",
                                style = ChronoNumberStyle.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(xpFraction.coerceAtLeast(0.08f))
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DualMetricRing(
                        progress = dailyProgress,
                        ringColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        centerValue = DateUtils.formatDuration(todayMinutes),
                        label = "Focus",
                        sublabel = "Goal ${DateUtils.formatDuration(dailyGoal)}",
                        onClick = { showGoalEditor = true },
                        modifier = Modifier.weight(1f)
                    )
                    DualMetricRing(
                        progress = if (usageGranted) stProgress else 0f,
                        ringColor = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
                        centerValue = if (usageGranted) DateUtils.formatDuration(stTotal) else "Set up",
                        label = "Screen time",
                        sublabel = if (usageGranted) "Budget ${DateUtils.formatDuration(stGoal)}" else "Grant access",
                        onClick = onOpenShield,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialPrimaryButton(
                        text = "25m Focus",
                        icon = Icons.Outlined.PlayArrow,
                        onClick = { onQuickStartFocus(null) },
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .testTag("home_start_focus_button")
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                            .clickable(onClick = onQuickStartStopwatch)
                            .testTag("home_stopwatch_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Stopwatch",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        // [3] Smart Auto-Surfaced Timely Rows (capped 0..3)
        if (timelySlots.isNotEmpty()) {
            itemsIndexed(
                items = timelySlots,
                key = { _, slot -> "timely_${slot.name}" }
            ) { index, slot ->
                HomeTimelyRowItem(
                    slot = slot,
                    activeRoom = activeRoom,
                    nextSchedule = nextSchedule,
                    willpowerInsight = willpowerInsight,
                    duoPair = duoPair,
                    partnerName = partnerName,
                    recapArchive = recapArchive,
                    onStartFocus = { onQuickStartFocus(null) },
                    onStartZeroRiskStarter = onStartZeroRiskStarter,
                    onOpenRooms = onOpenRooms,
                    onOpenPlanner = onOpenPlanner,
                    onOpenWeeklyRecap = onOpenWeeklyRecap,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .staggerReveal(index + 2)
                )
            }
        } else {
            item(key = "home_calm_whisper") {
                Text(
                    text = "Open space ahead — tap 25m Focus whenever you're ready.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .staggerReveal(2)
                )
            }
        }

        // [4] Horizontal Quick-Glance Shelf (edge-to-edge bleed for effortless swiping)
        item(key = "home_glance_shelf") {
            HomeGlanceShelf(
                gardenSnapshot = gardenSnapshot,
                ambientMix = ambientMix,
                audioPlaying = audioPlaying,
                recapArchive = recapArchive,
                duoPair = duoPair,
                onOpenGarden = onOpenProgressHub,
                onToggleSoundscapePlay = onToggleSoundscapePlay,
                onOpenSoundscapeMixer = onOpenSoundscapeMixer,
                onOpenWeeklyRecap = onOpenWeeklyRecap,
                onOpenRooms = onOpenRooms,
                modifier = Modifier.staggerReveal(3)
            )
        }

        // [5] Lighter 7-day focus rhythm strip
        item(key = "home_weekly_rhythm") {
            HomeWeeklyRhythmStrip(
                weekKeys = weekKeys,
                weekTotals = weekTotals,
                todayKey = todayKey,
                dailyGoal = dailyGoal,
                weekTotalMinutes = weekTotalMinutes,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .staggerReveal(3)
            )
        }

        // [6] Calm Explore hairline directory
        item(key = "home_explore_directory") {
            HomeExploreDirectory(
                briefingState = briefingState,
                weekTotalMinutes = weekTotalMinutes,
                activeRoom = activeRoom,
                stampsCount = stamps.size,
                onOpenAi = onOpenAi,
                onGenerateBriefing = onGenerateBriefing,
                onOpenRooms = onOpenRooms,
                onOpenStampsArchive = onOpenStampsArchive,
                onOpenPlanner = onOpenPlanner,
                onOpenShield = onOpenShield,
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .staggerReveal(4)
            )
        }
    }

    if (showGoalEditor) {
        DailyStudyGoalDialog(
            currentGoalMinutes = dailyGoal,
            onDismiss = { showGoalEditor = false },
            onSave = { newGoal ->
                onUpdateDailyGoal(newGoal)
                showGoalEditor = false
            }
        )
    }
}

@Composable
private fun DualMetricRing(
    progress: Float,
    ringColor: androidx.compose.ui.graphics.Color,
    trackColor: androidx.compose.ui.graphics.Color,
    centerValue: String,
    label: String,
    sublabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    var ringEntered by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { if (!reduced) ringEntered = true }
    val animatedProgress by animateFloatAsState(
        targetValue = if (ringEntered) progress.coerceIn(0f, 1f) else 0f,
        animationSpec = if (reduced) tween(0) else tween(durationMillis = 760, easing = FastOutSlowInEasing),
        label = "home_dual_ring"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 9.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Text(
                text = centerValue,
                style = ChronoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
