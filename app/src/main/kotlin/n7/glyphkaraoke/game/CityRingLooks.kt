package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** More looks of wine, rings, phones and the city (15.12.2026: what still came back on the owner's songs). */
internal val CITY_RING_LOOKS: List<Look> = listOf(
    Look(Pic.GLASS, 2, "красн* сладк* спел* ягод* red sweet ripe grape*", ::grapesS, ::grapes),
    Look(Pic.GLASS, 3, "лето пляж* бар* лимон* summer beach bar lemon*", ::cocktailS, ::cocktail),
    Look(Pic.GLASS, 4, "откр* бутылк* пробк* open* bottle* cork*", ::corkscrewS, ::corkscrew),
    Look(Pic.GLASS, 5, "лед льд* крепк* холодн* один ice cold strong alone", ::tumblerS, ::tumbler),
    Look(Pic.RING, 2, "вместе навсегда двое союз* together forever two bond", ::linkedS, ::linked),
    Look(Pic.RING, 3, "гост* праздн* горько сладк* guest* party cake sweet", ::weddingCakeS, ::weddingCake),
    Look(Pic.RING, 4, "жених* муж* жен* бел* плать* groom bride white dress", ::coupleS, ::couple),
    Look(Pic.RING, 5, "космос* планет* неб* звезд* space planet* sky star*", ::saturnS, ::saturn),
    Look(Pic.PHONE, 3, "улиц* ночь* дожд* монет* street night rain coin*", ::boothS, ::booth),
    Look(Pic.PHONE, 4, "связ* сеть сети номер* signal line number* connect*", ::brickS, ::brick),
    Look(Pic.PHONE, 5, "сообщен* голос* оставь пропущ* message* voice leave miss*", ::answererS, ::answerer),
    Look(Pic.CITY, 3, "метро поезд* станц* вагон* subway train* station underground", ::metroS, ::metro),
    Look(Pic.CITY, 4, "высот* высок* крыш* этаж* high tall roof* floor* tower*", ::skyscraperS, ::skyscraper),
    Look(Pic.CITY, 5, "люд* толп* прохож* идут people crowd* walk* cross*", ::zebraS, ::zebra),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** A thing in front: a dark edge a cell wide round it, then its shaded body. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** The cells of [rows] whose letter is in [ch], at ([x0], [y0]). */
private fun part(rows: List<String>, ch: String, x0: Int, y0: Int) = mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') in ch }

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

// --- wine: a bunch of grapes, a grape drops off -------------------------------------------------------------------------------

/** One grape: four by four cells without corners, a spark of light on it. */
private fun Buf.grape(x: Int, y: Int, v: Double) {
    ink(Ink.VIOLET) {
        for (dy in 0..3) for (dx in 0..3) if (!((dx == 0 || dx == 3) && (dy == 0 || dy == 3))) set(x + dx, y + dy, if (dx + dy >= 4) v * 0.6 else v)
    }
    ink(Ink.WHITE) { set(x + 1, y + 1, 1.0) }
}

private fun grapes(b: Buf, t: Double) {
    val sway = if (t < 220) 0 else rnd(0.7 * sin(t / 210))
    b.ink(Ink.BROWN) { for (y in 0..5) { b.put(11, y, 0.85); b.put(12, y, 0.5) } }
    b.ink(Ink.GREEN) { b.sprite(listOf("..###..", ".#####.", "#######", ".######", "...##.."), 14, 1, 0.75) }
    for (i in 0..4) b.set(14 + i, 3, if (i % 2 == 0) 0.0 else 0.2) // the leaf's vein
    var n = 0
    for ((row, count) in intArrayOf(4, 3, 2, 1).withIndex()) for (i in 0 until count) {
        if (t < 40 + n++ * 24) continue
        val last = row == 3
        val fall = if (last) t - 800 else 0.0
        val x = rnd(10.0 - (count - 1) * 2.5) + i * 5 + (if (row == 0) 0 else sway) + (if (last && fall in -260.0..0.0 && tk(t, 60.0) % 2 == 0) 1 else 0)
        b.grape(x, 6 + row * 4 + (if (row > 0) 1 else 0) + (if (fall > 0) min(30, rnd(fall * fall / 9000)) else 0), if (last) 0.85 else 0.62)
    }
}

private fun grapesS(b: Buf, t: Double) { // a little bunch under the word, its lowest grape keeps dropping
    val sway = rnd(0.8 * sin(t / 300))
    b.ink(Ink.VIOLET) {
        for ((row, count) in intArrayOf(4, 3).withIndex()) for (i in 0 until count) {
            val x = rnd(11.5 - (count - 1) * 1.5) + i * 3 + sway * row
            val hot = tk(t, 170.0) % 7 == row * 4 + i
            for (dy in 0..1) for (dx in 0..1) b.put(x + dx, 17 + row * 3 + dy, if (hot || dx + dy == 0) 1.0 else 0.55)
        }
        val u = (t % 900) / 900
        val y = 23 + rnd(3 * up(u, 0.5, 0.5))
        for (dy in 0..1) for (dx in 0..1) b.put(11 + dx + sway, y + dy, 0.9)
    }
}

// --- wine: a cocktail with a paper umbrella and a slice of lemon --------------------------------------------------------------

private fun cocktail(b: Buf, t: Double) {
    val fill = ease(up(t, 60.0, 420.0))
    val inner = Mask().poly(4.5, 10.0, 19.5, 10.0, 12.0, 17.6)
    b.ink(Ink.ICE) {
        b.line(2, 9, 11, 18, 0.95); b.line(22, 9, 13, 18, 0.95)
        b.line(3, 9, 12, 18, 0.6); b.line(21, 9, 12, 18, 0.6)
        for (y in 19..21) b.put(12, y, 0.9)
        for (x in 7..17) b.put(x, 23, if (x in 9..15) 0.95 else 0.0)
        for (x in 8..16) b.put(x, 22, 0.7)
    }
    val top = 17 - 6 * fill
    b.ink(Ink.ORANGE) {
        Grid.each { x, y -> if (inner[x, y] && y >= top) b.set(x, y, if (y - top < 1 && (x + tk(t, 130.0)) % 4 < 2) 0.8 else 0.45) }
    }
    b.ink(Ink.WHITE) { for (i in 0..1) { val u = ((t + i * 260) % 520) / 520; if (fill > 0.9) b.dot(10.0 + i * 4, 15 - 3.5 * u, 0.9) } }
    // the umbrella opens, its stick down in the glass
    if (t > 130) {
        val half = if (t < 200) 1 else if (t < 270) 4 else 7
        b.ink(Ink.WHITE) { b.line(16, 6, 13, 15, 0.95) }
        b.ink(Ink.PINK) {
            for (y in 1..5) for (x in -half..half) {
                val w = intArrayOf(0, 1, 3, 5, 6, 7)[y]
                val rib = y in 2..4 && abs(x) == y - 1 || y == 5 && (abs(x) == 2 || abs(x) == 5)
                if (abs(x) <= w && !rib) b.set(16 + x, y, if (x < 0) 1.0 else 0.75)
            }
        }
    }
    // the lemon sits on the rim
    if (t > 240) {
        val cy = 9 + rnd(-9 * (1 - ease(up(t, 240.0, 200.0))))
        val slice = mask { x, y -> hypot(x - 4.0, y - cy.toDouble()) <= 4.3 }
        b.off(wide(slice))
        b.ink(Ink.YELLOW) {
            Grid.each { x, y ->
                val r = hypot(x - 4.0, y - cy.toDouble())
                val rind = r in 3.4..4.3
                val wedge = r <= 2.5 && x != 4 && y != cy
                if (rind) b.set(x, y, 1.0) else if (wedge) b.set(x, y, 0.55)
            }
        }
    }
}

private val COCKTAIL_S = listOf("u...u...u", ".u..u..u.", "..u.u.u..", "...uuu...")

private fun cocktailS(b: Buf, t: Double) { // a paper umbrella over the word, it turns on its stick
    val k = cos(t / 260)
    b.ink(Ink.PINK) {
        for (y in 1..4) { // a low cone, its stripes run round
            val h = 1 + (y - 1) * 2
            for (x in -h..h) b.put(12 + x, y, if (Math.floorMod(x + h + tk(t, 130.0), 3) == 0) 0.25 else 0.95)
        }
    }
    b.ink(Ink.WHITE) { for (y in 5..7) b.put(12, y, 0.9) }
    b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) b.plus(12 + s * 8, 5, 0.5 + 0.5 * k * s) }
}

