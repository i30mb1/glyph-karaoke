package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Looks of truth and lies, crazy, fear, the devil and sadness (16.12.2026). */
internal val LIE_FEAR_LOOKS: List<Look> = listOf(
    Look(Pic.LIE, 0, "нос* вру врал* сказк* мальчик* nose lying boy* tale*", ::pinocchioS, ::pinocchio),
    Look(Pic.LIE, 1, "правд* провер* сердц* пульс* truth* test* heart* prove*", ::detectorS, ::detector),
    Look(Pic.LIE, 2, "обещ* клян* спин* пальц* promise* swear* back finger*", ::crossedS, ::crossed),
    Look(Pic.LIE, 3, "волк* овц* маск* притвор* wolf sheep mask* pretend*", ::wolfSheepS, ::wolfSheep),
    Look(Pic.LIE, 4, "уш* слуш* верил* слов* ear* listen* believed word*", ::noodleEarsS, ::noodleEars),
    Look(Pic.LIE, 5, "рот рук* камен* рим* mouth hand* stone* rome", ::truthMouthS, ::truthMouth),
    Look(Pic.CRAZY, 0, "глаз* круг* круж* голов* eye* spin* round head", ::loonyS, ::loony),
    Look(Pic.CRAZY, 1, "крыш* дом* едет поехал* roof home house slid*", ::roofGoneS, ::roofGone),
    Look(Pic.CRAZY, 2, "музык* шум* гром* бит ритм* music noise loud beat", ::cymbalsS, ::cymbals),
    Look(Pic.CRAZY, 3, "учен* гени* наук* хими* scien* genius lab* chem*", ::scientistS, ::scientist),
    Look(Pic.CRAZY, 4, "крич* ора* козе* коз* scream* yell* shout* goat*", ::goatS, ::goat),
    Look(Pic.CRAZY, 5, "звезд* удар* бол* голов* star* hit dizzy head", ::dizzyS, ::dizzy),
    Look(Pic.FEAR, 0, "ноч* темно* кроват* спать сон* night dark* bed* sleep*", ::underBedS, ::underBed),
    Look(Pic.FEAR, 1, "крик* крич* ужас* лиц* scream* horror face", ::screamS, ::scream),
    Look(Pic.FEAR, 2, "кот кошк* черн* чужо* cat* black stranger*", ::arcCatS, ::arcCat),
    Look(Pic.FEAR, 3, "прят* спрят* голов* пес* hide hiding head sand", ::ostrichS, ::ostrich),
    Look(Pic.FEAR, 4, "дом* спрят* медлен* глаз* shell home hide slow*", ::tortoiseS, ::tortoise),
    Look(Pic.FEAR, 5, "мор* вод* плыть глубин* sea water swim* deep*", ::jawsS, ::jaws),
    Look(Pic.DEVIL, 2, "зме* яблок* соблазн* грех* snake* apple* tempt* sin sins", ::appleSnakeS, ::appleSnake),
    Look(Pic.DEVIL, 3, "вар* кип* ведьм* зель* ад boil* brew* witch* hell", ::cauldronS, ::cauldron),
    Look(Pic.DEVIL, 4, "бес бесы чертен* лет* крыл* imp demon* wing* fly*", ::impS, ::imp),
    Look(Pic.DEVIL, 5, "душ* продал* подпис* сделк* soul* sold sell deal sign*", ::contractS, ::contract),
    Look(Pic.SAD, 3, "цвет* увя* осен* завя* flower* wither* rose fade*", ::droopS, ::droop),
    Look(Pic.SAD, 4, "пес собак* вздох* глаз* dog* sigh* eyes lonely", ::bassetS, ::basset),
    Look(Pic.SAD, 5, "шар* праздн* воздух* один balloon* party air over", ::deflateS, ::deflate),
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

/** What each letter of a drawn picture means: its colour and its light. */
private fun paint(vararg p: Pair<Char, Pair<Int, Double>>) = mapOf(*p)
private val NIGHT = Ink.WHITE to 0.0

/** A picture drawn by hand in letters, over what is there; a letter that is not in [p] is see-through. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, p: Map<Char, Pair<Int, Double>>, flip: Boolean = false, on: (Int, Int) -> Boolean = { _, _ -> true }) {
    for (r in rows.indices) for (k in rows[r].indices) {
        val (rgb, v) = p[rows[r][if (flip) rows[r].length - 1 - k else k]] ?: continue
        if (on(x0 + k, y0 + r)) ink(rgb) { set(x0 + k, y0 + r, v) }
    }
}

// --- lie: Pinocchio, his nose grows in three goes and sprouts a leaf ----------------------------------------------------------------

private fun pinocchio(b: Buf, t: Double) {
    val len = 2 + 3 * ease(up(t, 330.0, 130.0)) + 3 * ease(up(t, 640.0, 130.0)) + 2 * ease(up(t, 950.0, 130.0))
    val jolt = if (t in 330.0..460.0 || t in 640.0..770.0 || t in 950.0..1080.0) 1 else 0
    // a big bow under the chin
    b.ink(Ink.BLUE) { b.shade(Mask().poly(2.6, 18.6, 8.0, 21.0, 2.6, 23.6).poly(13.4, 18.6, 8.0, 21.0, 13.4, 23.6).rect(7, 20, 9, 22), 0.8) }
    val face = Mask().ellipse(8.5, 13.2, 6.3, 6.2)
    val eye = Mask().rect(10, 10, 11, 12)
    val mouth = if (t < 950) Mask().cells(9, 17, 10, 18, 11, 18, 12, 17) else Mask().rect(10, 16, 12, 17)
    b.front(face, Ink.SKIN, 0.45, Mask().add(eye).add(mouth))
    b.ink(Ink.WHITE) { b.set(10 + jolt, 10, 1.0) }
    b.ink(Ink.BROWN) { for ((x, y) in listOf(3 to 9, 3 to 10, 3 to 11, 4 to 9, 4 to 10, 3 to 12, 4 to 12)) b.set(x, y, 0.85) }
    // the hat, a feather in it
    b.ink(Ink.RED) { b.line(14, 6, 17, 2, 0.95); b.line(15, 6, 18, 3, 0.6) }
    b.front(Mask().poly(3.0, 7.4, 14.2, 7.4, 10.0, 0.4), Ink.YELLOW, 0.7)
    b.ink(Ink.RED) { for (x in 4..13) b.set(x, 6, 0.3) }
    b.ink(Ink.YELLOW) { for (x in 2..15) b.set(x, 7, 1.0) }
    // the nose: a round peg of wood
    val tip = 13 + len
    b.off(mask { x, y -> y in 11..15 && x in 14..rnd(tip) + 1 })
    b.ink(Ink.AMBER) {
        for (x in 13..rnd(tip)) { b.set(x, 13, 1.0); b.set(x, 14, 0.75); if (x < 16) b.set(x, 12, 0.9) }
    }
    val leaf = up(t, 1080.0, 160.0)
    if (leaf > 0) b.ink(Ink.GREEN) { b.put(20, 12, leaf); if (leaf > 0.5) { b.put(21, 11, 1.0); b.put(20, 11, 1.0); b.put(21, 10, 0.8); b.put(22, 10, 1.0); b.put(22, 11, 0.6) } }
}

private val PIN_S = listOf("..##.....", ".####....", "#######..", ".ss.ss...", ".sssssnn.", ".ss..s...", "..sss....")

private fun pinocchioS(b: Buf, t: Double) { // the little liar under the word, his nose out and back
    val n = rnd(6 * ease(abs(((t / 700) % 2) - 1)))
    b.art(PIN_S, 5, 17, paint('#' to (Ink.YELLOW to 0.95), 's' to (Ink.SKIN to 0.5), 'n' to (Ink.AMBER to 1.0)))
    b.ink(Ink.AMBER) { for (x in 13..12 + n) b.put(x, 21, 1.0) }
}

// --- lie: a lie detector, its two pens go wild ---------------------------------------------------------------------------------------

private const val WILD = 620.0

private fun pen(at: Double, ch: Int): Double = if (at < WILD) 0.9 * sin(at / 75 + ch * 2) else {
    fun peak(k: Int) = (if (k % 2 == 0) -1 else 1) * (2.6 + 2.0 * hash(k + ch * 31))
    val u = (at - WILD) / 130
    val k = floor(u).toInt()
    peak(k) + (peak(k + 1) - peak(k)) * (u - k)
}

private fun detector(b: Buf, t: Double) {
    val run = tk(t, 60.0)
    val wild = t > WILD
    val shake = if (wild && tk(t, 60.0) % 2 == 0) 1 else 0
    // the paper runs out to the left, holes along its edges
    b.ink(Ink.CREAM) {
        for (x in 0..18) for (y in intArrayOf(2, 22)) b.put(x, y, if (Math.floorMod(x + run, 3) == 0) 0.0 else 0.5)
        for (x in 0..18) if (Math.floorMod(x + run, 6) == 0) for (y in 4..20) b.put(x, y, 0.16)
    }
    // the box the pens come out of
    b.ink(Ink.SILVER) { b.shade(Mask().rect(19, 3, 23, 21).cut(19, 12).cut(20, 12), 0.5) }
    for (ch in 0..1) {
        val y0 = if (ch == 0) 7.0 else 17.0
        val rgb = if (wild) Ink.RED else Ink.CYAN
        b.ink(rgb) {
            for (x in 0..13) {
                val p = y0 + pen(t - (13 - x) * 45.0, ch)
                val q = y0 + pen(t - (14 - x) * 45.0, ch)
                val lo = rnd(min(p, q))
                val hi = rnd(maxOf(p, q))
                for (y in lo..hi) b.put(x, y, 1.0)
            }
        }
        // the pen swings on its pivot
        val tip = y0 + pen(t, ch)
        b.ink(Ink.WHITE) {
            b.off(mask { x, y -> x in 14..18 && abs(y - (tip + (y0 - tip) * (x - 14) / 7.0)) < 2 })
            b.soft(14.0, tip, 21.0, y0, 1.0)
            for (dx in 0..1) for (dy in 0..1) b.set(21 + dx, y0.toInt() + dy, 1.0)
        }
    }
    // the alarm lamp
    b.ink(Ink.RED) { if (wild) b.disc(21.5 , 12.0, 1.6, if (shake == 1) 1.0 else 0.6) else b.disc(21.5, 12.0, 1.2, 0.15) }
}

private fun detectorS(b: Buf, t: Double) { // a pen draws under the word, now calm, now wild
    fun y(at: Double): Double { val w = (at % 1500 + 1500) % 1500 > 700; return 20 + (if (w) 2.8 else 0.7) * (4 * abs((((at % 360) + 360) % 360) / 360 - 0.5) - 1) }
    b.ink(Ink.RED) {
        for (x in 5..15) {
            val p = y(t - (15 - x) * 60.0)
            val q = y(t - (16 - x) * 60.0)
            for (yy in rnd(min(p, q))..rnd(maxOf(p, q))) b.put(x, yy, 0.8)
        }
    }
    b.ink(Ink.WHITE) { b.soft(16.0, y(t), 20.0, 19.0, 1.0); b.put(20, 19, 1.0); b.put(20, 18, 1.0); b.put(21, 18, 1.0); b.put(21, 19, 1.0) }
}

// --- lie: a hand behind a back, two fingers cross ------------------------------------------------------------------------------------

/** A finger in front: one even light, its upper left edge brighter, a dark line round it. */
private fun Buf.finger(m: Mask, v: Double, edge: Boolean = true) {
    if (edge) off(wide(m))
    ink(Ink.SKIN) { Grid.each { x, y -> if (m[x, y]) set(x, y, if (!m[x - 1, y] || !m[x, y - 1]) min(1.0, v * 1.25) else v) } }
}

private val FIST = listOf( // two folded fingers, the thumb across
    "..........xrrrx..",
    "..........xrrrxll",
    "..........xrrrxll",
    "fffffffffffrrrxll",
    "ffffffffffxrrrxll",
    "xxxxxxxxxxxxxxxxx",
    "tttttttttttxfffff",
    "tttttttttttxfffff",
    "xxxxxxxxxxxffffff",
    ".fffffffffffffff.",
    "..fffffffffffff..",
    "...jjjjjjjjjjj...",
)

private fun crossed(b: Buf, t: Double) {
    val q = ease(up(t, 420.0, 280.0))
    val pull = if (t in 700.0..800.0) 1.0 else 0.0 // they snap tight
    b.finger(Mask().seg(6.6, 13.5, 5.6 + 9.6 * q, 2.4 + pull, 4.0), 0.5, false) // the index finger goes behind
    b.finger(Mask().seg(11.6, 13.5, 14.6 - 9.4 * q, 2.2 + pull, 4.0), 0.95)
    b.art(FIST, 4, 12, paint('f' to (Ink.SKIN to 0.36), 'r' to (Ink.SKIN to 0.66), 'l' to (Ink.SKIN to 0.55), 't' to (Ink.SKIN to 0.85), 'j' to (Ink.BLUE to 0.8), 'x' to NIGHT))
}

private val FINGERS_S = listOf(
    listOf("##...##", ".#...#.", ".##.##.", "..#.#..", "..#.#..", ".#####o", ".#####o", "..###.."),
    listOf("..#.#..", "..#.#..", "...#...", "..#.#..", "..#.#..", ".#####o", ".#####o", "..###.."),
)

private fun crossedS(b: Buf, t: Double) { // two fingers over the word cross and part
    b.art(FINGERS_S[if (t % 900 < 320) 0 else 1], 9, if (t % 900 in 320.0..420.0) -1 else 0, paint('#' to (Ink.SKIN to 1.0), 'o' to (Ink.SKIN to 0.5)))
}

// --- lie: a wolf under a sheep's skin ---------------------------------------------------------------------------------------------------

private val WOLF = listOf(
    "w.................w",
    "ww...............ww",
    "wgw.............wgw",
    "wggwgggggggggggwggw",
    "wgggggggggggggggggw",
    ".ggggggggggggggggg.",
    "wggxxgggggggggxxggw",
    "wwgxeexgggggxeexgww",
    "wwwgxeegggggeexgwww",
    ".wwwgggwgggwgggwww.",
    "..wwwwwwwwwwwwwww..",
    "....xwwwwwwwwwx....",
    ".....wwxxxxxww.....",
    ".....wwwxxxwww.....",
    ".....wwwwxwwww.....",
    ".....wxTxxxTxw.....",
    "......wwwwwww......",
)
private val WOLF_PAINT = paint('g' to (Ink.SILVER to 0.42), 'w' to (Ink.WHITE to 0.9), 'e' to (Ink.YELLOW to 1.0), 'T' to (Ink.WHITE to 1.0), 'x' to NIGHT)

private fun wool(dy: Int) = mask { x, y ->
    val puffs = listOf(5.0 to 7.0, 8.5 to 3.5, 12.0 to 2.5, 15.5 to 3.5, 19.0 to 7.0, 12.0 to 5.5, 8.0 to 7.0, 16.0 to 7.0)
    puffs.any { (px, py) -> hypot(x - px, y - dy - py) <= 2.9 }
}

private fun wolfSheep(b: Buf, t: Double) {
    val lift = ease(up(t, 560.0, 300.0))
    val edge = rnd(24 - 16 * lift) // the skin is rolled up to here
    val grin = if (t > 900 && tk(t, 110.0) % 2 == 0) 1 else 0
    b.art(WOLF, 3, 6 + grin, WOLF_PAINT) { _, y -> y > edge + 1 }
    // the sheep's face, shut eyes
    if (edge > 9) {
        val face = mask { x, y -> y in 7..edge && ((x - 12) / 5.3).let { it * it } + ((y - 13.0) / 9.0).let { it * it } <= 1 }
        val holes = Mask().rect(8, 12, 9, 13).rect(15, 12, 16, 13).cells(11, 18, 13, 18, 10, 20, 11, 21, 12, 21, 13, 21, 14, 20)
        b.ink(Ink.SKIN) { b.shade(face, 0.6, holes, over = true) }
    }
    val back = if (t > 860) -1 else 0 // it slips off the wolf's ears
    b.front(wool(back), Ink.WHITE, 0.85)
    b.ink(Ink.WHITE) { for ((x, y) in listOf(8 to 5, 9 to 6, 12 to 4, 13 to 5, 16 to 5, 15 to 6, 5 to 8, 19 to 8, 11 to 7)) b.set(x, y + back, 0.4) }
    if (back < 0) { // the wolf's own ears stand up in front of it
        for (s in 0..1) b.off(wide(mask { x, y -> y in 5..9 && (WOLF.getOrNull(y - 6)?.getOrNull(x - 3) ?: '.') != '.' && (if (s == 0) x < 7 else x > 17) }).let { m -> mask { x, y -> m[x, y] && y < 10 } })
        b.art(WOLF, 3, 6 + grin, WOLF_PAINT) { x, y -> y < 11 && (x < 8 || x > 16) }
    } else for (s in intArrayOf(-1, 1)) b.front(Mask().seg(12 + s * 7.5, 10.0, 12 + s * 10.5, 12.5, 3.2), Ink.SKIN, 0.75)
}

private val SHEEP_S = listOf(".##.##.##.", "##########", ".########.", "oo.o..o.oo", "..oooooo..", "...o..o...", "....oo....")
private val WOLF_S = listOf("g........g", "gg......gg", "gggggggggg", "g..gggg..g", ".e.gggg.e.", "..ggggggg.", "..T.T.T...")

private fun wolfSheepS(b: Buf, t: Double) { // over the word a sheep turns into a wolf and back
    if (t % 1300 < 620) b.art(SHEEP_S, 7, 0, paint('#' to (Ink.WHITE to 1.0), 'o' to (Ink.SKIN to 0.5)))
    else b.art(WOLF_S, 7, if (tk(t, 120.0) % 2 == 0) 0 else 1, paint('g' to (Ink.SILVER to 0.55), 'e' to (Ink.YELLOW to 1.0), 'T' to (Ink.WHITE to 1.0)))
}

// --- lie: noodles hung on big ears (the Russian idiom) ------------------------------------------------------------------------------------

private fun noodleEars(b: Buf, t: Double) {
    val look = if (t < 500) -1 else if (t < 900) 1 else 0
    for (s in intArrayOf(-1, 1)) {
        val ear = Mask().ellipse(12 + s * 7.5, 9.0, 3.6, 4.6)
        b.ink(Ink.SKIN) { b.shade(ear, 0.5) }
    }
    val head = Mask().ellipse(12.0, 12.0, 4.9, 9.6)
    val holes = Mask().rect(8, 9, 10, 11).rect(14, 9, 16, 11)
    if (t < 1000) holes.cells(10, 17, 11, 18, 12, 18, 13, 18, 14, 17) else holes.rect(11, 16, 13, 18)
    b.front(head, Ink.SKIN, 0.5, holes)
    b.ink(Ink.WHITE) { for (cx in intArrayOf(9, 15)) for (y in 9..11) for (x in cx - 1..cx + 1) b.set(x, y, if (x == cx + look && y == 10) 0.0 else 1.0) }
    b.ink(Ink.SKIN) { b.set(12, 12, 0.9); b.set(12, 13, 1.0); b.set(11, 13, 0.7) }
    b.ink(Ink.BROWN) { for (x in 9..15) b.set(x, 3, 0.8); for (x in intArrayOf(9, 12, 15)) b.set(x, 2, 0.7) }
    for ((i, s) in intArrayOf(-1, 1).withIndex()) {
        val from = 120.0 + i * 420
        val drop = up(t, from, 200.0)
        if (drop <= 0) continue
        val land = t - from - 200
        val sway = if (land < 0) 0.0 else 1.4 * sin(land / 130) * Math.exp(-land / 1000)
        for (k in 0..2) { // three noodles over each ear, side by side
            val y0 = rnd(intArrayOf(6, 4, 6)[k] - 10 * (1 - drop * drop))
            val n = intArrayOf(13, 17, 11)[k]
            for (d in 0..n) {
                val px = 12 + s * (6 + k * 2) + (if (d > n / 2) rnd(sway) else 0) + (if (d == n) s else 0)
                for (dx in intArrayOf(-1, 1)) if (Grid.vis(px + dx, y0 + d) && b.a[(y0 + d) * Grid.N + px + dx] < 0.94f) b.set(px + dx, y0 + d, 0.0)
                b.ink(Ink.YELLOW) { b.set(px, y0 + d, 1.0) }
            }
            if (k < 2) b.ink(Ink.YELLOW) { b.set(12 + s * (7 + k * 2), y0 + (if (k == 0) -1 else 0), 1.0) }
        }
    }
}

private fun noodleEarsS(b: Buf, t: Double) { // noodles hang from both ends of the word
    b.ink(Ink.YELLOW) {
        for (s in intArrayOf(-1, 1)) for (k in 0..2) for (d in 0..intArrayOf(6, 5, 3)[k]) b.put(rnd(12 + s * (4 + k * 2) + 1.1 * sin(t / 260 + d * 0.55) * d / 5), 17 + d, if (k % 2 == 0) 1.0 else 0.65)
    }
}

// --- lie: the stone Mouth of Truth bites --------------------------------------------------------------------------------------------------------

private fun truthMouth(b: Buf, t: Double) {
    val bite = t > 900
    val shake = if (t in 900.0..1150.0) (if (tk(t, 50.0) % 2 == 0) 1 else -1) else 0
    val stone = Mask().circle(12.0 + shake, 12.0, 12.3)
    val holes = Mask()
    for (s in intArrayOf(-1, 1)) holes.ellipse(12.0 + shake + s * 5, 8.5, 2.4, 1.7)
    if (!bite) holes.ellipse(12.0 + shake, 17.0, 5.0, 2.9) else holes.rect(7 + shake, 17, 17 + shake, 17)
    b.ink(Ink.SILVER) {
        b.shade(stone, 0.42, holes)
        Grid.each { x, y -> // the rim of the disc, hair and beard cut as rays
            val r = hypot(x - 12.0 - shake, y - 12.0)
            val a = atan2(y - 12.0, x - 12.0 - shake)
            if (r in 8.9..10.8 && sin(a * 14) > 0.45) b.set(x, y, 0.08)
            if (r > 11.3) b.set(x, y, 0.8)
        }
        for (s in intArrayOf(-1, 1)) for (k in 0..4) b.set(12 + shake + s * (3 + k), 6 - (if (k in 1..3) 1 else 0), 0.95) // brows
        for (y in 7..13) b.set(12 + shake, y, 0.95)
        for (x in 10..14) b.set(x + shake, 13, 0.9)
        b.set(11 + shake, 14, 0.1); b.set(13 + shake, 14, 0.1)
        for (x in 6..18) if (!holes[x + shake, 14 + abs(x - 12) / 4 + (if (bite) 2 else 0)]) b.put(x + shake, 14 + abs(x - 12) / 4 + (if (bite) 2 else 0), 0.9)
    }
    // the arm
    val q = ease(up(t, 120.0, 560.0))
    val jerk = if (bite) shake else 0
    val hx = 24 - 11 * q + jerk
    val hy = 25 - 8 * q
    val arm = Mask().seg(hx, hy, hx + 12, hy + 8.5, 3.6)
    if (q > 0.0) {
        b.front(arm, Ink.SKIN, 0.95)
        b.ink(Ink.RED) { Grid.each { x, y -> if (arm[x, y] && (x - hx) * 0.82 + (y - hy) * 0.57 > 5.5) b.set(x, y, 0.6) } }
    }
    if (bite) { // the lips shut on it, eyes light up
        b.ink(Ink.SILVER) { for (x in 7..17) { b.set(x + shake, 16, 0.95); if (x < 12) b.set(x + shake, 18, 0.8) } }
        b.ink(Ink.RED) { for (s in intArrayOf(-1, 1)) for (x in -1..1) b.set(12 + shake + s * 5 + x, 8, 1.0) }
    }
}

private fun truthMouthS(b: Buf, t: Double) { // the word is in the stone face: eyes over it, a mouth under it bites
    val shut = t % 1000 > 700
    val eye = if (tk(t, 250.0) % 2 == 0) 0 else 1
    b.ink(Ink.SILVER) {
        for (s in intArrayOf(-1, 1)) { for (k in 0..4) b.put(12 + s * (3 + k), 3 - (if (k in 1..3) 1 else 0), 0.9); for (k in 1..3) b.put(12 + s * (3 + k), 5, if (shut) 1.0 else if (k == 1 + eye) 0.9 else 0.3) }
        val h = if (shut) 0 else 3
        for (x in 6..18) { val c = if (abs(x - 12) > 4) 1 else 0; b.put(x, 18 + (if (shut) 1 else c), 0.95); b.put(x, 20 + h - (if (shut) 0 else c), 0.7) }
        if (!shut) { b.put(6, 20, 0.8); b.put(18, 20, 0.8); b.put(6, 21, 0.8); b.put(18, 21, 0.8) }
    }
}

// --- crazy: spiral eyes turn, the tongue flaps ------------------------------------------------------------------------------------------------

/** A turning spiral in a round eye. */
private fun Buf.swirl(cx: Double, cy: Double, r: Double, turn: Double, pitch: Double) {
    Grid.each { x, y ->
        val d = hypot(x - cx, y - cy)
        if (d <= r) { val u = (atan2(y - cy, x - cx) - turn) / (2 * PI) + d / pitch; set(x, y, if (u - floor(u) < 0.5 || d < 0.6) 1.0 else 0.0) }
    }
}

private fun loony(b: Buf, t: Double) {
    val tilt = if (t < 700) 0 else if (tk(t, 130.0) % 2 == 0) 1 else -1
    b.ink(Ink.YELLOW) { b.shade(Mask().circle(12.0, 12.0, 12.2), 0.36) }
    for (s in intArrayOf(-1, 1)) {
        val cy = 9.0 + s * tilt
        val r = if (s < 0) 5.1 else 4.2
        b.off(Mask().circle(12 + s * 5.6, cy, r + 1.1))
        b.ink(Ink.WHITE) { b.swirl(12 + s * 5.6, cy, r, s * t / 150, 3.4) }
    }
    // a crooked open mouth, the tongue out of it
    val mouth = mask { x, y -> y in 16..20 && hypot((x - 12.0) / 6.4, (y - 15.6) / 4.6) <= 1 }
    b.off(mouth)
    b.ink(Ink.WHITE) { for (x in 8..16) if (x != 12) b.set(x, 16, 0.9) }
    val wag = rnd(2.0 * sin(t / 130))
    val tongue = Mask().seg(12.0, 18.5, 12.0 + wag * 0.6, 21.0, 4.4).seg(12.0 + wag * 0.6, 21.0, 12.0 + wag, 22.5, 3.4)
    b.front(tongue, Ink.RED, 0.9)
    for (y in 18..21) b.set(12 + wag * (y - 17) / 5, y, 0.35)
}

private fun loonyS(b: Buf, t: Double) { // the word gets two turning eyes and a tongue
    b.ink(Ink.YELLOW) { b.swirl(7.0, 4.0, 3.5, -t / 150, 3.2); b.swirl(17.0, 4.0, 3.5, t / 150, 3.2) }
    val wag = rnd(1.2 * sin(t / 130))
    b.ink(Ink.WHITE) { for (x in 7..17) b.put(x, 18, 0.9) }
    b.ink(Ink.RED) { for (y in 19..23) for (dx in -1..1) if (y < 23 || dx == 0) b.put(12 + dx + wag * (y - 18) / 4, y, if (dx == 0 && y < 22) 0.4 else 1.0) }
}

// --- crazy: the roof slides off a house (the Russian idiom) --------------------------------------------------------------------------------------

private fun roofGone(b: Buf, t: Double) {
    val go = ease(up(t, 560.0, 380.0))
    val shiver = if (t in 260.0..560.0 && tk(t, 60.0) % 2 == 0) 1 else 0
    val wobble = if (t > 940) 0.07 * sin((t - 940) / 80) * Math.exp(-(t - 940) / 500) else 0.0
    // the house is a face: two windows, a door
    val walls = Mask().rect(3, 12, 17, 23)
    val holes = Mask().rect(5, 14, 8, 17).rect(12, 14, 15, 17)
    if (go > 0.3) holes.rect(8, 20, 12, 22) else holes.rect(8, 20, 12, 20)
    b.ink(Ink.AMBER) { b.shade(walls, 0.45, holes) }
    b.ink(Ink.WHITE) {
        for (wx in intArrayOf(5, 12)) for (y in 14..17) for (x in wx..wx + 3) b.set(x, y, 1.0)
        val (px, py) = if (go > 0.4) 2 to 0 else if (t < 300) 1 to 2 else 1 to 0
        for (wx in intArrayOf(5, 12)) for (dy in 0..1) for (dx in 0..1) b.set(wx + px + dx, 14 + py + dy, 0.0)
    }
    // the roof with its chimney
    val a = 0.62 * go + wobble
    val cx = 10.0 + 5.2 * go + shiver
    val cy = 11.0 - 2.2 * sin(go * PI) - 1.2 * go
    val roof = turned(cx, cy, a) { u, v -> v <= 0.2 && v >= -8.2 && abs(u) <= 9.4 + (v - 0.2) * 1.12 }
    val stack = turned(cx, cy, a) { u, v -> u in -6.6..-3.8 && v in -8.6..-3.0 }
    b.front(Mask().add(stack), Ink.SILVER, 0.75)
    b.front(roof, Ink.RED, 0.8)
    b.ink(Ink.RED) { Grid.each { x, y -> // rows of tiles
        val v = -(x - cx) * sin(a) + (y - cy) * cos(a)
        if (roof[x, y] && (floor(v + 0.5).toInt() == -2 || floor(v + 0.5).toInt() == -5)) b.set(x, y, 0.3)
    } }
}

private fun roofGoneS(b: Buf, t: Double) { // a little house under the word, its roof slides off and back
    val go = ease(up(t % 1600, 300.0, 350.0)) * (1 - up(t % 1600, 1300.0, 200.0))
    b.ink(Ink.AMBER) { for (y in 20..23) for (x in 8..14) b.put(x, y, if ((x == 10 || x == 12) && y == 21) 0.0 else 0.6) }
    b.ink(Ink.RED) { val dx = rnd(5 * go); val dy = rnd(go); for (r in 0..2) for (x in -1 - r * 2 + 0..1 + r * 2) b.put(11 + x + dx, 17 + r + (if (go > 0.5) (x + 5) / 4 - 1 else 0) + dy, 1.0) }
}

// --- crazy: a toy monkey claps its cymbals -------------------------------------------------------------------------------------------------------------

private val MONKEY = listOf(
    ".....rrrrr.....",
    ".....rrrrr.....",
    ".....rrrrr.....",
    "...bbbbbbbbb...",
    "..bbbbbbbbbbb..",
    "sbbwwwbbbwwwbbs",
    "ssbwxwbbbwxwbss",
    "sbbwwwbbbwwwbbs",
    "..bbsssssssbb..",
    "..bssxsssxssb..",
    "..bsTTTTTTTsb..",
    "..bsTxTxTxTsb..",
    "...bsssssssb...",
    "....bbbbbbb....",
)
private val MONKEY_PAINT = paint('r' to (Ink.RED to 0.85), 'b' to (Ink.BROWN to 0.34), 's' to (Ink.SKIN to 0.6), 'w' to (Ink.WHITE to 1.0), 'T' to (Ink.WHITE to 1.0), 'x' to NIGHT)

private fun cymbals(b: Buf, t: Double) {
    val beat = (t + 60) % 360
    val apart = if (beat < 70) 0.0 else sin((beat - 70) / 290 * PI)
    val hit = beat < 90 && t > 100
    val dy = if (hit) 1 else 0
    b.art(MONKEY, 5, dy, MONKEY_PAINT)
    b.ink(Ink.RED) { b.shade(Mask().rect(8, 15, 16, 24), 0.35) }
    b.ink(Ink.YELLOW) { for (y in intArrayOf(17, 20, 23)) b.set(12, y, 0.9) }
    for (s in intArrayOf(-1, 1)) {
        val cx = 12 + s * (1.6 + 7.4 * apart)
        b.front(Mask().seg(12.0 + s * 5, 15.5, cx + s * 1.5, 19.0, 2.4), Ink.BROWN, 0.5)
        b.front(mask { x, y -> hypot((x - cx) / 1.5, (y - 19.0) / 5.3) <= 1 }, Ink.YELLOW, 1.0)
        b.ink(Ink.BROWN) { b.set(rnd(cx + s * 2), 19, 0.8) }
    }
    if (hit) b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) { b.line(12 + s * 6, 17, 12 + s * 9, 15, 0.95); b.line(12 + s * 6, 19, 12 + s * 10, 19, 0.95); b.line(12 + s * 6, 21, 12 + s * 9, 22, 0.95) } }
}

