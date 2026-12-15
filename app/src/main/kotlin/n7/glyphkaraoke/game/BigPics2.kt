package n7.glyphkaraoke.game

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min

/*
 * Big pictures, second batch (14.12.2026): the characters. Same rules as BigPics.kt: crisp, lit with [shade], faces cut
 * as dark cells, one little story in 1.7 s.
 */

/** The second batch's pictures; false for any other. */
internal fun bigPic2(pic: Pic, b: Buf, t: Double): Boolean {
    when (pic) {
        Pic.CAT -> cat(b, t)
        Pic.DOG -> dog(b, t)
        Pic.GHOST -> ghost(b, t)
        Pic.SKULL -> skull(b, t)
        Pic.DEVIL -> devil(b, t)
        Pic.ANGEL -> angel(b, t)
        Pic.BROKEN -> broken(b, t)
        Pic.SAD -> sad(b, t)
        Pic.ALONE -> alone(b, t)
        Pic.LIPS -> lips(b, t)
        Pic.BFLY -> butterfly(b, t)
        Pic.EAR -> headphones(b, t)
        else -> return false
    }
    return true
}

/** Two pictures in turn every [ms]: true in the second. */
private fun every(t: Double, ms: Double) = floor(t / ms).toInt() % 2 == 1

// --- the cat: an ear twitches, it blinks, it meows ------------------------------------------------------------------------

private fun cat(b: Buf, t: Double) {
    if (t < 140) { b.shade(Mask().circle(12.0, 14.0, if (t < 70) 3.0 else 6.0), 0.6); return }
    val twitch = t in 450.0..620.0
    val head = Mask().ellipse(12.0, 14.5, 8.6, 7.0)
        .poly(4.0, 12.0, 5.5, 2.5, 11.0, 8.5)
        .add(if (twitch) Mask().poly(20.0, 12.0, 20.5, 5.0, 13.0, 8.5) else Mask().poly(20.0, 12.0, 18.5, 2.5, 13.0, 8.5))
    val holes = Mask()
    val blink = t in 900.0..1050.0
    if (blink) holes.cells(7, 14, 8, 15, 9, 15, 10, 14, 14, 14, 15, 15, 16, 15, 17, 14)
    else holes.rect(8, 12, 9, 14).rect(15, 12, 16, 14)
    holes.cells(11, 17, 12, 17, 13, 17, 12, 18) // the nose
    if (t >= 1200) holes.ellipse(12.0, 20.0, 1.6, 1.3) // meow
    else holes.cells(10, 19, 11, 20, 13, 20, 14, 19, 12, 19)
    head.cut(holes)
    b.shade(head, 0.6, holes)
    // pink inside the ears, a light muzzle, green eyes
    val inner = Mask().poly(5.6, 9.5, 6.2, 5.0, 9.0, 8.5)
        .add(if (twitch) Mask().poly(18.4, 10.0, 19.0, 6.8, 15.0, 8.6) else Mask().poly(18.4, 9.5, 17.8, 5.0, 15.0, 8.5))
    val muzzle = Mask().ellipse(12.0, 18.6, 3.6, 2.6)
    b.tint(Ink.PINK) { x, y -> inner[x, y] }
    b.tint(Ink.CREAM) { x, y -> muzzle[x, y] }
    // the catchlights and the whiskers
    if (!blink) b.ink(Ink.LIME) { b.put(8, 12, 0.85); b.put(15, 12, 0.85) }
    b.ink(Ink.CREAM) {
        for (s in intArrayOf(-1, 1)) {
            b.line(12 + s * 6, 17, 12 + s * 11, 16, 0.4)
            b.line(12 + s * 6, 19, 12 + s * 11, 20, 0.4)
        }
    }
}

// --- the dog: pants, barks with its ears up -------------------------------------------------------------------------------

