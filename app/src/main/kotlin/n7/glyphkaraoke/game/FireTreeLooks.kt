package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** More looks of the fire and the Christmas tree (15.12.2026: each was shown too often for its two or three looks). */
internal val FIRE_TREE_LOOKS: List<Look> = listOf(
    Look(Pic.FIRE, 3, "лес* ночь ночи ночью гитар* песн* camp* wood* night song*", ::campS, ::camp),
    Look(Pic.FIRE, 4, "сигарет* кури* дай дым* cigarette* smok* light", ::lighterS, ::lighter),
    Look(Pic.FIRE, 5, "дракон* сказк* зл* ярост* dragon* rage anger monster*", ::dragonS, ::dragon),
    Look(Pic.FIRE, 6, "крыл* птиц* пепл* пепел восста* лет* wing* ash ashes rise* fly", ::phoenixS, ::phoenix),
    Look(Pic.FIRE, 7, "нес* бег* вперед побед* путь run* carry hold win* way", ::torchS, ::torch),
    Look(Pic.FIRE, 8, "туши* потуш* спас* помог* вод* save help water out", ::extinguisherS, ::extinguisher),
    Look(Pic.FIRE, 9, "губ* вкус* язык* остр* lips taste* hot spicy sweet", ::chiliS, ::chili),
    Look(Pic.TREE, 2, "дед* мороз* подар* борода santa gift* present* claus", ::santaS, ::santa),
    Look(Pic.TREE, 3, "огн* огонь гирлянд* лес* light* lights shine deer", ::deerS, ::deer),
    Look(Pic.TREE, 4, "сладк* конфет* детств* sweet* candy sugar kid*", ::caneS, ::cane),
    Look(Pic.TREE, 5, "дом домой еду едем дорог* машин* home drive* driving road car", ::roofTreeS, ::roofTree),
    Look(Pic.TREE, 6, "двер* жду ждем круг* door* wait* around", ::wreathS, ::wreath),
    Look(Pic.TREE, 7, "ночь ночи неб* лун* лет* night sky moon fly*", ::sleighS, ::sleigh),
    Look(Pic.TREE, 8, "стол* запах* зим* снег* table winter snow smell*", ::tangerineS, ::tangerine),
    Look(Pic.TREE, 9, "искр* желан* загад* двенадцат* spark* wish* midnight bright", ::sparklerS, ::sparkler),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> (-1..1).any { dy -> (-1..1).any { dx -> m[x + dx, y + dy] } } }

/** [m] in front of what is drawn, a dark line round it. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    val w = wide(m)
    for (i in w.m.indices) if (w.m[i]) a[i] = 0f
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** A small picture with a colour for each letter of [keys]; '0' puts the cell out, '.' leaves it. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, v: Double, vararg keys: Pair<Char, Int>) {
    for (r in rows.indices) for ((k, ch) in rows[r].withIndex()) when (ch) {
        '.' -> {}
        '0' -> set(x0 + k, y0 + r, 0.0)
        else -> ink(keys.firstOrNull { it.first == ch }?.second ?: pen) { put(x0 + k, y0 + r, v) }
    }
}

/**
 * A living flame standing on ([cx], [base]), [w] cells to each side and [h] high: an orange body round a bright core, its tongue
 * swaying; [lean] blows its top sideways.
 */
private fun Buf.flame(cx: Double, base: Double, w: Double, h: Double, t: Double, lean: Double = 0.0) {
    if (h < 1) return
    Grid.each { x, y ->
        val u = (base - y) / h
        if (u < 0 || u > 1) return@each
        val mid = cx + lean * u * u + sin(t / 95 - u * 4) * u * 1.3
        val half = w * (1 - u).pow(0.75) * min(1.0, 0.6 + 1.6 * u)
        val off = abs(x - mid)
        if (off > half + 0.2) return@each
        val core = off < half * 0.5 && u < 0.55
        ink(if (core) Ink.YELLOW else if (off > half * 0.8 || u > 0.8) Ink.RED else Ink.ORANGE) { put(x, y, if (core) 1.0 else 0.62 - 0.12 * u) }
    }
}

private val FLAME_A = listOf("...#...", "..##...", "..###..", ".#####.", ".#####.", "..###..")
private val FLAME_B = listOf("...#...", "...##..", "..###..", ".#####.", ".#####.", "..###..")
private val CORE = listOf("......." , ".......", ".......", "...#...", "..###..", "...#...")

/** A little flame 5 wide and 6 high, its left top corner at [x0] - 1, [y0]. */
private fun Buf.tiny(x0: Int, y0: Int, t: Double) {
    ink(Ink.ORANGE) { sprite(if (tk(t, 130.0) % 2 == 0) FLAME_A else FLAME_B, x0 - 1, y0, 0.6) }
    ink(Ink.YELLOW) { sprite(CORE, x0 - 1, y0, 1.0) }
}

// --- fire: a campfire, a marshmallow on a stick browns over it -----------------------------------------------------------------

