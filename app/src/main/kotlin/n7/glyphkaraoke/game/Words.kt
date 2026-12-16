package n7.glyphkaraoke.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

/** The pictures an accent word can bring. */
enum class Pic {
    HEART, STAR, SUN, MOON, FIRE, RAIN, SEA, BOOM, MONEY, BLOOD, SNOW, LIGHT, EYES, PHONE, CLOCK, CAR, SKY, SKULL, CROWN, BOLT,
    SMILE, FLOWER, HOME, NOTE,
    BROKEN, ANGEL, DEVIL, CAT, GHOST, ROCKET, GLOBE, GAME, CODE, TREE, GIFT, RADAR, SMOKE, GLASS,
    DOG, BFLY, GEM, LIPS, PLANE, COFFEE, CAMERA, DICE, INF, MAIL,
    WISH, SAD, ALONE, EAR, DISCO,
    THINK, HAND, CITY, FRIEND,
    GIRL, BOY, PEOPLE, SORRY, BELIEVE, NAME, VOICE, WINDOW, ROOM, WOUND, STEPS, MOVIE, PAST, RAINBOW, AUTUMN,
    KISS, HUG, RING, MISS, BABY, MOM, FEEL,
    SAY,
    LIFE, AGAIN, BEST, GO, TOGETHER, WHY, BYE, LIE, WAIT, STRONG, BEAUTY, WATER, CRAZY, STOP, WEAR, FEAR, TRUTH,
}

/** What the meaning of a word does to its own letters ("падаю" drops them one by one, "снова" echoes). */
enum class Trick {
    GLITCH, CRACK, FALL, RISE, ECHO, MIRROR, WIND, FLIP, DRUNK, WHISPER, LOUD, FAST, WAIT, JUMP,
    GROW, SHRINK, SHIVER, MELT, SLICE, JOIN, PART, PULSE, FLICKER, BACK,
    /** "нет": the word shakes its head; "да": it nods. */
    NO, NOD,
}

