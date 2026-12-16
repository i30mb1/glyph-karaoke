package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * The big pictures after a line, redrawn the way Glyph Pet draws its heroes (14.12.2026, the owner: "with the words the
 * pictures are fun, but one flat pixel picture on the whole matrix looks poor"):
 *
 * - crisp, cell for cell: no blur, no fractional positions; smaller is a smaller form, not a shrunk one;
 * - lit like a solid thing ([shade]): brighter toward the light (upper left), a lit rim on that side, a dim one opposite,
 *   sharp corners dimmed, so a round body reads round;
 * - a face where it fits: eyes and mouths are dark cells cut out of a lit body;
 * - a little story in its 1.7 s: it pops in, does one thing, settles; nothing loose round it that is not part of the scene.
 *
 * Fire stays as it is (the owner: it is fine already). The prototype (engine.js) still draws the old flat ones: these are the app's own and the parity tests skip them ([OWN_PICS]).
 */

/** The small pictures round a word the app draws its own way (their first look): the parity test skips them as it does [OWN_PICS]. */
internal val OWN_DECOS: Set<Pic> = setOf(Pic.DICE)

/** The pictures the app draws its own way (their first look); the rest still as the prototype draws them. */
internal val OWN_PICS: Set<Pic> = setOf(
    Pic.HEART, Pic.SMILE, Pic.EYES, Pic.MOON, Pic.NOTE, Pic.STAR, Pic.SUN,
    Pic.CAT, Pic.DOG, Pic.GHOST, Pic.SKULL, Pic.DEVIL, Pic.ANGEL, Pic.BROKEN, Pic.SAD, Pic.ALONE, Pic.LIPS, Pic.BFLY, Pic.EAR,
    Pic.CLOCK, Pic.PHONE, Pic.CAMERA, Pic.COFFEE, Pic.GLASS, Pic.GIFT, Pic.MAIL, Pic.DICE, Pic.MONEY, Pic.GEM, Pic.CROWN, Pic.HOME,
    Pic.CAR, Pic.PLANE, Pic.ROCKET,
    Pic.RAIN, Pic.SEA, Pic.SNOW, Pic.SKY, Pic.BOLT, Pic.FLOWER, Pic.TREE, Pic.LIGHT, Pic.BOOM, Pic.BLOOD, Pic.SMOKE, Pic.INF,
    Pic.WISH, Pic.DISCO, Pic.GLOBE, Pic.RADAR, Pic.GAME,
    Pic.THINK, Pic.HAND, Pic.CITY, Pic.FRIEND,
    Pic.GIRL, Pic.BOY, Pic.PEOPLE, Pic.SORRY, Pic.BELIEVE, Pic.NAME, Pic.VOICE, Pic.WINDOW, Pic.ROOM, Pic.WOUND, Pic.STEPS, Pic.MOVIE, Pic.PAST, Pic.RAINBOW, Pic.AUTUMN,
    Pic.KISS, Pic.HUG, Pic.RING, Pic.MISS, Pic.BABY, Pic.MOM, Pic.FEEL,
    Pic.SAY,
)

/** A set of cells: the body of a picture, or the holes cut in it. */
internal class Mask {
    val m = BooleanArray(Grid.N * Grid.N)
    operator fun get(x: Int, y: Int) = x in 0 until Grid.N && y in 0 until Grid.N && m[y * Grid.N + x]
    operator fun set(x: Int, y: Int, on: Boolean) { if (x in 0 until Grid.N && y in 0 until Grid.N) m[y * Grid.N + x] = on }
    fun fill(fn: (Int, Int) -> Boolean): Mask { for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (fn(x, y)) m[y * Grid.N + x] = true; return this }
    fun cut(o: Mask): Mask { for (i in m.indices) if (o.m[i]) m[i] = false; return this }
    fun cut(x: Int, y: Int): Mask { set(x, y, false); return this }
    fun add(o: Mask): Mask { for (i in m.indices) if (o.m[i]) m[i] = true; return this }
    /** [fill] for a shape within ([x0], [y0])..([x1], [y1]): the rest of the matrix is not asked. */
    private inline fun fillIn(x0: Double, y0: Double, x1: Double, y1: Double, fn: (Int, Int) -> Boolean): Mask {
        for (y in max(0, floor(y0).toInt())..min(Grid.N - 1, ceil(y1).toInt())) for (x in max(0, floor(x0).toInt())..min(Grid.N - 1, ceil(x1).toInt())) if (fn(x, y)) m[y * Grid.N + x] = true
        return this
    }
    fun circle(cx: Double, cy: Double, r: Double) = fillIn(cx - r, cy - r, cx + r, cy + r) { x, y -> hypot(x - cx, y - cy) <= r }
    fun ellipse(cx: Double, cy: Double, rx: Double, ry: Double) = fillIn(cx - abs(rx), cy - abs(ry), cx + abs(rx), cy + abs(ry)) { x, y -> ((x - cx) / rx).pow(2) + ((y - cy) / ry).pow(2) <= 1 }
    fun rect(x0: Int, y0: Int, x1: Int, y1: Int): Mask { for (y in y0..y1) for (x in x0..x1) set(x, y, true); return this }
    fun poly(vararg p: Double): Mask {
        val pts = Array(p.size / 2) { doubleArrayOf(p[it * 2], p[it * 2 + 1]) }
        return fill { x, y -> inside(x.toDouble(), y.toDouble(), pts) }
    }
    /** A stroke from one point to another, [w] cells wide. */
    fun seg(x0: Double, y0: Double, x1: Double, y1: Double, w: Double = 1.0) = fillIn(min(x0, x1) - w / 2, min(y0, y1) - w / 2, max(x0, x1) + w / 2, max(y0, y1) + w / 2) { x, y ->
        val dx = x1 - x0
        val dy = y1 - y0
        val q = clamp(((x - x0) * dx + (y - y0) * dy) / (dx * dx + dy * dy + 1e-9), 0.0, 1.0)
        hypot(x - (x0 + dx * q), y - (y0 + dy * q)) <= w / 2
    }
    fun cells(vararg c: Int): Mask { for (i in 0 until c.size / 2) set(c[i * 2], c[i * 2 + 1], true); return this }
    fun shift(dx: Int, dy: Int): Mask { val o = Mask(); for (i in m.indices) if (m[i]) o[i % Grid.N + dx, i / Grid.N + dy] = true; return o }
    fun has(x: Int, y: Int) = get(x, y)
}

internal fun mask(fn: (Int, Int) -> Boolean) = Mask().fill(fn)

private const val LX = -0.5
private const val LY = -0.866

/**
 * Lights the [body] as a solid thing, [base] its brightness: brighter toward the light, a lit rim on the side facing it and
 * a dim rim on the far side, sharp outer corners dimmed. [holes] (eyes, a mouth) are cut out but do not count as outside,
 * so a face does not get a rim round each eye. Drawn over what is there ([over]: replaces it, for a thing in front).
 */
internal fun Buf.shade(body: Mask, base: Double, holes: Mask? = null, over: Boolean = false) {
    var sx = 0.0
    var sy = 0.0
    var n = 0
    for (i in body.m.indices) if (body.m[i]) { sx += i % Grid.N; sy += i / Grid.N; n++ }
    if (n == 0) return
    val cx = sx / n
    val cy = sy / n
    var r = 1.0
    for (i in body.m.indices) if (body.m[i]) r = max(r, hypot(i % Grid.N - cx, i / Grid.N - cy))
    fun inside(x: Int, y: Int) = body[x, y] || (holes?.get(x, y) ?: false)
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) {
        if (!body[x, y] || (holes?.get(x, y) ?: false)) continue
        var v = base * (1 + 0.35 * ((x - cx) * LX + (y - cy) * LY) / r)
        var nx = 0
        var ny = 0
        var outs = 0
        for ((dx, dy) in D4) if (!inside(x + dx, y + dy)) { nx += dx; ny += dy; outs++ }
        if (outs > 0) {
            val l = hypot(nx.toDouble(), ny.toDouble())
            val facing = if (l > 0) (nx * LX + ny * LY) / l else 0.0
            v *= if (facing > 0.35) 1.3 else if (facing < -0.35) 0.75 else 0.9
            if (outs >= 2 && l > 1) v = max(base * 0.4, v * 0.6)
        }
        v = clamp(v, base * 0.4, min(1.0, base * 1.65))
        if (over) set(x, y, v) else put(x, y, v)
    }
}

