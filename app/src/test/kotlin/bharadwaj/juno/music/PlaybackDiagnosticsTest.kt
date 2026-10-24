package bharadwaj.juno.music

import android.net.FakeConnectivityManager

import bharadwaj.juno.music.constants.AudioQuality
import bharadwaj.juno.music.playback.ResolvedStream
import bharadwaj.juno.music.utils.PlayerClient
import bharadwaj.juno.music.utils.YTPlayerUtils
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class PlaybackDiagnosticsTest {

    @Test
    fun testResolvePlaybackDataSucceeds() = runBlocking {
        YTPlayerUtils.refreshVisitorData()

        val videoId = "ebZj_nrmH-c"
        val result = YTPlayerUtils.resolvePlaybackData(
            videoId = videoId,
            audioQuality = AudioQuality.OPUS,
            connectivityManager = FakeConnectivityManager()
        )

        assertTrue("Expected playback data resolution to succeed for $videoId", result.isSuccess)
        val playbackData = result.getOrThrow()

        assertNotNull("PlaybackData must not be null", playbackData)
        assertNotNull("Stream URL must not be null", playbackData.streamUrl)
        assertTrue("Stream URL must not be empty", playbackData.streamUrl.isNotBlank())
        assertTrue("Stream expires in seconds must be positive", playbackData.streamExpiresInSeconds > 0)
        assertTrue("Format must be audio", playbackData.format.isAudio)

        // Verify that the stream URL supports Range requests both for chunk 0 and for full stream
        val url = URL(playbackData.streamUrl)
        val headers = playbackData.headers ?: PlayerClient.forStreamUrl(playbackData.streamUrl).mediaHeaders()

        val conn0 = url.openConnection() as HttpURLConnection
        headers.forEach { (k, v) -> conn0.setRequestProperty(k, v) }
        conn0.setRequestProperty("Range", "bytes=0-0")
        conn0.connectTimeout = 5000
        conn0.readTimeout = 5000
        val code0 = conn0.responseCode
        conn0.disconnect()
        assertEquals("Initial byte probe must return HTTP 206 Partial Content", 206, code0)

        // Probe beyond 1.5 MiB to verify this is not a 1MB-capped preview URL
        val conn1 = url.openConnection() as HttpURLConnection
        headers.forEach { (k, v) -> conn1.setRequestProperty(k, v) }
        conn1.setRequestProperty("Range", "bytes=1500000-1500100")
        conn1.connectTimeout = 5000
        conn1.readTimeout = 5000
        val code1 = conn1.responseCode
        conn1.disconnect()
        assertEquals("Probing past 1.5MB must return HTTP 206 Partial Content", 206, code1)

        val contentLength = playbackData.format.contentLength
        if (contentLength != null && contentLength > 0) {
            val connLast = url.openConnection() as HttpURLConnection
            headers.forEach { (k, v) -> connLast.setRequestProperty(k, v) }
            connLast.setRequestProperty("Range", "bytes=${contentLength - 1}-${contentLength - 1}")
            connLast.connectTimeout = 5000
            connLast.readTimeout = 5000
            val codeLast = connLast.responseCode
            connLast.disconnect()
            assertEquals("Probing last byte must return HTTP 206 Partial Content", 206, codeLast)
        }
    }

    @Test
    fun testUnavailableTrackReturnsFailure() = runBlocking {
        val invalidVideoId = "invalid_id_not_found_12345"
        val result = YTPlayerUtils.resolvePlaybackData(
            videoId = invalidVideoId,
            audioQuality = AudioQuality.OPUS,
            connectivityManager = FakeConnectivityManager()
        )
        assertTrue("Expected failure for invalid/unavailable track", result.isFailure)
    }

    @Test
    fun testPlayerClientMatchingHeaders() {
        val visionOsUrl = "https://rr1---sn-test.googlevideo.com/videoplayback?c=VISIONOS&cver=0.1"
        val client = PlayerClient.forStreamUrl(visionOsUrl)
        assertEquals("VISIONOS", client.clientName)
        assertEquals("0.1", client.clientVersion)
        val headers = client.mediaHeaders()
        assertEquals(PlayerClient.VISIONOS.userAgent, headers["User-Agent"])

        val webRemixUrl = "https://rr1---sn-test.googlevideo.com/videoplayback?c=WEB_REMIX&cver=1.20260213.01.00"
        val webClient = PlayerClient.forStreamUrl(webRemixUrl)
        assertEquals("WEB_REMIX", webClient.clientName)
        val webHeaders = webClient.mediaHeaders()
        assertEquals("https://music.youtube.com", webHeaders["Origin"])
        assertEquals("https://music.youtube.com/", webHeaders["Referer"])

        val stream = ResolvedStream(
            url = visionOsUrl,
            expiresAtMs = System.currentTimeMillis() + 3600_000L,
            headers = headers
        )
        assertEquals(visionOsUrl, stream.url)
        assertEquals(headers, stream.headers)
    }
}
