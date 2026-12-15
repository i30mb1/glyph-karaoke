package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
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

/*
 * Pause animations redrawn 14.12.2026 (the owner: "the animations are still poor"). Drawn soft, between cells ([dot], [soft],
 * [disc]), so things glide instead of hopping a cell at a time, with several shades instead of on/off, and each with a little
 * story that something happens to on every beat: the rocket bursts, the ball is struck, the ball of the cradle clicks.
 *
 * Pure functions of [beat] (the beat count with its fraction; the beats heard, else 120 BPM) like the rest; [f] the fade-in.
 * See them all at once: `SHEET=1 ./gradlew.bat :app:testDebugUnitTest --tests n7.glyphkaraoke.tools.InterSheet --rerun -q`.
 */

private fun mod(a: Int, m: Int) = ((a % m) + m) % m

private fun modD(a: Double, m: Double) = ((a % m) + m) % m

// --- fireworks over the town ----------------------------------------------------------------------------------------------

/**
 * Rockets go up from behind the roofs of a little town and burst exactly on the beat, by turns a round peony, a weeping willow
 * and a double ring; the sparks fly out, slow, droop and crackle out. The windows and roofs light up with each burst.
 */
internal fun fireworks(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    var light = 0.0
    // the bursts
    for (m in n - 2..n + 1) {
        val age = beat - m
        val x0 = 6 + hash(m * 7) * 13
        val top = 5 + hash(m * 7 + 1) * 5
        if (age < -0.6 || age >= 1.8) continue
        if (age < 0) { // the rocket climbs, slowing, sparkling behind
            val q = (age + 0.6) / 0.6
            fun at(q: Double) = (x0 + sin(q * 7 + m) * 0.35) to (21 - (21 - top) * (1 - (1 - q) * (1 - q)))
            b.pen = Ink.AMBER
            val (x, y) = at(q)
            b.ink(Ink.CREAM) { b.dot(x, y, f) }
            for (j in 1..5) {
                val (tx, ty) = at(q - j * 0.06)
                val tw = 0.4 + 0.6 * hash(floor(beat * 30) + j * 3.0 + m)
                if (q - j * 0.06 > 0) b.dot(tx, ty, (1 - j / 6.0) * 0.55 * tw * f)
            }
            continue
        }
        light = max(light, exp(-age * 3))
        val type = mod(m, 3)
        val life = 1 - age / 1.8
        b.pen = Ink.any(m * 3)
        // the flash of the burst
        if (age < 0.15) b.disc(x0, top, 0.5 + 1.3 * (1 - age / 0.15), (1 - age / 0.15) * f)
        val rings = if (type == 2) 2 else 1
        for (ring in 0 until rings) {
            b.pen = if (ring == 0) Ink.any(m * 3) else Ink.any(m * 3 + 2)
            val cnt = if (ring == 0) 14 else 8
            val reach = (if (type == 1) 6.5 else 7.5) * (if (ring == 0) 1.0 else 0.45)
            val drop = if (type == 1) 3.2 else 1.3
            for (j in 0 until cnt) {
                val a = j * 2 * PI / cnt + hash(m) * PI
                val sp = 0.85 + 0.3 * hash(m * 31 + j + ring * 101)
                fun at(q: Double): Pair<Double, Double> {
                    val r = reach * sp * (1 - exp(-q * 2.6))
                    return (x0 + r * cos(a)) to (top + r * sin(a) * 0.92 + q * q * drop)
                }
                var v = life.pow(1.2) * (if (ring == 1) 1.0 else 0.9)
                // the end crackles: sparks blink out one by one
                if (age > 1.1 && hash(floor(beat * 25) * 7 + j + m * 3.0) < (age - 1.1) / 0.7) v *= 0.15
                val (x, y) = at(age)
                val tail = if (type == 1) 0.45 else 0.18
                val (px, py) = at(max(0.0, age - tail))
                b.soft(px, py, x, y, 0.0, v * 0.45 * f)
                b.dot(x, y, min(1.0, v * 1.15) * f)
            }
        }
    }
    // the town: roofs of houses and a tower, a few lit windows; it catches the light of the bursts
    for (x in 0 until 25) {
        val blk = x / 3
        val roof = if (blk == 5) 16 else 19 + flr(hash(blk * 7 + 1) * 3)
        for (y in roof..24) {
            val win = y > roof && (x + y) % 2 == 0 && hash(x * 13 + y * 7) > 0.6
            b.pen = if (win) Ink.AMBER else Ink.INDIGO
            b.put(x, y, ((if (win) 0.32 else 0.09) + 0.18 * light) * f)
        }
    }
}

