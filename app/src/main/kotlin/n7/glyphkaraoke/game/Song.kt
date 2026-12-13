package n7.glyphkaraoke.game

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** A lyric line as it comes from LRCLIB: start, optional end, text, and word starts when the record has word sync. */
class LyricLine(val s: Long, val e: Long?, val text: String, val words: List<Pair<String, Long>>? = null)

/** A song's lyrics: [end] is the song length in ms. */
class SongSource(val title: String, val artist: String, val end: Long, val lines: List<LyricLine>)

/** What the song is drawn with. [wordSync] uses LRCLIB's word times when there are any, else words are spread by syllables. */
data class SongOptions(
    val mode: LongWords = LongWords.MIX,
    val wordSync: Boolean = true,
    val fx: Boolean = true,
    val noTitle: Boolean = false,
    val noInterlude: Boolean = false,
    /** Bought Supporter: three more interludes after the other n7 apps join the rotation. */
    val supporter: Boolean = false,
    /** The scenes that dance on the beat join the rotation (the app; the prototype has none). */
    val scenes: Boolean = false,
)

/**
 * The beat at the moment drawn: [count] beats so far with the fraction (the whole part goes up by one on every beat heard),
 * one about every [periodMs]; [level] how loud the music is, 0..1.
 */
data class BeatNow(val count: Double, val periodMs: Double, val level: Double = 1.0) {
    /** 0 on the beat, rising to 1 just before the next. */
    val phase: Double get() = count - floor(count)

    /**
     * How far ahead the pause animations run: a lurch forward on the beat, slowing to the next, 0 again on it; added to
     * the animation's own time it never goes back ([lurchMs] + time grows at 3 (1 - phase)² of the speed).
     */
    fun lurchMs(): Double {
        val e = 1 - phase
        return periodMs * (1 - e * e * e - phase)
    }

    /** Brightness of the pause animations: full on the beat, a quarter lower just before the next; dimmer when quiet. */
    fun pulse(): Double = (0.75 + 0.25 * exp(-phase * 4)) * (0.6 + 0.4 * level.coerceIn(0.0, 1.0))
}

/** An even beat in song time (the atlas and tests): a beat every [periodMs], one of them at [anchorMs]. */
data class BeatGrid(val periodMs: Double, val anchorMs: Double) {
    /** Beats since the anchor, with the fraction. */
    fun count(t: Double) = (t - anchorMs) / periodMs

    fun at(t: Double, level: Double = 1.0) = BeatNow(count(t), periodMs, level)
}

/** How the words of a line come in. */
enum class Entry { CUT, UP, DROP, DISSOLVE, TYPE }

/** One thing on the matrix from [s] to [e]: a word, or quick words glued together. */
internal class Item(
    val raw: String,
    val text: String,
    val q: Boolean,
    val ex: Boolean,
    val adlib: Boolean,
    var s: Long,
    var e: Long,
    val pic: Pic?,
    val wave: Boolean,
    val line: Int,
    val chorus: Boolean,
) {
    var first = false
    var last = false
    var frames: List<WordFrame> = emptyList()
    var held = false
    var style = Entry.CUT
    var inv = false
    var rhyme = false
}

internal enum class FxType { PICT, BURST, TITLE, INTER, COUNT, REST }

/** REST: [after] is the word that stays through the pause; [lone] when there is none just before it (a note waits instead). */
internal class Fx(val type: FxType, val s: Long, val e: Long, val pic: Pic? = null, val inter: Inter? = null, val long: Boolean = false, val lone: Boolean = false, val after: Item? = null)

/** A song ready to draw: every word with its time and look, and the effects in the pauses. Build once per track. */
class Song internal constructor(
    val title: String,
    val artist: String,
    val end: Long,
    internal val opt: SongOptions,
    internal val lineItems: List<List<Item>>,
    internal val items: List<Item>,
) {
    internal var fx: List<Fx> = emptyList()

    companion object {
        /** Shortest time a word stays alone on the matrix: quicker words are glued to the next one or take its time. */
        const val MIN_SHOW = 240L
        /** About this often something happens when the words leave no pause. */
        const val PAUSE_MIN = 3000L
        /** The longest one animation runs. */
        const val PAUSE_MAX = 12000L
        /** One thing hands over to the next with this overlap: the old one fades out while the new one fades in. */
        const val XF = 200L
        /** How long the word just sung takes to crumble away. */
        const val GLOW = 450L

        fun build(src: SongSource, opt: SongOptions): Song = SongBuilder(src, opt).build()
    }
}

