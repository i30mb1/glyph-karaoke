package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The pause animations a new player has from the first day, and their looks, redrawn with a little story each (14.12.2026: the
 * owner found the plain rings and bars poor). Soft like the others (PauseArt.kt): positions between cells, so things glide.
 */

/** Darkens a cell (an eye, a button, the hole) unless it is off the matrix. */
private fun Buf.cut(x: Int, y: Int) { if (x in 0 until Grid.N && y in 0 until Grid.N) a[y * Grid.N + x] = 0f }

/** Fills cells by a signed distance (negative inside, in cells): soft at the edge; [v] gives each cell's light. */
private inline fun Buf.shape(x0: Int, x1: Int, y0: Int, y1: Int, sd: (Int, Int) -> Double, v: (Int, Int) -> Double) {
    for (y in max(0, y0)..min(Grid.N - 1, y1)) for (x in max(0, x0)..min(Grid.N - 1, x1)) {
        val c = clamp(0.5 - sd(x, y), 0.0, 1.0)
        if (c > 0) put(x, y, v(x, y) * c)
    }
}

/** An ellipse outline of dots, [near] the share of light on its near (lower) half. */
private fun Buf.oval(cx: Double, cy: Double, rx: Double, ry: Double, v: Double, near: Double = 1.0, far: Double = 0.6) {
    val n = max(12, (rx * 7).toInt())
    for (i in 0 until n) {
        val a = i * 2 * PI / n
        dot(cx + rx * cos(a), cy + ry * sin(a), v * (if (sin(a) > 0) near else far))
    }
}

// --- circles: a drop falls into a pond ------------------------------------------------------------------------------------

/**
 * A pond seen at a slant: a drop falls on every beat, splashes a crown of droplets and a little jet jumps back up; its rings
 * spread over three beats, and a lily pad bobs as they pass under it.
 */
internal fun pond(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val cx = 12.0
    val sy = 15.5
    val squash = 0.42
    var bob = 0.0
    for (m in n - 1..n) {
        val age = beat - m
        val r = 1.0 + age * 5.5
        val fade = 1 - age / 2
        b.oval(cx, sy, r, r * squash, fade * f, 1.0, 0.55)
        bob += exp(-(r - 7.5) * (r - 7.5) / 2) * fade
    }
    // the lily pad, a notch cut out of it
    val py = 18.2 - 0.7 * bob
    b.pen = Ink.GREEN
    b.shape(1, 10, 15, 21, { x, y -> (hypot((x - 4.5) / 2.6, (y - py) / 1.1) - 1) * 1.1 }) { x, y -> if (x >= 5 && y < py - 0.3) 0.0 else 0.5 * f }
    b.pen = Ink.ICE
    // the drop falls the last third of a beat, faster and faster
    if (ph > 0.62) {
        val q = (ph - 0.62) / 0.38
        val y = 1 + (sy - 1) * q * q
        b.disc(cx, y, 0.6, f); b.dot(cx, y - 1.4, 0.4 * f)
    }
    // on the beat: a crown of droplets thrown out and falling back, then a jet jumps up in the middle and drops
    if (ph < 0.3) {
        for (j in 0 until 6) {
            val dir = if (j % 2 == 0) -1 else 1
            val sp = 4.0 + (j / 2) * 2.5
            val x = cx + dir * sp * ph * 1.6
            val y = sy - (ph * 16 - ph * ph * 50) * (1 - j / 2 * 0.25)
            if (y <= sy) b.dot(x, y, (1 - ph / 0.3) * 0.8 * f)
        }
    }
    if (ph in 0.12..0.5) {
        val q = (ph - 0.12) / 0.38
        val h = 5.5 * sin(PI * q)
        b.soft(cx, sy, cx, sy - h, 0.35 * f, 0.9 * f)
    }
    b.dot(cx, sy, 0.5 * kick(beat) * f)
}

