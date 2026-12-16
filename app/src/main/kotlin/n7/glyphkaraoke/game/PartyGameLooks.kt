package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/** Looks of games, presents, luck, films and code (16.12.2026). */
internal val PARTY_GAME_LOOKS: List<Look> = listOf(
    Look(Pic.GAME, 3, "автомат* аркад* монет* экран* arcade player* screen score*", ::arcadeS, ::arcade),
    Look(Pic.GAME, 4, "игруш* лови* пойма* хвата* toy* catch grab* claw", ::clawS, ::claw),
    Look(Pic.GAME, 5, "шарик* отскак* бьет* pinball ball bounc* hit", ::pinballS, ::pinball),
    Look(Pic.GAME, 6, "крест* нол* побед* выигра* win* cross* zero* tic", ::oxoS, ::oxo),
    Look(Pic.GAME, 7, "боулинг* шар* кегл* страйк* bowling strike roll* pin*", ::bowlingS, ::bowling),
    Look(Pic.GIFT, 3, "конфет* сладк* бей удар* candy sweet* hit party", ::pinataS, ::pinata),
    Look(Pic.GIFT, 4, "рожден* дуд* гост* шум* birthday happy blow* loud", ::hornS, ::horn),
    Look(Pic.GIFT, 5, "рождеств* новый новогод* камин* мороз* christmas santa stocking* winter", ::stockingS, ::stocking),
    Look(Pic.GIFT, 6, "шарик* шары клоун* собак* balloon* clown dog* kid*", ::balloonDogS, ::balloonDog),
    Look(Pic.GIFT, 7, "яйц* шоколад* игрушк* внутри egg* chocolate toy* inside", ::chocoEggS, ::chocoEgg),
    Look(Pic.DICE, 2, "рулетк* казино ставк* крут* roulette casino bet* spin*", ::rouletteS, ::roulette),
    Look(Pic.DICE, 3, "карт* туз* покер* колод* козыр* card* ace* poker deck", ::cardsS, ::cards),
    Look(Pic.DICE, 4, "подков* счаст* везет повез* дом horseshoe luck* home", ::horseshoeS, ::horseshoe),
    Look(Pic.DICE, 5, "колес* фортун* судьб* приз* wheel fortune fate prize*", ::fortuneS, ::fortune),
    Look(Pic.MOVIE, 2, "лун* ракет* космос* стар* moon rocket* space old", ::moonShotS, ::moonShot),
    Look(Pic.MOVIE, 3, "экран* плен* луч* крут* screen* reel* light* roll*", ::projectorS, ::projector),
    Look(Pic.MOVIE, 4, "оскар* наград* звезд* роль oscar* award* star* role", ::statuetteS, ::statuette),
    Look(Pic.MOVIE, 5, "начал* снова стоп титр* start* begin* end action", ::leaderS, ::leader),
    Look(Pic.CODE, 2, "компьютер* схем* ток мозг* процессор* computer* chip* brain* digital", ::chipS, ::chip),
    Look(Pic.CODE, 3, "баг* жук* ошибк* глюч* bug* error* glitch* wrong", ::bugS, ::bug),
    Look(Pic.CODE, 4, "скан* ссылк* телефон* пиксел* scan* link* phone* pixel*", ::qrS, ::qr),
    Look(Pic.CODE, 5, "дискет* памят* сохран* данн* save* disk* memory data", ::floppyS, ::floppy),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }
private fun Buf.flat(m: Mask, v: Double) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, v) }

/** A thing in front: a dark edge a cell wide round it, then its shaded body. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** What a letter of a drawing is painted with. */
private class Paint(val ch: Char, val rgb: Int, val v: Double)

/** A drawing of letters at ([x0], [y0]), over what is there; a letter that has no paint is left out. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, vararg paint: Paint) {
    for (r in rows.indices) for (k in rows[r].indices) paint.firstOrNull { it.ch == rows[r][k] }?.let { p -> ink(p.rgb) { set(x0 + k, y0 + r, p.v) } }
}

/** The cells of [rows] whose letter is in [ch], at ([x0], [y0]). */
private fun part(rows: List<String>, ch: String, x0: Int, y0: Int) = mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') in ch }

/** The same, its middle at ([cx], [cy]) and turned by [a]. */
private fun spun(rows: List<String>, ch: String, cx: Double, cy: Double, a: Double): Mask {
    val w = (rows.maxOf { it.length } - 1) / 2.0
    val h = (rows.size - 1) / 2.0
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> (rows.getOrNull(rnd(-(x - cx) * s + (y - cy) * c + h))?.getOrNull(rnd((x - cx) * c + (y - cy) * s + w)) ?: '.') in ch }
}

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

/** Where a thing is at [t] on a way of points (ms, x, y), straight from one to the next. */
private fun way(t: Double, vararg p: DoubleArray): Pair<Double, Double> {
    if (t <= p[0][0]) return p[0][1] to p[0][2]
    for (i in 1 until p.size) if (t < p[i][0]) { val q = up(t, p[i - 1][0], p[i][0] - p[i - 1][0]); return p[i - 1][1] + (p[i][1] - p[i - 1][1]) * q to p[i - 1][2] + (p[i][2] - p[i - 1][2]) * q }
    return p.last()[1] to p.last()[2]
}

private fun at(ms: Double, x: Double, y: Double) = doubleArrayOf(ms, x, y)

// --- game: an arcade cabinet, the invader on its screen is shot -------------------------------------------------------------------

private val INVADER = listOf(
    listOf("..#.....#..", "...#...#...", "..#######..", ".##.###.##.", "###########", "#.#######.#", "#.#.....#.#", "...##.##..."),
    listOf("..#.....#..", "#..#...#..#", "#.#######.#", "###.###.###", "###########", ".#########.", "..#.....#..", ".#.......#."),
)
private val BURST = listOf("#...#...#..", ".#..#..#..#", "..#...#..#.", "##.......##", "..#.....#..", ".#..#.#..#.", "#...#..#..#", "....#......")

private fun arcade(b: Buf, t: Double) {
    val k = tk(t, 210.0)
    val hit = t in 780.0..980.0
    // the sign on top, its bulbs run; the walls; the body with its coin slots
    b.ink(Ink.AMBER) { for (y in 1..3) for (x in 4..20) b.put(x, y, if (y == 2 && Math.floorMod(x + tk(t, 100.0), 3) == 0) 0.1 else 0.85) }
    b.ink(Ink.VIOLET) {
        b.shade(Mask().rect(2, 5, 3, 13).rect(21, 5, 22, 13), 0.5)
        b.shade(Mask().rect(4, 20, 20, 23), 0.34, Mask().rect(9, 21, 10, 22).rect(14, 21, 15, 22))
    }
    b.ink(Ink.YELLOW) { for (x in intArrayOf(9, 14)) b.put(x, 21, 0.8) }
    // the panel: a stick that is pulled about and three buttons
    val stick = intArrayOf(0, 1, 0, -1)[Math.floorMod(k, 4)]
    val well = Mask().rect(4, 16, 8, 17)
    for (i in 0..2) well.rect(12 + i * 3, 16, 13 + i * 3, 17)
    b.ink(Ink.VIOLET) { b.shade(Mask().rect(1, 15, 23, 18).cut(well), 0.62, well) }
    b.ink(Ink.RED) { for (x in 5..7) for (y in 15..17) b.set(x + stick, y, if (x == 5 && y == 15) 1.0 else 0.9) }
    b.ink(Ink.CYAN) { for (i in 0..2) for (x in 0..1) for (y in 16..17) b.set(12 + i * 3 + x, y, if (t in 640.0..760.0 && i == 0 || k % 3 == i) 1.0 else 0.2) }
    // the screen
    val dx = if (t < 780) intArrayOf(-1, 0, 1, 0)[Math.floorMod(k, 4)] else 0
    val drop = if (t > 980) rnd(-9 * (1 - up(t, 980.0, 200.0))) else 0
    if (hit) b.ink(Ink.WHITE) { b.sprite(BURST, 7, 5, 1.0) }
    else b.ink(Ink.LIME) { for ((r, row) in INVADER[Math.floorMod(k, 2)].withIndex()) for (x in row.indices) if (row[x] == '#' && r + drop >= 0) b.put(7 + x + dx, 5 + r + drop, 1.0) }
    if (t in 640.0..780.0) b.ink(Ink.WHITE) { for (y in 0..1) b.put(12, 13 - tk(t - 640, 35.0) / 2 + y, 1.0) }
}

private fun arcadeS(b: Buf, t: Double) { // a stick is pulled left and right under the word, a button lights
    val k = intArrayOf(-1, 0, 1, 0)[tk(t, 170.0) % 4]
    b.ink(Ink.VIOLET) { for (x in 4..20) b.put(x, 22, 0.6); for (x in 7..17) b.put(x, 23, 0.4) }
    b.ink(Ink.SILVER) { b.put(8, 21, 0.8); b.put(8 + k, 20, 0.8) }
    b.ink(Ink.RED) { for (x in 7..9) for (y in 17..19) b.put(x + k * 2, y, 1.0) }
    b.ink(Ink.CYAN) { for (i in 0..1) for (x in 14..15) for (y in 20..21) b.put(x + i * 3, y, if ((tk(t, 170.0) + i) % 2 == 0) 1.0 else 0.35) }
}

