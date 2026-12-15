package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * How a song ends for a supporter (owner, 15.12.2026: "разные финалы песни" instead of the one heart): the whole matrix for
 * about 1.7 s after the last word. Every song has its own, from its title, so the same song always ends the same way.
 */
enum class Finale {
    /** The heart that beats twice: the first perk, kept. */
    HEART,
    /** Stage curtains close from both sides, the seam glows. */
    CURTAIN,
    /** Three rockets go up one after another and burst. */
    SALUTE,
    /** A star flies up from below and opens into a big star. */
    STAR,
    /** The record slows down and stops, the tonearm lifts away. */
    RECORD;

    companion object {
        fun of(title: String): Finale = entries[Math.floorMod(title.sumOf { it.code } * 31 + title.length, entries.size)]
    }
}

/** Draws [kind] at [t] ms of [d] (the fade in and out is the engine's). */
internal fun finale(kind: Finale, b: Buf, t: Double, d: Double) = b.ink(Ink.of(kind)) {
    when (kind) {
        Finale.HEART -> pict(Pic.HEART, b, t, d)
        Finale.CURTAIN -> curtain(b, t)
        Finale.SALUTE -> salute(b, t)
        Finale.STAR -> starUp(b, t, d)
        Finale.RECORD -> record(b, t)
    }
}

// --- the curtains close ---------------------------------------------------------------------------------------------------

private fun curtain(b: Buf, t: Double) {
    val p = ease(t / 900) // how far each curtain has come: 0..1, meeting in the middle
    val edge = 12.5 * p // the left curtain covers x < edge, the right one x > 24 - edge
    val sway = sin(t / 140) * 0.35 * (1 - p)
    Grid.each { x, y ->
        val fromTop = y / 24.0
        // folds hang straight at the top and swing a little lower down while they move
        val left = x + 0.5 < edge + sway * fromTop
        val right = x - 0.5 > 24 - edge - sway * fromTop
        if (!left && !right) return@each
        val u = if (left) x.toDouble() else (24 - x).toDouble()
        val fold = 0.5 + 0.5 * cos(u * 1.7 + (if (left) 0.0 else 1.0))
        // light from the top left: the left curtain is a little brighter, each fold has a light ridge and a dark valley
        var v = (if (left) 0.42 else 0.34) + 0.32 * fold
        val leading = if (left) edge - x else x - (24 - edge)
        if (leading < 1.2) v = max(v, 0.85) // the leading edge catches the light
        b.pen = if (leading < 1.2) Ink.AMBER else Ink.RED
        b.put(x, y, v)
    }
    b.pen = Ink.AMBER
    // the valance on top: a scalloped band
    for (x in 0 until Grid.N) {
        val sc = 0.5 + 0.5 * cos(x * PI / 3)
        b.put(x, 0, 0.75); b.put(x, 1, 0.75); if (sc > 0.4) b.put(x, 2, 0.55)
    }
    // once closed, the seam glows and fades: the show is over
    if (t > 900) {
        b.pen = Ink.CREAM
        val g = exp(-(t - 900) / 350)
        for (y in 3 until Grid.N) { b.put(12, y, 0.3 + 0.7 * g); b.put(11, y, 0.2 + 0.5 * g); b.put(13, y, 0.2 + 0.5 * g) }
    }
}

// --- three rockets burst ----------------------------------------------------------------------------------------------------

private val BURSTS = arrayOf(doubleArrayOf(8.0, 9.0, 0.0), doubleArrayOf(17.0, 8.0, 380.0), doubleArrayOf(12.5, 14.0, 760.0))
private val BURST_INKS = intArrayOf(Ink.RED, Ink.CYAN, Ink.YELLOW)

private fun salute(b: Buf, t: Double) {
    for ((i, bu) in BURSTS.withIndex()) {
        val (bx, by, at) = Triple(bu[0], bu[1], bu[2])
        val age = t - at
        if (age < 0) continue
        if (age < 260) {
            b.pen = Ink.CREAM
            // the rocket climbs from below with a fading trail
            val q = ease(age / 260)
            val y = 24 + (by - 24) * q
            b.soft(bx, min(24.0, y + 3), bx, y, 0.1, 0.9)
            continue
        }
        val a = age - 260
        if (a > 700) continue
        b.pen = BURST_INKS[i]
        val r = 6.5 * (1 - exp(-a / 130))
        val fall = 0.000010 * a * a // the sparks sink as they slow down
        val fade = clamp(1 - (a / 700) * (a / 700), 0.0, 1.0)
        b.disc(bx, by, 2.2 * exp(-a / 110), 1.0) // the flash
        val n = 8
        for (k in 0 until n) {
            val ang = 2 * PI * k / n + i * 0.5
            val sx = bx + cos(ang) * r
            val sy = by + sin(ang) * r + fall
            // a tail toward the centre and a bright head
            b.soft(bx + cos(ang) * r * 0.5, by + sin(ang) * r * 0.5 + fall * 0.6, sx, sy, 0.0, 0.75 * fade)
            b.dot(sx, sy, fade)
        }
    }
}

