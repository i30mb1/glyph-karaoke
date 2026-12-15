package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/*
 * Talk, lips and the sun (15.12.2026, the owner: "these lips come up often, always the same ones"). The lips came up in 151 of
 * the owner's 291 songs with one look, yet only 18 of them sing «губы»: the rest say «скажи, говорю, слова», say, tell, words.
 * Those words get a picture of their own ([Pic.SAY], five looks; the words are in [OWN_FIRST_RULES]), the lips keep губы,
 * помада, lips and have three looks. The sun («день, сегодня, утро», 137 songs, one look) has four. Drawn as in MoreLooks.kt.
 */

/** The looks of this file: (picture, look from 1). */
internal val TALK_LOOKS: Set<Pair<Pic, Int>> = setOf(
    Pic.SAY to 1, Pic.SAY to 2, Pic.SAY to 3, Pic.SAY to 4,
    Pic.LIPS to 1, Pic.LIPS to 2,
    Pic.SUN to 1, Pic.SUN to 2, Pic.SUN to 3,
)

private val HEART_S = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val BUBBLE_S = listOf(".#######.", "#.......#", "#.......#", "#.......#", ".#######.", ".##......")
private val CHAT_L = listOf(".#####.", "#######", "#######", ".#####.", ".#.....")
private val CHAT_R = listOf(".#####.", "#######", "#######", ".#####.", ".....#.")
private val HORN_S = listOf(".....#", "...###", "######", "######", "...###", ".#...#")
private val PARROT_S = listOf("..##..", ".####.", "##.##.", "#.####", "..####", "...###", "....##")
private val PARROT_SAYS = listOf("..##..", "#####.", "...##.", "######", "..####", "...###", "....##")

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)

private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** [m] and the cells round it: cleared behind a thing in front, it gives it an edge. */
private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }

/** A box with its four corners off. */
private fun box(x0: Int, y0: Int, x1: Int, y1: Int) = mask { x, y -> x in x0..x1 && y in y0..y1 && !((x == x0 || x == x1) && (y == y0 || y == y1)) }

// ---------- small, round the word

/** Talk, the first look: a bubble over the word, three dots light up in turn: someone is typing. */
internal fun decoSay(b: Buf, t: Double) {
    b.sprite(BUBBLE_S, 8, 1, 0.5)
    val k = tk(t, 220.0) % 4
    b.ink(Ink.WHITE) { for (i in 0..2) b.put(10 + i * 2, 3, if (i == k) 1.0 else 0.35) }
}

