package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Pause scenes for supporters only (owner, 15.12.2026, the perk of "Угостить кофе"): a rock band on a stage, a DJ at the decks, the hall of a concert.
 * At the level of the app's own scenes (Scenes2.kt, Scenes3.kt): a hero, a little story, something on every beat; motion glides
 * ([glide]) and the beat shows as a pulse ([kick]); soft drawing between cells ([dot], [soft], [disc], [ring] in Grid.kt).
 * Pure functions of time: [t] ms into the pause of [d] ms, [beat] the beat count, [f] the fade in.
 */
@Suppress("UNUSED_PARAMETER")
internal fun stage1(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when (kind) {
        Inter.BAND -> band(b, beat, f)
        Inter.DJ -> dj(b, beat, f)
        Inter.CROWD -> crowd(b, t, beat, f)
        else -> {}
    }
}

// --- solid things that glide: lit shapes at positions between cells ---------------------------------------------------------

private const val LIGHT_X = -0.5
private const val LIGHT_Y = -0.866

/** 0 → 1 quickly after the beat, then back to 0 slowly by the next: a strum, a nod, a hop. */
private fun surge(ph: Double, up: Double = 0.15) = if (ph < up) ease(ph / up) else 1 - ease((ph - up) / (1 - up))

/** Lays [v] over a cell by [c] (how much of the cell the thing covers): a thing in front hides what is behind it. */
private fun Buf.mix(x: Int, y: Int, v: Double, c: Double) {
    if (x < 0 || y < 0 || x >= Grid.N || y >= Grid.N) return
    val i = y * Grid.N + x
    if (!Grid.VIS[i]) return
    this.c[i] = Ink.mix(this.c[i], (a[i] * (1 - c)).toFloat(), pen, (v * c).toFloat())
    a[i] = clamp(a[i] * (1 - c) + v * c, 0.0, 1.0).toFloat()
}

/**
 * A solid shape given by its distance [sd] (cells, below 0 inside) round ([cx], [cy]) within [reach]: soft at the edge, so it
 * glides between cells; lit like the big pictures ([shade]): brighter toward the light at the upper left, a lit rim on that
 * side, a dim one opposite. In front of what is there, and with [halo] cells of shadow round it, so a thing in front stands
 * out from what is behind it.
 */
private inline fun Buf.solid(cx: Double, cy: Double, reach: Double, v: Double, halo: Double = 0.0, sd: (Double, Double) -> Double) {
    val e = reach + halo + 1
    for (y in floor(cy - e).toInt()..ceil(cy + e).toInt()) for (x in floor(cx - e).toInt()..ceil(cx + e).toInt()) {
        val px = x.toDouble()
        val py = y.toDouble()
        val dd = sd(px, py)
        val c = clamp(0.5 - dd, 0.0, 1.0)
        if (c <= 0) {
            if (halo > 0 && dd < 0.5 + halo && x in 0 until Grid.N && y in 0 until Grid.N) {
                val i = y * Grid.N + x
                a[i] = (a[i] * (0.3 + 0.7 * clamp((dd - 0.5) / halo, 0.0, 1.0))).toFloat()
            }
            continue
        }
        val gx = sd(px + 0.5, py) - sd(px - 0.5, py)
        val gy = sd(px, py + 0.5) - sd(px, py - 0.5)
        val gl = hypot(gx, gy)
        val face = if (gl > 1e-6) (gx * LIGHT_X + gy * LIGHT_Y) / gl else 0.0
        val rim = clamp(1.0 + dd, 0.0, 1.0)
        val tilt = 0.12 * ((px - cx) * LIGHT_X + (py - cy) * LIGHT_Y) / max(reach, 1.0)
        val s = 1 + tilt + rim * (if (face > 0) 0.3 * face else 0.2 * face)
        mix(x, y, clamp(v * s, 0.0, 1.0), c)
    }
}

