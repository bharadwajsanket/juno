

package bharadwaj.juno.music.viewmodels

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import bharadwaj.juno.music.MainActivity
import bharadwaj.juno.music.R
import bharadwaj.juno.core.archive.JunoArchiveCategory
import bharadwaj.juno.core.archive.JunoArchivePayload
import bharadwaj.juno.core.archive.JunoArchiveReadResult
import bharadwaj.juno.core.archive.JunoArchiveSummary
import bharadwaj.juno.core.archive.JunoImportMode
import bharadwaj.juno.music.archive.JunoArchiveManager
import bharadwaj.juno.music.db.InternalDatabase
import bharadwaj.juno.music.db.MusicDatabase
import bharadwaj.juno.music.db.entities.ArtistEntity
import bharadwaj.juno.music.db.entities.Song
import bharadwaj.juno.music.db.entities.SongEntity
import bharadwaj.juno.music.extensions.div
import bharadwaj.juno.music.extensions.tryOrNull
import bharadwaj.juno.music.extensions.zipInputStream
import bharadwaj.juno.music.extensions.zipOutputStream
import bharadwaj.juno.music.playback.MusicService
import bharadwaj.juno.music.playback.MusicService.Companion.PERSISTENT_QUEUE_FILE
import bharadwaj.juno.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.lifecycle.viewModelScope
import timber.log.Timber
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import javax.inject.Inject
import kotlin.system.exitProcess

data class CsvImportState(
    val previewRows: List<List<String>> = emptyList(),
    val artistColumnIndex: Int = 0,
    val titleColumnIndex: Int = 1,
    val urlColumnIndex: Int = -1,
    val hasHeader: Boolean = true,
)

data class ConvertedSongLog(
    val title: String,
    val artists: String,
)

data class JunoArchiveUiState(
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastExportAt: String? = null,
    val pendingImportPayload: JunoArchivePayload? = null,
    val pendingImportSummary: JunoArchiveSummary? = null,
)

