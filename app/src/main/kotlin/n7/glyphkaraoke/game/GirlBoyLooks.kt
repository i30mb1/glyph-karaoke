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

/** Looks of girls, boys, people, voices, steps and the past (16.12.2026). */
internal val GIRL_BOY_LOOKS: List<Look> = listOf(
    Look(Pic.GIRL, 3, "прыг* скак* двор* детств* школ* jump* skip* yard school", ::ropeS, ::rope),
    Look(Pic.GIRL, 4, "мор* вод* волн* океан* рыб* sea ocean water wave*", ::mermaidS, ::mermaid),
    Look(Pic.GIRL, 5, "ведьм* ноч* лун* колд* магия witch* night moon magic", ::witchS, ::witch),
    Look(Pic.GIRL, 6, "ролик* кат* улиц* лет* skate* roll* street summer", ::skateS, ::skate),
    Look(Pic.GIRL, 7, "кру* верт* тан* спорт* spin* round dance* twist*", ::hoopS, ::hoop),
    Look(Pic.BOY, 3, "мяч* игр* спорт* высок* прыг* ball* game* jump* high", ::dunkS, ::dunk),
    Look(Pic.BOY, 4, "велик* велосипед* кат* двор* улиц* bike* ride* street wheel*", ::wheelieS, ::wheelie),
    Look(Pic.BOY, 5, "жвачк* сладк* губ* пузыр* gum bubble* sweet pop", ::gumS, ::gum),
    Look(Pic.BOY, 6, "прыг* скак* вверх выше лета* jump* hop* up higher", ::pogoS, ::pogo),
    Look(Pic.BOY, 7, "стрел* хулиган* банк* забор* камен* shoot* shot stone* trouble", ::slingS, ::sling),
    Look(Pic.PEOPLE, 3, "вместе цирк* выше держ* друг* together circus high* hold*", ::pyramidS, ::pyramid),
    Look(Pic.PEOPLE, 4, "танц* праздн* вечерин* весел* dance* party fun line", ::congaS, ::conga),
    Look(Pic.PEOPLE, 5, "дожд* улиц* город* зонт* rain* street* city umbrella*", ::brolliesS, ::brollies),
    Look(Pic.VOICE, 3, "утр* рассвет* крик* крич* буд* morning dawn shout* wake*", ::roosterS, ::rooster),
    Look(Pic.VOICE, 4, "болот* вод* смеш* квак* ноч* swamp water funny croak* night", ::frogS, ::frog),
    Look(Pic.VOICE, 5, "опер* сцен* пою пое* громк* высок* opera stage sing* loud* high", ::divaS, ::diva),
    Look(Pic.STEPS, 2, "танц* ритм* каблук* стук* пол dance* rhythm tap* floor", ::tapS, ::tap),
    Look(Pic.STEPS, 3, "больш* тяжел* земл* зверь big heavy ground monster* shake*", ::stompS, ::stomp),
    Look(Pic.STEPS, 4, "лун* космос* перв* небо земля moon space first earth", ::moonStepS, ::moonStep),
    Look(Pic.STEPS, 5, "ног* туфл* обув* бегут много foot feet shoe* leg* many", ::centipedeS, ::centipede),
    Look(Pic.PAST, 3, "древн* век* кост* музе* врем* ancient bone* museum age*", ::museumS, ::museum),
    Look(Pic.PAST, 4, "огон* огн* ночь* стен* давно древн* fire night wall* ago", ::caveS, ::cave),
    Look(Pic.PAST, 5, "песок пес* мор* волн* лето берег* sand sea wave* summer castle*", ::sandcastleS, ::sandcastle),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }
private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** A thing in front: a dark edge a cell wide round it, then its shaded body. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** The colour of a letter of [art]; a capital is bright, a small letter dim. */
private fun dye(ch: Char) = when (ch.uppercaseChar()) {
    'W' -> Ink.WHITE; 'S' -> Ink.SKIN; 'R' -> Ink.RED; 'P' -> Ink.PINK; 'O' -> Ink.ORANGE; 'A' -> Ink.AMBER; 'Y' -> Ink.YELLOW; 'E' -> Ink.CREAM
    'G' -> Ink.GREEN; 'M' -> Ink.MINT; 'C' -> Ink.CYAN; 'B' -> Ink.BLUE; 'I' -> Ink.INDIGO; 'V' -> Ink.VIOLET; 'N' -> Ink.BROWN; 'L' -> Ink.SILVER
    else -> Ink.ROSE
}

/**
 * A picture of letters ([dye]; '_' a dark cell, '.' nothing) with its ([px], [py]) cell at ([x], [y]), turned by [a]. Lit from the upper
 * left: what faces away is dimmer. [edge]: a dark edge round it.
 */
private fun Buf.art(rows: List<String>, x: Double, y: Double, px: Double = 0.0, py: Double = 0.0, a: Double = 0.0, flip: Boolean = false, edge: Boolean = false, v: Double = 1.0) {
    val w = rows.maxOf { it.length }
    val c = cos(a)
    val s = sin(a)
    fun cell(cx: Int, cy: Int): Char {
        val u = rnd((cx - x) * c + (cy - y) * s + px)
        return rows.getOrNull(rnd(-(cx - x) * s + (cy - y) * c + py))?.getOrNull(if (flip) w - 1 - u else u) ?: '.'
    }
    if (edge) off(wide(mask { i, j -> cell(i, j) != '.' }))
    Grid.each { i, j ->
        val ch = cell(i, j)
        if (ch == '_') set(i, j, 0.0) else if (ch != '.') {
            val far = cell(i + 1, j) == '.' || cell(i, j + 1) == '.'
            val near = cell(i - 1, j) == '.' || cell(i, j - 1) == '.'
            ink(dye(ch)) { set(i, j, v * (if (ch.isUpperCase()) (if (near) 1.0 else if (far) 0.7 else 0.88) else (if (near) 0.48 else 0.36))) }
        }
    }
}

private fun Buf.art(rows: List<String>, x: Int, y: Int, flip: Boolean = false, edge: Boolean = false, v: Double = 1.0) =
    art(rows, x.toDouble(), y.toDouble(), flip = flip, edge = edge, v = v)

// --- girl: skips a rope, faster at the end ------------------------------------------------------------------------------------

private val SKIPPER = listOf(
    "...nnnnnnn...",
    "..nnnnnnnnn..",
    ".nnnnSSSnnnn.",
    ".nnSSSSSSSnn.",
    ".nSS_SSS_SSn.",
    "..SS_SSS_SS..",
    "..SSSSSSSSS..",
    "...SS___SS...",
    "....SSSSS....",
    ".............",
    "..SSPPPPPSS..",
    ".S..PPPPP..S.",
    "S..PPPPPPP..S",
    "..PPPPPPPPP..",
    "....S...S....",
    "....S...S....",
    "...RR...RR...",
)
private val TAIL_UP = listOf("nn..", "nnn.", ".nnn", "..RR")
private val TAIL_DOWN = listOf("..RR", ".nn.", "nnn.", "nn..", "n...")

private fun rope(b: Buf, t: Double) {
    val turn = if (t < 900) t / 600 else 1.5 + (t - 900) / 330 // it speeds up
    val s = sin(2 * PI * turn - 0.6)
    val c = cos(2 * PI * turn - 0.6)
    val jump = rnd(3.4 * up(s, 0.1, 0.6))
    val y0 = 6 - jump
    val hy = y0 + 12.0
    val pts = (0..16).map { i ->
        val q = PI * i / 16
        12 - cos(q) * (6 + 5.5 * sin(q)) to hy + sin(q) * (if (s > 0) (23.4 - hy) * s else (hy + 0.2) * s)
    }
    val draw = { v: Double -> b.ink(Ink.CYAN) { for (i in 0 until 16) b.soft(pts[i].first, pts[i].second, pts[i + 1].first, pts[i + 1].second, v) } }
    if (c < 0) draw(0.55)
    val tail = if (c > 0.2 && s > -0.5 || s > 0.8) TAIL_UP else TAIL_DOWN
    val ty = if (tail === TAIL_UP) y0 - 1 else y0 + 2
    b.art(tail, 3, ty)
    b.art(tail, 18, ty, flip = true)
    b.art(SKIPPER, 6, y0)
    if (c >= 0) draw(1.0)
}

private val TINY_GIRL = listOf(".NNN.", ".SSS.", "SPPPS", ".PPP.", ".S.S.")

private fun ropeS(b: Buf, t: Double) { // a tiny one skips under the word
    val s = sin(t / 110)
    b.art(TINY_GIRL, 10, if (s > 0.2) 17 else 18)
    b.ink(Ink.CYAN) { for (i in 0 until 10) { val q = PI * i / 10; val r = PI * (i + 1) / 10; val h = (if (s > 0) 4 else 3) * s; b.soft(12 - 7 * cos(q), 20 + sin(q) * h, 12 - 7 * cos(r), 20 + sin(r) * h, 0.9) } }
}

// --- girl: a mermaid on a rock, her tail slaps the water ------------------------------------------------------------------------

private val MERMAID = listOf(
    "..rrrrrr..",
    ".rrrrrrrr.",
    ".rrrSSSSS.",
    "rrrSSS_SS.",
    "rrrSSSSSSS",
    "rrr.SSSRR.",
    "rrr..SS...",
    "rr.SSSSS..",
    "rr.SSSSSS.",
    "r.SSPPP.SS",
    "r.S.SSS..S",
    ".SS.SSSS.S",
)