// --- game: the claw comes down and lifts a teddy bear ---

private val TEDDY = listOf(
    "##.......##", "###.###.###", ".#########.", "###########", "##o#####o##", "##o#####o##", "####mmm####", ".##mmomm##.", "..#mmmmm#..",
    "...........", ".#########.", "##.#####.##", "##.#####.##", "...#####...", "..###.###..",
)

private fun claw(b: Buf, t: Double) {
    val down = ease(up(t, 120.0, 380.0))
    val shut = ease(up(t, 520.0, 130.0))
    val lift = ease(up(t, 720.0, 420.0))
    val swing = if (t > 1180) rnd(1.0 * sin((t - 1180) / 120)) else 0
    val hy = rnd(1 + 6 * down - 5 * lift)
    val by = rnd(10.0 - 5 * lift)
    b.ink(Ink.BROWN) { b.shade(part(TEDDY, "#", 7 + swing, by), 0.6, part(TEDDY, "om", 7 + swing, by)) }
    b.art(TEDDY, 7 + swing, by, Paint('m', Ink.CREAM, 1.0))
    // the other toys lie in front of it
    for ((i, p) in listOf(Triple(3.2, 19.0, 2.6), Triple(20.8, 19.0, 2.6), Triple(8.4, 22.4, 2.7), Triple(15.6, 22.4, 2.7)).withIndex()) {
        b.front(Mask().circle(p.first, p.second, p.third), intArrayOf(Ink.PINK, Ink.CYAN, Ink.LIME, Ink.VIOLET)[i], 0.36)
    }
    // the claw: a rope, a hub, two bent arms with hooks
    val o = 10.0 - 2.6 * shut
    val arms = Mask().rect(10 + swing, hy, 14 + swing, hy + 1)
    for (s in intArrayOf(-1, 1)) {
        val x = 12.0 + swing
        arms.seg(x + s * 2, hy + 1.0, x + s * (o + 0.6), hy + 2.0 + 2 * (1 - shut), 1.3)
        arms.seg(x + s * (o + 0.6), hy + 2.0 + 2 * (1 - shut), x + s * (o + 0.6), hy + 8.0, 1.3)
        arms.seg(x + s * (o + 0.6), hy + 8.0, x + s * (o - 2), hy + 12.0, 1.3)
    }
    b.ink(Ink.SILVER) { b.flat(arms, 1.0); for (y in 0 until hy) b.set(12 + swing, y, 0.8) }
}

private fun clawS(b: Buf, t: Double) { // a little claw comes down over the word, shuts on a sweet and lifts it
    val u = (t % 1300) / 1300
    val y = rnd(2.4 * sin(u * PI))
    val shut = u > 0.5
    b.ink(Ink.SILVER) {
        for (r in 0..y) b.put(12, r, 0.8)
        for (x in 10..14) b.put(x, y, 1.0)
        val o = if (shut) 3 else 5
        for (s in intArrayOf(-1, 1)) { b.put(12 + s * 3, y + 1, 1.0); b.put(12 + s * 4, y + 2, 1.0); b.put(12 + s * (if (shut) 4 else 5), y + 3, 1.0); b.put(12 + s * o, y + 4, 1.0) }
    }
    b.ink(Ink.PINK) { b.sprite(listOf(".#.", "###", ".#."), 11, if (shut) y + 2 else 5, 1.0) }
}

// --- game: pinball, the flippers knock the ball into the bumpers ---

private fun pinball(b: Buf, t: Double) {
    val bumpers = listOf(Triple(12.0, 3.6, 3.5), Triple(5.0, 10.4, 3.5), Triple(19.0, 10.4, 3.5))
    val hits = listOf(doubleArrayOf(600.0, 1620.0), doubleArrayOf(820.0), doubleArrayOf(1380.0))
    val (bx, by) = way(t, at(0.0, 13.6, 8.6), at(330.0, 8.6, 17.0), at(600.0, 11.6, 8.8), at(820.0, 9.8, 11.4), at(1100.0, 15.4, 17.0), at(1380.0, 14.0, 11.0), at(1620.0, 12.0, 8.8), at(1800.0, 12.0, 13.0))
    for ((i, c) in bumpers.withIndex()) {
        val age = hits[i].map { t - it }.firstOrNull { it in 0.0..220.0 }
        b.ink(intArrayOf(Ink.YELLOW, Ink.PINK, Ink.CYAN)[i]) {
            Grid.each { x, y ->
                val r = hypot(x - c.first, y - c.second)
                if (r <= c.third) b.put(x, y, if (age != null) (if (r > 2.2 || r < 1.2) 1.0 else 0.45) else if (r > 2.2) 0.5 else if (r < 1.2) 0.8 else 0.0)
                else if (age != null && abs(r - c.third - 1 - age / 130) < 0.5) b.put(x, y, 0.6)
            }
        }
    }
    b.ink(Ink.VIOLET) { for (s in intArrayOf(-1, 1)) b.line(12 + s * 10, 16, 12 + s * 9, 18, 0.45) }
    for (s in intArrayOf(-1, 1)) { // a flipper: fat at its pin, thin at the tip
        val snap = if (s < 0) (t in 310.0..480.0) else (t in 1080.0..1250.0)
        val tip = if (snap) 15.4 else 22.4
        val px = 12.0 + s * 7.4
        val m = mask { x, y ->
            val q = clamp(((x - px) * (-s * 5.8) + (y - 19.0) * (tip - 19.0)) / (5.8 * 5.8 + (tip - 19.0) * (tip - 19.0)), 0.0, 1.0)
            hypot(x - (px - s * 5.8 * q), y - (19.0 + (tip - 19.0) * q)) <= 2.1 - 1.3 * q
        }
        b.ink(Ink.RED) { b.flat(m, if (snap) 1.0 else 0.75) }
        b.set(rnd(px), 19, 0.0)
    }
    val (ox, oy) = way(t - 60, at(0.0, 13.6, 8.6), at(330.0, 8.6, 17.0), at(600.0, 11.6, 8.8), at(820.0, 9.8, 11.4), at(1100.0, 15.4, 17.0), at(1380.0, 14.0, 11.0), at(1620.0, 12.0, 8.8), at(1800.0, 12.0, 13.0))
    b.ink(Ink.WHITE) { b.disc(ox, oy, 0.9, 0.35); b.disc(bx, by, 1.5, 1.0) }
}

private fun pinballS(b: Buf, t: Double) { // two little flippers under the word toss a ball by turns
    val u = (t % 1100) / 1100
    val left = u < 0.5
    val q = (u * 2) % 1.0
    for (s in intArrayOf(-1, 1)) {
        val snap = q < 0.25 && (s < 0) == left
        b.ink(Ink.RED) { for (i in 0..5) for (w in 0..(if (i < 3) 1 else 0)) b.put(12 + s * (8 - i), 20 + w + (if (snap) -(i + 1) / 2 else (i + 1) / 2), 0.9) }
    }
    val x = rnd(if (left) 8 + 8 * q else 16 - 8 * q)
    val y = 18 + rnd(1.4 * (2 * q - 1) * (2 * q - 1)) - 1
    b.ink(Ink.WHITE) { for (dx in 0..1) for (dy in 0..1) b.put(x + dx, y + dy, 1.0) }
}

// --- game: noughts and crosses, three in a row are struck out ---

private val CROSS = listOf("#...#", "##.##", ".###.", "##.##", "#...#")
private val NOUGHT = listOf(".###.", "##.##", "#...#", "##.##", ".###.")

private fun oxo(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (i in 1..23) for (c in intArrayOf(8, 16)) { b.put(c, i, 0.38); b.put(i, c, 0.38) } }
    // column, row, cross?, when
    val moves = listOf(intArrayOf(1, 1, 1, -1), intArrayOf(0, 0, 0, -1), intArrayOf(1, 0, 1, 160), intArrayOf(1, 2, 0, 340), intArrayOf(0, 1, 1, 520), intArrayOf(2, 0, 0, 700), intArrayOf(2, 1, 1, 880))
    val won = t > 1040
    for (m in moves) {
        if (t < m[3]) continue
        val row = m[1] == 1
        val v = if (!won) 1.0 else if (!row) 0.25 else if (tk(t, 130.0) % 2 == 0) 0.45 else 0.65
        // the corner ones stand a cell nearer the middle, for the round edge
        val x = 12 + (m[0] - 1) * (if (row) 8 else 7) - 2
        val y = 12 + (m[1] - 1) * (if (m[0] == 1) 8 else 7) - 2
        b.ink(if (m[2] == 1) Ink.RED else Ink.CYAN) { b.sprite(if (m[2] == 1) CROSS else NOUGHT, x, y, v) }
    }
    if (won) b.ink(Ink.YELLOW) { for (x in 0..rnd(24 * ease(up(t, 1040.0, 200.0)))) b.set(x, 12, 1.0) }
}

private fun oxoS(b: Buf, t: Double) { // a cross, a nought and a cross are set over the word by turns
    val n = tk(t, 220.0) % 5 + 1
    for (i in 0..2) if (n > i) b.ink(if (i == 1) Ink.CYAN else Ink.RED) { b.sprite(if (i == 1) NOUGHT else CROSS, 4 + i * 6, 3, if (n == 5) 0.6 else 1.0) }
}

