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

/** More looks of friends and pain (15.12.2026: each was shown too often for its two or three looks). */
internal val FRIEND_PAIN_LOOKS: List<Look> = listOf(
    Look(Pic.FRIEND, 3, "сладк* ягод* лет* вместе sweet summer* together cherry", ::cherriesS, ::cherries),
    Look(Pic.FRIEND, 4, "едем ехать дорог* вместе катать* ride* riding road together", ::tandemS, ::tandem),
    Look(Pic.FRIEND, 5, "пить пьем пив* тост* бар* наливай drink* beer* cheers bar", ::mugsS, ::mugs),
    Look(Pic.FRIEND, 6, "фот* снимк* смотр* улыб* photo* picture* smile* camera", ::selfieS, ::selfie),
    Look(Pic.FRIEND, 7, "плеч* подним* высок* достан* shoulder* lift* high reach*", ::shouldersS, ::shoulders),
    Look(Pic.FRIEND, 8, "помо* спас* держ* упа* help* save* hold* fall*", ::ledgeS, ::ledge),
    Look(Pic.FRIEND, 9, "детств* двор* играл* вверх childhood play* kid* up down", ::seesawS, ::seesaw),
    Look(Pic.BROKEN, 3, "окн* стекл* осколк* разби* window* glass crash*", ::paneS, ::pane),
    Look(Pic.BROKEN, 4, "пис* слом* слов* write* wrote snap* word*", ::pencilS, ::pencil),
    Look(Pic.BROKEN, 5, "ночь ночами спать терп* night* sleep* sweet", ::toothS, ::tooth),
    Look(Pic.BROKEN, 6, "нит* держ* потер* пальто thread* hang* lose lost", ::buttonS, ::button),
    Look(Pic.BROKEN, 7, "игл* укол* кукл* нарочно needle* pin* doll* stab*", ::voodooS, ::voodoo),
    Look(Pic.BROKEN, 8, "мост* сжег* берег* между bridge* burn* between", ::bridgeS, ::bridge),
    Look(Pic.BROKEN, 9, "карт* дом* руш* рухн* card* house fall* down", ::cardsS, ::cards),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }

/** [m] in front of what is there, a dark edge round it. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    val w = wide(m)
    for (i in w.m.indices) if (w.m[i]) a[i] = 0f
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** A shape given in its own axes (u along, v across), its middle at ([cx], [cy]), turned by [a]. */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

/** Takes the middle band, where the word is, off a small look. */
private fun Buf.clearWord() { for (y in 8..16) for (x in 0 until Grid.N) a[y * Grid.N + x] = 0f }

// --- friend: two cherries on one stem, never apart: they swing, bump and laugh -------------------------------------------------

private fun cherries(b: Buf, t: Double) {
    val k = pop(t)
    val sw = if (t > 250) sin((t - 250) / 110) else 0.0
    // they swing to each other and bump
    val lx = 6.6 + 0.8 * sw
    val rx = 17.6 - 0.8 * sw
    b.ink(Ink.GREEN) {
        b.soft(14.0, 2.0, lx + 0.4, 11.0, 0.9); b.soft(14.0, 2.0, rx - 0.4, 12.0, 0.9)
        b.shade(Mask().ellipse(18.2, 3.2, 3.8, 1.9), 0.7)
    }
    val happy = t > 250 && sw > 0.2
    for ((i, c) in listOf(lx to 15.5, rx to 16.5).withIndex()) {
        val body = Mask().circle(c.first, c.second, 5.0 * k)
        val holes = Mask()
        val x = rnd(c.first)
        val y = rnd(c.second)
        if (t >= 140) {
            for (e in intArrayOf(-2, 2)) { holes[x + e, y - 1] = true; if (!happy) holes[x + e, y - 2] = true }
            for (m in -1..1) holes[x + m, y + 2] = true
            holes[x - 2, y + 1] = true; holes[x + 2, y + 1] = true
            if (happy) holes[x, y + 3] = true
        }
        b.front(body, if (i == 0) Ink.RED else Ink.ROSE, if (i == 0) 0.85 else 0.65, holes)
    }
}

private fun cherriesS(b: Buf, t: Double) {
    val d = if (tk(t, 260.0) % 2 == 0) 0 else 1
    b.ink(Ink.GREEN) { b.put(12, 0, 0.8); b.put(11, 1, 0.8); b.put(13, 1, 0.8); b.put(10, 2, 0.8); b.put(14, 2, 0.8); b.put(13, 0, 0.6); b.put(14, 0, 0.6) }
    b.ink(Ink.RED) { for (s in intArrayOf(-1, 1)) { val x = 12 + s * (4 - d); for (a in -1..1) for (y in 3..6) if (a == 0 || y in 4..5) b.put(x + a, y, 1.0); if (d == 0) { b.put(x - 1, 3, 0.5); b.put(x + 1, 3, 0.5) } } }
}

// --- friend: two on one bicycle -------------------------------------------------------------------------------------------------