internal fun decoTalk(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "SAY1" -> { // two little bubbles talk across the word, one over it, one under it, by turns
            val first = (t % 1300) < 650
            b.sprite(CHAT_L, 5, 2, if (first) 0.85 else 0.35)
            b.ink(Ink.GREEN) { b.sprite(CHAT_R, 13, 18, if (first) 0.35 else 0.85) }
        }
        "SAY2" -> { // a little megaphone over the word, its waves run off to the right
            b.sprite(HORN_S, 7, 1, 0.7)
            b.pen = Ink.YELLOW
            for (j in 0..1) {
                val q = (t / 700 + j * 0.5) % 1.0
                val x = 14 + q * 5
                for (y in 2..5) b.dot(x - abs(y - 3.5) * 0.5, y.toDouble(), 0.85 * (1 - q))
            }
        }
        "SAY3" -> { // two tins on a string under the word: the word runs along it, there and back
            b.ink(Ink.SILVER) { for (x0 in intArrayOf(5, 17)) for (y in 18..21) for (x in x0..x0 + 2) b.put(x, y, if (y == 19) 0.4 else 0.65) }
            b.ink(Ink.CREAM) { for (x in 8..16) b.put(x, if (x in 10..14) 21 else 20, 0.3) }
            val q = (t % 1400) / 1400
            val x = 8 + 8 * (if (q < 0.5) ease(q * 2) else ease(2 - q * 2))
            b.ink(Ink.YELLOW) { b.dot(x, 20.0 + sin((x - 8) / 8 * PI), 1.0) }
        }
        "SAY4" -> { // a little parrot over the word opens its beak and chatters
            val says = (t % 1200) < 800 && tk(t, 130.0) % 2 == 0
            b.sprite(if (says) PARROT_SAYS else PARROT_S, 10, 0, 0.75)
            b.ink(Ink.BLUE) { b.put(13, 4, 0.8); b.put(14, 5, 0.8); b.put(14, 6, 0.8) }
            b.tint(Ink.AMBER) { x, y -> (x == 10 && y in 0..4) || (x == 11 && y == 1 && says) }
            if (says) b.ink(Ink.YELLOW) { b.put(8, 1, 0.7); b.put(7, 2, 0.9); b.put(8, 3, 0.7) }
        }
        "LIPS1" -> { // a lipstick draws a line under the word
            val x = 5 + ease((t % 1700) / 1100) * 12
            for (k in 5..rnd(x)) b.put(k, 21, 0.75)
            b.dot(x, 20.0, 0.95)
            b.ink(Ink.AMBER) { b.dot(x + 1, 19.0, 0.7) }
            b.ink(Ink.VIOLET) { b.dot(x + 2, 18.0, 0.7) }
        }
        "LIPS2" -> { // a smile widens under the word, a glint runs over its teeth
            val u = t % 1800
            val w = 2 + rnd(4 * ease(u / 500))
            val glint = rnd((u - 700) / 70) - 5
            for (dx in -w..w) {
                val y = 21 - rnd(2.2 * (dx / 6.0).pow(2))
                b.put(12 + dx, y - 1, 0.55); b.put(12 + dx, y + 1, 0.8)
                if (abs(dx) < w) b.ink(Ink.WHITE) { b.put(12 + dx, y, if (dx == glint) 1.0 else 0.6) }
            }
        }
        "SUN1" -> { // the sun comes up over the word, its rays after it
            val u = t % 2200
            val cy = 9 - 3 * ease(u / 600)
            if (u > 450) b.ink(Ink.ORANGE) {
                for (a in intArrayOf(-60, -30, 0, 30, 60)) b.dot(12 + 5.0 * sin(a * PI / 180), cy - 5.0 * cos(a * PI / 180), 0.8 * up(u, 450.0, 300.0))
            }
            b.disc(12.0, cy, 2.6, 0.85)
            for (y in 7..14) for (x in 0 until 25) b.a[y * 25 + x] = 0f // below the horizon
            b.ink(Ink.SKY) { for (x in 6..18) b.put(x, 7, 0.35) }
        }
        "SUN2" -> { // a little sun over the word in sunglasses, its rays going round
            b.disc(12.0, 3.5, 2.6, 0.75)
            b.ink(Ink.ORANGE) { for (k in 0 until 8) { val a = k * PI / 4 + t / 900; b.dot(12 + 4.6 * cos(a), 3.5 + 4.0 * sin(a), 0.6) } }
            for (x in intArrayOf(10, 11, 13, 14)) b.set(x, 3, 0.0)
            b.set(12, 3, 0.2)
            if ((t % 1500) < 200) b.ink(Ink.WHITE) { b.set(11, 3, 1.0) }
        }
        "SUN3" -> { // a cloud drifts across a little sun over the word
            b.disc(12.0, 3.5, 2.6, 0.85)
            b.ink(Ink.ORANGE) { for (k in 0 until 8) { val a = k * PI / 4 + PI / 8; b.dot(12 + 4.4 * cos(a), 3.5 + 4.0 * sin(a), 0.5) } }
            val x = 12 + 9 * sin(t / 900)
            val cloud = Mask().circle(x - 2, 5.0, 1.4).circle(x, 4.2, 1.8).circle(x + 2, 5.0, 1.4)
            b.off(wide(cloud))
            b.ink(Ink.ICE) { b.shade(cloud, 0.5, over = true) }
        }
        else -> return decoHeart(pic, pv, b, t)
    }
    return true
}

// ---------- big, on the whole matrix

/** The first look of talk. */
internal fun bigPic8(pic: Pic, b: Buf, t: Double): Boolean {
    if (pic != Pic.SAY) return false
    typing(b, t)
    return true
}

