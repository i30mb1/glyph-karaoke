package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Big pictures, fourth batch (14.12.2026): nature, light and play. Same rules as BigPics.kt: crisp, lit with [shade], one
 * little story in 1.7 s, never more than one flash (photosensitivity: at most three a second anywhere).
 */

internal fun bigPic4(pic: Pic, b: Buf, t: Double): Boolean {
    when (pic) {
        Pic.RAIN -> rainCloud(b, t)
        Pic.SEA -> boat(b, t)
        Pic.SNOW -> flake(b, t)
        Pic.SKY -> bird(b, t)
        Pic.BOLT -> bolt(b, t)
        Pic.FLOWER -> flower(b, t)
        Pic.TREE -> fir(b, t)
        Pic.LIGHT -> bulb(b, t)
        Pic.BOOM -> boom(b, t)
        Pic.BLOOD -> drop(b, t)
        Pic.SMOKE -> cigarette(b, t)
        Pic.INF -> infinity(b, t)
        Pic.WISH -> wishStar(b, t)
        Pic.DISCO -> mirrorBall(b, t)
        Pic.GLOBE -> earth(b, t)
        Pic.RADAR -> scope(b, t)
        Pic.GAME -> gamepad(b, t)
        else -> return false
    }
    return true
}

private fun step(t: Double, ms: Double) = floor(t / ms).toInt()

