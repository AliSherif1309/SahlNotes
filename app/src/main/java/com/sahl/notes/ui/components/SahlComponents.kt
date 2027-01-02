package com.sahl.notes.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.sahl.notes.R
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.SahlUnionApp
import com.sahl.notes.data.SahlUnionDiscovery
import com.sahl.notes.domain.ArabicSearchNormalizer
import com.sahl.notes.domain.ChecklistOrdering
import com.sahl.notes.domain.RichNoteParser
import com.sahl.notes.domain.TrashPolicy
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldChip
import com.sahl.notes.ui.theme.EmeraldSoft
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.GoldAccentDim
import com.sahl.notes.ui.theme.LocalSahlPalette
import com.sahl.notes.ui.theme.MintConfirm
import com.sahl.notes.ui.theme.PrimaryFill
import com.sahl.notes.ui.theme.PrimaryInk
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import com.sahl.notes.ui.theme.borderColor
import com.sahl.notes.ui.theme.surfaceColor
import com.sahl.notes.ui.theme.swatchColor

fun noteColorLabelRes(color: NoteColor): Int = when (color) {
    NoteColor.DEFAULT -> R.string.color_default
    NoteColor.GOLD -> R.string.color_gold
    NoteColor.MAROON -> R.string.color_maroon
    NoteColor.NAVY -> R.string.color_navy
    NoteColor.OLIVE -> R.string.color_olive
    NoteColor.PLUM -> R.string.color_plum
}

@Composable
fun sahlTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoldAccent,
    unfocusedBorderColor = EmeraldBorder,
    focusedLabelColor = GoldAccent,
    unfocusedLabelColor = TextSecondary,
    cursorColor = GoldAccent,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedContainerColor = EmeraldSurfaceElevated,
    unfocusedContainerColor = EmeraldSurfaceElevated
)

@Composable
fun SahlTopAppBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = EmeraldSurface,
        modifier = modifier.fillMaxWidth()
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
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = GoldAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (leadingIcon != null) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                actions()
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = EmeraldBorder
            )
        }
    }
}

