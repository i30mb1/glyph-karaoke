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
 * Pictures for words the owner's songs say often and nothing showed (14.12.2026, by the cache of 216 songs): "знаю, думаю,
 * мысли, в голове" (50+ songs), "руки", "город", "друг". Drawn as BigPics.kt: crisp, lit with [shade], a little story in 1.7 s.
 */

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

// ---------- small, round the word

internal fun decoNew(pic: Pic, b: Buf, t: Double) {
    when (pic) {
        Pic.THINK -> { // thought bubbles rise from the word to a cloud, a light comes on in it
            val q = t % 1800
            if (q > 0) b.ink(Ink.ICE) { b.put(15, 7, 0.6) }
            if (q > 300) b.ink(Ink.ICE) { b.put(17, 5, 0.7) }
            if (q > 600) Grid.each { x, y -> if (y <= 4 && abs(hypot((x - 19.5) / 1.6, y - 2.0) - 1.9) < 0.5) b.ink(Ink.ICE) { b.put(x, y, 0.65) } }
            if (q > 900) { b.put(19, 2, 0.95); b.put(20, 2, 0.95) }
        }
        Pic.HAND -> { // a little hand under the word waves
            val w = if ((t / 260) % 2 < 1) 0 else 1
            for (y in 20..23) for (x in 10..13) b.put(x, y, 0.6)
            for (k in 0..3) for (y in 17..19) b.put(10 + k + (if (y == 17) w else 0), y, if (k % 2 == 0) 0.75 else 0.6)
            b.put(9, 20, 0.6); b.put(8, 19, 0.5) // the thumb
            b.ink(Ink.ICE) { b.put(16, 18 - w, 0.35); b.put(17, 19 - w, 0.35) }
        }
        Pic.CITY -> { // a skyline under the word, its windows lighting here and there
            val roofs = intArrayOf(20, 18, 18, 21, 19, 17, 17, 20, 19, 19, 22, 18, 18, 20, 21)
            for ((i, top) in roofs.withIndex()) {
                val x = 5 + i
                for (y in top..23) {
                    val win = (y - top) % 2 == 1 && i % 2 == 1
                    val on = win && hash((x * 31 + y + tk(t, 400.0) * 7).toDouble()) > 0.55
                    b.ink(if (on) Ink.YELLOW else Ink.INDIGO) { b.put(x, y, if (on) 0.95 else if (win) 0.15 else 0.4) }
                }
            }
        }
        Pic.FRIEND -> { // two little figures under the word jump up and high-five
            val q = (t % 1200) / 1200
            val up = if (q < 0.4) rnd(2 * sin(q / 0.4 * PI)) else 0
            for ((cx, s) in listOf(9 to 1, 15 to -1)) {
                b.ink(Ink.SKIN) { b.put(cx, 18 - up, 0.85) } // the head
                b.ink(if (s > 0) Ink.MINT else Ink.ORANGE) {
                    for (y in 19..21) b.put(cx, y - up, 0.6)
                    b.put(cx - 1, 23 - up, 0.5); b.put(cx + 1, 23 - up, 0.5); b.put(cx, 22 - up, 0.5)
                    b.put(cx + s, 18 - up, 0.6); b.put(cx + 2 * s, 17 - up, 0.6) // the arm up to the other
                }
            }
            if (up >= 1) b.ink(Ink.YELLOW) { b.plus(12, 15, 0.9) }
        }
        else -> {}
    }
}

// ---------- big, on the whole matrix

internal fun bigPic5(pic: Pic, b: Buf, t: Double): Boolean {
    when (pic) {
        Pic.THINK -> thinker(b, t)
        Pic.HAND -> wave(b, t)
        Pic.CITY -> skyline(b, t)
        Pic.FRIEND -> buddies(b, t)
        else -> return false
    }
    return true
}

// --- think: a face looks up and to the side, hmm-ing, thought bubbles rise to a cloud, and a light bulb comes on: got it ------

