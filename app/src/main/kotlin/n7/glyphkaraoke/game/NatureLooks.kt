package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Looks of the sky, light, nature and animals. */
internal val NATURE_LOOKS: List<Look> = listOf(
    Look(Pic.LIGHT, 1, "фонар* лампад* тьм* темнот* lantern* dark darkness", ::lanternS, ::lantern),
    Look(Pic.LIGHT, 2, "включ* выключ* погас* гаси* switch* turn off", ::switchS, ::switch),
    Look(Pic.LIGHT, 3, "сцен* прожектор* софит* stage spotlight* city", ::beamsS, ::beams),
    Look(Pic.ANGEL, 1, "голуб* мира лети* dove* peace fly", ::doveS, ::dove),
    Look(Pic.ANGEL, 2, "поет пой поют песн* музык* sing* song* music", ::harpS, ::harp),
    Look(Pic.ANGEL, 3, "лестниц* рай рая раю небес* stair* heaven* climb*", ::stairsS, ::stairs),
    Look(Pic.STAR, 1, "созвезд* медведиц* карт* считаю constellation* map", ::dipperS, ::dipper),
    Look(Pic.STAR, 2, "смотр* далек* вижу look* watch* far see", ::telescopeS, ::telescope),
    Look(Pic.SKY, 3, "шар* высок* выше high higher balloon*", ::balloonS, ::balloon),
    Look(Pic.SKY, 4, "клетк* свобод* отпус* cage* free freedom", ::cageS, ::cage),
    Look(Pic.SNOW, 3, "снеговик* лепи* snowman", ::snowmanS, ::snowman),
    Look(Pic.GLOBE, 1, "школ* крут* верт* карт* school* spin* turn* round around", ::deskGlobeS, ::deskGlobe),
    Look(Pic.GLOBE, 2, "черепах* медлен* держит* несу slow* carry turtle*", ::turtleS, ::turtle),
    Look(Pic.SEA, 1, "якор* дно дна тон* глуб* anchor* deep bottom", ::anchorS, ::anchor),
    Look(Pic.SEA, 2, "ракуш* жемчуж* берег* shell* pearl* shore beach", ::shellS, ::shell),
    Look(Pic.FLOWER, 1, "кактус* колюч* пустын* cactus desert", ::cactusS, ::cactus),
    Look(Pic.FLOWER, 2, "роз* шип* лепест* rose* thorn* petal*", ::roseS, ::rose),
    Look(Pic.RAINBOW, 1, "краск* рис* кист* раскрас* paint* draw* brush*", ::paletteS, ::palette),
    Look(Pic.AUTUMN, 1, "лес* еж* гриб* forest woods", ::hedgehogS, ::hedgehog),
    Look(Pic.TREE, 1, "игруш* шар* ornament* toy*", ::baubleS, ::bauble),
    Look(Pic.MOON, 5, "сыр* мыш* ем ешь сладк* cheese mouse sweet* eat*", ::cheeseS, ::cheese),
    Look(Pic.CAT, 1, "короб* прят* спрят* box hide*", ::catBoxS, ::catBox),
    Look(Pic.DOG, 1, "мяч* играть бег* ball run* play", ::dachshundS, ::dachshund),
    Look(Pic.BFLY, 1, "гусениц* кокон* стану change* cocoon", ::cocoonS, ::cocoon),
    Look(Pic.SKY, 5, "прыг* пад* парашют* jump* fall* parachute*", ::parachuteS, ::parachute),
    Look(Pic.SKY, 6, "вертол* солнц* над helicopter* chopper* sun above", ::chopperS, ::chopper),
    Look(Pic.SKY, 7, "самолет* рейс* окн* plane* flight window*", ::portholeS, ::porthole),
    Look(Pic.SKY, 8, "ковер ковр* сказк* восток* carpet magic tale", ::carpetS, ::carpet),
    Look(Pic.SKY, 9, "стрекоз* крыл* лечу летит wing wings dragonfly fly*", ::dragonflyS, ::dragonfly),
    Look(Pic.MOON, 6, "затмен* темнот* тьма тьмы eclipse* dark darkness", ::eclipseS, ::eclipse),
    Look(Pic.MOON, 7, "вампир* страш* мыш* bat bats vampire* scary", ::batS, ::bat),
    Look(Pic.MOON, 8, "полноч* двенадцат* midnight twelve", ::midnightS, ::midnight),
    Look(Pic.MOON, 9, "сны снов снах сном снится dream*", ::catcherS, ::catcher),
    Look(Pic.SNOW, 4, "рук* ладон* варежк* перчат* hand* mitten* glove*", ::mittenS, ::mitten),
    Look(Pic.SNOW, 5, "каток катк* коньк* лед льду скольз* skat* ice slide", ::skateS, ::skate),
    Look(Pic.SNOW, 6, "мороз* градус* минус freez* frozen degree* zero", ::frostbiteS, ::frostbite),
    Look(Pic.SNOW, 7, "гор* звер* monster* mountain* wild", ::yetiS, ::yeti),
    Look(Pic.SNOW, 8, "метел* вьюг* пург* дом* blizzard home storm*", ::iglooS, ::igloo),
    Look(Pic.SNOW, 9, "снежк* игра* брос* snowball* throw* play*", ::snowballS, ::snowball),
    Look(Pic.ANGEL, 4, "лебед* бел* чист* swan* white pure", ::swanS, ::swan),
    Look(Pic.ANGEL, 5, "цвет* краск* витраж* colour* color* glass", ::rosetteS, ::rosette),
    Look(Pic.ANGEL, 6, "крыл* wing wings", ::wingsS, ::wings),
    Look(Pic.ANGEL, 7, "перо пера перья пух* легк* feather* light", ::featherS, ::feather),
    Look(Pic.ANGEL, 8, "врат* двер* откро* gate* door* open*", ::gatesS, ::gates),
    Look(Pic.ANGEL, 9, "храм* церк* свят* church* chapel* holy pray*", ::chapelS, ::chapel),
)

private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }
private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }

/** Takes the middle band, where the word is, off a small look. */
private fun Buf.clearWord() { for (y in 8..16) for (x in 0 until Grid.N) a[y * Grid.N + x] = 0f }

/** A sprite in several colours: '#' in the pen's, other letters in [inks], '0' dark. */
private fun Buf.pix(rows: List<String>, x0: Int, y0: Int, v: Double, vararg inks: Pair<Char, Int>) {
    for (r in rows.indices) for ((k, ch) in rows[r].withIndex()) when (ch) {
        '.' -> {}
        '0' -> set(x0 + k, y0 + r, 0.0)
        else -> ink(inks.firstOrNull { it.first == ch }?.second ?: pen) { put(x0 + k, y0 + r, v) }
    }
}

/** The cells of [rows] with the letter [ch], as a mask. */
private fun part(rows: List<String>, ch: Char, x0: Int, y0: Int) = mask { x, y -> rows.getOrNull(y - y0)?.getOrNull(x - x0) == ch }

/** Land on a turning ball of radius [r]: where the continents are at ([x], [y]) from its middle, turned by [rot]. */
private fun land(x: Double, y: Double, r: Double, rot: Double, tilt: Double = 0.0): Boolean {
    val px = (x * cos(tilt) + y * sin(tilt)) / r
    val py = (-x * sin(tilt) + y * cos(tilt)) / r
    val q = 1 - px * px - py * py
    if (q < 0) return false
    val lon = atan2(px, sqrt(q)) + rot
    return sin(lon * 2 + 0.6 * sin(py * 4)) + 0.7 * sin(lon * 3 + 2 + py * 3) - 0.5 * py * py > 0.35
}

// --- light: an old lantern; a spark, the flame catches and its light spreads ---------------------------------------------------

private val LANTERN = listOf(
    ".....hhhhh.....", "...hh.....hh...", "..h.........h..", "..h...ccc...h..", "..h.ccccccc.h..", "..hccccccccch..", "...ccccccccc...",
    "...cgggggggc...", "..cgggggggggc..", "..cgggggggggc..", "..cgggggggggc..", "..cgggggggggc..", "..cgggggggggc..", "..cgggggggggc..",
    "..cgggggggggc..", "...cgggggggc...", "...ccccccccc...", "..ccccccccccc..", "..ccccccccccc..", "...ccccccccc...",
)

private fun lantern(b: Buf, t: Double) {
    val lit = up(t, 420.0, 350.0)
    if (lit > 0) b.ink(Ink.YELLOW) {
        for (i in 0 until 14) {
            val a = i * PI / 7 + PI / 14
            if (abs(cos(a)) < 0.45) continue
            val r = 9.5 + lit * (if ((i + tk(t, 260.0)) % 2 == 0) 2.4 else 1.2)
            b.soft(12 + 9.0 * cos(a), 13 + 8.0 * sin(a), 12 + r * cos(a), 13 + r * sin(a), 0.7 * lit)
        }
    }
    b.ink(Ink.SILVER) { b.shade(part(LANTERN, 'h', 5, 2), 0.5) }
    b.ink(Ink.BROWN) { b.shade(part(LANTERN, 'c', 5, 2), 0.6, part(LANTERN, 'g', 5, 2)) }
    val glass = part(LANTERN, 'g', 5, 2)
    b.ink(if (lit > 0) Ink.AMBER else Ink.ICE) { Grid.each { x, y -> if (glass[x, y]) b.put(x, y, 0.1 + 0.28 * lit * max(0.0, 1 - hypot(x - 12.0, y - 13.5) / 7)) } }
    if (t in 300.0..420.0) b.ink(Ink.WHITE) { b.plus(12, 15, 1.0) }
    if (lit > 0) {
        val f = 0.75 + 0.25 * lit + 0.08 * sin(t / 60)
        val lean = 0.8 * sin(t / 140)
        val flame = mask { x, y ->
            val h = (16.5 - y) / (7.0 * f)
            h in 0.0..1.0 && abs(x - 12 - lean * h) <= 2.3 * f * sin(PI * (0.25 + 0.75 * h).pow(1.2)) + 0.25
        }
        b.ink(Ink.YELLOW) { b.shade(flame, 0.95, over = true) }
        b.ink(Ink.WHITE) { for (y in 14..15) b.set(12, y, 1.0) }
    }
}

private val LANTERN_S = listOf(".hhh.", "h...h", "ccccc", "cg.gc", "c.f.c", "cgfgc", "ccccc")

private fun lanternS(b: Buf, t: Double) {
    val x = 10 + rnd(1.2 * sin(t / 350))
    b.pix(LANTERN_S, x, 1, 0.55, 'h' to Ink.SILVER, 'c' to Ink.BROWN, 'g' to Ink.AMBER, 'f' to Ink.YELLOW)
    b.ink(Ink.YELLOW) {
        val v = 0.8 + 0.2 * sin(t / 70)
        b.set(x + 2, 5, v); b.set(x + 2, 6, 1.0)
        for (s in intArrayOf(-1, 1)) { b.put(x + 2 + s * 4, 5, 0.6 * v); b.put(x + 2 + s * 5, 4, 0.35 * v); b.put(x + 2 + s * 5, 6, 0.35 * v) }
    }
}

// --- light: a switch on the wall clicks, and the whole room lights up ------------------------------------------------------------

private fun switch(b: Buf, t: Double) {
    val s = pop(t)
    val on = t >= 650
    if (on) {
        val r = 4 + (t - 650) / 22
        b.ink(Ink.YELLOW) { Grid.each { x, y -> val d = hypot(x - 12.0, y - 12.0); if (d < r) b.put(x, y, if (d > r - 2) 0.6 else 0.22) } }
    }
    val plate = mask { x, y -> abs(x - 12) <= rnd(6 * s) && abs(y - 12) <= rnd(8 * s) && !(abs(x - 12) == rnd(6 * s) && abs(y - 12) == rnd(8 * s)) }
    b.off(wide(plate))
    b.ink(Ink.WHITE) { b.shade(plate, if (on) 0.72 else 0.36, over = true) }
    if (t < 140) return
    for (y in 6..18) for (x in 9..15) b.set(x, y, 0.0) // the slot
    val press = t in 560.0..650.0
    val top = if (on) 7 else if (press) 10 else 12
    b.ink(if (on) Ink.YELLOW else Ink.SILVER) { b.shade(Mask().rect(10, top, 14, top + 5), if (on) 0.95 else 0.6, over = true) }
    b.ink(if (on) Ink.GREEN else Ink.RED) { b.set(12, if (on) 16 else 8, if (on) 0.9 else 0.5) } // the little lamp in it
}

private fun switchS(b: Buf, t: Double) {
    val on = (t % 1300) >= 450
    b.ink(Ink.SILVER) { for (y in 0..6) for (x in 10..14) if (x == 10 || x == 14 || y == 0 || y == 6) b.put(x, y, if (on) 0.7 else 0.4) }
    b.ink(if (on) Ink.YELLOW else Ink.SILVER) { for (y in 0..1) for (x in 11..13) b.put(x, (if (on) 1 else 4) + y, if (on) 1.0 else 0.6) }
    if (on) b.ink(Ink.YELLOW) {
        for (s in intArrayOf(-1, 1)) for (k in 4..6) { b.put(12 + s * k, 3, 0.7); b.put(12 + s * k, 3 + (k - 3), 0.5); if (k < 6) b.put(12 + s * k, 3 - (k - 3), 0.5) }
        for (x in 5..19) b.put(x, 18, 0.3)
    }
}

// --- light: two searchlights sweep the night and meet on a star ---------------------------------------------------------------------

private fun beam(b: Buf, x0: Double, y0: Double, a: Double, half: Double, v: Double) = Grid.each { x, y ->
    val d = hypot(x - x0, y - y0)
    val u = abs(atan2(y - y0, x - x0) - a)
    if (d > 1.5 && u < half) { val i = y * Grid.N + x; b.put(x, y, b.a[i] + v * (1 - 0.35 * u / half) * (1 - d / 40)) }
}

private fun starM(cx: Double, cy: Double, r: Double) = Mask().poly(*DoubleArray(20) { k ->
    val a = -PI / 2 + (k / 2) * PI / 5
    val q = if ((k / 2) % 2 == 0) r else r * 0.45
    if (k % 2 == 0) cx + q * cos(a) else cy + q * sin(a)
})

private fun beams(b: Buf, t: Double) {
    val find = ease(up(t, 350.0, 600.0))
    val sweep = 0.5 * cos(t / 190) * (1 - find)
    for (s in intArrayOf(-1, 1)) {
        val x0 = 12.0 + s * 7
        b.ink(if (s < 0) Ink.SKY else Ink.CREAM) { beam(b, x0, 20.5, atan2(8 - 20.5, 12 - x0) + s * (sweep - 0.25 * (1 - find)), 0.19, 0.36) }
    }
    if (find >= 1) {
        val q = pop(t - 950)
        val spot = Mask().circle(12.0, 8.0, 5.6)
        Grid.each { x, y -> if (spot[x, y]) b.set(x, y, 0.16) }
        b.ink(Ink.YELLOW) { b.shade(starM(12.0, 8.2, 5.4 * q), 0.95, over = true) }
    }
    for (s in intArrayOf(-1, 1)) {
        val x = 12 + s * 7
        val lamp = Mask().circle(x.toDouble(), 20.0, 2.0).rect(x - 1, 21, x + 1, 22)
        b.off(wide(lamp))
        b.ink(Ink.SILVER) { b.shade(lamp, 0.75, over = true) }
    }
}

private fun beamsS(b: Buf, t: Double) {
    val x = 5 * sin(t / 420)
    for (s in intArrayOf(-1, 1)) {
        val x0 = 12.0 + s * 6
        b.ink(if (s < 0) Ink.SKY else Ink.CREAM) { beam(b, x0, 23.5, atan2(3 - 23.5, 12 + s * x - x0), 0.1, 0.5) }
        b.ink(Ink.SILVER) { for (d in -1..1) b.put(x0.toInt() + d, 23, 0.8) }
    }
    b.clearWord()
    b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) b.disc(12 + s * x, 3.5, 1.5, 0.85) }
}

// --- angel: a dove flies with a green twig ------------------------------------------------------------------------------------------

private fun dove(b: Buf, t: Double) {
    val w = cos(t / 95) // 1: the wing up, -1: down
    val dy = rnd(-0.9 * w) + (if (t < 220) rnd(5 * (1 - t / 220)) else 0)
    fun far(k: Double) = Mask().poly(11.0, 13.0, 15.5, 13.0, 20.0 - k, 13 - 10.5 * w, 16.5 - k, 13 - 10.0 * w, 12.0 - k * 0.4, 13 - 5.0 * w).shift(0, dy)
    b.ink(Ink.SILVER) { b.shade(far(4.0), 0.4) }
    val body = Mask().ellipse(12.5, 14.0, 6.5, 3.3).circle(6.8, 11.5, 2.8).poly(17.0, 12.5, 23.0, 11.0, 22.0, 13.5, 23.5, 16.0, 17.0, 16.0).shift(0, dy)
    b.off(wide(body))
    b.ink(Ink.WHITE) { b.shade(body, 0.68, over = true) }
    val wing = far(0.0)
    val edge = wide(wing)
    for (i in body.m.indices) if (edge.m[i] && !wing.m[i]) b.a[i] *= 0.3f
    b.ink(Ink.ICE) { b.shade(wing, 0.85, over = true) }
    b.set(6, 11 + dy, 0.0)
    b.ink(Ink.ORANGE) { b.set(3, 12 + dy, 0.9); b.set(2, 12 + dy, 0.7) }
    // the twig with its leaves
    b.ink(Ink.GREEN) { for ((x, y) in listOf(3 to 13, 3 to 14, 4 to 15, 4 to 16, 5 to 17, 2 to 14, 1 to 14, 5 to 15, 6 to 15, 3 to 16, 2 to 17, 6 to 18)) b.set(x, y + dy, 0.8) }
}