private fun Buf.wipe(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** A cloud of three puffs at ([cx], [cy]). */
private fun cloud(cx: Double, cy: Double, s: Double = 1.0) =
    Mask().circle(cx - 4 * s, cy + 1, 3.0 * s).circle(cx, cy - 0.5, 4.2 * s).circle(cx + 4.3 * s, cy + 1, 3.2 * s).fill { x, y -> abs(x - cx) <= 7 * s && y in rnd(cy)..rnd(cy + 3.5 * s) }

// --- rain: the cloud pours, a puddle spreads ------------------------------------------------------------------------------

private fun rainCloud(b: Buf, t: Double) {
    val c = cloud(12.0, 6.5, pop(t))
    b.ink(Ink.SILVER) { b.shade(c, 0.55) }
    if (t < 140) return
    val heavy = t > 700
    for (i in 0 until (if (heavy) 9 else 5)) {
        val x = 6 + (i * 5) % 13
        val y = 11 + ((t / 45 + i * 4.3) % 10).toInt()
        b.ink(Ink.CYAN) {
            b.put(x, y, 0.9); b.put(x, y - 1, 0.4)
            if (y == 20) { b.put(x - 1, 19, 0.5); b.put(x + 1, 19, 0.5) } // the splash
        }
    }
    // the puddle grows
    val w = min(8.0, 2 + (t - 140) / 160)
    for (x in rnd(12 - w)..rnd(12 + w)) b.put(x, 21, 0.45)
}

// --- the sea: the boat rides a big wave -----------------------------------------------------------------------------------

private fun boat(b: Buf, t: Double) {
    val run = t / 140
    val swell = if (t in 700.0..1200.0) 2.2 * sin((t - 700) / 500 * PI) else 0.0
    fun surf(x: Int) = 15 - rnd(1.3 * sin(x * 0.5 - run) + swell * cos((x - 12) * 0.25))
    // the water: a bright crest, darker deeper down
    for (x in 0 until 25) { val y0 = surf(x); b.ink(Ink.CYAN) { b.put(x, y0, 0.9) }; for (y in y0 + 1..24) b.put(x, y, if (y - y0 < 2) 0.45 else 0.25) }
    if (t < 140) return
    val by = surf(12) - 1
    val tilt = surf(14) - surf(10) // a cell up or down at the bow
    val hull = Mask().fill { x, y -> y in by - 1..by && abs(x - 12) <= (if (y == by) 3 else 4) }
    val sail = Mask().poly(12.5, by - 2.0, 12.5, by - 10.0, 18.0 + tilt * 0.5, by - 2.0)
    val sail2 = Mask().poly(11.5, by - 3.0, 11.5, by - 8.0, 8.0 + tilt * 0.5, by - 3.0)
    b.wipe(Mask().fill { x, y -> hull[x, y] || hull[x, y - 1] || sail[x, y] || sail2[x, y] })
    b.ink(Ink.BROWN) { b.shade(hull, 0.6, over = true) }
    b.ink(Ink.WHITE) { b.shade(sail, 0.8, over = true) }
    b.ink(Ink.CREAM) { b.shade(sail2, 0.55, over = true) }
    for (y in by - 11..by - 2) b.ink(Ink.BROWN) { b.set(12, y, 0.95) } // the mast
    b.ink(Ink.RED) { b.set(13, by - 11, 0.8) } // the pennant
}

// --- the snowflake: its arms grow, it turns, flakes fall round it ---------------------------------------------------------

private fun flake(b: Buf, t: Double) {
    val grow = clamp((t - 60) / 400, 0.15, 1.0)
    val rot = step(t, 220.0) * PI / 18
    for (k in 0 until 6) {
        val a = rot + k * PI / 3
        val r = 10.0 * grow
        b.line(12, 12, rnd(12 + r * cos(a)), rnd(12 + r * sin(a)), 0.8)
        for (m in doubleArrayOf(0.45, 0.75)) {
            if (r * m < 2) continue
            val mx = 12 + r * m * cos(a)
            val my = 12 + r * m * sin(a)
            val l = r * (1.05 - m) * 0.6
            for (sgn in intArrayOf(-1, 1)) { val ba = a + sgn * PI / 3; b.line(rnd(mx), rnd(my), rnd(mx + l * cos(ba)), rnd(my + l * sin(ba)), 0.6) }
        }
        b.put(rnd(12 + r * cos(a)), rnd(12 + r * sin(a)), 1.0) // the bright tip
    }
    b.shade(Mask().circle(12.0, 12.0, 1.6), 0.9)
    // small flakes drift down round it
    if (t >= 300) for (i in 0 until 5) {
        val x = intArrayOf(2, 21, 5, 19, 12)[i]
        val y = ((t - 300) / 90 + i * 5).toInt() % 26
        if (hypot(x - 12.0, y - 12.0) > 10.5) b.put(x, y, 0.45)
    }
}

// --- the sky: a bird flies through the clouds -----------------------------------------------------------------------------

private val BIRD = arrayOf(
    // wings up, level, down
    intArrayOf(-6, -4, -5, -3, -4, -2, -3, -1, -2, 0, -1, 0, 1, 0, 2, 0, 3, -1, 4, -2, 5, -3, 6, -4),
    intArrayOf(-6, -1, -5, -1, -4, -1, -3, 0, -2, 0, -1, 0, 1, 0, 2, 0, 3, 0, 4, -1, 5, -1, 6, -1),
    intArrayOf(-5, 3, -4, 2, -3, 1, -2, 0, -1, 0, 1, 0, 2, 0, 3, 1, 4, 2, 5, 3),
)

private fun bird(b: Buf, t: Double) {
    // the clouds drift back behind it
    for (j in 0..1) {
        val x = 30 - ((t / 40 + j * 17) % 40)
        b.ink(Ink.SILVER) { b.shade(cloud(x, if (j == 0) 18.0 else 5.0, 0.6), 0.25) }
    }
    val s = pop(t)
    val k = step(t, 110.0) % 4
    val form = BIRD[if (k == 3) 1 else k]
    val y = 12 + (if (k == 0) 1 else 0)
    b.wipe(Mask().rect(4, y - 5, 20, y + 4))
    for (i in 0 until form.size / 2) {
        val x = 12 + rnd(form[i * 2] * s)
        val yy = y + rnd(form[i * 2 + 1] * s)
        b.set(x, yy, 0.85); b.set(x, yy + 1, 0.5)
    }
    // the body and head
    b.shade(Mask().ellipse(12.0, y + 0.5, 1.6 * s, 1.4 * s), 0.85, over = true)
    if (t >= 140) { b.set(12, y - 1, 0.9); b.ink(Ink.AMBER) { b.set(13, y - 1, 0.6) } } // the beak
}

// --- the bolt: it strikes down from a cloud, the sky flashes once ---------------------------------------------------------

private val BOLT_POLY = doubleArrayOf(14.0, 3.0, 7.0, 13.5, 11.5, 13.5, 8.5, 22.0, 18.0, 10.0, 13.0, 10.0, 16.5, 3.0)

private fun bolt(b: Buf, t: Double) {
    // one flash of the whole sky as it strikes
    if (t in 230.0..330.0) Grid.each { x, y -> b.ink(Ink.ICE) { b.put(x, y, 0.35 * (1 - (t - 230) / 100)) } }
    val c = cloud(12.0, 2.0, 0.9)
    // it strikes down in three steps
    val reach = when { t < 100 -> 6; t < 170 -> 13; t < 230 -> 18; else -> 24 }
    val bolt = Mask().poly(*BOLT_POLY).fill { _, _ -> false }
    val all = Mask().poly(*BOLT_POLY)
    for (y in 0 until 25) for (x in 0 until 25) if (all[x, y] && y <= reach) bolt[x, y] = true
    b.shade(bolt, 0.7)
    b.ink(Ink.SILVER) { b.shade(c, 0.35, over = true) }
    // it crackles: a bright edge running down it, sparks where it hits
    if (t >= 230) {
        val y = 4 + step(t - 230, 60.0) % 18
        for (x in 0 until 25) if (bolt[x, y]) b.put(x, y, 1.0)
        if (step(t, 90.0) % 2 == 0) b.ink(Ink.ORANGE) { b.put(7, 21, 0.8); b.put(10, 23, 0.8); b.put(6, 23, 0.5) }
    }
}

// --- the flower: it grows, the bud opens, it sways ------------------------------------------------------------------------

private fun flower(b: Buf, t: Double) {
    val h = min(9, 2 + step(t, 45.0)) // the stem grows a cell at a time
    val sway = if (t > 1000) (if (step(t, 250.0) % 2 == 0) 1 else 0) else 0
    for (y in 22 - h..22) b.ink(Ink.GREEN) { b.set(12 + (if (y < 16) sway else 0), y, 0.6) }
    if (h >= 6) b.ink(Ink.GREEN) { b.shade(Mask().ellipse(9.5, 18.0, 2.2, 1.1), 0.55); b.shade(Mask().ellipse(14.5, 16.5, 2.2, 1.1), 0.55) }
    if (h < 9) return
    val cx = 12.0 + sway
    val cy = 9.0
    val open = clamp((t - 420) / 300, 0.0, 1.0)
    if (open == 0.0) { b.shade(Mask().ellipse(cx, cy + 1, 2.0, 3.0), 0.7); return } // the bud
    // five petals open out round the middle, dark seams between them
    val r = 2.0 + 2.4 * open
    val petals = Mask()
    val seams = Mask()
    for (k in 0 until 5) {
        val a = k * 2 * PI / 5 - PI / 2
        petals.circle(cx + r * cos(a), cy + r * sin(a), 1.6 + 1.0 * open)
        val sa = a + PI / 5
        seams.seg(cx + 1.5 * cos(sa), cy + 1.5 * sin(sa), cx + 7 * cos(sa), cy + 7 * sin(sa), 0.8)
    }
    petals.cut(seams)
    b.shade(petals, 0.62, seams)
    val mid = Mask().circle(cx, cy, 1.9)
    b.wipe(Mask().circle(cx, cy, 2.7))
    b.ink(Ink.YELLOW) { b.shade(mid, 0.95, over = true) }
}

// --- the fir tree: lamps light one by one, the star shines ----------------------------------------------------------------

private val LAMPS = listOf(12 to 7, 10 to 10, 14 to 11, 8 to 14, 12 to 15, 16 to 14, 7 to 18, 11 to 19, 15 to 19, 18 to 18)

/** The colours of the lamps on the fir, one after another. */
private val LAMP_INKS = intArrayOf(Ink.RED, Ink.YELLOW, Ink.CYAN, Ink.MAGENTA, Ink.ORANGE)

private fun fir(b: Buf, t: Double) {
    val s = pop(t)
    val tree = Mask()
        .poly(12.0, 21 - 17 * s, 12 - 4.5 * s, 21 - 11 * s, 12 + 4.5 * s, 21 - 11 * s)
        .poly(12.0, 21 - 14 * s, 12 - 6.5 * s, 21 - 6 * s, 12 + 6.5 * s, 21 - 6 * s)
        .poly(12.0, 21 - 10 * s, 12 - 8.5 * s, 21 - 1 * s, 12 + 8.5 * s, 21 - 1 * s)
    val trunk = Mask().rect(11, 21, 13, 22)
    b.ink(Ink.BROWN) { b.shade(trunk, 0.4) }
    val lamps = Mask()
    if (t >= 140) for ((x, y) in LAMPS) lamps[x, y] = true
    tree.cut(lamps)
    b.shade(tree, 0.45, lamps)
    if (t < 140) return
    val lit = min(LAMPS.size, step(t - 140, 80.0))
    for ((i, p) in LAMPS.withIndex()) b.ink(LAMP_INKS[i % LAMP_INKS.size]) { b.put(p.first, p.second, if (i < lit) (if ((i + step(t, 300.0)) % 3 == 0) 0.6 else 1.0) else 0.0) }
    // the star on top
    b.ink(Ink.YELLOW) { b.plus(12, 3, if (lit >= LAMPS.size) 1.0 else 0.5) }
}

// --- the bulb: it switches on, rays turn round it -------------------------------------------------------------------------

private fun bulb(b: Buf, t: Double) {
    val s = pop(t)
    val on = t >= 450
    val glass = Mask().circle(12.0, 11.5, 6.2 * s).poly(12 - 3.5 * s, 15.0, 12 + 3.5 * s, 15.0, 12 + 2.5 * s, 18.0, 12 - 2.5 * s, 18.0)
    val filament = Mask().cells(10, 13, 11, 12, 12, 13, 13, 12, 14, 13).rect(10, 14, 10, 16).rect(14, 14, 14, 16)
    if (!on) {
        // off: dark glass, only its edge and the filament catch some light
        for (y in 0 until 25) for (x in 0 until 25) if (glass[x, y] && !(glass[x - 1, y] && glass[x + 1, y] && glass[x, y - 1] && glass[x, y + 1])) b.ink(Ink.ICE) { b.put(x, y, 0.35) }
        if (t >= 140) for (i in filament.m.indices) if (filament.m[i]) b.ink(Ink.ORANGE) { b.put(i % 25, i / 25, 0.3) }
    } else {
        glass.cut(filament)
        b.shade(glass, 0.8, filament)
        for (i in filament.m.indices) if (filament.m[i]) b.ink(Ink.ORANGE) { b.set(i % 25, i / 25, 1.0) }
        // rays round it, turning a notch at a time
        val r0 = 8.5
        val turn = step(t - 450, 200.0) * PI / 16
        for (k in 0 until 8) {
            val a = k * PI / 4 + turn
            if (sin(a) > 0.6) continue // none down through the base
            b.line(rnd(12 + r0 * cos(a)), rnd(11.5 + r0 * sin(a)), rnd(12 + 11.0 * cos(a)), rnd(11.5 + 11.0 * sin(a)), 0.7)
        }
    }
    // the screw base: lit rings and dark grooves
    for (y in 19..22) for (x in 9..15) if (abs(x - 12) <= (if (y == 22) 2 else 3)) b.ink(Ink.SILVER) { b.put(x, y, if (y % 2 == 0) 0.65 else 0.3) }
    b.ink(Ink.SILVER) { b.put(12, 23, 0.5) }
}

// --- boom: a burst flares, rings out, leaves smoke ------------------------------------------------------------------------

private fun boom(b: Buf, t: Double) {
    // the burst: a spiky star, three forms growing, then shrinking into smoke
    val size = when { t < 60 -> 0.35; t < 120 -> 0.7; t < 450 -> 1.0; t < 600 -> 0.75; else -> 0.0 }
    if (size > 0) {
        val n = 12
        val pts = DoubleArray(n * 4)
        for (i in 0 until n * 2) {
            val a = i * PI / n + 0.2
            val r = (if (i % 2 == 0) 11.5 else 6.0) * size * (if (i % 4 == 0) 1.0 else 0.85)
            pts[i * 2] = 12 + r * cos(a); pts[i * 2 + 1] = 12 + r * sin(a)
        }
        val burst = Mask().poly(*pts)
        val core = Mask().circle(12.0, 12.0, 4.0 * size)
        b.shade(burst, 0.6)
        b.ink(Ink.YELLOW) { b.shade(core, 1.0, over = true) }
    }
    // the shock ring runs out
    if (t in 120.0..700.0) { val r = 6 + (t - 120) / 580 * 8; Grid.each { x, y -> if (abs(hypot(x - 12.0, y - 12.0) - r) < 0.55) b.ink(Ink.AMBER) { b.put(x, y, 0.7 * (1 - (t - 120) / 580)) } } }
    // then puffs of smoke, swelling and fading
    if (t >= 450) for (k in 0 until 5) {
        val a = k * 2 * PI / 5 + 0.6
        val q = clamp((t - 450) / 1100, 0.0, 1.0)
        val r = 3 + 4 * q
        b.ink(Ink.SILVER) { b.shade(Mask().circle(12 + r * cos(a), 12 + r * sin(a), 2.2 + 1.4 * q), 0.45 * (1 - q * 0.7)) }
    }
}

// --- blood: a drop falls and splashes -------------------------------------------------------------------------------------

private fun dropMask(cx: Double, cy: Double, s: Double) = Mask().circle(cx, cy + 2.5 * s, 4.6 * s).poly(cx - 4.2 * s, cy + 1.2 * s, cx, cy - 7.5 * s, cx + 4.2 * s, cy + 1.2 * s)

private fun drop(b: Buf, t: Double) {
    if (t < 650) {
        // it hangs, swells and falls
        val y = if (t < 250) 9.0 else 9.0 + (t - 250) / 400 * 6
        val d = dropMask(12.0, y, if (t < 250) 0.8 + t / 1250 else 1.0)
        b.shade(d, 0.65)
        b.ink(Ink.WHITE) { b.put(10, rnd(y + 1), 0.95) } // the shine
        return
    }
    // it lands: a puddle spreading, a crown of drops thrown up and falling back
    val q = (t - 650) / 1050
    val w = 4 + 6 * min(1.0, q * 3)
    b.shade(Mask().ellipse(12.0, 20.5, w, 1.6), 0.6)
    for (k in 0 until 5) {
        val a = PI + (k + 0.5) * PI / 5
        val p = min(1.0, q * 2)
        val x = 12 + (4 + 4 * p) * cos(a)
        val y = 19 + 8 * sin(a) * sin(p * PI)
        if (q < 0.5) b.shade(Mask().circle(x, y, 0.9), 0.8)
    }
}

// --- smoke: a cigarette glows, smoke curls up -----------------------------------------------------------------------------

private fun cigarette(b: Buf, t: Double) {
    val s = pop(t)
    val paper = Mask().rect(rnd(13 - 7 * s), 18, rnd(13 + 4 * s), 19)
    val filter = Mask().rect(rnd(13 - 7 * s), 18, rnd(13 - 4 * s), 19)
    b.ink(Ink.WHITE) { b.shade(paper, 0.75) }
    b.ink(Ink.ORANGE) { b.shade(filter, 0.4, over = true) }
    if (t < 140) return
    // the ember breathes
    val glow = 0.7 + 0.3 * sin(t / 160)
    b.ink(Ink.RED) { b.set(rnd(13 + 4 * s) + 1, 18, glow); b.set(rnd(13 + 4 * s) + 1, 19, glow * 0.8) }
    // the smoke: puffs leaving the ember, curling as they rise, swelling and thinning
    val field = DoubleArray(625)
    val ex = 18.0
    for (k in 0..24) {
        val born = (step(t, 90.0) - k) * 90.0
        val age = (t - born) / 1000
        if (age < 0 || age > 2.0 || born < 0) continue
        val q = age / 2.0
        val x = ex + 2.6 * q * sin(age * 4 + k * 0.3) - q * 3
        val y = 17 - age * 9
        val r = 0.8 + 1.6 * q
        for (yy in max(0, (y - 3 * r).toInt())..min(24, (y + 3 * r).toInt())) for (xx in max(0, (x - 3 * r).toInt())..min(24, (x + 3 * r).toInt())) {
            val d2 = (xx - x) * (xx - x) + (yy - y) * (yy - y)
            field[yy * 25 + xx] += (1 - q) * kotlin.math.exp(-d2 / (r * r))
        }
    }
    for (i in field.indices) if (field[i] > 0.35) b.put(i % 25, i / 25, min(0.45, 0.15 + 0.2 * field[i]))
}

// --- infinity: a tube, a light running round it ---------------------------------------------------------------------------

private fun infinity(b: Buf, t: Double) {
    val s = pop(t)
    fun at(a: Double): Pair<Double, Double> { val sn = sin(a); val c = cos(a); val k = 1 + sn * sn; return (12 + 10.0 * s * c / k) to (12 + 13.0 * s * sn * c / k) }
    val tube = Mask()
    var a = 0.0
    while (a < 2 * PI) { val (x, y) = at(a); tube.circle(x, y, 1.25); a += 0.05 }
    b.shade(tube, 0.5)
    if (t < 140) return
    // the light runs round it for ever, a bright head and a tail
    val head = (t - 140) / 900 * 2 * PI
    for (j in 0 until 12) {
        val (x, y) = at(head - j * 0.1)
        b.ink(Ink.WHITE) { b.put(rnd(x), rnd(y), 1.0 - j * 0.06) }
    }
}

// --- wish: a comet with a long streaming tail crosses the whole sky (a big star here was the same picture as "star") ---------

private fun wishStar(b: Buf, t: Double) {
    // it comes in fast, sails slowly through the middle, and is gone
    val q = if (t < 350) 0.42 * ease(t / 350) else 0.42 + 0.2 * (t - 350) / 1350
    val hx = 30 - 36 * q
    val hy = -5 + 32 * q
    // the tail: streams that waver, thinner and dimmer the farther from the head
    val ux = 0.747
    val uy = -0.664
    Grid.each { x, y ->
        val dx = x - hx
        val dy = y - hy
        val along = dx * ux + dy * uy
        val off = -dx * uy + dy * ux + 0.8 * sin(along * 0.5 - t / 90)
        val w = 3.4 + along * 0.14
        if (along < 0 || along > 24 || abs(off) > w) return@each
        val stream = 0.5 + 0.5 * cos(off * 2.6)
        if (stream > 0.45) b.ink(if (along < 7) Ink.YELLOW else if (along < 14) Ink.AMBER else Ink.ORANGE) { b.put(x, y, (0.95 - along / 28) * stream) }
    }
    b.ink(Ink.WHITE) { b.disc(hx, hy, 3.3, 1.0) }
    b.ink(Ink.SKY) { for ((i, p) in listOf(4 to 5, 20 to 19, 10 to 23, 1 to 12).withIndex()) b.put(p.first, p.second, 0.35 + 0.35 * sin(t / 160 + i * 1.7)) }
}

// --- the mirror ball: it turns, spots of light sweep round ----------------------------------------------------------------

private fun mirrorBall(b: Buf, t: Double) {
    val s = pop(t)
    val r = 7.0 * s
    val turn = step(t, 120.0)
    for (y in 0..3) b.ink(Ink.SILVER) { b.put(12, y, 0.5) } // the string
    // the spots it throws, sweeping round the room
    if (t >= 140) for (k in 0 until 7) {
        val a = k * 2 * PI / 7 + turn * 0.18
        val d = 9.8 + (k % 3) * 0.6
        val x = rnd(12 + d * cos(a))
        val y = rnd(12 + d * sin(a))
        b.ink(Ink.any(k)) { b.put(x, y, 0.8); b.put(x + 1, y, 0.8); b.put(x, y + 1, 0.8); b.put(x + 1, y + 1, 0.8) }
    }
    // the ball: rows of mirrors, each a cell, lit by where they face and glinting as it turns; a pink lamp on its left, a blue
    // one on its right
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 11.0
        if (hypot(dx, dy) > r + 0.5) return@each
        val lam = clamp((-0.5 * dx - 0.85 * dy) / r * 0.5 + 0.55, 0.15, 1.0)
        val tile = ((x + turn) / 2 + y / 2) % 2 == 0
        var v = lam * (if (tile) 0.85 else 0.55)
        if (hash(x * 7 + y * 13 + turn * 31) > 0.93) v = 1.0
        b.ink(if (dx < -0.35 * r) Ink.PINK else if (dx > 0.35 * r) Ink.CYAN else Ink.WHITE) { b.set(x, y, v) }
    }
}