/** What a word brings: its picture, whether its letters bounce (ла-ла, dance), and its trick. */
internal data class Accent(val pic: Pic?, val wave: Boolean, val trick: Trick?)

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

    /**
     * Draws [s] with its top-left at ([x0], [y0]); [dy] moves glyph i up or down; at most [n] glyphs (typewriter). [sway] is a
     * lasting move (a bounce, a hop on the beat): it never takes a glyph past the round edge of the disc.
     */
    fun draw(b: Buf, s: String, x0: Int, y0: Int, v: Double, dy: ((Int) -> Int)? = null, n: Int = Int.MAX_VALUE, sway: ((Int) -> Int)? = null) {
        var x = x0
        var i = 0
        for (c in s) {
            val g = glyphs[c] ?: continue
            if (i >= n) break
            val base = dy?.invoke(i) ?: 0
            val oy = base + (sway?.let { Grid.fitDy(x, x + g[0].length - 1, y0 + base, g.size, it(i)) } ?: 0)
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

/** A word as it is drawn: upper case, cleaned; [q], [ex] and [dots] say it had a question mark, an exclamation mark, "...". */
internal data class Shown(val s: String, val q: Boolean, val ex: Boolean, val dots: Boolean)

internal object Words {
    private val HOMO = mapOf('A' to 'А', 'B' to 'В', 'C' to 'С', 'E' to 'Е', 'H' to 'Н', 'K' to 'К', 'M' to 'М', 'O' to 'О', 'P' to 'Р', 'T' to 'Т', 'X' to 'Х', 'Y' to 'У')
    private val VOW = "АЕИОУЫЭЮЯІЇЄAEIOUY".toSet()
    private const val HY = 4 // '-' is 3 wide + 1 gap
    private val CYRILLIC = Regex("[А-ЯІЇЄҐЎ]")
    private val LOOKALIKE = Regex("[ABCEHKMOPTXY]")

    private val DOTS = Regex("\\.\\.\\.|…")
    private val STUTTER = Regex("^(([a-zа-яіїєґў])-)+(?=\\2)")

    fun low(s: String) = s.lowercase().replace('ё', 'е')

    /** A word written in capitals inside an ordinary line is shouted. */
    fun isCaps(w: String) = w == w.uppercase() && w.count { it in 'A'..'Z' || it in 'a'..'z' || it in 'А'..'я' || it in "ЁёІЇЄҐЎіїєґў" } >= 2

    /** "п-п-прощай" -> "прощай" and how many times its first letter stutters. */
    fun unstutter(raw: String): Pair<String, Int> {
        var n = 0
        val out = raw.split(' ').joinToString(" ") { w ->
            val m = STUTTER.find(low(w)) ?: return@joinToString w
            n = maxOf(n, m.value.length / 2)
            w.substring(m.value.length)
        }
        return out to n
    }

    /**
     * Upper case; Ё as Е; other alphabets as letters the font has ([Fold]); Latin look-alikes inside a Cyrillic word become
     * Cyrillic ("умиpай" in LRCLIB).
     */
    fun display(raw: String): Shown {
        var s = Fold.fold(raw).uppercase().replace('Ё', 'Е')
        s = s.split(' ').joinToString(" ") { w -> if (CYRILLIC.containsMatchIn(w)) LOOKALIKE.replace(w) { HOMO.getValue(it.value[0]).toString() } else w }
        val q = '?' in s
        val ex = '!' in s
        s = s.replace(Regex("[’`]"), "'")
            .replace(Regex("[^А-ЯІЇЄҐЎA-Z0-9\\-' ]"), "")
            .replace(Regex("(^|\\s)'+|'+(\\s|$)"), "$1$2")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^-+|-+$"), "")
            .trim()
        return Shown(s, q, ex, DOTS.containsMatchIn(raw))
    }

    fun syllables(s: String) = maxOf(1, Fold.fold(s).uppercase().replace('Ё', 'Е').count { it in VOW })

    /** Penalty for a break before position [p] (0 best), null where hyphenation forbids it. */
    fun breakPen(s: String, p: Int): Double? {
        if (s.substring(0, p).none { it in VOW } || s.substring(p).none { it in VOW }) return null
        if (s[p] in "ЬЪЙЎ") return null
        val a = s[p - 1]
        val b = s[p]
        if (a == '-' || a == ' ') return 0.0
        if (b == '-' || b == ' ' || b == '\'' || a == '\'') return null
        val va = a in VOW
        val vb = b in VOW
        if (!va && vb) return null // ХОЧ|ЕШЬ: a consonant never leaves its vowel
        if (va && !vb) return if (p + 1 < s.length && s[p + 1] in VOW) 0.0 else 2.5 // ПО|ЖА best; ТО|ЛЬКО poor
        if (!va && !vb) return if (a in "ЬЙЎ" || a == b) 0.0 else 1.0 // ТОЛЬ|КО, ГРУП|ПА best; СЛАД|КИХ fair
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

    /** Rows of three lines of the small font, and the LEDs the disc has there: the middle line the widest, like the disc. */
    val THREE_ROWS = intArrayOf(4, 10, 16)
    private val THREE_W = intArrayOf(19, 25, 19)

    /** Three lines of the small font split at good hyphenation points, a word with no space only; null when there are none. */
    fun threeLines(s: String): List<String>? {
        if (' ' in s) return null
        val br = breaks(s).filter { breakPen(s, it)!! <= 1 }
        var best: List<String>? = null
        var bestScore = Double.MAX_VALUE
        for (i in br.indices) for (j in i + 1 until br.size) {
            val parts = listOf(s.substring(0, br[i]), s.substring(br[i], br[j]), s.substring(br[j]))
            if (parts.any { it.replace("-", "").length < 2 }) continue
            val w = parts.map { Small.width(it) }
            if (w.indices.any { w[it] > THREE_W[it] }) continue
            val sc = (w.max() - w.min()) + (breakPen(s, br[i])!! + breakPen(s, br[j])!!) * 10 + max(0, w[0] - w[1]) + max(0, w[2] - w[1])
            if (sc < bestScore) { bestScore = sc; best = parts }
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
        // three small lines before a marquee: the whole word at once beats it going past in pieces
        if (mode == LongWords.MIX) threeLines(text)?.let { return listOf(WordFrame(it, null, 1.0, small = true)) }
        if (mode == LongWords.MIX || mode == LongWords.MARQUEE) return listOf(WordFrame(emptyList(), text, 1.0))
        val parts = chunk(text, 25)
        val len = { p: String -> p.removeSuffix("-").length }
        val tot = parts.sumOf(len).toDouble()
        return parts.map { WordFrame(listOf(it), null, len(it) / tot) }
    }

    fun tokens(s: String) = low(s).replace(Regex("[^a-zа-яіїєґў\\- ]"), "").split(Regex("\\s+")).map { it.trim('-') }.filter { it.isNotEmpty() }

    private fun isWaveTok(t: String, line: List<String>): Boolean {
        val parts = t.split('-').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return false
        if (parts.all { it in WAVE_STRONG || Regex("^(.)\\1{2,}$").matches(it) }) return true
        if (parts.all { it in WAVE_WEAK || it in WAVE_STRONG }) return parts.size > 1 || line.count { it == t } > 1
        return false
    }

    private class Found(val pic: Pic?, val trick: Trick?)

    /** What the rules say of a word, kept: they are some hundreds of expressions, and a song says the same words over and over. */
    private val seen = java.util.concurrent.ConcurrentHashMap<String, Found>()

    private fun found(t: String, own: Boolean): Found {
        if (seen.size > 4000) seen.clear()
        return seen.getOrPut((if (own) "+" else "-") + t) {
            fun of(rules: List<AccentRule>) = rules.firstOrNull { it.yes.containsMatchIn(t) && !(it.no?.containsMatchIn(t) ?: false) }?.pic
            Found(
                (if (own) of(OWN_FIRST_RULES) else null) ?: of(ACCENT_RULES) ?: (if (own) of(OWN_ACCENT_RULES) else null),
                TRICK_RULES.firstOrNull { it.yes.containsMatchIn(t) && !(it.no?.containsMatchIn(t) ?: false) }?.trick,
            )
        }
    }

    /** The picture and the trick of [raw] (null if none) and whether its letters bounce; [lineText] tells repeated "на на". */
    fun accentOf(raw: String, lineText: String? = null, own: Boolean = true): Accent {
        val line = tokens(lineText ?: raw)
        var pic: Pic? = null
        var trick: Trick? = null
        var wave = false
        for (t in tokens(raw)) {
            val f = found(t, own)
            if (pic == null) pic = f.pic
            if (trick == null) trick = f.trick
            if (isWaveTok(t, line) || DANCE_RULE.containsMatchIn(t)) wave = true
        }
        return Accent(pic, wave, trick)
    }

    private val DIGITS = Regex("^[0-9]{1,2}$")

    /** The number a counting word stands for ("три", "three", "3"); null for anything else. [shown] is the cleaned text. */
    fun numberOf(raw: String, shown: String): Int? {
        if (DIGITS.matches(shown)) return shown.toInt()
        val tk = tokens(raw)
        return if (tk.size == 1) NUMBER_WORDS[tk[0]] else null
    }
}

/** One picture of a word on the matrix: one, two or three lines (in the [small] font when the big one does not fit), or a marquee; [f] is its share of the word's time. */
internal class WordFrame(val lines: List<String>, val marquee: String?, val f: Double, val small: Boolean = false)
