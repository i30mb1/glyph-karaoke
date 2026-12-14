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

/** The animations of the pauses without words, in the order they take turns. */
enum class Inter {
    RIPPLE, VINYL, EQ, WARP, COMET, FIREWORKS, SPIRAL, ECG, RAIN, CUBE, WAVE,
    TENNIS, GLOBE, RADAR, MATRIX, DNA, LAVA, SNAKE, CRADLE, TUNNEL, KALEIDO,

    // The app's own, not in the prototype (Scenes.kt).
    UFO, FLAME;

    companion object {
        /** The rotation of the prototype, in its order (the parity tests build songs with it). */
        val BASIC: List<Inter> = entries.take(21)

        /** The app's own animations: they join the rotation in the app. */
        val OWN = listOf(UFO, FLAME)

        /**
         * What takes turns in the pauses: the app's own between the prototype's ([own] false: the prototype's alone).
         * [open] leaves only the ones the player has opened ([Unlocks]); null is all of them.
         */
        fun pool(own: Boolean, open: Set<Inter>? = null): List<Inter> {
            val all = buildList {
                val extra = if (own) OWN else emptyList()
                for (i in 0 until maxOf(BASIC.size, extra.size)) { extra.getOrNull(i)?.let(::add); BASIC.getOrNull(i)?.let(::add) }
            }
            if (open == null) return all
            // never an empty rotation, whatever the set says
            return all.filter { it in open }.ifEmpty { all.filter { it in Unlocks.START } }.ifEmpty { all }
        }
    }
}

/** 0 on the beat, rising to 1 just before the next. */
internal fun phase(beat: Double) = beat - floor(beat)

/** How each animation leaves in its last half second (one fade-out for all read as the same ending every time). */
internal val EXIT: Map<Inter, String> = mapOf(
    Inter.RIPPLE to "shrink", Inter.VINYL to "slide", Inter.EQ to "sink", Inter.WARP to "expand", Inter.COMET to "slide",
    Inter.FIREWORKS to "sink", Inter.SPIRAL to "shrink", Inter.ECG to "squash", Inter.RAIN to "sink", Inter.CUBE to "shrink",
    Inter.WAVE to "squash", Inter.TENNIS to "split", Inter.GLOBE to "iris", Inter.RADAR to "sweep", Inter.MATRIX to "sink",
    Inter.DNA to "split", Inter.LAVA to "rise", Inter.SNAKE to "dissolve", Inter.CRADLE to "squash", Inter.TUNNEL to "expand",
    Inter.KALEIDO to "iris",
    // the app's own
    Inter.UFO to "rise", Inter.FLAME to "sink",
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
 * music is, else 120 BPM). The prototype's first eleven hit on the beat, each in its own way; the shapes come from the
 * prototype, the timing is the app's own (since 14.12.2026). In for 200 ms, out the animation's own way ([EXIT]) in its last
 * half second.
 */
internal fun inter(kind: Inter, b: Buf, t: Double, d: Double, beat: Double = t / 500, look: Int = 0) {
    val x = min(500.0, d * 0.2)
    if (t <= d - x) { inter0(kind, b, t, d, beat, look); return }
    val tmp = Buf()
    inter0(kind, tmp, t, d, beat, look)
    leave(EXIT[kind] ?: "dissolve", tmp, b, (t - (d - x)) / x)
}

private fun inter0(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, look: Int) {
    val f = clamp(t / 200, 0.0, 1.0)
    if (look > 0) { interLook(kind, look, b, t, d, beat, f); return }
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
        Inter.COMET -> orbit(b, beat, f)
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
        Inter.SPIRAL -> galaxy(b, beat, f)
        Inter.ECG -> monitor(b, beat, f)
        Inter.RAIN -> storm(b, beat, f)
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
        // the ten after the prototype's eleven move in jolts, one on every beat, and flash with it
        Inter.TENNIS, Inter.GLOBE, Inter.RADAR, Inter.MATRIX, Inter.DNA, Inter.LAVA, Inter.SNAKE, Inter.CRADLE, Inter.TUNNEL,
        Inter.KALEIDO -> jolted(kind, b, lurch(beat) * 500, f * (0.7 + 0.3 * k))
        Inter.UFO, Inter.FLAME -> scene(kind, b, t, d, beat, f)
    }
}

