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

/** Looks of space, planes, lightning, cameras, crowns, blood and wounds (16.12.2026). */
internal val SKY_CAMERA_LOOKS: List<Look> = listOf(
    Look(Pic.ROCKET, 2, "спутник* орбит* сигнал* связ* satellite* orbit* signal*", ::satelliteS, ::satellite),
    Look(Pic.ROCKET, 3, "лун* посадк* шаг* сел moon land* lunar", ::landerS, ::lander),
    Look(Pic.ROCKET, 4, "чуж* инопланет* пришел* глаз* alien* stranger eyes", ::alienS, ::alien),
    Look(Pic.ROCKET, 5, "дыр* черн* бездн* пустот* звезд* hole black void star*", ::blackHoleS, ::blackHole),
    Look(Pic.PLANE, 2, "мор* вод* остров* волн* sea water island* wave*", ::seaplaneS, ::seaplane),
    Look(Pic.PLANE, 3, "стар* праздн* люблю небо небе old sky love show", ::biplaneS, ::biplane),
    Look(Pic.PLANE, 4, "быстр* войн* скорост* истребит* fast war speed jet* fighter*", ::jetS, ::jet),
    Look(Pic.PLANE, 5, "ноч* огни посадк* домой полос* night lights land* home runway", ::runwayS, ::runway),
    Look(Pic.BOLT, 2, "бог* кулак* рук* гнев* зевс* god* fist* hand* zeus anger", ::zeusS, ::zeus),
    Look(Pic.BOLT, 3, "гроз* город* высот* удар* storm* tower* city high strike*", ::towerS, ::tower),
    Look(Pic.BOLT, 4, "ток* электр* искр* заряд* electric* shock* spark* power", ::teslaS, ::tesla),
    Look(Pic.BOLT, 5, "молот* бей бьет сил* тор hammer* thor hit* strong", ::hammerS, ::hammer),
    Look(Pic.CAMERA, 2, "смех* смеш* вместе друз* будк* laugh* together friend* booth", ::stripS, ::strip),
    Look(Pic.CAMERA, 3, "след* вид* смотр* шпион* watch* see spy* follow*", ::spyS, ::spy),
    Look(Pic.CAMERA, 4, "миг* момент* щелк* свет* moment* click* light snap*", ::irisS, ::iris),
    Look(Pic.CAMERA, 5, "стар* памят* давн* улыб* old memor* ago smile*", ::tripodS, ::tripod),
    Look(Pic.CROWN, 2, "трон* власт* прав* цар* throne* power rule* reign*", ::throneS, ::throne),
    Look(Pic.CROWN, 3, "меч* кам* судьб* избран* sword* stone fate arthur", ::excaliburS, ::excalibur),
    Look(Pic.CROWN, 4, "рыцар* бой битв* защит* верн* knight* battle* fight* armor*", ::knightS, ::knight),
    Look(Pic.CROWN, 5, "лев льв* звер* рык* рыч* джунгл* lion* roar* jungle beast*", ::lionS, ::lion),
    Look(Pic.BLOOD, 2, "жив* жизн* врач* больни* спас* life doctor hospital save*", ::bagS, ::bag),
    Look(Pic.BLOOD, 3, "пить пьет пьют комар* жал* drink* suck* bite* mosquito*", ::mosquitoS, ::mosquito),
    Look(Pic.BLOOD, 4, "вен* сердц* теч* бежит vein* heart* flow* run*", ::cellsS, ::cells),
    Look(Pic.BLOOD, 5, "вампир* ноч* граф* клык* vampire* night dracula fang*", ::countS, ::count),
    Look(Pic.WOUND, 2, "слом* нога ног друз* broke* broken leg* friend*", ::castS, ::cast),
    Look(Pic.WOUND, 3, "помощ* помог* лекарств* спас* help aid cure medicine", ::kitS, ::kit),
    Look(Pic.WOUND, 4, "заш* игл* нит* рван* stitch* sew* needle* torn", ::stitchS, ::stitch),
    Look(Pic.WOUND, 5, "скор* врач* больни* спеш* ambulance doctor hospital rush*", ::ambulanceS, ::ambulance),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** A thing in front: a dark edge a cell wide round it, then its shaded body. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** The cells of [rows] whose letter is in [ch], at ([x0], [y0]). */
private fun part(rows: List<String>, ch: String, x0: Int, y0: Int) = mask { x, y -> (rows.getOrNull(y - y0)?.getOrNull(x - x0) ?: '.') in ch }

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

private class Tone(val rgb: Int, val v: Double)
private infix fun Int.at(v: Double) = Tone(this, v)

/** A picture given by rows, a colour and a brightness for each letter; it covers what is behind it, 'o' cuts a dark cell. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, keys: Map<Char, Tone>, k: Double = 1.0) {
    for (r in rows.indices) for (c in rows[r].indices) {
        val ch = rows[r][c]
        if (ch == 'o') set(x0 + c, y0 + r, 0.0)
        else keys[ch]?.let { ink(it.rgb) { set(x0 + c, y0 + r, it.v * k) } }
    }
}

private fun Buf.fill(m: Mask, v: Double) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, v) }

// --- space: a satellite opens its solar panels and calls home ------------------------------------------------------------------

private val SAT = listOf(".bbbbb.", "bBBBBBb", "bBoooBb", "bBoLoBb", "bBoooBb", "bBBBBBb", "bBBBBBb", ".bbbbb.")

private fun satellite(b: Buf, t: Double) {
    val dy = rnd(1.4 * sin(t / 330)) * (if (t < 900) 0 else 1)
    val open = up(t, 120.0, 620.0) * 8
    // each wing: three leaves of two by two cells, a dark line between
    for (s in intArrayOf(-1, 1)) b.ink(Ink.BLUE) {
        for (i in 0..7) {
            if (i >= open || i % 3 == 2) continue
            val x = 12 + s * (5 + i)
            val gleam = t > 800 && abs((t - 800) / 26 - (x + 2)) < 2.2
            for (y in 8..18) if (y % 3 != 1) b.put(x, y + dy, if (gleam) 1.0 else if (i % 3 == 0) 0.75 else 0.5)
        }
        b.ink(Ink.SILVER) { for (i in 0 until min(8, rnd(open))) b.put(12 + s * (5 + i), 13 + dy, 0.9) }
    }
    b.art(SAT, 9, 10 + dy, mapOf('b' to (Ink.AMBER at 0.6), 'B' to (Ink.YELLOW at 0.95), 'L' to (Ink.RED at if (tk(t, 180.0) % 2 == 0) 1.0 else 0.3)))
    // the dish on top looks up and calls
    b.ink(Ink.WHITE) { b.sprite(listOf("#.......#", "##.....##", ".#######.", "...###..."), 8, 6 + dy, 1.0); b.put(12, 6 + dy, 0.8); b.put(12, 5 + dy, 0.8) }
    b.ink(Ink.SILVER) { b.sprite(listOf(".#.", ".#.", "###"), 11, 18 + dy, 0.6) }
    if (t > 820) b.ink(Ink.CYAN) {
        val n = tk(t - 820, 110.0) % 4
        if (n > 0) for (x in 10..14) b.put(x, (if (x == 10 || x == 14) 4 else 3) + dy, 0.9)
        if (n > 1) for (x in 8..16) b.put(x, (if (x in 10..14) 1 else 2) + dy, 0.75)
    }
}

private fun satelliteS(b: Buf, t: Double) { // a little one passes over the word
    val x = rnd((t % 2400) / 2400 * 8) + 4
    val gleam = tk(t, 90.0) % 14
    for ((i, ch) in "pp.pp.BBB.pp.pp".withIndex()) for (y in 1..5) {
        if (ch == '.') { if (y == 3) b.ink(Ink.SILVER) { b.put(x + i, y, 0.7) }; continue }
        if (ch == 'B') b.ink(Ink.YELLOW) { b.put(x + i, y, if (y == 3 && i == 7) 0.0 else 0.95) } else if (y != 3) b.ink(Ink.BLUE) { b.put(x + i, y, if (i == gleam) 1.0 else 0.6) }
    }
    if (tk(t, 220.0) % 2 == 0) b.ink(Ink.CYAN) { b.put(x + 7, 0, 1.0) }
}

// --- space: a lunar module comes down on its flame, the dust flies -----------------------------------------------------------------

private val LANDER = listOf(
    "..........w..........",
    "........WWWWW........",
    "......WWWWWWWWW......",
    ".....WWooWWWooWW.....",
    ".....WWWoWWWoWWW.....",
    "......WWWWWWWWW......",
    ".....................",
    ".....GGGGGGGGGGG.....",
    "....sGgGgGgGgGgGs....",
    "...ssGGGGGGGGGGGss...",
    "..ss.GgGgGgGgGgG.ss..",
    ".ss...............ss.",
    ".s......nnnnn......s.",
    "ss.....nnnnnnn.....ss",
    "ssss.............ssss",
)

private fun lander(b: Buf, t: Double) {
    val down = 1 - (1 - up(t, 0.0, 820.0)).let { it * it }
    val dy = rnd(-7 * (1 - down))
    val land = t - 820
    b.ink(Ink.SILVER) {
        for (x in 0..24) { val h = if (x in 3..21) 22 else 21; for (y in h..24) b.put(x, y, if (y == h) 0.6 else 0.22) }
        for (x in intArrayOf(7, 8, 9, 15, 16)) b.set(x, 23, 0.0)
    }
    b.art(LANDER, 2, 6 + dy, mapOf('w' to (Ink.SILVER at 0.6), 'W' to (Ink.SILVER at 0.75), 'g' to (Ink.AMBER at 0.3), 'G' to (Ink.AMBER at 0.8), 's' to (Ink.WHITE at 1.0), 'n' to (Ink.SILVER at 0.55)))
    if (land < 0) { // the flame
        val n = 3 + tk(t, 60.0) % 2
        for (i in 0 until n) for (x in -2..2) if (abs(x) <= 2 - i / 2) b.ink(if (i < 2) Ink.YELLOW else Ink.ORANGE) { b.put(12 + x, 20 + dy + i, 1.0 - i * 0.1) }
    }
    val q = up(t, 620.0, 700.0)
    if (q > 0 && q < 1) b.ink(Ink.CREAM) { for (s in intArrayOf(-1, 1)) { b.disc(12 + s * (4 + 9 * q), 21.0 - 3.5 * q, 1.0 + 1.2 * q, 0.95 * (1 - q * q)); b.disc(12 + s * (2 + 6 * q), 21.5, 1.2, 0.7 * (1 - q)) } }
}

private fun landerS(b: Buf, t: Double) { // a little one settles under the word and hops up again
    val h = abs(sin(t / 480))
    val dy = rnd(-2 * h)
    b.art(listOf("...www...", "..wowow..", "..ggggg..", ".s.....s.", "ss.....ss"), 8, 19 + dy, mapOf('w' to (Ink.WHITE at 1.0), 'g' to (Ink.AMBER at 0.7), 's' to (Ink.SILVER at 0.8)))
    if (h > 0.4) b.ink(Ink.YELLOW) { b.put(12, 22 + dy, 1.0); b.put(12, 23 + dy, 0.7) }
    b.ink(Ink.SILVER) { for (x in 7..17) b.put(x, 24, 0.4) }
}

// --- space: an alien looks at us and blinks its huge eyes ----------------------------------------------------------------------------

private fun alien(b: Buf, t: Double) {
    val tilt = 0.16 * ease(up(t, 1000.0, 200.0))
    val rise = rnd(5 * (1 - ease(up(t, 0.0, 240.0))))
    val shut = if (t in 560.0..620.0 || t in 720.0..780.0) 0.55 else if (t in 620.0..720.0) 0.0 else if (t > 1250) 0.75 else 1.0
    // a great skull that runs down to a tiny chin
    val head = turned(12.0, 13.0 + rise, tilt) { u, v ->
        val w = if (v < -2.5) 10.2 * Math.sqrt(max(0.0, 1 - ((v + 2.5) / 9.3).let { it * it })) else 10.2 - (v + 2.5) * 0.05 - (v + 2.5).let { it * it } * 0.053
        v in -11.8..11.0 && abs(u) <= w
    }
    val eyes = Mask()
    for (s in intArrayOf(-1, 1)) eyes.add(turned(12.0, 13.0 + rise, tilt) { u, v ->
        val x = (u * s - 4.9)
        val y = v - 0.6
        val c = cos(-0.62)
        val sn = sin(-0.62)
        val p = (x * c + y * sn) / 3.9
        val q = (-x * sn + y * c) / 2.4
        p * p + q * q <= 1 && (shut == 1.0 || abs(-x * sn + y * c) <= 2.4 * shut + 0.4)
    })
    val lip = if (t > 1250) 1 else 0
    val mouth = turned(12.0, 13.0 + rise, tilt) { u, v -> abs(u) <= 1.5 + lip && abs(v - 7.6 + (if (abs(u) > 1.4) lip else 0)) <= 0.5 }
    b.ink(Ink.LIME) { b.shade(head, 0.62, Mask().add(eyes).add(mouth)) }
    if (shut > 0.6) b.ink(Ink.WHITE) { // light on the black eyes
        for (s in intArrayOf(-1, 1)) { val x = rnd(12 + s * 5.1 - 1 + (if (s > 0) 1.5 else -1.0) - tilt * 2); val y = rnd(11.6 + rise + s * tilt * 5); b.set(x, y, 1.0); b.set(x + 1, y, 0.6) }
    }
}

private fun alienS(b: Buf, t: Double) { // two slanted eyes under the word look about and blink
    val shut = tk(t, 110.0) % 12 == 7
    val dx = rnd(1.4 * sin(t / 400))
    val l = listOf("###....", "#####..", ".#####.", "..#####", "....###")
    b.ink(Ink.LIME) {
        for (r in l.indices) if (!shut || r == 2) for (k in l[r].indices) if (l[r][k] == '#') { b.put(4 + k + dx, 18 + r, 0.8); b.put(20 - k + dx, 18 + r, 0.8) }
    }
    if (!shut) for (x in intArrayOf(6, 17)) b.ink(Ink.WHITE) { b.put(x + dx, 19, 1.0) }
}

// --- space: a black hole, a star is drawn into it ----------------------------------------------------------------------------------------

private fun blackHole(b: Buf, t: Double) {
    val a = -0.22
    val c = cos(a)
    val s = sin(a)
    val gulp = up(t, 980.0, 420.0)
    val glow = if (gulp > 0 && gulp < 1) 0.35 * sin(PI * gulp) else 0.0
    Grid.each { x, y ->
        val u = (x - 12) * c + (y - 12) * s
        val v = -(x - 12) * s + (y - 12) * c
        val r = hypot(u, v)
        // light bent round the hole, then the flat disc across its front
        val ring = clamp(1.5 - abs(r - 6.6) / 0.85, 0.0, 1.0) * (0.6 + glow - 0.35 * v / 7)
        val run = 0.75 + 0.25 * sin(u * 0.9 - t / 85)
        val d = hypot(u / 13.0, (v - 1.0) / 2.3)
        val flat = if (d <= 1 && !(v < 0 && r < 7.4) && !(r < 7.4 && v < 0.2)) (1.25 - d * 0.75) * run * (if (u < 0) 1.2 else 0.95) + glow else 0.0
        if (flat > 0.1) b.ink(if (d < 0.6) Ink.YELLOW else Ink.ORANGE) { b.put(x, y, max(0.3, flat)) }
        else if (r > 5.4) b.ink(Ink.AMBER) { b.put(x, y, ring) }
    }
    // the star goes round it, closer and closer, and is stretched
    val q = up(t, 60.0, 940.0)
    if (q < 1) b.ink(Ink.ICE) {
        for (i in 0..6) {
            val p = max(0.0, q - i * 0.018 * (0.6 + 2.2 * q))
            val ang = -1.25 - 4.2 * p * p
            val r = 10.8 - 5.6 * p * p
            val x = 12 + r * cos(ang)
            val y = 12 + r * sin(ang)
            if (i == 0) b.disc(x, y, 1.5 - 0.8 * q, 1.0) else b.dot(x, y, 0.95 - i * 0.12)
        }
    }
}

private fun blackHoleS(b: Buf, t: Double) { // a flat whirl under the word, sparks run in
    val m = tk(t, 80.0)
    Grid.each { x, y ->
        if (y < 17) return@each
        val u = x - 12.0
        val v = (y - 20.0) * 2.4
        val r = hypot(u, v)
        if (r in 3.6..9.4) b.ink(if (r < 6) Ink.YELLOW else Ink.ORANGE) { b.put(x, y, if (Math.floorMod(rnd(atan2(v, u) * 12 / PI + r * 1.2) - m, 8) < 3) 1.0 else 0.35) }
    }
}

// --- plane: a seaplane comes down on the water, spray flies from its floats --------------------------------------------------------------------

private val SEAPLANE = listOf(
    ".......WWWWWWWWWW.....",
    ".......WWWWWWWWWW.....",
    "TT.......s....s.......",
    "TTT......RoccR........",
    "TTTT....RRoccRRRR.....",
    "TTTRRRRRRRRRRRRRRRNN..",
    "..RRRRRRRRRRRRRRRRNN..",
    ".....RRRRRRRRRRRR.....",
    "......................",
    "........ss....ss......",
    ".......ss......ss.....",
    "......................",
    "...FFFFFFFFFFFFFFFFF..",
    "....FFFFFFFFFFFFFFF...",
)

private fun seaplane(b: Buf, t: Double) {
    // down at a slant, then it rides the waves
    val far = 1 - ease(up(t, -150.0, 800.0))
    val bob = if (t > 900 && sin((t - 900) / 150) > 0.5) 1 else 0
    val x0 = 2 - rnd(5 * far)
    val y0 = 6 - rnd(7 * far) + bob
    b.ink(Ink.BLUE) {
        for (x in 0..24) for (y in 20..24) b.put(x, y, if (y == 20) (if (Math.floorMod(x + tk(t, 60.0), 7) < 4) 0.6 else 0.25) else if (y % 2 == 0 && Math.floorMod(x + tk(t, 90.0) + y, 6) < 3) 0.35 else 0.1)
    }
    b.art(SEAPLANE, x0, y0, mapOf('W' to (Ink.WHITE at 1.0), 'T' to (Ink.RED at 0.95), 'R' to (Ink.ORANGE at 0.6), 'c' to (Ink.CYAN at 0.15), 'N' to (Ink.SILVER at 1.0), 's' to (Ink.SILVER at 0.7), 'F' to (Ink.WHITE at 0.95)))
    b.ink(Ink.SILVER) { val k = tk(t, 45.0) % 2; for (y in 2..9) b.put(x0 + 21, y0 + y, if (y % 2 == k) 0.9 else 0.35) } // the propeller
    // touchdown: the spray stands up like a fan behind the float
    val q = up(t, 560.0, 800.0)
    if (q > 0 && q < 1) b.ink(Ink.ICE) {
        val h = sin(PI * Math.pow(q, 0.6))
        for (i in 0..2) { val a = 1.75 + i * 0.45; b.soft(5.0, 19.0, 5 + 8 * h * cos(a), 19 - 8 * h * sin(a), 1.0, 1.0) }
        for (i in 0..1) { val a = 1.35 - i * 0.55; b.soft(21.0, 19.0, 21 + 4.5 * h * cos(a), 19 - 4.5 * h * sin(a), 1.0) }
    }
}

private fun seaplaneS(b: Buf, t: Double) { // a little one skips over the waves under the word
    val dy = -rnd(1.4 * abs(sin(t / 260)))
    b.art(listOf("...WWWWW...", "R...rr.....", "RRRRRRRRRp.", "...s...s...", "..SSSSSSSS."), 7, 18 + dy, mapOf('W' to (Ink.WHITE at 1.0), 'R' to (Ink.RED at 0.8), 'r' to (Ink.CYAN at 0.6), 's' to (Ink.SILVER at 0.5), 'S' to (Ink.WHITE at 0.9), 'p' to (Ink.SILVER at if (tk(t, 60.0) % 2 == 0) 1.0 else 0.3)))
    b.ink(Ink.BLUE) { for (x in 5..19) b.put(x, 23, if (Math.floorMod(x + tk(t, 70.0), 5) < 3) 0.8 else 0.3) }
}

// --- plane: an old biplane tows a banner with a heart on it ---------------------------------------------------------------------------------------

private val BIPLANE = listOf(
    "......WWWWWWWWWWW....",
    ".....WWWWWWWWWWWW....",
    ".......s.....s.......",
    "R......s.hh..s.......",
    "RR.....s.hh..s..CC...",
    "RRR....RRooRR..CCCC..",
    "RRRRRRRRRRRRRR.CCCCN.",
    ".RRRRRRRRRRRRR.CCCCN.",
    "....RRRRRRRRRR.CCCC..",
    ".......RRRRRRR..CC...",
    ".......s.....s.......",
    ".....WWWWWWWWWWWW....",
    "..........s.s........",
    "..........WW.........",
    "..........WW.........",
)

private fun biplane(b: Buf, t: Double) {
    val bob = rnd(1.2 * sin(t / 230))
    // the plane flies by, what it tows comes after it
    val x0 = 2 + rnd(-6 * (1 - ease(up(t, -60.0, 300.0))) + 15 * ease(up(t, 560.0, 620.0)))
    val y0 = 4 + bob
    b.ink(Ink.SILVER) { b.line(x0 - 3, 11 + bob, x0, 11 + bob, 0.8) }
    for (i in 0..15) {
        val x = x0 - 4 - i
        val w = rnd(1.1 * sin(i * 0.5 - t / 110) * min(1.0, i / 4.0))
        for (j in -5..5) {
            val heart = HEART_HOLE.getOrNull(j + 4)?.getOrNull(i - 3) == '#'
            if (heart) b.ink(Ink.RED) { b.put(x, 12 + j + w, if (t > 1250 && tk(t, 130.0) % 2 == 0) 0.0 else 0.3) }
            else b.ink(Ink.CREAM) { b.put(x, 12 + j + w, if (abs(j) == 5 || i == 0 || i == 15) 1.0 else 0.75) }
        }
    }
    b.art(BIPLANE, x0, y0, mapOf('W' to (Ink.YELLOW at 1.0), 's' to (Ink.SILVER at 0.5), 'R' to (Ink.RED at 0.6), 'C' to (Ink.RED at 1.0), 'N' to (Ink.SILVER at 1.0), 'h' to (Ink.SKIN at 1.0)))
    b.ink(Ink.SILVER) { val k = tk(t, 45.0) % 2; for (y in 1..12) if (y !in 6..7) b.put(x0 + 20, y0 + y, if (y % 2 == k) 0.9 else 0.4) }
}

private val HEART_HOLE = listOf(".###.###.", "#########", "#########", "#########", ".#######.", "..#####..", "...###...", "....#....")

private fun biplaneS(b: Buf, t: Double) { // a toy biplane over the word, its propeller turns
    val dy = rnd(0.8 * sin(t / 260))
    b.art(listOf("...WWWWWW..", "....s..s...", "R...hh.s...", "RRRRRRRRRR.", "...WWWWWW.."), 7, 1 + dy, mapOf('W' to (Ink.YELLOW at 0.95), 's' to (Ink.SILVER at 0.5), 'R' to (Ink.RED at 0.75), 'h' to (Ink.SKIN at 1.0)))
    b.ink(Ink.SILVER) { if (tk(t, 60.0) % 2 == 0) for (y in 2..6) b.put(17, y + dy, 1.0) else b.put(17, 4 + dy, 0.8) }
}

// --- plane: a jet fighter rolls over, trails from its wing tips ------------------------------------------------------------------------------------

/** Half the width of the fighter at row [y] of its nineteen. */
private val JET_W = intArrayOf(0, 0, 1, 1, 1, 1, 2, 2, 3, 4, 6, 7, 9, 10, 10, 3, 5, 6, 3)

private fun jet(b: Buf, t: Double) {
    val q = ease(up(t, 520.0, 620.0))
    val roll = 2 * PI * q
    val w = cos(roll)
    val y0 = 1 + rnd(8 * (1 - ease(up(t, 0.0, 260.0))))
    val tip = 10 * w
    // trails: two ribbons that the roll has twisted
    b.ink(Ink.ICE) {
        for (y in y0 + 15..24) {
            val ago = (y - y0 - 14) * 26.0
            val k = cos(2 * PI * ease(up(t - ago, 520.0, 620.0))) * 10
            if (t > 220) for (s in intArrayOf(-1, 1)) b.dot(12 + s * k, y.toDouble(), 0.85 - (y - y0 - 14) * 0.06)
        }
    }
    val body = mask { x, y ->
        val r = y - y0
        val h = JET_W.getOrNull(r) ?: return@mask false
        val core = if (r < 2) 0 else if (r < 5) 1 else 2
        abs(x - 12) <= max(core.toDouble(), h * abs(w))
    }
    val lines = Mask()
    if (abs(w) > 0.8) for (s in intArrayOf(-1, 1)) for (r in 8..17) lines[12 + s * 3, y0 + r] = r != 15
    b.ink(Ink.SILVER) { b.shade(body, if (w < 0) 0.4 else 0.66, lines) }
    if (w > 0.2) b.ink(Ink.CYAN) { for (r in 4..7) b.set(12, y0 + r, if (r == 4) 0.0 else 0.2) }
    // the fins stand up when the wings are on edge
    val fin = sin(roll)
    if (abs(fin) > 0.4) b.ink(Ink.WHITE) { for (r in 12..18) for (i in 2..rnd((r - 10) * abs(fin))) b.put(12 + (if (fin > 0) i else -i), y0 + r, 0.9) }
    b.ink(Ink.RED) { if (abs(w) > 0.5) for (s in intArrayOf(-1, 1)) b.set(rnd(12 + s * tip), y0 + 14, 1.0) }
    for (s in intArrayOf(-1, 1)) for (i in 0..2 + tk(t, 55.0) % 2) b.ink(if (i < 2) Ink.YELLOW else Ink.ORANGE) { b.put(12 + s, y0 + 19 + i, 1.0 - i * 0.2) }
}

private fun jetS(b: Buf, t: Double) { // a fighter shoots by over the word and leaves a trail
    val x = rnd((t % 1100) / 1100 * 26) - 1
    b.art(listOf("#......", "##.#...", ".######", "##.#...", "#......"), x, 2, mapOf('#' to (Ink.SILVER at 1.0)))
    b.ink(Ink.ICE) { for (i in 1..9) for (y in intArrayOf(2, 6)) b.put(x - i, y, 0.65 - i * 0.06) }
    b.ink(Ink.ORANGE) { b.put(x - 1, 4, 1.0); b.put(x - 2, 4, 0.7) }
}

// --- plane: landing at night, the lights of the runway run towards us, the wheels touch ---------------------------------------------------------------

private val AIRLINER = listOf(
    "............s............",
    "............s............",
    "............s............",
    "..........WWWWW..........",
    ".........WWWWWWW.........",
    ".........WoooooW.........",
    "lWW......WWWWWWW......WWl",
    "..WWWWW..WWWWWWW..WWWWW..",
    "....WWWWWWWWWWWWWWWWW....",
    ".....sss.LWWWWWL.sss.....",
    "....sooos.WWWWW.sooos....",
    "....sooos.......sooos....",
    ".....sss.........sss.....",
)

private fun runway(b: Buf, t: Double) {
    val bump = if (t in 900.0..980.0) 1 else 0
    val y0 = rnd(5 * up(t, 100.0, 800.0)) + bump
    val run = t / 260
    // the strip runs off into the night, its lamps and its dashes run to us
    fun edge(y: Int) = 3 + (y - 12) * 0.62
    b.ink(Ink.INDIGO) { for (y in 13..24) for (x in 0..24) if (abs(x - 12) < edge(y)) b.put(x, y, 0.13) }
    b.ink(Ink.AMBER) {
        for (i in 0..3) {
            val q = (i + run % 1.0) / 4
            val y = 12.5 + 12 * q * q
            val w = 3.4 + (y - 12) * 0.62
            for (s in intArrayOf(-1, 1)) { b.dot(12 + s * w, y, 1.0); if (q > 0.5) b.dot(12 + s * (w + 1), y, 1.0) }
        }
    }
    b.ink(Ink.WHITE) { for (y in 14..24) if (Math.floorMod(y - tk(t, 60.0), 5) < 3) for (x in -(y - 13) / 8..(y - 13) / 8) b.put(12 + x, y, 0.7) }
    val m = part(AIRLINER, "WsoLl", 0, y0)
    b.off(wide(m))
    val blink = tk(t, 160.0) % 2 == 0
    b.art(AIRLINER, 0, y0, mapOf('W' to (Ink.WHITE at 0.62), 's' to (Ink.SKY at 0.9), 'L' to (Ink.CREAM at 1.0), 'l' to (Ink.RED at if (blink) 1.0 else 0.3)))
    b.ink(Ink.WHITE) { for (x in 10..14) b.set(x, y0 + 3, 0.95); for (x in intArrayOf(9, 10)) b.set(x, y0 + 4, 0.95) }
    b.ink(Ink.SILVER) { for (x in intArrayOf(9, 12, 15)) { b.put(x, y0 + 11, 0.5); for (y in 12..13) b.put(x, y0 + y, 1.0) } }
    val q = up(t, 900.0, 450.0) // smoke from the tyres
    if (q > 0 && q < 1) b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) b.disc(12 + s * (4 + 5 * q), 19.0 - 1.5 * q, 1.0 + 1.5 * q, 0.95 * (1 - q * q)) }
}

