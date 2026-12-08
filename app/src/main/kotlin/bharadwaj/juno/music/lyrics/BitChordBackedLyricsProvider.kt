package bharadwaj.juno.music.lyrics

import android.content.Context
import bharadwaj.juno.engine.lyrics.JunoLyricsEngine
import bharadwaj.juno.music.constants.EnableBetterLyricsKey
import bharadwaj.juno.music.constants.EnableKugouKey
import bharadwaj.juno.music.constants.EnableLrcLibKey
import bharadwaj.juno.music.constants.EnableSimpMusicKey
import bharadwaj.juno.music.constants.EnableYouLyPlusKey
import bharadwaj.juno.music.utils.dataStore
import bharadwaj.juno.music.utils.get
import kotlinx.coroutines.runBlocking

/**
 * [LyricsProvider] adapter backed by BitChord's `:engine:lyrics` ([JunoLyricsEngine]),
 * replacing the 5 legacy standalone lyrics Gradle modules while preserving JUNO's
 * per-provider DataStore enablement keys and user ordering.
 */
class BitChordBackedLyricsProvider(
    override val name: String,
    private val enabledKey: androidx.datastore.preferences.core.Preferences.Key<Boolean>,
) : LyricsProvider {

    private val engine = JunoLyricsEngine()

    override fun isEnabled(context: Context): Boolean = context.dataStore[enabledKey] ?: true

    override suspend fun getLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> = runCatching {
        val result = engine.fetchFromNamedSource(
            providerName = name,
            videoId = id,
            title = title,
            artist = artist,
            durationMs = duration.coerceAtLeast(0) * 1000L,
            album = album,
        ) ?: throw NoSuchElementException("No lyrics found from $name")
        engine.formatAsLrc(result)
    }

    override suspend fun getAllLyrics(
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
        callback: (String) -> Unit,
    ) {
        getLyrics(id, title, artist, duration, album).onSuccess { callback(it) }
    }
}

val YouLyPlusLyricsProvider = BitChordBackedLyricsProvider("YouLyPlus", EnableYouLyPlusKey)
val BetterLyricsProvider = BitChordBackedLyricsProvider("BetterLyrics", EnableBetterLyricsKey)
val SimpMusicLyricsProvider = BitChordBackedLyricsProvider("SimpMusic", EnableSimpMusicKey)
val LrcLibLyricsProvider = BitChordBackedLyricsProvider("LrcLib", EnableLrcLibKey)
val KuGouLyricsProvider = BitChordBackedLyricsProvider("Kugou", EnableKugouKey)
