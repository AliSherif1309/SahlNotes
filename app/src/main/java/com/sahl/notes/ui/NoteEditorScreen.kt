package com.sahl.notes.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sahl.notes.R
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteAttachmentEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.ReminderRepeat
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.LinkExtractor
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.media.VoicePlayerController
import com.sahl.notes.media.VoiceRecorderHelper
import com.sahl.notes.ui.components.ActiveReminderChipRow
import com.sahl.notes.ui.components.ColorPickerSheet
import com.sahl.notes.ui.components.FullScreenImageViewer
import com.sahl.notes.ui.components.ImageAttachSourceSheet
import com.sahl.notes.ui.components.ImageThumbnailStrip
import com.sahl.notes.ui.components.LabelsPickerSheet
import com.sahl.notes.ui.components.LiveRecordingBar
import com.sahl.notes.ui.components.ReminderPickerSheet
import com.sahl.notes.ui.components.SahlConfirmDialog
import com.sahl.notes.ui.components.VoiceAttachmentsColumn
import com.sahl.notes.ui.components.copyNoteToClipboard
import com.sahl.notes.ui.components.formatNoteForSharing
import com.sahl.notes.ui.components.openExternalUrl
import com.sahl.notes.ui.components.repeatLabelRes
import com.sahl.notes.ui.components.shareNoteText
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.MintConfirm
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import com.sahl.notes.ui.theme.borderColor
import com.sahl.notes.ui.theme.surfaceColor
import com.sahl.notes.ui.theme.swatchColor
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import java.util.UUID

