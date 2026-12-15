package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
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
 * More of the app's own pause scenes (owner, 15.12.2026: "анимаций в паузах мало"), at the level of the flying saucer: one
 * hero in a few bold shapes on a dark field, a little story, something happening on every beat. Soft like the rest (positions
 * between cells, so things glide); motion never stops: it runs by [glide] and pulses with the beat. Pure functions of time
 * like [scene]: [t] ms into the pause, [beat] the beat count, [f] the fade-in.
 */
internal fun scene3(kind: Inter, b: Buf, t: Double, beat: Double, f: Double) {
    when (kind) {
        Inter.JELLYFISH -> jellyfish(b, t, beat, f)
        Inter.TRAIN -> train(b, beat, f)
        Inter.WHEEL -> ferrisWheel(b, beat, f)
        Inter.MIC -> microphone(b, beat, f)
        Inter.JAR -> fireflies(b, t, beat, f)
        else -> {}
    }
}

/** 0 → 1 quickly after the beat, then back to 0 slowly by the next: a squeeze, a swell. */
private fun swell(ph: Double, up: Double = 0.18) = if (ph < up) ease(ph / up) else 1 - ease((ph - up) / (1 - up))

// --- a jellyfish swims up through the deep ----------------------------------------------------------------------------------

/**
 * A jellyfish in the dark sea: on every beat its bell squeezes narrow and tall, glows, and it pushes up; its tentacles trail
 * straight behind; a bubble slips off its rim and wobbles up. Between beats it opens wide again and sinks a little, the
 * tentacles waving. A few specks of the sea drift down past it, so it is always swimming up.
 */
private fun jellyfish(b: Buf, t: Double, beat: Double, f: Double) {
    val ph = phase(beat)
    val n = floor(beat).toInt()
    val g = glide(beat)
    val s = swell(ph)
    val k = kick(beat)
    // up on the squeeze, sinking slowly after: back where it was by the next beat
    fun lift(p: Double) = -1.6 * ease(min(p / 0.4, 1.0)) + 1.6 * ease(p)
    fun cxAt(bt: Double) = 12 + 1.4 * sin(glide(bt) * PI / 4)
    val cx = cxAt(beat)
    val top = 4.6 + lift(ph)
    val rx = 5.6 - 1.4 * s
    val h = 4.6 + 0.9 * s
    val rim = top + h
    // specks of the sea drifting down
    b.pen = Ink.SKY
    for (i in 0 until 5) {
        val x = 2.0 + hash(i * 17) * 21
        val y = (hash(i * 5 + 2) * 25 + t / 1000 * (1.6 + hash(i) * 0.8)) % 25
        b.dot(x, y, 0.16 * f)
    }
    // the tentacles: four from the rim, dotted, waving; on the squeeze they close in and stream straight back
    for (i in 0 until 4) {
        val x0 = cx + (i - 1.5) * (2.2 - 0.6 * s)
        val len = if (i == 1 || i == 2) 10 else 8
        b.pen = if (i == 1 || i == 2) Ink.PINK else Ink.VIOLET
        for (j in 1..len) {
            val q = j.toDouble() / len
            val wave = (1.5 - 1.0 * s) * q * sin(g * PI * 0.5 - j * 0.55 + i * 1.7)
            b.dot(x0 + wave, rim + j * (0.95 + 0.15 * s), (0.6 - 0.45 * q) * f)
        }
    }
    // the bell: a dome lit from the upper left, its edge bright, inside dimmer; it glows on the squeeze
    b.pen = Ink.MAGENTA
    for (y in floor(top - 1).toInt()..floor(rim + 1).toInt()) for (x in floor(cx - rx - 1).toInt()..(cx + rx + 1).toInt()) {
        val u = (x - cx) / rx
        val w = (rim - y) / h
        if (w < -0.1) continue
        val r = sqrt(u * u + w * w)
        val c = clamp((1 - r) * min(rx, h) + 0.5, 0.0, 1.0) * clamp(w * h + 0.6, 0.0, 1.0)
        if (c <= 0) continue
        val edge = clamp(1 - (1 - r) * min(rx, h) / 1.3, 0.0, 1.0)
        val light = 0.15 * (-u + w - 0.5)
        b.set(x, y, (0.3 + 0.55 * edge + light + 0.25 * k) * c * f)
    }
    // the frilled rim: a row of bright dots that ripples
    b.pen = Ink.CREAM
    for (i in 0..6) {
        val x = cx + (i - 3) * rx / 3.2
        b.dot(x, rim + 0.3 + 0.35 * sin(g * PI + i * 1.2), (0.7 + 0.3 * k) * f)
    }
    // a bubble off the rim on every beat, by turns left and right, wobbling up over three beats
    b.pen = Ink.ICE
    for (m in n - 2..n) {
        val age = beat - m
        if (age < 0.08) continue
        val side = if (m % 2 == 0) 1.0 else -1.0
        val x = cxAt(m.toDouble()) + side * (5.5 + age * 0.8) + 0.45 * sin(age * 6 + m)
        val y = rim - 1 - age * 4.0
        val v = 0.75 * (1 - age / 3).pow(0.7) * f
        if (age > 1.0) b.ring(x, y, 0.8, 0.5, v * 0.9) else b.dot(x, y, v)
    }
}

