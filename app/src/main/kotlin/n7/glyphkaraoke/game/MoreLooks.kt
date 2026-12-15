package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * More looks for the pictures that come up most in real songs (14.12.2026, counted over the 216 songs on the owner's phone:
 * "the more often a word comes, the more pictures and animations it needs"). Wish, time, alone, rain and snow had one look
 * each and showed it again and again; now three each. Small ones round the word, big ones drawn like BigPics.kt: crisp,
 * lit as solid things, a little story in 1.7 s that holds its last state while the picture stays.
 */

/** The new looks: (picture, look from 1). */
internal val MORE_LOOKS: Set<Pair<Pic, Int>> =
    setOf(Pic.WISH, Pic.CLOCK, Pic.ALONE, Pic.RAIN, Pic.SNOW).flatMap { listOf(it to 1, it to 2) }.toSet()

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

/** True where the word is (rows 8 to 16): the small looks keep off it. */
private fun onWord(y: Int) = y in 8..16

// ---------- small, round the word

/** Look [pv] of [pic] round the word; false when it is not one of these. */
internal fun decoMore(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "WISH1" -> { // dandelion seeds drift up past the word from a puffball under it
            b.pen = Ink.GREEN
            b.line(12, 24, 12, 21, 0.4)
            b.pen = Ink.CREAM
            b.plus(12, 20, 0.7)
            b.pen = Ink.WHITE
            for (i in 0 until 6) {
                val p = ((t * 0.00045 + hash(i * 5)) % 1)
                val x = rnd(11 + i * 0.6 + p * (5 + i) + sin(t / 300 + i))
                val y = rnd(19 - p * 20)
                if (onWord(y) || y < 0) continue
                b.put(x, y, 0.8); b.put(x, y + 1, 0.3)
            }
        }
        "WISH2" -> { // a magic wand over the word, its star twinkles, sparkles fall under the word
            b.pen = Ink.VIOLET
            b.line(5, 6, 9, 2, 0.5)
            b.pen = Ink.YELLOW
            b.plus(10, 1, 0.55 + 0.4 * abs(sin(t / 180)))
            for (k in 0 until 4) {
                val s = tk(t, 260.0) * 4 + k
                val q = ((t % 260) / 260 + k * 0.25) % 1
                b.pen = Ink.any(s)
                b.put(5 + flr(hash(s) * 15), 18 + rnd(q * 5), 0.8 * (1 - q))
            }
        }
        "CLOCK1" -> { // an hourglass under the word: the sand runs down, a grain falls
            val q = (t % 3000) / 3000
            b.pen = Ink.BROWN
            for (y in 18..23) {
                val w = 3 - min(y - 18, 23 - y)
                if (y == 18 || y == 23) for (x in 9..15) b.put(x, y, 0.55) else { b.put(12 - w, y, 0.5); b.put(12 + w, y, 0.5) }
            }
            b.pen = Ink.AMBER
            if (q < 0.66) b.put(12, 20, 0.85)
            if (q < 0.33) for (x in 11..13) b.put(x, 19, 0.85)
            if (q > 0.2) for (x in 11..13) b.put(x, 22, 0.85)
            if (q > 0.6) b.put(12, 21, 0.85) else if (tk(t, 120.0) % 2 == 0) b.put(12, 21, 0.6)
        }
        "CLOCK2" -> { // a tear-off calendar under the word: every second a page flies up
            b.pen = Ink.CREAM
            b.ink(Ink.RED) { for (x in 9..15) b.put(x, 18, 0.8) }
            for (y in 19..23) for (x in 9..15) b.put(x, y, 0.35)
            b.put(10, 18, 0.0); b.put(14, 18, 0.0)
            for (x in 11..13) b.put(x, 21, 0.75)
            val q = (t % 1000) / 1000
            if (q > 0.6) { val up = rnd((q - 0.6) / 0.4 * 7); for (y in 19..21) for (x in 9..15) b.put(x + up / 2, y - up, 0.5 * (1 - (q - 0.6) / 0.4)) }
        }
        "ALONE1" -> { // an empty swing under the word, swaying
            b.pen = Ink.SILVER
            val off = rnd(2 * sin(t / 520))
            b.line(10, 17, 10 + off, 22, 0.45); b.line(14, 17, 14 + off, 22, 0.45)
            b.pen = Ink.AMBER
            for (x in 9..15) b.put(x + off, 22, 0.8)
            b.pen = Ink.BROWN
            for (x in 8..16) b.put(x, 17, 0.3)
        }
        "ALONE2" -> { // a row of dark windows under the word, one of them lit
            for ((i, x) in intArrayOf(4, 8, 12, 16, 20).withIndex()) {
                val lit = i == 2 && !(t % 2600 in 1900.0..2000.0)
                b.pen = if (lit) Ink.AMBER else Ink.INDIGO
                for (dy in 0..1) for (dx in 0..1) b.put(x - 1 + dx, 19 + dy, if (lit) 0.85 else 0.15)
            }
            b.pen = Ink.CREAM
            b.plus(19, 3, 0.3 + 0.3 * abs(sin(t / 500)))
        }
        "RAIN1" -> { // an umbrella over the word, drops drip off its edges
            b.pen = Ink.RED
            for (x in 6..18) {
                val top = rnd(5 - 3 * sqrt(max(0.0, 1 - ((x - 12) / 6.6) * ((x - 12) / 6.6))))
                for (y in top..5) b.put(x, y, if (y == top) 0.8 else 0.45)
            }
            b.pen = Ink.BROWN
            b.put(12, 6, 0.6); b.put(12, 7, 0.6); b.put(13, 7, 0.6)
            b.pen = Ink.BLUE
            for ((i, x) in intArrayOf(5, 19).withIndex()) {
                val y = 6 + rnd(((t + i * 400) % 800) / 800 * 18)
                if (!onWord(y)) { b.put(x, y, 0.75); b.put(x, y - 1, 0.3) }
            }
        }
        "RAIN2" -> { // drops slide down the glass on both sides of the word, leaving trails
            for ((i, x) in intArrayOf(3, 6, 18, 21).withIndex()) {
                val y = 2 + flr(((t / (95.0 + i * 17)) + hash(i + 9) * 22) % 22)
                for (j in 0..2) if (!onWord(y - j)) b.put(x, y - j, if (j == 0) 0.85 else 0.25 / j)
            }
        }
        "SNOW1" -> { // icicles hang over the word, the longest one drips
            b.pen = Ink.WHITE
            for (x in 6..18) b.put(x, 1, 0.6)
            b.pen = Ink.CYAN
            for ((x, len) in listOf(7 to 3, 10 to 5, 13 to 2, 16 to 4)) for (y in 2 until 2 + len) b.put(x, y, if (y == 1 + len) 0.85 else 0.5)
            b.pen = Ink.SKY
            val q = (t % 1200) / 1200
            if (q > 0.5) { val y = 7 + rnd((q - 0.5) / 0.5 * 16); if (!onWord(y)) b.put(10, y, 0.8) } else if (q > 0.3) b.put(10, 7, 0.6)
        }
        "SNOW2" -> { // a little snow globe under the word, flakes swirling in it
            b.pen = Ink.SKY
            Grid.each { x, y -> if (y in 17..22 && abs(hypot(x - 12.0, y - 20.0) - 3.2) < 0.5) b.put(x, y, 0.5) }
            b.pen = Ink.BROWN
            for (x in 9..15) b.put(x, 23, 0.6)
            b.pen = Ink.WHITE
            for (k in 0 until 3) {
                val a = t / 400 + k * 2.1
                b.put(12 + rnd(2 * cos(a)), 20 + rnd(1.5 * sin(a * 1.3)), 0.85)
            }
        }
        else -> return decoMore2(pic, pv, b, t)
    }
    return true
}

