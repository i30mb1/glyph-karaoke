package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** More looks of lips, kisses and hugs (15.12.2026: what still came back on the owner's songs). */
internal val LIPS_KISS_LOOKS: List<Look> = listOf(
    Look(Pic.LIPS, 3, "пить пью пьем пьян* сок* лед* бокал* стакан* drink* juice glass ice", ::glassS, ::glass),
    Look(Pic.LIPS, 4, "игра* музык* мелод* блюз* дорог* play* music melody blues road", ::harmonicaS, ::harmonica),
    Look(Pic.LIPS, 5, "тих* тише тишин* молч* секрет* тайн* шеп* quiet* silen* secret* hush whisper*", ::hushS, ::hush),
    Look(Pic.LIPS, 6, "скаж* говор* слов* закр* замок замк* say* tell* talk* word* closed shut", ::zipS, ::zip),
    Look(Pic.LIPS, 7, "утр* зуб* чист* ванн* morning teeth tooth clean* brush*", ::brushS, ::brush),
    Look(Pic.LIPS, 8, "сладк* вкус* клубни* ягод* лет* sweet* taste* strawberr* berr* summer", ::strawberryS, ::strawberry),
    Look(Pic.LIPS, 9, "ярк* красн* кино модн* мечт* red bright movie* star* pop dream*", ::popArtS, ::popArt),
    Look(Pic.KISS, 3, "зим* снег* новы* год* рождеств* winter snow* christmas year", ::mistletoeS, ::mistletoe),
    Look(Pic.KISS, 4, "высок* шея шеи шею неб* tall high neck sky", ::giraffesS, ::giraffes),
    Look(Pic.KISS, 5, "мор* вод* океан* глуб* рыб* sea ocean water deep fish", ::fishS, ::fish),
    Look(Pic.KISS, 6, "возд* ветер ветр* проща* пока лет* blow* air wind goodbye bye fly", ::blownS, ::blown),
    Look(Pic.KISS, 7, "ночь ночи ночью лун* закат* тень тени night* moon* sunset* shadow*", ::shadowsS, ::shadows),
    Look(Pic.KISS, 8, "медлен* тих* дожд* врем* slow* rain* time wait*", ::snailsS, ::snails),
    Look(Pic.KISS, 9, "остор* колюч* больн* нежн* careful* hurt* gentl* tender*", ::hedgehogsS, ::hedgehogs),
    Look(Pic.HUG, 3, "тепл* холод* осен* рукав* свитер* warm* cold autumn sleeve* sweater", ::sweaterS, ::sweater),
    Look(Pic.HUG, 4, "ночь ночью спать дом* кино одеял* зим* night sleep* home movie* blanket*", ::blanketS, ::blanket),
    Look(Pic.HUG, 5, "мор* волн* рук* держ* отпус* sea wave* hand* hold* float* never", ::ottersS, ::otters),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }

/** [m] in front of what is there, a dark edge round it. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    val w = wide(m)
    for (i in w.m.indices) if (w.m[i]) a[i] = 0f
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** Every cell of [m] at [v], whatever was there. */
private fun Buf.flat(m: Mask, rgb: Int, v: Double) = ink(rgb) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, v) }

/** A shape given in its own axes (u along, v across), its middle at ([cx], [cy]), turned by [a]. */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

/** Whether a point is on lips [w] wide and [h] high each way from the middle line: a bow on top, a full lower lip. */
private fun inLips(u: Double, v: Double, w: Double, h: Double): Boolean {
    val q = u / w
    if (abs(q) > 1) return false
    val top = h * 0.95 * (1 - abs(q).pow(1.7)) * (1 - 0.4 * exp(-(q / 0.17).pow(2)))
    return if (v < 0) -v <= top else v <= h * (1 - q * q).pow(0.8)
}

private fun rowsMask(rows: List<String>, x0: Int, y0: Int): Mask {
    val m = Mask()
    for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') m[x0 + k, y0 + r] = true
    return m
}

/** Takes the middle band, where the word is, off a small look. */
private fun Buf.clearWord() { for (y in 8..16) for (x in 0 until Grid.N) a[y * Grid.N + x] = 0f }

private val TINY_HEART = listOf("#.#", "###", ".#.")
private val HEART5 = listOf("##.##", "#####", ".###.", "..#..")

// --- lips: a tall glass, a striped bendy straw, the drink goes down -------------------------------------------------------------

private fun glass(b: Buf, t: Double) {
    val dy = rnd(14 * (1 - ease(t / 200)))
    // it goes down in sips
    val sip = if (t < 420) 0.0 else min(4.0, tk(t - 420, 260.0) + up((t - 420) % 260, 0.0, 130.0))
    val level = 11.0 + 2.3 * sip + dy
    for (y in 8 + dy..22 + dy) {
        val w = 7.6 - (y - 8 - dy) * 0.2
        val l = rnd(11 - w)
        val r = rnd(11 + w)
        b.ink(Ink.ICE) { b.put(l, y, 0.95); b.put(r, y, 0.75) }
        if (y >= level) b.ink(Ink.ORANGE) { for (x in l + 2..r - 2) b.put(x, y, if (y - level < 1) 0.95 else 0.5) }
    }
    b.ink(Ink.ICE) { for (x in 6..16) b.put(x, 23 + dy, 1.0) }
    // an ice cube afloat
    val iy = min(rnd(level) - 1, 19 + dy)
    b.front(Mask().rect(6, iy, 8, iy + 2), Ink.ICE, 0.9)
    // the straw: up out of the glass, a bend, off to the mouth; its stripes run up while it drinks
    val run = if (t > 420) tk(t, 90.0) else 0
    val straw = ArrayList<Pair<Int, Int>>()
    for (y in 20 downTo 4) straw += rnd(11.0 + (20 - y) * 0.2) to y
    for (x in 15..21) straw += x to 3
    for ((x, y) in straw) for (d in -1..2) b.set(x + d, y + dy, 0.0)
    for ((i, c) in straw.withIndex()) {
        val red = (i + 40 - run) % 4 < 2
        b.ink(if (red) Ink.RED else Ink.WHITE) {
            val v = if (red) 0.35 else 1.0
            b.set(c.first, c.second + dy, v)
            if (c.second > 3) b.set(c.first + 1, c.second + dy, v) else b.set(c.first, c.second + dy - 1, v)
        }
    }
}

private fun glassS(b: Buf, t: Double) {
    val q = (t / 1400) % 1.0
    val lv = 4 + rnd(min(q * 1.4, 1.0) * 3)
    b.ink(Ink.ICE) { for (y in 3..6) { b.put(8, y, 0.9); b.put(15, y, 0.9) }; for (x in 9..14) b.put(x, 7, 0.9) }
    b.ink(Ink.ORANGE) { for (y in lv..6) for (x in 9..14) b.put(x, y, 0.45) }
    val straw = listOf(11 to 6, 11 to 5, 12 to 4, 12 to 3, 12 to 2, 13 to 1, 14 to 0, 15 to 0)
    b.ink(Ink.RED) { for ((i, c) in straw.withIndex()) b.set(c.first, c.second, if ((i + tk(t, 140.0)) % 2 == 0) 1.0 else 0.65) }
}