private fun dog(b: Buf, t: Double) {
    val s = pop(t)
    val bark = t in 750.0..1000.0
    // the ears hang by the head, and prick up on the bark
    val ears = Mask().ellipse(12 - 7.2 * s, if (bark) 9.0 else 14.5, 2.0 * s, 5.6 * s).ellipse(12 + 7.2 * s, if (bark) 9.0 else 14.5, 2.0 * s, 5.6 * s)
    b.ink(0xC07038) { b.shade(ears, 0.42) }
    val head = Mask().circle(12.0, 12.0, 6.8 * s)
    val holes = Mask()
    if (t >= 140) {
        holes.rect(9, 9, 10, 10).rect(14, 9, 15, 10)
        if (bark) holes.ellipse(12.0, 17.0, 2.2, 1.4) else holes.cells(11, 17, 12, 17, 13, 17)
    }
    for (y in 0 until 25) for (x in 0 until 25) if (head[x, y]) b.set(x, y, 0.0) // the head in front of the ears
    head.cut(holes)
    b.shade(head, 0.58, holes)
    if (t < 140) return
    // the snout, lighter, with a dark nose that has a shine
    val snout = Mask().ellipse(12.0, 15.0, 3.8, 2.6).cut(holes)
    val nose = Mask().ellipse(12.0, 13.6, 1.7, 1.0)
    snout.cut(nose)
    b.ink(Ink.CREAM) { b.shade(snout, 0.78, nose, over = true) }
    b.ink(Ink.WHITE) { b.put(11, 13, 0.7); b.put(9, 9, 0.85); b.put(14, 9, 0.85) }
    // the tongue, panting
    if (!bark) b.ink(Ink.ROSE) { val y = if (every(t, 160.0)) 19 else 18; for (x in 11..13) for (yy in 18..y) b.set(x, yy, 0.9); b.set(12, y + 1, 0.9) }
}

// --- the ghost: floats, sways, says boo -----------------------------------------------------------------------------------

private fun ghost(b: Buf, t: Double) {
    val boo = t in 800.0..1250.0
    val r = (if (boo) 7.8 else 7.0) * pop(t)
    val dy = if (every(t, 320.0)) -1 else 0
    val dx = if (t < 300) 0 else if (every(t - 300, 420.0)) 1 else -1
    val cx = 12.0 + dx
    val cy = 11.0 + dy
    val body = Mask().circle(cx, cy, r).fill { x, y -> y >= cy && abs(x - cx) <= r && y <= cy + r + 1 }
    // the hem: scallops that run along
    val run = floor(t / 140).toInt()
    for (x in 0 until 25) if (abs(x - cx) <= r && (x + run) % 4 < 2) { body[x, (cy + r + 2).toInt()] = true }
    val holes = Mask()
    if (t >= 140) {
        holes.ellipse(cx - 3, cy - 0.5, 1.2, 1.8).ellipse(cx + 3, cy - 0.5, 1.2, 1.8)
        if (boo) holes.ellipse(cx, cy + 4.5, 1.8, 2.3) else holes.rect(cx.toInt(), (cy + 3.5).toInt(), cx.toInt() + 1, (cy + 4.5).toInt())
    }
    body.cut(holes)
    b.shade(body, 0.62, holes)
}

// --- the skull: the jaw chatters, the eyes light up -----------------------------------------------------------------------

private fun skull(b: Buf, t: Double) {
    val s = pop(t)
    val chatter = t in 450.0..1100.0 && every(t, 110.0)
    val head = Mask().circle(12.0, 10.5, 8.2 * s)
    val jaw = Mask().ellipse(12.0, 17.5, 5.2 * s, 3.2 * s).fill { x, y -> y in 16..20 && abs(x - 12) <= 4 }
    val holes = Mask()
    if (t >= 140) {
        holes.ellipse(8.5, 10.5, 2.2, 2.4).ellipse(15.5, 10.5, 2.2, 2.4)
        holes.cells(12, 13, 11, 14, 12, 14, 13, 14)
        for (x in intArrayOf(9, 11, 13, 15)) for (y in 17..19) holes[x, y] = true // between the teeth
    }
    val skull = head.add(if (chatter) jaw.shift(0, 1) else jaw)
    if (chatter) for (x in 7..17) { skull[x, 17] = false; holes[x, 17] = false } // the gap the jaw drops open
    skull.cut(holes)
    b.shade(skull, 0.6, holes)
    // the eyes light up deep in the sockets
    if (t >= 1100) b.ink(Ink.RED) { val v = if (every(t, 90.0)) 0.7 else 1.0; b.put(8, 11, v); b.put(15, 11, v) }
}

// --- the devil: horns grow, an angry grin, the eyes flash -----------------------------------------------------------------

