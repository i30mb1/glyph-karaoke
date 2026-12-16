package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Ten more looks of the heart (15.12.2026, the owner: "about love there should be lots of different ones"): the heart came up
 * in 186 of the owner's 216 songs, more than any other picture, so a song with it deals sixteen looks in turn. Each is a little
 * love story, small round the word and big after the line: Cupid's arrow, a heart padlock and its key, a heart drawn on fogged
 * glass, two puzzle halves, a heart loading to 100 %, a sprout, a heart in cupped hands, heart fireworks, heart bubbles and a
 * love letter. Drawn as in MoreLooks.kt.
 */

/** The looks of this file: (picture, look from 1). */
internal val HEART_LOOKS: Set<Pair<Pic, Int>> = (6..15).map { Pic.HEART to it }.toSet()

private val HEART_S = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val LOCK_S = listOf(".#.#.", "#####", "##.##", ".###.", "..#..")
private val HEART_7 = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")
private val HEART_3 = listOf("#.#", "###", ".#.")
private val HEART_2 = listOf("#.#", ".#.")

/** The outline of [HEART_7], in the order a finger draws it: from the dip on top, left first and round. */
private val HEART_7_PATH = listOf(3 to 1, 2 to 0, 1 to 0, 0 to 1, 0 to 2, 1 to 3, 2 to 4, 3 to 5, 4 to 4, 5 to 3, 6 to 2, 6 to 1, 5 to 0, 4 to 0)

/** The heart curve at size [s] round ([cx], [cy]). */
private fun heartBody(cx: Double, cy: Double, s: Double) = mask { x, y ->
    val px = (x - cx) / s
    val py = -(y - cy) / s
    (px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0
}

/** The heart drawn as a line: x and y (down) at [a] (0 the dip on top, pi the tip), about -16..16 by -12..17. */
private fun curveX(a: Double) = 16 * sin(a).pow(3)
private fun curveY(a: Double) = -(13 * cos(a) - 5 * cos(2 * a) - 2 * cos(3 * a) - cos(4 * a))

private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** The cells of [m] with a side outside it. */
private fun edge(m: Mask) = mask { x, y -> m[x, y] && !(m[x - 1, y] && m[x + 1, y] && m[x, y - 1] && m[x, y + 1]) }

private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)

// ---------- small, round the word