// --- a night train ------------------------------------------------------------------------------------------------------------

private val LOCO = mask { x, y ->
    (y in 13..16 && x in 18..23) || (y in 14..16 && x == 24) || // the boiler, its round front
        (y in 10..16 && x in 14..17) // the cab
}
private val LOCO_ROOF = mask { x, y -> y == 9 && x in 13..18 }
private val LOCO_WINDOW = mask { x, y -> y in 11..12 && x in 15..16 }
private val CHIMNEY = mask { x, y -> (y in 11..12 && x in 21..22) || (y == 10 && x in 20..23) }
private val CARRIAGE = mask { x, y -> y in 11..16 && x in 0..12 }
private val CARRIAGE_ROOF = mask { x, y -> y == 10 && x in 1..11 }
private val CARRIAGE_WINDOWS = mask { x, y -> y in 12..13 && (x in 2..3 || x in 6..7 || x in 10..11) }

/**
 * A steam train at night running along, seen from the side: dark carriages with warm lit windows, a moonlit roof. On every
 * beat the chimney puffs a round cloud of smoke that drifts back and up, spreading and fading, and the firebox in the cab
 * flares. The wheels turn a whole turn a beat, the rod going round with them, and the sleepers fly by under them; now and
 * then someone passes a window and dims it.
 */
private fun train(b: Buf, beat: Double, f: Double) {
    val g = glide(beat)
    val n = floor(beat).toInt()
    val k = kick(beat)
    val run = g * 4.0
    // stars to the right, out of the smoke's way, one winking on the beat
    b.pen = Ink.WHITE
    for ((i, p) in listOf(17 to 4, 21 to 7, 13 to 2).withIndex()) b.put(p.first, p.second, (0.2 + (if (n % 3 == i) 0.5 * k else 0.0)) * f)
    // smoke: a puff on every beat out of the chimney, drifting back and up, spreading and fading over three beats
    b.pen = Ink.SILVER
    for (m in n - 2..n) {
        val age = beat - m
        val grow = 1 - exp(-age * 6)
        val x = 21.5 - age * 4.2
        val y = 8.2 - age * 1.6 - 1.0 * grow
        val r = 0.3 + 1.0 * grow + age * 0.5
        val v = 0.75 * (1 - age / 3).pow(1.3)
        b.disc(x, y, r, v * f)
    }
    // the train: dark bodies, a moonlit roof, lit windows
    for (m in listOf(CARRIAGE, LOCO, CHIMNEY)) b.ink(if (m === CARRIAGE) Ink.BLUE else Ink.RED) { for (i in m.m.indices) if (m.m[i]) b.set(i % Grid.N, i / Grid.N, 0.12 * f) }
    b.pen = Ink.SKY
    for (m in listOf(CARRIAGE_ROOF, LOCO_ROOF)) for (i in m.m.indices) if (m.m[i]) b.set(i % Grid.N, i / Grid.N, 0.45 * f)
    b.pen = Ink.RED
    for (i in CHIMNEY.m.indices) if (CHIMNEY.m[i]) b.set(i % Grid.N, i / Grid.N, (if (i / Grid.N == 10) 0.45 else 0.3) * f)
    for (x in 18..23) b.set(x, 13, 0.3 * f)
    b.pen = Ink.YELLOW
    for (i in CARRIAGE_WINDOWS.m.indices) if (CARRIAGE_WINDOWS.m[i]) {
        val x = i % Grid.N
        b.set(x, i / Grid.N, (if (x / 4 == (n / 2) % 4) 0.45 else 1.0) * f)
    }
    for (i in LOCO_WINDOW.m.indices) if (LOCO_WINDOW.m[i]) b.set(i % Grid.N, i / Grid.N, 0.8 * f)
    // the firebox in the cab flares on the beat; the lamp at the front
    b.pen = Ink.ORANGE
    b.set(15, 14, (0.3 + 0.7 * k) * f)
    b.set(16, 14, (0.3 + 0.7 * k) * f)
    b.pen = Ink.CREAM
    b.set(24, 14, 1.0 * f)
    b.pen = Ink.SILVER
    b.set(13, 15, 0.3 * f)
    // wheels, a turn a beat, and the rod between the crank pins
    val a = 2 * PI * g
    val wy = 18.0
    for (wx in doubleArrayOf(15.5, 18.5, 21.5, 3.0, 9.5)) {
        b.ring(wx, wy, 1.1, 0.6, 0.35 * f)
        b.dot(wx + 0.9 * cos(a), wy + 0.9 * sin(a), 0.85 * f)
    }
    b.soft(15.5 + 0.9 * cos(a), wy + 0.9 * sin(a), 21.5 + 0.9 * cos(a), wy + 0.9 * sin(a), 0.7 * f)
    // the rail, and the sleepers flying by under it
    for (x in 0 until 25) b.put(x, 20, 0.35 * f)
    b.pen = Ink.BROWN
    for (s in -1..9) b.soft(s * 3.0 - run % 3.0, 21.0, s * 3.0 - run % 3.0 + 1, 21.0, 0.15 * f)
}

