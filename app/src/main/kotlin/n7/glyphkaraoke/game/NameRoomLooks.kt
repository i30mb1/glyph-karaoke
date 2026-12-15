package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** More looks of names and rooms (15.12.2026: what still came back on the owner's songs). */
internal val NAME_ROOM_LOOKS: List<Look> = listOf(
    Look(Pic.NAME, 2, "паспорт* документ* виз* границ* фамили* passport border stranger", ::passportS, ::passport),
    Look(Pic.NAME, 3, "солдат* войн* арми* цепочк* шее soldier war army chain neck", ::dogTagS, ::dogTag),
    Look(Pic.NAME, 4, "кофе кофейн* стакан* утр* coffee morning cup", ::nameCupS, ::nameCup),
    Look(Pic.NAME, 5, "печат* бумаг* подпис* письм* stamp paper sign sealed", ::stamperS, ::stamper),
    Look(Pic.NAME, 6, "сцен* театр* афиш* слав* неон* stage fame famous theatre lights", ::marqueeS, ::marquee),
    Look(Pic.NAME, 7, "тату* кож* набит* плеч* tattoo skin arm ink", ::tattooS, ::tattoo),
    Look(Pic.NAME, 8, "дерев* ножом школ* лес лесу вместе tree carved knife forever", ::carvedS, ::carved),
    Look(Pic.NAME, 9, "аэропорт* встреч* жду ждет ждёт самолет* airport waiting arrive plane", ::arrivalsS, ::arrivals),
    Look(Pic.ROOM, 2, "кресл* сижу сидит сидим бабушк* старый chair sit rocking old", ::rockerS, ::rocker),
    Look(Pic.ROOM, 3, "жар* лето летом душно потол* hot heat summer ceiling", ::ceilingFanS, ::ceilingFan),
    Look(Pic.ROOM, 4, "краск* покра* ремонт* обо* paint painted color colour", ::paintRollerS, ::paintRoller),
    Look(Pic.ROOM, 5, "пол полу пыль пыли чист* уборк* floor dust clean", ::vacuumS, ::vacuum),
    Look(Pic.ROOM, 6, "плать* вещ* шкаф* одежд* dress clothes closet wear", ::wardrobeS, ::wardrobe),
    Look(Pic.ROOM, 7, "двер* вошла вошел вошёл войди открой порог* door open enter walked", ::doorwayS, ::doorway),
    Look(Pic.ROOM, 8, "бал балу люстр* дворц* роскош* зал зале chandelier ballroom palace", ::chandelierS, ::chandelier),
    Look(Pic.ROOM, 9, "детств* игруш* кукл* маленьк* doll toy little childhood", ::dollHouseS, ::dollHouse),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wave(t: Double, ms: Double) = sin(t / ms * 2 * PI)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }

/** [m] in front of what is there, a dark edge round it. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** An even patch of light, [v] everywhere. */
private fun Buf.flat(m: Mask, rgb: Int, v: Double) = ink(rgb) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, v) }

/** The cells of a thing standing at [cx],[cy] turned by [a]: u across it, v down it. */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

private fun rows(rows: List<String>, x0: Int, y0: Int, ch: Char = '#'): Mask {
    val m = Mask()
    for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == ch) m[x0 + k, y0 + r] = true
    return m
}

private val ABC = mapOf(
    'A' to listOf(".#.", "#.#", "###", "#.#", "#.#"), 'E' to listOf("###", "#..", "##.", "#..", "###"),
    'I' to listOf("#", "#", "#", "#", "#"), 'L' to listOf("#..", "#..", "#..", "#..", "###"),
    'O' to listOf("###", "#.#", "#.#", "#.#", "###"), 'S' to listOf("###", "#..", "###", "..#", "###"),
    'Z' to listOf("###", "..#", ".#.", "#..", "###"), 'B' to listOf("##.", "#.#", "##.", "#.#", "##."),
    '+' to listOf("...", ".#.", "###", ".#.", "..."),
)

/** A made-up name in letters of 3x5, from [x0] on. */
private fun word(s: String, x0: Int, y0: Int): Mask {
    val m = Mask()
    var x = x0
    for (ch in s) { val g = ABC.getValue(ch); m.add(rows(g, x, y0)); x += g[0].length + 1 }
    return m
}

// --- name: a passport opens, the stamp goes in ------------------------------------------------------------------------------

private fun passport(b: Buf, t: Double) {
    val q = ease(up(t, 120.0, 260.0))
    // the right page, lines of print on it
    b.flat(Mask().rect(13, 4, 22, 20), Ink.CREAM, 0.5)
    if (q < 0.5) {
        val w = rnd(10 * (1 - q * 2))
        val holes = if (w > 8) mask { x, y -> abs(hypot(x - 17.5, y - 10.0) - 2.6) < 0.6 || y == 16 && x in 15..20 } else null
        if (w > 0) b.ink(Ink.RED) { b.shade(Mask().rect(13, 4, 12 + w, 20), 0.8, holes, over = true) }
        return
    }
    val w = rnd(10 * (q * 2 - 1))
    b.flat(Mask().rect(12 - w, 4, 11, 20), Ink.CREAM, 0.5)
    if (w < 10) return
    // the photo: a bright face in a dark frame
    b.off(Mask().rect(3, 5, 10, 14))
    b.flat(Mask().circle(6.5, 8.0, 2.1).add(mask { x, y -> y in 11..14 && abs(x - 6.5) < 1.2 + (y - 10) }), Ink.SKIN, 1.0)
    b.off(mask { x, y -> y == 16 && x in 4..10 || y == 18 && x in 4..10 && x % 2 == 0 })
    // bang: the stamp, and its ring stays on the page
    val s = t - 800
    if (s in -130.0..70.0) {
        val d = if (s < 0) rnd(-s / 22) else 0
        b.front(Mask().rect(14, 6 - d, 21, 14 - d), Ink.VIOLET, 0.95)
    } else if (s >= 70) {
        b.off(mask { x, y -> abs(hypot(x - 17.5, y - 11.5) - 3.6) < 0.62 })
        b.off(Mask().cells(16, 12, 17, 13, 18, 12, 19, 11))
        b.tint(Ink.VIOLET) { x, y -> hypot(x - 17.5, y - 11.5) < 3.2 }
    }
    b.off(mask { x, y -> y == 18 && x in 14..20 })
}

