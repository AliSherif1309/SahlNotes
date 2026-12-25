package com.sahl.notes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sahl.notes.R
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.SahlTasksHandoff
import com.sahl.notes.domain.TemplateId
import com.sahl.notes.ui.components.ColorPickerSheet
import com.sahl.notes.ui.components.LabelsPickerSheet
import com.sahl.notes.ui.components.NoteCard
import com.sahl.notes.ui.components.NoteQuickActionsSheet
import com.sahl.notes.ui.components.SahlConfirmDialog
import com.sahl.notes.ui.components.SahlTopAppBar
import com.sahl.notes.ui.components.TemplatesPickerSheet
import com.sahl.notes.ui.components.copyNoteToClipboard
import com.sahl.notes.ui.components.formatNoteForSharing
import com.sahl.notes.ui.components.shareNoteText
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldSoft
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.GoldWhisper
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenDrawer: () -> Unit,
    onReturnToNotes: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleGridView: () -> Unit,
    onSelectFilter: (NotesFilter) -> Unit,
    onSelectHashtag: (String) -> Unit,
    onOpenNote: (NoteWithDetails) -> Unit,
    onCreateNote: (NoteType) -> Unit,
    onCreateFromTemplate: (TemplateId) -> Unit,
    onTogglePin: (String) -> Unit,
    onTogglePinToShade: (String, Boolean) -> Unit,
    onToggleLock: (NoteWithDetails) -> Unit,
    onSetColor: (String, NoteColor) -> Unit,
    onToggleNoteLabel: (String, String, Boolean) -> Unit,
    onCreateLabelForNote: (String, String) -> Unit,
    onToggleArchive: (NoteWithDetails) -> Unit,
    onExportPdf: (NoteWithDetails) -> Unit,
    onSendToSahlTasks: (NoteWithDetails) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreNote: (String) -> Unit,
    onDeleteForever: (String) -> Unit,
    onEmptyTrash: () -> Unit
) {
    val context = LocalContext.current
    val sahlTasksInstalled = remember(context) { SahlTasksHandoff.isInstalled(context) }
    var actionTarget by remember { mutableStateOf<NoteWithDetails?>(null) }
    var colorTarget by remember { mutableStateOf<NoteWithDetails?>(null) }
    var labelsTarget by remember { mutableStateOf<NoteWithDetails?>(null) }
    var deleteForeverTarget by remember { mutableStateOf<NoteWithDetails?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }

    // System Back inside Archive, Trash, active search, or sub-filter cleanly returns to Home
    BackHandler(
        enabled = state.destination != NavDestination.NOTES ||
            state.searchQuery.isNotEmpty() ||
            state.filter != NotesFilter.All
    ) {
        when {
            state.searchQuery.isNotEmpty() -> onSearchChange("")
            state.destination != NavDestination.NOTES -> onReturnToNotes()
            state.filter != NotesFilter.All -> onSelectFilter(NotesFilter.All)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldBackground)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (state.destination == NavDestination.NOTES) {
                // Top Search Bar + Grid/List Toggle
                TopSearchHeader(
                    query = state.searchQuery,
                    isGridView = state.isGridView,
                    onOpenDrawer = onOpenDrawer,
                    onSearchChange = onSearchChange,
                    onToggleGridView = onToggleGridView
                )

                // Horizontal Filter Chips
                FilterChipStrip(
                    state = state,
                    onSelectFilter = onSelectFilter
                )
            } else {
                // Dedicated always-visible TopAppBar with 48dp RTL-aware Back button for Archive & Trash
                val isTrash = state.destination == NavDestination.TRASH
                SahlTopAppBar(
                    title = stringResource(if (isTrash) R.string.nav_trash else R.string.nav_archive),
                    leadingIcon = if (isTrash) Icons.Rounded.DeleteOutline else Icons.Rounded.Archive,
                    onBack = onReturnToNotes,
                    actions = {
                        if (isTrash && state.allDisplayedNotes.isNotEmpty()) {
                            IconButton(
                                onClick = { showEmptyTrashConfirm = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.empty_trash_action),
                                    tint = DangerRed
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleGridView,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (state.isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                contentDescription = stringResource(
                                    if (state.isGridView) R.string.toggle_list else R.string.toggle_grid
                                ),
                                tint = TextSecondary
                            )
                        }
                    }
                )

                // Compact search input for filtering Archive / Trash
                CompactSearchRow(
                    placeholder = stringResource(R.string.search_placeholder),
                    query = state.searchQuery,
                    onSearchChange = onSearchChange
                )

                if (isTrash) {
                    TrashBanner(
                        hasNotes = state.allDisplayedNotes.isNotEmpty(),
                        onEmptyTrashClick = { showEmptyTrashConfirm = true }
                    )
                }
            }

            // Notes Masonry Grid / List
            val columns = if (state.isGridView) 2 else 1
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(columns),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = 8.dp,
                    bottom = if (state.destination == NavDestination.NOTES) 104.dp else 28.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp
            ) {
                if (state.allDisplayedNotes.isEmpty()) {
                    item(key = "empty_state", span = StaggeredGridItemSpan.FullLine) {
                        HomeEmptyState(state = state)
                    }
                } else {
                    if (state.pinnedNotes.isNotEmpty()) {
                        item(key = "header_pinned", span = StaggeredGridItemSpan.FullLine) {
                            SectionHeaderRow(
                                label = stringResource(R.string.section_pinned),
                                isPinnedHeader = true
                            )
                        }
                        items(
                            items = state.pinnedNotes,
                            key = { it.note.id }
                        ) { entry ->
                            NoteCard(
                                entry = entry,
                                isGrid = state.isGridView,
                                showTrashCountdown = false,
                                onClick = { onOpenNote(entry) },
                                onLongClick = { actionTarget = entry },
                                onHashtagClick = onSelectHashtag
                            )
                        }
                        if (state.otherNotes.isNotEmpty()) {
                            item(key = "header_others", span = StaggeredGridItemSpan.FullLine) {
                                SectionHeaderRow(
                                    label = stringResource(R.string.section_others),
                                    isPinnedHeader = false
                                )
                            }
                        }
                    }

                    items(
                        items = state.otherNotes,
                        key = { it.note.id }
                    ) { entry ->
                        NoteCard(
                            entry = entry,
                            isGrid = state.isGridView,
                            showTrashCountdown = state.destination == NavDestination.TRASH,
                            onClick = { onOpenNote(entry) },
                            onLongClick = { actionTarget = entry },
                            onHashtagClick = onSelectHashtag
                        )
                    }
                }
            }
        }

        // Dual Quick-Create Floating Bar (Notes destination)
        if (state.destination == NavDestination.NOTES) {
            DualCreateBar(
                onNewNote = { onCreateNote(NoteType.TEXT) },
                onNewChecklist = { onCreateNote(NoteType.CHECKLIST) },
                onOpenTemplates = { showTemplatesSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }
    }

    if (showTemplatesSheet) {
        TemplatesPickerSheet(
            onSelectTemplate = onCreateFromTemplate,
            onDismiss = { showTemplatesSheet = false }
        )
    }

    // Long-press quick action sheet
    actionTarget?.let { target ->
        NoteQuickActionsSheet(
            entry = target,
            showSendToSahlTasks = sahlTasksInstalled,
            onPinToggle = { onTogglePin(target.note.id) },
            onTogglePinToShade = {
                onTogglePinToShade(target.note.id, !target.note.isPinnedToShade)
            },
            onToggleLock = { onToggleLock(target) },
            onPickColor = { colorTarget = target },
            onPickLabels = { labelsTarget = target },
            onArchiveToggle = { onToggleArchive(target) },
            onCopy = { copyNoteToClipboard(context, formatNoteForSharing(target)) },
            onShare = { shareNoteText(context, target.note.title, formatNoteForSharing(target)) },
            onExportPdf = { onExportPdf(target) },
            onSendToSahlTasks = { onSendToSahlTasks(target) },
            onTrash = { onMoveToTrash(target.note.id) },
            onRestore = { onRestoreNote(target.note.id) },
            onDeleteForever = { deleteForeverTarget = target },
            onDismiss = { actionTarget = null }
        )
    }

    colorTarget?.let { target ->
        ColorPickerSheet(
            selectedColor = target.color,
            onSelectColor = { onSetColor(target.note.id, it) },
            onDismiss = { colorTarget = null }
        )
    }

    labelsTarget?.let { target ->
        val freshNote = state.allDisplayedNotes.firstOrNull { it.note.id == target.note.id } ?: target
        LabelsPickerSheet(
            allLabels = state.labels,
            assignedLabelIds = freshNote.activeLabels.mapTo(HashSet()) { it.id },
            onToggleLabel = { labelId, attached ->
                onToggleNoteLabel(freshNote.note.id, labelId, attached)
            },
            onCreateLabel = { name ->
                onCreateLabelForNote(freshNote.note.id, name)
            },
            onDismiss = { labelsTarget = null }
        )
    }

    deleteForeverTarget?.let { target ->
        SahlConfirmDialog(
            title = stringResource(R.string.delete_forever_confirm_title),
            body = stringResource(R.string.delete_forever_confirm_body),
            confirmLabel = stringResource(R.string.delete_forever),
            destructive = true,
            onConfirm = { onDeleteForever(target.note.id) },
            onDismiss = { deleteForeverTarget = null }
        )
    }

    if (showEmptyTrashConfirm) {
        SahlConfirmDialog(
            title = stringResource(R.string.empty_trash_confirm_title),
            body = stringResource(R.string.empty_trash_confirm_body),
            confirmLabel = stringResource(R.string.empty_trash_action),
            destructive = true,
            onConfirm = onEmptyTrash,
            onDismiss = { showEmptyTrashConfirm = false }
        )
    }
}

@Composable
private fun TopSearchHeader(
    query: String,
    isGridView: Boolean,
    onOpenDrawer: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleGridView: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = EmeraldSurface,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                WindowInsets.statusBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .height(52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenDrawer,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = stringResource(R.string.menu_open),
                    tint = GoldAccent
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = TextPrimary,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(GoldAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchChange("") },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleGridView,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isGridView) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                    contentDescription = stringResource(
                        if (isGridView) R.string.toggle_list else R.string.toggle_grid
                    ),
                    tint = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun CompactSearchRow(
    placeholder: String,
    query: String,
    onSearchChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldSurfaceElevated,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .height(44.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onSearchChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = TextPrimary,
                        textDirection = TextDirection.Content
                    ),
                    cursorBrush = SolidColor(GoldAccent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchChange("") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipStrip(
    state: HomeUiState,
    onSelectFilter: (NotesFilter) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val activeHashtag = state.filter as? NotesFilter.Hashtag
        if (activeHashtag != null) {
            item(key = "chip_active_hashtag") {
                SahlFilterChip(
                    selected = true,
                    label = "#${activeHashtag.tag}",
                    leadingIcon = Icons.Rounded.Tag,
                    onClick = { onSelectFilter(NotesFilter.All) }
                )
            }
        }
        item(key = "chip_all") {
            SahlFilterChip(
                selected = state.filter == NotesFilter.All,
                label = stringResource(R.string.filter_all),
                onClick = { onSelectFilter(NotesFilter.All) }
            )
        }
        item(key = "chip_pinned") {
            SahlFilterChip(
                selected = state.filter == NotesFilter.Pinned,
                label = stringResource(R.string.filter_pinned),
                leadingIcon = Icons.Rounded.PushPin,
                onClick = { onSelectFilter(NotesFilter.Pinned) }
            )
        }
        item(key = "chip_checklists") {
            SahlFilterChip(
                selected = state.filter == NotesFilter.Checklists,
                label = stringResource(R.string.filter_checklists),
                leadingIcon = Icons.Rounded.CheckBox,
                onClick = { onSelectFilter(NotesFilter.Checklists) }
            )
        }
        item(key = "chip_voice") {
            SahlFilterChip(
                selected = state.filter == NotesFilter.Voice,
                label = stringResource(R.string.filter_voice),
                leadingIcon = Icons.Rounded.Mic,
                onClick = { onSelectFilter(NotesFilter.Voice) }
            )
        }
        item(key = "chip_images") {
            SahlFilterChip(
                selected = state.filter == NotesFilter.Images,
                label = stringResource(R.string.filter_images),
                leadingIcon = Icons.Rounded.Image,
                onClick = { onSelectFilter(NotesFilter.Images) }
            )
        }
        item(key = "chip_reminders") {
            SahlFilterChip(
                selected = state.filter == NotesFilter.Reminders,
                label = stringResource(R.string.filter_reminders),
                leadingIcon = Icons.Rounded.Alarm,
                onClick = { onSelectFilter(NotesFilter.Reminders) }
            )
        }
        item(key = "chip_locked") {
            SahlFilterChip(
                selected = state.filter == NotesFilter.Locked,
                label = stringResource(R.string.filter_locked),
                leadingIcon = Icons.Rounded.Lock,
                onClick = { onSelectFilter(NotesFilter.Locked) }
            )
        }
        items(items = state.labels, key = { "chip_${it.id}" }) { label ->
            val selected = (state.filter as? NotesFilter.Label)?.labelId == label.id
            SahlFilterChip(
                selected = selected,
                label = label.name,
                leadingIcon = Icons.AutoMirrored.Rounded.Label,
                onClick = { onSelectFilter(NotesFilter.Label(label.id)) }
            )
        }
    }
}

@Composable
private fun SahlFilterChip(
    selected: Boolean,
    label: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = if (leadingIcon != null) {
            {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
        } else {
            null
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    textDirection = TextDirection.Content
                )
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = EmeraldSurface,
            labelColor = TextSecondary,
            iconColor = TextSecondary,
            selectedContainerColor = EmeraldSoft,
            selectedLabelColor = GoldAccent,
            selectedLeadingIconColor = GoldAccent
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = EmeraldBorder,
            selectedBorderColor = EmeraldAccent
        )
    )
}

@Composable
private fun SectionHeaderRow(
    label: String,
    isPinnedHeader: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isPinnedHeader) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = GoldAccent,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isPinnedHeader) GoldAccent else TextMuted
        )
    }
}