private fun mermaid(b: Buf, t: Double) {
    val lift = if (t < 560) 0.12 * sin(t / 120) else if (t < 760) -0.35 * ease(up(t, 560.0, 200.0)) else if (t < 860) -0.35 + 1.1 * up(t, 760.0, 100.0) else 0.75 - 0.75 * ease(up(t, 1050.0, 350.0))
    // the rock and the sea
    b.ink(Ink.SILVER) { b.shade(mask { x, y -> y in 19..24 && hypot((x - 7.0) / 7.5, (y - 23.0) / 4.4) <= 1 }, 0.3) }
    b.ink(Ink.BLUE) { for (x in 0..24) { val y = 21 + rnd(0.8 * sin(x * 0.8 + t / 180)); for (k in y..24) if (x > 11) b.set(x, k, if (k == y) 0.75 else 0.25) } }
    // the tail: a chain of scales, thinner and thinner, it curves up
    var x = 7.0
    var y = 13.0
    var a = 1.25
    val body = Mask()
    val n = 16
    for (i in 0..n) {
        val r = 3.2 - 2.2 * i / n
        body.fill { i2, j -> hypot(i2 - x, j - y) <= r }
        a += if (i < 5) -0.2 else -0.1 - 0.06 + lift * 0.13
        if (i < n) { x += cos(a); y += sin(a) }
    }
    b.off(wide(body))
    b.ink(Ink.GREEN) { b.shade(body, 0.55, over = true); for (j in 0..24) for (i in 0..24) if (body[i, j] && (i + j * 2) % 4 == 0 && body[i + 1, j] && body[i - 1, j]) b.set(i, j, 0.22) }
    val fin = Mask()
    for (s in intArrayOf(-1, 1)) { val q = a + s * 0.75; fin.poly(x - cos(a), y - sin(a), x + 6 * cos(q), y + 6 * sin(q), x + 2.2 * cos(a), y + 2.2 * sin(a)) }
    b.ink(Ink.MINT) { for (i in fin.m.indices) if (fin.m[i]) b.set(i % 25, i / 25, 1.0) }
    b.art(MERMAID, 2, 2)
    val q = up(t, 850.0, 420.0)
    if (q > 0 && q < 1) b.ink(Ink.WHITE) { for (i in 0..5) b.put(rnd(20 + (i - 3) * (1.0 + 1.1 * q)), rnd(16 - (28 + 14 * (i % 2)) * q * (1 - q)), 1.0) }
}

private val FLUKE = listOf("MM.....MM", ".MMM.MMM.", "..MMMMM..", "....G....", "...GGG...", "...GGG...")

private fun mermaidS(b: Buf, t: Double) { // a tail stands out of the waves
    val k = rnd(1.6 + 1.6 * sin(t / 260))
    b.art(FLUKE, 8, 17 + k)
    b.ink(Ink.BLUE) { for (x in 3..21) { val y = 22 + rnd(0.7 * sin(x * 0.9 + t / 160)); b.set(x, y, 0.9); for (j in y + 1..24) b.set(x, j, 0.3) } }
}

// --- girl: a witch on a broom before the moon ----------------------------------------------------------------------------------

private val WITCH = listOf(
    "......##............",
    ".......###..........",
    "........####........",
    ".......######.......",
    ".....##########.....",
    ".......#####........",
    ".......######.......",
    ".......#####........",
    "........###.........",
    "......#####.........",
    ".....#######........",
    "....##########......",
    "....######..####....",
    "....#######....##...",
    "###.########........",
    "####################",
    "###....####.........",
    "........###.........",
    "........####........",
)

private fun witch(b: Buf, t: Double) {
    val moon = Mask().circle(12.0, 12.0, 11.3)
    b.ink(Ink.YELLOW) {
        b.shade(moon, 0.72)
        for ((x, y, r) in listOf(Triple(19.0, 6.0, 2.2), Triple(6.0, 20.0, 1.8), Triple(19.0, 21.0, 1.2))) Grid.each { i, j -> if (hypot(i - x, j - y) <= r) b.set(i, j, 0.42) }
    }
    val away = t - 1380
    val dx = rnd(-16 * (1 - ease(up(t, 0.0, 330.0))) + (if (away > 0) away * away / 4200 else 0.0))
    val dy = rnd(1.2 * sin(t / 190) - (if (away > 0) away / 60 else 0.0))
    for (y in WITCH.indices) for (x in WITCH[y].indices) if (WITCH[y][x] == '#') b.set(3 + x + dx, 2 + y + dy, 0.0)
    b.ink(Ink.GREEN) { b.set(3 + 10 + dx, 2 + 6 + dy, if (t in 700.0..800.0) 0.0 else 1.0) }
    // sparks off the broom's twigs
    b.ink(Ink.ORANGE) { if (t > 820) for (i in 0..2) { val q = ((t + i * 110) % 330) / 330; b.set(rnd(3 + dx - 3 * q), 16 + dy + i * 2, 1 - 0.3 * q) } }
}

private val TINY_WITCH = listOf("...V......", "..VVV.....", ".VVVVV....", "...SS.....", "..vVVV....", "OOvVVNNNNN", "OO..V.....")

private fun witchS(b: Buf, t: Double) { // she flies to and fro over the word
    val p = sin(t / 620)
    b.art(TINY_WITCH, 7 + rnd(4 * p), rnd(0.5 + 0.5 * sin(t / 170)), flip = cos(t / 620) < 0)
}

// --- girl: a roller skate, a wheelie and sparks ----------------------------------------------------------------------------------

private val SKATE = listOf(
    "..PPPPPPPP...........",
    "..PPPPPPPP...........",
    "..WWWWWWWW...........",
    "..PPPPPP_W...........",
    "..PPPPPPW_...........",
    "..PPPPPP_W...........",
    "..PPPPPPPW_..........",
    "..PPPPPPPP_W_........",
    ".PPPPPPPPPPPW_PP.....",
    ".PPPPPPPPPPPPPPPPPP..",
    ".PPPPPPPPPPPPPPPPPPP.",
    ".WWWWWWWWWWWWWWWWWWW.",
    ".....................",
    "..LLLLLLLLLLLLLLLLRRR",
    "....LL........LL..RRR",
)

private fun skate(b: Buf, t: Double) {
    val a = -0.42 * ease(up(t, 620.0, 170.0)) * (1 - ease(up(t, 1020.0, 110.0)))
    val inx = -18 * (1 - ease(up(t, 0.0, 280.0))) - 7 * a
    val rx = 6.5 + inx
    val ry = 19.5
    b.ink(Ink.SILVER) { for (x in 0..24) b.put(x, 23, if (Math.floorMod(x + tk(t, 45.0), 6) < 3) 0.5 else 0.2) }
    b.art(SKATE, rx, ry, 5.0, 17.0, a)
    val c = cos(a)
    val s = sin(a)
    for (d in doubleArrayOf(0.0, 10.5)) {
        val wx = rx + d * c
        val wy = ry + d * s
        b.ink(Ink.YELLOW) {
            b.off(mask { x, y -> hypot(x - wx, y - wy) <= 3.4 })
            b.ring(wx, wy, 2.6, 1.0, 1.0)
            val g = t / 70
            b.dot(wx + cos(g), wy + sin(g), 0.9)
        }
    }
    if (t > 620 && t < 1400) b.ink(Ink.ORANGE) { // sparks from the hind wheel, then from the landing
        for (i in 0..4) { val q = ((t + i * 67) % 260) / 260; b.dot((if (t > 1060) 15.0 else 4.0) - 5 * q - i * 0.3, 22 - (i % 3 + 1) * 2.4 * q, 1 - q * 0.6) }
    }
}

private val TINY_SKATE = listOf("PPPP.....", "PPPW.....", "PPPPW....", "PPPPPPPP.", "WWWWWWWWR")

private fun skateS(b: Buf, t: Double) {
    val x = 8 + rnd(4 * sin(t / 420))
    b.art(TINY_SKATE, x, 17)
    b.ink(Ink.YELLOW) { for (d in intArrayOf(1, 6)) for (i in 0..1) for (j in 0..1) b.put(x + d + i, 22 + j, if ((i + 2 * j + (if (j == 1) 1 - 2 * i else 0) + tk(t, 80.0)) % 4 == 0) 0.4 else 1.0) }
}

// --- girl: a hula hoop, a second one drops over her ---------------------------------------------------------------------------------

private val HOOPER = listOf(
    "......nnnnn......",
    "......nnnnn......",
    ".....nnnnnnn.....",
    "S..nnnnSSSnnnn..S",
    "SS.nnSSSSSSSnn.SS",
    ".S.nSS_SSS_SSn.S.",
    ".SS.SS_SSS_SS.SS.",
    "..S.SSSSSSSSS.S..",
    "..SS.SS___SS.SS..",
    "...SS.SSSSS.SS...",
    "....SSvvvvvSS....",
)
private val HOOPER_HIPS = listOf("..vvvvv..", "..vvvvv..", ".vvvvvvv.", "vvvvvvvvv", ".SS...SS.", ".SS...SS.", ".SS...SS.", ".SS...SS.", ".SS...SS.", "WWW...WWW")

private fun Buf.hoopRing(cx: Double, cy: Double, rx: Double, ry: Double, g: Double, front: Boolean, rgb: Int, v: Double) {
    for (i in 0 until 72) {
        val q = 2 * PI * i / 72
        if ((sin(q) >= 0) != front) continue
        val x = rnd(cx + rx * cos(q))
        val y = rnd(cy + ry * sin(q))
        val w = cos((q - g) * 2)
        if (front) set(x, y + 1, 0.0)
        ink(if (w > 0) rgb else Ink.WHITE) { if (front) set(x, y, if (w > 0) v else v * 0.7) else put(x, y, (if (w > 0) 0.55 else 0.35)) }
    }
}