@HiltViewModel
class BackupRestoreViewModel @Inject constructor(
    val database: MusicDatabase,
    private val junoArchiveManager: JunoArchiveManager,
) : ViewModel() {

    private val _junoArchiveState = MutableStateFlow(JunoArchiveUiState())
    val junoArchiveState: StateFlow<JunoArchiveUiState> = _junoArchiveState.asStateFlow()

    fun exportJunoArchive(context: Context, uri: Uri) {
        viewModelScope.launch {
            _junoArchiveState.value = _junoArchiveState.value.copy(
                isBusy = true,
                statusMessage = null,
                errorMessage = null,
            )
            junoArchiveManager.exportToUri(uri).onSuccess { payload ->
                _junoArchiveState.value = _junoArchiveState.value.copy(
                    isBusy = false,
                    lastExportAt = payload.manifest.exportedAt,
                    statusMessage = "Exported ${payload.playlists.size} playlists, ${payload.likedTracks.size} liked tracks, and ${payload.libraryTracks.size} library tracks to .juno archive.",
                )
            }.onFailure { err ->
                reportException(err)
                _junoArchiveState.value = _junoArchiveState.value.copy(
                    isBusy = false,
                    errorMessage = err.message ?: "Failed to export .juno archive.",
                )
            }
        }
    }

    fun inspectJunoArchive(uri: Uri) {
        viewModelScope.launch {
            _junoArchiveState.value = _junoArchiveState.value.copy(
                isBusy = true,
                statusMessage = null,
                errorMessage = null,
                pendingImportPayload = null,
                pendingImportSummary = null,
            )
            when (val result = junoArchiveManager.inspectUri(uri)) {
                is JunoArchiveReadResult.Success -> {
                    _junoArchiveState.value = _junoArchiveState.value.copy(
                        isBusy = false,
                        pendingImportPayload = result.payload,
                        pendingImportSummary = result.summary,
                    )
                }
                is JunoArchiveReadResult.Failure -> {
                    _junoArchiveState.value = _junoArchiveState.value.copy(
                        isBusy = false,
                        errorMessage = result.reason,
                    )
                }
            }
        }
    }

    fun confirmJunoImport(
        mode: JunoImportMode,
        categories: Set<JunoArchiveCategory> = JunoArchiveCategory.entries.toSet(),
    ) {
        val payload = _junoArchiveState.value.pendingImportPayload ?: return
        viewModelScope.launch {
            _junoArchiveState.value = _junoArchiveState.value.copy(
                isBusy = true,
                statusMessage = null,
                errorMessage = null,
            )
            junoArchiveManager.importPayload(payload, mode, categories).onSuccess { summary ->
                val details = buildString {
                    append("Imported .juno (${mode.name.lowercase()}): ")
                    append("${summary.playlistsRestored} playlists, ")
                    append("${summary.tracksRestored} tracks, ")
                    append("${summary.historyRestored} history restored")
                    val skipped = summary.playlistsSkipped + summary.tracksSkipped + summary.historySkipped
                    if (skipped > 0) append(" ($skipped skipped)")
                    if (summary.missingLocalFiles > 0) append(" • ${summary.missingLocalFiles} local files missing")
                }
                _junoArchiveState.value = _junoArchiveState.value.copy(
                    isBusy = false,
                    pendingImportPayload = null,
                    pendingImportSummary = null,
                    statusMessage = details,
                )
            }.onFailure { err ->
                reportException(err)
                _junoArchiveState.value = _junoArchiveState.value.copy(
                    isBusy = false,
                    errorMessage = err.message ?: "Failed to import .juno archive.",
                )
            }
        }
    }

    fun dismissPendingJunoImport() {
        _junoArchiveState.value = _junoArchiveState.value.copy(
            pendingImportPayload = null,
            pendingImportSummary = null,
        )
    }

    fun backup(context: Context, uri: Uri) {
        runCatching {
            context.applicationContext.contentResolver.openOutputStream(uri)?.use {
                it.buffered().zipOutputStream().use { outputStream ->
                    (context.filesDir / "datastore" / SETTINGS_FILENAME).inputStream().buffered()
                        .use { inputStream ->
                            outputStream.putNextEntry(ZipEntry(SETTINGS_FILENAME))
                            inputStream.copyTo(outputStream)
                        }
                    runBlocking(Dispatchers.IO) {
                        database.checkpoint()
                    }
                    FileInputStream(database.openHelper.writableDatabase.path).use { inputStream ->
                        outputStream.putNextEntry(ZipEntry(InternalDatabase.DB_NAME))
                        inputStream.copyTo(outputStream)
                    }
                }
            }
        }.onSuccess {
            Toast.makeText(context, R.string.backup_create_success, Toast.LENGTH_SHORT).show()
        }.onFailure {
            reportException(it)
            Toast.makeText(context, R.string.backup_create_failed, Toast.LENGTH_SHORT).show()
        }
    }

    fun restore(context: Context, uri: Uri) {
        runCatching {
            Timber.tag("RESTORE").i("Starting restore from URI: $uri")
            context.applicationContext.contentResolver.openInputStream(uri)?.use { raw ->
                raw.zipInputStream().use { inputStream ->
                    var entry = tryOrNull { inputStream.nextEntry } 
                    var foundAny = false
                    while (entry != null) {
                        Timber.tag("RESTORE").i("Found zip entry: ${entry.name}")
                        when (entry.name) {
                            SETTINGS_FILENAME -> {
                                Timber.tag("RESTORE").i("Restoring settings to datastore")
                                foundAny = true
                                (context.filesDir / "datastore" / SETTINGS_FILENAME).outputStream()
                                    .use { outputStream ->
                                        inputStream.copyTo(outputStream)
                                    }
                            }
                            InternalDatabase.DB_NAME -> {
                                Timber.tag("RESTORE").i("Restoring DB (entry = ${entry.name})")
                                foundAny = true
                                
                                val tempFile = java.io.File(context.cacheDir, "temp_restore.db")
                                java.io.FileOutputStream(tempFile).use { outputStream ->
                                    inputStream.copyTo(outputStream)
                                }
                                
                                var backupVersion = 0
                                runCatching {
                                    java.io.RandomAccessFile(tempFile, "r").use { raf ->
                                        raf.seek(60)
                                        backupVersion = raf.readInt()
                                    }
                                }
                                
                                if (backupVersion > 35) {
                                    Timber.tag("RESTORE").e("Backup version ($backupVersion) > current version (35)")
                                    kotlinx.coroutines.runBlocking(Dispatchers.Main) {
                                        Toast.makeText(context, context.getString(R.string.restore_failed) + ": Backup is from a newer app version.", Toast.LENGTH_LONG).show()
                                    }
                                    tempFile.delete()
                                    return
                                }
                                
                                try {
                                    val dbPath = database.openHelper.writableDatabase.path ?: throw Exception("Database path is null")
                                    runBlocking(Dispatchers.IO) { database.checkpoint() }
                                    database.close()
                                    Timber.tag("RESTORE").i("Overwriting DB at path: $dbPath")
                                    
                                    val dbFile = java.io.File(dbPath)
                                    val walFile = java.io.File(dbPath + "-wal")
                                    val shmFile = java.io.File(dbPath + "-shm")
                                    
                                    if (walFile.exists()) {
                                        walFile.delete()
                                        Timber.tag("RESTORE").i("Deleted existing WAL file")
                                    }
                                    if (shmFile.exists()) {
                                        shmFile.delete()
                                        Timber.tag("RESTORE").i("Deleted existing SHM file")
                                    }

                                    tempFile.copyTo(dbFile, overwrite = true)
                                    tempFile.delete()
                                    Timber.tag("RESTORE").i("DB overwrite complete")
                                } catch (e: Exception) {
                                    Timber.tag("RESTORE").e(e, "Due to new architecture this backup can't be restored")
                                    kotlinx.coroutines.runBlocking(Dispatchers.Main) {
                                        Toast.makeText(context, "Due to new architecture, this backup can't be restored", Toast.LENGTH_LONG).show()
                                    }
                                    tempFile.delete()
                                    return
                                }
                            }
                            else -> {
                                Timber.tag("RESTORE").i("Skipping unexpected entry: ${entry.name}")
                            }
                        }
                        entry = tryOrNull { inputStream.nextEntry } 
                    }
                    if (!foundAny) {
                        Timber.tag("RESTORE").w("No expected entries found in archive")
                    }
                }
            } ?: run {
                Timber.tag("RESTORE").e("Could not open input stream for uri: $uri")
            }

            context.stopService(Intent(context, MusicService::class.java))
            context.filesDir.resolve(PERSISTENT_QUEUE_FILE).delete()
            val restartIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            context.startActivity(restartIntent)
            exitProcess(0)
        }.onFailure {
            reportException(it)
            Timber.tag("RESTORE").e(it, "Due to new architecture this backup can't be restored")
            Toast.makeText(context, "Due to new architecture, this backup can't be restored", Toast.LENGTH_SHORT).show()
        }
    }

    fun previewCsvFile(context: Context, uri: Uri): CsvImportState {
        val previewRows = mutableListOf<List<String>>()
        val csvState: CsvImportState
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val lines = stream.bufferedReader().readLines()
                val rowsToPreview = lines.take(6).map { parseCsvLine(it) }
                previewRows.addAll(rowsToPreview)

                val hasHeader = lines.isNotEmpty() && lines[0].contains(",")
                csvState = CsvImportState(
                    previewRows = previewRows,
                    hasHeader = hasHeader,
                )
                return csvState
            }
        }.onFailure {
            reportException(it)
            Toast.makeText(context, "Failed to preview CSV file", Toast.LENGTH_SHORT).show()
        }
        return CsvImportState()
    }

    fun importPlaylistFromCsv(
        context: Context,
        uri: Uri,
        columnMapping: CsvImportState,
        onProgress: (Int) -> Unit = {},
        onLogUpdate: (List<ConvertedSongLog>) -> Unit = {},
    ): ArrayList<Song> {
        val songs = arrayListOf<Song>()
        val recentLogs = mutableListOf<ConvertedSongLog>()

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val lines = stream.bufferedReader().readLines()
                val startIndex = if (columnMapping.hasHeader) 1 else 0
                val totalLines = lines.size - startIndex

                lines.drop(startIndex).forEachIndexed { index, line ->
                    val parts = parseCsvLine(line)

                    if (parts.isNotEmpty()) {
                        if (columnMapping.artistColumnIndex < parts.size && columnMapping.titleColumnIndex < parts.size) {
                            val title = parts[columnMapping.titleColumnIndex].trim()
                            val artistStr = parts[columnMapping.artistColumnIndex].trim()
                            val url = if (columnMapping.urlColumnIndex >= 0 && columnMapping.urlColumnIndex < parts.size) {
                                parts[columnMapping.urlColumnIndex].trim()
                            } else {
                                ""
                            }

                            if (title.isNotEmpty() && artistStr.isNotEmpty()) {
                                val artists = artistStr.split(";", ",").map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                    .map { ArtistEntity(id = "", name = it) }

                                val mockSong = Song(
                                    song = SongEntity(
                                        id = "",
                                        title = title,
                                    ),
                                    artists = artists,
                                )
                                songs.add(mockSong)

                                
                                val logEntry = ConvertedSongLog(
                                    title = title,
                                    artists = artists.joinToString(", ") { it.name },
                                )
                                recentLogs.add(0, logEntry)
                                if (recentLogs.size > 3) {
                                    recentLogs.removeAt(recentLogs.size - 1)
                                }
                                onLogUpdate(recentLogs.toList())
                            }
                        }
                    }

                    
                    val progress = ((index + 1) * 100) / totalLines
                    onProgress(progress.coerceIn(0, 99))
                }
            }
        }.onFailure {
            reportException(it)
            Timber.tag("CSV_IMPORT").e(it, "CSV import failed")
            Toast.makeText(
                context,
                "Failed to import CSV file",
                Toast.LENGTH_SHORT
            ).show()
        }

        if (songs.isEmpty()) {
            Toast.makeText(
                context,
                "No songs found. Invalid file, or perhaps no song matches were found.",
                Toast.LENGTH_SHORT
            ).show()
        }
        return songs
    }

    fun importPlaylistFromCsv(context: Context, uri: Uri): ArrayList<Song> {
        
        return importPlaylistFromCsv(context, uri, CsvImportState())
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var current = StringBuilder()
        var inQuotes = false

        for (char in line) {
            when {
                char == '"' -> inQuotes = !inQuotes
                char == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current = StringBuilder()
                }
                else -> current.append(char)
            }
        }
        result.add(current.toString())
        return result.map { it.trim().trim('"') }
    }

    fun loadM3UOnline(
        context: Context,
        uri: Uri,
    ): ArrayList<Song> {
        val songs = ArrayList<Song>()

        runCatching {
            context.applicationContext.contentResolver.openInputStream(uri)?.use { stream ->
                val lines = stream.bufferedReader().readLines()
                if (lines.first().startsWith("#EXTM3U")) {
                    lines.forEachIndexed { _, rawLine ->
                        if (rawLine.startsWith("#EXTINF:")) {
                            
                            val artists =
                                rawLine.substringAfter("#EXTINF:").substringAfter(',').substringBefore(" - ").split(';')
                            val title = rawLine.substringAfter("#EXTINF:").substringAfter(',').substringAfter(" - ")

                            val mockSong = Song(
                                song = SongEntity(
                                    id = "",
                                    title = title,
                                ),
                                artists = artists.map { ArtistEntity("", it) },
                            )
                            songs.add(mockSong)

                        }
                    }
                }
            }
        }

        if (songs.isEmpty()) {
            Toast.makeText(
                context,
                "No songs found. Invalid file, or perhaps no song matches were found.",
                Toast.LENGTH_SHORT
            ).show()
        }
        return songs
    }

    companion object {
        const val SETTINGS_FILENAME = "settings.preferences_pb"
    }
}
