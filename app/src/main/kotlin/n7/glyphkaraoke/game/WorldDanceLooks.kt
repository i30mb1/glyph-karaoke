package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** More looks of forever, the dance and the world (15.12.2026: each was shown too often for its two or three looks). */
internal val WORLD_DANCE_LOOKS: List<Look> = listOf(
    Look(Pic.INF, 3, "невозможн* загадк* тайн* impossible mystery puzzle*", ::penroseS, ::penrose),
    Look(Pic.INF, 4, "зеркал* отражен* вижу смотр* mirror* reflection* see look*", ::mirrorsS, ::mirrors),
    Look(Pic.INF, 5, "числ* счита* сколько тысяч* миллион* count* number* thousand million", ::piS, ::piStream),
    Look(Pic.INF, 6, "бег* беж* устал* работ* run* running tired work*", ::hamsterS, ::hamster),
    Look(Pic.INF, 7, "раст* корн* ветв* дерев* grow* root* branch* tree*", ::fractalS, ::fractal),
    Look(Pic.INF, 8, "кружи* карусел* детств* carousel* round spin* child*", ::carouselS, ::carousel),
    Look(Pic.INF, 9, "пад* снова опять fall* again repeat", ::dominoS, ::domino),
    Look(Pic.DISCO, 3, "рук* море вод* hand* arm* sea water", ::octopusS, ::octopus),
    Look(Pic.DISCO, 4, "игр* шаг* влево вправо game* step* left right", ::padS, ::pad),
    Look(Pic.DISCO, 5, "голов* улиц* двор* head street* break*", ::breakerS, ::breaker),
    Look(Pic.DISCO, 6, "кост* умр* смерт* мертв* bone* dead death die*", ::skeletonS, ::skeleton),
    Look(Pic.DISCO, 7, "свет* луч* огн* light* laser* neon", ::lasersS, ::lasers),
    Look(Pic.DISCO, 8, "плать* юбк* кружи* верт* dress* skirt* twirl* spin*", ::skirtS, ::skirt),
    Look(Pic.DISCO, 9, "латин* жар* лето летом ритм* latin* hot summer rhythm*", ::maracasS, ::maracas),
    Look(Pic.GLOBE, 3, "лун* космос* вдал* moon space far away", ::earthriseS, ::earthrise),
    Look(Pic.GLOBE, 4, "войн* дружб* любов* добр* war wars peace love", ::peaceS, ::peace),
    Look(Pic.GLOBE, 5, "город* стран* везде огн* city cities countr* everywhere lights", ::mapS, ::worldMap),
    Look(Pic.GLOBE, 6, "плеч* груз* тяж* сил* shoulder* weight heavy strong", ::atlasS, ::atlas),
    Look(Pic.GLOBE, 7, "внутри глуб* ядр* жар* inside deep core hot", ::coreS, ::core),
    Look(Pic.GLOBE, 8, "музык* песн* пой* поет music song* sing* listen*", ::earthFaceS, ::earthFace),
    Look(Pic.GLOBE, 9, "вверх вниз игр* рук* нит* up down play* hand* string*", ::yoyoS, ::yoyo),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun turn(a: Double) = ((a % (2 * PI)) + 2 * PI) % (2 * PI)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** Takes the middle band, where the word is, off a small look. */
private fun Buf.clearWord() { for (y in 8..16) for (x in 0 until Grid.N) a[y * Grid.N + x] = 0f }

/** A little picture in colours: each letter of [rows] with its ink, '.' empty. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, v: Double, vararg inks: Pair<Char, Int>) {
    for (r in rows.indices) for ((k, ch) in rows[r].withIndex()) if (ch != '.') ink(inks.firstOrNull { it.first == ch }?.second ?: pen) { put(x0 + k, y0 + r, v) }
}

/** Land on a turning ball of radius [r]: the continents of [MAP] at ([x], [y]) from its middle, turned by [rot]. */
private fun land(x: Double, y: Double, r: Double, rot: Double): Boolean {
    val px = x / r
    val py = y / r
    val q = 1 - px * px - py * py
    if (q < 0) return false
    val lon = atan2(px, sqrt(q)) + rot
    val col = floor(turn(lon + PI) / (2 * PI) * 25).toInt().coerceIn(0, 24)
    return MAP.getOrNull(floor((py + 0.86) * 8.6).toInt())?.get(col) == '#'
}

/** The Earth: bright land on a dim sea, lighter towards the light. */
private fun Buf.ball(cx: Double, cy: Double, r: Double, rot: Double, sea: Double = 0.3, ground: Double = 0.9) = Grid.each { x, y ->
    val dx = x - cx
    val dy = y - cy
    val d = hypot(dx, dy)
    if (d > r) return@each
    val lit = 1 - 0.3 * (dx * 0.5 + dy * 0.866) / r
    val on = land(dx, dy, r, rot)
    ink(if (on) Ink.GREEN else Ink.BLUE) { put(x, y, min(1.0, (if (on) ground else if (d > r - 1) sea * 1.5 else sea) * lit)) }
}

// --- forever: the impossible triangle: each bar goes behind the next, a light runs round it and never comes to an end -----------------------

/** Which of the three bars of the impossible triangle the cell is on, -1 none. */
private fun bar(x: Int, y: Int, s: Double): Int {
    val dx = (x - 12.0) / s
    val dy = (y - 13.6) / s
    val r1 = 1.9
    val w = 2.75
    val d = DoubleArray(3) { k -> val a = PI / 2 + k * 2 * PI / 3; dx * cos(a) + dy * sin(a) }
    val top = d.max()
    if (top <= r1 || top > r1 + 2 * w || d.min() < -(2 * r1 + 3.0 * w)) return -1
    val outer = (0..2).filter { d[it] > r1 + w }
    if (outer.isNotEmpty()) return if (outer.size == 1) outer[0] else if ((outer[0] + 1) % 3 == outer[1]) outer[1] else outer[0]
    val inner = (0..2).filter { d[it] > r1 }
    val k = if (inner.size == 1) inner[0] else if ((inner[0] + 1) % 3 == inner[1]) inner[0] else inner[1]
    return (k + 1) % 3
}

private fun penrose(b: Buf, t: Double) {
    val s = pop(t)
    val own = IntArray(Grid.N * Grid.N) { bar(it % Grid.N, it / Grid.N, s) }
    fun at(x: Int, y: Int) = if (x in 0 until Grid.N && y in 0 until Grid.N) own[y * Grid.N + x] else -1
    val inks = intArrayOf(Ink.CYAN, Ink.BLUE, Ink.SKY)
    Grid.each { x, y ->
        val k = at(x, y)
        if (k < 0) return@each
        // a dark line where one bar passes before another
        if (at(x + 1, y) > k || at(x, y + 1) > k || at(x - 1, y) > k || at(x, y - 1) > k) return@each
        b.ink(inks[k]) { b.put(x, y, doubleArrayOf(0.95, 0.35, 0.6)[k]) }
    }
    if (t < 220) return
    // a light goes round and round along the bars
    val q = (t / 420) % 3
    val k = q.toInt()
    fun corner(i: Int): Pair<Double, Double> { val a = PI / 2 + PI / 3 + i * 2 * PI / 3; return 12 + 9.3 * cos(a) to 13.6 + 9.3 * sin(a) }
    val (x0, y0) = corner(k)
    val (x1, y1) = corner(k + 1)
    val spot = Mask().circle(x0 + (x1 - x0) * (q - k), y0 + (y1 - y0) * (q - k), 1.5)
    b.off(wide(spot))
    b.ink(Ink.RED) { for (i in spot.m.indices) if (spot.m[i]) b.set(i % Grid.N, i / Grid.N, 1.0) }
}

private fun penroseS(b: Buf, t: Double) {
    val path = listOf(12 to 1, 13 to 2, 14 to 3, 15 to 4, 16 to 5, 17 to 6, 15 to 6, 13 to 6, 11 to 6, 9 to 6, 7 to 6, 8 to 5, 9 to 4, 10 to 3, 11 to 2)
    b.ink(Ink.CYAN) { for ((x, y) in path) b.put(x, y, 0.6); for (x in 7..17) b.put(x, 6, 0.6); for (y in 3..4) b.put(12, y, 0.0) }
    val k = tk(t, 90.0) % path.size
    b.ink(Ink.RED) { val (x, y) = path[k]; b.put(x, y, 1.0); b.put(x, y - 1, 0.8) }
    b.ink(Ink.CYAN) { for (x in 6..18) if ((x + tk(t, 90.0)) % 4 != 0) b.put(x, 21, 0.6) }
}

// --- forever: a mirror in a mirror in a mirror ---------------------------------------------------------------------------------------

private fun mirrors(b: Buf, t: Double) {
    val run = (t / 620) % 1.0
    val came = ease(t / 220)
    for (k in 0..6) {
        val s = 0.60.pow(k + run - 1.0)
        val w = 9.0 * s * came
        val h = 11.5 * s * came
        if (w < 0.8 || h > 24) continue
        // each one hangs a little to the right of the last and higher: the corridor bends away
        val off = (1 - s.coerceAtMost(1.0))
        val cx = 12 + 1.5 * off
        val cy = 12 - 1.0 * off
        val edge = if (s > 0.75) 1.2 else if (s > 0.35) 0.8 else 0.55
        b.ink(if (k % 2 == 0) Ink.AMBER else Ink.ICE) {
            Grid.each { x, y ->
                val ax = abs(x - cx)
                val ay = abs(y - cy)
                if (ax <= w + 0.5 && ay <= h + 0.5 && (ax > w + 0.5 - edge * 1.2 || ay > h + 0.5 - edge * 1.2)) b.put(x, y, clamp(0.95 - 0.07 * (k + run), 0.3, 1.0))
            }
        }
    }
}

private fun mirrorsS(b: Buf, t: Double) {
    val run = (t / 900) % 1.0
    for (k in 0..3) {
        val s = 0.62.pow(k + run - 1.0)
        val w = 10.5 * s
        if (w > 13) continue
        b.ink(if (k % 2 == 0) Ink.AMBER else Ink.ICE) { Grid.each { x, y -> val m = max(abs(x - 12.0), abs(y - 12.0) * 0.95); if (abs(m - w) < 0.5) b.put(x, y, 0.9) } }
    }
    b.clearWord()
}

// --- forever: the digits of pi go on and on -----------------------------------------------------------------------------------------------

private const val PI_DIGITS = "3.14159265358979323846"
private val DIG = mapOf(
    '0' to listOf(".##.", "#..#", "#..#", "#..#", "#..#", "#..#", ".##."), '1' to listOf("..#.", ".##.", "..#.", "..#.", "..#.", "..#.", ".###"),
    '2' to listOf(".##.", "#..#", "...#", "..#.", ".#..", "#...", "####"), '3' to listOf("###.", "...#", "...#", ".##.", "...#", "...#", "###."),
    '4' to listOf("#..#", "#..#", "#..#", "####", "...#", "...#", "...#"), '5' to listOf("####", "#...", "###.", "...#", "...#", "#..#", ".##."),
    '6' to listOf(".##.", "#...", "###.", "#..#", "#..#", "#..#", ".##."), '7' to listOf("####", "...#", "..#.", "..#.", ".#..", ".#..", ".#.."),
    '8' to listOf(".##.", "#..#", "#..#", ".##.", "#..#", "#..#", ".##."), '9' to listOf(".##.", "#..#", "#..#", ".###", "...#", "...#", ".##."),
    '.' to listOf(".", ".", ".", ".", ".", ".", "#"),
)

private fun Buf.digits(x0: Double, y0: Int, v: Double) {
    var x = x0
    for (c in PI_DIGITS) {
        val g = DIG.getValue(c)
        if (x > -5 && x < 25) sprite(g, rnd(x), y0, v)
        x += g[0].length + 1
    }
}

private fun piStream(b: Buf, t: Double) {
    val y = rnd(-12 * (1 - ease(t / 240)))
    // the sign itself, big
    b.ink(Ink.YELLOW) {
        b.shade(Mask().rect(5, 2 + y, 19, 3 + y).rect(8, 4 + y, 9, 12 + y).rect(15, 4 + y, 16, 11 + y).rect(16, 12 + y, 18, 12 + y).cells(4, 4 + y, 7, 12 + y, 18, 11 + y), 0.85)
    }
    b.ink(Ink.CYAN) { b.digits(5 - max(0.0, t - 300) / 34, 15, 1.0) }
}

private fun piS(b: Buf, t: Double) {
    b.ink(Ink.YELLOW) { b.art(listOf("#######", ".#...#.", ".#...#.", ".#...#.", "##...##"), 9, 1, 0.9) }
    b.ink(Ink.CYAN) { b.digits(4 - (t / 80) % 60, 17, 0.9) }
}

// --- forever: a hamster runs in its wheel ----------------------------------------------------------------------------------------------------

private val HAMSTER = listOf(
    "..........ee....",
    "....###...eee...",
    "..######d######.",
    ".#######d###oo#.",
    "t#######d###oo##",
    "t########d#####n",
    ".########dwwww#.",
    "..#####wwwwww...",
)

private fun hamster(b: Buf, t: Double) {
    val s = pop(t)
    val a = t / 330
    b.ink(Ink.SILVER) {
        b.ring(12.0, 12.0, 10.9 * s, 1.0, 0.95)
        // the rungs of the wheel run by under its feet
        for (k in 0 until 12) { val q = a + k * PI / 6; b.soft(12 + 8.6 * s * cos(q), 12 + 8.6 * s * sin(q), 12 + 10.2 * s * cos(q), 12 + 10.2 * s * sin(q), 0.6) }
    }
    if (t < 120) return
    val hop = if (tk(t, 90.0) % 2 == 0) 0 else 1
    val y0 = 11 - hop
    b.ink(Ink.ORANGE) {
        for (r in HAMSTER.indices) for ((k, ch) in HAMSTER[r].withIndex()) when (ch) {
            '#' -> b.put(4 + k, y0 + r, if (r < 4) 0.75 else 0.55)
            'd' -> b.put(4 + k, y0 + r, 0.25)
            't' -> b.put(4 + k, y0 + r, 0.9)
            'e' -> b.ink(Ink.PINK) { b.put(4 + k, y0 + r, 0.95) }
            'w' -> b.ink(Ink.CREAM) { b.put(4 + k, y0 + r, 0.95) }
            'n' -> b.ink(Ink.PINK) { b.put(4 + k, y0 + r, 1.0) }
        }
        // the feet
        val f = tk(t, 90.0) % 2
        for ((x, d) in listOf(7 to f, 8 to f, 15 to 1 - f, 16 to 1 - f)) b.put(x + (if (d == 0) -1 else 1), 19, 1.0)
    }
}

private fun hamsterS(b: Buf, t: Double) {
    val a = t / 260
    b.ink(Ink.SILVER) { b.ring(12.0, 20.5, 3.4, 1.0, 0.95); for (k in 0 until 5) { val q = a + k * 2 * PI / 5; b.dot(12 + 4.2 * cos(q), 20.5 + 4.2 * sin(q), 0.7) } }
    b.ink(Ink.ORANGE) { for (x in 11..13) b.put(x, 21, 1.0); b.put(13, 20, 1.0); b.put(if (tk(t, 110.0) % 2 == 0) 11 else 12, 22, 0.8) }
    b.clearWord()
}

// --- forever: a tree whose every branch is the tree again -----------------------------------------------------------------------------------

private fun fractal(b: Buf, t: Double) {
    val g = t / 190
    fun branch(x: Double, y: Double, a: Double, len: Double, k: Int) {
        val q = clamp(g - k, 0.0, 1.0)
        if (q <= 0) return
        val x1 = x + len * q * cos(a)
        val y1 = y + len * q * sin(a)
        b.ink(when (k) { 0 -> Ink.BROWN; 1 -> Ink.AMBER; 2 -> Ink.LIME; else -> Ink.GREEN }) {
            if (k == 0) { for (d in doubleArrayOf(-1.0, 0.0, 1.0)) b.soft(x + d, y, x1 + d * 0.7, y1, 0.9) } else b.soft(x, y, x1, y1, if (k == 1) 1.0 else 0.95)
        }
        if (q < 1 || k == 4) { if (k == 4 && q >= 1) b.ink(Ink.LIME) { b.put(rnd(x1), rnd(y1), 0.6 + 0.4 * sin(t / 110 + x1 * 3)) }; return }
        val sway = 0.05 * sin(t / 260 + k)
        for (d in doubleArrayOf(-0.62, 0.62)) branch(x1, y1, a + d + sway, len * 0.72, k + 1)
    }
    branch(12.0, 23.5, -PI / 2, 7.2, 0)
}

private fun fractalS(b: Buf, t: Double) {
    // twigs fork and fork again over the word
    val g = (t % 1600) / 220 + 1
    fun twig(x: Double, y: Double, a: Double, len: Double, k: Int) {
        val q = clamp(g - k, 0.0, 1.0)
        if (q <= 0) return
        val x1 = x + len * q * cos(a)
        val y1 = y + len * q * sin(a)
        b.ink(if (k == 0) Ink.AMBER else Ink.LIME) { b.soft(x, y, x1, y1, 0.9) }
        if (k < 2 && q >= 1) for (d in doubleArrayOf(-0.7, 0.7)) twig(x1, y1, a + d, len * 0.75, k + 1)
    }
    for (x in doubleArrayOf(7.0, 17.0)) twig(x, 7.0, -PI / 2, 3.0, 0)
    b.clearWord()
}

// --- forever: a merry-go-round -------------------------------------------------------------------------------------------------------------------

private val HORSE = listOf("....##.", "....###", "#####..", "#####..", "#...#..", "#...#..")
private val HORSE2 = listOf("....##.", "....###", "#####..", "#####..", ".#.#...", "#...#..")

private fun carousel(b: Buf, t: Double) {
    val s = ease(t / 200)
    // the striped roof with its flag
    b.ink(Ink.RED) {
        Grid.each { x, y ->
            val h = y - 2.0
            val w = 1.6 + h * 1.7
            if (h < 0 || h > 5 || abs(x - 12.0) > w * s) return@each
            val stripe = floor((x - 12.0) / w * 2.6 + t / 420).toInt()
            val on = Math.floorMod(stripe, 2) == 0
            b.ink(if (on) Ink.RED else Ink.CREAM) { b.put(x, y, if (on) 0.5 else 1.0) }
        }
    }
    b.ink(Ink.YELLOW) {
        for (x in 2..22) if ((x + tk(t, 150.0)) % 3 == 0) b.put(x, 8, 1.0) // the lamps run round the edge
        b.put(12, 0, 1.0); b.put(12, 1, 0.8); b.put(if (tk(t, 160.0) % 2 == 0) 13 else 11, 0, 0.8)
    }
    b.ink(Ink.AMBER) { for (x in 5..19) b.put(x, 21, 0.9); for (x in 7..17) b.put(x, 22, 0.5) }
    // horses go by, up and down on their poles
    for (k in -1..2) {
        val x = -8 + k * 11 + (t / 75) % 11
        val y = 12.5 + 1.6 * sin(t / 190 + k * 2)
        val xi = rnd(x)
        val yi = rnd(y)
        b.ink(Ink.AMBER) { for (yy in 9..20) if (yy !in yi..yi + 5) b.put(xi + 2, yy, 0.45) }
        b.ink(if (k % 2 == 0) Ink.WHITE else Ink.PINK) { b.sprite(if (tk(t, 180.0) % 2 == 0) HORSE else HORSE2, xi, yi, 0.9) }
    }
}

private fun carouselS(b: Buf, t: Double) {
    b.ink(Ink.RED) { for (y in 1..4) for (x in 12 - y * 2..12 + y * 2) if (Math.floorMod(x + tk(t, 200.0), 4) < 2) b.put(x, y, 0.9) }
    val x = rnd((t / 100) % 30) - 5
    for (k in 0..1) b.ink(if (k == 0) Ink.WHITE else Ink.PINK) { b.sprite(listOf("...##", "####.", "#..#."), (x + k * 14 + 5) % 30 - 5, 19 + (if (tk(t + k * 200, 200.0) % 2 == 0) 0 else 1), 0.9) }
}

// --- forever: dominoes fall in a ring, and get up in time to fall again (from above) ---------------------------------------------------------------

private fun domino(b: Buf, t: Double) {
    val n = 14
    val head = t / 85 + 3
    for (k in 0 until n) {
        val a = k * 2 * PI / n - PI / 2
        // how long ago it was knocked: 0 just now, n a whole round ago
        val ago = (((head - k) % n) + n) % n
        val lie = if (ago < 1) ago else if (ago < n - 4) 1.0 else if (ago < n - 3) n - 3 - ago else 0.0
        val half = 0.55 + 1.15 * lie
        val mid = a + lie * 0.14
        val c = cos(mid)
        val s = sin(mid)
        val tile = mask { x, y ->
            val dx = x - 12.0
            val dy = y - 12.0
            val along = dx * c + dy * s
            val across = -dx * s + dy * c
            along in 5.3..10.9 && abs(across) <= half
        }
        b.ink(if (ago < 1.6) Ink.YELLOW else if (lie > 0.5) Ink.CYAN else Ink.WHITE) {
            for (i in tile.m.indices) if (tile.m[i]) b.put(i % Grid.N, i / Grid.N, if (ago < 1.6) 1.0 else if (lie > 0.5) 0.42 else 0.9)
        }
    }
}

private fun dominoS(b: Buf, t: Double) {
    val head = (t / 120) % 12
    for (k in 0..7) {
        val x = 4 + k * 2.3
        val f = clamp(head - k, 0.0, 1.0)
        b.ink(if (f > 0 && f < 1) Ink.YELLOW else Ink.WHITE) { b.soft(x, 23.0, x + 3.6 * sin(f * 1.1), 23 - 4.5 * cos(f * 1.1), if (f >= 1) 0.5 else 0.95) }
    }
}

// --- dance: an octopus dances with all its arms ------------------------------------------------------------------------------------------------

private fun octopus(b: Buf, t: Double) {
    val beat = sin(t / 160)
    val dx = 1.2 * beat
    val dy = rnd(-abs(beat)) + rnd(14 * (1 - ease(t / 240)))
    val arms = Mask()
    for (k in 0 until 6) {
        val side = if (k < 3) -1 else 1
        val j = k % 3
        val x0 = 12 + dx + side * (1.2 + j * 2.0)
        var px = x0
        var py = 12.5 + dy
        // the outer arms are thrown up, the inner ones wriggle below
        for (i in 1..9) {
            val q = i / 9.0
            val w = sin(q * 5 - t / 150 + j * 1.5 + (if (side > 0) PI else 0.0))
            val x = x0 + side * q * (1.0 + j * 2.6) + w * 1.3 * q
            val y = 12.5 + dy + (if (j == 2) 6 * sin(q * PI * 0.75) - 5.5 * q * q * (1 + 0.5 * side * beat) else q * (10.0 - j * 1.5))
            arms.seg(px, py, x, y, if (i < 5) 1.5 else 1.1)
            px = x
            py = y
        }
    }
    b.ink(Ink.MAGENTA) { for (i in arms.m.indices) if (arms.m[i]) b.put(i % Grid.N, i / Grid.N, 0.6) }
    val head = Mask().ellipse(12 + dx, 7.5 + dy, 6.2, 6.0)
    val holes = Mask()
    if (t >= 140) {
        for (sd in intArrayOf(-1, 1)) holes.rect(rnd(12 + dx) + sd * 3 - (if (sd > 0) 1 else 0), 6 + dy, rnd(12 + dx) + sd * 3 + (if (sd > 0) 0 else 1), 8 + dy)
        for (x in -1..1) holes[rnd(12 + dx) + x, 11 + dy] = true
        holes.cells(rnd(12 + dx) - 2, 10 + dy, rnd(12 + dx) + 2, 10 + dy)
    }
    b.front(head, Ink.MAGENTA, 0.8, holes)
}

private fun octopusS(b: Buf, t: Double) {
    val w = tk(t, 220.0) % 2
    b.ink(Ink.MAGENTA) {
        b.sprite(listOf("..###..", ".#####.", ".#.#.#.", ".#####."), 9, 17, 0.9)
        for ((k, x) in intArrayOf(8, 10, 12, 14, 16).withIndex()) { b.put(x, 21, 0.8); b.put(x + (if ((k + w) % 2 == 0) -1 else 1), 22, 0.8); b.put(x, 23, 0.6) }
        b.put(7 - w, 19 + w, 0.8); b.put(17 + (1 - w), 20 - w, 0.8)
    }
}

// --- dance: the mat of a dance game, the arrows light to the beat ---------------------------------------------------------------------------------

private val PAD_ORDER = intArrayOf(0, 2, 1, 3, 0, 1, 3, 2)

/** An arrow from the middle out: 0 up, 1 right, 2 down, 3 left. */
private fun arrow(dir: Int, r: Double) = mask { x, y ->
    val dx = x - 12.0
    val dy = y - 12.0
    val out = when (dir) { 0 -> -dy; 1 -> dx; 2 -> dy; else -> -dx }
    val side = abs(if (dir % 2 == 0) dx else dy)
    out in 3.0..7.0 && side <= 1.1 || out in 7.0..r && side <= r + 0.4 - out
}

private fun pad(b: Buf, t: Double) {
    val came = t / 60
    val k = tk(max(0.0, t - 240), 180.0)
    val u = (t - 240) - k * 180
    val now = if (t < 240) -1 else PAD_ORDER[k % PAD_ORDER.size]
    val inks = intArrayOf(Ink.CYAN, Ink.PINK, Ink.YELLOW, Ink.LIME)
    for (d in 0..3) {
        if (came < d * 0.6) continue
        val on = d == now
        val body = arrow(d, if (on && u < 90) 12.0 else 11.0)
        // waiting: an outline; hit: full and bright
        b.ink(inks[d]) {
            Grid.each { x, y ->
                if (!body[x, y]) return@each
                val edge = !body[x - 1, y] || !body[x + 1, y] || !body[x, y - 1] || !body[x, y + 1]
                b.put(x, y, if (on) 1.0 else if (edge) 0.45 else 0.12)
            }
        }
    }
    if (now >= 0 && u < 130) b.ink(Ink.WHITE) { b.disc(12.0, 12.0, 1.4, 1.0) } else b.ink(Ink.WHITE) { b.put(12, 12, 0.6) }
}

private val ARROWS_S = listOf(
    listOf("..#..", ".###.", "#.#.#", "..#..", "..#.."), listOf("..#..", "...#.", "#####", "...#.", "..#.."),
    listOf("..#..", "..#..", "#.#.#", ".###.", "..#.."), listOf("..#..", ".#...", "#####", ".#...", "..#.."),
)

private fun padS(b: Buf, t: Double) {
    val k = tk(t, 260.0)
    b.ink(Ink.PINK) { b.sprite(ARROWS_S[PAD_ORDER[k % 8]], 10, 1, 1.0) }
    b.ink(Ink.CYAN) { b.sprite(ARROWS_S[PAD_ORDER[(k + 3) % 8]], 6, 18, if (k % 2 == 0) 1.0 else 0.4); b.sprite(ARROWS_S[PAD_ORDER[(k + 5) % 8]], 14, 18, if (k % 2 == 1) 1.0 else 0.4) }
}

// --- dance: a breakdancer spins on the head ------------------------------------------------------------------------------------------------------------

private fun breaker(b: Buf, t: Double) {
    val y0 = 8 * (1 - ease(t / 180))
    val k = sin(t / 110)
    b.ink(Ink.SILVER) { for (x in 4..20) b.put(x, 24, 0.5) }
    // the legs kick in the air, one up as the other comes down; white shoes
    for (s in intArrayOf(-1, 1)) {
        val lift = s * k
        val kx = 12 + s * 5.0
        val ky = 8.0 - 2.4 * lift
        val fx = 12 + s * (8.6 - 1.6 * abs(lift))
        val fy = 5.4 - 4.0 * lift
        b.ink(Ink.BLUE) { b.shade(Mask().seg(12 + s * 0.9, 11.0 + y0, kx, ky + y0, 2.2).seg(kx, ky + y0, fx, fy + y0, 2.0), 0.7) }
        b.ink(Ink.WHITE) { b.disc(fx + s * 0.6, fy - 0.4 + y0, 1.3, 1.0) }
    }
    b.ink(Ink.ORANGE) { b.shade(Mask().seg(12.0, 11.5 + y0, 12.0, 16.5, 3.6), 0.9) }
    b.ink(Ink.SKIN) { for (s in intArrayOf(-1, 1)) { b.soft(12 + s * 2.0, 16.5, 12 + s * 6.0, 18.5, 0.85); b.soft(12 + s * 6.0, 18.5, 12 + s * 5.0, 23.0, 0.85) } }
    b.front(Mask().circle(12.0, 20.6, 2.2), Ink.SKIN, 1.0)
}

private fun breakerS(b: Buf, t: Double) {
    val k = if (tk(t, 200.0) % 2 == 0) 1 else -1
    b.ink(Ink.BLUE) { for (s in intArrayOf(-1, 1)) { for (d in 1..4) b.put(12 + s * d, 18 - (if (s * k > 0) d / 2 else d / 4), 0.9) } }
    b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) b.put(12 + s * 5, if (s * k > 0) 17 else 18, 1.0) }
    b.ink(Ink.ORANGE) { for (y in 19..20) b.put(12, y, 1.0) }
    b.ink(Ink.SKIN) { for (x in 11..13) b.put(x, 22, 1.0); b.put(12, 23, 1.0); for (s in intArrayOf(-1, 1)) { b.put(12 + s * 2, 20, 0.6); b.put(12 + s * 3, 21, 0.6); b.put(12 + s * 3, 22, 0.6) } }
}

