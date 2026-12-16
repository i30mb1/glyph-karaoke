package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Looks of together, goodbye, waiting, missing and mail (16.12.2026). */
internal val TOGETHER_BYE_LOOKS: List<Look> = listOf(
    Look(Pic.TOGETHER, 0, "рядом близк* дружн* семь* близнец* близнецы close family side pod", ::peasS, ::peas),
    Look(Pic.TOGETHER, 1, "зим* холод* тепл* рук* снег* winter cold warm hand* snow", ::mittensS, ::mittens),
    Look(Pic.TOGETHER, 2, "половин* един* мир равн* противополож* half balance one whole opposite*", ::yinS, ::yin),
    Look(Pic.TOGETHER, 3, "стро* дом* постро* дет* игра* build* home piece* play* fit", ::bricksS, ::bricks),
    Look(Pic.TOGETHER, 4, "лодк* рек* плы* вперед команд* boat row* river team forward", ::rowersS, ::rowers),
    Look(Pic.TOGETHER, 5, "дом* кухн* пара соль стол* вкус* home kitchen salt table taste pair", ::shakersS, ::shakers),
    Look(Pic.TOGETHER, 6, "суши ужин* еда голод* япон* sushi dinner eat hungry japan*", ::sushiS, ::sushi),
    Look(Pic.TOGETHER, 7, "вальс* танц* круж* бал музык* waltz dance* dancing spin* ball", ::waltzS, ::waltz),
    Look(Pic.TOGETHER, 8, "крыш* ночь* кот* март* roof* night* cat* moon*", ::tailsS, ::tails),
    Look(Pic.TOGETHER, 9, "бой битв* враг* клян* один за всех fight battle enem* swear all sword*", ::swordsS, ::swords),
    Look(Pic.BYE, 0, "выход* двер* ухо* бег* беж* exit door* run* leave leaving out", ::exitS, ::exit),
    Look(Pic.BYE, 1, "море моря корабл* пароход* порт* причал* ship* sail* sea harbor port", ::steamerS, ::steamer),
    Look(Pic.BYE, 2, "закат* солнц* ковбо* кон* запад* sunset cowboy* horse* ride* west", ::cowboyS, ::cowboy),
    Look(Pic.BYE, 3, "поезд* вокзал* перрон* рельс* вагон* train* station rail* track*", ::tailLampsS, ::tailLamps),
    Look(Pic.BYE, 4, "плат* маш* слез* рук* провожа* wave waving tear* hand* handkerchief", ::hankyS, ::hanky),
    Look(Pic.BYE, 5, "ветер ветр* зонт* улет* неб* wind umbrella fly* sky away", ::poppinsS, ::poppins),
    Look(Pic.WAIT, 0, "рыб* удоч* рек* озер* вод* тих* fish* river lake water quiet patien*", ::floatS, ::float),
    Look(Pic.WAIT, 1, "дожд* автобус* останов* улиц* rain* bus stop street late", ::busStopS, ::busStop),
    Look(Pic.WAIT, 2, "вечн* долг* всю жизнь смерт* годами forever long life years dead ages", ::bonesS, ::bones),
    Look(Pic.WAIT, 3, "чай* кухн* кип* пар дом* tea kettle boil* steam kitchen home", ::kettleS, ::kettle),
    Look(Pic.WAIT, 4, "утр* завтрак* хлеб* горяч* тост* morning breakfast bread toast hot", ::toasterS, ::toaster),
    Look(Pic.WAIT, 5, "пальц* стол* рук* нерв* скор* терпен* finger* table hand* nervous hurry soon", ::drumS, ::drum),
    Look(Pic.MISS, 3, "двер* верн* вернис* пес пса собак* домой door* return* back dog home", ::faithfulS, ::faithful),
    Look(Pic.MISS, 4, "пуст* дом* вечер* стар* один одна empty home evening* old alone", ::armchairsS, ::armchairs),
    Look(Pic.MISS, 5, "фото* портрет* памят* груд* ше* photo* picture* memor* neck chest", ::locketS, ::locket),
    Look(Pic.MAIL, 3, "тайн* секрет* люб* клят* печат* secret* seal* love* promise", ::sealS, ::seal),
    Look(Pic.MAIL, 4, "голуб* птиц* неб* крыл* окн* pigeon* bird* sky dove window", ::pigeonS, ::pigeon),
    Look(Pic.MAIL, 5, "марк* открытк* город* далек* адрес* stamp* postcard* city far address*", ::stampS, ::stamp),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }
private fun Buf.flat(m: Mask, rgb: Int, v: Double) = ink(rgb) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, v) }

/** A thing in front: a dark edge a cell wide round it, then its shaded body. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

/** What each letter of a hand-made picture is: its colour and brightness. '.' is nothing, 'o' a dark cell. */
private typealias Pal = Map<Char, Pair<Int, Double>>

/** Draws [rows] over what is there; [flip] mirrors them, [lean] moves each row sideways. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, pal: Pal, flip: Boolean = false, lean: (Int) -> Int = { 0 }) {
    for (r in rows.indices) for (k in rows[r].indices) {
        val ch = rows[r][k]
        if (ch == '.') continue
        val x = x0 + (if (flip) rows[r].length - 1 - k else k) + lean(r)
        val p = pal[ch]
        if (p == null) set(x, y0 + r, 0.0) else ink(p.first) { set(x, y0 + r, p.second) }
    }
}

// --- together: peas in a pod ---------------------------------------------------------------------------------------------------

private val PEA = listOf("..ggg..", ".ggggg.", "ggogogg", "ggogogg", "ggggggg", ".gooog.", "..ggg..")
private val PEA_HAPPY = listOf("..ggg..", ".ggggg.", "gogggog", "ogogogo", "ggggggg", ".gooog.", "..gog..")

private fun peas(b: Buf, t: Double) {
    val open = ease(up(t, 80.0, 260.0))
    fun bow(x: Int, h: Double) = h * (1 - (abs(x - 12) / 12.4).pow(2.2))
    // the back half of the pod swings up, the front one down; the peas sit between them
    b.ink(Ink.GREEN) { b.shade(mask { x, y -> 12 - y <= bow(x, 4.0 + 5.0 * open) && 12 - y >= bow(x, 5.6 * open) && y <= 12 }, 0.36) }
    if (open > 0.3) for (i in 0..2) {
        val jump = t - (if (i == 1) 760 else 1120)
        val hop = jump in 0.0..300.0
        val dy = if (hop) -rnd(3 * sin(PI * jump / 300)) else if (tk(t, 170.0) % 3 == i) -1 else 0
        b.off(wide(Mask().circle(5.0 + i * 7, 11.0 + dy, 3.0)))
        b.art(if (hop) PEA_HAPPY else PEA, 2 + i * 7, 8 + dy, mapOf('g' to (Ink.LIME to 1.0)))
    }
    b.front(mask { x, y -> y - 12 <= bow(x, 4.0 + 5.0 * open) && y - 12 >= bow(x, 4.2 * open) && y >= 12 }, Ink.GREEN, 0.5)
}

private fun peasS(b: Buf, t: Double) {
    for (i in 0..2) {
        val y = 18 - (if (tk(t, 170.0) % 4 == i) 1 else 0)
        b.ink(Ink.LIME) { for (dy in 0..4) for (dx in 0..4) if (!((dx == 0 || dx == 4) && (dy == 0 || dy == 4)) && !(dy == 2 && dx in intArrayOf(1, 3))) b.put(4 + i * 6 + dx, y + dy, 0.95) }
    }
    b.ink(Ink.GREEN) { for (x in 4..20) b.put(x, if (x in 7..17) 24 else 23, 0.45) }
}

// --- together: two mittens on one string ---------------------------------------------------------------------------------------------

private val MITTEN = listOf(
    "..wwwwww.", "..wwwwww.", "...rrrrr.", ".t.rrrrrr", "ttorrwrrr", "ttorwwwrr", ".ttrrwrrr", "..trrrrrr", "...rrrrrr", "...rrrrrr", "....rrrr.",
)

private fun mittens(b: Buf, t: Double) {
    // out and in, they clap, then again
    val a = 0.34 * abs(sin((t - 120) / 180)) * (if (t < 1300) 1.0 else 0.6)
    for (s in intArrayOf(-1, 1)) {
        val hang = 8
        b.ink(Ink.CREAM) { b.soft(12.0, 1.0, 12 + s * (4.5 + a * hang), hang + 1.0, 0.85) }
        b.art(MITTEN, if (s > 0) 12 else 4, 9, mapOf('w' to (Ink.CREAM to 1.0), 'r' to (Ink.RED to 0.6), 't' to (Ink.RED to 0.85)), s < 0) { r -> s * rnd(a * (r + hang)) }
    }
    b.ink(Ink.AMBER) { b.disc(12.0, 1.5, 1.3, 1.0) }
}

private val MITTEN_S = listOf(".wwww", "..rrr", "r.rrr", "rrrrr", ".rrrr", "..rrr")

private fun mittensS(b: Buf, t: Double) {
    val d = rnd(2 * abs(sin(t / 260)))
    b.ink(Ink.CREAM) { b.line(12, 17, 14 + d, 18, 0.7); b.line(12, 17, 10 - d, 18, 0.7) }
    val p = mapOf('w' to (Ink.CREAM to 1.0), 'r' to (Ink.RED to 0.8))
    b.art(MITTEN_S, 13 + d, 18, p)
    b.art(MITTEN_S, 7 - d, 18, p, true)
}

// --- together: yin and yang --------------------------------------------------------------------------------------------------------------

/** 1 on the light half, 0 on the dark one; its eye the other way. [u], [v] in radii. */
private fun yang(u: Double, v: Double): Boolean {
    if (hypot(u, v - 0.5) < 0.16) return false
    if (hypot(u, v + 0.5) < 0.16) return true
    return if (hypot(u, v - 0.5) < 0.5) true else if (hypot(u, v + 0.5) < 0.5) false else u > 0
}

private fun yin(b: Buf, t: Double) {
    val q = ease(up(t, 0.0, 560.0))
    val a = 0.5 + 7.0 * (1 - up(t, 0.0, 1500.0)).pow(2)
    val part = 5.0 * (1 - q)
    val r = 11.6 - 4 * (1 - q)
    val c = cos(a)
    val s = sin(a)
    for (half in 0..1) { // the halves come in from two sides as they turn
        val d = if (half == 1) part else -part
        Grid.each { x, y ->
            val dx = x - 12 - d * c
            val dy = y - 12 - d * s
            val u = (dx * c + dy * s) / r
            val v = (-dx * s + dy * c) / r
            val h = hypot(u, v)
            if (h <= 1.0 && (yang(u, v) == (half == 1))) b.ink(if (half == 1) Ink.WHITE else Ink.INDIGO) { b.put(x, y, if (half == 1) 0.95 else if (h > 0.91) 0.6 else 0.16) }
        }
    }
    val ring = up(t, 560.0, 260.0)
    if (ring > 0 && ring < 1) b.ink(Ink.WHITE) { b.ring(12.0, 12.0, 11.5, 1.0, 1 - ring * 0.6) }
}

