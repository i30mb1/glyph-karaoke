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

/*
 * The second batch of pictures for words the owner's songs say and nothing showed (15.12.2026, by the cache of 216 songs):
 * people (девочка, парень, люди), прости, верю, имя, голос, окно, комната, раны, следы, кино, прошлое, цвета, осень.
 * Drawn as BigPics.kt: crisp, lit with [shade], a little story in 1.7 s, nothing loose round it.
 */

private fun step(t: Double, ms: Double) = floor(t / ms).toInt()

/** What the people of a crowd wear. */
private val SHIRTS = intArrayOf(Ink.ROSE, Ink.LIME, Ink.CYAN)

/** Cells of [rows] ('#') at [x0], [y0] as a mask. */
private fun rowsMask(rows: List<String>, x0: Int, y0: Int): Mask {
    val m = Mask()
    for ((dy, r) in rows.withIndex()) for ((dx, c) in r.withIndex()) if (c == '#') m[x0 + dx, y0 + dy] = true
    return m
}

/** Draws [draw] moved by [dx], [dy] cells (to centre a picture whose form leans to one side). */
private fun Buf.moved(dx: Int, dy: Int, draw: (Buf) -> Unit) {
    val tmp = Buf(pen)
    draw(tmp)
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) {
        val v = tmp.a[y * Grid.N + x]
        if (v > 0f) ink(tmp.c[y * Grid.N + x]) { set(x + dx, y + dy, v.toDouble()) }
    }
}

// ---------- small, round the word

