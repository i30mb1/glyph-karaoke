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

/** Looks of life, again and why (16.12.2026). */
internal val LIFE_AGAIN_LOOKS: List<Look> = listOf(
    Look(Pic.LIFE, 0, "год* весн* лет* зим* осен* year* spring season* tree", ::seasonsS, ::seasons),
    Look(Pic.LIFE, 1, "человек* люд* шаг* истор* предк* human man people history", ::marchS, ::march),
    Look(Pic.LIFE, 2, "раст* расте* стан* меня* болот* grow* chang* become frog", ::frogS, ::frog),
    Look(Pic.LIFE, 3, "игр* шанс* снова еще одна game* chance* extra lose", ::heartsS, ::hearts),
    Look(Pic.LIFE, 4, "дыш* дыха* вдох* выдох* воздух* breath* air inhale", ::lungsS, ::lungs),
    Look(Pic.LIFE, 5, "больш* мечт* прыж* нов* вод* рыб* big dream* jump* new fish", ::leapFishS, ::leapFish),
    Look(Pic.LIFE, 6, "начал* рожд* нов* двое дел* begin* born new cell* two", ::cellS, ::cell),
    Look(Pic.LIFE, 7, "спас* помо* тон* волн* мор* save* help* drown* sea rescue", ::lifeRingS, ::lifeRing),
    Look(Pic.LIFE, 8, "серд* смерт* удар* ток* врач* heart* dead shock doctor*", ::paddlesS, ::paddles),
    Look(Pic.LIFE, 9, "игра* правил* код* случайн* компьют* game* rule* code random play", ::conwayS, ::conway),
    Look(Pic.AGAIN, 0, "встан* встаю упа* пада* подним* stand* fall* rise*", ::rolyPolyS, ::rolyPoly),
    Look(Pic.AGAIN, 1, "верн* возвращ* обратно назад return* back come*", ::boomerangS, ::boomerang),
    Look(Pic.AGAIN, 2, "стуч* стук* голов* лес* knock* head beat* wood*", ::woodpeckerS, ::woodpecker),
    Look(Pic.AGAIN, 3, "круг* скорост* лет* вверх вниз ride* round loop* down", ::coasterS, ::coaster),
    Look(Pic.AGAIN, 4, "круг* крут* вода чист* стир* spin* turn* wash* clean", ::washerS, ::washer),
    Look(Pic.AGAIN, 5, "игра* смех* смеш* лов* поймат* play* game catch* laugh* miss*", ::molesS, ::moles),
    Look(Pic.AGAIN, 6, "прыг* прыж* высок* вверх неб* jump* bounce* high sky", ::trampolineS, ::trampoline),
    Look(Pic.AGAIN, 7, "начн* начат* сначал* нов* start* begin* new fresh reset", ::refreshS, ::refresh),
    Look(Pic.AGAIN, 8, "гор* камен* камн* тяжел* труд* работ* hill mountain stone hard work", ::sisyphusS, ::sisyphus),
    Look(Pic.AGAIN, 9, "мяч* удар* бью бить бьет ball hit* beat* play* string", ::paddleBallS, ::paddleBall),
    Look(Pic.WHY, 0, "дума* мысл* знать понять голов* think* mind know* understand head", ::thinkerS, ::thinker),
    Look(Pic.WHY, 1, "знаю знает ответ* понят* плеч* dunno know* idea answer* shoulder*", ::shrugS, ::shrug),
    Look(Pic.WHY, 2, "ответ* судьб* предска* шанс* answer* fate future maybe chance*", ::magicBallS, ::magicBall),
    Look(Pic.WHY, 3, "тайн* загад* секрет* молч* вечн* secret* riddle* mystery silent", ::sphinxS, ::sphinx),
    Look(Pic.WHY, 4, "сложн* просто решить слож* крут* hard solve* easy puzzle* turn*", ::rubikS, ::rubik),
    Look(Pic.WHY, 5, "игра* внутри голов* бью game* inside hit* play head*", ::blockS, ::block),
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

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

/** The left half of a thing with its middle column, made whole. */
private fun whole(vararg half: String) = half.map { it + it.dropLast(1).reversed() }

/** A picture in letters: '#' bright, '+' half, '-' dim, '0' dark, '.' left as it is; other letters have their ink and light in [keys]. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, rgb: Int, vararg keys: Pair<Char, Pair<Int, Double>>, k: Double = 1.0) {
    for (r in rows.indices) for ((c, ch) in rows[r].withIndex()) {
        if (ch == '.') continue
        val key = keys.firstOrNull { it.first == ch }?.second
        ink(key?.first ?: rgb) { set(x0 + c, y0 + r, k * (key?.second ?: when (ch) { '#' -> 1.0; '+' -> 0.6; '-' -> 0.32; else -> 0.0 })) }
    }
}

// --- life: a tree through its year -------------------------------------------------------------------------------------------

private val CROWN = arrayOf(4.8 to 9.8, 19.2 to 9.8, 7.0 to 5.6, 17.0 to 5.6, 12.0 to 4.2, 8.8 to 12.0, 15.2 to 12.0, 12.0 to 8.6)
private val TIPS = intArrayOf(4, 9, 20, 9, 7, 5, 17, 5, 12, 2, 8, 12, 16, 12)

private fun seasons(b: Buf, t: Double) {
    val wood = Mask().seg(12.0, 22.0, 12.0, 13.0, 3.0).seg(12.0, 13.0, 12.0, 3.0, 1.2).seg(12.0, 15.0, 7.0, 10.0, 1.6).seg(12.0, 15.0, 17.0, 10.0, 1.6)
        .seg(7.0, 10.0, 4.0, 9.0, 1.2).seg(17.0, 10.0, 20.0, 9.0, 1.2).seg(8.0, 11.0, 7.0, 5.0, 1.2).seg(16.0, 11.0, 17.0, 5.0, 1.2).rect(10, 21, 14, 22)
    b.ink(Ink.BROWN) { b.shade(wood, 0.75) }
    b.ink(Ink.GREEN) { for (x in 5..19) b.put(x, 23, 0.4) }
    for ((i, c) in CROWN.withIndex()) {
        val falls = 720.0 + (i * 5 % 8) * 45
        val r = 3.9 * ease(up(t, 60.0 + i * 22, 240.0)) * (1 - ease(up(t, falls, 130.0)))
        if (r < 1) continue
        b.ink(if (t < 560 + i * 20) Ink.GREEN else if (i % 2 == 0) Ink.ORANGE else Ink.AMBER) { b.shade(Mask().circle(c.first, c.second, r), 0.66, over = true) }
    }
    for (i in 0 until 12) { // the leaves come down and lie
        val c = CROWN[i % 8]
        val q = (t - 740 - (i * 5 % 8) * 45 - i / 8 * 90) / 380
        if (q < 0 || t > 1380) continue
        val y = min(22.0, c.second + 14 * q * q + 3 * q)
        b.ink(if (i % 2 == 0) Ink.ORANGE else Ink.AMBER) { b.dot(clamp(c.first + sin(q * 5 + i) * (if (y < 22) 1.0 else 0.0), 6.0, 18.0), y, 0.95) }
    }
    val bud = up(t, 1260.0, 160.0)
    if (bud > 0) for (i in 0 until TIPS.size / 2) b.ink(Ink.LIME) { b.disc(TIPS[i * 2] + 0.0, TIPS[i * 2 + 1] + 0.0, 0.3 + 1.1 * bud, 1.0) }
}

private val TREES = listOf(
    listOf("#..#..#", ".#.#.#.", "..###..", "...+...", "...+..."),
    listOf(".#####.", "#######", "#######", "..+++..", "...+..."),
    listOf(".##.##.", "##.####", ".###.##", "..+++..", "...+..."),
    listOf("+..+..+", ".+.+.+.", "..+++..", "...+...", "#..+.#."),
)

private fun seasonsS(b: Buf, t: Double) { // a little tree under the word lives its year again and again
    val k = tk(t, 260.0) % 4
    b.art(TREES[k], 9, 18, intArrayOf(Ink.LIME, Ink.GREEN, Ink.ORANGE, Ink.ORANGE)[k], '+' to (Ink.BROWN to 0.6))
}

// --- life: the march of man --------------------------------------------------------------------------------------------------

private val APE = listOf(".....##.", "..######", ".######.", "#####.#.", "####..#.")
private val APE_LEGS = arrayOf(listOf("##.#..#.", "##.##.##"), listOf(".###..#.", ".##.##.."))
private val STOOP = listOf("...##.", "...###", "...##.", ".###..", "####..", "###.#.", "###.#.", "###..#", ".###..")
private val STOOP_LEGS = arrayOf(listOf(".#.##.", ".#..#.", "##..##"), listOf(".###..", "..##..", "..###."))
private val MAN = listOf(".###...", ".####..", ".###...", "..#....", ".####..", "######.", "#.##.##", "#.##..#", "#.##...", "..##...")
private val MAN_UP = listOf(".###...", ".####..", ".###.#.", "..#..#.", ".#####.", "#####..", "#.##...", "#.##...", "#.##...", "..##...")
private val MAN_LEGS = arrayOf(listOf(".####..", ".#..#..", ".#..##.", "##...#.", "#....##"), listOf("..##...", "..##...", "..##...", "..###..", "..####."))

private fun march(b: Buf, t: Double) {
    val step = if (t < 1150) tk(t, 170.0) % 2 else 0
    fun one(from: Double, x: Int, body: List<String>, legs: List<String>, rgb: Int, v: Double) {
        if (t >= from) b.art(body + legs, x, 18 - body.size - legs.size, rgb, k = v)
    }
    one(0.0, 1, APE, APE_LEGS[step], Ink.BROWN, 0.5)
    one(150.0, 10, STOOP, STOOP_LEGS[1 - step], Ink.ORANGE, 0.7)
    one(300.0, 17, if (t > 1000 && tk(t, 200.0) % 4 != 3) MAN_UP else MAN, MAN_LEGS[step], Ink.CREAM, 1.0)
    b.ink(Ink.GREEN) { for (y in 19..20) for (x in 0..24) b.put(x, y, if (t < 1150 && Math.floorMod(x + y + tk(t, 85.0), 6) == 0) 0.08 else if (y == 19) 0.45 else 0.22) }
}

private fun marchS(b: Buf, t: Double) { // ape, half-man, man light up in turn under the word
    val k = tk(t, 260.0) % 4
    for ((i, r) in listOf(listOf("..##", "####", "##.#", "#..#"), listOf("..##", ".###", "##.#", ".##.", "#..#"), listOf(".##.", ".##.", "####", ".##.", ".##.", "#..#")).withIndex())
        b.art(r, 5 + i * 5 + (if (i == 2) 1 else 0), 23 - r.size, intArrayOf(Ink.BROWN, Ink.ORANGE, Ink.CREAM)[i], k = if (i <= k) 1.0 else 0.25)
}

// --- life: a tadpole becomes a frog ------------------------------------------------------------------------------------------

private val TADPOLE = whole("...###", ".#####", "#00###", "#00###", "######", "######", ".#####", "..####", "...###")
private val FROG = whole("....##....", "...####...", "...#00####", "...#00####", "....######", "##..######", ".##.######", "..###+####", "....#+####", ".##..#####",
    "####.#####", "##.#######", "##..######", ".##...####", "..##......", "####......")
private val LEAP = whole("....##....", "...####...", "...#00####", "...#00####", "....######", "..########", ".##.######", ".#..#+####", "....#+####", "....######",
    ".....#####", ".....###..", "....###...", "....##....", "...##.....", "...##.....", "..####....", ".##.##....")
private val HIND = whole(".##.......", "####......", "##.##.....", "##..##....", ".##.......", "..##......")

private fun Buf.beast(rows: List<String>, x0: Int, y0: Int) {
    val m = mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') in "#+" }
    val eyes = mask { x, y -> rows.getOrNull(y - y0)?.getOrNull(x - x0) == '0' }
    ink(Ink.GREEN) {
        off(eyes)
        shade(m, 0.75, eyes, over = true)
        for (i in m.m.indices) if (m.m[i] && rows[i / Grid.N - y0][i % Grid.N - x0] == '+') a[i] *= 0.45f
    }
}

private fun frog(b: Buf, t: Double) {
    val tail = 12 * (1 - ease(up(t, 520.0, 300.0)))
    val grown = t >= 720
    if (tail > 0.5) b.ink(Ink.LIME) {
        for (i in 0..rnd(tail)) {
            val x = 12 + 2.2 * sin(i * 0.55 - t / 85) * min(1.0, i / 4.0)
            val w = if (i < 4) 1 else 0
            for (k in -w..w) b.dot(x + k, 11.0 + i, 0.75 - i * 0.02)
            if (i in 4..8) b.dot(x + 1, 11.0 + i, 0.5)
        }
    }
    if (!grown) {
        if (t > 380) b.art(HIND.map { r -> r.map { if (it == '#') '+' else it }.joinToString("") }, 3, 11, Ink.LIME)
        b.beast(TADPOLE, 7, 3)
        return
    }
    val q = up(t, 980.0, 380.0)
    val air = q > 0 && q < 1
    val y = 5 - rnd(4 * 4 * q * (1 - q)) + (if (t in 900.0..980.0) 1 else 0)
    val age = up(t, 980.0, 600.0)
    if (age > 0 && age < 1) b.ink(Ink.CYAN) { b.ring(12.0, 13.0, 6 + 6 * age, 1.0, 0.5 * (1 - age)) }
    b.beast(if (air) LEAP else FROG, 3, if (air) y else max(y, 4))
}

private fun frogS(b: Buf, t: Double) { // a tadpole swims along under the word
    val x = 3 + (t / 62) % 30
    b.ink(Ink.GREEN) {
        for (dy in -1..1) for (dx in -2..2) if (abs(dx) + abs(dy) < 3) b.dot(x + dx, 20.0 + dy, 1.0)
        for (i in 3..9) b.dot(x - i, 20 + 1.3 * sin(i * 0.9 + t / 70), 0.9 - i * 0.05)
    }
}

// --- life: three lives in a game ---------------------------------------------------------------------------------------------

private val HEART7 = listOf(".##.##.", "#######", "#######", "#######", ".#####.", "..###..", "...#...")
private val HERO = listOf("..###..", ".#####.", ".#0#0#.", "..###..", "#######", "#.###.#", "..#.#..", ".##.##.")
private val HERO_UP = listOf("#.###.#", "#######", ".#0#0#.", "..###..", ".#####.", "..###..", "..#.#..", ".##.##.")
private val SLIME = listOf("..##..", ".####.", "#0##0#", "######", "#.##.#")
private val ONE_UP = listOf(".#..#.#.###", "##..#.#.#.#", ".#..#.#.###", ".#..#.#.#..", "###.###.#..")

private fun hearts(b: Buf, t: Double) {
    val back = t >= 1080
    for (i in 0..2) {
        val last = i == 2
        val jump = if (last && t in 1080.0..1200.0) -2 else if (t > 1200 && tk(t - 1200, 90.0) == i) -1 else 0
        val m = mask { x, y -> HEART7.getOrNull(y - 5 - jump)?.getOrNull(x - 1 - i * 8) == '#' }
        val blink = last && t in 480.0..760.0 && tk(t, 70.0) % 2 == 0
        if (!last || t < 480 || back || blink) { b.ink(Ink.RED) { b.shade(m, 0.85) }; b.ink(SHINE) { b.set(2 + i * 8, 7 + jump, 1.0); b.set(3 + i * 8, 6 + jump, 1.0) } }
        else b.ink(Ink.RED) { Grid.each { x, y -> if (m[x, y] && !(m[x - 1, y] && m[x + 1, y] && m[x, y - 1] && m[x, y + 1])) b.put(x, y, 0.4) } }
    }
    // the slime bites, the hero hops on it, and up comes a life
    if (t < 1000) b.art(if (t < 900) SLIME else listOf("", "", "", "######", "######"), if (t < 480) rnd(18 - 8 * t / 480) else 12, 17, Ink.VIOLET, k = 0.7)
    val q = up(t, 740.0, 320.0)
    val hurt = t in 480.0..740.0
    b.art(if (q > 0) HERO_UP else HERO, 3 + rnd(if (q <= 0.5) 14 * q else 14 * (1 - q)) - (if (hurt) 1 else 0), 14 - rnd(8 * q * (1 - q)), Ink.SKY, k = if (hurt && tk(t, 70.0) % 2 == 0) 0.35 else 1.0)
    if (back) b.art(ONE_UP, 11, 16 - rnd(1 * up(t, 1080.0, 120.0)), Ink.LIME)
}

private val HEART5 = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val HOLLOW5 = listOf(".#.#.", "#.#.#", "#...#", ".#.#.", "..#..")

private fun heartsS(b: Buf, t: Double) { // three lives under the word, the last one goes and comes back
    val gone = t % 1200 in 400.0..900.0
    for (i in 0..2) b.art(if (i == 2 && gone) HOLLOW5 else HEART5, 3 + i * 7, 17 + (if (i == 2 && t % 1200 in 900.0..1000.0) 1 else 0), Ink.RED, k = if (i == 2 && gone) 0.5 else 1.0)
}

// --- life: lungs breathe -----------------------------------------------------------------------------------------------------

private fun lungs(b: Buf, t: Double) {
    val full = 0.5 - 0.5 * cos(clamp((t - 60) / 540, 0.0, 3.0) * PI)
    val sx = 0.74 + 0.3 * full
    val sy = 0.84 + 0.2 * full
    val p = doubleArrayOf(3.2, -3.5, 6.0, -2.0, 9.0, 3.5, 10.6, 9.0, 10.0, 12.2, 7.0, 12.0, 3.6, 9.6, 2.4, 5.0, 2.2, 0.0)
    for (s in intArrayOf(-1, 1)) {
        val lobe = Mask().poly(*DoubleArray(p.size) { if (it % 2 == 0) 12 + s * (p[it] * sx + 0.6) else 9 + p[it] * sy })
        b.ink(Ink.PINK) { b.shade(lobe, 0.42 + 0.16 * full) }
        b.ink(Ink.WHITE) { // the windpipe's branches in it
            val x = 12 + s * 5.5 * sx
            b.soft(12.0, 7.0, x, 11.0 * sy + 1, 1.0)
            b.soft(x, 11.0 * sy + 1, 12 + s * 7.2 * sx, 18 * sy, 1.0, 0.8)
            b.soft(x, 11.0 * sy + 1, 12 + s * 8.6 * sx, 11.5 * sy, 1.0, 0.8)
            b.soft(12 + s * 6.2 * sx, 14.5 * sy + 1, 12 + s * 4.0 * sx, 17.5 * sy, 1.0, 0.8)
        }
    }
    b.ink(Ink.SKY) { for (y in 0..7) for (x in 11..13) b.set(x, y, if (y % 2 == 0) 1.0 else 0.45) }
}

private val LUNG_IN = whole("......+", "..##..+", ".###.++", "####.#.", "####...", "####...", ".##....")
private val LUNG_OUT = whole("......+", "......+", "...#.++", "..##.#.", "..##...", "..##...", "...#...")

private val LUNG_MID = whole("......+", "...#..+", "..##.++", "..##.#.", ".###...", ".###...", "..##...")

private fun lungsS(b: Buf, t: Double) { // a little pair breathes under the word
    b.art(arrayOf(LUNG_OUT, LUNG_MID, LUNG_IN, LUNG_IN, LUNG_MID, LUNG_OUT)[tk(t, 170.0) % 6], 6, 17, Ink.PINK, '+' to (Ink.SKY to 0.8))
}

// --- life: a fish jumps into a bigger bowl -----------------------------------------------------------------------------------

private val FISH_IN = listOf("#.###.", "####0#", "#.###.")
private val FISH_FREE = listOf("...###..", "##.####.", ".####0##", ".#######", "##.####.", "...##...")

/** A round fish in the air, looking along [a]. */
private fun Buf.fishy(cx: Double, cy: Double, a: Double, t: Double) {
    val wag = 0.5 * sin(t / 60)
    val m = turned(cx, cy, a) { u, v -> (u / 3.2) * (u / 3.2) + (v / 2.0) * (v / 2.0) <= 1 || u in -4.8..-2.0 && abs(v - wag) <= 0.4 + (-2.0 - u) * 0.75 }
    off(wide(m))
    ink(Ink.ORANGE) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, 1.0) }
    set(rnd(cx + 1.6 * cos(a) + 0.6 * sin(a)), rnd(cy + 1.6 * sin(a) - 0.6 * cos(a)), 0.0)
}