private fun hoop(b: Buf, t: Double) {
    val g = t / 130
    val sway = sin(t / 130)
    val hips = rnd(1.2 * sway)
    val y1 = 13.5 + 0.8 * cos(t / 130)
    val drop = up(t, 760.0, 260.0)
    val y2 = -5 + 22.5 * drop * drop + (if (drop >= 1) 0.8 * cos(t / 130 + 1.5) else 0.0)
    b.hoopRing(12 + 1.2 * sway, y1, 10.5, 2.8, g, false, Ink.CYAN, 1.0)
    if (drop > 0) b.hoopRing(12 - sway, y2, 9.5, 2.6, -g, false, Ink.YELLOW, 1.0)
    b.art(HOOPER, 4, 1)
    b.art(HOOPER_HIPS, 8 + hips, 12)
    b.hoopRing(12 + 1.2 * sway, y1, 10.5, 2.8, g, true, Ink.CYAN, 1.0)
    if (drop > 0) b.hoopRing(12 - sway, y2, 9.5, 2.6, -g, true, Ink.YELLOW, 1.0)
}

private fun hoopS(b: Buf, t: Double) { // a hoop turns over the word
    val c = 1.2 * sin(t / 200)
    b.hoopRing(12 + c, 3.6, 8.0, 2.6, t / 160, false, Ink.CYAN, 1.0)
    b.hoopRing(12 + c, 3.6, 8.0, 2.6, t / 160, true, Ink.CYAN, 1.0)
}

// --- boy: a slam dunk, he hangs on the rim -----------------------------------------------------------------------------------------

private val DUNKER = listOf(
    "..........S",
    "..nnnn....S",
    ".nnnnnn..SS",
    ".nSSSSS..S.",
    "..SS_SS.SS.",
    "..SSSSSSS..",
    "...SSSSS...",
    "..RRRRRR...",
    "SSRRRRRR...",
    "S..RRRRR...",
    "SS.RRRRR...",
    "...rrrrr...",
    "...WWWWWW..",
    "..WWW.WWW..",
    ".SS....SS..",
    "SS....SS...",
    "WW....WWW..",
)
private val HANGER = listOf(
    "..nnnn.....",
    ".nnnnnn....",
    ".nSSSSS..SS",
    "..SS_SSSSS.",
    "..SSSSSSS..",
    "...SSSS....",
    "..RRRRRR...",
    ".SRRRRRR...",
    "SS.RRRRR...",
    "S..RRRRR...",
    "...rrrrr...",
    "...WWWWWW..",
    "....WWWWWW.",
    "...SS..SS..",
    ".WSS..SS...",
    ".WW..WW....",
)

private fun dunk(b: Buf, t: Double) {
    val q = up(t, 0.0, 600.0)
    val slam = t > 640
    val shake = if (t in 680.0..1100.0) tk(t, 60.0) % 2 else 0
    // the board, the ring, the net
    b.ink(Ink.WHITE) { for (y in 2..9) { b.put(19, y, 1.0); b.put(20, y, 0.45) }; for (y in 10..24) b.put(21, y, 0.25); b.put(20, 9, 0.5) }
    val bulge = if (t in 700.0..900.0) 1 else 0
    b.ink(Ink.WHITE) {
        for (y in 8..13) { val w = 3 - (y - 8) / 3 + (if (y in 9..11) bulge else 0); for (x in -w..w) if ((x + y) % 2 == 0 || abs(x) == w) b.put(15 + x, y + shake, 0.42) }
    }
    b.ink(Ink.ORANGE) { for (x in 12..18) b.set(x, 7 + shake, 1.0) }
    if (!slam) {
        val x = rnd(-3 + 4.5 * q)
        val y = rnd(8 - 5 * sin(q * PI / 2))
        b.art(DUNKER, x, y, edge = true)
        b.ball(x + 11.0, y - 1.5)
    } else {
        val sway = rnd(1.2 * sin((t - 640) / 150) * (1 - 0.5 * up(t, 640.0, 900.0)))
        b.art(HANGER.take(11), 2, 5 + shake, edge = true)
        b.art(HANGER.drop(11), 2 + sway, 16 + shake)
        val f = t - 640
        val by = if (f < 90) 2.5 + f / 18 else 7.5 + (f - 90) * (f - 90) / 5500
        if (by < 27) b.ball(15.0, by)
        b.ink(Ink.ORANGE) { for (x in 12..18) b.set(x, 7 + shake, 1.0) }
    }
}

private fun Buf.ball(x: Double, y: Double) {
    off(mask { i, j -> hypot(i - x, j - y) <= 3.3 })
    ink(Ink.ORANGE) { disc(x, y, 2.1, 0.95); dot(rnd(x).toDouble(), rnd(y).toDouble(), 0.3); set(rnd(x), rnd(y), 0.3); set(rnd(x) + 1, rnd(y) + 1, 0.35); set(rnd(x) - 1, rnd(y) - 1, 0.35) }
}

private fun dunkS(b: Buf, t: Double) { // a ball bounces under the word
    val q = (t % 520) / 520
    val x = 12.0 + 6 * sin(t / 830)
    val y = 21.4 - 2.4 * 4 * q * (1 - q) * 0.8
    b.ball(x, y)
    b.ink(Ink.WHITE) { for (i in 9..15) b.put(i, 24, 0.3) }
}

// --- boy: a wheelie on a bicycle --------------------------------------------------------------------------------------------------

private val BIKER = listOf(
    "........RRRRR........",
    ".......RRRRRRR.......",
    ".......RRRRRRRRRR....",
    ".......SSSSS_S.......",
    ".......SSSSSSS.......",
    "........SSSSS........",
    ".......GGGGG.........",
    "......GGGGGGG........",
    "......GGGGSSSSSS.WW..",
    ".....GGGGG.....WW....",
    ".....GGGG......W.....",
    "....WWWbbbbb...W.....",
    "......Wbbbbbb..WW....",
    "......WCCCCbbCCCW....",
    ".....C.C...bb.CC.C...",
    "....C...C.Cbb.C..C...",
    "....CCCCCCWWW....C...",
)

private fun wheelie(b: Buf, t: Double) {
    val lift = ease(up(t, 480.0, 260.0)) * (1 - up(t, 1230.0, 130.0))
    val a = -(0.5 + 0.05 * sin(t / 70)) * lift
    val inx = -20 * (1 - ease(up(t, 0.0, 280.0)))
    val rx = 5.5 + inx + 3.5 * lift
    val ry = 18.5 - (if (t in 1360.0..1420.0) 1 else 0)
    b.ink(Ink.SILVER) { for (x in 3..21) b.put(x, 23, if (Math.floorMod(x + tk(t, 40.0), 7) < 4) 0.5 else 0.15) }
    for (d in doubleArrayOf(0.0, 13.0)) {
        val x = rx + d * cos(a)
        val y = ry + d * sin(a)
        b.ink(Ink.SILVER) {
            b.ring(x, y, 3.5, 0.8, 1.0)
            for (k in 0..2) { val g = t / 110 + k * PI / 3; b.soft(x - 2.4 * cos(g), y - 2.4 * sin(g), x + 2.4 * cos(g), y + 2.4 * sin(g), 0.28) }
        }
    }
    b.art(BIKER, rx, ry, 4.0, 16.0, a)
}

private val TINY_BIKER = listOf("...RRRR..", "...SSS...", "..GGG....", "..GGSSS..", "..bb..C..")

private fun wheelieS(b: Buf, t: Double) { // he rides to and fro over the word
    val x = 8 + rnd(3.5 * sin(t / 450))
    val flip = cos(t / 450) < 0
    b.art(TINY_BIKER, x, 0, flip = flip)
    for (d in intArrayOf(1, 7)) b.ink(Ink.SILVER) { for (i in -1..1) for (j in -1..1) b.put(x + d + i, 6 + j, if (i == 0 && j == 0) 0.0 else if (abs(i) + abs(j) == 2) (if (tk(t, 90.0) % 2 == 0) 0.9 else 0.35) else 0.9) }
}

// --- boy: blows a bubble of gum, it bursts over his face ------------------------------------------------------------------------------

private val CHEWER = listOf(
    "....BBBBB.......",
    "..BBBBBBBBB.....",
    ".BBBBBBBBBBB....",
    ".BBBBBBBBBBBBBB.",
    ".bbbbbbbbbbbbbbb",
    ".nnSSSSSSSS.....",
    ".nnSSSSSS_S.....",
    ".nnSSSSSS_SS....",
    ".nSSsSSSSSSSS...",
    ".nSssSSSSSSSS...",
    "..SSSSSSSSSS....",
    "..SSSSSSS_RR....",
    "..SSSSSSSSS.....",
    "...SSSSSSSS.....",
    "....SSSSSS......",
    "....sSSS........",
    "..GGGGGGGGG.....",
    ".GGGGGGGGGGG....",
    "GGGGGGGGGGGGG...",
)
private val SPLAT = listOf("..p..p..", ".pppp...", "pppppppp", ".pppppp.", "ppppppp.", "..p.ppp.", "....p...")

private fun gum(b: Buf, t: Double) {
    val jaw = if (t < 300) tk(t, 100.0) % 2 else 0
    b.art(CHEWER.take(11), 1, 3)
    b.art(CHEWER.subList(11, 15), 1, 14 + jaw)
    b.art(CHEWER.drop(15), 1, 18)
    val pop = 960.0
    if (t > 1060 && tk(t, 150.0) % 4 == 0 || t in 960.0..1080.0) b.ink(Ink.SKIN) { b.set(10, 9, 0.9); b.set(10, 10, 0.5) } // he blinks
    if (t < pop) {
        val r = 1.0 + 4.7 * ease(up(t, 150.0, 720.0)) + 0.35 * sin(t / 60) * up(t, 780.0, 100.0)
        val x = 12.6 + r
        b.off(mask { i, j -> hypot(i - x, j - 14.0) <= r + 1.2 })
        b.ink(Ink.PINK) { b.disc(x, 14.0, r, 0.62); b.ring(x, 14.0, r - 0.2, 0.8, 0.95) }
        if (r > 2.5) b.ink(Ink.WHITE) { b.set(rnd(x - r * 0.4), rnd(14 - r * 0.5), 1.0); b.set(rnd(x - r * 0.4) + 1, rnd(14 - r * 0.5), 1.0); b.set(rnd(x - r * 0.4), rnd(14 - r * 0.5) + 1, 1.0) }
    } else {
        b.art(SPLAT, 9, 11 + rnd(1.5 * up(t, 1150.0, 500.0)), edge = true)
        val q = up(t, pop, 260.0)
        if (q < 1) b.ink(Ink.PINK) { for (i in 0..7) { val g = PI * i / 4 + 0.3; b.soft(18.5 + (3 + 3 * q) * cos(g), 14 + (3 + 3 * q) * sin(g), 18.5 + (5 + 4 * q) * cos(g), 14 + (5 + 4 * q) * sin(g), 1 - q) } }
    }
}