private fun yinS(b: Buf, t: Double) {
    val a = t / 260
    for (y in 17..24) for (x in 8..16) {
        val u = ((x - 12) * cos(a) + (y - 20.5) * sin(a)) / 3.9
        val v = (-(x - 12) * sin(a) + (y - 20.5) * cos(a)) / 3.9
        if (hypot(u, v) <= 1) b.put(x, y, if (if (hypot(u, v - 0.5) < 0.5) true else if (hypot(u, v + 0.5) < 0.5) false else u > 0) 1.0 else 0.22)
    }
}

// --- together: toy bricks click ------------------------------------------------------------------------------------------------------------

private fun Buf.brick(x0: Int, y0: Int, n: Int, rgb: Int, v: Double) {
    val w = n * 5 - 1
    off(Mask().rect(x0 - 1, y0, x0 + w, y0 + 5))
    ink(rgb) {
        for (k in 0 until n) for (x in 0..2) { set(x0 + 1 + k * 5 + x, y0 - 2, min(1.0, v * 1.6)); set(x0 + 1 + k * 5 + x, y0 - 1, v * (if (x == 0) 1.3 else 0.8)) }
        for (y in 0..4) for (x in 0 until w) set(x0 + x, y0 + y, if (y == 0) min(1.0, v * 1.6) else if (x == 0) v * 1.3 else if (y == 4 || x == w - 1) v * 0.6 else v)
    }
}

private fun bricks(b: Buf, t: Double) { // a dark line between two bricks; each lands with a push
    val q = up(t, 230.0, 320.0)
    val q2 = up(t, 760.0, 300.0)
    val push = if (t in 550.0..630.0 || t in 1060.0..1140.0) 1 else 0
    b.brick(3, 16 + push, 4, Ink.BLUE, 0.6)
    b.brick(8, rnd(9.0 - 6 * (1 - q * q)) + push, 3, Ink.RED, 0.38)
    if (t > 700) b.brick(5, rnd(2.0 - 12 * (1 - q2 * q2)) + push, 3, Ink.YELLOW, 0.7)
}

private fun bricksS(b: Buf, t: Double) {
    val m = t % 900
    val d = if (m < 350) -rnd(2 * (1 - m / 350)) else 0
    for (k in 0..1) {
        val y = if (k == 0) 20 + d else 23
        b.ink(if (k == 0) Ink.RED else Ink.BLUE) {
            for (x in 7..17) for (dy in 0..1) b.put(x, y + dy, if (k == 0) 0.95 else 0.55)
            for (i in 0..2) for (x in 0..1) b.put(8 + i * 4 + x, y - 1, 1.0)
        }
    }
}

// --- together: rowers in one boat ---------------------------------------------------------------------------------------------------------------

private val ROW_A = listOf("...hh..", "..hhhh.", "..hhhh.", "...hh..", ".......", ".bbb...", ".bbbb..", "bbb.aa.", "bbb...a", "bbb....")
private val ROW_B = listOf("..hh...", ".hhhh..", ".hhhh..", "..hh...", ".......", ".bbb...", ".bbbb..", ".bb.aa.", ".bbb...", ".bbb...")
private val ROW_C = listOf(".hh....", "hhhh...", "hhhh...", ".hh....", ".......", "bbb....", "bbbb...", "bb.aa..", ".bbb...", ".bbb...")

private fun rowers(b: Buf, t: Double) {
    // the stroke: reach forward, oars in, lean back, oars out; all as one
    val m = t % 560
    val pose = if (m < 120) 0 else if (m < 210) 1 else if (m < 390) 2 else if (m < 480) 1 else 0
    val wet = m < 300
    for (i in 0..2) {
        val p = mapOf('h' to (Ink.SKIN to 1.0), 'b' to (intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN)[i] to 0.65), 'a' to (Ink.SKIN to 1.0))
        b.art(listOf(ROW_A, ROW_B, ROW_C)[pose], 2 + i * 7, 3, p)
    }
    val hull = mask { x, y -> y in 14..17 && x >= (y - 14) * 1.4 && x <= 24 - (y - 14) * 1.4 || (x == 0 || x == 24) && y == 13 }
    b.ink(Ink.BROWN) { for (y in 13..17) for (x in 0..24) if (hull[x, y]) b.set(x, y, if (y <= 14) 0.6 else 0.26) }
    b.ink(Ink.CYAN) { for (x in 2..22) { b.put(x, 19, if (Math.floorMod(x + tk(t, 70.0), 6) < 3) 0.5 else 0.0); b.put(x, 22, if (Math.floorMod(x + 3 + tk(t, 70.0), 6) < 3) 0.35 else 0.0) } }
    for (i in 0..2) { // from the rowlock to the blade
        val hx = 6.0 + i * 7
        val bx = hx + doubleArrayOf(-4.5, -2.0, 0.5)[pose]
        val by = if (wet) 22.0 else 19.0
        b.ink(Ink.CREAM) { b.soft(hx, 14.0, bx, by - 2, 1.0) }
        for (y in 0..2) for (x in 0..1) b.ink(Ink.WHITE) { b.set(rnd(bx) + x - 1, rnd(by) - y, 1.0) }
    }
}

private fun rowersS(b: Buf, t: Double) {
    val k = rnd(1.4 * sin(t / 170))
    b.ink(Ink.BROWN) { for (x in 3..21) b.put(x, 21, 0.6); for (x in 5..19) b.put(x, 22, 0.4) }
    for (i in 0..2) {
        val x = 6 + i * 6
        b.ink(Ink.SKIN) { for (d in 0..3) b.put(x + d % 2 + k, 17 + d / 2, 1.0) }
        b.ink(Ink.RED) { for (d in 0..3) b.put(x + d % 2, 19 + d / 2, 0.7) }
        b.ink(Ink.WHITE) { for ((n, y) in (20..24).withIndex()) b.set(x + 3 - rnd(n * (0.5 + 0.35 * k)), y, 1.0) }
    }
}

// --- together: salt and pepper lean on each other ----------------------------------------------------------------------------------------------

private val SHAKER = listOf(
    "..ccccc..", ".cocococ.", "cccococcc", "ccccccccc", "ooooooooo", ".bbbbbbb.", ".bbbbbbb.", ".bebbbeb.", ".bebbbeb.", ".bbbbbbb.", ".bebbbeb.",
    ".bbeeebb.", "bbbbbbbbb", "bbbbbbbbb", "bbbbbbbbb", "bbbbbbbbb", "bbbbbbbbb", ".bbbbbbb.",
)

private fun shakers(b: Buf, t: Double) {
    val come = ease(up(t, 0.0, 240.0))
    val lean = 2.6 * ease(up(t, 480.0, 260.0)) * (if (t > 1000) 1 + 0.35 * sin((t - 1000) / 75) * (1 - up(t, 1000.0, 600.0)) else 1.0)
    for (s in intArrayOf(-1, 1)) {
        val hop = if (t < 240) -rnd(2 * abs(sin(t / 240 * PI))) else 0
        val salt = s < 0
        val p = mapOf('c' to (Ink.SILVER to (if (salt) 0.75 else 1.0)), 'b' to (if (salt) Ink.WHITE to 1.0 else Ink.BROWN to 0.32), 'e' to (if (salt) Ink.WHITE to 0.0 else Ink.CREAM to 1.0))
        b.art(SHAKER, (if (salt) 2 else 14) + s * rnd(4 * (1 - come)), 5 + hop, p, !salt) { r -> -s * rnd(lean * (17 - r) / 17 * 0.9) }
    }
    val q = up(t, 720.0, 160.0)
    if (q > 0) b.ink(Ink.RED) { b.sprite(listOf("#.#", "###", ".#."), 11, 2 - rnd(q) + (if (tk(t, 220.0) % 2 == 0) 0 else 1), 1.0) }
}

private fun shakersS(b: Buf, t: Double) {
    val m = tk(t, 200.0) % 4
    val rows = listOf(".ccc.", "cococ", "ooooo", "bbbbb", "bebeb", "bbbbb", "bbbbb")
    for (s in 0..1) {
        val k = if (m == 1 || m == 2) 1 else 0
        val p = mapOf('c' to (Ink.SILVER to 1.0), 'b' to (if (s == 0) Ink.WHITE to 0.9 else Ink.BROWN to 0.35), 'e' to (if (s == 0) Ink.WHITE to 0.0 else Ink.CREAM to 1.0))
        b.art(rows, 6 + s * 8, if (m == 2 + s) 17 else 18, p) { r -> if (r < 4) (if (s == 0) k else -k) else 0 }
    }
}

// --- together: chopsticks and a sushi roll ---------------------------------------------------------------------------------------------------------

private fun sushi(b: Buf, t: Double) {
    val down = ease(up(t, 60.0, 340.0))
    val pinch = ease(up(t, 480.0, 160.0))
    val lift = 6 * ease(up(t, 760.0, 330.0)) + (if (t > 1100) 0.7 * sin((t - 1100) / 110) else 0.0)
    val cy = rnd(14 - lift)
    b.ink(Ink.SKY) { b.shade(Mask().rect(2, 22, 22, 22).rect(6, 23, 18, 23), 0.5) }
    // the roll: dark weed round it, white rice on top, the fish in the middle
    fun top(x: Int, y: Int, k: Double) = ((x - 12) / (6.6 * k)).pow(2) + ((y - cy) / (4.6 * k)).pow(2) <= 1
    b.ink(Ink.GREEN) { Grid.each { x, y -> if (abs(x - 12) <= 6 && y >= cy && (0..6).any { top(x, y - it, 1.0) }) b.set(x, y, if (x < 8) 0.42 else if (x > 16) 0.16 else 0.28) } }
    Grid.each { x, y ->
        if (top(x, y, 1.0)) b.ink(Ink.GREEN) { b.set(x, y, 0.4) }
        if (top(x, y, 0.86)) b.ink(Ink.WHITE) { b.set(x, y, 1.0) }
        if (top(x, y, 0.5)) b.set(x, y, 0.0)
        if (top(x, y, 0.36)) b.ink(Ink.ORANGE) { b.set(x, y, 0.75) }
    }
    // the sticks come down on both its sides and close
    val ty = cy + 3.0 - 14 * (1 - down)
    for (s in intArrayOf(-1, 1)) {
        val stick = Mask().seg(14.0 + s * 4.0, ty - 17, 12 + s * (8.8 + 1.9 * (1 - pinch)), ty, 2.1)
        b.off(wide(stick))
        b.ink(Ink.RED) { b.shade(stick, 0.8, over = true) }
    }
}

private fun sushiS(b: Buf, t: Double) {
    val m = t % 1000
    val d = if (m < 300) 2 else 1
    val y = if (m < 450) 4 else 4 - rnd(2 * ease((m - 450) / 200))
    b.ink(Ink.WHITE) { b.sprite(listOf(".###.", "##.##", ".###."), 10, y, 1.0) }
    b.ink(Ink.ORANGE) { b.put(12, y + 1, 0.8) }
    b.ink(Ink.RED) { b.line(11, 0, 9 - d, y + 2, 0.75); b.line(14, 0, 15 + d, y + 2, 0.75) }
}

