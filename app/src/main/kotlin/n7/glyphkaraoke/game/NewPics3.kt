package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * The love pictures (15.12.2026, the owner: "about love there should be many different ones"): the words that all brought the
 * heart get their own: поцелуй (a heart-shaped kiss print), обними (a hug), кольцо, свадьба (a ring), скучаю (a heart
 * thinking of someone), детка, baby (a face with heart eyes), мама (a mother and her child), чувства (a heart lit in a chest).
 * The heart keeps любовь, сердце, love, heart. Drawn as BigPics.kt: crisp, lit with [shade], a little story in 1.7 s.
 * Their words come before the prototype's table ([OWN_FIRST_RULES]): it gives them all to the heart.
 */

private val HEART3S = listOf("#.#", "###", ".#.")
private val HEART5S = listOf(".#.#.", "#####", "#####", ".###.", "..#..")

private fun heartM(cx: Double, cy: Double, s: Double) = Mask().fill { x, y ->
    val px = (x - cx) / s
    val py = -(y - cy) / s
    (px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0
}

/** Draws [draw] moved by [dx], [dy] cells. */
private fun Buf.moved(dx: Int, dy: Int, draw: (Buf) -> Unit) {
    val tmp = Buf(pen)
    draw(tmp)
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) {
        val v = tmp.a[y * Grid.N + x]
        if (v > 0f) ink(tmp.c[y * Grid.N + x]) { set(x + dx, y + dy, v.toDouble()) }
    }
}

/** Darkens the cells round [m] (a thing in front of another gets an edge). */
private fun Buf.edge(m: Mask) {
    Grid.each { x, y -> if (!m[x, y] && (m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1])) set(x, y, 0.0) }
}

// ---------- small, round the word

internal fun decoNew3(pic: Pic, b: Buf, t: Double) {
    when (pic) {
        Pic.KISS -> { // heart-shaped kiss prints stamped over the word, one after another, a flash on each
            val q = t % 1800
            for ((i, xy) in listOf(5 to 3, 10 to 2, 15 to 3).withIndex()) {
                val (x, y) = xy
                val at = i * 320.0
                if (q < at) continue
                val v = if (q - at < 90) 1.0 else if (q > 1500) 0.6 * (1800 - q) / 300 else 0.6
                b.sprite(HEART5S, x, y, v)
                b.put(x + 1, y + 2, v * 0.3); b.put(x + 3, y + 2, v * 0.3) // the line where the lips met
            }
        }
        Pic.HUG -> { // two little ones above the word come together and hug, a heart pops over them
            val q = (t % 1800) / 1800
            val close = rnd(clamp(q * 3, 0.0, 1.0) * 2)
            val hug = q > 0.36 && q < 0.92
            for ((x0, s) in listOf(8 to 1, 16 to -1)) {
                val x = x0 + s * close + (if (hug) s else 0)
                b.pen = if (s > 0) Ink.CYAN else Ink.AMBER
                b.put(x, 4, 0.9)
                for (dx in -1..1) for (y in 6..7) b.put(x + dx, y, 0.55)
            }
            if (hug) b.ink(Ink.RED) { b.sprite(HEART3S, 11, 0, if (q < 0.45) 1.0 else 0.7) }
        }
        Pic.RING -> { // a ring above the word, its stone glinting
            for ((x, y) in listOf(11 to 3, 13 to 3, 10 to 4, 14 to 4, 10 to 5, 14 to 5, 11 to 6, 12 to 6, 13 to 6)) b.put(x, y, 0.55)
            b.pen = Ink.ICE
            b.put(12, 2, 0.95); b.put(11, 2, 0.6); b.put(13, 2, 0.6); b.put(12, 1, 0.7)
            val k = floor(t / 450).toInt() % 3
            if (k == 0) b.plus(12, 1, 1.0)
        }
        Pic.MISS -> { // a heart on each side above the word, far apart; a spark goes from one to the other and lights it
            val q = (t % 1800) / 1800
            b.sprite(HEART5S, 4, 3, 0.75)
            val arrived = q > 0.7
            b.sprite(HEART5S, 16, 3, if (arrived) (if (q < 0.78) 1.0 else 0.75) else 0.3)
            if (!arrived && q > 0.1) b.ink(Ink.YELLOW) { b.dot(9.0 + (q - 0.1) / 0.6 * 6.0, 4.0 - 2.0 * sin((q - 0.1) / 0.6 * PI), 0.9) }
        }
        Pic.BABY -> { // heart eyes over the word, beating by turns, and a little smile
            val k = floor(t / 300).toInt() % 2
            b.pen = Ink.RED
            b.sprite(HEART5S, 4, 2, if (k == 0) 0.95 else 0.55)
            b.sprite(HEART5S, 16, 2, if (k == 1) 0.95 else 0.55)
            b.pen = Ink.SKIN
            b.put(10, 6, 0.6); b.put(11, 7, 0.6); b.put(12, 7, 0.6); b.put(13, 7, 0.6); b.put(14, 6, 0.6)
        }
        Pic.MOM -> { // a mother and her little one under the word, hand in hand; the little one hops
            val hop = if ((t % 900) in 300.0..450.0) 1 else 0
            b.pen = Ink.SKIN
            b.put(8, 17, 0.9)
            b.ink(Ink.ROSE) { for (y in 18..22) for (x in 8 - (y - 18) / 2..8 + (y - 18) / 2) b.put(x, y, 0.55) }
            b.put(10, 19, 0.5); b.put(11, 20, 0.5); b.put(12, 20, 0.5)
            b.put(14, 19 - hop, 0.9)
            b.pen = Ink.CYAN
            for (y in 20..21) for (x in 13..15) b.put(x, y - hop, 0.55)
            b.put(13, 22 - hop, 0.45); b.put(15, 22 - hop, 0.45)
        }
        Pic.FEEL -> { // a heart over the word beats, its waves go out both ways
            val beat = (t % 800) < 120
            b.sprite(HEART5S, 10, 1, if (beat) 1.0 else 0.7)
            for (k in 0..1) {
                val r = 4 + ((t / 90 + k * 5) % 10)
                val v = 0.7 * (1 - (r - 4) / 10)
                for (s in intArrayOf(-1, 1)) {
                    val x = rnd(12 + s * r)
                    b.ink(Ink.PINK) { b.put(x, 3, v); b.put(x - s, 2, v * 0.6); b.put(x - s, 4, v * 0.6) }
                }
            }
        }
        else -> {}
    }
}

