package com.sahl.notes.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sahl.notes.BuildConfig
import com.sahl.notes.R
import com.sahl.notes.data.AppLanguage
import com.sahl.notes.data.AppThemeMode
import com.sahl.notes.data.SyncConflictEntity
import com.sahl.notes.data.Updater
import com.sahl.notes.sync.CloudSyncState
import com.sahl.notes.sync.CloudSyncStatus
import com.sahl.notes.sync.FolderSyncState
import com.sahl.notes.sync.FolderSyncStatus
import com.sahl.notes.ui.components.ConflictResolutionSheet
import com.sahl.notes.ui.components.SahlPillToggle
import com.sahl.notes.ui.components.SahlTopAppBar
import com.sahl.notes.ui.components.SahlUnionStrip
import com.sahl.notes.ui.components.SyncConflictsBanner
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    currentThemeMode: AppThemeMode,
    gentleRemembranceEnabled: Boolean,
    stickyQuickAddEnabled: Boolean,
    inlineQuickCaptureEnabled: Boolean,
    cloudSyncStatus: CloudSyncStatus,
    folderSyncStatus: FolderSyncStatus,
    syncConflicts: List<SyncConflictEntity>,
    currentLanguage: AppLanguage,
    updaterState: UpdaterUiState,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleGentleRemembrance: (Boolean) -> Unit,
    onToggleStickyQuickAdd: (Boolean) -> Unit,
    onToggleInlineQuickCapture: (Boolean) -> Unit,
    onSignInWithGoogle: (Activity, (Boolean, String?) -> Unit) -> Unit,
    onSyncNow: ((Boolean, Boolean) -> Unit) -> Unit,
    onSignOut: (() -> Unit) -> Unit,
    onPickSyncFolderIntent: () -> Intent,
    onSyncFolderPicked: (Uri) -> Boolean,
    onFolderSyncNow: ((Boolean, Boolean) -> Unit) -> Unit,
    onDisconnectSyncFolder: () -> Unit,
    onResolveConflictKeepLocal: (String) -> Unit,
    onResolveConflictKeepRemote: (String) -> Unit,
    onResolveConflictKeepBoth: (String) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onExportBackupJson: suspend () -> com.sahl.notes.data.BackupExportResult,
    onImportBackupJson: suspend (String) -> com.sahl.notes.data.BackupImportResult,
    onImportGoogleKeepBytes: suspend (ByteArray) -> com.sahl.notes.domain.KeepImportSummary,
    onCheckForUpdates: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var dismissedUpdateTag by remember { mutableStateOf<String?>(null) }
    var showConflictsSheet by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            val ok = onSyncFolderPicked(uri)
            Toast.makeText(
                context,
                context.getString(if (ok) R.string.folder_sync_done_toast else R.string.folder_sync_error_toast),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val stickyNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleStickyQuickAdd(true)
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.notif_permission_denied),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val exported = onExportBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(exported.json)
                    } ?: error("Cannot open output stream")
                }
                val msg = context.getString(R.string.backup_export_success, exported.noteCount, exported.labelCount)
                backupStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }.onFailure {
                val msg = context.getString(R.string.backup_export_error)
                backupStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Cannot open input stream")
                }
                val result = onImportBackupJson(raw)
                val msg = context.getString(R.string.backup_import_success, result.importedNotes, result.importedLabels)
                backupStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }.onFailure {
                val msg = context.getString(R.string.backup_import_error)
                backupStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val keepImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Cannot open input stream")
                }
                val summary = onImportGoogleKeepBytes(bytes)
                val msg = if (summary.importedNotes == 0 && summary.skippedDuplicates == 0) {
                    context.getString(R.string.keep_import_empty)
                } else {
                    context.getString(
                        R.string.keep_import_success,
                        summary.importedNotes,
                        summary.skippedDuplicates,
                        summary.createdLabels
                    )
                }
                backupStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }.onFailure {
                val msg = context.getString(R.string.keep_import_error)
                backupStatus = msg
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EmeraldBackground)
    ) {
        // Always-visible TopAppBar with 48dp RTL-aware Back button
        SahlTopAppBar(
            title = stringResource(R.string.settings_title),
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(
                    WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (syncConflicts.isNotEmpty()) {
                SyncConflictsBanner(
                    count = syncConflicts.size,
                    onReview = { showConflictsSheet = true },
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
            }

            // Appearance / Light-Dark-System Theme Selector (SahlTasks parity)
            SettingsCard(
                icon = Icons.Rounded.Contrast,
                title = stringResource(R.string.settings_theme_section)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val modes = listOf(
                        AppThemeMode.SYSTEM to R.string.theme_system,
                        AppThemeMode.LIGHT to R.string.theme_light,
                        AppThemeMode.DARK to R.string.theme_dark
                    )
                    modes.forEach { (mode, labelRes) ->
                        val selected = currentThemeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectThemeMode(mode) },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EmeraldSurfaceElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = Color.White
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

            // Local Folder Sync (Zero-Account SAF / Syncthing / Nextcloud / Sahl Sync)
            SettingsCard(
                icon = Icons.Rounded.FolderOpen,
                title = stringResource(R.string.folder_sync_section)
            ) {
                if (!folderSyncStatus.isConnected) {
                    Text(
                        text = stringResource(R.string.folder_sync_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching { folderPickerLauncher.launch(onPickSyncFolderIntent()) }
                                .onFailure {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.folder_sync_error_toast),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        },
                        border = BorderStroke(1.dp, EmeraldAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.folder_sync_pick), color = TextPrimary)
                    }
                } else {
                    val statusColor = when (folderSyncStatus.state) {
                        FolderSyncState.OK -> MintConfirm
                        FolderSyncState.SYNCING -> GoldAccent
                        FolderSyncState.NO_ACCESS, FolderSyncState.ERROR -> DangerRed
                        FolderSyncState.NEVER -> TextSecondary
                    }
                    Text(
                        text = stringResource(
                            R.string.folder_sync_connected_fmt,
                            folderSyncStatus.folderLabel.ifBlank { "SAF" }
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildString {
                        if (folderSyncStatus.state == FolderSyncState.NO_ACCESS) {
                            append(context.getString(R.string.folder_sync_status_no_access))
                        } else {
                            append(context.getString(R.string.folder_sync_peers_fmt, folderSyncStatus.peerFileCount))
                            if (folderSyncStatus.lastSyncAtMs > 0L) {
                                val fmt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                    .format(Date(folderSyncStatus.lastSyncAtMs))
                                append(" · ")
                                append(fmt)
                            }
                        }
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onFolderSyncNow { _, ok ->
                                    Toast.makeText(
                                        context,
                                        context.getString(
                                            if (ok) R.string.folder_sync_done_toast else R.string.folder_sync_error_toast
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            enabled = folderSyncStatus.state != FolderSyncState.SYNCING,
                            border = BorderStroke(1.dp, GoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (folderSyncStatus.state == FolderSyncState.SYNCING) {
                                CircularProgressIndicator(
                                    color = GoldAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.cloud_sync_sync_now), color = GoldAccent)
                        }
                        OutlinedButton(
                            onClick = onDisconnectSyncFolder,
                            border = BorderStroke(1.dp, EmeraldBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LinkOff,
                                contentDescription = stringResource(R.string.folder_sync_disconnect),
                                tint = DangerRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Account & Cloud Sync Card
            SettingsCard(
                icon = if (cloudSyncStatus.account != null) Icons.Rounded.CloudDone else Icons.Rounded.CloudQueue,
                title = stringResource(R.string.cloud_sync_section)
            ) {
                val account = cloudSyncStatus.account
                if (account == null) {
                    Text(
                        text = stringResource(R.string.cloud_sync_signed_out_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    cloudSyncStatus.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed
                        )
                    }
                    Button(
                        onClick = {
                            val activity = context.findActivity()
                            if (activity == null) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.cloud_sync_unavailable),
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }
                            onSignInWithGoogle(activity) { ok, errMsg ->
                                if (ok) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.cloud_sync_signed_in_toast),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else if (!errMsg.isNullOrBlank()) {
                                    Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        enabled = !cloudSyncStatus.isSigningIn,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldAccent,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (cloudSyncStatus.isSigningIn) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.cloud_sync_signing_in))
                        } else {
                            Text(stringResource(R.string.cloud_sync_sign_in_google))
                        }
                    }
                } else {
                    val statusLabel = when (cloudSyncStatus.state) {
                        CloudSyncState.SYNCED -> stringResource(R.string.cloud_sync_status_synced)
                        CloudSyncState.SYNCING -> stringResource(R.string.cloud_sync_status_syncing)
                        CloudSyncState.OFFLINE -> stringResource(R.string.cloud_sync_status_offline)
                        CloudSyncState.ERROR -> stringResource(R.string.cloud_sync_status_error)
                        CloudSyncState.SIGNED_OUT -> ""
                    }
                    val statusColor = when (cloudSyncStatus.state) {
                        CloudSyncState.SYNCED -> MintConfirm
                        CloudSyncState.SYNCING -> GoldAccent
                        CloudSyncState.OFFLINE -> GoldAccent
                        CloudSyncState.ERROR -> DangerRed
                        CloudSyncState.SIGNED_OUT -> TextSecondary
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(EmeraldChip),
                            contentAlignment = Alignment.Center
                        ) {
                            val initial = account.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldAccent
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = account.displayName.ifBlank { account.email },
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (account.email.isNotBlank()) {
                                Text(
                                    text = account.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val lastSyncText = if (cloudSyncStatus.lastSyncedAtMs > 0L) {
                        val formatted = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                            .format(Date(cloudSyncStatus.lastSyncedAtMs))
                        stringResource(R.string.cloud_sync_last_synced_fmt, formatted)
                    } else {
                        stringResource(R.string.cloud_sync_never_synced)
                    }
                    Text(
                        text = lastSyncText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    cloudSyncStatus.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerRed
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSyncNow { _, ok ->
                                    if (ok) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.cloud_sync_done_toast),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            enabled = cloudSyncStatus.state != CloudSyncState.SYNCING,
                            border = BorderStroke(1.dp, GoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (cloudSyncStatus.state == CloudSyncState.SYNCING) {
                                CircularProgressIndicator(
                                    color = GoldAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = GoldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.cloud_sync_sync_now), color = GoldAccent)
                        }

                        OutlinedButton(
                            onClick = {
                                onSignOut {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.cloud_sync_signed_out_toast),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            border = BorderStroke(1.dp, EmeraldBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.cloud_sync_sign_out), color = TextSecondary)
                        }
                    }
                }
            }

            // Preferences Card (Gentle Remembrance + Sticky Quick-Add Shade Note)
            SettingsCard(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.settings_preferences_section)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_sticky_quick_add_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_sticky_quick_add_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    SahlPillToggle(
                        checked = stickyQuickAddEnabled,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                stickyNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleStickyQuickAdd(wantEnabled)
                            }
                        }
                    )
                }

                HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.55f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_inline_quick_capture_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_inline_quick_capture_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    SahlPillToggle(
                        checked = inlineQuickCaptureEnabled,
                        onCheckedChange = onToggleInlineQuickCapture
                    )
                }

                HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.55f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_gentle_remembrance_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.settings_gentle_remembrance_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    SahlPillToggle(
                        checked = gentleRemembranceEnabled,
                        onCheckedChange = onToggleGentleRemembrance
                    )
                }
            }

            // Language Card
            SettingsCard(
                icon = Icons.Rounded.Language,
                title = stringResource(R.string.settings_language_section)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val languages = listOf(
                        AppLanguage.SYSTEM to R.string.language_system,
                        AppLanguage.ENGLISH to R.string.language_en,
                        AppLanguage.ARABIC to R.string.language_ar
                    )
                    languages.forEach { (lang, labelRes) ->
                        val selected = currentLanguage == lang
                        FilterChip(
                            selected = selected,
                            onClick = { if (!selected) onSelectLanguage(lang) },
                            label = { Text(stringResource(labelRes)) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = EmeraldSurfaceElevated,
                                labelColor = TextSecondary,
                                selectedContainerColor = EmeraldAccent,
                                selectedLabelColor = Color.White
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

            // Local JSON Backup Card
            SettingsCard(
                icon = Icons.Rounded.ImportExport,
                title = stringResource(R.string.settings_backup_section)
            ) {
                SettingsActionRow(
                    icon = Icons.Rounded.Upload,
                    title = stringResource(R.string.backup_export_title),
                    subtitle = stringResource(R.string.backup_export_subtitle),
                    onClick = {
                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        exportLauncher.launch("SahlNotes-backup-$stamp.json")
                    }
                )
                HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.55f))
                SettingsActionRow(
                    icon = Icons.Rounded.Download,
                    title = stringResource(R.string.backup_import_title),
                    subtitle = stringResource(R.string.backup_import_subtitle),
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }
                )
                HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.55f))
                SettingsActionRow(
                    icon = Icons.Rounded.FolderZip,
                    title = stringResource(R.string.keep_import_title),
                    subtitle = stringResource(R.string.keep_import_subtitle),
                    onClick = {
                        keepImportLauncher.launch(
                            arrayOf("application/zip", "application/json", "application/octet-stream", "*/*")
                        )
                    }
                )
                backupStatus?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelMedium,
                        color = MintConfirm
                    )
                }
            }

            // Built-In In-App Updater Card
            SettingsCard(
                icon = Icons.Rounded.SystemUpdate,
                title = stringResource(R.string.update_section)
            ) {
                Text(
                    text = stringResource(R.string.update_version_fmt, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                val statusText = when (updaterState) {
                    UpdaterUiState.Idle -> stringResource(R.string.update_idle_hint)
                    UpdaterUiState.Checking -> stringResource(R.string.update_checking)
                    is UpdaterUiState.UpToDate -> stringResource(R.string.update_up_to_date, updaterState.version)
                    is UpdaterUiState.UpdateAvailable -> stringResource(R.string.update_available_fmt, updaterState.release.name)
                    is UpdaterUiState.Failed -> stringResource(R.string.update_failed_fmt, updaterState.reason)
                }
                val statusColor = when (updaterState) {
                    is UpdaterUiState.UpToDate -> MintConfirm
                    is UpdaterUiState.UpdateAvailable -> GoldAccent
                    is UpdaterUiState.Failed -> DangerRed
                    else -> TextSecondary
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            dismissedUpdateTag = null
                            onCheckForUpdates()
                        },
                        enabled = updaterState !is UpdaterUiState.Checking,
                        border = BorderStroke(1.dp, GoldAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (updaterState is UpdaterUiState.Checking) {
                            CircularProgressIndicator(
                                color = GoldAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = stringResource(R.string.update_check_btn),
                            color = GoldAccent
                        )
                    }

                    if (updaterState is UpdaterUiState.UpdateAvailable) {
                        Button(
                            onClick = { Updater.openDownload(context, updaterState.release) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintConfirm,
                                contentColor = EmeraldBackground
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(stringResource(R.string.update_download_btn))
                        }
                    }
                }
            }

            // Sahl Union Strip
            SahlUnionStrip()

            // About Card
            SettingsCard(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.settings_about_section)
            ) {
                Text(
                    text = "${stringResource(R.string.app_name)} · v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.settings_about_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                HorizontalDivider(color = EmeraldBorder.copy(alpha = 0.55f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { Updater.openRepo(context) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_repo_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                        Text(
                            text = Updater.REPO,
                            style = MaterialTheme.typography.bodyMedium,
                            color = GoldAccent
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showConflictsSheet && syncConflicts.isNotEmpty()) {
        ConflictResolutionSheet(
            conflicts = syncConflicts,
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

    // Update Available Dialog
    val available = updaterState as? UpdaterUiState.UpdateAvailable
    if (available != null && dismissedUpdateTag != available.release.name) {
        AlertDialog(
            onDismissRequest = { dismissedUpdateTag = available.release.name },
            containerColor = EmeraldSurfaceElevated,
            titleContentColor = GoldAccent,
            textContentColor = TextPrimary,
            title = {
                Text(stringResource(R.string.update_available_fmt, available.release.name))
            },
            text = {
                Text(
                    text = available.release.notes.ifBlank {
                        stringResource(R.string.update_idle_hint)
                    },
                    color = TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { dismissedUpdateTag = available.release.name }) {
                    Text(stringResource(R.string.update_later_btn), color = TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        dismissedUpdateTag = available.release.name
                        Updater.openDownload(context, available.release)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldAccent,
                        contentColor = Color.White
                    )
                ) {
                    Text(stringResource(R.string.update_download_btn))
                }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = EmeraldSurface,
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldAccent
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
