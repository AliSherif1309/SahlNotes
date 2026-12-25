package com.sahl.notes.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.MergeType
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sahl.notes.R
import com.sahl.notes.data.CardDensity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteSortOrder
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.SyncConflictEntity
import com.sahl.notes.domain.ArabicSearchNormalizer
import com.sahl.notes.domain.NoteRevisionHelper
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldSoft
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.GoldAccentDim
import com.sahl.notes.ui.theme.GoldButtonFill
import com.sahl.notes.ui.theme.GoldButtonInk
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import com.sahl.notes.ui.theme.swatchColor
import java.text.DateFormat
import java.util.Date

fun buildHighlightedAnnotatedString(
    text: String,
    query: String,
    highlightBg: Color,
    highlightFg: Color
): AnnotatedString {
    if (query.isBlank() || text.isEmpty()) return AnnotatedString(text)
    val ranges = ArabicSearchNormalizer.findHighlightRanges(text, query)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
            val start = range.first.coerceIn(0, text.length)
            val end = (range.last + 1).coerceIn(start, text.length)
            if (end > start) {
                addStyle(
                    SpanStyle(
                        background = highlightBg,
                        color = highlightFg,
                        fontWeight = FontWeight.Bold
                    ),
                    start = start,
                    end = end
                )
            }
        }
    }
}

/**
 * Contextual top bar for Multi-Select Batch Mode (Pin, Color, Label, Merge, Archive, Delete).
 */
@Composable
fun BatchActionTopBar(
    selectedCount: Int,
    canMerge: Boolean,
    showSingleMore: Boolean,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onPin: () -> Unit,
    onColor: () -> Unit,
    onLabel: () -> Unit,
    onMerge: () -> Unit,
    onArchive: () -> Unit,
    onTrash: () -> Unit,
    onMoreSingle: () -> Unit
) {
    Surface(
        color = EmeraldSurface,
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
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClearSelection, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = GoldAccent
                    )
                }
                Text(
                    text = stringResource(R.string.batch_selected_fmt, selectedCount),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onSelectAll, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = stringResource(R.string.batch_select_all),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onPin, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = stringResource(R.string.pin),
                        tint = GoldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onColor, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = stringResource(R.string.color),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onLabel, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Label,
                        contentDescription = stringResource(R.string.labels),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (canMerge) {
                    IconButton(onClick = onMerge, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MergeType,
                            contentDescription = stringResource(R.string.batch_merge),
                            tint = EmeraldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = onArchive, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Archive,
                        contentDescription = stringResource(R.string.archive),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onTrash, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.delete),
                        tint = DangerRed,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (showSingleMore) {
                    IconButton(onClick = onMoreSingle, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.more_options),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = EmeraldBorder)
        }
    }
}

/**
 * Optional 1-line Inline Quick-Capture Bar on Home for sub-2-second thought or link capture.
 */
