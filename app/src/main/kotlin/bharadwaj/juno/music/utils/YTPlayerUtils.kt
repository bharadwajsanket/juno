

package bharadwaj.juno.music.utils

import android.net.ConnectivityManager
import android.util.Log
import androidx.media3.common.PlaybackException
import com.music.innertube.NewPipeExtractor
import com.music.innertube.YouTube
import com.music.innertube.models.YouTubeClient
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_CREATOR
import bharadwaj.juno.music.utils.BotDetectionMitigator
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_43_32
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_61_48
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_1_65_10
import com.music.innertube.models.YouTubeClient.Companion.ANDROID_VR_NO_AUTH
import com.music.innertube.models.YouTubeClient.Companion.IOS
import com.music.innertube.models.YouTubeClient.Companion.IPADOS
import com.music.innertube.models.YouTubeClient.Companion.MOBILE
import com.music.innertube.models.YouTubeClient.Companion.TVHTML5
import com.music.innertube.models.YouTubeClient.Companion.TVHTML5_SIMPLY_EMBEDDED_PLAYER
import com.music.innertube.models.YouTubeClient.Companion.VISIONOS
import com.music.innertube.models.YouTubeClient.Companion.WEB
import com.music.innertube.models.YouTubeClient.Companion.WEB_CREATOR
import com.music.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.music.innertube.models.response.PlayerResponse
import bharadwaj.juno.core.model.PlaybackQualityTier
import bharadwaj.juno.engine.playback.JunoStreamResolver
import bharadwaj.juno.music.constants.AudioQuality
import bharadwaj.juno.music.utils.cipher.CipherDeobfuscator
import bharadwaj.juno.music.utils.YTPlayerUtils.MAIN_CLIENT
import bharadwaj.juno.music.utils.YTPlayerUtils.STREAM_FALLBACK_CLIENTS
import bharadwaj.juno.music.utils.YTPlayerUtils.validateStatus
import bharadwaj.juno.music.utils.potoken.PoTokenGenerator
import bharadwaj.juno.music.utils.potoken.PoTokenResult
import bharadwaj.juno.music.utils.sabr.EjsNTransformSolver
import bharadwaj.juno.music.utils.PlaybackLogLevel
import bharadwaj.juno.music.utils.PlaybackLogManager
import com.music.innertube.models.IpVersion
import okhttp3.Dns
import okhttp3.OkHttpClient
import timber.log.Timber
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.io.IOException
import kotlinx.coroutines.flow.first

object YTPlayerUtils {
    private const val logTag = "YTPlayerUtils"
    private const val TAG = "YTPlayerUtils"
    private var hasShownLosslessToast = false
    private var hasShownSaavnToast = false