private val D4 = arrayOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)

/** Puts [v] at a cell whatever was there (a thing in front of another). */
internal fun Buf.set(x: Int, y: Int, v: Double) {
    if (x < 0 || y < 0 || x >= Grid.N || y >= Grid.N) return
    val i = y * Grid.N + x
    if (Grid.VIS[i]) { a[i] = clamp(v, 0.0, 1.0).toFloat(); c[i] = pen }
}

/** Pops in as a small form, overshoots, settles: the size factor at [t] ms, in steps (whole forms, never in-between). */
internal fun pop(t: Double) = when {
    t < 70 -> 0.45
    t < 140 -> 0.8
    t < 220 -> 1.12
    else -> 1.0
}

/** Draws [pic]'s own big picture at [t] ms of [d]; false when the app has none (the prototype's is drawn instead). */
internal fun bigPic(pic: Pic, b: Buf, t: Double, d: Double, dim: (Double) -> Double): Boolean {
    if (pic !in OWN_PICS) return false
    val tmp = Buf(b.pen)
    when (pic) {
        Pic.HEART -> heart(tmp, t)
        Pic.SMILE -> smiley(tmp, t)
        Pic.EYES -> eyes(tmp, t)
        Pic.MOON -> moon(tmp, t)
        Pic.NOTE -> notes(tmp, t)
        Pic.STAR -> star(tmp, t)
        Pic.SUN -> sun(tmp, t)
        else -> if (!bigPic2(pic, tmp, t) && !bigPic3(pic, tmp, t) && !bigPic4(pic, tmp, t) && !bigPic5(pic, tmp, t) && !bigPic6(pic, tmp, t) && !bigPic7(pic, tmp, t) && !bigPic8(pic, tmp, t)) return false
    }
    b.lay(tmp, dim)
    return true
}

