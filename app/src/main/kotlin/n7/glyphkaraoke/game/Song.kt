package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ln
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** A lyric line as it comes from LRCLIB: start, optional end, text, and word starts when the record has word sync. */
class LyricLine(val s: Long, val e: Long?, val text: String, val words: List<Pair<String, Long>>? = null)

/** A song's lyrics: [end] is the song length in ms. [cover]: the album cover from the player, shown at the start. */
class SongSource(val title: String, val artist: String, val end: Long, val lines: List<LyricLine>, val cover: Cover? = null)

/** What the song is drawn with. [wordSync] uses LRCLIB's word times when there are any, else words are spread by syllables. */
data class SongOptions(
    val mode: LongWords = LongWords.MIX,
    val wordSync: Boolean = true,
    val fx: Boolean = true,
    val noTitle: Boolean = false,
    val noInterlude: Boolean = false,
    /** The album cover opens the song (a setting: the owner, 16.12.2026). */
    val cover: Boolean = true,
    /** The app's own pause animations ([Inter.OWN]) join the prototype's rotation (the app; the prototype has none). */
    val scenes: Boolean = false,
    /** The beat heard in the song: lines without word times are sung on it (a syllable a step of the beat). Null: by syllables. */
    val grid: BeatGrid? = null,
    /** The words of the app's own pictures ([OWN_ACCENT_RULES]); false: only the prototype's dictionary (the parity tests). */
    val ownWords: Boolean = true,
    /** Which looks of each picture the last songs showed ([LookShelf]): this song goes on from there ([LookDeal]). */
    val shown: Map<Pic, Int> = emptyMap(),
    /** False: a picture's looks simply in turn, the first one first (the atlas shows each look so). */
    val dealLooks: Boolean = true,
    val show: ShowOptions? = null,
)

/**
 * The beat at the moment drawn: [count] beats so far with the fraction (the whole part goes up by one on every beat heard),
 * one about every [periodMs]; [level] how loud the music is, 0..1.
 */
data class BeatNow(val count: Double, val periodMs: Double, val level: Double = 1.0) {
    /** 0 on the beat, rising to 1 just before the next. */
    val phase: Double get() = count - floor(count)

    /** Brightness of the pause animations: dimmer when the music is quiet. */
    fun brightness(): Double = 0.6 + 0.4 * level.coerceIn(0.0, 1.0)
}

/** An even beat in song time (the atlas and tests): a beat every [periodMs], one of them at [anchorMs]. */
data class BeatGrid(val periodMs: Double, val anchorMs: Double) {
    /** Beats since the anchor, with the fraction. */
    fun count(t: Double) = (t - anchorMs) / periodMs

    fun at(t: Double, level: Double = 1.0) = BeatNow(count(t), periodMs, level)
}

/** How the words of a line come in. */
enum class Entry { CUT, UP, DROP, DISSOLVE, TYPE, WIPE, CASCADE, CURTAIN }

/** One thing on the matrix from [s] to [e]: a word, or quick words glued together. */
internal class Item(
    val raw: String,
    val text: String,
    val q: Boolean,
    val ex: Boolean,
    val adlib: Boolean,
    var s: Long,
    var e: Long,
    var pic: Pic?,
    val wave: Boolean,
    val trick: Trick?,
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

    /** Counting ("раз, два, три"): the number drawn as a big digit; -1 for an ordinary word. */
    var num = -1

    /** The same word several times in a row: this one is number [rep] (from 0) of [reps]; [reps] is 0 when it stands alone. */
    var rep = 0
    var reps = 0

    /** The word ends with "...": it fades while dots come up under it. */
    var dots = false

    /** Written in capitals inside an ordinary line: shouted. */
    var caps = false

    /** "п-п-прощай": how many times the first letter stutters before the word comes. */
    var stut = 0

    /** A letter held in the text ("ДАААА"): the glyphs from first until second ride a wave. */
    var run: Pair<Int, Int>? = null

    /** A patter line (five to nine quick words): this is word [seq] of [seqN]; [seqN] is 0 in any other line. */
    var seq = 0
    var seqN = 0

    /** Which look of its picture ([PIC_LOOKS]): the song shows them in turn. */
    var pv = 0
    var pair: PairScene? = null
    var conclusion = false
    var bonus = false
}

internal enum class FxType { PICT, BURST, TITLE, INTER, COUNT, REST, COVER }

/** REST: [after] is the word that stays through the pause; [lone] when there is none just before it (a note waits instead). */
internal class Fx(val type: FxType, val s: Long, val e: Long, val pic: Pic? = null, val inter: Inter? = null, val long: Boolean = false, val lone: Boolean = false, val after: Item? = null,
    /** COUNT: which countdown ([Song.COUNTS]). */
    val count: Int = 0,
    /** PICT: which look of the picture ([PIC_LOOKS]); INTER: which look of the animation ([INTER_LOOKS]). */
    val pv: Int = 0,
    /** BURST: the next words come straight after it. */
    val toWords: Boolean = false,
    /** PICT: how the picture is shown ([MannerDeal]). */
    val manner: Manner = Manner.PLAIN,
    val cue: ShowCue? = null)

/** A song ready to draw: every word with its time and look, and the effects in the pauses. Build once per track. */
class Song internal constructor(
    val title: String,
    val artist: String,
    val end: Long,
    internal val opt: SongOptions,
    internal val lineItems: List<List<Item>>,
    internal val items: List<Item>,
    /** The album cover, shown at the start of the song when the words leave room ([FxType.COVER]). */
    internal val cover: Cover? = null,
) {
    internal var fx: List<Fx> = emptyList()

    /** Which looks of each picture have been shown once this song is over ([LookShelf]). */
    internal var shownAfter: Map<Pic, Int> = emptyMap()

    /** The beat the groove goes with: the one heard, else twice the song's pace from its first line. */
    internal var pulse = BeatGrid(460.0, 0.0)

    companion object {
        /** Shortest time a word stays alone on the matrix: quicker words are glued to the next one or take its time. */
        const val MIN_SHOW = 240L
        /** About this often something happens when the words leave no pause. */
        const val PAUSE_MIN = 3000L
        /** The longest one animation runs. */
        const val PAUSE_MAX = 8000L
        /** The end of a chorus line: a quick flash, a different one each time. */
        internal val BURSTS = listOf(Inter.RIPPLE, Inter.FIREWORKS, Inter.WARP, Inter.KALEIDO, Inter.SPIRAL, Inter.TUNNEL)
        /** The countdowns to the words, in turn: three squares go out, 3-2-1, the rim runs out. */
        internal val COUNTS = listOf("squares", "digits", "ring")
        /** One thing hands over to the next with this overlap: the old one fades out while the new one fades in. */
        const val XF = 200L
        /** How long an animation takes to leave its own way ([EXIT]); the next one comes in over it. */
        const val LEAVE = 500L
        /** How long the word just sung takes to crumble away. */
        const val GLOW = 450L
        /** The end of the song: the picture closes like an iris in its last 1.2 s. */
        const val FINALE = 1200.0

        fun build(src: SongSource, opt: SongOptions): Song = SongBuilder(src, opt).build()
    }
}