// --- game: a bowling ball comes in and the pins fly ---

private val PIN = listOf(".###.", ".###.", ".###.", ".rrr.", "..#..", ".###.", "#####", "#####", "#####", "#####", "#####", ".###.", ".###.")

private fun bowling(b: Buf, t: Double) {
    val hit = 600.0
    val q = up(t, hit, 1000.0)
    b.ink(Ink.BROWN) { for (x in 2..22) b.put(x, 22, 0.35) }
    // from the back to the front: where it stands, how far and how high it flies, how it spins
    val pins = listOf(doubleArrayOf(16.0, 10.0, 1.0, 6.0, 3.3), doubleArrayOf(19.6, 15.0, 5.0, 9.0, 2.4), doubleArrayOf(12.6, 15.0, -7.0, 13.0, -2.6))
    for ((i, p) in pins.withIndex()) {
        val x = p[0] + p[2] * ease(q * 1.5)
        val y = p[1] - p[3] * 4 * q * (1 - q) * (if (i == 0) 0.8 else 1.0) - (if (i == 0) 0.0 else 2 * q)
        val body = spun(PIN, "#r", x, y, p[4] * q)
        b.off(wide(body))
        b.ink(Ink.WHITE) { b.shade(body, if (i == 0) 0.5 else 0.9, over = true) }
        b.ink(Ink.RED) { b.flat(spun(PIN, "r", x, y, p[4] * q), 0.35) }
    }
    // the ball, its holes roll with it
    val bx = if (t < hit) -1.5 + 7.5 * up(t, -200.0, hit + 200) else 6 + 7 * ease(up(t, hit, 700.0))
    val ball = mask { x, y -> hypot(x - bx, y - 17.0) <= 4.6 }
    val holes = Mask()
    for ((d, r) in listOf(-0.55 to 2.7, 0.55 to 2.7, 0.0 to 0.6)) holes[rnd(bx + r * cos(bx / 4.6 + d)), rnd(17.0 + r * sin(bx / 4.6 + d))] = true
    b.front(ball, Ink.BLUE, 0.62, holes)
}

private val PIN_S = listOf("###", "###", ".#.", "###", "###", "###")

private fun bowlingS(b: Buf, t: Double) { // a little ball rolls into two pins under the word and they fall over
    val u = (t % 1400) / 1400
    val hit = ease(up(u, 0.45, 0.2))
    b.ink(Ink.WHITE) { for (i in 0..1) { val m = spun(PIN_S, "#", 14.0 + i * 5 + hit, 19.5 + hit, hit * PI / 2); Grid.each { x, y -> if (m[x, y] && y >= 17) b.put(x, y, 0.95) } } }
    b.ink(Ink.BLUE) { b.disc(3 + 8 * clamp(u / 0.45, 0.0, 1.0), 20.0, 1.6, 0.8) }
}

// --- gift: a pinata donkey is hit, sweets fall out ---

/** The donkey: its body, the legs on the far side (f), the dark lines of its paper fringe (d). */
private val DONKEY = listOf(
    ".............##..##.",
    ".............##..##.",
    ".............##..##.",
    ".............######.",
    "............########",
    "...........####o####",
    "..........##########",
    "#.........#######.##",
    "##.#############....",
    ".###############....",
    ".####d####d#####....",
    ".####d####d#####....",
    ".####d####d#####....",
    ".###############....",
    ".###.ff....ff.###...",
    ".###.ff....ff.###...",
    ".###.ff....ff.###...",
)

private fun pinata(b: Buf, t: Double) {
    val hits = doubleArrayOf(400.0, 760.0)
    val age = hits.map { t - it }.lastOrNull { it >= 0 }
    val jump = if (age == null) 0 else rnd(2.2 * sin(age / 85) * (1 - up(age, 0.0, 480.0)))
    val x0 = 2 + jump
    val y0 = 2 - abs(jump) / 2
    b.ink(Ink.CREAM) { for (y in 0..y0 + 7) b.put(8 + jump * y / 9, y, 0.7) }
    b.ink(Ink.PINK) {
        b.flat(part(DONKEY, "f", x0, y0), 0.4)
        b.shade(part(DONKEY, "#", x0, y0), 0.85, part(DONKEY, "od", x0, y0))
        b.flat(part(DONKEY, "d", x0, y0), 0.25)
    }
    b.tint(Ink.YELLOW) { x, y -> y > 8 && x - x0 in 6..10 }
    b.tint(Ink.CYAN) { x, y -> x - x0 > 10 && y - y0 > 7 }
    // the stick comes in from the left
    for (h in hits) {
        val q = if (t < h) ease(up(t, h - 200, 200.0)) else 1 - ease(up(t, h + 60, 200.0))
        if (q <= 0) continue
        val m = Mask().seg(-6 + 6 * q, 25.0 - 3 * q, -3 + 8 * q, 23.0 - 6 * q, 2.6)
        b.off(wide(m)); b.ink(Ink.BROWN) { b.flat(m, 1.0) }
    }
    if (t < hits[1]) return
    // round sweets pour out of the belly, between the legs, into a heap
    b.off(part(listOf("#.#.#", "#####"), "#", x0 + 6, y0 + 12))
    val heap = listOf(8 to 22, 12 to 22, 16 to 22, 10 to 19, 14 to 19, 5 to 20, 18 to 19)
    for ((k, p) in heap.withIndex()) {
        val u = (t - hits[1] - k * 75) / 340
        if (u <= 0) continue
        val q = minOf(1.0, u)
        val x = rnd(10.5 + (p.first - 10.5) * maxOf(0.0, q - 0.35) / 0.65)
        val y = rnd(14 + (p.second - 14) * q * q)
        for (dy in -2..2) for (dx in -2..2) if (abs(dx) + abs(dy) < 4) b.set(x + dx, y + dy, 0.0)
        b.ink(Ink.any(k)) { for (dy in -1..1) for (dx in -1..1) b.set(x + dx, y + dy, if (dx != 0 && dy != 0) 0.5 else 1.0) }
    }
}

private fun pinataS(b: Buf, t: Double) { // wrapped sweets hop under the word one after another
    for (i in 0..1) {
        val y = 19 - rnd(1.8 * maxOf(0.0, sin(t / 170 - i * PI)))
        b.ink(if (i == 0) Ink.PINK else Ink.CYAN) { b.sprite(listOf("#..##..#", "########", "#..##..#"), 4 + i * 10, y, 1.0) }
    }
}

// --- gift: a face in a paper hat blows a party horn, it unrolls ---

private fun horn(b: Buf, t: Double) {
    val blow = if (t < 900) ease(up(t, 420.0, 190.0)) - ease(up(t, 740.0, 160.0)) else ease(up(t, 1000.0, 190.0))
    val k = blow > 0.5
    val face = Mask().circle(7.6, 15.4, 7.0)
    val holes = Mask()
    if (!k) holes.rect(5, 13, 6, 14).rect(10, 13, 11, 14) else holes.cells(4, 14, 5, 13, 6, 13, 7, 14, 9, 14, 10, 13, 11, 13, 12, 14)
    b.ink(Ink.YELLOW) { b.shade(face, 0.72, holes) }
    b.ink(Ink.ROSE) { b.flat(Mask().circle(4.5, 18.0, if (k) 1.5 else 1.0), 1.0) } // the cheek
    // the hat: a striped cone, a pompon
    val hat = Mask().poly(2.4, 8.4, 12.8, 8.4, 9.2, 0.6)
    b.off(wide(hat))
    Grid.each { x, y -> if (hat[x, y]) { val s = Math.floorMod(y, 4) < 2; b.ink(if (s) Ink.CYAN else Ink.WHITE) { b.set(x, y, if (s) 0.4 else 1.0) } } }
    b.ink(Ink.PINK) { b.flat(Mask().rect(8, 0, 10, 1), 1.0) }
    // the horn: its mouthpiece, the striped paper, the curl at its end
    val end = 14.6 + 6.6 * blow
    val r = 3.4 - 1.5 * blow
    val paper = Mask().rect(10, 17, rnd(end), 19)
    b.off(wide(paper))
    Grid.each { x, y -> if (paper[x, y]) b.ink(if (x < 12) Ink.WHITE else if (x / 2 % 2 == 0) Ink.RED else Ink.WHITE) { b.set(x, y, if (x < 12) 0.7 else if (x / 2 % 2 == 0) 0.45 else 1.0) } }
    b.ink(Ink.RED) {
        val cy = 19.4 - r
        val disc = mask { x, y -> hypot(x - end - 1.0, y - cy) <= r + 0.4 }
        b.off(wide(disc))
        Grid.each { x, y ->
            val d = hypot(x - end - 1.0, y - cy)
            if (disc[x, y]) b.set(x, y, if (d > r - 0.7 || d < 0.8) 1.0 else 0.12)
        }
    }
    if (blow > 0.9) b.ink(Ink.WHITE) { val j = tk(t, 80.0) % 2; for (i in 0..2) { val x = 16 + i * 3; b.line(x, 13 - j, x + i, 10 - j, 0.9) } }
}

