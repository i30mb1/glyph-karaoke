package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * More looks of the star (15.12.2026, the owner: "the star comes up often too, it needs more"). Only one of them is a plain
 * five-pointed star, drawn by a pen: the first look is one already, and so was the first look of "want".
 */
internal val STAR_LOOKS: List<Look> = listOf(
    Look(Pic.STAR, 3, "мор* океан* дно дне вод* sea ocean water beach", ::starfishS, ::starfish),
    Look(Pic.STAR, 4, "закон* полици* шериф* дик* запад* sheriff* law west wild cop*", ::badgeS, ::badge),
    Look(Pic.STAR, 5, "рок сцен* кумир* слав* rock* superstar stage fame famous", ::starShadesS, ::starShades),
    Look(Pic.STAR, 6, "подар* пойма* достан* мою моя catch* give bring my", ::jarS, ::jar),
    Look(Pic.STAR, 7, "неб* ноч* кружи* верт* sky night round turn*", ::trailsS, ::trails),
    Look(Pic.STAR, 8, "бой бою удар* лети* враг* fight* hit throw* enemy", ::shurikenS, ::shuriken),
    Look(Pic.STAR, 9, "рису* нарис* пиш* draw* write paper", ::penStarS, ::penStar),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    val w = wide(m)
    for (i in w.m.indices) if (w.m[i]) a[i] = 0f
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** A star of [n] points round ([cx], [cy]), turned by [a0]; [sx] squeezes it sideways. */
private fun starMask(cx: Double, cy: Double, r: Double, inner: Double, n: Int = 5, a0: Double = 0.0, sx: Double = 1.0) = Mask().poly(*DoubleArray(n * 4) { k ->
    val a = (k / 2) * PI / n - PI / 2 + a0
    val rr = if (k / 2 % 2 == 0) r else r * inner
    if (k % 2 == 0) cx + sx * rr * cos(a) else cy + rr * sin(a)
})

// --- a starfish on the sea floor: its arms curl, bubbles go up ------------------------------------------------------------------

private fun starfish(b: Buf, t: Double) {
    val k = pop(t)
    val body = mask { x, y ->
        val dx = x - 12.0
        val dy = y - 12.5
        val r = hypot(dx, dy)
        // each arm bends its own way, more towards its tip
        val a = atan2(dy, dx) + 0.35 + 0.035 * r * sin(t / 260)
        r <= k * (7.3 + 3.4 * cos(5 * a) + 0.5 * cos(10 * a))
    }
    val spots = Mask()
    for (i in 0 until 5) for (r in intArrayOf(4, 7)) {
        val a = (i * 2 * PI / 5) - 0.35 - 0.035 * r * sin(t / 260)
        spots[rnd(12 + r * cos(a)), rnd(12.5 + r * sin(a))] = true
    }
    if (t >= 140) body.cut(spots)
    b.ink(Ink.ORANGE) { b.shade(body, 0.7, spots) }
    b.ink(Ink.CYAN) { for (i in 0..2) { val q = ((t + i * 400) % 1200) / 1200; b.dot(intArrayOf(3, 21, 18)[i] + 0.8 * sin(t / 150 + i), 22 - 20 * q, 0.9 * (1 - q * 0.5)) } }
}

private fun starfishS(b: Buf, t: Double) {
    val w = tk(t, 260.0) % 2
    b.ink(Ink.ORANGE) { b.sprite(if (w == 0) listOf("...#...", "...#...", "#######", "..###..", ".##.##.", ".#...#.") else listOf("...#...", "..##...", ".######", "#.###..", "..#.##.", ".##..#."), 9, 17, 0.9) }
    b.ink(Ink.CYAN) { for (i in 0..1) { val q = ((t + i * 500) % 1000) / 1000; b.dot(6.0 + i * 12, 23 - 6 * q, 0.9 * (1 - 0.6 * q)) } }
}

// --- a sheriff's badge spins like a coin and stops with a glint ------------------------------------------------------------------

private fun badge(b: Buf, t: Double) {
    val sx = if (t < 700) maxOf(0.12, abs(cos(t / 700 * 2 * PI))) else 1.0
    val body = starMask(12.0, 12.0, 9.8, 0.7, n = 6, sx = sx)
    for (i in 0 until 6) { val a = i * PI / 3 - PI / 2; body.circle(12 + sx * 9.8 * cos(a), 12 + 9.8 * sin(a), 1.5) }
    // a dark ring, and a bright boss in it
    val ring = mask { x, y -> hypot((x - 12.0) / sx, y - 12.0) in 3.4..4.6 }
    b.ink(Ink.AMBER) { b.shade(Mask().add(body).cut(ring), 0.68, ring) }
    if (t < 700) return
    val g = (t - 700) / 22 - 4
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (body[x, y] && !ring[x, y] && abs(x + y - 6 - g) < 1.6) b.set(x, y, 1.0) } }
    if (t > 1150) b.ink(Ink.WHITE) { b.plus(18, 5, abs(sin((t - 1150) / 170))) }
}