// --- the Earth: it turns, lit from one side -------------------------------------------------------------------------------

private fun earth(b: Buf, t: Double) {
    val r = 9.6 * pop(t)
    val rot = t / 900 * PI // half a turn over the picture, smooth (the land moves a cell at a time)
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val d = hypot(dx, dy)
        if (d > r + 0.4) return@each
        val dd = min(d, r - 0.01)
        val nz = sqrt(r * r - dd * dd) / r
        val nx = dx / r
        val ny = dy / r
        val lat = asin(clamp(-ny, -1.0, 1.0))
        val lon = atan2(nx, nz) + rot
        val land = sin(2 * lon + 1.3 * sin(3 * lat)) + 0.8 * sin(3 * lon - 2 * lat + 2) + 0.5 * cos(5 * lon + 4 * lat) > 0.3
        val lam = clamp(-0.55 * nx - 0.6 * ny + 0.6 * nz, 0.0, 1.0)
        val lit = 0.3 + 0.7 * lam
        val v = when { abs(lat) > 1.3 -> 0.8 * lit; land -> lit; else -> 0.08 + 0.14 * lam }
        val rgb = if (abs(lat) > 1.3) Ink.WHITE else if (land) Ink.GREEN else if (d > r - 0.6) Ink.SKY else Ink.BLUE
        b.ink(rgb) { b.put(x, y, if (d > r - 0.6) max(v, 0.35) else v) } // the rim of air
    }
}