private fun camp(b: Buf, t: Double) {
    val s = min(1.0, 0.55 + t / 500)
    b.flame(10.0, 19.0, 5.8 * s, 15.0 * s + 0.8 * sin(t / 120), t)
    for (k in 0..2) { // sparks go up
        val q = ((t + k * 330) % 990) / 990
        b.ink(Ink.AMBER) { b.dot(7.0 + k * 3 + 1.5 * sin(t / 140 + k), 10 - 10 * q, 0.9 * (1 - q)) }
    }
    b.front(Mask().seg(3.0, 20.0, 17.0, 22.6, 2.3).seg(3.0, 22.6, 17.0, 20.0, 2.3), Ink.BROWN, 0.6)
    b.ink(Ink.AMBER) { for (x in intArrayOf(3, 17)) { b.set(x, 20, 0.9); b.set(x, 22, 0.9) } } // the cut ends
    // the stick comes from the right, the marshmallow turns brown
    val q = ease(t / 260)
    val dx = rnd(9 * (1 - q))
    val dy = if (t > 300 && tk(t, 300.0) % 2 == 0) 1 else 0
    val done = up(t, 700.0, 600.0)
    b.front(Mask().seg(19.0 + dx, 10.0 + dy, 24.0 + dx, 6.0, 1.2), Ink.BROWN, 0.5)
    b.front(Mask().rect(15 + dx, 9 + dy, 18 + dx, 12 + dy), if (done < 0.6) Ink.WHITE else Ink.CREAM, 1.0 - 0.25 * done)
    if (done > 0.4) b.ink(Ink.BROWN) { b.set(15 + dx, 12 + dy, 0.4); b.set(16 + dx, 12 + dy, 0.4); b.set(17 + dx, 11 + dy, 0.4) }
}

private fun campS(b: Buf, t: Double) {
    b.tiny(10, 17, t)
    b.ink(Ink.BROWN) { for (x in 7..17) b.put(x, 23, 0.6); b.put(8, 22, 0.6); b.put(16, 22, 0.6) }
    val x = 17 + (if (tk(t, 400.0) % 2 == 0) 0 else 1)
    b.ink(Ink.WHITE) { b.put(x - 1, 18, 1.0); b.put(x, 18, 1.0); b.put(x - 1, 19, 1.0); b.put(x, 19, 1.0) }
    b.ink(Ink.BROWN) { b.put(x + 1, 18, 0.5); b.put(x + 2, 17, 0.5) }
}

// --- fire: a lighter: a spark, a spark, and it burns --------------------------------------------------------------------------

private fun lighter(b: Buf, t: Double) {
    val lit = t >= 560
    val y0 = rnd(8 * (1 - ease(t / 200)))
    val body = Mask().rect(7, 13 + y0, 17, 24)
    val window = Mask().rect(10, 16 + y0, 14, 24)
    b.ink(Ink.CYAN) {
        b.shade(body.cut(window), 0.7, window)
        for (x in 10..14) for (y in 18 + y0..24) b.put(x, y, 0.28) // the gas in its window
    }
    b.ink(Ink.SILVER) { b.shade(Mask().rect(8, 9 + y0, 12, 11 + y0), 0.85) }
    val wheel = Mask().circle(15.5, 10.0 + y0, 2.2)
    val turn = tk(t, 60.0) % 2
    val holes = if (!lit && t % 280 < 140 && turn == 0) Mask().cells(15, 10 + y0, 16, 11 + y0) else Mask().cells(16, 10 + y0, 15, 9 + y0)
    b.ink(Ink.SILVER) { b.shade(wheel.cut(holes), 0.6, holes) }
    if (!lit) {
        val u = (t - 200) % 180
        if (t > 200 && u < 90) b.ink(Ink.YELLOW) { for ((x, y) in listOf(11 to 7, 9 to 5, 12 to 4, 14 to 6, 10 to 3)) b.put(x, y, if (hash(x * 7 + tk(t, 45.0)) < 0.6) 1.0 else 0.4) }
        return
    }
    b.flame(10.2, 7.5, 2.9 + 0.5 * (1 - up(t, 560.0, 200.0)), 8.0 * (1.15 - 0.15 * up(t, 560.0, 200.0)), t)
}

private fun lighterS(b: Buf, t: Double) {
    val on = t % 1400 > 400
    b.ink(Ink.SILVER) { for (x in 10..13) b.put(x, 6, 0.8); b.put(14, 5, 0.6); b.put(14, 6, 0.6) }
    b.ink(Ink.CYAN) { for (x in 9..15) b.put(x, 7, 0.7) }
    if (on) { b.ink(Ink.ORANGE) { b.sprite(if (tk(t, 130.0) % 2 == 0) listOf(".#.", ".#.", "###", "###", ".#.") else listOf("..#", ".#.", "###", "###", ".#."), 10, 0, 0.65) }; b.ink(Ink.YELLOW) { b.put(11, 3, 1.0); b.put(11, 4, 1.0) } }
    else if (tk(t, 90.0) % 2 == 0) b.ink(Ink.YELLOW) { b.put(11, 4, 1.0); b.put(9, 2, 0.7); b.put(13, 3, 0.7) }
}

// --- fire: a dragon's head breathes a long flame ----------------------------------------------------------------------------------

private val DRAGON = listOf(
    "..hh............",
    "...hhh..........",
    "....hhggg.......",
    "hh..gggggggg....",
    ".hhggg000gggg...",
    "..gggg0w0ggggggg",
    "..gggg000ggg0ggg",
    "...ggggggggggggg",
    "..gggggggw0w0w00",
    ".hggggg000000000",
    "..ggggg000000000",
    ".hggggggw0w0w0..",
    "..ggggggggggggg.",
    ".hgggggggggggg..",
    "..gggggggg......",
    ".hgggggg........",
)

