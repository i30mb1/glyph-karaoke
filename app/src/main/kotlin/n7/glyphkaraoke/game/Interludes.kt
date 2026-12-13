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

/** The interludes, in the order they take turns. */
enum class Inter {
    RIPPLE, VINYL, EQ, WARP, COMET, FIREWORKS, SPIRAL, ECG, RAIN, CUBE, WAVE,
    TENNIS, GLOBE, RADAR, MATRIX, DNA, LAVA, SNAKE, CRADLE, TUNNEL, KALEIDO,

    // Supporter only: animations after the other n7 apps (FamilyInterludes.kt). Not in the prototype.
    FLAME, HOURGLASS, FISH,

    // Scenes that move on the beat (Scenes.kt). Not in the prototype.
    UFO, DANCER, BUNNIES, SPEAKERS, DISCO;

    companion object {
        /** The rotation of the prototype, in its order. */
        val BASIC: List<Inter> = entries.take(21)
        val FAMILY = listOf(FLAME, HOURGLASS, FISH)
        val SCENES = listOf(UFO, DANCER, BUNNIES, SPEAKERS, DISCO)

        /**
         * What takes turns in the pauses: scenes between the prototype's interludes, the family ones for supporters.
         * [open] leaves only the ones the player has opened ([Unlocks]); null is all of them.
         */
        fun pool(scenes: Boolean, supporter: Boolean, open: Set<Inter>? = null): List<Inter> {
            val all = buildList {
                val extra = (if (scenes) SCENES else emptyList()) + (if (supporter) FAMILY else emptyList())
                for (i in 0 until maxOf(BASIC.size, extra.size)) { extra.getOrNull(i)?.let(::add); BASIC.getOrNull(i)?.let(::add) }
            }
            if (open == null) return all
            // never an empty rotation, whatever the set says
            return all.filter { it in open }.ifEmpty { all.filter { it in Unlocks.START } }.ifEmpty { all }
        }
    }
}

private val ECG_Y = intArrayOf(12, 12, 12, 12, 12, 12, 12, 12, 12, 12, 10, 4, 18, 11, 12, 12, 11, 11, 12, 12, 12, 12, 12, 12, 12)

/** How each animation leaves in its last half second (one fade-out for all read as the same ending every time). */
internal val EXIT: Map<Inter, String> = mapOf(
    Inter.RIPPLE to "shrink", Inter.VINYL to "slide", Inter.EQ to "sink", Inter.WARP to "expand", Inter.COMET to "slide",
    Inter.FIREWORKS to "sink", Inter.SPIRAL to "shrink", Inter.ECG to "squash", Inter.RAIN to "sink", Inter.CUBE to "shrink",
    Inter.WAVE to "squash", Inter.TENNIS to "split", Inter.GLOBE to "iris", Inter.RADAR to "sweep", Inter.MATRIX to "sink",
    Inter.DNA to "split", Inter.LAVA to "rise", Inter.SNAKE to "dissolve", Inter.CRADLE to "squash", Inter.TUNNEL to "expand",
    Inter.KALEIDO to "iris",
    // not in the prototype
    Inter.FLAME to "sink", Inter.HOURGLASS to "dissolve", Inter.FISH to "slide",
    Inter.UFO to "rise", Inter.DANCER to "split", Inter.BUNNIES to "sink", Inter.SPEAKERS to "squash", Inter.DISCO to "dissolve",
)

/** Draws [src] leaving [how] into [b]; [q] 0..1 how far it has gone. */
internal fun leave(how: String, src: Buf, b: Buf, q: Double) {
    fun at(x: Int, y: Int): Double = if (x in 0 until 25 && y in 0 until 25) src.a[y * 25 + x].toDouble() else 0.0
    val w = q * q // moves off slowly, then faster
    for (y in 0 until 25) for (x in 0 until 25) {
        val i = y * 25 + x
        if (!Grid.VIS[i]) continue
        val v = when (how) {
            "shrink" -> { val k = 1 - w; if (k > 0.08) at(rnd(12 + (x - 12) / k), rnd(12 + (y - 12) / k)) else 0.0 }
            "expand" -> { val k = 1 + 2 * w; at(rnd(12 + (x - 12) / k), rnd(12 + (y - 12) / k)) * (1 - q) }
            "sink" -> at(x, y - rnd(w * 25))
            "rise" -> at(x, y + rnd(w * 25))
            "slide" -> at(x - rnd(w * 25), y)
            "squash" -> { val k = 1 - w; if (k > 0.08) at(x, rnd(12 + (y - 12) / k)) else 0.0 }
            "split" -> if (x < 12) at(x + rnd(w * 13), y) else if (x > 12) at(x - rnd(w * 13), y) else 0.0
            "iris" -> if (hypot(x - 12.0, y - 12.0) > 13.5 * (1 - w)) 0.0 else at(x, y)
            "sweep" -> if (((atan2(x - 12.0, 12.0 - y) / (2 * PI)) + 1) % 1 < q) 0.0 else at(x, y)
            else -> if (hash(i * 7 + 3) < q) 0.0 else at(x, y)
        }
        if (v > 0) b.put(x, y, v)
    }
}

/**
 * Interludes (in pauses between lines); [d] is the pause length, ms: in for 200 ms, out the animation's own way ([EXIT]) in
 * its last half second. Port of the prototype, cell for cell.
 */