// --- the radar: the beam sweeps, a contact lights up ----------------------------------------------------------------------

private fun scope(b: Buf, t: Double) {
    val a0 = t / 1000 * 2 * PI - PI / 2
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val d = hypot(dx, dy)
        if (d > 11.5) return@each
        val behind = ((a0 - atan2(dy, dx)) % (2 * PI) + 2 * PI) % (2 * PI)
        var v = if (behind < 1.2) 0.45 * (1 - behind / 1.2) else 0.0
        if (abs(d - 5.5) < 0.5 || abs(d - 10.5) < 0.5 || (x == 12 || y == 12)) v = max(v, 0.15)
        if (v > 0) b.put(x, y, v)
    }
    b.line(12, 12, rnd(12 + 11 * cos(a0)), rnd(12 + 11 * sin(a0)), 1.0)
    // the contacts: lit as the beam passes, fading after
    for ((cx, cy) in listOf(17 to 7, 7 to 15, 15 to 17)) {
        val behind = ((a0 - atan2(cy - 12.0, cx - 12.0)) % (2 * PI) + 2 * PI) % (2 * PI)
        val v = if (t < 140) 0.0 else 1 - behind / (2 * PI)
        if (v > 0.2) b.ink(Ink.AMBER) { b.shade(Mask().circle(cx.toDouble(), cy.toDouble(), 1.2), v, over = true) }
    }
}