// --- the turning Earth ----------------------------------------------------------------------------------------------------

/**
 * A lit globe turns on smoothly, a twelfth of a turn a beat: continents and ice caps go round and over the edge, lit from the
 * upper left with a dark side. On the beat it swells a little and its air glows round it, and a moon goes round it, behind it and back in front.
 */
internal fun globe(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val rot = glide(beat) * PI / 6
    // it breathes with the beat: a little bigger on it, back by the next
    val r = 8.4 + 0.6 * k
    val ll = hypot(hypot(-0.55, -0.6), 0.6)
    val lx = -0.55 / ll
    val ly = -0.6 / ll
    val lz = 0.6 / ll
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val d = hypot(dx, dy)
        val cov = clamp(r + 0.5 - d, 0.0, 1.0)
        if (cov <= 0) return@each
        val dd = min(d, r - 0.01)
        val nz = sqrt(r * r - dd * dd) / r
        val nx = dx / r
        val ny = dy / r
        val lat = asin(clamp(-ny, -1.0, 1.0))
        val lon = atan2(nx, nz) + rot
        val s = sin(2 * lon + 1.3 * sin(3 * lat)) + 0.8 * sin(3 * lon - 2 * lat + 2) + 0.5 * cos(5 * lon + 4 * lat)
        val lam = clamp(nx * lx + ny * ly + nz * lz, 0.0, 1.0)
        val lit = 0.3 + 0.7 * lam // the night side is dim, not gone
        val v = when {
            abs(lat) > 1.3 -> 0.8 * lit
            s > 0.3 -> lit
            else -> 0.07 + 0.14 * lam
        }
        b.pen = if (abs(lat) > 1.3) Ink.WHITE else if (s > 0.3) Ink.GREEN else Ink.BLUE
        b.put(x, y, v * cov * f)
    }
    // the air: a thin glow that flares on the beat
    b.pen = Ink.SKY
    b.ring(12.0, 12.0, r + 1.4, 0.7, (0.1 + 0.45 * k) * f)
    b.pen = Ink.CREAM
    // the moon: round in eight beats on a tilted orbit, hidden while it is behind the globe
    val a = glide(beat) * PI / 4 + 1
    val mx = 12 + 11.2 * cos(a)
    val my = 12 + 4.0 * sin(a)
    if (!(sin(a) < 0 && hypot(mx - 12, my - 12) < r + 1.2)) {
        b.disc(mx, my, 0.9, (if (sin(a) < 0) 0.45 else 0.85) * f)
    }
}

// --- snake, played for real -----------------------------------------------------------------------------------------------

private const val SNAKE_GAME = 200 // steps in one game, then a new one
private val DIRS = arrayOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)

private fun inField(x: Int, y: Int) = hypot(x - 12.0, y - 12.0) <= 10.4

/**
 * A game of snake played for real, four steps a beat: the snake heads for the apple, eats it (a ring flashes) and grows; the
 * apple glows on every beat. When it has boxed itself in it blinks and a new game starts. Played out from the start of the
 * game every frame (a game is 200 steps), so the frame is still a pure function of the beat.
 */