private fun runwayS(b: Buf, t: Double) { // two rows of lamps run together under the word
    val n = tk(t, 90.0)
    for (i in 0..5) for (s in intArrayOf(-1, 1)) {
        val hot = Math.floorMod(i - n, 6) == 0
        b.ink(if (hot) Ink.WHITE else Ink.AMBER) { val x = 12 + s * (2 + i); b.put(x, 18 + i, if (hot) 1.0 else 0.6); if (i > 2) b.put(x + s, 18 + i, if (hot) 1.0 else 0.6) }
    }
    b.ink(Ink.WHITE) { for (y in 18..23) if (Math.floorMod(y - n, 3) == 0) b.put(12, y, 0.8) }
}

// --- lightning: Zeus's fist holds a bolt, throws it, a new one strikes into it ------------------------------------------------------------------

private val FIST = listOf(
    "..FFFFFFFff........",
    ".FFFFFFFFfffGGgfff.",
    ".FFFFFFFoFFfGGgFFff",
    "..ooooooFFFfGGgFFff",
    ".FFFFFFFoFFfGGgFFff",
    ".FFFFFFFoFFfGGgFFff",
    "..ooooooFFFfGGgFFff",
    ".FFFFFFFoFFfGGgFFff",
    ".FFFFFFFoFFfGGgffff",
    "..oooooofffffggfff.",
    "..FFFFFFfff........",
    "...FFFFFff.........",
)

