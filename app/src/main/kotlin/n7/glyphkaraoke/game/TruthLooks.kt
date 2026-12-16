package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/** Looks of truth (16.12.2026). */
internal val TRUTH_LOOKS: List<Look> = listOf(
    Look(Pic.TRUTH, 0, "клян* обещ* слов* верь верю swear* promise* believe*", ::oathS, ::oath),
    Look(Pic.TRUTH, 1, "суд* закон* реш* право judge* law right* court", ::gavelS, ::gavel),
    Look(Pic.TRUTH, 2, "глубин* холод* лед море deep* ice cold sea", ::icebergS, ::iceberg),
    Look(Pic.TRUTH, 3, "новост* газет* пиш* люд* мир* news paper* people", ::newspaperS, ::newspaper),
    Look(Pic.TRUTH, 4, "да знаю ответ* провер* yes know answer* check*", ::tickS, ::tick),
    Look(Pic.TRUTH, 5, "люб* сердц* душ* честн* love* heart* soul honest*", ::handHeartS, ::handHeart),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** A thing in front: a dark edge a cell wide round it, then its shaded body. */
private fun Buf.front(m: Mask, rgb: Int, v: Double) {
    off(wide(m))
    ink(rgb) { shade(m, v, over = true) }
}

/** The cells of [rows] whose letter is in [ch], at ([x0], [y0]). */
private fun part(rows: List<String>, ch: String, x0: Int, y0: Int) = mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') in ch }

/** A picture drawn by hand in letters, over what is there: [p] gives each letter its colour and light, the rest is see-through. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, vararg p: Pair<Char, Pair<Int, Double>>) {
    for (r in rows.indices) for (k in rows[r].indices) {
        val (rgb, v) = p.firstOrNull { it.first == rows[r][k] }?.second ?: continue
        ink(rgb) { set(x0 + k, y0 + r, v) }
    }
}

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

// --- truth: an oath, one hand raised, the other on a thick book --------------------------------------------------------------------

private val RAISED = listOf(
    "...#......",
    ".#.#o#....",
    ".#o#o#....",
    ".#o#o#o#..",
    ".#o#o#o#..",
    ".#o#o#o#..",
    ".#######.#",
    ".#######.#",
    ".#########",
    ".########.",
    "..######..",
    "..#####...",
    "..wwwww...",
    ".JJJJJJJ..",
    ".JJJJJJJ..",
    ".JJJJJJJ..",
    ".JJJJJJJ..",
    ".JJJJJJJ..",
    ".JJJJJJJ..",
)
private val LAID = listOf(
    "..........JJJ",
    "........wJJJJ",
    "......##wJJJJ",
    "...#####wJJJ.",
    ".########wJ..",
    "#########w...",
    "##o###o#.....",
)
private val THICK_BOOK = listOf(
    ".ccccccccccc",
    "cxxxxxxxxxx.",
    "cpppppppppp.",
    "cqqqqqqqqqq.",
    "cpppppppppp.",
    "cxxxxxxxxxx.",
    ".ccccccccccc",
)

private fun oath(b: Buf, t: Double) {
    val glow = up(t, 620.0, 420.0)
    // a soft ring of light goes out when it is sworn
    if (glow > 0) b.ink(Ink.YELLOW) { b.ring(12.0, 12.0, 6.0 + 6.5 * glow, 1.6, 0.5 - 0.22 * glow) }
    val rise = rnd(5 * (1 - ease(up(t, 0.0, 300.0))))
    val down = rnd(-4 * (1 - ease(up(t, 180.0, 260.0))))
    val skin = arrayOf('#' to (Ink.SKIN to 0.95), 'o' to (Ink.SKIN to 0.25), 'w' to (Ink.WHITE to 1.0), 'J' to (Ink.BLUE to 0.36))
    b.off(wide(part(RAISED, "#owJ", 1, 3 + rise)))
    b.art(RAISED, 1, 3 + rise, *skin)
    b.off(wide(part(THICK_BOOK, "cxpq", 10, 14)))
    val lit = if (glow > 0) 1.0 else 0.6
    b.art(THICK_BOOK, 10, 14, 'c' to (Ink.RED to 0.72), 'p' to (Ink.CREAM to lit), 'q' to (Ink.CREAM to lit * 0.45), 'x' to (Ink.CREAM to 0.0))
    val laid = wide(part(LAID, "#owJ", 11, 7 + down))
    b.off(mask { x, y -> laid[x, y] && y < 14 && x > 9 })
    b.art(LAID, 11, 7 + down, *skin)
}

private val PALM_S = listOf("#.#.#..", "#.#.#..", "#####.#", "######.", ".####..", ".JJJ...")

private fun oathS(b: Buf, t: Double) { // a hand goes up beside a book under the word, the pages light up
    val u = t % 1500
    val rise = rnd(5 * (1 - ease(up(u, 0.0, 350.0)) + ease(up(u, 1250.0, 250.0))))
    b.art(PALM_S, 5, 17 + rise, '#' to (Ink.SKIN to 1.0), 'J' to (Ink.BLUE to 0.6))
    val on = u in 450.0..1250.0
    b.art(listOf(".cccccccc", "cppppppp.", "cppppppp.", ".cccccccc"), 13, 19, 'c' to (Ink.RED to 0.75), 'p' to (Ink.CREAM to if (on) 1.0 else 0.25))
}

// --- truth: a judge's gavel bangs twice on its block -------------------------------------------------------------------------------

private fun gavel(b: Buf, t: Double) {
    // up, bang, up a little, bang, then it lies
    val a = when {
        t < 300 -> 0.40
        t < 400 -> 0.40 * (1 - up(t, 300.0, 100.0).let { it * it })
        t < 480 -> 0.0
        t < 760 -> 0.34 * sin(up(t, 480.0, 280.0) * PI / 2)
        t < 860 -> 0.34 * (1 - up(t, 760.0, 100.0).let { it * it })
        else -> 0.0
    }
    val hit = doubleArrayOf(400.0, 860.0).firstOrNull { t - it in 0.0..260.0 }
    val jump = if (hit != null && t - hit in 60.0..150.0) -1 else 0
    val px = 23.5
    val py = 12.0
    fun piece(fn: (u: Double, v: Double) -> Boolean) = turned(px, py, a) { u, v -> fn(u + 15.2, v) }
    val handle = piece { u, v -> u in 3.0..12.5 && abs(v) <= 1.05 || u in 12.5..16.0 && abs(v) <= 1.7 }
    b.ink(Ink.AMBER) { Grid.each { x, y -> if (handle[x, y]) b.set(x, y, if (handle[x, y - 1]) 0.5 else 0.8) } }
    val head = piece { u, v -> abs(v) <= 6.2 && abs(u) <= (if (abs(v) > 4.4) 4.6 else 3.5) }
    b.off(wide(head))
    val caps = piece { u, v -> abs(v) in 4.4..6.2 && abs(u) <= 4.6 }
    val body = piece { u, v -> abs(v) <= 3.4 && abs(u) <= 3.5 }
    val band = piece { u, v -> abs(v) <= 0.6 && abs(u) <= 3.5 }
    b.ink(Ink.BROWN) { Grid.each { x, y -> if (body[x, y]) b.set(x, y, if (body[x - 2, y]) 0.45 else 0.7) } }
    b.ink(Ink.BROWN) { Grid.each { x, y -> if (caps[x, y]) b.set(x, y, 1.0) } }
    b.ink(Ink.YELLOW) { Grid.each { x, y -> if (band[x, y]) b.set(x, y, 1.0) } }
    // the round block on its foot
    b.ink(Ink.AMBER) {
        for (x in 3..14) { b.set(x, 20 + jump, 0.9); b.set(x, 21 + jump, 0.45) }
        for (x in 5..12) b.set(x, 22 + jump, 0.45)
    }
    if (hit != null) b.ink(Ink.WHITE) { // short shock lines
        val k = 2.0 * up(t, hit, 260.0)
        b.line(2, 17 - rnd(k) / 2, 0, 15 - rnd(k) / 2, 1.0)
        b.line(15 + rnd(k), 17, 17 + rnd(k), 15, 1.0)
        b.line(16 + rnd(k), 19, 19 + rnd(k), 19, 1.0)
    }
}

private fun gavelS(b: Buf, t: Double) { // a little gavel knocks under the word
    val down = t % 560 > 300
    val hit = t % 560 in 300.0..420.0
    val y = if (down) 18 else 17
    b.ink(Ink.BROWN) { for (yy in y..y + 3) for (x in 7..9) b.put(x, yy, if (yy == y || yy == y + 3) 1.0 else 0.6) }
    b.ink(Ink.AMBER) { for (x in 10..18) b.put(x, y + 1 - (if (down) 0 else (x - 14) / -5), 0.95) }
    b.ink(Ink.BROWN) { for (x in 5..11) b.put(x, 22, 1.0); for (x in 7..10) b.put(x, 23, 0.5) }
    if (hit) b.ink(Ink.WHITE) { b.put(5, 20, 1.0); b.put(4, 19, 1.0); b.put(11, 20, 1.0); b.put(12, 21, 1.0) }
}

// --- truth: an iceberg, all of it --------------------------------------------------------------------------------------------------------

private val BERG = listOf( // three lights: A the sunny faces, B the side, C the shadow
    "...........A...........",
    "..........AAB..........",
    "......A..AAABB.........",
    ".....AAB.AAABBB........",
    "....AAABBAAABBBC.......",
    "...AAAABBBAABBBCC......",
    ".......................",
    "....AAAAxBBBBxCCC......",
    "...AAAAAxBBBBBxCCCC....",
    "..AAAAAAxBBBBBxCCCCC...",
    "..xxAAAAxBBBBBxCCCCCC..",
    "..BBxxAAxBBBBBxCCCCCC..",
    "..BBBBxxAxBBBxCCCCxx...",
    "...BBBBBxxBBBxCCxxAA...",
    "...BBBBBBxxxxxxxAAAA...",
    "....BBBBBxAAABxAAAA....",
    ".....BBBBxAAABxAAA.....",
    "......BBBxAAABxAA......",
    ".......BBxAABBxA.......",
    "........BxAABx.........",
    "..........AB...........",
)

private fun iceberg(b: Buf, t: Double) {
    val bob = if (sin(t / 280) > 0.3) 1 else 0
    val deep = -1 + 18 * ease(up(t, 480.0, 620.0)) // how far down the light has come
    for (r in BERG.indices) for (k in BERG[r].indices) {
        val v = when (BERG[r][k]) { 'A' -> 1.0; 'B' -> 0.62; 'C' -> 0.38; else -> continue }
        val y = 1 + r + bob
        if (r < 6) b.ink(Ink.WHITE) { b.put(1 + k, y, v) }
        else {
            val edge = deep - (r - 6)
            b.ink(if (edge in 0.0..1.6) Ink.WHITE else Ink.CYAN) { b.put(1 + k, y, if (edge < 0) 0.13 else if (edge < 1.6 && deep < 16) 1.0 else v * 0.85) }
        }
    }
    // the water line, broken by the ice
    for (x in 0..24) b.ink(Ink.BLUE) { b.set(x, 7 + bob, if ((x + tk(t, 160.0)) % 6 < 4) 0.8 else 0.3) }
}

private val TIP_S = listOf(".....A.......", "....AAB......", "..A.AABB.....", ".AABAABBB....", "AAABBAABBC...")
private val DEEP_S = listOf("AAAAxBBBBxCCCCC", ".BBxAAABBxCCCC.", "..BBBxAABxCCC..", "....BBxABxC....", "......xAx......")

private fun icebergS(b: Buf, t: Double) { // the word is the water line: the tip over it, the rest under it lights up
    b.art(TIP_S, 6, 2, 'A' to (Ink.WHITE to 1.0), 'B' to (Ink.WHITE to 0.6), 'C' to (Ink.WHITE to 0.4))
    val deep = (t % 1400) / 200
    for (r in DEEP_S.indices) for (k in DEEP_S[r].indices) {
        val v = when (DEEP_S[r][k]) { 'A' -> 1.0; 'B' -> 0.65; 'C' -> 0.45; else -> continue }
        b.ink(Ink.CYAN) { b.put(5 + k, 18 + r, if (r < deep) v else 0.15) }
    }
}

// --- truth: a newspaper spins in ------------------------------------------------------------------------------------------------------------

private val PAGE = listOf( // 17 x 21
    "ppppppppppppppppp",
    "pxxxxxxxxxxxxxxxp",
    "pxwwxwwwxwxwwwwxp",
    "pxwwxwwwxwxwwwwxp",
    "pxxxxxxxxxxxxxxxp",
    "ppppppppppppppppp",
    "pxxxxxxxxxpxxxxxp",
    "pxxhhxhhxxppppppp",
    "pxhhhhhhhxpxxxxxp",
    "pxhhhhhhhxppppppp",
    "pxxhhhhhxxpxxxxxp",
    "pxxxhhhxxxppppppp",
    "pxxxxhxxxxpxxxxpp",
    "pxxxxxxxxxppppppp",
    "ppppppppppppppppp",
    "pxxxxxxxpxxxxxxxp",
    "ppppppppppppppppp",
    "pxxxxxxxpxxxxxxxp",
    "ppppppppppppppppp",
    "pxxxxxxppxxxxxppp",
    "ppppppppppppppppp",
)

private fun newspaper(b: Buf, t: Double) {
    val q = up(t, 0.0, 430.0)
    val size = if (t < 430) 0.22 + 0.78 * q else 1.0
    val a = 2 * PI * 1.5 * (1 - q) * (1 - q)
    val shake = if (t in 430.0..530.0) 1 else 0 // it lands
    val c = cos(a)
    val s = sin(a)
    val beat = t in 820.0..960.0 || t in 1260.0..1400.0
    val gleam = (t - 900) / 14 // a light runs over the page
    Grid.each { x, y ->
        val dx = (x - 12.0) / size
        val dy = (y - 12.0 - shake) / size
        val u = rnd(8 + dx * c + dy * s)
        val v = rnd(10 - dx * s + dy * c)
        when (PAGE.getOrNull(v)?.getOrNull(u)) {
            'p' -> b.ink(Ink.CREAM) { b.set(x, y, if (u == 0 || v == 0) 0.8 else if (abs(u + v - gleam) < 1.6) 0.85 else 0.55) }
            'w' -> b.ink(Ink.WHITE) { b.set(x, y, 1.0) }
            'h' -> b.ink(Ink.RED) { b.set(x, y, if (beat) 1.0 else 0.72) }
            else -> {}
        }
    }
}

private val PAGE_S = listOf("ppppppppppppp", "pxxxxxxxxxxxp", "ppppppppppppp", "pxhxhxpxxxxxp", "pxhhhxppppppp", "pxxhxxpxxxxpp")

private fun newspaperS(b: Buf, t: Double) { // a little paper under the word turns round and shows its front page
    val u = t % 1500
    val k = if (u < 500) abs(cos(u / 500 * PI * 1.5 + PI / 2)) else 1.0
    if (k < 0.12) { b.ink(Ink.CREAM) { for (y in 17..22) b.put(12, y, 0.9) }; return }
    for (y in 17..22) for (x in 6..18) {
        val col = rnd(6 + (x - 12) / k)
        when (PAGE_S[y - 17].getOrNull(col)) {
            'p' -> b.ink(Ink.CREAM) { b.put(x, y, 0.7) }
            'h' -> b.ink(Ink.RED) { b.put(x, y, if (tk(t, 250.0) % 2 == 0) 1.0 else 0.7) }
            else -> {}
        }
    }
}

// --- truth: a pencil ticks the box --------------------------------------------------------------------------------------------------------------

private fun tick(b: Buf, t: Double) {
    // the form: three lines, each with its box
    b.ink(Ink.CREAM) {
        Grid.each { x, y -> if (x in 3..21 && y in 2..22) if (x == 3 || x == 21 || y == 2 || y == 22) b.put(x, y, 0.55) }
        for (r in 0..2) {
            val y0 = intArrayOf(4, 10, 17)[r]
            for (i in 0..3) if (r != 1 || t < 620) for ((x, y) in listOf(5 + i to y0, 5 + i to y0 + 3, 5 to y0 + i, 8 to y0 + i)) b.set(x, y, 0.8)
            for (x in 12..(if (r == 1) 17 else 19)) b.set(x, y0 + 1, 0.5)
            for (x in 12..(if (r == 1) 19 else 16)) b.set(x, y0 + 3, 0.5)
        }
    }
    // the tick, drawn from the left down and up to the right
    val q = ease(up(t, 380.0, 140.0)) * 0.32 + ease(up(t, 560.0, 220.0)) * 0.68
    val bx = 8.6
    val by = 14.3
    fun at(u: Double) = if (u < 0.32) (4.4 + (bx - 4.4) * u / 0.32) to (10.4 + (by - 10.4) * u / 0.32) else (bx + (18.6 - bx) * (u - 0.32) / 0.68) to (by + (3.9 - by) * (u - 0.32) / 0.68)
    val (px, py) = at(q)
    if (q > 0) {
        val m = Mask()
        for (i in 0..40) { val (x, y) = at(q * i / 40); m.circle(x, y, 1.65) }
        b.off(wide(m))
        b.ink(Ink.GREEN) { Grid.each { x, y -> if (m[x, y]) b.set(x, y, 1.0) } }
    }
    // the pencil stands on its point, then lifts off
    val away = 22 * ease(up(t, 840.0, 300.0))
    if (away < 21) {
        val a = -0.95
        val ox = px + away * 0.75
        val oy = py - away * 0.9
        val body = turned(ox, oy, a) { u, v -> u >= 0 && u <= 15 && abs(v) <= 0.4 + u * 0.5 && abs(v) <= 2.1 }
        b.off(wide(body))
        Grid.each { x, y ->
            if (!body[x, y]) return@each
            val u = (x - ox) * cos(a) + (y - oy) * sin(a)
            val v = -(x - ox) * sin(a) + (y - oy) * cos(a)
            when {
                u < 4.0 -> b.ink(Ink.CREAM) { b.set(x, y, 1.0) }
                u < 5.2 || u in 11.0..12.2 -> {}
                u < 11.0 -> b.ink(Ink.AMBER) { b.set(x, y, if (abs(v) < 0.75) 0.9 else 0.45) }
                else -> b.ink(Ink.PINK) { b.set(x, y, 1.0) }
            }
        }
        b.ink(Ink.GREEN) { b.set(rnd(ox), rnd(oy), 1.0) }
    }
    if (t in 1180.0..1480.0) b.ink(Ink.WHITE) { b.plus(19, 4, 1.0) } // it shines
}

private fun tickS(b: Buf, t: Double) { // a box under the word gets its tick
    val u = t % 1200
    b.ink(Ink.CREAM) {
        for (i in 0..5) { b.put(6, 17 + i, 0.6); b.put(11, 17 + i, 0.6); b.put(6 + i, 17, 0.6); b.put(6 + i, 22, 0.6) }
        for (x in 14..19) b.put(x, 18, 0.5)
        for (x in 14..17) b.put(x, 21, 0.5)
    }
    val path = listOf(7 to 19, 8 to 20, 9 to 21, 10 to 20, 11 to 19, 12 to 18, 13 to 17)
    b.ink(Ink.GREEN) { for (i in 0 until rnd(path.size * up(u, 150.0, 350.0))) { val (x, y) = path[i]; b.set(x, y, 1.0); if (y > 17) b.set(x, y - 1, 1.0) } }
}

// --- truth: a hand on the heart ------------------------------------------------------------------------------------------------------------

private fun heartAt(cx: Double, cy: Double, s: Double) = mask { x, y ->
    val px = (x - cx) / s
    val py = -(y - cy) / s
    val k = px * px + py * py - 1
    k * k * k - px * px * py * py * py <= 0
}

private val ON_HEART = listOf( // the back of a hand, fingers to the left, its cuff and sleeve
    ".......###.......",
    ".......####......",
    "..###########wJJJ",
    "...ooooo#####wJJJ",
    "#############wJJJ",
    ".oooooooo####wJJJ",
    "#############wJJJ",
    "..oooooo#####wJJJ",
    "...##########wJJJ",
)

private fun handHeart(b: Buf, t: Double) {
    val beat = doubleArrayOf(560.0, 900.0, 1240.0).any { t - it in 0.0..140.0 }
    val warm = up(t, 420.0, 200.0) // under the hand it lights up
    val heart = heartAt(12.0, 13.0, if (beat) 10.0 else 9.2)
    b.ink(Ink.RED) {
        Grid.each { x, y ->
            if (!heart[x, y]) return@each
            val rim = !heart[x - 1, y] || !heart[x + 1, y] || !heart[x, y - 1] || !heart[x, y + 1]
            b.set(x, y, if (rim) 0.6 + 0.4 * warm else if (beat) 0.6 else 0.22 + 0.16 * warm)
        }
    }
    val x0 = 8 + rnd(17 * (1 - ease(up(t, 60.0, 340.0))))
    val y0 = 9
    b.off(wide(part(ON_HEART, "#owJ", x0, y0)))
    b.art(ON_HEART, x0, y0, '#' to (Ink.SKIN to 1.0), 'o' to (Ink.SKIN to 0.0), 'w' to (Ink.WHITE to 0.6), 'J' to (Ink.BLUE to 0.36))
}

private val HEART_S = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")

private fun handHeartS(b: Buf, t: Double) { // over the word a hand is laid on a beating heart
    val u = t % 1500
    val away = rnd(6 * (1 - ease(up(u, 100.0, 300.0)) + ease(up(u, 1250.0, 250.0))))
    val beat = u in 480.0..620.0 || u in 840.0..980.0
    b.ink(Ink.RED) { b.sprite(HEART_S, 8, 1, if (beat) 1.0 else 0.55) }
    val hand = listOf("..##..", "#####w", ".####w", "#####w")
    b.off(wide(part(hand, "#w", 12 + away, 3)).let { m -> mask { x, y -> m[x, y] && y < 8 } })
    b.art(hand, 12 + away, 3, '#' to (Ink.SKIN to 1.0), 'w' to (Ink.BLUE to 0.6))
}