// ---------- big, on the whole matrix

internal fun bigPic7(pic: Pic, b: Buf, t: Double): Boolean {
    when (pic) {
        Pic.KISS -> kiss(b, t)
        Pic.HUG -> hug(b, t)
        Pic.RING -> ring(b, t)
        Pic.MISS -> miss(b, t)
        Pic.BABY -> b.moved(0, -1) { baby(it, t) } // drawn a cell low
        Pic.MOM -> mom(b, t)
        Pic.FEEL -> feel(b, t)
        else -> return false
    }
    return true
}

// --- kiss: lips come close, press with a smack and leave a print shaped like a heart, cut by the line where they met ---------------------------------

/** Lips at [cx], [cy]: the upper one [hu] tall with the dip of its bow, the lower one [hl], [hw] half wide. */
private fun lipsM(cx: Double, cy: Int, hw: Double, hu: Double, hl: Double) = Mask().fill { x, y ->
    val u = (x - cx) / hw
    if (abs(u) >= 1) return@fill false
    val top = cy - hu * (1 - u * u).pow(0.6) + hu * 0.4 * exp(-(u * 5) * (u * 5))
    val bottom = cy + 1 + hl * (1 - u * u).pow(0.7)
    y >= rnd(top) && y <= rnd(bottom)
}

private fun kiss(b: Buf, t: Double) {
    if (t < 620) {
        // coming closer, a step at a time, then pressed with a smack
        val s = when { t < 70 -> 0.45; t < 140 -> 0.6; t < 260 -> 0.75; t < 380 -> 0.9; t < 500 -> 1.05; else -> 1.25 }
        val lips = lipsM(12.0, 12, 5.0 * s, 3.4 * s, 3.8 * s)
        val holes = Mask()
        if (t >= 140) for (x in 0 until Grid.N) if (abs(x - 12) < 5.0 * s - 1.2) holes[x, 12] = true
        lips.cut(holes)
        b.shade(lips, if (t >= 500) 0.85 else 0.6, holes)
        if (t >= 140) { b.ink(Ink.WHITE) { b.set(9, 13 + rnd(2 * s), 0.95) } } // the gloss on the lower lip
        return
    }
    // the print: a heart, the line where the lips met across it, fine lines of the lips in it
    val beat = t in 1150.0..1270.0
    val heart = heartM(12.0, 12.6, if (beat) 7.3 else 6.8)
    val holes = Mask()
    for (x in 0 until Grid.N) holes[x, 12 + (if (abs(x - 12) <= 1) 1 else 0)] = true
    heart.cut(holes)
    b.shade(heart, if (t < 700) 0.95 else 0.62, holes)
    if (t >= 800) b.ink(Ink.WHITE) { b.set(6, 8, 1.0); b.set(7, 7, 0.85) } // the gloss
}

