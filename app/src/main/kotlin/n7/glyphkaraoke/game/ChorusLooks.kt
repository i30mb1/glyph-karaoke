package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Each triplet is also available as ordinary looks, including on a single line with a hint. */
internal val CHORUS_LOOKS = listOf(
    Look(Pic.MOON, 10, "старт* взлет* ракет* launch* rocket* liftoff", ::launchSmall, ::launch),
    Look(Pic.MOON, 11, "космонавт* шлем* орбит* astronaut* visor* orbit*", ::helmetSmall, ::helmet),
    Look(Pic.MOON, 12, "флаг* посадк* высад* flag* landing landed", ::flagSmall, ::flag),
    Look(Pic.SEA, 6, "перископ* ищут ищу periscope* search*", ::scopeSmall, ::scope),
    Look(Pic.SEA, 7, "подлод* подвод* погруж* submarine* dive diving", ::subSmall, ::sub),
    Look(Pic.SEA, 8, "клад сокровищ* сундук* пират* treasure* chest* pirate*", ::chestSmall, ::chest),
    Look(Pic.CAT, 6, "рыб* аквариум* fish* aquarium*", ::bowlSmall, ::bowl),
    Look(Pic.CAT, 7, "лап* брызг* paw* splash*", ::pawSmall, ::paw),
    Look(Pic.CAT, 8, "усат* усы нос носик* пузыр* whisker* nose bubble*", ::whiskersSmall, ::whiskers),
    Look(Pic.NOTE, 10, "микрофон* сцен* вокал* mic microphone* stage vocal*", ::micSmall, ::mic),
    Look(Pic.NOTE, 11, "бас баса басы колонк* сабвуфер* bass speaker* woofer*", ::speakerSmall, ::speaker),
    Look(Pic.NOTE, 12, "наушник* слуша* headphone* listen*", ::phonesSmall, ::phones),
    Look(Pic.CITY, 6, "билет* ярмарк* ticket* fair carnival*", ::ticketSmall, ::ticket),
    Look(Pic.CITY, 7, "колес* аттракцион* парк* wheel* ferris park", ::wheelSmall, ::wheel),
    Look(Pic.CITY, 8, "салют* фейерверк* праздник* fireworks festival*", ::skylineSmall, ::skyline),
    Look(Pic.RAIN, 10, "гроз* гром* туч* шторм* storm* thunder* cloud*", ::stormSmall, ::storm),
    Look(Pic.RAIN, 11, "лягуш* квака* пруд* frog* pond*", ::frogSmall, ::frog),
    Look(Pic.RAIN, 12, "радуг* проясн* rainbow* clearing", ::clearingSmall, ::clearing),
)

private fun ramp(t: Double, from: Int, duration: Int) = ((t - from) / duration).coerceIn(0.0, 1.0)
private fun bounce(t: Double, ms: Int) = sin(t * PI / ms)
private fun Buf.paint(rgb: Int, body: Mask, base: Double = .75, holes: Mask? = null) =
    ink(rgb) { shade(body, base, holes, over = true) }

// The moon. The rocket accelerates off the pad, the crescent crosses the visor, the flag unfolds.
private fun launch(b: Buf, t: Double) {
    val h = ramp(t, 260, 1200)
    val y = 8 - rnd(7 * h * h)
    for (side in -1..1 step 2) {
        val x = 12 + side * 4
        b.paint(Ink.RED, Mask().seg(x.toDouble(), y + 8.0, x + side * 2.0, y + 12.0, 2.6))
        val r = 1.0 + 2.5 * ramp(t, 80, 650)
        b.paint(Ink.SILVER, Mask().circle(12 + side * (3 + h * 5), 22.0, r), .47)
    }
    b.paint(Ink.AMBER, Mask().ellipse(12.0, y + 14.0, 1.8, 2.6 + bounce(t, 95)), .95)
    val fuselage = Mask().rect(9, y + 4, 15, y + 11).rect(10, y + 2, 14, y + 3)
    b.paint(Ink.ICE, fuselage, .8, Mask().circle(12.0, y + 6.0, 2.1))
    b.paint(Ink.RED, Mask().rect(9, y + 3, 15, y + 3).rect(10, y + 2, 14, y + 2).rect(11, y + 1, 13, y + 1).cells(12, y))
    b.ink(Ink.CYAN) { b.disc(12.0, y + 6.0, 1.3, .95) }
}

