package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * What bursts out when the beat drops where nobody sings (owner, 18.12.2026). Heard by [n7.glyphkaraoke.beat.DrumEar], so only
 * with "Move to the beat" on. The beat and the claps move different parts of each. They take turns through a song, every song
 * from its own place.
 */
enum class Drop {
    /** A loudspeaker: the big cone kicks on the beat and the sound runs off both sides, the small one answers the clap. */
    SPEAKER,
    /** A hand throws up the rock sign on every beat, light beating from behind it; bolts strike on both sides on a clap. */
    HORNS,
    /** A volcano throws lava up on the beat, lightning strikes in its smoke on a clap. */
    VOLCANO,
    /** A star explodes: a shell runs out on every beat, far stars flash on a clap. */
    SUPERNOVA;

    companion object {
        fun of(title: String, n: Int): Drop = entries[Math.floorMod(title.sumOf { it.code } + n, entries.size)]
    }
}

/** The whole disc lights up for this long as the drop lands. */
private const val FLASH_MS = 170.0

/**
 * Draws [kind] [t] ms after the drop, [beats] beats after it (with the fraction); [clapAge] ms since the last clap (huge: none yet),
 * the [clapNo]-th one.
 */
internal fun drop(kind: Drop, b: Buf, t: Double, beats: Double, clapAge: Double, clapNo: Int) {
    val ph = phase(beats)
    val k = exp(-ph * 4)
    val c = exp(-clapAge / 130)
    when (kind) {
        Drop.SPEAKER -> speaker(b, ph, k, c, clapNo)
        Drop.HORNS -> horns(b, beats, ph, k, c, clapNo)
        Drop.VOLCANO -> volcano(b, beats, k, c, clapNo)
        Drop.SUPERNOVA -> supernova(b, t, ph, k, c, clapNo)
    }
    if (t < FLASH_MS) Grid.each { x, y -> b.ink(Ink.WHITE) { b.put(x, y, 0.95 * (1 - t / FLASH_MS)) } }
}

/** The drop while a word is on: a shock runs round the rim only, the word stays as it is. */
internal fun dropShock(b: Buf, t: Double) {
    val q = t / SHOCK_MS
    if (q >= 1) return
    b.ink(Ink.AMBER) {
        Grid.RIM.forEach { c -> b.put(c.x, c.y, 0.95 * (1 - q)) }
        b.ring(12.0, 12.0, 7.5 + 4.5 * sqrt(q), 0.8, 0.7 * (1 - q))
    }
}

internal const val SHOCK_MS = 480.0

/**
 * The break before a drop: the picture [a] draws itself together and dims, [q] 0..1 how far, as a breath before the shout.
 * Between the cells it is blended, so it shrinks smoothly.
 */
internal fun hush(a: FloatArray, colors: IntArray, q: Double) {
    if (q <= 0.005) return
    val scale = 1 - 0.42 * ease(q)
    val dim = 1 - 0.25 * q
    val src = a.copyOf()
    val ink = colors.copyOf()
    for (y in 0 until 25) for (x in 0 until 25) {
        val i = y * 25 + x
        a[i] = 0f
        if (!Grid.VIS[i]) continue
        val sx = 12 + (x - 12) / scale
        val sy = 12 + (y - 12) / scale
        if (sx < 0 || sy < 0 || sx > 24 || sy > 24) continue
        val x0 = min(23, sx.toInt())
        val y0 = min(23, sy.toInt())
        val fx = (sx - x0).toFloat()
        val fy = (sy - y0).toFloat()
        val j = y0 * 25 + x0
        a[i] = ((src[j] * (1 - fx) + src[j + 1] * fx) * (1 - fy) + (src[j + 25] * (1 - fx) + src[j + 26] * fx) * fy) * dim.toFloat()
        colors[i] = ink[(if (fy > 0.5f) j + 25 else j) + (if (fx > 0.5f) 1 else 0)]
    }
}