private fun dragon(b: Buf, t: Double) {
    val fire = t > 320
    val x0 = rnd(-14 * (1 - ease(t / 220))) + (if (fire && tk(t, 110.0) % 2 == 0) -1 else 0)
    val y0 = 3
    if (fire) {
        // the flame: out of the mouth, wider and wider, its edge ragged
        val len = 17 * ease((t - 320) / 220)
        Grid.each { x, y ->
            val d = x - 8.0
            if (d < 0 || d > len) return@each
            val half = 0.9 + max(0.0, d - 6) * 0.62 + (if (d > 7) 1.1 * sin(d * 1.1 - t / 45) else 0.0)
            val off = abs(y - 12.5)
            if (off > half) return@each
            val core = off < half * 0.5 && d < len * 0.8
            b.ink(if (core) Ink.YELLOW else if (off > half * 0.75) Ink.RED else Ink.ORANGE) { b.put(x, y, if (core) 1.0 else 0.6) }
        }
    }
    val skin = mask { x, y -> DRAGON.getOrNull(y - y0)?.getOrNull(x - x0) == 'g' }
    val near = wide(skin)
    for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (near[x, y] && y !in 12..13) b.a[y * Grid.N + x] = 0f
    b.ink(Ink.GREEN) { b.shade(skin, 0.6, over = true) }
    for (r in DRAGON.indices) for ((k, ch) in DRAGON[r].withIndex()) if (ch == 'w' || ch == 'h') b.ink(if (ch == 'w') Ink.WHITE else Ink.AMBER) { b.set(x0 + k, y0 + r, 1.0) }
}

private fun dragonS(b: Buf, t: Double) {
    val u = t % 1300
    b.ink(Ink.GREEN) { b.sprite(listOf(".##...", "#####.", "##.###", "####..", "#####.", ".###.."), 4, 1, 0.75) }
    val len = if (u < 250) 0 else min(11, tk(u - 250, 45.0))
    if (len > 0) for (d in 0 until len) {
        val half = if (d < 2) 0 else if (d < 6) 1 else 2
        for (k in -half..half) if (hash(d * 5 + k * 3 + tk(t, 80.0)) < 0.85) b.ink(if (k == 0) Ink.YELLOW else Ink.ORANGE) { b.put(9 + d, 4 + k, if (k == 0) 1.0 else 0.6) }
    }
}

// --- fire: a phoenix rises, its wings and tail are flames ------------------------------------------------------------------------

private fun phoenix(b: Buf, t: Double) {
    val dy = rnd(13 * (1 - ease(t / 320)))
    val beat = sin(t / 130)
    for (sg in intArrayOf(-1, 1)) for (d in 3..11) {
        // a feather is two cells wide, a dark cell between two feathers
        if (d == 5 || d == 8) continue
        val top = 10.5 - 0.95 * d * (0.75 + 0.35 * beat) + 0.05 * d * d
        val feather = if (d < 5) 9.0 else if (d < 8) 7.5 else 5.5
        val bottom = top + feather + 1.2 * sin(t / 80 + d * 2.1)
        for (y in floor(top).toInt()..floor(bottom).toInt()) {
            val q = (y - top) / (bottom - top)
            b.ink(if (q < 0.3) Ink.RED else if (q < 0.65) Ink.ORANGE else Ink.YELLOW) { b.put(12 + sg * d, y + dy, 0.5 + 0.5 * q) }
        }
    }
    b.ink(Ink.AMBER) { b.shade(Mask().ellipse(12.0, 12.5 + dy, 1.6, 4.6), 0.95) }
    // the head, its crest and beak
    b.ink(Ink.YELLOW) { b.shade(Mask().circle(12.0, 6.2 + dy, 1.7), 1.0); b.put(11, 3 + dy, 0.8); b.put(13, 3 + dy, 0.8); b.put(12, 2 + dy, 1.0) }
    b.set(12, 6 + dy, 0.0)
    // the tail: three tongues
    for (k in -1..1) for (y in 18..24) {
        val q = (y - 18) / 6.0
        b.ink(if (q < 0.5) Ink.ORANGE else Ink.RED) { b.dot(12 + k * (1.4 + 3.4 * q) + 0.8 * sin(t / 90 - y * 0.8) * q, (y + dy).toDouble(), 0.95 - 0.4 * q) }
    }
}

private fun phoenixS(b: Buf, t: Double) {
    val w = tk(t, 200.0) % 2
    b.ink(Ink.ORANGE) { b.sprite(if (w == 0) listOf("#.........#", "##.......##", ".###...###.", "..##.#.##..", ".....#.....") else listOf("...........", "..##...##..", ".####.####.", "##..#.#..##", "#.........#"), 7, 1, 0.75) }
    b.ink(Ink.YELLOW) { b.put(12, 1, 1.0); b.put(12, 2, 1.0); b.put(12, 3, 1.0); b.put(12, 4, 1.0); b.dot(12 + sin(t / 110), 6.0, 0.9); b.dot(12 + 1.5 * sin(t / 110 - 0.8), 7.0, 0.6) }
    for (k in 0..3) { val q = ((t + k * 300) % 1200) / 1200; b.ink(Ink.RED) { b.dot(6.0 + k * 4, 17 + 6 * q, 0.9 * (1 - q)) } }
}

// --- fire: a running torch, tilted forward, the flame streams back ----------------------------------------------------------------

private fun torch(b: Buf, t: Double) {
    val step = abs(sin(t / 150))
    val dx = rnd(-14 * (1 - ease(t / 260)))
    val y0 = 12 - rnd(1.4 * step)
    b.flame(15.5 + dx, (y0 - 1).toDouble(), 4.6, 12.5, t, lean = -9.0)
    // it leans the way it runs: a cup, and the body under it down to a thin end
    b.front(Mask().poly(11.0 + dx, y0 + 3.6, 18.4 + dx, y0 + 3.6, 9.4 + dx, 25.0, 6.4 + dx, 25.0), Ink.SILVER, 0.55)
    b.front(Mask().poly(9.6 + dx, y0 - 0.4, 21.4 + dx, y0 - 0.4, 19.0 + dx, y0 + 2.4, 11.0 + dx, y0 + 2.4), Ink.AMBER, 0.95)
    for (k in 0..2) { // sparks left behind
        val q = ((t + k * 260) % 780) / 780
        b.ink(Ink.AMBER) { b.dot(6 - 6 * q + dx, 3.0 + k * 2.5 + 2 * sin(q * 5 + k), 1 - q) }
    }
}