internal fun decoHeart(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "HEART6" -> { // Cupid's arrow flies in from the left and sticks in a dim heart over the word: it lights up
            val u = t % 1700
            val hit = 520.0
            val tip = if (u < hit) -3 + u / hit * 19 else 16.0
            b.sprite(HEART_S, 10, 1, if (u < hit) 0.35 else 0.95 - 0.25 * up(u, hit, 400.0))
            b.ink(Ink.AMBER) { b.soft(tip - 10, 3.0, tip - 1, 3.0, 0.55) }
            b.pen = Ink.SILVER
            b.dot(tip, 3.0, 0.95); b.dot(tip - 1, 2.0, 0.7); b.dot(tip - 1, 4.0, 0.7)
            b.pen = Ink.CYAN
            b.dot(tip - 10, 2.0, 0.45); b.dot(tip - 10, 4.0, 0.45); b.dot(tip - 9, 2.0, 0.35); b.dot(tip - 9, 4.0, 0.35)
            if (u > hit && u < hit + 500) { b.pen = Ink.YELLOW; val f = 1 - (u - hit) / 500; b.plus(17, 1, 0.85 * f); b.plus(7, 5, 0.7 * f) }
        }
        "HEART7" -> { // a heart padlock over the word: a key slides in, turns, the shackle springs open and the heart lights
            val u = t % 1800
            val open = u > 950
            b.sprite(LOCK_S, 10, 3, if (open) 1.0 - 0.2 * up(u, 950.0, 400.0) else 0.55)
            val shackle = if (open) listOf(13 to 0, 14 to 0, 15 to 0, 15 to 1, 13 to 1, 13 to 2) else listOf(11 to 0, 12 to 0, 13 to 0, 11 to 1, 13 to 1, 11 to 2, 13 to 2)
            b.ink(Ink.SILVER) { for ((x, y) in shackle) b.put(x, y, 0.5) }
            val kx = rnd(23 - 6 * ease(u / 500))
            b.pen = Ink.AMBER
            for (x in 13 until kx) b.put(x, 5, 0.8)
            if (u > 700) { for (y in 4..6) b.put(kx + 1, y, 0.8) } // turned: the bow seen edge on
            else for ((x, y) in listOf(kx + 1 to 4, kx to 5, kx + 2 to 5, kx + 1 to 6)) b.put(x, y, 0.8)
            if (open && u < 1350) b.ink(Ink.YELLOW) { b.plus(9, 1, 0.85 * (1 - (u - 950) / 400)) }
        }
        "HEART8" -> { // under the word a finger draws a heart on fogged glass, then drops run down from it
            val u = t % 2000
            val n = clamp(floor((u - 100) / 60) + 1, 0.0, HEART_7_PATH.size.toDouble()).toInt()
            val cleared = HEART_7_PATH.take(n).map { (c, r) -> 9 + c to 18 + r }.toMutableSet()
            for ((k, x) in listOf(9, 15).withIndex()) {
                val s = 1050.0 + k * 200
                if (u > s && u < 1450) for (y in 21..min(23, 21 + flr((u - s) / 140))) cleared += x to y
            }
            val thin = up(u, 1450.0, 250.0)
            b.ink(Ink.SKY) { for (y in 18..23) for (x in 7..17) if (x to y !in cleared) b.put(x, y, (0.26 + 0.06 * noise(x * 0.5, y * 0.5)) * (1 - 0.7 * thin)) }
            if (thin > 0) for ((c, r) in HEART_7_PATH) b.put(9 + c, 18 + r, 0.9 * thin)
            if (n in 1 until HEART_7_PATH.size) { val (c, r) = HEART_7_PATH[n - 1]; b.ink(Ink.SKIN) { b.put(9 + c, 18 + r, 1.0) } }
            for ((k, x) in listOf(9, 15).withIndex()) {
                val s = 1050.0 + k * 200
                if (u > s && u < s + 420) b.ink(Ink.CYAN) { b.dot(x.toDouble(), 21 + (u - s) / 140, 0.75) }
            }
        }
        "HEART9" -> { // two puzzle halves of a heart slide in over the word and click together with a spark
            val u = t % 1600
            val d = if (u < 600) rnd(3 * (1 - ease(u / 600))) else 0
            val v = if (u < 600) 0.55 else if (u < 750) 1.0 else 0.85
            for (r in HEART_7.indices) for (c in HEART_7[r].indices) if (HEART_7[r][c] == '#') {
                val left = c <= 2 || (c == 3 && r in 2..3)
                b.ink(if (left && u < 750) Ink.PINK else Ink.RED) { b.put(9 + c + if (left) -d else d, 1 + r, v) }
            }
            if (u in 600.0..900.0) b.ink(Ink.YELLOW) { b.plus(12, 0, 0.9 * (1 - (u - 600) / 300)) }
        }
        "HEART10" -> { // a heart over the word loads column by column, a bar under the word with it; at 100 % it flashes
            val u = t % 1800
            val p = when { u < 300 -> u / 300 * 0.4; u < 520 -> 0.4; u < 900 -> 0.4 + (u - 520) / 380 * 0.6; else -> 1.0 }
            val full = u >= 900
            val f = p * 7
            for (r in HEART_7.indices) for (c in HEART_7[r].indices) if (HEART_7[r][c] == '#') {
                val v = when { full -> if (u < 1050) 1.0 else 0.85; c < flr(f) -> 0.8; c == flr(f) -> 0.22 + 0.58 * (f - c); else -> 0.22 }
                b.put(9 + c, 1 + r, v)
            }
            b.ink(Ink.GREEN) { for (x in 8..16) b.put(x, 19, if (x - 8 < p * 9) (if (full && u < 1050) 1.0 else 0.65) else 0.2) }
            if (full && u < 1300) { b.pen = Ink.YELLOW; val q = (u - 900) / 400; b.plus(6, 3, 0.8 * (1 - q)); b.plus(18, 3, 0.8 * (1 - q)) }
        }
        "HEART11" -> { // under the word a sprout comes up and opens into a little heart
            val u = t % 1800
            b.ink(Ink.BROWN) { for (x in 10..14) b.put(x, 24, 0.35) }
            val g = ease(u / 450)
            if (g > 0) b.ink(Ink.GREEN) { b.soft(12.0, 23.0, 12.0, 23 - 2.5 * g, 0.55) }
            if (u > 350) b.ink(Ink.GREEN) { b.put(11, 23, 0.5); b.put(13, 22, 0.5) }
            if (u > 500 && u < 650) b.put(12, 20, 0.8)
            if (u in 650.0..800.0) b.sprite(HEART_3, 11, 19, 0.85)
            if (u > 800) b.sprite(HEART_S, 10, 17, 0.85 + 0.15 * sin((u - 800) / 160))
        }
        "HEART12" -> { // under the word two cupped hands hold a heart, and it glows
            b.ink(Ink.SKIN) { for ((x, y) in CUP_S) b.put(x, y, 0.45) }
            val glow = 0.5 + 0.5 * sin(t / 260)
            b.sprite(HEART_S, 10, 17, 0.7 + 0.25 * glow)
            b.ink(Ink.PINK) { for ((x, y) in listOf(8 to 17, 16 to 17, 7 to 19, 17 to 19)) b.put(x, y, 0.15 + 0.35 * glow) }
        }
        "HEART13" -> { // a rocket goes up over the word and bursts into a heart of sparks
            val u = t % 1700
            val boom = 450.0
            if (u < boom) {
                val y = 7 - 4.5 * (1 - (1 - u / boom).pow(2))
                b.ink(Ink.YELLOW) { b.dot(12.0, y, 0.95) }
                b.pen = Ink.ORANGE
                b.soft(12.0, y + 1, 12.0, min(7.5, y + 3), 0.5, 0.05)
            } else {
                val e = 1 - (1 - up(u, boom, 350.0)).pow(3)
                val fade = 0.95 * (1 - up(u, 900.0, 650.0))
                for ((i, rc) in HEART_7_PATH.withIndex()) {
                    val (c, r) = rc
                    val tw = if (u > 900 && hash(i * 7 + flr(u / 80)) < 0.3) 0.5 else 1.0
                    b.pen = if (i % 2 == 0) Ink.RED else Ink.PINK
                    b.dot(12 + (9 + c - 12) * e, 2.5 + (r - 2.5) * e + 0.6 * up(u, 800.0, 800.0), fade * tw)
                }
            }
        }
        "HEART14" -> for (k in 0..1) { // little heart bubbles rise over the word and pop
            val u = (t + k * 800) % 1600
            val x0 = if (k == 0) 8 else 14
            b.pen = if (k == 0) Ink.PINK else Ink.SKY
            if (u < 1000) {
                val y = 5 - flr(u / 1000 * 4.99)
                val x = x0 + rnd(0.6 * sin(u / 180 + k))
                b.sprite(HEART_3, x, y, 0.45); b.ink(Ink.WHITE) { b.put(x, y, 0.95) }
            } else if (u < 1350) {
                val q = (u - 1000) / 350
                val cx = x0 + 1.0
                for ((dx, dy) in listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)) b.dot(cx + dx * (0.8 + 1.4 * q), 2.0 + dy * (0.8 + 1.2 * q), 0.8 * (1 - q))
            }
        }
        "HEART15" -> { // under the word a letter: its heart seal glows, the flap opens and little hearts fly out
            val u = t % 1900
            b.pen = Ink.CREAM
            for (y in 19..23) for (x in 8..16) b.put(x, y, 0.3)
            val open = u > 600
            if (open) { b.soft(8.0, 19.0, 12.0, 17.0, 0.4); b.soft(12.0, 17.0, 16.0, 19.0, 0.4) }
            else {
                b.soft(8.0, 19.0, 12.0, 21.5, 0.75); b.soft(12.0, 21.5, 16.0, 19.0, 0.75)
                b.ink(Ink.RED) { b.put(12, 22, 0.6 + 0.35 * (0.5 + 0.5 * sin(u / 120))) }
            }
            if (open) for (k in 0..3) {
                val q = up(u, 650.0 + k * 250, 550.0)
                if (q <= 0 || q >= 1) continue
                val tx = if (k % 2 == 0) 3.0 else 19.0
                b.ink(if (k % 2 == 0) Ink.RED else Ink.PINK) { b.sprite(HEART_2, rnd(11 + (tx - 11) * q), rnd(19 - 1.5 * sin(q * PI)), 1.0 - 0.6 * q * q) }
            }
        }
        else -> return false
    }
    return true
}