// --- the loudspeaker --------------------------------------------------------------------------------------------------------

private fun speaker(b: Buf, ph: Double, k: Double, c: Double, clapNo: Int) {
    // the sound beats out of both sides: arcs running off to the rim
    b.ink(Ink.ORANGE) {
        for (j in 0..1) {
            val r = 8.6 + 4.4 * sqrt(ph) + j * 2.2
            Grid.each { x, y ->
                if (abs(x - 12) < 8 || abs(y - 13) > 6 - j) return@each
                val v = 1 - abs(hypot(x - 12.0, y - 13.0) - r) / 0.8
                if (v > 0) b.put(x, y, v * (1 - 0.8 * ph))
            }
        }
    }
    // the box: a bright edge on the lit side, dark inside, so the two cones stand out
    b.ink(Ink.BROWN) {
        for (y in 1..23) { b.put(5, y, 0.75); b.put(19, y, 0.4) }
        for (x in 5..19) { b.put(x, 1, 0.75); b.put(x, 23, 0.4) }
    }
    // the small one on top answers the clap
    b.ink(Ink.CYAN) {
        b.ring(12.0, 5.8, 2.6, 0.8, 0.5 + 0.5 * c)
        b.disc(12.0, 5.8, 0.6 + 0.9 * c, 1.0)
        if (c > 0.1) for (j in 0 until 4) { val a = PI / 4 + j * PI / 2 + clapNo * 0.4; b.dot(12 + 4.6 * cos(a), 5.8 + 3.6 * sin(a), c) }
    }
    // the big one kicks on the beat: the ring stays, the cap comes out at you
    b.ink(Ink.SILVER) { b.ring(12.0, 15.6, 6.0, 1.0, 0.8 + 0.2 * k) }
    b.ink(Ink.SILVER) { if (k < 0.55) b.ring(12.0, 15.6, 3.9, 0.7, 0.3) }
    b.ink(Ink.AMBER) { b.disc(12.0, 15.6, 1.8 + 2.6 * k, 1.0) }
}

// --- the rock sign ------------------------------------------------------------------------------------------------------

/** The first finger and the little one up, the two between them held down by the thumb. '#' lit, '+' in the shade, '.' a dark fold. */
private val HORNS = listOf(
    " ##       ## ",
    " ##       ## ",
    " ##       ## ",
    " ##       ## ",
    " ##       ## ",
    " ##.##.##.## ",
    " ##.##.##.## ",
    " ##.##.##.## ",
    " ##.......## ",
    "###.######.# ",
    "####.######. ",
    "#####.....## ",
    " ######+++++ ",
    "  #####++++  ",
    "   ####+++   ",
    "   ####+++   ",
    "   ####+++   ",
    "   ####+++   ",
    "   ####+++   ",
)