private fun tandem(b: Buf, t: Double) {
    val x0 = -22 * (1 - ease(t / 300))
    val turn = t / 130
    val dy = if (tk(t, 180.0) % 2 == 0) 0 else 1
    // wheels with two turning spokes
    b.ink(Ink.SILVER) {
        for (cx in doubleArrayOf(5.5, 18.5)) {
            b.ring(cx + x0, 17.0, 4.2, 1.0, 0.95)
            for (k in 0..1) { val a = turn + k * PI / 2; b.soft(cx + x0 - 3 * cos(a), 17 - 3 * sin(a), cx + x0 + 3 * cos(a), 17 + 3 * sin(a), 0.3) }
        }
    }
    // the frame, and both handlebars
    b.ink(Ink.RED) {
        b.soft(5.5 + x0, 17.0, 7.0 + x0, 12.0, 0.8); b.soft(7.0 + x0, 12.0, 17.5 + x0, 12.0, 0.8); b.soft(17.5 + x0, 12.0, 18.5 + x0, 17.0, 0.8)
        b.soft(12.0 + x0, 17.0, 7.0 + x0, 12.0, 0.8); b.soft(12.0 + x0, 17.0, 17.0 + x0, 12.0, 0.8)
    }
    // the riders: round heads, leaning backs, arms out
    for ((k, sx) in doubleArrayOf(6.0, 13.0).withIndex()) {
        val x = sx + x0
        b.ink(if (k == 0) Ink.SKY else Ink.LIME) {
            val body = Mask().seg(x, 10.0 + dy, x + 1.8, 6.5 + dy, 3.0)
            b.shade(body, 0.75)
            b.soft(x + 2.2, 7.0 + dy, x + 4.8, 9.5 + dy, 0.85)
        }
        b.ink(Ink.SKIN) { b.shade(Mask().circle(x + 2.6, 3.0 + dy, 1.9), 1.0) }
    }
    b.ink(Ink.GREEN) { for (x in 0 until Grid.N) if (Math.floorMod(x + tk(t, 70.0), 5) < 3) b.put(x, 22, 0.5) }
}

private fun tandemS(b: Buf, t: Double) {
    val x = 6 + rnd(3 * sin(t / 600))
    b.ink(Ink.SILVER) { for (cx in intArrayOf(x + 2, x + 9)) { b.ring(cx.toDouble(), 21.0, 1.6, 0.9, 0.8) } }
    b.ink(Ink.RED) { for (k in 2..9) b.put(x + k, 19, 0.7) }
    b.ink(Ink.SKIN) { for (k in intArrayOf(3, 7)) { b.put(x + k, 17, 1.0); b.put(x + k, 18, 0.8) } }
    b.ink(Ink.GREEN) { for (k in 4..20) if (Math.floorMod(k + tk(t, 80.0), 4) < 2) b.put(k, 23, 0.4) }
}

// --- friend: two mugs clink, the foam flies ---------------------------------------------------------------------------------------

private fun mugs(b: Buf, t: Double) {
    val u = (t - 100) % 700
    // they swing together, knock, and swing apart a little
    val near = if (t < 100) 0.0 else if (u < 220) ease(u / 220) else 1 - 0.75 * ease((u - 260) / 300)
    for (s in intArrayOf(-1, 1)) {
        val a = -s * 0.2 * near
        val cx = 12 + s * (6.6 - 1.4 * near)
        val handle = turned(cx + s * 3.6, 14.5, a) { p, q -> hypot(p, q * 0.8) in 1.9..3.2 && p * s > 0 }
        b.ink(Ink.SILVER) { b.shade(handle, 0.85) }
        val mug = turned(cx, 14.0, a) { p, q -> abs(p) <= 3.5 && q in -4.0..7.0 }
        b.ink(Ink.AMBER) { b.shade(mug, 0.42, over = true) }
        val foam = turned(cx, 14.0, a) { p, q -> q in -7.4..-3.4 && abs(p) <= 4.2 && q > -6.0 - 1.4 * abs(cos(p * 1.2)) }
        b.ink(Ink.WHITE) { b.shade(foam, 1.0, over = true) }
        // a run of foam down the glass
        val run = turned(cx, 14.0, a) { p, q -> abs(p + s * 1.5) <= 0.6 && q in -4.0..0.5 }
        b.ink(Ink.WHITE) { for (i in run.m.indices) if (run.m[i]) b.set(i % Grid.N, i / Grid.N, 1.0) }
    }
    if (u > 200 && t > 100) b.ink(Ink.CREAM) {
        val q = (u - 200) / 400
        if (q < 1) for (k in 0..5) { val w = (k - 2.5) * 2.0; b.dot(12 + w * q * 1.8, 5 - (4 + k % 2 * 2) * q + 7 * q * q, 1 - 0.6 * q) }
    }
}

private fun mugsS(b: Buf, t: Double) {
    val hit = t % 700 in 200.0..420.0
    val d = if (hit) 0 else 2
    for (s in intArrayOf(-1, 1)) {
        val x = 12 + s * (3 + d)
        b.ink(Ink.WHITE) { for (k in -2..2) b.put(x + k, 18, 1.0) }
        b.ink(Ink.AMBER) { for (k in -1..1) for (y in 19..22) b.put(x + k, y, 0.6); b.put(x + s * 3, 20, 0.7); b.put(x + s * 3, 21, 0.7); b.put(x + s * 2, 19, 0.5); b.put(x + s * 2, 22, 0.5) }
    }
    if (hit) b.ink(Ink.CREAM) { b.put(12, 17, 1.0); b.put(9, 17, 0.6); b.put(15, 17, 0.6) }
}

// --- friend: two faces squeezed into one phone, and a flash ---------------------------------------------------------------------------