private val DOVE_UP = listOf("....##...", "...###...", ".#.###..#", "#0######.", "o#######.", "g..###...", "gg.......")
private val DOVE_DOWN = listOf(".........", ".........", ".##.....#", "#0######.", "o#######.", "g..###...", "gg..##...")

private fun doveS(b: Buf, t: Double) {
    val x = 8 + rnd(2.4 * sin(t / 450))
    b.ink(Ink.WHITE) { b.pix(if (tk(t, 170.0) % 2 == 0) DOVE_UP else DOVE_DOWN, x, 1, 0.8, 'o' to Ink.ORANGE, 'g' to Ink.GREEN) }
}

// --- angel: a golden harp, its strings plucked one after another ------------------------------------------------------------------------

private fun harp(b: Buf, t: Double) {
    val frame = Mask().seg(5.5, 3.5, 5.5, 20.0, 2.2).seg(5.5, 4.0, 9.5, 7.0, 2.4).seg(9.5, 7.0, 14.0, 6.5, 2.4).seg(14.0, 6.5, 18.5, 3.5, 2.4)
        .seg(18.8, 4.0, 8.0, 20.5, 2.8).rect(4, 20, 10, 22).circle(5.5, 3.0, 1.6)
    val n = rnd(22 * ease(t / 220)) // it comes up from below
    val full = mask { x, y -> frame[x, y] && y >= 22 - n }
    b.ink(Ink.AMBER) { b.shade(full, 0.75) }
    if (t < 220) return
    val k = tk(t - 220, 210.0)
    val u = (t - 220) % 210
    for (i in 0..4) {
        val x = 8 + i * 2
        val y1 = rnd(20.5 - (x - 8.0) * 16.5 / 10.8) - 2
        val plucked = i == intArrayOf(0, 2, 4, 1, 3, 2, 4)[k % 7]
        for (y in 8..y1) if (!frame[x, y]) {
            val dx = if (plucked) 0.9 * sin(u / 12) * exp(-u / 120) * sin(PI * (y - 7.0) / (y1 - 6)) else 0.0
            b.ink(Ink.WHITE) { if (plucked) b.dot(x + dx, y.toDouble(), 1.0) else b.put(x, y, 0.35) }
        }
    }
    // the sound flies off to the right
    for (j in 0..2) {
        val q = ((t - 220) / 630 + j / 3.0) % 1.0
        if ((t - 220) / 630 + j / 3.0 < 1) continue
        b.ink(Ink.SKY) { b.plus(rnd(16 + 5 * q), rnd(16 - 7 * q + 2 * sin(q * 6 + j)), 0.95 * (1 - q)) }
    }
}

private val HARP_S = listOf("#....##", "##.##.#", "#.#..#.", "#...#..", "#..#...", "###....", "##.....")

private fun harpS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { b.pix(HARP_S, 7, 1, 0.7) }
    val k = tk(t, 240.0) % 3
    b.ink(Ink.WHITE) { for (i in 0..2) for (y in 3..5 - i) b.put(8 + i, y, if (i == k) 1.0 else 0.2) }
    val q = (t % 720) / 720
    b.ink(Ink.SKY) { b.dot(15 + 4 * q, 4 - 1.5 * sin(q * PI), 0.9 * (1 - q * 0.7)); val p = (q + 0.5) % 1.0; b.dot(15 + 4 * p, 6 - 1.5 * sin(p * PI), 0.8 * (1 - p * 0.7)) }
}

// --- angel: a stairway to a cloud; a light hops up it, each step lights under it --------------------------------------------------------

private fun stairs(b: Buf, t: Double) {
    val k = (t / 285).coerceAtMost(4.0)
    val here = floor(k).toInt()
    for (i in 0..3) { // four steps seen from the side: a bright tread, the dim block under it
        val x = 3 + i * 4
        val y = 19 - i * 3
        val lit = here >= i
        b.ink(if (lit) Ink.AMBER else Ink.SILVER) {
            for (xx in x..x + 3) { b.put(xx, y, if (lit) 1.0 else 0.5); for (yy in y + 1..y + 3) b.put(xx, yy, if (lit) 0.36 else 0.16) }
        }
    }
    val glow = up(t, 1140.0, 200.0)
    if (glow > 0) b.ink(Ink.YELLOW) { for ((i, xy) in listOf(9 to 5, 12 to 10, 11 to 2, 21 to 11, 6 to 9).withIndex()) b.plus(xy.first, xy.second, max(0.0, sin((t - 1140) / 110 - i * 0.9))) }
    val cloud = Mask().circle(14.8, 5.4, 2.1).circle(17.6, 4.2, 2.9).circle(20.4, 5.6, 2.0).rect(14, 6, 21, 7)
    b.off(wide(cloud))
    b.ink(if (glow > 0) Ink.CREAM else Ink.WHITE) { b.shade(cloud, 0.5 + 0.45 * glow, over = true) }
    if (k < 4) {
        val q = k - here
        b.ink(Ink.WHITE) { b.disc(4.5 + k * 4, 17.0 - here * 3 - 3 * q - 2.0 * sin(q * PI), 1.2, 1.0) }
    }
}

private fun stairsS(b: Buf, t: Double) {
    val k = (t / 170) % 7
    val here = floor(k).toInt()
    for (i in 0..5) b.ink(if (here == i) Ink.YELLOW else Ink.AMBER) { for (x in 0..2) b.put(5 + i * 2 + x, 23 - i, if (here == i) 1.0 else 0.4) }
    b.ink(Ink.WHITE) { if (here < 6) b.put(6 + here * 2, 21 - here - (if (k - here in 0.2..0.8) 1 else 0), 1.0) }
    b.ink(Ink.WHITE) { for ((x, y) in listOf(14 to 4, 15 to 3, 16 to 2, 17 to 2, 18 to 3, 19 to 4, 15 to 4, 16 to 3, 17 to 3, 16 to 4, 17 to 4, 18 to 4)) b.put(x, y, if (here == 6) 0.95 else 0.45) }
}

// --- star: the Great Bear drawn from star to star ------------------------------------------------------------------------------------------

private val DIPPER = listOf(2.0 to 8.0, 6.0 to 6.0, 10.0 to 8.0, 13.0 to 11.0, 14.0 to 17.0, 20.0 to 17.0, 21.0 to 11.0, 13.0 to 11.0)

private fun dipper(b: Buf, t: Double) {
    val run = (t - 200) / 130
    for (i in 0 until 7) {
        val q = clamp(run - i, 0.0, 1.0)
        val (x0, y0) = DIPPER[i]
        val (x1, y1) = DIPPER[i + 1]
        if (q > 0) b.ink(Ink.SKY) { b.soft(x0, y0, x0 + (x1 - x0) * q, y0 + (y1 - y0) * q, 0.42) }
    }
    val done = run >= 7
    for (i in 0 until 7) {
        val (x, y) = DIPPER[i]
        val lit = run >= i
        val v = if (!lit) 0.4 else if (done) 0.75 + 0.25 * sin(t / 90 - i) else 1.0
        b.ink(if (lit) Ink.YELLOW else Ink.CREAM) {
            b.set(x.toInt(), y.toInt(), v)
            for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) b.put(x.toInt() + dx, y.toInt() + dy, v * 0.7)
            if (done && (tk(t, 120.0) + i * 2) % 7 < 2) for ((dx, dy) in listOf(2 to 0, -2 to 0, 0 to 2, 0 to -2)) b.put(x.toInt() + dx, y.toInt() + dy, 0.5)
        }
    }
    b.ink(Ink.ICE) { for ((x, y) in listOf(16 to 3, 5 to 14, 9 to 20, 18 to 21, 20 to 5)) b.put(x, y, 0.2 + 0.2 * sin(t / 200 + x)) }
}

private val DIPPER_S = listOf(5 to 3, 8 to 2, 10 to 3, 12 to 4, 13 to 6, 18 to 6, 18 to 3, 12 to 4)

private fun dipperS(b: Buf, t: Double) {
    val run = (t / 170) % 10
    for (i in 0 until 7) {
        val (x0, y0) = DIPPER_S[i]
        val (x1, y1) = DIPPER_S[i + 1]
        val q = clamp(run - i, 0.0, 1.0)
        if (q > 0) b.ink(Ink.SKY) { b.soft(x0.toDouble(), y0.toDouble(), x0 + (x1 - x0) * q, y0 + (y1 - y0) * q, 0.35) }
        b.ink(Ink.YELLOW) { b.set(x0, y0, if (run >= i) 1.0 else 0.5) }
    }
}

// --- star: a telescope hunts over the sky and finds a star ---------------------------------------------------------------------------------

private fun telescope(b: Buf, t: Double) {
    val find = up(t, 250.0, 550.0)
    val a = -0.72 + 0.4 * sin(t / 170) * (1 - ease(find))
    val c = cos(a)
    val s = sin(a)
    fun px(d: Double) = 9.5 + d * c
    fun py(d: Double) = 14 + d * s
    b.ink(Ink.BROWN) { b.shade(Mask().seg(9.5, 14.0, 5.0, 22.0, 1.4).seg(9.5, 14.0, 14.5, 22.0, 1.4).seg(9.5, 14.0, 9.7, 22.0, 1.2), 0.5) }
    b.ink(Ink.SILVER) { b.shade(Mask().seg(px(-7.5), py(-7.5), px(-4.0), py(-4.0), 2.2), 0.6, over = true) }
    b.ink(Ink.AMBER) { b.shade(Mask().seg(px(-4.0), py(-4.0), px(3.5), py(3.5), 4.2), 0.65, over = true) }
    b.ink(Ink.SILVER) { b.shade(mask { x, y -> val u = (x - 9.5) * c + (y - 14) * s; val v = -(x - 9.5) * s + (y - 14) * c; u in 3.2..7.6 && abs(v) <= 3.1 }, 0.8, over = true) }
    val v = if (find >= 1) 1.0 else 0.35
    if (find >= 1) {
        val u = t - 800
        b.ink(Ink.YELLOW) { b.shade(starM(19.0, 5.0, 4.6 * pop(u)), 0.95, over = true) }
    } else b.ink(Ink.YELLOW) { b.put(19, 5, v); b.put(18, 5, 0.2); b.put(20, 5, 0.2); b.put(19, 4, 0.2); b.put(19, 6, 0.2) }
    b.ink(Ink.ICE) { for ((x, y) in listOf(5 to 5, 10 to 2, 21 to 13, 2 to 11)) b.put(x, y, 0.25 + 0.2 * sin(t / 160 + y)) }
}

private val TELESCOPE_S = listOf(".....##.", "...####.", ".####...", "##.#....", "..#.#...", ".#...#..")

private fun telescopeS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { b.pix(TELESCOPE_S, 5, 2, 0.65) }
    val k = (t % 1200) / 1200
    b.ink(Ink.YELLOW) { b.plus(17, 3, if (k < 0.65) 0.4 + 0.6 * sin(k / 0.65 * PI) else 0.35); b.plus(14, 1, 0.3 + 0.5 * max(0.0, sin(k * 2 * PI + 3))) }
}

// --- sky: a hot-air balloon goes up, its burner flaring --------------------------------------------------------------------------------------

private fun balloon(b: Buf, t: Double) {
    for (k in 0..2) { // clouds sink past it
        val y = (t / 60 + k * 11) % 34 - 4
        val x = if (k % 2 == 0) 3.0 else 21.0
        b.ink(Ink.SKY) { b.shade(Mask().ellipse(x, y, 3.2, 1.6), 0.3) }
    }
    val dy = rnd(8 * (1 - ease(t / 450)) - 0.8 * sin(t / 260))
    val skin = Mask().circle(12.0, 8.5, 7.4).poly(6.0, 12.0, 18.0, 12.0, 14.0, 18.0, 10.0, 18.0).shift(0, dy)
    val basket = Mask().rect(10, 21, 14, 23).shift(0, dy)
    b.off(wide(skin)); b.off(wide(basket))
    b.ink(Ink.RED) { b.shade(skin, 0.8) }
    // stripes narrowing to the sides and to the neck
    Grid.each { x, y ->
        if (!skin[x, y]) return@each
        val w = if (y - dy <= 12) sqrt(max(1.0, 7.8 * 7.8 - (y - dy - 8.5).pow(2))) else 6.6 - (y - dy - 12) * 0.7
        val u = abs(x - 12) / w
        if (u in 0.24..0.62) { b.set(x, y, b.a[y * 25 + x] * 0.42); b.c[y * 25 + x] = Ink.YELLOW }
    }
    b.ink(Ink.CREAM) { for (y in 18..20) { b.put(10, y + dy, 0.4); b.put(14, y + dy, 0.4) } }
    val burn = (t % 520) < 260
    b.ink(Ink.ORANGE) { b.put(12, 19 + dy, if (burn) 1.0 else 0.4); if (burn) { b.put(12, 18 + dy, 1.0); b.put(11, 19 + dy, 0.6); b.put(13, 19 + dy, 0.6) } }
    b.ink(Ink.BROWN) { b.shade(basket, 0.65, over = true) }
}

private val BALLOON_S = listOf(".rrr.", "ryryr", "ryryr", ".ryr.", "..#..", ".bbb.")

private fun balloonS(b: Buf, t: Double) {
    val x = 10 + rnd(5 * sin(t / 700))
    b.ink(Ink.ORANGE) { b.pix(BALLOON_S, x, 1 + (if (tk(t, 400.0) % 2 == 0) 0 else 1), 0.8, 'r' to Ink.RED, 'y' to Ink.YELLOW, 'b' to Ink.BROWN) }
    for (y in 2..4) for (k in intArrayOf(1, 3)) { val i = y * 25 + x + k; if (b.a[i] > 0) b.a[i] *= 0.5f }
    b.ink(Ink.SKY) { for (k in 0..1) { val cx = 22 - (t / 130 + k * 11) % 24; for (d in -2..2) b.dot(cx + d, (19 + k * 2).toDouble(), 0.4 - 0.08 * abs(d)) } }
}

// --- sky: the cage door swings open and the bird flies out ---------------------------------------------------------------------------------------

private val BIRD_UP = listOf("..#...", "..##..", "#.###o", ".####.", "..##..")
private val BIRD_DOWN = listOf("......", "#..##.", ".####o", "..##..", "..##..")

private fun cage(b: Buf, t: Double) {
    val open = t >= 380
    val go = ease(up(t, 560.0, 620.0))
    b.pen = Ink.AMBER
    for (x in 3..17) { // the dome
        val u = (x - 10) / 7.0
        val y = 12 - 6 * sqrt(max(0.0, 1 - u * u))
        b.dot(x.toDouble(), y, 0.75)
        if ((x - 10) % 3 == 0 || abs(x - 10) == 7) for (yy in rnd(y)..20) if (!(open && x in 11..15 && yy in 12..19)) b.put(x, yy, 0.5)
    }
    for (x in 3..17) b.put(x, 12, 0.45)
    if (open) for (x in 11..15) b.set(x, 12, 0.6)
    b.ring(10.0, 4.0, 1.4, 1.0, 0.7)
    b.shade(Mask().rect(3, 20, 17, 22), 0.65)
    if (open) { // the door, swung out to the right
        val w = if (t < 450) 2 else 4
        for (y in 13..19) { b.put(16 + w, y, 0.65); if (w > 2) b.put(18, y, 0.4) }
        for (x in 17..16 + w) { b.put(x, 13, 0.65); b.put(x, 19, 0.65) }
    }
    val x = 6 + 11 * go
    val y = 14 - 11.5 * go
    val flap = if (go > 0 || t < 250) tk(t, 85.0) % 2 == 0 else false
    val rows = if (flap) BIRD_UP else BIRD_DOWN
    val at = part(rows, '#', rnd(x), rnd(y))
    b.off(wide(at))
    b.ink(Ink.YELLOW) { b.shade(at, 0.95, over = true) }
    b.ink(Ink.ORANGE) { b.set(rnd(x) + 5, rnd(y) + 2, 0.9) }
}

private val CAGE_S = listOf("...#...", ".#####.", "#.#.#.#", "#.#....", "#.#....", "#######")

private fun cageS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { b.pix(CAGE_S, 9, 17, 0.5) }
    val a = t / 420
    b.ink(Ink.YELLOW) { b.pix(if (tk(t, 130.0) % 2 == 0) BIRD_UP else BIRD_DOWN, 9 + rnd(4 * sin(a)), 1 + rnd(cos(a * 2)), 0.9, 'o' to Ink.ORANGE) }
}

