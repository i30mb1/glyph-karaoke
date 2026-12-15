package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/*
 * "Think" came up in 151 of the owner's 216 songs ("знаю, думаю, в голове"), the third most of all pictures, and hands in 55:
 * by "the more often, the more looks" (14.12.2026) think gets five looks, hands three. Drawn as in MoreLooks.kt.
 */

/** The looks of this file: (picture, look from 1). */
internal val MORE_LOOKS4: Set<Pair<Pic, Int>> = setOf(
    Pic.THINK to 1, Pic.THINK to 2, Pic.THINK to 3, Pic.THINK to 4,
    Pic.HAND to 1, Pic.HAND to 2,
)

private val QUESTION = listOf("##.", "..#", ".#.", "...", ".#.")
private val BANG = listOf(".#.", ".#.", ".#.", "...", ".#.")
private val HEART_S = listOf(".#.#.", "#####", "#####", ".###.", "..#..")

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

/** A gear round ([cx], [cy]): body to [r], [n] teeth out to [r] + 1.4, turned by [a]. */
private fun gear(cx: Double, cy: Double, r: Double, n: Int, a: Double) = Mask().fill { x, y ->
    val d = hypot(x - cx, y - cy)
    if (d <= r) return@fill true
    if (d > r + 1.5) return@fill false
    val u = ((atan2(y - cy, x - cx) - a) / (2 * PI) * n % 1 + 1) % 1
    u < 0.45
}

// ---------- small, round the word

internal fun decoMore4(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "THINK1" -> { // a little gear turns over the word
            val a = t / 300
            Grid.each { x, y ->
                if (y > 7) return@each
                val d = hypot(x - 12.0, y - 3.5)
                val u = ((atan2(y - 3.5, x - 12.0) - a) / (2 * PI) * 6 % 1 + 1) % 1
                if (abs(d - 1.9) < 0.6 || (d in 2.4..3.4 && u < 0.4)) b.put(x, y, 0.7)
            }
        }
        "THINK2" -> { // a little bulb over the word: dark, then it lights
            val on = (t % 1600) > 700
            for ((x, y) in listOf(11 to 1, 12 to 1, 13 to 1, 10 to 2, 14 to 2, 10 to 3, 14 to 3, 11 to 4, 13 to 4)) b.put(x, y, if (on) 0.9 else 0.35)
            b.put(12, 3, if (on) 1.0 else 0.2)
            b.ink(Ink.SILVER) { b.put(12, 5, 0.45); b.put(12, 6, 0.3) }
            if (on && (t % 1600) < 1000) { b.put(8, 1, 0.6); b.put(16, 1, 0.6) }
        }
        "THINK3" -> { // a question mark over the word bobs, then turns into an exclamation mark
            val got = (t % 1800) > 1100
            b.pen = if (got) Ink.YELLOW else Ink.SKY
            b.sprite(if (got) BANG else QUESTION, 11, 1 + (if (!got && (t / 300) % 2 < 1) 1 else 0), if (got) 0.95 else 0.7)
        }
        "THINK4" -> { // a little open book under the word, a page turning
            for (x in 6..18) if (x != 12) { b.put(x, 20, 0.5); b.put(x, 22, 0.5) }
            b.ink(Ink.RED) { for (x in 6..18) b.put(x, 23, 0.35) }
            val q = ((t % 900) / 900)
            val ex = rnd(12 + 6 * cos(q * PI))
            b.ink(Ink.WHITE) { for (x in minOf(12, ex)..maxOf(12, ex)) b.put(x, 19, 0.85) }
            b.put(12, 21, 0.6)
        }
        "HAND1" -> { // two little hands slide together under the word and hold, a heart over them
            val q = min(1.0, (t % 1600) / 700)
            val l = rnd(4 + q * 5)
            val r = rnd(18 - q * 5)
            b.ink(Ink.BLUE) { for (x in 1..l) b.put(x, 21, 0.4) }
            b.ink(Ink.ROSE) { for (x in r..23) b.put(x, 21, 0.4) }
            for (y in 20..22) { b.put(l + 1, y, 0.7); b.put(r - 1, y, 0.7) }
            if (q >= 1 && (t % 1600) < 1300) b.ink(Ink.RED) { b.put(12, 18, 0.9); b.put(11, 17, 0.7); b.put(13, 17, 0.7) }
        }
        "HAND2" -> { // two little palms clap under the word
            val d = rnd(3 * abs(cos(t / 300 * PI / 2)))
            for (y in 18..23) { b.put(11 - d, y, 0.7); b.put(13 + d, y, 0.7) }
            if (d == 0) b.ink(Ink.YELLOW) { for ((x, y) in listOf(9 to 17, 15 to 17, 12 to 16)) b.put(x, y, 0.8) }
        }
        else -> return decoHeart(pic, pv, b, t)
    }
    return true
}

