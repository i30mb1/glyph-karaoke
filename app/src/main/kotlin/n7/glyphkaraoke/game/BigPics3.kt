package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * Big pictures, third batch (14.12.2026): things. Same rules as BigPics.kt: crisp, lit with [shade], dark details cut out,
 * one little story in 1.7 s.
 */

internal fun bigPic3(pic: Pic, b: Buf, t: Double): Boolean {
    when (pic) {
        Pic.CLOCK -> clock(b, t)
        Pic.PHONE -> phone(b, t)
        Pic.CAMERA -> camera(b, t)
        Pic.COFFEE -> coffee(b, t)
        Pic.GLASS -> cocktail(b, t)
        Pic.GIFT -> gift(b, t)
        Pic.MAIL -> mail(b, t)
        Pic.DICE -> dice(b, t)
        Pic.MONEY -> coin(b, t)
        Pic.GEM -> gem(b, t)
        Pic.CROWN -> crown(b, t)
        Pic.HOME -> home(b, t)
        Pic.CAR -> car(b, t)
        Pic.PLANE -> plane(b, t)
        Pic.ROCKET -> rocket(b, t)
        else -> return false
    }
    return true
}

private fun tick(t: Double, ms: Double) = floor(t / ms).toInt()

/** Cells of [m] drawn dark: clears them (a hole in something lit behind). */
private fun Buf.clear(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

// --- the clock: the hands race round, then it rings -----------------------------------------------------------------------

private fun clock(b: Buf, t: Double) {
    val ring = t in 1150.0..1500.0
    val dx = if (ring && tick(t, 50.0) % 2 == 0) 1 else if (ring) -1 else 0
    val face = Mask().circle(12.0 + dx, 12.5, 9.4 * pop(t))
    val holes = Mask()
    if (t >= 140) {
        for (i in 0 until 12) { val a = i * PI / 6; holes[rnd(12 + dx + 7.6 * cos(a)), rnd(12.5 + 7.6 * sin(a))] = true }
        // the hands, dark on the lit face: the minute hand round in a second, the hour hand a step
        val m = -PI / 2 + min(12, tick(t - 140, 85.0)) * PI / 6
        val h = -PI / 2 + PI / 3 + (if (t > 1160) PI / 6 else 0.0)
        holes.add(Mask().seg(12.0 + dx, 12.5, 12 + dx + 6.4 * cos(m), 12.5 + 6.4 * sin(m), 1.2))
        holes.add(Mask().seg(12.0 + dx, 12.5, 12 + dx + 4.0 * cos(h), 12.5 + 4.0 * sin(h), 1.6))
    }
    face.cut(holes)
    b.shade(face, 0.55, holes)
    if (t >= 140) b.ink(Ink.RED) { b.put(12 + dx, 12, 0.9) } // the pin
    // ringing: the bells on top shake
    if (t >= 140) for (s in intArrayOf(-1, 1)) {
        val bell = Mask().circle(12 + s * 6.5 + dx + (if (ring) s else 0), 3.0 - (if (ring) 1 else 0), 1.8)
        b.clear(Mask().circle(12 + s * 6.5 + dx + (if (ring) s else 0), 3.0 - (if (ring) 1 else 0), 2.8))
        b.ink(Ink.RED) { b.shade(bell, 0.75) }
    }
}

// --- the phone: it buzzes, then a heart on its screen ---------------------------------------------------------------------

private fun phone(b: Buf, t: Double) {
    val buzz = t in 250.0..950.0
    val dx = if (buzz) (if (tick(t, 45.0) % 2 == 0) 1 else -1) else 0
    val s = pop(t)
    val body = Mask().fill { x, y -> abs(x - 12 - dx) <= rnd(5.5 * s) && abs(y - 12) <= rnd(10.0 * s) }
    for (cx in intArrayOf(12 + dx - rnd(5.5 * s), 12 + dx + rnd(5.5 * s))) for (cy in intArrayOf(12 - rnd(10.0 * s), 12 + rnd(10.0 * s))) body[cx, cy] = false
    b.ink(Ink.SILVER) { b.shade(body, 0.4) }
    if (t < 140) return
    // the screen, lit, with the camera dot above it
    val screen = Mask().rect(8 + dx, 4, 16 + dx, 19)
    val holes = Mask()
    holes[12 + dx, 2] = true
    if (t >= 1000) { // a heart on the screen, cut dark
        holes.fill { x, y -> val px = (x - 12 - dx) / 3.2; val py = -(y - 11.5) / 3.2; Math.pow(px * px + py * py - 1, 3.0) - px * px * py * py * py <= 0 }
    } else if (buzz) holes.circle(12.0 + dx, 10.0, 2.2).add(Mask().ellipse(12.0 + dx, 16.0, 3.4, 1.6)) // who is calling
    screen.cut(holes)
    b.clear(holes)
    b.ink(if (t >= 1000) Ink.PINK else Ink.CYAN) { b.shade(screen, 0.8, holes, over = true) }
    // the buzz: little arcs at its sides
    if (buzz) for (s2 in intArrayOf(-1, 1)) for (y in 9..15) if (abs(y - 12) <= 2 || (tick(t, 90.0) % 2 == 0 && abs(y - 12) <= 3)) b.ink(Ink.YELLOW) { b.put(12 + s2 * 9 + dx, y, 0.6) }
}

// --- the camera: click, the flash lights everything -----------------------------------------------------------------------

private fun camera(b: Buf, t: Double) {
    val s = pop(t)
    val body = Mask().fill { x, y -> abs(x - 12) <= rnd(9.0 * s) && y >= rnd(13.5 - 5.5 * s) && y <= rnd(13.5 + 5.5 * s) }
    body.rect(6, rnd(13.5 - 5.5 * s) - 2, 10, rnd(13.5 - 5.5 * s) - 1)
    val click = t in 700.0..800.0
    val lens = Mask().circle(12.0, 14.0, 4.6)
    body.cut(lens)
    b.shade(body, 0.5, lens)
    if (t < 140) return
    // the lens: a glass ring, the shutter closing to a dot on the click
    val glass = Mask().circle(12.0, 14.0, 3.6).cut(Mask().circle(12.0, 14.0, if (click) 0.8 else 2.0))
    b.ink(Ink.CYAN) { b.shade(glass, 0.75) }
    b.ink(Ink.WHITE) { b.put(10, 12, 1.0) } // its shine
    b.ink(Ink.YELLOW) { b.put(18, 10, if (t in 700.0..900.0) 1.0 else 0.5) } // the flash bulb
    // the flash: the whole disc lit, fading
    if (t >= 700) {
        val f = 1 - (t - 700) / 350
        if (f > 0) Grid.each { x, y -> b.ink(Ink.WHITE) { b.put(x, y, 0.95 * f) } }
    }
}

// --- the coffee: steam curls up -------------------------------------------------------------------------------------------

private fun coffee(b: Buf, t: Double) {
    val s = pop(t)
    val cup = Mask().fill { x, y -> y in rnd(18 - 7 * s)..18 && abs(x - 10.5) <= 5.5 * s - (if (y >= 17) y - 16 else 0) }
    val handle = Mask().fill { x, y -> x >= 16 && abs(hypot(x - 16.0, y - 14.0) - 2.6) < 0.8 }
    val saucer = Mask().ellipse(11.0, 20.0, 9.0 * s, 1.4)
    b.ink(Ink.CREAM) { b.shade(saucer, 0.4) }
    b.shade(handle, 0.55)
    val holes = Mask()
    if (t >= 140) for (x in 6..15) holes[x, rnd(18 - 7 * s)] = true // the dark coffee at the brim
    cup.cut(holes)
    b.shade(cup, 0.65, holes)
    if (t < 200) return
    // two curls of steam rising and swaying, growing taller
    val grow = min(1.0, (t - 200) / 600)
    for ((i, bx) in doubleArrayOf(8.0, 13.0).withIndex()) {
        val topY = 9 - rnd(7 * grow)
        for (y in topY..9) {
            val x = rnd(bx + 0.9 * sin((y + t / 110 + i * 0.7) * 0.8))
            b.ink(Ink.ICE) { b.put(x, y, 0.25 + 0.4 * (y - topY + 1) / (10.0 - topY)) }
        }
    }
}

// --- the cocktail: an olive drops in --------------------------------------------------------------------------------------

private fun cocktail(b: Buf, t: Double) {
    val s = pop(t)
    val bowl = Mask().poly(12 - 9.0 * s, 5.0, 12 + 9.0 * s, 5.0, 12.0, 5 + 9.0 * s)
    val drink = Mask().fill { x, y -> bowl[x, y] && y >= 7 }
    val glassEdge = Mask().fill { x, y -> bowl[x, y] && y < 7 }
    b.ink(Ink.ICE) { b.shade(glassEdge, 0.3) }
    val splash = t in 700.0..900.0
    b.shade(drink, 0.62)
    b.ink(Ink.ICE) { b.shade(Mask().rect(12, rnd(5 + 9.0 * s), 12, 20).rect(8, 21, 16, 21), 0.55) } // the stem and the foot
    if (t < 140) return
    // the olive falls in and bobs; drops splash up
    val y = if (t < 700) -2 + (t - 300) / 400 * 11 else 9.0 + (if (tick(t, 160.0) % 2 == 0) 0 else 1)
    if (t >= 300) {
        val olive = Mask().circle(13.0, y, 1.6)
        b.clear(Mask().circle(13.0, y, 2.4))
        b.ink(Ink.GREEN) { b.shade(olive, 0.9, over = true) }
        b.ink(Ink.CREAM) { b.line(13, rnd(y) - 2, 15, rnd(y) - 5, 0.5) } // the pick
    }
    if (splash) { val q = (t - 700) / 200; b.put(9, 6 - rnd(q * 3), 0.8 * (1 - q)); b.put(17, 6 - rnd(q * 3), 0.8 * (1 - q)) }
}

// --- the gift: it shakes, the lid pops, light pours out -------------------------------------------------------------------

private fun gift(b: Buf, t: Double) {
    val s = pop(t)
    val shake = t in 250.0..700.0
    val dx = if (shake) (if (tick(t, 75.0) % 2 == 0) 1 else -1) else 0
    val open = t >= 800
    val lift = if (!open) 0 else min(4, 1 + tick(t - 800, 60.0))
    val box = Mask().fill { x, y -> abs(x - 12 - dx) <= rnd(7.0 * s) && y in rnd(21 - 9 * s)..21 }
    val top = rnd(21 - 9 * s)
    val lid = Mask().fill { x, y -> abs(x - 12 - dx) <= rnd(8.0 * s) && y in top - 3 - lift..top - 1 - lift }
    // the light from inside once it is open
    if (open) for (k in -3..3) b.ink(Ink.CREAM) { b.line(12 + dx + k, top - 1, 12 + dx + k * 3, top - 9, 0.35) }
    b.shade(box, 0.55)
    b.shade(lid, 0.7, over = true)
    if (t < 140) return
    // the ribbon, bright, down the middle of both; the bow on the lid
    for (y in top - 3 - lift..21) if (box[12 + dx, y] || lid[12 + dx, y]) b.ink(Ink.YELLOW) { b.set(12 + dx, y, 1.0) }
    val by = top - 4 - lift
    for ((x, y) in listOf(-3 to -1, -2 to -2, -1 to -1, 1 to -1, 2 to -2, 3 to -1, -2 to 0, 2 to 0, 0 to 0)) b.ink(Ink.YELLOW) { b.set(12 + dx + x, by + y, 0.9) }
}

// --- the letter: the envelope opens, the letter slides out ----------------------------------------------------------------

private fun mail(b: Buf, t: Double) {
    val s = pop(t)
    val x0 = rnd(12 - 9 * s)
    val x1 = rnd(12 + 9 * s)
    val y0 = rnd(14 - 6 * s)
    val y1 = rnd(14 + 6 * s)
    val open = t >= 600
    // open, the flap stands up behind the letter
    if (open) b.ink(Ink.SKIN) { b.shade(Mask().poly(x0 - 0.4, y0 + 2.4, x1 + 0.4, y0 + 2.4, 12.0, y0 - 3.5), 0.45) }
    // the letter rises out once it is open
    if (open) {
        val up = min(7, tick(t - 650, 70.0).coerceAtLeast(0))
        val paper = Mask().rect(x0 + 3, y0 + 2 - up, x1 - 3, y0 + 8 - up)
        val lines = Mask()
        for (k in 0..2) for (x in x0 + 5..x1 - 5 - (if (k == 2) 4 else 0)) lines[x, y0 + 4 - up + k * 2] = true
        paper.cut(lines)
        b.clear(paper)
        b.ink(Ink.WHITE) { b.shade(paper, 0.85, lines, over = true) }
    }
    val env = Mask().rect(x0, y0 + 2, x1, y1)
    val holes = Mask()
    if (t >= 140) { // the folds, dark lines from the corners
        holes.add(Mask().seg(x0.toDouble(), y1.toDouble(), 12.0, 14.5, 0.9)).add(Mask().seg(x1.toDouble(), y1.toDouble(), 12.0, 14.5, 0.9))
    }
    env.cut(holes)
    b.clear(env)
    b.clear(holes)
    b.ink(Ink.SKIN) { b.shade(env, 0.55, holes, over = true) }
    // shut, the flap is a V down over the front, with a dark edge round it
    if (!open) {
        b.clear(Mask().poly(x0 - 1.0, y0 + 1.0, x1 + 1.0, y0 + 1.0, 12.0, y0 + 9.4))
        b.ink(Ink.SKIN) { b.shade(Mask().poly(x0 - 0.4, y0 + 1.6, x1 + 0.4, y0 + 1.6, 12.0, y0 + 8.0), 0.72, over = true) }
    }
}

// --- the die: it tumbles and lands on six ---------------------------------------------------------------------------------

private val PIPS = arrayOf(
    intArrayOf(0, 0),
    intArrayOf(-1, -1, 1, 1),
    intArrayOf(-1, -1, 0, 0, 1, 1),
    intArrayOf(-1, -1, 1, -1, -1, 1, 1, 1),
    intArrayOf(-1, -1, 1, -1, 0, 0, -1, 1, 1, 1),
    intArrayOf(-1, -1, 1, -1, -1, 0, 1, 0, -1, 1, 1, 1),
)

private fun dice(b: Buf, t: Double) {
    // it rolls in place: a full turn and a quarter, slowing down to a stop; a new face at every quarter turn, six at the
    // last. Turning about its middle, it never hops aside (it jerked when it did) and never kicks back.
    val q = clamp(t / 900, 0.0, 1.0)
    val ease = 1 - (1 - q) * (1 - q) * (1 - q)
    val ang = if (ease > 0.985) 0.0 else (1 - ease) * 5 * PI / 2
    val quarter = floor(ang / (PI / 2) + 0.5).toInt()
    val face = if (quarter == 0) 5 else (quarter * 7 + 2) % 6
    // 17 cells across, the pips 5 apart and 3 wide: at rest all six are the same, two lit cells between them (on a smaller die
    // the middle ones came out bigger and each column ran together)
    val size = min(1.0, pop(t))
    val r = 8.4 * size
    val c = cos(ang)
    val sn = sin(ang)
    fun rot(x: Double, y: Double) = doubleArrayOf(12 + x * c - y * sn, 12 + x * sn + y * c)
    // the body: a square with its corners rounded off, turned
    val pts = ArrayList<Double>()
    for (k in 0 until 4) {
        val ca = intArrayOf(1, -1, -1, 1)[k].toDouble()
        val cb = intArrayOf(1, 1, -1, -1)[k].toDouble()
        for ((px, py) in listOf((ca * r) to (cb * (r - 1.4)), (ca * (r - 1.4)) to (cb * r)).let { if (k % 2 == 0) it else it.reversed() }) {
            val p = rot(px, py); pts += p[0]; pts += p[1]
        }
    }
    val die = Mask().poly(*pts.toDoubleArray())
    val holes = Mask()
    if (t >= 140) {
        val p = PIPS[face]
        for (i in 0 until p.size / 2) { val at = rot(p[i * 2] * 5 * size, p[i * 2 + 1] * 5 * size); holes.circle(at[0], at[1], 1.45 * size) }
    }
    die.cut(holes)
    b.shade(die, 0.62, holes)
}

// --- the coin: it spins and lands face up with a gleam --------------------------------------------------------------------

private fun coin(b: Buf, t: Double) {
    val spin = t < 950
    val rx = if (spin) max(1.0, 9.0 * abs(cos(tick(t, 60.0) * PI / 7))) else 9.0
    val coin = Mask().ellipse(12.0, 12.0, rx, 9.4)
    val holes = Mask()
    if (rx > 6.5 && t >= 140) {
        val tmp = Buf()
        Font.draw(tmp, "\$", 10, 9, 1.0)
        for (i in tmp.a.indices) if (tmp.a[i] > 0) holes.m[i] = true
        holes.add(Mask().fill { x, y -> abs(((x - 12) / rx).let { it * it } + ((y - 12) / 9.4).let { it * it } - 0.62) < 0.08 })
    }
    coin.cut(holes)
    b.ink(Ink.AMBER) { b.shade(coin, 0.62, holes) }
    if (!spin) { val g = (t - 950) / 400; if (g in 0.0..1.0) Grid.each { x, y -> if (coin[x, y] && abs((x + y) / 48.0 - g) < 0.04) b.ink(Ink.CREAM) { b.put(x, y, 1.0) } } }
}

// --- the gem: cut facets, a sparkle -----------------------------------------------------------------------------------

private fun gem(b: Buf, t: Double) {
    val s = pop(t)
    val top = rnd(12 - 7 * s)
    val mid = top + rnd(3 * s)
    val tip = rnd(12 + 9 * s)
    val hw = 9.0 * s
    Grid.each { x, y ->
        val dx = x - 12.0
        val v: Double
        val rgb: Int
        if (y in top..mid) {
            val w = hw - (mid - y) * 1.0
            if (abs(dx) > w) return@each
            // the crown: the table in the middle, a facet each side
            v = if (abs(dx) < w * 0.45) 0.95 else if (dx < 0) 0.75 else 0.5
            rgb = if (abs(dx) < w * 0.45) Ink.ICE else if (dx < 0) Ink.CYAN else Ink.BLUE
        } else if (y in mid + 1..tip) {
            val w = hw * (tip - y) / (tip - mid).toDouble()
            if (abs(dx) > w + 0.3) return@each
            // the pavilion: four long facets meeting at the tip
            val q = dx / (w + 0.5)
            v = when { q < -0.5 -> 0.8; q < 0 -> 0.55; q < 0.5 -> 0.7; else -> 0.4 }
            rgb = when { q < -0.5 -> Ink.ICE; q < 0.5 -> Ink.CYAN; else -> Ink.BLUE }
        } else return@each
        b.ink(rgb) { b.put(x, y, v) }
    }
    if (t < 140) return
    // the girdle line between crown and pavilion, and a sparkle that flares by turns at two corners
    for (x in rnd(12 - hw)..rnd(12 + hw)) b.ink(Ink.ICE) { b.put(x, mid, 1.0) }
    val k = tick(t, 380.0) % 3
    if (k < 2) b.ink(Ink.WHITE) { b.plus(if (k == 0) 7 else 17, if (k == 0) top else mid - 1, 1.0) }
}

// --- the crown: it drops on, the jewels glint in turn ---------------------------------------------------------------------

private fun crown(b: Buf, t: Double) {
    // it drops from above and lands with a bounce
    val dy = when { t < 120 -> -9; t < 220 -> -4; t < 300 -> 1; else -> 0 }
    val band = Mask().rect(4, 16 + dy, 20, 20 + dy)
    val points = Mask().poly(4.0, 16.5 + dy, 4.0, 8.0 + dy, 8.5, 13.0 + dy, 12.0, 5.0 + dy, 15.5, 13.0 + dy, 20.0, 8.0 + dy, 20.0, 16.5 + dy)
    val body = band.add(points)
    val jewels = Mask().circle(8.0, 18.0 + dy, 1.1).circle(12.0, 18.0 + dy, 1.4).circle(16.0, 18.0 + dy, 1.1)
    body.cut(jewels)
    b.shade(body, 0.6, jewels)
    // the balls on the tips, and the jewels glinting one after another
    for ((x, y) in listOf(4 to 7, 12 to 4, 20 to 7)) b.ink(Ink.CREAM) { b.put(x, y + dy, 0.9) }
    val k = if (t < 400) -1 else tick(t - 400, 250.0) % 4
    for ((i, x) in intArrayOf(8, 12, 16).withIndex()) {
        val lit = i == k
        for (yy in 17..19) for (xx in x - 1..x + 1) if (jewels[xx, yy + dy]) b.ink(if (i == 1) Ink.RED else Ink.CYAN) { b.put(xx, yy + dy, if (lit) 1.0 else 0.3) }
    }
}

// --- home: the light comes on, smoke from the chimney ---------------------------------------------------------------------

private fun home(b: Buf, t: Double) {
    val s = pop(t)
    val walls = Mask().rect(rnd(12 - 6 * s), rnd(21 - 8 * s), rnd(12 + 6 * s), 21)
    val roof = Mask().poly(12 - 8.6 * s, 13.5 - 0.4 * (1 - s), 12.0, 21 - 17.5 * s, 12 + 8.6 * s, 13.5 - 0.4 * (1 - s))
    val chimney = Mask().rect(15, 5, 16, 9)
    val holes = Mask()
    val lightOn = t >= 500
    if (t >= 140) { holes.rect(11, 16, 13, 21); holes.rect(7, 15, 9, 17); holes.rect(15, 15, 17, 17) }
    walls.cut(holes)
    if (t >= 140) b.ink(Ink.BROWN) { b.shade(chimney, 0.45) }
    b.ink(Ink.CREAM) { b.shade(walls, 0.5, holes) }
    b.clear(roof)
    b.ink(Ink.RED) { b.shade(roof, 0.66, over = true) }
    if (t < 140) return
    // the windows light up warm; a knob on the door
    if (lightOn) b.ink(Ink.YELLOW) { for (y in 15..17) { for (x in 7..9) b.put(x, y, 0.95); for (x in 15..17) b.put(x, y, 0.95) } }
    b.put(12, 18, 0.5)
    // smoke puffs from the chimney, drifting up and away
    if (t >= 600) for (j in 0..2) {
        val q = ((t - 600) / 500 + j / 3.0) % 1.0
        b.ink(Ink.SILVER) { b.disc(15.5 + q * 3, 3.5 - q * 4 + 1, 0.6 + q * 0.6, 0.45 * (1 - q)) }
    }
}

// --- the car: it idles, the road runs under it ----------------------------------------------------------------------------

private fun car(b: Buf, t: Double) {
    val s = pop(t)
    val bob = if (tick(t, 120.0) % 2 == 0) 0 else 1
    // the road: dashes running back under it
    val run = tick(t, 45.0)
    for (x in 0 until 25) if ((x + run) % 6 < 3) b.ink(Ink.SILVER) { b.put(x, 22, 0.4) }
    val body = Mask().rect(rnd(12 - 9.5 * s), 13 + bob, rnd(12 + 9.5 * s), 17 + bob)
        .poly(6.0, 13.5 + bob, 8.5, 8.0 + bob, 15.5, 8.0 + bob, 18.5, 13.5 + bob)
    val holes = Mask()
    if (t >= 140) { holes.poly(8.0, 13.0 + bob, 9.5, 9.5 + bob, 11.5, 9.5 + bob, 11.5, 13.0 + bob); holes.poly(13.0, 13.0 + bob, 13.0, 9.5 + bob, 15.0, 9.5 + bob, 17.0, 13.0 + bob) }
    body.cut(holes)
    b.shade(body, 0.6, holes)
    if (t < 140) return
    // the wheels: dark tyres with a lit hub whose spoke turns
    for (wx in intArrayOf(7, 17)) {
        val tyre = Mask().circle(wx.toDouble(), 18.5, 2.4)
        b.clear(Mask().circle(wx.toDouble(), 18.5, 3.2))
        b.ink(Ink.SILVER) {
            b.shade(tyre, 0.35, over = true)
            val a = run * PI / 4
            b.set(wx, 18, 0.9)
            b.set(rnd(wx + 1.3 * cos(a)), rnd(18.5 + 1.3 * sin(a)), 0.75)
        }
    }
    b.ink(Ink.YELLOW) { b.put(21, 14 + bob, 1.0) }; b.ink(Ink.ORANGE) { b.put(3, 14 + bob, 0.6) } // the head and tail lamps
}

// --- the plane: it flies up through the clouds ----------------------------------------------------------------------------

private fun plane(b: Buf, t: Double) {
    // clouds stream down past it
    for (j in 0..2) {
        val y = ((t / 18 + j * 11) % 34) - 6
        val x = doubleArrayOf(4.0, 19.0, 9.0)[j]
        b.shade(Mask().circle(x, y, 2.0).circle(x + 2.5, y + 0.8, 1.6).circle(x - 2.4, y + 0.9, 1.4), 0.25)
    }
    val s = pop(t)
    val bank = if (t >= 700 && t < 1100) 1 else 0 // it dips a wing
    val plane = Mask().ellipse(12.0, 12.0, 1.6, 9.5 * s)
        .poly(12.0, 9.0, 12 - 10.5 * s, 14.0 + bank, 12 - 10.5 * s, 15.5 + bank, 12.0, 13.5, 12 + 10.5 * s, 15.5 - bank, 12 + 10.5 * s, 14.0 - bank)
        .poly(12.0, 18.0, 12 - 4.0 * s, 21.0, 12 + 4.0 * s, 21.0)
    b.clear(Mask().fill { x, y -> plane[x, y] || plane[x - 1, y] || plane[x + 1, y] || plane[x, y - 1] || plane[x, y + 1] })
    b.ink(Ink.WHITE) { b.shade(plane, 0.7, over = true) }
    b.tint(Ink.RED) { x, y -> plane[x, y] && y >= 18 } // the tail
    if (t >= 140) b.ink(Ink.CYAN) { b.set(12, 5, 0.3); b.set(12, 6, 0.3) } // the cockpit window
    if (t >= 140 && tick(t, 300.0) % 2 == 0) { b.ink(Ink.RED) { b.set(rnd(12 - 10.5 * s), 15 + bank, 1.0) }; b.ink(Ink.GREEN) { b.set(rnd(12 + 10.5 * s), 15 - bank, 1.0) } } // wing lights
}

// --- the rocket: it shakes on the pad and lifts off -----------------------------------------------------------------------

private fun rocket(b: Buf, t: Double) {
    val shaking = t < 600
    val dx = if (shaking && t > 140) (if (tick(t, 50.0) % 2 == 0) 1 else 0) else 0
    // it rises a cell every 90 ms once it lifts off, from low to high
    val dy = if (shaking) 4 else 4 - min(8, tick(t - 600, 110.0))
    val x = 12 + dx
    val body = Mask().fill { xx, yy -> abs(xx - x) <= 2 && yy in 6 + dy..16 + dy }
        .poly(x - 2.5, 6.5 + dy, x.toDouble(), 1.0 + dy, x + 2.5, 6.5 + dy)
        .poly(x - 2.5, 12.0 + dy, x - 5.5, 17.5 + dy, x - 2.5, 16.5 + dy)
        .poly(x + 2.5, 12.0 + dy, x + 5.5, 17.5 + dy, x + 2.5, 16.5 + dy)
    val window = Mask().circle(x.toDouble(), 9.0 + dy, 1.2)
    body.cut(window)
    b.shade(body, 0.62, window)
    b.tint(Ink.RED) { xx, yy -> body[xx, yy] && (yy <= 5 + dy || abs(xx - x) > 2) } // the nose and the fins
    b.ink(Ink.CYAN) { b.put(x - 1, 8 + dy, 0.9) }
    // the flame under it, flickering between two forms, longer once it flies; smoke on the pad
    val long = !shaking
    val f = tick(t, 70.0) % 2 == 0
    val len = (if (long) 5 else 2) + (if (f) 1 else 0)
    for (j in 1..len) for (k in -1..1) if (abs(k) <= (if (j < len - 1) 1 else 0)) b.ink(if (j <= 2) Ink.YELLOW else Ink.ORANGE) { b.put(x + k, 16 + dy + j, if (j <= 2) 1.0 else 0.6) }
    if (t > 140) for (j in 0..2) { val q = ((t / 400) + j / 3.0) % 1; if (dy >= 2 || !shaking) b.disc(12 + (j - 1) * (2 + q * 4), 22.0 - q, 0.8 + q, 0.3 * (1 - q)) }
}
