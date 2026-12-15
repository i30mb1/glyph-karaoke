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

/** Looks of games, parties, magic and the dark. */
internal val PLAY_LOOKS: List<Look> = listOf(
    Look(Pic.GAME, 1, "съем голод* eat hungry level уров*", ::muncherS, ::muncher),
    Look(Pic.GAME, 2, "пада* блок* fall* block* собер*", ::tetrisS, ::tetris),
    Look(Pic.DISCO, 1, "тело ноги body feet move", ::dancerS, ::dancer),
    Look(Pic.DISCO, 2, "бас* музык* громк* bass music loud* двор*", ::boomboxS, ::boombox),
    Look(Pic.INF, 1, "круг* зме* circle* snake*", ::ouroborosS, ::ouroboros),
    Look(Pic.INF, 2, "шаг* ступен* лестниц* идти step* stairs walk*", ::stairsS, ::stairs),
    Look(Pic.SKULL, 1, "могил* земл* кладбищ* grave* ground buried", ::graveS, ::grave),
    Look(Pic.SKULL, 2, "коса ждет тень темнот* reaper shadow* wait*", ::reaperS, ::reaper),
    Look(Pic.WISH, 5, "джинн* три исполн* genie three grant*", ::lampS, ::lamp),
    Look(Pic.WISH, 6, "везет везен* счасть* luck* lucky happy", ::cloverS, ::clover),
    Look(Pic.NOTE, 4, "пианино роял* клавиш* piano key keys", ::pianoS, ::piano),
    Look(Pic.RADAR, 3, "путь дорог* клад* карт* way road map treasure*", ::mapS, ::treasureMap),
    Look(Pic.DEVIL, 1, "огонь огн* гор* fire burn* flame*", ::tridentS, ::trident),
    Look(Pic.GHOST, 1, "хэллоуин* тыкв* halloween pumpkin* trick", ::pumpkinS, ::pumpkin),
    Look(Pic.ROCKET, 1, "космонавт* невесом* astronaut* gravity float*", ::astronautS, ::astronaut),
    Look(Pic.DICE, 1, "джекпот* казино семь jackpot casino seven vegas", ::slotsS, ::slots),
    Look(Pic.GIFT, 1, "праздник* вечеринк* party celebrate", ::popperS, ::popper),
    Look(Pic.GIFT, 2, "сюрприз* коробк* surprise* box", ::jackS, ::jack),
    Look(Pic.CROWN, 1, "шах* мат пешк* chess game игр*", ::chessS, ::chess),
    Look(Pic.BOLT, 1, "ток розетк* провод* electric* wire* power", ::plugS, ::plug),
    Look(Pic.GEM, 1, "сундук* клад* сокровищ* treasure* gold chest", ::chestS, ::chest),
    Look(Pic.SMOKE, 1, "кольц* трубк* ring* pipe", ::pipeS, ::pipe),
    Look(Pic.BLOOD, 1, "вампир* клык* укус* vampire* bite* teeth", ::fangsS, ::fangs),
    Look(Pic.SUN, 4, "петух* просып* просн* вста* wake* woke rooster", ::cockS, ::cock),
    Look(Pic.SUN, 5, "завтрак* кухн* breakfast kitchen", ::eggS, ::egg),
    Look(Pic.SUN, 6, "жар* градус* пекл* hot heat burn*", ::heatS, ::heat),
    Look(Pic.SUN, 7, "рису* нарису* детств* draw* child*", ::doodleS, ::doodle),
    Look(Pic.SUN, 8, "добр* good тост* toast", ::toasterS, ::toaster),
    Look(Pic.SUN, 9, "лето летом лета арбуз* сладк* summer* sweet", ::melonS, ::melon),
    Look(Pic.WISH, 7, "рыбк* золот* сказк* gold* fish", ::fishS, ::fish),
    Look(Pic.WISH, 8, "улет* лети полет* fly", ::ladybirdS, ::ladybird),
    Look(Pic.WISH, 9, "будущ* судьб* увид* future fate destiny", ::orbS, ::orb),
    Look(Pic.NOTE, 5, "гитар* струн* аккорд* guitar* string* chord*", ::stringsS, ::strings),
    Look(Pic.NOTE, 6, "барабан* бит ритм* drum* beat* rhythm", ::drumS, ::drum),
    Look(Pic.NOTE, 7, "труб* оркестр* джаз* trumpet* horn* jazz", ::trumpetS, ::trumpet),
    Look(Pic.NOTE, 8, "включ* громче плеер* трек* play* turn track*", ::playS, ::play),
    Look(Pic.NOTE, 9, "мелоди* мотив* напев* melod* tune*", ::clefS, ::clef),
    Look(Pic.RADAR, 4, "тайн* секрет* правд* secret* truth myster*", ::sleuthS, ::sleuth),
    Look(Pic.RADAR, 5, "след* пальц* trace* touch", ::printS, ::print),
    Look(Pic.RADAR, 6, "золот* земл* монет* gold ground coin*", ::detectorS, ::detector),
    Look(Pic.RADAR, 7, "обман* игр* угада* game* trick* guess", ::cupsS, ::cups),
    Look(Pic.RADAR, 8, "море моря глубин* волн* sea ocean deep", ::periscopeS, ::periscope),
    Look(Pic.RADAR, 9, "цел* попал* попад* точн* target* aim* hit", ::targetS, ::target),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)

private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }

private fun box(x0: Int, y0: Int, x1: Int, y1: Int) = mask { x, y -> x in x0..x1 && y in y0..y1 && !((x == x0 || x == x1) && (y == y0 || y == y1)) }

/** A thing in front of what is drawn: a dark edge round it. */
private fun Buf.front(m: Mask, base: Double, rgb: Int = pen, holes: Mask? = null) { off(wide(m)); ink(rgb) { shade(m, base, holes, over = true) } }

/** A soft ring squashed into an ellipse. */
private fun Buf.oval(cx: Double, cy: Double, rx: Double, ry: Double, v: Double) {
    for (k in 0 until 48) { val a = k * PI / 24; dot(cx + rx * cos(a), cy + ry * sin(a), v) }
}

// --- game: the yellow muncher eats a row of dots, then the big one, and flashes -----------------------------------------------

private fun muncherS(b: Buf, t: Double) {
    val x = 4 + (t % 2000) / 2000 * 18
    b.ink(Ink.WHITE) { for (k in 5..20 step 3) if (k > x + 1) b.put(k, 20, 0.7) }
    val open = tk(t, 130.0) % 2 == 0
    b.pen = Ink.YELLOW
    val cx = rnd(x)
    for (dy in -2..2) for (dx in -2..2) if (abs(dx) + abs(dy) < 4 && !(open && dx >= 0 && abs(dy) <= dx)) b.put(cx + dx, 20 + dy, 0.85)
}

private fun muncher(b: Buf, t: Double) {
    val r = 8.0 * pop(t)
    val big = t > 1080
    // the dots run at it, the fourth one big
    b.ink(Ink.WHITE) {
        for (k in 0..6) {
            val x = 17 + k * 5 - (t - 100) / 60
            if (x > 10) b.shade(Mask().circle(rnd(x) + 0.0, 12.0, if (k == 3) 2.0 else 1.0), 0.8)
        }
    }
    val gape = 0.08 + 0.66 * abs(cos(t / 95))
    val body = mask { x, y -> hypot(x - 9.0, y - 12.0) <= r && abs(atan2(y - 12.0, x - 8.0)) > gape }
    val eye = Mask().rect(9, 7, 10, 8)
    body.cut(eye)
    b.off(body)
    b.ink(Ink.YELLOW) { b.shade(body, if (big && tk(t, 90.0) % 2 == 0) 1.0 else 0.7, eye, over = true) }
}

// --- game: a long piece drops into the gap, two full rows flash and go --------------------------------------------------------

private val TEE = arrayOf(listOf(".#.", "###"), listOf("#.", "##", "#."), listOf("###", ".#."), listOf(".#", "##", ".#"))

private fun tetrisS(b: Buf, t: Double) {
    val p = TEE[tk(t, 350.0) % 4]
    b.pen = Ink.VIOLET
    for (r in p.indices) for (c in p[r].indices) if (p[r][c] == '#') for (i in 0..3) b.put(12 - p[r].length + c * 2 + i % 2, 1 + r * 2 + i / 2, if (i == 0) 1.0 else 0.6)
    val full = tk(t, 350.0) % 4 == 3
    for (c in 0..6) if (full || c != 3) b.ink(if (full) Ink.WHITE else Ink.any(c)) { for (i in 0..3) b.put(5 + c * 2 + i % 2, 20 + i / 2, if (full) 1.0 else if (i % 2 == 0) 0.7 else 0.4) }
}

private fun brick(b: Buf, c: Int, y: Int, rgb: Int, lit: Boolean = false) = b.ink(if (lit) Ink.WHITE else rgb) {
    for (dy in 0..2) for (dx in 0..2) b.set(2 + c * 3 + dx, y + dy, if (lit) 1.0 else if (dx == 2 || dy == 2) 0.28 else if (dx == 0 && dy == 0) 1.0 else 0.75)
}

private fun tetris(b: Buf, t: Double) {
    val inks = intArrayOf(Ink.RED, Ink.RED, Ink.YELLOW, 0, Ink.GREEN, Ink.VIOLET, Ink.VIOLET)
    val gone = t >= 980
    val flash = t in 700.0..980.0
    if (!gone) for (r in 0..1) for (c in 0..6) if (c != 3) brick(b, c, 15 + r * 3, inks[(c + r * 2) % 7].let { if (it == 0) Ink.ORANGE else it }, flash && tk(t, 70.0) % 2 == 0)
    val drop = if (gone) min(6, rnd((t - 980) / 25)) else 0
    for (c in intArrayOf(0, 1, 5, 6)) brick(b, c, 12 + drop, intArrayOf(Ink.BLUE, Ink.BLUE, 0, 0, 0, Ink.ORANGE, Ink.ORANGE)[c])
    // the long piece: four cells, down three rows at a time
    val step = if (t < 620) min(6, tk(t, 100.0)) else 6
    val top = if (gone) 9 + drop else -9 + step * 3
    for (k in 0 until if (gone) 2 else 4) brick(b, 3, top + k * 3, Ink.CYAN, flash && k >= 2 && tk(t, 70.0) % 2 == 0)
    // the next piece is on its way
    if (t > 1200) { val y = -6 + tk(t - 1200, 90.0) * 3; for ((c, r) in listOf(4 to 0, 5 to 0, 5 to 1, 6 to 1)) brick(b, c - 1, min(y, 6) + r * 3, Ink.PINK) }
}

// --- dance: a dancer on a floor of lights, one arm up, then the other -------------------------------------------------------------

private val DANCE_S = listOf("..#.#", ".###.", "#.#..", "..#..", ".#.#.", "#...#")

private fun dancerS(b: Buf, t: Double) {
    val k = tk(t, 300.0)
    for ((i, x) in intArrayOf(5, 15).withIndex()) {
        val turned = (k + i) % 2 == 0
        b.ink(if (i == 0) Ink.CYAN else Ink.PINK) { b.sprite(if (turned) DANCE_S else DANCE_S.map { it.reversed() }, x, 17, 0.8) }
    }
    for (x in 8..16) b.ink(Ink.any(x / 2 + k)) { b.put(x, 23, if ((x / 2 + k) % 2 == 0) 0.8 else 0.25) }
}

private fun dancer(b: Buf, t: Double) {
    val k = tk(t, 260.0)
    val s = if (k % 2 == 0) 1.0 else -1.0
    val hop = if (t % 260 < 80) 1.0 else 0.0
    fun x(d: Double) = 12 + s * d
    for (c in 0..6) for (r in 0..1) b.ink(Ink.any(c * 2 + k + r)) { for (dx in 0..1) b.put(2 + c * 3 + dx, 22 + r, if ((c + r + k) % 2 == 0) 0.85 else 0.25) }
    val y = -hop
    val p = pop(t)
    b.ink(Ink.PINK) {
        b.shade(Mask().seg(x(0.0), 9.6 + y, x(-0.6), 13.0 + y, 4.4 * p)
            .seg(x(1.0), 8.5 + y, x(5.0), 7.0 + y, 2.0).seg(x(5.0), 7.0 + y, x(8.0), 2.5 + y, 1.8) // the arm up
            .seg(x(-1.0), 8.5 + y, x(-6.0), 10.0 + y, 2.0).seg(x(-6.0), 10.0 + y, x(-3.0), 13.0 + y, 1.6), 0.8) // the hand on the hip
    }
    b.front(Mask().circle(rnd(x(-1.0)) + 0.0, 4.0 + y, 2.3 * p), 0.95, Ink.SKIN)
    b.ink(Ink.CYAN) {
        b.shade(Mask().seg(x(0.5), 13.5 + y, x(4.0), 17.0, 2.4).seg(x(4.0), 17.0, x(4.5), 21.0, 2.0)
            .seg(x(-1.0), 13.5 + y, x(-5.0), 21.0, 2.4), 0.65, over = true)
    }
}

// --- dance: a boombox hops, its speakers thump -------------------------------------------------------------------------------------

private val BOOMBOX_S = listOf("..#######..", "..#.....#..", "###########", "#...###...#", "#...#.#...#", "#...###...#", "###########")

private fun boomboxS(b: Buf, t: Double) {
    val beat = t % 400 < 150
    b.ink(Ink.SILVER) { b.sprite(BOOMBOX_S, 7, if (beat) 0 else 1, 0.5) }
    val y = if (beat) 4 else 5
    b.ink(Ink.MAGENTA) { for (x in intArrayOf(9, 15)) { b.put(x, y, 1.0); if (beat) { b.put(x - 1, y, 0.7); b.put(x + 1, y, 0.7); b.put(x, y - 1, 0.7); b.put(x, y + 1, 0.7) } } }
    b.ink(Ink.CYAN) { if (beat) for (x in intArrayOf(5, 19)) for (d in 3..5) b.put(x, d, 0.7) }
}

