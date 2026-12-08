package bharadwaj.juno.engine.playback

import bharadwaj.juno.core.model.PlaybackQualityTier
import com.music.bitchord.data.innertube.StreamResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Upstream compatibility test verifying BitChord's [StreamResolver] configuration
 * hooks and [com.music.bitchord.playback.EqLayout] constants.
 */
class JunoStreamAdapterTest {

    @Test
    fun `configureQuality propagates bitrate ceiling and premium flag to StreamResolver`() {
        val adapter = JunoStreamResolver()

        adapter.configureQuality(
            tier = PlaybackQualityTier.NORMAL,
            premiumAudio = true,
        )

        assertEquals(128, StreamResolver.maxKbps())
        assertTrue(StreamResolver.premiumAudio())
    }

    @Test
    fun `equalizerBandFrequenciesHz exposes upstream ISO band layout`() {
        val adapter = JunoStreamResolver()
        val bands = adapter.equalizerBandFrequenciesHz()

        assertTrue(bands.isNotEmpty())
        assertTrue(bands.first() < bands.last())
    }
}