/** Two little cupped hands under the word, a dark line where they meet. */
private val CUP_S = listOf(7 to 20, 17 to 20, 7 to 21, 8 to 21, 16 to 21, 17 to 21, 8 to 22, 9 to 22, 10 to 22, 11 to 22, 13 to 22, 14 to 22, 15 to 22, 16 to 22, 9 to 23, 10 to 23, 11 to 23, 13 to 23, 14 to 23, 15 to 23)

// ---------- big, on the whole matrix

internal fun bigHeart(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "HEART6" -> heartArrow(b, t)
        "HEART7" -> heartLock(b, t)
        "HEART8" -> heartFog(b, t)
        "HEART9" -> heartPuzzle(b, t)
        "HEART10" -> heartLoad(b, t)
        "HEART11" -> heartSprout(b, t)
        "HEART12" -> heartHands(b, t)
        "HEART13" -> heartFireworks(b, t)
        "HEART14" -> heartBubbles(b, t)
        "HEART15" -> heartLetter(b, t)
        else -> return false
    }
    return true
}

// --- heart: a dim heart waits; Cupid's arrow flies in, pierces it and quivers, the heart flares and beats --------------------------

private fun heartArrow(b: Buf, t: Double) {
    val hit = 620.0
    val dx = 0.866
    val dy = -0.5
    // the flight: in from off the disc at the bottom left, at an even speed; stuck, the tail quivers
    val back = (1 - up(t, 180.0, hit - 180)) * 26
    val w = if (t > hit) 0.9 * sin((t - hit) / 28) * exp(-(t - hit) / 220) else 0.0
    val tipX = 21.1 - dx * back - 0.25 * w * 0.5
    val tipY = 7.25 - dy * back - 0.25 * w * 0.866
    val tailX = tipX - dx * 20 + w * 0.5
    val tailY = tipY - dy * 20 + w * 0.866
    val ux = (tipX - tailX) / 20
    val uy = (tipY - tailY) / 20
    val nx = -uy
    val ny = ux
    if (t > hit && t < hit + 500) { val q = (t - hit) / 500; b.ink(Ink.ROSE) { b.ring(12.0, 12.5, 6.5 + q * 6, 1.0, 0.5 * (1 - q)) } }
    if (t >= 180) {
        b.ink(Ink.AMBER) { b.soft(tailX, tailY, tipX - ux, tipY - uy, 0.7) }
        b.ink(Ink.SILVER) { b.dot(tipX, tipY, 1.0) }
        for (sgn in intArrayOf(-1, 1)) {
            b.ink(Ink.SILVER) { b.soft(tipX, tipY, tipX - ux * 1.8 + sgn * nx * 1.3, tipY - uy * 1.8 + sgn * ny * 1.3, 0.95, 0.75) }
            for (k in 0..2) {
                val px = tailX + ux * (0.3 + k * 0.9)
                val py = tailY + uy * (0.3 + k * 0.9)
                b.ink(Ink.CYAN) { b.soft(px, py, px - ux * 1.3 + sgn * nx * 1.2, py - uy * 1.3 + sgn * ny * 1.2, 0.5, 0.3) }
            }
        }
    }
    val beat = t > hit + 300 && (t - hit - 300) % 450 < 100
    val base = if (t < hit) 0.4 else 0.82 - 0.14 * up(t, hit, 300.0)
    b.shade(heartBody(12.0, 12.5, (if (beat) 5.7 else 5.2) * pop(t)), base, over = true)
    if (t >= hit) b.ink(Ink.WHITE) { b.put(9, 9, 1.0); b.put(10, 8, 0.85) }
    b.pen = Ink.YELLOW
    if (t > hit) listOf(4 to 7, 20 to 17, 8 to 21, 16 to 3).forEachIndexed { i, (x, y) -> b.plus(x, y, 0.8 * max(0.0, sin((t - hit) / 130 - i * 1.3))) }
}

