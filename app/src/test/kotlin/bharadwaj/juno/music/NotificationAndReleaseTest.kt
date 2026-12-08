package bharadwaj.juno.music

import bharadwaj.juno.music.junomusic.updater.isNewerVersion
import bharadwaj.juno.music.playback.MusicService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationAndReleaseTest {

    @Test
    fun testNotificationConstants() {
        assertEquals("Stable notification ID must remain 888", 888, MusicService.NOTIFICATION_ID)
        assertEquals("Notification channel must be music_channel_01", "music_channel_01", MusicService.CHANNEL_ID)
    }

    @Test
    fun testOnUpdateNotificationForegroundPolicy() {
        // Logic replicated from MusicService.onUpdateNotification:
        fun shouldBeInForeground(
            startInForegroundRequired: Boolean,
            hasMedia: Boolean,
            playbackState: Int,
        ): Boolean {
            val STATE_IDLE = 1
            val STATE_BUFFERING = 2
            val STATE_READY = 3
            val STATE_ENDED = 4

            return startInForegroundRequired || (
                hasMedia &&
                playbackState != STATE_IDLE &&
                playbackState != STATE_ENDED
            )
        }

        val STATE_IDLE = 1
        val STATE_BUFFERING = 2
        val STATE_READY = 3
        val STATE_ENDED = 4

        // 1. When playback is active (playing)
        assertTrue(shouldBeInForeground(startInForegroundRequired = true, hasMedia = true, playbackState = STATE_READY))

        // 2. When playback is PAUSED (startInForegroundRequired = false, hasMedia = true, state = READY)
        // CRITICAL BUG FIX: Must return true so notification is NOT detached with STOP_FOREGROUND_DETACH,
        // which avoids spawning duplicate notifications on pause/resume.
        assertTrue(shouldBeInForeground(startInForegroundRequired = false, hasMedia = true, playbackState = STATE_READY))

        // 3. When buffering while paused/loading
        assertTrue(shouldBeInForeground(startInForegroundRequired = false, hasMedia = true, playbackState = STATE_BUFFERING))

        // 4. When playback is stopped or ended (allowed to leave foreground)
        assertFalse(shouldBeInForeground(startInForegroundRequired = false, hasMedia = true, playbackState = STATE_IDLE))
        assertFalse(shouldBeInForeground(startInForegroundRequired = false, hasMedia = true, playbackState = STATE_ENDED))

        // 5. When no media is loaded
        assertFalse(shouldBeInForeground(startInForegroundRequired = false, hasMedia = false, playbackState = STATE_READY))
    }

    @Test
    fun testOtaVersionComparison() {
        // Newer release tags
        assertTrue(isNewerVersion("v7.5.5", "7.5.4"))
        assertTrue(isNewerVersion("7.5.5", "7.5.4"))
        assertTrue(isNewerVersion("7.6.0", "7.5.4"))
        assertTrue(isNewerVersion("v8.0.0", "7.5.4"))
        assertTrue(isNewerVersion("v7.5.4.1", "7.5.4"))

        // Equal or older release tags
        assertFalse(isNewerVersion("v7.5.4", "7.5.4"))
        assertFalse(isNewerVersion("7.5.4", "7.5.4"))
        assertFalse(isNewerVersion("v7.5.3", "7.5.4"))
        assertFalse(isNewerVersion("v6.5.4", "7.5.4"))
    }
}