// --- together: a couple waltzes ------------------------------------------------------------------------------------------------------------------------

private val GENT = listOf(
    "..hhh..", ".hhhhh.", ".hffff.", "..fff..", ".......", ".sswss.", "sswwwss", "s.sws.s", "s.sss..", "s.sss..", "f.sss..", "..sss..",
    ".sssss.", ".ss.ss.", ".ss.ss.", ".ss.ss.", ".ss.ss.", ".ss.ss.", ".ss.ss.", "sss.sss",
)

private fun waltz(b: Buf, t: Double) {
    // one-two-three: they sway over the floor as she turns under his hand
    val dx = rnd(1.4 * sin(t / 270))
    val dip = if (tk(t, 210.0) % 3 == 0) 1 else 0
    val turn = t / 170
    b.art(GENT, 2 + dx, 2 + dip, mapOf('h' to (Ink.BROWN to 0.6), 'f' to (Ink.SKIN to 1.0), 's' to (Ink.INDIGO to 0.5), 'w' to (Ink.WHITE to 1.0)))
    val cx = 15 + dx
    // her gown: a wide bell, its hem swings out, the folds run round
    val sway = 1.6 * sin(t / 270 + 1.2)
    val gown = mask { x, y -> y in 11..21 && abs(x - cx + sway * (y - 11) / 10) <= 1.6 + (y - 11).toDouble().pow(1.25) * 0.36 }
    b.off(wide(gown))
    b.ink(Ink.PINK) {
        Grid.each { x, y ->
            if (gown[x, y]) {
                val u = (x - cx + sway * (y - 11) / 10) / (1.8 + (y - 11).toDouble().pow(1.25) * 0.36)
                val fold = sin(kotlin.math.asin(clamp(u, -1.0, 1.0)) * 4 + turn * 2)
                b.set(x, y, if (y == 21) 1.0 else if (fold > 0.1) 0.95 else 0.42)
            }
        }
        for (x in -1..1) for (y in 8..10) b.set(cx + x, y, 0.9)
    }
    val face = cos(turn) // the hair trails as she turns
    b.ink(Ink.AMBER) { for (y in 2..5) for (x in -2..2) if (!(abs(x) == 2 && y == 2)) b.set(cx + x, y, 0.5); if (abs(face) > 0.3) b.set(cx + (if (face > 0) -3 else 3), 5, 0.5) }
    b.ink(Ink.SKIN) {
        for (y in 3..5) for (x in -1..1) { val fx = x + rnd(face); if (abs(fx) <= 2) b.set(cx + fx, y, 1.0) }
        b.set(cx, 7, 0.9)
        b.line(8 + dx, 8 + dip, 11 + dx, 2, 0.85); b.line(12 + dx, 1, cx - 2, 8, 0.85); b.set(11 + dx, 1, 1.0)
    }
}

private fun waltzS(b: Buf, t: Double) {
    val dx = rnd(1.3 * sin(t / 280))
    b.ink(Ink.INDIGO) { b.sprite(listOf("###", "###", "#.#", "#.#", "#.#"), 8 + dx, 20, 0.6) }
    b.ink(Ink.SKIN) { for (x in intArrayOf(9, 13)) { b.put(x + dx, 17, 1.0); b.put(x + dx, 18, 1.0); b.put(x + 1 + dx, 17, 1.0); b.put(x + 1 + dx, 18, 1.0) } }
    val f = tk(t, 160.0) % 3
    b.ink(Ink.PINK) { for (y in 20..24) for (x in -(y - 19)..(y - 19)) b.put(14 + dx + x, y, if (Math.floorMod(x + f, 3) == 0) 0.4 else 1.0) }
}

// --- together: two cats on a roof, their tails make a heart ---------------------------------------------------------------------------------------------

private val CAT_BACK = listOf("k....k.", "kk..kk.", "kkkkkk.", "kkkkkk.", "kkkkkk.", ".kkkk..", ".kkkkk.", "kkkkkkk", "kkkkkkk", "kkkkkkk", "kkkkkkk")

private fun tails(b: Buf, t: Double) {
    b.ink(Ink.ORANGE) { for (y in 13..24) for (x in 0..24) { val row = (y - 13) / 2; if (y % 2 == 1 && (x + row * 2) % 4 != 0) b.put(x, y, if (y == 13) 0.5 else 0.14) } }
    val near = if (t > 700) 1 else 0 // their heads touch
    for (s in intArrayOf(-1, 1)) {
        val x0 = if (s < 0) 4 else 14
        val m = mask { x, y ->
            val r = y - 2
            val c0 = if (s < 0) x - x0 else 6 - (x - x0)
            val c = if (r <= 4) c0 - near else c0
            CAT_BACK.getOrNull(r)?.getOrNull(c) == 'k'
        }
        if (t in 1100.0..1220.0 && s > 0) for (y in 2..2) for (x in 0..24) m.cut(x, y) // an ear twitches
        b.front(m, if (s < 0) Ink.SILVER else Ink.AMBER, 0.6)
    }
    // the tails hang, then each bends into its half of a heart
    val q = ease(up(t, 280.0, 420.0))
    val beat = if (q >= 1) 0.5 * sin((t - 700) / 110) else 0.0
    val half = Array(2) { Mask() }
    for (s in intArrayOf(-1, 1)) {
        var px = 0.0
        var py = 0.0
        for (i in 0..14) {
            val u = i / 14.0
            val an = PI * (0.1 + 0.9 * u) // the half of a heart from its notch round to its tip
            val hx = (7.3 + beat) * sin(an).pow(3)
            val hy = 18.2 - (0.45 + beat * 0.04) * (13 * cos(an) - 5 * cos(2 * an) - 2 * cos(3 * an) - cos(4 * an))
            val sx = 4.5 + sin(u * 4 + t / 120) * 1.2 * u
            val sy = 13 + 8 * u
            val x = 12 + s * (sx + (hx - sx) * q)
            val y = sy + (hy - sy) * q
            if (i > 0) half[(s + 1) / 2].add(Mask().seg(px, py, x, y, 2.0))
            px = x
            py = y
        }
    }
    b.off(wide(Mask().add(half[0]).add(half[1])))
    b.flat(half[0], Ink.SILVER, 1.0)
    b.flat(half[1], Ink.AMBER, 1.0)
}

private fun tailsS(b: Buf, t: Double) {
    val k = intArrayOf(0, 1, 2, 1)[tk(t, 180.0) % 4]
    for (s in 0..1) {
        b.ink(if (s == 0) Ink.SILVER else Ink.AMBER) {
            val x0 = if (s == 0) 4 else 16
            b.art(listOf("k..k.", "kkkk.", "kkkk.", "kkkkk", "kkkkk", "kkkkk"), x0, 17, mapOf('k' to (b.pen to 0.6)), s == 1)
            val d = if (s == 0) 1 else -1 // the tails swing to each other
            b.line(x0 + (if (s == 0) 5 else -1), 22, x0 + (if (s == 0) 6 else -2) + d * (k / 2), 21 - k, 1.0)
        }
    }
    if (k == 2) b.ink(Ink.ROSE) { b.sprite(listOf("#.#", "###", ".#."), 11, 17, 1.0) }
}

// --- together: three swords cross, all for one -----------------------------------------------------------------------------------------------------------

private fun swords(b: Buf, t: Double) {
    val salute = if (t > 950) 1.6 * abs(sin((t - 950) / 170)) else 0.0
    for ((i, a) in doubleArrayOf(0.0, -0.84, 0.84).withIndex()) { // the straight one stands behind the crossed two
        val q = ease(up(t, intArrayOf(260, 0, 120)[i] - 60.0, 240.0))
        if (q <= 0) continue
        val c = sin(a)
        val s = -cos(a)
        val back = 14 * (1 - q) - salute
        val cx = 12 - c * back
        val cy = 10 - s * back
        // u along the blade, up to its point
        fun m(fn: (u: Double, v: Double) -> Boolean) = mask { x, y -> val dx = x - cx; val dy = y - cy; fn(dx * c + dy * s, dx * -s + dy * c) }
        val blade = m { u, v -> u in -8.4..9.4 && abs(v) <= min(1.05, (10.0 - u) * 0.6) }
        val guard = m { u, v -> u in -10.0..-8.4 && abs(v) <= (if (i == 0) 2.6 else 3.1) }
        val grip = m { u, v -> u in -14.5..-10.0 && abs(v) <= 1.0 }
        b.off(wide(Mask().add(blade).add(guard)))
        b.ink(Ink.SILVER) { Grid.each { x, y -> if (blade[x, y]) { val v = (x - cx) * -s + (y - cy) * c; b.set(x, y, if (i == 0) (if (v < 0.35) 0.6 else 0.3) else if (v < 0.35) 1.0 else 0.5) } } }
        b.flat(grip, Ink.BROWN, 0.4)
        b.flat(guard, Ink.AMBER, 0.85)
    }
    val f = up(t, 430.0, 280.0)
    if (f > 0 && f < 1) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) for (k in -1..1) b.soft(12 + s * (4 + 4 * f), 10 + k * (1 + 2 * f), 12 + s * (7 + 5 * f), 10 + k * (2 + 3 * f), 1 - f) }
}

private fun swordsS(b: Buf, t: Double) {
    val k = rnd(2 * abs(sin(t / 230)))
    b.ink(Ink.SILVER) { b.line(6 - k, 24, 13 - k, 17, 1.0); b.line(18 + k, 24, 11 + k, 17, 1.0) }
    b.ink(Ink.AMBER) { b.line(6 - k, 21, 9 - k, 24, 0.9); b.line(18 + k, 21, 15 + k, 24, 0.9) }
    if (k == 0) b.ink(Ink.YELLOW) { b.plus(12, 18, 1.0) }
}

// --- bye: the little man of the exit sign runs out of the door ---------------------------------------------------------------------------------------------

private val RUN_A = listOf("......mm..", "......mm..", "..mmmm....", ".m.mmmm.m.", "m..mmm.mm.", "...mm.....", "..mmmmm...", ".mm...mm..", "mm.....m..", "m......mm.")
private val RUN_B = listOf("......mm..", "......mm..", "...mmm....", "..mmmm....", "..mmmmmm..", "...mm.....", "...mmm....", "...mmm....", "..mm.m....", "..m..mm...")
private val BACK = listOf("mm...mm", "mm...mm", "mm.....", ".mmmmm.", "..mmmmm", "....mmm", "....mmm", "....m.m")