@Composable
private fun TrashBanner(
    hasNotes: Boolean,
    onEmptyTrashClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldSurface,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = DangerRed,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.trash_notice),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.weight(1f)
            )
            if (hasNotes) {
                TextButton(onClick = onEmptyTrashClick) {
                    Text(
                        text = stringResource(R.string.empty_trash_action),
                        style = MaterialTheme.typography.labelMedium,
                        color = DangerRed
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeEmptyState(state: HomeUiState) {
    val isSearch = state.searchQuery.isNotBlank()
    val icon = when {
        isSearch -> Icons.Rounded.Search
        state.destination == NavDestination.ARCHIVE -> Icons.Rounded.Archive
        state.destination == NavDestination.TRASH -> Icons.Rounded.DeleteOutline
        state.filter == NotesFilter.Pinned -> Icons.Rounded.PushPin
        state.filter == NotesFilter.Checklists -> Icons.Rounded.CheckBox
        state.filter == NotesFilter.Voice -> Icons.Rounded.Mic
        state.filter == NotesFilter.Images -> Icons.Rounded.Image
        state.filter == NotesFilter.Reminders -> Icons.Rounded.Alarm
        state.filter == NotesFilter.Locked -> Icons.Rounded.Lock
        state.filter is NotesFilter.Hashtag -> Icons.Rounded.Tag
        state.filter is NotesFilter.Label -> Icons.AutoMirrored.Rounded.Label
        else -> Icons.Rounded.EditNote
    }

    val isMainNotesEmpty = state.destination == NavDestination.NOTES &&
        state.filter == NotesFilter.All &&
        !isSearch &&
        state.totalActiveNoteCount == 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = EmeraldSoft,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
            modifier = Modifier.size(68.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        if (isMainNotesEmpty) {
            if (state.gentleRemembranceEnabled) {
                Text(
                    text = stringResource(R.string.gentle_remembrance_line),
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldWhisper,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = stringResource(R.string.empty_notes_neutral),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = stringResource(R.string.empty_notes_hint),
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        } else {
            val title = when {
                isSearch -> stringResource(R.string.empty_search)
                state.destination == NavDestination.ARCHIVE -> stringResource(R.string.empty_archive)
                state.destination == NavDestination.TRASH -> stringResource(R.string.empty_trash)
                state.filter == NotesFilter.Pinned -> stringResource(R.string.empty_pinned)
                state.filter == NotesFilter.Checklists -> stringResource(R.string.empty_checklists)
                state.filter == NotesFilter.Voice -> stringResource(R.string.empty_voice)
                state.filter == NotesFilter.Images -> stringResource(R.string.empty_images)
                state.filter == NotesFilter.Reminders -> stringResource(R.string.empty_reminders)
                state.filter == NotesFilter.Locked -> stringResource(R.string.empty_locked)
                state.filter is NotesFilter.Hashtag -> stringResource(R.string.empty_hashtag, state.filter.tag)
                else -> stringResource(R.string.empty_label)
            }
            val subtitle = when {
                isSearch -> stringResource(R.string.empty_search_hint)
                state.destination == NavDestination.ARCHIVE -> stringResource(R.string.empty_archive_hint)
                state.destination == NavDestination.TRASH -> stringResource(R.string.empty_trash_hint)
                else -> null
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun DualCreateBar(
    onNewNote: () -> Unit,
    onNewChecklist: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = EmeraldSurfaceElevated,
        border = BorderStroke(1.dp, EmeraldBorder),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Primary Sahl Gold pill: New Note
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GoldAccent,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .combinedClickable(
                        onClick = onNewNote,
                        onLongClick = onOpenTemplates
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = EmeraldBackground,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = stringResource(R.string.new_note),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = EmeraldBackground,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Secondary emerald pill: New Checklist
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = EmeraldSoft,
                border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.7f)),
                modifier = Modifier
                    .weight(1.12f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onNewChecklist)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckBox,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.new_checklist),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Fixed-size 48dp icon-only Template button with tooltip & matching height
            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = {
                    PlainTooltip(
                        containerColor = EmeraldSurfaceElevated,
                        contentColor = TextPrimary
                    ) {
                        Text(stringResource(R.string.templates_sheet_title))
                    }
                },
                state = rememberTooltipState()
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EmeraldSoft,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenTemplates)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PostAdd,
                            contentDescription = stringResource(R.string.templates_sheet_title),
                            tint = GoldAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}
