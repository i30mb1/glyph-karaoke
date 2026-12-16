package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// A port of the prototype's drawing pieces (docs/design/lyrics/engine.js), cell for cell: PicturesParityTest checks it.

private val HEART5 = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val NOTE5 = listOf(".##", ".#.", ".#.", "##.", "##.")
private val FLAKE3 = listOf("#.#", ".#.", "#.#")
private val EYE3 = listOf(".#.", "#.#", ".#.")
private val PHONE3 = listOf("###", "#.#", "#.#", "#.#", "###")
private val BIRD_UP = listOf("#...#", ".#.#.", "..#..")
private val BIRD_DOWN = listOf("..#..", ".#.#.", "#...#")
private val SKULL5 = listOf(".###.", "#.#.#", "#####", ".#.#.")
private val CROWN5 = listOf("#.#.#", "#####", "#####")
private val BOLT3 = listOf("..#", ".#.", "###", ".#.", "#..")
private val FLOWER3 = listOf("#.#", "###", ".#.")
private val HOME5 = listOf("..#..", ".###.", "#####", "#.#.#", "#####")
private val COIN3 = listOf(".#.", "#.#", ".#.")
private val HORN_L = listOf("#...", "##..", ".##.", ".###")
private val HORN_R = listOf("...#", "..##", ".##.", "###.")
private val ARROW3 = listOf("#.", "##", "#.")
private val EAR5 = listOf("..#..", ".###.", "#####")
private val GHOST5 = listOf(".###.", "#.#.#", "#####", "#####", "#.#.#")
private val ROCKET5 = listOf("#.##.", "#####", "#.##.")
private val INVADER_A = listOf("#.....#", ".#####.", "##.#.##", "#######", ".#...#.")
private val INVADER_B = listOf(".#...#.", ".#####.", "##.#.##", "#######", "#.....#")
private val MARCH = intArrayOf(0, 1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1)
private val CANNON3 = listOf(".#.", "###")
private val GARLAND = intArrayOf(0, 1, 1, 2, 2, 2, 1, 1, 0)
private val GOBLET3 = listOf("#.#", "###", ".#.", ".#.", "###")
private val BONE7 = listOf("##...##", "#######", "##...##")
private val PAW5 = listOf(".#.#.", "#...#", ".###.", ".###.")
private val BFLY3 = listOf(listOf("#.#", "###", "#.#"), listOf(".#.", ".#.", ".#."))
private val GEM5 = listOf(".###.", "#####", ".###.", "..#..")
private val GEM_SPARKS = listOf(6 to 4, 18 to 3, 7 to 20, 17 to 21)
private val GEM_PTS = arrayOf(doubleArrayOf(7.0, 5.0), doubleArrayOf(17.0, 5.0), doubleArrayOf(21.0, 9.0), doubleArrayOf(12.0, 21.0), doubleArrayOf(3.0, 9.0))
private val GEM_LINES = arrayOf(
    intArrayOf(7, 5, 17, 5), intArrayOf(7, 5, 3, 9), intArrayOf(17, 5, 21, 9), intArrayOf(3, 9, 21, 9), intArrayOf(3, 9, 12, 21), intArrayOf(21, 9, 12, 21),
    intArrayOf(9, 9, 12, 21), intArrayOf(15, 9, 12, 21), intArrayOf(7, 5, 9, 9), intArrayOf(17, 5, 15, 9), intArrayOf(12, 5, 9, 9), intArrayOf(12, 5, 15, 9),
)
private val GEM_GLINTS = listOf(7 to 5, 21 to 9, 12 to 5, 3 to 9)
private val KISS5 = listOf(".#.#.", "#####", ".###.")
private val KISSES = listOf(4 to 3, 16 to 4, 10 to 20)
private val PLANE5 = listOf(".#...", ".##..", "#####", ".##..", ".#...")
private val PLANE_CLOUDS = intArrayOf(3, 7, 17, 21, 10)
private val CLOUD4 = listOf(".##.", "####")
private val CUP6 = listOf("#####.", "######", "#####.", ".###..")
private val CAMERA6 = listOf(".##...", "######", "#.##.#", "######")
private val DICE_PIPS = arrayOf(
    intArrayOf(), intArrayOf(4), intArrayOf(0, 8), intArrayOf(0, 4, 8), intArrayOf(0, 2, 6, 8), intArrayOf(0, 2, 4, 6, 8), intArrayOf(0, 2, 3, 5, 6, 8),
)
private val MAIL5 = listOf("#####", "##.##", "#.#.#", "#####")
private val MAIL_LINES = arrayOf(
    intArrayOf(3, 7, 21, 7), intArrayOf(3, 19, 21, 19), intArrayOf(3, 7, 3, 19), intArrayOf(21, 7, 21, 19), intArrayOf(3, 7, 12, 14), intArrayOf(21, 7, 12, 14),
)
private val SMILE5 = listOf(".#.#.", ".....", "#...#", ".###.")
private val FROWN5 = listOf(".#.#.", ".....", ".###.", "#...#")
private val Z4 = listOf("####", "..#.", ".#..", "####")
private val FIG3 = listOf(".#.", "###", ".#.", "#.#")
private val FIG5 = listOf(".#.", "###", ".#.", ".#.", "#.#")

/**
 * The most frequent pictures have more than one look; a song shows them in turn (13.12.2026: on the owner's playlist five
 * pictures were half of all of them, and each looked the same every time).
 */
internal val PIC_LOOKS: Map<Pic, Int> by lazy {
    val own = OWN_LOOKS.groupBy { it.first }.mapValues { (_, v) -> v.maxOf { it.second } + 1 }
    (PROTOTYPE_LOOKS.keys + own.keys).associateWith { maxOf(PROTOTYPE_LOOKS[it] ?: 1, own[it] ?: 1) }
}

/** How many looks the prototype has ([SongOptions.ownWords] off: the parity tests). */
internal val PROTOTYPE_LOOKS: Map<Pic, Int> = listOf(Pic.HEART, Pic.NOTE, Pic.MOON, Pic.EYES, Pic.SMILE, Pic.FIRE).associateWith { 3 }

/** A sprite with every cell drawn as [sc] x [sc]. */
private fun Buf.sprite2(rows: List<String>, x0: Int, y0: Int, v: Double, sc: Int) {
    for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') for (i in 0 until sc) for (j in 0 until sc) put(x0 + k * sc + j, y0 + r * sc + i, v)
}

/** A small picture with a colour for every cell of it: [rgb] by row and column. */
private inline fun Buf.sprite(rows: List<String>, x0: Int, y0: Int, v: Double, rgb: (r: Int, k: Int) -> Int) {
    for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') ink(rgb(r, k)) { put(x0 + k, y0 + r, v) }
}

/** The colour of a flame where it is [v] hot (0..1): red at its tips, orange, yellow in the middle. */
private fun heat(v: Double): Int {
    val low = v < 0.55
    val k = clamp(if (low) (v - 0.25) / 0.3 else (v - 0.55) / 0.25, 0.0, 1.0).toFloat()
    return Ink.mix(if (low) Ink.RED else Ink.ORANGE, 1 - k, if (low) Ink.ORANGE else Ink.YELLOW, k)
}

private val HEARTS3 = intArrayOf(Ink.RED, Ink.PINK, Ink.ROSE)
private val NOTES3 = intArrayOf(Ink.VIOLET, Ink.PINK, Ink.CYAN)

/** The first letter of a column of the digital rain, the brightest: a green so light it is nearly white. */
private const val CODE_HEAD = 0xD2FFDC

private val SPOTS = intArrayOf(Ink.MAGENTA, Ink.CYAN, Ink.YELLOW, Ink.GREEN)
private val EYE_INKS = intArrayOf(Ink.BLUE, Ink.GREEN, Ink.BROWN)
private val LAMPS = intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN, Ink.BLUE)

