package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Looks of the best, strength, the way and stop (16.12.2026). */
internal val BEST_STRONG_LOOKS: List<Look> = listOf(
    Look(Pic.BEST, 0, "побед* чемпион* кубок приз* champion* win* victor* cup", ::cupS, ::cup),
    Look(Pic.BEST, 1, "золот* медал* наград* грудь gold* medal* award* shin*", ::medalS, ::medal),
    Look(Pic.BEST, 2, "перв* номер один верх* first number one top", ::podiumS, ::podium),
    Look(Pic.BEST, 3, "бег* бегу финиш* быстр* гонк* run* finish* fast* race*", ::tapeS, ::tape),
    Look(Pic.BEST, 4, "цель точн* попа* метк* target* aim* hit* shot*", ::appleS, ::apple),
    Look(Pic.BEST, 5, "вершин* гор* высок* высот* флаг* mountain* peak* high* climb*", ::summitS, ::summit),
    Look(Pic.STRONG, 0, "вес груз* тяжел* держу heavy weight* lift* hold", ::barbellS, ::barbell),
    Look(Pic.STRONG, 1, "маленьк* нес* муравей тащ* small little carry* ant", ::antS, ::ant),
    Look(Pic.STRONG, 2, "рук* борьб* спор* против hand* arm* fight* against", ::wrestleS, ::wrestle),
    Look(Pic.STRONG, 3, "груд* звер* дик* джунгл* chest wild beast jungle", ::gorillaS, ::gorilla),
    Look(Pic.STRONG, 4, "удар* бей бить молот* hit* hammer* bell strike*", ::strikerS, ::striker),
    Look(Pic.STRONG, 5, "геро* спас* лет* супер* hero* save* fly* super*", ::heroS, ::hero),
    Look(Pic.GO, 0, "куда сторон* дорог* налево направо where way* road* left right", ::signpostS, ::signpost),
    Look(Pic.GO, 1, "шаг* пешком тропа троп* рюкзак* walk* step* trail* hike", ::hikerS, ::hiker),
    Look(Pic.GO, 2, "пустын* песок песк* жар* далек* desert sand* hot far", ::camelS, ::camel),
    Look(Pic.GO, 3, "вперед марш* кругом завод* march* forward turn* robot*", ::robotS, ::robot),
    Look(Pic.GO, 4, "рельс* поезд* горизонт* вдаль rail* train* track* horizon", ::railsS, ::rails),
    Look(Pic.GO, 5, "маршрут* адрес* найд* навигатор* route* map* find address", ::routeS, ::route),
    Look(Pic.GO, 6, "конь кон* лошад* скач* horse* ride* run* gallop*", ::horseS, ::horse),
    Look(Pic.GO, 7, "самокат* кат* ветер ветр* быстр* двор* scooter* roll* wind fast*", ::scooterS, ::scooter),
    Look(Pic.GO, 8, "вверх метро люд* подним* up upstairs rise* people", ::escalatorS, ::escalator),
    Look(Pic.GO, 9, "гор* вершин* подъем* крут* mountain* hill* climb* high*", ::zigzagS, ::zigzag),
    Look(Pic.STOP, 0, "стоп стой хватит нельзя stop no enough never", ::palmS, ::palm),
    Look(Pic.STOP, 1, "дорог* улиц* машин* ремонт* road* street* car* work*", ::coneS, ::cone),
    Look(Pic.STOP, 2, "подожд* закры* поезд* жди wait* closed train* gate*", ::barrierS, ::barrier),
    Look(Pic.STOP, 3, "игр* правил* футбол* красн* game* rule* red foul", ::refereeS, ::referee),
    Look(Pic.STOP, 4, "бой враг* защит* войн* стрел* fight* war enem* protect* shield", ::shieldS, ::shield),
    Look(Pic.STOP, 5, "мяч* гол держ* лови* ball* goal* catch* hold*", ::glovesS, ::gloves),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** A thing in front: a dark edge a cell wide round it, then its shaded body. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(m, v, holes, over = true) }
}

/** The cells of [rows] whose letter is in [ch], at ([x0], [y0]). */
private fun part(rows: List<String>, ch: String, x0: Int, y0: Int) = mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') in ch }

/** A mask in one brightness. */
private fun Buf.flat(m: Mask, rgb: Int, v: Double) = ink(rgb) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, v) }

/** A letter's colour and brightness in [art]. */
private class P(val rgb: Int, val v: Double)