private class Word(val raw: String, val s: Long) {
    var e = 0L
    var adlib = false
}

private class SongBuilder(private val src: SongSource, private val opt: SongOptions) {

    private fun lineKey(text: String) = Words.low(text).replace(Regex("[^a-zа-я ]"), "").replace(Regex("\\s+"), " ").trim()

    /** Marquee: 450 ms plus 22 ms for every LED that scrolls past; pieces 260 ms each; two lines 420 ms; the small font 250 / 520 ms. */
    private fun readTime(it: Item): Long {
        val f = it.frames
        if (f.size > 1) return f.size * 260L
        f[0].marquee?.let { return 450L + (Font.width(it) - 25) * 22L }
        if (f[0].small) return if (f[0].lines.size == 2) 520 else 250
        if (f[0].lines.size == 2) return 420
        return 0
    }

    /** No word times: spread the line's words by syllables. */
    private fun estimateWords(l: LyricLine, nextS: Long): Pair<List<Word>, Long> {
        val (times, end) = estimateWordTimes(l, nextS)
        return times.map { Word(it.first, it.second) } to end
    }

    fun build(): Song {
        val lines = src.lines.filter { it.text.isNotBlank() }
        val cnt = HashMap<String, Int>()
        lines.forEach { cnt.merge(lineKey(it.text), 1, Int::plus) }
        val end = src.end
        val lineItems = ArrayList<List<Item>>()
        lines.forEachIndexed { li, l ->
            val nextS = if (li + 1 < lines.size) lines[li + 1].s else end
            val words: List<Word>
            val lineEnd: Long
            if (opt.wordSync && !l.words.isNullOrEmpty()) {
                words = l.words.map { Word(it.first, it.second) }
                lineEnd = l.e ?: 0L
            } else {
                val est = estimateWords(l, nextS)
                words = est.first
                lineEnd = est.second
            }
            // backing vocals in parentheses, "(oh)", "(Hey, hey, hey)": drawn at half brightness
            var paren = false
            for (w in words) {
                val open = '(' in w.raw
                w.adlib = paren || open
                if (open) paren = true
                if (')' in w.raw) paren = false
            }
            words.forEachIndexed { i, w ->
                w.e = if (i + 1 < words.size) words[i + 1].s
                else min(nextS - 20, max(w.s + 150, minOf(nextS - 80, w.s + 2500, max(lineEnd, w.s + 700))))
            }
            val items = ArrayList<Item>()
            var i = 0
            while (i < words.size) {
                var raw = words[i].raw
                val s = words[i].s
                var e = words[i].e
                val adlib = words[i].adlib
                // too quick to read alone ("А я не" in 80 ms): glue to the next word while it still fits one line
                while (e - s < Song.MIN_SHOW && i + 1 < words.size && Font.width(Words.display(raw + " " + words[i + 1].raw).s) <= 25) {
                    raw += " " + words[i + 1].raw
                    e = words[i + 1].e
                    i++
                }
                val d = Words.display(raw)
                if (d.s.isNotEmpty()) {
                    val (pic, wave) = Words.accentOf(raw, l.text)
                    items += Item(raw, d.s, d.q, d.ex, adlib, s, e, pic, wave, li, (cnt[lineKey(l.text)] ?: 0) > 1)
                }
                i++
            }
            if (items.isEmpty()) return@forEachIndexed
            items.first().first = true
            items.last().last = true
            items.forEach { it.frames = Words.layout(it.text, opt.mode) }
            // a word too short to read takes time from the next one ("Я" 50 ms before "взорву")
            for (k in 0 until items.size - 1) {
                val it = items[k]
                val nx = items[k + 1]
                val need = Song.MIN_SHOW - (it.e - it.s)
                if (need > 0 && nx.e - nx.s - need >= 400) { it.e += need; nx.s += need }
            }
            // a word that needs reading time (pieces, two lines, a marquee) takes it from a long-held neighbour: from the next
            // word first, so it still comes in when it is sung; from the word before (coming in early) only when the next word
            // cannot spare it. Early words read on the phone as "the words hurry".
            for (k in items.indices) {
                val it = items[k]
                val need = readTime(it) - (it.e - it.s)
                if (need <= 0) continue
                val pv = items.getOrNull(k - 1)
                val nx = items.getOrNull(k + 1)
                if (nx != null && nx.e - nx.s - need >= 500) { it.e += need; nx.s += need }
                else if (pv != null && pv.e - pv.s - need >= 600) { pv.e -= need; it.s -= need }
            }
            items.forEach { it.held = it.e - it.s >= 1000 }
            lineItems += items
        }
        // every line comes in its own way; a chorus line is drawn inverted; the last word of a line that rhymes with one
        // of the three lines before it (AA, ABAB, ABCABC) gets a sweep
        val styles = Entry.entries
        lineItems.forEachIndexed { k, items ->
            items.forEach { it.style = styles[k % styles.size]; it.inv = it.chorus }
            val last = items.last()
            val r = rhymeKey(last.raw)
            if (r == null || r.first.length < 2) return@forEachIndexed
            for (j in intArrayOf(k - 1, k - 2, k - 3)) {
                if (j < 0) continue
                val o = rhymeKey(lineItems[j].last().raw)
                if (o != null && o.first == r.first && o.second != r.second) { last.rhyme = true; break }
            }
        }
        val song = Song(src.title, src.artist, end, opt, lineItems, lineItems.flatten())
        song.fx = buildFx(song)
        return song
    }