private fun boombox(b: Buf, t: Double) {
    val s = pop(t)
    val beat = t > 220 && t % 400 < 150
    val dy = if (beat) -1 else 0
    b.ink(Ink.SILVER) { b.shade(box(5, 4 + dy, 19, 9 + dy).cut(Mask().rect(7, 6 + dy, 17, 9 + dy)), 0.6) } // the handle
    val body = box(rnd(12 - 10.5 * s), 8 + dy, rnd(12 + 10.5 * s), 20 + dy)
    b.ink(Ink.SILVER) { b.shade(body, 0.45, over = true) }
    if (t < 140) return
    for (cx in doubleArrayOf(6.5, 17.5)) {
        val cy = 15.0 + dy
        b.off(Mask().circle(cx, cy, 4.4))
        b.ink(Ink.MAGENTA) { b.shade(Mask().circle(cx, cy, if (beat) 3.9 else 3.0).cut(Mask().circle(cx, cy, if (beat) 1.9 else 1.3)), 0.75, over = true) }
        b.ink(Ink.WHITE) { for (x in floor(cx).toInt()..floor(cx).toInt() + 1) b.set(x, 15 + dy, if (beat) 1.0 else 0.5) }
    }
    // the equaliser between the speakers, the buttons over it
    for (x in 11..13) {
        val h = 1 + flr(4.9 * hash(tk(t, 100.0) * 3.0 + x))
        for (k in 0..6) b.ink(if (k > 3) Ink.RED else Ink.GREEN) { b.set(x, 19 + dy - k, if (k <= h) 0.95 else 0.0) }
    }
    b.ink(Ink.YELLOW) { for (x in 5..19 step 2) b.set(x, 10 + dy, if (tk(t, 100.0) % 8 == (x - 5) / 2) 1.0 else 0.15) }
}

// --- forever: a snake bites its own tail and goes round -----------------------------------------------------------------------------

private fun ouroborosS(b: Buf, t: Double) {
    val head = t / 420
    for (c in Grid.RIM) {
        val rel = (((head - c.angle) / (2 * PI)) % 1 + 1) % 1
        if (rel < 0.82) b.ink(if (rel < 0.05) Ink.YELLOW else Ink.GREEN) { b.put(c.x, c.y, if (rel < 0.05) 1.0 else if (flr(rel * 22) % 2 == 0) 0.75 else 0.35) }
    }
}

private fun ouroboros(b: Buf, t: Double) {
    val head = -PI / 2 + t / 420
    val grow = up(t, 0.0, 300.0)
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - 12.0)
        val rel = (((head - atan2(y - 12.0, x - 12.0)) / (2 * PI)) % 1 + 1) % 1 // 0 at the snout, 1 at the tip of the tail
        if (rel > 0.2 + 0.8 * grow) return@each
        val w = if (rel < 0.11) 2.9 - 14 * abs(rel - 0.06) else if (rel < 0.65) 2.0 else 2.0 * (1 - (rel - 0.65) / 0.33)
        val off = abs(d - 8.6)
        if (off > w) return@each
        val scale = rel > 0.12 && flr(rel * 26) % 2 == 0
        val v = (if (scale) 0.42 else 0.8) * (1.15 - 0.4 * off / max(0.5, w))
        b.ink(if (rel < 0.12) Ink.LIME else if (scale) Ink.MINT else Ink.GREEN) { b.put(x, y, v) }
    }
    val e = head - 0.36
    b.ink(Ink.RED) { for (r in doubleArrayOf(7.6, 9.8)) b.set(rnd(12 + r * cos(e)), rnd(12 + r * sin(e)), 0.0) }
}

// --- forever: a ball hops down stairs that never end --------------------------------------------------------------------------------

private fun stairsS(b: Buf, t: Double) {
    val p = t / 420
    val f = p - floor(p)
    for (x in 4..20) {
        val w = x + p * 6
        val k = flr(w / 6)
        if (w - k * 6 >= 1) b.ink(Ink.any(k)) { b.put(x, 22, 0.65) }
    }
    b.ink(Ink.WHITE) { b.disc(12.0, 20.2 - 2.4 * 4 * f * (1 - f), 1.4, 1.0) }
}

private fun stairs(b: Buf, t: Double) {
    val p = t / 360
    val f = p - floor(p)
    val fit = up(t, 0.0, 150.0)
    for (x in 0 until 25) {
        val w = x - 1 + 6 * p
        val k = flr(w / 6)
        val top = 11 + 4.0 * k - 4.0 * p
        for (y in 0 until 25) {
            val d = y - top
            if (d < 0) continue
            val edge = w - k * 6 < 1
            b.ink(Ink.any(k)) { b.put(x, y, fit * if (d < 1) 0.95 else if (d < 4 && edge) 0.7 else max(0.0, 0.42 - 0.04 * d)) }
        }
    }
    val cy = 12.0 - 8 * 4 * f * (1 - f) * 0.75
    val squash = if (f < 0.12 || f > 0.9) 0.5 else 0.0
    b.front(Mask().ellipse(10.0, cy + squash, 2.6 + squash, 2.6 - squash), 0.95, Ink.WHITE)
}

// --- death: a gravestone at night, a hand comes up out of the ground and beckons ----------------------------------------------------

private val RIP = listOf("##..#.##.", "#.#.#.#.#", "##..#.##.", "#.#.#.#..", "#.#.#.#..")

private fun graveS(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (y in 18..22) for (x in 8..12) if (!(y == 18 && (x == 8 || x == 12))) b.put(x, y, if ((x == 10 && y in 19..21) || (y == 20 && x in 9..11)) 0.15 else 0.65) }
    b.ink(Ink.GREEN) { for (x in 6..18) b.put(x, 23, 0.35) }
    val h = rnd(4 * clamp(1.6 * sin((t + 350) % 1800 / 1800 * PI), 0.0, 1.0))
    b.ink(Ink.LIME) { for (y in 23 - h..22) b.put(16, y, 0.8); if (h > 2) { for (x in 15..17) b.put(x, 23 - h, 0.8); b.put(15, 22 - h, 0.8); b.put(17, 22 - h, 0.8) } }
}

private fun grave(b: Buf, t: Double) {
    val s = pop(t)
    val stone = Mask().circle(9.0, 9.5, 6.4 * s).cut(Mask().rect(0, 10, 24, 24)).add(Mask().rect(rnd(9 - 6.4 * s), 9, rnd(9 + 6.4 * s), 20))
    val holes = Mask()
    if (t >= 140) for (r in RIP.indices) for (c in RIP[r].indices) if (RIP[r][c] == '#') holes[5 + c, 8 + r] = true
    if (t >= 140) holes.rect(6, 15, 12, 15).rect(7, 17, 11, 17) // the name and the years
    stone.cut(holes)
    b.ink(Ink.SILVER) { b.shade(stone, 0.6, holes) }
    // the hand
    val out = up(t, 480.0, 220.0)
    if (out > 0) {
        val y = rnd(21 - 8 * out)
        val curl = if (t > 800 && tk(t, 170.0) % 2 == 0) 1 else 0
        val hand = Mask().rect(18, y + 4, 20, 22).rect(17, y + 2, 21, y + 4)
        for ((i, x) in intArrayOf(17, 19, 21).withIndex()) hand.rect(x, y - (if (i == 1) 1 else 0) + curl, x, y + 2)
        hand.cells(16, y + 4, 15, y + 3)
        b.front(hand, 0.8, Ink.LIME)
    }
    // the ground, clods thrown up as the hand breaks through
    b.off(Mask().rect(0, 21, 24, 24))
    b.ink(Ink.GREEN) { for (y in 21..24) for (x in 0..24) b.put(x, y, if (y == 21) 0.6 else 0.22) }
    if (t in 480.0..900.0) b.ink(Ink.BROWN) { val q = (t - 480) / 420; for (k in -2..2) if (k != 0) b.dot(19 + k * 2.4 * q, 20 - 7 * q * (1 - q) * 4 * (0.5 + abs(k) * 0.2) + 3 * q, 0.9) }
}

// --- death: a hooded reaper, its eyes light up, a glint runs down the scythe ---------------------------------------------------------

private fun reaperS(b: Buf, t: Double) {
    val dx = 1.5 * sin(t / 260)
    b.ink(Ink.BROWN) { b.soft(6 + dx, 22.5, 16 + dx, 18.0, 0.6) }
    b.ink(Ink.ICE) {
        val arc = listOf(16.0 to 18.0, 17.0 to 18.6, 18.0 to 19.5, 18.4 to 20.5, 18.2 to 21.5, 17.4 to 22.4)
        val g = tk(t, 90.0) % 12
        for ((i, p) in arc.withIndex()) b.dot(p.first + dx, p.second, if (g == i) 1.0 else 0.8)
    }
}

private fun reaper(b: Buf, t: Double) {
    val s = pop(t)
    // the robe, the hood with its point, the dark inside it
    val robe = Mask().circle(9.0, 12.0, 5.4 * s).poly(9.0, 5.0, 4.0, 12.0, 2.0, 24.0, 16.0, 24.0, 14.0, 12.0)
    val face = Mask().ellipse(9.4, 12.4, 3.2 * s, 3.8 * s)
    b.ink(Ink.VIOLET) { b.shade(robe.cut(face), 0.5, face) }
    if (t < 140) return
    for (y in 17..24) b.a[y * 25 + 9] *= 0.4f // the fold
    val lit = t >= 480 && t !in 1150.0..1230.0
    b.ink(Ink.RED) { for (x in intArrayOf(8, 11)) { b.set(x, 12, if (lit) 1.0 else 0.0); if (lit) b.set(x, 11, 0.6) } }
    // the scythe: its blade comes over the hood
    b.front(Mask().rect(19, 3, 19, 24).rect(16, 16, 20, 17), 0.65, Ink.BROWN)
    val blade = mask { x, y -> x in 6..20 && hypot(x - 15.0, y - 14.0) <= 12.2 && hypot(x - 16.5, y - 16.2) > 12.2 && y < 11 }
    b.front(blade, 0.85, Ink.ICE)
    val g = 20 - (t - 750) / 28
    if (t > 750) b.ink(Ink.WHITE) { Grid.each { x, y -> if (blade[x, y] && abs(x - g) < 1.5) b.set(x, y, 1.0) } }
}

// --- wish: a lamp is rubbed, a genie curls out of the spout ---------------------------------------------------------------------------

private val LAMP_S = listOf(".....#....", "#...###..#", ".#######.#", "..########", "...####...")

private fun lampS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { b.sprite(LAMP_S.map { it.reversed() }, 7, 18, 0.75) }
    b.ink(Ink.CYAN) { for (j in 0..2) { val q = (t / 1500 + j / 3.0) % 1.0; b.dot(7.0 + 5 * q + 1.5 * sin(q * 9), 6.5 - q * 6, 0.9 * (1 - 0.7 * q)) } }
}

private fun lamp(b: Buf, t: Double) {
    val s = pop(t)
    val rub = if (t in 220.0..480.0) (if (tk(t, 60.0) % 2 == 0) 1 else -1) else 0
    val body = Mask().ellipse(12.0, 18.5, 6.4 * s, 3.2 * s).circle(12.0, 14.6, 1.6).rect(11, 15, 13, 16).rect(9, 21, 15, 22)
        .poly(7.0, 20.0, 2.0, 15.0, 4.0, 14.0, 9.0, 17.0)
        .add(Mask().circle(19.0, 17.5, 3.0).cut(Mask().circle(19.0, 17.5, 1.6)))
    b.ink(Ink.AMBER) { b.shade(body.shift(rub, 0), 0.7) }
    if (t >= 140) b.ink(Ink.WHITE) { b.put(9 + rub, 17, 1.0); b.put(10 + rub, 17, 0.9) }
    if (t < 450) return
    // the genie: smoke from the spout swells into a head with folded arms of mist
    val g = ease((t - 450) / 400)
    b.pen = Ink.CYAN
    for (k in 0..16) {
        val q = k / 16.0 * g
        b.disc(3.0 + 8.5 * q.pow(1.4) + 1.2 * sin(q * 6 + t / 200), 13.5 - 5.5 * q, 0.5 + 1.6 * q, 0.35 + 0.35 * q)
    }
    val cy = 13 - 7.0 * g
    b.off(Mask().circle(12.0, cy, 5.0 * g))
    val head = Mask().circle(12.0, cy, 5.0 * g)
    val holes = Mask()
    val y = rnd(cy)
    if (g > 0.95) {
        holes.cells(10, y - 1, 10, y, 9, y + 2, 10, y + 3, 11, y + 3, 12, y + 3, 13, y + 3, 14, y + 3, 15, y + 2)
        if (t in 1200.0..1400.0) holes.cells(13, y, 14, y, 15, y) else holes.cells(14, y - 1, 14, y)
    }
    b.front(head.cut(holes), 0.75, Ink.CYAN, holes)
    if (g > 0.95) b.ink(Ink.YELLOW) { for ((i, p) in listOf(5 to 5, 20 to 7, 19 to 12).withIndex()) b.plus(p.first, p.second, max(0.0, sin((t - 900) / 130 - i))) }
}

// --- wish: a clover opens leaf by leaf; the fourth one is the lucky one ------------------------------------------------------------------

private fun cloverS(b: Buf, t: Double) {
    val k = tk(t, 250.0) % 6
    b.ink(Ink.GREEN) {
        for ((i, p) in listOf(9 to 0, 13 to 0, 13 to 4, 9 to 4).withIndex()) for (dy in 0..2) for (dx in 0..2) {
            val corner = (if (i == 0 || i == 3) dx == 0 else dx == 2) && (if (i < 2) dy == 0 else dy == 2)
            if (!corner) b.put(p.first + dx, p.second + dy, if (k == i || k == 4) 1.0 else 0.5)
        }
        b.put(12, 3, 0.4)
    }
    if (k >= 4) b.ink(Ink.YELLOW) { b.plus(18, 3, 0.9); b.plus(6, 3, 0.7) }
}

