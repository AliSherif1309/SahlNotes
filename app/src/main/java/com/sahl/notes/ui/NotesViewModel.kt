package com.sahl.notes.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahl.notes.BuildConfig
import com.sahl.notes.R
import com.sahl.notes.data.AppLanguage
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.AppThemeMode
import com.sahl.notes.data.AttachmentKind
import com.sahl.notes.data.BackupExportResult
import com.sahl.notes.data.BackupImportResult
import com.sahl.notes.data.CardDensity
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.CustomTemplateEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteAttachmentEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteRevisionEntity
import com.sahl.notes.data.NoteSortOrder
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.ReminderRepeat
import com.sahl.notes.data.SahlNotesRepository
import com.sahl.notes.data.SyncConflictEntity
import com.sahl.notes.data.Updater
import com.sahl.notes.domain.ArabicSearchNormalizer
import com.sahl.notes.domain.GoogleKeepImporter
import com.sahl.notes.domain.KeepImportSummary
import com.sahl.notes.domain.NoteTemplates
import com.sahl.notes.domain.RichNoteParser
import com.sahl.notes.domain.TemplateId
import com.sahl.notes.media.DocumentEnhanceMode
import com.sahl.notes.media.DocumentScannerHelper
import com.sahl.notes.media.ImageOcrHelper
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.media.OcrResult
import com.sahl.notes.media.VoicePlayerController
import com.sahl.notes.notifications.ReminderScheduler
import com.sahl.notes.notifications.SahlNotif
import com.sahl.notes.sync.CloudSyncManager
import com.sahl.notes.sync.CloudSyncStatus
import com.sahl.notes.sync.FolderSyncManager
import com.sahl.notes.sync.FolderSyncStatus
import com.sahl.notes.widget.SahlNotesWidgetProvider
import com.sahl.notes.widget.SahlSingleNoteWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NavDestination {
    NOTES,
    ARCHIVE,
    TRASH
}

enum class SmartFilterKind {
    PINNED,
    CHECKLISTS,
    VOICE,
    IMAGES,
    REMINDERS,
    LOCKED
}

/** Composable multi-filter state (combine Type + Color + Labels + Hashtag simultaneously). */
data class NotesFilterState(
    val smartFilters: Set<SmartFilterKind> = emptySet(),
    val colorFilter: NoteColor? = null,
    val labelIds: Set<String> = emptySet(),
    val hashtag: String? = null
) {
    val isEmpty: Boolean
        get() = smartFilters.isEmpty() && colorFilter == null && labelIds.isEmpty() && hashtag == null
}

sealed class NotesFilter {
    data object All : NotesFilter()
    data object Pinned : NotesFilter()
    data object Checklists : NotesFilter()
    data object Voice : NotesFilter()
    data object Images : NotesFilter()
    data object Reminders : NotesFilter()
    data object Locked : NotesFilter()
    data class Hashtag(val tag: String) : NotesFilter()
    data class Label(val labelId: String) : NotesFilter()
}

sealed class ScreenRoute {
    data object Home : ScreenRoute()
    data class Editor(
        val noteId: String,
        val isNewlyCreated: Boolean = false,
        val autoStartVoice: Boolean = false,
        val autoStartCameraOcr: Boolean = false
    ) : ScreenRoute()
    data object Labels : ScreenRoute()
    data object Settings : ScreenRoute()
}

sealed class UndoAction {
    data class RestoreTrashed(
        val noteId: String,
        val wasPinned: Boolean,
        val wasArchived: Boolean
    ) : UndoAction()

    data class Unarchive(
        val noteId: String,
        val wasPinned: Boolean
    ) : UndoAction()
}

data class SnackbarNotice(
    val messageRes: Int,
    val undoAction: UndoAction? = null,
    val durationMs: Long = 5000L
)

sealed class UpdaterUiState {
    data object Idle : UpdaterUiState()
    data object Checking : UpdaterUiState()
    data class UpToDate(val version: String) : UpdaterUiState()
    data class UpdateAvailable(val release: Updater.Release) : UpdaterUiState()
    data class Failed(val reason: String) : UpdaterUiState()
}