/** Every cabin of the wheel its own colour. */
private val CABIN_INKS = intArrayOf(Ink.RED, Ink.AMBER, Ink.GREEN, Ink.CYAN, Ink.VIOLET, Ink.PINK)

// --- a Ferris wheel at the fair -----------------------------------------------------------------------------------------------

/**
 * A Ferris wheel at night turning slowly, a turn every twelve beats: its spokes are strings of lamps, and on every beat the
 * next one lights up bright and fades, so the light runs round against the turn; the hub flashes with it. The cabins hang
 * from the rim and swing, a little more after each beat.
 */
private fun ferrisWheel(b: Buf, beat: Double, f: Double) {
    val g = glide(beat)
    val n = floor(beat).toInt()
    val k = kick(beat)
    val cx = 12.0
    val cy = 10.5
    val r = 7.8
    val spokes = 6
    val turn = g * 2 * PI / 12
    // the legs and the ground
    b.pen = Ink.SILVER
    b.soft(cx, cy, 6.0, 21.5, 0.3 * f)
    b.soft(cx, cy, 18.0, 21.5, 0.3 * f)
    b.soft(3.5, 22.0, 20.5, 22.0, 0.22 * f)
    // the rim
    b.ring(cx, cy, r, 0.7, 0.35 * f)
    // the spokes: the one of this beat bright, the last one still dying out
    b.pen = Ink.YELLOW
    for (i in 0 until spokes) {
        var lit = 0.0
        for (m in n - 1..n) if (((-m % spokes) + spokes) % spokes == i) lit = max(lit, exp(-(beat - m) * 1.6))
        val a = turn + i * 2 * PI / spokes
        b.soft(cx + 1.2 * cos(a), cy + 1.2 * sin(a), cx + (r - 0.6) * cos(a), cy + (r - 0.6) * sin(a), (0.16 + 0.8 * lit) * f, (0.16 + 0.55 * lit) * f)
    }
    b.pen = Ink.ORANGE
    b.disc(cx, cy, 0.9, (0.5 + 0.5 * k) * f)
    // the cabins at the spokes' ends, hanging straight down and swinging
    for (i in 0 until spokes) {
        val a = turn + i * 2 * PI / spokes
        val px = cx + r * cos(a)
        val py = cy + r * sin(a)
        val sway = (0.2 + 0.25 * k) * sin(g * PI * 0.5 + i * 1.7)
        val hx = px + 1.4 * sin(sway)
        val hy = py + 1.4 * cos(sway)
        b.pen = CABIN_INKS[i]
        b.soft(px, py, hx, hy - 0.5, 0.3 * f)
        b.soft(hx - 0.7, hy, hx + 0.7, hy, 0.9 * f)
        b.soft(hx - 0.6, hy + 0.9, hx + 0.6, hy + 0.9, 0.6 * f)
    }
}

/** The notes that fly out on the beats, in turn. */
private val NOTE_INKS = intArrayOf(Ink.PINK, Ink.YELLOW, Ink.VIOLET, Ink.GREEN)

// --- karaoke: a microphone on its stand -------------------------------------------------------------------------------------