private class Word(val raw: String, val s: Long) {
    var e = 0L
    var adlib = false
}

private class SongBuilder(private val src: SongSource, private val opt: SongOptions) {

    private val RUN = Regex("([A-ZА-ЯІЇЄҐЎ])\\1{2,}")

    private fun lineKey(text: String) = Words.low(text).replace(Regex("[^a-zа-яіїєґў ]"), "").replace(Regex("\\s+"), " ").trim()

    /** Marquee: 450 ms plus 22 ms for every LED that scrolls past; pieces 260 ms each; two lines 420 ms; the small font 250 / 520 / 650 ms. */
    private fun readTime(it: Item): Long {
        val f = it.frames
        if (f.size > 1) return f.size * 260L
        f[0].marquee?.let { return 450L + (Font.width(it) - 25) * 22L }
        if (f[0].small) return when (f[0].lines.size) { 3 -> 650; 2 -> 520; else -> 250 }
        if (f[0].lines.size == 2) return 420
        return 0
    }

    /** No word times: spread the line's words by syllables, or on the beat when one is heard. */
    private fun estimateWords(l: LyricLine, nextS: Long, pace: Double): Pair<List<Word>, Long> {
        val (times, end) = estimateWordTimes(l, nextS, opt.grid, pace)
        return times.map { Word(it.first, it.second) } to end
    }

    /** [raw] shows as one still picture: one line or two, no pieces, no marquee. */
    private fun onePicture(raw: String): Boolean {
        val f = Words.layout(Words.display(raw).s, opt.mode)
        return f.size == 1 && f[0].marquee == null
    }

