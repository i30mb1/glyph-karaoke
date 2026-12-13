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

// A port of the prototype's drawing pieces (docs/design/lyrics/engine.js), cell for cell: PicturesParityTest checks it.

private val HEART5 = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val NOTE5 = listOf(".##", ".#.", ".#.", "##.", "##.")
private val FLAKE3 = listOf("#.#", ".#.", "#.#")
private val EYE3 = listOf(".#.", "#.#", ".#.")
private val PHONE3 = listOf("###", "#.#", "#.#", "#.#", "###")
private val BIRD_UP = listOf("#...#", ".#.#.", "..#..")
private val BIRD_DOWN = listOf("..#..", ".#.#.", "#...#")
private val SKULL5 = listOf(".###.", "#.#.#", "#####", ".#.#.")
private val CROWN5 = listOf("#.#.#", "#####", "#####")
private val BOLT3 = listOf("..#", ".#.", "###", ".#.", "#..")
private val FLOWER3 = listOf("#.#", "###", ".#.")
private val HOME5 = listOf("..#..", ".###.", "#####", "#.#.#", "#####")
private val COIN3 = listOf(".#.", "#.#", ".#.")

/** Small decorations in the empty caps above and below the word. */
internal fun deco(pic: Pic, b: Buf, t: Double) {
    when (pic) {
        Pic.HEART -> for ((x, ph) in listOf(3 to 0, 10 to 470, 17 to 930)) {
            b.sprite(HEART5, x, 24 - flr(((t + ph) % 1400) / 1400 * 9), 0.65)
        }
        Pic.STAR -> listOf(6 to 4, 18 to 3, 12 to 2, 5 to 19, 19 to 20, 12 to 22).forEachIndexed { i, (x, y) ->
            b.plus(x, y, max(0.0, sin(t / 260 + i * 1.7)))
        }
        Pic.SUN -> for (c in Grid.RIM) {
            if ((c.y < 8 || c.y > 16) && (((c.angle / (2 * PI)) * 8 + t / 600) % 1 + 1) % 1 < 0.35) b.put(c.x, c.y, 0.75)
        }
        Pic.MOON -> {
            Grid.each { x, y -> if (y < 8 && hypot(x - 12.0, y - 4.0) <= 3.6 && hypot(x - 13.6, y - 3.2) > 3.0) b.put(x, y, 0.8) }
            b.plus(5, 6, 0.5 + 0.5 * sin(t / 400)); b.plus(19, 5, 0.5 + 0.5 * sin(t / 400 + 2))
        }
        Pic.FIRE -> for (x in 0 until 25) {
            val h = 3 + 2.5 * (0.5 + 0.5 * sin(x * 0.8 + t * 0.012)) + 2 * hash(x * 7 + floor(t / 90))
            var k = 0
            while (k <= h) {
                val y = 24 - k
                if (y < 17) break
                b.put(x, y, (1 - k / (h + 1)) * 0.85)
                k++
            }
        }
        Pic.RAIN -> intArrayOf(3, 6, 9, 12, 15, 18, 21).forEachIndexed { i, x ->
            val y = flr((t * (18 + i * 1.3) / 1000 + hash(i) * 30) % 30) - 3
            b.put(x, y, 0.65); b.put(x, y - 1, 0.3)
        }
        Pic.SEA -> for (x in 0 until 25) {
            b.put(x, 19 + rnd(1.3 * sin(x * 0.5 - t * 0.006)), 0.7)
            b.put(x, 22 + rnd(sin(x * 0.45 - t * 0.005 + 1.5)), 0.4)
        }
        Pic.LIGHT -> for (k in -2..2) {
            val v = 0.45 + 0.3 * sin(t / 160 + k)
            b.line(12 + k * 2, 6, 12 + k * 4, 1, v); b.line(12 + k * 2, 18, 12 + k * 4, 23, v)
        }
        Pic.EYES -> {
            val blink = (t % 1300) > 1150
            val look = rnd(sin(t / 300))
            for (cx in intArrayOf(9, 15)) {
                if (blink) { for (x in cx - 1..cx + 1) b.put(x, 4, 0.7); continue }
                b.sprite(EYE3, cx - 1, 3, 0.6); b.put(cx + look, 4, 0.95)
            }
        }
        Pic.PHONE -> {
            val j = flr(t / 45) % 2
            b.sprite(PHONE3, 11 + j, 18, 0.75)
            if (flr(t / 150) % 2 != 0) for (y in 19..21) { b.put(8 + j, y, 0.5); b.put(16 + j, y, 0.5) }
        }
        Pic.CLOCK -> {
            Grid.each { x, y -> val d = hypot(x - 12.0, y - 20.5); if (y >= 17 && d >= 2.6 && d <= 3.4) b.put(x, y, 0.55) }
            val a = t * 0.008
            b.line(12, 20, rnd(12 + 2 * cos(a)), rnd(20 + 2 * sin(a)), 0.85)
        }
        Pic.CAR -> {
            for (x in 0 until 25) if ((x + flr(t / 35)) % 5 < 3) b.put(x, 20, 0.6)
            for (x in 0 until 25) b.put(x, 23, 0.3)
        }
        Pic.SKY -> for ((y, ph) in listOf(2 to 0, 5 to 900)) {
            val x = -5 + flr(((t + ph) * 0.012) % 32)
            val up = flr((t + ph) / 160) % 2
            b.sprite(if (up != 0) BIRD_UP else BIRD_DOWN, x, y, 0.7)
        }
        Pic.SKULL -> b.sprite(SKULL5, 10, 19, 0.7)
        Pic.CROWN -> {
            b.sprite(CROWN5, 10, 4, 0.85)
            b.put(10 + 2 * (flr(t / 200) % 3), 3, 1.0)
        }
        Pic.BOLT -> if (hash(floor(t / 70)) > 0.25) b.sprite(BOLT3, 11, 1, 0.85)
        Pic.SMILE -> {}
        Pic.FLOWER -> intArrayOf(4, 11, 18).forEachIndexed { i, x ->
            b.sprite(FLOWER3, x, 19 + (if (sin(t / 250 + i * 2) > 0.6) 1 else 0), 0.75)
            b.put(x + 1, 22, 0.5); b.put(x + 1, 23, 0.5)
        }
        Pic.HOME -> b.sprite(HOME5, 10, 2, 0.7)
        Pic.SNOW -> intArrayOf(3, 8, 13, 18, 21).forEachIndexed { i, x ->
            val y = flr((t * 7 / 1000 + hash(i + 20) * 30) % 30) - 3
            b.sprite(FLAKE3, x - 1 + rnd(sin(t / 500 + i)), y, 0.6)
        }
        Pic.NOTE -> for ((x, ph) in listOf(4 to 0, 11 to 300, 18 to 600)) {
            val hop = rnd(1.5 * abs(sin((t + ph) / 230)))
            b.sprite(NOTE5, x, 19 - hop, 0.7); b.sprite(NOTE5, x + 1, 1 + hop, 0.5)
        }
        Pic.MONEY -> intArrayOf(4, 9, 15, 20).forEachIndexed { i, x ->
            val y = flr((t * 12 / 1000 + hash(i + 9) * 30) % 30) - 3
            b.sprite(COIN3, x - 1, y, 0.6)
        }
        Pic.BOOM, Pic.BLOOD -> {} // no decoration in the prototype
    }
}