// --- snow: a snowman rolls together, its hat lands, it waves --------------------------------------------------------------------------------------

private fun snowman(b: Buf, t: Double) {
    b.ink(Ink.ICE) { for (k in 0 until 9) b.put(flr(hash(k * 3) * 24), flr((hash(k * 7) * 25 + t / 75) % 25), 0.35) }
    val low = Mask().circle(12.0, 17.0, 5.6 * pop(t))
    b.off(wide(low))
    b.ink(Ink.WHITE) { b.shade(low, 0.65, over = true) }
    if (t < 160) return
    val head = Mask().circle(12.0, 8.6, 4.0 * pop(t - 160))
    b.off(wide(head))
    b.ink(Ink.WHITE) { b.shade(head, 0.78, over = true) }
    if (t < 340) return
    val wave = rnd(2 * sin((t - 340) / 110))
    b.ink(Ink.BROWN) { // twigs for arms, one waving
        b.soft(6.5, 15.0, 2.0, 18.0, 0.8); b.put(2, 16, 0.6)
        b.soft(17.5, 15.0, 21.5, 10.0 + wave * 0.5, 0.9); b.dot(22.5, 9.0 + wave, 0.8); b.dot(20.5, 9.0 + wave, 0.8)
    }
    b.set(10, 8, 0.0); b.set(14, 8, 0.0)
    for (x in 11..13) b.set(x, 11, 0.0)
    for (y in intArrayOf(16, 19)) b.set(12, y, 0.0)
    b.ink(Ink.ORANGE) { for (x in 12..15) b.set(x, 9, 1.0) }
    b.ink(Ink.RED) { for (x in 8..16) b.set(x, 13, 0.75); b.set(15, 14, 0.7); b.set(15, 15, 0.6) }
    val hy = rnd(-7 + 7 * up(t, 560.0, 220.0).pow(2)) + (if (t in 780.0..840.0) 1 else 0)
    val hat = Mask().rect(9, 0, 15, 3).rect(7, 4, 17, 5).shift(0, hy)
    b.off(wide(hat))
    b.ink(Ink.VIOLET) { b.shade(hat, 0.65, over = true) }
    b.ink(Ink.RED) { for (x in 9..15) b.set(x, 3 + hy, 0.35) }
}

private val SNOWMAN_S = listOf("..hhh..", "..hhh..", ".hhhhh.", "..#oo..", "..###..", ".#####.", ".#####.", "..###..")

private fun snowmanS(b: Buf, t: Double) {
    b.ink(Ink.WHITE) { b.pix(SNOWMAN_S, 9, 17, 0.8, 'h' to Ink.VIOLET, 'o' to Ink.ORANGE) }
    val w = if (tk(t, 220.0) % 2 == 0) 0 else 1
    b.ink(Ink.BROWN) { b.put(8, 21, 0.7); b.put(7, 20 + w, 0.7); b.put(16, 21, 0.7); b.put(17, 21 - w, 0.7); b.put(18, 20 - w, 0.7) }
    b.ink(Ink.ICE) { for (k in 0..4) { val q = (t / 1100 + hash(k)) % 1.0; b.dot(5.0 + k * 3.5 + sin(q * 5 + k), q * 8, 0.6) } }
    b.clearWord()
}

// --- globe: the school globe on its stand, given a spin -------------------------------------------------------------------------------------------

private fun deskGlobe(b: Buf, t: Double) {
    val r = 6.9 * pop(t)
    val ball = Mask().circle(12.0, 10.0, r)
    val rot = 4 * PI * (1 - exp(-max(0.0, t - 200) / 380))
    b.ink(Ink.BLUE) { b.shade(ball, 0.45) }
    Grid.each { x, y -> if (ball[x, y] && land(x - 12.0, y - 10.0, r + 0.3, rot, 0.4)) { b.set(x, y, min(1.0, b.a[y * 25 + x] * 2.1)); b.c[y * 25 + x] = Ink.GREEN } }
    if (t < 140) return
    b.ink(Ink.AMBER) {
        // the arm runs round it from pole to pole, along the tilted axis
        for (i in 0..24) { val a = -PI / 2 + 0.4 + PI * i / 24; b.put(rnd(12 + 8.9 * cos(a)), rnd(10 + 8.9 * sin(a)), 0.75) }
        b.put(rnd(12 + 7.8 * cos(-PI / 2 + 0.4)), rnd(10 + 7.8 * sin(-PI / 2 + 0.4)), 0.9)
        b.put(rnd(12 + 7.8 * cos(PI / 2 + 0.4)), rnd(10 + 7.8 * sin(PI / 2 + 0.4)), 0.9)
        b.shade(Mask().rect(11, 19, 13, 21).rect(8, 22, 16, 22).rect(9, 21, 15, 21), 0.7)
    }
}

private fun deskGlobeS(b: Buf, t: Double) {
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - 3.0)
        if (d < 2.6) { val l = land(x - 12.0, y - 3.0, 2.9, t / 260, 0.3); b.ink(if (l) Ink.GREEN else Ink.BLUE) { b.put(x, y, if (l) 0.95 else 0.35) } }
    }
    b.ink(Ink.AMBER) { for ((x, y) in listOf(14 to 0, 15 to 1, 16 to 2, 16 to 3, 16 to 4, 15 to 5, 14 to 6, 13 to 6, 12 to 6, 10 to 7, 11 to 7, 12 to 7, 13 to 7, 14 to 7)) b.put(x, y, 0.65) }
}

// --- globe: a turtle plods along with the world on its back -----------------------------------------------------------------------------------------

private fun turtle(b: Buf, t: Double) {
    b.ink(Ink.ICE) { for (k in 0 until 7) { val x = (hash(k * 5) * 25 - t / 90 + 50) % 25; b.put(flr(x), intArrayOf(3, 6, 1, 21, 5, 22, 9)[k], 0.4) } }
    val step = tk(t, 190.0) % 2
    val dy = step
    b.ink(Ink.LIME) {
        for ((i, x) in intArrayOf(3, 7, 12, 16).withIndex()) { val f = if ((i + step) % 2 == 0) 1 else 0; b.shade(Mask().rect(x + f, 17, x + 2 + f, 20 - f), 0.6) }
        b.shade(Mask().cells(1, 17 + dy, 2, 16 + dy, 2, 17 + dy).rect(2, 15 + dy, 18, 17 + dy), 0.65, over = true)
    }
    val dome = mask { x, y -> hypot(x - 10.0, y - dy - 14.0) <= 8.0 * pop(t) && y - dy <= 14 }
    b.off(wide(dome))
    b.ink(Ink.BLUE) { b.shade(dome, 0.42, over = true) }
    Grid.each { x, y -> if (dome[x, y] && land(x - 10.0, y - dy - 13.0, 8.6, t / 2600, 0.2)) { b.set(x, y, min(1.0, b.a[y * 25 + x] * 2.1)); b.c[y * 25 + x] = Ink.GREEN } }
    val head = Mask().circle(20.6, 12.0 + dy, 2.7).rect(18, 14 + dy, 20, 16 + dy)
    b.off(wide(head))
    b.ink(Ink.LIME) { b.shade(head, 0.85, over = true) }
    b.set(21, 11 + dy, 0.0); b.set(22, 13 + dy, 0.0); b.set(21, 13 + dy, 0.2)
}

private val TURTLE_S = listOf("..bbbb...", ".bgbbgb..", "bbggbgb##", "#######0#", ".#...#...")
private val TURTLE_S2 = listOf("..bbbb...", ".bgbbgb..", "bbggbgb##", "#######0#", "..#.#....")

private fun turtleS(b: Buf, t: Double) {
    val x = -8 + flr((t / 200 + 14) % 33)
    b.ink(Ink.LIME) { b.pix(if (tk(t, 220.0) % 2 == 0) TURTLE_S else TURTLE_S2, x, 18, 0.7, 'b' to Ink.BLUE, 'g' to Ink.GREEN) }
    for (y in 18..20) for (xx in 0 until 25) { val i = y * 25 + xx; if (b.c[i] == Ink.BLUE) b.a[i] *= 0.6f }
}

// --- sea: an anchor drops on its chain and bites the bottom -------------------------------------------------------------------------------------------

private fun anchor(b: Buf, t: Double) {
    b.ink(Ink.BLUE) { for (x in 0 until 25) b.dot(x.toDouble(), 1.5 + 0.8 * sin(x * 0.6 + t / 160), 0.5); for (y in 4..21) for (x in 0 until 25) if ((x + y * 3) % 11 == tk(t, 300.0) % 11) b.put(x, y, 0.1) }
    val fall = up(t, 0.0, 520.0).pow(1.6)
    val dy = rnd(-15 * (1 - fall)) - (if (t in 560.0..640.0) 1 else 0)
    val arms = mask { x, y -> val d = hypot(x - 12.0, y - 12.0); y >= 13 && d in 6.0..8.6 }
    val body = Mask().add(arms).rect(11, 8, 13, 20).rect(7, 9, 17, 10).poly(2.5, 15.0, 5.0, 10.5, 8.0, 15.0).poly(16.0, 15.0, 19.0, 10.5, 21.5, 15.0).shift(0, dy)
    val ring = mask { x, y -> hypot(x - 12.0, y - 5.5 - dy) in 1.2..2.7 }
    b.ink(Ink.SILVER) { b.shade(body, 0.75, over = true); b.shade(ring, 0.7, over = true) }
    b.ink(Ink.AMBER) { for (y in 0..2 + dy) b.put(12, y, if (y % 2 == 0) 0.8 else 0.4) } // the chain
    b.ink(Ink.BROWN) { for (x in 3..21) b.put(x, 22, 0.45); for (x in 6..18) b.put(x, 23, 0.35) }
    if (t < 540) return
    b.ink(Ink.BROWN) { val q = up(t, 540.0, 450.0); for (s in intArrayOf(-1, 1)) for (k in 0..2) b.dot(12 + s * (4 + k + 5 * q), 21 - (2.5 + k) * sin(q * PI), 0.8 * (1 - q)) }
    b.ink(Ink.CYAN) { for (k in 0..3) { val q = (t - 540) / 900 - k * 0.15; if (q in 0.0..1.0) b.dot(intArrayOf(4, 20, 7, 18)[k] + sin(q * 9 + k), 18 - 15 * q, 0.9) } }
}

private val ANCHOR_S = listOf("..###..", "...#...", ".#####.", "#..#..#", "##.#.##", ".#####.")

private fun anchorS(b: Buf, t: Double) {
    val y = 17 + rnd(0.5 + 0.5 * sin(t / 330))
    b.ink(Ink.SILVER) { b.pix(ANCHOR_S, 9, y, 0.8) }
    b.ink(Ink.BLUE) { for (x in 3..21) b.dot(x.toDouble(), 4 + 1.2 * sin(x * 0.7 + t / 180), 0.75) }
    b.ink(Ink.CYAN) { for (k in 0..1) { val q = (t / 900 + k * 0.5) % 1.0; b.dot(if (k == 0) 6.0 else 18.0, 22 - 5 * q, 0.8 * (1 - q)) } }
}

// --- sea: a shell opens, a pearl shines in it ---------------------------------------------------------------------------------------------------------

private fun shell(b: Buf, t: Double) {
    val open = ease(up(t, 350.0, 450.0))
    val s = pop(t)
    val hinge = 16.0
    val h = (4.5 + 8.0 * open) * s
    fun ribs(m: Mask, cy: Double, k: Double) { for (i in m.m.indices) if (m.m[i]) { val x = i % 25 - 12.0; val y = (i / 25 - cy) / k; if (hypot(x, y) > 2.5 && abs(sin(atan2(x, -y) * 4.5)) < 0.36) b.a[i] *= 0.45f } }
    val lid = mask { x, y -> y <= hinge && ((x - 12) / (9.6 * s)).pow(2) + ((y - hinge) / h).pow(2) <= 1 }
    b.ink(Ink.PINK) { b.shade(lid, 0.7) }
    ribs(lid, hinge + 1, h / 9.6)
    if (open > 0.15) { // the dark inside, the pearl in it
        val inside = mask { x, y -> ((x - 12) / 8.2).pow(2) + ((y - hinge) / (5.2 * open)).pow(2) <= 1 }
        b.off(inside)
        val pearl = Mask().circle(12.0, 13.0, 2.5)
        b.ink(Ink.WHITE) { b.shade(pearl, 0.7 + 0.3 * open, over = true) }
        if (open >= 1) b.ink(Ink.ICE) { val v = max(0.0, sin((t - 800) / 140)); b.set(11, 13, 1.0); for (k in 4..6) for (d in intArrayOf(-1, 1)) b.put(12 + d * k, 14 - k / 2, v * (1 - (k - 4) * 0.25)); for (k in 0..1) b.put(12, 9 - k, v) }
    }
    val bowl = mask { x, y -> y >= hinge + (if (open > 0.15) 0 else 1) && ((x - 12) / (9.6 * s)).pow(2) + ((y - hinge) / (5.2 * s)).pow(2) <= 1 }
    b.ink(Ink.ROSE) { b.shade(bowl, 0.75, over = true) }
    ribs(bowl, hinge - 1, -0.55)
}

private fun shellS(b: Buf, t: Double) {
    val open = (t % 1500) > 450
    b.ink(Ink.PINK) {
        if (open) for ((x, y) in listOf(8 to 19, 8 to 18, 9 to 17, 10 to 17, 11 to 17, 12 to 17, 13 to 17, 14 to 17, 15 to 17, 16 to 18, 16 to 19)) b.put(x, y, 0.65)
        else for (y in 18..20) for (x in 8 + (if (y == 18) 2 else 0)..16 - (if (y == 18) 2 else 0)) b.put(x, y, if (x % 2 == 0) 0.7 else 0.35)
    }
    b.ink(Ink.ROSE) { for (y in 21..23) for (x in 8 + (y - 21)..16 - (y - 21)) b.put(x, y, if (x % 2 == 0) 0.75 else 0.4) }
    if (open) b.ink(Ink.WHITE) { b.disc(12.0, 19.5, 1.0, 1.0) }
    b.ink(Ink.CYAN) { for (k in 0..2) { val q = (t / 1000 + k / 3.0) % 1.0; b.dot(7.0 + k * 5 + sin(q * 6), 7 - 6 * q, 0.7) } }
}

// --- flower: a cactus in a pot grows its arms; a flower pops out on its head -----------------------------------------------------------------------------

private fun cactus(b: Buf, t: Double) {
    val s = pop(t)
    val top = rnd(18 - 12 * s)
    val arm = up(t, 250.0, 250.0)
    val body = mask { x, y -> x in 9..15 && y in top..18 && !((x == 9 || x == 15) && y == top) }
    if (arm > 0) body.rect(6, 13, 8, 14).rect(5, rnd(14 - 5 * arm), 6, 13)
    if (arm > 0.5) body.rect(16, 11, 18, 12).rect(18, rnd(12 - 5 * arm), 19, 11)
    val face = Mask()
    if (t >= 220) face.cells(10, 10, 14, 10, 11, 12, 12, 13, 13, 12)
    body.cut(face)
    b.ink(Ink.GREEN) { b.shade(body, 0.65, face) }
    b.ink(Ink.LIME) { if (t > 200) for ((x, y) in listOf(9 to 15, 12 to 16, 15 to 14)) b.set(x, y, 1.0) } // the spines
    val bloom = t >= 800
    if (bloom) {
        val q = pop(t - 800)
        val turn = if (tk(t, 220.0) % 2 == 0) 0.0 else 0.6
        val flower = mask { x, y -> val d = hypot(x - 12.0, y - 4.0); d <= q * (3.0 + 0.9 * cos(5 * (atan2(y - 4.0, x - 12.0) + turn))) }
        b.off(wide(flower))
        b.ink(Ink.MAGENTA) { b.shade(flower, 0.9, over = true) }
        b.ink(Ink.YELLOW) { b.set(12, 4, 1.0) }
    } else if (t > 550) b.ink(Ink.MAGENTA) { b.set(12, 5, 0.9); b.set(12, 4, 0.7) }
    val pot = Mask().rect(6, 17, 18, 18).poly(7.0, 19.0, 17.0, 19.0, 15.5, 23.0, 8.5, 23.0)
    b.off(wide(pot))
    b.ink(Ink.ORANGE) { b.shade(pot, 0.6, over = true) }
}

private val CACTUS_S = listOf("...#...", "#.###.#", "#.###.#", "#######", "..###..", ".ppppp.", "..ppp..")

private fun cactusS(b: Buf, t: Double) {
    b.ink(Ink.GREEN) { b.pix(CACTUS_S, 9, 18, 0.6, 'p' to Ink.ORANGE) }
    val u = t % 1400
    if (u > 350) b.ink(Ink.MAGENTA) { b.set(12, 18, 1.0); if (u > 480) { b.put(11, 17, 0.9); b.put(13, 17, 0.9); b.put(11, 18, 0.7); b.put(13, 18, 0.7); b.put(12, 17, 0.4) } }
    b.ink(Ink.YELLOW) { b.disc(12.0, 3.0, 1.8, 0.8); for (k in 0 until 6) { val a = k * PI / 3 + t / 900; b.dot(12 + 3.7 * cos(a), 3 + 3.3 * sin(a), 0.5) } }
}