internal fun snakeGame(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val steps = floor(beat * 4).toLong()
    val game = Math.floorDiv(steps, SNAKE_GAME.toLong())
    var seed = game.toInt()
    val body = ArrayDeque<Int>() // y * 25 + x, the head first
    var dir = 0
    var grow = 0
    var apple = 0
    var eaten = 0
    var ateAt = Long.MIN_VALUE
    var ateCell = 0
    var deadAt = Long.MIN_VALUE
    fun place() {
        for (i in 0 until 60) {
            val x = 3 + flr(hash(seed * 31 + eaten * 17 + i * 7) * 19)
            val y = 3 + flr(hash(seed * 43 + eaten * 13 + i * 11 + 5) * 19)
            val c = y * 25 + x
            if (hypot(x - 12.0, y - 12.0) <= 9.0 && c !in body) { apple = c; return }
        }
        apple = 12 * 25 + 12
    }
    fun start() {
        body.clear()
        val hx = 9 + flr(hash(seed * 3) * 7)
        val hy = 9 + flr(hash(seed * 5 + 1) * 7)
        dir = flr(hash(seed * 9 + 2) * 4)
        val (dx, dy) = DIRS[dir]
        for (j in 0 until 6) body.addLast((hy - dy * j) * 25 + (hx - dx * j))
        grow = 0
        eaten = 0
        place()
    }
    start()
    for (st in game * SNAKE_GAME + 1..steps) {
        if (deadAt != Long.MIN_VALUE) {
            if (st - deadAt >= 9) { seed = seed * 7 + st.toInt(); deadAt = Long.MIN_VALUE; start() }
            continue
        }
        val hx = body.first() % 25
        val hy = body.first() / 25
        val ax = apple % 25
        val ay = apple / 25
        var best = -1
        var bestScore = Double.MAX_VALUE
        for (dd in 0 until 4) {
            if (dd == (dir + 2) % 4) continue
            val nx = hx + DIRS[dd].first
            val ny = hy + DIRS[dd].second
            val c = ny * 25 + nx
            if (!inField(nx, ny)) continue
            if (c in body && !(grow == 0 && c == body.last())) continue
            var free = 0
            for ((ex, ey) in DIRS) { val e = (ny + ey) * 25 + nx + ex; if (inField(nx + ex, ny + ey) && e !in body) free++ }
            val score = abs(nx - ax) + abs(ny - ay) + (if (free == 0) 100.0 else 0.0) + (if (dd == dir) -0.5 else 0.0)
            if (score < bestScore) { bestScore = score; best = dd }
        }
        if (best < 0) { deadAt = st; continue }
        dir = best
        val c = (hy + DIRS[dir].second) * 25 + hx + DIRS[dir].first
        body.addFirst(c)
        if (c == apple) { eaten++; grow += 3; ateAt = st; ateCell = c; place() }
        if (grow > 0) grow-- else body.removeLast()
    }
    // the wall of the field
    b.pen = Ink.SILVER
    b.ring(12.0, 12.0, 11.4, 0.6, 0.1 * f)
    b.pen = Ink.RED
    // a ring runs out from the apple just eaten
    val age = (steps - ateAt + (beat * 4 - steps)) / 4.0
    if (ateAt != Long.MIN_VALUE && age < 1) b.ring((ateCell % 25).toDouble(), (ateCell / 25).toDouble(), 1 + age * 5, 0.8, (1 - age) * 0.6 * f)
    val dead = deadAt != Long.MIN_VALUE
    if (!dead || (steps - deadAt) % 2 == 0L) {
        body.forEachIndexed { i, c ->
            val v = if (i == 0) 1.0 else 0.8 - 0.5 * i / body.size
            b.pen = if (dead) Ink.RED else if (i == 0) Ink.LIME else Ink.GREEN
            b.put(c % 25, c / 25, (if (dead) 0.7 else v) * f)
        }
    }
    b.pen = Ink.RED
    if (!dead) b.plus(apple % 25, apple / 25, (0.55 + 0.45 * k) * f)
}

// --- a rally of tennis ----------------------------------------------------------------------------------------------------

/**
 * The old video tennis, rallied on the beat: the ball is struck exactly on every beat and crosses the court in one, now
 * straight, now off a wall; the paddle runs to meet it and kicks back as it strikes. About every eighth beat one misses (each side in turn), the ball
 * flies out, that side's half flashes and the next ball is served from the middle.
 */