private fun passportS(b: Buf, t: Double) {
    b.flat(Mask().rect(5, 17, 11, 23).add(Mask().rect(13, 17, 19, 23)), Ink.CREAM, 0.55)
    b.off(Mask().rect(6, 18, 10, 22))
    b.flat(Mask().rect(7, 18, 9, 20).add(Mask().rect(6, 22, 10, 22)), Ink.SKIN, 1.0)
    val s = t % 900
    if (s < 200) b.flat(Mask().rect(14, 18, 18, 22), Ink.VIOLET, 1.0)
    else b.off(mask { x, y -> max(abs(x - 16), abs(y - 20)) == 2 && abs(x - 16) + abs(y - 20) < 4 || x == 16 && y == 20 })
}

// --- name: a dog tag swings on its chain and glints -------------------------------------------------------------------------

private fun dogTag(b: Buf, t: Double) {
    // it swings whole, so the name on it stays sharp
    val d = 4.4 * sin(t / 1150 * 2 * PI + 0.5) * (1 - 0.3 * up(t, 0.0, 1700.0))
    val dx = rnd(d)
    val dy = if (abs(d) > 3) -1 else 0
    val tag = mask { x, y -> y in 9..22 && abs(x - 12) <= 7 && (y >= 12 || abs(x - 12) <= 4 + (y - 9)) && (y <= 20 || abs(x - 12) <= 7 - (y - 20) * 1.5) }.shift(dx, dy)
    val holes = Mask().rect(11, 10, 13, 11).add(word("LEO", 7, 13)).add(Mask().rect(8, 20, 16, 20)).shift(dx, dy)
    // the ball chain: both ends of it through the hole
    b.ink(Ink.SILVER) {
        for (s in listOf(-1, 1)) for (k in 0..5) {
            val q = k / 5.0
            val x = rnd(12 + dx + s + (s * 8.0 - dx - s) * q)
            val y = rnd(8.0 + dy + (1.0 - 8 - dy) * q)
            b.put(x, y, 1.0)
            if (k < 5) b.put(rnd(x + s * 0.8), y, 0.5)
        }
        b.flat(tag, Ink.SILVER, 0.7)
        for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (tag[x, y] && !(tag[x - 1, y] && tag[x + 1, y] && tag[x, y - 1] && tag[x, y + 1])) b.set(x, y, 1.0)
    }
    b.off(holes)
    // a band of light runs across the metal
    val g = -14 + 30 * ((t + 150) % 850) / 600
    b.ink(Ink.WHITE) { for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (tag[x, y] && !holes[x, y] && abs((x - 12 - dx) + (y - 15) * 0.5 - g) < 1.3) b.set(x, y, 1.0) }
}

private fun dogTagS(b: Buf, t: Double) {
    // the chain goes round the word, the tag hangs under it
    val d = rnd(wave(t, 1000.0) * 1.4)
    b.ink(Ink.SILVER) {
        for ((i, c) in Grid.RIM.withIndex()) if (i % 2 == 0 && (c.y <= 7 || c.y == 17)) b.put(c.x, c.y, 0.75)
        for (k in 0..2) { b.put(3 + k * 2, 18 + (k + 1) / 2, 0.75); b.put(21 - k * 2, 18 + (k + 1) / 2, 0.75) }
        b.shade(Mask().rect(8 + d, 19, 16 + d, 23).cut(8 + d, 19).cut(16 + d, 19).cut(8 + d, 23).cut(16 + d, 23), 0.75, over = true)
    }
    b.off(Mask().rect(10 + d, 21, 14 + d, 21))
    if (t % 1000 < 200) b.plus(15 + d, 20, 1.0)
}

// --- name: a paper cup, the name goes on it with a marker -------------------------------------------------------------------

private fun nameCup(b: Buf, t: Double) {
    val k = if (t < 90) 2 else 0
    val lid = Mask().rect(6, 1 + k, 18, 3 + k).add(Mask().rect(4, 4 + k, 20, 5 + k))
    val cup = mask { x, y -> y in (7 + k)..23 && abs(x - 12) <= 7.6 - (y - 7) * 0.17 }
    b.ink(Ink.WHITE) { b.shade(lid, 0.9) }
    b.flat(cup, Ink.CREAM, 0.66)
    val text = word("LEO", 7, 12)
    val x1 = 7 + 12 * up(t, 150.0, 850.0)
    b.off(mask { x, y -> text[x, y] && x < x1 })
    b.off(mask { x, y -> y == 19 && x in 7..17 && x < 7 + 11 * up(t, 1050.0, 200.0) })
    // the marker over it
    if (t < 1350) {
        val px = if (t < 1000) x1 else 7 + 11 * up(t, 1050.0, 200.0)
        val py = if (t < 1000) 14 + 3.0 * sin(t / 45) else 19.0
        b.front(Mask().seg(px + 1.5, py - 1.5, px + 9, py - 9, 2.9), Ink.BLUE, 0.95)
        b.ink(Ink.WHITE) { b.set(rnd(px + 1), rnd(py - 1), 1.0) }
    }
}

private fun nameCupS(b: Buf, t: Double) {
    b.flat(Mask().rect(7, 17, 17, 17), Ink.WHITE, 1.0)
    b.flat(mask { x, y -> y in 19..24 && abs(x - 12) <= if (y < 22) 4 else 3 }, Ink.CREAM, 0.6)
    val x1 = 9 + 7 * ((t % 1200) / 800)
    b.off(mask { x, y -> x in 9..15 && x < x1 && y == 21 + (if (x % 2 == 0) 1 else 0) })
    if (t % 1200 < 800) b.ink(Ink.BLUE) { for (k in 0..3) b.set(rnd(x1) + 1 + k, 21 - k, 1.0) }
}

// --- name: a rubber stamp comes down and leaves the name --------------------------------------------------------------------

