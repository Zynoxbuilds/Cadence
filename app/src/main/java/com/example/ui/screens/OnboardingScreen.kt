package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateUtils
import com.example.data.AcademicLevel
import com.example.data.DefaultActivityCategories
import com.example.data.DisciplineMode
import com.example.data.PendingOnboardingDraft
import com.example.data.StudyWindow
import com.example.domain.DesiredOutcome
import com.example.domain.DistractionLeak
import com.example.domain.HardestWindow
import com.example.domain.OnboardingInsightEngine
import com.example.domain.OnboardingInsightRecord
import com.example.system.UsageStatsHelper
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.EditorialRule
import com.example.ui.components.EditorialSecondaryButton
import com.example.ui.components.MinimalProgressBar
import com.example.ui.theme.ChronoNumberStyle
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialDisplayName: String,
    onComplete: (
        name: String,
        level: AcademicLevel,
        dailyGoalMinutes: Int,
        weeklyGoalMinutes: Int,
        screenTimeGoalMinutes: Int,
        startHour: Int,
        endHour: Int,
        wakeUpMinutes: Int,
        focusDays: List<Long>,
        window: StudyWindow,
        mode: DisciplineMode,
        subjects: List<String>,
        goals: List<String>,
        tutorialCompleted: Boolean
    ) -> Unit,
    onSaveInsight: (OnboardingInsightRecord) -> Unit = {},
    initialDraft: PendingOnboardingDraft = PendingOnboardingDraft(),
    requireGoogleAuthAtEnd: Boolean = false,
    onDraftChanged: (PendingOnboardingDraft) -> Unit = {},
    onReturningSignIn: () -> Unit = {},
    onAuthCompleted: () -> Unit = {}
) {
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    val totalSteps = 8 // 0..7
    var step by remember { mutableIntStateOf(0) }
    var planRevealReady by remember { mutableStateOf(false) }

    var name by remember {
        mutableStateOf(initialDraft.displayName.ifBlank { initialDisplayName })
    }
    var reportedScreenHours by remember { mutableStateOf(initialDraft.reportedDailyScreenHours) }
    var reclaimGoalHours by remember { mutableStateOf(initialDraft.dailyReclaimGoalHours) }
    var leak by remember { mutableStateOf(initialDraft.biggestLeak) }
    var hardestWindow by remember { mutableStateOf(initialDraft.hardestWindow) }
    var desiredOutcome by remember { mutableStateOf(initialDraft.desiredOutcome) }
    var pledgeSignedEpochMs by remember { mutableStateOf(initialDraft.pledgeSignedAtEpochMs) }
    val packedDistractions = remember {
        mutableStateListOf<String>().apply { addAll(initialDraft.packedDistractions) }
    }
    val diagnosedArchetype = remember(leak, hardestWindow) {
        OnboardingInsightEngine.diagnose(leak, hardestWindow)
    }

    val selectedGoals = remember { mutableStateListOf("Study") }
    var dailyGoalMinutes by remember { mutableIntStateOf(initialDraft.dailyGoalMinutes) }
    var weeklyGoalMinutes by remember { mutableIntStateOf(initialDraft.weeklyGoalMinutes) }
    var screenTimeGoalMinutes by remember { mutableIntStateOf(initialDraft.screenTimeGoalMinutes) }
    var wakeUpMinutes by remember { mutableIntStateOf(initialDraft.wakeUpMinutes) }
    var focusStartHour by remember { mutableIntStateOf(initialDraft.focusStartHour) }
    var focusEndHour by remember { mutableIntStateOf(initialDraft.focusEndHour) }
    val focusDays = remember { mutableStateListOf(1L, 2L, 3L, 4L, 5L) }

    // Keep local pending draft updated continuously so pre-login answers survive Google Sign-In
    val packedSet = packedDistractions.toSet()
    LaunchedEffect(
        name, reportedScreenHours, reclaimGoalHours, leak, hardestWindow, desiredOutcome,
        diagnosedArchetype, packedSet, dailyGoalMinutes, weeklyGoalMinutes, screenTimeGoalMinutes,
        wakeUpMinutes, focusStartHour, focusEndHour, pledgeSignedEpochMs, step
    ) {
        if (step > 0 || name.isNotBlank() || packedSet.isNotEmpty() || pledgeSignedEpochMs > 0L) {
            onDraftChanged(
                PendingOnboardingDraft(
                    hasPendingDraft = requireGoogleAuthAtEnd,
                    displayName = name.trim(),
                    reportedDailyScreenHours = reportedScreenHours,
                    dailyReclaimGoalHours = reclaimGoalHours,
                    biggestLeak = leak,
                    hardestWindow = hardestWindow,
                    desiredOutcome = desiredOutcome,
                    archetype = diagnosedArchetype,
                    packedDistractions = packedSet,
                    dailyGoalMinutes = dailyGoalMinutes,
                    weeklyGoalMinutes = weeklyGoalMinutes,
                    screenTimeGoalMinutes = screenTimeGoalMinutes,
                    wakeUpMinutes = wakeUpMinutes,
                    focusStartHour = focusStartHour,
                    focusEndHour = focusEndHour,
                    pledgeSignedAtEpochMs = pledgeSignedEpochMs
                )
            )
        }
    }

    BackHandler(enabled = step > 0) {
        step = (step - 1).coerceAtLeast(0)
    }

    val finishOnboarding: (Boolean) -> Unit = { tutorialDone ->
        onSaveInsight(
            OnboardingInsightRecord(
                reportedDailyScreenHours = reportedScreenHours,
                dailyReclaimGoalHours = reclaimGoalHours,
                biggestLeak = leak,
                hardestWindow = hardestWindow,
                desiredOutcome = desiredOutcome,
                archetype = diagnosedArchetype,
                pledgeSignedAtEpochMs = pledgeSignedEpochMs
            )
        )
        val derivedLevel = when {
            "Work" in selectedGoals && "Study" !in selectedGoals -> AcademicLevel.SELF_DIRECTED
            else -> AcademicLevel.HIGH_SCHOOL
        }
        val derivedWindow = when {
            focusStartHour < 11 -> StudyWindow.MORNING
            focusStartHour < 16 -> StudyWindow.AFTERNOON
            else -> StudyWindow.EVENING
        }
        val derivedMode = DisciplineMode.MANUAL
        onComplete(
            name.trim().ifBlank { "Student" },
            derivedLevel,
            dailyGoalMinutes,
            weeklyGoalMinutes,
            screenTimeGoalMinutes,
            focusStartHour,
            focusEndHour,
            wakeUpMinutes,
            focusDays.sorted().ifEmpty { listOf(1L, 2L, 3L, 4L, 5L) },
            derivedWindow,
            derivedMode,
            emptyList(),
            selectedGoals.toList(),
            tutorialDone
        )
    }

    AtmosphericBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // Header bar with back & hairline step progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Text(
                        text = "Cadence",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                val animatedProgress by animateFloatAsState(
                    targetValue = (step + 1) / totalSteps.toFloat(),
                    animationSpec = if (reduced) tween(0) else tween(420, easing = FastOutSlowInEasing),
                    label = "onboarding_ribbon_progress"
                )
                MinimalProgressBar(
                    progress = animatedProgress,
                    modifier = Modifier.weight(1f),
                    height = 3.dp
                )
                Text(
                    text = "${step + 1} / $totalSteps",
                    style = ChronoNumberStyle.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(14.dp))

            // Calm directional step transitions
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else if (targetState > initialState) {
                        (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 6 } + fadeOut(tween(200)))
                    } else {
                        (slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(200)))
                    }
                },
                modifier = Modifier.weight(1f),
                label = "onboarding_story_step"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    when (currentStep) {
                        0 -> LivingWelcomeStep(
                            name = name,
                            onNameChange = { name = it },
                            showReturningSignIn = requireGoogleAuthAtEnd,
                            onReturningSignIn = onReturningSignIn
                        )
                        1 -> LifeYearsCalculatorStep(
                            dailyScreenHours = reportedScreenHours,
                            dailyReclaimHours = reclaimGoalHours,
                            onScreenHoursChange = { reportedScreenHours = it },
                            onReclaimHoursChange = { reclaimGoalHours = it }
                        )
                        2 -> HabitQuizDiagnosisStep(
                            leak = leak,
                            hardestWindow = hardestWindow,
                            outcome = desiredOutcome,
                            onSelectLeak = { leak = it },
                            onSelectWindow = { hardestWindow = it },
                            onSelectOutcome = { desiredOutcome = it }
                        )
                        3 -> PackDistractionsBoxStep(
                            packedItems = packedDistractions.toSet(),
                            onTogglePacked = { item ->
                                if (item.id in packedDistractions) packedDistractions.remove(item.id)
                                else packedDistractions.add(item.id)
                            }
                        )
                        4 -> BuildingYourPlanStep(
                            archetype = diagnosedArchetype,
                            dailyGoalMinutes = dailyGoalMinutes,
                            screenTimeGoalMinutes = screenTimeGoalMinutes,
                            packedCount = packedDistractions.size,
                            onRevealComplete = { planRevealReady = true }
                        )
                        5 -> FocusTargetsStep(
                            dailyMinutes = dailyGoalMinutes,
                            weeklyMinutes = weeklyGoalMinutes,
                            onDailyChange = {
                                dailyGoalMinutes = it.coerceIn(15, 480)
                                weeklyGoalMinutes = (dailyGoalMinutes * 5).coerceIn(60, 4200)
                            },
                            onWeeklyChange = { weeklyGoalMinutes = it.coerceIn(60, 4200) }
                        )
                        6 -> HoldToSignPledgeStep(
                            name = name,
                            reclaimHours = reclaimGoalHours,
                            outcome = desiredOutcome,
                            archetype = diagnosedArchetype,
                            pledgeSigned = pledgeSignedEpochMs > 0L,
                            onPledgeSigned = { pledgeSignedEpochMs = System.currentTimeMillis() }
                        )
                        7 -> SavePlanAuthStep(
                            name = name,
                            archetype = diagnosedArchetype,
                            dailyGoalMinutes = dailyGoalMinutes,
                            reclaimHours = reclaimGoalHours,
                            outcome = desiredOutcome,
                            packedCount = packedDistractions.size,
                            pledgeSigned = pledgeSignedEpochMs > 0L,
                            isAlreadySignedIn = !requireGoogleAuthAtEnd,
                            onAuthSuccess = {
                                // Persist final draft with hasPendingDraft=true before handing off to AuthenticatedCadenceApp
                                onDraftChanged(
                                    PendingOnboardingDraft(
                                        hasPendingDraft = true,
                                        displayName = name.trim(),
                                        reportedDailyScreenHours = reportedScreenHours,
                                        dailyReclaimGoalHours = reclaimGoalHours,
                                        biggestLeak = leak,
                                        hardestWindow = hardestWindow,
                                        desiredOutcome = desiredOutcome,
                                        archetype = diagnosedArchetype,
                                        packedDistractions = packedDistractions.toSet(),
                                        dailyGoalMinutes = dailyGoalMinutes,
                                        weeklyGoalMinutes = weeklyGoalMinutes,
                                        screenTimeGoalMinutes = screenTimeGoalMinutes,
                                        wakeUpMinutes = wakeUpMinutes,
                                        focusStartHour = focusStartHour,
                                        focusEndHour = focusEndHour,
                                        pledgeSignedAtEpochMs = pledgeSignedEpochMs
                                    )
                                )
                                onAuthCompleted()
                            },
                            onCommitDirectly = { finishOnboarding(true) }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            // Bottom primary & optional skip action (hidden on step 7 because SavePlanAuthStep hosts the sign-in button)
            if (step < 7) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (step in listOf(3, 5, 6)) {
                        TextButton(
                            onClick = { step += 1 },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                "Skip",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    EditorialPrimaryButton(
                        text = when (step) {
                            0 -> "Begin your story"
                            1 -> "Find my pattern"
                            2 -> "Pack distractions"
                            3 -> if (packedDistractions.isEmpty()) "Continue" else "Build my plan"
                            4 -> if (planRevealReady) "Fine-tune my goal" else "Preparing plan…"
                            5 -> "Seal my pledge"
                            6 -> if (pledgeSignedEpochMs > 0L) "Save my plan" else "Hold seal above or skip"
                            else -> "Continue"
                        },
                        enabled = step != 4 || planRevealReady,
                        onClick = {
                            if (step == 2) {
                                dailyGoalMinutes = diagnosedArchetype.recommendedDailyFocusMin
                                weeklyGoalMinutes = diagnosedArchetype.recommendedDailyFocusMin * 5
                                screenTimeGoalMinutes = diagnosedArchetype.recommendedScreenBudgetMin
                                focusStartHour = diagnosedArchetype.recommendedStartHour
                                focusEndHour = diagnosedArchetype.recommendedEndHour
                            }
                            if (step == 3) {
                                planRevealReady = false
                            }
                            if (step == 6 && pledgeSignedEpochMs == 0L) {
                                return@EditorialPrimaryButton
                            }
                            step += 1
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_next_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep(name: String, onNameChange: (String) -> Unit) {
    val reduced = LocalReducedMotion.current
    val pulse = if (reduced) 0.5f else {
        val inf = rememberInfiniteTransition(label = "welcome_arc")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Reverse),
            label = "arc_phase"
        )
        p
    }
    val primary = MaterialTheme.colorScheme.primary
    val rule = MaterialTheme.colorScheme.outlineVariant

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Spacer(Modifier.height(12.dp))
        Canvas(modifier = Modifier.size(96.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(rule, size.minDimension * 0.44f, c, style = Stroke(1.5.dp.toPx()))
            drawArc(
                color = primary,
                startAngle = -90f,
                sweepAngle = 180f + 90f * pulse,
                useCenter = false,
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(primary, 4.dp.toPx(), c)
        }
        Text(
            text = "A calmer space\nfor deep focus.",
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Cadence helps you commit to intentional focus sessions, step away from distracting apps, and understand how your days actually unfold.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text("What should we call you?") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_name_input")
        )
    }
}

@Composable
private fun GoalsStep(selectedGoals: List<String>, onToggle: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "What brings you here?",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Select one or more focus goals. We'll tailor your defaults without cluttering your screen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        DefaultActivityCategories.ONBOARDING_GOALS.forEach { goal ->
            val selected = goal in selectedGoals
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clickable { onToggle(goal) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = goal,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background)
                            .border(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                EditorialRule()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusTargetsStep(
    dailyMinutes: Int,
    weeklyMinutes: Int,
    onDailyChange: (Int) -> Unit,
    onWeeklyChange: (Int) -> Unit
) {
    val dailyPresets = listOf(30, 60, 90, 120, 180, 240)
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "Set your focus rhythm",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Choose realistic daily and weekly targets. You can adjust them anytime from Today or Analytics.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text("Daily focus goal", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = DateUtils.formatDuration(dailyMinutes),
            style = ChronoNumberStyle.copy(fontSize = 38.sp),
            color = MaterialTheme.colorScheme.onBackground
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            dailyPresets.forEach { preset ->
                val selected = dailyMinutes == preset
                SelectablePill(
                    label = DateUtils.formatDuration(preset),
                    selected = selected,
                    onClick = { onDailyChange(preset) }
                )
            }
        }
        Slider(
            value = dailyMinutes.toFloat(),
            onValueChange = { onDailyChange((it.toInt() / 15) * 15) },
            valueRange = 15f..360f
        )
        EditorialRule()
        Text("Weekly focus goal", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = DateUtils.formatDuration(weeklyMinutes),
            style = ChronoNumberStyle.copy(fontSize = 30.sp),
            color = MaterialTheme.colorScheme.onBackground
        )
        Slider(
            value = weeklyMinutes.toFloat(),
            onValueChange = { onWeeklyChange((it.toInt() / 30) * 30) },
            valueRange = 60f..2400f
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScreenTimeGoalStep(
    screenTimeGoalMinutes: Int,
    onChange: (Int) -> Unit
) {
    val presets = listOf(60, 120, 180, 240, 300)
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "Daily screen-time budget",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Optional. Cadence tracks device screen time separately from focus sessions so both numbers stay honest.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = DateUtils.formatDuration(screenTimeGoalMinutes),
            style = ChronoNumberStyle.copy(fontSize = 38.sp),
            color = MaterialTheme.colorScheme.secondary
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { preset ->
                SelectablePill(
                    label = DateUtils.formatDuration(preset),
                    selected = screenTimeGoalMinutes == preset,
                    onClick = { onChange(preset) }
                )
            }
        }
        Slider(
            value = screenTimeGoalMinutes.toFloat(),
            onValueChange = { onChange((it.toInt() / 15) * 15) },
            valueRange = 30f..480f
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SchedulePrefsStep(
    wakeUpMinutes: Int,
    focusStartHour: Int,
    focusEndHour: Int,
    focusDays: List<Long>,
    onWakeUpChange: (Int) -> Unit,
    onStartHourChange: (Int) -> Unit,
    onEndHourChange: (Int) -> Unit,
    onToggleDay: (Long) -> Unit
) {
    val dayLabels = listOf(1L to "M", 2L to "T", 3L to "W", 4L to "T", 5L to "F", 6L to "S", 7L to "S")
    val wakePresets = listOf(360 to "6:00 AM", 420 to "7:00 AM", 450 to "7:30 AM", 480 to "8:00 AM", 540 to "9:00 AM")

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            text = "Your daily rhythm",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Optional. Helps Cadence suggest better scheduling windows and keep reminders considerate.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text("Typical wake-up time", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            wakePresets.forEach { (mins, label) ->
                SelectablePill(label = label, selected = wakeUpMinutes == mins, onClick = { onWakeUpChange(mins) })
            }
        }

        EditorialRule()
        Text(
            text = "Preferred focus window: ${DateUtils.formatMinutesOfDay(focusStartHour * 60)} – ${DateUtils.formatMinutesOfDay(focusEndHour * 60)}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Start", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = focusStartHour.toFloat(),
                    onValueChange = { onStartHourChange(it.toInt().coerceAtMost(focusEndHour - 1)) },
                    valueRange = 5f..20f
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("End", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = focusEndHour.toFloat(),
                    onValueChange = { onEndHourChange(it.toInt().coerceAtLeast(focusStartHour + 1)) },
                    valueRange = 8f..23f
                )
            }
        }

        EditorialRule()
        Text("Focus days", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            dayLabels.forEach { (dayNum, label) ->
                val selected = dayNum in focusDays
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                        .clickable { onToggleDay(dayNum) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionsStep(
    usageGranted: Boolean,
    a11yGranted: Boolean,
    notifRequested: Boolean,
    onRequestUsage: () -> Unit,
    onRequestA11y: () -> Unit,
    onRequestNotif: () -> Unit,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Optional permissions",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Everything works as a manual focus timer right away. Enable only the controls you want.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        PermissionRow(
            icon = Icons.Outlined.BarChart,
            title = "Usage Access",
            purpose = "Shows real screen-time totals and powers daily app limits.",
            granted = usageGranted,
            actionLabel = "Grant",
            onAction = onRequestUsage
        )
        PermissionRow(
            icon = Icons.Outlined.Shield,
            title = "App-Blocking Accessibility",
            purpose = "Detects foreground app package names only (never reads screen text) to display the Focus Shield.",
            granted = a11yGranted,
            actionLabel = "Enable",
            onAction = onRequestA11y
        )
        PermissionRow(
            icon = Icons.Outlined.Notifications,
            title = "Notifications",
            purpose = "Live timer controls, completion alerts, and schedule reminders.",
            granted = notifRequested,
            actionLabel = "Allow",
            onAction = onRequestNotif
        )
        PermissionRow(
            icon = Icons.Outlined.CameraAlt,
            title = "Camera (on demand)",
            purpose = "Never opened automatically. Requested only when you tap Take Photo for a Session Stamp.",
            granted = false,
            actionLabel = "Later",
            onAction = onRefresh,
            passive = true
        )
        TextButton(onClick = onRefresh) {
            Text("Refresh status", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    purpose: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    passive: Boolean = false
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp).size(22.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                Text(purpose, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Text(
                    "Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else if (!passive) {
                TextButton(onClick = onAction, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text(
                    "On demand",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        EditorialRule()
    }
}

@Composable
private fun SelectablePill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
        )
    }
}

private data class TutorialSlide(
    val number: String,
    val title: String,
    val body: String,
    val icon: ImageVector
)

private val tutorialSlides = listOf(
    TutorialSlide(
        "01",
        "Start a calm focus session",
        "Choose Countdown, Stopwatch, Pomodoro, or Custom duration. Pick a simple activity like Study, Work, or Reading and start in one tap.",
        Icons.Outlined.Timer
    ),
    TutorialSlide(
        "02",
        "Name what matters — briefly",
        "No mandatory subject forms or complex setup. Add an optional one-line description so your history reads clearly.",
        Icons.Outlined.Schedule
    ),
    TutorialSlide(
        "03",
        "Real app-blocking boundaries",
        "Start clean with one-tap starter rule presets in Shield or pick any installed app. Scheduled blocks and daily quotas run automatically.",
        Icons.Outlined.Block
    ),
    TutorialSlide(
        "04",
        "Keep your Session Stamp",
        "When you finish a focus block, save a minimal collectible stamp — with an optional local-only photo captured via CameraX or Photo Picker.",
        Icons.Outlined.CameraAlt
    ),
    TutorialSlide(
        "05",
        "Honest focus & screen time",
        "Analytics separates your intentional focus minutes from device screen time across Today, Week, and Month views.",
        Icons.Outlined.BarChart
    ),
    TutorialSlide(
        "06",
        "Quiet consistency",
        "Build steady streaks with forgiving streak freezes and inline daily or weekly goal editing whenever your schedule shifts.",
        Icons.Outlined.LocalFireDepartment
    )
)

@Composable
fun CadenceTutorialFlow(
    onSkip: () -> Unit,
    onDone: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { tutorialSlides.size })
    val scope = rememberCoroutineScope()

    AtmosphericBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Quick Guide",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(
                        "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { idx ->
                val slide = tutorialSlides[idx]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = slide.number,
                        style = ChronoNumberStyle.copy(fontSize = 14.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = slide.title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = slide.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(tutorialSlides.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (active) 24.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }
                val isLast = pagerState.currentPage == tutorialSlides.lastIndex
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pagerState.currentPage > 0) {
                        EditorialSecondaryButton(
                            text = "Back",
                            onClick = {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        )
                    }
                    EditorialPrimaryButton(
                        text = if (isLast) "Enter Cadence" else "Next",
                        onClick = {
                            if (isLast) onDone()
                            else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tutorial_next_button")
                    )
                }
            }
        }
    }
}