private fun Buf.bowl(cx: Double, cy: Double, r: Double, mouth: Int, t: Double, flat: Int, inside: () -> Unit) {
    val d = { x: Int, y: Int -> hypot(x - cx, y - cy) }
    Grid.each { x, y ->
        if (y < mouth || y >= flat || d(x, y) > r - 0.5) return@each
        if (y == mouth + 1) ink(Ink.CYAN) { set(x, y, if (Math.floorMod(x + tk(t, 120.0), 4) < 2) 0.6 else 0.4) } else if (y > mouth + 1) ink(Ink.BLUE) { set(x, y, 0.2) }
    }
    inside()
    Grid.each { x, y -> if (y in mouth..flat && d(x, y) <= r + 0.5 && (d(x, y) > r - 0.5 || y == flat)) ink(Ink.ICE) { set(x, y, if (x < cx) 1.0 else 0.75) } }
    for (k in intArrayOf(-1, 1)) ink(Ink.ICE) { val w = sqrt(max(0.0, (r + 0.4) * (r + 0.4) - (mouth - cy) * (mouth - cy))); put(rnd(cx + k * w) + k, mouth - 1, 1.0) }
}

private fun leapFish(b: Buf, t: Double) {
    val q = up(t, 420.0, 520.0)
    b.bowl(5.0, 16.0, 4.8, 13, t, 20) { if (q <= 0) b.art(FISH_IN, 2 + (if (tk(t, 90.0) % 2 == 0) 1 else 0), 16 - (if (t > 330) 1 else 0), Ink.ORANGE) }
    b.bowl(17.0, 14.0, 6.9, 9, t, 20) {
        if (q >= 1) { // at home at last: there and back
            val s = (t - 940) / 230
            b.art(if (cos(s) >= 0) FISH_FREE else FISH_FREE.map { it.reversed() }, 13 + rnd(1.6 * sin(s)), 12 + rnd(0.7 * sin(s * 1.6)), Ink.ORANGE)
        }
    }
    if (q > 0 && q < 1) b.fishy(5.0 + 12 * q, 16.0 - 2.0 * q - 48 * q * (1 - q), atan2(-2.0 - 48 * (1 - 2 * q), 14.0) * 0.8, t)
    for ((at, x) in listOf(430.0 to 5.0, 900.0 to 17.0)) {
        val a = up(t, at, 340.0)
        val y = if (x < 9) 12 else 8
        if (a > 0 && a < 1) b.ink(Ink.CYAN) { for (k in intArrayOf(-1, 1)) { b.dot(x + k * (1 + 4 * a), y - 14 * a * (1 - a), 1.0); b.dot(x + k * (1 + 2 * a), y - 22 * a * (1 - a), 0.8) } }
    }
}