/**
 * A microphone on a stand in a spotlight, rocking from side to side and reaching each side on a beat; on every beat a note
 * flies out of it to that side and floats up (now one, now two joined), and arcs of sound ring out from the grille; the spot on the floor brightens.
 */
private fun microphone(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val k = kick(beat)
    val pivotX = 12.0
    val pivotY = 21.0
    val len = 12.0
    fun tilt(bt: Double) = 0.22 * cos(PI * glide(bt))
    val a = tilt(beat)
    fun along(l: Double) = Pair(pivotX + l * sin(a), pivotY - l * cos(a))
    // the spotlight from above and its pool on the floor
    b.pen = Ink.AMBER
    for (y in 0..21) {
        val half = 1.0 + y * 0.25
        for (x in rnd(12 - half)..rnd(12 + half)) b.put(x, y, (0.06 + 0.04 * k) * f)
    }
    for (x in 6..18) b.put(x, 22, (0.3 - abs(x - 12) * 0.025 + 0.15 * k) * f)
    // the base and the stand
    b.pen = Ink.SILVER
    b.soft(9.5, 21.5, 14.5, 21.5, 0.55 * f)
    val (sx, sy) = along(len - 3.2)
    b.soft(pivotX, pivotY, sx, sy, 0.45 * f)
    // the handle, the collar under the head
    val (hx, hy) = along(len - 1.6)
    b.soft(sx, sy, hx, hy, 0.7 * f)
    val nx = cos(a)
    val ny = sin(a)
    b.pen = Ink.YELLOW
    b.soft(hx - nx * 1.6, hy - ny * 1.6, hx + nx * 1.6, hy + ny * 1.6, 0.85 * f)
    // the head: a ball lit from the upper left, the grille a mesh of darker cells
    val (cx, cy) = along(len + 1.2)
    b.pen = Ink.SILVER
    val rr = 2.8
    for (y in floor(cy - rr - 1).toInt()..floor(cy + rr + 1).toInt()) for (x in floor(cx - rr - 1).toInt()..floor(cx + rr + 1).toInt()) {
        val dx = x - cx
        val dy = y - cy
        val c = clamp(rr + 0.5 - hypot(dx, dy), 0.0, 1.0)
        if (c <= 0) continue
        val mesh = (x + y) % 2 == 0 && hypot(dx, dy) < rr - 0.6
        val light = 0.72 + 0.28 * (-dx - dy) / rr
        b.set(x, y, light * (if (mesh) 0.7 else 1.0) * (0.85 + 0.15 * k) * c * f)
    }
    // the sound: arcs on the side it swings to, spreading out after the beat
    b.pen = Ink.CYAN
    val side = if (n % 2 == 0) 1.0 else -1.0
    if (ph < 0.7) for (ring in 0..1) {
        val rad = 3.6 + ph * 4.5 + ring * 1.7
        val v = (1 - ph / 0.7) * (0.6 - ring * 0.22) * f
        for (s in -3..3) b.dot(cx + side * rad * cos(s * 0.24), cy + rad * sin(s * 0.24), v)
    }
    // notes: one out on every beat, floating up and away to that side over two beats
    for (m in n - 1..n) {
        val age = beat - m
        val sd = if (m % 2 == 0) 1.0 else -1.0
        val t0 = tilt(m.toDouble())
        val ox = pivotX + (len + 1) * sin(t0)
        val oy = pivotY - (len + 1) * cos(t0)
        val x = ox + sd * (3.0 + age * 3.0)
        val y = oy + 1.0 - age * (1.2 + 0.8 * hash(m * 3)) + 0.5 * sin(age * 4)
        val v = 0.95 * (1 - age / 2).pow(0.8) * min(1.0, age * 6) * f
        b.pen = NOTE_INKS[Math.floorMod(m, NOTE_INKS.size)]
        b.disc(x, y, 0.9, v)
        b.soft(x + 1.0, y - 0.3, x + 1.0, y - 3.4, v)
        // now a single note, now two joined by a beam
        if (hash(m * 7 + 1) > 0.5) {
            b.disc(x + 2.6, y + 0.6, 0.9, v)
            b.soft(x + 3.6, y + 0.3, x + 3.6, y - 2.8, v)
            b.soft(x + 1.0, y - 3.4, x + 3.6, y - 2.8, v)
        } else b.soft(x + 1.0, y - 3.4, x + 2.3, y - 2.3, v * 0.85)
    }
}

// --- fireflies in a jar --------------------------------------------------------------------------------------------------------