private fun clover(b: Buf, t: Double) {
    fun leaf(i: Int, s: Double): Mask {
        val a = PI / 4 + i * PI / 2
        return mask { x, y ->
            val v = (x - 12.0) * cos(a) + (y - 11.0) * sin(a)
            val u = -(x - 12.0) * sin(a) + (y - 11.0) * cos(a)
            val px = u / s
            val py = (v - 0.8) / s - 1.0
            (px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0
        }
    }
    b.ink(Ink.MINT) { if (t > 70) b.shade(Mask().seg(12.0, 11.0, 13.5, 17.0, 1.6).seg(13.5, 17.0, 17.0, 22.0, 1.6), 0.5) }
    for ((n, i) in intArrayOf(1, 2, 0, 3).withIndex()) {
        val at = if (n == 3) 800.0 else n * 130.0
        if (t < at) continue
        val m = leaf(i, 4.0 * pop(t - at))
        val lucky = n == 3
        b.ink(if (lucky && t < 1100) Ink.LIME else Ink.GREEN) { b.shade(m, if (lucky && t < 1100) 0.95 else 0.65, over = true) }
        // the vein
        val a = PI / 4 + i * PI / 2
        if (t > at + 200) for (r in 2..4) { val x = rnd(12 + r * cos(a) * 1.3); val y = rnd(11 + r * sin(a) * 1.3); if (x in 0..24 && y in 0..24) b.a[y * 25 + x] *= 0.4f }
    }
    if (t > 850) b.ink(Ink.YELLOW) { for ((i, p) in listOf(21 to 12, 4 to 12, 12 to 1, 12 to 20).withIndex()) b.plus(p.first, p.second, max(0.0, sin((t - 850) / 120 - i * 0.9))) }
}

// --- note: piano keys go down one after another, notes fly up from them --------------------------------------------------------------------

private val TUNE = intArrayOf(0, 2, 4, 6, 4, 5, 3, 1)
private val NOTE_S = listOf("..#", "..#", "###", "##.")

private fun pianoS(b: Buf, t: Double) {
    val k = TUNE[tk(t, 220.0) % 8]
    for (i in 0..6) {
        val x = 5 + i * 2
        b.ink(if (i == k) Ink.any(i) else Ink.WHITE) { for (y in 19..22) if (y > 20 || i % 7 in intArrayOf(0, 3) || i == k) b.put(x, y, if (i == k) 1.0 else 0.5) }
    }
    b.ink(Ink.any(k)) { b.sprite(NOTE_S, 5 + k * 2, 4 - rnd((t % 220) / 110), 0.9) }
}

private fun piano(b: Buf, t: Double) {
    val s = up(t, 0.0, 160.0)
    val n = tk(t - 200, 190.0)
    val down = if (t >= 200) TUNE[n % 8] else -1
    b.ink(Ink.BROWN) { b.shade(Mask().rect(2, 10, 22, 11), 0.55 * s) }
    for (i in 0..6) {
        val x = 2 + i * 3
        val on = i == down
        b.ink(if (on) Ink.any(i) else Ink.WHITE) { for (y in 12..(if (on) 21 else 20)) for (dx in 0..1) b.put(x + dx, y, s * if (on) 1.0 else if (y == 20) 0.45 else 0.7 - dx * 0.12) }
    }
    for (i in intArrayOf(0, 1, 3, 4, 5)) for (y in 12..16) for (dx in 1..3) b.set(2 + i * 3 + dx, y, if (dx == 2 && y < 16) 0.12 else 0.0)
    // a note from every key played, up and away
    for (j in max(0, n - 3)..n) {
        if (t < 200) break
        val u = t - 200 - j * 190
        val y = 6 - u / 85
        if (y > -4) b.ink(Ink.any(TUNE[j % 8])) { b.sprite(NOTE_S, 1 + TUNE[j % 8] * 3, rnd(y), 1.0 - u / 1100) }
    }
}

// --- search: a map unrolls, a dotted way runs to the cross ------------------------------------------------------------------------------------

private val WAY = listOf(4 to 16, 7 to 15, 9 to 12, 8 to 9, 11 to 8)

private fun mapS(b: Buf, t: Double) {
    val k = tk(t, 130.0) % 12
    b.ink(Ink.CREAM) { for (i in 0..4) if (i <= k) b.put(5 + i * 2, if (i % 2 == 0) 20 else 21, 0.75) }
    b.ink(Ink.RED) { val v = if (k >= 5) (if (k % 2 == 0) 1.0 else 0.65) else 0.35; for (d in -1..1) { b.put(17 + d, 20 + d, v); b.put(17 + d, 20 - d, v) } }
}

private fun treasureMap(b: Buf, t: Double) {
    val w = rnd(2 + 8 * ease(t / 260))
    val paper = Mask().rect(12 - w, 6, 12 + w, 19)
    // torn edges
    for (x in 12 - w..12 + w) { if (hash(x * 3) > 0.6) paper[x, 6] = false }
    b.ink(Ink.CREAM) { b.shade(paper, 0.62) }
    b.ink(Ink.BROWN) { for (sx in intArrayOf(-1, 1)) b.shade(Mask().rect(12 + sx * w - (if (sx > 0) 0 else 1), 5, 12 + sx * w + (if (sx > 0) 1 else 0), 20), 0.8, over = true) }
    if (t < 260) return
    val n = tk(t - 280, 120.0)
    for ((i, p) in WAY.withIndex()) if (i <= n) for (j in 0..3) b.set(p.first + j % 2, p.second + j / 2, 0.0)
    if (t < 900) return
    val x0 = 17
    val y0 = 11
    for (y in y0 - 3..y0 + 3) for (x in x0 - 3..x0 + 3) if (hypot(x - 17.0, y - 11.0) < 3.6) b.set(x, y, 0.0)
    val v = if (t < 1000 || tk(t, 160.0) % 2 == 0) 1.0 else 0.75
    b.ink(Ink.RED) { for (d in -2..2) { b.set(x0 + d, y0 + d, v); b.set(x0 + d, y0 - d, v) } }
}

// --- devil: a trident thrust up out of the flames ----------------------------------------------------------------------------------------------

private fun blaze(b: Buf, t: Double, y0: Int, y1: Int, x0: Int, x1: Int) {
    for (x in x0..x1) {
        val h = (y1 - y0) * (0.35 + 0.65 * noise(x * 0.45, t / 170)) * (1 - 0.4 * abs(x - 12) / 12.0)
        for (y in y0..y1) { val d = y - (y1 - h); if (d > 0) b.ink(if (d < 1.6) Ink.RED else if (d < 3.5) Ink.ORANGE else Ink.YELLOW) { b.put(x, y, min(0.8, 0.3 + d * 0.11)) } }
    }
}

private val TRIDENT_S = listOf("#..#..#", "#..#..#", "#..#..#", ".#####.", "...#...", "...#...", "...#...")

private fun tridentS(b: Buf, t: Double) {
    b.ink(Ink.RED) { b.sprite(TRIDENT_S, 9, if (t % 900 < 160) 0 else 1, 0.85) }
    blaze(b, t, 18, 24, 5, 19)
}

private fun trident(b: Buf, t: Double) {
    blaze(b, t, 15, 24, 2, 22)
    val q = t / 420
    val dy = if (q < 1) 15 * (1 - ease(q)) else -1.2 * exp(-(t - 420) / 120) * cos((t - 420) / 60)
    val d = rnd(dy)
    val fork = Mask().rect(11, 8 + d, 13, 24).rect(11, 3 + d, 13, 9 + d).rect(5, 6 + d, 6, 10 + d).rect(18, 6 + d, 19, 10 + d)
        .rect(6, 10 + d, 18, 11 + d).cut(Mask().rect(0, 25, 24, 25))
        .poly(12.0, 0.6 + d, 9.4, 4.5 + d, 14.6, 4.5 + d).poly(5.5, 3.0 + d, 3.6, 6.6 + d, 7.6, 6.6 + d).poly(18.5, 3.0 + d, 16.4, 6.6 + d, 20.4, 6.6 + d)
    b.front(fork, 0.8, Ink.RED)
    for (y in 12 + d..24) if (y % 3 == 0 && y in 0..24) for (x in 11..13) b.a[y * 25 + x] *= 0.5f // the grip
    if (t > 560) b.ink(Ink.WHITE) { for ((i, p) in listOf(5 to 5, 12 to 2, 18 to 5).withIndex()) b.plus(p.first, p.second, 1.1 * max(0.0, sin((t - 560) / 120 - i * 0.8))) }
}

// --- ghost: a pumpkin: a candle catches inside it and it laughs ------------------------------------------------------------------------------------

private val PUMPKIN_S = listOf("....#....", ".#######.", "##.###.##", "#########", "#.#.#.#.#", ".#.#.#.#.")

private fun pumpkinS(b: Buf, t: Double) {
    val laugh = t % 900 < 450 && tk(t, 110.0) % 2 == 0
    val y = if (laugh) 17 else 18
    b.ink(Ink.ORANGE) { b.sprite(PUMPKIN_S, 8, y, 0.65) }
    b.ink(Ink.GREEN) { b.tint(Ink.GREEN) { x, yy -> x == 12 && yy == y } }
    b.ink(Ink.YELLOW) { val v = 0.75 + 0.25 * sin(t / 70); b.put(10, y + 2, v); b.put(14, y + 2, v) }
    // a bat flaps over the word
    val w = tk(t, 130.0) % 2
    val x = 12 + rnd(4 * sin(t / 500))
    b.ink(Ink.VIOLET) { b.put(x, 4, 0.9); for (s in intArrayOf(-1, 1)) { b.put(x + s, 3 + w, 0.8); b.put(x + s * 2, 2 + w * 2, 0.8); b.put(x + s * 3, 3 + w * 2, 0.7) } }
}

private fun pumpkin(b: Buf, t: Double) {
    val s = pop(t)
    val lit = t >= 450 && t !in 520.0..580.0
    val dy = if (t > 850 && tk(t, 110.0) % 2 == 0) -1 else 0
    val cy = 14.0 + dy
    val body = Mask().ellipse(12.0, cy, 5.0 * s, 8.0 * s).ellipse(7.0, cy, 5.2 * s, 7.4 * s).ellipse(17.0, cy, 5.2 * s, 7.4 * s)
    val holes = Mask()
    if (t >= 140) {
        val y = rnd(cy).toDouble()
        holes.poly(5.6, y - 1.6, 10.4, y - 1.6, 8.4, y - 5.2).poly(13.6, y - 1.6, 18.4, y - 1.6, 15.6, y - 5.2)
        val grin = mask { x, yy -> yy >= y + 1 && yy <= y + 4 && abs(x - 12) <= 7 - (yy - y - 1).toInt() }
        for (x in intArrayOf(8, 9, 15, 16)) grin[x, rnd(y) + 1] = false
        for (x in intArrayOf(11, 12, 13)) { grin[x, rnd(y) + 4] = false; if (x == 12) grin[x, rnd(y) + 3] = false }
        holes.add(grin)
    }
    b.ink(Ink.GREEN) { b.shade(Mask().rect(11, 4 + dy, 13, 7 + dy).cells(14, 4 + dy), 0.6) }
    b.ink(Ink.ORANGE) { b.shade(body.cut(holes), if (lit) 0.42 else 0.6, holes, over = true) }
    for (x in intArrayOf(8, 16)) for (y in 0..24) if (body[x, y] && s == 1.0) b.a[y * 25 + x] *= 0.6f // the ribs
    if (lit) b.ink(Ink.YELLOW) { val v = 0.9 + 0.1 * sin(t / 45); Grid.each { x, y -> if (holes[x, y]) b.set(x, y, v) } }
}

// --- space: an astronaut floats and waves, stars in the visor -------------------------------------------------------------------------------------------

private val ASTRO_S = listOf(".####.", "#....#", "#....#", ".####.", "######", ".#..#.")

private fun astronautS(b: Buf, t: Double) {
    val y = rnd(0.6 + 0.6 * sin(t / 420))
    val x = 9 + rnd(2.5 * sin(t / 800))
    b.ink(Ink.SILVER) { for (k in 0..10) b.dot(x - k * 0.5, y + 4.5 + 0.8 * sin(k * 0.7 + t / 260), 0.35) }
    b.ink(Ink.WHITE) { b.sprite(ASTRO_S, x, y, 0.8); b.put(x + 6, y + (if (tk(t, 220.0) % 2 == 0) 3 else 4), 0.8) }
    b.ink(Ink.CYAN) { b.put(x + 2, y + 1, 0.7) }
    b.ink(Ink.YELLOW) { for ((i, p) in listOf(7 to 19, 12 to 22, 17 to 19).withIndex()) b.plus(p.first, p.second, max(0.0, sin(t / 240 + i * 2))) }
}

private fun astronaut(b: Buf, t: Double) {
    val s = pop(t)
    val y = 0.8 * sin(t / 330)
    b.ink(Ink.YELLOW) { for (k in 0..7) { val x = (k * 7.3 + 26 - t / 260) % 25; b.dot(x, (k * 11.0) % 23 + 1, 0.35 + 0.35 * abs(sin(t / 300 + k))) } }
    val wave = 12.0 + 2.2 * sin(t / 110)
    val suit = box(7, rnd(14 + y), 17, rnd(21 + y))
        .seg(8.0, 16.0 + y, 4.0, 20.0 + y, 3.0)
        .rect(8, rnd(20 + y), 10, rnd(23 + y)).rect(14, rnd(20 + y), 16, rnd(23 + y))
    b.front(suit, 0.6, Ink.SILVER)
    b.front(Mask().seg(17.0, 16.5 + y, 20.5, wave + y, 3.0), 0.75, Ink.WHITE)
    b.ink(Ink.RED) { b.set(10, rnd(17 + y), 1.0) }
    b.ink(Ink.CYAN) { for (x in 12..14) b.set(x, rnd(17 + y), 0.15) }
    val helmet = Mask().circle(12.0, 8.0 + y, 6.4 * s)
    val visor = Mask().ellipse(12.0, 8.4 + y, 4.8 * s, 3.6 * s)
    b.front(helmet.cut(visor), 0.85, Ink.WHITE, visor)
    b.ink(Ink.BLUE) { Grid.each { x, yy -> if (visor[x, yy]) b.set(x, yy, 0.12) } }
    // what it looks at slides over the glass
    if (t >= 140) { b.ink(Ink.CYAN) { for (k in 0..2) b.put(9 + k, rnd(7 + y) - (k + 1) / 2, 0.9) }
        val sx = 16 - (t / 190) % 8
        b.ink(Ink.YELLOW) { val yy = rnd(10 + y); if (visor[rnd(sx), yy]) b.set(rnd(sx), yy, 0.9) } }
}

// --- luck: three reels spin and stop: seven, seven, seven ------------------------------------------------------------------------------------------------

private val SEVEN_S = listOf("###", "..#", ".#.", ".#.", ".#.")
private val ROLL_S = listOf(listOf("#.#", ".#.", "#.#", ".#.", "#.#"), listOf("..#", ".#.", "##.", "##.", "..."), listOf(".#.", "###", ".#.", "###", ".#."))
private val SEVEN_L = listOf("#####", "#####", "...##", "..##.", "..##.", ".##..", ".##..")
private val ROLL_L = listOf(listOf("...##", "..#..", ".#.#.", "##.##", "##.##", ".....", "....."), listOf("..#..", ".###.", "#####", "#####", ".###.", "..#..", "....."), listOf("#####", "#####", ".....", "#####", "#####", ".....", "....."))

private fun slotsS(b: Buf, t: Double) {
    val u = t % 1900
    val won = u > 900
    for (i in 0..2) {
        val stop = u > 350 + i * 250
        b.ink(if (stop) Ink.RED else Ink.SILVER) { b.sprite(if (stop) SEVEN_S else ROLL_S[(tk(t, 70.0) + i) % 3], 7 + i * 4, 1, if (won) (if (tk(t, 120.0) % 2 == 0) 1.0 else 0.6) else 0.85) }
    }
    if (won) b.ink(Ink.AMBER) { for (k in 0..4) { val q = ((u - 900) / 600 + k * 0.23) % 1.0; b.put(5 + k * 3 + k % 2, 18 + flr(q * 6), 0.9) } }
}

private fun slots(b: Buf, t: Double) {
    val s = pop(t)
    val won = t > 1120
    val body = box(rnd(12 - 10 * s), 5, rnd(12 + 8.5 * s), 19).add(Mask().rect(5, 3, 16, 4))
    b.ink(Ink.RED) { b.shade(body, 0.42) }
    b.ink(Ink.YELLOW) { for (x in 4..18 step 2) b.set(x, 18, if (won && (x / 2 + tk(t, 90.0)) % 2 == 0) 1.0 else 0.2) }
    // the arm goes down and springs back
    val ly = if (t < 180) 6 else if (t < 420) 6 + rnd(8 * ease((t - 180) / 150)) else max(6, 14 - tk(t - 420, 40.0))
    b.ink(Ink.SILVER) { b.line(21, 13, 22, ly, 0.6) }
    b.ink(Ink.YELLOW) { b.disc(22.0, ly.toDouble(), 1.2, 1.0) }
    if (t < 140) return
    for (i in 0..2) {
        val x0 = 2 + i * 6
        for (y in 7..16) for (x in x0..x0 + 5) if (x0 + 5 != x || i < 2) b.set(x + 1, y, 0.0)
        val at = 600 + i * 250.0
        val stop = t >= at
        if (stop) {
            val hop = if (t < at + 70) 1 else 0
            b.ink(if (won && tk(t, 110.0) % 2 == 0) Ink.YELLOW else Ink.WHITE) { for (r in SEVEN_L.indices) for (c in 0..4) if (SEVEN_L[r][c] == '#') b.set(x0 + 1 + c, 8 + r + hop, if (won && tk(t, 110.0) % 2 == 1) 0.65 else 1.0) }
        } else {
            val run = t / 45 + i * 3
            for (k in -1..1) {
                val y = 8 + k * 8 + rnd(run % 8)
                val sym = ROLL_L[Math.floorMod(flr(run / 8) - k + i, 3)]
                b.ink(Ink.any(flr(run / 8) - k + i)) { for (r in sym.indices) if (y + r in 7..16) for (c in 0..4) if (sym[r][c] == '#') b.set(x0 + 1 + c, y + r, 0.6) }
            }
        }
    }
    if (won) b.ink(Ink.AMBER) { for (k in 0..6) { val q = ((t - 1120) / 420 + k * 0.29) % 1.0; b.put(6 + k * 2, 20 + flr(q * 5), 1.0) } }
}

// --- gift: a party popper goes off, streamers and confetti fly -----------------------------------------------------------------------------------------------

private fun popperS(b: Buf, t: Double) {
    val u = t % 1200
    b.ink(Ink.AMBER) { for ((x, y) in listOf(5 to 21, 6 to 20, 6 to 21, 7 to 19, 7 to 20, 7 to 21, 8 to 18, 8 to 19, 8 to 20, 8 to 21)) b.put(x + 1, y, if ((x + y) % 2 == 0) 0.9 else 0.45) }
    for (k in 0..7) {
        val q = u / 1200 + 0.12
        val v = 5 + 9 * hash(k * 7)
        val x = 10 + v * q
        val y = 18.0 - (4 + 5 * hash(k * 3)) * q + 9 * q * q
        b.ink(Ink.any(k)) { b.put(rnd(x), rnd(y), 1.0 - 0.5 * q) }
    }
}

private fun popper(b: Buf, t: Double) {
    val s = pop(t)
    val bang = 320.0
    val u = t - bang
    val kick = if (u in 0.0..120.0) -1.0 else 0.0
    val cone = Mask().poly(3.0 + kick, 21.5, 3.0 + 4.0 * s + kick, 9.5, 3.0 + 12.0 * s + kick, 17.5)
    b.ink(Ink.AMBER) { b.shade(cone, 0.75) }
    for (i in cone.m.indices) if (cone.m[i] && t >= 140 && flr(((i % 25) - (i / 25) + 40) / 2.6) % 2 == 0) { b.a[i] *= 0.5f; b.c[i] = Ink.MAGENTA }
    if (u < 0) return
    if (u < 130) b.ink(Ink.WHITE) { b.disc(12.0, 12.0, 3.2, 1.0 - u / 200) }
    // streamers uncurl
    for ((i, a) in doubleArrayOf(-1.35, -0.8, -0.25).withIndex()) {
        val len = 13 * ease(u / 420)
        b.pen = intArrayOf(Ink.CYAN, Ink.YELLOW, Ink.PINK)[i]
        var r = 1.0
        while (r < len) { val w = 1.3 * sin(r * 1.1 - u / 160); b.dot(11.5 + r * cos(a) - w * sin(a), 12.5 + r * sin(a) + w * cos(a), 0.85); r += 0.6 }
    }
    // confetti up and over
    for (k in 0..13) {
        val a = -1.6 + 1.6 * hash(k * 3)
        val v = 9 + 9 * hash(k * 7)
        val q = (u / 1000).coerceAtMost(1.4)
        b.ink(Ink.any(k)) { val x = rnd(11.5 + v * q * cos(a) * 1.2); val y = rnd(12.5 + v * q * sin(a) * 1.5 + 13 * q * q); b.put(x, y, 0.95); if ((tk(t, 100.0) + k) % 2 == 0) b.put(x + 1, y, 0.7) }
    }
}

// --- gift: a box shakes, the lid flies open and a jester bounces out on a spring -------------------------------------------------------------------------------

private fun jackS(b: Buf, t: Double) {
    val u = t % 1300
    val h = if (u < 120) 0 else if (u > 1180) 1 else rnd(2.4 + 0.9 * sin((u - 120) / 90) * exp(-(u - 120) / 400))
    b.ink(Ink.BLUE) { for (y in 22..24) for (x in 9..15) b.put(x, y, if (x == 12) 0.9 else 0.5) }
    b.ink(Ink.SILVER) { for (y in 22 - h..21) b.put(12 + (if (y % 2 == 0) 1 else -1), y, 0.7) }
    if (h > 0) {
        b.ink(Ink.SKIN) { for (dx in -1..1) for (dy in -1..0) b.put(12 + dx, 21 - h + dy, 0.9) }
        b.ink(Ink.RED) { b.put(10, 19 - h, 0.9); b.put(14, 19 - h, 0.9); b.put(11, 19 - h, 0.6); b.put(13, 19 - h, 0.6) }
        b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) b.put(12 + s * 3, 20 - h, 0.9) }
    }
}

