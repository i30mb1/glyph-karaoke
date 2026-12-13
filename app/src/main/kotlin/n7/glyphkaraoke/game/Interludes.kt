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
import kotlin.math.sin

/** The animations of the pauses without words, in the order they take turns. */
enum class Inter {
    RIPPLE, VINYL, EQ, WARP, COMET, FIREWORKS, SPIRAL, ECG, RAIN, CUBE, WAVE,

    // The app's own, not in the prototype (Scenes.kt).
    UFO, FLAME;

    companion object {
        /** The rotation of the prototype, in its order (the parity tests build songs with it). */
        val BASIC: List<Inter> = entries.take(11)

        /** The app's own animations: they join the rotation in the app. */
        val OWN = listOf(UFO, FLAME)

        /** What takes turns in the pauses: the app's own between the prototype's ([own] false: the prototype's alone). */
        fun pool(own: Boolean): List<Inter> = buildList {
            val extra = if (own) OWN else emptyList()
            for (i in 0 until maxOf(BASIC.size, extra.size)) { extra.getOrNull(i)?.let(::add); BASIC.getOrNull(i)?.let(::add) }
        }
    }
}

/** 0 on the beat, rising to 1 just before the next. */
internal fun phase(beat: Double) = beat - floor(beat)

/** A kick: 1 on the beat, dying out quickly. */
internal fun kick(beat: Double) = exp(-phase(beat) * 5)

/** Beats so far with a lurch: a jump forward right after each beat, slowing into the next; the same on average. */
internal fun lurch(beat: Double): Double {
    val n = floor(beat)
    val e = 1 - (beat - n)
    return n + 1 - e * e * e
}

/** The pulse of the heart trace, one sample per column, 12 columns a beat: the spike on the beat. */
private val ECG_BEAT = intArrayOf(4, 18, 11, 12, 12, 11, 11, 12, 12, 12, 12, 10)
private const val ECG_COLS = 12

/**
 * The pause animations: [t] ms into a pause of [d] ms, [beat] the beat count (with the fraction; the beats heard when the
 * music is, else 120 BPM). Every one of them hits on the beat in its own way. The shapes come from the prototype; the
 * timing is the app's own (since 14.12.2026), so they no longer match it frame for frame.
 */