private fun hornS(b: Buf, t: Double) { // a paper horn unrolls and rolls up under the word
    val q = 0.5 - 0.5 * cos(t / 190)
    val end = rnd(8 + 10 * q)
    for (x in 4..end) b.ink(if (x / 2 % 2 == 0) Ink.RED else Ink.WHITE) { for (y in 20..21) b.put(x, y, if (x / 2 % 2 == 0) 0.6 else 1.0) }
    b.ink(Ink.RED) { b.sprite(if (q > 0.6) listOf("##", "##") else listOf(".##.", "#..#", "#.##"), end, if (q > 0.6) 19 else 17, 1.0) }
}

// --- gift: a balloon is twisted into a dog, it bounces ---

/** Its sausages, a letter each, in the order they are twisted. */
private val BALLOON_DOG = listOf(
    "....bb..cc..............",
    "....bbb.ccc.............",
    "....bbb.ccc.............",
    "....bbb.ccc.........jj..",
    ".....bb..cc.........jjj.",
    ".aaaa..ddd..........jjj.",
    "aaaaaa.ddd..........jjj.",
    "aaaaaa.dddd........jjj..",
    ".aaaa...ddd.......jjj...",
    "..........ggggggg.jj....",
    ".........ggggggggg......",
    ".........ggggggggg......",
    ".........ggggggggg......",
    ".....eee.fff...hhh.iii..",
    ".....eee.fff...hhh.iii..",
    ".....eee.fff...hhh.iii..",
    ".....eee.fff...hhh.iii..",
    ".....eee.fff...hhh.iii..",
    "......e...f.....h...i...",
)

private fun balloonDog(b: Buf, t: Double) {
    val hop = if (t > 560) sin(((t - 560) % 380) / 380 * PI) else 0.0
    val dy = -rnd(2.4 * hop)
    val n = tk(t - 60, 38.0) // how many are twisted
    b.ink(Ink.PINK) {
        if (n < 9) b.shade(mask { x, y -> y in 11..14 && x >= maxOf(0, n + 1) * 2.3 + (if (y == 11 || y == 14) 1 else 0) }, 0.6)
        for ((i, c) in "abcdefghij".withIndex()) if (i <= n) {
            val wag = if (c == 'j' && t > 560 && tk(t, 90.0) % 2 == 0) 1 else 0
            b.shade(part(BALLOON_DOG, c.toString(), -wag, 3 + dy), 0.68)
        }
    }
    if (n >= 9) b.ink(Ink.WHITE) { b.set(2, 9 + dy, 1.0); b.set(3, 9 + dy, 1.0); for (x in 11..14) b.set(x, 13 + dy, 1.0) }
}

private val DOG_S = listOf("..#.#.....", "##.#......", "...#.....#", "...######.", "...#.#.#.#", "...#.#.#.#")

private fun balloonDogS(b: Buf, t: Double) { // a little balloon dog hops along under the word
    val u = (t % 1800) / 1800
    val hop = if (tk(t, 150.0) % 2 == 0) 0 else 1
    b.ink(Ink.PINK) { b.sprite(DOG_S, rnd(11 - 8 * u), 18 - hop, 1.0) }
}

// --- gift: a striped stocking, presents drop in ---

private val SOCK = listOf(
    "........########", "........########", "........rrrrrrrr", "........rrrrrrrr", "........########", "........########",
    ".....rrrrrrrrrrr", "..##rrr##rrrr###", ".###rrr##rrr####", "####rrr##rrr####", ".###rrr##rrr###.", "..##rrr##rrr#...",
)
private val CANE = listOf(".ab..", "a..a.", "b..b.", "...a.", "...b.", "...a.", "...b.")
private val BOX = listOf(".y..y.", "..yy..", "gggggg", "ggyygg", "ggyygg", "ggyygg", "ggyygg")

private fun stocking(b: Buf, t: Double) {
    val lands = doubleArrayOf(480.0, 900.0)
    val age = lands.map { t - it }.lastOrNull { it >= 0 }
    val sway = if (age == null) 0 else rnd(1.6 * sin(age / 75) * (1 - up(age, 0.0, 480.0)))
    // the things that drop in: a candy cane, then a box
    for ((i, ms) in lands.withIndex()) {
        if (t < ms - 260) continue
        val dy = rnd(-9 * (1 - up(t, ms - 260, 260.0).let { it * it }))
        if (i == 0) b.art(CANE, 9, 1 + dy, Paint('a', Ink.RED, 0.45), Paint('b', Ink.WHITE, 1.0))
        else b.art(BOX, 14, 1 + dy, Paint('y', Ink.YELLOW, 1.0), Paint('g', Ink.GREEN, 0.42))
    }
    for (r in SOCK.indices) for (x in SOCK[r].indices) {
        val c = SOCK[r][x]
        if (c != '.') b.ink(if (c == 'r') Ink.RED else Ink.WHITE) { b.set(3 + x + (if (r > 5) sway else if (r > 1) sway / 2 else 0), 11 + r, if (c == 'r') 0.4 else 1.0) }
    }
    val cuff = Mask().rect(9, 7, 20, 9)
    b.off(wide(cuff))
    b.ink(Ink.ICE) { b.shade(cuff, 0.9, over = true) }
}

private fun stockingS(b: Buf, t: Double) { // a little stocking swings under the word
    val k = intArrayOf(0, 1, 0, -1)[tk(t, 190.0) % 4]
    b.ink(Ink.WHITE) { for (x in 10..15) b.put(x, 17, 1.0) }
    for (y in 18..22) for (x in (if (y < 20) 11 else 8)..14) b.ink(if (y % 2 == 0) Ink.RED else Ink.WHITE) { b.put(x + (if (y > 18) k else 0), y, if (y % 2 == 0) 0.6 else 1.0) }
}

// --- luck: a roulette wheel, the ball runs against it and settles ---

private fun roulette(b: Buf, t: Double) {
    val turn = 2.6 * (1 - (1 - up(t, 0.0, 1700.0)).let { it * it }) // slows down
    val n = 14
    val step = 2 * PI / n
    val settle = ease(up(t, 820.0, 180.0))
    val home = turn + 4.5 * step // the pocket it ends in
    val run = home + 7.5 * (1 - up(t, 0.0, 900.0)).let { it * it }
    val ball = if (t < 900) run else home
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - 12.0)
        val a = atan2(y - 12.0, x - 12.0) - turn
        val k = Math.floorMod(flr(a / step), n)
        val won = t > 1050 && k == 4 && tk(t, 130.0) % 2 == 0
        when {
            r > 11.6 -> b.ink(Ink.AMBER) { b.put(x, y, 0.5) }
            r in 4.6..8.1 -> b.ink(if (k == 0) Ink.GREEN else if (k % 2 == 0) Ink.WHITE else Ink.RED) { b.put(x, y, if (won) 0.6 else if (k % 2 == 1) 0.62 else 0.14) }
            r < 1.5 -> b.ink(Ink.AMBER) { b.put(x, y, 1.0) }
        }
    }
    b.ink(Ink.AMBER) { for (q in 0..3) { val a = turn + q * PI / 2; b.soft(12.0, 12.0, 12 + 3.2 * cos(a), 12 + 3.2 * sin(a), 0.9) } } // the handle
    // the ball in its track, a tail of light behind it while it is fast
    val r = 10.0 - 3.6 * settle
    if (t < 820) b.ink(Ink.WHITE) { for (i in 1..9) { val d = ball + i * 0.11 * (1 - t / 900); b.dot(12 + r * cos(d), 12 + r * sin(d), 0.7 - i * 0.065) } }
    val bx = 12 + r * cos(ball)
    val by = 12 + r * sin(ball)
    b.off(mask { x, y -> hypot(x - bx, y - by) < 2.6 })
    b.ink(Ink.WHITE) { b.disc(bx, by, 1.5, 1.0) }
}

private fun rouletteS(b: Buf, t: Double) { // the rim of a wheel runs by under the word, a ball hops along it
    for (x in 2..22) {
        val y = 22 - rnd((x - 12) * (x - 12) / 34.0)
        val k = Math.floorMod(flr((x + t / 60) / 3), 2)
        b.ink(if (k == 0) Ink.RED else Ink.WHITE) { for (d in 0..1) b.put(x, y + d, if (k == 0) 0.85 else 0.2) }
    }
    val x = 12 + 7 * sin(t / 420)
    val y = 22 - (x - 12) * (x - 12) / 34 - 2.6 - 1.2 * abs(sin(t / 130))
    b.ink(Ink.WHITE) { for (dx in 0..1) for (dy in 0..1) b.put(rnd(x) + dx, maxOf(17, rnd(y)) + dy, 1.0) }
}

// --- luck: a fan of cards opens, the ace comes last ---

private val SPADE = listOf("...#...", "..###..", ".#####.", "#######", "#######", "##.#.##", "...#...", "..###..")

