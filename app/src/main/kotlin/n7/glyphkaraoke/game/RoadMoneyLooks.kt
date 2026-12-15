package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** More looks of the road and money (15.12.2026: each was shown too often for its two or three looks). */
internal val ROAD_MONEY_LOOKS: List<Look> = listOf(
    Look(Pic.CAR, 3, "рук* держ* поворот* повор* hand* hold* turn* wheel", ::helmS, ::helm),
    Look(Pic.CAR, 4, "обгон* обго* впер* перв* ahead pass* lane* first", ::overtakeS, ::overtake),
    Look(Pic.CAR, 5, "ветер ветр* свобод* байк* мото* wind free* bike* ride*", ::bikeS, ::bike),
    Look(Pic.CAR, 6, "автобус* остановк* город* вечер* bus stop* city evening", ::busS, ::bus),
    Look(Pic.CAR, 7, "назад позади прошл* оглян* оставл* back behind past leav*", ::mirrorS, ::mirror),
    Look(Pic.CAR, 8, "дым* асфальт* колес* визг* smoke* burn* tire* spin*", ::tyreS, ::tyre),
    Look(Pic.CAR, 9, "финиш* гонк* побед* старт* race* racing win* finish*", ::flagS, ::flag),
    Look(Pic.MONEY, 3, "куп* магазин* цен* плат* buy* pay* price* shop*", ::tillS, ::till),
    Look(Pic.MONEY, 4, "банк* прят* спря* код* bank* lock* hide* code", ::safeS, ::safe),
    Look(Pic.MONEY, 5, "карт* снял* сним* зарплат* card* salary* paid give", ::cashS, ::cashMachine),
    Look(Pic.MONEY, 6, "блест* слит* богат* сия* gold* shin* rich", ::ingotS, ::ingot),
    Look(Pic.MONEY, 7, "карман* пуст* кошел* pocket* wallet* empty broke", ::walletS, ::wallet),
    Look(Pic.MONEY, 8, "мешк* мешок тяжел* бандит* bag* heavy rob* bandit*", ::sackS, ::sack),
    Look(Pic.MONEY, 9, "миллион* счет* счёт* сколько million* count* number*", ::millionS, ::million),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** A thing in front: a dark edge a cell wide round it, then its shaded body. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** The cells of [rows] whose letter is in [ch], at ([x0], [y0]). */
private fun part(rows: List<String>, ch: String, x0: Int, y0: Int) = mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') in ch }

// --- car: the steering wheel as the driver sees it, two hands on it, it turns ------------------------------------------------

private fun helm(b: Buf, t: Double) {
    val k = pop(t)
    val a = 0.75 * sin(t / 270)
    val rim = mask { x, y -> hypot(x - 12.0, y - 12.0) in 7.6 * k..10.4 * k }
    b.ink(Ink.SILVER) {
        b.shade(rim, 0.5)
        val spokes = Mask()
        for (s in doubleArrayOf(0.12, PI - 0.12, PI / 2)) spokes.seg(12 + 3.0 * cos(s + a), 12 + 3.0 * sin(s + a), 12 + 8 * k * cos(s + a), 12 + 8 * k * sin(s + a), 2.2)
        b.shade(spokes, 0.5)
    }
    b.front(Mask().circle(12.0, 12.0, 3.1 * k), Ink.RED, 0.75)
    for (s in doubleArrayOf(-PI + 0.45, -0.45)) b.front(Mask().circle(12 + 9.2 * k * cos(s + a), 12 + 9.2 * k * sin(s + a), 2.6), Ink.SKIN, 1.0)
}

private fun helmS(b: Buf, t: Double) { // the top of a wheel under the word, it turns, two hands on it
    val a = 0.5 * sin(t / 260)
    b.ink(Ink.SILVER) { Grid.each { x, y -> if (y >= 17 && abs(hypot(x - 12.0, y - 25.0) - 7.0) < 0.7) b.put(x, y, 0.55) } }
    b.ink(Ink.SKIN) { for (s in doubleArrayOf(-2.25, -0.9)) { val x = rnd(12 + 7 * cos(s + a)); val y = rnd(25 + 7 * sin(s + a)); for (d in 0..1) for (e in 0..1) if (y - e >= 17) b.put(x + d, y - e, 1.0) } }
}

// --- car: the road from above, ours overtakes ---------------------------------------------------------------------------------

private val TOP_CAR = listOf(".#####.", "#######", "#######", "#00000#", "##000##", "#######", "#######", "#######", "##000##", "#######", ".#####.")

private fun overtake(b: Buf, t: Double) {
    b.ink(Ink.SILVER) {
        for (y in 0 until Grid.N) { b.put(3, y, 0.6); b.put(21, y, 0.6); if (Math.floorMod(y - tk(t, 45.0), 6) < 3) b.put(12, y, 0.85) }
    }
    val q = ease((t - 150) / 1100)
    val slow = rnd(3 + 12 * q)
    val ours = rnd(16 - 14 * q)
    b.ink(Ink.SKY) { b.shade(part(TOP_CAR, "#", 5, slow), 0.42, part(TOP_CAR, "0", 5, slow)) }
    b.off(wide(mask { x, y -> x in 13..19 && y in ours - 1..ours + 10 }))
    b.ink(Ink.RED) { b.shade(part(TOP_CAR, "#", 13, ours), 0.85, part(TOP_CAR, "0", 13, ours)) }
    b.ink(Ink.YELLOW) { for (x in intArrayOf(14, 18)) b.put(x, ours - 1, 1.0) }
}

private fun overtakeS(b: Buf, t: Double) { // two little cars on the road under the word, the bright one gets ahead
    b.ink(Ink.SILVER) { for (x in 2..22) if (Math.floorMod(x + tk(t, 60.0), 4) < 2) b.put(x, 20, 0.5) }
    val q = 0.5 - 0.5 * cos(t / 800 * PI)
    b.ink(Ink.SKY) { b.sprite(listOf("######", "#0##0#"), rnd(11 - 3 * q), 22, 0.5) }
    b.ink(Ink.RED) { b.sprite(listOf(".####.", "#0##0#", ".####."), rnd(3 + 12 * q), 17, 1.0) }
}

// --- car: a motorcycle, its rider bent to the wind -----------------------------------------------------------------------------

private fun bike(b: Buf, t: Double) {
    val dx = rnd(-20 * (1 - ease(t / 240)))
    val dy = if (tk(t, 130.0) % 2 == 0) 0 else 1
    val x0 = dx.toDouble()
    val y0 = dy.toDouble()
    val spin = t / 70
    // fat tyres, each with a bright hub and a spark of a spoke
    for (cx in intArrayOf(5, 19)) {
        b.ink(Ink.SILVER) {
            b.shade(mask { x, y -> hypot(x - cx - x0, y - 17.5) in 2.2..4.8 }, 0.5)
            b.put(cx + dx, 17, 1.0); b.put(cx + dx, 18, 1.0)
            b.put(rnd(cx + dx + 1.6 * cos(spin)), rnd(17.5 + 1.6 * sin(spin)), 0.8)
        }
    }
    // one heavy body: the tail up behind, the tank, the fairing with its lamp over the front wheel, the engine between the wheels
    val body = Mask().poly(1.5 + x0, 8.5 + y0, 8.0 + x0, 11.0 + y0, 13.0 + x0, 9.5 + y0, 18.5 + x0, 7.5 + y0, 22.0 + x0, 11.5 + y0, 17.0 + x0, 13.0 + y0, 14.5 + x0, 19.5 + y0, 9.5 + x0, 19.5 + y0, 8.0 + x0, 13.5 + y0)
    b.front(body, Ink.RED, 0.62)
    b.ink(Ink.AMBER) { for (x in 20..21) b.set(x + dx, 10 + dy, 1.0); b.set(21 + dx, 11 + dy, 1.0) }
    // the rider lies on the tank: back, arm, helmet with a dark visor
    val rider = Mask().seg(7.0 + x0, 9.0 + y0, 12.5 + x0, 5.2 + y0, 3.4).seg(12.5 + x0, 6.5 + y0, 16.5 + x0, 8.5 + y0, 1.6)
    b.front(rider, Ink.SKY, 0.95)
    b.front(Mask().circle(16.0 + x0, 3.6 + y0, 2.9), Ink.WHITE, 0.95, Mask().rect(17 + dx, 3 + dy, 19 + dx, 4 + dy))
    b.ink(Ink.SKY) { b.shade(Mask().seg(8.5 + x0, 11.5 + y0, 12.0 + x0, 14.0 + y0, 1.8).seg(12.0 + x0, 14.0 + y0, 9.5 + x0, 17.0 + y0, 1.4), 1.0, over = true) }
    if (t > 240) b.ink(Ink.ICE) { for ((i, y) in intArrayOf(3, 6).withIndex()) { val u = ((t + i * 170) % 420) / 420; for (k in 0..3) b.put(rnd(8 - 8 * u) + k, y, 0.6 * (1 - u)) } }
}

private val BIKE_S = listOf("....oo.....", "..ooo......", ".#oo##.....", "..######...", "##.###.##..", "##.....##..")

private fun bikeS(b: Buf, t: Double) {
    val x = rnd(7 + 4.5 * sin(t / 330))
    val y = 17 + (if (tk(t, 120.0) % 2 == 0) 0 else 1)
    b.ink(Ink.RED) { for (i in part(BIKE_S, "#", x, y).m.withIndex()) if (i.value) b.put(i.index % Grid.N, i.index / Grid.N, 0.85) }
    b.ink(Ink.SKY) { for (i in part(BIKE_S, "o", x, y).m.withIndex()) if (i.value) b.put(i.index % Grid.N, i.index / Grid.N, 1.0) }
}

// --- car: an evening bus, its windows lit, goes by -------------------------------------------------------------------------------

private fun bus(b: Buf, t: Double) {
    val dx = rnd(-26 * (1 - ease(t / 320)))
    val dy = if (t > 320 && tk(t, 190.0) % 2 == 0) -1 else 0
    val body = mask { x, y -> val u = x - dx; val v = y - dy; u in 1..23 && v in 4..18 && !((u == 1 || u == 23) && (v == 4 || v == 18)) }
    val glass = Mask()
    for (k in 0..3) glass.rect(3 + k * 5 + dx, 7 + dy, 6 + k * 5 + dx, 11 + dy)
    glass.rect(22 + dx, 7 + dy, 23 + dx, 12 + dy)
    for (x in 1..21) glass[x + dx, 14 + dy] = true // a dark stripe along its side
    b.ink(Ink.RED) { b.shade(Mask().add(body).cut(glass), 0.42, glass) }
    for (k in 0..3) for (x in 3..6) for (y in 7..11) {
        // someone sits by two of the windows
        val sits = k % 2 == 1 && (y >= 10 || y in 8..9 && x in 4..5)
        b.ink(Ink.YELLOW) { if (!sits) b.put(x + k * 5 + dx, y + dy, 1.0) }
    }
    for (cx in intArrayOf(6, 18)) {
        val w = Mask().circle(cx + dx.toDouble(), 19.0, 3.0)
        b.front(w, Ink.SILVER, 0.7, Mask().circle(cx + dx.toDouble(), 19.0, 1.2))
    }
    b.ink(Ink.AMBER) { b.put(23 + dx, 16 + dy, 1.0) }
}

private val BUS_S = listOf("############", "#oo#oo#oo#o#", "############", "############", "..##....##..")

private fun busS(b: Buf, t: Double) {
    val x = rnd(6 + 3.5 * sin(t / 420))
    b.ink(Ink.RED) { for (i in part(BUS_S, "#", x, 18).m.withIndex()) if (i.value) b.put(i.index % Grid.N, i.index / Grid.N, 0.5) }
    b.ink(Ink.YELLOW) { for (i in part(BUS_S, "o", x, 18).m.withIndex()) if (i.value) b.put(i.index % Grid.N, i.index / Grid.N, 1.0) }
}

// --- car: the rear-view mirror, the road runs away in it --------------------------------------------------------------------------

private fun mirror(b: Buf, t: Double) {
    val dy = rnd(-9 * (1 - ease(t / 240)))
    fun box(x: Int, y: Int, r: Int): Boolean { // a rounded frame, r cells in from its edge
        val u = abs(x - 12.0) - (11.4 - r - 4)
        val v = abs(y - 10.0 - dy) - (7.6 - r - 4)
        return hypot(maxOf(u, 0.0), maxOf(v, 0.0)) <= 4 - r * 0.3
    }
    b.ink(Ink.SILVER) {
        for (y in 0..3) for (x in 11..13) b.put(x, y + dy, 0.5)
        b.shade(mask { x, y -> box(x, y, 0) && !box(x, y, 1) }, 0.6)
    }
    // in the glass: the low sun on the horizon, the road narrowing to it, its dashes running away
    val top = 8 + dy
    Grid.each { x, y ->
        if (!box(x, y, 2)) return@each
        if (y < top) { if (hypot(x - 12.0, y - top.toDouble()) <= 3.2) b.ink(Ink.ORANGE) { b.put(x, y, 1.0) } } else {
            val d = y - top + 0.6
            val half = d * 0.95
            if (abs(abs(x - 12) - half) < 0.75) b.ink(Ink.WHITE) { b.put(x, y, 0.95) }
            else if (x == 12 && d > 2 && Math.floorMod(tk(t, 90.0) + y, 4) < 2) b.ink(Ink.YELLOW) { b.put(x, y, 0.9) }
            else if (abs(x - 12) > half) b.ink(Ink.GREEN) { b.put(x, y, 0.22) }
        }
    }
    // a pendant swings under it
    val s = 2.6 * sin(t / 230)
    val px = 12 + s
    b.ink(Ink.SILVER) { b.soft(12.0, 19.0 + dy, px, 20.5 + dy, 0.5) }
    b.ink(Ink.RED) { b.disc(px, 22.2 + dy, 1.3, 1.0) }
}

private fun mirrorS(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (x in 6..18) { b.put(x, 1, 0.6); b.put(x, 7, 0.6) }; for (y in 2..6) { b.put(5, y, 0.6); b.put(19, y, 0.6) } }
    b.ink(Ink.WHITE) { for (y in 3..5) { b.put(12 - (y - 2) * 2 + 1, y, 0.9); b.put(12 + (y - 2) * 2 - 1, y, 0.9) } }
    b.ink(Ink.YELLOW) { for (y in 3..5) if (Math.floorMod(y + tk(t, 130.0), 3) != 0) b.put(12, y, 1.0) }
}