private fun selfie(b: Buf, t: Double) {
    val shot = t in 800.0..920.0
    val y0 = if (t < 220) rnd(10 * (1 - ease(t / 220))) else 0
    b.ink(Ink.SILVER) {
        for (x in 3..21) for (y in 3..21) if ((x == 3 || x == 21 || y == 3 || y == 21) && !((x == 3 || x == 21) && (y == 3 || y == 21))) b.put(x, y + y0, 0.55)
        if (y0 == 0) { b.put(11, 23, 0.8); b.put(12, 23, 0.8); b.put(13, 23, 0.8) } // the shutter
    }
    // cheek to cheek: one behind, one in front; they grin for the shot
    val lean = rnd(ease((t - 300) / 300))
    val happy = t > 500
    for (s in intArrayOf(1, -1)) {
        val cx = 12 + s * (4 - (if (s > 0) lean else 0))
        val cy = (if (s < 0) 14 else 10) + y0
        val face = Mask().circle(cx.toDouble(), cy.toDouble(), 5.2)
        val holes = Mask()
        for (e in intArrayOf(-2, 2)) { holes[cx + e, cy - 1] = true; if (!happy) holes[cx + e, cy - 2] = true }
        for (k in -1..1) holes[cx + k, cy + 2] = true
        if (happy) { holes[cx - 2, cy + 1] = true; holes[cx + 2, cy + 1] = true; holes[cx, cy + 3] = true }
        b.front(face, if (s < 0) Ink.YELLOW else Ink.ORANGE, if (s < 0) 0.9 else 0.5, holes)
    }
    if (shot) b.ink(Ink.WHITE) { for (x in 4..20) for (y in 4..20) if (b.a[y * Grid.N + x] < 0.1f) b.set(x, y, 0.6) }
    if (t in 920.0..1200.0) b.ink(Ink.WHITE) { for (k in 0 until 4) { val w = k * PI / 2 + PI / 4; b.dot(12 + 11 * cos(w), 12 + 11 * sin(w), 1 - (t - 920) / 320) } }
}

private fun selfieS(b: Buf, t: Double) {
    val shot = t % 1400 in 800.0..920.0
    b.ink(Ink.SILVER) { for (s in intArrayOf(0, 1)) for (k in 0..3) { val x = if (s == 0) 5 + k else 19 - k; b.put(x, 1, 0.7); b.put(x, 23, 0.7); if (k < 3) { b.put(if (s == 0) 5 else 19, 1 + k, 0.7); b.put(if (s == 0) 5 else 19, 23 - k, 0.7) } } }
    b.ink(Ink.SKIN) { for (x in intArrayOf(10, 14)) for (dx in -1..1) for (y in 3..5) if (dx != 0 && y == 3 || y == 5 || dx == 0 && y == 4 || dx != 0 && y == 4) b.put(x + dx, y, if (y == 3) 1.0 else 0.6) }
    b.ink(if (shot) Ink.WHITE else Ink.RED) { b.put(12, 22, if (shot) 1.0 else 0.8); if (shot) b.plus(12, 21, 1.0) }
}

// --- friend: one stands on the other's shoulders and picks the apple -----------------------------------------------------------

private fun shoulders(b: Buf, t: Double) {
    val climb = ease((t - 150) / 350)
    val got = t > 800
    val wob = if (t in 450.0..1000.0) rnd(0.8 * sin(t / 80)) else 0
    // the branch and its apple
    b.ink(Ink.GREEN) { for (x in 14..24) b.put(x, 2 + (if (x < 17) 1 else 0), 0.5); for (x in 18..20) b.put(x, 1, 0.5) }
    val ty = 3 + rnd(13 * (1 - climb))
    val ax = if (got) 15 + wob else 18
    val ay = if (got) ty - 1 else 6
    // the lower one stands firm, hands on the other's ankles
    b.ink(Ink.SKY) {
        b.shade(Mask().rect(9, 18, 13, 20), 0.6)
        for (y in 21..23) { b.put(9, y, 0.6); b.put(10, y, 0.5); b.put(12, y, 0.5); b.put(13, y, 0.6) }
        for (y in 15..18) { b.put(7, y, 0.8); b.put(15, y, 0.8) }
        b.put(8, 18, 0.8); b.put(14, 18, 0.8)
    }
    b.ink(Ink.SKIN) { b.shade(Mask().circle(11.0, 15.0, 2.1), 0.95) }
    // the upper one
    b.ink(Ink.AMBER) {
        val x = 11 + wob
        for (y in ty + 8..ty + 10) { b.put(x - 2, y, 0.8); b.put(x + 2, y, 0.8) }
        b.shade(Mask().rect(x - 2, ty + 4, x + 2, ty + 7), 0.8)
        b.soft(x + 3.0, ty + 4.0, if (climb >= 1) ax - 1.0 else x + 5.0, if (climb >= 1) ay + 1.0 else ty + 6.0, 0.9)
        b.soft(x - 3.0, ty + 4.0, x - 5.0, ty + 6.0, 0.9)
        b.ink(Ink.SKIN) { b.shade(Mask().circle(x.toDouble(), ty + 1.0, 2.1), 1.0) }
    }
    b.ink(Ink.RED) { b.shade(Mask().circle(ax.toDouble() + 0.5, ay.toDouble(), 1.6), 1.0, over = true) }
    if (got) b.ink(Ink.YELLOW) { for (k in 0..2) if ((tk(t, 130.0) + k) % 3 == 0) b.plus(intArrayOf(4, 20, 4)[k], intArrayOf(6, 11, 13)[k], 1.0) }
}