internal fun pong(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val k = kick(beat)
    val left = 4.0
    val right = 20.0
    val lo = 6.0
    val hi = 18.0
    fun fold(u: Double): Double { var v = u; if (v < lo) v = 2 * lo - v; if (v > hi) v = 2 * hi - v; return v }
    fun yHit(m: Int) = lo + 0.5 + hash(m * 13 + 5) * (hi - lo - 1)
    // a miss on each side in turn: beats 7 (out on the left) and 14 (out on the right) of every sixteen
    fun miss(m: Int) = mod(m, 16) == 7 || mod(m, 16) == 14
    fun serve(m: Int) = miss(m - 1)
    fun wrong(m: Int) = yHit(m) + (if (yHit(m) > 12) -6.5 else 6.5)
    val from = mod(n, 2) // 0: struck from the left
    val y0 = if (serve(n)) 12.0 else yHit(n - 1)
    val y1 = yHit(n)
    val bank = hash(n * 3 + 1) > 0.5
    val y1u = if (!bank) y1 else if (y1 < 12) 2 * lo - y1 else 2 * hi - y1
    val x0 = if (serve(n)) 12.0 else if (from == 0) left else right
    val x1 = if (from == 0) right else left
    fun ball(p: Double): Pair<Double, Double> {
        // a missed ball goes on past the paddle and out
        val q = if (miss(n)) p * 1.4 else p
        return (x0 + (x1 - x0) * q) to fold(y0 + (y1u - y0) * q)
    }
    // the court: a dashed line down the middle; the half the point went to flashes on the serve
    b.pen = Ink.GREEN
    for (y in 1..23) if ((y / 2) % 2 == 0) b.put(12, y, 0.14 * f)
    if (serve(n)) {
        val lost = mod(n - 1, 2) == 0 // the ball of beat n-1 went out on the right
        Grid.each { x, y -> if ((x > 12) == lost && x != 12) b.ink(Ink.RED) { b.put(x, y, 0.22 * k * f) } }
    }
    for (x in 0 until 25) { b.put(x, lo.toInt() - 1, 0.1 * f); b.put(x, hi.toInt() + 1, 0.1 * f) }
    // the paddles: the striker drifts back to the middle, the other runs to where the ball will come
    val strikerFrom = if (serve(n)) (if (miss(n - 1)) wrong(n - 1) else 12.0) else yHit(n - 1)
    val strikerY = strikerFrom + (12 - strikerFrom) * ease(ph)
    val target = if (miss(n)) wrong(n) else y1
    val catcherY = 12 + (target - 12) * ease(ph / 0.75)
    for (side in 0..1) {
        val striker = side == from
        val y = if (striker) strikerY else catcherY
        val kickBack = if (striker && !serve(n)) 0.7 * k else 0.0
        val x = if (side == 0) 3.0 - kickBack else 21.0 + kickBack
        val v = if (striker && !serve(n)) 0.7 + 0.3 * k else 0.7
        b.pen = if (side == 0) Ink.CYAN else Ink.ORANGE
        for (j in -2..2) b.dot(x, y + j, v * f)
    }
    b.pen = Ink.YELLOW
    // the ball and its trail
    for (j in 4 downTo 1) {
        val p = ph - j * 0.035
        if (p < 0) continue
        val (tx, ty) = ball(p)
        b.dot(tx, ty, (0.5 - j * 0.1) * f)
    }
    val (bx, by) = ball(ph)
    b.disc(bx, by, 0.45 + 0.4 * k, f)
}

// --- Newton's cradle ------------------------------------------------------------------------------------------------------

/**
 * Newton's cradle clicking on the beat: an end ball swings out and falls back to strike the row exactly on the beat, a spark
 * flies where they meet, and the ball at the other end swings out in its turn. Each ball has a shine, its string and a
 * shadow on the floor.
 */
internal fun cradle(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val k = kick(beat)
    val side = if (mod(n, 2) == 0) 1 else -1
    val top = 4.0
    val len = 10.5
    val gap = 2.55
    val amp = 0.8
    b.pen = Ink.BROWN
    b.soft(4.5, top, 19.5, top, 0.5 * f)
    b.soft(4.5, top, 4.5, top + 1.5, 0.35 * f)
    b.soft(19.5, top, 19.5, top + 1.5, 0.35 * f)
    // the floor
    for (x in 4..20) b.put(x, 20, 0.1 * f)
    for (i in 0..4) {
        val px = 12 + (i - 2) * gap
        val swing = (i == 4 && side == 1) || (i == 0 && side == -1)
        val a = if (swing) side * amp * sin(PI * ph) else 0.0
        // the knock goes through the middle balls: a shiver on the beat
        val jig = if (i in 1..3) 0.18 * k * (if (mod(i + n, 2) == 0) 1 else -1) else 0.0
        val bx = px + len * sin(a) + jig
        val by = top + len * cos(a)
        b.pen = Ink.SILVER
        b.soft(px, top, bx, by, 0.25 * f)
        b.disc(bx, by, 1.15, 0.6 * f)
        b.ink(Ink.WHITE) { b.dot(bx - 0.5, by - 0.5, f) }
        b.dot(bx, 20.0, (0.18 + 0.12 * (1 - abs(a) / amp)) * f)
    }
    // the click: a spark where the returning ball met the row
    if (k > 0.15) {
        b.pen = Ink.AMBER
        val cx = 12 + -side * 1.5 * gap
        val cy = top + len
        for (j in 0 until 6) {
            val a = j * PI / 3 + 0.5
            val r = 1.2 + 2.2 * (1 - k)
            b.dot(cx + r * cos(a), cy + r * sin(a), k * 0.8 * f)
        }
    }
}