// --- circles, look 2: a fish in the pond ----------------------------------------------------------------------------------

/** A pond from above: a fish swims round it, darting on the beat; a drop lands somewhere new on every beat and rings out. */
internal fun fishPond(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    for (m in n - 2..n) {
        val age = beat - m
        b.pen = Ink.BLUE
        val cx = 5 + hash(m * 17) * 14
        val cy = 5 + hash(m * 23 + 5) * 14
        val fade = 1 - age / 3
        b.ring(cx, cy, age * 4.2, 0.8, 0.45 * fade * f)
        if (age > 0.3) b.ring(cx, cy, age * 4.2 - 1.8, 0.6, 0.15 * fade * f)
        if (age < 0.2) b.disc(cx, cy, 0.8, (1 - age * 5) * f)
    }
    // the fish: a lap in eight beats, a dart on every beat, the tail swishing
    val a = glide(beat) * PI / 4
    val swish = sin(beat * 2 * PI * 2) * (0.3 + 0.7 * kick(beat))
    b.pen = Ink.ORANGE
    for (s in 0..6) {
        val back = a - s * 0.16
        val r = 6.5 + swish * s * 0.12 * sin(s * 0.9)
        val x = 12 + r * cos(back)
        val y = 12 + r * sin(back)
        val w = if (s in 0..3) 1.0 else 0.75 - (s - 4) * 0.1
        b.dot(x, y, w * f)
        // the body is two dots wide in the middle
        if (s in 1..3) b.dot(x - 0.9 * cos(back), y - 0.9 * sin(back), 0.85 * f)
    }
    // the tail fin, forked, swinging
    val ta = a - 7 * 0.16
    val tx = 12 + 6.5 * cos(ta)
    val ty = 12 + 6.5 * sin(ta)
    b.pen = Ink.AMBER
    for (side in intArrayOf(-1, 1)) {
        val fa = ta - PI / 2 + side * 0.7 + swish * 0.5
        b.soft(tx, ty, tx + 1.8 * cos(fa), ty + 1.8 * sin(fa), 0.6 * f, 0.3 * f)
    }
}

// --- circles, look 3: a black hole ----------------------------------------------------------------------------------------

/**
 * A black hole: specks of matter spiral in from the rim, rushing on the beat, onto a bright ring round a dark middle; on the
 * beat the ring flares and two jets shoot out up and down.
 */
internal fun blackHole(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val ph = phase(beat)
    val run = glide(beat)
    for (j in 0 until 18) {
        val life = (run * 0.22 + hash(j * 3)) % 1.0
        val r = 3.4 + 9.2 * (1 - life) * (1 - life)
        val a = hash(j * 7 + 1) * 2 * PI + life * 6
        b.pen = if (j % 3 == 0) Ink.SKY else if (j % 3 == 1) Ink.VIOLET else Ink.MAGENTA
        b.dot(12 + r * cos(a), 12 + r * 0.5 * sin(a), (0.12 + 0.35 * life) * f)
    }
    // a faint ring sinks in once a beat
    b.pen = Ink.VIOLET
    b.oval(12.0, 12.0, 6.0 + 6.0 * (1 - ph), (6.0 + 6.0 * (1 - ph)) * 0.5, 0.18 * f)
    // the far side of the glowing ring, then the hole over it, then the near side over the hole
    b.pen = Ink.AMBER
    val glow = 0.55 + 0.45 * k
    for (i in 0 until 40) {
        val a = i * 2 * PI / 40
        if (sin(a) < 0) b.dot(12 + 6.2 * cos(a), 12 + 2.6 * sin(a), glow * (0.75 + 0.25 * -cos(a)) * f)
    }
    for (y in 7..17) for (x in 7..17) if (hypot(x - 12.0, y - 12.0) < 3.6) b.cut(x, y)
    b.pen = Ink.YELLOW
    b.ring(12.0, 12.0, 3.6, 0.6, 0.4 * f) // the light bent round the hole
    for (y in 7..17) for (x in 7..17) if (hypot(x - 12.0, y - 12.0) < 3.0) b.cut(x, y)
    b.pen = Ink.AMBER
    for (i in 0 until 40) {
        val a = i * 2 * PI / 40
        if (sin(a) >= 0) b.dot(12 + 6.2 * cos(a), 12 + 2.6 * sin(a), glow * (0.75 + 0.25 * -cos(a)) * f)
    }
    // the jets
    if (ph < 0.55) {
        b.pen = Ink.CYAN
        val len = 1 + 14 * ph
        val v = (1 - ph / 0.55) * f
        b.soft(12.0, 8.0, 12.0, 8.0 - len, v, 0.0)
        b.soft(12.0, 16.0, 12.0, 16.0 + len, v, 0.0)
    }
}