// --- car: a wheel close up, spinning on the spot in its own smoke -------------------------------------------------------------------

private fun tyre(b: Buf, t: Double) {
    val a = t * t / 90000 + t / 260
    val cx = 11.0 + (if (tk(t, 60.0) % 2 == 0) 0 else 1)
    Grid.each { x, y ->
        val r = hypot(x - cx, y - 11.0)
        val w = atan2(y - 11.0, x - cx) - a
        when {
            r in 7.6..10.8 -> { // the tyre, its tread in blocks
                val tread = r > 9.6 && Math.floorMod(floor((w + 20 * PI) / (PI / 9)).toInt(), 2) == 0
                if (!tread) b.ink(Ink.SILVER) { b.put(x, y, 0.42) }
            }
            r <= 6.4 -> {
                val u = abs(((w % (2 * PI / 5)) + 2 * PI / 5) % (2 * PI / 5) - PI / 5) * r
                if (r > 5.4 || r < 1.9 || u < 1.15) b.ink(Ink.WHITE) { b.put(x, y, 1.0) }
            }
        }
    }
    // the smoke rolls out behind, over everything: a few big clear puffs
    if (t > 320) for (i in 0..3) {
        val u = (t - 320) / 800 - i * 0.25
        if (u < 0) continue
        val p = u % 1.0
        val puff = Mask().circle(13 + 10 * p, 21.5 - 10 * p * p, 2.0 + 2.6 * p)
        b.off(wide(puff))
        b.ink(Ink.ICE) { b.shade(puff, 0.8 - 0.35 * p, over = true) }
    }
}

