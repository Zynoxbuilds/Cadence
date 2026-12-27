package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiMode
import com.example.data.AiNotesResult
import com.example.data.AiPlanItem
import com.example.data.FlashcardItem
import com.example.data.FocusSession
import com.example.data.QuizQuestion
import com.example.data.StudyArtifact
import com.example.data.StudyTask
import com.example.data.Subject
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.domain.CoachBriefingEngine
import com.example.domain.WeeklyBriefing
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.EditorialRule
import com.example.ui.components.ErrorBanner
import com.example.ui.components.KoraWeeklyBriefingCard
import com.example.ui.components.PlanBlockPreviewCard
import com.example.ui.components.SectionHeader
import com.example.viewmodel.ChatTurn

private val KORA_MODE_ORDER = listOf(AiMode.COACH, AiMode.TUTOR, AiMode.NOTES, AiMode.PLANNER)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    selectedMode: AiMode,
    profile: UserProfile?,
    subjects: List<Subject>,
    tasks: List<StudyTask>,
    sessions: List<FocusSession>,
    chatTurns: List<ChatTurn>,
    chatState: UiState<String>,
    notesState: UiState<AiNotesResult>?,
    planState: UiState<Pair<String, List<AiPlanItem>>>?,
    savedArtifacts: List<StudyArtifact>,
    briefingState: UiState<WeeklyBriefing>? = null,
    addedPlanKeys: Set<String> = emptySet(),
    onRefreshBriefing: () -> Unit = {},
    onSelectMode: (AiMode) -> Unit,
    onNewChat: () -> Unit,
    onSendChat: (String, String) -> Unit,
    onGenerateNotes: (String, String, Bitmap?) -> Unit,
    onGeneratePlan: (String) -> Unit,
    onAddPlanBlockToPlanner: (AiPlanItem) -> Unit,
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var selectedSubjectName by remember(subjects) { mutableStateOf(subjects.firstOrNull()?.name.orEmpty()) }
    var promptInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    var planConstraint by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val src = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                        val maxSide = 1280
                        val w = info.size.width
                        val h = info.size.height
                        if (w > maxSide || h > maxSide) {
                            val scale = maxSide.toFloat() / maxOf(w, h)
                            decoder.setTargetSize((w * scale).toInt(), (h * scale).toInt())
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                attachedBitmap = raw
            }
        }
    }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            // Calm editorial header
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).testTag("ai_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kora AI",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = selectedMode.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    if (selectedMode == AiMode.TUTOR || selectedMode == AiMode.COACH) {
                        TextButton(
                            onClick = onNewChat,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ai_new_chat_button")
                        ) {
                            Text("New chat", style = MaterialTheme.typography.labelLarge, color = secondary)
                        }
                    }
                }

                // Segmented sanctuary mode bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    KORA_MODE_ORDER.forEach { mode ->
                        val active = selectedMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectMode(mode)
                                }
                                .testTag("ai_mode_${mode.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                color = if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedMode,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "kora_mode_body"
            ) { mode ->
                when (mode) {
                    AiMode.COACH, AiMode.TUTOR -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                if (mode == AiMode.COACH) {
                                    item {
                                        KoraWeeklyBriefingCard(
                                            briefingState = briefingState,
                                            addedPlanKeys = addedPlanKeys,
                                            onRefresh = onRefreshBriefing,
                                            onAddBlock = onAddPlanBlockToPlanner
                                        )
                                    }
                                    item {
                                        SectionHeader(title = "Ask Kora anything")
                                    }
                                }

                                if (subjects.isNotEmpty() && mode == AiMode.TUTOR) {
                                    item {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            subjects.take(5).forEach { sub ->
                                                FilterChip(
                                                    selected = selectedSubjectName == sub.name,
                                                    shape = RoundedCornerShape(999.dp),
                                                    onClick = { selectedSubjectName = sub.name },
                                                    label = { Text(sub.name) }
                                                )
                                            }
                                        }
                                    }
                                }

                                if (chatTurns.isEmpty()) {
                                    item {
                                        val prompts = if (mode == AiMode.TUTOR) {
                                            listOf(
                                                "Explain Bayes' theorem with a simple example",
                                                "Break down mitosis vs meiosis step-by-step",
                                                "Help me understand recursion visually"
                                            )
                                        } else {
                                            listOf(
                                                "Where am I losing focus most this week?",
                                                "Suggest a realistic pace for tomorrow",
                                                "How are my Urges Resisted trending?"
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    Icons.Outlined.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = secondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (mode == AiMode.TUTOR) "Try a study question" else "Suggested check-ins",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = secondary
                                                )
                                            }
                                            prompts.forEach { p ->
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(MaterialTheme.colorScheme.background)
                                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            onSendChat(p, selectedSubjectName)
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    contentAlignment = Alignment.CenterStart
                                                ) {
                                                    Text(
                                                        text = p,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onBackground
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    items(chatTurns) { turn ->
                                        val isUser = turn.role == "USER"
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .widthIn(max = 520.dp)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(
                                                        if (isUser) primary.copy(alpha = 0.12f)
                                                        else MaterialTheme.colorScheme.surface
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isUser) primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant,
                                                        RoundedCornerShape(18.dp)
                                                    )
                                                    .padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = if (isUser) "You" else "Kora",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (isUser) primary else secondary
                                                )
                                                if (turn.streaming && turn.content.isBlank()) {
                                                    Column(
                                                        verticalArrangement = Arrangement.spacedBy(7.dp),
                                                        modifier = Modifier
                                                            .widthIn(min = 160.dp)
                                                            .padding(vertical = 4.dp)
                                                    ) {
                                                        com.example.ui.components.ShimmerLine(
                                                            modifier = Modifier.fillMaxWidth(0.88f),
                                                            height = 10.dp
                                                        )
                                                        com.example.ui.components.ShimmerLine(
                                                            modifier = Modifier.fillMaxWidth(0.58f),
                                                            height = 10.dp
                                                        )
                                                    }
                                                } else {
                                                    Text(
                                                        text = turn.content,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onBackground
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (chatState is UiState.Error) {
                                    item { ErrorBanner(chatState.message) }
                                }
                            }

                            // Calm chat composer
                            EditorialRule()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = promptInput,
                                    onValueChange = { promptInput = it.take(1000) },
                                    placeholder = {
                                        Text(
                                            if (mode == AiMode.TUTOR) "Ask about a concept..."
                                            else "Ask your coach about your week..."
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("ai_chat_input")
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (promptInput.isNotBlank() && chatState !is UiState.Loading) primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable(enabled = promptInput.isNotBlank() && chatState !is UiState.Loading) {
                                            val text = promptInput
                                            promptInput = ""
                                            onSendChat(text, selectedSubjectName)
                                        }
                                        .testTag("ai_send_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Outlined.Send,
                                        contentDescription = "Send prompt",
                                        tint = if (promptInput.isNotBlank() && chatState !is UiState.Loading) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    AiMode.NOTES -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        "Turn notes into active recall",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    OutlinedTextField(
                                        value = notesInput,
                                        onValueChange = { notesInput = it.take(6000) },
                                        label = { Text("Paste lecture notes, terms, or excerpt") },
                                        minLines = 4,
                                        maxLines = 7,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("ai_notes_input")
                                    )
                                    if (attachedBitmap != null) {
                                        Box(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                                            Image(
                                                bitmap = attachedBitmap!!.asImageBitmap(),
                                                contentDescription = "Attached study note photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                                            )
                                            IconButton(
                                                onClick = { attachedBitmap = null },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .background(
                                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                                        CircleShape
                                                    )
                                            ) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Remove image")
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.height(50.dp)
                                        ) {
                                            Icon(Icons.Outlined.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Photo")
                                        }
                                        EditorialPrimaryButton(
                                            text = "Generate Kit",
                                            icon = Icons.Outlined.AutoAwesome,
                                            onClick = { onGenerateNotes(selectedSubjectName, notesInput, attachedBitmap) },
                                            enabled = (notesInput.isNotBlank() || attachedBitmap != null) && notesState !is UiState.Loading,
                                            modifier = Modifier.weight(1f).height(50.dp).testTag("ai_generate_notes_button")
                                        )
                                    }
                                }
                            }

                            when (notesState) {
                                is UiState.Loading -> item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                            .padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "Building your study kit...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        com.example.ui.components.PanelContentShimmer(rowCount = 2)
                                    }
                                }
                                is UiState.Error -> item { ErrorBanner(notesState.message) }
                                is UiState.Success -> {
                                    val kit = notesState.data
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .border(1.dp, primary.copy(alpha = 0.3f), RoundedCornerShape(20.dp))
                                                .padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(kit.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                                            Text(kit.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (kit.keyPoints.isNotEmpty()) {
                                                EditorialRule()
                                                Text("Key takeaways", style = MaterialTheme.typography.labelLarge, color = primary)
                                                kit.keyPoints.forEach { pt ->
                                                    Text("• $pt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
                                                }
                                            }
                                        }
                                    }
                                    if (kit.flashcards.isNotEmpty()) {
                                        item { SectionHeader(title = "Flashcards · Tap to flip") }
                                        items(kit.flashcards) { card -> FlashcardFlipTile(card) }
                                    }
                                    if (kit.quiz.isNotEmpty()) {
                                        item { SectionHeader(title = "Practice quiz") }
                                        items(kit.quiz) { q -> QuizQuestionCard(q) }
                                    }
                                }
                                null -> Unit
                            }

                            if (savedArtifacts.isNotEmpty()) {
                                item { SectionHeader(title = "Saved kits · ${savedArtifacts.size}") }
                                items(savedArtifacts.take(5), key = { it.id }) { art ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(Icons.Outlined.Style, contentDescription = null, tint = secondary)
                                        Column {
                                            Text(art.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                            Text(
                                                "${art.artifactType.lowercase().replace('_', ' ')} · ${art.subjectName.ifBlank { "General" }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(20.dp)) }
                        }
                    }

                    AiMode.PLANNER -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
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
                                    Text(
                                        "Realistic study plan",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        "Balances ${tasks.size} tasks around your busy hours (${profile?.schoolStartHour ?: 8}:00–${profile?.schoolEndHour ?: 15}:00) and daily target.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = planConstraint,
                                        onValueChange = { planConstraint = it.take(300) },
                                        label = { Text("Note for Kora (e.g., exam Friday, lighter evening)") },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    EditorialPrimaryButton(
                                        text = "Generate Preview Plan",
                                        icon = Icons.Outlined.AutoAwesome,
                                        onClick = { onGeneratePlan(planConstraint) },
                                        enabled = planState !is UiState.Loading,
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_generate_plan_button")
                                    )
                                }
                            }

                            when (planState) {
                                is UiState.Loading -> item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                            .padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            "Drafting calm study blocks...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        com.example.ui.components.PanelContentShimmer(rowCount = 3)
                                    }
                                }
                                is UiState.Error -> item { ErrorBanner(planState.message) }
                                is UiState.Success -> {
                                    val (overview, blocks) = planState.data
                                    item {
                                        Text(
                                            text = overview,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(primary.copy(alpha = 0.08f))
                                                .padding(14.dp)
                                        )
                                    }
                                    items(blocks) { itemBlock ->
                                        val key = CoachBriefingEngine.blockKey(itemBlock)
                                        PlanBlockPreviewCard(
                                            item = itemBlock,
                                            added = key in addedPlanKeys,
                                            onAdd = { onAddPlanBlockToPlanner(itemBlock) }
                                        )
                                    }
                                }
                                null -> Unit
                            }
                            item { Spacer(Modifier.height(20.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlashcardFlipTile(card: FlashcardItem) {
    var flipped by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (flipped) primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (flipped) primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(18.dp)
            )
            .clickable { flipped = !flipped }
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (flipped) "Answer · Tap to flip back" else "Prompt · Tap to reveal",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (flipped) primary else secondary
        )
        Text(
            text = if (flipped) card.back else card.front,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun QuizQuestionCard(q: QuizQuestion) {
    var chosen by remember { mutableIntStateOf(-1) }
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(q.question, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        q.options.forEachIndexed { idx, opt ->
            val selected = chosen == idx
            val isCorrect = idx == q.correctIndex
            val bg = when {
                chosen == -1 -> MaterialTheme.colorScheme.background
                isCorrect -> primary.copy(alpha = 0.14f)
                selected -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            }
            val border = when {
                chosen == -1 -> MaterialTheme.colorScheme.outlineVariant
                isCorrect -> primary
                selected -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .border(1.dp, border, RoundedCornerShape(12.dp))
                    .clickable { chosen = idx },
                color = bg,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = opt,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        if (chosen != -1 && q.explanation.isNotBlank()) {
            Text(
                text = q.explanation,
                style = MaterialTheme.typography.bodySmall,
                color = if (chosen == q.correctIndex) primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