private fun stamper(b: Buf, t: Double) {
    val hit = 330.0
    val y = when {
        t < hit -> -9 + 9 * (t / hit) * (t / hit)
        t < hit + 190 -> 0.0
        else -> -11 * ease(up(t, hit + 190, 420.0))
    }
    if (t >= hit) {
        // the print: a frame and a name in it, tilted is not needed: it is a form
        val print = mask { x, yy -> (yy == 12 || yy == 20) && x in 3..21 || (x == 2 || x == 22) && yy in 13..19 }.add(word("ALISA", 4, 14))
        b.flat(print, Ink.VIOLET, if (t < hit + 700) 1.0 else 0.9)
        // ink drops fly off
        val q = (t - hit) / 260
        if (q < 1) b.ink(Ink.VIOLET) { for (k in 0..5) b.dot(12 + (k - 2.5) * (3.4 + q * 1.4), 21 + q * 2, 1 - q) }
    }
    val d = rnd(y)
    run {
        val body = Mask().rect(3, 14 + d, 21, 18 + d).add(Mask().rect(6, 11 + d, 18, 12 + d))
        b.off(wide(body))
        b.ink(Ink.BROWN) { b.shade(Mask().rect(6, 11 + d, 18, 12 + d), 0.85, over = true) }
        b.ink(Ink.BROWN) { b.shade(Mask().rect(3, 14 + d, 21, 17 + d), 0.6, over = true) }
        b.ink(Ink.VIOLET) { for (x in 3..21) b.set(x, 19 + d, 1.0) }
        // a broad grip, two posts under it
        b.front(Mask().rect(4, 3 + d, 20, 7 + d).cut(4, 3 + d).cut(20, 3 + d).cut(4, 7 + d).cut(20, 7 + d), Ink.ORANGE, 0.95)
        b.ink(Ink.SILVER) { for (yy in 8..10) for (x in listOf(7, 8, 16, 17)) b.set(x, yy + d, 0.8) }
    }
}

private fun stamperS(b: Buf, t: Double) {
    val s = t % 1000
    val d = if (s in 150.0..330.0) 1 else -1
    b.ink(Ink.ORANGE) { for (x in 8..16) b.put(x, 2 + d, 0.9) }
    b.ink(Ink.SILVER) { for (y in 3..4) { b.put(10, y + d, 0.8); b.put(14, y + d, 0.8) } }
    b.ink(Ink.BROWN) { for (x in 6..18) b.put(x, 5 + d, 0.7) }
    b.ink(Ink.VIOLET) { for (x in 6..18) b.put(x, 6 + d, 1.0) }
    if (s > 150 || t > 1000) b.ink(Ink.VIOLET) {
        val v = if (s in 150.0..400.0) 1.0 else 0.7
        for (x in 6..18) { b.put(x, 18, v); b.put(x, 22, v) }
        for (y in 19..21) { b.put(5, y, v); b.put(19, y, v) }
        for (x in 8..16) if (x != 11 && x != 14) b.put(x, 20, v)
    }
}

// --- name: a theatre marquee, the bulbs run round, the name comes on --------------------------------------------------------

private fun marquee(b: Buf, t: Double) {
    val on = t > 420 && !(t in 500.0..560.0)
    // the sign: bulbs round it, every third of them dark, running
    val frame = buildList {
        for (x in 1..23) add(x to 7)
        for (y in 8..16) add(23 to y)
        for (x in 23 downTo 1) add(x to 17)
        for (y in 16 downTo 8) add(1 to y)
    }
    val run = tk(t, 90.0)
    b.ink(Ink.AMBER) { for ((i, p) in frame.withIndex()) if (Math.floorMod(i - run, 3) != 0) b.put(p.first, p.second, if (Math.floorMod(i - run, 3) == 1) 1.0 else 0.55) }
    // EVA in fat letters
    val name = rows(listOf("#####.#...#..###.", "#.....#...#.#...#", "#.....#...#.#...#", "####..#...#.#####", "#......#.#..#...#", "#......#.#..#...#", "#####...#...#...#"), 4, 9)
    b.flat(name, Ink.ROSE, if (on) 1.0 else 0.3)
    // the crown of the sign, and the lit way in under it
    b.ink(Ink.RED) { b.shade(mask { x, y -> y in 2..5 && abs(x - 12) <= 2 + (y - 2) * 2 && !(y == 5 && abs(x - 12) > 7) }, 0.6) }
    b.ink(Ink.YELLOW) { b.off(mask { x, y -> abs(x - 12) + abs(y - 4) <= 1 }); if (tk(t, 240.0) % 2 == 0) b.plus(12, 4, 1.0) else b.put(12, 4, 1.0) }
    b.flat(Mask().rect(9, 19, 11, 24).add(Mask().rect(13, 19, 15, 24)), Ink.CREAM, 0.6)
    b.flat(Mask().rect(5, 19, 6, 22).add(Mask().rect(18, 19, 19, 22)), Ink.RED, 0.45)
}

private fun marqueeS(b: Buf, t: Double) {
    val run = tk(t, 110.0)
    b.ink(Ink.AMBER) {
        for (x in 2..22) if (Math.floorMod(x - run, 3) != 0) b.put(x, 6, if (Math.floorMod(x - run, 3) == 1) 1.0 else 0.5)
        for (x in 2..22) if (Math.floorMod(-x - run, 3) != 0) b.put(x, 18, if (Math.floorMod(-x - run, 3) == 1) 1.0 else 0.5)
    }
    b.ink(Ink.RED) { for (y in 2..4) for (x in 12 - (y - 1) * 2..12 + (y - 1) * 2) b.put(x, y, 0.6) }
    b.ink(Ink.CREAM) { for (y in 20..23) for (x in listOf(10, 11, 13, 14)) b.put(x, y, 0.6) }
}

// --- name: a tattoo on an arm, a ribbon with a name ----------------------------------------------------------------------

private val SWALLOW_UP = listOf("##.......##", ".###...###.", "..###.###..", "...#####...", "....###....", "...##.##...", "..#.....#..")
private val SWALLOW_DOWN = listOf("...........", "...##.##...", "..#######..", ".###.#.###.", "##..###..##", "...##.##...", "..#.....#..")

private fun tattoo(b: Buf, t: Double) {
    // an arm bent to show its muscle; when the name is there the muscle jumps
    val play = t > 1000 && tk(t - 1000, 170.0) % 2 == 0
    val arm = mask { x, y -> x <= 20 && y in 13..23 && !(x > 18 && y > 21) }
        .add(Mask().ellipse(8.5, 15.0, 7.4, if (play) 7.0 else 5.4)).add(mask { x, y -> y in 8..14 && x in 15..20 })
    b.flat(arm, Ink.SKIN, 0.5)
    b.flat(mask { x, y -> x in 11..20 && y in 1..7 && !(y == 1 && x < 12) }, Ink.SKIN, 0.75)
    b.off(mask { x, y -> x in 11..16 && (y == 3 || y == 5) || y == 8 && x in 11..20 })
    // the ribbon, the letters in it
    b.off(Mask().rect(3, 14, 15, 20).cut(3, 17))
    val x1 = 4 + 12 * up(t, 80.0, 820.0)
    val name = word("OLA", 4, 15)
    b.flat(mask { x, y -> name[x, y] && x < x1 }, Ink.ROSE, 1.0)
    // the needle that writes it
    if (t < 950) {
        val py = 17 + 2.0 * sin(t / 50)
        b.front(Mask().seg(x1 + 2, py - 2, x1 + 7, py - 7, 2.9), Ink.SILVER, 1.0)
        b.ink(Ink.WHITE) { b.set(rnd(x1 + 0.5), rnd(py), 1.0) }
    }
}