// --- lips: a harmonica slides along the lips, notes fly out -----------------------------------------------------------------------

private val NOTE = listOf("..##", "..#.", "..#.", "###.", "###.")
private val NOTES = listOf(".#####", ".#...#", ".#...#", "##..##", "##..##")

private fun harmonica(b: Buf, t: Double) {
    val dx = rnd(1.7 * sin(t / 190) + 26 * (1 - ease(t / 230)))
    // notes first: they come from behind it
    for (k in 0..3) {
        val q = (t - 260 - k * 330) / 1000
        if (q <= 0 || q >= 1) continue
        val x = intArrayOf(5, 14, 9, 16)[k] + rnd(sin(t / 160 + k))
        b.flat(rowsMask(if (k % 2 == 0) NOTES else NOTE, x, rnd(11 - 13 * q)), if (k % 2 == 0) Ink.YELLOW else Ink.CYAN, min(1.0, (1 - q) * 2.5))
    }
    val body = Mask().rect(3 + dx, 12, 21 + dx, 21).cut(Mask().cells(3 + dx, 12, 21 + dx, 12, 3 + dx, 21, 21 + dx, 21))
    val holes = Mask()
    for (k in 0..5) holes.rect(4 + dx + k * 3, 16, 5 + dx + k * 3, 17)
    for (x in 4..20) { holes[x + dx, 14] = true; holes[x + dx, 19] = true }
    b.front(body, Ink.SILVER, 0.75, holes)
    // the hole being blown is lit
    if (t > 250) { val k = intArrayOf(1, 3, 2, 4, 0, 5)[tk(t, 170.0) % 6]; b.flat(Mask().rect(4 + dx + k * 3, 16, 5 + dx + k * 3, 17), Ink.YELLOW, 1.0) }
}

private fun harmonicaS(b: Buf, t: Double) {
    val dx = if (tk(t, 300.0) % 2 == 0) 0 else 1
    val on = tk(t, 150.0) % 4
    b.ink(Ink.SILVER) {
        for (x in 5..18) { b.put(x + dx, 18, 1.0); b.put(x + dx, 21, 0.7) }
        for (k in 0..4) for (y in 19..20) b.put(5 + k * 3 + dx, y, 0.75)
        for (y in 19..20) b.put(18 + dx, y, 0.75)
    }
    b.ink(Ink.YELLOW) {
        for (y in 19..20) { b.put(6 + on * 3 + dx, y, 1.0); b.put(7 + on * 3 + dx, y, 1.0) }
        val q = (t / 900) % 1.0
        val y = rnd(5 - 5 * q)
        val v = 1.0 - 0.5 * q
        for ((x, d) in listOf(8 to 0, 15 to 1)) { for (k in 0..3) b.put(x + 1, y + d + k, v); b.put(x, y + d + 3, v); b.put(x + 2, y + d, v) }
    }
    b.clearWord()
}

// --- lips: hush, a finger at the lips -----------------------------------------------------------------------------------------------

private fun hush(b: Buf, t: Double) {
    val face = Mask().circle(12.0, 11.5, 11.4 * pop(t))
    val holes = Mask()
    val on = t > 150
    if (on) {
        // the eyes look left, then right, then one winks
        val look = if (t < 620) -1 else if (t < 900) 1 else 0
        for (s in intArrayOf(-1, 1)) {
            val x = 12 + s * 5
            if (t > 1050 && s == 1) holes.rect(x - 2, 8, x + 1, 8) else holes.rect(x - 1 + look, 6, x + look, 9)
        }
        holes.rect(6, 3, 8, 3); holes.rect(16, 3, 18, 3)
        holes.rect(5, 14, 17, 15)
    }
    b.ink(Ink.YELLOW) { b.shade(Mask().add(face).cut(holes), 0.42, holes) }
    if (!on) return
    // the hand comes from the lower right corner: a slanted finger laid on the mouth, curled fingers behind it
    val d = 12 * (1 - ease(up(t, 200.0, 260.0)))
    val hand = Mask().seg(10.6 + d, 12.6 + d, 17.0 + d, 20.0 + d, 3.0).circle(18.5 + d, 20.5 + d, 4.6)
    val curls = Mask().seg(16.0 + d, 21.5 + d, 18.5 + d, 19.5 + d, 0.9).seg(17.5 + d, 23.5 + d, 20.5 + d, 21.0 + d, 0.9)
    b.front(hand, Ink.SKIN, 0.95, curls)
}

private fun hushS(b: Buf, t: Double) {
    val look = if (tk(t, 500.0) % 2 == 0) 0 else 1
    b.ink(Ink.YELLOW) {
        for (x in intArrayOf(7, 16)) {
            for (y in 3..6) for (d in -1..2) if (!((y == 3 || y == 6) && (d == -1 || d == 2))) b.put(x + d, y, 0.9)
            for (y in 4..5) b.set(x + look, y, 0.0)
        }
        for (x in 5..16) b.put(x, 18, 0.7)
    }
    // the finger leans on the mouth from the right
    val d = if (t % 1000 < 150) 1 else 0
    for (k in -1..5) for (w in -1..2) b.set(11 + k + w + d, 17 + k, 0.0)
    b.ink(Ink.SKIN) { for (k in 0..4) for (w in 0..1) b.set(11 + k + w + d, 17 + k, 1.0); for (y in 20..22) for (x in 15..18) b.put(x + d, y, 0.8) }
}

// --- lips: a zip shuts a mouth ------------------------------------------------------------------------------------------------------

private fun zip(b: Buf, t: Double) {
    val k = pop(t)
    val run = 1 + 20 * ease(up(t, 260.0, 800.0))
    // ahead of the slider the mouth gapes, behind it the zip's teeth are locked
    fun gap(x: Int) = if (x > run) min(4.0, 1.0 + (x - run) * 0.55) * min(1.0, (23 - x) / 4.0) else 1.0
    val lips = turned(12.0, 11.5, 0.0) { u, v -> inLips(u, v, 11.8 * k, 7.4 * k) }
    val holes = mask { x, y -> abs(y - 11.5) <= gap(x) + 0.5 }
    b.ink(Ink.RED) { b.shade(Mask().add(lips).cut(holes), 0.5, holes) }
    b.ink(Ink.SILVER) {
        for (x in 2..22) if (x <= run) b.put(x, if (x % 2 == 0) 11 else 12, 1.0)
        else if (x % 2 == 0) { b.put(x, rnd(11.5 - gap(x)), 1.0); b.put(x, rnd(11.5 + gap(x)), 1.0) }
    }
    // the slider and its tab: it trails as it runs, then swings
    val sx = rnd(run)
    b.front(Mask().rect(sx - 1, 9, sx + 2, 14), Ink.AMBER, 1.0)
    val swing = if (t < 1060) -2.5 else 1.5 * sin((t - 1060) / 70) * (1 - up(t, 1060.0, 450.0))
    b.front(Mask().seg(sx + 0.5, 16.0, sx + 0.5 + swing, 20.5, 2.2), Ink.AMBER, 0.95)
}