internal fun bigTalk(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "SAY1" -> chat(b, t)
        "SAY2" -> megaphone(b, t)
        "SAY3" -> tins(b, t)
        "SAY4" -> parrot(b, t)
        "LIPS1" -> lipstick(b, t)
        "LIPS2" -> grin(b, t)
        "SUN1" -> sunrise(b, t)
        "SUN2" -> coolSun(b, t)
        "SUN3" -> peekingSun(b, t)
        else -> return bigHeart(pic, pv, b, t)
    }
    return true
}

// --- talk: a speech bubble, three dots hop in it, then the words come, line by line -------------------------------------------

private fun typing(b: Buf, t: Double) {
    val s = pop(t)
    val said = t >= 900
    val grow = if (t in 900.0..980.0) 1 else 0
    val body = box(rnd(12 - 9 * s) - grow, rnd(11 - 6 * s), rnd(12 + 9 * s) + grow, rnd(11 + 5 * s))
    if (t >= 140) body.poly(6.0, 16.0, 12.0, 16.0, 6.0, 21.0)
    val holes = Mask()
    if (t >= 140 && !said) for (i in 0..2) {
        val hop = rnd(2.2 * max(0.0, sin((t - 140) / 120 - i * 0.9)))
        holes.circle(7.0 + i * 5, 11.0 - hop, 1.5)
    }
    // the lines are written from the left, the last one short
    if (said) for ((i, w) in listOf(13, 13, 7).withIndex()) {
        val n = rnd(w * up(t, 960 + i * 150.0, 150.0))
        if (n > 0) holes.rect(6, 8 + i * 3, 5 + n, 8 + i * 3)
    }
    body.cut(holes)
    b.shade(body, if (said) 0.72 else 0.6, holes)
}

// --- talk: two bubbles: one asks, the other answers with a heart --------------------------------------------------------------

private fun chat(b: Buf, t: Double) {
    val s = pop(t)
    val ask = box(rnd(9 - 6 * s), rnd(7 - 3 * s), rnd(9 + 6 * s), rnd(7 + 3 * s))
    if (t >= 140) ask.cells(5, 11, 6, 11, 5, 12)
    val holes = Mask()
    if (t >= 200) holes.rect(5, 6, 4 + rnd(9 * up(t, 200.0, 250.0)), 6)
    if (t >= 420) holes.rect(5, 8, 4 + rnd(6 * up(t, 420.0, 150.0)), 8)
    ask.cut(holes)
    b.shade(ask, if (t < 650) 0.75 else 0.5, holes)
    if (t < 650) return
    val u = t - 650
    val q = pop(u)
    val answer = box(rnd(15 - 6 * q), rnd(17 - 4 * q), rnd(15 + 6 * q), rnd(17 + 3 * q))
    if (u >= 140) answer.cells(18, 21, 19, 21, 18, 22)
    b.off(wide(answer))
    b.ink(Ink.GREEN) { b.shade(answer, 0.75, over = true) }
    if (u < 250) return
    // the heart in the answer, dark round it, beating
    val beat = tk(u - 250, 220.0) % 2 == 0
    for (y in 14..19) for (x in 12..18) if (answer[x, y] && hypot(x - 15.0, y - 16.5) < 3.6) b.set(x, y, 0.0)
    b.ink(Ink.RED) { for (r in HEART_S.indices) for (c in 0..4) if (HEART_S[r][c] == '#') b.set(13 + c, 14 + r, if (beat) 1.0 else 0.7) }
}

// --- talk: a megaphone, waves of sound leave its bell -------------------------------------------------------------------------