private fun gumS(b: Buf, t: Double) { // a little face over the word blows a bubble, pop, again
    val q = (t % 1000) / 1000
    b.art(listOf("..BBBBB.", ".BBBBBBB", ".nSSS_S.", ".SSSS_SS", ".SSSSSS.", "..SSSR..", "..SSS..."), 4, 0)
    b.ink(Ink.PINK) {
        val r = 0.8 + 2.4 * ease(q / 0.75)
        if (q < 0.8) { b.disc(10.6 + r, min(4.8, 7.4 - r), r, 0.6); b.ring(10.6 + r, min(4.8, 7.4 - r), r - 0.2, 0.7, 1.0) }
        else for (i in 0..5) { val g = PI * i / 3; b.put(rnd(13.8 + 3 * cos(g)), rnd(4.2 + 3 * sin(g)), 0.9) }
    }
}

// --- boy: a pogo stick, higher and higher, then a somersault ---------------------------------------------------------------------------

private val POGO = listOf(
    "..nnnnn......",
    ".nnnnnnn.....",
    ".nSSSSSS.....",
    ".nSS_SS_.....",
    "..SSSSSS.WWWW",
    "...SSSS...WW.",
    "..GGGGSSSSWW.",
    ".GGGGGG...WW.",
    ".GGGGGG...WW.",
    "..BBBBBB..WW.",
    "......BB..WW.",
    ".....BBB..WW.",
    "....WWWWWWWWW",
)

private fun pogo(b: Buf, t: Double) {
    // four landings; between the last two he turns over
    val at = doubleArrayOf(-150.0, 230.0, 620.0, 1330.0, 1900.0)
    val i = (0..3).last { t >= at[it] }
    val ms = at[i + 1] - at[i]
    val q = (t - at[i]) / ms % 1.0 // after the last landing he goes on hopping
    val high = doubleArrayOf(2.0, 3.0, 4.0, 2.0)[i] * 4 * q * (1 - q)
    val near = min(q, 1 - q) * ms
    val press = if (near < 70) 1 - near / 70 else 0.0
    val spring = 7 - rnd(4 * press) // it folds up on landing
    val a = if (i == 2) PI / 2 * tk(up(q, 0.14, 0.72), 0.2) else 0.0 // in quarters: crisp
    val foot = 22.5 - high
    val cy = foot - 5 - 4.5
    if (a > 0.05 && a < 2 * PI - 0.05) b.pogoAt(12.0, min(cy + 1.5, 12.0), a, 7) else b.pogoAt(11.0, foot - spring - 4, 0.0, spring)
    b.ink(Ink.AMBER) { for (x in 6..18) b.put(x, 23, if (press > 0.3 || abs(x - 12) < 6 - high / 2) 0.5 else 0.2) }
}

private fun Buf.pogoAt(x: Double, y: Double, a: Double, spring: Int) {
    val coil = List(spring) { listOf(".........LLL.", "...........LL", ".........LLL.", "........LL...")[it % 4] }
    art(POGO + coil, x, y, 5.0, 8.0, a)
}

private val TINY_POGO = listOf(".nnn....", ".SSS.WWW", ".SSS..W.", ".GGSSSW.", ".GGG..W.", "..BBB.W.", "....WWWW")

private fun pogoS(b: Buf, t: Double) { // a tiny one hops over the word
    val q = (t % 420) / 420
    val h = rnd(2 * 4 * q * (1 - q))
    val x = 8 + rnd(2.5 * sin(t / 700))
    b.art(TINY_POGO.drop(1), x, 2 - h)
    b.ink(Ink.SILVER) { for (y in 8 - h..7) b.put(x + 5 + (y + h) % 2, y, 1.0) }
}

// --- boy: a slingshot is drawn, the stone knocks a can off the fence --------------------------------------------------------------------

private val CAN = listOf("LLLLL", "RRRRR", "RWWWR", "RRRRR", "LLLLL")

private fun sling(b: Buf, t: Double) {
    val inY = rnd(12 * (1 - ease(up(t, 0.0, 200.0))))
    val pull = ease(up(t, 220.0, 430.0))
    val shot = 740.0
    val fly = t - shot
    val hit = shot + 130
    // the fence and the can
    b.ink(Ink.BROWN) { for (x in 0..24) { b.put(x, 7, if (x % 8 == 4) 0.2 else 0.45) } }
    if (t < hit) b.art(CAN, 10, 2) else {
        val q = (t - hit) / 1000
        b.art(CAN, 12.0 + 8 * q, 4 - 20 * q + 34 * q * q, 2.0, 2.0, 9 * q)
        val s = up(t, hit, 200.0)
        if (s < 1) b.ink(Ink.YELLOW) { for (i in 0..7) { val g = PI * i / 4; b.soft(12 + (2 + 2 * s) * cos(g), 5 + (2 + 2 * s) * sin(g), 12 + (4 + 3 * s) * cos(g), 5 + (4 + 3 * s) * sin(g), 1 - s * 0.7) } }
    }
    // the fork
    val jolt = if (fly in 0.0..120.0) -1 else 0
    val fork = Mask().rect(11, 19, 13, 24).seg(12.0, 19.5, 5.5, 14.5, 2.6).seg(12.0, 19.5, 18.5, 14.5, 2.6).seg(5.0, 14.5, 4.5, 10.0, 2.3).seg(19.0, 14.5, 19.5, 10.0, 2.3).shift(0, inY + jolt)
    b.front(fork, Ink.BROWN, 0.62)
    // the band and the pouch
    val snap = if (fly > 0) 1.8 * cos(fly / 38) * (1 - up(fly, 0.0, 420.0)) else 0.0
    val py = (if (fly > 0) 14.5 + snap else 13 + 8.5 * pull) + inY
    b.ink(Ink.WHITE) {
        for (x0 in doubleArrayOf(4.5, 19.5)) {
            val m = Mask().seg(x0, 10.5 + inY, 12.0, py, 1.5)
            b.off(m)
            b.soft(x0, 10.5 + inY, 12.0, py, 1.0)
        }
    }
    if (fly < 0) {
        b.off(mask { x, y -> hypot(x - 12.0, y - py) <= 3.4 })
        b.ink(Ink.SILVER) { b.disc(12.0, py, 2.3, 1.0); b.set(13, rnd(py) + 1, 0.5) }
    } else if (t < hit) b.ink(Ink.SILVER) { val q = fly / 130; b.disc(12.0, 20 - 14 * q, 2.2 - 1.1 * q, 1.0) }
}

private fun slingS(b: Buf, t: Double) { // a can under the word is hit and hops
    val q = (t % 900) / 900
    val hop = up(q, 0.35, 0.5)
    val a = if (hop > 0 && hop < 1) 2 * PI * hop else 0.0
    b.art(CAN, 12.0, 21.0 - 2 * 4 * hop * (1 - hop) * 0.8, 2.0, 2.0, a)
    b.ink(Ink.SILVER) { if (q < 0.35) b.disc(2 + 8 * q / 0.35, 20.0, 0.8, 1.0) }
}

// --- people: acrobats build a pyramid -------------------------------------------------------------------------------------------------

private val ACROBAT = listOf("S.SSS.S", "S.SSS.S", "S..s..S", ".SRRRS.", "..RRR..", "..R.R..", "..W.W..")
private val ACROBAT_TOP = listOf("..SSS..", "..SSS..", "S..s..S", ".SYYYS.", "..YYY..", "..Y.Y..", ".WW.WW.")

private fun pyramid(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (x in 3..21) b.put(x, 22, 0.45) }
    val shake = if (t in 820.0..1120.0) tk(t, 75.0) % 2 else 0
    for (i in 0..2) b.art(if (i == 1) ACROBAT else ACROBAT.map { it.replace('R', 'B').replace('r', 'b') }, 2 + i * 7, 15)
    val mid = rnd(-12 * (1 - ease(up(t, 120.0, 180.0))))
    if (t > 120) for (i in 0..1) b.art(ACROBAT.map { it.replace('R', 'G').replace('r', 'g') }, 5 + i * 7 + (if (i == 0) shake else -shake), 8 + mid)
    if (t > 520) { // the smallest one turns over in the air and lands on top
        val q = up(t, 520.0, 300.0)
        val x = -2 + 14 * q
        val y = 4 + 8 * (1 - q) - 22 * q * (1 - q)
        if (q < 1) b.art(ACROBAT_TOP, x, y, 3.0, 3.0, 2 * PI * q, edge = true) else b.art(ACROBAT_TOP, 9, 1)
    }
}

private fun pyramidS(b: Buf, t: Double) { // an acrobat under the word lands now on his feet, now on his hands
    val k = tk(t, 260.0)
    val x = 9 + intArrayOf(-4, 0, 4, 0)[k % 4]
    b.art(if (k % 2 == 0) ACROBAT else ACROBAT.reversed(), x, if (t % 260 < 110) 17 else 18)
}

// --- people: three in a conga line, all kick on the beat --------------------------------------------------------------------------------------