private fun tyreS(b: Buf, t: Double) {
    for (cx in intArrayOf(6, 18)) {
        b.ink(Ink.SILVER) { for (d in -1..1) { b.put(cx + d, 17, 0.6); b.put(cx + d, 23, 0.6); b.put(cx - 3, 20 + d, 0.6); b.put(cx + 3, 20 + d, 0.6) }; for (k in intArrayOf(-2, 2)) { b.put(cx + k, 18, 0.6); b.put(cx + k, 22, 0.6) } }
        b.ink(Ink.WHITE) { if (tk(t, 90.0) % 2 == 0) { for (d in -1..1) { b.put(cx + d, 20, 1.0); b.put(cx, 20 + d, 1.0) } } else { for (d in -1..1) { b.put(cx + d, 20 + d, 1.0); b.put(cx + d, 20 - d, 1.0) } } }
    }
    b.ink(Ink.ICE) { val k = tk(t, 160.0) % 3; for (x in 0..k) for (y in 0..1) b.put(12 - x, 22 - x + y, 0.7 - 0.2 * k) }
}

// --- car: the chequered flag waves ------------------------------------------------------------------------------------------------------

private fun flag(b: Buf, t: Double) {
    val open = ease(t / 260)
    Grid.each { x, y ->
        if (x < 4 || x > 4 + 19 * open) return@each
        val amp = 0.3 + 1.3 * (x - 4) / 20.0
        val w = amp * sin(x * 0.42 - t / 95)
        val v = y - 3 - w
        if (v < 0 || v >= 16) return@each
        val light = 0.8 + 0.2 * cos(x * 0.42 - t / 95)
        if (((x - 4) / 4 + floor(v / 4).toInt()) % 2 == 0) b.ink(Ink.WHITE) { b.put(x, y, light) }
    }
    b.ink(Ink.AMBER) { for (y in 2..22) b.put(2, y, 0.75) }
}

