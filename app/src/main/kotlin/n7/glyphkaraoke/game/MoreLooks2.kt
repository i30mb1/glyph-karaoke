package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Still more looks, as many as a picture comes up (14.12.2026, the owner: "the more often a word repeats, the more pictures
 * and animations"): over the owner's 216 songs the heart came up in 175, the eyes in 136, wish in 128, the moon in 107;
 * time, alone, the note and rain in 60 to 80. Drawn as in MoreLooks.kt.
 */

/** The looks of this file: (picture, look from 1). */
internal val MORE_LOOKS2: Set<Pair<Pic, Int>> = setOf(
    Pic.HEART to 3, Pic.HEART to 4, Pic.HEART to 5,
    Pic.EYES to 3, Pic.EYES to 4,
    Pic.WISH to 3, Pic.WISH to 4,
    Pic.MOON to 3, Pic.MOON to 4,
    Pic.CLOCK to 3, Pic.ALONE to 3, Pic.NOTE to 3, Pic.RAIN to 3,
)

private val HEART_S = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val NOTE_S = listOf(".##", ".#.", ".#.", "##.", "##.")

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

private fun onWord(y: Int) = y in 8..16

/** The heart curve at size [s] round ([cx], [cy]). */
private fun heartBody(cx: Double, cy: Double, s: Double) = mask { x, y ->
    val px = (x - cx) / s
    val py = -(y - cy) / s
    (px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0
}

// ---------- small, round the word

internal fun decoMore2(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "HEART3" -> { // a heart balloon bobs over the word on its string
            val y = 1 + rnd(sin(t / 400))
            b.sprite(HEART_S, 12, y, 0.8)
            b.pen = Ink.SILVER
            for (k in 0..2) b.put(14 + rnd(0.7 * sin(t / 250 + k)), y + 5 + k, 0.4)
        }
        "HEART4" -> { // two little hearts slide together over the word and meet with a spark
            val q = min(1.0, ((t % 1600) / 1600) / 0.5)
            b.sprite(HEART_S, 2 + rnd(q * 5), 2, 0.75); b.ink(Ink.PINK) { b.sprite(HEART_S, 18 - rnd(q * 5), 2, 0.75) }
            b.pen = Ink.YELLOW
            if (q >= 1 && (t % 1600) < 1100) b.plus(12, 1, 0.9)
        }
        "HEART5" -> { // a heart trace runs under the word, a heart over it beats with each spike
            val p = flr((t * 0.02) % 30) - 3
            b.pen = Ink.GREEN
            for (x in 2..22) {
                val d = x - p
                val y = when (d) { 0 -> 19; 1 -> 23; 2 -> 20; else -> 21 }
                b.put(x, y, if (d in 0..2) 0.9 else 0.4)
            }
            b.pen = Ink.RED
            b.sprite(HEART_S, 10, 1, if (p in 4..14) 0.9 else 0.4)
        }
        "EYES3" -> { // binoculars over the word turn left and right, a glint in each lens
            val dx = if ((t / 700) % 2 < 1) -1 else 1
            b.pen = Ink.SILVER
            for (cx in intArrayOf(9, 15)) Grid.each { x, y -> if (y <= 7 && abs(hypot(x - (cx + dx).toDouble(), y - 4.0) - 2.0) < 0.6) b.put(x, y, 0.7) }
            b.put(12 + dx, 4, 0.6)
            b.pen = Ink.CYAN
            b.put(8 + dx, 3, 0.95); b.put(14 + dx, 3, 0.95)
        }
        "EYES4" -> { // two eyes peep up from under the word and look about
            val look = listOf(0, -1, 1, 0)[tk(t, 450.0) % 4]
            val shut = t % 1800 > 1650
            b.pen = Ink.WHITE
            for (cx in intArrayOf(9, 15)) {
                if (shut) { for (x in cx - 1..cx + 1) b.put(x, 20, 0.6); continue }
                for (y in 19..20) for (x in cx - 1..cx + 1) b.put(x, y, 0.65)
                b.set(cx + look, 19, 0.0)
            }
            b.pen = Ink.BROWN
            for (x in 4..20) b.put(x, 22, 0.3)
        }
        "WISH3" -> { // a coin spins over the word, rings spread under it
            val w = intArrayOf(2, 1, 0, 1)[tk(t, 110.0) % 4]
            b.pen = Ink.AMBER
            for (y in 1..5) for (x in 12 - w..12 + w) b.put(x, y, if (x == 12 - w) 0.95 else 0.6)
            b.pen = Ink.CYAN
            val q = (t % 1200) / 1200
            Grid.each { x, y -> if (y >= 19 && abs(hypot((x - 12.0) / 2.5, y - 21.0) - q * 3.2) < 0.4) b.put(x, y, 0.6 * (1 - q)) }
        }
        "WISH4" -> { // a candle under the word: its flame flickers, now and then it is blown out and smokes
            b.pen = Ink.PINK
            for (y in 19..23) b.put(12, y, 0.55)
            val q = t % 2400
            if (q < 1800) { b.pen = Ink.YELLOW; b.put(12, 18, 0.95); b.pen = Ink.ORANGE; if (hash(tk(t, 90.0).toDouble()) > 0.35) b.put(12, 17, 0.6) }
            else for (j in 0 until 3) { val u = (q - 1800 + j * 150) / 600; if (u in 0.0..1.0) b.ink(Ink.SILVER) { b.put(12 + rnd(sin(u * 8)), 17 - rnd(u * 8), 0.45 * (1 - u)) } }
        }
        "MOON3" -> { // an owl's eyes over the word in the dark, blinking
            val shut = t % 1500 > 1350
            b.pen = Ink.AMBER
            for (cx in intArrayOf(9, 15)) {
                if (shut) { for (x in cx - 1..cx + 1) b.put(x, 4, 0.6); continue }
                Grid.each { x, y -> if (y <= 7 && abs(hypot(x - cx.toDouble(), y - 4.0) - 1.6) < 0.55) b.put(x, y, 0.75) }
                b.put(cx, 4, 0.95)
            }
            b.pen = Ink.BROWN
            b.put(7, 1, 0.5); b.put(17, 1, 0.5)
        }
        "MOON4" -> { // sheep jump a fence under the word, one after another
            b.pen = Ink.BROWN
            for (x in intArrayOf(11, 13)) for (y in 19..23) b.put(x, y, 0.45)
            for (x in 9..15) b.put(x, 21, 0.35)
            val q = (t % 1400) / 1400
            val x = rnd(1 + q * 20)
            val y = 21 - rnd(4 * max(0.0, sin(((x - 6) / 10.0) * PI)).let { if (x in 6..16) it else 0.0 })
            b.pen = Ink.WHITE
            for (dx in 0..2) for (dy in -1..0) b.put(x + dx, y + dy, 0.8)
            b.pen = Ink.SKIN
            b.put(x + 3, y - 1, 0.45)
        }
        "CLOCK3" -> { // a pendulum swings under the word
            val a = 0.5 * sin(t / 380)
            val ex = 12 + 5 * sin(a)
            val ey = 17 + 5 * cos(a)
            b.line(12, 17, rnd(ex), rnd(ey), 0.45)
            b.pen = Ink.AMBER
            b.plus(rnd(ex), rnd(ey), 0.85)
        }
        "ALONE3" -> { // a little boat rocks alone under the word
            val tilt = if ((t / 600) % 2 < 1) 0 else 1
            b.pen = Ink.BROWN
            for (x in 9..15) b.put(x, 21, 0.75)
            for (x in 10..14) b.put(x, 22, 0.6)
            b.pen = Ink.CREAM
            b.put(12, 19 - tilt, 0.85); b.put(12, 20, 0.7)
            b.pen = Ink.BLUE
            for (x in 3..21) if ((x + tk(t, 200.0)) % 4 != 0) b.put(x, 23, 0.25)
        }
        "NOTE3" -> { // a cassette under the word, its reels turning
            for (x in 7..17) { b.put(x, 18, 0.5); b.put(x, 23, 0.5) }
            for (y in 18..23) { b.put(7, y, 0.5); b.put(17, y, 0.5) }
            b.pen = Ink.CREAM
            val k = tk(t, 90.0)
            for (cx in intArrayOf(10, 14)) {
                b.put(cx, 20, 0.35); b.put(cx, 21, 0.35)
                val (sx, sy) = listOf(0 to -1, 1 to 0, 0 to 1, -1 to 0)[k % 4]
                b.put(cx + sx, 20 + (if (sy > 0) 1 else 0) + (if (sy < 0) -1 else 0), 0.9)
            }
            b.pen = Ink.MAGENTA
            b.sprite(NOTE_S, 18, 1 + rnd(abs(sin(t / 300))), 0.6)
        }
        "RAIN3" -> { // drops fall into a puddle under the word, rings spread on it
            for (x in 5..19) b.put(x, 22, 0.2)
            b.pen = Ink.CYAN
            for (k in 0 until 2) {
                val q = ((t + k * 600) % 1200) / 1200
                val cx = if (k == 0) 9 else 15
                Grid.each { x, y -> if (y in 20..23 && abs(hypot((x - cx) / 2.6, (y - 22.0)) - q * 2.2) < 0.4) b.put(x, y, 0.65 * (1 - q)) }
                if (q < 0.1) b.put(cx, 18, 0.8)
            }
        }
        else -> return decoMore3(pic, pv, b, t)
    }
    return true
}

// ---------- big, on the whole matrix

internal fun bigMore2(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "HEART3" -> balloon(b, t)
        "HEART4" -> twoHearts(b, t)
        "HEART5" -> heartTrace(b, t)
        "EYES3" -> binoculars(b, t)
        "EYES4" -> peek(b, t)
        "WISH3" -> coin(b, t)
        "WISH4" -> cupcake(b, t)
        "MOON3" -> owl(b, t)
        "MOON4" -> sheep(b, t)
        "CLOCK3" -> pocketWatch(b, t)
        "ALONE3" -> boat(b, t)
        "NOTE3" -> cassette(b, t)
        "RAIN3" -> puddle(b, t)
        else -> return bigMore3(pic, pv, b, t)
    }
    return true
}

