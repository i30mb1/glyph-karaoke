package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** More looks of ghosts, death, belief, sorry and mum (15.12.2026: what still came back on the owner's songs). */
internal val GHOST_MOM_LOOKS: List<Look> = listOf(
    Look(Pic.GHOST, 2, "дом* окн* стар* гроз* house home window* old storm", ::hauntedS, ::haunted),
    Look(Pic.GHOST, 3, "паук* паут* нит* сет* spider* web thread*", ::spiderS, ::spider),
    Look(Pic.GHOST, 4, "корабл* мор* плыв* волн* ship* sea sail* wave*", ::ghostShipS, ::ghostShip),
    Look(Pic.GHOST, 5, "свеч* огон* темн* candle* dark* light*", ::candlesS, ::candles),
    Look(Pic.SKULL, 3, "пират* флаг* мор* pirate* flag* sea", ::jollyS, ::jolly),
    Look(Pic.SKULL, 4, "гроб* встан* верн* проснус* coffin* wake* back rise", ::coffinS, ::coffin),
    Look(Pic.SKULL, 5, "ворон* птиц* черн* raven* crow* bird* black", ::ravenS, ::raven),
    Look(Pic.BELIEVE, 3, "бог* молюсь молитв* небес* god lord pray* heaven*", ::prayS, ::pray),
    Look(Pic.BELIEVE, 4, "чуд* сказк* волшеб* фокус* magic* miracle* trick*", ::hatS, ::hatRabbit),
    Look(Pic.BELIEVE, 5, "упа* шаг* край* держ* fall* step* edge hold*", ::ropeS, ::rope),
    Look(Pic.SORRY, 3, "винов* плох* дурак* глуп* guilty bad fool* stupid", ::guiltyS, ::guilty),
    Look(Pic.SORRY, 4, "умоляю прошу колен* beg* please knee*", ::bowS, ::bow),
    Look(Pic.SORRY, 5, "забуд* ошиб* стер* слов* forget* mistake* wrong word*", ::eraserS, ::eraser),
    Look(Pic.MOM, 2, "дет* иди* ид* вод* child* kid* follow* walk*", ::ducksS, ::ducks),
    Look(Pic.MOM, 3, "птиц* гнезд* лет* корм* bird* nest* fly feed*", ::nestS, ::nest),
    Look(Pic.MOM, 4, "рук* нес* прыг* береч* carry* jump* keep* safe", ::rooS, ::roo),
    Look(Pic.MOM, 5, "дом* тепл* вкус* кухн* home warm* sweet kitchen", ::pieS, ::pie),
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

/** A shape in its own axes (u along, v across), its middle at ([cx], [cy]), turned by [a]. */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

// --- ghost: a crooked house on a hill: its windows blink like eyes, lightning strikes behind it -------------------------------------

private fun haunted(b: Buf, t: Double) {
    val rise = rnd(9 * (1 - ease(t / 260)))
    if (t in 350.0..560.0 || t in 900.0..1150.0) b.ink(Ink.ICE) {
        for ((x0, y0, x1, y1) in listOf(listOf(16, 0, 13, 4), listOf(13, 4, 17, 4), listOf(17, 4, 14, 8))) { b.line(x0, y0, x1, y1, 1.0); b.line(x0 + 1, y0, x1 + 1, y1, 0.8) }
    }
    b.ink(Ink.INDIGO) { b.shade(Mask().ellipse(12.0, 28.0 + rise, 14.0, 7.6), 0.3) }
    val tower = Mask().rect(4, 8 + rise, 9, 20 + rise)
    val house = Mask().rect(11, 13 + rise, 20, 20 + rise)
    val holes = Mask().rect(14, 17 + rise, 16, 20 + rise)
    b.ink(Ink.VIOLET) {
        b.shade(tower, 0.42)
        b.shade(house.cut(holes), 0.42, holes)
        b.shade(Mask().poly(2.5, 7.4 + rise, 6.0, -0.6 + rise, 10.5, 7.4 + rise), 0.75)
        b.shade(Mask().poly(9.6, 12.4 + rise, 12.5, 9.6 + rise, 18.5, 9.6 + rise, 22.0, 12.4 + rise), 0.75)
    }
    // the windows are eyes: slanted, they shut for a moment
    val shut = t in 650.0..760.0 || t in 1300.0..1400.0
    val eyes = Mask().rect(6, 11 + rise, 7, 13 + rise).rect(12, 15 + rise, 13, 16 + rise).rect(17, 15 + rise, 18, 16 + rise)
    for (i in eyes.m.indices) if (eyes.m[i]) b.a[i] = 0f
    if (!shut) b.ink(Ink.YELLOW) { Grid.each { x, y -> if (eyes[x, y]) b.set(x, y, 1.0) } }
}

private fun hauntedS(b: Buf, t: Double) {
    b.ink(Ink.VIOLET) { b.sprite(listOf(".....#.....", "...#####...", ".#########.", "..#######..", "..#..#..#..", "..#######.."), 7, 18, 0.65) }
    if (t % 900 < 700) b.ink(Ink.YELLOW) { for (x in intArrayOf(10, 13)) for (d in 0..1) b.put(x + d, 22, 1.0) }
    if (t % 1300 in 500.0..760.0) b.ink(Ink.ICE) { b.line(14, 0, 11, 3, 1.0); b.line(11, 3, 14, 3, 1.0); b.line(14, 3, 11, 7, 1.0) }
}

// --- ghost: a spider comes down its thread, the web behind it trembles -----------------------------------------------------------------

private fun spider(b: Buf, t: Double) {
    val shake = if (t > 560) 0.5 * sin(t / 45) * max(0.0, 1 - (t - 560) / 500) else 0.0
    // the web: eight threads and the rounds between them
    b.ink(Ink.SILVER) {
        Grid.each { x, y ->
            val dx = x - 12.0 - shake
            val dy = y - 12.0
            val r = hypot(dx, dy)
            val u = ((atan2(dy, dx) / (PI / 4)) % 1 + 1) % 1
            val near = min(u, 1 - u) * PI / 4 * r
            // a round sags between two threads
            val sag = r * (1 + 0.22 * sin(u * PI))
            val round = listOf(5.0, 8.5, 12.0).any { abs(sag - it) < 0.45 }
            if (near < 0.5) b.put(x, y, 0.3) else if (round) b.put(x, y, 0.22)
        }
    }
    val y = -5 + 17.5 * ease(t / 520) + (if (t > 520) 0.8 * sin((t - 520) / 140) else 0.0)
    val legs = Mask()
    for (s in intArrayOf(-1, 1)) for (k in 0..3) {
        // each leg goes up and out, bends, and comes down
        val a = listOf(-0.95, -0.3, 0.35, 0.95)[k]
        val w = 0.25 * sin(t / 90 + k * 1.7 + s)
        val kx = 12 + s * 6.0 * cos(a)
        val ky = y + 6.0 * sin(a) - 1.8 + w
        legs.seg(12 + s * 2.0, y - 0.5 + k * 0.6, kx, ky, 0.55)
        legs.seg(kx, ky, kx + s * 2.4, ky + (if (k < 2) 2.6 else 3.4), 0.55)
    }
    val body = Mask().circle(12.0, y + 2.4, 3.4).circle(12.0, y - 2.0, 2.0)
    val all = Mask().add(legs).add(body)
    for (i in wide(all).m.let { m -> m.indices.filter { m[it] } }) b.a[i] = 0f
    b.ink(Ink.WHITE) { for (yy in 0 until rnd(y - 3)) b.put(12, yy, 0.8) }
    b.ink(Ink.VIOLET) { Grid.each { x, yy -> if (legs[x, yy]) b.put(x, yy, 0.75) }; b.shade(body, 0.9, over = true) }
    b.ink(Ink.RED) { b.set(11, rnd(y - 2), 0.0); b.set(13, rnd(y - 2), 0.0) }
}

private fun spiderS(b: Buf, t: Double) {
    val y = 3 + rnd(1.6 * sin(t / 260))
    b.ink(Ink.SILVER) { for (yy in 0 until y) b.put(12, yy, 0.6) }
    b.ink(Ink.VIOLET) {
        b.sprite(if (tk(t, 150.0) % 2 == 0) listOf("#.#.#.#", ".#####.", "#.###.#") else listOf(".#.#.#.", "#######", ".#####.", "#..#..#").take(3), 9, y, 1.0)
    }
    // corners of a web under the word
    b.ink(Ink.SILVER) { for (s in intArrayOf(0, 1)) for (k in 0..2) { val r = 2 + k * 2; for (j in 0..r) { val x = if (s == 0) 5 + j else 19 - j; b.put(x, 18 + r - j, 0.35 + 0.1 * sin(t / 200 + k)) } } }
}

// --- ghost: a ship with torn sails glides out of the mist -------------------------------------------------------------------------------

private fun ghostShip(b: Buf, t: Double) {
    val dx = 20.0 * (1 - ease(t / 380)) - t / 900
    val dy = 0.8 * sin(t / 230)
    val tilt = 0.05 * sin(t / 230 + 1)
    fun shape(vararg p: Double) = Mask().poly(*DoubleArray(p.size) { i ->
        val px = p[i / 2 * 2] - 12
        val py = p[i / 2 * 2 + 1] - 20
        if (i % 2 == 0) 12 + px * cos(tilt) - py * sin(tilt) + dx else 20 + px * sin(tilt) + py * cos(tilt) + dy
    })
    val glow = 0.1 * sin(t / 120)
    b.ink(Ink.MINT) {
        // the hull: high at both ends, portholes in it
        val hull = shape(1.0, 14.5, 5.0, 15.5, 6.0, 16.6, 17.5, 16.6, 19.0, 13.5, 24.0, 13.5, 20.5, 21.6, 5.0, 21.6)
        val ports = Mask()
        for (x in intArrayOf(8, 12, 16)) ports[rnd(x + dx), rnd(18.7 + dy)] = true
        b.shade(hull.cut(ports), 0.5 + glow, ports)
        // the sails, blown to the left, holes and rags in them
        val fore = shape(3.0, 4.5, 10.0, 3.5, 11.0, 13.5, 8.6, 11.8, 7.0, 13.8, 5.2, 11.6, 2.0, 13.0)
        val main = shape(12.5, 0.5, 20.0, 1.5, 21.6, 10.8, 19.5, 9.4, 18.0, 12.0, 16.0, 10.0, 12.6, 13.0)
        val rags = Mask().seg(3.0 + dx, 9.5 + dy, 5.6 + dx, 7.0 + dy, 0.6).seg(8.4 + dx, 13.0 + dy, 8.0 + dx, 9.6 + dy, 0.6).seg(21.0 + dx, 5.0 + dy, 17.4 + dx, 6.2 + dy, 0.6).seg(14.6 + dx, 13.0 + dy, 15.2 + dx, 8.2 + dy, 0.6)
        for ((x, y0) in listOf(7 to 2, 16 to 0)) for (y in y0..15) b.put(rnd(x + dx), rnd(y + dy), 0.6)
        b.shade(fore.cut(rags), 0.85 + glow, rags)
        b.shade(main.cut(rags), 0.85 + glow, rags)
    }
    b.ink(Ink.CYAN) { for (x in 0 until Grid.N) { val y = 22 + rnd(0.7 * sin(x * 0.8 + t / 170)); b.put(x, y, 0.45); if (y < 23) b.put(x, y + 1, 0.25) } }
}

private fun ghostShipS(b: Buf, t: Double) {
    val x = 7 + rnd(1.6 * sin(t / 600))
    b.ink(Ink.MINT) { b.sprite(listOf("....##...", "...#.##..", "..#####..", "....#....", "#########", ".#######."), x, 17, 0.8 + 0.2 * sin(t / 140)) }
    b.ink(Ink.CYAN) { for (xx in 5..19) b.put(xx, 23, if ((xx + tk(t, 180.0)) % 4 < 2) 0.7 else 0.2) }
}

// --- ghost: a candelabrum floats by itself, its flames flare one after another ------------------------------------------------------------

private fun candles(b: Buf, t: Double) {
    val dy = rnd(1.2 * sin(t / 240)) + rnd(14 * (1 - ease(t / 280)))
    val sway = 0.9 * sin(t / 330)
    b.ink(Ink.AMBER) {
        // the stand: cups, two bent arms, a stem, a foot
        for (c in intArrayOf(4, 12, 20)) for (x in c - 2..c + 2) b.put(x, 12 + dy, 0.9)
        val arms = mask { x, y -> val yy = y - dy; yy in 13..18 && abs(hypot((x - 12.0) / 1.45, yy - 13.0) - 5.2) < 0.62 }
        Grid.each { x, y -> if (arms[x, y]) b.put(x, y, 0.65) }
        for (y in 13..20) { b.put(12, y + dy, 0.85); b.put(11, y + dy, 0.5) }
        for (x in 9..15) b.put(x, 21 + dy, 0.8)
        for (x in 7..17) b.put(x, 22 + dy, 0.6)
    }
    b.ink(Ink.CREAM) { for ((c, top) in listOf(4 to 8, 12 to 6, 20 to 8)) b.shade(Mask().rect(c - 1, top + dy, c + 1, 10 + dy), 0.5) }
    for ((k, c) in listOf(4 to 8, 12 to 6, 20 to 8).withIndex()) {
        val at = 220.0 + k * 110
        if (t < at) continue
        // a flame, at times it shoots up
        val flare = if (tk(t, 300.0) % 3 == k) 1.4 else 1.0
        val h = 2.6 * flare * ease((t - at) / 150)
        val y0 = c.second + dy - 1.2
        val f = mask { x, y -> val v = (y0 - y) / (h * 1.6); v in -0.3..1.0 && abs(x - c.first - sway * v) <= 1.5 * (1 - v) + 0.2 }
        b.ink(if (flare > 1) Ink.CYAN else Ink.YELLOW) { Grid.each { x, y -> if (f[x, y]) b.put(x, y, 1.0) } }
    }
}

private fun candlesS(b: Buf, t: Double) {
    for ((k, c) in intArrayOf(7, 12, 17).withIndex()) {
        val flare = tk(t, 220.0) % 3 == k
        b.ink(Ink.CREAM) { for (y in 5..7) for (x in c..c + 1) b.put(x, y, 0.5) }
        b.ink(if (flare) Ink.CYAN else Ink.YELLOW) { for (y in (if (flare) 1 else 2)..3) { b.put(c, y, 1.0); if (y > 1) b.put(c + 1, y, 0.8) } }
    }
    b.ink(Ink.AMBER) { for (x in 6..19) b.put(x, 18, 0.7); for (x in 11..14) { b.put(x, 19, 0.6); b.put(x, 21, 0.7) }; b.put(12, 20, 0.8); b.put(13, 20, 0.8) }
}

// --- death: the pirates' flag, a skull over two bones, waves across the whole disc -------------------------------------------------------

private val JOLLY = listOf(
    "....#####....", "...#######...", "...#..#..#...", "...#..#..#...", "...###.###...", "....#####....", "....#.#.#....",
    ".............", "##.........##", ".###.....###.", "...###.###...", ".....###.....", "...###.###...", ".###.....###.", "##.........##",
)

private fun jolly(b: Buf, t: Double) {
    val come = ease(t / 300)
    val drop = rnd(22 * (1 - come))
    fun lift(x: Int) = rnd(1.4 * sin(x * 0.3 - t / 120))
    b.ink(Ink.BROWN) { for (y in 0 until Grid.N) b.put(1, y, 0.9) }
    b.ink(Ink.SILVER) {
        // the black cloth shows by its hem and the folds that run over it
        for (x in 3 until Grid.N) {
            val d = lift(x) + drop
            for (y in 2..20) {
                val hem = y == 2 || y == 20 || x == 24
                b.put(x, y + d, if (hem) 0.55 else 0.16 + 0.1 * max(0.0, cos(x * 0.3 - t / 120)))
            }
        }
    }
    b.ink(Ink.WHITE) {
        for ((r, row) in JOLLY.withIndex()) for ((k, ch) in row.withIndex()) if (ch == '#') b.set(7 + k, 4 + r + lift(7 + k) + drop, 1.0) else if (r in 1..6 && k in 3..9) b.set(7 + k, 4 + r + lift(7 + k) + drop, 0.0)
    }
}

private fun jollyS(b: Buf, t: Double) {
    for (x in 6..19) {
        val d = rnd(0.7 * sin(x * 0.7 - t / 130))
        b.ink(Ink.SILVER) { b.put(x, 1 + d, 0.5); b.put(x, 7 + d.coerceAtMost(0), 0.5) }
        for ((r, row) in listOf(".###.", "#.#.#", "#####", ".#.#.").withIndex()) if (row.getOrNull(x - 10) == '#') b.ink(Ink.WHITE) { b.put(x, 2 + r + d.coerceAtLeast(0), 1.0) }
    }
    b.ink(Ink.BROWN) { for (y in 0..7) b.put(5, y, 0.8) }
    b.ink(Ink.WHITE) { b.line(8, 18, 16, 22, 0.9); b.line(8, 22, 16, 18, 0.9) }
}

// --- death: the lid of a coffin slides aside, two eyes look out of the dark ------------------------------------------------------------------

private fun coffinMask(dx: Double, grow: Double) =
    Mask().poly(8.0 - grow + dx, 1.0 - grow, 16.0 + grow + dx, 1.0 - grow, 20.0 + grow + dx, 8.0, 16.5 + grow + dx, 23.0 + grow, 7.5 - grow + dx, 23.0 + grow, 4.0 - grow + dx, 8.0)

private fun coffin(b: Buf, t: Double) {
    val knock = if (t in 250.0..480.0 && tk(t, 55.0) % 2 == 0) 1 else 0
    val q = ease((t - 500) / 280)
    val box = coffinMask(-3.0 * q, 0.3)
    val inner = coffinMask(-3.0 * q, -1.6)
    b.ink(Ink.BROWN) { b.shade(Mask().add(box).cut(inner), 0.75, inner) }
    if (q > 0.35) {
        // the eyes: look at us, then aside, then blink
        val x = 8 + (if (t in 1000.0..1250.0) -1 else 0)
        val shut = t in 1300.0..1380.0
        b.ink(Ink.YELLOW) { for (e in intArrayOf(-2, 2)) for (xx in 0..1) for (y in 8..10) if (!shut || y == 9) b.set(x + e + xx, y, 1.0) }
    }
    val lid = coffinMask(knock + 9.5 * q, 0.3)
    val cross = Mask().rect(11, 5, 13, 16).rect(8, 8, 16, 9).shift(knock + rnd(9.5 * q), 0)
    val hole = mask { x, y -> cross[x, y] && lid[x, y] }
    b.front(lid, Ink.BROWN, 0.55, hole)
}

private fun coffinS(b: Buf, t: Double) {
    val open = t % 1500 in 350.0..1200.0
    val up = if (open) 2 else 0
    b.ink(Ink.BROWN) {
        for (x in 5..19) { b.put(x, 23, 0.7); b.put(x, 19 - up, 0.9) }
        for (y in 20..22) { b.put(5, y, 0.7); b.put(19, y, 0.7) }
        if (!open) for (x in 6..18) for (y in 20..22) b.put(x, y, 0.3)
    }
    if (open && t % 1500 !in 750.0..830.0) b.ink(Ink.YELLOW) { for (x in intArrayOf(9, 14)) for (d in 0..1) { b.put(x + d, 20, 1.0); b.put(x + d, 21, 1.0) } }
}

// --- death: a raven on a bare branch turns its head and caws ---------------------------------------------------------------------------------

private fun raven(b: Buf, t: Double) {
    val dy = rnd(-12 * (1 - ease(t / 260)))
    b.ink(Ink.BROWN) {
        for (x in 0 until Grid.N) { b.put(x, 21 - (if (x > 16) 1 else 0), 0.7); if (x < 8) b.put(x, 22, 0.5) }
        b.line(4, 20, 1, 16, 0.6); b.line(20, 20, 24, 16, 0.6)
    }
    val right = t in 620.0..1050.0
    val caw = t in 750.0..980.0 || t in 1200.0..1450.0
    val s = if (right) 1 else -1
    b.ink(Ink.INDIGO) {
        val body = turned(13.5, 12.8 + dy, 0.72) { u, v -> (u / 7.2) * (u / 7.2) + (v / 4.2) * (v / 4.2) <= 1 }
        body.add(Mask().poly(16.0, 15.0 + dy, 24.0, 19.0 + dy, 21.0, 20.6 + dy, 14.0, 18.0 + dy))
        // the wing: a dark line along the back
        val wing = turned(14.0, 13.6 + dy, 0.72) { u, v -> u in -3.5..6.5 && abs(v - 0.2 - 0.03 * u * u) < 0.55 }
        b.shade(body.cut(wing), 0.5, wing)
        for (x in intArrayOf(11, 14)) for (y in 17..20) b.put(x, y + dy, 0.7)
    }
    val hx = if (right) 10.5 else 9.0
    val head = Mask().circle(hx, 5.8 + dy, 3.5)
    val eye = Mask().cells(rnd(hx) + s, 5 + dy)
    b.front(head, Ink.INDIGO, 0.62, eye)
    // the beak, long and heavy; cawing it opens
    b.ink(Ink.AMBER) {
        val x0 = hx + s * 3.4
        val o = if (caw) 1.7 else 0.0
        Grid.each { x, y ->
            val u = (x - x0) * s
            if (u < 0 || u > 5.4) return@each
            val mid = 6.4 + dy
            val w = 1.9 * (1 - u / 6.0)
            if (y <= mid && y >= mid - w - o * u / 5.4 && y <= mid - o * u / 5.4 + 0.3 || y > mid && y <= mid + w + o * u / 5.4 && y >= mid + o * u / 5.4) b.put(x, y, 1.0)
        }
    }
}

private fun ravenS(b: Buf, t: Double) {
    val right = tk(t, 600.0) % 2 == 1
    val caw = t % 600 in 250.0..450.0
    val rows = listOf(".##....", "####...", ".#####.", "..#####", "...#.##")
    b.ink(Ink.INDIGO) { b.sprite(if (right) rows.map { it.reversed() } else rows, 9, 2, 0.75) }
    b.ink(Ink.AMBER) { val x = if (right) 16 else 8; val s = if (right) 1 else -1; b.put(x, 3, 1.0); b.put(x + s, 3 - (if (caw) 1 else 0), 1.0); if (caw) b.put(x + s, 4, 1.0) }
    b.ink(Ink.BROWN) { for (x in 5..19) b.put(x, 7, 0.6) }
}

// --- belief: hands pressed together, light opens over them ---------------------------------------------------------------------------------------

private val PALMS = listOf(
    "..........3.3..........", ".........33.33.........", ".........33.33.........", "........333.333........", "........333.333........", "........333.333........", ".......3333.3333.......",
    ".......3333.3333.......", ".......3333.3333.......", "......33333.33333......", "......33333.33333......", "......33333.33333......", ".....33333...33333.....",
    "..2.33333.....33333.2..", ".222.333.......333.222.", "22222.3.........3.22222", ".22222...........22222.", "..2222...........2222..", "....22...........22....",
)

private fun pray(b: Buf, t: Double) {
    val come = rnd(8 * (1 - ease(t / 260)))
    val lit = ease((t - 300) / 350)
    // the light: rays from behind the finger tips, they breathe
    if (lit > 0) b.ink(Ink.YELLOW) {
        for (k in -3..3) {
            val a = -PI / 2 + k * 0.5
            val len = lit * (if ((k + tk(t, 260.0)) % 2 == 0) 5.0 else 3.4)
            if (k != 0) b.soft(12 + 6.6 * cos(a), 9.5 + 6.6 * sin(a), 12 + (6.6 + len) * cos(a), 9.5 + (6.6 + len) * sin(a), 1.0, 0.6) else b.soft(12.0, 2.6, 12.0, 2.6 - len * 0.6, 1.0, 0.8)
        }
    }
    for ((r, row) in PALMS.withIndex()) for ((k, ch) in row.withIndex()) {
        if (ch == '.') continue
        val rgb = if (ch == '2') Ink.SKY else Ink.SKIN
        b.ink(rgb) { b.set(1 + k, 5 + r + come, if (ch == '3') 0.95 - r * 0.02 else 0.4) }
    }
}

private fun prayS(b: Buf, t: Double) {
    b.ink(Ink.SKIN) { b.sprite(listOf("..##.##..", "..##.##..", ".###.###.", ".###.###.", "##.....##"), 8, 18, 0.9) }
    b.ink(Ink.YELLOW) { for (k in -2..2) { val on = (k + 4 + tk(t, 240.0)) % 2 == 0; val x = 12 + k * 4; val y = 6 - (2 - abs(k)) * 2; b.put(x, y, if (on) 1.0 else 0.5); b.put(x + k.coerceIn(-1, 1), y - 1, if (on) 0.9 else 0.3) } }
}

// --- belief: a rabbit comes up out of a top hat ---------------------------------------------------------------------------------------------------

private fun hatRabbit(b: Buf, t: Double) {
    val q = if (t < 250) 0.0 else ease((t - 250) / 260)
    val peek = if (t > 900 && t < 1080) 2 else 0
    val y = 23 - rnd(13 * q) + peek
    if (q > 0) {
        val tw = if (tk(t, 170.0) % 4 == 0) 0.8 else 0.0
        val r = Mask().circle(12.0, y + 0.0, 4.6).ellipse(9.4 - tw, y - 6.0, 1.5, 4.6).ellipse(14.6, y - 6.0, 1.5, 4.6)
        val holes = Mask().rect(10, y - 1, 10, y).rect(14, y - 1, 14, y).cells(12, y + 2, 11, y + 2, 13, y + 2)
        val inEar = Mask().rect(rnd(9.4 - tw), y - 8, rnd(9.4 - tw), y - 5).rect(15, y - 8, 15, y - 5)
        b.ink(Ink.WHITE) { b.shade(r.cut(holes), 0.85, holes) }
        b.ink(Ink.PINK) { Grid.each { x, yy -> if (inEar[x, yy]) b.set(x, yy, 0.35) } }
    }
    // the hat stands on its crown: the brim is in front of the rabbit
    for (yy in 14 until Grid.N) for (x in 0 until Grid.N) b.set(x, yy, 0.0)
    b.ink(Ink.SILVER) { for (x in 3..21) { b.put(x, 15, 1.0); if (x in 4..20) b.put(x, 16, 0.7) } }
    b.ink(Ink.VIOLET) { b.shade(Mask().poly(6.0, 18.0, 18.0, 18.0, 19.0, 24.9, 5.0, 24.9), 0.4) }
    b.ink(Ink.RED) { for (x in 6..18) { b.set(x, 18, 0.75); b.set(x, 19, 0.75) } }
    if (q >= 1) b.ink(Ink.YELLOW) { val k = tk(t, 200.0) % 3; b.plus(intArrayOf(3, 21, 4)[k], intArrayOf(5, 8, 11)[k], 1.0) }
}

private fun hatS(b: Buf, t: Double) {
    // the word is the rabbit's face: its ears over it, the hat under it
    val tw = if (tk(t, 260.0) % 3 == 0) 1 else 0
    b.ink(Ink.WHITE) { for (y in 1..7) { for (x in 8..9) b.put(x - (if (y < 4) tw else 0), y, 0.9); for (x in 15..16) b.put(x + (if (y < 3 && tw == 0) 1 else 0), y, 0.9) } }
    b.ink(Ink.SILVER) { for (x in 4..20) b.put(x, 18, 1.0) }
    b.ink(Ink.RED) { for (x in 7..17) b.put(x, 20, 0.7) }
    b.ink(Ink.VIOLET) { for (y in 21..23) for (x in 7..17) b.put(x, y, 0.4) }
}

// --- belief: a tightrope walker, black against the spotlight -----------------------------------------------------------------------------------------

private fun rope(b: Buf, t: Double) {
    val on = min(ease(t / 160), up(1700 - t, 0.0, 150.0).coerceAtLeast(0.0)).let { if (t > 1550) it else ease(t / 160) }
    b.ink(Ink.YELLOW) { Grid.each { x, y -> b.put(x, y, on * (0.75 - 0.018 * hypot(x - 12.0, y - 9.0) )) } }
    val dark = Mask()
    val step = t / 260
    val x = 12 + 1.5 * sin(step * 0.8)
    val tilt = 0.24 * sin(t / 210) * (if (t in 600.0..1100.0) 1.6 else 0.8)
    // the rope sags under the foot
    for (xx in 0 until Grid.N) { val y = rnd(20.6 - abs(xx - x) * 0.14); dark[xx, y] = true; dark[xx, y + 1] = true }
    fun turn(u: Double, v: Double) = Pair(x + u * cos(tilt * 0.45) - v * sin(tilt * 0.45), 20 + u * sin(tilt * 0.45) + v * cos(tilt * 0.45))
    fun seg(u0: Double, v0: Double, u1: Double, v1: Double, w: Double) { val a = turn(u0, v0); val c = turn(u1, v1); dark.seg(a.first, a.second, c.first, c.second, w) }
    val k = 2.2 * sin(step * PI)
    seg(0.0, -8.0, k, -0.6, 0.95)
    seg(0.0, -8.0, -k, -0.6, 0.95)
    seg(0.0, -13.0, 0.0, -8.0, 1.5)
    val head = turn(0.0, -15.9)
    dark.circle(head.first, head.second, 2.4)
    // the pole, held across
    val c = turn(0.0, -10.6)
    dark.seg(c.first - 11 * cos(tilt), c.second - 11 * sin(tilt), c.first, c.second, 1.5)
    dark.seg(c.first, c.second, c.first + 11 * cos(tilt), c.second + 11 * sin(tilt), 1.5)
    Grid.each { xx, y -> if (dark[xx, y]) b.set(xx, y, 0.0) }
}

private fun ropeS(b: Buf, t: Double) {
    val q = (t % 2400) / 2400
    val x = 5 + rnd(14 * q)
    b.ink(Ink.YELLOW) { for (xx in 4..20) b.put(xx, 7, 0.5) }
    val d = if (tk(t, 200.0) % 2 == 0) 1 else 0
    b.ink(Ink.WHITE) { b.put(x, 1, 1.0); b.put(x, 2, 0.8); b.put(x, 4, 1.0); b.put(x, 5, 1.0); b.put(x - d, 6, 1.0); b.put(x + d, 6, 1.0); for (k in -4..4) b.put(x + k, 3 + (if (k * (2 * d - 1) > 2) 1 else 0), 0.7) }
}

// --- sorry: a dog with guilty eyes, the chewed slipper still in its teeth ---------------------------------------------------------------------------

private fun guilty(b: Buf, t: Double) {
    val dy = rnd(6 * (1 - ease(t / 240))) + (if (t in 900.0..1300.0) 1 else 0)
    val look = if (t in 520.0..860.0) -1 else if (t in 860.0..1200.0) 1 else 0
    val head = Mask().ellipse(12.0, 9.5 + dy, 7.0, 7.6)
    val holes = Mask()
    for (x in intArrayOf(8, 15)) holes.rect(x - 1, 6 + dy, x + 2, 9 + dy)
    holes.rect(11, 12 + dy, 13, 13 + dy)
    b.ink(Ink.BROWN) {
        b.shade(head.cut(holes), 0.42, holes)
    }
    // the ears hang down
    b.front(Mask().poly(5.5, 3.0 + dy, 1.0, 7.0 + dy, 0.5, 14.0 + dy, 3.5, 15.5 + dy, 5.5, 9.0 + dy), Ink.BROWN, 0.75)
    b.front(Mask().poly(18.5, 3.0 + dy, 23.0, 7.0 + dy, 23.5, 14.0 + dy, 20.5, 15.5 + dy, 18.5, 9.0 + dy), Ink.BROWN, 0.75)
    // big wet eyes rolled up, the brows raised in the middle
    val blink = t in 400.0..470.0
    b.ink(Ink.WHITE) {
        for (x in intArrayOf(8, 15)) {
            if (blink) { for (k in -1..2) b.set(x + k, 8 + dy, 0.9); continue }
            for (k in -1..2) for (y in 6..9) b.set(x + k, y + dy, 1.0)
            for (k in 0..1) for (y in 6..7) b.set(x + k + look, y + dy, 0.0)
        }
    }
    b.ink(Ink.CREAM) { for ((x, y) in listOf(6 to 4, 7 to 4, 8 to 3, 9 to 3, 15 to 3, 16 to 3, 17 to 4, 18 to 4)) b.set(x, y + dy, 1.0) }
    // the slipper across the mouth, its heel bitten off
    val rows = listOf("...#####..........", ".##########.......", "############......", "############......", "..................", "##############....", "#############.....")
    for (y in 15..22) for (x in 2..21) b.set(x, y + dy, 0.0)
    b.ink(Ink.SKY) { for ((r, row) in rows.withIndex()) for ((k, ch) in row.withIndex()) if (ch == '#') b.set(4 + k, 15 + r + dy, if (r > 4) 1.0 else 0.7) }
}

private fun guiltyS(b: Buf, t: Double) {
    val look = intArrayOf(0, -1, 0, 1)[tk(t, 350.0) % 4]
    b.ink(Ink.BROWN) { for (s in intArrayOf(-1, 1)) for (y in 2..7) { b.put(12 + s * 8, y, 0.8); if (y < 7) b.put(12 + s * 7, y, 0.8) }; for (x in 6..18) b.put(x, 1, 0.5) }
    b.ink(Ink.WHITE) { for (c in intArrayOf(9, 14)) for (x in -1..1) for (y in 4..6) if (!(x == look && y == 4)) b.put(c + x + (if (c == 14) 1 else 0), y, 0.95) }
    b.ink(Ink.SKY) { for (x in 7..17) { b.put(x, 20, if (x < 12) 0.9 else 0.6); b.put(x, 22, 0.8) }; for (x in 7..12) b.put(x, 21, 0.9); b.put(17, 21, 0.7); b.put(7, 20, 0.0) }
}

// --- sorry: someone on their knees bows down to the floor; then they are forgiven: a heart lights up -------------------------------------------------

private val KNEEL = listOf(
    ".......hhhh.......", "......hhhhhh......", "......hhhhhh......", "......hhhhhh......", ".......hhhh.......", "..........3333....", "........333333....", ".......33333333...",
    ".......s3333333...", "......ss3333333...", "......ss.333333...", "......ss..33333...", ".......ss.33333...", "..................", "....333333333333..", "....333333333333..", "..................", "........222222222.",
)
private val STOOP = listOf(
    "..hhhh............", ".hhhhhh..333......", ".hhhhhh.33333.....", ".hhhhhh.3333333...", "..hhhh.333333333..", ".......s33333333..", "......ss..333333..", ".....ss....33333..",
    "....ss............", "...ss.33333333333.", "......33333333333.", "..................", "........222222222.",
)
private fun bow(b: Buf, t: Double) {
    b.ink(Ink.INDIGO) { for (x in 0 until Grid.N) b.put(x, 23, 0.35) }
    val down = t >= 420 && t < 1030
    if (down) {
        // down to the floor: the folded legs, the round back over them, the arms stretched out, the head between them
        val press = if (t > 560 && tk(t, 150.0) % 2 == 0) 1 else 0
        b.ink(Ink.SKY) { b.shade(Mask().rect(12, 20, 22, 21), 0.4) }
        b.front(mask { x, y -> y <= 19 && hypot((x - 16.0) / 1.25, (y - 17.5) * 1.15) <= 5.6 }.add(Mask().poly(8.0, 16.0, 14.0, 12.0, 14.0, 19.5, 8.0, 19.5)), Ink.SKY, 0.6)
        b.ink(Ink.SKIN) { for (x in 0..8) b.put(x, 22, 0.85) }
        b.front(Mask().circle(5.5, 17.0 + press, 3.1), Ink.SKIN, 1.0)
    } else {
        val (rows, x0) = if (t < 300 || t >= 1150) KNEEL to 5 else STOOP to 4
        for ((r, row) in rows.withIndex()) for ((k, ch) in row.withIndex()) {
            val y = 22 - rows.size + r
            when (ch) {
                'h' -> b.ink(Ink.SKIN) { b.set(x0 + k, y, 1.0) }
                's' -> b.ink(Ink.SKIN) { b.set(x0 + k, y, 0.85) }
                '3' -> b.ink(Ink.SKY) { b.set(x0 + k, y, 0.6) }
                '2' -> b.ink(Ink.SKY) { b.set(x0 + k, y, 0.4) }
            }
        }
    }
    // forgiven
    if (t > 1200) b.ink(Ink.RED) { b.sprite(listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."), 2, 6 + (if (tk(t, 160.0) % 2 == 0) 0 else 1), 1.0) }
}

private fun bowS(b: Buf, t: Double) {
    val down = t % 1200 in 450.0..950.0
    b.ink(Ink.SKY) { b.sprite(if (down) listOf("........", "........", "...####.", ".#######", "#..#####") else listOf("...##...", "...###..", "...####.", "..#.####", "....####"), 9, 18, 0.75) }
    b.ink(Ink.SKIN) { if (down) { b.set(9, 21, 1.0); b.set(10, 21, 1.0); b.set(9, 22, 1.0); b.set(10, 22, 1.0) } else { b.set(11, 17, 1.0); b.set(12, 17, 1.0); b.set(11, 18, 1.0); b.set(12, 18, 1.0) } }
    b.ink(Ink.INDIGO) { for (x in 6..19) b.put(x, 23, 0.4) }
}

// --- sorry: an eraser rubs a black scribble away ---------------------------------------------------------------------------------------------------

private val SCRAWL = List(9) { k -> 1.0 + k * 2.9 to (if (k % 2 == 0) 19.0 else 5.0) + 1.5 * sin(k * 2.3) }

private fun eraser(b: Buf, t: Double) {
    val q = clamp((t - 220) / 900, 0.0, 1.0)
    val home = ease((t - 1130) / 220)
    val edge = 25 - 26 * q // what is to the right of it is clean
    b.ink(Ink.SILVER) {
        val line = Mask()
        for (i in 0 until SCRAWL.size - 1) line.seg(SCRAWL[i].first, SCRAWL[i].second, SCRAWL[i + 1].first, SCRAWL[i + 1].second, 1.5)
        Grid.each { x, y -> if (line[x, y] && x < edge + 2) b.put(x, y, 0.6) }
    }
    val x0 = rnd(edge + (5 - edge) * home)
    val y0 = rnd(8 + 5.5 * sin(t / 62) * (1 - home) * (if (t < 220) 0.0 else 1.0))
    for (y in y0 - 1..y0 + 9) for (x in x0 - 1..x0 + 15) if (x in 0..24 && y in 0..24) b.set(x, y, 0.0)
    // the rubber, and the paper sleeve with its stripes
    for (r in 0..8) for (k in 0..14) {
        if ((r == 0 || r == 8) && (k == 0 || k == 14)) continue
        if (k < 5) b.ink(Ink.PINK) { b.set(x0 + k, y0 + r, 1.0) }
        else if (k > 5) b.ink(Ink.SKY) { b.set(x0 + k, y0 + r, if (r in 3..5) 0.75 else 0.35) }
    }
    if (q > 0 && q < 1) b.ink(Ink.PINK) { for (i in 0..2) { val u = ((t + i * 90) % 270) / 270; b.dot(x0 + 1 + i * 2.0, y0 + 10 + 5 * u, 1 - u) } }
    if (home >= 1) b.ink(Ink.YELLOW) { val k = tk(t, 170.0) % 3; b.plus(intArrayOf(6, 19, 12)[k], intArrayOf(4, 5, 21)[k], 1.0) }
}

private fun eraserS(b: Buf, t: Double) {
    val x = 4 + rnd(14 * min(1.0, (t % 1500) / 1000))
    b.ink(Ink.SILVER) { for (xx in x + 4..20) b.put(xx, 20 + intArrayOf(-1, 1, 0, 2)[xx % 4], 0.7) }
    b.ink(Ink.PINK) { for (xx in 0..1) for (y in 19..22) b.put(x + xx + 2, y, 1.0) }
    b.ink(Ink.SKY) { for (xx in -1..0) for (y in 19..22) b.put(x + xx, y, 0.6) }
}

// --- mum: a duck swims, the ducklings in a row behind her -------------------------------------------------------------------------------------------------

private val DUCK = listOf(
    "....333.......", "...33333......", "...30333......", "bb.33333......", "bbb3333.......", "....333.......", "....3333....3.", "..3333333333..", ".33333333333..", ".3333222233...", ".333222233....", "..33333333....",
)
private val DUCKLING = listOf(".33..", "b03..", ".333.", "3333.", ".33..")

private fun Buf.bird(rows: List<String>, x0: Int, y0: Int, rgb: Int, v: Double) {
    for ((r, row) in rows.withIndex()) for ((k, ch) in row.withIndex()) when (ch) {
        '3' -> ink(rgb) { set(x0 + k, y0 + r, v - r * 0.02) }
        '2' -> ink(rgb) { set(x0 + k, y0 + r, v * 0.5) }
        'b' -> ink(Ink.ORANGE) { set(x0 + k, y0 + r, 1.0) }
        '0' -> set(x0 + k, y0 + r, 0.0)
    }
}

private fun ducks(b: Buf, t: Double) {
    val dx = rnd(22 * (1 - ease(t / 420)))
    fun bob(k: Int) = rnd(0.7 * sin(t / 170 + k * 1.3))
    b.bird(DUCK, 0 + dx, 5 + bob(0), Ink.WHITE, 0.75)
    for (k in 0..1) b.bird(DUCKLING, 14 + k * 5 + rnd(dx * (1.2 + 0.4 * k)), 13 + bob(k + 1), Ink.YELLOW, 1.0)
    b.ink(Ink.BLUE) {
        for (x in 0 until Grid.N) { val y = 18 + (if ((x + tk(t, 130.0)) % 6 < 3) 0 else 1); b.put(x, y, 0.6) }
        for (x in 3..21) if ((x + tk(t, 200.0)) % 7 < 4) b.put(x, 21, 0.35)
    }
}

private fun ducksS(b: Buf, t: Double) {
    val w = tk(t, 220.0)
    b.bird(listOf(".33...", "b03..3", ".33333", ".3333."), 4, 18 - (if (w % 2 == 0) 0 else 1), Ink.WHITE, 0.9)
    for (k in 0..2) b.bird(listOf("33.", "333"), 11 + k * 4, 20 - (if ((w + k) % 2 == 0) 1 else 0), Ink.YELLOW, 1.0)
    b.ink(Ink.BLUE) { for (x in 4..20) b.put(x, 22, if ((x + w) % 5 < 3) 0.6 else 0.3) }
}

// --- mum: a nest, two open beaks; the mother on its edge leans over and feeds them in turn -------------------------------------

private fun nest(b: Buf, t: Double) {
    val k = if (t < 300) -1 else tk(t - 300, 480.0)
    val u = if (k < 0) 0.0 else ((t - 300) % 480) / 480
    val fed = if (k < 0) -1 else 1 - k % 2
    for (c in 0..1) {
        val x = 4 + c * 7
        val y = 15 - (if (c == fed && u in 0.2..0.7) 1 else 0) - (if ((tk(t, 140.0) + c) % 3 == 0) 1 else 0)
        val shut = c == fed && u > 0.6
        b.ink(Ink.YELLOW) { b.shade(Mask().circle(x.toDouble(), y + 2.0, 2.4), 0.6) }
        b.ink(Ink.ORANGE) {
            if (shut) { b.set(x, y - 1, 1.0); b.set(x, y - 2, 1.0); b.set(x - 1, y - 1, 0.8); b.set(x + 1, y - 1, 0.8) }
            else { b.set(x - 2, y - 2, 1.0); b.set(x + 2, y - 2, 1.0); b.set(x - 1, y - 1, 1.0); b.set(x + 1, y - 1, 1.0); b.set(x, y, 1.0); b.set(x - 2, y - 1, 0.8); b.set(x + 2, y - 1, 0.8) }
        }
    }
    // the mother, seen from the side: tail up on the right, the head comes over the open beak
    val dip = if (fed < 0) 0.0 else sin(min(1.0, u * 1.2) * PI)
    val hx = 14.5 + (if (fed == 0) -5.5 else -0.5) * dip
    val hy = 5.0 + (if (fed == 0) 2.0 else 1.5) * dip
    val body = Mask().ellipse(18.5, 12.5, 4.6, 5.2).add(Mask().seg(17.5, 10.5, hx, hy, 4.2)).add(Mask().poly(20.0, 9.0, 25.0, 4.0, 25.0, 9.0, 22.0, 14.0))
    b.front(body, Ink.SKY, 0.5)
    val ex = rnd(hx)
    val ey = rnd(hy)
    b.ink(Ink.SKY) { b.shade(Mask().circle(ex.toDouble(), ey.toDouble(), 3.3), 0.75, Mask().cells(ex - 1, ey - 1), over = true) }
    b.ink(Ink.ORANGE) { b.cells(listOf(-4 to 0, -4 to 1, -5 to 1, -5 to 2, -4 to 2, -6 to 3), ex, ey) }
    if (fed >= 0 && u < 0.5) b.ink(Ink.PINK) { b.cells(listOf(-7 to 4, -6 to 4, -7 to 5), ex, ey) }
    // the nest, woven
    val bowl = mask { x, y -> y in 18..24 && hypot((x - 12.0) / 1.25, y - 14.5) <= 9.2 }
    for (i in wide(bowl).m.let { m -> m.indices.filter { m[it] } }) b.a[i] = 0f
    b.ink(Ink.BROWN) { Grid.each { x, y -> if (bowl[x, y]) b.set(x, y, if (y == 18) 0.9 else if ((x + y * 2) % 5 < 2) 0.75 else 0.35) } }
}

private fun Buf.cells(at: List<Pair<Int, Int>>, x0: Int, y0: Int) { for ((x, y) in at) set(x0 + x, y0 + y, 1.0) }

private fun nestS(b: Buf, t: Double) {
    val k = tk(t, 420.0) % 3
    for (c in 0..2) {
        val x = 7 + c * 5
        val up = if (c == k) 1 else 0
        b.ink(Ink.ORANGE) { b.put(x - 1, 18 - up + 0, 1.0); b.put(x + 1, 18 - up, 1.0); b.put(x, 19 - up, 1.0) }
        b.ink(Ink.YELLOW) { for (d in -1..1) b.put(x + d, 20, 0.6) }
    }
    b.ink(Ink.BROWN) { for (x in 4..20) b.put(x, 21, 0.9); for (x in 6..18) b.put(x, 22, if (x % 3 == 0) 0.8 else 0.4) }
    val x = 7 + k * 5
    b.ink(Ink.SKY) { for (d in -2..2) for (y in 1..4) if (abs(d) < 2 || y in 2..3) b.put(x + d, y, 0.8) }
    b.ink(Ink.ORANGE) { b.put(x, 5, 1.0); b.put(x, 6, 1.0) }
}

// --- mum: a kangaroo, the joey looks out of her pouch ------------------------------------------------------------------------------------------------------

private val ROO = listOf(
    ".......3.3............", "......33.33...........", "......33.33...........", "......33333...........", "...33333333...........", "..3333.3333...........", "..333333333...........", "....333333............",
    "......33333...........", ".......3333...........", ".......33333..........", "....33.333333.........", "....333.333333........", ".......3333333........", ".......33333333.......", ".......333333333......",
    ".......333333333......", "..22222.33333333......", "..222222.3333333......", "...222222.333333.3....", "....22222.33333.3333..", "..........3333...3333.", "...33333333333........",
)

private fun roo(b: Buf, t: Double) {
    val dx = rnd(16.0 * (1 - ease(t / 380)))
    val dy = -(if (t < 380) rnd(5 * abs(sin(t / 380 * PI))) else 0)
    val nod = if (t in 800.0..1250.0) 1 else 0
    b.ink(Ink.BROWN) {
        for ((r, row) in ROO.withIndex()) for ((k, ch) in row.withIndex()) {
            val y = 1 + r + dy + (if (r < 7) nod else 0)
            if (ch == '3') b.set(1 + k + dx, y, if (r < 8) 0.85 else 0.5) else if (ch == '2') b.set(1 + k + dx, y, 0.7)
        }
    }
    // the joey: it comes up, looks round, blinks
    val up = rnd(5 * ease((t - 420) / 200))
    if (t < 420) return
    val rows = listOf(".4.4..", ".444..", "4.444.", "44444.", "..444.")
    b.ink(Ink.AMBER) { for (r in 0 until up) for ((k, ch) in rows[r].withIndex()) if (ch == '4' || r == 2 && k == 1 && t % 800 in 600.0..680.0) b.set(3 + k, 17 - up + r, 1.0) }
}

private fun rooS(b: Buf, t: Double) {
    val u = (t % 520) / 520
    val x = 4 + (tk(t, 520.0) % 2) * 4 + rnd(4 * u)
    val y = 18 - rnd(1.4 * sin(u * PI))
    b.ink(Ink.BROWN) { b.sprite(listOf("....#.#.", "....###.", "...#####", "...##...", "#.####..", "##.###..", "...####."), x, y - 1, 0.7) }
    b.ink(Ink.YELLOW) { for (d in 0..1) { b.put(x + 6, y + 2 + d, 1.0); b.put(x + 7, y + 2 + d, 1.0) } }
    b.ink(Ink.GREEN) { for (xx in 4..20) if (xx % 3 == 0) b.put(xx, 24, 0.4) }
}

// --- mum: a pie straight from the oven, steam over it ------------------------------------------------------------------------------------------------------------

private fun pie(b: Buf, t: Double) {
    val y0 = rnd(8 * (1 - ease(t / 240)))
    val dome = mask { x, y -> y <= 16 + y0 && hypot((x - 12.0) / 1.75, y - 16.5 - y0) <= 5.3 }
    val slits = Mask()
    for (s in intArrayOf(-1, 0, 1)) slits.seg(12 + s * 4.6 - 0.8, 15.0 + y0 - (if (s == 0) 1 else 0), 12 + s * 4.6 + 0.8, 12.8 + y0 + abs(s) * 0.6 - (if (s == 0) 1 else 0), 0.5)
    b.ink(Ink.AMBER) { b.shade(dome.cut(slits), 0.62, slits) }
    // the crimped edge, then the dish
    b.ink(Ink.CREAM) { for (x in 1..23) { b.put(x, 18 + y0, if (x % 3 == 1) 0.55 else 1.0); if (x % 3 != 1 && x in 2..22) b.put(x, 17 + y0, 0.7) } }
    b.ink(Ink.SKY) { b.shade(Mask().poly(4.0, 20.0 + y0, 20.0, 20.0 + y0, 18.0, 23.4 + y0, 6.0, 23.4 + y0), 0.5) }
    // steam: three streams that curl
    if (t > 200) b.ink(Ink.WHITE) {
        val grow = ease((t - 200) / 300)
        for ((k, x) in intArrayOf(6, 12, 18).withIndex()) for (j in 0..rnd(7 * grow)) {
            val y = 8 - j + (if (k == 1) -1 else 0)
            b.dot(x + 1.5 * sin(y * 0.8 + t / 170 + k), y.toDouble(), 0.95 - j * 0.08)
        }
    }
}

private fun pieS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { for (x in 8..16) b.put(x, 18, 0.7); for (x in 6..18) b.put(x, 19, if (x % 4 == 0) 0.0 else 0.7) }
    b.ink(Ink.CREAM) { for (x in 4..20) b.put(x, 20, if (x % 3 == 1) 0.5 else 1.0) }
    b.ink(Ink.SKY) { for (x in 7..17) b.put(x, 22, 0.6); for (x in 6..18) b.put(x, 21, 0.4) }
    b.ink(Ink.WHITE) { for ((k, x) in intArrayOf(7, 12, 17).withIndex()) for (y in 2..6) b.dot(x + 1.1 * sin(y * 0.9 + t / 160 + k), y.toDouble(), 0.4 + y * 0.09) }
}
