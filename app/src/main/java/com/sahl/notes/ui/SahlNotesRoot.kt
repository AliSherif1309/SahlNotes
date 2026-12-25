package com.sahl.notes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.sahl.notes.BuildConfig
import com.sahl.notes.R
import com.sahl.notes.data.AppLanguage
import com.sahl.notes.ui.theme.EmeraldBackground
import com.sahl.notes.ui.theme.EmeraldBorder
import com.sahl.notes.ui.theme.EmeraldChip
import com.sahl.notes.ui.theme.EmeraldSurface
import com.sahl.notes.ui.theme.EmeraldSurfaceElevated
import com.sahl.notes.ui.theme.GoldAccent
import com.sahl.notes.ui.theme.TextMuted
import com.sahl.notes.ui.theme.TextPrimary
import com.sahl.notes.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val gentleRemembrance by viewModel.gentleRemembranceEnabled.collectAsState()
    val stickyQuickAdd by viewModel.stickyQuickAddEnabled.collectAsState()
    val cloudSyncStatus by viewModel.cloudSyncStatus.collectAsState()
    val updaterState by viewModel.updaterState.collectAsState()

    // Exact 5-second Undo Snackbar handler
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

    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = EmeraldChip,
        unselectedContainerColor = EmeraldSurface,
        selectedIconColor = GoldAccent,
        unselectedIconColor = TextSecondary,
        selectedTextColor = GoldAccent,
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Drawer Brand Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldAccent
                        )
                        Text(
                            text = "${stringResource(R.string.drawer_tagline)} · v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    HorizontalDivider(
                        color = EmeraldBorder.copy(alpha = 0.7f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_notes)) },
                        icon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                        selected = screen is ScreenRoute.Home &&
                            homeState.destination == NavDestination.NOTES &&
                            homeState.filter !is NotesFilter.Label,
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.selectFilter(NotesFilter.All)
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

                    // Direct Label shortcuts inside drawer
                    if (labels.isNotEmpty()) {
                        labels.forEach { label ->
                            val isSelected = screen is ScreenRoute.Home &&
                                homeState.destination == NavDestination.NOTES &&
                                (homeState.filter as? NotesFilter.Label)?.labelId == label.id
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

                    HorizontalDivider(
                        color = EmeraldBorder.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_archive)) },
                        icon = { Icon(Icons.Rounded.Archive, contentDescription = null) },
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
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val current = screen) {
                ScreenRoute.Home -> {
                    HomeScreen(
                        state = homeState,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onSearchChange = viewModel::updateSearchQuery,
                        onToggleGridView = viewModel::toggleGridView,
                        onSelectFilter = viewModel::selectFilter,
                        onOpenNote = viewModel::openNote,
                        onCreateNote = viewModel::createAndOpenNote,
                        onTogglePin = viewModel::togglePin,
                        onTogglePinToShade = viewModel::setPinnedToShade,
                        onSetColor = viewModel::setColor,
                        onToggleNoteLabel = viewModel::toggleNoteLabel,
                        onCreateLabelForNote = { noteId, name ->
                            viewModel.createLabel(name, attachToNoteId = noteId)
                        },
                        onToggleArchive = { entry -> viewModel.toggleArchive(entry.note) },
                        onMoveToTrash = { noteId -> viewModel.moveToTrash(noteId) },
                        onRestoreNote = { noteId -> viewModel.restoreFromTrash(noteId) },
                        onDeleteForever = { noteId -> viewModel.deleteForever(noteId) },
                        onEmptyTrash = viewModel::emptyTrash
                    )
                }

                is ScreenRoute.Editor -> {
                    NoteEditorScreen(
                        noteId = current.noteId,
                        isNewlyCreated = current.isNewlyCreated,
                        autoStartVoice = current.autoStartVoice,
                        viewModel = viewModel,
                        allLabels = labels,
                        onBack = {}
                    )
                }

                ScreenRoute.Labels -> {
                    LabelsScreen(
                        labels = labels,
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
                        gentleRemembranceEnabled = gentleRemembrance,
                        stickyQuickAddEnabled = stickyQuickAdd,
                        cloudSyncStatus = cloudSyncStatus,
                        currentLanguage = currentLanguage,
                        updaterState = updaterState,
                        onToggleGentleRemembrance = viewModel::setGentleRemembrance,
                        onToggleStickyQuickAdd = viewModel::setStickyQuickAddEnabled,
                        onSignInWithGoogle = viewModel::signInWithGoogle,
                        onSyncNow = viewModel::syncNow,
                        onSignOut = viewModel::signOut,
                        onSelectLanguage = onLanguageChanged,
                        onExportBackupJson = viewModel::exportBackupJson,
                        onImportBackupJson = viewModel::importBackupJson,
                        onImportGoogleKeepBytes = viewModel::importGoogleKeepBytes,
                        onCheckForUpdates = viewModel::checkForUpdates,
                        onBack = viewModel::returnHome
                    )
                }
            }

            // Floating Undo Snackbar sitting safely above navigation bar / dual FAB bar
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
                    containerColor = EmeraldSurfaceElevated,
                    contentColor = TextPrimary,
                    actionColor = GoldAccent,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    }
}