// --- dance: a skeleton dances ---------------------------------------------------------------------------------------------------------------------------

private val BONES_HEAD = listOf(".#####.", "#######", "#..#..#", "#..#..#", "###.###", ".#####.", ".#.#.#.")

private fun skeleton(b: Buf, t: Double) {
    val k = if (tk(t, 250.0) % 2 == 0) 1 else -1
    val dy = rnd(20 * (1 - ease(t / 220))) + (if (tk(t, 125.0) % 2 == 0) 0 else 1)
    fun bone(x0: Double, y0: Double, x1: Double, y1: Double) = b.soft(x0, y0 + dy, x1, y1 + dy, 0.95)
    b.ink(Ink.WHITE) {
        b.sprite(BONES_HEAD, 9 + k, 0 + dy, 1.0)
        for (y in 8..15) if (y % 2 == 0) b.put(12, y + dy, 1.0) else b.put(12, y + dy, 0.6)
        for (x in 9..15) if (x != 12) { b.put(x, 9 + dy, 0.9); if (x in 10..14) { b.put(x, 11 + dy, 0.9); if (x in 11..13) b.put(x, 13 + dy, 0.9) } }
        for (x in 10..14) b.put(x, 15 + dy, 0.95)
        // one arm up, one on the hip, and the other way round
        bone(12 + k * 3.0, 9.0, 12 + k * 7.0, 11.0); bone(12 + k * 7.0, 11.0, 12 + k * 9.0, 5.0)
        bone(12 - k * 3.0, 9.0, 12 - k * 8.0, 10.0); bone(12 - k * 8.0, 10.0, 12 - k * 7.0, 15.5)
        // a knee goes up
        bone(12 + k * 2.0, 16.0, 12 + k * 6.5, 16.5); bone(12 + k * 6.5, 16.5, 12 + k * 5.0, 21.0)
        bone(12 - k * 2.0, 16.0, 12 - k * 3.0, 19.5); bone(12 - k * 3.0, 19.5, 12 - k * 3.0, 23.0)
    }
}