// --- wine: a corkscrew turns in and pulls the cork ----------------------------------------------------------------------------

/** How far a screw's wire is off its axis at [u] along it, [reach] at most; it runs on with [turn]. */
private fun wire(u: Int, turn: Double, reach: Double) = reach * sin((u - turn) * PI / 3)

private fun corkscrew(b: Buf, t: Double) {
    val down = ease(up(t, 120.0, 620.0))
    val pull = ease(up(t, 860.0, 200.0))
    val hy = rnd(1 + 6 * down - 6 * pull) // the handle
    val cork = rnd(-6 * pull)
    // the bottle's neck: its lip, glass walls and the wine in it; the cork sits in it
    b.ink(Ink.RED) { for (y in 22..24) for (x in 8..16) b.put(x, y, 0.45) }
    b.ink(Ink.GREEN) { b.shade(Mask().rect(4, 15, 7, 17).rect(17, 15, 20, 17).rect(5, 18, 6, 24).rect(18, 18, 19, 24), 0.8) }
    val plug = Mask().rect(9, 15 + cork, 15, 20 + cork)
    b.ink(Ink.CREAM) { for (y in 15 + cork..20 + cork) for (x in 9..15) if (plug[x, y]) b.set(x, y, if ((x * 3 + (y - cork) * 5) % 7 == 0) 0.25 else 0.6) }
    // the wire runs down as it turns, and goes into the cork
    b.ink(Ink.SILVER) {
        val turn = 12 * down
        for (y in hy + 3..14 + cork) {
            val from = rnd(12 + wire(y, turn, 2.8))
            val to = rnd(12 + wire(y + 1, turn, 2.8))
            for (x in min(from, to)..maxOf(from, to)) b.put(x, y, 1.0)
            b.put(from + (if (to > from) -1 else 1), y, 0.5)
        }
    }
    b.ink(Ink.RED) { b.shade(Mask().rect(6, hy - 1, 18, hy + 1), 0.75) }
    b.ink(Ink.SILVER) { b.put(12, hy + 2, 0.9) }
    // pop
    val q = up(t, 1000.0, 320.0)
    if (q > 0 && q < 1) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) for (k in 0..1) b.soft(12 + s * (6.5 + 3 * q), 14.0 - k * 3, 12 + s * (9 + 3 * q), 13.0 - k * 5, 1 - q) }
}