// ---------- big, on the whole matrix

/** Big look [pv] of [pic] into [b]; false when it is not one of these. */
internal fun bigMore(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "WISH1" -> dandelion(b, t)
        "WISH2" -> wand(b, t)
        "CLOCK1" -> hourglass(b, t)
        "CLOCK2" -> calendar(b, t)
        "ALONE1" -> swing(b, t)
        "ALONE2" -> litWindow(b, t)
        "RAIN1" -> umbrella(b, t)
        "RAIN2" -> windowRain(b, t)
        "SNOW1" -> icicles(b, t)
        "SNOW2" -> snowGlobe(b, t)
        else -> return bigMore2(pic, pv, b, t)
    }
    return true
}

// --- wish: a dandelion, a gust carries its seeds off one by one -------------------------------------------------------------

private fun dandelion(b: Buf, t: Double) {
    val s = pop(t)
    b.pen = Ink.GREEN
    b.shade(Mask().seg(12.0, 23.0, 12.0, 12.0, 1.2), 0.45)
    b.shade(Mask().poly(12.0, 22.0, 7.0, 18.0, 8.0, 17.0, 12.0, 20.0), 0.4) // a leaf each side
    b.shade(Mask().poly(12.0, 21.0, 17.0, 17.0, 16.0, 16.0, 12.0, 19.0), 0.4)
    val cx = 12.0
    val cy = 8.5
    b.pen = Ink.AMBER
    b.shade(Mask().circle(cx, cy, 1.5), 0.6)
    if (t < 140) return
    b.pen = Ink.WHITE
    // sixteen seeds on stalks round the head; from 700 ms the ones on the right let go, one every 70 ms, and fly off up right
    for (i in 0 until 16) {
        val a = -PI / 2 + i * PI / 8
        val r = 5.5 * s
        val gone = i in 1..6 // the right-hand side
        val leave = 700.0 + (i - 1) * 70
        var x = cx + r * cos(a)
        var y = cy + r * sin(a)
        if (gone && t > leave) {
            val u = t - leave
            x += u * 0.014
            y -= u * 0.006 + 1.2 * sin(u / 160)
            if (x > 24) continue
            b.put(rnd(x), rnd(y), 0.85); b.put(rnd(x) - 1, rnd(y) + 1, 0.3)
            continue
        }
        b.ink(Ink.GREEN) { b.line(rnd(cx + 1.6 * cos(a)), rnd(cy + 1.6 * sin(a)), rnd(x), rnd(y), 0.25) }
        b.put(rnd(x), rnd(y), 0.85)
    }
}

