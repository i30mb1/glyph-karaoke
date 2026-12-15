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
 * Two more looks each for the ear (53 of the owner's 216 songs), the sky (52) and the search (50): the third step of
 * "the more often a word repeats, the more pictures" (14.12.2026). Drawn as in MoreLooks.kt.
 */

/** The looks of this file: (picture, look from 1). */
internal val MORE_LOOKS3: Set<Pair<Pic, Int>> = setOf(
    Pic.EAR to 1, Pic.EAR to 2, Pic.SKY to 1, Pic.SKY to 2, Pic.RADAR to 1, Pic.RADAR to 2,
)

private val HEART_S = listOf(".#.#.", "#####", "#####", ".###.", "..#..")

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

// ---------- small, round the word

internal fun decoMore3(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "EAR1" -> { // sound comes in to the word from both sides in arcs
            for (j in 0 until 2) {
                val q = ((t + j * 500) % 1000) / 1000
                val r = 13 - q * 4
                b.pen = Ink.CYAN
                Grid.each { x, y ->
                    if (y in 8..16 && (x < 4 || x > 20) && abs(hypot(x - 12.0, (y - 12.0) * 1.6) - r) < 0.5) b.put(x, y, 0.75 * q)
                }
            }
        }
        "EAR2" -> { // a little radio under the word, its needle hunting, its antenna sending
            b.pen = Ink.BROWN
            for (x in 7..17) { b.put(x, 19, 0.5); b.put(x, 23, 0.5) }
            for (y in 19..23) { b.put(7, y, 0.5); b.put(17, y, 0.5) }
            b.ink(Ink.SILVER) { for (k in 0..2) b.put(16 - k, 18 - k, 0.45) }
            b.ink(Ink.RED) { b.put(rnd(12 + 3 * sin(t / 500)), 21, 0.95) }
            if ((t / 300) % 2 < 1) b.ink(Ink.CYAN) { b.put(13, 15, 0.7) }
        }
        "SKY1" -> { // a paper plane flies over the word, a dotted trail behind it
            val q = (t % 1600) / 1600
            val x = rnd(-3 + q * 30)
            val y = 4 + rnd(1.5 * sin(q * 2 * PI))
            b.ink(Ink.WHITE) { b.put(x, y, 0.95); b.put(x - 1, y, 0.8); b.put(x - 2, y - 1, 0.7); b.put(x - 2, y + 1, 0.5) }
            for (k in 1..4) b.put(x - 2 - k * 2, y, 0.3)
        }
        "SKY2" -> { // a kite sways over the word on its string
            val dx = rnd(1.5 * sin(t / 450))
            val cx = 17 + dx
            for ((x, y) in listOf(0 to 0, -1 to 1, 0 to 1, 1 to 1, 0 to 2, -1 to 2, 1 to 2, 0 to 3)) b.ink(if (y <= 1) Ink.RED else Ink.YELLOW) { b.put(cx + x, 1 + y, 0.8) }
            b.pen = Ink.CYAN
            for (k in 1..3) b.put(cx - k + rnd(0.6 * sin(t / 200 + k)), 4 + k, 0.4)
            b.ink(Ink.SILVER) { for (k in 0..3) b.put(rnd(cx - 3 - k * 2.5), 7 + k * 4 / 3, 0.3) }
        }
        "RADAR1" -> { // a magnifying glass slides over the word, looking
            val cx = 12 + rnd(7 * sin(t / 600))
            b.pen = Ink.SILVER
            Grid.each { x, y -> if (y <= 7 && abs(hypot(x - cx.toDouble(), y - 3.5) - 2.2) < 0.55) b.put(x, y, 0.75) }
            b.ink(Ink.BROWN) { b.put(cx + 2, 6, 0.6); b.put(cx + 3, 7, 0.6) }
            b.ink(Ink.WHITE) { b.put(cx - 1, 2, 0.95) }
        }
        "RADAR2" -> { // a torch beam sweeps under the word in the dark
            val a = PI / 2 + 0.7 * sin(t / 500)
            Grid.each { x, y ->
                if (y >= 18) {
                    val d = atan2(y - 24.0, x - 12.0) + a
                    if (abs(d) < 0.25 || abs(d - 2 * PI) < 0.25) b.ink(Ink.YELLOW) { b.put(x, y, 0.4 + 0.2 * (24 - y) / 6) }
                }
            }
            b.ink(Ink.SILVER) { b.put(12, 23, 0.95) }
        }
        else -> return decoMore4(pic, pv, b, t)
    }
    return true
}

