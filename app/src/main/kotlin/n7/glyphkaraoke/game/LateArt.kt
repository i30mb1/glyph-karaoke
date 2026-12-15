package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * The last of the pause animations that were still plain patterns (14.12.2026): the flight through the stars, the tunnel, the
 * kaleidoscope and the helix, each now a thing with a little story on the beat. Soft like PauseArt.kt and StarterArt.kt.
 */

// --- the flight through the stars: from a ship's cockpit ------------------------------------------------------------------

/**
 * From a ship's cockpit: stars stream past, rushing on every beat; every eight beats the ship jumps to light speed, the stars
 * stretch into long lines and flash, then it drops back. The console below blinks its lights on the beat.
 */
internal fun cockpit(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val k = kick(beat)
    val bar = ((n % 8) + 8) % 8
    // the jump: winding up over beats 5 and 6, at full speed on 7, dropping back on 0
    val jump = when (bar) { 5 -> ph * 0.4; 6 -> 0.4 + ph * 0.6; 7 -> 1.0; 0 -> 1 - ease(ph * 2); else -> 0.0 }
    val cx = 12.0
    val cy = 9.5
    val run = glide(beat)
    for (j in 0 until 22) {
        val th = hash(j) * 2 * PI
        val sp = 0.5 + hash(j + 7) * 0.8
        val r = (run * sp * 2.2 + hash(j + 3) * 14) % 14
        val len = 0.6 + r * (0.3 + 0.8 * jump)
        val x1 = cx + r * cos(th)
        val y1 = cy + r * sin(th)
        if (y1 > 18.4) continue
        val r0 = max(0.0, r - len)
        val v = clamp(0.3 + r / 8, 0.3, 1.0) * (0.8 + 0.2 * k)
        b.pen = if (j % 5 == 0) Ink.ROSE else if (j % 5 == 1) Ink.YELLOW else Ink.SKY
        b.soft(cx + r0 * cos(th), cy + r0 * sin(th), x1, y1, v * 0.25 * f, v * f)
    }
    b.pen = Ink.WHITE
    if (bar == 7 && ph < 0.25) b.disc(cx, cy, 2.5 * (1 - ph * 4), (1 - ph * 4) * f)
    // the console: a dark dash with its top edge lit, three lights and a little screen
    b.pen = Ink.INDIGO
    for (y in 19..24) for (x in 0 until 25) b.put(x, y, (if (y == 19) 0.32 else 0.1) * f)
    for ((i, x) in intArrayOf(7, 12, 17).withIndex()) {
        val on = ((n + i) % 3 == 0)
        b.pen = if (i == 0) Ink.RED else if (i == 1) Ink.YELLOW else Ink.GREEN
        b.put(x, 21, (if (on) 0.4 + 0.6 * k else 0.22) * f)
    }
    b.pen = Ink.CYAN
    for (x in 9..15) b.put(x, 23, (0.2 + 0.2 * jump) * f)
    // the window frame's two struts
    b.pen = Ink.SILVER
    b.soft(0.0, 13.0, 4.0, 19.0, 0.25 * f); b.soft(24.0, 13.0, 20.0, 19.0, 0.25 * f)
}

// --- the tunnel: from the cab of an underground train ---------------------------------------------------------------------

/**
 * From the cab of an underground train: the tunnel's rings come at you, the lamps on its walls flash past, the rails run
 * into the dark; the train surges on every beat. A light grows at the end; every eight beats the train bursts into a lit
 * station, then back into the tunnel.
 */
internal fun subway(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val bar = ((n % 8) + 8) % 8
    val cx = 12.0
    val cy = 11.0
    val run = glide(beat) * 0.5
    // the station: the light at the end grows over the bar, and on its last beat everything is lit
    val station = if (bar == 7) 1 - ph else 0.0
    b.pen = Ink.CREAM
    b.disc(cx, cy, 0.3 + bar * 0.12, (0.35 + bar * 0.08) * f)
    for (j in 0 until 6) {
        val z = ((j + run) % 6) / 6.0 // 0 far, 1 near
        val r = 1.6 / (1.08 - z)
        if (r > 15 || r < 2.5) continue
        val v = (0.08 + 0.5 * z * z) * (1 + 1.5 * station)
        b.pen = if (bar == 7) Ink.CREAM else Ink.INDIGO
        b.ring(cx, cy, r, 0.5 + z * 0.5, min(1.0, v) * f)
        // the lamps on the walls, upper left and right
        b.pen = Ink.AMBER
        for (a in doubleArrayOf(-PI * 0.78, -PI * 0.22)) b.disc(cx + r * cos(a), cy + r * sin(a), 0.2 + z * 0.6, min(1.0, 0.35 + 0.65 * z) * f)
    }
    // the sleepers rush by under the train
    b.pen = Ink.BROWN
    for (j in 0 until 4) {
        val z = ((j + run * 2) % 4) / 4.0
        val y = cy + 3 + (24 - cy - 3) * z * z
        val half = 1.5 + 5.5 * z * z
        b.soft(cx - half, y, cx + half, y, (0.06 + 0.3 * z) * f)
    }
}