// --- wish: a magic wand flicks, its star flares, sparkles burst out ---------------------------------------------------------

private fun wand(b: Buf, t: Double) {
    val th = if (t < 450) -1.9 else -1.0 // held back, then flicked forward
    val px = 6.0
    val py = 21.0
    val tx = px + 12 * cos(th)
    val ty = py + 12 * sin(th)
    b.pen = Ink.VIOLET
    b.shade(Mask().seg(px, py, tx - 1.5 * cos(th), ty - 1.5 * sin(th), 1.8), 0.45)
    b.pen = Ink.YELLOW
    val big = if (t in 450.0..650.0) 1.4 else 1.0
    val r = 3.4 * big * pop(t)
    val pts = DoubleArray(20)
    for (i in 0 until 10) { val rr = if (i % 2 == 0) r else r * 0.42; val a = -PI / 2 + i * PI / 5; pts[i * 2] = tx + rr * cos(a); pts[i * 2 + 1] = ty + rr * sin(a) }
    b.shade(Mask().poly(*pts), 0.8)
    // the burst: eight sparkles fly out of the star and fade
    val u = (t - 450) / 500
    if (u in 0.0..1.0) for (k in 0 until 8) {
        val a = k * PI / 4
        val d = 3 + u * 8
        b.ink(Ink.any(k)) { b.put(rnd(tx + d * cos(a)), rnd(ty + d * sin(a)), 0.9 * (1 - u)) }
    }
    // then it keeps glittering, a sparkle at a time round the star
    if (t > 950) {
        val k = tk(t, 180.0) % 5
        val (sx, sy) = listOf(-5 to -3, 4 to -5, 6 to 2, -4 to 5, 1 to 7)[k]
        b.pen = Ink.any(k * 2)
        b.plus(rnd(tx) + sx, rnd(ty) + sy, 0.85)
    }
}

// --- time: an hourglass, the sand runs through and heaps up ----------------------------------------------------------------

