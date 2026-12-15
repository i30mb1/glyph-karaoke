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
    Look(Pic.MISS, 1, "дни дней день недел* месяц* жду days week* wait* count*", ::daysS, ::days),
    Look(Pic.MISS, 2, "ноч* лун* вою выть волк* night* moon wolf howl*", ::wolfS, ::wolf),
    Look(Pic.MOM, 1, "сын* дочк* дочь дет* son daughter child*", ::penguinsS, ::penguins),
    Look(Pic.BROKEN, 1, "осколк* вдребезги стекл* piece* glass shatter*", ::vaseS, ::vase),
    Look(Pic.BROKEN, 2, "связ* цеп* рв* chain* connect* free", ::chainS, ::chain),
    Look(Pic.SAD, 1, "дожд* туч* слез* небо rain* cloud* tear*", ::cloudS, ::cloud),
    Look(Pic.SAD, 2, "лет* сладк* summer sweet", ::iceCreamS, ::iceCream),
    Look(Pic.SORRY, 1, "цвет* роз* букет* flower* rose*", ::bouquetS, ::bouquet),
    Look(Pic.SORRY, 2, "войн* сда* мир war fight* peace surrender", ::flagS, ::flag),
    Look(Pic.SMILE, 3, "шут* дурач* joke* silly fun funny", ::tongueS, ::tongue),
    Look(Pic.SMILE, 4, "кот* кош* ноч* темн* cat dark night", ::cheshireS, ::cheshire),
    Look(Pic.BABY, 4, "молок* пить пью milk drink* bottle", ::milkS, ::milk),
    Look(Pic.BABY, 5, "игр* play* shake* shaki* noise", ::rattleS, ::rattle),
    Look(Pic.BABY, 6, "лет* неб* fly* sky", ::storkS, ::stork),
    Look(Pic.BABY, 7, "букв* слов* abc word*", ::blocksS, ::blocks),
    Look(Pic.BABY, 8, "родил* born new", ::eggS, ::egg),
    Look(Pic.BABY, 9, "звезд* star* спокойной goodnight", ::mobileS, ::mobile),
    Look(Pic.FEEL, 4, "маск* игра* притвор* mask* pretend* fake", ::masksS, ::masks),
    Look(Pic.FEEL, 5, "мураш* дрож* трепет* кож* shiver* goosebump* chill* skin", ::bumpsS, ::bumps),
    Look(Pic.FEEL, 6, "вихр* кружит* ураган* ветер storm* hurricane* wind whirl*", ::twisterS, ::twister),
    Look(Pic.FEEL, 7, "сил* энерги* заряд* energy power* charge*", ::chargeS, ::charge),
    Look(Pic.FEEL, 8, "тян* притя* магнит* pull* magnet* attract*", ::magnetS, ::magnet),
    Look(Pic.FEEL, 9, "тяжел* легч* выбор* выбер* heavy weight* choose choice", ::scalesS, ::scales),
    Look(Pic.SMILE, 5, "море моря океан* волн* sea ocean wave*", ::dolphinS, ::dolphin),
    Look(Pic.SMILE, 6, "цирк* клоун* clown* circus", ::clownS, ::clown),
    Look(Pic.SMILE, 7, "пиш* напиш* смс text* message*", ::signsS, ::signs),
    Look(Pic.SMILE, 8, "сладк* праздник* танц* sweet cookie* christmas danc*", ::gingerS, ::ginger),
    Look(Pic.SMILE, 9, "мужчин* папа man men dad*", ::tashS, ::tash),
    Look(Pic.ALONE, 4, "остров* песок песк* island* sand", ::isleS, ::isle),
    Look(Pic.ALONE, 5, "пар* половин* pair half", ::sockS, ::sock),
    Look(Pic.ALONE, 6, "рыб* круг* стекл* fish circle* glass", ::fishS, ::fish),
    Look(Pic.ALONE, 7, "все толп* люд* ушли everyone everybody crowd* people gone", ::leftS, ::left),
    Look(Pic.ALONE, 8, "поле полях осен* стою field* autumn stand*", ::scarecrowS, ::scarecrow),
    Look(Pic.ALONE, 9, "уех* уезж* уед* чемодан* вокзал* leave leaving airport train", ::caseS, ::case),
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

// ---------- miss: a wolf howls at the moon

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

// ---------- broken: a vase in pieces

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

// ---------- miss: a calendar, the days crossed off one by one up to the one with a heart

private fun daysS(b: Buf, t: Double) { // a row of days under the word, crossed off up to a heart
    val k = tk(t % 1600, 160.0)
    b.ink(Ink.CREAM) { for (i in 0..5) b.put(5 + i * 2, 20, if (i < k) 0.9 else 0.3) }
    b.ink(Ink.RED) { b.sprite(HEART_3, 17, 19, if (k >= 6) (if (k % 2 == 0) 1.0 else 0.7) else 0.35) }
}

private fun days(b: Buf, t: Double) {
    val s = pop(t)
    val x0 = rnd(12 - 8 * s)
    val x1 = rnd(12 + 8 * s)
    val page = Mask().rect(x0, rnd(13 - 4 * s), x1, rnd(13 + 8 * s))
    val cells = Mask()
    if (t >= 140) for (r in 0..2) for (c in 0..3) cells.rect(5 + c * 4, 10 + r * 4, 7 + c * 4, 12 + r * 4)
    page.cut(cells)
    b.ink(Ink.CREAM) { b.shade(page, 0.45, cells) }
    b.ink(Ink.RED) { b.shade(Mask().rect(x0, rnd(13 - 8 * s), x1, rnd(13 - 5 * s)), 0.8, over = true) }
    if (t < 140) return
    b.ink(Ink.SILVER) { for (x in intArrayOf(8, 16)) for (y in 3..6) b.set(x, y, if (y < 5) 0.9 else 0.5) } // the rings it hangs on
    val n = tk(t - 220, 95.0)
    b.ink(Ink.SKY) {
        for (i in 0 until 11) if (i <= n) {
            val x = 5 + i % 4 * 4
            val y = 10 + i / 4 * 4
            for ((dx, dy) in listOf(0 to 0, 2 to 0, 1 to 1, 0 to 2, 2 to 2)) b.set(x + dx, y + dy, if (i == n) 1.0 else 0.65)
        }
    }
    // the day they meet
    val come = n >= 11
    b.ink(Ink.RED) { for (r in 0..2) for (c in 0..2) if (HEART_3[r][c] == '#') b.set(17 + c, 18 + r, if (come && tk(t, 130.0) % 2 == 0) 1.0 else 0.75) }
    if (come) b.ink(Ink.YELLOW) { for ((x, y) in listOf(16 to 17, 20 to 17, 16 to 21, 20 to 21)) b.set(x, y, 0.95) }
}

// ---------- mom: a penguin and her chick, which looks out from under her

private val PENGUIN_S = listOf(".bbb.", "bwowb", "bwwwb", "bwwwb", ".bbb.", ".o.o.")
private val CHICK_S = listOf(".s.", "sos", "sss", "o.o")

private fun penguinsS(b: Buf, t: Double) { // a penguin waddles under the word, her chick after her
    val k = tk(t, 260.0)
    val keys = mapOf('b' to Ink.BLUE, 'o' to Ink.AMBER, 's' to Ink.SILVER)
    val x = 8 + (if (k % 2 == 0) 0 else 1)
    b.art(PENGUIN_S, x, 18, keys, 0.5)
    b.art(PENGUIN_S, x, 18, mapOf('w' to Ink.WHITE), 0.95)
    b.art(CHICK_S, 15, 20 - (if (k % 2 == 0) 1 else 0), keys, 0.7)
}

