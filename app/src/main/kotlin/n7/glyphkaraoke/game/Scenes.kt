package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Scenes for the pauses without words: little stories that move on the beat. Not in the prototype.
 *
 * To add a scene: an entry in [Inter] (listed in Inter.SCENES), a branch in [scene] and a function here. Everything is a pure
 * function of time: [t] ms into the scene of [d] ms, [beat] the beat count (a fraction between beats; the real beat when the
 * music is heard, else 120 BPM), [f] the 200 ms fade at both ends.
 */
internal fun scene(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when (kind) {
        Inter.UFO -> ufo(b, t, d, beat, f)
        Inter.DANCER -> dancer(b, beat, f)
        Inter.BUNNIES -> bunnies(b, beat, f)
        Inter.SPEAKERS -> speakers(b, beat, f)
        Inter.DISCO -> disco(b, t, beat, f)
        else -> {}
    }
}

/** 0 just after a beat, rising to 1 just before the next. */
private fun phase(beat: Double) = beat - floor(beat)

/** A kick: 1 on the beat, dying out quickly. */
private fun kick(beat: Double) = exp(-phase(beat) * 5)

private fun Buf.rows(rows: List<String>, x0: Int, y0: Int, v: Double, dim: Double = v * 0.35) {
    for (r in rows.indices) for (k in rows[r].indices) when (rows[r][k]) {
        '#' -> put(x0 + k, y0 + r, v)
        'o' -> put(x0 + k, y0 + r, dim)
    }
}

// --- a flying saucer takes a cow ------------------------------------------------------------------------------------------

private val SAUCER = listOf(
    "...ooo...",
    "..#####..",
    "#########",
    ".#.#.#.#.",
)
private val COW = listOf(
    "o.....##",
    ".######.",
    ".#oo###.",
    ".#.#..#.",
)
private val COW_KICK = listOf(
    "o.....##",
    ".######.",
    ".#oo###.",
    "#...#..#",
)

/** The saucer hovers, its beam flashes on every beat and the cow is pulled up a step at a time; then it flies off. */
private fun ufo(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    val p = clamp(t / d, 0.0, 1.0)
    val leave = clamp((p - 0.8) / 0.2, 0.0, 1.0)
    val sx = 8 + rnd(sin(t / 700) * 2.0) + rnd(leave * leave * 20)
    val sy = 3 - rnd(leave * 6)
    // lights along the rim run one step per beat
    for (k in 0 until 9) {
        val lit = (k + floor(beat).toInt()) % 3 == 0
        b.put(sx + k, sy + 3, (if (lit) 0.9 else 0.15) * f)
    }
    b.rows(SAUCER.dropLast(1), sx, sy, 0.8 * f)
    // the ground
    for (x in 0 until 25) b.put(x, 21, 0.2 * f)
    // the cow: up one step per beat until it is inside (70 % of the scene)
    val up = clamp(p / 0.7, 0.0, 1.0)
    val steps = 10.0 * up
    val k = kick(beat)
    val cowY = 17 - rnd(floor(steps) + clamp(phase(beat) * 3, 0.0, 1.0) * (if (up < 1) 1.0 else 0.0))
    // once the cow is up to the saucer it is gone inside
    if (up < 1 && leave == 0.0 && cowY > sy + 4) {
        // the beam: a cone from the saucer to the ground, brighter on the beat
        val cx = sx + 4
        for (y in sy + 4..20) {
            val half = (y - sy - 3) / 3.0
            for (x in rnd(cx - half)..rnd(cx + half)) b.put(x, y, (0.1 + 0.25 * k) * f)
        }
        b.rows(if (phase(beat) < 0.5) COW_KICK else COW, cx - 4, cowY, 0.95 * f)
    }
}

// --- a dancer on a lit floor ----------------------------------------------------------------------------------------------

/** Joints of a stick figure: hands, elbows, knees, feet (x, y pairs), around a body from (12, 8) to (12, 13). */
private class Pose(val hl: IntArray, val el: IntArray, val hr: IntArray, val er: IntArray, val kl: IntArray, val fl: IntArray, val kr: IntArray, val fr: IntArray)

private fun xy(x: Int, y: Int) = intArrayOf(x, y)

private val POSES = listOf(
    // both arms up
    Pose(xy(8, 3), xy(9, 7), xy(16, 3), xy(15, 7), xy(10, 16), xy(9, 19), xy(14, 16), xy(15, 19)),
    // disco: right hand to the sky, left on the hip
    Pose(xy(10, 12), xy(9, 10), xy(17, 2), xy(15, 6), xy(10, 16), xy(10, 19), xy(15, 15), xy(16, 19)),
    // arms out, legs wide
    Pose(xy(5, 8), xy(8, 9), xy(19, 8), xy(16, 9), xy(9, 16), xy(7, 19), xy(15, 16), xy(17, 19)),
    // disco to the other side
    Pose(xy(7, 2), xy(9, 6), xy(14, 12), xy(15, 10), xy(9, 15), xy(8, 19), xy(14, 16), xy(14, 19)),
)

