package com.sahl.notes.ui

import android.widget.Toast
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import com.sahl.notes.data.CardDensity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteSortOrder
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.SahlTasksHandoff
import com.sahl.notes.domain.TemplateId
import com.sahl.notes.ui.components.BatchActionTopBar
import com.sahl.notes.ui.components.ColorPickerSheet
import com.sahl.notes.ui.components.ConflictResolutionSheet
import com.sahl.notes.ui.components.InlineQuickCaptureBar
import com.sahl.notes.ui.components.LabelsPickerSheet
import com.sahl.notes.ui.components.NoteCard
import com.sahl.notes.ui.components.NoteQuickActionsSheet
import com.sahl.notes.ui.components.SahlConfirmDialog
import com.sahl.notes.ui.components.SahlTopAppBar
import com.sahl.notes.ui.components.SortAndViewSheet
import com.sahl.notes.ui.components.SyncConflictsBanner
import com.sahl.notes.ui.components.TemplatesPickerSheet
import com.sahl.notes.ui.components.copyNoteToClipboard
import com.sahl.notes.ui.components.formatNoteForSharing
import com.sahl.notes.ui.components.noteColorLabelRes
import com.sahl.notes.ui.components.shareNoteText
import androidx.compose.ui.graphics.Color
import com.sahl.notes.ui.theme.DangerRed
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldSoft
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.GoldWhisper
import com.sahl.notes.ui.theme.PrimaryFill
import com.sahl.notes.ui.theme.PrimaryInk
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import com.sahl.notes.ui.theme.swatchColor