private fun penguins(b: Buf, t: Double) {
    val s = pop(t)
    val out = ease((t - 450) / 350)
    val look = t in 600.0..1250.0 // she looks down at it
    b.ink(Ink.AMBER) { b.shade(Mask().ellipse(8.0, 22.0, 2.6 * s, 1.0).ellipse(16.0, 22.0, 2.6 * s, 1.0), 0.8) }
    val flap = if (t > 1250 && tk(t, 110.0) % 2 == 0) 1.5 else 0.0
    val coat = Mask().ellipse(12.0, 12.0, 6.8 * s, 10.4 * s)
        .ellipse(12 - 7.0 * s - flap * 0.4, 13.0 - flap, 1.6, 4.6 * s).ellipse(12 + 7.0 * s + flap * 0.4, 13.0 - flap, 1.6, 4.6 * s)
    b.ink(Ink.BLUE) { b.shade(coat, 0.36, over = true) }
    if (t < 140) return
    val dy = if (look) 1 else 0
    b.ink(Ink.WHITE) { b.shade(Mask().ellipse(12.0, 15.5, 4.7, 6.2).circle(9.8, 7.0 + dy, 2.4).circle(14.2, 7.0 + dy, 2.4), 0.8, over = true) }
    for (x in intArrayOf(10, 14)) { b.set(x, 7 + dy, 0.0); if (!look) b.set(x, 6, 0.0) }
    b.ink(Ink.AMBER) { for ((x, y) in listOf(11 to 9, 12 to 9, 13 to 9, 12 to 10)) b.set(x, y + dy, 1.0) }
    if (out <= 0) return
    // the chick comes up in front of her, blinks and hops
    val hop = if (t > 1250 && tk(t, 110.0) % 2 == 0) 1 else 0
    val cy = 27.0 - 8 * out - hop
    val chick = Mask().circle(12.0, cy, 3.3).ellipse(12.0, cy + 3.2, 3.8, 3.0)
    b.front(chick, Ink.SILVER, 0.5)
    b.ink(Ink.WHITE) { b.shade(Mask().circle(10.8, cy, 1.5).circle(13.2, cy, 1.5), 0.95, over = true) }
    val y = rnd(cy)
    if (t % 900 > 100) for (x in intArrayOf(11, 13)) b.set(x, y, 0.0)
    b.ink(Ink.AMBER) { b.set(12, y + 1, 1.0) }
}

// ---------- broken: a chain is pulled tight and its middle link snaps

private fun link(cx: Double, cy: Double, rx: Double, ry: Double, w: Double) = mask { x, y ->
    ((x - cx) / rx).pow(2) + ((y - cy) / ry).pow(2) <= 1 && ((x - cx) / (rx - w)).pow(2) + ((y - cy) / (ry - w)).pow(2) > 1
}

private val LINK_S = listOf(".####.", "#....#", ".####.")

private fun chainS(b: Buf, t: Double) { // a little chain under the word snaps in the middle
    val u = t % 1600
    val gone = u > 650
    val d = if (gone) min(2, 1 + tk(u - 650, 120.0)) else 0
    b.pen = Ink.SILVER
    b.sprite(LINK_S, 4 - d, 19, 0.6); b.sprite(LINK_S, 15 + d, 19, 0.6)
    if (!gone) b.sprite(listOf("######"), 10, 20, if (u > 400) 1.0 else 0.8)
    else {
        b.put(10 - d, 20, 0.8); b.put(15 + d, 20, 0.8)
        if (u < 1000) b.ink(Ink.YELLOW) { b.plus(12, 20, 1 - (u - 650) / 400) }
    }
}

private fun chain(b: Buf, t: Double) {
    val s = pop(t)
    val snap = 700.0
    val pull = if (t in 300.0..snap) (if (tk(t, 60.0) % 2 == 0) 1 else 0) else 0
    val q = ease((t - snap) / 260)
    val d = 2.6 * q
    b.pen = Ink.SILVER
    b.shade(link(3.5 - d - pull, 12 + 2 * q, 5.8 * s, 4.8 * s, 2.5), 0.55)
    b.shade(link(20.5 + d + pull, 12 + 2 * q, 5.8 * s, 4.8 * s, 2.5), 0.55)
    val mid = link(12.0, 12.0, 6.6 * s, 5.4 * s, 2.7)
    if (t < snap) { b.front(mid, if (pull == 1) Ink.ORANGE else Ink.SILVER, 0.85); return }
    // the two halves of the link fly apart and fall a little
    val fall = rnd(5 * q * q)
    val go = rnd(3 * q) + 1
    b.front(mask { x, y -> x < 12 && mid[x, y] }.shift(-go, fall), Ink.SILVER, 0.85)
    b.front(mask { x, y -> x > 12 && mid[x, y] }.shift(go, fall), Ink.SILVER, 0.85)
    if (t < snap + 120) b.ink(Ink.YELLOW) { b.disc(12.0, 12.0, 3.0, 1.0) }
    b.ink(Ink.YELLOW) {
        for (i in 0 until 8) {
            val a = i * PI / 4 + 0.3
            val r = 2 + (t - snap) / 75
            val v = 1 - (t - snap) / 900
            if (v > 0) b.dot(12 + r * cos(a), 12 + r * sin(a) * 0.9 + fall * 0.5, v)
        }
    }
}

// ========== round two: baby, feel, smile and alone up to ten looks each, each in another manner of drawing

/** A disc at ([cx], [cy]) with [draw] in its own turned axes: u along, v across, turned by [a]. */
private fun turned(cx: Double, cy: Double, a: Double, on: (u: Double, v: Double) -> Boolean) = mask { x, y ->
    on((x - cx) * cos(a) + (y - cy) * sin(a), -(x - cx) * sin(a) + (y - cy) * cos(a))
}

/** A lit disc the whole matrix wide, for dark shapes in front of it. */
private fun Buf.lamp(rgb: Int, v: Double, r: Double) = ink(rgb) { shade(Mask().circle(12.0, 12.0, r), v) }

private fun Buf.dark(m: Mask, v: Double = 0.0) = Grid.each { x, y -> if (m[x, y]) set(x, y, v) }

// ---------- baby: a bottle, a rattle, a stork, letter blocks, an egg, a mobile over the cot

private val BOTTLE_S = listOf("..c..", ".ppp.", "iiiii", "i...i", "i...i", "i...i", "iiiii")

private fun milkS(b: Buf, t: Double) { // a bottle over the word, the milk goes down
    b.art(BOTTLE_S, 10, 0, mapOf('c' to Ink.CREAM, 'p' to Ink.PINK, 'i' to Ink.ICE), 0.6)
    val n = tk(t % 1600, 400.0)
    b.ink(Ink.WHITE) { for (y in 3 + n..5) for (x in 11..13) b.put(x, y, 1.0) }
}

private fun milk(b: Buf, t: Double) {
    val s = pop(t)
    val gulp = t > 300 && (t - 300) % 280 < 120
    b.ink(Ink.CREAM) { b.shade(Mask().ellipse(12.0, if (gulp) 3.6 else 3.0, 1.9, if (gulp) 1.8 else 2.6).rect(9, 5, 15, 5), 0.85) }
    b.ink(Ink.PINK) { b.shade(Mask().rect(rnd(12 - 5 * s), 7, rnd(12 + 5 * s), 8), 0.8) }
    val glass = box(rnd(12 - 6 * s), 10, rnd(12 + 6 * s), 23)
    b.ink(Ink.ICE) { Grid.each { x, y -> if (glass[x, y] && !(glass[x - 1, y] && glass[x + 1, y] && glass[x, y - 1] && glass[x, y + 1])) b.put(x, y, 0.5) } }
    val top = 12 + rnd(7 * up(t, 300.0, 1200.0))
    val milk = mask { x, y -> x in 8..16 && y in top..21 && !(y == top && gulp && x % 3 == 0) }
    b.ink(Ink.WHITE) { b.shade(milk, 0.85) }
    for (y in intArrayOf(13, 16, 19)) for (x in 14..16) if (milk[x, y]) b.set(x, y, 0.1) else b.ink(Ink.ICE) { b.put(x, y, 0.45) } // the marks
    if (t > 300) b.ink(Ink.SKY) { for (k in 0..1) { val q = ((t + k * 300) % 600) / 600; val y = rnd(21 - q * (21 - top)); if (y > top) b.set(10 + k * 2, y, 0.3) } }
}