private fun corkscrewS(b: Buf, t: Double) { // a screw lies under the word and turns
    b.ink(Ink.RED) { for (y in 17..22) for (x in 4..5) b.put(x, y, 0.9) }
    b.ink(Ink.SILVER) {
        for (x in 6..7) b.put(x, 20, 1.0)
        for (x in 8..20) {
            val from = rnd(19.8 + wire(x, t / 90, 2.2))
            val to = rnd(19.8 + wire(x + 1, t / 90, 2.2))
            for (y in min(from, to)..maxOf(from, to)) b.put(x, y, 1.0)
        }
    }
}

// --- wine: a tumbler, ice cubes fall in and clink --------------------------------------------------------------------------------

private fun tumbler(b: Buf, t: Double) {
    val hit = if (t in 330.0..420.0 || t in 620.0..710.0) 1 else 0
    val level = (if (t > 620) 11 else if (t > 330) 12 else 14) - hit
    b.ink(Ink.AMBER) {
        for (y in level..18) for (x in 5..19) if (x >= rnd(4.0 + (y - 6) * 0.17) + 1 && x <= 20 - rnd((y - 6) * 0.17)) {
            b.put(x, y, if (y == level) (if ((x + tk(t, 100.0)) % 5 < 3) 0.75 else 0.4) else 0.24)
        }
    }
    // the cubes: bright, tilted, a dark edge round each
    fun cube(cx: Double, cy: Double, a: Double) {
        val body = turned(cx, cy, a) { u, v -> abs(u) <= 3.1 && abs(v) <= 3.1 }
        val heart = turned(cx, cy, a) { u, v -> abs(u) <= 1.2 && abs(v) <= 1.2 }
        b.front(body, Ink.WHITE, 0.95)
        b.ink(Ink.SKY) { Grid.each { x, y -> if (heart[x, y]) b.set(x, y, 0.4) } }
    }
    val bob = if (t > 700) 0.7 * sin(t / 170) else 0.0
    val q1 = up(t, 0.0, 330.0)
    cube(8.6, -4 + 18.5 * q1 * q1 + bob, 0.25 + 1.2 * (1 - q1) + 0.12 * bob)
    if (t > 320) { val q2 = up(t, 320.0, 300.0); cube(16.0, -4 + 15.0 * q2 * q2 - bob, -0.35 - 1.2 * (1 - q2) + 0.12 * bob) }
    b.ink(Ink.ICE) {
        for (y in 6..21) { // heavy walls leaning a little, a thick bottom
            val x = rnd(2.0 + (y - 6) * 0.17)
            b.put(x, y, 0.95); b.put(x + 1, y, 0.45); b.put(24 - x, y, 0.8); b.put(23 - x, y, 0.4)
        }
        for (x in 5..19) { b.put(x, 21, 0.9); b.put(x, 20, 0.35) }
    }
    for (at in doubleArrayOf(330.0, 620.0)) { // a splash
        val q = up(t, at, 330.0)
        if (q > 0 && q < 1) b.ink(Ink.AMBER) { val c = if (at < 400) 8.6 else 16.0; for (s in intArrayOf(-1, 1)) b.dot(c + s * (3 + 3 * q), 9 - 14 * q * (1 - q) * 1.5, 1.0) }
    }
}

private fun tumblerS(b: Buf, t: Double) { // two cubes knock against each other under the word
    val k = abs(sin(t / 320))
    for (s in intArrayOf(-1, 1)) {
        val x = 12 + s * rnd(3 + 2 * k) - 2
        val y = 17 + (if (s * cos(t / 320) > 0) 0 else 1)
        b.ink(Ink.ICE) { for (dy in 0..4) for (dx in 0..4) b.put(x + dx, y + dy, if (dx == 0 || dy == 0 || dx == 4 || dy == 4) 1.0 else if (dx == 1 && dy == 1) 0.8 else 0.12) }
    }
    if (k < 0.25) b.ink(Ink.YELLOW) { b.put(12, 17, 1.0); b.put(12, 22, 0.8) }
}

// --- ring: two linked rings turn ---------------------------------------------------------------------------------------------------

private fun band(cx: Double, cy: Double) = mask { x, y -> hypot(x - cx, y - cy) in 4.3..7.3 }

private fun linked(b: Buf, t: Double) {
    val near = ease(up(t, 0.0, 300.0))
    val a = -0.75 + 0.55 * ease(up(t, 300.0, 1200.0))
    val d = 4.6 + 5 * (1 - near)
    val ax = 12 - d * cos(a)
    val ay = 12 - d * sin(a)
    val bx = 12 + d * cos(a)
    val by = 12 + d * sin(a)
    val one = band(ax, ay)
    val two = band(bx, by)
    b.ink(Ink.YELLOW) { b.shade(one, 0.6) }
    if (near > 0.95) b.front(two, Ink.SILVER, 0.95) else b.ink(Ink.SILVER) { b.shade(two, 0.95) }
    if (near > 0.95) {
        // at the other crossing the first ring lies over the second
        val nx = -sin(a)
        val ny = cos(a)
        val side = mask { x, y -> val s = (x - 12) * nx + (y - 12) * ny; val l = (x - 12) * cos(a) + (y - 12) * sin(a); s > 1.5 && abs(l) < 3.6 && hypot(x - ax, y - ay) in 3.2..8.4 }
        b.off(side)
        val lit = Buf()
        lit.ink(Ink.YELLOW) { lit.shade(one, 0.6) }
        for (i in side.m.indices) if (side.m[i] && lit.a[i] > 0) b.ink(Ink.YELLOW) { b.set(i % Grid.N, i / Grid.N, lit.a[i].toDouble()) }
        val g = t / 260 // a glint runs round each
        b.ink(Ink.WHITE) {
            b.dot(ax + 5.8 * cos(g), ay + 5.8 * sin(g), 1.0)
            b.dot(bx + 5.8 * cos(-g), by + 5.8 * sin(-g), 1.0)
        }
    }
}