private fun hourglass(b: Buf, t: Double) {
    val s = pop(t)
    val frame = Mask().rect(rnd(12 - 7 * s), 2, rnd(12 + 7 * s), 3).rect(rnd(12 - 7 * s), 21, rnd(12 + 7 * s), 22)
    b.pen = Ink.BROWN
    b.shade(frame, 0.55)
    if (t < 140) return
    b.pen = Ink.ICE
    val top = Mask().poly(6.5, 4.0, 17.5, 4.0, 12.6, 12.0, 11.4, 12.0)
    val bottom = Mask().poly(11.4, 12.0, 12.6, 12.0, 17.5, 20.0, 6.5, 20.0)
    // the glass: a faint lit outline
    for (m in listOf(top, bottom)) for (y in 0 until 25) for (x in 0 until 25) if (m[x, y] && !(m[x - 1, y] && m[x + 1, y])) b.put(x, y, 0.3)
    val q = clamp((t - 140) / 1300, 0.0, 1.0)
    // the sand: the top empties from its surface, the bottom fills from the floor as a mound
    b.pen = Ink.AMBER
    val topLevel = 5 + q * 7
    b.shade(Mask().fill { x, y -> top[x, y] && y >= topLevel }, 0.75)
    val heap = 20 - q * 6
    b.shade(Mask().fill { x, y -> bottom[x, y] && y >= heap + abs(x - 12) * 0.35 }, 0.75)
    if (q < 1) for (y in 12..rnd(heap)) b.put(12, y, if ((y + tk(t, 60.0)) % 2 == 0) 0.9 else 0.55)
}

// --- time: a tear-off calendar, the pages flip up one after another: the days go by -----------------------------------------

private fun calendar(b: Buf, t: Double) {
    val s = pop(t)
    val x0 = rnd(12 - 7 * s)
    val x1 = rnd(12 + 7 * s)
    /** A page with [day] cut in it dark, from row 7 down to row [bottom]. */
    fun page(day: Int, bottom: Int, v: Double) {
        val body = Mask().rect(x0, 7, x1, bottom)
        val holes = Mask()
        if (t >= 140) {
            val tmp = Buf()
            val txt = day.toString()
            Font.draw(tmp, txt, 12 - Font.width(txt) / 2, 11, 1.0)
            for (i in tmp.a.indices) if (tmp.a[i] > 0 && i / Grid.N <= bottom) holes[i % Grid.N, i / Grid.N] = true
        }
        body.cut(holes)
        b.shade(body, v, holes, over = true)
    }
    // from 700 ms a page flips up to the binding every 0.9 s, the next day under it
    b.pen = Ink.CREAM
    val n = if (t < 700) 0 else 1 + tk(t - 700, 900.0)
    val q = if (t < 700) 1.0 else ((t - 700) % 900) / 200
    page(13 + n, 20, 0.45)
    if (q < 1) page(12 + n, rnd(20 - q * 13), 0.5) // the page before it, still lifting
    // the binding on top, two rings through it
    b.pen = Ink.RED
    b.shade(Mask().rect(x0, 4, x1, 6), 0.8, over = true)
    for (x in intArrayOf(9, 15)) { b.ink(Ink.SILVER) { b.put(x, 3, 0.6) }; b.set(x, 5, 0.0) }
}

// --- alone: an empty swing sways, a leaf falls past ------------------------------------------------------------------------

private fun swing(b: Buf, t: Double) {
    b.pen = Ink.BROWN
    b.shade(Mask().rect(4, 3, 20, 4), 0.55)
    b.shade(Mask().seg(5.0, 4.0, 3.5, 21.0, 1.4).add(Mask().seg(19.0, 4.0, 20.5, 21.0, 1.4)), 0.45)
    b.pen = Ink.GREEN
    for (x in 3..21) b.put(x, 22, 0.18)
    if (t < 140) return
    val a = 0.32 * sin((t - 140) / 430)
    val sx = 12 + 13 * sin(a)
    val sy = 4 + 13 * cos(a) - 1
    b.pen = Ink.SILVER
    b.line(10, 5, rnd(sx - 2), rnd(sy), 0.4); b.line(14, 5, rnd(sx + 2), rnd(sy), 0.4)
    b.pen = Ink.RED
    b.shade(Mask().rect(rnd(sx - 3), rnd(sy), rnd(sx + 3), rnd(sy) + 1), 0.7)
    // a leaf drifts down, rocking
    val u = ((t - 400) % 2400) / 2400
    if (t > 400) {
        b.pen = Ink.ORANGE
        val lx = rnd(17 - u * 4 + 1.6 * sin(u * 12))
        val ly = rnd(2 + u * 19)
        b.put(lx, ly, 0.7); b.put(lx + (if (sin(u * 12) > 0) 1 else -1), ly, 0.4)
    }
}

// --- alone: a dark house at night, one window lit, someone in it looking out ------------------------------------------------

