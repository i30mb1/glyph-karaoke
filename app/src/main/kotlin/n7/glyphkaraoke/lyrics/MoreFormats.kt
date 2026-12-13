package n7.glyphkaraoke.lyrics

import kotlin.math.abs
import n7.glyphkaraoke.game.LyricLine

/**
 * The parts of the fallback sources ([MoreLyrics]) that need no network or JSON, so they run in plain unit tests: which search
 * result is the playing song, NetEase's word-timed YRC.
 */
object MoreFormats {

    /** One search result: [durationMs] 0 when the source does not say. */
    data class Candidate(val id: String, val title: String, val artist: String, val durationMs: Long)

    private const val SAME_LENGTH_MS = 3000L

    /**
     * The result that is the playing song, or null. The artist must match (either alphabet, by sound); then the length within
     * ±3 s when both are known, else the title. A cover or a song of the same name by somebody else never passes.
     */
    fun pick(results: List<Candidate>, track: TrackInfo): Candidate? {
        val (artist, title) = LyricsFormats.query(track.title, track.artist)
        val same = results.filter { LyricsFormats.sameArtist(it.artist, artist) }
        return if (track.durationMs > 0 && same.any { it.durationMs > 0 }) {
            same.filter { it.durationMs > 0 && abs(it.durationMs - track.durationMs) <= SAME_LENGTH_MS }
                .minByOrNull { abs(it.durationMs - track.durationMs) }
        } else {
            same.firstOrNull { sameTitle(it.title, title) }
        }
    }

    private fun norm(s: String) = LyricsFormats.cleanTitle(s).lowercase().replace('ё', 'е').filter { it.isLetterOrDigit() }

    private fun sameTitle(a: String, b: String): Boolean {
        val x = norm(a)
        val y = norm(b)
        return x.isNotEmpty() && y.isNotEmpty() && (x.startsWith(y) || y.startsWith(x))
    }

    private val YRC_LINE = Regex("""^\[(\d+),(\d+)]""")
    private val YRC_WORD = Regex("""\((\d+),(\d+),-?\d+\)""")

    /**
     * NetEase YRC: `[lineStart,lineLength](wordStart,wordLength,0)word (…)next …`, all in ms. A token without a trailing space is
     * part of a longer word ("Blin" "ding "), so it is glued to the next one and the word keeps the first token's time.
     * Lines that are not timed (the `{"t":…}` credits) are skipped.
     */
    fun parseYrc(yrc: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        for (raw in yrc.lineSequence()) {
            val line = raw.trim()
            val head = YRC_LINE.find(line) ?: continue
            val start = head.groupValues[1].toLong()
            val end = start + head.groupValues[2].toLong()
            val body = line.substring(head.range.last + 1)
            val marks = YRC_WORD.findAll(body).toList()
            val words = ArrayList<Pair<String, Long>>()
            var piece = StringBuilder()
            var pieceStart = -1L
            marks.forEachIndexed { i, m ->
                val text = body.substring(m.range.last + 1, if (i + 1 < marks.size) marks[i + 1].range.first else body.length)
                if (pieceStart < 0) pieceStart = m.groupValues[1].toLong()
                piece.append(text)
                if (text.isEmpty() || text.last().isWhitespace() || i == marks.lastIndex) {
                    val w = piece.toString().trim()
                    if (w.isNotEmpty()) words += w to pieceStart
                    piece = StringBuilder()
                    pieceStart = -1
                }
            }
            val text = words.joinToString(" ") { it.first }
            out += LyricLine(start, end, text, words.ifEmpty { null })
        }
        out.sortBy { it.s }
        return dropCredits(out)
    }

    private val CJK = Regex("""[぀-ヿ㐀-鿿가-힯]""")

    /**
     * NetEase writes the credits of every song in Chinese ("作词 : …"), sometimes as timed lines. In a song that is not itself
     * mostly in CJK such lines are credits, not words.
     */
    fun dropCredits(lines: List<LyricLine>): List<LyricLine> {
        val withCjk = lines.count { CJK.containsMatchIn(it.text) }
        if (withCjk == 0 || withCjk * 10 >= lines.size * 3) return lines
        return lines.filterNot { CJK.containsMatchIn(it.text) }
    }

    /** NetEase lyrics of one song: word times from YRC when there are any, else the LRC lines. */
    fun netease(lrc: String?, yrc: String?): List<LyricLine> {
        val words = yrc?.let(::parseYrc).orEmpty()
        if (words.any { it.text.isNotBlank() }) return words
        return dropCredits(lrc?.let(LyricsFormats::parseLrc).orEmpty())
    }
}
