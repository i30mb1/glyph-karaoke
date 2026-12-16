package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/** Looks of cats, dogs, windows, coffee, autumn and smoke (16.12.2026). */
internal val CAT_COFFEE_LOOKS: List<Look> = listOf(
    Look(Pic.CAT, 2, "игра* клуб* нит* котен* play* yarn wool kitten*", ::woolS, ::wool),
    Look(Pic.CAT, 3, "удач* счаст* деньг* богат* luck* happy money rich", ::luckyCatS, ::luckyCat),
    Look(Pic.CAT, 4, "стол* упал* урон* разб* стакан* table fall* drop* glass", ::glassCatS, ::glassCat),
    Look(Pic.CAT, 5, "лов* догон* охот* прыг* точк* chas* catch* hunt* jump*", ::laserCatS, ::laserCat),
    Look(Pic.DOG, 2, "мокр* дожд* вод* купа* wet rain water shake*", ::shakeS, ::shake),
    Look(Pic.DOG, 3, "будк* дом* двор* сторож* цеп* home house yard guard*", ::kennelS, ::kennel),
    Look(Pic.DOG, 4, "машин* ветер ветр* дорог* едем* car wind road ride* drive*", ::carDogS, ::carDog),
    Look(Pic.DOG, 5, "кост* коп* земл* ищ* bone* dig* ground find*", ::diggerS, ::digger),
    Look(Pic.WINDOW, 2, "башн* кос* волос* принцес* ждет жду tower hair princess* wait*", ::plaitS, ::plait),
    Look(Pic.WINDOW, 3, "смотр* глаз* сосед* след* тайн* look* watch* eyes secret* spy*", ::blindsS, ::blinds),
    Look(Pic.WINDOW, 4, "мыть мою чист* высот* этаж* clean* wash* high floor*", ::cleanerS, ::cleaner),
    Look(Pic.WINDOW, 5, "утр* цвет* откр* весн* солнц* morning flower* open* spring sun*", ::shuttersOpenS, ::shuttersOpen),
    Look(Pic.COFFEE, 2, "утр* варю вари* кухн* плит* morning kitchen brew* stove", ::mokaS, ::moka),
    Look(Pic.COFFEE, 3, "молок* сердц* любл* любов* пенк* milk heart* love* foam latte*", ::latteS, ::latte),
    Look(Pic.COFFEE, 4, "чай чаю чая самовар* гост* бабушк* tea guest* grandma*", ::samovarS, ::samovar),
    Look(Pic.COFFEE, 5, "зерн* зерен мел* крут* верт* bean* grind* turn* spin*", ::millS, ::mill),
    Look(Pic.AUTUMN, 2, "белк* орех* желуд* парк* дерев* squirrel* nut nuts park tree*", ::squirrelS, ::squirrel),
    Look(Pic.AUTUMN, 3, "лист* желт* двор* ветер ветр* leaf leaves yellow wind yard", ::rakeS, ::rake),
    Look(Pic.AUTUMN, 4, "пол* урож* золот* спел* field* harvest* gold* ripe farm*", ::cornS, ::corn),
    Look(Pic.AUTUMN, 5, "птиц* улет* юг неб* журавл* bird* fly* south sky away", ::geeseS, ::geese),
    Look(Pic.SMOKE, 2, "завод* город* труб* работ* factory city work* town industr*", ::factoryS, ::factory),
    Look(Pic.SMOKE, 3, "поезд* паровоз* вокзал* дорог* train* station rail* road*", ::locoS, ::loco),
    Look(Pic.SMOKE, 4, "кальян* вечер* друз* hookah shisha evening friend* bubbl*", ::hookahS, ::hookah),
    Look(Pic.SMOKE, 5, "сигнал* знак* ответ* далек* костр* signal* sign* answer* far", ::signalsS, ::signals),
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

/** Every cell of [m] set to [v]. */
private fun Buf.flat(m: Mask, rgb: Int, v: Double) = ink(rgb) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, v) }

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

/** A sprite whose letters are paints (ink and brightness): '.' is nothing, '0' dark. */
private fun Buf.pix(rows: List<String>, x0: Int, y0: Int, vararg paints: Pair<Char, Pair<Int, Double>>) {
    for ((r, row) in rows.withIndex()) for ((k, ch) in row.withIndex()) when (ch) {
        '.' -> {}
        '0' -> set(x0 + k, y0 + r, 0.0)
        else -> { val p = paints.first { it.first == ch }.second; ink(p.first) { set(x0 + k, y0 + r, p.second) } }
    }
}

/** A cat's head with ears from the front. */
private fun catHead(cx: Double, cy: Double, rx: Double, ry: Double) = mask { x, y -> ((x - cx) / rx).pow(2) + ((y - cy) / ry).pow(2) <= 1 }
    .poly(cx - rx, cy - 0.5, cx - rx + 0.2, cy - ry - 3.2, cx - 1.2, cy - ry + 0.8).poly(cx + rx, cy - 0.5, cx + rx - 0.2, cy - ry - 3.2, cx + 1.2, cy - ry + 0.8)

// --- cat: a ball of wool, patted once, patted twice, and it lands on the cat's own head ------------------------------------------

/** A ball of wool wound two ways, rolled by [a]. */
private fun Buf.ball(cx: Double, cy: Double, r: Double, a: Double) {
    val m = Mask().circle(cx, cy, r)
    off(wide(m))
    ink(Ink.ROSE) {
        for (y in 0 until 25) for (x in 0 until 25) if (m[x, y]) {
            val u = (x - cx) * cos(a) + (y - cy) * sin(a)
            val v = -(x - cx) * sin(a) + (y - cy) * cos(a)
            // winds of thread: arcs about one side, and arcs about the other where the first end
            val d = hypot(u + r, v + r * 0.6)
            val dark = if (d < r * 1.75) d % 2.6 < 1.0 else hypot(u - r * 1.2, v + r * 0.9) % 2.6 < 1.0
            set(x, y, if (dark) 0.3 else 1.0)
        }
    }
}

private fun wool(b: Buf, t: Double) {
    val pat = (t in 330.0..450.0) || (t in 740.0..860.0)
    val fly = up(t, 800.0, 380.0)
    val on = t >= 1180
    val squash = if (t in 1180.0..1270.0) 1 else 0
    val bx = if (t < 450) 19.0 else if (t < 800) 19 + 2.5 * sin((t - 450) / 350 * PI) else 19 - 8.0 * fly
    val by = if (t < 800) 18.0 else 18 - 14.8 * fly - 2 * sin(fly * PI) + squash
    val hx = 11.0
    val hy = 12.0 + squash
    // the thread on the floor
    b.ink(Ink.ROSE) { for (x in 2..23) b.put(x, 22, if (x < bx || t > 800) 0.5 else 0.0); if (t > 900) b.soft(21.0, 21.0, bx + 3, by + 2, 0.5) }
    // the tail is up and sways, the rump is high, the chest is low
    val sw = 1.6 * sin(t / 150)
    b.ink(Ink.ORANGE) { b.shade(Mask().seg(2.5, 12.0, 2.0 + sw * 0.4, 7.0, 1.9).seg(2.0 + sw * 0.4, 7.0, 3.4 + sw, 3.2, 1.9), 0.75) }
    val body = Mask().ellipse(5.8, 13.5, 4.8, 4.6).rect(2, 15, 4, 21).rect(7, 16, 9, 21)
    b.ink(Ink.ORANGE) { b.shade(body, 0.55) }
    val px = if (pat) bx - 3.5 else 14.5
    b.front(Mask().rect(8, 17, 10, 21), Ink.ORANGE, 0.6)
    b.front(Mask().seg(12.5, 19.0, px, 19.0, 2.6), Ink.CREAM, 0.95)
    val look = if (fly > 0.2) -1 else 0
    val holes = Mask().rect(8, rnd(hy) - 1 + look, 9, rnd(hy) + look).rect(13, rnd(hy) - 1 + look, 14, rnd(hy) + look).cells(11, rnd(hy) + 2, 10, rnd(hy) + 3, 12, rnd(hy) + 3)
    b.front(catHead(hx, hy, 5.5, 4.4), Ink.ORANGE, 0.75, holes)
    b.ball(if (on) 11.0 else bx, by, 4.2, (if (t < 450) 0.3 else if (t < 800) 0.3 + sin((t - 450) / 350 * PI) else 0.3 - fly * 5))
}

private fun woolS(b: Buf, t: Double) { // a ball of wool rolls to and fro under the word, its thread behind
    val x = 12 + 5.5 * sin(t / 420)
    b.ink(Ink.ROSE) { for (k in 4..rnd(x)) b.put(k, 23, 0.6) }
    b.ball(x, 20.4, 3.0, x / 3.0)
}

// --- cat: the lucky cat with its coin, the paw waves ------------------------------------------------------------------------------

private fun luckyCat(b: Buf, t: Double) {
    val dy = rnd(16 * (1 - ease(up(t, 0.0, 220.0))))
    val q = 0.5 - 0.5 * cos((t - 200) / 250 * PI) // the paw: 0 up, 1 bent
    // the body with a coin on the belly
    b.ink(Ink.WHITE) { b.shade(Mask().ellipse(10.5, 19.0 + dy, 8.0, 6.2), 0.5) }
    // the arm goes up past the head
    val py = 5.5 + dy + (if (t > 200) 4.2 * q else 0.0)
    b.front(Mask().seg(17.0, 18.0 + dy, 20.0, 12.0 + dy, 3.6).seg(20.0, 12.0 + dy, 20.0, py, 3.6).circle(20.0, py, 2.5), Ink.WHITE, 0.85)
    b.ink(Ink.ROSE) { b.set(19, rnd(py), 0.25); b.set(20, rnd(py) - 1, 0.25); b.set(21, rnd(py), 0.25) }
    val holes = Mask()
    for (c in intArrayOf(7, 13)) holes.cells(c - 1, 8 + dy, c, 7 + dy, c + 1, 8 + dy) // the eyes, shut with joy
    holes.cells(10, 10 + dy, 9, 11 + dy, 11, 11 + dy)
    b.front(catHead(10.0, 8.5 + dy, 7.2, 5.0), Ink.WHITE, 0.85, holes)
    b.ink(Ink.RED) { for (s in intArrayOf(-1, 1)) { b.set(10 + s * 5, 3 + dy, 0.4); b.set(10 + s * 5, 4 + dy, 0.4) } }
    b.ink(Ink.RED) { for (x in 4..16) b.set(x, 14 + dy, 0.55) }
    val coin = Mask().ellipse(9.5, 19.0 + dy, 3.6, 4.4)
    val glint = rnd((t - 600) / 45) - 4
    b.off(wide(coin))
    b.ink(Ink.YELLOW) {
        b.shade(coin, 0.95, over = true)
        for (y in 17..21) b.set(9, y + dy, 0.0)
        for (y in intArrayOf(17, 21)) for (x in 8..11) b.set(x, y + dy, 0.0)
        b.set(11, 19 + dy, 0.0); b.set(10, 19 + dy, 0.0)
    }
    if (t > 600) b.ink(Ink.WHITE) { Grid.each { x, y -> if (coin[x, y] && abs(x - y + dy + 16 - glint) < 2) b.set(x, y, 1.0) } }
}