// --- heart: a dim heart padlock; a key slides in, turns, the shackle springs open and the heart lights up --------------------------

private fun heartLock(b: Buf, t: Double) {
    val open = t >= 1000
    val lift = if (open) min(2.0, floor((t - 1000) / 60) + 1) else 0.0
    val acy = 8.5 - lift
    val leftEnd = if (open) acy + 0.6 else 12.0
    val shackle = mask { x, y ->
        val d = hypot(x - 12.0, y - acy)
        val ax = abs(x - 12.0)
        (y <= acy && d in 2.9..4.7) || (y > acy && ax in 2.9..4.7 && y <= (if (x < 12) leftEnd else 12.0))
    }
    b.ink(Ink.SILVER) { b.shade(shackle, 0.5) }
    val body = heartBody(12.0, 15.8, 5.4 * pop(t))
    val hole = Mask().cells(11, 13, 12, 13, 13, 13, 11, 14, 12, 14, 13, 14, 12, 15, 12, 16)
    val glow = if (!open) 0.45 else if (t < 1100) 0.95 else 0.72
    val beat = open && t > 1250 && (t - 1250) % 450 < 100
    b.shade(if (beat) heartBody(12.0, 15.8, 5.9) else body, glow, hole, over = true)
    if (open) b.ink(Ink.WHITE) { b.put(8, 12, 1.0) }
    // the key: in from the right to the keyhole, then a quarter turn (its bow seen edge on)
    if (t >= 250) {
        b.pen = Ink.AMBER
        val bx = 27 - 7 * ease((t - 250) / 400)
        val rx = 1.9 * max(0.15, cos(up(t, 700.0, 250.0) * PI / 2))
        val bow = Mask().ellipse(bx, 14.0, rx + 0.6, 2.5)
        if (rx > 1.2) bow.cut(Mask().ellipse(bx, 14.0, rx - 0.9, 1.4))
        for (i in bow.m.indices) if (bow.m[i]) b.set(i % Grid.N, i / Grid.N, 0.85)
        for (x in 12..rnd(bx - 2.5)) b.set(x, 14, 0.95)
        for (x in intArrayOf(rnd(bx - 5), rnd(bx - 7))) if (x > 12) b.set(x, 15, 0.95)
    }
    if (open && t < 1500) { b.pen = Ink.YELLOW; val q = (t - 1000) / 500; b.plus(6, 9, 0.9 * (1 - q)); b.plus(4, 13, 0.6 * (1 - q)); b.plus(19, 5, 0.7 * (1 - q)) }
}