private fun cymbalsS(b: Buf, t: Double) { // two cymbals clap under the word
    val beat = t % 360
    val d = if (beat < 70) 1 else rnd(1 + 5 * sin((beat - 70) / 290 * PI))
    b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) for (y in 17..23) { b.put(12 + s * d, y, if (y in 18..22) 1.0 else 0.6); if (y in 19..21) b.put(12 + s * (d + 1), y, 0.7) } }
    b.ink(Ink.RED) { for (s in intArrayOf(-1, 1)) for (k in 2..3) b.put(12 + s * (d + k), 20, 0.8) }
    if (beat < 70) b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) { b.line(12 + s * 6, 18, 12 + s * 8, 17, 1.0); b.line(12 + s * 6, 22, 12 + s * 7, 22, 1.0) } }
}

// --- crazy: a mad scientist, his flask foams and goes bang ---------------------------------------------------------------------------------------------------

private val MAD = listOf(
    "......ww......",
    ".w....ww....w.",
    ".ww...ww...ww.",
    ".www.wwww.www.",
    "..wwwwwwwwww..",
    "w..ssssssss...",
    "ww.ggg.s.ggg..",
    ".w.xxx.s.xxx..",
    "..gxpxgggxpxg.",
    "w.gxxxgsgxxxg.",
    "ww.ggg.s.ggg..",
    ".w.ssssssss...",
    "...sxxxxxxs...",
    "...sTTTTTTs...",
    "....xxxxxx....",
    "....ssssss....",
    "..............",
    "..cccccccccc..",
    ".ccccccccccc..",
    "...ccccccccc..",
    "....cccccccc..",
)

