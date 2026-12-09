package bharadwaj.juno.music.utils

import android.content.Context
import android.widget.Toast
import androidx.navigation.NavHostController
import bharadwaj.juno.music.models.toMediaMetadata
import bharadwaj.juno.music.playback.PlayerConnection
import bharadwaj.juno.music.playback.queues.YouTubeQueue
import com.music.innertube.YouTube
import com.music.innertube.models.AlbumItem
import com.music.innertube.models.ArtistItem
import com.music.innertube.models.PlaylistItem
import com.music.innertube.models.SongItem
import com.music.innertube.models.WatchEndpoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

enum class SpotifyLinkType(val pathSegment: String) {
    TRACK("track"),
    ALBUM("album"),
    PLAYLIST("playlist"),
    ARTIST("artist"),
}

data class ParsedSpotifyLink(
    val type: SpotifyLinkType,
    val id: String,
    val canonicalUrl: String,
)

/**
 * Parses and resolves inbound Spotify music links (`open.spotify.com` & `spotify:`)
 * using Spotify's public unauthenticated oEmbed metadata endpoint and YouTube Music search.
 */
object SpotifyLinkHandler {

    private val SPOTIFY_URL_REGEX = Regex(
        """https?://open\.spotify\.com/[^\s]+|spotify:(?:track|album|playlist|artist):[A-Za-z0-9]+""",
        RegexOption.IGNORE_CASE,
    )
    private val VALID_SPOTIFY_ID_REGEX = Regex("""^[A-Za-z0-9]{10,40}$""")

    fun isSpotifyUri(rawText: String?): Boolean {
        if (rawText.isNullOrBlank()) return false
        return SPOTIFY_URL_REGEX.containsMatchIn(rawText)
    }

    fun parse(rawUriOrText: String): Result<ParsedSpotifyLink> {
        val extracted = SPOTIFY_URL_REGEX.find(rawUriOrText.trim())?.value
            ?: return Result.failure(IllegalArgumentException("Not a supported Spotify link"))

        if (extracted.startsWith("spotify:", ignoreCase = true)) {
            val parts = extracted.split(":")
            if (parts.size < 3) {
                return Result.failure(IllegalArgumentException("Malformed Spotify URI"))
            }
            val type = SpotifyLinkType.entries.firstOrNull {
                it.pathSegment.equals(parts[1], ignoreCase = true)
            } ?: return Result.failure(IllegalArgumentException("Unsupported Spotify content type: ${parts[1]}"))
            val id = parts[2].trim()
            if (!VALID_SPOTIFY_ID_REGEX.matches(id)) {
                return Result.failure(IllegalArgumentException("Invalid Spotify identifier"))
            }
            return Result.success(
                ParsedSpotifyLink(
                    type = type,
                    id = id,
                    canonicalUrl = "https://open.spotify.com/${type.pathSegment}/$id",
                ),
            )
        }

        val uri = runCatching { java.net.URI(extracted) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Malformed Spotify URL"))
        if (!uri.host.equals("open.spotify.com", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Unsupported Spotify host: ${uri.host}"))
        }

        val segments = (uri.path ?: "")
            .split("/")
            .filter { it.isNotBlank() }
            .toMutableList()
        if (segments.firstOrNull()?.startsWith("intl-", ignoreCase = true) == true) {
            segments.removeAt(0)
        }
        if (segments.size < 2) {
            return Result.failure(IllegalArgumentException("Incomplete Spotify URL"))
        }

        val typeStr = segments[0].lowercase(Locale.US)
        val type = SpotifyLinkType.entries.firstOrNull { it.pathSegment == typeStr }
            ?: return Result.failure(IllegalArgumentException("Unsupported Spotify content type: $typeStr"))

        val id = segments[1].trim()
        if (!VALID_SPOTIFY_ID_REGEX.matches(id)) {
            return Result.failure(IllegalArgumentException("Invalid Spotify identifier"))
        }

        return Result.success(
            ParsedSpotifyLink(
                type = type,
                id = id,
                canonicalUrl = "https://open.spotify.com/${type.pathSegment}/$id",
            ),
        )
    }

    suspend fun resolveAndOpen(
        parsed: ParsedSpotifyLink,
        navController: NavHostController,
        playerConnection: PlayerConnection?,
        context: Context,
    ) {
        val metadataQuery = withContext(Dispatchers.IO) {
            fetchPublicOEmbedTitle(parsed.canonicalUrl)
        }
        if (metadataQuery.isNullOrBlank()) {
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    "Unable to resolve Spotify ${parsed.type.pathSegment}. Check your connection.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
            return
        }

        val filter = when (parsed.type) {
            SpotifyLinkType.TRACK -> YouTube.SearchFilter.FILTER_SONG
            SpotifyLinkType.ALBUM -> YouTube.SearchFilter.FILTER_ALBUM
            SpotifyLinkType.PLAYLIST -> YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST
            SpotifyLinkType.ARTIST -> YouTube.SearchFilter.FILTER_ARTIST
        }

        val searchResult = withContext(Dispatchers.IO) {
            YouTube.search(metadataQuery, filter)
        }.getOrNull()

        val firstMatch = searchResult?.items?.firstOrNull()
        withContext(Dispatchers.Main) {
            when {
                parsed.type == SpotifyLinkType.TRACK && firstMatch is SongItem -> {
                    if (playerConnection != null) {
                        playerConnection.playQueue(
                            YouTubeQueue(
                                WatchEndpoint(videoId = firstMatch.id),
                                firstMatch.toMediaMetadata(),
                            ),
                        )
                    } else {
                        navController.navigate("search/${URLEncoder.encode(metadataQuery, "UTF-8")}")
                    }
                }
                parsed.type == SpotifyLinkType.ALBUM && firstMatch is AlbumItem -> {
                    navController.navigate("album/${firstMatch.id}")
                }
                parsed.type == SpotifyLinkType.PLAYLIST && firstMatch is PlaylistItem -> {
                    navController.navigate("online_playlist/${firstMatch.id}")
                }
                parsed.type == SpotifyLinkType.ARTIST && firstMatch is ArtistItem -> {
                    navController.navigate("artist/${firstMatch.id}")
                }
                else -> {
                    navController.navigate("search/${URLEncoder.encode(metadataQuery, "UTF-8")}")
                }
            }
        }
    }

    internal fun fetchPublicOEmbedTitle(canonicalUrl: String): String? {
        return runCatching {
            val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
            val conn = (URL("https://open.spotify.com/oembed?url=$encoded").openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            conn.useDisconnect {
                if (conn.responseCode !in 200..299) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                json.optString("title").trim().takeIf { it.isNotEmpty() }
            }
        }.getOrNull()
    }

    private inline fun <T> HttpURLConnection.useDisconnect(block: () -> T): T {
        return try {
            block()
        } finally {
            disconnect()
        }
    }
}