private fun luckyCatS(b: Buf, t: Double) { // a paw waves over the word, coins turn under it
    val d = rnd(1.2 - 1.2 * cos(t / 200))
    b.ink(Ink.WHITE) {
        b.sprite(listOf(".##.##.", "###.###", "#######", ".#####."), 9, d, 0.95)
        for (y in d + 4..7) for (x in 10..14) b.put(x, y, 0.6)
    }
    b.ink(Ink.ROSE) { b.set(12, d + 2, 0.2) }
    for (i in 0..2) { val w = rnd(abs(cos(t / 220 + i)) * 2); b.ink(Ink.YELLOW) { for (y in 18..22) for (x in -w..w) if (!(abs(x) == 2 && (y == 18 || y == 22))) b.put(6 + i * 6 + x, y, if (x == 0 && w > 0 && y in 19..21) 0.3 else 1.0) } }
}

// --- cat: it looks at us and pushes the glass off the table -------------------------------------------------------------------------

private fun glassCat(b: Buf, t: Double) {
    val push = ease(up(t, 350.0, 170.0)) * 1.2 + ease(up(t, 620.0, 200.0)) * 2.6
    val q = up(t, 800.0, 330.0)
    val crash = up(t, 1130.0, 450.0)
    b.ink(Ink.BROWN) { for (x in 0..17) { b.put(x, 17, 1.0); b.put(x, 18, 0.45) }; for (y in 19..24) { b.put(13, y, 0.6); b.put(14, y, 0.35) } }
    // the cat sits on the table, its tail hangs over the edge and twitches
    val sw = sin(t / 140)
    b.ink(Ink.ORANGE) {
        b.shade(Mask().rect(3, 12, 12, 16), 0.4)
        for (i in 0..3) { val x = 6.0 + sw * i * 0.5; b.dot(x, 19.0 + i, 0.9); b.dot(x + 1, 19.0 + i, 0.6) }
    }
    val paw = 12.0 + push * (1 - up(t, 900.0, 250.0))
    b.front(Mask().seg(9.0, 14.5, paw, 14.5, 2.6), Ink.CREAM, 0.95)
    // it looks at the glass, then at us, and narrows its eyes
    val look = if (t in 350.0..1130.0) 1 else 0
    val shut = t > 1330
    val holes = Mask().cells(8 + look, 10)
    for (x in intArrayOf(5, 10)) { holes.rect(x + look, 8, x + 1 + look, 8); if (!shut) holes.rect(x + look, 7, x + 1 + look, 7) }
    val head = mask { x, y -> ((x - 8) / 5.6).pow(2) + ((y - 8) / 4.2).pow(2) <= 1 }.cells(4, 2, 4, 3, 5, 3, 4, 4, 5, 4, 6, 4, 12, 2, 12, 3, 11, 3, 12, 4, 11, 4, 10, 4, 3, 5, 4, 5, 13, 5, 12, 5)
    b.front(head, Ink.ORANGE, 0.75, holes)
    b.ink(Ink.CREAM) { b.set(7 + look, 11, 0.0); b.set(9 + look, 11, 0.0) }
    // the glass slides, tips over the edge and falls
    if (crash <= 0) {
        val gx = 16.0 + push * 0.9 + 1.2 * q
        val gy = 13.0 + 8.5 * q * q
        val a = 1.3 * q
        val glass = turned(gx, gy, a) { u, v -> v in -3.5..3.5 && abs(u) <= 2.5 }
        b.off(wide(glass))
        b.flat(glass, Ink.ICE, 1.0)
        b.flat(turned(gx, gy, a) { u, v -> v in -4.0..2.5 && abs(u) <= 1.5 }, Ink.CYAN, 0.1)
        b.flat(turned(gx, gy, a) { u, v -> v in -0.5..2.5 && abs(u) <= 1.5 }, Ink.CYAN, 0.4)
    } else b.ink(Ink.ICE) {
        // three shards leap up, the bottom of it stays
        for ((i, vx) in doubleArrayOf(-2.5, 0.5, 3.0).withIndex()) b.disc(19 + vx * crash, 21 - (22 + 6 * (i % 2)) * crash * (1 - crash), 0.9, 1.0)
        for (x in 17..20) b.put(x, 21, 1.0); for (x in 16..20) b.put(x, 22, 0.5)
    }
}

private fun glassCatS(b: Buf, t: Double) { // a paw pokes a glass over the word
    val u = t % 1300
    val p = rnd(5 * ease(up(u, 200.0, 700.0)) * (1 - up(u, 1050.0, 200.0)))
    b.ink(Ink.ORANGE) { for (y in 4..6) for (x in 5..8 + p) b.put(x, y, if (x > 6 + p) 0.0 else 0.6); for (y in 4..6) for (x in 7 + p..9 + p) b.set(x, y, if (x == 9 + p && y == 5) 0.6 else 1.0) }
    b.ink(Ink.ICE) { for (y in 2..6) { b.put(11 + p, y, 1.0); b.put(15 + p, y, 1.0) }; for (x in 11..15) b.put(x + p, 6, 1.0) }
    b.ink(Ink.CYAN) { for (y in 4..5) for (x in 12..14) b.put(x + p, y, 0.4) }
    b.ink(Ink.BROWN) { for (x in 2..19) b.put(x, 7, 0.6) }
}

// --- cat: it stalks the red dot, leaps, and the dot is already on its tail ----------------------------------------------------------------

private val CAT_LOW = listOf(
    ".oo................",
    "oo...........o...o.",
    "o............oo.oo.",
    "oo...oooo....ooooo.",
    ".oooooooooo.ooo0o0o",
    "..ooooooooooooooooo",
    "..oooooooooooooowo.",
    "..ooooooooooooooo..",
    "..oooo....ooooo....",
    "..ww.ww...www.www..",
)
private val CAT_LEAP = listOf(
    "..............o...o.",
    "oo............oo.oo.",
    ".ooo..........ooooo.",
    "...ooooooooo.ooo0o0o",
    "....oooooooooooooooo",
    "...ooooooooooooooow.",
    "..ooooooo..ooooooo..",
    ".ooo.oo......ooo.ooo",
    "oo..oo.........ww..w",
    "w..ww..........w....",
)

private fun laserCat(b: Buf, t: Double) {
    val leap = up(t, 620.0, 330.0)
    val land = t >= 950
    val back = t >= 1120
    val dx = if (t < 620) 20 + 1.6 * sin(t / 70) else if (!back) 20.5 else 18.5
    val dy = if (t < 620) 6 + 1.2 * cos(t / 90) else if (!back) 6 + 14.0 * ease(up(t, 560.0, 120.0)) else 6.5 + 0.7 * sin(t / 60)
    b.ink(Ink.BROWN) { for (x in 1..23) b.put(x, 22, 0.35) }
    val wig = if (t in 300.0..620.0 && tk(t, 70.0) % 2 == 0) 1 else 0
    val rows = if (leap > 0 && !land) CAT_LEAP else CAT_LOW
    val x0 = (if (leap > 0) rnd(1 + 3 * leap) else 1)
    val y0 = if (land) 12 else if (leap > 0) rnd(12 - 6 * sin(leap * PI)) else 12
    // turned round to the dot on its own tail
    fun cells(ch: String) = mask { x, y -> val r = y - y0; val k = (x - x0).let { if (back) 18 - it else it } - (if (r < 5 && x - x0 < 11) wig else 0); (rows.getOrNull(r)?.getOrNull(k) ?: '.') in ch }
    b.ink(Ink.ORANGE) { b.shade(cells("ow"), 0.68, cells("0")) }
    b.flat(cells("w"), Ink.CREAM, 1.0)
    b.ink(Ink.RED) { b.disc(dx, dy, 1.9, 1.0) }
}

private fun laserCatS(b: Buf, t: Double) { // the dot darts over the word, two paws slap under it and miss
    val k = tk(t, 330.0)
    val x = 5 + rnd(14 * hash(k))
    b.ink(Ink.RED) { b.disc(x.toDouble(), 4.0, 1.7, 1.0) }
    val px = 5 + rnd(14 * hash(k - 1))
    val down = if (t % 330 < 110) 1 else 0
    b.ink(Ink.ORANGE) { b.sprite(listOf(".##.##.", "#######", "#######", ".#####.", ".#####."), px - 3, 18 + down, 0.85) }
}

/** A dog's face from the front, without its ears. */
private val DOG_FACE = listOf(
    "..ooooooo..",
    ".ooooooooo.",
    "ooooooooooo",
    "oo00ooo00oo",
    "oo00ooo00oo",
    "ooowwwwwooo",
    ".oww000wwo.",
    ".owww0wwwo.",
    "..wwwwwww..",
    "...wwwww...",
)

/** The dog's face about ([cx], [cy]), turned by [a]: its coat [rgb] at [v], the muzzle white. */
private fun Buf.dogFace(cx: Double, cy: Double, rgb: Int, v: Double, a: Double = 0.0, shut: Boolean = false) {
    for (y in 0 until 25) for (x in 0 until 25) {
        val k = rnd((x - cx) * cos(a) + (y - cy) * sin(a)) + 5
        val r = rnd(-(x - cx) * sin(a) + (y - cy) * cos(a) + 0.01) + 5
        val ch = DOG_FACE.getOrNull(r)?.getOrNull(k) ?: '.'
        if (ch == '.') continue
        if (ch == '0' && r > 5 || r == 4 && (ch == '0' || shut && (k in 1..3 || k in 7..9)) || ch == '0' && !shut) set(x, y, if (!shut && r == 3 && (k == 2 || k == 7)) 1.0 else 0.0)
        else if (ch == 'w') ink(Ink.CREAM) { set(x, y, 1.0) }
        else ink(rgb) { set(x, y, if (r == 0) v * 1.35 else if (k > 8) v * 0.85 else v) }
    }
}

// --- dog: wet through, it shakes itself, and is a ball of fluff -------------------------------------------------------------------------

private fun shake(b: Buf, t: Double) {
    val on = t in 350.0..1100.0
    val dry = t >= 1100
    val k = if (on) (if (tk(t - 350, 90.0) % 2 == 0) -1 else 1) else 0
    val a = k * 0.4
    // water flies off it in arcs
    if (t in 350.0..1350.0) b.ink(Ink.CYAN) {
        for (i in 0..7) {
            val u = ((t - 350) / 420 + i * 0.37) % 1.0
            val r = 8.5 + 4.5 * u
            val g = 0.25 + (i / 2) * 0.38
            val s = if (i % 2 == 0) 1 else -1
            if (t - 350 > u * 420 && t - u * 420 < 1100) b.disc(12 + s * r * cos(g), 9 - r * sin(g) + 4 * u * u, 0.8, 1 - 0.5 * u)
        }
    }
    // the body on two front legs; dry, it is a ball of fluff
    val body = if (dry) Mask().ellipse(12.0, 19.5, 7.5, 5.0) else Mask().poly(7.6, 14.0, 16.4, 14.0, 17.0, 24.5, 7.0, 24.5)
    if (dry) for (i in 0..5) for (s in intArrayOf(-1, 1)) body.circle(12 + s * 7.6, 16.5 + i * 1.6, if (i % 2 == 0) 1.6 else 0.6)
    b.ink(Ink.BROWN) { b.shade(body.shift(-k, 0).cut(Mask().rect(12, 20, 12, 24)), 0.35) }
    b.off(mask { x, y -> hypot(x - 12.0, y - 9.0) < 7 })
    b.dogFace(12.0, 9.0, Ink.BROWN, 0.5, a, on)
    if (dry) b.ink(Ink.BROWN) { for (i in 0..4) b.disc(7.8 + i * 2.1, 3.6 - (if (i % 2 == 0) 0.0 else 1.2) + abs(i - 2) * 0.4, 1.0, 0.7) }
    // long pale ears: they hang, whip round the head, then stand out
    for (s in intArrayOf(-1, 1)) {
        val g = if (on) (if (k == s) 1.2 else -0.55) else if (dry) 0.75 else 1.4
        val ex = 12 + s * 7.2 * cos(a) + 2.5 * sin(a)
        val ey = 9 + s * 7.2 * sin(a) - 2.5 * cos(a)
        val ear = Mask().seg(ex, ey, ex + s * 3.6 * cos(g), ey + 6.5 * sin(g), if (dry) 3.8 else 3.0)
        b.ink(Ink.ORANGE) { b.shade(ear, 0.85, over = true) }
    }
    if (dry) b.ink(Ink.ROSE) { for (y in 14..16) for (x in 11..13) if (y < 16 || x == 12) b.set(x, y, 0.8); b.set(10, 14, 0.0); b.set(14, 14, 0.0) }
}