private fun scientist(b: Buf, t: Double) {
    val bang = up(t, 780.0, 260.0)
    val y0 = if (t in 780.0..980.0) 0 else 1
    b.art(MAD, 0, y0, paint('w' to (Ink.WHITE to 0.95), 's' to (Ink.SKIN to 0.4), 'g' to (Ink.CYAN to 1.0), 'p' to (Ink.WHITE to 0.85), 'T' to (Ink.WHITE to 1.0), 'c' to (Ink.SILVER to 0.25), 'x' to NIGHT))
    b.ink(Ink.CYAN) { for (x in intArrayOf(2, 6, 8, 12)) b.set(x, y0 + 7, 1.0) }
    if (bang > 0) b.ink(Ink.WHITE) { b.set(6, y0 - 1, 0.95); b.set(7, y0 - 1, 0.95); b.set(2, y0 + 1, 0.95); b.set(11, y0 + 1, 0.95); b.set(0, y0 + 3, 0.95) }
    // the flask in front of him
    val glass = mask { x, y -> val d = abs(x - 17); y == 7 && d <= 3 || y in 8..11 && d <= 2 || y in 12..19 && d <= 2 + (y - 11) * 0.42 || y == 20 && d <= 4 }
    b.off(wide(glass))
    val brew = if (bang > 0) Ink.MAGENTA else Ink.LIME
    Grid.each { x, y ->
        if (!glass[x, y]) return@each
        val wall = y == 7 || y == 20 || !glass[x - 1, y] || !glass[x + 1, y]
        if (wall) b.ink(Ink.ICE) { b.set(x, y, 1.0) } else if (y >= 14 || bang > 0) b.ink(brew) { b.set(x, y, 0.4) }
    }
    b.ink(brew) {
        for (i in 0..2) { // bubbles in it
            val u = ((t + i * 190) % 570) / 570
            val x = intArrayOf(15, 18, 17)[i]
            val y = rnd(18 - 4 * u)
            b.set(x, y, 1.0); if (i < 2 && y > 14) b.set(x + 1, y, 0.8)
        }
        if (bang == 0.0) for (i in 0..1) { val u = ((t + i * 260) % 520) / 520; b.disc(17 + (i - 0.5) * 2.0, 5.5 - 4.0 * u, 0.7 + 0.5 * u, 0.95) }
        else { // it goes off: a puff over the neck, foam down the sides
            for ((i, c) in listOf(doubleArrayOf(14.6, 4.4, 2.1), doubleArrayOf(19.2, 4.6, 2.1), doubleArrayOf(17.0, 3.0, 2.9)).withIndex()) {
                val m = Mask().circle(17 + (c[0] - 17) * bang, 6.0 + (c[1] - 6.0) * bang, c[2] * (0.4 + 0.6 * bang))
                if (i == 2) b.off(wide(m))
                b.shade(m, if (i == 2) 0.85 else 0.5, over = true)
            }
            val run = rnd(6 * up(t, 900.0, 420.0))
            for (y in 8 until 8 + run) { b.set(14, y, 0.9); if (y < 8 + run - 2) b.set(20, y, 0.9) }
        }
    }
}