private val CONGA = listOf( // heads: hair in a tail, a party hat, a top hat
    listOf(".......", "..nnn..", "nnnSSS.", "n.SS_S.", "n.SSSS."),
    listOf("...Y...", "..YYY..", ".SSSSS.", ".SSS_S.", ".SSSSS."),
    listOf("..LLL..", "..LLL..", ".LLLLL.", "..SS_S.", "..SSSS."),
)
private val CONGA_BODY = listOf(".......", ".HHHSSSSS", ".HHHH..", ".HHHH..")
private val CONGA_LEAD = listOf("......S", ".HHHSSS", ".HHHH..", ".HHHH..")
private val CONGA_STAND = listOf(".BBBB..", ".BB.BB.", ".BB.BB.", ".BB.BB.", ".BB.BB.", ".BB.BB.", ".WW.WW.")
private val CONGA_RIGHT = listOf(".......W", ".BBB..BW", ".BBBBBB.", ".BB.BB..", ".BB.....", ".BB.....", ".BB.....", ".WWW....")
private val CONGA_LEFT = listOf("W.......", "WB..BBB.", ".BBBBBB.", "..BB.BB.", ".....BB.", ".....BB.", ".....BB.", ".....WWW")

private fun conga(b: Buf, t: Double) {
    val beat = 280.0
    val n = tk(t, beat)
    val kick = t % beat < 190
    val side = if (n % 2 == 0) 1 else -1
    b.ink(Ink.AMBER) { for (i in 3..21) b.put(i, 21, 0.4) }
    for (i in 0..2) {
        val x = i * 8 + (if (kick) 0 else side)
        val y = if (kick) 4 else 5
        b.art((if (i == 2) CONGA_LEAD else CONGA_BODY).map { it.replace('H', "PGR"[i]) }, x, y + 5)
        b.art(if (!kick) CONGA_STAND else if (side > 0) CONGA_RIGHT else CONGA_LEFT, x - (if (kick && side < 0) 2 else 0), y + (if (kick) 8 else 9))
        b.art(CONGA[i], x, y)
    }
}

private fun congaS(b: Buf, t: Double) { // three heads in party hats bob under the word
    val k = tk(t, 170.0)
    for (i in 0..2) {
        val rows = listOf("..H..", ".HHH.", "SSSS.", "SS_SS", "SSSS.", ".SS..").map { it.replace('H', charArrayOf('R', 'Y', 'C')[i]) }
        b.art(rows, 4 + i * 6, if (Math.floorMod(k - i, 3) == 0) 17 else 18)
    }
}

// --- people: grey umbrellas go one way, a bright one comes against them, and those it meets light up ----------------------------------------

private val BROLLY = listOf(
    "......L......",
    "....RRRRR....",
    "..RRRRRRRRR..",
    ".RRRRRRRRRRR.",
    "RRRRRRRRRRRRR",
    "RR.RRR.RRR.RR",
)
private val WALKERS = listOf(
    listOf(".SSS.L.", ".SS_.L.", ".SSS.L.", "YYYYSL.", "YYYY...", "YYYY...", ".Y.Y...", ".Y..Y..", "WW..WW."),
    listOf(".SSS.L.", ".SS_.L.", ".SSS.L.", "YYYYSL.", "YYYY...", "YYYY...", ".YY....", ".YY....", ".WWW..."),
)

private fun Buf.walker(x: Int, y: Int, step: Int, rgb: Char, lit: Boolean, turn: Int, flip: Boolean) {
    val dome = BROLLY.mapIndexed { j, r -> r.mapIndexed { i, ch ->
        if (ch != 'R') ch else { // the ribs run round when it twirls
            val k = Math.floorMod(i - 6 + (if (j < 3) (i - 6) else 0) + turn, 4)
            if (j in 1..4 && k == 2 && j > 1) rgb.lowercaseChar() else rgb
        }
    }.joinToString("") }
    val body = WALKERS[step].map { "..." + it }
    val front = rgb == 'R'
    val rest = if (front) body else body.map { it.replace('Y', 'i').lowercase() }
    if (front) art(dome + rest, x, y, edge = true) else {
        art(rest, x, y + 6, flip = flip, v = 0.75)
        art(if (lit) dome else dome.map { it.lowercase() }, x, y, edge = true, v = if (lit) 0.7 else 0.75)
    }
}

private fun brollies(b: Buf, t: Double) {
    val step = tk(t, 170.0) % 2
    b.ink(Ink.SILVER) { for (x in 3..21) b.put(x, 22, if (Math.floorMod(x - tk(t, 170.0), 5) < 3) 0.3 else 0.12) }
    val go = -tk(t, 170.0)
    for (i in 0..3) {
        val x = -5 + i * 12 + go
        b.walker(x, 3 + (step + i) % 2, (step + i) % 2, if (i % 2 == 0) 'B' else 'G', t > 900 + abs(x - 6) * 22 , 0, true)
    }
    val q = ease(up(t, 0.0, 620.0))
    val hop = if (t in 760.0..900.0) 1 else 0
    b.walker(rnd(-2 + 8 * q), 7 - hop, if (q < 1) step else 1, 'R', true, if (t > 760) tk(t, 70.0) else 0, false)
}

private fun brolliesS(b: Buf, t: Double) { // three little umbrellas bob under the word, the middle one is bright
    val p = tk(t, 200.0) % 4
    val k = p / 2
    val top = listOf("...L...", ".RRRRR.", "RRRRRRR", "R.R.R.R", "...L...", "..LL...")
    val grey = top.map { it.replace('R', 'b').lowercase() }
    b.art(grey.take(4), 1, 17 + k)
    b.art(grey.take(4), 17, 18 - k)
    b.art(top, 9, if (p == 1 || p == 2) 17 else 18, edge = true)
    for (x in 0..24) b.a[16 * 25 + x] = 0f
}

// --- voice: a rooster crows on a fence ------------------------------------------------------------------------------------------------

private val ROOSTER = listOf( // without the head
    "..GGG..............",
    ".GGGGG.............",
    "GG..GGG....WWWW....",
    "G.GGGGGG..WWWWW....",
    "GGG..GGG.WWWWWW....",
    "GG.G.GGGWWWWWWW....",
    "G..G.GGWWWWWWWWW...",
    "...GGWWWwwwwWWWW...",
    "....WWWwWWWwWWWW...",
    "....WWWWwwwWWWW....",
    ".....WWWWWWWWW.....",
    "......WWWWWW.......",
    "........O.O........",
    "........O.O........",
    ".......OO.OO.......",
)
private val COCK_HEAD = listOf("..R.R.R..", "..RRRRR..", "..WWWW...", ".WWW_WOO.", ".WWWWWOOO", ".WWWWRR..", ".WWWWRR..", ".WWWW....")
private val COCK_CROW = listOf(".R.R.R...", ".RRRRR..O", "..WWWWOOO", ".WW_WWO..", ".WWWWW...", ".WWWWROOO", ".WWWWR...", ".WWWW....")

private fun rooster(b: Buf, t: Double) {
    val crow = t in 480.0..1420.0
    b.ink(Ink.BROWN) {
        for (x in 0..24) { b.put(x, 21, 0.55); b.put(x, 22, 0.3) }
        for (p in intArrayOf(5, 12, 19)) for (y in 20..24) for (d in 0..1) b.put(p + d, y, if (d == 0) 0.6 else 0.35)
    }
    val puff = if (t in 300.0..480.0) 1 else 0
    b.art(ROOSTER, 1, 6)
    b.art(if (crow) COCK_CROW else COCK_HEAD, 9 - puff, (if (crow) 0 else 1 + puff))
    if (crow) b.ink(Ink.YELLOW) {
        for (k in 0..1) { val q = ((t - 480) / 420 + k * 0.5) % 1.0; val r = 2.5 + 7 * q; for (g in -4..4) { val a = 0.12 + g * 0.17; b.dot(16.5 + r * cos(a), 3.0 + r * sin(a), 1 - 0.45 * q) } }
    }
}

private fun roosterS(b: Buf, t: Double) { // his head over the word, the beak opens
    val open = tk(t, 320.0) % 2 == 1
    b.art((if (open) COCK_CROW else COCK_HEAD).take(8), 7, 0)
    if (open) b.ink(Ink.YELLOW) { for (k in 0..1) for (g in -1..1) b.put(17 + k * 2 + (if (g == 0) 1 else 0), 3 + g * (1 + k), if (tk(t, 160.0) % 2 == k) 1.0 else 0.35) }
}

// --- voice: a frog blows up its throat and croaks -----------------------------------------------------------------------------------------

private val FROG = listOf(
    "....GGG.......GGG....",
    "...GGGGG.....GGGGG...",
    "...G___G.....G___G...",
    "...G_W_GGGGGGG_W_G...",
    "...GGGGGGGGGGGGGGG...",
    "..GGGGGGG.G.GGGGGGG..",
    ".GGGGGGGGGGGGGGGGGGG.",
    ".GGGGGGGGGGGGGGGGGGG.",
    ".___________________.",
    ".GGGGGGGGGGGGGGGGGGG.",
    "..GGGGGGGGGGGGGGGGG..",
)