// --- heart: fogged glass; a fingertip draws a heart in it, drops run down from the line, the fog clears, light shines through ---------

private fun heartFog(b: Buf, t: Double) {
    val k = 0.52
    fun px(a: Double) = 12 + k * curveX(a)
    fun py(a: Double) = 10.6 + k * curveY(a)
    val drawn = up(t, 120.0, 700.0)
    val n = 160
    val m = (drawn * n).toInt()
    val path = Mask(); if (drawn > 0) for (i in 0..m) { val a = i * 2 * PI / n; val cx = px(a); val cy = py(a); for (yy in rnd(cy) - 1..rnd(cy) + 1) for (xx in rnd(cx) - 1..rnd(cx) + 1) if (hypot(xx - cx, yy - cy) < 0.72) path[xx, yy] = true }
    // drops run down from the lowest parts of the line
    val drops = listOf(2.3 to 760.0, 4.0 to 850.0, 2.75 to 960.0)
    val streak = Mask()
    val heads = mutableListOf<Pair<Double, Double>>()
    for ((a, s) in drops) {
        if (t <= s) continue
        val x = rnd(px(a))
        val y0 = py(a)
        val y = y0 + 8 * ((t - s) / 650).pow(1.6)
        for (yy in rnd(y0)..rnd(y)) streak[x, yy] = true
        heads += x.toDouble() to y
    }
    // the fog, clearing in patches at the end
    val gone = up(t, 1200.0, 400.0)
    Grid.each { x, y ->
        if (path[x, y] || streak[x, y]) return@each
        if (gone > 0 && noise(x * 0.45 + 9, y * 0.45 + 2) < gone * 1.15) return@each
        b.ink(Ink.SKY) { b.put(x, y, 0.28 + 0.08 * noise(x * 0.3 + 3, y * 0.3)) }
    }
    // light through the wiped line once the fog goes
    if (t > 1150) { val v = 0.85 * up(t, 1150.0, 300.0); for (i in path.m.indices) if (path.m[i]) b.put(i % Grid.N, i / Grid.N, v) }
    for ((x, y) in heads) if (y < 24.5) b.ink(Ink.CYAN) { b.dot(x, y, 1.0); b.dot(x, y - 1, 0.45) }
    if (drawn > 0 && drawn < 1) { val a = m * 2 * PI / n; b.ink(Ink.SKIN) { b.disc(px(a), py(a), 0.9, 0.95) } }
}

// --- heart: two puzzle halves slide in from the sides, click together with a flash at the seam, and the heart beats ---------------

private fun heartPuzzle(b: Buf, t: Double) {
    val whole = heartBody(12.0, 12.75, 7.0)
    val knob = Mask().circle(13.4, 12.6, 1.6)
    val left = mask { x, y -> whole[x, y] && (x <= 11 || knob[x, y]) }
    val right = mask { x, y -> whole[x, y] && !left[x, y] }
    val click = 720.0
    if (t < click) {
        val off = rnd(11 * (1 - up(t, 80.0, click - 80)).pow(2))
        b.ink(Ink.PINK) { b.shade(left.shift(-off, 0), 0.6) }
        b.shade(right.shift(off, 0), 0.6)
        return
    }
    val u = t - click
    if (u < 150) {
        b.ink(Ink.PINK) { b.shade(left, 0.6) }
        b.shade(right, 0.6)
        b.pen = Ink.WHITE
        for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (left[x, y] && (right[x + 1, y] || right[x, y - 1] || right[x, y + 1])) b.set(x, y, 1.0)
    } else {
        val beat = (u - 150) % 500 < 100
        b.shade(if (beat) heartBody(12.0, 12.75, 7.5) else whole, 0.68)
        b.ink(Ink.WHITE) { b.put(8, 9, 1.0); b.put(9, 8, 0.85) }
    }
    if (u < 450) {
        val q = u / 450
        b.pen = Ink.YELLOW
        for ((ox, oy) in listOf(12.0 to 6.5, 12.0 to 20.0)) for (a in 0 until 4) {
            val ang = a * PI / 2 + PI / 4
            b.dot(ox + cos(ang) * (1 + 3 * q), oy + sin(ang) * (1 + 3 * q), 0.9 * (1 - q))
        }
    }
}

