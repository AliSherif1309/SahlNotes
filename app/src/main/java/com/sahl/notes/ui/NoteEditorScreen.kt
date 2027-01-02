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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.sahl.notes.data.SahlTasksHandoff
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.LinkExtractor
import com.sahl.notes.domain.RichNoteParser
import com.sahl.notes.export.NotePdfExporter
import com.sahl.notes.media.ImageOcrHelper
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.media.OcrResult
import com.sahl.notes.media.VoicePlayerController
import com.sahl.notes.media.VoiceRecorderHelper
import com.sahl.notes.security.BiometricVault
import com.sahl.notes.ui.components.ActiveReminderChipRow
import com.sahl.notes.ui.components.ChecklistSmartHeader
import com.sahl.notes.ui.components.ColorPickerSheet
import com.sahl.notes.ui.components.FullScreenImageViewer
import com.sahl.notes.ui.components.ImageAttachSourceSheet
import com.sahl.notes.ui.components.ImageThumbnailStrip
import com.sahl.notes.ui.components.LabelsPickerSheet
import com.sahl.notes.ui.components.LiveRecordingBar
import com.sahl.notes.ui.components.MarkdownPreviewView
import com.sahl.notes.ui.components.ReminderPickerSheet
import com.sahl.notes.ui.components.SahlConfirmDialog
import com.sahl.notes.ui.components.VersionHistorySheet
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FormatIndentDecrease
import androidx.compose.material.icons.rounded.FormatIndentIncrease
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.SortByAlpha
import com.sahl.notes.domain.ArabicSearchNormalizer
import com.sahl.notes.domain.EditorUndoManager
import com.sahl.notes.domain.InlineAutocomplete
import com.sahl.notes.domain.MarkdownFormatAction
import com.sahl.notes.domain.MarkdownFormatter
import com.sahl.notes.domain.VoiceMarkerCodec
import com.sahl.notes.domain.VoiceTimestampMarker
import com.sahl.notes.export.NoteMarkdownExporter
import com.sahl.notes.export.ObsidianNoteExporter
import com.sahl.notes.ui.components.BacklinksFooterCard
import com.sahl.notes.ui.components.DocumentScanPreviewDialog
import com.sahl.notes.ui.components.EditorFormattingToolbar
import com.sahl.notes.ui.components.FindInNoteBar
import com.sahl.notes.ui.components.InlineAutocompleteStrip
import com.sahl.notes.ui.components.SketchPadDialog
import com.sahl.notes.ui.theme.GoldAccentDim
import com.sahl.notes.ui.theme.PrimaryFill
import com.sahl.notes.ui.theme.PrimaryInk
import com.sahl.notes.ui.theme.surfaceColor
import com.sahl.notes.ui.theme.swatchColor
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date
import java.util.UUID