private fun zipS(b: Buf, t: Double) {
    val q = (t / 1300) % 1.0
    val run = 4 + rnd(16 * min(1.0, q * 1.35))
    b.ink(Ink.SILVER) {
        for (x in 4..20) if (x < run) b.put(x, if (x % 2 == 0) 19 else 20, 0.85)
        else if (x % 2 == 0) { val g = min(2, (x - run) / 3 + 1); b.put(x, 19 - g, 0.85); b.put(x, 20 + g, 0.85) }
    }
    b.ink(Ink.AMBER) { for (y in 18..21) for (x in run - 1..run + 1) b.set(x, y, 1.0); b.set(run - 2, 22, 0.8); b.set(run - 2, 23, 0.8) }
}

// --- lips: a toothbrush scrubs a row of teeth ----------------------------------------------------------------------------------------

private fun brush(b: Buf, t: Double) {
    val dy = rnd(9 * (1 - ease(t / 200)))
    val scrub = if (t > 300) 3.2 * sin((t - 300) / 85) else 0.0
    // the teeth get brighter, a gum under them
    for (k in 0..3) {
        val x = 1 + k * 6
        val m = Mask().rect(x, 14 + dy, x + 4, 21 + dy).cut(Mask().cells(x, 14 + dy, x + 4, 14 + dy))
        b.ink(Ink.WHITE) { b.shade(m, 0.5 + 0.35 * up(t, 300.0, 900.0)) }
    }
    b.ink(Ink.PINK) { for (x in 2..22) b.put(x, 23 + dy, 0.5) }
    // the brush: a head, a thinner handle off to the right, bristles that bend
    val x0 = rnd(4 + scrub)
    val top = 4 - dy
    b.front(Mask().rect(x0, top, x0 + 10, top + 2).add(Mask().rect(x0 + 10, top, x0 + 24, top + 1)), Ink.CYAN, 0.95)
    val bend = if (cos((t - 300) / 85) > 0) -1 else 0
    b.ink(Ink.WHITE) { for (x in x0..x0 + 10 step 2) for (y in top + 4..top + 8) b.set(x + (if (y > top + 6) bend else 0), y, if (y > top + 6) 0.75 else 0.95) }
    // foam
    if (t > 380) for (k in 0..6) {
        val q = ((t - 380) / 620 + hash(k * 3)) % 1.0
        val x = x0 + 5 + (hash(k * 7 + 1) - 0.5) * 20
        val y = 12.5 - 10 * q * hash(k * 5 + 2) + dy
        b.ink(Ink.ICE) { if (k % 2 == 0) b.ring(x, y, 1.1, 0.8, 0.9 * (1 - q)) else b.dot(x, y, 1 - q) }
    }
}

private fun brushS(b: Buf, t: Double) {
    val d = intArrayOf(0, 1, 2, 1)[tk(t, 110.0) % 4]
    b.ink(Ink.CYAN) { for (x in 6 + d..22) b.put(x, 17, if (x < 14 + d) 1.0 else 0.65) }
    b.ink(Ink.WHITE) {
        for (x in 6 + d..13 + d step 2) b.put(x, 18, 0.8)
        for (k in 0..3) for (y in 20..22) for (x in 0..2) b.put(5 + k * 4 + x, y, if (y == 22) 0.6 else 0.95)
    }
    b.ink(Ink.ICE) { for (k in 0..2) { val q = (t / 800 + k / 3.0) % 1.0; b.dot(6.0 + k * 6, 7 - 6 * q, 1 - q * 0.8) } }
}

// --- lips: a strawberry is bitten twice -----------------------------------------------------------------------------------------------

private fun strawberry(b: Buf, t: Double) {
    val k = pop(t)
    // each bite shakes it
    val dx = if (abs(t - 520) < 60 || abs(t - 960) < 60) -1 else 0
    val m = mask { x, y ->
        val v = (y - 5.0) / (18 * k)
        v in 0.0..1.0 && abs(x - 12 - dx) <= k * (if (v < 0.25) 7.6 + 2.2 * sin(v / 0.25 * PI / 2) else 9.8 * (1 - ((v - 0.25) / 0.75).pow(1.9)).pow(0.75))
    }
    val bites = Mask()
    if (t > 520) bites.circle(22.5 + dx, 9.0, 3.4).circle(21.5 + dx, 14.0, 3.6)
    if (t > 960) bites.circle(17.8 + dx, 7.5, 3.0).circle(17.0 + dx, 12.5, 3.4).circle(17.5 + dx, 18.5, 3.6)
    m.cut(bites)
    // the bright flesh along the bite
    val flesh = mask { x, y -> m[x, y] && (bites[x + 1, y] || bites[x + 2, y] || bites[x, y - 1]) }
    val seeds = mask { x, y -> y in 11..20 && (y - 11) % 3 == 0 && (x - dx + ((y - 11) / 3 % 2) * 2) % 4 == 0 && !flesh[x, y] && !flesh[x + 1, y] }
    b.ink(Ink.RED) { b.shade(Mask().add(m).cut(seeds), 0.62, seeds) }
    b.flat(flesh, Ink.CREAM, 1.0)
    // the leaves: points and a stalk, a dark gap under them
    val leaves = Mask().poly(4.0 + dx, 7.5, 6.5 + dx, 2.5, 18.0 + dx, 2.5, 20.0 + dx, 7.5, 16.0 + dx, 5.0, 14.0 + dx, 8.5, 12.0 + dx, 5.0, 9.5 + dx, 8.5, 8.0 + dx, 5.0)
    b.front(leaves.add(Mask().rect(12 + dx, 0, 13 + dx, 3)).cut(bites), Ink.GREEN, 0.9)
    // juice
    for ((from, x0) in listOf(520.0 to 20.0, 960.0 to 17.0)) {
        val q = (t - from) / 420
        if (q > 0 && q < 1) b.ink(Ink.ROSE) { for (i in 0..2) b.dot(x0 + (1.5 + i) * q * 3, 10.0 + i * 3 + 9 * q * q, 1 - q * 0.6) }
    }
}