/** Letters as cells in front of what is there: '.' lets it through, '_' is dark, the rest is looked up in [key]; [edge] cuts a dark edge round it all. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, key: Map<Char, P>, edge: Boolean = false, flip: Boolean = false) {
    fun each(fn: (Int, Int, Char) -> Unit) { for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] != '.') fn(if (flip) x0 + rows[r].length - 1 - k else x0 + k, y0 + r, rows[r][k]) }
    if (edge) each { x, y, _ -> for (dy in -1..1) for (dx in -1..1) set(x + dx, y + dy, 0.0) }
    each { x, y, c -> val p = key[c]; if (p == null) set(x, y, 0.0) else ink(p.rgb) { set(x, y, p.v) } }
}

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

// --- best: the champion's cup -----------------------------------------------------------------------------------------------------

private val CUP_HALF = intArrayOf(8, 8, 7, 7, 7, 7, 7, 6, 6, 5, 3, 1, 0, 0, 1, 0, 2, 4) // half its width, row by row from the rim
private val STAR5 = listOf("..#..", "..#..", "#####", ".###.", ".#.#.")
private val STAR7 = listOf("...#...", "...#...", "#######", ".#####.", "..###..", ".##.##.", ".#...#.")

private fun cup(b: Buf, t: Double) {
    val fall = up(t, 0.0, 190.0)
    val dy = if (t < 190) rnd(-9 * (1 - fall * fall)) else if (t in 190.0..300.0) -1 else 0
    val y0 = 3 + dy
    // confetti comes down behind the cup
    if (t > 620) for (i in 0..9) {
        val s = if (i % 2 == 0) -1 else 1
        val q = up(t, 620.0 + i / 2 * 90, 900.0)
        if (q > 0 && q < 1) b.ink(Ink.any(i)) { val x = rnd(12 + s * (6.5 + hash(i + 3) * 5)); val y = rnd(3 + 22 * q); b.put(x, y, 0.9); b.put(x + (if (tk(t, 120.0) % 2 == 0) 1 else 0), y + (if (tk(t, 120.0) % 2 == 0) 0 else 1), 0.9) }
    }
    val ears = mask { x, y -> val d = hypot((abs(x - 12) - 7.6) / 3.9, (y - y0 - 4.5) / 4.3); d <= 1.0 && d > 0.55 && abs(x - 12) > 7 }
    b.front(ears, Ink.AMBER, 0.85)
    val bowl = mask { x, y -> val r = y - y0; r in CUP_HALF.indices && abs(x - 12) <= CUP_HALF[r] }
    b.front(bowl, Ink.YELLOW, 0.6)
    b.ink(Ink.YELLOW) { for (x in 4..20) { b.set(x, y0, 1.0); if (x in 5..19) b.set(x, y0 + 1, 0.2) } } // the rim and its shadow
    b.front(Mask().rect(6, y0 + 18, 18, y0 + 20), Ink.BROWN, 0.45)
    for (r in STAR5.indices) for (k in STAR5[r].indices) if (STAR5[r][k] == '#') b.set(10 + k, y0 + 3 + r, 0.0)
    // light runs over the metal
    val g = t - 420
    if (g in 0.0..420.0) b.ink(Ink.WHITE) { val s = 2 + g / 420 * 34; Grid.each { x, y -> if (bowl[x, y] && b.a[y * 25 + x] > 0 && x + y - s in -3.0..0.0) b.set(x, y, 1.0) } }
    if (t > 840) b.ink(Ink.WHITE) { val k = abs(sin((t - 840) / 230)); if (k > 0.4) { b.set(6, y0 + 1, 1.0); for (d in 1..rnd(2 * k)) for ((dx, yy) in listOf(d to 0, -d to 0, 0 to d, 0 to -d)) b.set(6 + dx, y0 + 1 + yy, 0.9) } }
}

private val CUP_S = listOf("#.#####.#", "#.#####.#", ".#.###.#.", "....#....", "....#....", "..#####..")

private fun cupS(b: Buf, t: Double) { // a little cup over the word, light runs over it
    val g = (t % 900) / 900 * 22 - 2
    b.ink(Ink.YELLOW) { for (r in CUP_S.indices) for (k in CUP_S[r].indices) if (CUP_S[r][k] == '#') b.put(8 + k, 1 + r, if (abs(k + r - g) < 1.6) 1.0 else 0.6) }
}

// --- best: a gold medal swings on its ribbon ---------------------------------------------------------------------------------------

private fun medal(b: Buf, t: Double) {
    val a = 0.34 * cos(t / 250) * (1 - 0.55 * up(t, 0.0, 1500.0))
    val px = 12.0
    val py = -6.0
    val band = turned(px, py, a) { u, v -> val w = 7.5 * (15.5 - v) / 10; v in 2.0..15.5 && abs(abs(u) - w) <= 2.1 }
    val seam = turned(px, py, a) { u, v -> val w = 7.5 * (15.5 - v) / 10; v in 2.0..14.0 && abs(abs(u) - w) <= 0.55 }
    b.ink(Ink.RED) { b.shade(band, 0.4) }
    b.flat(seam, Ink.WHITE, 0.9)
    val cx = px - 21.5 * sin(a)
    val cy = py + 21.5 * cos(a)
    b.front(mask { x, y -> hypot(x - cx, y - cy) <= 8.1 }, Ink.YELLOW, 0.66)
    b.ink(Ink.AMBER) { Grid.each { x, y -> if (hypot(x - cx, y - cy) <= 6.6) b.set(x, y, if (hypot(x - cx, y - cy) > 5.6) 0.0 else 0.2) } }
    val g = -8 + 18 * ((t + 300) % 850) / 850 * 1.6
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (hypot(x - cx, y - cy) <= 8.1 && abs((x - cx) + (y - cy) - g) < 1.3) b.set(x, y, 1.0) } }
    val sx = rnd(cx) - 3
    val sy = rnd(cy) - 4
    for (r in STAR7.indices) for (k in STAR7[r].indices) if (STAR7[r][k] == '#') b.ink(Ink.YELLOW) { b.set(sx + k, sy + r, 1.0) }
}

private fun medalS(b: Buf, t: Double) { // a small medal swings from the word
    val s = sin(t / 280)
    val cx = 12 + 2.2 * s
    b.ink(Ink.RED) { for (k in -1..1 step 2) b.soft(12.0 + k * 3, 17.0, cx, 19.0, 0.8) }
    b.ink(Ink.YELLOW) { b.disc(cx, 21.2, 2.0, 0.9) }
    b.ink(Ink.WHITE) { b.dot(cx - 0.7 * cos(t / 280), 20.5, 1.0) }
}

// --- best: a podium, someone jumps on its top step ------------------------------------------------------------------------------------

private val HERO_UP = listOf("#..###..#", "#..###..#", "##.###.##", ".#.....#.", ".#######.", "...###...", "...###...", "...###...", "..##.##..", "..#...#..", "..#...#..")
private val HERO_DOWN = listOf(".........", "...###...", "...###...", "...###...", ".........", "..#####..", ".#.###.#.", ".#.###.#.", "...###...", "...#.#...", "..##.##..")
private val N123 = listOf(listOf(".#.", "##.", ".#.", ".#.", "###"), listOf("###", "..#", "###", "#..", "###"), listOf("###", "..#", ".##", "..#", "###"))

private fun podium(b: Buf, t: Double) {
    val land = t > 620
    val hit = if (t in 620.0..720.0) 1 else 0
    for ((n, box) in listOf(Triple(0, 8, 13), Triple(1, 1, 15), Triple(2, 17, 17)).withIndex().map { (i, p) -> i to p }) {
        val (_, x0, y) = box
        val top = y + (if (n == 0) hit else 0)
        val w = if (n == 0) 8 else 6
        b.ink(if (n == 0) Ink.YELLOW else if (n == 1) Ink.SILVER else Ink.BROWN) {
            for (yy in top..24) for (x in x0..x0 + w) b.put(x, yy, if (yy == top) 1.0 else if (x == x0 + w) 0.0 else if (n == 0) 0.4 else 0.28)
        }
        b.ink(Ink.WHITE) { for (r in 0..4) for (k in 0..2) if (N123[n][r][k] == '#') b.set(intArrayOf(11, 4, 18)[n] + k, top + (if (n == 0) 3 else 1) + r, 1.0) }
    }
    val q = up(t, 300.0, 320.0)
    val x = rnd(4 + 8 * q) - 4
    val y = if (t < 300) 4 else rnd(4 - 2 * q - 18 * q * (1 - q) * 0.45) + hit
    val pump = if (land && tk(t - 620, 170.0) % 2 == 1) 1 else 0
    b.ink(Ink.SKIN) {
        val rows = if (t < 240) HERO_DOWN else HERO_UP
        for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') {
            val arm = rows === HERO_UP && r < 3 && (k < 2 || k > 6)
            b.ink(if (r in 4..8 && k in 2..6) Ink.RED else Ink.SKIN) { b.set(x + k, y + r - (if (arm) pump else 0), 1.0) }
        }
    }
}

private fun podiumS(b: Buf, t: Double) { // three steps under the word, someone cheers on the top one
    for ((i, h) in intArrayOf(2, 3, 1).withIndex()) b.ink(if (i == 1) Ink.YELLOW else if (i == 0) Ink.SILVER else Ink.BROWN) { for (y in 0 until h) for (x in 0..3) b.put(6 + i * 4 + (if (i > 0) 1 else 0) + x - (if (i == 2) -1 else 0), 23 - y, if (y == h - 1) 0.8 else 0.35) }
    val k = tk(t, 170.0) % 4
    b.ink(Ink.SKIN) { b.sprite(if (k % 2 == 0) listOf("#.##.#", ".####.", "..##..", "..##..") else listOf("..##..", "######", "..##..", ".#..#."), 10, 17, if (k == 3) 0.85 else 1.0) }
}

// --- best: a runner breaks the tape under the finishing banner ----------------------------------------------------------------------------

private val RUN = listOf(
    "....###....", "....###....", "....###....", "...........", "..#######..", ".##.###.##.", "##..###..##", "#...###..#.", "....###....",
    "...##.##...", "...##..##..", "...##..##..", "...#.......", "..##.......",
)
private val WON = listOf(
    "##..###..##", "##..###..##", ".##.###.##.", ".##.....##.", "..#######..", "....###....", "....###....", "....###....", "....###....",
    "...##.##...", "...##..##..", "...##..##..", "...#.......", "..##.......",
)

private fun tape(b: Buf, t: Double) {
    val won = t > 480
    b.ink(Ink.SILVER) { for (y in 1..22) for (s in intArrayOf(-1, 1)) { b.put(12 + s * 10, y, 0.35) } }
    for (y in 1..6) for (x in 2..22) if (y in 1..4) b.set(x, y, if (((x + 50) / 2 + (y - 1) / 2) % 2 == 0) 1.0 else 0.08) else b.set(x, y, 0.0)
    b.ink(Ink.YELLOW) {
        val q = up(t, 480.0, 1000.0)
        if (!won) { val sag = rnd(2 * up(t, 340.0, 140.0)); for (x in 4..20) { val yy = 15 + (if (abs(x - 12) < 4) sag else if (abs(x - 12) < 6) sag / 2 else 0); for (d in -1..2) b.set(x, yy + d, if (d in 0..1) 0.75 else 0.0) } }
        else for (s in intArrayOf(-1, 1)) for (i in 0..9) { // the halves fly off in waves
            val x = 12 + s * (4 + i)
            val y = 15.5 + 1.2 * sin(i * 0.8 - t / 80) + 4 * q * q + (i - 5) * 0.15
            for (d in 0..1) b.put(x, rnd(y) + d, 0.5)
        }
    }
    // he runs on the spot, the tape at his chest
    val y0 = 9 - (if (tk(t, 130.0) % 2 == 0) 1 else 0) + (if (t < 300) -1 else 0)
    val rows = if (won) WON else RUN
    val flip = tk(t, 130.0) % 2 == 0
    if (!won) b.off(wide(part(rows.map { if (flip) it.reversed() else it }, "#", 7, y0)))
    for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') {
        val rgb = if (r in 4..8 && k in 3..7) Ink.RED else if (r == 9) Ink.BLUE else Ink.SKIN
        b.ink(rgb) { b.set(if (flip) 17 - k else 7 + k, y0 + r, 1.0) }
    }
}

private fun tapeS(b: Buf, t: Double) { // a chequered ribbon runs over the word
    val o = tk(t, 110.0)
    for (y in 2..5) for (x in 3..21) b.put(x, y + rnd(0.9 * sin(x / 2.6 - t / 160)), if ((Math.floorMod(x - o, 4) < 2) == (y < 4)) 1.0 else 0.12)
}

// --- best: an arrow goes through the apple on a boy's head --------------------------------------------------------------------------------

private val TELL_APPLE = listOf("....s.ll.", "....sll..", ".###.###.", "#########", "#########", "#########", "#########", ".#######.", "..##.##..")

private val TELL_GLAD = listOf(
    "....hhhhhhh....", "..hhhhhhhhhhh..", ".hhhhhhhhhhhhh.", ".hhfhhffffhffh.", ".hfffffffffffh.", "ffff__fff__ffff", "ffff__fff__ffff", ".fff__fff__fff.", ".fffffffffffff.",
    "..ff_WWWWW_ff..", "...ff_____ff...", ".....fffff.....",
)
private val TELL_SCARED = TELL_GLAD.mapIndexed { i, r -> when (i) { 5, 7 -> if (i == 5) "fffffffffffffff" else ".fffffffffffff."; 6 -> "fff___fff___fff"; 9 -> "..ffff___ffff.."; 10 -> "...fff___fff..."; else -> r } }

private fun apple(b: Buf, t: Double) {
    val hit = 620.0
    val done = t > hit
    val jolt = if (t in hit..hit + 110) 1 else 0
    val dx = if (!done && t > 250 && tk(t, 70.0) % 2 == 0) 1 else 0
    b.art(if (done) TELL_GLAD else TELL_SCARED, 5 + dx, 12, mapOf('h' to P(Ink.BROWN, 0.3), 'f' to P(Ink.SKIN, 0.8), 'W' to P(Ink.WHITE, 1.0)))
    b.front(part(TELL_APPLE, "#", 8 + dx + jolt, 2), Ink.RED, 0.72)
    b.flat(part(TELL_APPLE, "s", 8 + dx + jolt, 2), Ink.BROWN, 0.7)
    b.flat(part(TELL_APPLE, "l", 8 + dx + jolt, 2), Ink.GREEN, 1.0)
    // the arrow: feathers on the left, a head on the right, the middle of it inside the apple
    val x1 = if (t < hit - 110) return else rnd(23 - 24 * (1 - up(t, hit - 110, 110.0)))
    val buzz = if (t in hit..hit + 300 && tk(t, 40.0) % 2 == 0) 1 else 0
    for (x in x1 - 22..x1) {
        val k = x1 - x
        if (done && x in 9 + jolt..15 + jolt) continue
        val half = if (k in 0..2) k else if (k in 18..21) 2 else 0
        for (d in -half - 1..half + 1) b.set(x, 7 + d + (if (k > 16) buzz else 0), 0.0)
        b.ink(if (k < 3) Ink.SILVER else if (k > 16) Ink.CYAN else Ink.AMBER) { for (d in -half..half) b.set(x, 7 + d + (if (k > 16) buzz else 0), if (k in 18..21 && d != 0 && (k + abs(d)) % 2 == 0) 0.45 else 1.0) }
    }
}

private fun appleS(b: Buf, t: Double) { // an apple over the word, an arrow flies into it
    val q = t % 1000
    val on = q > 300
    b.ink(Ink.RED) { b.sprite(listOf("##.##", "#####", "#####", ".###."), 10 + (if (q in 300.0..390.0) 1 else 0), 3, 0.7) }
    b.ink(Ink.GREEN) { b.put(12, 2, 0.9); b.put(13, 1, 1.0) }
    val x1 = if (on) 18 else rnd(18 - 20 * (1 - q / 300))
    b.ink(Ink.SILVER) { for (k in 0..13) { val x = x1 - k; if (!(on && x in 10..14)) b.set(x, 5, 1.0); if (k == 1 || k >= 12) { b.put(x, 4, 0.8); b.put(x, 6, 0.8) } } }
}

// --- best: a climber plants a flag on the peak ------------------------------------------------------------------------------------------------

private val CLIMBER = listOf(".###...", ".###...", ".......", "######.", "##.####", "##.##..", "...##..", "..#.#..", "..#.#..")

private fun summit(b: Buf, t: Double) {
    val far = Mask().poly(19.0, 14.5, 25.0, 25.0, 12.0, 25.0)
    val peak = Mask().poly(6.0, 12.4, 12.6, 12.4, 14.0, 15.5, 16.0, 17.0, 20.5, 25.0, -1.0, 25.0, 3.5, 17.0)
    b.ink(Ink.INDIGO) {
        Grid.each { x, y -> if (far[x, y]) b.put(x, y, 0.2) }
        b.off(wide(peak))
        Grid.each { x, y -> if (peak[x, y]) b.put(x, y, if (x > 10 + (y - 12) / 3 + (y % 3) / 2) 0.16 else 0.42) }
    }
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (peak[x, y] && y < 15 + intArrayOf(0, 2, 3, 1, 3, 1)[x % 6]) b.set(x, y, if (x > 11) 0.6 else 1.0) } }
    val climb = rnd(6 * (1 - up(t, 0.0, 260.0)))
    val stab = if (t < 330) -2 else if (t < 420) -3 else 0
    b.ink(Ink.ORANGE) { for (r in CLIMBER.indices) for (k in CLIMBER[r].indices) if (CLIMBER[r][k] == '#') b.ink(if (r < 2) Ink.SKIN else if (k < 2 && r in 3..5) Ink.GREEN else Ink.ORANGE) { b.put(4 + k - climb, 3 + r + climb, if (k < 2 && r in 3..5) 0.55 else 1.0) } }
    b.ink(Ink.SILVER) { for (y in 1..12) b.put(11 - climb, y + stab + climb, 0.95) }
    val len = rnd(11 * ease(up(t, 430.0, 260.0)))
    b.ink(Ink.RED) {
        if (t < 430) for (y in 2..6) b.put(12 - climb, y + stab + climb, 0.8)
        for (i in 0 until len) { val w = sin(i * 0.75 - t / 95); for (y in 1..7) b.put(12 + i, y + rnd(w * min(1.0, i / 3.0)), 0.72 + 0.28 * cos(i * 0.75 - t / 95)) }
    }
}

private fun summitS(b: Buf, t: Double) { // a flag flutters over the word
    b.ink(Ink.SILVER) { for (y in 0..7) b.put(9, y, 0.9) }
    b.ink(Ink.RED) { for (i in 0..6) { val w = rnd(0.9 * sin(i * 0.9 - t / 110)); for (y in 1..4) b.put(10 + i, y + w, 0.7 + 0.3 * cos(i * 0.9 - t / 110)) } }
}

// --- strong: a weightlifter heaves a bending barbell --------------------------------------------------------------------------------------

private fun barbell(b: Buf, t: Double) {
    val lift = ease(up(t, 520.0, 260.0))
    val shake = if (t > 820 && tk(t, 60.0) % 2 == 0) 1 else 0
    val dip = if (t in 400.0..520.0) 1 else 0
    val grip = 13 - 8 * lift + dip - 3 * sin(up(t, 690.0, 170.0) * PI)
    val bend = if (t in 520.0..700.0) 3.0 else if (t in 700.0..800.0) -0.5 else 1.6
    fun bar(x: Int) = grip + bend * ((abs(x - 12) - 4) / 8.0).let { if (it > 0) it * it else 0.0 }
    val squat = if (lift < 0.5) 1 else 0
    // the trunk and the belt, the legs
    for (s in intArrayOf(-1, 1)) b.ink(Ink.SKIN) { b.shade(Mask().seg(12.0 + s * 2, 19.5, 12.0 + s * (4 + squat), 21.0, 2.4).seg(12.0 + s * (4 + squat), 21.0, 12.0 + s * 4.5, 24.0, 2.2), 0.7) }
    b.ink(Ink.BLUE) { b.shade(mask { x, y -> y in 13 + squat..19 && abs(x - 12) <= (if (y < 16) 4 else 3) }, 0.5) }
    b.ink(Ink.YELLOW) { for (x in 9..15) b.set(x, 17, 1.0) }
    // the head with clenched teeth, then the arms in front
    val hy = 8 + squat + (if (lift > 0.5) 0 else 0)
    val face = Mask().rect(10, hy, 14, hy + 4).cut(10, hy).cut(14, hy)
    val holes = Mask().cells(11, hy + 1, 13, hy + 1, 11, hy + 3, 12, hy + 3, 13, hy + 3)
    b.front(face, Ink.SKIN, 0.85, holes)
    for (s in intArrayOf(-1, 1)) {
        val ex = 12.0 + s * (if (lift < 0.5) 6.0 else 6.4)
        val ey = if (lift < 0.5) 17.0 else 11.0
        b.ink(Ink.SKIN) { b.shade(Mask().seg(12.0 + s * 4.6, 14.5 + squat, ex, ey, 2.2).seg(ex, ey, 12.0 + s * 5.8, rnd(grip) + 1.0, 1.9), 0.85, over = true) }
    }
    // the bar and its plates
    b.ink(Ink.SILVER) { for (x in 1..23) { val y = rnd(bar(x)) + (if (x > 18) shake else 0); b.set(x, y, 1.0); if (abs(x - 12) < 5 && b.a[(y + 1) * 25 + x] > 0 && y + 1 < hy) b.set(x, y + 1, 0.0) } }
    for (s in intArrayOf(-1, 1)) {
        for ((d, h) in listOf(9 to 4, 10 to 4, 11 to 2)) {
            val x = 12 + s * d
            val y = rnd(bar(x)) + (if (s > 0) shake else 0)
            b.ink(if (d == 11) Ink.SILVER else Ink.RED) { for (k in -h..h) b.set(x, y + k, if (d == 11) 0.5 else if (d == 9) 1.0 else 0.7) }
        }
        b.ink(Ink.SKIN) { for (d in -1..1) for (k in 0..1) b.set(12 + s * 6 + d, rnd(grip) + k, 1.0) }
    }
}

private fun barbellS(b: Buf, t: Double) { // a barbell is pumped under the word, its ends bend
    val p = sin(t / 190)
    val y = rnd(20 + 0.9 * p)
    b.ink(Ink.SILVER) { for (x in 5..19) b.put(x, y, 0.9) }
    for (s in intArrayOf(-1, 1)) b.ink(Ink.RED) { val yy = y + rnd(0.8 * cos(t / 190)); for (k in -2..2) { b.put(12 + s * 5, yy + k, 1.0); b.put(12 + s * 6, yy + k, 0.75) }; for (k in -1..1) b.put(12 + s * 7, yy + k, 0.5) }
}

// --- strong: an ant carries a whole burger ------------------------------------------------------------------------------------------------

private fun ant(b: Buf, t: Double) {
    val step = tk(t, 110.0) % 2
    val slip = if (t < 650) 0.0 else if (t < 1000) 3 * ease(up(t, 650.0, 250.0)) else 3 * (1 - ease(up(t, 1000.0, 130.0)))
    val bob = if (step == 0) 0 else 1
    fun layer(half: Int, y: Int, dx: Double, rgb: Int, v: (Int) -> Double) = b.ink(rgb) { for (k in -half..half) b.set(12 + k + rnd(dx), y + bob, v(k)) }
    val top = Mask()
    for ((r, h) in intArrayOf(3, 5, 6, 7).withIndex()) top.rect(12 - h + rnd(slip), r + bob, 12 + h + rnd(slip), r + bob)
    b.ink(Ink.AMBER) { b.shade(top, 0.62) }
    b.ink(Ink.WHITE) { for ((x, y) in listOf(10 to 1, 14 to 1, 8 to 2, 12 to 2, 16 to 2)) b.set(x + rnd(slip), y + bob, 0.0) }
    layer(8, 4, slip * 0.6, Ink.LIME) { 1.0 }
    layer(8, 5, slip * 0.6, Ink.LIME) { k -> if (Math.floorMod(k, 4) < 2) 0.9 else 0.0 }
    layer(7, 6, slip * 0.3, Ink.BROWN) { 0.28 }
    layer(7, 7, slip * 0.3, Ink.BROWN) { 0.28 }
    layer(7, 8, 0.0, Ink.YELLOW) { k -> if (k in -5..-3 || k in 2..5) 1.0 else 0.0 }
    layer(7, 9, 0.0, Ink.AMBER) { 0.8 }
    layer(6, 10, 0.0, Ink.AMBER) { 0.5 }
    // the ant under it: belly, waist, head; six legs in two threes
    b.ink(Ink.RED) {
        for (near in booleanArrayOf(false, true)) for (i in 0..2) {
            val x = 11.0 + i * 1.6
            val fwd = (i + step + (if (near) 0 else 1)) % 2 == 0
            val knee = doubleArrayOf(7.5, 12.0, 17.0)[i]
            val foot = doubleArrayOf(5.0, 11.0, 19.0)[i] + (if (fwd) 1.3 else -1.3)
            b.soft(x, 17.0, knee, 18.6, if (near) 0.9 else 0.25); b.soft(knee, 18.6, foot, 23.0, if (near) 1.0 else 0.28)
        }
        b.shade(Mask().ellipse(5.6, 15.0, 4.2, 2.5), 0.8, over = true)
        b.shade(Mask().ellipse(12.4, 15.6, 2.3, 1.5), 0.8, over = true)
        b.shade(Mask().circle(17.6, 15.0, 2.4), 0.95, Mask().cells(19, 14), over = true)
        b.set(10, 15, 0.5); b.set(15, 15, 0.5)
        b.soft(19.0, 12.8, 20.5, 11.0, 1.0); b.soft(20.5, 11.0, 23.0, 12.0 + step, 1.0)
    }
}

private fun antS(b: Buf, t: Double) { // an ant runs under the word with a crumb on its back
    val x = rnd(-6 + (t / 60) % 34)
    val s = tk(t, 110.0) % 2
    b.ink(Ink.AMBER) { for (d in 0..4) for (y in 17..18) b.put(x + d, y, if (y == 17) 1.0 else 0.6) }
    b.ink(Ink.RED) {
        b.sprite(listOf("##....##", "##.##.##"), x - 1, 20, 0.95); b.put(x + 1, 21, 0.8); b.put(x + 4, 21, 0.8)
        for (i in 0..2) b.put(x + i * 2 + (if ((i + s) % 2 == 0) 0 else 1), 22, 0.8)
    }
}

// --- strong: arm wrestling ------------------------------------------------------------------------------------------------------------------

private fun wrestle(b: Buf, t: Double) {
    val give = -0.12 * ease(up(t, 250.0, 250.0)) + 1.0 * ease(up(t, 700.0, 260.0)).let { it * it } * 1.0
    val strain = if (t < 700 && tk(t, 55.0) % 2 == 0) 0.5 else 0.0
    val a = -PI / 2 + give * 0.95
    val gx = 12.0 + 12.5 * cos(a) * 0.75 + strain
    val gy = 19.5 + 12.5 * sin(a) * (1 - 0.0) + 0.0
    val thud = if (t in 960.0..1060.0) 1 else 0
    for (s in intArrayOf(1, -1)) { // the far one loses, the near one in front
        val ex = 12.0 + s * 7
        val arm = Mask().seg(ex, 18.5, 12.0 + s * 13.5, 11.5, 4.4) // the upper arm goes off the edge
        val mx = ex + (gx - ex) * 0.45
        val my = 18.5 + (gy - 18.5) * 0.45
        arm.seg(ex, 18.5, mx, my, 4.4).seg(mx, my, gx, gy, 3.4)
        if (s > 0) b.ink(Ink.SKY) { b.shade(arm.circle(gx + 1.2, gy, 3.4), 0.34) }
        else b.front(arm.fill { x, y -> hypot((x - gx) / 4.1, (y - gy) / 3.5) <= 1 }, Ink.SKIN, 0.78)
    }
    for (i in 0..2) for (x in rnd(gx)..rnd(gx) + 3) b.set(x, rnd(gy) - 2 + i * 2, 0.0) // its fingers round the other fist
    b.ink(Ink.AMBER) { for (x in 0..24) { b.set(x, 21 + thud, 1.0); b.set(x, 22 + thud, 0.4); b.set(x, 20 + thud, 0.0) } }
    val q = up(t, 950.0, 350.0)
    if (q > 0 && q < 1) b.ink(Ink.YELLOW) { for (k in 0..2) { val g = -0.5 - k * 0.55; b.soft(19 + (3 + 3 * q) * cos(g), 12 + (3 + 4 * q) * sin(g), 19 + (5 + 5 * q) * cos(g), 12 + (5 + 5 * q) * sin(g), 1 - 0.5 * q) } }
}

private fun wrestleS(b: Buf, t: Double) { // two arms strain under the word, now one gives, now the other
    val g = 3.2 * sin(t / 330) + (if (tk(t, 60.0) % 2 == 0) 0.3 else 0.0)
    for (s in intArrayOf(-1, 1)) b.ink(if (s < 0) Ink.SKIN else Ink.SKY) { for (d in 0..1) b.soft(12.0 + s * 6 + d * s, 23.0, 12 + g + d * s, 18.6, if (s < 0) 0.95 else 0.5) }
    b.ink(Ink.SKIN) { b.disc(12 + g, 18.3, 1.5, 1.0) }
    b.ink(Ink.AMBER) { for (x in 5..19) b.put(x, 23, 0.6) }
}

// --- strong: a gorilla beats its chest -----------------------------------------------------------------------------------------------------

/** The right half of a gorilla from its middle column on: b fur, l the face, M the muzzle, c the chest, T a fang, _ dark. */
private val GORILLA = listOf(
    "bbb", "bbbbb", "bbbbbb", "bblllbb", "blllllb", "bl__llb", "ll__llb", "MMMM_bb", "M_MMM_bb", "MMMMM_bbbb", "____M_bbbbb", "MMMM_bbbbbbb",
    "_____bbbbbbb", "bbbbbbbbbbbb", "_ccccbbbbbbb", "_cccccbbbbbb", "_cccccbbbbb", "_ccccbbbbbb", "_____bbbbbb", "bbbbbbbbbb", "bbbbbbbbbb", "bbbbbbbbb", "bbbbbbbb", "bbbbb",
)
private val GORILLA_KEY = mapOf('b' to P(Ink.INDIGO, 0.24), 'l' to P(Ink.SKIN, 0.7), 'M' to P(Ink.SKIN, 1.0), 'c' to P(Ink.SKIN, 0.5), 'T' to P(Ink.WHITE, 1.0))
private fun gorilla(b: Buf, t: Double) {
    val beat = if (t < 260) -1 else tk(t - 260, 150.0)
    val side = if (beat % 2 == 0) -1 else 1
    val calm = GORILLA.toMutableList().also { if (beat >= 0) { it[10] = "__T_M_" + it[10].drop(6); it[11] = "____M_" + it[11].drop(6); it[12] = "MMMM__" + it[12].drop(6) } }
    b.art(calm.map { r -> r.drop(1).reversed().padStart(12, '.') + r.padEnd(13, '.') }, 0, 0, GORILLA_KEY)
    for (s in intArrayOf(-1, 1)) {
        val on = beat >= 0 && s == side
        val fx = 12.0 + s * (if (on) 4 else 8)
        val fy = if (on) 16.0 else 13.0
        b.front(Mask().seg(12.0 + s * 10.5, 21.0, fx, fy, 3.6), Ink.INDIGO, 0.42)
        b.front(Mask().circle(fx, fy, 2.7), Ink.SKIN, if (on) 1.0 else 0.75, Mask().cells(rnd(fx) - 1, rnd(fy) + 1, rnd(fx) + 1, rnd(fy) + 1))
    }
}