private fun zeus(b: Buf, t: Double) {
    // it draws back, then thrusts up: the bolt is gone; a new one strikes into the hand
    val dy = if (t < 480) 0 else if (t < 640) 2 else if (t < 780) -3 else if (t < 900) -1 else 0
    val fresh = t > 1060
    val fly = if (t in 640.0..1060.0) (t - 640) / 16 else 0.0
    val drop = if (fresh) rnd(-16 * (1 - up(t, 1060.0, 100.0))) else 0
    val bolt = Mask().poly(10.0, -1.0, 17.5, -1.0, 13.5, 5.0, 18.5, 5.0, 10.0, 14.0, 7.5, 14.0, 10.5, 8.5, 4.5, 8.5).rect(8, 13, 11, 22).poly(7.0, 21.5, 13.0, 21.5, 9.0, 25.5)
    val hum = tk(t, 70.0) % 3 == 0
    if (fly < 26) b.ink(Ink.YELLOW) { b.shade(bolt.shift(-rnd(fly * 0.25), dy + drop - rnd(fly)), if (hum) 0.8 else 1.0) }
    b.off(wide(part(FIST, "fFgGo", 5, 11 + dy)))
    b.art(FIST, 5, 11 + dy, mapOf('F' to (Ink.SKIN at 0.65), 'f' to (Ink.SKIN at 0.38), 'G' to (Ink.AMBER at 1.0), 'g' to (Ink.AMBER at 0.5)))
}

private fun zeusS(b: Buf, t: Double) { // bolts fly by under the word
    for (i in 0..1) { val x = rnd(((t + i * 480) % 960) / 960 * 26) - 4; b.ink(Ink.YELLOW) { b.sprite(listOf("###......", ".#####...", "...######", ".....####"), x, 18, 1.0) } }
}

// --- lightning: it strikes the rod on a tower, the tower lights up -------------------------------------------------------------------------------

private val STRIKE = listOf("...###..", "..###...", ".###....", "###.....", "########", ".....###", "...###..", ".###....", "##......")

private fun tower(b: Buf, t: Double) {
    val hits = doubleArrayOf(330.0, 940.0)
    val k = hits.indexOfLast { t >= it }
    val age = if (k >= 0) t - hits[k] else 9999.0
    val glow = 7 + age / 340 * 19 // the fire runs down the iron
    b.ink(Ink.SILVER) {
        for (y in 7..23) {
            val w = if (y < 10) 0.0 else 0.8 + 6.4 * Math.pow((y - 10) / 12.0, 1.7)
            val hot = abs(y - glow) < 2.6
            val v = if (hot) 1.0 else 0.6
            val n = rnd(w)
            b.ink(if (hot) Ink.YELLOW else Ink.SILVER) {
                for (x in -n..n) {
                    val u = abs(x)
                    val deck = y == 13 || y == 17 && u <= n + 1
                    val leg = u >= n - (if (y > 17) 2 else 1)
                    if (deck) b.put(12 + x, y, if (hot) 1.0 else 0.85)
                    else if (leg) b.put(12 + x, y, v)
                    else if (y < 17 && (x + y) % 2 == 0) b.put(12 + x, y, v * 0.45)
                    else if (y == 18) b.put(12 + x, y, v * 0.5) // the arch between the legs
                }
                if (y == 13 || y == 17) for (s in intArrayOf(-1, 1)) b.put(12 + s * (n + 1), y, if (hot) 1.0 else 0.85)
            }
        }
    }
    // a fat bolt into its tip, once from each side
    if (age < 340) {
        val bolt = mask { x, y -> STRIKE.getOrNull(y)?.getOrNull(if (k == 0) x - 13 else 11 - x) == '#' }
        b.ink(Ink.YELLOW) { b.fill(bolt, if (tk(age, 60.0) % 3 == 1) 0.8 else 1.0) }
    } else if (k >= 0) b.ink(Ink.RED) { b.set(12, 7, 1.0) }
}

private fun towerS(b: Buf, t: Double) { // a cloud over the word, now and then a bolt out of it
    val on = t % 800 in 300.0..520.0
    val dx = rnd(2 * sin(t / 420))
    b.ink(Ink.INDIGO) { b.shade(Mask().ellipse(12.0 + dx, 2.4, 7.5, 1.9).circle(10.0 + dx, 1.8, 1.8), if (on) 0.8 else 0.45) }
    if (on) b.ink(Ink.YELLOW) { for (x in intArrayOf(8, 15)) b.sprite(listOf("..#", ".##", "##.", ".#."), x + dx, 4, 1.0) }
}