private class LinkHighlightVisualTransformation(
    private val linkColor: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val links = LinkExtractor.extract(raw)
        if (links.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val styled = buildAnnotatedString {
            append(raw)
            links.forEach { link ->
                addStyle(
                    style = SpanStyle(
                        color = linkColor,
                        textDecoration = TextDecoration.Underline
                    ),
                    start = link.start.coerceIn(0, raw.length),
                    end = link.end.coerceIn(0, raw.length)
                )
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteId: String,
    isNewlyCreated: Boolean,
    autoStartVoice: Boolean = false,
    viewModel: NotesViewModel,
    allLabels: List<LabelEntity>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val observedNote by viewModel.observeNote(noteId).collectAsState(initial = null)

    var initialized by remember(noteId) { mutableStateOf(false) }
    var title by remember(noteId) { mutableStateOf("") }
    var body by remember(noteId) { mutableStateOf("") }
    var noteType by remember(noteId) { mutableStateOf(NoteType.TEXT) }
    var noteColor by remember(noteId) { mutableStateOf(NoteColor.DEFAULT) }
    var isPinned by remember(noteId) { mutableStateOf(false) }
    var isArchived by remember(noteId) { mutableStateOf(false) }
    var isTrashed by remember(noteId) { mutableStateOf(false) }
    var updatedAtMs by remember(noteId) { mutableStateOf(System.currentTimeMillis()) }
    var checklistItems by remember(noteId) { mutableStateOf<List<ChecklistItemEntity>>(emptyList()) }
    var newChecklistText by remember(noteId) { mutableStateOf("") }
    var completedExpanded by remember(noteId) { mutableStateOf(true) }
    var dirty by remember(noteId) { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val recorder = remember(noteId) { VoiceRecorderHelper() }
    var isRecording by remember(noteId) { mutableStateOf(false) }
    var recordingElapsedMs by remember(noteId) { mutableLongStateOf(0L) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var transcribingAttachmentId by remember { mutableStateOf<String?>(null) }
    var pendingNotifAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var showColorSheet by remember { mutableStateOf(false) }
    var showLabelsSheet by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var showImageSourceSheet by remember { mutableStateOf(false) }
    var viewingImage by remember { mutableStateOf<NoteAttachmentEntity?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteForeverConfirm by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotifAction
        pendingNotifAction = null
        if (granted) {
            action?.invoke()
        } else {
            Toast.makeText(context, context.getString(R.string.notif_permission_denied), Toast.LENGTH_SHORT).show()
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            action()
        } else {
            pendingNotifAction = action
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = viewModel.attachImageFromUri(noteId, uri)
            if (!ok) {
                Toast.makeText(context, context.getString(R.string.image_attach_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val tempFile = pendingCameraFile
        pendingCameraUri = null
        pendingCameraFile = null
        if (success && uri != null) {
            scope.launch {
                val ok = viewModel.attachImageFromUri(noteId, uri)
                runCatching { tempFile?.delete() }
                if (!ok) {
                    Toast.makeText(context, context.getString(R.string.image_attach_failed), Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            runCatching { tempFile?.delete() }
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val targetId = transcribingAttachmentId
        transcribingAttachmentId = null
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                if (targetId != null) {
                    viewModel.updateAttachmentTranscript(targetId, spoken)
                }
                if (noteType == NoteType.TEXT) {
                    body = if (body.isBlank()) spoken else "$body\n$spoken"
                    dirty = true
                }
            }
        }
    }

    fun startVoiceRecording() {
        VoicePlayerController.stop()
        if (recorder.start(context)) {
            recordingElapsedMs = 0L
            isRecording = true
        } else {
            Toast.makeText(context, context.getString(R.string.voice_record_failed), Toast.LENGTH_SHORT).show()
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceRecording()
        } else {
            Toast.makeText(context, context.getString(R.string.voice_mic_permission_denied), Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        val started = System.currentTimeMillis()
        while (isRecording) {
            recordingElapsedMs = System.currentTimeMillis() - started
            delay(200L)
        }
    }

    var autoVoiceTriggered by remember(noteId) { mutableStateOf(false) }

    LaunchedEffect(initialized, autoStartVoice) {
        if (initialized && autoStartVoice && !autoVoiceTriggered && !isTrashed) {
            autoVoiceTriggered = true
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                startVoiceRecording()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(observedNote?.note?.id) {
        val loaded = observedNote ?: return@LaunchedEffect
        if (!initialized) {
            title = loaded.note.title
            body = loaded.note.body
            noteType = loaded.note.type
            noteColor = loaded.color
            isPinned = loaded.note.isPinned
            isArchived = loaded.note.isArchived
            isTrashed = loaded.note.isTrashed
            updatedAtMs = loaded.note.updatedAtMs
            checklistItems = loaded.orderedChecklistItems
            initialized = true
        }
    }

    LaunchedEffect(observedNote?.note?.isTrashed, observedNote?.note?.updatedAtMs) {
        val loaded = observedNote ?: return@LaunchedEffect
        if (initialized) {
            isTrashed = loaded.note.isTrashed
            updatedAtMs = loaded.note.updatedAtMs
        }
    }

    fun flushSave() {
        if (!initialized || isTrashed) return
        if (dirty) {
            dirty = false
            viewModel.saveDraft(
                noteId = noteId,
                title = title,
                body = body,
                type = noteType,
                colorKey = noteColor.key,
                isPinned = isPinned,
                isArchived = isArchived,
                checklistItems = checklistItems
            )
        }
    }

    // Smooth debounced auto-save whenever content changes
    LaunchedEffect(initialized, dirty, title, body, noteType, noteColor, isPinned, isArchived, checklistItems) {
        if (!initialized || isTrashed || !dirty) return@LaunchedEffect
        delay(250L)
        flushSave()
    }

    DisposableEffect(noteId) {
        onDispose {
            if (recorder.isRecording) {
                recorder.cancel()
            }
            flushSave()
        }
    }

    fun handleBack() {
        flushSave()
        viewModel.closeEditor(noteId = noteId, isNewlyCreated = isNewlyCreated)
        onBack()
    }

    BackHandler(onBack = ::handleBack)

    val animatedBg by animateColorAsState(
        targetValue = if (noteColor == NoteColor.DEFAULT) EmeraldBackground else noteColor.surfaceColor(),
        label = "editor_bg"
    )
    val toolbarSurface by animateColorAsState(
        targetValue = if (noteColor == NoteColor.DEFAULT) EmeraldSurface else noteColor.surfaceColor(),
        label = "editor_toolbar"
    )

    val currentSnapshot = remember(observedNote, title, body, noteType, noteColor, isPinned, isArchived, checklistItems) {
        val base = observedNote
        val note = (base?.note ?: com.sahl.notes.data.NoteEntity(id = noteId)).copy(
            title = title,
            body = body,
            type = noteType,
            colorKey = noteColor.key,
            isPinned = isPinned,
            isArchived = isArchived,
            isTrashed = isTrashed,
            updatedAtMs = updatedAtMs
        )
        NoteWithDetails(
            note = note,
            checklistItems = checklistItems,
            labels = base?.labels.orEmpty()
        )
    }

    val linkVisualTransformation = remember { LinkHighlightVisualTransformation(MintConfirm) }
    val detectedLinks = remember(body, noteType) {
        if (noteType == NoteType.TEXT) LinkExtractor.extract(body) else emptyList()
    }
    val groupedChecklist = remember(checklistItems) { ChecklistOrdering.group(checklistItems) }

    fun addChecklistItem(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || isTrashed) return
        val newItem = ChecklistItemEntity(
            id = UUID.randomUUID().toString(),
            noteId = noteId,
            text = text,
            isChecked = false,
            position = groupedChecklist.active.size,
            updatedAtMs = System.currentTimeMillis()
        )
        checklistItems = ChecklistOrdering.reindexGrouped(checklistItems + newItem)
        newChecklistText = ""
        dirty = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBg)
            .displayCutoutPadding()
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = ::handleBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.weight(1f))

            if (!isTrashed) {
                val reminderActive = observedNote?.note?.reminderAtMs != null
                val shadePinned = observedNote?.note?.isPinnedToShade == true

                IconButton(
                    onClick = {
                        runWithNotificationPermission { showReminderSheet = true }
                    }
                ) {
                    Icon(
                        imageVector = if (reminderActive) Icons.Rounded.Alarm else Icons.Rounded.NotificationsNone,
                        contentDescription = stringResource(R.string.reminder_set),
                        tint = if (reminderActive) GoldAccent else TextSecondary
                    )
                }

                IconButton(
                    onClick = {
                        val nextPinned = !shadePinned
                        if (nextPinned) {
                            runWithNotificationPermission {
                                flushSave()
                                viewModel.setPinnedToShade(noteId, true)
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.pinned_to_shade_toast),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            viewModel.setPinnedToShade(noteId, false)
                            Toast.makeText(
                                context,
                                context.getString(R.string.unpinned_from_shade_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = stringResource(
                            if (shadePinned) R.string.unpin_from_shade else R.string.pin_to_shade
                        ),
                        tint = if (shadePinned) MintConfirm else TextSecondary
                    )
                }

                IconButton(
                    onClick = {
                        isPinned = !isPinned
                        if (isPinned) isArchived = false
                        dirty = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(if (isPinned) R.string.unpin else R.string.pin),
                        tint = if (isPinned) GoldAccent else TextSecondary
                    )
                }
            }

            IconButton(
                onClick = {
                    copyNoteToClipboard(context, formatNoteForSharing(currentSnapshot))
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.copy),
                    tint = TextSecondary
                )
            }

            IconButton(
                onClick = {
                    shareNoteText(context, title, formatNoteForSharing(currentSnapshot))
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.share),
                    tint = TextSecondary
                )
            }

            if (!isTrashed) {
                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.more_options),
                            tint = TextSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        modifier = Modifier.background(EmeraldSurfaceElevated)
                    ) {
                        if (noteType == NoteType.TEXT) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.convert_to_checklist),
                                        color = TextPrimary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    checklistItems = ChecklistOrdering.bodyToChecklistItems(noteId, body)
                                    body = ""
                                    noteType = NoteType.CHECKLIST
                                    dirty = true
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.convert_to_text),
                                        color = TextPrimary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    body = ChecklistOrdering.checklistItemsToBody(checklistItems)
                                    checklistItems = emptyList()
                                    noteType = NoteType.TEXT
                                    dirty = true
                                }
                            )
                            if (groupedChecklist.completed.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.checklist_uncheck_all),
                                            color = TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        checklistItems = ChecklistOrdering.uncheckAll(checklistItems)
                                        dirty = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.checklist_delete_checked),
                                            color = DangerRed
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        checklistItems = ChecklistOrdering.deleteCompleted(checklistItems)
                                        dirty = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Trash Read-Only Banner
        if (isTrashed) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldSurface,
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.trash_readonly_banner),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                viewModel.restoreFromTrash(noteId, closeEditorIfOpen = false)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintConfirm,
                                contentColor = EmeraldBackground
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestoreFromTrash,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.restore))
                        }
                        OutlinedButton(
                            onClick = { showDeleteForeverConfirm = true },
                            border = BorderStroke(1.dp, DangerRed)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                tint = DangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.delete_forever),
                                color = DangerRed
                            )
                        }
                    }
                }
            }
        }

        // Scrollable Editor Body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active Reminder Pill
            observedNote?.note?.reminderAtMs?.let { reminderMs ->
                ActiveReminderChipRow(
                    reminderAtMs = reminderMs,
                    repeat = observedNote?.note?.reminderRepeat ?: ReminderRepeat.NONE,
                    readOnly = isTrashed,
                    onOpenReminderPicker = { showReminderSheet = true },
                    onClearReminder = {
                        viewModel.setReminder(noteId, null, ReminderRepeat.NONE)
                        Toast.makeText(
                            context,
                            context.getString(R.string.reminder_removed_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }

            // Attached WebP Images Strip
            ImageThumbnailStrip(
                images = observedNote?.imageAttachments.orEmpty(),
                noteColor = noteColor,
                readOnly = isTrashed,
                onOpenImage = { viewingImage = it },
                onDeleteImage = { viewModel.deleteAttachment(it.id) }
            )

            // Live Voice Recording Bar
            if (isRecording) {
                LiveRecordingBar(
                    elapsedMs = recordingElapsedMs,
                    onCancel = {
                        recorder.cancel()
                        isRecording = false
                    },
                    onStopAndSave = {
                        val clip = recorder.stop()
                        isRecording = false
                        if (clip != null) {
                            viewModel.attachVoiceClip(noteId, clip.relativePath, clip.durationMs)
                        }
                    }
                )
            }

            // Attached Voice Notes
            VoiceAttachmentsColumn(
                voices = observedNote?.voiceAttachments.orEmpty(),
                readOnly = isTrashed,
                onTranscribe = { clip ->
                    transcribingAttachmentId = clip.id
                    val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                        )
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                        putExtra(
                            RecognizerIntent.EXTRA_PROMPT,
                            context.getString(R.string.voice_transcribe_prompt)
                        )
                    }
                    runCatching { speechLauncher.launch(speechIntent) }.onFailure {
                        transcribingAttachmentId = null
                        Toast.makeText(
                            context,
                            context.getString(R.string.voice_transcribe_unavailable),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onDelete = { viewModel.deleteAttachment(it.id) }
            )

            // Title Field
            Box(modifier = Modifier.fillMaxWidth()) {
                if (title.isEmpty()) {
                    Text(
                        text = stringResource(R.string.title_placeholder),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextMuted
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = {
                        if (!isTrashed) {
                            title = it
                            dirty = true
                        }
                    },
                    readOnly = isTrashed,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(
                        color = TextPrimary,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(GoldAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (noteType == NoteType.TEXT) {
                // Plain Text Body with URL visual highlight
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    if (body.isEmpty()) {
                        Text(
                            text = stringResource(R.string.body_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextMuted
                        )
                    }
                    BasicTextField(
                        value = body,
                        onValueChange = {
                            if (!isTrashed) {
                                body = it
                                dirty = true
                            }
                        },
                        readOnly = isTrashed,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = TextPrimary.copy(alpha = 0.94f),
                            textDirection = TextDirection.Content
                        ),
                        visualTransformation = linkVisualTransformation,
                        cursorBrush = SolidColor(GoldAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 260.dp)
                    )
                }

                // Clickable Links Strip when URLs exist in text note
                if (detectedLinks.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldBackground.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, noteColor.borderColor()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = MintConfirm,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.detected_links),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintConfirm
                                )
                            }
                            detectedLinks.distinctBy { it.url }.forEach { link ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(EmeraldSurface.copy(alpha = 0.8f))
                                        .clickable { openExternalUrl(context, link.url) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = link.displayText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDecoration = TextDecoration.Underline
                                        ),
                                        color = GoldAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Checklist Editor: Active items
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    groupedChecklist.active.forEachIndexed { index, item ->
                        ChecklistEditorRow(
                            item = item,
                            canMoveUp = !isTrashed && index > 0,
                            canMoveDown = !isTrashed && index < groupedChecklist.active.lastIndex,
                            readOnly = isTrashed,
                            onToggleChecked = {
                                checklistItems = ChecklistOrdering.toggleItem(checklistItems, item.id)
                                dirty = true
                            },
                            onTextChange = { nextText ->
                                checklistItems = checklistItems.map {
                                    if (it.id == item.id) it.copy(text = nextText, updatedAtMs = System.currentTimeMillis()) else it
                                }
                                dirty = true
                            },
                            onMoveUp = {
                                checklistItems = ChecklistOrdering.moveActiveItem(checklistItems, item.id, -1)
                                dirty = true
                            },
                            onMoveDown = {
                                checklistItems = ChecklistOrdering.moveActiveItem(checklistItems, item.id, +1)
                                dirty = true
                            },
                            onRemove = {
                                checklistItems = ChecklistOrdering.reindexGrouped(
                                    checklistItems.filterNot { it.id == item.id }
                                )
                                dirty = true
                            }
                        )
                    }

                    // Add new checklist item row
                    if (!isTrashed) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.checklist_add_item),
                                tint = GoldAccent,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable(enabled = newChecklistText.isNotBlank()) {
                                        addChecklistItem(newChecklistText)
                                    }
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (newChecklistText.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.checklist_add_item),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextMuted
                                    )
                                }
                                BasicTextField(
                                    value = newChecklistText,
                                    onValueChange = { value ->
                                        if (value.contains('\n')) {
                                            value.lines().forEach { line -> addChecklistItem(line) }
                                        } else {
                                            newChecklistText = value
                                        }
                                    },
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                        color = TextPrimary,
                                        textDirection = TextDirection.Content
                                    ),
                                    cursorBrush = SolidColor(GoldAccent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = { addChecklistItem(newChecklistText) }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (newChecklistText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MintConfirm,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { addChecklistItem(newChecklistText) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = stringResource(R.string.checklist_add_item),
                                        tint = EmeraldBackground,
                                        modifier = Modifier
                                            .padding(6.dp)
                                            .size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Collapsible Completed section
                    if (groupedChecklist.completed.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = noteColor.borderColor().copy(alpha = 0.65f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { completedExpanded = !completedExpanded }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (completedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = MintConfirm,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.checklist_completed_count,
                                    groupedChecklist.completed.size
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MintConfirm
                            )
                        }

                        AnimatedVisibility(visible = completedExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                groupedChecklist.completed.forEach { item ->
                                    ChecklistEditorRow(
                                        item = item,
                                        canMoveUp = false,
                                        canMoveDown = false,
                                        readOnly = isTrashed,
                                        onToggleChecked = {
                                            checklistItems = ChecklistOrdering.toggleItem(checklistItems, item.id)
                                            dirty = true
                                        },
                                        onTextChange = { nextText ->
                                            checklistItems = checklistItems.map {
                                                if (it.id == item.id) it.copy(text = nextText, updatedAtMs = System.currentTimeMillis()) else it
                                            }
                                            dirty = true
                                        },
                                        onMoveUp = {},
                                        onMoveDown = {},
                                        onRemove = {
                                            checklistItems = ChecklistOrdering.reindexGrouped(
                                                checklistItems.filterNot { it.id == item.id }
                                            )
                                            dirty = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Assigned Labels Strip
            val activeLabels = observedNote?.activeLabels.orEmpty()
            if (activeLabels.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeLabels.forEach { label ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldBackground.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, noteColor.borderColor()),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !isTrashed) { showLabelsSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Label,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = label.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = GoldAccent
                                )
                            }
                        }
                    }
                }
            }

            // Last Edited + Auto-save status footer
            val formattedTime = remember(updatedAtMs) {
                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(updatedAtMs))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.edited_fmt, formattedTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                if (!isTrashed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MintConfirm.copy(alpha = if (dirty) 0.45f else 0.9f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.saved_auto),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // Bottom Toolbar (Color, Labels, Pin, Archive, Delete)
        if (!isTrashed) {
            Surface(
                color = toolbarSurface,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                Column {
                    HorizontalDivider(color = noteColor.borderColor().copy(alpha = 0.7f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Color picker button with live swatch dot
                        IconButton(onClick = { showColorSheet = true }) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(noteColor.swatchColor())
                                    .border(1.5.dp, GoldAccent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Palette,
                                    contentDescription = stringResource(R.string.color),
                                    tint = TextPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        // Labels picker button
                        IconButton(onClick = { showLabelsSheet = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Label,
                                contentDescription = stringResource(R.string.labels),
                                tint = TextSecondary
                            )
                        }

                        // Attach Image (Camera / Gallery)
                        IconButton(onClick = { showImageSourceSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = stringResource(R.string.attach_image),
                                tint = TextSecondary
                            )
                        }

                        // Record Voice Note
                        IconButton(
                            onClick = {
                                if (isRecording) {
                                    val clip = recorder.stop()
                                    isRecording = false
                                    if (clip != null) {
                                        viewModel.attachVoiceClip(noteId, clip.relativePath, clip.durationMs)
                                    }
                                } else {
                                    if (ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                    ) {
                                        startVoiceRecording()
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(
                                    if (isRecording) R.string.voice_stop_save else R.string.voice_record
                                ),
                                tint = if (isRecording) DangerRed else TextSecondary
                            )
                        }

                        // Archive toggle
                        IconButton(
                            onClick = {
                                flushSave()
                                viewModel.toggleArchive(currentSnapshot.note, closeEditorIfOpen = true)
                                onBack()
                            }
                        ) {
                            Icon(
                                imageVector = if (isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                contentDescription = stringResource(
                                    if (isArchived) R.string.unarchive else R.string.archive
                                ),
                                tint = TextSecondary
                            )
                        }

                        // Move to Trash (5-second Undo Snackbar)
                        IconButton(
                            onClick = {
                                flushSave()
                                viewModel.moveToTrash(noteId, closeEditorIfOpen = true)
                                onBack()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.delete),
                                tint = DangerRed
                            )
                        }
                    }
                }
            }
        }
    }

    if (showColorSheet) {
        ColorPickerSheet(
            selectedColor = noteColor,
            onSelectColor = { next ->
                noteColor = next
                dirty = true
            },
            onDismiss = { showColorSheet = false }
        )
    }

    if (showLabelsSheet) {
        LabelsPickerSheet(
            allLabels = allLabels,
            assignedLabelIds = observedNote?.activeLabels?.mapTo(HashSet()) { it.id }.orEmpty(),
            onToggleLabel = { labelId, attached ->
                viewModel.toggleNoteLabel(noteId, labelId, attached)
            },
            onCreateLabel = { name ->
                viewModel.createLabel(name, attachToNoteId = noteId)
            },
            onDismiss = { showLabelsSheet = false }
        )
    }

    if (showReminderSheet) {
        ReminderPickerSheet(
            currentReminderAtMs = observedNote?.note?.reminderAtMs,
            currentRepeat = observedNote?.note?.reminderRepeat ?: ReminderRepeat.NONE,
            onSaveReminder = { triggerAtMs, repeat ->
                flushSave()
                viewModel.setReminder(noteId, triggerAtMs, repeat)
                Toast.makeText(
                    context,
                    context.getString(R.string.reminder_saved_toast),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onRemoveReminder = {
                viewModel.setReminder(noteId, null, ReminderRepeat.NONE)
                Toast.makeText(
                    context,
                    context.getString(R.string.reminder_removed_toast),
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { showReminderSheet = false }
        )
    }

    if (showImageSourceSheet) {
        ImageAttachSourceSheet(
            onTakePhoto = {
                val (file, uri) = MediaStorage.createTempCameraCaptureUri(context)
                pendingCameraFile = file
                pendingCameraUri = uri
                runCatching { cameraLauncher.launch(uri) }.onFailure {
                    runCatching { file.delete() }
                    pendingCameraFile = null
                    pendingCameraUri = null
                    Toast.makeText(
                        context,
                        context.getString(R.string.image_attach_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onPickGallery = {
                galleryPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { showImageSourceSheet = false }
        )
    }

    viewingImage?.let { img ->
        FullScreenImageViewer(
            attachment = img,
            canDelete = !isTrashed,
            onDelete = { viewModel.deleteAttachment(img.id) },
            onDismiss = { viewingImage = null }
        )
    }

    if (showDeleteForeverConfirm) {
        SahlConfirmDialog(
            title = stringResource(R.string.delete_forever_confirm_title),
            body = stringResource(R.string.delete_forever_confirm_body),
            confirmLabel = stringResource(R.string.delete_forever),
            destructive = true,
            onConfirm = {
                viewModel.deleteForever(noteId, closeEditorIfOpen = true)
                onBack()
            },
            onDismiss = { showDeleteForeverConfirm = false }
        )
    }
}

@Composable
private fun ChecklistEditorRow(
    item: ChecklistItemEntity,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    readOnly: Boolean,
    onToggleChecked: () -> Unit,
    onTextChange: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val boxBg by animateColorAsState(
        targetValue = if (item.isChecked) MintConfirm else Color.Transparent,
        label = "check_bg"
    )
    val boxBorder by animateColorAsState(
        targetValue = if (item.isChecked) MintConfirm else TextSecondary,
        label = "check_border"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(boxBg)
                .border(1.5.dp, boxBorder, RoundedCornerShape(6.dp))
                .clickable(enabled = !readOnly, onClick = onToggleChecked),
            contentAlignment = Alignment.Center
        ) {
            if (item.isChecked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = EmeraldBackground,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        BasicTextField(
            value = item.text,
            onValueChange = { if (!readOnly) onTextChange(it) },
            readOnly = readOnly,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = if (item.isChecked) TextMuted else TextPrimary,
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                textDirection = TextDirection.Content
            ),
            cursorBrush = SolidColor(GoldAccent),
            modifier = Modifier.weight(1f)
        )

        if (!readOnly && !item.isChecked) {
            if (canMoveUp) {
                IconButton(
                    onClick = onMoveUp,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = stringResource(R.string.move_up),
                        tint = TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            if (canMoveDown) {
                IconButton(
                    onClick = onMoveDown,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = stringResource(R.string.move_down),
                        tint = TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        if (!readOnly) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.remove_item),
                    tint = TextMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}
