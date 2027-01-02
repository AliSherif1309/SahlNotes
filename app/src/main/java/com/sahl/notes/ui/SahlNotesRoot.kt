package com.sahl.notes.ui

import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.sahl.notes.BuildConfig
import com.sahl.notes.R
import com.sahl.notes.data.AppLanguage
import com.sahl.notes.data.NoteWithDetails
import com.sahl.notes.data.SahlTasksHandoff
import com.sahl.notes.export.NoteMarkdownExporter
import com.sahl.notes.export.NotePdfExporter
import com.sahl.notes.security.BiometricVault
import com.sahl.notes.ui.theme.EmeraldAccent
import com.sahl.notes.ui.theme.EmeraldBanner
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldDeep
import com.sahl.notes.ui.theme.EmeraldSoft
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.LocalSahlPalette
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SahlNotesRoot(
    viewModel: NotesViewModel,
    onLanguageChanged: (AppLanguage) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val homeState by viewModel.homeState.collectAsState()
    val screen by viewModel.screen.collectAsState()
    val labels by viewModel.labels.collectAsState()
    val currentLanguage by viewModel.language.collectAsState()
    val currentThemeMode by viewModel.themeMode.collectAsState()
    val gentleRemembrance by viewModel.gentleRemembranceEnabled.collectAsState()
    val stickyQuickAdd by viewModel.stickyQuickAddEnabled.collectAsState()
    val inlineQuickCapture by viewModel.inlineQuickCaptureEnabled.collectAsState()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsState()
    val folderSyncStatus by viewModel.folderSyncStatus.collectAsState()
    val syncConflicts by viewModel.syncConflicts.collectAsState()
    val updaterState by viewModel.updaterState.collectAsState()

    fun Context.findFragmentActivity(): FragmentActivity? {
        var cur: Context? = this
        while (cur is ContextWrapper) {
            if (cur is FragmentActivity) return cur
            cur = cur.baseContext
        }
        return null
    }

    fun openNoteRespectingLock(entry: NoteWithDetails) {
        if (entry.note.isLocked && !viewModel.isNoteUnlocked(entry.note.id)) {
            val activity = context.findFragmentActivity()
            if (activity == null) {
                Toast.makeText(context, context.getString(R.string.vault_auth_failed), Toast.LENGTH_SHORT).show()
                return
            }
            BiometricVault.authenticate(
                activity = activity,
                onSuccess = {
                    viewModel.markNoteUnlocked(entry.note.id)
                    viewModel.openNote(entry.note.id)
                },
                onError = { err ->
                    if (!err.isNullOrBlank()) {
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        } else {
            viewModel.openNote(entry.note.id)
        }
    }

    fun toggleLockFromHome(entry: NoteWithDetails) {
        if (!entry.note.isLocked) {
            if (!BiometricVault.isDeviceSecurityAvailable(context)) {
                Toast.makeText(
                    context,
                    context.getString(R.string.vault_no_device_security),
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            viewModel.setLocked(entry.note.id, true)
            Toast.makeText(context, context.getString(R.string.note_locked_toast), Toast.LENGTH_SHORT).show()
        } else {
            val activity = context.findFragmentActivity()
            if (activity == null) return
            BiometricVault.authenticate(
                activity = activity,
                onSuccess = {
                    viewModel.setLocked(entry.note.id, false)
                    Toast.makeText(context, context.getString(R.string.note_unlocked_toast), Toast.LENGTH_SHORT).show()
                },
                onError = { err ->
                    if (!err.isNullOrBlank()) {
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { notice ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val message = context.getString(notice.messageRes)
            val actionLabel = if (notice.undoAction != null) context.getString(R.string.undo) else null
            val dismissTimer = launch {
                delay(notice.durationMs)
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Indefinite
            )
            dismissTimer.cancel()
            if (result == SnackbarResult.ActionPerformed && notice.undoAction != null) {
                viewModel.performUndo(notice.undoAction)
            }
        }
    }

    LaunchedEffect(screen) {
        if (screen !is ScreenRoute.Home && drawerState.isOpen) {
            drawerState.close()
        }
    }

    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = EmeraldSoft,
        unselectedContainerColor = Color.Transparent,
        selectedIconColor = EmeraldAccent,
        unselectedIconColor = TextSecondary,
        selectedTextColor = EmeraldAccent,
        unselectedTextColor = TextPrimary
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = screen is ScreenRoute.Home,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = EmeraldSurface,
                drawerContentColor = TextPrimary
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // SahlTasks-matched deep emerald drawer header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmeraldDeep)
                            .windowInsetsPadding(
                                WindowInsets.statusBars
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Top)
                            )
                            .padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${stringResource(R.string.drawer_tagline)} · v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent
                            )
                        }
                        IconButton(
                            onClick = { scope.launch { drawerState.close() } },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                                tint = Color.White
                            )
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = EmeraldBorder
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.nav_notes)) },
                            icon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                            badge = {
                                if (homeState.activeNoteCount > 0) {
                                    Text(
                                        text = homeState.activeNoteCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldAccent
                                    )
                                }
                            },
                            selected = screen is ScreenRoute.Home &&
                                homeState.destination == NavDestination.NOTES &&
                                homeState.filterState.labelIds.isEmpty() &&
                                homeState.filterState.hashtag.isNullOrBlank(),
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.selectFilter(NotesFilter.All)
                            },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(14.dp)
                        )

                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.daily_note_action)) },
                            icon = { Icon(Icons.Rounded.Today, contentDescription = null, tint = GoldAccent) },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.openOrCreateDailyNote(context)
                            },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(14.dp)
                        )

                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.nav_labels)) },
                            icon = { Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null) },
                            selected = screen is ScreenRoute.Labels,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.openLabelsScreen()
                            },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(14.dp)
                        )

                        if (labels.isNotEmpty()) {
                            labels.forEach { label ->
                                val isSelected = screen is ScreenRoute.Home &&
                                    homeState.destination == NavDestination.NOTES &&
                                    label.id in homeState.filterState.labelIds
                                val labelCount = homeState.labelNoteCounts[label.id] ?: 0
                                NavigationDrawerItem(
                                    label = {
                                        Text(
                                            text = label.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                textDirection = TextDirection.Content
                                            )
                                        )
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Label,
                                            contentDescription = null
                                        )
                                    },
                                    badge = {
                                        if (labelCount > 0) {
                                            Text(
                                                text = labelCount.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    },
                                    selected = isSelected,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        viewModel.selectFilter(NotesFilter.Label(label.id))
                                    },
                                    colors = drawerItemColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            }
                        }

                        if (homeState.topHashtags.isNotEmpty()) {
                            HorizontalDivider(
                                color = EmeraldBorder.copy(alpha = 0.6f),
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                            Text(
                                text = stringResource(R.string.drawer_hashtags_header),
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldAccent,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                            )
                            homeState.topHashtags.forEach { (tag, count) ->
                                val isSelected = screen is ScreenRoute.Home &&
                                    homeState.destination == NavDestination.NOTES &&
                                    homeState.filterState.hashtag.equals(tag, ignoreCase = true)
                                NavigationDrawerItem(
                                    label = {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                textDirection = TextDirection.Content
                                            )
                                        )
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Tag,
                                            contentDescription = null
                                        )
                                    },
                                    badge = {
                                        Text(
                                            text = count.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    },
                                    selected = isSelected,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        viewModel.selectHashtagFilter(tag)
                                    },
                                    colors = drawerItemColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }

                        HorizontalDivider(
                            color = EmeraldBorder.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )

                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.nav_archive)) },
                            icon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
                            badge = {
                                if (homeState.archivedNoteCount > 0) {
                                    Text(
                                        text = homeState.archivedNoteCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            },
                            selected = screen is ScreenRoute.Home && homeState.destination == NavDestination.ARCHIVE,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.selectDestination(NavDestination.ARCHIVE)
                            },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(14.dp)
                        )

                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.nav_trash)) },
                            icon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                            badge = {
                                if (homeState.trashedNoteCount > 0) {
                                    Text(
                                        text = homeState.trashedNoteCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            },
                            selected = screen is ScreenRoute.Home && homeState.destination == NavDestination.TRASH,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.selectDestination(NavDestination.TRASH)
                            },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(14.dp)
                        )

                        HorizontalDivider(
                            color = EmeraldBorder.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )

                        NavigationDrawerItem(
                            label = { Text(stringResource(R.string.nav_settings)) },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            selected = screen is ScreenRoute.Settings,
                            onClick = {
                                scope.launch { drawerState.close() }
                                viewModel.openSettingsScreen()
                            },
                            colors = drawerItemColors,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val current = screen) {
                ScreenRoute.Home -> {
                    HomeScreen(
                        state = homeState,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onReturnToNotes = { viewModel.selectDestination(NavDestination.NOTES) },
                        onSearchChange = viewModel::updateSearchQuery,
                        onCommitSearch = viewModel::commitSearchQuery,
                        onRemoveRecentSearch = viewModel::removeRecentSearch,
                        onClearRecentSearches = viewModel::clearRecentSearches,
                        onOpenDailyNote = { viewModel.openOrCreateDailyNote(context) },
                        onToggleGridView = viewModel::toggleGridView,
                        onSelectSortOrder = viewModel::setSortOrder,
                        onSelectCardDensity = viewModel::setCardDensity,
                        onToggleSmartFilter = viewModel::toggleSmartFilter,
                        onSetColorFilter = viewModel::setColorFilter,
                        onToggleLabelFilter = viewModel::toggleLabelFilter,
                        onClearAllFilters = viewModel::clearAllFilters,
                        onSelectHashtag = viewModel::selectHashtagFilter,
                        onOpenNote = ::openNoteRespectingLock,
                        onCreateNote = { type -> viewModel.createAndOpenNote(type) },
                        onQuickCaptureInline = { text -> viewModel.quickCaptureInline(text) },
                        onCreateFromTemplate = { templateId -> viewModel.createFromTemplate(context, templateId) },
                        onCreateFromCustomTemplate = viewModel::createFromCustomTemplate,
                        onDeleteCustomTemplate = viewModel::deleteCustomTemplate,
                        onToggleChecklistItem = viewModel::toggleChecklistItemOnCard,
                        onTogglePin = viewModel::togglePin,
                        onTogglePinToShade = viewModel::setPinnedToShade,
                        onToggleLock = ::toggleLockFromHome,
                        onSetColor = viewModel::setColor,
                        onToggleNoteLabel = viewModel::toggleNoteLabel,
                        onCreateLabelForNote = { noteId, name ->
                            viewModel.createLabel(name, attachToNoteId = noteId)
                        },
                        onToggleArchive = { entry -> viewModel.toggleArchive(entry.note) },
                        onDuplicateNote = { entry ->
                            viewModel.duplicateNote(entry.note.id, openCopy = false) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.note_duplicated_toast),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onExportMarkdown = { entry ->
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    NoteMarkdownExporter.shareMarkdown(context, entry)
                                }
                                if (!ok) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.export_markdown_failed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onExportPdf = { entry ->
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    NotePdfExporter.sharePdf(context, entry)
                                }
                                if (!ok) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.export_pdf_failed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        onSendToSahlTasks = { entry -> SahlTasksHandoff.sendToSahlTasks(context, entry) },
                        onMoveToTrash = { noteId -> viewModel.moveToTrash(noteId) },
                        onRestoreNote = { noteId -> viewModel.restoreFromTrash(noteId) },
                        onDeleteForever = { noteId -> viewModel.deleteForever(noteId) },
                        onEmptyTrash = viewModel::emptyTrash,
                        onBatchPin = viewModel::batchSetPinned,
                        onBatchColor = viewModel::batchSetColor,
                        onBatchAddLabel = viewModel::batchAddLabel,
                        onBatchArchive = viewModel::batchSetArchived,
                        onBatchTrash = viewModel::batchMoveToTrash,
                        onMergeNotes = { ids -> viewModel.mergeSelectedNotes(ids) },
                        onResolveConflictKeepLocal = viewModel::resolveConflictKeepLocal,
                        onResolveConflictKeepRemote = viewModel::resolveConflictKeepRemote,
                        onResolveConflictKeepBoth = viewModel::resolveConflictKeepBoth
                    )
                }

                is ScreenRoute.Editor -> {
                    NoteEditorScreen(
                        noteId = current.noteId,
                        isNewlyCreated = current.isNewlyCreated,
                        autoStartVoice = current.autoStartVoice,
                        autoStartCameraOcr = current.autoStartCameraOcr,
                        viewModel = viewModel,
                        allLabels = labels,
                        onSelectHashtag = viewModel::selectHashtagFilter,
                        onOpenLinkedNote = ::openNoteRespectingLock,
                        onBack = {}
                    )
                }

                ScreenRoute.Labels -> {
                    LabelsScreen(
                        labels = labels,
                        labelNoteCounts = homeState.labelNoteCounts,
                        onBack = viewModel::returnHome,
                        onCreateLabel = { viewModel.createLabel(it) },
                        onRenameLabel = viewModel::renameLabel,
                        onDeleteLabel = viewModel::deleteLabel,
                        onOpenLabelFilter = { labelId ->
                            viewModel.selectFilter(NotesFilter.Label(labelId))
                        }
                    )
                }

                ScreenRoute.Settings -> {
                    SettingsScreen(
                        currentThemeMode = currentThemeMode,
                        gentleRemembranceEnabled = gentleRemembrance,
                        stickyQuickAddEnabled = stickyQuickAdd,
                        inlineQuickCaptureEnabled = inlineQuickCapture,
                        cloudSyncStatus = cloudSyncStatus,
                        folderSyncStatus = folderSyncStatus,
                        syncConflicts = syncConflicts,
                        currentLanguage = currentLanguage,
                        updaterState = updaterState,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onToggleGentleRemembrance = viewModel::setGentleRemembrance,
                        onToggleStickyQuickAdd = viewModel::setStickyQuickAddEnabled,
                        onToggleInlineQuickCapture = viewModel::setInlineQuickCaptureEnabled,
                        onSignInWithGoogle = viewModel::signInWithGoogle,
                        onSyncNow = viewModel::syncNow,
                        onSignOut = viewModel::signOut,
                        onPickSyncFolderIntent = viewModel::folderSyncPickIntent,
                        onSyncFolderPicked = viewModel::onSyncFolderPicked,
                        onFolderSyncNow = viewModel::folderSyncNow,
                        onDisconnectSyncFolder = viewModel::disconnectSyncFolder,
                        onResolveConflictKeepLocal = viewModel::resolveConflictKeepLocal,
                        onResolveConflictKeepRemote = viewModel::resolveConflictKeepRemote,
                        onResolveConflictKeepBoth = viewModel::resolveConflictKeepBoth,
                        onSelectLanguage = onLanguageChanged,
                        onExportBackupJson = viewModel::exportBackupJson,
                        onImportBackupJson = viewModel::importBackupJson,
                        onImportGoogleKeepBytes = viewModel::importGoogleKeepBytes,
                        onCheckForUpdates = viewModel::checkForUpdates,
                        onBack = viewModel::returnHome
                    )
                }
            }

            BackHandler(enabled = drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }

            val bannerInk = LocalSahlPalette.current.bannerInk
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (screen is ScreenRoute.Home && homeState.destination == NavDestination.NOTES) 84.dp else 16.dp
                    )
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = EmeraldBanner,
                    contentColor = bannerInk,
                    actionColor = EmeraldAccent,
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }
    }
}