/** How far ([x], [y]) is from the segment ([x0], [y0])–([x1], [y1]). */
private fun segDist(x: Double, y: Double, x0: Double, y0: Double, x1: Double, y1: Double): Double {
    val dx = x1 - x0
    val dy = y1 - y0
    val q = clamp(((x - x0) * dx + (y - y0) * dy) / (dx * dx + dy * dy + 1e-9), 0.0, 1.0)
    return hypot(x - (x0 + dx * q), y - (y0 + dy * q))
}

/** A limb: a rounded stroke [r] thick each side. */
private fun Buf.limb(x0: Double, y0: Double, x1: Double, y1: Double, r: Double, v: Double, halo: Double = 0.0) =
    solid((x0 + x1) / 2, (y0 + y1) / 2, hypot(x1 - x0, y1 - y0) / 2 + r, v, halo) { x, y -> segDist(x, y, x0, y0, x1, y1) - r }

private fun Buf.ball(cx: Double, cy: Double, r: Double, v: Double, halo: Double = 0.0) =
    solid(cx, cy, r, v, halo) { x, y -> hypot(x - cx, y - cy) - r }

private fun Buf.oval(cx: Double, cy: Double, rx: Double, ry: Double, v: Double, halo: Double = 0.0) =
    solid(cx, cy, max(rx, ry), v, halo) { x, y -> (hypot((x - cx) / rx, (y - cy) / ry) - 1) * min(rx, ry) }

/** An eye, a mouth: a dark cell cut out of a lit face. */
private fun Buf.cut(x: Double, y: Double) = mix(rnd(x), rnd(y), 0.0, 1.0)

/** The outline of an ellipse, dot by dot (a record seen from above the desk). */
private fun Buf.rim(cx: Double, cy: Double, rx: Double, ry: Double, v: Double) {
    val steps = (8 * (rx + ry)).toInt()
    for (i in 0 until steps) {
        val a = 2 * PI * i / steps
        dot(cx + rx * cos(a), cy + ry * sin(a), v)
    }
}

/** A cone of light from ([x0], [y0]) at the angle [a] from straight down, to the floor at [floorY]. */
private fun Buf.beam(x0: Double, y0: Double, a: Double, floorY: Double, v: Double, spread: Double = 0.17) {
    val dx = sin(a)
    val dy = cos(a)
    Grid.each { x, y ->
        if (y > floorY) return@each
        val rx = x - x0
        val ry = y - y0
        val u = rx * dx + ry * dy
        if (u <= 0.6) return@each
        val w = abs(-rx * dy + ry * dx)
        val c = clamp(0.5 + u * spread + 0.5 - w, 0.0, 1.0)
        if (c > 0) put(x, y, v * c * (1.0 - 0.3 * u / 20) * clamp(u - 0.6, 0.0, 1.0))
    }
}

// --- a rock band on a small stage ---------------------------------------------------------------------------------------------

/**
 * A little stage seen from the hall. The drummer behind his kit, a stick down on every beat (the tom, the floor tom, and every
 * fourth beat the crash cymbal, which flashes and wobbles), the bass drum glowing with each beat. The guitarist in front sways
 * and strums; on the eighth beat he crouches, jumps with the guitar raised high and lands on the crash. Two spotlights swing
 * from the rig, crossing on the strong beat in a flash.
 */