private fun scientistS(b: Buf, t: Double) { // a flask bubbles under the word
    b.ink(Ink.ICE) { for (y in 17..18) { b.put(10, y, 0.9); b.put(14, y, 0.9) }; for (k in 0..3) { b.put(9 - k, 19 + k, 0.9); b.put(15 + k, 19 + k, 0.9) }; for (x in 7..17) b.put(x, 23, 0.9) }
    b.ink(Ink.LIME) {
        for (y in 20..22) for (x in 10 - (y - 19)..14 + (y - 19)) b.put(x, y, if (hash(x * 3 + (y + tk(t, 120.0)) * 7) > 0.7) 1.0 else 0.4)
        for (i in 0..1) { val u = ((t + i * 350) % 700) / 700; b.dot(12 + sin(u * 6 + i * 2), 20 - 3 * u, 1.0) }
    }
}

// --- crazy: a goat screams -------------------------------------------------------------------------------------------------------------------------------------

private val GOAT = listOf(
    "....hh.........hh....",
    "...hh...........hh...",
    "...hhh.........hhh...",
    "....hhh.......hhh....",
    ".....hhh.fff.hhh.....",
    "......hhfffffhh......",
    "ooo...fffffffff...ooo",
    "oooo.fffffffffff.oooo",
    ".ooofeeefffffeeefooo.",
    "..oofxxxfffffxxxfoo..",
    "....feeefffffeeef....",
    ".....fffffffffff.....",
    ".....fffffffffff.....",
    ".....fffxfffxfff.....",
)
private val GOAT_SHUT = listOf(
    "......fffffffff......",
    "......fxxxxxxxf......",
    ".......fffffff.......",
    "........wwwww........",
    ".........www.........",
    "..........w..........",
)
private val GOAT_OPEN = listOf(
    "....ffxxxxxxxxxff....",
    "....ffxxxxxxxxxff....",
    "....ffxxxxxxxxxff....",
    "....ffxxrrrrrxxff....",
    "....ffxrrrrrrrxff....",
    "....ffxTxTxTxTxff....",
    "......fffffffff......",
    "........wwwww........",
    ".........www.........",
    "..........w..........",
)

private fun goat(b: Buf, t: Double) {
    val open = t > 430
    val shiver = if (t > 520 && tk(t, 60.0) % 2 == 0) 1 else 0
    val y0 = if (open) 0 else 3
    val x0 = 2 + shiver
    val low = if (open) GOAT_OPEN else GOAT_SHUT
    val ly = y0 + 14 + (if (!open && tk(t, 110.0) % 2 == 0) 1 else 0) // it chews
    b.ink(Ink.SILVER) {
        b.shade(part(GOAT, "o", x0, y0), 0.45)
        b.shade(part(GOAT, "fex", x0, y0).add(part(low, "fxrT", x0, ly)), 0.55)
    }
    val p = paint('h' to (Ink.AMBER to 1.0), 'e' to (Ink.YELLOW to 1.0), 'T' to (Ink.WHITE to 1.0), 'w' to (Ink.WHITE to 0.85), 'r' to (Ink.RED to 0.5), 'x' to NIGHT)
    b.art(GOAT, x0, y0, p)
    b.art(low, x0, ly, p)
    if (t > 560) { // the scream goes out to both sides
        val k = tk(t, 120.0) % 2
        b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { b.line(12 + s * (9 + k), 15, 12 + s * (10 + k), 14, 1.0); b.line(12 + s * (9 + k), 17, 12 + s * (10 + k), 17, 1.0) } }
    }
}

private val GOAT_S = listOf("hh.......hh", ".hh.fff.hh.", "ooofffffooo", "..fefffef..", "...fffff...", "...fxxxf...", "...fffff...", ".....w.....")

private fun goatS(b: Buf, t: Double) { // a goat's head over the word shouts
    val shout = t % 900 > 380
    b.art(GOAT_S, 7, 0, paint('h' to (Ink.AMBER to 1.0), 'o' to (Ink.SILVER to 0.45), 'f' to (Ink.SILVER to 0.75), 'e' to NIGHT, 'w' to (Ink.WHITE to 0.9), 'x' to if (shout) NIGHT else Ink.SILVER to 0.75))
    if (shout) { for (x in 11..13) b.set(x, 6, 0.0); b.ink(Ink.SILVER) { for (x in 11..13) b.put(x, 7, 0.75) } } else b.ink(Ink.SILVER) { for (x in 11..13) b.set(x, 6, 0.2) }
    if (shout) b.ink(Ink.YELLOW) { val k = tk(t, 110.0) % 2; for (s in intArrayOf(-1, 1)) { b.put(12 + s * (5 + k), 5, 1.0); b.put(12 + s * (6 + k), 5, 1.0) } }
}

// --- crazy: a bumped head, stars go round it ---------------------------------------------------------------------------------------------------------------------

private val BIG_STAR = listOf("..#..", ".###.", "#####", ".###.", ".#.#.")
private val FAR_STAR = listOf(".#.", "###", ".#.")

private fun dizzy(b: Buf, t: Double) {
    val sway = rnd(1.3 * sin(t / 230))
    fun star(i: Int, front: Boolean) {
        val a = t / 260 + i * PI / 2
        if ((sin(a) > 0) != front) return
        val x = rnd(12 + 9.6 * cos(a))
        val y = rnd(4.2 + 2.6 * sin(a))
        val s = if (front) BIG_STAR else FAR_STAR
        val h = s.size / 2
        if (front) b.off(wide(part(s, "#", x - h, y - h)))
        b.ink(Ink.YELLOW) { for (r in s.indices) for (k in s.indices) if (s[r][k] == '#') b.set(x - h + k, y - h + r, if (front) 1.0 else 0.5) }
    }
    for (i in 0..3) star(i, false)
    val cx = 12.0 + sway
    val head = Mask().ellipse(cx, 17.5, 8.8, 7.8)
    for (s in intArrayOf(-1, 1)) head.circle(cx + s * 9.2, 17.0, 1.7)
    val holes = Mask()
    for (s in intArrayOf(-1, 1)) holes.ellipse(cx + s * 4, 15.0, 2.9, 2.9)
    for (x in -3..3) { val y = 20 + (if (Math.floorMod(x + tk(t, 140.0), 4) < 2) 0 else 1); holes[12 + sway + x, y] = true }
    b.ink(Ink.SKIN) { b.shade(head, 0.45, holes, over = true) }
    b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) for (k in -2..2) { b.set(12 + sway + s * 4 + k, 15 + k, 1.0); b.set(12 + sway + s * 4 + k, 15 - k, 1.0) } }
    for (i in 0..3) star(i, true)
}

private fun dizzyS(b: Buf, t: Double) { // stars go round over the word
    b.ink(Ink.YELLOW) {
        for (i in 0..3) {
            val a = t / 260 + i * PI / 2
            val near = sin(a) > 0
            val x = rnd(12 + 8 * cos(a))
            val y = rnd(3.5 + 2.4 * sin(a))
            b.sprite(FAR_STAR, x - 1, y - 1, if (near) 1.0 else 0.4)
        }
    }
}

// --- fear: somebody lives under the bed ----------------------------------------------------------------------------------------------------------------------------

private val BED_EYE = listOf("##...", "####.", "##x##", ".###.")

private fun underBed(b: Buf, t: Double) {
    val woke = t > 1000
    val shiver = if (woke && tk(t, 60.0) % 2 == 0) 1 else 0
    // the bed: its two ends, the mattress, a blanket
    b.ink(Ink.BROWN) { b.shade(Mask().rect(2, 5, 3, 19).rect(21, 7, 22, 19), 0.6); for (x in 4..20) b.put(x, 13, 0.75) }
    b.ink(Ink.WHITE) { b.shade(Mask().rect(4, 9, 8, 11), 0.85) }
    val hill = mask { x, y -> x in 8..20 && y <= 12 && y >= (if (woke) 9 else 8) - rnd(1.2 * sin((x - 8) * PI / 12)) }
    b.front(hill, Ink.BLUE, 0.4)
    // the sleeper lies, then sits up with his hair on end
    if (!woke) {
        b.front(Mask().ellipse(6.5, 7.6 , 2.6, 1.9), Ink.SKIN, 0.75)
        b.set(6, 8, 0.1); b.set(7, 8, 0.1)
    } else {
        val x = 11 + shiver
        b.front(Mask().rect(x - 2, 8, x + 2, 10), Ink.SKY, 0.6)
        b.front(Mask().circle(x + 0.0, 5.0, 2.9), Ink.SKIN, 0.8, Mask().cells(x - 1, 4, x + 1, 4, x - 1, 5, x + 1, 5, x, 7))
        b.ink(Ink.BROWN) { for (k in -1..1) { b.set(x + k * 2, 1, 0.9); b.set(x + k * 2, 2, 0.7) } }
    }
    // the eyes open in the dark under it, the claws come out
    val lid = if (t < 260) 0 else if (t < 330) 1 else if (t in 760.0..840.0) 1 else 3
    val look = if (t < 560) -1 else if (t < 1000) 1 else 0
    if (lid == 1) b.ink(Ink.YELLOW) { for (x in -2..2) { b.set(7 + x, 17, 0.9); b.set(17 + x, 17, 0.9) } }
    if (lid == 3) {
        b.art(BED_EYE, 5 + look, 15, paint('#' to (Ink.YELLOW to 1.0), 'x' to NIGHT))
        b.art(BED_EYE, 15 + look, 15, paint('#' to (Ink.YELLOW to 1.0), 'x' to NIGHT), flip = true)
    }
    val out = rnd(4 * ease(up(t, 560.0, 220.0)))
    for (s in intArrayOf(-1, 1)) for (k in -1..1) for (d in 0 until out) b.ink(if (d < 1) Ink.VIOLET else Ink.WHITE) { b.set(12 + s * 5 + k * 2, 20 + d, if (d < 1) 0.5 else 1.0) }
}