private fun thinker(b: Buf, t: Double) {
    val s = pop(t)
    val face = Mask().circle(10.0, 14.0, 7.6 * s)
    val holes = Mask()
    val got = t > 1150
    if (t >= 140) {
        // eyes: dark, the pupils (lit) up and to the right while it thinks
        for (ex in intArrayOf(7, 12)) for (y in 11..12) for (x in ex..ex + 1) holes[x, y] = true
        // the mouth: a little line, off to one side ("hmm"), a smile once it has the idea
        if (got) { holes[8, 18] = true; holes[9, 19] = true; holes[10, 19] = true; holes[11, 18] = true }
        else for (x in 10..12) holes[x, 18] = true
    }
    face.cut(holes)
    b.shade(face, 0.55, holes)
    if (t < 140) return
    val look = if (got) 0 else 1
    for (ex in intArrayOf(7, 12)) b.ink(Ink.WHITE) { b.set(ex + look, 11 + (1 - look), 0.95) }
    // thought bubbles: small, bigger, then the bulb
    if (t > 400) b.ink(Ink.ICE) { b.put(17, 8, 0.7) }
    if (t > 600) b.ink(Ink.ICE) { b.shade(Mask().circle(18.6, 5.8, 1.1), 0.75) }
    if (t > 850) {
        val bulb = Mask().circle(20.0, 2.6, 2.2).add(Mask().rect(19, 4, 21, 5)).cut(Mask().rect(0, 6, 24, 24))
        b.ink(if (got) Ink.YELLOW else Ink.ICE) { b.shade(bulb, if (got) 0.95 else 0.35) }
        if (got && t < 1500) for ((x, y) in listOf(16 to 1, 23 to 2, 17 to 4, 23 to 5)) b.put(x, y, 0.7)
    }
}

// --- hands: an open hand comes up and waves hello, the fingers leaning with each wave, the air swishing beside it ----------

private fun wave(b: Buf, t: Double) {
    val rise = if (t < 140) 0 else rnd(7 * (1 - min(1.0, (t - 140) / 260)))
    val sw = if (t < 400) 0.0 else 2.2 * sin((t - 400) / 170)
    // the hand upright, every row leaning by how high it is: the fingertips sway most
    val hand = Mask()
    fun row(y: Int, x0: Int, x1: Int) { val yy = y + rise; val dx = rnd(sw * (22 - y) / 16.0); for (x in x0..x1) hand[x + dx, yy] = true }
    for (y in 21..24) row(y, 9, 15) // the wrist
    for (y in 11..20) row(y, 7, 17) // the palm
    for ((x, top) in listOf(7 to 7, 10 to 3, 13 to 4, 16 to 7)) for (y in top..10) row(y, x, x + 1) // the fingers
    for (k in 0..4) row(17 - k, 5 - k / 2, 6 - k / 2) // the thumb, out to the side
    val holes = Mask()
    for (x in 9..14) holes[x + rnd(sw * (22 - 15) / 16.0), 15 + rise] = true // a line across the palm
    hand.cut(holes)
    b.shade(hand, 0.6, holes)
    // the swish of each wave, beside the fingertips
    if (t > 400 && abs(sw) > 1.2) {
        val side = if (sw > 0) 1 else -1
        for (k in 0..2) b.ink(Ink.ICE) { b.put(12 + side * (9 + k / 2), 3 + k * 2, 0.45) }
    }
}

// --- city: night falls on a skyline, the windows light up one by one, the moon comes out ------------------------------------