private fun frog(b: Buf, t: Double) {
    val croak = t in 620.0..860.0 || t in 1180.0..1420.0
    val air = if (t < 620) ease(up(t, 180.0, 420.0)) else if (t < 860) 1 - ease(up(t, 640.0, 160.0)) else if (t < 1180) ease(up(t, 880.0, 280.0)) else 1 - ease(up(t, 1200.0, 160.0))
    val shake = if (croak) tk(t, 50.0) % 2 else 0
    val y0 = 2 - (if (air > 0.8) 1 else 0)
    b.ink(Ink.GREEN) { for (x in 2..22) for (y in 22..23) b.put(x, y, if (y == 22) 0.35 else 0.2) } // the leaf
    // hind legs and forelegs
    b.ink(Ink.GREEN) {
        b.shade(Mask().ellipse(3.5, 18.5, 3.2, 3.6).ellipse(20.5, 18.5, 3.2, 3.6), 0.42)
        b.shade(Mask().rect(6, 14, 18, 20), 0.5)
        b.shade(Mask().rect(5, 20, 8, 21).rect(16, 20, 19, 21), 0.9)
    }
    b.art(FROG, 2, y0 + shake)
    if (croak) for (x in 4..20) { b.set(x, y0 + 9 + shake, 0.0); b.ink(Ink.ROSE) { if (x in 8..16) b.set(x, y0 + 9 + shake, 0.4) } }
    val r = 2.6 + 4.2 * air
    val cy = y0 + 10.5 + r * 0.75
    val sac = mask { x, y -> hypot((x - 12.0) / 1.22, y - cy) <= r && y >= y0 + 10 }
    b.front(sac, Ink.CREAM, 0.82)
    if (croak) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) for (k in 0..1) { val q = ((t % 240) / 240 + k * 0.5) % 1.0; for (g in -2..2) b.dot(12 + s * (9 + 4 * q), 7 + g * (1 + q), 0.9 * (1 - q)) } }
}

private val TINY_FROG = listOf(".GG...GG.", "G_GGGGG_G", "GGGGGGGGG", "_________", "GGGGGGGGG")

private fun frogS(b: Buf, t: Double) { // it croaks under the word
    val a = abs(sin(t / 300))
    b.art(TINY_FROG, 8, 17)
    b.ink(Ink.CREAM) { for (y in 21..24) for (x in 0..24) if (hypot((x - 12.0) / 1.4, y - 21.0) <= 0.6 + 2.8 * a) b.set(x, y, if (y == 21 || x < 12) 1.0 else 0.75) }
}

// --- voice: an opera diva on the stage throws back her head and sings ------------------------------------------------------------------------

private val DIVA_CALM = listOf(
    "......nnnn....",
    ".....nnnnnn...",
    ".NN.nnnSSSS...",
    "NNNNnnSS_SS...",
    "NNNN.nSSSSSS..",
    ".NN..nSSSS....",
    ".....SSSSRR...",
    "......SSSSS...",
    "......SSS.....",
    "......SSS.....",
)
private val DIVA_SINGS = listOf(
    ".....nnnn.....",
    "....nnnnSSS...",
    ".NN.nnnS__SS..",
    "NNNNnnSSSSSSS.",
    "NNNN.nSSSSSR..",
    ".NN..nSSS.....",
    ".....SSSS.....",
    "......SSSSRR..",
    "......SSSSS...",
    "......SSS.....",
)
private val GOWN = listOf(
    "....PPPPP......",
    "...PPPPPPP.....",
    "...PPPPPPP.....",
    "....PPPPP......",
    "....YYYYY......",
    "...PPpPPPP.....",
    "..PPPpPPpPP....",
    "..PPpPPPpPPP...",
    ".PPPpPPPPpPPP..",
    ".PPpPPPPPPpPPP.",
    "PPPpPPPPPPpPPPP",
)

private fun diva(b: Buf, t: Double) {
    val sing = t > 480
    // the curtain's edge and the boards
    b.ink(Ink.RED) { for (y in 0..20) for (x in 0..(if (y < 4) 4 else if (y in 13..18) 1 else 2)) b.put(x, y, if (x % 2 == 0) 0.35 else 0.15) }
    b.ink(Ink.BROWN) { for (x in 3..21) { b.put(x, 22, 0.45); b.put(x, 23, 0.2) } }
    b.art(GOWN, 4, 11, edge = true)
    b.art(if (sing) DIVA_SINGS else DIVA_CALM, 4, 1)
    // the arm: on her breast, then flung out
    if (!sing) b.ink(Ink.SKIN) { for ((x, y) in listOf(8 to 13, 9 to 14, 10 to 14, 11 to 13)) { b.set(x, y, 1.0); b.set(x, y + 1, 0.0) } }
    else {
        val q = ease(up(t, 480.0, 160.0))
        val last = 12 + rnd(9 * q)
        b.ink(Ink.SKIN) {
            for (x in 11..last) {
                val y = rnd(13.0 - 3.0 * q * (x - 10) / 11)
                if (x > 11) for (d in intArrayOf(-1, 2)) b.set(x, y + d, 0.0)
                b.set(x, y, 1.0)
                b.set(x, y + 1, if (x < last - 2) 0.7 else 0.0)
            }
            b.set(last + 1, rnd(13.0 - 3.0 * q) - 1, 1.0)
        }
    }
    // the note swells out of her mouth
    if (t > 620) b.ink(Ink.YELLOW) {
        for (k in 0..2) {
            val r = 4.5 + 9 * (((t - 620) / 640 + k / 3.0) % 1.0)
            if ((t - 620) / 640 + k / 3.0 < 0.67 && k > 0) continue
            for (g in 0..16) { val a = -1.0 + g * 0.08; val x = 13 + r * cos(a); val y = 7.0 + r * sin(a); if (y < 9.6) b.dot(x, y, 1.0) }
        }
    }
}

private val TINY_DIVA = listOf(".nn....", "nnSSS..", "nSS_SS.", ".SSS...", "..SSSS.", ".PPP...", "PPPPP..")

private fun divaS(b: Buf, t: Double) { // a tiny one sings under the word, the sound flies to the side
    b.art(TINY_DIVA, 5, 17)
    val k = tk(t, 150.0) % 4
    b.ink(Ink.YELLOW) { for (i in 0..2) if (k > i) { val x = 12 + i * 3; for (y in -i - 0..i) b.put(x + (if (abs(y) == i && i > 0) 0 else 1), 20 + y, if (k == i + 1) 1.0 else 0.55) } }
}

// --- steps: two tap shoes beat a tattoo ---------------------------------------------------------------------------------------------------

private val TAP = listOf(
    "..WWWW....",
    "..WWWWW...",
    "rrWWWWWrr.",
    "rrrWWWrrrr",
    "LLLLLLLLLL",
    "LLL.......",
)

private fun tap(b: Buf, t: Double) {
    b.ink(Ink.BROWN) { for (x in 2..22) { b.put(x, 21, 0.45); b.put(x, 22, if (x % 5 == 2) 0.08 else 0.2) } }
    // toes turned out, they tap in turn; then a jump, heels click, and both land
    val ms = 170.0
    val n = tk(t, ms)
    val q = (t % ms) / ms
    val air = up(t, 850.0, 330.0)
    val jump = rnd(5.2 * 4 * air * (1 - air))
    val near = if (air > 0.25 && air < 0.75) 2 else 0
    for (s in intArrayOf(-1, 1)) {
        val mine = (if (s < 0) 0 else 1) == n % 2 && air <= 0 || air >= 1 && n % 2 == 0
        val a = if (mine && q < 0.6) 0.5 else if (jump > 0) -0.35 else 0.0
        val heel = 12 + s * (3 - near)
        b.ink(Ink.BLUE) { for (y in 0..15 - jump) for (d in 0..3) b.set(heel + s * d, y, if (d == 1) 0.5 else if (y == 15 - jump) 0.55 else 0.3) }
        b.art(if (s > 0) TAP else TAP.map { it.reversed() }, heel.toDouble() - s, 19.0 - jump, if (s > 0) 0.0 else 9.0, 4.0, -a * s, edge = true)
        if ((mine && q >= 0.6 || air in 0.45..0.6) && jump !in 1..3) b.ink(Ink.YELLOW) {
            if (air in 0.4..0.65) { for (k in -1..1) b.soft(12.0 + k * 1.2, 21.5 - jump + 1, 12 + k * 3.0, 24.5 - jump + 1 - abs(k), 1.0, 0.6) } // the heels met
            else for (k in 0..2) b.soft(12 + s * 11.3, 17.5 - k * 1.2, 12 + s * (12.3 - k * 0.9), 16 - k * 2.2, 1.0)
        }
    }
}

private val TINY_TAP = listOf("bbb....", "WWW....", "rrWWrr.", "rrrWrrr", "LLLLLLL")

private fun tapS(b: Buf, t: Double) { // two shoes tap in turn under the word
    val n = tk(t, 170.0)
    for (i in 0..1) b.art(TINY_TAP, 4 + i * 9, if (n % 2 == 0 && n / 2 % 2 == i) 17 else 19)
    if (n % 2 == 1) b.ink(Ink.YELLOW) { val x = if (n / 2 % 2 == 0) 11 else 20; b.put(x, 20, 1.0); b.put(x, 18, 0.7) }
}

// --- steps: a dinosaur's foot comes down and the ground cracks --------------------------------------------------------------------------------

private val CLAW = listOf(
    ".....ggggggggggg.....",
    ".....gg.gg.gg.gg.....",
    ".....ggggggggggg.....",
    ".....gg.gg.gg.gg.....",
    ".....ggggggggggg.....",
    ".....ggggggggggg.....",
    ".....gg.gg.gg.gg.....",
    ".....ggggggggggg.....",
    ".....ggggggggggg.....",
    "....ggg.gg.gg.ggg....",
    "....ggggggggggggg....",
    "...ggggggggggggggg...",
    "..ggggggggggggggggg..",
    ".ggggg.ggggggg.ggggg.",
    "ggggg..ggggggg..ggggg",
    "ggggg..ggggggg..ggggg",
    "WWWW...gWWWWWg...WWWW",
    "WWW....WWWWWWW....WWW",
    "WW......WWWWW......WW",
    "W........WWW........W",
)