private val STAR_PTS = Array(10) { i ->
    val r = if (i % 2 != 0) 4.4 else 11.0
    val a = -PI / 2 + i * PI / 5
    doubleArrayOf(12 + r * cos(a), 12.6 + r * sin(a))
}
private val BOLT_PTS = arrayOf(
    doubleArrayOf(15.0, 0.0), doubleArrayOf(7.0, 13.0), doubleArrayOf(12.0, 13.0), doubleArrayOf(9.0, 25.0),
    doubleArrayOf(19.0, 9.0), doubleArrayOf(13.0, 9.0), doubleArrayOf(17.0, 0.0),
)
private val CROWN_TIPS = arrayOf(5 to 7, 12 to 4, 19 to 7)

/** A full-matrix picture in the pause after an accent word that ends a line; [d] is the pause length, ms. */
internal fun pict(pic: Pic, b: Buf, t: Double, d: Double) {
    val fade = clamp(min(t / 80, (d - t) / 150), 0.0, 1.0)
    fun dim(v: Double) = v * (0.5 + 0.5 * fade)
    when (pic) {
        Pic.HEART -> {
            val m = t % 700
            val big = m < 160 || (m > 260 && m < 380)
            val s = if (big) 7.4 else 6.4
            Grid.each { x, y ->
                val px = (x - 12) / s
                val py = -(y - 12.75) / s
                if ((px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0) b.put(x, y, dim(0.95))
            }
        }
        Pic.STAR -> Grid.each { x, y -> if (inPoly(x.toDouble(), y.toDouble(), STAR_PTS)) b.put(x, y, dim(0.95)) }
        Pic.SUN -> {
            val rot = floor(t / 120) * (PI / 24)
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                if (dist <= 4.6) { b.put(x, y, dim(1.0)); return@each }
                if (dist >= 6.5 && dist <= 10.5) {
                    val a = atan2(y - 12.0, x - 12.0) - rot
                    val m = ((a % (PI / 4)) + PI / 4) % (PI / 4)
                    if (min(m, PI / 4 - m) * dist < 0.8) b.put(x, y, dim(0.8))
                }
            }
        }
        Pic.MOON -> {
            Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= 9.5 && hypot(x - 16.5, y - 8.5) > 8) b.put(x, y, dim(0.9)) }
            b.plus(17, 15, dim(0.5 + 0.5 * sin(t / 220))); b.plus(20, 9, dim(0.5 + 0.5 * sin(t / 220 + 2)))
        }
        Pic.FIRE -> {
            val cx = 12 + rnd(1.2 * sin(t * 0.006))
            Grid.each { x, y ->
                val yn = (24 - y) / 22.0
                val hw = 8.5 * max(0.0, 1 - yn).pow(0.8) * (0.85 + 0.15 * sin(t * 0.02 + y))
                val dx = abs(x - cx - yn * 2 * sin(t * 0.005 + yn * 3))
                if (dx > hw) return@each
                if (yn > 0.6 && hash(x + y * 25 + floor(t / 70) * 625) > 0.7) return@each
                b.put(x, y, dim(0.35 + 0.65 * (1 - dx / (hw + 0.01)) * (1 - yn * 0.5)))
            }
        }
        Pic.RAIN -> {
            Grid.each { x, y ->
                if (y <= 8 && (hypot(x - 8.0, y - 6.0) <= 3.5 || hypot(x - 13.0, y - 4.5) <= 4.2 || hypot(x - 17.5, y - 6.5) <= 3)) {
                    b.put(x, y, dim(0.75))
                }
            }
            for (i in 0 until 8) {
                val x = 5 + i * 2 + (i % 2)
                val y = 10 + flr((t * 22 / 1000 + hash(i) * 14) % 14)
                b.put(x, y, dim(0.9)); b.put(x, y - 1, dim(0.4))
            }
        }
        Pic.SEA -> {
            Grid.each { x, y ->
                val s = 13 + rnd(2 * sin(x * 0.4 - t * 0.006))
                if (y == s) b.put(x, y, dim(1.0)) else if (y > s) b.put(x, y, dim(0.3))
            }
            val bob = rnd(sin(t * 0.006))
            for (r in 0 until 6) for (k in 0..r) b.put(12 + k, 5 + r + bob, dim(0.95))
            for (k in 9..16) b.put(k, 11 + bob, dim(0.8))
        }
        Pic.BOOM -> {
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val r1 = t * 0.024
                val r2 = t * 0.024 - 5
                val v = max(0.0, 1 - abs(dist - r1) * 1.2) * (1 - r1 / 20) + (if (r2 > 0) max(0.0, 1 - abs(dist - r2) * 1.2) * 0.6 else 0.0)
                if (v > 0.15) b.put(x, y, dim(v))
            }
            for (i in 0 until 12) {
                val a = i / 12.0 * 2 * PI + hash(i) * 0.4
                val r = t * (0.012 + hash(i + 3) * 0.008)
                b.put(rnd(12 + r * cos(a)), rnd(12 + r * sin(a)), dim(0.9))
            }
        }
        Pic.MONEY -> {
            val rx = 8.5 * abs(cos(t * 0.006)) + 0.6
            Grid.each { x, y ->
                val e = ((x - 12) / rx).pow(2) + ((y - 12) / 9.5).pow(2)
                if (e <= 1 && e >= 0.62) b.put(x, y, dim(0.9))
            }
            if (rx > 6.5) Font.draw(b, "\$", 10, 9, dim(1.0))
        }
        Pic.SNOW -> {
            val rot = floor(t / 300) * (PI / 12)
            for (k in 0 until 6) {
                val a = rot + k * PI / 3
                val ex = rnd(12 + 10.5 * cos(a))
                val ey = rnd(12 + 10.5 * sin(a))
                val mx = rnd(12 + 6 * cos(a))
                val my = rnd(12 + 6 * sin(a))
                b.line(12, 12, ex, ey, dim(0.95))
                for (s in intArrayOf(-1, 1)) {
                    val ba = a + s * PI / 3
                    b.line(mx, my, rnd(mx + 3 * cos(ba)), rnd(my + 3 * sin(ba)), dim(0.8))
                }
            }
        }
        Pic.NOTE -> {
            val bob = rnd(1.5 * sin(t / 160))
            Grid.each { x, y ->
                val yy = y - bob
                fun head(cx: Int, cy: Int) = ((x - cx) / 3.2).pow(2) + ((yy - cy) / 2.4).pow(2) <= 1
                val beamY = 4 + rnd((x - 9) * -0.2)
                if (head(7, 18) || head(17, 16) || ((x == 9 || x == 10) && yy >= 5 && yy <= 18) ||
                    ((x == 19 || x == 20) && yy >= 3 && yy <= 16) || (x >= 9 && x <= 20 && yy >= beamY && yy <= beamY + 2)
                ) b.put(x, y, dim(0.95))
            }
        }
        Pic.LIGHT -> {
            // two flashes only (photosensitivity: never more than 3 flashes a second), then turning rays
            if (t < 110 || (t >= 330 && t < 440)) { Grid.each { x, y -> b.put(x, y, dim(0.85)) }; return }
            val rot = floor(t / 90) * (PI / 36)
            for (k in 0 until 12) {
                val a = rot + k * PI / 6
                b.line(rnd(12 + 4 * cos(a)), rnd(12 + 4 * sin(a)), rnd(12 + 11 * cos(a)), rnd(12 + 11 * sin(a)), dim(if (k % 2 != 0) 0.5 else 0.9))
            }
            Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= 2.5) b.put(x, y, dim(1.0)) }
        }
        Pic.EYES -> {
            val blink = (t % 1100) > 960
            val look = rnd(1.6 * sin(t * 0.005))
            for (cx in intArrayOf(7, 17)) {
                if (blink) { for (x in cx - 4..cx + 4) b.put(x, 12, dim(0.9)); continue }
                Grid.each { x, y ->
                    val e = ((x - cx) / 4.6).pow(2) + ((y - 12) / 3.4).pow(2)
                    if (e <= 1 && e >= 0.45) b.put(x, y, dim(0.85))
                    if (abs(x - cx - look) <= 1 && abs(y - 12) <= 1) b.put(x, y, dim(1.0))
                }
            }
        }
        Pic.PHONE -> {
            val j = flr(t / 40) % 2
            Grid.each { x, y ->
                val px = x - j
                if (px >= 8 && px <= 16 && y >= 4 && y <= 20 && (px == 8 || px == 16 || y == 4 || y == 20)) b.put(x, y, dim(0.9))
                if (px >= 11 && px <= 13 && y == 18) b.put(x, y, dim(0.6))
            }
            if (flr(t / 160) % 2 != 0) for (y in 9..15) {
                b.put(5 + j, y, dim(0.6)); b.put(19 + j, y, dim(0.6))
                if (y >= 10 && y <= 14) { b.put(3 + j, y, dim(0.35)); b.put(21 + j, y, dim(0.35)) }
            }
        }
        Pic.CLOCK -> {
            Grid.each { x, y -> val dist = hypot(x - 12.0, y - 12.0); if (dist >= 9.6 && dist <= 10.6) b.put(x, y, dim(0.6)) }
            for (k in 0 until 12) {
                val a = k * PI / 6
                b.put(rnd(12 + 8.3 * cos(a)), rnd(12 + 8.3 * sin(a)), dim(if (k % 3 != 0) 0.35 else 0.8))
            }
            val am = t * 0.012 - PI / 2
            val ah = t * 0.0015 - PI / 2
            b.line(12, 12, rnd(12 + 8 * cos(am)), rnd(12 + 8 * sin(am)), dim(1.0))
            b.line(12, 12, rnd(12 + 5 * cos(ah)), rnd(12 + 5 * sin(ah)), dim(0.9))
        }
        Pic.CAR -> {
            b.line(1, 24, 10, 8, dim(0.8)); b.line(23, 24, 14, 8, dim(0.8))
            for (x in 2..22) b.put(x, 7, dim(0.25))
            for (k in 0 until 4) {
                val p = (t * 0.0013 + k / 4.0) % 1
                val y = rnd(8 + 16 * p * p)
                val len = 1 + rnd(3 * p)
                for (j in 0 until len) b.put(12, y + j, dim(0.5 + 0.5 * p))
            }
        }
        Pic.SKY -> {
            Grid.each { x, y ->
                if (hypot(x - 5 - (t * 0.004) % 4, y - 18.0) <= 2.4 || hypot(x - 18.0, y - 5.0) <= 2.2) b.put(x, y, dim(0.3))
            }
            val bx = rnd(3 + 18 * clamp(t / d, 0.0, 1.0))
            val wy = if (flr(t / 170) % 2 != 0) 7 else 15
            b.line(bx - 6, wy, bx - 1, 12, dim(0.95)); b.line(bx + 1, 12, bx + 6, wy, dim(0.95))
            b.put(bx, 12, dim(1.0)); b.put(bx, 11, dim(1.0)); b.put(bx - 1, 12, dim(1.0)); b.put(bx + 1, 12, dim(1.0))
        }
        Pic.SKULL -> {
            val jaw = flr(t / 130) % 2
            Grid.each { x, y ->
                val jy = y - jaw
                val jw = x >= 8 && x <= 16 && jy >= 16 && jy <= 20
                var on = (hypot(x - 12.0, y - 10.0) <= 7.6 && y <= 15) || jw
                if (hypot(x - 9.0, y - 10.0) <= 1.9 || hypot(x - 15.0, y - 10.0) <= 1.9) on = false
                if ((x == 12 && y == 13) || (y == 14 && x >= 11 && x <= 13)) on = false
                if (jw && (x == 10 || x == 12 || x == 14) && jy >= 18) on = false
                if (on) b.put(x, y, dim(0.9))
            }
        }
        Pic.CROWN -> {
            Grid.each { x, y ->
                val band = x >= 4 && x <= 20 && y >= 16 && y <= 20 && !(y == 18 && (x == 8 || x == 12 || x == 16))
                var spike = false
                for ((tx, ty) in CROWN_TIPS) {
                    if (y >= ty && y < 16 && abs(x - tx) <= (y - ty).toDouble() / (16 - ty) * 4 + 0.5) spike = true
                }
                if (band || spike) b.put(x, y, dim(0.9))
            }
            val tip = CROWN_TIPS[flr(t / 250) % 3]
            b.plus(tip.first, tip.second - 2, dim(1.0))
        }
        Pic.BOLT -> {
            if (t >= 150 && t < 230) Grid.each { x, y -> b.put(x, y, dim(0.45)) }
            val fl = if (t > 230 && hash(floor(t / 60)) < 0.3) 0.55 else 1.0
            Grid.each { x, y -> if (y <= t / 150 * 25 && inPoly(x + 0.5, y + 0.5, BOLT_PTS)) b.put(x, y, dim(0.95 * fl)) }
        }
        Pic.SMILE -> {
            val m = t % 1300
            val wink = m > 800 && m < 1050
            Grid.each { x, y ->
                val dist = hypot(x - 12.0, y - 12.0)
                val mouth = hypot(x - 12.0, y - 11.0)
                var on = dist >= 10 && dist <= 11
                if (y >= 7 && y <= 10 && (x == 8 || x == 9)) on = true
                if (!wink && y >= 7 && y <= 10 && (x == 15 || x == 16)) on = true
                if (wink && y == 9 && x >= 14 && x <= 17) on = true
                if (y >= 14 && mouth >= 5.4 && mouth <= 6.5) on = true
                if (on) b.put(x, y, dim(0.9))
            }
        }
        Pic.FLOWER -> {
            val g = clamp(t / 450, 0.3, 1.0)
            val rot = floor(t / 200) * 0.1
            b.line(12, 24, 12, 14, dim(0.6)); b.line(12, 20, 15, 18, dim(0.5)); b.line(12, 21, 9, 19, dim(0.5))
            Grid.each { x, y ->
                var on = false
                for (k in 0 until 6) {
                    val a = rot + k * PI / 3
                    if (hypot(x - 12 - 5 * g * cos(a), y - 8 - 5 * g * sin(a)) <= 1.7 * g + 0.3) on = true
                }
                val c = hypot(x - 12.0, y - 8.0)
                if (c <= 1.6) b.put(x, y, dim(1.0)) else if (on && c > 2.2) b.put(x, y, dim(0.8))
            }
        }
        Pic.HOME -> {
            val lit = flr(t / 400) % 2 != 0
            Grid.each { x, y ->
                val wall = x >= 6 && x <= 18 && y >= 12 && y <= 21 && (x == 6 || x == 18 || y == 21)
                val roof = y >= 4 && y <= 11 && abs(abs(x - 12) - (y - 4) * 8 / 7.0) <= 0.6
                val eave = y == 11 && x >= 4 && x <= 20
                val chim = (x == 16 || x == 17) && y >= 5 && y <= 8
                if (wall || roof || eave || chim) b.put(x, y, dim(0.9))
                if (x >= 11 && x <= 13 && y >= 16 && y <= 20) b.put(x, y, dim(0.4))
                if (y >= 14 && y <= 15 && ((lit && (x == 8 || x == 9)) || (!lit && (x == 15 || x == 16)))) b.put(x, y, dim(1.0))
            }
        }
        Pic.BLOOD -> {
            val dy = min(0, flr(t / 20) - 10)
            Grid.each { x, y ->
                val yy = y - dy
                if (hypot(x - 12.0, yy - 15.0) <= 6 || (yy >= 3 && yy <= 15 && abs(x - 12) <= (yy - 3) / 12.0 * 6)) b.put(x, y, dim(0.9))
            }
        }
    }
}

/** Even-odd point-in-polygon test. */
private fun inPoly(x: Double, y: Double, p: Array<DoubleArray>): Boolean {
    var c = false
    var j = p.size - 1
    for (i in p.indices) {
        if ((p[i][1] > y) != (p[j][1] > y) && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) c = !c
        j = i
    }
    return c
}
