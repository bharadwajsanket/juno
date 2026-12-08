package bharadwaj.juno.music.archive

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import bharadwaj.juno.core.archive.JunoArchiveCategory
import bharadwaj.juno.core.archive.JunoArchiveCodec
import bharadwaj.juno.core.archive.JunoArchiveManifest
import bharadwaj.juno.core.archive.JunoArchivePayload
import bharadwaj.juno.core.archive.JunoArchiveReadResult
import bharadwaj.juno.core.archive.JunoEqPresetRecord
import bharadwaj.juno.core.archive.JunoEqualizerData
import bharadwaj.juno.core.archive.JunoHistoryEntry
import bharadwaj.juno.core.archive.JunoImportMode
import bharadwaj.juno.core.archive.JunoPlaylistRecord
import bharadwaj.juno.core.archive.JunoPlaylistTrackRef
import bharadwaj.juno.core.archive.JunoPreferencesData
import bharadwaj.juno.core.archive.JunoProfileData
import bharadwaj.juno.core.archive.JunoSourceAppInfo
import bharadwaj.juno.core.archive.JunoTrackRecord
import bharadwaj.juno.music.BuildConfig
import bharadwaj.juno.music.constants.AudioNormalizationKey
import bharadwaj.juno.music.constants.AudioQualityKey
import bharadwaj.juno.music.constants.CrossfadeDurationKey
import bharadwaj.juno.music.constants.CrossfadeEnabledKey
import bharadwaj.juno.music.constants.DarkModeKey
import bharadwaj.juno.music.constants.DefaultOpenTabKey
import bharadwaj.juno.music.constants.DynamicThemeKey
import bharadwaj.juno.music.constants.LocalProfileNameKey
import bharadwaj.juno.music.constants.OnboardingCompletedKey
import bharadwaj.juno.music.constants.PureBlackKey
import bharadwaj.juno.music.constants.PureBlackMiniPlayerKey
import bharadwaj.juno.music.constants.SelectedThemeColorKey
import bharadwaj.juno.music.constants.SlimNavBarKey
import bharadwaj.juno.music.db.MusicDatabase
import bharadwaj.juno.music.db.entities.Event
import bharadwaj.juno.music.db.entities.PlaylistEntity
import bharadwaj.juno.music.db.entities.PlaylistSongMap
import bharadwaj.juno.music.db.entities.SongEntity
import bharadwaj.juno.music.eq.data.EQProfileRepository
import bharadwaj.juno.music.eq.data.ParametricEQBand
import bharadwaj.juno.music.eq.data.SavedEQProfile
import bharadwaj.juno.music.utils.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges [:core:archive]'s portable `.juno` format with JUNO's Room
 * [MusicDatabase], DataStore preferences, and [EQProfileRepository].
 *
 * Explicitly excludes credentials, OAuth/Spotify tokens, cookies, and
 * copyrighted audio files.
 */