internal fun decoNew2(pic: Pic, b: Buf, t: Double) {
    when (pic) {
        Pic.GIRL -> { // a bow above the word, its loops flapping
            val w = if ((t / 300) % 2 < 1) 0 else 1
            for (dy in -1..1) { b.put(9 - w, 4 + dy, 0.7); b.put(15 + w, 4 + dy, 0.7) }
            b.put(10, 4, 0.6); b.put(14, 4, 0.6); b.put(11, 3, 0.55); b.put(13, 3, 0.55); b.put(11, 5, 0.55); b.put(13, 5, 0.55)
            b.put(12, 4, 0.95)
        }
        Pic.BOY -> { // a little cap above the word, tipped now and then
            val tip = (t % 1400) in 700.0..1000.0
            val up = if (tip) 1 else 0
            b.pen = Ink.BLUE
            for (x in 10..14) b.put(x, 4 - up, 0.6)
            for (x in 9..15) b.put(x, 5 - up, 0.75)
            b.ink(Ink.SKY) { for (x in 16..18) b.put(x, 5 - up + (if (tip) -1 else 0), 0.9) } // the visor
        }
        Pic.PEOPLE -> { // a row of little heads under the word, hands going up in turn
            for (k in 0..4) {
                val x = 4 + k * 4
                val up = ((t / 220).toInt() + k) % 5 == 0
                b.pen = Ink.SKIN
                b.put(x, 20, 0.8)
                b.ink(SHIRTS[k % SHIRTS.size]) { b.put(x - 1, 22, 0.45); b.put(x, 22, 0.5); b.put(x + 1, 22, 0.45) }
                if (up) { b.put(x - 1, 18, 0.7); b.put(x + 1, 18, 0.7) }
            }
        }
        Pic.SORRY -> { // a tear runs down under the word, again and again
            val q = (t % 1300) / 1300
            val y = 17 + rnd(q * 6)
            b.put(20, y, 0.9)
            if (y > 4) b.put(20, y - 1, 0.4)
        }
        Pic.BELIEVE -> { // a little candle flame above the word, flickering
            val lean = if ((t / 150).toInt() % 3 == 0) 1 else 0
            b.pen = Ink.ORANGE
            b.put(12, 6, 0.6); b.ink(Ink.YELLOW) { b.put(12, 5, 0.85) }; b.put(11, 5, 0.5); b.put(13, 5, 0.5)
            b.ink(Ink.YELLOW) { b.put(12 + lean, 4, 0.95) }; b.put(12 + lean, 3, 0.6)
            if ((t / 300).toInt() % 2 == 0) b.put(12 + lean, 2, 0.35)
        }
        Pic.NAME -> { // a pen signs a line under the word
            val q = min(1.0, (t % 1500) / 900)
            val end = 5 + rnd(q * 14)
            b.ink(Ink.BLUE) { for (x in 5..end) b.put(x, 19 + (if ((x / 2) % 2 == 0) 0 else 1), 0.7) }
            if (q < 1) { b.put(end + 1, 18, 0.95); b.put(end + 2, 17, 0.6) }
        }
        Pic.VOICE -> { // the voice as a wave under the word
            for (x in 3..21) {
                val a = 2.2 * sin(t / 90 + x * 0.9) * sin(x / 19.0 * PI)
                b.put(x, 20 + rnd(a), 0.75)
            }
        }
        Pic.WINDOW -> { // a small window above the word, a star twinkling in it
            b.pen = Ink.BROWN
            for (x in 9..15) { b.put(x, 1, 0.55); b.put(x, 7, 0.55) }
            for (y in 1..7) { b.put(9, y, 0.55); b.put(15, y, 0.55); b.put(12, y, 0.4) }
            for (x in 10..14) b.put(x, 4, 0.4)
            b.ink(Ink.YELLOW) { if ((t / 350).toInt() % 2 == 0) b.put(14, 2, 0.95) else b.put(10, 6, 0.8) }
        }
        Pic.ROOM -> { // a lamp hangs above the word and swings, a glow under it
            val sw = rnd(1.5 * sin(t / 260))
            b.ink(Ink.SILVER) { b.put(12, 0, 0.4); b.put(12, 1, 0.4); b.put(12 + sw / 2, 2, 0.45) }
            for (x in -1..1) b.put(12 + sw + x, 3, 0.8)
            for (x in -2..2) b.put(12 + sw + x, 4, 0.7)
            b.ink(Ink.YELLOW) { b.put(12 + sw, 5, 1.0) }
        }
        Pic.WOUND -> { // a plaster above the word, sticking on and pressed down
            val y0 = if ((t % 1400) < 200) 2 else 3
            for (k in 0..6) { b.put(9 + k, y0 + 3 - k / 2, 0.55); b.put(9 + k, y0 + 4 - k / 2, 0.55) }
            b.ink(Ink.CREAM) { b.put(12, y0 + 2, 0.9); b.put(13, y0 + 2, 0.9) }
        }
        Pic.STEPS -> { // little footprints walk under the word
            val n = step(t, 200.0)
            for (k in 0..4) {
                val i = n - k
                if (i < 0) continue
                val x = 2 + (i % 6) * 4
                val y = if (i % 2 == 0) 19 else 21
                val v = 0.9 - k * 0.17
                b.put(x, y, v); b.put(x + 1, y, v * 0.8); b.put(x, y + 1, v * 0.7)
            }
        }
        Pic.MOVIE -> { // a film strip runs under the word
            val off = step(t, 90.0)
            for (x in 0..24) {
                b.put(x, 18, 0.45); b.put(x, 22, 0.45)
                val hole = (x + off) % 3 == 0
                b.put(x, 19, if (hole) 0.0 else 0.45); b.put(x, 21, if (hole) 0.0 else 0.45)
                b.ink(Ink.SKY) { b.put(x, 20, if ((x + off) % 6 < 4) 0.7 else 0.2) }
            }
        }
        Pic.PAST -> { // a little photo above the word, its picture coming through
            val q = (t % 1600) / 1600
            for (x in 9..15) { b.put(x, 1, 0.6); b.put(x, 7, 0.6) }
            for (y in 1..7) { b.put(9, y, 0.6); b.put(15, y, 0.6) }
            for (x in 10..14) b.put(x, 6, 0.6)
            b.ink(Ink.SKIN) { b.put(12, 3, 0.15 + 0.7 * q) }
            b.pen = Ink.SKY
            b.put(11, 5, 0.1 + 0.5 * q); b.put(12, 5, 0.1 + 0.5 * q); b.put(13, 5, 0.1 + 0.5 * q)
        }
        Pic.RAINBOW -> { // a small rainbow over the word, drawn from one end to the other
            val q = min(1.0, (t % 1600) / 700)
            for ((k, v) in listOf(0.95, 0.55, 0.8).withIndex()) {
                val r = 9.0 - k
                b.pen = intArrayOf(Ink.RED, Ink.YELLOW, Ink.CYAN)[k]
                Grid.each { x, y ->
                    if (y > 7) return@each
                    val d = hypot(x - 12.0, y - 9.0)
                    val a = atan2(9.0 - y, x - 12.0) // pi at the left, 0 at the right
                    if (abs(d - r) < 0.5 && a >= PI * (1 - q)) b.put(x, y, v)
                }
            }
        }
        Pic.AUTUMN -> { // leaves fall past the word on both sides
            for ((x0, ph) in listOf(3 to 0.0, 20 to 700.0, 6 to 1100.0)) {
                val q = ((t + ph) % 1600) / 1600
                val y = rnd(q * 24)
                val x = x0 + rnd(1.5 * sin(q * 2 * PI * 2))
                if (y in 8..16 && x in 5..19) continue // off the word
                b.pen = if (x0 == 3) Ink.ORANGE else if (x0 == 20) Ink.YELLOW else Ink.RED
                b.put(x, y, 0.85); b.put(x + 1, y, 0.5); b.put(x, y + 1, 0.5)
            }
        }
        else -> {}
    }
}

// ---------- big, on the whole matrix