private fun megaphone(b: Buf, t: Double) {
    val s = pop(t)
    val shout = t >= 350 && ((t - 350) % 450) < 130
    val a = -0.36
    fun u(x: Int, y: Int) = ((x - 10.0) * cos(a) + (y - 14.0) * sin(a)) / s
    fun v(x: Int, y: Int) = (-(x - 10.0) * sin(a) + (y - 14.0) * cos(a)) / s
    val cone = mask { x, y -> u(x, y) in -6.5..4.5 && abs(v(x, y)) <= 1.8 + (u(x, y) + 6.5) * 0.36 }
    val grip = mask { x, y -> u(x, y) in -3.6..-1.4 && v(x, y) in 2.0..7.0 }
    val back = mask { x, y -> u(x, y) in -9.0..-6.5 && abs(v(x, y)) <= 2.6 }
    val bell = mask { x, y -> ((u(x, y) - 4.8) / 1.5).pow(2) + (v(x, y) / (if (shout) 7.2 else 6.6)).pow(2) <= 1 }
    b.ink(Ink.SILVER) { b.shade(grip, 0.45) }
    b.ink(Ink.RED) { b.shade(back, 0.6, over = true) }
    b.ink(Ink.WHITE) { b.shade(cone, 0.6, over = true) }
    b.ink(Ink.RED) { b.shade(bell, 0.85, over = true) }
    if (t < 350) return
    b.pen = Ink.YELLOW
    for (j in 0..1) {
        val q = (t - 350) / 450 - j * 0.5
        if (q < 0) continue
        val r = 7.2 + (q % 1.0) * 5.5
        Grid.each { x, y ->
            val uu = u(x, y)
            val vv = v(x, y)
            if (uu > 6.6 && abs(vv) < uu * 0.62) {
                val c = clamp(1.1 - abs(hypot(uu, vv) - r), 0.0, 1.0)
                if (c > 0) b.put(x, y, 0.95 * c * (1 - 0.7 * (q % 1.0)))
            }
        }
    }
}

// --- talk: two tins on a string: a word runs along it, a heart comes back -----------------------------------------------------

private fun tins(b: Buf, t: Double) {
    val s = pop(t)
    val heard = t >= 850
    val back = t >= 1400
    fun tin(cx: Double, lit: Boolean) {
        val body = box(rnd(cx - 3 * s), rnd(15 - 4 * s), rnd(cx + 3 * s), rnd(15 + 4 * s))
        b.shade(body, if (lit) 0.85 else 0.55)
        // its ribs
        if (t >= 140) for (y in intArrayOf(13, 17)) for (x in 0 until 25) if (body[x, y]) b.a[y * 25 + x] *= 0.45f
    }
    b.pen = Ink.SILVER
    tin(4.0, t in 250.0..500.0 || back)
    tin(20.0, t in 850.0..1100.0)
    if (t < 140) return
    // the string sags, and is plucked by what runs along it
    val run = when (t) {
        in 450.0..850.0 -> ease(up(t, 450.0, 400.0))
        in 1050.0..1400.0 -> 1 - ease(up(t, 1050.0, 350.0))
        else -> -1.0
    }
    fun yAt(x: Double): Double {
        val q = (x - 8) / 8
        return 15 + 1.6 * sin(q * PI) + (if (run >= 0) 1.4 * sin((q - run) * 14) * exp(-((q - run) * 5).pow(2)) else 0.0)
    }
    b.ink(Ink.CREAM) { for (x in 8..16) b.dot(x.toDouble(), yAt(x.toDouble()), 0.45) }
    if (run >= 0) b.ink(if (heard) Ink.RED else Ink.YELLOW) { b.disc(8 + 8 * run, yAt(8 + 8 * run), 0.9, 1.0) }
    // what is said: dots over the left tin; the answer: a heart over the right one, then over the left
    if (t in 200.0..850.0) b.ink(Ink.YELLOW) { for (i in 0..2) if (t > 200 + i * 80) b.put(3 + i * 2, 8 - (if (tk(t, 110.0) % 3 == i) 1 else 0), 0.9) }
    b.pen = Ink.RED
    if (heard) b.sprite(HEART_S, 17, 5 - (if (t < 930) 1 else 0), if (t < 1050) 1.0 else 0.7)
    if (back) b.sprite(HEART_S, 3, 5, 1.0)
}

// --- talk: a parrot on its perch: it listens, then chatters, its crest up -----------------------------------------------------