/**
 * A glass jar of fireflies on the grass at night: they wander about inside, glowing faintly; on every beat the next one
 * flares bright with a halo and the glass near it catches the light, and the lid hops as if they pushed it, tipping to one
 * side and then the other; every fourth beat it hops highest and one slips out and flies off. Blades of grass sway by the jar.
 */
private fun fireflies(b: Buf, t: Double, beat: Double, f: Double) {
    val g = glide(beat)
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val count = 5
    val fx = DoubleArray(count)
    val fy = DoubleArray(count)
    for (i in 0 until count) {
        fx[i] = clamp(12 + 5.5 * (noise(i * 3.7, t / 1400) * 2 - 1), 9.2, 14.8)
        fy[i] = clamp(15.5 + 6.0 * (noise(i * 5.3 + 11, t / 1600) * 2 - 1), 11.5, 19.0)
    }
    // who is lit: the one of this beat, and the one before still dying out
    fun light(i: Int): Double {
        var v = 0.0
        for (m in n - 1..n) if (((m % count) + count) % count == i) v = max(v, exp(-(beat - m) * 1.3))
        return v
    }
    fun glassAt(x: Double, y: Double): Double {
        var v = 0.0
        for (i in 0 until count) v = max(v, light(i) * clamp(1 - hypot(x - fx[i], y - fy[i]) / 5.5, 0.0, 1.0))
        return v
    }
    // the ground and the grass
    b.pen = Ink.GREEN
    b.soft(3.0, 22.0, 21.0, 22.0, 0.2 * f)
    for ((gx, h) in listOf(4.5 to 3.5, 5.8 to 2.5, 18.2 to 3.0, 19.6 to 2.2)) {
        val sway = 0.7 * sin(g * PI * 0.5 + gx)
        b.soft(gx, 21.6, gx + sway, 21.6 - h, 0.3 * f, 0.12 * f)
    }
    // the glass: walls, shoulders, neck, bottom; dim, brighter where a firefly lights it
    fun wall(x0: Double, y0: Double, x1: Double, y1: Double) {
        val len = max(abs(x1 - x0), abs(y1 - y0)).toInt().coerceAtLeast(1)
        for (s in 0..len) {
            val x = x0 + (x1 - x0) * s / len
            val y = y0 + (y1 - y0) * s / len
            val l = glassAt(x, y)
            b.ink(Ink.mix(Ink.ICE, 1 - l.toFloat(), Ink.YELLOW, l.toFloat())) { b.dot(x, y, (0.16 + 0.6 * l) * f) }
        }
    }
    wall(7.0, 11.0, 7.0, 20.0)
    wall(17.0, 11.0, 17.0, 20.0)
    wall(8.0, 21.0, 16.0, 21.0)
    wall(7.0, 11.0, 9.0, 9.0)
    wall(17.0, 11.0, 15.0, 9.0)
    wall(9.0, 9.0, 9.0, 8.0)
    wall(15.0, 9.0, 15.0, 8.0)
    // the glint on the glass
    b.pen = Ink.ICE
    b.soft(8.3, 12.0, 8.3, 15.0, 0.35 * f, 0.1 * f)
    // the fireflies: a faint glow each, the lit one bright with a halo
    b.pen = Ink.YELLOW
    for (i in 0 until count) {
        val l = light(i)
        if (l > 0.05) b.disc(fx[i], fy[i], 1.6, 0.55 * l * f)
        b.dot(fx[i], fy[i], (0.5 + 0.5 * l) * f)
    }
    // every fourth beat the lid hops highest and one slips out, flying off up and away, blinking
    val m4 = n - ((n % 4) + 4) % 4
    val age = beat - m4
    if (age in 0.1..3.6) {
        val side = if ((m4 / 4) % 2 == 0) 1.0 else -1.0
        val x = 12 + side * (age * 2.2 + 0.8 * sin(age * 3))
        val y = 6.5 - age * 1.9
        b.dot(x, y, (0.35 + 0.65 * kick(beat)) * min(1.0, (3.6 - age) * 2) * f)
    }
    // the lid hops on the beat, tipping to one side and then the other
    val hop = (if (n % 4 == 0) 1.8 else 1.1) * sin(PI * clamp(ph / 0.45, 0.0, 1.0))
    val tip = (if (n % 2 == 0) 0.5 else -0.5) * hop
    b.pen = Ink.BROWN
    b.soft(8.0, 6.7 - hop - tip, 16.0, 6.7 - hop + tip, 0.9 * f)
    b.soft(8.5, 7.6 - hop * 0.7 - tip * 0.8, 15.5, 7.6 - hop * 0.7 + tip * 0.8, 0.45 * f)
}