private fun rattleS(b: Buf, t: Double) { // a rattle over the word shakes
    val d = if (tk(t, 130.0) % 2 == 0) 0 else 1
    b.ink(Ink.CYAN) { b.sprite(listOf(".####.", "######", "#.##.#", ".####."), 12 + d, 0, 0.85) }
    b.ink(Ink.YELLOW) { for ((x, y) in listOf(12 to 4, 11 to 5, 9 to 5, 10 to 5, 8 to 6, 10 to 7, 9 to 7)) b.put(x + d, y, 0.75) }
    b.ink(Ink.WHITE) { for (x in intArrayOf(10 - d, 19 + d)) for (y in 1..2) b.put(x, y, 0.8) }
}

private fun rattle(b: Buf, t: Double) {
    val s = pop(t)
    val shake = t > 200
    val side = if (tk(t - 200, 140.0) % 2 == 0) 1 else -1
    val a = if (shake) 0.3 * side else 0.0
    fun part(on: (Double, Double) -> Boolean) = turned(12.0, 20.5, a) { u, v -> on(u / s, v / s) }
    b.ink(Ink.YELLOW) {
        b.shade(part { u, v -> abs(u) <= 1.1 && v in -7.0..-2.0 }, 0.75)
        b.shade(part { u, v -> hypot(u, v - 0.3) in 1.2..3.2 }, 0.85)
    }
    // two halves with a dark seam
    b.ink(Ink.CYAN) { b.shade(part { u, v -> hypot(u, v + 13.4) <= 7.0 && v + 13.4 < -0.7 }, 0.75) }
    b.ink(Ink.PINK) { b.shade(part { u, v -> hypot(u, v + 13.4) <= 7.0 && v + 13.4 > 0.7 }, 0.75) }
    if (shake) b.ink(Ink.WHITE) { // the sound on the side it has left
        for (k in 0..1) for (dy in -3..3) b.dot(12 - side * (6.0 + 2.6 * k - 0.14 * dy * dy), 8.0 + dy, 0.9 - 0.35 * k)
    }
}

private val STORK_S = listOf(".....ww...", "ww...wwoo.", ".wwwwww.o.", "r.www...bb", "........bb")
private val STORK_S2 = listOf(".....ww...", ".....wwoo.", ".wwwwww.o.", "rwwww...bb", ".ww.....bb")

private fun storkS(b: Buf, t: Double) { // a stork with its bundle flaps over the word
    b.art(if (tk(t, 180.0) % 2 == 0) STORK_S else STORK_S2, 7 + rnd(1.5 * sin(t / 500)), 1, mapOf('w' to Ink.WHITE, 'o' to Ink.ORANGE, 'r' to Ink.RED, 'b' to Ink.PINK), 0.85)
}

private fun stork(b: Buf, t: Double) {
    val dx = -9 * (1 - ease((t + 120) / 420))
    val beat = sin(t / 85)
    val y = 9 - 0.8 * beat
    b.ink(Ink.RED) { b.soft(4 + dx, y + 1.5, -1 + dx, y + 2.5, 0.8) }
    // the bundle hangs from the beak and swings
    val bx = 18.5 + dx + 0.9 * sin(t / 190)
    b.ink(Ink.PINK) { b.shade(Mask().circle(bx, y + 9.5, 3.9).poly(bx - 1.5, y + 6.0, bx + 1.5, y + 6.0, 21 + dx, y + 1.0, 20 + dx, y + 1.0), 0.7) }
    if (t > 500) { // a little face in it
        b.ink(Ink.SKIN) { b.shade(Mask().circle(bx, y + 9.0, 2.2), 0.95, over = true) }
        for (k in intArrayOf(-1, 1)) b.set(rnd(bx + k), rnd(y + 9), 0.0)
    }
    val far = Mask().poly(9 + dx, y, 13 + dx, y, 7 + dx, y - 8 * beat, 4 + dx, y - 7 * beat)
    val body = Mask().ellipse(9 + dx, y + 0.5, 5.6, 2.7).seg(13 + dx, y, 17 + dx, y - 3.5, 2.6).circle(17.5 + dx, y - 4.0, 2.2)
    val eye = Mask().cells(rnd(18 + dx), rnd(y - 4))
    b.front(body, Ink.WHITE, 0.7, eye)
    b.front(far, Ink.SILVER, 0.85)
    b.ink(Ink.ORANGE) { b.shade(Mask().poly(19.5 + dx, y - 4.8, 23.5 + dx, y - 0.8, 22.5 + dx, y - 0.2, 19.0 + dx, y - 2.8), 0.95, over = true) }
}

private fun blocksS(b: Buf, t: Double) { // three letter blocks under the word hop by turns
    val k = tk(t, 260.0) % 3
    for ((i, rgb) in listOf(Ink.RED, Ink.YELLOW, Ink.CYAN).withIndex()) {
        val x = 6 + i * 5
        val y = 18 + (if (i == k) 0 else 1)
        b.ink(rgb) { for (yy in y..y + 3) for (xx in x..x + 3) if (!((xx == x + 1 || xx == x + 2) && yy == y + 2) || i == 1) b.put(xx, yy, if (i == k) 0.95 else 0.6) }
    }
}

private fun blocks(b: Buf, t: Double) {
    fun block(c: Char, x: Int, y: Int, rgb: Int) {
        val body = Mask().rect(x, y, x + 8, y + 8)
        val hole = Mask()
        val g = Font.glyph(c) ?: return
        val x0 = x + (9 - g[0].length + 1) / 2
        for (r in g.indices) for (k in g[r].indices) if (g[r][k] == '#') hole[x0 + k, y + 1 + r] = true
        b.front(body, rgb, 0.7, hole)
    }
    fun fall(from: Double) = if (t < from) 30 else rnd(22 * (1 - up(t, from, 200.0)).pow(2)) + (if (t - from in 200.0..280.0) -1 else 0)
    block('A', 3, 13 - fall(-60.0), Ink.RED)
    block('B', 13, 13 - fall(140.0), Ink.CYAN)
    val tumble = if (t > 1200 && tk(t, 100.0) % 2 == 0) 1 else 0
    block('C', 8 + tumble, 3 - fall(380.0), Ink.YELLOW)
}

private val EGG_S = listOf("..###..", ".#####.", "#######", "#######", "#######", ".#####.")

private fun eggS(b: Buf, t: Double) { // an egg over the word rocks, its top lifts, a chick looks out
    val u = t % 1700
    if (u < 700) { b.ink(Ink.CREAM) { b.sprite(EGG_S, 9 + (if (tk(u, 110.0) % 4 == 1) 1 else if (tk(u, 110.0) % 4 == 3) -1 else 0), 1, 0.75) }; return }
    b.ink(Ink.CREAM) { b.sprite(listOf("#######", ".#####."), 9, 5, 0.75); b.sprite(listOf(".###."), 10, 0, 0.75) }
    b.ink(Ink.YELLOW) { b.sprite(listOf("#####", "#.#.#", "#####"), 10, 1, 0.9) }
    b.ink(Ink.ORANGE) { b.set(12, 3, 1.0) }
}

private fun egg(b: Buf, t: Double) {
    val s = pop(t)
    val open = t >= 800
    val rock = if (t in 250.0..800.0) (if (tk(t, 80.0) % 2 == 0) 1 else -1) * (if (tk(t, 260.0) % 2 == 0) 1 else 0) else 0
    val shell = mask { x, y -> val r = if (y < 14) 10.6 else 8.6; ((x - 12.0 - rock) / (8.0 * s)).pow(2) + ((y - 14.0) / (r * s)).pow(2) <= 1 }
    fun zig(x: Int) = 13 + intArrayOf(0, 1, 2, 1)[(x + 40) % 4]
    if (!open) {
        b.ink(Ink.CREAM) { b.shade(shell, 0.7) }
        val n = rnd(18 * up(t, 350.0, 400.0)) // the crack runs across
        for (x in 3 until 3 + n) if (shell[x, zig(x)]) b.set(x, zig(x), 0.0)
        return
    }
    // the chick stands up in the lower half, the top on its head
    val lift = rnd(6 * ease((t - 800) / 160))
    val cheep = t > 1050 && tk(t, 130.0) % 2 == 0
    val head = Mask().circle(12.0, 17.0 - lift, 6.2)
    val eyes = Mask().cells(9, 15 - lift, 9, 16 - lift, 15, 15 - lift, 15, 16 - lift)
    b.ink(Ink.YELLOW) { b.shade(head.cut(eyes), 0.85, eyes) }
    b.front(Mask().cells(11, 17 - lift, 12, 17 - lift, 13, 17 - lift, 12, 18 - lift + (if (cheep) 1 else 0)), Ink.ORANGE, 1.0)
    b.front(mask { x, y -> shell[x, y] && y > zig(x) }, Ink.CREAM, 0.65)
    b.front(mask { x, y -> shell[x, y + lift + 1] && y + lift + 1 < zig(x) - 3 }, Ink.CREAM, 0.65)
}