private fun stomp(b: Buf, t: Double) {
    // it stands, goes up, comes down with all its weight
    val rise = ease(up(t, 330.0, 320.0)) * (1 - up(t, 720.0, 90.0))
    val first = up(t, 0.0, 110.0)
    val dy = rnd(-10 * rise - 12 * (1 - first))
    val quake = if (t in 110.0..260.0 || t in 810.0..1080.0) tk(t, 45.0) % 2 else 0
    val ground = 19 + quake
    b.ink(Ink.BROWN) { for (y in ground..24) for (x in 0..24) b.put(x, y, if (y == ground) 0.6 else 0.27) }
    // cracks run from under it
    val c = up(t, 810.0, 260.0)
    if (c > 0) for ((i, k) in listOf(listOf(12, 20, 11, 22, 13, 24), listOf(7, 19, 5, 21, 6, 24), listOf(17, 19, 19, 21, 18, 24), listOf(4, 19, 1, 20, 0, 20), listOf(20, 19, 23, 20, 24, 20)).withIndex()) {
        val cut = Mask().seg(k[0] + 0.0, k[1] + 0.0, k[2] + 0.0, k[3] + 0.0, 1.5)
        if (c > 0.5) cut.seg(k[2] + 0.0, k[3] + 0.0, k[4] + 0.0, k[5] + 0.0, if (i == 0) 1.5 else 1.1)
        b.off(cut.shift(0, quake))
    }
    b.art(CLAW, 2, dy + quake, edge = true, v = 1.35)
    // clods fly up
    val q = up(t, 810.0, 480.0)
    if (q > 0 && q < 1) b.ink(Ink.AMBER) { for (s in intArrayOf(-1, 1)) for (i in 0..1) b.disc(12 + s * (9.5 + i * 1.5 + 2 * q), 18 - (30 + i * 14) * q * (1 - q), 0.9, 1.0) }
}

private val TRACK = listOf("W..W..W", "GG.G.GG", ".GGGGG.", "..GGG..", "...G...")

private fun stompS(b: Buf, t: Double) { // three-toed tracks are stamped under the word one by one
    val n = 1 + tk(t, 260.0) % 4
    for (i in 0..2) if (n > i) b.art(TRACK, 1 + i * 8, (if (i == 1) 20 else 18) - (if (n == i + 1 && t % 260 < 90) 1 else 0), v = if (n == i + 1) 1.0 else 0.6)
}

// --- steps: a boot's print on the Moon, the flag, the Earth over it ------------------------------------------------------------------------------

private val SOLE = listOf(
    "...wwwww..",
    "..wWWWWWw.",
    ".wWWWWWWWw",
    ".w.......w",
    ".wWWWWWWWw",
    ".w.......w",
    "..wWWWWWw.",
    "...w...w..",
    "...wWWWw..",
    "...wwwww..",
    "..........",
    "...wwwww..",
    "..wWWWWWw.",
    "..wWWWWWw.",
    "...wwwww..",
)
private val BOOT = listOf(
    "..LLLLLL.....",
    "..LLLLLL.....",
    "..WWWWWW.....",
    "..LLLLLL.....",
    "..LLLLLLL....",
    "..LLLLLLLLL..",
    ".LLLLLLLLLLL.",
    ".LLLLLLLLLLL.",
    ".ll.ll.ll.ll.",
)

private fun moonStep(b: Buf, t: Double) {
    val hor = 8
    b.ink(Ink.SILVER) { Grid.each { x, y -> val h = hor + (x - 12) * (x - 12) / 60; if (y >= h) b.put(x, y, if (y == h) 0.55 else 0.2) } }
    // the Earth
    b.ink(Ink.BLUE) { b.shade(Mask().circle(17.5, 4.0, 2.9), 0.75) }
    val turn = tk(t, 420.0)
    b.ink(Ink.GREEN) { for ((x, y) in listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1, 0 to -1, 3 to 2, 1 to 2)) { val gx = 15 + Math.floorMod(x + turn, 5); if (hypot(gx - 17.5, y + 3 - 4.0) < 2.4) b.set(gx, y + 3, 0.4) } }
    // the boot goes up and leaves its print
    val x0 = 8
    val y0 = 9
    val lift = t - 260
    for ((j, r) in SOLE.withIndex()) for ((i, ch) in r.withIndex()) {
        val on = (-1..1).any { dy -> (-1..1).any { dx -> SOLE.getOrNull(j + dy)?.getOrNull(i + dx) in setOf('w', 'W') } }
        if (on) b.ink(Ink.ICE) { b.set(x0 + i, y0 + j, if (ch == 'W') 1.0 else if (ch == 'w') 0.5 else 0.0) }
    }
    if (lift < 260) b.art(BOOT, x0 - 1, 13 - rnd(22 * ease(up(t, 200.0, 280.0))), edge = true)
    // the flag
    val f = ease(up(t, 620.0, 200.0))
    if (t > 620) {
        val fy = rnd(-12 * (1 - f))
        b.ink(Ink.WHITE) { for (y in 2..15) { b.set(3, y + fy, 0.0); b.set(5, y + fy, 0.0); b.set(4, y + fy, 1.0) } }
        for (y in 0..4) for (x in 0..6) {
            val w = rnd(0.6 * sin(x * 0.9 - t / 130))
            b.ink(if (x < 3 && y < 3) Ink.BLUE else if (y % 2 == 0) Ink.RED else Ink.WHITE) { b.set(5 + x, 3 + y + fy + w, if (x < 3 && y < 3) 0.35 else if (y % 2 == 0) 0.95 else 0.4) }
        }
    }
}

private fun moonStepS(b: Buf, t: Double) { // boot prints in the dust under the word
    val n = 1 + tk(t, 300.0) % 4
    val print = listOf(".WWWW", "W.W.W", "W.W.W", ".WWWW")
    for (i in 0..2) if (n > i) b.art(print.map { it + ".WW" }, 1 + i * 8, if (i % 2 == 0) 17 else 20, v = if (n == i + 1) 1.0 else 0.6)
}

// --- steps: a centipede in many shoes -----------------------------------------------------------------------------------------------------------------

private fun centipede(b: Buf, t: Double) {
    val inx = -22 * (1 - ease(up(t, 0.0, 380.0)))
    val stand = t in 840.0..1240.0 // it stops and looks at us
    val run = if (t < 840) t else if (stand) 840.0 else t - 400
    b.ink(Ink.BROWN) { for (x in 2..22) b.put(x, 22, if (Math.floorMod(x + tk(run, 60.0), 5) < 3) 0.4 else 0.12) }
    val inks = intArrayOf(Ink.RED, Ink.YELLOW, Ink.CYAN, Ink.PINK, Ink.ORANGE)
    fun seg(i: Int) = 1.5 + i * 4.1 + inx to 14.0 + 1.0 * sin(i * 1.3 - run / 120)
    // legs: a wave of steps runs along them
    for (i in 0..4) {
        val (x, y) = seg(i)
        val fy = 20 - rnd(2.2 * max(0.0, sin(run / 85 - i * 1.9)))
        val fx = rnd(x)
        b.ink(Ink.LIME) { for (yy in rnd(y) + 2 until fy) b.put(fx, yy, 0.45) }
        b.ink(inks[i]) { b.set(fx - 1, fy, 1.0); b.set(fx, fy, 1.0); for (d in -1..1) b.set(fx + d, fy + 1, 1.0) }
    }
    for (i in 0..3) { val (x, y) = seg(i); b.front(mask { p, q -> hypot(p - x, q - y) <= 2.6 }, if (i % 2 == 0) Ink.GREEN else Ink.LIME, if (i % 2 == 0) 0.6 else 0.95) }
    val hx = rnd(17.5 + inx)
    val hy = 10 + (if (stand) 0 else rnd(0.6 * sin(run / 120)))
    val head = mask { p, q -> hypot(p - hx + 0.0, q - hy + 0.0) <= 4.6 }
    val eyes = Mask()
    val blink = t in 1000.0..1090.0
    for (s in intArrayOf(-1, 1)) { val ex = hx + s * 2 + (if (stand) 0 else 1); if (!blink) eyes.rect(ex, hy - 2, ex, hy) else eyes.cells(ex, hy - 1) }
    if (stand) eyes.cells(hx - 2, hy + 2, hx - 1, hy + 3, hx, hy + 3, hx + 1, hy + 3, hx + 2, hy + 2) else eyes.cells(hx, hy + 2, hx + 1, hy + 2, hx + 2, hy + 2)
    b.front(head, Ink.GREEN, 0.85, eyes)
    b.ink(Ink.LIME) { for (s in intArrayOf(-1, 1)) { val w = rnd(0.7 * sin(t / 90 + s)); b.put(hx + s * 2, hy - 5, 0.7); b.put(hx + s * 2 + s, hy - 6, 0.7); b.ink(Ink.RED) { b.put(hx + s * 3 + w, hy - 7, 1.0); b.put(hx + s * 3 + w + s, hy - 7, 1.0) } } }
}

private fun centipedeS(b: Buf, t: Double) { // a little one crawls along under the word
    for (i in 0..4) {
        val y = 18 + (if (Math.floorMod(i - tk(t, 130.0), 5) < 2) 0 else 1)
        val x = 3 + i * 3 + Math.floorMod(tk(t, 260.0), 2)
        b.ink(if (i % 2 == 0) Ink.GREEN else Ink.LIME) { for (dx in 0..2) for (dy in 0..2) b.put(x + dx, y + dy, if (i % 2 == 0) 0.5 else 0.9) }
        b.ink(Ink.RED) { val s = Math.floorMod(i + tk(t, 130.0), 2); b.put(x + s, 22, 1.0); b.put(x + s + 1, 22, 1.0) }
    }
    val x = 18 + Math.floorMod(tk(t, 260.0), 2)
    b.art(listOf("R..R", "GGGG", "G_G_", "GGGG", "GGG."), x, 17)
}

// --- past: a dinosaur's skeleton in a museum lifts its head -----------------------------------------------------------------------------------