internal fun bigPic6(pic: Pic, b: Buf, t: Double): Boolean {
    when (pic) {
        Pic.GIRL -> girl(b, t)
        Pic.BOY -> b.moved(-2, 0) { boy(it, t) } // the visor sticks out to the right
        Pic.PEOPLE -> crowd(b, t)
        Pic.SORRY -> plead(b, t)
        Pic.BELIEVE -> candle(b, t)
        Pic.NAME -> nameTag(b, t)
        Pic.VOICE -> mic(b, t)
        Pic.WINDOW -> window(b, t)
        Pic.ROOM -> room(b, t)
        Pic.WOUND -> plaster(b, t)
        Pic.STEPS -> footprints(b, t)
        Pic.MOVIE -> clapper(b, t)
        Pic.PAST -> b.moved(0, -1) { polaroid(it, t) }
        Pic.RAINBOW -> rainbow(b, t)
        Pic.AUTUMN -> leaves(b, t)
        else -> return false
    }
    return true
}

// --- girl: a face framed by long hair, a fringe, a bow on top; it blinks, the bow bobs, the hair sways --------------------------

private fun girl(b: Buf, t: Double) {
    val s = pop(t)
    val sway = if (t < 300) 0 else rnd(0.8 * sin((t - 300) / 170))
    // the hair: a dome over the head and long locks down both sides
    val hair = Mask().circle(12.0, 11.5, 8.6 * s)
    if (t >= 140) hair.add(Mask().rect(4 + sway, 11, 7 + sway, 21)).add(Mask().rect(17 + sway, 11, 20 + sway, 21))
    b.ink(Ink.AMBER) { b.shade(hair, 0.24) }
    val face = Mask().circle(12.0, 14.0, 6.0 * s).cut(Mask().rect(0, 0, 24, 9))
    if (t >= 140) for (x in 8..16) if (x % 3 == 0) face[x, 9] = false // the fringe, in strands
    Grid.each { x, y -> if (!face[x, y] && y > 9 && (face[x - 1, y] || face[x + 1, y] || face[x, y - 1])) b.set(x, y, 0.0) } // a dark line round the face
    val holes = Mask()
    val blink = t in 900.0..1050.0
    if (t >= 140) {
        if (blink) for (x in intArrayOf(9, 10, 14, 15)) holes[x, 13] = true
        else for (ex in intArrayOf(9, 14)) for (y in 12..13) for (x in ex..ex + 1) holes[x, y] = true
        holes[10, 16] = true; holes[11, 17] = true; holes[12, 17] = true; holes[13, 17] = true; holes[14, 16] = true // a smile
    }
    face.cut(holes)
    b.ink(Ink.SKIN) { b.shade(face, 0.72, holes, over = true) }
    if (t < 140) return
    if (!blink) b.ink(Ink.WHITE) { b.set(10, 12, 0.95); b.set(15, 12, 0.95) } // a glint in each eye
    // the bow on top, to one side, bobbing
    val by = 3 + (if (t > 500 && (t / 200).toInt() % 2 == 0) 1 else 0)
    val bow = Mask().cells(14, by - 1, 14, by, 14, by + 1, 15, by - 1, 15, by, 15, by + 1, 16, by, 17, by, 18, by, 19, by - 1, 19, by, 19, by + 1, 18, by - 1, 18, by + 1)
    for (i in bow.m.indices) if (bow.m[i]) { val x = i % Grid.N; val y = i / Grid.N; for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) if (!bow[x + dx, y + dy]) b.set(x + dx, y + dy, 0.0) }
    b.pen = Ink.MAGENTA
    b.shade(bow, 0.9, over = true)
    b.set(16, by, 1.0); b.set(17, by, 1.0)
}

// --- boy: a face under a cap with its visor to the side; it winks and tips the cap --------------------------------------------

private fun boy(b: Buf, t: Double) {
    val s = pop(t)
    val tip = if (t in 750.0..1150.0) 2 else 0
    val face = Mask().circle(12.0, 14.0, 7.0 * s)
    val holes = Mask()
    val wink = t in 750.0..1150.0
    if (t >= 140) {
        for (y in 13..14) for (x in 8..9) holes[x, y] = true
        if (wink) { holes[14, 14] = true; holes[15, 14] = true; holes[16, 13] = true } else for (y in 13..14) for (x in 15..16) holes[x, y] = true
        for (x in 10..14) holes[x, 19] = true; holes[15, 18] = true // a grin, up at one side
    }
    face.cut(holes)
    b.shade(face, 0.5, holes)
    if (t < 140) return
    // the cap: a crown over the head, a band, the visor out to the right; lifted while it tips
    val cap = Mask().ellipse(12.0, 9.5 - tip, 7.5, 5.0).cut(Mask().rect(0, 10 - tip, 24, 24)).add(Mask().rect(5, 10 - tip, 19, 11 - tip))
    val visor = Mask().rect(17, 11 - tip, 23, 12 - tip)
    for (x in 4..23) b.set(x, 12 - tip + 1, 0.0) // a dark line under the cap: its shadow on the forehead
    b.pen = Ink.BLUE
    b.shade(cap, 0.8, over = true)
    b.ink(Ink.SKY) { b.shade(visor, 0.95, over = true) }
    b.set(12, 4 - tip, 0.95) // the button on top
}