private val TOYS = listOf(
    listOf("..#..", ".###.", "#####", ".###.", ".#.#.") to Ink.YELLOW, HEART_5 to Ink.RED,
    listOf(".###.", "##...", "##...", "##...", ".###.") to Ink.CREAM, listOf(".###.", "#####", "#####", ".###.", "..#..") to Ink.CYAN,
)

private fun mobileS(b: Buf, t: Double) { // toys hang on strings over the word and sway
    for ((i, x) in intArrayOf(5, 11, 17).withIndex()) {
        val y = intArrayOf(2, 1, 2)[i]
        val d = if (sin(t / 260 + i) > 0.3) 1 else 0
        b.ink(TOYS[i].second) { b.sprite(TOYS[i].first, x - 1, y + d, 0.8) }
    }
    b.ink(Ink.SILVER) { for (x in 9..15) b.put(x, 0, 0.5) }
}

private fun mobile(b: Buf, t: Double) { // seen from the cot, right below it
    val a = t / 520
    b.ink(Ink.SILVER) { for (k in 0..3) b.soft(12.0, 12.0, 12 + 8 * cos(a + k * PI / 2), 12 + 8 * sin(a + k * PI / 2), 0.4) }
    for (k in 0..3) {
        val x = rnd(12 + 8.2 * cos(a + k * PI / 2)) - 2
        val y = rnd(12 + 8.2 * sin(a + k * PI / 2)) - 2
        val m = Mask()
        val (rows, rgb) = TOYS[k]
        for (r in rows.indices) for (c in rows[r].indices) if (rows[r][c] == '#') m[x + c, y + r] = true
        b.front(m, rgb, 0.9)
    }
    b.front(Mask().circle(12.0, 12.0, 2.3), Ink.WHITE, 0.8)
    b.set(12, 12, 0.0)
}

// ---------- feel: a theatre mask, goosebumps, a whirlwind, a battery, a magnet, scales

private val GLAD_S = listOf("#####", "#.#.#", "#####", "#...#", ".###.")
private val GRIM_S = listOf("#####", "#.#.#", "##.##", "#.#.#", ".###.")

private fun masksS(b: Buf, t: Double) { // two masks over the word, a glad one and a sad one, light by turns
    val k = tk(t, 450.0) % 2 == 0
    b.ink(Ink.AMBER) { b.sprite(GLAD_S, 6, 2, if (k) 0.95 else 0.35) }
    b.ink(Ink.SKY) { b.sprite(GRIM_S, 14, 2, if (k) 0.35 else 0.95) }
}

private fun masks(b: Buf, t: Double) { // one mask: it laughs, turns round and weeps
    val turn = clamp((t - 700) / 320, 0.0, 1.0)
    val glad = turn < 0.5
    val w = max(0.12, abs(cos(turn * PI))) * pop(t)
    fun at(x: Int) = (x - 12) / w
    val face = mask { x, y -> val u = abs(at(x)); y in 3..21 && u <= 9.2 && (y < 12 || hypot(u, (y - 12.0)) <= 9.4) && !(y == 3 && u > 8) }
    val holes = mask { x, y ->
        val u = at(x)
        val e = abs(u)
        if (glad) (e in 2.6..6.6 && y in 8..10 && y - 8 >= 2 - 2 * (1 - ((e - 4.6) / 2.0).pow(2))) || (y >= 14 && e <= 6 && hypot(u, (y - 12.5) * 1.15) <= 6.2)
        else (e in 2.6..6.6 && y in 8..11 && y - 8 >= (e - 2.6) * 0.7 && y - 8 <= 1.6 + (e - 2.6) * 0.5) || (e <= 5 && y in 14..19 && abs(hypot(u, (y - 20.0)) - 4.8) < 1.1)
    }
    b.ink(if (glad) Ink.AMBER else Ink.SKY) { b.shade(Mask().add(face).cut(holes), 0.72, holes) }
    if (turn >= 1) b.ink(Ink.ICE) { val q = ((t - 1020) % 500) / 500; val x = 17; val y = rnd(12 + q * 8); b.dark(wide(Mask().cells(x, y, x, y + 1))); b.set(x, y, 1.0); b.set(x, y + 1, 1.0) }
}

private fun bumpsS(b: Buf, t: Double) { // rows of dots round the word, a shiver runs along them
    for (x in 3..21 step 3) for (y in intArrayOf(3, 6, 18, 21)) {
        val xx = x + (if (y == 6 || y == 18) 1 else 0)
        val w = (0.5 + 0.5 * sin(xx * 0.45 - t / 130)).pow(2)
        b.put(xx, y, 0.35 + 0.65 * w)
        if (w > 0.45) { b.put(xx + 1, y, w); b.put(xx, y - 1, w); b.put(xx + 1, y - 1, w) }
    }
}

private fun bumps(b: Buf, t: Double) { // goosebumps: skin close up, every touch sends a shiver through the dots
    val touch = t % 850
    for (r in -3..3) for (c in -3..3) {
        val x = 12.0 + c * 4
        val y = 12.0 + r * 4
        val d = hypot(x - 12, y - 12)
        val w = kotlin.math.exp(-((d - touch / 42 + 1) / 3.4).pow(2))
        b.ink(if (w > 0.4) Ink.ROSE else Ink.SKIN) { b.disc(x, y, 0.25 + 1.45 * w, 0.4 + 0.6 * w) }
    }
}

private fun twisterS(b: Buf, t: Double) { // a little whirlwind dances over the word
    val cx = 12 + 2.5 * sin(t / 500)
    b.ink(Ink.ICE) {
        for ((y, w) in listOf(0 to 4, 2 to 4, 4 to 2, 6 to 1)) {
            val x = cx + 0.9 * sin(t / 110 + y)
            for (k in -w..w) b.put(rnd(x + k), y, if (Math.floorMod(k - tk(t, 70.0), 4) == 0) 1.0 else 0.6)
        }
        b.put(rnd(cx + 4 * cos(t / 130)), 5, 0.9)
    }
}

private fun twister(b: Buf, t: Double) {
    val cx = 12 + 1.6 * sin(t / 330)
    b.ink(Ink.ICE) {
        for (k in 0..6) { // rings one under another, narrower and narrower, each swaying after the one above
            val y = 2.0 + k * 3
            val w = intArrayOf(8, 10, 8, 6, 5, 3, 2)[k] * min(1.0, 0.4 + t / 250)
            val x = cx + (0.4 + 0.22 * k) * sin(t / 120 - k * 0.8)
            for (xx in flr(x - w)..flr(x + w + 1)) {
                val u = (xx - x) / w
                if (abs(u) > 1) continue
                val spin = 0.5 + 0.5 * cos(u * 4.5 - t / 55 + k)
                b.put(xx, rnd(y - 0.9 * (1 - u * u) + 0.5), 0.5 + 0.5 * spin)
                b.put(xx, rnd(y + 0.9 * (1 - u * u) + 0.5), 0.6 + 0.4 * spin)
            }
        }
    }
    // what it has picked up flies round it
    for (k in 0..2) {
        val a = t / 150 + k * 2.1
        val m = Mask().rect(rnd(cx + 10 * cos(a)), 8 + k * 4, rnd(cx + 10 * cos(a)) + 1, 9 + k * 4)
        if (sin(a) > -0.2) b.front(m, if (k == 1) Ink.RED else Ink.AMBER, 1.0)
    }
    b.ink(Ink.BROWN) { for (k in 0..5) { val q = ((t + k * 97) % 400) / 400; b.dot(12 + (k - 2.5) * 3.2 * (0.5 + q), 23 - 3 * q * (1 - q) * 3, 0.9 * (1 - q)) } }
}

