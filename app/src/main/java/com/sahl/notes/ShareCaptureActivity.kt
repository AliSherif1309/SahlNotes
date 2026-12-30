package com.sahl.notes

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.AttachmentKind
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteAttachmentEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteType
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.ShareIntentParser
import com.sahl.notes.domain.SharedNotePayload
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.notifications.SahlNotif
import com.sahl.notes.ui.components.sahlTextFieldColors
import androidx.compose.ui.graphics.Color
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldChip
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.SahlNotesTheme
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import com.sahl.notes.ui.theme.swatchColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Sleek transparent Sahl bottom-sheet activity triggered by Android ACTION_SEND
 * (text/plain and image MIME types) to save directly into SahlNotes in 1 tap.
 */
class ShareCaptureActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppPrefs.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )

        val payload = ShareIntentParser.extract(intent)
        if (payload == null) {
            finishSilently()
            return
        }

        val repository = (application as SahlNotesApp).repository

        setContent {
            SahlNotesTheme(themeMode = AppPrefs.getThemeMode(this)) {
                val labels by repository.observeLabels().collectAsStateWithLifecycle(initialValue = emptyList())
                val scope = rememberCoroutineScope()

                ShareCaptureSheet(
                    payload = payload,
                    availableLabels = labels,
                    onDismiss = { finishSilently() },
                    onSave = { title, body, noteType, color, selectedLabelIds, openAfterSave ->
                        scope.launch {
                            val savedNoteId = withContext(Dispatchers.IO) {
                                val storedImage = payload.imageUri?.let { uri ->
                                    MediaStorage.compressImageToWebP(this@ShareCaptureActivity, uri)
                                }
                                val attachments = storedImage?.let { media ->
                                    listOf(
                                        NoteAttachmentEntity(
                                            noteId = "",
                                            kind = AttachmentKind.IMAGE,
                                            localPath = media.relativePath,
                                            mimeType = media.mimeType
                                        )
                                    )
                                }.orEmpty()

                                val checklistItems = if (noteType == NoteType.CHECKLIST) {
                                    ChecklistOrdering.bodyToChecklistItems("", body)
                                } else {
                                    emptyList()
                                }
                                val created = repository.createNote(
                                    type = noteType,
                                    initialTitle = title.trim(),
                                    initialBody = if (noteType == NoteType.TEXT) body.trim() else "",
                                    initialColor = color,
                                    initialLabelIds = selectedLabelIds,
                                    initialChecklistItems = checklistItems,
                                    initialAttachments = attachments
                                )
                                created.id
                            }

                            Toast.makeText(
                                this@ShareCaptureActivity,
                                getString(R.string.shared_note_created),
                                Toast.LENGTH_SHORT
                            ).show()

                            if (openAfterSave) {
                                startActivity(
                                    Intent(this@ShareCaptureActivity, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                        putExtra(SahlNotif.EXTRA_OPEN_NOTE_ID, savedNoteId)
                                    }
                                )
                            }
                            finishSilently()
                        }
                    }
                )
            }
        }
    }

    private fun finishSilently() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ShareCaptureSheet(
    payload: SharedNotePayload,
    availableLabels: List<LabelEntity>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        body: String,
        type: NoteType,
        color: NoteColor,
        labelIds: Set<String>,
        openAfterSave: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(payload.title) }
    var body by remember { mutableStateOf(payload.body) }
    var noteType by remember { mutableStateOf(NoteType.TEXT) }
    var selectedColor by remember { mutableStateOf(NoteColor.DEFAULT) }
    var selectedLabelIds by remember { mutableStateOf(setOf<String>()) }
    var isSaving by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(payload.imageUri) {
        val uri: Uri = payload.imageUri ?: return@LaunchedEffect
        previewBitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    android.graphics.BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EmeraldSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.share_save_to_notes),
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldAccent
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = TextSecondary
                    )
                }
            }

            // Shared image preview
            previewBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = stringResource(R.string.image_attachment),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, EmeraldBorder, RoundedCornerShape(14.dp))
                )
            }

            // Quick type toggle (Note / Checklist)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = noteType == NoteType.TEXT,
                    onClick = { noteType = NoteType.TEXT },
                    leadingIcon = {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(stringResource(R.string.new_note)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = EmeraldChip,
                        labelColor = TextSecondary,
                        selectedContainerColor = EmeraldAccent,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    )
                )
                FilterChip(
                    selected = noteType == NoteType.CHECKLIST,
                    onClick = { noteType = NoteType.CHECKLIST },
                    leadingIcon = {
                        Icon(Icons.Rounded.CheckBox, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(stringResource(R.string.new_checklist)) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = EmeraldChip,
                        labelColor = TextSecondary,
                        selectedContainerColor = EmeraldAccent,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    )
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text(stringResource(R.string.title_placeholder), color = TextMuted) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                colors = sahlTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                placeholder = { Text(stringResource(R.string.body_placeholder), color = TextMuted) },
                minLines = 2,
                maxLines = 5,
                textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                colors = sahlTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // 6-color quick selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NoteColor.entries.forEach { color ->
                    val selected = color == selectedColor
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(color.swatchColor())
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) GoldAccent else EmeraldBorder,
                                shape = CircleShape
                            )
                            .clickable { selectedColor = color },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Optional labels row
            if (availableLabels.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableLabels.forEach { label ->
                        val selected = label.id in selectedLabelIds
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedLabelIds = if (selected) {
                                    selectedLabelIds - label.id
                                } else {
                                    selectedLabelIds + label.id
                                }
                            },
                            label = {
                                Text(
                                    text = label.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDirection = TextDirection.Content
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EmeraldChip,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (!isSaving) {
                            isSaving = true
                            onSave(title, body, noteType, selectedColor, selectedLabelIds, true)
                        }
                    },
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, GoldAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.share_save_and_open), color = GoldAccent)
                }

                Button(
                    onClick = {
                        if (!isSaving) {
                            isSaving = true
                            onSave(title, body, noteType, selectedColor, selectedLabelIds, false)
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}