// --- the cube within a cube -----------------------------------------------------------------------------------------------

/**
 * A cube turns on smoothly, a turn on every beat, and inside it a smaller one turns the other way, joined corner to corner (a
 * hypercube's shadow); the near edges bright, the far ones dim; the inner cube swells on the beat.
 */
internal fun hypercube(b: Buf, beat: Double, f: Double) {
    val l = glide(beat)
    val k = kick(beat)
    fun cube(ax: Double, ay: Double, size: Double): Array<DoubleArray> = Array(8) { n ->
        val cx = if (n and 4 != 0) 1.0 else -1.0
        val cy = if (n and 2 != 0) 1.0 else -1.0
        val cz = if (n and 1 != 0) 1.0 else -1.0
        val y1 = cy * cos(ax) - cz * sin(ax)
        val z1 = cy * sin(ax) + cz * cos(ax)
        val x2 = cx * cos(ay) + z1 * sin(ay)
        val z2 = -cx * sin(ay) + z1 * cos(ay)
        val sc = size / (1 - z2 * 0.16)
        doubleArrayOf(12 + x2 * sc, 12 + y1 * sc, z2)
    }
    val outer = cube(l * 0.5, l * PI / 4, 5.6)
    val inner = cube(-l * 0.7 + 0.4, -l * PI / 3, 2.4 + 0.9 * k)
    fun shade(z: Double) = 0.25 + 0.75 * clamp((z + 1.6) / 3.2, 0.0, 1.0)
    for ((p, dim) in listOf(outer to 1.0, inner to 0.6 + 0.4 * k)) for (i in 0 until 8) for (j in i + 1 until 8) {
        b.pen = if (p === outer) Ink.CYAN else Ink.MAGENTA
        val e = i xor j
        if (e == 1 || e == 2 || e == 4) b.soft(p[i][0], p[i][1], p[j][0], p[j][1], shade(p[i][2]) * dim * f, shade(p[j][2]) * dim * f)
    }
    b.pen = Ink.VIOLET
    for (i in 0 until 8) b.soft(outer[i][0], outer[i][1], inner[i][0], inner[i][1], 0.14 * f)
    b.pen = Ink.CYAN
    for (i in 0 until 8) b.dot(outer[i][0], outer[i][1], shade(outer[i][2]) * f)
}

// --- a record on the turntable --------------------------------------------------------------------------------------------

/**
 * A record turns on smoothly, a quarter turn a beat: its grooves catch a fixed sheen of light while a scratch on it goes round;
 * the label flashes on the beat. The tonearm rests on it from the upper right and its needle jumps with the beat.
 */
internal fun vinyl(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val rot = glide(beat) * PI / 2
    Grid.each { x, y ->
        val dist = hypot(x - 12.0, y - 12.0)
        val a = atan2(y - 12.0, x - 12.0)
        if (dist > 11.6 || dist < 0.8) return@each
        if (dist <= 3.6) { // the label, its mark turning with the record
            val da = abs(modD(a - rot, 2 * PI) - PI)
            val v = if (da > PI - 0.45 && dist > 1.6) 0.15 else 0.5 + 0.45 * k
            b.ink(Ink.ORANGE) { b.put(x, y, v * f) }
            return@each
        }
        val groove = if (flr(dist) % 2 != 0) 0.16 else 0.08
        val sheen = 0.16 * cos(2 * (a + PI / 4)).let { if (it > 0) it.pow(14) else 0.0 }
        val da = abs(modD(a - rot, 2 * PI) - PI)
        val scratch = if (da > PI - 0.12 && dist > 5) 0.35 else 0.0
        b.put(x, y, (groove + sheen + scratch) * f)
    }
    // the tonearm: pivot at the upper right, the needle in the groove
    val jump = 0.35 * k
    val nx = 15.6
    val ny = 7.2 - jump
    b.pen = Ink.SILVER
    b.disc(21.0, 4.5, 1.2, 0.75 * f)
    b.soft(21.0, 4.5, 19.0, 10.0, 0.85 * f)
    b.soft(19.0, 10.0, nx + 0.6, ny + 1.0, 0.85 * f)
    b.disc(nx, ny + 0.5, 0.8, f)
}