private val CHARGE = intArrayOf(Ink.RED, Ink.AMBER, Ink.YELLOW, Ink.LIME)

private fun chargeS(b: Buf, t: Double) { // a battery under the word fills up
    val n = min(4, tk(t % 1700, 300.0))
    b.ink(Ink.SILVER) { for (x in 6..17) { b.put(x, 18, 0.6); b.put(x, 22, 0.6) }; for (y in 18..22) { b.put(6, y, 0.6); b.put(17, y, 0.6) }; b.put(18, 19, 0.6); b.put(18, 20, 0.6); b.put(18, 21, 0.6) }
    for (k in 0..3) if (k < n || k == n && tk(t, 150.0) % 2 == 0) b.ink(CHARGE[min(3, max(0, n - 1))]) { for (y in 19..21) for (x in 0..1) b.put(8 + k * 2 + x, y, if (x == 0) 1.0 else 0.8) }
}

private fun charge(b: Buf, t: Double) {
    val full = t > 1050
    val flash = full && tk(t - 1050, 130.0) % 2 == 0
    val n = min(4, 1 + tk(max(0.0, t - 150), 230.0))
    val rgb = CHARGE[n - 1]
    val shell = mask { x, y -> x in 1..21 && y in 6..18 && !(x in 3..19 && y in 8..16) && !((x == 1 || x == 21) && (y == 6 || y == 18)) }
    b.ink(Ink.SILVER) { b.shade(shell.rect(22, 10, 23, 14), if (flash) 0.9 else 0.6) }
    if (!full) {
        for (k in 0 until 4) if (k < n - 1 || k == n - 1) b.ink(rgb) { b.shade(Mask().rect(4 + k * 4, 9, 6 + k * 4, 15), if (k == n - 1 && tk(t, 110.0) % 2 == 0) 0.45 else 0.85) }
        return
    }
    val bolt = Mask()
    for ((r, s) in listOf("....##.", "...##..", "..###..", ".#####.", "..####.", "..###..", "..##...", ".##....").withIndex()) for (c in s.indices) if (s[c] == '#') bolt[8 + c, 8 + r] = true
    b.ink(Ink.LIME) { b.shade(Mask().rect(4, 9, 18, 15), if (flash) 0.4 else 0.25) }
    b.front(bolt, Ink.WHITE, 1.0)
}

private fun magnetS(b: Buf, t: Double) { // a magnet under the word pulls a heart to itself
    val u = t % 1300
    b.ink(Ink.RED) { b.sprite(listOf(".####", "##...", "#....", "##...", ".####"), 5, 18, 0.8) }
    b.ink(Ink.WHITE) { b.put(10, 18, 1.0); b.put(10, 22, 1.0) }
    b.ink(Ink.PINK) { b.sprite(HEART_3, rnd(17 - 6 * up(u, 250.0, 450.0).pow(2)), 19, 0.95) }
}

private fun magnet(b: Buf, t: Double) {
    val s = pop(t)
    val on = t > 250
    val q = up(t, 350.0, 450.0).pow(2.2)
    val stuck = q >= 1
    val jolt = if (t in 800.0..880.0) -1 else 0
    val body = mask { x, y -> val d = hypot(x - 9.0 - jolt, y - 12.0); (x - jolt <= 9 && d in 3.6..9.2 * s) || (x - jolt in 9..13 && abs(y - 12.0) in 3.6..9.2 * s) }
    b.ink(Ink.RED) { b.shade(body, 0.72) }
    b.ink(Ink.WHITE) { b.shade(mask { x, y -> x - jolt in 15..17 && abs(y - 12.0) in 3.6..9.2 * s }, 0.85) }
    if (!on) return
    val hx = rnd(26 - 12 * q) + jolt
    if (!stuck) b.ink(Ink.SKY) { // the pull: arcs running to the poles
        for (k in 0..1) { val p = ((t + k * 150) % 300) / 300; for (sgn in intArrayOf(-1, 1)) for (j in 0..2) b.dot(23 - p * 4 - j * 0.3, 12 + sgn * (4.0 + j * 1.4 + p), 0.8 * p) }
    }
    val heart = mask { x, y -> val px = (x - hx) / 3.2; val py = -(y - 12.3) / 3.2; (px * px + py * py - 1).pow(3) - px * px * py * py * py <= 0 }
    b.ink(Ink.PINK) { b.shade(heart, if (stuck && tk(t, 170.0) % 2 == 0) 1.0 else 0.8, over = true) }
}

private fun scalesS(b: Buf, t: Double) { // scales under the word: the heart outweighs
    val d = if (t % 1500 < 500) -1 else if (t % 1500 < 600) 0 else 1
    b.ink(Ink.SILVER) {
        for (y in 17..22) b.put(12, y, 0.7)
        for (x in 10..14) b.put(x, 23, 0.7)
        for (x in 7..17) b.put(x, 18 + (if (x < 10) d else if (x > 14) -d else 0), 0.7)
        for (k in -1..1) { b.put(7 + k, 22 + min(0, d), 0.7); b.put(17 + k, 22 + min(0, -d), 0.7) }
    }
    b.ink(Ink.RED) { b.sprite(HEART_3.take(2), 6, 20 + min(0, d), 1.0) }
    b.ink(Ink.AMBER) { b.put(17, 21 + min(0, -d), 1.0); b.put(17, 20 + min(0, -d), 1.0) }
}

private fun scales(b: Buf, t: Double) { // thin lines: the weight holds its pan down till the heart drops on the other
    val hit = 420.0
    val u = t - hit
    val tilt = if (u < 0) -3.2 else 3.2 - 6.4 * kotlin.math.exp(-u / 110) * cos(u / 75)
    b.ink(Ink.SILVER) {
        b.shade(Mask().rect(11, 3, 13, 20).rect(8, 21, 16, 22), 0.6)
        b.soft(5.0, 5 + tilt * 0.8, 19.0, 5 - tilt * 0.8, 1.0)
        b.soft(5.0, 6 + tilt * 0.8, 19.0, 6 - tilt * 0.8, 0.5)
    }
    for (s in intArrayOf(-1, 1)) {
        val x = 12.0 + s * 7
        val top = 5 - s * tilt * 0.8
        val y = rnd(top + 10)
        b.ink(Ink.SILVER) { b.soft(x, top, x - 4, y.toDouble(), 0.4); b.soft(x, top, x + 4, y.toDouble(), 0.4) }
        b.front(mask { xx, yy -> yy in y..y + 2 && abs(xx - x) <= 4 - (yy - y) * 1.2 }, Ink.SILVER, 0.85)
        if (s == 1) b.front(Mask().rect(17, y - 4, 21, y - 1).rect(18, y - 6, 20, y - 5), Ink.AMBER, 0.7)
        else {
            val hy = y - 5 - (if (u < 0) 14 * (1 - (max(0.0, t) / hit).pow(2)) else 0.0)
            val h = Mask()
            for (r in HEART_5.indices) for (c in 0..4) if (HEART_5[r][c] == '#') h[3 + c, rnd(hy) + r] = true
            b.front(h, Ink.RED, 1.0)
        }
    }
}

// ---------- smile: a dolphin, a clown, two signs that make a face, a gingerbread man, a moustache

private val DOLPHIN_S = listOf("....#....", "..#####..", ".#######.", "###..####", "#......#.")