private fun badgeS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { b.sprite(listOf("...#...", "##.#.##", ".#####.", "..#.#..", ".#####.", "##.#.##", "...#..."), 9, 0, 0.85) }
    b.ink(Ink.WHITE) { val g = tk(t % 1100, 60.0); for (y in 0..6) { val x = 9 + g - y; if (x in 10..14 && y in 1..5) b.set(x, y, 1.0) } }
    b.ink(Ink.AMBER) { for (x in intArrayOf(6, 12, 18)) b.put(x, 21, if (tk(t, 250.0) % 3 == x / 6 - 1) 1.0 else 0.4) }
}

// --- a rock star: two star-shaped glasses and a grin, nothing else -----------------------------------------------------------------

private fun starShades(b: Buf, t: Double) {
    val nod = if (t > 350 && tk(t, 220.0) % 2 == 0) 1 else 0
    val y0 = 9.0 + nod - 12 * (1 - ease(t / 260))
    val l = starMask(6.0, y0, 6.6, 0.5)
    val r = starMask(18.0, y0, 6.6, 0.5)
    b.ink(Ink.PINK) { b.shade(l, 0.8); b.shade(r, 0.8) }
    b.ink(Ink.WHITE) {
        b.put(12, rnd(y0) - 1, 1.0)
        val g = (t % 900) / 32 - 2
        Grid.each { x, y -> if ((l[x, y] || r[x, y]) && abs((x % 12) + (y - y0) * 0.6 - g + 2) < 0.8) b.set(x, y, 1.0) }
    }
    // the grin, higher on one side
    if (t >= 200) b.ink(Ink.WHITE) { for (x in 6..18) { val q = (x - 12) / 6.0; val y = rnd(20.4 - 2.4 * q * q - 0.7 * q) + nod; b.put(x, y, 1.0); if (abs(x - 12) < 5) b.put(x, y + 1, 0.5) } }
}

private fun starShadesS(b: Buf, t: Double) {
    val d = if (tk(t, 250.0) % 2 == 0) 0 else 1
    b.ink(Ink.PINK) { for (x in intArrayOf(5, 14)) b.sprite(listOf("..#..", "#####", ".###.", "##.##"), x, 1 + d, 0.9) }
    b.ink(Ink.WHITE) { for (x in 10..13) b.put(x, 2 + d, 0.6); for (x in 8..16) b.put(x, if (x == 8 || x == 16) 19 else if (x == 9 || x == 15) 20 else 21, 0.9) }
}

// --- a star caught in a jar: it knocks about and lights the glass -----------------------------------------------------------------