private fun strawberryS(b: Buf, t: Double) {
    val s = tk(t, 420.0) % 4
    b.ink(Ink.RED) {
        for ((i, r) in intArrayOf(4, 4, 3, 2, 1).withIndex()) for (x in 12 - r..12 + r) {
            if (s >= 1 && x + (if (i in 1..2) 1 else 0) > 15 || s >= 2 && x + (if (i % 2 == 0) 1 else 0) > 13) continue
            b.put(x, 3 + i, if ((x + i * 2) % 4 == 1) 0.25 else 0.9)
        }
    }
    b.ink(Ink.GREEN) { b.put(12, 0, 0.9); for (x in intArrayOf(9, 10, 12, 14, 15)) if (s < 2 || x < 14) b.put(x, 1, 0.9) }
}

// --- lips: pop art, printed in halftone dots ---------------------------------------------------------------------------------------------

private fun popArt(b: Buf, t: Double) {
    val k = if (t < 220) pop(t) else 1.0 + 0.04 * exp(-((t % 500) / 160))
    val all = turned(12.0, 11.8, 0.0) { u, v -> inLips(u, v, 11.6 * k, 8.4 * k) }
    val mouth = turned(12.0, 11.6, 0.0) { u, v -> abs(u) < 8.5 * k && abs(v) <= 1.1 * (1 - (u / (8.5 * k)).pow(2)) + 0.5 }
    val edge = mask { x, y -> all[x, y] && (!all[x - 1, y] || !all[x + 1, y] || !all[x, y - 1] || !all[x, y + 1]) }
    b.flat(edge, Ink.RED, 1.0)
    // the print: a dot on every other cell, a wave of size runs through it
    for (y in 0..24) for (x in 0..24) {
        if (!all[x, y] || mouth[x, y] || (x + y) % 2 != 0) continue
        if (edge[x, y] || edge[x, y - 1] || edge[x, y + 1]) continue
        val wave = 0.5 + 0.5 * cos(hypot(x - 12.0, (y - 11.8) * 1.3) / 1.9 - t / 125)
        b.ink(Ink.PINK) { b.set(x, y, 0.25 + 0.75 * wave) }
    }
    // the glint on the lower lip
    if (t > 200) b.flat(Mask().seg(6.5, 15.2, 8.5, 16.6, 1.6), Ink.WHITE, 1.0)
}

private fun popArtS(b: Buf, t: Double) {
    val all = turned(12.0, 20.0, 0.0) { u, v -> inLips(u, v, 8.0, 3.3) }
    b.ink(Ink.RED) {
        for (y in 17..23) for (x in 3..21) if (all[x, y] && y != 20 && (x + y) % 2 == 0) b.put(x, y, 0.45 + 0.55 * (0.5 + 0.5 * cos(x / 1.6 - t / 130)))
        for (x in 4..20 step 2) b.put(x, 20, 0.3)
    }
}

// --- kiss: under the mistletoe --------------------------------------------------------------------------------------------------------------

private fun mistletoe(b: Buf, t: Double) {
    val drop = rnd(9 * (1 - ease(t / 220)))
    val sw = 0.8 * sin(t / 210)
    // the sprig: a stem, two long leaves to the sides and two down, three big berries in front
    b.ink(Ink.AMBER) { b.soft(12.0, -2.0, 12 + sw, 3.0 - drop, 0.8) }
    for (s in intArrayOf(-1, 1)) {
        b.front(turned(12 + sw + s * 5.4, 2.6 - drop, s * 0.3) { u, v -> (u / 4.2).pow(2) + (v / 1.7).pow(2) <= 1 }, Ink.GREEN, 0.7)
        b.front(turned(12 + sw + s * 4.6, 7.2 - drop, s * 0.9) { u, v -> (u / 4.0).pow(2) + (v / 1.6).pow(2) <= 1 }, Ink.GREEN, 0.6)
    }
    for ((i, c) in listOf(-1 to 3, 2 to 3, 0 to 6).withIndex()) {
        val x = rnd(11.5 + sw) + c.first
        val y = c.second - drop
        for (yy in y - 1..y + 2) for (xx in x - 1..x + 2) b.set(xx, yy, 0.0)
        b.flat(Mask().rect(x, y, x + 1, y + 1), Ink.WHITE, if (t > 900 && tk(t, 180.0) % 3 == i) 0.55 else 1.0)
    }
    // the two lean in: round heads, a nose, a shut eye, dark hair
    val gap = 3.5 * (1 - ease(up(t, 350.0, 550.0))) + 7 * (1 - ease(t / 260))
    for (s in intArrayOf(1, -1)) {
        val cx = 12 - s * (6.6 + gap)
        val cy = 18.0
        val ex = rnd(cx + s * 1.8)
        val eye = if (t > 650) Mask().rect(ex - 1, 18, ex + 1, 18) else Mask().rect(ex, 17, ex, 18)
        val hair = mask { x, y -> hypot(x - cx, y - cy) <= 5.4 && (y < cy - 2.6 || (x - cx) * s < -2.6 && (s < 0 || y < cy + 1)) }
        if (s < 0) hair.circle(cx + 4.4, cy - 4.4, 2.0)
        b.front(Mask().circle(cx, cy, 5.4).add(Mask().rect(rnd(cx + s * 5.6), 18, rnd(cx + s * 5.6), 19)), Ink.SKIN, 0.9, Mask().add(eye).add(hair))
        b.flat(hair, if (s > 0) Ink.BROWN else Ink.RED, 0.3)
    }
}

private fun mistletoeS(b: Buf, t: Double) {
    val d = if (tk(t, 420.0) % 2 == 0) 0 else 1
    val on = tk(t, 260.0) % 3
    b.ink(Ink.GREEN) {
        b.put(12, 0, 0.7); b.put(12, 1, 0.7)
        for (s in intArrayOf(-1, 1)) for (k in 1..6) {
            val y = 1 + (k + (if (s > 0) d else 1 - d)) / 2
            b.put(12 + s * k, y, 0.75); if (k in 2..5) b.put(12 + s * k, y + 1, 0.5)
        }
    }
    for ((i, c) in listOf(10 to 5, 13 to 5, 11 to 7).withIndex()) b.ink(Ink.WHITE) { for (x in 0..1) b.set(c.first + x, c.second, if (i == on) 0.6 else 1.0) }
}

// --- kiss: two giraffes cross their necks --------------------------------------------------------------------------------------------------------

