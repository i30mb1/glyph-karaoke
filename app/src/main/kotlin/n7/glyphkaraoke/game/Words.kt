package n7.glyphkaraoke.game

import kotlin.math.abs
import kotlin.math.pow

/** The pictures an accent word can bring. */
enum class Pic {
    HEART, STAR, SUN, MOON, FIRE, RAIN, SEA, BOOM, MONEY, BLOOD, SNOW, LIGHT, EYES, PHONE, CLOCK, CAR, SKY, SKULL, CROWN, BOLT,
    SMILE, FLOWER, HOME, NOTE,
}

/** How a word longer than one line (25 LEDs) is shown. */
enum class LongWords {
    /** Two lines when the word splits at a good hyphenation point, else a marquee. The owner's choice. */
    MIX,
    /** Hyphenated pieces one after another. */
    CHUNKS,
    /** Two lines, else hyphenated pieces. */
    TWO,
    /** Always a marquee. */
    MARQUEE,
}

/** A dot font from [src] (rows split by '/', '#' lit) and [same] (look-alikes drawn with another glyph). */
internal class Face(src: Map<Char, String>, same: Map<Char, Char>) {
    private val glyphs: Map<Char, List<String>> = buildMap {
        src.forEach { (c, rows) -> put(c, rows.split('/')) }
        same.forEach { (c, other) -> put(c, getValue(other)) }
    }

    fun glyph(c: Char): List<String>? = glyphs[c]

    fun count(s: String) = s.count { glyphs.containsKey(it) }

    /** Width in LEDs: glyph widths plus one LED between glyphs. */
    fun width(s: String): Int {
        var w = 0
        var n = 0
        for (c in s) { val g = glyphs[c] ?: continue; w += g[0].length; n++ }
        return w + maxOf(0, n - 1)
    }

    /** Draws [s] with its top-left at ([x0], [y0]); [dy] moves glyph i up or down; at most [n] glyphs (typewriter). */
    fun draw(b: Buf, s: String, x0: Int, y0: Int, v: Double, dy: ((Int) -> Int)? = null, n: Int = Int.MAX_VALUE) {
        var x = x0
        var i = 0
        for (c in s) {
            val g = glyphs[c] ?: continue
            if (i >= n) break
            val oy = dy?.invoke(i) ?: 0
            for (r in g.indices) for (k in g[r].indices) if (g[r][k] == '#') b.put(x + k, y0 + r + oy, v)
            x += g[0].length + 1
            i++
        }
    }
}

/** The 7-row font: Cyrillic, Latin, digits, - ? ! $ and the apostrophe. */
internal val Font = Face(FONT_SRC, FONT_SAME)

/** The 5-row font, most letters 3 LEDs wide: for a word the big one cannot fit on one line. */
internal val Small = Face(SMALL_SRC, FONT_SAME)

/** A word as it is drawn: upper case, cleaned; [q] and [ex] say it had a question or exclamation mark. */
internal data class Shown(val s: String, val q: Boolean, val ex: Boolean)

internal object Words {
    private val HOMO = mapOf('A' to 'А', 'B' to 'В', 'C' to 'С', 'E' to 'Е', 'H' to 'Н', 'K' to 'К', 'M' to 'М', 'O' to 'О', 'P' to 'Р', 'T' to 'Т', 'X' to 'Х', 'Y' to 'У')
    private val VOW = "АЕИОУЫЭЮЯAEIOUY".toSet()
    private const val HY = 4 // '-' is 3 wide + 1 gap
    private val CYRILLIC = Regex("[А-Я]")
    private val LOOKALIKE = Regex("[ABCEHKMOPTXY]")

    fun low(s: String) = s.lowercase().replace('ё', 'е')

    /** Upper case; Ё as Е; Latin look-alikes inside a Cyrillic word become Cyrillic ("умиpай" in LRCLIB). */
    fun display(raw: String): Shown {
        var s = raw.uppercase().replace('Ё', 'Е')
        s = s.split(' ').joinToString(" ") { w -> if (CYRILLIC.containsMatchIn(w)) LOOKALIKE.replace(w) { HOMO.getValue(it.value[0]).toString() } else w }
        val q = '?' in s
        val ex = '!' in s
        s = s.replace(Regex("[’`]"), "'")
            .replace(Regex("[^А-ЯA-Z0-9\\-' ]"), "")
            .replace(Regex("(^|\\s)'+|'+(\\s|$)"), "$1$2")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^-+|-+$"), "")
            .trim()
        return Shown(s, q, ex)
    }

    fun syllables(s: String) = maxOf(1, s.uppercase().replace('Ё', 'Е').count { it in VOW })

    /** Penalty for a break before position [p] (0 best), null where hyphenation forbids it. */
    fun breakPen(s: String, p: Int): Double? {
        if (s.substring(0, p).none { it in VOW } || s.substring(p).none { it in VOW }) return null
        if (s[p] in "ЬЪЙ") return null
        val a = s[p - 1]
        val b = s[p]
        if (a == '-' || a == ' ') return 0.0
        if (b == '-' || b == ' ' || b == '\'' || a == '\'') return null
        val va = a in VOW
        val vb = b in VOW
        if (!va && vb) return null // ХОЧ|ЕШЬ: a consonant never leaves its vowel
        if (va && !vb) return if (p + 1 < s.length && s[p + 1] in VOW) 0.0 else 2.5 // ПО|ЖА best; ТО|ЛЬКО poor
        if (!va && !vb) return if (a in "ЬЙ" || a == b) 0.0 else 1.0 // ТОЛЬ|КО, ГРУП|ПА best; СЛАД|КИХ fair
        return 3.0 // ДУМА|Ю: last resort
    }