private fun horns(b: Buf, beats: Double, ph: Double, k: Double, c: Double, clapNo: Int) {
    // thrown up on the beat, sinking back till the next: it glides, the cells between are shared
    val up = 3.2 * exp(-ph * 2.6)
    val top = 6.2 - up
    val lean = 0.7 * sin(beats * PI)
    val hand = Buf(Ink.SKIN)
    val mask = FloatArray(625)
    for (y in 0 until 25) for (x in 0 until 25) {
        if (!Grid.VIS[y * 25 + x]) continue
        val u = x - 6 - rnd(lean * (1 - y / 24.0))
        val v0 = floor(y - top)
        val f = (y - top) - v0
        fun at(r: Int): Char = HORNS.getOrNull(r)?.getOrNull(u) ?: ' '
        fun light(ch: Char) = if (ch == '#') 1.0 else if (ch == '+') 0.5 else 0.0
        val p = at(v0.toInt())
        val q = at(v0.toInt() + 1)
        val v = light(p) * (1 - f) + light(q) * f
        if (v > 0) hand.put(x, y, v)
        mask[y * 25 + x] = ((if (p != ' ') 1 - f else 0.0) + (if (q != ' ') f else 0.0)).toFloat()
    }
    val back = Buf(Ink.AMBER)
    // light beats from behind the hand, wider on the beat
    for (j in 0 until 12) {
        val a = j * PI / 6 + beats * 0.13
        val r = 7.5 + 2.5 * k
        back.ink(if (j % 2 == 0) Ink.AMBER else Ink.ROSE) { back.soft(12 + r * cos(a), 12 + r * sin(a), 12 + 13.5 * cos(a), 12 + 13.5 * sin(a), 0.2 + 0.5 * k, 0.12 + 0.35 * k) }
    }
    // a bolt on either side on the clap
    if (c > 0.08) back.ink(Ink.YELLOW) {
        for (side in intArrayOf(-1, 1)) {
            val x = 12.0 + side * 9.6
            val y = 6.0 + 2 * (clapNo % 2)
            back.soft(x + 1, y, x - 1.2, y + 4.5, c); back.soft(x - 1.2, y + 4.5, x + 1.2, y + 4.5, c); back.soft(x + 1.2, y + 4.5, x - 0.8, y + 9.5, c)
        }
    }
    // a dark edge round the hand keeps it apart from the light behind
    for (y in 0 until 25) for (x in 0 until 25) {
        var m = 0f
        for (dy in -1..1) for (dx in -1..1) { val xx = x + dx; val yy = y + dy; if (xx in 0..24 && yy in 0..24) m = maxOf(m, mask[yy * 25 + xx]) }
        back.a[y * 25 + x] *= 1 - m
    }
    b.lay(back)
    b.lay(hand)
}

// --- the volcano ------------------------------------------------------------------------------------------------------------

private fun volcano(b: Buf, beats: Double, k: Double, c: Double, clapNo: Int) {
    val mouth = 13
    // smoke over the mouth, lit from below by the lava and from inside by the lightning
    b.ink(Ink.SILVER) {
        Grid.each { x, y ->
            if (y > 8) return@each
            val s = noise(x * 0.33 + beats * 0.25, y * 0.4 + beats * 0.5)
            val v = (s - 0.42) * 1.1 * (1 - y / 11.0)
            if (v > 0.04) b.put(x, y, v * (0.55 + 0.35 * k + 1.2 * c))
        }
    }
    if (c > 0.12) { // a bolt down through the smoke, left and right of the mouth in turn
        val side = if (clapNo % 2 == 0) 1 else -1
        var x = 12.0 + side * 5
        b.ink(Ink.ICE) {
            for (j in 0 until 4) {
                val nx = 12 + side * (5 + (if (j % 2 == 0) 2.6 else -0.6) + hash(clapNo * 7 + j))
                b.soft(x, 1 + j * 2.6, nx, 1 + (j + 1) * 2.6, c)
                x = nx
            }
        }
    }
    // the mountain: lit from the left, the mouth in front
    Grid.each { x, y ->
        val h = y - mouth
        if (h < 0) return@each
        val half = 3.0 + h * 0.78
        val dx = x - 12.0
        if (abs(dx) > half) return@each
        val rim = half - abs(dx) < 1
        b.ink(Ink.BROWN) { b.put(x, y, (if (dx < 0) 0.34 else 0.2) + (if (rim) 0.22 else 0.0) + 0.08 * hash(x * 13 + y * 7)) }
    }
    b.ink(Ink.YELLOW) { for (x in 10..14) b.put(x, mouth, 0.85 + 0.15 * k); for (x in 11..13) b.put(x, mouth + 1, 0.8 + 0.2 * k) }
    // two streams of lava run down, brighter waves in them
    for ((j, dir) in intArrayOf(-1, 1).withIndex()) for (h in 1..11) {
        val x = 12 + dir * (1.2 + h * 0.36) + 0.8 * sin(h * 0.9 + j * 2)
        b.ink(if (h < 5) Ink.ORANGE else Ink.RED) { b.dot(x, (mouth + h).toDouble(), 0.72 + 0.28 * sin(h * 1.1 - beats * 2 * PI)) }
    }
    // every beat throws a handful of lava up; the ones before it are still falling
    val n = floor(beats).toInt()
    for (m in 0..2) {
        val age = beats - (n - m)
        if (n - m < 0) continue
        for (j in 0 until 13) {
            val s = (n - m) * 31 + j
            val vx = (hash(s * 3 + 1) - 0.5) * 11
            val vy = 14 + 9 * hash(s * 5 + 2)
            val u = age * 0.75
            val x = 12 + vx * u
            val y = mouth - vy * u + 13.5 * u * u
            if (y > 24 || y < -1) continue
            b.ink(if (u < 0.35) Ink.YELLOW else if (u < 0.8) Ink.ORANGE else Ink.RED) { b.dot(x, y, min(1.0, 1.4 - u * 0.6)) }
        }
    }
}