private fun cards(b: Buf, t: Double) {
    val open = ease(up(t, 60.0, 360.0))
    for ((i, k) in doubleArrayOf(-1.0, -0.36, 0.36, 1.0).withIndex()) {
        val a = k * 0.82 * open
        val cx = 12 + 13.5 * sin(a)
        val cy = 25 - 13.5 * cos(a)
        val card = turned(cx, cy, a) { u, v -> abs(u) <= 3.8 && v >= -6.2 && v <= 7.6 }
        b.front(card, Ink.WHITE, 0.7)
        val pip = spun(listOf(".#.", "###", ".#."), "#", cx - 1.8 * cos(a) + 3.8 * sin(a), cy - 3.8 * cos(a) - 1.8 * sin(a), a)
        b.ink(if (i % 2 == 0) Ink.RED else Ink.SKY) { b.flat(pip, 0.04) }
    }
    if (t < 640) return
    val y = 5 + rnd(20 * (1 - ease(up(t, 640.0, 240.0))))
    val ace = Mask().rect(6, y, 18, y + 18).cut(6, y).cut(18, y)
    b.off(wide(ace))
    b.ink(Ink.WHITE) { b.flat(ace, 1.0) }
    b.art(SPADE, 9, y + 5, Paint('#', Ink.INDIGO, if (t in 1060.0..1160.0) 0.45 else 0.0))
    for (d in 0..1) for (e in 0..1) { b.set(7 + d, y + 1 + e, 0.1); b.set(16 + d, y + 1 + e, 0.1) }
    val g = up(t, 950.0, 300.0) // a glint on its corner
    if (g > 0 && g < 1) b.ink(Ink.YELLOW) { val s = rnd(3 * sin(g * PI)); for (d in 1..s) { b.put(19 + d, 4, 1.0); b.put(19 - d, 4, 1.0); b.put(19, 4 + d, 1.0); b.put(19, 4 - d, 1.0) }; b.set(19, 4, 1.0) }
}

private fun cardsS(b: Buf, t: Double) { // three little cards are dealt under the word
    val n = tk(t, 230.0) % 5 + 1
    for (i in 0..2) if (i < n) {
        b.ink(Ink.WHITE) { for (x in 0..4) for (y in 0..5) b.put(4 + i * 6 + x, 17 + y, 0.95) }
        b.ink(if (i == 1) Ink.INDIGO else Ink.RED) { for ((x, y) in listOf(2 to 1, 1 to 2, 2 to 2, 3 to 2, 2 to 3)) b.set(4 + i * 6 + x, 17 + y, 0.15) }
    }
}

// --- luck: a horseshoe is nailed up and shines ---

private fun horseshoe(b: Buf, t: Double) {
    val hits = doubleArrayOf(460.0, 800.0)
    val done = t > hits[0]
    val a = if (!done) -0.42 - 0.06 * sin(t / 70) else if (t < hits[1]) -0.16 else 0.0
    val cosA = cos(a)
    val sinA = sin(a)
    fun shoe(u: Double, v: Double): Boolean { // open at the top, its ends bent in a little
        val o = if (v < 0) hypot(u / (9.4 - v * v * 0.012), v / 12.0) else hypot(u / 9.4, v / 9.2)
        val i = if (v < 0) abs(u) / (5.0 - v * v * 0.02) else hypot(u / 5.0, v / 4.8)
        return o <= 1 && i > 1 && v > -10.5
    }
    // it hangs by its right nail until the left one is in
    val px = 6.6
    val py = -6.0
    val m = Mask()
    val holes = Mask()
    Grid.each { x, y ->
        val dx = x - 12.0 - px
        val dy = y - 13.0 - py
        val u = dx * cosA + dy * sinA + px
        val v = -dx * sinA + dy * cosA + py
        if (shoe(u, v)) m[x, y] = true
    }
    for ((u, v) in listOf(-7.0 to -1.6, 7.0 to -1.6, -5.6 to 4.2, 5.6 to 4.2, 0.0 to 7.0)) { val dx = u - px; val dy = v - py; holes[rnd(dx * cosA - dy * sinA + px + 12), rnd(dx * sinA + dy * cosA + py + 13)] = true }
    b.ink(Ink.SILVER) { b.shade(m, if (t < 1000) 0.5 else 0.66, holes) }
    b.off(holes)
    fun nail(x: Int, y: Int) { b.ink(Ink.WHITE) { for (d in -1..1) for (e in -1..1) b.set(x + d, y + e, if (d == 0 || e == 0) 1.0 else 0.0) } }
    nail(19, 7)
    if (t > hits[0] - 60) nail(5, 7)
    // a big hammer swings about a hand at the lower right
    val q = hits.map { h -> if (t < h) ease(up(t, h - 190, 190.0)) else 1 - ease(up(t, h + 60, 170.0)) }.max()
    if (t < 1040) {
        val s = -2.52 + 0.75 * (1 - q) + 1.3 * up(t, 900.0, 140.0)
        val grip = turned(22.5, 17.0, s) { u, v -> u in -4.0..14.0 && abs(v) <= 1.0 }
        val head = turned(22.5, 17.0, s) { u, v -> u in 12.6..17.0 && abs(v) <= 4.0 }
        b.front(grip, Ink.BROWN, 0.75)
        b.front(head, Ink.ORANGE, 1.0)
    }
    for ((i, h) in hits.withIndex()) { val g = up(t, h, 220.0); if (g > 0 && g < 1) b.ink(Ink.YELLOW) { for (k in 0..3) { val d = PI * (0.55 + 0.25 * k) + i * 0.3; b.dot(5 + (3 + 4 * g) * cos(d), 7 - (3 + 4 * g) * sin(d), 1 - 0.5 * g) } } }
    // luck shines along it
    if (t > 980) {
        val g = up(t, 980.0, 520.0)
        val d = PI + 0.9 - (PI + 1.8) * g
        b.ink(Ink.WHITE) { Grid.each { x, y -> if (m[x, y] && abs(atan2(y - 12.0, x - 12.0).let { if (it < -PI / 2) it + 2 * PI else it } - d) < 0.35) b.set(x, y, 1.0) } }
        b.ink(Ink.YELLOW) { for ((i, p) in listOf(12 to 5, 9 to 9, 15 to 10).withIndex()) b.plus(p.first, p.second, maxOf(0.0, sin((t - 980) / 150 - i * 1.6))) }
    }
}

private val SHOE_S = listOf("##...##", "#.....#", "#.....#", "#.....#", "##...##", ".#####.", "..###..")

private fun horseshoeS(b: Buf, t: Double) { // a little horseshoe over the word, a light runs round it
    val g = rnd((t % 900) / 900 * 10) - 1
    for (r in SHOE_S.indices) for (c in SHOE_S[r].indices) if (SHOE_S[r][c] == '#') {
        val way = if (c < 3) r else if (c > 3) 12 - r else 6
        b.ink(if (abs(way - g * 12 / 9) < 2) Ink.WHITE else Ink.SILVER) { b.put(9 + c, r + 1, if (abs(way - g * 12 / 9) < 2) 1.0 else 0.5) }
    }
    b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) b.plus(12 + s * 7, 4, 0.5 + 0.5 * s * sin(t / 180)) }
}

// --- luck: a wheel of fortune clicks past its pointer ---

private val SEGMENTS = intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN, Ink.CYAN, Ink.VIOLET, Ink.ORANGE, Ink.PINK, Ink.LIME)

private fun fortune(b: Buf, t: Double) {
    val step = PI / 4
    val turn = 5.5 * step * (1 - (1 - up(t, 0.0, 1150.0)).let { it * it }) // stops with a segment right under the pointer
    val cy = 15.0
    val won = t > 1150
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - cy)
        val a = atan2(y - cy, x - 12.0) + PI / 2 - turn
        val k = Math.floorMod(flr(a / step), 8)
        val edge = abs(a / step - rnd(a / step)) * step * r // how far from the line between two
        when {
            r > 11.6 -> {}
            r > 10.4 -> b.ink(Ink.AMBER) { b.put(x, y, if (abs(a / step - rnd(a / step)) * step * r < 1.0) 1.0 else 0.4) }
            r < 2.4 -> b.ink(Ink.AMBER) { b.put(x, y, if (r < 1.3) 1.0 else 0.5) }
            r > 3.3 && r < 9.6 && edge > 0.55 -> b.ink(SEGMENTS[k]) { val top = won && Math.floorMod(flr(-turn / step), 8) == k; b.put(x, y, if (won) (if (top) (if (tk(t, 110.0) % 2 == 0) 1.0 else 0.6) else 0.2) else if (k % 2 == 0) 0.8 else 0.3) }
        }
    }
    // the pointer is knocked aside by each pin
    val tick = ((turn / step) % 1.0).let { if (!won && it < 0.45) 1 else 0 }
    val arrow = Mask()
    for (r in 0..6) for (d in -(3 - r / 2)..(3 - r / 2)) arrow[12 + d + (if (r > 3) tick else 0), r] = true
    b.off(wide(arrow))
    b.ink(Ink.WHITE) { b.flat(arrow, 1.0) }
}

private fun fortuneS(b: Buf, t: Double) { // a pointer over the word, the wheel's segments pass under it
    for (x in 3..21) {
        val y = 5 + (x - 12) * (x - 12) / 50
        val k = flr((x + t / 70) / 4)
        b.ink(SEGMENTS[Math.floorMod(k, 8)]) { for (d in y..7) b.put(x, d, if (Math.floorMod(k, 2) == 0) 0.9 else 0.35) }
    }
    val tick = if (((t / 70) / 4) % 1.0 < 0.4) -1 else 0
    b.ink(Ink.WHITE) { for (r in 0..3) for (d in -(3 - r)..(3 - r)) b.set(12 + d + (if (r > 1) tick else 0), r, 1.0) }
}