// --- flower: a rose comes up on its thorny stem, opens and drops a petal -----------------------------------------------------------------------------------

private val ROSE = listOf("...rrrrr...", "..r00000r..", ".rr0rrr0rr.", "rr0rr0rr0rr", "rr0r0rr00rr", "rrr0000r0rr", "rrrrrrr0rrr", ".0rrrr00rr.", ".rr0000rrr.", "..rrrrrrr..")
private val ROSEBUD = listOf("..rrr..", ".rr0rr.", ".r0rrr.", "rr0rr0r", "rrr00rr", ".rrrrr.", "..rrr..")

private fun rose(b: Buf, t: Double) {
    val dy = rnd(14 * (1 - ease(t / 350)))
    val sway = if (t > 900) rnd(0.6 * sin((t - 900) / 200)) else 0
    b.ink(Ink.GREEN) {
        for (y in 13..24) { b.put(12, y + dy, 0.75); if (y % 4 == 2) b.put(13, y + dy, 0.5); if (y % 4 == 0) b.put(11, y + dy, 0.5) }
        val k = up(t, 300.0, 250.0)
        if (k > 0) { b.shade(Mask().ellipse(12 - 4.0 * k, 19.0 + dy, 2.9 * k, 1.5), 0.7); b.shade(Mask().ellipse(12 + 4.0 * k, 16.5 + dy, 2.9 * k, 1.5), 0.7) }
        for (x in 10..14) b.put(x, 12 + dy, 0.7)
    }
    val open = t >= 550
    val rows = if (open) ROSE else ROSEBUD
    val x0 = (if (open) 7 else 9) + sway
    val y0 = (if (open) 2 else 5) + dy
    val body = part(rows, 'r', x0, y0)
    val dark = part(rows, '0', x0, y0)
    b.ink(Ink.RED) { b.shade(body, if (t in 550.0..650.0) 0.95 else 0.75, dark, over = true) }
    b.off(dark)
    if (t > 950) { // a petal drifts down
        val q = (t - 950) / 750
        b.ink(Ink.ROSE) { val x = rnd(18.5 + 2 * sin(q * 7)); val y = rnd(10 + 12 * q); b.set(x, y, 0.95); b.set(x + 1, y, 0.8); b.set(x, y + 1, 0.6) }
    }
}

private val ROSE_S = listOf(".###.", "#0#0#", "##0##", "#0###", ".###.", "..g..", ".gg..")

private fun roseS(b: Buf, t: Double) {
    b.ink(Ink.RED) { b.pix(ROSE_S, 10, 0, 0.75, 'g' to Ink.GREEN) }
    for (k in 0..2) {
        val q = (t / 1500 + k / 3.0) % 1.0
        b.ink(Ink.ROSE) { val x = 6 + k * 6 + 1.5 * sin(q * 7 + k); b.dot(x, 17 + 7 * q, 0.9 * (1 - q * 0.5)); b.dot(x + 1, 17 + 7 * q, 0.6 * (1 - q * 0.5)) }
    }
}

// --- colours: a painter's palette; the brush dips into one colour after another ------------------------------------------------------------------------------

private val BLOBS = listOf(Triple(6, 10, Ink.RED), Triple(11, 8, Ink.YELLOW), Triple(16, 9, Ink.GREEN), Triple(5, 15, Ink.VIOLET), Triple(10, 18, Ink.CYAN))
private val DIPS = intArrayOf(3, 0, 1, 2, 4)

private fun palette(b: Buf, t: Double) {
    val s = pop(t)
    val board = mask { x, y -> ((x - 12) / (10.4 * s)).pow(2) + ((y - 13) / (7.6 * s)).pow(2) <= 1 && hypot(x - 17.0, y - 16.0) > 1.9 && hypot(x - 23.0, y - 19.5) > 4.2 }
    b.ink(Ink.BROWN) { b.shade(board, 0.38) }
    if (t < 140) return
    val k = (t - 200) / 270
    for ((n, i) in DIPS.withIndex()) {
        val (x, y, c) = BLOBS[i]
        val lit = k >= n
        val blob = Mask().circle(x.toDouble(), y.toDouble(), if (lit) 1.9 else 1.5)
        b.ink(c) { Grid.each { xx, yy -> if (blob[xx, yy]) b.set(xx, yy, if (lit) 1.0 else 0.62) } }
    }
    // the brush, between two dips it hops
    val n = clamp(k, 0.0, 4.0)
    val i = flr(n).coerceAtMost(3)
    val q = ease((n - i - 0.35) / 0.65)
    val (ax, ay, ac) = BLOBS[DIPS[i]]
    val (bx, by, bc) = BLOBS[DIPS[i + 1]]
    val x = ax + (bx - ax) * q
    val y = ay + (by - ay) * q - 2.5 * sin(q * PI)
    val stick = Mask().seg(x + 1.6, y - 1.8, x + 8.0, y - 9.0, 1.7)
    val hair = Mask().seg(x, y, x + 1.6, y - 1.8, 1.9)
    val edge = wide(Mask().add(stick).add(hair))
    for (j in edge.m.indices) if (edge.m[j]) b.a[j] *= 0.25f
    b.ink(Ink.SILVER) { b.shade(stick, 0.8, over = true) }
    b.ink(if (q > 0.6) bc else ac) { b.shade(hair, 1.0, over = true) }
}

private fun paletteS(b: Buf, t: Double) {
    val x = 4 + 16 * ease((t % 1700) / 1250)
    for (k in 4..rnd(x)) b.ink(Ink.RAINBOW[((k - 4) * 7 / 17).coerceIn(0, 6)]) { b.put(k, 20, 0.8); b.put(k, 21, 0.95); if (k in 6..18) b.put(k, 22, 0.6) }
    b.ink(Ink.WHITE) { b.dot(x + 0.5, 20.0, 0.9) }
    b.ink(Ink.SILVER) { for (d in 1..3) b.dot(x + d, 20.0 - d, 0.7) }
    for ((k, c) in intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN, Ink.CYAN).withIndex()) b.ink(c) { b.disc(6.5 + k * 3.7, if (k in 1..2) 2.5 else 4.5, 0.8, if (tk(t, 300.0) % 4 == k) 1.0 else 0.55) }
}

// --- autumn: a hedgehog trots along, an apple lands on its spines ----------------------------------------------------------------------------------------------------

private fun hedgehog(b: Buf, t: Double) {
    val step = tk(t, 130.0) % 2
    val dy = if (t < 700) step else 0
    val walk = t < 700 || t > 1250
    val back = mask { x, y ->
        val dx = (x - 13.5) / 9.0
        val yy = (y - dy - 17.5) / 9.0
        val a = atan2(yy, dx)
        yy <= 0.05 && hypot(dx, yy) <= 1.0 - 0.2 * abs(((a * 9 / PI) % 1 + 1) % 1 - 0.5) * 2
    }
    b.ink(Ink.BROWN) { b.shade(back, 0.5) }
    // spines: light strokes over the dark back
    for (i in back.m.indices) if (back.m[i]) { val x = i % 25; val y = i / 25 - dy; if ((x + y * 2) % 4 == 0) { b.a[i] = min(1f, b.a[i] * 1.7f); b.c[i] = Ink.CREAM } else if ((x + y * 2) % 4 == 2) b.a[i] *= 0.6f }
    val face = Mask().poly(7.5, 12.0, 8.5, 18.5, 4.0, 18.5, 1.0, 17.0, 4.5, 13.0).shift(0, dy)
    b.off(wide(face))
    b.ink(Ink.SKIN) { b.shade(face, 0.8, over = true); b.set(8, 12 + dy, 0.8) }
    b.set(5, 14 + dy, 0.0); b.set(5, 15 + dy, 0.0)
    b.set(1, 17 + dy, 0.0); b.set(2, 17 + dy, 0.0)
    b.ink(Ink.SKIN) { for ((i, x) in intArrayOf(7, 11, 15, 19).withIndex()) for (k in 0..1) b.put(x + k - (if (walk && (i + step) % 2 == 0) 1 else 0), 19, 0.8) }
    b.ink(Ink.GREEN) { for (x in 1..23) if (((x - (if (walk) tk(t, 90.0) else 8) + 400) % 5) != 0) b.put(x, 20, 0.35); for (x in 4..20) b.put(x, 21, 0.2) }
    // an apple drops, and is stuck on its back
    val ay = rnd(-4 + 10 * up(t, 250.0, 420.0).pow(2)) + (if (t in 680.0..760.0) 1 else 0)
    val apple = Mask().circle(14.0, ay.toDouble(), 2.9).cut(14, ay - 3)
    b.off(wide(apple))
    b.ink(Ink.RED) { b.shade(apple, 0.8, over = true) }
    b.ink(Ink.WHITE) { b.set(13, ay - 1, 1.0) }
    b.ink(Ink.GREEN) { b.set(14, ay - 3, 0.6); b.set(14, ay - 4, 0.6); b.set(15, ay - 4, 0.95); b.set(16, ay - 5, 0.95); b.set(16, ay - 4, 0.8) }
}

private val HOG_S = listOf("......o....", "...#.ooo.#.", "..#.##o##..", ".s####.###.", "ss0#######.", "0sss#####..")

private fun hedgehogS(b: Buf, t: Double) {
    val x = 18 - flr((t / 190 + 11) % 32)
    b.ink(Ink.BROWN) { b.pix(HOG_S, x, 17, 0.7, 's' to Ink.SKIN, 'o' to Ink.ORANGE) }
    b.ink(Ink.SKIN) { val k = tk(t, 130.0) % 2; b.put(x + 3 + k, 23, 0.8); b.put(x + 7 - k, 23, 0.8) }
    b.ink(Ink.ORANGE) { for (k in 0..1) { val q = (t / 1300 + k * 0.5) % 1.0; val cx = 8 + k * 8 + 2 * sin(q * 7); b.dot(cx, q * 8, 0.9); b.dot(cx + 1, q * 8, 0.6) } }
    b.clearWord()
}

// --- tree: a glass ball swings on the fir, a gleam slides over it ---------------------------------------------------------------------------------------------------

private fun bauble(b: Buf, t: Double) {
    val a = 0.3 * cos(t / 210) * exp(-t / 1500)
    val cx = 12 + 18 * sin(a)
    val cy = 14.5 - 18 * (1 - cos(a))
    b.ink(Ink.GREEN) {
        for (k in 0..9) for (s in intArrayOf(-1, 1)) { b.soft(12 + s * k * 1.1, 1.0 + k * 0.12, 12 + s * (k * 1.1 + 1.5), 4.2 - k * 0.12, 0.65, 0.3) }
        for (x in 2..22) b.put(x, 1, 0.5)
    }
    val ball = Mask().circle(cx, cy, 7.6)
    b.off(wide(ball))
    b.ink(Ink.AMBER) { b.soft(12 + 4 * sin(a), 1.5, cx - 7.6 * sin(a), cy - 8.5, 0.7); val cap = Mask().rect(rnd(cx) - 1, rnd(cy) - 9, rnd(cx) + 1, rnd(cy) - 8); b.off(cap); b.shade(cap, 0.85, over = true) }
    b.ink(Ink.RED) { b.shade(ball, 0.65, over = true) }
    // the band across it: a zigzag between two lines
    Grid.each { x, y ->
        if (!ball[x, y]) return@each
        val u = rnd((x - cx) * cos(a) + (y - cy) * sin(a))
        val v = rnd(-(x - cx) * sin(a) + (y - cy) * cos(a))
        if (abs(v) == 3) b.ink(Ink.YELLOW) { b.set(x, y, 0.95) }
        else if (abs(v) < 3) { val z = abs(Math.floorMod(u, 4) - 2) - 1; if (v == z || v == z + 1) b.ink(Ink.YELLOW) { b.set(x, y, 0.95) } else b.set(x, y, 0.12) }
    }
    b.ink(Ink.WHITE) { b.set(rnd(cx) - 3, rnd(cy) - 5, 1.0); b.set(rnd(cx) - 4, rnd(cy) - 4, 0.9) }
    val g = max(0.0, sin((t - 700) / 170))
    if (t > 700) b.ink(Ink.WHITE) { val gx = rnd(cx) + 4; val gy = rnd(cy) - 5; for (k in 0..2) for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) if (g > k * 0.35) b.set(gx + dx * k, gy + dy * k, g * (1 - k * 0.25)) }
}

private fun baubleS(b: Buf, t: Double) {
    b.ink(Ink.GREEN) { for (x in 6..18) b.put(x, if (x in 9..15) 0 else 1, 0.5); for (x in 4..20 step 2) b.put(x, 2, 0.35) }
    for ((k, c) in intArrayOf(Ink.RED, Ink.YELLOW, Ink.BLUE).withIndex()) {
        val x = 7 + k * 5 + 0.9 * sin(t / 260 + k * 1.3)
        val y = if (k == 1) 5.5 else 4.5
        b.ink(Ink.AMBER) { b.put(7 + k * 5, y.toInt() - 2, 0.5) }
        b.ink(c) { b.disc(x, y, 1.2, 0.85) }
        if (tk(t, 260.0) % 3 == k) b.ink(Ink.WHITE) { b.set(rnd(x), rnd(y) - 1, 1.0) }
    }
}

// --- cat: a box on the floor: ears, then eyes, then the whole cat -----------------------------------------------------------------------------------------------------------

private fun catBox(b: Buf, t: Double) {
    val cy = when {
        t < 200 -> 22.0
        t < 900 -> 22 - (if (t < 480) 4.0 * ease((t - 200) / 120) else 4 + 3.5 * ease((t - 480) / 120))
        else -> 14.5 - 4.5 * ease((t - 900) / 180) - (if (t in 1080.0..1160.0) 1 else 0)
    }
    val out = t >= 1080
    val c = rnd(cy)
    val head = mask { x, y -> ((x - 12) / 6.4).pow(2) + ((y - c) / 5.2).pow(2) <= 1 }
        .poly(6.0, c - 2.0, 5.5, c - 8.0, 10.5, c - 4.0).poly(18.0, c - 2.0, 18.5, c - 8.0, 13.5, c - 4.0)
    val holes = Mask()
    val look = if (out) 0 else if (t in 620.0..760.0) -1 else if (t in 760.0..900.0) 1 else 0
    for (x in intArrayOf(8, 15)) holes.rect(x + look, c - 2, x + 1 + look, c - 1)
    if (out) holes.cells(12, c + 1, 11, c + 2, 13, c + 2)
    head.cut(holes).cut(Mask().rect(0, 16, 24, 24))
    b.ink(Ink.ORANGE) { b.shade(head, 0.75, holes) }
    val s = pop(t)
    val box = Mask().rect(rnd(12 - 8 * s), 15, rnd(12 + 8 * s), 22)
    val flaps = Mask().poly(4.0, 14.5, 7.5, 14.5, 3.5, 18.0, 0.5, 18.0).poly(20.0, 14.5, 16.5, 14.5, 20.5, 18.0, 23.5, 18.0)
    b.off(wide(box))
    b.ink(Ink.BROWN) { b.shade(box, 0.5, over = true); if (t >= 140) { b.shade(flaps, 0.75, over = true) } }
    b.ink(Ink.CREAM) { for (y in 15..22) for (x in 11..13) b.set(x, y, 0.28) } // the tape
    if (out) b.ink(Ink.ORANGE) { for (x in intArrayOf(8, 15)) { val paw = Mask().rect(x, 14, x + 1, 16); b.off(wide(paw)); b.shade(paw, 0.95, over = true) } }
}

private fun catBoxS(b: Buf, t: Double) {
    val u = t % 1700
    val y = if (u < 250) 3 else if (u < 1000) 2 else if (u < 1500) 0 else 2
    b.ink(Ink.ORANGE) { b.pix(listOf("#...#", "#####", "#0#0#", "#####", ".###."), 10, y, 0.85) }
    b.ink(Ink.BROWN) { for (yy in 4..7) for (x in 8..16) b.set(x, yy, if (yy == 4) 0.75 else 0.45); b.put(7, 5, 0.6); b.put(17, 5, 0.6); b.put(6, 6, 0.5); b.put(18, 6, 0.5) }
    b.ink(Ink.CREAM) { for (yy in 4..7) b.set(12, yy, 0.25) }
}

// --- dog: a dachshund waits, hops and catches the ball -----------------------------------------------------------------------------------------------------------------------------