private fun parrot(b: Buf, t: Double) {
    val s = pop(t)
    val talks = t >= 500
    val open = talks && tk(t, 130.0) % 2 == 0
    val nod = if (open) 1 else 0
    b.ink(Ink.BROWN) { b.shade(Mask().rect(3, 20, 21, 21), 0.5) }
    // the tail hangs in front of the perch, the body sits on it
    b.ink(Ink.BLUE) { b.shade(Mask().poly(14.0, 17.0, 18.0, 17.0, 18.5, 24.0, 16.0, 24.0), 0.55, over = true) }
    val body = Mask().ellipse(14.0, 13.5, 4.6 * s, 6.4 * s).circle(12.5, 7.0 - nod, 4.4 * s)
    b.shade(body, 0.6, over = true)
    if (t < 140) return
    // the crest: flat while it listens, up while it talks
    b.ink(Ink.RED) {
        val crest = if (talks) Mask().cells(13, 2, 14, 1, 15, 2, 16, 2, 15, 3, 16, 4, 14, 2, 14, 3).shift(0, -nod) else Mask().cells(14, 3, 15, 3, 16, 4, 17, 5, 16, 5)
        b.shade(crest, 0.8, over = true)
    }
    b.ink(Ink.WHITE) { b.shade(Mask().circle(11.0, 7.0 - nod, 2.0), 0.85, over = true) }
    if (t % 1300 > 120) { b.set(11, 7 - nod, 0.0); b.set(11, 6 - nod, 0.0) } else b.set(11, 7 - nod, 0.2) // the eye
    // the hooked beak, its lower half dropping as it talks
    val beak = Mask().cells(8, 6, 7, 6, 6, 7, 7, 7, 8, 7, 5, 8, 6, 8, 7, 8, 8, 8, 5, 9, 5, 10).shift(0, -nod)
    b.off(wide(beak))
    b.ink(Ink.AMBER) {
        b.shade(beak, 0.9, over = true)
        for (x in 6..8) b.set(x, 9, 0.6)
        if (open) b.set(6, 9, 0.0) else b.set(7, 10, 0.5)
    }
    // the wing, lifting a little with every word
    val wing = Mask().ellipse(16.0 + nod, 14.0 - nod, 2.6, 4.6)
    val round = wide(wing)
    for (i in body.m.indices) if (round.m[i] && body.m[i] && !wing.m[i]) b.a[i] *= 0.35f
    b.ink(Ink.BLUE) { b.shade(wing, 0.7, over = true) }
    b.ink(Ink.AMBER) { for (x in intArrayOf(12, 13, 15, 16)) b.set(x, 20, 0.95) } // its feet
    // what it says
    if (talks) for (j in 0..1) {
        val q = ((t - 500) / 520 + j * 0.5) % 1.0
        b.ink(Ink.YELLOW) {
            Grid.each { x, y ->
                val c = clamp(1 - abs(hypot(x - 7.0, y - 10.0) - (2.0 + q * 5)), 0.0, 1.0)
                if (x < 5 && abs(y - 10) <= 4 && c > 0) b.put(x, y, 0.9 * c * (1 - 0.6 * q))
            }
        }
    }
}

// --- lips: a lipstick loses its cap, turns up out of its tube and shines ------------------------------------------------------

private fun lipstick(b: Buf, t: Double) {
    val s = pop(t)
    val half = 5.0 * s
    // the stick, its tip cut slanting, stands in the collar
    val top = 11 - rnd(7 * ease((t - 500) / 450))
    if (t >= 300) b.shade(mask { x, y -> x in 9..15 && y <= 13 && y >= top + (15 - x) / 2 }, 0.75)
    b.ink(Ink.VIOLET) { b.shade(Mask().rect(rnd(12 - half), 16, rnd(12 + half), 22), 0.5) }
    b.ink(Ink.AMBER) { b.shade(Mask().rect(rnd(12 - 4 * s), 12, rnd(12 + 4 * s), 15), 0.8, over = true) }
    // the cap flies up and off
    val lift = if (t < 220) 0 else rnd(((t - 220) / 24).pow(1.15))
    if (lift < 16) {
        val cap = Mask().rect(rnd(12 - half), 3 - lift, rnd(12 + half), 15 - lift)
        b.off(wide(cap))
        b.ink(Ink.VIOLET) { b.shade(cap, 0.6, over = true) }
    }
    if (t < 950) return
    // a gloss runs up the stick, sparks round it
    val g = 14 - rnd((t - 950) / 35)
    b.ink(Ink.WHITE) { for (y in g..g + 2) if (y in top + 3..11) b.set(10, y, 1.0) }
    b.pen = Ink.PINK
    listOf(5 to 7, 19 to 9, 18 to 4).forEachIndexed { i, (x, y) -> b.plus(x, y, max(0.0, sin((t - 950) / 130 - i * 1.2))) }
}

