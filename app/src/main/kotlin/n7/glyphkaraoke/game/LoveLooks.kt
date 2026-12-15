package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** Looks of love, tenderness and sadness: each a thing and a little plot of its own, not one more heart. */
internal val LOVE_LOOKS: List<Look> = listOf(
    Look(Pic.FEEL, 1, "жар* тепл* горяч* fever hot warm heat", ::thermoS, ::thermo),
    Look(Pic.FEEL, 2, "ток током искр* касан* коснись пальц* electric* spark* touch*", ::sparkS, ::spark),
    Look(Pic.FEEL, 3, "взрыв* вулкан* кип* лав* volcano explode* burst*", ::volcanoS, ::volcano),
    Look(Pic.BABY, 1, "плач* cry crying", ::pacifierS, ::pacifier),
    Look(Pic.BABY, 2, "сп* засып* гуля* sleep* lullaby walk", ::pramS, ::pram),
    Look(Pic.BABY, 3, "вод* плыв* ванн* water swim* bath", ::duckS, ::duck),
    Look(Pic.KISS, 1, "принц* сказк* лягуш* prince* fairy* frog*", ::frogS, ::frog),
    Look(Pic.KISS, 2, "птиц* весн* голуб* bird* dove* spring", ::birdsS, ::birds),
    Look(Pic.HUG, 1, "мишк* мягк* медвед* teddy bear soft", ::teddyS, ::teddy),
    Look(Pic.HUG, 2, "крепк* дерев* tight* tree", ::koalaS, ::koala),
    Look(Pic.RING, 1, "выходи предлож* подар* да will yes propose*", ::ringBoxS, ::ringBox),
    Look(Pic.MISS, 1, "мор* волн* письм* жду sea ocean letter* wait*", ::bottleS, ::bottle),
    Look(Pic.MISS, 2, "ноч* лун* вою выть волк* night* moon wolf howl*", ::wolfS, ::wolf),
    Look(Pic.MOM, 1, "сын* дочк* дочь дет* son daughter child*", ::dollsS, ::dolls),
    Look(Pic.BROKEN, 1, "осколк* вдребезги стекл* piece* glass shatter*", ::vaseS, ::vase),
    Look(Pic.BROKEN, 2, "связ* ток звон* телефон* connect* call* phone", ::plugS, ::plug),
    Look(Pic.SAD, 1, "дожд* туч* слез* небо rain* cloud* tear*", ::cloudS, ::cloud),
    Look(Pic.SAD, 2, "лет* сладк* summer sweet", ::iceCreamS, ::iceCream),
    Look(Pic.SORRY, 1, "цвет* роз* букет* flower* rose*", ::bouquetS, ::bouquet),
    Look(Pic.SORRY, 2, "войн* сда* мир war fight* peace surrender", ::flagS, ::flag),
    Look(Pic.SMILE, 3, "шут* дурач* joke* silly fun funny", ::tongueS, ::tongue),
    Look(Pic.SMILE, 4, "кот* кош* ноч* темн* cat dark night", ::cheshireS, ::cheshire),
)

private val HEART_5 = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val HEART_3 = listOf("#.#", "###", ".#.")

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)

private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** [m] and the cells round it. */
private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }

private fun box(x0: Int, y0: Int, x1: Int, y1: Int) = mask { x, y -> x in x0..x1 && y in y0..y1 && !((x == x0 || x == x1) && (y == y0 || y == y1)) }