    fun build(): Song {
        // other alphabets are folded once, here: everything below sees only letters the font has
        val lines = src.lines.filter { it.text.isNotEmpty() }
            .map { l -> LyricLine(l.s, l.e, Fold.fold(l.text), l.words?.map { (w, t) -> Fold.fold(w) to t }) }
            .filter { it.text.isNotBlank() }
        val cnt = HashMap<String, Int>()
        lines.forEach { cnt.merge(lineKey(it.text), 1, Int::plus) }
        val end = src.end
        val lineItems = ArrayList<List<Item>>()
        val pace = songPace(lines, end)
        lines.forEachIndexed { li, l ->
            val nextS = if (li + 1 < lines.size) lines[li + 1].s else end
            val words: List<Word>
            val lineEnd: Long
            if (opt.wordSync && !l.words.isNullOrEmpty()) {
                words = l.words.map { Word(it.first, it.second) }
                lineEnd = l.e ?: 0L
            } else {
                val est = estimateWords(l, nextS, pace)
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
            val lineCaps = l.text == l.text.uppercase()
            var i = 0
            while (i < words.size) {
                var raw = words[i].raw
                val s = words[i].s
                var e = words[i].e
                val adlib = words[i].adlib
                // too quick to read alone ("А я не" in 80 ms): glue to the next word while they still fit one picture, small or
                // on two lines if need be (a quick rock line left words on for 100 ms, two or three frames)
                while (e - s < Song.MIN_SHOW && i + 1 < words.size && onePicture(raw + " " + words[i + 1].raw)) {
                    raw += " " + words[i + 1].raw
                    e = words[i + 1].e
                    i++
                }
                // "п-п-прощай": the stutter is played by the first letter, the word itself is drawn whole
                val st = Words.unstutter(raw)
                raw = st.first
                val d = Words.display(raw)
                if (d.s.isNotEmpty()) {
                    val a = Words.accentOf(raw, l.text, opt.ownWords)
                    val pic = if (opt.show != null && opt.ownWords) ShowWords.picture(raw, a.pic, opt.show.aliases) else a.pic
                    items += Item(raw, d.s, d.q, d.ex, adlib, s, e, pic, a.wave, a.trick, li, (cnt[lineKey(l.text)] ?: 0) > 1).also { item ->
                        item.dots = d.dots
                        item.stut = st.second
                        item.caps = !lineCaps && raw.split(' ').all(Words::isCaps)
                        // "ДАААА": the held letter rides a wave
                        item.run = if (' ' in d.s) null else RUN.find(d.s)?.let { m -> m.range.first to m.range.last + 1 }
                    }
                }
                i++
            }
            if (items.isEmpty()) return@forEachIndexed
            items.first().first = true
            items.last().last = true
            // a mirror word needs the room under it for its reflection: a marquee, never two lines
            items.forEach { it.frames = Words.layout(it.text, if (it.trick == Trick.MIRROR && opt.mode == LongWords.MIX) LongWords.MARQUEE else opt.mode) }
            // a word too short to read takes time from the next one ("Я" 50 ms before "взорву") while that one stays readable
            // too; in a run of quick words each one hands the delay on to the next
            for (k in 0 until items.size - 1) {
                val it = items[k]
                val nx = items[k + 1]
                val need = Song.MIN_SHOW - (it.e - it.s)
                if (need > 0 && nx.e - nx.s - need >= Song.MIN_SHOW) { it.e += need; nx.s += need }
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
            // a patter line (five to nine quick words): a row of dots under the words counts them off
            if (items.size in 5..9 && (items.last().s - items.first().s).toDouble() / (items.size - 1) <= 330) {
                items.forEachIndexed { k, it -> it.seq = k; it.seqN = items.size }
            }
            lineItems += items
        }
        // every line comes in its own way; the first line of a chorus is drawn inverted; the last word of a line that rhymes
        // with one of the three lines before it (AA, ABAB, ABCABC) gets a sweep
        val styles = Entry.entries
        lineItems.forEachIndexed { k, items ->
            // the chorus lights up the whole disc once, on its first line; the lines after it keep their pictures and tricks
            val opens = items[0].chorus && !(k > 0 && lineItems[k - 1][0].chorus)
            items.forEach { it.style = styles[k % styles.size]; it.inv = opens }
            val last = items.last()
            val r = rhymeKey(last.raw)
            if (r == null || r.first.length < 2) return@forEachIndexed
            for (j in intArrayOf(k - 1, k - 2, k - 3)) {
                if (j < 0) continue
                val o = rhymeKey(lineItems[j].last().raw)
                if (o != null && o.first == r.first && o.second != r.second) { last.rhyme = true; break }
            }
        }
        // counting: a number word whose neighbour number (same line or the next one) differs by one becomes a big digit
        val nums = ArrayList<Triple<Item, Int, Int>>()
        lineItems.forEachIndexed { k, items -> for (it in items) Words.numberOf(it.raw, it.text)?.let { n -> nums += Triple(it, k, n) } }
        nums.forEachIndexed { i, a ->
            for (o in listOf(nums.getOrNull(i - 1), nums.getOrNull(i + 1))) {
                if (o != null && abs(o.second - a.second) <= 1 && abs(o.third - a.third) == 1) a.first.num = a.third
            }
        }
        for (items in lineItems) {
            // the same word several times in a row ("hey, hey, hey"): each one brighter than the one before
            var i = 0
            while (i < items.size) {
                var j = i
                while (j + 1 < items.size && items[j + 1].text == items[i].text) j++
                if (j > i) for (q in i..j) { items[q].rep = q - i; items[q].reps = j - i + 1 }
                i = j + 1
            }
            // "разбил мне сердце": the heart after a line with a breaking word is a broken one
            val last = items.last()
            if (last.pic == Pic.HEART && items.any { it.trick == Trick.CRACK }) last.pic = Pic.BROKEN
        }
        // a picture's looks: by the line's hint, the chorus or what has not been shown yet; the prototype's in turn
        val shownAfter = if (opt.ownWords && opt.dealLooks) LookDeal.deal(lineItems, opt.shown, end, opt.show != null) else {
            val seen = HashMap<Pic, Int>()
            for (items in lineItems) for (item in items) {
                val p = item.pic ?: continue
                val n = seen[p] ?: 0
                item.pv = n % ((if (opt.ownWords) PIC_LOOKS else PROTOTYPE_LOOKS)[p] ?: 1)
                seen[p] = n + 1
            }
            opt.shown
        }
        val song = Song(src.title, src.artist, end, opt, lineItems, lineItems.flatten(), src.cover)
        song.shownAfter = shownAfter
        song.pulse = opt.grid?.takeIf { it.periodMs > 0 } ?: BeatGrid(clamp(rnd(pace * 2).toDouble(), 340.0, 720.0), lines.firstOrNull()?.s?.toDouble() ?: 0.0)
        song.fx = buildFx(song)
        return song
    }

    /** The ending from the last vowel (or the letter before a final vowel) and the word itself. */
    private fun rhymeKey(raw: String): Pair<String, String>? {
        val w = Words.low(raw.split(Regex("\\s+")).last()).replace(Regex("[^a-zа-яіїєґў]"), "")
        val lv = w.indexOfLast { it in "аеиоуыэюяіїєaeiouy" }
        if (lv < 0) return null
        val st = if (lv == w.length - 1) lv - 1 else lv
        return if (st < 0) null else w.substring(st) to w
    }

    private class Gap(val a: Long, val b: Long, val after: Item?, val line: List<Item>?, val before: Item?, val intro: Boolean)

    private fun buildFx(song: Song): List<Fx> {
        // The matrix is never dark while a song plays: every gap between lines gets something.
        val fx = ArrayList<Fx>()
        val gaps = ArrayList<Gap>()
        var prevEnd = 0L
        var prevLast: Item? = null
        var prevLine: List<Item>? = null
        song.lineItems.forEachIndexed { k, li ->
            gaps += Gap(prevEnd, li.first().s, prevLast, prevLine, li.first(), k == 0)
            prevEnd = li.last().e
            prevLast = li.last()
            prevLine = li
        }
        gaps += Gap(prevEnd, song.end, prevLast, prevLine, null, song.lineItems.isEmpty())
        // words only: the last word stays between lines
        if (!opt.fx) {
            for (g in gaps) if (g.b > g.a) fx += Fx(FxType.REST, g.a, g.b, lone = g.after == null, after = g.after)
            return fx
        }
        // a song has few wordless pauses: each song deals them in its own order and with its own looks (from its title), so
        // songs differ (in one fixed order every song showed the same runs: tennis, globe, radar, code...)
        val rot = song.title.sumOf { it.code }
        val order = song.interludes().sortedBy { hash(rot * 7.0 + it.ordinal * 13) }
        var np = 0
        val looks = HashMap<Inter, Int>()
        fun pick(): Pair<Inter, Int> {
            val k = order[(np++) % order.size]
            val n = looks.merge(k, 1, Int::plus)!! - 1
            return k to (n + rot) % (INTER_LOOKS[k] ?: 1)
        }
        var nb = rot
        var shots = 0 // big pictures so far, for their manners
        var nc = rot
        var lastPic: Pic? = null
        var lastPicAt = -1_000_000_000L
        for (g in gaps) {
            var a = g.a
            val b = g.b
            val l = g.after
            // a picture or a flash: on to the next words when no animation would follow it, else fading out over the animation
            fun shot(type: FxType, pic: Pic?, burst: Inter?, max: Long, pv: Int = 0, manner: Manner = Manner.PLAIN, cue: ShowCue? = null) {
                var d = min(b - a, max)
                if (opt.noInterlude || b - a - d < Song.PAUSE_MIN) d = b - a
                fx += Fx(type, a, a + d, pic = pic, inter = burst, pv = pv, toWords = a + d >= b, manner = manner, cue = cue)
                a = if (a + d < b) a + d - 150 else b
            }
            // the picture of the line: its last word that has one (not the one just shown, unless 10 s went by)
            var selected: Item? = null
            g.line?.let { line ->
                for (i in line.indices.reversed()) {
                    val c = line[i].pic
                    if (c != null && (c != lastPic || a - lastPicAt > 10000)) { selected = line[i]; break }
                }
            }
            val chosen = selected
            val pic = chosen?.pic
            if (pic != null && b - a >= 600) {
                lastPic = pic
                lastPicAt = a
                val cue = if (opt.show != null && opt.ownWords && l != null)
                    ShowCue.create(l, chosen, rot, shots) else null
                val manner = if (opt.ownWords && opt.dealLooks) MannerDeal.deal(song.title, shots++, pic, chosen.pv) else Manner.PLAIN
                shot(FxType.PICT, pic, null, 1700L, chosen.pv, manner, cue)
            }
            else if (l != null && l.chorus && b - a >= 600) shot(FxType.BURST, null, Song.BURSTS[(nb++) % Song.BURSTS.size], 700L)
            // the album cover opens the song when the words leave room; with too little left for anything after it, it stays
            // up to the words
            val cv = song.cover
            if (g.intro && cv != null && opt.cover && opt.fx && b - a >= Cover.MIN_MS) {
                val d = if (b - a - Cover.SHOW_MS < Song.PAUSE_MIN) b - a else Cover.SHOW_MS
                fx += Fx(FxType.COVER, a, a + d, toWords = a + d >= b)
                a = if (a + d < b) a + d - Cover.LEAVE_MS.toLong() else b
            }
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
                // one animation leaves (LEAVE) while the next comes in over it
                for (k in 0 until n) {
                    val (kind, look) = pick()
                    fx += Fx(FxType.INTER, a + (e - a) * k / n, a + (e - a) * (k + 1) / n + (if (k < n - 1 || cd > 0) Song.LEAVE else Song.XF), inter = kind, long = true, pv = look)
                }
            } else if (len > 0) fx += Fx(FxType.REST, a, b, lone = a != g.a || l == null, after = l)
            if (cd > 0) fx += Fx(FxType.COUNT, b - cd, b, count = (nc++) % Song.COUNTS.size)
        }
        return fx.sortedBy { it.s }
    }
}

/**
 * Word times for a line that has none, spread by syllables up to [nextS] (the next line); also the end of the last word.
 * The widget's text uses the same times, so its sung part keeps pace with the matrix.
 */
internal fun estimateWordTimes(l: LyricLine, nextS: Long, grid: BeatGrid? = null, pace: Double = 230.0): Pair<List<Pair<String, Long>>, Long> {
    val toks = l.text.split(Regex("\\s+")).filter { it.isNotEmpty() }
    // on the heard beat: a syllable a step (the subdivision of the beat nearest the song's pace, smaller when the line would
    // not fit), every word after the first on the beat's own grid. A guess either way, but the words change in time with the music.
    if (grid != null && grid.periodMs > 0) {
        val sy = toks.map { Words.syllables(it) }
        val n = sy.sum()
        val room = (nextS - l.s - 150).toDouble()
        val p = grid.periodMs
        var step = p / 4
        for (c in doubleArrayOf(p / 2, p, p * 2)) if (abs(ln(c / pace)) < abs(ln(step / pace))) step = c
        while (step * n > room && step > p / 4 + 1) step /= 2
        if (step * n <= room) {
            val out = ArrayList<Pair<String, Long>>()
            var s = l.s.toDouble()
            var prev = Double.NEGATIVE_INFINITY
            toks.forEachIndexed { i, t ->
                var at = if (i > 0) grid.anchorMs + rnd((s - grid.anchorMs) / step) * step else l.s.toDouble()
                at = min((nextS - 200).toDouble(), max(at, prev + 1))
                out += t to rnd(at).toLong()
                prev = at
                s += step * sy[i]
            }
            return out to rnd(s).toLong()
        }
    }
    val wts = toks.map { Words.syllables(it) + 0.6 }
    val sum = wts.sum()
    val total = min((nextS - l.s - 150).toDouble(), max(1200.0, toks.sumOf { Words.syllables(it) } * 230.0 + 300))
    var s = l.s.toDouble()
    val out = ArrayList<Pair<String, Long>>()
    toks.forEachIndexed { i, t -> out += t to rnd(s).toLong(); s += total * wts[i] / sum }
    return out to rnd(s).toLong()
}

/** The song's own pace: ms a syllable on its tighter lines (a fifth of the lines go faster), for lines without word times. */
internal fun songPace(lines: List<LyricLine>, end: Long): Double {
    val r = ArrayList<Double>()
    lines.forEachIndexed { i, l ->
        val n = if (i + 1 < lines.size) lines[i + 1].s else end
        val sy = l.text.split(Regex("\\s+")).filter { it.isNotEmpty() }.sumOf { Words.syllables(it) }
        if (sy >= 3) r += (n - l.s).toDouble() / sy
    }
    r.sort()
    return if (r.isEmpty()) 230.0 else clamp(r[(r.size * 0.2).toInt()], 140.0, 420.0)
}

/** The countdown to the words, three ways in turn ([Song.COUNTS]): three squares go out, 3-2-1, the rim runs out. */
internal fun count(kind: Int, b: Buf, tau: Double, d: Double) {
    val v = 0.8 * clamp(tau / Song.XF, 0.0, 1.0)
    val lit = 3 - floor(3 * tau / d).toInt()
    when (kind) {
        1 -> bigText(b, lit.toString(), 2, v)
        2 -> {
            val left = 1 - tau / d
            for (c in Grid.RIM) if (((atan2(c.x - 12.0, 12.0 - c.y) / (2 * PI)) + 1) % 1 < left) b.put(c.x, c.y, v)
            b.plus(12, 12, v * (0.5 + 0.5 * cos(PI * 2 * 3 * tau / d)))
        }
        else -> for (k in 0 until lit) b.sprite(SQUARE3, 5 + k * 6, 11, v)
    }
}

internal fun titleText(song: Song) = Words.display("${song.artist} - ${song.title}").s

internal fun titleDur(song: Song): Long = rnd((Font.width(titleText(song)) + 25) / 16.0 * 1000).toLong()

/** Draws the song at [t] ms: 625 values 0..1. Pure: the same song and time always give the same frame. */
/**
 * The matrix at [t] ms into the song. [beat]: the beat heard, if any. [live]: the equalizer of the sound heard
 * ([n7.glyphkaraoke.beat.BandMeter]); with it the equalizer pause shows the real sound instead of the drawn bars, and a song
 * without words shows it every other pause. [ink], when given, gets the colour of every cell ([Ink]).
 */
fun Song.frameAt(t: Double, beat: BeatNow? = null, live: FloatArray? = null, ink: IntArray? = null): FloatArray {
    ink?.fill(Ink.WHITE)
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
        val transition = opt.show != null && fx.any { it.cue != null && t >= it.s && t < it.e }
        if (p != null && !held && !transition && t - p.e < Song.GLOW) glow(this, p, (t - p.e) / Song.GLOW, dec, 1.0)
    }
    var nth = 0
    for (f in fx) {
        if (f.type == FxType.INTER) nth++
        if (t < f.s || t >= f.e) continue
        val tau = t - f.s
        val d = (f.e - f.s).toDouble()
        when (f.type) {
            FxType.PICT -> {
                // the prototype knows nothing of the time a picture needs (the parity tests)
                fun show(b: Buf) = if (opt.ownWords) PicTime.big(f.pic!!, b, tau, d, f.pv) else pict(f.pic!!, b, tau, d, f.pv)
                if (f.cue != null) {
                    val art = Buf()
                    when {
                        f.cue.pair != null -> f.cue.pair.draw(art, tau, d)
                        f.cue.ending != null -> storyEnding(f.cue.ending, art, tau, d)
                        f.manner == Manner.PLAIN -> show(art)
                        else -> f.manner.draw(Buf().also(::show), art, tau, d, Ink.of(f.pic!!, f.pv))
                    }
                    f.cue.draw(this, dec, art, tau, d, beat)
                } else if (f.manner == Manner.PLAIN) show(dec) else f.manner.draw(Buf().also(::show), dec, tau, d, Ink.of(f.pic!!, f.pv))
            }
            FxType.BURST -> {
                // a flash right before the words never runs out to black (a dark frame or two just before the word): the
                // word cuts in over its last look
                val dd = d * 1.6
                val cap = if (!f.toWords) dd else if (f.inter == Inter.RIPPLE) dd - 100 else dd - 0.4 * min(500.0, dd * 0.2)
                val bt = min(tau * 1.6, cap)
                if (f.inter == Inter.RIPPLE) ripple(dec, bt, dd) else inter(f.inter!!, dec, bt, dd)
            }
            FxType.INTER -> {
                val k = f.inter!!
                val bc = beat?.count ?: if (opt.show != null) pulse.count(t) else t / 500
                // each one hits on the beat: the beats heard, or the show tempo (120 BPM in classic mode)
                val guest = opt.show?.companion
                if (guest != null && nth % 3 == 1) guest.perform(moving, tau, d, beat ?: pulse.at(t))
                else if (live != null && (k == Inter.EQ && f.pv == 0 || items.isEmpty() && nth % 2 == 0 && opt.show?.party != true)) liveEq(moving, live, tau, d)
                else inter(k, moving, tau, d, bc, f.pv)
            }
            FxType.COUNT -> count(f.count, dec, tau, d)
            FxType.REST -> rest(this, f, tau, d, dec)
            FxType.TITLE -> {
                val x = tau * 16 / 1000
                val n = floor(x).toInt()
                // its first column at once; between two columns both are lit by their share, so it glides: 16 columns a second do not
                // go into 25 frames, and whole columns stood for one frame and for two in turn
                val part = if (opt.ownWords) x - n else 0.0
                Font.draw(text, titleText(this), 24 - n, 9, 1 - part * part)
                if (part > 0) Font.draw(text, titleText(this), 23 - n, 9, 1 - (1 - part) * (1 - part))
            }
            FxType.COVER -> cover(cover!!, dec, tau, d, beat?.count ?: (t / 500), crumble = !f.toWords)
        }
    }
    val guest = opt.show?.companion
    if (guest != null && it != null && opt.fx && !inv && it.pic == null && it.trick == null &&
        it.frames.size == 1 && it.frames.first().lines.size == 1 && it.num < 0 && it.seqN == 0) {
        guest.accompany(dec, beat ?: pulse.at(t), it.chorus)
    }
    val bright = beat?.brightness()?.toFloat() ?: 1f
    for (i in dec.a.indices) { val v = moving.a[i] * bright; if (v > dec.a[i]) { dec.a[i] = v; dec.c[i] = moving.c[i] } }
    val out = FloatArray(Grid.N * Grid.N)
    val tx = text.a
    if (inv) {
        // chorus: the whole disc lit, the letters dark; the first word of the line lands with a brighter flash
        val field = if (it!!.first && t - it.s < 120) 0.6f else 0.32f
        for (i in out.indices) out[i] = if (Grid.VIS[i]) (if (tx[i] > 0) 0f else field) else 0f
        if (opt.fx) iris(out, end - t)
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
        if (ink != null && !near) ink[i] = dec.c[i] else if (tx[i] > 0) ink?.set(i, text.c[i])
    }
    if (opt.fx) iris(out, end - t, ink)
    return out
}