    /** The ending from the last vowel (or the letter before a final vowel) and the word itself. */
    private fun rhymeKey(raw: String): Pair<String, String>? {
        val w = Words.low(raw.split(Regex("\\s+")).last()).replace(Regex("[^a-zа-я]"), "")
        val lv = w.indexOfLast { it in "аеиоуыэюяaeiouy" }
        if (lv < 0) return null
        val st = if (lv == w.length - 1) lv - 1 else lv
        return if (st < 0) null else w.substring(st) to w
    }

    private class Gap(val a: Long, val b: Long, val after: Item?, val before: Item?, val intro: Boolean)

    private fun buildFx(song: Song): List<Fx> {
        // The matrix is never dark while a song plays: every gap between lines gets something.
        val fx = ArrayList<Fx>()
        val gaps = ArrayList<Gap>()
        var prevEnd = 0L
        var prevLast: Item? = null
        song.lineItems.forEachIndexed { k, li ->
            gaps += Gap(prevEnd, li.first().s, prevLast, li.first(), k == 0)
            prevEnd = li.last().e
            prevLast = li.last()
        }
        gaps += Gap(prevEnd, song.end, prevLast, null, song.lineItems.isEmpty())
        // words only: the last word stays between lines
        if (!opt.fx) {
            for (g in gaps) if (g.b > g.a) fx += Fx(FxType.REST, g.a, g.b, lone = g.after == null, after = g.after)
            return fx
        }
        // a song has few wordless pauses: each song starts the rotation at its own place (from its title), so songs differ
        var rot = song.title.sumOf { it.code }
        val pool = Inter.pool(opt.scenes, opt.supporter)
        val pick = { pool[(rot++) % pool.size] }
        for (g in gaps) {
            var a = g.a
            val b = g.b
            val l = g.after
            // a picture or a flash: on to the next words when no animation would follow it, else fading out over the animation
            fun shot(type: FxType, pic: Pic?, max: Long) {
                var d = min(b - a, max)
                if (opt.noInterlude || b - a - d < Song.PAUSE_MIN) d = b - a
                fx += Fx(type, a, a + d, pic = pic)
                a = if (a + d < b) a + d - 150 else b
            }
            if (l?.pic != null && b - a >= 600) shot(FxType.PICT, l.pic, 1700L)
            else if (l != null && l.chorus && b - a >= 600) shot(FxType.BURST, null, 700L)
            // the title runs off to the left while what follows fades in under its tail
            if (g.intro && song.title.isNotEmpty() && !opt.noTitle) {
                val td = titleDur(song)
                if (b - a >= td + 800) { fx += Fx(FxType.TITLE, a, a + td); a += td - 300 }
            }
            // an animation only where nobody sings (intro, solo, outro): one for the whole pause, never over the words
            val len = b - a
            val cd = if (g.before != null && len >= 4000 && !opt.noInterlude) 1500L else 0L
            if (len >= Song.PAUSE_MIN && !opt.noInterlude) {
                // a long pause (or a song without words) changes the animation every 12 s at most; each one fades into the
                // next, the last into the countdown or the next words
                val e = b - cd
                val n = maxOf(1L, (e - a + Song.PAUSE_MAX - 1) / Song.PAUSE_MAX)
                for (k in 0 until n) fx += Fx(FxType.INTER, a + (e - a) * k / n, a + (e - a) * (k + 1) / n + Song.XF, inter = pick(), long = true)
            } else if (len > 0) fx += Fx(FxType.REST, a, b, lone = a != g.a || l == null, after = l)
            if (cd > 0) fx += Fx(FxType.COUNT, b - cd, b)
        }
        return fx.sortedBy { it.s }
    }
}