// --- equalizer, look 2: a voice recorder ----------------------------------------------------------------------------------

/**
 * A voice being recorded: bars come out of the playhead in the middle and scroll left, two a beat, loud on the beat and quiet
 * between, a breath every eight beats; the recording light blinks on the beat; on the right, the empty line still to come.
 */
internal fun recorder(b: Buf, beat: Double, f: Double) {
    val pos = beat * 2
    val now = floor(pos).toInt()
    val head = 12.0
    fun height(i: Int): Double {
        val loud = if (i % 2 == 0) 3.5 + hash(i * 7) * 4.5 else 1.2 + hash(i * 7) * 2.5
        val breath = if (((i % 16) + 16) % 16 >= 14) 0.25 else 1.0
        return loud * breath
    }
    b.pen = Ink.CYAN
    for (i in now - 7..now) {
        val x = head - (pos - i) * 2
        if (x < -1) continue
        val grow = if (i == now) min(1.0, (pos - i) * 3) else 1.0
        val h = max(0.4, height(i) * grow)
        val v = (0.4 + 0.6 * (1 - (pos - i) / 8)) * f
        b.soft(x, 12 - h, x, 12 + h, v)
    }
    b.pen = Ink.SILVER
    for (x in 13..24) b.put(x, 12, 0.16 * f)
    // the playhead, a knob on top
    b.soft(head, 3.0, head, 21.0, 0.28 * f)
    b.disc(head, 3.0, 0.7, 0.6 * f)
    b.pen = Ink.RED
    b.disc(19.0, 5.0, 0.9, (0.35 + 0.65 * kick(beat)) * f)
}

// --- equalizer, look 3: a loudspeaker -------------------------------------------------------------------------------------

/**
 * A loudspeaker from the front: the cone kicks out on the beat (harder every fourth) and settles, its dust cap lighting up, the
 * surround stretching; a puff of air leaves it to the rim. Four screws hold the frame.
 */
internal fun speaker(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val hard = if (((n % 4) + 4) % 4 == 0) 1.0 else 0.6
    val k = kick(beat) * hard
    val s = 1 + 0.14 * k
    b.pen = Ink.SILVER
    b.ring(12.0, 12.0, 11.2, 0.8, 0.22 * f)
    for (q in 0 until 4) { val a = PI / 4 + q * PI / 2; b.disc(12 + 9.6 * cos(a), 12 + 9.6 * sin(a), 0.5, 0.45 * f) }
    // the cone, lit from the upper left, with its folds
    b.pen = Ink.AMBER
    b.shape(2, 22, 2, 22, { x, y -> hypot(x - 12.0, y - 12.0) - 7.6 * s }) { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val r = hypot(dx, dy)
        val lit = if (r < 0.1) 0.0 else -(dx * 0.5 + dy * 0.87) / r
        (0.16 + 0.08 * lit + 0.12 * k * (1 - r / 8)) * f
    }
    b.ring(12.0, 12.0, 5.2 * s, 0.6, (0.25 + 0.2 * k) * f)
    b.pen = Ink.SILVER
    b.ring(12.0, 12.0, 8.3 * s, 1.2, (0.45 + 0.3 * k) * f) // the surround
    b.pen = Ink.RED
    b.disc(12.0, 12.0, 2.5 * s, (0.5 + 0.5 * k) * f) // the dust cap
    b.dot(11.0, 11.0, (0.7 + 0.3 * k) * f)
    b.pen = Ink.CYAN
    if (ph < 0.45) b.ring(12.0, 12.0, 9.0 + ph * 8, 0.8, (1 - ph / 0.45) * 0.6 * hard * f)
}

