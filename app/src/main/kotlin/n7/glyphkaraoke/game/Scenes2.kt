package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * More of the app's own pause scenes (owner, 15.12.2026: "анимаций в паузах мало"), at the level of the saucer: a hero, a little
 * story, something happening on every beat. Motion runs on smoothly ([glide]: a little faster on the beat), the beat shows as a
 * pulse, a glow or a launch ([kick]); nothing jerks and stops. Pure functions of time like [scene]: [t] ms into the pause of
 * [d] ms, [beat] the beat count, [f] the fade in.
 */
internal fun scene2(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when (kind) {
        Inter.BIRDS -> birds(b, beat, f)
        Inter.WHALE -> whale(b, t, d, beat, f)
        Inter.CAT -> cat(b, t, d, beat, f)
        Inter.ROCKET -> rocket(b, t, d, beat, f)
        Inter.LIGHTHOUSE -> lighthouse(b, t, d, beat, f)
        else -> {}
    }
}

// --- birds on the wires, like notes on a staff -----------------------------------------------------------------------------

private val WIRES = doubleArrayOf(6.0, 10.0, 14.0, 18.0)
private val BIRD_X = doubleArrayOf(4.0, 8.0, 12.0, 16.0, 20.0)


/** Where the birds sit at the start of phrase [p]: a tune of five notes, its own for every phrase. */
private fun tune(p: Int): IntArray = IntArray(5) { j -> flr(hash(p * 31 + j * 7 + 5) * 4.0).coerceIn(0, 3) }

/** The wire a bird on [w] hops to on beat [k] of phrase [p]: one up or one down, never off the staff. */
private fun hopTo(p: Int, k: Int, w: Int): Int = when {
    w == 0 -> 1
    w == 3 -> 2
    hash(p * 17 + k * 5 + 1) < 0.5 -> w - 1
    else -> w + 1
}

/**
 * Five birds sit on four sagging wires like notes on a staff. A phrase is eight beats: on each of the first seven the next
 * bird from the left hops to the wire above or below, and the wire it pushed off bounces and rings; on the eighth they all
 * take off at once and land as the next phrase's tune, every wire swinging.
 */
private fun birds(b: Buf, beat: Double, f: Double) {
    val n = flr(beat)
    val p = Math.floorDiv(n, 8)
    val k = n - p * 8
    val ph = phase(beat)
    val kk = kick(beat)
    val g = glide(beat)
    // the tune so far: the phrase's own, then one hop a beat
    val at = tune(p)
    for (s in 0 until k) if (s < 7) { val j = s % 5; at[j] = hopTo(p, s, at[j]) }
    val from = at.copyOf()
    val hopping = BooleanArray(5)
    if (k < 7) {
        val j = k % 5
        at[j] = hopTo(p, k, at[j])
        hopping[j] = true
    } else {
        val next = tune(p + 1)
        for (i in 0 until 5) { at[i] = next[i]; hopping[i] = true }
    }
    // the wires; the one pushed off swings and rings out from where the bird left it
    val swing = DoubleArray(4)
    val from0 = DoubleArray(4) { -100.0 }
    for (i in 0 until 5) if (hopping[i]) { swing[from[i]] = 1.0; from0[from[i]] = BIRD_X[i] }
    fun wireAt(w: Int, x: Double): Double {
        val s = swing[w] * 0.9 * exp(-ph * 3) * sin(ph * 5 * PI) * sin(PI * clamp(x / 24, 0.0, 1.0))
        return WIRES[w] + s
    }
    b.pen = Ink.SILVER
    for (w in 0 until 4) for (x in 0 until Grid.N) {
        val ring = if (from0[w] > -50) 0.4 * kk * exp(-abs(x - from0[w]) / (1.5 + 8 * ph)) else 0.0
        b.dot(x.toDouble(), wireAt(w, x.toDouble()), (0.16 + ring) * f)
    }
    // the birds: a hop takes the first half of the beat, wings beating in the air; the rest bob their heads
    val hop = clamp(ph / 0.55, 0.0, 1.0)
    val e = ease(hop)
    for (i in 0 until 5) {
        val x = BIRD_X[i]
        val y0 = wireAt(from[i], x)
        val y1 = wireAt(at[i], x)
        val air = hopping[i] && hop < 1
        val y = if (hopping[i]) y0 + (y1 - y0) * e - 2.6 * sin(PI * e) else y1
        val nod = if (air) 0.0 else 0.3 * sin(PI * (g + i * 0.4))
        b.ink(BIRD_INKS[i]) { bird(b, x, y, air, hop, nod, f) }
    }
}