private fun leapFishS(b: Buf, t: Double) { // a fish leaps over the word, again and again
    val q = (t % 1000) / 1000
    val x = 4 + 16 * q
    val y = 6 - 16 * q * (1 - q)
    b.art(listOf("#.###.", "####0#", "#.###."), rnd(x) - 3, rnd(y) - 1, Ink.ORANGE)
}

// --- life: a cell divides ----------------------------------------------------------------------------------------------------

private fun cell(b: Buf, t: Double) {
    val part = ease(up(t, 520.0, 560.0))
    val d = 4.7 * part // half the way between the two, each way: they part on the slant
    val r = 6.4 - 1.95 * part
    val wob = 1 + 0.03 * sin(t / 110)
    fun f(x: Int, y: Int, s: Int): Double { val dx = (x - 12 - s * d) * wob; val dy = (y - 12 + s * d) / wob; return r * r / (dx * dx + dy * dy + 0.01) }
    val body = mask { x, y -> f(x, y, 1) + f(x, y, -1) >= 1 }
    Grid.each { x, y ->
        if (!body[x, y]) return@each
        val edge = !(body[x - 1, y] && body[x + 1, y] && body[x, y - 1] && body[x, y + 1])
        b.ink(Ink.LIME) { b.put(x, y, if (edge) 1.0 else if ((x * 5 + y * 7) % 11 == 0) 0.55 else 0.3) }
    }
    // the core parts first, threads between its halves
    val n = max(d, 3.0 * ease(up(t, 300.0, 320.0)))
    for (s in intArrayOf(-1, 1)) Grid.each { x, y -> if (hypot(x - 12 - s * n, y - 12 + s * n) <= 3.2) b.set(x, y, 0.0) }
    b.ink(Ink.MAGENTA) {
        if (n > 1 && part < 0.6) for (k in -1..1) b.soft(12 - n + k, 12 + n + k, 12 + n + k, 12 - n + k, 0.5)
        for (s in intArrayOf(-1, 1)) b.disc(12 + s * n, 12 - s * n, if (n < 0.5) 2.4 else 1.8, 1.0)
    }
}

private val CELLS = listOf(
    listOf("...###...", "..#...#..", ".#..o..#.", ".#.ooo.#.", ".#..o..#.", "..#...#..", "...###..."),
    listOf("..##.##..", ".#..#..#.", "#.......#", "#.oo.oo.#", "#.......#", ".#..#..#.", "..##.##.."),
    listOf(".........", ".##...##.", "#..#.#..#", "#oo#.#oo#", "#..#.#..#", ".##...##.", "........."),
)

private fun cellS(b: Buf, t: Double) { // it keeps dividing under the word
    val k = intArrayOf(0, 1, 2, 2)[tk(t, 250.0) % 4]
    val gap = if (tk(t, 250.0) % 4 == 3) 2 else 0
    for (s in 0..1) b.art(CELLS[k].map { if (s == 0) it.take(4) + (if (gap == 0) it[4] else '.') else it.drop(5) }, 8 + s * 5 + (if (s == 0) -gap else gap), 17, Ink.LIME, 'o' to (Ink.MAGENTA to 1.0))
}

// --- life: a life ring -------------------------------------------------------------------------------------------------------

private val PALM = listOf("..#.#..", "#.#.#..", "#.#.#.#", "#.#.#.#", "#####.#", "######.", ".#####.", "..###..", "..###..", "..###..", "..###..", "..###..", "..###..")

private fun lifeRing(b: Buf, t: Double) {
    val fly = ease(up(t, 0.0, 300.0))
    val bob = if (t < 300) 0.0 else 2.5 * exp(-(t - 300) / 260) * sin((t - 300) / 70) + 0.5 * sin(t / 170)
    val cy = -3 + 14.0 * fly * fly + bob
    val a = -2.2 * (1 - fly) + 0.08 * sin(t / 200)
    val rise = ease(up(t, 700.0, 260.0))
    val ring = mask { x, y -> hypot(x - 12.0, y - cy) in 5.6..10.2 }
    b.ink(Ink.RED) { b.shade(ring, 0.66) }
    Grid.each { x, y -> // four white bands with a dark edge each
        if (!ring[x, y]) return@each
        val q = Math.floorMod(((atan2(y - cy, x - 12.0) - a) / (PI / 2) * 1000).toInt() + 500, 1000) / 1000.0 - 0.5
        val side = abs(q) * PI / 2 * hypot(x - 12.0, y - cy)
        if (side < 1.6) b.ink(Ink.WHITE) { b.set(x, y, 1.0) } else if (side < 2.5) b.set(x, y, 0.0)
    }
    if (rise > 0) { // it waves
        val wave = if (t > 960) rnd(1.1 * sin((t - 960) / 85)) else 0
        val y0 = rnd(22 - 13.5 * rise)
        for ((i, r) in PALM.withIndex()) b.art(listOf(r), 9 + (if (i < 7) wave else if (i < 9) wave / 2 else 0), y0 + i, Ink.SKIN)
    }
    for (y in 17..24) for (x in 0..24) { // the sea in front
        val top = 18.6 + 1.1 * sin(x * 0.55 - t / 150) - (if (t in 300.0..560.0 && abs(x - 12) in 7..10) 2 else 0)
        if (y + 0.5 < top) continue
        b.ink(Ink.BLUE) { b.set(x, y, if (y - 0.5 < top) 0.85 else if ((x + y * 3 + tk(t, 180.0)) % 7 == 0) 0.4 else 0.2) }
    }
}

private fun lifeRingS(b: Buf, t: Double) { // a little ring turns and bobs under the word
    val cy = 20.0
    Grid.each { x, y ->
        if (y < 17 || hypot(x - 12.0, y - cy) !in 1.6..3.6) return@each
        val on = sin(2 * (atan2(y - cy, x - 12.0)) + t / 160) > 0
        b.ink(if (on) Ink.RED else Ink.WHITE) { b.put(x, y, if (on) 0.4 else 1.0) }
    }
    b.ink(Ink.BLUE) { for (s in intArrayOf(-1, 1)) for (x in 5..9) b.dot(12.0 + s * x, 21 + 0.8 * sin(x * 1.1 + t / 120), 0.7) }
}

// --- life: the paddles bring it back -----------------------------------------------------------------------------------------

private val PADDLE = listOf("...##+", ".####+", "##.##+", "#..##+", "#..##+", "#..##+", "##.##+", ".####+", "...##+")
private val HEART11 = listOf("..##...##..", ".####.####.", "###########", "###########", "###########", ".#########.", "..#######..", "...#####...", "....###....", ".....#.....")
private val HEART13 = listOf("..###...###..", ".#####.#####.", "#############", "#############", "#############", "#############", ".###########.", "..#########..", "...#######...", "....#####....", ".....###.....", "......#......")
private val BEAT = intArrayOf(0, 0, -1, -1, 0, 0, 1, -3, -6, 2, 3, 0, 0, -1, -2, -1, 0, 0)