private fun band(b: Buf, beat: Double, f: Double) {
    val n = flr(beat)
    val ph = phase(beat)
    val k = kick(beat)
    val g = glide(beat)
    val bar = Math.floorMod(n, 8)
    val flash = if (bar % 4 == 0) k else 0.0
    // the spotlights on the rig: their cones swing, crossing on the stage on the strong beat, and flash
    val swing = 0.34 * cos(PI * g / 2)
    val lamps = listOf(7.0 to swing, 17.0 to -swing)
    for ((lx, a) in lamps) {
        b.pen = if (lx < 12) Ink.MAGENTA else Ink.CYAN
        if (flash > 0.03) b.beam(lx, 3.6, a, 20.5, 0.32 * flash * f, 0.12)
        b.soft(lx + 0.8 * sin(a), 4.4, lx + 7.0 * sin(a) / cos(a), 10.6, (0.35 + 0.4 * flash) * f, 0.0)
    }
    b.pen = Ink.SILVER
    b.soft(4.5, 2.6, 19.5, 2.6, 0.22 * f)
    for ((lx, a) in lamps) b.ink(if (lx < 12) Ink.MAGENTA else Ink.CYAN) { b.disc(lx + 0.7 * sin(a), 3.5, 0.7, (0.6 + 0.4 * flash) * f) }
    // the stage floor, a pool of light where each cone lands
    b.pen = Ink.AMBER
    for (x in 2..22) {
        var pool = 0.0
        for ((lx, a) in lamps) pool = max(pool, clamp(1 - abs(x - (lx + 17.4 * sin(a) / cos(a))) / 2.6, 0.0, 1.0))
        b.put(x, 21, (0.32 + (0.25 + 0.4 * flash) * pool) * f)
    }
    b.pen = Ink.BROWN
    b.soft(4.0, 22.0, 20.0, 22.0, 0.12 * f)
    // the crash cymbal on its stand, hit every fourth beat: it flashes, wobbles and rings out
    val sinceCrash = beat - (n - Math.floorMod(n, 4))
    val crash = exp(-sinceCrash * 2.5)
    val wob = 0.4 * exp(-sinceCrash * 1.6) * sin(sinceCrash * 12)
    val cx = 20.6
    val cy = 9.0
    b.pen = Ink.YELLOW
    b.soft(cx + 0.2, cy + 0.6, 21.0, 20.6, 0.2 * f)
    if (sinceCrash < 0.7) for (i in 0 until 5) {
        val a = -PI * (0.12 + 0.19 * i)
        val r0 = 2.2 + sinceCrash * 3.0
        b.soft(cx + r0 * cos(a), cy + r0 * sin(a), cx + (r0 + 1.0) * cos(a), cy + (r0 + 1.0) * sin(a), 0.75 * (1 - sinceCrash / 0.7) * f)
    }
    b.soft(cx - 2.0 * cos(wob), cy - 2.0 * sin(wob) + 0.3, cx + 2.0 * cos(wob), cy + 2.0 * sin(wob) + 0.3, (0.6 + 0.4 * crash) * f)
    b.dot(cx, cy - 0.4, (0.35 + 0.6 * crash) * f)
    // the drummer behind the kit, nodding on the beat
    val dhy = 7.3 + 0.5 * surge(ph)
    b.pen = Ink.GREEN
    b.limb(14.0, 10.6, 16.4, 10.6, 0.95, 0.55 * f, 0.5)
    b.limb(15.2, 10.0, 15.2, 12.5, 1.2, 0.5 * f)
    b.pen = Ink.SKIN
    b.ball(15.2, dhy, 1.7, 0.8 * f, 0.5)
    // the kit: the bass drum glowing with every beat, the tom on it, the floor tom on its legs
    val tomHit = if (n % 2 != 0) k else 0.0
    val floorHit = if (bar % 4 == 2) k else 0.0
    b.pen = Ink.RED
    b.ball(15.2, 17.2, 3.3, 0.03 * f, 0.8)
    b.ring(15.2, 17.2, 2.9, 0.9, (0.6 + 0.4 * k) * f)
    b.ink(Ink.CREAM) { b.disc(15.2, 17.2, 1.0, (0.15 + 0.6 * k) * f) }
    b.soft(11.2, 13.8, 11.6, 20.6, 0.2 * f)
    b.oval(11.2, 13.2, 1.5, 0.8, (0.6 + 0.4 * tomHit) * f, 0.6)
    b.soft(20.0, 16.2, 19.8, 20.6, 0.2 * f)
    b.oval(20.0, 15.6, 1.4, 0.8, (0.6 + 0.4 * floorHit) * f, 0.6)
    // the sticks, each up high between its hits and down fast on the beat: the left on the tom on odd beats, the right on
    // the floor tom or (every fourth beat) the crash on even ones
    fun stick(shx: Double, restX: Double, odd: Int, target: (Int) -> Pair<Double, Double>, upX: Double) {
        val shy = 10.8
        val m0 = n - Math.floorMod(n - odd, 2)
        val u = (beat - m0) / 2
        val lift = sin(PI * u).pow(0.55)
        val (ax, ay) = target(m0)
        val (bx, by) = target(m0 + 2)
        val e = ease(u)
        val tx = ax + (bx - ax) * e + upX * lift
        val ty = ay + (by - ay) * e - 4.0 * lift
        val high = clamp((13.0 - (ay + (by - ay) * e)) / 3.0, 0.0, 1.0)
        val hx = restX + 0.6 * high * (if (upX < 0) 1.0 else -1.0) - 0.2 * upX * lift
        val hy = 11.6 - 1.4 * lift - 1.4 * high
        b.pen = Ink.SKIN
        b.limb(shx, shy, hx, hy, 0.55, 0.6 * f, 0.3)
        b.pen = Ink.CREAM
        b.soft(hx, hy, tx, ty, 0.95 * f)
        if (u < 0.1) b.disc(tx, ty - 0.2, 0.8, (1 - u / 0.1) * f)
    }
    stick(14.0, 12.4, 1, { 10.4 to 12.6 }, 1.0)
    stick(16.4, 18.0, 0, { m -> if (Math.floorMod(m, 4) == 0) 19.6 to 9.4 else 19.6 to 15.0 }, -1.0)
    // the guitarist: a crouch at the end of the seventh beat, the jump through the eighth, a squash as he lands on the crash
    val dy = when {
        bar == 6 && ph > 0.5 -> 0.8 * ease((ph - 0.5) / 0.5)
        bar == 7 -> 0.8 * (1 - ph).pow(3) - 3.6 * sin(PI * ph)
        bar == 0 && ph < 0.35 -> 0.6 * sin(PI * ph / 0.35)
        else -> 0.0
    }
    val air = if (bar == 7) sin(PI * ph) else 0.0
    val lean = 0.7 * sin(PI * g / 2)
    val hipX = 5.4 + 0.3 * lean
    val hipY = 15.8 + dy
    val chX = 5.4 + lean
    val chY = 10.6 + dy
    val footY = min(20.6, hipY + 4.8 - 1.8 * air)
    b.pen = Ink.BLUE
    b.limb(hipX - 0.5, hipY, 3.3 + 0.8 * air, footY, 0.6, 0.6 * f, 0.3)
    b.limb(hipX + 0.5, hipY, 7.5 - 0.8 * air, footY, 0.6, 0.6 * f, 0.3)
    b.pen = Ink.VIOLET
    b.limb(hipX, hipY, chX, chY + 0.6, 1.1, 0.5 * f)
    b.limb(chX - 1.6, chY, chX + 1.6, chY, 0.85, 0.55 * f)
    val hx = chX + 0.4 * lean
    val hy = chY - 2.9 + 0.4 * surge(ph)
    b.pen = Ink.SKIN
    b.ball(hx, hy, 1.6, 0.8 * f, 0.5)
    // the guitar: the body at his hip, the neck up and out to the left, raised high as he jumps
    val na = -PI + 0.55 + 0.9 * air + 0.05 * lean
    val ndx = cos(na)
    val ndy = sin(na)
    val gx = hipX + 1.4
    val gy = hipY - 1.0
    b.pen = Ink.BROWN
    b.limb(gx + ndx * 1.6, gy + ndy * 1.6, gx + ndx * 6.6, gy + ndy * 6.6, 0.45, 0.75 * f, 0.5)
    b.ball(gx + ndx * 7.2, gy + ndy * 7.2, 0.7, 0.95 * f)
    b.pen = Ink.ORANGE
    b.solid(gx, gy, 3.0, 1.0 * f, 0.6) { x, y -> min(hypot(x - gx, y - gy) - 1.8, hypot(x - gx - ndx * 1.5, y - gy - ndy * 1.5) - 1.3) }
    // the arms: one along the neck, one strumming, down fast on the beat and back up slowly
    val strum = surge(ph)
    b.pen = Ink.SKIN
    b.limb(chX - 1.6, chY + 0.3, gx + ndx * 4.4, gy + ndy * 4.4, 0.5, 0.6 * f, 0.3)
    val sx = gx + 0.6
    val sy = gy - 1.0 + 1.6 * strum
    b.limb(chX + 1.6, chY + 0.3, sx, sy, 0.5, 0.6 * f, 0.3)
    b.pen = Ink.WHITE
    b.dot(sx + 0.7, sy + 0.4, (0.2 + 0.8 * k) * f)
}