/**
 * Word times for a line that has none, spread by syllables up to [nextS] (the next line); also the end of the last word.
 * The widget's text uses the same times, so its sung part keeps pace with the matrix.
 */
internal fun estimateWordTimes(l: LyricLine, nextS: Long): Pair<List<Pair<String, Long>>, Long> {
    val toks = l.text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val wts = toks.map { Words.syllables(it) + 0.6 }
    val sum = wts.sum()
    val total = min((nextS - l.s - 150).toDouble(), max(1200.0, toks.sumOf { Words.syllables(it) } * 230.0 + 300))
    var s = l.s.toDouble()
    val out = ArrayList<Pair<String, Long>>()
    toks.forEachIndexed { i, t -> out += t to rnd(s).toLong(); s += total * wts[i] / sum }
    return out to rnd(s).toLong()
}

internal fun titleText(song: Song) = Words.display("${song.artist} - ${song.title}").s

internal fun titleDur(song: Song): Long = rnd((Font.width(titleText(song)) + 25) / 16.0 * 1000).toLong()

/** Draws the song at [t] ms: 625 values 0..1. Pure: the same song and time always give the same frame. */
fun Song.frameAt(t: Double, beat: BeatNow? = null): FloatArray {
    val text = Buf()
    val dec = Buf()
    val moving = Buf()
    val it = items.firstOrNull { t >= it.s && t < it.e }
    val inv = if (it != null) drawItem(this, it, t, text, dec) else false
    if (it == null) {
        // before a picture or an animation the word just sung crumbles away under it (a short pause holds the word: REST)
        var p: Item? = null
        for (i in items) { if (i.e <= t) p = i else break }
        val held = fx.any { it.type == FxType.REST && !it.lone && t >= it.s && t < it.e }
        if (p != null && !held && t - p.e < Song.GLOW) glow(this, p, (t - p.e) / Song.GLOW, dec, 1.0)
    }
    for (f in fx) {
        if (t < f.s || t >= f.e) continue
        val tau = t - f.s
        val d = (f.e - f.s).toDouble()
        when (f.type) {
            FxType.PICT -> pict(f.pic!!, dec, tau, d)
            FxType.BURST -> inter(Inter.RIPPLE, dec, tau * 1.6, d * 1.6)
            FxType.INTER -> {
                val k = f.inter!!
                val bc = beat?.count ?: (t / 500)
                // on the beat: scenes dance to the beat count, the rest lurch forward on every beat; without one they run as drawn
                if (beat == null || k in Inter.SCENES) inter(k, moving, tau, d, bc)
                else inter(k, moving, min(d, tau + beat.lurchMs()), d, bc)
            }
            FxType.COUNT -> {
                val lit = 3 - floor(3 * tau / d).toInt()
                for (k in 0 until lit) dec.sprite(SQUARE3, 5 + k * 6, 11, 0.8 * clamp(tau / Song.XF, 0.0, 1.0))
            }
            FxType.REST -> rest(this, f, tau, d, dec)
            FxType.TITLE -> Font.draw(text, titleText(this), 25 - floor(tau * 16 / 1000).toInt(), 9, 1.0)
        }
    }
    val pulse = beat?.pulse()?.toFloat() ?: 1f
    for (i in dec.a.indices) { val v = moving.a[i] * pulse; if (v > dec.a[i]) dec.a[i] = v }
    val out = FloatArray(Grid.N * Grid.N)
    val tx = text.a
    if (inv) {
        // chorus: the whole disc lit, the letters dark; the first word of the line lands with a brighter flash
        val field = if (it!!.first && t - it.s < 120) 0.6f else 0.32f
        for (i in out.indices) out[i] = if (Grid.VIS[i]) (if (tx[i] > 0) 0f else field) else 0f
        return out
    }
    // keep decorations off the letters: 1 LED of black around every lit letter cell
    for (i in out.indices) {
        if (!Grid.VIS[i]) continue
        val x = i % Grid.N
        val y = i / Grid.N
        var near = false
        loop@ for (dy in -1..1) for (dx in -1..1) {
            val xx = x + dx
            val yy = y + dy
            if (xx in 0 until Grid.N && yy in 0 until Grid.N && tx[yy * Grid.N + xx] > 0) { near = true; break@loop }
        }
        out[i] = max(tx[i], if (near) 0f else dec.a[i])
    }
    return out
}