@Composable
fun InlineQuickCaptureBar(
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draft by remember { mutableStateOf("") }

    fun submit() {
        val cleaned = draft.trim()
        if (cleaned.isEmpty()) return
        onSubmit(cleaned)
        draft = ""
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = EmeraldSurface,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (draft.isEmpty()) {
                    Text(
                        text = stringResource(R.string.quick_capture_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = TextPrimary,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(GoldAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Surface(
                shape = CircleShape,
                color = if (draft.isNotBlank()) GoldButtonFill else EmeraldSoft,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(enabled = draft.isNotBlank(), onClick = ::submit)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.quick_capture_save),
                        tint = if (draft.isNotBlank()) GoldButtonInk else TextMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

/**
 * Bottom sheet for Sort Order, Card Density (Comfortable / Compact), and Color Filter.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SortAndViewSheet(
    currentSort: NoteSortOrder,
    currentDensity: CardDensity,
    selectedColorFilter: NoteColor?,
    onSelectSort: (NoteSortOrder) -> Unit,
    onSelectDensity: (CardDensity) -> Unit,
    onSelectColorFilter: (NoteColor?) -> Unit,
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.sort_and_view_title),
                style = MaterialTheme.typography.titleLarge,
                color = GoldAccent
            )

            // Sort order
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.sort_order_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf(
                        NoteSortOrder.EDITED_DESC to R.string.sort_edited,
                        NoteSortOrder.CREATED_DESC to R.string.sort_created,
                        NoteSortOrder.TITLE_ASC to R.string.sort_title,
                        NoteSortOrder.REMINDER_ASC to R.string.sort_reminder
                    )
                    options.forEach { (order, labelRes) ->
                        val selected = currentSort == order
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSort(order) },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EmeraldSurfaceElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldSoft,
                                selectedLabelColor = GoldAccent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = EmeraldBorder,
                                selectedBorderColor = EmeraldAccent
                            )
                        )
                    }
                }
            }

            // Card density
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.card_density_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        CardDensity.COMFORTABLE to R.string.density_comfortable,
                        CardDensity.COMPACT to R.string.density_compact
                    ).forEach { (density, labelRes) ->
                        val selected = currentDensity == density
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectDensity(density) },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EmeraldSurfaceElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldSoft,
                                selectedLabelColor = GoldAccent
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = EmeraldBorder,
                                selectedBorderColor = EmeraldAccent
                            )
                        )
                    }
                }
            }

            // Color filter
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.filter_color_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    if (selectedColorFilter != null) {
                        TextButton(onClick = { onSelectColorFilter(null) }) {
                            Text(
                                text = stringResource(R.string.filter_clear_all),
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NoteColor.entries.forEach { color ->
                        val selected = selectedColorFilter == color
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color.swatchColor())
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) GoldButtonFill else EmeraldBorder,
                                    shape = CircleShape
                                )
                                .clickable { onSelectColorFilter(color) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(noteColorLabelRes(color)),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Prominent banner shown on Home & Settings whenever offline sync conflicts need user review.
 */
@Composable
fun SyncConflictsBanner(
    count: Int,
    onReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (count <= 0) return
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GoldAccentDim,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onReview)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.sync_conflicts_banner_fmt, count),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.sync_conflicts_review),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = GoldAccent
            )
        }
    }
}

/**
 * Side-by-side Conflict Resolution picker (Keep Local / Keep Remote / Keep Both as Copy).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConflictResolutionSheet(
    conflicts: List<SyncConflictEntity>,
    onKeepLocal: (String) -> Unit,
    onKeepRemote: (String) -> Unit,
    onKeepBoth: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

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
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.sync_conflicts_title),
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

            conflicts.forEach { conflict ->
                val localPreview = remember(conflict.id) {
                    if (conflict.localType == NoteType.CHECKLIST) {
                        NoteRevisionHelper.decodeChecklistItems(conflict.noteId, conflict.localChecklistJson)
                            .take(4).joinToString("\n") { (if (it.isChecked) "[x] " else "[ ] ") + it.text }
                    } else {
                        conflict.localBody.take(180)
                    }
                }
                val remotePreview = remember(conflict.id) {
                    if (conflict.remoteType == NoteType.CHECKLIST) {
                        NoteRevisionHelper.decodeChecklistItems(conflict.noteId, conflict.remoteChecklistJson)
                            .take(4).joinToString("\n") { (if (it.isChecked) "[x] " else "[ ] ") + it.text }
                    } else {
                        conflict.remoteBody.take(180)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldSurfaceElevated,
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Local column
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldSurface,
                                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.sync_conflict_local),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent
                                    )
                                    Text(
                                        text = dateFormat.format(Date(conflict.localUpdatedAtMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    if (conflict.localTitle.isNotBlank()) {
                                        Text(
                                            text = conflict.localTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = localPreview.ifBlank { "—" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Remote column
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = EmeraldSurface,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.sync_conflict_remote),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent
                                    )
                                    Text(
                                        text = dateFormat.format(Date(conflict.remoteUpdatedAtMs)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                    if (conflict.remoteTitle.isNotBlank()) {
                                        Text(
                                            text = conflict.remoteTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = remotePreview.ifBlank { "—" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 5,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onKeepLocal(conflict.id) },
                                border = BorderStroke(1.dp, EmeraldAccent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(R.string.sync_conflict_keep_local),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { onKeepRemote(conflict.id) },
                                border = BorderStroke(1.dp, GoldAccent),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(R.string.sync_conflict_keep_remote),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Button(
                            onClick = { onKeepBoth(conflict.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldButtonFill,
                                contentColor = GoldButtonInk
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.sync_conflict_keep_both),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