// --- heart: a heart balloon floats up on its string and bobs ----------------------------------------------------------------

private fun balloon(b: Buf, t: Double) {
    val cy = if (t < 140) 18.0 else 16.0 - min(7.0, floor((t - 140) / 90)) + (if (t > 900 && tk(t, 400.0) % 2 == 0) 1 else 0)
    val s = 5.6
    // the string from its tip, waving, down to the bottom
    val tip = rnd(cy + s * 1.05)
    b.pen = Ink.SILVER
    for (y in tip..23) b.put(12 + rnd(0.9 * sin(y * 0.8 + t / 220)), y, 0.4)
    b.pen = Ink.RED
    b.shade(heartBody(12.0, cy, s), 0.65)
    b.ink(Ink.WHITE) { b.put(9, rnd(cy - s * 0.4), 1.0); b.put(10, rnd(cy - s * 0.55), 0.85) } // the shine
    b.put(12, tip, 0.7) // the knot
}

// --- heart: two little hearts come together and become one that beats -------------------------------------------------------

private fun twoHearts(b: Buf, t: Double) {
    if (t < 700) {
        val q = clamp(floor(t / 100) / 6, 0.0, 1.0)
        b.shade(heartBody(6 + 2.5 * q, 12.5, 4.8), 0.62)
        b.pen = Ink.PINK
        b.shade(heartBody(18 - 2.5 * q, 12.5, 4.8), 0.62)
        return
    }
    // one heart: it beats, and a ring runs out of each beat
    val u = (t - 700) % 600
    val s = if (u < 110) 7.4 else 6.8
    b.shade(heartBody(12.0, 12.75, s), 0.64)
    b.ink(Ink.WHITE) { b.put(8, 9, 1.0); b.put(9, 8, 0.85) }
    b.pen = Ink.PINK
    if (u < 450) { val r = 9.5 + u / 450 * 3.5; Grid.each { x, y -> if (abs(hypot(x - 12.0, y - 12.5) - r) < 0.5) b.put(x, y, 0.4 * (1 - u / 450)) } }
    b.pen = Ink.YELLOW
    if (t < 900) b.plus(12, 6, 0.9) // the spark where they met
}

