package bharadwaj.juno.music.archive

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.Preferences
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
import bharadwaj.juno.music.constants.AdaptiveNavEnabledKey
import bharadwaj.juno.music.constants.AudioNormalizationKey
import bharadwaj.juno.music.constants.AudioQualityKey
import bharadwaj.juno.music.constants.CrossfadeDurationKey
import bharadwaj.juno.music.constants.CrossfadeEnabledKey
import bharadwaj.juno.music.constants.DarkModeKey
import bharadwaj.juno.music.constants.DefaultOpenTabKey
import bharadwaj.juno.music.constants.DefaultRedirectProviderKey
import bharadwaj.juno.music.constants.DynamicThemeKey
import bharadwaj.juno.music.constants.LiquidGlassBlurScaleKey
import bharadwaj.juno.music.constants.LiquidGlassDispersionKey
import bharadwaj.juno.music.constants.LiquidGlassEnabledKey
import bharadwaj.juno.music.constants.LiquidGlassMagnifyKey
import bharadwaj.juno.music.constants.LiquidGlassOpacityKey
import bharadwaj.juno.music.constants.LiquidGlassRefractionKey
import bharadwaj.juno.music.constants.LocalProfileNameKey
import bharadwaj.juno.music.constants.MiniPlayerBackgroundStyleKey
import bharadwaj.juno.music.constants.MiniPlayerDoubleTapActionKey
import bharadwaj.juno.music.constants.MiniPlayerLongPressActionKey
import bharadwaj.juno.music.constants.MiniPlayerSwipeLeftActionKey
import bharadwaj.juno.music.constants.MiniPlayerSwipeRightActionKey
import bharadwaj.juno.music.constants.MiniPlayerTapActionKey
import bharadwaj.juno.music.constants.OnboardingCompletedKey
import bharadwaj.juno.music.constants.PlayerBackgroundStyleKey
import bharadwaj.juno.music.constants.PlayerButtonsStyleKey
import bharadwaj.juno.music.constants.PureBlackKey
import bharadwaj.juno.music.constants.PureBlackMiniPlayerKey
import bharadwaj.juno.music.constants.SelectedThemeColorKey
import bharadwaj.juno.music.constants.SlimNavBarKey
import bharadwaj.juno.music.constants.SpotifyRedirectEnabledKey
import bharadwaj.juno.music.constants.YouTubeMusicRedirectEnabledKey
import bharadwaj.juno.music.db.MusicDatabase
import bharadwaj.juno.music.db.entities.ArtistEntity
import bharadwaj.juno.music.db.entities.Event
import bharadwaj.juno.music.db.entities.PlaylistEntity
import bharadwaj.juno.music.db.entities.PlaylistSongMap
import bharadwaj.juno.music.db.entities.SongArtistMap
import bharadwaj.juno.music.db.entities.SongEntity
import bharadwaj.juno.music.eq.data.EQProfileRepository
import bharadwaj.juno.music.eq.data.ParametricEQBand
import bharadwaj.juno.music.eq.data.SavedEQProfile
import bharadwaj.juno.music.utils.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton

data class JunoImportResultSummary(
    val playlistsRestored: Int = 0,
    val playlistsSkipped: Int = 0,
    val tracksRestored: Int = 0,
    val tracksSkipped: Int = 0,
    val historyRestored: Int = 0,
    val historySkipped: Int = 0,
    val eqPresetsRestored: Int = 0,
    val missingLocalFiles: Int = 0,
    val preferencesRestored: Boolean = false,
    val warnings: List<String> = emptyList(),
)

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
            val outStream = context.contentResolver.openOutputStream(uri)
                ?: error("Unable to open destination file for .juno export")
            outStream.use { out ->
                JunoArchiveCodec.export(payload, out)
            }
            // Verify generated archive integrity on disk before reporting success.
            val verifyStream = context.contentResolver.openInputStream(uri)
                ?: error("Export completed, but unable to re-open .juno archive for verification")
            val verifyResult = verifyStream.use { input ->
                JunoArchiveCodec.readAndValidate(input)
            }
            if (verifyResult is JunoArchiveReadResult.Failure) {
                error("Export verification failed: ${verifyResult.reason}")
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
    ): Result<JunoImportResultSummary> = withContext(Dispatchers.IO) {
        runCatching {
            var playlistsRestored = 0
            var playlistsSkipped = 0
            var tracksRestored = 0
            var tracksSkipped = 0
            var historyRestored = 0
            var historySkipped = 0
            var eqPresetsRestored = 0
            var missingLocalFiles = 0
            val warnings = mutableListOf<String>()

            database.withTransaction {
                val trackLookup = (payload.libraryTracks + payload.likedTracks).associateBy { it.id }

                if (mode == JunoImportMode.REPLACE) {
                    if (JunoArchiveCategory.PLAYLISTS in categories) {
                        playlistsByCreateDateAsc().first().forEach { existingPlaylist ->
                            delete(existingPlaylist.playlist)
                        }
                    }
                    if (JunoArchiveCategory.HISTORY in categories) {
                        clearListenHistory()
                    }
                }

                if (JunoArchiveCategory.LIBRARY in categories) {
                    payload.libraryTracks.forEach { track ->
                        if (track.isLocal && !track.localPathHint.isNullOrBlank() && !File(track.localPathHint!!).exists()) {
                            missingLocalFiles++
                        }
                        val restored = upsertTrack(track, forceOverwrite = mode == JunoImportMode.REPLACE)
                        if (restored) tracksRestored++ else tracksSkipped++
                    }
                }

                if (JunoArchiveCategory.LIKED_TRACKS in categories) {
                    payload.likedTracks.forEach { track ->
                        if (track.isLocal && !track.localPathHint.isNullOrBlank() && !File(track.localPathHint!!).exists()) {
                            missingLocalFiles++
                        }
                        val restored = upsertTrack(track.copy(liked = true), forceOverwrite = mode == JunoImportMode.REPLACE)
                        if (restored) tracksRestored++ else tracksSkipped++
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
                            playlistsRestored++
                        } else {
                            playlistsSkipped++
                        }
                    }
                }

                if (JunoArchiveCategory.HISTORY in categories) {
                    val existingEventKeys = if (mode == JunoImportMode.MERGE) {
                        events().first().mapTo(HashSet()) { ev ->
                            ev.song.id to ev.event.timestamp.toInstant(ZoneOffset.UTC).toEpochMilli()
                        }
                    } else {
                        emptySet()
                    }
                    val seenKeys = HashSet(existingEventKeys)

                    payload.history.forEach { entry ->
                        val key = entry.trackId to entry.playedAtEpochMs
                        if (!seenKeys.add(key)) {
                            historySkipped++
                            return@forEach
                        }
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
                        historyRestored++
                    }
                }
            }

            var preferencesRestored = false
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
                        p.liquidGlassEnabled?.let { prefs[LiquidGlassEnabledKey] = it }

                        val extra = p.extraPreferences
                        extra[KEY_MINI_PLAYER_BG]?.let { prefs[MiniPlayerBackgroundStyleKey] = it }
                        extra[KEY_MINI_PLAYER_TAP]?.let { prefs[MiniPlayerTapActionKey] = it }
                        extra[KEY_MINI_PLAYER_DOUBLE_TAP]?.let { prefs[MiniPlayerDoubleTapActionKey] = it }
                        extra[KEY_MINI_PLAYER_SWIPE_LEFT]?.let { prefs[MiniPlayerSwipeLeftActionKey] = it }
                        extra[KEY_MINI_PLAYER_SWIPE_RIGHT]?.let { prefs[MiniPlayerSwipeRightActionKey] = it }
                        extra[KEY_MINI_PLAYER_LONG_PRESS]?.let { prefs[MiniPlayerLongPressActionKey] = it }
                        extra[KEY_PLAYER_BG]?.let { prefs[PlayerBackgroundStyleKey] = it }
                        extra[KEY_PLAYER_BUTTONS]?.let { prefs[PlayerButtonsStyleKey] = it }
                        extra[KEY_GLASS_BLUR_SCALE]?.toFloatOrNull()?.let { prefs[LiquidGlassBlurScaleKey] = it }
                        extra[KEY_GLASS_OPACITY_SCALE]?.toFloatOrNull()?.let { prefs[LiquidGlassOpacityKey] = it }
                        extra[KEY_GLASS_REFRACTION]?.toBooleanStrictOrNull()?.let { prefs[LiquidGlassRefractionKey] = it }
                        extra[KEY_GLASS_DISPERSION]?.toBooleanStrictOrNull()?.let { prefs[LiquidGlassDispersionKey] = it }
                        extra[KEY_GLASS_MAGNIFY]?.toBooleanStrictOrNull()?.let { prefs[LiquidGlassMagnifyKey] = it }
                        extra[KEY_ADAPTIVE_NAV]?.toBooleanStrictOrNull()?.let { prefs[AdaptiveNavEnabledKey] = it }
                        extra[KEY_DEFAULT_REDIRECT_PROVIDER]?.let { prefs[DefaultRedirectProviderKey] = it }
                        extra[KEY_YT_REDIRECT_ENABLED]?.toBooleanStrictOrNull()?.let { prefs[YouTubeMusicRedirectEnabledKey] = it }
                        extra[KEY_SPOTIFY_REDIRECT_ENABLED]?.toBooleanStrictOrNull()?.let { prefs[SpotifyRedirectEnabledKey] = it }
                        preferencesRestored = true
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
                    eqPresetsRestored++
                }
            }

            if (missingLocalFiles > 0) {
                warnings += "$missingLocalFiles local audio file(s) were not found on this device; metadata was preserved."
            }

            JunoImportResultSummary(
                playlistsRestored = playlistsRestored,
                playlistsSkipped = playlistsSkipped,
                tracksRestored = tracksRestored,
                tracksSkipped = tracksSkipped,
                historyRestored = historyRestored,
                historySkipped = historySkipped,
                eqPresetsRestored = eqPresetsRestored,
                missingLocalFiles = missingLocalFiles,
                preferencesRestored = preferencesRestored,
                warnings = warnings,
            )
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
                liquidGlassEnabled = prefs[LiquidGlassEnabledKey],
                extraPreferences = buildExtraPreferences(prefs),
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

    private fun buildExtraPreferences(prefs: Preferences): Map<String, String> = buildMap {
        prefs[MiniPlayerBackgroundStyleKey]?.let { put(KEY_MINI_PLAYER_BG, it) }
        prefs[MiniPlayerTapActionKey]?.let { put(KEY_MINI_PLAYER_TAP, it) }
        prefs[MiniPlayerDoubleTapActionKey]?.let { put(KEY_MINI_PLAYER_DOUBLE_TAP, it) }
        prefs[MiniPlayerSwipeLeftActionKey]?.let { put(KEY_MINI_PLAYER_SWIPE_LEFT, it) }
        prefs[MiniPlayerSwipeRightActionKey]?.let { put(KEY_MINI_PLAYER_SWIPE_RIGHT, it) }
        prefs[MiniPlayerLongPressActionKey]?.let { put(KEY_MINI_PLAYER_LONG_PRESS, it) }
        prefs[PlayerBackgroundStyleKey]?.let { put(KEY_PLAYER_BG, it) }
        prefs[PlayerButtonsStyleKey]?.let { put(KEY_PLAYER_BUTTONS, it) }
        prefs[LiquidGlassBlurScaleKey]?.let { put(KEY_GLASS_BLUR_SCALE, it.toString()) }
        prefs[LiquidGlassOpacityKey]?.let { put(KEY_GLASS_OPACITY_SCALE, it.toString()) }
        prefs[LiquidGlassRefractionKey]?.let { put(KEY_GLASS_REFRACTION, it.toString()) }
        prefs[LiquidGlassDispersionKey]?.let { put(KEY_GLASS_DISPERSION, it.toString()) }
        prefs[LiquidGlassMagnifyKey]?.let { put(KEY_GLASS_MAGNIFY, it.toString()) }
        prefs[AdaptiveNavEnabledKey]?.let { put(KEY_ADAPTIVE_NAV, it.toString()) }
        prefs[DefaultRedirectProviderKey]?.let { put(KEY_DEFAULT_REDIRECT_PROVIDER, it) }
        prefs[YouTubeMusicRedirectEnabledKey]?.let { put(KEY_YT_REDIRECT_ENABLED, it.toString()) }
        prefs[SpotifyRedirectEnabledKey]?.let { put(KEY_SPOTIFY_REDIRECT_ENABLED, it.toString()) }
    }

    private suspend fun MusicDatabase.upsertTrack(record: JunoTrackRecord, forceOverwrite: Boolean): Boolean {
        val existing = getSongById(record.id)
        val changed = if (existing == null) {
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
            true
        } else if (forceOverwrite) {
            update(
                existing.song.copy(
                    title = record.title,
                    duration = if (record.durationSec > 0) record.durationSec else existing.song.duration,
                    thumbnailUrl = record.thumbnailUrl ?: existing.song.thumbnailUrl,
                    albumId = record.albumId ?: existing.song.albumId,
                    albumName = record.albumName ?: existing.song.albumName,
                    liked = record.liked,
                    likedDate = record.likedAtEpochMs?.let {
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC)
                    } ?: existing.song.likedDate,
                    totalPlayTime = maxOf(existing.song.totalPlayTime, record.totalPlayTimeMs),
                    inLibrary = record.inLibraryAtEpochMs?.let {
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC)
                    } ?: existing.song.inLibrary,
                ),
            )
            true
        } else {
            val mergedLiked = existing.song.liked || record.liked
            val mergedPlayTime = maxOf(existing.song.totalPlayTime, record.totalPlayTimeMs)
            val mergedInLibrary = existing.song.inLibrary ?: record.inLibraryAtEpochMs?.let {
                LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC)
            }
            if (mergedLiked != existing.song.liked ||
                mergedPlayTime != existing.song.totalPlayTime ||
                mergedInLibrary != existing.song.inLibrary
            ) {
                update(
                    existing.song.copy(
                        liked = mergedLiked,
                        likedDate = existing.song.likedDate ?: record.likedAtEpochMs?.let {
                            LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC)
                        },
                        totalPlayTime = mergedPlayTime,
                        inLibrary = mergedInLibrary,
                    ),
                )
                true
            } else {
                false
            }
        }

        // Restore artist associations if missing
        if (record.artists.isNotEmpty() && songArtistMap(record.id).isEmpty()) {
            record.artists.forEachIndexed { index, artistName ->
                val trimmed = artistName.trim()
                if (trimmed.isNotEmpty()) {
                    val artist = artistByName(trimmed) ?: ArtistEntity(
                        id = ArtistEntity.generateArtistId(),
                        name = trimmed,
                    ).also { insert(it) }
                    insert(
                        SongArtistMap(
                            songId = record.id,
                            artistId = artist.id,
                            position = index,
                        ),
                    )
                }
            }
        }

        return changed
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

        private const val KEY_MINI_PLAYER_BG = "mini_player_background_style"
        private const val KEY_MINI_PLAYER_TAP = "mini_player_tap_action"
        private const val KEY_MINI_PLAYER_DOUBLE_TAP = "mini_player_double_tap_action"
        private const val KEY_MINI_PLAYER_SWIPE_LEFT = "mini_player_swipe_left_action"
        private const val KEY_MINI_PLAYER_SWIPE_RIGHT = "mini_player_swipe_right_action"
        private const val KEY_MINI_PLAYER_LONG_PRESS = "mini_player_long_press_action"
        private const val KEY_PLAYER_BG = "player_background_style"
        private const val KEY_PLAYER_BUTTONS = "player_buttons_style"
        private const val KEY_GLASS_BLUR_SCALE = "liquid_glass_blur_scale"
        private const val KEY_GLASS_OPACITY_SCALE = "liquid_glass_opacity_scale"
        private const val KEY_GLASS_REFRACTION = "liquid_glass_refraction_enabled"
        private const val KEY_GLASS_DISPERSION = "liquid_glass_dispersion_enabled"
        private const val KEY_GLASS_MAGNIFY = "liquid_glass_magnify_enabled"
        private const val KEY_ADAPTIVE_NAV = "adaptive_nav_enabled"
        private const val KEY_DEFAULT_REDIRECT_PROVIDER = "default_redirect_provider"
        private const val KEY_YT_REDIRECT_ENABLED = "youtube_music_redirect_enabled"
        private const val KEY_SPOTIFY_REDIRECT_ENABLED = "spotify_redirect_enabled"
    }
}