private fun torchS(b: Buf, t: Double) {
    for (x in intArrayOf(5, 17)) {
        b.ink(Ink.ORANGE) { b.sprite(if (tk(t + x * 40, 130.0) % 2 == 0) listOf(".#.", "##.", "###", "###") else listOf(".#.", ".##", "###", "###"), x, 16, 0.65) }
        b.ink(Ink.YELLOW) { b.put(x + 1, 18, 1.0); b.put(x + 1, 19, 1.0) }
        b.ink(Ink.SILVER) { b.put(x, 20, 0.8); b.put(x + 1, 20, 0.8); b.put(x + 2, 20, 0.8); b.put(x + 1, 21, 0.7); b.put(x + 1, 22, 0.6) }
    }
}

// --- fire: an extinguisher blows a fire out ----------------------------------------------------------------------------------------

private fun extinguisher(b: Buf, t: Double) {
    val out = up(t, 650.0, 600.0)
    b.flame(18.5, 22.0, 4.6 * (1 - 0.5 * out), 14.0 * (1 - out), t)
    if (out >= 1) for (k in 0..2) { val q = ((t + k * 200) % 600) / 600; b.ink(Ink.SILVER) { b.dot(18 + 1.5 * sin(q * 5 + k), 21 - 11 * q, 0.7 * (1 - q)) } }
    // the cylinder, its label and valve, the horn pointing at the fire
    val body = Mask().rect(3, 11, 9, 22).rect(4, 10, 8, 10)
    val label = Mask().rect(4, 15, 8, 17)
    b.ink(Ink.RED) { b.shade(body.cut(label), 0.75, label) }
    b.ink(Ink.WHITE) { for (x in 5..7) b.put(x, 16, 0.9) }
    b.ink(Ink.SILVER) { b.shade(Mask().rect(5, 7, 7, 8).seg(3.0, 5.0, 8.0, 6.0, 1.2), 0.9); b.shade(Mask().poly(8.4, 6.4, 12.0, 5.5, 12.6, 10.6, 8.4, 8.4), 0.8) }
    if (t > 380 && out < 1) for (k in 0 until 9) { // puffs of foam
        val q = ((t - 380) / 420 + k / 9.0) % 1.0
        if (t - 380 < q * 420) continue
        b.ink(Ink.WHITE) { b.disc(13.5 + 6.5 * q, 9.5 + 8.5 * q + (k % 3 - 1) * 3.0 * q, 0.7 + 1.5 * q, 0.95 - 0.4 * q) }
    }
}

private fun extinguisherS(b: Buf, t: Double) {
    val u = t % 1500
    b.ink(Ink.RED) { b.sprite(listOf("###", "###", "###", "###"), 7, 20, 0.8) }
    b.ink(Ink.SILVER) { b.put(8, 18, 0.9); b.put(9, 18, 0.9); b.put(10, 18, 0.9); b.put(8, 19, 0.6) }
    if (u < 900) b.tiny(15, 17 + rnd(2.0 * up(u, 500.0, 400.0)), t)
    if (u in 350.0..1150.0) b.ink(Ink.WHITE) { for (d in 1..5) if ((d + tk(t, 70.0)) % 3 != 0) { b.put(10 + d, 18 + d / 3, 0.9); b.put(10 + d, 19 + d / 3, 0.6) } }
}

// --- fire: a chili pepper, its tip is alight -------------------------------------------------------------------------------------

/** The middle of the pepper at [u] (0 at the stem, 1 at the tip). */
private fun chiliAt(u: Double) = (5.0 + 14.5 * u) to (11.5 + 8.0 * sin(PI * (0.08 + 0.78 * u)))

private fun chili(b: Buf, t: Double) {
    val k = pop(t)
    val shake = if (t > 350 && tk(t, 70.0) % 2 == 0) 1 else 0
    val body = Mask()
    for (i in 0..40) { val u = i / 40.0; val (x, y) = chiliAt(u); body.circle(x + shake, y, k * (4.0 * (1 - u).pow(0.55) + 0.7)) }
    b.ink(Ink.RED) { b.shade(body, 0.72) }
    // the gloss along its back
    b.ink(Ink.WHITE) { for (i in 4..18) { val (x, y) = chiliAt(i / 40.0); b.set(rnd(x + 1.2) + shake, rnd(y - 1.9), if (i < 14) 1.0 else 0.8) } }
    b.front(Mask().ellipse(4.0 + shake, 9.6, 3.6, 1.6), Ink.GREEN, 0.8)
    b.ink(Ink.GREEN) { b.shade(Mask().seg(3.0 + shake, 8.0, 5.0 + shake, 3.5, 1.8), 0.8) }
    if (t < 300) return
    val (tx, ty) = chiliAt(1.0)
    b.flame(tx + shake, ty + 0.5, 3.9, 12.0 * ease((t - 300) / 220), t)
}