private fun devil(b: Buf, t: Double) {
    val s = pop(t)
    val grow = clamp((t - 140) / 260, 0.0, 1.0)
    val tip = 9 - 7 * grow
    val horns = Mask().poly(5.5, 9.5, 3.0, tip, 9.5, 7.0).poly(18.5, 9.5, 21.0, tip, 14.5, 7.0)
    if (t >= 140) b.ink(Ink.CREAM) { b.shade(horns, 0.55) }
    val head = Mask().circle(12.0, 13.5, 7.6 * s)
    val holes = Mask()
    val flash = t in 950.0..1150.0
    if (t >= 140) {
        holes.cells(7, 10, 8, 10, 8, 11, 9, 11, 10, 12, 17, 10, 16, 10, 16, 11, 15, 11, 14, 12) // the brows, angry
        holes.rect(8, 12, 9, 13).rect(15, 12, 16, 13)
        holes.fill { x, y -> y >= 16 && hypot(x - 12.0, y - 13.0) in 4.0..5.2 } // the grin
    }
    head.cut(holes)
    for (y in 0 until 25) for (x in 0 until 25) if (head[x, y]) b.set(x, y, 0.0)
    b.shade(head, 0.6, holes)
    if (t >= 140) b.ink(Ink.WHITE) { b.put(9, 17, 0.8); b.put(15, 17, 0.8) } // the fangs in the grin
    if (flash) b.ink(Ink.YELLOW) { for ((x, y) in listOf(8 to 12, 9 to 12, 8 to 13, 9 to 13, 15 to 12, 16 to 12, 15 to 13, 16 to 13)) b.put(x, y, 1.0) }
}

// --- the angel: the halo bobs, the wings flap -----------------------------------------------------------------------------

private fun angel(b: Buf, t: Double) {
    val s = pop(t)
    val up = every(t, 200.0)
    if (t >= 140) {
        // feathered wings, raised and lowered: a fan of three feathers each side
        for (side in intArrayOf(-1, 1)) {
            fun x(v: Double) = 12 + side * v
            val wing = if (up) Mask().poly(x(6.0), 13.0, x(11.5), 5.0, x(12.5), 9.0, x(11.5), 13.0, x(7.0), 16.0)
            else Mask().poly(x(6.0), 13.0, x(11.5), 11.0, x(12.5), 15.0, x(11.0), 19.0, x(7.0), 17.0)
            val gaps = if (up) Mask().seg(x(7.0), 13.0, x(12.0), 8.0).seg(x(7.0), 14.0, x(11.5), 12.0)
            else Mask().seg(x(7.0), 14.0, x(12.0), 14.0).seg(x(7.0), 15.0, x(11.5), 17.5)
            wing.cut(gaps)
            b.shade(wing, 0.5, gaps)
        }
    }
    val face = Mask().circle(12.0, 14.5, 6.6 * s)
    val holes = Mask()
    if (t >= 140) holes.cells(8, 14, 9, 13, 10, 14, 14, 14, 15, 13, 16, 14, 10, 17, 11, 18, 12, 18, 13, 18, 14, 17)
    face.cut(holes)
    for (y in 0 until 25) for (x in 0 until 25) if (face[x, y] || face[x - 1, y] || face[x + 1, y]) b.set(x, y, 0.0)
    b.ink(Ink.SKIN) { b.shade(face, 0.6, holes) }
    if (t < 140) return
    // the halo: a bright ring that bobs a cell
    val hy = if (every(t, 300.0)) 4.0 else 5.0
    val halo = Mask().ellipse(12.0, hy, 5.4, 1.9).cut(Mask().ellipse(12.0, hy, 3.4, 0.7))
    for (y in 0 until 25) for (x in 0 until 25) if (halo[x, y]) b.ink(Ink.YELLOW) { b.put(x, y, if (y < hy) 1.0 else 0.75) }
}

// --- the broken heart: it cracks and falls apart --------------------------------------------------------------------------

private val CRACK = intArrayOf(12, 8, 11, 9, 11, 10, 12, 11, 13, 12, 13, 13, 12, 14, 11, 15, 11, 16, 12, 17, 12, 18, 12, 19, 12, 20)

