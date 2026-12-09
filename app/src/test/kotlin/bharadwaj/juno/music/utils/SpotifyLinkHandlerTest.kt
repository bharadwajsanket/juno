package bharadwaj.juno.music.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpotifyLinkHandlerTest {

    @Test
    fun `parses track url with query parameters`() {
        val result = SpotifyLinkHandler.parse("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC?si=abc123")
        assertTrue(result.isSuccess)
        val parsed = result.getOrThrow()
        assertEquals(SpotifyLinkType.TRACK, parsed.type)
        assertEquals("4uLU6hMCjMI75M1A2tKUQC", parsed.id)
        assertEquals("https://open.spotify.com/track/4uLU6hMCjMI75M1A2tKUQC", parsed.canonicalUrl)
    }

    @Test
    fun `parses localized intl album and playlist urls`() {
        val album = SpotifyLinkHandler.parse("https://open.spotify.com/intl-en/album/1ATL5GLyefJaxhQzSPVrLX?si=xyz")
            .getOrThrow()
        assertEquals(SpotifyLinkType.ALBUM, album.type)
        assertEquals("1ATL5GLyefJaxhQzSPVrLX", album.id)

        val playlist = SpotifyLinkHandler.parse("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M")
            .getOrThrow()
        assertEquals(SpotifyLinkType.PLAYLIST, playlist.type)
        assertEquals("37i9dQZF1DXcBWIGoYBM5M", playlist.id)
    }

    @Test
    fun `parses spotify custom scheme and shared text`() {
        val scheme = SpotifyLinkHandler.parse("spotify:track:7MXVkk9YMctZqd1Srtv4MB").getOrThrow()
        assertEquals(SpotifyLinkType.TRACK, scheme.type)
        assertEquals("7MXVkk9YMctZqd1Srtv4MB", scheme.id)

        val shared = SpotifyLinkHandler.parse("Listen to this! https://open.spotify.com/artist/1Xyo4u8uXC1ZmMpatF05PJ?si=123")
            .getOrThrow()
        assertEquals(SpotifyLinkType.ARTIST, shared.type)
        assertEquals("1Xyo4u8uXC1ZmMpatF05PJ", shared.id)
    }

    @Test
    fun `rejects unsupported spotify types and invalid urls`() {
        assertFalse(SpotifyLinkHandler.isSpotifyUri("https://example.com/track/123"))
        assertTrue(SpotifyLinkHandler.parse("https://open.spotify.com/episode/4uLU6hMCjMI75M1A2tKUQC").isFailure)
        assertTrue(SpotifyLinkHandler.parse("https://open.spotify.com/track/bad").isFailure)
        assertTrue(SpotifyLinkHandler.parse("not a link").isFailure)
    }
}