private fun chiliS(b: Buf, t: Double) {
    b.ink(Ink.GREEN) { b.put(5, 18, 0.8); b.put(6, 19, 0.8) }
    b.ink(Ink.RED) { b.sprite(listOf(".##.........", "#####.....#.", "###########.", ".########..."), 6, 19, 0.8) }
    b.ink(Ink.WHITE) { b.put(8, 20, 1.0); b.put(9, 20, 1.0) }
    b.ink(Ink.ORANGE) { b.sprite(if (tk(t, 120.0) % 2 == 0) listOf(".#.", "##.", "###") else listOf(".#.", ".##", "###"), 15, 17, 0.7) }
    b.ink(Ink.YELLOW) { b.put(16, 19, 1.0) }
}

// --- tree: Father Christmas, face to face; he winks -----------------------------------------------------------------------------------

private fun santa(b: Buf, t: Double) {
    val dy = rnd(-9 * (1 - ease(t / 220))) + (if (t > 1100 && tk(t, 120.0) % 2 == 0) 1 else 0)
    val wink = t in 700.0..1050.0
    // a round white beard up to the hat, the face in it
    val face = mask { x, y -> val v = y - dy; v in 8..14 && abs(x - 12.0) <= (if (v < 12) 5.4 else 4.4) }
    val beard = mask { x, y -> val v = y - dy; v >= 8 && hypot((x - 12.0) / 1.05, v - 13.5) <= 9.2 + 0.7 * cos((x - 12) * 1.6) }.cut(face)
    val eyes = Mask().rect(8, 10 + dy, 9, 11 + dy)
    if (wink) eyes.rect(14, 11 + dy, 16, 11 + dy) else eyes.rect(15, 10 + dy, 16, 11 + dy)
    b.ink(Ink.WHITE) { b.shade(beard, 0.68, face) }
    b.ink(Ink.SKIN) { for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (face[x, y]) b.set(x, y, 0.2) }
    b.ink(Ink.WHITE) { for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (eyes[x, y]) b.set(x, y, 1.0) }
    // the moustache and the mouth under it
    val tash = mask { x, y -> val d = abs(x - 12); val v = y - dy; v in 14..16 && d in 1..6 && v - 14 <= (if (d < 4) 1 else 2) && v - 14 >= (if (d >= 5) 1 else 0) }
    b.ink(Ink.WHITE) { for (y in 0 until Grid.N) for (x in 0 until Grid.N) if (tash[x, y]) b.set(x, y, 1.0) }
    for (x in 8..16) for (v in 16..19) if (!tash[x, v + dy] && hypot((x - 12) / 1.5, v - 16.0) < 2.6) b.set(x, v + dy, 0.0)
    b.ink(Ink.RED) { for (x in 11..13) b.set(x, 18 + dy, 0.5) }
    b.ink(Ink.ROSE) { for (x in 11..13) for (v in 12..13) b.set(x, v + dy, 0.8) }
    // the hat: it flops to the right, a ball on its end
    b.ink(Ink.RED) { b.shade(Mask().poly(6.0, 5.4 + dy, 18.0, 5.4 + dy, 20.0, 1.0 + dy, 12.0, -2.0 + dy), 0.5) }
    b.front(Mask().rect(5, 5 + dy, 19, 7 + dy), Ink.WHITE, 1.0)
    b.front(Mask().circle(20.5, 4.5 + dy + (if (tk(t, 250.0) % 2 == 0) 0 else 1), 1.9), Ink.WHITE, 1.0)
}

private fun santaS(b: Buf, t: Double) { // the word gets a hat and a beard
    val s = if (tk(t, 300.0) % 2 == 0) 0 else 1
    b.ink(Ink.RED) { b.sprite(listOf("....#####..", "...########", "..#########", ".##########"), 6, 1, 0.55) }
    b.ink(Ink.WHITE) {
        for (x in 6..18) { b.put(x, 6, 1.0) }
        b.put(19, 3 + s, 1.0); b.put(20, 3 + s, 1.0); b.put(19, 4 + s, 1.0); b.put(20, 4 + s, 1.0)
        b.sprite(listOf("#############", ".###########.", "..#########..", "...#.###.#..."), 6, 18 + s, 0.8)
    }
}

// --- tree: a deer looks at us, lamps light up along its antlers -------------------------------------------------------------------------

private val ANTLER = listOf(2 to 8, 4 to 6, 6 to 4, 7 to 1)

private fun deer(b: Buf, t: Double) {
    val dy = rnd(12 * (1 - ease(t / 240)))
    for (sg in intArrayOf(-1, 1)) {
        fun ln(x0: Double, y0: Double, x1: Double, y1: Double) = b.ink(Ink.BROWN) { b.soft(12 + sg * x0, y0 + dy, 12 + sg * x1, y1 + dy, 0.5) }
        ln(2.0, 11.0, 5.0, 7.0); ln(5.0, 7.0, 10.0, 5.0); ln(5.0, 7.0, 5.0, 2.0); ln(8.0, 6.0, 8.0, 2.0); ln(4.0, 8.5, 9.5, 9.0)
        val ears = Mask().poly(12 + sg * 3.0, 11.6 + dy, 12 + sg * 9.0, 11.0 + dy, 12 + sg * 4.0, 15.0 + dy)
        b.ink(Ink.BROWN) { b.shade(ears, 0.5) }
    }
    val head = Mask().ellipse(12.0, 14.6 + dy, 5.4, 4.0).ellipse(12.0, 19.0 + dy, 3.6, 4.4)
    val holes = Mask().rect(11, 19 + dy, 13, 20 + dy).cells(12, 21 + dy) // the nose
    val blink = t % 900 > 800
    for (x in intArrayOf(9, 15)) if (blink) holes.cells(x, 15 + dy) else holes.cells(x, 14 + dy, x, 15 + dy)
    b.ink(Ink.AMBER) { b.shade(head.cut(holes), 0.72, holes) }
    // the lamps come on one by one, then run
    if (t < 280) return
    val lamps = listOf(-10 to 5, -8 to 2, -5 to 2, -9 to 9, 9 to 9, 5 to 2, 8 to 2, 10 to 5)
    for ((i, l) in lamps.withIndex()) {
        if (t < 280 + i * 60) break
        val v = if (t < 800) 1.0 else if ((i + tk(t, 170.0)) % 3 == 0) 1.0 else 0.6
        b.ink(Ink.any(i)) { for ((ax, ay) in listOf(0 to 0, (if (l.first < 0) 1 else -1) to 0, 0 to 1, (if (l.first < 0) 1 else -1) to 1)) b.set(12 + l.first + ax, l.second + ay + dy, v) }
    }
}