private val APE_S = listOf(".#####.", "#######", "#..#..#", ".#####.", ".#...#.", "..###..")

private fun gorillaS(b: Buf, t: Double) { // two fists drum by turns under the word
    val k = tk(t, 300.0) % 2
    val near = t % 300 < 190
    b.ink(Ink.INDIGO) { b.sprite(APE_S, 9, 17 + (if (near) 1 else 0), 0.6) }
    b.ink(Ink.SKIN) { for (s in intArrayOf(-1, 1)) { val on = (k == 0) == (s < 0) && near; val x = 12 + s * (if (on) 5 else 7) - 1; val y = if (on) 20 else 18; for (dy in 0..2) for (dx in 0..2) if (dx != 1 || dy != 2) b.set(x + dx, y + dy, if (on) 1.0 else 0.6) } }
}

// --- strong: the high striker ----------------------------------------------------------------------------------------------------------------



private fun striker(b: Buf, t: Double) {
    val hit = 420.0
    val ring = 720.0
    val rise = up(t, hit, ring - hit).let { 1 - (1 - it) * (1 - it) }
    val puck = if (t < ring + 90) 20 - rnd(14 * rise) else 6 + rnd(14 * up(t, ring + 90, 650.0).let { it * it })
    // the tower: two rails, marks, the puck, the bell on top
    b.ink(Ink.SILVER) { for (y in 5..21) { b.put(14, y, 0.7); b.put(20, y, 0.5) } }
    b.ink(Ink.AMBER) { for (y in 7..20 step 3) for (x in 18..19) b.put(x, y, if (y >= puck) 0.8 else 0.25) }
    b.ink(Ink.RED) { for (y in puck..puck + 1) for (x in 16..17) b.set(x, y, 1.0); for (y in puck + 2..21) for (x in 16..17) b.set(x, y, 0.22) }
    val clang = t in ring..ring + 560
    val j = if (clang && tk(t, 50.0) % 2 == 0) 1 else 0
    b.ink(Ink.YELLOW) { b.sprite(listOf("..###..", ".#####.", ".#####.", "#######"), 13 + j, 1, if (clang) 1.0 else 0.6) }
    if (clang) b.ink(Ink.YELLOW) { val k = (tk(t - ring, 110.0) % 2) * 2.0; b.soft(11 - k, 4.0, 8 - k, 4.5, 1.0); b.soft(11 - k, 2.0, 9 - k, 1.0, 1.0) }
    // a huge mallet swings down on the pad
    val swing = up(t, hit - 110, 110.0).let { it * it }
    val a = if (t < hit - 110) -0.8 - 0.3 * ease(up(t, 80.0, 230.0)) else -1.1 * (1 - swing)
    val py = 15 + 3 * swing - (if (t in hit + 40..hit + 130) 1 else 0)
    val mx = -1.0 + 10.5 * cos(a)
    val my = py + 10.5 * sin(a)
    b.front(Mask().seg(-1.0, py, mx, my, 1.7), Ink.BROWN, 0.6)
    b.front(turned(mx, my, a) { u, v -> abs(u) <= 2.2 && abs(v) <= 4.1 }, Ink.SILVER, 0.85)
    b.ink(Ink.SILVER) { val rims = turned(mx, my, a) { u, v -> abs(u) <= 2.2 && abs(abs(v) - 2.4) <= 0.5 }; Grid.each { x, y -> if (rims[x, y]) b.set(x, y, 0.15) } }
    b.ink(Ink.AMBER) { for (x in 5..20) { b.set(x, 22, 0.9); b.set(x, 23, 0.4) } }
}