private fun underBedS(b: Buf, t: Double) { // eyes blink under the word, claws scratch
    val shut = t % 1100 > 950
    b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) for (dy in 0..2) for (dx in -1..1) if (if (shut) dy == 1 else !(dy == 0 && dx * s < 0)) b.put(12 + s * 3 + dx, 17 + dy, 1.0) }
    val d = tk(t, 170.0) % 2
    b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) for (k in 0..2) for (y in 19..21) b.put(12 + s * (7 + k * 2) - s, y - (if (s > 0) d else 1 - d) , if (y == 21) 1.0 else 0.6) }
}

// --- fear: the Scream ------------------------------------------------------------------------------------------------------------------------------------------------------

private fun scream(b: Buf, t: Double) {
    val q = ease(up(t, 480.0, 260.0))
    val shiver = if (t > 740 && tk(t, 60.0) % 2 == 0) 1 else 0
    // the sky runs in waves
    b.ink(Ink.ORANGE) {
        Grid.each { x, y ->
            val w = y + (1.0 + 1.4 * q) * sin(x * 0.42 + t / 300 + y * 0.12)
            val k = floor(w / 4)
            if (w / 4 - k < 0.3 && abs(x - 12) > 6) b.put(x, y, 0.4)
        }
    }
    b.ink(Ink.INDIGO) { b.off(Mask().poly(4.0, 25.0, 8.5, 17.0, 15.5, 17.0, 20.0, 25.0)); b.shade(Mask().poly(4.0, 25.0, 8.5, 18.0, 15.5, 18.0, 20.0, 25.0), 0.3) }
    val cx = 12.0 + shiver
    val face = Mask().ellipse(cx, 7.8, 5.6, 7.2).ellipse(cx, 14.0, 4.6, 6.0 + q)
    val holes = Mask().ellipse(cx - 2.5, 7.5, 1.6, 2.1).ellipse(cx + 2.5, 7.5, 1.6, 2.1).ellipse(cx, 15.0, 1.2 + 0.9 * q, 0.6 + 2.6 * q)
    b.front(face, Ink.CREAM, 0.66, holes)
    // the hands on the cheeks
    for (s in intArrayOf(-1, 1)) {
        val hand = Mask().seg(cx + s * 8.6, 24.0, cx + s * 8.6, 16.0, 2.8).seg(cx + s * 8.6, 16.0, cx + s * 7.4, 10.0, 2.6)
        b.front(hand, Ink.SKIN, 0.92)
        for (y in intArrayOf(10, 12, 14)) b.set(rnd(cx) + s * (if (y > 13) 8 else 7), y, 0.25)
    }
}

private val SCREAM_S = listOf("..#####..", "h#######h", "h#x###x#h", "h#x###x#h", "hh#####hh", ".h##o##h.", ".hh#o#hh.", "..h#o#h..")

private fun screamS(b: Buf, t: Double) { // the face over the word, its mouth opens and shuts
    val open = t % 800 > 260
    b.art(SCREAM_S, 8 + (if (open && tk(t, 70.0) % 2 == 0) 1 else 0), 0, paint('#' to (Ink.CREAM to 0.55), 'h' to (Ink.SKIN to 1.0), 'o' to (Ink.CREAM to if (open) 0.0 else 0.55), 'x' to NIGHT))
    if (!open) b.set(12, 6, 0.0)
}

// --- fear: a cat arches its back, its fur on end -------------------------------------------------------------------------------------------------------------------------------

private val ARC = listOf(
    "..ff.....................",
    ".ffff.....f..f..f........",
    ".ffff..f..ff.ff.ff.f.....",
    ".fff...ffbbbbbbbbbff.....",
    ".fff..fbbbbbbbbbbbb......",
    "..fff.bbbbbbbbbbbbb......",
    "..fffbbbbbbbbbbbbbb......",
    "...fbbbbbbbbbbbbbbb......",
    "...bbbbbbbbbbbbbbbb......",
    "...bbbbbbbbbbbbbbb.......",
    "...bbbbbb...bbbbbb.......",
    "...bbbbb.....bbbbb.......",
    "...bbbb......bbbbb.......",
    "...bbbb.......bbbb.......",
    "...bbb........bbbb.......",
    "...bbb........bbb........",
    "...bbb........bbb........",
    "...bbb........bbb........",
    "...bbb........bbb........",
    "...bbbb.......bbbb.......",
)
private val HISS = listOf("h......h", "hh....hh", "hhhhhhhh", "hehhhheh", "heehheeh", "hhhhhhhh", "hhTxxThh", ".hxxxxh.", "..hhhh..")

private fun arcCat(b: Buf, t: Double) {
    if (t > 460) { // it jumps up stiff, every hair on end
        val shake = if (tk(t, 60.0) % 2 == 0) 1 else 0
        val y0 = if (t < 540) 1 else 3
        b.ink(Ink.INDIGO) { b.shade(part(ARC, "b", 0, y0), 0.42) }
        b.ink(Ink.WHITE) { for (y in ARC.indices) for (x in ARC[y].indices) if (ARC[y][x] == 'f') b.put(x + (if (y < 4) shake else 0), y + y0, if ((x + y) % 2 == 0) 1.0 else 0.7) }
        b.off(wide(part(HISS, "heTx", 16, y0 + 5)))
        b.ink(Ink.INDIGO) { b.shade(part(HISS, "h", 16, y0 + 5), 0.62, over = true) }
        b.art(HISS, 16, y0 + 5, paint('e' to (Ink.LIME to 1.0), 'T' to (Ink.WHITE to 1.0), 'x' to NIGHT))
        return
    }
    // it stands quietly, crouches
    val low = if (t > 380) 1.0 else 0.0
    val cx = 10.5
    val body = mask { x, y -> y <= 22 && hypot((x - cx) / 7.2, (y - 23.0) / (8.5 - low)) <= 1 && hypot((x - cx) / 3.4, (y - 23.0) / 4.0) > 1 }
    body.seg(4.0, 17.0 + low, 1.5, 12.0 + low, 2.0)
    b.ink(Ink.INDIGO) { b.shade(body, 0.45) }
    val hx = 18.5
    val hy = 14.0 + low
    b.front(Mask().circle(hx, hy, 3.9).poly(hx - 4.2, hy - 1.0, hx - 3.4, hy - 6.2, hx - 0.4, hy - 2.5).poly(hx + 0.6, hy - 2.5, hx + 3.6, hy - 6.2, hx + 4.2, hy - 1.0), Ink.INDIGO, 0.5)
    b.ink(Ink.LIME) { for (x in intArrayOf(16, 17, 20, 21)) b.set(x, rnd(hy) - 1, 1.0) }
}

private val ARC_S = listOf(
    listOf("#.............", "#.............", "#........#.#..", "#.######.###..", ".############.", ".#######.###..", ".#.#..#.#....."),
    listOf("#..#.#.#.#....", "##..####......", "#..######.#.#.", "##.###.###.###", ".####...#o#o#.", "..##....##.##.", "..##....##...."),
)

private fun arcCatS(b: Buf, t: Double) { // a cat under the word gets a fright
    val up = t % 1000 > 360
    b.art(ARC_S[if (up) 1 else 0], 5 + (if (up && tk(t, 60.0) % 2 == 0) 1 else 0), 17, paint('#' to (Ink.INDIGO to 0.8), 'o' to (Ink.LIME to 1.0)))
}

// --- fear: an ostrich puts its head in the sand --------------------------------------------------------------------------------------------------------------------------------------

private fun ostrich(b: Buf, t: Double) {
    val down = ease(up(t, 480.0, 230.0))
    val wag = if (t > 760) tk(t, 130.0) % 2 else 0
    val look = if (t < 260) 0 else 1
    b.ink(Ink.PINK) { // the legs, knees back
        b.shade(Mask().seg(8.0, 13.0, 6.6, 17.0, 1.7).seg(6.6, 17.0, 8.0, 21.0, 1.7).seg(11.0, 13.0, 10.6, 17.0, 1.7).seg(10.6, 17.0, 12.0, 21.0, 1.7), 0.75)
    }
    // the neck bends over in an arc
    val a = -1.15 + 2.55 * down
    val hx = 15.0 + 5.2 * cos(a) + 1.2 * down
    val hy = 10.0 + 8.6 * sin(a) + 2.2 * down
    val mx = 17.5 + 2.2 * down
    val my = 7.5 + 1.0 * down
    val neck = Mask()
    var px = 13.0
    var py = 9.0
    for (i in 1..8) { val u = i / 8.0; val x = (1 - u) * (1 - u) * 13 + 2 * u * (1 - u) * mx + u * u * hx; val y = (1 - u) * (1 - u) * 9 + 2 * u * (1 - u) * my + u * u * hy; neck.seg(px, py, x, y, 2.3); px = x; py = y }
    // a ball of feathers, its tail up
    val body = Mask().ellipse(8.6, 9.0, 6.0, 4.8).circle(3.4, 6.2 - wag, 2.5).circle(2.8, 9.4 - wag, 2.2)
    b.front(body, Ink.SILVER, 0.62)
    b.ink(Ink.WHITE) { for ((x, y) in listOf(2 to 5, 3 to 4, 1 to 9, 2 to 8)) b.set(x, y - wag, 1.0) }
    for ((x, y) in listOf(6 to 9, 7 to 10, 8 to 10, 9 to 9, 10 to 11, 11 to 10, 8 to 7, 9 to 7)) b.set(x, y, 0.22)
    b.ink(Ink.PINK) { b.shade(neck, 0.95, over = true) }
    if (down < 0.9) {
        b.front(Mask().ellipse(hx + 0.6, hy, 2.6, 1.9), Ink.PINK, 0.9)
        b.ink(Ink.AMBER) { b.set(rnd(hx) + 3, rnd(hy), 1.0); b.set(rnd(hx) + 4, rnd(hy) + 1, 0.8); b.set(rnd(hx) + 3, rnd(hy) + 1, 0.9) }
        b.set(rnd(hx) + look, rnd(hy) - 1, 0.0)
    }
    // the sand, a heap where the head is
    b.ink(Ink.AMBER) { Grid.each { x, y -> val top = if (down > 0.85 && abs(x - 18) <= 3) 20 + abs(x - 18) / 2 else 22; if (y >= top) b.set(x, y, if (y == top) 0.8 else 0.35) } }
    val u = up(t, 680.0, 260.0)
    if (u > 0 && u < 1) b.ink(Ink.AMBER) { for (s in intArrayOf(-1, 1)) for (k in 1..2) b.dot(18 + s * (2 + k * 2.2 * u), 19 - 5.5 * k * u * (1 - u) * 2, 0.9) }
}