// ---------- big, on the whole matrix

internal fun bigMore4(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "THINK1" -> gears(b, t)
        "THINK2" -> idea(b, t)
        "THINK3" -> question(b, t)
        "THINK4" -> book(b, t)
        "HAND1" -> holdHands(b, t)
        "HAND2" -> clap(b, t)
        else -> return bigHeart(pic, pv, b, t)
    }
    return true
}

// --- think: two gears, still, then they catch and turn faster and faster -------------------------------------------------------

private fun gears(b: Buf, t: Double) {
    val s = pop(t)
    // the turn: starts at 300 ms and speeds up
    val u = (t - 300).coerceAtLeast(0.0) / 1000
    val a = 1.6 * u * u + 0.8 * u
    val big = gear(9.5, 14.0, 5.4 * s, 8, a)
    val small = gear(17.6, 6.6, 3.0 * s, 6, -a * 9 / 6 + 0.3)
    val holes = Mask().circle(9.5, 14.0, 1.6).circle(17.6, 6.6, 0.9)
    big.cut(holes); small.cut(holes)
    b.shade(big, 0.55, holes)
    b.ink(Ink.AMBER) { b.shade(small, 0.7, holes, over = true) }
    // a spark flies off once they are going fast
    if (t > 1100) { b.pen = Ink.YELLOW; val k = tk(t, 160.0) % 3; b.plus(intArrayOf(20, 22, 4)[k], intArrayOf(14, 11, 4)[k], 0.8) }
}

// --- think: a light bulb, dark, flickers twice, then lights for real and shines ---------------------------------------------------

private fun idea(b: Buf, t: Double) {
    val s = pop(t)
    val on = t > 1050 || t in 650.0..720.0 || t in 850.0..900.0
    val glass = Mask().circle(12.0, 9.5, 6.2 * s).add(Mask().rect(9, 14, 15, 16))
    val holes = Mask()
    if (t >= 140) for ((x, y) in listOf(10 to 11, 11 to 10, 12 to 11, 13 to 10, 14 to 11)) holes[x, y] = true // the filament
    glass.cut(holes)
    b.shade(glass, if (on) 0.85 else 0.28, holes)
    if (t >= 140) b.ink(Ink.ORANGE) { for ((x, y) in listOf(10 to 11, 11 to 10, 12 to 11, 13 to 10, 14 to 11)) b.set(x, y, if (on) 1.0 else 0.45) }
    // the screw base, its threads
    b.ink(Ink.SILVER) { for (y in 17..21) for (x in 10..14) b.set(x, y, if (y % 2 == 0) 0.6 else 0.35) }
    b.ink(Ink.SILVER) { b.set(12, 22, 0.5) }
    // rays, turning slowly, once it is on
    if (t > 1050) {
        val a0 = (t - 1050) / 900
        for (k in 0 until 8) {
            val a = a0 + k * PI / 4
            if (sin(a) > 0.5) continue // none down over the base
            for (r in listOf(8.2, 9.4)) b.put(rnd(12 + r * cos(a)), rnd(9.5 + r * sin(a)), if (r < 9) 0.7 else 0.4)
        }
    }
}

// --- think: a big question mark bobs and tilts, then flips into an exclamation mark with a ring of light -----------------------

private fun question(b: Buf, t: Double) {
    val got = t > 1000
    val bob = if (got) 0 else rnd(sin(t / 220))
    val m = Mask()
    if (!got) {
        m.fill { x, y ->
            val d = hypot(x - 12.0, y - 7.5 - bob)
            val a = atan2(y - 7.5 - bob, x - 12.0)
            abs(d - 4.0) < 1.25 && (a <= PI / 2 + 0.2 || a >= 2.6)
        }
        // the hook's tail: from the arc's bottom down the middle
        m.rect(11, rnd(11.0 + bob), 13, rnd(15.0 + bob))
        m.cut(Mask().rect(0, rnd(13.0 + bob), 10, 24))
        m.cut(Mask().fill { x, y -> x < 11 && y > 8 + bob && y < 13 + bob })
    } else {
        m.add(Mask().poly(10.5, 2.0, 13.5, 2.0, 12.8, 15.0, 11.2, 15.0))
    }
    m.add(Mask().circle(12.0, 19.0 + bob, 1.6))
    b.pen = if (got) Ink.YELLOW else Ink.SKY
    b.shade(m, if (got) 0.9 else 0.65)
    if (got && t < 1450) { val r = 4 + (t - 1000) / 450 * 8; Grid.each { x, y -> if (abs(hypot(x - 12.0, y - 11.0) - r) < 0.5) b.put(x, y, 0.6 * (1 - (t - 1000) / 450)) } }
}