// --- heart: a heartbeat trace draws a heart, then it fills and beats ---------------------------------------------------------

private fun heartTrace(b: Buf, t: Double) {
    val n = 64
    val drawn = clamp((t - 100) / 800, 0.0, 1.0)
    fun pt(k: Int): Pair<Int, Int> {
        val a = k * 2 * PI / n
        val x = 12 + 0.6 * 16 * sin(a).pow(3)
        val y = 11.2 - 0.6 * (13 * cos(a) - 5 * cos(2 * a) - 2 * cos(3 * a) - cos(4 * a))
        return rnd(x) to rnd(y)
    }
    if (drawn >= 1) {
        val beat = ((t - 900) % 650) < 110
        b.shade(heartBody(12.0, 12.4, if (beat) 7.6 else 7.0), 0.55)
    }
    val m = (drawn * n).toInt()
    b.pen = if (drawn < 1) Ink.GREEN else Ink.ROSE
    for (k in 0..m) { val (x, y) = pt(k); b.put(x, y, if (k >= m - 2 && drawn < 1) 1.0 else 0.85) }
}

// --- eyes: binoculars look left, then right, a glint sweeping over the lenses -----------------------------------------------

private fun binoculars(b: Buf, t: Double) {
    val s = pop(t)
    val dx = when { t < 450 -> 0; t < 900 -> -1; t < 1350 -> 1; else -> 0 }
    val body = Mask()
    val holes = Mask()
    for (cx in doubleArrayOf(7.0, 17.0)) {
        body.circle(cx + dx, 13.0, 5.4 * s)
        holes.circle(cx + dx, 13.0, 3.2 * s)
    }
    body.rect(10 + dx, 9, 14 + dx, 13)
    body.add(Mask().rect(4 + dx, 6, 9 + dx, 8)).add(Mask().rect(15 + dx, 6, 20 + dx, 8)) // the eyepieces behind
    body.cut(holes)
    b.pen = Ink.SILVER
    b.shade(body, 0.55, holes)
    if (t < 140) return
    b.pen = Ink.CYAN
    // the glass: dark, a glint crossing it toward where they look
    for (cx in intArrayOf(7, 17)) {
        val g = when { t < 450 -> -1; t < 900 -> -2; t < 1350 -> 1; else -> 0 }
        b.put(cx + dx + g, 12, 0.95); b.put(cx + dx + g + 1, 11, 0.6)
        b.put(cx + dx, 13, 0.15)
    }
}