// --- hug: two come up to each other and lean in, cheek to cheek, a hand on each other's back; they squeeze, a heart lights
// up between them ------------------------------------------------------------------------------------------------------------

/** An oval at [cx], [cy], [rx] by [ry], leaning by [a] (radians, + to the left at the top). */
private fun leaning(cx: Double, cy: Double, rx: Double, ry: Double, a: Double) = Mask().fill { x, y ->
    val c = cos(a)
    val sn = sin(a)
    val u = (x - cx) * c - (y - cy) * sn
    val w = (x - cx) * sn + (y - cy) * c
    (u / rx) * (u / rx) + (w / ry) * (w / ry) <= 1
}

private fun hug(b: Buf, t: Double) {
    val come = when { t < 90 -> 0.0; t < 180 -> 0.4; t < 270 -> 0.7; t < 360 -> 0.9; else -> 1.0 }
    val lean = when { t < 400 -> 0.0; t < 470 -> 0.2; t < 540 -> 0.38; else -> 0.5 }
    val held = t >= 540
    val squeeze = held && t > 700 && ((t - 700) / 230).toInt() % 2 == 0 && t < 1390
    // the left one dim, the right one bright: each one's hand keeps its own light on the other's back
    for ((side, v) in listOf(-1 to 0.42, 1 to 0.66)) {
        val away = 9 * (1 - come)
        val bx = 12 + side * (5.2 + away * 0.9 + lean * 1.6 + (if (squeeze) -0.4 else 0.0))
        val body = leaning(bx, 17.0, 3.1, 6.8, side * lean)
        // the head over the top of the leaning body: cheek to cheek in the hug
        val top = 10.4
        val hx = bx - side * (17.0 - top) * sin(lean) - side * 0.2
        val head = Mask().circle(hx, 7.2 + 1.5 * lean, 2.9)
        val m = Mask().add(body).add(head)
        val eye = if (held) Mask().cells(rnd(hx - side * 1.2), rnd(7.6 + 1.5 * lean), rnd(hx - side * 1.2) - side, rnd(7.6 + 1.5 * lean))
            else Mask().cells(rnd(hx - side * 1.2), 7, rnd(hx - side * 1.2), 8)
        m.cut(eye)
        if (side == 1) b.edge(m)
        b.ink(if (side < 0) Ink.CYAN else Ink.AMBER) { b.shade(m, v, eye, over = true) }
    }
    if (held) for ((side, v) in listOf(-1 to 0.55, 1 to 0.85)) {
        // its arm over the other one's shoulder, the hand on its back
        val hx = 12.0 - side * 5.6
        val arm = Mask().seg(12.0 + side * 1.5, 13.5, hx, 12.0, 1.6).add(Mask().circle(hx, 12.0, 1.5))
        b.edge(arm)
        b.ink(if (side < 0) Ink.CYAN else Ink.AMBER) { b.shade(arm, v, over = true) }
    }
    // a heart lights up in the space between them
    if (t >= 760) {
        val s = when { t < 820 -> 1.3; t < 890 -> 2.4; t < 1150 -> 2.0; t < 1230 -> 2.4; else -> 2.0 }
        b.shade(heartM(12.0, 18.3, s), 0.95)
    }
}

// --- ring: a ring with a stone turns round; the stone flashes ----------------------------------------------------------------

private fun ring(b: Buf, t: Double) {
    val s = pop(t)
    val a = if (t < 300) 0.0 else min(PI, (t - 300) / 900 * PI)
    val c = max(0.25, abs(cos(a)))
    val cy = 15.0
    val r = 7.0 * s
    val w = 2.2
    val band = Mask().ellipse(12.0, cy, r * c + 1.1 * (1 - c), r).cut(Mask().ellipse(12.0, cy, max(0.1, (r - w) * c), r - w))
    b.shade(band, 0.55)
    if (t < 140) return
    // the stone in its claws on top
    val top = rnd(cy - r) - 5
    val stone = Mask()
    val rows = listOf(".#####.", "#######", ".#####.", "..###..", "...#...")
    for ((dy, row) in rows.withIndex()) for ((dx, ch) in row.withIndex()) if (ch == '#') stone[9 + dx, top + 1 + dy] = true
    b.pen = Ink.ICE
    b.edge(stone)
    b.shade(stone, 0.75, over = true)
    for (x in 10..14) b.set(x, top + 2, 1.0) // the girdle
    b.set(11, top + 3, 0.95); b.set(12, top + 4, 0.6) // a facet
    b.ink(Ink.AMBER) { b.set(11, top + 6, 0.4); b.set(13, top + 6, 0.4) } // the claws
    // the flash
    for (at in doubleArrayOf(650.0, 1250.0)) if (t in at..at + 220) {
        val v = 1 - (t - at) / 220
        b.pen = Ink.WHITE
        b.set(14, top + 1, 1.0)
        b.plus(16, top, 0.4 + 0.6 * v)
    }
}