private fun exit(b: Buf, t: Double) {
    b.ink(Ink.GREEN) { for (y in 5..19) for (x in 1..23) if (!((x == 1 || x == 23) && (y == 5 || y == 19))) b.set(x, y, if (x == 1 || x == 23 || y == 5 || y == 19) 0.75 else 0.2) }
    val shut = t > 1480
    for (y in 7..17) for (x in 15..21) { // the way out: a lit frame, the dark behind it
        val frame = y == 7 || x == 15 || x == 21
        b.ink(Ink.WHITE) { b.set(x, y, if (frame) 1.0 else if (shut) 0.6 else 0.0) }
    }
    if (shut) { b.set(17, 12, 0.0); b.set(17, 13, 0.0) }
    val man = mapOf('m' to (Ink.WHITE to 1.0))
    val run = t - 420
    if (t < 960) {
        val keep = b.a.copyOf()
        val col = b.c.copyOf()
        b.art(if (tk(t, 110.0) % 2 == 0) RUN_A else RUN_B, 3 + (if (run > 0) rnd(run / 32) else 0), 7, man)
        // past the frame he goes into the dark
        for (y in 7..17) for (x in 15..24) { val i = y * 25 + x; if (x !in 16..20 || y == 7) { b.a[i] = keep[i]; b.c[i] = col[i] } else if (b.a[i] > 0) b.a[i] = 0.5f }
    } else if (!shut) { // and leans back in to wave
        val w = if (tk(t, 90.0) % 2 == 0) 0 else -2
        b.off(wide(mask { x, y -> (BACK.getOrNull(y - 9)?.getOrNull(x - 12 - (if (y < 12) w else 0)) ?: '.') == 'm' && x < 17 }))
        b.art(BACK.map { it.take(2) + "....." }.take(3), 12, 9, man) { r -> if (r < 2) w else w / 2 }
        b.art(BACK.mapIndexed { r, s -> if (r < 3) ".." + s.drop(2) else s }, 12, 9, man)
    }
}