private fun shakeS(b: Buf, t: Double) { // a dog's head shakes over the word, its ears fly
    val k = if (t % 1300 < 800) intArrayOf(0, 1, 2, 1)[tk(t, 70.0) % 4] else 1
    val ears = listOf(listOf(5 to 5, 5 to 6, 6 to 4, 18 to 1, 19 to 1, 17 to 2, 6 to 5, 18 to 2), listOf(7 to 3, 6 to 4, 6 to 5, 7 to 4, 17 to 3, 18 to 4, 18 to 5, 17 to 4), listOf(6 to 1, 5 to 1, 7 to 2, 6 to 2, 19 to 5, 19 to 6, 18 to 4, 18 to 5))[k]
    b.ink(Ink.BROWN) {
        for ((x, y) in ears) b.put(x, y, 1.0)
        b.sprite(listOf("..#####..", ".#######.", "#########", "#########", ".#######.", "..#####.."), 8, 1, 0.6)
    }
    b.set(10, 3, 0.0); b.set(14, 3, 0.0)
    b.ink(Ink.CREAM) { for (x in 10..14) for (y in 5..6) b.set(x, y, 0.95) }
    b.set(12, 5, 0.0); b.set(11, 5, 0.0); b.set(13, 5, 0.0)
    if (t % 1300 < 900) b.ink(Ink.CYAN) { for (i in 0..1) { val u = ((t + i * 200) % 400) / 400; for (s in intArrayOf(-1, 1)) b.dot(12 + s * (4 + 6 * u), 19 + i * 2.0 + 1.5 * u, 1 - 0.6 * u) } }
}

// --- dog: eyes in the dark of a kennel, out comes the dog, barks, and the roof hops ---------------------------------------------------------

private fun kennel(b: Buf, t: Double) {
    val bark = t in 850.0..960.0 || t in 1080.0..1190.0
    val hop = if (bark) 1 else 0
    val out = ease(up(t, 330.0, 260.0))
    // plank walls
    b.ink(Ink.BROWN) { for (y in 11..23) for (x in 3..21) b.put(x, y, if ((y - 11) % 4 == 3) 0.1 else 0.45) }
    val door = mask { x, y -> y in 10..23 && (hypot(x - 12.0, y - 16.5) <= 7.2 || y > 16 && abs(x - 12) <= 7) }
    b.off(door)
    // the roof: two thick slopes
    val roof = mask { x, y -> val d = y + hop - 2 - abs(x - 12) * 0.85; d in -0.5..3.6 && y < 14 }
    b.off(wide(roof))
    b.ink(Ink.RED) { b.shade(roof, 0.8, over = true) }
    if (t < 330) { if (t > 60) b.ink(Ink.YELLOW) { for (x in intArrayOf(9, 14)) for (d in 0..1) for (e in 0..1) b.set(x + d, 16 + e, 1.0) }; return }
    // the head comes out
    val y = 17 - rnd(0.6 * out) - hop + (if (out < 0.5) 1 else 0)
    b.dogFace(12.0, y.toDouble(), Ink.ORANGE, if (out < 0.5) 0.3 else 0.6)
    for (s in intArrayOf(-1, 1)) b.ink(Ink.BROWN) { b.shade(Mask().seg(12 + s * 6.5, y - 3.5, 12 + s * 7.2, y + 1.0 - hop * 3, 1.5), 0.95, over = true) }
    if (bark) { for (x in 10..14) b.set(x, y + 3, 0.0); for (x in 11..13) b.set(x, y + 4, 0.0); b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { b.line(12 + s * 9, 15, 12 + s * 11, 14, 1.0); b.line(12 + s * 9, 18, 12 + s * 11, 19, 1.0) } } }
    // paws on the sill
    if (out > 0.8) for (s in intArrayOf(-1, 1)) { val x = 12 + s * 4; b.front(Mask().rect(x - 1, 22, x + 1, 23), Ink.CREAM, 0.95) }
}

private fun kennelS(b: Buf, t: Double) { // a kennel under the word, its dog peeps out and hides
    val u = t % 1500
    b.ink(Ink.RED) { for (k in 0..3) { b.put(12 - k * 2, 17 + k, 1.0); b.put(11 - k * 2, 17 + k, 1.0); b.put(12 + k * 2, 17 + k, 1.0); b.put(13 + k * 2, 17 + k, 1.0) } }
    b.ink(Ink.BROWN) { for (y in 20..23) { b.put(7, y, 0.5); b.put(8, y, 0.5); b.put(16, y, 0.5); b.put(17, y, 0.5) } }
    if (u < 400 || u > 1200) b.ink(Ink.YELLOW) { if (u % 300 > 60) { b.set(11, 21, 1.0); b.set(13, 21, 1.0) } }
    else b.ink(Ink.CREAM) { for (y in 19..23) for (x in 10..14) if (!((x == 10 || x == 14) && (y == 19 || y == 23))) b.set(x, y, 0.95); b.set(11, 20, 0.0); b.set(13, 20, 0.0); b.set(12, 22, 0.0) }
}

// --- dog: its head out of the window of a car, ears and tongue in the wind --------------------------------------------------------------------

/** The dog's head and neck from the side, its nose to the wind: o the coat, w the jaw, N the nose. */
private val DOG_SIDE = listOf(
    "....ooooooo.......",
    "...oooooooooo.....",
    "..ooooooooooo.....",
    "..oooooo00oooo....",
    "..oooooo00ooooNNN.",
    "..ooooooooooooNNNN",
    "..oooooooooooooNNN",
    "..oooooooooooooooo",
    "..ooooooo00000000.",
    "...ooooooowwww....",
    "...oooooooowww....",
    "..oooooooo........",
    "..oooooooo........",
    ".oooooooo.........",
    "ooooooooo.........",
)