// --- miss: a heart sits and sighs, looking up; a thought rises from it with another heart in it -------------------------------

private fun miss(b: Buf, t: Double) {
    val s = pop(t)
    val sigh = if (t in 450.0..800.0) 1 else 0
    val heart = heartM(8.0, 16.6 + sigh, 4.9 * s)
    val holes = Mask()
    if (t >= 140) {
        val ey = 15 + sigh
        holes[7, ey] = true; holes[7, ey + 1] = true; holes[10, ey] = true; holes[10, ey + 1] = true // eyes, looking up to the right
        holes[7, ey + 4] = true; holes[8, ey + 3] = true; holes[9, ey + 3] = true; holes[10, ey + 4] = true // a small frown
    }
    heart.cut(holes)
    b.shade(heart, 0.6, holes)
    if (t < 140) return
    // the thought: a little bubble, a bigger one, then a cloud with a heart in it
    b.pen = Ink.SKY
    if (t >= 300) b.set(13, 11, 0.6)
    if (t >= 420) b.shade(Mask().rect(14, 9, 15, 10), 0.6, over = true)
    if (t >= 560) {
        val cloud = Mask().circle(18.0, 5.6, 3.6)
        val inside = Mask().circle(18.0, 5.6, 2.6)
        for (i in cloud.m.indices) if (cloud.m[i]) b.set(i % Grid.N, i / Grid.N, if (inside.m[i]) 0.08 else 0.45)
        val beat = t > 850 && ((t - 850) % 420) < 120
        b.pen = Ink.RED
        if (beat) b.sprite(HEART5S, 16, 3, 1.0) else b.sprite(HEART3S, 17, 4, 1.0)
    }
}

// --- baby: a sweet round face; its eyes turn to hearts and beat, its cheeks blush ---------------------------------------------

private val EYE_HEART = listOf(".#.#.", "#####", ".###.", "..#..")

private fun baby(b: Buf, t: Double) {
    val s = pop(t)
    val face = Mask().circle(12.0, 13.0, 9.2 * s)
    val holes = Mask()
    val hearts = t >= 450
    val beat = hearts && ((t - 450) % 500) < 120
    if (t >= 140) {
        if (!hearts) for (ex in intArrayOf(7, 16)) for (y in 10..12) for (x in ex - 1..ex) holes[x, y] = true
        for (x in 9..15) holes[x, 16] = true // a happy open mouth
        for (x in 10..14) holes[x, 17] = true
        for (x in 11..13) holes[x, 18] = true
    }
    face.cut(holes)
    b.ink(Ink.SKIN) { b.shade(face, 0.62, holes) }
    if (t < 140) return
    if (hearts) for (ex in intArrayOf(4, 15)) { // the eyes: bright hearts, bigger on each beat
        val rows = if (beat) HEART5S else EYE_HEART
        val m = Mask()
        for ((dy, row) in rows.withIndex()) for ((dx, ch) in row.withIndex()) if (ch == '#') m[ex + dx, (if (beat) 9 else 10) + dy] = true
        b.edge(m)
        b.ink(Ink.RED) { for (i in m.m.indices) if (m.m[i]) b.set(i % Grid.N, i / Grid.N, 1.0) }
    }
    if (!hearts) b.ink(Ink.WHITE) { b.set(6, 10, 0.95); b.set(15, 10, 0.95) } // a glint in each eye
    // the blush on the cheeks, coming up
    if (t >= 700) {
        val v = if (t < 850) 0.75 else 0.95
        for ((x, y) in listOf(5 to 15, 6 to 15, 18 to 15, 19 to 15)) b.set(x, y, v)
    }
}

// --- mom: a mother and her little one hand in hand; the little one hops, she leans to it, a heart over them ------------------