// --- a star flies up and opens ----------------------------------------------------------------------------------------------

private fun starUp(b: Buf, t: Double, d: Double) {
    if (t < 600) {
        // the star rises on a gentle curve from the bottom, sparks trailing behind
        val q = ease(t / 600)
        val x = 12 + 4 * sin(q * PI) * (1 - q)
        val y = 23 - 11 * q
        for (k in 1..5) {
            val qq = ease((t - k * 45) / 600)
            if (qq <= 0) continue
            b.ink(Ink.ORANGE) { b.dot(12 + 4 * sin(qq * PI) * (1 - qq), 23 - 11 * qq + 0.3 * k, 0.6 - 0.1 * k) }
        }
        b.disc(x, y, 1.0, 1.0)
        b.plus(rnd(x), rnd(y), 1.0)
        return
    }
    // the big star, and sparkles that blink round it
    pict(Pic.STAR, b, t - 600, d - 600)
    b.pen = Ink.ICE
    for (k in 0 until 6) {
        val ang = 2 * PI * k / 6 + 0.5
        val on = sin((t - 600) / 90 + k * 1.3)
        if (on > 0.3) b.plus(rnd(12 + cos(ang) * 10.5), rnd(12 + sin(ang) * 10.5), 0.5 + 0.5 * on)
    }
}

// --- the record stops ----------------------------------------------------------------------------------------------------------

private const val STOP_MS = 1100.0

// the tonearm's pivot, on the right inside the round matrix
private const val PX = 21.0
private const val PY = 5.5

private fun record(b: Buf, t: Double) {
    // the record slows down evenly and stops: the angle of a wheel braking
    val tt = min(t, STOP_MS)
    val ang = 0.0045 * (tt - tt * tt / (2 * STOP_MS))
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - 12.0)
        if (r > 11.3) return@each
        val th = kotlin.math.atan2(y - 12.0, x - 12.0)
        // the light on the grooves: two bright wedges opposite each other that turn with the record
        val shine = cos(th - ang).let { it * it }.let { it * it }.let { it * it }.let { it * it }
        val v = when {
            r < 0.9 -> 0.0 // the hole
            r < 3.3 -> 0.5 + 0.3 * shine // the label
            r < 4.1 -> 0.06
            r > 10.6 -> 0.3 // the rim
            else -> 0.08 + 0.07 * (0.5 + 0.5 * cos(r * 2.6)) + 0.45 * shine
        }
        b.pen = if (r < 3.3) Ink.RED else Ink.VIOLET
        b.put(x, y, v)
    }
    // the dark mark on the label shows the turn too
    b.disc(12 + cos(ang + PI / 2) * 1.9, 12 + sin(ang + PI / 2) * 1.9, 0.5, 0.0)
    for (k in 0..1) { val x = rnd(12 + cos(ang + PI / 2) * 1.9); val y = rnd(12 + sin(ang + PI / 2) * 1.9); b.a[y * Grid.N + x] = 0.05f }
    // the tonearm: from its pivot on the right to the needle on the grooves, lifting out past the rim after the stop
    val lift = ease((t - STOP_MS) / 450)
    val nx = 16.5 + 5.0 * lift
    val ny = 15.5 - 2.5 * lift
    // a dark gap round the arm, so it stands out against the shine on the grooves
    Grid.each { x, y ->
        val q = clamp(((x - PX) * (nx - PX) + (y - PY) * (ny - PY)) / ((nx - PX) * (nx - PX) + (ny - PY) * (ny - PY)), 0.0, 1.0)
        val dd = hypot(x - (PX + (nx - PX) * q), y - (PY + (ny - PY) * q))
        if (dd < 1.6) b.a[y * Grid.N + x] = 0f
    }
    b.pen = Ink.SILVER
    b.disc(PX, PY, 1.1, 1.0)
    b.soft(PX, PY, nx, ny, 0.95, 1.0)
    b.disc(nx, ny, 0.6, 1.0)
}