// --- lightning: a Tesla coil winds itself up and throws arcs ---------------------------------------------------------------------------------------

/** A crooked arc from one point to another, another way at each [n]. */
private fun Buf.arc(x0: Double, y0: Double, x1: Double, y1: Double, n: Int, wild: Double, v: Double) {
    var px = x0
    var py = y0
    val len = hypot(x1 - x0, y1 - y0)
    for (i in 1..4) {
        val q = i / 4.0
        val k = if (i == 4) 0.0 else (hash(n * 7 + i) - 0.5) * wild
        val x = x0 + (x1 - x0) * q - (y1 - y0) / len * k
        val y = y0 + (y1 - y0) * q + (x1 - x0) / len * k
        line(rnd(px), rnd(py), rnd(x), rnd(y), v)
        px = x
        py = y
    }
}

private fun tesla(b: Buf, t: Double) {
    val charge = up(t, 60.0, 400.0)
    val live = t > 420
    val n = tk(t, 90.0)
    b.ink(Ink.SILVER) { b.shade(Mask().rect(6, 22, 18, 24).rect(8, 21, 16, 21), 0.5) }
    // the winding: turns of copper, light climbs up it
    for (y in 12..20) {
        val hot = (20 - y) / 8.0 <= charge && (!live || Math.floorMod(y + tk(t, 60.0), 4) == 0)
        b.ink(if (hot) Ink.YELLOW else Ink.ORANGE) { for (x in 10..14) b.put(x, y, if (y % 2 == 0) (if (hot) 1.0 else 0.7) else 0.2) }
    }
    // the ring on top
    val ring = Mask().ellipse(12.0, 9.5, 6.6, 2.4)
    b.ink(Ink.SILVER) { b.shade(ring, if (live) 0.85 else 0.5) }
    for (x in 9..15) b.set(x, 9, 0.15)
    if (!live) return
    b.ink(Ink.VIOLET) {
        val big = t in 900.0..1250.0
        for (s in intArrayOf(-1, 1)) {
            b.arc(12 + s * 6.5, 9.0, 12 + s * 12.0, 10 + 8 * (hash(n + s) - 0.3), n + s * 3, 5.0, 1.0)
            b.arc(12 + s * 4.5, 7.0, 12 + s * (7.0 + 3 * hash(n + 9 + s)), 1.5, n * 2 + s, 5.0, if (big || n % 2 == 0) 1.0 else 0.5)
            if (big) b.arc(12 + s * 6.0, 11.0, 12 + s * 7.0, 21.0, n * 3 + s, 4.0, 0.9)
        }
        if (n % 3 != 0) b.arc(12.0, 7.0, 12 + 3 * (hash(n + 40) - 0.5), 0.0, n * 5, 5.0, 1.0)
    }
}

private fun teslaS(b: Buf, t: Double) { // two balls under the word, a spark jumps between them
    for (s in intArrayOf(-1, 1)) b.ink(Ink.SILVER) { b.disc(12 + s * 7.0, 20.0, 1.9, 0.8); b.put(12 + s * 7, 23, 0.7) }
    val n = tk(t, 80.0)
    if (n % 5 != 4) b.ink(Ink.VIOLET) { b.arc(7.0, 20.0, 17.0, 20.0, n, 6.0, 1.0) }
}

// --- lightning: Thor's hammer falls, sparks, the sky strikes into it -------------------------------------------------------------------------------

private val MJOLNIR = listOf(
    "........LLL........",
    "........L.L........",
    "........LLL........",
    ".........b.........",
    "........bBb........",
    "........Bbb........",
    "........bBb........",
    "........Bbb........",
    "........bBb........",
    "..wwwwwwwwwwwwwww..",
    ".wWWWWWWWWWWWWWWWw.",
    "wWWWWWWWWWWWWWWWWSs",
    "wWWoWWooWooWWWoWSSs",
    "wWWoWoWWoWWoWWoWSSs",
    "wWWoWWooWooWWWoWSSs",
    "wWWWWWWWWWWWWWWWSSs",
    ".wSSSSSSSSSSSSSSSs.",
    "..sssssssssssssss..",
)

private fun hammer(b: Buf, t: Double) {
    val fall = up(t, 0.0, 330.0)
    val jolt = if (t in 330.0..390.0) 1 else if (t in 390.0..450.0) -1 else 0
    val y0 = 4 + rnd(-13 * (1 - fall * fall)) + jolt
    val call = t in 880.0..1240.0
    val fl = call && tk(t - 880, 60.0) % 2 == 0
    b.art(MJOLNIR, 3, y0, mapOf('W' to (Ink.SILVER at if (fl) 1.0 else 0.72), 'w' to (Ink.WHITE at 1.0), 'S' to (Ink.SILVER at 0.5), 's' to (Ink.SILVER at 0.35), 'b' to (Ink.BROWN at 0.5), 'B' to (Ink.BROWN at 0.95), 'L' to (Ink.AMBER at 0.8)))
    if (t > 880) b.ink(Ink.CYAN) { for (r in 12..14) for (x in 0..18) if (MJOLNIR[r][x] == 'o') b.set(3 + x, y0 + r, if (call) 0.0 else 0.95 - 0.1 * sin(t / 90)) } // the runes light up
    b.ink(Ink.SILVER) { for (x in 4..20) b.put(x, 23, 0.4) }
    val q = up(t, 330.0, 380.0)
    if (q > 0 && q < 1) b.ink(Ink.YELLOW) {
        for (s in intArrayOf(-1, 1)) for (i in 0..2) { val a = 0.25 + i * 0.42; val r = 9.5 + 5 * q; b.soft(12 + s * r * cos(a), 22 - r * sin(a) * 1.3, 12 + s * (r + 2.5) * cos(a), 22 - (r + 2.5) * sin(a) * 1.3, 1.0 - q * 0.6) }
    }
    if (call) b.ink(Ink.CYAN) {
        val n = tk(t, 90.0)
        for (s in intArrayOf(-1, 1)) { b.arc(12 + s * (3.0 + 2 * hash(n)), 0.0, 12.0 + s, 7.0, n + s, 5.0, 1.0); if (fl) b.arc(12 + s * 4.0, 11.0, 12 + s * 11.0, 6.0, n * 3 + s, 4.0, 1.0) }
    }
}

private fun hammerS(b: Buf, t: Double) { // a hammer knocks under the word, sparks
    val u = t % 620
    val down = u > 330
    val dy = if (down) 0 else -1
    b.ink(Ink.SILVER) { b.sprite(listOf("#######", "#######", "#######"), 8, 20 + dy, if (down) 1.0 else 0.75) }
    b.ink(Ink.BROWN) { for (y in 18..19) b.put(11, y + dy, 1.0) }
    b.ink(Ink.SILVER) { for (x in 8..16) b.put(x, 24, 0.5) }
    if (u in 330.0..480.0) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { b.put(11 + s * 5, 22, 1.0); b.put(11 + s * 6, 21, 1.0); b.put(11 + s * 7, 20, 0.8) } }
}

// --- camera: a strip of photo-booth pictures slides out ------------------------------------------------------------------------------------------------

private val FACES = listOf(
    listOf("..#####..", ".#######.", "##o###o##", "##o###o##", "#########", "#o#####o#", "##ooooo##", ".#######.", "..#####.."), // a smile
    listOf("..#####..", ".#######.", "#o#####o#", "##o###o##", "#o#####o#", "#########", "#ooooooo#", ".##rrr##.", "..#rrr#.."), // the tongue out
    listOf("..#####..", ".#######.", "##o######", "##o##ooo#", "#########", "#########", "#o#####o#", ".#ooooo#.", "..#####.."), // a wink
    listOf("..#####..", ".#oo#oo#.", "##oo#oo##", "#########", "#########", "###ooo###", "###ooo###", ".##ooo##.", "..#####.."), // oh!
)

private fun strip(b: Buf, t: Double) {
    // two pictures in sight; the strip runs down by one, twice
    val y0 = rnd(-22 * (1 - ease(up(t, -80.0, 280.0))) + 12 * ease(up(t, 560.0, 190.0)) + 12 * ease(up(t, 1060.0, 190.0)))
    b.ink(Ink.CREAM) { for (y in 0..min(24, y0 + 24)) for (x in intArrayOf(4, 5, 19, 20)) b.put(x, y, 0.35) }
    for (i in 0..3) {
        val top = 12 * (1 - i) + y0
        b.ink(Ink.CREAM) { for (x in 4..20) b.put(x, top + 12, 0.35) }
        val age = if (i < 2) t else t - (560 + (i - 2) * 500)
        for (r in 0..8) for (c in 0..8) {
            val ch = FACES[i][r][c]
            if (ch == '#') b.ink(if (i % 2 == 0) Ink.SKIN else Ink.YELLOW) { b.put(8 + c, top + 2 + r, if (age < 130) 0.6 else 0.95) }
            if (ch == 'r') b.ink(Ink.RED) { b.put(8 + c, top + 2 + r, 0.45) }
        }
    }
}

private fun stripS(b: Buf, t: Double) { // little pictures go by under the word
    val off = tk(t, 110.0)
    b.ink(Ink.CREAM) {
        for (x in 3..21) {
            val c = Math.floorMod(x + off, 8)
            b.put(x, 17, 0.5); b.put(x, 23, 0.5)
            if (c == 7) { for (y in 18..22) b.put(x, y, 0.5); continue }
            if (c in 1..5) for (y in 18..22) { val hole = y == 19 && (c == 2 || c == 4) || y == 21 && c in 2..4; if (!hole && !((c == 1 || c == 5) && (y == 18 || y == 22))) b.put(x, y, 1.0) }
        }
    }
}

// --- camera: one on the wall looks left, looks right, then at us -----------------------------------------------------------------------------------------

private fun spy(b: Buf, t: Double) {
    // the yaw: -1 to the left, 1 to the right, 0 straight at us
    val yaw = if (t < 820) -1.15 + 2.3 * ease(up(t, 260.0, 420.0)) else 1.15 * (1 - ease(up(t, 820.0, 240.0)))
    val look = t > 1060
    val s = sin(yaw)
    val c = cos(yaw)
    val cy = 13.5
    val fx = 12 + s * 7.5 // the middle of the front
    val bx = 12 - s * 7.5
    val w = 1.4 + 6.4 * c // half its width
    b.ink(Ink.SILVER) { b.shade(Mask().rect(7, 0, 17, 2).rect(11, 3, 13, 6), 0.5) } // the bracket
    val body = mask { x, y -> abs(y - cy) <= 5.6 && x >= min(fx, bx) - 1.6 && x <= max(fx, bx) + 1.6 || abs(y - cy) <= 5.6 && abs(x - fx) <= w }
    body.add(mask { x, y -> y - cy >= -7.3 && y - cy < -5.5 && x >= min(fx - w, bx - 1.6) - 0.6 && x <= max(fx + w, bx + 1.6) + 0.6 }) // the hood
    b.ink(Ink.SILVER) { b.shade(body, 0.4) }
    val edge = mask { x, y -> abs(x - fx) <= w && abs(y - cy) <= 5.6 }
    b.off(edge)
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (edge[x, y] && (abs(x - fx) > w - 1.05 || abs(y - cy) > 4.6)) b.set(x, y, 0.85) } }
    // the lens: a ring, the dark glass, a light in it
    val zoom = if (look && t < 1200) 0.8 else 1.0
    Grid.each { x, y ->
        val r = hypot((x - fx) / max(0.16, c), y - cy)
        if (!edge[x, y]) return@each
        if (r <= 4.1 && r > 2.9) b.ink(Ink.CYAN) { b.set(x, y, 0.7) }
        if (r <= 1.7 * zoom) b.ink(if (look) Ink.RED else Ink.CYAN) { b.set(x, y, 1.0) }
    }
    if (look) b.ink(Ink.RED) { if (tk(t, 120.0) % 2 == 0) { b.disc(12.0, 22.0, 1.2, 1.0) } }
}

