package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * The other looks of the five most shown big pictures (heart, note, moon, eyes, smiley; a song deals them in turn), drawn
 * the same way as BigPics.kt (14.12.2026). The fire's looks stay as they are.
 */

/** The looks the app draws its own way: (picture, look from 1). */
internal val OWN_LOOKS: Set<Pair<Pic, Int>> = setOf(Pic.HEART, Pic.NOTE, Pic.MOON, Pic.EYES, Pic.SMILE).flatMap { listOf(it to 1, it to 2) }.toSet() + MORE_LOOKS + MORE_LOOKS2 + MORE_LOOKS3 + MORE_LOOKS4 + HEART_LOOKS + TALK_LOOKS + PACKED.keys

/** Draws look [pv] of [pic]; false when the app has none of its own. */
internal fun bigLook(pic: Pic, pv: Int, b: Buf, t: Double, dim: (Double) -> Double): Boolean {
    if (pic to pv !in OWN_LOOKS) return false
    val tmp = Buf(b.pen)
    PACKED[pic to pv]?.let { it.big(tmp, t); b.lay(tmp, dim); return true }
    when ("${pic.name}$pv") {
        "HEART1" -> heartFill(tmp, t)
        "HEART2" -> heartsRise(tmp, t)
        "NOTE1" -> record(tmp, t)
        "NOTE2" -> staff(tmp, t)
        "MOON1" -> fullMoon(tmp, t)
        "MOON2" -> sleepyMoon(tmp, t)
        "EYES1" -> bigEye(tmp, t)
        "EYES2" -> shades(tmp, t)
        "SMILE1" -> laugh(tmp, t)
        "SMILE2" -> inLove(tmp, t)
        else -> if (!bigMore(pic, pv, tmp, t)) return false
    }
    b.lay(tmp, dim)
    return true
}

private fun st(t: Double, ms: Double) = floor(t / ms).toInt()

private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