internal fun inter(kind: Inter, b: Buf, t: Double, d: Double, beat: Double = t / 500) {
    val x = min(500.0, d * 0.2)
    if (t <= d - x) { inter0(kind, b, t, d, beat); return }
    val tmp = Buf()
    inter0(kind, tmp, t, d, beat)
    leave(EXIT[kind] ?: "dissolve", tmp, b, (t - (d - x)) / x)
}

private fun inter0(kind: Inter, b: Buf, t: Double, d: Double, beat: Double) {
    val f = clamp(t / 200, 0.0, 1.0)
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
        Inter.EQ -> for (i in 0 until 6) {
            val h = 2 + flr(10 * abs(sin(t * 0.0037 * (1 + i * 0.31) + i * 1.3)) * (0.6 + 0.4 * abs(sin(t * 0.0011 + i))))
            for (k in 0 until h) for (w in 0 until 2) b.put(4 + i * 3 + w, 18 - k, (if (k == h - 1) 1.0 else 0.7) * f)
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
        Inter.TENNIS, Inter.GLOBE, Inter.RADAR, Inter.MATRIX -> { // the pictures of "game", "world", "search" and "code", for a whole pause
            val tmp = Buf()
            pict(when (kind) { Inter.TENNIS -> Pic.GAME; Inter.GLOBE -> Pic.GLOBE; Inter.RADAR -> Pic.RADAR; else -> Pic.CODE }, tmp, t, 1e9)
            for (i in tmp.a.indices) if (tmp.a[i] > 0) b.put(i % Grid.N, i / Grid.N, tmp.a[i] * f)
        }
        Inter.DNA -> for (x in 0 until 25) { // a double helix turns: the strand in front is the brighter one
            val ph = x * 0.45 - t * 0.004
            val sn = sin(ph)
            val z = cos(ph)
            val y1 = 12 + rnd(7 * sn)
            val y2 = 12 - rnd(7 * sn)
            if (x % 3 == 0) for (y in min(y1, y2) + 1 until max(y1, y2)) b.put(x, y, 0.22 * f)
            b.put(x, y1, (0.6 + 0.4 * z) * f); b.put(x, y2, (0.6 - 0.4 * z) * f)
        }
        Inter.LAVA -> Grid.each { x, y -> // three blobs merge and part
            if (abs(x - 12) > 9 || abs(y - 12) > 9) return@each
            var v = 0.0
            for (k in 0 until 3) {
                val cx = 12 + 6 * sin(t * 0.0011 * (k + 1) + k * 2.1)
                val cy = 12 + 6.5 * cos(t * 0.0009 * (k + 1.3) + k)
                val r = 3.4 - k * 0.5
                v += r * r / ((x - cx).pow(2) + (y - cy).pow(2) + 0.5)
            }
            if (v > 1) b.put(x, y, (if (v > 1.5) 0.95 else 0.5) * f)
        }
        Inter.SNAKE -> { // a snake crawls to an apple and eats it; the next one appears
            fun q(u: Double) = rnd(12 + 9 * sin(u * 0.0019)) to rnd(12 + 9 * sin(u * 0.0027 + 1))
            val (ax, ay) = q((floor(t / 2000) + 1) * 2000)
            b.put(ax, ay, (0.65 + 0.35 * sin(t / 110)) * f)
            for (j in 17 downTo 0) { val (x, y) = q(t - j * 45); b.put(x, y, (1 - j / 20.0) * f) }
        }
        Inter.CRADLE -> { // Newton's cradle: the end balls swing in turn
            val sw = sin(t * 0.0055)
            for (x in 4..20) b.put(x, 6, 0.5 * f)
            for (k in 0 until 5) {
                val a = if ((k == 0 && sw < 0) || (k == 4 && sw > 0)) sw * 0.5 else 0.0
                val px = 6 + k * 3
                val bx = rnd(px + 11 * sin(a))
                val by = rnd(6 + 11 * cos(a))
                b.line(px, 6, bx, by, 0.3 * f)
                for (dy in -1..1) for (dx in -1..1) if (dx == 0 || dy == 0) b.put(bx + dx, by + dy, 0.95 * f)
            }
        }
        Inter.TUNNEL -> Grid.each { x, y -> // square frames fly at you, turning
            val dx = x - 12
            val dy = y - 12
            var v = 0.0
            for (k in 0 until 4) {
                val sz = (t * 0.006 + k * 3.5) % 14
                val a = t * 0.0006 + sz * 0.07
                val u = dx * cos(a) + dy * sin(a)
                val w = -dx * sin(a) + dy * cos(a)
                if (abs(max(abs(u), abs(w)) - sz) < 0.55) v = max(v, 0.25 + 0.75 * sz / 14)
            }
            if (v != 0.0) b.put(x, y, v * f)
        }
        Inter.KALEIDO -> Grid.each { x, y -> // a kaleidoscope: eight mirrored sectors
            val ax = abs(x - 12)
            val ay = abs(y - 12)
            val p = min(ax, ay)
            val q = max(ax, ay)
            val v = sin(p * 0.9 + t * 0.003) + sin(q * 0.7 - t * 0.004) + sin((p + q) * 0.5 + t * 0.002)
            if (v > 0.8) b.put(x, y, min(1.0, 0.4 + 0.3 * (v - 0.8)) * f)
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
