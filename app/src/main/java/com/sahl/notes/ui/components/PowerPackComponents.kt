package com.sahl.notes.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sahl.notes.R
import com.sahl.notes.data.CustomTemplateEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteRevisionEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.domain.ChecklistProgress
import com.sahl.notes.domain.InlineSpan
import com.sahl.notes.domain.MarkdownBlock
import com.sahl.notes.domain.NoteRevisionHelper
import com.sahl.notes.domain.NoteTemplates
import com.sahl.notes.domain.RichNoteParser
import com.sahl.notes.domain.TemplateId
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldChip
import com.sahl.notes.ui.theme.EmeraldSoft
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.MintConfirm
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import com.sahl.notes.ui.theme.borderColor
import com.sahl.notes.ui.theme.surfaceColor
import java.text.DateFormat
import java.util.Date

/**
 * Slim Sahl Gold checklist progress bar (`X/Y`) used on Home cards and inside the Editor.
 */
@Composable
fun ChecklistProgressBar(
    progress: ChecklistProgress,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (progress.total <= 0) return
    val isAllDone = progress.completed >= progress.total
    val barColor = if (isAllDone) MintConfirm else GoldAccent
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LinearProgressIndicator(
            progress = { progress.fraction },
            color = barColor,
            trackColor = EmeraldBackground.copy(alpha = 0.65f),
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .weight(1f)
                .height(if (compact) 4.dp else 5.dp)
                .clip(RoundedCornerShape(99.dp))
        )
        Text(
            text = stringResource(R.string.checklist_progress_fmt, progress.completed, progress.total),
            style = MaterialTheme.typography.labelSmall,
            color = barColor
        )
    }
}