// --- eyes: a face peeps up over a wall, looks about, blinks, grips the edge -------------------------------------------------

private fun peek(b: Buf, t: Double) {
    val cy = when { t < 140 -> 26.0; t < 220 -> 21.0; t < 300 -> 17.5; else -> 16.5 }
    val face = Mask().fill { x, y -> y <= 18 && hypot(x - 12.0, y - cy) <= 8.6 }
    val holes = Mask()
    val look = when { t < 650 -> 0; t < 1000 -> -1; t < 1350 -> 1; else -> 0 }
    val shut = t in 1350.0..1480.0
    for (ex in intArrayOf(9, 15)) {
        val ey = rnd(cy - 3.5)
        if (shut) { for (x in ex - 1..ex + 1) holes[x, ey + 1] = true; continue }
        for (y in ey..ey + 2) for (x in ex - 1..ex + 1) holes[x, y] = true
    }
    face.cut(holes)
    b.pen = Ink.YELLOW
    b.shade(face, 0.6, holes)
    // pupils: lit cells in the dark eyes, looking about
    b.pen = Ink.WHITE
    if (!shut) for (ex in intArrayOf(9, 15)) b.put(ex + look, rnd(cy - 3.5) + 1, 0.95)
    // the wall it hides behind, and its fingers over the edge
    b.pen = Ink.BROWN
    b.shade(Mask().rect(1, 19, 23, 23), 0.35)
    b.pen = Ink.YELLOW
    if (t >= 300) for (x in intArrayOf(5, 6, 7, 17, 18, 19)) b.set(x, 18, 0.75)
}

// --- wish: a coin is tossed, spins, falls into the water and ripples spread ------------------------------------------------

private fun coin(b: Buf, t: Double) {
    // the water
    b.pen = Ink.BLUE
    for (y in intArrayOf(19, 21, 23)) for (x in 0 until 25) if ((x + y + tk(t, 250.0)) % 5 != 0) b.put(x, y, 0.18)
    val fall = clamp((t - 100) / 800, 0.0, 1.0)
    if (fall < 1) {
        b.pen = Ink.AMBER
        val cy = 4 + fall * fall * 14
        val w = doubleArrayOf(5.0, 3.0, 0.8, 3.0)[tk(t, 90.0) % 4]
        val c = Mask().ellipse(12.0, cy, w + 0.4, 5.2)
        val ring = Mask().ellipse(12.0, cy, max(0.0, w - 1.6), 3.4)
        c.cut(ring)
        b.shade(c, 0.75)
        b.pen = Ink.YELLOW
        b.shade(ring, 0.5)
        return
    }
    b.pen = Ink.CYAN
    // the splash, then rings that keep spreading
    val u = t - 900
    if (u < 300) for (k in -2..2) if (k != 0) b.put(12 + k * 2, 18 - rnd((1 - abs(k) * 0.3) * 4 * sin(u / 300 * PI)), 0.8)
    for (j in 0 until 2) {
        val q = ((u + j * 400) % 800) / 800
        Grid.each { x, y -> if (y in 17..23 && abs(hypot((x - 12.0) / 2.6, (y - 20.0)) - q * 3.6) < 0.4) b.put(x, y, 0.75 * (1 - q)) }
    }
    b.pen = Ink.YELLOW
    if (u > 300) { val k = tk(u, 200.0) % 3; b.plus(intArrayOf(6, 18, 12)[k], intArrayOf(9, 7, 4)[k], 0.8) } // the wish twinkles
}