private fun strikerS(b: Buf, t: Double) { // a puck runs up the scale under the word and rings the bell
    val q = t % 1000
    val k = rnd(if (q < 350) 13 * ease(q / 350) else 13 * (1 - ease(up(q, 520.0, 420.0))))
    b.ink(Ink.SILVER) { for (x in 4..18) b.put(x, 22, 0.4) }
    b.ink(Ink.RED) { for (x in 4..4 + k) b.put(x, 20, 0.35); for (d in 0..1) for (y in 19..21) b.set(4 + k + d, y, 1.0) }
    val clang = q in 330.0..700.0
    b.ink(Ink.YELLOW) { b.sprite(listOf(".#.", "###", "###"), 19, 18 + (if (clang && tk(t, 50.0) % 2 == 0) 1 else 0), if (clang) 1.0 else 0.55) }
}

// --- strong: a superhero flies up, fist first ----------------------------------------------------------------------------------------------

private fun hero(b: Buf, t: Double) {
    // he comes in from below, gathers himself and darts on
    val on = -9 * (1 - ease(up(t, 0.0, 260.0))) - 1.8 * sin(up(t, 620.0, 260.0) * PI) + 0.35 * sin(t / 170)
    val r2 = 0.7071
    val n = rnd(on * r2) // whole cells along the diagonal keep him crisp
    val cx = 11.0 + n
    val cy = 13.0 - n
    fun px(u: Double, v: Double) = cx + (u + v) * r2
    fun py(u: Double, v: Double) = cy + (v - u) * r2
    fun shape(fn: (u: Double, v: Double) -> Boolean) = turned(cx, cy, -PI / 4, fn) // u: the way he flies, v: to his right
    // the cape: wide, its hem waves; lit along the folds
    val cape = shape { u, v -> u <= 1.0 && u >= -9.5 + 1.2 * sin(v * 0.8 + t / 80) && abs(v - 0.9 * sin(u * 0.5 + t / 90) * min(1.0, -u / 5)) <= 5.0 - u * 0.62 }
    val fold = shape { u, v -> sin(v * 1.25 / (1 - u * 0.07) + t / 110) > 0.1 }
    b.ink(Ink.RED) { Grid.each { x, y -> if (cape[x, y]) b.put(x, y, if (fold[x, y]) 0.5 else 0.24) } }
    val arm = Mask().seg(px(0.0, 2.8), py(0.0, 2.8), px(9.5, 1.9), py(9.5, 1.9), 2.1)
    val trunk = shape { u, v -> u in -3.2..1.6 && abs(v) <= 3.2 + u * 0.2 }
    val legs = shape { u, v -> u in -12.0..-5.4 && abs(v) in 0.9..2.9 }
    val pants = shape { u, v -> u in -5.8..-4.2 && abs(v) <= 2.9 }
    val boots = shape { u, v -> u in -12.0..-8.4 && abs(v) in 0.9..2.9 }
    val fist = mask { x, y -> hypot(x - rnd(px(10.6, 1.7)) + 0.0, y - rnd(py(10.6, 1.7)) + 0.0) <= 2.0 }
    val hx = rnd(px(3.9, -2.8))
    val hy = rnd(py(3.9, -2.8))
    val head = mask { x, y -> hypot(x - hx + 0.0, y - hy + 0.0) <= 3.2 }
    b.off(wide(Mask().add(arm).add(trunk).add(legs).add(pants).add(fist).add(head)))
    b.flat(legs, Ink.BLUE, 0.6); b.flat(arm, Ink.BLUE, 0.75); b.flat(trunk, Ink.BLUE, 0.6)
    b.flat(pants, Ink.RED, 1.0); b.flat(boots, Ink.RED, 1.0)
    b.flat(shape { u, v -> abs(u + 0.8) + abs(v) <= 1.5 }, Ink.YELLOW, 1.0)
    b.off(wide(fist)); b.flat(fist, Ink.SKIN, 1.0)
    b.off(wide(head)); b.flat(head, Ink.SKIN, 0.95)
    b.ink(Ink.BROWN) { for (y in -3..-2) for (x in -2..2) if (head[hx + x, hy + y]) b.set(hx + x, hy + y, 0.3) }
    for (x in intArrayOf(0, 2)) b.set(hx + x, hy, 0.0)
    for (x in 0..1) b.set(hx + x, hy + 2, 0.0)
    // the air rushes past
    if (t > 300) b.ink(Ink.WHITE) { for ((i, v) in doubleArrayOf(-9.5, 9.0, -7.0).withIndex()) { val k = (t / (if (t > 750) 240 else 420) + i * 0.37) % 1.0; val u = 10 - 18 * k; val x = 12 + (u + v) * r2; val y = 12 + (v - u) * r2; b.soft(x, y, x - 3.0, y + 3.0, 0.75, 0.15) } }
}

private fun heroS(b: Buf, t: Double) { // a little hero flies over the word, fist first
    val x = rnd(-8 + (t / 45) % 40)
    val w = tk(t, 90.0) % 2
    b.ink(Ink.RED) { for (d in 0..4) for (y in 2..3) b.put(x + d, y + (if ((d + w) % 3 == 0) 1 else 0) - (if (d < 2) 1 else 0), 0.6) }
    b.ink(Ink.BLUE) { for (d in 0..7) b.put(x + d, 5 - (if (d > 3) 1 else 0), 0.9) }
    b.ink(Ink.SKIN) { for (d in 0..1) for (y in 1..2) b.put(x + 6 + d, y, 1.0); b.put(x + 9, 4, 1.0); b.put(x + 8, 4, 0.9) }
}

// --- go: a signpost with two arrow boards, one spins round the post -----------------------------------------------------------------------

private val BOARD = listOf("##########....", ".###########..", "..############", ".###########..", "##########....")

private fun signpost(b: Buf, t: Double) {
    b.ink(Ink.BROWN) { for (y in 0..24) for (x in 11..13) b.put(x, y, if (x == 11) 0.7 else if (x == 12) 0.45 else 0.25) }
    val spin = 4 * PI * (1 - ease(up(t, 150.0, 1000.0)))
    val settle = if (t in 1150.0..1500.0) 0.35 * sin((t - 1150) / 55) * (1 - up(t, 1150.0, 350.0)) else 0.0
    for ((y0, s, turn) in listOf(Triple(4, 1, 1.0), Triple(14, -1, cos(spin + settle)))) { // the board turned edge on is narrow
        val flat = if (abs(turn) < 0.12) 0.12 else turn
        val m = mask { x, y -> val k = rnd((x - 12) / flat * s) + 4; BOARD.getOrNull(y - y0)?.getOrNull(k) == '#' }
        b.off(wide(m))
        b.ink(if (s > 0) Ink.AMBER else Ink.CREAM) { Grid.each { x, y -> if (m[x, y]) b.set(x, y, if (y == y0) 1.0 else if (y == y0 + 4) 0.55 else 0.85) } }
    }
}

private fun signpostS(b: Buf, t: Double) { // an arrow over the word points this way and that
    val right = tk(t, 500.0) % 2 == 0
    val push = if (t % 500 in 120.0..260.0) 1 else 0
    b.ink(Ink.AMBER) { val rows = listOf("......#..", "########.", "#########", "########.", "......#.."); b.sprite(rows.map { if (right) it else it.reversed() }, 8 + (if (right) push else -push), 1, 0.95) }
    b.ink(Ink.BROWN) { for (y in 6..7) b.put(12, y, 0.7) }
}

// --- go: a hiker with a backpack and a stick ---------------------------------------------------------------------------------------------------

private val HIKER = listOf(
    "......hhhhh.....", "......hhhhh.....", "....hhhhhhhhh...", "......ffff......", "......ff_ff.....", "......ffff......", ".......ff.......", "wwww_ssss.......", "wwww_sssss......",
    "pppp_sssssss....", "pppp_ss__sssss..", "pppp_ss____ssff.", "pppp_sssss......", "pppp_sssss......",
)
private val HIKER_KEY = mapOf('h' to P(Ink.GREEN, 0.6), 'f' to P(Ink.SKIN, 1.0), 's' to P(Ink.RED, 0.8), 'p' to P(Ink.AMBER, 0.5), 'w' to P(Ink.CREAM, 1.0))

