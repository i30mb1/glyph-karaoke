package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/*
 * More looks of the pause animations everybody has from the first day (14.12.2026: a new player has five, and a slow song
 * showed the same five twenty times over). A song deals the looks in turn, like the looks of a picture ([PIC_LOOKS]); each
 * hits on the beat like its first look and leaves the same way ([EXIT]).
 *
 * To add one: raise the count here, a branch in [interLook], a clip in the atlas (AtlasExport: INTER_LOOKS_RU).
 */
internal val INTER_LOOKS: Map<Inter, Int> = mapOf(Inter.RIPPLE to 3, Inter.EQ to 3, Inter.COMET to 2, Inter.RAIN to 2, Inter.WAVE to 3)

/** [kind]'s look [look] (from 1) at [t] ms of a pause of [d] ms; [beat] the beat count, [f] the fade-in. */
internal fun interLook(kind: Inter, look: Int, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when ("${kind.name}$look") {
        "RIPPLE1" -> drops(b, beat, f)
        "RIPPLE2" -> implode(b, beat, f)
        "EQ1" -> mirrorEq(b, beat, f)
        "EQ2" -> ringEq(b, beat, f)
        "COMET1" -> meteors(b, beat, f)
        "RAIN1" -> snow(b, t, d, beat, f)
        "WAVE1" -> string(b, beat, f)
        "WAVE2" -> blob(b, beat, f)
    }
}

/** A drop falls on every beat, each in a new place, and its ring spreads over three beats. */
private fun drops(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    Grid.each { x, y ->
        var v = 0.0
        for (m in n - 2..n) {
            val age = beat - m
            val cx = 6 + hash(m * 17) * 12
            val cy = 6 + hash(m * 23 + 5) * 12
            val dist = hypot(x - cx, y - cy)
            val r = age * 5
            v = max(v, max(0.0, 1 - abs(dist - r) * 1.3) * (1 - age / 3) * 0.9)
            v = max(v, max(0.0, 1 - abs(dist - r + 2.5) * 1.3) * (1 - age / 3) * 0.35)
            if (age < 0.25 && dist < 1.3) v = max(v, 1 - age * 4) // the splash
        }
        if (v > 0.1) b.put(x, y, v * f)
    }
}

/** Rings run in from the rim and meet in the middle on the beat, which flashes. */
private fun implode(b: Buf, beat: Double, f: Double) {
    val ph = phase(beat)
    val k = kick(beat)
    Grid.each { x, y ->
        val dist = hypot(x - 12.0, y - 12.0)
        var v = 0.0
        for (j in 0 until 2) {
            val r = (1 - ph + j) * 7
            if (r <= 13.5) v = max(v, max(0.0, 1 - abs(dist - r) * 1.2) * (0.35 + 0.65 * (1 - r / 14)))
        }
        if (dist < 2.6) v = max(v, k * (1 - dist / 2.6))
        if (dist > 11.6) v = max(v, 0.15)
        if (v > 0.1) b.put(x, y, v * f)
    }
}

/** Thin bars from the middle row up and down at once, like the shape of a voice; they leap on the beat and sink. */
private fun mirrorEq(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    for (i in 0 until 11) {
        val x = 2 + i * 2
        var lim = 0
        while (Grid.vis(x, 12 - lim - 1) && Grid.vis(x, 12 + lim + 1)) lim++
        val mid = 1 - abs(i - 5) / 7.0 // taller in the middle
        val top = 1 + hash(n * 7 + i * 13) * (lim - 1) * mid
        val h = max(1, rnd(1 + (top - 1) * exp(-ph * 2.2)))
        for (j in 0..h) {
            val v = if (j == h) 1.0 else 0.35 + 0.4 * (1 - j.toDouble() / h)
            b.put(x, 12 - j, v * f); b.put(x, 12 + j, v * f)
        }
    }
}

/** Sixteen spokes round a ring leap out on the beat and draw back; the ring turns a notch a beat. */
private fun ringEq(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val k = kick(beat)
    for (j in 0 until 16) {
        val a = j / 16.0 * 2 * PI - PI / 2 + lurch(beat) * PI / 16
        val len = max(1.0, (2 + hash(n * 11 + j * 7) * 6) * exp(-ph * 2.4))
        var r = 4.0
        while (r <= 4 + len) {
            b.put(rnd(12 + r * cos(a)), rnd(12 + r * sin(a)), (if (r > 3 + len) 1.0 else 0.55) * f)
            r += 0.7
        }
    }
    b.plus(12, 12, (0.4 + 0.6 * k) * f)
}