private fun deerS(b: Buf, t: Double) {
    for (sg in intArrayOf(-1, 1)) {
        b.ink(Ink.BROWN) { for ((x, y) in listOf(2 to 7, 2 to 6, 3 to 5, 4 to 4, 5 to 4, 6 to 3, 4 to 3, 4 to 2, 7 to 2)) b.put(12 + sg * x, y, 0.5) }
        for ((i, l) in listOf(4 to 1, 7 to 1, 8 to 3, 2 to 4).withIndex()) b.ink(Ink.any(i + sg)) { b.put(12 + sg * l.first, l.second, if ((i + tk(t, 220.0)) % 2 == 0) 1.0 else 0.45) }
    }
    b.ink(Ink.AMBER) { b.sprite(listOf("#####", "#####", ".###."), 10, 18, 0.6) }
}

// --- tree: a candy cane across the disc, its stripes run ---------------------------------------------------------------------------------

private fun cane(b: Buf, t: Double) {
    val dy = 14 * (1 - ease(t / 260))
    Grid.each { x, y ->
        // along the cane and across it: the straight part, then round the hook
        val py = y - dy
        val along: Double
        val off: Double
        if (py >= 8.5) {
            if (x > 10) { off = x - 16.0; along = 24 - py } else { off = 6.0 - x; along = 15.5 + 5 * PI + (py - 8.5); if (py > 12.5) return@each }
        } else {
            val a = atan2(8.5 - py, x - 11.0)
            off = hypot(x - 11.0, py - 8.5) - 5.0
            along = 15.5 + 5 * a
        }
        if (abs(off) > 2.5) return@each
        val s = ((along + off * 0.9 - t / 70) % 6 + 6) % 6
        if (s < 3) b.ink(Ink.WHITE) { b.put(x, y, if (abs(off) > 2) 0.8 else 1.0) } else b.ink(Ink.RED) { b.put(x, y, 0.28) }
    }
    if (t > 450) b.ink(Ink.WHITE) { val k = tk(t, 260.0) % 3; val (x, y) = listOf(4 to 18, 21 to 6, 9 to 20)[k]; b.plus(x, y, 0.9) }
}

private fun caneS(b: Buf, t: Double) {
    for (x in 4..19) for (y in 20..21) stripe(b, x, y, x + y, t)
    for ((i, p) in listOf(20 to 20, 20 to 19, 19 to 18, 18 to 18, 17 to 18).withIndex()) stripe(b, p.first, p.second, 41 + i, t)
}

private fun stripe(b: Buf, x: Int, y: Int, s: Int, t: Double) {
    if (Math.floorMod(s - tk(t, 130.0), 4) < 2) b.ink(Ink.WHITE) { b.put(x, y, 1.0) } else b.ink(Ink.RED) { b.put(x, y, 0.35) }
}

// --- tree: a car carries the tree home on its roof ------------------------------------------------------------------------------------------

private fun roofTree(b: Buf, t: Double) {
    val dx = rnd(-22 * (1 - ease(t / 320)))
    val hop = if (tk(t, 160.0) % 2 == 0) 0 else 1
    // the tree lies with its top forward (to the right), three skirts of branches
    val tree = Mask()
    for (x in 4..21) { val d = 21 - x; val half = when { d < 6 -> 0.4 + d * 0.5; d < 12 -> 1.4 + (d - 6) * 0.5; else -> 2.4 + (d - 12) * 0.45 }; for (y in 0..10) if (abs(y - 5.0) <= half) tree[x + dx, y + hop] = true }
    b.ink(Ink.BROWN) { for (x in 1..2) for (y in 4..6) b.put(x + dx, y + hop, 0.6) }
    b.ink(Ink.GREEN) { b.shade(tree, 0.6) }
    for ((i, p) in listOf(6 to 3, 8 to 7, 11 to 4, 13 to 6, 17 to 5).withIndex()) b.ink(Ink.any(i)) { b.set(p.first + dx, p.second + hop, if ((i + tk(t, 200.0)) % 2 == 0) 1.0 else 0.45) }
    // the car under it
    val car = Mask().poly(4.0 + dx, 15.4 + hop, 7.0 + dx, 10.6 + hop, 16.0 + dx, 10.6 + hop, 19.0 + dx, 15.4 + hop).rect(1 + dx, 15 + hop, 23 + dx, 19 + hop)
    val glass = Mask().rect(8 + dx, 12 + hop, 10 + dx, 14 + hop).rect(13 + dx, 12 + hop, 15 + dx, 14 + hop)
    b.front(car, Ink.RED, 0.75, glass)
    b.ink(Ink.YELLOW) { b.set(22 + dx, 16 + hop, 1.0); b.set(23 + dx, 16 + hop, 1.0) }
    for (x in intArrayOf(6, 18)) { b.front(Mask().circle(x + dx.toDouble(), 20.0, 2.3), Ink.SILVER, 0.85); b.set(x + dx, 20, 0.0) }
    b.ink(Ink.ICE) { for (x in 0 until Grid.N) if (Math.floorMod(x + tk(t, 45.0), 6) < 3) b.put(x, 23, 0.5) }
}