/**
 * Editor checklist header with slim Gold progress bar, 1-tap Uncheck All for reusable checklists,
 * and optional Send to SahlTasks button when com.sahl.tasks is installed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChecklistSmartHeader(
    progress: ChecklistProgress,
    readOnly: Boolean,
    showSendToSahlTasks: Boolean,
    onUncheckAll: () -> Unit,
    onSendToSahlTasks: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (progress.total <= 0 && !showSendToSahlTasks) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (progress.total > 0) {
            ChecklistProgressBar(progress = progress, compact = false)
        }
        val showUncheck = !readOnly && progress.completed > 0
        if (showUncheck || showSendToSahlTasks) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showUncheck) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldBackground.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onUncheckAll)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = stringResource(R.string.checklist_uncheck_all),
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent
                            )
                        }
                    }
                }
                if (showSendToSahlTasks) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldBackground.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MintConfirm.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onSendToSahlTasks)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Send,
                                contentDescription = null,
                                tint = MintConfirm,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.send_to_sahl_tasks),
                                style = MaterialTheme.typography.labelMedium,
                                color = MintConfirm
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Starter Templates bottom sheet (Meeting Notes, Travel Packing, Daily Gratitude & Adhkar, Work Log).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesPickerSheet(
    customTemplates: List<CustomTemplateEntity> = emptyList(),
    onOpenDailyNote: (() -> Unit)? = null,
    onSelectTemplate: (TemplateId) -> Unit,
    onSelectCustomTemplate: (String) -> Unit = {},
    onDeleteCustomTemplate: (String) -> Unit = {},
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
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.templates_sheet_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldAccent
                    )
                    Text(
                        text = stringResource(R.string.templates_sheet_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = TextSecondary
                    )
                }
            }

            if (onOpenDailyNote != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NoteColor.GOLD.surfaceColor(),
                    border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onOpenDailyNote()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Today,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.daily_note_action),
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldAccent
                            )
                            Text(
                                text = stringResource(R.string.daily_note_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (customTemplates.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.templates_custom_section),
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldAccent
                )
                customTemplates.forEach { tpl ->
                    val tplColor = NoteColor.fromKey(tpl.colorKey)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tplColor.surfaceColor(),
                        border = BorderStroke(1.dp, tplColor.borderColor()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onDismiss()
                                onSelectCustomTemplate(tpl.id)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = EmeraldSoft,
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.NoteAdd,
                                        contentDescription = null,
                                        tint = GoldAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = if (tpl.type == NoteType.CHECKLIST) {
                                    val count = NoteRevisionHelper.decodeChecklistItems("", tpl.checklistJson).size
                                    stringResource(R.string.version_snapshot_checklist_count, count)
                                } else {
                                    RichNoteParser.stripMarkdownForPreview(tpl.body).lines().firstOrNull().orEmpty()
                                }
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onDeleteCustomTemplate(tpl.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.template_delete),
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.templates_builtin_section),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }

            NoteTemplates.all.forEach { spec ->
                val icon: ImageVector = when (spec.id) {
                    TemplateId.BME_BREAKDOWN_PM -> Icons.Rounded.Build
                    TemplateId.MEETING_NOTES -> Icons.Rounded.Groups
                    TemplateId.TRAVEL_PACKING -> Icons.Rounded.Luggage
                    TemplateId.DAILY_GRATITUDE_ADHKAR -> Icons.Rounded.AutoAwesome
                    TemplateId.EQUIPMENT_WORK_LOG -> Icons.Rounded.Build
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = spec.color.surfaceColor(),
                    border = BorderStroke(1.dp, spec.color.borderColor()),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onDismiss()
                            onSelectTemplate(spec.id)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(spec.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(spec.subtitleRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (spec.type == NoteType.CHECKLIST) {
                                Icons.AutoMirrored.Rounded.ListAlt
                            } else {
                                Icons.AutoMirrored.Rounded.Assignment
                            },
                            contentDescription = null,
                            tint = MintConfirm,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean bottom sheet showing up to 10 local version snapshots with expandable preview & 1-tap Restore.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VersionHistorySheet(
    revisions: List<NoteRevisionEntity>,
    currentBodyPreview: String = "",
    onRestore: (NoteRevisionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandedRevisionId by remember(revisions) { mutableStateOf(revisions.firstOrNull()?.id) }
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = GoldAccent
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.version_history),
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldAccent
                        )
                        Text(
                            text = stringResource(R.string.version_history_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = TextSecondary
                    )
                }
            }

            if (revisions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.version_history_empty),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.version_history_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    revisions.forEach { rev ->
                        val isExpanded = expandedRevisionId == rev.id
                        val timeStr = remember(rev.createdAtMs) { formatter.format(Date(rev.createdAtMs)) }
                        val shortPreview = remember(rev.id, rev.body, rev.checklistJson) {
                            NoteRevisionHelper.formatRevisionPreview(rev, maxLines = 2)
                        }
                        val fullPreview = remember(rev.id, rev.body, rev.checklistJson) {
                            NoteRevisionHelper.formatRevisionPreview(rev, maxLines = 18)
                        }
                        val revDiffText = remember(rev.id, rev.body, rev.checklistJson) {
                            if (rev.type == NoteType.CHECKLIST) {
                                NoteRevisionHelper.decodeChecklistItems(rev.noteId, rev.checklistJson)
                                    .joinToString("\n") { item ->
                                        if (item.isChecked) "[x] ${item.text}" else "[ ] ${item.text}"
                                    }
                            } else {
                                rev.body
                            }
                        }
                        val diffSummary = remember(rev.id, revDiffText, currentBodyPreview) {
                            if (currentBodyPreview.isBlank()) null
                            else NoteRevisionHelper.computeDiff(revDiffText, currentBodyPreview, maxPreviewLines = 10)
                        }
                        val itemCount = remember(rev.id, rev.checklistJson) {
                            if (rev.type == NoteType.CHECKLIST) {
                                NoteRevisionHelper.decodeChecklistItems(rev.noteId, rev.checklistJson).size
                            } else {
                                0
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldSurfaceElevated,
                            border = BorderStroke(
                                width = if (isExpanded) 1.5.dp else 1.dp,
                                color = if (isExpanded) GoldAccent.copy(alpha = 0.7f) else EmeraldBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    expandedRevisionId = if (isExpanded) null else rev.id
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = timeStr,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldAccent
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (diffSummary != null && (diffSummary.addedCount > 0 || diffSummary.removedCount > 0)) {
                                            Text(
                                                text = stringResource(
                                                    R.string.version_diff_summary_fmt,
                                                    diffSummary.addedCount,
                                                    diffSummary.removedCount
                                                ),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                                color = MintConfirm
                                            )
                                        }
                                        if (rev.type == NoteType.CHECKLIST) {
                                            Text(
                                                text = stringResource(R.string.version_snapshot_checklist_count, itemCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MintConfirm
                                            )
                                        }
                                    }
                                }

                                if (rev.title.isNotBlank()) {
                                    Text(
                                        text = rev.title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        color = TextPrimary,
                                        maxLines = if (isExpanded) 3 else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val shownBody = if (isExpanded) fullPreview else shortPreview
                                if (shownBody.isNotBlank()) {
                                    Text(
                                        text = shownBody,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDirection = TextDirection.Content
                                        ),
                                        color = TextSecondary,
                                        maxLines = if (isExpanded) 18 else 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column {
                                        if (diffSummary != null && diffSummary.lines.isNotEmpty() &&
                                            (diffSummary.addedCount > 0 || diffSummary.removedCount > 0)
                                        ) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = EmeraldBackground.copy(alpha = 0.7f),
                                                border = BorderStroke(1.dp, EmeraldBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.version_diff_header),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                    diffSummary.lines.forEach { dLine ->
                                                        val prefix = when (dLine.kind) {
                                                            NoteRevisionHelper.DiffLineKind.ADDED -> "+ "
                                                            NoteRevisionHelper.DiffLineKind.REMOVED -> "− "
                                                            NoteRevisionHelper.DiffLineKind.CONTEXT -> "  "
                                                        }
                                                        val color = when (dLine.kind) {
                                                            NoteRevisionHelper.DiffLineKind.ADDED -> MintConfirm
                                                            NoteRevisionHelper.DiffLineKind.REMOVED -> DangerRed
                                                            NoteRevisionHelper.DiffLineKind.CONTEXT -> TextSecondary
                                                        }
                                                        Text(
                                                            text = "$prefix${dLine.text}",
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontFamily = FontFamily.Monospace,
                                                                textDirection = TextDirection.Content
                                                            ),
                                                            color = color,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.5f))
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                onDismiss()
                                                onRestore(rev)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldAccent,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Restore,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.version_restore))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val TAG_URL = "url"
private const val TAG_HASHTAG = "hashtag"
private const val TAG_WIKI = "wiki"

/**
 * Lightweight distraction-free Markdown preview renderer supporting headings, bullets,
 * numbered lists, inline bold/italic/code/strikethrough, clickable URLs, #hashtags, and [[Note Links]].
 */