private fun heartIn(x: Int, y: Int, cx: Double, cy: Double, s: Double): Boolean {
    val px = (x - cx) / s
    val py = -(y - cy) / s
    return (px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0
}

private val TREE_LAMPS = listOf(12 to 7, 10 to 10, 14 to 12, 11 to 13, 8 to 16, 13 to 16, 16 to 18, 10 to 18, 6 to 19, 13 to 19)

/** The crack of a broken word or heart: one cell left and right of the middle, row by row. */
internal val ZIGZAG = intArrayOf(0, 1, 0, -1)

/** Small decorations in the empty caps above and below the word. */
internal fun deco(pic: Pic, b: Buf, t: Double, pv: Int = 0) = b.ink(Ink.of(pic, pv)) { deco0(pic, b, t, pv) }

private fun deco0(pic: Pic, b: Buf, t: Double, pv: Int) {
    PACKED[pic to pv]?.let { it.small(b, t); return }
    if (pv > 0) { decoVar(pic, pv, b, t); return }
    when (pic) {
        Pic.THINK, Pic.HAND, Pic.CITY, Pic.FRIEND -> decoNew(pic, b, t)
        Pic.GIRL, Pic.BOY, Pic.PEOPLE, Pic.SORRY, Pic.BELIEVE, Pic.NAME, Pic.VOICE, Pic.WINDOW, Pic.ROOM, Pic.WOUND, Pic.STEPS, Pic.MOVIE, Pic.PAST, Pic.RAINBOW, Pic.AUTUMN -> decoNew2(pic, b, t)
        Pic.KISS, Pic.HUG, Pic.RING, Pic.MISS, Pic.BABY, Pic.MOM, Pic.FEEL -> decoNew3(pic, b, t)
        Pic.SAY -> decoSay(b, t)
        Pic.LIFE, Pic.AGAIN, Pic.BEST, Pic.GO, Pic.TOGETHER, Pic.WHY, Pic.BYE, Pic.LIE, Pic.WAIT, Pic.STRONG, Pic.BEAUTY, Pic.WATER, Pic.CRAZY, Pic.STOP, Pic.WEAR, Pic.FEAR, Pic.TRUTH -> {} // all their looks are in the packs
        Pic.HEART -> for ((x, ph) in listOf(3 to 0, 10 to 470, 17 to 930)) {
            b.ink(HEARTS3[x / 7]) { b.sprite(HEART5, x, 24 - flr(((t + ph) % 1400) / 1400 * 9), 0.65) }
        }
        Pic.STAR -> listOf(6 to 4, 18 to 3, 12 to 2, 5 to 19, 19 to 20, 12 to 22).forEachIndexed { i, (x, y) ->
            b.ink(if (i % 2 == 0) Ink.YELLOW else Ink.CREAM) { b.plus(x, y, max(0.0, sin(t / 260 + i * 1.7))) }
        }
        Pic.SUN -> for (c in Grid.RIM) {
            if ((c.y < 8 || c.y > 16) && (((c.angle / (2 * PI)) * 8 + t / 600) % 1 + 1) % 1 < 0.35) b.put(c.x, c.y, 0.75)
        }
        Pic.MOON -> {
            Grid.each { x, y -> if (y < 8 && hypot(x - 12.0, y - 4.0) <= 3.6 && hypot(x - 13.6, y - 3.2) > 3.0) b.put(x, y, 0.8) }
            b.ink(Ink.YELLOW) { b.plus(5, 6, 0.5 + 0.5 * sin(t / 400)); b.plus(19, 5, 0.5 + 0.5 * sin(t / 400 + 2)) }
        }
        Pic.FIRE -> for (x in 0 until 25) {
            val h = 3 + 2.5 * (0.5 + 0.5 * sin(x * 0.8 + t * 0.012)) + 2 * hash(x * 7 + floor(t / 90))
            var k = 0
            while (k <= h) {
                val y = 24 - k
                if (y < 17) break
                b.ink(heat(1 - k / (h + 1))) { b.put(x, y, (1 - k / (h + 1)) * 0.85) }
                k++
            }
        }
        Pic.RAIN -> intArrayOf(3, 6, 9, 12, 15, 18, 21).forEachIndexed { i, x ->
            val y = flr((t * (18 + i * 1.3) / 1000 + hash(i) * 30) % 30) - 3
            b.put(x, y, 0.65); b.put(x, y - 1, 0.3)
        }
        Pic.SEA -> for (x in 0 until 25) {
            b.ink(Ink.CYAN) { b.put(x, 19 + rnd(1.3 * sin(x * 0.5 - t * 0.006)), 0.7) }
            b.put(x, 22 + rnd(sin(x * 0.45 - t * 0.005 + 1.5)), 0.4)
        }
        Pic.LIGHT -> for (k in -2..2) {
            val v = 0.45 + 0.3 * sin(t / 160 + k)
            b.line(12 + k * 2, 6, 12 + k * 4, 1, v); b.line(12 + k * 2, 18, 12 + k * 4, 23, v)
        }
        Pic.EYES -> {
            val blink = (t % 1300) > 1150
            val look = rnd(sin(t / 300))
            for (cx in intArrayOf(9, 15)) {
                if (blink) { b.ink(Ink.SKIN) { for (x in cx - 1..cx + 1) b.put(x, 4, 0.7) }; continue }
                b.ink(Ink.WHITE) { b.sprite(EYE3, cx - 1, 3, 0.6) }; b.ink(Ink.BLUE) { b.put(cx + look, 4, 0.95) }
            }
        }
        Pic.PHONE -> {
            val j = buzz(t)
            b.sprite(PHONE3, 11 + j, 18, 0.75)
            if (flr(t / 150) % 2 != 0) b.ink(Ink.YELLOW) { for (y in 19..21) { b.put(8 + j, y, 0.5); b.put(16 + j, y, 0.5) } }
        }
        Pic.CLOCK -> {
            Grid.each { x, y -> val d = hypot(x - 12.0, y - 20.5); if (y >= 17 && d >= 2.6 && d <= 3.4) b.put(x, y, 0.55) }
            val a = t * 0.008
            b.ink(Ink.RED) { b.line(12, 20, rnd(12 + 2 * cos(a)), rnd(20 + 2 * sin(a)), 0.85) }
        }
        Pic.CAR -> {
            b.ink(Ink.YELLOW) { for (x in 0 until 25) if ((x + flr(t / 35)) % 5 < 3) b.put(x, 20, 0.6) }
            b.ink(Ink.SILVER) { for (x in 0 until 25) b.put(x, 23, 0.3) }
        }
        Pic.SKY -> for ((y, ph) in listOf(2 to 0, 5 to 900)) {
            val x = -5 + flr(((t + ph) * 0.012) % 32)
            val up = flr((t + ph) / 160) % 2
            b.sprite(if (up != 0) BIRD_UP else BIRD_DOWN, x, y, 0.7)
        }
        Pic.SKULL -> b.sprite(SKULL5, 10, 19, 0.7)
        Pic.CROWN -> {
            b.sprite(CROWN5, 10, 4, 0.85)
            val gem = flr(t / 200) % 3
            b.ink(intArrayOf(Ink.RED, Ink.CYAN, Ink.GREEN)[gem]) { b.put(10 + 2 * gem, 3, 1.0) }
        }
        Pic.BOLT -> if (hash(floor(t / 70)) > 0.25) b.sprite(BOLT3, 11, 1, 0.85)
        Pic.SMILE -> {}
        Pic.FLOWER -> intArrayOf(4, 11, 18).forEachIndexed { i, x ->
            b.ink(intArrayOf(Ink.RED, Ink.YELLOW, Ink.PINK)[i]) { b.sprite(FLOWER3, x, 19 + (if (sin(t / 250 + i * 2) > 0.6) 1 else 0), 0.75) }
            b.ink(Ink.GREEN) { b.put(x + 1, 22, 0.5); b.put(x + 1, 23, 0.5) }
        }
        Pic.HOME -> b.sprite(HOME5, 10, 2, 0.7) { r, _ -> if (r < 3) Ink.RED else Ink.CREAM } // a red roof, light walls
        Pic.SNOW -> intArrayOf(3, 8, 13, 18, 21).forEachIndexed { i, x ->
            val y = flr((t * 7 / 1000 + hash(i + 20) * 30) % 30) - 3
            b.sprite(FLAKE3, x - 1 + rnd(sin(t / 500 + i)), y, 0.6)
        }
        Pic.NOTE -> for ((x, ph) in listOf(4 to 0, 11 to 300, 18 to 600)) {
            val hop = rnd(1.5 * abs(sin((t + ph) / 230)))
            b.ink(NOTES3[x / 7]) { b.sprite(NOTE5, x, 19 - hop, 0.7); b.sprite(NOTE5, x + 1, 1 + hop, 0.5) }
        }
        Pic.MONEY -> intArrayOf(4, 9, 15, 20).forEachIndexed { i, x ->
            val y = flr((t * 12 / 1000 + hash(i + 9) * 30) % 30) - 3
            b.ink(Ink.YELLOW) { b.sprite(COIN3, x - 1, y, 0.6) }
        }
        Pic.BOOM, Pic.BLOOD -> {} // no decoration in the prototype
        // hearts sink instead of rising
        Pic.BROKEN -> for ((x, ph) in listOf(3 to 0, 10 to 470, 17 to 930)) {
            b.sprite(HEART5, x, 16 + flr(((t + ph) % 1400) / 1400 * 9), 0.55)
        }
        Pic.ANGEL -> { // a halo hovers over the word
            val by = rnd(0.8 * sin(t / 300))
            Grid.each { x, y ->
                if (y > 7) return@each
                val e = ((x - 12) / 5.4).pow(2) + ((y - 4 - by) / 2.2).pow(2)
                if (e <= 1 && e >= 0.42) b.ink(Ink.YELLOW) { b.put(x, y, 0.85) }
            }
        }
        Pic.DEVIL -> { // horns on the word, a tail with an arrow under it
            b.sprite(HORN_L, 6, 3, 0.85); b.sprite(HORN_R, 15, 3, 0.85)
            fun ty(x: Int) = 20 + rnd(1.4 * sin(x * 0.7 + t / 180))
            for (x in 7..16) b.put(x, ty(x), 0.6)
            b.sprite(ARROW3, 17, ty(17) - 1, 0.85)
        }
        Pic.CAT -> { // ears on the word, a tail wags under it
            for (x in intArrayOf(4, 16)) b.sprite(EAR5, x, 5, 0.8) { r, k -> if (r > 0 && k == 2) Ink.PINK else Ink.ORANGE }
            val sw = rnd(2 * sin(t / 220))
            b.line(12, 18, 12 + sw, 21, 0.7); b.line(12 + sw, 21, 12 + sw + (if (sw >= 0) 2 else -2), 23, 0.7)
        }
        Pic.GHOST -> {
            val sw = rnd(3 * sin(t / 450))
            b.sprite(GHOST5, 10 + sw, 1 + flr(t / 300) % 2, 0.75); b.sprite(GHOST5, 10 - sw, 18 + flr(t / 300 + 1) % 2, 0.55)
        }
        Pic.ROCKET -> { // a small rocket crosses the top, stars under the word
            val x = -8 + flr((t * 0.022) % 40)
            b.sprite(ROCKET5, x, 3, 0.85) { _, k -> if (k == 0 || k == 4) Ink.RED else Ink.SILVER } // red fins and nose
            b.ink(Ink.ORANGE) { for (j in 1..3) b.put(x - j, 4, (0.7 - j * 0.18) * (0.6 + 0.4 * hash(j + flr(t / 70)))) }
            b.ink(Ink.YELLOW) { listOf(6 to 20, 13 to 21, 19 to 19).forEachIndexed { i, (sx, sy) -> b.plus(sx, sy, max(0.0, sin(t / 240 + i * 2.1))) } }
        }
        Pic.GLOBE -> { // a little globe turns over the word
            Grid.each { x, y ->
                if (y > 7) return@each
                val dist = hypot(x - 12.0, y - 4.0)
                if (dist >= 2.9 && dist <= 3.7) b.put(x, y, 0.75)
            }
            val mx = 3 * sin(t / 350)
            b.ink(Ink.GREEN) {
                for (y in 1..7) b.put(12 + rnd(mx * sqrt(max(0.0, 1 - ((y - 4) / 3.3).pow(2)))), y, 0.5)
                for (x in 9..15) b.put(x, 4, 0.4)
            }
        }
        Pic.GAME -> { // an invader marches over the word, a cannon shoots from below
            val st = flr(t / 250)
            b.sprite(if (st % 2 != 0) INVADER_A else INVADER_B, 6 + MARCH[st % 12], 2, 0.8)
            b.ink(Ink.CYAN) { b.sprite(CANNON3, 11, 22, 0.7) }
            b.ink(Ink.YELLOW) { b.put(12, 21 - flr(t / 90) % 4, 0.9) }
        }
        Pic.CODE -> for (x in 1 until 25 step 3) { // digital rain above and below the word
            val sp = 9 + hash(x + 3) * 9
            val head = flr((t * sp / 1000 + hash(x) * 30) % 30) - 3
            for (j in 0 until 4) {
                val y = head - j
                if (y > 7 && y < 17) continue
                b.ink(if (j == 0) CODE_HEAD else Ink.GREEN) { b.put(x, y, if (j != 0) 0.55 - j * 0.13 else 0.85) }
            }
        }
        Pic.TREE -> { // two garlands, the lamps blink in turn
            val ph = flr(t / 280) % 2
            GARLAND.forEachIndexed { i, sag ->
                b.ink(LAMPS[i % 4]) { b.put(4 + i * 2, 3 + sag, if (i % 2 == ph) 0.95 else 0.3); b.put(4 + i * 2, 21 - sag, if (i % 2 != ph) 0.95 else 0.3) }
            }
        }
        Pic.GIFT -> for (i in 0 until 12) { // confetti
            val y = flr((t * (5 + hash(i) * 6) / 1000 + hash(i + 30) * 26) % 26) - 1
            if (y > 7 && y < 17) continue
            b.ink(Ink.any(i)) { b.put(1 + flr(hash(i + 60) * 23) + rnd(sin(t / 300 + i)), y, 0.35 + 0.6 * hash(i * 3 + flr(t / 160))) }
        }
        Pic.RADAR -> { // a beam runs round the rim, two blips answer
            val n = Grid.RIM.size
            val head = flr(((t / 1100) % 1) * n)
            for (j in 0 until 12) {
                val c = Grid.RIM[(head - j + n) % n]
                if (c.y < 8 || c.y > 16) b.put(c.x, c.y, 0.9 * (1 - j / 12.0))
            }
            if (flr(t / 300) % 2 != 0) b.ink(Ink.RED) { b.plus(8, 4, 0.8); b.plus(16, 20, 0.8) }
        }
        Pic.SMOKE -> { // wisps rise over the word, a cigarette glows under it
            for ((x0, ph) in listOf(6 to 0, 12 to 2, 18 to 4)) for (y in 0..7) b.put(x0 + rnd(1.4 * sin(y * 0.9 + t / 260 + ph)), y, 0.15 + 0.07 * y)
            for (x in 6..15) b.ink(if (x <= 7) Ink.ORANGE else Ink.WHITE) { b.put(x, 20, if (x <= 7) 0.3 else 0.55) }
            b.ink(Ink.RED) { b.put(16, 20, 0.6 + 0.4 * hash(floor(t / 120))) }
        }
        Pic.GLASS -> { // two glasses clink over the word, bubbles rise under it
            val c = if ((t % 700) < 150) 1 else 0
            for (x in intArrayOf(8 + c, 14 - c)) b.sprite(GOBLET3, x, 2, 0.8) { r, _ -> if (r == 1) Ink.ROSE else Ink.ICE } // wine in clear glass
            if (c != 0) b.ink(Ink.YELLOW) { b.put(12, 1, 1.0); b.put(12, 2, 0.6) }
            for (i in 0 until 5) b.put(4 + i * 4 + rnd(sin(t / 200 + i)), 24 - flr((t * 6 / 1000 + hash(i + 5) * 8) % 8), 0.6)
        }
        Pic.DOG -> { // a bone over the word, paw prints walk under it
            b.ink(Ink.WHITE) { b.sprite(BONE7, 9 + rnd(sin(t / 200)), 3, 0.8) }
            val st = flr(t / 350) % 2
            b.sprite(PAW5, if (st != 0) 15 else 5, if (st != 0) 20 else 19, 0.65)
        }
        Pic.BFLY -> { // two butterflies flutter about
            b.sprite(BFLY3[flr(t / 140) % 2], 5 + rnd(3 * sin(t / 500)), 3 + rnd(sin(t / 310)), 0.8)
            b.ink(Ink.CYAN) { b.sprite(BFLY3[flr(t / 140 + 1) % 2], 17 - rnd(3 * sin(t / 430)), 20 + rnd(sin(t / 270)), 0.6) }
        }
        Pic.GEM -> {
            b.sprite(GEM5, 10, 2, 0.8)
            b.ink(Ink.WHITE) { GEM_SPARKS.forEachIndexed { i, (x, y) -> b.plus(x, y, max(0.0, sin(t / 200 + i * 1.6))) } }
        }
        Pic.LIPS -> { // kisses light up in turn
            val n = flr(t / 400) % 3
            KISSES.forEachIndexed { i, (x, y) -> b.sprite(KISS5, x, y, if (i == n) 0.9 else 0.3) }
        }
        Pic.PLANE -> { // it crosses over the word, clouds under it
            val x = -6 + flr((t * 0.02) % 38)
            b.ink(Ink.WHITE) {
                b.sprite(PLANE5, x, 2, 0.85)
                for (j in 1..3) b.put(x - j * 2, 4, 0.5 - j * 0.12)
            }
            b.sprite(CLOUD4, 4, 20, 0.35); b.sprite(CLOUD4, 15, 21, 0.35)
        }
        Pic.COFFEE -> { // steam over the word, a cup under it
            for ((x0, ph) in listOf(9 to 0, 15 to 2)) for (y in 1..6) b.ink(Ink.SILVER) { b.put(x0 + rnd(sin(y * 1.1 + t / 250 + ph)), y, 0.2 + 0.08 * y) }
            b.sprite(CUP6, 9, 19, 0.7) { r, _ -> if (r == 0) Ink.BROWN else Ink.CREAM } // coffee in a light cup
        }
        Pic.CAMERA -> {
            b.sprite(CAMERA6, 9, 2, 0.75) { r, k -> if (r == 2 && k in 2..3) Ink.CYAN else Ink.SILVER } // the lens blue
            if (t % 700 < 130) b.ink(Ink.YELLOW) { b.plus(18, 3, 1.0) }
        }
        Pic.DICE -> { // a die over the word and one under it roll and land on six, by turns
            for (k in 0..1) {
                val u = (t + k * 800) % 1600
                val pip = DICE_PIPS[if (u < 600) 1 + (flr(u / 120) * 2 + k) % 5 else 6]
                val y0 = k * 18 - (if (k == 1 && u < 600 && flr(u / 120) % 2 == 0) 1 else 0)
                b.ink(if (k == 0) Ink.WHITE else Ink.RED) {
                    for (y in 0..6) for (x in 0..6) {
                        val dot = x % 2 == 1 && y % 2 == 1 && (y / 2) * 3 + x / 2 in pip
                        b.put(9 + x, y0 + y, if (dot) 1.0 else 0.2) // lit pips on a dim die: dark ones a cell wide would drown
                    }
                }
            }
        }
        Pic.INF -> { // a small sign over the word, a light runs round it
            fun q(a: Double): Pair<Int, Int> { val sn = sin(a); val c = cos(a); val k = 1 + sn * sn; return rnd(12 + 7 * c / k) to rnd(4 + 7 * sn * c / k) }
            b.ink(Ink.VIOLET) { for (i in 0 until 40) { val (x, y) = q(i / 40.0 * 2 * PI); b.put(x, y, 0.35) } }
            for (j in 0 until 8) { val (x, y) = q(t * 0.006 - j * 0.12); b.put(x, y, 0.95 - j * 0.08) }
        }
        Pic.MAIL -> b.sprite(MAIL5, -6 + flr((t * 0.018) % 38), 2 + rnd(sin(t / 180)), 0.8) // an envelope flies over the word
        Pic.WISH -> { // a star falls across the top, sparkles under the word
            val x = -3 + flr((t * 0.02) % 32)
            val y = 1 + rnd((x + 3) * 0.15)
            b.ink(Ink.ORANGE) { for (j in 1..4) b.put(x - j, y - rnd(j * 0.15), 0.6 - j * 0.12) }
            b.plus(x, y, 0.95)
            b.ink(Ink.SKY) { b.plus(6, 20, max(0.0, sin(t / 220))); b.plus(18, 21, max(0.0, sin(t / 220 + 2))) }
        }
        Pic.SAD -> { // a sad face over the word, a tear runs down
            b.sprite(FROWN5, 10, 1, 0.75)
            b.ink(Ink.CYAN) { b.put(11, 2 + flr((t % 900) / 900 * 5), 0.7) }
        }
        Pic.ALONE -> { // a small figure under the word, one star over it
            b.ink(Ink.YELLOW) { b.plus(12, 3, 0.4 + 0.4 * sin(t / 400)) }
            b.sprite(FIG3, 11 + flr(t / 800) % 2, 18, 0.75)
            for (x in 6..18) b.put(x, 22, 0.25)
        }
        Pic.EAR -> { // headphones on the word, a sound wave under it
            Grid.each { x, y -> if (y <= 7) { val d = hypot(x - 12.0, y - 8.0); if (d >= 6.3 && d <= 7.3) b.ink(Ink.SILVER) { b.put(x, y, 0.7) } } }
            b.ink(Ink.RED) { for (y in 5..7) { b.put(4, y, 0.85); b.put(5, y, 0.85); b.put(19, y, 0.85); b.put(20, y, 0.85) } }
            b.ink(Ink.CYAN) { for (x in 4..20) b.put(x, 20 + rnd(1.5 * sin(x * 0.9 - t * 0.015)), 0.5) }
        }
        Pic.DISCO -> { // a mirror ball turns over the word, spots of light dance under it
            b.ink(Ink.SILVER) { b.put(12, 0, 0.4); b.put(12, 1, 0.4) }
            val sh = flr(t / 120)
            val st = flr(t / 200)
            Grid.each { x, y -> if (y <= 7 && hypot(x - 12.0, y - 4.5) <= 2.6) b.ink(Ink.SILVER) { b.put(x, y, if ((x + y + sh) % 2 != 0) 0.9 else 0.35) } }
            for (k in 0 until 4) b.ink(SPOTS[k]) { b.put(4 + flr(hash(st * 5 + k) * 17), 18 + flr(hash(st * 3 + k + 40) * 5), 0.75) }
        }
    }
}

/** The other looks of the frequent pictures, round the word. */
private fun decoVar(pic: Pic, pv: Int, b: Buf, t: Double) {
    when ("${pic.name}$pv") {
        "HEART1" -> { // hearts in the four corners light up crosswise
            val on = flr(t / 350) % 2
            for ((x, y, k) in listOf(Triple(3, 2, 0), Triple(17, 2, 1), Triple(3, 18, 1), Triple(17, 18, 0))) b.ink(if (k == 0) Ink.RED else Ink.PINK) { b.sprite(HEART5, x, y, if (k == on) 0.85 else 0.3) }
        }
        "HEART2" -> { // Cupid's arrow flies through a heart over the word
            b.sprite(HEART5, 10, 1, 0.75)
            val ax = -4 + flr((t * 0.025) % 34)
            b.ink(Ink.AMBER) { for (j in 1..6) b.put(ax - j, 3, 0.55) }
            b.ink(Ink.SILVER) { b.put(ax, 3, 0.95); b.put(ax - 1, 2, 0.7); b.put(ax - 1, 4, 0.7); b.put(ax - 6, 2, 0.5); b.put(ax - 6, 4, 0.5) }
            b.ink(Ink.PINK) { b.sprite(HEART5, 5, 19, 0.35); b.sprite(HEART5, 15, 19, 0.35) }
        }
        "NOTE1" -> { // a note bobs over the word, an equaliser jumps under it
            b.sprite(NOTE5, 11, 1 + rnd(abs(sin(t / 230))), 0.75)
            for (x in 4..20 step 2) { val h = 1 + rnd(4 * abs(sin(t / 180 + x * 0.7))); for (k in 0 until h) b.ink(if (k < 2) Ink.GREEN else if (k < 4) Ink.YELLOW else Ink.RED) { b.put(x, 23 - k, 0.6) } }
        }
        "NOTE2" -> { // notes run along a stave, to the left over the word, to the right under it
            for (y in intArrayOf(2, 4, 6, 18, 20, 22)) b.ink(Ink.SILVER) { for (x in 0 until 25) b.put(x, y, 0.15) }
            for (k in 0 until 3) {
                val p = flr((t * 0.012 + k * 11) % 33)
                b.ink(NOTES3[k]) { b.sprite(NOTE5, 25 - p, 2 + k % 2, 0.8); b.sprite(NOTE5, p - 4, 18 + (k + 1) % 2, 0.6) }
            }
        }
        "MOON1" -> { // stars twinkle, now and then one falls
            listOf(4 to 5, 20 to 4, 12 to 2, 7 to 20, 18 to 21, 12 to 23).forEachIndexed { i, (x, y) -> b.ink(if (i % 2 == 0) Ink.YELLOW else Ink.SKY) { b.plus(x, y, max(0.0, sin(t / 300 + i * 1.3))) } }
            val q = (t % 1600) / 600
            if (q < 1) { val x = 3 + rnd(q * 18); val y = 1 + rnd(q * 5); for (j in 0 until 4) b.put(x - j, y - rnd(j * 0.3), 0.9 - j * 0.2) }
        }
        "MOON2" -> { // asleep: z's float up over the word, a small moon under it
            for (k in 0 until 3) { val p = ((t + k * 500) % 1500) / 1500; b.ink(Ink.SKY) { b.sprite(Z4, 13 + k * 2 + rnd(p * 2), 4 - flr(p * 4), 0.85 * (1 - p)) } }
            Grid.each { x, y -> if (y > 17 && hypot(x - 12.0, y - 21.0) <= 3.2 && hypot(x - 13.4, y - 20.2) > 2.6) b.put(x, y, 0.6) }
        }
        "EYES1" -> if (t % 1700 > 1550) b.ink(Ink.SKIN) { for (x in 7..17) b.put(x, 4, 0.7) } else { // one big eye over the word looks left and right, blinks
            Grid.each { x, y -> if (y <= 7) { val e = ((x - 12) / 5.5).pow(2) + ((y - 4) / 2.6).pow(2); if (e <= 1 && e >= 0.45) b.ink(Ink.WHITE) { b.put(x, y, 0.65) } } }
            val px = 12 + rnd(2.5 * sin(t / 350))
            b.ink(Ink.BLUE) { for (x in px - 1..px) for (y in 3..4) b.put(x, y, 0.95) }
        }
        "EYES2" -> listOf(4 to 4, 10 to 2, 16 to 3, 19 to 6, 6 to 19, 13 to 21, 18 to 19).forEachIndexed { i, (x, y) -> // eyes open and shut all round the word
            if (hash(flr(t / 400) * 7 + i) > 0.3) { b.ink(Ink.WHITE) { b.sprite(EYE3, x - 1, y - 1, 0.55) }; b.ink(EYE_INKS[i % 3]) { b.put(x, y, 0.95) } } else b.ink(Ink.SKIN) { for (k in -1..1) b.put(x + k, y, 0.45) }
        }
        "SMILE1" -> listOf(3 to 2, 17 to 3, 10 to 19).forEachIndexed { i, (x, y) -> b.sprite(SMILE5, x, y + rnd(sin(t / 200 + i * 2)), 0.8) } // little smileys bob
        "SMILE2" -> { // "ха" laughs in turn above and below
            val n = flr(t / 300) % 3
            listOf(4 to 2, 13 to 2, 9 to 19).forEachIndexed { i, (x, y) -> b.ink(intArrayOf(Ink.YELLOW, Ink.ORANGE, Ink.PINK)[i]) { Small.draw(b, "ХА", x, y, if (i == n) 0.9 else 0.3) } }
        }
        "FIRE1" -> for (i in 0 until 10) { // embers rise past the word, flickering
            val p = (t * (0.006 + hash(i * 3) * 0.004) + hash(i * 3 + 1) * 26) % 26
            val y = 24 - flr(p)
            if (y in 8..16) continue
            val x = 2 + flr(hash(i * 3 + 2) * 21) + rnd(sin(t / 300 + i))
            b.ink(intArrayOf(Ink.ORANGE, Ink.YELLOW, Ink.RED)[i % 3]) { b.put(x, y, if (hash(i + flr(t / 90) * 7.0) > 0.3) 0.8 else 0.35) }
        }
        "FIRE2" -> { // three candles burn under the word, their smoke curls up over it
            listOf(7, 12, 17).forEachIndexed { k, x ->
                b.ink(Ink.CREAM) { for (y in 21..23) b.put(x, y, 0.4) }
                val fl = hash(flr(t / 90) * 5.0 + k)
                b.ink(Ink.YELLOW) { b.put(x, 20, 0.95) }
                if (fl > 0.4) b.put(x, 19, 0.6)
                if (fl > 0.75) b.put(x + (if (fl > 0.87) 1 else -1), 19, 0.3)
            }
            for (j in 0 until 3) {
                val q = ((t + j * 600) % 1800) / 1800
                b.ink(Ink.SILVER) { b.put(12 + rnd(2 * sin(q * 7 + j * 2)), 7 - flr(q * 7), 0.4 * (1 - q)) }
            }
        }
        else -> decoMore(pic, pv, b, t)
    }
}

/** The groove: a word with nothing of its own moves with the beat, one way a line. [ph] is how far into beat [n] it is. */
/** A phone buzzing: 1 LED aside every 80 ms for half a second, then still (a shake every frame read as a flicker). */
private fun buzz(t: Double) = if (flr(t / 500) % 2 == 0) flr(t / 80) % 2 else 0

internal fun groove(k: Int, b: Buf, ph: Double, n: Int, sm: Boolean) {
    when (k) {
        0 -> for (x in 4..20 step 2) { // an equaliser under the word, its echo over it
            val h = rnd((1 + hash(n * 13 + x) * 5) * (1 - ph).pow(1.3))
            for (j in 0 until h) { b.put(x, 23 - j, 0.55); b.put(x, 1 + j, 0.3) }
        }
        1 -> { val v = (if (n % 4 == 0) 0.8 else 0.55) * (1 - ph) * (1 - ph); Grid.RIM.forEach { c -> b.put(c.x, c.y, v) } }
        2 -> for (j in 0 until 8) { // sparks fly off the word on every beat
            val a = j / 8.0 * 2 * PI + n * 0.7
            val r = 7 + ph * 6
            val x = rnd(12 + r * cos(a))
            val y = rnd(12 + r * sin(a))
            if (y < 8 || y > 16) b.put(x, y, 0.75 * (1 - ph))
        }
        3 -> { // two lights run round the rim, a lap in four beats
            val l = Grid.RIM.size
            val h = flr(((((n + ph) / 4) % 1) + 1) % 1 * l)
            for (j in 0 until 6) for (o in intArrayOf(0, l shr 1)) { val c = Grid.RIM[((h + o - j) % l + l) % l]; b.put(c.x, c.y, 0.8 - j * 0.12) }
        }
        4 -> { val l = rnd(6 * (1 - ph)); for (x in 12 - l..12 + l) b.put(x, if (sm) 17 else 18, 0.5) }
    }
}

private val STAR_PTS = Array(10) { i ->
    val r = if (i % 2 != 0) 4.4 else 11.0
    val a = -PI / 2 + i * PI / 5
    doubleArrayOf(12 + r * cos(a), 12.6 + r * sin(a))
}
private val BOLT_PTS = arrayOf(
    doubleArrayOf(15.0, 0.0), doubleArrayOf(7.0, 13.0), doubleArrayOf(12.0, 13.0), doubleArrayOf(9.0, 25.0),
    doubleArrayOf(19.0, 9.0), doubleArrayOf(13.0, 9.0), doubleArrayOf(17.0, 0.0),
)
private val CROWN_TIPS = arrayOf(5 to 7, 12 to 4, 19 to 7)

/**
 * A full-matrix picture in the pause after an accent word that ends a line; [d] is the pause length, ms. [fade]: its brightness
 * at the edges of the pause when [t] is not the time of the pause ([PicTime]).
 */
internal fun pict(pic: Pic, b: Buf, t: Double, d: Double, pv: Int = 0, fade: Double = clamp(min(t / 80, (d - t) / 150), 0.0, 1.0)) = b.ink(Ink.of(pic, pv)) { pict0(pic, b, t, d, pv, fade) }

private fun pict0(pic: Pic, b: Buf, t: Double, d: Double, pv: Int, fade: Double) {
    fun dim(v: Double) = v * (0.5 + 0.5 * fade)
    if (pic to pv in PACKED && bigLook(pic, pv, b, t) { dim(it) }) return
    if (pv > 0 && bigLook(pic, pv, b, t) { dim(it) }) return
    if (pv > 0) { pictVar(pic, pv, b, t, d) { dim(it) }; return }
    if (pv == 0 && bigPic(pic, b, t, d) { dim(it) }) return
    when (pic) {
        Pic.THINK, Pic.HAND, Pic.CITY, Pic.FRIEND -> {} // always drawn by bigPic5
        Pic.GIRL, Pic.BOY, Pic.PEOPLE, Pic.SORRY, Pic.BELIEVE, Pic.NAME, Pic.VOICE, Pic.WINDOW, Pic.ROOM, Pic.WOUND, Pic.STEPS, Pic.MOVIE, Pic.PAST, Pic.RAINBOW, Pic.AUTUMN -> {} // always drawn by bigPic6
        Pic.KISS, Pic.HUG, Pic.RING, Pic.MISS, Pic.BABY, Pic.MOM, Pic.FEEL -> {} // always drawn by bigPic7
        Pic.SAY -> {} // always drawn by bigPic8
        Pic.LIFE, Pic.AGAIN, Pic.BEST, Pic.GO, Pic.TOGETHER, Pic.WHY, Pic.BYE, Pic.LIE, Pic.WAIT, Pic.STRONG, Pic.BEAUTY, Pic.WATER, Pic.CRAZY, Pic.STOP, Pic.WEAR, Pic.FEAR, Pic.TRUTH -> {} // all their looks are in the packs
        Pic.HEART -> {
            val m = t % 700
            val big = m < 160 || (m > 260 && m < 380)
            val s = if (big) 7.4 else 6.4
            Grid.each { x, y ->
                val px = (x - 12) / s
                val py = -(y - 12.75) / s
                if ((px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0) b.put(x, y, dim(0.95))
            }
        }
        Pic.STAR -> Grid.each { x, y -> if (inPoly(x.toDouble(), y.toDouble(), STAR_PTS)) b.put(x, y, dim(0.95)) }
        Pic.SUN -> {
            val rot = floor(t / 120) * (PI / 24)
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                if (dist <= 4.6) { b.put(x, y, dim(1.0)); return@each }
                if (dist >= 6.5 && dist <= 10.5) {
                    val a = atan2(y - 12.0, x - 12.0) - rot
                    val m = ((a % (PI / 4)) + PI / 4) % (PI / 4)
                    if (min(m, PI / 4 - m) * dist < 0.8) b.put(x, y, dim(0.8))
                }
            }
        }
        Pic.MOON -> {
            Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= 9.5 && hypot(x - 16.5, y - 8.5) > 8) b.put(x, y, dim(0.9)) }
            b.plus(17, 15, dim(0.5 + 0.5 * sin(t / 220))); b.plus(20, 9, dim(0.5 + 0.5 * sin(t / 220 + 2)))
        }
        Pic.FIRE -> {
            val cx = 12 + rnd(1.2 * sin(t * 0.006))
            Grid.each { x, y ->
                val yn = (24 - y) / 22.0
                val hw = 8.5 * max(0.0, 1 - yn).pow(0.8) * (0.85 + 0.15 * sin(t * 0.02 + y))
                val dx = abs(x - cx - yn * 2 * sin(t * 0.005 + yn * 3))
                if (dx > hw) return@each
                if (yn > 0.6 && hash(x + y * 25 + floor(t / 70) * 625) > 0.7) return@each
                val v = 0.35 + 0.65 * (1 - dx / (hw + 0.01)) * (1 - yn * 0.5)
                b.ink(heat(v - 0.12 - 0.2 * yn)) { b.put(x, y, dim(v)) } // redder at the edges and up at the tips
            }
        }
        Pic.RAIN -> {
            Grid.each { x, y ->
                if (y <= 8 && (hypot(x - 8.0, y - 6.0) <= 3.5 || hypot(x - 13.0, y - 4.5) <= 4.2 || hypot(x - 17.5, y - 6.5) <= 3)) {
                    b.put(x, y, dim(0.75))
                }
            }
            for (i in 0 until 8) {
                val x = 5 + i * 2 + (i % 2)
                val y = 10 + flr((t * 22 / 1000 + hash(i) * 14) % 14)
                b.put(x, y, dim(0.9)); b.put(x, y - 1, dim(0.4))
            }
        }
        Pic.SEA -> {
            Grid.each { x, y ->
                val s = 13 + rnd(2 * sin(x * 0.4 - t * 0.006))
                if (y == s) b.put(x, y, dim(1.0)) else if (y > s) b.put(x, y, dim(0.3))
            }
            val bob = rnd(sin(t * 0.006))
            for (r in 0 until 6) for (k in 0..r) b.put(12 + k, 5 + r + bob, dim(0.95))
            for (k in 9..16) b.put(k, 11 + bob, dim(0.8))
        }
        Pic.BOOM -> {
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val r1 = t * 0.024
                val r2 = t * 0.024 - 5
                val v = max(0.0, 1 - abs(dist - r1) * 1.2) * (1 - r1 / 20) + (if (r2 > 0) max(0.0, 1 - abs(dist - r2) * 1.2) * 0.6 else 0.0)
                if (v > 0.15) b.put(x, y, dim(v))
            }
            for (i in 0 until 12) {
                val a = i / 12.0 * 2 * PI + hash(i) * 0.4
                val r = t * (0.012 + hash(i + 3) * 0.008)
                b.put(rnd(12 + r * cos(a)), rnd(12 + r * sin(a)), dim(0.9))
            }
        }
        Pic.MONEY -> {
            val rx = 8.5 * abs(cos(t * 0.006)) + 0.6
            Grid.each { x, y ->
                val e = ((x - 12) / rx).pow(2) + ((y - 12) / 9.5).pow(2)
                if (e <= 1 && e >= 0.62) b.put(x, y, dim(0.9))
            }
            if (rx > 6.5) Font.draw(b, "\$", 10, 9, dim(1.0))
        }
        Pic.SNOW -> {
            val rot = floor(t / 300) * (PI / 12)
            for (k in 0 until 6) {
                val a = rot + k * PI / 3
                val ex = rnd(12 + 10.5 * cos(a))
                val ey = rnd(12 + 10.5 * sin(a))
                val mx = rnd(12 + 6 * cos(a))
                val my = rnd(12 + 6 * sin(a))
                b.line(12, 12, ex, ey, dim(0.95))
                for (s in intArrayOf(-1, 1)) {
                    val ba = a + s * PI / 3
                    b.line(mx, my, rnd(mx + 3 * cos(ba)), rnd(my + 3 * sin(ba)), dim(0.8))
                }
            }
        }
        Pic.NOTE -> {
            val bob = rnd(1.5 * sin(t / 160))
            Grid.each { x, y ->
                val yy = y - bob
                fun head(cx: Int, cy: Int) = ((x - cx) / 3.2).pow(2) + ((yy - cy) / 2.4).pow(2) <= 1
                val beamY = 4 + rnd((x - 9) * -0.2)
                if (head(7, 18) || head(17, 16) || ((x == 9 || x == 10) && yy >= 5 && yy <= 18) ||
                    ((x == 19 || x == 20) && yy >= 3 && yy <= 16) || (x >= 9 && x <= 20 && yy >= beamY && yy <= beamY + 2)
                ) b.put(x, y, dim(0.95))
            }
        }
        Pic.LIGHT -> {
            // two flashes only (photosensitivity: never more than 3 flashes a second), then turning rays
            if (t < 110 || (t >= 330 && t < 440)) { Grid.each { x, y -> b.put(x, y, dim(0.85)) }; return }
            val rot = floor(t / 90) * (PI / 36)
            for (k in 0 until 12) {
                val a = rot + k * PI / 6
                b.line(rnd(12 + 4 * cos(a)), rnd(12 + 4 * sin(a)), rnd(12 + 11 * cos(a)), rnd(12 + 11 * sin(a)), dim(if (k % 2 != 0) 0.5 else 0.9))
            }
            Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= 2.5) b.put(x, y, dim(1.0)) }
        }
        Pic.EYES -> {
            val blink = (t % 1100) > 960
            val look = rnd(1.6 * sin(t * 0.005))
            for (cx in intArrayOf(7, 17)) {
                if (blink) { for (x in cx - 4..cx + 4) b.put(x, 12, dim(0.9)); continue }
                Grid.each { x, y ->
                    val e = ((x - cx) / 4.6).pow(2) + ((y - 12) / 3.4).pow(2)
                    if (e <= 1 && e >= 0.45) b.put(x, y, dim(0.85))
                    if (abs(x - cx - look) <= 1 && abs(y - 12) <= 1) b.put(x, y, dim(1.0))
                }
            }
        }
        Pic.PHONE -> {
            val j = buzz(t)
            Grid.each { x, y ->
                val px = x - j
                if (px >= 8 && px <= 16 && y >= 4 && y <= 20 && (px == 8 || px == 16 || y == 4 || y == 20)) b.put(x, y, dim(0.9))
                if (px >= 11 && px <= 13 && y == 18) b.put(x, y, dim(0.6))
            }
            if (flr(t / 160) % 2 != 0) for (y in 9..15) {
                b.put(5 + j, y, dim(0.6)); b.put(19 + j, y, dim(0.6))
                if (y >= 10 && y <= 14) { b.put(3 + j, y, dim(0.35)); b.put(21 + j, y, dim(0.35)) }
            }
        }
        Pic.CLOCK -> {
            Grid.each { x, y -> val dist = hypot(x - 12.0, y - 12.0); if (dist >= 9.6 && dist <= 10.6) b.put(x, y, dim(0.6)) }
            for (k in 0 until 12) {
                val a = k * PI / 6
                b.put(rnd(12 + 8.3 * cos(a)), rnd(12 + 8.3 * sin(a)), dim(if (k % 3 != 0) 0.35 else 0.8))
            }
            val am = t * 0.012 - PI / 2
            val ah = t * 0.0015 - PI / 2
            b.line(12, 12, rnd(12 + 8 * cos(am)), rnd(12 + 8 * sin(am)), dim(1.0))
            b.line(12, 12, rnd(12 + 5 * cos(ah)), rnd(12 + 5 * sin(ah)), dim(0.9))
        }
        Pic.CAR -> {
            b.line(1, 24, 10, 8, dim(0.8)); b.line(23, 24, 14, 8, dim(0.8))
            for (x in 2..22) b.put(x, 7, dim(0.25))
            for (k in 0 until 4) {
                val p = (t * 0.0013 + k / 4.0) % 1
                val y = rnd(8 + 16 * p * p)
                val len = 1 + rnd(3 * p)
                for (j in 0 until len) b.put(12, y + j, dim(0.5 + 0.5 * p))
            }
        }
        Pic.SKY -> {
            Grid.each { x, y ->
                if (hypot(x - 5 - (t * 0.004) % 4, y - 18.0) <= 2.4 || hypot(x - 18.0, y - 5.0) <= 2.2) b.put(x, y, dim(0.3))
            }
            val bx = rnd(3 + 18 * clamp(t / d, 0.0, 1.0))
            val wy = if (flr(t / 170) % 2 != 0) 7 else 15
            b.line(bx - 6, wy, bx - 1, 12, dim(0.95)); b.line(bx + 1, 12, bx + 6, wy, dim(0.95))
            b.put(bx, 12, dim(1.0)); b.put(bx, 11, dim(1.0)); b.put(bx - 1, 12, dim(1.0)); b.put(bx + 1, 12, dim(1.0))
        }
        Pic.SKULL -> {
            val jaw = flr(t / 130) % 2
            Grid.each { x, y ->
                val jy = y - jaw
                val jw = x >= 8 && x <= 16 && jy >= 16 && jy <= 20
                var on = (hypot(x - 12.0, y - 10.0) <= 7.6 && y <= 15) || jw
                if (hypot(x - 9.0, y - 10.0) <= 1.9 || hypot(x - 15.0, y - 10.0) <= 1.9) on = false
                if ((x == 12 && y == 13) || (y == 14 && x >= 11 && x <= 13)) on = false
                if (jw && (x == 10 || x == 12 || x == 14) && jy >= 18) on = false
                if (on) b.put(x, y, dim(0.9))
            }
        }
        Pic.CROWN -> {
            Grid.each { x, y ->
                val band = x >= 4 && x <= 20 && y >= 16 && y <= 20 && !(y == 18 && (x == 8 || x == 12 || x == 16))
                var spike = false
                for ((tx, ty) in CROWN_TIPS) {
                    if (y >= ty && y < 16 && abs(x - tx) <= (y - ty).toDouble() / (16 - ty) * 4 + 0.5) spike = true
                }
                if (band || spike) b.put(x, y, dim(0.9))
            }
            val tip = CROWN_TIPS[flr(t / 250) % 3]
            b.plus(tip.first, tip.second - 2, dim(1.0))
        }
        Pic.BOLT -> {
            if (t >= 150 && t < 230) Grid.each { x, y -> b.put(x, y, dim(0.45)) }
            val fl = if (t > 230 && hash(floor(t / 60)) < 0.3) 0.55 else 1.0
            Grid.each { x, y -> if (y <= t / 150 * 25 && inPoly(x + 0.5, y + 0.5, BOLT_PTS)) b.put(x, y, dim(0.95 * fl)) }
        }
        Pic.SMILE -> {
            val m = t % 1300
            val wink = m > 800 && m < 1050
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val mouth = hypot(x - 12.0, y - 11.0)
                var on = dist >= 10 && dist <= 11
                if (y >= 7 && y <= 10 && (x == 8 || x == 9)) on = true
                if (!wink && y >= 7 && y <= 10 && (x == 15 || x == 16)) on = true
                if (wink && y == 9 && x >= 14 && x <= 17) on = true
                if (y >= 14 && mouth >= 5.4 && mouth <= 6.5) on = true
                if (on) b.put(x, y, dim(0.9))
            }
        }
        Pic.FLOWER -> {
            val g = clamp(t / 450, 0.3, 1.0)
            val rot = floor(t / 200) * 0.1
            b.line(12, 24, 12, 14, dim(0.6)); b.line(12, 20, 15, 18, dim(0.5)); b.line(12, 21, 9, 19, dim(0.5))
            Grid.each { x, y ->
                var on = false
                for (k in 0 until 6) {
                    val a = rot + k * PI / 3
                    if (hypot(x - 12 - 5 * g * cos(a), y - 8 - 5 * g * sin(a)) <= 1.7 * g + 0.3) on = true
                }
                val c = hypot(x - 12.0, y - 8.0)
                if (c <= 1.6) b.put(x, y, dim(1.0)) else if (on && c > 2.2) b.put(x, y, dim(0.8))
            }
        }
        Pic.HOME -> {
            val lit = flr(t / 400) % 2 != 0
            Grid.each { x, y ->
                val wall = x >= 6 && x <= 18 && y >= 12 && y <= 21 && (x == 6 || x == 18 || y == 21)
                val roof = y >= 4 && y <= 11 && abs(abs(x - 12) - (y - 4) * 8 / 7.0) <= 0.6
                val eave = y == 11 && x >= 4 && x <= 20
                val chim = (x == 16 || x == 17) && y >= 5 && y <= 8
                if (wall || roof || eave || chim) b.put(x, y, dim(0.9))
                if (x >= 11 && x <= 13 && y >= 16 && y <= 20) b.put(x, y, dim(0.4))
                if (y >= 14 && y <= 15 && ((lit && (x == 8 || x == 9)) || (!lit && (x == 15 || x == 16)))) b.put(x, y, dim(1.0))
            }
        }
        Pic.BLOOD -> {
            val dy = min(0, flr(t / 20) - 10)
            Grid.each { x, y ->
                val yy = y - dy
                if (hypot(x - 12.0, yy - 15.0) <= 6 || (yy >= 3 && yy <= 15 && abs(x - 12) <= (yy - 3) / 12.0 * 6)) b.put(x, y, dim(0.9))
            }
        }
        Pic.BROKEN -> { // a heart that cracks down the middle; the halves slide apart
            val s = 6.9
            val q = clamp((t - 450) / 350, 0.0, 1.0)
            Grid.each { x, y ->
                val px = (x - 12) / s
                val py = -(y - 12.75) / s
                if ((px * px + py * py - 1).pow(3) - px * px * py * py * py > 0) return@each
                val z = 12 + ZIGZAG[y % 4]
                if (t >= 300 && x == z) return@each
                val side = if (x < z) -1 else 1
                b.put(x + side * rnd(q * 2), y + side * rnd(q), dim(0.95))
            }
        }
        Pic.ANGEL -> { // halo, head, robe; the wings beat
            val fl = 1.5 * sin(t / 180)
            Grid.each { x, y ->
                val ax = abs(x - 12)
                val e = ((x - 12) / 4.6).pow(2) + ((y - 3) / 1.6).pow(2)
                if (e <= 1 && e >= 0.4) { b.put(x, y, dim(1.0)); return@each }
                if (hypot(x - 12.0, y - 8.0) <= 2.3) { b.put(x, y, dim(0.95)); return@each }
                if (y >= 11 && y <= 21 && ax <= 1 + (y - 11) * 0.38) { b.put(x, y, dim(0.9)); return@each }
                if (ax >= 3 && ax <= 11) {
                    val u = (ax - 3) / 8.0
                    val top = 11 - fl * u - sin(u * PI) * 3.5
                    val bot = top + 1.5 + (1 - u) * 5 + (if (ax % 3 == 2) 1 else 0)
                    if (y >= top && y <= bot) b.put(x, y, dim(0.7))
                }
            }
        }
        Pic.DEVIL -> { // a horned head that laughs
            val bob = flr(t / 140) % 2
            Grid.each { x, y ->
                val ax = abs(x - 12)
                val yy = y - bob + 1
                var on = hypot(x - 12.0, yy - 14.0) <= 7.6
                if (yy >= 2 && yy <= 9 && ax >= 4.5 + (9 - yy) / 7.0 * 5 && ax <= 8 + (9 - yy) / 7.0 * 1.5) on = true
                if (ax >= 2 && ax <= 5 && yy >= 11 && yy <= 13 && yy - 11 >= (5 - ax) * 0.67 - 0.5) on = false
                if ((yy == 17 && ax <= 4 && ax % 2 == 0) || (yy == 18 && ax <= 3) || (yy == 16 && ax == 5)) on = false
                if (on) b.put(x, y, dim(0.9))
            }
        }
        Pic.CAT -> { // a cat's face: it blinks, an ear twitches
            val blink = (t % 1200) > 1050
            val tw = if (flr(t / 300) % 4 == 0) 1 else 0
            Grid.each { x, y ->
                val ax = abs(x - 12)
                val u = (10 - y) / (if (x > 12) 6.0 + tw else 6.0) // the right ear grows a dot when it twitches
                var on = ((x - 12) / 8.2).pow(2) + ((y - 15) / 6.6).pow(2) <= 1
                if (u >= 0 && u <= 1 && ax >= 3 + u * 4 && ax <= 8.5 - u * 1.5) on = true
                if (ax >= 3 && ax <= 5 && (if (blink) y == 14 else y >= 13 && y <= 15 && ax != 4)) on = false
                if ((y == 17 && ax <= 1) || (y == 18 && ax == 0) || (y == 19 && ax == 1)) on = false
                if (on) b.put(x, y, dim(0.9))
            }
            for (s in intArrayOf(-1, 1)) { b.line(12 + s * 9, 16, 12 + s * 12, 15, dim(0.5)); b.line(12 + s * 9, 18, 12 + s * 11, 19, dim(0.5)) }
        }
        Pic.GHOST -> { // it floats, looks about, its hem ripples
            val bob = rnd(1.5 * sin(t / 260))
            val look = rnd(sin(t / 420))
            val ph = flr(t / 160)
            Grid.each { x, y ->
                val yy = y - bob
                val ax = abs(x - 12)
                var on = (yy <= 10 && hypot(x - 12.0, yy - 10.0) <= 7.5) || (yy > 10 && yy <= 18 && ax <= 7) || (yy > 18 && yy <= 20 && ax <= 7 && (x + ph) % 4 < 2)
                if (yy >= 8 && yy <= 11 && (abs(x - 9 - look) <= 1 || abs(x - 15 - look) <= 1)) on = false
                if (yy >= 14 && yy <= 15 && ax <= 1) on = false
                if (on) b.put(x, y, dim(0.9))
            }
        }
        Pic.ROCKET -> { // shakes on the pad, then lifts off past the stars
            val p = clamp(t / d, 0.0, 1.0)
            val go = p >= 0.3
            val up = if (go) rnd(((p - 0.3) / 0.7).pow(2) * 9) else 0
            val sh = if (go) 0 else flr(t / 50) % 2
            intArrayOf(2, 5, 8, 16, 19, 22, 20).forEachIndexed { i, sx ->
                val sy = flr(((if (go) (t - 0.3 * d) * 0.03 else 0.0) + hash(i) * 25) % 25)
                b.put(sx, sy, dim(0.5)); if (go) b.put(sx, sy - 1, dim(0.25))
            }
            Grid.each { x, y ->
                val px = x - 12 - sh
                val py = y - 4 + up
                val ax = abs(px)
                var on = (py >= 0 && py < 4 && ax <= py * 0.75) || (py >= 4 && py <= 12 && ax <= 3) || (py >= 9 && py <= 13 && ax >= 4 && ax <= 4 + (py - 9) * 0.5)
                if (on && hypot(px.toDouble(), py - 6.5) <= 1.5) on = false
                if (on) { b.put(x, y, dim(0.9)); return@each }
                if (py >= 13 && ax <= 2) {
                    val l = 3 + (if (go) 3.0 else p / 0.3 * 2) + 2 * hash(px + flr(t / 60) * 7)
                    if (py - 13 <= l - ax * 1.5) b.put(x, y, dim(0.45 + 0.5 * hash(px * 3 + py + flr(t / 60))))
                }
            }
        }
        Pic.GLOBE -> { // a wire globe turns
            val r = 10.6
            val rot = t * 0.0022
            Grid.each { x, y -> val dist = hypot(x - 12.0, y - 12.0); if (dist >= r - 0.5 && dist <= r + 0.5) b.put(x, y, dim(0.9)) }
            for (lat in doubleArrayOf(-0.52, 0.0, 0.52)) {
                val yy = rnd(12 + r * sin(lat))
                val hw = r * cos(lat)
                var x = ceil(12 - hw).toInt()
                while (x <= 12 + hw) { b.put(x, yy, dim(0.4)); x++ }
            }
            for (k in 0 until 6) {
                val lon = rot + k * PI / 3
                val c = cos(lon)
                val sn = sin(lon)
                if (c <= 0) continue
                var px = 0
                var py = 0
                for (j in -9..9) {
                    val lat = j * PI / 20
                    val x = rnd(12 + r * cos(lat) * sn)
                    val y = rnd(12 + r * sin(lat))
                    if (j > -9) b.line(px, py, x, y, dim(0.4 + 0.5 * c))
                    px = x; py = y
                }
            }
        }
        Pic.GAME -> { // pong
            fun tri(v: Double, lo: Int, hi: Int): Double { val sp = hi - lo; val m = v % (2 * sp); return lo + (if (m < sp) m else 2 * sp - m) }
            val bx = rnd(tri(t * 0.014, 4, 19))
            val by = rnd(tri(t * 0.009 + 3, 5, 18))
            for (y in 4..20 step 2) b.put(12, y, dim(0.3))
            val pl = by.coerceIn(6, 18)
            val pr = rnd(by * 0.6 + 5).coerceIn(6, 18)
            for (k in -2..2) { b.put(3, pl + k, dim(0.9)); b.put(21, pr + k, dim(0.9)) }
            b.put(bx, by, dim(1.0)); b.put(bx + 1, by, dim(1.0)); b.put(bx, by + 1, dim(1.0)); b.put(bx + 1, by + 1, dim(1.0))
        }
        Pic.CODE -> for (x in 0 until 25) { // digital rain over the whole disc
            val sp = 12 + hash(x * 3 + 1) * 16
            val head = flr((t * sp / 1000 + hash(x + 40) * 32) % 32) - 4
            for (j in 0 until 7) {
                val y = head - j
                b.ink(if (j == 0) CODE_HEAD else Ink.GREEN) { b.put(x, y, dim(if (j == 0) 1.0 else (0.85 - j * 0.1) * (0.55 + 0.45 * hash(x * 31 + y * 7 + flr(t / 110))))) }
            }
        }
        Pic.TREE -> { // a fir tree: the lamps blink in turn, the star twinkles
            val ph = flr(t / 260) % 2
            Grid.each { x, y ->
                val ax = abs(x - 12)
                if (y >= 20 && y <= 22 && ax <= 1) { b.put(x, y, dim(0.6)); return@each }
                if ((y >= 4 && y <= 9 && ax <= (y - 4) * 0.7 + 0.3) || (y >= 9 && y <= 14 && ax <= (y - 9) * 0.9 + 1.5) || (y >= 14 && y <= 19 && ax <= (y - 14) * 1.1 + 2.6)) b.put(x, y, dim(0.4))
            }
            TREE_LAMPS.forEachIndexed { i, (x, y) -> b.put(x, y, dim(if (i % 2 == ph) 1.0 else 0.4)) }
            b.plus(12, 2, dim(0.7 + 0.3 * sin(t / 120)))
        }
        Pic.GIFT -> { // a box with a bow: the lid jumps and sparks fly out
            val u = t - 350
            val pop = if (u < 0) 0 else rnd(4 * abs(sin(u / 170)) * exp(-u / 450))
            Grid.each { x, y ->
                val ax = abs(x - 12)
                val ly = y + pop
                if (y >= 12 && y <= 21 && ax <= 7) b.put(x, y, dim(if (ax <= 1) 1.0 else if (ax == 7 || y == 21) 0.9 else 0.4))
                if (ly >= 9 && ly <= 11 && ax <= 8) b.put(x, y, dim(if (ax <= 1) 1.0 else 0.9))
                if ((ly == 6 && ax >= 2 && ax <= 3) || (ly == 7 && ax >= 1 && ax <= 4) || (ly == 8 && ax <= 2)) b.put(x, y, dim(1.0))
            }
            if (u >= 0 && u < 900) for (i in 0 until 6) {
                val a = -PI / 2 + (i - 2.5) * 0.5
                val r = u * 0.02
                b.put(rnd(12 + r * cos(a)), rnd(9 + r * sin(a) + (u / 400).pow(2) * 3), dim(1 - u / 900))
            }
        }
        Pic.RADAR -> { // the beam turns, the blips light up as it passes
            val a0 = t * 0.0045
            fun ago(x: Int, y: Int) = (((a0 - atan2(y - 12.0, x - 12.0)) % (2 * PI)) + 2 * PI) % (2 * PI)
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                if (dist > 11.8) return@each
                var v = if (abs(dist - 5.5) <= 0.5 || abs(dist - 11) <= 0.5) 0.22 else if (x == 12 || y == 12) 0.15 else 0.0
                val da = ago(x, y)
                if (da < 1.3 && dist > 0.5) v = max(v, 0.85 * (1 - da / 1.3))
                if (v > 0.05) b.put(x, y, dim(v))
            }
            for ((x, y) in listOf(17 to 7, 6 to 15, 15 to 18)) b.plus(x, y, dim(max(0.0, 1 - ago(x, y) / 4)))
            b.line(12, 12, rnd(12 + 11 * cos(a0)), rnd(12 + 11 * sin(a0)), dim(1.0))
        }
        Pic.SMOKE -> { // a cigarette; the smoke curls up from its ember
            for (x in 6..16) for (y in 21..22) b.put(x, y, dim(if (x <= 8) 0.35 else 0.7))
            for (y in 21..22) b.put(17, y, dim(0.6 + 0.4 * hash(flr(t / 110) + y)))
            for (k in 0 until 2) for (y in 19 downTo 2) {
                val h = 19 - y
                val x = rnd(17 - h * 0.25 + (1 + h * 0.22) * sin(h * 0.55 - t / 240 + k * 2.4))
                val v = (0.85 - h * 0.035) * (if (k != 0) 0.6 else 1.0)
                b.put(x, y, dim(v)); if (h > 5) b.put(x + 1, y, dim(v * 0.6))
            }
        }
        Pic.GLASS -> { // a cocktail glass: the drink sways, bubbles rise
            val tilt = 0.12 * sin(t / 240)
            Grid.each { x, y ->
                val ax = abs(x - 12)
                val hw = (13 - y) * 1.05
                if (y >= 4 && y <= 13) {
                    if (abs(ax - hw) <= 0.6 || (y == 4 && ax <= hw)) b.put(x, y, dim(0.9))
                    else if (ax < hw && y >= 7 + rnd((x - 12) * tilt)) b.put(x, y, dim(0.4))
                } else if ((y > 13 && y <= 20 && ax == 0) || (y == 21 && ax <= 5)) b.put(x, y, dim(0.9))
            }
            for (i in 0 until 4) {
                val yy = 12 - flr((t * 5 / 1000 + hash(i) * 5) % 5)
                b.put(12 + rnd((hash(i + 9) - 0.5) * 2 * max(0, 11 - yy)), yy, dim(1.0))
            }
        }
        Pic.DOG -> { // a dog's face: the tongue pants, an ear flaps
            val pant = flr(t / 180) % 2
            val fl = if (flr(t / 400) % 3 == 0) 1 else 0
            Grid.each { x, y ->
                val ax = abs(x - 12)
                var v = if (((x - 12) / 7.2).pow(2) + ((y - 13) / 7.0).pow(2) <= 1) 0.6 else 0.0
                if (((ax - 8.5) / 2.6).pow(2) + ((y - 10 - (if (x > 12) fl else 0)) / 5.2).pow(2) <= 1) v = 0.95
                if (ax in 2..3 && y in 10..11) v = 0.0
                if ((ax <= 1 && y in 13..14) || (ax == 0 && y == 15) || (ax in 1..2 && y == 16)) v = 0.0
                if (ax <= 1 && y >= 17 && y <= 19 + pant) v = 1.0
                if (v != 0.0) b.put(x, y, dim(v))
            }
        }
        Pic.BFLY -> { // the wings beat
            val w = 0.25 + 0.75 * abs(cos(t / 170))
            Grid.each { x, y ->
                val ax = abs(x - 12)
                if (ax == 0) { if (y in 7..19) b.put(x, y, dim(1.0)); return@each }
                val up = ((ax - 1 - 5 * w) / (5 * w)).pow(2) + ((y - 10) / 4.6).pow(2) <= 1
                val lo = ((ax - 1 - 3.5 * w) / (3.5 * w)).pow(2) + ((y - 17) / 3.3).pow(2) <= 1
                if (!(up || lo)) return@each
                b.put(x, y, dim(if (w > 0.7 && hypot(ax - 1 - 5 * w, y - 10.0) <= 1.2) 0.25 else 0.75))
            }
            b.line(12, 7, 10, 4, dim(0.6)); b.line(12, 7, 14, 4, dim(0.6))
        }
        Pic.GEM -> { // a cut stone: a shine slides over it, the corners glint
            val sh = flr(t * 0.02)
            Grid.each { x, y -> if (inPoly(x + 0.01, y + 0.01, GEM_PTS) && ((x + y - sh) % 30 + 30) % 30 < 3) b.put(x, y, dim(0.45)) }
            for (l in GEM_LINES) b.line(l[0], l[1], l[2], l[3], dim(0.85))
            val g = GEM_GLINTS[flr(t / 300) % 4]
            b.plus(g.first, g.second, dim(1.0))
        }
        Pic.LIPS -> { // lips that pucker for a kiss
            val pk = max(0.0, sin(t / 260))
            val sx = 1 - 0.3 * pk
            val sy = 1 + 0.25 * pk
            Grid.each { x, y ->
                val u = abs(x - 12) / (10 * sx)
                if (u > 1) return@each
                val top = 12 - sy * (4.2 * (1 - u * u) + 1.3 * exp(-((u - 0.3) / 0.2).pow(2)) - 1.6 * exp(-(u / 0.15).pow(2)))
                val bot = 12 + sy * 5.5 * (1 - u * u).pow(0.8)
                if (y == 12 && u < 0.85) return@each
                if (y >= top && y <= bot) b.put(x, y, dim(if (y < 12) 0.95 else 0.8))
            }
        }
        Pic.PLANE -> { // seen from above: it banks, clouds slide past
            val sh = rnd(2 * sin(t / 270))
            PLANE_CLOUDS.forEachIndexed { i, cx ->
                val cy = flr((t * 0.012 + hash(i + 2) * 28) % 28) - 2
                for (j in 0 until 3) b.put(cx + j - 1, cy, dim(0.3))
            }
            Grid.each { x, y ->
                val ax = abs(x - 12 - sh)
                if ((y in 3..21 && ax <= (if (y < 5) 0 else 1)) || (y in 9..13 && ax <= (y - 8) * 2) || (y in 19..21 && ax <= (y - 18) * 1.4 + 0.5)) b.put(x, y, dim(0.9))
            }
        }
        Pic.COFFEE -> { // a cup; the steam curls
            Grid.each { x, y ->
                if (y in 11..19 && x >= 5 + max(0, y - 17) && x <= 16 - max(0, y - 17)) b.put(x, y, dim(if (y == 11) 1.0 else 0.7))
                if (x in 17..20 && y in 12..17 && (x == 20 || y == 12 || y == 17) && !(x == 20 && (y == 12 || y == 17))) b.put(x, y, dim(0.7))
                if (y == 21 && x in 4..20) b.put(x, y, dim(0.5))
            }
            for (k in 0 until 2) for (y in 9 downTo 2) b.put(8 + k * 5 + rnd(1.3 * sin((9 - y) * 0.8 - t / 230 + k * 2)), y, dim(0.25 + 0.06 * y))
        }
        Pic.CAMERA -> { // the shutter clicks, the flash lamp pops
            val shot = t % 1100 < 140
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 13.5)
                var v = if (x in 3..21 && y in 8..19) (if (x == 3 || x == 21 || y == 8 || y == 19) 0.9 else 0.35) else 0.0
                if (x in 7..11 && y in 6..7) v = 0.9
                if (dist <= 4.4) v = if (dist >= 3.4 || shot) 1.0 else if (dist <= 1.3) 0.8 else 0.12
                if (v != 0.0) b.put(x, y, dim(v))
            }
            if (shot) b.plus(18, 5, dim(1.0)) else b.put(18, 6, dim(0.5))
        }
        Pic.DICE -> { // it rolls, then lands on six
            val roll = t < d * 0.6
            val n = if (roll) 1 + flr(hash(flr(t / 130) + 5) * 6) else 6
            val j = if (roll) ZIGZAG[flr(t / 65) % 4] else 0
            val pip = DICE_PIPS[n]
            Grid.each { x, y ->
                val px = x - 12 - j
                val py = y - 12
                val ax = abs(px)
                val ay = abs(py)
                if (ax > 8 || ay > 8 || ax + ay > 15) return@each
                if (ax == 8 || ay == 8 || ax + ay == 15) { b.put(x, y, dim(0.9)); return@each }
                val cx = rnd(px / 5.0)
                val cy = rnd(py / 5.0)
                b.put(x, y, dim(if (abs(px - cx * 5) <= 1 && abs(py - cy * 5) <= 1 && (cy + 1) * 3 + cx + 1 in pip) 1.0 else 0.12))
            }
        }
        Pic.INF -> { // a light runs round the sign for ever
            fun q(a: Double): Pair<Int, Int> { val sn = sin(a); val c = cos(a); val k = 1 + sn * sn; return rnd(12 + 10.4 * c / k) to rnd(12 + 14.5 * sn * c / k) }
            for (i in 0 until 96) { val (x, y) = q(i / 96.0 * 2 * PI); b.put(x, y, dim(0.35)); b.put(x, y + 1, dim(0.35)) }
            for (j in 0 until 22) { val (x, y) = q(t * 0.0042 - j * 0.07); val v = dim(1 - j / 24.0); b.put(x, y, v); b.put(x, y + 1, v) }
        }
        Pic.MAIL -> { // an envelope lands with a shake; a new-message light blinks on its corner
            val sx = if (t < 400) ZIGZAG[flr(t / 50) % 4] else 0
            for (l in MAIL_LINES) b.line(l[0] + sx, l[1], l[2] + sx, l[3], dim(0.9))
            b.line(3 + sx, 19, 8 + sx, 14, dim(0.4)); b.line(21 + sx, 19, 16 + sx, 14, dim(0.4))
            if (t > 400 && flr(t / 250) % 2 != 0) b.plus(21, 6, dim(1.0))
        }
        Pic.WISH -> { // a star falls across the sky, then sparkles
            val p = clamp(t / 700, 0.0, 1.0)
            val cx = 5 + 9 * p
            val cy = 5 + 8 * p
            val pts = Array(10) { i -> val r = if (i % 2 != 0) 2.4 else 5.6; val a = -PI / 2 + i * PI / 5; doubleArrayOf(cx + r * cos(a), cy + r * sin(a)) }
            Grid.each { x, y -> if (inPoly(x.toDouble(), y.toDouble(), pts)) b.put(x, y, dim(1.0)) }
            for (j in 2..14) for (o in intArrayOf(-1, 0, 1)) b.put(rnd(cx - j * 0.75 + o * 0.6), rnd(cy - j * 0.66 - o * 0.7), dim(0.75 * (1 - j / 15.0) * (1 - 0.6 * p)))
            if (p >= 1) listOf(5 to 17, 19 to 6, 8 to 21, 20 to 18, 3 to 10).forEachIndexed { i, (x, y) -> b.plus(x, y, dim(max(0.0, sin((t - 700) / 150 + i * 1.4)))) }
        }
        Pic.SAD -> { // a sad face, a tear runs down
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val m = hypot(x - 12.0, y - 21.0)
                if ((dist >= 10 && dist <= 11) || (y >= 7 && y <= 10 && (x == 8 || x == 9 || x == 15 || x == 16)) || (y >= 15 && y <= 18 && m >= 5.4 && m <= 6.5)) b.put(x, y, dim(0.9))
            }
            val ty = 11 + flr((t % 1000) / 1000 * 9)
            b.put(8, ty, dim(0.8)); b.put(8, ty + 1, dim(0.6))
        }
        Pic.ALONE -> { // a figure alone under a street lamp
            for (y in 4..19) b.put(17, y, dim(0.55))
            b.line(13, 4, 17, 4, dim(0.55))
            for (x in 12..14) b.put(x, 5, dim(1.0))
            val fl = 0.18 + 0.08 * hash(flr(t / 110))
            Grid.each { x, y -> if (y >= 6 && y <= 19 && abs(x - 13) <= (y - 5) * 0.45) b.put(x, y, dim(fl)) }
            b.sprite(FIG5, 11, 15, dim(0.95))
            for (x in 3..21) b.put(x, 20, dim(0.35))
        }
        Pic.EAR -> { // headphones, the beat rings out between them
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 13.0)
                if (y <= 13 && dist >= 8.3 && dist <= 9.5) b.put(x, y, dim(0.85))
                if (((x >= 2 && x <= 5) || (x >= 19 && x <= 22)) && y >= 11 && y <= 18) b.put(x, y, dim(0.95))
            }
            val r = 1 + ((t / 400) % 1) * 5
            Grid.each { x, y -> if (x > 6 && x < 18 && abs(hypot(x - 12.0, y - 15.0) - r) < 0.5) b.put(x, y, dim(0.7 * (1 - (r - 1) / 5))) }
        }
        Pic.DISCO -> { // a mirror ball turns, sparks fly off it
            b.line(12, 0, 12, 3, dim(0.5))
            val sh = flr(t / 100)
            val st = flr(t / 150)
            Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= 8.2) b.put(x, y, dim(if ((x + sh) % 3 == 0) 1.0 else if ((x + y) % 2 != 0) 0.55 else 0.3)) }
            for (k in 0 until 4) {
                val n = st * 4 + k
                val a = hash(n) * 2 * PI
                val r = 9.6 + hash(n + 50) * 2
                b.plus(rnd(12 + r * cos(a)), rnd(12 + r * sin(a)), dim(0.85))
            }
        }
    }
}