    suspend fun refreshVisitorData(): Result<String> {
        return YouTube.refreshVisitorData()
    }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .dns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                val addresses = Dns.SYSTEM.lookup(hostname)
                return when (YouTube.ipVersion) {
                    IpVersion.IPV4 -> addresses.filter { it is Inet4Address }.ifEmpty { addresses }
                    IpVersion.IPV6 -> addresses.filter { it is Inet6Address }.ifEmpty { addresses }
                    IpVersion.AUTO -> addresses
                }
            }
        })
        .proxySelector(object : ProxySelector() {
            override fun select(uri: URI?): List<Proxy> = listOfNotNull(YouTube.proxy ?: Proxy.NO_PROXY)
            override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) {
                Timber.tag(TAG).e(ioe, "Proxy connection failed for URI: $uri")
            }
        })
        .proxyAuthenticator { _, response ->
            YouTube.proxyAuth?.let { auth ->
                response.request.newBuilder()
                    .header("Proxy-Authorization", auth)
                    .build()
            } ?: response.request
        }
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    private val poTokenGenerator = PoTokenGenerator()
    private val junoStreamResolver = JunoStreamResolver()

    
    private val MAIN_CLIENT: YouTubeClient = WEB_REMIX

    private val METADATA_CLIENT: YouTubeClient = WEB_REMIX

    private val STREAM_FALLBACK_CLIENTS: Array<YouTubeClient> = arrayOf(
        ANDROID_VR_1_65_10,
        IOS,
        TVHTML5,
        ANDROID_CREATOR,
        WEB_REMIX,
        IPADOS,
        VISIONOS,
        WEB_CREATOR
    )

    data class PlaybackData(
        val audioConfig: PlayerResponse.PlayerConfig.AudioConfig?,
        val videoDetails: PlayerResponse.VideoDetails?,
        val playbackTracking: PlayerResponse.PlaybackTracking?,
        val format: PlayerResponse.StreamingData.Format,
        val streamUrl: String,
        val streamExpiresInSeconds: Int,
        val isSaavnStream: Boolean = false,
        val userAgent: String? = null,
        val headers: Map<String, String>? = null,
    )
    
    suspend fun playerResponseForPlayback(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
        context: android.content.Context? = null,
        knownArtist: String? = null,
        knownTitle: String? = null,
        knownDurationMs: Long? = null,
        isDownload: Boolean = false
    ): Result<PlaybackData> {
        val showFallbackToast = context?.let { 
            it.dataStore.data.first()[bharadwaj.juno.music.constants.ShowAudioFallbackToastKey] 
        } ?: true

        var losslessFailed = false
        if (audioQuality == AudioQuality.LOSSLESS) {
            var qobuzAttempt: Result<PlaybackData>? = null
            var lastException: Exception? = null
            for (attempt in 1..3) {
                try {
                    qobuzAttempt = kotlinx.coroutines.withTimeoutOrNull(15000L) {
                        val metadata = playerResponseForMetadata(videoId).getOrNull()
                        val title = knownTitle ?: metadata?.videoDetails?.title
                        val author = knownArtist ?: metadata?.videoDetails?.author?.replace(" - Topic", "")
                        if (title != null && author != null) {
                            val qobuzClient = bharadwaj.juno.music.utils.qobuz.QobuzApiClient()
                            val queryArtist = author
                            val queryTitle = title
                            val durationSeconds = metadata?.videoDetails?.lengthSeconds?.toLongOrNull()
                            val durationMs = knownDurationMs ?: (if (durationSeconds != null) durationSeconds * 1000L else null)
                            
                            var bestMatch: bharadwaj.juno.music.utils.qobuz.QobuzTrack? = null
                            for (term in qobuzSearchTerms(queryArtist, queryTitle)) {
                                val searchResult = runCatching { qobuzClient.search(term) }.getOrNull() ?: continue
                                val candidates = searchResult.tracks?.items ?: continue
                                val validCandidates = candidates.filter {
                                    val streamable = it.streamable ?: false
                                    val maxDepth = it.maximumBitDepth ?: 0
                                    streamable && maxDepth >= 16
                                }
                                val sorted = validCandidates.sortedByDescending { confidence(queryArtist, queryTitle, durationMs, it) }
                                if (sorted.isNotEmpty()) {
                                    val top = sorted.first()
                                    if (confidence(queryArtist, queryTitle, durationMs, top) >= 0.5f) {
                                        bestMatch = top
                                        break
                                    }
                                }
                            }
    
                            if (bestMatch != null) {
                                val downloadData = qobuzClient.getFileUrl(bestMatch.id)
                                val url = downloadData.url
                                if (url != null) {
                                    val format = PlayerResponse.StreamingData.Format(
                                        itag = 0,
                                        mimeType = "audio/flac; codecs=\"flac\"",
                                        bitrate = (bestMatch.maximumSamplingRate * 1000 * bestMatch.maximumBitDepth * 2).toInt(),
                                        audioSampleRate = (bestMatch.maximumSamplingRate * 1000).toInt(),
                                        contentLength = 0L,
                                        url = url,
                                        cipher = null,
                                        signatureCipher = null,
                                        audioQuality = "LOSSLESS",
                                        fps = null,
                                        width = null,
                                        height = null,
                                        quality = "lossless",
                                        qualityLabel = null,
                                        averageBitrate = null,
                                        approxDurationMs = null,
                                        audioChannels = null,
                                        loudnessDb = null,
                                        lastModified = null,
                                        audioTrack = null
                                    )
                                    val playbackData = PlaybackData(
                                        audioConfig = null,
                                        videoDetails = metadata?.videoDetails,
                                        playbackTracking = null,
                                        format = format,
                                        streamUrl = url,
                                        streamExpiresInSeconds = 3600 // 1 hour for squid
                                    )
                                    return@withTimeoutOrNull Result.success(playbackData)
                                } else {
                                    throw Exception("Download URL is null")
                                }
                            } else {
                                throw Exception("No streamable match found on Qobuz")
                            }
                        } else {
                            throw Exception("Missing title or artist for lookup")
                        }
                    }
                    if (qobuzAttempt == null) {
                        lastException = Exception("Timeout fetching Qobuz stream")
                    }
                } catch (e: Exception) {
                    lastException = e
                }
                
                if (qobuzAttempt != null && qobuzAttempt.isSuccess) {
                    break
                }
            }
            if (qobuzAttempt != null && qobuzAttempt.isSuccess) {
                return qobuzAttempt
            } else {
                losslessFailed = true
                Timber.tag(TAG).e(lastException, "Qobuz resolution failed, falling back to Saavn")
                context?.let {
                    if (showFallbackToast && !hasShownLosslessToast) {
                        hasShownLosslessToast = true
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            if (isDownload) {
                                android.widget.Toast.makeText(it, "Lossless download unavailable, falling back to Saavn (320kbps)", android.widget.Toast.LENGTH_LONG).show()
                            } else {
                                android.widget.Toast.makeText(it, "Lossless stream unavailable, falling back to Saavn (320kbps)", android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            }
        }
        
        var saavnFailed = false
        if (audioQuality == AudioQuality.SAAVN || losslessFailed) {
            var saavnAttempt: Result<PlaybackData>? = null
            var lastException: Exception? = null
            
            Timber.tag(TAG).d("JioSaavn streaming enabled (via SAAVN) — trying Saavn for videoId=$videoId")
            try {
                saavnAttempt = kotlinx.coroutines.withTimeoutOrNull(15000L) {
                    val metadata = playerResponseForMetadata(videoId).getOrNull()
                    val title = knownTitle ?: metadata?.videoDetails?.title.orEmpty()
                    val artist = knownArtist ?: metadata?.videoDetails?.author?.replace(" - Topic", "").orEmpty()

                    if (title.isBlank()) throw Exception("Title is blank")

                    val query = "$title $artist"
                        .replace("&", " ")
                        .replace(",", " ")
                        .replace(Regex("(?i)\\s*-\\s*topic\\b"), "")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                    Timber.tag(TAG).d("Saavn search query: \"$query\" (original: \"$title $artist\")")

                    val songs = com.music.jiosaavn.SaavnService.searchSongs(query).getOrNull()
                    if (songs.isNullOrEmpty()) {
                        throw Exception("Saavn: no results for \"$query\"")
                    }

                    val ytDuration = knownDurationMs?.let { it / 1000L } ?: metadata?.videoDetails?.lengthSeconds?.toLongOrNull() ?: 0L

                    fun normalize(s: String): Set<String> =
                        s.lowercase()
                            .replace(Regex("[^a-z0-9\\s]"), " ")
                            .split(Regex("\\s+"))
                            .filter { it.length > 1 }
                            .toSet()

                    fun wordOverlapScore(a: String, b: String, maxPts: Int): Int {
                        val setA = normalize(a)
                        val setB = normalize(b)
                        if (setA.isEmpty() || setB.isEmpty()) return 0
                        val common = setA.intersect(setB).size
                        val ratio  = common.toDouble() / maxOf(setA.size, setB.size)
                        return (ratio * maxPts).toInt()
                    }

                    data class ScoredSong(val song: com.music.jiosaavn.SaavnSong, val score: Int)

                    val scored = songs.map { candidate ->
                        var score = 0
                        score += wordOverlapScore(title, candidate.name, maxPts = 50)
                        val saavnDuration = candidate.duration?.toLong() ?: 0L
                        if (ytDuration > 0 && saavnDuration > 0) {
                            val diff = Math.abs(ytDuration - saavnDuration)
                            score += when {
                                diff <= 5  -> 30
                                diff <= 15 -> 15
                                else       -> 0
                            }
                        }
                        val saavnArtists = candidate.artists.primary.joinToString(" ") { it.name }
                        score += wordOverlapScore(artist, saavnArtists, maxPts = 20)
                        if (candidate.explicitContent) score += 5
                        ScoredSong(candidate, score)
                    }

                    val MIN_CONFIDENCE = 40
                    val bestSong = scored.maxByOrNull { it.score }
                        ?.takeIf { it.score >= MIN_CONFIDENCE }
                        ?.song

                    if (bestSong == null) {
                        throw Exception("Saavn: best score below threshold $MIN_CONFIDENCE")
                    }

                    Timber.tag(TAG).d("Saavn best match: id=${bestSong.id}, name=${bestSong.name}")

                    val streamUrl = com.music.jiosaavn.SaavnService.getBestStreamUrl(bestSong.id, "320kbps")
                    if (streamUrl.isNullOrBlank()) {
                        throw Exception("Saavn: no stream URL for songId=${bestSong.id}")
                    }

                    val format = PlayerResponse.StreamingData.Format(
                        itag = 0,
                        url = streamUrl,
                        mimeType = "audio/mp4; codecs=\"mp4a.40.2\"",
                        bitrate = 320_000,
                        width = null,
                        height = null,
                        contentLength = null,
                        quality = "320kbps",
                        fps = null,
                        qualityLabel = null,
                        averageBitrate = null,
                        audioQuality = "320kbps",
                        approxDurationMs = null,
                        audioSampleRate = null,
                        audioChannels = null,
                        loudnessDb = null,
                        lastModified = null,
                        signatureCipher = null,
                        cipher = null,
                        audioTrack = null
                    )

                    val playbackData = PlaybackData(
                        audioConfig = metadata?.playerConfig?.audioConfig,
                        videoDetails = metadata?.videoDetails,
                        playbackTracking = metadata?.playbackTracking,
                        format = format,
                        streamUrl = streamUrl,
                        streamExpiresInSeconds = 3600,
                        isSaavnStream = true
                    )
                    Result.success(playbackData)
                }
                
                if (saavnAttempt == null) {
                    lastException = Exception("Timeout fetching Saavn stream")
                }
            } catch (e: Exception) {
                lastException = e
            }
            
            if (saavnAttempt != null && saavnAttempt.isSuccess) {
                return saavnAttempt
            } else {
                saavnFailed = true
                Timber.tag(TAG).e(lastException, "Saavn resolution failed, falling back to YouTube Opus")
                context?.let {
                    if (showFallbackToast && !hasShownSaavnToast) {
                        hasShownSaavnToast = true
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            val msg = if (losslessFailed) {
                                if (isDownload) "Lossless & Saavn unavailable, downloading Opus" else "Lossless & Saavn unavailable, playing Opus"
                            } else {
                                if (isDownload) "Saavn unavailable, downloading Opus" else "Saavn unavailable, playing Opus"
                            }
                            android.widget.Toast.makeText(it, msg, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
        
        val firstAttempt = resolvePlaybackData(videoId, playlistId, audioQuality, connectivityManager)
        
        if (firstAttempt.isFailure && YouTube.cookie == null) {
            Timber.tag(TAG).w("Playback failed for guest. Rotating session and retrying...")
            PlaybackLogManager.log(PlaybackLogLevel.BOT, "Playback failed for guest", "Triggering bot detection mitigation (rotating guest session)")
            BotDetectionMitigator.rotateGuestSession()
            val retryResult = resolvePlaybackData(videoId, playlistId, audioQuality, connectivityManager)
            retryResult.onSuccess { BotDetectionMitigator.notifyPlaybackSuccess() }
            return retryResult
        }
        
        firstAttempt.onSuccess { BotDetectionMitigator.notifyPlaybackSuccess() }
        return firstAttempt
    }

    internal suspend fun resolvePlaybackData(
        videoId: String,
        playlistId: String? = null,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): Result<PlaybackData> = runCatching {
        Timber.tag(logTag).d("Fetching player response for videoId: $videoId, playlistId: $playlistId")
        PlaybackLogManager.log(PlaybackLogLevel.INFO, "Resolving playback data", "Video: $videoId")
        

        val isUploadedTrack = playlistId == "MLPT" || playlistId?.contains("MLPT") == true

        // Primary path: BitChord's InnerTubeX + NewPipe fallback StreamResolver via :engine:playback
        if (!isUploadedTrack) {
            junoStreamResolver.configureQuality(
                tier = when (audioQuality) {
                    AudioQuality.OPUS -> PlaybackQualityTier.HIGH
                    AudioQuality.SAAVN -> PlaybackQualityTier.HIGH
                    AudioQuality.LOSSLESS -> PlaybackQualityTier.LOSSLESS
                },
                premiumAudio = false,
            )
            val resolved = runCatching { junoStreamResolver.resolvePlaybackStream(videoId) }.getOrNull()
            if (resolved != null && resolved.streamUrl.isNotBlank()) {
                val metadata = runCatching { playerResponseForMetadata(videoId).getOrNull() }.getOrNull()
                val format = PlayerResponse.StreamingData.Format(
                    itag = 251,
                    url = resolved.streamUrl,
                    mimeType = resolved.mimeType ?: "audio/webm; codecs=\"opus\"",
                    bitrate = (resolved.bitrateKbps ?: 160) * 1000,
                    width = null,
                    height = null,
                    contentLength = null,
                    quality = "tiny",
                    fps = null,
                    qualityLabel = null,
                    averageBitrate = null,
                    audioQuality = "AUDIO_QUALITY_MEDIUM",
                    approxDurationMs = null,
                    audioSampleRate = 48000,
                    audioChannels = 2,
                    loudnessDb = null,
                    lastModified = null,
                    signatureCipher = null,
                    cipher = null,
                    audioTrack = null,
                )
                return@runCatching PlaybackData(
                    audioConfig = metadata?.playerConfig?.audioConfig,
                    videoDetails = metadata?.videoDetails,
                    playbackTracking = metadata?.playbackTracking,
                    format = format,
                    streamUrl = resolved.streamUrl,
                    streamExpiresInSeconds = 21600,
                )
            }
        }

        val isLoggedIn = YouTube.cookie != null
        Timber.tag(logTag).d("Session authentication status: ${if (isLoggedIn) "Logged in" else "Not logged in"}")

        
        val signatureTimestamp = getSignatureTimestampOrNull(videoId)
        Timber.tag(logTag).d("Signature timestamp: ${signatureTimestamp.timestamp}")

        
        var poToken: PoTokenResult? = null
        val sessionId = if (isLoggedIn) YouTube.dataSyncId else YouTube.visitorData
        if (MAIN_CLIENT.useWebPoTokens && sessionId != null) {
            try {
                poToken = poTokenGenerator.getWebClientPoToken(videoId, sessionId)
                if (poToken != null) {
                    Timber.tag(logTag).d("PoToken generated successfully")
                }
            } catch (e: Exception) {
                Timber.tag(logTag).e(e, "PoToken generation failed: ${e.message}")
            }
        }

        
        Timber.tag(logTag).d("Attempting to get player response using MAIN_CLIENT: ${MAIN_CLIENT.clientName}")
        PlaybackLogManager.log(PlaybackLogLevel.DEBUG, "Trying ${MAIN_CLIENT.clientName} (Main)")
        var mainPlayerResponse = YouTube.player(videoId, playlistId, MAIN_CLIENT, signatureTimestamp.timestamp, poToken?.playerRequestPoToken).getOrThrow()

        
        
        
        var metadataResponse: PlayerResponse? = null
        if (isLoggedIn) {
            Timber.tag(logTag).d("Fetching metadata from METADATA_CLIENT (WEB_REMIX) for authenticated tracking")
            try {
                
                var metaPoToken: PoTokenResult? = null
                val metaSessionId = YouTube.dataSyncId
                if (METADATA_CLIENT.useWebPoTokens && metaSessionId != null) {
                    try {
                        metaPoToken = poTokenGenerator.getWebClientPoToken(videoId, metaSessionId)
                    } catch (e: Exception) {
                        Timber.tag(logTag).e(e, "Metadata PoToken generation failed")
                    }
                }
                metadataResponse = YouTube.player(
                    videoId, playlistId, METADATA_CLIENT,
                    signatureTimestamp.timestamp, metaPoToken?.playerRequestPoToken
                ).getOrNull()
                Timber.tag(logTag).d("Metadata response obtained: ${metadataResponse?.playabilityStatus?.status}")
            } catch (e: Exception) {
                Timber.tag(logTag).e(e, "Failed to fetch metadata from METADATA_CLIENT")
            }
        }

        

        var usedAgeRestrictedClient: YouTubeClient? = null

        val wasOriginallyAgeRestricted: Boolean

        
        
        
        
        
        val mainStatus = mainPlayerResponse.playabilityStatus.status
        val isAgeRestrictedFromResponse = mainStatus in listOf(
            "AGE_CHECK_REQUIRED",
            "AGE_VERIFICATION_REQUIRED",
            "CONTENT_CHECK_REQUIRED"
        )
        wasOriginallyAgeRestricted = isAgeRestrictedFromResponse

        if (isAgeRestrictedFromResponse && isLoggedIn) {
            
            Timber.tag(logTag).d("Age-restricted detected, using WEB_CREATOR")
            Log.i(TAG, "Age-restricted: using WEB_CREATOR for videoId=$videoId")
            val creatorResponse = YouTube.player(videoId, playlistId, WEB_CREATOR, null, null).getOrNull()
            if (creatorResponse?.playabilityStatus?.status == "OK") {
                Timber.tag(logTag).d("WEB_CREATOR works for age-restricted content")
                mainPlayerResponse = creatorResponse
                usedAgeRestrictedClient = WEB_CREATOR
            }
        }

        // mainPlayerResponse is non-null (obtained via getOrThrow() above)

        
        
        val audioConfig = metadataResponse?.playerConfig?.audioConfig ?: mainPlayerResponse.playerConfig?.audioConfig
        val videoDetails = metadataResponse?.videoDetails ?: mainPlayerResponse.videoDetails
        val playbackTracking = metadataResponse?.playbackTracking ?: mainPlayerResponse.playbackTracking
        var format: PlayerResponse.StreamingData.Format? = null
        var streamUrl: String? = null
        var streamExpiresInSeconds: Int? = null
        var streamPlayerResponse: PlayerResponse? = null
        var retryMainPlayerResponse: PlayerResponse? = if (usedAgeRestrictedClient != null) mainPlayerResponse else null

        
        val currentStatus = mainPlayerResponse.playabilityStatus.status
        var isAgeRestricted = currentStatus in listOf(
            "AGE_CHECK_REQUIRED",
            "AGE_VERIFICATION_REQUIRED",
            "CONTENT_CHECK_REQUIRED"
        )

        if (isAgeRestricted) {
            Timber.tag(logTag).d("Content is still age-restricted (status: $currentStatus), will try fallback clients")
            Log.i(TAG, "Age-restricted content detected: videoId=$videoId, status=$currentStatus")
        }

        
        val isPrivateTrack = mainPlayerResponse.videoDetails?.musicVideoType == "MUSIC_VIDEO_TYPE_PRIVATELY_OWNED_TRACK"

        val startIndex = when {
            isPrivateTrack -> STREAM_FALLBACK_CLIENTS.indexOf(TVHTML5).takeIf { it >= 0 } ?: 0
            else -> -1
        }

        Timber.tag(TAG).d("PLAYBACK_START videoId=$videoId MAIN_CLIENT=${MAIN_CLIENT.clientName} startIndex=$startIndex")

        var resolvedClient: YouTubeClient? = null

        for (clientIndex in (startIndex until STREAM_FALLBACK_CLIENTS.size)) {
            
            format = null
            streamUrl = null
            streamExpiresInSeconds = null

            
            val client: YouTubeClient
            if (clientIndex == -1) {
                
                client = MAIN_CLIENT
                streamPlayerResponse = retryMainPlayerResponse ?: mainPlayerResponse
                Timber.tag(logTag).d("Trying stream from MAIN_CLIENT: ${client.clientName}")
            } else {
                
                client = STREAM_FALLBACK_CLIENTS[clientIndex]
                Timber.tag(logTag).d("Trying fallback client ${clientIndex + 1}/${STREAM_FALLBACK_CLIENTS.size}: ${client.clientName}")
                PlaybackLogManager.log(PlaybackLogLevel.DEBUG, "Trying fallback [${clientIndex + 1}/${STREAM_FALLBACK_CLIENTS.size}]", client.clientName)

                if (client.loginRequired && !isLoggedIn && YouTube.cookie == null) {
                    Timber.tag(logTag).d("Skipping client ${client.clientName} - requires login but user is not logged in")
                    continue
                }

                
                if (client.useWebPoTokens && poToken == null && sessionId != null) {
                    try {
                        poToken = poTokenGenerator.getWebClientPoToken(videoId, sessionId)
                        if (poToken != null) {
                            Timber.tag(logTag).d("Lazy PoToken generated successfully")
                        }
                    } catch (e: Exception) {
                        Timber.tag(logTag).e(e, "Lazy PoToken generation failed")
                    }
                }

                Timber.tag(logTag).d("Fetching player response for fallback client: ${client.clientName}")
                
                val clientPoToken = if (client.useWebPoTokens) poToken?.playerRequestPoToken else null
                
                val clientSigTimestamp = if (wasOriginallyAgeRestricted) null else signatureTimestamp.timestamp
                streamPlayerResponse =
                    YouTube.player(videoId, playlistId, client, clientSigTimestamp, clientPoToken).getOrNull()
            }

            val status = streamPlayerResponse?.playabilityStatus?.status
            val reason = streamPlayerResponse?.playabilityStatus?.reason
            val formatsCount = streamPlayerResponse?.streamingData?.adaptiveFormats?.size ?: 0
            println("[PLAYBACK_DIAG] DEBUG PLAYBACK videoId=$videoId client=${client.clientName} status=$status reason=$reason formats=$formatsCount")

            
            if (streamPlayerResponse?.playabilityStatus?.status == "OK") {
                Timber.tag(logTag).d("Player response status OK for client: ${if (clientIndex == -1) MAIN_CLIENT.clientName else STREAM_FALLBACK_CLIENTS[clientIndex].clientName}")
                PlaybackLogManager.log(PlaybackLogLevel.INFO, "Player response OK", if (clientIndex == -1) MAIN_CLIENT.clientName else STREAM_FALLBACK_CLIENTS[clientIndex].clientName)

                
                val hasDirectUrls = streamPlayerResponse.streamingData?.adaptiveFormats
                    ?.any { !it.url.isNullOrEmpty() } == true
                val hasSignatureCipher = streamPlayerResponse.streamingData?.adaptiveFormats
                    ?.any { !it.signatureCipher.isNullOrEmpty() || !it.cipher.isNullOrEmpty() } == true

                Timber.tag(logTag).d("URL check: hasDirectUrls=$hasDirectUrls, hasSignatureCipher=$hasSignatureCipher")

                
                val responseToUse = streamPlayerResponse

                format =
                    findFormat(
                        responseToUse,
                        audioQuality,
                        connectivityManager,
                    )

                if (format == null) {
                    Timber.tag(logTag).d("No suitable format found for client: ${if (clientIndex == -1) MAIN_CLIENT.clientName else STREAM_FALLBACK_CLIENTS[clientIndex].clientName}")
                    continue
                }

                Timber.tag(logTag).d("Format found: ${format.mimeType}, bitrate: ${format.bitrate}")

                streamUrl = findUrlOrNull(format, videoId, responseToUse, skipNewPipe = wasOriginallyAgeRestricted)
                val hasUrl = !streamUrl.isNullOrEmpty()
                Timber.tag(logTag).d("DEBUG PLAYBACK videoId=$videoId client=${client.clientName} status=${streamPlayerResponse.playabilityStatus.status} formats=${streamPlayerResponse.streamingData?.adaptiveFormats?.size ?: 0} selectedFormat=${format.mimeType} hasUrl=$hasUrl")
                if (streamUrl == null) {
                    Timber.tag(logTag).d("Stream URL not found for format")
                    continue
                }

                
                val currentClient = if (clientIndex == -1) {
                    usedAgeRestrictedClient ?: MAIN_CLIENT
                } else {
                    STREAM_FALLBACK_CLIENTS[clientIndex]
                }

                
                val isPrivatelyOwnedTrack = streamPlayerResponse.videoDetails?.musicVideoType == "MUSIC_VIDEO_TYPE_PRIVATELY_OWNED_TRACK"

                
                if (currentClient.useWebPoTokens) {
                    try {
                        Timber.tag(logTag).d("Applying n-transform to stream URL for ${currentClient.clientName}")
                        val currentUrl = streamUrl ?: continue
                        val transformed = EjsNTransformSolver.transformNParamInUrl(currentUrl)
                        if (transformed != currentUrl) {
                            streamUrl = transformed
                            Timber.tag(logTag).d("N-transform applied successfully")
                        }
                    } catch (e: Exception) {
                        Timber.tag(logTag).e(e, "N-transform failed: ${e.message}")
                    }
                }

                
                
                if (currentClient.useWebPoTokens && poToken?.streamingDataPoToken != null) {
                    Timber.tag(logTag).d("Appending pot= parameter to stream URL")
                    val potUrl = streamUrl ?: continue
                    val separator = if ("?" in potUrl) "&" else "?"
                    streamUrl = "${potUrl}${separator}pot=${poToken.streamingDataPoToken}"
                }

                streamExpiresInSeconds = streamPlayerResponse.streamingData?.expiresInSeconds
                if (streamExpiresInSeconds == null) {
                    Timber.tag(logTag).d("Stream expiration time not found")
                    continue
                }

                Timber.tag(logTag).d("Stream expires in: $streamExpiresInSeconds seconds")

                
                val urlHost = try { java.net.URL(streamUrl).host } catch (e: Exception) { "unknown" }
                Timber.tag(logTag).d("Stream URL host: $urlHost, pot length: ${poToken?.streamingDataPoToken?.length ?: 0}")

                
                val isPrivatelyOwned = streamPlayerResponse.videoDetails?.musicVideoType == "MUSIC_VIDEO_TYPE_PRIVATELY_OWNED_TRACK"

                if (isPrivatelyOwned) {
                    Timber.tag(logTag).d("Skipping validation for privately owned track: ${currentClient.clientName}")
                    Log.i(TAG, "Playback: client=${currentClient.clientName}, videoId=$videoId, private=true")
                    resolvedClient = currentClient
                    break
                }

                val validationUrl = streamUrl ?: continue
                if (validateStatus(validationUrl, format.contentLength, currentClient.userAgent)) {
                    Timber.tag(logTag).d("Stream validated successfully with client: ${currentClient.clientName}")
                    PlaybackLogManager.log(PlaybackLogLevel.INFO, "Stream validated", currentClient.clientName)
                    Log.i(TAG, "Playback: client=${currentClient.clientName}, videoId=$videoId")
                    resolvedClient = currentClient
                    break
                } else {
                    Timber.tag(logTag).d("Stream validation failed for client: ${currentClient.clientName}")

                    if (currentClient.useWebPoTokens) {
                        var nTransformWorked = false
                        try {
                            val nTransformed = EjsNTransformSolver.transformNParamInUrl(validationUrl)
                            if (nTransformed != streamUrl) {
                                Timber.tag(logTag).d("CipherDeobfuscator n-transform applied, re-validating...")
                                if (validateStatus(nTransformed, format.contentLength, currentClient.userAgent)) {
                                    Timber.tag(logTag).d("N-transformed URL VALIDATED OK!")
                                    streamUrl = nTransformed
                                    nTransformWorked = true
                                    Log.i(TAG, "Playback: client=${currentClient.clientName}, videoId=$videoId (cipher n-transform)")
                                }
                            }
                        } catch (e: Exception) {
                            Timber.tag(logTag).e(e, "CipherDeobfuscator n-transform error")
                        }

                        if (nTransformWorked) {
                            resolvedClient = currentClient
                            break
                        }
                    }
                }
            } else {
                val status = streamPlayerResponse?.playabilityStatus?.status ?: "Unknown"
                val reason = streamPlayerResponse?.playabilityStatus?.reason ?: "No reason"
                Timber.tag(logTag).d("Player response status not OK: $status, reason: $reason")
                PlaybackLogManager.log(PlaybackLogLevel.WARNING, "Client failed: ${client.clientName}", "$status: $reason")
                
                
                Timber.tag(logTag).d("Player response status not OK: ${streamPlayerResponse?.playabilityStatus?.status}, reason: ${streamPlayerResponse?.playabilityStatus?.reason}")
            }
        }

        if (streamPlayerResponse == null) {
            Timber.tag(logTag).e("Bad stream player response - all clients failed")
            throw Exception("Bad stream player response")
        }

        if (streamPlayerResponse.playabilityStatus.status != "OK") {
            val errorReason = streamPlayerResponse.playabilityStatus.reason
            Timber.tag(logTag).e("Playability status not OK: $errorReason")
            throw PlaybackException(
                errorReason,
                null,
                PlaybackException.ERROR_CODE_REMOTE_ERROR
            )
        }

        if (streamExpiresInSeconds == null) {
            Timber.tag(logTag).e("Missing stream expire time")
            throw Exception("Missing stream expire time")
        }

        if (format == null) {
            Timber.tag(logTag).e("Could not find format")
            throw Exception("Could not find format")
        }

        if (streamUrl == null) {
            Timber.tag(logTag).e("Could not find stream url")
            throw Exception("Could not find stream url")
        }

        Timber.tag(logTag).d("Successfully obtained playback data with format: ${format.mimeType}, bitrate: ${format.bitrate}")
        val mediaHeaders = resolvedClient?.let { PlayerClient.forClient(it).mediaHeaders() }
            ?: PlayerClient.forStreamUrl(streamUrl).mediaHeaders()
        PlaybackData(
            audioConfig,
            videoDetails,
            playbackTracking,
            format,
            streamUrl,
            streamExpiresInSeconds,
            userAgent = resolvedClient?.userAgent,
            headers = mediaHeaders
        )
    }.onFailure { e ->
        Timber.tag(logTag).e(e, "Playback resolution failed")
        PlaybackLogManager.log(PlaybackLogLevel.ERROR, "Playback failed", "${e::class.simpleName}: ${e.message}")
    }
    
    suspend fun playerResponseForMetadata(
        videoId: String,
        playlistId: String? = null,
    ): Result<PlayerResponse> {
        Timber.tag(logTag).d("Fetching metadata-only player response for videoId: $videoId using MAIN_CLIENT: ${MAIN_CLIENT.clientName}")
        return YouTube.player(videoId, playlistId, client = WEB_REMIX) 
            .onSuccess { Timber.tag(logTag).d("Successfully fetched metadata") }
            .onFailure { Timber.tag(logTag).e(it, "Failed to fetch metadata") }
    }

    private fun findFormat(
        playerResponse: PlayerResponse,
        audioQuality: AudioQuality,
        connectivityManager: ConnectivityManager,
    ): PlayerResponse.StreamingData.Format? {
        Timber.tag(logTag).d("Finding format with audioQuality: $audioQuality, network metered: ${connectivityManager.isActiveNetworkMetered}")

        if (bharadwaj.juno.music.constants.DataSaverConfig.isSuperDataSaverEnabled) {
            val format = playerResponse.streamingData?.adaptiveFormats
                ?.filter { it.isAudio && it.isOriginal }
                ?.minByOrNull { it.bitrate }
            if (format != null) {
                Timber.tag(logTag).d("Selected LOWEST format (Super Data Saver): ${format.mimeType}, bitrate: ${format.bitrate}")
                return format
            }
        }

        val format = playerResponse.streamingData?.adaptiveFormats
            ?.filter { it.isAudio && it.isOriginal }
            ?.maxByOrNull {
                it.bitrate * when (audioQuality) {
                    AudioQuality.OPUS, AudioQuality.SAAVN, AudioQuality.LOSSLESS -> 1
                } + (if (it.mimeType.startsWith("audio/webm")) 10240 else 0) 
            }

        if (format != null) {
            Timber.tag(logTag).d("Selected format: ${format.mimeType}, bitrate: ${format.bitrate}")
        } else {
            Timber.tag(logTag).d("No suitable audio format found")
        }

        return format
    }
    
    private fun validateStatus(
        url: String,
        contentLength: Long? = null,
        userAgent: String = YouTubeClient.USER_AGENT_WEB
    ): Boolean {
        Timber.tag(logTag).d("Validating stream URL status")
        try {
            val range = if (contentLength != null && contentLength > 0) {
                "bytes=${contentLength - 1}-${contentLength - 1}"
            } else {
                "bytes=0-1"
            }
            val requestBuilder = okhttp3.Request.Builder()
                .get()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Range", range)

            val extraHeaders = PlayerClient.forStreamUrl(url).mediaHeaders()
            for ((k, v) in extraHeaders) {
                requestBuilder.header(k, v)
            }

            YouTube.cookie?.let { cookie ->
                requestBuilder.addHeader("Cookie", cookie)
            }

            val response = httpClient.newCall(requestBuilder.build()).execute()
            val code = response.code
            response.close()
            val isSuccessful = response.isSuccessful || code == 405
            Timber.tag(logTag).d("Stream URL validation result: code=$code range=$range accepted=$isSuccessful")
            return isSuccessful
        } catch (e: java.io.IOException) {
            Timber.tag(logTag).w(e, "Stream URL probe IO exception; accepting optimistically")
            return true
        } catch (e: Exception) {
            Timber.tag(logTag).e(e, "Stream URL validation failed with exception")
            reportException(e)
        }
        return false
    }
    data class SignatureTimestampResult(
        val timestamp: Int?,
        val isAgeRestricted: Boolean
    )

    private fun getSignatureTimestampOrNull(videoId: String): SignatureTimestampResult {
        Timber.tag(logTag).d("Getting signature timestamp for videoId: $videoId")
        val result = NewPipeExtractor.getSignatureTimestamp(videoId)
        return result.fold(
            onSuccess = { timestamp ->
                Timber.tag(logTag).d("Signature timestamp obtained: $timestamp")
                SignatureTimestampResult(timestamp, isAgeRestricted = false)
            },
            onFailure = { error ->
                val isAgeRestricted = error.message?.contains("age-restricted", ignoreCase = true) == true ||
                    error.cause?.message?.contains("age-restricted", ignoreCase = true) == true
                if (isAgeRestricted) {
                    Timber.tag(logTag).d("Age-restricted content detected from NewPipe")
                    Log.i(TAG, "Age-restricted detected early via NewPipe: videoId=$videoId")
                } else {
                    Timber.tag(logTag).e(error, "Failed to get signature timestamp")
                    reportException(error)
                }
                SignatureTimestampResult(null, isAgeRestricted)
            }
        )
    }

    suspend fun findUrlOrNull(
        format: PlayerResponse.StreamingData.Format,
        videoId: String,
        playerResponse: PlayerResponse,
        skipNewPipe: Boolean = false
    ): String? {
        Timber.tag(logTag).d("Finding stream URL for format: ${format.mimeType}, videoId: $videoId, skipNewPipe: $skipNewPipe")

        
        if (!format.url.isNullOrEmpty()) {
            Timber.tag(logTag).d("Using URL from format directly")
            return format.url
        }

        
        val signatureCipher = format.signatureCipher ?: format.cipher
        if (!signatureCipher.isNullOrEmpty()) {
            Timber.tag(logTag).d("Format has signatureCipher, using custom deobfuscation")
            val customDeobfuscatedUrl = CipherDeobfuscator.deobfuscateStreamUrl(signatureCipher, videoId)
            if (customDeobfuscatedUrl != null) {
                Timber.tag(logTag).d("Stream URL obtained via custom cipher deobfuscation")
                return customDeobfuscatedUrl
            }
            Timber.tag(logTag).d("Custom cipher deobfuscation failed")
        }

        
        if (skipNewPipe) {
            Timber.tag(logTag).d("Skipping NewPipe methods for age-restricted content")
            return null
        }

        
        val deobfuscatedUrl = NewPipeExtractor.getStreamUrl(format, videoId)
        if (deobfuscatedUrl != null) {
            Timber.tag(logTag).d("Stream URL obtained via NewPipe deobfuscation")
            return deobfuscatedUrl
        }

        
        Timber.tag(logTag).d("Trying StreamInfo fallback for URL")
        val streamUrls = YouTube.getNewPipeStreamUrls(videoId)
        if (streamUrls.isNotEmpty()) {
            val streamUrl = streamUrls.find { it.first == format.itag }?.second
            if (streamUrl != null) {
                Timber.tag(logTag).d("Stream URL obtained from StreamInfo")
                return streamUrl
            }

            
            val audioStream = streamUrls.find { urlPair ->
                playerResponse.streamingData?.adaptiveFormats?.any {
                    it.itag == urlPair.first && it.isAudio
                } == true
            }?.second

            if (audioStream != null) {
                Timber.tag(logTag).d("Audio stream URL obtained from StreamInfo (different itag)")
                return audioStream
            }
        }

        Timber.tag(logTag).e("Failed to get stream URL")
        return null
    }

    fun forceRefreshForVideo(videoId: String) {
        Timber.tag(logTag).d("Force refreshing for videoId: $videoId")
    }
}




fun qobuzSearchTerms(artist: String, title: String): List<String> {
    val full = "$artist $title".trim()
    val primary = artist.substringBefore(",").trim()
    return if (primary.isNotEmpty() && !primary.equals(artist.trim(), ignoreCase = true)) {
        listOf(full, "$primary $title".trim())
    } else {
        listOf(full)
    }
}

private fun normalize(s: String): String =
    s.lowercase()
        .replace(Regex("\\([^)]*\\)"), " ")
        .replace(Regex("\\[[^]]*\\]"), " ")
        .replace(Regex("(?i)\\b(feat\\.?|ft\\.?|featuring)\\b.*"), " ")
        .replace(Regex("[''`]"), "")
        .replace(Regex("[^\\p{L}\\p{N}\\p{S}\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

private fun jaccard(a: String, b: String): Float {
    val setA = a.split(" ").filter { it.isNotEmpty() }.toSet()
    val setB = b.split(" ").filter { it.isNotEmpty() }.toSet()
    if (setA.isEmpty() || setB.isEmpty()) return 0f
    val intersection = setA.intersect(setB).size.toFloat()
    val union = setA.union(setB).size.toFloat()
    return intersection / union
}

private fun artistSimilarity(a: String, b: String): Float {
    val setA = a.split(" ").filter { it.isNotEmpty() }.toSet()
    val setB = b.split(" ").filter { it.isNotEmpty() }.toSet()
    if (setA.isEmpty() || setB.isEmpty()) return 0f

    val intersection = setA.intersect(setB)
    val union = setA.union(setB)
    val jaccardScore = intersection.size.toFloat() / union.size.toFloat()

    val smallerSize = minOf(setA.size, setB.size)
    val smallerFullyCovered = intersection.size == smallerSize
    val hasDistinctiveOverlap = intersection.any { token ->
        token.length > 3 || token.any { ch -> !ch.isLetterOrDigit() }
    }

    val coverageScore = if (smallerFullyCovered && hasDistinctiveOverlap) 1.0f else 0f
    return maxOf(jaccardScore, coverageScore)
}

fun confidence(queryArtist: String, queryTitle: String, queryDuration: Long?, candidate: bharadwaj.juno.music.utils.qobuz.QobuzTrack): Float {
    if (!candidate.streamable) return 0f

    val titleSim = jaccard(normalize(queryTitle), normalize(candidate.title))
    val artistSim = artistSimilarity(
        normalize(queryArtist),
        normalize(candidate.performer?.name.orEmpty()),
    )

    val durationFactor: Float = run {
        val queryMs = queryDuration ?: return@run 1.0f
        if (queryMs <= 0 || candidate.duration <= 0) return@run 1.0f
        val candidateMs = candidate.duration * 1000L
        val drift = kotlin.math.abs(queryMs - candidateMs).toDouble() / queryMs.toDouble()
        when {
            drift < 0.05 -> 1.0f      
            drift < 0.10 -> 0.85f     
            drift < 0.20 -> 0.6f      
            else -> 0.3f              
        }
    }

    return (titleSim * artistSim * durationFactor)
}