private fun dolphinS(b: Buf, t: Double) { // a dolphin leaps over the word, the waves under it
    val q = (t % 1100) / 1100
    b.ink(Ink.SKY) { b.sprite(DOLPHIN_S, rnd(1 + 14 * q), rnd(3 - 10 * q * (1 - q)), 0.85) }
    b.ink(Ink.BLUE) { for (x in 5..19) b.put(x, 20 + (if (sin(x * 0.9 + t / 190) > 0) 0 else 1), 0.75) }
}

private fun dolphin(b: Buf, t: Double) { // leaps across the sea, and back again
    val u0 = t / 830
    val back = u0 >= 1
    val q = if (back) (u0 - 1) * 1.04 else 0.26 + u0 * 0.8
    val cx = 1 + 22 * q
    val cy = 22 - 50 * q * (1 - q)
    val a = kotlin.math.atan2(-50 * (1 - 2 * q), 22.0) * 0.8
    fun side(m: Mask) = if (back) mask { x, y -> m[24 - x, y] } else m
    val body = turned(cx, cy, a) { u, v0 ->
        val v = v0 - 0.035 * u * u
        (u in -8.0..7.0 && abs(v) <= 3.5 * (1 - ((u - 1.5) / 9.5).pow(2)).coerceAtLeast(0.0).pow(0.8)) || (u in 5.0..10.0 && abs(v - 0.6) <= 0.9) ||
            (u in -2.5..1.8 && v in -6.2..-2.0 && u < 1.8 + (v + 2) * 0.9) || (u in -10.5..-6.5 && abs(v) <= -u - 6.3 && abs(v) >= -u - 8.6)
    }
    val eye = turned(cx, cy, a) { u, v -> hypot(u - 4.4, v - 0.2) < 0.75 }
    b.ink(Ink.SKY) { b.shade(side(body.cut(eye)), 0.75, side(eye)) }
    b.ink(Ink.BLUE) { Grid.each { x, y -> val s = 19 + 0.9 * sin(x * 0.6 + t / 170); if (y >= s) b.set(x, y, if (y - s < 1) 0.8 else 0.22) } }
    if (t in 640.0..1090.0) b.ink(Ink.WHITE) { val p = (t - 640) / 450; for (n in -3..3) b.dot(19 + n * 2.4 * (0.5 + p), 18 - 26 * p * (1 - p) * (1 - abs(n) * 0.15), 1 - p * 0.8) }
}

private fun clownS(b: Buf, t: Double) { // the word wears a party hat, a red-nosed smile under it
    val d = if (tk(t, 300.0) % 2 == 0) 0 else 1
    b.ink(Ink.YELLOW) { b.put(12 + d, 0, 1.0); b.put(12, 1, 1.0) }
    b.ink(Ink.VIOLET) { for (y in 2..6) for (x in 12 - y / 2..12 + y / 2) b.put(x, y, if ((x + y) % 3 == 0) 1.0 else 0.6) }
    b.ink(Ink.RED) { b.sprite(listOf("#.......#", "##.....##", ".#######."), 8, 19, 0.85) }
}

private fun clown(b: Buf, t: Double) {
    val s = pop(t)
    val honk = t > 500 && (t - 500) % 450 < 180
    b.ink(Ink.ORANGE) { for (sgn in intArrayOf(-1, 1)) b.shade(Mask().circle(12 + sgn * 9.3 * s, 8.0, 2.9).circle(12 + sgn * 9.8 * s, 12.6, 2.6), 0.75) }
    val face = Mask().circle(12.0, 13.0, 8.3 * s)
    val holes = Mask()
    if (t >= 140) {
        for (x in intArrayOf(8, 16)) { if (honk) holes.cells(x - 1, 9, x, 8, x + 1, 9) else holes.rect(x, 7, x, 10).rect(x - 1, 8, x + 1, 9) }
    }
    b.front(face, Ink.WHITE, 0.6, holes)
    b.ink(Ink.VIOLET) { b.shade(Mask().poly(8.0, 4.0, 16.0, 4.0, 12.0, -3.0), 0.8, over = true) }
    if (t < 140) return
    b.front(mask { x, y -> val d = hypot(x - 12.0, y - 12.5); y >= 15 && d in 4.4..6.8 }, Ink.RED, 1.0) // the painted smile
    b.front(Mask().circle(12.0, 12.5, if (honk) 3.2 else 2.2), Ink.RED, 0.95)
    if (honk) b.ink(Ink.YELLOW) { for ((x, y) in listOf(3 to 17, 2 to 19, 21 to 17, 22 to 19)) b.put(x, y, 0.8) }
}

private fun signsS(b: Buf, t: Double) { // ":)" over the word winks: ";)"
    val wink = (t % 1300) > 900
    b.put(9, 2, 1.0); b.put(9, 1, if (wink) 0.0 else 1.0)
    b.put(9, 5, 1.0); b.put(9, 6, if (wink) 1.0 else 0.0); if (wink) b.put(8, 7, 1.0) else b.put(9, 4, 1.0)
    for ((x, y) in listOf(13 to 0, 14 to 1, 15 to 2, 15 to 3, 15 to 4, 14 to 5, 13 to 6)) { b.put(x, y, 1.0); b.put(x + 1, y, 0.6) }
}

private fun signs(b: Buf, t: Double) { // ":)" as it is typed stands up and is a face
    val q = ease((t - 520) / 330)
    val a = -PI / 2 * (1 - q)
    val ca = cos(a)
    val sa = sin(a)
    if (t < 1500) for (k in intArrayOf(-1, 1)) {
        val s = if (t > 1150 && t < 1350 && k == 1) 0 else 1
        val x = k * 4.2
        val y = -4.2
        if (s == 1) b.disc(12 + x * ca - y * sa, 12 + x * sa + y * ca, 1.7, 1.0) else b.soft(14.5, 7.8, 18.5, 7.8, 1.0)
    } else for (k in intArrayOf(-1, 1)) b.disc(12 + k * 4.2, 7.8, 1.7, 1.0)
    val n = up(t, 130.0, 200.0)
    if (n > 0) Grid.each { x, y ->
        val u = (x - 12) * ca + (y - 12) * sa
        val v = -(x - 12) * sa + (y - 12) * ca
        val d = hypot(u, v + 1.5)
        if (v > 1.6 && abs(u) <= 7.2 * n) { val c = clamp(1.4 - abs(d - 7.6), 0.0, 1.0); if (c > 0) b.put(x, y, c) }
    }
    if (q >= 1) b.ring(12.0, 12.0, 11.5, 0.9, 0.55 * up(t, 850.0, 150.0))
}

private val GINGER_S = listOf("....###....", "....###....", ".#########.", "#...###...#", "....###....", "...##.##...")
private val GINGER_S2 = listOf("#...###...#", ".#..###..#.", "..#######..", "....###....", "....###....", "...#...#...")

private fun gingerS(b: Buf, t: Double) { // a gingerbread man dances over the word
    b.ink(Ink.BROWN) { b.sprite(if (tk(t, 260.0) % 2 == 0) GINGER_S else GINGER_S2, 7, 1, 0.85) }
}

private fun ginger(b: Buf, t: Double) {
    val s = pop(t)
    val k = if (t < 250) 0 else if (tk(t - 250, 240.0) % 2 == 0) 1 else -1
    val hop = if (k != 0 && (t - 250) % 240 < 110) 1 else 0
    val cx = 12 + 0.8 * k
    val y = 12.0 - hop
    val m = Mask().circle(12 + 1.2 * k, y - 6.0, 4.9 * s).ellipse(cx, y + 2.0, 4.0 * s, 5.2 * s)
        .seg(cx, y + 1.0, cx - 8 * s, y + 0.5 - 3 * k, 4.2).seg(cx, y + 1.0, cx + 8 * s, y + 0.5 + 3 * k, 4.2)
        .seg(cx - 1.0, y + 4.0, 12 - 5.0 * s, y + 9.5, 4.6).seg(cx + 1.0, y + 4.0, 12 + 5.0 * s, y + 9.5, 4.6)
    val holes = Mask()
    if (t >= 140) {
        val hx = rnd(12 + 1.2 * k)
        val hy = rnd(y - 6)
        holes.cells(hx - 2, hy - 1, hx + 2, hy - 1, hx - 2, hy, hx + 2, hy, hx - 2, hy + 2, hx + 2, hy + 2, hx - 1, hy + 3, hx, hy + 3, hx + 1, hy + 3)
        holes.cells(rnd(cx), rnd(y + 1), rnd(cx), rnd(y + 4))
    }
    b.ink(Ink.BROWN) { b.shade(m.cut(holes), 0.75, holes) }
    if (t >= 140) b.ink(Ink.WHITE) { // icing on the cuffs
        for (sgn in intArrayOf(-1, 1)) { val x = cx + sgn * 6.0; val yy = y + 0.5 + sgn * 2.2 * k; for (d in -1..1) b.set(rnd(x + (d and 1) * sgn), rnd(yy + d), 1.0) }
    }
}