/** The shine on something red: nearly white, a little warm. */
internal const val SHINE = 0xFFE0DC

// --- the heart: beats twice, a wave out of each beat ------------------------------------------------------------------------

private fun heartMask(s: Double, cx: Double = 12.0, cy: Double = 12.75) = mask { x, y ->
    val px = (x - cx) / s
    val py = -(y - cy) / s
    (px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0
}

/** Lub-dub, twice: a bigger heart on each beat with a ring of light running out of it; a shine on its upper left. */
private fun heart(b: Buf, t: Double) {
    val beats = doubleArrayOf(380.0, 1080.0)
    var s = 6.6 * pop(t)
    for (bt in beats) {
        if (t in bt..bt + 110) s = 7.5
        else if (t in bt + 190..bt + 270) s = 7.1
    }
    b.shade(heartMask(s), 0.62)
    // the shine: two cells on the upper left lobe
    if (t >= 140) {
        val gx = rnd(12 - 0.52 * s)
        val gy = rnd(12.75 - 0.42 * s)
        b.ink(SHINE) { b.put(gx, gy, 1.0); b.put(gx + 1, gy - 1, 0.85) }
    }
    // a ring runs out to the rim from each beat
    for (bt in beats) {
        val age = (t - bt) / 450
        if (age < 0 || age >= 1) continue
        val r = 9.5 + age * 4
        b.ink(Ink.PINK) { Grid.each { x, y -> if (abs(hypot(x - 12.0, y - 12.5) - r) < 0.5) b.put(x, y, 0.4 * (1 - age)) } }
    }
}

// --- the smiley: pops up, winks, grins ------------------------------------------------------------------------------------

private fun smiley(b: Buf, t: Double) {
    val r = 9.6 * pop(t)
    val face = mask { x, y -> hypot(x - 12.0, y - 12.0) <= r }
    val holes = Mask()
    if (t >= 140) {
        val wink = t in 800.0..1150.0
        val grin = t >= 800
        // eyes: 2 wide, 3 tall; the right one shut in a wink (a little arch)
        for (y in 7..9) { holes[8, y] = true; holes[9, y] = true }
        if (wink) { holes[14, 9] = true; holes[15, 8] = true; holes[16, 8] = true; holes[17, 9] = true }
        else for (y in 7..9) { holes[15, y] = true; holes[16, y] = true }
        // the mouth: a smile, opening wide into a grin
        Grid.each { x, y ->
            val d = hypot(x - 12.0, y - 11.0)
            if (y >= 14 && (if (grin) d <= 6.2 else d in 5.0..6.2)) holes[x, y] = true
        }
        // the tongue in the grin
        if (grin) b.ink(Ink.RED) { for (x in 11..13) b.put(x, 17, 0.45) }
    }
    face.cut(holes)
    b.shade(face, 0.6, holes)
}

// --- the eyes: look left, look right, blink, look at you ------------------------------------------------------------------

private fun eyes(b: Buf, t: Double) {
    val r = 4.8 * pop(t)
    val (lx, ly) = when {
        t < 450 -> 0.0 to 0.0
        t < 800 -> -1.0 to 0.0
        t < 1150 -> 1.0 to 0.0
        else -> 0.0 to 0.3
    }
    val blink = t in 1150.0..1290.0
    for (cx in doubleArrayOf(7.0, 17.0)) {
        if (blink) { // shut: a lid, a lit line with lashes down
            b.ink(Ink.SKIN) {
                for (x in rnd(cx - r)..rnd(cx + r)) b.put(x, 12, 0.85)
                b.put(rnd(cx - 2), 13, 0.5); b.put(rnd(cx), 13, 0.5); b.put(rnd(cx + 2), 13, 0.5)
            }
            continue
        }
        val ball = mask { x, y -> hypot(x - cx, y - 12.0) <= r }
        val pupil = mask { x, y -> hypot(x - (cx + lx * 1.9), y - (12.0 + ly * 1.9)) <= 1.75 }
        ball.cut(pupil)
        b.ink(Ink.WHITE) { b.shade(ball, 0.62, pupil) }
        // the iris: a blue ring round the pupil
        b.tint(Ink.BLUE) { x, y -> ball[x, y] && hypot(x - (cx + lx * 1.9), y - (12.0 + ly * 1.9)) <= 2.9 }
        // the catchlight: one lit cell in the pupil, toward the light
        if (t >= 140) b.ink(Ink.WHITE) { b.put(rnd(cx + lx * 1.9 - 0.6), rnd(12.0 + ly * 1.9 - 0.6), 0.9) }
    }
}

// --- the moon: craters, a cloud drifting past -----------------------------------------------------------------------------

/** The dents of the moon, browner than its light. */
internal const val CRATER = 0xE0B070

private fun moon(b: Buf, t: Double) {
    val s = pop(t)
    val r = 9.3 * s
    val body = mask { x, y -> hypot(x - 12.0, y - 12.0) <= r && hypot(x - (12 + 4.6 * s), y - (12 - 3.6 * s)) > 8.0 * s }
    b.shade(body, 0.6)
    // craters: a darker dent each, where the crescent has room
    if (t >= 140) for ((x, y) in listOf(6 to 13, 7 to 17, 10 to 19, 5 to 9)) if (body[x, y] && body[x + 1, y]) {
        b.ink(CRATER) { b.set(x, y, 0.3); b.set(x + 1, y, 0.38) }
    }
    // two stars that belong to the night, twinkling slowly in turn
    if (t >= 220) {
        val tw = (t / 400) % 2 < 1
        b.ink(Ink.YELLOW) {
            b.plus(19, 16, if (tw) 0.6 else 0.25)
            b.plus(20, 9, if (tw) 0.25 else 0.6)
        }
    }
    // a little cloud drifts in front, a cell at a time
    if (t >= 300) {
        val cx = 26 - floor((t - 300) / 55)
        val cloud = mask { x, y -> hypot(x - cx, y - 18.0) <= 2.2 || hypot(x - (cx + 3), y - 17.0) <= 2.8 || hypot(x - (cx + 6), y - 18.5) <= 2.0 }
        // it hides what is behind it, with a dark edge a cell wide so it stands apart from the moon
        for (y in 0 until 25) for (x in 0 until 25) {
            if (cloud[x, y] || cloud[x - 1, y] || cloud[x + 1, y] || cloud[x, y - 1] || cloud[x, y + 1]) b.set(x, y, 0.0)
        }
        b.ink(Ink.SKY) { b.shade(cloud, 0.75, over = true) }
    }
}

// --- two notes hopping in turn --------------------------------------------------------------------------------------------

/** One eighth note at ([hx], [hy]) (its head), squashed on landing: a tilted oval head, a stem and a flag. */
private fun note(b: Buf, hx: Int, hy: Int, squash: Boolean) {
    val rx = if (squash) 3.1 else 2.8
    val ry = if (squash) 1.9 else 2.1
    val body = mask { x, y ->
        val dx = x - hx.toDouble()
        val dy = y - hy.toDouble()
        val u = dx * 0.92 + dy * 0.38
        val w = -dx * 0.38 + dy * 0.92
        (u / rx).pow(2) + (w / ry).pow(2) <= 1
    }
    val top = hy - (if (squash) 11 else 12)
    for (y in top..hy - 1) { body[hx + 2, y] = true; body[hx + 3, y] = true } // the stem, two cells
    // the flag: two cells thick, curling down from the top
    for ((i, dx) in intArrayOf(2, 3, 4, 4, 4, 3).withIndex()) { body[hx + 2 + dx, top + i] = true; body[hx + 2 + dx - 1, top + i] = true }
    b.shade(body, 0.65)
}

/** Two notes hop in turn, squashing as they land, as if dancing to the song. */
private fun notes(b: Buf, t: Double) {
    if (t < 140) { note(b, 10, 18, true); return } // it pops up from one note
    for ((i, x0) in intArrayOf(5, 15).withIndex()) {
        val ph = ((t - 140 + i * 280) % 560) / 560 // a hop every 560 ms, the two in turn
        val up = if (ph < 0.75) sin(ph / 0.75 * PI) else 0.0
        val y = (if (i == 0) 19 else 17) - rnd(up * 3)
        b.ink(if (i == 0) Ink.VIOLET else Ink.PINK) { note(b, x0, y, ph >= 0.75) }
    }
}

// --- the star: flips in, a gleam runs across it ---------------------------------------------------------------------------

/** A faceted five-pointed star: each arm lit on the side toward the light, dark on the other, as if cut from glass. */
private fun star(b: Buf, t: Double) {
    val s = pop(t)
    // it flips in: small and upside down first, then upright (whole forms, each one centred)
    val rot = -PI / 2 + (if (t < 140) PI / 5 else 0.0)
    val ro = 11.2 * s
    val ri = 4.5 * s
    val cy = 12.8
    val pts = Array(10) { i ->
        val r = if (i % 2 == 0) ro else ri
        val a = rot + i * PI / 5
        doubleArrayOf(12 + r * cos(a), cy + r * sin(a))
    }
    val gleam = (t - 650) / 500 // a bright band crossing from the upper left to the lower right
    Grid.each { x, y ->
        if (!inside(x.toDouble(), y.toDouble(), pts)) return@each
        val a = atan2(y - cy, x - 12.0) - rot
        val arm = Math.round(a / (2 * PI / 5)) * (2 * PI / 5) + rot // the axis of the nearest arm
        val side = sin(atan2(y - cy, x - 12.0) - arm) // which half of the arm
        val face = arm + (if (side > 0) PI / 2 else -PI / 2)
        val lit = cos(face) * LX + sin(face) * LY
        var v = 0.52 + 0.4 * clamp(lit * 1.6, 0.0, 1.0)
        if (hypot(x - 12.0, y - cy) < 1.3) v = 1.0
        var rgb = if (lit > 0) Ink.YELLOW else Ink.AMBER // gold in the light, darker gold on the far side of an arm
        if (gleam in 0.0..1.0 && abs((x + y) / 48.0 - gleam) < 0.045) { v = min(1.0, v + 0.35); rgb = Ink.CREAM }
        b.ink(rgb) { b.put(x, y, v) }
    }
}

/** Is ([x], [y]) inside the polygon [p]? */
internal fun inside(x: Double, y: Double, p: Array<DoubleArray>): Boolean {
    var c = false
    var j = p.size - 1
    for (i in p.indices) {
        if ((p[i][1] > y) != (p[j][1] > y) && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) c = !c
        j = i
    }
    return c
}

// --- the sun: a happy face, rays turning ----------------------------------------------------------------------------------

private fun sun(b: Buf, t: Double) {
    val r = 6.6 * pop(t)
    val face = mask { x, y -> hypot(x - 12.0, y - 12.0) <= r }
    val holes = Mask()
    if (t >= 220) {
        // happy shut eyes, little arches, and a smile
        for ((x, y) in listOf(8 to 11, 9 to 10, 10 to 11, 14 to 11, 15 to 10, 16 to 11, 9 to 14, 10 to 15, 11 to 16, 12 to 16, 13 to 16, 14 to 15, 15 to 14)) holes[x, y] = true
    }
    face.cut(holes)
    b.shade(face, 0.7, holes)
    if (t < 140) return
    // twelve rays, long and short by turns, stepping round a notch every 250 ms and trading lengths
    val step = floor((t - 140) / 250).toInt()
    for (i in 0 until 12) {
        val a = i * PI / 6 + step * PI / 24
        val long = (i + step) % 2 == 0
        val r0 = r + 1.8
        val r1 = if (long) 11.2 else 9.6
        b.ink(Ink.ORANGE) { b.line(rnd(12 + r0 * cos(a)), rnd(12 + r0 * sin(a)), rnd(12 + r1 * cos(a)), rnd(12 + r1 * sin(a)), if (long) 0.85 else 0.55) }
    }
}
