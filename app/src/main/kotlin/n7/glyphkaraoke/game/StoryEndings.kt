package n7.glyphkaraoke.game

import kotlin.math.*

/** The payoff is readable on its own when a lyric only has one gap. Follow the actual gap
 * up to 1.7 seconds. In longer breaks the action settles and the lights keep moving. */
internal fun storyEnding(pic: Pic, b: Buf, t: Double, duration: Double) {
    val p = (t / min(duration, 1700.0)).coerceIn(0.0, 1.0)
    val reveal = ((p - .14) / .64).coerceIn(0.0, 1.0)
    val spring = sin(PI * reveal)
    val tick = t / 280
    fun paint(rgb: Int, shape: Mask, level: Double = .77, cut: Mask? = null) =
        b.ink(rgb) { b.shade(shape, level, cut, over = true) }
    fun sparkle(x: Int, y: Int) = b.ink(Ink.WHITE) { b.plus(x, y, .65 + .35 * sin(tick * 2 + x)) }
    when (pic) {
        Pic.SUN -> {
            val a = PI * (.13 + .74 * reveal)
            val x = 12 - 9 * cos(a)
            val y = 12 - 8 * sin(a)
            b.ink(Ink.YELLOW) { b.disc(x, y, 3.2, 1.0) }
            paint(Ink.CREAM, Mask().ellipse(12.0, 17.0, 9.3, 5.2), .73)
            for (i in 0..6) {
                val angle = i * PI / 6
                b.set(12 + rnd(8 * cos(angle)), 17 + rnd(4 * sin(angle)), .1)
            }
            b.ink(Ink.INDIGO) { for (i in 0..7) b.set(12 - rnd(i * cos(a)), 16 + rnd(i * sin(a) / 2), .07) }
            b.line(12, 10, 12, 16, 1.0)
        }
        Pic.FLOWER -> {
            val fill = 19 - rnd(reveal * 7)
            paint(Ink.CREAM, Mask().rect(5, 10, 19, 20).rect(7, 8, 17, 21), .76, Mask().rect(7, 10, 17, 19))
            paint(Ink.AMBER, Mask().rect(7, fill, 17, 19), .87)
            paint(Ink.BROWN, Mask().rect(8, 2, 16, 5).rect(15, 3, 20, 4), .76)
            for (x in 9..15 step 2) b.set(x, 5, .35)
            b.ink(Ink.YELLOW) { b.disc(12.0, 6 + (fill - 6) * ((t / 520) % 1).pow(2), 1.55, .99) }
            sparkle(7, 12)
        }
        Pic.CAR -> {
            val y = 8 - rnd(4 * reveal + 1.6 * spring)
            b.ink(Ink.AMBER) { b.ring(6.0, y + 4.0, 3.8, 1.6, .82); b.ring(18.0, y + 4.0, 3.8, 1.6, .82) }
            val cup = Mask().rect(6, y, 18, y + 4).ellipse(12.0, y + 4.0, 6.0, 5.2)
                .rect(11, y + 8, 13, y + 13).rect(7, y + 13, 17, y + 14)
            paint(Ink.YELLOW, cup, .84, Mask().rect(12, y + 2, 12, y + 6).cells(11, y + 3, 11, y + 6, 13, y + 6))
            sparkle(6, y); sparkle(17, y + 2)
        }
        Pic.HOME -> {
            for (s in -1..1 step 2) {
                val x = 12 + s * 5
                val y = 14 - rnd(3 * reveal) + rnd(2 * s * sin(tick))
                paint(Ink.ROSE, Mask().ellipse(x.toDouble(), y.toDouble(), 4.0, 8.0), .76,
                    Mask().ellipse(x.toDouble(), y + 3.5, 2.8, 3.6))
                b.ink(Ink.CREAM) { b.line(x - 3, y, x + 3, y, .95); b.plus(x, y - 4, .94) }
            }
        }
        Pic.TREE -> {
            val y = rnd(1 + 4 * reveal)
            val tree = Mask().rect(11, 18, 13, 22)
            for (r in 0..12) {
                val w = 1 + r / 2 + r % 4 / 2
                tree.rect(12 - w, 7 + r, 12 + w, 7 + r)
            }
            paint(Ink.GREEN, tree, .56)
            for (i in 0..6) b.ink(Ink.any(i)) { b.set(12 + rnd(sin(2.4 * i) * (2 + i * .6)), 9 + i * 2, .7 + .3 * sin(i + tick * 2)) }
            b.ink(Ink.YELLOW) {
                b.sprite(listOf("...#...", "..###..", "#######", ".#####.", "..###..", ".##.##."), 9, y - 3, 1.0)
            }
        }
        Pic.SNOW -> {
            val shape = Mask().circle(12.0, 6.0, 3.3).ellipse(12.0, 12.0, 3.0, 5.0)
            for (s in -1..1 step 2) {
                shape.seg(12 + s * 2.0, 11.0, 12 + s * 8.0, 15 - 9 * spring, 4.3)
                shape.seg(12.0, 14.0, 12 + s * (2 + 3 * spring), 20.0, 3.6)
            }
            paint(Ink.ICE, shape, .86, Mask().cells(11, 6, 13, 6))
            for (i in 0..7) b.dot(2 + hash(i) * 20, (hash(i + 11) * 25 + t / 175) % 25, .74)
        }
        Pic.SKY -> {
            val y = 3 + rnd(10 * reveal * reveal)
            paint(Ink.LIME, Mask().ellipse(12.0, 24.0, 12.0, 6.0), .62)
            b.ink(Ink.AMBER) { b.disc(12.0, y.toDouble(), 2.5, 1.0) }
            b.line(12, y + 3, 12, y + 6, .93)
            for (s in -1..1 step 2) {
                b.line(12, y + 4, 12 + s * 5, y + 3 - rnd(3 * reveal), 1.0)
                b.line(12, y + 6, 12 + s * 3, y + 9 - rnd(reveal), .92)
                if (reveal == 1.0) sparkle(12 + s * 7, 16)
            }
        }
        Pic.COFFEE -> {
            b.ink(Ink.CREAM) { b.ring(20.0, 12.0, 3.3, 2.0, .86); b.ring(11.0, 12.0, 9.0, 2.2, .92) }
            paint(Ink.BROWN, Mask().circle(11.0, 12.0, 7.8), .37)
            b.ink(Ink.CREAM) {
                for (i in 0..rnd(60 * reveal)) {
                    val a = i * PI / 30
                    b.disc(11 + 5.2 * sin(a).pow(3), 12 - 4.4 * cos(a) + 1.7 * cos(2 * a) + .8 * cos(3 * a), 1.0, 1.0)
                }
            }
            sparkle(5, 6)
        }
        Pic.DOG -> {
            val a = .55 + PI * 2 * reveal
            val dx = cos(a); val dy = sin(a)
            val bone = Mask().seg(12 - 6 * dx, 12 - 6 * dy, 12 + 6 * dx, 12 + 6 * dy, 4.0)
            for (s in -1..1 step 2) for (j in -1..1 step 2)
                bone.circle(12 + s * 7 * dx - j * 2 * dy, 12 + s * 7 * dy + j * 2 * dx, 2.65)
            paint(Ink.CREAM, bone, .87)
            sparkle(5, 5); sparkle(18, 18)
        }
        Pic.MAIL -> {
            val y = 10 - rnd(7 * reveal)
            paint(Ink.CREAM, Mask().rect(6, y, 18, 16), .91)
            for (line in 0..2) for (x in 8..(16 - line)) b.set(x, y + 2 + line * 2, .08)
            paint(Ink.SKY, Mask().rect(3, 12, 21, 20), .68)
            for (i in 0..8) for (s in -1..1 step 2) b.set(12 + s * i, 17 - i / 2, .16)
            b.ink(Ink.RED) { b.disc(12.0, 17.0, 2.1, 1.0) }
        }
        Pic.PHONE -> {
            for (i in 0..1) {
                val x = 3 + 6 * i
                val y = 4 + 9 * i
                val u = rampChapter(p, i * .36)
                val w = 3 + rnd(9 * u)
                paint(if (i == 0) Ink.CYAN else Ink.GREEN, Mask().rect(x, y, x + w, y + 6)
                    .cells(x + 2, y + 7, x + 1, y + 8), .83)
                for (k in 0..2) if (k * 3 + 3 < w) b.set(x + 3 + k * 3, y + 3, .11 + .1 * sin(tick + k))
            }
        }
        Pic.CLOCK -> {
            b.ink(Ink.SILVER) { b.ring(12.0, 12.0, 9.6, 1.6, .76) }
            val n = 3 - floor(reveal * 3).toInt()
            bigText(b, n.toString(), 2, .95)
            for (i in 0..rnd(48 * reveal)) {
                val a = i * PI / 24
                b.ink(Ink.RED) { b.dot(12 + 11.4 * sin(a), 12 - 11.4 * cos(a), .97) }
            }
        }
        Pic.GIFT -> {
            paint(Ink.PINK, Mask().rect(4, 11, 20, 20), .78)
            for (y in 12..19 step 4) for (x in 4..20) b.set(x, y, .22)
            for (x in 7..17 step 5) {
                b.line(x, 6, x, 10, .96)
                if (p < .55 + (x - 7) * .028) b.ink(Ink.AMBER) { b.disc(x + .52 * sin(x + tick * 4), 4.0, 1.5, 1.0) }
                else b.ink(Ink.ICE) { b.soft(x.toDouble(), 5.0, x + 2 * sin(tick), 1.0, .7, .12) }
            }
        }
        Pic.CAMERA -> {
            val y = 7 - rnd(4 * reveal)
            paint(Ink.WHITE, Mask().rect(5, y, 19, y + 17), .85, Mask().rect(7, y + 2, 17, y + 12))
            b.ink(Ink.YELLOW) { b.disc(14.0, y + 5.0, 2.1, reveal) }
            for (x in 7..17) {
                val top = min(12, 7 + abs(x - 10))
                b.ink(Ink.MINT) { b.line(x, y + top, x, y + 12, reveal * .8) }
            }
            sparkle(6, y + 2)
        }
        Pic.PLANE -> {
            for (s in -1..1 step 2) {
                b.ink(Ink.ICE) { b.line(12 + s * 2, 11, 12 + s * 9, 21, .71) }
                for (i in 0..4) {
                    val z = (i + t / 280) % 5
                    b.ink(Ink.AMBER) { b.dot(12 + s * (3 + z * 1.7), 11 + z * 2.1, .9) }
                }
            }
            val y = 4 + rnd(10 * reveal)
            b.ink(Ink.SILVER) { b.disc(12.0, y.toDouble(), 2.5, 1.0) }
            b.line(5, y - 1, 19, y - 1, 1.0); b.line(12, y - 4, 12, y, 1.0)
            for (x in 10..14 step 4) b.line(x, y + 2, x, y + 3, .9)
        }
        Pic.ROCKET -> {
            val y = 10 + rnd(1.3 * sin(tick))
            paint(Ink.MINT, Mask().ellipse(12.0, y - 2.0, 5.8, 5.1), .92, Mask().cells(10, y - 2, 14, y - 2))
            paint(Ink.VIOLET, Mask().ellipse(12.0, y + 2.0, 10.1, 3.0), .72)
            for (x in 6..18 step 3) b.set(x, y + 2, .53 + .46 * sin(x + tick * 2))
            for (s in -1..1 step 2) b.ink(Ink.LIME) {
                b.soft(12 + s * 2.0, y + 5.0, 12 + s * 6.0, 22.0, reveal, .3 * reveal)
            }
        }
        Pic.SMILE -> {
            val face = Mask().circle(12.0, 12.0, 9.7)
            val grin = Mask().rect(7, 9, 8, 11).rect(16, 9, 17, 11)
            for (x in 7..17) grin[x, 15 + rnd((5 - abs(x - 12)) * reveal * .6)] = true
            paint(Ink.YELLOW, face, .78, grin)
            for (x in 6..18 step 12) paint(Ink.ROSE, Mask().ellipse(x.toDouble(), 13.0, 2.3 * reveal + .1, 1.3), .45)
        }
        Pic.LIGHT -> {
            val sign = Mask().rect(3, 6, 21, 18).cut(Mask().rect(5, 8, 19, 16))
            paint(Ink.MAGENTA, sign, .52)
            val dots = sign.m.indices.filter { sign.m[it] }
            for (i in dots.indices step 4) {
                val at = dots[(i + flr(t / 100)) % dots.size]
                b.set(at % 25, at / 25, .98)
            }
            b.ink(Ink.CYAN) { Font.draw(b, "GO", 7, 9, .4 + reveal * .6) }
        }
        Pic.RAINBOW -> {
            val x = 3 + rnd(18 * reveal)
            for (i in 2..x) for (j in 0..5) {
                val y = 12 - rnd(6 * sin((i - 2) * PI / 20))
                b.ink(Ink.any(j)) { b.put(i, y + j, 1.0 - j * .09) }
            }
            val y = 12 - rnd(6 * sin((x - 2) * PI / 20))
            paint(Ink.BROWN, Mask().seg(x.toDouble(), y + 3.0, x - 5.0, y + 11.0, 2.6))
            paint(Ink.CREAM, Mask().circle(x.toDouble(), y + 2.0, 2.3))
        }
        Pic.AUTUMN -> {
            val y = 17 - rnd(reveal * 10)
            paint(Ink.BROWN, Mask().ellipse(12.0, 22.0, 9.4, 4.4), .55)
            b.ink(Ink.LIME) { b.line(12, y, 12, 18, .98) }
            for (s in -1..1 step 2) {
                val yy = y + if (s > 0) 3 else 0
                paint(if (s > 0) Ink.GREEN else Ink.AMBER, Mask().ellipse(12 + s * 4.0, yy.toDouble(), 1 + reveal * 3.2, 2.4))
                b.ink(Ink.CREAM) { b.line(12, yy + 2, 12 + s * 5, yy, 1.0) }
            }
            sparkle(16, 4)
        }
        else -> error("No ending for $pic")
    }
    val tail = ((duration - t) / 150).coerceIn(.5, 1.0).toFloat()
    if (tail < 1f) for (i in b.a.indices) b.a[i] *= tail
}

private fun rampChapter(p: Double, start: Double) = ((p - start) / .4).coerceIn(0.0, 1.0)
