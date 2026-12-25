package com.sahl.notes.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sahl.notes.R
import com.sahl.notes.data.NoteAttachmentEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.ReminderRepeat
import com.sahl.notes.media.VoicePlayerController
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.MintConfirm
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import java.text.DateFormat
import java.util.Date

@Composable
fun ActiveReminderChipRow(
    reminderAtMs: Long,
    repeat: ReminderRepeat,
    readOnly: Boolean,
    onOpenReminderPicker: () -> Unit,
    onClearReminder: () -> Unit
) {
    val formatted = remember(reminderAtMs) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(reminderAtMs))
    }
    val repeatSuffix = if (repeat != ReminderRepeat.NONE) {
        " · ${stringResource(repeatLabelRes(repeat))}"
    } else {
        ""
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = EmeraldBackground.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !readOnly, onClick = onOpenReminderPicker)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$formatted$repeatSuffix",
                style = MaterialTheme.typography.labelMedium,
                color = GoldAccent
            )
            if (!readOnly) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.reminder_remove),
                    tint = TextSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClearReminder)
                )
            }
        }
    }
}

@Composable
fun ImageThumbnailStrip(
    images: List<NoteAttachmentEntity>,
    noteColor: NoteColor,
    readOnly: Boolean,
    extractingAttachmentId: String? = null,
    onOpenImage: (NoteAttachmentEntity) -> Unit,
    onExtractText: ((NoteAttachmentEntity) -> Unit)? = null,
    onAnnotateImage: ((NoteAttachmentEntity) -> Unit)? = null,
    onDeleteImage: (NoteAttachmentEntity) -> Unit
) {
    if (images.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        images.forEach { img ->
            val isExtracting = extractingAttachmentId == img.id
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenImage(img) }
            ) {
                LocalImageThumbnail(
                    relativePath = img.localPath,
                    contentDescription = stringResource(R.string.image_attachment),
                    maxDimensionPx = 420,
                    modifier = Modifier.matchParentSize()
                )
                if (!readOnly) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(EmeraldBackground.copy(alpha = 0.85f))
                            .clickable { onDeleteImage(img) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.delete_attachment),
                            tint = TextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (onAnnotateImage != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(EmeraldBackground.copy(alpha = 0.85f))
                                .clickable { onAnnotateImage(img) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Brush,
                                contentDescription = stringResource(R.string.sketch_annotate_photo),
                                tint = GoldAccent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    if (onExtractText != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldBackground.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = extractingAttachmentId == null) { onExtractText(img) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isExtracting) {
                                    CircularProgressIndicator(
                                        color = GoldAccent,
                                        strokeWidth = 1.6.dp,
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.DocumentScanner,
                                        contentDescription = stringResource(R.string.ocr_extract_text),
                                        tint = GoldAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.ocr_extract_text),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiveRecordingBar(
    elapsedMs: Long,
    amplitudes: List<Float> = emptyList(),
    markerCount: Int = 0,
    onAddMarker: (() -> Unit)? = null,
    onCancel: () -> Unit,
    onStopAndSave: () -> Unit
) {
    val barColor = DangerRed
    val goldColor = GoldAccent
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldSurface,
        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(DangerRed.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.voice_recording_live),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = buildString {
                            append(VoicePlayerController.formatDuration(elapsedMs))
                            if (markerCount > 0) {
                                append(" · ")
                                append(markerCount)
                                append(' ')
                                append(stringResource(R.string.voice_markers_label))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldAccent
                    )
                }
                if (onAddMarker != null) {
                    IconButton(onClick = onAddMarker, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = stringResource(R.string.voice_add_marker),
                            tint = GoldAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cancel),
                        tint = TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MintConfirm,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onStopAndSave)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.voice_stop_save),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.voice_stop_save),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }

            // Live animated amplitude waveform
            if (amplitudes.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                ) {
                    val bars = amplitudes.takeLast(36)
                    val gap = 3.dp.toPx()
                    val count = 36
                    val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
                    val offsetIdx = (count - bars.size).coerceAtLeast(0)
                    bars.forEachIndexed { i, amp ->
                        val h = (size.height * amp.coerceIn(0.12f, 1f)).coerceAtLeast(3.dp.toPx())
                        val x = (offsetIdx + i) * (barW + gap)
                        val y = (size.height - h) / 2f
                        drawRoundRect(
                            color = if (amp > 0.65f) goldColor else barColor.copy(alpha = 0.85f),
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceAttachmentsColumn(
    voices: List<NoteAttachmentEntity>,
    readOnly: Boolean,
    onTranscribe: (NoteAttachmentEntity) -> Unit,
    onUpdateMarkers: ((NoteAttachmentEntity, String) -> Unit)? = null,
    onDelete: (NoteAttachmentEntity) -> Unit
) {
    if (voices.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        voices.forEach { clip ->
            VoiceNotePlayerBar(
                attachment = clip,
                compact = false,
                readOnly = readOnly,
                onTranscribe = { onTranscribe(clip) },
                onUpdateMarkers = onUpdateMarkers?.let { cb -> { json -> cb(clip, json) } },
                onDelete = { onDelete(clip) }
            )
        }
    }
}
