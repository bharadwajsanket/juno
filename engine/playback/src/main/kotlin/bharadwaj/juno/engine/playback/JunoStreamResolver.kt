package bharadwaj.juno.engine.playback

import bharadwaj.juno.core.model.PlaybackQualityTier
import bharadwaj.juno.core.model.ResolvedStreamSpec
import com.music.bitchord.data.innertube.StreamResolver
import com.music.bitchord.playback.EqLayout
import javax.inject.Inject
import javax.inject.Singleton

/**
 * JUNO Hilt-managed adapter over BitChord's upstream [StreamResolver] and
 * [EqualizerCurve] engine components.
 */
@Singleton
class JunoStreamResolver @Inject constructor() {

    fun configureQuality(
        tier: PlaybackQualityTier,
        premiumAudio: Boolean = false,
    ) {
        StreamResolver.maxKbps = { tier.maxBitrateKbps }
        StreamResolver.premiumAudio = { premiumAudio }
    }

    fun invalidateCachedStreams() {
        StreamResolver.forgetResolved()
    }

    suspend fun resolvePlaybackStream(videoId: String): ResolvedStreamSpec {
        val url = StreamResolver.resolve(videoId)
        return ResolvedStreamSpec(
            trackId = videoId,
            streamUrl = url,
            mimeType = null,
            bitrateKbps = null,
            expiresAtEpochMs = null,
        )
    }

    fun equalizerBandFrequenciesHz(): FloatArray = EqLayout.MANUAL_BANDS_HZ.copyOf()
}