// --- heart: a heart outline loads left to right, stalling as loading does, a bar under it; at 100 % it flashes and beats ------------

private fun heartLoad(b: Buf, t: Double) {
    val s = 6.6 * pop(t)
    val p = when {
        t < 200 -> 0.0
        t < 480 -> (t - 200) / 280 * 0.38
        t < 700 -> 0.38 + (t - 480) / 220 * 0.06
        t < 950 -> 0.44 + (t - 700) / 250 * 0.38
        t < 1100 -> 0.82 + (t - 950) / 150 * 0.06
        t < 1180 -> 0.88 + (t - 1100) / 80 * 0.12
        else -> 1.0
    }
    val full = t >= 1180
    val u = t - 1180
    val beat = full && u > 200 && (u - 200) % 450 < 100
    val body = heartBody(12.0, 12.0, if (beat) s + 0.5 else s)
    if (full) {
        if (u < 400) b.ink(Ink.ROSE) { b.ring(12.0, 12.0, 8 + u / 50, 1.0, 0.5 * (1 - u / 400)) }
        b.shade(body, if (u < 90) 1.0 else 0.72)
        b.ink(Ink.WHITE) { b.put(8, 8, 1.0) }
    } else {
        var x0 = Grid.N
        var x1 = 0
        for (i in body.m.indices) if (body.m[i]) { x0 = min(x0, i % Grid.N); x1 = max(x1, i % Grid.N) }
        val f = x0 + p * (x1 - x0 + 1)
        val eb = edge(body).m; for (i in eb.indices) if (eb[i]) b.put(i % Grid.N, i / Grid.N, 0.4)
        b.shade(mask { x, y -> body[x, y] && x < flr(f) }, 0.62, over = true)
        for (y in 0 until Grid.N) if (body[flr(f), y]) b.put(flr(f), y, 0.3 + 0.65 * (f - flr(f)))
    }
    b.ink(Ink.GREEN) { for (x in 7..17) b.put(x, 22, if (x - 7 < p * 11) (if (full && u < 200) 1.0 else 0.7) else 0.18) }
}

// --- heart: a sprout comes up out of the soil, puts out two leaves, a bud swells and opens into a heart that beats ------------------

private fun heartSprout(b: Buf, t: Double) {
    b.ink(Ink.BROWN) { b.shade(mask { x, y -> y >= 20 && ((x - 12.0) / 8.0).pow(2) + ((y - 25.0) / 4.6).pow(2) <= 1 }, 0.38) }
    val g = ease((t - 60) / 520)
    val top = 20.0 - 7.5 * g
    val sway = 0.9 * sin(t / 260) * g
    // the stem: it sways in the middle, its ends stay put
    fun sx(q: Double) = 12 + sway * sin(q * PI)
    if (g > 0) {
        var lx = 12.0
        var ly = 20.0
        for (i in 1..5) {
            val q = i / 5.0
            val x = sx(q)
            val y = 20.0 - (20.0 - top) * q
            b.ink(Ink.GREEN) { b.soft(lx, ly, x, y, 0.65) }
            lx = x; ly = y
        }
    }
    // two leaves unfold off the stem, tipped up
    val lg = ease((t - 380) / 280)
    if (lg > 0.1) {
        val ly1 = 20.0 - (20.0 - top) * 0.35
        val ly2 = 20.0 - (20.0 - top) * 0.6
        b.ink(Ink.GREEN) { b.shade(Mask().seg(sx(0.35), ly1, sx(0.35) - 3.6 * lg, ly1 - 1.6 * lg, 1.9), 0.55) }
        b.ink(Ink.GREEN) { b.shade(Mask().seg(sx(0.6), ly2, sx(0.6) + 3.6 * lg, ly2 - 1.6 * lg, 1.9), 0.55) }
    }
    if (t in 600.0..880.0) b.disc(12.0, top - 0.5, 0.7 + 0.9 * ease((t - 600) / 280), 0.8)
    if (t > 880) {
        val beat = t > 1250 && (t - 1250) % 450 < 100
        b.shade(heartBody(12.0, 7.8, (if (beat) 5.3 else 4.9) * pop(t - 880)), 0.72, over = true)
        if (t > 1100) b.ink(Ink.WHITE) { b.put(9, 5, 1.0) }
    }
    b.pen = Ink.YELLOW
    if (t > 1150) listOf(4 to 9, 20 to 7, 19 to 15).forEachIndexed { i, (x, y) -> b.plus(x, y, 0.75 * max(0.0, sin((t - 1150) / 120 - i * 1.4))) }
}