// --- the kaleidoscope: tumbling glass in mirrors --------------------------------------------------------------------------

/**
 * A kaleidoscope: bits of glass lie in a wedge, and the mirrors turn them into a six-fold star; on every beat the tube turns
 * and the bits tumble into a new picture, settling till the next. The round end of the tube frames it.
 */
internal fun kaleidoscope(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val e = ease(ph / 0.45)
    val turn = glide(beat) * PI / 12
    // seven bits: where they lay before the beat and where they settle; each has its size and shade
    val px = DoubleArray(5)
    val py = DoubleArray(5)
    for (i in 0 until 5) {
        fun at(m: Int): Pair<Double, Double> {
            val r = 2.0 + hash(m * 31 + i * 7) * 8
            val a = hash(m * 17 + i * 13) * PI / 6
            return r * cos(a) to r * sin(a)
        }
        val (x0, y0) = at(n - 1)
        val (x1, y1) = at(n)
        px[i] = x0 + (x1 - x0) * e
        py[i] = y0 + (y1 - y0) * e
    }
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val r = hypot(dx, dy)
        if (r > 10.8) return@each
        var a = atan2(dy, dx) - turn
        a = ((a % (PI / 3)) + PI / 3) % (PI / 3)
        if (a > PI / 6) a = PI / 3 - a
        val wx = r * cos(a)
        val wy = r * sin(a)
        var v = 0.0
        var bit = 0 // the piece of glass seen here: each has its colour
        for (i in 0 until 5) {
            val size = 0.5 + hash(i * 5 + 1) * 0.7
            val d = hypot(wx - px[i], wy - py[i])
            val c = clamp(size + 0.5 - d, 0.0, 1.0)
            val w = c * (0.3 + 0.65 * hash(i * 11 + 3))
            if (w > v) { v = w; bit = i }
        }
        b.pen = GLASS[bit]
        if (v > 0.05) b.put(x, y, v * (0.85 + 0.15 * kick(beat)) * f)
    }
    b.pen = Ink.VIOLET
    b.ring(12.0, 12.0, 11.6, 0.8, 0.35 * f)
    b.pen = Ink.WHITE
    b.disc(12.0, 12.0, 0.6, (0.4 + 0.5 * kick(beat)) * f)
}

private val GLASS = intArrayOf(Ink.YELLOW, Ink.RED, Ink.CYAN, Ink.GREEN, Ink.MAGENTA)

// --- the helix ------------------------------------------------------------------------------------------------------------

/**
 * A double helix turning smoothly, a pulse on every beat: the strand in front bright, the one behind dim, rungs between them; every four beats a spark runs along it lighting the rungs one by one.
 */
internal fun helix(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val turn = glide(beat) * PI / 3
    val amp = 6.0
    fun y(x: Double, s: Int) = 12 + amp * sin(x * 0.3 + turn + s * PI)
    fun z(x: Double, s: Int) = cos(x * 0.3 + turn + s * PI)
    val spark = if (((n % 4) + 4) % 4 == 0) ph * 30 - 3 else -99.0
    // the rungs, every two columns
    var x = 1.0
    while (x <= 23.0) {
        val near = abs(x - spark) < 1.5
        b.pen = if (rnd(x) % 4 == 1) Ink.YELLOW else Ink.GREEN
        b.soft(x, y(x, 0), x, y(x, 1), (if (near) 0.85 else 0.14) * f)
        x += 2.0
    }
    // the strands: the back halves first, dim, then the front halves over them
    for (pass in 0..1) for (s in 0..1) {
        var px = 0.0
        var py = y(0.0, s)
        var q = 0.5
        while (q <= 24.0) {
            val ny = y(q, s)
            val front = z(q, s) > 0
            if (front == (pass == 1)) {
                val v = if (front) 0.65 + 0.35 * z(q, s) else 0.38
                b.pen = if (s == 0) Ink.CYAN else Ink.MAGENTA
                b.soft(px, py, q, ny, v * f)
            }
            px = q
            py = ny
            q += 0.5
        }
    }
    b.pen = Ink.WHITE
    if (spark > -2) b.disc(spark, 12 + amp * sin(spark * 0.3 + turn), 0.7, f)
}