private fun spyS(b: Buf, t: Double) { // a lens under the word looks left and right
    val x = 12 + rnd(5 * clamp(1.6 * sin(t / 420), -1.0, 1.0))
    b.ink(Ink.SILVER) { for (xx in 4..20) for (y in 17..23) if (xx == 4 || xx == 20 || y == 17 || y == 23) b.put(xx, y, 0.6) }
    b.ink(Ink.CYAN) { for (dy in -1..1) for (dx in -2..2) if (abs(dx) + abs(dy) < 3) b.put(x + dx, 20 + dy, 0.8) }
    b.ink(Ink.RED) { b.set(x, 20, 1.0) }
}

// --- camera: the blades of the lens close to a point, click, and open -------------------------------------------------------------------------------------

/** How far [x], [y] is out of the hexagon of size [s] turned by [a] on each side, in turn from 0 to 5; the blade there, or -1 in the hole. */
private fun blade(x: Double, y: Double, s: Double, a: Double, seam: BooleanArray): Int {
    val d = DoubleArray(6) { i -> x * cos(a + i * PI / 3) + y * sin(a + i * PI / 3) - s }
    seam[0] = false
    for (i in 0..5) if (d[i] > 0 && d[(i + 5) % 6] <= 0) { seam[0] = d[(i + 5) % 6] > -0.85; return i }
    return -1
}

private fun iris(b: Buf, t: Double) {
    val shut = ease(up(t, 420.0, 260.0)) * (1 - ease(up(t, 820.0, 380.0)))
    val s = 7.4 - 7.0 * shut
    val a = 0.25 + 1.0 * shut
    val seam = BooleanArray(1)
    Grid.each { x, y ->
        val px = x - 12.0
        val py = y - 12.0
        val r = hypot(px, py)
        if (r > 10.9) { b.ink(Ink.SILVER) { b.put(x, y, if (Math.floorMod(rnd(atan2(py, px) * 24 / PI), 3) == 0) 0.35 else 0.9) }; return@each }
        if (r > 10.0) return@each
        val n = blade(px, py, s, a, seam)
        if (n < 0) { if (hypot(px + 2.6, py + 2.6) < 1.3 * (1 - shut)) b.ink(Ink.CYAN) { b.put(x, y, 1.0) }; return@each }
        if (seam[0]) return@each
        b.ink(if (n % 2 == 0) Ink.SILVER else Ink.SKY) { b.put(x, y, if (n % 2 == 0) 0.75 else 0.36) }
    }
    if (t in 680.0..800.0) b.ink(Ink.WHITE) { b.plus(12, 12, 1.0); for (k in 2..4) { b.put(12 + k, 12, 1.0 - k * 0.2); b.put(12 - k, 12, 1.0 - k * 0.2); b.put(12, 12 + k, 1.0 - k * 0.2); b.put(12, 12 - k, 1.0 - k * 0.2) } }
}

private fun irisS(b: Buf, t: Double) { // the corners of a frame close in on a point over the word, click
    val u = t % 900
    val k = if (u < 500) rnd(4 - 3 * ease(u / 500)) else if (u < 640) 1 else 4
    b.ink(Ink.SILVER) { for (s in intArrayOf(-1, 1)) { for (y in 1..6) b.put(12 + s * (k + 3), y, 0.95); for (x in 1..2) { b.put(12 + s * (k + 3 - x), 1, 0.95); b.put(12 + s * (k + 3 - x), 6, 0.95) } } }
    b.ink(if (u in 500.0..640.0) Ink.YELLOW else Ink.RED) { for (x in 12..12) for (y in 3..4) b.put(x, y, 1.0); if (u in 500.0..640.0) for (s in intArrayOf(-1, 1)) for (y in 3..4) b.put(12 + s, y, 1.0) }
}

// --- camera: an old one on a tripod, the photographer under the cloth, magnesium flares -------------------------------------------------------------------------

private val OLDCAM = listOf(
    ".......................",
    ".......................",
    "...........SSSSSSS.....",
    "..............h........",
    "..............hh.......",
    "..WW...........h.......",
    "..WWb.b.b.WW...hh......",
    ".lWWbbbbbbWWccccccc....",
    "llWWbbbbbbWWcCcccccc...",
    "llWWbbbbbbWWcCCcccccc..",
    ".lWWbbbbbbWWccCccccccc.",
    "..WWb.b.b.WWccCCcccccc.",
    "..WW......WWcccCccccccc",
    "..WWWWWWWWWWcccCccccccc",
    "......WWW...cccccccccc.",
    ".....Ws.W....cccccccc..",
    ".....W.sW.......pppp...",
    "....W..s.W......pppp...",
    "....W..s.W......pp.pp..",
    "...W...s..W.....pp.pp..",
    "...W...s..W.....pp.pp..",
    "..W....s...W....pp.pp..",
    "..W....s...W...ppp.ppp.",
)

private fun tripod(b: Buf, t: Double) {
    val flare = t in 760.0..960.0
    b.art(OLDCAM, 1, 1, mapOf('W' to (Ink.BROWN at 0.95), 'b' to (Ink.SILVER at if (flare) 0.7 else 0.4), 'l' to (Ink.CYAN at 1.0), 'c' to (Ink.INDIGO at if (flare) 0.6 else 0.3), 'C' to (Ink.INDIGO at 0.65), 's' to (Ink.BROWN at 0.5), 'p' to (Ink.SILVER at 0.7), 'h' to (Ink.SKIN at 0.9), 'S' to (Ink.SILVER at 1.0)))
    val cx = 15.0
    if (t < 760) { // a spark runs to the powder
        b.ink(Ink.ORANGE) { if (t > 450 && tk(t, 60.0) % 2 == 0) b.put(15, 2, 1.0); for (x in 13..17) b.put(x, 2, 0.45) }
    } else {
        val q = up(t, 760.0, 240.0)
        if (q < 1) { b.ink(Ink.YELLOW) { for (i in 0..8) { val a = -PI * i / 8; b.soft(cx + 3 * cos(a), 2 + 3 * sin(a), cx + (4 + 5 * q) * cos(a), 2 + (4 + 5 * q) * sin(a), 1.0 - q * 0.5) } }; b.ink(Ink.WHITE) { b.disc(cx, 1.5, 3.4 * (1 - q * 0.4), 1.0) } }
        val p = up(t, 960.0, 700.0) // the smoke
        if (p > 0) b.ink(Ink.SILVER) { b.disc(cx - 1 + p, 2.0 - 2 * p, 1.6 + 1.2 * p, 0.55 * (1 - p)) }
    }
}

private fun tripodS(b: Buf, t: Double) { // the flash pan over the word: pff
    val u = t % 1000
    b.ink(Ink.SILVER) { for (x in 8..16) b.put(x, 5, 0.9); for (y in 6..7) b.put(12, y, 0.7) }
    if (u < 520) b.ink(Ink.ORANGE) { for (x in 10..14) b.put(x, 4, 0.5); b.put(10 + tk(u, 104.0), 4, 1.0) }
    else { val q = (u - 520) / 480; b.ink(Ink.YELLOW) { b.disc(12.0, 3.0 - q, 2.6 - q * 0.6, 1.0 - q); if (q < 0.4) for (s in intArrayOf(-1, 1)) { b.line(12 + s * 4, 3, 12 + s * 6, 2, 1.0); b.line(12 + s * 3, 1, 12 + s * 4, 0, 1.0) } } }
}

// --- crown: a throne, light climbs its back to the crest ----------------------------------------------------------------------------------

private val THRONE = listOf(
    ".........J.........",
    "....J...JJJ...J....",
    "...JJJ.WWWWW.JJJ...",
    "....W.WWWWWWW.W....",
    "....WWWoooooWWW....",
    "....WWoRRRRRoWW....",
    "....WWoRRRRRoWW....",
    "....WWoRRrRRoWW....",
    "....WWoRRRRRoWW....",
    "....WWoRrRrRoWW....",
    "....WWoRRRRRoWW....",
    "....WWoRRrRRoWW....",
    "JJJ.WWoRRRRRoWW.JJJ",
    "WWWoWWoRRRRRoWWoWWW",
    "oWWoooooooooooooWWo",
    ".WWoRRRRRRRRRRRoWW.",
    ".WWoRRRRRRRRRRRoWW.",
    ".WWoooooooooooooWW.",
    ".WWWWWWWWWWWWWWWWW.",
    ".WWwWWwWWwWWwWWwWW.",
    ".WWWWWWWWWWWWWWWWW.",
    ".WW.............WW.",
    ".WW.............WW.",
)

private fun throne(b: Buf, t: Double) {
    val dy = rnd(-9 * (1 - ease(up(t, 0.0, 220.0))))
    b.art(THRONE, 3, 1 + dy, mapOf('W' to (Ink.AMBER at 0.5), 'w' to (Ink.AMBER at 0.15), 'J' to (Ink.YELLOW at 0.75), 'R' to (Ink.RED at 0.34), 'r' to (Ink.YELLOW at 0.8)))
    // the light: a bright band up the gold and the velvet, what it passed stays brighter
    val q = up(t, 380.0, 620.0)
    if (q > 0) for (r in THRONE.indices) for (c in THRONE[r].indices) {
        val ch = THRONE[r][c]
        val d = r - (23 - 25 * q)
        if (ch !in "WRJ" || d < -1.5) continue
        b.ink(if (ch == 'R') Ink.RED else Ink.YELLOW) { b.set(3 + c, 1 + r, if (d < 2.5) 1.0 else if (ch == 'R') 0.42 else if (ch == 'J') 0.95 else 0.7) }
    }
    if (t > 980) b.ink(Ink.WHITE) {
        val v = 0.6 + 0.4 * cos((t - 980) / 90)
        for (x in intArrayOf(12, 7, 17)) b.set(x, if (x == 12) 2 else 3, 1.0)
        for (s in intArrayOf(-1, 1)) { b.put(12 + s * 3, 1, v); b.put(12 + s * 2, 0, v) }
    }
}

private fun throneS(b: Buf, t: Double) { // a velvet cushion under the word, a crown on it
    val dy = rnd(0.7 * sin(t / 230))
    b.ink(Ink.YELLOW) { b.sprite(listOf("#..#..#", "#######", "#######"), 9, 18 + dy, 1.0) }
    for (i in 0..2) b.ink(Ink.RED) { b.set(10 + i * 2, 20 + dy, if (tk(t, 160.0) % 3 == i) 1.0 else 0.2) }
    b.ink(Ink.RED) { for (x in 7..17) { b.put(x, 22, 0.75); b.put(x, 23, 0.45) } }
}

// --- crown: the sword comes out of the stone ------------------------------------------------------------------------------------------------

private fun Buf.sword(y0: Int) {
    ink(Ink.AMBER) {
        for (x in 11..13) for (y in 0..1) put(x, y0 + y, 1.0)
        for (y in 2..4) { put(11, y0 + y, 0.35); put(12, y0 + y, 0.9); put(13, y0 + y, 0.35) }
        for (x in 6..18) { put(x, y0 + 5, 1.0); if (x in 7..17) put(x, y0 + 6, 0.55) }
        put(6, y0 + 4, 0.9)
        put(18, y0 + 4, 0.9)
    }
    ink(Ink.ICE) { for (y in 7..15) { put(11, y0 + y, 0.95); put(12, y0 + y, 0.35); put(13, y0 + y, 0.7) }; put(12, y0 + 16, 0.9) }
}