private fun helmet(b: Buf, t: Double) {
    val y = 11 + rnd(bounce(t, 780))
    b.paint(Ink.SILVER, Mask().rect(6, y + 7, 18, y + 11).rect(1, y - 2, 23, y + 3), .46)
    b.paint(Ink.ICE, Mask().circle(12.0, y.toDouble(), 9.7))
    val glass = Mask().ellipse(12.0, y + .5, 8.1, 6.4)
    b.paint(Ink.INDIGO, glass, .15)
    val x = 16 - rnd(7 * ramp(t, 140, 1150))
    val moon = Mask().circle(x.toDouble(), y.toDouble(), 3.6).cut(Mask().circle(x + 1.8, y - 1.0, 3.1))
    b.paint(Ink.AMBER, moon, .95)
    b.ink(Ink.WHITE) { b.line(6, y, 9, y - 3, .9); b.line(7, y + 1, 8, y, .5) }
    b.ink(Ink.RED) { b.line(10, y + 8, 14, y + 8, .82) }
}

private fun flag(b: Buf, t: Double) {
    b.paint(Ink.SILVER, Mask().circle(12.0, 35.0, 18.0), .54,
        Mask().ellipse(15.0, 21.0, 3.0, 1.1).ellipse(6.0, 20.0, 1.6, .7))
    val top = 2 + rnd(2 * ramp(t, 0, 210))
    b.line(7, top - 1, 7, 19, .98)
    val end = 10 + rnd(10 * ramp(t, 160, 800))
    for (x in 8..end) {
        val y = top + rnd(1.2 * sin((x - 8) * .55 - t / 210) * (x - 8) / 12)
        val v = .7 + .25 * cos(x * .5 - t / 210)
        b.ink(Ink.RED) { b.line(x, y, x, y + 7, v) }
        if (x in 11..15) for (dy in 1..5) if (abs(x - 13) + abs(dy - 3) <= 2) b.set(x, y + dy, .08)
    }
    b.ink(Ink.SKY) { b.plus(4, 11, .65 + .35 * bounce(t, 330)) }
}

// Under the sea. The glass swivels, a searchlight sweeps the seabed, then the lid lifts.
private fun scope(b: Buf, t: Double) {
    val y = 11 - rnd(6 * ramp(t, 0, 580))
    val side = if (t < 920) -1 else 1
    val x = 12 + side * (5 - rnd(4 * (1 - abs(t - 920) / 200).coerceAtLeast(0.0)))
    b.paint(Ink.MINT, Mask().rect(10, y, 14, 17).rect(minOf(12, x), y - 2, maxOf(12, x), y + 2))
    b.paint(Ink.SILVER, Mask().ellipse(x.toDouble(), y.toDouble(), 2.7, 4.1), .88,
        Mask().ellipse(x.toDouble(), y.toDouble(), 1.45, 2.5))
    b.ink(Ink.CYAN) { b.plus(x, y, .72 + .28 * bounce(t, 200)) }
    for (i in 0..1) for (k in 1..23) {
        val r = 17 + 3 * i + rnd(sin(k * .65 + t / 225 + i))
        b.ink(if (i == 0) Ink.CYAN else Ink.BLUE) { b.line(k, r, k, r + 1, .84 - .2 * i) }
    }
}

private fun sub(b: Buf, t: Double) {
    val x = 9 + rnd(5 * ramp(t, 40, 1450))
    val y = 11 + rnd(2 * bounce(t, 1150))
    val beam = y + rnd(3 * bounce(t, 630))
    b.ink(Ink.ICE) { for (i in -3..3) b.soft(x + 6.0, y.toDouble(), 24.0, beam + i.toDouble(), .87, .15) }
    b.paint(Ink.ORANGE, Mask().rect(x - 3, y - 6, x + 1, y - 3).rect(x - 2, y - 8, x + 2, y - 7))
    val holes = Mask()
    for (dx in -3..3 step 3) holes.circle(x + dx.toDouble(), y.toDouble(), 1.1)
    b.paint(Ink.YELLOW, Mask().ellipse(x.toDouble(), y.toDouble(), 7.6, 4.6), .82, holes)
    val blade = 1 + rnd(2 * abs(bounce(t, 160)))
    b.ink(Ink.RED) { b.line(x - 9, y - blade, x - 9, y + blade, .96) }
    b.ink(Ink.CYAN) {
        for (i in 0..2) b.ring(x - 7.0 - i, y - 2.0 - (t / 135 + i * 4) % 12, .95, .85, .83)
    }
}