private fun tattooS(b: Buf, t: Double) {
    b.ink(Ink.SKY) { b.sprite(if (tk(t, 180.0) % 2 == 0) SWALLOW_UP else SWALLOW_DOWN, 7, 1, 0.95) }
    b.ink(Ink.ROSE) {
        for (x in 4..20) {
            val y = 19 + rnd(sin(x * 0.55 + t / 220) * 1.0)
            b.put(x, y, 0.95); b.put(x, y + 2, 0.95)
            if (x in 7..17 && x % 2 == 1) b.put(x, y + 1, 0.4)
        }
    }
}

// --- name: A+B cut into a tree ----------------------------------------------------------------------------------------------

private fun carved(b: Buf, t: Double) {
    // the trunk: grooves of bark, roots
    val trunk = mask { x, y -> abs(x - 12) <= 9.0 + (if (y > 20) y - 20 else 0) && y >= 0 }
    val bark = mask { x, y -> (x == 6 || x == 18) && (y in 1..5 || y in 19..24) || (x == 9 || x == 15) && (y in 0..3 || y in 18..22) || x == 12 && (y in 2..5 || y in 20..24) }
    b.flat(trunk, Ink.BROWN, 0.42)
    b.off(bark)
    val a = rows(listOf(".##.", "#..#", "#..#", "####", "#..#", "#..#", "#..#"), 5, 8)
    val p = rows(listOf(".#.", "###", ".#."), 10, 10)
    val bb = rows(listOf("###.", "#..#", "#..#", "###.", "#..#", "#..#", "###."), 15, 8)
    val all = Mask().add(a).add(p).add(bb)
    val x1 = 5 + 15 * up(t, 60.0, 1000.0)
    val cut = mask { x, y -> all[x, y] && x < x1 }
    val round = wide(cut)
    b.off(mask { x, y -> x in 5..19 && round[x, y] })
    b.flat(cut, Ink.CREAM, 1.0)
    if (t < 1100) {
        // the knife: a blade and its handle, chips fall
        val py = 11 + 3 * sin(t / 60)
        b.front(Mask().seg(x1 + 1, py + 1, x1 + 4, py + 4, 1.9), Ink.ICE, 1.0)
        b.front(Mask().seg(x1 + 5.5, py + 5.5, x1 + 9, py + 9, 3.0), Ink.RED, 0.8)
        b.ink(Ink.CREAM) { for (k in 0..2) { val q = ((t + k * 130) % 390) / 390; b.put(rnd(x1 - 2 - k), rnd(16 + q * 7), 1 - q * 0.5) } }
    }
}

private fun carvedS(b: Buf, t: Double) {
    val n = tk(t % 1600, 200.0) + 1
    b.ink(Ink.CREAM) {
        b.flat(word("A", 6, 18), Ink.CREAM, 1.0)
        if (n > 1) b.flat(word("+", 10, 18), Ink.ROSE, 1.0)
        if (n > 2) b.flat(word("B", 15, 18), Ink.CREAM, 1.0)
    }
    // the knife over the word goes to and fro
    val d = rnd(wave(t, 400.0) * 1.4)
    b.ink(Ink.ICE) { for (x in 4..11) for (y in 4..5) if (!(y == 4 && x < 6)) b.put(x + d, y, 1.0) }
    b.ink(Ink.RED) { for (x in 13..19) for (y in 4..5) b.put(x + d, y, 0.65) }
}

// --- name: a driver in the arrivals hall, a sign in both hands --------------------------------------------------------------

private fun arrivals(b: Buf, t: Double) {
    val lift = if (t in 700.0..1500.0) -rnd(abs(wave(t - 700, 800.0)) * 1.4) else 0
    val look = if (t < 450) -1 else if (t < 900) 1 else 0
    // the man: a suit, a head, a cap
    b.flat(mask { x, y -> y in 11..24 && abs(x - 12) <= min(8.5, 4.5 + (y - 11) * 2.0) }, Ink.INDIGO, 0.4)
    b.off(Mask().rect(7, 4, 17, 11))
    b.flat(mask { x, y -> y in 4..10 && abs(x - 12) <= (if (y == 10) 2 else if (y == 4 || y == 9) 3 else 4) }, Ink.SKIN, 0.8)
    b.flat(Mask().rect(8, 0, 16, 1).add(Mask().rect(6, 2, 18, 2)), Ink.BLUE, 0.95)
    b.off(Mask().rect(6, 3, 18, 3))
    b.off(Mask().rect(10 + look, 5, 10 + look, 6).add(Mask().rect(14 + look, 5, 14 + look, 6)))
    if (t > 900) b.off(Mask().cells(10, 8, 11, 9, 12, 9, 13, 9, 14, 8)) else b.off(Mask().rect(11, 8, 13, 8))
    // the sign and the fingers under it
    val board = Mask().rect(3, 13 + lift, 21, 19 + lift)
    b.off(wide(board))
    b.flat(board, Ink.WHITE, 1.0)
    b.off(word("ELLA", 5, 14 + lift))
    b.flat(Mask().rect(4, 21 + lift, 7, 22 + lift).add(Mask().rect(17, 21 + lift, 20, 22 + lift)), Ink.SKIN, 0.9)
}

private fun arrivalsS(b: Buf, t: Double) {
    // the word is the sign: the head looks over it, the fingers hold it from below
    val look = listOf(-1, 0, 1, 0)[Math.floorMod(tk(t, 350.0), 4)]
    b.ink(Ink.BLUE) { for (x in 9..15) for (y in 0..1) b.put(x, y, 0.8); for (x in 7..17) b.put(x, 2, 0.8) }
    b.flat(Mask().rect(9, 4, 15, 7), Ink.SKIN, 0.75)
    b.off(Mask().cells(10 + look, 5, 14 + look, 5))
    b.flat(Mask().rect(3, 17, 6, 18).add(Mask().rect(18, 17, 21, 18)), Ink.SKIN, 0.8)
    b.flat(mask { x, y -> y in 20..24 && abs(x - 12) <= 6 && x != 12 }, Ink.INDIGO, 0.5)
}