data class HomeUiState(
    val destination: NavDestination = NavDestination.NOTES,
    val filterState: NotesFilterState = NotesFilterState(),
    val searchQuery: String = "",
    val isGridView: Boolean = true,
    val sortOrder: NoteSortOrder = NoteSortOrder.EDITED_DESC,
    val cardDensity: CardDensity = CardDensity.COMFORTABLE,
    val inlineQuickCaptureEnabled: Boolean = false,
    val gentleRemembranceEnabled: Boolean = true,
    val labels: List<LabelEntity> = emptyList(),
    val customTemplates: List<CustomTemplateEntity> = emptyList(),
    val syncConflicts: List<SyncConflictEntity> = emptyList(),
    val pinnedNotes: List<NoteWithDetails> = emptyList(),
    val otherNotes: List<NoteWithDetails> = emptyList(),
    val allDisplayedNotes: List<NoteWithDetails> = emptyList(),
    val totalActiveNoteCount: Int = 0,
    val activeNoteCount: Int = 0,
    val archivedNoteCount: Int = 0,
    val trashedNoteCount: Int = 0,
    val labelNoteCounts: Map<String, Int> = emptyMap(),
    val topHashtags: List<Pair<String, Int>> = emptyList(),
    val recentSearches: List<String> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel(
    application: Application,
    private val repository: SahlNotesRepository,
    private val cloudSyncManager: CloudSyncManager,
    private val folderSyncManager: FolderSyncManager
) : AndroidViewModel(application) {

    private val _destination = MutableStateFlow(NavDestination.NOTES)
    private val _filterState = MutableStateFlow(NotesFilterState())
    private val _searchQuery = MutableStateFlow("")
    private val _isGridView = MutableStateFlow(AppPrefs.isGridView(application))
    private val _sortOrder = MutableStateFlow(AppPrefs.getSortOrder(application))
    private val _cardDensity = MutableStateFlow(AppPrefs.getCardDensity(application))
    private val _inlineQuickCapture = MutableStateFlow(AppPrefs.isInlineQuickCaptureEnabled(application))
    private val _recentSearches = MutableStateFlow(AppPrefs.getRecentSearches(application))
    private val _gentleRemembrance = MutableStateFlow(AppPrefs.isGentleRemembranceEnabled(application))
    private val _stickyQuickAdd = MutableStateFlow(AppPrefs.isStickyQuickAddEnabled(application))
    private val _language = MutableStateFlow(AppPrefs.getLanguage(application))
    private val _themeMode = MutableStateFlow(AppPrefs.getThemeMode(application))
    private val _screen = MutableStateFlow<ScreenRoute>(ScreenRoute.Home)
    private val _updaterState = MutableStateFlow<UpdaterUiState>(UpdaterUiState.Idle)
    private val _snackbarEvents = Channel<SnackbarNotice>(Channel.BUFFERED)
    private val _unlockedNoteIds = MutableStateFlow<Set<String>>(emptySet())
    private val pendingSaveJobs = ConcurrentHashMap<String, Job>()

    val screen: StateFlow<ScreenRoute> = _screen.asStateFlow()
    val language: StateFlow<AppLanguage> = _language.asStateFlow()
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()
    val gentleRemembranceEnabled: StateFlow<Boolean> = _gentleRemembrance.asStateFlow()
    val stickyQuickAddEnabled: StateFlow<Boolean> = _stickyQuickAdd.asStateFlow()
    val inlineQuickCaptureEnabled: StateFlow<Boolean> = _inlineQuickCapture.asStateFlow()
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = cloudSyncManager.status
    val folderSyncStatus: StateFlow<FolderSyncStatus> = folderSyncManager.status
    val updaterState: StateFlow<UpdaterUiState> = _updaterState.asStateFlow()
    val snackbarEvents: Flow<SnackbarNotice> = _snackbarEvents.receiveAsFlow()

    val labels: StateFlow<List<LabelEntity>> = repository.observeLabels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customTemplates: StateFlow<List<CustomTemplateEntity>> = repository.observeCustomTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncConflicts: StateFlow<List<SyncConflictEntity>> = repository.observeSyncConflicts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Lightweight note titles for inline `[[Wiki Link]]` autocomplete inside the editor. */
    val autocompleteNoteTitles: StateFlow<List<Pair<String, String>>> = repository.observeActiveNotes()
        .map { active ->
            active.asSequence()
                .filter { !it.note.isLocked && it.note.title.isNotBlank() }
                .sortedByDescending { it.note.updatedAtMs }
                .map { it.note.id to it.note.title.trim() }
                .toList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Lightweight hashtags ranked by frequency for inline `#hashtag` autocomplete inside the editor. */
    val autocompleteHashtags: StateFlow<List<String>> = repository.observeActiveNotes()
        .map { active ->
            val counts = LinkedHashMap<String, Pair<String, Int>>()
            active.forEach { entry ->
                if (entry.note.isLocked) return@forEach
                RichNoteParser.extractUniqueHashtags(entry).forEach { tag ->
                    val key = ArabicSearchNormalizer.normalize(tag)
                    val prev = counts[key]
                    counts[key] = if (prev == null) tag to 1 else prev.first to (prev.second + 1)
                }
            }
            counts.values
                .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() })
                .map { it.first }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val ftsMatchIds: StateFlow<Set<String>?> = _searchQuery
        .mapLatest { q ->
            if (q.isBlank()) null
            else withContext(Dispatchers.IO) { repository.searchNoteIdsFts(q) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private data class NavParams(
        val destination: NavDestination,
        val filterState: NotesFilterState,
        val query: String,
        val ftsIds: Set<String>?,
        val isGrid: Boolean,
        val sortOrder: NoteSortOrder,
        val cardDensity: CardDensity,
        val inlineQuickCapture: Boolean,
        val gentleRemembrance: Boolean
    )

    private val viewPrefsFlow = combine(
        _isGridView,
        _sortOrder,
        _cardDensity,
        _inlineQuickCapture,
        _gentleRemembrance,
        _recentSearches
    ) { prefs ->
        prefs
    }

    private val navParamsFlow = combine(
        _destination,
        _filterState,
        _searchQuery,
        ftsMatchIds,
        viewPrefsFlow
    ) { dest, filterState, query, ftsIds, prefs ->
        NavParams(
            destination = dest,
            filterState = filterState,
            query = query,
            ftsIds = ftsIds,
            isGrid = prefs[0] as Boolean,
            sortOrder = prefs[1] as NoteSortOrder,
            cardDensity = prefs[2] as CardDensity,
            inlineQuickCapture = prefs[3] as Boolean,
            gentleRemembrance = prefs[4] as Boolean
        )
    }

    private val metaListsFlow = combine(
        labels,
        customTemplates,
        syncConflicts
    ) { allLabels, templates, conflicts ->
        Triple(allLabels, templates, conflicts)
    }

    val homeState: StateFlow<HomeUiState> = combine(
        repository.observeActiveNotes(),
        repository.observeArchivedNotes(),
        repository.observeTrashedNotes(),
        metaListsFlow,
        navParamsFlow
    ) { active, archived, trashed, (allLabels, templates, conflicts), params ->
        val validLabelIds = allLabels.mapTo(HashSet()) { it.id }
        val cleanFilter = params.filterState.copy(
            labelIds = params.filterState.labelIds.filterTo(LinkedHashSet()) { it in validLabelIds }
        )

        val source = when (params.destination) {
            NavDestination.NOTES -> active
            NavDestination.ARCHIVE -> archived
            NavDestination.TRASH -> trashed
        }

        val filtered = if (params.destination == NavDestination.NOTES && !cleanFilter.isEmpty) {
            source.filter { entry -> matchesCombinedFilters(entry, cleanFilter) }
        } else {
            source
        }

        val searched = if (params.query.isBlank()) {
            filtered
        } else {
            val fts = params.ftsIds
            filtered.filter { entry ->
                (fts != null && entry.note.id in fts) ||
                    ArabicSearchNormalizer.matchesNote(entry, params.query)
            }
        }

        val sorted = sortNotes(searched, params.sortOrder)

        val showPinnedSection = params.destination == NavDestination.NOTES &&
            SmartFilterKind.PINNED !in cleanFilter.smartFilters
        val pinned = if (showPinnedSection) sorted.filter { it.note.isPinned } else emptyList()
        val others = if (showPinnedSection) sorted.filter { !it.note.isPinned } else sorted

        val labelCounts = HashMap<String, Int>()
        active.forEach { entry ->
            entry.activeLabels.forEach { lbl ->
                labelCounts[lbl.id] = (labelCounts[lbl.id] ?: 0) + 1
            }
        }

        val tagCounts = LinkedHashMap<String, Pair<String, Int>>()
        active.forEach { entry ->
            if (entry.note.isLocked) return@forEach
            RichNoteParser.extractUniqueHashtags(entry).forEach { tag ->
                val key = ArabicSearchNormalizer.normalize(tag)
                val prev = tagCounts[key]
                tagCounts[key] = if (prev == null) tag to 1 else prev.first to (prev.second + 1)
            }
        }
        val topTags = tagCounts.values
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() })
            .take(15)

        HomeUiState(
            destination = params.destination,
            filterState = cleanFilter,
            searchQuery = params.query,
            isGridView = params.isGrid,
            sortOrder = params.sortOrder,
            cardDensity = params.cardDensity,
            inlineQuickCaptureEnabled = params.inlineQuickCapture,
            gentleRemembranceEnabled = params.gentleRemembrance,
            labels = allLabels,
            customTemplates = templates,
            syncConflicts = conflicts,
            pinnedNotes = pinned,
            otherNotes = others,
            allDisplayedNotes = sorted,
            totalActiveNoteCount = active.size,
            activeNoteCount = active.size,
            archivedNoteCount = archived.size,
            trashedNoteCount = trashed.size,
            labelNoteCounts = labelCounts,
            topHashtags = topTags,
            recentSearches = _recentSearches.value
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    private fun matchesCombinedFilters(entry: NoteWithDetails, f: NotesFilterState): Boolean {
        for (kind in f.smartFilters) {
            val ok = when (kind) {
                SmartFilterKind.PINNED -> entry.note.isPinned
                SmartFilterKind.CHECKLISTS -> entry.note.type == NoteType.CHECKLIST
                SmartFilterKind.VOICE -> entry.voiceAttachments.isNotEmpty()
                SmartFilterKind.IMAGES -> entry.imageAttachments.isNotEmpty()
                SmartFilterKind.REMINDERS -> entry.note.reminderAtMs != null
                SmartFilterKind.LOCKED -> entry.note.isLocked
            }
            if (!ok) return false
        }
        if (f.colorFilter != null && entry.color != f.colorFilter) return false
        if (f.labelIds.isNotEmpty()) {
            val noteLabelIds = entry.activeLabels.mapTo(HashSet()) { it.id }
            if (!f.labelIds.all { it in noteLabelIds }) return false
        }
        if (!f.hashtag.isNullOrBlank()) {
            if (!ArabicSearchNormalizer.matchesHashtag(entry, f.hashtag)) return false
        }
        return true
    }

    private fun sortNotes(notes: List<NoteWithDetails>, order: NoteSortOrder): List<NoteWithDetails> = when (order) {
        NoteSortOrder.EDITED_DESC -> notes.sortedByDescending { it.note.updatedAtMs }
        NoteSortOrder.CREATED_DESC -> notes.sortedByDescending { it.note.createdAtMs }
        NoteSortOrder.TITLE_ASC -> notes.sortedWith(
            compareBy<NoteWithDetails> { it.note.title.isBlank() }
                .thenBy { it.note.title.lowercase() }
                .thenByDescending { it.note.updatedAtMs }
        )
        NoteSortOrder.REMINDER_ASC -> notes.sortedWith(
            compareBy<NoteWithDetails> { it.note.reminderAtMs == null }
                .thenBy { it.note.reminderAtMs ?: Long.MAX_VALUE }
                .thenByDescending { it.note.updatedAtMs }
        )
    }

    fun observeNote(noteId: String): Flow<NoteWithDetails?> = repository.observeNoteById(noteId)

    fun observeRevisions(noteId: String): Flow<List<NoteRevisionEntity>> = repository.observeRevisions(noteId)

    fun observeBacklinks(noteId: String, noteTitle: String): Flow<List<NoteWithDetails>> =
        repository.observeActiveNotes().map { allActive ->
            RichNoteParser.findBacklinks(noteId, noteTitle, allActive)
        }

    suspend fun getNoteSnapshot(noteId: String): NoteWithDetails? = withContext(Dispatchers.IO) {
        repository.getNoteById(noteId)
    }

    fun isNoteUnlocked(noteId: String): Boolean = noteId in _unlockedNoteIds.value

    fun markNoteUnlocked(noteId: String) {
        _unlockedNoteIds.value = _unlockedNoteIds.value + noteId
    }

    fun lockVaultSession() {
        val currentEditor = _screen.value as? ScreenRoute.Editor
        _unlockedNoteIds.value = emptySet()
        if (currentEditor != null) {
            viewModelScope.launch {
                val note = withContext(Dispatchers.IO) { repository.getNoteById(currentEditor.noteId) }
                if (note?.note?.isLocked == true && (_screen.value as? ScreenRoute.Editor)?.noteId == currentEditor.noteId) {
                    _screen.value = ScreenRoute.Home
                }
            }
        }
    }

    fun selectHashtagFilter(tag: String) {
        val clean = tag.removePrefix("#").trim()
        if (clean.isEmpty()) return
        _destination.value = NavDestination.NOTES
        _filterState.value = _filterState.value.copy(
            hashtag = if (_filterState.value.hashtag.equals(clean, ignoreCase = true)) null else clean
        )
        _screen.value = ScreenRoute.Home
    }

    fun toggleSmartFilter(kind: SmartFilterKind) {
        _destination.value = NavDestination.NOTES
        val cur = _filterState.value.smartFilters
        _filterState.value = _filterState.value.copy(
            smartFilters = if (kind in cur) cur - kind else cur + kind
        )
    }

    fun setColorFilter(color: NoteColor?) {
        _destination.value = NavDestination.NOTES
        _filterState.value = _filterState.value.copy(
            colorFilter = if (_filterState.value.colorFilter == color) null else color
        )
    }

    fun toggleLabelFilter(labelId: String) {
        _destination.value = NavDestination.NOTES
        val cur = _filterState.value.labelIds
        _filterState.value = _filterState.value.copy(
            labelIds = if (labelId in cur) cur - labelId else cur + labelId
        )
    }

    fun clearAllFilters() {
        _filterState.value = NotesFilterState()
    }

    fun selectFilter(filter: NotesFilter) {
        _destination.value = NavDestination.NOTES
        _filterState.value = when (filter) {
            NotesFilter.All -> NotesFilterState()
            NotesFilter.Pinned -> NotesFilterState(smartFilters = setOf(SmartFilterKind.PINNED))
            NotesFilter.Checklists -> NotesFilterState(smartFilters = setOf(SmartFilterKind.CHECKLISTS))
            NotesFilter.Voice -> NotesFilterState(smartFilters = setOf(SmartFilterKind.VOICE))
            NotesFilter.Images -> NotesFilterState(smartFilters = setOf(SmartFilterKind.IMAGES))
            NotesFilter.Reminders -> NotesFilterState(smartFilters = setOf(SmartFilterKind.REMINDERS))
            NotesFilter.Locked -> NotesFilterState(smartFilters = setOf(SmartFilterKind.LOCKED))
            is NotesFilter.Hashtag -> NotesFilterState(hashtag = filter.tag)
            is NotesFilter.Label -> NotesFilterState(labelIds = setOf(filter.labelId))
        }
        _screen.value = ScreenRoute.Home
    }

    suspend fun findLinkedNote(targetTitle: String, excludeNoteId: String? = null): NoteWithDetails? =
        withContext(Dispatchers.IO) {
            val candidates = repository.getActiveNotesSnapshot()
            RichNoteParser.findLinkedNote(targetTitle, candidates, excludeNoteId)
        }

    fun createFromTemplate(context: Context, templateId: TemplateId) {
        viewModelScope.launch {
            val resolved = NoteTemplates.resolve(context, templateId)
            val created = withContext(Dispatchers.IO) {
                repository.createNote(
                    type = resolved.type,
                    initialTitle = resolved.title,
                    initialBody = resolved.body,
                    initialColor = resolved.color,
                    initialChecklistItems = resolved.checklistItems
                )
            }
            _screen.value = ScreenRoute.Editor(noteId = created.id, isNewlyCreated = false)
        }
    }

    fun createFromCustomTemplate(templateId: String) {
        viewModelScope.launch {
            val created = withContext(Dispatchers.IO) {
                repository.createNoteFromCustomTemplate(templateId)
            } ?: return@launch
            _screen.value = ScreenRoute.Editor(noteId = created.id, isNewlyCreated = false)
        }
    }

    fun saveNoteAsCustomTemplate(noteId: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) { repository.saveNoteAsCustomTemplate(noteId) }
            if (saved != null) onSaved()
        }
    }

    fun deleteCustomTemplate(templateId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCustomTemplate(templateId)
        }
    }

    fun createAndOpenTitledNote(initialTitle: String) {
        viewModelScope.launch {
            val created = withContext(Dispatchers.IO) {
                repository.createNote(type = NoteType.TEXT, initialTitle = initialTitle.trim())
            }
            _screen.value = ScreenRoute.Editor(noteId = created.id, isNewlyCreated = false)
        }
    }

    /** Instant 1-line note creation from the optional Inline Quick-Capture Bar on Home. */
    fun quickCaptureInline(rawText: String, onSaved: () -> Unit = {}) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            val currentLabels = _filterState.value.labelIds
            val currentColor = _filterState.value.colorFilter ?: NoteColor.DEFAULT
            val lines = cleaned.lines()
            val title = if (lines.size > 1) lines.first().trim() else ""
            val body = if (lines.size > 1) lines.drop(1).joinToString("\n").trim() else cleaned
            withContext(Dispatchers.IO) {
                repository.createNote(
                    type = NoteType.TEXT,
                    initialTitle = title,
                    initialBody = body,
                    initialColor = currentColor,
                    initialLabelIds = currentLabels
                )
            }
            onSaved()
        }
    }

    /** Interactive checklist checkbox toggle directly on a Home card. */
    fun toggleChecklistItemOnCard(noteId: String, itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = repository.toggleChecklistItem(noteId, itemId)
            if (updated != null && updated.note.isPinnedToShade) {
                SahlNotif.postPinnedToShade(getApplication(), updated)
            }
        }
    }

    // ---- Multi-Select Batch Operations ----

    fun batchSetPinned(noteIds: Set<String>, pinned: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { repository.batchSetPinned(noteIds, pinned) }
    }

    fun batchSetColor(noteIds: Set<String>, color: NoteColor) {
        viewModelScope.launch(Dispatchers.IO) { repository.batchSetColor(noteIds, color) }
    }

    fun batchAddLabel(noteIds: Set<String>, labelId: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.batchAddLabel(noteIds, labelId) }
    }

    fun batchSetArchived(noteIds: Set<String>, archived: Boolean) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            withContext(Dispatchers.IO) {
                if (archived) {
                    noteIds.forEach {
                        ReminderScheduler.cancel(app, it)
                        SahlNotif.cancelAllForNote(app, it)
                    }
                }
                repository.batchSetArchived(noteIds, archived)
            }
            _snackbarEvents.send(
                SnackbarNotice(
                    messageRes = if (archived) R.string.snackbar_archived else R.string.snackbar_unarchived,
                    durationMs = 3000L
                )
            )
        }
    }

    fun batchMoveToTrash(noteIds: Set<String>) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            withContext(Dispatchers.IO) {
                noteIds.forEach {
                    ReminderScheduler.cancel(app, it)
                    SahlNotif.cancelAllForNote(app, it)
                }
                repository.batchMoveToTrash(noteIds)
            }
            _snackbarEvents.send(
                SnackbarNotice(
                    messageRes = R.string.snackbar_moved_to_trash,
                    durationMs = 3000L
                )
            )
        }
    }

    fun mergeSelectedNotes(noteIds: List<String>, onMerged: (String) -> Unit = {}) {
        viewModelScope.launch {
            val merged = withContext(Dispatchers.IO) { repository.mergeNotes(noteIds) }
            if (merged != null) {
                onMerged(merged.id)
            }
        }
    }

    // ---- Sync Conflict Resolution ----

    fun resolveConflictKeepLocal(conflictId: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.resolveConflictKeepLocal(conflictId) }
    }

    fun resolveConflictKeepRemote(conflictId: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.resolveConflictKeepRemote(conflictId) }
    }

    fun resolveConflictKeepBoth(conflictId: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.resolveConflictKeepBoth(conflictId) }
    }

    // ---- Local Folder Sync (SAF) ----

    fun folderSyncPickIntent() = folderSyncManager.pickFolderIntent()

    fun onSyncFolderPicked(uri: Uri): Boolean = folderSyncManager.onFolderPicked(uri)

    fun folderSyncNow(onDone: (Boolean, Boolean) -> Unit = { _, _ -> }) {
        folderSyncManager.syncNow(onDone)
    }

    fun disconnectSyncFolder() {
        folderSyncManager.disconnect()
    }

    // ---- Preferences ----

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        AppPrefs.setThemeMode(getApplication(), mode)
    }

    fun setSortOrder(order: NoteSortOrder) {
        _sortOrder.value = order
        AppPrefs.setSortOrder(getApplication(), order)
    }

    fun setCardDensity(density: CardDensity) {
        _cardDensity.value = density
        AppPrefs.setCardDensity(getApplication(), density)
    }

    fun setInlineQuickCaptureEnabled(enabled: Boolean) {
        _inlineQuickCapture.value = enabled
        AppPrefs.setInlineQuickCaptureEnabled(getApplication(), enabled)
    }

    fun setLocked(noteId: String, locked: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val updated = repository.setLocked(noteId, locked)
            if (updated != null && updated.note.isPinnedToShade && !updated.note.isTrashed && !updated.note.isArchived) {
                SahlNotif.postPinnedToShade(app, updated)
            }
        }
    }

    suspend fun restoreRevision(noteId: String, revisionId: String): NoteWithDetails? =
        withContext(Dispatchers.IO) {
            val restored = repository.restoreRevision(noteId, revisionId)
            if (restored != null && restored.note.isPinnedToShade && !restored.note.isTrashed && !restored.note.isArchived) {
                SahlNotif.postPinnedToShade(getApplication(), restored)
            }
            restored
        }

    fun selectDestination(destination: NavDestination) {
        _destination.value = destination
        if (destination != NavDestination.NOTES) {
            _filterState.value = NotesFilterState()
        }
        if (destination == NavDestination.TRASH) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.purgeExpiredTrash()
            }
        }
        _screen.value = ScreenRoute.Home
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun commitSearchQuery(query: String = _searchQuery.value) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return
        _recentSearches.value = AppPrefs.addRecentSearch(getApplication(), cleaned)
    }

    fun removeRecentSearch(query: String) {
        _recentSearches.value = AppPrefs.removeRecentSearch(getApplication(), query)
    }

    fun clearRecentSearches() {
        AppPrefs.clearRecentSearches(getApplication())
        _recentSearches.value = emptyList()
    }

    fun duplicateNote(noteId: String, openCopy: Boolean = false, onDuplicated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val suffix = app.getString(R.string.note_copy_suffix)
            val copy = withContext(Dispatchers.IO) { repository.duplicateNote(noteId, suffix) }
            if (copy != null) {
                onDuplicated(copy.id)
                if (openCopy) {
                    _screen.value = ScreenRoute.Editor(noteId = copy.id, isNewlyCreated = false)
                }
            }
        }
    }

    fun openOrCreateDailyNote(context: Context) {
        viewModelScope.launch {
            val now = Date()
            val isoDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
            val dailyTag = "daily-$isoDate"
            val displayDate = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(now)
            val localizedTitle = context.getString(R.string.daily_note_title_fmt, displayDate)
            val templateBody = context.getString(R.string.daily_note_body_template) + "\n\n#daily #$dailyTag"

            val existing = withContext(Dispatchers.IO) {
                repository.findDailyNoteByTag(dailyTag, localizedTitle)
            }
            if (existing != null) {
                _screen.value = ScreenRoute.Editor(noteId = existing.note.id, isNewlyCreated = false)
                return@launch
            }
            val created = withContext(Dispatchers.IO) {
                repository.createNote(
                    type = NoteType.TEXT,
                    initialTitle = localizedTitle,
                    initialBody = templateBody,
                    initialColor = NoteColor.GOLD
                )
            }
            _screen.value = ScreenRoute.Editor(noteId = created.id, isNewlyCreated = false)
        }
    }

    fun toggleGridView() {
        val next = !_isGridView.value
        _isGridView.value = next
        AppPrefs.setGridView(getApplication(), next)
    }

    fun setGentleRemembrance(enabled: Boolean) {
        _gentleRemembrance.value = enabled
        AppPrefs.setGentleRemembranceEnabled(getApplication(), enabled)
    }

    fun setStickyQuickAddEnabled(enabled: Boolean) {
        _stickyQuickAdd.value = enabled
        val app = getApplication<Application>()
        AppPrefs.setStickyQuickAddEnabled(app, enabled)
        viewModelScope.launch(Dispatchers.IO) {
            if (enabled) {
                SahlNotif.refreshStickyQuickAdd(app, repository)
            } else {
                SahlNotif.cancelStickyQuickAdd(app)
            }
        }
    }

    fun signInWithGoogle(activity: Activity, onComplete: (Boolean, String?) -> Unit) {
        cloudSyncManager.signInWithGoogle(activity, onComplete)
    }

    fun syncNow(onDone: (Boolean, Boolean) -> Unit = { _, _ -> }) {
        cloudSyncManager.syncNow(onDone)
    }

    fun signOut(onDone: () -> Unit = {}) {
        cloudSyncManager.signOut(onDone)
    }

    fun setLanguage(language: AppLanguage) {
        _language.value = language
        val app = getApplication<Application>()
        AppPrefs.setLanguage(app, language)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { SahlNotif.refreshStickyQuickAdd(app, repository) }
            runCatching { SahlNotesWidgetProvider.refreshAllNow(app) }
            runCatching { SahlSingleNoteWidgetProvider.refreshAllNow(app) }
        }
    }

    fun openLabelsScreen() {
        _screen.value = ScreenRoute.Labels
    }

    fun openSettingsScreen() {
        _screen.value = ScreenRoute.Settings
    }

    fun returnHome() {
        _screen.value = ScreenRoute.Home
    }

    fun openNote(noteId: String) {
        _screen.value = ScreenRoute.Editor(noteId = noteId, isNewlyCreated = false)
    }

    fun createAndOpenNote(
        type: NoteType,
        autoStartVoice: Boolean = false,
        autoStartCameraOcr: Boolean = false
    ) {
        viewModelScope.launch {
            val f = _filterState.value
            val initialLabels = if (_destination.value == NavDestination.NOTES) f.labelIds else emptySet()
            val initialPinned = _destination.value == NavDestination.NOTES && SmartFilterKind.PINNED in f.smartFilters
            val initialColor = if (_destination.value == NavDestination.NOTES) f.colorFilter ?: NoteColor.DEFAULT else NoteColor.DEFAULT
            val created = withContext(Dispatchers.IO) {
                repository.createNote(
                    type = type,
                    initialColor = initialColor,
                    initialLabelIds = initialLabels,
                    initialPinned = initialPinned
                )
            }
            _screen.value = ScreenRoute.Editor(
                noteId = created.id,
                isNewlyCreated = true,
                autoStartVoice = autoStartVoice,
                autoStartCameraOcr = autoStartCameraOcr
            )
        }
    }

    fun closeEditor(noteId: String, isNewlyCreated: Boolean) {
        _unlockedNoteIds.value = _unlockedNoteIds.value - noteId
        _screen.value = ScreenRoute.Home
        if (isNewlyCreated) {
            val saveJob = pendingSaveJobs[noteId]
            viewModelScope.launch(Dispatchers.IO) {
                saveJob?.join()
                repository.deleteEmptyNoteIfUnused(noteId)
            }
        }
    }

    fun saveDraft(
        noteId: String,
        title: String,
        body: String,
        type: NoteType,
        colorKey: String,
        isPinned: Boolean,
        isArchived: Boolean,
        checklistItems: List<ChecklistItemEntity>
    ) {
        val previous = pendingSaveJobs[noteId]
        val job = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            repository.saveNoteDraft(
                noteId = noteId,
                title = title,
                body = body,
                type = type,
                colorKey = colorKey,
                isPinned = isPinned,
                isArchived = isArchived,
                checklistItems = checklistItems
            )
            val updated = repository.getNoteById(noteId)
            if (updated != null && updated.note.isPinnedToShade && !updated.note.isTrashed && !updated.note.isArchived) {
                SahlNotif.postPinnedToShade(getApplication(), updated)
            }
        }
        pendingSaveJobs[noteId] = job
        job.invokeOnCompletion { pendingSaveJobs.remove(noteId, job) }
    }

    fun setReminder(noteId: String, triggerAtMs: Long?, repeat: ReminderRepeat) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            repository.setReminder(noteId, triggerAtMs, repeat)
            if (triggerAtMs != null) {
                SahlNotif.ensureChannels(app)
                ReminderScheduler.schedule(app, noteId, triggerAtMs)
            } else {
                ReminderScheduler.cancel(app, noteId)
                SahlNotif.cancelReminder(app, noteId)
            }
        }
    }

    fun setPinnedToShade(noteId: String, pinned: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val updated = repository.setPinnedToShade(noteId, pinned)
            if (pinned && updated != null) {
                SahlNotif.postPinnedToShade(app, updated)
            } else {
                SahlNotif.cancelPinnedToShade(app, noteId)
            }
        }
    }

    /**
     * Attaches an image (or scanned/enhanced document) and automatically runs on-device ML Kit OCR
     * in the background to index extracted text into `note.ocrIndex` & Room FTS.
     */
    suspend fun attachImageFromUri(
        noteId: String,
        uri: Uri,
        scanAsDocument: Boolean = false,
        enhanceMode: DocumentEnhanceMode = DocumentEnhanceMode.CRISP_COLOR
    ): Boolean = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        val stored = if (scanAsDocument) {
            DocumentScannerHelper.scanAndSaveDocument(app, uri, enhanceMode)
        } else {
            MediaStorage.compressImageToWebP(app, uri)
        } ?: return@withContext false

        repository.addAttachment(
            NoteAttachmentEntity(
                noteId = noteId,
                kind = AttachmentKind.IMAGE,
                localPath = stored.relativePath,
                mimeType = stored.mimeType
            )
        )
        // Fire-and-forget auto-indexed OCR so searching receipts/photos works immediately
        viewModelScope.launch(Dispatchers.IO) {
            val file = MediaStorage.resolveFile(app, stored.relativePath)
            val ocr = ImageOcrHelper.extractText(app, file)
            if (ocr is OcrResult.Success && ocr.text.isNotBlank()) {
                repository.appendNoteOcrIndex(noteId, ocr.text)
            }
        }
        true
    }

    suspend fun attachSketchBitmap(noteId: String, bitmap: Bitmap): Boolean = withContext(Dispatchers.IO) {
        val app = getApplication<Application>()
        val stored = MediaStorage.saveBitmapToWebP(app, bitmap, quality = 88, prefix = "sketch")
            ?: return@withContext false
        repository.addAttachment(
            NoteAttachmentEntity(
                noteId = noteId,
                kind = AttachmentKind.IMAGE,
                localPath = stored.relativePath,
                mimeType = stored.mimeType
            )
        )
        true
    }

    fun attachVoiceClip(noteId: String, relativePath: String, durationMs: Long, markersJson: String = "[]") {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addAttachment(
                NoteAttachmentEntity(
                    noteId = noteId,
                    kind = AttachmentKind.VOICE,
                    localPath = relativePath,
                    mimeType = "audio/mp4",
                    durationMs = durationMs,
                    markersJson = markersJson
                )
            )
        }
    }

    fun updateAttachmentTranscript(attachmentId: String, transcript: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAttachmentTranscript(attachmentId, transcript)
        }
    }

    fun updateAttachmentMarkers(attachmentId: String, markersJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAttachmentMarkers(attachmentId, markersJson)
        }
    }

    fun deleteAttachment(attachmentId: String) {
        VoicePlayerController.stopIfPlaying(attachmentId)
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAttachment(attachmentId)
        }
    }

    fun togglePin(noteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.togglePin(noteId)
        }
    }

    fun setColor(noteId: String, color: NoteColor) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setColor(noteId, color)
        }
    }

    fun toggleArchive(note: NoteEntity, closeEditorIfOpen: Boolean = false) {
        val saveJob = pendingSaveJobs[note.id]
        viewModelScope.launch {
            val nextArchived = !note.isArchived
            val app = getApplication<Application>()
            withContext(Dispatchers.IO) {
                saveJob?.join()
                if (nextArchived) {
                    ReminderScheduler.cancel(app, note.id)
                    SahlNotif.cancelAllForNote(app, note.id)
                }
                repository.setArchived(note.id, nextArchived)
            }
            if (closeEditorIfOpen) {
                _screen.value = ScreenRoute.Home
            }
            if (nextArchived) {
                _snackbarEvents.send(
                    SnackbarNotice(
                        messageRes = R.string.snackbar_archived,
                        undoAction = UndoAction.Unarchive(note.id, note.isPinned),
                        durationMs = 5000L
                    )
                )
            } else {
                _snackbarEvents.send(
                    SnackbarNotice(
                        messageRes = R.string.snackbar_unarchived,
                        undoAction = null,
                        durationMs = 3000L
                    )
                )
            }
        }
    }

    fun moveToTrash(noteId: String, closeEditorIfOpen: Boolean = false) {
        val saveJob = pendingSaveJobs[noteId]
        viewModelScope.launch {
            val app = getApplication<Application>()
            val previous = withContext(Dispatchers.IO) {
                saveJob?.join()
                ReminderScheduler.cancel(app, noteId)
                SahlNotif.cancelAllForNote(app, noteId)
                repository.moveToTrash(noteId)
            }
            if (closeEditorIfOpen) {
                _screen.value = ScreenRoute.Home
            }
            if (previous != null) {
                _snackbarEvents.send(
                    SnackbarNotice(
                        messageRes = R.string.snackbar_moved_to_trash,
                        undoAction = UndoAction.RestoreTrashed(
                            noteId = previous.id,
                            wasPinned = previous.isPinned,
                            wasArchived = previous.isArchived
                        ),
                        durationMs = 5000L
                    )
                )
            }
        }
    }

    fun performUndo(action: UndoAction) {
        viewModelScope.launch(Dispatchers.IO) {
            when (action) {
                is UndoAction.RestoreTrashed -> {
                    repository.restoreFromTrash(
                        noteId = action.noteId,
                        restorePinned = action.wasPinned,
                        restoreArchived = action.wasArchived
                    )
                }
                is UndoAction.Unarchive -> {
                    repository.setArchived(action.noteId, archived = false)
                    if (action.wasPinned) {
                        repository.togglePin(action.noteId)
                    }
                }
            }
        }
    }

    fun restoreFromTrash(noteId: String, closeEditorIfOpen: Boolean = false) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.restoreFromTrash(noteId)
            }
            if (closeEditorIfOpen) {
                _screen.value = ScreenRoute.Home
            }
            _snackbarEvents.send(
                SnackbarNotice(
                    messageRes = R.string.snackbar_restored,
                    durationMs = 3000L
                )
            )
        }
    }

    fun deleteForever(noteId: String, closeEditorIfOpen: Boolean = false) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            withContext(Dispatchers.IO) {
                ReminderScheduler.cancel(app, noteId)
                SahlNotif.cancelAllForNote(app, noteId)
                repository.deleteForever(noteId)
            }
            if (closeEditorIfOpen) {
                _screen.value = ScreenRoute.Home
            }
            _snackbarEvents.send(
                SnackbarNotice(
                    messageRes = R.string.snackbar_deleted_forever,
                    durationMs = 3000L
                )
            )
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.emptyTrash()
            }
            _snackbarEvents.send(
                SnackbarNotice(
                    messageRes = R.string.snackbar_trash_emptied,
                    durationMs = 3000L
                )
            )
        }
    }

    fun createLabel(name: String, attachToNoteId: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val created = repository.createLabel(name) ?: return@launch
            if (attachToNoteId != null) {
                repository.setNoteLabelAttached(attachToNoteId, created.id, attached = true)
            }
        }
    }

    fun renameLabel(labelId: String, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameLabel(labelId, newName)
        }
    }

    fun deleteLabel(labelId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteLabel(labelId)
        }
    }

    fun toggleNoteLabel(noteId: String, labelId: String, attached: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setNoteLabelAttached(noteId, labelId, attached)
        }
    }

    suspend fun exportBackupJson(): BackupExportResult = withContext(Dispatchers.IO) {
        repository.exportBackupJson()
    }

    suspend fun importBackupJson(rawJson: String): BackupImportResult = withContext(Dispatchers.IO) {
        repository.importBackupJson(rawJson)
    }

    suspend fun importGoogleKeepBytes(bytes: ByteArray): KeepImportSummary = withContext(Dispatchers.IO) {
        val parsed = GoogleKeepImporter.parseStreamAuto(bytes)
        repository.importGoogleKeepNotes(parsed)
    }

    fun checkForUpdates() {
        if (_updaterState.value is UpdaterUiState.Checking) return
        _updaterState.value = UpdaterUiState.Checking
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                Updater.checkForUpdate(BuildConfig.VERSION_NAME)
            }
            _updaterState.value = when (result) {
                is Updater.CheckResult.UpdateAvailable -> UpdaterUiState.UpdateAvailable(result.release)
                is Updater.CheckResult.UpToDate -> UpdaterUiState.UpToDate(result.currentVersion)
                is Updater.CheckResult.Failed -> UpdaterUiState.Failed(result.reason)
            }
        }
    }

    class Factory(
        private val application: Application,
        private val repository: SahlNotesRepository,
        private val cloudSyncManager: CloudSyncManager,
        private val folderSyncManager: FolderSyncManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NotesViewModel(application, repository, cloudSyncManager, folderSyncManager) as T
    }
}