// --- film: the Moon of the first films, a rocket lands in its eye ---

private fun moonShot(b: Buf, t: Double) {
    val hit = t > 620
    val shake = if (t in 620.0..860.0) (if (tk(t, 45.0) % 2 == 0) 1 else -1) else 0
    val cx = 11.0 + shake
    val moon = mask { x, y -> hypot(x - cx, y - 13.4) <= 10.6 }
    val holes = Mask()
    val ox = shake
    // the eye that is left whole, the brows, the mouth
    if (!hit) {
        holes.rect(5 + ox, 10, 7 + ox, 12).rect(13 + ox, 10, 15 + ox, 12)
        for (x in 6..15) holes[x + ox, 18 + (if (x in 8..13) 1 else 0)] = true
        holes.rect(8 + ox, 19, 13 + ox, 19)
    } else {
        holes.cells(4 + ox, 10, 5 + ox, 11, 6 + ox, 12, 7 + ox, 12, 5 + ox, 13, 4 + ox, 14) // screwed up
        holes.ellipse(10.5 + ox, 19.0, 3.4, 2.4)
    }
    b.ink(Ink.CREAM) {
        b.shade(moon, 0.5, holes)
        for (y in 11..15) b.set(10 + ox, y, 0.95) // the nose
        b.set(9 + ox, 15, 0.95); b.set(11 + ox, 15, 0.3); b.set(11 + ox, 14, 0.3)
        if (hit) for (x in 8..12) b.set(x + ox, 17, 0.95) // teeth
    }
    // the shell comes from the upper right and sticks; u runs from its nose to its fins
    val d = if (hit) 0.0 else 11.5 * (1 - up(t, 100.0, 520.0)) + 1.5
    val sx = 14.2 + d * 0.72 + shake
    val sy = 11.0 - d * 0.7
    val a = -0.78
    fun hull(u: Double, v: Double) = u in 0.0..10.0 && abs(v) <= (if (u < 4) 0.6 + 1.9 * Math.pow(u / 4, 0.7) else if (u > 8) 4.2 else 2.5)
    b.off(wide(turned(sx, sy, a, ::hull)))
    b.ink(Ink.SILVER) { b.flat(turned(sx, sy, a) { u, v -> hull(u, v) }, 1.0) }
    b.ink(Ink.RED) { b.flat(turned(sx, sy, a) { u, v -> u > 8 && hull(u, v) }, 0.9); b.flat(turned(sx, sy, a) { u, v -> u in 7.0..8.0 && hull(u, v) }, 0.0); b.flat(turned(sx, sy, a) { u, v -> hypot(u - 4.6, v) < 0.8 }, 0.0) }
    if (hit) b.ink(Ink.SKY) { // a tear for each
        val u = ((t - 620) % 520) / 520
        b.disc(14.6 + shake, 13.5 + 7 * u, 0.9, 1.0)
    }
}

private fun moonShotS(b: Buf, t: Double) { // a little rocket flies over the word into a little moon
    val u = (t % 1200) / 1200
    val hit = u > 0.7
    b.ink(Ink.CREAM) { b.art(listOf(".###.", "#####", "#####", "#####", ".###."), 16, 2, Paint('#', Ink.CREAM, if (hit) 0.95 else 0.65)) }
    b.set(17, 4, 0.0); b.set(19, 4, 0.0)
    val x = rnd(3 + 11 * minOf(u / 0.7, 1.0))
    b.ink(Ink.RED) { b.put(x - 1, 3, 0.8); b.put(x - 1, 5, 0.8); if (!hit && tk(t, 70.0) % 2 == 0) b.put(x - 2, 4, 1.0) }
    b.ink(Ink.WHITE) { for (d in 0..2) b.put(x + d, 4, 1.0); b.put(x, 3, 1.0); b.put(x, 5, 1.0) }
}

// --- film: an old projector, its reels turn, the beam goes out ---

private fun projector(b: Buf, t: Double) {
    val on = t > 240
    val flick = if (tk(t, 60.0) % 4 == 0) 0.8 else 1.0
    if (on) b.ink(Ink.YELLOW) { // the cone of light widens to the rim
        Grid.each { x, y ->
            val h = 2.6 + (x - 17) * 0.8
            val d = abs(y - 15.0)
            if (x >= 17 && d <= h) b.put(x, y, (if (d > h - 1) 1.0 else 0.7) * flick)
        }
    }
    // two reels: a rim, three spokes that turn, a hub
    fun reel(cx: Int, cy: Int) = Grid.each { x, y ->
        val d = hypot(x - cx.toDouble(), y - cy.toDouble())
        val a = atan2(y - cy.toDouble(), x - cx.toDouble()) - t / 260
        if (d <= 5.4) b.set(x, y, 0.0)
        val spoke = (0..2).any { k -> val e = a - k * 2 * PI / 3; cos(e) > 0 && abs(d * sin(e)) < 0.6 }
        if (d <= 4.3) b.ink(Ink.SILVER) { b.set(x, y, if (d > 3.3) 1.0 else if (d < 0.8 || spoke) 0.85 else 0.0) }
    }
    reel(16, 5)
    reel(6, 6)
    // a plain box, a big lens, a foot
    b.off(Mask().rect(0, 11, 12, 19))
    b.ink(Ink.BLUE) { b.shade(Mask().rect(2, 12, 11, 18), 0.5); b.flat(Mask().rect(4, 20, 9, 20), 0.35); b.flat(Mask().rect(3, 21, 10, 22), 0.5) }
    b.ink(Ink.SILVER) { b.flat(Mask().rect(13, 13, 13, 17).rect(14, 12, 15, 18), 1.0) }
}

private fun projectorS(b: Buf, t: Double) { // a reel turns over the word, film runs off it
    Grid.each { x, y ->
        val d = hypot(x - 8.0, y - 3.5)
        if (y <= 7 && d <= 3.8) b.ink(Ink.SILVER) { b.put(x, y, if (d > 2.8) 1.0 else if (cos((atan2(y - 3.5, x - 8.0) - t / 150) * 3) > 0.2) 0.0 else 0.7) }
    }
    b.ink(Ink.CREAM) { for (x in 12..21) for (y in 4..7) b.put(x, y, if (y == 4 || y == 7) (if (Math.floorMod(x - tk(t, 90.0), 2) == 0) 1.0 else 0.25) else if (Math.floorMod(x - tk(t, 90.0), 5) == 0) 0.15 else 0.6) }
}

// --- film: the golden statuette rises in the searchlights ---

private val STATUETTE = listOf(
    "....###....", "...#####...", "...#####...", "...#####...", "....###....", ".....#.....",
    ".#########.", "###########", "##.#####.##", "##.#####.##", ".#########.", "...##s##...",
    "...##s##...", "...##s##...", "...##s##...", "....#s#....", "....#s#....", "....#s#....", "...#####...",
)

private fun statuette(b: Buf, t: Double) {
    val dy = rnd(12 * (1 - ease(up(t, 0.0, 320.0))))
    // two searchlights cross behind it
    val w = 0.30 * sin(t / 330)
    b.ink(Ink.SKY) {
        for (s in intArrayOf(-1, 1)) Grid.each { x, y ->
            val d = 25.0 - y
            val c = 12 - s * 9 + s * d * (0.42 + w * s)
            if (abs(x - c) <= 0.9 + d * 0.075) b.put(x, y, 0.2)
        }
    }
    val body = part(STATUETTE, "#", 7, 1 + dy)
    val base = Mask().rect(8, 20 + dy, 16, 20 + dy).rect(7, 22 + dy, 17, 24 + dy)
    b.off(wide(Mask().add(body).add(base)))
    b.ink(Ink.YELLOW) { b.shade(body, 0.66); b.flat(part(STATUETTE, "s", 7, 1 + dy), 0.12) }
    b.ink(Ink.BROWN) { b.shade(base, 0.45) }
    // a glint goes down it
    val g = -4 + 34 * up(t, 520.0, 420.0)
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (body[x, y] && abs(y + (x - 12) * 0.6 - g) < 1.3) b.set(x, y, 1.0) } }
    b.ink(Ink.YELLOW) {
        for ((i, p) in listOf(5 to 6, 19 to 5, 20 to 13, 4 to 14).withIndex()) {
            val v = sin((t - 560) / 170 - i * 1.4)
            if (t > 560 && v > 0) { b.plus(p.first, p.second, v); if (v > 0.75) { b.put(p.first - 2, p.second, 0.5); b.put(p.first + 2, p.second, 0.5); b.put(p.first, p.second - 2, 0.5); b.put(p.first, p.second + 2, 0.5) } }
        }
    }
}

private fun statuetteS(b: Buf, t: Double) { // a little statuette under the word between two sparkles
    b.ink(Ink.YELLOW) { b.sprite(listOf(".##.", ".##.", "####", "####", ".##.", ".##."), 10, 17, if (tk(t, 160.0) % 5 == 0) 1.0 else 0.75) }
    b.ink(Ink.BROWN) { for (x in 9..14) b.put(x, 23, 0.8) }
    b.ink(Ink.WHITE) { for ((i, x) in intArrayOf(5, 18).withIndex()) b.plus(x, 20, 0.55 + 0.45 * sin(t / 170 + i * PI)) }
}