// --- room: a rocking chair --------------------------------------------------------------------------------------------------

private fun rocker(b: Buf, t: Double) {
    val a = 0.2 * sin(t / 1000 * 2 * PI + 0.9)
    val cx = 12.5 + 13 * a * 0.7
    val cy = 8.0
    val wood = turned(cx, cy, a) { u, v ->
        hypot(u, v) in 12.4..13.9 && v > 0 && abs(u) < 9.5 ||
            v in 6.5..12.8 && (abs(u - 4.8) < 0.8 || abs(u + 4.8) < 0.8)
    }
    val arm = turned(cx, cy, a) { u, v -> v in -0.6..1.0 && u in -4.0..6.6 || abs(u - 5.4) < 0.8 && v in 1.0..3.6 }
    val seat = turned(cx, cy, a) { u, v -> v in 3.4..6.6 && u in -6.4..6.6 }
    val back = turned(cx, cy, a) { u, v -> v in -8.0..5.0 && abs(u + 6.2 + (4 - v) * 0.16) < 1.75 }
    b.ink(Ink.BROWN) { b.shade(wood, 0.7); b.shade(back, 0.8) }
    b.front(seat, Ink.RED, 0.75)
    b.front(arm, Ink.BROWN, 0.95)
    b.ink(Ink.SILVER) { for (x in 4..20) if (x % 2 == 0) b.put(x, 23, 0.3) }
}

private fun rockerS(b: Buf, t: Double) {
    val s = rnd(wave(t, 900.0) * 1.4).coerceIn(-1, 1)
    val g = listOf("##........", "##........", "#########.", "#########.", ".#.....#..")
    b.ink(Ink.BROWN) {
        for (r in g.indices) b.sprite(listOf(g[r]), 7 + (if (r < 2) s * 2 else s), 17 + r, if (r == 2) 1.0 else 0.8)
        for (x in 7..17) b.put(x, 23, 0.9)
        // the runners: the end it leans to is down, the other is up
        b.put(6, if (s < 0) 23 else 22, 0.9); b.put(18, if (s > 0) 23 else 22, 0.9)
        if (s > 0) b.put(5, 21, 0.9)
        if (s < 0) b.put(19, 21, 0.9)
        b.put(8 + s, 22, 0.8); b.put(14 + s, 22, 0.8)
    }
}

// --- room: a ceiling fan seen from below ------------------------------------------------------------------------------------

private fun ceilingFan(b: Buf, t: Double) {
    val a = 0.25 + (t / 1000) * (t / 1000) * 1.6 + t / 1000 * 1.3
    for (k in 0..3) {
        val blade = turned(12.0, 12.0, a + k * PI / 2) { u, v -> v in 5.4..12.2 && abs(u + 0.5) <= 2.1 + (v - 5) * 0.13 || v in 3.0..6.0 && abs(u) < 0.7 }
        b.ink(Ink.BROWN) { b.shade(blade, 0.68) }
    }
    b.off(Mask().circle(12.0, 12.0, 4.6))
    b.ink(Ink.SILVER) { b.ring(12.0, 12.0, 3.9, 0.9, 0.6) }
    b.ink(Ink.YELLOW) { b.disc(12.0, 12.0, 2.2, 1.0) }
}

private fun ceilingFanS(b: Buf, t: Double) {
    // from the side: the blades go round, now long, now short
    b.ink(Ink.SILVER) { for (y in 0..2) b.put(12, y, 0.6); for (x in 10..14) b.put(x, 3, 0.8) }
    val q = cos(t / 260)
    val p = sin(t / 260)
    b.ink(Ink.BROWN) {
        for (x in 1..9) {
            val v = if (x > 2) 0.95 else 0.5
            if (x <= rnd(abs(q) * 8) + 1) { b.put(12 - x, 4, v); b.put(12 + x, 4, v) }
            if (x <= rnd(abs(p) * 8) + 1) { b.put(12 - x, 5, v * 0.6); b.put(12 + x, 5, v * 0.6) }
        }
    }
    b.ink(Ink.YELLOW) { for (x in 11..13) b.put(x, 6, 1.0); b.put(12, 7, 1.0) }
}

// --- room: a roller paints the wall -----------------------------------------------------------------------------------------

private fun paintRoller(b: Buf, t: Double) {
    val y: Double
    val cx: Double
    if (t < 620) { cx = 6.5; y = 14 - 10 * ease(up(t, 0.0, 600.0)) } else {
        cx = 6.5 + 11 * ease(up(t, 620.0, 130.0)); y = 4 + 10 * ease(up(t, 760.0, 650.0))
    }
    // what is painted already: the left stripe up from the floor, the right one down from the top, with runs of paint
    val top = if (t < 620) y else 4.0
    val paint = mask { x, yy -> x in 1..12 && yy >= top && !(yy < top + 3 && hash(x * 3) > 0.75) }
    if (t > 700) paint.add(mask { x, yy -> x in 13..23 && yy >= 4 && yy <= y + (if (x % 4 == 1) 2 + hash(x) * 3 else 0.0) })
    b.flat(paint, Ink.MINT, 0.42)
    val ry = rnd(y)
    val rx = rnd(cx)
    val wire = Mask().rect(rx - 6, ry, rx - 6, ry + 4).add(Mask().rect(rx - 6, ry + 4, rx, ry + 4)).add(Mask().rect(rx, ry + 4, rx, ry + 6))
    if (rx > 12) { wire.m.fill(false); wire.rect(rx - 6, ry, rx - 6, ry + 4).rect(rx - 6, ry + 4, rx, ry + 4).rect(rx, ry + 4, rx, ry + 6) } else {
        wire.m.fill(false); wire.rect(rx + 6, ry, rx + 6, ry + 4).rect(rx, ry + 4, rx + 6, ry + 4).rect(rx, ry + 4, rx, ry + 6)
    }
    b.off(wide(wire))
    b.flat(wire, Ink.SILVER, 0.8)
    b.front(Mask().rect(rx - 1, ry + 7, rx + 1, ry + 12), Ink.RED, 0.9)
    b.front(Mask().rect(rx - 5, ry - 2, rx + 5, ry + 2), Ink.WHITE, 0.95)
}