private fun Buf.pulse(t: Double, from: Double, base: Int, k: Double, x0: Int, x1: Int) {
    fun at(x: Int): Int { val ts = t - (x1 - x) * 32; return if (ts < from) 0 else rnd(BEAT[Math.floorMod(((ts - from) / 32).toInt(), BEAT.size)] * k) }
    ink(Ink.LIME) {
        for (x in x0..x1) {
            val p = at(x); val q = at(x - 1)
            for (y in min(p, q)..max(p, q)) put(x, base + y, if (y == p) 1.0 else 0.8)
        }
    }
}

private fun paddles(b: Buf, t: Double) {
    val zap = t in 440.0..640.0
    val x = rnd(ease(up(t, 300.0, 120.0)) - ease(up(t, 700.0, 160.0)))
    val big = if (t < 560) zap && tk(t, 50.0) % 2 == 0 else (t - 560) % 520 < 130 || (t - 560) % 520 in 220.0..300.0
    val rows = if (big) HEART13 else HEART11
    val m = mask { cx, cy -> rows.getOrNull(cy - (if (big) 3 else 4))?.getOrNull(cx - (if (big) 6 else 7)) == '#' }
    b.ink(Ink.RED) { if (t < 560) for (i in m.m.indices) { if (m.m[i]) b.set(i % Grid.N, i / Grid.N, if (zap) 0.7 else 0.3) } else b.shade(m, 0.9) }
    if (t >= 560) b.ink(SHINE) { b.set(9, 6, 1.0); b.set(8, 7, 1.0) }
    b.art(PADDLE, x, 6, Ink.SKY, '+' to (Ink.WHITE to 0.6))
    b.art(PADDLE.map { it.reversed() }, 19 - x, 6, Ink.SKY, '+' to (Ink.WHITE to 0.6))
    if (zap) b.ink(Ink.YELLOW) {
        val j = tk(t, 45.0) % 2
        for (s in 0..1) for ((cx, cy) in listOf(5 to 2, 6 to 3, 5 to 4, 6 to 5, 6 to 14, 5 to 15, 6 to 16)) b.put(if (s == 0) cx + j else 24 - cx - j, cy, 1.0)
    }
    b.pulse(t, 560.0, 20, 0.7, 3, 21)
}

private fun paddlesS(b: Buf, t: Double) = b.pulse(t + 900, 0.0, 21, 0.6, 3, 21) // the line beats under the word

// --- life: Conway's game -----------------------------------------------------------------------------------------------------

private val GLIDER = listOf(listOf(".#.", "..#", "###"), listOf("...", "#.#", ".##", ".#."), listOf("...", "..#", "#.#", ".##"), listOf("...", ".#..", "..##", ".##."))

/** The pulsar's three boards, 17 by 17, worked out by the rules. */
private val PULSAR: List<Array<BooleanArray>> by lazy {
    var f = Array(17) { y -> BooleanArray(17) { x ->
        val u = abs(x - 8); val v = abs(y - 8)
        u in 2..4 && (v == 1 || v == 6) || v in 2..4 && (u == 1 || u == 6)
    } }
    List(3) {
        val now = f
        f = Array(17) { y -> BooleanArray(17) { x ->
            var n = 0
            for (dy in -1..1) for (dx in -1..1) if ((dx != 0 || dy != 0) && now.getOrNull(y + dy)?.getOrNull(x + dx) == true) n++
            n == 3 || n == 2 && now[y][x]
        } }
        now
    }
}

private fun conway(b: Buf, t: Double) {
    if (t < 900) { // the board from close by: a glider walks over it
        val g = tk(t, 100.0)
        for (j in 0..5) for (i in 0..5) {
            val live = GLIDER[g % 4].getOrNull(j - g / 4 - 1)?.getOrNull(i - g / 4) == '#'
            for (y in 0..2) for (x in 0..2) b.ink(if (live) Ink.LIME else Ink.GREEN) { b.put(1 + i * 4 + x, 1 + j * 4 + y, if (live) (if (x + y == 0) 1.0 else if (x + y == 4) 0.7 else 0.95) else 0.1) }
        }
        return
    }
    val g = tk(t - 900, 130.0)
    val now = PULSAR[g % 3]
    val was = PULSAR[(g + 2) % 3]
    for (y in 0..16) for (x in 0..16) if (now[y][x]) b.ink(Ink.LIME) { b.put(x + 4, y + 4, 1.0) } else if (was[y][x]) b.ink(Ink.GREEN) { b.put(x + 4, y + 4, 0.3) }
}

private fun conwayS(b: Buf, t: Double) { // a glider walks along under the word
    val g = tk(t, 130.0)
    val x0 = 3 + (g / 4 * 2) % 14
    for ((j, r) in GLIDER[g % 4].withIndex()) for ((i, ch) in r.withIndex()) if (ch == '#') b.ink(Ink.LIME) { for (d in 0..3) b.put(x0 + i * 2 + d % 2, 16 + j * 2 + d / 2 + (if (g % 4 == 0) 1 else 0), 1.0) }
}

// --- again: a roly-poly doll -------------------------------------------------------------------------------------------------

private fun rolyPoly(b: Buf, t: Double) {
    val age = t - 60
    val a = 0.6 * cos(age / 150) * (if (age < 480) 1.0 else exp(-(age - 480) / 330))
    val bx = 12 + 4.0 * a
    val by = 16.3
    val c = cos(a); val s = sin(a)
    fun at(u: Double, v: Double, fn: (Int, Int) -> Unit) = fn(rnd(bx + u * c - v * s), rnd(by + u * s + v * c))
    Grid.each { x, y ->
        val u = (x - bx) * c + (y - by) * s
        val v = -(x - bx) * s + (y - by) * c
        val belly = hypot(u, v)
        val head = hypot(u, v + 10.4)
        val light = 1 - 0.035 * (u + v * 0.6 + 6)
        if (head <= 5.9) {
            if (hypot(u, v + 10.0) <= 4.6) b.ink(Ink.CREAM) { b.set(x, y, 1.0) } else b.ink(Ink.RED) { b.set(x, y, 0.4 * light + 0.1) }
        } else if (belly <= 7.6) {
            if (head < 6.9) { b.set(x, y, 0.0); return@each }
            b.ink(Ink.RED) { b.set(x, y, if (belly > 6.6) 0.95 * light else 0.55 * light) }
        }
    }
    for (k in intArrayOf(-1, 1)) at(k * 2.0, -11.0) { x, y -> // the eyes stay upright, one winks at the end
        if (t > 1200 && k > 0) for (d in -1..1) b.set(x + d, y + 1 - (if (d == 0) 1 else 0), 0.0) else { b.set(x, y, 0.0); b.set(x, y + 1, 0.0) }
    }
    for (k in -2..2) at(k * 1.0, -7.6 - (if (abs(k) == 2) 1 else 0)) { x, y -> b.set(x, y, 0.0) }
    for (k in 0..1) at(0.0, -1.8 + k * 4.2) { x, y -> for (d in 0..3) { b.ink(Ink.YELLOW) { b.set(x + d % 2, y + d / 2, 1.0) } } }
}

private val DOLL = arrayOf(
    listOf("...###...", "...#0#...", "...###...", "..+++++..", ".+++#+++.", ".+++#+++.", "..+++++.."),
    listOf(".....###.", ".....#0#.", ".....###.", "..++++...", ".++#+++..", ".+++#++..", "..++++..."),
)

private fun rolyPolyS(b: Buf, t: Double) { // a little doll sways under the word
    val k = sin(t / 170)
    val d = if (abs(k) < 0.4) DOLL[0] else if (k > 0) DOLL[1] else DOLL[1].map { it.reversed() }
    b.art(d, 8 + (if (k > 0.4) 1 else if (k < -0.4) -1 else 0), 17, Ink.CREAM, '+' to (Ink.RED to 0.7))
}

// --- again: a boomerang ------------------------------------------------------------------------------------------------------

private fun bent(cx: Double, cy: Double, a: Double, len: Double, w: Double) = Mask()
    .seg(cx - 0.35 * len * cos(a), cy - 0.35 * len * sin(a), cx + len * cos(a - 0.85) - 0.35 * len * cos(a), cy + len * sin(a - 0.85) - 0.35 * len * sin(a), w)
    .seg(cx - 0.35 * len * cos(a), cy - 0.35 * len * sin(a), cx + len * cos(a + 0.85) - 0.35 * len * cos(a), cy + len * sin(a + 0.85) - 0.35 * len * sin(a), w)

private val OPEN_HAND = listOf("..#.#.#..", "..#.#.#..", "#.#.#.#..", "#.#####..", "#######..", ".######..", "..#####..", "..####...", "..####...")
private val SHUT_HAND = listOf(".........", "#######..", "#######..", "#+++++#..", "#######..", "#######..", ".######..", "..####...", "..####...")

private fun boomerang(b: Buf, t: Double) {
    val q = up(t, 260.0, 900.0)
    val held = q <= 0 || q >= 1
    val f = 2 * PI * (if (held) 0.0 else q) + 2.35 // round by the right and back over the top
    val x = 12.5 + 7.0 * cos(f) - (if (held) 0.5 else 0.0)
    val y = 8.5 + 5.5 * sin(f)
    b.art(if (held) SHUT_HAND else OPEN_HAND, 4, 15 + (if (t in 1160.0..1260.0) 1 else 0), Ink.SKIN, k = 0.75)
    val far = 0.5 - 0.5 * cos(2 * PI * (if (held) 0.0 else q))
    val len = 8.2 - 2.6 * far
    val m = bent(x, y, if (held) -PI / 2 + 0.25 else -PI / 2 + 0.25 + 2 * PI * 3 * q, len, 3.0 - 0.6 * far)
    b.off(wide(m))
    b.ink(Ink.ORANGE) { b.shade(m, 0.95, over = true) }
    if (held) b.art(SHUT_HAND.drop(1).take(6), 4, 16 + (if (t in 1160.0..1260.0) 1 else 0), Ink.SKIN, k = 0.75)
}