// --- think: an open book, the pages turn one after another ---------------------------------------------------------------

private fun book(b: Buf, t: Double) {
    val s = pop(t)
    // the two pages, sagging a little toward the spine, lines of text dark on them
    val pages = Mask().fill { x, y ->
        val dx = abs(x - 12)
        val top = 7 + (if (dx <= 1) 1 else 0)
        x != 12 && dx <= rnd(10 * s) && y in top..18
    }
    val lines = Mask()
    if (t >= 140) for (y in 9..16 step 2) for (x in 3..21) if (abs(x - 12) >= 2 && hash((x * 7 + y).toDouble()) > 0.2) lines[x, y] = true
    pages.cut(lines)
    b.shade(pages, 0.6, lines)
    b.ink(Ink.RED) { b.shade(Mask().rect(1, 19, 23, 20), 0.4) } // the cover under them
    if (t < 300) return
    // a page lifting off the right and over to the left
    val q = ((t - 300) % 700) / 700
    val ex = 12 + 10 * cos(q * PI)
    val lift = 3 * sin(q * PI)
    val flip = Mask().poly(12.0, 7.0, ex, 7.0 - lift, ex, 18.0 - lift, 12.0, 18.0)
    b.ink(Ink.WHITE) { b.shade(flip, 0.85, over = true) }
}

// --- hands: two arms reach in from the sides, the hands meet and hold, a heart comes up over them -----------------------------

private fun holdHands(b: Buf, t: Double) {
    val reach = min(1.0, floor(t / 70) / 9)
    val held = t > 650
    val m = Mask()
    val sleeve = 12 - (2.6 + 9 * (1 - reach)) - 4.4 // where the left one ends
    for (s in intArrayOf(-1, 1)) {
        val hx = 12 + s * (2.6 + 9 * (1 - reach))
        m.add(Mask().rect(rnd(min(hx, 12 + s * 13.0)), 15, rnd(maxOf(hx, 12 + s * 13.0)), 18)) // the arm, level
        m.add(Mask().ellipse(hx, 15.0, 3.2, 3.2)) // the hand
        m.add(Mask().rect(rnd(hx - s * 1.2), 10, rnd(hx - s * 0.2), 11)) // the thumb on top
    }
    val holes = Mask()
    if (held) for (y in 13..17) { holes[10, y] = true; holes[12, y] = true; holes[14, y] = true } // the fingers laced
    m.cut(holes)
    b.shade(m, 0.6, holes)
    b.tint(Ink.BLUE) { x, _ -> x < sleeve }
    b.tint(Ink.ROSE) { x, _ -> 24 - x < sleeve }
    if (t > 850) {
        val big = ((t - 850) % 600) < 110
        b.ink(Ink.RED) { b.sprite(HEART_S, 10, if (big) 4 else 5, 0.9) }
    }
}

// --- hands: two palms clap three times, the air bursting out where they meet -----------------------------------------------

private fun clap(b: Buf, t: Double) {
    val u = (t - 200).coerceAtLeast(0.0)
    val gap = if (t < 200) 5.0 else 5 * abs(cos(u / 500 * PI))
    for (s in intArrayOf(-1, 1)) {
        val inner = rnd(12 + s * (1 + gap))
        val cols = (0..6).map { inner + s * it }
        val palm = Mask()
        for (x in cols) for (y in 11..19) palm[x, y] = true
        for ((k, top) in listOf(6, 4, 5, 7).withIndex()) for (y in top..10) palm[cols[k * 2], y] = true // four fingers
        for (y in 20..24) for (x in cols.subList(1, 6)) palm[x, y] = true // the wrist
        for (k in 0..2) palm[cols[6] + s * (1 + k / 2), 15 - k] = true // the thumb, out
        b.shade(palm, 0.6)
        b.tint(Ink.BLUE) { _, y -> y >= 22 } // the cuffs
    }
    // the burst at each clap
    val phase = (u % 500) / 500
    if (t > 200 && (phase < 0.25 || phase > 0.95)) {
        val k = if (phase > 0.95) 0.0 else phase / 0.25
        for ((dx, dy) in listOf(0 to -1, -1 to -1, 1 to -1)) {
            val r = 2 + k * 3
            b.ink(Ink.YELLOW) { b.put(rnd(12 + dx * r * 0.9), rnd(4 + dy * r), 0.9 * (1 - k)) }
        }
    }
}
