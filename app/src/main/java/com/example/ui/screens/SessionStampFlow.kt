package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.DateUtils
import com.example.data.SessionStampRecord
import com.example.data.SessionStampStore
import com.example.data.StampAspectFormat
import com.example.data.StampTemplateStyle
import com.example.ui.components.BotanicalAwakeningCelebration
import com.example.ui.components.EditorialPrimaryButton
import com.example.ui.components.EditorialRule
import com.example.ui.components.EditorialSecondaryButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StampArchiveGridTile
import com.example.ui.components.StampStudioPager
import com.example.ui.components.renderAndSaveStampBitmap
import com.example.ui.components.saveStampToGallery
import com.example.ui.components.shareStampFile
import com.example.ui.theme.ChronoNumberStyle
import com.example.viewmodel.CompletionFeedback
import kotlinx.coroutines.launch
import java.io.File

private enum class StampStep { MOMENT, CAMERA, STAMP }

@Composable
fun SessionStampModalFlow(
    feedback: CompletionFeedback,
    stampStore: SessionStampStore,
    onSaveRecord: (SessionStampRecord) -> Unit,
    onDeletePhoto: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenProgressHub: () -> Unit = onDismiss,
    urgesResistedToday: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val stampCode = remember(feedback.stampCode) {
        feedback.stampCode.ifBlank { DateUtils.generateStampCode(DateUtils.todayKey()) }
    }
    val dateKey = remember { DateUtils.todayKey() }
    var step by remember { mutableStateOf(StampStep.MOMENT) }
    var returnStepAfterCamera by remember { mutableStateOf(StampStep.MOMENT) }
    var localPhotoPath by remember { mutableStateOf<String?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var exportedFile by remember { mutableStateOf<File?>(null) }
    var selectedStyle by remember { mutableStateOf(StampTemplateStyle.GLASS_OVERLAY) }
    var selectedFormat by remember { mutableStateOf(StampAspectFormat.STORY_9_16) }
    var caption by remember(feedback.description) { mutableStateOf(feedback.description) }
    var isExporting by remember { mutableStateOf(false) }

    val buildRecord = {
        SessionStampRecord(
            stampCode = stampCode,
            dateKey = dateKey,
            activityCategory = feedback.subjectName.ifBlank { "Study" },
            description = caption.trim(),
            durationMinutes = feedback.minutesFocused,
            completedAtEpochMs = feedback.completedAtEpochMs,
            photoPath = localPhotoPath,
            exportedCardPath = exportedFile?.absolutePath,
            streakDays = feedback.streakAfter.coerceAtLeast(0),
            xpEarned = feedback.xpEarned.coerceAtLeast(0),
            urgesResisted = urgesResistedToday.coerceAtLeast(0),
            templateStyle = selectedStyle.name,
            aspectFormat = selectedFormat.name
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraError = null
            step = StampStep.CAMERA
        } else {
            cameraError = "Camera permission declined. You can choose a photo or skip."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = stampStore.copyPickerPhotoToLocal(uri, stampCode)
                if (copied != null) {
                    localPhotoPath = copied
                    onSaveRecord(buildRecord().copy(photoPath = copied))
                    step = StampStep.STAMP
                } else {
                    cameraError = "Could not load selected photo."
                }
            }
        }
    }

    val openCamera = {
        returnStepAfterCamera = step
        val hasCam = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCam) {
            step = StampStep.CAMERA
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val openGallery = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    BackHandler {
        when (step) {
            StampStep.CAMERA -> step = returnStepAfterCamera
            StampStep.STAMP -> step = StampStep.MOMENT
            StampStep.MOMENT -> onDismiss()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (step) {
            StampStep.CAMERA -> {
                CameraXCaptureView(
                    outputFile = stampStore.newCameraPhotoFile(stampCode),
                    onCaptured = { path ->
                        localPhotoPath = path
                        onSaveRecord(buildRecord().copy(photoPath = path))
                        step = StampStep.STAMP
                    },
                    onError = { msg ->
                        cameraError = msg
                        step = returnStepAfterCamera
                    },
                    onClose = { step = returnStepAfterCamera }
                )
            }

            StampStep.MOMENT -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close")
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BotanicalAwakeningCelebration(feedback = feedback)

                        Spacer(Modifier.height(4.dp))
                        EditorialRule()
                        Text(
                            text = "Optional · Style your shareable Session Stamp with a quiet desk photo. Photos stay strictly on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        cameraError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EditorialPrimaryButton(
                            text = "Style & Share Stamp",
                            icon = Icons.Outlined.AutoAwesome,
                            onClick = { step = StampStep.STAMP },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("stamp_open_studio_button")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            EditorialSecondaryButton(
                                text = "Take Photo",
                                icon = Icons.Outlined.CameraAlt,
                                onClick = openCamera,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stamp_take_photo_button")
                            )
                            EditorialSecondaryButton(
                                text = "Gallery",
                                icon = Icons.Outlined.PhotoLibrary,
                                onClick = openGallery,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stamp_pick_photo_button")
                            )
                        }
                        TextButton(
                            onClick = onOpenProgressHub,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("completion_open_progress_hub_button")
                        ) {
                            Icon(
                                Icons.Outlined.Eco,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Open Progress Hub",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            StampStep.STAMP -> {
                val record = buildRecord()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { step = StampStep.MOMENT }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Stamp Studio",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                "Swipe to compare styles",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Done")
                        }
                    }

                    StampStudioPager(
                        record = record,
                        selectedStyle = selectedStyle,
                        selectedFormat = selectedFormat,
                        onSelectStyle = { selectedStyle = it },
                        onSelectFormat = { selectedFormat = it },
                        caption = caption,
                        onCaptionChange = { caption = it }
                    )

                    // Photo quick controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorialSecondaryButton(
                            text = if (localPhotoPath != null) "Retake" else "Camera",
                            icon = Icons.Outlined.CameraAlt,
                            onClick = openCamera,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stamp_studio_camera_button")
                        )
                        EditorialSecondaryButton(
                            text = if (localPhotoPath != null) "Swap Photo" else "Gallery",
                            icon = Icons.Outlined.PhotoLibrary,
                            onClick = openGallery,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stamp_studio_gallery_button")
                        )
                    }

                    if (localPhotoPath != null) {
                        TextButton(
                            onClick = {
                                onDeletePhoto(stampCode)
                                localPhotoPath = null
                                exportedFile = null
                            },
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .heightIn(min = 48.dp)
                                .testTag("stamp_remove_photo_button")
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Remove photo from device", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    cameraError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    // Export actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EditorialSecondaryButton(
                            text = if (isExporting) "Rendering…" else "Share",
                            icon = Icons.Outlined.Share,
                            enabled = !isExporting,
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    val recToSave = buildRecord()
                                    val file = renderAndSaveStampBitmap(
                                        stampStore = stampStore,
                                        record = recToSave,
                                        style = selectedStyle,
                                        format = selectedFormat
                                    )
                                    isExporting = false
                                    if (file != null) {
                                        exportedFile = file
                                        onSaveRecord(recToSave.copy(exportedCardPath = file.absolutePath))
                                        shareStampFile(context, file, recToSave.stampCode)
                                    } else {
                                        Toast.makeText(context, "Could not render stamp image", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stamp_share_button")
                        )
                        EditorialSecondaryButton(
                            text = if (isExporting) "Saving…" else "Save Image",
                            icon = Icons.Outlined.Download,
                            enabled = !isExporting,
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    val recToSave = buildRecord()
                                    val file = renderAndSaveStampBitmap(
                                        stampStore = stampStore,
                                        record = recToSave,
                                        style = selectedStyle,
                                        format = selectedFormat
                                    )
                                    isExporting = false
                                    if (file != null) {
                                        exportedFile = file
                                        onSaveRecord(recToSave.copy(exportedCardPath = file.absolutePath))
                                        val displayName = "${recToSave.stampCode}_${selectedFormat.shortLabel.replace(':', 'x')}.png"
                                        val saved = saveStampToGallery(context, file, displayName)
                                        Toast.makeText(
                                            context,
                                            if (saved) "Stamp saved to Photos (${selectedFormat.shortLabel})" else "Saved locally in Cadence",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(context, "Could not render stamp image", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("stamp_save_image_button")
                        )
                    }

                    EditorialPrimaryButton(
                        text = "Save Stamp & Done",
                        icon = Icons.Outlined.BookmarkAdded,
                        onClick = {
                            onSaveRecord(buildRecord())
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stamp_done_button")
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
fun SessionStampsArchiveScreen(
    stamps: List<SessionStampRecord>,
    stampStore: SessionStampStore,
    onDeletePhoto: (String) -> Unit,
    onDeleteStamp: (String) -> Unit,
    onBack: () -> Unit,
    onUpdateStamp: (SessionStampRecord) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedStamp by remember { mutableStateOf<SessionStampRecord?>(null) }
    var editingStyle by remember { mutableStateOf(StampTemplateStyle.GLASS_OVERLAY) }
    var editingFormat by remember { mutableStateOf(StampAspectFormat.STORY_9_16) }
    var editingCaption by remember { mutableStateOf("") }
    var editingPhotoPath by remember { mutableStateOf<String?>(null) }
    var showArchiveCamera by remember { mutableStateOf(false) }
    var archiveError by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    val openEditor: (SessionStampRecord) -> Unit = { rec ->
        selectedStamp = rec
        editingStyle = StampTemplateStyle.safeParse(rec.templateStyle)
        editingFormat = StampAspectFormat.safeParse(rec.aspectFormat)
        editingCaption = rec.description
        editingPhotoPath = rec.photoPath
        archiveError = null
        showArchiveCamera = false
    }

    val buildEditedRecord: (SessionStampRecord) -> SessionStampRecord = { base ->
        base.copy(
            description = editingCaption.trim(),
            photoPath = editingPhotoPath,
            templateStyle = editingStyle.name,
            aspectFormat = editingFormat.name
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            archiveError = null
            showArchiveCamera = true
        } else {
            archiveError = "Camera permission declined. Try choosing a photo from Gallery."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val current = selectedStamp ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val copied = stampStore.copyPickerPhotoToLocal(uri, current.stampCode)
                if (copied != null) {
                    editingPhotoPath = copied
                    val updated = buildEditedRecord(current).copy(photoPath = copied)
                    selectedStamp = updated
                    onUpdateStamp(updated)
                } else {
                    archiveError = "Could not load selected photo."
                }
            }
        }
    }

    BackHandler {
        when {
            showArchiveCamera -> showArchiveCamera = false
            selectedStamp != null -> selectedStamp = null
            else -> onBack()
        }
    }

    val activeStamp = selectedStamp
    if (activeStamp != null && showArchiveCamera) {
        CameraXCaptureView(
            outputFile = stampStore.newCameraPhotoFile(activeStamp.stampCode),
            onCaptured = { path ->
                editingPhotoPath = path
                val updated = buildEditedRecord(activeStamp).copy(photoPath = path)
                selectedStamp = updated
                onUpdateStamp(updated)
                showArchiveCamera = false
            },
            onError = { msg ->
                archiveError = msg
                showArchiveCamera = false
            },
            onClose = { showArchiveCamera = false }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Session Stamps",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Tap any stamp to switch styles, swap photos, change export size, or re-share. Saved strictly on this device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        EditorialRule()
        Spacer(Modifier.height(14.dp))

        if (stamps.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.CameraAlt,
                title = "No session stamps yet",
                subtitle = "Complete any focus session to save your first shareable stamp.",
                motif = com.example.ui.components.BotanicalEmptyMotif.SEAL
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 158.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(stamps, key = { it.stampCode }) { rec ->
                    StampArchiveGridTile(
                        record = rec,
                        onClick = { openEditor(rec) }
                    )
                }
            }
        }
    }

    // Customizable Archive Stamp Studio overlay
    selectedStamp?.let { base ->
        val editedRecord = buildEditedRecord(base)
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        base.stampCode,
                        style = ChronoNumberStyle.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = {
                            onUpdateStamp(editedRecord)
                            selectedStamp = null
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close editor")
                    }
                }

                StampStudioPager(
                    record = editedRecord,
                    selectedStyle = editingStyle,
                    selectedFormat = editingFormat,
                    onSelectStyle = { editingStyle = it },
                    onSelectFormat = { editingFormat = it },
                    caption = editingCaption,
                    onCaptionChange = { editingCaption = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditorialSecondaryButton(
                        text = if (editingPhotoPath != null) "Retake" else "Camera",
                        icon = Icons.Outlined.CameraAlt,
                        onClick = {
                            val hasCam = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) showArchiveCamera = true
                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("archive_stamp_camera_button")
                    )
                    EditorialSecondaryButton(
                        text = if (editingPhotoPath != null) "Swap Photo" else "Gallery",
                        icon = Icons.Outlined.PhotoLibrary,
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("archive_stamp_gallery_button")
                    )
                }

                archiveError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialSecondaryButton(
                        text = if (isExporting) "Rendering…" else "Share",
                        icon = Icons.Outlined.Share,
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val updated = buildEditedRecord(base)
                                val file = renderAndSaveStampBitmap(
                                    stampStore = stampStore,
                                    record = updated,
                                    style = editingStyle,
                                    format = editingFormat
                                )
                                isExporting = false
                                if (file != null) {
                                    onUpdateStamp(updated.copy(exportedCardPath = file.absolutePath))
                                    shareStampFile(context, file, updated.stampCode)
                                } else {
                                    Toast.makeText(context, "Could not render stamp image", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("archive_stamp_share_button")
                    )
                    EditorialSecondaryButton(
                        text = if (isExporting) "Saving…" else "Save Image",
                        icon = Icons.Outlined.Download,
                        enabled = !isExporting,
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val updated = buildEditedRecord(base)
                                val file = renderAndSaveStampBitmap(
                                    stampStore = stampStore,
                                    record = updated,
                                    style = editingStyle,
                                    format = editingFormat
                                )
                                isExporting = false
                                if (file != null) {
                                    onUpdateStamp(updated.copy(exportedCardPath = file.absolutePath))
                                    val displayName = "${updated.stampCode}_${editingFormat.shortLabel.replace(':', 'x')}.png"
                                    val saved = saveStampToGallery(context, file, displayName)
                                    Toast.makeText(
                                        context,
                                        if (saved) "Saved to Photos (${editingFormat.shortLabel})" else "Saved locally in Cadence",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    Toast.makeText(context, "Could not render stamp image", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("archive_stamp_save_button")
                    )
                }

                EditorialPrimaryButton(
                    text = "Save Changes",
                    icon = Icons.Outlined.BookmarkAdded,
                    onClick = {
                        onUpdateStamp(editedRecord)
                        selectedStamp = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("archive_stamp_update_button")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (editingPhotoPath != null) {
                        TextButton(
                            onClick = {
                                onDeletePhoto(base.stampCode)
                                editingPhotoPath = null
                                selectedStamp = editedRecord.copy(photoPath = null, exportedCardPath = null)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Remove photo")
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    TextButton(
                        onClick = {
                            onDeleteStamp(base.stampCode)
                            selectedStamp = null
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("archive_stamp_delete_button")
                    ) {
                        Text("Delete stamp", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraXCaptureView(
    outputFile: File,
    onCaptured: (String) -> Unit,
    onError: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val future = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        future.addListener({
            runCatching {
                val provider = future.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                provider.unbindAll()
                provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
                imageCapture = capture
            }.onFailure {
                onError("Camera unavailable on this device. Try choosing from Gallery.")
            }
        }, executor)
        onDispose {
            runCatching { future.get().unbindAll() }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .size(48.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
        ) {
            Icon(Icons.Outlined.Close, contentDescription = "Close camera", tint = Color.White)
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 42.dp)
                .size(72.dp)
                .clip(CircleShape)
                .border(3.dp, Color.White, CircleShape)
                .padding(6.dp)
                .clip(CircleShape)
                .background(if (isCapturing) Color.Gray else Color.White)
                .clickable(enabled = !isCapturing) {
                    val capture = imageCapture ?: return@clickable
                    isCapturing = true
                    val options = ImageCapture.OutputFileOptions.Builder(outputFile).build()
                    capture.takePicture(
                        options,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isCapturing = false
                                onCaptured(outputFile.absolutePath)
                            }
                            override fun onError(exception: ImageCaptureException) {
                                isCapturing = false
                                onError("Could not capture photo. You can pick one or skip.")
                            }
                        }
                    )
                }
        )
    }
}