/** The five beams of the drop and the lamps of the booth, from the left. */
private val DROP_INKS = intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN, Ink.CYAN, Ink.MAGENTA)

// --- a DJ at the decks ----------------------------------------------------------------------------------------------------------

/**
 * A DJ behind the decks, in dark glasses: two records spinning, a light running round each; headphones on, one cup on his ear,
 * the other pushed back. On every beat he nods and scratches the right record, back and forth (its light runs back too), and
 * the meters on the mixer jump, higher beat by beat. Every eight beats the drop: both hands fly up and beams of light shoot out
 * from behind him, fanning open and fading.
 */
private fun dj(b: Buf, beat: Double, f: Double) {
    val n = flr(beat)
    val ph = phase(beat)
    val g = glide(beat)
    val bar = Math.floorMod(n, 8)
    // the drop: up fast on the eighth beat, held through it, fading over the next
    val age = beat - (n - bar)
    val drop = if (age < 2.0) ease(age / 0.1) * (1 - ease((age - 0.9) / 1.1)) else 0.0
    // the beams behind him, fanning open as they shoot out
    if (drop > 0.02) {
        val reach = 5.5 + 12 * ease(min(age / 0.35, 1.0))
        for (i in 0 until 5) {
            val a = -PI / 2 + (i - 2) * (0.16 + 0.18 * ease(min(age / 0.6, 1.0))) + 0.12 * sin(PI * g)
            b.pen = DROP_INKS[i]
            b.soft(12 + 5.0 * cos(a), 11 + 5.0 * sin(a), 12 + reach * cos(a), 11 + reach * sin(a), 0.75 * drop * f, 0.15 * drop * f)
        }
    }
    // between drops two lasers from the sides of the booth sweep to and fro over his head, crossing, flashing on the beat
    val k = kick(beat)
    for (side in listOf(-1.0, 1.0)) {
        val a = -side * (0.55 + 0.3 * sin(PI * g / 2))
        val x0 = 12 + side * 9.5
        val v = (0.2 + 0.3 * k) * (1 - drop) * f
        if (v > 0.01) b.ink(if (side < 0) Ink.MAGENTA else Ink.CYAN) { b.soft(x0, 13.0, x0 + 16 * sin(a), 13.0 - 16 * cos(a), v, 0.0) }
    }
    // the DJ: shoulders over the desk, a nod on every beat (harder on the drop)
    val nod = (0.6 + 0.5 * drop) * surge(ph)
    val hx = 12.0
    val hy = 8.0 + nod
    b.pen = Ink.VIOLET
    b.oval(12.0, 14.4 + 0.3 * nod, 4.2, 2.6, 0.24 * f)
    b.pen = Ink.SKIN
    b.limb(hx, hy + 2.0, 12.0, 12.2 + 0.3 * nod, 0.8, 0.45 * f)
    b.ball(hx, hy, 2.2, 0.8 * f, 0.6)
    // dark glasses; on the drop his mouth opens
    for (dx in -1..1) b.cut(hx + dx, hy - 0.2)
    if (drop > 0.3) b.cut(hx, hy + 1.4)
    // the headphones: the band over his head, one cup on his ear, the other pushed back
    b.pen = Ink.SILVER
    for (i in 0..10) {
        val a = -PI * (0.1 + 0.08 * i)
        b.dot(hx + 3.1 * cos(a), hy + 0.2 + 3.1 * sin(a), 0.5 * f)
    }
    b.pen = Ink.RED
    b.ball(hx + 2.9, hy - 1.5, 0.8, 0.45 * f, 0.4)
    b.ball(hx - 2.9, hy + 0.4, 1.1, 0.95 * f, 0.5)
    // the records, a light running round each; the right one is scratched on the beat: pulled back, pushed on, spinning along again
    val sq = min(ph / 0.55, 1.0)
    val scratch = -0.3 * sin(2 * PI * sq) * sin(PI * sq)
    val ry = 18.0
    for ((cx, turn) in listOf(5.6 to 0.5 * g, 18.4 to 0.5 * g + 0.37 + scratch)) {
        b.oval(cx, ry, 3.6, 2.9, 0.03 * f, 0.6)
        b.ink(Ink.SILVER) { b.rim(cx, ry, 3.4, 2.7, 0.3 * f) }
        b.pen = if (cx < 12) Ink.PINK else Ink.CYAN
        b.disc(cx, ry, 0.7, 0.7 * f)
        for (j in 0 until 6) {
            val a = 2 * PI * (turn - j * 0.035)
            b.dot(cx + 2.2 * cos(a), ry + 1.75 * sin(a), (1.0 - j * 0.16) * f)
        }
    }
    // the mixer between them: two meters jumping on the beat, higher each beat towards the drop
    val level = 0.35 + 0.55 * (bar + 1) / 8.0
    for ((i, x) in listOf(11, 13).withIndex()) {
        val h = 4.6 * level * (0.5 + 0.5 * surge(phase(beat - i * 0.06))) + 4 * drop
        for (j in 0 until 5) b.ink(if (j < 3) Ink.GREEN else if (j == 3) Ink.YELLOW else Ink.RED) { b.put(x, 21 - j, (0.06 + 0.6 * clamp(h - j, 0.0, 1.0)) * f) }
    }
    // the front of the booth, its strip of lamps chasing on the beat
    b.pen = Ink.VIOLET
    b.soft(4.0, 21.8, 20.0, 21.8, 0.3 * f)
    for (i in 0 until 5) b.ink(DROP_INKS[i]) { b.put(8 + i * 2, 23, (0.1 + 0.6 * (if (Math.floorMod(n, 5) == i) k else 0.0) + 0.4 * drop) * f) }
    // the hands: the left on its record, the right scratching; on the drop both fly up
    val lx = 7.6 + (4.2 - 7.6) * drop
    val ly = 16.4 + (5.4 - 16.4) * drop
    val rx = 16.2 + 5.5 * scratch + (19.8 - 16.2 - 5.5 * scratch) * drop
    val rhy = 16.8 + (5.4 - 16.8) * drop
    b.pen = Ink.VIOLET
    b.limb(9.0, 13.2 + 0.3 * nod, lx, ly, 0.65, 0.55 * f, 0.5)
    b.pen = Ink.SKIN
    b.ball(lx, ly, 0.9, 0.85 * f, 0.4)
    b.pen = Ink.VIOLET
    b.limb(15.0, 13.2 + 0.3 * nod, rx, rhy, 0.65, 0.55 * f, 0.5)
    b.pen = Ink.SKIN
    b.ball(rx, rhy, 0.95, 0.9 * f, 0.4)
}

