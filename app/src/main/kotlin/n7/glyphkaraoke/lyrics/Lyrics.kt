package n7.glyphkaraoke.lyrics

import n7.glyphkaraoke.game.LyricLine

/** What is known about a track, as the player reports it. [durationMs] 0 when the player does not say. */
data class TrackInfo(val title: String, val artist: String, val album: String, val durationMs: Long) {
    /** One key per track for the cache and the per-song offset. */
    val key: String get() = "${artist.trim().lowercase()}|${title.trim().lowercase()}|${(durationMs + 500) / 1000}"
}

/** The lyrics of a track. */
sealed interface Lyrics {
    /** Where the words came from. */
    enum class Source { LRCLIB, NETEASE, LOCAL }

    /** Timed lines; [wordSync] when there is a time for every word. */
    data class Synced(val lines: List<LyricLine>, val wordSync: Boolean, val source: Source = Source.LRCLIB) : Lyrics

    /** Only untimed text, or an instrumental: the toy shows the title and interludes. */
    data object Untimed : Lyrics

    /** LRCLIB has no record for the track. */
    data object NotFound : Lyrics
    data object Unavailable : Lyrics
}

/**
 * A record as LRCLIB returns it, only the fields the app reads. [fromJson] parses `/api/get` and one item of `/api/search`.
 * Kept as the cache format too, so a cached track parses the same way as a fresh one.
 */
data class LrclibRecord(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val durationSec: Double,
    val instrumental: Boolean,
    val syncedLyrics: String?,
    val lyricsfile: String?,
) {
    fun toLyrics(): Lyrics {
        if (instrumental) return Lyrics.Untimed
        lyricsfile?.let { yaml -> LyricsFormats.parseLyricsfile(yaml)?.let { return Lyrics.Synced(it, wordSync = true) } }
        val lrc = syncedLyrics?.let(LyricsFormats::parseLrc).orEmpty()
        return if (lrc.any { it.text.isNotBlank() }) Lyrics.Synced(lrc, wordSync = lrc.any { it.words != null }) else Lyrics.Untimed
    }
}