    fun breaks(s: String) = (1 until s.length).filter { breakPen(s, it) != null }

    /** Fewest pieces, then the best breaks, then pieces of even width; every piece but the last ends with '-'. */
    fun chunk(s: String, maxW: Int): List<String> {
        val n = s.length
        val cost = DoubleArray(n + 1) { Double.NaN }
        val prev = IntArray(n + 1) { -1 }
        cost[0] = 0.0
        val br = breaks(s)
        val ends = br + n
        val starts = listOf(0) + br
        for (i in starts) {
            if (cost[i].isNaN()) continue
            for (j in ends) {
                if (j <= i) continue
                val piece = s.substring(i, j).trim()
                val hy = j < n && !piece.endsWith('-')
                val w = Font.width(piece) + if (hy) HY else 0
                if (w > maxW) break
                val c = cost[i] + 1000 + (if (j < n) breakPen(s, j)!! * 60 else 0.0) + (maxW - w).toDouble().pow(2) * 0.3
                if (cost[j].isNaN() || c < cost[j]) { cost[j] = c; prev[j] = i }
            }
        }
        if (cost[n].isNaN()) { // no vowel to break at: cut where it fits
            val out = mutableListOf<String>()
            var rest = s
            while (Font.width(rest) > maxW) {
                var p = 1
                while (p < rest.length - 1 && Font.width(rest.substring(0, p + 1)) + HY <= maxW) p++
                out += rest.substring(0, p) + "-"
                rest = rest.substring(p)
            }
            out += rest
            return out
        }
        val cuts = mutableListOf<Pair<Int, Int>>()
        var j = n
        while (j > 0) { cuts.add(0, prev[j] to j); j = prev[j] }
        return cuts.map { (i, jj) -> val piece = s.substring(i, jj).trim(); if (jj < n && !piece.endsWith('-')) "$piece-" else piece }
    }

    /**
     * Two lines split at a space or a good hyphenation point; null when there is none. They fit 21 LEDs of the big font
     * (the disc narrows at rows 5 and 19), 23 of the small one (rows 7..17).
     */
    fun twoLines(s: String, small: Boolean = false): Pair<String, String>? {
        val face = if (small) Small else Font
        val maxW = if (small) 23 else 21
        var best: Pair<String, String>? = null
        var bestScore = Double.MAX_VALUE
        val spaces = s.indices.filter { it > 0 && s[it] == ' ' }
        val cands = spaces.ifEmpty { breaks(s) }
        for (p in cands) {
            val a = s.substring(0, p).trim()
            val b = s.substring(p).trim()
            val pen = if (spaces.isNotEmpty()) 0.0 else breakPen(s, p)!!
            if (a.replace("-", "").length < 2 || b.replace("-", "").length < 2 || pen > 1) continue // no "A / ROUND"
            val wa = face.width(a)
            val wb = face.width(b)
            if (wa <= maxW && wb <= maxW) {
                val sc = abs(wa - wb) + pen * 10
                if (sc < bestScore) { bestScore = sc; best = a to b }
            }
        }
        return best
    }

    fun layout(text: String, mode: LongWords): List<WordFrame> {
        if (Font.width(text) <= 25) return listOf(WordFrame(listOf(text), null, 1.0))
        // the small font on one line beats any split or scroll ("ХОЧЕШЬ" whole); two big lines beat two small ones
        if (Small.width(text) <= 25) return listOf(WordFrame(listOf(text), null, 1.0, small = true))
        if (mode == LongWords.TWO || mode == LongWords.MIX) {
            twoLines(text)?.let { return listOf(WordFrame(listOf(it.first, it.second), null, 1.0)) }
            twoLines(text, small = true)?.let { return listOf(WordFrame(listOf(it.first, it.second), null, 1.0, small = true)) }
        }
        if (mode == LongWords.MIX || mode == LongWords.MARQUEE) return listOf(WordFrame(emptyList(), text, 1.0))
        val parts = chunk(text, 25)
        val len = { p: String -> p.removeSuffix("-").length }
        val tot = parts.sumOf(len).toDouble()
        return parts.map { WordFrame(listOf(it), null, len(it) / tot) }
    }

    private fun tokens(s: String) = low(s).replace(Regex("[^a-zа-я\\- ]"), "").split(Regex("\\s+")).map { it.trim('-') }.filter { it.isNotEmpty() }

    private fun isWaveTok(t: String, line: List<String>): Boolean {
        val parts = t.split('-').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return false
        if (parts.all { it in WAVE_STRONG || Regex("^(.)\\1{2,}$").matches(it) }) return true
        if (parts.all { it in WAVE_WEAK || it in WAVE_STRONG }) return parts.size > 1 || line.count { it == t } > 1
        return false
    }

    /** The picture of [raw] (null if none) and whether it makes the letters bounce; [lineText] tells repeated "на на". */
    fun accentOf(raw: String, lineText: String? = null): Pair<Pic?, Boolean> {
        val line = tokens(lineText ?: raw)
        var pic: Pic? = null
        var wave = false
        for (t in tokens(raw)) {
            if (pic == null) {
                for (r in ACCENT_RULES) if (r.yes.containsMatchIn(t) && !(r.no?.containsMatchIn(t) ?: false)) { pic = r.pic; break }
            }
            if (isWaveTok(t, line) || DANCE_RULE.containsMatchIn(t)) wave = true
        }
        return pic to wave
    }
}

/** One picture of a word on the matrix: one or two lines (in the [small] font when the big one does not fit), or a marquee; [f] is its share of the word's time. */
internal class WordFrame(val lines: List<String>, val marquee: String?, val f: Double, val small: Boolean = false)