private fun exitS(b: Buf, t: Double) {
    val m = t % 1300
    b.ink(Ink.GREEN) { for (y in 17..23) { b.put(16, y, 0.9); b.put(20, y, 0.9) }; for (x in 16..20) b.put(x, 17, 0.9) }
    val x = 3 + rnd(m / 75)
    val leg = tk(t, 110.0) % 2 == 0
    val rows = if (leg) listOf("...##", "...##", ".###.", "#.##.", "..###", ".#..#", "#....") else listOf("...##", "...##", "..##.", ".###.", "..##.", "..##.", "..#..")
    b.ink(Ink.WHITE) { for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#' && x + k < 20 && x + k != 16) b.set(x + k, 17 + r, 1.0) }
}

// --- bye: a steamer sails off -------------------------------------------------------------------------------------------------------------------------------

private val SHIP_L = listOf(
    "......cc...cc........", "......rr...rr...m....", "......cc...cc...m....", "......cc...cc...m....", "....wwwwwwwwwwwwm....", "....wowowowowowom....",
    "....wwwwwwwwwwwww....", "..wwowowowowowowww...", "bbbbbbbbbbbbbbbbbbbbb", ".bobobobobobobobobbb.", "..bbbbbbbbbbbbbbbbb..", "...rrrrrrrrrrrrrrr...",
)
private val SHIP_M = listOf("....cc.cc.....", "....rr.rr..m..", "....cc.cc..m..", "..wwwwwwwwwm..", "..wowowowoww..", "bbbbbbbbbbbbbb", ".bobobobobbbb.", "..rrrrrrrrrr..")
private val SHIP_S = listOf("..cc.c...", "..cc.c.m.", ".wwwwwwm.", "bbbbbbbbb", ".rrrrrrr.")

private fun steamer(b: Buf, t: Double) {
    val (rows, x0, y0) = when { // each form smaller, higher, farther
        t < 560 -> Triple(SHIP_L, 1 + tk(t, 140.0).coerceAtMost(2), 7)
        t < 1080 -> Triple(SHIP_M, 6 + tk(t - 560, 170.0), 8)
        else -> Triple(SHIP_S, 11 + tk(t - 1080, 200.0), 8)
    }
    val bob = if (tk(t, 260.0) % 2 == 0) 0 else 1
    val water = y0 + rows.size - 1
    val p = mapOf('c' to (Ink.RED to 0.9), 'r' to (Ink.RED to 0.45), 'w' to (Ink.WHITE to 1.0), 'b' to (Ink.INDIGO to 0.5), 'm' to (Ink.SILVER to 0.7))
    val size = rows[0].length / 21.0
    // smoke trails back from the funnels
    b.ink(Ink.SILVER) {
        for (k in 0..4) {
            val q = ((t / 900 + k / 5.0) % 1.0)
            b.disc(x0 + rows[0].indexOf('c') + 0.5 - q * (13 * size + 3), y0 + bob - 1.5 - q * 4.5 * size - q, (1.0 + 1.6 * q) * (0.5 + size / 2), 0.75 * (1 - q * 0.75))
        }
    }
    b.ink(Ink.CYAN) { for (y in water until 24) for (x in 0..24) { val w = sin(x * 0.75 + (y - water) * 2.1 + t / 150); if (y == water) b.put(x, y, 0.4) else if ((y - water) % 2 == 0 && w > 0.1) b.put(x, y, 0.45) } }
    b.art(rows, x0, y0 + bob - 1, p)
}

private fun steamerS(b: Buf, t: Double) {
    val x = -2 + tk(t, 100.0) % 24
    b.art(listOf("...c.c...", "...c.c...", ".wwwwww..", "bbbbbbbbb", ".bbbbbbb."), x, 18 + (if (tk(t, 260.0) % 2 == 0) 0 else 1) - 1, mapOf('c' to (Ink.RED to 1.0), 'w' to (Ink.WHITE to 1.0), 'b' to (Ink.INDIGO to 0.6)))
    b.ink(Ink.CYAN) { for (k in 4..20) b.put(k, 23, if (Math.floorMod(k + tk(t, 120.0), 5) < 3) 0.6 else 0.0) }
}

// --- bye: a cowboy rides off into the sunset --------------------------------------------------------------------------------------------------------------

private val RIDER = listOf(
    "......###..........", "......###..........", "....#######........", "......###..........", "......##...........", ".....####.....#....", ".....####....####..", ".....####...######.",
    ".....####..####.##.", ".....####.####.....", "..##############...", ".###############...", "#.##############...", "#..#############...",
)
private val RIDER_A = RIDER + listOf("#..###.....####....", "..##.#.....##.##...", ".##..#.....#...##..", ".#...##....##...#..")
private val RIDER_B = RIDER + listOf("#..####....####....", "....##......##.....", "....##......##.....", "....###.....###....")
private val RIDER_FAR = listOf(
    "....###.......", "..#######.....", "....###.......", "....###...#...", "....###..####.", "....###..#####", "....###.###...", ".###########..", "############..", "#.##########..",
)
private val RIDER_FAR_A = RIDER_FAR + listOf("#.##....###...", ".##.#...#.##..", ".#..#...#..##.")
private val RIDER_FAR_B = RIDER_FAR + listOf("#.###...###...", "...#.....#....", "...##....##...")

private fun cowboy(b: Buf, t: Double) {
    val far = t > 1080
    val land = 20
    val set = 3 * ease(up(t, 1000.0, 600.0)) // the sun goes down behind the two
    b.ink(Ink.AMBER) { Grid.each { x, y -> if (y <= land && hypot(x - 12.0, y - 12.0 - set) <= 11.6) b.put(x, y, 1.0) } }
    b.tint(Ink.ORANGE) { _, y -> y > 13 + set }
    b.ink(Ink.ORANGE) { for (x in 6..18) if (Math.floorMod(x + tk(t, 90.0), 5) != 0) b.put(x, 22, 0.45) }
    val a = tk(t, 130.0) % 2 == 0
    val rows = if (far) (if (a) RIDER_FAR_A else RIDER_FAR_B) else if (a) RIDER_A else RIDER_B
    val x0 = if (far) 6 else 3
    val y0 = land + 1 - rows.size
    b.off(mask { x, y -> rows.getOrNull(y - y0)?.getOrNull(x - x0) == '#' })
}

private val RIDER_S = listOf("...###......", ".#######..#.", "...##...####", "...##..##...", ".#########..", "#.########..")

private fun cowboyS(b: Buf, t: Double) {
    val legs = listOf("..#.#...#.#.", "...##..##...", "..##....##..")[tk(t, 130.0) % 3]
    b.ink(Ink.AMBER) { b.sprite(RIDER_S + legs, 6, 17, 0.95) }
}

// --- bye: the tail lamps of a train go away along the rails ---------------------------------------------------------------------------------------------------

private fun tailLamps(b: Buf, t: Double) {
    val k = 0.95 - 0.36 * ease(up(t, 250.0, 1150.0)) // its size, as far as it has gone
    for (n in 0..6) { // the sleepers rush out from under it
        val z = ((n + t / 150) % 7) / 7
        val f = z * z
        if (f > 0.04) b.ink(Ink.BROWN) { for (x in rnd(12 - 10.5 * f)..rnd(12 + 10.5 * f)) b.put(x, rnd(8 + 17 * f), 0.3 + 0.25 * f) }
    }
    b.ink(Ink.SILVER) { for (s in intArrayOf(-1, 1)) for (d in 0..1) b.soft(12.0 + s * 0.4, 8.0, 12.0 + s * (8 - d), 24.0, 1.0 - d * 0.3) }
    val w = rnd(8.6 * k)
    val base = rnd(7 + 15.5 * k)
    val top = base - rnd(18 * k)
    val h = base - top
    val big = w >= 7
    val car = Mask().rect(12 - w, top + 1, 12 + w, base).rect(12 - w + 1, top, 12 + w - 1, top)
    b.off(wide(car))
    b.ink(Ink.INDIGO) { b.shade(car, 0.42, over = true) }
    // a door in the middle, its window lit; a dimmer window on each side
    val dw = if (big) 2 else 1
    b.off(Mask().rect(12 - dw - 1, top + 2, 12 + dw + 1, base - 1))
    b.flat(Mask().rect(12 - dw, top + 3, 12 + dw, base - 1), Ink.INDIGO, 0.3)
    b.flat(Mask().rect(12 - dw, top + 3, 12 + dw, top + h / 2), Ink.YELLOW, 1.0)
    for (s in intArrayOf(-1, 1)) {
        val from = 12 + s * (dw + 3)
        val to = 12 + s * max(dw + 3, w - 2)
        b.flat(Mask().rect(min(from, to), top + 3, max(from, to), top + h / 2), Ink.AMBER, 0.65)
        // the lamp: full light in a dark surround
        val n = if (big) 2 else 1
        val x0 = 12 + s * (w - n)
        val x1 = 12 + s * w
        b.off(Mask().rect(min(x0, x1) - 1, base - n - 2, max(x0, x1) + 1, base))
        b.flat(Mask().rect(min(x0, x1), base - n - 1, max(x0, x1), base - 1), Ink.RED, 1.0)
    }
}

private fun tailLampsS(b: Buf, t: Double) {
    val s = tk(t, 300.0) % 4
    val w = 5 - s
    val y1 = 23 - s / 2
    b.ink(Ink.SILVER) { b.line(6, 24, 11, 18, 0.8); b.line(18, 24, 13, 18, 0.8) }
    b.off(Mask().rect(12 - w, 17, 12 + w, y1))
    b.ink(Ink.INDIGO) { for (y in 17..y1) for (x in -w..w) b.put(12 + x, y, 0.35) }
    b.ink(Ink.AMBER) { for (x in -1..1) b.set(12 + x, 18, 1.0) }
    b.ink(Ink.RED) { for (e in intArrayOf(-1, 1)) for (dy in 0..1) for (dx in 0..1) b.set(12 + e * (w - dx), y1 - 1 - dy, 1.0) }
}

// --- bye: a hand waves a handkerchief ----------------------------------------------------------------------------------------------------------------------------

private val FIST = listOf("..kkk..", ".kkkkkk", "kkkdddd", "kkkkkkk", "kkkdddd", "kkkkkkk", ".kkdddd", ".kkkkkk", "..kkk..", "..kkk..")

private fun hanky(b: Buf, t: Double) {
    val w = sin(t / 170)
    val hx = 7 + rnd(1.8 * w)
    // a square of cloth held by a corner: it streams from the fist and lags behind it
    val a = -0.42 - 0.5 * cos(t / 170 - 0.4)
    val cloth = Mask()
    val lit = DoubleArray(625)
    Grid.each { x, y ->
        val dx = x - 8 - 1.8 * w
        val dy = y - 9.0
        val far = hypot(dx, dy)
        val wave = far * 0.5 - t / 95
        val v = -dx * sin(a) + dy * cos(a) + 1.5 * sin(wave) * min(1.0, far / 7)
        val u = dx * cos(a) + dy * sin(a)
        val s = (u + v) / 1.41 // along the two sides of the square
        val e = (u - v) / 1.41
        if (s in -0.6..11.6 && e in -0.6..11.6) {
            cloth[x, y] = true
            lit[y * 25 + x] = if (s > 10.4 || e > 10.4) 1.0 else if (s > 9.2 || e > 9.2) 0.12 else 0.58 + 0.34 * cos(wave)
        }
    }
    b.off(wide(cloth))
    for (i in lit.indices) if (cloth.m[i]) b.ink(Ink.WHITE) { b.set(i % 25, i / 25, lit[i]) }
    // the fist over its corner, a cuff, a sleeve
    b.off(wide(mask { x, y -> (FIST.getOrNull(y - 8)?.getOrNull(x - hx + 3) ?: '.') != '.' }))
    b.art(FIST, hx - 3, 8, mapOf('k' to (Ink.SKIN to 0.95), 'd' to (Ink.SKIN to 0.3)))
    val sx = 7 + rnd(0.9 * w)
    b.flat(Mask().rect(sx - 3, 18, sx + 3, 18), Ink.WHITE, 1.0)
    b.flat(Mask().rect(sx - 3, 20, sx + 3, 24), Ink.BLUE, 0.4)
}

private fun hankyS(b: Buf, t: Double) {
    val w = rnd(1.5 * sin(t / 170))
    b.ink(Ink.SKIN) { for (y in 4..7) for (x in 6..8) b.put(x + (if (y < 6) w else 0), y, 0.9) }
    b.ink(Ink.WHITE) { for (x in 0..8) { val c = rnd(3 + 1.1 * sin(x * 0.8 - t / 110)); for (y in -1..2) b.put(9 + w + x, c + y, if (y == 2 || x == 8 || y == -1) 1.0 else 0.45) } }
}

// --- bye: up and away under an umbrella ------------------------------------------------------------------------------------------------------------------------------

private val POPPINS = listOf(
    ".......w.........", "....uuvuvuu......", "..uuuvuuuvuuu....", ".uuuuvuuuvuuuu...", "uuuuvuuuuuvuuuu..", "uuuuvuuuuuvuuuu..", "u.uuu.uuu.uuu.u..",
    ".......w..tt.....", ".......w.tttt....", ".......w..ff.....", ".......a..ff.....", ".......aa........", "........acccc....", ".........cccca...", ".........cccc.a..",
    "........cccccca..", "........cccccbbb.", ".......ccccccbbb.", ".......ccccccbbb.", "..........s.s....",
)

private fun poppins(b: Buf, t: Double) {
    val rise = ease(up(t, 300.0, 700.0))
    val away = ease(up(t, 1250.0, 450.0))
    // the roofs sink under her
    val y1 = 21 + rnd(5 * rise)
    if (y1 < 23) b.ink(Ink.INDIGO) { for (x in 0..24) { val h = intArrayOf(0, 1, 2, 1, 0, 0, 2, 2, 2, 0, 1, 2, 3, 2, 1, 0, 2, 2, 0, 0, 1, 2, 1, 0, 0)[x]; for (y in y1 + 1 - h..24) b.put(x, y, if (y == y1 + 1 - h) 0.6 else 0.22) } }
    val sway = rnd(1.5 * sin(t / 230) * rise)
    val y0 = 2 - rnd(2 * rise + 5 * away)
    val kick = if (rise > 0.1 && tk(t, 130.0) % 2 == 0) 1 else 0
    val p = mapOf('u' to (Ink.RED to 1.0), 'v' to (Ink.RED to 0.35), 'w' to (Ink.SILVER to 1.0), 't' to (Ink.BROWN to 0.5), 'f' to (Ink.SKIN to 1.0), 'a' to (Ink.SKIN to 0.9), 'c' to (Ink.BLUE to 0.6), 'b' to (Ink.AMBER to 0.35), 's' to (Ink.WHITE to 1.0))
    val x0 = 4 + sway + rnd(3 * away)
    b.off(wide(mask { x, y -> (POPPINS.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') != '.' }))
    b.art(POPPINS, x0, y0, p) { r -> if (r > 14) -rnd(sway * 0.6) else 0 }
    b.ink(Ink.WHITE) { for (s in 0..1) b.set(x0 + 10 + s * 2 - rnd(sway * 0.6) - (if (s == 0) kick else 0), y0 + 20 - (if (s == 1) kick else 0), 1.0) }
}

private fun poppinsS(b: Buf, t: Double) {
    val dx = rnd(3 * sin(t / 420))
    val dy = if (tk(t, 300.0) % 2 == 0) 0 else 1
    b.art(listOf("..uuu..", ".uuuuu.", "uuuuuuu", "...w...", "...hh..", "...cc..", "..ccc.."), 9 + dx, dy, mapOf('u' to (Ink.RED to 0.9), 'w' to (Ink.SILVER to 0.8), 'h' to (Ink.SKIN to 1.0), 'c' to (Ink.BLUE to 0.7)))
}

// --- wait: a fishing float bobs, then it is pulled under ---------------------------------------------------------------------------------------------------------------

private val FLOAT = listOf("...a...", "...a...", "...a...", "..rrr..", ".rrrrr.", "rrrrrrr", "rrrrrrr", "rrrrrrr", "ooooooo", "wwwwwww", "wwwwwww", ".wwwww.", "..www..", "...w...", "...w...")

private fun float(b: Buf, t: Double) {
    val bite = t - 820
    val dy = when {
        bite in 0.0..480.0 -> rnd(9 * ease(bite / 120) * (1 - ease((bite - 330) / 150))) // under, and up again
        t in 520.0..580.0 || t in 660.0..720.0 -> 2 // a nibble, and one more
        bite > 480 -> -rnd(2 * sin(min(1.0, (bite - 480) / 260) * PI))
        else -> rnd(0.8 * sin(t / 170))
    }
    val sea = 14
    b.ink(Ink.SILVER) { for (y in 17 + dy..24) b.put(12, y, 0.4) }
    b.art(FLOAT, 9, 3 + dy, mapOf('a' to (Ink.YELLOW to 1.0), 'r' to (Ink.RED to 0.8), 'w' to (Ink.WHITE to 1.0)))
    // what is under the water is dim; the surface runs in front
    for (i in b.a.indices) if (i / 25 >= sea) b.a[i] *= 0.45f
    b.ink(Ink.BLUE) {
        for (x in 0..24) {
            if (abs(x - 12) > 4 || dy > 5) b.put(x, sea, 0.75)
            if (Math.floorMod(x + tk(t, 140.0), 7) < 3 && abs(x - 12) > 5) b.put(x, 18, 0.4)
            if (Math.floorMod(x - tk(t, 180.0), 8) < 3 && abs(x - 12) > 3) b.put(x, 22, 0.35)
        }
    }
    for (at in doubleArrayOf(520.0, 820.0, 1300.0)) { // rings run off over the water
        val q = up(t, at, 420.0)
        if (q > 0 && q < 1) b.ink(Ink.CYAN) { for (s in intArrayOf(-1, 1)) for (k in 0..2) b.set(12 + s * rnd(5 + 7 * q - k), sea - 1 - (if (k == 1) 1 else 0), 1 - 0.6 * q) }
    }
}

private fun floatS(b: Buf, t: Double) {
    val m = t % 1300
    val dy = if (m in 800.0..1060.0) 3 else if (tk(t, 260.0) % 2 == 0) 0 else 1
    b.art(listOf("..a..", ".rrr.", "rrrrr", "rrrrr", "wwwww", ".www."), 10, 17 + dy, mapOf('a' to (Ink.YELLOW to 1.0), 'r' to (Ink.RED to 0.9), 'w' to (Ink.WHITE to 1.0)))
    b.ink(Ink.BLUE) { for (x in 3..21) { b.set(x, 22, if (Math.floorMod(x + tk(t, 130.0), 6) < 4) 0.8 else 0.3); b.set(x, 23, 0.0); b.set(x, 24, 0.0) } }
}

// --- wait: at a bus stop in the rain ----------------------------------------------------------------------------------------------------------------------------------------

private val WAITER = listOf(
    ".....u.....", "...uuuuu...", ".uuvuuuvuu.", "uuuvuuuvuuu", "u.uuu.uuu.u", "...w.hhh...", "...w.ffh...", "...w.ffh...", "...wkkkkk..", "...fkkkkkk.",
    "...w.kkkok.", ".....kkkok.", ".....kkkof.", ".....kkkk..", ".....pp.pp.", ".....pp.pp.", "....sss.sss",
)
private val WATCH = WAITER.take(5) + listOf("...w.......", "...w.hhh...", "...w.ffh...", "...wkffkk..", "...fkkkokk.", "...wyffokk.", ".....kkkk..", ".....kkkk..") + WAITER.drop(13)

private fun busStop(b: Buf, t: Double) {
    b.ink(Ink.SKY) { // even slanting rain, none under the umbrella
        Grid.each { x, y ->
            val u = x + y / 3
            if (y < 22 && u % 3 == 0 && Math.floorMod(y - tk(t, 34.0) + u * 7, 9) < 5 && !(x in 12..22 && y > 8)) b.put(x, y, 0.32)
        }
    }
    b.ink(Ink.SILVER) { for (x in 3..21) b.put(x, 22, 0.6) }
    // headlights sweep in at the end: here it comes
    val q = ease(up(t, 1120.0, 280.0))
    if (q > 0) {
        val lx = -3 + 4.5 * q
        b.ink(Ink.YELLOW) { Grid.each { x, y -> if (y < 22 && x > lx && x < lx + 12 * q && abs(y - 18) <= 1.4 + (x - lx) * 0.2) b.set(x, y, 0.5 - 0.02 * x) } }
        b.ink(Ink.YELLOW) { b.disc(lx, 18.0, 2.4, 1.0) }
    }
    // the post with its round sign: a ring and a bar across it
    b.off(Mask().rect(4, 13, 6, 21))
    b.flat(Mask().rect(5, 14, 5, 21), Ink.SILVER, 1.0)
    b.off(Mask().circle(5.0, 9.0, 5.6))
    b.ink(Ink.RED) { b.ring(5.0, 9.0, 4.1, 1.0, 1.0) }
    b.flat(Mask().rect(0, 8, 10, 10), Ink.SKY, 0.55)
    val look = t in 450.0..1000.0
    val rows = if (look) WATCH else WAITER
    b.off(wide(mask { x, y -> (rows.getOrNull(y - 5)?.getOrNull(x - 12) ?: '.') != '.' }))
    b.art(rows, 12, 5, mapOf('u' to (Ink.RED to 0.9), 'v' to (Ink.RED to 0.3), 'w' to (Ink.SILVER to 0.8), 'h' to (Ink.BROWN to 0.45), 'f' to (Ink.SKIN to 1.0), 'k' to (Ink.BLUE to 0.75), 'p' to (Ink.INDIGO to 0.5), 's' to (Ink.CREAM to 1.0), 'y' to (Ink.YELLOW to 1.0)))
    if (!look && tk(t, 130.0) % 2 == 0) b.ink(Ink.CREAM) { b.set(16, 21, 0.0); b.set(17, 21, 0.0); b.set(16, 20, 1.0) } // the toe taps
}

private fun busStopS(b: Buf, t: Double) {
    val x = rnd(17 - ((t / 1500) % 1.0) * 24)
    b.art(listOf(".bbbbbbbbbb.", "bwwbwwbwwbwb", "bwwbwwbwwbwb", "bbbbbbbbbbbb", "ybbbbbbbbbbb", ".oooo..oooo."), x, 17, mapOf('b' to (Ink.RED to 0.6), 'w' to (Ink.AMBER to 1.0), 'y' to (Ink.YELLOW to 1.0)))
    b.ink(Ink.WHITE) { for (w in intArrayOf(2, 8)) for (d in 0..3) b.set(x + w + d % 2, 22 + d / 2, 0.9) }
    b.ink(Ink.SKY) { for (n in 0..4) { val y = ((t / 70 + n * 5) % 9).toInt() - 1; for (k in 0..1) if (y + k < 8) b.put(5 + n * 4 - k, y + k, 0.6) } }
}

// --- wait: a skeleton still sits on the bench -------------------------------------------------------------------------------------------------------------------------------------

private val SKELETON = listOf("....bbbbb....", "...bbbbbbb...", "..bbbbbbbbb..", "..boobbboob..", "..boobbboob..", "..bbbbobbbb..", "...bbbbbbb...", "...b.b.b.b...")
private val BONES = listOf(
    "......b......", "..bbbbbbbbb..", ".b....b....b.", ".b.bbbbbbb.b.", "b.....b.....b", "b..bbbbbbb..b", "b.....b.....b", ".b..bbbbb..b.", "..b.bbbbb.b..", "...bb...bb...", "...b.....b...", "...b.....b...", "...b.....b...", "..bb.....bb..",
)

private fun bones(b: Buf, t: Double) {
    // the bench
    b.ink(Ink.BROWN) { for (y in intArrayOf(11, 14)) for (x in 1..23) b.put(x, y, 0.28); for (x in 1..23) { b.put(x, 18, 0.5); b.put(x, 19, 0.3) }; for (x in intArrayOf(3, 21)) for (y in 20..22) b.put(x, y, 0.3) }
    // a cobweb from the skull to the bench, a spider on its thread
    b.ink(Ink.SILVER) {
        for ((x, y) in listOf(23 to 11, 21 to 5, 17 to 12)) b.soft(16.0, 5.0, x.toDouble(), y.toDouble(), 0.5)
        for (k in 1..2) { b.soft(16 + k * 2.4, 5.0, 16 + k * 2.6, 5 + k * 2.4, 0.4); b.soft(16 + k * 2.6, 5 + k * 2.4, 16 + k * 0.6, 5 + k * 2.8, 0.4) }
        val sy = 8 + rnd(5 * abs(sin(t / 520)))
        for (y in 6 until sy) b.put(4, y, 0.4)
        b.art(listOf("s.s", "sss", "s.s"), 3, sy, mapOf('s' to (Ink.SILVER to 0.8)))
    }
    val tilt = if (t in 500.0..780.0) -1 else if (t in 780.0..1060.0) 1 else 0 // is it coming? left, right
    val y0 = if (t > 1120) 2 else 1 // no: the jaw drops on the chest
    val body = mask { x, y -> (BONES.getOrNull(y - 10)?.getOrNull(x - 6) ?: '.') == 'b' }
    b.off(mask { x, y -> body[x, y] || body[x - 1, y] || body[x + 1, y] })
    b.art(BONES, 6, 10, mapOf('b' to (Ink.CREAM to 0.75)))
    b.off(Mask().rect(7 + tilt, y0 - 1, 17 + tilt, y0 + 7))
    b.art(SKELETON, 6 + tilt, y0, mapOf('b' to (Ink.CREAM to 1.0)))
    b.ink(Ink.CREAM) { for (x in 1..5) b.set(9 + x + tilt, y0 + 8, 0.9) }
    b.ink(Ink.RED) { for (s in intArrayOf(-1, 1)) b.set(12 + s * 2 + tilt * 2, y0 + 4, 0.6) }
}

private fun bonesS(b: Buf, t: Double) {
    val k = intArrayOf(0, -1, 0, 1)[tk(t, 320.0) % 4]
    b.ink(Ink.CREAM) {
        b.sprite(listOf(".#####.", "#######", "#..#..#", "#..#..#", "###.###", ".#####.", ".#.#.#."), 9 + k, 17, 1.0)
        b.line(3, 24, 8, 24, 0.4)
        b.line(16, 24, 21, 24, 0.4)
    }
}

// --- wait: the kettle comes to the boil ----------------------------------------------------------------------------------------------------------------------------------------------

private fun kettle(b: Buf, t: Double) {
    val boil = ease(up(t, 350.0, 450.0))
    val hot = boil > 0.9
    val hop = if (hot) intArrayOf(1, 2, 0, 1)[tk(t, 60.0) % 4] else 0
    // the steam shoots out of the spout
    if (boil > 0.05) b.ink(Ink.ICE) { for (k in 0..5) { val q = (t / 520 + k / 6.0) % 1.0; b.disc(3.5 - 0.5 * q + sin(q * 6 + k) * 0.8, 8.5 - 9 * q * boil, 0.6 + 2.0 * q * boil, boil * 0.8 * (1 - 0.7 * q)) } }
    b.ink(Ink.SILVER) { b.ring(13.5, 8.0, 6.2, 1.4, 0.75) }
    b.off(Mask().rect(0, 10, 24, 24))
    val body = mask { x, y -> y in 10..20 && abs(x - 13.5) <= 5.0 + 3.6 * ((y - 9) / 11.0).pow(0.6) }
    b.front(body.add(Mask().poly(1.5, 8.6, 4.6, 8.6, 9.0, 14.0, 8.0, 19.0)), Ink.RED, 0.55)
    b.ink(Ink.WHITE) { for (y in 12..16) b.set(18, y, 1.0); b.set(17, 11, 0.9) }
    val ly = 8 - hop
    b.off(Mask().rect(8, 9 - hop, 19, 9))
    b.flat(Mask().rect(9, ly, 18, ly).rect(10, ly - 1, 17, ly - 1), Ink.RED, 0.9)
    b.flat(Mask().rect(13, ly - 3, 14, ly - 2), Ink.CREAM, 1.0)
    b.ink(Ink.CYAN) { for (x in 7..20) { val h = 1 + rnd(1.2 + 1.1 * sin(x * 1.9 + t / 60)); for (y in 0 until h) b.put(x, 24 - y, if (y == h - 1) 0.6 else 1.0) } }
}

private fun kettleS(b: Buf, t: Double) {
    val hop = if (tk(t, 100.0) % 2 == 0) 1 else 0
    b.ink(Ink.RED) {
        b.sprite(listOf("....#######.", "##.#########", ".###########", "..##########", "...########."), 7, 20, 0.6)
        for (x in 12..17) b.put(x, 19 - hop, 1.0)
        for (x in 14..15) b.put(x, 18 - hop, 1.0)
    }
    b.ink(Ink.ICE) { for (k in 0..2) { val q = (t / 730 + k / 3.0) % 1.0; b.disc(6 - 2.5 * q, 20 - 2.6 * q, 0.3 + 0.8 * q, 0.9 * (1 - q * 0.6)) } }
    b.off(Mask().rect(0, 8, 24, 16))
}

// --- wait: the toaster pops --------------------------------------------------------------------------------------------------------------------------------------------------------------

private val TOAST = listOf(".ccc.ccc.", "cwwwcwwwc", "cwwwwwwwc", "cwwwwwwwc", ".cwowowc.", ".cwowowc.", ".cwwwwwc.", ".cwooowc.", ".cwwwwwc.", ".ccccccc.")

private fun toaster(b: Buf, t: Double) {
    val q = t - 880 // since the pop
    val top = when {
        q < 0 -> rnd(5 + 7 * ease(up(t, 60.0, 160.0))) // it goes down
        q < 320 -> rnd(12 - 13 * sin(min(1.0, q / 320) * 0.74 * PI))
        else -> 3 // and sits in the slot, done
    }
    b.art(TOAST, 8, top, mapOf('c' to (Ink.BROWN to 0.5), 'w' to (Ink.CREAM to 1.0)))
    val k = if (q in 0.0..90.0) 1 else 0
    b.off(Mask().rect(0, 11 + k, 24, 24))
    b.ink(Ink.SILVER) { b.shade(Mask().rect(2, 13 + k, 20, 22).rect(3, 12 + k, 19, 12 + k).rect(4, 11 + k, 18, 11 + k), 0.45, over = true); for (x in intArrayOf(4, 5, 17, 18)) b.set(x, 23, 0.6) }
    b.flat(Mask().rect(6, 11 + k, 18, 11 + k), Ink.SILVER, 0.12)
    // the wires heat up behind a window
    val heat = if (q > 0) 1 - up(q, 0.0, 500.0) else ease(up(t, 180.0, 450.0))
    b.off(Mask().rect(5, 14, 17, 20))
    b.ink(Ink.ORANGE) { for (y in intArrayOf(15, 17, 19)) for (x in 6..16) b.set(x, y, 0.15 + 0.85 * heat * (0.85 + 0.15 * sin(x + t / 60))) }
    val lever = if (q >= 0) 13 else rnd(13 + 6 * ease(up(t, 60.0, 160.0)))
    b.ink(Ink.SILVER) { for (y in 13..20) b.put(22, y, 0.3) }
    b.flat(Mask().rect(21, lever, 23, lever + 1), Ink.RED, 1.0)
    if (q in 0.0..260.0) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) b.soft(12 + s * 7.0, 8 - q / 90, 12 + s * 8.6, 5 - q / 90, 1 - q / 260) }
}

private fun toasterS(b: Buf, t: Double) {
    val m = t % 1100
    val out = m > 650
    b.art(listOf(".ccc.", "cwwwc", "cwwwc", "cwwwc"), 10, if (!out) 21 else if (m < 760) 17 else 18, mapOf('c' to (Ink.BROWN to 0.6), 'w' to (Ink.CREAM to 1.0)))
    b.ink(Ink.SILVER) { for (y in 21..24) for (x in 6..18) b.set(x, y, if (y == 21) 0.8 else 0.4) }
    b.ink(Ink.ORANGE) { for (x in 8..16) b.set(x, 23, if (out) 0.3 else 0.5 + 0.5 * (m / 650)) }
    b.ink(Ink.RED) { for (x in 19..20) b.set(x, if (out) 21 else 23, 1.0) }
}

// --- wait: fingers drum on the table ------------------------------------------------------------------------------------------------------------------------------------------------------------

private fun drum(b: Buf, t: Double) {
    b.ink(Ink.BROWN) { for (x in 0..24) { b.put(x, 20, 0.7); for (y in 21..24) b.put(x, y, if ((x + y * 5) % 11 < 2) 0.12 else 0.26) } }
    val m = t % 620
    // from the little finger to the first: up, and down with a knock
    val left = intArrayOf(2, 7, 13, 18)
    val tip = IntArray(4) { k -> val q = (m - k * 95) / 190; intArrayOf(18, 19, 19, 17)[k] - (if (q in 0.0..1.0) rnd(5 * sin(PI * q)) else 0) }
    val hand = Mask().rect(3, 4, 21, 8).rect(4, 3, 20, 3).rect(6, 1, 18, 2)
    for (k in 0..3) hand.rect(left[k] + (if (k == 0) 1 else 0), 8, left[k] + 3, tip[k])
    for (k in 0..3) { hand.cut(left[k] + (if (k == 0) 1 else 0), tip[k]); hand.cut(left[k] + 3, tip[k]) } // round tips
    b.ink(Ink.SKIN) { b.shade(hand, 0.62, over = true); for (k in 0..3) for (x in 1..2) b.set(left[k] + x, tip[k] - 7, 0.2) }
    for (k in 0..3) {
        val x0 = left[k]
        if (k < 3) for (y in 6..19) b.set(x0 + 4, y, 0.0) // the gaps between the fingers
        b.ink(Ink.PINK) { for (y in tip[k] - 3..tip[k] - 1) for (x in 1..2) b.set(x0 + x, y, 1.0) } // nails
        val hit = m - k * 95 - 180
        if (hit in 0.0..120.0) b.ink(Ink.YELLOW) { b.set(x0 - 1, 19, 1.0); b.set(x0 + 4, 19, 1.0); for (x in 0..3) b.set(x0 + x, 20, 1.0) }
    }
    b.ink(Ink.BLUE) { for (x in 9..15) b.set(x, 0, 0.5); for (x in 6..18) b.set(x, 1, 0.9) }
}

private fun drumS(b: Buf, t: Double) {
    val m = tk(t, 110.0) % 6
    for (k in 0..3) {
        val up = if (m == k) 2 else 0
        b.ink(Ink.SKIN) { for (y in 0..6 - up) for (x in 0..2) b.put(5 + k * 4 + x, y, 0.6); for (y in 5 - up..6 - up) b.set(6 + k * 4, y, 1.0) }
        if (m == k + 1) b.ink(Ink.YELLOW) { for (x in 0..2) b.set(5 + k * 4 + x, 7, 1.0) }
    }
}

// --- miss: a faithful dog before a closed door ----------------------------------------------------------------------------------------------------------------------------------------------------------

private val HOUND = listOf(
    "....eedddd..", "...eeddddd..", "...eeddoddd.", "...eedddddnn", "...eeddddd..", "....e.ddd...", "....rrrrr...", "....ddddd...", "...dddddd...", "..ddddddd...", ".dddddddd...", ".dddddd.dd..",
    "ddddddd.dd..", "ddddddd.dd..", "dddddd.dddd.",
)
private val HOUND_UP = listOf("....e..e....", "....ee.ee...", "....eeddee..", "....dddddd..", "....ddodddd.", "....dddddddnn", "....ddddddo.") + HOUND.drop(6)

private fun faithful(b: Buf, t: Double) {
    val hears = t > 560
    val light = ease(up(t, 900.0, 200.0))
    // the door: a frame, two panels, a knob
    b.ink(Ink.AMBER) { b.shade(Mask().rect(13, 2, 22, 21), 0.34); for (y in 1..21) b.put(12, y, 0.75); for (x in 12..23) b.put(x, 1, 0.75) }
    for ((y0, y1) in listOf(4 to 10, 13 to 19)) for (y in y0..y1) for (x in 15..20) if (y == y0 || y == y1 || x == 15 || x == 20) b.set(x, y, 0.0)
    b.ink(Ink.YELLOW) { b.set(14, 11, 1.0); b.set(14, 12, 1.0) }
    b.ink(Ink.SILVER) { for (x in 2..22) b.put(x, 23, 0.4) }
    if (light > 0) b.ink(Ink.YELLOW) { for (x in 13..21) b.set(x, 22, light) } // someone is coming
    val rows = if (hears) HOUND_UP else HOUND
    val y0 = 23 - rows.size
    b.off(wide(mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - 2) ?: '.') != '.' }))
    // the tail lies still, then it beats
    val wag = if (!hears) 0 else if (tk(t, 90.0) % 2 == 0) 3 else 1
    b.ink(Ink.BROWN) { b.soft(3.0, 20.0, 0.6, 18.0 - wag * 1.4, 0.9); b.soft(3.0, 21.0, 1.2, 18.5 - wag * 1.3, 0.7) }
    b.art(rows, 2, y0, mapOf('d' to (Ink.BROWN to 0.95), 'e' to (Ink.BROWN to (if (hears) 0.95 else 0.45)), 'n' to (Ink.WHITE to 0.6), 'r' to (Ink.RED to 0.35)))
}