private val SQUARE3 = listOf("###", "###", "###")

/**
 * A short pause between lines (under 3 s): the last word stays, dimming to half, and crumbles away just before the next
 * words (owner, 13.12.2026: the breathing dots looked like a needless extra). With no word just before it ([Fx.lone]: the
 * start of a song, after the title) a music note waits instead.
 */
private fun rest(song: Song, f: Fx, tau: Double, d: Double, dec: Buf) {
    val p = f.after
    if (f.lone || p == null) { if (d >= 300) pict(Pic.NOTE, dec, tau, d); return }
    val x = min(Song.GLOW.toDouble(), d / 2)
    glow(song, p, clamp((tau - (d - x)) / x, 0.0, 1.0), dec, 1 - 0.5 * clamp(tau / 1500, 0.0, 1.0))
}

/** The word [p], as it last looked, at brightness [dim], crumbling away dot by dot ([q] 0..1) into whatever comes next. */
private fun glow(song: Song, p: Item, q: Double, dec: Buf, dim: Double) {
    val tmp = Buf()
    if (drawItem(song, p, p.e - 1.0, tmp, Buf())) for (i in tmp.a.indices) tmp.a[i] = if (Grid.VIS[i] && !(tmp.a[i] > 0)) 0.32f else 0f
    for (i in tmp.a.indices) {
        if (tmp.a[i] > 0 && hash(i * 7.0 + p.s) >= q * 0.9) dec.a[i] = max(dec.a[i], (tmp.a[i] * dim * (1 - q * 0.6)).toFloat())
    }
}
private val SHAKE = intArrayOf(1, -1, 1, -1, 1, -1, 0)
private const val ENTRY_MS = 150.0