private fun linkedS(b: Buf, t: Double) { // two little rings over the word come together and part
    val d = 2.2 + 1.8 * abs(sin(t / 520))
    for ((i, s) in intArrayOf(-1, 1).withIndex()) b.ink(if (i == 0) Ink.YELLOW else Ink.SILVER) {
        b.ring(12 + s * d, 3.4, 2.7, 0.7, if (i == 0) 0.75 else 1.0)
        b.dot(12 + s * d + 2.7 * cos(t / 200 * s), 3.4 + 2.7 * sin(t / 200 * s), 1.0)
    }
}

// --- ring: a wedding cake in three tiers, two little figures on top -----------------------------------------------------------------

private val BRIDE = listOf(".###.", ".###.", ".....", "..#..", ".###.", "#####", "#####")
private val GROOM = listOf(".###.", ".###.", ".....", "#####", ".###.", ".#.#.", ".#.#.")

private fun weddingCake(b: Buf, t: Double) {
    for ((i, tier) in listOf(Triple(2, 19, 5), Triple(5, 14, 4), Triple(8, 9, 4)).withIndex()) { // left edge, top row, height
        val from = i * 90.0
        if (t < from) continue
        val (x0, y0, h) = tier
        val top = y0 + rnd(-8 * (1 - ease(up(t, from, 120.0))))
        b.ink(Ink.PINK) { for (y in 1 until h) for (x in x0 + 1..23 - x0) b.put(x, top + y, 0.4) }
        b.ink(Ink.WHITE) { for (x in x0..24 - x0) { b.set(x, top, 1.0); if ((x - x0) % 3 != 1) b.set(x, top + 1, 0.85) else b.set(x, top + 1, 0.1) } }
    }
    if (t > 280) {
        val hop = rnd(-6 * (1 - up(t, 280.0, 120.0)))
        val near = if (t > 1000) 1 else 0
        val j = if (t in 480.0..1000.0) tk(t - 480, 170.0) % 2 else -1
        b.ink(Ink.WHITE) { b.sprite(BRIDE, 6 + near, 1 + hop - (if (j == 0) 1 else 0), 1.0) }
        b.ink(Ink.SKY) { b.sprite(GROOM, 14 - near, 1 + hop - (if (j == 1) 1 else 0), 0.8) }
    }
}

private fun weddingCakeS(b: Buf, t: Double) { // a little cake under the word, sugar runs along its tiers
    for ((i, w) in intArrayOf(3, 6, 8).withIndex()) {
        val y = 18 + i * 2
        b.ink(Ink.WHITE) { for (x in 12 - w..12 + w) b.put(x, y, if (Math.floorMod(x + tk(t, 150.0) * (if (i % 2 == 0) 1 else -1), 4) < 2) 1.0 else 0.45) }
    }
    b.ink(Ink.RED) { val v = 0.65 + 0.35 * sin(t / 160); b.put(11, 17, v); b.put(13, 17, v) }
}

// --- ring: a bride in a veil and a groom in a bow tie --------------------------------------------------------------------------------

private fun couple(b: Buf, t: Double) {
    val inx = rnd(10 * (1 - ease(up(t, 0.0, 230.0))))
    val nod = if (t > 800) 1 else 0
    val gx = 18 + inx
    val bx = 6 - inx
    // the bride: the veil hangs from her head to the elbows, the gown spreads to the floor in folds
    val head = Mask().circle(bx + nod + 0.0, 6.0, 2.3)
    val veil = mask { x, y -> val d = abs(x - bx); y in 2..15 && (hypot(x - bx - nod + 0.0, y - 6.0) in 3.6..4.7 && y <= 7 || y > 7 && d == 4 + (y - 8) / 5) }
    val gown = mask { x, y -> y in 10..24 && abs(x - bx) <= (if (y < 14) 1 else 1 + (y - 13) * 2 / 3) }
    val wg = wide(gown); b.ink(Ink.ICE) { Grid.each { x, y -> if (veil[x, y] && !wg[x, y]) b.put(x, y, 0.55) } }
    b.ink(Ink.WHITE) { b.shade(gown, 0.8) }
    b.ink(Ink.SKIN) { b.shade(head, 0.85) }
    // the groom: a dark suit, a big bright bow tie
    val legs = Mask().rect(gx, 18, gx, 24)
    val lapels = Mask().cells(gx - 1, 14, gx + 1, 14, gx, 15, gx, 16)
    val suit = Mask().rect(gx - 4, 10, gx + 4, 17).rect(gx - 3, 18, gx + 3, 24).cut(gx - 4, 10).cut(gx + 4, 10)
    b.ink(Ink.BLUE) { b.shade(suit, 0.4, Mask().add(legs).add(lapels)) }
    b.ink(Ink.SKIN) { b.shade(Mask().circle(gx - nod + 0.0, 5.5, 2.5), 0.85) }
    val bow = part(listOf("##.##", "#####", "##.##"), "#", gx - 2, 10)
    b.off(wide(bow))
    b.ink(Ink.RED) { for (i in bow.m.indices) if (bow.m[i]) b.set(i % Grid.N, i / Grid.N, 1.0) }
    // a heart between them
    if (t > 850) b.ink(Ink.RED) { b.sprite(if (tk(t, 220.0) % 2 == 0) listOf("##.##", "#####", ".###.", "..#..") else listOf(".#.#.", ".###.", "..#.."), 10, 1, 1.0) }
}