private fun faithfulS(b: Buf, t: Double) {
    val w = tk(t, 130.0) % 3
    b.ink(Ink.BROWN) {
        b.sprite(listOf("......##..", ".....####.", ".....#.###", ".....####.", "..#####...", "######....", "#####.#...", "####.##..."), 8, 17, 0.8)
        b.line(8, 22, 6 - w % 2, 20 - w, 1.0)
    }
}

// --- miss: two armchairs by a lamp, one is empty ------------------------------------------------------------------------------------------------------------------------------------------------------------

private val ARMCHAIR = listOf("..aaaaaa..", ".aaaaaaaa.", ".abbbbbba.", ".abbbbbba.", ".abbbbbba.", "aaobbbboaa", "aaobbbboaa", "aaooooooaa", "aaccccccaa", "aaccccccaa", "aaaaaaaaaa", ".l......l.")
private val SITTER = listOf("..hhhh..", ".hhhhhh.", ".hffffh.", "..ffff..", "..ffff..", ".kkkkkk.", "kkkkkkkk", "kokkkkok", "fokkkkof", "..pppp..", "..p..p..", "..p..p..", ".ss..ss.")

private fun armchairs(b: Buf, t: Double) {
    val on = !(t in 620.0..690.0 || t in 760.0..810.0) // the lamp blinks
    val l = if (on) 1.0 else 0.25
    b.ink(Ink.BROWN) { for (x in 2..22) b.put(x, 22, 0.3) }
    b.ink(Ink.SILVER) { for (y in 7..21) b.set(12, y, 0.55); for (x in 10..14) b.set(x, 22, 0.7) }
    b.ink(Ink.AMBER) { b.shade(mask { x, y -> y in 1..6 && abs(x - 12) <= 2 + (y - 1) * 0.6 }, 0.75 * l + 0.1, over = true); for (x in 8..16) b.set(x, 7, l) }
    for (s in 0..1) b.art(ARMCHAIR, 1 + s * 13, 10, mapOf('a' to (Ink.GREEN to 0.42), 'b' to (Ink.GREEN to 0.2), 'c' to (Ink.GREEN to (if (s == 1 && on) 0.85 else 0.5)), 'l' to (Ink.BROWN to 0.5)), s == 1)
    // the one who is left looks over at the empty one, then hangs the head
    val nod = if (t > 1330) 1 else 0
    b.off(Mask().rect(2, 8, 9, 12 + nod))
    val p = mapOf('h' to (Ink.SILVER to 0.6), 'f' to (Ink.SKIN to 1.0), 'k' to (Ink.ROSE to 0.8), 'p' to (Ink.INDIGO to 0.6), 's' to (Ink.CREAM to 1.0))
    b.art(SITTER.drop(5), 2, 13, p)
    b.art(SITTER.take(5), 2, 8 + nod, p)
    val e = if (t > 960) 1 else 0
    for (x in intArrayOf(4, 6)) b.set(x + e, 11 + nod, 0.0)
}

