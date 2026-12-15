package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Pause scenes for supporters only (owner, 15.12.2026, the perk of "Угостить кофе"): the Glyph Pet hero dancing, a choir of cats on a fence, a karaoke bar.
 * At the level of the app's own scenes (Scenes2.kt, Scenes3.kt): a hero, a little story, something on every beat; motion glides
 * ([glide]) and the beat shows as a pulse ([kick]); soft drawing between cells ([dot], [soft], [disc], [ring] in Grid.kt).
 * Pure functions of time: [t] ms into the pause of [d] ms, [beat] the beat count, [f] the fade in.
 */
internal fun stage2(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when (kind) {
        Inter.PET -> pet(b, beat, f)
        Inter.CHOIR -> choir(b, beat, f)
        Inter.KARAOKE -> karaoke(b, beat, f)
        else -> {}
    }
}

/** A little eighth note with its head at ([x], [y]), soft so it floats: a round head, a stem, a flag. */
private fun Buf.tinyNote(x: Double, y: Double, v: Double) {
    if (v <= 0.02) return
    disc(x, y, 0.9, v)
    soft(x + 1.0, y - 0.3, x + 1.0, y - 3.3, v)
    soft(x + 1.0, y - 3.3, x + 2.3, y - 2.2, v * 0.85)
}

/** A sparkle: a bright middle and four rays [r] cells long. */
private fun Buf.sparkle(x: Double, y: Double, r: Double, v: Double) {
    if (v <= 0.02) return
    dot(x, y, v)
    if (r > 0.3) {
        soft(x - r, y, x + r, y, v * 0.15, v * 0.15)
        soft(x - r, y, x, y, v * 0.15, v * 0.7)
        soft(x, y, x + r, y, v * 0.7, v * 0.15)
        soft(x, y - r, x, y, v * 0.15, v * 0.7)
        soft(x, y, x, y + r, v * 0.7, v * 0.15)
    }
}

// --- the Glyph Pet hero dances ----------------------------------------------------------------------------------------------

/*
 * The Chick of Glyph Pet, cell for cell as the sister app draws it (11x11: the tuft, the round body, the beak, two feet, the
 * 2x2 eyes with a catchlight), from the front, the side and the back so it can spin. '#' body, 'e' an eye, 'o' the beak.
 */
private val CHICK_FRONT = listOf(
    "....###....",
    "...#####...",
    ".#########.",
    "###########",
    "##ee###ee##",
    "##ee###ee##",
    "####ooo####",
    "#####o#####",
    "###########",
    ".#########.",
    "..#.....#..",
)
private val CHICK_SIDE = listOf(
    "....###.....",
    "...#####....",
    "..#######...",
    ".#########..",
    ".#####ee##..",
    ".#####ee##..",
    ".#########oo",
    ".#########o.",
    ".#########..",
    "..#######...",
    "....#.#.....",
)
private val CHICK_BACK = CHICK_FRONT.map { it.replace('e', '#').replace('o', '#') }

private enum class Eye { OPEN, SHUT, HAPPY }

/**
 * Draws a sprite of [rows] with its top left at ([ox], [oy]), lit like Glyph Pet's heroes; [dip] moves all but the feet down
 * (a knee bend: the body sinks onto its feet). Eyes cut out per [eye]: open (dark with a catchlight top left), shut (a dark
 * line low) or happy (a dark line high, the eye smiling).
 */