private fun flagS(b: Buf, t: Double) {
    for (x in 6..18) for (y in 0..7) {
        val v = y - 0.5 - (0.9 * sin(x * 0.5 - t / 100) + 0.5)
        if (v < 0 || v >= 6) continue
        if (((x - 6) / 2 + floor(v / 2).toInt()) % 2 == 0) b.ink(Ink.WHITE) { b.put(x, y, 0.95) }
    }
}

// --- money: a till rings, its drawer jumps out ------------------------------------------------------------------------------------------

private fun till(b: Buf, t: Double) {
    val rung = t > 480
    val jolt = if (t in 480.0..600.0) -1 else 0
    val out = rnd(3 * ease((t - 480) / 130))
    // the window on top with the price
    b.ink(Ink.SILVER) { b.shade(Mask().rect(6, 1 + jolt, 18, 6 + jolt).cut(Mask().rect(7, 2 + jolt, 17, 5 + jolt)), 0.5) }
    b.ink(Ink.LIME) {
        val n = if (rung) 3 else min(2, tk(t, 160.0))
        for (k in 0 until n) for (y in 3..4) for (x in 0..1) b.put(8 + k * 3 + x, y + jolt, 1.0)
        if (rung && tk(t, 180.0) % 2 == 0) for (y in 3..4) b.put(16, y + jolt, 1.0)
    }
    // the sloping front, its keys dark in it
    val front = mask { x, y -> val v = y - jolt; v in 8..14 && abs(x - 12) <= 6 + (v - 8) / 2 }
    val keys = Mask()
    for (r in 0..1) for (k in 0..3) keys.rect(7 + k * 3, 9 + r * 3 + jolt, 8 + k * 3, 10 + r * 3 + jolt)
    b.ink(Ink.SILVER) { b.shade(Mask().add(front).cut(keys), 0.55, keys) }
    if (!rung && t > 100) b.ink(Ink.WHITE) { val k = tk(t, 120.0) * 5 % 8; for (x in 0..1) for (y in 0..1) b.put(7 + k % 4 * 3 + x, 9 + k / 4 * 3 + y, 1.0) }
    // the drawer: shut it is a strip, out it shows the coins
    b.ink(Ink.AMBER) { b.shade(Mask().rect(2, 17 + out, 22, 20 + out).cut(Mask().rect(10, 18 + out, 14, 18 + out)), 0.8) }
    if (out > 1) b.ink(Ink.YELLOW) { for (x in 3..21) if (x % 4 != 2) b.put(x, 16 + out - 1, 1.0) }
    // the bell
    if (t in 480.0..1000.0) b.ink(Ink.YELLOW) {
        val u = (t - 480) / 520
        for (s in intArrayOf(-1, 1)) for (k in 0..2) b.put(12 + s * (8 + k), 3 - k + 1, (1 - u))
    }
}