// --- the star ---------------------------------------------------------------------------------------------------------------

private fun supernova(b: Buf, t: Double, ph: Double, k: Double, c: Double, clapNo: Int) {
    // what was the star flies past in streaks
    for (j in 0 until 26) {
        val a = j * 2.399 + hash(j) * 0.4
        val q = (hash(j * 7 + 3) + t / (900 + 700 * hash(j * 3))) % 1.0
        val r = 2 + 12 * q * q
        b.ink(if (j % 3 == 0) Ink.VIOLET else if (j % 3 == 1) Ink.PINK else Ink.AMBER) {
            b.soft(12 + r * cos(a), 12 + r * sin(a), 12 + (r + 1 + 2 * q) * cos(a), 12 + (r + 1 + 2 * q) * sin(a), 0.25 + 0.4 * q, 0.35 + 0.6 * q)
        }
    }
    // a shell runs out on the beat, uneven like a real one
    val shell = 2.5 + 11 * sqrt(ph)
    b.ink(Ink.CYAN) {
        Grid.each { x, y ->
            val r = hypot(x - 12.0, y - 12.0)
            val wob = 0.9 * sin(3 * kotlin.math.atan2(y - 12.0, x - 12.0) + t / 500)
            val v = 1 - abs(r - shell - wob * ph) / 1.3
            if (v > 0) b.put(x, y, v * (1 - 0.45 * ph))
        }
    }
    b.ink(Ink.CREAM) { b.disc(12.0, 12.0, 2.4 + 2.0 * k, 1.0) }
    b.ink(Ink.WHITE) { for (j in 0 until 4) { val a = j * PI / 2 + t / 1800; b.soft(12.0, 12.0, 12 + (4 + 5 * k) * cos(a), 12 + (4 + 5 * k) * sin(a), 1.0, 0.2) } }
    if (c > 0.08) for (j in 0 until 5) {
        val a = (hash(clapNo * 11 + j) + j) * 2 * PI / 5
        val r = 7.5 + 3 * hash(clapNo * 3 + j)
        b.ink(Ink.WHITE) { b.plus(rnd(12 + r * cos(a)), rnd(12 + r * sin(a)), c) }
    }
}

/**
 * The drops of the playing song in the engine: what was heard waits here until its sound reaches the ear, then the break draws
 * the pause together ([hush]) and the drop bursts over it. Times are the engine's clock.
 */
internal class DropShow {
    private class Due(val at: Double, val clap: Boolean, val drop: Boolean, val off: Boolean)

    private val due = ArrayDeque<Due>()
    private var breakMs = 0.0
    private var at = Double.NEGATIVE_INFINITY
    private var offAt = Double.POSITIVE_INFINITY
    private var beatAt = 0.0
    private var clapAt = Double.NEGATIVE_INFINITY
    private var clapNo = 0
    private var count = 0
    /** The scene of this drop ends at this song time; below the song's now: only the shock on the rim. */
    private var until = 0.0
    private var fresh = false
    private var hushed = 0.0