internal fun inter(kind: Inter, b: Buf, t: Double, d: Double, beat: Double = t / 500) {
    val f = clamp(min(t / 200, (d - t) / 200), 0.0, 1.0)
    val ph = phase(beat)
    val k = kick(beat)
    when (kind) {
        // a ring is born in the middle on every beat and runs out to the rim over two beats
        Inter.RIPPLE -> Grid.each { x, y ->
            val dist = hypot(x - 12.0, y - 12.0)
            var v = 0.0
            for (j in 0 until 3) {
                val age = ph + j
                val r = age * 6.5
                v = max(v, max(0.0, 1 - abs(dist - r) * 1.2) * (1 - age / 3))
            }
            if (dist < 1.6) v = max(v, k)
            if (v > 0.1) b.put(x, y, v * f)
        }
        // the record turns in jolts, a quarter turn a beat; the label flashes
        Inter.VINYL -> {
            val rot = lurch(beat) * PI / 2
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val a = atan2(y - 12.0, x - 12.0)
                if (dist > 11.6 || dist < 1) return@each
                if (dist <= 3.6) { b.put(x, y, (0.5 + 0.45 * k) * f); return@each }
                var v = if (flr(dist) % 2 != 0) 0.22 else 0.1
                val da = abs((((a - rot) % (2 * PI)) + 3 * PI) % (2 * PI) - PI)
                if (da < 0.22) v = 0.75 else if (da > PI - 0.15) v = 0.4
                b.put(x, y, v * f)
            }
        }
        // the bars leap to new heights on every beat and sink till the next; the caps fall slower
        Inter.EQ -> {
            val n = floor(beat).toInt()
            for (i in 0 until 6) {
                val top = 3 + hash(n * 7 + i * 13) * 9
                val h = max(2, rnd(2 + (top - 2) * exp(-ph * 2.2)))
                val cap = max(h.toDouble(), top - ph * 4)
                for (w in 0 until 2) {
                    for (j in 0 until h) b.put(4 + i * 3 + w, 18 - j, (if (j == h - 1) 1.0 else 0.7) * f)
                    if (rnd(cap) > h) b.put(4 + i * 3 + w, 18 - rnd(cap) + 1, 0.55 * f)
                }
            }
        }
        // the stars rush at us on every beat and slow down till the next
        Inter.WARP -> {
            val tw = lurch(beat) * 500
            for (j in 0 until 36) {
                val th = hash(j) * 2 * PI
                val sp = 0.006 + hash(j + 7) * 0.01
                val r = (tw * sp + hash(j + 3) * 13) % 13
                val v = clamp(r / 11, 0.15, 1.0) * (0.65 + 0.35 * k) * f
                b.put(rnd(12 + r * cos(th)), rnd(12 + r * sin(th)), v)
                if (r > 5) b.put(rnd(12 + (r - 1.2) * cos(th)), rnd(12 + (r - 1.2) * sin(th)), v * 0.45)
            }
        }
        Inter.COMET -> beatComet(b, beat, f)
        // a rocket goes up on every beat, by turns from three places, and bursts on the next
        Inter.FIREWORKS -> {
            val n = floor(beat).toInt()
            for (m in n - 1..n) {
                val age = beat - m
                val slot = ((m % 3) + 3) % 3
                val x0 = 6 + slot * 6
                val top = 6 + (slot % 2) * 3
                if (age < 1) {
                    val e = 1 - (1 - age) * (1 - age)
                    val y = rnd(24 - (24 - top) * e)
                    b.put(x0, y, f); b.put(x0, y + 1, 0.5 * f); b.put(x0, y + 2, 0.2 * f)
                } else {
                    val q = age - 1
                    val r = (1 - (1 - q) * (1 - q)) * 8
                    val fall = rnd(q * q * 4)
                    for (j in 0 until 10) {
                        val a = j / 10.0 * 2 * PI + slot
                        b.put(rnd(x0 + r * cos(a)), rnd(top + r * sin(a)) + fall, (1 - q) * f)
                    }
                }
            }
        }
        // the arms turn on in jolts, a quarter turn a beat, brighter on it
        Inter.SPIRAL -> {
            val turn = lurch(beat) * PI / 2
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val a = atan2(y - 12.0, x - 12.0)
                if (cos(a * 2 + dist * 0.45 - turn) > 0.6) b.put(x, y, (0.35 + 0.65 * (1 - dist / 13)) * (0.7 + 0.3 * k) * f)
            }
        }
        // a heart trace: its spike is drawn exactly on the beat
        Inter.ECG -> {
            val idx = floor(beat * ECG_COLS).toInt()
            val head = ((idx % 25) + 25) % 25
            fun y(i: Int) = ECG_BEAT[((i % ECG_COLS) + ECG_COLS) % ECG_COLS]
            for (j in 1 until 25) {
                val x = (head - j + 25) % 25
                if (x == 24) continue
                b.line(x, y(idx - j), x + 1, y(idx - j + 1), (1 - j / 25.0) * f)
            }
            b.put(head, y(idx), f)
        }
        // on every beat a shower starts from the top in some of the columns and falls for a beat and a half
        Inter.RAIN -> {
            val n = floor(beat).toInt()
            for (m in n - 1..n) {
                val age = beat - m
                if (age > 1.5) continue
                for (x in 1 until 25 step 2) {
                    if (hash(m * 31 + x) < 0.45) continue
                    val head = rnd(-4 + age / 1.5 * (28 + hash(m * 7 + x) * 6))
                    for (j in 0 until 5) b.put(x, head - j, (1 - j / 5.0) * f)
                }
            }
        }
        Inter.CUBE -> {
            val l = lurch(beat)
            val ax = l * 0.55
            val ay = l * PI / 4
            val grow = 1 + 0.12 * k
            val px = IntArray(8)
            val py = IntArray(8)
            var n = 0
            for (cx in intArrayOf(-1, 1)) for (cy in intArrayOf(-1, 1)) for (cz in intArrayOf(-1, 1)) {
                val y1 = cy * cos(ax) - cz * sin(ax)
                val z1 = cy * sin(ax) + cz * cos(ax)
                val x2 = cx * cos(ay) + z1 * sin(ay)
                val z2 = -cx * sin(ay) + z1 * cos(ay)
                val sc = 5.2 * grow / (1 - z2 * 0.18)
                px[n] = rnd(12 + x2 * sc); py[n] = rnd(12 + y1 * sc); n++
            }
            for (i in 0 until 8) for (j in i + 1 until 8) {
                val e = i xor j
                if (e == 1 || e == 2 || e == 4) b.line(px[i], py[i], px[j], py[j], 0.9 * f)
            }
        }
        // the wave swells on the beat and calms till the next, running on in jolts
        Inter.WAVE -> {
            val run = lurch(beat) * 3.5
            val amp = 3 + 3 * k
            for (x in 0 until 25) {
                b.put(x, 12 + rnd(amp * sin(x * 0.42 - run)), f)
                b.put(x, 12 + rnd(amp * sin(x * 0.42 - run + 2.1)), 0.4 * f)
            }
        }
        Inter.UFO, Inter.FLAME -> scene(kind, b, t, d, beat, f)
    }
}

/** Rings running out from the middle, smoothly, three at a time (the flash on a word, as the prototype draws it). */
internal fun ripple(b: Buf, t: Double, d: Double) {
    val f = clamp(min(t / 200, (d - t) / 200), 0.0, 1.0)
    Grid.each { x, y ->
        val dist = hypot(x - 12.0, y - 12.0)
        var v = 0.0
        for (k in 0 until 3) {
            val r = (t * 0.012 + k * 5) % 15
            v = max(v, max(0.0, 1 - abs(dist - r) * 1.2) * (1 - r / 15))
        }
        if (v > 0.1) b.put(x, y, v * f)
    }
}

/** A bright tail running round the rim; one lap in 1.3 s (the toy while the words load). */
internal fun comet(b: Buf, t: Double, f: Double) {
    val n = Grid.RIM.size
    val head = flr(((t / 1300) % 1) * n)
    for (j in 0 until 14) {
        val c = Grid.RIM[(head - j + n) % n]
        b.put(c.x, c.y, (1 - j / 14.0) * f)
    }
}

/** The comet of the pauses: a lap in two beats, in jolts, the tail flaring on the beat. */
private fun beatComet(b: Buf, beat: Double, f: Double) {
    val n = Grid.RIM.size
    val head = flr(((lurch(beat) / 2) % 1) * n)
    val v = 0.7 + 0.3 * kick(beat)
    for (j in 0 until 14) {
        val c = Grid.RIM[(head - j + n) % n]
        b.put(c.x, c.y, (1 - j / 14.0) * v * f)
    }
}