private fun skeletonS(b: Buf, t: Double) {
    val k = if (tk(t, 260.0) % 2 == 0) 1 else -1
    b.ink(Ink.WHITE) {
        b.sprite(listOf(".###.", "#.#.#", ".###.", ".#.#."), 10 + k, 1, 1.0)
        for (s in intArrayOf(-1, 1)) for (y in 18..22) b.put(12 + s * 4 + (if (y < 20) s * k else 0), y, if (y == 20) 0.5 else 0.9)
        for (s in intArrayOf(-1, 1)) { b.put(12 + s * 5, 23, 0.9); b.put(12 + s * 4, 23, 0.9) }
    }
}

// --- dance: laser beams open and close like fans ------------------------------------------------------------------------------------------------------------

private fun lasers(b: Buf, t: Double) {
    // two beams from each upper corner of the hall sweep over the crowd and cross
    for (s in intArrayOf(-1, 1)) for (k in 0..1) {
        val a = 0.5 + k * 0.5 + 0.22 * sin(t / 250)
        val x0 = 12 - s * 14.0
        b.ink(Ink.any(k * 2 + (if (s > 0) 0 else 3))) { b.soft(x0, -3.0, x0 + s * 34 * sin(a), -3 + 34 * cos(a), 1.0) }
    }
    // the crowd: dark heads before the light, hands thrown up on the beat
    val up = if (tk(t, 250.0) % 2 == 0) 0 else 1
    val people = mask { x, y -> (0..3).any { k -> val hx = 2.5 + k * 6.4; val hy = 20.5 - (if (k % 2 == up) 1 else 0); hypot(x - hx, y - hy) <= 2.0 || y > hy + 2.4 && abs(x - hx) <= 2.6 || k % 2 == up && abs(x - hx - 2.9) < 0.6 && y in 14..22 } }
    b.off(wide(people))
    b.ink(Ink.INDIGO) { for (i in people.m.indices) if (people.m[i]) b.set(i % Grid.N, i / Grid.N, 0.4) }
}