private fun jack(b: Buf, t: Double) {
    val s = pop(t)
    val open = t >= 430
    val shake = if (t in 180.0..430.0) (if (tk(t, 50.0) % 2 == 0) 1 else -1) else 0
    val u = t - 430
    if (open) {
        val h = 8.5 * (1 - exp(-u / 70) * cos(u / 75)) + 1.2 * sin(u / 75) * exp(-u / 600)
        val hy = 17 - h
        val sway = 1.3 * sin(u / 150)
        // the spring
        b.ink(Ink.SILVER) { var y = 16.0; while (y > hy + 3) { b.dot(12 + sway * (16 - y) / 10 + 2.2 * sin(y * 2.1 + h * 0.6), y, 0.8); y -= 0.35 } }
        val cx = rnd(12 + sway)
        val cy = rnd(hy)
        val holes = Mask().cells(cx - 2, cy - 1, cx - 2, cy, cx + 2, cy - 1, cx + 2, cy, cx - 1, cy + 3, cx, cy + 3, cx + 1, cy + 3)
        val head = Mask().circle(cx.toDouble(), cy + 0.5, 4.2).cut(holes)
        // a hat with two horns and bells
        val x = cx.toDouble()
        val y = cy.toDouble()
        b.ink(Ink.SKIN) { b.shade(head, 0.8, holes, over = true) }
        val hat = Mask()
        for (sx in intArrayOf(-1, 1)) hat.seg(x + sx * 1.5, y - 4.0, x + sx * 4.5, y - 6.5, 3.0).seg(x + sx * 4.5, y - 6.5, x + sx * 6.5, y - 4.0, 2.0)
        hat.rect(cx - 3, cy - 4, cx + 3, cy - 3)
        b.front(hat, 0.7, Ink.MAGENTA)
        b.ink(Ink.RED) { b.set(cx, cy + 1, 1.0); b.set(cx - 1, cy + 1, 0.8); b.set(cx + 1, cy + 1, 0.8) }
        b.ink(Ink.YELLOW) { for (sx in intArrayOf(-1, 1)) for (k in 0..1) b.set(cx + sx * 7 - (if (sx > 0) k else -k), cy - 2 + (if ((tk(t, 120.0) % 2 == 0) == (sx > 0)) 1 else 0), 1.0) }
    }
    val bx = box(rnd(12 - 6.5 * s) + shake, 16, rnd(12 + 6.5 * s) + shake, 23)
    b.front(bx, 0.6, Ink.BLUE)
    if (t >= 140) b.ink(Ink.YELLOW) { for ((x, y) in listOf(12 to 17, 11 to 18, 12 to 18, 13 to 18, 10 to 19, 11 to 19, 12 to 19, 13 to 19, 14 to 19, 11 to 20, 12 to 20, 13 to 20, 11 to 21, 13 to 21)) b.set(x + shake, y, 0.95) }
    if (!open) b.ink(Ink.SKY) { b.shade(Mask().rect(rnd(12 - 7.5 * s) + shake, 14, rnd(12 + 7.5 * s) + shake, 15), 0.85, over = true) }
    else b.ink(Ink.SKY) { b.shade(Mask().seg(19.5, 16.0, 22.5, 11.0, 1.8), 0.85, over = true) }
}

// --- king: the chess king comes down with a thump, the pawn topples --------------------------------------------------------------------------------------------------

private val KING_S = listOf("..#..", ".###.", "#.#.#", "#####", ".###.", "#####")

private fun chessS(b: Buf, t: Double) {
    val n = tk(t, 420.0)
    val k = intArrayOf(0, 1, 2, 3, 2, 1)[n % 6]
    val hop = if (t % 420 < 120) 1 else 0
    b.ink(Ink.AMBER) { b.sprite(KING_S, 7 + k * 2, 1 - hop, 0.85) }
    b.ink(Ink.SILVER) { for (x in 5..18) for (y in 20..23) if (((x - 5) / 2 + (y - 20) / 2) % 2 == 0) b.put(x, y, 0.5) }
}

private fun chess(b: Buf, t: Double) {
    val hit = 330.0
    val d = if (t < hit) -rnd(14 * (1 - (t / hit).pow(2))) else 0
    // the board
    b.ink(Ink.SILVER) { for (x in 0..24) for (y in 22..24) b.put(x, y, if (((x + 1) / 3 + (y - 22) / 2) % 2 == 0) 0.5 else 0.15) }
    // the pawn at its corner falls away
    val a = 1.35 * ease((t - hit - 40) / 420)
    fun pawn(x: Double, y: Double): Boolean {
        val rx = (x - 20.5) * cos(a) + (y - 21.5) * sin(a)
        val ry = -(x - 20.5) * sin(a) + (y - 21.5) * cos(a)
        val px = rx + 2.8 // its middle is 2.8 left of the corner it turns on
        return (ry in -1.6..0.3 && abs(px) <= 2.8) || (ry in -6.5..-1.6 && abs(px) <= 1.1) || hypot(px, ry + 8.2) <= 2.3
    }
    b.ink(Ink.VIOLET) { b.shade(mask { x, y -> y < 22 && pawn(x.toDouble(), y.toDouble()) }, 0.7) }
    val k = Mask().rect(3, 20 + d, 14, 21 + d).rect(4, 18 + d, 13, 19 + d)
        .poly(6.0, 18.0 + d, 11.0, 18.0 + d, 10.4, 11.0 + d, 6.6, 11.0 + d).rect(5, 10 + d, 12, 11 + d)
        .rect(6, 8 + d, 11, 9 + d).rect(5, 7 + d, 12, 7 + d).rect(4, 5 + d, 13, 6 + d).rect(8, 0 + d, 9, 4 + d).rect(7, 2 + d, 10, 2 + d)
    b.ink(Ink.AMBER) { b.shade(k, 0.75, over = true) }
    if (d == 0) b.ink(Ink.BROWN) { for (x in 6..11) b.set(x, 10, 0.25) }
    if (t > hit) {
        val q = (t - hit) / 260
        if (q < 1) b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) for (j in 0..2) b.dot(8.5 + s * (6 + q * 6), 20.5 - j * q * 2.5, 0.8 * (1 - q)) }
        val g = 22 - (t - 700) / 22
        if (t > 700) b.ink(Ink.WHITE) { Grid.each { x, y -> if (k[x, y] && abs(y + x * 0.5 - g) < 0.9) b.set(x, y, 1.0) } }
    }
}

// --- bolt: a plug goes into its socket and sparks leap ---------------------------------------------------------------------------------------------------------------------

private fun arc(b: Buf, x0: Int, y0: Int, x1: Int, y1: Int, seed: Int, v: Double) {
    var px = x0
    var py = y0
    val n = 5
    for (i in 1..n) {
        val jx = if (i == n) 0.0 else (hash(seed * 7 + i) - 0.5) * (if (abs(y1 - y0) > abs(x1 - x0)) 5 else 1)
        val jy = if (i == n) 0.0 else (hash(seed * 5 + i + 9) - 0.5) * (if (abs(x1 - x0) > abs(y1 - y0)) 5 else 1)
        val x = rnd(x0 + (x1 - x0) * i / n.toDouble() + jx)
        val y = rnd(y0 + (y1 - y0) * i / n.toDouble() + jy)
        b.line(px, py, x, y, v)
        px = x; py = y
    }
}

private fun plugS(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (x in intArrayOf(6, 18)) { b.put(x, 4, 0.9); b.put(x, 5, 0.6); b.put(x, 6, 0.4) } }
    b.ink(Ink.CYAN) { arc(b, 7, 4, 17, 4, tk(t, 70.0), 0.9) }
}

private fun plug(b: Buf, t: Double) {
    val on = t >= 520
    val dx = if (on) 0 else -rnd(8 * (1 - ((t - 120) / 400).coerceIn(0.0, 1.0).pow(2)))
    val sock = box(15, 5, 22, 19)
    val holes = Mask()
    if (!on) holes.rect(15, 9, 17, 9).rect(15, 15, 17, 15)
    b.ink(Ink.SILVER) { b.shade(sock.cut(holes), if (on) 0.75 else 0.5, holes) }
    if (!on) b.ink(Ink.AMBER) { b.shade(Mask().rect(11 + dx, 9, 15 + dx, 9).rect(11 + dx, 15, 15 + dx, 15), 0.95) }
    b.ink(Ink.RED) { b.shade(Mask().circle(9.0 + dx, 12.0, 4.6).cut(Mask().rect(11 + dx, 0, 24, 24)).add(Mask().rect(8 + dx, 7, 12 + dx, 17)), 0.65) }
    b.ink(Ink.RED) { for (x in 0..5 + dx) b.dot(x.toDouble(), 12 + 1.2 * sin(x * 0.9 + t / 300) * (5 - x + 1) / 5.0, 0.7) }
    if (!on) return
    // sparks leap out of the joint, the current runs round
    b.pen = Ink.YELLOW
    val k = tk(t, 80.0)
    if (t < 620) b.ink(Ink.WHITE) { b.disc(13.5, 12.0, 4.5, 1.0) }
    val ends = listOf(13 to 1, 8 to 2, 18 to 2, 13 to 23, 7 to 22, 18 to 22)
    for (j in 0..2) { val (x, y) = ends[(k + j * 2 + j / 2) % 6]; b.ink(if (j == 1) Ink.CYAN else Ink.YELLOW) { arc(b, 13, if (y < 12) 6 else 18, x, y, k + j * 13, 1.0) } }
    b.ink(Ink.GREEN) { for (y in 11..13) for (x in 18..20) b.set(x, y, if (k % 2 == 0) 1.0 else 0.7) } // its lamp is on
}