private fun Buf.hero(rows: List<String>, ox: Int, oy: Int, dip: Int, eye: Eye, base: Double, f: Double) {
    val body = Mask()
    val holes = Mask()
    val beak = ArrayList<Pair<Int, Int>>()
    val glints = ArrayList<Pair<Int, Int>>()
    val last = rows.size - 1
    fun at(c: Int, r: Int) = rows.getOrNull(r)?.getOrNull(c) ?: '.'
    for (r in rows.indices) for (c in rows[r].indices) {
        val ch = rows[r][c]
        if (ch == '.') continue
        if (dip > 0 && r == last) continue // the feet are under the sunk body
        val x = ox + c
        val y = oy + r + (if (r == last) 0 else dip)
        when (ch) {
            'o' -> { body[x, y] = true; beak += x to y }
            'e' -> {
                val top = at(c, r - 1) != 'e'
                val dark = when (eye) { Eye.OPEN -> true; Eye.SHUT -> !top; Eye.HAPPY -> top }
                if (dark) holes[x, y] = true else body[x, y] = true
                if (eye == Eye.OPEN && top && at(c - 1, r) != 'e') glints += x to y
            }
            else -> body[x, y] = true
        }
    }
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (holes[x, y]) set(x, y, 0.0)
    ink(Ink.YELLOW) { shade(body, base * f, holes, over = true) }
    if (dip == 0) tint(Ink.ORANGE) { x, y -> y == oy + last && body[x, y] } // the feet
    ink(Ink.ORANGE) { for ((x, y) in beak) set(x, y, 0.95 * f) }
    ink(Ink.WHITE) { for ((x, y) in glints) set(x, y, 0.85 * f) }
}

/** Where the chick steps on beat [n]: across and back in its side-step bars, in the middle otherwise. */
private fun chickX(n: Int): Int = if (Math.floorMod(Math.floorDiv(n, 4), 3) == 0) intArrayOf(2, 0, -2, 0)[Math.floorMod(n, 4)] else 0

/** The wings on beat [n]: angles from hanging down (0) to straight up (PI), left and right. */
private fun chickWings(n: Int): Pair<Double, Double> {
    if (Math.floorMod(n, 8) == 7) return 2.7 to 2.7 // the jump
    return when (Math.floorMod(Math.floorDiv(n, 4), 3)) {
        0 -> if (n % 2 == 0) 1.5 to 0.7 else 0.7 to 1.5 // side step: swinging against the step
        1 -> when (Math.floorMod(n, 4)) { 0 -> 2.6 to 0.5; 1 -> 0.5 to 2.6; else -> 2.75 to 2.75 } // arms up: one, the other, both
        else -> 1.1 to 1.1 // the spin: held out
    }
}

/**
 * The Chick from Glyph Pet dances on a little dance floor: it bobs on every beat (the body sinks onto its feet and springs
 * up), and every four beats takes up another move: a side step across and back, its wings up one after the other and then
 * both, or a spin (side, back, other side, front again). Now and then it blinks. A note floats up on every beat, to one side
 * and the other; on the eighth beat it jumps high with its wings up and its eyes smiling, sparkles round it, and lands in a
 * puff of dust. The floor's tiles light up in turn on the beat.
 */
