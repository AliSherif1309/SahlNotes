package com.sahl.notes

import android.app.Application
import com.sahl.notes.data.SahlNotesDatabase
import com.sahl.notes.data.SahlNotesRepository
import com.sahl.notes.media.MediaStorage
import com.sahl.notes.notifications.ReminderScheduler
import com.sahl.notes.notifications.SahlNotif
import com.sahl.notes.sync.CloudSyncManager
import com.sahl.notes.sync.FolderSyncManager
import com.sahl.notes.ui.theme.ThmanyahFonts
import com.sahl.notes.widget.SahlNotesWidgetProvider
import com.sahl.notes.widget.SahlSingleNoteWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SahlNotesApp : Application() {
    val database: SahlNotesDatabase by lazy { SahlNotesDatabase.getInstance(this) }
    val repository: SahlNotesRepository by lazy {
        SahlNotesRepository(
            database = database,
            onDeleteMediaPaths = { paths -> MediaStorage.deleteRelativePaths(this, paths) }
        )
    }
    val cloudSyncManager: CloudSyncManager by lazy {
        CloudSyncManager(this, repository)
    }
    val folderSyncManager: FolderSyncManager by lazy {
        FolderSyncManager(this, repository)
    }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        runCatching { SahlNotif.ensureChannels(this) }
        repository.addLocalMutationListener {
            cloudSyncManager.onLocalWrite()
            folderSyncManager.scheduleExport()
        }
        repository.addSurfaceRefreshListener {
            appScope.launch {
                runCatching { SahlNotif.refreshStickyQuickAdd(this@SahlNotesApp, repository) }
                runCatching { SahlNotesWidgetProvider.refreshAllNow(this@SahlNotesApp) }
                runCatching { SahlSingleNoteWidgetProvider.refreshAllNow(this@SahlNotesApp) }
            }
        }
        cloudSyncManager.install(this)
        appScope.launch {
            runCatching { ThmanyahFonts.warmUp(this@SahlNotesApp) }
            runCatching { repository.ensureFtsIndexPopulated() }
            runCatching { repository.purgeExpiredTrash() }
            runCatching { ReminderScheduler.rescheduleAll(this@SahlNotesApp, repository) }
            runCatching { SahlNotesWidgetProvider.refreshAllNow(this@SahlNotesApp) }
            runCatching { SahlSingleNoteWidgetProvider.refreshAllNow(this@SahlNotesApp) }
        }
    }
}