/** The end of the song: a ring closes over the picture; [left] is the time to the end, ms. */
private fun iris(out: FloatArray, left: Double, ink: IntArray? = null) {
    if (left >= Song.FINALE) return
    val r = 13.5 * left / Song.FINALE
    for (i in out.indices) {
        if (!Grid.VIS[i]) continue
        val dist = hypot(i % Grid.N - 12.0, i / Grid.N - 12.0)
        if (dist > r + 0.7) out[i] = 0f else if (dist > r - 0.7 && r > 0.5 && out[i] < 0.8f) { out[i] = 0.8f; ink?.set(i, Ink.WHITE) }
    }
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
        // never under 0.2 (a whispered word held at half would all but vanish)
        if (tmp.a[i] > 0 && hash(i * 7.0 + p.s) >= q * 0.9) {
            val v = max(tmp.a[i] * dim * (1 - q * 0.6), min(tmp.a[i].toDouble(), 0.2)).toFloat()
            if (v > dec.a[i]) { dec.a[i] = v; dec.c[i] = tmp.c[i] }
        }
    }
}
private val SHAKE = intArrayOf(1, -1, 1, -1, 1, -1, 0)
private const val ENTRY_MS = 150.0

/** A word this long has the time to fly in, ms. */
private const val CALM_MS = 700.0

