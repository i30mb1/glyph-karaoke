package n7.glyphkaraoke.game

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

/*
 * The app's own pause animations, not in the prototype: little scenes that hit on the beat like the rest.
 *
 * To add one: an entry in [Inter] (listed in Inter.OWN), a branch in [scene] and a function here. Everything is a pure
 * function of time: [t] ms into the pause of [d] ms, [beat] the beat count (a fraction between beats; the beats heard when
 * the music is, else 120 BPM), [f] the 200 ms fade at both ends. Only scenes the owner likes stay (14.12.2026: the dancer,
 * bunnies, speakers, mirror ball, hourglass and fish went as too plain).
 */
internal fun scene(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when (kind) {
        Inter.UFO -> ufo(b, t, d, beat, f)
        Inter.FLAME -> flame(b, t, beat, f)
        else -> {}
    }
}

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

// --- the flame of Glyph Flame ---------------------------------------------------------------------------------------------

/** Smooth value noise 0..1 on a hashed integer lattice. */
internal fun noise(x: Double, y: Double): Double {
    val xi = floor(x)
    val yi = floor(y)
    val fx = x - xi
    val fy = y - yi
    val sx = fx * fx * (3 - 2 * fx)
    val sy = fy * fy * (3 - 2 * fy)
    fun h(i: Double, j: Double) = hash(i * 57.0 + j * 131.0)
    val top = h(xi, yi) + (h(xi + 1, yi) - h(xi, yi)) * sx
    val bottom = h(xi, yi + 1) + (h(xi + 1, yi + 1) - h(xi, yi + 1)) * sx
    return top + (bottom - top) * sy
}

/**
 * Flames rise from the bottom of the disc and flicker, hottest in the middle; on every beat they leap up and a few sparks
 * fly out of the top, fading by the next beat. After the flame of Glyph Flame, redrawn as a pure function of time.
 */
private fun flame(b: Buf, t: Double, beat: Double, f: Double) {
    val k = kick(beat)
    Grid.each { x, y ->
        val rise = (y - 4) / 20.0 // 0 at the top, 1 at the bottom
        val n = noise(x * 0.45, y * 0.35 + t / 110) * 0.65 + noise(x * 0.9, y * 0.7 + t / 60) * 0.35
        val v = rise * 1.5 - 0.62 + 0.3 * k + (n - 0.5) * 0.9 - abs(x - 12) / 26.0
        if (v > 0.05) b.put(x, y, clamp(v * 1.6, 0.0, 1.0) * f)
    }
    // sparks: born at the tips on the beat, rising and drifting till the next
    val m = floor(beat).toInt()
    val ph = phase(beat)
    for (i in 0 until 4) {
        val x = rnd(8 + hash(m * 11 + i) * 8 + sin(ph * 3 + i) * 1.2)
        val y = rnd(12 - ph * 9 - hash(m * 5 + i) * 2)
        b.put(x, y, (1 - ph) * 0.9 * f)
    }
}