private fun roofTreeS(b: Buf, t: Double) {
    val x = rnd((((t + 600) % 2000) / 2000) * 34) - 9
    b.ink(Ink.GREEN) { b.sprite(listOf("###....", "#######", "###...."), x + 1, 16, 0.75) }
    b.ink(Ink.RED) { b.sprite(listOf(".#####..", "#########"), x, 20, 0.8) }
    b.ink(Ink.SILVER) { b.put(x + 2, 22, 1.0); b.put(x + 6, 22, 1.0) }
}

// --- tree: a wreath with a bow, its lamps run round -----------------------------------------------------------------------------------------

private val BOW = listOf("##.......##", "####...####", "####.#.####", "####.#.####", "####...####", "##..#.#..##", "...##.##...")

private fun wreath(b: Buf, t: Double) {
    val k = pop(t)
    b.ink(Ink.GREEN) {
        Grid.each { x, y ->
            val r = hypot(x - 12.0, y - 11.5) / k
            val a = atan2(y - 11.5, x - 12.0)
            // the needles stick out: a ragged edge inside and out
            val rag = 0.5 * sin(a * 18 + r * 1.2)
            if (r > 5.8 - rag * 0.6 && r < 10.4 + rag) b.put(x, y, 0.34 + 0.22 * hash(x * 31 + y * 17))
        }
    }
    if (t >= 200) for (i in 0 until 9) {
        val a = -PI / 2 + (i + 0.5) * 2 * PI / 9 + PI
        val on = Math.floorMod(i - tk(t, 130.0), 3) == 0
        val x = rnd(12 + 8.0 * cos(a))
        val y = rnd(11.5 + 8.0 * sin(a))
        b.ink(Ink.any(i)) { for (dx in 0..1) for (dy in 0..1) b.set(x + dx - 1 + (if (x > 12) 1 else 0), y + dy, if (on) 1.0 else 0.0) }
    }
    // the bow at the bottom
    if (t < 140) return
    b.front(mask { x, y -> BOW.getOrNull(y - 16)?.getOrNull(x - 7) == '#' }, Ink.RED, 0.95)
}

private fun wreathS(b: Buf, t: Double) {
    for (i in 0 until 24) {
        val a = i * PI / 12
        val x = rnd(12 + 11.0 * cos(a))
        val y = rnd(12 + 11.0 * sin(a))
        if (y in 8..16) continue
        if (i % 2 == 0) b.ink(Ink.any(i / 2)) { b.put(x, y, if (Math.floorMod(i / 2 - tk(t, 150.0), 3) == 0) 1.0 else 0.5) } else b.ink(Ink.GREEN) { b.put(x, y, 0.4) }
    }
    b.ink(Ink.RED) { b.sprite(listOf("##...##", "#######", "##...##"), 9, 20, 0.9) }
}

// --- tree: a deer gallops across the moon, and the sleigh it pulls comes after it, black on white --------------------------------------------------------------------------------

private val SLEIGH = listOf(
    "......##..........",
    ".....####.........",
    "..##..###.........",
    ".####.###.........",
    ".####.####........",
    ".####.######....##",
    "##..........#####.",
    "################..",
    ".##############...",
    "..############....",
    "...#........#.....",
    "...#........#...#.",
    ".###############..",
)
private val GALLOP = listOf(
    "......#.#.",
    "......###.",
    ".......##.",
    ".......###",
    "......###.",
    ".########.",
    "########..",
    "#######...",
)

private fun sleigh(b: Buf, t: Double) {
    val k = min(1.0, 0.6 + t / 350)
    b.ink(Ink.CREAM) { b.shade(Mask().circle(12.0, 12.0, 12.2 * k), 0.62) }
    val x0 = rnd(-28 + 32 * ease((t + 60) / 1000))
    val y0 = rnd(5.5 + 0.9 * sin(t / 190))
    for (r in SLEIGH.indices) for ((i, ch) in SLEIGH[r].withIndex()) if (ch == '#') b.set(x0 + i, y0 + r, 0.0)
    for (x in x0 + 12..x0 + 24) if (x < x0 + 24) b.set(x, y0 + 4 - (x - x0 - 12) / 8, 0.0) // the reins
    val dy = rnd(7 - 0.9 * sin(t / 130))
    for (r in GALLOP.indices) for ((i, ch) in GALLOP[r].withIndex()) if (ch == '#') b.set(x0 + 24 + i, dy + r, 0.0)
    // its legs: stretched out, then gathered
    val legs = if (tk(t, 110.0) % 2 == 0) listOf(0 to 0, -1 to 1, 1 to 0, 6 to 0, 7 to 1, 8 to 1) else listOf(1 to 0, 2 to 1, 2 to 0, 5 to 0, 4 to 1, 5 to 1)
    for ((x, y) in legs) b.set(x0 + 24 + x, dy + 8 + y, 0.0)
}

