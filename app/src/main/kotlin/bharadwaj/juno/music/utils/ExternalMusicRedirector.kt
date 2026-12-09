package bharadwaj.juno.music.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import bharadwaj.juno.music.constants.MusicRedirectProvider
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

data class RedirectTrackMetadata(
    val mediaId: String,
    val title: String,
    val artists: List<String> = emptyList(),
    val album: String? = null,
)

data class SpotifyCandidate(
    val trackId: String,
    val title: String,
    val artists: List<String> = emptyList(),
    val album: String? = null,
    val isExplicit: Boolean = false,
)

data class RedirectTarget(
    val provider: MusicRedirectProvider,
    val appUri: String?,
    val webUri: String,
    val targetPackage: String?,
    val queryUsed: String,
)

/**
 * Resolves metadata-aware external redirect intents for YouTube Music and Spotify.
 * Performs no authentication, streaming, or library modification.
 */
object ExternalMusicRedirector {

    const val YOUTUBE_MUSIC_PACKAGE = "com.google.android.apps.youtube.music"
    const val SPOTIFY_PACKAGE = "com.spotify.music"
    const val MIN_MATCH_CONFIDENCE = 0.55f

    private val NOISE_BRACKETS_REGEX = Regex(
        """[\(\[]\s*(official\s*(music\s*)?video|official\s*audio|lyric\s*video|lyrics|audio|hd|4k|from\s+["']?[^)\]]+["']?)\s*[\)\]]""",
        RegexOption.IGNORE_CASE,
    )
    private val FEAT_REGEX = Regex("""\b(feat\.?|ft\.?)\b.*$""", RegexOption.IGNORE_CASE)
    private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}\s]""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    fun buildTarget(
        provider: MusicRedirectProvider,
        metadata: RedirectTrackMetadata,
        verifiedSpotifyCandidate: SpotifyCandidate? = null,
    ): Result<RedirectTarget> = when (provider) {
        MusicRedirectProvider.YOUTUBE_MUSIC -> buildYouTubeMusicTarget(metadata)
        MusicRedirectProvider.SPOTIFY -> buildSpotifyTarget(metadata, verifiedSpotifyCandidate)
    }

    fun buildYouTubeMusicTarget(metadata: RedirectTrackMetadata): Result<RedirectTarget> {
        val id = metadata.mediaId.trim()
        val isRemoteYouTubeId = id.isNotEmpty() &&
            !id.startsWith("content://", ignoreCase = true) &&
            !id.startsWith("file://", ignoreCase = true) &&
            !id.startsWith("LA") &&
            !id.contains("/")

        if (isRemoteYouTubeId) {
            val webUrl = "https://music.youtube.com/watch?v=${urlEncode(id)}"
            return Result.success(
                RedirectTarget(
                    provider = MusicRedirectProvider.YOUTUBE_MUSIC,
                    appUri = webUrl,
                    webUri = webUrl,
                    targetPackage = YOUTUBE_MUSIC_PACKAGE,
                    queryUsed = id,
                ),
            )
        }

        val query = buildSearchQuery(metadata)
            ?: return Result.failure(IllegalArgumentException("Insufficient metadata to open on YouTube Music"))
        val webUrl = "https://music.youtube.com/search?q=${urlEncode(query)}"
        return Result.success(
            RedirectTarget(
                provider = MusicRedirectProvider.YOUTUBE_MUSIC,
                appUri = webUrl,
                webUri = webUrl,
                targetPackage = YOUTUBE_MUSIC_PACKAGE,
                queryUsed = query,
            ),
        )
    }

    fun buildSpotifyTarget(
        metadata: RedirectTrackMetadata,
        verifiedCandidate: SpotifyCandidate? = null,
    ): Result<RedirectTarget> {
        if (verifiedCandidate != null &&
            verifiedCandidate.trackId.isNotBlank() &&
            scoreSpotifyCandidate(metadata, verifiedCandidate) >= MIN_MATCH_CONFIDENCE
        ) {
            val trackId = urlEncode(verifiedCandidate.trackId.trim())
            return Result.success(
                RedirectTarget(
                    provider = MusicRedirectProvider.SPOTIFY,
                    appUri = "spotify:track:$trackId",
                    webUri = "https://open.spotify.com/track/$trackId",
                    targetPackage = SPOTIFY_PACKAGE,
                    queryUsed = "${verifiedCandidate.title} ${verifiedCandidate.artists.firstOrNull().orEmpty()}".trim(),
                ),
            )
        }

        val query = buildSearchQuery(metadata)
            ?: return Result.failure(IllegalArgumentException("Insufficient metadata to open on Spotify"))
        val pathEncoded = encodeSpotifySearchPath(query)
        return Result.success(
            RedirectTarget(
                provider = MusicRedirectProvider.SPOTIFY,
                appUri = "spotify:search:$pathEncoded",
                webUri = "https://open.spotify.com/search/$pathEncoded",
                targetPackage = SPOTIFY_PACKAGE,
                queryUsed = query,
            ),
        )
    }

    /**
     * Scores candidate track similarity against [metadata] in [0f..1f].
     * Penalizes version mismatches (remix, live, unplugged, acoustic, instrumental).
     */
    fun scoreSpotifyCandidate(
        metadata: RedirectTrackMetadata,
        candidate: SpotifyCandidate,
    ): Float {
        val reqTitle = normalizeTitle(metadata.title)
        val candTitle = normalizeTitle(candidate.title)
        if (reqTitle.isEmpty() || candTitle.isEmpty()) return 0f

        val titleScore = tokenSimilarity(reqTitle, candTitle)
        if (titleScore < 0.35f) return 0f

        val reqArtist = normalizeTokens(metadata.artists.joinToString(" "))
        val candArtist = normalizeTokens(candidate.artists.joinToString(" "))
        val artistScore = when {
            reqArtist.isEmpty() || candArtist.isEmpty() -> 0.5f
            else -> tokenSimilarity(reqArtist.joinToString(" "), candArtist.joinToString(" "))
        }

        val reqAlbum = metadata.album?.let { normalizeTitle(it) }.orEmpty()
        val candAlbum = candidate.album?.let { normalizeTitle(it) }.orEmpty()
        val albumBonus = if (reqAlbum.isNotEmpty() && candAlbum.isNotEmpty() && tokenSimilarity(reqAlbum, candAlbum) >= 0.6f) {
            0.08f
        } else {
            0f
        }

        val reqTags = extractVersionTags(metadata.title)
        val candTags = extractVersionTags(candidate.title)
        val versionPenalty = if (reqTags != candTags) 0.25f else 0f

        return (titleScore * 0.60f + artistScore * 0.40f + albumBonus - versionPenalty).coerceIn(0f, 1f)
    }

    fun openTarget(context: Context, target: RedirectTarget): Result<Unit> {
        if (target.appUri != null && target.targetPackage != null) {
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(target.appUri)).apply {
                setPackage(target.targetPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(appIntent)
                return Result.success(Unit)
            } catch (_: ActivityNotFoundException) {
                // Fall through to web fallback when target app is not installed
            } catch (_: SecurityException) {
                // Fall through to web fallback
            }
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(target.webUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(webIntent)
        }
    }

    internal fun buildSearchQuery(metadata: RedirectTrackMetadata): String? {
        val cleanTitle = normalizeTitle(metadata.title)
        if (cleanTitle.isEmpty()) return null
        val primaryArtist = metadata.artists.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        return if (primaryArtist.isNotEmpty()) {
            "$cleanTitle $primaryArtist"
        } else {
            cleanTitle
        }
    }

    internal fun normalizeTitle(raw: String): String {
        return raw
            .replace(NOISE_BRACKETS_REGEX, " ")
            .replace(FEAT_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    private fun extractVersionTags(raw: String): Set<String> {
        val lower = raw.lowercase(Locale.US)
        val tags = mutableSetOf<String>()
        if ("remix" in lower) tags += "remix"
        if ("live" in lower) tags += "live"
        if ("acoustic" in lower) tags += "acoustic"
        if ("unplugged" in lower) tags += "unplugged"
        if ("instrumental" in lower) tags += "instrumental"
        return tags
    }

    private fun normalizeTokens(text: String): Set<String> {
        return text
            .lowercase(Locale.US)
            .replace(NON_ALNUM_REGEX, " ")
            .split(MULTI_SPACE_REGEX)
            .filter { it.isNotBlank() }
            .toSet()
    }

    private fun tokenSimilarity(a: String, b: String): Float {
        val tokensA = normalizeTokens(a)
        val tokensB = normalizeTokens(b)
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0f
        val intersection = tokensA.intersect(tokensB).size.toFloat()
        val union = tokensA.union(tokensB).size.toFloat()
        return if (union == 0f) 0f else intersection / union
    }

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun encodeSpotifySearchPath(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