private fun lasersS(b: Buf, t: Double) {
    for (k in 0..4) {
        val a = (k - 2) * (0.15 + 0.35 * abs(sin(t / 420)))
        b.ink(Ink.any(k * 2)) {
            b.soft(12.0, 0.0, 12 + 9 * sin(a) * 1.6, 8.0, 0.9)
            b.soft(12.0, 24.0, 12 + 9 * sin(-a) * 1.6, 16.5, 0.9)
        }
    }
    b.clearWord()
}

// --- dance: a twirling skirt from above -----------------------------------------------------------------------------------------------------------------------

private fun skirt(b: Buf, t: Double) {
    val w = t / 260
    val r0 = 6.0 + 4.8 * ease(t / 350)
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val r = hypot(dx, dy)
        // broad pleats, lit and dark by turns, trail behind the turn; each ends in a scallop
        val a = atan2(dy, dx) - w + r * 0.11
        val edge = r0 + 1.2 * abs(cos(a * 3))
        if (r > edge || r < 4.8) return@each
        b.ink(Ink.RED) { b.put(x, y, if (cos(a * 6) > 0) 0.6 else 0.16) }
    }
    // the dancer from above: the hair, the arms thrown wide
    val c = cos(w)
    val s = sin(w)
    val arms = Mask()
    for (d in intArrayOf(-1, 1)) arms.seg(12 + d * 1.5 * c, 12 + d * 1.5 * s, 12 + d * 5.5 * c, 12 + d * 5.5 * s, 2.0).seg(12 + d * 5.5 * c, 12 + d * 5.5 * s, 12 + d * (8.2 * c + 2.6 * s), 12 + d * (8.2 * s - 2.6 * c), 1.8)
    b.off(wide(arms))
    b.ink(Ink.SKIN) { for (k in arms.m.indices) if (arms.m[k]) b.set(k % Grid.N, k / Grid.N, 1.0) }
    b.front(Mask().circle(12.0, 12.0, 2.5), Ink.AMBER, 0.95)
}