private fun shouldersS(b: Buf, t: Double) {
    // a head and hands over the word, legs and the one who holds them under it: the word is in between
    val d = if (tk(t, 300.0) % 2 == 0) 0 else 1
    b.ink(Ink.SKIN) { for (x in 11..13) for (y in 2..4) b.put(x, y + d, 1.0) }
    b.ink(Ink.AMBER) { for (x in 10..14) b.put(x, 6 + d, 0.8); b.put(8, 4 + d, 0.8); b.put(9, 5 + d, 0.8); b.put(16, 4 + d, 0.8); b.put(15, 5 + d, 0.8) }
    b.ink(Ink.RED) { b.put(17, 2 + d, 1.0); b.put(18, 2 + d, 1.0); b.put(17, 3 + d, 1.0); b.put(18, 3 + d, 1.0) }
    b.ink(Ink.SKIN) { for (x in 11..13) for (y in 17..19) b.put(x, y, 0.9) }
    b.ink(Ink.SKY) { for (x in 10..14) b.put(x, 21, 0.8); for (x in intArrayOf(8, 16)) for (y in 17..20) b.put(x, y, 0.8); for (y in 22..23) { b.put(10, y, 0.7); b.put(14, y, 0.7) } }
}

// --- friend: on a ledge against the sun one pulls the other up --------------------------------------------------------------------------

private fun ledge(b: Buf, t: Double) {
    val dark = Mask().rect(0, 15, 10, 24).rect(0, 18, 12, 24).rect(0, 14, 7, 14)
    val q = ease((t - 350) / 500)
    val up = t > 900
    // the one above
    val ax = 7.0
    dark.circle(ax, 5.0, 1.9).seg(ax, 8.0, ax - 0.5, 10.5, 2.4).seg(ax - 0.5, 11.0, ax - 2.5, 14.0, 1.4).seg(ax, 11.0, ax + 1.5, 14.0, 1.4)
    // the one who hangs, then stands beside on the ledge with a hand up
    val bx = 17.0 - 1.0 * q
    val by = 13.0 - 8.0 * q
    dark.circle(bx, by, 1.9).seg(bx, by + 3, bx, by + 6, 2.4).seg(bx, by + 6, bx - 1.2, by + 9.5, 1.4).seg(bx, by + 6, bx + 1.5, by + 9.5, 1.4)
    if (!up) dark.seg(ax + 0.5, 8.0, bx - 0.8, by + 2.6, 1.3)
    else { // both throw their hands up; the second has the edge of the rock under his feet
        dark.rect(8, 15, 17, 24)
        for (x in doubleArrayOf(ax, bx)) { dark.seg(x, 7.8, x - 3.5, 4.5, 1.2); dark.seg(x, 7.8, x + 3.5, 4.5, 1.2) }
    }
    b.ink(Ink.AMBER) {
        val on = 0.8 * min(1.0, t / 130)
        Grid.each { x, y -> if (!dark[x, y]) b.put(x, y, on * (1.15 - 0.03 * y)) }
    }
}

private fun ledgeS(b: Buf, t: Double) {
    val u = t % 1300
    val q = ease((u - 300) / 500)
    // one above the word lets a rope down, the other under it climbs
    b.ink(Ink.SKY) { for (x in 2..10) b.put(x, 7, 0.5); b.put(9, 3, 1.0); for (y in 4..6) b.put(9, y, 0.9); b.put(10, 4, 0.9); b.put(11, 5, 0.9) }
    b.ink(Ink.AMBER) { for (y in 5..7) b.put(13, y, 0.6); for (y in 17..rnd(20 - 2 * q)) b.put(13, y, 0.6); b.put(12, 5, 0.6) }
    val y = 20 - rnd(2 * q)
    b.ink(Ink.LIME) { b.put(14, y - 1, 1.0); b.put(15, y - 1, 1.0); for (k in 0..2) b.put(15, y + k, 0.9); b.put(14, y + 1, 0.9); b.put(14, y + 3, 0.8); b.put(16, y + 3, 0.8) }
}

// --- friend: two on a seesaw ---------------------------------------------------------------------------------------------------------------

private fun seesaw(b: Buf, t: Double) {
    val a = 0.34 * sin(t / 230)
    val c = cos(a)
    val s = sin(a)
    val plank = turned(12.0, 15.0, a) { u, v -> abs(u) <= 11.5 && abs(v) <= 0.9 }
    for (k in intArrayOf(-1, 1)) {
        // each sits on an end, upright; the one who goes up throws the arms up
        val x = 12 + k * 8.0 * c
        val y = 15 + k * 8.0 * s - 2
        val high = k * s < -0.12
        b.ink(if (k < 0) Ink.SKY else Ink.PINK) {
            b.shade(Mask().rect(rnd(x) - 1, rnd(y) - 4, rnd(x) + 1, rnd(y)), 0.7)
            for (e in intArrayOf(-1, 1)) if (high) { b.put(rnd(x) + e * 2, rnd(y) - 4, 0.9); b.put(rnd(x) + e * 3, rnd(y) - 5, 0.9); b.put(rnd(x) + e * 3, rnd(y) - 6, 0.9) } else b.put(rnd(x) + e * 2, rnd(y) - 2, 0.8)
        }
        b.ink(Ink.SKIN) { b.shade(Mask().circle(rnd(x).toDouble(), rnd(y) - 7.0, 2.2), 1.0) }
    }
    b.front(plank, Ink.AMBER, 0.85)
    b.front(Mask().poly(12.0, 16.2, 16.5, 22.5, 7.5, 22.5), Ink.RED, 0.6)
}

private fun seesawS(b: Buf, t: Double) {
    val k = sin(t / 260)
    b.ink(Ink.AMBER) { b.soft(5.0, 21 - 1.6 * k, 19.0, 21 + 1.6 * k, 0.8) }
    b.ink(Ink.SKY) { val y = rnd(21 - 1.5 * k) - 1; for (j in 0..2) b.put(6, y - j, 1.0) }
    b.ink(Ink.PINK) { val y = rnd(21 + 1.5 * k) - 1; for (j in 0..2) b.put(18, y - j, 1.0) }
    b.ink(Ink.RED) { b.put(12, 22, 0.7); for (x in 11..13) b.put(x, 23, 0.7) }
    b.clearWord()
}