private fun pet(b: Buf, beat: Double, f: Double) {
    val n = flr(beat)
    val ph = phase(beat)
    val kk = kick(beat)
    val g = glide(beat)
    val k8 = Math.floorMod(n, 8)
    val move = Math.floorMod(Math.floorDiv(n, 4), 3)
    val kb = Math.floorMod(n, 4)
    val jump = k8 == 7
    // the dance floor: tiles three cells wide, every other one lit, swapping on the beat
    for (x in 0 until Grid.N) {
        val lit = Math.floorMod(x / 3 + n, 2) == 0
        b.pen = if (x / 3 % 2 == 0) Ink.MAGENTA else Ink.CYAN
        b.put(x, 21, (if (lit) 0.16 + 0.3 * kk else 0.08) * f)
        b.put(x, 22, (if (lit) 0.08 + 0.14 * kk else 0.04) * f)
    }
    // the notes, one a beat, floating up and out to either side over two beats
    for (m in n - 2..n) {
        val age = beat - m
        if (age < 0 || age > 2.2) continue
        val side = if (Math.floorMod(m, 2) == 0) 1.0 else -1.0
        val x = 12 + side * (5.5 + 1.6 * age) + 0.6 * sin(age * 4 + m)
        val y = 10.5 - 4.2 * age
        val v = 0.95 * min(1.0, age * 5) * clamp((2.2 - age) / 1.2, 0.0, 1.0)
        b.ink(if (side > 0) Ink.PINK else Ink.SKY) { b.tinyNote(x - 0.8, y, v * f) }
    }
    // where it stands: a step lands on the beat; the body sinks on the beat and springs up; the jump on the eighth beat
    val x0 = chickX(n - 1)
    val x1 = chickX(n)
    val xo = rnd(x0 + (x1 - x0) * ease(ph / 0.4))
    var dip = if (ph < 0.25) 1 else 0
    var lift = 0
    if (jump) {
        dip = if (ph < 0.12) 1 else 0
        lift = rnd(4.5 * sin(PI * clamp((ph - 0.12) / 0.8, 0.0, 1.0)))
    }
    val ox = 7 + xo
    val oy = 10 - lift
    // the view: a spin takes the first half of beats 0 and 2 of its bar
    val q = ph / 0.55
    val view = if (move == 2 && !jump && kb % 2 == 0 && q < 1) flr(q * 4) else 3 // 0 side, 1 back, 2 other side, 3 front
    // the face: a blink now and then, smiling eyes in the air
    val eye = when {
        jump && ph > 0.1 -> Eye.HAPPY
        hash(n * 7 + 3) > 0.7 && ph in 0.5..0.68 -> Eye.SHUT
        else -> Eye.OPEN
    }
    // the wings: soft, so they swing; from the last beat's pose to this one's, flapping in the air
    val (l0, r0) = chickWings(n - 1)
    val (l1, r1) = chickWings(n)
    val e = ease(ph / 0.3)
    val flap = if (jump || (move == 1 && kb >= 2)) 0.35 * sin(2 * PI * g * 2) else 0.0
    val wl = l0 + (l1 - l0) * e + flap
    val wr = r0 + (r1 - r0) * e - flap
    val sy = oy + dip + 4.6
    fun wing(sx: Double, side: Double, a: Double) {
        val len = 4.2 + 1.4 * clamp((a - 1.5) / 1.2, 0.0, 1.0) // raised, it reaches over the head
        val ex = sx + side * sin(a) * len
        val ey = sy + cos(a) * len
        b.soft(sx, sy, ex, ey, 0.8 * f, 0.6 * f)
        // a shorter feather under it, so the wing fans out
        val a2 = a - 0.45
        b.soft(sx, sy + 0.6, sx + side * sin(a2) * len * 0.7, sy + 0.6 + cos(a2) * len * 0.7, 0.5 * f, 0.35 * f)
    }
    b.pen = Ink.AMBER
    if (view == 3 || view == 1) { wing(ox - 0.8, -1.0, wl); wing(ox + 10.8, 1.0, wr) }
    when (view) {
        0 -> b.hero(CHICK_SIDE, ox, oy, dip, eye, 0.55, f)
        1 -> b.hero(CHICK_BACK, ox, oy, dip, eye, 0.5, f)
        2 -> b.hero(CHICK_SIDE.map { it.reversed() }, ox - 1, oy, dip, eye, 0.55, f)
        else -> b.hero(CHICK_FRONT, ox, oy, dip, eye, 0.55, f)
    }
    // the jump: sparkles round it at the top, dust where it lands
    if (jump) {
        val s = sin(PI * clamp((ph - 0.15) / 0.8, 0.0, 1.0))
        for (i in 0 until 5) {
            val a = -PI / 2 + (i - 2) * 0.68
            val r = 7.0 + 1.5 * s
            val tw = 0.8 + 0.2 * sin(ph * 20 + i * 2.1)
            b.ink(if (i % 2 == 0) Ink.PINK else Ink.CYAN) { b.sparkle(12 + xo + r * cos(a), oy + 6.0 + r * sin(a), 2.2 * s, s * tw * f) }
        }
    }
    b.pen = Ink.SILVER
    if (k8 == 0 && ph < 0.45) {
        val q2 = ph / 0.45
        for (side in listOf(-1.0, 1.0)) for (i in 0 until 2) {
            b.dot(12 + xo + side * (4.5 + 3.5 * q2 + i * 1.5), 20.0 - 1.2 * q2 * (1 - i * 0.4), 0.55 * (1 - q2) * f)
        }
    }
}