@Composable
fun SahlPillToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSahlPalette.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) EmeraldAccent else palette.switchOff,
        label = "sahl_toggle_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) GoldAccent else Color.Transparent,
        label = "sahl_toggle_border"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        label = "sahl_toggle_offset"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    entry: NoteWithDetails,
    isGrid: Boolean,
    showTrashCountdown: Boolean = false,
    searchQuery: String = "",
    compact: Boolean = false,
    isSelected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onHashtagClick: (String) -> Unit = {},
    onToggleChecklistItem: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val note = entry.note
    val color = entry.color
    val highlightBg = GoldAccentDim
    val highlightFg = GoldAccent
    val borderColor = when {
        isSelected -> EmeraldAccent
        note.isLocked -> GoldAccent.copy(alpha = 0.65f)
        note.isPinned -> GoldAccent.copy(alpha = 0.55f)
        else -> color.borderColor()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = color.surfaceColor(),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp)
        ) {
            // Image thumbnail strip on card (hidden when locked)
            val images = if (note.isLocked) emptyList() else entry.imageAttachments
            if (images.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val shown = images.take(2)
                    shown.forEachIndexed { idx, img ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (isGrid) 78.dp else 96.dp)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            LocalImageThumbnail(
                                relativePath = img.localPath,
                                contentDescription = stringResource(R.string.image_attachment),
                                maxDimensionPx = 320,
                                modifier = Modifier.matchParentSize()
                            )
                            if (idx == shown.lastIndex && images.size > shown.size) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = EmeraldBackground.copy(alpha = 0.8f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "+${images.size - shown.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Title row + Selection / Lock / Pin indicators
            if (note.title.isNotBlank() || note.isPinned || note.isLocked || selectionMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (selectionMode) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) PrimaryFill else EmeraldSurfaceElevated)
                                .border(1.5.dp, if (isSelected) PrimaryFill else EmeraldBorder, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = PrimaryInk,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                    val displayTitle = note.title.ifBlank {
                        if (note.isLocked) stringResource(R.string.locked_note_title_fallback) else ""
                    }
                    if (displayTitle.isNotBlank()) {
                        val highlightedTitle = remember(displayTitle, searchQuery, highlightBg, highlightFg) {
                            buildHighlightedAnnotatedString(displayTitle, searchQuery, highlightBg, highlightFg)
                        }
                        Text(
                            text = highlightedTitle,
                            style = MaterialTheme.typography.titleMedium.copy(
                                textDirection = TextDirection.Content
                            ),
                            color = TextPrimary,
                            maxLines = if (compact) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (note.isLocked) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = stringResource(R.string.filter_locked),
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = stringResource(R.string.filter_pinned),
                            tint = GoldAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Locked placeholder OR Body / Checklist preview
            if (note.isLocked) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldBackground.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.38f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.locked_note_hidden_preview),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else if (note.type == NoteType.CHECKLIST) {
                val grouped = remember(entry.checklistItems) {
                    ChecklistOrdering.group(entry.checklistItems)
                }
                val progress = remember(entry.checklistItems) {
                    ChecklistOrdering.progress(entry.checklistItems)
                }
                val previewLimit = when {
                    compact -> 3
                    isGrid -> 5
                    else -> 4
                }
                val visibleActive = grouped.active.take(previewLimit)

                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)) {
                    if (progress.total > 0) {
                        ChecklistProgressBar(
                            progress = progress,
                            compact = true,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    visibleActive.forEach { item ->
                        val itemText = item.text.ifBlank { stringResource(R.string.checklist_item_placeholder) }
                        val highlightedItem = remember(itemText, searchQuery, highlightBg, highlightFg) {
                            buildHighlightedAnnotatedString(itemText, searchQuery, highlightBg, highlightFg)
                        }
                        val canToggleDirectly = !selectionMode && !note.isTrashed && onToggleChecklistItem != null
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = if (item.indentLevel > 0) 14.dp else 0.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .then(
                                    if (canToggleDirectly) {
                                        Modifier.clickable { onToggleChecklistItem?.invoke(item.id) }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (canToggleDirectly) EmeraldAccent else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = highlightedItem,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDirection = TextDirection.Content
                                ),
                                color = TextPrimary.copy(alpha = 0.92f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val hiddenActive = grouped.active.size - visibleActive.size
                    if (hiddenActive > 0) {
                        Text(
                            text = "+$hiddenActive…",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    if (grouped.completed.isNotEmpty()) {
                        if (visibleActive.isEmpty()) {
                            grouped.completed.take(2).forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckBox,
                                        contentDescription = null,
                                        tint = MintConfirm.copy(alpha = 0.78f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDirection = TextDirection.Content,
                                            textDecoration = TextDecoration.LineThrough
                                        ),
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.checklist_more_completed, grouped.completed.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MintConfirm.copy(alpha = 0.85f)
                        )
                    }
                }
            } else if (note.body.isNotBlank()) {
                val previewBody = remember(note.body, searchQuery) {
                    val stripped = RichNoteParser.stripMarkdownForPreview(note.body)
                    if (searchQuery.isNotBlank()) {
                        ArabicSearchNormalizer.buildContextSnippet(stripped, searchQuery)
                    } else {
                        stripped
                    }
                }
                val highlightedBody = remember(previewBody, searchQuery, highlightBg, highlightFg) {
                    buildHighlightedAnnotatedString(previewBody, searchQuery, highlightBg, highlightFg)
                }
                Text(
                    text = highlightedBody,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.Content
                    ),
                    color = TextSecondary,
                    maxLines = when {
                        compact -> 2
                        isGrid -> 6
                        else -> 4
                    },
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Inline voice note player on card (hidden when locked)
            val firstVoice = if (note.isLocked) null else entry.voiceAttachments.firstOrNull()
            if (firstVoice != null) {
                VoiceNotePlayerBar(
                    attachment = firstVoice,
                    compact = true,
                    readOnly = true
                )
            }

            // Clickable #hashtag pills (hidden when locked unless in title)
            val hashtags = remember(entry.note.id, entry.note.title, entry.note.body, entry.note.isLocked, entry.checklistItems) {
                RichNoteParser.extractUniqueHashtags(entry)
            }
            if (hashtags.isNotEmpty()) {
                val maxTags = if (isGrid) 2 else 4
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    hashtags.take(maxTags).forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = EmeraldBackground.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MintConfirm.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable { onHashtagClick(tag) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tag,
                                    contentDescription = null,
                                    tint = MintConfirm,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        textDirection = TextDirection.Content
                                    ),
                                    color = MintConfirm,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Reminder & Pinned-to-Shade indicator pills
            if (note.reminderAtMs != null || note.isPinnedToShade) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    note.reminderAtMs?.let { ts ->
                        val formatted = remember(ts) {
                            java.text.DateFormat.getDateTimeInstance(
                                java.text.DateFormat.SHORT,
                                java.text.DateFormat.SHORT
                            ).format(java.util.Date(ts))
                        }
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = EmeraldBackground.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Alarm,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = formatted,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (note.isPinnedToShade) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = EmeraldBackground.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MintConfirm.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MintConfirm,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.notif_badge_pinned),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintConfirm,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Label pills
            val activeLabels = entry.activeLabels
            if (activeLabels.isNotEmpty()) {
                val maxChips = if (isGrid) 2 else 4
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    activeLabels.take(maxChips).forEach { label ->
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = EmeraldBackground.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, color.borderColor())
                        ) {
                            Text(
                                text = label.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    textDirection = TextDirection.Content
                                ),
                                color = GoldAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    val remaining = activeLabels.size - maxChips
                    if (remaining > 0) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = EmeraldBackground.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = "+$remaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Trash countdown badge
            if (showTrashCountdown && note.isTrashed) {
                val days = TrashPolicy.daysRemaining(note, System.currentTimeMillis())
                val countdownText = when {
                    days <= 0 -> stringResource(R.string.trash_expiring_today)
                    days == 1 -> stringResource(R.string.trash_day_left)
                    else -> stringResource(R.string.trash_days_left, days)
                }
                Text(
                    text = countdownText,
                    style = MaterialTheme.typography.labelSmall,
                    color = DangerRed.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerSheet(
    selectedColor: NoteColor,
    onSelectColor: (NoteColor) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EmeraldSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.color_picker_title),
                style = MaterialTheme.typography.titleMedium,
                color = GoldAccent
            )
            val rows = NoteColor.entries.chunked(3)
            rows.forEach { rowColors ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowColors.forEach { noteColor ->
                        val isSelected = noteColor == selectedColor
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = noteColor.surfaceColor(),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) GoldAccent else noteColor.borderColor()
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectColor(noteColor)
                                    onDismiss()
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(noteColor.swatchColor())
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) GoldAccent else noteColor.borderColor(),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(noteColorLabelRes(noteColor)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) GoldAccent else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabelsPickerSheet(
    allLabels: List<LabelEntity>,
    assignedLabelIds: Set<String>,
    onToggleLabel: (labelId: String, attached: Boolean) -> Unit,
    onCreateLabel: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newLabelName by remember { mutableStateOf("") }

    fun submitNew() {
        val cleaned = newLabelName.trim()
        if (cleaned.isNotEmpty()) {
            onCreateLabel(cleaned)
            newLabelName = ""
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
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.labels_picker_title),
                style = MaterialTheme.typography.titleMedium,
                color = GoldAccent
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newLabelName,
                    onValueChange = { newLabelName = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.label_new_placeholder),
                            color = TextMuted
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.Content
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitNew() }),
                    colors = sahlTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (newLabelName.isNotBlank()) PrimaryFill else EmeraldChip,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = newLabelName.isNotBlank()) { submitNew() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.label_create),
                            tint = if (newLabelName.isNotBlank()) PrimaryInk else TextMuted
                        )
                    }
                }
            }

            if (allLabels.isEmpty()) {
                Text(
                    text = stringResource(R.string.labels_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    allLabels.forEach { label ->
                        val checked = label.id in assignedLabelIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleLabel(label.id, !checked) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleLabel(label.id, it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MintConfirm,
                                    uncheckedColor = TextSecondary,
                                    checkmarkColor = Color.White
                                )
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Label,
                                contentDescription = null,
                                tint = if (checked) GoldAccent else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = label.name,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDirection = TextDirection.Content
                                ),
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteQuickActionsSheet(
    entry: NoteWithDetails,
    showSendToSahlTasks: Boolean = false,
    onPinToggle: () -> Unit,
    onTogglePinToShade: () -> Unit,
    onToggleLock: () -> Unit = {},
    onPickColor: () -> Unit,
    onPickLabels: () -> Unit,
    onArchiveToggle: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDuplicate: () -> Unit = {},
    onExportPdf: () -> Unit = {},
    onExportMarkdown: () -> Unit = {},
    onSendToSahlTasks: () -> Unit = {},
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val note = entry.note

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = EmeraldSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = note.title.ifBlank { stringResource(R.string.untitled_note) },
                style = MaterialTheme.typography.titleMedium.copy(
                    textDirection = TextDirection.Content
                ),
                color = GoldAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
            HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(4.dp))

            if (note.isTrashed) {
                SheetActionRow(
                    icon = Icons.Rounded.RestoreFromTrash,
                    label = stringResource(R.string.restore),
                    tint = MintConfirm,
                    onClick = {
                        onDismiss()
                        onRestore()
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.DeleteForever,
                    label = stringResource(R.string.delete_forever),
                    tint = DangerRed,
                    onClick = {
                        onDismiss()
                        onDeleteForever()
                    }
                )
            } else {
                SheetActionRow(
                    icon = Icons.Rounded.PushPin,
                    label = stringResource(if (note.isPinned) R.string.unpin else R.string.pin),
                    tint = if (note.isPinned) GoldAccent else TextPrimary,
                    onClick = {
                        onDismiss()
                        onPinToggle()
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.NotificationsActive,
                    label = stringResource(
                        if (note.isPinnedToShade) R.string.unpin_from_shade else R.string.pin_to_shade
                    ),
                    tint = if (note.isPinnedToShade) MintConfirm else TextPrimary,
                    onClick = {
                        onDismiss()
                        onTogglePinToShade()
                    }
                )
                SheetActionRow(
                    icon = if (note.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    label = stringResource(if (note.isLocked) R.string.unlock_note else R.string.lock_note),
                    tint = if (note.isLocked) GoldAccent else TextPrimary,
                    onClick = {
                        onDismiss()
                        onToggleLock()
                    }
                )
                SheetActionRow(
                    icon = Icons.Rounded.Palette,
                    label = stringResource(R.string.color),
                    onClick = {
                        onDismiss()
                        onPickColor()
                    }
                )
                SheetActionRow(
                    icon = Icons.AutoMirrored.Rounded.Label,
                    label = stringResource(R.string.labels),
                    onClick = {
                        onDismiss()
                        onPickLabels()
                    }
                )
                if (!note.isLocked) {
                    SheetActionRow(
                        icon = Icons.Rounded.ContentCopy,
                        label = stringResource(R.string.copy),
                        onClick = {
                            onDismiss()
                            onCopy()
                        }
                    )
                    SheetActionRow(
                        icon = Icons.Rounded.FileCopy,
                        label = stringResource(R.string.duplicate_note),
                        onClick = {
                            onDismiss()
                            onDuplicate()
                        }
                    )
                    SheetActionRow(
                        icon = Icons.Rounded.Share,
                        label = stringResource(R.string.share),
                        onClick = {
                            onDismiss()
                            onShare()
                        }
                    )
                    SheetActionRow(
                        icon = Icons.Rounded.PictureAsPdf,
                        label = stringResource(R.string.export_pdf),
                        onClick = {
                            onDismiss()
                            onExportPdf()
                        }
                    )
                    SheetActionRow(
                        icon = Icons.Rounded.Description,
                        label = stringResource(R.string.export_markdown),
                        onClick = {
                            onDismiss()
                            onExportMarkdown()
                        }
                    )
                    if (showSendToSahlTasks) {
                        SheetActionRow(
                            icon = Icons.Rounded.Send,
                            label = stringResource(R.string.send_to_sahl_tasks),
                            tint = MintConfirm,
                            onClick = {
                                onDismiss()
                                onSendToSahlTasks()
                            }
                        )
                    }
                }
                SheetActionRow(
                    icon = if (note.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    label = stringResource(if (note.isArchived) R.string.unarchive else R.string.archive),
                    onClick = {
                        onDismiss()
                        onArchiveToggle()
                    }
                )
                HorizontalDivider(
                    color = EmeraldBorder.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                SheetActionRow(
                    icon = Icons.Rounded.Delete,
                    label = stringResource(R.string.delete),
                    tint = DangerRed,
                    onClick = {
                        onDismiss()
                        onTrash()
                    }
                )
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}

@Composable
fun SahlConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EmeraldSurfaceElevated,
        titleContentColor = if (destructive) DangerRed else GoldAccent,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) DangerRed else PrimaryFill,
                    contentColor = if (destructive) Color.White else PrimaryInk
                )
            ) {
                Text(confirmLabel)
            }
        }
    )
}

@Composable
fun SahlUnionStrip(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val apps = remember(context) { SahlUnionDiscovery.discover(context) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EmeraldSurface,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.sahl_union_title),
                style = MaterialTheme.typography.titleSmall,
                color = GoldAccent
            )
            if (apps.isEmpty()) {
                Text(
                    text = stringResource(R.string.sahl_union_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    apps.forEach { app ->
                        SahlUnionAppTile(
                            app = app,
                            onClick = { SahlUnionDiscovery.launch(context, app.packageName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SahlUnionAppTile(
    app: SahlUnionApp,
    onClick: () -> Unit
) {
    val bitmap = remember(app.packageName, app.icon) {
        app.icon?.let { drawable ->
            runCatching { drawable.toBitmap(width = 144, height = 144).asImageBitmap() }.getOrNull()
        }
    }

    Column(
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (app.isBadgeGlyph || bitmap == null) EmeraldChip else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    colorFilter = if (app.isBadgeGlyph) ColorFilter.tint(TextPrimary) else null,
                    modifier = if (app.isBadgeGlyph) Modifier.size(28.dp) else Modifier.size(48.dp)
                )
            } else {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldAccent
                )
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

fun formatNoteForSharing(entry: NoteWithDetails): String = buildString {
    if (entry.note.title.isNotBlank()) {
        append(entry.note.title.trim())
    }
    val content = if (entry.note.type == NoteType.CHECKLIST) {
        val grouped = ChecklistOrdering.group(entry.checklistItems)
        (grouped.active + grouped.completed)
            .filter { it.text.isNotBlank() }
            .joinToString("\n") { item ->
                if (item.isChecked) "[x] ${item.text}" else "[ ] ${item.text}"
            }
    } else {
        entry.note.body.trim()
    }
    if (content.isNotBlank()) {
        if (isNotEmpty()) append("\n\n")
        append(content)
    }
}

fun copyNoteToClipboard(context: Context, text: String) {
    if (text.isBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), text))
    Toast.makeText(context, context.getString(R.string.copied_toast), Toast.LENGTH_SHORT).show()
}

fun shareNoteText(context: Context, title: String, text: String) {
    if (text.isBlank()) return
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        if (title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
    }
}

fun openExternalUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, context.getString(R.string.cannot_open_link), Toast.LENGTH_SHORT).show()
    }
}