private fun skyline(b: Buf, t: Double) {
    // the buildings: (left, right, roof)
    val blocks = listOf(Triple(1, 4, 14), Triple(5, 9, 8), Triple(10, 12, 12), Triple(13, 17, 5), Triple(18, 20, 10), Triple(21, 23, 15))
    val up = min(1.0, floor(t / 70) / 5)
    val city = Mask()
    for ((i, blk) in blocks.withIndex()) {
        val (l, r, roof) = blk
        val top = rnd(24 - (24 - roof) * min(1.0, up * (1 + i * 0.15)))
        city.rect(l, top, r, 23)
    }
    city.rect(15, 2, 15, 4) // a mast on the tall one
    b.ink(Ink.INDIGO) { b.shade(city, 0.3) }
    if (t < 140) return
    // the windows: every other cell in rows, lit one after another in a fixed shuffle
    val lit = ((t - 300) / 18).toInt()
    for ((l, r, roof) in blocks) for (y in roof + 2..21 step 2) for (x in l + 1..r - 1 step 2) {
        val order = (hash((x * 13 + y * 7).toDouble()) * 60).toInt()
        if (order < lit) b.ink(Ink.YELLOW) { b.set(x, y, if (hash((x + y * 3 + tk(t, 700.0)).toDouble()) > 0.1) 0.95 else 0.5) }
        else b.ink(Ink.INDIGO) { b.set(x, y, 0.08) }
    }
    // the moon, and the mast's light blinking
    if (t > 700) Grid.each { x, y -> if (hypot(x - 20.5, y - 4.0) <= 2.6 && hypot(x - 21.8, y - 3.0) > 2.1 && !city[x, y]) b.ink(Ink.CREAM) { b.put(x, y, 0.7) } }
    if ((t / 500) % 2 < 1) b.ink(Ink.RED) { b.set(15, 1, 0.95) }
}

// --- friend: two buddies walk in from both sides, jump and high-five with a spark, then stand together -----------------------

private fun buddies(b: Buf, t: Double) {
    val come = min(1.0, floor(t / 80) / 7)
    val hop = if (t in 650.0..950.0) rnd(3 * sin((t - 650) / 300 * PI)) else 0
    val five = t > 700
    for ((home, s) in listOf(7.5 to 1, 16.5 to -1)) {
        val cx = home - s * 9 * (1 - come)
        val y0 = -hop.toDouble()
        val body = Mask().circle(cx, 7.5 + y0, 2.8) // the head
            .add(Mask().rect(rnd(cx - 2.5), rnd(11.5 + y0), rnd(cx + 2.5), rnd(18 + y0))) // the body
            .add(Mask().rect(rnd(cx - 2.5), rnd(19 + y0), rnd(cx - 1.0), rnd(23 + y0)))
            .add(Mask().rect(rnd(cx + 1.0), rnd(19 + y0), rnd(cx + 2.5), rnd(23 + y0))) // the legs
        // one arm: down, then up to the middle for the five
        val (ax, ay) = if (five) (12.0 - s * 1.0) to (4.0 + y0) else (cx + s * 4.0) to (17.0 + y0)
        body.add(Mask().seg(cx + s * 2.0, 12.5 + y0, ax, ay, 0.7))
        val holes = Mask()
        holes[rnd(cx + s * 1.0), rnd(7 + y0)] = true // the eye, toward the other
        val mouth = rnd(9 + y0)
        holes[rnd(cx + s * 1.0), mouth] = true; holes[rnd(cx + s * 2.0), mouth - 1] = true // a smile
        body.cut(holes)
        b.ink(if (s > 0) Ink.MINT else Ink.ORANGE) { b.shade(body, 0.55, holes, over = true) }
        val head = Mask().circle(cx, 7.5 + y0, 2.8)
        b.tint(Ink.SKIN) { x, y -> body[x, y] && head[x, y] }
        b.tint(Ink.BLUE) { x, y -> body[x, y] && y >= rnd(19 + y0) } // the jeans
    }
    if (five && t < 1100) b.ink(Ink.YELLOW) { val k = (t - 700) / 400; b.plus(12, 3, 1 - k * 0.5); if (k > 0.3) { b.put(9, 1, 0.6); b.put(15, 1, 0.6) } }
    for (x in 0..24) b.ink(Ink.SILVER) { b.put(x, 24, 0.15) }
}