private fun giraffes(b: Buf, t: Double) {
    val q = ease(up(t, 300.0, 500.0))
    val rise = 14 * (1 - ease(t / 240))
    val nod = if (t > 950) 0.6 * sin((t - 950) / 110) else 0.0
    for (s in intArrayOf(1, -1)) {
        // s = 1: rooted on the left, its head ends on the right and looks back left
        val fx = 12 - s * 6.0
        val hx = 12 - s * 6.5 + s * 13.5 * q
        val hy = 5.4 + rise
        val bend = 13.5 + rise
        val rgb = if (s == 1) Ink.AMBER else Ink.ORANGE
        val v = if (s == 1) 1.0 else 0.55
        // the neck: aslant across the other one, then straight up to the head
        val neck = Mask().seg(fx, 26.0 + rise, hx, bend, 3.6).seg(hx, bend, hx, hy, 3.4)
        val w = wide(neck)
        for (i in w.m.indices) if (w.m[i]) b.a[i] = 0f
        b.flat(neck, rgb, v)
        // the spots: a few dark cells down the neck
        for (k in 0..3) {
            val o = if (k % 2 == 0) 0.6 else -0.6
            val p = k / 4.0 + 0.08
            b.flat(Mask().cells(rnd(fx + (hx - fx) * p + o), rnd(25 + rise + (bend - 25 - rise) * p)), rgb, 0.0)
        }
        b.flat(Mask().cells(rnd(hx + 0.6), rnd(hy + 4.5)), rgb, 0.0)
        // the heads face each other, so each turns over as the necks cross: a long blunt muzzle, two little horns, an ear
        val look = if (q < 0.5) s else -s
        b.flat(Mask().circle(hx, hy + 0.4, 2.2).seg(hx, hy + 0.8, hx + look * 4.8, hy + 1.6 + nod * s, 2.8), rgb, v)
        b.ink(rgb) {
            val x = rnd(hx)
            val y = rnd(hy)
            for (d in intArrayOf(-1, 1)) { b.set(x + d, y - 2, v); b.set(x + d, y - 3, 1.0) }
            b.set(x - look * 3, y - 1, v); b.set(x - look * 4, y - 2, v)
            b.set(x + look, y, 0.0)
        }
    }
}

private fun giraffesS(b: Buf, t: Double) {
    val near = (t % 1200) > 450
    val d = if (near) 0 else 2
    for (s in intArrayOf(-1, 1)) b.ink(if (s < 0) Ink.AMBER else Ink.ORANGE) {
        fun p(x: Int, y: Int, v: Double) = b.put(12 + s * (x + d), y, v)
        for (x in 1..4) p(x, 19, 0.95)
        for (x in 2..5) p(x, 18, 0.95)
        p(4, 17, 0.8); p(6, 17, 0.6)
        for (k in 0..4) { p(4 + k / 2, 20 + k, if (k % 2 == 0) 0.9 else 0.4); p(5 + k / 2, 20 + k, if (k % 2 == 0) 0.4 else 0.9) }
    }
    if (near) b.ink(Ink.RED) { b.sprite(TINY_HEART, 11, 3, 0.6 + 0.4 * sin(t / 90)) }
}

// --- kiss: two fish, mouth to mouth -----------------------------------------------------------------------------------------------------------------

/** A fish looking right, its lips at the end of the middle row; - the gill. */
private val FISH = listOf(
    "......##....",
    "....#####...",
    "...#######..",
    "#..###.####.",
    "##.##-##.##.",
    "#####-######",
    "#####-######",
    "##.##-#####.",
    "#..###.####.",
    "...#######..",
    "....#####...",
    ".....##.....",
)

private fun fish(b: Buf, t: Double) {
    val gap = rnd(3 * (1 - ease(up(t, 250.0, 450.0))) + 11 * (1 - ease(t / 250)) + (if (t > 1000) 0.5 * (1 - cos((t - 1000) / 115)) else 0.0))
    for (s in intArrayOf(-1, 1)) {
        val wag = rnd(sin(t / 85 + s))
        b.ink(if (s < 0) Ink.ORANGE else Ink.CYAN) {
            for ((r, row) in FISH.withIndex()) for ((k, c) in row.withIndex()) if (c != '.')
                b.set(12 + s * (12 - k + gap), 8 + r + (if (k < 3) wag else 0), if (c == '#') (if (s < 0) 0.9 else 0.6) else 0.35)
        }
    }
    // bubbles from the kiss
    if (t > 600) for (k in 0..3) {
        val p = (t - 600 - k * 330) / 750
        if (p > 0 && p < 1) b.ink(Ink.ICE) { b.ring(12 + sin(p * 6 + k * 2) * 1.8, 9.5 - 10 * p, 0.9 + 1.0 * p, 0.8, 1.0) }
    }
}

private fun fishS(b: Buf, t: Double) {
    val d = if ((t % 1100) > 350) 0 else 2
    val wag = tk(t, 130.0) % 2
    for (s in intArrayOf(-1, 1)) b.ink(if (s < 0) Ink.ORANGE else Ink.CYAN) {
        fun p(x: Int, y: Int, v: Double) = b.put(12 + s * (x + d), y, v)
        for (y in 18..22) { val w = 2 - abs(y - 20); for (x in 3 - w..4 + w) if (!(x == 3 && y == 19)) p(x, y, 0.9) }
        p(1, 20, 1.0); p(7, 20, 0.8); p(8, 19, 0.8); p(8, 21, 0.8); p(9, 18 + wag, 0.8); p(9, 21 + wag, 0.8)
    }
    b.ink(Ink.ICE) { for (k in 0..1) { val q = (t / 1000 + k / 2.0) % 1.0; b.ring(12 + sin(q * 6 + k * 2) * 3, 8 - 8 * q, 1.2, 0.8, 0.85) } }
    b.clearWord()
}

// --- kiss: blown off the palm, it flies at us ---------------------------------------------------------------------------------------------------------

private fun blown(b: Buf, t: Double) {
    val q = ease(up(t, 420.0, 750.0))
    // the open palm, flat, its fingers to the right and the thumb up; it sinks away as the kiss grows
    val dy = 9 * (1 - ease(t / 230)) + 9 * q
    val hand = Mask().seg(-2.0, 24.0 + dy, 6.0, 20.0 + dy, 4.4).seg(6.0, 20.0 + dy, 14.0, 20.0 + dy, 4.0).seg(14.0, 19.2 + dy, 22.0, 18.6 + dy, 2.2)
    hand.seg(5.0, 19.0 + dy, 3.6, 14.6 + dy, 2.2)
    val lines = Mask().seg(14.0, 21.0 + dy, 19.0, 20.6 + dy, 0.9)
    if (dy < 9) b.ink(Ink.SKIN) { b.shade(hand.cut(lines), 0.55, lines) }
    // the kiss: two lips, tilted, a dark line between
    val w = 5.4 + 5.8 * q
    val cx = 13.0 - 1.0 * q + sin(t / 130) * 0.8 * (1 - q) * q * 4
    val cy = 13.0 + 9 * (1 - ease(t / 230)) - 1.6 * q
    val beat = if (t > 1170) 1 + 0.05 * sin((t - 1170) / 80) else 1.0
    b.front(turned(cx, cy, -0.38) { u, v -> inLips(u, v, w * beat, w * 0.64 * beat) && abs(v - 0.08 * w * (1 - cos(u / w * 5))) > 0.35 + 0.07 * w }, Ink.RED, 0.95)
    // the breath that takes it off
    if (t > 360 && t < 820) b.ink(Ink.ICE) { for (k in 0..2) { val p = up(t, 360.0 + k * 50, 360.0); b.soft(1.0 + 4 * p, 7.0 + k * 3, 4.0 + 4 * p, 7.0 + k * 3, 0.9 * (1 - p)) } }
}