private fun chest(b: Buf, t: Double) {
    val lift = ramp(t, 290, 680)
    val y = 11 - rnd(6 * lift)
    b.paint(Ink.BROWN, Mask().rect(4, y - 1, 20, y + 2).rect(6, y - 3, 18, y), .65)
    b.ink(Ink.AMBER) { b.line(4, y + 2, 20, y + 2, 1.0) }
    if (lift > 0) {
        b.paint(Ink.YELLOW, Mask().ellipse(12.0, 15.0, 7.5, 1 + 4.5 * lift), .62)
        if (lift > .55) {
            val apex = 13 - rnd(5 * lift)
            b.paint(Ink.CYAN, Mask().rect(11, apex, 13, apex + 3).rect(10, apex + 1, 14, apex + 2), .97)
        }
        b.ink(Ink.WHITE) {
            b.plus(7, 10, lift * (.8 + .2 * bounce(t, 170)))
            b.plus(17, 10, lift * (.8 - .2 * bounce(t, 170)))
        }
    }
    b.paint(Ink.BROWN, Mask().rect(4, 14, 20, 20), .56)
    b.ink(Ink.AMBER) {
        for (x in 6..18 step 12) b.line(x, 14, x, 20, .95)
        b.line(4, 14, 20, 14, 1.0)
    }
    b.paint(Ink.YELLOW, Mask().rect(10, 14, 14, 18), .95, Mask().rect(12, 15, 12, 17))
}

// The fish gets away. Only a bubble sticks to the cat's nose.
private fun bowl(b: Buf, t: Double) {
    val glass = Mask().circle(12.0, 13.0, 9.6).cut(Mask().circle(12.0, 13.0, 8.3))
        .cut(Mask().rect(0, 0, 24, 5)).rect(5, 5, 19, 6).rect(8, 22, 16, 22)
    b.paint(Ink.ICE, glass, .68)
    b.ink(Ink.CYAN) {
        b.line(5, 10, 19, 10, .55)
        b.ring(17.0, 14 - (t / 210) % 6, 1.0, .8, .7)
    }
    val x = 12 + rnd(2 * sin(t / 440 - 1))
    val y = 15 + rnd(bounce(t, 600))
    b.paint(Ink.ORANGE, Mask().ellipse(x.toDouble(), y.toDouble(), 4.1, 2.6), .9, Mask().cells(x + 2, y - 1))
    val fin = 1 + rnd(abs(bounce(t, 210)))
    b.paint(Ink.RED, Mask().rect(x - 5, y - fin, x - 5, y + fin).cells(x - 4, y))
}

private fun paw(b: Buf, t: Double) {
    val h = ramp(t, 80, 650) - ramp(t, 900, 500)
    val y = 7 + rnd(9 * h)
    b.paint(Ink.ORANGE, Mask().rect(9, 0, 15, y).ellipse(12.0, y.toDouble(), 6.2, 5.2), .81,
        Mask().circle(12.0, y - 1.0, 2.2).circle(8.5, y + 1.0, 1.1)
            .circle(12.0, y + 3.0, 1.2).circle(15.5, y + 1.0, 1.1))
    val splash = ramp(t, 520, 800)
    b.ink(Ink.CYAN) {
        for (i in 0..1) {
            val r = 3 + (t / 130 + i * 4) % 8
            for (a in 0..32) b.dot(12 + r * cos(a * PI / 16), 19 + .28 * r * sin(a * PI / 16), 1.1 - r / 22)
        }
        if (splash > 0) for (side in -1..1 step 2) for (i in 0..1) {
            b.disc(12 + side * (5.0 + splash * (5 + i)), 18 - (10 + 3 * i) * sin(PI * splash), 1.3, 1 - splash)
        }
    }
}