/** Draws the word [it] at [t] into [text] (letters) and [dec] (decorations); true when it is drawn inverted. */
private fun drawItem(song: Song, it: Item, t: Double, text: Buf, dec: Buf): Boolean {
    val fx = song.opt.fx
    val tau = t - it.s
    val dd = (it.e - it.s).toDouble()
    // which frame of a long word
    var acc = 0.0
    var fr = it.frames[0]
    var ft = tau
    var fD = dd
    for (f in it.frames) {
        val d = f.f * dd
        if (tau < acc + d) { fr = f; ft = tau - acc; fD = d; break }
        acc += d
    }
    val inv = fx && it.inv
    // how the word comes in: its line's style for 150 ms; quick words and the chorus just cut in
    val styled = fx && !inv && dd >= 350 && it.style != Entry.CUT
    val style = if (styled && tau < ENTRY_MS) it.style else Entry.CUT
    val k = tau / ENTRY_MS
    var dx = 0
    var oy = 0
    var nMax = Int.MAX_VALUE
    val all = fr.marquee ?: fr.lines.joinToString("")
    if (style == Entry.UP) oy = rnd(5 * (1 - k))
    if (style == Entry.DROP) oy = -rnd(5 * (1 - k))
    if (style == Entry.TYPE) nMax = max(1, ceil(k * Font.count(all)).toInt())
    if (fx && it.ex && tau < 350) dx = SHAKE.getOrElse(floor(tau / 50).toInt()) { 0 }
    if (fx && it.pic == Pic.BOOM && tau < dd - 450) dx = rnd((hash(floor(t / 60)) - 0.5) * 2)
    val one = fr.marquee == null && fr.lines.size == 1
    val sm = fr.small // the small font: rows 10..14 alone, 7..11 and 13..17 on two lines
    val face = if (sm) Small else Font
    val bounce = fx && (it.wave || it.pic == Pic.SMILE)
    val vib = fx && it.held && one && tau > 300
    val v = (if (!styled && tau < 60 && !inv) 0.55 else 1.0) * (if (it.adlib) 0.45 else 1.0)
    fun dyFor(s: String): (Int) -> Int {
        val n = Font.count(s)
        return { i -> (if (bounce) rnd(1.5 * kotlin.math.sin(t / 110 - i * 0.9)) else 0) + (if (vib && i == n - 1) rnd(kotlin.math.sin(t / 55)) else 0) }
    }
    val tmp = Buf()
    val marquee = fr.marquee
    if (marquee != null) {
        val w = Font.width(marquee)
        val p = clamp((ft / fD - 0.15) / 0.7, 0.0, 1.0)
        Font.draw(tmp, marquee, rnd((25 - w) * p) + dx, 9 + oy, v, dyFor(marquee), nMax)
    } else if (one) {
        val w = face.width(fr.lines[0])
        face.draw(tmp, fr.lines[0], floor((25 - w) / 2.0).toInt() + dx, (if (sm) 10 else 9) + oy, v, dyFor(fr.lines[0]), nMax)
    } else {
        val n0 = Font.count(fr.lines[0])
        fr.lines.forEachIndexed { j, s ->
            face.draw(tmp, s, floor((25 - face.width(s)) / 2.0).toInt() + dx, (if (j > 0) 13 else if (sm) 7 else 5) + oy, v, dyFor(s), if (j > 0) max(0, nMax - n0) else min(nMax, n0))
        }
    }
    val ta = tmp.a
    if (style == Entry.DISSOLVE) for (i in ta.indices) if (hash(i * 7.0 + it.s) > k) ta[i] = 0f
    // explosion: the word flies apart in its last 450 ms
    if (fx && !inv && it.pic == Pic.BOOM && dd > 600 && tau > dd - 450) {
        val q = (tau - (dd - 450)) / 450
        for (i in ta.indices) if (ta[i] > 0) {
            val x = i % Grid.N
            val y = i / Grid.N
            text.put(
                rnd(x + (x - 12) * q * 1.4 + (hash(i) - 0.5) * q * 4),
                rnd(y + (y - 12) * q * 1.4 + (hash(i + 99) - 0.5) * q * 4),
                ta[i] * (1 - q * 0.7),
            )
        }
    } else for (i in ta.indices) text.a[i] = max(text.a[i], ta[i])
    if (!fx) return false
    // two lines leave no room above and below: no decorations there, the full picture still comes in the pause
    if (it.pic != null && !inv && (marquee != null || one)) deco(it.pic, dec, tau)
    if (it.pic == Pic.BLOOD && one && !inv) {
        val bot = if (sm) 14 else 15
        val cols = (0 until Grid.N).filter { x -> ta[bot * Grid.N + x] > 0 }
        if (cols.isNotEmpty()) listOf(cols[cols.size / 3], cols[cols.size * 2 / 3]).forEachIndexed { j, x ->
            val l = floor(min(7.0, (tau / dd) * (9 - j * 3))).toInt()
            for (q in 0 until l) text.put(x, bot + 1 + q, if (q == l - 1) 0.9 else 0.6)
        }
    }
    if (it.q && one && !inv) Font.draw(dec, "?", 10, 17 + max(0, rnd(7 * (1 - tau / 250))), 0.7)
    if (it.rhyme) {
        val tt = tau - ENTRY_MS // after the word has landed, so the sweep never touches a moving word
        if (one && !inv && tt >= 0 && tt < 450) {
            val w = face.width(fr.lines[0])
            val x0 = floor((25 - w) / 2.0).toInt() + dx
            val l = rnd(w * clamp(tt / 250, 0.0, 1.0))
            val fade = if (tt < 250) 1.0 else 1 - (tt - 250) / 200
            for (x in x0 until x0 + l) dec.put(x, if (sm) 8 else 7, 0.85 * fade)
        }
    }
    if (it.held && it.pic == null && !inv) {
        val l = rnd(11 * clamp(tau / dd, 0.0, 1.0))
        val y = if (one) 17 else if (sm) 20 else 21
        for (x in 12 - l..12 + l) dec.put(x, y, 0.55)
    }
    if (it.chorus && !inv && it.first && tau < 350) Grid.RIM.forEach { dec.put(it.x, it.y, 0.9 * (1 - tau / 350)) }
    return inv
}