// --- a choir of cats on a fence under the moon --------------------------------------------------------------------------------

/** The three cats: their left column and the row of their ear tips (the one in the middle is the biggest). */
private val CAT_X = intArrayOf(1, 9, 17)
private val CAT_TOP = intArrayOf(10, 8, 10)
/** Each cat's fur, and the colour of the notes it sings. */
private val CAT_INKS = intArrayOf(0x9DB2D6, Ink.ORANGE, 0xF2DCC0)
private val CHOIR_NOTES = intArrayOf(Ink.CYAN, Ink.YELLOW, Ink.PINK)
private const val RAIL = 19
private const val MOON_X = 18.5
private const val MOON_Y = 4.8

/** A cat's head, 7x6: ears, eyes ('e'), the mouth ('m' opens on its note, 'w' too when they all sing out). */
private val CAT_HEAD = listOf(
    "#.....#",
    "##...##",
    "#######",
    "##e#e##",
    "###m###",
    ".##w##.",
)

/** Who sings on beat [n]: the cats in turn, left to right; on the eighth beat (-1) all of them. */
private fun singer(n: Int): Int = if (Math.floorMod(n, 8) == 7) -1 else Math.floorMod(n, 8) % 3

/**
 * Three cats sit on a garden fence under the moon. On every beat the next cat stretches up, opens its mouth (a dark cut-out)
 * and a note floats up from it toward the moon; their tails hang over the fence and sway. On the eighth beat they all sing
 * out together, heads up and mouths wide, three notes rise at once, and the moon swells and glows.
 */