/**
 * The ten pause animations added after the prototype's eleven, as the prototype draws them at [t] ms: the app feeds them a time
 * that lurches on the beat ([lurch]), so they jolt forward on every beat and ease into the next.
 */
private fun jolted(kind: Inter, b: Buf, t: Double, f: Double) {
    when (kind) {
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
        else -> {}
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

// --- the comet round its sun ----------------------------------------------------------------------------------------------

/**
 * A sun in the middle flares on every beat; a comet goes round it on a long orbit, a lap in four beats, quick as it swings
 * past the sun and slow far out (as comets do), its tail always pointing away from the sun and longest close to it. Faint
 * stars round about, a few of them twinkling on the beat.
 */
private fun orbit(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val n = floor(beat).toInt()
    // the stars
    for (i in 0 until 12) {
        val x = 2 + flr(hash(i * 17) * 21)
        val y = 2 + flr(hash(i * 29 + 5) * 21)
        if (hypot(x - 12.0, y - 12.0) < 5) continue
        val tw = if (hash(n * 13 + i) > 0.7) k else 0.0
        b.put(x, y, (0.12 + 0.5 * tw) * f)
    }
    // the sun: a bright disc and a corona that flares on the beat
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - 12.0)
        if (r < 1.6) b.put(x, y, f)
        else if (r < 2.6 + 0.9 * k) b.put(x, y, (0.35 + 0.45 * k) * (1 - (r - 1.6) / 2.6) * f)
    }
    // the orbit: an ellipse with the sun at a focus, nearest it below, farthest up near the rim; Kepler's equation by Newton
    val a = 8.0
    val e = 0.55
    val m = 2 * PI * lurch(beat) / 4
    var ea = m
    repeat(5) { ea -= (ea - e * sin(ea) - m) / (1 - e * cos(ea)) }
    val px = 12 + a * sqrt(1 - e * e) * sin(ea)
    val py = 12 + a * (cos(ea) - e)
    val dist = hypot(px - 12, py - 12)
    val ux = (px - 12) / dist
    val uy = (py - 12) / dist
    // the tail, away from the sun, longer close to it and on the beat
    val len = 3 + 7 * clamp(1 - dist / 12.4, 0.0, 1.0) + 2 * k
    var j = 1.0
    while (j <= len) {
        val v = (1 - j / (len + 1)) * 0.75
        val spread = j / len * 0.9
        val tx = px + ux * j
        val ty = py + uy * j
        b.put(rnd(tx), rnd(ty), v * f)
        if (j > 2) { b.put(rnd(tx - uy * spread), rnd(ty + ux * spread), v * 0.45 * f); b.put(rnd(tx + uy * spread), rnd(ty - ux * spread), v * 0.45 * f) }
        j += 0.7
    }
    b.plus(rnd(px), rnd(py), f)
}

// --- the galaxy -----------------------------------------------------------------------------------------------------------

/**
 * Two broad arms of light wound round a bright core, turning in jolts, a sixth of a turn a beat; on every beat the core flares
 * and a wave of light runs out along the arms to the rim.
 */
private fun galaxy(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val ph = phase(beat)
    val n = floor(beat).toInt()
    val rot = -lurch(beat) * PI / 3
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - 12.0)
        val a = atan2(y - 12.0, x - 12.0)
        // how far (in cells) this cell is from the middle of the nearest arm
        var d = 99.0
        for (arm in 0 until 2) {
            val da = abs((((a - (arm * PI + r * 0.33 + rot)) % (2 * PI)) + 3 * PI) % (2 * PI) - PI)
            d = min(d, da * max(r, 1.0))
        }
        // arms broad near the core, narrowing out to the rim
        val w = 3.2 + 3.5 * (1 - r / 13)
        val on = exp(-d * d / w)
        val wave = max(0.0, 1 - abs(r - ph * 15) / 2.2) * (1 - ph)
        val star = if (hash(x * 31 + y * 7 + n * 13) > 0.92) 0.45 * k else 0.0
        val v = on * (0.18 + 0.5 * (1 - r / 13) + 0.55 * wave + star)
        if (v > 0.08) b.put(x, y, min(1.0, v) * f)
        if (r < 2.3 + 0.8 * k) b.put(x, y, (0.55 + 0.45 * k) * (1 - r / (3.5 + k)) * f)
    }
}