private val BENT = listOf(listOf("..#..", ".###.", "##.##", "#...#"), listOf(".##..", "..##.", "...##", "..##.", ".##.."), listOf("#...#", "##.##", ".###.", "..#.."), listOf("..##.", ".##..", "##...", ".##..", "..##."))

private fun boomerangS(b: Buf, t: Double) { // it whirls away over the word and comes back
    val k = sin(t / 340)
    b.art(BENT[tk(t, 85.0) % 4], rnd(10 + 5 * k), rnd(2.0 + 1.2 * cos(t / 340)), Ink.ORANGE)
}

// --- again: a woodpecker -----------------------------------------------------------------------------------------------------

private val PECK_BODY = listOf("...####....", "..######...", ".#######...", ".########..", ".##++####..", ".#+++-###..", ".+++-++##.ww", "..+-+++##..", "..+++-+#.ww.",
    "...+-++##..", "....+++##..", ".....+++#..", "......+++..", ".......+++.", "........++.")
private val PECK_HEAD = listOf("rr.rr.......", ".rrrrr......", "..rr####....", ".rr######...", "...###0##bbb", "...######bb.", "....----##..", ".....####...")

private fun woodpecker(b: Buf, t: Double) {
    val burst = t % 850 // three quick knocks, a look round, three more
    val hit = burst in 200.0..620.0 && tk(burst - 200, 70.0) % 2 == 0
    for (y in 0..24) for (x in 18..24) b.ink(Ink.BROWN) { // the trunk, its bark
        b.put(x, y, if (x == 18) 0.75 else if ((x * 3 + y / 3 * 2) % 5 == 0) 0.12 else 0.36)
    }
    val deep = if (t < 260) 0 else if (t < 1100) 1 else 2
    for (y in 6..9) for (x in 18..18 + deep) if (deep > 0) b.set(x, y, 0.0)
    b.art(PECK_BODY, 6, 9, Ink.SILVER, '+' to (Ink.SKY to 0.5), '-' to (Ink.WHITE to 1.0), 'w' to (Ink.AMBER to 1.0))
    b.art(PECK_HEAD, if (hit) 7 else 3, if (hit) 3 else 2, Ink.WHITE, 'r' to (Ink.RED to 1.0), 'b' to (Ink.AMBER to 1.0), '-' to (Ink.WHITE to 0.5))
    for (i in 0..3) { // chips
        val q = ((t - 270 - i * 140 - (if (t > 1050) 850 else 0)) / 300)
        if (q > 0 && q < 1) b.ink(Ink.AMBER) { b.dot(17 - (3 + i) * q, 9 - 2 * q + 10 * q * q + i, 1.0) }
    }
}

private val PECK_S = listOf("rr......", ".rr##...", "r####...", "..#0#bbb", "..####..", "..###...")

private fun woodpeckerS(b: Buf, t: Double) { // it knocks on the end of the line
    val hit = t % 700 < 430 && tk(t, 72.0) % 2 == 0
    b.ink(Ink.BROWN) { for (y in 17..23) for (x in 17..19) b.put(x, y, if (x == 17) 0.9 else 0.45) }
    b.ink(Ink.AMBER) { b.dot(16 - 3 * (t % 350) / 350, 21 + 3 * (t % 350) / 350, 1.0) }
    b.set(17, 20, 0.2)
    b.art(PECK_S, if (hit) 9 else 6, 17, Ink.WHITE, 'r' to (Ink.RED to 1.0), 'b' to (Ink.AMBER to 1.0))
}

// --- again: a roller coaster loops the loop ----------------------------------------------------------------------------------

/** The track, a point each half cell of its way (x, y and which way is up from it): down the hill, round the loop, away. */
private val TRACK: List<DoubleArray> by lazy {
    val rough = ArrayList<DoubleArray>()
    for (i in 0..200) { val x = -6 + 20.5 * i / 200; rough += doubleArrayOf(x, 19 - 13 * clamp((9 - x) / 9, 0.0, 1.1).pow(1.6)) }
    for (i in 1..400) { val f = 2 * PI * i / 400; rough += doubleArrayOf(14.5 + 7.5 * sin(f), 11.5 + 7.5 * cos(f)) }
    for (i in 1..200) rough += doubleArrayOf(14.5 + 18.0 * i / 200, 19.0)
    val out = ArrayList<DoubleArray>()
    var left = 0.0
    for (i in 1 until rough.size) {
        val dx = rough[i][0] - rough[i - 1][0]; val dy = rough[i][1] - rough[i - 1][1]; val d = hypot(dx, dy)
        left += d
        if (left >= 0.5 && d > 0) { left -= 0.5; out += doubleArrayOf(rough[i][0], rough[i][1], dy / d, -dx / d) }
    }
    out
}

private val WAGON = listOf("....", ".hh.", ".hh.", "wwww", "wwww", "wwww")
private val WAGON_UP = listOf("h..h", "hhhh", ".hh.", "wwww", "wwww", "wwww")

private fun coaster(b: Buf, t: Double) {
    b.ink(Ink.SKY) { // two rails with a dark gap between them, the hill on its posts
        for (x in 1..21 step 4) for (y in 8..24) if (y >= 22 || x < 5 && y > 10 + x * 2) b.put(x, y, 0.28)
        for (k in intArrayOf(-1, 1)) for (p in TRACK) b.put(rnd(p[0] + k * p[2]), rnd(p[1] + k * p[3]), if (k > 0) 0.75 else 0.5)
    }
    for (train in 0..1) for (i in 1 downTo 0) { // as one train leaves, it comes over the hill again
        val p = TRACK.getOrNull(rnd((24 + t * 0.047 - train * 68 - i * 8.5) * 2)) ?: continue
        val rows = if (p[3] > 0.3) WAGON_UP else WAGON
        val a = rnd(atan2(p[3], p[2]) / (PI / 4)) * PI / 4 // eight ways up, each a whole form
        val cx = rnd(p[0] - 0.5) + 0.5
        val cy = rnd(p[1]).toDouble()
        fun of(ch: String) = turned(cx, cy, a) { h, u -> (rows.getOrNull(rnd(4 - h))?.getOrNull(rnd(u + 1.5)) ?: '.') in ch }
        b.off(wide(of("wh")))
        for (ch in listOf("w", "h")) { val m = of(ch); b.ink(if (ch == "h") Ink.CREAM else if (i == 0) Ink.YELLOW else Ink.RED) { for (k in m.m.indices) if (m.m[k]) b.set(k % Grid.N, k / Grid.N, if (ch == "h") 1.0 else 0.9) } }
    }
}

private fun coasterS(b: Buf, t: Double) { // a little train runs over the humps under the word
    fun y(x: Double) = 21.5 - 1.8 * sin(x * 0.45)
    b.ink(Ink.SKY) { for (x in 0..24) b.put(x, rnd(y(x.toDouble())) + 1, 0.45) }
    for (i in 0..3) {
        val x = Math.floorMod((t / 55).toInt() - i * 3 + 4, 32)
        b.ink(if (i == 0) Ink.YELLOW else Ink.RED) { for (dx in 0..1) for (dy in 0..1) b.set(x + dx, max(17, rnd(y(x + 0.5)) - dy), 1.0) }
    }
}

// --- again: a washing machine ------------------------------------------------------------------------------------------------

private val SOCK = listOf("###", "+++", "###", "####", ".###")
private val SHIRT = listOf("##.##", "#####", ".###.", ".###.")

private fun washer(b: Buf, t: Double) {
    val fast = t in 700.0..1350.0
    val shake = if (fast && tk(t, 45.0) % 2 == 0) 1 else 0
    val box = Mask().rect(4 + shake, 2, 20 + shake, 22).cut(4 + shake, 2).cut(20 + shake, 2)
    b.ink(Ink.SILVER) { b.shade(box, 0.42) }
    val cx = 12.0 + shake
    for (x in 5..19) b.set(x + shake, 6, 0.0)
    b.ink(Ink.WHITE) { for (y in 3..4) for (x in 6..9) b.set(x + shake, y, 1.0) }
    b.ink(if (t > 1350) Ink.GREEN else Ink.RED) { for (d in 0..3) b.set(17 + d % 2 + shake, 3 + d / 2, if (t < 1350 || tk(t, 90.0) % 2 == 0) 1.0 else 0.2) }
    Grid.each { x, y -> val d = hypot(x - cx, y - 14.0); if (d <= 7.6) b.set(x, y, 0.0); if (d in 5.9..7.1) b.ink(Ink.ICE) { b.set(x, y, 1.0) } }
    // water and the wash going round
    val a = if (t < 700) t / 190 else if (t < 1350) 3.7 + (t - 700) / 95 else 10.55 + 2.2 * ease((t - 1350) / 350)
    Grid.each { x, y -> if (hypot(x - cx, y - 14.0) < 5.5 && y > 15 + 0.9 * sin(x * 0.8 + t / 90)) b.ink(Ink.BLUE) { b.put(x, y, 0.3) } }
    for (i in 0..1) {
        val rows = if (i == 0) SHIRT else SOCK
        val f = a + i * PI
        b.art(rows, rnd(cx + 2.7 * cos(f)) - 2, rnd(14 + 2.7 * sin(f)) - 2, if (i == 0) Ink.YELLOW else Ink.MAGENTA, k = if (i == 0) 1.0 else 0.75)
    }
    Grid.each { x, y -> val d = hypot(x - cx, y - 14.0); if (d in 5.9..7.1) b.ink(Ink.ICE) { b.set(x, y, 1.0) } }
}

private fun washerS(b: Buf, t: Double) { // the round door under the word, something goes round in it
    b.ink(Ink.ICE) { Grid.each { x, y -> if (y >= 17 && hypot(x - 12.0, y - 20.0) in 2.7..3.7) b.put(x, y, 0.8) } }
    val a = t / 150
    b.ink(Ink.YELLOW) { b.dot(12 + 1.3 * cos(a), 20 + 1.3 * sin(a), 1.0) }
    b.ink(Ink.MAGENTA) { b.dot(12 - 1.3 * cos(a), 20 - 1.3 * sin(a), 0.7) }
}