private fun blownS(b: Buf, t: Double) {
    b.ink(Ink.SKIN) { for (x in 5..19) b.put(x, 20, if (x < 12) 0.8 else 0.9); for (x in 6..17) b.put(x, 21, 0.7); for (x in 7..12) b.put(x, 22, 0.5); b.put(8, 19, 0.8); b.put(8, 18, 0.8) }
    val q = (t / 1100) % 1.0
    val v = min(1.0, (1 - q) * 3)
    b.ink(Ink.RED) {
        if (q < 0.25) { for (x in 12..15) b.put(x, 18, 1.0); b.put(13, 17, 0.6); b.put(14, 17, 0.6) }
        else if (q < 0.5) b.sprite(listOf(".#.#.", "#####", ".###."), 10, rnd(6 - 4 * q), v)
        else b.sprite(listOf("..#.#..", ".#####.", "#.....#", ".#####.", "..###.."), 9, rnd(4 - 4 * q), v)
    }
    b.clearWord()
}

// --- kiss: two dark profiles on a lit disc -----------------------------------------------------------------------------------------------------------------

/** Him on the left with a tuft, her on the right with long hair: rows from 4 down; their lips share column 12. */
private val HIM = listOf(
    ".....##.#....", "....######...", "...########..", "...########..", "...########..", "...########..", "...########..", "....########.",
    "....#######..", "....#########", "....#######..", ".....######..", ".....#####...", ".....####....", ".....#####...", "...#########.",
    "..###########", ".############", ".############", "#############", "#############",
)
private val HER = listOf(
    "", "", "....#####...", "...#######..", "..#########.", "..#########.", "..#########.", ".##########.",
    "..#########.", "###########.", "..#########.", "..##########", "...#########", ".....#######", "....########", "..##########",
    "############", "############", "############", "############", "############",
)

private fun shadows(b: Buf, t: Double) {
    val r = 12.6 * ease(0.35 + t / 250)
    b.ink(Ink.AMBER) { Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= r) b.put(x, y, 0.9) } }
    val gap = rnd(3.4 * (1 - ease(up(t, 350.0, 550.0))) + 10 * (1 - ease(t / 260)))
    for ((y, row) in HIM.withIndex()) for ((x, c) in row.withIndex()) if (c == '#') b.set(x - gap, y + 4, 0.0)
    for ((y, row) in HER.withIndex()) for ((x, c) in row.withIndex()) if (c == '#') b.set(12 + x + gap, y + 4, 0.0)
}

private fun shadowsS(b: Buf, t: Double) {
    // a low moon over the word, under it a lit strip with two dark heads that meet
    b.ink(Ink.AMBER) {
        for (y in 0..7) for (x in 6..18) if (hypot(x - 12.0, y - 3.5) <= 3.6) b.put(x, y, 0.5)
        for (y in 17..23) for (x in 2..22) b.put(x, y, 0.85)
    }
    val d = if ((t % 1300) > 450) 0 else 2
    for (s in intArrayOf(-1, 1)) {
        fun p(x: Int, y: Int) = b.set(12 + s * (x + d), y, 0.0)
        for (y in 18..20) for (x in 1..3) p(x, y)
        p(0, 19); if (s > 0) { p(4, 18); p(4, 19) }
        for (x in 2..3) p(x, 21)
        for (x in 0..5) for (y in 22..23) if (x > 0 || d == 0) p(x, y)
    }
}

// --- kiss: two snails touch horns ------------------------------------------------------------------------------------------------------------------------------

/** A snail looking right: # the shell's spiral, b the body, o the balls of the horns. */
private val SNAIL = listOf(
    "........o..o",
    "........b..b",
    "..####..b.b.",
    ".#....#..bb.",
    "#..##..#.bbb",
    "#.#..#.#.bbb",
    "#.#.##.#.bb.",
    "#.#....#.bb.",
    "#..####..bb.",
    ".#......bbb.",
    "..#####.bb..",
    "bb.....bbb..",
    "bbbbbbbbbb..",
)

private fun snails(b: Buf, t: Double) {
    val gap = rnd(3 * (1 - ease(up(t, 200.0, 650.0))) + 11 * (1 - ease(t / 260)))
    val touch = t > 850
    for (s in intArrayOf(-1, 1)) for ((r, row) in SNAIL.withIndex()) for ((k, c) in row.withIndex()) {
        // the horns feel about: their balls bob by a cell
        val dy = if (c == 'o' && tk(t + (if (k > 9) 0 else 200), 260.0) % 2 == 0) 1 else 0
        val x = 12 + s * (12 - k + gap)
        val rgb = if (s < 0) Ink.LIME else Ink.PINK
        when (c) {
            '#' -> b.ink(if (s < 0) Ink.AMBER else Ink.VIOLET) { b.set(x, 8 + r, 0.95) }
            'b' -> b.ink(rgb) { b.set(x, 8 + r, 0.5) }
            'o' -> b.ink(rgb) { b.set(x, 8 + r + dy, 1.0) }
        }
    }
    if (touch) b.ink(Ink.RED) { b.sprite(HEART5, 10, 2, 0.7 + 0.3 * sin((t - 850) / 90)) }
}

private fun snailsS(b: Buf, t: Double) {
    val q = (t % 1600) / 1600
    val d = if (q < 0.2) 2 else if (q < 0.4) 1 else 0
    for (s in intArrayOf(-1, 1)) {
        fun p(x: Int, y: Int, v: Double) = b.put(12 + s * (x + d), y, v)
        b.ink(if (s < 0) Ink.LIME else Ink.PINK) { for (x in 2..8) p(x, 22, 0.8); p(2, 21, 0.9); p(2, 20, 0.9); p(1, 19, 0.9); p(0, 18, 1.0); p(3, 19, 0.7); p(3, 18, 0.8) }
        b.ink(if (s < 0) Ink.AMBER else Ink.VIOLET) { for (x in 4..8) for (y in 18..21) if (hypot(x - 6.0, y - 19.7) <= 2.2 && !(x == 6 && y == 20)) p(x, y, 0.95) }
    }
    if (d == 0) b.ink(Ink.RED) { b.sprite(TINY_HEART, 11, 3, 0.65 + 0.35 * sin(t / 100)) }
}