private fun choir(b: Buf, beat: Double, f: Double) {
    val n = flr(beat)
    val ph = phase(beat)
    val kk = kick(beat)
    val g = glide(beat)
    val who = singer(n)
    val all = who == -1
    // the night sky: stars twinkling on the beat, the moon with its craters, swelling when they all sing
    val stars = arrayOf(4 to 8, 7 to 3, 11 to 5, 13 to 2, 9 to 7, 14 to 6, 2 to 11, 5 to 5)
    b.pen = Ink.WHITE
    for ((i, s) in stars.withIndex()) b.put(s.first, s.second, (0.12 + (if (all) 0.6 else 0.35) * kk * (if (Math.floorMod(i + n, 3) == 0) 1.0 else 0.25)) * f)
    val swell = if (all) sin(PI * clamp(ph / 0.9, 0.0, 1.0)) else 0.0
    val moon = Mask().circle(MOON_X, MOON_Y, 2.6 + 0.8 * swell)
    val craters = Mask().cells(19, 4, 18, 6)
    b.pen = Ink.CREAM
    b.shade(moon, (0.45 + 0.35 * swell + 0.1 * kk) * f, craters)
    if (all) b.ring(MOON_X, MOON_Y, 3.4 + 4.0 * ph, 1.0, 0.5 * (1 - ph) * f)
    // the fence: boards under the top rail and a rail low down
    b.pen = Ink.BROWN
    for (x in 0 until Grid.N) {
        b.put(x, RAIL, 0.3 * f)
        b.put(x, 22, 0.15 * f)
        if (Math.floorMod(x, 3) != 2) for (y in RAIL + 1 until Grid.N) b.put(x, y, 0.08 * f)
    }
    // the notes: one from each cat's mouth when it sings, floating up and toward the moon over two beats
    for (m in n - 2..n) {
        val age = beat - m
        if (age < 0 || age > 2.3) continue
        val s = singer(m)
        for (i in 0 until 3) {
            if (s != -1 && s != i) continue
            // out over its head, drifting toward the middle of the sky
            val mx = CAT_X[i] + 2.5
            val x = mx + (11.5 - mx) * 0.3 * age + 0.6 * sin(age * 3.5 + i * 1.7)
            val y = CAT_TOP[i] - 0.5 - 2.8 * age
            val v = 0.85 * min(1.0, age * 5) * clamp((2.3 - age) / 1.1, 0.0, 1.0)
            b.ink(CHOIR_NOTES[i]) { b.tinyNote(x, y, v * f) }
        }
    }
    // the cats: the one singing (or all) stretch up a cell, open their mouths, a little brighter
    for (i in 0 until 3) {
        b.pen = CAT_INKS[i]
        val sings = (all || who == i) && ph < 0.75
        val up = if (sings && ph > 0.04) 1 else 0
        val x0 = CAT_X[i]
        val y0 = CAT_TOP[i] - up
        val body = Mask()
        val holes = Mask()
        // a blink now and then while it listens
        val blink = !sings && hash(n * 5 + i * 11) > 0.75 && ph in 0.4..0.6
        for (r in CAT_HEAD.indices) for (c in CAT_HEAD[r].indices) {
            val ch = CAT_HEAD[r][c]
            val x = x0 + c
            val y = y0 + r
            when {
                ch == '.' -> {}
                ch == 'e' && !blink -> holes[x, y] = true
                ch == 'm' && sings -> holes[x, y] = true
                ch == 'w' && sings && (all || ph < 0.45) -> holes[x, y] = true
                else -> body[x, y] = true
            }
        }
        // the chest under the chin, then the body widening down to the rail
        for (y in y0 + 6 until RAIL) {
            val w = if (y == y0 + 6) 1 else if (y < RAIL - 2) 2 else 3
            for (x in x0 + 3 - w..x0 + 3 + w) body[x, y] = true
        }
        // paws on the rail
        holes[x0 + 3, RAIL - 1] = false
        for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (holes[x, y]) b.set(x, y, 0.0)
        b.shade(body, (if (sings) 0.55 else 0.4) * f, holes, over = true)
        b.set(x0 + 3, RAIL - 1, 0.12 * f)
        // the tail hangs over the fence and sways, each its own way, curling at the tip
        val a = 0.45 * sin(PI * g + i * 1.3)
        val tx = x0 + (if (i == 2) 1.0 else 5.0)
        val out = if (i == 2) -1.0 else 1.0
        val mx = tx + 2.0 * sin(a)
        val my = RAIL + 0.6 + 2.2 * cos(a)
        val cx = mx + out * 1.3 * cos(a)
        val cy = my + 0.9 + 0.5 * sin(a)
        b.soft(tx, RAIL + 0.6, mx, my, 0.55 * f)
        b.soft(mx, my, cx, cy, 0.55 * f, 0.4 * f)
    }
}

// --- the karaoke bar -----------------------------------------------------------------------------------------------------

private const val SCR_L = 5
private const val SCR_R = 19
private const val SCR_T = 2
private const val SCR_B = 7
private const val LINE_X = 7
private const val LINE_Y = 5.0

/** The words of line [l]: four, 1..3 dots each, 8 dots in all, so with the gaps the line is 11 wide. */
private fun lineWords(l: Int): IntArray {
    val w = intArrayOf(2, 2, 2, 2)
    for (j in 0 until 2) {
        val a = flr(hash(l * 13 + j * 31 + 1) * 4).coerceIn(0, 3)
        val c = flr(hash(l * 7 + j * 17 + 5) * 4).coerceIn(0, 3)
        if (a != c && w[c] > 1 && w[a] < 3) { w[a]++; w[c]-- }
    }
    return w
}

/** Where word [i] of [w] starts. */
private fun wordAt(w: IntArray, i: Int): Int { var x = LINE_X; for (j in 0 until i) x += w[j] + 1; return x }