// --- again: whack a mole -----------------------------------------------------------------------------------------------------

private val MOLE = listOf("..#####..", ".#######.", "##0###0##", "##0###0##", "###www###", "##wwoww##", "##w000w##", "###www###", "#########", "#########", "#########")
private val MOLE_HA = listOf("..#####..", ".#######.", "#0#####0#", "##0###0##", "#0#www#0#", "##wwoww##", "##w000w##", "###ttt###", "###ttt###", "#########", "#########")
private val MALLET = listOf("#########", "#########", "#0#####0#", "#########", "#########")

private fun moles(b: Buf, t: Double) {
    val hole = { x: Int, y: Int, cx: Int -> hypot((x - cx) / 5.2, (y - 18.6) / 1.9) }
    b.ink(Ink.GREEN) { for (y in 17..24) for (x in 0..24) b.put(x, y, if (y == 17) 0.4 else 0.2) }
    Grid.each { x, y -> if (min(hole(x, y, 6), hole(x, y, 18)) <= 1) b.set(x, y, 0.0) }
    val first = ease(up(t, 40.0, 180.0)) - ease(up(t, 560.0, 70.0))
    val second = ease(up(t, 700.0, 130.0)) // the other hole, ha ha
    val laugh = if (t > 900 && tk(t, 110.0) % 2 == 0) 1 else 0
    for ((cx, k) in listOf(6 to first, 18 to second)) if (k > 0.02) {
        val top = rnd(19 - 11 * k) + (if (cx == 18) laugh else 0)
        val rows = if (cx == 18) MOLE_HA else MOLE
        for ((i, r) in rows.withIndex()) if (top + i <= 18) b.art(listOf(r), cx - 4, top + i, Ink.BROWN, '#' to (Ink.BROWN to (if (i < 2) 0.8 else 0.55)), 'w' to (Ink.CREAM to 1.0), 'o' to (Ink.PINK to 0.5), 't' to (Ink.RED to 0.9))
    }
    b.ink(Ink.GREEN) { Grid.each { x, y -> for (cx in intArrayOf(6, 18)) if (y >= 18 && hole(x, y, cx) in 0.95..1.45) b.set(x, y, 0.9) } }
    // the mallet comes down too late, and hangs there
    val down = up(t, 520.0, 100.0)
    val y = rnd(1 + 12 * down * down - 10 * ease(up(t, 1000.0, 400.0)))
    if (t > 180) {
        val drop = if (t < 400) rnd(-6 + 6 * ease(up(t, 180.0, 180.0))) else 0
        b.off(mask { cx, cy -> cx in 1..11 && cy in y + drop - 1..y + drop + 5 })
        b.art(MALLET, 2, y + drop, Ink.RED, k = 0.95)
        b.ink(Ink.AMBER) { for (i in 0..7) b.set(11 + i, y + drop + 2 - i / 3, 0.8); for (i in 0..7) b.set(11 + i, y + drop + 3 - i / 3, 0.5) }
        if (t in 620.0..760.0) b.ink(Ink.YELLOW) { for (k in intArrayOf(-1, 1)) b.line(6 + k * 5, 14, 6 + k * 7, 12, 1.0) }
    }
}

private val MOLE_S = listOf(".###.", "#0#0#", "##w##", "#####", "#####")

private fun molesS(b: Buf, t: Double) { // it pops from one hole, then from another, under the word
    val n = tk(t, 420.0)
    val x = intArrayOf(4, 16, 10)[n % 3]
    val q = (t % 420) / 420
    val h = rnd(5 * min(1.0, sin(q * PI) * 1.6))
    for (i in 0 until h) b.art(listOf(MOLE_S[i]), x, 22 - h + i, Ink.BROWN, 'w' to (Ink.CREAM to 1.0), k = 0.9)
    b.ink(Ink.GREEN) { for (c in 0..2) for (d in 0..4) b.put(4 + c * 6 + d, 22, if (d == 0 || d == 4) 0.9 else 0.5) }
}

// --- again: a trampoline -----------------------------------------------------------------------------------------------------

private val UPRIGHT = listOf("#.###.#", "#.###.#", "#.###.#", "##.#.##", ".#####.", "..###..", "..###..", "..###..", "..#.#..", ".##.##.", ".#...#.")
private fun spun(rows: List<String>, n: Int): List<String> {
    var r = rows
    repeat(Math.floorMod(n, 4)) { val h = r.size; val w = r.maxOf { it.length }; val o = r; r = List(w) { y -> String(CharArray(h) { x -> o[h - 1 - x].getOrElse(y) { '.' } }) } }
    return r
}

private fun trampoline(b: Buf, t: Double) {
    val beat = 820.0
    val q = ((t + 300) % beat) / beat // 0 and 1: on the cloth
    val h = 4 * q * (1 - q)
    val dip = if (h < 0.22) 2.6 * (1 - h / 0.22) else 0.6 * sin(q * 40) * (if (q < 0.5) 1 - 2 * q else 0.0)
    val feet = 18.5 + dip - 8.0 * h
    val n = if (q in 0.28..0.72) 1 + tk(q - 0.28, 0.1467) else 0 // a somersault at the top
    val body = spun(UPRIGHT, n)
    b.art(body, 12 - body[0].length / 2, rnd(feet) - 5 - body.size / 2, Ink.YELLOW)
    b.ink(Ink.CYAN) { for (x in 3..21) { val y = 19.5 + max(0.0, dip) * (1 - ((x - 12) / 8.5) * ((x - 12) / 8.5)); b.dot(x + 0.0, max(19.0, y - 0.5), 1.0); if (x in 4..20) b.put(x, 22, 0.35) } }
    b.ink(Ink.BLUE) { for (x in intArrayOf(3, 4, 20, 21)) for (y in 19..20) b.put(x, y, 0.9); for (x in intArrayOf(5, 6, 18, 19)) for (y in 20..22) b.put(x, y, 0.75) }
}

private val HOPPER = listOf("#.#.#", ".###.", "..#..", ".#.#.")

private fun trampolineS(b: Buf, t: Double) { // somebody bounces under the word
    val q = (t % 520) / 520
    val h = 4 * q * (1 - q)
    b.art(HOPPER, 10, rnd(19.4 - 2.6 * h), Ink.YELLOW)
    b.ink(Ink.CYAN) { for (x in 6..18) b.put(x, if (h < 0.25 && x in 9..15) 24 else 23, if (x in 7..17) 1.0 else 0.5) }
}

// --- again: two arrows in a circle -------------------------------------------------------------------------------------------

private fun refresh(b: Buf, t: Double) {
    fun click(from: Double) = up(t, from, 420.0).let { ease(it) + 0.09 * sin(PI * up(t, from + 330, 170.0)) }
    val g = -0.5 + PI * (click(240.0) + click(900.0))
    val hot = t in 640.0..760.0 || t in 1300.0..1420.0
    for (k in 0..1) {
        val m = mask { x, y ->
            val r = hypot(x - 12.0, y - 12.0)
            var f = (atan2(y - 12.0, x - 12.0) - g - k * PI) % (2 * PI)
            if (f < 0) f += 2 * PI
            f < 2.0 && abs(r - 8.0) <= 1.6
        }
        val h = g + k * PI + 1.95 // the head: a straight triangle at the arc's end
        m.add(turned(12 + 8.0 * cos(h), 12 + 8.0 * sin(h), h + PI / 2) { u, v -> u in -0.6..5.6 && abs(v) <= 4.0 * (1 - u / 5.8) })
        b.ink(if (k == 0) Ink.SKY else Ink.GREEN) { b.shade(m, if (hot) 1.0 else 0.74) }
    }
}

private val ROUND_S = listOf(".####.#", "#....##", "#...###", ".......", "###...#", "##....#", "#.####.")

private fun refreshS(b: Buf, t: Double) { // the same two, little, under the word: a quarter turn at a time
    val k = t % 800
    b.art(if (k < 400) ROUND_S else spun(ROUND_S, 1), 9, 17, Ink.SKY, k = if (t % 400 < 90) 0.6 else 1.0)
}

// --- again: Sisyphus ---------------------------------------------------------------------------------------------------------

private val PUSH = arrayOf(
    listOf("...##...", "...###..", "...##...", ".###.###", ".######.", "####....", "###.....", "####....", "#..##...", "#...#...", "##..##.."),
    listOf("...##...", "...###..", "...##...", ".###.###", ".######.", "####....", "###.....", ".###....", ".#.#....", "##.#....", "#..##..."),
)

private fun sisyphus(b: Buf, t: Double) {
    val climb = ease(up(t, 0.0, 860.0))
    val back = up(t, 960.0, 420.0)
    val again = up(t, 1480.0, 900.0)
    val s = if (t < 960) climb else if (t < 1480) 1 - back * back else again * 0.5
    val tired = if (t in 860.0..960.0) (tk(t, 40.0) % 2) * 0.5 else 0.0
    fun ground(x: Double) = 21.8 - 0.62 * x
    Grid.each { x, y -> val d = y - ground(x.toDouble()); if (d >= 0) b.ink(Ink.BROWN) { b.put(x, y, if (d < 1) 0.6 else 0.2) } }
    val r = 4.3
    val gx = 14.0 + 5.5 * s + tired
    val cx = gx - 0.527 * (r + 0.3)
    val cy = ground(gx) - 0.85 * (r + 0.3)
    val x0 = rnd(cx - r - 6.4)
    val feet = rnd(ground(x0 + 3.0)) - 1
    b.art(PUSH[if (t < 860 || t > 1480) tk(t, 120.0) % 2 else 0], x0, feet - 10, Ink.SKIN)
    val stone = Mask().circle(cx, cy, r)
    b.front(stone, Ink.SILVER, 0.72)
    val a = gx / r * 2.2
    for (k in 0..2) { val f = a + k * 2.1; for (w in 0..1) b.set(rnd(cx + (2.6 - w) * cos(f + w * 0.5)), rnd(cy + (2.6 - w) * sin(f + w * 0.5)), 0.12) }
}