private fun dachshund(b: Buf, t: Double) {
    val jump = if (t in 520.0..820.0) rnd(3.0 * sin((t - 520) / 300 * PI)) else 0
    val got = t >= 680
    val wag = if (tk(t, if (got) 90.0 else 170.0) % 2 == 0) -1 else 1
    b.ink(Ink.GREEN) { for (x in 1..23) b.put(x, 20, 0.45); for (x in 3..21) b.put(x, 21, 0.25) }
    val y = 1 - jump
    val body = Mask().rect(4, 12, 15, 15).cells(3, 13, 3, 14, 16, 13, 16, 12, 16, 14).rect(14, 9, 17, 13).circle(16.5, 8.5, 2.7).rect(18, 9, 21, 10).cells(22, 9)
        .shift(0, y)
    val legs = Mask().rect(4, 16, 5, 18).rect(7, 16, 8, 18).rect(12, 16, 13, 18).rect(15, 16, 16, 18).shift(0, y)
    b.ink(Ink.BROWN) {
        b.soft(3.0, 12.0 + y, 1.5 + wag, 8.0 + y, 0.8)
        b.shade(legs, 0.5); b.shade(body, 0.7, over = true)
    }
    val ear = Mask().ellipse(14.6, 10.0 + y, 1.5, 2.9)
    val e = wide(ear)
    for (i in e.m.indices) if (e.m[i] && !ear.m[i]) b.a[i] *= 0.45f
    b.ink(Ink.ORANGE) { b.shade(ear, 0.95, over = true) }
    b.set(17, 7 + y, 0.0); b.set(22, 9 + y, 0.12)
    // the ball comes in with a bounce, ends in its mouth
    val q = t / 680
    val bx = if (got) 21.0 else if (q < 0.5) 2 + 11 * q * 2 else 13 + 8 * (q - 0.5) * 2
    val by = if (got) 12.0 + y else if (q < 0.5) 2.0 + 2.0 * (q * 2).pow(2) else 4 - 2 * sin((q - 0.5) * 2 * PI) + 4.0 * (q - 0.5) * 2
    val ball = Mask().circle(rnd(bx).toDouble(), rnd(by).toDouble(), 1.5)
    b.off(wide(ball).cut(body))
    b.ink(Ink.LIME) { b.shade(ball, 1.0, over = true) }
    if (got && t < 1000) b.ink(Ink.YELLOW) { b.plus(22, 6, 0.9 * (1 - (t - 680) / 320)); b.plus(19, 3, 0.8 * (1 - (t - 680) / 320)) }
}

private val DOG_S = listOf("#.........##.", "#.........#0##", ".##########..", ".#########...", ".#.#...#.#...")
private val DOG_S2 = listOf(".#........##.", "#.........#0##", ".##########..", ".#########...", "#...#.#...#..")

private fun dachshundS(b: Buf, t: Double) {
    val x = 4 + rnd(sin(t / 400))
    b.ink(Ink.BROWN) { b.pix(if (tk(t, 110.0) % 2 == 0) DOG_S else DOG_S2, x, 18, 0.75) }
    val u = (t % 600) / 600
    b.ink(Ink.LIME) { b.disc(19.5, 21.0 - 3.5 * sin(u * PI), 0.8, 1.0) }
    b.ink(Ink.GREEN) { for (xx in 5..19) if ((xx + tk(t, 70.0)) % 4 != 0) b.put(xx, 23, 0.35) }
}

// --- butterfly: a caterpillar crawls, wraps itself up, and comes out with wings ------------------------------------------------------------------------------------------------------

private fun cocoon(b: Buf, t: Double) {
    b.ink(Ink.BROWN) { b.shade(Mask().rect(2, 20, 22, 21), 0.45) }
    b.ink(Ink.GREEN) { b.shade(Mask().ellipse(5.0, 18.5, 2.2, 1.2), 0.4) }
    if (t < 520) { // the caterpillar humps along
        val x0 = 3.5 + t / 130
        fun hump(i: Int) = 3.4 * max(0.0, sin(i / 5.0 * PI)) * (0.5 + 0.5 * sin(t / 75))
        for (i in 0..5) b.ink(if (i % 2 == 0) Ink.LIME else Ink.GREEN) { b.shade(Mask().circle(x0 + i * 2.5, 17 - hump(i), 1.7), if (i % 2 == 0) 0.95 else 0.4, over = true) }
        val hx = rnd(x0 + 14.5)
        val head = Mask().circle(hx.toDouble(), 15.0, 2.5)
        b.off(wide(head))
        b.ink(Ink.YELLOW) { b.shade(head, 0.85, over = true); b.put(hx - 1, 11, 0.8); b.put(hx + 2, 11, 0.8) }
        b.set(hx + 1, 14, 0.0); b.set(hx + 1, 16, 0.0)
        return
    }
    if (t < 980) { // wrapped up, it stirs
        val dx = if (t > 720) (if (tk(t, 60.0) % 2 == 0) -1 else 1) else 0
        val c = Mask().ellipse(12.0 + dx, 13.0, 3.9, 6.6 * pop(t - 520))
        b.ink(Ink.CREAM) { b.shade(c, 0.7) }
        for (i in c.m.indices) if (c.m[i] && Math.floorMod(i / 25 * 2 + i % 25, 6) < 2) b.a[i] *= 0.5f
        if (t > 850) { b.set(12 + dx, 8, 0.0); b.set(13 + dx, 9, 0.0); b.set(12 + dx, 10, 0.0); b.set(13 + dx, 11, 0.0) }
        return
    }
    val k = ease((t - 980) / 260) * (if (t > 1240) 0.8 + 0.2 * cos((t - 1240) / 55) else 1.0)
    val wings = Mask()
    for (s in intArrayOf(-1, 1)) wings.ellipse(12 + s * (1 + 5.2 * k), 8.5, 5.0 * k + 0.4, 4.7).ellipse(12 + s * (1 + 3.8 * k), 15.0, 3.8 * k + 0.4, 3.4)
    b.ink(Ink.MAGENTA) { b.shade(wings, 0.8, over = true) }
    for (s in intArrayOf(-1, 1)) b.ink(Ink.YELLOW) { if (k > 0.6) { val d = Mask().circle(12 + s * 6.2 * k, 8.3, 1.4); b.off(d); b.set(rnd(12 + s * 6.2 * k), 8, 1.0) } }
    for (y in 4..18) b.set(12, y, if (y in 6..17) 0.0 else 0.6)
    b.ink(Ink.WHITE) { b.put(11, 3, 0.7); b.put(10, 2, 0.7); b.put(13, 3, 0.7); b.put(14, 2, 0.7) }
}

private fun cocoonS(b: Buf, t: Double) {
    val x0 = 5 + (t / 260) % 8
    for (i in 0..5) b.ink(if (i % 2 == 0) Ink.LIME else Ink.GREEN) { b.disc(x0 + i * 1.8, 21.5 - 2.2 * max(0.0, sin(i / 5.0 * PI)) * (0.5 + 0.5 * sin(t / 110)), 0.8, if (i % 2 == 0) 0.95 else 0.55) }
    val w = if (tk(t, 150.0) % 2 == 0) 3 else 2
    val dy = rnd(sin(t / 300))
    b.ink(Ink.MAGENTA) { for (s in intArrayOf(-1, 1)) for (k in 1..w) { for (y in 2..3) b.put(12 + s * k, y + dy, 0.85); if (k > 1) b.put(12 + s * k, 1 + dy, 0.7); if (k < 3) b.put(12 + s * k, 5 + dy, 0.6) } }
    b.ink(Ink.WHITE) { for (y in 2..5) b.put(12, y + dy, 0.35) }
}

// ---------- moon: it is a cheese, and a mouse bites it down to a crescent

private val MOUSE_S = listOf(".##", "0##", "###")

private fun cheeseS(b: Buf, t: Double) { // a round moon over the word, bitten away from the right by a mouse
    val k = tk(t % 1700, 340.0)
    b.disc(11.0, 3.5, 3.2, 0.85)
    b.set(10, 2, 0.35); b.set(9, 5, 0.35)
    if (k > 0) b.off(Mask().circle(15.5 - min(k, 3), 3.5, 2.2))
    b.ink(Ink.SILVER) { b.sprite(MOUSE_S, 16 - min(k, 3) + (tk(t, 120.0) % 2), 3, 0.7) }
}

private fun cheese(b: Buf, t: Double) {
    val moon = Mask().circle(11.5, 12.0, 9.8 * pop(t))
    val eyes = Mask().circle(6.0, 9.0, 1.7).circle(10.5, 16.5, 2.2).circle(11.5, 6.0, 1.3).circle(5.5, 15.0, 1.0).circle(14.0, 11.0, 1.6)
    // the bites, each with two teeth marks
    val bites = listOf(Triple(430.0, 21.5, 8.0), Triple(780.0, 20.0, 13.5), Triple(1130.0, 16.5, 10.5))
    val bitten = Mask()
    for ((at, x, y) in bites) if (t >= at) bitten.circle(x, y - 1.9, 3.3).circle(x, y + 1.9, 3.3)
    moon.cut(bitten)
    b.ink(Ink.YELLOW) { b.shade(moon, 0.72) }
    if (t >= 140) for (i in eyes.m.indices) if (eyes.m[i] && moon.m[i]) b.a[i] *= 0.4f
    if (t < 200) return
    // the mouse runs in from the right and follows its bites, chewing
    val n = bites.count { t >= it.first }
    val (tx, ty) = if (n == 0) 21.0 to 8.0 else bites[n - 1].let { it.second + 0.5 to it.third }
    val x = rnd(if (n == 0) 27 - 6 * ease((t - 200) / 200) else tx)
    val y = rnd(ty) + (if (n > 0 && tk(t, 90.0) % 2 == 0) 1 else 0)
    val mouse = Mask().ellipse(x + 0.5, y + 0.0, 2.6, 2.0).cells(x - 3, y + 1).circle(x + 1.0, y - 2.4, 1.2).ellipse(x + 3.5, y + 1.6, 3.2, 2.3)
    b.off(wide(mouse))
    b.ink(Ink.SILVER) { b.shade(mouse, 0.7, over = true) }
    b.set(x - 1, y, 0.0)
    b.ink(Ink.PINK) { b.set(x - 3, y + 1, 1.0); b.set(x + 1, y - 2, 0.9) }
    // crumbs
    for ((i, bt) in bites.withIndex()) {
        val u = t - bt.first
        if (u in 0.0..420.0) b.ink(Ink.YELLOW) { for (k in 0..2) b.put(rnd(bt.second - 4 + k * 2.0), rnd(bt.third + 3 + u / 60 + (k + i) % 2), 0.8) }
    }
}

// --- sky: a parachute swings down, a little jumper under it ---------------------------------------------------------------------

private fun parachute(b: Buf, t: Double) {
    val s = pop(t)
    val sway = 1.6 * sin(t / 280)
    val cx = 12 + rnd(sway * 0.5)
    val canopy = mask { x, y -> ((x - cx) / (10.0 * s)).pow(2) + ((y - 10.5) / (9.0 * s)).pow(2) <= 1 && y <= 10 }
    for (k in -1..1) canopy.cut(Mask().circle(cx + k * 6.6, 11.6, 2.4)) // the scalloped hem
    b.ink(Ink.RED) { b.shade(canopy, 0.85) }
    // its panels: every other one dimmer, so it bulges
    for (y in 0..10) for (x in 0 until 25) if (canopy[x, y]) {
        val u = (x - cx) / sqrt(max(0.05, 1 - ((y - 10.5) / 9.0).pow(2))) / 10.0
        if (abs(u) in 0.33..0.68) { b.ink(Ink.WHITE) { b.set(x, y, b.a[y * 25 + x] * 0.45) } }
    }
    if (t < 140) return
    val hx = cx + rnd(sway)
    b.ink(Ink.SILVER) { for (x in intArrayOf(-9, -3, 3, 9)) b.soft(cx + x.toDouble(), if (abs(x) == 9) 11.0 else 10.0, hx + x / 6.0, 16.0, 0.38) }
    val legs = if (tk(t, 220.0) % 2 == 0) 1 else 0
    val man = Mask().circle(hx.toDouble(), 16.5, 1.5).rect(hx - 1, 18, hx + 1, 20).cells(hx - 2, 17, hx + 2, 17, hx - 2, 18, hx + 2, 18, hx - 1 - legs, 21, hx + 1 + legs, 21, hx - 1 - legs, 22, hx + 1 + legs, 22)
    b.off(wide(man))
    b.ink(Ink.CYAN) { b.shade(man, 0.95, over = true) }
    b.tint(Ink.SKIN) { x, y -> man[x, y] && y <= 17 }
}

private val CHUTE_S = listOf("..###..", ".#####.", "#######", "#.#.#.#", ".#...#.", "..#.#..", "...o...")

private fun parachuteS(b: Buf, t: Double) {
    val dx = rnd(2 * sin(t / 330))
    b.ink(Ink.RED) { b.pix(CHUTE_S, 9 + dx, 0, 0.75, 'o' to Ink.CYAN) }
    b.ink(Ink.SKY) { for (k in 0..2) b.put(7 + k * 5, 23 - tk(t + k * 250, 110.0) % 6, 0.45) }
}

// --- sky: a helicopter, dark against a huge sun ------------------------------------------------------------------------------------

private val CHOPPER = listOf(
    "..........#........",
    "#.......######.....",
    "##.....####ooo#....",
    "###########oooo#...",
    ".##########oooo##..",
    ".......##########..",
    "........########...",
    ".........#...#.....",
    ".......##########..",
)

private fun chopper(b: Buf, t: Double) {
    val r = 13.0 * ease(t / 220)
    Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= r) b.ink(if (y < 8) Ink.YELLOW else if (y < 16) Ink.AMBER else Ink.ORANGE) { b.put(x, y, 0.62) } }
    // two long thin clouds drift over the sun
    for ((k, y) in intArrayOf(3, 21).withIndex()) { val c = 30 - (t / 60 + k * 14) % 36; for (x in 0 until 25) if (abs(x - c) < 4.5) b.a[y * 25 + x] *= 0.45f }
    val x0 = 3 + rnd(22 * (1 - ease((t - 60) / 420)))
    val y0 = 8 + rnd(0.9 * sin(t / 230))
    for (j in CHOPPER.indices) for (i in CHOPPER[j].indices) when (CHOPPER[j][i]) {
        '#' -> b.set(x0 + i, y0 + j, 0.0)
        'o' -> b.ink(Ink.CREAM) { b.set(x0 + i, y0 + j, 1.0) }
    }
    // the rotors: long, then short
    val f = tk(t, 55.0) % 3
    val w = intArrayOf(9, 5, 2)[f]
    for (x in -w..w) b.set(x0 + 10 + x, y0 - 1, 0.0)
    if (f == 0) { b.set(x0, y0, 0.0); b.set(x0, y0 + 3, 0.0) } else { b.set(x0 - 1, y0 + 1, 0.0); b.set(x0 + 1, y0 + 1, 0.0) }
}

private val CHOPPER_S = listOf("#....##..", "########o", ".....####", "....#####")

private fun chopperS(b: Buf, t: Double) {
    val x0 = 7 + rnd(1.6 * sin(t / 420))
    b.ink(Ink.AMBER) { b.pix(CHOPPER_S, x0, 3, 0.8, 'o' to Ink.WHITE) }
    val w = if (tk(t, 80.0) % 2 == 0) 4 else 1
    b.ink(Ink.SILVER) { for (x in -w..w) b.put(x0 + 5 + x, 1, 0.8) }
    b.put(x0 + 5, 2, 0.5)
}

// --- sky: a plane's window: the blind goes up, the wing and the clouds behind the glass ----------------------------------------------

private fun porthole(b: Buf, t: Double) {
    val s = pop(t)
    fun pane(g: Double) = mask { x, y -> (abs(x - 12.0) / (8.6 * s - g)).pow(3.4) + (abs(y - 12.0) / (11.0 * s - g)).pow(3.4) <= 1 }
    val glass = pane(3.0)
    val frame = pane(0.0).cut(glass)
    b.ink(Ink.SILVER) { b.shade(frame, 0.65, glass) }
    if (t < 140) return
    val view = Buf()
    view.ink(Ink.BLUE) { for (y in 0 until 25) for (x in 0 until 25) view.put(x, y, 0.12 + 0.005 * y) }
    // clouds stream by under the wing
    view.pen = Ink.WHITE
    for (k in 0..2) {
        val cx = 26 - (t / 42 + k * 11) % 33
        view.shade(Mask().circle(cx, 18.5, 2.2).circle(cx + 2.8, 17.6, 2.8).circle(cx + 5.6, 18.8, 2.0).fill { x, y -> x - cx in -2.0..7.0 && y in 19..22 }, 0.5)
    }
    val wing = Mask().poly(19.0, 16.5, 19.0, 11.0, 8.0, 9.5, 7.0, 7.0, 6.0, 7.0, 6.5, 11.0)
    view.off(wide(wing))
    view.ink(Ink.SILVER) { view.shade(wing, 0.85, over = true) }
    if (tk(t, 260.0) % 2 == 0) view.ink(Ink.RED) { view.set(6, 7, 1.0); view.set(6, 8, 1.0) }
    val blind = 21 - rnd(20 * ease((t - 160) / 380))
    for (y in 0 until 25) for (x in 0 until 25) if (glass[x, y]) {
        if (y < blind) b.ink(Ink.CREAM) { b.set(x, y, if (y == blind - 1) 0.75 else if (y % 3 == 0) 0.28 else 0.42) }
        else if (glass[x - 1, y] && glass[x + 1, y] && glass[x, y - 1] && glass[x, y + 1]) b.ink(view.c[y * 25 + x]) { b.set(x, y, view.a[y * 25 + x].toDouble()) }
    }
}

