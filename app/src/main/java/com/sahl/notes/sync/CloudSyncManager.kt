package com.sahl.notes.sync

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CredentialManagerCallback
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Tasks
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.sahl.notes.R
import com.sahl.notes.data.SahlNotesRepository
import com.sahl.notes.notifications.ReminderScheduler
import com.sahl.notes.notifications.SahlNotif
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

data class CloudAccountInfo(
    val uid: String,
    val displayName: String,
    val email: String
)

enum class CloudSyncState {
    SIGNED_OUT,
    SYNCING,
    SYNCED,
    OFFLINE,
    ERROR
}

data class CloudSyncStatus(
    val account: CloudAccountInfo? = null,
    val state: CloudSyncState = CloudSyncState.SIGNED_OUT,
    val lastSyncedAtMs: Long = 0L,
    val lastError: String? = null,
    val isSigningIn: Boolean = false
)

/**
 * Optional, offline-first Firebase Auth (Google Sign-In via AndroidX Credential Manager) +
 * real-time Firestore bidirectional sync manager for SahlNotes.
 *
 * - Room remains the instant local source of truth; the app stays 100% usable offline when signed out.
 * - Syncs `users/{uid}/notes/{noteId}` and `users/{uid}/labels/{labelId}` via [CloudSyncEngine]
 *   using Last-Write-Wins (`updatedAtMs`) and `deleted` tombstones.
 */