private fun whiskers(b: Buf, t: Double) {
    val face = Mask().ellipse(12.0, 13.0, 9.6, 7.7)
    for (i in 0..5) face.rect(5, 3 + i, 5 + i, 4 + i).rect(19 - i, 3 + i, 19, 4 + i)
    val eyes = Mask()
    for (x in 8..16 step 8) {
        val h = if (t in 1040.0..1170.0) 0 else 1
        eyes.rect(x - 1, 11 - h, x, 11 + h)
    }
    b.paint(Ink.ORANGE, face, .78, eyes)
    for (s in -1..1 step 2) for (dy in -1..1) {
        b.line(12 + 6 * s, 15 + dy, 12 + 11 * s, 15 + dy * 2, 1.0)
    }
    b.ink(Ink.ROSE) { b.line(11, 13, 13, 13, 1.0); b.set(12, 14, .3) }
    val puff = ramp(t, 80, 1000)
    val rise = ramp(t, 1140, 550)
    val x = 12 + 6 * rise
    val y = 16 + 2 * puff - 13 * rise
    if (t < 1660) {
        b.paint(Ink.BLUE, Mask().circle(x, y, 1.0 + puff * 2.7), .23)
        b.ink(Ink.CYAN) { b.ring(x, y, 1.0 + puff * 2.7, 1.25, 1.0); b.plus(rnd(x) - 1, rnd(y) - 1, .95) }
    }
}

// Sound travels from the stage through the speaker into the headphones.
private fun mic(b: Buf, t: Double) {
    b.paint(Ink.SILVER, Mask().rect(11, 16, 13, 21).rect(6, 21, 18, 22))
    b.ink(Ink.VIOLET) {
        for (a in 0..32) b.dot(12 + 7 * cos(a * PI / 32), 11 + 6 * sin(a * PI / 32), .95)
        for (x in 5..19 step 14) b.line(x, 8, x, 11, .96)
    }
    val grille = Mask()
    for (y in 5..11 step 2) grille.rect(8, y, 10, y).rect(14, y, 16, y)
    b.paint(Ink.ICE, Mask().rect(8, 5, 16, 11).circle(12.0, 6.0, 4.2).circle(12.0, 10.0, 4.2), .82, grille)
    b.ink(Ink.AMBER) {
        for (s in -1..1 step 2) for (i in -1..1) {
            val length = 1 + rnd(2 * abs(bounce(t + 80 * i, 310)))
            b.line(12 + s * 9, 10 + 3 * i, 12 + s * (9 + length), 10 + 5 * i, .95)
        }
    }
}

private fun speaker(b: Buf, t: Double) {
    val pulse = abs(bounce(t, 390))
    b.paint(Ink.INDIGO, Mask().rect(5, 3, 19, 21), .46, Mask().circle(12.0, 14.0, 6.3))
    b.ink(Ink.CYAN) {
        b.ring(12.0, 6.0, 1.9, 1.2, 1.0)
        b.ring(12.0, 14.0, 4.2 + 1.3 * pulse, 1.5, .76 + .24 * pulse)
    }
    b.ink(Ink.MAGENTA) { b.disc(12.0, 14.0, 1.35 + pulse, 1.0) }
    for (s in -1..1 step 2) for (k in 0..2) {
        val h = rnd((1 + 3 * pulse) * (3 - k) / 3)
        val x = 12 + (9 + k) * s
        b.line(x, 13 - h, x, 13 + h, .55 + pulse * .42)
    }
}

private fun phones(b: Buf, t: Double) {
    val y = 12 + rnd(bounce(t, 430))
    b.paint(Ink.ICE, Mask().circle(12.0, y.toDouble(), 10.6).cut(Mask().circle(12.0, y.toDouble(), 8.1))
        .cut(Mask().rect(0, y + 1, 24, 24)))
    for (x in 4..20 step 16) {
        b.paint(Ink.VIOLET, Mask().rect(x - 2, y, x + 2, y + 7).rect(x - 1, y - 1, x + 1, y + 8), .88)
        b.line(x, y + 1, x, y + 5, 1.0)
    }
    val h = 16 - rnd(3 * abs(bounce(t, 430)))
    b.paint(Ink.PINK, Mask().ellipse(11.0, h.toDouble(), 2.25, 1.7).rect(12, h - 6, 13, h).rect(14, h - 6, 15, h - 5), .95)
}