private fun litWindow(b: Buf, t: Double) {
    val s = pop(t)
    val house = Mask().rect(rnd(12 - 8 * s), 10, rnd(12 + 8 * s), 22).add(Mask().poly(12 - 9.5 * s, 10.5, 12.0, 10.5 - 7.5 * s, 12 + 9.5 * s, 10.5))
    val panes = listOf(6 to 12, 13 to 12, 6 to 17, 13 to 17)
    val holes = Mask()
    if (t >= 140) for ((x, y) in panes) holes.rect(x, y, x + 4, y + 3)
    house.cut(holes)
    b.shade(house, 0.3, holes)
    if (t < 140) return
    // three windows dark, one lit; from 650 ms someone stands in it, a dark shape against the light
    b.pen = Ink.AMBER
    val who = if (t >= 650) Mask().cells(15, 13).rect(14, 14, 16, 15) else Mask()
    for (y in 12..15) for (x in 13..17) if (!who[x, y]) b.put(x, y, 0.95)
    // its light falls on the ground under it
    for (x in 12..18) b.put(x, 23, 0.25)
    // two stars over the roof
    b.pen = Ink.CREAM
    val tw = (t / 450) % 2 < 1
    b.plus(4, 5, if (tw) 0.6 else 0.25); b.put(20, 4, if (tw) 0.25 else 0.6)
}

// --- rain: an umbrella pops open, the rain bounces off it -----------------------------------------------------------------

private fun umbrella(b: Buf, t: Double) {
    val rx = when { t < 140 -> 3.0; t < 260 -> 6.5; else -> 10.0 }
    val cy = 12.0
    val canopy = Mask().fill { x, y -> y <= cy && ((x - 12) / rx) * ((x - 12) / rx) + ((y - cy) / 8.5) * ((y - cy) / 8.5) <= 1 }
    // a scalloped hem: a notch between the ribs
    for (k in -3..3) { val x = rnd(12 + k * rx / 3.5 + rx / 7); canopy.cut(x, cy.toInt()) }
    b.pen = Ink.RED
    b.shade(canopy, 0.6)
    for (k in intArrayOf(-1, 1)) b.line(12, 4, rnd(12 + k * rx * 0.55), 12, 0.3) // the ribs, a shade darker
    b.pen = Ink.BROWN
    b.shade(Mask().rect(12, 13, 12, 20).cells(13, 21, 14, 20), 0.5) // the handle with its hook
    if (t < 260) return
    // drops fall onto it and splash, the ones beside it fall past; drips run off the hem
    b.pen = Ink.SKY
    for ((i, x) in intArrayOf(3, 6, 9, 15, 18, 21).withIndex()) {
        val surf = if (abs(x - 12) < 10) rnd(cy - 8.5 * sqrt(max(0.0, 1 - ((x - 12) / 10.0) * ((x - 12) / 10.0)))) - 1 else 24
        val y = flr(((t - 260) / 38 + i * 3.7) % 16) - 3
        if (y < surf) { b.put(x, y, 0.85); b.put(x, y - 1, 0.35) } else if (y < surf + 2) { b.put(x - 1, surf - 1, 0.5); b.put(x + 1, surf - 1, 0.5) }
    }
    for (x in intArrayOf(2, 22)) { val y = 13 + flr(((t - 260) % 700) / 700 * 9); b.put(x, y, 0.7) }
}

// --- rain: a window at night, drops run down the glass leaving trails -------------------------------------------------------

private fun windowRain(b: Buf, t: Double) {
    val s = pop(t)
    val x0 = rnd(12 - 8 * s)
    val x1 = rnd(12 + 8 * s)
    val frame = Mask().rect(x0, 3, x1, 21).cut(Mask().rect(x0 + 1, 4, x1 - 1, 20)).add(Mask().rect(12, 4, 12, 20)).add(Mask().rect(x0, 12, x1, 12))
    b.pen = Ink.BROWN
    b.shade(frame, 0.55)
    if (t < 140) return
    // the glass is dark; drops slide down in little runs and stops, each leaving a fading trail
    b.pen = Ink.SKY
    for (i in 0 until 7) {
        val x = intArrayOf(6, 9, 15, 18, 7, 14, 17)[i]
        val p = (t - 140) / (60.0 + i * 11) + hash(i + 4) * 16
        val y = 4 + flr(p % 16)
        if (y == 12) continue
        b.put(x, y, 0.9)
        for (j in 1..3) if (y - j > 3 && y - j != 12) b.put(x, y - j, 0.28 / j)
    }
}

