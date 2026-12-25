package com.sahl.notes.sync

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.util.Log
import com.sahl.notes.data.SahlNotesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.security.SecureRandom

enum class FolderSyncState {
    NEVER,
    OK,
    SYNCING,
    ERROR,
    NO_ACCESS
}

data class FolderSyncStatus(
    val isConnected: Boolean = false,
    val folderLabel: String = "",
    val state: FolderSyncState = FolderSyncState.NEVER,
    val lastSyncAtMs: Long = 0L,
    val peerFileCount: Int = 0
)

/**
 * SAF glue for zero-account per-device Local Folder Sync (Syncthing / Nextcloud / Sahl Sync),
 * mirroring `SahlTasks/FolderSyncManager.kt`.
 */
class FolderSyncManager(
    context: Context,
    private val repository: SahlNotesRepository
) {
    companion object {
        const val ACTION_FOLDER_CHANGED = "com.sahl.sync.ACTION_FOLDER_CHANGED"
        const val EXTRA_FOLDER_URI = "folder_uri"
        const val SAHL_SYNC_PACKAGE = "com.aly.sahlsync"
        private const val SAHL_SYNC_RECEIVER = "com.aly.sahlsync.FolderChangedReceiver"
        private const val SAHL_UNION_PERMISSION = "com.sahl.permission.UNION"
        const val DEBOUNCE_MS = 1500L
        private const val PREFS = "sahl_notes_folder_sync"
        private const val MAX_FILE_BYTES = 32 * 1024 * 1024

        fun newDeviceId(): String {
            val alphabet = "abcdefghijkmnpqrstuvwxyz23456789"
            val r = SecureRandom()
            return (1..10).map { alphabet[r.nextInt(alphabet.length)] }.joinToString("")
        }
    }

    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val main = Handler(Looper.getMainLooper())
    private val exportRunnable = Runnable { exportNow() }

    private val _status = MutableStateFlow(readStatus())
    val status: StateFlow<FolderSyncStatus> = _status.asStateFlow()

    val deviceId: String
        get() = prefs.getString("device_id", null)
            ?: newDeviceId().also { prefs.edit().putString("device_id", it).apply() }

    val folderUri: Uri?
        get() = prefs.getString("folder_uri", null)?.let { runCatching { Uri.parse(it) }.getOrNull() }

    val isConnected: Boolean get() = folderUri != null

    fun pickFolderIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(
        Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
            Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
    )

    fun onFolderPicked(uri: Uri): Boolean = try {
        app.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        val label = runCatching {
            DocumentsContract.getTreeDocumentId(uri).substringAfter(':').ifBlank { uri.lastPathSegment.orEmpty() }
        }.getOrDefault(uri.lastPathSegment.orEmpty())
        prefs.edit()
            .putString("folder_uri", uri.toString())
            .putString("folder_label", label)
            .apply()
        _status.value = readStatus()
        syncNow()
        true
    } catch (e: Exception) {
        Log.w("SahlNotes", "Cannot persist folder permission", e)
        false
    }

    fun disconnect() {
        main.removeCallbacks(exportRunnable)
        folderUri?.let { uri ->
            runCatching {
                app.contentResolver.releasePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        prefs.edit()
            .remove("folder_uri")
            .remove("folder_label")
            .putString("last_status", FolderSyncState.NEVER.name)
            .putLong("last_sync_at", 0L)
            .putInt("last_files", 0)
            .apply()
        _status.value = readStatus()
    }

    fun scheduleExport() {
        if (!isConnected) return
        main.removeCallbacks(exportRunnable)
        main.postDelayed(exportRunnable, DEBOUNCE_MS)
    }

    private fun exportNow() {
        val tree = folderUri ?: return
        scope.launch {
            runCatching {
                val snapshot = FolderSyncEngine.Snapshot(
                    deviceId = deviceId,
                    exportedAtMs = System.currentTimeMillis(),
                    labels = repository.getAllLabelsForSync(),
                    notes = repository.getAllNotesForSync()
                )
                val ok = writeOwnFile(tree, FolderSyncEngine.toJson(snapshot))
                if (ok) {
                    broadcastChanged(tree)
                }
            }
        }
    }

    fun syncNow(onDone: (changed: Boolean, ok: Boolean) -> Unit = { _, _ -> }) {
        val tree = folderUri
        if (tree == null) {
            onDone(false, false)
            return
        }
        main.removeCallbacks(exportRunnable)
        _status.value = _status.value.copy(state = FolderSyncState.SYNCING)
        scope.launch {
            try {
                val files = listFiles(tree)
                if (files == null) {
                    persistResult(FolderSyncState.NO_ACCESS, 0, updateTime = false)
                    main.post { onDone(false, false) }
                    return@launch
                }
                val remotes = files.mapNotNull { (name, doc) ->
                    if (FolderSyncEngine.deviceIdFromFileName(name) == null) null
                    else readText(doc)?.let { FolderSyncEngine.parseOrNull(it) }
                }
                val nowMs = System.currentTimeMillis()
                val lastSyncAt = prefs.getLong("last_sync_at", 0L)
                val local = FolderSyncEngine.Snapshot(
                    deviceId = deviceId,
                    exportedAtMs = nowMs,
                    labels = repository.getAllLabelsForSync(),
                    notes = repository.getAllNotesForSync()
                )
                val result = FolderSyncEngine.merge(
                    local = local,
                    remotes = remotes,
                    lastSyncAtMs = lastSyncAt,
                    nowMs = nowMs
                )
                if (result.changed) {
                    repository.applyCloudMergePlan(
                        CloudSyncEngine.NoteSyncMergePlan(
                            labelsToSaveLocally = result.changedLabels,
                            notesToSaveLocally = result.changedNotes
                        )
                    )
                }
                if (result.conflicts.isNotEmpty()) {
                    repository.recordSyncConflicts(result.conflicts)
                }
                val wrote = writeOwnFile(tree, FolderSyncEngine.toJson(result.merged))
                val state = if (wrote) FolderSyncState.OK else FolderSyncState.ERROR
                persistResult(state, remotes.size, updateTime = wrote)
                if (wrote) broadcastChanged(tree)
                main.post { onDone(result.changed, wrote) }
            } catch (e: Exception) {
                Log.w("SahlNotes", "Folder sync error", e)
                persistResult(FolderSyncState.ERROR, 0, updateTime = false)
                main.post { onDone(false, false) }
            }
        }
    }

    private fun readStatus(): FolderSyncStatus {
        val uri = folderUri
        val state = runCatching {
            FolderSyncState.valueOf(prefs.getString("last_status", FolderSyncState.NEVER.name)!!)
        }.getOrDefault(FolderSyncState.NEVER)
        return FolderSyncStatus(
            isConnected = uri != null,
            folderLabel = prefs.getString("folder_label", "").orEmpty(),
            state = state,
            lastSyncAtMs = prefs.getLong("last_sync_at", 0L),
            peerFileCount = prefs.getInt("last_files", 0)
        )
    }

    private fun persistResult(state: FolderSyncState, peerCount: Int, updateTime: Boolean) {
        prefs.edit().apply {
            putString("last_status", state.name)
            putInt("last_files", peerCount)
            if (updateTime) putLong("last_sync_at", System.currentTimeMillis())
        }.apply()
        _status.value = readStatus()
    }

    private fun treeDocUri(tree: Uri): Uri =
        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    private fun listFiles(tree: Uri): List<Pair<String, Uri>>? = try {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val cols = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        app.contentResolver.query(children, cols, null, null, null)?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    val name = c.getString(1) ?: continue
                    add(name to DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)))
                }
            }
        }
    } catch (e: Exception) {
        Log.w("SahlNotes", "Cannot list sync folder", e)
        null
    }

    private fun readText(doc: Uri): String? = try {
        app.contentResolver.openInputStream(doc)?.use { input ->
            val bytes = input.readBytes()
            if (bytes.size > MAX_FILE_BYTES) null else String(bytes, Charsets.UTF_8)
        }
    } catch (_: Exception) {
        null
    }

    private fun writeOwnFile(tree: Uri, json: String): Boolean = try {
        val name = FolderSyncEngine.fileNameFor(deviceId)
        val existing = listFiles(tree)?.firstOrNull { it.first == name }?.second
        val doc = existing ?: DocumentsContract.createDocument(
            app.contentResolver,
            treeDocUri(tree),
            "application/json",
            name
        )
        if (doc == null) false
        else {
            app.contentResolver.openOutputStream(doc, "wt")?.use {
                it.write(json.toByteArray(Charsets.UTF_8))
            } != null
        }
    } catch (e: Exception) {
        Log.w("SahlNotes", "Cannot write own sync file", e)
        false
    }

    private fun broadcastChanged(tree: Uri) {
        runCatching {
            app.sendBroadcast(
                Intent(ACTION_FOLDER_CHANGED)
                    .setComponent(ComponentName(SAHL_SYNC_PACKAGE, SAHL_SYNC_RECEIVER))
                    .putExtra(EXTRA_FOLDER_URI, tree.toString()),
                SAHL_UNION_PERMISSION
            )
        }
    }
}
