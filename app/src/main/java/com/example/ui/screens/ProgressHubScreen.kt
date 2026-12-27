package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.Achievement
import com.example.data.BlockingEvent
import com.example.data.FocusSession
import com.example.data.LeaderboardEntry
import com.example.data.SessionStatus
import com.example.data.UserProfile
import com.example.domain.AchievementSpec
import com.example.domain.BotanicalStage
import com.example.domain.DisciplineRuleEngine
import com.example.domain.GamificationEngine
import com.example.domain.LeagueEngine
import com.example.domain.MedalCollection
import com.example.domain.OnboardingInsightEngine
import com.example.domain.OnboardingInsightRecord
import com.example.domain.UrgesResistedSummary
import com.example.ui.components.BotanicalGrowthCanvas
import com.example.ui.components.DailyStudyGoalCard
import com.example.ui.components.DailyStudyGoalDialog
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.EditorialSecondaryButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FocusHeatmapGrid
import com.example.ui.components.LeaguePodiumView
import com.example.domain.BotanicalGardenEngine
import com.example.domain.GardenSnapshot
import com.example.domain.WeeklyRecapArchive
import com.example.domain.WeeklyRecapEngine
import com.example.domain.WeeklySpecimen
import com.example.ui.components.LeagueStandingRow
import com.example.ui.components.MinimalProgressBar
import com.example.ui.components.PersonalRankBar
import com.example.ui.components.ProgressHubGardenHero
import com.example.ui.components.ProgressHubRecapBanner
import com.example.ui.components.SculptedMedalDisc
import com.example.ui.components.SectionHeader
import com.example.ui.components.SpecimenDetailDialog
import com.example.ui.theme.ChronoNumberStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ProgressTab(val label: String) {
    GROWTH("Growth"),
    LEAGUES("Leagues"),
    MEDALS("Medals"),
    PLEDGE("Pledge")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressHubScreen(
    profile: UserProfile,
    sessions: List<FocusSession>,
    achievements: List<Achievement>,
    xpEarnedToday: Int,
    weeklyLeaderboard: List<LeaderboardEntry>,
    globalLeaderboard: List<LeaderboardEntry>,
    currentUid: String,
    insightRecord: OnboardingInsightRecord,
    blockingEvents: List<BlockingEvent> = emptyList(),
    onRenewPledge: () -> Unit,
    onUpdateDailyGoal: (Int) -> Unit = {},
    onFocusSubject: (String) -> Unit = {},
    onOpenWeeklyRecap: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var activeTab by remember { mutableStateOf(ProgressTab.GROWTH) }
    var boardPeriod by remember { mutableIntStateOf(0) } // 0 = Weekly League, 1 = All-Time Hall
    var inspectingMedal by remember { mutableStateOf<Pair<AchievementSpec, Achievement?>?>(null) }
    var inspectingSpecimen by remember { mutableStateOf<WeeklySpecimen?>(null) }
    var showRenewDialog by remember { mutableStateOf(false) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }

    val completedSessions = remember(sessions) {
        sessions.filter { it.status == SessionStatus.COMPLETED.name }
    }
    val minutesByDate = remember(completedSessions) {
        completedSessions.groupBy { it.dateKey }.mapValues { (_, list) ->
            list.sumOf { it.actualMinutes.toInt() }
        }
    }
    val totalFocusMinutes = remember(completedSessions) {
        completedSessions.sumOf { it.actualMinutes.toInt() }
    }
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
    val todayMinutes = remember(minutesByDate, todayKey) { minutesByDate[todayKey] ?: 0 }
    val urgeSummary = remember(blockingEvents, todayKey) {
        DisciplineRuleEngine.summarizeUrges(blockingEvents, todayKey)
    }
    val dailyGoalMinutes = profile.dailyGoalMinutes.toInt().coerceAtLeast(15)
    val streakDays = profile.currentStreak.toInt()
    val stage = remember(streakDays) { BotanicalStage.stageForStreak(streakDays) }
    val level = GamificationEngine.levelForXp(profile.xpTotal)
    val rankTitle = GamificationEngine.rankTitleForLevel(level)
    val levelProgress = GamificationEngine.xpProgressFraction(profile.xpTotal)

    val leagueBoard = remember(boardPeriod, weeklyLeaderboard, globalLeaderboard, currentUid) {
        val raw = if (boardPeriod == 0) weeklyLeaderboard else globalLeaderboard
        LeagueEngine.buildBoard(raw, currentUid, isWeekly = boardPeriod == 0)
    }

    val achMap = remember(achievements) { achievements.associateBy { it.code } }
    val unlockedCount = remember(achMap) {
        GamificationEngine.defaultAchievements.count { achMap[it.code]?.unlocked == true }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp).testTag("progress_hub_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Progress Hub",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Level $level · $rankTitle · ${profile.xpTotal} XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "$unlockedCount/${GamificationEngine.defaultAchievements.size}",
                        style = ChronoNumberStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Segmented tab bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ProgressTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                            .clickable { activeTab = tab }
                            .testTag("progress_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            // Tab content
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                modifier = Modifier.weight(1f),
                label = "progress_tab_content"
            ) { tab ->
                when (tab) {
                    ProgressTab.GROWTH -> GrowthTabContent(
                        profile = profile,
                        gardenSnapshot = gardenSnapshot,
                        recapArchive = recapArchive,
                        onOpenWeeklyRecap = onOpenWeeklyRecap,
                        selectedWeekKey = inspectingSpecimen?.weekStartKey,
                        onSelectSpecimen = { inspectingSpecimen = it },
                        stage = stage,
                        level = level,
                        rankTitle = rankTitle,
                        levelProgress = levelProgress,
                        xpEarnedToday = xpEarnedToday,
                        minutesByDate = minutesByDate,
                        totalFocusMinutes = totalFocusMinutes,
                        sessionCount = completedSessions.size,
                        todayMinutes = todayMinutes,
                        dailyGoalMinutes = dailyGoalMinutes,
                        urgeSummary = urgeSummary,
                        onEditDailyGoal = { showDailyGoalDialog = true }
                    )

                    ProgressTab.LEAGUES -> LeaguesTabContent(
                        boardPeriod = boardPeriod,
                        onSelectPeriod = { boardPeriod = it },
                        board = leagueBoard
                    )

                    ProgressTab.MEDALS -> MedalsTabContent(
                        achMap = achMap,
                        onInspect = { spec, ach -> inspectingMedal = spec to ach }
                    )

                    ProgressTab.PLEDGE -> PledgeTabContent(
                        profile = profile,
                        insightRecord = insightRecord,
                        totalFocusMinutes = totalFocusMinutes,
                        onRenewPledge = { showRenewDialog = true }
                    )
                }
            }
        }
    }

    inspectingSpecimen?.let { specimen ->
        SpecimenDetailDialog(
            specimen = specimen,
            onFocusSubject = { subject ->
                inspectingSpecimen = null
                onFocusSubject(subject)
            },
            onDismiss = { inspectingSpecimen = null }
        )
    }

    inspectingMedal?.let { (spec, ach) ->
        val current = (ach?.progressCurrent?.toInt() ?: 0).coerceAtLeast(0)
        val unlocked = ach?.unlocked == true
        val progress = (current.toFloat() / spec.target.toFloat()).coerceIn(0f, 1f)
        ModalBottomSheet(
            onDismissRequest = { inspectingMedal = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 12.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SculptedMedalDisc(
                    code = spec.code,
                    metal = spec.metal,
                    unlocked = unlocked,
                    progress = progress,
                    size = 96.dp
                )
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                MinimalProgressBar(progress = if (unlocked) 1f else progress, height = 6.dp)
                Text(
                    text = if (unlocked) "Earned · ${spec.collection.label}" else "$current / ${spec.target} · ${spec.collection.label}",
                    style = ChronoNumberStyle.copy(fontSize = 13.sp),
                    color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showRenewDialog) {
        AlertDialog(
            onDismissRequest = { showRenewDialog = false },
            title = { Text("Renew your focus pledge?") },
            text = {
                Text("This refreshes your pledge timestamp to today and keeps your daily rhythm goal intact.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenewPledge()
                    showRenewDialog = false
                }) { Text("Seal pledge") }
            },
            dismissButton = {
                TextButton(onClick = { showRenewDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDailyGoalDialog) {
        DailyStudyGoalDialog(
            currentGoalMinutes = dailyGoalMinutes,
            onDismiss = { showDailyGoalDialog = false },
            onSave = { newGoal ->
                onUpdateDailyGoal(newGoal)
                showDailyGoalDialog = false
            }
        )
    }
}

@Composable
private fun GrowthTabContent(
    profile: UserProfile,
    gardenSnapshot: GardenSnapshot,
    recapArchive: WeeklyRecapArchive,
    onOpenWeeklyRecap: () -> Unit,
    selectedWeekKey: String?,
    onSelectSpecimen: (WeeklySpecimen) -> Unit,
    stage: BotanicalStage,
    level: Long,
    rankTitle: String,
    levelProgress: Float,
    xpEarnedToday: Int,
    minutesByDate: Map<String, Int>,
    totalFocusMinutes: Int,
    sessionCount: Int,
    todayMinutes: Int,
    dailyGoalMinutes: Int,
    urgeSummary: UrgesResistedSummary,
    onEditDailyGoal: () -> Unit
) {
    val streakDays = profile.currentStreak.toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Hero interactive botanical conservatory
        item {
            ProgressHubGardenHero(
                snapshot = gardenSnapshot,
                streakDays = streakDays,
                longestStreak = profile.longestStreak,
                totalFocusMinutes = totalFocusMinutes,
                selectedWeekKey = selectedWeekKey,
                onSelectSpecimen = onSelectSpecimen
            )
        }

        // Weekly Recap Wrapped launcher with past-week browsing
        item {
            ProgressHubRecapBanner(
                archive = recapArchive,
                onOpenRecap = onOpenWeeklyRecap
            )
        }

        // Daily Study Goal card with instant edit action
        item {
            DailyStudyGoalCard(
                todayMinutes = todayMinutes,
                dailyGoalMinutes = dailyGoalMinutes,
                onEditGoal = onEditDailyGoal
            )
        }

        // Mindful Urges Resisted card derived from real Shield events
        item {
            UrgesResistedCard(summary = urgeSummary)
        }

        // XP Level & healthy daily cap ring
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val primary = MaterialTheme.colorScheme.primary
                val track = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 7.dp.toPx()
                        drawArc(
                            color = track,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = primary,
                            startAngle = -90f,
                            sweepAngle = levelProgress * 360f,
                            useCenter = false,
                            topLeft = Offset(stroke / 2f, stroke / 2f),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "L$level",
                        style = ChronoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "$rankTitle · Level $level",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${GamificationEngine.xpIntoCurrentLevel(profile.xpTotal)} / ${GamificationEngine.XP_PER_LEVEL} XP to next rank",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Healthy XP today: $xpEarnedToday / ${GamificationEngine.DAILY_HEALTHY_XP_CAP}",
                        style = ChronoNumberStyle.copy(fontSize = 12.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Streak Freeze Sanctuary
        item {
            val freezes = profile.streakFreezesAvailable.toInt().coerceIn(0, 7)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.AcUnit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Streak Freeze Sanctuary",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$freezes frost-leaf token${if (freezes == 1) "" else "s"} ready. Automatically shields one missed day.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 14-week focus consistency heatmap
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeader(title = "14-week consistency rhythm")
                FocusHeatmapGrid(minutesByDate = minutesByDate, weeks = 14)
            }
        }
    }
}

@Composable
private fun QuickGrowthStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = value,
            style = ChronoNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LeaguesTabContent(
    boardPeriod: Int,
    onSelectPeriod: (Int) -> Unit,
    board: com.example.domain.LeagueBoardSnapshot
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
            contentPadding = PaddingValues(top = 18.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("This Week League", "All-Time Hall").forEachIndexed { idx, lbl ->
                        val selected = boardPeriod == idx
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                )
                                .clickable { onSelectPeriod(idx) }
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Tier summary banner
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = board.myTier.label,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = board.myTier.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (boardPeriod == 0) {
                            Text(
                                text = LeagueEngine.weeklyResetLabel(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    val nextTier = board.myTier.nextTier
                    MinimalProgressBar(
                        progress = board.myTier.progressFraction(board.myMinutes),
                        height = 6.dp
                    )
                    Text(
                        text = if (nextTier != null) {
                            "${DateUtils.formatDuration(board.myTier.minutesToNextTier(board.myMinutes).toInt())} more to reach ${nextTier.label}"
                        } else {
                            "Top Solstice tier reached"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (board.standings.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.EmojiEvents,
                        title = "League warming up",
                        subtitle = "Complete your first focus session to claim your spot on the weekly podium.",
                        motif = com.example.ui.components.BotanicalEmptyMotif.MILESTONE
                    )
                }
            } else {
                item {
                    LeaguePodiumView(podium = board.podium)
                }
                if (board.rest.isNotEmpty()) {
                    item {
                        SectionHeader(title = if (boardPeriod == 0) "Promotion & standings" else "Hall standings")
                    }
                    items(board.rest, key = { it.entry.uid }) { standing ->
                        LeagueStandingRow(standing = standing)
                    }
                }
            }
        }

        // Pinned personal rank bar
        PersonalRankBar(
            board = board,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 14.dp)
        )
    }
}

@Composable
private fun MedalsTabContent(
    achMap: Map<String, Achievement>,
    onInspect: (AchievementSpec, Achievement?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        MedalCollection.entries.forEach { collection ->
            val specs = GamificationEngine.defaultAchievements.filter { it.collection == collection }
            item(key = "header_${collection.name}") {
                SectionHeader(title = collection.label)
            }
            item(key = "grid_${collection.name}") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    specs.chunked(3).forEach { rowSpecs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowSpecs.forEach { spec ->
                                val ach = achMap[spec.code]
                                val unlocked = ach?.unlocked == true
                                val current = (ach?.progressCurrent?.toInt() ?: 0).coerceAtLeast(0)
                                val progress = (current.toFloat() / spec.target.toFloat()).coerceIn(0f, 1f)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(
                                            1.dp,
                                            if (unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .clickable { onInspect(spec, ach) }
                                        .padding(horizontal = 8.dp, vertical = 14.dp)
                                        .testTag("medal_${spec.code.lowercase()}"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SculptedMedalDisc(
                                        code = spec.code,
                                        metal = spec.metal,
                                        unlocked = unlocked,
                                        progress = progress,
                                        size = 58.dp
                                    )
                                    Text(
                                        text = spec.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat(3 - rowSpecs.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PledgeTabContent(
    profile: UserProfile,
    insightRecord: OnboardingInsightRecord,
    totalFocusMinutes: Int,
    onRenewPledge: () -> Unit
) {
    val projection = remember(insightRecord) {
        OnboardingInsightEngine.calculateProjection(
            dailyScreenHours = insightRecord.reportedDailyScreenHours,
            dailyReclaimHours = insightRecord.dailyReclaimGoalHours
        )
    }
    val signedDate = remember(insightRecord.pledgeSignedAtEpochMs) {
        if (insightRecord.pledgeSignedAtEpochMs > 0L) {
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(insightRecord.pledgeSignedAtEpochMs))
        } else "Ready to sign"
    }
    val reclaimedHrs = remember(totalFocusMinutes) {
        String.format(Locale.US, "%.1f", totalFocusMinutes / 60f)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Sealed Parchment Pledge Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "FOCUS PLEDGE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (insightRecord.isPledgeSigned) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text("Sealed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Text(
                    text = "I, ${profile.displayName.ifBlank { "Student" }}, choose intentional focus over endless scrolling.",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "By reclaiming ~${String.format(Locale.US, "%.1f", insightRecord.dailyReclaimGoalHours)}h each day, I protect ${projection.estimatedReclaimedYears} years of awake life for ${insightRecord.desiredOutcome.label.lowercase()}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Crisp ink signature mark
                val inkColor = MaterialTheme.colorScheme.primary
                if (insightRecord.isPledgeSigned) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
                        val path = Path().apply {
                            moveTo(0f, size.height * 0.7f)
                            quadraticTo(size.width * 0.14f, size.height * 0.1f, size.width * 0.25f, size.height * 0.65f)
                            quadraticTo(size.width * 0.34f, size.height * 0.9f, size.width * 0.45f, size.height * 0.42f)
                            quadraticTo(size.width * 0.56f, size.height * 0.05f, size.width * 0.70f, size.height * 0.62f)
                            quadraticTo(size.width * 0.80f, size.height * 0.75f, size.width * 0.92f, size.height * 0.52f)
                        }
                        drawPath(path, inkColor, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = signedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$reclaimedHrs hrs reclaimed so far",
                        style = ChronoNumberStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Habit Archetype Diagnosis summary
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "YOUR FOCUS ARCHETYPE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = insightRecord.archetype.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = insightRecord.archetype.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Tip: ${insightRecord.archetype.strategyTip}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        item {
            EditorialPrimaryButton(
                text = if (insightRecord.isPledgeSigned) "Renew Focus Pledge" else "Seal Focus Pledge",
                icon = Icons.Outlined.CheckCircle,
                onClick = onRenewPledge,
                modifier = Modifier.fillMaxWidth().testTag("renew_pledge_button")
            )
        }
    }
}