private fun tillS(b: Buf, t: Double) {
    val out = t % 1000 > 450
    b.ink(Ink.SILVER) { for (x in 8..16) for (y in 17..19) if (!(y == 18 && x % 2 == 1)) b.put(x, y, 0.6) }
    b.ink(Ink.AMBER) { for (x in 6..18) b.put(x, if (out) 23 else 21, 0.95) }
    if (out) b.ink(Ink.YELLOW) { for (x in 7..17 step 2) b.put(x, 21, 1.0) }
}

// --- money: a safe: the dial turns, the door swings open on a pile of gold -------------------------------------------------------------

private fun safe(b: Buf, t: Double) {
    val open = t > 850
    val s = if (t < 70) 6 else if (t < 140) 8 else 9
    val frame = Mask().rect(12 - s, 12 - s, 12 + s, 12 + s)
    frame.cut(12 - s, 12 - s).cut(12 + s, 12 - s).cut(12 - s, 12 + s).cut(12 + s, 12 + s)
    if (!open) {
        val gap = mask { x, y -> maxOf(abs(x - 12), abs(y - 12)) == s - 2 }
        b.ink(Ink.SILVER) { b.shade(Mask().add(frame).cut(gap), 0.45, gap) }
        val a = if (t < 480) t / 190 else 480 / 190.0 - (t - 480) / 120
        // a black well in the door, the wheel of three bars in it
        b.off(Mask().circle(12.0, 12.0, 6.2))
        b.ink(Ink.WHITE) {
            for (k in 0..2) { val w = a + k * 2 * PI / 3; b.shade(Mask().seg(12.0, 12.0, 12 + 4.6 * cos(w), 12 + 4.6 * sin(w), 1.3), 0.85); b.dot(12 + 4.8 * cos(w), 12 + 4.8 * sin(w), 1.0) }
            b.shade(Mask().circle(12.0, 12.0, 1.7), 1.0, over = true)
        }
        return
    }
    val q = ease((t - 850) / 160)
    b.ink(Ink.SILVER) {
        b.shade(mask { x, y -> maxOf(abs(x - 14), abs(y - 12)) in 8..9 && x <= 23 }, 0.45)
        // the door stands edge on at the left
        val w = rnd(9 - 6 * q)
        b.shade(Mask().rect(4 - w + 3, 2, 4, 22), 0.75, over = true)
    }
    // bars piled in it, the glow of the gold
    if (q > 0.5) b.ink(Ink.YELLOW) {
        val shine = if (tk(t, 170.0) % 2 == 0) 1.0 else 0.8
        for ((x, y) in listOf(7 to 16, 14 to 16, 10 to 12, 10 to 8)) for (dx in 0..5) for (dy in 0..2) if (!(dy == 0 && (dx == 0 || dx == 5))) b.put(x + dx + (if (y == 8) 1 else 0), y + dy, if (dy == 0) shine else 0.75)
    }
}

