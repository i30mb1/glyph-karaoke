package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The interludes, in the order they take turns. */
enum class Inter {
    RIPPLE, VINYL, EQ, WARP, COMET, FIREWORKS, SPIRAL, ECG, RAIN, CUBE, WAVE,

    // Supporter only: animations after the other n7 apps (FamilyInterludes.kt). Not in the prototype.
    FLAME, HOURGLASS, FISH,

    // Scenes that move on the beat (Scenes.kt). Not in the prototype.
    UFO, DANCER, BUNNIES, SPEAKERS, DISCO;

    companion object {
        /** The rotation of the prototype, in its order. */
        val BASIC: List<Inter> = entries.take(11)
        val FAMILY = listOf(FLAME, HOURGLASS, FISH)
        val SCENES = listOf(UFO, DANCER, BUNNIES, SPEAKERS, DISCO)

        /** What takes turns in the pauses: scenes between the prototype's interludes, the family ones for supporters. */
        fun pool(scenes: Boolean, supporter: Boolean): List<Inter> = buildList {
            val extra = (if (scenes) SCENES else emptyList()) + (if (supporter) FAMILY else emptyList())
            for (i in 0 until maxOf(BASIC.size, extra.size)) { extra.getOrNull(i)?.let(::add); BASIC.getOrNull(i)?.let(::add) }
        }
    }
}

private val ECG_Y = intArrayOf(12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 10, 4, 18, 11, 12, 12, 11, 11, 12, 12, 12, 12, 12, 12, 12)

/** Interludes (about every 20 s, in pauses between lines); [d] is the pause length, ms. Port of the prototype, cell for cell. */
internal fun inter(kind: Inter, b: Buf, t: Double, d: Double, beat: Double = t / 500) {
    val f = clamp(min(t / 200, (d - t) / 200), 0.0, 1.0)
    when (kind) {
        Inter.RIPPLE -> Grid.each { x, y ->
            val dist = hypot(x - 12.0, y - 12.0)
            var v = 0.0
            for (k in 0 until 3) {
                val r = (t * 0.012 + k * 5) % 15
                v = max(v, max(0.0, 1 - abs(dist - r) * 1.2) * (1 - r / 15))
            }
            if (v > 0.1) b.put(x, y, v * f)
        }
        Inter.COMET -> comet(b, t, f)
        Inter.EQ -> for (i in 0 until 7) {
            val h = 2 + flr(10 * abs(sin(t * 0.0037 * (1 + i * 0.31) + i * 1.3)) * (0.6 + 0.4 * abs(sin(t * 0.0011 + i))))
            for (k in 0 until h) for (w in 0 until 2) b.put(2 + i * 3 + w, 19 - k, (if (k == h - 1) 1.0 else 0.7) * f)
        }
        Inter.SPIRAL -> Grid.each { x, y ->
            val dist = hypot(x - 12.0, y - 12.0)
            val a = atan2(y - 12.0, x - 12.0)
            if (cos(a * 2 + dist * 0.45 - t * 0.005) > 0.6) b.put(x, y, (0.35 + 0.65 * (1 - dist / 13)) * f)
        }
        Inter.RAIN -> for (x in 1 until 25 step 2) {
            val sp = 14 + hash(x) * 16
            val head = flr((t * sp / 1000 + hash(x + 50) * 34) % 34) - 5
            for (j in 0 until 5) b.put(x, head - j, (1 - j / 5.0) * f)
        }
        Inter.VINYL -> {
            val rot = t * 0.006
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val a = atan2(y - 12.0, x - 12.0)
                if (dist > 11.6 || dist < 1) return@each
                if (dist <= 3.6) { b.put(x, y, 0.8 * f); return@each }
                var v = if (flr(dist) % 2 != 0) 0.22 else 0.1
                val da = abs((((a - rot) % (2 * PI)) + 3 * PI) % (2 * PI) - PI)
                if (da < 0.22) v = 0.75 else if (da > PI - 0.15) v = 0.4
                b.put(x, y, v * f)
            }
        }
        Inter.WARP -> for (k in 0 until 36) {
            val th = hash(k) * 2 * PI
            val sp = 0.006 + hash(k + 7) * 0.01
            val r = (t * sp + hash(k + 3) * 13) % 13
            val v = clamp(r / 11, 0.15, 1.0) * f
            b.put(rnd(12 + r * cos(th)), rnd(12 + r * sin(th)), v)
            if (r > 5) b.put(rnd(12 + (r - 1.2) * cos(th)), rnd(12 + (r - 1.2) * sin(th)), v * 0.45)
        }
        Inter.FIREWORKS -> for (k in 0 until 3) {
            val p = (t + k * 470) % 1400
            val x0 = 6 + k * 6
            val top = 6 + (k % 2) * 3
            if (p < 500) {
                val y = rnd(24 - (24 - top) * p / 500)
                b.put(x0, y, f); b.put(x0, y + 1, 0.5 * f); b.put(x0, y + 2, 0.2 * f)
            } else {
                val q = (p - 500) / 900
                val r = q * 8
                val fall = rnd(q * q * 4)
                for (j in 0 until 10) {
                    val a = j / 10.0 * 2 * PI
                    b.put(rnd(x0 + r * cos(a)), rnd(top + r * sin(a)) + fall, (1 - q) * f)
                }
            }
        }
        Inter.ECG -> {
            val head = flr(t * 0.03) % 25
            for (j in 1 until 25) {
                val x = (head - j + 25) % 25
                if (x == 24) continue
                b.line(x, ECG_Y[x], x + 1, ECG_Y[x + 1], (1 - j / 25.0) * f)
            }
            b.put(head, ECG_Y[head], f)
        }
        Inter.CUBE -> {
            val ax = t * 0.0011
            val ay = t * 0.0017
            val px = IntArray(8)
            val py = IntArray(8)
            var n = 0
            for (cx in intArrayOf(-1, 1)) for (cy in intArrayOf(-1, 1)) for (cz in intArrayOf(-1, 1)) {
                val y1 = cy * cos(ax) - cz * sin(ax)
                val z1 = cy * sin(ax) + cz * cos(ax)
                val x2 = cx * cos(ay) + z1 * sin(ay)
                val z2 = -cx * sin(ay) + z1 * cos(ay)
                val sc = 5.2 / (1 - z2 * 0.18)
                px[n] = rnd(12 + x2 * sc); py[n] = rnd(12 + y1 * sc); n++
            }
            for (i in 0 until 8) for (j in i + 1 until 8) {
                val e = i xor j
                if (e == 1 || e == 2 || e == 4) b.line(px[i], py[i], px[j], py[j], 0.9 * f)
            }
        }
        Inter.FLAME, Inter.HOURGLASS, Inter.FISH -> familyInter(kind, b, t, d, f)
        Inter.UFO, Inter.DANCER, Inter.BUNNIES, Inter.SPEAKERS, Inter.DISCO -> scene(kind, b, t, d, beat, f)
        Inter.WAVE -> for (x in 0 until 25) {
            b.put(x, 12 + rnd(5 * sin(x * 0.42 - t * 0.007)), f)
            b.put(x, 12 + rnd(5 * sin(x * 0.42 - t * 0.007 + 2.1)), 0.4 * f)
        }
    }
}

/** A bright tail running round the rim; one lap in 1.3 s. */
internal fun comet(b: Buf, t: Double, f: Double) {
    val n = Grid.RIM.size
    val head = flr(((t / 1300) % 1) * n)
    for (j in 0 until 14) {
        val c = Grid.RIM[(head - j + n) % n]
        b.put(c.x, c.y, (1 - j / 14.0) * f)
    }
}
