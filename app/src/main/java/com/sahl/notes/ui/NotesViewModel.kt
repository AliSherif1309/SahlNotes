package com.sahl.notes.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sahl.notes.BuildConfig
import com.sahl.notes.data.AppLanguage
import com.sahl.notes.data.AppPrefs
import com.sahl.notes.data.AttachmentKind
import com.sahl.notes.data.BackupExportResult
import com.sahl.notes.data.BackupImportResult
import com.sahl.notes.data.ChecklistItemEntity
import com.sahl.notes.data.LabelEntity
import com.sahl.notes.data.NoteAttachmentEntity
import com.sahl.notes.data.NoteColor
import com.sahl.notes.data.NoteEntity
import com.sahl.notes.data.NoteRevisionEntity
import com.sahl.notes.data.NoteType
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.ReminderRepeat
import com.sahl.notes.data.SahlNotesRepository
import com.sahl.notes.data.Updater
import com.sahl.notes.domain.ArabicSearchNormalizer
import com.sahl.notes.domain.GoogleKeepImporter
import com.sahl.notes.domain.KeepImportSummary
import com.sahl.notes.domain.NoteTemplates
import com.sahl.notes.domain.RichNoteParser
import com.sahl.notes.domain.TemplateId
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.media.VoicePlayerController
import com.sahl.notes.notifications.ReminderScheduler
import com.sahl.notes.notifications.SahlNotif
import com.sahl.notes.sync.CloudSyncManager
import com.sahl.notes.sync.CloudSyncStatus
import com.sahl.notes.widget.SahlNotesWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class NavDestination {
    NOTES,
    ARCHIVE,
    TRASH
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
        val autoStartVoice: Boolean = false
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
    val filter: NotesFilter = NotesFilter.All,
    val searchQuery: String = "",
    val isGridView: Boolean = true,
    val gentleRemembranceEnabled: Boolean = true,
    val labels: List<LabelEntity> = emptyList(),
    val pinnedNotes: List<NoteWithDetails> = emptyList(),
    val otherNotes: List<NoteWithDetails> = emptyList(),
    val allDisplayedNotes: List<NoteWithDetails> = emptyList(),
    val totalActiveNoteCount: Int = 0
)