private fun coupleS(b: Buf, t: Double) { // a bow tie and a little veil take turns to nod over the word
    val k = tk(t, 260.0) % 2
    b.ink(Ink.WHITE) { for (y in 0..5) for (x in -(1 + y / 2)..(1 + y / 2)) if (!(abs(x) <= 1 && y in 2..4)) b.put(8 + x, 1 + y + k, if (y == 0) 1.0 else 0.7) }
    b.ink(Ink.SKIN) { for (y in 3..5) b.put(8, y + k, 0.9) }
    b.ink(Ink.RED) { for (s in intArrayOf(-1, 1)) for (d in 1..3) for (y in -(d - 1)..(d - 1)) b.put(16 + s * d, 4 + y - k + 1, if (d == 3) 1.0 else 0.8); b.put(16, 5 - k, 0.5) }
}

// --- ring: the planet Saturn, its ring tilts ---------------------------------------------------------------------------------------

private fun saturn(b: Buf, t: Double) {
    val k = pop(t)
    val a = -0.36 + 0.12 * sin(t / 420)
    val ry = 2.6 + 1.6 * sin(t / 380 - 0.6)
    val cosA = cos(a)
    val sinA = sin(a)
    b.ink(Ink.SILVER) { for ((i, p) in listOf(4 to 5, 20 to 19, 18 to 3, 5 to 20).withIndex()) b.put(p.first, p.second, 0.35 + 0.3 * sin(t / 170 + i * 2)) }
    val r = 6.4 * k
    val ball = mask { x, y -> hypot(x - 12.0, y - 12.0) <= r }
    val bands = mask { x, y -> val v = -(x - 12) * sinA + (y - 12) * cosA; abs(v + 3.6) < 0.5 }
    fun ringAt(x: Int, y: Int, pad: Double): Boolean {
        val u = (x - 12) * cosA + (y - 12) * sinA
        val v = -(x - 12) * sinA + (y - 12) * cosA
        val e = hypot(u / (12.0 * k), v / (ry * k + 0.9))
        return e <= 1 + pad && hypot(u / (8.6 * k), v / (ry * 0.62 * k + 0.1)) >= 1 - pad
    }
    b.ink(Ink.AMBER) { b.shade(ball, 0.62); Grid.each { x, y -> if (ball[x, y] && bands[x, y]) b.set(x, y, 0.3) } }
    // the near half of the ring crosses the ball, the far half is behind it
    Grid.each { x, y ->
        val v = -(x - 12) * sinA + (y - 12) * cosA
        val onBall = hypot(x - 12.0, y - 12.0) <= r + 1.1
        if (onBall && v < 0) return@each
        if (onBall && ringAt(x, y - 1, 0.0) || onBall && ringAt(x, y + 1, 0.0)) b.set(x, y, 0.0)
    }
    b.ink(Ink.CREAM) {
        Grid.each { x, y ->
            val v = -(x - 12) * sinA + (y - 12) * cosA
            val u = (x - 12) * cosA + (y - 12) * sinA
            if (ringAt(x, y, 0.0) && !(hypot(x - 12.0, y - 12.0) <= r + 1.1 && v < 0)) b.set(x, y, 0.85 + 0.15 * sin(u * 0.5 - t / 120))
        }
    }
}

private fun saturnS(b: Buf, t: Double) { // a little Saturn over the word, a spark runs along its ring
    b.ink(Ink.AMBER) { b.sprite(listOf("..###..", ".#####.", ".#####.", "", ".#####.", "..###.."), 9, 0, 0.5) }
    val s = rnd(12 + 8 * sin(t / 260))
    val far = cos(t / 260) < 0
    b.ink(Ink.CREAM) {
        for (x in 4..20) b.put(x, 3, if (abs(x - s) < 2 && !far) 1.0 else 0.7)
        for (x in intArrayOf(5, 6, 18, 19)) b.put(x, 2, if (far && abs(x - s) < 3) 1.0 else 0.5)
    }
}

// --- phone: a booth with its light on, someone in it -----------------------------------------------------------------------------------