@Composable
fun HomeScreen(
    state: HomeUiState,
    onOpenDrawer: () -> Unit,
    onReturnToNotes: () -> Unit,
    onSearchChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit = {},
    onRemoveRecentSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onOpenDailyNote: () -> Unit = {},
    onToggleGridView: () -> Unit,
    onSelectSortOrder: (NoteSortOrder) -> Unit,
    onSelectCardDensity: (CardDensity) -> Unit,
    onToggleSmartFilter: (SmartFilterKind) -> Unit,
    onSetColorFilter: (NoteColor?) -> Unit,
    onToggleLabelFilter: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    onSelectHashtag: (String) -> Unit,
    onOpenNote: (NoteWithDetails) -> Unit,
    onCreateNote: (NoteType) -> Unit,
    onQuickCaptureInline: (String) -> Unit,
    onCreateFromTemplate: (TemplateId) -> Unit,
    onCreateFromCustomTemplate: (String) -> Unit,
    onDeleteCustomTemplate: (String) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onTogglePin: (String) -> Unit,
    onTogglePinToShade: (String, Boolean) -> Unit,
    onToggleLock: (NoteWithDetails) -> Unit,
    onSetColor: (String, NoteColor) -> Unit,
    onToggleNoteLabel: (String, String, Boolean) -> Unit,
    onCreateLabelForNote: (String, String) -> Unit,
    onToggleArchive: (NoteWithDetails) -> Unit,
    onDuplicateNote: (NoteWithDetails) -> Unit = {},
    onExportMarkdown: (NoteWithDetails) -> Unit = {},
    onExportPdf: (NoteWithDetails) -> Unit,
    onSendToSahlTasks: (NoteWithDetails) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreNote: (String) -> Unit,
    onDeleteForever: (String) -> Unit,
    onEmptyTrash: () -> Unit,
    onBatchPin: (Set<String>, Boolean) -> Unit,
    onBatchColor: (Set<String>, NoteColor) -> Unit,
    onBatchAddLabel: (Set<String>, String) -> Unit,
    onBatchArchive: (Set<String>, Boolean) -> Unit,
    onBatchTrash: (Set<String>) -> Unit,
    onMergeNotes: (List<String>) -> Unit,
    onResolveConflictKeepLocal: (String) -> Unit,
    onResolveConflictKeepRemote: (String) -> Unit,
    onResolveConflictKeepBoth: (String) -> Unit
) {
    val context = LocalContext.current
    val sahlTasksInstalled = remember(context) { SahlTasksHandoff.isInstalled(context) }
    var actionTarget by remember { mutableStateOf<NoteWithDetails?>(null) }
    var colorTarget by remember { mutableStateOf<NoteWithDetails?>(null) }
    var labelsTarget by remember { mutableStateOf<NoteWithDetails?>(null) }
    var deleteForeverTarget by remember { mutableStateOf<NoteWithDetails?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showConflictsSheet by remember { mutableStateOf(false) }
    var searchFocused by remember { mutableStateOf(false) }

    // Multi-Select Batch Mode state
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchColorPicker by remember { mutableStateOf(false) }
    var showBatchLabelPicker by remember { mutableStateOf(false) }

    val selectionMode = selectedIds.isNotEmpty()
    val visibleIdSet = remember(state.allDisplayedNotes) { state.allDisplayedNotes.mapTo(HashSet()) { it.note.id } }
    val activeSelectedIds = remember(selectedIds, visibleIdSet) { selectedIds.filterTo(LinkedHashSet()) { it in visibleIdSet } }
    val selectedEntries = remember(activeSelectedIds, state.allDisplayedNotes) {
        state.allDisplayedNotes.filter { it.note.id in activeSelectedIds }
    }

    // System Back: exit selection mode -> clear search -> return from Archive/Trash -> clear filters
    BackHandler(
        enabled = selectionMode ||
            state.destination != NavDestination.NOTES ||
            state.searchQuery.isNotEmpty() ||
            !state.filterState.isEmpty
    ) {
        when {
            selectionMode -> selectedIds = emptySet()
            state.searchQuery.isNotEmpty() -> onSearchChange("")
            state.destination != NavDestination.NOTES -> onReturnToNotes()
            !state.filterState.isEmpty -> onClearAllFilters()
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
            if (selectionMode && state.destination != NavDestination.TRASH) {
                val allPinned = selectedEntries.isNotEmpty() && selectedEntries.all { it.note.isPinned }
                val canMerge = selectedEntries.size >= 2 && selectedEntries.none { it.note.isLocked }
                BatchActionTopBar(
                    selectedCount = activeSelectedIds.size,
                    canMerge = canMerge,
                    showSingleMore = selectedEntries.size == 1,
                    onClearSelection = { selectedIds = emptySet() },
                    onSelectAll = {
                        selectedIds = if (activeSelectedIds.size == visibleIdSet.size) {
                            emptySet()
                        } else {
                            visibleIdSet
                        }
                    },
                    onPin = {
                        onBatchPin(activeSelectedIds, !allPinned)
                        selectedIds = emptySet()
                    },
                    onColor = { showBatchColorPicker = true },
                    onLabel = { showBatchLabelPicker = true },
                    onMerge = {
                        onMergeNotes(selectedEntries.map { it.note.id })
                        Toast.makeText(context, context.getString(R.string.batch_merged_toast), Toast.LENGTH_SHORT).show()
                        selectedIds = emptySet()
                    },
                    onArchive = {
                        onBatchArchive(activeSelectedIds, state.destination != NavDestination.ARCHIVE)
                        selectedIds = emptySet()
                    },
                    onTrash = {
                        onBatchTrash(activeSelectedIds)
                        selectedIds = emptySet()
                    },
                    onMoreSingle = {
                        actionTarget = selectedEntries.firstOrNull()
                        selectedIds = emptySet()
                    }
                )
            } else if (state.destination == NavDestination.NOTES) {
                TopSearchHeader(
                    query = state.searchQuery,
                    isGridView = state.isGridView,
                    hasActiveSortOrColor = state.sortOrder != NoteSortOrder.EDITED_DESC ||
                        state.cardDensity != CardDensity.COMFORTABLE ||
                        state.filterState.colorFilter != null,
                    onOpenDrawer = onOpenDrawer,
                    onSearchChange = onSearchChange,
                    onSearchSubmit = { onCommitSearch(state.searchQuery) },
                    onSearchFocusChange = { searchFocused = it },
                    onOpenSortSheet = { showSortSheet = true },
                    onToggleGridView = onToggleGridView
                )

                // Search 2.0: Result count pill when searching OR recent searches when focused & empty
                if (state.searchQuery.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = EmeraldSoft,
                            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = stringResource(R.string.search_results_count_fmt, state.allDisplayedNotes.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                } else if (searchFocused && state.recentSearches.isNotEmpty()) {
                    RecentSearchesRow(
                        recentSearches = state.recentSearches,
                        onSelectQuery = { q ->
                            onSearchChange(q)
                            onCommitSearch(q)
                        },
                        onRemoveQuery = onRemoveRecentSearch,
                        onClearAll = onClearRecentSearches
                    )
                }

                FilterChipStrip(
                    state = state,
                    onToggleSmartFilter = onToggleSmartFilter,
                    onClearColorFilter = { onSetColorFilter(null) },
                    onToggleLabelFilter = onToggleLabelFilter,
                    onClearHashtag = { state.filterState.hashtag?.let(onSelectHashtag) },
                    onClearAllFilters = onClearAllFilters
                )

                if (state.inlineQuickCaptureEnabled) {
                    InlineQuickCaptureBar(
                        onSubmit = { text ->
                            onQuickCaptureInline(text)
                            Toast.makeText(context, context.getString(R.string.quick_capture_saved_toast), Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                if (state.syncConflicts.isNotEmpty()) {
                    SyncConflictsBanner(
                        count = state.syncConflicts.size,
                        onReview = { showConflictsSheet = true }
                    )
                }
            } else {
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
            val isCompact = state.cardDensity == CardDensity.COMPACT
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
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
                verticalItemSpacing = if (isCompact) 8.dp else 10.dp
            ) {
                if (state.allDisplayedNotes.isEmpty()) {
                    item(key = "empty_state", span = StaggeredGridItemSpan.FullLine) {
                        HomeEmptyState(state = state)
                    }
                } else {
                    fun handleCardTap(entry: NoteWithDetails) {
                        if (selectionMode) {
                            val id = entry.note.id
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        } else {
                            if (state.searchQuery.isNotBlank()) {
                                onCommitSearch(state.searchQuery)
                            }
                            onOpenNote(entry)
                        }
                    }

                    fun handleCardLongPress(entry: NoteWithDetails) {
                        if (state.destination == NavDestination.TRASH) {
                            actionTarget = entry
                        } else {
                            val id = entry.note.id
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        }
                    }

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
                                searchQuery = state.searchQuery,
                                compact = isCompact,
                                isSelected = entry.note.id in activeSelectedIds,
                                selectionMode = selectionMode,
                                onClick = { handleCardTap(entry) },
                                onLongClick = { handleCardLongPress(entry) },
                                onHashtagClick = onSelectHashtag,
                                onToggleChecklistItem = { itemId -> onToggleChecklistItem(entry.note.id, itemId) }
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
                        val swipeEnabled = !state.isGridView && !selectionMode && state.destination != NavDestination.TRASH
                        if (swipeEnabled) {
                            SwipeableNoteCard(
                                entry = entry,
                                isGrid = false,
                                showTrashCountdown = false,
                                searchQuery = state.searchQuery,
                                compact = isCompact,
                                isSelected = entry.note.id in activeSelectedIds,
                                selectionMode = false,
                                onClick = { handleCardTap(entry) },
                                onLongClick = { handleCardLongPress(entry) },
                                onHashtagClick = onSelectHashtag,
                                onToggleChecklistItem = { itemId -> onToggleChecklistItem(entry.note.id, itemId) },
                                onSwipePin = { onTogglePin(entry.note.id) },
                                onSwipeArchive = { onToggleArchive(entry) }
                            )
                        } else {
                            NoteCard(
                                entry = entry,
                                isGrid = state.isGridView,
                                showTrashCountdown = state.destination == NavDestination.TRASH,
                                searchQuery = state.searchQuery,
                                compact = isCompact,
                                isSelected = entry.note.id in activeSelectedIds,
                                selectionMode = selectionMode,
                                onClick = { handleCardTap(entry) },
                                onLongClick = { handleCardLongPress(entry) },
                                onHashtagClick = onSelectHashtag,
                                onToggleChecklistItem = if (state.destination == NavDestination.TRASH) null else { itemId ->
                                    onToggleChecklistItem(entry.note.id, itemId)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Dual Quick-Create Floating Bar (Notes destination, hidden during batch selection)
        if (state.destination == NavDestination.NOTES && !selectionMode) {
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
            customTemplates = state.customTemplates,
            onOpenDailyNote = onOpenDailyNote,
            onSelectTemplate = onCreateFromTemplate,
            onSelectCustomTemplate = onCreateFromCustomTemplate,
            onDeleteCustomTemplate = onDeleteCustomTemplate,
            onDismiss = { showTemplatesSheet = false }
        )
    }

    if (showSortSheet) {
        SortAndViewSheet(
            currentSort = state.sortOrder,
            currentDensity = state.cardDensity,
            selectedColorFilter = state.filterState.colorFilter,
            onSelectSort = onSelectSortOrder,
            onSelectDensity = onSelectCardDensity,
            onSelectColorFilter = onSetColorFilter,
            onDismiss = { showSortSheet = false }
        )
    }

    if (showConflictsSheet && state.syncConflicts.isNotEmpty()) {
        ConflictResolutionSheet(
            conflicts = state.syncConflicts,
            onKeepLocal = {
                onResolveConflictKeepLocal(it)
                Toast.makeText(context, context.getString(R.string.sync_conflict_resolved_toast), Toast.LENGTH_SHORT).show()
            },
            onKeepRemote = {
                onResolveConflictKeepRemote(it)
                Toast.makeText(context, context.getString(R.string.sync_conflict_resolved_toast), Toast.LENGTH_SHORT).show()
            },
            onKeepBoth = {
                onResolveConflictKeepBoth(it)
                Toast.makeText(context, context.getString(R.string.sync_conflict_resolved_toast), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showConflictsSheet = false }
        )
    }

    if (showBatchColorPicker) {
        ColorPickerSheet(
            selectedColor = NoteColor.DEFAULT,
            onSelectColor = { color ->
                onBatchColor(activeSelectedIds, color)
                showBatchColorPicker = false
                selectedIds = emptySet()
            },
            onDismiss = { showBatchColorPicker = false }
        )
    }

    if (showBatchLabelPicker) {
        LabelsPickerSheet(
            allLabels = state.labels,
            assignedLabelIds = emptySet(),
            onToggleLabel = { labelId, attached ->
                if (attached) {
                    onBatchAddLabel(activeSelectedIds, labelId)
                    showBatchLabelPicker = false
                    selectedIds = emptySet()
                }
            },
            onCreateLabel = { name ->
                activeSelectedIds.firstOrNull()?.let { firstId ->
                    onCreateLabelForNote(firstId, name)
                }
            },
            onDismiss = { showBatchLabelPicker = false }
        )
    }

    // Single-note quick action sheet (from Trash long-press or Batch "More")
    actionTarget?.let { target ->
        NoteQuickActionsSheet(
            entry = target,
            showSendToSahlTasks = sahlTasksInstalled,
            onPinToggle = { onTogglePin(target.note.id) },
            onTogglePinToShade = { onTogglePinToShade(target.note.id, !target.note.isPinnedToShade) },
            onToggleLock = { onToggleLock(target) },
            onPickColor = { colorTarget = target },
            onPickLabels = { labelsTarget = target },
            onArchiveToggle = { onToggleArchive(target) },
            onCopy = { copyNoteToClipboard(context, formatNoteForSharing(target)) },
            onDuplicate = { onDuplicateNote(target) },
            onShare = { shareNoteText(context, target.note.title, formatNoteForSharing(target)) },
            onExportPdf = { onExportPdf(target) },
            onExportMarkdown = { onExportMarkdown(target) },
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
            onToggleLabel = { labelId, attached -> onToggleNoteLabel(freshNote.note.id, labelId, attached) },
            onCreateLabel = { name -> onCreateLabelForNote(freshNote.note.id, name) },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableNoteCard(
    entry: NoteWithDetails,
    isGrid: Boolean,
    showTrashCountdown: Boolean,
    searchQuery: String,
    compact: Boolean,
    isSelected: Boolean,
    selectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onHashtagClick: (String) -> Unit,
    onToggleChecklistItem: ((String) -> Unit)?,
    onSwipePin: () -> Unit,
    onSwipeArchive: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onSwipePin()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSwipeArchive()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val isStart = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val bgColor = if (isStart) GoldAccent.copy(alpha = 0.22f) else EmeraldAccent.copy(alpha = 0.24f)
            val icon = when {
                isStart -> Icons.Rounded.PushPin
                entry.note.isArchived -> Icons.Rounded.Unarchive
                else -> Icons.Rounded.Archive
            }
            val labelRes = when {
                isStart -> if (entry.note.isPinned) R.string.unpin else R.string.pin
                entry.note.isArchived -> R.string.unarchive
                else -> R.string.archive
            }
            val tint = if (isStart) GoldAccent else EmeraldAccent

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bgColor,
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isStart) Arrangement.Start else Arrangement.End
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = icon, contentDescription = null, tint = tint)
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = tint
                        )
                    }
                }
            }
        },
        content = {
            NoteCard(
                entry = entry,
                isGrid = isGrid,
                showTrashCountdown = showTrashCountdown,
                searchQuery = searchQuery,
                compact = compact,
                isSelected = isSelected,
                selectionMode = selectionMode,
                onClick = onClick,
                onLongClick = onLongClick,
                onHashtagClick = onHashtagClick,
                onToggleChecklistItem = onToggleChecklistItem
            )
        }
    )
}

@Composable
private fun RecentSearchesRow(
    recentSearches: List<String>,
    onSelectQuery: (String) -> Unit,
    onRemoveQuery: (String) -> Unit,
    onClearAll: () -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "recent_label") {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = stringResource(R.string.search_recent_label),
                tint = TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
        items(items = recentSearches, key = { "recent_$it" }) { q ->
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = EmeraldSurfaceElevated,
                border = BorderStroke(1.dp, EmeraldBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .clickable { onSelectQuery(q) }
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = q,
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDirection = TextDirection.Content
                        ),
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = TextMuted,
                        modifier = Modifier
                            .size(14.dp)
                            .clickable { onRemoveQuery(q) }
                    )
                }
            }
        }
        item(key = "recent_clear") {
            Text(
                text = stringResource(R.string.search_recent_clear),
                style = MaterialTheme.typography.labelSmall,
                color = GoldAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClearAll)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun TopSearchHeader(
    query: String,
    isGridView: Boolean,
    hasActiveSortOrColor: Boolean,
    onOpenDrawer: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchSubmit: () -> Unit = {},
    onSearchFocusChange: (Boolean) -> Unit = {},
    onOpenSortSheet: () -> Unit,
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
                modifier = Modifier.size(44.dp)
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                    cursorBrush = SolidColor(GoldAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onSearchFocusChange(it.isFocused) }
                )
            }

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchChange("") },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = TextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            IconButton(
                onClick = onOpenSortSheet,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = stringResource(R.string.sort_and_view_title),
                    tint = if (hasActiveSortOrColor) GoldAccent else TextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }

            IconButton(
                onClick = onToggleGridView,
                modifier = Modifier.size(44.dp)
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
    onToggleSmartFilter: (SmartFilterKind) -> Unit,
    onClearColorFilter: () -> Unit,
    onToggleLabelFilter: (String) -> Unit,
    onClearHashtag: () -> Unit,
    onClearAllFilters: () -> Unit
) {
    val f = state.filterState
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!f.isEmpty) {
            item(key = "chip_clear_all") {
                SahlFilterChip(
                    selected = false,
                    label = stringResource(R.string.filter_clear_all),
                    leadingIcon = Icons.Rounded.Close,
                    onClick = onClearAllFilters
                )
            }
        }
        if (f.colorFilter != null) {
            item(key = "chip_active_color") {
                FilterChip(
                    selected = true,
                    onClick = onClearColorFilter,
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(f.colorFilter.swatchColor())
                        )
                    },
                    label = { Text(stringResource(noteColorLabelRes(f.colorFilter))) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldAccent,
                        selectedLabelColor = Color.White
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = true,
                        borderColor = EmeraldBorder,
                        selectedBorderColor = EmeraldAccent
                    )
                )
            }
        }
        if (!f.hashtag.isNullOrBlank()) {
            item(key = "chip_active_hashtag") {
                SahlFilterChip(
                    selected = true,
                    label = "#${f.hashtag}",
                    leadingIcon = Icons.Rounded.Tag,
                    onClick = onClearHashtag
                )
            }
        }
        item(key = "chip_all") {
            SahlFilterChip(
                selected = f.isEmpty,
                label = stringResource(R.string.filter_all),
                onClick = onClearAllFilters
            )
        }
        item(key = "chip_pinned") {
            SahlFilterChip(
                selected = SmartFilterKind.PINNED in f.smartFilters,
                label = stringResource(R.string.filter_pinned),
                leadingIcon = Icons.Rounded.PushPin,
                onClick = { onToggleSmartFilter(SmartFilterKind.PINNED) }
            )
        }
        item(key = "chip_checklists") {
            SahlFilterChip(
                selected = SmartFilterKind.CHECKLISTS in f.smartFilters,
                label = stringResource(R.string.filter_checklists),
                leadingIcon = Icons.Rounded.CheckBox,
                onClick = { onToggleSmartFilter(SmartFilterKind.CHECKLISTS) }
            )
        }
        item(key = "chip_voice") {
            SahlFilterChip(
                selected = SmartFilterKind.VOICE in f.smartFilters,
                label = stringResource(R.string.filter_voice),
                leadingIcon = Icons.Rounded.Mic,
                onClick = { onToggleSmartFilter(SmartFilterKind.VOICE) }
            )
        }
        item(key = "chip_images") {
            SahlFilterChip(
                selected = SmartFilterKind.IMAGES in f.smartFilters,
                label = stringResource(R.string.filter_images),
                leadingIcon = Icons.Rounded.Image,
                onClick = { onToggleSmartFilter(SmartFilterKind.IMAGES) }
            )
        }
        item(key = "chip_reminders") {
            SahlFilterChip(
                selected = SmartFilterKind.REMINDERS in f.smartFilters,
                label = stringResource(R.string.filter_reminders),
                leadingIcon = Icons.Rounded.Alarm,
                onClick = { onToggleSmartFilter(SmartFilterKind.REMINDERS) }
            )
        }
        item(key = "chip_locked") {
            SahlFilterChip(
                selected = SmartFilterKind.LOCKED in f.smartFilters,
                label = stringResource(R.string.filter_locked),
                leadingIcon = Icons.Rounded.Lock,
                onClick = { onToggleSmartFilter(SmartFilterKind.LOCKED) }
            )
        }
        items(items = state.labels, key = { "chip_${it.id}" }) { label ->
            val selected = label.id in f.labelIds
            SahlFilterChip(
                selected = selected,
                label = label.name,
                leadingIcon = Icons.AutoMirrored.Rounded.Label,
                onClick = { onToggleLabelFilter(label.id) }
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
                ),
                maxLines = 1,
                softWrap = false
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = EmeraldSurface,
            labelColor = TextSecondary,
            iconColor = TextSecondary,
            selectedContainerColor = EmeraldAccent,
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White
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
    val f = state.filterState
    val icon = when {
        isSearch -> Icons.Rounded.Search
        state.destination == NavDestination.ARCHIVE -> Icons.Rounded.Archive
        state.destination == NavDestination.TRASH -> Icons.Rounded.DeleteOutline
        SmartFilterKind.PINNED in f.smartFilters -> Icons.Rounded.PushPin
        SmartFilterKind.CHECKLISTS in f.smartFilters -> Icons.Rounded.CheckBox
        SmartFilterKind.VOICE in f.smartFilters -> Icons.Rounded.Mic
        SmartFilterKind.IMAGES in f.smartFilters -> Icons.Rounded.Image
        SmartFilterKind.REMINDERS in f.smartFilters -> Icons.Rounded.Alarm
        SmartFilterKind.LOCKED in f.smartFilters -> Icons.Rounded.Lock
        !f.hashtag.isNullOrBlank() -> Icons.Rounded.Tag
        f.labelIds.isNotEmpty() -> Icons.AutoMirrored.Rounded.Label
        else -> Icons.Rounded.EditNote
    }

    val isMainNotesEmpty = state.destination == NavDestination.NOTES &&
        f.isEmpty &&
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
                SmartFilterKind.PINNED in f.smartFilters -> stringResource(R.string.empty_pinned)
                SmartFilterKind.CHECKLISTS in f.smartFilters -> stringResource(R.string.empty_checklists)
                SmartFilterKind.VOICE in f.smartFilters -> stringResource(R.string.empty_voice)
                SmartFilterKind.IMAGES in f.smartFilters -> stringResource(R.string.empty_images)
                SmartFilterKind.REMINDERS in f.smartFilters -> stringResource(R.string.empty_reminders)
                SmartFilterKind.LOCKED in f.smartFilters -> stringResource(R.string.empty_locked)
                !f.hashtag.isNullOrBlank() -> stringResource(R.string.empty_hashtag, f.hashtag)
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
            // Primary Sahl Emerald pill: New Note
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PrimaryFill,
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
                        tint = PrimaryInk,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = stringResource(R.string.new_note),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = PrimaryInk,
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