@Suppress("DEPRECATION")
@Composable
fun MarkdownPreviewView(
    body: String,
    showSendToSahlTasks: Boolean = false,
    onOpenUrl: (String) -> Unit,
    onClickHashtag: (String) -> Unit,
    onClickWikiLink: (String) -> Unit,
    onToggleTaskLine: ((Int) -> Unit)? = null,
    onSendTaskLineToSahlTasks: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val copiedMsg = stringResource(R.string.code_copied_toast)
    val blocks = remember(body) { RichNoteParser.parseBlocks(body) }
    if (blocks.isEmpty()) {
        Text(
            text = stringResource(R.string.body_placeholder),
            style = MaterialTheme.typography.bodyLarge,
            color = TextMuted,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    }
                    RichInlineText(
                        text = block.text,
                        baseColor = GoldAccent,
                        textStyle = style,
                        onOpenUrl = onOpenUrl,
                        onClickHashtag = onClickHashtag,
                        onClickWikiLink = onClickWikiLink
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(GoldAccent)
                        )
                        RichInlineText(
                            text = block.text,
                            baseColor = TextPrimary.copy(alpha = 0.94f),
                            textStyle = MaterialTheme.typography.bodyLarge,
                            onOpenUrl = onOpenUrl,
                            onClickHashtag = onClickHashtag,
                            onClickWikiLink = onClickWikiLink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = block.number,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = GoldAccent
                        )
                        RichInlineText(
                            text = block.text,
                            baseColor = TextPrimary.copy(alpha = 0.94f),
                            textStyle = MaterialTheme.typography.bodyLarge,
                            onOpenUrl = onOpenUrl,
                            onClickHashtag = onClickHashtag,
                            onClickWikiLink = onClickWikiLink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.TaskItem -> {
                    val canToggle = onToggleTaskLine != null && block.lineIndex >= 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canToggle) {
                                if (block.lineIndex >= 0) onToggleTaskLine?.invoke(block.lineIndex)
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (block.checked) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (block.checked) MintConfirm else TextSecondary,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(19.dp)
                        )
                        RichInlineText(
                            text = block.text,
                            baseColor = if (block.checked) TextMuted else TextPrimary.copy(alpha = 0.94f),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            onOpenUrl = onOpenUrl,
                            onClickHashtag = onClickHashtag,
                            onClickWikiLink = onClickWikiLink,
                            modifier = Modifier.weight(1f)
                        )
                        if (showSendToSahlTasks && !block.checked) {
                            IconButton(
                                onClick = { onSendTaskLineToSahlTasks(block.text) },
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
                }

                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSurfaceElevated,
                        border = BorderStroke(1.dp, EmeraldBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(EmeraldBackground.copy(alpha = 0.55f))
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = block.language.ifBlank { stringResource(R.string.code_block_label) },
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = GoldAccent
                                )
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("code", block.code))
                                        Toast.makeText(context, copiedMsg, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.copy_code),
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.6f))
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    textDirection = TextDirection.Ltr
                                ),
                                color = MintConfirm,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            )
                        }
                    }
                }

                MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = GoldAccent.copy(alpha = 0.45f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                is MarkdownBlock.Table -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSurfaceElevated,
                        border = BorderStroke(1.dp, EmeraldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.background(GoldAccent.copy(alpha = 0.14f))
                            ) {
                                block.headers.forEach { header ->
                                    Text(
                                        text = header,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            textDirection = TextDirection.Content
                                        ),
                                        color = GoldAccent,
                                        modifier = Modifier
                                            .widthIn(min = 96.dp, max = 220.dp)
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = GoldAccent.copy(alpha = 0.35f))
                            block.rows.forEachIndexed { rIdx, rowCells ->
                                val rowBg = if (rIdx % 2 == 1) {
                                    EmeraldBackground.copy(alpha = 0.3f)
                                } else {
                                    Color.Transparent
                                }
                                Row(modifier = Modifier.background(rowBg)) {
                                    rowCells.forEach { cell ->
                                        Text(
                                            text = cell,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                textDirection = TextDirection.Content
                                            ),
                                            color = TextPrimary,
                                            modifier = Modifier
                                                .widthIn(min = 96.dp, max = 220.dp)
                                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                                if (rIdx < block.rows.lastIndex) {
                                    HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                is MarkdownBlock.Quote -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = EmeraldSoft.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.38f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .heightIn(min = 20.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(GoldAccent)
                            )
                            RichInlineText(
                                text = block.text,
                                baseColor = TextSecondary,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                                onOpenUrl = onOpenUrl,
                                onClickHashtag = onClickHashtag,
                                onClickWikiLink = onClickWikiLink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is MarkdownBlock.Paragraph -> {
                    RichInlineText(
                        text = block.text,
                        baseColor = TextPrimary.copy(alpha = 0.94f),
                        textStyle = MaterialTheme.typography.bodyLarge,
                        onOpenUrl = onOpenUrl,
                        onClickHashtag = onClickHashtag,
                        onClickWikiLink = onClickWikiLink
                    )
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun RichInlineText(
    text: String,
    baseColor: Color,
    textStyle: androidx.compose.ui.text.TextStyle,
    onOpenUrl: (String) -> Unit,
    onClickHashtag: (String) -> Unit,
    onClickWikiLink: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val boldColor = TextPrimary
    val mutedColor = TextMuted
    val mintColor = MintConfirm
    val chipColor = EmeraldChip
    val goldColor = GoldAccent
    val annotated = remember(text, boldColor, mutedColor, mintColor, chipColor, goldColor) {
        buildRichAnnotatedString(text, boldColor, mutedColor, mintColor, chipColor, goldColor)
    }
    ClickableText(
        text = annotated,
        style = textStyle.copy(
            color = baseColor,
            textDirection = TextDirection.Content
        ),
        modifier = modifier.fillMaxWidth(),
        onClick = { offset ->
            annotated.getStringAnnotations(tag = TAG_WIKI, start = offset, end = offset)
                .firstOrNull()?.let { onClickWikiLink(it.item); return@ClickableText }
            annotated.getStringAnnotations(tag = TAG_HASHTAG, start = offset, end = offset)
                .firstOrNull()?.let { onClickHashtag(it.item); return@ClickableText }
            annotated.getStringAnnotations(tag = TAG_URL, start = offset, end = offset)
                .firstOrNull()?.let { onOpenUrl(it.item); return@ClickableText }
        }
    )
}

private fun buildRichAnnotatedString(
    raw: String,
    boldColor: Color,
    mutedColor: Color,
    mintColor: Color,
    chipColor: Color,
    goldColor: Color
): AnnotatedString = buildAnnotatedString {
    RichNoteParser.parseInline(raw).forEach { span ->
        when (span) {
            is InlineSpan.Plain -> append(span.text)
            is InlineSpan.Bold -> {
                val start = length
                append(span.text)
                addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor), start, length)
            }
            is InlineSpan.Italic -> {
                val start = length
                append(span.text)
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }
            is InlineSpan.Strike -> {
                val start = length
                append(span.text)
                addStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = mutedColor), start, length)
            }
            is InlineSpan.Code -> {
                val start = length
                append(" ${span.text} ")
                addStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        color = mintColor,
                        background = chipColor
                    ),
                    start,
                    length
                )
            }
            is InlineSpan.Hashtag -> {
                val start = length
                append(span.displayText)
                addStyle(
                    SpanStyle(
                        color = goldColor,
                        fontWeight = FontWeight.SemiBold
                    ),
                    start,
                    length
                )
                addStringAnnotation(TAG_HASHTAG, span.tag, start, length)
            }
            is InlineSpan.WikiLink -> {
                val start = length
                append(span.targetTitle)
                addStyle(
                    SpanStyle(
                        color = mintColor,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline
                    ),
                    start,
                    length
                )
                addStringAnnotation(TAG_WIKI, span.targetTitle, start, length)
            }
            is InlineSpan.WebLink -> {
                val start = length
                append(span.displayText)
                addStyle(
                    SpanStyle(
                        color = mintColor,
                        textDecoration = TextDecoration.Underline
                    ),
                    start,
                    length
                )
                addStringAnnotation(TAG_URL, span.url, start, length)
            }
        }
    }
}

/**
 * Collapsible automatic Backlinks ("Linked from (N)") footer inside NoteEditorScreen.
 */
@Composable
fun BacklinksFooterCard(
    backlinks: List<NoteWithDetails>,
    onOpenNote: (NoteWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    if (backlinks.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldSurfaceElevated,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = MintConfirm,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.backlinks_header_fmt, backlinks.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.6f))
                    backlinks.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSurface,
                            border = BorderStroke(1.dp, EmeraldBorder.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onOpenNote(entry) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = entry.note.title.ifBlank { stringResource(R.string.untitled_note) },
                                    style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content),
                                    color = GoldAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val preview = remember(entry.note.body) {
                                    RichNoteParser.stripMarkdownForPreview(entry.note.body)
                                }
                                if (preview.isNotBlank()) {
                                    Text(
                                        text = preview,
                                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content),
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
