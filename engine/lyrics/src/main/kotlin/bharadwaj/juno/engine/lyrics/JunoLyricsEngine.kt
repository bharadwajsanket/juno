package bharadwaj.juno.engine.lyrics

import bharadwaj.juno.core.model.JunoLyricLine
import bharadwaj.juno.core.model.JunoLyricWord
import bharadwaj.juno.core.model.JunoLyricsResult
import com.music.bitchord.data.lyrics.LyricLine
import com.music.bitchord.data.lyrics.LyricsRepository
import com.music.bitchord.data.lyrics.LyricsSource
import javax.inject.Inject
import javax.inject.Singleton

/**
 * JUNO Hilt-managed adapter over BitChord's upstream [LyricsRepository].
 *
 * Isolates JUNO from upstream package/model changes so upstream syncs in
 * `upstream/bitchord/shared` do not require edits across JUNO UI or ViewModels.
 */
@Singleton
class JunoLyricsEngine @Inject constructor() {

    suspend fun fetchLyrics(
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
        isrc: String? = null,
        prioritizeSyllableSync: Boolean = true,
        enabledSources: Set<LyricsSource> = LyricsSource.entries.toSet(),
        sourceOrder: List<LyricsSource> = LyricsSource.entries,
    ): JunoLyricsResult? {
        val result = LyricsRepository.lyrics(
            videoId = videoId,
            title = title,
            artist = artist,
            durationMs = durationMs,
            album = album,
            sources = enabledSources,
            order = sourceOrder,
            prioritizeSyllableSync = prioritizeSyllableSync,
            isrc = isrc,
        ) ?: return null

        return mapResult(result)
    }

    suspend fun fetchFromNamedSource(
        providerName: String,
        videoId: String,
        title: String,
        artist: String,
        durationMs: Long,
        album: String? = null,
    ): JunoLyricsResult? {
        val source = mapSourceName(providerName) ?: return null
        return fetchLyrics(
            videoId = videoId,
            title = title,
            artist = artist,
            durationMs = durationMs,
            album = album,
            enabledSources = setOf(source),
            sourceOrder = listOf(source),
        )
    }

    fun formatAsLrc(result: JunoLyricsResult): String {
        return result.lines.joinToString("\n") { line ->
            val totalMs = line.startTimeMs.coerceAtLeast(0L)
            val mins = totalMs / 60000L
            val secs = (totalMs % 60000L) / 1000L
            val centis = (totalMs % 1000L) / 10L
            "[%02d:%02d.%02d]%s".format(mins, secs, centis, line.text)
        }
    }

    internal fun mapSourceName(name: String): LyricsSource? = when (name) {
        "YouLyPlus" -> LyricsSource.LYRICS_PLUS
        "BetterLyrics" -> LyricsSource.BETTER_LYRICS
        "SimpMusic" -> LyricsSource.SIMP_MUSIC
        "LrcLib" -> LyricsSource.LRCLIB
        "Kugou" -> LyricsSource.KUGOU
        else -> null
    }

    internal fun mapResult(result: LyricsRepository.Result): JunoLyricsResult {
        val mappedLines = result.lines.map(::mapLine)
        return JunoLyricsResult(
            providerName = result.source.name,
            isWordSynced = mappedLines.any { it.words.isNotEmpty() },
            lines = mappedLines,
        )
    }

    private fun mapLine(line: LyricLine): JunoLyricLine {
        return JunoLyricLine(
            startTimeMs = line.timeMs,
            text = line.text,
            words = line.words.map { word ->
                JunoLyricWord(
                    startTimeMs = word.startMs,
                    endTimeMs = word.endMs,
                    text = word.text,
                )
            },
        )
    }
}