private fun booth(b: Buf, t: Double) {
    val on = t > 130 && !(t in 210.0..270.0)
    b.ink(Ink.RED) {
        b.shade(Mask().rect(5, 1, 19, 4), 0.75)
        b.shade(Mask().rect(5, 6, 5, 23).rect(19, 6, 19, 23).rect(5, 22, 19, 23), 0.75)
    }
    b.ink(Ink.WHITE) { for (x in 7..17) for (y in 2..3) b.set(x, y, if (y == 2 && x % 2 == 0 || y == 3 && x % 4 != 0) (if (on) 1.0 else 0.3) else 0.0) }
    val sway = rnd(0.6 * sin(t / 300))
    val man = Mask().circle(12.0 + sway, 10.5, 2.3).rect(9 + sway, 14, 15 + sway, 20).cut(9 + sway, 14).cut(15 + sway, 14)
    man.seg(14.5 + sway, 15.0, 16.0 + sway, 11.5, 1.3) // a hand at the ear
    b.ink(Ink.YELLOW) {
        for (y in 6..20) for (x in 7..17) {
            if (man[x, y]) continue
            val bar = y == 13 || y == 18 || x == 12 && y < 8
            b.put(x, y, if (bar) 0.15 else if (on) 0.95 - (y - 6) * 0.02 else 0.2)
        }
    }
    b.ink(Ink.SKY) { b.put(16 + sway, 10, 0.6) }
    // light falls out on the pavement, words go out
    if (on) b.ink(Ink.AMBER) { for (s in intArrayOf(-1, 1)) for (i in 0..2) b.put(12 + s * (9 + i), 20 - i, 0.35 - i * 0.08) }
    if (t > 450) b.ink(Ink.WHITE) { for (i in 0..1) { val u = ((t - 450 + i * 320) % 640) / 640; for (s in intArrayOf(-1, 1)) for (dy in -1..1) b.put(12 + s * rnd(9 + 3 * u), 11 + dy, 0.8 * (1 - u)) } }
}

private fun boothS(b: Buf, t: Double) { // a lit booth in the night under the word, steps past it
    b.ink(Ink.RED) { for (x in 9..15) b.put(x, 17, 0.9); for (y in 18..23) { b.put(9, y, 0.7); b.put(15, y, 0.7) } }
    val on = tk(t, 130.0) % 11 != 4
    b.ink(Ink.YELLOW) { for (y in 19..23) for (x in 11..13) if (!(x == 12 && y != 19 && y != 21)) b.put(x, y, if (on) 1.0 else 0.35) }
    b.ink(Ink.SKY) { val u = (t % 1000) / 1000; for (s in intArrayOf(-1, 1)) b.dot(12 + s * (5 + 4 * u), 20.0, 0.9 * (1 - u)) }
}

// --- phone: an old brick mobile, its bars of signal ----------------------------------------------------------------------------------------

private fun brick(b: Buf, t: Double) {
    val dy = rnd(14 * (1 - ease(up(t, 0.0, 200.0))))
    val shake = if (t > 1050 && tk(t, 45.0) % 2 == 0) 1 else 0
    val body = Mask().rect(6, 7, 18, 24).cut(6, 7).cut(18, 7)
    val holes = Mask().rect(8, 9, 16, 14)
    for (r in 0..2) for (c in 0..2) holes.rect(8 + c * 3 + (if (c > 0) c - 1 else 0), 16 + r * 2, 9 + c * 3 + (if (c > 0) c - 1 else 0), 16 + r * 2)
    b.ink(Ink.SILVER) {
        b.shade(body.shift(shake, dy), 0.42, holes.shift(shake, dy))
        for (y in 0..6) b.put(14 + shake, y + dy, 0.95)
        for (y in 4..6) b.put(15 + shake, y + dy, 0.7)
    }
    // the keys
    b.ink(Ink.WHITE) {
        for (r in 0..2) for (c in 0..2) { val x = 8 + c * 3 + (if (c > 0) c - 1 else 0); for (d in 0..1) b.put(x + d + shake, 16 + r * 2 + dy, if (tk(t, 110.0) % 9 == (r * 4 + c * 2) % 9) 1.0 else 0.8) }
    }
    // the bars grow one by one
    val bars = if (t < 1050) min(5, tk(t - 120, 130.0)) else 5
    b.ink(Ink.LIME) { for (i in 0 until bars) for (h in 0..i) b.put(8 + i * 2 + shake, 14 - h + dy, 1.0) }
    // and waves leave the tip of the antenna
    if (t > 300) b.ink(Ink.CYAN) {
        val k = tk(t, 140.0) % 3
        if (k > 0) for (y in 1..3) { b.put(11, y, 0.9); b.put(17, y, 0.9) }
        if (k > 1) for (y in 1..4) { b.put(8, y, 0.8); b.put(20, y, 0.8) }
    }
}

private fun brickS(b: Buf, t: Double) { // bars of signal climb under the word
    val n = tk(t, 170.0) % 8 + 1
    b.ink(Ink.LIME) { for (i in 0..4) for (h in 0..i + 1) for (d in 0..1) b.put(5 + i * 3 + d, 22 - h, if (i < n) 1.0 else 0.22) }
}

// --- phone: an answering machine, its light blinks, the tape turns ----------------------------------------------------------------------------

private val SMALL_DIGITS = listOf(
    listOf("####", "#..#", "#..#", "#..#", "#..#", "#..#", "####"),
    listOf("..#.", ".##.", "..#.", "..#.", "..#.", "..#.", ".###"),
    listOf("####", "...#", "...#", "####", "#...", "#...", "####"),
    listOf("####", "...#", "...#", "####", "...#", "...#", "####"),
)