/** The beams that sweep the hall, from the left. */
private val HALL_BEAMS = intArrayOf(Ink.CYAN, Ink.YELLOW, Ink.PINK)

// --- the hall of a concert, from inside the crowd -------------------------------------------------------------------------------

/**
 * A concert seen from inside the crowd: the stage at the top, the singer a dark figure bouncing against the lit screen, lamps
 * on the rig chasing; the haze over the hall glows with the stage's light, beams sweeping through it. The crowd stands dark
 * against it, heads lit at the edge, bobbing a little after the beat; hands up with phone lights, swaying in a wave that runs
 * left to right, a pulse of light running along the phones on every beat. On the strong beat the stage flashes and lights up
 * the haze; every eight beats confetti bursts out and flutters down, glinting as it turns.
 */
private fun crowd(b: Buf, t: Double, beat: Double, f: Double) {
    val n = flr(beat)
    val ph = phase(beat)
    val k = kick(beat)
    val g = glide(beat)
    val bar = Math.floorMod(n, 8)
    val flash = if (bar % 4 == 0) k else 0.0
    // the glow of the stage over the hall just below it, flaring on the strong beat; beams sweeping out over the hall
    b.pen = Ink.VIOLET
    for (y in 9..11) for (x in 0 until Grid.N) {
        val q = (y - 8) / 4.0
        b.put(x, y, (0.16 * (1 - q) + 0.4 * flash * (1 - q)) * f)
    }
    for (i in 0 until 3) {
        val x0 = 8.0 + i * 4.0
        val a = (x0 - 12) * 0.12 + 0.5 * sin(PI * g / 4 + i * 2.1)
        if (flash > 0.03) b.ink(HALL_BEAMS[i]) { b.soft(x0, 8.8, x0 + 14 * sin(a), 8.8 + 14 * cos(a), 0.7 * flash * f, 0.0) }
    }
    // the stage: the lit screen, the singer a dark figure bouncing on it with the mic, the lamps on the rig chasing, the floor
    b.pen = Ink.MAGENTA
    for (y in 2..7) for (x in 7..17) b.put(x, y, (0.24 + 0.03 * (7 - y) + 0.65 * flash) * f)
    val bounce = 0.6 * surge(ph)
    val sx = 12.0 + 1.5 * sin(PI * g / 4)
    val micUp = 1.6 * surge(ph, 0.2)
    b.solid(sx, 5.0, 3.0, 0.0) { x, y ->
        minOf(hypot(x - sx, y - (3.4 + bounce)) - 1.0, segDist(x, y, sx, 4.8 + bounce, sx, 7.6) - 0.9,
            segDist(x, y, sx + 0.6, 5.2 + bounce, sx + 2.0, 4.6 + bounce - micUp) - 0.45)
    }
    for (i in 0 until 5) b.ink(DROP_INKS[i]) { b.dot(7.0 + i * 2.5, 1.2, (0.4 + 0.6 * (if (Math.floorMod(n, 5) == i) k else 0.0) + 0.5 * flash) * f) }
    b.pen = Ink.VIOLET
    b.soft(3.0, 8.2, 21.0, 8.2, (0.65 + 0.35 * flash) * f)
    // the sea of phone lights held up over the crowd, two rows deep, swaying in a wave from left to right (each a little after
    // the one on its left); the pulse of the beat runs along them from left to right
    for (row in 0..1) {
        val count = if (row == 0) 7 else 6
        for (i in 0 until count) {
            val x0 = (if (row == 0) 2.2 + i * 3.4 else 3.6 + i * 3.6) + 0.8 * (hash(i * 7 + row * 31) - 0.5)
            val sway = (if (row == 0) 0.9 else 1.3) * sin(PI * (g - x0 / 9.0))
            val x = x0 + sway
            val y = (if (row == 0) 11.0 else 14.6) + 0.5 * (hash(i * 3 + row * 17) - 0.5) + (if (row == 0) 0.3 else 0.5) * surge(phase(beat - x0 / 50))
            val run = exp(-((x0 - (ph * 30 - 3)) / 3.0).pow(2))
            val bright = if (row == 0) 0.55 else 0.8
            // the hand and the arm under it, lit by the screen of the phone
            if (row == 1) b.ink(Ink.SKIN) { b.soft(x, y + 0.8, x - sway * 0.6, y + 4.5, 0.32 * f, 0.0) }
            b.pen = if (row == 0) Ink.SKY else Ink.ICE
            if (row == 1) b.disc(x, y, 1.1, 0.3 * run * f)
            b.dot(x, y, (bright + (1 - bright) * run) * f)
        }
    }
    // the people right in front: dark heads and shoulders, their edges lit by the stage, bobbing a little after the beat; one
    // throws a fist up on every beat
    b.pen = Ink.VIOLET
    for (i in 0 until 3) {
        val x = 5.4 + i * 7.0 + 0.6 * (hash(i * 5 + 2) - 0.5)
        val r = 2.5
        val hy = 19.6 + 0.8 * surge(phase(beat - 0.05 - x / 50))
        val edge = (0.65 + 0.35 * flash) * f
        if (i == 1) {
            val up = surge(ph, 0.2)
            val shx = x + r * 1.2
            val shy = hy + r * 1.3
            val tx = shx + 1.2 + 0.4 * sin(PI * g / 2)
            val ty = shy - 5.0 - 2.4 * up
            b.limb(shx, shy, tx, ty, 0.6, 0.0)
            b.soft(shx - 0.5, shy, tx - 0.5, ty, edge * 0.3, edge * 0.8)
            b.ball(tx, ty - 0.5, 0.9, 0.0)
            b.dot(tx - 0.4, ty - 1.2, edge)
        }
        b.solid(x, hy + r * 2.0, r * 3.0, 0.0) { px, py ->
            min(hypot(px - x, py - hy) - r, max((hypot((px - x) / (r * 2.0), (py - hy - r * 2.2) / (r * 1.1)) - 1) * r, -(py - hy - r * 2.2)))
        }
        b.solid(x, 23.0, r * 2.0, 0.0) { px, py -> max(abs(px - x) - r * 2.0, -(py - hy - r * 2.2)) }
        for (s in 0..12) {
            val a = -PI * (0.06 + 0.073 * s)
            b.dot(x + (r - 0.3) * cos(a), hy + (r - 0.3) * sin(a), edge * (0.35 + 0.65 * sin(-a)))
        }
        for (s in 0..6) {
            val a = -PI * (0.12 + 0.127 * s)
            val px = x + (r * 2.0 - 0.3) * cos(a)
            val py = hy + r * 2.2 + (r * 1.1 - 0.3) * sin(a)
            if (hypot(px - x, py - hy) > r + 0.8) b.dot(px, py, edge * 0.5)
        }
    }
    // confetti every eight beats: shot up from both sides of the stage, it spreads over the crowd and flutters down, each
    // piece glinting as it turns
    for (m in listOf(n - bar, n - bar - 8)) {
        val age = beat - m
        if (age < 0 || age > 5) continue
        for (i in 0 until 22) {
            val h1 = hash(m * 31 + i * 7)
            val h2 = hash(m * 17 + i * 3 + 1)
            val side = if (i % 2 == 0) -1.0 else 1.0
            val shot = 1 - exp(-age * 3.5)
            val x = 12 + side * (6.5 - (1 + 12 * h1) * shot) + 0.8 * sin(age * 2.8 + i)
            val y = 8.0 - (4 + 4 * h2) * shot + age * (2.8 + 1.8 * h1)
            if (y > 24 || y < 0) continue
            val spin = t / (90 + 60 * h2) + i * 1.7
            val glint = 0.3 + 0.7 * sin(spin).pow(2)
            b.pen = Ink.any(i)
            b.dot(x, y, glint * min(1.0, age * 10) * clamp((5 - age) * 1.5, 0.0, 1.0) * clamp((24 - y) / 2, 0.0, 1.0) * f)
        }
    }
}