/** A stick figure takes a new pose on every beat and bobs down on it; the floor tile under the beat lights up. */
private fun dancer(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val pose = POSES[((n % 4) + 4) % 4]
    val dy = if (phase(beat) < 0.25) 1 else 0
    val v = 0.95 * f
    // head
    for ((x, y) in listOf(11 to 4, 12 to 4, 13 to 4, 11 to 6, 12 to 6, 13 to 6, 11 to 5, 13 to 5)) b.put(x, y + dy, v)
    b.line(12, 7 + dy, 12, 13 + dy, v)
    fun limb(from: Pair<Int, Int>, mid: IntArray, end: IntArray) {
        b.line(from.first, from.second + dy, mid[0], mid[1] + dy, v)
        b.line(mid[0], mid[1] + dy, end[0], end[1] + dy, v)
    }
    limb(12 to 8, pose.el, pose.hl)
    limb(12 to 8, pose.er, pose.hr)
    limb(12 to 13, pose.kl, pose.fl)
    limb(12 to 13, pose.kr, pose.fr)
    // the floor: five tiles, one lit per beat
    val lit = ((n % 5) + 5) % 5
    for (tile in 0 until 5) {
        val bright = if (tile == lit) 0.25 + 0.55 * kick(beat) else 0.12
        for (x in 2 + tile * 4 until 5 + tile * 4) for (y in 21..22) b.put(x, y, bright * f)
    }
}

// --- the bunnies of Glyph Pet hop in a row --------------------------------------------------------------------------------

// the bunny of Glyph Pet's shadow theatre, ears up and ears down
private val BUN = listOf("#...#", "#...#", "##.##", ".###.", "#####", "#.#.#", "#####", ".###.")
private val BUN_DOWN = listOf(".....", "##.##", "##.##", ".###.", "#####", "#.#.#", "#####", ".###.")

/** Three bunnies hop one after another, each on its own beat of three; ears flop when they land. */
private fun bunnies(b: Buf, beat: Double, f: Double) {
    for (i in 0 until 3) {
        val local = beat - i / 3.0
        val ph = phase(local)
        val h = 4 * sin(PI * ph) // one hop per beat
        val x = 2 + i * 8
        val y = 10 - rnd(h)
        b.sprite(if (ph > 0.85 || ph < 0.1) BUN_DOWN else BUN, x, y, 0.9 * f)
    }
    for (x in 0 until 25) b.put(x, 19, 0.25 * f)
}

// --- two speakers pump --------------------------------------------------------------------------------------------------------

/** Two speakers: the cones push out on the beat and rings of sound run to the middle. */
private fun speakers(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    for (cx in listOf(5, 19)) {
        // the box
        for (y in 6..19) { b.put(cx - 4, y, 0.3 * f); b.put(cx + 4, y, 0.3 * f) }
        for (x in cx - 4..cx + 4) { b.put(x, 5, 0.3 * f); b.put(x, 20, 0.3 * f) }
        // tweeter and woofer
        b.put(cx, 8, 0.7 * f)
        val r = 2.0 + 1.3 * k
        for (y in 10..19) for (x in cx - 4..cx + 4) {
            val dd = hypot((x - cx).toDouble(), (y - 15).toDouble())
            if (abs(dd - r) < 0.6) b.put(x, y, (0.5 + 0.5 * k) * f)
            if (dd < 0.8) b.put(x, y, 0.9 * f)
        }
    }
    // a ring from each speaker towards the middle, born on the beat
    val reach = phase(beat) * 7
    for (y in 8..18) for (x in 9..15) {
        val dl = hypot(x - 5.0, y - 15.0)
        val dr = hypot(x - 19.0, y - 15.0)
        val v = max(0.0, 1 - abs(dl - 4 - reach)) + max(0.0, 1 - abs(dr - 4 - reach))
        if (v > 0.2) b.put(x, y, min(1.0, v) * (1 - phase(beat)) * 0.6 * f)
    }
}

// --- a mirror ball ------------------------------------------------------------------------------------------------------------

/** A turning mirror ball on a string; on every beat its light lands as spots all over the room. */
private fun disco(b: Buf, t: Double, beat: Double, f: Double) {
    for (y in 0..2) b.put(12, y, 0.3 * f)
    val turn = t / 400
    for (y in 3..11) for (x in 8..16) {
        val dx = x - 12.0
        val dy = y - 7.0
        if (hypot(dx, dy) > 4.3) continue
        // facets in a checker that slides round as it turns
        val u = floor((atan(dx / 4.3) + turn) * 2).toInt()
        val lit = ((u + y) % 2 + 2) % 2 == 0
        b.put(x, y, (if (lit) 0.85 else 0.3) * f)
    }
    val n = floor(beat).toInt()
    val fade = 1 - phase(beat)
    for (i in 0 until 7) {
        val a = hash(n * 7.0 + i) * 2 * PI
        val dist = 7 + hash(n * 13.0 + i) * 4
        val x = rnd(12 + cos(a) * dist)
        val y = rnd(13 + sin(a) * dist * 0.8)
        if (y > 11) b.plus(x, y, fade * 0.9 * f)
    }
}

private fun atan(v: Double) = kotlin.math.atan(v)