// --- the heart monitor ----------------------------------------------------------------------------------------------------

private val HEART_S = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")
private val HEART_L = listOf(".###.###.", "#########", "#########", "#########", ".#######.", "..#####..", "...###...", "....#....")

/**
 * A heart beats at the top, lub-dub on every beat; below it the monitor's trace sweeps on, its spike drawn on the beat,
 * the line glowing where it is fresh and fading behind.
 */
private fun monitor(b: Buf, beat: Double, f: Double) {
    val ph = phase(beat)
    // lub (big) on the beat, dub (big again, dimmer) a moment later
    val lub = ph < 0.14
    val dub = ph in 0.24..0.34
    if (lub || dub) b.sprite(HEART_L, 8, 1, (if (lub) 1.0 else 0.7) * f)
    else b.sprite(HEART_S, 9, 2, 0.55 * f)
    val idx = floor(beat * ECG_COLS).toInt()
    val head = ((idx % 25) + 25) % 25
    fun y(i: Int) = 16 + rnd((ECG_BEAT[((i % ECG_COLS) + ECG_COLS) % ECG_COLS] - 12) * 0.8)
    for (j in 1 until 22) {
        val x = (head - j + 25) % 25
        if (x == 24) continue
        b.line(x, y(idx - j), x + 1, y(idx - j + 1), (1 - j / 22.0) * f)
    }
    b.plus(head, y(idx), f)
}

// --- the storm ------------------------------------------------------------------------------------------------------------

private val BOLT_X = intArrayOf(0, 1, -1, 1, 2, 0, -1, 1, 0, -1, 1, 0, 0)

/**
 * A cloud hangs at the top; on every beat a shower leaves it and splashes on the ground a beat later. Every fourth beat
 * lightning: the cloud lights up and a bolt zigzags to the ground.
 */
private fun storm(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val k = kick(beat)
    val flash = if (((n % 4) + 4) % 4 == 0 && ph < 0.3) k else 0.0
    // the cloud: puffs, brighter at their tops, lit by the lightning
    Grid.each { x, y ->
        if (y > 9) return@each
        val c = max(max(3.4 - hypot(x - 8.0, y - 5.5), 4.0 - hypot(x - 12.5, y - 4.0)), max(3.4 - hypot(x - 17.0, y - 5.5), 3.0 - hypot(x - 12.0, y - 7.0)))
        if (c > 0) b.put(x, y, (0.18 + min(0.2, c * 0.08) + 0.7 * flash) * f)
    }
    // the ground
    for (x in 4..20) b.put(x, 21, 0.18 * f)
    // the drops: each beat's shower falls in 0.8 of a beat, then splashes
    for (m in n - 1..n) {
        for (x in 5..19) {
            if (hash(m * 31 + x) < 0.55) continue
            val age = beat - m - hash(m * 17 + x) * 0.3
            if (age < 0) continue
            val fall = age / 0.8
            if (fall < 1) {
                val y = 9 + rnd(fall * 11)
                b.put(x, y, 0.85 * f); b.put(x, y - 1, 0.35 * f)
            } else if (fall < 1.45) {
                val s = (fall - 1) / 0.45
                val v = (1 - s) * 0.6 * f
                b.put(x - 1 - rnd(s), 20 - rnd(s), v); b.put(x + 1 + rnd(s), 20 - rnd(s), v)
            }
        }
    }
    // the bolt
    if (flash > 0.05) {
        var x = 9 + flr(hash(n * 3) * 7)
        for (i in BOLT_X.indices) {
            val y = 9 + i
            x += if (hash(n * 11 + i) > 0.5) BOLT_X[i] else -BOLT_X[i]
            b.put(x, y, flash * f)
        }
    }
}