/** Rows of the speed lines and the wind streaks, in the caps above and below the word. */
private val LANES = intArrayOf(2, 4, 6, 18, 20, 22)
private val REWIND4 = listOf(".#.#", "#.#.", ".#.#")
private val BEAT12 = intArrayOf(0, 0, 0, 0, 0, -1, 2, -3, 1, 0, 0, 0)

/** A number as big as the disc: the font scaled [sc] times, centred. */
internal fun bigText(b: Buf, s: String, sc: Int, v: Double) {
    val y0 = floor((25 - 7 * sc) / 2.0).toInt()
    var x = floor((25 - Font.width(s) * sc) / 2.0).toInt()
    for (c in s) {
        val g = Font.glyph(c) ?: continue
        for (r in g.indices) for (k in g[r].indices) if (g[r][k] == '#') {
            for (a in 0 until sc) for (q in 0 until sc) b.put(x + k * sc + a, y0 + r * sc + q, v)
        }
        x += (g[0].length + 1) * sc
    }
}

/** Draws the word [it] at [t] into [text] (letters) and [dec] (decorations); true when it is drawn inverted. */
internal fun drawItem(song: Song, it: Item, t: Double, text: Buf, dec: Buf): Boolean {
    val fx = song.opt.fx
    val tau = t - it.s
    val dd = (it.e - it.s).toDouble()
    val inv = fx && it.inv
    val pic = it.pic
    // counting: the number itself, as big as the disc
    if (fx && it.num >= 0) {
        val s = it.num.toString()
        val sc = if (s.length > 1) 2 else 3
        bigText(text, s, if (tau < 70) sc - 1 else sc, if (it.adlib) 0.45 else 1.0)
        if (!inv && tau < 250) Grid.RIM.forEach { c -> dec.put(c.x, c.y, 0.8 * (1 - tau / 250)) }
        return inv
    }
    // a trick: the word's meaning moves its own letters (never in the inverted chorus; the explosion has its own)
    val tr = if (fx && !inv && pic != Pic.BOOM) it.trick else null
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
    // how the word comes in: its line's style for 150 ms; quick words and the chorus just cut in. In the app only the first word of
    // a line and long ones fly in: with every word doing it a quick line jerked all the time, a word lasting 440 ms (owner, 16.12.2026)
    val calm = song.opt.ownWords
    val styled = fx && !inv && dd >= (if (calm && !it.first) CALM_MS else 350.0) && it.style != Entry.CUT && tr != Trick.FAST && it.stut == 0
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
    if (fx && pic == Pic.BOOM && tau < dd - 450) dx = rnd((hash(floor(t / 60)) - 0.5) * 2)
    if (tr == Trick.LOUD && tau < 480) dx = if (flr(tau / 80) % 2 != 0) -1 else 1 // two frames a side: at 60 ms it jittered unevenly
    if (tr == Trick.DRUNK) dx += rnd(1.5 * sin(t / 420))
    if (tr == Trick.FAST && tau < 180) dx += rnd(25 * (1 - tau / 180).pow(2))
    if (tr == Trick.SHIVER) dx += rnd((hash(floor(t / 70) + 3) - 0.5) * 1.6)
    // "нет": shakes its head, three swings that die down
    if (tr == Trick.NO && tau < 1000) dx += rnd(2.2 * sin(2 * PI * tau / 330) * (1 - tau / 1000))
    // "п-п-прощай": the first letter alone blinks once for every stutter, then the word comes
    val stOn = fx && it.stut > 0 && tau < min(dd * 0.45, it.stut * 200.0)
    if (stOn) nMax = 1
    val marquee = fr.marquee
    val one = marquee == null && fr.lines.size == 1
    val room = one || marquee != null
    val sm = fr.small // the small font: rows 10..14 alone, 7..11 and 13..17 on two lines
    val face = if (sm) Small else Font
    // a word as wide as the matrix shakes only as far as the matrix goes (a column of its letters fell off the edge); a quick
    // word still flies in from the right
    if (one && tr != Trick.FAST) {
        val x0 = floor((25 - face.width(fr.lines[0])) / 2.0).toInt()
        dx = dx.coerceIn(min(0, -x0), max(0, 25 - face.width(fr.lines[0]) - x0))
    }
    val bounce = fx && (it.wave || pic == Pic.SMILE)
    // held long: the light runs along its letters ([HeldWave]); the prototype's last letter only trembled
    val glide = fx && calm && it.held && marquee == null && !inv && tr == null && pic != Pic.BOOM && !bounce && it.run == null && !stOn && tau >= ENTRY_MS
    val vib = fx && it.held && one && tau > 300 && !glide
    // the groove (one of five ways a line) for a word with nothing of its own; on the beat the word may hop
    val grooveOn = fx && !inv && pic == null && tr == null && it.seqN == 0 && !it.dots && !it.held && !it.q && !bounce && it.stut == 0
    var gP = song.pulse.periodMs
    while (gP < 340) gP *= 2
    val gb = (t - song.pulse.anchorMs) / gP
    val gn = flr(gb)
    val gph = gb - gn
    val gk = if (grooveOn) it.line % 5 else -1
    val gdy = if (gk == 4 && gph < 0.18 && !calm) -1 else 0 // a word thrown up a cell for two frames is a jerk, not a beat: the line under it beats
    // a living word beats like a heart, a dark one flickers like neon, a word that trails off ("...") fades, a stuttered letter blinks
    val pb = (tau % 800) / 800
    val vx = (if (tr == Trick.PULSE && !(pb < 0.15 || (pb > 0.28 && pb < 0.4))) 0.6 else 1.0) *
        (if (tr == Trick.FLICKER && hash(floor(t / 90) * 3 + it.s) < 0.2) 0.25 else 1.0) *
        (if (fx && it.dots && !inv) 1 - 0.6 * clamp((tau - dd * 0.6) / (dd * 0.4), 0.0, 1.0) else 1.0) *
        (if (stOn && tau % 200 >= 120) 0.15 else 1.0) // the letter blinks down, the matrix never goes black
    // the same word again and again: from half brightness up to full
    val v = (if (!styled && tau < 60 && !inv) (if (calm) 0.85 else 0.55) else 1.0) * (if (it.adlib) 0.45 else 1.0) * (if (tr == Trick.WHISPER) 0.4 else 1.0) *
        (if (fx && it.reps > 0) 0.5 + 0.5 * it.rep / (it.reps - 1) else 1.0) * vx
    // fall, rise and wind let the word be read first: they start in its last 45 % (0.6 s at most)
    val end = dd - min(dd * 0.45, 600.0)
    val late = dd >= 500 && tau > end
    fun trickDy(i: Int): Int {
        if (tr == Trick.JUMP) return -rnd(3 * abs(sin(PI * tau / 400)))
        if (tr == Trick.DRUNK) return rnd(1.4 * sin(t / 260 + i * 1.9))
        if (tr == Trick.SHIVER) return rnd((hash(floor(t / 50) * 7 + i * 13) - 0.5) * 2.4)
        // "да": nods twice, down and back up
        if (tr == Trick.NOD && tau < 760) return rnd(2 * abs(sin(PI * tau / 380)))
        if ((tr == Trick.FALL || tr == Trick.RISE) && late) {
            val q = (tau - end - i * 70) / 300
            return if (q > 0) rnd(q * q * 18) * (if (tr == Trick.FALL) 1 else -1) else 0
        }
        return 0
    }
    fun dyFor(s: String): (Int) -> Int {
        val n = Font.count(s)
        return { i ->
            trickDy(i) + (if (style == Entry.CASCADE) -rnd(7 * (1 - clamp((k - 0.5 * i / n) / 0.5, 0.0, 1.0))) else 0) // letters drop in one after another
        }
    }
    // the lasting moves stay on the disc: a word as wide as the matrix bouncing lost its edge letters to the round rim
    fun swayFor(s: String): (Int) -> Int {
        val n = Font.count(s)
        val run = it.run
        return { i ->
            (if (bounce) rnd(1.5 * sin(t / 110 - i * 0.9)) else 0) + (if (vib && i == n - 1) rnd(sin(t / 55)) else 0) + gdy +
                (if (fx && run != null && s == it.text && i >= run.first && i < run.second) rnd(1.5 * sin(t / 90 - i * 1.1)) else 0)
        }
    }
    val tmp = Buf()
    if (marquee != null) {
        val w = Font.width(marquee)
        val p = clamp((ft / fD - 0.15) / 0.7, 0.0, 1.0)
        Font.draw(tmp, marquee, rnd((25 - w) * p) + dx, 9 + oy, v, dyFor(marquee), nMax, swayFor(marquee))
    } else if (glide) {
        val n = fr.lines.sumOf(face::count)
        var n0 = 0
        fr.lines.forEachIndexed { j, s ->
            val y = if (one) (if (sm) 10 else 9) else if (fr.lines.size == 3) Words.THREE_ROWS[j] else if (j > 0) 13 else if (sm) 7 else 5
            HeldWave.draw(face, tmp, s, floor((25 - face.width(s)) / 2.0).toInt() + dx, y, v, tau, n0, n, lift = one)
            n0 += face.count(s)
        }
    } else if (one) {
        // "big" starts in the small font and grows out of it; "little" shrinks into it
        val smd = sm || (tr == Trick.GROW && tau < min(300.0, dd * 0.25)) || (tr == Trick.SHRINK && tau >= min(400.0, dd * 0.35))
        val f1 = if (smd) Small else Font
        val w = f1.width(fr.lines[0])
        f1.draw(tmp, fr.lines[0], floor((25 - w) / 2.0).toInt() + dx, (if (smd) 10 else 9) + oy, v, dyFor(fr.lines[0]), nMax, swayFor(fr.lines[0]))
    } else {
        var n0 = 0 // letters on the lines above: a typed word goes on from the line before
        fr.lines.forEachIndexed { j, s ->
            val y = if (fr.lines.size == 3) Words.THREE_ROWS[j] else if (j > 0) 13 else if (sm) 7 else 5
            face.draw(tmp, s, floor((25 - face.width(s)) / 2.0).toInt() + dx, y + oy, v, dyFor(s), max(0, nMax - n0), swayFor(s))
            n0 += Font.count(s)
        }
    }
    val ta = tmp.a
    // a word that comes in dot by dot or from the left starts with a part of it lit: on a quick line the first frame was dark
    if (style == Entry.DISSOLVE) for (i in ta.indices) if (hash(i * 7.0 + it.s) > 0.35 + 0.65 * k) ta[i] = 0f
    if (style == Entry.WIPE) { // from the word's own left edge
        var x0 = 25
        for (i in ta.indices) if (ta[i] > 0 && i % Grid.N < x0) x0 = i % Grid.N
        for (i in ta.indices) if (i % Grid.N > x0 + 2 + k * 25) ta[i] = 0f
    }
    // tricks that move the lit cells of the finished word
    var wx0 = 25
    var wx1 = -1
    for (i in ta.indices) if (ta[i] > 0) { val x = i % Grid.N; if (x < wx0) wx0 = x; if (x > wx1) wx1 = x }
    val xc = rnd((wx0 + wx1) / 2.0)
    val n90 = flr(t / 90)
    val burst = tau < 180 || hash(floor(t / 270) + 0.5) < 0.5
    var word = tmp
    // double-struck letters: a word grown to its full size, a word shouted in capitals
    val bold = (tr == Trick.GROW && tau > dd * 0.6) || (fx && it.caps && !inv && tau < 300)
    val lq = if (late) clamp((tau - end) / (dd - end), 0.0, 1.0) else 0.0
    if (tr == Trick.GLITCH || tr == Trick.FLIP || tr == Trick.CRACK || tr == Trick.FAST || tr == Trick.WIND || tr == Trick.MELT || tr == Trick.SLICE ||
        tr == Trick.JOIN || tr == Trick.PART || tr == Trick.BACK || style == Entry.CURTAIN || bold
    ) {
        val u = tau - 200
        val turn = if (dd >= 750 && u >= 0 && u % 1400 < 500) cos((u % 1400) / 500 * 2 * PI) else 1.0
        word = Buf()
        for (i in ta.indices) if (ta[i] > 0) {
            val x = i % Grid.N
            val y = i / Grid.N
            var px = x
            var py = y
            var vv = ta[i].toDouble()
            if (tr == Trick.GLITCH && burst) { // rows jump aside, now and then one drops out
                if (hash(n90 * 13 + y * 7) < 0.08) continue
                if (hash(n90 * 31 + y) < 0.35) px = x + rnd((hash(n90 * 17 + y * 3) - 0.5) * 6)
            }
            if (tr == Trick.FLIP) py = 12 + rnd((y - 12) * turn) // a full turn about the middle row
            if (tr == Trick.CRACK && tau >= 140) py = y + (if (x < xc + ZIGZAG[y % 4]) -1 else 1) // the halves slip along a zigzag
            if (tr == Trick.FAST && room && y <= 11) px = x + 1 // leaning forward
            if (tr == Trick.WIND && late) { // blown off to the right, the right end first
                val q = clamp((tau - end - (wx1 - x) * 12) / 320, 0.0, 1.0)
                px = x + rnd(q * (6 + hash(i) * 12)); py = y + rnd((hash(i + 7) - 0.6) * q * 7); vv *= 1 - q
            }
            if (tr == Trick.SLICE && tau >= 160) px = x + (if (y <= 11) -1 else 1) * min(2, rnd((tau - 160) / 80)) // the top slides off the bottom
            if (tr == Trick.JOIN && tau < 260) px = x + (if (x < xc) -1 else 1) * rnd(8 * (1 - tau / 260).pow(2)) // the halves come together
            if (style == Entry.CURTAIN) px += (if (x < xc) -1 else 1) * rnd(10 * (1 - k))
            if (tr == Trick.PART && late) { px = x + (if (x < xc) -1 else 1) * rnd(lq * lq * 10); vv *= 1 - 0.6 * lq } // the halves drift apart
            if (tr == Trick.BACK && tau < 280) px = wx0 + wx1 - x // mirrored first, then it snaps round
            if (tr == Trick.MELT && late) vv *= 1 - 0.4 * lq
            word.put(px, py, vv)
            if (bold) word.put(px + 1, py, vv)
        }
        if (tr == Trick.MELT && late) for (x in 0 until Grid.N) { // drops run down from the letters
            if (hash((x * 5 + it.s).toDouble()) >= 0.6) continue
            var by = -1
            for (y in 24 downTo 0) if (ta[y * Grid.N + x] > 0) { by = y; break }
            val l = if (by < 0) 0 else rnd(lq * (2 + hash((x * 3 + it.s).toDouble()) * 6))
            for (j in 1..l) word.put(x, by + j, 0.8 - 0.5 * j / l)
        }
        if (tr == Trick.SLICE && tau >= 100 && tau < 220) for (x in 0 until rnd((tau - 100) / 60 * 25)) word.put(x, 12, 1.0) // the blade
    }
    // explosion: the word flies apart in its last 450 ms
    if (fx && !inv && pic == Pic.BOOM && dd > 600 && tau > dd - 450) {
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
    } else for (i in ta.indices) text.a[i] = max(text.a[i], word.a[i])
    if (!fx) return false
    // two lines leave no room above and below: no decorations there, the full picture still comes in the pause
    if (pic != null && !inv && room) { if (song.opt.ownWords) PicTime.small(pic, dec, tau, dd, it.pv) else deco(pic, dec, tau, it.pv) }
    if (pic == Pic.BLOOD && one && !inv) {
        val bot = if (sm) 14 else 15
        val cols = (0 until Grid.N).filter { x -> ta[bot * Grid.N + x] > 0 }
        if (cols.isNotEmpty()) listOf(cols[cols.size / 3], cols[cols.size * 2 / 3]).forEachIndexed { j, x ->
            val l = floor(min(7.0, (tau / dd) * (9 - j * 3))).toInt()
            text.ink(Ink.of(Pic.BLOOD)) { for (q in 0 until l) text.put(x, bot + 1 + q, if (q == l - 1) 0.9 else 0.6) }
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
    if (tr != null) {
        val s0 = if (one) fr.lines[0] else ""
        val w0 = face.width(s0)
        val xs = floor((25 - w0) / 2.0).toInt() + dx
        when (tr) {
            Trick.GLITCH -> if (burst) for (j in 0 until 5) dec.put(flr(hash(n90 * 3 + j) * 25), flr(hash(n90 * 5 + j + 40) * 25), 0.5)
            Trick.FLIP -> comet(dec, tau, 0.6)
            Trick.CRACK -> if (tau >= 140) { // a flash on the rim, shards drop from the crack
                if (tau < 260) Grid.RIM.forEach { c -> dec.put(c.x, c.y, 0.8 * (1 - (tau - 140) / 120)) }
                val q = (tau - 140) / 500
                if (q < 1) for (j in 0 until 4) dec.put(xc + rnd((hash((j + it.s).toDouble()) - 0.5) * 8 * q), 17 + rnd(q * q * 7), 0.7 * (1 - q))
            }
            Trick.FAST -> if (room) for (j in 0 until 6) { // speed lines
                val x = 28 - flr((t * 0.06 + hash(j) * 40) % 40)
                for (n in 0 until 4) dec.put(x + n, LANES[j], 0.6 - n * 0.12)
            }
            Trick.WIND -> if (room) for (j in 0 until 6) {
                val x = flr((t * 0.03 + hash(j + 11) * 34) % 34) - 4
                for (n in 0 until 3) dec.put(x + n, LANES[j], 0.25 + n * 0.12)
            }
            Trick.ECHO -> if (one && tau >= 150) { // the word again under itself, then over, each fainter
                val p = (tau - 150) % 1100
                if (p >= 150) face.draw(dec, s0, xs, 17, 0.5 * clamp(1 - (p - 150) / 700, 0.0, 1.0))
                if (p >= 350) face.draw(dec, s0, xs, if (sm) 3 else 1, 0.3 * clamp(1 - (p - 350) / 700, 0.0, 1.0))
            }
            Trick.MIRROR -> if (room) for (i in ta.indices) if (ta[i] > 0) { // upside down under the word, rippling like water
                val x = i % Grid.N
                val y = i / Grid.N
                val bot = if (sm) 14 else 15 // the last row of the word: the small font is two rows shorter
                dec.put(x + rnd(0.8 * sin(t / 230 + y * 0.9)), 2 * bot + 2 - y, 0.42 - (bot - y) * 0.04)
            }
            Trick.LOUD -> { // the rim flashes, sound rings run out above and below
                if (tau < 300) Grid.RIM.forEach { c -> dec.put(c.x, c.y, 0.9 * (1 - tau / 300)) }
                val p = (tau * 0.012) % 4.5
                if (room) Grid.each { x, y ->
                    if ((y < 8 || y > 16) && abs(hypot(x - 12.0, y - 12.0) - 7.5 - p) < 0.6) dec.put(x, y, 0.75 * (1 - p / 4.5))
                }
            }
            Trick.WAIT -> if (room) for (j in 0 until 3) { // "..." as in a chat
                val on = flr(tau / 220) % 4 == j
                for (a in 0 until 2) for (q in 0 until 2) dec.put(7 + j * 5 + a, 19 + q - (if (on) 1 else 0), if (on) 0.9 else 0.4)
            }
            Trick.JUMP -> if (one) { // its shadow shrinks as it goes up
                val l = max(1, rnd(w0 / 2.0) - 2 * rnd(3 * abs(sin(PI * tau / 400))))
                for (x in 12 - l..12 + l) dec.put(x, if (sm) 17 else 18, 0.45)
            }
            Trick.DRUNK -> if (room) for (j in 0 until 3) { // stars circle over its head
                val a = t / 300 + j * 2.094
                dec.plus(12 + rnd(7 * cos(a)), 4 + rnd(2 * sin(a)), 0.7)
            }
            Trick.JOIN -> if (tau >= 260 && tau < 460) dec.plus(xc, 6, 0.9 * (1 - (tau - 260) / 200)) // a spark where they met
            Trick.BACK -> if (tau < 280) dec.sprite(REWIND4, 10, 3, 0.7) // a rewind sign
            Trick.PULSE -> if (room) { // a heartbeat trace runs under the word
                val sh = flr(tau / 40)
                for (x in 2..22) dec.put(x, 20 + BEAT12[((x - sh) % 12 + 12) % 12], 0.6)
            }
            // these only move or dim the letters
            Trick.FALL, Trick.RISE, Trick.WHISPER, Trick.GROW, Trick.SHRINK, Trick.SHIVER, Trick.MELT, Trick.SLICE, Trick.PART, Trick.FLICKER, Trick.NO, Trick.NOD -> {}
        }
    }
    // the last of a run of the same word lands with a flash on the rim
    if (it.reps > 0 && it.rep == it.reps - 1 && !inv && tau < 300) Grid.RIM.forEach { c -> dec.put(c.x, c.y, 0.9 * (1 - tau / 300)) }
    // "...": dots come one by one under the word as it fades
    if (it.dots && room && !inv) for (j in 0 until 3) if (tau >= dd * (0.3 + 0.2 * j)) dec.put(10 + 2 * j, if (sm) 17 else 18, 0.7)
    // shouted: struck twice as it lands, underlined
    if (it.caps && !inv && one && !it.held) {
        val w = face.width(fr.lines[0])
        val x0 = floor((25 - w) / 2.0).toInt() + dx
        for (x in x0 until x0 + w) dec.put(x, if (sm) 16 else 17, 0.8)
    }
    // a patter line: one dot for every word, the current one bright
    if (it.seqN > 0 && !inv) for (j in 0 until it.seqN) dec.put(12 - (it.seqN - 1) + 2 * j, 21, if (j == it.seq) 0.95 else if (j < it.seq) 0.3 else 0.12)
    if (it.held && pic == null && tr == null && !inv) {
        val l = rnd(11 * clamp(tau / dd, 0.0, 1.0))
        val y = if (one) 17 else if (fr.lines.size == 3) 22 else if (sm) 20 else 21
        for (x in 12 - l..12 + l) dec.put(x, y, 0.55)
    }
    if (it.chorus && !inv && it.first && tau < 350) Grid.RIM.forEach { c -> dec.put(c.x, c.y, 0.9 * (1 - tau / 350)) }
    if (gk >= 0) { // two lines leave no room above and below: the rim instead of the equaliser and the sparks
        val gx = if (room) gk else if (gk == 0 || gk == 2) 1 else gk
        if (room || gx != 4) groove(gx, dec, gph, gn, sm)
    }
    return inv
}