// --- wish: a candle on a cupcake flickers, is blown out, smoke curls up -------------------------------------------------------

private fun cupcake(b: Buf, t: Double) {
    val s = pop(t)
    // the paper cup with its folds, the frosting heaped on it
    b.pen = Ink.CYAN
    b.shade(Mask().poly(12 - 6.5 * s, 16.0, 12 + 6.5 * s, 16.0, 12 + 4.5 * s, 22.0, 12 - 4.5 * s, 22.0), 0.45)
    for (x in intArrayOf(9, 12, 15)) for (y in 17..21) b.set(x, y, 0.22)
    b.pen = Ink.PINK
    b.shade(Mask().fill { x, y -> y <= 16 && ((x - 12) / (7.2 * s)).pow(2) + ((y - 16.0) / 5.0).pow(2) <= 1 }, 0.8)
    if (t < 140) return
    b.pen = Ink.WHITE
    b.shade(Mask().rect(11, 6, 12, 11), 0.6) // the candle
    b.pen = Ink.RED
    b.set(11, 8, 0.3); b.set(12, 9, 0.3) // its stripe
    b.pen = Ink.YELLOW
    val out = t > 1000
    if (!out) {
        // the flame: a drop of light, flickering, leaning as it is blown on
        val lean = if (t > 800) 1 else 0
        val hi = hash(tk(t, 80.0).toDouble()) > 0.4
        b.put(11 + lean, 5, 1.0); b.put(12 + lean, 5, 0.85); b.pen = Ink.ORANGE; b.put(11 + lean, 4, 0.9); b.put(12 + lean, 4, 0.6)
        if (hi) b.put(11 + lean, 3, 0.6)
    } else for (j in 0 until 4) { // a curl of smoke
        val u = ((t - 1000 + j * 180) % 720) / 720
        b.pen = Ink.SILVER
        b.put(rnd(11.5 + 1.6 * sin(u * 7 + j)), rnd(5 - u * 5), 0.45 * (1 - u))
    }
}

// --- moon: an owl on a branch blinks and turns its eyes --------------------------------------------------------------------

private fun owl(b: Buf, t: Double) {
    val s = pop(t)
    b.pen = Ink.GREEN
    b.shade(Mask().rect(2, 21, 22, 22), 0.4) // the branch
    b.pen = Ink.BROWN
    val body = Mask().ellipse(12.0, 13.0, 7.0 * s, 8.6 * s)
        .add(Mask().poly(5.0, 3.0, 9.0, 6.5, 6.0, 8.0)).add(Mask().poly(19.0, 3.0, 15.0, 6.5, 18.0, 8.0)) // ear tufts
    val holes = Mask()
    val shut = t in 1150.0..1300.0
    if (t >= 140) {
        holes.add(Mask().poly(11.0, 12.0, 13.0, 12.0, 12.0, 14.0)) // the beak
        for ((x, y) in listOf(9 to 17, 12 to 18, 15 to 17, 10 to 19, 14 to 19)) holes[x, y] = true // the feathers on its chest
    }
    body.cut(holes)
    b.shade(body, 0.45, holes)
    if (t < 140) return
    // the eyes: big lit rings, dark pupils looking about
    b.pen = Ink.YELLOW
    val look = when { t < 500 -> 0; t < 800 -> -1; t < 1150 -> 1; else -> 0 }
    for (ex in doubleArrayOf(8.5, 15.5)) {
        if (shut) { for (x in rnd(ex) - 2..rnd(ex) + 2) b.set(x, 10, 0.8); continue }
        val eye = Mask().circle(ex, 9.5, 2.9)
        val pupil = Mask().circle(ex + look, 9.5, 1.2)
        eye.cut(pupil)
        b.shade(eye, 0.85, pupil, over = true)
        for (i in pupil.m.indices) if (pupil.m[i]) b.set(i % Grid.N, i / Grid.N, 0.0)
    }
    b.pen = Ink.ORANGE
    for (x in intArrayOf(10, 14)) b.set(x, 21, 0.75) // its feet on the branch
}