    fun reset() { due.clear(); breakMs = 0.0; at = Double.NEGATIVE_INFINITY; count = 0; hushed = 0.0; fresh = false }

    fun heard(at: Double, clap: Boolean, drop: Boolean, off: Boolean, breakMs: Double) {
        this.breakMs = breakMs
        if (clap || drop || off) due.addLast(Due(at, clap, drop, off))
    }

    fun step(clock: Double, dtMs: Long, beats: Double) {
        while (due.isNotEmpty() && due.first().at <= clock) {
            val d = due.removeFirst()
            if (d.off) offAt = min(offAt, clock)
            if (d.drop) { at = clock; offAt = Double.POSITIVE_INFINITY; beatAt = beats; fresh = true; clapNo = 0; clapAt = Double.NEGATIVE_INFINITY; hushed = 0.0 }
            if (d.clap) { clapAt = clock; clapNo++ }
        }
        val want = if (breakMs > 0) ((breakMs - 2500) / 6000).coerceIn(0.0, 1.0) else 0.0
        hushed += (want - hushed).coerceIn(-dtMs / 400.0, dtMs / 2500.0)
    }

    /** Lays the break or the drop over [out], the frame of [song] at [t] ms. [period]: ms a beat. */
    fun draw(song: Song, t: Double, clock: Double, beats: Double, period: Double, out: FloatArray, colors: IntArray) {
        val word = song.items.any { t >= it.s && t < it.e }
        val tau = clock - at
        if (fresh) {
            fresh = false
            // up to the next words or their countdown; the tail of the song closes by itself
            val next = min(song.items.firstOrNull { it.s > t }?.s?.toDouble() ?: (song.end - Song.FINALE), song.fx.firstOrNull { it.type == FxType.COUNT && it.e > t }?.s?.toDouble() ?: 1e12)
            until = if (word || next - t < ROOM_MS) 0.0 else min(next, t + min(8 * period, LONGEST_MS))
            if (until > 0) count++
        }
        if (!word && t < until && tau >= 0) {
            // no fade in: the flash is the cut
            val w = (min(1.0, (until - t) / 250) * (1 - ((clock - offAt) / 250).coerceIn(0.0, 1.0))).toFloat()
            if (w > 0) {
                val b = Buf()
                drop(Drop.of(song.title, count - 1), b, tau, (beats - beatAt).coerceAtLeast(0.0), clock - clapAt, clapNo)
                for (i in out.indices) {
                    colors[i] = Ink.mix(colors[i], out[i] * (1 - w), b.c[i], b.a[i] * w)
                    out[i] = out[i] * (1 - w) + b.a[i] * w
                }
                return
            }
        }
        if (tau < SHOCK_MS && until == 0.0) {
            val b = Buf()
            dropShock(b, tau)
            for (i in out.indices) if (b.a[i] > 0 && quiet(out, i)) { colors[i] = Ink.mix(colors[i], out[i], b.c[i], b.a[i]); out[i] = maxOf(out[i], b.a[i]) }
        }
        // only a pause is drawn together: a word stays as big as it is, and so do the last of it and the count to the next
        if (!word && song.fx.any { it.type == FxType.INTER && t >= it.s && t < it.e }) hush(out, colors, hushed)
    }

    /** Nothing bright next to cell [i]: the shock keeps a dark cell between itself and the letters. */
    private fun quiet(a: FloatArray, i: Int): Boolean {
        val x = i % 25
        val y = i / 25
        for (dy in -1..1) for (dx in -1..1) { val xx = x + dx; val yy = y + dy; if (xx in 0..24 && yy in 0..24 && a[yy * 25 + xx] > 0.5f) return false }
        return true
    }

    private companion object {
        /** With less time than this before the next words a scene would only flash by. */
        const val ROOM_MS = 1300.0
        const val LONGEST_MS = 4800.0
    }
}