private fun heartAt(cx: Double, cy: Double, s: Double) = Mask().fill { x, y ->
    val px = (x - cx) / s
    val py = -(y - cy) / s
    (px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0
}

private val SMALL_HEART = listOf(".#.#.", "#####", "#####", ".###.", "..#..")

// --- heart, look 2: a glass heart fills up and beats ----------------------------------------------------------------------

private fun heartFill(b: Buf, t: Double) {
    val s = 7.0 * pop(t)
    val heart = heartAt(12.0, 12.75, s)
    // the glass: its edge lit, the inside dark
    b.ink(Ink.ICE) { for (y in 0 until 25) for (x in 0 until 25) if (heart[x, y] && !(heart[x - 1, y] && heart[x + 1, y] && heart[x, y - 1] && heart[x, y + 1])) b.put(x, y, 0.55) }
    if (t < 140) return
    // the level rises with a wave on it; once full, the heart beats
    val level = 20 - min(16.0, (t - 140) / 50)
    val full = level <= 4.5
    val fill = Mask().fill { x, y -> heart[x, y] && y >= level + 0.8 * sin(x * 0.9 - t / 70) }
    if (full && st(t, 350.0) % 2 == 0) fill.add(heartAt(12.0, 12.75, s + 0.6))
    b.shade(fill, 0.7)
    b.tint(Ink.RED) { x, y -> fill[x, y] } // the glass is red where it is full
    b.ink(Ink.WHITE) { b.put(8, 8, 1.0) } // the shine on the glass
}

// --- heart, look 3: little hearts float up, swaying -----------------------------------------------------------------------

private fun heartsRise(b: Buf, t: Double) {
    for (k in 0 until 6) {
        val start = k * 180.0
        if (t < start) continue
        val q = ((t - start) % 1250) / 1100 // they keep coming for as long as the picture stays
        if (q > 1) continue
        val x0 = intArrayOf(10, 4, 15, 7, 17, 11)[k]
        val x = x0 + rnd(1.4 * sin(q * 7 + k))
        val y = rnd(21 - q * 24)
        val m = Mask()
        for (r in SMALL_HEART.indices) for (c in SMALL_HEART[r].indices) if (SMALL_HEART[r][c] == '#') m[x + c, y + r] = true
        b.off(Mask().fill { xx, yy -> m[xx, yy] || m[xx - 1, yy] || m[xx + 1, yy] || m[xx, yy - 1] })
        b.ink(intArrayOf(Ink.RED, Ink.PINK, Ink.ROSE)[k % 3]) { b.shade(m, 0.75 * (if (q > 0.8) (1 - q) / 0.2 else 1.0), over = true) }
    }
}

// --- note, look 2: a record spins under the needle ------------------------------------------------------------------------

private fun record(b: Buf, t: Double) {
    val r = 10.5 * pop(t)
    val rot = st(t, 60.0) * PI / 10
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val d = hypot(dx, dy)
        if (d > r + 0.4) return@each
        val a = atan2(dy, dx)
        var v = if (d < 3.6) 0.7 else if (floor(d).toInt() % 2 == 0) 0.25 else 0.15
        // the light on the grooves stays put while the record turns
        if (d >= 3.6 && abs(((a + PI / 4) % PI + PI) % PI - PI / 2) < 0.12) v += 0.2
        // the label's mark goes round
        if (d < 3.6 && d > 1.2 && abs(((a - rot) % (2 * PI) + 3 * PI) % (2 * PI) - PI) < 0.5) v = 0.3
        if (d < 1) v = 0.0
        b.ink(if (d < 3.6) Ink.RED else Ink.VIOLET) { b.put(x, y, v) } // the label red, the grooves violet
    }
    if (t < 140) return
    // the tonearm comes over and sets down
    val on = t >= 400
    b.ink(Ink.SILVER) { b.shade(Mask().circle(21.0, 3.5, 1.4), 0.7) }
    val nx = if (on) 16.0 else 19.5
    val ny = if (on) 8.0 else 10.5
    b.off(Mask().seg(21.0, 3.5, nx, ny, 2.0))
    b.ink(Ink.SILVER) {
        b.shade(Mask().seg(21.0, 3.5, nx, ny, 1.1), 0.85, over = true)
        b.set(rnd(nx), rnd(ny), 1.0)
    }
}

// --- note, look 3: notes march along a staff ------------------------------------------------------------------------------

private val STAFF_NOTES = intArrayOf(0, 2, 4, 1, 3, 5, 2, 4, 0, 3)

private fun staff(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (k in 0 until 5) for (x in 0 until 25) b.put(x, 7 + k * 3, 0.14) }
    if (t < 140) return
    val run = st(t, 70.0)
    for ((i, p) in STAFF_NOTES.withIndex()) {
        val x = 26 + i * 6 - run
        if (x < -4 || x > 28) continue
        val hy = 19 - p * 2 // on a line or between two
        val head = Mask().ellipse(x.toDouble(), hy.toDouble(), 1.9, 1.3)
        for (y in hy - 7..hy - 1) head[x + 2, y] = true
        b.off(Mask().ellipse(x.toDouble(), hy.toDouble(), 2.6, 2.0))
        b.ink(intArrayOf(Ink.VIOLET, Ink.PINK, Ink.CYAN)[i % 3]) { b.shade(head, 0.75, over = true) }
    }
}

// --- moon, look 2: a full moon behind drifting clouds ---------------------------------------------------------------------

private fun fullMoon(b: Buf, t: Double) {
    val moon = Mask().circle(12.0, 12.0, 8.6 * pop(t))
    val craters = Mask().circle(9.0, 10.0, 1.6).circle(14.5, 15.0, 2.0).circle(15.0, 8.0, 1.0)
    b.shade(moon, 0.7)
    if (t >= 140) for (i in craters.m.indices) if (craters.m[i] && moon.m[i]) { b.a[i] = (b.a[i] * 0.55f); b.c[i] = CRATER }
    // clouds drift across in front, a cell at a time
    run {
        val cx = 28.0 - st(t, 55.0) % 40
        val cy = 16.0
        val c = Mask().circle(cx - 3, cy + 0.5, 2.0).circle(cx, cy - 0.5, 2.8).circle(cx + 3, cy + 0.5, 2.2).fill { x, y -> abs(x - cx) <= 5 && y in cy.toInt()..cy.toInt() + 2 }
        b.off(Mask().fill { x, y -> c[x, y] || c[x - 1, y] || c[x + 1, y] || c[x, y - 1] || c[x, y + 1] })
        b.ink(Ink.SKY) { b.shade(c, 0.45, over = true) }
    }
}