private fun sleighS(b: Buf, t: Double) {
    val x = rnd((((t + 700) % 2200) / 2200) * 40) - 14
    val y = 1 + rnd(0.8 * sin(t / 200))
    b.ink(Ink.RED) { b.sprite(listOf(".##.....", ".##.....", "#####...", ".####..."), x, y, 0.85) }
    b.ink(Ink.SILVER) { for (k in 0..5) b.put(x + k, y + 5, 0.6); b.put(x + 6, y + 3, 0.4); b.put(x + 7, y + 3, 0.4) }
    b.ink(Ink.BROWN) { b.sprite(listOf("....#.", "....##", "#####.", "####..", if (tk(t, 130.0) % 2 == 0) "#..#.." else ".##..."), x + 8, y, 0.9) }
}

// --- tree: a tangerine, whole; its peel falls open and the segments come apart -----------------------------------------------------------------

private fun tangerine(b: Buf, t: Double) {
    if (t < 420) {
        val ball = Mask().ellipse(12.0, 13.0, 9.6 * pop(t), 8.8 * pop(t))
        val pores = Mask().cells(8, 11, 13, 9, 16, 13, 10, 16, 15, 17, 6, 14, 12, 13)
        b.ink(Ink.ORANGE) { b.shade(ball.cut(pores), 0.75, pores) }
        b.front(Mask().ellipse(15.5, 3.6, 4.2, 1.8), Ink.GREEN, 0.85)
        b.ink(Ink.BROWN) { b.put(11, 4, 0.7); b.put(11, 3, 0.7) }
        return
    }
    val q = ease((t - 420) / 380)
    // the peel: five petals open under it
    b.ink(Ink.AMBER) {
        Grid.each { x, y ->
            val r = hypot(x - 12.0, y - 12.0)
            val a = atan2(y - 12.0, x - 12.0) + PI / 2
            val edge = 7.5 + q * 5.0 * cos(2.5 * a).pow(2)
            if (r <= edge && r > 8.2) b.put(x, y, 0.26)
        }
    }
    // nine segments round the middle, a dark cell between them; they take turns to step out
    val n = 8
    val turn = tk(t - 800, 150.0)
    Grid.each { x, y ->
        val dx = x - 12.0
        val dy = y - 12.0
        val a = atan2(dy, dx) + PI + PI / n
        val i = floor(a / (2 * PI / n)).toInt() % n
        val mid = (i + 0.5) * 2 * PI / n - PI - PI / n
        val out = if (t > 800 && Math.floorMod(turn, n) == i) 1.2 else 0.0
        val sx = dx - out * cos(mid)
        val sy = dy - out * sin(mid)
        val along = sx * cos(mid) + sy * sin(mid)
        val off = abs(-sx * sin(mid) + sy * cos(mid))
        val r = hypot(sx, sy)
        if (along < 1.8 || r > 7.6 || off > along * 0.414 - 0.55) return@each
        b.ink(Ink.ORANGE) { b.set(x, y, if (r > 6.7) 0.65 else 0.95) }
    }
}

private fun tangerineS(b: Buf, t: Double) {
    val u = t % 1500
    val open = if (u < 600) 0 else if (u < 750) 1 else 2
    b.ink(Ink.ORANGE) { b.sprite(listOf(".##", "###", "###", "###", ".##"), 9 - open, 18, 0.85); b.sprite(listOf("##.", "###", "###", "###", "##."), 12 + open, 18, 0.85) }
    b.ink(Ink.GREEN) { if (open == 0) { b.put(12, 17, 0.9); b.put(13, 17, 0.9); b.put(14, 17, 0.6) } }
    if (open == 2) b.ink(Ink.AMBER) { for (x in 7..17) b.put(x, 23, 0.4) }
}

// --- tree: a sparkler burns down, the sparks fly all round ----------------------------------------------------------------------------------------

private fun sparkler(b: Buf, t: Double) {
    val hy = 8 + 5.0 * t / 1700
    val hx = 13.5 - (hy - 8) * 0.12
    b.ink(Ink.SILVER) { b.soft(hx, hy, 10.0, 24.0, 0.6) }
    b.ink(Ink.AMBER) { b.soft(14.2, 3.0, hx, hy, 0.35) } // what has burnt
    if (t < 90) return
    val f = tk(t, 70.0)
    val grow = min(1.0, t / 260)
    for (i in 0 until 14) {
        val a = (i + 0.8 * hash(i * 3 + f * 17)) * 2 * PI / 14
        val len = (4.5 + 6.0 * hash(i * 11 + f * 5)) * grow
        b.ink(if (i % 3 == 0) Ink.WHITE else Ink.YELLOW) { b.soft(hx + 2.4 * cos(a), hy + 2.4 * sin(a), hx + len * cos(a), hy + len * sin(a), 0.95, 0.35) }
        // a little star on the end of every other one
        if (i % 2 == 0) b.ink(Ink.AMBER) { b.plus(rnd(hx + (len + 1.5) * cos(a)), rnd(hy + (len + 1.5) * sin(a)), 0.9) }
    }
    b.ink(Ink.WHITE) { b.disc(hx, hy, 1.7, 1.0) }
}

private fun sparklerS(b: Buf, t: Double) {
    val q = (t % 1800) / 1800
    val x = 18 - rnd(10 * q)
    b.ink(Ink.SILVER) { for (k in 5 until x) b.put(k, 4, 0.5) }
    val f = tk(t, 80.0)
    b.ink(Ink.YELLOW) { for (i in 0 until 8) { val a = i * PI / 4 + (f % 2) * PI / 8; val r = 2.0 + 1.6 * hash(i * 7 + f * 3); b.dot(x + r * cos(a), 4 + r * sin(a), 0.95) } }
    b.ink(Ink.WHITE) { b.put(x, 4, 1.0) }
}