// --- people: a crowd at a concert, heads in front of heads; hands go up in a wave along it, a light sweeps over them -----------

private fun crowd(b: Buf, t: Double) {
    val come = min(1.0, floor(t / 60) / 5)
    val lift = rnd(7 * (1 - come))
    // a light from the stage, sweeping
    if (t > 300) {
        val a = sin((t - 300) / 300) * 0.55
        b.pen = Ink.YELLOW
        for (k in 0..11) {
            val x = 12 + rnd(sin(a) * k)
            b.put(x, k, 0.3); b.put(x - 1, k, 0.12); b.put(x + 1, k, 0.12)
        }
    }
    // the back row: only heads, dim
    b.pen = Ink.INDIGO
    for (cx in listOf(8.5, 15.5)) b.shade(Mask().circle(cx, 13.5 + lift, 1.8).add(Mask().ellipse(cx, 17.5 + lift, 2.4, 1.6)), 0.25)
    // the front row: heads and shoulders; the wave lifts their hands one after another
    for ((i, cx) in listOf(5.0, 12.0, 19.0).withIndex()) {
        val up = t > 450 && ((t - 450) / 200).toInt() % 4 == i
        val y = 18.0 + lift - (if (up) 1 else 0)
        val head = Mask().circle(cx, y - 1.0, 2.4)
        val shirt = Mask().ellipse(cx, y + 4.2, 3.2, 3.0)
        val body = Mask().add(head).add(shirt)
        if (up) body.add(Mask().seg(cx - 2.6, y + 2.5, cx - 3.4, y - 5.0, 1.0)).add(Mask().seg(cx + 2.6, y + 2.5, cx + 3.4, y - 5.0, 1.0))
        Grid.each { x, yy -> if (!body[x, yy] && (body[x - 1, yy] || body[x + 1, yy] || body[x, yy + 1])) b.set(x, yy, 0.0) } // a dark edge
        b.ink(SHIRTS[i]) { b.shade(body, 0.6, over = true) }
        b.tint(Ink.SKIN) { x, yy -> head[x, yy] || body[x, yy] && !shirt[x, yy] } // faces and raised arms
    }
}

// --- sorry: a face with pleading eyes, brows up in the middle, a lip that trembles; a tear rolls down ---------------------------

private fun plead(b: Buf, t: Double) {
    val s = pop(t)
    val face = Mask().circle(12.0, 12.5, 9.0 * s)
    val holes = Mask()
    val wobble = t > 400 && ((t / 110).toInt() % 2 == 0)
    if (t >= 140) {
        for (ex in intArrayOf(6, 14)) for (y in 10..13) for (x in ex..ex + 3) if (!((x == ex || x == ex + 3) && (y == 10 || y == 13))) holes[x, y] = true // big round eyes
        holes[6, 8] = true; holes[7, 8] = true; holes[8, 7] = true; holes[9, 7] = true // the brows, lifted toward the middle
        holes[15, 7] = true; holes[16, 7] = true; holes[17, 8] = true; holes[18, 8] = true
        // a small mouth, its corners down; it trembles
        val my = if (wobble) 18 else 17
        holes[10, my + 1] = true; holes[11, my] = true; holes[12, my] = true; holes[13, my] = true; holes[14, my + 1] = true
    }
    face.cut(holes)
    b.ink(Ink.YELLOW) { b.shade(face, 0.55, holes) }
    if (t < 140) return
    // shiny eyes: a big glint and a small one, wetter as it pleads
    b.pen = Ink.WHITE
    for (ex in intArrayOf(6, 14)) {
        b.set(ex + 1, 11, 0.95)
        if (t > 450) b.set(ex + 2, 12, 0.6)
    }
    // a tear wells up under the right eye and rolls down the cheek
    if (t > 650) {
        val y = 14 + min(6, ((t - 650) / 110).toInt())
        b.pen = Ink.BLUE
        b.set(17, y, 0.95)
        if (y > 14) b.set(17, y - 1, 0.55)
    }
}

// --- believe: a candle; a flame comes on at the wick, flickers and grows, its glow opening round it ----------------------------

