package bharadwaj.juno.engine.lyrics

import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.LyricWord
import com.music.bitchord.data.lyrics.LyricsRepository
import com.music.bitchord.data.lyrics.LyricsSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Upstream compatibility test verifying that BitChord's [LyricsRepository.Result]
 * and [LyricLine]/[LyricWord] contracts map cleanly to JUNO's domain models.
 */
class JunoLyricsAdapterTest {

    @Test
    fun `maps word-synced upstream lyrics result to JunoLyricsResult`() {
        val engine = JunoLyricsEngine()
        val upstreamResult = LyricsRepository.Result(
            source = LyricsSource.LRCLIB,
            lines = listOf(
                LyricLine(
                    timeMs = 1200L,
                    text = "Hello world",
                    words = listOf(
                        LyricWord(startMs = 1200L, endMs = 1600L, text = "Hello"),
                        LyricWord(startMs = 1650L, endMs = 2100L, text = "world"),
                    ),
                ),
            ),
        )

        val mapped = engine.mapResult(upstreamResult)

        assertEquals("LRCLIB", mapped.providerName)
        assertTrue(mapped.isWordSynced)
        assertEquals(1, mapped.lines.size)
        assertEquals(1200L, mapped.lines.first().startTimeMs)
        assertEquals(2, mapped.lines.first().words.size)
        assertEquals("Hello", mapped.lines.first().words[0].text)
    }

    @Test
    fun `maps line-synced upstream lyrics result with isWordSynced false`() {
        val engine = JunoLyricsEngine()
        val upstreamResult = LyricsRepository.Result(
            source = LyricsSource.KUGOU,
            lines = listOf(
                LyricLine(timeMs = 500L, text = "Line one"),
            ),
        )

        val mapped = engine.mapResult(upstreamResult)

        assertEquals("KUGOU", mapped.providerName)
        assertFalse(mapped.isWordSynced)
        assertEquals("Line one", mapped.lines.single().text)
    }
}