// ---------- big, on the whole matrix

internal fun bigMore3(pic: Pic, pv: Int, b: Buf, t: Double): Boolean {
    when ("${pic.name}$pv") {
        "EAR1" -> ear(b, t)
        "EAR2" -> radio(b, t)
        "SKY1" -> paperPlane(b, t)
        "SKY2" -> kite(b, t)
        "RADAR1" -> magnifier(b, t)
        "RADAR2" -> torch(b, t)
        else -> return bigMore4(pic, pv, b, t)
    }
    return true
}

// --- ear: an ear listens, sound comes to it in arcs, and it lights up as each one arrives ------------------------------------

private fun ear(b: Buf, t: Double) {
    val s = pop(t)
    val body = Mask().ellipse(15.0, 12.0, 5.4 * s, 8.6 * s)
    val holes = Mask()
    if (t >= 140) { // the groove: a C turned to us, the hole in it
        holes.add(Mask().ellipse(14.4, 10.6, 2.9, 4.8))
        holes.cut(Mask().ellipse(15.6, 11.4, 1.7, 3.2))
        holes.add(Mask().rect(13, 15, 14, 16))
    }
    body.cut(holes)
    // it brightens a little as each wave reaches it
    val hit = ((t - 140) % 500) < 90 && t > 600
    b.shade(body, if (hit) 0.72 else 0.6, holes)
    if (t < 140) return
    b.pen = Ink.CYAN
    // the waves: arcs round the ear, closing in from the left
    for (j in 0 until 3) {
        val q = ((t - 140 + j * 500) % 1500) / 1500
        val r = 15 - q * 7
        Grid.each { x, y ->
            if (x < 9 && !body[x, y] && abs(hypot(x - 15.0, (y - 12.0) * 1.15) - r) < 0.5) b.put(x, y, 0.3 + 0.6 * q)
        }
    }
}

// --- ear: an old radio, the needle hunts for a station, finds one, the antenna sends and notes come out ----------------------

private fun radio(b: Buf, t: Double) {
    val s = pop(t)
    val body = Mask().rect(rnd(12 - 9.5 * s), 9, rnd(12 + 9.5 * s), 20)
    val holes = Mask()
    if (t >= 140) {
        for (y in 11..18 step 2) for (x in 4..10 step 2) holes[x, y] = true // the speaker grille
        holes.rect(13, 11, 20, 13) // the dial window
    }
    body.cut(holes)
    b.pen = Ink.BROWN
    b.shade(body, 0.5, holes)
    b.shade(Mask().rect(5, 21, 6, 22).rect(17, 21, 18, 22), 0.35) // the feet
    b.ink(Ink.SILVER) { for (k in 0..5) b.put(15 + k, 8 - k, 0.55) } // the antenna
    if (t < 140) return
    // the needle: hunts to and fro, then stops on the station
    val found = t > 900
    val nx = if (found) 18 else rnd(16.5 + 3.5 * sin((t - 140) / 120))
    b.ink(Ink.RED) { for (y in 11..13) b.set(nx, y, 0.95) }
    b.pen = Ink.CREAM
    for (x in 14..19 step 2) b.put(x, 13, 0.3) // the scale
    // the knobs
    b.shade(Mask().circle(15.0, 17.0, 1.3).circle(19.0, 17.0, 1.3), 0.75, over = true)
    if (!found) return
    // on air: waves from the antenna tip, the grille pulses
    val u = t - 900
    for (j in 0 until 2) {
        val q = ((u + j * 300) % 600) / 600
        Grid.each { x, y -> if (y < 7 && abs(hypot(x - 20.0, y - 3.0) - (1.5 + q * 3.5)) < 0.45) b.ink(Ink.CYAN) { b.put(x, y, 0.75 * (1 - q)) } }
    }
    if ((u % 400) < 120) for (y in 11..18 step 2) for (x in 4..10 step 2) b.set(x, y, 0.2)
}

