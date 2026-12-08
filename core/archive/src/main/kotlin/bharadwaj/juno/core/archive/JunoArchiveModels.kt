package bharadwaj.juno.core.archive

import kotlinx.serialization.Serializable

const val JUNO_ARCHIVE_FORMAT = "juno-personal-archive"
const val JUNO_ARCHIVE_FORMAT_VERSION = 1
const val JUNO_DATA_SCHEMA_VERSION = 1

@Serializable
data class JunoSourceAppInfo(
    val name: String = "JUNO",
    val versionName: String,
    val versionCode: Int,
)

@Serializable
data class JunoArchiveManifest(
    val format: String = JUNO_ARCHIVE_FORMAT,
    val formatVersion: Int = JUNO_ARCHIVE_FORMAT_VERSION,
    val dataSchemaVersion: Int = JUNO_DATA_SCHEMA_VERSION,
    val exportedAt: String,
    val sourceApp: JunoSourceAppInfo,
    val capabilities: List<String> = listOf(
        "profile",
        "preferences",
        "playlists",
        "liked_tracks",
        "library",
        "history",
        "equalizer",
        "assets",
    ),
    val checksumAlgorithm: String = "SHA-256",
)

@Serializable
data class JunoProfileData(
    val displayName: String? = null,
    val onboardingCompleted: Boolean = false,
)

@Serializable
data class JunoPreferencesData(
    val darkMode: String? = null,
    val dynamicTheme: Boolean? = null,
    val pureBlack: Boolean? = null,
    val pureBlackMiniPlayer: Boolean? = null,
    val selectedThemeColor: Int? = null,
    val slimNavBar: Boolean? = null,
    val defaultOpenTab: String? = null,
    val audioQuality: String? = null,
    val audioNormalization: Boolean? = null,
    val crossfadeEnabled: Boolean? = null,
    val crossfadeDurationMs: Int? = null,
    val liquidGlassEnabled: Boolean? = null,
    val shuffleMode: Boolean? = null,
    val repeatMode: Int? = null,
    val extraPreferences: Map<String, String> = emptyMap(),
)

@Serializable
data class JunoTrackRecord(
    val id: String,
    val title: String,
    val artists: List<String> = emptyList(),
    val albumId: String? = null,
    val albumName: String? = null,
    val durationSec: Int = -1,
    val thumbnailUrl: String? = null,
    val isLocal: Boolean = false,
    val localPathHint: String? = null,
    val source: String = "youtube",
    val liked: Boolean = false,
    val likedAtEpochMs: Long? = null,
    val inLibraryAtEpochMs: Long? = null,
    val totalPlayTimeMs: Long = 0L,
)

@Serializable
data class JunoPlaylistTrackRef(
    val trackId: String,
    val position: Int,
    val addedAtEpochMs: Long? = null,
)

@Serializable
data class JunoPlaylistRecord(
    val id: String,
    val name: String,
    val description: String? = null,
    val browseId: String? = null,
    val isEditable: Boolean = true,
    val artworkAssetPath: String? = null,
    val createdAtEpochMs: Long? = null,
    val tracks: List<JunoPlaylistTrackRef> = emptyList(),
)

@Serializable
data class JunoHistoryEntry(
    val trackId: String,
    val playedAtEpochMs: Long,
    val playDurationMs: Long = 0L,
)

@Serializable
data class JunoEqPresetRecord(
    val name: String,
    val bandGainsDb: List<Float>,
    val preampDb: Float = 0f,
)

@Serializable
data class JunoEqualizerData(
    val enabled: Boolean = false,
    val activePresetName: String? = null,
    val customPresets: List<JunoEqPresetRecord> = emptyList(),
)

@Serializable
data class JunoChecksums(
    val algorithm: String = "SHA-256",
    val entries: Map<String, String> = emptyMap(),
)

data class JunoArchivePayload(
    val manifest: JunoArchiveManifest,
    val profile: JunoProfileData = JunoProfileData(),
    val preferences: JunoPreferencesData = JunoPreferencesData(),
    val playlists: List<JunoPlaylistRecord> = emptyList(),
    val likedTracks: List<JunoTrackRecord> = emptyList(),
    val libraryTracks: List<JunoTrackRecord> = emptyList(),
    val history: List<JunoHistoryEntry> = emptyList(),
    val equalizer: JunoEqualizerData = JunoEqualizerData(),
    val assets: Map<String, ByteArray> = emptyMap(),
)

enum class JunoImportMode {
    MERGE,
    REPLACE,
}

enum class JunoArchiveCategory {
    PROFILE,
    PREFERENCES,
    PLAYLISTS,
    LIKED_TRACKS,
    LIBRARY,
    HISTORY,
    EQUALIZER,
}

data class JunoArchiveSummary(
    val manifest: JunoArchiveManifest,
    val playlistCount: Int,
    val likedTrackCount: Int,
    val libraryTrackCount: Int,
    val historyCount: Int,
    val eqPresetCount: Int,
    val localTrackCount: Int,
    val warnings: List<String> = emptyList(),
)

sealed class JunoArchiveReadResult {
    data class Success(
        val payload: JunoArchivePayload,
        val summary: JunoArchiveSummary,
    ) : JunoArchiveReadResult()

    data class Failure(
        val reason: String,
        val cause: Throwable? = null,
    ) : JunoArchiveReadResult()
}