private class RichEditorVisualTransformation(
    private val linkColor: Color,
    private val hashtagColor: Color,
    private val wikiColor: Color,
    private val codeBg: Color,
    private val findQuery: String = "",
    private val activeMatchIndex: Int = 0,
    private val findBg: Color = Color.Transparent,
    private val findActiveBg: Color = Color.Transparent,
    private val findActiveFg: Color = Color.Black
) : VisualTransformation {
    private val codeRegex = Regex("""`[^`\r\n]+`""")

    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val links = LinkExtractor.extract(raw)
        val tags = RichNoteParser.extractHashtags(raw)
        val wikis = RichNoteParser.extractWikiLinks(raw)
        val codes = codeRegex.findAll(raw).toList()
        val findRanges = if (findQuery.isNotBlank()) ArabicSearchNormalizer.findHighlightRanges(raw, findQuery) else emptyList()
        if (links.isEmpty() && tags.isEmpty() && wikis.isEmpty() && codes.isEmpty() && findRanges.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val styled = buildAnnotatedString {
            append(raw)
            codes.forEach { m ->
                addStyle(
                    style = SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        color = linkColor,
                        background = codeBg
                    ),
                    start = m.range.first.coerceIn(0, raw.length),
                    end = (m.range.last + 1).coerceIn(0, raw.length)
                )
            }
            tags.forEach { tag ->
                addStyle(
                    style = SpanStyle(
                        color = hashtagColor,
                        fontWeight = FontWeight.SemiBold
                    ),
                    start = tag.start.coerceIn(0, raw.length),
                    end = tag.end.coerceIn(0, raw.length)
                )
            }
            wikis.forEach { wiki ->
                addStyle(
                    style = SpanStyle(
                        color = wikiColor,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline
                    ),
                    start = wiki.start.coerceIn(0, raw.length),
                    end = wiki.end.coerceIn(0, raw.length)
                )
            }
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
            findRanges.forEachIndexed { idx, r ->
                val isCurrent = idx == activeMatchIndex
                addStyle(
                    style = SpanStyle(
                        background = if (isCurrent) findActiveBg else findBg,
                        color = if (isCurrent) findActiveFg else hashtagColor,
                        fontWeight = FontWeight.Bold
                    ),
                    start = r.first.coerceIn(0, raw.length),
                    end = (r.last + 1).coerceIn(0, raw.length)
                )
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

private data class EditorUndoSnapshot(
    val title: String,
    val body: String,
    val checklistItems: List<ChecklistItemEntity>
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteId: String,
    isNewlyCreated: Boolean,
    autoStartVoice: Boolean = false,
    autoStartCameraOcr: Boolean = false,
    viewModel: NotesViewModel,
    allLabels: List<LabelEntity>,
    onSelectHashtag: (String) -> Unit,
    onOpenLinkedNote: (NoteWithDetails) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val observedNote by viewModel.observeNote(noteId).collectAsState(initial = null)
    val revisions by viewModel.observeRevisions(noteId).collectAsState(initial = emptyList())
    val autocompleteNoteTitles by viewModel.autocompleteNoteTitles.collectAsState()
    val autocompleteHashtags by viewModel.autocompleteHashtags.collectAsState()
    val sahlTasksInstalled = remember(context) { SahlTasksHandoff.isInstalled(context) }

    val bodyFocusRequester = remember(noteId) { FocusRequester() }
    val newChecklistFocusRequester = remember(noteId) { FocusRequester() }
    var autoFocusDone by remember(noteId) { mutableStateOf(false) }
    var isFocusMode by remember(noteId) { mutableStateOf(false) }

    var initialized by remember(noteId) { mutableStateOf(false) }
    var title by remember(noteId) { mutableStateOf("") }
    var bodyValue by remember(noteId) { mutableStateOf(TextFieldValue("")) }
    val body = bodyValue.text
    var noteType by remember(noteId) { mutableStateOf(NoteType.TEXT) }
    var noteColor by remember(noteId) { mutableStateOf(NoteColor.DEFAULT) }
    var isPinned by remember(noteId) { mutableStateOf(false) }
    var isArchived by remember(noteId) { mutableStateOf(false) }
    var isTrashed by remember(noteId) { mutableStateOf(false) }
    var isLocked by remember(noteId) { mutableStateOf(false) }
    var isPreviewMode by remember(noteId) { mutableStateOf(false) }
    var updatedAtMs by remember(noteId) { mutableStateOf(System.currentTimeMillis()) }
    var checklistItems by remember(noteId) { mutableStateOf<List<ChecklistItemEntity>>(emptyList()) }
    var newChecklistText by remember(noteId) { mutableStateOf("") }
    var completedExpanded by remember(noteId) { mutableStateOf(true) }
    var dirty by remember(noteId) { mutableStateOf(false) }

    // Undo/Redo stack
    val undoManager = remember(noteId) { EditorUndoManager<EditorUndoSnapshot>() }
    var undoVersion by remember(noteId) { mutableStateOf(0) }
    var suppressUndoPush by remember(noteId) { mutableStateOf(false) }

    // Find-in-Note state
    var showFindBar by remember(noteId) { mutableStateOf(false) }
    var findQuery by remember(noteId) { mutableStateOf("") }
    var findMatchIndex by remember(noteId) { mutableStateOf(0) }

    // Checklist focus management for seamless Enter -> next item flow
    val checklistFocusRequesters = remember(noteId) { mutableMapOf<String, FocusRequester>() }
    var pendingFocusItemId by remember(noteId) { mutableStateOf<String?>(null) }

    // Automatic Backlinks ("Linked from (N)")
    val backlinks by remember(noteId, title) {
        viewModel.observeBacklinks(noteId, title)
    }.collectAsState(initial = emptyList())

    val scope = rememberCoroutineScope()
    val recorder = remember(noteId) { VoiceRecorderHelper() }
    var isRecording by remember(noteId) { mutableStateOf(false) }
    var recordingElapsedMs by remember(noteId) { mutableLongStateOf(0L) }
    var recordingAmplitudes by remember(noteId) { mutableStateOf<List<Float>>(emptyList()) }
    var recordingMarkers by remember(noteId) { mutableStateOf<List<VoiceTimestampMarker>>(emptyList()) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraIsDocScan by remember { mutableStateOf(false) }
    var pendingDocScanUri by remember { mutableStateOf<Uri?>(null) }
    var pendingDocScanTempFile by remember { mutableStateOf<File?>(null) }
    var transcribingAttachmentId by remember { mutableStateOf<String?>(null) }
    var extractingAttachmentId by remember(noteId) { mutableStateOf<String?>(null) }
    var pendingNotifAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var showColorSheet by remember { mutableStateOf(false) }
    var showLabelsSheet by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var showImageSourceSheet by remember { mutableStateOf(false) }
    var showVersionHistorySheet by remember { mutableStateOf(false) }
    var showSketchPad by remember { mutableStateOf(false) }
    var annotatingAttachment by remember { mutableStateOf<NoteAttachmentEntity?>(null) }
    var viewingImage by remember { mutableStateOf<NoteAttachmentEntity?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteForeverConfirm by remember { mutableStateOf(false) }
    var pendingObsidianExport by remember { mutableStateOf<NoteWithDetails?>(null) }

    val obsidianFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val pending = pendingObsidianExport
        pendingObsidianExport = null
        if (uri == null) return@rememberLauncherForActivityResult
        if (ObsidianNoteExporter.persistFolderUri(context, uri) && pending != null) {
            scope.launch {
                val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    ObsidianNoteExporter.saveToObsidianFolder(context, pending)
                }
                res.fold(
                    { name ->
                        Toast.makeText(
                            context,
                            context.getString(R.string.export_obsidian_saved, name),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    {
                        Toast.makeText(
                            context,
                            context.getString(R.string.export_obsidian_failed),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        } else if (pending != null) {
            Toast.makeText(
                context,
                context.getString(R.string.export_obsidian_failed),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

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
        val isDocScan = pendingCameraIsDocScan
        pendingCameraUri = null
        pendingCameraFile = null
        pendingCameraIsDocScan = false
        if (success && uri != null) {
            if (isDocScan) {
                pendingDocScanUri = uri
                pendingDocScanTempFile = tempFile
            } else {
                scope.launch {
                    val ok = viewModel.attachImageFromUri(noteId, uri)
                    runCatching { tempFile?.delete() }
                    if (!ok) {
                        Toast.makeText(context, context.getString(R.string.image_attach_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else {
            runCatching { tempFile?.delete() }
        }
    }

    fun launchCameraCapture(asDocumentScan: Boolean) {
        val (file, uri) = MediaStorage.createTempCameraCaptureUri(context)
        pendingCameraFile = file
        pendingCameraUri = uri
        pendingCameraIsDocScan = asDocumentScan
        runCatching { cameraLauncher.launch(uri) }.onFailure {
            runCatching { file.delete() }
            pendingCameraFile = null
            pendingCameraUri = null
            pendingCameraIsDocScan = false
            Toast.makeText(
                context,
                context.getString(R.string.image_attach_failed),
                Toast.LENGTH_SHORT
            ).show()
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
                    val nextBody = if (body.isBlank()) spoken else "$body\n$spoken"
                    bodyValue = TextFieldValue(nextBody, TextRange(nextBody.length))
                    dirty = true
                }
            }
        }
    }

    fun startVoiceRecording() {
        VoicePlayerController.stop()
        if (recorder.start(context)) {
            recordingElapsedMs = 0L
            recordingAmplitudes = emptyList()
            recordingMarkers = emptyList()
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
            val amp = recorder.readNormalizedAmplitude()
            recordingAmplitudes = (recordingAmplitudes + amp).takeLast(48)
            delay(90L)
        }
    }

    var autoVoiceTriggered by remember(noteId) { mutableStateOf(false) }
    var autoCameraOcrTriggered by remember(noteId) { mutableStateOf(false) }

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

    LaunchedEffect(initialized, autoStartCameraOcr) {
        if (initialized && autoStartCameraOcr && !autoCameraOcrTriggered && !isTrashed) {
            autoCameraOcrTriggered = true
            launchCameraCapture(asDocumentScan = true)
        }
    }

    LaunchedEffect(initialized, isNewlyCreated, autoStartVoice, autoStartCameraOcr) {
        if (initialized && isNewlyCreated && !autoFocusDone && !autoStartVoice && !autoStartCameraOcr && !isTrashed) {
            autoFocusDone = true
            delay(180L)
            runCatching {
                if (noteType == NoteType.CHECKLIST) newChecklistFocusRequester.requestFocus()
                else bodyFocusRequester.requestFocus()
            }
        }
    }

    LaunchedEffect(observedNote?.note?.id) {
        val loaded = observedNote ?: return@LaunchedEffect
        if (!initialized) {
            title = loaded.note.title
            bodyValue = TextFieldValue(loaded.note.body, TextRange(loaded.note.body.length))
            noteType = loaded.note.type
            noteColor = loaded.color
            isPinned = loaded.note.isPinned
            isArchived = loaded.note.isArchived
            isTrashed = loaded.note.isTrashed
            isLocked = loaded.note.isLocked
            updatedAtMs = loaded.note.updatedAtMs
            checklistItems = loaded.orderedChecklistItems
            undoManager.reset(EditorUndoSnapshot(loaded.note.title, loaded.note.body, loaded.orderedChecklistItems))
            undoVersion++
            initialized = true
        }
    }

    // Record Undo snapshots cleanly after typing pauses
    LaunchedEffect(initialized, title, body, checklistItems) {
        if (!initialized || isTrashed) return@LaunchedEffect
        if (suppressUndoPush) {
            suppressUndoPush = false
            return@LaunchedEffect
        }
        delay(350L)
        undoManager.push(EditorUndoSnapshot(title, body, checklistItems))
        undoVersion++
    }

    // Focus newly inserted checklist item seamlessly
    LaunchedEffect(pendingFocusItemId, checklistItems) {
        val targetId = pendingFocusItemId ?: return@LaunchedEffect
        val req = checklistFocusRequesters[targetId]
        if (req != null) {
            runCatching { req.requestFocus() }
            pendingFocusItemId = null
        }
    }

    LaunchedEffect(observedNote?.note?.isTrashed, observedNote?.note?.updatedAtMs, observedNote?.note?.isLocked) {
        val loaded = observedNote ?: return@LaunchedEffect
        if (initialized) {
            isTrashed = loaded.note.isTrashed
            isLocked = loaded.note.isLocked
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

    val currentSnapshot = remember(observedNote, title, body, noteType, noteColor, isPinned, isArchived, isLocked, checklistItems) {
        val base = observedNote
        val note = (base?.note ?: com.sahl.notes.data.NoteEntity(id = noteId)).copy(
            title = title,
            body = body,
            type = noteType,
            colorKey = noteColor.key,
            isPinned = isPinned,
            isArchived = isArchived,
            isTrashed = isTrashed,
            isLocked = isLocked,
            updatedAtMs = updatedAtMs
        )
        NoteWithDetails(
            note = note,
            checklistItems = checklistItems,
            labels = base?.labels.orEmpty(),
            attachments = base?.attachments.orEmpty()
        )
    }

    val findMatchRanges = remember(body, findQuery, showFindBar) {
        if (showFindBar && findQuery.isNotBlank()) {
            ArabicSearchNormalizer.findHighlightRanges(body, findQuery)
        } else {
            emptyList()
        }
    }
    val safeFindIndex = if (findMatchRanges.isEmpty()) 0 else findMatchIndex.coerceIn(0, findMatchRanges.lastIndex)

    val mintColorVal = MintConfirm
    val goldColorVal = GoldAccent
    val codeBgVal = EmeraldSurfaceElevated
    val findBgVal = GoldAccentDim
    val findActiveBgVal = PrimaryFill
    val findActiveFgVal = PrimaryInk
    val linkVisualTransformation = remember(
        mintColorVal, goldColorVal, codeBgVal, findQuery, safeFindIndex, showFindBar, findBgVal, findActiveBgVal, findActiveFgVal
    ) {
        RichEditorVisualTransformation(
            linkColor = mintColorVal,
            hashtagColor = goldColorVal,
            wikiColor = mintColorVal,
            codeBg = codeBgVal,
            findQuery = if (showFindBar) findQuery else "",
            activeMatchIndex = safeFindIndex,
            findBg = findBgVal,
            findActiveBg = findActiveBgVal,
            findActiveFg = findActiveFgVal
        )
    }

    val wordStats = remember(title, body, checklistItems, noteType) {
        MarkdownFormatter.computeWordStats(
            title = title,
            body = if (noteType == NoteType.TEXT) body else "",
            checklistTexts = if (noteType == NoteType.CHECKLIST) checklistItems.map { it.text } else emptyList()
        )
    }

    fun applyUndo() {
        val live = EditorUndoSnapshot(title, body, checklistItems)
        if (undoManager.currentSnapshot != live) {
            undoManager.push(live)
        }
        val prev = undoManager.undo() ?: return
        suppressUndoPush = true
        title = prev.title
        bodyValue = TextFieldValue(prev.body, TextRange(prev.body.length))
        checklistItems = prev.checklistItems
        dirty = true
        undoVersion++
    }

    fun applyRedo() {
        val next = undoManager.redo() ?: return
        suppressUndoPush = true
        title = next.title
        bodyValue = TextFieldValue(next.body, TextRange(next.body.length))
        checklistItems = next.checklistItems
        dirty = true
        undoVersion++
    }

    fun applyMarkdownFormat(action: MarkdownFormatAction) {
        if (isTrashed || noteType != NoteType.TEXT) return
        val res = MarkdownFormatter.applyFormat(
            text = bodyValue.text,
            selectionStart = bodyValue.selection.min,
            selectionEnd = bodyValue.selection.max,
            action = action
        )
        bodyValue = TextFieldValue(res.text, TextRange(res.selectionStart, res.selectionEnd))
        dirty = true
    }
    val detectedLinks = remember(body, noteType) {
        if (noteType == NoteType.TEXT) LinkExtractor.extract(body) else emptyList()
    }
    val detectedHashtags = remember(title, body, checklistItems, noteType) {
        val combined = buildString {
            append(title)
            append('\n')
            append(body)
            if (noteType == NoteType.CHECKLIST) {
                checklistItems.forEach { append('\n').append(it.text) }
            }
        }
        RichNoteParser.extractUniqueHashtags(combined)
    }
    val detectedWikiLinks = remember(body, noteType) {
        if (noteType == NoteType.TEXT) {
            RichNoteParser.extractWikiLinks(body).distinctBy { it.targetTitle.lowercase() }
        } else {
            emptyList()
        }
    }
    val groupedChecklist = remember(checklistItems) { ChecklistOrdering.group(checklistItems) }
    val checklistProgress = remember(checklistItems) { ChecklistOrdering.progress(checklistItems) }

    fun handleWikiLinkTap(targetTitle: String) {
        flushSave()
        scope.launch {
            val found = viewModel.findLinkedNote(targetTitle, excludeNoteId = noteId)
            if (found != null) {
                onOpenLinkedNote(found)
            } else {
                viewModel.createAndOpenTitledNote(targetTitle)
                Toast.makeText(
                    context,
                    context.getString(R.string.wiki_link_created_toast),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun runImageOcr(attachment: NoteAttachmentEntity) {
        if (isTrashed || extractingAttachmentId != null) return
        extractingAttachmentId = attachment.id
        scope.launch {
            val file = MediaStorage.resolveFile(context, attachment.localPath)
            val result = ImageOcrHelper.extractText(context, file)
            extractingAttachmentId = null
            when (result) {
                is OcrResult.Success -> {
                    if (noteType == NoteType.CHECKLIST) {
                        val lines = result.text.lines().map { it.trim() }.filter { it.isNotEmpty() }
                        val appended = lines.mapIndexed { idx, line ->
                            ChecklistItemEntity(
                                id = UUID.randomUUID().toString(),
                                noteId = noteId,
                                text = line,
                                isChecked = false,
                                position = checklistItems.size + idx,
                                updatedAtMs = System.currentTimeMillis()
                            )
                        }
                        if (appended.isNotEmpty()) {
                            checklistItems = ChecklistOrdering.reindexGrouped(checklistItems + appended)
                            dirty = true
                        }
                    } else {
                        val nextBody = if (body.isBlank()) result.text else "$body\n\n${result.text}"
                        bodyValue = TextFieldValue(nextBody, TextRange(nextBody.length))
                        dirty = true
                    }
                    viewingImage = null
                    Toast.makeText(
                        context,
                        context.getString(R.string.ocr_extracted_toast),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                OcrResult.Empty -> {
                    Toast.makeText(
                        context,
                        context.getString(R.string.ocr_no_text_found),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                is OcrResult.Error -> {
                    Toast.makeText(
                        context,
                        context.getString(R.string.ocr_failed_toast),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun toggleNoteLockInEditor() {
        val nextLocked = !isLocked
        if (nextLocked && !BiometricVault.isDeviceSecurityAvailable(context)) {
            Toast.makeText(
                context,
                context.getString(R.string.vault_no_device_security),
                Toast.LENGTH_LONG
            ).show()
            return
        }
        flushSave()
        isLocked = nextLocked
        if (nextLocked) {
            viewModel.markNoteUnlocked(noteId)
        }
        viewModel.setLocked(noteId, nextLocked)
        Toast.makeText(
            context,
            context.getString(if (nextLocked) R.string.note_locked_toast else R.string.note_unlocked_toast),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun addChecklistItem(rawText: String, indentLevel: Int = 0) {
        val text = rawText.trim()
        if (text.isEmpty() || isTrashed) return
        val newItem = ChecklistItemEntity(
            id = UUID.randomUUID().toString(),
            noteId = noteId,
            text = text,
            isChecked = false,
            position = groupedChecklist.active.size,
            updatedAtMs = System.currentTimeMillis(),
            indentLevel = indentLevel
        )
        checklistItems = ChecklistOrdering.reindexGrouped(checklistItems + newItem)
        newChecklistText = ""
        dirty = true
    }

    fun insertChecklistItemAfter(afterItemId: String, indentLevel: Int) {
        if (isTrashed) return
        val grouped = ChecklistOrdering.group(checklistItems)
        val active = grouped.active.toMutableList()
        val idx = active.indexOfFirst { it.id == afterItemId }
        val newItem = ChecklistItemEntity(
            id = UUID.randomUUID().toString(),
            noteId = noteId,
            text = "",
            isChecked = false,
            position = if (idx >= 0) idx + 1 else active.size,
            updatedAtMs = System.currentTimeMillis(),
            indentLevel = indentLevel
        )
        if (idx >= 0) active.add(idx + 1, newItem) else active.add(newItem)
        val reindexed = (active + grouped.completed).mapIndexed { i, it -> it.copy(position = i) }
        checklistItems = reindexed
        pendingFocusItemId = newItem.id
        dirty = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(animatedBg)
    ) {
        // Always-visible Top App Bar with 48dp RTL-aware Back button (hidden in serene Focus Mode)
        if (!isFocusMode) {
        Surface(
            color = toolbarSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.statusBars
                                .union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        )
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = ::handleBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = GoldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))

            if (!isTrashed) {
                val reminderActive = observedNote?.note?.reminderAtMs != null
                val shadePinned = observedNote?.note?.isPinnedToShade == true

                if (noteType == NoteType.TEXT) {
                    IconButton(onClick = { isPreviewMode = !isPreviewMode }) {
                        Icon(
                            imageVector = if (isPreviewMode) Icons.Rounded.Edit else Icons.Rounded.Visibility,
                            contentDescription = stringResource(
                                if (isPreviewMode) R.string.edit_markdown else R.string.preview_markdown
                            ),
                            tint = if (isPreviewMode) GoldAccent else TextSecondary
                        )
                    }
                }

                IconButton(onClick = ::toggleNoteLockInEditor) {
                    Icon(
                        imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = stringResource(
                            if (isLocked) R.string.unlock_note else R.string.lock_note
                        ),
                        tint = if (isLocked) GoldAccent else TextSecondary
                    )
                }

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
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.FindInPage, contentDescription = null, tint = GoldAccent)
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.find_in_note),
                                    color = TextPrimary
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                showFindBar = !showFindBar
                                if (!showFindBar) findQuery = ""
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isFocusMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = null,
                                    tint = GoldAccent
                                )
                            },
                            text = {
                                Text(
                                    text = stringResource(
                                        if (isFocusMode) R.string.exit_focus_mode else R.string.focus_mode
                                    ),
                                    color = TextPrimary
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                isFocusMode = !isFocusMode
                            }
                        )
                        if (!isLocked) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.FileCopy, contentDescription = null, tint = TextSecondary)
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.duplicate_note),
                                        color = TextPrimary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    flushSave()
                                    viewModel.duplicateNote(noteId, openCopy = true) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.note_duplicated_toast),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.NoteAdd, contentDescription = null, tint = MintConfirm)
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.save_as_template),
                                        color = TextPrimary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    flushSave()
                                    viewModel.saveNoteAsCustomTemplate(noteId) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.template_saved_toast),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = GoldAccent)
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.version_history),
                                    color = TextPrimary
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                flushSave()
                                showVersionHistorySheet = true
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = GoldAccent)
                            },
                            text = {
                                Text(
                                    text = stringResource(R.string.export_pdf),
                                    color = TextPrimary
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                flushSave()
                                scope.launch {
                                    val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        NotePdfExporter.sharePdf(context, currentSnapshot.copy(note = currentSnapshot.note.copy(isLocked = false)))
                                    }
                                    if (!ok) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.export_pdf_failed),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        )
                        if (!isLocked) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MintConfirm)
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.export_obsidian),
                                        color = TextPrimary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    flushSave()
                                    val snapshot = currentSnapshot
                                    if (!ObsidianNoteExporter.hasSavedFolder(context)) {
                                        pendingObsidianExport = snapshot
                                        obsidianFolderLauncher.launch(null)
                                    } else {
                                        scope.launch {
                                            val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                ObsidianNoteExporter.saveToObsidianFolder(context, snapshot)
                                            }
                                            res.fold(
                                                { name ->
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.export_obsidian_saved, name),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                },
                                                {
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.export_obsidian_failed),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MintConfirm)
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.export_markdown),
                                        color = TextPrimary
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    flushSave()
                                    scope.launch {
                                        val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            NoteMarkdownExporter.shareMarkdown(context, currentSnapshot)
                                        }
                                        if (!ok) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.export_markdown_failed),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            )
                        }
                        if (sahlTasksInstalled) {
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(Icons.Rounded.Send, contentDescription = null, tint = MintConfirm)
                                },
                                text = {
                                    Text(
                                        text = stringResource(R.string.send_to_sahl_tasks),
                                        color = MintConfirm
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    flushSave()
                                    SahlTasksHandoff.sendToSahlTasks(
                                        context,
                                        currentSnapshot.copy(note = currentSnapshot.note.copy(isLocked = false))
                                    )
                                }
                            )
                        }
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TextSecondary)
                            },
                            text = {
                                Text(text = stringResource(R.string.copy), color = TextPrimary)
                            },
                            onClick = {
                                showMoreMenu = false
                                copyNoteToClipboard(context, formatNoteForSharing(currentSnapshot))
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = TextSecondary)
                            },
                            text = {
                                Text(text = stringResource(R.string.share), color = TextPrimary)
                            },
                            onClick = {
                                showMoreMenu = false
                                shareNoteText(context, title, formatNoteForSharing(currentSnapshot))
                            }
                        )
                        HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.5f))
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
                                    isPreviewMode = false
                                    checklistItems = ChecklistOrdering.bodyToChecklistItems(noteId, body)
                                    bodyValue = TextFieldValue("")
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
                                    val converted = ChecklistOrdering.checklistItemsToBody(checklistItems)
                                    bodyValue = TextFieldValue(converted, TextRange(converted.length))
                                    checklistItems = emptyList()
                                    noteType = NoteType.TEXT
                                    dirty = true
                                }
                            )
                            if (groupedChecklist.active.isNotEmpty()) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = MintConfirm)
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(R.string.checklist_check_all),
                                            color = MintConfirm
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        checklistItems = ChecklistOrdering.checkAll(checklistItems)
                                        dirty = true
                                    }
                                )
                            }
                            if (groupedChecklist.active.size > 1) {
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(Icons.Rounded.SortByAlpha, contentDescription = null, tint = TextSecondary)
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(R.string.checklist_sort_az),
                                            color = TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        checklistItems = ChecklistOrdering.sortActiveAlphabetically(checklistItems)
                                        dirty = true
                                    }
                                )
                            }
                            if (groupedChecklist.completed.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(R.string.checklist_uncheck_all),
                                            color = GoldAccent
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
                HorizontalDivider(
                    thickness = 1.dp,
                    color = if (noteColor == NoteColor.DEFAULT) EmeraldBorder else noteColor.borderColor()
                )
            }
        }
        } // end if (!isFocusMode) top bar

        if (isFocusMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.statusBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = EmeraldSurfaceElevated.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .clickable { isFocusMode = false }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FullscreenExit,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.exit_focus_mode),
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldAccent
                        )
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

        // In-Editor Find-in-Note bar
        AnimatedVisibility(visible = showFindBar) {
            FindInNoteBar(
                query = findQuery,
                matchCount = findMatchRanges.size,
                currentMatchIndex = safeFindIndex,
                onQueryChange = {
                    findQuery = it
                    findMatchIndex = 0
                },
                onPrevMatch = {
                    if (findMatchRanges.isNotEmpty()) {
                        findMatchIndex = (safeFindIndex - 1 + findMatchRanges.size) % findMatchRanges.size
                    }
                },
                onNextMatch = {
                    if (findMatchRanges.isNotEmpty()) {
                        findMatchIndex = (safeFindIndex + 1) % findMatchRanges.size
                    }
                },
                onClose = {
                    showFindBar = false
                    findQuery = ""
                }
            )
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

            // Attached WebP Images Strip with 1-tap Offline ML Kit OCR + Photo Annotation
            ImageThumbnailStrip(
                images = observedNote?.imageAttachments.orEmpty(),
                noteColor = noteColor,
                readOnly = isTrashed,
                extractingAttachmentId = extractingAttachmentId,
                onOpenImage = { viewingImage = it },
                onExtractText = { runImageOcr(it) },
                onAnnotateImage = { annotatingAttachment = it },
                onDeleteImage = { viewModel.deleteAttachment(it.id) }
            )

            // Live Voice Recording Bar with real-time waveform + timestamp markers
            if (isRecording) {
                LiveRecordingBar(
                    elapsedMs = recordingElapsedMs,
                    amplitudes = recordingAmplitudes,
                    markerCount = recordingMarkers.size,
                    onAddMarker = {
                        recordingMarkers = recordingMarkers + VoiceTimestampMarker(
                            id = UUID.randomUUID().toString(),
                            positionMs = recordingElapsedMs
                        )
                        Toast.makeText(
                            context,
                            context.getString(R.string.voice_marker_added_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onCancel = {
                        recorder.cancel()
                        isRecording = false
                        recordingAmplitudes = emptyList()
                        recordingMarkers = emptyList()
                    },
                    onStopAndSave = {
                        val clip = recorder.stop()
                        val markersJson = VoiceMarkerCodec.encode(recordingMarkers)
                        isRecording = false
                        recordingAmplitudes = emptyList()
                        recordingMarkers = emptyList()
                        if (clip != null) {
                            viewModel.attachVoiceClip(noteId, clip.relativePath, clip.durationMs, markersJson)
                        }
                    }
                )
            }

            // Attached Voice Notes (custom waveform scrub bar + 1x/1.5x/2x speed + markers)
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
                onUpdateMarkers = { clip, json ->
                    viewModel.updateAttachmentMarkers(clip.id, json)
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
                if (isPreviewMode) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldBackground.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, noteColor.borderColor()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 240.dp)
                    ) {
                        MarkdownPreviewView(
                            body = body,
                            showSendToSahlTasks = sahlTasksInstalled && !isLocked,
                            onOpenUrl = { url -> openExternalUrl(context, url) },
                            onClickHashtag = { tag ->
                                flushSave()
                                onSelectHashtag(tag)
                            },
                            onClickWikiLink = { target -> handleWikiLinkTap(target) },
                            onToggleTaskLine = if (!isTrashed) {
                                { lineIndex ->
                                    val updated = RichNoteParser.toggleTaskAtLine(bodyValue.text, lineIndex)
                                    if (updated != bodyValue.text) {
                                        bodyValue = TextFieldValue(updated, TextRange(updated.length))
                                        dirty = true
                                    }
                                }
                            } else null,
                            onSendTaskLineToSahlTasks = { taskLine ->
                                SahlTasksHandoff.sendSingleItemToSahlTasks(
                                    context = context,
                                    itemText = taskLine,
                                    noteTitle = title,
                                    reminderAtMs = observedNote?.note?.reminderAtMs,
                                    sourceNoteId = noteId
                                )
                            },
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    // Instant distraction-free text editor with live URL / #hashtag / [[wiki]] / Find highlight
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
                            value = bodyValue,
                            onValueChange = { next ->
                                if (!isTrashed) {
                                    val textChanged = next.text != bodyValue.text
                                    val smart = if (textChanged) {
                                        MarkdownFormatter.applySmartNewline(
                                            previousText = bodyValue.text,
                                            newText = next.text,
                                            newCursor = next.selection.end
                                        )
                                    } else null
                                    bodyValue = if (smart != null) {
                                        TextFieldValue(smart.text, TextRange(smart.selectionStart, smart.selectionEnd))
                                    } else {
                                        next
                                    }
                                    if (textChanged) dirty = true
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
                                .focusRequester(bodyFocusRequester)
                        )
                    }
                }

                // Clickable [[Note Links]] strip
                if (detectedWikiLinks.isNotEmpty()) {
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
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = MintConfirm,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.detected_wiki_links),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintConfirm
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                detectedWikiLinks.forEach { wiki ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = EmeraldSurface.copy(alpha = 0.85f),
                                        border = BorderStroke(1.dp, MintConfirm.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { handleWikiLinkTap(wiki.targetTitle) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Text(
                                                text = wiki.targetTitle,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    textDirection = TextDirection.Content
                                                ),
                                                color = MintConfirm,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = MintConfirm,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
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
                // Smart Reusable Checklist Header: Slim Gold Progress Bar + 1-tap Uncheck All + Send to SahlTasks
                ChecklistSmartHeader(
                    progress = checklistProgress,
                    readOnly = isTrashed,
                    showSendToSahlTasks = !isTrashed && sahlTasksInstalled,
                    onUncheckAll = {
                        checklistItems = ChecklistOrdering.uncheckAll(checklistItems)
                        dirty = true
                    },
                    onSendToSahlTasks = {
                        flushSave()
                        SahlTasksHandoff.sendToSahlTasks(
                            context,
                            currentSnapshot.copy(note = currentSnapshot.note.copy(isLocked = false))
                        )
                    }
                )

                // Checklist Editor: Active items with touch drag-to-reorder, sub-item indent, Enter flow & SahlTasks handoff
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    groupedChecklist.active.forEachIndexed { index, item ->
                        val itemFocusRequester = remember(item.id) {
                            checklistFocusRequesters.getOrPut(item.id) { FocusRequester() }
                        }
                        ChecklistEditorRow(
                            item = item,
                            canMoveUp = !isTrashed && index > 0,
                            canMoveDown = !isTrashed && index < groupedChecklist.active.lastIndex,
                            readOnly = isTrashed,
                            showSendToSahlTasks = sahlTasksInstalled && !isLocked && item.text.isNotBlank(),
                            focusRequester = itemFocusRequester,
                            onToggleChecked = {
                                checklistItems = ChecklistOrdering.toggleItem(checklistItems, item.id)
                                dirty = true
                            },
                            onTextChange = { nextText ->
                                if (nextText.contains('\n')) {
                                    val clean = nextText.replace("\n", "")
                                    checklistItems = checklistItems.map {
                                        if (it.id == item.id) it.copy(text = clean, updatedAtMs = System.currentTimeMillis()) else it
                                    }
                                    insertChecklistItemAfter(item.id, item.indentLevel)
                                } else {
                                    checklistItems = checklistItems.map {
                                        if (it.id == item.id) it.copy(text = nextText, updatedAtMs = System.currentTimeMillis()) else it
                                    }
                                    dirty = true
                                }
                            },
                            onEnterNext = {
                                insertChecklistItemAfter(item.id, item.indentLevel)
                            },
                            onToggleIndent = {
                                val nextIndent = if (item.indentLevel > 0) 0 else 1
                                checklistItems = ChecklistOrdering.setIndent(checklistItems, item.id, nextIndent)
                                dirty = true
                            },
                            onDragReorder = { deltaSteps ->
                                checklistItems = ChecklistOrdering.moveActiveItem(checklistItems, item.id, deltaSteps)
                                dirty = true
                            },
                            onSendItemToSahlTasks = {
                                SahlTasksHandoff.sendSingleItemToSahlTasks(
                                    context = context,
                                    itemText = item.text,
                                    noteTitle = title,
                                    reminderAtMs = observedNote?.note?.reminderAtMs,
                                    sourceNoteId = noteId
                                )
                            },
                            onRemove = {
                                checklistFocusRequesters.remove(item.id)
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(newChecklistFocusRequester)
                                )
                            }
                            if (newChecklistText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = PrimaryFill,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { addChecklistItem(newChecklistText) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = stringResource(R.string.checklist_add_item),
                                        tint = PrimaryInk,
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
                                        showSendToSahlTasks = false,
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
                                        onEnterNext = {},
                                        onToggleIndent = {},
                                        onDragReorder = {},
                                        onSendItemToSahlTasks = {},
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

            // Detected #Hashtags clickable filter strip
            if (detectedHashtags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    detectedHashtags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldBackground.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MintConfirm.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    flushSave()
                                    onSelectHashtag(tag)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tag,
                                    contentDescription = null,
                                    tint = MintConfirm,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MintConfirm
                                )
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

            // Collapsible Automatic Backlinks ("Linked from (N)")
            if (backlinks.isNotEmpty()) {
                BacklinksFooterCard(
                    backlinks = backlinks,
                    onOpenNote = { linked ->
                        flushSave()
                        onOpenLinkedNote(linked)
                    }
                )
            }

            // Word & Reading-Time Count + OCR Indexed Badge
            if (wordStats.words > 0 || !observedNote?.note?.ocrIndex.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (wordStats.words > 0) {
                        val statsLabel = if (wordStats.readingMinutes <= 1 && wordStats.words < 150) {
                            stringResource(R.string.stats_words_short_fmt, wordStats.words)
                        } else {
                            stringResource(R.string.stats_words_read_fmt, wordStats.words, wordStats.readingMinutes)
                        }
                        Text(
                            text = statsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    if (!observedNote?.note?.ocrIndex.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldSurfaceElevated,
                            border = BorderStroke(1.dp, MintConfirm.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = stringResource(R.string.ocr_indexed_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MintConfirm,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Last Edited + Version History trigger + Auto-save status footer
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
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !isTrashed) {
                            flushSave()
                            showVersionHistorySheet = true
                        }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.version_history),
                        tint = if (revisions.isNotEmpty()) GoldAccent else TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.edited_fmt, formattedTime),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    if (revisions.isNotEmpty()) {
                        Text(
                            text = "(${revisions.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent
                        )
                    }
                }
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

        // Floating Formatting Toolbar + Bottom Media/Action Toolbar (docked above keyboard)
        if (!isTrashed && !isFocusMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
            ) {
                // Live inline `[[Wiki Link]]` & `#hashtag` autocomplete strip
                if (noteType == NoteType.TEXT && !isPreviewMode) {
                    val trigger = remember(bodyValue.text, bodyValue.selection) {
                        if (bodyValue.selection.collapsed) {
                            InlineAutocomplete.detectTrigger(bodyValue.text, bodyValue.selection.end)
                        } else null
                    }
                    if (trigger != null) {
                        val suggestions = remember(trigger, autocompleteNoteTitles, autocompleteHashtags, noteId) {
                            val normQ = ArabicSearchNormalizer.normalize(trigger.query)
                            when (trigger.kind) {
                                InlineAutocomplete.TriggerKind.WIKI_LINK -> {
                                    autocompleteNoteTitles
                                        .asSequence()
                                        .filter { it.first != noteId }
                                        .map { it.second }
                                        .filter {
                                            normQ.isEmpty() || ArabicSearchNormalizer.normalize(it).contains(normQ)
                                        }
                                        .distinctBy { ArabicSearchNormalizer.normalize(it) }
                                        .take(8)
                                        .toList()
                                }
                                InlineAutocomplete.TriggerKind.HASHTAG -> {
                                    autocompleteHashtags
                                        .asSequence()
                                        .filter {
                                            normQ.isEmpty() || ArabicSearchNormalizer.normalize(it).contains(normQ)
                                        }
                                        .take(8)
                                        .toList()
                                }
                            }
                        }
                        if (suggestions.isNotEmpty()) {
                            InlineAutocompleteStrip(
                                kind = trigger.kind,
                                suggestions = suggestions,
                                onSelect = { picked ->
                                    val res = InlineAutocomplete.applySuggestion(bodyValue.text, trigger, picked)
                                    bodyValue = TextFieldValue(res.text, TextRange(res.selectionStart, res.selectionEnd))
                                    dirty = true
                                }
                            )
                        }
                    }
                }

                // Floating Formatting & Undo/Redo Toolbar
                val liveUndoSnapshot = EditorUndoSnapshot(title, body, checklistItems)
                val canUndoNow = remember(undoVersion, title, body, checklistItems) {
                    undoManager.canUndoWithLive(liveUndoSnapshot)
                }
                val showFmtToolbar = remember(undoVersion, canUndoNow, noteType, isPreviewMode) {
                    !isPreviewMode && (noteType == NoteType.TEXT || canUndoNow || undoManager.canRedo)
                }
                if (showFmtToolbar) {
                    EditorFormattingToolbar(
                        canUndo = undoVersion >= 0 && canUndoNow,
                        canRedo = undoVersion >= 0 && undoManager.canRedo,
                        showMarkdownButtons = noteType == NoteType.TEXT,
                        onUndo = ::applyUndo,
                        onRedo = ::applyRedo,
                        onFormat = ::applyMarkdownFormat
                    )
                }

                Surface(
                    color = toolbarSurface,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        HorizontalDivider(color = noteColor.borderColor().copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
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
                                        tint = Color.White,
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

                            // Attach Image / Scan Document
                            IconButton(onClick = { showImageSourceSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = stringResource(R.string.attach_image),
                                    tint = TextSecondary
                                )
                            }

                            // Draw Sketch / Handwriting Pad
                            IconButton(onClick = { showSketchPad = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Brush,
                                    contentDescription = stringResource(R.string.sketch_add),
                                    tint = TextSecondary
                                )
                            }

                            // Record Voice Note
                            IconButton(
                                onClick = {
                                    if (isRecording) {
                                        val clip = recorder.stop()
                                        val markersJson = VoiceMarkerCodec.encode(recordingMarkers)
                                        isRecording = false
                                        recordingAmplitudes = emptyList()
                                        recordingMarkers = emptyList()
                                        if (clip != null) {
                                            viewModel.attachVoiceClip(noteId, clip.relativePath, clip.durationMs, markersJson)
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
            onTakePhoto = { launchCameraCapture(asDocumentScan = false) },
            onPickGallery = {
                galleryPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onScanDocument = { launchCameraCapture(asDocumentScan = true) },
            onDismiss = { showImageSourceSheet = false }
        )
    }

    pendingDocScanUri?.let { uri ->
        DocumentScanPreviewDialog(
            sourceUri = uri,
            onConfirm = { mode ->
                val tempFile = pendingDocScanTempFile
                pendingDocScanUri = null
                pendingDocScanTempFile = null
                scope.launch {
                    val ok = viewModel.attachImageFromUri(
                        noteId = noteId,
                        uri = uri,
                        scanAsDocument = true,
                        enhanceMode = mode
                    )
                    runCatching { tempFile?.delete() }
                    if (!ok) {
                        Toast.makeText(context, context.getString(R.string.image_attach_failed), Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = {
                runCatching { pendingDocScanTempFile?.delete() }
                pendingDocScanUri = null
                pendingDocScanTempFile = null
            }
        )
    }

    if (showSketchPad || annotatingAttachment != null) {
        val bgPath = annotatingAttachment?.localPath
        SketchPadDialog(
            backgroundImagePath = bgPath,
            onSaveBitmap = { bmp ->
                showSketchPad = false
                annotatingAttachment = null
                scope.launch {
                    val ok = viewModel.attachSketchBitmap(noteId, bmp)
                    bmp.recycle()
                    Toast.makeText(
                        context,
                        context.getString(if (ok) R.string.sketch_saved_toast else R.string.image_attach_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = {
                showSketchPad = false
                annotatingAttachment = null
            }
        )
    }

    viewingImage?.let { img ->
        FullScreenImageViewer(
            attachment = img,
            canDelete = !isTrashed,
            isExtracting = extractingAttachmentId == img.id,
            onExtractText = if (!isTrashed) {
                { runImageOcr(img) }
            } else {
                null
            },
            onAnnotate = if (!isTrashed) {
                { annotatingAttachment = img }
            } else {
                null
            },
            onDelete = { viewModel.deleteAttachment(img.id) },
            onDismiss = { viewingImage = null }
        )
    }

    if (showVersionHistorySheet) {
        val currentDiffText = remember(noteType, body, checklistItems) {
            if (noteType == NoteType.CHECKLIST) {
                ChecklistOrdering.reindexGrouped(checklistItems).joinToString("\n") { item ->
                    if (item.isChecked) "[x] ${item.text}" else "[ ] ${item.text}"
                }
            } else {
                body
            }
        }
        VersionHistorySheet(
            revisions = revisions,
            currentBodyPreview = currentDiffText,
            onRestore = { rev ->
                scope.launch {
                    val restored = viewModel.restoreRevision(noteId, rev.id)
                    if (restored != null) {
                        title = restored.note.title
                        bodyValue = TextFieldValue(restored.note.body, TextRange(restored.note.body.length))
                        noteType = restored.note.type
                        checklistItems = restored.orderedChecklistItems
                        updatedAtMs = restored.note.updatedAtMs
                        dirty = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.version_restored_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            },
            onDismiss = { showVersionHistorySheet = false }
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
    showSendToSahlTasks: Boolean = false,
    focusRequester: FocusRequester? = null,
    onToggleChecked: () -> Unit,
    onTextChange: (String) -> Unit,
    onEnterNext: () -> Unit,
    onToggleIndent: () -> Unit,
    onDragReorder: (Int) -> Unit,
    onSendItemToSahlTasks: () -> Unit,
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
    var accumulatedDragPx by remember(item.id) { mutableStateOf(0f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (item.indentLevel > 0) 24.dp else 0.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!readOnly && !item.isChecked && (canMoveUp || canMoveDown)) {
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = stringResource(R.string.checklist_drag_reorder),
                tint = TextMuted,
                modifier = Modifier
                    .size(20.dp)
                    .pointerInput(item.id, canMoveUp, canMoveDown) {
                        val stepPx = 42.dp.toPx()
                        detectVerticalDragGestures(
                            onDragStart = { accumulatedDragPx = 0f },
                            onDragEnd = { accumulatedDragPx = 0f },
                            onDragCancel = { accumulatedDragPx = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                accumulatedDragPx += dragAmount
                                if (accumulatedDragPx >= stepPx) {
                                    accumulatedDragPx -= stepPx
                                    onDragReorder(+1)
                                } else if (accumulatedDragPx <= -stepPx) {
                                    accumulatedDragPx += stepPx
                                    onDragReorder(-1)
                                }
                            }
                        )
                    }
            )
        }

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
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        BasicTextField(
            value = item.text,
            onValueChange = { if (!readOnly) onTextChange(it) },
            readOnly = readOnly,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = if (item.isChecked) TextMuted else TextPrimary,
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                textDirection = TextDirection.Content
            ),
            cursorBrush = SolidColor(GoldAccent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { if (!readOnly) onEnterNext() }),
            modifier = Modifier
                .weight(1f)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        )

        if (!readOnly && !item.isChecked) {
            IconButton(
                onClick = onToggleIndent,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = if (item.indentLevel > 0) {
                        Icons.Rounded.FormatIndentDecrease
                    } else {
                        Icons.Rounded.FormatIndentIncrease
                    },
                    contentDescription = stringResource(
                        if (item.indentLevel > 0) R.string.checklist_outdent else R.string.checklist_indent
                    ),
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (showSendToSahlTasks) {
                IconButton(
                    onClick = onSendItemToSahlTasks,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Send,
                        contentDescription = stringResource(R.string.send_item_to_sahl_tasks),
                        tint = MintConfirm,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        if (!readOnly) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.remove_item),
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
