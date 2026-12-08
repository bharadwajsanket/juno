package bharadwaj.juno.core.model

/**
 * Target audio quality tier selected by the user in JUNO settings.
 */
enum class PlaybackQualityTier(val maxBitrateKbps: Int) {
    LOW(64),
    NORMAL(128),
    HIGH(256),
    LOSSLESS(Int.MAX_VALUE),
}

/**
 * JUNO-owned representation of a resolved audio stream returned by the engine.
 */
data class ResolvedStreamSpec(
    val trackId: String,
    val streamUrl: String,
    val mimeType: String?,
    val bitrateKbps: Int?,
    val expiresAtEpochMs: Long?,
)

/**
 * JUNO-owned representation of a single synchronized or plain lyric line.
 */
data class JunoLyricLine(
    val startTimeMs: Long,
    val text: String,
    val words: List<JunoLyricWord> = emptyList(),
)

data class JunoLyricWord(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val text: String,
)

/**
 * JUNO-owned lyrics payload returned by [:engine:lyrics].
 */
data class JunoLyricsResult(
    val providerName: String,
    val isWordSynced: Boolean,
    val lines: List<JunoLyricLine>,
)