// --- comet, look 2: shooting stars over a hill ----------------------------------------------------------------------------

/**
 * A night over a hill with a lit tent on it: a shooting star crosses the sky on every beat, each from its own side; every
 * fourth is a big one that bursts at the end. Faint stars twinkle, the tent's lamp flickers.
 */
internal fun nightSky(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val k = kick(beat)
    fun hill(x: Int) = 18.5 + ((x - 9) / 13.0).let { it * it } * 4.0
    b.pen = Ink.ICE
    for (i in 0 until 16) {
        val x = 2 + flr(hash(i * 19) * 21)
        val y = 2 + flr(hash(i * 31 + 2) * 13)
        if (y >= hill(x) - 1) continue
        val tw = if (hash(n * 13 + i) > 0.75) k else 0.0
        b.put(x, y, (0.12 + 0.45 * tw) * f)
    }
    b.pen = Ink.GREEN
    for (x in 0 until 25) {
        val top = hill(x)
        for (y in rnd(top)..24) b.put(x, y, (if (y == rnd(top)) 0.3 else 0.12) * f)
    }
    // the tent, lit from within
    b.pen = Ink.ORANGE
    val lamp = 0.6 + 0.12 * sin(beat * 7.3) + 0.08 * sin(beat * 13.1)
    b.shape(6, 12, 14, 19, { x, y -> max(abs(x - 9.0) - (y - 14.6) * 0.8, y - 18.4) }) { x, y -> (if (x == 9 && y >= 17) 1.0 else lamp) * f }
    for (m in n - 1..n) {
        val age = beat - m
        val big = ((m % 4) + 4) % 4 == 0
        val life = if (big) 1.0 else 0.7
        if (age > life + 0.35) continue
        b.pen = if (big) Ink.YELLOW else Ink.SKY
        val right = hash(m * 7 + 3) > 0.5
        val sx = if (right) 21 - hash(m * 7) * 8 else 3 + hash(m * 7) * 8
        val sy = 1 + hash(m * 7 + 1) * 4
        val dx = if (right) -1.0 else 1.0
        val dy = 0.35 + hash(m * 7 + 2) * 0.35
        val l = hypot(dx, dy)
        val q = min(age, life) / life
        val dist = q * (if (big) 15.0 else 13.0)
        val hx = sx + dx / l * dist
        val hy = sy + dy / l * dist
        val out = if (age > life) 1 - (age - life) / 0.35 else 1.0
        val tail = (if (big) 7.0 else 5.0) * min(1.0, q * 3)
        if (age <= life) {
            b.soft(hx, hy, hx - dx / l * tail, hy - dy / l * tail, (if (big) 1.0 else 0.8) * f, 0.0)
            b.ink(Ink.WHITE) { b.dot(hx, hy, f) }
        }
        if (big && age > life) {
            val e = (age - life) / 0.35
            for (j in 0 until 8) { val a = j * PI / 4; b.dot(hx + cos(a) * e * 3, hy + sin(a) * e * 3, out * 0.8 * f) }
            b.dot(hx, hy, out * f)
        }
    }
}

// --- rain, look 2: snow and a snowman -------------------------------------------------------------------------------------

/**
 * Snow falls on a snowman, swaying, with a gust on every beat; the gust lifts his hat a little and he waves his arm. The drift
 * at his feet grows as the pause goes on; now and then he blinks.
 */