/**
 * A bird sitting on a wire at [y] (or in the air over it), facing right: a plump body lit from the top left, the head on top
 * in front with a dim beak, the tail down behind; wings beating over it when it flies. Cell by cell when it sits on the wire,
 * shared between cells in flight.
 */
private fun bird(b: Buf, x: Double, y: Double, air: Boolean, hop: Double, nod: Double, f: Double) {
    for ((dx, dy, v) in BIRD) b.ink(if (dx == 2.0) Ink.ORANGE else b.pen) { b.dot(x + dx, y + dy + (if (dy < -2.5) nod else 0.0), v * f) } // the beak
    if (air) {
        val up = sin(hop * 6 * PI)
        b.dot(x - 1.0, y - 2.2 - 1.3 * up, 0.7 * f)
        b.dot(x - 2.0, y - 1.8 - 1.8 * up, 0.45 * f)
    }
}

/** Every bird its own colour, from the left. */
private val BIRD_INKS = intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN, Ink.BLUE, Ink.PINK)

/** The bird's cells round where it grips the wire: (dx, dy, brightness). */
private val BIRD = listOf(
    Triple(1.0, -3.0, 1.0), Triple(2.0, -3.0, 0.3),
    Triple(-2.0, -2.0, 0.35), Triple(-1.0, -2.0, 0.8), Triple(0.0, -2.0, 0.9), Triple(1.0, -2.0, 0.85),
    Triple(-1.0, -1.0, 0.55), Triple(0.0, -1.0, 0.7), Triple(1.0, -1.0, 0.6),
)

// --- a whale comes up, blows and dives -------------------------------------------------------------------------------------

private const val SEA = 16

/**
 * Night sea under the moon. A whale comes up, its blunt head and back out of the water, a smiling eye, and swims slowly;
 * on every beat it blows: a jet out of the blowhole that opens at the top into two falling arcs of glittering spray. At the
 * end it dives: the back goes under and the tail flukes rise out of the water and slide in after it.
 */