// --- gem: a chest opens, light and a jewel come out of it -----------------------------------------------------------------------------------------------------------------------

private val JEWEL = listOf(".#####.", "#######", ".#####.", "..###..", "...#...")

private fun chestS(b: Buf, t: Double) {
    val open = t % 1500 > 300
    b.ink(Ink.BROWN) { for (y in 21..23) for (x in 8..16) b.put(x, y, if (x == 12) 0.95 else 0.55) }
    val ly = if (open) 18 else 20
    b.ink(Ink.AMBER) { for (x in 8..16) b.put(x, ly, 0.75); if (!open) for (x in 9..15) b.put(x, 19, 0.5) }
    if (open) for ((i, x) in intArrayOf(9, 11, 13, 15).withIndex()) b.ink(Ink.any(i * 2 + 1)) { b.put(x, 20, 0.6 + 0.4 * sin(t / 120 + i * 1.7)) }
    b.ink(Ink.ICE) { for ((i, x) in intArrayOf(7, 12, 17).withIndex()) b.plus(x, 3 + i % 2, if (open) max(0.0, sin(t / 200 + i * 2)) else 0.25) }
}

private fun chest(b: Buf, t: Double) {
    val s = pop(t)
    val open = t >= 480
    val jig = if (t in 260.0..480.0 && tk(t, 55.0) % 2 == 0) 1 else 0
    val u = t - 480
    val half = 9.5 * s
    val l = rnd(12 - half)
    val r = rnd(12 + half)
    if (open) {
        // the light fans out of it
        val g = up(u, 0.0, 250.0)
        b.ink(Ink.YELLOW) { Grid.each { x, y -> if (y < 15) { val a = atan2(x - 12.0, 19.0 - y); if (abs(a) < 0.95 * g && flr((a + 2 + t / 2600) * 5.5) % 2 == 0) b.put(x, y, 0.3 * g) } } }
        b.front(box(l + 1, 9, r - 1, 11), 0.5, Ink.BROWN) // the lid leans back
        b.ink(Ink.AMBER) { for (x in l + 3..r - 3) b.set(x, 12, 0.0) }
        // gold heaped to the brim, the jewel over it
        for (x in l + 1..r - 1) b.ink(Ink.AMBER) { b.set(x, 14, 0.75 + 0.25 * sin(x * 2.3 + t / 90)); if (x % 3 != 0) b.set(x, 13, 0.6) }
        val jy = rnd(9 - 7 * ease(u / 450))
        val jewel = Mask()
        for (rr in JEWEL.indices) for (c in 0..6) if (JEWEL[rr][c] == '#') jewel[9 + c, jy + rr] = true
        b.front(jewel, 0.85, Ink.CYAN)
        b.ink(Ink.WHITE) { b.set(10 + tk(t, 120.0) % 5, jy + 1, 1.0) }
    } else {
        b.ink(Ink.BROWN) { b.shade(Mask().ellipse(12.0, 13.5 - jig, half, 5.5).cut(Mask().rect(0, 14 - jig, 24, 24)), 0.6) }
    }
    b.ink(Ink.BROWN) { b.shade(Mask().rect(l, 15, r, 21), 0.6, over = true) }
    if (!open) for (x in l..r) b.set(x, 14, if (jig == 1) 0.0 else 0.12)
    b.ink(Ink.AMBER) { for (x in intArrayOf(l + 2, r - 2)) for (y in 15..21) b.set(x, y, 0.9); b.shade(Mask().rect(11, 15, 13, 17), 1.0, over = true) }
    b.set(12, 16, 0.0)
}

// --- smoke: a pipe, rings rise out of its bowl ------------------------------------------------------------------------------------------------------------------------------------------

private fun pipeS(b: Buf, t: Double) {
    for (j in 0..1) {
        val q = (t / 1900 + 0.15 + j / 2.0) % 1.0
        b.oval(5 + 13 * q, 4.5 - 0.8 * q, 0.8 + 2.2 * q, 0.8 + 1.7 * q, 0.85 * min(1.0, (1 - q) * 2.5))
    }
}

private fun pipe(b: Buf, t: Double) {
    val s = pop(t)
    val puff = t % 560 < 180
    val bowl = box(13, rnd(13 + 4 * (1 - s)), 20, 21).add(Mask().rect(12, 13, 21, 14))
    b.ink(Ink.BROWN) { b.shade(Mask().seg(14.0, 20.0, 9.0, 19.0, 2.6).seg(9.0, 19.0, 3.5, 13.5, 2.2).rect(2, 12, 4, 13).add(bowl), 0.65) }
    if (t < 140) return
    b.ink(Ink.ORANGE) { for (x in 14..19) b.set(x, 13, if (puff) 1.0 else 0.6) }
    b.ink(Ink.AMBER) { for (y in 15..19) b.a[y * 25 + 14] = min(1.0f, b.a[y * 25 + 14] * 1.4f) }
    // rings, wider and fainter as they climb
    for (j in 0..3) {
        val u = t - 140 - j * 620
        if (u < 0) continue
        val q = u / 1300
        if (q > 1) continue
        b.ink(Ink.SILVER) { b.oval(16.5 - 5.5 * q, 10.5 - 8.5 * q, 1.8 + 4.2 * q, 0.7 + 1.1 * q, 0.95 * (1 - 0.5 * q)) }
    }
}

// --- blood: a mouth opens on two fangs, a drop runs off one ----------------------------------------------------------------------------------------------------------------------------------

private fun fangsS(b: Buf, t: Double) {
    b.ink(Ink.RED) { for (x in 7..17) b.put(x, 18, 0.55) }
    b.ink(Ink.WHITE) { for (x in intArrayOf(9, 15)) { for (dx in -1..1) b.put(x + dx, 19, 0.9); for (dx in 0..1) b.put(x - dx * (if (x < 12) 1 else -1), 20, 0.9); b.put(x, 21, 0.9) }; for (x in 11..13) b.put(x, 19, 0.5) }
    b.ink(Ink.RED) { for ((i, x) in intArrayOf(9, 15).withIndex()) { val q = ((t + 250 + i * 550) % 1100) / 1100; b.dot(x.toDouble(), 21.6 + 2.6 * q * q, 1.0) } }
}

private fun fangs(b: Buf, t: Double) {
    val open = ease((t - 80) / 320)
    val ry = 2.0 + 4.5 * open
    // the upper lip is flat with a dip, the lower one hangs round
    val mouth = mask { x, y -> val u = (x - 12) / 9.2; abs(u) < 1 && y >= 11 - ry * (1 - u * u).pow(0.28) && y <= 11 + (ry + 0.5) * (1 - u * u).pow(0.5) }
    val lips = mask { x, y -> val u = (x - 12) / 11.4; abs(u) < 1 && y >= 11 - (ry + 2.4) * (1 - u * u).pow(0.4) + 1.2 * exp(-(u * 7).pow(2)) && y <= 11 + (ry + 3.0) * (1 - u * u).pow(0.5) }
    b.ink(Ink.RED) { b.shade(lips.cut(mouth), 0.65, mouth) }
    // the teeth stand on the gums, inside the mouth
    b.ink(Ink.WHITE) {
        Grid.each { x, y ->
            if (!mouth[x, y]) return@each
            val upper = y - (11 - ry)
            val lower = 11 + (ry + 0.5) * (1 - ((x - 12) / 9.2).pow(2)).pow(0.5) - y
            val d = min(abs(x - 7), abs(x - 17))
            val fang = d <= 1 && upper < (if (d == 0) 9.0 else 5.5) * (0.35 + 0.65 * open)
            if (fang) b.set(x, y, if (d == 0) 1.0 else 0.8)
            else if (upper < 2.6 && x in 9..15) b.set(x, y, if (x % 2 == 0) 0.45 else 0.7)
            else if (lower < 2.0 && x in 8..16 && open > 0.6) b.set(x, y, if (x % 2 == 0) 0.35 else 0.55)
        }
    }
    if (t < 500) return
    // the drop swells on the right fang, falls and splashes; another follows
    b.pen = Ink.RED
    val u = (t - 500) % 800
    val y0 = 14.5
    if (u < 320) { val r = 0.6 + 1.0 * u / 320; for (y in -1..2) for (x in -1..1) if (hypot(x + 0.0, y - 0.6) <= r) b.set(17 + x, rnd(y0) + y, 1.0) }
    else {
        val y = y0 + 18 * ((u - 320) / 400).pow(2)
        if (y < 22) { b.off(Mask().rect(16, rnd(y) - 1, 18, rnd(y) + 2)); b.shade(Mask().circle(17.0, rnd(y) + 0.5, 1.5).cells(17, rnd(y) - 2), 1.0, over = true) }
        else for (s in intArrayOf(-1, 1)) for (k in 1..2) b.put(17 + s * k, 21 - k % 2, 0.9)
    }
}

// =========== round two: the sun, wishes, notes and searches up to ten looks, each drawn another way ===========================

/** A picture given by rows, a colour for each letter of [keys]. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, v: Double, vararg keys: Pair<Char, Int>) {
    for ((ch, rgb) in keys) ink(rgb) { for (r in rows.indices) for (c in rows[r].indices) if (rows[r][c] == ch) put(x0 + c, y0 + r, v) }
}

// --- sun: a cock, black against the big morning sun, throws its head up and crows ---------------------------------------------

private val COCK_BODY = listOf("...##########.#..", "...##########....", "...#########.....", "....########.....", ".....#####.......", "......#.#........", "......#.#........", "......#.#........", ".....##.##.......")
private val COCK_CALM = listOf(".................", "....#.#.#........", "....#####........", "...######.....##.", ".########....####", "#########...###.#", "...######..###..#", "..#.########.#...") + COCK_BODY
private val COCK_CROWS = listOf("....#.#.#........", "....#####........", "##.######.....##.", ".########....####", "...######...###.#", ".########..###..#", "##.######.###.#..", "....#########..#.") + COCK_BODY
private val COCK_S = listOf("..#....", "ayy..y.", "..yy.yy", "..yyyyy", "..yyyy.", "...a.a.")
private val COCK_S2 = listOf("a.#....", "ayy..y.", "a.yy.yy", "..yyyyy", "..yyyy.", "...a.a.")

private fun cockS(b: Buf, t: Double) {
    val crow = (t % 1200) < 700
    b.art(if (crow) COCK_S2 else COCK_S, 9, 1, 0.8, 'y' to Ink.CREAM, 'a' to Ink.AMBER, '#' to Ink.RED)
    if (crow) b.ink(Ink.YELLOW) { val q = (t % 350) / 350; for (d in -1..1) b.dot(7 - 3 * q, 3 + d * (1 + q), 0.95 * (1 - 0.6 * q)) }
}

private fun cock(b: Buf, t: Double) {
    val crow = t in 450.0..950.0 || t > 1150
    val r = if (t < 140) 11.6 * pop(t) else 12.4
    b.shade(Mask().circle(12.0, 12.0, r), if (crow && tk(t, 100.0) % 2 == 0) 0.9 else 0.7)
    if (t < 70) return
    b.off(mask { _, y -> y >= 20 }) // the ridge of the roof it stands on
    b.ink(Ink.RED) { for (x in 0 until 25) b.put(x, 21, if (x % 3 == 0) 0.2 else 0.6) }
    val bird = if (crow) COCK_CROWS else COCK_CALM
    for (y in bird.indices) for (x in bird[y].indices) if (bird[y][x] == '#') b.set(4 + x, 3 + y, 0.0)
    b.ink(Ink.WHITE) { b.set(10, if (crow) 5 else 6, 1.0) }
}

// --- sun: breakfast seen from above: an egg falls into the pan, its yolk the sun ----------------------------------------------

private fun eggS(b: Buf, t: Double) {
    b.ink(Ink.WHITE) { b.shade(Mask().ellipse(12.0, 20.5, 5.4 + 0.5 * sin(t / 160), 2.5), 0.6) }
    b.off(Mask().ellipse(12.0, 20.5, 2.6, 1.6))
    b.disc(12.0, 20.5, 1.3, 1.0)
    b.ink(Ink.ICE) { for (k in 0..2) { val q = (t / 600 + k / 3.0) % 1.0; b.put(6 + k * 6, rnd(19 - 2 * q), 0.7 * (1 - q)) } }
}

private fun egg(b: Buf, t: Double) {
    val s = pop(t)
    b.ink(Ink.BROWN) { b.shade(Mask().rect(19, 11, 24, 13), 0.7) }
    b.ink(Ink.SILVER) {
        Grid.each { x, y ->
            val d = hypot(x - 10.5, y - 12.0) / s
            if (d <= 10.0) b.set(x, y, if (d > 8.7) 0.7 else 0.12)
        }
    }
    if (t < 260) return
    val q = min(1.0, (t - 260) / 160)
    val w = 0.35 * sin(t / 90)
    val white = Mask().circle(8.5, 10.0, 3.6 * q + w).circle(12.5, 9.5, 3.9 * q).circle(13.3, 14.0, 3.6 * q - w).circle(8.6, 14.8, 3.5 * q + w).circle(10.5, 12.0, 4.6 * q)
    b.ink(Ink.WHITE) { b.shade(white, 0.6, over = true) }
    val yolk = Mask().circle(10.5, 12.0, 2.9 * q)
    b.front(yolk, 0.95, Ink.YELLOW)
    b.ink(Ink.WHITE) { b.set(9, 11, 1.0) }
    // it spits
    b.ink(Ink.CREAM) {
        for (k in 0 until 4) {
            val u = ((t - 300) / 420 + k / 4.0) % 1.0
            val a = k * 1.9 + tk(t - 300 + k * 105, 420.0) * 1.3
            if (t > 450) b.dot(10.5 + (6.5 + 2.5 * u) * cos(a), 12 + (6.5 + 2.5 * u) * sin(a), 0.95 * (1 - u))
        }
    }
}

// --- sun: the heat in numbers: the degrees run up to thirty, hot air trembles under them --------------------------------------

private val DIGIT_SEGS = arrayOf("abcdef", "bc", "abged", "abgcd", "fgbc", "afgcd", "afgedc", "abc", "abcdefg", "abcdfg")

/** A digit 6 wide and 11 high of strokes two cells thick. */
private fun bigDigit(d: Int, x: Int, y: Int): Mask {
    val m = Mask()
    for (c in DIGIT_SEGS[d]) when (c) {
        'a' -> m.rect(x, y, x + 5, y + 1)
        'b' -> m.rect(x + 4, y, x + 5, y + 5)
        'c' -> m.rect(x + 4, y + 5, x + 5, y + 10)
        'd' -> m.rect(x, y + 9, x + 5, y + 10)
        'e' -> m.rect(x, y + 5, x + 1, y + 10)
        'f' -> m.rect(x, y, x + 1, y + 5)
        'g' -> m.rect(x, y + 5, x + 5, y + 5)
    }
    return m
}