/** A leg from ([x], [y]) at phase [p] (radians) of its step: thigh, shin, boot. */
private fun Buf.leg(x: Double, y: Double, p: Double, len: Double, w: Double, rgb: Int, v: Double, edge: Boolean = true) {
    val swing = sin(p)
    val lift = maxOf(0.0, cos(p))
    val kx = x + len * 0.5 * (0.55 * swing + 0.3 * lift)
    val ky = y + len * 0.48
    val fx = x + len * 0.62 * swing
    val fy = y + len * (1 - 0.2 * lift)
    val m = Mask().seg(x, y, kx, ky, w).seg(kx, ky, fx, fy, w * 0.85).seg(fx, fy, fx + 1.6, fy, 1.4)
    if (edge) front(m, rgb, v) else ink(rgb) { shade(m, v, over = true) }
}

private fun hiker(b: Buf, t: Double) {
    val p = t / 105
    val o = t / 70
    b.ink(Ink.GREEN) { Grid.each { x, y -> val h = 16.5 + 2.6 * sin((x + o) / 4.2) + 1.2 * sin((x + o) / 2.3); if (y >= h && y < 23) b.put(x, y, 0.15) } }
    b.ink(Ink.AMBER) { for (x in 0..24) b.put(x, 23, if (Math.floorMod(x + tk(t, 40.0), 6) < 4) 0.7 else 0.25) }
    // a stone in the way: he hops over
    val sx = 24 - (t - 350) / 40
    if (t > 350 && sx > -4) b.ink(Ink.SILVER) { b.shade(Mask().ellipse(sx, 22.0, 2.4, 1.8), 0.8) }
    val hop = rnd(-3.0 * sin(up(t, 600.0, 380.0) * PI)) + (if (abs(sin(p)) > 0.7) 1 else 0)
    b.leg(10.0, 15.5 + hop, p + PI, 7.0, 2.2, Ink.BLUE, 0.4)
    b.leg(10.5, 15.5 + hop, p, 7.0, 2.4, Ink.BLUE, 0.85)
    b.art(HIKER, 3, 2 + hop, HIKER_KEY, edge = true)
    b.ink(Ink.BROWN) { b.soft(17.5, 9.0 + hop, 17.5 + 3.5 * cos(p / 2).let { it * it }, 22.0, 0.95) }
}

private fun hikerS(b: Buf, t: Double) { // a little traveller with a bundle on a stick walks on the spot under the word
    val k = tk(t, 140.0) % 2
    b.ink(Ink.GREEN) { for (x in 4..20) b.put(x, 23, if (Math.floorMod(x + tk(t, 70.0), 5) < 3) 0.7 else 0.15) }
    b.ink(Ink.SKIN) { b.sprite(listOf("##", "##"), 12, 17, 1.0) }
    b.ink(Ink.RED) { b.sprite(listOf(".###", ".##.", ".##."), 11, 19, 0.85) }
    b.ink(Ink.AMBER) { b.sprite(listOf("##", "##"), 8, 17 + k, 0.8); b.put(10, 19, 0.8); b.put(11, 19, 0.8) }
    b.ink(Ink.BLUE) { if (k == 0) { b.put(11, 22, 0.9); b.put(14, 22, 0.9) } else { b.put(12, 22, 0.9); b.put(13, 22, 0.6) } }
}

// --- go: a camel walks over the dunes -------------------------------------------------------------------------------------------------------------

private val CAMEL = listOf(
    "..................b.b...", "..................bbbb..", "..................b_bbb.", "..................bbbbbb", "....bb.....bb.....bbbb..", "...bbbb...bbbb....bbb...", "..bbbbbb.bbbbbb...bbb...",
    "..bbbbbbrbbbbbb..bbbb...", ".bbbbbbrrrbbbbb.bbbb....", "bbbbbbbrrrbbbbbbbbbb....", "b.bbbbbrrrbbbbbbbbb.....", "b.bbbbbWWWbbbbbbb.......", "bb.bbbbbbbbbbbbb........",
)

private fun camel(b: Buf, t: Double) {
    val p = t / 125
    val o = t / 60
    b.ink(Ink.AMBER) { Grid.each { x, y -> val h = 21.6 + 1.2 * sin((x + o) / 5.0); if (y >= h) b.put(x, y, if (y - h < 1) 0.55 else 0.2) } }
    val dy = if (sin(p * 2) > 0) 1 else 0
    fun legs(far: Boolean) { for ((i, x) in doubleArrayOf(4.0, 14.0).withIndex()) b.leg(x + (if (far) 2.0 else 0.0), 13.5 + dy, p + i * PI * 0.5 + (if (far) PI else 0.0), 8.0, 2.2, Ink.AMBER, if (far) 0.3 else 0.85, edge = false) }
    legs(true)
    // the head nods by itself
    val nod = if (tk(t, 260.0) % 2 == 0) 0 else 1
    val m = Mask()
    val rug = Mask()
    for (r in CAMEL.indices) for (k in CAMEL[r].indices) {
        val c = CAMEL[r][k]
        val head = k >= 18 && r < 7
        if (c == 'b' || c == '_') m[k, 2 + r + dy + (if (head) nod else 0)] = true
        if (c == 'r' || c == 'W') rug[k, 2 + r + dy] = true
    }
    b.ink(Ink.AMBER) { b.shade(m, 0.72, Mask().cells(19, 4 + dy + nod).add(rug), over = true) }
    legs(false)
    b.ink(Ink.RED) { Grid.each { x, y -> if (rug[x, y]) b.set(x, y, if (y == 13 + dy) 1.0 else if ((x + y) % 2 == 0) 1.0 else 0.25) } }
    // it spits
    val q = up(t, 880.0, 330.0)
    if (q > 0 && q < 1) b.ink(Ink.WHITE) { val x = 22 + 3 * q; b.dot(x, 6.0 + nod + 12 * q * q, 1.0); b.dot(x - 0.8, 5.0 + nod + 12 * q * q, 0.7) }
}

private fun camelS(b: Buf, t: Double) { // a small camel crosses under the word
    val x = rnd(-5 + (t / 75) % 27)
    val k = tk(t, 170.0) % 2
    b.ink(Ink.AMBER) { b.sprite(listOf(".......##", ".#..#..#.", "########.", "#######..", "#.#..#.#.".let { if (k == 0) it else ".#.##.#.." }), x, 18, 0.9) }
    b.ink(Ink.BROWN) { for (xx in 4..20) b.put(xx, 23, 0.4) }
}

// --- go: a wind-up robot marches ------------------------------------------------------------------------------------------------------------------

private val ROBOT_BODY = listOf(
    "......a......", ".....a_a.....", "......m......", "..mmmmmmmmm..", "..m___m___m..", "mmm_e_m_e_mmm", "..m___m___m..", "..mmmmmmmmm..", "..mg_g_g_gm..", "..mmmmmmmmm..",
    ".............", "..bbbbbbbbb..", "..bbbbbbbbb..", "..bb_____bb..", "..bb_r_y_bb..", "..bb_____bb..", "..bbbbbbbbb..",
)

private fun robot(b: Buf, t: Double) {
    val step = tk(t, 190.0)
    val q = (t % 190) / 190
    val lift = rnd(3 * sin(min(1.0, q * 1.25) * PI))
    val tilt = if (lift > 1) (if (step % 2 == 0) 1 else -1) else 0
    val blink = t in 1000.0..1120.0
    // the key in its side turns: a bow that goes from wide to narrow
    val w = cos(t / 120)
    b.ink(Ink.SILVER) {
        for (x in 17..19) b.set(x, 15, 0.8)
        for (s in intArrayOf(-1, 1)) { val r = rnd(abs(w) * 4); for (y in 0..r) { b.set(20, 15 + s * y, 1.0); b.set(22, 15 + s * y, if (y in 1 until r) 1.0 else 0.6) ; b.set(21, 15 + s * y, if (y == r || y == 0) 1.0 else 0.0) } }
    }
    // legs, then arms against them
    for (s in intArrayOf(-1, 1)) {
        val up = if ((step % 2 == 0) == (s < 0)) lift else 0
        b.ink(Ink.SILVER) { for (y in 18..21) for (x in -1..1) b.set(10 + s * 3 + x, y - up, if (y % 2 == 0) 0.9 else 0.35) }
        b.ink(Ink.RED) { for (y in 22..23) for (x in -2..2) b.set(10 + s * 3 + x, y - up, if (y == 22) 1.0 else 0.6) }
        val arm = if ((step % 2 == 0) == (s > 0)) lift else 0
        b.ink(Ink.SILVER) { for (y in 12..17) for (x in 0..1) b.set(10 + s * 6 + s * x, y - arm, if (y >= 16) 1.0 else 0.45) }
    }
    b.art(ROBOT_BODY, 4 + tilt, 1, mapOf('a' to P(Ink.RED, 1.0), 'm' to P(Ink.CYAN, 0.75), 'e' to P(Ink.YELLOW, if (blink) 0.1 else 1.0), 'g' to P(Ink.WHITE, 1.0), 'b' to P(Ink.CYAN, 0.55), 'r' to P(Ink.RED, if (step % 2 == 0) 1.0 else 0.3), 'y' to P(Ink.YELLOW, if (step % 2 == 0) 0.3 else 1.0)))
}

private fun robotS(b: Buf, t: Double) { // a key turns over the word
    val w = cos(t / 190)
    val r = rnd(abs(w) * 5)
    b.ink(Ink.AMBER) {
        for (x in 12 - r..12 + r) for (y in 1..3) if (y != 2 || abs(x - 12) !in 2 until r) b.put(x, y, if (w > 0) 1.0 else 0.65)
        for (y in 4..7) b.put(12, y, 0.8)
        b.put(13, 6, 0.7 * abs(w)); b.put(13, 7, 0.7 * abs(w))
    }
}

// --- go: rails run to the horizon --------------------------------------------------------------------------------------------------------------------

private fun rails(b: Buf, t: Double) {
    val hy = 8.0
    val rise = ease(up(t, 150.0, 900.0))
    val sun = hy + 2 - 3.5 * rise
    // the sun between two hills
    b.ink(Ink.YELLOW) { Grid.each { x, y -> if (y < hy && hypot(x - 12.0, y - sun) <= 5.2) b.put(x, y, if (rnd(sun) + 2 == y || rnd(sun) + 4 == y) 0.3 else 0.95) } }
    b.ink(Ink.INDIGO) { Grid.each { x, y -> if (y < hy + 1 && y > hy - 1 - 2.4 * abs(sin(x / 4.0 + 0.4)) * (abs(x - 12) / 12.0)) b.set(x, y, if (y == 8) 0.5 else 0.22) } }
    // sleepers come at us, thicker and wider
    val o = (t / 170) % 1.0
    for (i in 0..9) {
        val z = 1.0 + (i + 1 - o) * 0.75
        val y0 = hy + 18.5 / z
        val y1 = hy + 18.5 / (z + 0.26)
        val half = 14.5 / z
        b.ink(Ink.BROWN) { Grid.each { x, y -> if (y > hy && y <= y0 && y > y1 - 0.15 && abs(x - 12) <= half) b.put(x, y, 0.42) } }
    }
    for (s in intArrayOf(-1, 1)) for (y in 9..24) { // the rails, a dark gap beside each
        val c = 12 + s * (y - hy) * 0.6
        val w = 0.35 + (y - hy) * 0.06
        for (x in rnd(c - w - 1)..rnd(c + w + 1)) b.set(x, y, 0.0)
        b.ink(Ink.ICE) { for (x in rnd(c - w)..rnd(c + w)) b.set(x, y, 1.0) }
    }
    // telegraph poles go by
    b.ink(Ink.SILVER) {
        for (i in 0..2) {
            val z = 1.0 + (i + 1 - (t / 560) % 1.0) * 1.7
            for (s in intArrayOf(-1, 1)) { val x = rnd(12 + s * 15 / z); val foot = rnd(hy + 12 / z); val h = rnd(14 / z); for (y in foot - h..foot) b.set(x, y, 0.7); for (d in -rnd(2 / z)..rnd(2 / z)) b.set(x + d, foot - h + 1, 0.7) }
        }
    }
}