private fun whale(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    val p = clamp(t / d, 0.0, 1.0)
    val g = glide(beat)
    val n = flr(beat)
    val ph = phase(beat)
    val kk = kick(beat)
    // the moon and a few stars
    b.pen = Ink.CREAM
    b.disc(5.5, 6.0, 1.9, 0.55 * f)
    b.pen = Ink.WHITE
    for (i in 0 until 5) {
        val x = 3 + flr(hash(i * 13 + 2) * 19)
        val y = 3 + flr(hash(i * 5 + 9) * 7)
        if (hypot(x - 5.5, y - 6.0) > 3.5 && abs(x - 15) > 3) b.put(x, y, (0.1 + 0.25 * kk * hash(n * 3 + i)) * f)
    }
    val rise = ease(p / 0.14)
    val dive = ease((p - 0.72) / 0.14)
    val cx = 11.0 + 2.5 * p
    val cy = SEA + 4.5 - 6.0 * rise + 7.0 * dive + 0.25 * sin(PI * g)
    val icx = rnd(cx)
    val icy = rnd(cy)
    // a blunt head to the right, the back sloping down into the water to the left
    val body = Mask().ellipse(icx + 1.0, icy + 0.0, 5.4, 3.4).add(Mask().rect(icx + 2, icy - 2, icx + 6, icy + 3))
        .add(Mask().ellipse(icx - 4.0, icy + 1.4, 4.2, 2.0))
    val face = Mask().cells(icx + 4, icy - 1).cells(icx + 2, icy + 1, icx + 3, icy + 1, icx + 4, icy + 1, icx + 5, icy + 1)
    val above = Mask().fill { x, y -> body[x, y] && y < SEA }
    b.pen = Ink.BLUE
    for (y in SEA until Grid.N) for (x in 0 until Grid.N) if (body[x, y]) b.put(x, y, 0.1 * f)
    b.shade(above, 0.7 * f, Mask().fill { x, y -> face[x, y] && y < SEA })
    // the sea: a rocking line, the moon's path and glints running by
    b.pen = Ink.MINT
    for (x in 0 until Grid.N) {
        val wave = 0.28 + 0.14 * sin(x * 0.9 - g * 2.4)
        b.dot(x.toDouble(), SEA + 0.25 * sin(x * 0.7 + g * 1.7), wave * f)
    }
    for (i in 0 until 12) {
        val y = SEA + 2 + (i % 4) * 2
        val x = ((hash(i * 7 + 1) * 30 - g * (0.5 + 0.25 * (i % 3))) % 30 + 30) % 30 - 3
        val moonlit = abs(x - 5) < 2.5
        b.ink(if (moonlit) Ink.CREAM else Ink.MINT) { b.soft(x, y.toDouble(), x + 1.5, y.toDouble(), ((if (moonlit) 0.35 else 0.13) + 0.08 * kk) * f) }
    }
    // the spout on every beat while the head is up: the jet shoots up, opens into two arcs, the drops fall glittering
    b.pen = Ink.WHITE
    if (rise > 0.9 && dive < 0.05) {
        val bx = icx + 1.5
        val by = icy - 3.6
        val top = by - 7.0
        val up = clamp(ph / 0.22, 0.0, 1.0)
        val jetTop = by - (by - top) * ease(up)
        val fade = clamp(1 - (ph - 0.25) / 0.6, 0.0, 1.0)
        if (fade > 0) b.soft(bx, by - 0.3, bx, jetTop, 0.95 * fade * f, 0.7 * fade * f)
        val q = clamp((ph - 0.18) / 0.82, 0.0, 1.0)
        if (q > 0) for (side in listOf(-1, 1)) for (i in 0 until 4) {
            val s = q * (1.0 + i * 0.12)
            val x = bx + side * (0.8 + 4.6 * s)
            val y = top + 0.6 - 2.2 * s + 9.0 * s * s
            val glint = 0.5 + 0.5 * hash(n * 11 + i * 3 + side * 29 + flr(t / 60))
            if (y < SEA - 0.5) b.dot(x, y, (1 - 0.6 * q) * glint * f)
        }
    }
    // white water round the head as it comes up and as it goes under
    val churn = max(rise * (1 - rise), dive * (1 - dive)) * 4
    if (churn > 0.05) for (i in 0 until 6) b.dot(cx - 6 + i * 2.4 + sin(g * 3 + i), SEA - 0.5, (0.35 + 0.45 * kk) * churn * f)
    // the tail flukes: up out of the water behind the back and in after it
    val tail = sin(PI * clamp((p - 0.78) / 0.19, 0.0, 1.0))
    if (tail > 0.02) {
        b.pen = Ink.BLUE
        val tx = cx - 4.0
        val ty = SEA - 5.0 * tail
        val fluke = Mask().seg(tx, SEA + 0.0, tx, ty + 1, 1.6)
            .add(Mask().poly(tx, ty + 0.5, tx - 3.8, ty - 1.9, tx - 2.3, ty + 0.7))
            .add(Mask().poly(tx, ty + 0.5, tx + 3.8, ty - 1.9, tx + 2.3, ty + 0.7))
        b.shade(Mask().fill { x, y -> fluke[x, y] && y < SEA }, 0.75 * f)
        b.pen = Ink.ICE
        for (i in 0 until 3) b.dot(tx - 2.5 + i * 2.5, ty + 1 + ((ph + i * 0.3) % 1.0) * (SEA - ty - 1), 0.4 * f)
    }
}