private fun candle(b: Buf, t: Double) {
    val rise = if (t < 70) 6 else if (t < 140) 2 else 0
    val body = Mask().rect(8, 15 + rise, 16, 23).add(Mask().rect(9, 14 + rise, 15, 14 + rise))
    b.pen = Ink.CREAM
    b.shade(body, 0.55)
    b.shade(Mask().cells(9, 15 + rise, 9, 16 + rise, 9, 17 + rise, 15, 15 + rise, 15, 16 + rise), 0.85, over = true) // wax run down
    if (t < 140) return
    b.set(12, 13, 0.45) // the wick
    if (t < 300) return
    // the flame: small, then tall, its tip leaning as it flickers
    val grow = min(1.0, (t - 300) / 350)
    val lean = when ((t / 140).toInt() % 4) { 0 -> 0.8; 2 -> -0.8; else -> 0.0 }
    val h = 3.0 + 6.0 * grow
    val flame = Mask().fill { x, y ->
        val q = (12.5 - y) / h // 0 at the base, 1 at the tip
        q in 0.0..1.0 && abs(x - (12.0 + lean * q * q)) <= 2.6 * sin((q * 0.8 + 0.2) * PI) * (1 - q * 0.45)
    }
    b.pen = Ink.ORANGE
    // the glow round it
    if (grow > 0.4) Grid.each { x, y ->
        val d = hypot(x - 12.0, (y - 8.5) * 0.9)
        if (d in 3.5..9.0 && !body[x, y] && !flame[x, y]) b.put(x, y, 0.28 * (1 - (d - 3.5) / 5.5) * (0.85 + 0.15 * sin(t / 90)))
    }
    b.shade(flame, 0.8, over = true)
    b.tint(Ink.YELLOW) { x, y -> flame[x, y] && flame[x - 1, y] && flame[x + 1, y] && flame[x, y - 1] } // its heart is lighter than its edge
    b.set(12, 12, 0.35); b.set(12, 11, 0.5) // the dark core at the wick
}

// --- name: a name tag; a pen signs it with a flourish -----------------------------------------------------------------------

private fun nameTag(b: Buf, t: Double) {
    val s = pop(t)
    val h = rnd(6 * s)
    val tag = Mask().rect(2, 12 - h, 22, 12 + h).cut(Mask().cells(2, 12 - h, 22, 12 - h, 2, 12 + h, 22, 12 + h))
    val band = Mask().rect(2, 12 - h, 22, 9).cut(Mask().cells(2, 12 - h, 22, 12 - h))
    val holes = Mask()
    if (t >= 140) {
        // the band's word: dark marks across it
        for (x in intArrayOf(5, 6, 8, 10, 11, 13, 15, 16, 18)) holes[x, 8] = true
        // the signature written so far: a wavy dark line, left to right
        val q = clamp((t - 350) / 800, 0.0, 1.0)
        val end = 4 + rnd(q * 16)
        for (x in 4..end) holes[x, 14 + rnd(1.2 * sin(x * 0.9))] = true
    }
    tag.cut(holes)
    b.shade(tag, 0.6, holes)
    if (t >= 140) b.ink(Ink.BLUE) { b.shade(band.cut(holes), 0.9, holes, over = true) }
    if (t < 350 || t > 1300) return
    // the pen, at the end of the line
    val q = clamp((t - 350) / 800, 0.0, 1.0)
    val px = 4 + rnd(q * 16)
    val py = 14 + rnd(1.2 * sin(px * 0.9))
    b.ink(Ink.RED) { b.shade(Mask().seg(px + 1.0, py - 1.0, px + 5.0, py - 7.0, 1.6), 0.95, over = true) }
}

// --- voice: a microphone; the voice goes out of it in rings, left and right --------------------------------------------------

private fun mic(b: Buf, t: Double) {
    val s = pop(t)
    val head = Mask().circle(12.0, 7.5, 4.6 * s)
    val grille = Mask()
    if (t >= 140) for (y in 4..11) for (x in 8..16) if ((x + y) % 2 == 0 && head[x, y] && hypot(x - 12.0, y - 7.5) < 3.4) grille[x, y] = true
    head.cut(grille)
    b.ink(Ink.SILVER) { b.shade(head, 0.75, grille) }
    if (t < 140) return
    val handle = Mask().poly(9.5, 12.0, 14.5, 12.0, 13.5, 22.0, 10.5, 22.0)
    b.shade(handle, 0.45, over = true)
    b.ink(Ink.LIME) { b.set(12, 15, 0.95) } // the switch
    b.pen = Ink.CYAN
    // the voice: arcs going out on both sides, one after another
    for (k in 0..2) {
        val r = 6.0 + ((t / 70 + k * 6) % 18) / 3.0
        val v = 0.8 * (1 - (r - 6) / 6.5)
        if (v <= 0) continue
        Grid.each { x, y ->
            val d = hypot(x - 12.0, y - 7.5)
            if (abs(d - r) < 0.5 && abs(y - 7.5) < r * 0.55) b.put(x, y, v)
        }
    }
}