private fun railsS(b: Buf, t: Double) { // rails and sleepers run under the word
    val o = tk(t, 60.0)
    b.ink(Ink.BROWN) { for (x in 2..22) if (Math.floorMod(x + o, 4) < 2) for (y in 18..22) b.put(x, y, 0.4) }
    b.ink(Ink.ICE) { for (x in 2..22) { b.put(x, 19, 1.0); b.put(x, 21, 1.0) } }
}

// --- go: the navigator's arrow drives along the route -----------------------------------------------------------------------------------------------------

private val ROUTE = arrayOf(0.0 to 9.0, 0.0 to -13.0, 13.0 to -13.0, 13.0 to -32.0)
private val CURSOR = listOf("....#....", "....#....", "...###...", "...###...", "..#####..", "..#####..", ".#######.", ".###.###.", "###...###", "#.......#")
private val PIN = listOf("..#####..", ".#######.", "###___###", "###___###", "###___###", ".#######.", "..#####..", "...###...", "....#....")

private fun route(b: Buf, t: Double) {
    val s = 40 * ease(up(t, -200.0, 1600.0))
    fun turn(at: Double) = ease((s - at + 3) / 6)
    val px = clamp(s - 13, 0.0, 13.0)
    val py = if (s < 13) -s else if (s < 26) -13.0 else -13 - (s - 26)
    val h = PI / 2 * (turn(13.0) - turn(26.0)) // the way we face: 0 is up
    val c = cos(h)
    val si = sin(h)
    Grid.each { x, y ->
        val u = x - 12.0
        val v = y - 16.0
        val wx = px + u * c - v * si
        val wy = py + u * si + v * c
        var d = 99.0
        for (i in 0..2) { val (ax, ay) = ROUTE[i]; val (bx, by) = ROUTE[i + 1]; d = min(d, hypot(wx - clamp(wx, min(ax, bx), maxOf(ax, bx)), wy - clamp(wy, min(ay, by), maxOf(ay, by)))) }
        val street = abs(wx - 13 * rnd(wx / 13)) < 2.2 || abs(wy - 13 * rnd(wy / 13)) < 2.2
        if (d < 1.6) b.ink(Ink.BLUE) { b.put(x, y, 0.62) } else if (d > 2.5 && !street) b.ink(Ink.GREEN) { b.put(x, y, 0.16) }
    }
    // the pin stands at the end of the route
    val ex = 13 - px
    val ey = -31 - py
    val qx = 12 + ex * c + ey * si
    val qy = 16 - ex * si + ey * c
    val hop = rnd(2 * abs(sin(t / 130)))
    if (qy > -3) b.art(PIN, rnd(qx) - 4, rnd(qy) - 8 - hop, mapOf('#' to P(Ink.RED, 0.95)), edge = true)
    b.art(CURSOR, 8, 12, mapOf('#' to P(Ink.WHITE, 1.0)), edge = true)
}

private fun routeS(b: Buf, t: Double) { // a dotted way under the word, an arrow follows it to the pin
    val x = rnd(3 + (t / 70) % 14)
    b.ink(Ink.BLUE) { for (xx in 4..17) if (xx % 2 == 0) b.put(xx, 21, if (xx > x) 0.7 else 0.2) }
    b.ink(Ink.WHITE) { b.sprite(listOf("#..", "##.", "###", "##.", "#.."), x - 1, 19, 1.0) }
    b.ink(Ink.RED) { b.sprite(listOf("###", "#.#", "###", ".#."), 18, 18 - (if (t % 400 < 160) 1 else 0), 0.95) }
}

// --- go: a horse gallops, and over a fence ------------------------------------------------------------------------------------------------------------------

/** Knee and hoof of a horse's leg from its root, four moments of a gallop: reaching, down, pushing off, folded. */
private val FORE = arrayOf(doubleArrayOf(3.5, 1.5, 7.5, 3.0), doubleArrayOf(1.0, 4.0, 1.5, 8.0), doubleArrayOf(-1.5, 3.5, -4.5, 6.5), doubleArrayOf(2.5, 2.5, -0.5, 4.5))
private val HIND = arrayOf(doubleArrayOf(2.5, 3.0, 4.0, 7.5), doubleArrayOf(0.5, 4.0, -1.0, 8.0), doubleArrayOf(-3.0, 3.0, -7.0, 5.0), doubleArrayOf(0.5, 3.0, -2.5, 4.5))

private fun horse(b: Buf, t: Double) {
    val jump = up(t, 720.0, 430.0)
    val air = jump > 0 && jump < 1
    val f = (t / 95) % 4
    val dy = if (air) -5 * sin(jump * PI) else 0.8 * sin(f / 4 * 2 * PI)
    b.ink(Ink.GREEN) { for (x in 0..24) b.put(x, 23, if (Math.floorMod(x + tk(t, 22.0), 7) < 5) 0.6 else 0.15) }
    val fx = 12.0 + (t - 930) / -24.0 // a low fence goes by under it
    if (fx > -4 && fx < 28) b.ink(Ink.SILVER) { for (d in intArrayOf(-2, 2)) for (y in 18..22) b.put(rnd(fx) + d, y, 1.0); for (d in -3..3) { b.put(rnd(fx) + d, 19, 0.9); b.put(rnd(fx) + d, 21, 0.9) } }
    fun leg(set: Array<DoubleArray>, x: Double, y: Double, ph: Double, v: Double, w: Double) {
        val i = ph.toInt() % 4
        val k = ease(ph - floor(ph))
        val p = if (air) (if (set === FORE) doubleArrayOf(3.0, 1.0, 5.0, 3.5) else doubleArrayOf(-3.0, 1.5, -6.0, 3.0)) else DoubleArray(4) { set[i][it] + (set[(i + 1) % 4][it] - set[i][it]) * k }
        b.front(Mask().seg(x, y, x + p[0], y + p[1], w).seg(x + p[0], y + p[1], x + p[2], y + p[3], w * 0.72), Ink.BROWN, v)
    }
    val y = 12.5 + dy
    leg(HIND, 6.5, y + 1, f + 0.8, 0.35, 2.2); leg(FORE, 14.0, y + 1, f + 1.2, 0.35, 2.0)
    // the tail streams
    b.ink(Ink.CREAM) { for (i in 0..6) { val w = sin(i * 0.8 - t / 70); for (d in 0..(if (i < 5) 2 else 1)) b.put(rnd(5.5 - i), rnd(y - 2 + i * 0.35 + w * i * 0.22) + d, 0.6 + 0.25 * w) } }
    val lean = if (air) -0.8 + 1.6 * jump else 0.0
    val body = Mask().ellipse(7.5, y - lean * 0.6, 3.6, 3.2).ellipse(11.0, y, 4.5, 2.6).ellipse(14.0, y + lean * 0.5, 3.0, 3.0)
    body.seg(14.5, y - 1.0, 18.5, y - 6.5, 3.8).seg(18.5, y - 7.0, 22.2, y - 3.8, 2.7).cells(rnd(17.6), rnd(y - 9.5), rnd(17.6), rnd(y - 8.6), rnd(18.6), rnd(y - 8.6))
    b.front(body, Ink.BROWN, 0.72, Mask().cells(19, rnd(y - 7.0)))
    leg(HIND, 7.0, y + 1.5, f, 0.8, 2.6); leg(FORE, 14.5, y + 1.5, f + 0.4, 0.8, 2.2)
    b.ink(Ink.CREAM) { for (i in 0..5) { val w = sin(i * 1.1 - t / 60); for (d in 0..2) b.set(rnd(16.6 - i * 0.8) - d, rnd(y - 8.2 + i * 1.1 + w * 0.5), if (d == 0) 1.0 else 0.65) } } // the mane
}

private val HORSE_S = listOf(
    listOf("........#..", ".......####", "#.....##..#", ".#######...", ".#######...", "#.#....#.#.", "#........#."),
    listOf("........#..", ".......####", ".#....##..#", "########...", ".#######...", "..##.##....", "...#.#....."),
)
private fun horseS(b: Buf, t: Double) { // a little horse gallops under the word
    val k = tk(t, 130.0) % 2
    b.ink(Ink.BROWN) { b.sprite(HORSE_S[k], 7, 17, 0.95) }
    b.ink(Ink.GREEN) { for (x in 4..20) if (Math.floorMod(x + tk(t, 35.0), 6) < 3) b.put(x, 23, 0.6) }
}

// --- go: a kick scooter, two pushes and a glide ---------------------------------------------------------------------------------------------

private val RIDER_HEAD = listOf("..hhhhh.", ".hhhhhhh", ".hhhhhhhh", ".ffff_f.", ".fffffff", "..fffff.")
private val TYRE = listOf(listOf(".###.", "#.#.#", "#####", "#.#.#", ".###."), listOf(".###.", "##.##", "#.#.#", "##.##", ".###."))

private fun scooter(b: Buf, t: Double) {
    val glide = t > 900
    val q = (t / 450) % 1.0 // a push: back along the ground, then forward in the air
    val back = if (q < 0.5) ease(q * 2) else 1 - ease(q * 2 - 1)
    val lift = if (q < 0.5) 0.0 else sin((q - 0.5) * 2 * PI)
    val g = ease(up(t, 900.0, 160.0))
    val fx = (8.0 - 6.0 * back) * (1 - g) + 0.6 * g
    val fy = (21.5 - 2.0 * back - 2.5 * lift) * (1 - g) + 15.5 * g
    b.ink(Ink.GREEN) { for (x in 5..19) b.put(x, 23, if (Math.floorMod(x + tk(t, 32.0), 6) < 4) 0.6 else 0.1) }
    // the scarf flies
    b.ink(Ink.RED) { for (k in 0..9) { val w = rnd(1.3 * sin(k * 0.75 - t / 65) * min(1.0, k / 3.0)); for (d in 0..1) b.put(10 - k, 7 + w + d, if (k < 8) 0.95 else 0.6) } }
    // the scooter: stem, handlebar, deck, wheels
    b.ink(Ink.CYAN) {
        b.sprite(TYRE[tk(t, 80.0) % 2], 5, 18, 1.0); b.sprite(TYRE[tk(t, 80.0) % 2], 15, 18, 1.0)
        for (y in 9..17) b.put(if (y < 13) 16 else 17, y, 0.9)
        for (x in 14..18) b.put(x, 8, 1.0)
        for (x in 10..14) b.put(x, 20, 1.0)
    }
    // who rides: the leg on the deck, the leg that pushes, the body leaning on, the arm to the bar
    b.flat(Mask().seg(10.5, 13.5, 12.2, 16.0, 2.0).seg(12.2, 16.0, 11.6, 18.0, 2.0).rect(11, 18, 13, 18), Ink.BLUE, 0.42)
    val kx = (9.0 + fx) / 2 + 0.9 * (1 - g)
    val ky = (13.5 + fy) / 2
    val leg = Mask().seg(9.0, 13.5, kx, ky, 2.4).seg(kx, ky, fx, fy, 2.0).seg(fx, fy, fx + (if (glide) 0.0 else 1.6), fy + (if (glide) 1.4 else 0.0), 1.6)
    b.off(wide(leg)); b.flat(leg, Ink.BLUE, 0.9)
    b.flat(Mask().poly(8.6, 7.6, 12.9, 7.6, 12.4, 11.0, 11.4, 14.2, 7.6, 14.2), Ink.YELLOW, 0.62)
    b.ink(Ink.YELLOW) { for (x in 11..14) { b.set(x, 11, 0.0); b.set(x, 10, 1.0); b.set(x, 9, if (x > 12) 1.0 else 0.62) } }
    b.ink(Ink.CYAN) { for (x in 14..18) b.set(x, 8, 1.0) }
    b.art(RIDER_HEAD, 8, 1, mapOf('h' to P(Ink.VIOLET, 0.45), 'f' to P(Ink.SKIN, 1.0)))
    b.ink(Ink.RED) { for (x in 10..14) b.set(x, 7, 1.0) }
}

private val SCOOTER_S = listOf(
    listOf("...##.....", "...##..##.", "..#######.", "..##....#.", "..#.#...#.", ".#.######.", ".##.....##"),
    listOf("...##.....", "...##..##.", "..#######.", "..##....#.", "..##....#.", "..#######.", ".##.....##"),
)