class NotesViewModel(
    application: Application,
    private val repository: SahlNotesRepository,
    private val cloudSyncManager: CloudSyncManager
) : AndroidViewModel(application) {

    private val _destination = MutableStateFlow(NavDestination.NOTES)
    private val _filter = MutableStateFlow<NotesFilter>(NotesFilter.All)
    private val _searchQuery = MutableStateFlow("")
    private val _isGridView = MutableStateFlow(AppPrefs.isGridView(application))
    private val _gentleRemembrance = MutableStateFlow(AppPrefs.isGentleRemembranceEnabled(application))
    private val _stickyQuickAdd = MutableStateFlow(AppPrefs.isStickyQuickAddEnabled(application))
    private val _language = MutableStateFlow(AppPrefs.getLanguage(application))
    private val _screen = MutableStateFlow<ScreenRoute>(ScreenRoute.Home)
    private val _updaterState = MutableStateFlow<UpdaterUiState>(UpdaterUiState.Idle)
    private val _snackbarEvents = Channel<SnackbarNotice>(Channel.BUFFERED)
    private val _unlockedNoteIds = MutableStateFlow<Set<String>>(emptySet())

    val screen: StateFlow<ScreenRoute> = _screen.asStateFlow()
    val language: StateFlow<AppLanguage> = _language.asStateFlow()
    val gentleRemembranceEnabled: StateFlow<Boolean> = _gentleRemembrance.asStateFlow()
    val stickyQuickAddEnabled: StateFlow<Boolean> = _stickyQuickAdd.asStateFlow()
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = cloudSyncManager.status
    val updaterState: StateFlow<UpdaterUiState> = _updaterState.asStateFlow()
    val snackbarEvents: Flow<SnackbarNotice> = _snackbarEvents.receiveAsFlow()

    val labels: StateFlow<List<LabelEntity>> = repository.observeLabels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private data class NavParams(
        val destination: NavDestination,
        val filter: NotesFilter,
        val query: String,
        val isGrid: Boolean,
        val gentleRemembrance: Boolean
    )

    private val navParamsFlow = combine(
        _destination,
        _filter,
        _searchQuery,
        _isGridView,
        _gentleRemembrance
    ) { dest, filter, query, isGrid, gentle ->
        NavParams(dest, filter, query, isGrid, gentle)
    }

    val homeState: StateFlow<HomeUiState> = combine(
        repository.observeActiveNotes(),
        repository.observeArchivedNotes(),
        repository.observeTrashedNotes(),
        labels,
        navParamsFlow
    ) { active, archived, trashed, allLabels, params ->
        val validFilter = when (val f = params.filter) {
            is NotesFilter.Label -> if (allLabels.any { it.id == f.labelId }) f else NotesFilter.All
            else -> f
        }

        val source = when (params.destination) {
            NavDestination.NOTES -> active
            NavDestination.ARCHIVE -> archived
            NavDestination.TRASH -> trashed
        }

        val filteredByChip = if (params.destination == NavDestination.NOTES) {
            when (validFilter) {
                NotesFilter.All -> source
                NotesFilter.Pinned -> source.filter { it.note.isPinned }
                NotesFilter.Checklists -> source.filter { it.note.type == NoteType.CHECKLIST }
                NotesFilter.Voice -> source.filter { it.voiceAttachments.isNotEmpty() }
                NotesFilter.Images -> source.filter { it.imageAttachments.isNotEmpty() }
                NotesFilter.Reminders -> source.filter { it.note.reminderAtMs != null }
                NotesFilter.Locked -> source.filter { it.note.isLocked }
                is NotesFilter.Hashtag -> source.filter { ArabicSearchNormalizer.matchesHashtag(it, validFilter.tag) }
                is NotesFilter.Label -> source.filter { note ->
                    note.activeLabels.any { it.id == validFilter.labelId }
                }
            }
        } else {
            source
        }

        val searched = if (params.query.isBlank()) {
            filteredByChip
        } else {
            filteredByChip.filter { ArabicSearchNormalizer.matchesNote(it, params.query) }
        }

        val pinned = if (params.destination == NavDestination.NOTES && validFilter != NotesFilter.Pinned) {
            searched.filter { it.note.isPinned }
        } else {
            emptyList()
        }
        val others = if (params.destination == NavDestination.NOTES && validFilter != NotesFilter.Pinned) {
            searched.filter { !it.note.isPinned }
        } else {
            searched
        }

        HomeUiState(
            destination = params.destination,
            filter = validFilter,
            searchQuery = params.query,
            isGridView = params.isGrid,
            gentleRemembranceEnabled = params.gentleRemembrance,
            labels = allLabels,
            pinnedNotes = pinned,
            otherNotes = others,
            allDisplayedNotes = searched,
            totalActiveNoteCount = active.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun observeNote(noteId: String): Flow<NoteWithDetails?> = repository.observeNoteById(noteId)

    fun observeRevisions(noteId: String): Flow<List<NoteRevisionEntity>> = repository.observeRevisions(noteId)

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
        _filter.value = NotesFilter.Hashtag(clean)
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
            _screen.value = ScreenRoute.Editor(
                noteId = created.id,
                isNewlyCreated = false
            )
        }
    }

    fun createAndOpenTitledNote(initialTitle: String) {
        viewModelScope.launch {
            val created = withContext(Dispatchers.IO) {
                repository.createNote(
                    type = NoteType.TEXT,
                    initialTitle = initialTitle.trim()
                )
            }
            _screen.value = ScreenRoute.Editor(
                noteId = created.id,
                isNewlyCreated = false
            )
        }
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
            _filter.value = NotesFilter.All
        }
        if (destination == NavDestination.TRASH) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.purgeExpiredTrash()
            }
        }
        _screen.value = ScreenRoute.Home
    }

    fun selectFilter(filter: NotesFilter) {
        _destination.value = NavDestination.NOTES
        _filter.value = filter
        _screen.value = ScreenRoute.Home
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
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

    fun createAndOpenNote(type: NoteType, autoStartVoice: Boolean = false) {
        viewModelScope.launch {
            val currentFilter = _filter.value
            val initialLabels = if (_destination.value == NavDestination.NOTES && currentFilter is NotesFilter.Label) {
                setOf(currentFilter.labelId)
            } else {
                emptySet()
            }
            val initialPinned = _destination.value == NavDestination.NOTES && currentFilter == NotesFilter.Pinned
            val created = withContext(Dispatchers.IO) {
                repository.createNote(
                    type = type,
                    initialLabelIds = initialLabels,
                    initialPinned = initialPinned
                )
            }
            _screen.value = ScreenRoute.Editor(
                noteId = created.id,
                isNewlyCreated = true,
                autoStartVoice = autoStartVoice
            )
        }
    }

    fun closeEditor(noteId: String, isNewlyCreated: Boolean) {
        _unlockedNoteIds.value = _unlockedNoteIds.value - noteId
        _screen.value = ScreenRoute.Home
        if (isNewlyCreated) {
            viewModelScope.launch(Dispatchers.IO) {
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
        viewModelScope.launch(Dispatchers.IO) {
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
            // Keep pinned shade notification text synced in real time when editing a pinned note
            val updated = repository.getNoteById(noteId)
            if (updated != null && updated.note.isPinnedToShade && !updated.note.isTrashed && !updated.note.isArchived) {
                SahlNotif.postPinnedToShade(getApplication(), updated)
            }
        }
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

    suspend fun attachImageFromUri(noteId: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val stored = MediaStorage.compressImageToWebP(getApplication(), uri) ?: return@withContext false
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

    fun attachVoiceClip(noteId: String, relativePath: String, durationMs: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addAttachment(
                NoteAttachmentEntity(
                    noteId = noteId,
                    kind = AttachmentKind.VOICE,
                    localPath = relativePath,
                    mimeType = "audio/mp4",
                    durationMs = durationMs
                )
            )
        }
    }

    fun updateAttachmentTranscript(attachmentId: String, transcript: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateAttachmentTranscript(attachmentId, transcript)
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
        viewModelScope.launch {
            val nextArchived = !note.isArchived
            val app = getApplication<Application>()
            withContext(Dispatchers.IO) {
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
                        messageRes = com.sahl.notes.R.string.snackbar_archived,
                        undoAction = UndoAction.Unarchive(note.id, note.isPinned),
                        durationMs = 5000L
                    )
                )
            } else {
                _snackbarEvents.send(
                    SnackbarNotice(
                        messageRes = com.sahl.notes.R.string.snackbar_unarchived,
                        undoAction = null,
                        durationMs = 3000L
                    )
                )
            }
        }
    }

    fun moveToTrash(noteId: String, closeEditorIfOpen: Boolean = false) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val previous = withContext(Dispatchers.IO) {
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
                        messageRes = com.sahl.notes.R.string.snackbar_moved_to_trash,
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
                    messageRes = com.sahl.notes.R.string.snackbar_restored,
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
                    messageRes = com.sahl.notes.R.string.snackbar_deleted_forever,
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
                    messageRes = com.sahl.notes.R.string.snackbar_trash_emptied,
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
        private val cloudSyncManager: CloudSyncManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            NotesViewModel(application, repository, cloudSyncManager) as T
    }
}