// --- window: curtains part on a night window: a moon and a star outside -------------------------------------------------------

private fun window(b: Buf, t: Double) {
    val frame = Mask().rect(4, 3, 20, 21).cut(Mask().rect(5, 4, 19, 20)).add(Mask().rect(12, 4, 12, 20)).add(Mask().rect(5, 12, 19, 12))
    frame.add(Mask().rect(3, 21, 21, 22)) // the sill
    b.ink(Ink.BROWN) { b.shade(frame, 0.55) }
    if (t < 140) return
    b.pen = Ink.YELLOW
    // outside: a moon and stars
    Grid.each { x, y -> if (y in 5..10 && x in 6..11 && hypot(x - 8.5, y - 7.5) <= 2.9 && hypot(x - 10.0, y - 6.5) > 2.3) b.put(x, y, 0.85) }
    if ((t / 300).toInt() % 2 == 0) b.put(16, 6, 0.95) else { b.put(16, 6, 0.5); b.put(17, 15, 0.8) }
    b.put(8, 16, 0.45)
    b.pen = Ink.ROSE
    // the curtains: closed, then drawn aside to both edges
    val open = clamp((t - 300) / 450, 0.0, 1.0)
    val w = rnd(7.5 * (1 - open)) + 2
    for ((x0, dir) in listOf(5 to 1, 19 to -1)) {
        val c = Mask()
        for (k in 0 until w) for (y in 4..20) c[x0 + dir * k, y] = true
        val folds = Mask()
        for (k in 1 until w step 2) for (y in 5..19 step 1) if ((y + k) % 4 == 0) folds[x0 + dir * k, y] = true
        c.cut(folds)
        b.shade(c, 0.4, folds, over = true)
    }
}

// --- room: a room seen from the door; a lamp swings from the ceiling and comes on, light falls on the floor -------------------

private fun room(b: Buf, t: Double) {
    val on = t > 650
    val lit = if (on) min(1.0, (t - 650) / 250) else 0.0
    // the walls: the back wall and its edges running out to us
    val back = Mask().rect(7, 8, 17, 17).cut(Mask().rect(8, 9, 16, 16))
    for ((x0, y0, x1, y1) in listOf(listOf(7.0, 8.0, 1.0, 2.0), listOf(17.0, 8.0, 23.0, 2.0), listOf(7.0, 17.0, 1.0, 23.0), listOf(17.0, 17.0, 23.0, 23.0)))
        back.add(Mask().seg(x0, y0, x1, y1, 1.0))
    b.ink(Ink.INDIGO) { b.shade(back, 0.3 + 0.2 * lit) }
    // a picture on the back wall
    b.ink(Ink.GREEN) { for (x in 11..13) for (y in 11..12) b.put(x, y, 0.25 + 0.4 * lit) }
    // the lamp: a cord from the ceiling and a shade, swinging
    val sw = if (t < 140) 0.0 else 2.5 * sin((t - 140) / 220) * (1 - min(0.8, t / 1700))
    val lx = 12 + sw
    b.ink(Ink.SILVER) { b.soft(12.0, 0.0, lx, 4.0, 0.45) }
    val shadeM = Mask().poly(lx - 1.5, 3.5, lx + 1.5, 3.5, lx + 4.0, 7.5, lx - 4.0, 7.5)
    b.shade(shadeM, 0.6 + 0.3 * lit, over = true)
    if (on) {
        b.pen = Ink.YELLOW
        b.set(rnd(lx), 8, 1.0)
        // the light on the floor
        Grid.each { x, y -> if (y >= 9 && abs(x - lx) <= (y - 5) * 0.55 && !back[x, y]) b.put(x, y, (if (y >= 18) 0.4 else 0.12) * lit) }
    }
}

// --- wound: a scratch, three cuts across; a plaster flies in and sticks over them, pressed down at its ends -----------------------

private fun plaster(b: Buf, t: Double) {
    // the scratch, until the plaster covers it
    if (t < 900) for (k in 0..2) {
        val v = if (t < 140) 0.5 else 0.9
        b.ink(Ink.RED) { for (i in 0..5) b.put(8 + k * 3 + i / 2, 8 + i + k, v) }
    }
    if (t < 450) return
    // the plaster comes in from the upper right, along its own line
    val come = min(1.0, (t - 450) / 220)
    val off = 9 * (1 - come)
    val c = 12 + off
    val cy = 12 - off
    val strip = Mask().seg(c - 7.0, cy + 7.0, c + 7.0, cy - 7.0, 6.2)
    val pad = Mask().fill { x, y -> abs((x - c) + (y - cy)) <= 2.6 && abs((x - c) - (y - cy)) <= 5.0 }
    val holes = Mask()
    for ((dx, dy) in listOf(-6 to 5, -5 to 6, -4 to 5, -5 to 4, 5 to -6, 6 to -5, 4 to -5, 5 to -4)) holes[rnd(c) + dx, rnd(cy) + dy] = true
    strip.cut(holes)
    b.shade(strip, 0.42, holes, over = true)
    // the pad in the middle, with a dark line round it
    Grid.each { x, y -> if (strip[x, y] && !pad[x, y] && (pad[x + 1, y] || pad[x - 1, y] || pad[x, y + 1] || pad[x, y - 1])) b.set(x, y, 0.15) }
    b.ink(Ink.CREAM) { b.shade(pad.cut(Mask().fill { x, y -> !strip[x, y] }), 0.95, over = true) }
    // pressed down: a sparkle at one end, then the other
    b.pen = Ink.WHITE
    if (t in 800.0..1050.0) b.plus(6, 18, 0.85)
    if (t in 1050.0..1300.0) b.plus(18, 6, 0.85)
}