private val HOT_S = listOf("###.###.##", "..#.#.#.##", "###.#.#...", "..#.#.#...", "###.###...")

private fun heatS(b: Buf, t: Double) {
    b.ink(if (tk(t, 300.0) % 2 == 0) Ink.ORANGE else Ink.RED) { b.sprite(HOT_S, 8, 1, if (tk(t, 300.0) % 2 == 0) 0.95 else 0.7) }
    b.ink(Ink.ORANGE) { for (x in 5..19) b.dot(x.toDouble(), 20 + 1.3 * sin(x * 0.9 + t / 130), 0.7) }
}

private fun heat(b: Buf, t: Double) {
    val n = if (t < 150) 20 else 20 + min(10, tk(t - 150, 75.0))
    val top = n == 30
    val beat = top && tk(t, 130.0) % 2 == 0
    b.ink(if (n < 24) Ink.YELLOW else if (n < 28) Ink.ORANGE else Ink.RED) {
        b.shade(bigDigit(n / 10, 3, 5), if (beat) 1.0 else 0.75)
        b.shade(bigDigit(n % 10, 11, 5), if (beat) 1.0 else 0.75)
        b.shade(Mask().rect(19, 5, 22, 8).cut(Mask().rect(20, 6, 21, 7)), 0.85)
    }
    b.ink(Ink.ORANGE) {
        for (k in 0..1) for (x in 4..20) b.dot(x.toDouble(), 18.5 + k * 3 + 0.9 * sin(x * 0.8 - t / 110 + k), (if (k == 0) 0.8 else 0.5) * up(n.toDouble(), 19.0, 8.0))
    }
}

// --- sun: drawn by a child's hand in one line: a spiral, then the rays, stroke after stroke -------------------------------------

private fun doodleS(b: Buf, t: Double) {
    val k = tk(t % 1700, 170.0)
    b.ring(12.0, 4.0, 2.0, 0.9, 0.85)
    b.pen = Ink.ORANGE
    val rays = listOf(12 to 0, 15 to 1, 17 to 4, 15 to 7, 12 to 7, 9 to 7, 7 to 4, 9 to 1)
    for ((i, p) in rays.withIndex()) if (i <= k) { b.put(p.first, p.second, 0.95); if (i % 4 == 2) b.put(p.first + (if (i == 2) 1 else -1), p.second, 0.7) }
}

private fun doodle(b: Buf, t: Double) {
    val q = min(1.0, 0.35 + 0.65 * t / 650)
    val turns = 2.0
    val n = 150
    for (i in 0..rnd(n * q)) {
        val u = i / n.toDouble() * turns
        val r = 0.2 + 3.1 * u
        val a = u * 2 * PI - 0.6
        b.dot(12 + r * cos(a), 12 + r * sin(a), 0.9)
    }
    if (q < 1 || t < 700) return
    b.pen = Ink.ORANGE
    for (i in 0 until 9) {
        val on = up(t, 700 + i * 60.0, 60.0)
        if (on <= 0) continue
        val a = i * 2 * PI / 9 - PI / 2
        val end = 8.6 + on * (if (t > 1300 && (i + tk(t, 150.0)) % 2 == 0) 3.4 else 2.6)
        b.soft(12 + 8.6 * cos(a), 12 + 8.6 * sin(a), 12 + end * cos(a), 12 + end * sin(a), 0.95)
    }
}

// --- sun: good morning: the toaster trembles and a smiling toast jumps out ----------------------------------------------------------

private fun toasterS(b: Buf, t: Double) {
    val u = t % 1300
    val up = if (u < 450) 0.0 else 3.2 * abs(sin((u - 450) / 850 * PI))
    b.ink(Ink.AMBER) { val y = rnd(19 - up); for (x in 10..14) for (dy in 0..2) if (!(dy == 0 && (x == 10 || x == 14))) b.put(x, y + dy, 0.85) }
    b.off(Mask().rect(7, 20, 17, 23))
    b.ink(Ink.SILVER) { b.shade(box(7, 21, 17, 24), 0.6) }
}

private fun toaster(b: Buf, t: Double) {
    val s = pop(t)
    val jump = t >= 500
    val u = (t - 500) / 420
    val top = if (!jump) 9 else if (u < 1) rnd(9 - 8 * sin(min(1.0, u) * PI * 0.72)) else 4 + (if (tk(t, 170.0) % 2 == 0) 1 else 0)
    val toast = Mask().rect(7, top + 2, 17, top + 10).ellipse(9.0, top + 1.6, 2.6, 1.9).ellipse(15.0, top + 1.6, 2.6, 1.9).rect(9, top, 15, top + 2)
    val face = Mask()
    if (jump) face.cells(10, top + 3, 10, top + 4, 14, top + 3, 14, top + 4, 10, top + 6, 11, top + 7, 12, top + 7, 13, top + 7, 14, top + 6)
    b.ink(Ink.AMBER) { b.shade(toast.cut(face), 0.75, face) }
    // the toaster in front of it, shaking before the jump
    val dx = if (!jump && t > 220) tk(t, 45.0) % 2 else 0
    val body = box(rnd(12 - 9 * s) + dx, 14, rnd(12 + 9 * s) + dx, 21)
    b.off(wide(body))
    b.ink(Ink.SILVER) { b.shade(body, 0.6, over = true); b.shade(Mask().rect(6, 22, 8, 22).rect(16, 22, 18, 22), 0.4) }
    for (x in 7..17) b.set(x + dx, 16, 0.0)
    b.ink(Ink.RED) { b.set(6 + dx, 19, if (jump) 0.2 else 1.0); b.set(7 + dx, 19, if (jump) 0.2 else 1.0) }
    b.ink(Ink.WHITE) { val y = if (jump) 17 else 20; b.set(19 + dx, y, 1.0); b.set(18 + dx, y, 1.0) }
}

// --- sun: summer: a slice of watermelon, bitten again and again ---------------------------------------------------------------------

private fun melonS(b: Buf, t: Double) {
    val k = tk(t % 1800, 450.0)
    val bites = Mask()
    for (i in 0 until k) bites.circle(8.0 + i * 4, 17.5, 1.7)
    for (y in 18..23) for (x in 4..20) {
        val d = hypot(x - 12.0, (y - 18) * 1.35)
        if (d > 7.6 || bites[x, y]) continue
        b.ink(if (d > 6.4) Ink.GREEN else Ink.RED) { b.put(x, y, if (d > 6.4) 0.95 else if (d > 5.4) 0.0 else 0.65) }
    }
    if (k < 3) { b.set(12, 20, 0.0); b.set(9, 20, 0.0); b.set(15, 20, 0.0) }
}

private fun melon(b: Buf, t: Double) {
    val s = pop(t)
    val cy = 5.5
    val bites = Mask()
    for ((at, x) in listOf(450.0 to 18.0, 800.0 to 11.5, 1150.0 to 5.5)) if (t >= at) bites.circle(x, cy - 0.5, 4.2)
    fun ring(r0: Double, r1: Double) = mask { x, y -> y >= cy && hypot(x - 12.0, y - cy) / s in r0..r1 }
    b.ink(Ink.GREEN) { b.shade(ring(10.6, 12.6), 0.85) }
    val seeds = Mask()
    if (t >= 140) for ((x, y) in listOf(7 to 8, 12 to 8, 17 to 8, 9 to 11, 15 to 11)) seeds.cells(x, y, x, y + 1)
    b.ink(Ink.RED) { b.shade(ring(0.0, 9.0).cut(bites).cut(seeds), 0.65, seeds) }
    // the juice flies at each bite
    for ((at, x) in listOf(450.0 to 18, 800.0 to 12, 1150.0 to 6)) {
        val u = t - at
        if (u in 0.0..300.0) b.ink(Ink.PINK) { for (k in -1..1) b.put(x + rnd(k * (1.5 + u / 100)), rnd(4 - 12 * (u / 300) * (1 - u / 300) + abs(k)), 1.0) }
    }
}

// --- wish: the golden fish in its crown swims up and blows bubbles --------------------------------------------------------------------

private val FISH_S = listOf("..#.#....", "...##...#", ".######.#", "#0#######", ".######.#", "..###...#")

private fun fishS(b: Buf, t: Double) {
    val x = 20 - rnd((t % 2600) / 2600 * 28)
    b.ink(Ink.AMBER) { b.sprite(FISH_S, x, 18, 0.8) }
    b.tint(Ink.YELLOW) { xx, y -> y in 18..19 && xx < x + 6 }
    b.ink(Ink.CYAN) { val q = (t / 700) % 1.0; b.put(x - 2, rnd(20 - 3 * q), 0.7); b.put(x - 3, rnd(22 - 3 * q), 0.4) }
}

private fun fish(b: Buf, t: Double) {
    val s = pop(t)
    val y = 14 + rnd(1.2 * sin(t / 230))
    val w = 1.8 * sin(t / 110)
    val body = Mask().ellipse(9.5, y + 0.0, 7.6 * s, 5.6 * s)
    val tail = Mask().poly(15.0, y + 0.0, 22.5, y - 7.0 + w, 23.5, y - 5.0 + w, 21.0, y + 0.0, 23.5, y + 5.0 + w, 22.5, y + 7.0 + w)
    val holes = Mask()
    if (t >= 140) {
        if (t in 1150.0..1300.0) holes.cells(5, y - 1, 6, y - 1, 7, y - 1) else holes.rect(5, y - 3, 7, y - 1).cut(Mask().cells(6, y - 2))
        holes.cells(2, y + 2, 3, y + 2, 4, y + 2) // the mouth
        holes.cells(12, y - 1, 11, y, 11, y + 1, 12, y + 2, 13, y + 2, 14, y + 2) // the fin at its side
    }
    b.ink(Ink.ORANGE) { b.shade(tail.cut(body), 0.6) }
    b.ink(Ink.AMBER) { b.shade(body.cut(holes), 0.75, holes, over = true) }
    if (t < 140) return
    b.ink(Ink.YELLOW) { // the crown
        val c = Mask().rect(6, y - 8, 12, y - 7)
        for (k in 0..2) c.cells(6 + k * 3, y - 10, 6 + k * 3, y - 9)
        b.front(c, 0.95)
    }
    b.ink(Ink.CYAN) {
        for (k in 0..1) { val q = ((t - 140) / 900 + k / 2.0) % 1.0; b.ring(2.5 + 0.8 * sin(q * 7), y - 1 - q * 9, 0.8, 0.8, 0.95 * (1 - 0.6 * q)) }
    }
}

// --- wish: a ladybird from above: it opens its wing cases and flies off with the wish -------------------------------------------------

private fun ladybirdS(b: Buf, t: Double) {
    val x = 5 + rnd((t % 2400) / 2400 * 14)
    val k = tk(t, 140.0) % 2
    b.ink(Ink.RED) { b.shade(Mask().ellipse(x + 0.0, 4.5, 3.4, 2.4), 0.75) }
    for ((dx, dy) in listOf(-1 to 3, -1 to 6, 1 to 4, 1 to 5)) b.set(x + dx, if (dy > 4) 5 else 4, 0.0)
    b.ink(Ink.SILVER) { b.put(x + 4, 4, 0.8); b.put(x + 4, 5, 0.8); b.put(x + 5, 3, 0.6); for (d in -2..2 step 2) b.put(x + d + k, 7, 0.6) }
}

private fun ladybird(b: Buf, t: Double) {
    val s = pop(t)
    val open = ease((t - 700) / 260)
    val rise = if (t < 1150) 0 else rnd(((t - 1150) / 120).pow(1.5))
    val y0 = 14 - rise
    val legs = tk(t, 110.0) % 2
    b.ink(Ink.SILVER) {
        for (sd in intArrayOf(-1, 1)) {
            if (open == 0.0) for (k in 0..2) b.soft(12.0 + sd * 7, y0 - 4.0 + k * 4, 12.0 + sd * 10.5, y0 - 5.0 + k * 4.5 + (if ((k + legs) % 2 == 0) 1 else 0), 0.6)
            b.soft(12.0 + sd * 1.5, y0 - 10.0, 12.0 + sd * 4.0, y0 - 13.0, 0.7)
        }
        b.shade(Mask().circle(12.0, y0 - 8.5, 3.0 * s), 0.6)
    }
    if (open > 0) { // the cases are up at the sides, the thin wings beat, the body between
        val beat = tk(t, 50.0) % 2
        b.ink(Ink.ICE) { for (sd in intArrayOf(-1, 1)) b.shade(Mask().poly(12.0, y0 - 1.0, 12 + sd * (9.0 - beat * 2), y0 + 4.5, 12 + sd * (7.0 - beat), y0 + 9.0), 0.35) }
        for (sd in intArrayOf(-1, 1)) {
            val cx = 12 + sd * (4.2 + 3.6 * open)
            val cy = y0 - 2.5 * open
            val spots = Mask().circle(cx, cy - 2.6, 1.0).circle(cx, cy + 2.0, 1.0)
            b.front(mask { x, y -> hypot((x - cx - sd * (cy - y) * 0.35) / 3.7, (y - cy) / 6.2) <= 1 }.cut(spots), 0.75, Ink.RED, spots)
        }
        b.front(Mask().ellipse(12.0, y0 + 1.0, 2.3, 6.4), 0.6, Ink.SILVER)
        for (k in 0..2) for (x in 10..14) b.set(x, y0 - 1 + k * 3, 0.0)
        return
    }
    for (sd in intArrayOf(-1, 1)) {
        val half = mask { x, y -> (x - 12) * sd > 0.5 && hypot(x - 12.0, y - y0.toDouble()) <= 8.2 * s }
        val spots = Mask()
        if (t >= 140) for ((x, y) in listOf(3.6 to -4.0, 5.2 to 0.8, 3.0 to 4.6)) spots.circle(12 + sd * x, y0 + y, 1.3)
        b.off(wide(half))
        b.ink(Ink.RED) { b.shade(half.cut(spots), 0.75, spots, over = true) }
    }
    for (y in y0 - 8..y0 + 8) b.set(12, y, 0.0)
}