// --- pain: a blow, cracks run over the pane, and it falls out of its frame ------------------------------------------------------------------

private const val HIT_X = 10.0
private const val HIT_Y = 10.0

/** Seven rays of the crack and a broken ring between them: which piece the cell is in, or -1 on a crack. */
private fun piece(x: Int, y: Int): Int {
    val dx = x - HIT_X
    val dy = y - HIT_Y
    val r = hypot(dx, dy)
    val f = (atan2(dy, dx) + (if (r < 6) 0.0 else 0.12) + PI + 0.25) / (2 * PI) * 7
    val k = Math.floorMod(floor(f).toInt(), 7)
    if (abs(f - floor(f + 0.5)) * 2 * PI / 7 * r < 0.5) return -1
    val ring = 7.5 + 1.6 * (k % 3 - 1)
    if (k % 3 != 0 && abs(r - ring) < 0.5) return -1
    return k * 3 + (if (k % 3 != 0 && r > ring) 1 else 0)
}

private fun pane(b: Buf, t: Double) {
    val hit = 130.0
    val far = if (t < hit) 0.0 else 22 * ease((t - hit) / 300)
    val drop = 950.0
    Grid.each { x, y ->
        val k = piece(x, y)
        val r = hypot(x - HIT_X, y - HIT_Y)
        if (t < drop) {
            if (k < 0 && r <= far) b.ink(Ink.WHITE) { b.put(x, y, 1.0) }
            else b.ink(Ink.ICE) { b.put(x, y, if (abs(x - y - 8) < 2 || abs(x - y + 9) < 1) 0.34 else 0.16) }
        }
    }
    if (t < drop) { if (far > 0) b.ink(Ink.WHITE) { b.disc(HIT_X, HIT_Y, 1.2, 1.0) }; return }
    // every piece drops on its own, the lower ones first
    Grid.each { x, y ->
        for (k in 0 until 21) {
            val start = drop + (if (k % 3 == 0) 60 else if (k / 3 in 0..3) 160 else 0) + 110 * hash(k * 7)
            val f = maxOf(0.0, t - start) / 1000
            val dy = rnd(70 * f * f)
            val dx = rnd((hash(k * 3) - 0.5) * 8 * f)
            if (y - dy < 0 || x - dx !in 0 until Grid.N || piece(x - dx, y - dy) != k || !Grid.vis(x - dx, y - dy)) continue
            b.ink(Ink.ICE) { b.put(x, y, 0.35 + 0.45 * hash(k * 11)) }
        }
    }
}

private fun paneS(b: Buf, t: Double) {
    val n = tk(t % 1300, 70.0) + 2
    // each crack is a broken line from the word to the rim
    val rays = listOf(listOf(7 to 7, 5 to 5, 6 to 3, 4 to 2), listOf(12 to 7, 13 to 4, 11 to 2, 12 to 0), listOf(17 to 7, 18 to 4, 20 to 4, 21 to 3),
        listOf(7 to 17, 6 to 19, 4 to 19, 4 to 21), listOf(12 to 17, 11 to 20, 13 to 22, 12 to 24), listOf(17 to 17, 19 to 19, 18 to 21, 20 to 22))
    b.ink(Ink.ICE) {
        for ((k, ray) in rays.withIndex()) for (i in 0..2) if (i * 3 + k % 3 < n) b.line(ray[i].first, ray[i].second, ray[i + 1].first, ray[i + 1].second, 1.0)
    }
}

// --- pain: a pencil bends and snaps -------------------------------------------------------------------------------------------------------------

private fun pencil(b: Buf, t: Double) {
    val snap = 620.0
    val open = if (t < snap) 0.0 else ease((t - snap) / 160)
    val x0 = rnd(20 * (1 - ease(t / 230)))
    val jit = if (t in 380.0..snap && tk(t, 45.0) % 2 == 0) 1 else 0
    for (s in intArrayOf(-1, 1)) {
        // whole it lies flat; broken, each half tips down at the break
        val a = s * -0.42 * open
        val cx = 12 + s * (5.8 + 0.8 * open) + x0
        val cy = 11.5 + 1.0 * open + (if (s < 0) jit else 0)
        fun part(from: Double, to: Double, w: Double) = turned(cx, cy, a) { u, v ->
            val k = s * u + 5.8
            // the break is toothed
            k >= from + (if (from == 0.0 && open > 0) (if (rnd(v + 4) / 2 % 2 == 0) 1.8 else 0.0) else 0.0) && k <= to && abs(v) <= w
        }
        val line = turned(cx, cy, a) { _, v -> open == 0.0 && abs(v) < 0.5 }
        if (s < 0) { // the sharpened end
            b.ink(Ink.YELLOW) { b.shade(part(0.0, 4.8, 3.2).cut(line), 0.7, line) }
            val wood = turned(cx, cy, a) { u, v -> val k = -u + 5.8; k in 5.8..9.4 && abs(v) <= 3.2 * (10.8 - k) / 5.0 }
            b.ink(Ink.CREAM) { b.shade(wood, 0.45) }
            b.ink(Ink.WHITE) { b.shade(turned(cx, cy, a) { u, v -> val k = -u + 5.8; k in 8.6..11.4 && abs(v) <= 1.1 }, 1.0, over = true) }
        } else { // the rubber behind its band
            b.ink(Ink.YELLOW) { b.shade(part(0.0, 6.4, 3.2).cut(line), 0.7, line) }
            b.ink(Ink.PINK) { b.shade(part(7.6, 10.8, 3.2), 1.0) }
        }
    }
    if (t > snap) b.ink(Ink.CREAM) {
        val q = (t - snap) / 450
        if (q < 1) for (k in 0..5) { val w = (k - 2.5) * 0.55 - PI / 2; b.dot(12 + (3 + 8 * q) * cos(w), 9 + (3 + 8 * q) * sin(w) + 5 * q * q, 1 - q * 0.7) }
    }
}