private fun safeS(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (d in -1..1) { b.put(12 + d, 0, 0.6); b.put(12 + d, 6, 0.6); b.put(9, 3 + d, 0.6); b.put(15, 3 + d, 0.6) }; for (k in intArrayOf(-2, 2)) { b.put(12 + k, 1, 0.6); b.put(12 + k, 5, 0.6) } }
    val k = tk(t, 130.0) % 8
    b.ink(Ink.WHITE) { b.put(12, 3, 1.0); b.put(12 + intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)[k], 3 + intArrayOf(-1, -1, 0, 1, 1, 1, 0, -1)[k], 1.0) }
    b.ink(Ink.YELLOW) { for (i in 0..2) for (x in 0..1) for (y in 0..1) b.put(7 + i * 4 + x, 19 + y, if (tk(t, 350.0) % 4 > i) 1.0 else 0.25) }
}

// --- money: a cash machine pushes out note after note --------------------------------------------------------------------------------------

/** A note [w] by [h] at ([x0], [y0]): a rim, a dark line inside it, a round face in the middle. */
private fun note(x0: Int, y0: Int, w: Int, h: Int) = mask { x, y ->
    val u = x - x0
    val v = y - y0
    if (u !in 0 until w || v !in 0 until h) false
    else u == 0 || v == 0 || u == w - 1 || v == h - 1 || hypot(u - (w - 1) / 2.0, (v - (h - 1) / 2.0) * 1.1) <= h / 2.0 - 1.6
}

private fun cashMachine(b: Buf, t: Double) {
    // each note comes out, stands a moment and drops away; the next is behind it
    val u = maxOf(0.0, t - 80) % 560
    val n = if (u < 260) rnd(11 * ease(u / 260)) else if (u < 380) 11 else 11 + rnd(14 * ((u - 380) / 180).let { it * it })
    val paper = note(3, 9 - 11 + n, 19, 10)
    b.ink(Ink.GREEN) { Grid.each { x, y -> if (y >= 9 && paper[x, y]) b.put(x, y, 0.95) } }
    // the machine's face and the slot
    b.ink(Ink.SKY) { b.shade(mask { _, y -> y <= 5 }, 0.45) }
    b.ink(Ink.WHITE) { for (x in 1..23) b.set(x, 7, 1.0) }
    b.ink(Ink.LIME) { for (x in 17..18) for (y in 2..3) b.set(x, y, if (tk(t, 140.0) % 2 == 0) 1.0 else 0.1) }
    for (x in 6..13) b.set(x, 3, 0.0)
}

private fun cashS(b: Buf, t: Double) {
    val u = t % 800
    val n = if (u < 350) rnd(5 * u / 350) else 5
    b.ink(Ink.SKY) { for (x in 5..19) b.put(x, 1, 0.8) }
    b.ink(Ink.GREEN) { if (u < 700) for (x in 7..17) for (y in 2..1 + n) if (x == 7 || x == 17 || y == 1 + n || x in 11..13 && y in 3..4) b.put(x, y, 0.95) }
}

// --- money: a gold bar, its number stamped in it, a light runs over it -----------------------------------------------------------------------