private fun answerer(b: Buf, t: Double) {
    val dy = rnd(-12 * (1 - ease(up(t, 0.0, 200.0))))
    val n = if (t < 420) 1 else if (t < 900) 2 else 3
    val body = mask { x, y -> y in 5..20 && x in 1..23 && !((x == 1 || x == 23) && (y == 5 || y == 20)) }
    val tape = Mask().rect(3, 7, 14, 14)
    val show = Mask().rect(16, 6, 21, 14)
    val keys = Mask()
    for (k in 0..2) keys.rect(3 + k * 4, 16, 6 + k * 4, 18)
    keys.rect(17, 16, 20, 18)
    b.ink(Ink.SILVER) { b.shade(body.shift(0, dy), 0.36, Mask().add(tape).add(show).add(keys).shift(0, dy)) }
    // two reels: a bright rim, three spokes that turn
    for ((i, cx) in doubleArrayOf(5.5, 11.5).withIndex()) b.ink(Ink.AMBER) {
        val cy = 10.5
        Grid.each { x, y -> val r = hypot(x - cx, y - dy - cy); if (r in 1.9..2.9) b.put(x, y, if (cos(kotlin.math.atan2(y - dy - cy, x - cx) * 3 - t / 110 - i) > 0.1) 1.0 else 0.3) }
    }
    b.ink(Ink.RED) { b.sprite(SMALL_DIGITS[n], 17, 7 + dy, 1.0) }
    // the buttons, and the light that blinks
    b.ink(Ink.WHITE) { for (k in 0..2) for (x in 4..5) b.put(x + k * 4, 17 + dy, 0.75) }
    val blink = (t % 420) < 230
    b.ink(Ink.RED) { for (x in 18..19) for (y in 16..18) b.put(x, y + dy, if (blink) 1.0 else 0.2); for (y in 17..17) for (x in intArrayOf(17, 20)) b.put(x, y + dy, if (blink) 0.9 else 0.2) }
    // sound comes out on top
    if (t > 250) b.ink(Ink.CYAN) { for (x in 7..17) { val h = abs(sin(x * 1.9 + t / 120)) * 3.2; if (x % 2 == 1) for (y in 0..rnd(h)) b.put(x, 3 - y, 0.85) } }
}

private fun answererS(b: Buf, t: Double) { // two reels turn under the word, a red light blinks between
    for ((i, cx) in intArrayOf(7, 17).withIndex()) b.ink(Ink.AMBER) {
        Grid.each { x, y -> val r = hypot(x - cx.toDouble(), y - 20.0); if (r in 2.0..3.3) b.put(x, y, if (cos(kotlin.math.atan2(y - 20.0, x - cx.toDouble()) * 3 - t / 130 - i) > 0) 0.95 else 0.25) }
    }
    b.ink(Ink.SILVER) { for (x in 9..15) b.put(x, 23, 0.5) }
    b.ink(Ink.RED) { if (t % 420 < 230) for (x in 11..13) b.put(x, 20, 1.0) else b.put(12, 20, 0.35) }
}

// --- city: a metro train comes in out of the dark ---------------------------------------------------------------------------------------------

private fun metro(b: Buf, t: Double) {
    val q = ease(up(t, -250.0, 1000.0))
    val k = 0.3 + 0.7 * q
    val cy = 10.0 + 1.5 * q
    val shake = if (t < 750 && tk(t, 70.0) % 2 == 0) 0.4 else 0.0
    // rails and sleepers run to the train
    b.ink(Ink.SILVER) { for (s in intArrayOf(-1, 1)) b.soft(12 + s * 4 * k, cy + 9 * k, 12.0 + s * 6, 24.0, 0.5, 0.9) }
    // lamps of the tunnel go by
    b.ink(Ink.CREAM) { for (i in 0..2) { val u = (t / 800 + i / 3.0) % 1.0; if (t < 800) for (s in intArrayOf(-1, 1)) { val r = 4 + 12 * u * u; if (r > 10 * k + 1) b.dot(12 + s * r * 0.95, 8 - r * 0.3, 0.8) } } }
    fun at(u0: Double, v0: Double, u1: Double, v1: Double) = mask { x, y -> val u = (x - 12 - shake) / k; val v = (y - cy) / k; u >= u0 - 0.01 && u <= u1 + 0.01 && v >= v0 - 0.01 && v <= v1 + 0.01 }
    val face = mask { x, y -> val u = abs(x - 12 - shake) / k; val v = (y - cy) / k; u <= 9.3 && v in -9.5..8.6 && !(v < -6.5 && u > 6.5 + (v + 9.5)) }
    val holes = Mask()
    holes.add(at(-7.4, -4.6, -2.8, 1.4)).add(at(2.8, -4.6, 7.4, 1.4)).add(at(-1.3, -4.6, 1.3, 1.4))
    holes.add(at(-9.0, 3.6, 9.0, 4.4)).add(at(-4.5, -8.2, 4.5, -6.6))
    b.front(face, Ink.BLUE, 0.46, holes)
    b.ink(Ink.AMBER) { val sign = at(-3.6, -7.6, 3.6, -6.9); Grid.each { x, y -> if (sign[x, y]) b.set(x, y, 0.95) } }
    // the driver's shape and the headlights
    b.ink(Ink.SKY) { if (k > 0.8) { val g = at(-6.6, -3.8, -5.6, -2.0); Grid.each { x, y -> if (g[x, y]) b.set(x, y, 0.35) } } }
    val r = 1.0 + 0.9 * k
    for (s in intArrayOf(-1, 1)) {
        val lx = 12 + shake + s * 6.2 * k
        val ly = cy + 6.2 * k
        b.off(mask { x, y -> hypot(x - lx, y - ly) <= r + 1.0 })
        b.ink(Ink.YELLOW) { b.disc(lx, ly, r, 1.0) }
    }
}