private fun ostrichS(b: Buf, t: Double) { // a little ostrich under the word ducks
    val down = t % 1100 > 450
    val wag = tk(t, 150.0) % 2
    b.ink(Ink.SILVER) { b.sprite(listOf("..###..", ".#####.", ".#####.", ".####.."), 6, 17, 0.8); b.put(6, 17 + wag, 1.0); b.put(5, 17 + wag, 0.8) }
    b.ink(Ink.PINK) {
        for (y in 21..22) { b.put(8, y, 0.8); b.put(10, y, 0.8) }
        if (down) { b.line(12, 18, 15, 18, 1.0); b.line(15, 19, 15, 22, 1.0) } else { b.line(12, 19, 14, 18, 1.0); b.put(14, 17, 1.0); b.put(15, 17, 1.0); b.put(16, 17, 1.0) }
    }
    b.ink(Ink.AMBER) { for (x in 7..17) b.put(x, 23, 0.6); if (down) { b.put(14, 22, 0.8); b.put(16, 22, 0.8) } }
}

// --- fear: a tortoise snaps into its shell, its eyes look out -----------------------------------------------------------------------------------------------------------------------------

private fun tortoise(b: Buf, t: Double) {
    val q = ease(up(t, 520.0, 110.0))
    val hit = t in 640.0..720.0
    val dy = rnd(4 * q) + (if (hit) 1 else 0) - (if (t in 720.0..800.0) 1 else 0)
    val walk = if (t < 400) tk(t, 130.0) % 2 else 0
    if (q < 1) b.ink(Ink.LIME) { b.shade(Mask().rect(4 + walk, 17, 7 + walk, 21 - rnd(3 * q)).rect(13 - walk, 17, 16 - walk, 21 - rnd(3 * q)).seg(2.0, 17.5, 0.5, 18.5, 1.4), 0.6) }
    val shell = mask { x, y -> y <= 15 + dy && hypot((x - 10.5) / 9.6, (y - 15.5 - dy) / 11.0) <= 1 }
    b.off(wide(shell))
    b.ink(Ink.GREEN) {
        b.shade(shell, 0.55, over = true)
        Grid.each { x, y -> // the plates
            if (!shell[x, y]) return@each
            val u = x - 10.5
            val v = y - dy - 15.5
            val seam = v > -5.5 && (abs(abs(u) - 3.5) < 0.6 || abs(abs(u) - 7.6) < 0.5 && v > -3) || abs(v + 5.5) < 0.6 && abs(u) <= 7 || v < -5.5 && abs(abs(u) - 3.5 - (v + 5.5) * 0.45) < 0.6 && v > -10
            if (seam) b.set(x, y, 0.14)
        }
    }
    b.ink(Ink.YELLOW) { for (x in 1..20) { b.set(x, 16 + dy, 0.95); if (x in 2..19) b.set(x, 17 + dy, 0.5) } }
    if (q < 1) { // the head on its neck
        val x = 21.0 - 6 * q
        val y = 10.5 + 3 * q
        b.front(Mask().seg(17.0, 15.0, x, y + 1, 2.8).circle(x, y, 2.9), Ink.LIME, 0.85)
        if (q < 0.5) { b.set(21, 10, 0.0); b.set(22, 10, 0.0); b.set(22, 12, 0.1); b.set(23, 12, 0.1) }
    } else { // two eyes in the dark of it
        b.off(Mask().ellipse(14.0, 13.6 + dy, 4.7, 3.0))
        val blink = t in 1150.0..1230.0 || t < 860
        val look = if (t < 1000) 1 else if (t < 1300) -1 else 1
        b.ink(Ink.WHITE) { for (ex in intArrayOf(12, 16)) for (yy in -1..1) for (xx in -1..1) if (!blink || yy == 1) b.set(ex + xx, 14 + dy + yy, if (!blink && xx == look && yy == 0) 0.0 else 1.0) }
    }
}

private fun tortoiseS(b: Buf, t: Double) { // a small one under the word: out it walks, in it goes
    val hid = t % 1200 > 600
    val y0 = if (hid) 1 else 0
    b.ink(Ink.GREEN) { for ((r, w) in intArrayOf(2, 4, 5, 6).withIndex()) for (x in -w..w) b.put(11 + x, 17 + r + y0, if (r > 0 && Math.floorMod(x + r, 4) == 0) 0.2 else 0.75) }
    if (!hid) b.ink(Ink.LIME) { val w = tk(t, 140.0) % 2; b.put(7 + w, 21, 1.0); b.put(8 + w, 21, 1.0); b.put(14 - w, 21, 1.0); b.put(15 - w, 21, 1.0); for (x in 18..20) for (y in 18..19) b.put(x, y, 1.0); b.put(18, 20, 0.8) }
    else b.ink(Ink.WHITE) { for (x in 12..16) for (y in 19..21) b.set(x, y, 0.0); val v = if (t % 1200 in 900.0..980.0) 0.2 else 1.0; b.set(13, 20, v); b.set(15, 20, v) }
}

// --- fear: huge jaws come up at a little swimmer ---------------------------------------------------------------------------------------------------------------------------------------------------

private val JAWS = listOf(
    "..........g..........",
    "........ggggg........",
    ".......ggggggg.......",
    "......ggggggggg......",
    ".....ggggggggggg.....",
    "....ggxgggggggxgg....",
    "....gxxgggggggxxg....",
    "...ggggwwwwwwwgggg...",
    "...ggwwTwTwTwTwwgg...",
    "..ggwTxTxTxTxTxTwgg..",
    "..gwTTxxxxxxxxxTTwg..",
    ".ggwTxxxxxxxxxxxTwgg.",
    ".ggwTxxxxxxxxxxxTwgg.",
    ".ggwTTxxxxxxxxxTTwgg.",
    ".gggwTxTxTxTxTxTwggg.",
    "gggggwwTwTwTwTwwggggg",
    "gggggggwwwwwwwggggggg",
    "ggggggggggggggggggggg",
)

private fun jaws(b: Buf, t: Double) {
    val lunge = ease(up(t, 900.0, 160.0))
    val y0 = rnd(25 - 17 * ease(up(t, -60.0, 420.0)) - 1.6 * lunge + (if (t in 420.0..900.0) 0.7 * sin(t / 90) else 0.0))
    // the sea above, a swimmer on it
    b.ink(Ink.CYAN) { for (x in 2..22) b.put(x, 5 + rnd(0.6 * sin(x * 0.8 + t / 130)), 0.5) }
    val fast = if (t > 620) 60.0 else 120.0
    val sx = 12 + (if (t > 620) rnd(0.7 * sin(t / 70)) else 0)
    val sy = if (t > 900) 2 else 3
    b.ink(Ink.SKIN) {
        for (dy in 0..1) for (dx in 0..1) b.set(sx + dx, sy + dy, 1.0)
        b.line(sx - 4, sy + 2, sx - 1, sy + 2, 0.9)
        if (tk(t, fast) % 2 == 0) { b.line(sx + 2, sy + 1, sx + 4, sy - 1, 1.0); b.put(sx - 5, sy + 1, 0.9) } else { b.line(sx + 2, sy + 2, sx + 5, sy + 2, 1.0); b.put(sx - 5, sy + 2, 0.9) }
    }
    val jaw = part(JAWS, "gwTx", 2, y0)
    val wj = wide(jaw); b.off(mask { x, y -> y > sy + 2 && wj[x, y] })
    b.art(JAWS, 2, y0, paint('g' to (Ink.SKY to 0.4), 'w' to (Ink.ROSE to 0.22), 'T' to (Ink.WHITE to 1.0), 'x' to NIGHT))
    b.ink(Ink.SKY) { for (r in 0..6) { val w = JAWS[r].indexOf('g'); b.set(2 + w, y0 + r, 0.75) } }
}

private fun jawsS(b: Buf, t: Double) { // the word is between the teeth
    val bite = rnd(0.5 + 1.5 * cos(t / 900 * 2 * PI))
    b.ink(Ink.WHITE) {
        for (k in -2..2) for ((r, w) in intArrayOf(1, 1, 0).withIndex()) for (dx in -w..w) { b.put(12 + k * 4 + dx, 4 + r - bite, if (dx == 0) 1.0 else 0.6); b.put(12 + k * 4 + dx, 20 - r + bite, if (dx == 0) 1.0 else 0.6) }
    }
    b.ink(Ink.SKY) { for (x in 3..21) { b.put(x, 3 - bite, 0.45); b.put(x, 21 + bite, 0.45) } }
}

// --- devil: an apple, a snake winds round it ------------------------------------------------------------------------------------

/** The snake's body from its tail to its neck: where it is and whether it goes behind the apple there. */
private val COILS: List<Triple<Double, Double, Boolean>> = buildList {
    for (i in 0..60) { val u = i / 60.0; val a = u * 2.6 * PI + PI * 0.9; add(Triple(12 + 10.2 * cos(a), 20.5 - 12 * u + 2.8 * sin(a), sin(a) < -0.1)) }
    val (x, y) = last().let { it.first to it.second }
    for (i in 1..12) { val u = i / 12.0; add(Triple(x + (13.5 - x) * u, y + (4.4 - y) * u - 1.5 * sin(u * PI), false)) }
}

private fun appleSnake(b: Buf, t: Double) {
    val apple = Mask().ellipse(8.8, 13.5, 5.6, 6.6).ellipse(15.2, 13.5, 5.6, 6.6).ellipse(12.0, 15.0, 6.6, 6.2)
    b.ink(Ink.RED) { b.shade(apple, 0.45) }
    b.ink(Ink.BROWN) { b.line(12, 8, 11, 3, 0.8) }
    b.ink(Ink.WHITE) { b.set(6, 10, 1.0); b.set(7, 9, 1.0); b.set(6, 11, 0.8) }
    val n = rnd((COILS.size - 1) * ease(up(t, 60.0, 800.0)))
    fun on(i: Int, cx: Int, cy: Int, more: Double) = COILS[i].let { (x, y, behind) -> !(behind && apple[cx, cy]) && hypot(cx - x, cy - y) <= 0.8 + 0.9 * min(1.0, i / 12.0) + more }
    b.off(mask { cx, cy -> (0..n).any { on(it, cx, cy, 1.0) } })
    b.ink(Ink.LIME) { Grid.each { cx, cy -> val i = (n downTo 0).firstOrNull { on(it, cx, cy, 0.0) }; if (i != null) b.set(cx, cy, if (i % 8 < 2) 0.55 else 1.0) } }
    if (n == COILS.size - 1) { // the head, its eye and tongue
        val snout = part(listOf(".#####..", "#######.", "########", "########", ".######."), "#", 12, 2)
        b.off(wide(snout))
        b.ink(Ink.LIME) { Grid.each { x, y -> if (snout[x, y]) b.set(x, y, if (y == 6) 0.6 else 1.0) } }
        b.set(17, 3, 0.0)
        for (x in 16..18) b.set(x, 5, 0.0)
        if (tk(t, 130.0) % 3 != 0) b.ink(Ink.RED) { b.set(20, 5, 1.0); b.set(21, 5, 1.0); b.set(22, 6, 1.0); b.set(22, 5, 0.0); b.set(21, 4, 1.0) }
    }
}