private fun sisyphusS(b: Buf, t: Double) { // a ball goes up the slope under the word and rolls back
    val q = (t % 1100) / 1100
    val s = if (q < 0.65) ease(q / 0.65) else 1 - ((q - 0.65) / 0.35) * ((q - 0.65) / 0.35)
    b.ink(Ink.BROWN) { for (x in 5..19) b.put(x, 24 - rnd((x - 5) * 0.25), 0.55) }
    b.ink(Ink.SILVER) { b.disc(7 + 10 * s, 22 - 2.6 * s, 1.2, 1.0) }
}

// --- again: paddle and ball --------------------------------------------------------------------------------------------------

private fun paddleBall(b: Buf, t: Double) {
    val beat = 560.0
    val q = ((t + 90) % beat) / beat
    val far = sin(PI * q)
    val hit = q < 0.1 || q > 0.95
    val px = 7.6 - (if (hit) 1.0 else 0.0)
    val py = 10.6
    val bat = turned(px, py, -PI / 2 + 0.12) { u, v -> hypot(u, v) <= 6.3 || u in -12.6..-5.0 && abs(v) <= 1.6 }
    b.ink(Ink.RED) { b.shade(bat, 0.62) }
    Grid.each { x, y -> if (hypot(x - px, y - py) <= 4.9) b.ink(Ink.RED) { b.set(x, y, 0.3) } }
    b.ink(Ink.BROWN) { for (y in 17..24) for (x in 0..24) if (bat[x, y]) b.set(x, y, if (y == 17) 0.0 else if (y % 2 == 0) 0.9 else 0.6) }
    val bx = 9.0 + 11.6 * far
    val by = 11.0 - 2.5 * far - 2.4 * sin(2 * PI * q)
    b.ink(Ink.CREAM) { // the rubber: tight when far, slack when near
        var ox = px; var oy = py
        for (i in 1..10) { val k = i / 10.0; val sag = (1 - far) * 5.5 * k * (1 - k) * 4 * 0.5; val x = px + (bx - px) * k + sag; val y = py + (by - py) * k + sag; b.soft(ox, oy, x, y, 0.8); ox = x; oy = y }
    }
    b.front(Mask().circle(bx, by, 2.6), Ink.YELLOW, 1.0)
    if (hit) b.ink(Ink.WHITE) { b.line(14, 5, 16, 3, 1.0); b.line(15, 10, 18, 10, 1.0); b.line(14, 15, 16, 17, 1.0) }
}

private fun paddleBallS(b: Buf, t: Double) { // the ball flies off and comes back under the word
    val q = (t % 520) / 520
    val far = sin(PI * q)
    b.ink(Ink.RED) { b.disc(6.0, 20.0, 2.2, 0.75); b.put(4, 22, 0.75); b.put(5, 22, 0.75) }
    b.ink(Ink.CREAM) { b.soft(6.0, 20.0, 9 + 10 * far, 20.0 - far, 0.5) }
    b.ink(Ink.YELLOW) { b.disc(9 + 10 * far, 20.0 - far, 1.1, 1.0) }
}

// --- why: the Thinker --------------------------------------------------------------------------------------------------------

private val THINKER = listOf( // a back, b the near arm, l a leg, s the rock
    "...................",
    "...................",
    "...................",
    "...................",
    "...................",
    "...................",
    "......aaa..........",
    "....aaaaaa.........",
    "...aaaaaaaa........",
    "..aaaabbbaa........",
    "..aaabbbbb0........",
    "..aaabbbbb0........",
    "..aaa0bbbb0........",
    "..aaaa0bbbb0.......",
    "..aaaaa0bbbb0......",
    "...aaaaa0bbbbb0....",
    "...aaaa00000000....",
    "...aaa0lllllllll...",
    "s.0000llllllllll...",
    "sss0llllllll0lll...",
    "sssss0000000.lll...",
    "sssssssss....lll...",
)
private val THINKER_HEAD = listOf("...hhhhh..", "..hhhhhhh.", "..hhhhhhh.", "..hhhhh0h.", "..hhhhhhhh", "..hhhhhhh.", "...hhh000.", "....hh0bbb", "......0bbb")
private val THINKER_UP = listOf("...hhhhh..", "..hhhhhhh.", ".hhhhhh0hh", ".hhhhhhhhh", ".hhhhhhhh.", "..hhhhhh..", "...hhh000.", "....hh0bbb", "......0bbb")

private fun thinker(b: Buf, t: Double) {
    val keys = arrayOf('a' to (Ink.SKIN to 0.5), 'b' to (Ink.SKIN to 1.0), 'l' to (Ink.SKIN to 0.72), 's' to (Ink.SILVER to 0.3), 'h' to (Ink.SKIN to 1.0))
    val up = t > 1050
    b.art(THINKER, 3, 1, Ink.SKIN, *keys)
    b.ink(Ink.SKIN) { b.soft(14.5, 16.0, 16.0, 10.5, 1.0); b.soft(15.5, 16.0, 17.0, 10.5, 1.0); b.soft(16.4, 15.0, 17.6, 10.5, 0.8) } // the forearm up to the chin
    b.art(if (up) THINKER_UP else THINKER_HEAD, 8, if (up) 1 else 2, Ink.SKIN, *keys)
    val tap = t < 1000 && tk(t, 130.0) % 2 == 1
    b.ink(Ink.SKIN) { for (x in 15..18) b.set(x, 22, 0.8); if (tap) { b.set(19, 21, 0.8); b.set(20, 21, 0.8) } else { b.set(19, 22, 0.8) } }
    b.ink(Ink.SILVER) { for (x in 5..19) b.put(x, 23, 0.4) }
}

private val THINK_S = listOf("..###....", ".###0#...", ".######..", "..##..#..", ".##..##..", "#######..", "####.###.")

private fun thinkerS(b: Buf, t: Double) { // a little one sits under the word, three dots come over his head
    b.art(THINK_S, 4, 17, Ink.SKIN)
    b.ink(Ink.YELLOW) { for (i in 0..2) if (tk(t, 260.0) % 4 > i) for (d in 0..3) b.put(13 + i * 3 + d % 2, 18 + d / 2, 1.0) }
}

// --- why: a shrug ------------------------------------------------------------------------------------------------------------

private val HAIR = arrayOf("..........aaa", "........aaaaa", ".......aaaaaa")
private val SHRUG = whole(*HAIR, // h skin, a hair, c the coat
    ".......ah00hh", ".......hhhhhh", "......hhh0hhh", "......hhh0hhh", ".......hhhhhh", ".......hhhh00", "h.h..c0hhhhhh",
    "hhhh.cc0hhhhh", "hhhh0ccc0hhhh", ".hh.ccccc0000", ".cc0ccccccccc", ".ccc0cccccccc", "..ccc0ccccccc", "...cc0ccccccc", "......ccccccc", "......ccccccc", "......ccccccc", "......ccccccc", "......ccccccc", "......ccccccc")
private val ARMS_DOWN = whole(*HAIR,
    ".......ahhhhh", ".......hhhhhh", "......hhh0hhh", "......hhh0hhh", ".......hhhhhh", ".......hhhh00", ".......hhhhhh",
    "........hhhhh", "..........hhh", ".....cccc0000", "...cccccccccc", "...cccccccccc", "...ccc0cccccc", "...ccc0cccccc", "...ccc0cccccc", "...ccc0cccccc", "...ccc0cccccc", "....hh0cccccc", ".....h0cccccc", "......0cccccc")

private fun shrug(b: Buf, t: Double) {
    val on = t in 330.0..760.0 || t > 930
    val keys = arrayOf('h' to (Ink.SKIN to 1.0), 'a' to (Ink.BROWN to 0.45), 'c' to (Ink.BLUE to 0.5))
    val lift = if (t in 330.0..400.0 || t in 930.0..1000.0) 1 else 0
    b.art(if (on) SHRUG else ARMS_DOWN, 0, 1 + lift, Ink.SKIN, *keys)
    b.ink(Ink.YELLOW) { for (y in 15..23) if (y % 3 != 1) b.set(12, y + lift, 1.0) } // the zip
}

private val SHRUG_S = arrayOf(
    listOf("....##....", "....##....", "..........", "..cccccc..", ".c.cccc.c.", "h..cccc..h", "...cccc..."),
    listOf("....##....", "h...##...h", ".c......c.", "..cccccc..", "...cccc...", "...cccc...", "...cccc..."),
)

private val SHRUG_MID = listOf("....##....", "....##....", "..........", "..cccccc..", "hcccccccch", "...cccc...", "...cccc...")

private fun shrugS(b: Buf, t: Double) = b.art(arrayOf(SHRUG_S[0], SHRUG_MID, SHRUG_S[1], SHRUG_S[1], SHRUG_MID, SHRUG_S[0])[tk(t, 130.0) % 6], 7, 17, Ink.SKIN, 'h' to (Ink.SKIN to 1.0), 'c' to (Ink.BLUE to 0.7)) // a little one shrugs

// --- why: a magic ball -------------------------------------------------------------------------------------------------------