private fun pencilS(b: Buf, t: Double) {
    val broke = t % 1300 > 500
    val d = if (broke) 1 else 0
    b.ink(Ink.YELLOW) {
        for (y in 3..5) { for (x in 7..11) b.put(x - d, y - (if (broke && x < 9) 1 else 0) + d, if (y == 4) 1.0 else 0.6); for (x in 12..16) b.put(x + d, y - (if (broke && x > 14) 1 else 0) + d, if (y == 4) 1.0 else 0.6) }
    }
    b.ink(Ink.WHITE) { b.put(6 - d, 4, 0.9); b.put(5 - d, 4, 0.9) }
    b.ink(Ink.PINK) { for (y in 3..5) b.put(18 + d, y, 0.8) }
    if (broke) b.ink(Ink.CREAM) { b.put(12, 2, 1.0); b.put(11, 0, 0.7); b.put(13, 1, 0.7) }
}

// --- pain: a tooth aches --------------------------------------------------------------------------------------------------------------------------

private fun tooth(b: Buf, t: Double) {
    val u = t % 560
    val ache = t > 250 && u in 0.0..170.0
    val k = pop(t) * (if (ache) 1.08 else 1.0)
    val dx = if (ache && tk(t, 42.0) % 2 == 0) 1 else 0
    val body = mask { x, y ->
        val px = (x - 12.0 - dx) / k
        val py = (y - 12.0) / k
        // the crown with its two bumps, and two roots
        py in -8.0..3.0 && abs(px) <= 7.4 - 0.12 * (py + 3).pow(2) * (if (py < -3) 1.0 else 0.25) && !(py < -6.4 && abs(px) < 1.6) ||
            py in 3.0..9.5 && abs(abs(px) - 4.6 + 0.12 * (py - 3)) <= 2.3 - 0.2 * (py - 3)
    }
    val holes = Mask()
    if (t >= 140) {
        holes.cells(7, 7, 8, 8, 9, 9, 8, 10, 7, 11) // > <
        holes.cells(17, 7, 16, 8, 15, 9, 16, 10, 17, 11)
        holes.cells(9, 14, 10, 13, 11, 14, 12, 13, 13, 14, 14, 13, 15, 14)
    }
    val h = holes.shift(dx, 0)
    b.ink(Ink.WHITE) { b.shade(body.cut(h), 0.75, h) }
    if (ache) b.ink(Ink.RED) { // the ache shoots out to both sides
        for (s in intArrayOf(-1, 1)) { val x = 12 + s * 10; b.put(x, 6, 1.0); b.put(x + s, 7, 1.0); b.put(x, 8, 1.0); b.put(x + s, 9, 1.0); b.put(x, 10, 1.0) }
    }
}

private fun toothS(b: Buf, t: Double) {
    val ache = t % 600 < 220
    val d = if (ache && tk(t, 45.0) % 2 == 0) 1 else 0
    b.ink(Ink.WHITE) { b.sprite(listOf("##.##", "#####", "#####", "##.##", "#...#", "#...#"), 10 + d, 1, if (ache) 1.0 else 0.7) }
    if (ache) b.ink(Ink.RED) { for (s in intArrayOf(-1, 1)) { b.put(12 + s * 5, 1, 1.0); b.put(12 + s * 6, 2, 1.0); b.put(12 + s * 5, 3, 1.0); b.put(12 + s * 6, 4, 1.0) } }
    b.ink(Ink.RED) { for (x in 8..16) b.put(x, 21 - (if (x % 4 == 2) 1 else if (x % 4 == 0) -1 else 0), if (ache) 0.9 else 0.35) }
}

// --- pain: a button on its last thread; the thread gives --------------------------------------------------------------------------------------------

private fun button(b: Buf, t: Double) {
    val off = 1000.0
    val sw = 0.22 * sin(t / 190) * (if (t < off) 1.0 else 0.6)
    b.ink(Ink.BLUE) { for (y in 0..3) for (x in 0 until Grid.N) if (y < 3 || x % 2 == 0) b.put(x, y, if (y == 3) 0.6 else 0.4) } // the cloth and its stitches
    val fall = if (t > off) 45 * ((t - off) / 1000).pow(2) else 0.0
    val px = 12 + 11.5 * sin(sw)
    val py = 2.5 + 11.5 * cos(sw) + fall
    b.ink(Ink.WHITE) { if (t < off) b.soft(12.0, 4.0, px, py - 2, 0.9) else { val c = min(1.0, (t - off) / 150); b.soft(12.0, 4.0, 13 + 2 * sin(t / 60) * (1 - c * 0.5), 8.0 - 1.5 * c, 0.9) } }
    val body = Mask().circle(px, py, 7.6)
    val ix = rnd(px)
    val iy = rnd(py)
    val holes = Mask()
    for (dx in intArrayOf(-3, 2)) for (dy in intArrayOf(-3, 2)) holes.rect(ix + dx, iy + dy, ix + dx + 1, iy + dy + 1)
    b.front(body, Ink.RED, 0.62, holes)
    // the rim stands up brighter; a stitch of the thread is still in two of the holes
    b.ink(Ink.RED) { Grid.each { x, y -> if (body[x, y] && hypot(x - px, y - py) > 6.2) b.set(x, y, 1.0) } }
    if (t < off) b.ink(Ink.WHITE) { for (k in -2..2) b.set(ix + k, iy - 2, 1.0) }
}