// --- steps: footprints walk up the disc, left, right, one at a time; the oldest fade ------------------------------------------

private val FOOT = listOf(
    "..##",
    ".###",
    "####",
    "####",
    ".##.",
    "....",
    ".##.",
    ".##.",
)

private fun footprints(b: Buf, t: Double) {
    val prints = listOf(Triple(7, 16, false), Triple(13, 11, true), Triple(7, 6, false), Triple(13, 1, true))
    for ((i, p) in prints.withIndex()) {
        val (x, y, right) = p
        val at = i * 300.0
        if (t < at) continue
        val age = t - at
        val v = if (age < 70) 1.0 else if (t < 1200) 0.75 else max(0.2, 0.75 - (t - 1200 - i * 100) / 500)
        val rows = if (right) FOOT.map { it.reversed() } else FOOT // the big toe on the inside
        b.shade(rowsMask(rows, x, y), v)
    }
}

// --- movie: a clapperboard opens and claps shut with a flash; again at the end ----------------------------------------------

private fun clapper(b: Buf, t: Double) {
    val s = pop(t)
    val board = Mask().rect(3, 11, 21, 11 + rnd(10 * s))
    val lines = Mask()
    if (t >= 140) for (y in intArrayOf(14, 17, 19)) for (x in 6..18) if (x != 12 || y == 14) lines[x, y] = true
    board.cut(lines)
    b.shade(board, 0.5, lines)
    if (t < 140) return
    // the stick: hinged at the left, open, then shut on the clap
    val clap = t in 700.0..760.0 || t in 1350.0..1410.0
    val open = when {
        t < 450 -> (t - 140) / 310
        t < 700 -> 1 - (t - 450) / 250
        t < 1100 -> (t - 760) / 340
        t < 1350 -> 1 - (t - 1100) / 250
        else -> 0.0
    }.coerceIn(0.0, 1.0)
    val a = -0.55 * open
    val hx = 3.0
    val hy = 9.5
    val stick = Mask()
    val stripes = Mask()
    for (u in 0..18) for (v in -1..1) {
        val x = rnd(hx + u * cos(a) - v * sin(a))
        val y = rnd(hy + u * sin(a) + v * cos(a))
        stick[x, y] = true
        if ((u + v + 40) % 4 < 2) stripes[x, y] = true
    }
    stick.cut(stripes)
    b.ink(Ink.WHITE) { b.shade(stick, 0.85, over = true) }
    // the band on top of the board, striped the other way
    for (x in 3..21) b.set(x, 11, if ((x + 1) % 4 < 2) 0.15 else 0.8)
    if (clap) {
        b.ink(Ink.YELLOW) { for ((x, y) in listOf(22 to 7, 23 to 10, 21 to 4, 1 to 6)) b.put(x, y, 0.95) }
        for (i in b.a.indices) if (b.a[i] > 0) b.a[i] = min(1f, b.a[i] + 0.15f)
    }
}

// --- past: an old polaroid; the picture comes through slowly: two people holding hands, a heart over them -------------------------

private fun polaroid(b: Buf, t: Double) {
    val s = pop(t)
    val frame = Mask().rect(5, 3, 19, rnd(3 + 19 * s)).cut(Mask().rect(7, 5, 17, 15))
    b.shade(frame, 0.75)
    if (t < 140) return
    val q = clamp((t - 250) / 900, 0.0, 1.0)
    b.ink(Ink.AMBER) { for (y in 5..15) for (x in 7..17) b.set(x, y, 0.04 + 0.06 * q) } // the photo, dark at first
    val v = 0.1 + 0.8 * q
    for (cx in intArrayOf(9, 14)) {
        val fig = Mask().rect(cx, 7, cx + 1, 8) // the head
            .add(Mask().rect(cx - 1, 9, cx + 2, 12)) // the body
            .add(Mask().cells(cx - 1, 13, cx - 1, 14, cx + 2, 13, cx + 2, 14)) // the legs
        for (i in fig.m.indices) if (fig.m[i]) b.ink(if (i / Grid.N <= 8) Ink.SKIN else if (cx == 9) Ink.BLUE else Ink.PINK) { b.set(i % Grid.N, i / Grid.N, v * (if (i / Grid.N <= 8) 1.0 else 0.8)) }
    }
    b.ink(Ink.SKIN) { b.set(12, 10, v * 0.8); b.set(13, 10, v * 0.8) } // the hands, held
    if (q > 0.6) b.ink(Ink.RED) { b.set(11, 5, v); b.set(13, 5, v); b.set(11, 6, v * 0.9); b.set(12, 6, v * 0.9); b.set(13, 6, v * 0.9); b.set(12, 7, v * 0.8) } // a little heart
    b.ink(Ink.BLUE) { for (x in 8..16) if (x != 11) b.set(x, 18, 0.3) } // a line written at the bottom
}

