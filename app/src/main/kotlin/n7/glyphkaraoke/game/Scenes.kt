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

/** [rows] at [x0], [y0]: '#' bright, 'o' dim and in the colour [dimInk]. */
private fun Buf.rows(rows: List<String>, x0: Int, y0: Int, v: Double, dim: Double = v * 0.35, dimInk: Int = pen) {
    for (r in rows.indices) for (k in rows[r].indices) when (rows[r][k]) {
        '#' -> put(x0 + k, y0 + r, v)
        'o' -> ink(dimInk) { put(x0 + k, y0 + r, dim) }
    }
}

// --- a flying saucer takes a cow ------------------------------------------------------------------------------------------

private val SAUCER = listOf(
    "...ooo...",
    "..#####..",
    "#########",
    ".#.#.#.#.",
)
/** The lamps along the saucer's rim, in turn. */
private val RIM_LAMPS = intArrayOf(Ink.RED, Ink.YELLOW, Ink.CYAN)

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

/**
 * Night: the saucer hovers under the stars, its beam flashes on every beat with sparks rising up it, and the cow is pulled up
 * a step at a time; once it is aboard the lights flash in a hurry and the saucer shoots off with a streak behind it.
 */
private fun ufo(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    val p = clamp(t / d, 0.0, 1.0)
    val leave = clamp((p - 0.8) / 0.2, 0.0, 1.0)
    val sx = 8 + rnd(sin(t / 700) * 2.0) + rnd(leave * leave * 20)
    val sy = 3 - rnd(leave * 6)
    val k = kick(beat)
    val n = floor(beat).toInt()
    val up = clamp(p / 0.7, 0.0, 1.0)
    // the night sky: faint stars, a few twinkling on the beat
    b.pen = Ink.WHITE
    for (i in 0 until 11) {
        val x = 1 + flr(hash(i * 19) * 23)
        val y = 1 + flr(hash(i * 7 + 3) * 17)
        if (x in sx - 1..sx + 9 && y in sy - 1..sy + 4) continue
        b.put(x, y, (0.1 + (if (hash(n * 13 + i) > 0.7) 0.5 * k else 0.0)) * f)
    }
    // lights along the rim run one step per beat; with the cow on board they flash in a hurry
    for (j in 0 until 9) {
        val lit = if (up >= 1) (j + floor(beat * 4).toInt()) % 2 == 0 else (j + n) % 3 == 0
        b.ink(RIM_LAMPS[j % 3]) { b.put(sx + j, sy + 3, (if (lit) 0.9 else 0.15) * f) }
    }
    // off it goes, a streak of light behind
    b.pen = Ink.MINT
    if (leave > 0) b.soft(sx - 1.0 - 7 * leave, sy + 2.0 + 3 * leave, sx - 1.0, sy + 2.0, 0.0, 0.6 * f)
    b.pen = Ink.SILVER
    b.rows(SAUCER.dropLast(1), sx, sy, 0.8 * f, dimInk = Ink.CYAN) // the dome is glass
    // the ground
    b.pen = Ink.GREEN
    for (x in 0 until 25) b.put(x, 21, 0.2 * f)
    // the cow: up one step per beat until it is inside (70 % of the scene)
    val steps = 10.0 * up
    val cowY = 17 - rnd(floor(steps) + clamp(phase(beat) * 3, 0.0, 1.0) * (if (up < 1) 1.0 else 0.0))
    // once the cow is up to the saucer it is gone inside
    if (up < 1 && leave == 0.0 && cowY > sy + 4) {
        // the beam: a cone from the saucer to the ground, brighter on the beat
        val cx = sx + 4
        b.pen = Ink.LIME
        for (y in sy + 4..20) {
            val half = (y - sy - 3) / 3.0
            for (x in rnd(cx - half)..rnd(cx + half)) b.put(x, y, (0.1 + 0.25 * k) * f)
        }
        // sparks rising up the beam
        b.pen = Ink.YELLOW
        for (i in 0 until 6) {
            val q = (beat * 0.9 + hash(i * 5 + 1)) % 1.0
            val y = 20 - q * (16 - sy)
            val half = (y - sy - 3) / 3.0
            b.dot(cx + (hash(i * 3 + floor(beat * 0.9 + hash(i * 5 + 1)) * 7) - 0.5) * 1.6 * half, y, (1 - q) * 0.6 * f)
        }
        b.pen = Ink.WHITE
        b.rows(if (phase(beat) < 0.5) COW_KICK else COW, cx - 4, cowY, 0.95 * f, dimInk = Ink.BROWN)
    }
}

/** The colour of fire by its [heat] 0..1: red at the edges through orange to pale yellow where it is hottest. */
internal fun fireInk(heat: Double): Int {
    val q = clamp(heat, 0.0, 1.0) * (FIRE.size - 1)
    val i = flr(q).coerceAtMost(FIRE.size - 2)
    return Ink.mix(FIRE[i], (1 - (q - i)).toFloat(), FIRE[i + 1], (q - i).toFloat())
}

private val FIRE = intArrayOf(Ink.RED, Ink.RED, Ink.ORANGE, Ink.AMBER, Ink.YELLOW, Ink.YELLOW, Ink.CREAM)

// --- the flame of Glyph Flame ---------------------------------------------------------------------------------------------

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
        val heat = clamp(v * 1.6, 0.0, 1.0)
        if (v > 0.05) b.ink(fireInk(heat)) { b.put(x, y, heat * f) }
    }
    // sparks: born at the tips on the beat, rising and drifting till the next
    b.pen = Ink.AMBER
    val m = floor(beat).toInt()
    val ph = phase(beat)
    for (i in 0 until 4) {
        val x = rnd(8 + hash(m * 11 + i) * 8 + sin(ph * 3 + i) * 1.2)
        val y = rnd(12 - ph * 9 - hash(m * 5 + i) * 2)
        b.put(x, y, (1 - ph) * 0.9 * f)
    }
}