// An evening at the fair. The ticket is punched, cabins turn but stay upright, fireworks open over the roofs.
private fun ticket(b: Buf, t: Double) {
    val dx = rnd(6 * ramp(t, 0, 420)) - 6
    val slip = Mask().rect(2, 6, 22, 18).cut(Mask().circle(2.0, 12.0, 2.0).circle(22.0, 12.0, 2.0))
    val holes = Mask()
    for (y in 6..18 step 2) holes[15, y] = true
    if (t >= 690) holes.circle(9.0, 12.0, 3.2)
    b.paint(Ink.AMBER, slip.shift(dx, 0), .78, holes.shift(dx, 0))
    for (x in 17..19 step 2) b.set(x + dx, 10, .09)
    for (y in 9..15) b.set(18 + dx, y, .09)
    val punch = ramp(t, 280, 400) - ramp(t, 710, 300)
    if (punch > 0) {
        val y = rnd(punch * 12)
        b.paint(Ink.SILVER, Mask().rect(7, 0, 11, y).circle(9.0, y.toDouble(), 3.1), .46)
    }
    val fall = ramp(t, 710, 900)
    if (fall > 0) b.paint(Ink.YELLOW, Mask().circle(9 + 3 * fall, 12 + 15 * fall * fall, 2.2))
}

private fun wheel(b: Buf, t: Double) {
    b.ink(Ink.SILVER) {
        b.line(12, 11, 6, 22, .89); b.line(12, 11, 18, 22, .89); b.line(7, 22, 17, 22, .79)
        b.ring(12.0, 11.0, 8.6, 1.0, .54)
    }
    for (i in 0..7) {
        val a = i * PI / 4 + t / 1520
        val x = 12 + 8.7 * cos(a)
        val y = 11 + 8.7 * sin(a)
        b.soft(12.0, 11.0, x, y, .25, .6)
        b.ink(Ink.any(i)) {
            b.soft(x - 1.7, y + .5, x + 1.7, y + .5, .99)
            b.soft(x - 1.3, y + 1.5, x + 1.3, y + 1.5, .99)
        }
    }
    b.ink(Ink.YELLOW) { b.disc(12.0, 11.0, 1.85, .95) }
}

private fun skyline(b: Buf, t: Double) {
    for (i in 0..4) {
        val x = 3 + i * 4
        val y = when (i) { 0, 2 -> 16; 1 -> 13; 3 -> 12; else -> 15 }
        b.paint(Ink.INDIGO, Mask().rect(x - 1, y, x + 1, 23), .37)
        b.ink(Ink.AMBER) {
            for (j in y + 1..22 step 2) b.set(x, j, .68 + .3 * bounce(t + 90 * j + 50 * x, 500))
        }
    }
    fun burst(x: Double, y: Double, start: Int, ink: Int) = b.ink(ink) {
        val age = (t - start) / 1000
        if (age in 0.0..1.0) {
            if (age < .3) b.soft(x, 15.0, x, 15 + (y - 15) * age / .3, .18, 1.0)
            else {
                val p = (age - .3) / .7
                val r = 6 * p * (2 - p)
                for (i in 0..9) {
                    val a = PI * i / 5
                    val dx = cos(a) * r
                    val dy = sin(a) * r + 4 * p * p
                    val glow = 1 - p * p
                    b.soft(x + .32 * dx, y + .32 * dy, x + dx, y + dy, .65 * glow, 1.5 * glow)
                    b.disc(x + dx, y + dy, .88, 1.25 * glow)
                }
            }
        }
    }
    burst(8.0, 7.0, 0, Ink.ROSE)
    burst(16.0, 5.0, 510, Ink.CYAN)
    burst(11.0, 8.0, 930, Ink.YELLOW)
}

// A summer shower. Two flashes, a frog hopping to a lily pad, then the rainbow.
private fun storm(b: Buf, t: Double) {
    val flash = (1 - abs(t - 480) / 190).coerceAtLeast(0.0) + (1 - abs(t - 995) / 240).coerceAtLeast(0.0)
    val cloud = Mask().circle(12.0, 6.0, 4.6).circle(6.5, 8.0, 3.7).circle(17.5, 8.0, 3.7).rect(6, 8, 18, 11)
    b.paint(Ink.SKY, cloud, .48 + flash * .38)
    b.ink(Ink.CYAN) {
        for (x in 4..20 step 3) {
            val y = 12 + (t / 60 + x * 2) % 10
            b.soft(x.toDouble(), y, x - 1.0, y + 2.0, .35, .92)
        }
    }
    if (flash > 0) {
        val bolt = Mask().seg(13.0, 10.0, 9.0, 16.0, 2.4).rect(10, 15, 15, 16).seg(15.0, 15.0, 10.0, 22.0, 2.3)
        b.paint(Ink.YELLOW, bolt, .7 + .3 * flash)
    }
}