private fun portholeS(b: Buf, t: Double) { // a row of windows over the word, a cloud runs past behind them
    for (k in 0..2) {
        val x0 = 5 + k * 5
        b.ink(Ink.SILVER) { b.sprite(listOf(".###.", "#...#", "#...#", "#...#", ".###."), x0, 2, 0.6) }
        val c = (t / 110 + 0.0) % 18 + 3
        b.ink(Ink.SKY) { for (x in x0 + 1..x0 + 3) for (y in 3..5) b.put(x, y, if (abs(x - c) < 2.6 && y >= 4) 0.9 else 0.14) }
    }
}

// --- sky: a flying carpet ripples along, its rider sits cross-legged ------------------------------------------------------------------

private fun carpet(b: Buf, t: Double) {
    val bob = sin(t / 260)
    fun yc(x: Int) = rnd(16.5 + 1.3 * sin(x * 0.5 + t / 110) + bob)
    val s = 9 * pop(t)
    // speed streaks behind
    if (t > 140) b.ink(Ink.SKY) { for (k in 0..3) { val x = 25 - ((t / 22 + k * 9) % 34); val y = intArrayOf(4, 8, 21, 23)[k]; for (i in 0..3) b.put(rnd(x) + i, y, 0.5 - i * 0.1) } }
    // the rider
    val y = yc(12)
    if (t >= 140) {
        val coat = Mask().poly(9.0, y - 2.0, 10.0, y - 7.5, 14.0, y - 7.5, 15.0, y - 2.0).rect(7, y - 3, 17, y - 2)
        b.ink(Ink.CYAN) { b.shade(coat, 0.6) }
        b.ink(Ink.SKIN) { b.shade(Mask().rect(10, y - 10, 14, y - 8), 0.85, over = true) }
        b.set(11, y - 9, 0.0)
        val turban = Mask().ellipse(12.0, y - 12.0, 4.3, 2.3)
        b.ink(Ink.WHITE) { b.shade(turban, 0.95, over = true) }
        b.ink(Ink.RED) { b.set(12, y - 12, if (tk(t, 200.0) % 2 == 0) 1.0 else 0.4) }
    }
    for (x in rnd(12 - s)..rnd(12 + s)) {
        val c = yc(x)
        b.ink(Ink.AMBER) { b.set(x, c - 1, 0.95); b.set(x, c + 2, 0.95) }
        b.ink(Ink.RED) { for (k in 0..1) b.set(x, c + k, if ((x + 1) % 4 < 2) 0.75 else 0.2) }
    }
    if (t >= 140) b.ink(Ink.AMBER) { for (x in intArrayOf(2, 22)) { val c = yc(x); b.put(x, c, 0.6); b.put(x, c + 2, 0.6) } } // the fringe
}

private fun carpetS(b: Buf, t: Double) {
    for (x in 6..18) {
        val c = 5 + rnd(0.9 * sin(x * 0.6 + t / 120))
        b.ink(Ink.AMBER) { b.put(x, c, 0.9) }
        b.ink(Ink.RED) { b.put(x, c + 1, if (x % 3 == 0) 0.3 else 0.7) }
    }
    val y = 4 + rnd(0.9 * sin(12 * 0.6 + t / 120))
    b.ink(Ink.CYAN) { for (x in 10..14) b.set(x, y, 0.7); for (x in 11..13) b.put(x, y - 1, 0.7) }
    b.ink(Ink.SKIN) { for (x in 11..13) b.put(x, y - 2, 0.6) }
    b.ink(Ink.WHITE) { for (x in 11..13) b.put(x, y - 3, 1.0) }
}

// --- sky: a dragonfly from above: it darts in, hangs on its four wings, darts aside -------------------------------------------------

private fun dragonfly(b: Buf, t: Double) {
    val dart = ease((t - 750) / 130) * 2 - ease((t - 1200) / 130) * 4
    val dx = rnd(dart)
    val dy = rnd(14 * (1 - ease(t / 260)) + 0.7 * sin(t / 170))
    val beat = tk(t, 50.0) % 2
    val cx = 12.0 + dx
    // two pairs of wings, a full cell off the body
    val wing = Mask()
    val edge = Mask()
    for (sg in intArrayOf(-1, 1)) for (d in 3..10) for ((y0, way) in listOf(7 to -1, 12 to 1)) {
        if (way > 0 && d > 9) continue
        val y = y0 + dy + (if (d > 6) way * (1 + beat) else if (d > 4) way else 0)
        val h = if (d == 3 || d == (if (way > 0) 9 else 10)) 1 else 2
        for (k in 0..h) wing[12 + dx + sg * d, y + k] = true
        if (d >= 8) edge[12 + dx + sg * d, y] = true
    }
    b.ink(Ink.ICE) { b.shade(wing, if (beat == 0) 0.78 else 0.55) }
    b.ink(Ink.WHITE) { for (i in edge.m.indices) if (edge.m[i]) b.set(i % Grid.N, i / Grid.N, 0.9) }
    b.ink(Ink.CYAN) {
        b.shade(Mask().ellipse(cx, 9.5 + dy, 1.6, 3.2), 0.95, over = true)
        for (k in 0..3) for (x in -1..1) b.set(12 + dx + x, 14 + k * 2 + dy, if (x == -1) 1.0 else 0.8)
        for (k in 0..4) b.set(12 + dx, 13 + k * 2 + dy, 0.6)
        b.set(12 + dx, 22 + dy, 0.9)
    }
    val eyes = Mask().circle(cx - 2, 4.0 + dy, 1.5).circle(cx + 2, 4.0 + dy, 1.5)
    b.ink(Ink.LIME) { b.shade(eyes, 1.0, over = true) }
    b.ink(Ink.CYAN) { b.set(12 + dx, 5 + dy, 0.7) }
}

private val DRAGONFLY_S = listOf(
    ".....oo..oo...",
    "......oo..oo..",
    ".......o...o..",
    "##.##.######.#",
    ".......o...o..",
    "......oo..oo..",
    ".....oo..oo...",
)

private fun dragonflyS(b: Buf, t: Double) {
    val x0 = 5 + rnd(1.8 * sin(t / 330))
    b.ink(Ink.CYAN) { b.sprite(DRAGONFLY_S.map { it.replace('o', '.') }, x0, 0, 1.0) }
    b.ink(Ink.ICE) { b.sprite(DRAGONFLY_S.map { it.replace('#', '.').replace('o', '#') }, x0, 0, if (tk(t, 70.0) % 2 == 0) 0.8 else 0.4) }
}

// --- moon: an eclipse: a black disc slides over it, the corona flares, a diamond of light on the rim -----------------------------------

private fun eclipse(b: Buf, t: Double) {
    val moon = Mask().circle(12.0, 12.0, 7.6 * pop(t))
    val dx = 17 * (1 - ease((t - 200) / 700))
    val shadow = Mask().circle(12 + dx, 12 - dx * 0.25, 7.6)
    val full = t >= 800
    if (!full) {
        moon.cut(shadow)
        b.shade(moon, 0.85)
        return
    }
    val k = 0.35 + 0.65 * up(t, 800.0, 300.0)
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - 12.0)
        if (d < 7.9) return@each
        val a = atan2(y - 12.0, x - 12.0)
        val ray = 2.2 + 2.6 * (0.5 + 0.5 * sin(a * 7 + sin(a * 3 + t / 500) * 1.5 + t / 420))
        val v = k * (1 - (d - 7.9) / (ray * k + 0.3))
        if (v > 0) b.ink(if (v > 0.6) Ink.CREAM else Ink.AMBER) { b.put(x, y, 0.25 + 0.75 * v) }
    }
    // the diamond: the last light breaks out on one side
    if (t > 1200) {
        val g = min(1.0, (t - 1200) / 120)
        b.ink(Ink.WHITE) { b.disc(17.4, 6.6, 1.9 * g, 1.0); for (i in 1..3) { b.put(17 + i, 7 - 0, (1.0 - i * 0.2) * g); b.put(17 - i, 7, (1.0 - i * 0.2) * g); b.put(17, 7 - i, (1.0 - i * 0.2) * g); b.put(17, 7 + i, (1.0 - i * 0.2) * g) } }
    }
}

private fun eclipseS(b: Buf, t: Double) {
    val u = (t % 2200) / 2200
    val dx = 9 - 18 * u
    b.disc(12.0, 3.5, 3.0, 0.85)
    for (y in 0..7) for (x in 0 until 25) if (hypot(x - 12 - dx, y - 3.5) < 3.2) b.a[y * 25 + x] = 0f
    if (abs(dx) < 2.2) b.ink(Ink.AMBER) { b.ring(12.0, 3.5, 3.6, 0.8, 0.9) }
}

// --- moon: a bat flies straight at us, its eyes glow ------------------------------------------------------------------------------------

private fun bat(b: Buf, t: Double) {
    val s = pop(t)
    val f = sin(t / 95)
    val cy = 12.0 - 0.8 * f
    b.pen = Ink.VIOLET
    val wings = mask { x, y ->
        val d = abs(x - 12) / s
        if (d < 2 || d > 11.6) return@mask false
        val top = cy - 2.5 - f * (d - 2) * 0.55 + (if (d > 8) (d - 8) * 0.9 else 0.0)
        // the lower edge hangs in scallops between the fingers
        val low = top + 8.0 - d * 0.35 - 2.4 * abs(sin((d - 2) * PI / 3.4))
        y >= rnd(top) && y <= rnd(low)
    }
    b.shade(wings, 0.55)
    // the fingers of the wings
    if (t >= 140) for (d in intArrayOf(5, 9)) for (sg in intArrayOf(-1, 1)) for (y in 0 until 25) if (wings[12 + sg * d, y]) b.set(12 + sg * d, y, 0.9)
    val y = rnd(cy)
    val body = Mask().ellipse(12.0, cy + 2, 2.8 * s, 4.8 * s).circle(12.0, cy - 1.5, 3.4 * s)
    if (t >= 140) body.poly(8.6, cy - 3.0, 8.4, cy - 8.0, 11.6, cy - 4.0).poly(15.4, cy - 3.0, 15.6, cy - 8.0, 12.4, cy - 4.0)
    b.off(wide(body))
    b.shade(body, 0.75, over = true)
    if (t < 140) return
    for (x in intArrayOf(10, 11, 13, 14)) b.set(x, y - 2, 0.0)
    if (t % 1100 > 110) b.ink(Ink.YELLOW) { b.set(10, y - 2, 1.0); b.set(14, y - 2, 1.0) }
    for (x in 10..14) b.set(x, y, 0.0)
    b.ink(Ink.WHITE) { b.set(11, y + 1, 1.0); b.set(13, y + 1, 1.0) } // fangs
}

private val BAT_UP = listOf("#...#.#...#", "##..###..##", ".#########.", "....###....", ".....#.....")
private val BAT_DOWN = listOf("....#.#....", "....###....", ".#########.", "##.#.#.#.##", "#.........#")

private fun batS(b: Buf, t: Double) {
    b.ink(Ink.VIOLET) { b.sprite(if (tk(t, 130.0) % 2 == 0) BAT_UP else BAT_DOWN, 7 + rnd(2 * sin(t / 350)), 1 + tk(t, 130.0) % 2, 0.75) }
    b.ink(Ink.CREAM) { for ((i, x) in intArrayOf(6, 12, 18).withIndex()) b.put(x, 20 + i % 2 * 2, 0.3 + 0.4 * (0.5 + 0.5 * sin(t / 200 + i * 2))) }
}

// --- moon: 23:59 turns to 00:00, midnight strikes ------------------------------------------------------------------------------------------

private val NIGHT_DIGITS = mapOf(
    '2' to listOf("###.", "...#", "...#", ".##.", "#...", "#...", "####"), '3' to listOf("###.", "...#", "...#", ".##.", "...#", "...#", "###."),
    '5' to listOf("####", "#...", "###.", "...#", "...#", "...#", "###."), '9' to listOf(".##.", "#..#", "#..#", ".###", "...#", "...#", ".##."),
    '0' to listOf(".##.", "#..#", "#..#", "#..#", "#..#", "#..#", ".##."),
)

private fun midnight(b: Buf, t: Double) {
    val turn = up(t, 600.0, 280.0)
    val late = t >= 880
    val v = if (late && tk(t - 880, 150.0) % 2 == 0 && t < 1480) 1.0 else 0.85
    for ((i, x) in intArrayOf(1, 6, 14, 19).withIndex()) {
        // the old figure rolls up out of its slot, the new one follows from below
        val off = rnd(8 * ease(clamp(turn * 1.6 - (3 - i) * 0.2, 0.0, 1.0)))
        for ((rows, y0) in listOf(NIGHT_DIGITS.getValue("2359"[i]) to 9 - off, NIGHT_DIGITS.getValue('0') to 17 - off))
            for (r in rows.indices) if (y0 + r in 9..15) for (k in 0..3) if (rows[r][k] == '#') b.ink(if (late) Ink.YELLOW else Ink.SKY) { b.put(x + k, y0 + r, v) }
    }
    if (late || tk(t, 300.0) % 2 == 0) { b.put(12, 11, 0.9); b.put(12, 13, 0.9) }
    // the moon over it, the stars under it come out when it strikes
    val m = if (late) 0.9 else 0.35
    b.sprite(listOf("..##..", ".##...", "###...", "###...", ".##..#", "..###."), 9, 1, m)
    if (late) b.ink(Ink.CREAM) { for ((i, p) in listOf(7 to 19, 12 to 21, 17 to 19, 6 to 5, 18 to 5).withIndex()) b.plus(p.first, p.second, max(0.0, sin((t - 880) / 140 - i * 0.7))) }
}

private fun midnightS(b: Buf, t: Double) { // twelve strokes light up one by one round the word
    val n = tk(t % 1800, 110.0)
    for (k in 0 until 12) {
        if (k % 6 == 3) continue
        val a = k * PI / 6
        b.ink(if (k == 0) Ink.YELLOW else Ink.CREAM) { b.disc(12 + 10.6 * sin(a), 12 - 10.6 * cos(a), 0.6, if (k <= n) 0.95 else 0.25) }
    }
    b.clearWord()
}

// --- moon: a dream catcher: a falling dream is caught in its web, the feathers sway ------------------------------------------------------------

private fun catcher(b: Buf, t: Double) {
    val r = 7.4 * pop(t)
    val cx = 12.0
    val cy = 8.5
    b.ink(Ink.BROWN) { b.ring(cx, cy, r, 1.5, 0.85) }
    if (t < 140) return
    val caught = t >= 850
    val glow = if (caught) 0.75 - 0.35 * up(t, 850.0, 600.0) else 0.34
    b.ink(Ink.ICE) {
        for (k in 0 until 6) {
            val a = k * PI / 3 + PI / 6
            val c = a + PI / 3
            b.soft(cx + 6.6 * cos(a), cy + 6.6 * sin(a), cx + 2.6 * cos(a + PI / 6), cy + 2.6 * sin(a + PI / 6), glow)
            b.soft(cx + 2.6 * cos(a + PI / 6), cy + 2.6 * sin(a + PI / 6), cx + 6.6 * cos(c), cy + 6.6 * sin(c), glow)
        }
    }
    // the dream: a light that falls from above into the middle
    val y = if (caught) cy else -2 + (cy + 2) * ((t - 300) / 550).coerceAtLeast(0.0).pow(1.6)
    if (t > 300) b.ink(Ink.YELLOW) { b.disc(cx, y, if (caught) 1.5 else 1.0, 1.0); if (!caught) b.soft(cx, y - 3, cx, y, 0.1, 0.7) }
    // three feathers on threads
    for ((i, x0) in intArrayOf(6, 12, 18).withIndex()) {
        val y0 = if (i == 1) 16.5 else 14.5
        val dx = 1.1 * sin(t / 260 + i * 0.9)
        b.ink(Ink.CREAM) { b.soft(x0.toDouble(), y0, x0 + dx * 0.5, y0 + 2, 0.5) }
        val f = Mask().ellipse(x0 + dx, y0 + 4.2, 1.6, 2.8)
        b.ink(if (i == 1) Ink.CYAN else Ink.ROSE) { b.shade(f, 0.8, over = true) }
    }
}

private fun catcherS(b: Buf, t: Double) {
    b.ink(Ink.BROWN) { b.ring(12.0, 3.5, 3.0, 0.9, 0.75) }
    b.ink(Ink.ICE) { b.put(12, 2, 0.4); b.put(12, 5, 0.4); b.put(10, 4, 0.4); b.put(14, 4, 0.4) }
    b.ink(Ink.YELLOW) { b.put(12, 3, 0.6 + 0.4 * sin(t / 180)) }
    for ((i, x) in intArrayOf(7, 12, 17).withIndex()) {
        val dx = rnd(sin(t / 260 + i))
        b.ink(if (i == 1) Ink.CYAN else Ink.ROSE) { b.put(x, 18, 0.4); for (y in 19..21) b.put(x + dx, y, 0.8); b.put(x + dx - 1, 20, 0.5); b.put(x + dx + 1, 20, 0.5); b.put(x + dx, 22, 0.4) }
    }
}

// --- snow: a knitted mitten comes up and catches a snowflake ------------------------------------------------------------------------------------

private val FLAKE_5 = listOf("#.#.#", ".###.", "##.##", ".###.", "#.#.#")