// --- moon, look 3: the moon sleeps, z's rise ------------------------------------------------------------------------------

private val Z = listOf("###", "..#", ".#.", "#..", "###")

private fun sleepyMoon(b: Buf, t: Double) {
    val s = pop(t)
    val body = Mask().fill { x, y -> hypot(x - 11.0, y - 13.0) <= 8.6 * s && hypot(x - (15.5 * s + 11 * (1 - s)), y - (9.5 * s + 13 * (1 - s))) > 7.2 * s }
    val holes = Mask()
    if (t >= 140) holes.cells(6, 13, 7, 14, 8, 14, 9, 13, 8, 17, 9, 18) // a shut eye, a sleepy mouth
    body.cut(holes)
    b.shade(body, 0.65, holes)
    if (t < 140) return
    // z's rise from it one after another, growing as they go
    for (k in 0..2) {
        val q = ((t - 140) / 900 + k / 3.0) % 1.0
        val x = 15 + rnd(q * 5)
        val y = 10 - rnd(q * 8)
        b.ink(Ink.SKY) { b.sprite(Z, x, y, 0.4 + 0.5 * (1 - q)) }
    }
}

// --- eyes, look 2: one big eye looks round and blinks ---------------------------------------------------------------------

private fun bigEye(b: Buf, t: Double) {
    val s = pop(t)
    val blink = t in 1050.0..1180.0
    val eye = Mask().fill { x, y -> abs(y - 12.0) <= 7.0 * s * (1 - ((x - 12.0) / (11.0 * s)).pow(2)) && abs(x - 12.0) <= 11.0 * s }
    if (blink) { b.ink(Ink.SKIN) { for (x in 2..22) b.put(x, 12, 0.8); for (x in intArrayOf(6, 10, 14, 18)) b.put(x, 13, 0.5) }; return }
    val (lx, ly) = when { t < 450 -> 0.0 to 0.0; t < 750 -> -3.5 to -1.0; t < 1050 -> 3.5 to 0.5; else -> 0.0 to 0.0 }
    val iris = Mask().circle(12 + lx, 12 + ly, 4.2).fill { _, _ -> false }.also { m -> for (i in eye.m.indices) if (eye.m[i] && hypot(i % 25 - 12 - lx, i / 25 - 12 - ly) <= 4.2) m.m[i] = true }
    val pupil = Mask().circle(12 + lx, 12 + ly, 2.0)
    // the white, the iris a ring of light, the pupil dark with a catchlight
    val white = Mask().fill { x, y -> eye[x, y] && !iris[x, y] }
    b.ink(Ink.WHITE) { b.shade(white, 0.55) }
    iris.cut(pupil)
    b.ink(Ink.BLUE) { b.shade(iris, 0.85, pupil, over = true) }
    if (t >= 140) b.ink(Ink.WHITE) { b.set(rnd(12 + lx - 1), rnd(12 + ly - 1), 1.0) }
}

// --- eyes, look 3: sunglasses come down, a glint --------------------------------------------------------------------------