@Singleton
class JunoArchiveManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val eqRepository: EQProfileRepository,
) {

    suspend fun exportToUri(uri: Uri): Result<JunoArchivePayload> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildPayload()
            val stream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination file for .juno export")
            stream.use { out ->
                JunoArchiveCodec.export(payload, out)
            }
            payload
        }
    }

    suspend fun inspectUri(uri: Uri): JunoArchiveReadResult = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri)
            ?: return@withContext JunoArchiveReadResult.Failure("Unable to open selected .juno file")
        stream.use { input ->
            JunoArchiveCodec.readAndValidate(input)
        }
    }

    suspend fun importPayload(
        payload: JunoArchivePayload,
        mode: JunoImportMode,
        categories: Set<JunoArchiveCategory> = JunoArchiveCategory.entries.toSet(),
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            database.withTransaction {
                val trackLookup = (payload.libraryTracks + payload.likedTracks).associateBy { it.id }

                if (JunoArchiveCategory.LIBRARY in categories) {
                    payload.libraryTracks.forEach { track ->
                        upsertTrack(track, forceOverwrite = mode == JunoImportMode.REPLACE)
                    }
                }

                if (JunoArchiveCategory.LIKED_TRACKS in categories) {
                    payload.likedTracks.forEach { track ->
                        upsertTrack(track.copy(liked = true), forceOverwrite = mode == JunoImportMode.REPLACE)
                    }
                }

                if (JunoArchiveCategory.PLAYLISTS in categories) {
                    payload.playlists.forEach { playlistRecord ->
                        val existing = getPlaylistById(playlistRecord.id)
                        if (existing == null || mode == JunoImportMode.REPLACE) {
                            if (existing != null) {
                                delete(existing.playlist)
                            }
                            insert(
                                PlaylistEntity(
                                    id = playlistRecord.id,
                                    name = playlistRecord.name,
                                    browseId = playlistRecord.browseId,
                                    isEditable = playlistRecord.isEditable,
                                    createdAt = playlistRecord.createdAtEpochMs?.let {
                                        LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC)
                                    } ?: LocalDateTime.now(),
                                ),
                            )
                            playlistRecord.tracks.sortedBy { it.position }.forEach { ref ->
                                if (getSongById(ref.trackId) == null) {
                                    trackLookup[ref.trackId]?.let { upsertTrack(it, forceOverwrite = false) }
                                        ?: insert(SongEntity(id = ref.trackId, title = ref.trackId))
                                }
                                insert(
                                    PlaylistSongMap(
                                        playlistId = playlistRecord.id,
                                        songId = ref.trackId,
                                        position = ref.position,
                                    ),
                                )
                            }
                        }
                    }
                }

                if (JunoArchiveCategory.HISTORY in categories) {
                    payload.history.forEach { entry ->
                        if (getSongById(entry.trackId) == null) {
                            trackLookup[entry.trackId]?.let { upsertTrack(it, forceOverwrite = false) }
                                ?: insert(SongEntity(id = entry.trackId, title = entry.trackId))
                        }
                        insert(
                            Event(
                                songId = entry.trackId,
                                timestamp = LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(entry.playedAtEpochMs),
                                    ZoneOffset.UTC,
                                ),
                                playTime = entry.playDurationMs,
                            ),
                        )
                    }
                }
            }

            if (JunoArchiveCategory.PROFILE in categories || JunoArchiveCategory.PREFERENCES in categories) {
                context.dataStore.edit { prefs ->
                    if (JunoArchiveCategory.PROFILE in categories) {
                        payload.profile.displayName?.let { prefs[LocalProfileNameKey] = it }
                        if (payload.profile.onboardingCompleted) {
                            prefs[OnboardingCompletedKey] = true
                        }
                    }
                    if (JunoArchiveCategory.PREFERENCES in categories) {
                        val p = payload.preferences
                        p.darkMode?.let { prefs[DarkModeKey] = it }
                        p.dynamicTheme?.let { prefs[DynamicThemeKey] = it }
                        p.pureBlack?.let { prefs[PureBlackKey] = it }
                        p.pureBlackMiniPlayer?.let { prefs[PureBlackMiniPlayerKey] = it }
                        p.selectedThemeColor?.let { prefs[SelectedThemeColorKey] = it }
                        p.slimNavBar?.let { prefs[SlimNavBarKey] = it }
                        p.defaultOpenTab?.let { prefs[DefaultOpenTabKey] = it }
                        p.audioQuality?.let { prefs[AudioQualityKey] = it }
                        p.audioNormalization?.let { prefs[AudioNormalizationKey] = it }
                        p.crossfadeEnabled?.let { prefs[CrossfadeEnabledKey] = it }
                        p.crossfadeDurationMs?.let { prefs[CrossfadeDurationKey] = it.toFloat() }
                    }
                }
            }

            if (JunoArchiveCategory.EQUALIZER in categories) {
                payload.equalizer.customPresets.forEach { preset ->
                    val bands = preset.bandGainsDb.mapIndexed { idx, gain ->
                        ParametricEQBand(
                            frequency = DEFAULT_EQ_FREQS.getOrElse(idx) { 1000.0 },
                            gain = gain.toDouble(),
                            q = 1.0,
                        )
                    }
                    eqRepository.saveProfile(
                        SavedEQProfile(
                            id = "juno-import-${preset.name.lowercase().replace(' ', '-')}",
                            name = preset.name,
                            deviceModel = "Imported",
                            bands = bands,
                            preamp = preset.preampDb.toDouble(),
                            isCustom = true,
                            isActive = preset.name == payload.equalizer.activePresetName,
                        ),
                    )
                }
            }
        }
    }

    private suspend fun buildPayload(): JunoArchivePayload {
        val prefs = context.dataStore.data.first()
        val allSongs = database.allSongs().first()
        val likedSongs = database.likedSongsByRowIdAsc().first()
        val events = database.events().first()
        val playlists = database.playlistsByCreateDateAsc().first()

        val playlistRecords = playlists.map { pl ->
            val plWithSongs = database.playlistSongs(pl.id).first()
            JunoPlaylistRecord(
                id = pl.id,
                name = pl.playlist.name,
                browseId = pl.playlist.browseId,
                isEditable = pl.playlist.isEditable,
                createdAtEpochMs = pl.playlist.createdAt?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
                tracks = plWithSongs.mapIndexed { index, playlistSong ->
                    JunoPlaylistTrackRef(
                        trackId = playlistSong.song.id,
                        position = index,
                    )
                },
            )
        }

        val eqProfiles = eqRepository.profiles.value
        val activeEq = eqRepository.activeProfile.value

        return JunoArchivePayload(
            manifest = JunoArchiveManifest(
                exportedAt = Instant.now().toString(),
                sourceApp = JunoSourceAppInfo(
                    name = "JUNO",
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                ),
            ),
            profile = JunoProfileData(
                displayName = prefs[LocalProfileNameKey],
                onboardingCompleted = prefs[OnboardingCompletedKey] ?: false,
            ),
            preferences = JunoPreferencesData(
                darkMode = prefs[DarkModeKey],
                dynamicTheme = prefs[DynamicThemeKey],
                pureBlack = prefs[PureBlackKey],
                pureBlackMiniPlayer = prefs[PureBlackMiniPlayerKey],
                selectedThemeColor = prefs[SelectedThemeColorKey],
                slimNavBar = prefs[SlimNavBarKey],
                defaultOpenTab = prefs[DefaultOpenTabKey],
                audioQuality = prefs[AudioQualityKey],
                audioNormalization = prefs[AudioNormalizationKey],
                crossfadeEnabled = prefs[CrossfadeEnabledKey],
                crossfadeDurationMs = prefs[CrossfadeDurationKey]?.toInt(),
            ),
            playlists = playlistRecords,
            likedTracks = likedSongs.map { it.toArchiveRecord() },
            libraryTracks = allSongs.map { it.toArchiveRecord() },
            history = events.map { ev ->
                JunoHistoryEntry(
                    trackId = ev.song.id,
                    playedAtEpochMs = ev.event.timestamp.toInstant(ZoneOffset.UTC).toEpochMilli(),
                    playDurationMs = ev.event.playTime,
                )
            },
            equalizer = JunoEqualizerData(
                enabled = activeEq != null,
                activePresetName = activeEq?.name,
                customPresets = eqProfiles.map { profile ->
                    JunoEqPresetRecord(
                        name = profile.name,
                        bandGainsDb = profile.bands.map { it.gain.toFloat() },
                        preampDb = profile.preamp.toFloat(),
                    )
                },
            ),
        )
    }

    private suspend fun MusicDatabase.upsertTrack(record: JunoTrackRecord, forceOverwrite: Boolean) {
        val existing = getSongById(record.id)
        if (existing == null) {
            insert(
                SongEntity(
                    id = record.id,
                    title = record.title,
                    duration = record.durationSec,
                    thumbnailUrl = record.thumbnailUrl,
                    albumId = record.albumId,
                    albumName = record.albumName,
                    liked = record.liked,
                    likedDate = record.likedAtEpochMs?.let {
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC)
                    },
                    totalPlayTime = record.totalPlayTimeMs,
                    inLibrary = record.inLibraryAtEpochMs?.let {
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC)
                    },
                    isLocal = record.isLocal,
                ),
            )
        } else if (forceOverwrite) {
            update(
                existing.song.copy(
                    title = record.title,
                    liked = record.liked,
                    totalPlayTime = maxOf(existing.song.totalPlayTime, record.totalPlayTimeMs),
                ),
            )
        }
    }

    private fun bharadwaj.juno.music.db.entities.Song.toArchiveRecord() = JunoTrackRecord(
        id = id,
        title = song.title,
        artists = artists.map { it.name },
        albumId = song.albumId,
        albumName = song.albumName,
        durationSec = song.duration,
        thumbnailUrl = song.thumbnailUrl,
        isLocal = song.isLocal,
        source = if (song.isLocal) "local" else "youtube",
        liked = song.liked,
        likedAtEpochMs = song.likedDate?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
        inLibraryAtEpochMs = song.inLibrary?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
        totalPlayTimeMs = song.totalPlayTime,
    )

    companion object {
        private val DEFAULT_EQ_FREQS = listOf(60.0, 150.0, 400.0, 1000.0, 2500.0, 6000.0, 14000.0)
    }
}