// --- colours: a rainbow arcs over from cloud to cloud, band after band, a shine running along it ---------------------------------

/** The colours of the bands, two a band, from the outer edge in. */
private val BOW = intArrayOf(Ink.RED, Ink.ORANGE, Ink.YELLOW, Ink.GREEN, Ink.CYAN, Ink.VIOLET)

private fun rainbow(b: Buf, t: Double) {
    val q = clamp((t - 100) / 650, 0.0, 1.0)
    val bands = listOf(10.8 to 0.95, 8.9 to 0.65, 7.0 to 0.4)
    for ((k, rv) in bands.withIndex()) {
        val (r, v) = rv
        Grid.each { x, y ->
            val d = hypot(x - 12.0, y - 17.0)
            val a = atan2(17.0 - y, x - 12.0)
            val shine = if (t > 900 && abs(a - (PI - ((t - 900) / 600 % 1) * PI)) < 0.25) 0.25 else 0.0
            if (q > 0.08 && y <= 17 && abs(d - r) <= 0.75 && a >= PI * (1 - q) - 0.01) b.ink(if (d > r) BOW[k * 2] else BOW[k * 2 + 1]) { b.put(x, y, v + shine) }
        }
    }
    // the clouds the ends stand on
    if (t >= 140) for (cx in listOf(3.5, 20.5)) {
        val cloud = Mask().circle(cx, 17.0, 2.6).add(Mask().circle(cx - 2.2, 18.6, 1.9)).add(Mask().circle(cx + 2.2, 18.6, 1.9)).cut(Mask().rect(0, 21, 24, 24))
        b.ink(Ink.WHITE) { b.shade(cloud, 0.6, over = true) }
    }
}

// --- autumn: a branch at the top lets its leaves go; they rock down and settle in a heap ------------------------------------

private val LEAVES = intArrayOf(Ink.ORANGE, Ink.YELLOW, Ink.RED)

/** A leaf at [cx], [cy] turned by [a]: an oval with a dark midrib and a stem. */
private fun leaf(b: Buf, cx: Double, cy: Double, a: Double, v: Double) {
    val c = cos(a)
    val sn = sin(a)
    val m = Mask()
    val rib = Mask()
    Grid.each { x, y ->
        val u = (x - cx) * c + (y - cy) * sn
        val w = -(x - cx) * sn + (y - cy) * c
        if ((u / 3.4) * (u / 3.4) + (w / 2.0) * (w / 2.0) <= 1) m[x, y] = true
        if (u in 3.4..4.6 && abs(w) < 0.55) m[x, y] = true // the stem
        if (abs(w) < 0.5 && u in -2.2..1.6) rib[x, y] = true
    }
    m.cut(rib)
    b.shade(m, v, rib, over = true)
}

private fun leaves(b: Buf, t: Double) {
    // the branch across the top
    b.ink(Ink.BROWN) { b.shade(Mask().seg(3.0, 2.5, 21.0, 4.0, 1.6), 0.4) }
    // the heap that grows on the ground
    val heap = clamp(t / 1700, 0.0, 1.0)
    val pile = Mask().ellipse(12.0, 24.0, 4.0 + 6 * heap, 1.5 + 2 * heap)
    b.shade(pile, 0.45)
    for (y in 18 until Grid.N) for (x in 0 until Grid.N) if (pile[x, y]) b.c[y * Grid.N + x] = LEAVES[flr(hash(x / 2 * 7 + y * 13) * 3)]
    for ((i, start) in listOf(0.0, 380.0, 760.0).withIndex()) {
        if (t < start) continue
        val q = min(1.0, (t - start) / 1000)
        val x = 7.0 + i * 5 + 3 * sin(q * PI * 2.2)
        val y = 6.0 + q * 14
        b.ink(LEAVES[i]) { leaf(b, x, y, PI / 4 + 0.7 * sin(q * PI * 4.4), 0.8 - i * 0.1) }
    }
}