// --- a cat on the windowsill -------------------------------------------------------------------------------------------------

/**
 * A cat sits on the windowsill with its back to us, looking out at the moon. Its tail hangs over the sill and swings in time,
 * one way on a beat and back on the next; the stars twinkle on the beat. Every few beats a star falls across the window and
 * the cat's head follows it, ears pricked.
 */
private fun cat(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    val g = glide(beat)
    val n = flr(beat)
    val ph = phase(beat)
    val kk = kick(beat)
    val p = clamp(t / d, 0.0, 1.0)
    // the window: frame and the sill
    b.pen = Ink.BROWN
    for (x in 3..21) b.put(x, 3, 0.25 * f)
    for (y in 3..17) { b.put(3, y, 0.25 * f); b.put(21, y, 0.25 * f) }
    for (y in 4..17) b.put(12, y, 0.15 * f)
    for (x in 1..23) { b.put(x, 18, 0.6 * f); b.put(x, 19, 0.2 * f) }
    // the moon, drifting slowly, and the stars twinkling in turn on the beat
    val mx = 7.0 + 1.5 * p
    b.pen = Ink.CREAM
    b.disc(mx, 7.0, 2.0, 0.75 * f)
    b.dot(mx - 0.7, 6.4, 0.4 * f)
    val stars = arrayOf(5 to 13, 9 to 15, 16 to 5, 19 to 7, 7 to 11, 18 to 14, 10 to 5, 14 to 6)
    b.pen = Ink.SKY
    for ((i, s) in stars.withIndex()) b.put(s.first, s.second, (0.12 + 0.55 * kk * (if ((i + n) % 3 == 0) 1.0 else 0.2)) * f)
    // a falling star on every third beat, each from its own place; the cat looks after it
    val falling = n % 3 == 1
    val look = if (falling) sin(PI * ph) else 0.0
    if (falling) {
        val q = ease(ph)
        val x0 = 18.0 + 2 * hash(n * 7 + 1)
        val y0 = 4.0 + 3 * hash(n * 3 + 2)
        val sx = x0 - 12 * q
        val sy = y0 + 5 * q
        b.ink(Ink.YELLOW) { b.soft(sx + 3.2, sy - 1.3, sx, sy, 0.0, 0.9 * (1 - ph * 0.6) * f) }
    }
    // the cat: a round body, the head turned toward the star, ears up when it looks
    val hx = 15 - rnd(1.2 * look)
    val ear = if (look > 0.5) 1 else 0
    val body = Mask().ellipse(15.0, 14.6, 4.1, 3.3).add(Mask().rect(12, 16, 18, 17))
        .add(Mask().ellipse(hx + 0.0, 9.6, 2.3, 2.0))
        .add(Mask().poly(hx - 2.4, 9.2, hx - 2.0, 6.0 - ear, hx - 0.3, 8.0))
        .add(Mask().poly(hx + 2.4, 9.2, hx + 2.0, 6.0 - ear, hx + 0.3, 8.0))
    b.pen = Ink.ORANGE
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (body[x, y]) b.set(x, y, 0.0)
    b.shade(body, 0.58 * f, over = true)
    // the tail: down over the sill, swinging one way on a beat and back on the next, its tip curling
    val a = 0.8 * sin(PI * (g - 0.5))
    val bx = 12.4
    val by = 17.6
    val mx2 = bx + 3.4 * sin(a)
    val my = by + 3.4 * cos(a)
    val tx = mx2 + 2.2 * sin(a * 2.0 + 0.8)
    val ty = my + 1.8 * cos(a * 2.0 + 0.8)
    b.soft(bx, by, mx2, my, 0.75 * f)
    b.soft(bx + 0.6, by, mx2 + 0.6, my, 0.45 * f)
    b.soft(mx2, my, tx, ty, 0.75 * f, (0.6 + 0.35 * kk) * f)
}

// --- a rocket: countdown, lift-off, the Earth falls away ---------------------------------------------------------------------