// --- radar ----------------------------------------------------------------------------------------------------------------

/**
 * A radar screen: the beam sweeps round smoothly, a quarter turn a beat, a green-glass afterglow behind it; the contacts it
 * passes light up and fade till it comes round again, one of them a plane crossing the screen. A ping rings out on the beat.
 */
internal fun radar(b: Buf, beat: Double, f: Double) {
    val ph = phase(beat)
    val sweep = glide(beat) * PI / 2 - PI / 2
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val d = hypot(dx, dy)
        if (d > 11.8) return@each
        val behind = modD(sweep - atan2(dy, dx), 2 * PI)
        var v = 0.5 * exp(-behind * 2.4)
        if (behind < 0.16 || behind > 2 * PI - 0.04) v = 0.95
        if (abs(d - 5.5) < 0.5 || abs(d - 10.5) < 0.5 || ((x == 12 || y == 12) && d > 1)) v = max(v, 0.1)
        if (v > 0.06) b.put(x, y, v * f)
    }
    // the ping on the beat
    b.ring(12.0, 12.0, 1 + ph * 11, 0.7, (1 - ph) * 0.3 * f)
    // the contacts: five drifting slowly, the plane crossing
    for (i in 0 until 6) {
        val a: Double
        val r: Double
        if (i == 5) {
            val q = modD(beat / 16 + 0.3, 1.0)
            val px = -11 + q * 22
            val py = -6.0 + 3 * q
            a = atan2(py, px); r = hypot(px, py)
        } else {
            a = hash(i * 17) * 2 * PI + beat * 0.02 * (hash(i * 5) - 0.5)
            r = 3.5 + hash(i * 23 + 1) * 7
        }
        if (r > 10.8) continue
        val since = modD(sweep - a, 2 * PI)
        val v = exp(-since * 0.7)
        if (v > 0.06) b.ink(if (i == 5) Ink.RED else Ink.YELLOW) { b.disc(12 + r * cos(a), 12 + r * sin(a), 0.6, (0.2 + 0.8 * v) * f) }
    }
}

// --- the lava lamp --------------------------------------------------------------------------------------------------------

/**
 * A lava lamp: the glass, the cap and the stand; inside it wax blobs rise from the warm pool at the bottom, merge, part and
 * sink back, swelling on the beat. Soft edges, brighter where the wax is thick.
 */
