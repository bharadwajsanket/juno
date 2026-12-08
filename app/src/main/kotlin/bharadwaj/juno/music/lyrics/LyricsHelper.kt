

package bharadwaj.juno.music.lyrics

import android.content.Context
import android.util.LruCache
import bharadwaj.juno.engine.lyrics.JunoLyricsEngine
import bharadwaj.juno.music.constants.LyricsProviderOrderKey
import bharadwaj.juno.music.constants.PreferredLyricsProvider
import bharadwaj.juno.music.constants.PreferredLyricsProviderKey
import bharadwaj.juno.music.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import bharadwaj.juno.music.extensions.toEnum
import bharadwaj.juno.music.models.MediaMetadata
import bharadwaj.juno.music.utils.NetworkConnectivityObserver
import bharadwaj.juno.music.utils.dataStore
import bharadwaj.juno.music.utils.reportException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

class LyricsHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val networkConnectivity: NetworkConnectivityObserver,
    private val junoLyricsEngine: JunoLyricsEngine,
) {
    
    private suspend fun resolveLyricsProviders(): List<LyricsProvider> {
        val preferences = context.dataStore.data.first()
        val orderString = preferences[LyricsProviderOrderKey].orEmpty()

        if (orderString.isNotBlank()) {
            return LyricsProviderRegistry.getOrderedProviders(orderString)
        }

        
        val preferredEnum = preferences[PreferredLyricsProviderKey]
            .toEnum(PreferredLyricsProvider.YOULYPLUS)
        val preferredName = LyricsProviderRegistry.getProviderNameForEnum(preferredEnum)
        val defaultOrder = LyricsProviderRegistry.getDefaultProviderOrder()
        val migratedOrder = listOf(preferredName) + defaultOrder.filter { it != preferredName }
        return migratedOrder.mapNotNull { LyricsProviderRegistry.getProviderByName(it) }
    }



    private val cache = LruCache<String, List<LyricsResult>>(MAX_CACHE_SIZE)
    private var currentLyricsJob: Job? = null

    suspend fun getLyrics(mediaMetadata: MediaMetadata): LyricsWithProvider {
        currentLyricsJob?.cancel()

        val cached = cache.get(mediaMetadata.id)?.firstOrNull()
        if (cached != null) {
            return LyricsWithProvider(cached.lyrics, cached.providerName)
        }

        
        
        val isNetworkAvailable = try {
            networkConnectivity.isCurrentlyConnected()
        } catch (e: Exception) {
            
            true
        }
        
        if (!isNetworkAvailable) {
            
            return LyricsWithProvider(LYRICS_NOT_FOUND, "Unknown")
        }

        val providers = resolveLyricsProviders()
        val scope = CoroutineScope(SupervisorJob())
        val deferred = scope.async {
            // Primary path: BitChord's parallel-raced LyricsRepository via :engine:lyrics
            val artistString = mediaMetadata.artists.joinToString { it.name }
            val durationMs = mediaMetadata.duration.coerceAtLeast(0) * 1000L
            val upstreamResult = runCatching {
                junoLyricsEngine.fetchLyrics(
                    videoId = mediaMetadata.id,
                    title = mediaMetadata.title,
                    artist = artistString,
                    durationMs = durationMs,
                    album = mediaMetadata.album?.title,
                )
            }.getOrNull()

            if (upstreamResult != null && upstreamResult.lines.isNotEmpty()) {
                val lrcText = upstreamResult.lines.joinToString("\n") { line ->
                    val totalMs = line.startTimeMs.coerceAtLeast(0L)
                    val mins = (totalMs / 60000L)
                    val secs = (totalMs % 60000L) / 1000L
                    val centis = (totalMs % 1000L) / 10L
                    "[%02d:%02d.%02d]%s".format(mins, secs, centis, line.text)
                }
                return@async LyricsWithProvider(lrcText, upstreamResult.providerName)
            }

            // Fallback path: JUNO's legacy sequential providers
            for (provider in providers) {
                if (provider.isEnabled(context)) {
                    try {
                        val result = provider.getLyrics(
                            mediaMetadata.id,
                            mediaMetadata.title,
                            mediaMetadata.artists.joinToString { it.name },
                            mediaMetadata.duration,
                            mediaMetadata.album?.title,
                        )
                        result.onSuccess { lyrics ->
                            return@async LyricsWithProvider(lyrics, provider.name)
                        }.onFailure {
                            reportException(it)
                        }
                    } catch (e: Exception) {
                        
                        reportException(e)
                    }
                }
            }
            return@async LyricsWithProvider(LYRICS_NOT_FOUND, "Unknown")
        }

        val result = deferred.await()
        scope.cancel()
        return result
    }

    suspend fun getAllLyrics(
        mediaId: String,
        songTitle: String,
        songArtists: String,
        duration: Int,
        album: String? = null,
        callback: (LyricsResult) -> Unit,
    ) {
        currentLyricsJob?.cancel()

        val cacheKey = "$songArtists-$songTitle".replace(" ", "")
        cache.get(cacheKey)?.let { results ->
            results.forEach {
                callback(it)
            }
            return
        }

        
        
        val isNetworkAvailable = try {
            networkConnectivity.isCurrentlyConnected()
        } catch (e: Exception) {
            
            true
        }
        
        if (!isNetworkAvailable) {
            
            return
        }

        val allResult = mutableListOf<LyricsResult>()
        val providers = resolveLyricsProviders()
        currentLyricsJob = CoroutineScope(SupervisorJob()).launch {
            providers.forEach { provider ->
                if (provider.isEnabled(context)) {
                    try {
                        provider.getAllLyrics(mediaId, songTitle, songArtists, duration, album) { lyrics ->
                            val result = LyricsResult(provider.name, lyrics)
                            allResult += result
                            callback(result)
                        }
                    } catch (e: Exception) {
                        
                        reportException(e)
                    }
                }
            }
            cache.put(cacheKey, allResult)
        }

        currentLyricsJob?.join()
    }

    fun cancelCurrentLyricsJob() {
        currentLyricsJob?.cancel()
        currentLyricsJob = null
    }

    companion object {
        private const val MAX_CACHE_SIZE = 3
    }
}

data class LyricsResult(
    val providerName: String,
    val lyrics: String,
)

data class LyricsWithProvider(
    val lyrics: String,
    val provider: String,
)