private fun buttonS(b: Buf, t: Double) {
    val u = t % 1400
    val btn = listOf(".###.", "#.#.#", "#####", "#.#.#", ".###.")
    val dx = rnd(1.3 * sin(u / 190))
    b.ink(Ink.WHITE) { b.put(12, 0, 0.9); b.put(12, 1, 0.9) }
    b.ink(Ink.RED) { if (u < 750) b.sprite(btn, 10 + dx, 2, 0.9) else b.sprite(btn, 10, min(20, 17 + rnd((u - 750) / 60)), 0.9) }
}

// --- pain: a rag doll with a pin in it ------------------------------------------------------------------------------------------------------------------

private fun voodoo(b: Buf, t: Double) {
    val u = (t - 350) % 650
    val stab = t > 350
    val jerk = if (stab && u < 160) (if (tk(u, 45.0) % 2 == 0) 1 else -1) else 0
    val dy = rnd(-14 * (1 - ease(t / 220)))
    val cx = 10.5 + jerk
    val body = Mask().circle(cx, 7.5 + dy, 5.6).rect(rnd(cx) - 3, 12 + dy, rnd(cx) + 3, 19 + dy).seg(cx - 3, 14.5 + dy, cx - 7.5, 12.5 + dy, 3.2).seg(cx + 3, 14.5 + dy, cx + 7.5, 16.5 + dy, 3.2)
        .seg(cx - 2.2, 19.0 + dy, cx - 2.8, 22.5 + dy, 3.2).seg(cx + 2.2, 19.0 + dy, cx + 2.8, 22.5 + dy, 3.2)
    val holes = Mask()
    val x = rnd(cx)
    val y = 7 + dy
    holes.cells(x - 4, y - 2, x - 2, y - 2, x - 3, y - 1, x - 4, y, x - 2, y) // an X for an eye
    holes.cells(x + 2, y - 2, x + 3, y - 2, x + 2, y - 1, x + 3, y - 1) // a button for the other
    for (k in -3..3) holes[x + k, y + 3] = true // the sewn mouth
    b.ink(Ink.BROWN) { b.shade(body.cut(holes), 0.6, holes) }
    b.ink(Ink.RED) { b.sprite(listOf("#.#", "###", ".#."), x - 1, 14 + dy, 1.0) }
    // the pin: a long needle with a round head
    val q = if (!stab) 0.0 else if (u < 70) u / 70 else 1 - ease((u - 420) / 200)
    val d = 6 * (1 - q)
    val line = Mask().seg(13.0 + d, 12.5 - d * 0.75, 19.5 + d, 7.6 - d * 0.75, 1.1)
    if (t > 200) { b.front(line, Ink.SILVER, 1.0); b.front(Mask().circle(20.5 + d, 6.8 - d * 0.75, 1.9), Ink.CYAN, 1.0) }
}

private fun voodooS(b: Buf, t: Double) {
    val u = t % 800
    val hit = u < 200
    val d = if (hit && tk(u, 50.0) % 2 == 0) 1 else 0
    b.ink(Ink.BROWN) { b.sprite(listOf("..###..", "..###..", "#######", "..###..", "..#.#..", "..#.#.."), 9 + d, 18, 0.65) }
    b.ink(Ink.RED) { b.put(12 + d, 20, 1.0) }
    val y = if (hit) 2 else 0
    b.ink(Ink.CYAN) { for (x in 11..13) for (k in 0..1) b.put(x, y + k, 1.0) }
    b.ink(Ink.SILVER) { for (k in 2..5) b.put(12, y + k, 0.9) }
}

// --- pain: the bridge between two banks breaks in the middle --------------------------------------------------------------------------------------------------

private fun bridge(b: Buf, t: Double) {
    val brk = 600.0
    val shiver = if (t in 350.0..brk) (if (tk(t, 45.0) % 2 == 0) 1 else 0) else 0
    val q = if (t < brk) 0.0 else ease((t - brk) / 350)
    val y0 = 13 + rnd(8 * (1 - ease(t / 220)))
    b.ink(Ink.BLUE) { for (x in 0 until Grid.N) { val w = if (Math.floorMod(x + tk(t, 130.0), 6) < 3) 0 else 1; b.put(x, 21 + w, 0.5) } }
    // two towers on their piers
    b.ink(Ink.SILVER) { for (s in intArrayOf(5, 18)) b.shade(Mask().rect(s, y0 - 9, s + 1, y0 + 6), 0.7) }
    // the cables: whole, they sag between the towers; broken, they hang down
    b.ink(Ink.ORANGE) {
        for (s in intArrayOf(-1, 1)) {
            val tx = 12 + s * 6
            b.soft(tx.toDouble(), y0 - 9.0, 12.0 + s * 12, y0 - 1.0, 0.7)
            if (t < brk) for (k in 0..6) { val z = k / 6.0; b.dot(12 + s * 6 * z, y0 - 9 + 7 * (1 - z * z), 0.8) }
            else b.soft(tx.toDouble(), y0 - 9.0, tx - s * (3.0 - 1.5 * q), y0 - 9 + 5 + 4 * q, 0.7)
        }
    }
    // the deck: two halves turn down on their towers
    for (s in intArrayOf(-1, 1)) {
        val tx = 12 + s * 6.0
        b.ink(Ink.RED) { b.shade(mask { x, y -> y in y0 + shiver * 0..y0 + 1 && (x - tx) * s >= 0 }, 0.85) }
        val a = 0.75 * q
        b.ink(Ink.RED) { b.shade(turned(tx, y0 + 0.5, if (s < 0) a else -a) { u, v -> -s * u in 0.0..(if (q > 0) 5.0 else 6.0) && abs(v) <= 0.9 }, 0.95) }
    }
    if (shiver == 1) b.ink(Ink.WHITE) { b.set(12, y0, 0.0); b.set(12, y0 + 1, 0.0) }
    if (t > brk) b.ink(Ink.AMBER) { for (k in 0..4) { val f = (t - brk) / 1000; val y = y0 + 1 + 34 * f * f + k % 2 * 2; if (y < 21) b.dot(10 + k * 1.0 + (k - 2) * f * 3, y, 0.9) } }
    if (t in brk + 480..brk + 800) b.ink(Ink.ICE) { val z = (t - brk - 480) / 320; for (s in intArrayOf(-1, 1)) for (k in 1..2) b.dot(12 + s * k * (1 + 2 * z), 20 - 4 * z * k / 2 + 3 * z * z, 1 - z * 0.7) }
}