private fun skirtS(b: Buf, t: Double) {
    // the hem flies round the word
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - 12.0)
        val a = atan2(y - 12.0, x - 12.0) - t / 420
        val e = 10.6 + 0.9 * cos(a * 7)
        if (abs(r - e) < 0.6) b.ink(Ink.WHITE) { b.put(x, y, 0.95) } else if (r < e && r > 8.0 && cos(a * 7) > 0.3) b.ink(Ink.RED) { b.put(x, y, 0.6) }
    }
    b.clearWord()
}

// --- dance: a pair of maracas shaken by turns ----------------------------------------------------------------------------------------------------------------------

private fun maracas(b: Buf, t: Double) {
    val k = tk(t, 170.0) % 2
    val came = ease(t / 220)
    for (s in intArrayOf(-1, 1)) {
        val hit = (k == 0) == (s < 0)
        val hx = 12 + s * (6.2 + (if (hit) 0.6 else 0.0)) * came
        val hy = 8.0 + (if (hit) -1.6 else 0.8) + 14 * (1 - came)
        val fx = 12 - s * 1.0
        val fy = 23.0 + 14 * (1 - came)
        val l = hypot(fx - hx, fy - hy)
        val ux = (fx - hx) / l
        val uy = (fy - hy) / l
        b.front(Mask().seg(hx + ux * 6, hy + uy * 6, fx, fy, 2.1), Ink.BROWN, 0.6)
        val head = mask { x, y -> val a = (x - hx) * ux + (y - hy) * uy; val c = -(x - hx) * uy + (y - hy) * ux; (a / 6.0).pow(2) + (c / 4.8).pow(2) <= 1 }
        // one dark band round the fat part
        val band = mask { x, y -> head[x, y] && abs((x - hx) * ux + (y - hy) * uy - 0.6) < 0.55 }
        b.front(head, if (s < 0) Ink.RED else Ink.LIME, 0.75, band)
        // the seeds rattle
        if (hit && t > 220) b.ink(Ink.YELLOW) { for (k2 in 0..1) b.put(rnd(hx) + s * (if (k2 == 0) 5 else 4), rnd(hy) - 5 + k2 * 2 - (if (k2 == 0) 0 else 5), 0.9) }
    }
}