// --- moon: counting sheep, one after another jumps the fence -------------------------------------------------------------------

private fun sheep(b: Buf, t: Double) {
    b.pen = Ink.BROWN
    b.shade(Mask().rect(10, 14, 10, 22).rect(14, 14, 14, 22), 0.45) // the posts
    for (x in 7..17) { b.put(x, 16, 0.35); b.put(x, 19, 0.35) } // the rails
    b.pen = Ink.GREEN
    for (x in 1..23) b.put(x, 23, 0.2)
    if (t < 140) return
    val q = ((t - 140) % 1300) / 1300
    val x = -5 + q * 34
    val lift = if (x in 4.0..20.0) 7 * sin((x - 4) / 16 * PI) else 0.0
    val y = 19.5 - lift
    val wool = Mask().circle(x - 2, y, 2.2).add(Mask().circle(x, y - 1, 2.4)).add(Mask().circle(x + 2, y, 2.2))
    b.pen = Ink.WHITE
    b.shade(wool, 0.85, over = true)
    // the head, dark, in front; legs tucked while it flies
    val head = Mask().ellipse(x + 4.2, y - 1.2, 1.4, 1.2)
    b.pen = Ink.SKIN
    b.shade(head, 0.3, over = true)
    b.set(rnd(x + 4.6), rnd(y - 1.6), 0.0)
    val leg = if (lift > 1) 1 else 2
    for (lx in doubleArrayOf(x - 2, x + 2)) for (k in 1..leg) b.set(rnd(lx), rnd(y + 2) + k, 0.35)
}

// --- time: a pocket watch swings on its chain, ticking ------------------------------------------------------------------------

private fun pocketWatch(b: Buf, t: Double) {
    val a = 0.42 * sin((t - 140).coerceAtLeast(0.0) / 360)
    val wx = 12 + 13 * sin(a)
    val wy = 1 + 13 * cos(a)
    b.pen = Ink.AMBER
    for (k in 1..9) b.put(rnd(12 + k * 1.2 * sin(a)), rnd(1 + k * 1.2 * cos(a)), if (k % 2 == 0) 0.55 else 0.35) // the chain
    val face = Mask().circle(wx, wy, 5.2 * pop(t))
    val holes = Mask()
    if (t >= 140) {
        val m = -PI / 2 + tk(t, 120.0) * PI / 15
        holes.add(Mask().seg(wx, wy, wx + 3.8 * cos(m), wy + 3.8 * sin(m), 1.0))
        holes.add(Mask().seg(wx, wy, wx + 2.4 * cos(-PI / 6), wy + 2.4 * sin(-PI / 6), 1.2))
    }
    face.cut(holes)
    b.pen = Ink.CREAM
    b.shade(face, 0.6, holes)
    val rim = 5.2 * pop(t)
    b.tint(Ink.AMBER) { x, y -> hypot(x - wx, y - wy) in rim - 1.2..rim } // the gold case
    b.pen = Ink.AMBER
    b.shade(Mask().rect(rnd(wx - 2 * sin(a)) - 1, rnd(wy - 6.2 * cos(a)), rnd(wx - 2 * sin(a)) + 1, rnd(wy - 5.6 * cos(a))), 0.75) // the crown
    b.pen = Ink.RED
    b.put(rnd(wx), rnd(wy), 0.95)
}

// --- alone: one boat on still water under the moon, someone in it ----------------------------------------------------------------