private fun ingot(b: Buf, t: Double) {
    val dy = if (t < 180) rnd(-12 * (1 - t / 180)) else if (t < 240) 1 else 0
    val face = mask { x, y -> val v = y - dy; v in 10..19 && abs(x - 12) <= 8 + (v - 10) / 3.0 }
    val top = mask { x, y -> val v = y - dy; v in 5..8 && abs(x - 12) <= 5 + (v - 5) * 0.8 }
    val stamp = Mask()
    for (k in 0..2) stamp.add(part(listOf("###", "#.#", "###", "..#", "###"), "#", 7 + k * 4, 12 + dy))
    b.ink(Ink.AMBER) {
        Grid.each { x, y -> if (face[x, y] && !stamp[x, y]) b.put(x, y, if (!face[x - 1, y] || !face[x + 1, y] || !face[x, y + 1]) 0.4 else 0.6); if (top[x, y]) b.put(x, y, 0.95) }
    }
    if (t > 300) {
        val g = ((t - 300) % 800) / 17 - 3
        b.ink(Ink.WHITE) { Grid.each { x, y -> if ((face[x, y] && !stamp[x, y] || top[x, y]) && abs(x + y * 0.5 - g) < 1.5) b.put(x, y, 1.0) } }
        b.ink(Ink.YELLOW) { for ((i, p) in listOf(4 to 5, 20 to 4, 12 to 22).withIndex()) b.plus(p.first, p.second, maxOf(0.0, sin((t - 300) / 150 + i * 2.1))) }
    }
}

private fun ingotS(b: Buf, t: Double) {
    val n = tk(t % 1400, 250.0)
    b.ink(Ink.AMBER) {
        for ((k, p) in listOf(4 to 21, 13 to 21, 8 to 18).withIndex()) if (n >= k || t < 250 && k == 0) {
            for (x in 1..6) b.put(p.first + x, p.second - 1, 1.0)
            for (x in 0..7) b.put(p.first + x, p.second, 0.7)
        }
    }
}

// --- money: a wallet, notes look out of it one by one -------------------------------------------------------------------------------------

private fun wallet(b: Buf, t: Double) {
    // the notes behind, each higher than the one before
    for ((k, x) in intArrayOf(11, 8, 4).withIndex()) {
        val q = ease((t - 150 - k * 220) / 200)
        if (q <= 0) continue
        val y0 = rnd(12 - (11 - k * 3) * q)
        b.off(wide(Mask().rect(x, y0, x + 9, 14)))
        b.ink(Ink.GREEN) {
            for (y in y0..14) for (xx in x..x + 9) {
                val rim = y == y0 || xx == x || xx == x + 9
                b.put(xx, y, if (rim) 1.0 else if (y == y0 + 1 || xx == x + 1 || xx == x + 8) 0.0 else 0.4)
            }
        }
    }
    val jump = if (t < 140) 1 else 0
    val body = mask { x, y -> x in 2..22 && y in 12 + jump..21 && !((x == 2 || x == 22) && (y == 12 + jump || y == 21)) }
    val stitch = Mask()
    for (x in 4..20) if (x % 3 != 0) stitch[x, 20] = true
    b.front(body, Ink.BROWN, 0.5, stitch)
    // the strap with its button
    b.front(Mask().rect(16, 14, 22, 18).cut(16, 14).cut(16, 18), Ink.BROWN, 0.75)
    b.ink(Ink.YELLOW) { for (x in 18..19) for (y in 15..17) b.set(x, y, if (y == 16 || tk(t, 250.0) % 2 == 0) 1.0 else 0.8) }
}

private fun walletS(b: Buf, t: Double) {
    val u = t % 1100
    val up = if (u < 250) 0 else if (u < 400) 1 else if (u < 900) 2 else 1
    b.ink(Ink.GREEN) { for (x in 8..14) b.put(x, 19 - up, 1.0); for (y in 19 - up..19) { b.put(8, y, 1.0); b.put(14, y, 1.0) } }
    b.ink(Ink.BROWN) { for (x in 6..18) for (y in 20..23) if (y == 20 || y == 23 || x == 6 || x == 18 || x in 15..17) b.put(x, y, 0.6) }
    b.ink(Ink.YELLOW) { b.put(16, 21, 1.0) }
}

// --- money: a full money bag drops and bounces, coins jump out ---------------------------------------------------------------------------

private val DOLLAR = listOf("..#..", ".####", "#.#..", "#.#..", ".###.", "..#.#", "..#.#", "####.", "..#..")