internal fun snowman(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val k = kick(beat)
    val l = glide(beat)
    b.pen = Ink.ICE
    for (j in 0 until 14) {
        val sp = 0.7 + hash(j * 3 + 1) * 0.8
        val y = (hash(j * 3 + 2) * 28 + l * sp) % 28 - 2
        val x = (hash(j * 3) * 25 + 1.4 * sin(y * 0.45 + j) + l * 0.6) % 25
        b.dot(x, y, (if (hash(j * 5 + 7) > 0.7) 0.55 else 0.28) * f)
    }
    fun ball(cx: Double, cy: Double, r: Double) = b.shape(rnd(cx - r - 1), rnd(cx + r + 1), rnd(cy - r - 1), rnd(cy + r + 1), { x, y -> hypot(x - cx, y - cy) - r }) { x, y ->
        val dx = x - cx
        val dy = y - cy
        val rr = max(0.1, hypot(dx, dy))
        (0.62 + 0.25 * -(dx * 0.5 + dy * 0.87) / rr * min(1.0, rr / r)) * f
    }
    b.pen = Ink.WHITE
    ball(12.0, 18.4, 3.7)
    ball(12.0, 12.6, 2.6)
    // eyes and buttons, cut dark; a blink every eighth beat
    val blink = ((n % 8) + 8) % 8 == 7 && phase(beat) > 0.6
    if (!blink) { b.cut(11, 12); b.cut(13, 12) } else { b.cut(11, 12); b.cut(12, 12); b.cut(13, 12) }
    b.cut(12, 17); b.cut(12, 19)
    b.pen = Ink.ORANGE
    b.put(14, 13, 0.95 * f); b.put(15, 13, 0.55 * f) // the carrot
    // the hat hops on the gust
    b.pen = Ink.RED
    val hop = 0.9 * k
    b.soft(8.8, 10.0 - hop, 15.2, 10.0 - hop, 0.32 * f)
    for (y in 0..2) b.soft(10.0, 9.0 - y - hop, 14.0, 9.0 - y - hop, 0.3 * f)
    // the arms: twigs, the right one waving
    b.pen = Ink.BROWN
    b.soft(8.6, 17.0, 5.0, 14.6, 0.5 * f)
    val wa = -0.6 - 0.7 * k
    b.soft(15.4, 17.0, 15.4 + 4.2 * cos(wa), 17.0 + 4.2 * sin(wa), 0.5 * f)
    b.pen = Ink.ICE
    val lvl = clamp(t / d, 0.0, 1.0)
    for (x in 0 until 25) for (y in 22 - rnd(lvl * 1.5 + hash(x * 7) * 1.0)..24) b.put(x, y, 0.25 * f)
}

// --- wave, look 2: a guitar string ----------------------------------------------------------------------------------------

/**
 * A guitar string between its two posts: a pick comes down, drags the string and lets it go on the beat; the string shakes
 * and quiets, its blur drawn faint round it; every four beats it is plucked at another spot, for another overtone.
 */