private fun scooterS(b: Buf, t: Double) { // a little scooter rolls under the word, a foot pushes
    b.ink(Ink.YELLOW) { b.sprite(SCOOTER_S[tk(t, 200.0) % 2], 7, 17, 0.95) }
    b.ink(Ink.RED) { for (k in 0..4) b.put(8 - k, 19 + rnd(0.8 * sin(k * 1.1 - t / 70)), 0.9) }
}

// --- go: an escalator carries people up ----------------------------------------------------------------------------------------------------------------------------

private val RIDERS = listOf(
    listOf(".##.", ".##.", "....", "####", "####", "####", ".##.", ".##.", ".##."),
    listOf(".##.", ".##.", "....", ".##.", "####", "####", "####", ".##.", ".##."),
)

private fun escalator(b: Buf, t: Double) {
    val o = t / 110 // cells along
    val k = 0.7
    fun top(x: Double) = 21.5 - (x - 1) * k
    // the side of it and the far handrail
    b.ink(Ink.SILVER) { for (x in 0..24) { b.put(x, rnd(top(x + 0.0) - 8.5), 0.4); for (y in rnd(top(x + 0.0)) + 3..24) b.put(x, y, 0.12) } }
    for (n in -1..7) {
        val x = n * 5 + (o % 5) - 5
        val id = n - tk(o, 5.0)
        val y = rnd(top(x + 2))
        val x0 = rnd(x)
        b.ink(Ink.ICE) { for (d in 0..4) { b.set(x0 + d, y, 1.0); for (e in 1..3) b.set(x0 + d, y + e, if (d == 4) 0.0 else 0.32) } }
        if (Math.floorMod(id, 2) == 0) {
            val m = part(RIDERS[Math.floorMod(id / 2, 2)], "#", x0, y - 9)
            b.off(wide(m)); b.ink(Ink.ICE) { for (d in 0..4) b.set(x0 + d, y, 1.0) }
            b.flat(m, if (Math.floorMod(id / 2, 2) == 0) Ink.SKY else Ink.PINK, 0.85)
            b.ink(Ink.SKIN) { for (d in 1..2) for (e in 0..1) b.set(x0 + d, y - 9 + e, 1.0) }
        }
    }
}

private fun escalatorS(b: Buf, t: Double) { // steps go up under the word, someone rides
    val u = (t / 110) % 16
    val o = u % 4
    fun y(n: Int) = 24 - n - (if (o >= 2) 1 else 0)
    b.ink(Ink.ICE) { for (n in 0..5) for (d in 0..3) { val x = rnd(n * 4 + o) + d; if (x in 3..21) { b.put(x, y(n), 0.9); b.put(x, y(n) + 1, 0.25) } } }
    val n = 1 + (u / 4).toInt()
    if (y(n) >= 20) b.ink(Ink.PINK) { b.sprite(listOf("##", "##", "##"), rnd(n * 4 + o) + 1, y(n) - 3, 1.0) }
}
// --- go: a light climbs a mountain road in zigzags -----------------------------------------------------------------------------------------------------------------------

private val BENDS = arrayOf(15.0 to 25.5, 3.5 to 20.3, 19.5 to 15.8, 7.0 to 12.4, 15.0 to 10.0, 12.0 to 8.3)

/** Where the road is after [q] bends, swinging round each one. */
private fun bend(q: Double): Pair<Double, Double> {
    val i = min(BENDS.size - 2, q.toInt())
    val k = q - i
    val (x0, y0) = BENDS[i]
    val (x1, y1) = BENDS[i + 1]
    return x0 + (x1 - x0) * ease(k) to y0 + (y1 - y0) * k
}

private fun zigzag(b: Buf, t: Double) {
    // two snowy peaks, the pass between them, the slope in front
    val left = Mask().poly(6.5, 0.6, 14.0, 10.0, -2.0, 11.0)
    val right = Mask().poly(18.0, 2.6, 25.5, 11.0, 11.0, 11.0)
    for (m in listOf(right, left)) {
        b.off(m)
        val px = if (m === left) 6.5 else 18.0
        val top = if (m === left) 1 else 3
        Grid.each { x, y -> if (m[x, y]) { val snow = y < top + 3 + (x % 2); b.ink(if (snow) Ink.WHITE else Ink.INDIGO) { b.set(x, y, if (snow) (if (x <= px) 1.0 else 0.6) else if (x <= px) 0.42 else 0.2) } } }
    }
    b.ink(Ink.GREEN) { Grid.each { x, y -> if (y > 9.2 - 1.2 * cos((x - 12) / 4.0)) b.set(x, y, 0.13) } }
    val at = up(t, 60.0, 1150.0).let { 1 - (1 - it) * (1 - it * 0.4) } * (BENDS.size - 1)
    for (n in 0..150) { // the road, wide near us and narrow at the pass; lit where the light has been
        val q = n / 150.0 * (BENDS.size - 1)
        val (x, y) = bend(q)
        val w = 0.35 + (y - 8) * 0.088
        val lit = q <= at
        b.ink(if (lit) Ink.AMBER else Ink.SILVER) { Grid.each { cx, cy -> if (abs(cy - y) <= w && abs(cx - x) <= w * 1.8) b.set(cx, cy, if (lit) 0.95 else 0.36) } }
    }
    if (at < BENDS.size - 1.02) {
        val (x, y) = bend(at)
        val r = 0.8 + (y - 8) * 0.09
        b.off(mask { cx, cy -> hypot(cx - x, cy - y) <= r + 1.3 })
        b.ink(Ink.WHITE) { b.disc(x, y, r, 1.0) }
    } else b.ink(Ink.YELLOW) { val k = 0.6 + 0.4 * sin((t - 1200) / 80); b.disc(12.0, 7.5, 1.2, 1.0); for ((dx, dy) in listOf(0 to -4, -3 to -3, 3 to -3)) b.put(12 + dx, 7 + dy, k) }
}
private fun zigzagS(b: Buf, t: Double) { // a light runs along a winding road under the word
    val q = (t / 1100) % 1.0 * 4
    val pts = arrayOf(3 to 19, 8 to 22, 12 to 18, 16 to 22, 21 to 19)
    for (i in 0..3) { val (x0, y0) = pts[i]; val (x1, y1) = pts[i + 1]; b.ink(Ink.SILVER) { b.line(x0, y0, x1, y1, 0.35) }; if (q >= i && q < i + 1) b.ink(Ink.YELLOW) { b.disc(x0 + (x1 - x0) * (q - i), y0 + (y1 - y0) * (q - i), 1.0, 1.0) } }
}

// --- stop: an eight-sided sign with a raised palm slams down -----------------------------------------------------------------------------------

private val PALM = listOf(
    "......##......", "...##.##.##...", "...##.##.##...", "...##.##.##.##", "...##.##.##.##", "...##.##.##.##", "##.##.##.##.##", "##.###########", "##.###########", "##############", ".#############",
    "..############", "...###########", "....#########.", ".....#######..",
)

private fun octagon(x: Int, y: Int, cy: Int, r: Int): Boolean { val u = abs(x - 12); val v = abs(y - cy); return u <= r && v <= r && u + v <= r * 1.42 }

private fun palm(b: Buf, t: Double) {
    val fall = up(t, 0.0, 170.0)
    val cy = if (t < 170) rnd(12 - 13 * (1 - fall * fall)) else if (t in 240.0..330.0) 11 else 12
    val r = if (t in 170.0..240.0) 12 else 11
    b.ink(Ink.RED) { Grid.each { x, y -> if (octagon(x, y, cy, r)) b.put(x, y, if (!octagon(x, y, cy, r - 1)) 1.0 else if (!octagon(x, y, cy, r - 2)) 0.0 else 0.34) } }
    b.tint(Ink.WHITE) { x, y -> !octagon(x, y, cy, r - 1) }
    val push = if (t in 800.0..900.0 || t in 1080.0..1180.0) -1 else 0 // "stop!", twice
    b.art(PALM, 5, cy - 7 + push, mapOf('#' to P(Ink.WHITE, 1.0)), edge = true)
}

private fun palmS(b: Buf, t: Double) { // a little palm pushes twice over the word
    val k = t % 900
    b.ink(Ink.RED) { b.sprite(listOf("...#...", ".#.#.#.", ".#.#.#.", ".#####.", "######.", ".#####."), 9, if (k in 100.0..220.0 || k in 340.0..460.0) 0 else 1, if (k in 100.0..460.0) 1.0 else 0.7) }
}

// --- stop: a road cone with a flashing lamp ---------------------------------------------------------------------------------------------------------

private fun cone(b: Buf, t: Double) {
    val fall = up(t, 0.0, 180.0)
    val dy = if (t < 180) rnd(-12 * (1 - fall * fall)) else if (t in 180.0..300.0) -2 else 0
    val a = if (t < 300) 0.0 else 0.16 * sin((t - 300) / 75) * (1 - up(t, 300.0, 480.0)) // it rocks on its foot
    fun lean(y: Int) = rnd(a * (21 + dy - y)) // whole rows move, so it stays crisp
    val body = mask { x, y -> y - dy in 7..19 && abs(x - 12 - lean(y)) <= 1 + (y - dy - 7) / 2.4 }
    val bands = mask { _, y -> y - dy in 10..12 || y - dy in 15..17 }
    val foot = mask { x, y -> y - dy == 21 && abs(x - 12) <= 9 || y - dy == 22 && abs(x - 12) <= 8 }
    b.ink(Ink.ORANGE) { b.shade(foot, 0.6) }
    b.ink(Ink.ORANGE) { Grid.each { x, y -> if (body[x, y]) b.set(x, y, if (bands[x, y]) 0.0 else if (x < 12) 0.5 else 0.32) } }
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (body[x, y] && bands[x, y]) b.set(x, y, if (x < 13) 1.0 else 0.75) } }
    // the lamp on top
    val on = t > 620 && (t - 620) % 360 < 200
    val lx = 12.0 + lean(4 + dy)
    b.ink(Ink.YELLOW) {
        b.disc(lx, 4.2 + dy, 1.7, if (on) 1.0 else 0.4)
        if (on) for (s in intArrayOf(-1, 1)) { b.soft(lx + s * 4, 4.0, lx + s * 7, 4.0, 1.0); b.soft(lx + s * 3.4, 1.6, lx + s * 5.4, 0.2, 0.9); b.soft(lx + s * 3.4, 6.6, lx + s * 5.6, 8.0, 0.9) }
    }
}

private fun coneS(b: Buf, t: Double) { // three little cones under the word hop in turn
    val k = tk(t, 150.0) % 6
    for (i in 0..2) { val y = 17 + (if (k == i) 0 else 1); b.ink(Ink.ORANGE) { b.sprite(listOf("..#..", ".###.", ".....", "#####"), 4 + i * 6, y, 0.85) }; b.ink(Ink.WHITE) { b.sprite(listOf(".###."), 4 + i * 6, y + 2, 1.0) } }
}

// --- stop: a striped barrier comes down before a car ----------------------------------------------------------------------------------------------------

/** The front of a car, its left half from the edge to the middle: b paint, g glass, l a lamp, k the grille, t a tyre. */
private val CAR_HALF = listOf("...bbbbb", "..bggggg", "..bggggg", ".bbggggg", "bbbbbbbb", "bllbbbbb", "bllb_k_k", "bllb_k_k", "bbbbbbbb", "kkkkkkkk", "ttt.....", "ttt.....")