private fun excalibur(b: Buf, t: Double) {
    val tug = if (t in 300.0..520.0 && tk(t, 55.0) % 2 == 0) 1 else 0
    val out = ease(up(t, 540.0, 420.0))
    val y0 = 5 - tug - rnd(8 * out)
    b.sword(y0)
    // the rock in front, its cleft lit while the sword comes out
    val rock = Mask().poly(0.0, 24.5, 2.0, 18.0, 6.0, 15.6, 18.0, 15.6, 22.0, 18.5, 24.5, 24.5)
    val cracks = Mask().seg(7.0, 18.0, 4.0, 22.0).seg(17.0, 18.0, 18.0, 21.0).seg(18.0, 21.0, 16.0, 24.0)
    b.off(rock)
    b.ink(Ink.INDIGO) { b.shade(rock, 0.42, cracks, over = true) }
    b.ink(Ink.YELLOW) { for (x in 11..13) b.set(x, 16, if (t > 300) 1.0 else 0.0); if (out > 0) for (x in 10..14) b.set(x, 17, 0.9 * out) }
    // a glint runs up the blade
    if (t > 960) {
        val g = (t - 960) / 28
        b.ink(Ink.WHITE) { for (y in 7..15) if (abs(15 - y - g) < 1.6) for (x in 11..13) b.set(x, y0 + y, 1.0) }
    }
    val q = up(t, 800.0, 600.0)
    if (q > 0 && q < 1) b.ink(Ink.YELLOW) {
        for (s in intArrayOf(-1, 1)) for (i in 0..1) { val a = 0.45 + i * 0.5; val r = 4 + 4 * q; b.soft(12 + s * r * cos(a), 15 - r * sin(a), 12 + s * (r + 3.5) * cos(a), 15 - (r + 3.5) * sin(a), 1 - q * q) }
    }
}

private fun excaliburS(b: Buf, t: Double) { // a sword lies under the word, light runs to its point
    val g = (t % 900) / 900 * 24
    b.ink(Ink.AMBER) { for (x in 3..6) b.put(x, 20, 0.9); for (y in 18..22) b.put(7, y, 1.0) }
    b.ink(Ink.ICE) { for (x in 8..21) for (y in 19..21) if (x < 20 || y == 20) b.put(x, y, if (abs(x - g) < 2) 1.0 else if (y == 20) 0.35 else 0.65) }
}

// --- crown: the king's knight lifts his visor and looks out -----------------------------------------------------------------------------------

private val HELM = listOf(
    "......DDDDD......",
    "....DDDDDDDDD....",
    "...DDDDDLDDDDD...",
    "..DDDDDDLDDDDDD..",
    ".DDDDDDDLDDDDDDD.",
    ".DDDDDDDLDDDDDDD.",
    ".DDDDDDDLDDDDDDD.",
    ".DoooooooooooooD.",
    ".DoooooooooooooD.",
    ".DoooooooooooooD.",
    ".DoooooooooooooD.",
    ".DoooooooooooooD.",
    ".DoooooooooooooD.",
    "..DoooooooooooD..",
    "..DDoooooooooDD..",
    "...DDDDDDDDDDD...",
    ".GGGGGGGGGGGGGGG.",
    "GGGGGGGGGGGGGGGGG",
)
private val VISOR = listOf(
    "LLLLLLLLLLLLLLLLL",
    "LLLLLLLLLLLLLLLLL",
    "LLooooooLooooooLL",
    ".VVooooVLVooooVV.",
    ".VVVVVVVLVVVVVVV.",
    ".VVoVoVVLVVoVoVV.",
    ".VVoVoVVLVVoVoVV.",
    "..VoVoVVLVVoVoV..",
    "...VVVVVLVVVVV...",
    "....VVVVLVVVV....",
    "......VVLVV......",
)
private val SQUIRE = listOf(".SSSSSSSSSSS.", ".SEESSSSSEES.", ".SEoSSSSSEoS.", ".SSSSSSSSSSS.", "..SoSSSSSoS..", "...SoooooS...", "....SSSSS....")

private fun knight(b: Buf, t: Double) {
    val k = rnd(7 * ease(up(t, 480.0, 180.0)) * (1 - ease(up(t, 1340.0, 130.0))))
    // the plume falls back over the helmet
    b.ink(Ink.RED) {
        val sway = 0.8 * sin(t / 190)
        b.shade(Mask().seg(12.0, 3.6, 16.0, 1.8, 3.4).seg(16.0, 1.8, 20.0, 4.0 + sway * 0.4, 3.6).seg(20.0, 4.0 + sway * 0.4, 22.0, 9.0 + sway, 2.6), 0.8)
    }
    b.off(wide(part(HELM, "DL", 4, 5)))
    b.art(HELM, 4, 5, mapOf('D' to (Ink.SILVER at 0.4), 'L' to (Ink.SILVER at 0.8), 'G' to (Ink.SILVER at 0.3)))
    // a face in the dark of it
    val shut = t in 900.0..980.0 || t in 1100.0..1170.0
    if (k > 1) b.art(SQUIRE, 6, 13, mapOf('S' to (Ink.SKIN at 0.5), 'E' to (Ink.WHITE at if (shut) 0.5 else 1.0)))
    // the visor: two slits, a ridge, breathing holes; up, we see only its upper part
    val rows = if (k > 4) VISOR.take(7) else VISOR
    b.off(wide(part(rows, "LVo", 4, 11 - k)))
    b.art(rows, 4, 11 - k, mapOf('L' to (Ink.WHITE at 1.0), 'V' to (Ink.SILVER at 0.6)))
}

private fun knightS(b: Buf, t: Double) { // a shield with a cross under the word, light slides over it
    val g = tk(t, 70.0) % 14
    val l = listOf("#########", "#########", "#########", ".#######.", "..#####..", "...###...", "....#....")
    for (r in l.indices) for (c in l[r].indices) if (l[r][c] == '#') {
        val cross = c == 4 || r == 2
        b.ink(if (cross) Ink.YELLOW else Ink.RED) { b.put(8 + c, 17 + r, if (c + r == g) 1.0 else if (cross) 0.95 else 0.4) }
    }
}

// --- crown: the king of beasts roars ------------------------------------------------------------------------------------------------------------

private val LION_CALM = listOf(
    "...FFFFFFF...",
    "..FFFFFFFFF..",
    ".FooFFFFFooF.",
    ".FFooFFFooFF.",
    ".FFooFFFooFF.",
    ".FFFFFFFFFFF.",
    ".FFFFFFFFFFF.",
    "..FFoooooFF..",
    ".WWWWoooWWWW.",
    "WWWWWWoWWWWWW",
    "WWoWWWoWWWoWW",
    ".WWoooWoooWW.",
    "..WWWWWWWWW..",
    "....WWWWW....",
)
private val LION_ROAR = listOf(
    "...FFFFFFF...",
    ".ooFFFFFFFoo.",
    ".FFooFFFooFF.",
    ".FFFFoooFFFF.",
    ".WWWWWoWWWWW.",
    "WWWWWWWWWWWWW",
    "WWWoooooooWWW",
    "WoWWoooooWWoW",
    "WooWoooooWooW",
    "FooooRRRooooF",
    "FoooRRRRRoooF",
    "FooWRRRRRWooF",
    "FFoWWRRRWWoFF",
    ".FFoooooooFF.",
    "..FFFFFFFFF..",
    "...FFFFFFF...",
)

private fun lion(b: Buf, t: Double) {
    val roar = t in 560.0..1380.0
    val shake = if (roar) 0.5 * sin(t / 22) else 0.0
    // the mane: locks all round like the points of a crown
    b.ink(Ink.ORANGE) {
        Grid.each { x, y ->
            val a = atan2(y - 12.0, x - 12.0 - shake)
            val r = hypot(x - 12.0 - shake, y - 12.0)
            val lock = abs(sin(a * 7 + 0.2 * sin(t / 200)))
            val far = (if (roar) 12.8 else 11.8) - 3.2 * (1 - lock)
            if (r <= far) b.put(x, y, if (lock < 0.25 && r > 8) 0.1 else if (r > far - 1.5) 0.72 else 0.36)
        }
    }
    b.ink(Ink.AMBER) { for (s in intArrayOf(-1, 1)) { b.off(Mask().circle(12 + s * 6.5, 4.5, 2.8)); b.shade(Mask().circle(12 + s * 6.5, 4.5, 2.0).cut(12 + s * 6, 5), 0.8) } }
    val rows = if (roar) LION_ROAR else LION_CALM
    val y0 = if (roar) 5 else 6
    b.off(wide(part(rows, "FWoR", 6, y0)))
    b.art(rows, 6, y0, mapOf('F' to (Ink.YELLOW at 0.7), 'W' to (Ink.CREAM at 1.0), 'R' to (Ink.RED at 0.5)))
}

private fun lionS(b: Buf, t: Double) { // two paws under the word put out their claws
    val u = t % 700
    val out = if (u < 260) 0 else if (u < 340 || u > 620) 1 else 2
    for (s in intArrayOf(-1, 1)) {
        val cx = 12 + s * 5
        b.ink(Ink.AMBER) { b.sprite(listOf(".#####.", "#######", "#######", "##.#.##"), cx - 3, 17, 0.7) }
        b.ink(Ink.WHITE) { for (i in -1..1) for (k in 0 until out) b.put(cx + i * 2, 21 + k, 1.0 - k * 0.2) }
    }
}

// --- blood: a bag on its hook drips through the tube -----------------------------------------------------------------------------------------------

private val HEART_LABEL = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")

private fun bag(b: Buf, t: Double) {
    val sway = if (t < 400) rnd(1.2 * sin(t / 70) * (1 - t / 400)) else 0
    val level = 4 + rnd(5 * up(t, 300.0, 1200.0))
    b.ink(Ink.SILVER) { for (y in 0..1) b.put(12 + sway, y, 0.9); for (x in 10..14) b.put(x + sway, 1, 0.9) }
    val skin = mask { x, y -> val u = abs(x - 12 - sway); y in 2..16 && u <= 7 - (if (y == 2 || y == 16) 1 else 0) - (if (y == 16) 1 else 0) }
    val inner = mask { x, y -> val u = abs(x - 12 - sway); y in 3..15 && u <= 6 && !(y == 15 && u == 6) }
    b.ink(Ink.ICE) { Grid.each { x, y -> if (skin[x, y] && !inner[x, y]) b.put(x, y, if (x < 12) 1.0 else 0.75) } }
    b.ink(Ink.RED) { Grid.each { x, y -> if (inner[x, y] && y >= level) b.put(x, y, if (y == level) 0.85 else if (x - sway == 7) 0.7 else 0.42) } }
    // the label with a heart
    b.ink(Ink.WHITE) { for (y in 7..14) for (x in 8..16) b.set(x + sway, y, 0.95) }
    b.ink(Ink.RED) { for (r in HEART_LABEL.indices) for (c in HEART_LABEL[r].indices) if (HEART_LABEL[r][c] == '#') b.set(9 + c + sway, 8 + r, 0.18) }
    // the chamber: a drop swells, falls, another; the tube runs away from it
    b.ink(Ink.ICE) { for (y in 17..22) for (x in intArrayOf(9, 15)) b.put(x, y, 0.8); for (x in 10..14) b.put(x, 22, 0.8); b.put(12, 17, 0.8) }
    b.ink(Ink.RED) {
        for (x in 10..14) b.set(x, 21, 0.55)
        b.put(12, 23, 0.8)
        b.put(12, 24, 0.8)
        val u = (t % 440) / 440
        b.disc(12.0, 18 + 2.6 * max(0.0, u - 0.4) / 0.6, 0.5 + 0.5 * min(1.0, u * 2), 1.0)
    }
}