internal fun guitar(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val m = 1 + ((n / 4) % 3 + 3) % 3
    val px = 1 + 22.0 / (2 * m)
    b.pen = Ink.BROWN
    for (y in 10..14) if (y != 12) { b.put(1, y, 0.45 * f); b.put(23, y, 0.45 * f) }
    fun shape(x: Double) = sin(PI * (x - 1) / 22 * m)
    b.pen = Ink.AMBER
    val amp = 4.0 * exp(-ph * 2.6) * (if (ph > 0.72) 0.0 else 1.0)
    if (ph > 0.72) {
        // dragged by the pick: two straight pieces
        val py = 12 + 4 * ease((ph - 0.72) / 0.28)
        b.soft(1.0, 12.0, px, py, 0.9 * f); b.soft(px, py, 23.0, 12.0, 0.9 * f)
    } else {
        val now = cos(ph * 2 * PI * 3)
        var prev = 12.0
        for (x in 1..23) {
            val s = shape(x.toDouble())
            val y = 12 + amp * now * s
            if (x > 1) b.soft(x - 1.0, prev, x.toDouble(), y, 0.9 * f)
            prev = y
            if (amp > 0.5) { b.dot(x.toDouble(), 12 + amp * s, 0.18 * f); b.dot(x.toDouble(), 12 - amp * s, 0.18 * f) }
        }
    }
    // the pick: comes down, drags, goes on through and fades
    val pick = when {
        ph >= 0.45 && ph < 0.72 -> 3 + 9 * ease((ph - 0.45) / 0.27) to clamp((ph - 0.45) / 0.1, 0.0, 1.0)
        ph >= 0.72 -> 12 + 4 * ease((ph - 0.72) / 0.28) to 1.0
        ph < 0.25 -> 16 + 5 * (ph / 0.25) to 1 - ph / 0.25
        else -> 0.0 to 0.0
    }
    if (pick.second > 0) {
        val (y, v) = pick
        b.pen = Ink.MAGENTA
        val c = v * 0.8 * f
        b.soft(px - 2.0, y - 3.6, px + 2.0, y - 3.6, c)
        b.soft(px - 1.0, y - 2.6, px + 1.0, y - 2.6, c)
        b.soft(px - 2.0, y - 3.6, px, y - 0.6, c); b.soft(px + 2.0, y - 3.6, px, y - 0.6, c)
    }
}

// --- wave, look 3: a jelly that jumps -------------------------------------------------------------------------------------

/**
 * A jelly with two eyes jumps on the beat: it squashes as it lands, stretches as it leaves the floor, wobbles in the air; its
 * shadow on the floor shrinks while it is up. It blinks every fourth landing.
 */
internal fun jelly(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val air = clamp((ph - 0.2) / 0.8, 0.0, 1.0)
    val hgt = 6.0 * 4 * air * (1 - air)
    val sq = if (ph < 0.2) 0.32 * sin(PI * ph / 0.2) else -0.16 * abs(cos(PI * air)) * (if (air > 0) 1.0 else 0.0)
    val w = 6.2 * (1 + sq)
    val h = 6.6 * (1 - sq)
    val floorY = 20.5
    val bottom = floorY - hgt
    val wob = 0.07 * sin(beat * 2 * PI * 2) * (1 - air * 0.5)
    // its shadow
    val sw = w * (1 - hgt / 12)
    b.pen = Ink.SILVER
    b.shape(0, 24, 20, 22, { x, y -> (hypot((x - 12.0) / max(1.0, sw), (y - 21.0) / 0.7) - 1) * max(1.0, sw) }) { _, _ -> 0.16 * f }
    b.pen = Ink.LIME
    b.shape(2, 22, rnd(bottom - h - 1), rnd(bottom + 1), { x, y ->
        val v = (bottom - y) / h
        val vc = clamp(v, 0.0, 1.0)
        val prof = sqrt(1 - vc * vc) * (1 + wob * sin(v * 6))
        max(max(abs(x - 12.0) - w * prof, (v - 1) * h), -v * h)
    }) { x, y ->
        val u = (x - 12.0) / w
        val v = (bottom - y) / h
        (0.55 + 0.3 * clamp(-u * 0.6 + v * 0.8, -0.6, 1.0)) * f
    }
    b.pen = Ink.WHITE
    b.dot(12 - w * 0.45, bottom - h * 0.7, 0.95 * f)
    val ey = rnd(bottom - h * 0.45)
    val blink = ((n % 4) + 4) % 4 == 0 && ph < 0.2
    for (ex in intArrayOf(10, 14)) {
        b.cut(ex, ey)
        if (!blink && sq < 0.15) b.cut(ex, ey - 1)
    }
}
