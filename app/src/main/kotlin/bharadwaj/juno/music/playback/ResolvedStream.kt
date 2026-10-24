package bharadwaj.juno.music.playback

import androidx.core.net.toUri
import androidx.media3.datasource.DataSpec
import bharadwaj.juno.music.utils.PlayerClient
import bharadwaj.juno.music.utils.YTPlayerUtils.PlaybackData

internal data class ResolvedStream(
    val url: String,
    val expiresAtMs: Long,
    val headers: Map<String, String> = emptyMap(),
) {
    fun resolve(dataSpec: DataSpec): DataSpec =
        dataSpec.buildUpon()
            .setUri(url.toUri())
            .setHttpRequestHeaders(dataSpec.httpRequestHeaders + headers)
            .build()

    companion object {
        fun from(
            playbackData: PlaybackData,
            nowMs: Long = System.currentTimeMillis(),
        ): ResolvedStream =
            ResolvedStream(
                url = playbackData.streamUrl,
                expiresAtMs = nowMs + playbackData.streamExpiresInSeconds * 1000L,
                headers = playbackData.headers
                    ?: PlayerClient.forStreamUrl(playbackData.streamUrl).mediaHeaders(),
            )
    }
}