private val TASH_S = listOf("#.........#", "##..#.#..##", ".#########.", "..###.###..")

private fun tashS(b: Buf, t: Double) { // a moustache under the word twitches
    val up = (t % 900) > 600
    b.ink(Ink.BROWN) { b.sprite(if (up) TASH_S else TASH_S.drop(1), 7, if (up) 18 else 19, 0.85) }
    b.ink(Ink.PINK) { for (x in 11..13) b.put(x, 23, 0.6) }
}

private fun tash(b: Buf, t: Double) { // a lit face, all the rest dark on it
    b.lamp(Ink.SKIN, 0.72, 11.8 * pop(t))
    if (t < 140) return
    val tw = t > 500 && (t - 500) % 420 < 200
    val lift = if (tw) 2 else 0
    val m = Mask().ellipse(8.8, 14.6, 3.6, 2.4).ellipse(15.2, 14.6, 3.6, 2.4).seg(6.0, 14.5, 3.4, 13.0 - lift, 2.0).seg(3.4, 13.0 - lift, 3.2, 11.0 - lift, 1.6)
        .seg(18.0, 14.5, 20.6, 13.0 - lift, 2.0).seg(20.6, 13.0 - lift, 20.8, 11.0 - lift, 1.6)
    b.dark(m.cut(12, 13))
    val wink = t in 900.0..1250.0
    b.dark(Mask().rect(7, 6, 8, 9)); b.dark(if (wink) Mask().cells(15, 8, 16, 7, 17, 7, 18, 8) else Mask().rect(16, 6, 17, 9))
    b.dark(Mask().cells(6, 4 - lift / 2, 7, 3 - lift / 2, 8, 3 - lift / 2, 9, 3 - lift / 2, 15, 3, 16, 3, 17, 3, 18, 4))
    b.dark(Mask().cells(9, 19, 10, 20, 11, 20, 12, 20, 13, 20, 14, 20, 15, 19))
}

// ---------- alone: an island, an odd sock, a fish in its bowl, one that stays when all go, a scarecrow, a case nobody takes

private val ISLE_S = listOf(".gg.gg.", "g.ggg.g", "g..b..g", "...b...", "...b...", ".sssss.")

private fun isleS(b: Buf, t: Double) { // an island with a palm under the word, waves round it
    b.art(ISLE_S, 9, 17, mapOf('g' to Ink.GREEN, 'b' to Ink.BROWN, 's' to Ink.YELLOW), 0.8)
    b.ink(Ink.BLUE) { for (x in 7..17) b.put(x, 23, if ((x + tk(t, 220.0)) % 3 == 0) 0.9 else 0.4) }
}

private fun isle(b: Buf, t: Double) {
    val sway = sin(t / 300)
    b.ink(Ink.YELLOW) { b.shade(Mask().ellipse(12.0, 20.0, 8.6, 3.6), 0.75) }
    // the trunk bends, the leaves hang from its top
    val tx = 13.0 + 0.6 * sway
    b.ink(Ink.BROWN) { b.shade(Mask().seg(9.5, 17.0, 10.5, 12.0, 2.2).seg(10.5, 12.0, tx, 7.0, 2.0), 0.75, over = true) }
    val leaves = Mask()
    for ((dx, dy) in listOf(-8.0 to 2.5, -6.5 to -3.0, 0.5 to -5.0, 6.5 to -3.0, 8.0 to 2.5)) {
        val mx = tx + dx * 0.55
        val my = 6.5 + dy * 0.55 - 1.4
        leaves.seg(tx, 6.5, mx, my, 1.9).seg(mx, my, tx + dx + 0.6 * sway, 6.5 + dy, 1.5)
    }
    b.ink(Ink.GREEN) { b.shade(leaves, 0.75, over = true) }
    // somebody sits there and looks at the sea
    b.front(Mask().rect(17, 11, 18, 12).rect(16, 14, 18, 17).cells(15, 17, 19, 15), Ink.WHITE, 1.0)
    b.dark(Mask().rect(16, 13, 18, 13))
    b.ink(Ink.BLUE) { Grid.each { x, y -> val top = 21 + 0.8 * sin(x * 0.7 + t / 180); if (y >= top) b.set(x, y, if (y - top < 1) 0.7 else 0.25) } }
    // a fin goes round
    val fx = rnd(26 - (t / 62) % 30)
    if (t > 200) b.ink(Ink.SILVER) { b.dark(Mask().rect(fx - 1, 19, fx + 3, 21)); b.set(fx + 2, 19, 1.0); for (x in fx + 1..fx + 2) b.set(x, 20, 1.0); for (x in fx..fx + 2) b.set(x, 21, 1.0) }
}

private fun sockS(b: Buf, t: Double) { // one sock on a line over the word, a free peg next to it
    b.ink(Ink.SILVER) { for (x in 6..18) b.put(x, 1, 0.4) }
    val d = if (sin(t / 300) > 0) 1 else 0
    b.art(listOf("www...", "rrr...", "www...", "rrrrr.", ".wwww.").mapIndexed { r, s -> if (r >= 2 && d == 1) ".$s" else s }, 8, 2, mapOf('w' to Ink.WHITE, 'r' to Ink.RED), 0.8)
    b.ink(Ink.AMBER) { b.put(9, 0, 1.0); b.put(16, 0, 1.0); b.put(16, 1, 1.0); b.put(16, 2, 0.8 * d + 0.2) }
}

private fun sock(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (x in 0 until 25) b.dot(x.toDouble(), 3.5 + 0.6 * sin(x * PI / 24), 0.5) }
    val sw = 0.16 * sin(t / 230)
    // it hangs by its cuff and swings
    fun part(on: (Double, Double) -> Boolean) = mask { x, y -> val yy = y - 4.0; on(x - 8.0 - sw * yy, yy) }
    val shape = { u: Double, v: Double -> (abs(u) <= 3.4 && v in 1.0..13.0) || (v in 9.6..17.0 && hypot((u - 4.4) / 1.9, v - 13.3) <= 3.7) || (abs(u + 0.2) <= 3.4 && v in 10.0..15.5) }
    b.ink(Ink.WHITE) { b.shade(part(shape), 0.72) }
    b.ink(Ink.RED) { b.dark(part { u, v -> shape(u, v) && (v in 3.0..4.9 || v in 7.0..8.9) }, 0.25); b.shade(part { u, v -> shape(u, v) && u > 8.2 }, 0.4, over = true) }
    b.ink(Ink.AMBER) {
        b.front(Mask().rect(7, 2, 8, 6), Ink.AMBER, 1.0)
        val d = if (t > 400) rnd(0.9 * sin(t / 120)) else 0 // the other peg holds nothing
        b.front(Mask().rect(18 + d, 2, 19 + d, 6), Ink.AMBER, 0.9)
    }
}

private val FISH_S = listOf("#..##.", "##.###", "######", "#..##.")

private fun fishS(b: Buf, t: Double) { // a little fish under the word swims to and fro, bubbles over it
    val x = 9 + 4 * sin(t / 450)
    val right = cos(t / 450) > 0
    b.ink(Ink.ORANGE) { b.sprite(if (right) FISH_S else FISH_S.map { it.reversed() }, rnd(x), 19, 0.85) }
    b.ink(Ink.SKY) { for (k in 0..2) { val q = ((t + k * 500) % 1500) / 1500; b.put(9 + k * 3, rnd(7 - q * 6), 0.75 * (1 - q * 0.6)) } }
}