private fun boat(b: Buf, t: Double) {
    // the moon and its road on the water
    b.pen = Ink.CREAM
    Grid.each { x, y -> if (hypot(x - 17.0, y - 5.0) <= 2.8 && hypot(x - 18.4, y - 4.0) > 2.3) b.put(x, y, 0.7) }
    for (y in 17..23) for (x in 0 until 25) {
        val road = abs(x - 17) <= 1 && (y + tk(t, 220.0)) % 2 == 0
        b.pen = if (road) Ink.CREAM else Ink.BLUE
        if (road) b.put(x, y, 0.55) else if ((x * 3 + y * 7 + tk(t, 300.0)) % 9 == 0) b.put(x, y, 0.2)
    }
    if (t < 140) return
    val tilt = if (tk(t, 550.0) % 2 == 0) 0 else 1
    val hull = Mask().poly(1.5, 14.0 + tilt, 20.5, 14.0 - tilt, 17.0, 19.0, 5.0, 19.0)
    b.pen = Ink.BROWN
    b.shade(hull, 0.6, over = true)
    // the one in it, sitting still, back to us, looking at the moon
    b.pen = Ink.INDIGO
    b.shade(Mask().circle(10.0, 7.6, 1.9).add(Mask().poly(7.0, 14.0, 13.0, 14.0, 12.0, 11.0, 8.0, 11.0)), 0.75)
}

// --- note: a cassette, its reels turning, notes float up out of it ----------------------------------------------------------------

private fun cassette(b: Buf, t: Double) {
    val s = pop(t)
    val body = Mask().rect(rnd(12 - 9.5 * s), 6, rnd(12 + 9.5 * s), 18).add(Mask().poly(7.0, 18.0, 17.0, 18.0, 16.0, 21.0, 8.0, 21.0))
    val holes = Mask()
    if (t >= 140) {
        holes.rect(9, 11, 15, 13) // the window, tape seen through it
        holes.circle(7.0, 12.0, 2.2); holes.circle(17.0, 12.0, 2.2)
    }
    body.cut(holes)
    b.shade(body, 0.5, holes)
    if (t < 140) return
    b.pen = Ink.YELLOW
    for (x in 5..19) b.put(x, 8, 0.75) // the label's line
    // the reels: a hub and three teeth going round
    b.pen = Ink.WHITE
    val a0 = tk(t, 70.0) * PI / 6
    for (cx in intArrayOf(7, 17)) {
        b.put(cx, 12, 0.85)
        for (k in 0 until 3) { val a = a0 + k * 2 * PI / 3; b.put(rnd(cx + 1.4 * cos(a)), rnd(12 + 1.4 * sin(a)), 0.7) }
    }
    b.pen = Ink.BROWN
    for (x in 10..14) b.put(x, 12, 0.25) // the tape across the window
    // notes float up out of it
    if (t > 500) for (k in 0 until 2) {
        val u = ((t - 500 + k * 600) % 1200) / 1200
        b.pen = if (k == 0) Ink.MAGENTA else Ink.CYAN
        b.sprite(NOTE_S, if (k == 0) 6 else 15, 4 - rnd(u * 5), 0.8 * (1 - u))
    }
}

// --- rain: a paper boat sails across a puddle, drops ring it -------------------------------------------------------------------

private fun puddle(b: Buf, t: Double) {
    val water = Mask().ellipse(12.0, 18.0, 11.0 * pop(t), 4.2)
    b.shade(water, 0.2)
    if (t < 140) return
    // drops: falling, then a ring where each lands
    b.pen = Ink.SKY
    for (k in 0 until 3) {
        val q = ((t - 140 + k * 450) % 1350) / 1350
        val cx = intArrayOf(6, 13, 18)[k]
        val cy = intArrayOf(18, 20, 17)[k]
        if (q < 0.35) b.put(cx, rnd(q / 0.35 * cy), 0.85)
        else { val r = (q - 0.35) / 0.65 * 3.2; Grid.each { x, y -> if (abs(hypot((x - cx) / 1.8, (y - cy.toDouble())) - r * 0.6) < 0.35 && water[x, y]) b.put(x, y, 0.7 * (1 - (q - 0.35) / 0.65)) } }
    }
    // the paper boat drifts along, bobbing
    val bx = 4 + tk(t - 140, 160.0) % 17
    val by = 15 + (if (tk(t, 400.0) % 2 == 0) 0 else 1)
    val paper = Mask().poly(bx - 3.5, by.toDouble(), bx + 3.5, by.toDouble(), bx + 2.0, by + 2.0, bx - 2.0, by + 2.0)
        .add(Mask().poly(bx - 0.5, by - 4.5, bx + 0.5, by - 4.5, bx + 2.5, by.toDouble(), bx - 2.5, by.toDouble()))
    b.pen = Ink.WHITE
    b.shade(paper, 0.8, over = true)
}