private val EIGHT = listOf(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###.")

private fun magicBall(b: Buf, t: Double) {
    val shake = t in 320.0..760.0
    val dx = if (shake) intArrayOf(-2, 0, 2, 0)[tk(t, 55.0) % 4] else 0
    val dy = if (shake) intArrayOf(0, 1, 0, -1)[tk(t, 55.0) % 4] else 0
    val cx = 12.0 + dx; val cy = 12.0 + dy
    b.ink(Ink.INDIGO) { b.shade(Mask().circle(cx, cy, 10.6), 0.36) }
    b.ink(Ink.WHITE) { for ((x, y) in listOf(4 to 8, 5 to 7, 5 to 6, 6 to 5, 7 to 4)) b.set(x + dx, y + dy, 1.0) }
    if (t < 760) {
        b.ink(Ink.WHITE) { Grid.each { x, y -> if (hypot(x - cx, y - cy) <= 5.3) b.set(x, y, 1.0) } }
        for (y in 0..6) for (x in 0..4) if (EIGHT[y][x] == '#') b.set(10 + dx + x, 9 + dy + y, 0.0)
        return
    }
    // turned over: a dark window, an answer floats up in it
    Grid.each { x, y -> val d = hypot(x - 12.0, y - 12.5); if (d <= 8.2) b.set(x, y, 0.0); if (d in 7.3..8.2) b.ink(Ink.SILVER) { b.set(x, y, 0.75) } }
    val q = ease(up(t, 800.0, 420.0))
    val tilt = 0.5 * (1 - q) + 0.06 * sin(t / 160)
    val size = 2.0 + 4.4 * q
    val tri = turned(12.0, 12.0 + 2 * (1 - q), tilt) { u, v -> v >= -size * 0.62 && abs(u) <= (size * 1.0 - v) * 0.62 }
    b.ink(Ink.CYAN) { for (i in tri.m.indices) if (tri.m[i] && hypot(i % Grid.N - 12.0, i / Grid.N - 12.5) < 7.2) b.set(i % Grid.N, i / Grid.N, 0.15 + 0.85 * q) }
    if (q > 0.95) for ((y, w) in listOf(10 to 3, 12 to 1)) for (x in 12 - w..12 + w) b.set(x, y, 0.0)
}

private fun magicBallS(b: Buf, t: Double) { // a little ball shakes under the word
    val dx = if (t % 900 < 500) intArrayOf(-1, 0, 1, 0)[tk(t, 70.0) % 4] else 0
    b.ink(Ink.INDIGO) { b.disc(12.0 + dx, 20.0, 3.4, 0.45) }
    if (t % 900 < 500) b.art(listOf("###", "#0#", "###"), 11 + dx, 19, Ink.WHITE) else b.art(listOf("#####", ".###.", "..#.."), 10, 19, Ink.CYAN)
}

// --- why: the Sphinx ---------------------------------------------------------------------------------------------------------

private val SPHINX = whole( // f the face and the beard, s the headdress, b the breast, p the paws, e an eye, l its lid, o round it
    ".........ssss", ".......ssssss", "......0000000", ".....ssssssss", "....ss0000000", "....ss0ffffff", "...sss0ffffff", "...0000flolff", "...sss0f0e0ff", "..ssss0flolff", "..00000ffffff",
    "..ssss0fffffn", ".sssss0ffffff", ".000000fff000", ".sssss.0fffff", ".sssss0bb00ff", ".00000bbbb0ff", ".pppp0bbbb0ff", "..pppp0bbbb00", "..pppp0bbbbbb", "...p0p0bbbbb.")

private fun sphinx(b: Buf, t: Double) {
    val open = t > 600
    b.ink(Ink.AMBER) { // two pyramids behind
        for ((px, py) in listOf(20.5 to 4.0, 2.5 to 8.0)) Grid.each { x, y -> val d = y - py; if (y <= 19 && d >= 0 && abs(x - px) <= d * 0.8 + 0.4) b.set(x, y, if (x < px) 0.35 else 0.18) }
    }
    b.off(wide(mask { x, y -> (SPHINX.getOrNull(y - 1)?.getOrNull(x) ?: '.') != '.' }))
    b.art(SPHINX, 0, 1, Ink.CREAM, 'f' to (Ink.CREAM to 1.0), 'n' to (Ink.CREAM to 0.45), 's' to (Ink.AMBER to 0.72), 'b' to (Ink.BROWN to 0.22), 'p' to (Ink.AMBER to 0.85),
        'l' to (Ink.CREAM to (if (open) 0.0 else 1.0)), 'o' to (Ink.CREAM to (if (open) 0.0 else 1.0)), 'e' to (Ink.CYAN to (if (open) 1.0 else 0.0)))
    // the stone lids open: an eye burns in each hollow
    if (t > 720) b.ink(Ink.CYAN) { val v = 0.25 + 0.15 * sin((t - 720) / 75); for (k in intArrayOf(-1, 1)) for ((dx, dy) in listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)) b.set(12 + k * 3 + dx, 9 + dy, v) }
}

private fun sphinxS(b: Buf, t: Double) { // a pyramid under the word, an eye's light runs up it
    b.ink(Ink.AMBER) { for (y in 17..22) for (x in 0..24) { val w = (y - 17) * 1.4 + 0.5; if (abs(x - 12) <= w) b.put(x, y, if ((tk(t, 130.0) + y) % 6 == 0) 1.0 else if (x < 12) 0.6 else 0.28) } }
}

// --- why: the cube -------------------------------------------------------------------------------------------------------------

private val MIXED = listOf("acb", "cab", "bca") // a the bright stickers, b the middling ones, c the dark

/** One row of the cube, its front [now] turning away to the left by [a] while a bright side comes round. */
private fun Buf.cubeRow(row: Int, now: String, a: Double) {
    val h = 9.0
    for (x in 0..24) {
        val d = x - 12.0
        // where on the front, or on the side coming round, this column looks
        val front = if (cos(a) > 0.01) (d + h * sin(a)) / cos(a) else 99.0
        val side = if (sin(a) > 0.01) (d - h * cos(a)) / sin(a) else 99.0
        val on = abs(front) <= h
        val u = if (on) front else side
        if (abs(u) > h) continue
        val n = clamp(floor((u + h) / 6), 0.0, 2.0).toInt()
        val edge = min(u + h - n * 6, (n + 1) * 6 - u - h) * (if (on) cos(a) else sin(a))
        if (edge < 0.5) continue
        val c = if (on) now[n] else 'a'
        ink(if (c == 'a') Ink.YELLOW else if (c == 'b') Ink.RED else Ink.BLUE) { for (y in 4 + row * 6..8 + row * 6) set(x, y, if (c == 'a') 1.0 else if (c == 'b') 0.55 else 0.22) }
    }
}

private fun rubik(b: Buf, t: Double) { // a row slides round, another, the last: solved
    for ((row, from) in listOf(1 to 240.0, 0 to 540.0, 2 to 840.0)) b.cubeRow(row, MIXED[row], PI / 2 * ease(up(t, from, 280.0)))
    val q = (t - 1130) / 260 // a gleam runs over it from corner to corner
    if (q in 0.0..1.0) for (r in 0..2) for (c in 0..2) if (abs(r + c - 5 * q + 0.5) < 0.5) for (y in 0..4) for (x in 0..4) b.ink(Ink.YELLOW) { b.set(4 + c * 6 + x, 4 + r * 6 + y, 0.6) }
}

private fun rubikS(b: Buf, t: Double) { // a flat little cube under the word, its rows slide round in turn
    val k = tk(t, 110.0)
    for (r in 0..1) for (c in 0..2) {
        val move = if ((k / 6) % 2 == r) k % 6 else 0
        val n = Math.floorMod(c * 3 + r * 4 + move + (k / 12) * 6, 9) / 3
        b.ink(intArrayOf(Ink.RED, Ink.BLUE, Ink.YELLOW)[n]) { for (d in 0..3) b.put(8 + c * 3 + d % 2, 17 + r * 3 + d / 2, doubleArrayOf(1.0, 0.35, 0.7)[n]) }
    }
}

// --- why: a block with a question --------------------------------------------------------------------------------------------

private val ASK = listOf(".###.", "##.##", "...##", "..##.", "..#..", ".....", "..#..")
private val COIN = arrayOf(listOf(".###.", "##+##", "#+++#", "#+++#", "##+##", ".###."), listOf("..#..", ".#+#.", ".#+#.", ".#+#.", ".#+#.", "..#.."), listOf("..#..", "..#..", "..#..", "..#..", "..#..", "..#.."), listOf("..#..", ".#+#.", ".#+#.", ".#+#.", ".#+#.", "..#.."))

private fun block(b: Buf, t: Double) {
    for (from in doubleArrayOf(430.0, 1030.0)) { // the coin goes up behind the block
        val q = up(t, from, 520.0)
        if (q > 0 && q < 1) b.art(COIN[tk(t, 60.0) % 4], 10, rnd(8 - 9.5 * min(1.0, sin(min(q * 1.3, 1.0) * PI / 2)) + (if (q > 0.77) (q - 0.77) * 30 else 0.0)), Ink.YELLOW)
    }
    val since = if (t >= 1030) t - 1030 else t - 430
    val bump = if (since in 0.0..70.0) 1 else if (since in 70.0..150.0) 2 else if (since in 150.0..210.0) 1 else 0
    val y0 = 7 - bump
    b.ink(Ink.AMBER) {
        for (y in 0..10) for (x in 0..10) {
            val edge = x == 0 || y == 0 || x == 10 || y == 10
            val rivet = (x == 2 || x == 8) && (y == 2 || y == 8)
            b.set(7 + x, y0 + y, if (rivet) 0.0 else if (x == 0 && y < 10 || y == 0) 0.85 else if (edge) 0.55 else 0.28)
        }
    }
    b.art(ASK, 10, y0 + 2, Ink.WHITE)
    val jump = max(1 - abs(t - 430) / 260, 1 - abs(t - 1030) / 260).coerceAtLeast(0.0)
    val hero = if (jump > 0) HERO_UP else HERO
    b.art(hero, 9, 20 - rnd(2.2 * jump * (2 - jump)), Ink.RED)
}

private val BLOCK_S = listOf("#######", "#+00++#", "#+++0+#", "#++0++#", "#+++++#", "#++0++#", "#######")

private fun blockS(b: Buf, t: Double) { // a coin hops out of the block over and over
    val q = (t % 700) / 700
    if (q < 0.75) b.art(COIN[tk(t, 70.0) % 4], 10, rnd(2 - 2 * sin(min(1.0, q * 2) * PI / 2)), Ink.YELLOW)
    b.art(BLOCK_S, 9, 17, Ink.AMBER, '+' to (Ink.AMBER to (if (q < 0.14) 0.6 else 0.3)), '0' to (Ink.WHITE to 1.0))
}