private fun paintRollerS(b: Buf, t: Double) {
    val s = t % 1600
    val q = ease(up(s, 0.0, 1200.0))
    val x = rnd(3 + 15 * q)
    b.ink(Ink.MINT) { for (yy in 17..20) for (xx in 3..21) if (xx <= x + 2 || s > 1200) b.put(xx, yy + if (yy == 20 && xx % 5 == 2) 1 else 0, 0.45) }
    b.off(Mask().rect(x - 1, 17, x + 4, 24))
    b.ink(Ink.WHITE) { for (yy in 17..20) for (xx in x..x + 3) b.set(xx, yy, 1.0) }
    b.ink(Ink.RED) { for (yy in 21..24) b.set(x + 2, yy, 0.8) }
}

// --- room: a robot vacuum seen from above, bumping about --------------------------------------------------------------------

private val TOUR = listOf(0.0 to (8.0 to 8.5), 420.0 to (16.0 to 9.0), 520.0 to (15.3 to 9.3), 950.0 to (9.0 to 16.0), 1050.0 to (9.6 to 15.4), 1450.0 to (16.0 to 15.0), 1700.0 to (15.0 to 14.6))

private fun tour(t: Double): Pair<Double, Double> {
    val i = TOUR.indexOfLast { it.first <= t }.coerceIn(0, TOUR.size - 2)
    val (t0, p) = TOUR[i]
    val (t1, q) = TOUR[i + 1]
    val k = clamp((t - t0) / (t1 - t0), 0.0, 1.0)
    return Pair(p.first + (q.first - p.first) * k, p.second + (q.second - p.second) * k)
}

private fun vacuum(b: Buf, t: Double) {
    val (cx, cy) = tour(t)
    // dust lies where it has not been
    val been = (0..tk(t, 60.0)).map { tour(it * 60.0) } + Pair(cx, cy)
    b.ink(Ink.CREAM) { Grid.each { x, y -> if ((x + y * 2) % 5 == 0 && been.none { hypot(x - it.first, y - it.second) < 7.4 }) b.put(x, y, 0.5) } }
    val (nx, ny) = tour(min(1700.0, t + 40))
    val ahead = if (t in 420.0..520.0) 0.0 else if (t in 950.0..1050.0) 2.35 else if (hypot(nx - cx, ny - cy) < 0.01) 0.6 else atan2(ny - cy, nx - cx)
    // the whisk at its side turns
    b.ink(Ink.YELLOW) { for (k in 0..2) { val w = t / 70 + k * 2 * PI / 3; val bx = cx + 6.2 * cos(ahead + 0.8); val by = cy + 6.2 * sin(ahead + 0.8); b.soft(bx, by, bx + 3.4 * cos(w), by + 3.4 * sin(w), 0.9) } }
    val body = Mask().circle(cx, cy, 6.9)
    b.off(wide(body))
    b.flat(body, Ink.SILVER, 0.5)
    // the bumper in front, bright, a gap behind it; a seam across where the bin begins; the turret nearer the front: no rings
    // round one middle, that would be a target
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) {
        if (!body[x, y]) continue
        val r = hypot(x - cx, y - cy)
        val u = (x - cx) * cos(ahead) + (y - cy) * sin(ahead)
        val d = abs(Math.IEEEremainder(atan2(y - cy, x - cx) - ahead, 2 * PI))
        if (d < 1.3 && r > 5.6) b.ink(Ink.WHITE) { b.set(x, y, 1.0) }
        else if (d < 1.4 && r > 4.5 || abs(u + 2.6) < 0.6) b.set(x, y, 0.0)
        else if (u < -2.6) b.ink(Ink.SILVER) { b.set(x, y, 0.8) }
    }
    val lx = cx + 1.4 * cos(ahead)
    val ly = cy + 1.4 * sin(ahead)
    b.ink(Ink.LIME) { for (dy in 0..1) for (dx in 0..1) b.set(flr(lx) + dx, flr(ly) + dy, if (tk(t, 200.0) % 2 == 0) 1.0 else 0.0) }
    // a bump
    for ((at, dir) in listOf(420.0 to 0.1, 950.0 to 2.35)) if (t - at in 0.0..180.0) b.ink(Ink.RED) {
        val (px, py) = tour(at)
        for (k in -1..1) { val d = dir + k * 0.5; b.put(rnd(px + 8.4 * cos(d)), rnd(py + 8.4 * sin(d)), 1.0); b.put(rnd(px + 9.4 * cos(d)), rnd(py + 9.4 * sin(d)), 1.0) }
    }
}

private fun vacuumS(b: Buf, t: Double) {
    val q = (t % 2400) / 1200
    val right = q < 1
    val x = rnd(6 + 12 * if (right) q else 2 - q)
    b.ink(Ink.CREAM) { for (k in 3..21 step 2) if (if (right) k > x else k < x) b.put(k, 22 + (k / 2) % 2, 0.6) }
    b.ink(Ink.SILVER) {
        b.flat(mask { xx, y -> y in 19..21 && abs(xx - x) <= (if (y == 19) 3 else 4) }, Ink.SILVER, 0.7)
        b.put(x, 18, 0.9)
    }
    b.off(Mask().rect(x - 3, 20, x + 3, 20))
    b.flat(Mask().cells(if (right) x + 2 else x - 2, 20), Ink.LIME, 1.0)
    val s = if (right) x + 5 else x - 5
    b.ink(Ink.YELLOW) { b.put(s, if (tk(t, 90.0) % 2 == 0) 22 else 21, 0.9) }
}

// --- room: a wardrobe opens, the clothes sway -------------------------------------------------------------------------------

private val DRESS = listOf("#..#", "####", ".##.", ".##.", "####", "####", "####", "####")
private val SHIRT = listOf(".##.", "####", "####", "####", "####", "####")