private fun mom(b: Buf, t: Double) {
    val s = pop(t)
    val up = rnd(4 * (1 - s).coerceAtLeast(0.0) * 2)
    val lean = if (t >= 900) 1 else 0
    val hop = if (t in 450.0..600.0 || t in 650.0..800.0) 1 else 0
    // the mother: long hair, a face turned to the child, a dress
    val face = Mask().circle(9.0 + lean, 5.5 + lean + up, 2.6)
    val hair = Mask().circle(8.0 + lean, 4.6 + lean + up, 3.3).add(Mask().rect(5, 6 + lean + up, 6, 11 + up)).cut(face.shift(1, 1))
    b.ink(Ink.BROWN) { b.shade(hair, 0.3) }
    val eye = Mask().cells(11 + lean, 5 + lean + up)
    face.cut(eye)
    b.edge(face)
    b.ink(Ink.SKIN) { b.shade(face, 0.7, eye, over = true) }
    val dress = Mask().poly(5.5, 9.5 + up, 10.5, 9.5 + up, 13.0, 20.5 + up, 3.0, 20.5 + up)
    dress.add(Mask().rect(6, 21 + up, 6, 22 + up)).add(Mask().rect(10, 21 + up, 10, 22 + up))
    b.shade(dress, 0.55, over = true)
    b.pen = Ink.SKIN
    b.tint(Ink.SKIN) { x, y -> y > 20 + up && dress[x, y] } // her legs
    // her arm down to the child's hand
    val hand = 14.5 to (16.0 - hop)
    b.shade(Mask().seg(10.5, 11.0 + up, hand.first, hand.second + up, 1.2), 0.75, over = true)
    if (t < 140) return
    // the child: smaller, looking up at her
    val cy = 12.5 - hop
    val head = Mask().circle(17.5, cy, 2.3)
    val ch = Mask().cells(16, rnd(cy) - 1, 16, rnd(cy) + 1)
    head.cut(ch)
    b.shade(head, 0.75, ch)
    val body = Mask().rect(16, rnd(cy) + 3, 19, rnd(cy) + 7).add(Mask().rect(16, rnd(cy) + 8, 16, rnd(cy) + 9)).add(Mask().rect(19, rnd(cy) + 8, 19, rnd(cy) + 9))
    b.ink(Ink.CYAN) { b.shade(body, 0.55) }
    b.shade(Mask().seg(16.0, cy + 4, hand.first, hand.second, 1.0), 0.75, over = true)
    // the heart, once she leans
    if (t >= 950) {
        val hs = if (t < 1010) 1.4 else if (t < 1080) 2.3 else 2.0
        b.ink(Ink.RED) { b.shade(heartM(14.0, 4.5, hs), 0.95) }
    }
}

// --- feel: someone with eyes shut; a heart in the chest lights up, beats, and its glow goes out through them ------------------

private fun feel(b: Buf, t: Double) {
    val s = pop(t)
    val head = Mask().circle(12.0, 5.5, 3.6 * s)
    val eyes = Mask()
    if (t >= 140) { eyes.cells(10, 6, 11, 6, 13, 6, 14, 6); eyes.cells(11, 8, 12, 8, 13, 8) } // eyes shut, a calm smile
    head.cut(eyes)
    b.ink(Ink.SKIN) { b.shade(head, 0.5, eyes) }
    val chest = Mask().ellipse(12.0, 22.0, 10.5 * s, 11.5 * s).cut(Mask().rect(0, 0, 24, 10))
    if (t >= 140) chest.add(Mask().rect(11, 9, 13, 10)) // the neck
    b.ink(Ink.SKY) { b.shade(chest, 0.3) }
    b.tint(Ink.SKIN) { x, y -> y <= 10 && chest[x, y] } // the neck
    if (t < 140) return
    // the heart in the chest, dim at first, then beating brighter
    val glow = clamp((t - 250) / 600, 0.0, 1.0)
    val beats = doubleArrayOf(600.0, 1000.0, 1400.0)
    var big = false
    for (bt in beats) if (t in bt..bt + 110) big = true
    val heart = heartM(12.0, 16.5, if (big) 3.9 else 3.4)
    b.edge(heart)
    b.shade(heart, 0.25 + 0.7 * glow, over = true)
    // a wave of light from each beat, through the chest
    b.pen = Ink.PINK
    for (bt in beats) {
        val age = (t - bt) / 380
        if (age < 0 || age >= 1) continue
        val r = 4.5 + age * 7
        Grid.each { x, y -> if (chest[x, y] && !heart[x, y] && abs(hypot(x - 12.0, y - 16.5) - r) < 0.6) b.set(x, y, 0.3 + 0.5 * (1 - age)) }
    }
}