private fun sack(b: Buf, t: Double) {
    val y = when {
        t < 260 -> -22 * (1 - (t / 260) * (t / 260))
        t < 560 -> -5.0 * sin((t - 260) / 300 * PI)
        t < 740 -> -1.6 * sin((t - 560) / 180 * PI)
        else -> 0.0
    }
    val flat = t in 250.0..330.0 || t in 560.0..620.0
    val dy = rnd(y)
    val rx = if (flat) 9.6 else 8.6
    val ry = if (flat) 6.8 else 7.6
    val by = 22.6 - ry + dy
    val neck = rnd(by - ry)
    val body = Mask().ellipse(12.0, by, rx, ry).rect(10, neck - 1, 14, neck + 2)
    val sign = part(DOLLAR, "#", 10, rnd(by) - 3)
    b.ink(Ink.AMBER) {
        b.shade(Mask().add(body).cut(sign), 0.62, sign)
        b.shade(Mask().poly(7.0, neck - 6.0, 17.0, neck - 6.0, 14.0, neck - 2.0, 10.0, neck - 2.0), 0.8) // the gathered top
    }
    b.ink(Ink.RED) { for (x in 9..15) b.set(x, neck - 1, 1.0) } // the string
    if (t in 260.0..760.0) b.ink(Ink.YELLOW) {
        val u = (t - 260) / 500
        for (s in intArrayOf(-1, 1)) for (k in 0..1) b.disc(12 + s * (9 + (3 - k) * u), 17 - (9 + k * 4) * sin(u * PI) + 4 * u, 0.9, 1 - 0.5 * u)
    }
}

private fun sackS(b: Buf, t: Double) {
    val up = t % 700 in 150.0..400.0
    b.ink(Ink.AMBER) { b.sprite(listOf(".#####.", "..###..", ".......", ".#####.", "#######", "#######"), 9, if (up) 17 else 18, 0.85) }
    b.ink(Ink.RED) { for (x in 11..13) b.put(x, if (up) 19 else 20, 1.0) }
    b.ink(Ink.YELLOW) { for (x in 0..1) if (up) { b.put(5 + x, 18, 1.0); b.put(18 + x, 18, 1.0) } else { b.put(6 + x, 22, 1.0); b.put(17 + x, 22, 1.0) } }
}

// --- money: the sum runs up to a million while the coins pile up under it ---------------------------------------------------------------

private val DIGITS = listOf(
    listOf("###", "#.#", "#.#", "#.#", "#.#", "#.#", "###"), listOf("..#", ".##", "..#", "..#", "..#", "..#", "..#"),
    listOf("###", "..#", "..#", "###", "#..", "#..", "###"), listOf("###", "..#", "..#", "###", "..#", "..#", "###"),
    listOf("#.#", "#.#", "#.#", "###", "..#", "..#", "..#"), listOf("###", "#..", "#..", "###", "..#", "..#", "###"),
    listOf("###", "#..", "#..", "###", "#.#", "#.#", "###"), listOf("###", "..#", "..#", "..#", "..#", "..#", "..#"),
    listOf("###", "#.#", "#.#", "###", "#.#", "#.#", "###"), listOf("###", "#.#", "#.#", "###", "..#", "..#", "###"),
)

private fun million(b: Buf, t: Double) {
    val done = t > 900
    val glow = if (!done || tk(t, 170.0) % 2 == 0) 1.0 else 0.75
    if (done) b.ink(Ink.LIME) {
        for (y in 9..15) b.put(0, y, glow)
        for (k in 0..5) b.sprite(DIGITS[0], 2 + k * 4, 9, glow)
    } else b.ink(Ink.GREEN) {
        val n = 2 + min(4, tk(t, 200.0))
        val x0 = 12 - (n * 4 - 1) / 2
        for (k in 0 until n) b.sprite(DIGITS[(hash(tk(t, 60.0) * 7 + k * 3) * 10).toInt().coerceIn(if (k == 0) 1 else 0, 9)], x0 + k * 4, 9, 1.0)
    }
    // coins in stacks, higher and higher, and the sign over them
    b.ink(Ink.AMBER) {
        for (k in 0..4) {
            val h = min(3, tk(t - 60 - k * 70, 230.0) + 1)
            for (r in 0 until h) for (x in 0..2) b.put(3 + k * 4 + x, 22 - r * 2 + 1, if (r == h - 1) 1.0 else 0.6)
        }
        for (x in 10..14) for (y in 0..6) if (listOf(".####", "#.#..", "#.#..", ".###.", "..#.#", "..#.#", "####.")[y][x - 10] == '#') b.put(x, y, 0.8)
    }
}

private fun millionS(b: Buf, t: Double) {
    val d = listOf("###.##", "#.#..#", "#.#..#", "#.#..#", "###.##")
    val n = 1 + tk(t % 1200, 300.0).coerceAtMost(2)
    b.ink(Ink.LIME) { for (k in 0 until n) b.sprite(d.map { it.take(3) }, 14 - (n * 4) / 2 + k * 4, 1, 1.0); b.sprite(List(5) { "#" }, 12 - (n * 4) / 2, 1, 1.0) }
    b.ink(Ink.AMBER) { for (k in 0..2) for (r in 0 until min(3, n)) for (x in 0..2) b.put(6 + k * 5 + x, 23 - r * 2, 0.85) }
}