private val DIGIT = mapOf(
    3 to listOf("###", "..#", ".##", "..#", "###"),
    2 to listOf("###", "..#", "###", "#..", "###"),
    1 to listOf(".#.", "##.", ".#.", ".#.", "###"),
)

/**
 * A rocket on its pad, the tower beside it, steam puffing out on every beat while 3-2-1 counts down. Then it lifts off: the
 * pad and the ground drop away, the stars stream past faster and faster, the flame pulses longer on every beat, and the
 * Earth below turns from a horizon into a little ball far away.
 */
private fun rocket(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    val g = glide(beat)
    val n = flr(beat)
    val ph = phase(beat)
    val kk = kick(beat)
    val t0 = min(1900.0, d * 0.3)
    val launched = t >= t0
    val climb = if (launched) ease((t - t0) / 1500) else 0.0
    val s = if (launched) clamp((t - t0) / (d - t0), 0.0, 1.0) else 0.0
    // the stars: still before the launch, then streaming down
    val speed = 0.3 + 7 * climb + 4 * s
    b.pen = Ink.WHITE
    for ((i, c) in STAR_COLS.withIndex()) {
        val x = c.toDouble()
        val y = (hash(i * 7 + 11) * 25 + g * speed * (0.6 + 0.4 * hash(i * 3.0))) % 25
        val len = min(3.0, speed * 0.35)
        if (len > 0.5) b.soft(x, y - len, x, y, 0.0, 0.45 * f) else b.put(x.toInt(), flr(y), (0.15 + 0.3 * kk * hash(n * 5 + i)) * f)
    }
    // the Earth once we are up: a wide horizon at the bottom shrinking into a ball off to the side, its rim lit
    if (launched) {
        val q = ease(s)
        val r = 3.0 + 26 * (1 - q).pow(2)
        val ex = 12 - 6.5 * q
        val ey = 22 - 2 * q + r - 3.5 * climb
        Grid.each { x, y ->
            val dd = hypot(x - ex, y - ey)
            if (dd <= r + 0.5) {
                val edge = clamp(r + 0.5 - dd, 0.0, 1.0)
                val rim = clamp(1 - (r - dd) / 1.6, 0.0, 1.0)
                val land = noise((x - ex) * 0.45 + g * 0.15, (y - ey) * 0.45) > 0.55
                b.ink(if (land) Ink.GREEN else Ink.BLUE) { b.put(x, y, max(0.55 * rim, if (land) 0.32 else 0.1) * edge * f) }
            }
        }
    }
    // the ground, the pad and the tower, dropping away after the launch
    val drop = 28 * climb
    if (drop < 10) {
        b.pen = Ink.GREEN
        for (x in 0 until Grid.N) b.put(x, rnd(21 + drop), 0.4 * f)
        b.pen = Ink.SILVER
        for (y in 9..20) b.put(5, rnd(y + drop), 0.3 * f)
        for (y in listOf(11, 14, 17)) b.put(6, rnd(y + drop), 0.22 * f)
    }
    // the rocket: on the pad, then up to the middle
    val oy = rnd(6 - 6 * climb)
    val rx = 12
    val body = Mask().poly(rx + 0.0, 1.6 + oy, rx - 2.5, 6.5 + oy, rx + 2.5, 6.5 + oy)
        .add(Mask().rect(rx - 2, 6 + oy, rx + 2, 12 + oy))
        .add(Mask().rect(rx - 3, 10 + oy, rx - 3, 13 + oy)).add(Mask().rect(rx + 3, 10 + oy, rx + 3, 13 + oy))
        .add(Mask().cells(rx - 4, 12 + oy, rx - 4, 13 + oy, rx + 4, 12 + oy, rx + 4, 13 + oy))
    val window = Mask().cells(rx, 8 + oy)
    // the flame: short and flickering on the pad, growing at "1", long after the launch, a burst on every beat
    val base = 13.4 + oy
    val ready = clamp((t - t0 * 0.6) / (t0 * 0.4), 0.0, 1.0)
    val long = if (launched) 3.5 + 3.5 * kk + 1.0 * climb else 0.6 + 1.6 * ready * (0.6 + 0.4 * kk)
    val fl = long * (0.88 + 0.24 * noise(7.0, t / 60))
    var j = 0.0
    while (j <= fl) {
        val q = j / fl
        val wob = 0.35 * (noise(j * 0.7, t / 50) - 0.5) * q
        b.ink(fireInk(1 - 0.9 * q)) { b.disc(rx + wob, base + j, (1.5 * (1 - q).pow(0.6)).coerceAtLeast(0.2), (1.0 - 0.75 * q) * f) }
        j += 0.5
    }
    b.pen = Ink.SILVER
    b.shade(body, 0.8 * f, window, over = true)
    b.tint(Ink.RED) { x, y -> body[x, y] && (y <= 5 + oy || abs(x - rx) >= 3) } // the nose and the fins
    b.pen = Ink.ORANGE
    // sparks thrown out of the flame on every beat in flight
    if (launched) for (i in 0 until 3) {
        val sx = rx + (hash(n * 9 + i) - 0.5) * 4 * ph
        b.dot(sx, base + long * 0.6 + 5 * ph, 0.6 * (1 - ph) * f)
    }
    // steam on the pad, puffing out to both sides on every beat
    if (climb < 0.4) {
        b.pen = Ink.ICE
        val v = if (launched) 1 - climb / 0.4 else 0.6 + 0.4 * ready
        for (side in listOf(-1, 1)) for (i in 0 until 2) {
            val q = (ph + i * 0.5) % 1.0
            b.disc(rx + side * (3.0 + 4.5 * q), 20.0 + drop - 1.2 * q, 0.7 + 1.1 * q, 0.4 * (1 - q) * v * f)
        }
    }
    // the countdown in the sky: 3, 2, 1, each flashing on its beat
    if (!launched) {
        val digit = 3 - min(2, flr(3 * t / t0))
        b.ink(if (digit == 3) Ink.RED else if (digit == 2) Ink.AMBER else Ink.GREEN) { b.rows3(DIGIT.getValue(digit), 17, 6, (0.4 + 0.55 * kk) * f) }
    }
}