private fun shades(b: Buf, t: Double) {
    val y0 = when { t < 140 -> 1; t < 220 -> 5; t < 300 -> 9; t < 380 -> 12; t < 440 -> 11; else -> 11 }
    val glasses = Mask().poly(2.0, y0.toDouble(), 11.0, y0.toDouble(), 10.0, y0 + 4.5, 7.0, y0 + 5.5, 3.5, y0 + 4.0)
        .poly(13.0, y0.toDouble(), 22.0, y0.toDouble(), 20.5, y0 + 4.0, 17.0, y0 + 5.5, 14.0, y0 + 4.5)
        .rect(10, y0, 14, y0)
    b.shade(glasses, 0.6)
    // a smirk under them once they are on
    if (t >= 500) b.ink(Ink.RED) { for ((x, y) in listOf(9 to 20, 10 to 20, 11 to 20, 12 to 20, 13 to 20, 14 to 19, 15 to 18)) b.put(x, y, 0.7) }
    // the glint runs across the lenses once they are on
    if (t >= 600) {
        val g = 2 + (t - 600) / 25
        b.ink(Ink.WHITE) { for (y in y0..y0 + 5) for (x in 0 until 25) if (glasses[x, y] && abs(x + (y - y0) - g) < 1) b.set(x, y, 1.0) }
    }
}

// --- smiley, look 2: it laughs till it cries, so close up that only the eyes and the mouth fit ------------------------------

private fun laugh(b: Buf, t: Double) {
    val dy = if (t > 300 && st(t, 90.0) % 2 == 0) -1 else 0
    val eyes = Mask().seg(3.5, 4.0, 8.5, 7.0, 1.0).seg(8.5, 7.0, 3.5, 10.0, 1.0).seg(20.5, 4.0, 15.5, 7.0, 1.0).seg(15.5, 7.0, 20.5, 10.0, 1.0) // > <
    b.ink(Ink.YELLOW) { Grid.each { x, y -> if (eyes[x, y - dy]) b.put(x, y, 1.0) } }
    // the mouth opens wide: a row of teeth, the dark of the throat, the tongue
    val open = 2 + rnd(7 * ease(t / 220)) + (if (dy != 0) 1 else 0)
    Grid.each { x, y ->
        val v = y - 13
        if (v < 0 || ((x - 12) / 8.6).pow(2) + (v / (open + 0.4)).pow(2) > 1) return@each
        if (v <= 2) b.ink(Ink.WHITE) { if (v < 2 || open < 5) b.put(x, y, 0.95) }
        else if (hypot((x - 12) / 1.3, y - 13.0 - open) < 3.6) b.ink(Ink.RED) { b.put(x, y, 0.6) }
        else if (((x - 12) / 7.4).pow(2) + (v / (open - 0.8)).pow(2) > 1) b.ink(Ink.YELLOW) { b.put(x, y, 0.8) } // the lip
    }
    // tears of joy fly off both sides
    if (t >= 400) for (s in intArrayOf(-1, 1)) for (k in 0..1) {
        val q = ((t - 400 + k * 250) % 500) / 500
        b.ink(Ink.CYAN) { b.dot(12 + s * (9.5 + q * 2.5), 10.5 + q * q * 6, 1 - 0.6 * q) }
    }
}

// --- smiley, look 3: in love, heart eyes beating --------------------------------------------------------------------------

private fun inLove(b: Buf, t: Double) {
    val face = Mask().circle(12.0, 12.0, 9.6 * pop(t))
    val holes = Mask()
    if (t >= 140) holes.fill { x, y -> y >= 14 && hypot(x - 12.0, y - 11.0) in 5.0..6.2 }
    val big = t >= 140 && st(t, 300.0) % 2 == 0
    val eyes = Mask()
    if (t >= 140) for (cx in doubleArrayOf(7.5, 16.5)) eyes.add(heartAt(cx, 8.5, if (big) 3.6 else 3.1))
    // the heart eyes sit in dark sockets, a cell round them
    val sockets = Mask().fill { x, y -> eyes[x, y] || eyes[x - 1, y] || eyes[x + 1, y] || eyes[x, y - 1] || eyes[x, y + 1] }
    face.cut(holes).cut(sockets)
    b.shade(face, 0.55, Mask().add(holes).add(sockets))
    b.ink(Ink.RED) { b.shade(eyes, 0.85) }
}