// --- heart: two cupped hands rise from below; a spark between them grows into a heart, and it glows in them ------------------------

private fun heartHands(b: Buf, t: Double) {
    val dy = rnd(9 * (1 - ease(t / 420)))
    // light rings out of the heart, behind the hands
    if (t > 700) { val u = (t - 700) % 520; b.ink(Ink.PINK) { b.ring(12.0, 11.5, 5 + u / 520 * 6, 1.0, 0.4 * (1 - u / 520)) } }
    if (t > 380) {
        if (t < 500) b.disc(12.0, 13.0, 1.0, 0.95)
        else {
            val glow = 0.72 + 0.14 * sin((t - 500) / 140)
            b.shade(heartBody(12.0, 11.8, 4.5 * pop(t - 500)), glow, over = true)
            if (t > 720) b.ink(Ink.WHITE) { b.put(9, 9, 1.0) }
        }
    }
    val outer = Mask().ellipse(12.0, 14.5, 10.8, 8.0)
    val inner = Mask().ellipse(12.0, 12.8, 8.2, 5.6)
    val bowl = mask { x, y -> y >= 14 && outer[x, y] && !inner[x, y] }
    bowl.add(Mask().ellipse(2.6, 13.6, 1.4, 1.6)).add(Mask().ellipse(21.4, 13.6, 1.4, 1.6)) // the thumbs
    val gaps = Mask().cells(12, 19, 12, 20, 12, 21, 12, 22, 4, 17, 5, 18, 20, 17, 19, 18, 7, 20, 17, 20)
    b.ink(Ink.SKIN) { b.shade(bowl.cut(gaps).shift(0, dy), 0.5, gaps.shift(0, dy), over = true) }
    if (t > 900) for (k in 0..2) {
        val q = ((t - 900 + k * 260) % 780) / 780
        b.ink(Ink.YELLOW) { b.dot(9.0 + k * 3 + 0.8 * sin(q * 6 + k), 6.0 - q * 5, 0.7 * (1 - q)) }
    }
}

// --- heart: a rocket climbs, bursts into sparks that spread into a heart, hang and twinkle, then droop and fade ---------------------

private fun heartFireworks(b: Buf, t: Double) {
    val cx = 12.0
    val cy = 12.0
    val boom = 540.0
    if (t < boom) {
        val q = t / boom
        val y = 24 - (24 - cy) * (1 - (1 - q).pow(2))
        val x = cx + 0.35 * sin(t / 50)
        b.pen = Ink.ORANGE
        b.soft(x, y + 0.8, cx, min(24.5, y + 4.5), 0.7, 0.05)
        b.ink(Ink.YELLOW) { b.dot(x, y, 1.0) }
        for (k in 0..2) { val h = hash(k * 11 + flr(t / 60)); if (h > 0.4) b.dot(cx + (h - 0.7) * 3, y + 3 + k * 1.5 + h, 0.45) }
        return
    }
    val u = t - boom
    if (u < 90) b.ink(Ink.YELLOW) { b.disc(cx, cy, 2.2, 1.0) }
    val k = 0.48
    val n = 22
    val e = 1 - (1 - up(u, 0.0, 420.0)).pow(3)
    val fall = 1.6 * up(u, 420.0, 760.0).pow(2)
    val fade = 1 - 0.7 * up(u, 650.0, 520.0)
    for (i in 0 until n) {
        val a = i * 2 * PI / n
        val tx = cx + k * curveX(a)
        val ty = cy + k * (curveY(a) - 2.5)
        val px = cx + (tx - cx) * e
        val py = cy + (ty - cy) * e + fall
        val tw = if (u > 500 && hash(i * 13 + flr(u / 70)) < 0.25) 0.45 else 0.95
        b.ink(if (i % 2 == 0) Ink.RED else Ink.PINK) { b.dot(px, py, fade * tw) }
        if (e < 0.97) b.ink(Ink.ORANGE) { b.soft(px, py, cx + (tx - cx) * e * 0.55, cy + (ty - cy) * e * 0.55, 0.55, 0.0) }
    }
}

// --- heart: heart bubbles rise, wobbling, each with its shine; the big one pops into droplets, then a small one --------------------

private val BUBBLE_9 = listOf(".##...##.", "#..#.#..#", "#...#...#", "#.......#", ".#.....#.", "..#...#..", "...#.#...", "....#....")
private val BUBBLE_7 = listOf(".##.##.", "#..#..#", "#.....#", ".#...#.", "..#.#..", "...#...")