private fun maracasS(b: Buf, t: Double) {
    val k = tk(t, 200.0) % 2
    for (s in 0..1) {
        val x = if (s == 0) 7 else 15
        val y = if (k == s) 17 else 18
        b.ink(if (s == 0) Ink.RED else Ink.GREEN) { b.sprite(listOf(".#.", "###", "###"), x, y, 0.95) }
        b.ink(Ink.BROWN) { for (d in 3..5) b.put(x + 1, y + d, 0.6) }
        if (k == s) b.ink(Ink.YELLOW) { b.put(x - 2, y, 0.9); b.put(x + 4, y, 0.9) }
    }
}

// --- the world: the Earth rises over the Moon ----------------------------------------------------------------------------------------------------------------------

private val CRATERS = listOf(Triple(6.0, 20.5, 1.7), Triple(14.5, 19.6, 1.3), Triple(18.5, 21.2, 1.0), Triple(11.0, 22.8, 1.2))

private fun earthrise(b: Buf, t: Double) {
    val cy = 22 - 13.5 * ease(t / 900)
    b.ink(Ink.WHITE) { for ((i, p) in listOf(4 to 8, 20 to 5, 21 to 13, 7 to 2, 3 to 13).withIndex()) b.put(p.first, p.second, 0.45 + 0.35 * sin(t / 170 + i * 2)) }
    b.ball(12.5, cy, 6.4, -2.0 + t / 1500, sea = 0.3, ground = 1.0)
    // its night side
    Grid.each { x, y -> if (hypot(x - 12.5, y - cy) <= 6.4 && hypot(x - 9.5, y - cy + 2.6) > 8.6) b.set(x, y, 0.12) }
    val moon = mask { x, y -> hypot(x - 12.0, y - 37.5) <= 20.5 }
    b.off(wide(moon))
    val pits = Mask()
    for ((x, y, r) in CRATERS) pits.ellipse(x, y, r * 1.5, r * 0.8)
    b.ink(Ink.SILVER) { b.shade(moon, 0.62, pits, over = true); for (i in pits.m.indices) if (pits.m[i]) b.set(i % Grid.N, i / Grid.N, 0.14) }
}