// --- snow: icicles grow from a snowy roof, the longest drips ----------------------------------------------------------------

private fun icicles(b: Buf, t: Double) {
    b.pen = Ink.WHITE
    b.shade(Mask().rect(2, 3, 22, 4), 0.85) // the snow on the edge of the roof
    b.pen = Ink.RED
    b.shade(Mask().rect(2, 5, 22, 6), 0.35) // the roof itself
    b.pen = Ink.CYAN
    val grow = clamp((t - 140) / 700, 0.35, 1.0)
    val lens = intArrayOf(6, 11, 8, 13, 7, 10)
    var drip = 0 to 0
    for ((i, x) in intArrayOf(4, 7, 10, 13, 16, 19).withIndex()) {
        val len = max(2, rnd(lens[i] * grow))
        val ice = Mask()
        for (k in 0 until len) {
            ice[x, 7 + k] = true
            if (k < len / 2) ice[x + 1, 7 + k] = true // thick at the root, a point at the tip
        }
        b.shade(ice, 0.55)
        b.ink(Ink.WHITE) { b.put(x, 6 + len, 0.95) } // the wet tip catches the light
        if (i == 3) drip = x to 6 + len
    }
    // from 900 ms a drop gathers on the longest tip, falls and splashes, again and again
    if (t > 900) {
        b.pen = Ink.SKY
        val q = ((t - 900) % 900) / 900
        val (dx, dy) = drip
        if (q < 0.4) b.put(dx, dy + 1, 0.4 + q)
        else { val y = dy + 1 + rnd((q - 0.4) / 0.5 * (22 - dy)); if (y <= 22) b.put(dx, y, 0.85) else { b.put(dx - 1, 22, 0.5); b.put(dx + 1, 22, 0.5) } }
    }
}

// --- snow: a snow globe is shaken, the snow whirls and settles round a little house ------------------------------------------

private fun snowGlobe(b: Buf, t: Double) {
    val shake = t in 140.0..620.0
    val dx = if (shake) (if (tk(t, 60.0) % 2 == 0) 1 else -1) else 0
    val cx = 12.0 + dx
    val cy = 10.5
    val r = 8.5 * pop(t)
    // the glass: its rim, a shine on the upper left
    b.pen = Ink.SKY
    Grid.each { x, y -> if (abs(hypot(x - cx, y - cy) - r) < 0.55) b.put(x, y, 0.45) }
    b.pen = Ink.BROWN
    b.shade(Mask().poly(6.0 + dx, 19.0, 18.0 + dx, 19.0, 16.5 + dx, 23.0, 7.5 + dx, 23.0), 0.55)
    if (t < 140) return
    b.pen = Ink.WHITE
    b.put(rnd(cx - 4.5), rnd(cy - 5), 0.9)
    // the little house inside
    b.pen = Ink.CREAM
    b.shade(Mask().rect(rnd(cx) - 2, 14, rnd(cx) + 2, 17).add(Mask().poly(cx - 3.2, 14.2, cx, 11.0, cx + 3.2, 14.2)), 0.55)
    b.pen = Ink.YELLOW
    b.put(rnd(cx), 16, 0.95) // its lit window
    // fourteen flakes: whirling while it is shaken, then drifting down to settle on the floor of the globe
    b.tint(Ink.RED) { x, y -> y in 11..13 && abs(x - cx) <= 3.5 } // its roof
    b.pen = Ink.WHITE
    for (k in 0 until 14) {
        val a = k * 2.4 + t / 260
        val rr = 2 + hash(k * 3) * 5
        val wx = cx + rr * cos(a)
        val wy = cy + rr * sin(a) * 0.9
        val fall = clamp((t - 620 - k * 40) / 700, 0.0, 1.0)
        val floorY = 17.6
        val x = if (shake || t < 620) wx else cx + rr * cos(k * 2.4 + 620 / 260.0) * (1 - 0.2 * fall)
        val y = if (shake || t < 620) wy else (cy + rr * sin(k * 2.4 + 620 / 260.0) * 0.9) * (1 - fall) + floorY * fall
        if (hypot(x - cx, y - cy) < r - 0.8) b.put(rnd(x), rnd(y), 0.85)
    }
}