private fun frog(b: Buf, t: Double) {
    val jump = ramp(t, 100, 800)
    val y = 15 - rnd(7 * sin(PI * jump)) + rnd(1.5 * sin(PI * ramp(t, 900, 420)))
    val x = 8 + rnd(5 * jump)
    b.paint(Ink.GREEN, Mask().ellipse(12.0, 20.0, 9.3, 2.5).cut(Mask().rect(14, 20, 22, 20)), .56)
    for (s in -1..1 step 2) {
        b.paint(Ink.GREEN, Mask().ellipse(x + s * 6.0, y + 2.0, 2.3, 2.8), .67)
    }
    val face = Mask().ellipse(x.toDouble(), y.toDouble(), 6.6, 4.6)
    val mouth = Mask().rect(x - 2, y + 2, x + 2, y + 2).cells(x - 3, y + 1, x + 3, y + 1)
    b.paint(Ink.LIME, face, .84, mouth)
    for (s in -1..1 step 2) {
        val cx = x + s * 4
        b.paint(Ink.WHITE, Mask().circle(cx.toDouble(), y - 4.0, 2.45), .93, Mask().rect(cx, y - 5, cx + 1, y - 4))
        val splash = ramp(t, 820, 660)
        if (splash > 0) b.ink(Ink.CYAN) { b.disc(12 + s * (7.0 + 4 * splash), 19 - 8 * sin(PI * splash), 1.3, 1 - splash) }
    }
}

private fun clearing(b: Buf, t: Double) {
    val y = 17 - rnd(6 * ramp(t, 300, 990))
    val arc = ramp(t, 0, 1150)
    for (k in 0..2) b.ink(Ink.RAINBOW[k * 2]) {
        val r = 11.6 - k * 2
        for (i in 0..rnd(44 * arc)) {
            val a = i * PI / 44
            b.disc(12 - r * cos(a), 15 - r * sin(a), .86, 1.0 - k * .2)
        }
    }
    b.paint(Ink.YELLOW, Mask().circle(12.0, y.toDouble(), 4.0), .98)
    b.paint(Ink.GREEN, Mask().ellipse(5.0, 23.0, 12.0, 8.0), .54)
    b.paint(Ink.MINT, Mask().ellipse(20.0, 24.0, 13.0, 7.6), .84)
}

// Miniatures stay outside the nine central rows reserved for type. Only the moving detail changes.
private fun Buf.stamp(x: Int, y: Int, rgb: Int, vararg rows: String) = ink(rgb) {
    for ((i, row) in rows.withIndex()) for (j in row.indices) if (row[j] == '#') put(x + j, y + i, .9)
}

private fun launchSmall(b: Buf, t: Double) {
    b.stamp(10, 1, Ink.ICE, "..#", ".###", ".#.#", ".###", "##.##")
    b.ink(Ink.AMBER) { b.line(12, 5, 12, 6 + rnd(abs(bounce(t, 175))), 1.0) }
}

private fun helmetSmall(b: Buf, t: Double) {
    b.stamp(8, 1, Ink.SILVER, "..#####", ".#######", "##.....##", "##.....##", ".#.....#", "..#####", "...###")
    b.ink(Ink.YELLOW) { b.dot(12 + 1.7 * bounce(t, 590), 4.0, 1.0) }
}

private fun flagSmall(b: Buf, t: Double) {
    b.line(9, 1, 9, 7, .8)
    for (x in 10..16) {
        val y = 2 + rnd(bounce(t + x * 90, 370))
        b.ink(Ink.RED) { b.line(x, y, x, y + 3, 1.0) }
    }
}

private fun scopeSmall(b: Buf, t: Double) {
    val y = 18 + rnd(bounce(t, 550))
    b.stamp(10, y, Ink.MINT, ".#####", ".#..##", ".#", ".#")
    b.ink(Ink.CYAN) { b.line(6, 22, 18, 22, .58) }
}

private fun subSmall(b: Buf, t: Double) {
    val x = 7 + rnd(2 * bounce(t, 850))
    b.stamp(x, 17, Ink.YELLOW, "....##", "....#", "#.#######", ".##.#.#.##", "#.#######")
    b.ink(Ink.CYAN) { b.dot(x - 1.0, 20 - t / 230 % 3, .92) }
}