private fun mitten(b: Buf, t: Double) {
    val dy = 1 + rnd(12 * (1 - ease(t / 350)))
    val body = Mask().circle(13.0, 8.0, 5.6).rect(8, 8, 18, 16).shift(0, dy)
    val thumb = Mask().ellipse(5.6, 11.5, 2.3, 3.4).poly(5.0, 12.0, 9.0, 12.0, 9.0, 16.0, 7.0, 16.0).shift(0, dy)
    val holes = Mask()
    for (r in 0..4) for (k in 0..4) if (FLAKE_5[r][k] == '#') holes[11 + k, 8 + r + dy] = true
    for (x in 8..18 step 2) holes[x, 15 + dy] = true
    body.cut(holes)
    b.ink(Ink.RED) { b.shade(thumb, 0.65); b.shade(body, 0.8, holes, over = true) }
    for (y in 9..14) if (t > 100) b.set(7, y + dy, if (y < 14) 0.0 else 0.4) // the gap by the thumb
    val cuff = Mask().rect(7, 18, 19, 21).shift(0, dy)
    b.ink(Ink.WHITE) { b.shade(cuff, 0.85); for (x in 8..18 step 2) for (y in 18..21) b.set(x, y + dy, 0.35) }
    // the flake sinks, swaying, onto the fingertips and sparkles there
    val q = ease((t - 350) / 750)
    val fx = 13 + rnd(3 * sin(q * 7) * (1 - q))
    val fy = rnd(-4 + 5 * q)
    if (t > 350) b.ink(Ink.ICE) { b.sprite(listOf("#.#", ".#.", "#.#"), fx - 1, fy, 1.0) }
    if (t > 1100) b.ink(Ink.WHITE) { for ((i, p) in listOf(7 to 4, 19 to 4, 20 to 10).withIndex()) b.plus(p.first, p.second, max(0.0, sin((t - 1100) / 110 - i))) }
}

private val MITTEN_S = listOf(".###.", "#####", "#####", "#####", ".###.", "ooooo")

private fun mittenS(b: Buf, t: Double) { // two mittens under the word clap snow off
    val d = if (t % 700 < 160) 0 else 2
    b.ink(Ink.RED) { b.pix(MITTEN_S, 6 - d + 1, 17, 0.75, 'o' to Ink.WHITE); b.pix(MITTEN_S, 14 + d - 1, 17, 0.75, 'o' to Ink.WHITE) }
    b.ink(Ink.ICE) { for ((i, x) in intArrayOf(7, 12, 17).withIndex()) b.put(x + rnd(sin(t / 300 + i)), tk(t + i * 300, 130.0) % 8, 0.7) }
}

// --- snow: a skate glides in, brakes, and ice sprays from its blade -----------------------------------------------------------------------------

private fun skate(b: Buf, t: Double) {
    val dx = rnd(-20 * (1 - ease(t / 500)))
    val stop = t >= 420
    val boot = Mask().rect(5, 3, 12, 11).rect(5, 11, 18, 14).circle(17.0, 12.5, 2.4).poly(12.0, 8.0, 12.0, 11.0, 16.0, 11.0).shift(dx, 0)
    val holes = Mask()
    for (y in 4..10 step 2) { holes[11 + dx, y] = true; holes[10 + dx, y] = true } // the lacing
    boot.cut(holes)
    b.ink(Ink.WHITE) { b.shade(boot, 0.78, holes) }
    b.ink(Ink.SKY) { for (x in 4..13) b.set(x + dx, 2, 0.8) } // its fur top
    b.ink(Ink.SILVER) {
        for (x in intArrayOf(7, 8, 15, 16)) for (y in 16..17) b.set(x + dx, y, 0.5)
        for (x in 4..20) b.set(x + dx, 18, 1.0)
        b.set(21 + dx, 17, 0.9); b.set(22 + dx, 16, 0.7)
    }
    b.ink(Ink.ICE) { for (x in 0 until 25) b.put(x, 20, if (x < 20 + dx) 0.7 else 0.3) }
    if (stop) b.ink(Ink.ICE) {
        for (k in 0 until 9) {
            val u = ((t - 420 + k * 37) % 600) / 600
            b.dot(19 + (2 + k % 4) * u * 1.6, 19 - (2.0 + k % 5) * 3 * u * (1 - u) * 1.3, 0.95 * (1 - u))
        }
    }
}

private val SKATE_S = listOf("##....", "##....", "#####.", "......", "#####o")

private fun skateS(b: Buf, t: Double) {
    val q = (t % 1600) / 1600
    val x = rnd(3 + 13 * (0.5 - 0.5 * cos(q * 2 * PI)))
    b.ink(Ink.ICE) { for (k in 5..19) b.put(k, 23, if (k < x) 0.6 else 0.25) }
    b.ink(Ink.WHITE) { b.sprite(SKATE_S, x, 18, 0.85) }
}

// --- snow: the degrees drop from 0 to -25, the figures freeze over -----------------------------------------------------------------------------------

/** Which of the seven strokes of a figure are lit: top, upper left, upper right, middle, lower left, lower right, bottom. */
private val STROKES = mapOf('0' to "1110111", '1' to "0010010", '2' to "1011101", '5' to "1101011")

private fun figure(ch: Char, x0: Int, y0: Int): Mask {
    val m = Mask()
    val on = STROKES.getValue(ch)
    if (on[0] == '1') m.rect(x0, y0, x0 + 5, y0 + 1)
    if (on[1] == '1') m.rect(x0, y0, x0 + 1, y0 + 5)
    if (on[2] == '1') m.rect(x0 + 4, y0, x0 + 5, y0 + 5)
    if (on[3] == '1') m.rect(x0, y0 + 5, x0 + 5, y0 + 6)
    if (on[4] == '1') m.rect(x0, y0 + 5, x0 + 1, y0 + 11)
    if (on[5] == '1') m.rect(x0 + 4, y0 + 5, x0 + 5, y0 + 11)
    if (on[6] == '1') m.rect(x0, y0 + 10, x0 + 5, y0 + 11)
    return m
}

private fun frostbite(b: Buf, t: Double) {
    val deg = listOf("05", "10", "15", "20", "25")[tk(t - 150, 130.0).coerceIn(0, 4)]
    val cold = t >= 800
    val dx = if (cold && t < 1300) (if (tk(t, 55.0) % 2 == 0) 1 else 0) else 0
    val m = Mask().rect(1 + dx, 11, 3 + dx, 12)
    if (deg[0] != '0') m.add(figure(deg[0], 5 + dx, 6))
    m.add(figure(deg[1], 13 + dx, 6))
    b.ink(if (cold) Ink.ICE else Ink.SKY) { b.shade(m, 0.85) }
    b.ink(Ink.ICE) { for ((x, y) in listOf(21 to 6, 22 to 5, 23 to 6, 22 to 7)) b.put(x + dx - 1, y + 1, 0.9) }
    // icicles grow down from the figures, snow caps on top
    if (cold) b.ink(Ink.WHITE) {
        val g = up(t, 800.0, 500.0)
        for ((x, n) in listOf(5 to 3, 7 to 2, 9 to 4, 13 to 2, 15 to 4, 17 to 3)) for (i in 0 until rnd(n * g)) b.put(x + dx, 18 + i, 0.75 - i * 0.12)
        for (x in listOf(5, 6, 7, 8, 9, 10, 13, 14, 15, 16, 17, 18)) b.put(x + dx, 5, g)
    }
}

private fun frostbiteS(b: Buf, t: Double) {
    val dx = if (t % 900 < 400) tk(t, 60.0) % 2 else 0
    b.ink(Ink.ICE) {
        b.sprite(listOf("....##..###..#", "......#.#...#.#", "##..##..##...#", "...#......#...", "...###..##...."), 5 + dx, 1, 0.85)
        for ((i, x) in intArrayOf(6, 10, 14, 18).withIndex()) for (k in 0..1 + (i + tk(t, 500.0)) % 3) b.put(x, 18 + k, 0.8 - k * 0.2)
        for (x in 5..19) b.put(x, 17, 0.5)
    }
}

// --- snow: a yeti jumps up out of a snowdrift and roars ----------------------------------------------------------------------------------------------------

private fun yeti(b: Buf, t: Double) {
    val dy = if (t < 260) 13 else rnd(13 * (1 - ease((t - 260) / 220)))
    val roar = t >= 750
    val sh = if (roar && tk(t, 70.0) % 2 == 0) 1 else 0
    val fur = mask { x, y ->
        val a = atan2(y - 11.0, x - 12.0)
        hypot((x - 12.0) * 1.05, y - 11.0) <= 9.2 + (if (Math.floorMod(rnd(a * 24 / PI), 2) == 0) 1.0 else 0.0)
    }
    val face = Mask().circle(8.8, 9.0, 3.9).circle(15.2, 9.0, 3.9).ellipse(12.0, 13.0, 6.2, 5.0)
    val holes = Mask().add(face)
    fur.cut(face)
    if (t >= 180) {
        b.ink(Ink.WHITE) { b.shade(fur.shift(sh, dy), 0.85, holes.shift(sh, dy)) }
        b.ink(Ink.SKY) { b.shade(face.shift(sh, dy), 0.3, over = true) }
        // eyes under angry brows, a wide mouth with fangs
        for (x in intArrayOf(9, 15)) { b.ink(Ink.WHITE) { for (i in -1..1) for (j in 0..2) b.set(x + i + sh, 7 + j + dy, 1.0) }; b.set(x + sh + (if (x == 9) 1 else -1), 8 + dy, 0.0) }
        if (roar) { b.set(8 + sh, 7 + dy, 0.0); b.set(9 + sh, 7 + dy, 0.0); b.set(16 + sh, 7 + dy, 0.0); b.set(15 + sh, 7 + dy, 0.0) }
        val h = if (roar) 4 else 1
        for (x in 8..16) for (y in 13..12 + h) b.set(x + sh, y + dy, 0.0)
        b.ink(Ink.WHITE) { for (x in intArrayOf(9, 15)) { b.set(x + sh, 13 + dy, 1.0); if (roar) b.set(x + sh, 14 + dy, 1.0) }; if (roar) for (x in intArrayOf(11, 13)) b.set(x + sh, 16 + dy, 0.9) }
    }
    // the drift in front; it bursts as the yeti comes out
    val drift = Mask().ellipse(12.0, 24.0, 12.5, if (t < 260) 6.5 + sin(t / 30) else 4.5)
    b.off(wide(drift))
    b.ink(Ink.ICE) { b.shade(drift, 0.7, over = true) }
    if (t in 260.0..750.0) b.ink(Ink.WHITE) { for (k in 0 until 10) { val u = (t - 260) / 490; val a = -PI * (k + 0.5) / 10; b.dot(12 + 13 * u * cos(a), 18 + 15 * u * sin(a) + 9 * u * u, 1 - u) } }
}

private fun yetiS(b: Buf, t: Double) { // two eyes and a paw look out of the snow under the word
    val up = (t % 1500) < 1050
    val y = if (up) 18 else 20
    b.ink(Ink.WHITE) { b.sprite(listOf(".#######.", "#########", "#########", "#########"), 8, y, 0.7) }
    if (t % 1500 > 120) for (x in intArrayOf(10, 14)) { b.set(x, y + 1, 0.0); b.set(x, y + 2, 0.0) }
    if (up && t % 1500 > 500) { for (x in 11..13) b.set(x, y + 3, 0.0) }
    b.ink(Ink.ICE) { for (x in 5..19) b.set(x, 22, 0.8); for (x in 7..17) b.set(x, 23, 0.5) }
}

// --- snow: an igloo in a blizzard, warm light in its door -------------------------------------------------------------------------------------------------------

private fun igloo(b: Buf, t: Double) {
    val s = pop(t)
    val dome = mask { x, y -> hypot((x - 12.0) / 1.08, y - 19.0) <= 12.0 * s && y <= 19 }
    val seams = Mask()
    if (t >= 140) Grid.each { x, y ->
        if (y == 15 || y == 11) seams[x, y] = true
        val row = if (y > 15) 0 else if (y > 11) 1 else 2
        if (Math.floorMod(x + row * 3, 6) == 0 && y > 8) seams[x, y] = true
    }
    seams.cut(mask { x, y -> !dome[x, y] })
    dome.cut(seams)
    b.ink(Ink.ICE) { b.shade(dome, 0.8, seams) }
    if (t < 140) return
    val arch = mask { x, y -> hypot(x - 12.0, (y - 16.0).coerceAtMost(0.0)) <= 5.2 && y in 10..19 }
    val door = mask { x, y -> hypot(x - 12.0, (y - 16.5).coerceAtMost(0.0)) <= 3.2 && y in 12..19 }
    b.off(wide(arch))
    b.ink(Ink.WHITE) { b.shade(arch.cut(door), 0.95, door, over = true) }
    val warm = up(t, 450.0, 250.0) * (0.75 + 0.2 * sin(t / 90))
    b.off(door)
    b.ink(Ink.AMBER) { Grid.each { x, y -> if (door[x, y]) b.set(x, y, warm * (0.55 + 0.45 * (y - 12) / 7)) } }
    b.ink(Ink.SKY) { for (x in 0 until 25) { b.set(x, 20, 0.0); b.set(x, 21, 0.55); b.put(x, 22, 0.3) } }
    b.ink(Ink.AMBER) { for (x in 10..14) { b.set(x, 21, 0.4 + warm * 0.5); b.set(x, 22, warm * 0.5) } }
    // the snow drives past
    b.ink(Ink.WHITE) { for (k in 0 until 11) { val u = (t / 520 + k * 0.37) % 1.0; val x = (k * 7 % 25) + 8 - 16 * u; val y = -1 + 21 * u; if (hypot((x - 12.0) / 1.08, y - 19.0) > 13.2) b.dot(x, y, 0.8) } }
}

private val IGLOO_S = listOf("...#####...", ".####.####.", "##.#####.##", "####ooo####", "####ooo####")

private fun iglooS(b: Buf, t: Double) {
    b.ink(Ink.ICE) { b.pix(IGLOO_S, 7, 18, 0.65, 'o' to Ink.AMBER) }
    if (sin(t / 130) > 0.3) for (x in 11..13) b.set(x, 22, 0.35)
    b.ink(Ink.WHITE) { for (k in 0..5) { val u = (t / 900 + k * 0.29) % 1.0; b.dot(6 + k * 3.0 - 3 * u, 8 * u, 0.75) } }
}

// --- snow: a snowball flies at you and smacks over the whole disc -------------------------------------------------------------------------------------------------

private fun snowball(b: Buf, t: Double) {
    val hit = 560.0
    b.pen = Ink.WHITE
    if (t < hit) {
        val q = (t / hit).pow(2.2)
        val cx = 16 - 4 * q
        val cy = 7 + 5 * q - 4 * sin(q * PI) * 0.6
        val r = 2.2 + 6.8 * q
        val ball = Mask().circle(cx, cy, r)
        b.shade(ball, 0.85)
        // lumps on it, turning
        for (k in 0..3) { val a = t / 150 + k * PI / 2; val dent = Mask().circle(cx + r * 0.5 * cos(a), cy + r * 0.5 * sin(a), r * 0.17); for (i in dent.m.indices) if (dent.m[i]) b.a[i] *= 0.5f }
        return
    }
    val u = t - hit
    val g = min(1.0, 0.6 + u / 180)
    val slide = (u / 380).pow(1.5)
    val splat = mask { x, y ->
        val a = atan2(y - 12.0, x - 12.0)
        val r = (7.9 + 1.1 * sin(a * 5 + 0.6) + 0.8 * sin(a * 9 + 2)) * g
        hypot(x - 12.0, y - 12.0 - slide * 0.3) <= r
    }
    // it slides: drips grow down out of it
    for ((i, x) in intArrayOf(7, 11, 16).withIndex()) splat.rect(x, 14, x + 1, rnd(17 + min(6.0, slide * (2.0 + i % 2 * 1.4))))
    b.shade(splat, 0.85)
    for (k in 0 until 12) { // lumps thrown out on the hit
        val a = k * PI / 6 + 0.25
        val r = 10.0 + 2.5 * min(1.0, u / 260)
        if (u < 900) b.disc(12 + r * cos(a), 12 + r * sin(a), if (k % 3 == 0) 0.9 else 0.4, 0.9 * (1 - u / 900))
    }
    b.ink(Ink.SKY) { for ((x, y) in listOf(10 to 9, 14 to 12, 9 to 13)) b.set(x, y + rnd(slide * 0.3), 0.35) }
}

private fun snowballS(b: Buf, t: Double) { // a snowball flies over the word and bursts
    val u = t % 1100
    b.pen = Ink.WHITE
    if (u < 550) b.disc(5 + u / 550 * 11, 5.5 - 3.6 * sin(u / 550 * PI * 0.85), 1.4, 0.95)
    else { val q = (u - 550) / 550; b.disc(17.0, 4.5, 1.5 * (1 - q), 0.9); for (k in 0..6) { val a = k * 0.9; b.dot(17 + 3.6 * q * cos(a) + 0.5 * cos(a), 4.5 + 3.0 * q * sin(a), 0.9 * (1 - q * 0.8)) } }
    b.ink(Ink.ICE) { for (x in 6..18) b.put(x, 21 + (if (x % 5 == 2) -1 else 0), 0.55); for (x in 8..16) b.put(x, 22, 0.35) }
}