// --- the game: a gamepad, its buttons pressed in turn ---------------------------------------------------------------------

private fun gamepad(b: Buf, t: Double) {
    val s = pop(t)
    val pad = Mask().ellipse(12 - 6.0 * s, 12.0, 4.8 * s, 5.0 * s).ellipse(12 + 6.0 * s, 12.0, 4.8 * s, 5.0 * s).rect(rnd(12 - 6 * s), rnd(12 - 4.5 * s), rnd(12 + 6 * s), rnd(12 + 3 * s))
    val holes = Mask()
    if (t >= 140) {
        holes.rect(5, 11, 9, 11).rect(7, 9, 7, 13) // the cross
        holes.circle(16.0, 10.0, 1.0).circle(18.5, 12.5, 1.0) // the buttons
        holes.cells(11, 14, 13, 14) // select, start
    }
    pad.cut(holes)
    b.shade(pad, 0.55, holes)
    if (t < 140) return
    // pressed in turn: left, up on the cross, then A, B, A
    val k = step(t - 140, 220.0) % 5
    val press = when (k) { 0 -> listOf(5 to 11, 6 to 11); 1 -> listOf(7 to 9, 7 to 10); 2 -> listOf(16 to 10, 15 to 10, 17 to 10, 16 to 9, 16 to 11); 3 -> listOf(18 to 12, 19 to 12, 18 to 13, 19 to 13, 18 to 11); else -> listOf(16 to 10, 15 to 10, 17 to 10, 16 to 9, 16 to 11) }
    b.ink(when (k) { 0, 1 -> Ink.WHITE; 3 -> Ink.CYAN; else -> Ink.RED }) { for ((x, y) in press) if (holes[x, y]) b.put(x, y, 1.0) }
}