// --- kiss: two hedgehogs, nose to nose ---------------------------------------------------------------------------------------------------------------------------

/** A hedgehog looking right: W a needle's tip, m the needles under it, f the face, n the nose, l a foot. */
private val HEDGEHOG = listOf(
    "....W.W.W...",
    "..W.m.m.m.W.",
    "...mmmmmmm..",
    "WmWmWmWmWm..",
    ".mmmmmmmm...",
    "WmWmWmWm.f..",
    ".mmmmmmm.ff.",
    "WmWmWmm.f.f.",
    ".mmmmmm.fffn",
    "WmWmWmm.fff.",
    ".mmmmmmm.f..",
    "..ll....ll..",
)

private fun hedgehogs(b: Buf, t: Double) {
    val gap = rnd(3 * (1 - ease(up(t, 300.0, 450.0))) + 11 * (1 - ease(t / 260)))
    val walk = t < 700
    // at the touch their needles stand up, then lie down
    val fright = t > 760 && t < 1150
    val hop = if (walk && tk(t, 110.0) % 2 == 0) 1 else 0
    for (s in intArrayOf(-1, 1)) for ((r, row) in HEDGEHOG.withIndex()) for ((k, c) in row.withIndex()) {
        val x = 12 + s * (12 - k + gap)
        val y = 8 + r - (if (r < 11) hop else 0)
        when (c) {
            'W' -> b.ink(Ink.WHITE) {
                b.set(x, y, if (fright) 0.5 else 0.95)
                // longer by a cell, away from the middle of the back
                if (fright) b.set(if (k < 2) x + s else x, if (r < 4) y - 1 else y, 1.0)
            }
            'm' -> b.ink(Ink.BROWN) { b.set(x, y, 0.35) }
            'f' -> b.ink(Ink.CREAM) { b.set(x, y, 0.85) }
            'n' -> b.ink(Ink.ROSE) { b.set(x, y, 1.0) }
            'l' -> b.ink(Ink.CREAM) { b.set(x + (if (hop == 1) s else 0), y, 0.8) }
        }
    }
    if (t > 850) b.ink(Ink.RED) { b.sprite(HEART5, 10, rnd(6 - 4 * up(t, 850.0, 500.0)), 1.0) }
}

private fun hedgehogsS(b: Buf, t: Double) {
    val near = (t % 1200) > 400
    val d = if (near) 0 else 2
    for (s in intArrayOf(-1, 1)) {
        fun p(x: Int, y: Int, v: Double) = b.put(12 + s * (x + d), y, v)
        b.ink(Ink.BROWN) {
            for (x in 4..9) for (y in 18..22) if (hypot(x - 6.0, (y - 21.0) * 1.1) <= 3.2) p(x, y, 0.55)
            for (k in 0..3) p(4 + k * 2, 17 + abs(k - 1) / 2 + (if (near && tk(t, 160.0) % 2 == 0) 0 else 1), 1.0)
            p(9, 20, 0.9)
        }
        b.ink(Ink.CREAM) { p(3, 20, 0.9); p(3, 21, 0.9); p(3, 22, 0.9); p(2, 21, 0.9); p(2, 22, 0.7) }
        b.ink(Ink.WHITE) { p(1, 21, 1.0) }
    }
    if (near) b.ink(Ink.RED) { b.sprite(TINY_HEART, 11, 3, 0.65 + 0.35 * sin(t / 100)) }
}

// --- hug: a sweater hugs itself with its long sleeves -------------------------------------------------------------------------------------------------------------

private fun sweater(b: Buf, t: Double) {
    val dy = rnd(-18 * (1 - ease(t / 220)))
    val breathe = if (t > 950) 0.4 * sin((t - 950) / 130) else 0.0
    // the knit: little ticks, and a ribbed hem
    val knit = mask { x, y -> val yy = y - dy; yy in 7..20 && yy % 3 == 1 && (x + (yy / 3) % 2 * 2) % 4 == 0 || yy == 21 }
    b.ink(Ink.BLUE) { b.shade(Mask().poly(6.0, 4.0 + dy, 18.0, 4.0 + dy, 18.6, 23.0 + dy, 5.4, 23.0 + dy).cut(knit), 0.42, knit) }
    // the rolled neck
    b.front(Mask().rect(9, 1 + dy, 15, 3 + dy), Ink.SKY, 0.95, Mask().cells(10, 2 + dy, 12, 2 + dy, 14, 2 + dy))
    // the sleeves hang at first, then one after the other swing over and wrap round
    for (s in intArrayOf(1, -1)) {
        val w = ease(up(t, if (s == 1) 330.0 else 430.0, 520.0))
        val ex = 12 - s * (10.2 - 0.8 * w)
        val ey = 13.0 + dy + 1.5 * w
        val a = PI / 2 * (1 - w) - w * 0.12
        val len = 8.0 + 5.2 * w
        val hx = ex + s * cos(a) * len - s * breathe
        val hy = ey + sin(a) * len + (if (s == 1) 2.5 else -0.5) * w
        b.front(Mask().seg(12 - s * 7.0, 6.5 + dy, ex, ey, 4.0).seg(ex, ey, hx, hy, 3.8), Ink.SKY, 0.8)
        b.flat(Mask().circle(hx, hy, 1.9), Ink.WHITE, 1.0)
    }
}

private fun sweaterS(b: Buf, t: Double) {
    // the word wears it: the neck above, the sleeves cross below
    b.ink(Ink.SKY) {
        for (x in 9..15) for (y in 1..2) b.put(x, y, if (x % 2 == 0) 0.5 else 1.0)
        for (k in 0..3) for (x in 7 - k..17 + k) b.put(x, 4 + k, if ((x + k * 2) % 4 == 0) 0.2 else 0.6)
    }
    val q = ease(up(t % 1500, 100.0, 500.0)) * (1 - ease(up(t % 1500, 1250.0, 250.0)))
    val r = rnd(6 + 9 * q)
    for (k in 0..r) {
        val cuff = k >= r - 1
        val v = if (cuff) 1.0 else 0.65
        b.ink(if (cuff) Ink.WHITE else Ink.SKY) { b.put(22 - k, 18, v); b.put(22 - k, 19, v) }
        b.ink(if (cuff) Ink.WHITE else Ink.BLUE) { b.put(3 + k, 21, v); b.put(3 + k, 22, v) }
    }
}

// --- hug: two under one blanket, only the heads out --------------------------------------------------------------------------------------------------------------------