private fun fish(b: Buf, t: Double) {
    // the bowl is the matrix itself
    b.ink(Ink.ICE) { Grid.each { x, y -> val d = hypot(x - 12.0, y - 12.0); if (y >= 4 && d in 10.9..12.4) b.put(x, y, 0.6) }; for (x in 3..21) b.put(x, 3, 0.8) }
    b.ink(Ink.BLUE) { Grid.each { x, y -> if (y >= 6 && hypot(x - 12.0, y - 12.0) < 10.6) b.put(x, y, if (y == 6 + (if (sin(x * 0.8 + t / 170) > 0) 0 else 1)) 0.5 else 0.0) } }
    // it swims across, turns, and back
    val w = 2 * PI * t / 1700
    val x = 12 - 3.6 * cos(w)
    val y = 13 + 1.4 * sin(2 * w)
    val dir = if (sin(w) >= 0) 1 else -1
    val thin = 0.45 + 0.55 * min(1.0, abs(sin(w)) * 2.2)
    val wag = 1.2 * sin(t / 70)
    val body = Mask().ellipse(x, y, 5.0 * thin, 3.7)
    val tail = Mask().poly(x - dir * 4.0 * thin, y, x - dir * 8.4 * thin, y - 3.8 + wag, x - dir * 7.0 * thin, y, x - dir * 8.4 * thin, y + 3.8 + wag)
    val eye = Mask().cells(rnd(x + dir * 2.6 * thin), rnd(y - 1))
    b.ink(Ink.ORANGE) { b.shade(Mask().add(tail).add(body).cut(eye), 0.8, eye, over = true) }
    if (thin > 0.7) b.dark(Mask().rect(rnd(x + dir * 2.4), rnd(y - 1.5), rnd(x + dir * 2.4), rnd(y - 1.5) + 1))
    b.ink(Ink.WHITE) { for (k in 0..1) { val q = ((t + k * 450) % 900) / 900; b.dot(x + dir * 5.5 + sin(q * 9) * 0.6, y - 1 - q * 6, 0.9 * (1 - q * 0.5)) } }
}

private fun leftS(b: Buf, t: Double) { // a row of dots under the word runs off, one stays
    val u = t % 1700
    for (k in 0..4) {
        val stay = k == 2
        val x = 4 + k * 4 + (if (stay) 0 else rnd(16 * ease((u - 450) / 600)))
        for (dy in 0..1) for (dx in 0..1) b.put(x + dx, 20 + dy, if (stay) 1.0 else 0.5)
    }
}

private fun left(b: Buf, t: Double) { // a crowd seen from above; all go one way, one stays
    val go = ease((t - 350) / 850) * 30
    for (r in -2..2) for (c in -3..3) {
        val x0 = 12.0 + c * 5 + (if (r % 2 != 0) 2.5 else 0.0)
        val y0 = 12.0 + r * 5
        if (r == 0 && c == 0) continue
        val lag = 0.75 + 0.25 * hash(r * 7 + c * 3 + 50)
        val x = x0 + go * lag
        b.ink(Ink.INDIGO) { b.disc(x, y0 + (if (go > 0 && go < 30) 0.5 * sin(t / 60 + c) else 0.0), 1.5, 0.5) }
    }
    val alone = t > 1100
    b.ink(Ink.YELLOW) { b.disc(12.0, 12.0, if (alone) 2.2 else 1.7, 1.0); if (alone) { val q = ((t - 1100) % 600) / 600; b.ring(12.0, 12.0, 3.5 + 8 * q, 0.9, 0.6 * (1 - q)) } }
}

private fun scarecrowS(b: Buf, t: Double) { // a scarecrow stands under the word, a bird hops on its arm
    b.ink(Ink.AMBER) { b.sprite(listOf("....###....", "..#######..", "....###....", ".#########.", "....###....", ".....#.....", ".....#....."), 7, 17, 0.8) }
    val h = if (t % 700 < 180) 1 else 0
    b.ink(Ink.WHITE) { b.put(16, 19 - h, 1.0); b.put(17, 19 - h, 1.0); b.put(17, 18 - h, 1.0); b.put(18, 18 - h, 1.0) }
}

private fun scarecrow(b: Buf, t: Double) { // black in front of a huge moon
    b.lamp(Ink.AMBER, 0.8, 11.9)
    val w = if (t > 780 && t < 1000) (if (tk(t, 60.0) % 2 == 0) 1 else 0) else 0 // it shakes as the crow lands
    val m = Mask().rect(10 + w, 0, 13 + w, 2).rect(6 + w, 3, 17 + w, 3).rect(9 + w, 4, 14 + w, 7) // hat and head
        .rect(3, 10, 20, 11).cells(3, 12, 5, 12, 18, 12, 20, 12).rect(11, 8, 12, 24).rect(10, 8, 13, 9) // a pole, arms, straw out of the sleeves
        .rect(9, 10, 14, 15).cells(9, 16, 11, 16, 12, 16, 14, 16)
    b.dark(m)
    b.dark(mask { x, y -> y >= 22 }) // the field
    b.ink(Ink.AMBER) { b.set(10 + w, 5, 1.0); b.set(13 + w, 5, 1.0); b.set(11 + w, 7, 0.6); b.set(12 + w, 7, 0.6) }
    // the crow flies in and sits down on the arm
    val q = ease((t - 350) / 430)
    if (t < 350) return
    val x = rnd(26 - 7 * q)
    val y = rnd(1 + 5 * q)
    if (q < 1) { val f = tk(t, 80.0) % 2 == 0; b.dark(Mask().rect(x, y + 1, x + 3, y + 1).cells(x - 1, y + 1).cells(x + 1, if (f) y else y + 2, x + 2, if (f) y - 1 else y + 3)) }
    else { val c = if (t > 1150 && tk(t, 120.0) % 2 == 0) 1 else 0; b.dark(Mask().rect(19, 7, 20, 8).cells(21, 8, 22, 9, 19, 9).rect(18, 5 - c, 19, 6 - c).cells(17, 6 - c)) }
}

private fun caseS(b: Buf, t: Double) { // a suitcase goes by under the word on its wheels
    val x = 8 + rnd(4 * sin(t / 600))
    b.art(listOf("..###..", "bbbbbbb", "bybbbyb", "bybbbyb", "bbbbbbb", ".w...w."), x, 17, mapOf('#' to Ink.SILVER, 'b' to Ink.BROWN, 'y' to Ink.YELLOW, 'w' to Ink.WHITE), 0.75)
}

private fun case(b: Buf, t: Double) { // on the belt, round and round, nobody takes it
    val x = 12 + rnd(if (t < 300) -20 * (1 - ease((t + 80) / 380)) else 0.0)
    val jog = if (tk(t, 110.0) % 4 == 0) 1 else 0
    val y = 7 - jog
    b.ink(Ink.SILVER) { b.shade(Mask().rect(x - 4, y - 4, x + 4, y - 3).rect(x - 4, y - 2, x - 3, y - 1).rect(x + 3, y - 2, x + 4, y - 1), 0.85) }
    val body = box(x - 9, y, x + 9, y + 11)
    val straps = Mask().rect(x - 6, y, x - 6, y + 11).rect(x + 6, y, x + 6, y + 11)
    b.ink(Ink.BROWN) { b.shade(Mask().add(body).cut(straps), 0.65) }
    // a sticker on it
    val h = Mask()
    for (r in HEART_5.indices) for (c in 0..4) if (HEART_5[r][c] == '#') h[x - 2 + c, y + 4 + r] = true
    b.front(h, Ink.RED, 1.0)
    // the belt runs
    b.ink(Ink.SILVER) { for (xx in 0 until 25) for (yy in 20..22) b.set(xx, yy, if (Math.floorMod(xx - tk(t, 55.0) + yy, 5) == 0) 0.1 else if (yy == 20) 0.6 else 0.35) }
}