private fun jar(b: Buf, t: Double) {
    val u = t / 1000
    val x = 12 + 2.6 * sin(u * 5.1)
    val y = 14.5 - 2.6 * abs(sin(u * 6.3))
    b.ink(Ink.AMBER) { for (xx in 6..18) { b.put(xx, 1, 0.9); b.put(xx, 2, 0.6) } } // the lid
    b.ink(Ink.ICE) {
        for (xx in 7..17) b.put(xx, 4, 0.7)
        val glass = mask { xx, yy -> yy in 5..22 && abs(xx - 12.0) <= (if (yy < 7) 5.0 + (yy - 4) else if (yy > 20) 7.6 - (yy - 20) else 7.6) }
        Grid.each { xx, yy ->
            if (!glass[xx, yy]) return@each
            val rim = !glass[xx - 1, yy] || !glass[xx + 1, yy] || !glass[xx, yy + 1]
            // the glass is brighter on the side the star is at
            if (rim) b.put(xx, yy, clamp(1.15 - hypot(xx - x, yy - y) / 16, 0.35, 1.0))
        }
    }
    val r = 4.4 * min(1.0, t / 200) + (if (tk(t, 160.0) % 2 == 0) 0.5 else 0.0)
    b.front(starMask(x, y, r, 0.48, a0 = 0.35 * sin(u * 5.1)), Ink.YELLOW, 0.95)
}

private fun jarS(b: Buf, t: Double) {
    b.ink(Ink.ICE) { for (y in 18..22) { b.put(8, y, 0.6); b.put(16, y, 0.6) }; for (x in 9..15) b.put(x, 23, 0.6) }
    b.ink(Ink.AMBER) { for (x in 9..15) b.put(x, 17, 0.9) }
    b.ink(Ink.YELLOW) { b.plus(12 + rnd(1.6 * sin(t / 210)), 20 + (if (tk(t, 170.0) % 2 == 0) 0 else 1), 1.0) }
}

// --- the sky turns: the stars draw arcs round the pole over a black mountain ------------------------------------------------------

private fun trails(b: Buf, t: Double) {
    val turn = 0.15 + 1.7 * ease(t / 1500)
    fun ridge(x: Int) = 18 + abs(x - 9) * 0.55 - (if (x > 14) (x - 14) * 0.9 else 0.0)
    Grid.each { x, y ->
        if (y >= ridge(x)) return@each
        val r = hypot(x - 12.0, y - 10.0)
        val k = rnd(r / 3.0)
        if (k == 0 || abs(r - k * 3.0) > 0.55) return@each
        // two trails on each ring; the head of each is the brightest
        for (i in 0..1) {
            val from = hash(k * 7 + i * 3) * 2.5 + i * PI
            val a = ((atan2(y - 10.0, x - 12.0) - from) % (2 * PI) + 2 * PI) % (2 * PI)
            if (a <= turn) b.ink(if ((k + i) % 3 == 0) Ink.YELLOW else Ink.SKY) { b.put(x, y, 0.12 + 0.88 * (a / turn) * (a / turn)) }
        }
    }
    b.ink(Ink.WHITE) { b.plus(12, 10, 1.0) }
    b.ink(Ink.INDIGO) { for (x in 0 until Grid.N) b.put(x, kotlin.math.ceil(ridge(x)).toInt(), 0.4) }
}

private fun trailsS(b: Buf, t: Double) {
    b.ink(Ink.SKY) {
        Grid.each { x, y ->
            if (y in 8..16) return@each
            val r = hypot(x - 12.0, y - 12.0)
            val k = if (abs(r - 11.5) < 0.6) 0 else if (abs(r - 8.5) < 0.6) 1 else return@each
            val a = ((atan2(y - 12.0, x - 12.0) - t / 700 * (if (k == 0) 1.0 else 1.3)) % (PI / 1.5) + PI / 1.5) % (PI / 1.5)
            if (a < 1.1) b.put(x, y, 0.2 + 0.8 * a / 1.1)
        }
    }
}

// --- a throwing star: it spins in, bites and shivers ---------------------------------------------------------------------------------