private fun bagS(b: Buf, t: Double) { // drops fall one after another under the word
    val l = listOf("..#..", ".###.", "#####", "#####", ".###.")
    for (i in 0..2) {
        val u = ((t + i * 270) % 810) / 810
        val y = 16 + rnd(5 * u * u)
        if (u < 0.92) b.ink(Ink.RED) { for (r in l.indices) if (y + r >= 17) for (c in l[r].indices) if (l[r][c] == '#') b.put(4 + i * 6 + c, y + r, if (r == 2 && c == 1) 1.0 else 0.7) }
    }
}

// --- blood: a mosquito sits down and fills its belly ------------------------------------------------------------------------------------------------

private fun mosquito(b: Buf, t: Double) {
    val dy = rnd(-5 * (1 - ease(up(t, 0.0, 260.0))))
    val full = ease(up(t, 420.0, 800.0))
    val hum = t < 260 || t > 1380
    // skin
    b.ink(Ink.SKIN) { for (x in 0..24) { val h = 22 + (if (abs(x - 12) > 7) 1 else 0); for (y in h..24) b.put(x, y, if (y == h) 0.7 else 0.3) } }
    // a wing folded back over it
    val a = if (hum && tk(t, 45.0) % 2 == 0) -0.95 else -0.42
    val wing = turned(10.5, 8.0 + dy, a) { u, v -> val p = (u - 6.0) / 6.4; val q = v / 2.3; p * p + q * q <= 1 }
    val vein = turned(10.5, 8.0 + dy, a) { u, v -> abs(v) < 0.5 && u > 1 }
    b.ink(Ink.ICE) { Grid.each { x, y -> if (wing[x, y]) b.put(x, y, if (vein[x, y]) 0.2 else 0.55) } }
    // legs, bent high
    b.ink(Ink.SILVER) {
        for ((k, f) in listOf(8 to 8, 13 to 13, 18 to 20).withIndex()) {
            val knee = 14.0 + dy + (if (k == 2) 1 else 0)
            b.soft(10.5 + k * 0.5, 11.0 + dy, f.first + 0.0, knee, 0.5)
            b.soft(f.first + 0.0, knee, f.second + 0.0, 21.5 + dy, 0.5)
        }
    }
    // the belly, thin, then a great red drop
    val belly = turned(12.0, 10.5 + dy, 0.2 + 0.1 * full) { u, v -> val p = (u - 4.5 - full * 0.5) / (5.4 + 0.6 * full); val q = v / (1.3 + 2.9 * full); p * p + q * q <= 1 }
    b.off(wide(belly))
    b.ink(Ink.RED) { b.shade(belly, 0.45 + 0.35 * full, over = true) }
    if (full > 0.7) b.ink(SHINE) { b.put(15, 10 + dy, 1.0); b.put(16, 9 + dy, 1.0) }
    b.front(Mask().circle(9.5, 9.0 + dy, 2.5), Ink.SILVER, 0.75)
    b.front(Mask().circle(5.6, 10.6 + dy, 1.7), Ink.SILVER, 0.8)
    b.ink(Ink.SILVER) { b.line(5, 12 + dy, 3, 22 + dy, 1.0); b.soft(4.5, 9.0 + dy, 1.5, 7.5 + dy, 0.7) }
    if (full > 0 && full < 1) b.ink(Ink.RED) { val u = (t % 180) / 180; b.dot(3.6 + 1.4 * u, 21.5 - 9.5 * u, 1.0) } // up it goes
}

private fun mosquitoS(b: Buf, t: Double) { // one hums about over the word
    val x = 12 + rnd(5 * sin(t / 390))
    val y = 3 + rnd(1.3 * sin(t / 170))
    val f = if (cos(t / 390) > 0) 1 else -1
    b.ink(Ink.ICE) { if (tk(t, 50.0) % 2 == 0) { b.put(x, y - 1, 0.9); b.put(x - f, y - 2, 0.9); b.put(x - f * 2, y - 2, 0.7) } else { b.put(x - f, y - 1, 0.9); b.put(x - f * 2, y - 1, 0.7) } }
    b.ink(Ink.RED) { for (i in 1..4) b.put(x - f * i, y + i / 3, 0.9) }
    b.ink(Ink.SILVER) { b.put(x, y, 1.0); b.put(x + f, y, 1.0); b.put(x + f * 2, y + 1, 0.9); b.put(x + f * 3, y + 2, 0.7); for (i in 0..2) b.put(x - f * i, y + 2, 0.5) }
}

// --- blood: the cells stream through a vessel, a white one among them ---------------------------------------------------------------------------------

/** A red cell: a fat rim, a dent in the middle; [flat] shows it from the side. */
private fun Buf.cell(cx: Double, cy: Double, a: Double, flat: Double) {
    val c = cos(a)
    val s = sin(a)
    fun far(x: Int, y: Int) = hypot(((x - cx) * c + (y - cy) * s) / 4.4, (-(x - cx) * s + (y - cy) * c) / (4.4 * flat))
    val body = mask { x, y -> far(x, y) <= 1 }
    off(wide(body))
    ink(Ink.RED) { Grid.each { x, y -> if (body[x, y]) set(x, y, if (far(x, y) < 0.5) 0.22 else if (x - cx + y - cy < -1) 1.0 else 0.68) } }
}

private fun cells(b: Buf, t: Double) {
    val beat = 0.6 * max(0.0, sin(t / 110))
    b.ink(Ink.ROSE) {
        for (x in 0..24) for (s in intArrayOf(-1, 1)) {
            val w = 12 + s * (9.4 + beat + 0.7 * sin(x * 0.45 + s - t / 200))
            for (y in 0..24) { val d = s * (y - w); if (d > 0) b.put(x, y, if (d <= 1) 0.5 else 0.16) }
        }
    }
    val run = t / 50 + sin(t / 110) // a push with every beat
    for (i in 0..4) b.cell(15.0 - i * 11 + run, 6.8, i * 1.3 + t / 900, if (i % 2 == 0) 0.95 else 0.7)
    for ((i, x) in doubleArrayOf(16.5, 5.0, -31.0).withIndex()) b.cell(x + run, 17.0, i * 1.9 - t / 800, if (i == 1) 0.95 else 0.7)
    // the white one rolls along, sees us and smiles
    val x = -8 + 20.5 * ease(up(t, 180.0, 560.0)) + 12 * ease(up(t, 1250.0, 700.0))
    if (x < -5) return
    val body = mask { xx, yy -> hypot(xx - x, yy - 16.0) <= 5.6 + 0.35 * sin(atan2(yy - 16.0, xx - x) * 8 + t / 130) }
    val cx = rnd(x)
    val face = Mask().cells(cx - 2, 13, cx - 2, 14, cx + 2, 13, cx + 2, 14, cx - 2, 16, cx + 2, 16, cx - 1, 17, cx, 17, cx + 1, 17)
    b.off(wide(body))
    b.ink(Ink.WHITE) { Grid.each { xx, yy -> if (body[xx, yy]) b.set(xx, yy, if (face[xx, yy]) 0.0 else if (hypot(xx - x, yy - 16.0) > 4.8) 0.6 else 1.0) } }
}

private fun cellsS(b: Buf, t: Double) { // red cells roll by under the word
    val l = listOf(".###.", "#####", "##.##", "#####", ".###.")
    val off = rnd((t % 900) / 900 * 8)
    for (i in -1..3) b.ink(Ink.RED) { for (r in l.indices) for (c in l[r].indices) if (l[r][c] == '#') b.put(i * 8 + off + c, 18 + r, if (r + c < 3) 1.0 else 0.65) }
}

// --- blood: the Count in his high collar opens his eyes, then his mouth: two fangs -------------------------------------------------------------------------------------

private fun count(b: Buf, t: Double) {
    val awake = t > 330 && t !in 1180.0..1260.0
    val open = ease(up(t, 600.0, 160.0))
    // the collar: two great triangles, their edges bright
    for (s in intArrayOf(-1, 1)) {
        val wing = Mask().poly(12 + s * 11.6, 2.5, 12 + s * 7.0, 14.0, 12 + s * 1.0, 24.6, 12 + s * 8.5, 24.6, 12 + s * 12.6, 15.0)
        b.ink(Ink.RED) { b.fill(wing, 0.3) }
        b.ink(Ink.VIOLET) { b.soft(12 + s * 10.6, 4.0, 12 + s * 7.2, 14.0, 1.0); b.soft(12 + s * 7.2, 14.0, 12 + s * 2.0, 23.5, 1.0) }
    }
    // the face: pale, a pointed chin; the hair comes down to a peak on the forehead
    val head = mask { x, y -> val u = abs(x - 12); y in 1..20 && u <= (if (y < 4) 3 + y * 3 / 4 else if (y < 16) 5 else if (y < 18) 4 else 21 - y) }
    val hair = mask { x, y -> val u = abs(x - 12); head[x, y] && y <= (if (u < 4) 8 - u else if (u == 4) 6 else 8) }
    b.off(wide(head))
    b.ink(Ink.ICE) { b.fill(Mask().add(head).cut(hair), 0.75) }
    b.ink(Ink.INDIGO) { b.fill(hair, 0.22); for (s in intArrayOf(-1, 1)) b.line(12 + s * 2, 2, 12 + s * 3, 4, 0.55) } // slicked, it shines
    for (s in intArrayOf(-1, 1)) { // the eyes
        if (awake) b.ink(Ink.RED) { b.set(12 + s * 4, 9, 0.12); b.set(12 + s * 3, 10, 0.12); b.set(12 + s * 2, 11, 0.12); b.set(12 + s * 3, 11, 0.12) }
        else for (x in 2..4) b.set(12 + s * x, 11, 0.0)
    }
    // the mouth opens to two fangs
    val deep = rnd(3 * open)
    for (y in 14..14 + deep) for (x in -3..3) b.set(12 + x, y, 0.0)
    if (open > 0.3) b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) for (y in 14..13 + deep) b.set(12 + s * 2, y, 1.0) }
    if (t in 840.0..1140.0 && tk(t, 100.0) % 2 == 0) b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) { b.set(12 + s * 2, 17, 1.0); b.set(12 + s * 1, 15, 0.6); b.set(12 + s * 3, 15, 0.6) } } // they gleam
}

private val BAT_UP = listOf("##.........##", "####.#.#.####", ".###########.", "...#######...", ".....###.....")
private val BAT_MID = listOf(".............", ".....#.#.....", "#############", "####.###.####", "#.....#.....#")
private val BAT_DOWN = listOf(".............", ".....#.#.....", "..#########..", ".####.#.####.", "##....#....##")

private fun countS(b: Buf, t: Double) { // a bat over the word beats its wings
    val k = tk(t, 110.0) % 4
    val y = if (k == 2) 0 else 1
    b.ink(Ink.VIOLET) { b.sprite(if (k == 0) BAT_UP else if (k == 2) BAT_DOWN else BAT_MID, 6, 1 + y, 0.85) }
    b.ink(Ink.RED) { for (x in intArrayOf(11, 13)) b.set(x, 3 + y, 1.0) }
}

// --- wound: a leg in plaster, friends draw on it ---------------------------------------------------------------------------------------------------------

private val CAST_HEART = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val CAST_FACE = listOf("#..#", "#..#", "....", "#..#", ".##.")