// --- angel: a white swan glides in and lifts its wing ----------------------------------------------------------------------------------------

private fun swan(b: Buf, t: Double) {
    val dx = rnd(16 * (1 - ease(t / 420)))
    val dy = rnd(0.6 * sin(t / 260))
    val lift = ease((t - 620) / 260)
    b.pen = Ink.WHITE
    // the neck is a thick figure two, the body goes on from its foot
    val neck = Mask()
        .seg(7.5, 4.5, 10.0, 4.0, 2.8).seg(10.0, 4.0, 11.0, 6.5, 2.8).seg(11.0, 6.5, 8.0, 11.0, 2.8).seg(8.0, 11.0, 7.0, 15.0, 3.0)
    val body = Mask().ellipse(13.0, 16.5, 8.0, 3.6).poly(17.0, 14.5, 22.5, 11.5, 20.0, 18.0)
    val all = Mask().add(neck).add(body).shift(dx, dy)
    b.shade(all, 0.72)
    // its wing: folded on the back, then up, the feathers parted
    val wing = if (lift < 0.5) Mask().ellipse(15.0, 14.5, 5.0, 2.4) else {
        val w = Mask()
        val up = if (lift < 1) 1 else 0
        for ((k, p) in listOf(16 to 21, 16 to 22, 15 to 22, 15 to 21, 14 to 21, 13 to 20, 13 to 19, 12 to 18, 12 to 17).withIndex()) w.rect(p.first, 5 + k + up, p.second, 5 + k + up)
        w.cut(Mask().rect(20, 7 + up, 23, 7 + up).rect(19, 10 + up, 23, 10 + up))
        w
    }
    wing.shift(dx, dy)
    b.off(wide(wing))
    b.shade(wing, 1.0, over = true)
    b.ink(Ink.ORANGE) { for (x in 4..6) b.set(x + dx, 5 + dy, 1.0); for (x in 3..5) b.set(x + dx, 6 + dy, 0.8) }
    b.set(8 + dx, 4 + dy, 0.0)
    // the water: a dark line, then ripples running back from it
    b.ink(Ink.SKY) { for (x in 0 until Grid.N) { b.set(x, 20, 0.0); b.set(x, 21, if (Math.floorMod(x - tk(t, 90.0), 8) < 5) 0.65 else 0.15); b.put(x, 23, if (Math.floorMod(x - tk(t, 130.0), 6) < 3) 0.4 else 0.0) } }
}

private val SWAN_S = listOf(
    ".###.......",
    "o#.#....##.",
    "..##..####.",
    ".##.######.",
    ".#########.",
    "..#######..",
)

private fun swanS(b: Buf, t: Double) {
    val x0 = 7 + rnd(1.8 * sin(t / 600))
    b.ink(Ink.WHITE) { b.pix(SWAN_S, x0, 17, 0.85, 'o' to Ink.ORANGE) }
    b.ink(Ink.SKY) { for (x in 8..16) b.put(x, 23, if (Math.floorMod(x - tk(t, 110.0), 4) < 2) 0.6 else 0.2) }
}

// --- angel: a round stained-glass window: the sun goes round behind it and lights the panes by turns ---------------------------------------------------

private val PANES = intArrayOf(Ink.RED, Ink.CYAN, Ink.AMBER, Ink.GREEN, Ink.VIOLET, Ink.CYAN, Ink.ROSE, Ink.BLUE)

private fun rosette(b: Buf, t: Double) {
    val open = 13 * ease(t / 320)
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - 12.0)
        if (d > open) return@each
        val a = ((atan2(y - 12.0, x - 12.0) + 2 * PI + PI / 8) % (2 * PI)) / (PI / 4)
        val k = a.toInt() % 8
        val off = abs(a - floor(a) - 0.5) // 0 in the middle of a pane, 0.5 on the lead
        val v: Double
        val rgb: Int
        when {
            d < 2.3 -> { v = 1.0; rgb = Ink.YELLOW }
            d < 3.3 -> return@each
            d < 8.0 -> { // a petal: round at its outer end
                val half = (d * 0.39) * (if (d > 6.4) sqrt(max(0.0, 1 - ((d - 6.4) / 1.6).pow(2))) else 1.0) - 0.55
                if (off * d * PI / 4 > half) return@each
                v = 0.75; rgb = PANES[k]
            }
            d < 9.4 -> return@each
            d < 12.4 -> { val o = abs(((a * 2) % 1.0) - 0.5); if ((0.5 - o) * d * PI / 8 < 0.55) return@each; v = 0.6; rgb = PANES[(k * 2 + (if (a % 1 > 0.5) 1 else 0) + 3) % 8] }
            else -> return@each
        }
        // the light comes round
        val sun = 0.5 + 0.5 * cos(a * PI / 4 - t / 260)
        b.ink(rgb) { b.put(x, y, if (d < 2.3) 1.0 else min(1.0, v * (0.4 + 0.95 * sun * sun))) }
    }
}

private fun rosetteS(b: Buf, t: Double) { // panes round the rim light up in turn
    val n = t / 150
    for (k in 0 until 16) {
        val a = k * PI / 8 + PI / 16
        val v = 0.5 + 0.5 * cos((k - n) * PI / 4)
        b.ink(PANES[k % 8]) { Grid.each { x, y -> val d = hypot(x - 12.0, y - 12.0); if (d in 9.2..12.4) { val da = atan2(sin(atan2(y - 12.0, x - 12.0) - a), cos(atan2(y - 12.0, x - 12.0) - a)); if (abs(da) * d < 1.6) b.put(x, y, 0.2 + 0.7 * v * v) } } }
    }
    b.clearWord()
}

// --- angel: a pair of wings unfolds over the whole disc, a halo lights over them ------------------------------------------------------------------------------

/** The right wing, from the middle outwards: 'o' the strong bone, '#' the feathers, the longest on top. */
private val WING = listOf(
    "......ooo..", "....oooooo.", "...ooo####.", "..ooo######", ".ooo.......", ".oo.#######", "ooo.#######", "oo.........", "oo.#######.",
    "oo.######..", "o..........", "o.######...", "o.#####....", "...........", "..####.....", "..##.......",
)

private fun wings(b: Buf, t: Double) {
    val open = 0.35 + 0.65 * ease((t - 120) / 420)
    val beat = if (t > 650) rnd(1.2 * sin((t - 650) / 150)) else 0
    val m = Mask()
    val bone = Mask()
    Grid.each { x, y ->
        val d = rnd((abs(x - 12) - 1) / open)
        if (x == 12 || d > 10) return@each
        when (WING.getOrNull(y - 5 + (if (d > 5) beat else 0))?.get(d)) { 'o' -> bone[x, y] = true; '#' -> m[x, y] = true; else -> {} }
    }
    b.pen = Ink.WHITE
    b.shade(m, 0.6)
    for (i in bone.m.indices) if (bone.m[i]) b.set(i % Grid.N, i / Grid.N, 1.0)
    if (t > 520) {
        val h = up(t, 520.0, 160.0)
        b.ink(Ink.YELLOW) { for (x in 10..14) { b.set(x, 1, h); b.set(x, 4, h) }; for (y in 2..3) { b.set(9, y, h); b.set(15, y, h) } }
    }
}

private val WING_L = listOf("##......", "####....", ".#####..", "..#####.", "...####.", "....##..")

private fun wingsS(b: Buf, t: Double) { // the word has wings: they beat at its upper corners
    val up = tk(t, 260.0) % 2 == 0
    val rows = if (up) WING_L else listOf("........", "........", "..####..", "#######.", "######..", "..##....")
    b.ink(Ink.WHITE) { b.sprite(rows, 4, 1, 0.8); b.sprite(rows.map { it.reversed() }, 13, 1, 0.8) }
    b.ink(Ink.YELLOW) { for (x in 10..14) b.put(x, 19, 0.6 + 0.3 * sin(t / 200)); b.put(9, 20, 0.6); b.put(15, 20, 0.6); for (x in 10..14) b.put(x, 21, 0.9) }
}

// --- angel: a great feather sinks, rocking from side to side -------------------------------------------------------------------------------------------------------

private fun feather(b: Buf, t: Double) {
    val rock = sin(t / 300)
    val a = -0.75 + 0.35 * rock
    val cx = 12 + 1.6 * sin(t / 300 + 0.6)
    val cy = 12.0 - 9 * (1 - ease(t / 450)) + 0.8 * sin(t / 150)
    fun u(x: Int, y: Int) = (x - cx) * cos(a) + (y - cy) * sin(a)
    fun v(x: Int, y: Int) = -(x - cx) * sin(a) + (y - cy) * cos(a) - 0.02 * u(x, y).pow(2) + 0.6
    val vane = mask { x, y ->
        val q = u(x, y)
        val w = v(x, y)
        if (q < -7.0 || q > 11.0) return@mask false
        val half = 4.1 * (1 - ((q - 1.5) / 9.6).pow(2)).coerceAtLeast(0.0).pow(0.6)
        // slits where the barbs part
        val slit = (w > 1.2 && abs(q + w * 0.8 - 1.0) < 0.55) || (w < -1.2 && abs(q - w * 0.8 - 6.0) < 0.55) || (w < -1.2 && abs(q - w * 0.8 + 1.5) < 0.55)
        abs(w) <= half && !slit
    }
    b.ink(Ink.WHITE) { b.shade(vane, 0.6) }
    b.ink(Ink.CREAM) { Grid.each { x, y -> if (abs(v(x, y)) < 0.55 && u(x, y) in -11.5..9.5) b.set(x, y, 1.0) } }
}

private fun featherS(b: Buf, t: Double) { // little feathers sink past the word
    for (k in 0..2) {
        val q = (t / 1500 + k * 0.37) % 1.0
        val y = (if (k == 1) 17 else 0) + q * 6
        val x = intArrayOf(8, 12, 17)[k] + 1.6 * sin(q * 9 + k)
        val d = if (cos(q * 9 + k) > 0) 1 else -1
        val v = min(1.0, 5 * min(q, 1 - q) + 0.25)
        b.ink(Ink.WHITE) { for ((i, j) in listOf(0 to 0, 1 to 0, 1 to -1, 2 to -1, 2 to 0, 3 to -1)) b.put(rnd(x) + d * (i - 1), rnd(y) + j + 1, v * 0.9); b.put(rnd(x) - d * 2, rnd(y) + 2, v * 0.6) }
    }
    b.clearWord()
}

// --- angel: the gates of heaven swing open on the clouds, light pours out ----------------------------------------------------------------------------------------------

private fun gates(b: Buf, t: Double) {
    val open = ease((t - 420) / 600)
    val s = ease(t / 160)
    fun top(x: Int) = 9.0 - 5.0 * sqrt(max(0.0, 1 - ((x - 12) / 7.5).pow(2)))
    // the light behind, widening
    val half = 6.4 * open
    if (open > 0) Grid.each { x, y -> if (abs(x - 12) <= half && y >= top(x) && y <= 19) b.ink(if (y < 10) Ink.WHITE else Ink.YELLOW) { b.put(x, y, if (sin(atan2(y - 19.5, x - 12.0) * 14 + PI / 2 + t / 260) > -0.1) 1.0 else 0.3) } }
    // the leaves: bars that fold back towards the posts
    b.pen = Ink.AMBER
    for (sg in intArrayOf(-1, 1)) for (k in 0..3) {
        val x = 12 + sg * rnd((7 - k * 2) * (1 - open) + 7.0 * open)
        if (open < 0.9 && (k > 0 || open < 0.1)) {
            b.off(Mask().rect(x, rnd(top(x)), x, 19))
            for (y in rnd(top(x))..rnd(19 * s)) b.set(x, y, if (y == 12 || y == 13) 1.0 else 0.75)
        }
    }
    if (open < 0.05) for (x in 5..19) b.set(x, 12, 0.6)
    for (x in 5..19) { b.set(x, rnd(top(x)), 0.95); if (open > 0) b.set(x, rnd(top(x)) + 1, 0.0) }
    // two posts with balls on them
    for (x0 in intArrayOf(2, 20)) {
        val post = Mask().rect(x0, 8, x0 + 2, 20)
        b.off(wide(post))
        b.ink(Ink.SILVER) { b.shade(post, 0.75, over = true) }
        b.ink(Ink.YELLOW) { b.shade(Mask().circle(x0 + 1.0, 6.0, 1.5), 0.95, over = true) }
    }
    val cloud = Mask()
    for ((x, r) in listOf(2 to 2.6, 7 to 3.2, 12 to 2.7, 17 to 3.3, 22 to 2.6)) cloud.circle(x + 0.5 * sin(t / 400 + x), 21.8, r)
    cloud.rect(0, 22, 24, 24)
    b.off(wide(cloud))
    b.ink(Ink.WHITE) { b.shade(cloud, 0.7, over = true) }
    if (open > 0.7) b.ink(Ink.YELLOW) { for ((i, p) in listOf(12 to 1, 7 to 2, 17 to 2).withIndex()) b.put(p.first, p.second, 0.5 + 0.5 * sin(t / 90 + i * 2)) }
}

private fun gatesS(b: Buf, t: Double) { // the word stands between two clouds, light falls from a gap over it
    val w = 2 + 3 * (0.5 - 0.5 * cos(t / 450))
    b.ink(Ink.YELLOW) { for (y in 1..7) for (x in 0 until 25) if (abs(x - 12) <= w * (0.5 + y * 0.1)) b.put(x, y, 0.85 - y * 0.07) }
    b.ink(Ink.WHITE) { for (sg in intArrayOf(-1, 1)) b.disc(12 + sg * (w + 3.0), 3.0, 2.2, 0.6) }
    b.ink(Ink.AMBER) { for (x in 7..17 step 2) for (y in 18..22) b.put(x, y, if (y == 20) 0.9 else 0.5) }
}

// --- angel: a white chapel: the windows light one by one, then the door, and the cross shines -------------------------------------------------

private fun chapel(b: Buf, t: Double) {
    val show = rnd(24 * (1 - ease(t / 260))) // it rises from the ground
    val tower = Mask().rect(9, 12, 15, 22)
    val naves = Mask().rect(3, 16, 7, 22).rect(17, 16, 21, 22)
    val roofs = Mask()
    for (k in 0..4) roofs.rect(12 - k, 6 + k, 12 + k, 6 + k)
    for (k in 0..3) { roofs.rect(7 - k - (if (k == 3) 1 else 0), 11 + k, 7, 11 + k); roofs.rect(17, 11 + k, 17 + k + (if (k == 3) 1 else 0), 11 + k) }
    val door = Mask().rect(11, 18, 13, 22)
    val panes = listOf(Mask().rect(5, 18, 5, 20), Mask().rect(19, 18, 19, 20), Mask().rect(12, 13, 12, 15).rect(11, 14, 13, 14))
    val holes = Mask().add(door)
    for (p in panes) holes.add(p)
    tower.cut(holes); naves.cut(holes)
    val h = Buf()
    h.ink(Ink.CREAM) { h.shade(tower, 0.45, holes); h.shade(naves, 0.36, holes) }
    h.ink(Ink.SKY) { h.shade(roofs, 0.9) }
    val shine = t > 1150
    h.ink(Ink.YELLOW) {
        for (y in 0..4) h.set(12, y, 1.0)
        for (x in 10..14) h.set(x, 2, 1.0)
        for ((k, p) in panes.withIndex()) { val v = up(t, 450.0 + k * 170, 60.0); for (i in p.m.indices) if (p.m[i]) h.set(i % Grid.N, i / Grid.N, v) }
        val v = up(t, 980.0, 120.0)
        for (i in door.m.indices) if (door.m[i]) h.set(i % Grid.N, i / Grid.N, v)
    }
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) { val i = y * Grid.N + x; if (y + show < Grid.N && h.a[i] > 0) b.ink(h.c[i]) { b.put(x, y + show, h.a[i].toDouble()) } }
    // rays from the cross, to both sides
    if (shine) b.ink(Ink.YELLOW) { val q = ((t - 1150) % 420) / 420; for (sg in intArrayOf(-1, 1)) for ((x, y) in listOf(5 to 5, 5 to 2, 6 to 6, 6 to 1)) b.put(12 + sg * x, y, 0.9 * (1 - q * 0.8)) }
}

private val CHAPEL_S = listOf(".....#.....", "....###....", ".....#.....", "....ooo....", "...ooooo...", ".o.##.##.o.", "##.#...#.##", "##.#...#.##")

private fun chapelS(b: Buf, t: Double) {
    b.ink(Ink.CREAM) { b.pix(CHAPEL_S, 7, 0, 0.8, 'o' to Ink.SKY) }
    val v = 0.5 + 0.5 * sin(t / 220)
    b.ink(Ink.YELLOW) { for (y in 6..7) b.set(12, y, v); for (sg in intArrayOf(-1, 1)) { b.put(12 + sg * 4, 1, v); b.put(12 + sg * 5, 3, v * 0.7) } }
}