private fun appleSnakeS(b: Buf, t: Double) { // a snake crawls under the word after an apple
    b.ink(Ink.LIME) { for (x in 3..15) { val y = 20 + rnd(1.3 * sin(x * 0.8 - t / 130)); b.put(x, y, if ((x + tk(t, 100.0)) % 4 == 0) 0.45 else 1.0); if (x > 13) b.put(x, y - 1, 1.0) } }
    if (tk(t, 150.0) % 3 == 0) b.ink(Ink.RED) { b.put(16, 20 + rnd(1.3 * sin(12.0 - t / 130)), 1.0) }
    b.ink(Ink.RED) { for (y in 19..21) for (x in 18..20) b.put(x, y, if (x == 18 && y == 19) 1.0 else 0.7) }
    b.ink(Ink.GREEN) { b.put(19, 18, 1.0); b.put(20, 17, 1.0) }
}

// --- devil: a cauldron boils over a fire -------------------------------------------------------------------------------------------

private fun cauldron(b: Buf, t: Double) {
    val pot = mask { x, y -> y in 10..19 && hypot((x - 12.0) / 8.8, (y - 12.5) / 7.0) <= 1 }
    b.front(pot, Ink.SILVER, 0.36)
    b.ink(Ink.SILVER) {
        for (s in intArrayOf(-1, 1)) { for (y in 11..14) b.set(12 + s * 11, y, 0.85); b.set(12 + s * 10, 14, 0.85); b.set(12 + s * 10, 11, 0.85); b.set(12 + s * 10, 12, 0.0); b.set(12 + s * 10, 13, 0.0) }
        for (y in 12..16) b.set(6 + (y - 12) / 3, y, 0.85) // the shine on its side
    }
    val fire = mask { x, y -> val k = abs(Math.floorMod(x - 12 + 2, 4) - 2); y >= 23.5 - (5.2 + 1.3 * sin(t / 90 + (x + 2) / 4 * 2.3)) * (1 - k * 0.34) }
    b.off(wide(fire))
    Grid.each { x, y -> if (fire[x, y]) b.ink(if (y > 21) Ink.YELLOW else Ink.ORANGE) { b.set(x, y, if (y > 21) 1.0 else 0.85) } }
    val burst = up(t, 880.0, 330.0)
    b.ink(Ink.LIME) { // the brew: one bubble swells and bursts
        for (x in 5..19) b.put(x, 7, 0.55)
        for (i in 0..3) { val u = ((t + i * 170) % 560) / 560; b.disc(doubleArrayOf(6.0, 18.0, 15.0, 9.0)[i], 6.8 - 2.2 * u, 0.6 + 0.8 * u, 0.9) }
        if (t < 880) {
            val r = 1.0 + 2.9 * ease(up(t, 300.0, 560.0))
            val ball = Mask().circle(12.0, 6.8 - r * 0.75, r)
            b.off(wide(ball)); b.shade(ball, 0.6, over = true)
            if (r > 2) b.ink(Ink.WHITE) { val x = rnd(12 - r * 0.45); val y = rnd(6.8 - r * 1.2); b.set(x, y, 1.0); b.set(x + 1, y - 1, 1.0) }
        } else if (burst < 1) for (i in -2..2) b.disc(12 + i * 4.2 * burst, 4 - 9 * burst * (1 - burst) + 1.5 * burst * abs(i), 1.1 - 0.4 * burst, 1.0)
        else { val u = ((t - 1210) % 480) / 480; b.disc(12.0, 6.0 - 2.6 * u, 0.8 + 1.4 * u, 0.95) }
    }
    b.ink(Ink.SILVER) { for (x in 2..22) { b.set(x, 8, 0.95); if (x in 3..21) b.set(x, 9, 0.5) } }
    if (t > 880) b.ink(Ink.LIME) { for ((i, x) in intArrayOf(8, 9, 16).withIndex()) for (y in 8..8 + rnd(intArrayOf(5, 8, 4)[i] * up(t, 880.0, 420.0))) b.set(x, y, 1.0) } // it runs over
}

private fun cauldronS(b: Buf, t: Double) { // a little pot bubbles under the word
    b.ink(Ink.SILVER) { for (x in 6..18) b.put(x, 19, 1.0); for ((r, w) in intArrayOf(5, 5, 4).withIndex()) for (x in -w..w) b.put(12 + x, 20 + r, if (x == -w + 1) 0.9 else 0.4) }
    b.ink(Ink.LIME) { for (i in 0..3) { val u = ((t + i * 150) % 600) / 600; b.dot(8.0 + i * 2.7, 18.3 - 1.3 * u, 1.0 - 0.3 * u) } }
    b.ink(Ink.ORANGE) { for (x in 8..16) if ((x + tk(t, 110.0)) % 2 == 0) b.put(x, 23, 1.0) }
}

// --- devil: a little imp flaps its wings and pokes ---------------------------------------------------------------------------------

private val IMP = listOf(
    ".r.........r.",
    ".rr.......rr.",
    ".rrr.rrr.rrr.",
    "..rrrrrrrrr..",
    ".rrrrrrrrrrr.",
    ".rexxrrrxxer.",
    ".reexrrrxeer.",
    ".rrrrrrrrrrr.",
    ".rTxTxTxTxTr.",
    "..rxxxxxxxr..",
    "...rrrrrrr...",
    "....rrrrr....",
    "..rrrrrrrrr..",
    ".rr.rrrrr.rr.",
    ".r..rrrrr..r.",
    "....rr.rr....",
    "....r...r....",
)
private val FORK = listOf("y..y...", ".y..y..", "..yyy..", "y..yy..", ".yyyyy.", "....yyy", ".....yy")

private fun imp(b: Buf, t: Double) {
    val poke = if (t in 760.0..1100.0) sin((t - 760) / 340 * PI) else if (t in 1200.0..1450.0) sin((t - 1200) / 250 * PI) else 0.0
    val x0 = 8 - rnd(2 * poke)
    val y0 = 1 + rnd(1.0 * sin(t / 170)) + rnd(poke)
    val mid = x0 + 6.0
    val tipY = y0 + 7.0 - 4.5 * sin(t / 60)
    for (s in intArrayOf(-1, 1)) { // bat wings
        val ay = y0 + 12.0
        val wing = Mask().poly(mid + s * 4, ay - 2, mid + s * 7.5, tipY - 0.5, mid + s * 11, tipY, mid + s * 10.5, tipY + 6, mid + s * 8.5, tipY + 4.5, mid + s * 7, ay + 2.5, mid + s * 4, ay + 1)
        b.ink(Ink.VIOLET) { b.shade(wing, 0.42); b.soft(mid + s * 4, ay - 2, mid + s * 7.5, tipY, 0.9); b.soft(mid + s * 7.5, tipY, mid + s * 11, tipY, 0.9) }
    }
    // the tail with its arrow
    b.ink(Ink.RED) { val q = rnd(0.8 * sin(t / 140)); b.line(x0 + 8, y0 + 16, x0 + 11, y0 + 18 + q, 0.8); b.line(x0 + 11, y0 + 18 + q, x0 + 13, y0 + 16 + q, 0.8); b.sprite(listOf("###", ".##", "..#"), x0 + 11, y0 + 14 + q, 0.95) }
    b.off(wide(part(IMP, "reTx", x0, y0)))
    b.ink(Ink.RED) { b.shade(part(IMP, "r", x0, y0), 0.55, over = true) }
    b.art(IMP, x0, y0, paint('e' to (Ink.YELLOW to 1.0), 'T' to (Ink.WHITE to 1.0), 'x' to NIGHT))
    // the fork points down to the left
    val fx = x0 - 5 - rnd(2 * poke)
    val fy = y0 + 14 + rnd(2 * poke)
    val fork = Mask().add(part(FORK.reversed(), "y", fx, fy)).seg(fx + 5.0, fy + 1.0, x0 + 3.0, fy - 1.5, 1.5)
    b.off(wide(fork))
    b.ink(Ink.YELLOW) { Grid.each { x, y -> if (fork[x, y]) b.set(x, y, 1.0) } }
}

private val IMP_S = listOf(
    listOf("ww..r...r..ww", "www.rrrrr.www", ".wwwreRerwww.", "..wwrrrrrww..", "....rTTTr....", ".....rrr.....", "....r...r...."),
    listOf("....r...r....", "....rrrrr....", "..wwreRerww..", ".wwwrrrrrwww.", "ww.wrTTTrw.ww", "w....rrr....w", "....r...r...."),
)

private fun impS(b: Buf, t: Double) { // a little imp flies over the word
    val k = tk(t, 130.0) % 2
    b.art(IMP_S[k], 6 + rnd(1.2 * sin(t / 300)), k, paint('r' to (Ink.RED to 0.7), 'R' to (Ink.RED to 0.5), 'w' to (Ink.VIOLET to 0.5), 'e' to (Ink.YELLOW to 1.0), 'T' to (Ink.WHITE to 1.0)))
}

// --- devil: a contract is signed and burns -------------------------------------------------------------------------------------------

private val SIGN = listOf(6 to 18, 7 to 17, 7 to 16, 8 to 15, 8 to 16, 8 to 17, 9 to 18, 10 to 17, 10 to 16, 11 to 17, 11 to 18, 12 to 17, 13 to 16, 13 to 17, 14 to 18, 15 to 17, 16 to 17, 17 to 16)

private fun contract(b: Buf, t: Double) {
    val burn = 15.0 * ease(up(t, 760.0, 1000.0))
    val n = rnd(SIGN.size * up(t, 160.0, 440.0))
    Grid.each { x, y ->
        if (x !in 4..20 || y !in 1..23) return@each
        val text = y in intArrayOf(5, 7, 9, 11) && x in 7..(if (y == 11) 13 else if (y == 7) 16 else 17) && (x * 7 + y * 3) % 5 != 0
        val d = hypot(x - 21.0, y * 0.9) + 2.2 * (noise(x * 0.5, y * 0.5 + t / 400) - 0.5)
        if (burn > 0 && d < burn) return@each
        if (burn > 0 && d < burn + 1.1) b.ink(Ink.YELLOW) { b.set(x, y, 1.0) }
        else if (burn > 0 && d < burn + 2.3) b.ink(Ink.ORANGE) { b.set(x, y, 0.2) }
        else b.ink(Ink.CREAM) { b.set(x, y, if (text) 0.05 else if (x == 4 || y == 1) 0.8 else if (x == 20 || y == 23) 0.35 else 0.5) }
    }
    if (burn > 1) for (x in 5..20) { // tongues of fire on the burning edge
        val top = (1..23).firstOrNull { y -> Grid.vis(x, y) && hypot(x - 21.0, y * 0.9) >= burn } ?: continue
        if (top < 3) continue
        for (g in 1..1 + rnd(3.2 * hash(x * 5 + tk(t, 90.0) * 13))) b.ink(if (g < 2) Ink.YELLOW else Ink.ORANGE) { b.put(x, top - g, 1.0 - 0.2 * g) }
    }
    // the name in red, the quill that writes it
    for (i in 0 until n) { val (x, y) = SIGN[i]; for (dx in -1..1) if (b.a[y * Grid.N + x + dx] < 0.95f) b.set(x + dx, y, 0.1) }
    b.ink(Ink.RED) { for (i in 0 until n) { val (x, y) = SIGN[i]; b.set(x, y, 1.0) } }
    if (t < 800) {
        val away = 16 * ease(up(t, 620.0, 180.0))
        val (px, py) = SIGN[clamp(n - 1.0, 0.0, SIGN.size - 1.0).toInt()]
        val qx = px + away
        val qy = py - away
        val feather = Mask().poly(qx + 2, qy - 3, qx + 4, qy - 9, qx + 9, qy - 13, qx + 8, qy - 7, qx + 4, qy - 2.5)
        b.off(wide(feather))
        b.ink(Ink.WHITE) { b.shade(feather, 0.85, over = true); b.soft(qx, qy, qx + 3, qy - 4, 1.0) }
    }
}