private fun metroS(b: Buf, t: Double) { // carriages with lit windows run under the word
    val off = tk(t, 55.0)
    b.ink(Ink.SKY) {
        for (x in 2..22) {
            val c = Math.floorMod(x + off, 10)
            if (c == 9) continue
            b.put(x, 17, 0.5); b.put(x, 21, 0.6)
            if (c % 3 != 0) { b.put(x, 18, 1.0); b.put(x, 19, 1.0) } else { b.put(x, 18, 0.3); b.put(x, 19, 0.3) }
            if (c == 2 || c == 7) b.put(x, 22, 0.8)
        }
    }
}

// --- city: a skyscraper from below, its windows run up to the top ----------------------------------------------------------------------------------

private val FLOORS = listOf(22 to 24, 18 to 20, 14 to 16, 11 to 12, 8 to 9, 5 to 6, 3 to 3)

private fun skyscraper(b: Buf, t: Double) {
    // the wall leans away to a flat roof, three windows a floor, smaller and smaller
    fun left(y: Int) = rnd(7.4 - 6.4 * (y - 1) / 23.0)
    val lit = up(t, 60.0, 800.0) * (FLOORS.size + 1)
    b.ink(Ink.SILVER) {
        for (y in 1..24) { b.put(left(y), y, 0.6); b.put(24 - left(y), y, 0.45) }
        for (x in 7..17) b.put(x, 1, 0.8)
    }
    for ((f, rows) in FLOORS.withIndex()) {
        val from = left(rows.first) + 2
        val side = (24 - 2 * from + 1 - 2) / 3 // the outer two; the middle one takes what is left
        for (y in rows.first..rows.second) for (x in from..24 - from) {
            val k = x - from
            val back = 24 - from - x
            if (k == side || back == side) continue
            val dark = f == 1 && k < side || f == 3 && back < side || f == 4 && k > side && back > side
            b.ink(if (f % 2 == 0) Ink.YELLOW else Ink.AMBER) { b.put(x, y, if (f >= lit) 0.13 else if (dark) 0.2 else 1.0 - 0.3 * k / 20) }
        }
    }
    // a light on the roof blinks when the windows have got there
    b.ink(Ink.RED) { if (t > 800 && (t - 800) % 420 < 240) for (x in 11..13) b.put(x, 0, 1.0) }
}

private fun skyscraperS(b: Buf, t: Double) { // a row of towers under the word, light climbs each
    for ((i, h) in intArrayOf(4, 6, 4, 5).withIndex()) {
        val x = 5 + i * 4
        val k = Math.floorMod(tk(t, 130.0) + i * 3, 10)
        b.ink(Ink.YELLOW) { for (y in 0 until h) for (d in 0..2) b.put(x + d, 22 - y, if (d != 1 && y % 2 == 1 && y <= k) 1.0 else 0.32) }
    }
}

// --- city: a zebra crossing, people cross -------------------------------------------------------------------------------------------------

private val STRIDE = listOf("..###..", "..###..", "..###..", ".......", ".#####.", "#.###.#", "#.###.#", "..###..", "..###..", ".##.##.", "##...##", "#.....#")
private val PASS = listOf("..###..", "..###..", "..###..", ".......", ".#####.", ".#####.", ".#####.", "..###..", "..###..", "..###..", "..#.#..", "..#.#..")

private fun zebra(b: Buf, t: Double) {
    // the stripes fan out towards us
    b.ink(Ink.SILVER) {
        Grid.each { x, y -> if (y >= 16) { val u = (x - 12) / (0.62 + 0.055 * (y - 16)) + 1.5; if (u - 5 * floor(u / 5) < 3) b.put(x, y, 0.6) } }
    }
    fun walker(x: Double, y: Int, rgb: Int, v: Double) {
        val rows = if (tk(t + y * 60, 140.0) % 2 == 0) STRIDE else PASS
        val m = part(rows, "#", rnd(x), y)
        b.off(wide(m))
        b.ink(rgb) { for (i in m.m.indices) if (m.m[i]) b.set(i % Grid.N, i / Grid.N, v) }
    }
    walker(19 - t / 90, 4, Ink.SKY, 0.65)
    walker(1 + t / 80, 7, Ink.RED, 1.0)
    walker(-11 + t / 80, 7, Ink.YELLOW, 1.0)
}

private fun zebraS(b: Buf, t: Double) { // a little one walks over the stripes under the word
    b.ink(Ink.SILVER) { for (x in 3..21) if (x % 4 != 2) for (y in 22..23) b.put(x, y, 0.5) }
    val x = rnd(3 + (t / 90) % 19)
    val s = tk(t, 120.0) % 2
    b.ink(Ink.YELLOW) { b.put(x, 17, 1.0); b.put(x + 1, 17, 1.0); b.put(x, 18, 1.0); b.put(x + 1, 18, 1.0) }
    b.ink(Ink.RED) { for (d in 0..1) b.put(x + d, 19, 0.9); b.put(x - s, 20, 0.9); b.put(x + 1 + s, 20, 0.9) }
}