private fun shuriken(b: Buf, t: Double) {
    val hit = 650.0
    val x = 12 - 20 * (1 - min(1.0, t / 420))
    val a = if (t < hit) t / 95 else hit / 95 + (if (t < hit + 220) 0.12 * sin(t / 14) else 0.0)
    val body = mask { xx, yy ->
        val dx = xx - x
        val dy = yy - 12.0
        val r = hypot(dx, dy)
        // four blades, each bent like a wave: wide at the middle, thin at the tip
        val u = ((atan2(dy, dx) - a - r * 0.05) % (PI / 2) + PI / 2) % (PI / 2)
        r > 1.7 && r <= 2.8 + 8.4 * (1 - u / (PI / 2)).let { it * it }
    }
    b.ink(Ink.SILVER) { b.shade(body, 0.75) }
    if (t in hit..hit + 300) b.ink(Ink.YELLOW) {
        val q = (t - hit) / 300
        for (i in 0 until 8) { val w = i * PI / 4 + 0.4; b.dot(12 + (8 + 4 * q) * cos(w), 12 + (8 + 4 * q) * sin(w), 1 - q) }
    }
}

private fun shurikenS(b: Buf, t: Double) {
    val q = (t % 900) / 900
    val x = rnd(3 + 18 * q)
    b.ink(Ink.SILVER) {
        b.sprite(if (tk(t, 70.0) % 2 == 0) listOf("..#..", "..#..", "##.##", "..#..", "..#..") else listOf("#...#", ".#.#.", ".....", ".#.#.", "#...#"), x - 2, 1, 0.95)
        for (d in 4..6) b.put(x - d, 3, 0.7 - d * 0.1)
    }
}

// --- a pen draws a star in one line, then it twinkles ----------------------------------------------------------------------------------

private val PEN = List(6) { k -> val a = -PI / 2 + k * 4 * PI / 5; 12 + 10.6 * cos(a) to 12.8 + 10.6 * sin(a) }

private fun penStar(b: Buf, t: Double) {
    val q = clamp((t - 60) / 800, 0.0, 1.0) * 5
    val glow = if (q >= 5) 0.75 + 0.25 * sin((t - 860) / 90) else 0.8
    b.ink(Ink.YELLOW) {
        for (k in 0 until 5) {
            val p = clamp(q - k, 0.0, 1.0)
            if (p <= 0) break
            val (x0, y0) = PEN[k]
            val (x1, y1) = PEN[k + 1]
            b.soft(x0, y0, x0 + (x1 - x0) * p, y0 + (y1 - y0) * p, glow)
        }
    }
    if (q < 5) { // the bright tip of the pen
        val k = q.toInt()
        val (x0, y0) = PEN[k]
        val (x1, y1) = PEN[k + 1]
        b.ink(Ink.WHITE) { b.disc(x0 + (x1 - x0) * (q - k), y0 + (y1 - y0) * (q - k), 1.3, 1.0) }
    } else b.ink(Ink.WHITE) { for (k in 0 until 5) if ((tk(t, 120.0) + k) % 5 < 2) b.plus(rnd(PEN[k].first), rnd(PEN[k].second), 1.0) }
}

private val PEN_S = listOf(11 to 0, 10 to 1, 10 to 2, 9 to 3, 8 to 4, 8 to 5, 9 to 4, 10 to 4, 11 to 3, 12 to 2, 13 to 2, 12 to 2, 11 to 2, 10 to 2, 9 to 2, 10 to 3, 12 to 3, 13 to 4, 14 to 5, 13 to 3, 12 to 1)

private fun penStarS(b: Buf, t: Double) {
    val n = min(PEN_S.size, tk(t % 1500, 45.0) + 4)
    b.ink(Ink.YELLOW) { for (k in 0 until n) b.put(PEN_S[k].first + 1, PEN_S[k].second + 1, 0.8) }
    b.ink(Ink.WHITE) { if (n < PEN_S.size) b.put(PEN_S[n - 1].first + 1, PEN_S[n - 1].second + 1, 1.0); for (x in 6..6 + min(12, tk(t % 1500, 70.0))) b.put(x, 21, 0.5) }
}