// --- film: the leader counts 3, 2, 1, a hand sweeps round ---

private val COUNT = listOf(
    listOf(".#####.", "#######", "##...##", ".....##", "..####.", "..####.", ".....##", ".....##", "##...##", "#######", ".#####."),
    listOf(".#####.", "#######", "##...##", ".....##", "....###", "...###.", "..###..", ".###...", "###....", "#######", "#######"),
    listOf("...##..", "..###..", ".####..", ".####..", "...##..", "...##..", "...##..", "...##..", "...##..", ".######", ".######"),
)

private fun leader(b: Buf, t: Double) {
    val one = 1700.0 / 3
    val n = minOf(2, tk(t, one))
    val q = (t - n * one) / one
    val hand = q * 2 * PI
    b.ink(Ink.SILVER) {
        Grid.each { x, y ->
            val a = atan2(x - 12.0, 12.0 - y).let { if (it < 0) it + 2 * PI else it } // clockwise from the top
            if (a < hand) b.put(x, y, 0.3)
        }
        for (i in 0..24) { b.put(i, 12, 0.45); b.put(12, i, 0.45) }
        b.soft(12.0, 12.0, 12 + 13 * sin(hand), 12 - 13 * cos(hand), 0.9)
    }
    b.off(mask { x, y -> hypot(x - 12.0, y - 12.0) in 8.3..11.0 })
    b.ink(Ink.CREAM) { b.ring(12.0, 12.0, 9.7, 0.6, 0.9) }
    val digit = part(COUNT[n], "#", 9, 7)
    b.off(wide(digit))
    b.ink(Ink.WHITE) { b.flat(digit, 1.0) }
}

private val COUNT_S = listOf(listOf("###", "..#", ".##", "..#", "###"), listOf("###", "..#", "###", "#..", "###"), listOf(".#.", "##.", ".#.", ".#.", "###"))

private fun leaderS(b: Buf, t: Double) { // 3, 2, 1 over the word, a light runs round the number
    val n = tk(t, 420.0) % 3
    val q = (t % 420) / 420 * 2 * PI
    b.ink(Ink.WHITE) { b.sprite(COUNT_S[n], 11, 1, 1.0) }
    b.ink(Ink.SILVER) { for (s in intArrayOf(-1, 1)) for (y in 1..5) { val x = 12 + s * (if (y == 1 || y == 5) 4 else 5); val a = atan2(x - 12.0, 3.0 - y).let { if (it < 0) it + 2 * PI else it }; b.put(x, y, if (a < q) 1.0 else 0.25) } }
}

// --- code: a chip, impulses run in along its tracks and it wakes ---

/** A cell of track [i] (-2..2) on side [side] of the chip, [s] cells out from its pin. */
private fun track(side: Int, i: Int, s: Int): Pair<Int, Int> {
    val across = i * 2 + Integer.signum(i) * minOf(maxOf(0, s - 2), abs(i))
    val along = 8 + s
    return when (side) { 0 -> 12 + across to 12 - along; 1 -> 12 + along to 12 + across; 2 -> 12 - across to 12 + along; else -> 12 - along to 12 - across }
}

private fun chip(b: Buf, t: Double) {
    val awake = t > 760
    for (side in 0..3) for (i in -2..2) for (s in 0..5) {
        val (x, y) = track(side, i, s)
        // in before it wakes, out after
        val lag = hash(side * 5 + i + 3) * 260
        val head = if (awake) (t - 760) / 45 - abs(i) else 6 - ((t + lag) % 480) / 55
        val near = if (awake) head.mod(9.0) - s else s - head
        val v = if (near in 0.0..1.0) 1.0 else if (near in 1.0..2.2) 0.6 else 0.26
        b.ink(if (v > 0.5) Ink.YELLOW else Ink.GREEN) { b.put(x, y, v) }
    }
    b.ink(Ink.SILVER) { for (side in 0..3) for (i in -2..2) for (s in -2..-1) { val (x, y) = track(side, i, s); b.put(x, y, 0.95) } }
    val core = Mask().rect(9, 9, 15, 15)
    b.ink(Ink.GREEN) { b.shade(Mask().rect(7, 7, 17, 17), 0.5, Mask().add(core).cells(7, 7)) }
    // the core: dark, then it lights from the middle out and throbs
    val r = if (awake) 5 * up(t, 760.0, 140.0) else 0.0
    val beat = if (awake) 0.75 + 0.25 * cos((t - 900) / 70) else 0.0
    b.ink(Ink.YELLOW) { for (y in 10..14) for (x in 10..14) { val d = maxOf(abs(x - 12), abs(y - 12)); b.set(x, y, if (d < r) (if (d == 1) 0.35 else beat) else if (d == 2) 0.25 else 0.0) } }
}

private fun chipS(b: Buf, t: Double) { // a little chip over the word, impulses run in from both sides
    b.ink(Ink.SILVER) { for (x in intArrayOf(9, 11, 13, 15)) { b.put(x, 0, 0.7); b.put(x, 7, 0.7) } }
    b.ink(Ink.GREEN) { for (x in 8..16) for (y in 1..6) b.put(x, y, if (x in 10..14 && y in 3..4) 0.0 else 0.7) }
    val u = tk(t, 80.0) % 8
    b.ink(Ink.YELLOW) {
        if (u >= 5) for (x in 10..14) for (y in 3..4) b.set(x, y, 1.0)
        for (s in intArrayOf(-1, 1)) for (d in 0..3) if (d < 4) b.put(12 + s * (8 - d), 4, if (u == d || u == d + 1) 1.0 else 0.25)
    }
}

// --- code: a bug crawls over the lines and is swatted ---

private val BEETLE = listOf(
    listOf("..#.....#..", "...#...#...", "....###....", "#..#####..#", "##.##.##.##", ".####.####.", "..###.###..", "#####.#####", "#.###.###.#", "..###.###..", ".####.####.", "##.##.##.##", "#...#.#...#"),
    listOf("...#...#...", "...#...#...", "....###....", "...#####...", "#####.#####", "#.###.###.#", "..###.###..", ".####.####.", "#####.#####", "..###.###..", "..###.###..", ".####.####.", ".#..#.#..#."),
)
private val FLAT_BUG = listOf("#..#.....#..#", ".#..#...#..#.", "..#########..", "####.###.####", "..#########..", "####.###.####", "..#########..", ".#..#...#..#.", "#..#.....#..#")

private fun bug(b: Buf, t: Double) {
    val hit = 820.0
    // the lines of code, each with its own indent; a word of each is in another colour
    for (i in 0..6) {
        val y = 2 + i * 3 + (if (i > 0) 1 else 0) - 1
        val x0 = intArrayOf(6, 4, 6, 8, 6, 4, 6)[i]
        val x1 = intArrayOf(16, 13, 21, 20, 17, 21, 12)[i]
        for (x in x0..x1) if (x != x0 + 3 && x != x0 + 9) b.ink(if (x < x0 + 3) Ink.MAGENTA else if (x > x0 + 9) Ink.CYAN else Ink.GREEN) { b.put(x, y, 0.36) }
    }
    val cy = if (t < hit) 17.5 - 6.5 * up(t, 0.0, hit) else 11.0
    if (t < hit) {
        val m = part(BEETLE[tk(t, 85.0) % 2], "#", 7, rnd(cy) - 6)
        b.off(wide(m)); b.ink(Ink.RED) { b.flat(m, 1.0) }
    } else {
        val m = part(FLAT_BUG, "#", 6, 7)
        b.off(wide(m)); b.ink(Ink.RED) { b.flat(m, if (t > 1150) 0.9 else 0.6) }
    }
    // the swatter: a net on a handle, down on it, then away
    val q = if (t < hit) ease(up(t, hit - 190, 190.0)) else 1 - ease(up(t, 1080.0, 260.0))
    if (q <= 0.02) return
    val dx = rnd(16 * (1 - q))
    val dy = rnd(-4 * (1 - q)) + (if (t in hit..hit + 60) 1 else 0)
    val net = Mask().rect(6 + dx, 4 + dy, 18 + dx, 14 + dy).cut(6 + dx, 4 + dy).cut(18 + dx, 4 + dy).cut(6 + dx, 14 + dy).cut(18 + dx, 14 + dy)
    val grip = Mask().rect(10 + dx, 15 + dy, 14 + dx, 15 + dy).rect(11 + dx, 16 + dy, 13 + dx, 24)
    b.off(wide(Mask().add(net).add(grip)))
    b.ink(Ink.YELLOW) {
        Grid.each { x, y -> if (net[x, y]) { val rim = x == 6 + dx || x == 18 + dx || y == 4 + dy || y == 14 + dy; if (rim || (x - dx) % 2 == 0 || (y - dy) % 2 == 0) b.set(x, y, if (rim) 1.0 else 0.5) } }
        b.flat(grip, 1.0)
    }
}

private val BUG_S = listOf(listOf("#.#.#....", ".#####.##", "#########", ".#####.##", "#.#.#...."), listOf(".#.#.#...", ".#####.##", "#########", ".#####.##", ".#.#.#..."))