private fun chestSmall(b: Buf, t: Double) {
    b.stamp(8, 20, Ink.AMBER, "####.####", "#...#...#", "#########")
    b.ink(Ink.YELLOW) { b.line(8, 18 + rnd(bounce(t, 510)), 16, 18 + rnd(bounce(t, 510)), .9) }
}

private fun bowlSmall(b: Buf, t: Double) {
    b.stamp(7, 17, Ink.CYAN, ".#########", "#.........#", "#.........#", "#.........#", ".#.......#", "..#######")
    b.stamp(10 + rnd(bounce(t, 480)), 18, Ink.ORANGE, "#.##", ".####", "#.##")
}

private fun pawSmall(b: Buf, t: Double) {
    b.stamp(9, 2 + rnd(bounce(t, 420)), Ink.ROSE, "..#.#", "#.....#", "...#", "..###", ".#####")
}

private fun whiskersSmall(b: Buf, t: Double) {
    b.stamp(8, 1, Ink.ORANGE, "#.......#", "#########", "##.###.##", "####.####", ".#######")
    b.ink(Ink.CYAN) { b.ring(12.0, 5.6, .8 + .5 * bounce(t, 380), .9, .99) }
}

private fun micSmall(b: Buf, t: Double) {
    b.stamp(9, 1, Ink.ICE, "..###", "..#.#", "#.###.#", "#.....#", ".#####", "...#", "..###")
    for (s in -1..1 step 2) b.plus(12 + 6 * s, 4, .55 + .44 * bounce(t, 275))
}

private fun speakerSmall(b: Buf, t: Double) {
    b.stamp(9, 17, Ink.VIOLET, "#######", "#.....#", "#.....#", "#.....#", "#.....#", "#.....#", "#######")
    b.ink(Ink.CYAN) { b.ring(12.0, 20.0, 1.35 + .5 * bounce(t, 370), 1.0, 1.0) }
}

private fun phonesSmall(b: Buf, t: Double) {
    b.stamp(8, 1, Ink.VIOLET, "..#####", ".#.....#", "#.......#", "##.....##", "##.....##", "##.....##")
    b.ink(Ink.PINK) { b.dot(12.0, 5 + bounce(t, 420), 1.0) }
}

private fun ticketSmall(b: Buf, t: Double) {
    b.stamp(7, 2, Ink.AMBER, "#######.###", "###########", ".##.###.##", "###########", "#######.###")
    b.ink(Ink.ICE) { b.set(10, 4, .5 + .5 * bounce(t, 460)) }
}

private fun wheelSmall(b: Buf, t: Double) {
    for (i in 0..5) {
        val a = t / 700 + i * PI / 3
        b.ink(Ink.any(i)) { b.soft(12.0, 4.0, 12 + 3 * cos(a), 4 + 3 * sin(a), .28, 1.2) }
    }
}

private fun skylineSmall(b: Buf, t: Double) {
    b.stamp(7, 17, Ink.INDIGO, ".......#", ".##...###", ".##.#.###", "###########", "###########")
    for (x in 8..16 step 2) b.ink(Ink.YELLOW) { b.set(x, 20, .58 + .4 * bounce(t + 120 * x, 540)) }
}

private fun stormSmall(b: Buf, t: Double) {
    b.stamp(7, 1, Ink.SKY, "....###", "..#######", ".#########", "..#######")
    for (x in 9..15 step 3) b.ink(Ink.CYAN) { b.dot(x.toDouble(), 5 + (t / 170 + x * .5) % 2, .92) }
}

private fun frogSmall(b: Buf, t: Double) {
    b.stamp(8, 18 - rnd(abs(bounce(t, 450))), Ink.LIME, ".##...##", "#########", "##.###.##", ".##...##", "#########")
}

private fun clearingSmall(b: Buf, t: Double) {
    for (k in 0..2) b.ink(Ink.RAINBOW[k * 2]) {
        for (i in 0..24) {
            val a = PI * i / 24
            b.dot(12 - (6 - 2 * k) * cos(a), 7 - (6 - 2 * k) * sin(a), .7 + .28 * bounce(t - 24 * i, 530))
        }
    }
}
