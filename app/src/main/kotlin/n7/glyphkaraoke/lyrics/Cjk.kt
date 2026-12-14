package n7.glyphkaraoke.lyrics

import java.text.Normalizer
import n7.glyphkaraoke.game.Fold
import n7.glyphkaraoke.game.LyricLine

/**
 * Chinese and Japanese songs in Latin letters, before the engine sees them (owner, 14.12.2026): Chinese characters become
 * pinyin without tones, a syllable a word (我爱你 -> WO AI NI, [PinyinTable]); Japanese takes NetEase's romaji ([romaji], [align]):
 * kanji cannot be read without a dictionary, so a Japanese line nobody spelled out keeps its kanji and the engine leaves those
 * words out as before ([Fold]). Korean and kana alone are spelled by [Fold] itself.
 */
object Cjk {

    fun isKana(c: Char) = c in 'ぁ'..'ゖ' || c in 'ァ'..'ヺ' || c == 'ー' || c in 'ｦ'..'ﾝ'

    fun isHan(c: Char) = c in '㐀'..'䶿' || c in '一'..'鿿' || c in '豈'..'﫿' || c == '々' || c == '〆'

    private fun hasText(l: LyricLine) = l.text.isNotBlank()

    /** A song in Japanese: kana in two lines or more (Chinese has none), or in its only line. */
    fun japanese(lines: List<LyricLine>): Boolean {
        val kana = lines.count { l -> l.text.any(::isKana) }
        return kana >= 2 || kana == 1 && lines.count(::hasText) <= 2
    }

    /** A song in Chinese: Chinese characters and no kana. */
    fun chinese(lines: List<LyricLine>): Boolean = !japanese(lines) && lines.any { l -> l.text.any(::isHan) }

    /** Of the lines with words, the share still in Japanese letters (0 when NetEase spelled them all). */
    fun unspelled(lines: List<LyricLine>): Double {
        val n = lines.count(::hasText)
        return if (n == 0) 0.0 else lines.count { l -> l.text.any { isKana(it) || isHan(it) } }.toDouble() / n
    }

    /** [lyrics] with Chinese in pinyin; anything else as it was. */
    fun latin(lyrics: Lyrics): Lyrics {
        if (lyrics !is Lyrics.Synced || !chinese(lyrics.lines)) return lyrics
        return lyrics.copy(lines = lyrics.lines.map(::pinyinLine))
    }

    // ---------------- Chinese ----------------

    /** The pinyin of [c] without tones; null for a character the table does not have. */
    fun pinyin(c: Char): String? {
        val i = PinyinTable.HAN.binarySearch(c)
        return if (i < 0) null else PinyinTable.SYLLABLES[PinyinTable.IDX[i].code - 0x100]
    }