/** A shooting star crosses the sky on every beat, each from its own side and at its own angle; faint stars twinkle. */
private fun meteors(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val k = kick(beat)
    for (i in 0 until 14) {
        val tw = if (hash(n * 13 + i) > 0.75) k else 0.0
        b.put(1 + flr(hash(i * 19) * 23), 1 + flr(hash(i * 31 + 2) * 23), (0.1 + 0.4 * tw) * f)
    }
    for (m in n - 1..n) {
        val age = beat - m
        if (age > 1.6) continue
        var sx = -2 + hash(m * 7) * 14
        val sy = -2 + hash(m * 7 + 1) * 8
        var dx = 1.0
        val dy = 0.45 + hash(m * 7 + 2) * 0.5
        if (hash(m * 7 + 3) > 0.5) { sx = 24 - sx; dx = -1.0 }
        val l = hypot(dx, dy)
        val p = age / 1.1 * 30
        val out = 1 - max(0.0, age - 1.0) / 0.6
        for (j in 0..7) {
            val q = p - j * 0.8
            if (q < 0) break
            b.put(rnd(sx + dx / l * q), rnd(sy + dy / l * q), (1 - j / 8.0) * out * f)
        }
    }
}

/** Snow: flakes drift down, swaying, and gust on every beat; it lies at the bottom a little higher as the pause goes on. */
private fun snow(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    val l = lurch(beat)
    val k = kick(beat)
    for (j in 0 until 30) {
        val sp = 0.7 + hash(j * 3 + 1) * 0.9 // rows a beat
        val y = (hash(j * 3 + 2) * 28 + l * sp) % 28 - 2
        val x = hash(j * 3) * 25 + 1.6 * sin(y * 0.45 + j)
        val big = hash(j * 5 + 7) > 0.7
        val v = (if (big) 0.8 else 0.45) + 0.15 * k
        if (big) b.plus(rnd(x), rnd(y), v * f) else b.put(rnd(x), rnd(y), v * f)
    }
    // a flat drift (along the rim it read as a bowl)
    val lvl = clamp(t / d, 0.0, 1.0)
    for (x in 0 until 25) for (y in 22 - rnd(lvl * 2 + hash(x * 7) * 1.2)..24) b.put(x, y, 0.35 * f)
}

/** A plucked string: it swings up and down, a swing a beat, hardest on the beat; every four beats the next overtone. */
private fun string(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val m = 1 + ((n / 4) % 3 + 3) % 3
    val amp = (2.5 + 5 * kick(beat)) * cos(PI * beat)
    var py = 12
    var gy = 12
    for (x in 0..24) {
        val s = sin(PI * x / 24.0 * m)
        val y = 12 + rnd(amp * s)
        val g = 12 - rnd(amp * 0.6 * s)
        if (x > 0) { b.line(x - 1, gy, x, g, 0.25 * f); b.line(x - 1, py, x, y, f) }
        py = y
        gy = g
    }
}

/** A ring that ripples round its edge, the ripple running on in jolts and swelling on the beat; a calmer ring inside. */
private fun blob(b: Buf, beat: Double, f: Double) {
    val run = lurch(beat) * 1.2
    val k = kick(beat)
    val amp = 1.0 + 1.6 * k
    var px = 0
    var py = 0
    var qx = 0
    var qy = 0
    for (i in 0..72) {
        val a = i / 72.0 * 2 * PI
        val r = 7 + amp * sin(4 * a - run * 2)
        val r2 = 3.5 + 0.8 * k * sin(3 * a + run)
        val x = rnd(12 + r * cos(a))
        val y = rnd(12 + r * sin(a))
        val x2 = rnd(12 + r2 * cos(a))
        val y2 = rnd(12 + r2 * sin(a))
        if (i > 0) { b.line(px, py, x, y, f); b.line(qx, qy, x2, y2, 0.35 * f) }
        px = x; py = y; qx = x2; qy = y2
    }
}