private fun heartBubbles(b: Buf, t: Double) {
    fun bubble(rows: List<String>, cx: Double, cy: Double, v: Double) {
        val x0 = rnd(cx - rows[0].length / 2.0)
        val y0 = rnd(cy - rows.size / 2.0)
        // the film: faint inside, the outline bright, a shine on the upper left
        for (r in rows.indices) {
            val a = rows[r].indexOf('#')
            val z = rows[r].lastIndexOf('#')
            for (c in rows[r].indices) if (rows[r][c] == '#') b.put(x0 + c, y0 + r, v) else if (c in a..z && r > 0) b.put(x0 + c, y0 + r, 0.08)
        }
        b.ink(Ink.WHITE) { b.put(x0 + 2, y0 + 2, 1.0) }
    }
    fun burst(cx: Double, cy: Double, r: Double, u: Double) {
        if (u < 60) b.ring(cx, cy, r, 1.0, 0.7)
        val q = u / 320
        for (i in 0 until 8) { val a = i * PI / 4 + 0.3; b.dot(cx + cos(a) * (r + 3 * q), cy + sin(a) * (r + 3 * q) + 1.5 * q * q, 0.85 * (1 - q)) }
    }
    // each its own colour; the big one rises to the middle, wobbling, and pops
    b.pen = Ink.PINK
    if (t < 1050) bubble(BUBBLE_9, 12 + 1.3 * sin(t / 230), 28 - 17 * (t / 1000).coerceAtMost(1.0), 0.8)
    else if (t < 1370) burst(12 + 1.3 * sin(1050 / 230.0), 11.0, 4.0, t - 1050)
    // two small ones beside it; the left one pops later
    b.pen = Ink.SKY
    if (t > 250) {
        if (t < 1300) bubble(BUBBLE_7, 6 + 0.8 * sin(t / 200 + 1), 27 - 18 * ((t - 250) / 1000), 0.7)
        else if (t < 1620) burst(6 + 0.8 * sin(1300 / 200.0 + 1), 27 - 18 * 1.05, 2.6, t - 1300)
    }
    b.pen = Ink.VIOLET
    if (t > 600) bubble(BUBBLE_7, 18 + 0.8 * sin(t / 210 + 2), 27 - 16 * ((t - 600) / 1000), 0.65)
}

// --- heart: a sealed letter, its heart seal glowing; the flap folds open and a heart rises out of it and beats -----------------------

private fun heartLetter(b: Buf, t: Double) {
    val s = pop(t)
    val x0 = rnd(12 - 8 * s)
    val x1 = rnd(12 + 8 * s)
    val y0 = 12
    val y1 = 21
    val oq = ease((t - 420) / 260)
    val apex = 18.0 - 13.5 * oq
    // open, the flap stands up behind: its edges only, dim
    b.pen = Ink.CREAM
    if (apex < y0) { b.soft(x0.toDouble(), y0.toDouble(), 12.0, apex, 0.4); b.soft(12.0, apex, x1.toDouble(), y0.toDouble(), 0.4) }
    // the heart rises out of the pocket
    if (t > 700) {
        val beat = t > 1250 && (t - 1250) % 450 < 100
        val hy = 17 - 8.5 * ease((t - 700) / 450)
        b.ink(Ink.RED) { b.shade(heartBody(12.0, hy, if (beat) 4.8 else 4.4), 0.8, over = true) }
        b.ink(Ink.WHITE) { b.put(10, rnd(hy - 2), 1.0) }
    }
    // the front, the pocket's folds from its bottom corners; shut, the flap's fold from its top corners, the seal on its tip
    val folds = Mask().seg(x0.toDouble(), y1.toDouble(), 12.0, 16.8, 0.9).add(Mask().seg(x1.toDouble(), y1.toDouble(), 12.0, 16.8, 0.9))
    if (apex >= y0) folds.add(Mask().seg(x0.toDouble(), y0.toDouble(), 12.0, apex, 0.9)).add(Mask().seg(x1.toDouble(), y0.toDouble(), 12.0, apex, 0.9))
    b.shade(Mask().rect(x0, y0, x1, y1).cut(folds), 0.48, folds, over = true)
    if (apex >= y0 && t < 420) {
        val v = 0.8 + 0.2 * sin(t / 90)
        b.ink(Ink.RED) { for (r in HEART_S.indices) for (c in HEART_S[r].indices) if (HEART_S[r][c] == '#') b.set(10 + c, rnd(apex) - 3 + r, v) }
    }
    b.pen = Ink.YELLOW
    if (t in 420.0..760.0) { val q = (t - 420) / 340; b.plus(12, rnd(14 - 3 * q), 0.9 * (1 - q)) }
    if (t > 1200) listOf(4 to 7, 20 to 8, 3 to 16).forEachIndexed { i, (x, y) -> b.plus(x, y, 0.75 * max(0.0, sin((t - 1200) / 120 - i * 1.3))) }
}