// --- lips: they part in a wide smile, a glint jumps on a tooth ----------------------------------------------------------------

private fun grin(b: Buf, t: Double) {
    val s = pop(t)
    val open = ease((t - 350) / 300)
    val half = (7.0 + 3.6 * open) * s
    // the corners go up as it opens
    fun mid(u: Double) = 11.5 + 3.0 * open - 4.0 * open * u * u
    val inner = mask { x, y ->
        val u = (x - 12) / (half - 1.6)
        abs(u) < 1 && abs(y - mid(u * 0.9)) <= if (open > 0.1) 3.4 * open * (1 - u * u).pow(0.7) else 0.5
    }
    val lips = mask { x, y ->
        val u = (x - 12) / half
        if (abs(u) >= 1) return@mask false
        val gap = 3.4 * open * (1 - u * u).pow(0.7)
        val top = mid(u) - gap - 2.9 * s * (1 - u * u).pow(0.5) + 0.9 * exp(-(u * 6).pow(2))
        val bottom = mid(u) + gap + 3.4 * s * (1 - u * u).pow(0.6)
        y >= rnd(top) && y <= rnd(bottom)
    }
    b.shade(lips.cut(inner), 0.65, inner)
    if (open <= 0.1) return
    // two rows of teeth, a dark line between them
    b.ink(Ink.WHITE) {
        Grid.each { x, y ->
            if (!inner[x, y]) return@each
            val line = open > 0.6 && y == rnd(mid((x - 12) / half) + 0.6)
            b.set(x, y, if (line) 0.12 else if ((x - 12) % 3 == 0 && x != 12) 0.45 else 0.8)
        }
    }
    if (t < 900) return
    val q = (t - 900) % 700 / 450
    if (q < 1) b.ink(Ink.WHITE) {
        for (k in 0..rnd(3.2 * sin(q * PI))) for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) b.set(16 + dx * k, 11 + dy * k, 1.0 - 0.2 * k)
    }
}

// --- sun: it comes up out of the sea, opens its eyes and smiles ---------------------------------------------------------------

private fun sunrise(b: Buf, t: Double) {
    val rise = ease(t / 850)
    val cy = 22 - 10.5 * rise
    // the rays grow once it is up
    if (t > 700) b.ink(Ink.ORANGE) {
        val grow = up(t, 700.0, 300.0)
        for (i in 0..8) {
            val a = PI + i * PI / 8
            val r = 7.6 + (if ((i + tk(t, 300.0)) % 2 == 0) 3.4 else 2.0) * grow
            b.soft(12 + 7.6 * cos(a), cy + 7.6 * sin(a), 12 + r * cos(a), cy + r * sin(a), 0.75 * grow)
        }
    }
    val face = Mask().circle(12.0, cy, 5.9)
    val y = rnd(cy)
    val holes = Mask()
    if (t >= 950) holes.cells(10, y - 2, 10, y - 1, 14, y - 2, 14, y - 1, 9, y + 1, 10, y + 2, 11, y + 3, 12, y + 3, 13, y + 3, 14, y + 2, 15, y + 1)
    else holes.cells(8, y - 2, 9, y - 1, 10, y - 1, 11, y - 2, 13, y - 2, 14, y - 1, 15, y - 1, 16, y - 2) // asleep: the lids shut
    face.cut(holes)
    b.shade(face, 0.6 + 0.15 * rise, holes)
    // the sea in front, its path of light swaying
    b.off(mask { _, yy -> yy >= 17 })
    b.ink(Ink.BLUE) { for (yy in 17..24) for (x in 0 until 25) b.put(x, yy, if (yy == 17) 0.55 else if (yy % 2 == 0) 0.2 else 0.3) }
    b.ink(Ink.YELLOW) {
        for (yy in 18..23) {
            val w = (1.5 + (yy - 18) * 0.7) * rise
            val dx = sin(t / 220 + yy * 1.4)
            for (x in 0 until 25) if (abs(x - 12 - dx) <= w) b.set(x, yy, if (yy % 2 == 0) 0.75 else 0.45)
        }
    }
}