/** The middle of word [i] of [w]. */
private fun wordMid(w: IntArray, i: Int): Double = wordAt(w, i) + (w[i] - 1) / 2.0

/**
 * A karaoke bar: a singer with a microphone in front of the screen. On the screen the "words" are rows of dots; a ball
 * bounces from word to word, landing on each on the beat, and the light runs along the word under it; when a line is sung it
 * slides up and away and the next comes up in its place. The singer sways from side to side, reaching each side on a beat,
 * the mic by the mouth, the mouth opening on the beat; the stage lights pulse. Every eighth beat, on the last word of the
 * second line, two spotlights hit the singer and the mic goes up high, the other hand thrown up.
 */
private fun karaoke(b: Buf, beat: Double, f: Double) {
    val n = flr(beat)
    val ph = phase(beat)
    val kk = kick(beat)
    val g = glide(beat)
    val big = Math.floorMod(n, 8) == 7
    val l = Math.floorDiv(n, 4)
    val wi = Math.floorMod(n, 4)
    // the screen: a dim frame round the words
    b.pen = Ink.CYAN
    for (x in SCR_L..SCR_R) { b.put(x, SCR_T, 0.16 * f); b.put(x, SCR_B, 0.16 * f) }
    for (y in SCR_T..SCR_B) { b.put(SCR_L, y, 0.16 * f); b.put(SCR_R, y, 0.16 * f) }
    // the line: the words sung lit, the one being sung lighting up as the ball goes along it, the rest dim; a new line slides
    // up into its place as the last goes up and away
    val slide = if (wi == 0) ease(ph / 0.3) else 1.0
    // words not sung yet are white, what is sung turns yellow: [sung] gives a dot's brightness, [gold] how far it has turned
    fun drawLine(line: Int, y: Double, gold: (Double) -> Double, sung: (Int, Int) -> Double) {
        if (y < SCR_T + 0.6 || y > SCR_B - 0.6) return
        val w = lineWords(line)
        for (i in 0 until 4) { val x0 = wordAt(w, i); for (j in 0 until w[i]) {
            val v = sung(i, j)
            val q = gold(v).toFloat()
            b.ink(Ink.mix(Ink.WHITE, 1 - q, Ink.YELLOW, q)) { b.dot((x0 + j).toDouble(), y, v * f) }
        } }
    }
    if (slide < 1) drawLine(l - 1, LINE_Y - 2 * slide, { 1.0 }) { _, _ -> 0.8 * (1 - slide) }
    val lw = lineWords(l)
    drawLine(l, LINE_Y + 1.5 * (1 - slide), { v -> clamp((v - 0.25) / 0.5, 0.0, 1.0) }) { i, j ->
        when {
            i < wi -> 0.8
            i > wi -> 0.25 * slide
            else -> {
                val lit = clamp((ph * 1.7 * (lw[wi] + 0.3) - j) * 1.5, 0.0, 1.0)
                0.25 + (if (big) 0.75 else 0.6) * lit
            }
        }
    }
    // the ball: from this word to the next (the next line's first at the end), landing on the beat
    run {
        val xa = wordMid(lw, wi)
        val xb = if (wi < 3) wordMid(lw, wi + 1) else wordMid(lineWords(l + 1), 0)
        val x = xa + (xb - xa) * ease(ph)
        val y = LINE_Y - 1.0 - 1.1 * sin(PI * ph)
        b.ink(Ink.MAGENTA) { b.dot(x, y, f) }
    }
    // the stage, its lights running along on the beat
    for (x in 0 until Grid.N) b.ink(if (x % 2 == 0) Ink.MAGENTA else Ink.CYAN) { b.put(x, 21, (0.2 + 0.25 * kk * (if (Math.floorMod(x + n, 2) == 0) 1.0 else 0.3)) * f) }
    // the big moment: spotlights from both top corners on the singer, a pool of light on the stage, the mic raised high
    val raise = if (big) ease(ph / 0.18) * (1 - ease((ph - 0.82) / 0.18)) else 0.0
    if (big) {
        val hit = 1 - 0.5 * ph
        for (sx in doubleArrayOf(-2.0, 26.0)) {
            b.pen = if (sx < 12) Ink.PINK else Ink.CYAN
            val sy = 7.0
            val tx = 12.0
            val ty = 17.0
            val len = hypot(tx - sx, ty - sy)
            var u = 0.0
            while (u <= 1.0) {
                val cx = sx + (tx - sx) * u
                val cy = sy + (ty - sy) * u
                val half = 0.3 + 1.7 * u
                var o = -half
                while (o <= half + 1e-6) {
                    val px = cx - (ty - sy) / len * o
                    val py = cy + (tx - sx) / len * o
                    if (py > SCR_B + 0.5 && py < 21) b.dot(px, py, (0.2 + 0.25 * u) * hit * (1 - 0.6 * abs(o) / half) * f)
                    o += 0.5
                }
                u += 0.5 / len
            }
        }
        b.pen = Ink.CREAM
        for (x in 6..18) b.put(x, 21, (0.85 - abs(x - 12) * 0.05) * hit * f)
    }
    // the singer: swaying, at each side on a beat
    val s = cos(PI * g)
    val hx = rnd(12 + 1.1 * s)
    val hy = 11 - (if (raise > 0.5) 1 else 0)
    val tx = 12 + 0.6 * s
    // legs, then the body, wide at the shoulders
    b.pen = Ink.BLUE
    b.soft(11.0, 18.5, 10.5, 20.4, 0.5 * f)
    b.soft(13.0, 18.5, 13.5, 20.4, 0.5 * f)
    val torso = Mask().poly(tx - 2.6, 13.6, tx + 2.6, 13.6, 12 + 1.7, 18.9, 12 - 1.7, 18.9)
    // the free arm: down, swinging out on the beat; thrown up at the big moment
    val swing = 0.6 * kk
    val shLx = tx - 2.3
    val freeX = shLx - 1.4 - 1.0 * swing - 2.2 * raise
    val freeY = 17.6 - 1.2 * swing - 7.5 * raise
    b.pen = Ink.SKIN
    b.soft(shLx, 14.4, freeX, freeY, 0.55 * f)
    b.ink(Ink.RED) { b.shade(torso, 0.4 * f, over = true) }
    // the head: round, lit from the top left, the eyes and the mouth cut out (open on the beat, wide when the mic goes up)
    val head = Mask().circle(hx.toDouble(), hy.toDouble(), 2.4)
    val open = raise > 0.3 || ph < 0.55
    val face = Mask().cells(hx - 1, hy - 1, hx + 1, hy - 1)
    if (open) face.cells(hx, hy + 1)
    if (raise > 0.3) face.cells(hx, hy + 2)
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (face[x, y] && head[x, y]) b.set(x, y, 0.0)
    b.shade(head, 0.5 * f, face, over = true)
    // the mic arm: the elbow out, the hand under the mic, the mic by the mouth; out and up high at the big moment
    val shRx = tx + 2.3
    val handX = hx + 3.3 + 2.2 * raise
    val handY = hy + 3.4 - 3.0 * raise
    val elbowX = shRx + 1.8 + 0.6 * raise
    val elbowY = 16.4 - 3.0 * raise
    b.soft(shRx, 14.4, elbowX, elbowY, 0.5 * f)
    b.soft(elbowX, elbowY, handX, handY, 0.5 * f)
    val micX = rnd(handX - 0.3 + 0.3 * raise).toDouble()
    val micY = rnd(handY - 2.0).toDouble()
    b.pen = Ink.SILVER
    b.soft(handX, handY, micX, micY + 0.8, 0.6 * f)
    b.disc(micX, micY, 0.9, (0.9 + 0.1 * kk) * f)
    b.pen = Ink.YELLOW
    if (raise > 0) b.sparkle(micX, micY, 2.4 * raise, raise * f)
}