private fun earthriseS(b: Buf, t: Double) {
    val y = 23 - 3.8 * ease((t % 1800) / 900)
    b.ink(Ink.BLUE) { b.disc(12.0, y, 2.2, 0.9) }
    b.ink(Ink.GREEN) { b.dot(11.5 + (t / 900) % 1.5, y, 1.0) }
    for (x in 3..21) for (yy in 21..23) if (yy >= 22 || x in 8..16) b.set(x, yy, 0.0)
    b.ink(Ink.SILVER) { for (x in 5..19) b.set(x, 23, 0.9); for (x in 8..16) b.set(x, 22, 0.8) }
}

// --- the world: the sign of peace --------------------------------------------------------------------------------------------------------------------------------------

private fun peace(b: Buf, t: Double) {
    val beat = t > 900 && (t - 900) % 420 < 130
    val r = if (beat) 10.4 else 9.6
    val sweep = 2 * PI * up(t, 0.0, 420.0)
    val legs = up(t, 420.0, 330.0)
    val sign = mask { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val d = hypot(dx, dy)
        if (abs(d - r) <= 1.15) return@mask turn(atan2(dy, dx) + PI / 2) <= sweep
        if (d > r) return@mask false
        // the stem down from the top, then the two arms
        abs(dx) <= 1.0 && dy + r <= 2 * r * legs || legs > 0.5 && dy >= 0 && abs(abs(dx) - dy) <= 1.35 && d <= r * (legs - 0.5) * 2
    }
    b.ink(Ink.LIME) { b.shade(sign, if (beat) 1.0 else 0.75) }
}

private fun peaceS(b: Buf, t: Double) {
    b.ink(Ink.LIME) { b.sprite(listOf(".#####.", "#..#..#", "#..#..#", "#.###.#", "##.#.##", ".#####."), 9, 1, if (t % 600 < 150) 1.0 else 0.75) }
    b.ink(Ink.PINK) { for ((i, x) in intArrayOf(6, 12, 18).withIndex()) { val y = 22 - rnd(2 * abs(sin(t / 300 + i))); b.put(x, y, 1.0); b.put(x - 1, y - 1, 0.8); b.put(x + 1, y - 1, 0.8) } }
}

// --- the world: the whole map, the lights of the cities come on ---------------------------------------------------------------------------------------------------------

private val MAP = listOf(
    "......####....#...##.....",
    "..###.####..#####.######.",
    ".#######.#..############.",
    "..######...#############.",
    "...#####...##.#########..",
    "...####...#####.######...",
    "....###...######.#####...",
    ".....##...#######.#.#....",
    "......###..#####....##...",
    "......#####.####.....###.",
    ".......####.###........#.",
    ".......###...##.#....###.",
    ".......##....#......####.",
    ".......#.............##..",
    "......##.................",
)
private val CITIES = listOf(4 to 7, 13 to 7, 19 to 8, 6 to 9, 16 to 10, 22 to 8, 9 to 13, 14 to 13, 21 to 16, 11 to 10, 8 to 15, 18 to 11, 3 to 6, 15 to 6, 12 to 15, 20 to 7)

private fun worldMap(b: Buf, t: Double) {
    val wipe = t / 12
    b.ink(Ink.BLUE) { for (y in MAP.indices) for (x in MAP[y].indices) if (MAP[y][x] == '#' && x <= wipe) b.put(x, 4 + y, 0.4) }
    val n = if (t < 350) 0 else tk(t - 350, 60.0)
    b.ink(Ink.YELLOW) {
        for ((i, p) in CITIES.withIndex()) if (i < n) {
            val fresh = n - i < 3
            if (fresh) b.plus(p.first, p.second, 1.0) else { b.put(p.first, p.second, 1.0); b.put(p.first + 1, p.second, 0.75) }
        }
    }
    // a word goes round the world: hops of light from city to city
    if (t > 900) b.ink(Ink.WHITE) {
        for ((j, pr) in listOf((4 to 7) to (13 to 7), (13 to 7) to (21 to 16), (9 to 13) to (19 to 8)).withIndex()) {
            val q = ((t - 900 + j * 170) % 520) / 520
            val (a, c) = pr
            b.dot(a.first + (c.first - a.first) * q, a.second + (c.second - a.second) * q - 4.5 * sin(PI * q), 1.0)
        }
    }
}

private fun mapS(b: Buf, t: Double) {
    val rows = listOf("..##.......###.##..", ".####.#..#########.", "..###....########..", "...#.....####.##...")
    b.ink(Ink.BLUE) { b.sprite(rows, 3, 2, 0.5) }
    val k = tk(t, 170.0)
    b.ink(Ink.YELLOW) { for ((i, p) in listOf(6 to 3, 13 to 4, 18 to 3, 5 to 4, 15 to 3, 17 to 4).withIndex()) if ((k + i) % 6 < 3) b.put(p.first, p.second, 1.0) }
    b.ink(Ink.YELLOW) { for (x in 5..19 step 2) b.put(x, 21, if ((x + k) % 3 == 0) 1.0 else 0.3) }
}

// --- the world: a strong man has it on his shoulders ------------------------------------------------------------------------------------------------------------------------

private fun atlas(b: Buf, t: Double) {
    val dy = if (t < 260) 0.0 else if (t < 400) 1.0 else if (tk(t, 260.0) % 2 == 0) 0.0 else 1.0
    val fall = -14 * (1 - ease(t / 260))
    b.ball(12.0, 5.0 + dy + fall, 5.6, -2.0 + t / 900, sea = 0.28, ground = 0.95)
    b.ink(Ink.SILVER) { for (x in 6..18) b.put(x, 24, 0.5) }
    val body = Mask()
    for (s in intArrayOf(-1, 1)) {
        // the arms up round the ball, the legs apart, the knees give a little
        body.seg(12 + s * 3.4, 16.0 + dy, 12 + s * 7.4, 13.0 + dy, 2.0).seg(12 + s * 7.4, 13.0 + dy, 12 + s * 7.6, 8.5 + dy, 2.0)
        body.seg(12 + s * 1.4, 20.0 + dy, 12 + s * (2.8 + dy), 24.0, 2.2)
    }
    body.poly(7.4, 15.0 + dy, 16.6, 15.0 + dy, 14.6, 21.0 + dy, 9.4, 21.0 + dy)
    b.ink(Ink.SKIN) { for (i in body.m.indices) if (body.m[i]) b.set(i % Grid.N, i / Grid.N, 0.75) }
    for (x in 10..14) b.set(x, 19 + rnd(dy), 0.15) // the belt
    b.front(Mask().circle(12.0, 13.0 + dy, 1.9), Ink.AMBER, 1.0)
}

private fun atlasS(b: Buf, t: Double) {
    val y = 17 + (if (tk(t, 260.0) % 2 == 0) 0 else 1)
    Grid.each { x, yy -> if (hypot(x - 12.0, yy - y - 1.0) <= 2.3) { val l = land(x - 12.0, yy - y - 1.0, 2.6, t / 600); b.ink(if (l) Ink.GREEN else Ink.BLUE) { b.put(x, yy, if (l) 1.0 else 0.5) } } }
    b.ink(Ink.SKIN) { for (s in intArrayOf(-1, 1)) { b.put(12 + s * 4, y + 1, 0.9); b.put(12 + s * 4, y + 2, 0.9); b.put(12 + s * 3, y + 3, 0.9); b.put(12 + s * 2, y + 5, 0.9); b.put(12 + s * 2, 23, 0.9) }; for (x in 11..13) b.put(x, y + 4, 0.9) }
    b.clearWord()
}