private fun wardrobe(b: Buf, t: Double) {
    val q = ease(up(t, 170.0, 280.0))
    val case = Mask().rect(5, 2, 19, 2).add(Mask().rect(5, 2, 5, 21)).add(Mask().rect(19, 2, 19, 21)).add(Mask().rect(5, 21, 19, 21))
    b.flat(case, Ink.BROWN, 0.9)
    b.flat(Mask().rect(6, 22, 7, 23).add(Mask().rect(17, 22, 18, 23)), Ink.BROWN, 0.6)
    if (q > 0.3) {
        b.ink(Ink.SILVER) { for (x in 7..17) b.put(x, 4, 0.5) }
        val s = wave(t, 560.0) * (1 - 0.5 * up(t, 500.0, 1200.0))
        for ((k, g) in listOf(DRESS to Ink.ROSE, SHIRT to Ink.SKY).withIndex()) {
            val big = g.first.flatMap { r -> listOf(r) }
            val x0 = 7 + k * 6
            for (r in 0 until big.size * 3 / 2) for (c in 0..4) {
                val row = big[r * 2 / 3]
                if (row[min(3, c * 4 / 5)] == '#') b.flat(Mask().cells(x0 + c + rnd(s * r / 8.0 * (if (k == 0) 1 else -1)), 6 + r), g.second, if (k == 0) 0.95 else 0.7)
            }
            b.ink(Ink.SILVER) { b.put(x0 + 2, 5, 1.0) }
        }
        b.flat(Mask().rect(13, 18, 14, 19).add(Mask().rect(16, 18, 17, 19)), Ink.AMBER, 0.8)
    }
    if (q < 0.5) {
        val w = rnd(6 * (1 - q * 2))
        val left = Mask().rect(6, 4, 5 + w, 19)
        val right = Mask().rect(19 - w, 4, 18, 19)
        b.ink(Ink.BROWN) { if (w > 0) { b.shade(left, 0.55, over = true); b.shade(right, 0.55, over = true) } }
        if (w > 4) b.off(Mask().rect(4 + w, 11, 4 + w, 13).add(Mask().rect(20 - w, 11, 20 - w, 13)))
    } else {
        // swung out past the sides, the near edge taller
        val w = rnd(4 * (q * 2 - 1))
        b.flat(mask { x, y -> x in 4 - w until 4 && y >= 2 - (4 - x) / 2 && y <= 21 + (4 - x) / 2 || x in 21..20 + w && y >= 2 - (x - 20) / 2 && y <= 21 + (x - 20) / 2 }, Ink.BROWN, 0.5)
    }
}

private fun wardrobeS(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (x in 4..20) b.put(x, 1 + if (x in 7..17) 0 else 2, 0.0); for (x in 7..17) b.put(x, 1, 0.8) }
    for (k in 0..2) {
        val s = rnd(wave(t + k * 170, 900.0))
        val x0 = 6 + k * 5
        val g = if (k == 1) listOf(".#.", "###", ".#.", "###", "###") else listOf("###", "###", "###", "#.#", "#.#")
        b.ink(listOf(Ink.SKY, Ink.ROSE, Ink.AMBER)[k]) { for (r in g.indices) for (c in 0..2) if (g[r][c] == '#') b.put(x0 + c + (if (r > 2) s else 0), 3 + r, 0.95) }
        b.ink(Ink.SILVER) { b.put(x0 + 1, 2, 0.9) }
    }
}

// --- room: a door opens, light falls in, somebody stands there --------------------------------------------------------------

private fun doorway(b: Buf, t: Double) {
    val q = ease(up(t, 130.0, 420.0))
    val edge = 8 + rnd(10 * q)
    // the light in the doorway and the light that falls on the floor
    b.flat(Mask().rect(9, 2, max(9, edge), 17), Ink.CREAM, 0.92)
    b.flat(mask { x, y -> y in 18..24 && x >= 9 - (y - 18) * 0.5 && x <= edge + (y - 18) * (0.2 + 0.9 * q) }, Ink.CREAM, 0.42)
    if (q > 0.5) {
        // somebody stands there, and the shadow grows toward us
        b.off(rows(listOf("..##..", ".####.", ".####.", "..##..", "......", ".####.", "######", "######", "######", "######", ".####.", ".#..#.", ".#..#.", ".#..#."), 11, 4))
        val long = 18 + 7 * ease(up(t, 450.0, 800.0))
        b.off(mask { x, y -> y >= 18 && y < long && abs(x - 13.5 - (y - 18) * 0.25) <= 1.6 + (y - 18) * 0.2 })
    }
    // the leaf, its near edge tall, the knob on it
    val w = if (q < 1) 10 - rnd(6 * q) else 4
    val leaf = if (q < 0.5) Mask().rect(max(9, edge), 2, 18, 17) else mask { x, y -> x in 8 - w..7 && y >= 2 - (7 - x) * 0.5 && y <= 17 + (7 - x) * 0.9 }
    if (q < 0.5) { b.off(wide(leaf)); b.ink(Ink.BROWN) { b.shade(leaf, 0.45, over = true) }; if (edge < 16) b.flat(Mask().cells(max(edge + 1, 10), 10), Ink.YELLOW, 1.0) } else {
        b.ink(Ink.BROWN) { b.shade(leaf, 0.5) }
        b.off(Mask().rect(8 - w, 10, 8 - w + 1, 11)); b.flat(Mask().cells(8 - w + 1, 10), Ink.YELLOW, 1.0)
    }
    // the frame
    b.flat(Mask().rect(20, 1, 20, 18).add(Mask().rect(8, 0, 20, 0)), Ink.BROWN, 0.6)
}

private fun doorwayS(b: Buf, t: Double) {
    val s = t % 1600
    val w = rnd(6 * ease(up(s, 100.0, 450.0)) * (1 - ease(up(s, 1250.0, 300.0))))
    b.ink(Ink.BROWN) { for (y in 17..23) { b.put(8, y, 0.8); b.put(16, y, 0.8) } }
    b.flat(Mask().rect(9, 17, 15, 23), Ink.BROWN, 0.35)
    if (w > 0) b.flat(Mask().rect(16 - w, 17, 15, 23), Ink.CREAM, 1.0)
    if (w >= 5) b.off(Mask().rect(12, 18, 13, 19).add(Mask().rect(11, 20, 14, 21)).add(Mask().rect(12, 22, 13, 23)))
    if (w > 0) b.ink(Ink.CREAM) { for (x in 17..16 + w / 2) for (y in 20..22) b.put(x + 1, y, 0.3) }
}

// --- room: a crystal chandelier ---------------------------------------------------------------------------------------------