private fun blanket(b: Buf, t: Double) {
    val dy = 14 * (1 - ease(t / 240))
    val q = ease(up(t, 420.0, 450.0))
    val nod = if (t > 900) 0.5 * sin((t - 900) / 170) else 0.0
    // the heads lean together, their eyes shut
    for (s in intArrayOf(-1, 1)) {
        val cx = 12 + s * (5.6 - 0.9 * q)
        val cy = 6.8 + dy - s * nod + (if (s < 0) 0.0 else 0.8)
        val x = rnd(cx)
        val y = rnd(cy)
        val holes = Mask().cells(x, y + 2)
        if (t > 650) for (e in intArrayOf(-3, 2)) holes.cells(x + e, y, x + e + 1, y) else for (e in intArrayOf(-2, 2)) holes.cells(x + e, y - 1, x + e, y)
        b.front(Mask().circle(cx, cy, 4.5), Ink.SKIN, 0.85, holes)
        b.flat(mask { px, py -> hypot(px - cx, py - cy) <= 5.0 && py < cy - 2.4 }, if (s < 0) Ink.BROWN else Ink.RED, 0.3)
    }
    // the blanket: a wide mound in big checks with a bright hem, drawn tight in the middle
    val top = { x: Int -> 12.0 + dy - 1.2 * q + 0.055 * (x - 12.0).pow(2) * (1 - 0.4 * q) }
    val m = mask { x, y -> y >= top(x) }
    val seam = mask { x, y -> val yy = y - rnd(dy); m[x, y] && y - top(x) > 1.6 && (x == 12 || yy > 14 && yy % 5 == 1 || abs(x - 12) % 5 == 0) }
    b.front(m, Ink.ROSE, 0.5, seam)
    b.ink(Ink.WHITE) { for (x in 0..24) { val y = rnd(top(x) + 0.4); if (m[x, y]) b.set(x, y, 1.0) } }
}

private fun blanketS(b: Buf, t: Double) {
    val d = if (tk(t, 500.0) % 2 == 0) 0 else 1
    for ((i, cx) in intArrayOf(8, 16).withIndex()) b.ink(Ink.SKIN) {
        val o = if (i == 0) d else 1 - d
        for (y in 1..7) for (x in cx - 3..cx + 3) if (hypot(x - cx.toDouble(), y - 4.0) <= 3.3) b.put(x, y + o, if (y <= 2) 0.4 else 0.9)
        if (t % 1700 < 1500) { b.set(cx - 1, 4 + o, 0.0); b.set(cx + 1, 4 + o, 0.0) }
    }
    b.ink(Ink.ROSE) { for (y in 17..22) for (x in 0..24) if (y >= 17 + abs(x - 12) / 9) b.put(x, y, if (y == 17) 1.0 else if ((x / 3 + y / 2) % 2 == 0) 0.65 else 0.2) }
    b.clearWord()
}

// --- hug: two sea otters sleep afloat, holding paws ---------------------------------------------------------------------------------------------------------------------------

/** An otter's head: two ears, shut eyes, a pale muzzle (W) and a dark nose. */
private val OTTER = listOf(
    ".oo...oo.",
    ".ooooooo.",
    "ooooooooo",
    "o..ooo..o",
    "ooWW.WWoo",
    "ooWWWWWoo",
    ".ooWWWoo.",
    "..ooooo..",
)

private fun otters(b: Buf, t: Double) {
    val drift = 3 * (1 - ease(up(t, 250.0, 500.0))) + 4 * (1 - ease(t / 250))
    val bob = rnd(0.8 * sin(t / 230)).toDouble()
    // ripples round them
    b.ink(Ink.BLUE) {
        for (k in 0..2) {
            val r = 7 + (t / 260 + k * 2.4) % 7.2
            for (a in 0..40) { val g = a * PI / 20; if (sin(g * 5 + k) > 0) b.dot(12 + r * 1.1 * cos(g), 13 + r * 0.95 * sin(g), 0.3) }
        }
    }
    for (s in intArrayOf(-1, 1)) {
        val cx = 12 + s * (5.6 + drift)
        val bx = cx + s * 0.6
        val rgb = if (s < 0) Ink.BROWN else Ink.AMBER
        // the body on its back, hind paws out below
        val body = turned(bx, 16.4 + bob, PI / 2 - s * 0.12) { u, v -> (u / 6.6).pow(2) + (v / 3.7).pow(2) <= 1 }
        body.seg(bx - 1.2, 21.5 + bob, bx - 2.6, 23.5 + bob, 1.8).seg(bx + 1.2, 21.5 + bob, bx + 2.6, 23.5 + bob, 1.8)
        b.front(body, rgb, 0.4)
        // the free paw on the belly
        b.ink(Ink.CREAM) { b.soft(cx + s * 2.4, 13.5 + bob, cx, 16.0 + bob, 0.95) }
        // a dim head with ears, shut eyes; a bright muzzle with a dark nose
        val hx = rnd(cx)
        val hy = rnd(6.0 + bob)
        for (y in hy - 5..hy + 5) for (x in hx - 5..hx + 5) if (hypot(x - hx.toDouble(), y - hy.toDouble()) < 5.4) b.set(x, y, 0.0)
        for ((r, row) in OTTER.withIndex()) for ((k, c) in row.withIndex()) when (c) {
            'o' -> b.ink(rgb) { b.set(hx - 4 + k, hy - 4 + r, 0.5) }
            'W' -> b.ink(Ink.CREAM) { b.set(hx - 4 + k, hy - 4 + r, 1.0) }
        }
    }
    // the held paws
    val q = ease(up(t, 350.0, 450.0))
    for (s in intArrayOf(-1, 1)) b.flat(Mask().rect(min(rnd(12 + s * (drift + 1.5 * (1 - q))), 12 + s * rnd(3.0 + drift)), 13 + bob.toInt(), maxOf(rnd(12 + s * (drift + 1.5 * (1 - q))), 12 + s * rnd(3.0 + drift)), 14 + bob.toInt()), Ink.CREAM, 1.0)
}

private fun ottersS(b: Buf, t: Double) {
    val o = if (tk(t, 450.0) % 2 == 0) 0 else 1
    for ((i, cx) in intArrayOf(7, 17).withIndex()) {
        val y = 18 + (if (i == 0) o else 1 - o)
        b.ink(Ink.CREAM) {
            for (yy in 0..3) for (x in cx - 2..cx + 2) if (yy < 3 || abs(x - cx) < 2) b.put(x, y + yy, 0.85)
            b.set(cx - 1, y + 1, 0.0); b.set(cx + 1, y + 1, 0.0); b.set(cx, y + 2, 0.15)
        }
    }
    b.ink(Ink.AMBER) { for (x in 10..14) b.put(x, 20 + (if (x == 12) 0 else if (x < 12) o else 1 - o), 1.0) }
    b.ink(Ink.BLUE) { for (x in 3..21) b.put(x, if ((x + tk(t, 160.0)) % 4 < 2) 23 else 24, 0.5) }
}