private fun armchairsS(b: Buf, t: Double) {
    val m = tk(t, 400.0) % 4
    for (s in 0..1) b.art(listOf(".aaaaa.", "aabbbaa", "aabbbaa", "aacccaa", "aaaaaaa"), 4 + s * 10, 19, mapOf('a' to (Ink.GREEN to 0.5), 'b' to (Ink.GREEN to 0.2), 'c' to (Ink.GREEN to 0.9)))
    b.ink(Ink.SKIN) { for (y in 17..19) for (x in 6..8) b.set(x + (if (m == 1 || m == 2) 1 else 0), y + (if (m == 3) 1 else 0), 1.0) }
    b.ink(Ink.ROSE) { for (x in 6..8) b.set(x, 21, 0.8) }
}

// --- miss: a locket opens, two portraits in it -------------------------------------------------------------------------------------------------------------------------------------------------------------------------

private val HER = listOf(".hhhhh.", "hhhhhhh", "hhfffhh", "hfofofh", "hfffffh", "hffoffh", "hh.f.hh", "hkkkkkh")
private val HIM = listOf(".hhhhh.", ".hhhhhh", ".hffffh", ".fofof.", ".fffff.", ".hhhhh.", "...f...", ".kkkkk.")
private val STAR_CUT = listOf("...#...", "...#...", ".#####.", "..###..", ".##.##.", ".#...#.")

