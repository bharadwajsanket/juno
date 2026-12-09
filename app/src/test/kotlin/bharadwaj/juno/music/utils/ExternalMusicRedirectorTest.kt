package bharadwaj.juno.music.utils

import bharadwaj.juno.music.constants.MusicRedirectProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalMusicRedirectorTest {

    @Test
    fun `youtube music target uses watch url for remote video id`() {
        val result = ExternalMusicRedirector.buildTarget(
            provider = MusicRedirectProvider.YOUTUBE_MUSIC,
            metadata = RedirectTrackMetadata(
                mediaId = "dQw4w9WgXcQ",
                title = "Never Gonna Give You Up",
                artists = listOf("Rick Astley"),
            ),
        )
        assertTrue(result.isSuccess)
        val target = result.getOrThrow()
        assertEquals("https://music.youtube.com/watch?v=dQw4w9WgXcQ", target.webUri)
        assertEquals(ExternalMusicRedirector.YOUTUBE_MUSIC_PACKAGE, target.targetPackage)
    }

    @Test
    fun `youtube music target falls back to search query for local media id`() {
        val result = ExternalMusicRedirector.buildTarget(
            provider = MusicRedirectProvider.YOUTUBE_MUSIC,
            metadata = RedirectTrackMetadata(
                mediaId = "content://media/external/audio/media/42",
                title = "Midnight City",
                artists = listOf("M83"),
            ),
        )
        assertTrue(result.isSuccess)
        val target = result.getOrThrow()
        assertTrue(target.webUri.startsWith("https://music.youtube.com/search?q="))
        assertTrue(target.webUri.contains("Midnight"))
    }

    @Test
    fun `spotify target strips noise brackets and preserves remix tag`() {
        val result = ExternalMusicRedirector.buildTarget(
            provider = MusicRedirectProvider.SPOTIFY,
            metadata = RedirectTrackMetadata(
                mediaId = "yt123",
                title = "Blinding Lights (Remix) [Official Video]",
                artists = listOf("The Weeknd"),
            ),
        )
        assertTrue(result.isSuccess)
        val target = result.getOrThrow()
        assertEquals(ExternalMusicRedirector.SPOTIFY_PACKAGE, target.targetPackage)
        assertTrue(target.appUri!!.startsWith("spotify:search:"))
        assertTrue(target.webUri.startsWith("https://open.spotify.com/search/"))
        assertTrue(target.queryUsed.contains("Remix"))
        assertTrue(!target.queryUsed.contains("Official Video"))
    }

    @Test
    fun `spotify verified candidate with high confidence uses direct track deep link`() {
        val meta = RedirectTrackMetadata(
            mediaId = "yt123",
            title = "Starboy",
            artists = listOf("The Weeknd", "Daft Punk"),
            album = "Starboy",
        )
        val goodCandidate = SpotifyCandidate(
            trackId = "7MXVkk9YMctZqd1Srtv4MB",
            title = "Starboy",
            artists = listOf("The Weeknd", "Daft Punk"),
            album = "Starboy",
        )
        val score = ExternalMusicRedirector.scoreSpotifyCandidate(meta, goodCandidate)
        assertTrue("Expected high confidence score, got $score", score >= ExternalMusicRedirector.MIN_MATCH_CONFIDENCE)

        val target = ExternalMusicRedirector.buildSpotifyTarget(meta, goodCandidate).getOrThrow()
        assertEquals("spotify:track:7MXVkk9YMctZqd1Srtv4MB", target.appUri)
        assertEquals("https://open.spotify.com/track/7MXVkk9YMctZqd1Srtv4MB", target.webUri)
    }

    @Test
    fun `spotify candidate with remix mismatch or poor title match is rejected`() {
        val meta = RedirectTrackMetadata(
            mediaId = "yt123",
            title = "Starboy",
            artists = listOf("The Weeknd"),
        )
        val unrelated = SpotifyCandidate(
            trackId = "bad123",
            title = "Completely Different Song",
            artists = listOf("Random Artist"),
        )
        assertEquals(0f, ExternalMusicRedirector.scoreSpotifyCandidate(meta, unrelated))

        val remixMismatch = SpotifyCandidate(
            trackId = "remix123",
            title = "Starboy (Live Acoustic Remix)",
            artists = listOf("Cover Band"),
        )
        assertTrue(
            ExternalMusicRedirector.scoreSpotifyCandidate(meta, remixMismatch) <
                ExternalMusicRedirector.MIN_MATCH_CONFIDENCE,
        )
    }

    @Test
    fun `incomplete metadata returns failure instead of opening unrelated track`() {
        val result = ExternalMusicRedirector.buildTarget(
            provider = MusicRedirectProvider.SPOTIFY,
            metadata = RedirectTrackMetadata(
                mediaId = "content://media/external/audio/media/99",
                title = "   ",
                artists = emptyList(),
            ),
        )
        assertTrue(result.isFailure)
    }
}