private fun chandelier(b: Buf, t: Double) {
    val a = 0.13 * sin(t / 1300 * 2 * PI + 0.4)
    fun px(u: Double, v: Double) = 12 + u * cos(a) - v * sin(a)
    fun py(u: Double, v: Double) = u * sin(a) + v * cos(a)
    fun ln(u0: Double, v0: Double, u1: Double, v1: Double, v: Double) = b.soft(px(u0, v0), py(u0, v0), px(u1, v1), py(u1, v1), v)
    b.ink(Ink.AMBER) {
        ln(0.0, 0.0, 0.0, 3.0, 0.8)
        ln(-3.0, 4.0, 3.0, 4.0, 1.0)
        for (v in listOf(13.0, 14.0)) ln(-9.6, v, 9.6, v, if (v < 14) 1.0 else 0.7)
    }
    // strings of crystal down to the wide ring, and the bowl of them under it
    val beads = ArrayList<Pair<Double, Double>>()
    for (k in listOf(-1.0, -0.3, 0.3, 1.0)) for (i in 1..7) { val q = i / 8.0; beads += Pair(k * (2.6 + 6.6 * q * q), 4 + 9 * q) }
val ends = ArrayList<Pair<Double, Double>>()
    for ((k, u) in listOf(-8.0, -4.0, 0.0, 4.0, 8.0).withIndex()) { val n = listOf(2, 4, 6, 4, 2)[k]; for (i in 1..n) beads += Pair(u, 14.6 + i); ends += Pair(u, 15.8 + n) }
    b.ink(Ink.ICE) { for (p in beads) b.dot(px(p.first, p.second), py(p.first, p.second), 0.5) }
    b.ink(Ink.WHITE) { for (p in ends) { b.dot(px(p.first, p.second), py(p.first, p.second), 1.0); b.dot(px(p.first, p.second + 1), py(p.first, p.second + 1), 1.0) } }
    // the lamps on the ring
    val on = clamp(t / 250, 0.4, 1.0)
    b.ink(Ink.YELLOW) { for (u in listOf(-9.0, -4.6, 0.0, 4.6, 9.0)) { b.dot(px(u, 10.6), py(u, 10.6), on); b.dot(px(u, 11.6), py(u, 11.6), on) } }
    b.ink(Ink.WHITE) {
        for (k in 0..2) { val n = tk(t + k * 90, 270.0); val p = beads[(hash(n * 7 + k * 31) * beads.size).toInt().coerceIn(0, beads.size - 1)]; b.plus(rnd(px(p.first, p.second)), rnd(py(p.first, p.second)), 1.0) }
    }
}

private fun chandelierS(b: Buf, t: Double) {
    val d = wave(t, 1200.0)
    b.ink(Ink.AMBER) { b.put(12, 0, 0.8); b.put(12, 1, 0.8); for (x in 5..19) b.put(rnd(x + d), 4, 0.95); b.soft(12.0, 1.0, 6 + d, 3.5, 0.6); b.soft(12.0, 1.0, 18 + d, 3.5, 0.6) }
    b.ink(Ink.YELLOW) { for (x in listOf(5, 12, 19)) b.put(rnd(x + d), 3, 1.0) }
    b.ink(Ink.ICE) { for (k in 0..4) { val x = rnd(6 + k * 3 + d * 1.5); b.put(x, 5, 0.6); b.put(x, 6, 0.9); if (k == 2) b.put(x, 7, 1.0) } }
    b.ink(Ink.WHITE) { val n = tk(t, 260.0); b.plus(rnd(6 + (hash(n) * 5).toInt().coerceAtMost(4) * 3 + d), 6, 1.0) }
}

// --- room: a doll's house cut open, the rooms light up ----------------------------------------------------------------------

private fun dollHouse(b: Buf, t: Double) {
    val order = listOf(2, 1, 3, 0, 4)
    val n = min(5, tk(t - 60, 210.0) + 1)
    // attic, two rooms up, two rooms down
    val rooms = listOf(
        mask { x, y -> y in 3..7 && abs(x - 12) <= (y - 2) * 1.5 - 0.5 },
        Mask().rect(4, 9, 11, 14), Mask().rect(13, 9, 20, 14), Mask().rect(4, 16, 11, 21), Mask().rect(13, 16, 20, 21),
    )
    val inks = listOf(Ink.VIOLET, Ink.SKY, Ink.ROSE, Ink.YELLOW, Ink.MINT)
    for (k in 0 until n) b.flat(rooms[order[k]], inks[order[k]], if (t - 60 - k * 210 < 90) 0.8 else 0.5)
    // what stands in them, dark: a round window, a bed, a lamp with a table, a chair by a table, stairs
    b.off(mask { x, y -> hypot(x - 12.0, y - 6.0) < 1.2 })
    b.off(Mask().rect(5, 11, 5, 14).add(Mask().rect(5, 13, 10, 13)).add(Mask().rect(10, 13, 10, 14)).add(Mask().rect(6, 12, 7, 12)))
    b.off(Mask().rect(16, 10, 18, 10).add(Mask().rect(15, 11, 19, 11)).add(Mask().rect(17, 12, 17, 14)))
    b.off(Mask().rect(5, 18, 5, 21).add(Mask().rect(5, 20, 7, 20)).add(Mask().rect(7, 20, 7, 21)).add(Mask().rect(9, 19, 11, 19)).add(Mask().rect(10, 19, 10, 21)))
    b.off(mask { x, y -> x in 14..20 && y in 17..21 && y >= 21 - (x - 14) * 0.75 && (y + x) % 2 >= 0 && x >= 15 })
    // the walls, the floors, the roof
    b.flat(Mask().rect(3, 9, 3, 22).add(Mask().rect(21, 9, 21, 22)).add(Mask().rect(12, 9, 12, 22)).add(Mask().rect(3, 15, 21, 15)).add(Mask().rect(3, 22, 21, 22)).add(Mask().rect(3, 8, 21, 8)), Ink.WHITE, 0.95)
    b.flat(mask { x, y -> y in 0..8 && abs(abs(x - 12) - (y * 1.4 - 0.4)) < 0.95 }, Ink.RED, 0.95)
}

private fun dollHouseS(b: Buf, t: Double) {
    b.ink(Ink.RED) { for (y in 17..19) for (x in 12 - (y - 17) * 3 - 1..12 + (y - 17) * 3 + 1) b.put(x, y, 0.95) }
    b.ink(Ink.WHITE) { for (y in 20..23) for (x in listOf(7, 12, 17)) b.put(x, y, 0.95); for (x in 7..17) b.put(x, 24, 0.95) }
    val n = tk(t, 300.0) % 4
    if (n != 1) b.flat(Mask().rect(8, 20, 11, 23), Ink.YELLOW, 0.45)
    if (n != 3) b.flat(Mask().rect(13, 20, 16, 23), Ink.SKY, 0.45)
    // a bed in one, a lamp in the other
    b.off(Mask().rect(8, 22, 11, 22).add(Mask().rect(14, 21, 15, 21)).add(Mask().rect(14, 22, 14, 23)))
}