/** [m] in front of what is there, a dark edge round it, in the colour [rgb]. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    off(wide(m))
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** A small picture with a colour for each letter of [keys]; '.' is empty. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, keys: Map<Char, Int>, v: Double = 0.8) {
    for (r in rows.indices) for (c in rows[r].indices) keys[rows[r][c]]?.let { ink(it) { put(x0 + c, y0 + r, v) } }
}

// ---------- feelings: a thermometer, a spark between two fingers, a volcano

private fun thermoS(b: Buf, t: Double) { // lies under the word, the red runs along it to the end and flashes
    val u = t % 1300
    b.ink(Ink.ICE) { for (x in 8..18) { b.put(x, 19, 0.3); b.put(x, 21, 0.3) }; b.put(19, 20, 0.3) }
    val full = u > 850
    val v = if (full && tk(u, 90.0) % 2 == 0) 1.0 else 0.75
    b.ink(Ink.RED) { b.disc(6.0, 20.0, 1.4, v); for (x in 7..rnd(7 + 11 * ease(u / 850))) b.put(x, 20, v) }
}

private fun thermo(b: Buf, t: Double) {
    val s = pop(t)
    val full = t >= 1050
    val dx = if (full) (if (tk(t, 60.0) % 2 == 0) 1 else 0) else 0
    val glass = mask { x, y -> val xx = x - dx; hypot(xx - 12.0, y - 18.0) <= 4.9 * s || (y in 2..18 && abs(xx - 12) <= 2.6 * s && !(y == 2 && abs(xx - 12) == 2)) }
    b.ink(Ink.ICE) { b.shade(mask { x, y -> glass[x, y] && !(glass[x - 1, y] && glass[x + 1, y] && glass[x, y - 1] && glass[x, y + 1]) }, 0.5) }
    if (t < 140) return
    val top = rnd(15 - 11.5 * ease((t - 250) / 750))
    b.ink(Ink.RED) { b.shade(mask { x, y -> val xx = x - dx; hypot(xx - 12.0, y - 18.0) <= 3.3 || (y in top..17 && abs(xx - 12) <= 1) }, if (full) 0.95 else 0.75) }
    b.ink(Ink.WHITE) { for (k in 0..3) { b.put(17, 4 + k * 3, 0.5); if (k % 2 == 0) b.put(18, 4 + k * 3, 0.5) }; b.put(11 + dx, 16, 1.0) }
    // too hot: it flies out of the top
    if (full) for (k in 0 until 7) {
        val q = ((t - 1050 + k * 70) % 420) / 420
        b.ink(if (k % 2 == 0) Ink.ORANGE else Ink.YELLOW) { b.dot(12 + (k - 3) * 2.6 * q, 2 - 5 * q * (1 - q) * 2 + 7 * q * q, 1.0 - 0.6 * q) }
    }
}

private fun Buf.zigzag(x0: Int, x1: Int, y: Int, t: Double, amp: Int, v: Double) {
    var py = y
    for (x in x0..x1) {
        val ny = if (x == x0 || x == x1) y else y + rnd((hash(tk(t, 70.0) * 31.0 + x) - 0.5) * 2 * amp)
        line(max(x - 1, x0), py, x, ny, v)
        py = ny
    }
}

private fun sparkS(b: Buf, t: Double) { // two fingertips over the word nearly touch, a spark jumps
    b.ink(Ink.SKIN) { for (y in 3..4) { for (x in 4..9) b.put(x, y, 0.65); for (x in 15..20) b.put(x, y, 0.65) } }
    if ((t % 900) > 250) b.ink(Ink.CYAN) { b.zigzag(10, 14, 3, t, 2, 0.95) }
}

private fun spark(b: Buf, t: Double) {
    val near = rnd(5 * (1 - ease(t / 420)))
    val zap = t >= 480
    val jolt = if (zap && t < 600) 1 else 0
    fun hand(side: Int) {
        fun x(v: Double) = 12 + side * (v + near + jolt)
        // a fist with its forefinger held out, the thumb up, the other fingers folded
        val y = if (side < 0) 11.0 else 12.0
        val hand = mask { xx, yy -> val u = (xx - 12) * side - near - jolt; val v = yy - y; u in 6..12 && v in -2.0..5.0 && !(u <= 6 && v >= 5) && !(u <= 6 && v <= -2) }
            .add(Mask().seg(x(7.0), y, x(3.3), y, 3.0)).add(Mask().seg(x(9.0), y - 2, x(7.4), y - 4, 2.2))
        val holes = Mask()
        for (d in 6..9) for (v in intArrayOf(2, 4)) holes[rnd(x(d.toDouble())), rnd(y + v)] = true
        b.ink(Ink.SKIN) { b.shade(hand.cut(holes), 0.65, holes) }
        b.ink(if (side < 0) Ink.BLUE else Ink.ROSE) { for (yy in rnd(y - 2)..rnd(y + 5)) b.set(rnd(x(11.0)), yy, 0.75) }
    }
    hand(-1); hand(1)
    if (!zap) return
    b.ink(Ink.CYAN) { b.zigzag(10 - jolt, 14 + jolt, 11, t, 3, 1.0) }
    val q = ((t - 480) % 500) / 500
    b.ink(Ink.YELLOW) { for (k in 0 until 8) { val a = k * PI / 4 + PI / 8; b.dot(12 + (3 + 7 * q) * cos(a) * 0.7, 11.5 + (4 + 7 * q) * sin(a), 0.9 * (1 - q)) } }
}

private fun lava(b: Buf, t: Double, x: Double, y: Double, n: Int, w: Double, h: Double, ms: Double) {
    for (k in 0 until n) {
        val q = ((t + k * ms / n) % ms) / ms
        b.ink(if (k % 3 == 0) Ink.YELLOW else if (k % 3 == 1) Ink.ORANGE else Ink.RED) {
            b.dot(x + w * (hash(k * 3.0) - 0.5) * 2 * q, y - 4 * h * q * (1.1 - q), 1.0 - 0.4 * q)
        }
    }
}

private fun volcanoS(b: Buf, t: Double) {
    b.ink(Ink.BROWN) { for (y in 20..23) for (x in 12 - (y - 18)..12 + (y - 18)) b.put(x, y, 0.5) }
    b.ink(Ink.RED) { for (x in 11..13) b.put(x, 20, 1.0); b.put(12, 21, 0.9); b.put(13, 22, 0.8) }
    for (k in 0 until 6) {
        val q = ((t + k * 120) % 720) / 720
        b.ink(if (k % 2 == 0) Ink.ORANGE else Ink.YELLOW) { b.dot(12 + (k - 2.5) * 2.4 * q, 19.5 - 13 * q * (1 - q) + 2 * q * q, 1 - 0.5 * q) }
    }
}

private fun volcano(b: Buf, t: Double) {
    val s = pop(t)
    val boom = t >= 480
    val dx = if (t in 200.0..700.0 && tk(t, 60.0) % 2 == 0) 1 else 0
    val half = { y: Int -> 2.6 + (y - 12) * 0.78 + 0.05 * (y - 12) * (y - 12) }
    val hill = mask { x, y -> y >= 24 - 12 * s && y in 12..23 && abs(x - 12 - dx) <= half(y) }
    b.ink(Ink.BROWN) { b.shade(hill, 0.55) }
    if (t < 140) return
    if (!boom) { // it smokes
        b.ink(Ink.SILVER) { for (k in 0..2) { val q = ((t + k * 160) % 480) / 480; b.disc(12 + sin(q * 5 + k), 11 - 7 * q, 0.8 + q, 0.5 * (1 - q)) } }
        b.ink(Ink.RED) { for (x in 11..13) b.set(x + dx, 12, 0.8) }
        return
    }
    val run = up(t, 520.0, 650.0)
    b.ink(Ink.RED) {
        for ((x0, slope, len) in listOf(Triple(10.5, -0.75, 9), Triple(12.0, 0.1, 10), Triple(13.8, 0.6, 7))) for (k in 0..rnd(len * run)) {
            val x = rnd(x0 + slope * k)
            b.set(x, 12 + k, 1.0); if (k < len * run - 2) b.ink(Ink.ORANGE) { b.set(x + 1, 12 + k, 0.8) }
        }
    }
    b.ink(Ink.ORANGE) { for (x in 10..14) b.set(x, 11, 1.0); for (x in 11..13) b.put(x, 10 - tk(t, 80.0) % 2, 0.9) }
    lava(b, t - 480, 12.0, 11.0, 14, 9.0, 8.5, 620.0)
}

// ---------- baby: a dummy, a pram, a rubber duck

private fun pacifierS(b: Buf, t: Double) { // a dummy over the word is sucked: in, out
    val d = if ((t % 600) < 260) 1 else 0
    b.ink(Ink.CREAM) { for (x in 11..13) for (y in d..1) b.put(x, y, 0.8) }
    b.ink(Ink.PINK) { for (x in 8..16) if (x in 9..15) b.put(x, 2, 0.8); for (x in 7..17) b.put(x, 3, 0.8) }
    b.ink(Ink.CYAN) { for ((x, y) in listOf(10 to 4, 14 to 4, 10 to 5, 14 to 5, 11 to 6, 12 to 6, 13 to 6)) b.put(x, y, 0.7) }
}

private fun pacifier(b: Buf, t: Double) {
    val s = pop(t)
    // sucked in with a smack twice, then again
    val suck = t > 350 && (t - 350) % 450 < 200
    val h = if (suck) 2.6 else 4.0
    val teat = Mask().ellipse(12.0, 8.5 - h, 2.8 * s, 3.0 * s).fill { x, y -> abs(x - 12) <= 1.4 * s && y in rnd(9 - h)..9 }
    b.ink(Ink.CREAM) { b.shade(teat, 0.75) }
    val shield = mask { x, y -> val u = (x - 12) / (9.8 * s); abs(u) < 1 && abs(y - 11.0 + 0.8 * u * u) <= 3.6 * s * (1 - u * u).pow(0.4) }
    val holes = Mask()
    if (t >= 140) holes.circle(6.0, 11.0, 1.0).circle(18.0, 11.0, 1.0)
    b.front(shield, Ink.PINK, 0.7, holes)
    val ring = mask { x, y -> y >= 13 && hypot(x - 12.0, y - 17.5) in 3.2 * s..5.4 * s }
    b.ink(Ink.CYAN) { b.shade(ring, 0.7) }
    b.front(Mask().circle(12.0, 11.0, 2.0 * s), Ink.WHITE, 0.9)
    if (suck) b.ink(Ink.YELLOW) { for (k in intArrayOf(-1, 1)) { b.put(12 + k * 6, 5, 0.8); b.put(12 + k * 7, 3, 0.8); b.put(12 + k * 8, 6, 0.6) } }
}

private val PRAM_S = listOf("..hh.....", ".hhhh...k", "hhhhh..k.", "bbbbbbb..", ".bbbbb...", ".w...w...")

private fun pramS(b: Buf, t: Double) { // a pram rolls to and fro under the word
    val x = 8 + rnd(3.4 * sin(t / 420))
    b.art(PRAM_S, x, 18, mapOf('h' to Ink.SKY, 'b' to Ink.PINK, 'k' to Ink.SILVER, 'w' to Ink.WHITE), 0.75)
}

private fun pram(b: Buf, t: Double) {
    val dx = -rnd(15 * (1 - ease((t + 130) / 700)))
    val rock = if (t > 700 && tk(t, 260.0) % 2 == 0) 1 else 0
    val cx = 10.5 + dx
    // the baby looks out
    val peek = rnd(4 * ease((t - 800) / 200))
    if (peek > 0) {
        val face = Mask().circle(cx + 4.5, 12.5 - peek, 2.9)
        val eyes = Mask().cells(rnd(cx + 4), 12 - peek, rnd(cx + 6), 12 - peek)
        b.ink(Ink.SKIN) { b.shade(face.cut(eyes), 0.8, eyes) }
    }
    val hood = mask { x, y -> y < 12 && hypot(x - cx, y - 12.0) <= 8.2 && (x - cx) <= (12 - y) * 0.3 }
    val ribs = mask { x, y -> hood[x, y] && y < 12 && abs((x - cx) + (12 - y) * 0.8) < 0.6 }
    b.ink(Ink.SKY) { b.shade(Mask().add(hood).cut(ribs), 0.65, ribs); for (i in ribs.m.indices) if (ribs.m[i]) b.set(i % 25, i / 25, 0.2) }
    val tub = mask { x, y -> y in 12..17 && abs(x - cx) <= 8.3 - 0.16 * (y - 12.0) * (y - 12) }
    b.front(tub, Ink.PINK, 0.65)
    b.ink(Ink.SILVER) { b.soft(cx + 8.5, 12.0, cx + 11.5, 8.0, 0.8); b.line(rnd(cx + 11), 8, rnd(cx + 12), 8, 0.9) }
    for (wx in doubleArrayOf(cx - 4.5, cx + 4.5)) {
        b.off(Mask().circle(wx, 20.0, 2.9))
        b.ink(Ink.WHITE) { b.ring(wx, 20.0, 2.2, 0.8, 0.85); val a = dx * 0.45 + rock * 0.4; b.dot(wx + cos(a), 20 + sin(a), 0.6); b.dot(wx - cos(a), 20 - sin(a), 0.6) }
    }
}

private val DUCK_S = listOf("..yy..", "ooye.y", "..yyyy", ".yyyyy", "..yyy.")

private fun duckS(b: Buf, t: Double) { // a rubber duck bobs on the waves under the word
    val up = if (sin(t / 220) > 0) 0 else 1
    b.art(DUCK_S, 9 + rnd(2 * sin(t / 700)), 17 + up, mapOf('y' to Ink.YELLOW, 'o' to Ink.ORANGE), 0.85)
    b.ink(Ink.BLUE) { for (x in 6..18) b.set(x, 22 + (if (sin(x * 0.9 + t / 200) > 0) 0 else 1), 0.6) }
}

private fun duck(b: Buf, t: Double) {
    val s = pop(t)
    val y0 = 1.0 * sin(t / 190)
    val quack = t > 650 && (t - 650) % 420 < 190
    val body = mask { x, y ->
        val yy = y - y0
        ((x - 13.5) / (8.0 * s)).pow(2) + ((yy - 16) / (5.0 * s)).pow(2) <= 1 || (x >= 18 && yy <= 16 && hypot(x - 15.0, yy - 10.0) in 5.0..7.6 && yy > 8.5)
    }
    body.circle(8.5, 8.0 + y0, 5.0 * s)
    val eye = Mask()
    if (t >= 140) eye.cells(7, rnd(7 + y0), 7, rnd(6 + y0))
    b.ink(Ink.YELLOW) { b.shade(body.cut(eye), 0.72, eye) }
    if (t < 140) return
    val by = rnd(9 + y0)
    val bill = Mask().rect(1, by, 5, by).rect(2, by - 1, 4, by - 1)
    if (quack) bill.rect(2, by + 2, 5, by + 2) else bill.rect(2, by + 1, 5, by + 1)
    b.front(bill, Ink.ORANGE, 0.9)
    val wing = mask { x, y -> val yy = y - y0; ((x - 15.0) / 4.0).pow(2) + ((yy - 15.5) / 2.6).pow(2) <= 1 }
    val edge = wide(wing)
    for (i in edge.m.indices) if (edge.m[i] && !wing.m[i]) b.a[i] *= 0.4f
    // the water in front
    b.ink(Ink.BLUE) { Grid.each { x, y -> val top = 19 + sin(x * 0.55 + t / 170) * 0.9; if (y >= top) b.set(x, y, if (y - top < 1) 0.75 else 0.25) } }
    b.ink(Ink.WHITE) { for (k in 0..3) { val q = ((t + k * 330) % 1300) / 1300; b.ring(16.0 + k * 1.6, 8.5 - q * 7 + k % 2, 0.9 + k % 2 * 0.5, 0.5, 0.6 * (1 - q)) } }
}

// ---------- kiss: a frog made a prince, two birds beak to beak

private val FROG_S = listOf("ggg...ggg", "g.ggggg.g", "ggggggggg", "g.......g", "ggggggggg")
private val CROWN_S = listOf("#.#.#", "#####")

private fun frogS(b: Buf, t: Double) { // a frog over the word is kissed and gets its crown
    val u = t % 1500
    b.art(FROG_S, 8, 3, mapOf('g' to Ink.GREEN), 0.7)
    if (u < 500) b.ink(Ink.RED) { b.sprite(HEART_3, 17 - rnd(u / 250), 1 + rnd(u / 250), 0.95) }
    else b.ink(Ink.YELLOW) { b.sprite(CROWN_S, 10, if (u < 580) 0 else 1, 1.0) }
}

private fun frog(b: Buf, t: Double) {
    val s = pop(t)
    val kissed = t >= 620
    val hop = if (t in 620.0..760.0) -1 else 0
    val head = Mask().ellipse(12.0, 16.0 + hop, 9.8 * s, 6.2 * s).circle(7.0, 10.0 + hop, 3.7 * s).circle(17.0, 10.0 + hop, 3.7 * s)
    val holes = Mask()
    if (t >= 140) {
        for (x in 5..19) holes[x, rnd(18.6 - 0.045 * (x - 12.0) * (x - 12)) + hop] = true
        if (!kissed) for (cx in intArrayOf(6, 16)) holes.rect(cx, 9, cx + 1, 11) // it looks up, hoping
        else for (cx in intArrayOf(7, 17)) holes.cells(cx - 2, 11 + hop, cx - 1, 10 + hop, cx, 9 + hop, cx + 1, 10 + hop, cx + 2, 11 + hop)
        holes.cells(11, 14 + hop, 13, 14 + hop)
    }
    b.ink(Ink.GREEN) { b.shade(head.cut(holes), 0.62, holes) }
    if (!kissed) { // the kiss comes down to it
        if (t > 180) b.ink(Ink.RED) { b.sprite(HEART_5, 10, rnd(-4 + 10 * ease((t - 180) / 420)), 0.95) }
        return
    }
    b.ink(Ink.ROSE) { for (x in intArrayOf(4, 5, 19, 20)) b.set(x, 15 + hop, 0.95) }
    val drop = if (t < 720) -2 else 0
    val crown = mask { x, y -> val yy = y - drop; x in 8..16 && (yy in 5..7 || (yy in 2..4 && abs(abs(x - 12) - (if (abs(x - 12) < 2) 0 else 4)) <= (yy - 2) / 2)) }
    b.front(crown, Ink.YELLOW, 0.9)
    b.ink(Ink.RED) { b.set(12, 6 + drop, 0.6); b.set(9, 6 + drop, 0.5); b.set(15, 6 + drop, 0.5) }
    val q = up(t, 620.0, 450.0)
    if (q < 1) b.ink(Ink.WHITE) { for (k in 0 until 10) { val a = k * PI / 5; b.dot(12 + (7 + 6 * q) * cos(a), 12 + (7 + 6 * q) * sin(a), 0.9 * (1 - q)) } }
}

private val BIRD_L = listOf("..##.", ".####", "####.", ".##..")
private val BIRD_R = BIRD_L.map { it.reversed() }

private fun birdsS(b: Buf, t: Double) { // two birds over the word hop together, beaks touch, a heart pops
    val u = t % 1400
    val d = if (u < 350) 2 else if (u < 500) 1 else 0
    b.ink(Ink.SKY) { b.sprite(BIRD_L, 7 - d, 3, 0.8) }
    b.ink(Ink.PINK) { b.sprite(BIRD_R, 13 + d, 3, 0.8) }
    b.ink(Ink.AMBER) { if (d > 0) { b.put(12 - d, 4, 0.9); b.put(12 + d, 4, 0.9) } else b.put(12, 4, 0.9) }
    if (u > 520) b.ink(Ink.RED) { b.sprite(HEART_3, 11, if (u < 620) 1 else 0, 1.0) }
}

private fun birds(b: Buf, t: Double) {
    val s = pop(t)
    val kiss = t >= 650
    val apart = if (t < 400) 2 else if (t < 650) 1 else 0
    b.ink(Ink.BROWN) { b.shade(mask { x, y -> y in 20..21 }, 0.45) }
    b.ink(Ink.GREEN) { b.shade(Mask().ellipse(21.0, 18.8, 1.6, 0.9).ellipse(3.0, 22.6, 1.6, 0.9), 0.6) }
    for (side in intArrayOf(-1, 1)) {
        fun x(v: Double) = 12 + side * (v + apart)
        val hop = if (!kiss && t > 300 && tk(t, 125.0) % 2 == (if (side > 0) 0 else 1)) -1 else 0
        val body = Mask().ellipse(x(6.4), 15.0 + hop, 4.2 * s, 4.8 * s).circle(x(4.8), 9.5 + hop, 3.3 * s)
            .poly(x(9.0), 14.0 + hop, x(12.5), 19.0 + hop, x(10.5), 20.0 + hop, x(7.0), 18.0 + hop)
        b.ink(if (side < 0) Ink.SKY else Ink.PINK) { b.shade(body, 0.65, over = true) }
        if (t < 140) continue
        b.ink(Ink.CREAM) { b.shade(Mask().ellipse(x(4.8), 15.5 + hop, 1.8, 3.0), 0.8, over = true) }
        if (kiss) { b.set(rnd(x(5.0)), 9, 0.0); b.set(rnd(x(4.0)), 9, 0.0) } else { b.set(rnd(x(4.4)), 8 + hop, 0.0); b.set(rnd(x(4.4)), 9 + hop, 0.0) }
        b.ink(Ink.AMBER) { b.set(rnd(x(1.0)), 10 + hop, 1.0); if (apart > 0 || side < 0) b.set(rnd(x(0.4)), 10 + hop, 0.9); b.set(rnd(x(1.0)), 11 + hop, 0.6); for (k in doubleArrayOf(5.0, 7.0)) b.set(rnd(x(k)), 20, 0.9) }
    }
    if (kiss) { val y = if (t < 730) 4 else if (tk(t, 300.0) % 2 == 0) 1 else 2; b.ink(Ink.RED) { b.sprite(HEART_5, 10, y, 1.0) } }
}

// ---------- hug: a teddy bear, a koala

private val TEDDY_S = listOf(".##...##.", "#########", ".#.###.#.", ".#######.", "..##.##..", "...###...")

private fun teddyS(b: Buf, t: Double) { // a teddy looks over the word and holds it with its paws from below
    val sq = if ((t % 900) < 350) 1 else 0
    b.ink(Ink.BROWN) {
        b.sprite(TEDDY_S, 8, 1, 0.75)
        for (x0 in intArrayOf(6 + sq, 15 - sq)) for (y in 18..20) for (x in x0..x0 + 3) if (!(y == 20 && (x == x0 || x == x0 + 3))) b.put(x, y, 0.75)
    }
}

private fun teddy(b: Buf, t: Double) {
    val s = pop(t)
    val hug = ease((t - 600) / 250)
    val sq = if (t > 900 && (t - 900) % 400 < 160) 1 else 0
    b.pen = Ink.BROWN
    val feet = Mask().circle(7.0, 22.0, 2.4 * s).circle(17.0, 22.0, 2.4 * s)
    val ears = Mask().circle(6.6, 3.6, 2.5 * s).circle(17.4, 3.6, 2.5 * s)
    b.shade(feet, 0.6); b.shade(ears, 0.6)
    b.shade(Mask().ellipse(12.0, 18.0, (6.0 - 0.5 * sq) * s, 5.6 * s), 0.5, over = true)
    val head = Mask().ellipse(12.0, 7.4, 6.4 * s, 5.6 * s)
    b.front(head, Ink.BROWN, 0.65)
    if (t >= 140) {
        b.ink(Ink.CREAM) { b.shade(Mask().ellipse(12.0, 9.8, 2.8, 2.0), 0.9, over = true); b.put(7, 3, 0.8); b.put(17, 3, 0.8) }
        if (hug < 0.9) for (x in intArrayOf(9, 15)) { b.set(x, 6, 0.0); b.set(x, 7, 0.0) } else for (x in intArrayOf(9, 15)) { b.set(x - 1, 7, 0.0); b.set(x, 6, 0.0); b.set(x + 1, 7, 0.0) }
        b.set(11, 9, 0.0); b.set(12, 9, 0.0); b.set(13, 9, 0.0); b.set(12, 10, 0.0)
    }
    // a heart on its chest; the arms are wide open, then close round it
    if (t >= 250) b.ink(Ink.RED) { b.off(Mask().circle(12.0, 17.0, 3.4)); b.sprite(HEART_5, 10, 15, if (sq == 1) 1.0 else 0.8) }
    for (side in intArrayOf(-1, 1)) {
        val sx = 12 + side * 6.0
        val hx = 12 + side * (11.0 + (3.4 - 11.0) * hug)
        val hy = 12.0 + 8.6 * hug
        b.front(Mask().seg(sx, 14.5, hx, hy, 3.6 * s), Ink.BROWN, 0.75)
    }
}

private val KOALA_S = listOf("##.....##", "#########", "##.#.#.##", ".###.###.", "..#####..")

private fun koalaS(b: Buf, t: Double) { // a koala hangs on a branch under the word and sways
    b.ink(Ink.BROWN) { for (x in 4..20) b.put(x, 18, 0.5) }
    val x = 12 + rnd(1.4 * sin(t / 330))
    b.ink(Ink.SILVER) {
        for (k in intArrayOf(-6, 6)) { b.put(12 + k, 18, 1.0); b.put(12 + k, 17, 0.7); b.put(12 + k, 19, 0.8); b.put(x + (if (k < 0) -5 else 5), 20, 0.8) }
        b.sprite(KOALA_S, x - 4, 19, 0.75)
    }
}

private fun koala(b: Buf, t: Double) {
    val s = pop(t)
    // it climbs up in two pulls, then shuts its eyes and holds on
    val climb = if (t < 250) 3 else if (t < 420) 2 else if (t < 560) 1 else 0
    val happy = t >= 750
    val sq = if (happy && (t - 750) % 450 < 180) 1 else 0
    b.ink(Ink.BROWN) { for (y in 0..24) for (x in 3..8) b.put(x, y, if (x == 3) 0.6 else if (x == 8) 0.3 else if ((y * 3 + x * 5) % 11 == 0) 0.2 else 0.45) }
    b.ink(Ink.GREEN) { b.shade(Mask().ellipse(11.5, 1.8, 2.6, 1.2), 0.6) }
    val y = climb.toDouble()
    b.front(Mask().ellipse(14.0, 18.0 + y, 5.2 * s, 5.4 * s), Ink.SILVER, 0.45)
    b.front(Mask().seg(13.0, 21.0 + y, 4.5, 21.0 + y, 3.0), Ink.SILVER, 0.55)
    val ears = Mask().circle(9.0, 6.0 + y, 3.1 * s).circle(20.2, 6.0 + y, 3.1 * s)
    b.front(ears, Ink.SILVER, 0.6)
    b.ink(Ink.PINK) { for (ex in intArrayOf(9, 20)) for ((dx, dy) in listOf(0 to 0, 0 to 1)) b.set(ex + dx, 6 + climb + dy, 0.85) }
    val holes = Mask()
    if (t >= 140) {
        holes.add(Mask().ellipse(14.0, 11.5 + y, 1.4, 2.0)) // the big nose
        for (ex in intArrayOf(11, 17)) if (happy) holes.cells(ex - 1, 9 + climb, ex, 8 + climb, ex + 1, 9 + climb) else holes.cells(ex, 8 + climb, ex, 9 + climb)
    }
    b.front(Mask().circle(14.5, 10.0 + y, 5.6 * s), Ink.SILVER, 0.65, holes)
    b.front(Mask().seg(13.5, 17.0 + y, 4.0 - sq, 15.5 + y, 3.0), Ink.SILVER, 0.75)
}

// ---------- ring: its little box opens

private fun ringBoxS(b: Buf, t: Double) { // a box under the word opens, the stone in it flashes
    val open = (t % 1500) > 350
    b.ink(Ink.VIOLET) {
        for (x in 8..16) for (y in 21..23) b.put(x, y, if (y == 21) 0.9 else 0.6)
        if (open) for (x in 8..16) b.put(x, 17, 0.6) else for (x in 8..16) b.put(x, 20, 0.6)
        if (open) for (y in 18..20) { b.put(8, y, 0.4); b.put(16, y, 0.4) }
    }
    if (open) {
        b.ink(Ink.AMBER) { b.put(11, 20, 0.8); b.put(13, 20, 0.8) }
        b.ink(Ink.WHITE) { b.put(12, 19, 1.0); val v = max(0.0, sin(t / 130)); b.put(11, 18, v); b.put(13, 18, v); b.put(12, 18, 0.5 + 0.5 * v) }
    }
}

private fun ringBox(b: Buf, t: Double) {
    val s = pop(t)
    val open = ease((t - 350) / 220)
    val w = rnd(8 * s)
    // the lid: in front when shut, standing up behind when open
    val lidTop = rnd(11 - 9 * open)
    if (open < 0.3) b.ink(Ink.VIOLET) { b.shade(Mask().rect(12 - w, 8, 12 + w, 13), 0.6) }
    else {
        val lid = box(12 - w, lidTop, 12 + w, 14)
        b.ink(Ink.VIOLET) { b.shade(lid, 0.55); for (y in lidTop + 2..13) for (x in 12 - w + 2..12 + w - 2) b.set(x, y, 0.0) }
        // the ring in the slit, its stone on top
        b.ink(Ink.AMBER) { b.ring(12.0, 11.2, 3.2, 1.2, 0.95) }
        val gem = Mask().cells(11, 5, 12, 5, 13, 5, 10, 6, 11, 6, 12, 6, 13, 6, 14, 6, 11, 7, 12, 7, 13, 7, 12, 8)
        b.ink(Ink.ICE) { b.shade(gem, 0.95, over = true) }
    }
    val low = box(12 - w, 15, 12 + w, 22)
    b.off(Mask().rect(12 - w, 14, 12 + w, 14))
    b.ink(Ink.VIOLET) { b.shade(low, 0.65, over = true) }
    b.ink(Ink.AMBER) { if (t >= 140) { b.set(11, 17, 0.9); b.set(12, 17, 1.0); b.set(13, 17, 0.9); b.set(12, 18, 0.8) } }
    if (t < 620) return
    // the light of the stone comes out of the box
    val r = 3.0 + 2.0 * abs(sin((t - 620) / 170))
    b.ink(Ink.WHITE) {
        for (a in intArrayOf(-150, -120, -90, -60, -30)) { val q = a * PI / 180; b.soft(12 + 3.2 * cos(q), 5.5 + 3.2 * sin(q), 12 + (3.2 + r) * cos(q), 5.5 + (3.2 + r) * sin(q), 0.9, 0.2) }
        if (tk(t, 180.0) % 2 == 0) b.set(11, 5, 1.0)
    }
}

// ---------- miss: a message in a bottle, a wolf howls at the moon

private fun bottleS(b: Buf, t: Double) { // a bottle with a note drifts along under the word
    val x = rnd(9 + 3 * sin(t / 800))
    val y = 19 + (if (sin(t / 260) > 0) 0 else 1)
    b.ink(Ink.MINT) { for (k in 0..4) { b.put(x + k, y - 1, 0.6); b.put(x + k, y + 1, 0.6) }; b.put(x - 1, y, 0.6); for (k in 5..6) b.put(x + k, y, 0.6) }
    b.ink(Ink.CREAM) { for (k in 0..3) b.put(x + k, y, 1.0) }
    b.ink(Ink.BROWN) { b.put(x + 7, y, 0.8) }
    b.ink(Ink.BLUE) { for (xx in 5..19) b.set(xx, 22 + (if (sin(xx * 0.8 + t / 220) > 0) 0 else 1), 0.55) }
}

private fun bottle(b: Buf, t: Double) {
    val s = pop(t)
    val bob = 1.1 * sin(t / 230)
    val a = -0.62 + 0.13 * sin(t / 300)
    val cx = 11.0
    val cy = 12.5 + bob
    fun u(x: Int, y: Int) = ((x - cx) * cos(a) + (y - cy) * sin(a)) / s
    fun v(x: Int, y: Int) = (-(x - cx) * sin(a) + (y - cy) * cos(a)) / s
    val glass = mask { x, y ->
        val p = u(x, y); val q = abs(v(x, y))
        (p in -8.5..3.0 && q <= (if (p < -7.5) 3.2 else 4.1)) || (p in 3.0..5.2 && q <= 4.1 - (p - 3.0) * 1.1) || (p in 5.2..9.0 && q <= 1.7)
    }
    val inside = mask { x, y -> glass[x, y] && glass[x - 1, y] && glass[x + 1, y] && glass[x, y - 1] && glass[x, y + 1] }
    b.ink(Ink.MINT) { b.shade(glass, 0.55); for (i in inside.m.indices) if (inside.m[i]) b.set(i % 25, i / 25, 0.1) }
    b.ink(Ink.BROWN) { Grid.each { x, y -> if (u(x, y) in 9.0..11.4 && abs(v(x, y)) <= 1.5) b.set(x, y, 0.85) } }
    if (t < 140) return
    // the note, rolled, a red ribbon round it
    Grid.each { x, y ->
        val p = u(x, y); val q = abs(v(x, y))
        if (p in -6.0..3.2 && q <= 1.6) b.ink(if (abs(p + 1.4) < 0.8) Ink.RED else Ink.CREAM) { b.set(x, y, if (abs(p + 1.4) < 0.8) 0.6 else 0.95) }
    }
    // the sea in front
    b.ink(Ink.BLUE) {
        Grid.each { x, y ->
            val top = 18 + 1.2 * sin(x * 0.5 - t / 200)
            if (y >= top) b.set(x, y, if (y - top < 1) 0.8 else if (y >= 21 && sin(x * 0.7 + t / 260 + y) > 0.6) 0.5 else 0.22)
        }
    }
    b.ink(Ink.CREAM) { listOf(4 to 5, 8 to 2, 20 to 12).forEachIndexed { i, (x, y) -> b.put(x, y, 0.3 + 0.6 * abs(sin(t / 260 + i * 1.3))) } }
}

private val WOLF_S = listOf("#.....", ".##...", ".####.", "..###.", "..####", "..#.##")
private val WOLF = listOf(
    "##..............", "####............", ".#####..........", "...####.#.......", "...######.......", "...#####........", "...####.........", "...#####........",
    "...#######......", "...########.....", "....########....", "....#########...", "....##.######..#", "....##..#####.##", "....##..########", "...###.#######..",
)

private fun wolfS(b: Buf, t: Double) { // a little wolf over the word howls at the moon
    b.ink(Ink.CREAM) { b.disc(7.0, 3.5, 1.9, 0.9) }
    b.ink(Ink.SILVER) { b.sprite(WOLF_S, 12, 2, 0.7) }
    val q = (t % 800) / 800
    b.ink(Ink.SKY) { for (d in -1..1) b.dot(11 - q * 1.6 + abs(d) * 0.5, 1.5 - q + d, 0.8 * (1 - q)) }
}

private fun wolf(b: Buf, t: Double) {
    val s = pop(t)
    val moon = Mask().circle(12.0, 11.0, 10.4 * s)
    b.ink(Ink.CREAM) { b.shade(moon, 0.68) }
    for ((x, y, r) in listOf(Triple(17.0, 5.5, 1.5), Triple(19.0, 10.5, 1.1), Triple(5.0, 13.0, 1.3))) { val c = Mask().circle(x, y, r); for (i in c.m.indices) if (c.m[i]) b.a[i] *= 0.7f }
    // the hill and the wolf stand black against it; it lifts its head and howls
    val howl = t >= 350
    val rows = if (howl) WOLF else listOf("................", "................", ".....#.#........", "....#####.......", ".########.......", "#########.......") + WOLF.drop(6)
    val hill = mask { x, y -> y >= 20 + 0.03 * (x - 13.0) * (x - 13) }
    b.off(hill)
    b.ink(Ink.INDIGO) { Grid.each { x, y -> if (hill[x, y]) b.set(x, y, if (!hill[x, y - 1]) 0.5 else 0.15) } }
    for (r in rows.indices) for (c in rows[r].indices) if (rows[r][c] == '#') b.set(5 + c, 5 + r, 0.0)
    if (!howl) return
    // the howl: rings of shadow go out over the moon, and of light beyond it
    for (j in 0..1) {
        val q = ((t - 350) / 620 + j * 0.5) % 1.0
        Grid.each { x, y ->
            val d = hypot(x - 5.0, y - 5.0)
            if (x <= 8 && y <= 7 && abs(d - 1.5 - 6 * q) < 0.6) b.ink(Ink.SKY) { b.set(x, y, if (moon[x, y]) 0.15 else 0.8 * (1 - q)) }
        }
    }
}

// ---------- mom: nesting dolls, the little ones come out of the big one

private fun doll(b: Buf, cx: Double, foot: Double, k: Double, rgb: Int, shut: Boolean) {
    val body = Mask().ellipse(cx, foot - 6.3 * k, 7.0 * k, 6.8 * k).circle(cx, foot - 15.0 * k, 5.4 * k).ellipse(cx, foot - 11.0 * k, 5.2 * k, 3.0 * k)
    b.front(body, rgb, 0.62)
    val fy = foot - 14.5 * k
    if (k < 0.6) {
        b.ink(Ink.CREAM) { for (dx in -1..1) for (dy in 0..1) b.set(rnd(cx) + dx, rnd(fy) - 1 + dy, 0.9) }
        b.set(rnd(cx) - 1, rnd(fy) - 1, 0.0); b.set(rnd(cx) + 1, rnd(fy) - 1, 0.0)
        b.ink(Ink.YELLOW) { b.set(rnd(cx), rnd(foot - 5 * k), 1.0) }
        return
    }
    b.ink(Ink.CREAM) { b.shade(Mask().circle(cx, fy, 3.5 * k), 0.9, over = true) }
    val x = rnd(cx); val y = rnd(fy)
    for (e in intArrayOf(-2, 2)) { b.set(x + e, y, 0.0); if (!shut) b.set(x + e, y - 1, 0.0) else b.set(x + e / 2, y, 0.0) }
    b.ink(Ink.RED) { b.set(x - 1, y + 2, 0.3); b.set(x, y + 2, 0.3); b.set(x + 1, y + 2, 0.3) }
    // a flower on its front, the knot of the shawl
    val py = rnd(foot - 5.0 * k)
    b.ink(Ink.YELLOW) { for (dx in -2..2) for (dy in -2..2) if (abs(dx) + abs(dy) in 1..2 || (abs(dx) == 2 && abs(dy) <= 1) || (abs(dy) == 2 && abs(dx) <= 1)) b.set(x + dx, py + dy, 0.95) }
    b.set(x, py, 0.0)
    b.ink(Ink.GREEN) { for (e in intArrayOf(-4, 4)) { b.set(x + e, py + 1, 0.9); b.set(x + e, py, 0.7) } }
}

private val DOLL_S = listOf(".#.", "#.#", "###", "###", "###")

private fun dollsS(b: Buf, t: Double) { // dolls under the word, one smaller than the other, hop by turns
    val k = tk(t, 230.0) % 4
    b.ink(Ink.RED) { b.sprite(listOf(".###.", "#...#", "#.#.#", "#####", "#####", ".###."), 6, 18 - (if (k == 0) 1 else 0), 0.75) }
    b.ink(Ink.AMBER) { b.sprite(DOLL_S, 12, 19 - (if (k == 1) 1 else 0), 0.75) }
    b.ink(Ink.PINK) { b.sprite(listOf("###", "#.#", "###"), 16, 20 - (if (k == 2) 1 else 0), 0.75) }
}

private fun dolls(b: Buf, t: Double) {
    val s = pop(t)
    val hop = if (t in 420.0..520.0 || t in 800.0..900.0) 1 else 0
    doll(b, 12.0, 22.6 - hop, 1.05 * s, Ink.RED, t > 1150)
    for ((i, at) in doubleArrayOf(450.0, 830.0).withIndex()) {
        if (t < at) continue
        val q = up(t, at, 230.0)
        val side = if (i == 0) -1 else 1
        doll(b, 12 + side * 8.0 * ease(q), 21.8 - 5 * q * (1 - q) * 2, if (i == 0) 0.5 else 0.42, if (i == 0) Ink.AMBER else Ink.CYAN, false)
    }
}

// ---------- broken: a vase in pieces, a plug pulled out

private val CUP_S = listOf("#######..", "#######.#", "#######.#", "#########", ".#####...", "..###....")

private fun vaseS(b: Buf, t: Double) { // a cup over the word cracks and comes apart
    val u = t % 1500
    val d = if (u < 650) 0 else 1
    for (r in CUP_S.indices) for (c in CUP_S[r].indices) if (CUP_S[r][c] == '#') {
        val z = 3 + ZIGZAG[r % 4]
        if (u > 250 && c == z && r <= (u - 250) / 60) continue
        b.ink(Ink.CYAN) { b.put(8 + c + (if (c < z) -d else d), 1 + r, if (c == 0) 0.9 else 0.65) }
    }
    if (u in 650.0..1000.0) b.ink(Ink.WHITE) { b.put(12, 1, 0.9); b.put(11, 6, 0.7); b.put(6, 7, 0.6) }
}

private fun vase(b: Buf, t: Double) {
    val s = pop(t)
    val split = t >= 820
    val q = up(t, 820.0, 260.0)
    val full = mask { x, y ->
        val ax = abs(x - 12.0) / s
        (y in 2..3 && ax <= 4.5) || (y in 4..7 && ax <= 2.8) || ((x - 12) / (7.4 * s)).pow(2) + ((y - 13.5) / (6.6 * s)).pow(2) <= 1 || (y in 20..21 && ax <= 4.0)
    }
    fun zig(y: Int) = 12 + intArrayOf(0, 1, 1, 0, -1, -1)[y % 6]
    val crack = up(t, 280.0, 420.0)
    val gone = mask { x, y -> full[x, y] && t >= 280 && x == zig(y) && y <= 2 + 20 * crack }
    for (side in intArrayOf(-1, 1)) {
        val part = mask { x, y -> full[x, y] && !gone[x, y] && (if (side < 0) x < zig(y) || (!split && x == zig(y)) else x > zig(y)) }
        // the halves lean away from each other: the higher, the further
        val m = if (!split) part else Mask().also { o -> for (i in part.m.indices) if (part.m[i]) { val y = i / 25; o[i % 25 + side * rnd((1 + (22 - y) * 0.16) * q), y + rnd(abs(i % 25 - 12) * 0.14 * q)] = true } }
        b.ink(Ink.BLUE) { b.shade(m, 0.65, if (split) null else Mask().add(full).cut(part)) }
        // a white band round it
        b.tint(Ink.WHITE) { x, y -> m[x, y] && y in 12..14 }
        for (i in m.m.indices) if (m.m[i] && i / 25 in 12..14 && (i / 25 == 13) == ((i % 25) % 3 != 0)) b.a[i] = min(1f, b.a[i] * 1.5f)
    }
    if (split) b.ink(Ink.WHITE) { for (k in 0 until 7) { val p = up(t, 820.0, 600.0); val x = 12 + (k - 3) * 1.9 * p; val y = min(22.0, 10 + (k % 3) * 3 - 8 * p + 22 * p * p); b.put(rnd(x), rnd(y), 0.9) } }
}

private fun plugS(b: Buf, t: Double) { // a plug and its socket under the word: pulled apart, a spark
    val u = t % 1400
    val d = if (u < 450) 0 else 2
    b.ink(Ink.SILVER) {
        for (x in 5 - d..6 - d) b.put(x, 20, 0.6)
        for (x in 7 - d..10 - d) for (y in 19..21) b.put(x, y, 0.75)
        for (x in 14 + d..17 + d) for (y in 19..21) b.put(x, y, 0.75)
        for (x in 18 + d..19 + d) b.put(x, 20, 0.6)
    }
    b.ink(Ink.AMBER) { for (x in 11 - d..12 - d + (if (d == 0) 1 else 0)) { b.put(x, 19, 0.9); b.put(x, 21, 0.9) } }
    if (u in 450.0..800.0 && tk(u, 70.0) % 2 == 0) b.ink(Ink.YELLOW) { b.put(13, 18, 1.0); b.put(12, 20, 1.0); b.put(13, 22, 1.0) }
}

private fun plug(b: Buf, t: Double) {
    val s = pop(t)
    val pull = if (t in 300.0..600.0 && tk(t, 75.0) % 2 == 0) 1 else 0
    val out = rnd(5 * ease((t - 600) / 160))
    val on = out == 0
    val h = rnd(4 * s)
    val l = -out + 1 - pull
    val r = (out + 1) / 2
    // the cords, sagging
    b.ink(Ink.SILVER) { b.soft(5.0 + l, 12.0, -1.0, 12.0 + (if (on) 0 else 4), 0.6); b.soft(20.0 + r, 12.0, 25.0, 12.0 + (if (on) 0 else 3), 0.6) }
    // prongs, then the plug and the socket over them
    b.ink(Ink.AMBER) { for (y in intArrayOf(10, 14)) for (x in 11..15) b.put(x + l, y, 0.95) }
    b.ink(Ink.SKY) { b.shade(box(5 + l, 12 - h, 11 + l, 12 + h), if (on) 0.75 else 0.5, over = true) }
    val sock = box(13 + r, 12 - h, 19 + r, 12 + h)
    if (on) b.off(mask { x, _ -> x == 12 })
    b.ink(Ink.ROSE) { b.shade(sock, if (on) 0.75 else 0.5, over = true) }
    if (!on) for (y in intArrayOf(10, 14)) { b.set(13 + r, y, 0.0); b.set(14 + r, y, 0.0) }
    if (on) { if (t >= 140) b.ink(Ink.GREEN) { b.set(8 + l, 12, 1.0); b.set(16 + r, 12, 1.0) }; return } // the light is on while they hold
    b.set(8 + l, 12, 0.0); b.set(16 + r, 12, 0.0)
    val q = up(t, 620.0, 500.0)
    if (q < 1) b.ink(Ink.YELLOW) { for (k in 0 until 10) { val a = k * PI / 5 + 0.3; b.dot(12 + (2 + 7 * q) * cos(a) * 0.6, 12 + (2 + 9 * q) * sin(a), 1 - q) } }
    if (t < 1000 && tk(t, 60.0) % 2 == 0) b.ink(Ink.WHITE) { b.zigzag(11 + l + 4, 12 + r, 12, t, 2, 1.0) }
}

// ---------- sad: a cloud that cries, an ice cream that falls

private val CLOUD_S = listOf("....###....", "..#######..", ".#########.", "###########", ".#########.")

private fun cloudS(b: Buf, t: Double) { // a cloud over the word, its tears fall under the word
    b.ink(Ink.SKY) { b.sprite(CLOUD_S, 7, 1, 0.5) }
    for (x in intArrayOf(10, 14)) { b.set(x, 3, 0.0); b.set(x, 4, 0.0) }
    for (k in 0 until 4) { val q = ((t + k * 190) % 760) / 760; b.ink(Ink.BLUE) { b.dot(7.0 + k * 3.4, 17 + q * 7, 0.95); b.dot(7.0 + k * 3.4, 16.2 + q * 7, 0.4) } }
}

private fun cloud(b: Buf, t: Double) {
    val s = pop(t)
    val sob = if (t > 500 && (t - 500) % 380 < 120) 1 else 0
    val y = sob.toDouble()
    val c = Mask().circle(5.8, 10.0 + y, 3.9 * s).circle(11.0, 6.8 + y, 5.0 * s).circle(17.0, 8.6 + y, 4.4 * s).circle(20.0, 11.0 + y, 2.8 * s).fill { x, yy -> x in 5..20 && yy in rnd(10 + y)..rnd(13 + y) }
    val holes = Mask()
    if (t >= 140) {
        for (x in intArrayOf(8, 15)) holes.cells(x, 8 + sob, x, 9 + sob, x + (if (x == 8) -1 else 1), 9 + sob, x - (if (x == 8) -1 else 1), 7 + sob)
        holes.cells(10, 12 + sob, 11, 11 + sob, 12, 11 + sob, 13, 12 + sob)
    }
    b.ink(Ink.SKY) { b.shade(c.cut(holes), 0.62, holes) }
    if (t < 250) return
    // the tears: two streams from the eyes, the rest is rain; a puddle spreads
    for (k in 0 until 8) {
        val q = ((t - 250 + k * 97) % 620) / 620
        if (t - 250 < q * 620) continue
        val x = intArrayOf(8, 15, 5, 12, 19, 8, 15, 11)[k]
        val yy = 14.5 + q * 6.5
        b.ink(Ink.BLUE) { b.dot(x.toDouble(), yy, 1.0); b.dot(x.toDouble(), yy - 1, 0.6) }
    }
    val w = 2 + 6.5 * up(t, 500.0, 900.0)
    b.ink(Ink.BLUE) { for (x in 0 until 25) if (abs(x - 12) <= w) { b.put(x, 22, 0.75); if (abs(x - 12) <= w - 2) b.put(x, 23, 0.4) } }
}

private fun iceCreamS(b: Buf, t: Double) { // an ice cream over the word: the ball wobbles, slips off and is gone
    val u = t % 1700
    b.ink(Ink.AMBER) { for (y in 4..7) for (x in 10 + (y - 4) / 2..14 - (y - 4) / 2) b.put(x, y, if ((x + y) % 2 == 0) 0.75 else 0.45) }
    val q = up(u, 650.0, 450.0)
    val x = 12.0 + (if (u in 300.0..650.0) (if (tk(u, 90.0) % 2 == 0) 1 else 0) else 0) + 5 * q
    if (q < 1) b.ink(Ink.PINK) { b.disc(x, 2.0 - 1.5 * q + 7 * q * q, 1.9, 0.9) } else b.ink(Ink.PINK) { for (k in 15..19) b.put(k, 7, 0.8); b.put(17, 6, 0.8) }
}

private fun iceCream(b: Buf, t: Double) {
    val s = pop(t)
    val cx = 10.0
    val cone = mask { x, y -> y in 12..23 && y >= 23 - 11 * s && abs(x - cx) <= (23.4 - y) * 0.44 }
    b.ink(Ink.AMBER) { b.shade(cone, 0.7); Grid.each { x, y -> if (cone[x, y] && ((x + y) % 4 == 0 || (x - y + 40) % 4 == 0)) b.set(x, y, 0.35) } }
    b.ink(Ink.AMBER) { b.shade(box(5, 11, 15, 12), 0.85, over = true) }
    // the ball: leans, slips, falls and is a puddle
    val lean = ease((t - 350) / 350)
    val fall = up(t, 700.0, 300.0)
    if (fall < 1) {
        val x = cx + 3.5 * lean + 5.0 * fall
        val y = 6.5 + 1.2 * lean + 13 * fall * fall
        b.front(Mask().circle(x, y, 4.7 * s).fill { xx, yy -> lean == 0.0 && yy == 10 && abs(xx - cx) <= 5 }, Ink.PINK, 0.75)
        if (t >= 140) b.ink(Ink.RED) { b.disc(x + 1 + 1.5 * lean, y - 5.0 + lean, 1.2, 1.0) }
        return
    }
    val w = 3.0 + 3.0 * up(t, 1000.0, 200.0)
    b.front(Mask().ellipse(18.0, 21.0, w, 1.9).circle(18.0, 19.6, 2.2), Ink.PINK, 0.75)
    b.ink(Ink.RED) { b.disc(18.0, 17.0, 1.1, 1.0) }
    val p = up(t, 1000.0, 350.0)
    if (p < 1) b.ink(Ink.PINK) { for (k in -2..2) b.dot(18 + k * 2.2 * p, 19 - 12 * p * (1 - p) - abs(k), 0.9 * (1 - p)) }
    b.ink(Ink.PINK) { b.put(13, 10, 0.8); b.put(14, 11, 0.9); b.put(14, 12 + rnd(2 * p), 0.8) } // what is left drips
}

// ---------- sorry: a bunch of flowers, a white flag

private val FLOWER_S = listOf("#.#", "###", "###", ".g.", "gg.")

private fun bouquetS(b: Buf, t: Double) { // flowers come up one after another under the word
    val u = t % 1600
    for ((i, c) in intArrayOf(Ink.ROSE, Ink.YELLOW, Ink.VIOLET).withIndex()) {
        val y = 19 + rnd(3 * (1 - up(u, i * 220.0, 180.0))) - (if (u > 800 && tk(u, 200.0) % 3 == i) 1 else 0)
        b.art(FLOWER_S, 7 + i * 4, y - (if (i == 1) 0 else 1), mapOf('#' to c, 'g' to Ink.GREEN), 0.8)
    }
}

private fun bouquet(b: Buf, t: Double) {
    val dy = rnd(13 * (1 - ease((t + 60) / 420)))
    b.ink(Ink.GREEN) {
        for ((x, y) in listOf(4 to 11, 20 to 11, 9 to 10, 15 to 10)) b.shade(Mask().ellipse(x.toDouble(), y + dy.toDouble(), 2.0, 1.3), 0.55)
        for ((x, y) in listOf(7 to 8, 12 to 6, 17 to 8)) b.soft(x.toDouble(), y + dy.toDouble(), 12.0, 16.0 + dy, 0.5)
    }
    for ((i, f) in listOf(Triple(6.0, 8.0, Ink.ROSE), Triple(18.0, 8.0, Ink.VIOLET), Triple(12.0, 5.0, Ink.YELLOW)).withIndex()) {
        val (x, y, c) = f
        val k = 0.55 + 0.45 * up(t, 350 + i * 170.0, 120.0)
        val petals = mask { xx, yy -> val dx = xx - x; val d = hypot(dx, yy - y - dy); d <= k * 3.9 && !(abs(abs(dx) - abs(yy - rnd(y) - dy)) < 0.6 && d > k * 2.4) }
        b.front(petals, c, 0.78)
        b.ink(if (c == Ink.YELLOW) Ink.ORANGE else Ink.CREAM) { for ((dx, dd) in listOf(0 to 0, 1 to 0, 0 to 1, -1 to 0, 0 to -1)) b.set(rnd(x) + dx, rnd(y) + dy + dd, if (dx == 0 && dd == 0) 0.1 else 0.95) }
    }
    val wrap = mask { x, y -> val yy = y - dy; yy in 11..23 && (if (yy <= 18) abs(x - 12) <= 7.5 - (yy - 11) * 0.95 else abs(x - 12) <= 1 + (yy - 18) * 0.7) && yy >= 11 + (2 - abs(abs(x - 12) - 4)).coerceAtLeast(0) / 2 }
    b.front(wrap, Ink.SKY, 0.5)
    Grid.each { x, y -> if (wrap[x, y] && y - dy in 12..17 && abs(abs(x - 12) - (17 - (y - dy)) * 0.55) < 0.5) b.ink(Ink.SKY) { b.set(x, y, 0.25) } }
    b.ink(Ink.RED) { for ((x, y) in listOf(12 to 18, 11 to 18, 13 to 18, 10 to 17, 14 to 17, 9 to 17, 15 to 17, 10 to 19, 14 to 19, 9 to 19, 15 to 19)) b.set(x, y + dy, 0.9) }
}

private fun flagS(b: Buf, t: Double) { // a little white flag waves over the word
    b.ink(Ink.BROWN) { for (y in 1..7) b.put(8, y, 0.7) }
    b.pen = Ink.WHITE
    for (x in 9..16) { val o = rnd(0.9 * sin((x - 8) * 0.75 - t / 110)); for (y in 2..5) b.put(x, y + (if (x < 10) 0 else o), if (o < 0) 0.95 else if (o > 0) 0.55 else 0.75) }
}

private fun flag(b: Buf, t: Double) {
    // it comes up from below, then waves
    val dy = rnd(20 * (1 - ease((t + 130) / 520)))
    val tilt = 0.10 * sin(t / 210)
    fun px(y: Int) = 5.0 + (24 - y) * tilt
    b.ink(Ink.BROWN) { for (y in 2 + dy..24) for (k in 0..1) b.put(rnd(px(y)) + k, y, 0.7 - 0.25 * k) }
    b.ink(Ink.AMBER) { b.put(rnd(px(2)), 1 + dy, 1.0); b.put(rnd(px(2)) + 1, 1 + dy, 0.8) }
    b.ink(Ink.WHITE) {
        for (k in 0..15) {
            val amp = 0.4 + k * 0.11
            val o = amp * sin(k * 0.5 - t / 105)
            val slope = cos(k * 0.5 - t / 105)
            for (y in 3..13) {
                val yy = rnd(y + o) + dy
                b.put(rnd(px(yy)) + 2 + k, yy, (0.68 - 0.3 * slope * min(1.0, k / 4.0)) * (if (y == 3) 1.15 else if (y == 13) 0.85 else 1.0))
            }
        }
    }
}

// ---------- smile: a tongue out with a wink, the Cheshire cat

private fun tongueS(b: Buf, t: Double) { // the word is a face: eyes over it, one winks, a tongue hangs out under it
    val wink = (t % 1400) > 500
    b.ink(Ink.YELLOW) {
        for (y in 3..5) for (x in 7..8) b.put(x, y, 0.85)
        if (wink) { b.put(15, 5, 0.85); b.put(16, 4, 0.85); b.put(17, 5, 0.85) } else for (y in 3..5) for (x in 16..17) b.put(x, y, 0.85)
        for (x in 7..17) b.put(x, if (x == 7 || x == 17) 18 else 19, 0.8)
    }
    val w = rnd(sin(t / 110))
    b.ink(Ink.ROSE) { for (y in 20..22) for (x in 11..14) b.put(x + (if (y > 20) w else 0), y, if (x == 12 && y < 22) 0.45 else 0.95); for (x in 12..13) b.put(x + w, 23, 0.95) }
}

private fun tongue(b: Buf, t: Double) {
    val face = Mask().circle(12.0, 11.0, 9.9 * pop(t))
    val out = up(t, 380.0, 130.0)
    val holes = Mask()
    if (t >= 140) {
        holes.add(Mask().ellipse(8.0, 8.0, 1.4, 2.3))
        if (out > 0) holes.cells(14, 9, 15, 8, 16, 7, 17, 7, 18, 8, 14, 8, 15, 7, 18, 9) else holes.add(Mask().ellipse(16.0, 8.0, 1.4, 2.3))
        holes.fill { x, y -> y in 13..14 && abs(x - 12) <= 6 - (y - 13) || (y == 12 && abs(x - 12) == 6) }
    }
    b.ink(Ink.YELLOW) { b.shade(face.cut(holes), 0.62, holes) }
    if (out == 0.0) return
    // the tongue drops out and wags
    val wag = if (t < 600) 0.0 else 1.8 * sin((t - 600) / 95)
    val len = 9.5 * out
    val m = mask { x, y -> val k = (y - 14) / 9.5; y in 14..rnd(14 + len) && abs(x - 12.5 - wag * k * k) <= (if (y >= 14 + len - 0.6) 1.6 else 2.9) }
    b.front(m, Ink.ROSE, 0.85)
    b.ink(Ink.RED) { for (y in 14..rnd(14 + len * 0.6)) b.set(rnd(12.5 + wag * ((y - 14) / 9.5).pow(2)), y, 0.35) }
}

private fun teeth(x: Int, y: Int, cx: Double, cy: Double, w: Double, h: Double): Double { // a wide toothy grin: brightness of a cell, 0 outside
    val u = (x - cx) / w
    if (abs(u) > 1) return 0.0
    val mid = cy - h * 1.7 * u * u
    val half = h * (1 - u * u).pow(0.45) + 0.5
    if (abs(y - mid) > half) return 0.0
    return if (Math.floorMod(x - rnd(cx), 3) == 2) 0.2 else 0.95
}

private fun cheshireS(b: Buf, t: Double) { // in the dark round the word: a cat's eyes over it, its grin under it, coming and going
    val v = 0.35 + 0.65 * abs(cos(t / 620))
    b.ink(Ink.LIME) { for (x0 in intArrayOf(5, 15)) { for (x in x0..x0 + 4) for (y in 3..5) if (y == 4 || x in x0 + 1..x0 + 3) b.put(x, y, v) } }
    val look = if (sin(t / 400) > 0) 1 else 3
    for (x0 in intArrayOf(5, 15)) for (y in 3..5) b.set(x0 + look, y, 0.0)
    b.ink(Ink.MAGENTA) { for ((x, y) in listOf(6 to 1, 7 to 1, 17 to 1, 18 to 2, 16 to 1, 8 to 1, 6 to 2)) b.put(x, y, 0.6 * v) }
    b.ink(Ink.WHITE) { for (y in 17..23) for (x in 4..20) { val k = teeth(x, y, 12.0, 21.0, 7.0, 1.3); if (k > 0) b.put(x, y, k * (1.3 - v).coerceIn(0.35, 1.0)) } }
}

private fun cheshire(b: Buf, t: Double) {
    // the grin hangs in the dark, the eyes open, the cat comes out round them and melts away again
    val cat = min(ease((t - 620) / 250), 1 - ease((t - 1250) / 250))
    val eyes = ease((t - 320) / 120)
    if (cat > 0.05) {
        val head = Mask().ellipse(12.0, 13.0, 10.8, 9.0).poly(2.5, 11.0, 3.0, 1.5, 10.0, 5.5).poly(21.5, 11.0, 21.0, 1.5, 14.0, 5.5)
        val stripes = mask { x, y -> head[x, y] && ((y in 4..7 && abs(x - 12) in intArrayOf(0, 3)) || (abs(x - 12) >= 8 && y in intArrayOf(11, 14))) }
        b.ink(Ink.MAGENTA) { b.shade(Mask().add(head).cut(stripes), 0.5 * cat, stripes) }
    }
    if (eyes > 0) for (cx in intArrayOf(7, 17)) {
        val e = Mask().ellipse(cx.toDouble(), 9.5, 2.7, 2.4 * eyes)
        b.off(wide(e))
        b.ink(Ink.LIME) { b.shade(e, 0.9, over = true) }
        val look = if (t < 900) -1 else if (t < 1150) 1 else 0
        for (y in 8..11) b.set(cx + look, y, 0.0)
    }
    val w = 9.4 * (0.35 + 0.65 * ease((t + 60) / 260))
    val grin = mask { x, y -> teeth(x, y, 12.0, 18.0, w, 2.0) > 0 }
    b.off(wide(grin))
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (grin[x, y]) b.set(x, y, teeth(x, y, 12.0, 18.0, w, 2.0)) } }
}