private fun broken(b: Buf, t: Double) {
    val s = 7.0 * pop(t)
    val heart = Mask().fill { x, y ->
        val px = (x - 12) / s
        val py = -(y - 12.75) / s
        Math.pow(px * px + py * py - 1, 3.0) - px * px * py * py * py <= 0
    }
    val n = clamp((t - 200) / 35, 0.0, CRACK.size / 2.0).toInt()
    val crack = Mask()
    for (i in 0 until n) crack[CRACK[i * 2], CRACK[i * 2 + 1]] = true
    if (t < 800) {
        heart.cut(crack)
        b.shade(heart, 0.6, crack)
        return
    }
    // apart: each half to its side of the crack, the right one sagging
    fun crackX(y: Int): Int { for (i in 0 until CRACK.size / 2) if (CRACK[i * 2 + 1] == y) return CRACK[i * 2]; return 12 }
    val left = Mask().fill { x, y -> heart[x, y] && x < crackX(y) }
    val right = Mask().fill { x, y -> heart[x, y] && x > crackX(y) }
    b.shade(left.shift(-1, 0), 0.6)
    b.shade(right.shift(1, if (t > 950) 1 else 0), 0.55)
    // a splinter drops out of the crack
    val y = 13 + floor((t - 800) / 70).toInt()
    if (y <= 19) b.put(12, y, 0.7)
}

// --- sad: a tear runs down, the lip trembles ------------------------------------------------------------------------------

private fun sad(b: Buf, t: Double) {
    val face = Mask().circle(12.0, 12.0, 9.6 * pop(t))
    val holes = Mask()
    val shake = if (t > 1250 && every(t, 90.0)) 1 else 0
    if (t >= 140) {
        holes.cells(7, 6, 8, 6, 9, 5, 10, 5, 14, 5, 15, 5, 16, 6, 17, 6) // brows, up in the middle
        holes.rect(8, 8, 9, 10).rect(15, 8, 16, 10)
        holes.fill { x, y -> y in 15..17 && hypot(x - 12.0, y - 21.0 - shake) in 5.0..6.2 }
    }
    face.cut(holes)
    b.shade(face, 0.5, holes)
    // the tear wells up under the eye and runs down the cheek
    if (t >= 450) b.ink(Ink.ICE) {
        val y = min(19, 11 + floor((t - 450) / 90).toInt())
        b.set(16, y, 1.0); b.set(16, y - 1, 0.6)
        if (t > 450 + 90 * 9) { val fy = 20 + floor((t - 1260) / 60).toInt(); if (fy < 25) b.set(16, fy, 0.9) }
    }
}

// --- alone: a figure under a street lamp that flickers --------------------------------------------------------------------

private fun alone(b: Buf, t: Double) {
    val on = !(t in 500.0..560.0 || t in 620.0..660.0)
    // the light falling from the lamp
    if (on && t >= 140) for (y in 6..21) { val hw = (y - 6) * 0.45; for (x in rnd(12 - hw)..rnd(12 + hw)) b.ink(Ink.YELLOW) { b.put(x, y, 0.12) } }
    // the lamp: post, arm, head
    val lamp = Mask().rect(7, 4, 7, 21).rect(7, 3, 12, 3).rect(11, 4, 13, 5)
    b.ink(Ink.SILVER) { b.shade(lamp, 0.45) }
    if (on) b.ink(Ink.YELLOW) { b.put(11, 5, 1.0); b.put(12, 5, 1.0); b.put(13, 5, 1.0) }
    for (x in 4..20) b.put(x, 22, 0.2)
    if (t < 140) return
    // the figure, its head dropping as it looks down
    val down = if (t >= 900) 1 else 0
    val fig = Mask().circle(15.0, 13.0 + down, 1.4).rect(14, 15, 16, 19).cells(14, 20, 14, 21, 16, 20, 16, 21)
    b.ink(Ink.SKY) { b.shade(fig, 0.7) }
    b.tint(Ink.SKIN) { x, y -> fig[x, y] && y <= 14 }
}

// --- the lips: they pucker, a kiss flies up -------------------------------------------------------------------------------

private val KISS_HEART = listOf(".#.#.", "#####", "#####", ".###.", "..#..")