internal fun lava(b: Buf, t: Double, beat: Double, f: Double) {
    val k = kick(beat)
    val l = glide(beat)
    fun hw(y: Int): Double = when {
        y < 4 -> 1.8 + (y - 1) * 0.4
        y <= 17 -> 3.0 + (y - 4) * 0.27
        else -> 4.0 + (y - 18) * 0.6
    }
    val bx = DoubleArray(4)
    val by = DoubleArray(4)
    val br = DoubleArray(4)
    for (j in 0 until 4) {
        val s = l * 0.18 * (0.7 + 0.25 * j) + j * 1.7 + t * 0.00015
        by[j] = 11 + 5.0 * sin(s)
        bx[j] = 12 + 1.6 * sin(s * 1.7 + j)
        br[j] = (1.15 + 0.3 * (j % 2)) * (1 + 0.18 * k)
    }
    for (y in 1..23) {
        b.pen = Ink.VIOLET
        val w = hw(y)
        for (x in 0 until 25) {
            val dx = abs(x - 12.0)
            if (dx > w + 0.5) continue
            when {
                y < 4 -> b.ink(Ink.SILVER) { b.put(x, y, 0.3 * f) } // the cap
                y >= 18 -> b.ink(Ink.SILVER) { b.put(x, y, (if (y == 18) 0.5 else 0.25) * f) } // the stand
                else -> {
                    if (dx > w - 0.6) { b.put(x, y, 0.28 * f); continue } // the glass
                    var v = 2.6 * 2.6 / ((x - 12.0).pow(2) + ((y - 19.0) * 2.2).pow(2) + 0.3) // the warm pool
                    for (j in 0 until 4) v += br[j] * br[j] / ((x - bx[j]).pow(2) + ((y - by[j]) * 0.8).pow(2) + 0.3)
                    val out = when {
                        v >= 1 -> 0.45 + 0.5 * clamp((v - 1) / 1.6, 0.0, 1.0)
                        v > 0.7 -> (v - 0.7) / 0.3 * 0.45
                        else -> 0.05 + 0.05 * (y - 4) / 13.0
                    }
                    // the wax: yellow-hot over the lamp, redder as it rises and cools
                    val wax = Ink.mix(Ink.RED, (17 - y).toFloat(), Ink.YELLOW, (y - 4).toFloat())
                    b.ink(if (v > 0.7) wax else Ink.VIOLET) { b.put(x, y, out * f) }
                }
            }
        }
    }
}

// --- a sailing boat on the waves ------------------------------------------------------------------------------------------

/**
 * A little sailing boat rides the sea: the waves run on and swell on the beat, the boat climbs and tilts with the
 * water under it, a calmer swell behind; the sea below the surface glints here and there on the beat.
 */
internal fun sea(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val n = floor(beat).toInt()
    val run = glide(beat) * 2.2
    val amp = 1.6 + 1.6 * k
    fun front(x: Double) = 14.5 + amp * sin(x * 0.42 - run) + 0.6 * sin(x * 0.95 + run * 0.6)
    fun back(x: Double) = 11.5 + 0.6 * amp * sin(x * 0.33 - run * 0.7 + 2.1)
    for (x in 0 until 24) {
        b.pen = Ink.INDIGO
        b.soft(x.toDouble(), back(x.toDouble()), x + 1.0, back(x + 1.0), 0.28 * f)
        b.pen = Ink.CYAN
        b.soft(x.toDouble(), front(x.toDouble()), x + 1.0, front(x + 1.0), f)
    }
    for (x in 0 until 25) {
        val top = flr(front(x.toDouble())) + 2
        for (y in top..24) {
            val glint = if (hash(x * 13 + y * 7 + n * 31) > 0.93) 0.35 * k else 0.0
            b.pen = if (glint > 0) Ink.ICE else Ink.BLUE
            b.put(x, y, (0.1 + glint) * f)
        }
    }
    // the boat: it sits in the water at x 11.5, bobs with it and leans a little with the slope under it
    val bx = 11.0 + 0.8 * sin(beat * 0.4)
    val by = front(bx) - 0.4
    val tilt = kotlin.math.atan((front(bx + 1.5) - front(bx - 1.5)) / 3.0) * 0.35
    fun p(px: Double, py: Double) = (bx + px * cos(tilt) - py * sin(tilt)) to (by + px * sin(tilt) + py * cos(tilt))
    fun seg(ax: Double, ay: Double, cx: Double, cy: Double, v: Double) {
        val (x0, y0) = p(ax, ay)
        val (x1, y1) = p(cx, cy)
        b.soft(x0, y0, x1, y1, v * f)
    }
    // the dark gap round the boat keeps it apart from the water
    for (y in -1..1) seg(-3.5, y.toDouble(), 3.5, y.toDouble(), 0.0)
    b.pen = Ink.ORANGE
    seg(-3.0, -1.0, 3.0, -1.0, 1.0) // the deck
    seg(-2.0, 0.0, 2.0, 0.0, 0.9) // the hull
    b.pen = Ink.BROWN
    seg(0.0, -1.0, 0.0, -7.0, 0.95) // the mast
    // the sail: a solid triangle that fills out on the beat
    b.pen = Ink.CREAM
    val belly = 0.6 * k
    for (r in 0..4) {
        val y = -2.0 - r
        seg(1.0, y, 1.0 + (3.2 + belly) * (1 - r / 5.0), y, 0.6 + 0.1 * (4 - r) / 4.0)
    }
}