private fun contractS(b: Buf, t: Double) { // a paper under the word smoulders from its edge
    val edge = 18 - 10 * clamp((t % 1500) / 1500 * 1.3 - 0.2, 0.0, 1.0)
    for (y in 17..23) for (x in 6..18) {
        val e = edge + 1.2 * sin(y * 2.0 + t / 120)
        if (x > e) continue
        if (x > e - 1) b.ink(Ink.ORANGE) { b.put(x, y, 1.0) }
        else b.ink(Ink.CREAM) { b.put(x, y, if ((y == 19 || y == 21) && x in 8..16) 0.0 else 0.6) }
    }
}

// --- sad: a flower in a pot droops ------------------------------------------------------------------------------------------------------

private fun droop(b: Buf, t: Double) {
    val q = ease(up(t, 240.0, 620.0))
    val sigh = if (t > 900) 0.5 * sin((t - 900) / 190) else 0.0
    b.ink(Ink.ORANGE) { b.shade(mask { x, y -> y in 18..23 && abs(x - 9) <= 5 - (y - 18) / 3 }, 0.55) }
    b.front(Mask().rect(3, 15, 15, 17), Ink.ORANGE, 0.8)
    // the stem bends over, its leaves hang
    val hx = 9.5 + 9.0 * q
    val hy = 6.0 + 4.5 * q * q + sigh
    val cx = 9.0 + 2.5 * q
    val cy = 8.0 - 8.5 * q
    b.ink(Ink.GREEN) {
        var px = 9.0
        var py = 14.0
        for (i in 1..12) {
            val u = i / 12.0
            val x = (1 - u) * (1 - u) * 9 + 2 * u * (1 - u) * cx + u * u * hx
            val y = (1 - u) * (1 - u) * 14 + 2 * u * (1 - u) * cy + u * u * hy
            b.soft(px, py, x, y, 0.9); b.soft(px + 0.7, py, x + 0.7, y, 0.5)
            px = x; py = y
        }
        val l = 10.0 + 3.0 * q
        b.shade(Mask().poly(9.0, 12.5, 5.0, l - 1.5, 2.5, l + 0.5, 5.5, l + 1.5), 0.6)
    }
    // the flower turns its face down
    val a = 0.2 + 1.25 * q
    val gone = t > 940
    val petals = List(7) { i -> Mask().ellipse(hx + 3.5 * cos(a + i * 2 * PI / 7), hy + 3.5 * sin(a + i * 2 * PI / 7), 1.75, 1.75) }
    b.off(wide(Mask().circle(hx, hy, 4.2)))
    b.ink(Ink.PINK) { for ((i, m) in petals.withIndex()) if (i != 3 || !gone) Grid.each { x, y -> if (m[x, y]) b.set(x, y, if (i % 2 == 0) 1.0 else 0.6) } }
    b.off(Mask().circle(hx, hy, 2.3))
    b.ink(Ink.YELLOW) { b.shade(Mask().circle(hx, hy, 1.3), 0.95, over = true) }
    if (gone) { // a petal rocks down to the ground
        val u = up(t, 940.0, 480.0)
        val x = hx + 3.4 * cos(a + 6 * PI / 7)
        val y = hy + 3.4 * sin(a + 6 * PI / 7)
        b.ink(Ink.PINK) { b.disc(x + (18.0 - x) * u + 1.5 * sin(u * 7), y + (21.0 - y) * u, 1.1, 1.0) }
    }
}

private val DROOP_S = listOf(".....ggggg.......", "...gg.....gg.....", "..g.........g....", "..g.......#.g.#..", "..g......###g###.", "..........##y##..", ".........###.###.")

private fun droopS(b: Buf, t: Double) { // a drooping flower nods over the word
    b.art(DROOP_S, 4 + rnd(0.8 * sin(t / 330)), if (sin(t / 240) > 0) 1 else 0, paint('g' to (Ink.GREEN to 0.7), '#' to (Ink.PINK to 1.0), 'y' to (Ink.YELLOW to 0.4)))
}

// --- sad: a basset hound sighs ----------------------------------------------------------------------------------------------------------------

private val BASSET = listOf(
    "........bbwwwbb........",
    "......bbbbwwwbbbb......",
    "......bbbbwwwbbbb......",
    ".ee...bbbbwwwbbbb...ee.",
    "eeee..bbxxwwwxxbb..eeee",
    "eeee.bxxxnwwwxxxnb.eeee",
    "eeee.xxxxbwwwbxxxx.eeee",
    "eeee.bbbbwwwwwbbbb.eeee",
    "eeee.xbbxwwwwwxbbx.eeee",
    "eeee.wxxwwwwwwwxxw.eeee",
    "eeee.wwwwxxxxxwwww.eeee",
    "eeee.wwwxxnxxxxwww.eeee",
    "eeee.wwwwxxxxxwwww.eeee",
    "eeee.wwwwwxxxwwwww.eeee",
    "eeee.wwwwwwxwwwwww.eeee",
    "eeee.wwwwwxxxwwwww.eeee",
    "eeee.wwwxxwwwxxwww.eeee",
    "eeee..wwwwwwwwwww..eeee",
    ".eee....wwwwwww....eee.",
    ".eee...............eee.",
    "..ee...............ee..",
)

private fun basset(b: Buf, t: Double) {
    val down = ease(up(t, 560.0, 260.0)) - ease(up(t, 1360.0, 240.0))
    val dy = 1 + rnd(2 * down)
    val shut = t in 600.0..1400.0 || t in 280.0..360.0
    val rows = if (shut) BASSET.mapIndexed { i, r -> if (i == 4) "eeee..bbbbwwwbbbb..eeee" else if (i == 5) "eeee.bbbbxwwwxbbbb.eeee" else r } else BASSET
    b.art(rows, 1, dy, paint('b' to (Ink.BROWN to 0.58), 'w' to (Ink.CREAM to 0.95), 'n' to (Ink.WHITE to 0.9), 'x' to NIGHT, 'e' to NIGHT))
    val late = 1 + rnd(2 * (ease(up(t, 660.0, 260.0)) - ease(up(t, 1440.0, 200.0)))) // the ears follow the head and swing out
    val swing = if (t in 700.0..900.0 || t in 1060.0..1200.0) 1 else 0
    for (s in intArrayOf(-1, 1)) {
        val ear = mask { x, y -> (x - 12) * s > 0 && BASSET.getOrNull(y - late)?.getOrNull(x - 1 - (if (y > 12) s * swing else 0)) == 'e' }
        b.ink(Ink.BROWN) { Grid.each { x, y -> if (ear[x, y]) b.set(x, y, if (ear[x - 1, y] && ear[x, y - 1]) 0.24 else 0.36) } }
    }
    val u = up(t, 720.0, 520.0)
    if (u > 0 && u < 1) b.ink(Ink.ICE) { for (s in intArrayOf(-1, 1)) b.disc(12 + s * (3.5 + 2.5 * u), 22.4 + 0.4 * u, 0.8 + 0.5 * u, 1.0 - 0.6 * u) } // the sigh
}

private val BASSET_S = listOf("...bbbbb...", "ee.bbbbb.ee", "ee.xbbbx.ee", "ee.wwwww.ee", "ee.wxxxw.ee", "ee.wwxww.ee", ".e..www..e.")

private fun bassetS(b: Buf, t: Double) { // long ears and sad eyes under the word
    b.art(BASSET_S, 7, 17, paint('b' to (Ink.BROWN to 0.6), 'w' to (Ink.CREAM to 1.0), 'x' to NIGHT))
    if (t % 1300 in 600.0..900.0) b.ink(Ink.BROWN) { b.set(10, 19, 0.3); b.set(14, 19, 0.3) }
    val k = tk(t, 300.0) % 2
    b.ink(Ink.BROWN) { for (s in intArrayOf(-1, 1)) for (y in 18..22) for (d in 4..5) b.put(12 + s * (d + (if (y > 19) k else 0)), y, 0.45) }
}

// --- sad: a balloon loses its air ----------------------------------------------------------------------------------------------------------------

private fun deflate(b: Buf, t: Double) {
    val q = ease(up(t, 340.0, 900.0))
    val rx = 7.4 - 1.2 * q
    val ry = 8.4 - 4.6 * q
    val cx = 12.0 + (1 - q) * q * 8 * sin(t / 120)
    val cy = 9.2 + 9.2 * q
    b.ink(Ink.WHITE) { // the string falls into curls
        var px = cx
        var py = cy + ry + 1
        for (i in 1..12) {
            val u = i / 12.0
            val x = cx + (1.0 + 2 * q) * sin(u * 7 + t / 300) * u + 9.0 * q * u
            val y = min(23.0, cy + ry + 1 + 5.4 * u * (1 - 0.7 * q))
            b.soft(px, py, x, y, 0.6)
            px = x; py = y
        }
    }
    val wob = if (q > 0.2) 0.05 + 0.05 * q else 0.0
    val body = mask { x, y -> hypot((x - cx) / (rx * (if (y > cy) 1.0 + 0.12 * q else 1.0 - 0.1 * q)), (y - cy) / ry) <= 1 + wob * sin(atan2(y - cy, x - cx) * 7 + t / 160) }
    body.poly(cx, cy + ry - 1, cx - 1.6, cy + ry + 1.6, cx + 1.6, cy + ry + 1.6)
    val holes = Mask()
    val ex = rnd(cx)
    val ey = rnd(cy)
    for (s in intArrayOf(-1, 1)) { if (t > 1240) for (k in 2..4) holes[ex + s * k, ey - 1] = true else for (dy in -2..(if (q > 0.5) -1 else 0)) for (k in 2..3) holes[ex + s * k, ey + dy] = true }
    val my = ey + (if (q < 0.5) 4 else 2)
    for (x in -2..2) holes[ex + x, my + (if (abs(x) == 2) 1 else 0)] = true
    b.front(body, Ink.RED, 0.62, holes)
    if (q < 0.8) b.ink(Ink.WHITE) { val x = rnd(cx - rx * 0.6); val y = rnd(cy - ry * 0.5); b.set(x, y, 1.0); b.set(x + 1, y - 1, 1.0); b.set(x, y + 1, 0.9) }
    if (t in 340.0..1240.0) b.ink(Ink.ICE) { val u = (t % 180) / 180; for (s in intArrayOf(-1, 1)) b.soft(cx + s * (1.5 + 2 * u), cy + ry + 1.5 + u, cx + s * (3 + 2.5 * u), cy + ry + 3 + u, 0.9) }
}

private fun deflateS(b: Buf, t: Double) { // a little balloon over the word gives up and is blown up again
    val u = (t % 1500) / 1500
    val r = if (u < 0.75) 1 - u / 0.75 else (u - 0.75) / 0.25
    b.ink(Ink.RED) { b.shade(Mask().ellipse(12.0, 6.0 - 2.9 * r, 3.0 + 0.8 * r, 1.0 + 2.1 * r), 0.8) }
    b.ink(Ink.WHITE) { if (r > 0.4) b.set(10, rnd(5.0 - 3.0 * r), 1.0); if (u < 0.75) { val k = tk(t, 90.0) % 2; b.put(16 + k, 6, 0.9); b.put(8 - k, 6, 0.9) } }
}