// --- sky: a paper plane glides across in a wave, its dotted trail behind it, a cloud drifting by -----------------------------

private fun paperPlane(b: Buf, t: Double) {
    // clouds stream past behind it, so it flies
    for (k in 0 until 2) {
        val cx = 30 - ((t / 45 + k * 22) % 44)
        val cy = if (k == 0) 19.0 else 4.0
        b.shade(Mask().circle(cx, cy, 2.0).circle(cx + 2.4, cy - 0.8, 2.4).circle(cx + 4.6, cy + 0.2, 1.8).cut(Mask().rect(0, rnd(cy) + 2, 24, 24)), 0.22)
    }
    val s = pop(t)
    val px = 11 + 1.5 * sin(t / 700)
    val py = 11.5 + 2.5 * sin(t / 450)
    val tilt = 1.8 * cos(t / 450) // nose up as it climbs
    // the trail: dashes left behind the tail
    for (k in 0 until 4) {
        val x = rnd(px - 8 - k * 3 - (t / 60) % 3)
        b.put(x, rnd(py + 0.5 + tilt * 0.3 * k / 4), 0.4 - k * 0.08)
    }
    val nose = px + 9 * s
    val top = Mask().poly(nose, py - tilt, px - 7 * s, py - 5 * s, px - 3 * s, py + 0.5)
    val under = Mask().poly(nose, py - tilt, px - 3 * s, py + 0.5, px - 5 * s, py + 3.5 * s)
    b.pen = Ink.WHITE
    b.shade(top, 0.85)
    b.ink(Ink.ICE) { b.shade(under, 0.4, over = true) }
}

// --- sky: a kite climbs on its string, sways, its tail of bows wriggling -------------------------------------------------

private fun kite(b: Buf, t: Double) {
    val rise = min(1.0, floor(t / 100) / 8)
    val sway = 1.6 * sin(t / 420)
    val cx = 14 + sway
    val cy = 13 - 6 * rise
    // the string to the bottom-left
    for (k in 0..10) {
        val u = k / 10.0
        b.ink(Ink.SILVER) { b.put(rnd(cx + (1 - cx) * u), rnd(cy + 6 + (24 - cy - 6) * u + 2 * sin(u * PI)), 0.3) }
    }
    val body = Mask().poly(cx, cy - 6, cx + 4.5, cy, cx, cy + 6.5, cx - 4.5, cy)
    val spars = Mask().seg(cx, cy - 5, cx, cy + 5.5, 0.5).seg(cx - 3.5, cy, cx + 3.5, cy, 0.5)
    body.cut(spars)
    b.shade(body, 0.7, spars)
    // its four panels in two colours, corner to corner
    b.tint(Ink.RED) { x, y -> body[x, y] && (x < cx) == (y < cy) }
    b.tint(Ink.YELLOW) { x, y -> body[x, y] && (x < cx) != (y < cy) }
    // the tail: a wriggling line with three bows on it
    for (k in 1..9) {
        val x = rnd(cx + 0.8 * k * 0.4 - 1.5 * sin(t / 180 + k * 0.7))
        val y = rnd(cy + 6.5 + k * 1.0)
        b.pen = if (k % 3 != 0) Ink.SILVER else intArrayOf(Ink.CYAN, Ink.LIME, Ink.PINK)[k / 3 - 1]
        b.put(x, y, if (k % 3 == 0) 0.9 else 0.4)
        if (k % 3 == 0) { b.put(x - 1, y, 0.7); b.put(x + 1, y, 0.7) }
    }
}