private fun carDog(b: Buf, t: Double) {
    val bump = if (t in 780.0..900.0) -1 else if (t in 900.0..970.0) 1 else 0
    val f = t / 75
    // the wind goes by in short streaks
    b.ink(Ink.SKY) { for ((i, y) in intArrayOf(12, 15).withIndex()) { val x = 4 - rnd((t / 45 + i * 3) % 6); for (d in 0..3) b.put(x + d, y, 0.55) } }
    // the head, light from above
    val x0 = 6
    val y0 = 3 + bump
    fun cells(ch: String) = mask { x, y -> (DOG_SIDE.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') in ch }
    b.off(wide(cells("owN0")))
    b.ink(Ink.ORANGE) { b.shade(cells("ow"), 0.6, cells("0N"), over = true) }
    b.flat(cells("w"), Ink.CREAM, 0.45)
    b.flat(cells("N"), Ink.WHITE, 1.0)
    if (t > 780) { b.ink(Ink.ORANGE) { for (x in 8..9) b.set(x0 + x, y0 + 3, 0.6) }; b.set(x0 + 7, y0 + 4, 0.0); b.set(x0 + 10, y0 + 4, 0.0) } // the eye shuts with joy
    // the tongue hangs out and flaps back
    val tongue = Mask()
    for (k in 0..8) tongue.circle(x0 + 15.2 - k * 0.5 + 0.9 * sin(k * 0.4 - f) * k / 8, y0 + 9.6 + k * 0.5, 1.3)
    b.off(wide(tongue).cut(mask { x, y -> y < y0 + 9 || y < y0 + 11 && x < x0 + 14 }))
    tongue.cut(mask { x, y -> y < y0 + 11 && x < x0 + 14 })
    b.flat(tongue, Ink.ROSE, 1.0)
    // the one long ear streams back
    val ear = Mask()
    for (k in 0..20) { val u = k / 20.0; ear.circle(x0 + 3.4 - 8.6 * u, y0 + 2.6 + 1.9 * sin(u * 4.6 - f) * u, 1.2 + 0.5 * sin(u * PI)) }
    b.off(wide(ear))
    b.flat(ear, Ink.BROWN, 1.0)
    // the door
    b.off(Mask().rect(0, 17 + bump, 24, 24))
    b.ink(Ink.RED) { for (x in 0..24) { b.set(x, 18 + bump, 0.95); for (y in 19 + bump..24) if (x != 19) b.set(x, y, 0.35) } }
    b.ink(Ink.SILVER) { for (x in 5..9) b.set(x, 21 + bump, 1.0) }
}

private fun carDogS(b: Buf, t: Double) { // a little car under the word, ears stream out of its window
    val h = if (tk(t, 160.0) % 4 == 0) 1 else 0
    b.ink(Ink.RED) { b.sprite(listOf("...#####......", "...#...#......", ".############.", "##############"), 5, 18 - h, 0.75) }
    b.ink(Ink.SILVER) { for (x in intArrayOf(8, 15)) { b.set(x, 22, 1.0); b.set(x + 1, 22, 1.0); b.set(x, 21, 1.0); b.set(x + 1, 21, 1.0) } }
    b.ink(Ink.CREAM) { b.set(13, 18 - h, 1.0); b.set(14, 18 - h, 1.0); b.set(14, 19 - h, 1.0); b.set(15, 19 - h, 1.0); b.set(13, 19 - h, 1.0); b.put(12, 18 - h - tk(t, 90.0) % 2 * (1 - h), 1.0) }
    b.ink(Ink.SKY) { for (x in 4..20) if ((x + tk(t, 45.0)) % 6 < 3) b.put(x, 23, 0.5) }
}

// --- dog: earth flies out of a hole, and up comes a dog with a huge bone -----------------------------------------------------------------------

private val BONE = listOf(
    ".##...........##.",
    "####.........####",
    "#################",
    "#################",
    "####.........####",
    ".##...........##.",
)

private fun digger(b: Buf, t: Double) {
    val found = t >= 800
    b.ink(Ink.BROWN) { for (y in 18..24) for (x in 0..24) if (!found) b.put(x, y, if (y == 18) 0.8 else 0.25) }
    if (!found) {
        val k = tk(t, 80.0) % 2
        // earth flies back from under it, in clods
        b.ink(Ink.AMBER) {
            for (i in 0..5) { val u = ((t + 400) / 400 + i / 6.0) % 1.0; b.disc(9 - 9.5 * u - (i % 2), 16 - (36 + 10 * (i % 3)) * u * (1 - u), 0.8 + 0.3 * (i % 2), 0.95) }
        }
        val hole = Mask().ellipse(17.0, 19.0, 5.5, 2.6)
        b.off(hole)
        // the rump is up, the head is in the hole
        val tail = if (tk(t, 70.0) % 2 == 0) 1 else -1
        b.ink(Ink.CREAM) { b.shade(Mask().seg(9.5, 8.0, 8.0 + tail * 1.5, 2.5, 2.2), 0.95) }
        val dog = Mask().seg(10.5, 10.0, 16.5, 15.0, 7.4).rect(7, 11, 9, 18).rect(11, 13, 12, 18).cut(Mask().rect(0, 19, 24, 24))
        b.front(dog, Ink.CREAM, 0.72)
        b.front(Mask().seg(18.5, 13.5 + k, 21.0, 16.5 - k, 2.8), Ink.BROWN, 0.6)
    } else {
        val y = rnd(17 - 9.0 * ease(up(t, 800.0, 170.0)))
        val wag = if (t > 1050 && tk(t, 130.0) % 2 == 0) 1 else 0
        b.ink(Ink.CREAM) { b.shade(Mask().rect(8, y + 5, 16, 18), 0.4) }
        b.dogFace(12.0, y.toDouble(), Ink.CREAM, 0.55)
        for (s in intArrayOf(-1, 1)) b.ink(Ink.BROWN) { b.shade(Mask().seg(12 + s * 7.5, y - 3.0, 12 + s * 8.2, y + 1.0 - wag * 3, 3.0), 0.85, over = true) }
        val bone = mask { x, yy -> (BONE.getOrNull(yy - y - 3)?.getOrNull(x - 4) ?: '.') == '#' }
        b.off(wide(bone))
        b.flat(bone, Ink.WHITE, 1.0)
        // the edge of the hole before it
        b.ink(Ink.BROWN) { for (yy in 18..24) for (x in 0..24) b.set(x, yy, if (yy == 18) 0.8 else 0.25) }
    }
}

private fun diggerS(b: Buf, t: Double) { // a bone lies over the word and rocks, clods jump under it
    val k = sin(t / 260)
    val m = turned(12.0, 4.0, 0.22 * k) { u, v -> abs(u) <= 6 && abs(v) <= 0.9 || hypot(abs(u) - 6, abs(v) - 1.4) <= 1.5 }
    b.ink(Ink.WHITE) { for (i in 0 until 200) if (m.m[i]) b.put(i % 25, i / 25, 1.0) }
    b.ink(Ink.BROWN) { for (x in 5..19) b.put(x, 23, 0.6); for (i in 0..2) { val u = ((t / 620 + i / 3.0) % 1.0); b.disc(12 + (i - 1) * (2 + 4 * u), 22.5 - 16 * u * (1 - u), 0.7, 0.95) } }
}

// --- window: Rapunzel lets her plait down from the tower -------------------------------------------------------------------------------

private val PLAIT = listOf("##.##", "#####", "#####", ".###.")

private fun plait(b: Buf, t: Double) {
    // the top of a stone tower, an arched window in it
    b.ink(Ink.SILVER) { Grid.each { x, y -> val row = Math.floorDiv(y, 4); if (y % 4 != 3 && Math.floorMod(x + row * 3, 7) != 0) b.put(x, y, 0.2) } }
    val arch = mask { x, y -> y <= 13 && abs(x - 10) <= 8 && (y >= 8 || hypot(x - 10.0, y - 8.0) <= 8.3) }
    b.off(wide(arch))
    // she leans out: a fringe, hair over the shoulders, a face
    val nod = if (t in 800.0..930.0 || t > 1300) 1 else 0
    val hair = Mask().circle(10.0, 7.0 + nod, 6.2).rect(4, 7, 16, 13)
    b.ink(Ink.YELLOW) { b.shade(hair, 0.6) }
    val face = mask { x, y -> hypot((x - 10) / 4.6, (y - 8.5 - nod) / 4.6) <= 1 && y >= 5 + nod }
    b.off(wide(face))
    b.flat(face, Ink.SKIN, 1.0)
    for (x in intArrayOf(7, 12)) for (d in 0..1) { b.set(x + d, 8 + nod, 0.0); if (t !in 1080.0..1180.0) b.set(x + d, 7 + nod, 0.0) }
    b.ink(Ink.RED) { for (x in 9..11) b.set(x, 11 + nod, 0.0); b.set(8, 10 + nod, 0.0); b.set(12, 10 + nod, 0.0) }
    b.off(Mask().rect(1, 14, 21, 17))
    b.ink(Ink.SILVER) { for (x in 2..20) { b.set(x, 15, 0.95); b.set(x, 16, 0.45) } }
    // the plait comes over the shoulder and falls down the wall, a bow on its end
    val len = 3 + rnd(12 * up(t, 330.0, 400.0).pow(1.6)) - (if (t in 730.0..810.0) 1 else 0)
    for (k in 0..len) {
        val y = 8 + k
        val x = 17 + (if (t > 730 && y > 15) rnd(1.4 * sin((t - 730) / 150) * (y - 15) / 8) else 0)
        for (d in -3..3) b.set(x + d, y, 0.0)
        b.ink(Ink.YELLOW) { for (d in 0..4) if (PLAIT[k % 4][d] == '#') b.set(x - 2 + d, y, 1.0) }
        if (k == len && y < 22) b.ink(Ink.RED) { for (d in -2..2) if (d != 0) { b.set(x + d, y + 1, 1.0); if (abs(d) == 2) b.set(x + d, y + 2, 1.0) } }
    }
}

private fun plaitS(b: Buf, t: Double) { // two plaits hang down from over the word, their bows swing
    for (s in intArrayOf(-1, 1)) {
        b.ink(Ink.YELLOW) { for (k in 0..4) for (d in 0..4) if (PLAIT[k % 4][d] == '#') b.put(12 + s * 6 - 2 + d, 1 + k, 1.0) }
        val x = 12 + s * 6 + rnd(1.2 * sin(t / 230 + s))
        b.ink(Ink.YELLOW) { for (k in 0..3) for (d in 0..4) if (PLAIT[k % 4][d] == '#') b.put(x - 2 + d, 17 + k, 1.0) }
        b.ink(Ink.RED) { for (d in -2..2) if (d != 0) b.put(x + d, 21, 1.0); b.put(x, 22, 0.6); b.put(x - 1, 22, 0.8); b.put(x + 1, 22, 0.8) }
    }
}

// --- window: two fingers part the blinds and eyes look out ----------------------------------------------------------------------------------

private fun blinds(b: Buf, t: Double) {
    val open = ease(up(t, 180.0, 180.0)) * (1 - ease(up(t, 1520.0, 110.0)))
    fun gap(x: Int) = open * 5.2 * exp(-((x - 12) / 8.5).pow(4))
    b.ink(Ink.CREAM) {
        for (x in 0..24) for (i in -4..4) {
            if (i == 0) continue
            // the slats on both sides of the gap are pushed together
            val s = if (i < 0) -1 else 1
            val n = abs(i) - 1
            val y = 12 + s * (1.5 + n * 3.0 + gap(x) * max(0.0, 1 - n * 0.3))
            for (d in 0..1) { val yy = rnd(y) + (if (s < 0) -d else d); b.set(x, yy, if (d == (if (s < 0) 1 else 0)) 0.85 else 0.45) }
        }
    }
    if (open > 0.6) {
        val look = if (t < 560) 0 else if (t < 850) -2 else if (t < 1180) 2 else 0
        val blink = t in 1230.0..1330.0
        for (s in intArrayOf(-1, 1)) {
            val cx = 12 + s * 5
            for (y in 9..14) for (x in cx - 3..cx + 3) {
                if (hypot((x - cx) / 3.4, (y - 11.5) / 2.7) > 1) continue
                val pupil = x - cx - look in (if (s < 0) 0..1 else -1..0) && y in 11..13
                b.ink(Ink.WHITE) { b.set(x, y, if (blink) (if (y == 12) 0.9 else 0.0) else if (pupil) 0.0 else 1.0) }
            }
        }
        // the fingers hold the lower slat down
        b.ink(Ink.SKIN) { for (x0 in intArrayOf(10, 13)) { for (y in 14..19) for (x in x0 - 1..x0 + 2) b.set(x, y, 0.0); for (y in 14..18) for (x in x0..x0 + 1) b.set(x, y, if (y == 14) 1.0 else 0.75) } }
    }
}

private fun blindsS(b: Buf, t: Double) { // a slit opens over the word, two eyes look round in it
    val u = t % 1600
    val open = u in 200.0..1400.0
    b.ink(Ink.CREAM) { for (x in 3..21) { val far = abs(x - 12) > 7; b.put(x, if (open && !far) 0 else 2, 0.8); b.put(x, if (open && !far) 7 else 5, 0.8) } }
    if (open) b.ink(Ink.WHITE) { val l = if (u < 600) -1 else if (u < 1000) 1 else 0; for (s in intArrayOf(-1, 1)) for (y in 2..5) for (x in -2..2) if (!(abs(x) == 2 && (y == 2 || y == 5))) b.put(12 + s * 4 + x, y, if (abs(x * 2 - l * 2) <= 1 && y in 3..4) 0.0 else 1.0) }
    b.ink(Ink.CREAM) { for (x in 4..20) for (i in 0..1) b.put(x, 18 + i * 3, 0.45) }
}

// --- window: a cleaner on ropes, his squeegee leaves the glass shining ----------------------------------------------------------------------------

private val CLEANER = listOf(
    "..hhhhh..",
    ".hhhhhhh.",
    ".hhhhhhh.",
    "..sssss..",
    "bbbbbbbbb",
    "bbwbbbwbb",
    "bbbwbwbbb",
    "bbbbwbbbb",
    ".bbbbbbb.",
    ".wwwwwww.",
    ".bbb.bbb.",
    ".bbb.bbb.",
    ".bbb.bbb.",
    ".kkk.kkk.",
)

private fun cleaner(b: Buf, t: Double) {
    val bob = if (t in 250.0..330.0 || t in 900.0..980.0) 1 else 0
    val q = ease(up(t, 330.0, 480.0)) // the first stroke down
    val back = t > 1000
    // a wall of glass, dusty; what is wiped shines
    val edge = if (back) 22 else rnd(2 + 18 * q)
    b.ink(Ink.SKY) {
        Grid.each { x, y ->
            val bar = x == 12 || y == 23 || x == 0
            if (!bar) {
                val wiped = x > 12 && y < edge
                val shine = (x + y + 40 - (if (back) rnd((t - 1000) / 40) else 0)) % 11
                b.put(x, y, if (!wiped) 0.16 else if (shine < 3) 1.0 else if (shine == 4) 0.7 else 0.5)
            }
        }
    }
    b.ink(Ink.WHITE) { for (y in 0..6) { b.set(4, y, 0.75); b.set(9, y, 0.75) } } // the ropes
    val x0 = 2
    val y0 = 5 + bob
    b.off(wide(mask { x, y -> (CLEANER.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') != '.' }))
    b.pix(CLEANER, x0, y0, 'h' to (Ink.YELLOW to 1.0), 's' to (Ink.SKIN to 0.7), 'b' to (Ink.BLUE to 0.5), 'w' to (Ink.WHITE to 1.0), 'k' to (Ink.BROWN to 0.8))
    // the arm and the squeegee
    val sy = if (back) 4.0 + sin((t - 1000) / 80) * 0.8 else 3 + 17 * q
    b.front(Mask().seg(10.0, 10.0 + bob, 14.5, sy + 1.5, 2.4), Ink.BLUE, 0.75)
    if (!back) { b.off(Mask().rect(13, rnd(sy) - 1, 24, rnd(sy) + 1)); b.ink(Ink.WHITE) { for (x in 14..22) b.set(x, rnd(sy), 1.0) }; b.ink(Ink.SKIN) { b.set(15, rnd(sy) + 1, 1.0); b.set(16, rnd(sy) + 1, 1.0) } }
    else b.front(Mask().circle(15.5, sy, 1.6), Ink.SKIN, 1.0) // he waves
}

private fun cleanerS(b: Buf, t: Double) { // a squeegee runs to and fro under the word and leaves a shine
    val u = t % 1400
    val x = 4 + rnd(16 * ease(up(u, 0.0, 900.0)))
    b.ink(Ink.SKY) { for (xx in 3..21) for (y in 18..22) b.put(xx, y, if (xx < x) (if (Math.floorMod(xx + y, 7) < 2) 1.0 else 0.5) else 0.12) }
    if (u < 950) { b.off(Mask().rect(x - 1, 17, x + 1, 23)); b.ink(Ink.YELLOW) { for (y in 17..23) b.set(x, y, 1.0); b.set(x + 1, 20, 0.9); b.set(x + 2, 20, 0.9); b.set(x + 3, 20, 0.9) } }
}

// --- window: shutters swing open, the flowers on the sill come out ---------------------------------------------------------------------------------

private val BLOOM = listOf(".###.", "#####", "##.##", "#####", ".###.")

private fun shuttersOpen(b: Buf, t: Double) {
    val q = ease(up(t, 260.0, 300.0))
    // the room behind: light, the cross of the frame
    b.ink(Ink.YELLOW) { for (y in 3..16) for (x in 7..17) b.put(x, y, if (x == 12 || y == 9) 0.0 else 0.38) }
    b.ink(Ink.WHITE) { for (x in 6..18) { b.set(x, 2, 0.9) }; for (y in 2..17) { b.set(6, y, 0.6); b.set(18, y, 0.6) } }
    // the shutters turn on their hinges: wide closed, thin half way, wide again on the wall
    for (s in intArrayOf(-1, 1)) {
        val w = 5.6 * cos(q * PI) // towards the middle first, then outwards
        val x1 = 12 + s * 6
        for (y in 3..17) for (k in 0..6) {
            if (k > abs(w)) continue
            val x = x1 - s * (if (w >= 0) k else -k - 1)
            b.ink(Ink.GREEN) { b.set(x, y, if (k == 0 || k >= abs(w) - 1 || y == 3 || y == 17 || y == 10) 0.6 else if (y % 2 == 0) 0.35 else 0.0) }
        }
    }
    // the box and its flowers
    b.off(Mask().rect(3, 17, 21, 24))
    b.ink(Ink.BROWN) { b.shade(Mask().rect(4, 20, 20, 23), 0.55, Mask().rect(6, 22, 18, 22)) }
    for ((i, x) in intArrayOf(12, 6, 18).withIndex()) {
        val at = 640.0 + i * 130
        val sway = if (t > at + 200) rnd(0.7 * sin(t / 200)) else 0
        b.ink(Ink.GREEN) { b.put(x, 19, 0.6); b.put(x - 1, 18, 0.4); b.put(x + 1, 19, 0.4) }
        if (t < at) { b.off(Mask().rect(x - 2, 16, x + 2, 18)); b.ink(Ink.ROSE) { b.set(x, 17, 0.9); b.set(x, 18, 0.9) } } else {
            val y = 16 - (if (t < at + 90) 0 else if (i == 0) 3 else 1)
            b.off(mask { px, py -> abs(px - x - sway) <= 2 && abs(py - y) <= 3 })
            b.ink(if (i == 0) Ink.RED else Ink.ROSE) { b.sprite(BLOOM, x - 2 + sway, y - 2, 1.0) }
            b.ink(Ink.YELLOW) { b.set(x + sway, y, 0.3) }
            b.ink(Ink.GREEN) { for (yy in y + 3..19) b.set(x, yy, 0.7) }
        }
    }
}

private fun shuttersOpenS(b: Buf, t: Double) { // three flowers nod under the word
    for (i in 0..2) {
        val x = 6 + i * 6 + rnd(0.9 * sin(t / 220 + i * 1.6))
        b.ink(if (i == 1) Ink.RED else Ink.ROSE) { b.sprite(listOf("##.##", "##.##", ".....", "##.##"), x - 2, 17, 1.0) }
        b.ink(Ink.YELLOW) { b.put(x, 18, 0.8); b.put(x, 19, 0.8) }
        b.ink(Ink.GREEN) { b.put(6 + i * 6, 21, 0.7); b.put(6 + i * 6, 22, 0.7) }
    }
    b.ink(Ink.BROWN) { for (x in 4..20) b.put(x, 23, 0.7) }
}

// --- coffee: a moka pot on the flame starts to hiss ------------------------------------------------------------------------------------------------

private val MOKA = listOf(
    ".........kk..........",
    ".......aabbcc........",
    ".....aabbbbbbcc......",
    "a.aaaaa0bbbb0cckkkkk.",
    "aaaaaaa0bbbb0cckkkkk.",
    ".aaaaaa0bbbb0cc...kk.",
    "....aaa0bbbb0ccc..kk.",
    "....aaa0bbbb0ccc..kk.",
    "......aabbbbcc....kk.",
    ".....................",
    ".....aaabbbbccc......",
    "......aabbbbcc.......",
    ".....aa0bbbb0cc......",
    "....aaa0b00b0ccc.....",
    "....aaa0b00b0ccc.....",
    "...aaaa0bbbb0cccc....",
    "...aaaa0bbbb0cccc....",
)

private fun moka(b: Buf, t: Double) {
    val boil = t > 650
    val dy = rnd(-10 * (1 - ease(up(t, 0.0, 200.0))))
    val jig = if (boil && tk(t, 60.0) % 2 == 0) 1 else 0
    val paints = arrayOf('a' to (Ink.SILVER to 1.0), 'b' to (Ink.SILVER to 0.6), 'c' to (Ink.SILVER to 0.4), 'k' to (Ink.BROWN to 0.8))
    b.pix(MOKA.take(1), 1, 3 + dy - jig, *paints)
    b.pix(MOKA.drop(1), 1, 4 + dy, *paints)
    // the ring of fire
    b.ink(Ink.BLUE) {
        for (i in 0..5) {
            val x = 5 + i * 3
            val h = if (hash(tk(t, 80.0) * 7 + i) > 0.5) 1 else 0
            for (k in 0..h) { b.put(x, 22 - k, if (k == 1) 0.6 else 1.0); b.put(x - 1, 22, 0.6) }
        }
    }
    b.ink(Ink.SILVER) { for (x in 4..20) b.put(x, 23, 0.5) }
    // steam shoots from the spout
    if (boil) b.ink(Ink.WHITE) {
        for (i in 0..3) { val u = ((t - 650) / 480 + i / 4.0) % 1.0; if (t - 650 > u * 480) b.disc(2.0 + 5.0 * u, 6.0 - 5.5 * u, 0.7 + 1.6 * u, 1.0 - 0.4 * u) }
    }
}

private fun mokaS(b: Buf, t: Double) { // steam curls over the word, the gas burns under it
    b.ink(Ink.WHITE) { for (i in 0..2) for (y in 1..6) b.dot(7 + i * 5 + 1.5 * sin(y * 0.9 + t / 170 + i), y.toDouble(), 0.35 + 0.1 * y) }
    b.ink(Ink.BLUE) { for (i in 0..5) { val h = 2 + (if (hash(tk(t, 90.0) * 5 + i) > 0.5) 1 else 0); for (k in 0..h) for (d in 0..(if (k < 2) 1 else 0)) b.put(4 + i * 3 + d, 22 - k, if (k == h) 0.6 else 1.0) } }
    b.ink(Ink.SILVER) { for (x in 4..20) b.put(x, 23, 0.5) }
}

// --- coffee: from above, milk is poured and draws a heart ---------------------------------------------------------------------------------------------

private fun latte(b: Buf, t: Double) {
    val cx = 11.0
    val cy = 13.0
    b.ink(Ink.WHITE) { b.shade(Mask().rect(20, 11, 24, 15).cut(Mask().rect(21, 13, 22, 13)), 0.8); b.ring(cx, cy, 9.9, 1.7, 1.0) }
    b.off(mask { x, y -> hypot(x - cx, y - cy) in 8.2..9.0 })
    b.ink(Ink.BROWN) { Grid.each { x, y -> val r = hypot(x - cx, y - cy); if (r < 8.3) b.set(x, y, if (r > 7.2) 0.45 else 0.24) } }
    // the foam: first a round spot, then the stream is drawn through it and it is a heart
    val grow = ease(up(t, 250.0, 450.0))
    val q = ease(up(t, 720.0, 260.0))
    val s = 5.6 * grow
    if (grow > 0) b.ink(Ink.CREAM) {
        Grid.each { x, y ->
            val r = hypot(x - cx, y - cy)
            val u = (x - cx) / 5.2
            val v = -(y - cy - 0.6) / 5.2
            fun heart(k: Double) = ((u / k).pow(2) + (v / k).pow(2) - 1).pow(3) - (u / k).pow(2) * (v / k).pow(3) <= 0
            val on = if (q < 0.5) r <= s else heart(1.0)
            if (on) b.set(x, y, if (q >= 0.5 && !heart(0.8) || q < 0.5 && r > s - 1) 0.8 else 1.0)
            else if (q >= 0.5 && heart(1.16)) b.set(x, y, 0.06)
        }
    }
    // the jug comes in from above, round, with a lip, its stream
    val jug = ease(up(t, 60.0, 180.0)) * (1 - ease(up(t, 1000.0, 180.0)))
    if (jug > 0) {
        val jx = 17.5 + 10 * (1 - jug) - 1.5 * q
        val jy = 5.5 - 10 * (1 - jug) + 2.0 * q
        if (t in 240.0..1000.0) { b.ink(Ink.WHITE) { for (d in 0..1) b.soft(jx - 4 + d, jy + 3, cx + d, cy + 2 * q, 1.0) } }
        b.front(Mask().circle(jx, jy, 4.6).poly(jx - 4.8, jy + 4.6, jx - 4.4, jy - 1.5, jx + 1.5, jy + 4.4), Ink.SILVER, 0.95)
        b.flat(Mask().circle(jx, jy, 3.0), Ink.WHITE, 0.5)
    }
}

private fun latteS(b: Buf, t: Double) { // a cup under the word, a heart of foam rises from it
    b.ink(Ink.WHITE) { b.sprite(listOf("###########..", "###########.#", ".#########.#.", "..#######....", "...#####....."), 7, 19, 0.85) }
    val u = (t % 1100) / 1100
    b.ink(Ink.CREAM) { b.sprite(listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."), 9, rnd(2 - 2 * sin(u * PI)), 1.0) }
    b.ink(Ink.BROWN) { for (x in 8..16) b.set(x, 19, if ((x + tk(t, 130.0)) % 4 == 0) 0.7 else 0.3) }
}

// --- coffee and tea: a samovar, its tap is turned, the glass fills -----------------------------------------------------------------------------------------

private fun samovar(b: Buf, t: Double) {
    val half = intArrayOf(1, 2, 5, 6, 7, 7, 7, 7, 7, 6, 6, 5, 4, 3, 2, 3, 5) // the brass, row by row from y = 4
    val cx = 14
    val dy = rnd(8 * (1 - ease(up(t, 0.0, 200.0))))
    b.ink(Ink.AMBER) {
        b.ring(cx + 7.6, 9.5 + dy, 2.2, 0.9, 0.8) // the handle
        for ((r, h) in half.withIndex()) for (x in cx - h..cx + h) {
            val u = (x - cx) / (h + 0.5)
            val flute = r in 4..11 && abs(x - cx) % 3 == 2
            val y = 4 + r + dy
            b.set(x, y, if (r == 2 || r == 12) 0.95 else if (flute) 0.16 else if (u in -0.75..-0.2) 1.0 else if (u < 0.3) 0.62 else 0.38)
        }
        b.shade(Mask().rect(cx - 6, 22 + dy, cx + 6, 23 + dy), 0.8)
        for (x in cx - 2..cx + 2) { b.set(x, 2 + dy, 0.9); b.set(x, 3 + dy, 0.45) }
    }
    // the tap, its key turns
    val on = t in 420.0..1120.0
    b.ink(Ink.YELLOW) {
        for (x in 5..8) b.set(x, 12 + dy, 1.0)
        b.set(5, 13 + dy, 1.0)
        if (on) for (x in 5..8) b.set(x, 10 + dy, 1.0) else for (y in 9..10) b.set(7, y + dy, 1.0)
        b.set(7, 11 + dy, 1.0)
    }
    // the glass of tea
    if (dy == 0) {
        b.off(Mask().rect(2, 15, 9, 22))
        val fill = rnd(5 * up(t, 520.0, 600.0))
        b.ink(Ink.ORANGE) { if (on) for (y in 14..20) b.set(5, y, if ((y + tk(t, 50.0)) % 4 == 0) 0.6 else 1.0); for (y in 21 - fill..20) for (x in 4..6) b.set(x, y, if (y == 21 - fill) 0.9 else 0.5) }
        b.ink(Ink.ICE) { for (y in 15..20) { b.set(3, y, 1.0); b.set(7, y, 1.0) }; for (x in 3..7) b.set(x, 21, 1.0) }
    }
    // steam over the crown
    b.ink(Ink.WHITE) { if (t > 250) for (i in 0..1) { val u = (t / 700 + i * 0.5) % 1.0; b.disc(cx - 4.5 - 2.5 * u, 3.5 - 2.5 * u, 0.6 + 0.8 * u, 0.7 * (1 - u)) } }
}

private fun samovarS(b: Buf, t: Double) { // a glass of tea in its holder under the word, a spoon goes round in it
    b.ink(Ink.ICE) { for (y in 17..19) { b.put(8, y, 0.9); b.put(15, y, 0.9) } }
    b.ink(Ink.ORANGE) { for (y in 18..19) for (x in 9..14) b.put(x, y, 0.6) }
    b.ink(Ink.SILVER) {
        for (y in 20..23) for (x in 8..15) b.put(x, y, if ((x + y) % 2 == 0) 1.0 else 0.35)
        for (y in 19..22) b.put(17, y, 0.9); b.put(16, 19, 0.9); b.put(16, 22, 0.9)
    }
    b.ink(Ink.WHITE) { b.set(12 + rnd(2 * cos(t / 130)), 17, 1.0); b.set(12 + rnd(2 * cos(t / 130)), 18, 1.0); for (y in 1..6) for (i in 0..1) b.dot(9.5 + i * 4 + 1.3 * sin(y * 0.9 + t / 190), y.toDouble(), 0.3 + 0.08 * y) }
}

// --- coffee: a hand mill, the crank goes round, the drawer comes out full --------------------------------------------------------------------------------------

private fun mill(b: Buf, t: Double) {
    val done = t > 1080
    val g = if (done) 1080 / 105.0 else t / 105
    val jig = if (!done && tk(t, 55.0) % 2 == 0) 1 else 0
    // the box on its base, the brass dome
    b.ink(Ink.BROWN) { b.shade(Mask().rect(5 + jig, 13, 19 + jig, 21), 0.5, Mask().rect(7, 15, 17, 20)); b.shade(Mask().rect(3, 22, 21, 23), 0.75) }
    b.ink(Ink.AMBER) { b.shade(mask { x, y -> y <= 11 && hypot((x - 12 - jig) / 6.6, (y - 12.0) / 4.4) <= 1 }, 0.6); for (x in 5..19) b.set(x + jig, 12, 0.3) }
    // the crank: an arm on the top, a knob at its end; near, it passes before the dome
    val kx = 12 + 7.5 * cos(g)
    val ky = 5.0 + 1.4 * sin(g)
    val arm = Mask().seg(12.0, 5.5, kx, ky, 1.9)
    b.off(wide(arm).cut(mask { _, y -> y > 9 }))
    b.flat(arm, Ink.SILVER, 1.0)
    b.ink(Ink.SILVER) { for (y in 5..7) for (x in 11..13) b.set(x, y, if (x == 13) 0.6 else 1.0) }
    b.flat(Mask().rect(rnd(kx) - 1, rnd(ky) - 3, rnd(kx) + 1, rnd(ky) - 1), Ink.RED, 0.9)
    // the drawer slides out towards us with a heap of coffee
    val out = ease(up(t, 1100.0, 150.0))
    val w = 4 + rnd(2 * out)
    val y0 = 16 + rnd(out)
    b.off(Mask().rect(12 - w - 1, y0 - 1 - rnd(2 * out), 12 + w + 1, y0 + 5))
    b.ink(Ink.BROWN) { for (y in y0..y0 + 3 + rnd(out)) for (x in 12 - w..12 + w) b.set(x, y, 0.95) }
    b.ink(Ink.AMBER) { for (d in 0..1) for (y in y0 + 1..y0 + 2) b.set(11 + d + (if (d == 1) 1 else 0), y, 0.0); b.set(12, y0 + 1, 0.0); b.set(12, y0 + 2, 0.0) }
    if (out > 0.5) b.ink(Ink.ORANGE) { for (x in -4..4) b.set(12 + x, y0 - 1, 0.55); for (x in -2..2) b.set(12 + x, y0 - 2, 0.8) }
}

private val BEAN = listOf("..###.", ".###.#", "###.##", "##.###", "#.###.", ".###..")

private fun millS(b: Buf, t: Double) { // coffee beans tumble over and under the word
    for ((i, p) in listOf(5 to 1, 14 to 1, 9 to 18).withIndex()) { val k = tk(t + i * 130, 260.0) % 2; b.ink(Ink.BROWN) { b.sprite(if (k == 0) BEAN else BEAN.map { it.reversed() }, p.first, p.second + (if (i < 2) k else -k), 1.0) } }
}

// --- autumn: a squirrel turns an acorn in its paws and bites ------------------------------------------------------------------------------------

private val SQUIRREL = listOf(
    "..............e..e..",
    "..............ee.ee.",
    "..............oooo..",
    "............oooooooo",
    "............oooo0ooo",
    "............oooo0ooN",
    "............ooooowww",
    ".............ooowww.",
    "............ooooo...",
    "...........oooowww..",
    "..........ooooowww..",
    ".........oooooowww..",
    "........ooooooowww..",
    "........ooooooowww..",
    "........oooooooww...",
    "........ooooooww....",
    ".........oooooooooo.",
    "..........ooooooooo.",
)

private fun squirrel(b: Buf, t: Double) {
    // the tail: a huge S, it flicks
    val fl = if (t in 250.0..340.0 || t in 1050.0..1140.0) 1 else 0
    val tail = Mask()
    for (k in 0..26) { val u = k / 26.0; tail.circle(8.5 - 4.8 * sin(u * PI * 0.95) - 1.0 + (if (u > 0.75) (u - 0.75) * 13 else 0.0) - fl * u, 19.5 - 14.5 * u - fl, 1.9 + 1.7 * sin(u * PI)) }
    b.ink(Ink.ORANGE) { b.shade(tail, 0.55) }
    val bite = t in 620.0..1250.0 && tk(t, 80.0) % 2 == 0
    val y0 = 4
    b.off(wide(mask { x, y -> (SQUIRREL.getOrNull(y - y0)?.getOrNull(x - 3) ?: '.') in "oweN" }))
    b.pix(SQUIRREL, 3, y0, 'o' to (Ink.ORANGE to 0.75), 'e' to (Ink.BROWN to 0.95), 'w' to (Ink.CREAM to 1.0), 'N' to (Ink.BROWN to 0.4))
    // the acorn with its cap: the paws bring it to the mouth, it gets smaller
    val ay = if (t < 380) 17 else if (t < 600) 15 else 13
    val left = if (t < 800) 3 else if (t < 1050) 2 else 1
    b.off(Mask().rect(17, ay - (if (t < 600) 2 else 1), 23, ay + 4))
    b.ink(Ink.BROWN) { for (x in 18..22) b.set(x, ay - 1 + (if (bite) 1 else 0), 0.45); if (t < 600) b.set(20, ay - 2, 0.6) }
    b.ink(Ink.YELLOW) { for (k in 0..left) for (x in 18 + (if (k == 3) 1 else 0)..22 - (if (k == 3) 1 else 0)) b.set(x, ay + k + (if (bite) 1 else 0), 1.0) }
    b.ink(Ink.ORANGE) { for (x in 14..17) b.set(x, ay + 1, 0.95) }
    b.ink(Ink.BROWN) { for (x in 4..20) b.put(x, 22, 0.6) }
}

private val ACORN = listOf("...#...", ".#####.", "#######", ".......", ".#####.", ".#####.", "..###..")

private fun squirrelS(b: Buf, t: Double) { // acorns over and under the word swing on their stalks
    for ((i, p) in listOf(7 to 0, 17 to 0, 12 to 17).withIndex()) {
        val k = rnd(0.9 * sin(t / 260 + i * 2))
        for ((r, row) in ACORN.withIndex()) for ((c, ch) in row.withIndex()) if (ch == '#') b.ink(if (r < 3) Ink.BROWN else Ink.YELLOW) { b.put(p.first - 3 + c + (if (r > 2) k else 0), p.second + r, if (r < 3) 0.6 else 1.0) }
    }
}

// --- autumn: a rake gathers the leaves, a gust throws them up --------------------------------------------------------------------------------------------

private val LEAF = listOf("...#...", ".#.#.#.", "..###..", "#######", ".#####.", "..###..", "...#...") // a maple leaf

private fun Buf.leaf(x: Int, y: Int, rgb: Int, v: Double) { ink(rgb) { for ((r, row) in LEAF.withIndex()) for ((c, ch) in row.withIndex()) if (ch == '#') set(x + c, y + r, v) } }

private fun rake(b: Buf, t: Double) {
    val inks = intArrayOf(Ink.ORANGE, Ink.YELLOW, Ink.RED, Ink.AMBER)
    val q = if (t < 520) ease(up(t, 120.0, 400.0)) else if (t < 700) 1 - 0.8 * ease(up(t, 520.0, 180.0)) else 0.2 + 0.8 * ease(up(t, 700.0, 300.0))
    val fly = up(t, 1080.0, 550.0)
    b.ink(Ink.GREEN) { for (x in 2..22) b.put(x, 22, 0.35) }
    // the heap grows at the left as the rake pulls
    val many = if (t < 450) 2 else if (t < 700) 3 else 4
    val heap = listOf(1 to 13, 1 to 6, 7 to 8, 7 to 1)
    for (i in many - 1 downTo 0) {
        val rise = if (i > 0) 7 * sin(fly * PI / 2) * (0.5 + 0.25 * i) else 0.0
        val x = heap[i].first + rnd(rise * (i - 2) * 0.3)
        val y = heap[i].second - rnd(rise)
        b.off(wide(mask { px, py -> LEAF.getOrNull(py - y)?.getOrNull(px - x) == '#' }))
        b.leaf(x, y, inks[i], if (i % 2 == 0) 1.0 else 0.6)
    }
    // the rake: a long handle, a bar with teeth
    val hx = rnd(18 - 4.5 * q)
    val lift = if (t in 520.0..700.0) 2 else 0
    b.off(Mask().rect(hx - 6, 15 - lift, hx + 6, 21 - lift))
    val pole = Mask().seg(hx + 0.0, 16.0 - lift, hx + 6.0, -4.0 - lift, 1.9)
    b.off(wide(pole))
    b.flat(pole, Ink.BROWN, 0.7)
    b.ink(Ink.SILVER) { for (x in hx - 5..hx + 5) for (y in 16..17) b.set(x, y - lift, 1.0); for (x in hx - 5..hx + 5 step 2) for (y in 18..21) b.set(x, y - lift, if (y == 21) 0.6 else 1.0) }
}

private fun rakeS(b: Buf, t: Double) { // three maple leaves rock in the air round the word
    for ((i, p) in listOf(3 to 1, 14 to 1, 9 to 17).withIndex()) {
        val k = sin(t / 240 + i * 2)
        b.leaf(p.first + rnd(1.6 * k), p.second, intArrayOf(Ink.ORANGE, Ink.RED, Ink.YELLOW)[i], 1.0)
    }
}

// --- autumn: the husk of a corn cob opens, gold inside ----------------------------------------------------------------------------------------------------

private fun corn(b: Buf, t: Double) {
    val q = ease(up(t, 250.0, 450.0))
    val glint = if (t > 800) rnd((t - 800) / 32) else -9
    // the cob: rows of fat grains, two cells by two
    b.ink(Ink.YELLOW) {
        for (y in 1..20) for (x in 5..19) {
            val half = if (y < 3) 2.0 + y else if (y > 16) 5.6 - (y - 16) * 0.5 else 5.6
            if (abs(x - 12) > half) continue
            val seamX = (x + 3) % 3 == 1
            val seamY = y % 3 == 0
            val shine = abs(x + y - glint) < 2
            b.put(x, y, if (seamX || seamY) 0.12 else if (shine) 1.0 else if (x < 11) 0.95 else if (x < 14) 0.75 else 0.55)
        }
    }
    // the leaves of the husk: closed over it, then they bend out to the sides
    for (s in intArrayOf(-1, 1)) {
        val m = Mask()
        for (k in 0..24) {
            val u = k / 24.0
            val bend = q * (1.15 + 0.5 * u)
            val x = 12 + s * (3.0 * (1 - 0.8 * u * (1 - q)) + 10.5 * sin(bend * u * 1.1) * q * 0.95)
            val y = 22 - 20 * u * (1 - q) - q * (15 * u - 8.0 * u * u * u)
            m.circle(x, y, 2.9 * (1 - u * 0.75))
        }
        b.front(m, if (s < 0) Ink.GREEN else Ink.LIME, if (s < 0) 0.5 else 0.4)
        // a vein along each
        if (q > 0.9) for (k in 2..20) { val u = k / 24.0; val x = 12 + s * (3.0 + 10.5 * sin((1.15 + 0.5 * u) * u * 1.1) * 0.95); val y = 22 - (15 * u - 8.0 * u * u * u); b.ink(Ink.LIME) { b.set(rnd(x), rnd(y), 0.95) } }
    }
    b.ink(Ink.GREEN) { for (y in 22..24) for (x in 11..13) b.set(x, y, 0.7) }
}

private fun cornS(b: Buf, t: Double) { // a cob lies under the word, light runs over its grains
    val s = tk(t, 70.0) % 20
    b.ink(Ink.YELLOW) { for (y in 17..21) for (x in 4..17) if (!(x == 4 && (y == 17 || y == 21)) && x % 3 != 2 && y != 19) b.put(x, y, if (abs(x - s) < 2) 1.0 else 0.6) }
    b.ink(Ink.GREEN) { b.sprite(listOf("..###", ".###.", "####.", ".###.", "..###"), 17, 17, 0.8) }
}

// --- autumn: a wedge of geese flies south ---------------------------------------------------------------------------------------------------------------------

/** A goose from the side, its wing up, level, down, and the row of its back: B the body, W the wing, n the neck and head, y the beak. */
private val GOOSE = listOf(
    10 to listOf(
        "..WWW..................",
        "..WWWWW................",
        "...WWWWWW..............",
        "...WWWWWWW.............",
        "....WWWWWWW............",
        ".....WWWWWWW......nnn..",
        ".....WWWWWWW.....nnnnyy",
        "......WWWWWWW....nnn...",
        "......WWWWWWW....nn....",
        "BB....WWWWWWWW..nnn....",
        "BBBBBBWWWWWWWWBBnnn....",
        ".BBBBBBWWWWWBBBBBB.....",
        "..BBBBBBBBBBBBBBBB.....",
        "....BBBBBBBBBBBB.......",
        "......BBBBBBB..........",
    ),
    5 to listOf(
        "WWWW..............nnn..",
        ".WWWWWWW.........nnnnyy",
        "..WWWWWWWWW......nnn...",
        "....WWWWWWWWWW...nn....",
        "BB....WWWWWWWWW.nnn....",
        "BBBBBB.WWWWWWWBBnnn....",
        ".BBBBBBBBBBBBBBBBB.....",
        "..BBBBBBBBBBBBBBBB.....",
        "....BBBBBBBBBBBB.......",
        "......BBBBBBB..........",
    ),
    5 to listOf(
        "..................nnn..",
        ".................nnnnyy",
        ".................nnn...",
        "BB...............nn....",
        "BBBB......BBBBB.nnn....",
        "BBBBBBBBBBBBBBBBnnn....",
        ".BBBBWWWWWWWWBBBBB.....",
        "..BBBWWWWWWWWBBBB......",
        "....WWWWWWWWWBB........",
        "....WWWWWWWW...........",
        "...WWWWWWWW............",
        "...WWWWWWW.............",
        "..WWWWWW...............",
        "..WWWW.................",
    ),
)

private fun geese(b: Buf, t: Double) {
    val inx = rnd(12 * (1 - ease(up(t, 0.0, 250.0))))
    // the wedge ahead, small
    for ((i, p) in listOf(19 to 5, 16 to 3, 16 to 7, 13 to 1).withIndex()) {
        val k = tk(t + i * 80, 130.0) % 2
        b.ink(Ink.SILVER) { b.put(p.first - inx, p.second, 0.8); for (s in intArrayOf(-1, 1)) b.put(p.first - inx + s, p.second - 1 + k, 0.6) }
    }
    // a goose close by: the wing beats, the body rides on it, it honks
    val k = intArrayOf(0, 1, 2, 1)[tk(t, 115.0) % 4]
    val (back, rows) = GOOSE[k]
    val x0 = 1 - inx
    val y0 = intArrayOf(17, 16, 15)[k] - back
    b.off(wide(mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') != '.' }))
    b.pix(rows, x0, y0, 'B' to (Ink.BROWN to 0.42), 'W' to (Ink.CREAM to 1.0), 'n' to (Ink.SILVER to 0.8), 'y' to (Ink.ORANGE to 1.0))
    val h = y0 + (if (k == 0) 6 else 1) // the row of the beak
    if (t in 800.0..1000.0) b.ink(Ink.ORANGE) { for (d in 21..22) { b.set(x0 + d, h, 0.0); b.set(x0 + d, h - 1, 1.0); b.set(x0 + d, h + 1, 1.0) } }
}

private val BIRD = listOf(listOf("##...##", ".##.##.", "...#..."), listOf(".......", ".#####.", "##.#.##"))

private fun geeseS(b: Buf, t: Double) { // a wedge of three over the word and two more under it, wings beating
    for ((i, p) in listOf(9 to 0, 3 to 3, 15 to 3, 5 to 18, 13 to 18).withIndex()) b.ink(if (i == 0) Ink.WHITE else Ink.CREAM) { b.sprite(BIRD[tk(t + i * 120, 190.0) % 2], p.first, p.second, if (i == 0) 1.0 else 0.8) }
}

// --- smoke: a factory, its chimneys smoke ---------------------------------------------------------------------------------------------------------------------------

/** A puff of smoke: light on its top, grey below, a dark edge round it. */
private fun Buf.puff(x: Double, y: Double, r: Double, v: Double) {
    val m = Mask().circle(x, y, r)
    off(wide(m))
    ink(Ink.SILVER) { for (yy in 0 until 25) for (xx in 0 until 25) if (m[xx, yy]) set(xx, yy, if ((xx - x) * 0.5 + (yy - y) < r * 0.3) v else v * 0.5) }
}

private fun factory(b: Buf, t: Double) {
    // the smoke goes up and leans with the wind, each puff bigger than the last
    for (j in 1 downTo 0) for ((i, x) in intArrayOf(5, 12).withIndex()) {
        val u = ((t / 1100 + i * 0.25) % 0.5) + j * 0.5
        b.puff(x + 0.5 + 6.0 * u, 8.5 - i - 8.0 * u, 1.5 + 1.8 * u, 1.0 - 0.35 * u)
    }
    // two tall chimneys with a pale band
    for ((i, x) in intArrayOf(5, 12).withIndex()) {
        val top = 10 - i
        b.off(Mask().rect(x - 2, top - 1, x + 3, 20))
        b.ink(Ink.RED) { for (y in top..20) for (d in -1..2) { b.set(x + d, y, if (y == top) 1.0 else if (d < 0) 0.75 else if (d == 0) 0.6 else 0.4) } }
    }
    // the hall: a saw-tooth roof, windows that light up
    b.front(mask { x, y -> y in 18..24 || x in 16..23 && y in 15..17 && y - 15 >= (x - 16) % 4 * 0.8 }, Ink.BROWN, 0.4)
    val lit = tk(t - 50, 170.0)
    for (i in 0..3) b.ink(Ink.YELLOW) { for (d in 0..2) for (y in 20..21) b.set(5 + i * 4 + d, y, if (i < lit) 1.0 else 0.08) }
}

private fun factoryS(b: Buf, t: Double) { // two chimneys under the word, puffs drift over it
    for (i in 0..2) { val u = (t / 1400 + i / 3.0) % 1.0; b.ink(Ink.SILVER) { b.disc(4 + 17 * u, 4.5 - 2 * sin(u * PI), 1.2 + 1.2 * sin(u * PI), 0.85) } }
    b.ink(Ink.RED) { for (x in intArrayOf(7, 11)) for (y in 17..22) { b.put(x, y, if (y == 18) 1.0 else 0.7); b.put(x + 1, y, if (y == 18) 1.0 else 0.4) } }
    b.ink(Ink.BROWN) { for (y in 20..23) for (x in 5..19) if (y > 20 || x > 12 && x % 3 != 0) b.put(x, y, 0.5) }
    b.ink(Ink.YELLOW) { for (i in 0..3) b.set(7 + i * 3, 22, if (tk(t, 200.0) % 5 == i) 0.1 else 1.0) }
    for (y in 8..16) for (x in 0 until Grid.N) b.a[y * Grid.N + x] = 0f
}

// --- smoke: a steam engine puffs along ------------------------------------------------------------------------------------------------------------------------------

private val LOCO = listOf(
    ".................ccc..",
    "rrrrrrr..........ccc..",
    "rrrrrrr....yy.....c...",
    ".r...r....yyyy....c...",
    ".r...r.ggggggggggggg..",
    ".r...rgGGGGGGGGGGGGGy.",
    ".rrrrrgggggggggggggyyy",
    ".rrrrrggggggggggggggy.",
    ".rrrrrggggggggggggggg.",
    ".rrrrrrrrrrrrrrrrrrrr.",
)

private fun loco(b: Buf, t: Double) {
    val x0 = 1 - rnd(14 * (1 - ease(up(t, 0.0, 300.0))))
    val jog = if (tk(t, 110.0) % 4 == 0) 1 else 0
    val y0 = 9 - jog
    // the puffs leave the chimney one by one and stay behind
    for (j in 2 downTo 0) {
        val u = (t / 330).let { (it - floor(it) + j) / 3 }
        b.puff(x0 + 18.0 - 17 * u, 6.0 - 3.2 * sin(u * PI * 0.7), 1.2 + 1.7 * u, 1.0 - 0.4 * u)
    }
    b.off(wide(mask { x, y -> (LOCO.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') != '.' }))
    b.pix(LOCO, x0, y0, 'c' to (Ink.SILVER to 0.9), 'r' to (Ink.RED to 0.7), 'g' to (Ink.GREEN to 0.45), 'G' to (Ink.GREEN to 0.85), 'y' to (Ink.YELLOW to 1.0))
    // wheels
    val g = t / 85
    for ((i, cx) in intArrayOf(4, 11, 18).withIndex()) {
        val wheel = Mask().circle(x0 + cx + 0.0, 20.0, 2.6)
        b.off(wide(wheel))
        b.flat(wheel, Ink.SILVER, 0.95)
        b.off(Mask().cells(x0 + cx, 20, x0 + cx + rnd(1.2 * cos(g + i)), 20 + rnd(1.2 * sin(g + i))))
    }
    b.ink(Ink.BROWN) { for (x in 0..24) b.put(x, 23, if ((x + tk(t, 45.0)) % 4 < 3) 0.5 else 0.1) }
}

private fun locoS(b: Buf, t: Double) { // a little engine under the word, its smoke goes over it
    val h = if (tk(t, 130.0) % 3 == 0) 1 else 0
    b.ink(Ink.RED) { b.sprite(listOf("####....#..", "#..#....#..", "###########", "###########"), 7, 18 - h, 0.85) }
    b.ink(Ink.SILVER) { for (x in intArrayOf(8, 12, 16)) { b.put(x, 22, 1.0); b.put(x + 1, 22, 1.0); b.put(x + tk(t, 90.0) % 2, 23, 0.7) } }
    for (i in 0..2) { val u = (t / 1100 + i / 3.0) % 1.0; b.ink(Ink.SILVER) { b.disc(18 - 13 * u, 4.5 - 1.5 * sin(u * PI), 1.0 + 1.3 * u, 0.95 - 0.4 * u) } }
}

// --- smoke: a hookah bubbles, smoke curls from its mouthpiece ----------------------------------------------------------------------------------------------------------------

private fun hookah(b: Buf, t: Double) {
    val suck = t in 450.0..1050.0
    val cx = 9.0
    val c = 9
    // the glass vase with water in it
    val vase = mask { x, y -> y in 14..23 && abs(x - cx) <= doubleArrayOf(1.6, 2.4, 3.6, 4.6, 5.2, 5.4, 5.4, 5.0, 4.2, 4.6)[y - 14] }
    b.ink(Ink.VIOLET) { b.shade(vase, 0.5); Grid.each { x, y -> if (vase[x, y] && y == 18) b.set(x, y, 1.0) } }
    b.ink(Ink.WHITE) { if (suck) for (i in 0..3) { val u = ((t - 450) / 320 + i / 4.0) % 1.0; b.set(rnd(cx + (i % 2 * 2 - 1) * (1 + i % 3) + 0.6 * sin(u * 6)), rnd(22 - 4 * u), 1.0) } }
    // the stem with its beads, the plate, the bowl with the coal
    b.ink(Ink.YELLOW) {
        for ((i, w) in intArrayOf(4, 1, 2, 1, 1, 2, 1, 1).withIndex()) for (x in c - w..c + w) b.set(x, 6 + i, if (x < c) 1.0 else if (x == c) 0.8 else 0.5)
    }
    b.ink(Ink.BROWN) { for (y in 3..5) for (x in c - 2..c + 2) if (y < 5 || abs(x - c) < 2) b.set(x, y, 0.5) }
    b.ink(Ink.RED) { for (x in c - 1..c + 1) b.set(x, 2, if (suck) 1.0 else 0.55); if (suck) b.ink(Ink.ORANGE) { b.set(c, 1, 0.9) } }
    // the hose: out of the neck, down and up in a loop to the mouthpiece
    var px = cx + 2
    var py = 12.5
    for (k in 1..20) {
        val u = k / 20.0
        val x = cx + 2 + 11 * u.pow(0.8) + 0.5 * sin(u * 9 + t / 220)
        val y = 12.5 + 9.5 * sin(u * PI * 1.0).pow(1.3) - 4.0 * u
        b.ink(Ink.RED) { b.soft(px, py, x, y, 0.95); b.soft(px, py + 1, x, y + 1, 0.45) }
        px = x; py = y
    }
    b.ink(Ink.YELLOW) { for (k in 0..3) { b.set(22, 8 - k + 1, 1.0); b.set(21, 8 - k + 1, 0.5) } }
    // smoke
    if (t > 900) for (j in 1 downTo 0) { val u = (t - 900) / 750 - j * 0.5; if (u in 0.0..1.2) b.puff(19.5 - 4.5 * u, 5.0 - 2.2 * u, 1.3 + 1.6 * u, 1.0 - 0.35 * u) }
}

private fun hookahS(b: Buf, t: Double) { // a flask under the word, bubbles run in it, a ring of smoke goes over
    b.ink(Ink.VIOLET) { for (y in 17..23) { val w = intArrayOf(1, 2, 4, 5, 5, 4, 3)[y - 17]; for (x in 12 - w..12 + w) b.put(x, y, if (abs(x - 12) == w || y == 23) 1.0 else if (y > 18) 0.35 else 0.15) } }
    b.ink(Ink.WHITE) { for (i in 0..2) { val u = (t / 520 + i / 3.0) % 1.0; b.set(10 + i * 2, rnd(22 - 4 * u), 1.0) } }
    val u = (t % 1200) / 1200
    b.ink(Ink.SILVER) { Grid.each { x, y -> if (y < 8) { val d = hypot((x - 12) / (2.5 + 5.5 * u), (y - 3.5) / (1.0 + 2.2 * u)); if (abs(d - 1) < 0.3) b.put(x, y, 0.95 - 0.5 * u) } } }
}

// --- smoke: signals: a blanket over a fire lets out puff after puff ----------------------------------------------------------------------------------------------------------------

private fun signals(b: Buf, t: Double) {
    val cover = ease(up(t, 60.0, 110.0)) * (1 - ease(up(t, 300.0, 130.0))) + ease(up(t, 1050.0, 110.0)) * (1 - ease(up(t, 1230.0, 130.0)))
    // the first puff is up already, the second is a heart
    if (t < 750) b.puff(9.0 + t / 350, 5.5 - t / 110, 2.3, 0.65)
    val q = up(t, 330.0, 500.0)
    if (q > 0) {
        val r = 2.2 + 1.9 * ease(q)
        val cy = 10.0 - 4.6 * ease(q)
        val heart = mask { x, y -> val a = (x - 9) / r; val c = -(y - rnd(cy) - 0.2) / r; (a * a + c * c - 1).pow(3) - a * a * c * c * c <= 0 }
        b.ink(Ink.WHITE) { b.shade(heart, 0.85) }
    }
    b.ink(Ink.BROWN) { for (x in 4..20) b.put(x, 22, 0.35) }
    // the fire: two logs lean together, the flame between them
    val logs = Mask().seg(3.5, 21.0, 8.6, 12.0, 1.7).seg(12.5, 21.0, 7.4, 12.0, 1.7)
    b.off(wide(logs))
    b.flat(logs, Ink.BROWN, 0.45)
    b.ink(Ink.ORANGE) { for (x in -2..2) { val h = 4 - abs(x) + (if (hash(tk(t, 90.0) * 5 + x) > 0.5) 1 else 0); for (k in 0 until h) b.set(8 + x, 21 - k, if (k == h - 1) 0.8 else 1.0) } }
    // the blanket: a square with stripes, over the fire or held aside
    val bx = rnd(13 - 8 * cover)
    val by = rnd(11 + cover)
    val blanket = Mask().rect(bx, by, bx + 5, by + 5)
    // the one who holds it stands apart
    val man = Mask().poly(19.0, 14.0, 22.0, 14.0, 22.6, 21.5, 18.6, 21.5)
    b.ink(Ink.SKIN) { b.shade(Mask().rect(19, 10, 22, 12).rect(20, 9, 21, 12), 0.95); b.shade(man, 0.55); b.soft(19.0, 15.0, bx + 6.0, by + 1.0, 1.0) }
    b.off(wide(blanket))
    b.ink(Ink.RED) { for (y in by..by + 5) for (x in bx..bx + 5) b.set(x, y, if ((y - by) % 2 == 0) 1.0 else 0.35) }
}

private fun signalsS(b: Buf, t: Double) { // puffs go up at both sides of the word: one answers the other
    for ((i, x) in intArrayOf(6, 18).withIndex()) {
        val u = ((t / 1300 + i * 0.5) % 1.0)
        b.ink(Ink.SILVER) {
            if (u < 0.35) b.disc(x.toDouble(), 21 - 9 * u, 1.6, 1.0) else if (u > 0.5) b.disc(x.toDouble(), 5.5 - 5 * (u - 0.5), 2.2, 1.0 - (u - 0.5))
        }
        b.ink(Ink.ORANGE) { for (d in -1..1) b.put(x + d, 23, 0.95); b.put(x, 22, 0.6 + 0.4 * sin(t / 60 + i)) }
    }
    for (y in 8..16) for (x in 0 until Grid.N) b.a[y * Grid.N + x] = 0f
}