// --- wish: a crystal ball: mist turns in it, parts, and the wish shines ------------------------------------------------------------------

private fun orbS(b: Buf, t: Double) {
    b.ink(Ink.VIOLET) { b.ring(12.0, 3.5, 3.0, 0.9, 0.6) }
    b.ink(Ink.AMBER) { for (x in 10..14) b.put(x, 7, 0.75) }
    val q = (t % 1400) / 1400
    if (q > 0.35) b.ink(Ink.YELLOW) { b.plus(12, 3, 0.6 + 0.4 * abs(sin(t / 130))) }
    else b.ink(Ink.PINK) { b.dot(12 + 1.5 * cos(t / 90), 3.5 + 1.5 * sin(t / 90), 0.9) }
}

private fun orb(b: Buf, t: Double) {
    val s = pop(t)
    val clear = ease((t - 650) / 350)
    // a cut diamond: a flat top, a point below, dark lines between its faces
    val gem = Mask()
    val faces = Mask()
    if (clear > 0) {
        val r = 5.4 * clear
        gem.poly(12 - r * 0.6, 10 - r * 0.8, 12 + r * 0.6, 10 - r * 0.8, 12 + r, 10 - r * 0.2, 12.0, 10 + r, 12 - r, 10 - r * 0.2)
        if (clear >= 1) for (y in 6..15) for (x in 6..18) if (y == 9) faces[x, y] = true
    }
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - 10.0) / s
        if (d > 9.3) return@each
        if (d > 8.0) b.ink(Ink.VIOLET) { b.set(x, y, if (x + y < 20) 0.95 else 0.6) }
        else {
            // the mist goes round, thinner towards the rim, and leaves
            val a = atan2(y - 10.0, x - 12.0)
            val m = sin(2 * a + d * 0.9 - t / 130)
            if (m > 0.1 && d < 7) b.ink(Ink.PINK) { b.put(x, y, 0.6 * m * (1 - clear)) }
        }
    }
    b.ink(Ink.WHITE) { if (t >= 140) { b.set(7, 6, 1.0); b.set(8, 5, 1.0); b.set(6, 7, 0.8) } }
    if (clear > 0) b.ink(Ink.CYAN) { b.shade(gem.cut(faces), 0.85, faces, over = true) }
    if (clear >= 1) b.ink(Ink.WHITE) { b.plus(if (tk(t, 200.0) % 2 == 0) 8 else 16, 6, 1.0) }
    b.front(Mask().poly(7.0, 19.0, 17.0, 19.0, 19.5, 23.0, 4.5, 23.0), 0.7, Ink.AMBER)
}

// --- note: the strings of a guitar close up, over its sound hole; a pick runs down them ------------------------------------------------------

private fun stringsS(b: Buf, t: Double) {
    for (k in 0..2) {
        val u = ((t - k * 160) % 1100 + 1100) % 1100
        val amp = 1.0 * exp(-u / 260) * sin(u / 24)
        b.ink(intArrayOf(Ink.YELLOW, Ink.CREAM, Ink.ICE)[k]) { for (x in 5..19) b.dot(x.toDouble(), 18.0 + k * 2 + amp * sin((x - 5) / 14.0 * PI), if (u < 300) 0.95 else 0.5) }
    }
}

private fun strings(b: Buf, t: Double) {
    b.ink(Ink.BROWN) {
        Grid.each { x, y ->
            val d = hypot(x - 12.0, y - 12.0)
            if (d > 9.6) b.set(x, y, 0.22)
        }
    }
    b.ink(Ink.AMBER) { b.ring(12.0, 12.0, 8.6, 1.6, 0.5) }
    // four strings across, struck one after another
    val ys = intArrayOf(5, 9, 14, 18)
    for ((k, y) in ys.withIndex()) {
        val at = 200 + k * 130.0
        val round = if (t > 950) t - 750 else t
        val u = round - at
        val amp = if (u > 0) 1.7 * exp(-u / 300) * cos(u / 20) else 0.0
        b.ink(if (u in 0.0..450.0) Ink.YELLOW else Ink.SILVER) {
            for (x in 0 until 25) b.set(x, rnd(y + amp * sin(x / 24.0 * PI)), if (u in 0.0..450.0) 1.0 else 0.8)
        }
    }
    // the pick
    val u = if (t > 950) t - 950 else t - 200
    if (u in 0.0..480.0) b.front(Mask().poly(14.5, 1.0 + u / 27, 20.5, 1.0 + u / 27, 17.5, 6.0 + u / 27), 1.0, Ink.RED)
}

// --- note: a drum: two sticks beat it by turns ------------------------------------------------------------------------------------------------

private fun drumS(b: Buf, t: Double) {
    val k = tk(t, 180.0) % 2
    b.ink(Ink.RED) { for (x in 8..16) for (y in 21..23) b.put(x, y, if ((x + y) % 4 == 0) 0.95 else 0.45) }
    b.ink(Ink.WHITE) { for (x in 8..16) b.put(x, 20, 0.95) }
    b.ink(Ink.AMBER) {
        b.soft(4.0, 18.0 - (if (k == 0) 0 else 1), 9.5, if (k == 0) 19.0 else 16.5, 0.85)
        b.soft(20.0, 18.0 - (if (k == 1) 0 else 1), 14.5, if (k == 1) 19.0 else 16.5, 0.85)
    }
}

private fun drum(b: Buf, t: Double) {
    val s = pop(t)
    val hit = if (t < 200) -1 else tk(t - 200, 190.0)
    val fresh = t >= 200 && (t - 200) % 190 < 100
    val rx = 9.2 * s
    val side = mask { x, y -> abs(x - 12) <= rx && y >= 14 && y <= 20 + 3.0 * kotlin.math.sqrt(max(0.0, 1 - ((x - 12) / rx).pow(2))) }
    b.ink(Ink.RED) { b.shade(side, 0.45) }
    if (t >= 140) b.ink(Ink.YELLOW) { // the cords go zigzag round it
        for (x in 3..21) { val z = abs((x - 3) % 6 - 3); b.set(x, 17 + z + (if (x in 7..17) 1 else 0), 1.0) }
    }
    b.front(Mask().ellipse(12.0, 13.5, rx + 0.6, 2.6), if (fresh) 1.0 else 0.75, Ink.WHITE)
    if (t < 140) return
    for (sd in intArrayOf(-1, 1)) { // a stick waits with its tip up, then comes down
        val down = fresh && (hit % 2 == 0) == (sd < 0)
        val tip = if (down) 12.0 else 3.0
        b.front(Mask().seg(12 + sd * 10.5, if (down) 5.5 else 8.5, 12 + sd * 4.0, tip, 1.5).circle(12.0 + sd * 4.0, tip, 1.5), 0.95, Ink.AMBER)
        if (down) b.ink(Ink.YELLOW) { b.put(12, 10, 1.0); b.put(12 + sd * 2, 8, 1.0); b.put(12 - sd * 2, 9, 1.0) }
    }
}

// --- note: a trumpet: the valves go down one by one, it blares ----------------------------------------------------------------------------------

private val TRUMPET_S = listOf("...#.#.#...#", "...#.#.#..##", "############", "..#.....#.##", "..#######..#")

private fun trumpetS(b: Buf, t: Double) {
    val k = tk(t, 170.0)
    b.ink(Ink.AMBER) { b.sprite(TRUMPET_S, 5, 1, 0.75) }
    b.set(8 + k % 3 * 2, 1, 0.0)
    b.ink(Ink.YELLOW) { val q = (t / 500) % 1.0; for (y in 2..4) b.dot(18 + 3 * q - abs(y - 3) * 0.6, y.toDouble(), 0.95 * (1 - 0.7 * q)) }
}

private fun trumpet(b: Buf, t: Double) {
    val blow = t >= 350
    val beat = blow && (t - 350) % 340 < 130
    val s = pop(t)
    b.pen = Ink.AMBER
    val tube = Mask().rect(1, 10, 15, 11).add(Mask().rect(0, 9, 1, 12))
    val loop = box(3, 10, 14, 17).cut(box(5, 12, 12, 15))
    b.shade(loop, 0.5)
    b.shade(tube, 0.8, over = true)
    val w = if (beat) 8.2 else 7.2
    val bell = mask { x, y -> x in 13..20 && abs(y - 10.5) <= (1.0 + (w - 1) * ((x - 13) / 7.0).pow(2.2)) * s }
    b.front(bell, if (beat) 1.0 else 0.75)
    if (t < 140) return
    val step = if (blow) tk(t - 350, 170.0) % 3 else -1
    for (k in 0..2) { // the valves
        val y = if (k == step) 6 else 4
        b.ink(Ink.SILVER) { b.shade(Mask().rect(5 + k * 3, y + 1, 5 + k * 3, 9), 0.7); b.shade(Mask().rect(4 + k * 3, y, 6 + k * 3, y), 1.0) }
    }
    if (blow) b.ink(Ink.YELLOW) {
        for (j in 0..1) {
            val q = ((t - 350) / 340 + j * 0.5) % 1.0
            for (i in -4..4) { val a = i * 0.16; b.dot(12 + (10 + 3.5 * q) * cos(a), 10.5 + (10 + 3.5 * q) * sin(a), 0.95 * (1 - 0.6 * q)) }
        }
    }
}

// --- note: the play button is pressed: it turns to pause, the song runs round the rim ------------------------------------------------------------

private fun playS(b: Buf, t: Double) {
    val u = t % 2000
    val x = 5 + u / 2000 * 14
    for (k in 5..19) b.put(k, 21, if (k <= x) 0.9 else 0.25)
    b.ink(Ink.WHITE) { b.disc(x, 21.0, 1.1, 1.0) }
    b.ink(Ink.GREEN) { if (u < 350) b.sprite(listOf("#..", "###", "#####", "###", "#.."), 10, 1, 0.9) else { b.sprite(listOf("##.##", "##.##", "##.##", "##.##", "##.##"), 10, 1, if ((t % 500) < 130) 1.0 else 0.65) } }
}

private fun play(b: Buf, t: Double) {
    val s = if (t in 380.0..470.0) 0.88 else pop(t)
    val on = t >= 420
    b.ink(Ink.GREEN) {
        val sign = if (!on) Mask().poly(12 - 4.5 * s, 12 - 7 * s, 12 - 4.5 * s, 12 + 7 * s, 12 + 7.5 * s, 12.0)
        else { val h = if ((t - 420) % 400 < 120) 7 else 6; Mask().rect(7, 12 - h, 10, 12 + h).rect(14, 12 - h, 17, 12 + h) }
        b.shade(sign, 0.85)
    }
    // the rim: how much of the song has gone, a bright bead leading
    val q = if (on) up(t, 420.0, 1150.0) else 0.0
    for (c in Grid.RIM) {
        val a = ((c.angle + PI / 2) / (2 * PI) + 1) % 1.0
        b.ink(Ink.CYAN) { b.put(c.x, c.y, if (a <= q) 0.9 else 0.22) }
    }
    if (on) b.ink(Ink.WHITE) { b.disc(12 + 11.6 * sin(q * 2 * PI), 12 - 11.6 * cos(q * 2 * PI), 1.3, 1.0) }
}

// --- note: a treble clef written in one stroke, then it sways --------------------------------------------------------------------------------------

private val CLEF = listOf(12.2 to 14.6, 10.4 to 14.2, 10.2 to 12.2, 12.0 to 10.8, 14.6 to 11.2, 16.0 to 13.4, 15.2 to 16.2, 12.6 to 17.6, 9.4 to 17.0, 7.2 to 14.6, 7.2 to 11.4, 9.4 to 8.6,
    12.4 to 6.2, 14.2 to 3.8, 13.8 to 1.6, 12.4 to 1.2, 11.2 to 3.2, 11.6 to 8.0, 12.8 to 16.0, 13.4 to 20.4, 12.2 to 22.6, 10.2 to 22.4, 9.4 to 20.8)
private val CLEF_S = listOf("..##.", "..#.#", "..##.", ".##..", "#.##.", "#.#.#", ".###.", "..#..")

private fun clefS(b: Buf, t: Double) {
    val k = min(8, 3 + tk(t % 1500, 90.0))
    b.sprite(CLEF_S.take(k), 10, 0, 0.9)
    b.ink(Ink.SILVER) { for (y in intArrayOf(18, 20, 22)) for (x in 5..19) b.put(x, y, 0.2) }
    b.ink(Ink.CYAN) { for (i in 0..2) { val x = 18 - ((t / 110).toInt() + i * 5) % 15; b.put(x, 19 + i, 0.95); b.put(x + 1, 19 + i, 0.95); b.put(x + 1, 18 + i, 0.7) } }
}

private fun clef(b: Buf, t: Double) {
    val done = t >= 750
    val q = min(1.0, 0.25 + t / 1000)
    val n = (CLEF.size - 1) * q
    val m = Mask()
    for (i in 0 until CLEF.size - 1) {
        if (i >= n) break
        val f = min(1.0, n - i)
        val (x0, y0) = CLEF[i]
        val (x1, y1) = CLEF[i + 1]
        m.seg(x0, y0, x0 + (x1 - x0) * f, y0 + (y1 - y0) * f, 1.9)
    }
    b.ink(Ink.SILVER) { for (k in 0..4) for (x in 0 until 25) b.put(x, 6 + k * 3, 0.12) }
    val beat = done && (t - 750) % 420 < 130
    b.off(wide(m))
    b.shade(m, if (beat) 1.0 else 0.8, over = true)
    if (!done) { // the pen's point
        val i = min(CLEF.size - 2, n.toInt())
        val f = n - i
        b.ink(Ink.WHITE) { b.disc(CLEF[i].first + (CLEF[i + 1].first - CLEF[i].first) * f, CLEF[i].second + (CLEF[i + 1].second - CLEF[i].second) * f, 1.2, 1.0) }
    } else b.ink(Ink.PINK) { listOf(4 to 8, 20 to 6, 20 to 18, 4 to 19).forEachIndexed { i, (x, y) -> b.plus(x, y, 0.95 * max(0.0, sin((t - 750) / 130 - i * 1.4))) } }
}

// --- search: a detective in a hat and a raised collar: the eyes go left, right, and he has it --------------------------------------------------------

private val HAT_S = listOf("...#####...", "..#######..", "..0000000..", "..#######..", "###########")

private fun sleuthS(b: Buf, t: Double) { // the word wears a hat and a moustache
    val dx = intArrayOf(0, -1, 0, 1)[tk(t, 350.0) % 4]
    b.ink(Ink.BROWN) { b.sprite(HAT_S, 7 + dx, 1, 0.75) }
    b.sprite(listOf(".###...###.", "#####.#####", "#...###...#"), 7 + dx, 18, 0.7)
}