private fun locket(b: Buf, t: Double) {
    val open = ease(up(t, 420.0, 330.0))
    val cx = 12 + rnd(1.2 * sin(t / 150) * (1 - open))
    b.ink(Ink.AMBER) { for (s in intArrayOf(-1, 1)) for (k in 0..6) b.put(cx + s * (1 + k), 6 - k, if (k % 2 == 0) 1.0 else 0.5); b.ring(cx.toDouble(), 7.0, 1.0, 1.0, 0.9) }
    fun shell(x: Double, rx: Double, lid: Boolean) {
        val out = Mask().ellipse(x, 15.0, rx, 7.2)
        b.off(wide(out))
        b.ink(Ink.AMBER) { b.shade(out, if (lid) 0.62 else 0.7, over = true) }
        if (!lid) b.flat(Mask().ellipse(x, 15.0, rx - 1.4, 5.8), Ink.AMBER, 0.0)
    }
    if (open < 0.5) { // shut: a star is cut in its lid; the lid narrows as it swings
        shell(cx.toDouble(), 6.9, false)
        val w = 6.9 * (1 - 1.7 * open)
        shell(cx - 6.9 + w, w, true)
        if (open == 0.0) for (r in STAR_CUT.indices) for (k in 0..6) if (STAR_CUT[r][k] == '#') b.set(cx - 3 + k, 12 + r, 0.0)
        return
    }
    val q = (open - 0.5) * 2
    fun pal(hair: Int, coat: Int) = mapOf('h' to (hair to 0.5), 'f' to (Ink.SKIN to 1.0), 'k' to (coat to 0.75))
    val lx = cx - 6.2 * q
    val rx = cx + 6.2 * q
    shell(rx, 5.9, false)
    b.art(if (t in 1150.0..1290.0) HIM.mapIndexed { r, s -> if (r == 3) ".fffof." else s } else HIM, rnd(rx) - 3, 11, pal(Ink.BROWN, Ink.BLUE)) // he winks
    shell(lx, 5.9 * max(0.2, q), false)
    if (q > 0.7) b.art(HER, rnd(lx) - 3, 11, pal(Ink.ORANGE, Ink.ROSE))
}

private fun locketS(b: Buf, t: Double) {
    val o = t % 1400 > 600
    val k = if (o) 0 else rnd(1.4 * sin(t / 170))
    b.ink(Ink.AMBER) {
        b.line(9, 0, 12 + k, 1, 0.6)
        b.line(15, 0, 12 + k, 1, 0.6)
        if (!o) b.sprite(listOf(".###.", "#####", "#####", "#####", ".###."), 10 + k, 2, 0.95) else for (s in 0..1) b.sprite(listOf(".###.", "#...#", "#...#", "#...#", ".###."), 7 + s * 6, 2, 0.95)
    }
    if (o) b.ink(Ink.SKIN) { for (s in 0..1) for (y in 3..5) b.put(9 + s * 6, y, 1.0) }
}

// --- mail: a letter is sealed with wax ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

private val WAX_HEART = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")

private fun seal(b: Buf, t: Double) {
    val push = if (t in 480.0..560.0) 1 else 0
    b.ink(Ink.CREAM) { // the back of an envelope, its flap down
        for (y in 7..22) for (x in 1..23) {
            val v = y - 7 - (11 - abs(x - 12))
            val fold = y > 14 && abs((22 - y) - (11 - abs(x - 12)) * 0.75) < 0.6
            b.set(x, y + push, if (v == 0 || fold) 0.0 else if (y == 7 || x == 1) 0.75 else if (v < 0) 0.5 else 0.3)
        }
    }
    // the wax: a drop at first, pressed flat and wide by the stamp
    val hit = t > 480
    val r = if (hit) 6.2 else 2.4 + 1.6 * up(t, 0.0, 300.0)
    val cy = 16 + push
    b.front(mask { x, y -> hypot(x - 12.0, y - cy.toDouble()) <= r + 0.5 * sin(kotlin.math.atan2(y - cy.toDouble(), x - 12.0) * 5 + 1) }, Ink.RED, 0.85)
    if (hit) b.ink(Ink.RED) { // a heart stays in it
        b.flat(Mask().circle(12.0, cy.toDouble(), 4.7), Ink.RED, 0.14)
        for (k in WAX_HEART.indices) for (x in 0..6) if (WAX_HEART[k][x] == '#') b.set(9 + x, cy - 2 + k, 1.0)
    }
    // the stamp comes down, stays, goes up
    val y = rnd(16.0 - 11 * (1 - ease(up(t, 140.0, 340.0))) - 24 * ease(up(t, 760.0, 320.0)))
    if (y < -3) return
    val brass = Mask().rect(8, y - 2, 16, y)
    val neck = Mask().rect(11, y - 5, 13, y - 3)
    val knob = Mask().ellipse(12.0, y - 9.0, 3.4, 4.2)
    b.off(wide(Mask().add(brass).add(neck).add(knob)))
    b.ink(Ink.AMBER) { b.shade(brass, 0.8, over = true); b.shade(neck, 0.6, over = true) }
    b.ink(Ink.BROWN) { b.shade(knob, 0.6, over = true) }
}

private fun sealS(b: Buf, t: Double) {
    val m = t % 1000
    val y = if (m in 300.0..560.0) 2 else 0
    b.ink(Ink.BROWN) { for (x in 11..13) for (d in -2..1) b.put(x, y + d, 0.6) }
    b.ink(Ink.AMBER) { for (x in 9..15) b.put(x, y + 2, 1.0) }
    b.ink(Ink.RED) { for (x in 9..15) if (m > 300 || x in 11..13) b.put(x, 5, 0.9); for (x in 10..14) b.put(x, 6, 0.9) }
    b.ink(Ink.CREAM) { for (x in 4..20) b.put(x, 7, 0.6) }
}

// --- mail: a carrier pigeon brings a letter ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

private val PIGEON = listOf(
    "...........ppp...", "..........ppppp..", "..........ppopp..", "..........ppppkkk", "..........pppp...", ".........nnnn....", "........nnnnn....", ".......bbbbbbb...", ".....bbbbbbbbbb..", "...wwwwwwbbbbbb..",
    "..wwwwwwwwbbbbb..", ".wdwwwwwwwbbbbb..", "twwdddwwwwbbbb...", "tttwwwdwwbbbb....", ".tt..bbbbbbb.....", ".......bbb.......", ".......l.l.......", "......ll.ll......",
)
private val LETTER = listOf("w.wwwww.w", "ww.www.ww", "www.w.www", "wwwwwwwww", "wwwwwwwww", "wwwwwwwww")

private fun pigeon(b: Buf, t: Double) {
    val come = ease(up(t, 0.0, 280.0)) // she hops on the sill
    val nod = if (t > 1000 && tk(t, 130.0) % 2 == 0) 1 else 0
    val y0 = 4 - rnd(3 * sin(come * PI))
    val x0 = 1 - rnd(4 * (1 - come))
    b.ink(Ink.AMBER) { for (x in 2..22) b.put(x, 22, 0.6); for (x in 3..21) b.put(x, 23, 0.25) }
    val p = mapOf('p' to (Ink.SILVER to 0.85), 'n' to (Ink.MINT to 0.5), 'b' to (Ink.SILVER to 0.95), 'w' to (Ink.SKY to 0.55), 'd' to (Ink.SKY to 0.15), 't' to (Ink.SKY to 0.35), 'k' to (Ink.AMBER to 1.0), 'l' to (Ink.ROSE to 0.9))
    b.art(PIGEON, x0, y0, p)
    if (nod == 1) { b.off(Mask().rect(x0 + 10, y0, x0 + 17, y0 + 4)); b.art(PIGEON.take(5), x0 + 1, y0 + 1, p) }
    // the letter hangs from the beak; she lets it go and it lands
    val drop = t - 800
    val ly = if (drop < 0) y0 + 4 else min(16, rnd(y0 + 4 + drop * drop / 4200))
    b.off(Mask().rect(x0 + 13, ly - (if (drop < 0) 0 else 1), x0 + 23, ly + 5))
    b.art(LETTER, x0 + 14, ly, mapOf('w' to (Ink.CREAM to 1.0)))
}

private fun pigeonS(b: Buf, t: Double) {
    val k = tk(t, 240.0)
    val nod = k % 2
    val x = 4 + k % 4
    b.ink(Ink.SILVER) { b.sprite(listOf("####", "####"), x + 5 + nod, 18, 1.0); b.sprite(listOf("...#####", "########", "#######.", "..####.."), x, 20, 0.6) }
    b.ink(Ink.ROSE) { b.put(x + 3 + nod, 24, 0.9); b.put(x + 5 - nod, 24, 0.9) }
    b.ink(Ink.CREAM) { for (y in 0..3) for (c in 0..4) b.put(x + 10 + nod + c, 19 + y, if (y == 1 && c in 1..3 || y == 0 && (c == 0 || c == 4)) 0.3 else 1.0) }
    b.set(x + 7 + nod, 18, 0.0)
}

// --- mail: a postage stamp is cancelled --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

private val QUEEN = listOf("....c.c.c..", "....ccccc..", "...hhhhhh..", "..hhhhhff..", ".hhhhhffff.", ".hhhhffffff", "..hhhhffff.", "...hhffff..", "....hff....", "....fff....", "..fffffff..", ".fffffffff.")

private fun stamp(b: Buf, t: Double) {
    val k = if (t in 620.0..700.0) 1 else 0
    val x0 = 3
    val y0 = 1 + k
    for (y in 0..21) for (x in 0..18) { // paper with a toothed edge, a picture on a dark field
        val rim = y == 0 || y == 21 || x == 0 || x == 18
        val field = y in 3..18 && x in 3..15
        if (!rim || (if (y == 0 || y == 21) x else y) % 2 == 0) b.ink(if (field) Ink.INDIGO else Ink.CREAM) { b.set(x0 + x, y0 + y, if (field) 0.14 else 0.8) }
    }
    b.art(QUEEN, x0 + 4, y0 + 6, mapOf('c' to (Ink.YELLOW to 1.0), 'h' to (Ink.BROWN to 0.5), 'f' to (Ink.SKIN to 1.0)))
    if (t > 620) { // the postmark: two rings and the waves
        val inked = mask { x, y -> val r = hypot(x - 17.0, y - 18.0 - k); r in 3.9..5.0 || r < 1.3 }
        for (n in 0..1) for (x in 1..11) inked[x, 18 + n * 3 + k + rnd(0.7 * sin(x * 1.1))] = true
        b.off(wide(inked))
        b.flat(inked, Ink.RED, 1.0)
    }
    // the rubber stamp comes down and goes up
    val y = rnd(18 - 23 * (1 - ease(up(t, 330.0, 290.0))) - 30 * ease(up(t, 720.0, 260.0)))
    if (t < 330 || y < -8) return
    val pad = mask { x, yy -> ((x - 17) / 5.6).pow(2) + ((yy - y) / 3.0).pow(2) <= 1 }
    val grip = Mask().rect(16, y - 11, 18, y - 3).ellipse(17.0, y - 11.0, 2.8, 2.8)
    b.off(wide(Mask().add(pad).add(grip)))
    b.ink(Ink.SILVER) { b.shade(pad, 0.6, over = true) }
    b.ink(Ink.BROWN) { b.shade(grip, 0.75, over = true) }
}

private fun stampS(b: Buf, t: Double) {
    val m = t % 1200
    b.ink(Ink.CREAM) { for (y in 17..24) for (x in 7..17) { val rim = y == 17 || y == 24 || x == 7 || x == 17; if (!rim || (x + y) % 2 == 0) b.put(x, y, if (rim || y == 18 || y == 23 || x == 8 || x == 16) 0.9 else 0.15) } }
    b.ink(Ink.SKIN) { b.sprite(listOf(".##.", ".###", ".##.", "####"), 10, 19, 1.0) }
    if (m > 350) b.ink(Ink.RED) { b.ring(16.0, 21.0, 2.6, 1.0, if (m < 500) 1.0 else 0.8) }
    b.off(Mask().rect(0, 8, 24, 16))
}