private fun bugS(b: Buf, t: Double) { // a little bug runs to and fro under the word
    val u = (t % 2400) / 1200
    val back = u >= 1
    val x = rnd(3 + 9 * (if (back) 2 - u else u))
    b.ink(Ink.GREEN) { for (i in 5..19) if (i % 6 != 4) b.put(i, 22, 0.4) }
    b.ink(Ink.RED) { b.sprite(BUG_S[tk(t, 90.0) % 2].map { if (back) it.reversed() else it }, x, 17, 1.0) }
}

// --- code: a QR code, a beam reads it, a tick: it is right ---

private fun qrAt(c: Int, r: Int): Boolean {
    for ((x, y) in listOf(0 to 0, 10 to 0, 0 to 10)) { // its three corner eyes
        val d = maxOf(abs(c - x - 3), abs(r - y - 3))
        if (d <= 3) return d != 2
        if (d == 4) return false
    }
    return hash(c * 17 + r * 5 + 3) > 0.45
}

private fun qr(b: Buf, t: Double) {
    val beam = 2 + 21 * ease(up(t, 260.0, 640.0))
    val read = t > 900
    for (r in 0..16) for (c in 0..16) if (qrAt(c, r)) {
        val lit = r + 4 < beam
        b.ink(if (lit && t > 260) Ink.WHITE else Ink.SILVER) { b.put(4 + c, 4 + r, if (read) (if (tk(t, 90.0) == 11) 0.5 else 1.0) else if (lit && t > 260) 1.0 else 0.5) }
    }
    if (!read && t > 200) {
        val y = rnd(beam)
        b.ink(Ink.RED) { for (x in 1..23) { b.set(x, y, 1.0); b.set(x, y - 1, 0.0); b.set(x, y + 1, 0.0) } }
    }
    val k = ease(up(t, 1020.0, 150.0))
    if (k <= 0) return
    b.off(mask { x, y -> hypot(x - 12.0, y - 12.0) <= 8.2 * k })
    b.ink(Ink.GREEN) {
        b.ring(12.0, 12.0, 6.9 * k, 0.8, 0.6)
        val w = up(t, 1120.0, 170.0)
        b.flat(Mask().seg(8.6, 12.0, 8.6 + 2.4 * minOf(1.0, w * 3), 12.0 + 2.6 * minOf(1.0, w * 3), 2.1), if (w > 0) 1.0 else 0.0)
        if (w > 0.33) b.flat(Mask().seg(11.0, 14.6, 11 + 4.6 * (w - 0.33) * 1.5, 14.6 - 5.4 * (w - 0.33) * 1.5, 2.1), 1.0)
    }
}

private fun qrS(b: Buf, t: Double) { // a piece of the code under the word, a red beam goes over it
    val beam = rnd(12 + 9 * sin(t / 330))
    for (c in 0..16) for (r in 0..6) {
        val d = if (c < 7) maxOf(abs(c - 3), abs(r - 3)) else if (c > 9) maxOf(abs(c - 13), abs(r - 3)) else -1
        if (if (d >= 0) d != 2 else hash(c * 7 + r * 3) > 0.5 && c == 8) b.ink(Ink.WHITE) { b.put(4 + c, 17 + r, if (abs(4 + c - beam) < 4) 1.0 else 0.45) }
    }
    b.ink(Ink.RED) { for (y in 17..23) b.set(beam, y, 1.0) }
}

// --- code: a floppy disk goes up into the drive and comes out again ---

private val DISK = listOf(
    "bbommmmmmmobb.", "bbommmmoomobbb", "bbommmmoomobbb", "bbommmmoomobbb", "bbommmmmmmobbb", "bbooooooooobbb", "bbbbbbbbbbbbbb", "booooooooooobb".replace("obb", "oob"),
    "bowwwwwwwwwwob", "bowoooooooowob", "bowwwwwwwwwwob", "bowooooooowwob", "bowwwwwwwwwwob",
)

private fun floppy(b: Buf, t: Double) {
    val inside = ease(up(t, 480.0, 220.0)) - 0.55 * ease(up(t, 1180.0, 140.0))
    val y0 = 9 - rnd(8 * inside) + (if (t in 700.0..1180.0 && tk(t, 70.0) % 2 == 0) 1 else 0) + (if (t < 480 && tk(t, 120.0) % 4 == 3) 1 else 0)
    for (r in DISK.indices) if (y0 + r > 5) b.art(listOf(DISK[r]), 5, y0 + r, Paint('b', Ink.BLUE, 0.42), Paint('m', Ink.SILVER, 1.0), Paint('w', Ink.WHITE, 0.9))
    // the drive: a slot, a lamp, a button
    b.off(Mask().rect(0, 0, 24, 6))
    b.ink(Ink.CREAM) { b.shade(Mask().rect(2, 1, 22, 5), 0.55, Mask().rect(5, 4, 18, 4).rect(16, 2, 17, 2)) }
    b.ink(Ink.SILVER) { for (x in 5..18) b.set(x, 4, 0.0) }
    val busy = t in 700.0..1180.0
    b.ink(Ink.GREEN) { for (x in 16..17) b.set(x, 2, if (busy && tk(t, 70.0) % 2 == 0) 1.0 else 0.1) }
}

private fun floppyS(b: Buf, t: Double) { // a little disk goes in and out of a slot under the word
    val k = rnd(2 - 2 * cos(t / 260))
    b.ink(Ink.CREAM) { for (x in 5..19) b.put(x, 17, 0.8) }
    b.ink(if (k > 2) Ink.GREEN else Ink.CREAM) { b.set(18, 17, 1.0) }
    val rows = listOf("bmmmobb", "bmmmobb", "bbbbbbb", "bwwwwwb", "bwwwwwb")
    for (r in rows.indices) if (19 + r - k > 17) b.art(listOf(rows[r]), 9, 19 + r - k, Paint('b', Ink.BLUE, 0.5), Paint('m', Ink.SILVER, 1.0), Paint('w', Ink.WHITE, 1.0))
}

// --- gift: a huge chocolate egg cracks open, a toy car is inside ---

private val TOY_CAR = listOf("...#####...", "..#oo#oo#..", "..#oo#oo#..", "###########", "###########", ".www...www.", ".www...www.")

private fun chocoEgg(b: Buf, t: Double) {
    val shake = if (t in 320.0..560.0 && tk(t, 50.0) % 2 == 0) 1 else 0
    val open = ease(up(t, 580.0, 220.0))
    fun egg(x: Double, y: Double) = hypot((x - 12) / (if (y < 14) 8.4 - (14 - y) * 0.06 else 8.4), (y - 14) / (if (y < 14) 12.4 else 9.2)) <= 1
    fun seam(x: Int) = 13 + (if (Math.floorMod(x, 4) < 2) 0 else 1) // a jagged crack
    val lid = mask { x, y -> // flies up and leans over
        val a = -0.5 * open
        val cx = 12.0 - 4 * open + shake
        val cy = 9.0 - 4.5 * open
        val px = (x - cx) * cos(a) + (y - cy) * sin(a) + 12
        val py = -(x - cx) * sin(a) + (y - cy) * cos(a) + 9
        egg(px, py) && rnd(py) < seam(rnd(px))
    }
    val cup = mask { x, y -> egg(x - shake + 0.0, y + 0.0) && y >= seam(x - shake) + rnd(3 * open) }
    b.ink(Ink.BROWN) { b.shade(if (open <= 0) Mask().add(lid).add(cup) else lid, 0.42) }
    // a glaze of white icing on it, till it opens
    fun wave(x: Int) = 2 - abs(Math.floorMod(x - 12, 4) - 2) // up and down, 0..2
    if (open <= 0) b.ink(Ink.CREAM) { for (x in 0..24) for (y in intArrayOf(7, 8)) { val c = y + wave(x - shake); if (lid[x, c]) b.set(x, c, 1.0) } }
    if (t in 320.0..580.0) for (x in 12 - rnd(9 * up(t, 320.0, 200.0))..12 + rnd(9 * up(t, 320.0, 200.0))) b.set(x + shake, seam(x), 0.0)
    if (open > 0) {
        val y = 15 - rnd(6 * ease(up(t, 640.0, 260.0))) - (if (t > 1000 && tk(t, 120.0) % 2 == 0) 1 else 0)
        val car = part(TOY_CAR, "#ow", 7, y)
        b.off(wide(car))
        b.art(TOY_CAR, 7, y, Paint('#', Ink.CYAN, 1.0), Paint('w', Ink.WHITE, 0.55))
        b.off(wide(cup))
    }
    if (open > 0) b.ink(Ink.BROWN) { b.shade(cup, 0.42, over = true) }
    b.ink(Ink.CREAM) { for (x in 0..24) { val c = 18 + wave(x - shake); if (cup[x, c]) b.set(x, c, 1.0) } }
}

private fun chocoEggS(b: Buf, t: Double) { // a little egg under the word opens, a star looks out
    val k = tk(t, 220.0) % 6
    val dy = if (k in 2..4) -1 else 0
    b.ink(Ink.BROWN) {
        b.sprite(listOf("..###..", ".#####.", "#######"), 9 - (if (dy < 0) 4 else 0), 18 + dy, 0.75)
        b.sprite(listOf("#######", ".#####.", "..###.."), 9, 21, 0.75)
    }
    if (dy < 0) b.ink(Ink.YELLOW) { b.sprite(listOf("..#..", "#####", ".###."), 10, 18 - (if (k == 3) 1 else 0), 1.0) }
}