/** The columns the stars stream down in, either side of the rocket. */
private val STAR_COLS = intArrayOf(2, 22, 5, 19, 8, 16, 3, 21, 7, 17, 4, 20)

private fun Buf.rows3(rows: List<String>, x0: Int, y0: Int, v: Double) {
    for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') put(x0 + k, y0 + r, v)
}

// --- a lighthouse at night -----------------------------------------------------------------------------------------------

/**
 * A striped lighthouse on its rocks by the sea. Its lamp turns once every four beats: the beam sweeps out across the sky to
 * one side, swings round to face us (the lamp blazes), out to the other side and away; the lamp pulses on every beat. A small
 * sailing boat crosses the sea and lights up whenever the beam passes over it.
 */
private fun lighthouse(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    val g = glide(beat)
    val n = flr(beat)
    val kk = kick(beat)
    val p = clamp(t / d, 0.0, 1.0)
    val lx = 9.0
    val ly = 8.0
    val th = 2 * PI * g / 4
    val dir = cos(th)
    val facing = sin(th)
    // stars
    b.pen = Ink.WHITE
    for (i in 0 until 8) {
        val x = 2 + flr(hash(i * 9 + 1) * 21)
        val y = 2 + flr(hash(i * 4 + 7) * 9)
        if (abs(x - lx) > 2.5) b.put(x, y, (0.1 + 0.3 * kk * hash(n * 7 + i)) * f)
    }
    // the beam: a narrow wedge as long as it points across, brightest along its middle and at the lamp
    b.pen = Ink.YELLOW
    val len = 17 * abs(dir)
    val sx = if (dir > 0) 1.0 else -1.0
    if (len > 1.0) {
        var s = 1.5
        while (s <= len) {
            val half = 0.15 + s * 0.085
            val v = (1.0 - 0.6 * s / 17) * clamp(len - s + 0.5, 0.0, 1.0) * (0.85 + 0.15 * kk)
            var o = -half
            while (o <= half + 1e-6) { b.dot(lx + sx * s, ly + o - 0.22 * s, v * (1 - 0.7 * abs(o) / (half + 0.3)) * f); o += 0.5 }
            s += 0.5
        }
    }
    // the sea, glinting where the beam falls on it
    b.pen = Ink.BLUE
    for (y in 21 until Grid.N) for (x in 0 until Grid.N) {
        val w = sin(x * 0.8 - g * 1.6 + y * 1.7)
        if (w > 0.5) b.put(x, y, (0.14 + (if ((x - lx) * sx > 0 && abs(x - lx) < len) 0.15 else 0.0)) * f)
    }
    // the boat crosses from right to left, bobbing; it lights up while the beam reaches it
    val bx = 21.5 - 6 * p
    val by = 20.4 + 0.35 * sin(PI * g)
    val lit = if (dir > 0.3) clamp((len + 1 - (bx - lx)) / 2, 0.0, 1.0) else 0.0
    val bv = (0.35 + 0.6 * lit) * f
    b.pen = Ink.BROWN
    b.soft(bx - 2.2, by, bx + 2.2, by, bv)
    b.soft(bx - 1.3, by + 0.9, bx + 1.3, by + 0.9, bv * 0.6)
    b.pen = Ink.WHITE
    b.soft(bx + 0.3, by - 0.8, bx + 0.3, by - 4.6, bv)
    b.soft(bx - 0.1, by - 4.2, bx - 2.1, by - 1.0, bv * 0.8)
    b.soft(bx - 0.4, by - 1.0, bx - 2.0, by - 1.0, bv * 0.6)
    // the rocks
    b.pen = Ink.SILVER
    b.shade(Mask().ellipse(9.0, 23.2, 7.5, 2.4), 0.3 * f, over = true)
    // the tower, narrowing to the top, in broad stripes
    val tower = Mask().poly(5.6, 21.5, 12.4, 21.5, 11.4, 10.5, 6.6, 10.5)
    b.pen = Ink.RED
    b.shade(tower, 0.42 * f, over = true)
    for (y in 10..21) if ((y - 11) / 2 % 2 == 1) for (x in 0 until Grid.N) if (tower[x, y]) b.a[y * Grid.N + x] *= 0.3f
    b.tint(Ink.WHITE) { x, y -> y in 10..21 && (y - 11) / 2 % 2 == 1 && tower[x, y] }
    // the gallery, the lantern room round the lamp, the dome
    b.pen = Ink.SILVER
    for (x in 6..12) b.set(x, 10, 0.45 * f)
    for (y in 7..9) { b.set(7, y, 0.3 * f); b.set(11, y, 0.3 * f) }
    b.pen = Ink.RED
    for (x in 7..11) b.set(x, 6, 0.4 * f)
    for (x in 8..10) b.set(x, 5, 0.45 * f)
    b.set(9, 4, 0.35 * f)
    // the lamp: pulses on the beat, blazes when it faces us, dims when it faces away
    val blaze = clamp((facing - 0.5) / 0.5, 0.0, 1.0)
    val lamp = (0.7 + 0.3 * max(kk, blaze) - 0.25 * clamp(-facing, 0.0, 1.0)) * f
    b.pen = Ink.YELLOW
    for (y in 7..9) for (x in 8..10) b.set(x, y, lamp * (if (x == 9 && y == 8) 1.0 else 0.8))
    if (blaze > 0) {
        b.ring(lx, ly, 2.6 + 1.2 * blaze, 1.0, 0.3 * blaze * f)
        for (a in 0 until 8) { val an = a * PI / 4 + PI / 8; b.dot(lx + cos(an) * (3.4 + 2.2 * blaze), ly + sin(an) * (3.4 + 2.2 * blaze), 0.35 * blaze * f) }
    }
}