/** The other looks of the frequent pictures, on the whole disc. */
private fun pictVar(pic: Pic, pv: Int, b: Buf, t: Double, d: Double, dim: (Double) -> Double) {
    when ("${pic.name}$pv") {
        "HEART1" -> { // the heart fills up from the bottom
            val lv = 21 - rnd(clamp(t / (d * 0.7), 0.0, 1.0) * 16)
            Grid.each { x, y -> if (heartIn(x, y, 12.0, 12.75, 7.4)) b.put(x, y, dim(if (heartIn(x, y, 12.0, 12.75, 5.9)) (if (y >= lv) 0.85 else 0.12) else 0.95)) }
        }
        "HEART2" -> for (i in 0 until 9) { // hearts float up all over the disc
            b.sprite(HEART5, 1 + (i * 7) % 20, 25 - flr((t * (8 + hash(i) * 6) / 1000 + hash(i + 3) * 30) % 30), dim(0.5 + 0.45 * hash(i + 7)))
        }
        "NOTE1" -> { // a speaker throbs
            val p = 0.5 + 0.5 * sin(t / 90)
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                if (dist >= 9.8 && dist <= 10.8) b.put(x, y, dim(0.8))
                else if (dist <= 2.2) b.put(x, y, dim(0.95))
                else if (abs(dist - (4.2 + 1.2 * p)) < 0.5 || abs(dist - (7 + 0.8 * p)) < 0.45) b.put(x, y, dim(0.6))
            }
        }
        "NOTE2" -> for (i in 0 until 3) b.sprite2(NOTE5, 3 + i * 7, 7 - rnd(3 * abs(sin((t + i * 200) / 230))), dim(0.95), 2) // three big notes hop
        "MOON1" -> { // a full moon with craters, a cloud drifts over it
            val cx = -4 + (t * 0.014) % 36
            Grid.each { x, y ->
                val cl = minOf(hypot(x - cx, y - 15.0) - 2.6, hypot(x - cx - 3, y - 13.0) - 2.8, hypot(x - cx - 6, y - 15.0) - 2.6)
                if (cl <= 0) { b.put(x, y, dim(0.95)); return@each }
                if (cl <= 1 || hypot(x - 12.0, y - 12.0) > 8.5) return@each // a dark edge keeps the cloud apart from the moon
                b.put(x, y, dim(if (hypot(x - 9.0, y - 9.0) <= 1.6 || hypot(x - 15.0, y - 14.0) <= 2.1 || hypot(x - 10.0, y - 16.0) <= 1.2) 0.2 else 0.55))
            }
        }
        "MOON2" -> { // a crescent sleeps, z's float up
            Grid.each { x, y -> if (hypot(x - 9.0, y - 13.0) <= 6.5 && hypot(x - 11.5, y - 11.0) > 5.6) b.put(x, y, dim(0.85)) }
            for (k in 0 until 3) { val p = ((t + k * 600) % 1800) / 1800; b.sprite(Z4, 14 + rnd(p * 6), 14 - rnd(p * 12), dim(0.95 * (1 - p * 0.7))) }
        }
        "EYES1" -> if (t % 1600 > 1450) { for (x in 2..22) b.put(x, 12, dim(0.9)) } else { // one big eye looks round and blinks
            val lx = 12 + rnd(4 * sin(t / 400))
            Grid.each { x, y ->
                val e = ((x - 12) / 10.5).pow(2) + ((y - 12) / 6.2).pow(2)
                val dist = hypot((x - lx).toDouble(), y - 12.0)
                if (e <= 1 && e >= 0.72) b.put(x, y, dim(0.85))
                else if (e < 0.72 && dist <= 2.2) b.put(x, y, dim(1.0))
                else if (e < 0.72 && dist >= 3.2 && dist <= 4.2) b.put(x, y, dim(0.6))
            }
        }
        "EYES2" -> { // two eyes roll round, the right one winks
            val lx = rnd(1.6 * cos(t / 250))
            val ly = rnd(1.2 * sin(t / 250))
            val wink = t % 1400 > 1100
            for (cx in intArrayOf(7, 17)) {
                if (wink && cx == 17) { for (x in cx - 4..cx + 4) b.put(x, 12, dim(0.9)); continue }
                Grid.each { x, y ->
                    val e = ((x - cx) / 4.6).pow(2) + ((y - 12) / 3.4).pow(2)
                    if (e <= 1 && e >= 0.45) b.put(x, y, dim(0.85))
                    if (e < 1 && abs(x - cx - lx) <= 1 && abs(y - 12 - ly) <= 1) b.put(x, y, dim(1.0))
                }
            }
        }
        "SMILE1" -> { // laughing: squeezed eyes, open mouth, it shakes
            val sx = rnd(sin(t / 60))
            Grid.each { x, y ->
                val px = x - sx
                val dist = hypot(px - 12.0, y - 12.0)
                if ((dist >= 10 && dist <= 11) || (y >= 14 && hypot(px - 12.0, y - 13.0) <= 6.2)) b.put(x, y, dim(0.9))
            }
            b.line(6 + sx, 7, 9 + sx, 9, dim(0.9)); b.line(9 + sx, 9, 6 + sx, 11, dim(0.9))
            b.line(18 + sx, 7, 15 + sx, 9, dim(0.9)); b.line(15 + sx, 9, 18 + sx, 11, dim(0.9))
        }
        "SMILE2" -> { // a wink and a kiss
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val m = hypot(x - 12.0, y - 11.0)
                if ((dist >= 10 && dist <= 11) || (y >= 7 && y <= 10 && (x == 8 || x == 9)) || (y == 9 && x >= 14 && x <= 17) || (y >= 14 && m >= 5.4 && m <= 6.5)) b.put(x, y, dim(0.9))
            }
            if (t > 500) b.sprite(HEART5, 17, 3 - flr(((t - 500) % 900) / 900 * 3), dim(0.85))
        }
        "FIRE1" -> { // the flame of Glyph Flame rises from the bottom of the disc, sparks fly out of its tips
            val grow = clamp(t / 400, 0.0, 1.0)
            Grid.each { x, y ->
                val rise = (y - 4) / 20.0
                val n = noise(x * 0.45, y * 0.35 + t / 110) * 0.65 + noise(x * 0.9, y * 0.7 + t / 60) * 0.35
                val v = rise * 1.5 - 0.62 - (1 - grow) * 0.8 + (n - 0.5) * 0.9 - abs(x - 12) / 26.0
                if (v > 0.05) b.ink(heat(v * 1.2)) { b.put(x, y, dim(clamp(v * 1.6, 0.0, 1.0))) }
            }
            val m = flr(t / 350)
            val ph = (t % 350) / 350
            for (i in 0 until 4) b.put(rnd(8 + hash(m * 11 + i) * 8 + sin(ph * 3 + i) * 1.2), rnd(12 - ph * 9 - hash(m * 5 + i) * 2), dim((1 - ph) * 0.9 * grow))
        }
        "FIRE2" -> { // a match is struck: it slides, flares and burns with a flickering flame
            val sx = if (t < 250) rnd((1 - t / 250) * 6) else 0
            b.ink(Ink.CREAM) { b.line(5 + sx, 21, 14 + sx, 12, dim(0.45)) }
            b.ink(if (t < 250) Ink.RED else Ink.YELLOW) { for (dx in 0..1) for (dy in 0..1) b.put(15 + sx + dx, 10 + dy, dim(if (t < 250) 0.6 else 0.95)) }
            if (t >= 250 && t < 500) { // the flare
                val r = (t - 250) / 250 * 7
                Grid.each { x, y -> if (abs(hypot(x - 15.5, y - 10.5) - r) < 0.7) b.ink(Ink.YELLOW) { b.put(x, y, dim(0.8 * (1 - (t - 250) / 250))) } }
            }
            if (t >= 250) {
                val g = clamp((t - 250) / 300, 0.0, 1.0)
                val fl = hash(flr(t / 80) * 3.0)
                val h = (4 + 3 * g) * (0.85 + 0.3 * fl)
                Grid.each { x, y ->
                    val up = 10.0 - y // rows above the head
                    if (up < -1 || up > h) return@each
                    val w = 2.2 * g * sin(PI * (up + 1) / (h + 1)) + 0.3 // a teardrop
                    val dist = abs(x - (15.5 + (fl - 0.5) * 0.8 * up / h))
                    val core = dist < w * 0.45 && up < h * 0.6
                    if (dist <= w) b.ink(if (core) Ink.YELLOW else Ink.ORANGE) { b.put(x, y, dim(if (core) 1.0 else 0.55)) }
                }
            }
        }
    }
}

/** Even-odd point-in-polygon test. */
private fun inPoly(x: Double, y: Double, p: Array<DoubleArray>): Boolean {
    var c = false
    var j = p.size - 1
    for (i in p.indices) {
        if ((p[i][1] > y) != (p[j][1] > y) && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) c = !c
        j = i
    }
    return c
}