private fun sleuth(b: Buf, t: Double) {
    val got = t >= 1150
    val look = if (t < 300 || got) 0 else if (t < 720) -1 else 1
    b.ink(Ink.SKIN) { for (y in 9..21) for (x in 5..19) if (hypot((x - 12) / 7.4, (y - 13) / 8.4) <= 1) b.set(x, y, 0.32) }
    // the hat: crown, a dark band, the brim
    val y = if (got) -1 else 0
    b.front(Mask().rect(7, 1 + y, 17, 5 + y).cut(Mask().cells(7, 1 + y, 17, 1 + y, 12, 1 + y)), 0.7, Ink.BROWN)
    b.front(Mask().rect(2, 7 + y, 22, 8 + y), 0.95, Ink.BROWN)
    if (t < 140) return
    for (cx in intArrayOf(7, 14)) { // the eyes, four wide, with a big pupil
        b.ink(Ink.WHITE) { for (dx in 0..3) for (yy in 11..13) b.set(cx + dx, yy, 1.0) }
        for (dx in 1..2) for (yy in 12..13) b.set(cx + dx + look, yy, 0.0)
    }
    b.off(Mask().rect(8, 16, 16, 16).rect(7, 17, 10, 17).rect(14, 17, 17, 17)) // the moustache
    // the collar up to the cheeks
    b.front(Mask().poly(1.0, 14.0, 12.0, 24.5, 1.0, 24.5).poly(23.0, 14.0, 12.0, 24.5, 23.0, 24.5), 0.65, Ink.AMBER)
    if (got) b.ink(Ink.YELLOW) { for ((x, yy) in listOf(3 to 4, 21 to 4)) b.plus(x, yy, if (tk(t, 110.0) % 2 == 0) 1.0 else 0.5) }
}

// --- search: a fingerprint close up; the scanner's line goes down it, and it matches ------------------------------------------------------------------

private fun ridge(x: Int, y: Int): Boolean {
    val d = if (y < 13) hypot((x - 12) * 1.0, (y - 13) * 0.9) else hypot((x - 12) * 1.0, (y - 13) * 0.35)
    val a = atan2(y - 13.0, x - 12.0)
    if (((x - 12) / 8.8).pow(2) + ((y - 12) / 11.6).pow(2) > 1) return false
    return rnd(d) % 2 == 0 && hash(rnd(d) * 17 + rnd(a * 2.2) * 5) > 0.13
}

private fun printS(b: Buf, t: Double) {
    val y0 = 17 + (t % 1200) / 1200 * 7
    for (y in 17..24) for (x in 6..18) {
        val d = rnd(hypot(x - 12.0, (y - 23) * 1.0))
        if (d in 1..6 && d % 2 == 0 && y <= 23) b.put(x, y, if (y < y0) 0.9 else 0.45)
    }
    b.ink(Ink.CYAN) { for (x in 4..20) b.put(x, rnd(y0), 0.55) }
    b.ink(Ink.CYAN) { for (sd in intArrayOf(-1, 1)) { b.put(12 + sd * 5, 2, 0.8); b.put(12 + sd * 4, 2, 0.8); b.put(12 + sd * 5, 3, 0.8) } }
}

private fun print(b: Buf, t: Double) {
    val line = 1 + (t - 150) / 40
    val match = t >= 1150
    b.ink(if (match) Ink.GREEN else Ink.CYAN) {
        Grid.each { x, y -> if (ridge(x, y)) b.put(x, y, if (match) (if (tk(t, 120.0) % 2 == 0) 1.0 else 0.65) else if (t > 150 && y < line) 0.9 else 0.42) }
    }
    if (t > 150 && !match && line < 24) b.ink(Ink.WHITE) { for (x in 0 until 25) { b.set(x, rnd(line), 1.0); b.set(x, rnd(line) + 1, 0.0) } }
}

// --- search: a metal detector sweeps over the sand, beeps, and a coin shines under it -----------------------------------------------------------------------

private fun detectorS(b: Buf, t: Double) {
    val x = 12 + 6 * sin(t / 420)
    val near = abs(x - 16) < 2.5
    b.ink(Ink.SILVER) { for (d in -2..2) b.dot(x + d, 19.0, 0.85); b.soft(x, 18.0, x + 2, 17.0, 0.6) }
    b.ink(Ink.BROWN) { for (k in 4..20) b.put(k, 22, 0.3) }
    b.ink(Ink.YELLOW) { for (d in 15..17) b.put(d, 22, if (near) 1.0 else 0.35); if (near && tk(t, 90.0) % 2 == 0) { b.put(16, 20, 1.0); b.put(14, 21, 0.8); b.put(18, 21, 0.8) } }
}

private fun detector(b: Buf, t: Double) {
    val found = t >= 900
    val x = 9 + 5 * cos(min(t, 900.0) / 900 * 2 * PI)
    val lit = found && tk(t, 110.0) % 2 == 0
    b.ink(Ink.BROWN) { Grid.each { xx, y -> if (y >= 16) b.set(xx, y, if (y == 16) 0.55 else 0.14) } }
    // the rod up to the hand with its box, the ring of the coil over the sand
    b.ink(Ink.SILVER) {
        b.shade(Mask().seg(x, 12.0, x + 9, 0.0, 1.8), 0.7)
        b.front(Mask().rect(rnd(x) + 5, 2, rnd(x) + 9, 5), 0.8)
        val hole = Mask().ellipse(x, 12.0, 4.2, 1.2)
        val coil = Mask().ellipse(x, 12.0, 6.6, 2.6)
        b.off(wide(coil))
        b.ink(if (lit) Ink.RED else Ink.SILVER) { b.shade(coil.cut(hole), if (lit) 1.0 else 0.75, hole, over = true) }
    }
    if (!found) return
    // a coin lies there and comes up
    val r = 4.0 * ease((t - 850) / 250)
    val coin = Mask().circle(14.0, 20.0, r)
    val mark = if (r > 3.5) Mask().rect(14, 18, 14, 22) else Mask()
    b.front(coin.cut(mark), 0.95, Ink.YELLOW, mark)
}

// --- search: three cups on a table: the ball goes under one, they change places, there it is ----------------------------------------------------------------------

private fun cupM(cx: Double, y: Double) = mask { x, yy -> yy >= rnd(y) && yy <= rnd(y) + 8 && yy != rnd(y) + 6 && abs(x - rnd(cx)) <= (if (yy > rnd(y) + 3) 3 else 2) }

private fun cupsS(b: Buf, t: Double) {
    val k = tk(t, 420.0) % 3
    for (i in 0..2) {
        val x = 6 + i * 6
        val lift = if (i == k) 2 else 0
        if (lift > 0) b.ink(Ink.RED) { b.put(x, 22, 1.0); b.put(x, 21, 0.8) }
        b.ink(Ink.AMBER) { for (dx in -1..1) for (y in 19..21) b.put(x + dx, y - lift, 0.75); b.put(x - 2, 22 - lift, 0.75); b.put(x + 2, 22 - lift, 0.75); if (lift == 0) for (dx in -1..1) b.put(x + dx, 22, 0.75) }
    }
}

private fun cups(b: Buf, t: Double) {
    val spots = doubleArrayOf(5.0, 12.0, 19.0)
    // the ball's cup (the middle one) goes right, then left; the others give way
    val a = ease((t - 400) / 260)
    val c = ease((t - 720) / 280)
    val ball = spots[1] + 7 * a - 14 * c
    val right = spots[2] - 7 * a
    val left = spots[0] + 14 * c
    val show = if (t < 330) 1 - ease((t - 180) / 150) else ease((t - 1120) / 150)
    val y0 = 12.0
    b.ink(Ink.BROWN) { for (x in 2..22) b.put(x, 21, 0.45) }
    val hop = { q: Double -> if (q > 0 && q < 1) -9.0 * sin(q * PI) else 0.0 }
    if (show > 0.1) b.ink(Ink.RED) { b.shade(Mask().circle(rnd(ball) + 0.0, 18.0, 2.4), 1.0) }
    b.front(cupM(left, y0 + hop(c)), 0.6, Ink.AMBER)
    b.front(cupM(right, y0), 0.6, Ink.AMBER)
    b.front(cupM(ball, y0 + hop(a) - 7.5 * show), if (show > 0.1) 0.9 else 0.6, Ink.AMBER)
    if (t > 1280) b.ink(Ink.YELLOW) { for ((dx, dy) in listOf(-4 to 14, 4 to 14, -5 to 18, 5 to 18)) b.put(rnd(ball) + dx, dy, if (tk(t, 100.0) % 2 == 0) 1.0 else 0.4) }
}

// --- search: a periscope comes up out of the sea, looks left, right, and at us ----------------------------------------------------------------------------------------

private fun periscopeS(b: Buf, t: Double) {
    val left = tk(t, 700.0) % 2 == 0
    b.ink(Ink.SILVER) { for (y in 18..21) b.put(12, y, 0.8); b.put(if (left) 11 else 13, 18, 0.8); b.put(if (left) 11 else 13, 19, 0.6) }
    b.ink(Ink.YELLOW) { b.put(if (left) 10 else 14, 18, 1.0); b.put(if (left) 10 else 14, 19, 0.8) }
    b.ink(Ink.BLUE) { for (x in 5..19) b.dot(x.toDouble(), 22 + 0.6 * sin(x * 0.9 + t / 170), 0.65) }
}

private fun periscope(b: Buf, t: Double) {
    val y0 = rnd(14 - 10 * ease((t + 60) / 320))
    val side = if (t < 750) -1 else if (t < 1150) 1 else 0
    b.ink(Ink.SILVER) {
        if (side != 0) b.shade(Mask().rect(10, y0 + 3, 14, 24).add(if (side < 0) Mask().poly(5.0, y0 + 0.0, 12.0, y0 + 0.0, 14.5, y0 + 3.0, 14.5, y0 + 7.0, 5.0, y0 + 7.0)
            else Mask().poly(19.0, y0 + 0.0, 12.0, y0 + 0.0, 9.5, y0 + 3.0, 9.5, y0 + 7.0, 19.0, y0 + 7.0)), 0.6)
        else b.shade(Mask().rect(10, y0 + 4, 14, 24), 0.6)
        if (side == 0) b.front(Mask().circle(12.0, y0 + 3.0, 4.6), 0.75)
    }
    // the glass, and the eye in it when it turns to us
    if (side == 0) {
        val blink = t in 1400.0..1490.0
        b.off(Mask().circle(12.0, y0 + 3.0, 3.2))
        b.ink(Ink.WHITE) { if (blink) for (x in 10..14) b.set(x, y0 + 3, 0.9) else b.shade(Mask().circle(12.0, y0 + 3.0, 2.3), 1.0) }
        if (!blink) b.set(12, y0 + 3, 0.0)
    } else {
        val x = if (side < 0) 4 else 20
        b.ink(Ink.YELLOW) { for (y in y0 + 1..y0 + 6) { b.set(x, y, 1.0); b.set(x - side, y, 0.0) } }
        if (t > 350) b.ink(Ink.YELLOW) { for (k in 0..1) b.put(x + side * (2 + k * 2 - tk(t, 120.0) % 2), y0 + 3, 0.6) }
    }
    // the sea in front
    for (x in 0 until 25) {
        val top = rnd(17 + 1.0 * sin(x * 0.6 + t / 180))
        for (y in top..24) b.ink(if (y == top) Ink.ICE else Ink.BLUE) { b.set(x, y, if (y == top) 0.8 else if ((y - top) % 3 == 0) 0.4 else 0.25) }
        if (x in 8..16) b.ink(Ink.ICE) { b.set(x, top - 1, if (x in 9..15) 0.0 else 0.6) }
    }
}

// --- search: a dart finds the middle of the target -----------------------------------------------------------------------

private fun targetS(b: Buf, t: Double) {
    // a small target under the word, a dart over it: it flies past the word into the middle, again and again
    val u = t % 1300
    b.ink(Ink.RED) { b.ring(12.0, 21.0, 3.0, 1.0, 0.85) }
    val hit = u >= 420
    b.ink(if (hit) Ink.YELLOW else Ink.RED) { b.disc(12.0, 21.0, if (hit && u < 560) 1.6 else 1.0, 1.0) }
    if (u < 300) { val y = 0 + rnd(u / 60); b.ink(Ink.CYAN) { b.put(11, y, 0.8); b.put(13, y, 0.8); b.put(12, y + 1, 1.0); b.put(12, y + 2, 1.0) } }
}

private fun target(b: Buf, t: Double) {
    val hit = 620.0
    val k = pop(t)
    val shake = if (t in hit..hit + 180) (if (tk(t, 45.0) % 2 == 0) 1 else -1) else 0
    // the target: a bright rim, a dark ring, a red ring, a dark ring, the bull's-eye
    Grid.each { x, y ->
        val r = hypot(x - 12.0 - shake, y - 12.0) / k
        if (r in 8.7..11.2) b.ink(Ink.WHITE) { b.put(x, y, 0.55) }
        else if (r in 4.6..6.9) b.ink(Ink.RED) { b.put(x, y, 0.7) }
        else if (r <= 2.4) b.ink(Ink.YELLOW) { b.put(x, y, 1.0) }
    }
    // the dart flies in from the upper right and stays in the middle
    if (t < hit - 160) return
    val q = clamp((t - hit + 160) / 160, 0.0, 1.0)
    val x0 = 12 + shake + rnd(13 * (1 - q))
    val y0 = 12 - rnd(13 * (1 - q))
    val shaft = Mask().seg(x0.toDouble(), y0.toDouble(), x0 + 6.0, y0 - 6.0, 0.8)
    val wings = Mask().fill { x, y -> val a = x - x0; val v = y0 - y; a + v in 11..17 && abs(a - v) <= 3 && !(a == v && a + v > 14) }
    val dart = Mask().add(shaft).add(wings)
    Grid.each { x, y -> if (!dart[x, y] && (-1..1).any { dy -> (-1..1).any { dx -> dart[x + dx, y + dy] } }) b.set(x, y, 0.0) }
    b.ink(Ink.SILVER) { Grid.each { x, y -> if (shaft[x, y]) b.set(x, y, 1.0) } }
    b.ink(Ink.CYAN) { Grid.each { x, y -> if (wings[x, y]) b.set(x, y, 0.95) } }
    // a ring runs out of the hit
    val u = t - hit
    if (u in 0.0..320.0) b.ink(Ink.YELLOW) { val r = 3 + u / 320 * 10; Grid.each { x, y -> if (!dart[x, y] && abs(hypot(x - 12.0, y - 12.0) - r) < 0.6) b.put(x, y, 1 - u / 400) } }
}