private val REX = listOf( // the body; the head is apart
    "............EE...........",
    "..........EEE............",
    "E......E.EE..............",
    "EE...EEEEEE.e............",
    ".EE.EEE.E.E.EE...........",
    "..EEEE.E.E.E.............",
    "...EEEE..E.E.............",
    "....EEEE.................",
    "....EE.EE................",
    "....EE...EE..............",
    ".....EE..EE..............",
    "......E.EE...............",
    ".....EE.E................",
    ".....EEE.EEE.............",
)
private val REX_HEAD = listOf("..EEEEEE...", ".EEEEEEEEE.", "EEE__EEEE_E", "EEE__EEEEEE", ".EEEEEEEEEE")
private val REX_TEETH = listOf(".EE.E.E.E.E")
private val REX_JAW = listOf("EE.E.E.E.E.", "EEEEEEEEEE.", ".EEEEEEEE..")

private fun museum(b: Buf, t: Double) {
    val lift = ease(up(t, 560.0, 260.0))
    val roar = t > 860
    val shake = if (t in 880.0..1300.0) tk(t, 70.0) % 2 else 0
    // the plinth and the ropes
    b.ink(Ink.SILVER) { for (x in 4..20) { b.put(x, 21, 0.6); b.put(x, 22, 0.28) } }
    b.art(REX, 0, 7)
    val hx = 11
    val hy = 7 - rnd(5 * lift)
    b.ink(Ink.CREAM) { b.soft(11.5, 8.0, hx + 1.5, hy + 3.0, 0.9); b.soft(12.5, 9.0, hx + 2.5, hy + 4.0, 0.5) }
    b.art(REX_HEAD, hx + shake, hy, edge = true)
    b.art(REX_TEETH, hx + shake, hy + 5)
    b.art(REX_JAW, hx + shake, hy + (if (roar) 9 else 6))
    if (roar) b.ink(Ink.CREAM) { for (y in 5..8) b.set(hx + shake + 1, hy + y, 0.8) }
    if (t > 640) b.ink(Ink.RED) { b.set(hx + shake + 4, hy + 3, 1.0) } // a spark in the socket
}

private fun museumS(b: Buf, t: Double) { // a skull over the word snaps its jaws
    val open = intArrayOf(0, 1, 2, 2)[tk(t, 150.0) % 4]
    b.art(listOf("..EEEEEE...", ".EEEEEEEEE.", "EEE__EEEE_E", "EEEEEEEEEEE", "EE.E.E.E.E."), 7, 0)
    b.art(listOf("EEEEEEEEEE."), 7, 5 + open)
    b.ink(Ink.CREAM) { for (y in 5..5 + open) { b.put(7, y, 1.0); b.put(8, y, 0.8) } }
}

// --- past: a torch comes into a cave and a mammoth is seen on the wall, painted long ago ----------------------------------------------------------

private val MAMMOTH = listOf(
    "..........OOOO....",
    "...OOO...OOOOOO...",
    "..OOOOO.OOOOOOOO..",
    ".OOOOOOOOOOO_OOO..",
    "OOOOOOOOOOOOOOOO..",
    "OOOOOOOOOOOOO_OO..",
    "O_OOOOOOOOOO__OO.W",
    "O_OOOOOOOOOWW_OO.W",
    "O_OOOOOOOOO_WW_O.W",
    "._OOOOOOOOO__WWWWW",
    ".OOOOOOOOOO__._OO.",
    ".OoOoOoOoOo.._OO..",
)
private val MAMMOTH_LEGS = listOf(listOf(".OO.OO.OO.OO", ".OO.OO.OO.OO", ".OO.OO.OO.OO", ".OO.OO.OO.OO", ".WW.WW.WW.WW"), listOf(".OO.OO.OO.OO", ".OO.OO.OO.OO", "OO..OOOO..OO", "OO...OO...OO", "WW...WW...WW"))

private fun cave(b: Buf, t: Double) {
    val x = 21 + 12 * (1 - ease(up(t, 0.0, 300.0))) // the torch
    val flick = 0.92 + 0.08 * sin(t / 47) * sin(t / 83)
    val reach = (6 + 22 * ease(up(t, 60.0, 300.0))) * flick
    fun light(i: Int, j: Int) = clamp(1.35 - hypot(i - x, j - 11.0) / reach, 0.0, 1.0)
    b.ink(Ink.BROWN) { Grid.each { i, j -> val r = noise(i * 0.4, j * 0.4); b.put(i, j, light(i, j) * (if (r > 0.62) 0.3 else 0.14)) } }
    // the mammoth comes to life: it walks on the spot and throws up its trunk
    val alive = t in 820.0..1480.0
    val step = if (alive) tk(t - 820, 110.0) % 2 else 0
    val painted = Buf()
    painted.art(MAMMOTH_LEGS[step], 1, 15)
    painted.art(MAMMOTH, 1, 3 - step)
    val all = wide(mask { i, j -> painted.a[j * Grid.N + i] > 0f })
    b.off(all)
    for (i in painted.a.indices) if (painted.a[i] > 0f) b.ink(painted.c[i]) { b.set(i % Grid.N, i / Grid.N, painted.a[i] * light(i % Grid.N, i / Grid.N) * 0.95) }
    // the torch itself, its flame licks
    val tx = rnd(x)
    val lick = tk(t, 80.0) % 3
    val flame = listOf(listOf("..O..", ".OY..", ".OYO.", "OYWYO", ".OYO."), listOf("...O.", "..YO.", ".OYO.", "OYWYO", ".OYO."), listOf("..O..", "..Y..", ".OYO.", "OYWYO", "OOYOO"))[lick]
    b.art(listOf("LLL", ".N.", ".N.", ".N.", ".N."), tx - 1, 19, edge = true)
    b.art(flame, tx - 2, 14, edge = true)
}

private val TINY_MAMMOTH = listOf("......OOO.", ".OOOOOOOO.", "OOOOOOO_OO", "OOOOOOOOWO", "OOOOOOO.WW")

private fun caveS(b: Buf, t: Double) { // a little mammoth walks along under the word
    val k = tk(t, 190.0)
    val x = 4 + (if (k % 16 < 8) k % 8 else 8 - k % 8)
    val back = k % 16 >= 8
    b.art(TINY_MAMMOTH, x, 17, flip = back)
    b.ink(Ink.ORANGE) { for (i in intArrayOf(1, 4, 6)) { val dx = if ((k + i) % 2 == 0) 0 else 1; for (y in 22..23) b.put(x + (if (back) 9 - i - dx else i + dx), y, 0.8) } }
}

// --- past: a sandcastle, the wave takes it ------------------------------------------------------------------------------------------------------------

private val CASTLE = listOf(
    "..........RRR........",
    "..........RRRR.......",
    "..........RR.........",
    "..........N..........",
    ".......E.EE.E........",
    ".......EEEEEE........",
    ".......EEEEEE........",
    ".E.E.E.EE__EE.E.E.E..",
    ".EEEEE.EE__EE.EEEEE..",
    ".EEEEE.EEEEEE.EEEEE..",
    ".E__EE.EEEEEE.EE__E..",
    ".E__EE.E.EE.E.EE__E..",
    ".EEEEEEEEEEEEEEEEEE..",
    ".EEEEEEEE__EEEEEEEE..",
    "EEEEEEEE____EEEEEEEE.",
    "EEEEEEEE____EEEEEEEE.",
    "EEEEEEEE____EEEEEEEE.",
)

private fun sandcastle(b: Buf, t: Double) {
    val come = ease(up(t, 560.0, 330.0)) * (1 - ease(up(t, 1020.0, 420.0)))
    val melt = ease(up(t, 840.0, 380.0))
    // under the water it slumps: each column sinks and spreads
    for (x in 0..20) for (y in CASTLE.indices) {
        val ch = CASTLE[y][x]
        if (ch == '.') continue
        val flag = y < 4
        val sink = if (flag) 7.0 * melt else if (y > 13) 0.0 else (13 - y) * (0.62 + 0.25 * hash(x / 3)) * melt
        val px = x + 2
        val py = rnd(4 + y + sink)
        if (ch == '_') { if (melt < 0.3) b.set(px, py, 0.0); continue }
        val left = x == 0 || CASTLE[y][x - 1] in "._"
        val right = x == 20 || CASTLE[y][x + 1] in "._"
        b.ink(dye(ch)) { b.set(px, py, if (flag) 1.0 else if (left) 1.0 else if (right) 0.5 else 0.68 + 0.12 * hash(x * 7 + y)) }
    }
    b.ink(Ink.CREAM) { for (y in 21..24) for (x in 0..24) b.put(x, y, 0.3) }
    // the sea
    if (come > 0) {
        val edge = 25 - 27 * come
        for (y in 0..24) for (x in 0..24) {
            val top = 13 + 1.5 * sin(x * 0.55 + t / 120) + 7 * clamp((edge + 6 - x) / 6, 0.0, 1.0)
            if (x > edge && y >= top) { val foam = y - top < 1.2; b.ink(if (foam) Ink.WHITE else Ink.BLUE) { b.set(x, y, if (foam) 1.0 else 0.42 + 0.12 * sin(x * 0.8 + y + t / 90)) } }
        }
    }
}

private fun sandcastleS(b: Buf, t: Double) { // a little castle under the word, waves lick at it
    b.art(listOf("...R.....", "E.E.E.E.E", "EEEEEEEEE", "EE_EEE_EE", "EEEE_EEEE", "EEEE_EEEE"), 8, 17)
    b.ink(Ink.BLUE) { for (x in 3..21) { val y = rnd(22.6 + 0.9 * sin(x * 0.7 + t / 170) - 0.8 * sin(t / 400)); b.set(x, y, 0.95); for (j in y + 1..24) b.set(x, j, 0.35) } }
}