// --- search: a magnifying glass roams over dim marks and stops on a hidden heart, which lights up ---------------------------

private fun magnifier(b: Buf, t: Double) {
    // the marks on the ground: dim dots, one of them a heart
    for (k in 0 until 14) {
        val x = 3 + flr(hash(k * 3.1) * 19)
        val y = 3 + flr(hash(k * 7.7) * 19)
        if (hypot(x - 15.0, y - 15.0) > 4) b.put(x, y, 0.2)
    }
    val found = t > 1100
    val q = min(1.0, (t - 140).coerceAtLeast(0.0) / 960)
    val lx = if (found) 15.0 else 7 + 8 * q + 3 * sin(q * 2 * PI)
    val ly = if (found) 15.0 else 8 + 7 * q - 3 * sin(q * 3 * PI)
    // what is under the lens shows big and bright: the heart is drawn only in it, and in full once found
    val lens = Mask().circle(lx, ly, 4.2)
    for ((j, row) in HEART_S.withIndex()) for ((i, c) in row.withIndex()) {
        if (c != '#') continue
        val x = 13 + i
        val y = 13 + j
        if (lens[x, y]) b.ink(Ink.RED) { b.set(x, y, if (found) 0.95 else 0.6) }
    }
    // the rim and the handle, toward the bottom-right
    val rim = Mask().circle(lx, ly, 5.2 * pop(t)).cut(lens)
    b.ink(Ink.SILVER) { b.shade(rim, 0.65, over = true) }
    b.ink(Ink.BROWN) { b.shade(Mask().seg(lx + 3.8, ly + 3.8, lx + 7.5, ly + 7.5, 1.1), 0.5, over = true) }
    b.ink(Ink.WHITE) { b.put(rnd(lx - 2), rnd(ly - 2), 0.9) } // the glint
    if (found && (t - 1100) % 400 < 200) b.ink(Ink.YELLOW) { b.plus(rnd(lx + 3), rnd(ly - 4), 0.9) }
}

// --- search: a torch in the dark sweeps its beam about and finds a heart, the beam stops and it glows ----------------------

private fun torch(b: Buf, t: Double) {
    val found = t > 1150
    val a = if (found) atan2(-15.0, 6.0) else -PI / 2 + 1.1 * sin((t - 140).coerceAtLeast(0.0) / 260)
    val ox = 12.0
    val oy = 22.0
    // the beam: a cone from the torch, brighter near it
    Grid.each { x, y ->
        val d = atan2(y - oy, x - ox) - a
        val dd = abs(((d + PI) % (2 * PI) + 2 * PI) % (2 * PI) - PI)
        val r = hypot(x - ox, y - oy)
        if (dd < 0.24 && r > 2 && r < 22) b.ink(Ink.YELLOW) { b.put(x, y, 0.1 + 0.22 * (1 - r / 22)) }
    }
    // the heart: there all along, seen only where the beam falls
    for ((j, row) in HEART_S.withIndex()) for ((i, c) in row.withIndex()) {
        if (c != '#') continue
        val x = 16 + i
        val y = 5 + j
        val d = atan2(y - oy, x - ox) - a
        val dd = abs(((d + PI) % (2 * PI) + 2 * PI) % (2 * PI) - PI)
        if (dd < 0.3) b.ink(Ink.RED) { b.set(x, y, if (found) 1.0 else 0.85) }
    }
    if (found && (t - 1150) % 500 < 250) b.ink(Ink.YELLOW) { b.plus(22, 3, 0.85) }
    // the torch itself
    b.ink(Ink.SILVER) { b.shade(Mask().rect(11, 21, 13, 23).rect(10, 20, 14, 20), 0.55, over = true) }
}