// --- sun: sunglasses drop onto it, it smirks, a glint runs over the lenses ----------------------------------------------------

private fun coolSun(b: Buf, t: Double) {
    val face = Mask().circle(12.0, 12.0, 6.9 * pop(t))
    val on = t >= 560
    val gy = if (on) 9 else if (t < 250) -9 else rnd(-6 + 15 * ((t - 250) / 310).pow(2))
    val holes = Mask()
    if (on) holes.cells(10, 16, 11, 16, 12, 16, 13, 16, 14, 15, 15, 14)
    else if (t >= 140) holes.cells(11, 15, 12, 15, 13, 15, 9, 10, 9, 11, 15, 10, 15, 11)
    face.cut(holes)
    b.shade(face, 0.75, holes)
    if (t >= 140) b.ink(Ink.ORANGE) {
        for (i in 0 until 10) {
            val a = i * PI / 5 + t / 1400
            val r = if (i % 2 == 0) 11.4 else 10.0
            b.soft(12 + 8.7 * cos(a), 12 + 8.7 * sin(a), 12 + r * cos(a), 12 + r * sin(a), 0.8)
        }
    }
    if (gy < -5) return
    // dark lenses under a lit frame: on the bright face they read at once
    val lens = Mask().rect(7, gy + 1, 11, gy + 2).rect(8, gy + 3, 10, gy + 3).rect(13, gy + 1, 17, gy + 2).rect(14, gy + 3, 16, gy + 3)
    b.ink(Ink.INDIGO) { Grid.each { x, y -> if (lens[x, y]) b.set(x, y, 0.0) }; for (x in 5..19) b.set(x, gy, 0.3) }
    if (t < 800) return
    val g = 5 + (t - 800) / 32
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (lens[x, y] && abs(x + (y - gy) - g) < 1.2) b.set(x, y, 1.0) } }
}

// --- sun: a cloud slides off it, it looks out and winks -----------------------------------------------------------------------

private fun peekingSun(b: Buf, t: Double) {
    val s = pop(t)
    val go = ease((t - 200) / 700)
    val cx = 13.0
    val cy = 10.5
    if (t >= 140) b.ink(Ink.ORANGE) {
        for (i in 0 until 12) {
            val a = i * PI / 6 + t / 1600
            val r = 7.2 + (if (i % 2 == 0) 3.2 else 2.0) * (0.4 + 0.6 * go)
            b.soft(cx + 7.2 * cos(a), cy + 7.2 * sin(a), cx + r * cos(a), cy + r * sin(a), 0.4 + 0.4 * go)
        }
    }
    val face = Mask().circle(cx, cy, 5.6 * s)
    val holes = Mask()
    if (t >= 140) {
        holes.cells(11, 8, 11, 9)
        if (t in 1150.0..1400.0) holes.cells(14, 9, 15, 8, 16, 9) else holes.cells(15, 8, 15, 9)
        if (go > 0.8) holes.cells(11, 12, 12, 13, 13, 13, 14, 13, 15, 12)
    }
    face.cut(holes)
    b.shade(face, 0.55 + 0.2 * go, holes)
    // the cloud, in front: over the face at first, then down to the left
    val x = 12 - 4.0 * go
    val y = 13 + 4.5 * go
    val cloud = Mask().circle(x - 4.5 * s, y + 0.6, 2.9 * s).circle(x - 0.5, y - 1.2, 3.9 * s).circle(x + 4.2 * s, y + 0.4, 3.0 * s)
        .fill { xx, yy -> abs(xx - x) <= 5 * s && yy in rnd(y)..rnd(y + 3) }
    b.off(wide(cloud))
    b.ink(Ink.ICE) { b.shade(cloud, 0.62, over = true) }
}