    private fun String.binarySearch(c: Char): Int {
        var lo = 0
        var hi = length - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val m = this[mid]
            if (m < c) lo = mid + 1 else if (m > c) hi = mid - 1 else return mid
        }
        return -1
    }

    /**
     * The words of a Chinese text: every character its own syllable, other words (Latin letters, digits) as they are;
     * Chinese punctuation goes, a Chinese question or exclamation mark stays on the word before it.
     */
    fun pinyinWords(text: String): List<String> {
        val s = Normalizer.normalize(text, Normalizer.Form.NFKC)
        val out = ArrayList<String>()
        val word = StringBuilder()
        fun flush() { if (word.isNotEmpty()) { out += word.toString(); word.clear() } }
        for (c in s) {
            when {
                isHan(c) -> { flush(); pinyin(c)?.let { out += it } }
                c == '?' || c == '!' -> if (word.isNotEmpty()) word.append(c) else if (out.isNotEmpty()) out[out.lastIndex] += c
                c.isWhitespace() || !(c.isLetterOrDigit() || c == '\'' || c == '-') -> flush()
                else -> word.append(c)
            }
        }
        flush()
        return out
    }

    /** A line in pinyin. Word times stay: a word of several characters shares its time out evenly, up to the next word. */
    fun pinyinLine(l: LyricLine): LyricLine {
        if (l.text.none(::isHan)) return l
        val words = l.words ?: return LyricLine(l.s, l.e, pinyinWords(l.text).joinToString(" "), null)
        val out = ArrayList<Pair<String, Long>>()
        words.forEachIndexed { i, (w, t) ->
            val parts = pinyinWords(w)
            if (parts.isEmpty()) return@forEachIndexed
            val next = words.getOrNull(i + 1)?.second ?: l.e ?: (t + 300L * parts.size)
            val step = (next - t).coerceAtLeast(0) / parts.size
            parts.forEachIndexed { k, p -> out += p to t + k * step }
        }
        return LyricLine(l.s, l.e, out.joinToString(" ") { it.first }, out.ifEmpty { null })
    }

    // ---------------- Japanese ----------------

    /** A piece of a romaji line: a mora or a few ([mora]), or a word that is not Japanese (an English line in the song). */
    private class Unit(var text: String, val time: Long?, val mora: Boolean)

    private val MORA = Regex("^[bcdfghjklmnpqrstvwxyz]{0,3}[aeiou]$|^n$")

    /** Particles and endings a Japanese word often ends with: a word breaks after them. */
    private val ENDS = setOf("wa", "ga", "no", "ni", "wo", "de", "to", "mo", "he", "ne", "yo", "te", "ba", "ya", "ru", "ta", "da", "tta", "tte")

    /**
     * Longest word made of morae, in letters; a particle ending a word may take it to [WORD_MAX_ENDING]. Short: a word of the
     * matrix is 4-5 big letters, 6-7 small ones, and a guess at where a Japanese word ends is better short than long.
     */
    private const val WORD_MAX = 6
    private const val WORD_MAX_ENDING = 8

    /** Letters and digits of a romaji piece, lower case, with a `?` or `!` it ends with. */
    private fun clean(s: String): String {
        val n = Normalizer.normalize(s, Normalizer.Form.NFKC)
        val core = n.filter { it.isLetterOrDigit() && it.code < 0x250 || it == '\'' }.lowercase()
        val flag = n.lastOrNull { it == '?' || it == '!' }
        return if (core.isEmpty()) "" else core + (flag?.toString() ?: "")
    }

    private fun letters(s: String) = s.count { it.isLetterOrDigit() }

    /**
     * Romaji as NetEase writes it, a mora at a time ("shi zu mu yo u ni to ke te"), made into words the matrix can show:
     * SHIZUMU YOUNI TOKETE. «n», a long vowel and a repeated vowel join the mora before; a word ends after a particle or an
     * ending (no, ni, te, ru, ta...) once it has two pieces, and is never longer than 8 letters (10 with its particle).
     * A piece that is not a mora (an English word in the line) is a word of its own. [Unit.time]: the word keeps its first one.
     */
    private fun words(units: List<Unit>): List<Pair<String, Long?>> {
        val us = ArrayList<Unit>()
        for (u in units) {
            if (u.text.isEmpty()) continue
            val prev = us.lastOrNull()
            val t = u.text.trimEnd('?', '!')
            val p = prev?.text?.trimEnd('?', '!')
            val joins = prev != null && prev.mora && u.mora && p != null && p.isNotEmpty() && (
                t == "n" || t == "u" && p.last() in "ou" || t == "i" && p.last() == 'e' || t.length == 1 && t[0] in "aeiou" && p.last() == t[0])
            if (joins) prev!!.text = p + u.text else us += Unit(u.text, u.time, u.mora)
        }
        val out = ArrayList<Pair<String, Long?>>()
        val piece = ArrayList<Unit>()
        fun flush() {
            if (piece.isEmpty()) return
            out += piece.joinToString("") { it.text.trimEnd('?', '!') } + (piece.last().text.lastOrNull()?.takeIf { it == '?' || it == '!' }?.toString() ?: "") to piece.first().time
            piece.clear()
        }
        var lastMora = false
        for (u in us) {
            if (!u.mora) { flush(); out += u.text to u.time; lastMora = false; continue }
            val bare = u.text.trimEnd('?', '!')
            val ending = bare in ENDS
            val len = piece.sumOf { letters(it.text) } + letters(bare)
            if (piece.isNotEmpty() && len > WORD_MAX && !(ending && len <= WORD_MAX_ENDING)) flush()
            piece += u
            lastMora = true
            if (ending && piece.size >= 2) flush()
        }
        // a particle left alone at the end of the line goes with the word before it (yoru ni -> yoruni)
        val tail = piece.singleOrNull()
        val prev = out.lastOrNull()
        if (tail != null && tail.text.trimEnd('?', '!') in ENDS && prev != null && lastMora && letters(prev.first) + letters(tail.text) <= WORD_MAX_ENDING) {
            out[out.lastIndex] = prev.first.trimEnd('?', '!') + tail.text to prev.second
            piece.clear()
        }
        flush()
        return out
    }

    /** A romaji line in words (no times): `shi zu mu yo u ni` -> `shizumu youni`. */
    fun romaji(line: String): String =
        words(line.split(' ').map { Unit(clean(it), null, MORA.matches(clean(it).trimEnd('?', '!'))) }).joinToString(" ") { it.first }

    private const val SMALL = "ゃゅょぁぃぅぇぉゎャュョァィゥェォヮー"

    /** Romaji of a kana token, with the readings NetEase writes for the particles は, を, へ. */
    private fun kanaReadings(tok: String): List<String> {
        val r = Fold.fold(tok).lowercase()
        return when (tok) {
            "は", "ハ" -> listOf(r, "wa")
            "を", "ヲ" -> listOf("wo", "o")
            "へ", "ヘ" -> listOf(r, "e")
            else -> listOf(r)
        }
    }

    /**
     * A Japanese line with a time for each character or few ([tokens], from YRC: (text, start ms)) and the same line in
     * romaji morae ([morae]): the morae shared out to the tokens, so the romaji words keep the times. Kana tokens are read and
     * found among the morae; the morae between them belong to the kanji in between (one piece at the first kanji's time).
     * Null when they do not add up: the caller shows the romaji with line times.
     */
    fun align(tokens: List<Pair<String, Long>>, morae: List<String>): List<Pair<String, Long>>? {
        // っ goes with the token after it (った -> tta), small kana and ー with the one before (きゃ -> kya)
        val toks = ArrayList<Pair<String, Long>>()
        var carry: Pair<String, Long>? = null
        for ((raw, t) in tokens) {
            val s = Normalizer.normalize(raw, Normalizer.Form.NFKC).filter { it.isLetterOrDigit() || isKana(it) || isHan(it) }
            if (s.isEmpty()) continue
            if (s.all { it == 'っ' || it == 'ッ' }) { carry = (carry?.first.orEmpty() + s) to (carry?.second ?: t); continue }
            val cur = carry?.let { (it.first + s) to it.second } ?: (s to t)
            carry = null
            if (cur.first.all { it in SMALL } && toks.isNotEmpty()) toks[toks.lastIndex] = (toks.last().first + cur.first) to toks.last().second
            else toks += cur
        }
        carry?.let { toks += it }
        val ms = morae.map { clean(it) }.filter { it.isNotEmpty() }
        val bare = ms.map { it.trimEnd('?', '!') }
        val units = ArrayList<Unit>()
        var p = 0
        var pending: Long? = null // the time of the first kanji waiting for its morae
        fun take(at: Int, r: String): Int {
            var acc = ""
            for (k in 1..minOf(6, bare.size - at)) {
                acc += bare[at + k - 1]
                if (acc == r) return k
                if (acc.length >= r.length) return -1
            }
            return -1
        }
        for ((tok, t) in toks) {
            val kana = tok.all(::isKana)
            val latin = tok.all { it.isLetterOrDigit() && it.code < 0x250 }
            if (!kana && !latin) { if (pending == null) pending = t; continue }
            val reads = if (kana) kanaReadings(tok) else listOf(tok.lowercase())
            var found = -1
            var skip = 0
            val from = if (pending != null) 1 else 0
            search@ for (j in from until (if (pending != null) bare.size - p else 1)) {
                for (r in reads) { val k = take(p + j, r); if (k > 0) { found = k; skip = j; break@search } }
            }
            if (found < 0) return null
            pending?.let { units += Unit(ms.subList(p, p + skip).joinToString(""), it, true) }
            pending = null
            units += Unit(ms.subList(p + skip, p + skip + found).joinToString(""), t, latin.not() || MORA.matches(bare[p + skip]))
            p += skip + found
        }
        if (pending != null) {
            if (p >= ms.size) return null
            units += Unit(ms.subList(p, ms.size).joinToString(""), pending, true)
            p = ms.size
        }
        if (p < ms.size || units.isEmpty()) return null
        return words(units).map { it.first to it.second!! }
    }
}