private fun barrier(b: Buf, t: Double) {
    val stop = 560.0
    val q = ease(up(t, 0.0, stop))
    val nose = if (t in stop..stop + 130) 1 else 0 // it brakes, its nose dips
    val y = rnd(4 + 3 * q) + nose
    val flash = t > 800 && (t - 800) % 300 < 160
    val rows = CAR_HALF.map { it + it.reversed().drop(1) }
    b.ink(Ink.SILVER) { for (i in 0..2) { val yy = rnd(((t / 260 * (1 - up(t, stop - 150, 150.0)) + i / 3.0) % 1.0) * 8); if (t < stop) for (s in intArrayOf(-1, 1)) b.put(12 + s * 9, yy + 4, 0.4) } }
    b.art(rows, 2, y - 1, mapOf('b' to P(Ink.BLUE, 0.6), 'g' to P(Ink.SKY, 0.2), 'l' to P(Ink.YELLOW, if (flash) 0.55 else 1.0), 'k' to P(Ink.SILVER, 0.9), 't' to P(Ink.SILVER, 0.35)))
    // the post on the right and the arm that swings down to the left
    val a = PI / 2 * (1 - up(t, 330.0, 280.0).let { it * it }) - (if (t in 610.0..720.0) -0.08 else 0.0)
    val px = 21.0
    val py = 19.0
    val arm = turned(px, py, a) { u, v -> u in -22.0..0.0 && abs(v) <= 1.45 }
    b.off(wide(arm))
    val c = cos(a)
    val si = sin(a)
    Grid.each { x, yy ->
        if (arm[x, yy]) {
            val u = (x - px) * c + (yy - py) * si
            val v = -(x - px) * si + (yy - py) * c
            val red = Math.floorMod(floor((u + v * 0.7) / 3.0).toInt(), 2) == 0
            b.ink(if (red) Ink.RED else Ink.WHITE) { b.set(x, yy, if (red) 0.3 else 1.0) }
        }
    }
    b.front(Mask().rect(20, 17, 22, 24), Ink.SILVER, 0.75)
    b.ink(Ink.RED) { for (d in 0..1) for (e in 0..1) b.set(20 + d, 14 + e, if (t % 300 < 150) 1.0 else 0.25) }
}

private fun barrierS(b: Buf, t: Double) { // a striped arm under the word goes up and down
    val q = t % 1400
    val a = 0.42 * (if (q < 700) ease(up(q, 100.0, 250.0)) else 1 - ease(up(q, 750.0, 200.0)))
    b.ink(Ink.SILVER) { for (y in 20..23) for (x in 18..19) b.put(x, y, 0.6) }
    for (u in 0..13) b.ink(if (u % 4 < 2) Ink.WHITE else Ink.RED) { val x = rnd(18 - u * cos(a)); val y = rnd(21.5 - u * sin(a)); if (y in 17..22) for (d in 0..1) b.set(x, y + d, if (u % 4 < 2) 1.0 else 0.35) }
}

// --- stop: a referee whistles and shows a card -----------------------------------------------------------------------------------------------------------------

private val REF_HEAD = listOf("..hhhhh..", ".hhhhhhh.", ".hffffff.", ".hf_ff_f.", "fff_ff_f.", "ffffffff.", ".ffffffff", ".fffff___", ".ffffffff", "..fffff..")
private val WHISTLE = listOf("wwwwww", "wwwwww", ".ww_w.", "..www.")
private fun referee(b: Buf, t: Double) {
    val blow = t in 180.0..720.0
    val card = ease(up(t, 720.0, 180.0))
    val j = if (blow && tk(t, 50.0) % 2 == 0) 1 else 0
    // the striped shirt
    val shirt = Mask().ellipse(8.5, 24.0, 9.6, 9.0).cut(Mask().rect(0, 0, 24, 14)).cut(Mask().rect(if (card > 0) 14 else 25, 0, 24, 24))
    val stripes = Mask().add(shirt)
    Grid.each { x, y -> if (stripes[x, y]) b.put(x, y, if (Math.floorMod(x - 8, 4) < 2) 0.95 else 0.1) }
    b.tint(Ink.WHITE) { x, y -> shirt[x, y] }
    b.art(REF_HEAD, 4, 4 - j, mapOf('h' to P(Ink.BROWN, 0.35), 'f' to P(Ink.SKIN, 0.72)), edge = true)
    if (t < 720) b.art(WHISTLE, 12, 10 - j, mapOf('w' to P(Ink.SILVER, 1.0)), edge = true)
    if (blow) b.ink(Ink.CYAN) { val k = tk(t, 90.0) % 3; for (i in 0..k) for (y in 10 - i..12 + i) b.put(19 + i * 2, y, 1.0 - i * 0.15) }
    // the arm goes up with the card
    if (card > 0) {
        val hy = rnd(17 - 7 * card)
        b.front(Mask().seg(14.5, 19.5, 19.5, 17.0, 2.8).seg(19.5, 17.0, 19.0, hy + 0.0, 2.4), Ink.SKIN, 0.75)
        b.front(Mask().rect(16, hy - 8, 21, hy - 1), Ink.RED, 0.95)
    }
}

private fun refereeS(b: Buf, t: Double) { // a whistle over the word trills
    val on = t % 800 < 520
    val j = if (on && tk(t, 50.0) % 2 == 0) 1 else 0
    b.ink(Ink.SILVER) { b.sprite(listOf(".########", "#########", "##.##....", "#####....", ".###....."), 7, 1 + j, 0.95) }
    if (on) b.ink(Ink.CYAN) { val k = tk(t, 100.0) % 3; for (i in 0..k) for (y in 2 - min(i, 1)..3 + i) b.put(17 + i * 2, y, 0.9 - i * 0.15) }
}

// --- stop: a shield takes the arrows ----------------------------------------------------------------------------------------------------------------------------------

private fun shield(b: Buf, t: Double) {
    val hits = doubleArrayOf(420.0, 680.0, 940.0)
    val jolt = if (hits.any { t in it..it + 80 }) -1 else 0
    val cx = 10.0 + jolt
    fun half(y: Double) = if (y < 12) 8.2 else 8.2 * Math.pow(maxOf(0.0, 1 - ((y - 12) / 11.5).let { it * it }), 0.62)
    val dy = rnd(12 * (1 - ease(up(t, 0.0, 200.0))))
    val body = mask { x, y -> y - dy in 2..23 && abs(x - cx) <= half((y - dy).toDouble()) }
    val core = mask { x, y -> y - dy in 4..21 && abs(x - cx) <= half(y - dy + 1.5) - 2 }
    b.ink(Ink.SILVER) { b.shade(body, 0.85) }
    b.ink(Ink.BLUE) { Grid.each { x, y -> if (core[x, y]) b.set(x, y, if (x < cx) 0.32 else 0.2) } }
    b.ink(Ink.YELLOW) { Grid.each { x, y -> if (core[x, y] && (abs(x - cx) < 1.2 || abs(y - dy - 9.5) < 1.2)) b.set(x, y, 0.75) } }
    // three arrows come from the right and stay in it
    for ((i, at) in hits.withIndex()) {
        val q = up(t, at - 110, 110.0)
        if (q <= 0) continue
        val a = doubleArrayOf(-0.42, 0.3, -0.12)[i] + (if (t > at) 0.12 * sin((t - at) / 22) * (1 - up(t, at, 260.0)) else 0.0)
        val tx = doubleArrayOf(11.5, 12.0, 10.5)[i] + jolt + 16 * (1 - q) * cos(a)
        val ty = doubleArrayOf(8.5, 16.5, 12.5)[i] + 16 * (1 - q) * sin(a)
        val shaft = turned(tx, ty, a) { u, v -> u in 0.0..11.5 && abs(v) <= 0.55 }
        val tail = turned(tx, ty, a) { u, v -> u in 8.5..12.0 && abs(v) <= 1.6 && abs(v) > 0.55 }
        b.off(wide(turned(tx, ty, a) { u, v -> u in 0.0..6.0 && abs(v) <= 0.55 }))
        b.flat(shaft, Ink.CREAM, 1.0)
        b.flat(tail, Ink.RED, 0.7)
        val s = up(t, at, 160.0)
        if (s > 0 && s < 1) b.ink(Ink.WHITE) { for (g in intArrayOf(-1, 1)) b.soft(tx - 1.5 - s * 2, ty + g * (1.5 + 2 * s), tx - 3 - s * 2, ty + g * (3 + 2 * s), 1.0) }
    }
}

private fun shieldS(b: Buf, t: Double) { // an arrow bounces off a little shield over the word
    val q = t % 900
    b.ink(Ink.SILVER) { b.sprite(listOf("#####", "#####", "#####", "#####", ".###.", "..#.."), 7 - (if (q in 260.0..340.0) 1 else 0), 1, 0.85) }
    b.ink(Ink.BLUE) { for (y in 2..4) b.set(9 - (if (q in 260.0..340.0) 1 else 0), y, 0.2) }
    b.ink(Ink.CREAM) {
        if (q < 260) { val x = rnd(13 + 12 * (1 - q / 260)); for (d in 0..5) b.put(x + d, 3, 1.0) }
        else { val k = up(q, 260.0, 520.0); val x = 13 + 6 * k; for (d in 0..4) if (k < 1) b.put(rnd(x + d * (1 - k * 0.6)), rnd(3 + 4 * k * k - d * 0.9 * k), 1.0) }
    }
}

// --- stop: a goalkeeper's gloves catch the ball -----------------------------------------------------------------------------------------------------------------------------

/** The left glove, open: g its fingers and palm, p the pad on it, w the cuff. */
private val GLOVE = listOf(
    "...gg......", "...gg.gg...", "gg.gg.gg...", "gg.gg.gg...", "gg.gg.gg.gg", "gggggggg.gg", "gggggggg.gg", "ggpppppggg.", "ggpppppggg.", ".gggggggg..", "..gggggg...", "...........", ".wwwwwww...", ".wwwwwww...",
)

/** The ball from far to near: # leather, _ the dark patch in the middle, o those at the rim. */
private val BALLS = listOf(
    listOf("##", "##"), listOf(".##.", "####", "####", ".##."), listOf(".###.", "#####", "##_##", "#####", ".###."),
    listOf("..###..", ".#####.", "###_###", "##___##", "##___##", ".#####.", "..###.."),
    listOf("..##o##..", ".#######.", "####_####", "o##___##o", "o##___##o", "#########", "#########", ".#o###o#.", "..#####.."),
    listOf("...#ooo#...", ".####o####.", ".#########.", "#####_#####", "oo##___##oo", "oo##___##oo", "#o##___##o#", "###########", ".##o###o##.", ".#oo###oo#.", "...#####..."),
)

private fun gloves(b: Buf, t: Double) {
    val hit = 700.0
    val shut = ease(up(t, hit - 90, 110.0))
    val give = if (t in hit + 20..hit + 150) 1 else 0
    val key = mapOf('g' to P(Ink.LIME, 0.7), 'p' to P(Ink.LIME, 0.28), 'w' to P(Ink.WHITE, 0.95))
    val lx = rnd(shut)
    val y0 = 9 - rnd(shut) + give
    b.art(GLOVE, lx, y0, key)
    b.art(GLOVE, 24 - lx - 10, y0, key, flip = true)
    // the ball comes at us, bigger and bigger, and stops dead between them
    val q = up(t, 0.0, hit)
    val rows = BALLS[min(5, 1 + (q * q * 4.99).toInt())]
    val half = rows.size / 2
    b.art(rows, 12 - half, rnd(4 + 4 * q) - half + give, mapOf('#' to P(Ink.WHITE, 1.0), 'o' to P(Ink.SILVER, 0.32)), edge = true)
    val w = up(t, hit, 260.0)
    if (w > 0 && w < 1) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { b.soft(12 + s * (6 + w), 3 - w, 12 + s * (8 + w), 1.5 - w, 1.0); b.soft(12 + s * (7.5 + w), 5 - w * 0.5, 12 + s * (10 + w), 4.5 - w * 0.5, 1.0) } }
}

private fun glovesS(b: Buf, t: Double) { // a ball goes from one glove to the other under the word
    val s = sin(t / 260)
    for (k in intArrayOf(-1, 1)) { val rows = listOf("#.#.", "#.##", "####", "###."); b.ink(Ink.LIME) { b.sprite(rows.map { if (k < 0) it else it.reversed() }, (if (k < 0) 3 else 18) + (if (k * s > 0.8) -k * -1 else 0), 18, if (k * s > 0.6) 1.0 else 0.6) } }
    b.ink(Ink.WHITE) { b.disc(12 + 4.2 * s, 20 - 1.5 * abs(cos(t / 260)), 1.4, 1.0) }
}