class CloudSyncManager(
    private val app: Context,
    private val repository: SahlNotesRepository
) {
    companion object {
        private const val TAG = "SahlNotesCloudSync"
        private const val PREFS = "sahl_notes_cloud_sync"
        private const val KEY_LAST_SYNC_AT = "last_sync_at"
        private const val PUSH_DEBOUNCE_MS = 200L
        private const val BACKGROUND_DETACH_MS = 5_000L
        private const val MAX_BATCH_OPS = 450
    }

    private data class SyncedStamp(val updatedAtMs: Long, val deleted: Boolean, val signature: Int)

    private val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val credentialExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "sahl-notes-auth").apply { isDaemon = true }
    }

    private val lifecycleInstalled = AtomicBoolean(false)
    private val networkRegistered = AtomicBoolean(false)
    private val firestoreConfigured = AtomicBoolean(false)
    private val listenersAttached = AtomicBoolean(false)
    private val fullSyncInFlight = AtomicBoolean(false)

    private var startedActivities = 0
    private var attachedUid: String? = null
    private var notesReg: ListenerRegistration? = null
    private var labelsReg: ListenerRegistration? = null

    private val pushedNotes = ConcurrentHashMap<String, SyncedStamp>()
    private val pushedLabels = ConcurrentHashMap<String, SyncedStamp>()
    private val pendingNoteLabelIds = ConcurrentHashMap<String, List<String>>()

    @Volatile
    private var initialSyncComplete = false

    private val _status = MutableStateFlow(
        CloudSyncStatus(
            account = null,
            state = CloudSyncState.SIGNED_OUT,
            lastSyncedAtMs = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
        )
    )
    val status: StateFlow<CloudSyncStatus> = _status.asStateFlow()

    private val pushRunnable = Runnable { pushLocalChangesNow() }
    private val detachRunnable = Runnable {
        if (startedActivities <= 0) stopRealtimeSync()
    }

    fun install(application: Application) {
        if (Build.FINGERPRINT == "robolectric") return
        runCatching {
            ensureLifecycleRegistered(application)
            refreshAccountSnapshot()
        }.onFailure { Log.w(TAG, "Could not install cloud sync lifecycle", it) }
    }

    private fun firebaseAuthOrNull(): FirebaseAuth? = runCatching {
        if (Build.FINGERPRINT == "robolectric") return null
        if (FirebaseApp.getApps(app).isEmpty()) {
            FirebaseApp.initializeApp(app) ?: return null
        }
        FirebaseAuth.getInstance()
    }.getOrNull()

    private fun firestoreOrNull(): FirebaseFirestore? = runCatching {
        if (Build.FINGERPRINT == "robolectric") return null
        if (FirebaseApp.getApps(app).isEmpty()) {
            FirebaseApp.initializeApp(app) ?: return null
        }
        val db = FirebaseFirestore.getInstance()
        if (firestoreConfigured.compareAndSet(false, true)) {
            runCatching {
                db.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(
                        persistentCacheSettings {
                            setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                        }
                    )
                }
            }.onFailure { Log.d(TAG, "Firestore settings already initialized: ${it.message}") }
        }
        db
    }.getOrNull()

    val currentAccount: CloudAccountInfo?
        get() {
            val user = firebaseAuthOrNull()?.currentUser ?: return null
            val email = user.email.orEmpty()
            val name = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@')
            return CloudAccountInfo(user.uid, name, email)
        }

    val isSignedIn: Boolean
        get() = currentAccount != null

    fun isOnline(): Boolean = runCatching {
        val cm = app.getSystemService(ConnectivityManager::class.java) ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)

    private fun refreshAccountSnapshot() {
        val acct = currentAccount
        val lastSync = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
        if (acct == null) {
            _status.value = CloudSyncStatus(
                account = null,
                state = CloudSyncState.SIGNED_OUT,
                lastSyncedAtMs = lastSync
            )
        } else {
            val currentState = _status.value.state
            val nextState = if (currentState == CloudSyncState.SIGNED_OUT) {
                if (isOnline()) CloudSyncState.SYNCED else CloudSyncState.OFFLINE
            } else {
                currentState
            }
            _status.value = _status.value.copy(
                account = acct,
                state = nextState,
                lastSyncedAtMs = lastSync
            )
        }
    }

    private fun updateState(state: CloudSyncState, error: String? = null, isSigningIn: Boolean? = null) {
        val acct = currentAccount
        val lastSync = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
        _status.value = _status.value.copy(
            account = acct,
            state = if (acct == null) CloudSyncState.SIGNED_OUT else state,
            lastSyncedAtMs = lastSync,
            lastError = error,
            isSigningIn = isSigningIn ?: _status.value.isSigningIn
        )
    }

    private fun markSynced() {
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST_SYNC_AT, now).apply()
        _status.value = _status.value.copy(
            account = currentAccount,
            state = if (currentAccount == null) CloudSyncState.SIGNED_OUT else CloudSyncState.SYNCED,
            lastSyncedAtMs = now,
            lastError = null,
            isSigningIn = false
        )
    }

    // ------------------------------------------------------------------ lifecycle & connectivity

    private fun ensureLifecycleRegistered(application: Application) {
        if (!lifecycleInstalled.compareAndSet(false, true)) return
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivities++
                main.removeCallbacks(detachRunnable)
                if (startedActivities == 1) onForeground()
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivities = (startedActivities - 1).coerceAtLeast(0)
                if (startedActivities == 0) {
                    main.removeCallbacks(detachRunnable)
                    main.postDelayed(detachRunnable, BACKGROUND_DETACH_MS)
                }
            }

            override fun onActivityCreated(a: Activity, b: Bundle?) {}
            override fun onActivityResumed(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
        registerNetworkCallback()
    }

    private fun registerNetworkCallback() {
        if (Build.FINGERPRINT == "robolectric") return
        if (!networkRegistered.compareAndSet(false, true)) return
        runCatching {
            val cm = app.getSystemService(ConnectivityManager::class.java) ?: return
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    if (!isSignedIn) return
                    if (_status.value.state == CloudSyncState.OFFLINE) {
                        updateState(CloudSyncState.SYNCING)
                    }
                    if (startedActivities > 0) {
                        main.post {
                            startRealtimeSync()
                            syncNow()
                        }
                    }
                }

                override fun onLost(network: Network) {
                    if (!isSignedIn) return
                    if (!isOnline()) updateState(CloudSyncState.OFFLINE)
                }
            })
        }.onFailure { Log.w(TAG, "Network callback registration failed", it) }
    }

    fun onForeground() {
        val account = currentAccount
        if (account == null) {
            updateState(CloudSyncState.SIGNED_OUT)
            return
        }
        if (!isOnline()) {
            updateState(CloudSyncState.OFFLINE)
        }
        startRealtimeSync()
        if (!initialSyncComplete) {
            syncNow()
        } else {
            onLocalWrite()
        }
    }

    // ------------------------------------------------------------------ Google Sign-In & Sign-Out

    fun signInWithGoogle(activity: Activity, onComplete: (ok: Boolean, errorMessage: String?) -> Unit) {
        val auth = firebaseAuthOrNull()
        if (auth == null) {
            main.post { onComplete(false, activity.getString(R.string.cloud_sync_unavailable)) }
            return
        }
        val webClientIdRes = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
        val webClientId = if (webClientIdRes != 0) activity.getString(webClientIdRes) else ""
        if (webClientId.isBlank()) {
            main.post { onComplete(false, activity.getString(R.string.cloud_sync_unavailable)) }
            return
        }

        _status.value = _status.value.copy(isSigningIn = true, lastError = null)
        val credentialManager = CredentialManager.create(activity)
        val signInOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val primaryRequest = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        requestCredential(activity, credentialManager, primaryRequest, allowFallback = true, webClientId = webClientId) { idToken, error ->
            if (idToken == null) {
                _status.value = _status.value.copy(isSigningIn = false, lastError = error)
                main.post { onComplete(false, error) }
                return@requestCredential
            }
            val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
            auth.signInWithCredential(firebaseCredential)
                .addOnSuccessListener {
                    (app as? Application)?.let { ensureLifecycleRegistered(it) }
                    resetSyncTracking()
                    updateState(
                        state = if (isOnline()) CloudSyncState.SYNCING else CloudSyncState.OFFLINE,
                        error = null,
                        isSigningIn = false
                    )
                    startRealtimeSync()
                    syncNow { _, _ -> }
                    main.post { onComplete(true, null) }
                }
                .addOnFailureListener { ex ->
                    Log.w(TAG, "Firebase auth signInWithCredential failed", ex)
                    val msg = ex.localizedMessage ?: activity.getString(R.string.cloud_sync_auth_failed)
                    _status.value = _status.value.copy(isSigningIn = false, lastError = msg)
                    main.post { onComplete(false, msg) }
                }
        }
    }

    private fun requestCredential(
        activity: Activity,
        credentialManager: CredentialManager,
        request: GetCredentialRequest,
        allowFallback: Boolean,
        webClientId: String,
        callback: (idToken: String?, errorMessage: String?) -> Unit
    ) {
        credentialManager.getCredentialAsync(
            activity,
            request,
            null,
            credentialExecutor,
            object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                override fun onResult(result: GetCredentialResponse) {
                    val credential = result.credential
                    if (credential is CustomCredential &&
                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {
                        val token = runCatching { GoogleIdTokenCredential.createFrom(credential.data).idToken }.getOrNull()
                        if (!token.isNullOrBlank()) {
                            callback(token, null)
                            return
                        }
                    }
                    callback(null, activity.getString(R.string.cloud_sync_auth_failed))
                }

                override fun onError(e: GetCredentialException) {
                    if (e is GetCredentialCancellationException) {
                        callback(null, null)
                        return
                    }
                    if (allowFallback && e is NoCredentialException) {
                        val fallbackOption = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(webClientId)
                            .setAutoSelectEnabled(false)
                            .build()
                        val fallbackRequest = GetCredentialRequest.Builder()
                            .addCredentialOption(fallbackOption)
                            .build()
                        requestCredential(activity, credentialManager, fallbackRequest, false, webClientId, callback)
                        return
                    }
                    Log.w(TAG, "Credential Manager sign-in failed", e)
                    callback(null, e.localizedMessage ?: activity.getString(R.string.cloud_sync_auth_failed))
                }
            }
        )
    }

    fun signOut(onDone: () -> Unit = {}) {
        main.removeCallbacks(pushRunnable)
        main.removeCallbacks(detachRunnable)
        stopRealtimeSync()
        resetSyncTracking()
        runCatching { firebaseAuthOrNull()?.signOut() }
        runCatching {
            CredentialManager.create(app).clearCredentialStateAsync(
                ClearCredentialStateRequest(),
                null,
                credentialExecutor,
                object : CredentialManagerCallback<Void?, ClearCredentialException> {
                    override fun onResult(result: Void?) {}
                    override fun onError(e: ClearCredentialException) {
                        Log.d(TAG, "Clear credential state ignored: ${e.message}")
                    }
                }
            )
        }
        prefs.edit().remove(KEY_LAST_SYNC_AT).apply()
        _status.value = CloudSyncStatus(
            account = null,
            state = CloudSyncState.SIGNED_OUT,
            lastSyncedAtMs = 0L,
            lastError = null,
            isSigningIn = false
        )
        main.post { onDone() }
    }

    private fun resetSyncTracking() {
        pushedNotes.clear()
        pushedLabels.clear()
        pendingNoteLabelIds.clear()
        initialSyncComplete = false
    }

    // ------------------------------------------------------------------ real-time snapshot listeners

    fun startRealtimeSync() {
        val account = currentAccount ?: return
        val fs = firestoreOrNull() ?: return
        if (listenersAttached.get() && attachedUid == account.uid) return
        stopRealtimeSync()
        attachedUid = account.uid
        listenersAttached.set(true)

        val userDoc = fs.collection(CloudSyncEngine.COLLECTION_USERS).document(account.uid)
        labelsReg = userDoc.collection(CloudSyncEngine.COLLECTION_LABELS)
            .addSnapshotListener { snap, err ->
                handleCollectionSnapshot(CloudSyncEngine.COLLECTION_LABELS, snap, err)
            }
        notesReg = userDoc.collection(CloudSyncEngine.COLLECTION_NOTES)
            .addSnapshotListener { snap, err ->
                handleCollectionSnapshot(CloudSyncEngine.COLLECTION_NOTES, snap, err)
            }
    }

    fun stopRealtimeSync() {
        notesReg?.remove()
        notesReg = null
        labelsReg?.remove()
        labelsReg = null
        attachedUid = null
        listenersAttached.set(false)
    }

    private fun handleCollectionSnapshot(
        collection: String,
        snapshot: QuerySnapshot?,
        error: FirebaseFirestoreException?
    ) {
        if (!isSignedIn) return
        if (error != null) {
            Log.w(TAG, "Snapshot listener error ($collection)", error)
            if (error.code == FirebaseFirestoreException.Code.UNAVAILABLE || !isOnline()) {
                updateState(CloudSyncState.OFFLINE)
            } else {
                updateState(CloudSyncState.ERROR, error.localizedMessage)
            }
            return
        }
        if (snapshot == null) return

        val fromCache = snapshot.metadata.isFromCache
        val changes = snapshot.documentChanges
        if (changes.isEmpty()) {
            if (!fromCache) markSynced() else if (!isOnline()) updateState(CloudSyncState.OFFLINE)
            return
        }

        val remoteNotes = mutableListOf<CloudSyncEngine.RemoteNote>()
        val remoteLabels = mutableListOf<CloudSyncEngine.RemoteLabel>()
        val now = System.currentTimeMillis()

        for (change in changes) {
            val doc = change.document
            val docId = doc.id
            if (change.type == DocumentChange.Type.REMOVED) {
                if (fromCache) continue
                when (collection) {
                    CloudSyncEngine.COLLECTION_NOTES -> remoteNotes.add(
                        CloudSyncEngine.RemoteNote(id = docId, updatedAtMs = now, deleted = true)
                    )
                    CloudSyncEngine.COLLECTION_LABELS -> remoteLabels.add(
                        CloudSyncEngine.RemoteLabel(id = docId, updatedAtMs = now, deleted = true)
                    )
                }
                continue
            }
            val normalized = normalizeFirestoreMap(doc.data)
            when (collection) {
                CloudSyncEngine.COLLECTION_NOTES -> CloudSyncEngine.parseRemoteNote(docId, normalized)?.let {
                    remoteNotes.add(it)
                }
                CloudSyncEngine.COLLECTION_LABELS -> CloudSyncEngine.parseRemoteLabel(docId, normalized)?.let {
                    remoteLabels.add(it)
                }
            }
        }

        if (remoteNotes.isEmpty() && remoteLabels.isEmpty()) {
            if (!fromCache) markSynced() else if (!isOnline()) updateState(CloudSyncState.OFFLINE)
            return
        }

        syncScope.launch {
            runCatching {
                val localNotes = repository.getAllNotesForSync()
                val localLabels = repository.getAllLabelsForSync()
                val plan = CloudSyncEngine.merge(
                    localNotes = localNotes,
                    localLabels = localLabels,
                    remoteNotes = remoteNotes,
                    remoteLabels = remoteLabels,
                    pushAllLocal = false
                )
                if (plan.hasLocalChanges) {
                    repository.applyCloudMergePlan(plan, pendingNoteLabelIds)
                    syncSideEffectsForNotes(plan.notesToSaveLocally)
                }
                // Record stamps for merged remote items so we don't immediately re-push them
                val refreshedNotes = repository.getAllNotesForSync().associateBy { it.note.id }
                remoteNotes.forEach { rn ->
                    refreshedNotes[rn.id]?.let { pushedNotes[rn.id] = noteStamp(it) }
                }
                val refreshedLabels = repository.getAllLabelsForSync().associateBy { it.id }
                remoteLabels.forEach { rl ->
                    refreshedLabels[rl.id]?.let { pushedLabels[rl.id] = labelStamp(it) }
                }
            }.onSuccess {
                if (!fromCache) markSynced() else if (!isOnline()) updateState(CloudSyncState.OFFLINE)
            }.onFailure { err ->
                Log.w(TAG, "Incremental snapshot merge failed", err)
                updateState(CloudSyncState.ERROR, err.localizedMessage)
            }
        }
    }

    // ------------------------------------------------------------------ full sync & debounced push

    fun syncNow(onDone: (changed: Boolean, ok: Boolean) -> Unit = { _, _ -> }) {
        val account = currentAccount
        val fs = firestoreOrNull()
        if (account == null || fs == null) {
            updateState(CloudSyncState.SIGNED_OUT)
            main.post { onDone(false, false) }
            return
        }
        if (!isOnline()) {
            updateState(CloudSyncState.OFFLINE)
            onLocalWrite()
            main.post { onDone(false, false) }
            return
        }
        if (!fullSyncInFlight.compareAndSet(false, true)) {
            main.post { onDone(false, true) }
            return
        }

        updateState(CloudSyncState.SYNCING)
        val userDoc = fs.collection(CloudSyncEngine.COLLECTION_USERS).document(account.uid)
        val labelsFuture = userDoc.collection(CloudSyncEngine.COLLECTION_LABELS).get()
        val notesFuture = userDoc.collection(CloudSyncEngine.COLLECTION_NOTES).get()

        Tasks.whenAllComplete(labelsFuture, notesFuture).addOnCompleteListener {
            if (!isSignedIn || currentAccount?.uid != account.uid) {
                fullSyncInFlight.set(false)
                main.post { onDone(false, false) }
                return@addOnCompleteListener
            }
            if (!labelsFuture.isSuccessful || !notesFuture.isSuccessful) {
                fullSyncInFlight.set(false)
                val err = labelsFuture.exception ?: notesFuture.exception
                Log.w(TAG, "Full sync fetch failed", err)
                if (!isOnline() || (err as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
                    updateState(CloudSyncState.OFFLINE)
                } else {
                    updateState(CloudSyncState.ERROR, err?.localizedMessage)
                }
                main.post { onDone(false, false) }
                return@addOnCompleteListener
            }

            val labelsSnap = labelsFuture.result
            val notesSnap = notesFuture.result
            val allFromCache = labelsSnap.metadata.isFromCache && notesSnap.metadata.isFromCache

            val remoteLabels = labelsSnap.documents.mapNotNull { doc ->
                CloudSyncEngine.parseRemoteLabel(doc.id, normalizeFirestoreMap(doc.data.orEmpty()))
            }
            val remoteNotes = notesSnap.documents.mapNotNull { doc ->
                CloudSyncEngine.parseRemoteNote(doc.id, normalizeFirestoreMap(doc.data.orEmpty()))
            }

            syncScope.launch {
                runCatching {
                    val localNotes = repository.getAllNotesForSync()
                    val localLabels = repository.getAllLabelsForSync()
                    val plan = CloudSyncEngine.merge(
                        localNotes = localNotes,
                        localLabels = localLabels,
                        remoteNotes = remoteNotes,
                        remoteLabels = remoteLabels,
                        pushAllLocal = true,
                        lastSyncedAtMs = prefs.getLong(KEY_LAST_SYNC_AT, 0L)
                    )
                    if (plan.hasLocalChanges) {
                        repository.applyCloudMergePlan(plan, pendingNoteLabelIds)
                        syncSideEffectsForNotes(plan.notesToSaveLocally)
                    }
                    recordAllCurrentStamps()
                    plan
                }.onSuccess { plan ->
                    initialSyncComplete = true
                    if (!plan.hasRemotePushes) {
                        fullSyncInFlight.set(false)
                        if (allFromCache && !isOnline()) updateState(CloudSyncState.OFFLINE) else markSynced()
                        main.post { onDone(plan.hasLocalChanges, true) }
                    } else {
                        commitPushes(fs, account.uid, plan.labelsToPush, plan.notesToPush) { pushOk, errMsg ->
                            fullSyncInFlight.set(false)
                            if (pushOk) {
                                if (allFromCache && !isOnline()) updateState(CloudSyncState.OFFLINE) else markSynced()
                            } else if (!isOnline()) {
                                updateState(CloudSyncState.OFFLINE)
                            } else {
                                updateState(CloudSyncState.ERROR, errMsg)
                            }
                            main.post { onDone(plan.hasLocalChanges, pushOk) }
                        }
                    }
                }.onFailure { err ->
                    fullSyncInFlight.set(false)
                    Log.w(TAG, "Local DB merge failed", err)
                    updateState(CloudSyncState.ERROR, err.localizedMessage)
                    main.post { onDone(false, false) }
                }
            }
        }
    }

    /** Called by repository listeners after any local mutation. */
    fun onLocalWrite() {
        if (!isSignedIn) return
        main.removeCallbacks(pushRunnable)
        main.postDelayed(pushRunnable, PUSH_DEBOUNCE_MS)
    }

    private fun pushLocalChangesNow() {
        val account = currentAccount ?: return
        val fs = firestoreOrNull() ?: return
        if (!initialSyncComplete) {
            if (isOnline()) {
                syncNow()
                return
            }
            // Offline before initial sync: still queue dirty local writes into Firestore's persistent cache
        }

        syncScope.launch {
            runCatching {
                val labelsToPush = mutableListOf<Pair<String, Map<String, Any?>>>()
                for (label in repository.getAllLabelsForSync()) {
                    val stamp = labelStamp(label)
                    val prev = pushedLabels[label.id]
                    if (prev == null) {
                        if (!label.deleted) {
                            labelsToPush.add(label.id to CloudSyncEngine.labelToFirestoreMap(label))
                            pushedLabels[label.id] = stamp
                        }
                    } else if (prev != stamp) {
                        labelsToPush.add(label.id to CloudSyncEngine.labelToFirestoreMap(label))
                        pushedLabels[label.id] = stamp
                    }
                }

                val notesToPush = mutableListOf<Pair<String, Map<String, Any?>>>()
                for (bundle in repository.getAllNotesForSync()) {
                    val stamp = noteStamp(bundle)
                    val prev = pushedNotes[bundle.note.id]
                    if (prev == null) {
                        if (!bundle.note.deleted) {
                            notesToPush.add(bundle.note.id to CloudSyncEngine.noteToFirestoreMap(bundle))
                            pushedNotes[bundle.note.id] = stamp
                        }
                    } else if (prev != stamp) {
                        notesToPush.add(bundle.note.id to CloudSyncEngine.noteToFirestoreMap(bundle))
                        pushedNotes[bundle.note.id] = stamp
                    }
                }
                labelsToPush to notesToPush
            }.onSuccess { (labelsToPush, notesToPush) ->
                if (labelsToPush.isEmpty() && notesToPush.isEmpty()) return@onSuccess
                if (isOnline()) updateState(CloudSyncState.SYNCING) else updateState(CloudSyncState.OFFLINE)
                commitPushes(fs, account.uid, labelsToPush, notesToPush) { ok, err ->
                    if (ok) {
                        if (isOnline()) markSynced() else updateState(CloudSyncState.OFFLINE)
                    } else if (!isOnline()) {
                        updateState(CloudSyncState.OFFLINE)
                    } else {
                        updateState(CloudSyncState.ERROR, err)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Push local changes failed", err)
            }
        }
    }

    private suspend fun recordAllCurrentStamps() {
        for (label in repository.getAllLabelsForSync()) {
            pushedLabels[label.id] = labelStamp(label)
        }
        for (bundle in repository.getAllNotesForSync()) {
            pushedNotes[bundle.note.id] = noteStamp(bundle)
        }
    }

    private suspend fun syncSideEffectsForNotes(bundles: List<CloudSyncEngine.LocalNoteBundle>) {
        val now = System.currentTimeMillis()
        for (bundle in bundles) {
            val note = bundle.note
            if (note.deleted || note.isTrashed || note.isArchived) {
                ReminderScheduler.cancel(app, note.id)
                SahlNotif.cancelAllForNote(app, note.id)
                continue
            }
            val reminderAt = note.reminderAtMs
            if (reminderAt != null && reminderAt > now) {
                ReminderScheduler.schedule(app, note.id, reminderAt)
            } else if (reminderAt == null) {
                ReminderScheduler.cancel(app, note.id)
            }
            if (note.isPinnedToShade) {
                repository.getNoteById(note.id)?.let { SahlNotif.postPinnedToShade(app, it) }
            } else {
                SahlNotif.cancelPinnedToShade(app, note.id)
            }
        }
    }

    private fun commitPushes(
        fs: FirebaseFirestore,
        uid: String,
        labels: List<Pair<String, Map<String, Any?>>>,
        notes: List<Pair<String, Map<String, Any?>>>,
        done: (ok: Boolean, errorMessage: String?) -> Unit
    ) {
        val userDoc = fs.collection(CloudSyncEngine.COLLECTION_USERS).document(uid)
        val ops = buildList {
            labels.forEach { (id, map) ->
                add(userDoc.collection(CloudSyncEngine.COLLECTION_LABELS).document(id) to map)
            }
            notes.forEach { (id, map) ->
                add(userDoc.collection(CloudSyncEngine.COLLECTION_NOTES).document(id) to map)
            }
        }
        if (ops.isEmpty()) {
            done(true, null)
            return
        }
        val chunks = ops.chunked(MAX_BATCH_OPS)
        val futures = chunks.map { chunk ->
            val batch = fs.batch()
            for ((ref, data) in chunk) {
                batch.set(ref, data, SetOptions.merge())
            }
            batch.commit()
        }
        Tasks.whenAllComplete(futures).addOnCompleteListener {
            val firstError = futures.firstOrNull { !it.isSuccessful }?.exception
            if (firstError == null) {
                done(true, null)
            } else {
                Log.w(TAG, "Batch push failed", firstError)
                done(false, firstError.localizedMessage)
            }
        }
    }

    private fun noteStamp(bundle: CloudSyncEngine.LocalNoteBundle): SyncedStamp = SyncedStamp(
        updatedAtMs = CloudSyncEngine.effectiveUpdatedAt(bundle.note.updatedAtMs, bundle.note.createdAtMs),
        deleted = bundle.note.deleted,
        signature = bundle.hashCode()
    )

    private fun labelStamp(label: com.sahl.notes.data.LabelEntity): SyncedStamp = SyncedStamp(
        updatedAtMs = label.updatedAtMs,
        deleted = label.deleted,
        signature = label.hashCode()
    )

    private fun normalizeFirestoreMap(raw: Map<String, Any?>): Map<String, Any?> {
        if (raw.isEmpty()) return raw
        val out = HashMap<String, Any?>(raw.size)
        for ((k, v) in raw) {
            out[k] = normalizeValue(v)
        }
        return out
    }

    private fun normalizeValue(v: Any?): Any? = when (v) {
        is Timestamp -> v.toDate().time
        is Map<*, *> -> {
            val m = HashMap<String, Any?>(v.size)
            for ((mk, mv) in v) {
                if (mk is String) m[mk] = normalizeValue(mv)
            }
            m
        }
        is List<*> -> v.map { normalizeValue(it) }
        else -> v
    }
}
