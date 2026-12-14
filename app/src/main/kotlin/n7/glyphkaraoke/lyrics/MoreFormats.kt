package n7.glyphkaraoke.lyrics

import kotlin.math.abs
import n7.glyphkaraoke.game.LyricLine

/**
 * The parts of the fallback sources ([MoreLyrics]) that need no network or JSON, so they run in plain unit tests: which search
 * result is the playing song, NetEase's word-timed YRC, its romaji for Japanese songs.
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

    fun sameTitle(a: String, b: String): Boolean {
        val x = norm(a)
        val y = norm(b)
        return x.isNotEmpty() && y.isNotEmpty() && (x.startsWith(y) || y.startsWith(x))
    }

    private val YRC_LINE = Regex("""^\[(\d+),(\d+)]""")
    private val YRC_WORD = Regex("""\((\d+),(\d+),-?\d+\)""")

    /** A YRC line as it is: its start and end, and every timed token (its text with its spaces, start ms). */
    class YrcLine(val s: Long, val e: Long, val tokens: List<Pair<String, Long>>)

    /** NetEase YRC: `[lineStart,lineLength](wordStart,wordLength,0)word (…)next …`, all in ms; untimed lines (`{"t":…}` credits) skipped. */
    fun yrcLines(yrc: String): List<YrcLine> {
        val out = ArrayList<YrcLine>()
        for (raw in yrc.lineSequence()) {
            val line = raw.trim()
            val head = YRC_LINE.find(line) ?: continue
            val start = head.groupValues[1].toLong()
            val body = line.substring(head.range.last + 1)
            val marks = YRC_WORD.findAll(body).toList()
            val tokens = marks.mapIndexed { i, m ->
                body.substring(m.range.last + 1, if (i + 1 < marks.size) marks[i + 1].range.first else body.length) to m.groupValues[1].toLong()
            }
            out += YrcLine(start, start + head.groupValues[2].toLong(), tokens)
        }
        out.sortBy { it.s }
        return out
    }

    /**
     * YRC lines with a time for every word. A token without a trailing space is part of a longer word ("Blin" "ding "), so it is
     * glued to the next one and the word keeps the first token's time. [splitHan]: in a Chinese song every character is a token
     * and a syllable of its own, so a token ending with one ends a word too (else the whole line was one word).
     */
    fun parseYrc(yrc: String, splitHan: Boolean = false): List<LyricLine> {
        val out = yrcLines(yrc).map { l ->
            val words = ArrayList<Pair<String, Long>>()
            var piece = StringBuilder()
            var pieceStart = -1L
            l.tokens.forEachIndexed { i, (text, t) ->
                if (pieceStart < 0) pieceStart = t
                piece.append(text)
                if (text.isEmpty() || text.last().isWhitespace() || i == l.tokens.lastIndex || splitHan && Cjk.isHan(text.last())) {
                    val w = piece.toString().trim()
                    if (w.isNotEmpty()) words += w to pieceStart
                    piece = StringBuilder()
                    pieceStart = -1
                }
            }
            LyricLine(l.s, l.e, words.joinToString(" ") { it.first }, words.ifEmpty { null })
        }
        return dropCredits(out)
    }

    private val CJK = Regex("""[぀-ヿ㐀-鿿가-힯]""")

    /** The head of a credit line in Chinese or Japanese: "作词 : …", "编曲：…". */
    private val CREDIT = Regex("""^\s*(作词|作詞|作曲|编曲|編曲|词|詞|曲|制作人|製作人|监制|監製|混音|和声|和聲|录音|母带|出品|发行|演唱|原唱)\s*[:：]""")

    /**
     * NetEase writes the credits of every song in Chinese ("作词 : …"), sometimes as timed lines. Lines that start like a credit
     * go from any song; in a song that is not itself mostly in CJK every CJK line is taken for a credit, not words.
     */
    fun dropCredits(lines: List<LyricLine>): List<LyricLine> {
        val cut = lines.filterNot { CREDIT.containsMatchIn(it.text) }
        val withCjk = cut.count { CJK.containsMatchIn(it.text) }
        if (withCjk == 0 || withCjk * 10 >= cut.size * 3) return cut
        return cut.filterNot { CJK.containsMatchIn(it.text) }
    }

    /**
     * NetEase lyrics of one song: word times from YRC when there are any, else the LRC lines. A Japanese song takes NetEase's
     * romaji, a line for a line ([yromaLrc] goes with the YRC lines, [romaLrc] with the LRC ones): with YRC the morae are shared
     * out to the timed tokens ([Cjk.align]) so the words keep their times; else, or when they do not add up, the romaji line
     * with the line's time. A Japanese line without romaji stays as it is. A Chinese song keeps a time for every character
     * ([Cjk.latin] spells it later).
     */
    fun netease(lrc: String?, yrc: String?, romaLrc: String? = null, yromaLrc: String? = null): List<LyricLine> {
        val ylines = yrc?.let(::yrcLines).orEmpty()
        val probe = ylines.map { l -> LyricLine(l.s, l.e, l.tokens.joinToString("") { it.first }) }
        val japanese = Cjk.japanese(probe)
        val words = yrc?.let { parseYrc(it, splitHan = !japanese && Cjk.chinese(probe)) }.orEmpty()
        if (words.any { it.text.isNotBlank() }) {
            if (!japanese) return words
            val roma = romaLines(yromaLrc ?: romaLrc)
            if (roma.isEmpty()) return words
            val used = HashSet<Int>()
            val tokensAt = ylines.associateBy { it.s }
            return words.map { w ->
                if (!japaneseText(w.text)) return@map w
                val k = roma.indices.filter { it !in used && abs(roma[it].s - w.s) <= ROMA_NEAR_MS }.minByOrNull { abs(roma[it].s - w.s) }
                    ?: return@map w
                used += k
                val aligned = tokensAt[w.s]?.tokens?.let { Cjk.align(it, roma[k].text.split(' ')) }
                if (aligned != null) LyricLine(w.s, w.e, aligned.joinToString(" ") { it.first }, aligned)
                else LyricLine(w.s, w.e, Cjk.romaji(roma[k].text), null)
            }
        }
        val lines = dropCredits(lrc?.let(LyricsFormats::parseLrc).orEmpty())
        if (!Cjk.japanese(lines)) return lines
        val roma = romaLines(romaLrc)
        if (roma.isEmpty()) return lines
        return lines.map { l ->
            if (!japaneseText(l.text)) return@map l
            val r = roma.minByOrNull { abs(it.s - l.s) }?.takeIf { abs(it.s - l.s) <= LRC_SAME_MS } ?: return@map l
            LyricLine(l.s, l.e, Cjk.romaji(r.text), null)
        }
    }

    private fun japaneseText(s: String) = s.any { Cjk.isKana(it) || Cjk.isHan(it) }

    private fun romaLines(lrc: String?) = lrc?.let(LyricsFormats::parseLrc).orEmpty().filter { it.text.isNotBlank() }

    /** NetEase times the romaji of a YRC line a little apart from it (a line at 0.930 s, its romaji at 1.057 s). */
    private const val ROMA_NEAR_MS = 800L

    /** The romaji of an LRC line has its time stamp; a little slack for rounding. */
    private const val LRC_SAME_MS = 300L
}
