

package bharadwaj.juno.music.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.Switch
import androidx.compose.runtime.collectAsState
import bharadwaj.juno.core.archive.JUNO_ARCHIVE_FORMAT_VERSION
import bharadwaj.juno.core.archive.JunoImportMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import bharadwaj.juno.music.LocalPlayerAwareWindowInsets
import bharadwaj.juno.music.R
import bharadwaj.juno.music.db.entities.Song
import bharadwaj.juno.music.ui.component.IconButton
import bharadwaj.juno.music.ui.component.Material3SettingsGroup
import bharadwaj.juno.music.ui.component.Material3SettingsItem
import bharadwaj.juno.music.ui.menu.AddToPlaylistDialogOnline
import bharadwaj.juno.music.ui.menu.CsvColumnMappingDialog
import bharadwaj.juno.music.ui.menu.CsvImportProgressDialog
import bharadwaj.juno.music.ui.menu.LoadingScreen
import bharadwaj.juno.music.ui.utils.backToMain
import bharadwaj.juno.music.viewmodels.BackupRestoreViewModel
import bharadwaj.juno.music.viewmodels.ConvertedSongLog
import bharadwaj.juno.music.viewmodels.CsvImportState
import bharadwaj.juno.music.utils.rememberPreference
import android.app.backup.BackupManager
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding

enum class BackupSubScreen { MAIN, IMPORT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupAndRestore(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: BackupRestoreViewModel = hiltViewModel(),
) {
    var importedTitle by remember { mutableStateOf("") }
    val importedSongs = remember { mutableStateListOf<Song>() }
    var showChoosePlaylistDialogOnline by rememberSaveable {
        mutableStateOf(false)
    }

    var isProgressStarted by rememberSaveable {
        mutableStateOf(false)
    }

    var progressPercentage by rememberSaveable {
        mutableIntStateOf(0)
    }

    
    var csvImportState by remember { mutableStateOf<CsvImportState?>(null) }
    var showCsvColumnMapping by rememberSaveable { mutableStateOf(false) }
    var showCsvImportProgress by rememberSaveable { mutableStateOf(false) }
    var csvImportProgress by rememberSaveable { mutableIntStateOf(0) }
    val csvRecentLogs = remember { mutableStateListOf<ConvertedSongLog>() }
    var pendingCsvUri by remember { mutableStateOf<android.net.Uri?>(null) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val junoArchiveState by viewModel.junoArchiveState.collectAsState()
    var showPrepareUninstallDialog by rememberSaveable { mutableStateOf(false) }

    val junoExportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            if (uri != null) {
                viewModel.exportJunoArchive(context, uri)
            }
        }
    val junoImportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                viewModel.inspectJunoArchive(uri)
            }
        }

    val backupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            if (uri != null) {
                viewModel.backup(context, uri)
            }
        }
    val restoreLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                viewModel.restore(context, uri)
            }
        }
    val importPlaylistFromCsv =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            pendingCsvUri = uri
            val previewState = viewModel.previewCsvFile(context, uri)
            csvImportState = previewState
            showCsvColumnMapping = true
        }
    val importM3uLauncherOnline = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val result = viewModel.loadM3UOnline(context, uri)
        importedSongs.clear()
        importedSongs.addAll(result)

        if (importedSongs.isNotEmpty()) {
            showChoosePlaylistDialogOnline = true
        }
    }

    var currentScreen by rememberSaveable { mutableStateOf(BackupSubScreen.MAIN) }

    BackHandler(enabled = currentScreen != BackupSubScreen.MAIN) {
        currentScreen = BackupSubScreen.MAIN
    }

    Crossfade(targetState = currentScreen, label = "BackupSubScreen") { screen ->
        Column(
            Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(
                Modifier.windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Top
                    )
                )
            )

            when (screen) {
                BackupSubScreen.MAIN -> {
                    Material3SettingsGroup(
                        title = "JUNO Personal Archive (.juno)",
                        items = listOf(
                            Material3SettingsItem(
                                title = { Text("Export Personal Data") },
                                description = {
                                    val last = junoArchiveState.lastExportAt
                                    val info = if (last != null) "Last export: $last • Format v$JUNO_ARCHIVE_FORMAT_VERSION"
                                    else "Portable .juno archive (Format v$JUNO_ARCHIVE_FORMAT_VERSION) • No account required"
                                    Text(info)
                                },
                                icon = painterResource(R.drawable.backup),
                                onClick = {
                                    val dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                                    junoExportLauncher.launch("juno-backup-$dateStr.juno")
                                }
                            ),
                            Material3SettingsItem(
                                title = { Text("Import Personal Data") },
                                description = { Text("Validate and restore playlists, likes, preferences & EQ from .juno") },
                                icon = painterResource(R.drawable.restore),
                                onClick = {
                                    junoImportLauncher.launch(arrayOf("*/*"))
                                }
                            ),
                            Material3SettingsItem(
                                title = { Text("Prepare for Uninstall / Back Up My Data") },
                                description = { Text("Save a verified .juno archive before uninstalling or switching devices") },
                                icon = painterResource(R.drawable.lock_open),
                                onClick = { showPrepareUninstallDialog = true }
                            )
                        )
                    )
                    junoArchiveState.statusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                    junoArchiveState.errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                    }
                    Spacer(modifier = Modifier.padding(8.dp))

                    Material3SettingsGroup(
                        title = "Legacy & Playlist Tools",
                        items = listOf(
                            Material3SettingsItem(
                                title = { Text("Local Backup (Legacy ZIP)") },
                                description = { Text("Create a manual zip backup of your data") },
                                icon = painterResource(R.drawable.backup),
                                onClick = {
                                    val formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                                    backupLauncher.launch(
                                        "${context.getString(R.string.app_name)}_${
                                            LocalDateTime.now().format(formatter)
                                        }.backup"
                                    )
                                }
                            ),
                            Material3SettingsItem(
                                title = { Text("Import") },
                                description = { Text("Restore legacy backups or import Spotify / M3U / CSV") },
                                icon = painterResource(R.drawable.restore),
                                onClick = { currentScreen = BackupSubScreen.IMPORT }
                            )
                        )
                    )
                }
                BackupSubScreen.IMPORT -> {
                    Material3SettingsGroup(
                        title = "Import Data",
                        items = listOf(
                            Material3SettingsItem(
                                title = { Text("Import from Spotify") },
                                icon = painterResource(R.drawable.ic_spotify),
                                onClick = { navController.navigate("settings/spotify_import") }
                            ),
                            Material3SettingsItem(
                                title = { Text("Import from local file") },
                                icon = painterResource(R.drawable.restore),
                                onClick = {
                                    restoreLauncher.launch(arrayOf("application/octet-stream"))
                                }
                            ),
                            Material3SettingsItem(
                                title = { Text("Import 'm3u' Playlist") },
                                icon = painterResource(R.drawable.playlist_add),
                                onClick = {
                                    importM3uLauncherOnline.launch(arrayOf("audio/*"))
                                }
                            ),
                            Material3SettingsItem(
                                title = { Text("Import 'csv' Playlist") },
                                icon = painterResource(R.drawable.playlist_add),
                                onClick = {
                                    importPlaylistFromCsv.launch(arrayOf("text/csv", "text/comma-separated-values", "application/csv", "text/plain"))
                                }
                            )
                        )
                    )
                }
            }
        }
    }
    val titleRes = when (currentScreen) {
        BackupSubScreen.MAIN -> stringResource(R.string.backup_restore)
        BackupSubScreen.IMPORT -> "Import"
    }

    TopAppBar(
        title = { Text(titleRes) },
        navigationIcon = {
            IconButton(
                onClick = {
                    if (currentScreen != BackupSubScreen.MAIN) {
                        currentScreen = BackupSubScreen.MAIN
                    } else {
                        navController.navigateUp()
                    }
                },
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        }
    )

    if (showPrepareUninstallDialog) {
        AlertDialog(
            onDismissRequest = { showPrepareUninstallDialog = false },
            title = { Text("Prepare for Uninstall") },
            text = {
                Text(
                    text = "Uninstalling JUNO normally removes private local app data.\n\n" +
                        "Android Auto Backup is enabled for your database and settings, but its availability depends on your device backup settings and Google account.\n\n" +
                        "To guarantee recovery after reinstalling, export a verified .juno archive containing your playlists, liked songs, listening history, play counts, profile name, appearance, mini-player, and equalizer settings to a folder you control.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPrepareUninstallDialog = false
                        val dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                        junoExportLauncher.launch("juno-uninstall-backup-$dateStr.juno")
                    },
                ) {
                    Text("Export .juno Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrepareUninstallDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    junoArchiveState.pendingImportSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissPendingJunoImport() },
            title = { Text("Import .juno Archive") },
            text = {
                Column {
                    Text(
                        text = "Source: ${summary.manifest.sourceApp.name} v${summary.manifest.sourceApp.versionName} (Schema v${summary.manifest.dataSchemaVersion})",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("• Playlists: ${summary.playlistCount}")
                    Text("• Liked tracks: ${summary.likedTrackCount}")
                    Text("• Library tracks: ${summary.libraryTrackCount}")
                    Text("• History entries: ${summary.historyCount}")
                    Text("• EQ presets: ${summary.eqPresetCount}")
                    if (summary.warnings.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        summary.warnings.forEach { warning ->
                            Text(
                                text = "Note: $warning",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmJunoImport(JunoImportMode.MERGE) }) {
                    Text("Merge")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { viewModel.confirmJunoImport(JunoImportMode.REPLACE) }) {
                    Text("Replace")
                }
            },
        )
    }

    AddToPlaylistDialogOnline(
        isVisible = showChoosePlaylistDialogOnline,
        allowSyncing = false,
        initialTextFieldValue = importedTitle,
        songs = importedSongs,
        onDismiss = { showChoosePlaylistDialogOnline = false },
        onProgressStart = { newVal -> isProgressStarted = newVal },
        onPercentageChange = { newPercentage -> progressPercentage = newPercentage }
    )

    LaunchedEffect(progressPercentage, isProgressStarted) {
        if (isProgressStarted && progressPercentage == 99) {
            delay(10000)
            if (progressPercentage == 99) {
                isProgressStarted = false
                progressPercentage = 0
            }
        }
    }

    LoadingScreen(
        isVisible = isProgressStarted,
        value = progressPercentage,
    )

    
    csvImportState?.let { state ->
        CsvColumnMappingDialog(
            isVisible = showCsvColumnMapping,
            csvState = state,
            onDismiss = {
                showCsvColumnMapping = false
                csvImportState = null
            },
            onConfirm = { mappingState ->
                showCsvColumnMapping = false
                csvImportState = mappingState
                pendingCsvUri?.let { uri ->
                    showCsvImportProgress = true
                    coroutineScope.launch(Dispatchers.Default) {
                        val result = viewModel.importPlaylistFromCsv(
                            context,
                            uri,
                            mappingState,
                            onProgress = { progress ->
                                csvImportProgress = progress
                            },
                            onLogUpdate = { logs ->
                                csvRecentLogs.clear()
                                csvRecentLogs.addAll(logs)
                            },
                        )
                        importedSongs.clear()
                        importedSongs.addAll(result)
                        if (result.isNotEmpty()) {
                            showCsvImportProgress = false
                            csvImportProgress = 0
                            csvRecentLogs.clear()
                            showChoosePlaylistDialogOnline = true
                        }
                    }
                }
            },
        )

        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Bottom
                )
            )
        )
        Spacer(Modifier.height(32.dp))
    }

    
    CsvImportProgressDialog(
        isVisible = showCsvImportProgress,
        progress = csvImportProgress,
        recentLogs = csvRecentLogs.toList(),
        onDismiss = {
            
        },
    )
}