private fun lips(b: Buf, t: Double) {
    val s = pop(t)
    val pucker = t in 600.0..950.0
    // full lips: the upper one with its bow dipping in the middle, the lower one fuller; a dark line where they meet
    val half = (if (pucker) 4.2 else 8.6) * s
    val mouthY = 16
    val lips = Mask().fill { x, y ->
        val u = (x - 12) / half
        if (abs(u) >= 1) return@fill false
        val top = mouthY - 3.6 * s * (1 - u * u).pow(0.6) + (if (pucker) 0.0 else 1.3 * exp(-(u * 7) * (u * 7)))
        val bottom = mouthY + 1 + 3.8 * s * (1 - u * u).pow(0.7)
        y >= rnd(top) && y <= rnd(bottom)
    }
    val holes = Mask()
    if (t >= 140) {
        if (pucker) holes.circle(12.0, mouthY.toDouble(), 0.8)
        else for (x in 0 until 25) if (abs(x - 12) < half - 1.5) holes[x, mouthY] = true
    }
    lips.cut(holes)
    b.shade(lips, 0.6, holes)
    if (t >= 140 && !pucker) b.ink(Ink.WHITE) { b.put(8, mouthY + 2, 0.95); b.put(9, mouthY + 2, 0.8) } // the gloss on the lower lip
    // the kiss: a little heart rises from the lips
    if (t >= 900) {
        val y = 8 - floor((t - 900) / 110).toInt()
        if (y >= 2) b.ink(Ink.PINK) { b.sprite(KISS_HEART, 10, y, 0.9) }
    }
}

// --- the butterfly: the wings beat ----------------------------------------------------------------------------------------

private fun butterfly(b: Buf, t: Double) {
    val s = pop(t)
    // open, half, shut, half: a beat every 90 ms
    val k = floor(t / 90).toInt() % 4
    val w = when (k) { 0 -> 1.0; 2 -> 0.25; else -> 0.6 } * s
    for (side in intArrayOf(-1, 1)) {
        val wing = Mask().ellipse(12 + side * (1 + 4.6 * w), 10.0, 4.8 * w + 0.4, 4.4 * s)
            .ellipse(12 + side * (1 + 3.4 * w), 17.0, 3.4 * w + 0.4, 3.2 * s)
        val spot = Mask()
        if (w > 0.8) spot.circle(12 + side * (1 + 4.6 * w), 9.5, 1.2)
        wing.cut(spot)
        b.shade(wing, 0.58, spot)
        b.tint(Ink.VIOLET) { x, y -> wing[x, y] && y >= 14 } // the lower wings
    }
    if (t < 140) return
    b.ink(Ink.AMBER) {
        for (y in 8..19) b.set(12, y, 0.95) // the body
        b.set(12, 7, 0.95)
        b.line(12, 7, 9, 3, 0.6); b.line(12, 7, 15, 3, 0.6)
        b.put(9, 3, 0.9); b.put(15, 3, 0.9)
    }
}

// --- the headphones: the beat rings out between them ----------------------------------------------------------------------

private fun headphones(b: Buf, t: Double) {
    val s = pop(t)
    val beat = floor(t / 400).toInt()
    val ph = (t % 400) / 400
    val thump = t >= 140 && ph < 0.2
    val band = Mask().fill { x, y -> y <= 14 && abs(hypot(x - 12.0, y - 14.0) - 8.6 * s) < 0.9 }
    b.ink(Ink.SILVER) { b.shade(band, 0.5) }
    val cups = Mask().ellipse(12 - 8.6 * s, 16.0, if (thump) 3.0 else 2.5, if (thump) 4.4 else 4.0)
        .ellipse(12 + 8.6 * s, 16.0, if (thump) 3.0 else 2.5, if (thump) 4.4 else 4.0)
    b.ink(Ink.RED) { b.shade(cups, 0.68) }
    if (t < 140) return
    // waves out of each cup toward the middle
    for (side in intArrayOf(-1, 1)) {
        val cx = 12 - side * 8.6
        for (j in 0..1) {
            val r = 3.5 + (ph + j) * 2.6
            if (r > 8.5) continue
            Grid.each { x, y -> if ((x - cx) * side < 0 && abs(y - 16) <= 3 && abs(hypot(x - cx, y - 16.0) - r) < 0.5) b.ink(Ink.CYAN) { b.put(x, y, 0.75 * (1 - (r - 3.5) / 5.5)) } }
        }
    }
    if (beat < 0) return
}