// --- the world: cut open to its glowing core ---------------------------------------------------------------------------------------------------------------------------------------

private fun core(b: Buf, t: Double) {
    val s = pop(t)
    val r = 11.0 * s
    val open = 1.2 * ease((t - 250) / 350)
    b.ball(12.0, 12.0, r, -1.75, sea = 0.16, ground = 0.75)
    if (open <= 0) return
    val beat = 0.5 + 0.5 * sin(t / 120)
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val d = hypot(dx, dy)
        if (d > r) return@each
        // the slice that was lifted out points up and to the right
        val a = abs(atan2(dy, dx) + PI / 4)
        if (a > open && d > 5.2) return@each
        val v = when {
            d <= 3.6 -> 1.0
            d <= 4.9 -> 0.0
            d <= 8.2 -> 0.55 + 0.15 * beat
            d <= 9.3 -> 0.0
            else -> 0.9
        }
        b.ink(if (d <= 4.2) Ink.YELLOW else if (d <= 8.2) Ink.RED else Ink.GREEN) { b.set(x, y, v) }
    }
    // dark cuts along the slice
    for (q in doubleArrayOf(-PI / 4 - open, -PI / 4 + open)) for (k in 5..11) { val x = rnd(12 + k * cos(q)); val y = rnd(12 + k * sin(q)); b.set(x, y, 0.0) }
    b.ink(Ink.YELLOW) { b.disc(12.0, 12.0, 3.0 + 0.5 * beat, 1.0) }
}

private fun coreS(b: Buf, t: Double) {
    val w = 0.5 + 0.5 * sin(t / 180)
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - 24.0)
        val v = if (d <= 1.8 + w) 1.0 else if (d in 3.4..4.6) 0.7 else if (d in 6.0..7.0) 0.5 else return@each
        b.ink(if (d < 3) Ink.YELLOW else if (d < 5) Ink.ORANGE else Ink.GREEN) { b.put(x, y, v) }
    }
    b.clearWord()
}

// --- the world: it smiles and nods in its headphones ---------------------------------------------------------------------------------------------------------------------------------------

private fun earthFace(b: Buf, t: Double) {
    val s = pop(t)
    val nod = if (t > 300 && tk(t, 230.0) % 2 == 0) 1 else 0
    val cy = 13.0 + nod
    b.ball(12.0, cy, 8.2 * s, -1.8, sea = 0.14, ground = 0.4)
    if (t < 140) return
    // the headphones: a band over the top, a big cup on each side
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (y < cy - 2 && abs(hypot(x - 12.0, y - cy) - 10.2) < 0.8) b.put(x, y, 0.95) } }
    for (d in intArrayOf(-1, 1)) b.front(Mask().rect(12 + d * 9 - (if (d < 0) 1 else 1), rnd(cy) - 3, 12 + d * 9 + 1, rnd(cy) + 3), Ink.PINK, 0.95)
    // eyes shut with pleasure, a wide smile
    val face = Mask()
    for (d in intArrayOf(-1, 1)) for ((k, y) in listOf(0, -1, -1, 0).withIndex()) face[12 + d * 4 - (if (d > 0) 2 else 1) + k, rnd(cy) - 1 + y] = true
    for ((k, y) in listOf(0, 1, 2, 2, 2, 2, 2, 1, 0).withIndex()) face[8 + k, rnd(cy) + 2 + y] = true
    b.off(wide(face))
    b.ink(Ink.YELLOW) { for (i in face.m.indices) if (face.m[i]) b.set(i % Grid.N, i / Grid.N, 1.0) }
}

private fun earthFaceS(b: Buf, t: Double) {
    val n = if (tk(t, 260.0) % 2 == 0) 0 else 1
    b.ink(Ink.WHITE) { for (x in 9..15) b.put(x, n, 0.9) }
    b.ink(Ink.PINK) { for (x in intArrayOf(7, 17)) for (y in 2..4) { b.put(x, y + n, 1.0) } }
    Grid.each { x, y -> if (hypot(x - 12.0, y - 4.0 - n) <= 3.2 && y >= 2) { val l = land(x - 12.0, y - 4.0 - n, 3.4, 0.6); b.ink(if (l) Ink.GREEN else Ink.BLUE) { b.put(x, y, if (l) 0.9 else 0.4) } } }
    b.clearWord()
    b.ink(Ink.PINK) { for ((i, x) in intArrayOf(7, 12, 17).withIndex()) { val h = 1 + rnd(2 * abs(sin(t / 160 + i * 1.4))); for (y in 0..h) b.put(x, 22 - y, 0.8) } }
}

// --- the world: a yo-yo, it runs down its string and up again -------------------------------------------------------------------------------

private fun yoyo(b: Buf, t: Double) {
    val u = t / 1000 * 2 * PI / 1.1
    val cy = 12.0 - 4.4 * cos(u)
    // the loop for the finger and the string
    b.ink(Ink.WHITE) { for (y in 0..rnd(cy - 7.6)) b.put(12, y, 0.95); b.put(11, 0, 0.8); b.put(13, 0, 0.8) }
    b.ball(12.0, cy, 7.2, -t / 190, sea = 0.25, ground = 0.95)
    b.ink(Ink.WHITE) { b.disc(12.0, cy, 0.8, 1.0) }
    // streaks behind it as it runs
    val v = sin(u)
    if (abs(v) > 0.35) b.ink(Ink.ICE) {
        val side = if (v > 0) -1 else 1
        for (x in intArrayOf(5, 19)) for (k in 0..2) b.put(x, rnd(cy + side * (6.5 + k)), (0.8 - 0.22 * k) * abs(v))
    }
}

private fun yoyoS(b: Buf, t: Double) {
    val y = 3.5 - 1.5 * cos(t / 190)
    b.ink(Ink.WHITE) { for (yy in 0..rnd(y) - 2) b.put(12, yy, 0.9) }
    Grid.each { x, yy -> if (hypot(x - 12.0, yy - y) <= 2.4) { val l = land(x - 12.0, yy - y, 2.7, -t / 220); b.ink(if (l) Ink.GREEN else Ink.BLUE) { b.put(x, yy, if (l) 1.0 else 0.45) } } }
    b.ink(Ink.BLUE) { for (d in 0..2) b.put(12 + (d - 1) * 4, 20 + rnd(1.4 * cos(t / 190 + d)), 0.9) }
    b.clearWord()
}