private fun cast(b: Buf, t: Double) {
    val dy = rnd(6 * (1 - ease(up(t, 0.0, 220.0))))
    val wig = if (t > 1180) tk(t, 110.0) % 2 else 0
    val plaster = Mask().rect(4, 4 + dy, 13, 22 + dy).poly(4.0, 12.5 + dy, 13.0, 12.5 + dy, 18.0, 14.6 + dy, 18.5, 22.4 + dy, 4.0, 22.4 + dy).cut(4, 22 + dy)
    // the knee above it, the toes before it
    b.ink(Ink.SKIN) { b.shade(Mask().rect(5, 0, 12, 2 + dy), 0.45); b.disc(20.7, 16.6 + dy - wig, 1.8, 0.8); b.disc(20.6, 20.2 + dy, 1.1, 0.6) }
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (plaster[x, y]) b.put(x, y, if (y - dy < 13 && (x + (y - dy) * 2) % 9 == 0) 0.55 else if (x == 4 || y - dy == 4) 1.0 else 0.8) } }
    // two drawings, dot after dot; a fat pen draws them
    val n = rnd(up(t, 330.0, 380.0) * 18)
    val m = rnd(up(t, 800.0, 320.0) * 8)
    var k = 0
    var px = 6
    var py = 8
    for (r in CAST_HEART.indices) for (c in CAST_HEART[r].indices) if (CAST_HEART[r][c] == '#' && k++ < n) { px = 6 + c; py = 7 + r; b.set(px, py + dy, 0.0) }
    k = 0
    for (c in 0..3) for (r in CAST_FACE.indices) if (CAST_FACE[r][c] == '#' && k++ < m) { px = 12 + c; py = 16 + r; b.set(px, py + dy, 0.0) }
    if (t in 280.0..1180.0) {
        val pen = Mask().seg(px + 1.5, py - 1.5 + dy, px + 7.5, py - 7.5 + dy, 2.6)
        b.off(wide(pen))
        b.ink(if (t < 760) Ink.RED else Ink.BLUE) { b.shade(pen, 0.8, over = true); b.set(px, py + dy, 1.0); b.set(px + 1, py - 1 + dy, 1.0) }
    }
}

private fun castS(b: Buf, t: Double) { // a foot in plaster hops along under the word
    val x = 12 + rnd(6 * sin(t / 800))
    val dy = -rnd(1.4 * sin(PI * (t % 560) / 560))
    b.ink(Ink.WHITE) { b.sprite(listOf("####...", "####...", "####...", "######.", "#######"), x - 4, 19 + dy, 0.9) }
    b.ink(Ink.RED) { b.set(x - 3, 20 + dy, 0.2); b.set(x - 2, 20 + dy, 0.2) }
    b.ink(Ink.SKIN) { b.put(x + 3, 22 + dy, 0.9) }
}

// --- wound: a first-aid case springs open ------------------------------------------------------------------------------------------------------------------

private fun kit(b: Buf, t: Double) {
    val open = ease(up(t, 560.0, 200.0))
    if (open < 0.4) {
        val dy = rnd(-8 * (1 - ease(up(t, 0.0, 200.0)))) - (if (t in 470.0..560.0) 1 else 0)
        b.ink(Ink.SILVER) { b.shade(Mask().rect(8, 3 + dy, 16, 5 + dy).cut(8, 3 + dy).cut(16, 3 + dy).cut(Mask().rect(10, 5 + dy, 14, 5 + dy)), 0.8) }
        val box = Mask().rect(2, 6 + dy, 22, 21 + dy).cut(2, 6 + dy).cut(22, 6 + dy).cut(2, 21 + dy).cut(22, 21 + dy)
        b.ink(Ink.WHITE) { b.shade(box, 0.42); for (x in intArrayOf(5, 6, 18, 19)) b.put(x, 6 + dy, 1.0) }
        b.ink(Ink.RED) { for (y in 8..19) for (x in 6..18) if (x in 10..14 || y in 12..15) b.set(x, y + dy, 1.0) }
        return
    }
    // the lid stands up behind
    b.ink(Ink.WHITE) { b.shade(Mask().rect(3, 2, 21, 11), 0.25); for (x in 3..21) b.put(x, 2, 0.7) }
    b.off(Mask().rect(4, 4, 20, 13))
    // what is in it jumps up: a bottle, a plaster, a thermometer
    val h = rnd(8 - 10 * ease(up(t, 620.0, 260.0)) + 2 * ease(up(t, 880.0, 120.0)))
    if (h < 8) {
        b.art(listOf(".##..", ".##..", "####.", "#oo#.", "#oo#.", "####.", "####."), 5, 5 + h, mapOf('#' to (Ink.AMBER at 0.8)))
        b.ink(Ink.SKIN) { b.shade(Mask().seg(11.0, 10.0 + h, 14.5, 6.0 + h, 4.2), 0.95); for (i in 0..1) { b.set(12 + i, 7 + i + h, 0.1); b.set(12 + i, 9 - i + h, 0.1) } }
        b.ink(Ink.ICE) { for (y in 5..12) { b.put(18, y + h, 0.9); b.put(19, y + h, if (y in 6..10) 0.4 else 0.9) } }
    }
    b.off(Mask().rect(1, 13, 23, 23))
    b.ink(Ink.WHITE) { b.shade(Mask().rect(2, 14, 22, 23), 0.42, over = true); for (x in 2..22) b.set(x, 14, 0.95) }
    b.ink(Ink.RED) { for (y in 15..22) for (x in 8..16) if (x in 11..13 || y in 18..19) b.set(x, y, 1.0) }
}

private fun kitS(b: Buf, t: Double) { // red crosses over the word light up in turn
    for (s in intArrayOf(-1, 1)) b.ink(Ink.RED) { for (y in 1..6) for (x in 0..5) if (x in 2..3 || y in 3..4) b.put(12 + s * 4 + x - 3 + (if (s < 0) 1 else 0), y, 0.68 + s * 0.32 * sin(t / 130)) }
}

// --- wound: a needle sews up a tear ------------------------------------------------------------------------------------------------------------------------

private fun stitch(b: Buf, t: Double) {
    val q = up(t, 260.0, 940.0)
    val nx = 1 + 22 * q // how far it is sewn
    val pull = ease(up(t, 1200.0, 160.0))
    b.ink(Ink.BLUE) {
        Grid.each { x, y ->
            val gap = 4.0 * max(0.0, 1 - ((x - 12) / 11.5).let { it * it })
            val sewn = clamp((nx - x) / 4, 0.0, 1.0)
            val d = abs(y - 12.0) - gap * (1 - sewn * (0.75 + 0.25 * pull))
            if (d >= 0.2) b.put(x, y, if (d < 1.2) 0.55 else if ((x + y) % 4 == 0) 0.34 else 0.2)
        }
    }
    for (x in 3..21 step 3) if (x < nx - 1) b.ink(Ink.WHITE) { b.line(x - 1, 15, x + 1, 9, 1.0) }
    // the needle dips in and out, the thread after it
    if (q < 1) {
        val dip = sin(q * 14 * PI)
        val y = 12 + 3.0 * dip
        val tip = nx + 1
        val needle = Mask().seg(tip, y, tip + 6.5, y - 8.0, 1.7)
        b.off(wide(needle))
        b.ink(Ink.SILVER) { b.fill(needle, 1.0) }
        val ex = rnd(tip + 6.0)
        val ey = rnd(y - 7.4)
        b.set(ex, ey, 0.0)
        b.ink(Ink.WHITE) { b.soft(ex - 1.0, ey - 1.0, nx - 3, 4.0 + dip, 0.85); b.soft(nx - 3, 4.0 + dip, max(2.0, floor((nx - 2) / 3) * 3 + 1), 9.0, 0.85) }
    }
}

private fun stitchS(b: Buf, t: Double) { // stitches run along a seam under the word, a needle leads
    val x = rnd((t % 1200) / 1200 * 18) + 3
    b.ink(Ink.BLUE) { for (i in 3..21) b.put(i, 20, 0.35) }
    b.ink(Ink.WHITE) { for (i in 3..x - 1) if (i % 3 == 0) for (y in 19..21) b.put(i, y, 1.0) }
    b.ink(Ink.SILVER) { for (i in 0..3) b.put(x + i, 21 - i, 1.0) }
}

// --- wound: an ambulance races, its lamp flashes ---------------------------------------------------------------------------------------------------------------

private val VAN = listOf(
    ".WWWWWWWWWWWWW.........",
    "WWWWWWWWWWWWWWW........",
    "WWWWrrWWWWwccccW.......",
    "WWWWrrWWWWwcccccW......",
    "WWrrrrrrWWwccccccW.....",
    "WWrrrrrrWWwcccccccW....",
    "WWWWrrWWWWwWWWWWWWWWW..",
    "WWWWrrWWWWwWwwWWWWWWWW.",
    "WWWWWWWWWWwWWWWWWWWWWLL",
    "RRRRRRRRRRRRRRRRRRRRRLL",
    "WWWWWWWWWWwWWWWWWWWWWWW",
    "WWoooooWWWwWWWoooooWWWW",
)

private fun ambulance(b: Buf, t: Double) {
    val x0 = 1 + rnd(-16 * (1 - ease(up(t, -160.0, 420.0))))
    val hump = t - 820
    val hop = if (hump in 0.0..260.0) -rnd(2.4 * sin(PI * hump / 260)) else 0
    val y0 = 7 + hop - (if (hop == 0 && tk(t, 90.0) % 3 == 0) 1 else 0)
    b.art(VAN, x0, y0, mapOf('W' to (Ink.WHITE at 0.5), 'w' to (Ink.WHITE at 0.2), 'r' to (Ink.RED at 1.0), 'R' to (Ink.RED at 0.9), 'L' to (Ink.YELLOW at 1.0), 'c' to (Ink.CYAN at 0.14)))
    b.ink(Ink.WHITE) { for (x in 1..13) b.put(x0 + x, y0, 0.9) }
    // the wheels turn
    for (c in intArrayOf(4, 16)) {
        val cx = x0 + c + 0.0
        val cy = 19.0 + hop
        b.off(mask { x, y -> hypot(x - cx, y - cy) <= 3.2 })
        b.ink(Ink.SILVER) { Grid.each { x, y -> val r = hypot(x - cx, y - cy); if (r <= 2.6) b.set(x, y, if (r > 1.6) 1.0 else if (r < 0.8) 0.9 else 0.1) } }
    }
    // the lamp: left, right, its light thrown out
    val left = tk(t, 130.0) % 2 == 0
    for ((i, x) in intArrayOf(x0 + 6, x0 + 9).withIndex()) {
        val on = (i == 0) == left
        val s = if (i == 0) -1 else 1
        b.ink(if (i == 0) Ink.RED else Ink.BLUE) {
            for (dx in 0..1) for (dy in 1..2) b.put(x + dx, y0 - dy, if (on) 1.0 else 0.25)
            if (on) { b.line(x + s * 3, y0 - 3, x + s * 6, y0 - 5, 1.0); b.line(x + s, y0 - 4, x + s * 2, y0 - 7, 1.0); b.line(x + s * 4, y0 - 2, x + s * 7, y0 - 2, 0.8) }
        }
    }
    // the road runs back
    b.ink(Ink.SILVER) { for (x in 2..22) { b.put(x, 21, 0.45); if (Math.floorMod(x + tk(t, 40.0), 8) < 4) b.put(x, 23, 0.9) } }
}

private fun ambulanceS(b: Buf, t: Double) { // the lamp over the word flashes left, right
    val u = t % 440
    b.ink(Ink.SILVER) { for (x in 8..16) b.put(x, 7, 0.6) }
    for (s in intArrayOf(-1, 1)) {
        val age = if (s < 0) u else u - 220
        val on = age in 0.0..219.0
        val far = if (age > 110) 1 else 0
        b.ink(if (s < 0) Ink.RED else Ink.BLUE) {
            for (y in 4..6) for (x in 1..3) b.put(12 + s * x, y, if (on) 1.0 else 0.25)
            if (on) { b.line(12 + s * 5, 4, 12 + s * (6 + far * 2), 3, 1.0); b.line(12 + s * 4, 2, 12 + s * (4 + far), 1, 1.0); b.line(12 + s * 5, 6, 12 + s * (6 + far * 2), 6, 1.0) }
        }
    }
}