private fun bridgeS(b: Buf, t: Double) {
    val u = t % 1300
    val q = if (u < 500) 0.0 else ease((u - 500) / 250)
    b.ink(Ink.SILVER) { for (x in intArrayOf(7, 17)) for (y in 17..22) b.put(x, y, 0.7) }
    b.ink(Ink.RED) { for (x in 3..7) { b.put(x, 19, 0.95); b.put(24 - x, 19, 0.95) }; b.soft(7.0, 19.0, 11.5 - 1.5 * q, 19 + 3.5 * q, 0.95); b.soft(17.0, 19.0, 12.5 + 1.5 * q, 19 + 3.5 * q, 0.95) }
    b.ink(Ink.BLUE) { for (x in 5..19) if ((x + tk(t, 160.0)) % 4 < 2) b.put(x, 23, 0.4) }
    if (q > 0.2) b.ink(Ink.AMBER) { b.put(12, min(22, 19 + rnd((u - 500) / 120)), 1.0) }
}

// --- pain: a house of cards comes down --------------------------------------------------------------------------------------------------------------------------

/** The cards: middle x and y, the lean, half the length. */
private val HOUSE: List<DoubleArray> = buildList {
    for (row in 0..2) for (k in 0..row) {
        val cx = 12 + (k - row / 2.0) * 7
        val cy = 4.5 + row * 7
        add(doubleArrayOf(cx - 1.7, cy, PI - 1.12, 3.0)); add(doubleArrayOf(cx + 1.7, cy, 1.12, 3.0))
    }
    add(doubleArrayOf(12.0, 8.0, 0.0, 3.0))
    add(doubleArrayOf(8.5, 15.0, 0.0, 3.0)); add(doubleArrayOf(15.5, 15.0, 0.0, 3.0))
}

private fun cards(b: Buf, t: Double) {
    val down = 650.0
    val shown = if (t >= 300) HOUSE.size else 0
    val sway = if (t in 350.0..down) (if (tk(t, 60.0) % 2 == 0) 0.5 else -0.5) else 0.0
    for ((i, c) in HOUSE.withIndex()) {
        val row = (c[1] / 7).toInt()
        // built from the floor up, then each card tumbles into the heap
        if (shown == 0 && t < (2 - row) * 90) continue
        val f = clamp((t - down - hash(i * 5) * 160) / 420, 0.0, 1.0)
        val x = c[0] + sway * (2 - row) + (hash(i * 7) - 0.5) * 10 * f
        val floorY = 22.0 - (i % 4) * 1.8
        val y = c[1] + (floorY - c[1]) * f * f
        val a = c[2] + (if (hash(i * 3) > 0.5) 1 else -1) * f * 2.4
        val lie = if (f >= 1) (hash(i * 13) - 0.5) * 0.7 else a
        b.ink(if (i % 3 == 0) Ink.RED else Ink.WHITE) { b.soft(x - c[3] * cos(lie), y - c[3] * sin(lie), x + c[3] * cos(lie), y + c[3] * sin(lie), if (i % 3 == 0) 0.8 else 1.0) }
    }
}

private fun cardsS(b: Buf, t: Double) {
    val u = t % 1400
    if (u < 700) {
        val d = if (u > 450 && tk(u, 60.0) % 2 == 0) 1 else 0
        b.ink(Ink.WHITE) { for (cx in intArrayOf(6, 12, 18)) { b.put(cx, 18, 1.0); for (k in 1..2) for (y in 0..1) { b.put(cx - k + (if (y == 0) d else 0), 17 + k * 2 + y - 1 + 0, 0.9); b.put(cx + k, 17 + k * 2 + y - 1, 0.9) } } }
        b.ink(Ink.RED) { for (x in 7..17) b.put(x + d, 17, 0.6) }
    } else {
        val q = ease((u - 700) / 250)
        b.ink(Ink.WHITE) { for (k in 0..4) { val x = 4.0 + k * 4; b.soft(x, 19 + 3 * q, x + 3.5, 19 + 3 * q + (if (k % 2 == 0) 1 else -1) * (1.5 - q), 0.9) } }
        b.ink(Ink.RED) { b.soft(9.0, 17 + 4 * q, 13.0, 18 + 3 * q, 0.8) }
    }
}
