package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/** Looks of beauty, water, clothes, butterflies and gems (16.12.2026). */
internal val BEAUTY_WATER_LOOKS: List<Look> = listOf(
    Look(Pic.BEAUTY, 0, "зеркал* отражен* лиц* себя mirror* reflection face myself", ::mirrorS, ::mirror),
    Look(Pic.BEAUTY, 1, "глаз* ресниц* тушь взгляд* eye* lash* mascara look*", ::lashesS, ::lashes),
    Look(Pic.BEAUTY, 2, "дух* аромат* запах* парфюм* perfume scent smell* sweet", ::perfumeS, ::perfume),
    Look(Pic.BEAUTY, 3, "веер* танц* страст* жар* fan dance* passion hot lady", ::fanS, ::fan),
    Look(Pic.BEAUTY, 4, "фламинго птиц* розов* озер* flamingo* bird* pink lake", ::flamingoS, ::flamingo),
    Look(Pic.BEAUTY, 5, "картин* портрет* улыб* мона лиз* picture* portrait smile* mona lisa art", ::monaS, ::mona),
    Look(Pic.WATER, 0, "фонтан* площад* брызг* парк* fountain* splash* park square", ::fountainS, ::fountain),
    Look(Pic.WATER, 1, "водопад* гор* рек* пада* waterfall* river* mountain* fall*", ::waterfallS, ::waterfall),
    Look(Pic.WATER, 2, "улиц* лет* жар* пожар* город* street* summer hot hydrant fire", ::hydrantS, ::hydrant),
    Look(Pic.WATER, 3, "глуб* океан* мор* дно лодк* deep* ocean sea submarine bottom", ::submarineS, ::submarine),
    Look(Pic.WATER, 4, "бегемот* болот* сон* лен* скуч* hippo* lazy sleepy mud", ::hippoS, ::hippo),
    Look(Pic.WATER, 5, "колод* ведр* пить жажд* деревн* well bucket* thirst* drink*", ::wellS, ::well),
    Look(Pic.WEAR, 0, "джинс* штан* танц* нош* jeans denim pants dance*", ::jeansS, ::jeans),
    Look(Pic.WEAR, 1, "шарф* зим* холод* шапк* scarf winter cold hat", ::scarfS, ::scarf),
    Look(Pic.WEAR, 2, "плать* бал* принцесс* круж* dress* gown ball princess", ::gownS, ::gown),
    Look(Pic.WEAR, 3, "капюшон* худи толстовк* ноч* улиц* hood* hoodie night street*", ::hoodS, ::hood),
    Look(Pic.WEAR, 4, "шить шью шьет сши* нит* ткан* sew* stitch* thread* needle", ::sewingS, ::sewing),
    Look(Pic.WEAR, 5, "галстук* костюм* рубашк* офис* tie suit* shirt* office", ::tieS, ::tie),
    Look(Pic.BFLY, 2, "ноч* ламп* свет* огон* мотыл* moth* lamp light* night flame", ::mothS, ::moth),
    Look(Pic.BFLY, 3, "лов* пойма* убег* свобод* лет* catch* caught free* net summer", ::netS, ::net),
    Look(Pic.BFLY, 4, "кот* кошк* нос* нежн* тих* cat* nose soft* quiet", ::noseS, ::nose),
    Look(Pic.BFLY, 5, "крыл* глаз* раскр* сова wing* eye* open* spread owl", ::owlS, ::owl),
    Look(Pic.GEM, 2, "жемч* бус* ожерел* ше* мор* pearl* necklace neck string*", ::pearlsS, ::pearls),
    Look(Pic.GEM, 3, "кристал* раст* пещер* лед* магич* crystal* grow* cave ice magic", ::crystalsS, ::crystals),
    Look(Pic.GEM, 4, "кам* гор* шахт* копа* труд* rock* stone* mine dig* work*", ::pickaxeS, ::pickaxe),
    Look(Pic.GEM, 5, "украд* украс* вор* музе* охран* steal* stole* thief laser* museum", ::lasersS, ::lasers),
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

/** Every cell of [m] at [v], whatever was there. */
private fun Buf.flat(m: Mask, rgb: Int, v: Double) = ink(rgb) { for (i in m.m.indices) if (m.m[i]) set(i % Grid.N, i / Grid.N, v) }

/** A shape in its own axes (u along, v across) turned by [a] about ([cx], [cy]). */
private fun turned(cx: Double, cy: Double, a: Double, fn: (u: Double, v: Double) -> Boolean): Mask {
    val c = cos(a)
    val s = sin(a)
    return mask { x, y -> fn((x - cx) * c + (y - cy) * s, -(x - cx) * s + (y - cy) * c) }
}

/** What each letter of a picture stands for: an ink and a brightness. '.' is nothing, '_' a dark cell. */
private typealias Tones = Map<Char, Pair<Int, Double>>

/** A picture in letters at ([x0], [y0]), over what is there. */
private fun Buf.art(rows: List<String>, x0: Int, y0: Int, key: Tones, flip: Boolean = false) {
    for (r in rows.indices) for (k in rows[r].indices) {
        val c = rows[r][if (flip) rows[r].length - 1 - k else k]
        if (c == '_') set(x0 + k, y0 + r, 0.0) else key[c]?.let { (rgb, v) -> ink(rgb) { set(x0 + k, y0 + r, v) } }
    }
}

/** A smooth stroke through [p] (x, y, x, y, ...), [w] cells wide. */
private fun curve(p: DoubleArray, w: Double): Mask {
    val m = Mask()
    val n = p.size / 2
    fun c(i: Int, d: Int) = p[i.coerceIn(0, n - 1) * 2 + d]
    var px = p[0]
    var py = p[1]
    for (i in 0 until n - 1) for (s in 1..5) {
        val q = s / 5.0
        fun at(d: Int) = 0.5 * (2 * c(i, d) + (c(i + 1, d) - c(i - 1, d)) * q + (2 * c(i - 1, d) - 5 * c(i, d) + 4 * c(i + 1, d) - c(i + 2, d)) * q * q +
            (3 * c(i, d) - c(i - 1, d) - 3 * c(i + 1, d) + c(i + 2, d)) * q * q * q)
        val x = at(0)
        val y = at(1)
        m.seg(px, py, x, y, w)
        px = x
        py = y
    }
    return m
}

private fun mixed(a: DoubleArray, b: DoubleArray, q: Double) = DoubleArray(a.size) { a[it] + (b[it] - a[it]) * q }

// --- beauty: a hand mirror, light slides over it, a kiss is left on it -----------------------------------------------------

private val HANDLE = intArrayOf(2, 1, 1, 1, 2, 2, 1)

private val PRINT = listOf("..##.##..", ".#######.", "####.####", "##.....##", ".#######.", "..#####..")

private fun mirror(b: Buf, t: Double) {
    val frame = mask { x, y ->
        val r = hypot(x - 12.0, y - 8.5)
        r in 6.5..9.0 + 0.6 * cos(8 * atan2(y - 8.5, x - 12.0)) || y in 18..24 && abs(x - 12) <= HANDLE[y - 18]
    }
    b.ink(Ink.AMBER) { b.shade(frame, 0.7) }
    val run = -12 + 30 * up(t, 120.0, 480.0) + (if (t > 1200) 30 * up(t, 1200.0, 450.0) - 30 else 0.0)
    val glass = mask { x, y -> hypot(x - 12.0, y - 8.5) <= 5.7 }
    b.ink(Ink.ICE) {
        Grid.each { x, y ->
            if (!glass[x, y]) return@each
            val d = (x - 12) + (y - 8.5) * 0.7 - run + 3
            b.set(x, y, if (d in -1.6..1.6) 1.0 else if (d in 2.6..3.6) 0.6 else 0.14)
        }
    }
    val on = t - 720 // a kiss is left on the glass
    if (on > 0) b.flat(mask { x, y -> (PRINT.getOrNull(y - 6)?.getOrNull(x - 8) ?: '.') == '#' && hypot(x - 12.0, y - 9.0) < 1 + on / 18 }, Ink.RED, if (on < 220) 1.0 else 0.85)
    if (on > 0) b.ink(Ink.WHITE) { Grid.each { x, y -> if (glass[x, y] && (x - 12) + (y - 8.5) * 0.7 - run + 3 in -1.6..1.6) b.set(x, y, 1.0) } }
}

private fun mirrorS(b: Buf, t: Double) { // a little mirror over the word, light slides over the glass
    val g = Math.floorMod(tk(t, 110.0), 10)
    b.ink(Ink.ICE) { for (y in 1..4) for (x in 10..14) if (!((y == 1 || y == 4) && (x == 10 || x == 14))) b.put(x, y, if (x - 10 + y in g - 1..g) 1.0 else 0.2) }
    b.ink(Ink.AMBER) { b.sprite(listOf("..###..", ".#...#.", "#.....#", "#.....#", ".#...#.", "..###..", "...#...", "...#..."), 9, 0, 0.9) }
}

// --- beauty: a mascara brush lifts the lashes, then the eye flutters -------------------------------------------------------

private fun lashes(b: Buf, t: Double) {
    val by = 11.0 - 10 * ease(up(t, 330.0, 480.0)) // the brush goes up from the lid
    val away = 26 * ease(up(t, 830.0, 220.0)) + 14 * (1 - ease(up(t, 0.0, 250.0)))
    val shut = t in 1120.0..1280.0
    fun top(x: Int) = if (shut) 18.5 - 3.0 * ((x - 12) / 10.0) * ((x - 12) / 10.0) else 11 + 5.0 * ((x - 12) / 10.0) * ((x - 12) / 10.0)
    fun low(x: Int) = 20.5 - 4.5 * ((x - 12) / 10.0) * ((x - 12) / 10.0)
    val ball = mask { x, y -> abs(x - 12) <= 10 && y > top(x) + 1 && y < low(x) }
    b.flat(ball, Ink.WHITE, 0.42)
    if (!shut) {
        for ((r, v, rgb) in listOf(Triple(4.7, 0.0, Ink.BLUE), Triple(3.4, 0.9, Ink.BLUE), Triple(1.5, 0.0, Ink.BLUE))) b.flat(mask { x, y -> ball[x, y] && hypot(x - 12.0, y - 16.0) <= r }, rgb, v)
        b.ink(Ink.WHITE) { b.set(11, 15, 1.0) }
    }
    b.ink(Ink.SKIN) { for (x in 2..22) { b.set(x, rnd(top(x)), 1.0); if (abs(x - 12) < 8) b.put(x, min(20, rnd(low(x)) + 1), 0.3) } }
    // the lashes: short and drooping, long and curled once the brush has gone over them
    val grown = ease(up(t, 360.0, 430.0))
    b.ink(Ink.VIOLET) {
        for (i in -3..3) {
            val x = 12.0 + i * 3
            val y = top(rnd(x))
            val len = 2.2 + 5.2 * grown - abs(i) * 0.3
            if (shut) b.soft(x, y, x + i * 0.7, y + 4.5, 1.0) else {
                b.soft(x, y, x + i * 0.45, y - len * 0.6, 1.0)
                b.soft(x + i * 0.45, y - len * 0.6, x + i * (0.45 + 0.75 * grown), y - len, 1.0)
            }
        }
    }
    if (away < 24) { // the brush: a wire with bristles, its cap to the right
        val y = rnd(by)
        val dx = rnd(away)
        for (x in 3..24) for (d in -2..2) b.set(x + dx, y + d, 0.0)
        b.ink(Ink.WHITE) { for (x in 4..17) { b.set(x + dx, y, 0.9); if (x % 2 == 0) { b.set(x + dx, y - 1, 0.9); b.set(x + dx, y + 1, 0.9) } } }
        b.ink(Ink.PINK) { for (x in 19..26) for (d in -1..1) b.set(x + dx, y + d, if (d < 0) 0.95 else 0.6) }
    }
}

private fun lashesS(b: Buf, t: Double) { // an eye over the word blinks with long lashes
    val shut = t % 900 > 700
    b.ink(Ink.VIOLET) { for (i in -2..2) if (shut) b.line(12 + i * 2, 5, 12 + i * 3, 7, 0.9) else b.line(12 + i * 2, 3 - (if (abs(i) < 2) 1 else 0), 12 + i * 3, 1 - (if (i == 0) 1 else 0), 0.9) }
    b.ink(Ink.SKIN) { for (x in 7..17) b.put(x, if (shut) 4 + (if (abs(x - 12) < 4) 1 else 0) else 3 + (if (abs(x - 12) > 3) 1 else 0), 1.0) }
    if (!shut) {
        b.ink(Ink.WHITE) { for (y in 4..6) for (x in 8 + y - 4..16 - y + 4) b.put(x, y, 0.4) }
        b.ink(Ink.BLUE) { val g = rnd(1.4 * sin(t / 300)); for (y in 4..6) for (x in 11..13) b.set(x + g, y, if (x == 12 && y == 5) 0.0 else 0.95) }
    }
}

// --- beauty: a perfume bottle with a rubber bulb sprays --------------------------------------------------------------------

private fun perfume(b: Buf, t: Double) {
    val dy = rnd(10 * (1 - ease(up(t, 0.0, 200.0))))
    val press = t in 300.0..440.0 || t in 900.0..1040.0
    // the mist: soft puffs run out of the nozzle and open like a cone
    b.ink(Ink.PINK) {
        for (at in doubleArrayOf(330.0, 930.0)) for (i in 0..14) {
            val q = up(t, at + i % 3 * 70, 560.0)
            if (q <= 0 || q >= 1) continue
            val go = ease(min(1.0, q * 1.5)) * (0.35 + 0.65 * hash(i + 3))
            val a = (i * 4 % 15 / 14.0 - 0.5) * 1.7
            b.disc(10 - 10 * go * cos(a), 8 + 10 * go * sin(a), 0.75 + 0.3 * q, min(1.0, 2.2 - 2.2 * q))
        }
    }
    val body = mask { x, y -> hypot(x - 15.5, y - dy - 17.5) <= 6.0 && y - dy <= 22 }
    val liquid = mask { x, y -> hypot(x - 15.5, y - dy - 17.5) <= 4.1 && y - dy in 16 + (if (t > 950) 1 else 0)..20 }
    b.ink(Ink.ICE) { b.shade(body, 0.8, mask { x, y -> hypot(x - 15.5, y - dy - 17.5) <= 4.8 && y - dy <= 21 }) }
    b.flat(liquid, Ink.MAGENTA, 0.4)
    b.ink(Ink.WHITE) { b.sprite(listOf(".##", "#..", "#.."), 12, 14 + dy, 1.0) }
    b.ink(Ink.AMBER) {
        b.shade(Mask().rect(13, 10 + dy, 18, 11 + dy).rect(14, 5 + dy, 17, 8 + dy), 0.75)
        for (x in 11..13) b.put(x, 8 + dy, 1.0)
        b.put(11, 7 + dy, 1.0); b.put(11, 9 + dy, 1.0)
        for (x in 18..20) b.put(x, 7 + dy, 0.6)
    }
    val bulb = Mask().ellipse(21.5, 9.0 + dy, if (press) 1.2 else 2.4, if (press) 2.4 else 3.0)
    b.ink(Ink.RED) { b.shade(bulb, 0.75) }
}

private fun perfumeS(b: Buf, t: Double) { // a small bottle under the word puffs
    val q = (t % 700) / 700
    b.ink(Ink.ICE) { b.sprite(listOf("..###..", ".#...#.", "#.....#", "#.....#", ".#####."), 10, 20, 0.95) }
    b.ink(Ink.MAGENTA) { for (y in 22..23) for (x in 11..15) b.put(x, y, 0.5) }
    b.ink(Ink.AMBER) { for (x in 11..14) b.put(x, 18, 0.9); for (x in 12..14) b.put(x, 19, 0.6) }
    b.ink(Ink.RED) { for (y in 17..19) for (x in 17..(if (q < 0.25) 17 else 19)) b.put(x, y, 0.8); b.put(15, 18, 0.5); b.put(16, 18, 0.5) }
    b.ink(Ink.PINK) { for (k in -1..1) for (i in 0..1) b.put(10 - rnd((3 + i * 2) * q) - i, 19 + rnd((k * 2 + 0.4) * q), 1.1 - q) }
}

// --- beauty: a lady's fan opens and flutters -------------------------------------------------------------------------------

private fun fan(b: Buf, t: Double) {
    val open = 0.12 + 1.28 * ease(up(t, 40.0, 360.0))
    val tilt = if (t < 700) 0.0 else 0.2 * sin((t - 700) / 95) * min(1.0, (1700 - t) / 300)
    val py = 18.5
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - py)
        val a = atan2(x - 12.0, py - y) - tilt
        if (abs(a) > open || r > 13.4) return@each
        val k = (a / open + 1) * 4.5 // nine folds
        val i = min(8, floor(k).toInt())
        val inFold = k - i
        val sunny = i % 2 == 0
        when {
            r > 12.2 && inFold !in 0.2..0.8 -> {}
            r > 11 -> b.ink(Ink.WHITE) { b.put(x, y, 1.0) } // the lace
            r > 9.9 -> b.ink(Ink.RED) { b.put(x, y, 0.12) }
            r > 4.6 -> b.ink(Ink.RED) { b.put(x, y, if (sunny) 0.85 else 0.3) }
        }
    }
    b.ink(Ink.AMBER) { for (i in 0..8) { val a = tilt + open * ((i + 0.5) / 4.5 - 1); b.soft(12.0, py, 12 + 4.6 * sin(a), py - 4.6 * cos(a), if (i % 2 == 0) 0.8 else 0.4) } }
    b.ink(Ink.AMBER) { b.disc(12.0, py, 0.8, 1.0) }
    val sw = 1.6 * sin(t / 130) // the tassel
    b.ink(Ink.PINK) { b.soft(12.0, py + 1, 12 - sw * 0.5, py + 3, 0.7); for (k in -1..1) b.soft(12 - sw * 0.5, py + 3, 12 - sw + k * 1.2, py + 5.5, 0.95) }
}

private fun fanS(b: Buf, t: Double) { // a small fan under the word opens and shuts
    val open = 0.25 + 1.1 * (0.5 - 0.5 * cos(t / 230))
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - 24.0)
        val a = atan2(x - 12.0, 24.0 - y)
        if (y < 17 || r > 7.3 || r < 2 || abs(a) > open) return@each
        val sunny = floor((a / open + 1) * 4.5).toInt() % 2 == 0
        if (r > 6.2) b.ink(Ink.WHITE) { b.put(x, y, 1.0) } else b.ink(Ink.RED) { b.put(x, y, if (sunny) 0.85 else 0.3) }
    }
    b.ink(Ink.AMBER) { b.put(12, 24, 1.0); b.put(12, 23, 0.8) }
}

// --- beauty: a flamingo on one leg bends its neck to the water -------------------------------------------------------------

private val NECK_UP = doubleArrayOf(11.0, 11.0, 7.5, 12.5, 5.5, 10.0, 7.5, 7.0, 9.0, 4.5, 7.5, 2.8)
private val NECK_DOWN = doubleArrayOf(11.0, 11.0, 8.0, 9.0, 4.8, 10.0, 3.2, 13.0, 3.2, 16.0, 5.0, 18.5)

private fun flamingo(b: Buf, t: Double) {
    val q = ease(up(t, 480.0, 300.0)) - ease(up(t, 1080.0, 300.0))
    b.ink(Ink.CYAN) { // the water, ringed where the beak went in
        for (x in 5..19) b.put(x, 23, if ((x + tk(t, 180.0)) % 5 < 3) 0.35 else 0.12)
        if (t > 760) { val r = 7 * up(t, 760.0, 500.0); if (r < 7) for (s in intArrayOf(-1, 1)) b.dot(8 + s * r, 23.0, 0.9) }
    }
    b.ink(Ink.ROSE) {
        b.line(14, 15, 14, 23, 0.8); b.put(13, 23, 0.8); b.put(12, 23, 0.8); b.put(15, 18, 0.8) // one leg, a knee in it
        b.line(16, 15, 19, 18, 0.5); b.line(18, 18, 15, 20, 0.5) // the other tucked up
        val body = Mask().ellipse(14.5, 11.5, 5.6, 3.7).poly(16.0, 8.5, 23.5, 12.0, 23.5, 14.0, 16.0, 14.5)
        b.shade(body, 0.6)
        val neck = curve(mixed(NECK_UP, NECK_DOWN, q), 2.1)
        b.ink(Ink.PINK) { for (i in neck.m.indices) if (neck.m[i]) b.set(i % Grid.N, i / Grid.N, 0.95) }
    }
    b.ink(Ink.MAGENTA) { b.line(14, 10, 19, 11, 0.25); b.line(14, 12, 20, 13, 0.25); b.line(13, 10, 13, 12, 0.25) } // the wing
    val hx = 6.8 + (5.4 - 6.8) * q
    val hy = 3.2 + (19.2 - 3.2) * q
    val x = rnd(hx)
    val y = rnd(hy)
    b.ink(Ink.PINK) { b.shade(Mask().circle(x + 0.0, y + 0.0, 1.9), 0.95) }
    b.set(x - 1 + (if (q > 0.5) 1 else 0), y, 0.0)
    b.ink(Ink.CREAM) {
        if (q > 0.5) { b.set(x + 1, y + 2, 1.0); b.set(x + 2, y + 2, 1.0); b.set(x + 2, y + 3, 0.6); b.set(x + 1, y + 3, 1.0) }
        else { b.set(x - 2, y + 1, 1.0); b.set(x - 3, y + 1, 1.0); b.set(x - 3, y + 2, 1.0); b.set(x - 2, y + 2, 1.0); b.set(x - 3, y + 3, 0.45) }
    }
}

private val FLAMINGO_S = listOf("..###....", ".##_##...", "oo####...", "oo..##...", "x..##....", "..##.....", "..##.....", "...####..")

private fun flamingoS(b: Buf, t: Double) { // its head over the word nods
    val n = if (tk(t, 420.0) % 2 == 0) 0 else 1
    if (n == 0 && t % 840 > 250) b.ink(Ink.CYAN) { for (x in 9..15) b.put(x, 19 + (x + tk(t, 140.0)) % 2, 0.6) } else b.ink(Ink.CYAN) { for (x in 7..17) b.put(x, 19 + (x + tk(t, 140.0)) % 2, 0.6) }
    val key = mapOf('#' to (Ink.PINK to 0.95), 'o' to (Ink.CREAM to 1.0), 'x' to (Ink.CREAM to 0.4))
    b.art(FLAMINGO_S.take(5), 8 - n, 0 + n, key)
    b.art(FLAMINGO_S.drop(5), 8, 5, key)
}

// --- beauty: the lady in the frame winks -----------------------------------------------------------------------------

private val MONA = listOf(
    ".....hhhhhhh.....",
    "...hhhhhfhhhhh...",
    "..hhhhfffffhhhh..",
    ".hh_hfffffffh_hh.",
    ".h_hfffffffffh_h.",
    ".h_hfffffffffh_h.",
    "h_hf___flf___fh_h",
    "h_hfw_wflfw_wfh_h",
    "h_hffffflfffffh_h",
    "h_hffffoloffffh_h",
    "h_hfffffffffffh_h",
    "h_hfff_fff_fffh_h",
    "h_hffff___ffffh_h",
    "h_h_ffflllfff_h_h",
    "h_hh_fffffff_hh_h",
    "h_hhh_kkkkk_hhh_h",
    "hh_hd_kkkkk_dh_hh",
    ".hhddkkkkkkkddhh.",
    ".ddddd_kkk_ddddd.",
    "..dgggggg_ggggd..",
    "...ggg_ggggggg...",
)

private fun mona(b: Buf, t: Double) {
    val dy = if (t < 70) -3 else if (t < 140) 1 else 0 // hung on its nail
    b.ink(Ink.AMBER) { // a thin carved frame
        for (y in 1..23) for (x in 1..23) {
            val d = min(min(min(x - 1, 23 - x), min(y - 1, 23 - y)), (min(x, 24 - x) + min(y, 24 - y) - 6) * 2 / 3)
            if (d == 0) b.put(x, y + dy, if ((x + y) % 2 == 0) 1.0 else 0.6)
        }
    }
    val key = mapOf('h' to (Ink.BROWN to 0.32), 'f' to (Ink.SKIN to 0.74), 'l' to (Ink.SKIN to 0.95), 'o' to (Ink.SKIN to 0.35), 'w' to (Ink.WHITE to 1.0),
        'k' to (Ink.SKIN to 0.5), 'd' to (Ink.GREEN to 0.18), 'g' to (Ink.SKIN to 0.85))
    b.art(MONA, 4, 2 + dy, key)
    if (t in 750.0..1250.0) b.ink(Ink.SKIN) { // one lid comes down, the smile goes up on that side
        for (x in 14..16) { b.set(x, 8, 0.74); b.set(x, 9, 0.0) }
        b.set(17, 8, 0.0)
        b.set(14, 13, 0.0); b.set(15, 12, 0.0)
    }
}

private fun monaS(b: Buf, t: Double) { // a small portrait over the word winks
    b.ink(Ink.AMBER) { for (y in 0..7) for (x in 7..17) if (x == 7 || x == 17 || y == 0 || y == 7) b.put(x, y, if ((x + y + tk(t, 300.0)) % 2 == 0) 1.0 else 0.6) }
    b.art(listOf("..hhhhh..", ".hfffffh.", ".hf_f_fh.", ".hfffffh.", ".hf___fh.", ".dhfffhd."), 8, 1, mapOf('h' to (Ink.BROWN to 0.25), 'f' to (Ink.SKIN to 0.95), 'd' to (Ink.GREEN to 0.25)))
    if (t % 1000 > 600) b.ink(Ink.SKIN) { b.set(13, 3, 0.95); b.set(13, 4, 0.0); b.set(14, 4, 0.95) }
}

// --- water: a fountain in three tiers, its jet surges ----------------------------------------------------------------------

/** Water thrown from ([x0], [y0]) to ([x1], [y1]) over a hump [h] high, bright bits run along it. */
private fun Buf.jet(x0: Double, y0: Double, x1: Double, y1: Double, h: Double, t: Double, v: Double = 1.0, to: Double = 1.0) {
    val n = rnd(abs(x1 - x0) + abs(y1 - y0) + 2 * h)
    for (i in 0..n) {
        val q = i.toDouble() / n
        if (q > to) return
        dot(x0 + (x1 - x0) * q, y0 + (y1 - y0) * q - 4 * h * q * (1 - q), if (Math.floorMod(i - tk(t, 45.0), 5) < 3) v else v * 0.45)
    }
}

private fun fountain(b: Buf, t: Double) {
    val surge = sin(PI * up(t, 650.0, 600.0))
    val on = ease(up(t, 0.0, 300.0))
    b.ink(Ink.SILVER) {
        b.shade(mask { x, y -> val d = abs(x - 12); y == 19 && d <= 11 || y in 20..21 && d <= 10 || y in 22..24 && d <= 7 }, 0.55)
        b.shade(mask { x, y -> val d = abs(x - 12); y == 12 && d <= 5 || y == 13 && d <= 4 || y == 14 && d <= 2 || y in 15..18 && d <= 1 }, 0.6)
        b.shade(Mask().rect(11, 8, 13, 11), 0.6)
    }
    for (x in 2..22) b.ink(Ink.CYAN) { b.set(x, 19, if ((x + tk(t, 120.0)) % 4 < 2) 0.9 else 0.45) }
    b.ink(Ink.ICE) {
        val top = 6.5 - 4 * on - 2.5 * surge
        for (y in rnd(top)..7) b.put(12, y, 1.0)
        for (s in intArrayOf(-1, 1)) {
            b.jet(12.0, 7.0, 12 + s * 10.0, 18.5, (4.2 + 1.8 * surge) * on + 1, t, 1.0, on)
            b.jet(12.0, 7.0, 12 + s * 4.5, 11.5, (2.5 + 1.5 * surge) * on, t + 70, 0.8, on)
            b.jet(12 + s * 5.0, 12.0, 12 + s * 6.5, 18.5, 0.0, t, 0.9, on * 1.4 - 0.4)
        }
    }
}

private fun fountainS(b: Buf, t: Double) { // a low basin under the word, two jets beat in it
    val h = 5.0 + sin(t / 170)
    b.ink(Ink.ICE) { for (s in intArrayOf(-1, 1)) { b.jet(12.0, 22.0, 12 + s * 6.0, 22.0, h, t); b.put(12, 18, 1.0) }; for (y in 19..21) b.put(12, y, 0.8) }
    b.ink(Ink.SILVER) { for (x in 4..20) b.put(x, 22, 0.9); for (x in 6..18) b.put(x, 23, 0.5) }
    for (y in 8..16) for (x in 0..24) b.a[y * 25 + x] = 0f
}

// --- water: a waterfall between the rocks, a salmon leaps up it ------------------------------------------------------------

private val SALMON = listOf("......###....", "..########..#", ".##_########.", "###########..", "..########.##", "....##..##..#")

private val FALL = doubleArrayOf(0.95, 0.4, 0.75, 0.2, 0.9, 0.5, 0.25, 0.8, 0.35, 0.6)

private fun Buf.falls(x: Int, y: Int, t: Double): Double {
    val k = Math.floorMod(x * 7, 10)
    return if (Math.floorMod(y + k - tk(t, 42.0 + k % 3 * 6), 9) < 2) 0.1 else FALL[k]
}

private val FIR = listOf("..#..", ".###.", "..#..", ".###.", "#####", "..#..")

private fun waterfall(b: Buf, t: Double) {
    fun edge(y: Int) = if (y < 8) 4 else if (y < 15) 5 else 6 // half the water's width
    b.ink(Ink.CYAN) { Grid.each { x, y -> if (y >= 8 && abs(x - 12) <= edge(y)) b.put(x, y, if (y == 8) 1.0 else b.falls(x, y, t)) } }
    b.ink(Ink.CYAN) { for (x in 9..15) b.put(x, 7, if ((x + tk(t, 110.0)) % 4 < 2) 0.7 else 0.3) } // the river behind the edge
    b.ink(Ink.GREEN) { b.sprite(FIR, 3, 1, 0.8); b.sprite(FIR, 17, 1, 0.8) }
    // the cliffs: a lit top, a ledge lower down, cracks
    b.ink(Ink.BROWN) {
        Grid.each { x, y ->
            val d = abs(x - 12)
            if (y >= 7 && d > edge(y) + 1) b.put(x, y, if (y == 7) 0.9 else if (y == 15 && d < 10) 0.75 else if ((x * 5 + y * 3) % 11 < 2) 0.08 else 0.3)
        }
    }
    b.ink(Ink.WHITE) { for (i in 0..6) b.disc(3.0 + i * 3, 22.0 + 0.9 * sin(t / 110 + i * 2), 1.8, 1.0) } // the foam
    val q = up(t, 480.0, 850.0)
    if (q > 0 && q < 1) { // the salmon
        val x = rnd(12 - 10 * q)
        val y = rnd(22 - 60 * q * (1 - q))
        val m = mask { cx, cy -> (SALMON.getOrNull(cy - y)?.getOrNull(cx - x) ?: '.') != '.' }
        b.off(wide(wide(m)))
        b.art(SALMON, x, y, mapOf('#' to (Ink.ROSE to 0.95)))
    }
}

private fun waterfallS(b: Buf, t: Double) { // it falls behind the word and foams under it
    b.ink(Ink.CYAN) { for (x in 8..16) for (y in 0..21) if (y !in 8..16) b.put(x, y, b.falls(x, y, t)) }
    b.ink(Ink.WHITE) { for (x in 5..19) b.put(x, 21 + (if ((x + tk(t, 130.0)) % 4 < 2) 0 else 1), 1.0); for (x in 7..17) b.put(x, 23, 0.5) }
}

// --- water: a hydrant in the street blows its cap off ----------------------------------------------------------------------

private val HYDRANT = listOf(
    ".......ww.......",
    ".....######.....",
    "....########....",
    "....########....",
    "...wwwwwwwwww...",
    "....########....",
    "....########....",
    "..#.##dddd##.#..",
    "w##.#dwwwwd#.##w",
    "w##.#dwddwd#.##w",
    "w##.#dwddwd#.##w",
    "w##.#dwwwwd#.##w",
    "..#.##dddd##.#..",
    "....########....",
    "....########....",
    "....########....",
    "....########....",
    "...wwwwwwwwww...",
    "..############..",
    "..############..",
)

private fun hydrant(b: Buf, t: Double) {
    val out = t - 480
    val shake = if (t in 200.0..480.0) tk(t, 50.0) % 2 else 0
    if (out > 0) b.ink(Ink.CYAN) { // the jet
        val q = up(out, 0.0, 160.0)
        for (k in 0..5) b.jet(9.0, 10.5 + k * 0.9, -2.0 - k * 0.4, 14.0 + k * 2.2, 2.5 + 0.4 * sin(t / 70 + k), t + k * 60, if (k in 1..3) 1.0 else 0.7, q)
        for (x in 2..14) b.put(x, 23, 0.8 * up(out, 200.0, 300.0))
        for (x in 3..8) b.put(x, 22, (if ((x + tk(t, 80.0)) % 3 == 0) 1.0 else 0.4) * up(out, 300.0, 300.0))
    }
    val body = mapOf('#' to (Ink.RED to 0.6), 'w' to (Ink.AMBER to 1.0), 'd' to (Ink.RED to 0.18))
    b.art(HYDRANT, 8 + shake, 3, body)
    if (out > 0) { // the cap flies off in an arc
        for (y in 11..14) b.ink(Ink.WHITE) { b.set(8, y, 1.0); b.set(9, y, 1.0); b.set(10, y, 1.0) }
        val q = out / 420
        if (q < 1) b.ink(Ink.AMBER) { b.off(Mask().circle(8 - 6 * q, 11 - 34 * q * (1 - q * 0.75), 2.6)); b.disc(8 - 6 * q, 11 - 34 * q * (1 - q * 0.75), 1.5, 1.0) }
    }
}

private fun hydrantS(b: Buf, t: Double) { // a small one under the word squirts both ways
    val h = 2.5 + 1.2 * sin(t / 130)
    b.ink(Ink.CYAN) { for (s in intArrayOf(-1, 1)) for (k in 0..1) b.jet(12 + s * 3.0, 20.0 + k, 12 + s * (8.0 - k), 22.5, h - k, t + k * 90, 1.0) }
    b.art(listOf("..w..", ".###.", "wwwww", ".###.", "#####", ".###.", ".###.", "#####"), 10, 17, mapOf('#' to (Ink.RED to 0.75), 'w' to (Ink.AMBER to 1.0)))
    for (y in 8..16) for (x in 0..24) b.a[y * 25 + x] = 0f
}

// --- water: a submarine puts up its periscope ------------------------------------------------------------------------------

private fun submarine(b: Buf, t: Double) {
    val bob = rnd(0.6 * sin(t / 260))
    val dx = rnd(8 * (1 - ease(up(t, 0.0, 260.0))))
    val rise = rnd(6 * ease(up(t, 420.0, 260.0)))
    b.ink(Ink.CYAN) { for (x in 2..22) b.put(x, if ((x + tk(t, 150.0)) % 6 < 3) 5 else 6, 0.4) } // the sea's face
    val hull = Mask().ellipse(10.8 + dx, 15.5 + bob, 10.6, 5.3).poly(17.0 + dx, 10.5 + bob, 22.0 + dx, 9.0 + bob, 22.0 + dx, 22.0 + bob, 17.0 + dx, 20.5 + bob)
    val tower = Mask().rect(8 + dx, 8 + bob, 14 + dx, 11 + bob)
    if (rise > 0) { // the periscope looks left, right, left
        val y = 8 + bob - rise
        val s = if (t in 950.0..1250.0) 1 else -1
        for (dy in -1..6) for (d in -3..3) b.set(11 + dx + d, y + dy, 0.0)
        b.ink(Ink.SILVER) { for (yy in y..8 + bob) { b.set(11 + dx, yy, 0.95); b.set(12 + dx, yy, 0.5) }; for (k in 0..2) { b.set(11 + dx + s * k, y, 1.0); b.set(11 + dx + s * k, y + 1, 1.0) } }
        b.ink(Ink.RED) { b.set(11 + dx + s * 3, y, 1.0); b.set(11 + dx + s * 3, y + 1, 1.0) }
    }
    b.ink(Ink.YELLOW) { b.shade(tower, 0.75); b.shade(hull, 0.55, over = true) }
    for (i in 0..2) { // lit portholes
        val x = 4.5 + i * 5 + dx
        b.flat(Mask().circle(x, 15.5 + bob, 2.2), Ink.YELLOW, 0.08)
        b.flat(Mask().circle(x, 15.5 + bob, 1.3), Ink.ICE, 1.0)
    }
    val r = abs(cos(t / 75)) * 4.2 // the propeller, seen from the side
    b.ink(Ink.SILVER) { for (y in rnd(15.5 - r)..rnd(15.5 + r)) b.set(24 + dx, y + bob, 1.0); b.set(23 + dx, 15 + bob, 0.9); b.set(23 + dx, 16 + bob, 0.9) }
}

private fun submarineS(b: Buf, t: Double) { // a small one sails over the word
    val x = 5 + (if (tk(t, 500.0) % 2 == 0) 0 else 1)
    b.art(listOf(".....ss.......", "......s.......", "....####......", ".##########.#.", "##w##w##w####.", ".##########.#."), x - 1, 1, mapOf('#' to (Ink.YELLOW to 0.6), 's' to (Ink.SILVER to 1.0), 'w' to (Ink.ICE to 1.0)))
    b.ink(Ink.SILVER) { if (tk(t, 90.0) % 2 == 0) for (y in 4..6) b.put(x + 12, y, 1.0) else b.put(x + 12, 5, 1.0) }
}

// --- water: a hippo comes up, flicks its ears and yawns --------------------------------------------------------------------

private val HIPPO = listOf(
    ".##.............##.",
    "#oo#.#########.#oo#",
    "####.#########.####",
    "..####ww###ww####..",
    "..####_w###w_####..",
    "...#############...",
    "..###############..",
    ".#################.",
    "###################",
    "####__#######__####",
    "####__#######__####",
    "###################",
    "###################",
    ".#################.",
)
private val HIPPO_YAWN = listOf(
    "..##...........##..",
    "..#o###########o#..",
    "....#__#####__#....",
    "...#############...",
    "..###__#####__###..",
    ".#################.",
    "##_ww_________ww_##",
    "##_ww_________ww_##",
    "##_______________##",
    "##_____ttttt_____##",
    "##_ww_ttttttt_ww_##",
    "##_ww_ttttttt_ww_##",
    "##_ww_ttttttt_ww_##",
    "##_ww_ttttttt_ww_##",
    "###################",
    "..###############..",
    "...#############...",
)
private val HIPPO_TONES = mapOf('#' to (Ink.VIOLET to 0.55), 'o' to (Ink.PINK to 0.2), 'w' to (Ink.WHITE to 1.0), 't' to (Ink.ROSE to 0.4))

private fun hippo(b: Buf, t: Double) {
    val sea = 19
    when {
        t in 700.0..790.0 || t in 1430.0..1520.0 -> b.art(HIPPO_YAWN.filterIndexed { i, _ -> i !in 7..9 }, 3, 6, HIPPO_TONES)
        t in 790.0..1430.0 -> b.art(HIPPO_YAWN, 3, 4, HIPPO_TONES)
        else -> {
            val y = 6 + rnd(9 * (1 - ease(up(t, 0.0, 300.0))))
            b.art(HIPPO, 3, y, HIPPO_TONES)
            if (t in 380.0..640.0 && tk(t - 380, 65.0) % 2 == 0) b.ink(Ink.VIOLET) { // the ears flick
                for (x in intArrayOf(3, 18)) for (dx in 0..3) for (dy in 0..1) b.set(x + dx, y + dy, 0.0)
                b.set(2, y + 1, 0.8); b.set(3, y + 1, 0.8); b.set(21, y + 1, 0.8); b.set(22, y + 1, 0.8)
            }
        }
    }
    for (y in sea..24) for (x in 0..24) { // the water in front
        val top = sea + (if ((x + tk(t, 140.0)) % 6 < 3) 0 else 1)
        b.ink(Ink.CYAN) { if (y == top) b.set(x, y, 0.9) else if (y > top) b.set(x, y, if (Math.floorMod(x + y * 3 - tk(t, 200.0), 8) < 3) 0.4 else 0.12) }
    }
}

private fun hippoS(b: Buf, t: Double) { // two eyes and two ears over the water under the word
    val flick = tk(t, 110.0) % 8 == 0
    b.art(listOf(if (flick) "##...........##" else ".##.........##.", ".##.###.###.##.", "..###w###w###..", "..###w###w###.."), 5, 17, mapOf('#' to (Ink.VIOLET to 0.7), 'w' to (if (t % 1300 > 1150) Ink.VIOLET to 0.2 else Ink.WHITE to 1.0)))
    b.ink(Ink.CYAN) { for (x in 2..22) { b.put(x, if ((x + tk(t, 140.0)) % 6 < 3) 21 else 22, 0.9); b.put(x, 23, 0.25) } }
}

// --- water: a bucket comes up from a well ----------------------------------------------------------------------------------

private fun Buf.bucket(x: Int, y: Int, w: Int, h: Int, v: Double) {
    ink(Ink.SILVER) {
        for (dy in 0 until h) for (dx in dy / 3 until w - dy / 3) set(x + dx, y + dy, if (dy == 0 || dy == h - 2) 1.0 else if (dx == dy / 3) 0.9 else v * (1 - 0.5 * dx / w))
    }
}

private fun well(b: Buf, t: Double) {
    val q = ease(up(t, 120.0, 620.0))
    val y = rnd(15 - 6 * q) + (if (t in 740.0..820.0) 1 else 0) // the top of the bucket
    /** The round rim of the well at column [x]: [s] -1 its far edge, 1 the near one. */
    fun rim(x: Int, s: Int) = rnd(14 + s * 2.4 * kotlin.math.sqrt(maxOf(0.0, 1 - (x - 12) * (x - 12) / 110.0)))
    b.ink(Ink.SILVER) { for (x in 2..22) b.put(x, rim(x, -1), 0.5) }
    // a small peaked roof on two posts
    b.ink(Ink.BROWN) { for (yy in 4..13) for (x in intArrayOf(6, 18)) b.set(x, yy, 0.7) }
    b.ink(Ink.RED) { for (yy in 0..4) { val h = yy * 2; for (x in 12 - h..12 + h) b.set(x, yy, if (yy == 4 || abs(x - 12) >= h - 1) 1.0 else 0.3) } }
    // the roller, the rope wound on it, the crank going round
    b.ink(Ink.BROWN) { for (x in 7..20) b.set(x, 6, 0.6) }
    b.ink(Ink.CREAM) { for (x in 10..14) b.set(x, 6, if (Math.floorMod(x - rnd(12 * q), 2) == 0) 0.45 else 1.0) }
    val a = 0.9 + 4 * PI * q
    b.ink(Ink.SILVER) { b.soft(20.5, 6.0, 20.5 + 1.2 * cos(a), 6 + 3.4 * sin(a), 1.0); for (k in 0..1) b.dot(20.5 + 1.2 * cos(a) + k, 6 + 3.4 * sin(a), 1.0) }
    val scene = Buf() // the bucket on its bail, hidden by the near wall while it is down the well
    scene.ink(Ink.CREAM) { for (yy in 7..y - 3) scene.set(12, yy, 1.0) }
    scene.ink(Ink.SILVER) { for ((x, yy) in listOf(11 to 2, 12 to 2, 13 to 2, 10 to 1, 14 to 1)) scene.set(x, y - yy, 0.8) }
    scene.ink(Ink.AMBER) { for (dy in 0..4) for (x in 9 + dy / 3..15 - dy / 3) scene.set(x, y + dy, if (dy == 2) 0.15 else if (x < 12) 1.0 else 0.6) }
    scene.ink(Ink.CYAN) { for (x in 9..15) scene.set(x, y, if ((x + tk(t, 90.0)) % 4 == 0) 0.6 else 1.0) }
    for (x in 0..24) for (yy in 0..24) if (scene.a[yy * 25 + x] > 0 && yy < rim(x, 1)) b.ink(scene.c[yy * 25 + x]) { b.set(x, yy, scene.a[yy * 25 + x].toDouble()) }
    for (s in intArrayOf(-1, 1)) for (k in 0..2) { // water slops over both sides
        val g = up(t, 740.0 + k * 90, 360.0)
        if (g > 0 && g < 1) b.ink(Ink.CYAN) { b.dot(12 + s * (4 + 1.0 * g), y - 1.2 * sin(PI * min(1.0, g * 2)) + 6 * g * g, 1.0) }
    }
    b.ink(Ink.SILVER) { // the near wall: its courses of stone bend with the rim
        Grid.each { x, yy ->
            val d = yy - rim(x, 1)
            if (x !in 2..22 || d < 0) return@each
            val row = (d - 2) / 3
            b.set(x, yy, if (d == 0) 1.0 else if (d == 1 || (d - 2) % 3 == 2 || (x + row * 3) % 6 == 3) 0.06 else 0.62 - 0.02 * (x - 2))
        }
    }
}

private fun wellS(b: Buf, t: Double) { // a bucket goes up and down over the word
    val y = 3 - rnd(1.5 - 1.5 * cos(t / 300))
    b.ink(Ink.CREAM) { for (yy in 0 until y) b.put(12, yy, 0.8) }
    b.ink(Ink.SILVER) { b.line(12, y, 9, y + 1, 0.7); b.line(12, y, 15, y + 1, 0.7) }
    b.bucket(9, y + 1, 7, 4, 0.5)
    b.ink(Ink.CYAN) { b.put(8 + tk(t, 150.0) % 2 * 8, min(7, y + 2 + tk(t, 100.0) % 4), 0.9) }
}

// --- clothes: a pair of jeans dances on its own ----------------------------------------------------------------------------

/** Knee and foot of the left leg, then of the right one. */
private val STAND = doubleArrayOf(7.4, 15.0, 5.2, 21.5, 16.6, 15.0, 18.8, 21.5)
private val KICK = doubleArrayOf(8.4, 15.0, 9.0, 21.5, 18.6, 11.5, 20.2, 18.0)

private fun jeans(b: Buf, t: Double) {
    val beat = t / 250
    val n = tk(t, 250.0)
    fun pose(i: Int): DoubleArray {
        if (i % 2 == 0) return STAND
        return if (i % 4 == 1) KICK else doubleArrayOf(24 - KICK[4], KICK[5], 24 - KICK[6], KICK[7], 24 - KICK[0], KICK[1], 24 - KICK[2], KICK[3])
    }
    val p = mixed(pose(n), pose(n + 1), ease((beat - n) * 1.6))
    val hop = rnd(1.4 * abs(sin(beat * PI)))
    for (s in intArrayOf(0, 1)) {
        val hx = if (s == 0) 9.0 else 15.0
        val k = s * 4
        val leg = Mask().seg(hx, 7.5 - hop + 1, p[k], p[k + 1] - hop + 1, 6.0).seg(p[k], p[k + 1] - hop + 1, p[k + 2], p[k + 3] - hop + 1, 5.4)
        val fy = rnd(p[k + 3] - hop + 1)
        for (y in fy + 2..24) for (x in 0..24) leg[x, y] = false
        b.front(leg, Ink.BLUE, 0.5)
        // a turned-up cuff
        b.ink(Ink.CREAM) {
            for (y in fy - 1..fy + 1) for (x in 0..24) if (leg[x, y]) b.set(x, y, if (y == fy - 1) 0.1 else 1.0)
        }
    }
    val top = 2 - hop
    val hips = mask { x, y -> y in top + 2..top + 8 && abs(x - 12) <= 5 + (y - top) / 4 - (if (y > top + 6) y - top - 6 else 0) }
    b.ink(Ink.BLUE) { b.shade(hips, 0.55, over = true); for (y in top + 5..top + 10) b.set(12, y, 0.08) }
    b.ink(Ink.CREAM) { // the belt, its loops, pockets and a button
        for (x in 7..17) { b.set(x, top, 0.95); b.set(x, top + 1, if (x % 3 == 0) 1.0 else 0.4) }
        for (s in intArrayOf(-1, 1)) { b.set(12 + s * 3, top + 3, 1.0); b.set(12 + s * 4, top + 4, 1.0); b.set(12 + s * 5, top + 5, 1.0) }
    }
    b.ink(Ink.AMBER) { b.set(12, top, 0.0); b.set(12, top + 1, 1.0) }
}

private val JEANS_S = listOf(
    listOf("wwwwwww", "#######", "###.###", "##...##", "##...##", "##...##", "ww...ww"),
    listOf("wwwwwww", "#######", "###.####", "##...###", "##....##", "##...ww.", "ww......"),
)

private fun jeansS(b: Buf, t: Double) { // a small pair dances under the word
    val n = tk(t, 220.0) % 4
    val key = mapOf('#' to (Ink.BLUE to 0.65), 'w' to (Ink.CREAM to 1.0))
    if (n % 2 == 0) b.art(JEANS_S[0], 9, 17, key) else b.art(JEANS_S[1].map { it.padEnd(8, '.') }, if (n == 1) 9 else 8, 17, key, n == 3)
}

// --- clothes: a scarf is wound round a snub-nosed head in a hat ------------------------------------------------------------

private val HEAD = listOf(
    ".......www.......",
    "......wwwww......",
    ".......www.......",
    "....hhhhhhhhh....",
    "..hhhhhhhhhhhhh..",
    ".hhhhhhhhhhhhhhh.",
    ".hhhhhhhhhhhhhhh.",
    "ccccccccccccccccc",
    "ccccccccccccccccc",
    ".fffffffffffffff.",
    ".fff__fffff__fff.",
    ".fff__fffff__fff.",
    ".ffffff___ffffff.",
    ".rrfff_nnn_fffrr.",
    ".rrfff_nnn_fffrr.",
    ".ffffff_n_ffffff.",
    ".ffff_fffff_ffff.",
    "..ffff_____ffff..",
    "..fffffffffffff..",
    "...fffffffffff...",
    ".....fffffff.....",
)

private fun scarf(b: Buf, t: Double) {
    b.art(HEAD, 4, 0, mapOf('w' to (Ink.WHITE to 1.0), 'h' to (Ink.RED to 0.4), 'c' to (Ink.WHITE to 0.9), 'f' to (Ink.SKIN to 0.55), 'r' to (Ink.ROSE to 0.75), 'n' to (Ink.ORANGE to 1.0)))
    for (x in 6..18 step 3) for (y in 7..8) b.set(x, y, 0.2) // the knit of the cuff
    if (t in 1200.0..1340.0) b.ink(Ink.SKIN) { for (x in intArrayOf(8, 9, 15, 16)) b.set(x, 10, 0.55) } // a blink
    // three turns of the scarf, each runs round the other way, up to the nose
    for ((i, y0) in intArrayOf(21, 18, 15).withIndex()) {
        val q = up(t, 260.0 + i * 270, 230.0)
        if (q <= 0) continue
        val half = intArrayOf(8, 9, 9)[i]
        for (k in 0..rnd(2 * half * q)) {
            val x = if (i % 2 == 0) 12 - half + k else 12 + half - k
            val sag = if (abs(x - 12) > half - 2) -1 else 0
            b.set(x, y0 - 1 + sag, 0.0)
            b.ink(Ink.AMBER) { b.set(x, y0 + sag, 1.0); b.set(x, y0 + 1 + sag, 1.0) }
            b.ink(Ink.GREEN) { b.set(x, y0 + 2 + sag, 0.3) }
        }
    }
    val drop = rnd(7 * up(t, 1040.0, 160.0)) // the loose end falls in front and swings
    for (k in 0 until drop) {
        val x0 = 14 + rnd(0.2 * k * sin(t / 130))
        for (d in -1..4) b.set(x0 + d, 18 + k, 0.0)
        for (d in 0..3) b.ink(if (k % 3 == 2) Ink.GREEN else Ink.AMBER) { if (k < 5 || d % 2 == 0) b.set(x0 + d, 18 + k, if (k % 3 == 2) 0.35 else 1.0) }
    }
}

private fun scarfS(b: Buf, t: Double) { // a striped scarf waves under the word
    for (x in 3..21) for (dy in 0..2) {
        val y = rnd(19 + 1.4 * sin(x * 0.45 - t / 150)) + dy
        if (x in 4..20) b.ink(if (x / 3 % 2 == 0) Ink.AMBER else Ink.GREEN) { b.put(x, y, if (x / 3 % 2 == 0) 1.0 else 0.4) } else if (dy % 2 == 0) b.put(x, y, 0.8)
    }
}

// --- clothes: a ball gown on a dummy swirls --------------------------------------------------------------------------------

private fun gown(b: Buf, t: Double) {
    val spin = t / 150 + 5.5 * ease(up(t, 600.0, 700.0))
    val flare = sin(PI * up(t, 600.0, 800.0))
    b.ink(Ink.BROWN) { for (y in 21..22) b.put(12, y, 0.8); for (x in 8..16) b.put(x, 23, 0.8) }
    b.ink(Ink.CREAM) { b.shade(Mask().rect(11, 0, 13, 0).rect(11, 1, 13, 3).rect(9, 4, 15, 4), 0.55) }
    b.ink(Ink.MAGENTA) { // the bodice
        val bodice = mask { x, y -> val d = abs(x - 12); y in 4..10 && d <= intArrayOf(4, 4, 4, 3, 3, 2, 2)[y - 4] && !(y == 4 && d < 2) }
        b.shade(bodice, 0.85, over = true)
    }
    b.ink(Ink.WHITE) { for (x in 10..14) b.set(x, 11, 1.0) }
    val sway = 1.4 * sin(t / 190)
    for (y in 12..21) { // the skirt: its folds run round
        val u = (y - 12) / 9.0
        val half = 2.6 + 8.2 * Math.pow(u, 0.75) + 1.2 * flare * u
        val cx = 12 + sway * u * u
        for (x in 0..24) {
            val d = (x - cx) / half
            if (abs(d) > 1) continue
            val fold = cos(6 * kotlin.math.asin(d) + spin)
            if (y == 21 && fold < -0.2) continue // the hem waves
            if (y >= 20 || y == 19 && fold < -0.2) b.ink(Ink.WHITE) { b.put(x, y, 1.0) } else b.ink(Ink.MAGENTA) { b.put(x, y, if (fold > 0.35) 0.85 else if (fold > -0.35) 0.5 else 0.15) }
        }
    }
}

private fun gownS(b: Buf, t: Double) { // a small gown twirls over the word
    b.ink(Ink.MAGENTA) {
        b.put(10, 0, 0.9); b.put(14, 0, 0.9)
        for (x in 10..14) b.put(x, 1, 0.9); for (x in 11..13) b.put(x, 2, 0.9)
        for (y in 3..6) { val h = (y - 2) * 3 / 2 + 1; for (x in -h..h) b.put(12 + x, y, if (cos(x * 1.5 / h * 3.4 + t / 120) > 0) 0.95 else 0.3) }
    }
    b.ink(Ink.WHITE) { for (x in -7..7) if (cos(x * 0.7 + t / 120) > -0.4) b.put(12 + x, 7, 1.0) }
}

// --- clothes: somebody pulls up a hood, two eyes shine from it -------------------------------------------------------------

private val FACE = listOf(
    "...hhhhh...", ".hhhhhhhhh.", "hhhhhhhhhhh", "hhhhhfffhhh", "hhfffffffhh", "hff_fff_ffh", "fff_fff_fff", "fffffffffff", "fffffffffff", ".fff___fff.", ".fffffffff.", "..fffffff..", "...fffff...", "....fff....",
)

private fun hood(b: Buf, t: Double) {
    val rise = ease(up(t, 260.0, 330.0)) // from the shoulders over the head
    val edge = 17 - 17 * rise
    val dark = rise > 0.97
    val shoulders = mask { x, y -> y >= 18 && abs(x - 12) <= 6 + (y - 17) * 2 }
    val hood = mask { x, y -> y >= edge && y <= 21 && ((x - 12) / 9.6) * ((x - 12) / 9.6) + ((y - 11.5) / 11.3) * ((y - 11.5) / 11.3) <= 1 }
    val hole = mask { x, y -> ((x - 12) / 6.2) * ((x - 12) / 6.2) + ((y - 12.0) / 7.4) * ((y - 12.0) / 7.4) <= 1 }
    if (!dark) b.art(FACE, 7, 4, mapOf('h' to (Ink.BROWN to 0.35), 'f' to (Ink.SKIN to 0.8)))
    b.ink(Ink.GREEN) { b.shade(Mask().add(shoulders).cut(hood), 0.4) }
    val back = Mask().add(hood).cut(hole)
    if (rise == 0.0) b.ink(Ink.GREEN) { b.shade(Mask().ellipse(12.0, 19.0, 8.6, 2.6), 0.65, over = true) } else b.ink(Ink.GREEN) { b.shade(back, 0.6, hole, over = true) }
    if (dark) {
        b.off(hole)
        val wh = wide(hole); b.ink(Ink.GREEN) { Grid.each { x, y -> if (wh[x, y] && !hole[x, y]) b.set(x, y, 0.95) } } // its lit edge
        val open = ease(up(t, 720.0, 130.0)) * (if (t in 1180.0..1280.0) 0.0 else 1.0)
        if (open > 0.5) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { for (k in 2..4) for (y in 12..13) if (k > 2 || y == 13) b.set(12 + s * k, y, 1.0); b.set(12 + s * 4, 11, 1.0) } }
        if (open <= 0.5) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) for (k in 2..4) b.set(12 + s * k, 13, 0.4) }
    }
    val sw = rnd(0.8 * sin(t / 150))
    b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) { for (y in 19..22) b.set(12 + s * 3 + (if (y > 20) sw else 0), y, 1.0) } } // the strings
}

private fun hoodS(b: Buf, t: Double) { // eyes blink in a little hood over the word
    b.ink(Ink.GREEN) { b.sprite(listOf("...#####...", "..#######..", ".###...###.", "###.....###", "##.......##", "##.......##", "##.......##", "###.....###"), 7, 0, 0.75) }
    if (t % 1100 < 950) { val g = if (tk(t, 550.0) % 2 == 0) 0 else 1; b.ink(Ink.YELLOW) { for (y in 4..5) { for (x in 9..10) b.put(x + g, y, 1.0); for (x in 13..14) b.put(x + g, y, 1.0) } } }
}

// --- clothes: a sewing machine stitches ------------------------------------------------------------------------------------

private fun sewing(b: Buf, t: Double) {
    val run = t / 1700 + 0.9 * (t / 1700) * (t / 1700) // faster and faster
    val turn = run * 22
    val needle = rnd(1.5 - 1.5 * cos(turn * 1.6))
    val body = Mask().rect(3, 5, 18, 9).rect(3, 5, 8, 13).rect(14, 5, 19, 18).rect(2, 19, 22, 21).cells(13, 10, 13, 17, 12, 18, 13, 18).cut(3, 5)
    b.ink(Ink.RED) { b.shade(body, 0.5) }
    b.ink(Ink.AMBER) { for (x in 4..18) b.set(x, 20, if (x % 2 == 0) 1.0 else 0.3); for ((x, y) in listOf(10 to 7, 11 to 6, 11 to 8, 12 to 7, 16 to 12, 16 to 14, 15 to 13, 17 to 13)) b.set(x, y, 1.0) }
    b.ink(Ink.SILVER) { // the wheel
        val wheel = Mask().circle(21.5, 8.0, 3.4)
        b.off(wide(wheel))
        b.ring(21.5, 8.0, 2.8, 0.9, 0.6)
        b.dot(21.5, 8.0, 0.9)
        b.soft(21.5, 8.0, 21.5 + 2.8 * cos(turn), 8 + 2.8 * sin(turn), 1.0)
    }
    // the reel of thread, the thread to the needle
    b.ink(Ink.CYAN) { for (x in 10..14) { b.put(x, 1, 1.0); b.put(x, 4, 1.0) }; for (x in 11..13) for (y in 2..3) b.put(x, y, if ((x + y + tk(t, 80.0)) % 2 == 0) 0.9 else 0.4); b.line(4, 4, 9, 2, 0.8) }
    b.ink(Ink.WHITE) { for (y in 14..15 + needle) b.put(5, y, 1.0); b.put(6, 14, 0.8); b.put(7, 14, 0.5) }
    // the cloth creeps to the left, a seam on it
    val shift = tk(run * 1700, 60.0)
    b.ink(Ink.CREAM) { for (x in 1..12) { b.set(x, 18, if (x < 5) (if (Math.floorMod(x + shift, 3) == 0) 0.1 else 1.0) else 0.5); if (x < 12) b.put(x, 17, if (x < 5 && Math.floorMod(x + shift, 3) == 1) 0.8 else 0.25) } }
}

private fun sewingS(b: Buf, t: Double) { // a needle stitches under the word
    val p = t % 260 / 260
    val y = rnd(2.0 - 2 * cos(p * 2 * PI))
    b.ink(Ink.SILVER) { for (k in 0..(if (y < 1) 2 else 3)) b.put(16, 16 + k + y / 2 + 1, 1.0) }
    b.ink(Ink.CREAM) { for (x in 3..21) b.put(x, 21, 0.4) ; for (x in 4..20) b.put(x, 22, 0.3) }
    b.ink(Ink.RED) { for (x in 3..15) if (Math.floorMod(x + tk(t, 130.0), 4) < 3) b.put(x, 21, 1.0) }
}

// --- clothes: a tie is knotted on a collar ---------------------------------------------------------------------------------

private fun Buf.striped(m: Mask, shift: Int = 0) {
    off(wide(m))
    for (i in m.m.indices) if (m.m[i]) { val x = i % Grid.N; val y = i / Grid.N; val on = Math.floorMod(x + y + shift, 6) < 4; ink(if (on) Ink.RED else Ink.YELLOW) { set(x, y, if (on) 0.95 else 0.3) } }
}

private fun tie(b: Buf, t: Double) {
    b.ink(Ink.SKY) { b.shade(mask { x, y -> y >= 6 && abs(x - 12) <= 5 + y }, 0.2) } // the shirt
    val over = ease(up(t, 280.0, 230.0))
    val knot = t - 530
    fun collar() { // its two wings
        val left = Mask().poly(7.5, 0.0, 12.0, 5.5, 8.0, 12.5, 2.5, 6.5)
        b.front(left, Ink.WHITE, 0.6)
        b.front(mask { x, y -> left[24 - x, y] }, Ink.WHITE, 0.6)
    }
    if (knot < 0) { // two loose ends; the wide one goes over
        b.striped(Mask().poly(14.5, 8.0, 17.5, 8.0, 17.5, 19.0, 14.5, 19.0))
        b.striped(Mask().seg(8.0, 9.0, 8.0 + 9 * over, 22 - 6 * over, 5.2))
        collar()
        return
    }
    val y = rnd(13 - 9 * ease(up(knot, 50.0, 400.0)))
    if (y > 8) { b.striped(Mask().seg(9.0, 9.0, 11.0, y + 0.0, 2.6)); b.striped(Mask().seg(15.0, 9.0, 13.0, y + 0.0, 2.6)) }
    collar()
    b.striped(mask { x, yy -> yy > y + 5 && abs(x - 12) <= min(1.6 + (yy - y - 5) * 0.2, (24.6 - yy) * 1.4) }, 2)
    val k = mask { x, yy -> yy in y..y + 5 && abs(x - 12) <= 3.4 - (yy - y) * 0.45 }
    b.off(wide(k))
    b.ink(Ink.RED) { b.shade(k, 0.85, over = true) }
    if (knot in 430.0..700.0) b.ink(Ink.WHITE) { b.set(11, y + 1, 1.0); b.set(10, y + 1, 1.0); b.set(11, y + 2, 1.0) }
}

private fun tieS(b: Buf, t: Double) { // a small tie swings under the word
    val a = 0.28 * sin(t / 210)
    for (y in 17..24) {
        val d = y - 17
        val half = intArrayOf(1, 1, 0, 1, 1, 2, 2, 1)[d]
        val cx = rnd(12 + d * a)
        for (x in -half..half) b.ink(if ((x + y) % 4 == 0) Ink.YELLOW else Ink.RED) { b.put(cx + x, y, if (d < 2) 1.0 else if ((x + y) % 4 == 0) 1.0 else 0.6) }
    }
    b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) { b.put(12 + s * 3, 17, 1.0); b.put(12 + s * 4, 17, 1.0); b.put(12 + s * 3, 18, 1.0) } }
}

// --- butterflies: a moth circles a lamp and knocks against it --------------------------------------------------------------

private val MOTH = listOf(
    listOf("#.......#", "###...###", "####w####", ".###w###.", "..##w##..", "..#.w.#.."),
    listOf(".........", "..#...#..", "..##w##..", "..##w##..", ".###w###.", ".##.w.##."),
)

private fun moth(b: Buf, t: Double) {
    val hit = t - 850
    val swing = if (hit > 0) 2.6 * sin(hit / 110) * (1 - hit / 1100).coerceAtLeast(0.0) else 0.0
    val flick = if (hit in 0.0..60.0 || hit in 120.0..170.0) 0.35 else 1.0
    fun at(y: Int) = rnd(swing * y / 10.0)
    val a = -PI / 2 + (t - 850) / 1700 * 3.6 * PI // at the hit it is on top of its round, under the bulb
    val mx = rnd(12 + 8.0 * cos(a))
    val my = rnd(16.5 + 4.2 * sin(a) - (if (abs(hit) < 100) 1 else 0))
    val wings = MOTH[tk(t, 70.0) % 2]
    val key = mapOf('#' to (Ink.CREAM to 0.95), 'w' to (Ink.BROWN to 0.4))
    b.ink(Ink.YELLOW) { for (y in 12..24) for (x in 0..24) if (abs(x - 12 - at(y)) <= 4 + (y - 12)) b.put(x, y, (0.26 - (y - 12) * 0.014) * flick) } // the light
    b.ink(Ink.SILVER) { for (y in 0..2) b.put(12 + at(y), y, 0.7) }
    val bulb = Mask().circle(12.0 + at(10), 9.5, 2.6)
    b.flat(bulb, Ink.YELLOW, flick)
    val shade = mask { x, y -> y in 2..8 && abs(x - 12 - at(y)) <= (y - 1) + (if (y == 8) 1 else 0) }
    b.ink(Ink.RED) { b.shade(shade, 0.5, over = true); for (x in 0..24) if (shade[x, 8]) b.set(x, 8, 0.95) }
    b.off(wide(mask { x, y -> (wings.getOrNull(y - my + 3)?.getOrNull(x - mx + 4) ?: '.') != '.' }))
    b.art(wings, mx - 4, my - 3, key)
}

private fun mothS(b: Buf, t: Double) { // a moth flies round a lamp over the word
    b.ink(Ink.RED) { b.sprite(listOf("..#..", ".###.", "#####"), 10, 0, 0.7) }
    b.ink(Ink.YELLOW) { b.sprite(listOf("###", ".#."), 11, 3, 1.0) }
    val a = t / 260
    b.ink(Ink.CREAM) { b.sprite(if (tk(t, 90.0) % 2 == 0) listOf("#...#", "##.##", ".###.") else listOf("#.#.#", ".###.", "..#.."), rnd(10 + 5.4 * cos(a)), rnd(3.2 + 1.6 * sin(a)), 0.9) }
    for (x in 0..24) b.a[8 * 25 + x] = 0f
}

// --- butterflies: a net swoops, the butterfly slips away and sits down on its hoop -----------------------------------------

private val FLIT = listOf(
    listOf("##.....##", "###.w.###", "####w####", ".###w###.", "..##w##..", ".###w###.", ".##...##."),
    listOf("...#.#...", "..##w##..", "..##w##..", "..##w##..", "...#w#...", "..##w##..", "..#...#.."),
)
private val FLIT_KEY = mapOf('#' to (Ink.MAGENTA to 1.0), 'w' to (Ink.WHITE to 0.3))

private val SMALL_FLIT = listOf(
    listOf("##...##", "###w###", ".##w##.", ".##w##."),
    listOf(".#...#.", "..#w#..", "..#w#..", "..#w#.."),
)

/** A butterfly with a dark edge, its middle at ([x], [y]). */
private fun Buf.flit(x: Int, y: Int, open: Boolean) {
    val rows = FLIT[if (open) 0 else 1]
    off(wide(mask { cx, cy -> (rows.getOrNull(cy - y + 3)?.getOrNull(cx - x + 4) ?: '.') != '.' }))
    art(rows, x - 4, y - 3, FLIT_KEY)
}

private fun net(b: Buf, t: Double) {
    val q = ease(up(t, 420.0, 250.0))
    val cx = 17 - 7 * q // the hoop, its handle to the right, the bag of mesh hangs under it and lags behind
    val cy = 5.5 + 6.5 * q + (if (t < 420) 0.7 * sin(t / 80) else 0.0)
    val lag = 5 * sin(PI * up(t, 440.0, 420.0)) + 0.8 * sin(t / 200)
    b.flat(Mask().seg(cx + 6, cy - 0.5, cx + 18, cy - 7, 2.0), Ink.BROWN, 0.75)
    b.ink(Ink.ICE) {
        Grid.each { x, y ->
            val u = (y - cy) / 10.5
            if (u < 0 || u > 1) return@each
            val d = abs(x - cx - lag * u * u)
            val half = 6.2 * kotlin.math.sqrt(1 - u * u * u)
            if (d > half) return@each
            if (d > half - 1 || u > 0.92) b.put(x, y, 0.75) else if (Math.floorMod(x - rnd(cx) + y - rnd(cy), 3) == 0) b.put(x, y, 0.35)
        }
        val hoop = mask { x, y -> hypot((x - cx) / 7.0, (y - cy) / 2.5) <= 1 }
        b.off(hoop)
        b.ink(Ink.WHITE) { Grid.each { x, y -> if (hoop[x, y] && hypot((x - cx) / 6.1, (y - cy) / 1.4) > 1) b.set(x, y, 1.0) } }
    }
    // the butterfly: minds its own business, darts up past the hoop, comes down on it
    val go = ease(up(t, 430.0, 190.0))
    val back = ease(up(t, 880.0, 300.0))
    val x = if (go <= 0) 6.0 + 0.8 * sin(t / 130) else 6 - 2.0 * sin(PI * go) + 7 * back
    val y = if (go <= 0) 15.5 + 0.9 * cos(t / 110) else 15.5 - 9.5 * go + (if (back < 1) 0.6 * sin(t / 90) else 0.0) + 1.0 * back
    b.flit(rnd(x), rnd(y), tk(t, if (back >= 1) 190.0 else 75.0) % 2 == 0)
}

private fun netS(b: Buf, t: Double) { // a small net goes after a butterfly under the word
    val p = t % 1200 / 1200
    val x = rnd(12.5 + 1.8 * sin(2 * PI * p))
    b.ink(Ink.WHITE) { b.sprite(listOf(".#####.", "#.....#", ".#####."), x - 1, 17, 1.0) }
    b.ink(Ink.ICE) { b.sprite(listOf("#.#.#.#", "##.#.##", ".#.#.#.", "..###.."), x - 1, 20, 0.5) }
    b.ink(Ink.BROWN) { b.put(x + 6, 18, 0.9); b.put(x + 7, 17, 0.9) }
    val up = if (tk(t, 110.0) % 2 == 0) listOf("#...#", "##.##", ".###.", "##.##") else listOf(".....", ".#.#.", ".###.", ".#.#.")
    b.ink(Ink.MAGENTA) { b.sprite(up, rnd(4 + 2 * sin(2 * PI * p + 0.7)), 18 + rnd(sin(t / 150)), 1.0) }
}

// --- butterflies: one lands on a cat's nose, the cat squints ---------------------------------------------------------------

private fun nose(b: Buf, t: Double) {
    val land = 560.0
    val on = t > land
    val face = Mask().ellipse(12.0, 15.0, 10.8, 8.8).poly(2.0, 13.0, 3.0, 3.5, 10.0, 8.0).poly(22.0, 13.0, 21.0, 3.5, 14.0, 8.0)
    b.ink(Ink.ORANGE) { b.shade(face, 0.42) }
    b.ink(Ink.PINK) { for ((x, y) in listOf(4 to 6, 4 to 7, 5 to 7, 5 to 8)) { b.set(x, y, 0.12); b.set(24 - x, y, 0.12) } }
    for (x in intArrayOf(9, 12, 15)) for (y in 7..(if (x == 12) 9 else 8)) b.set(x, y, 0.15) // the stripes
    // the eyes follow the butterfly down, then cross; one narrows
    val fx = if (on) 12.0 else 20 - 8 * ease(up(t, 120.0, 440.0))
    val fy = if (on) 14.0 else 4 + 10 * ease(up(t, 120.0, 440.0)) + sin(t / 60)
    for (s in intArrayOf(-1, 1)) {
        val ex = 12 + s * 6
        b.flat(Mask().circle(ex + 0.0, 13.0, 3.3), Ink.ORANGE, 0.0)
        val shut = t > 860 && (s == 1 || t > 1120)
        if (shut) { b.ink(Ink.CREAM) { for (k in -2..2) b.set(ex + k, 13 + abs(k) / 2, 1.0) }; continue }
        b.flat(Mask().circle(ex + 0.0, 13.0, 2.6), Ink.LIME, 0.7)
        val px = if (on) -s else if (fx > 15) 1 else 0
        val py = if (on) 1 else if (fy < 9) -1 else 0
        for (dx in 0..1) for (dy in -1..1) b.set(ex + px + (if (s == 1) dx - 1 else dx), 13 + py + dy, 0.0)
    }
    b.ink(Ink.PINK) { for (x in 11..13) b.set(x, 18, 1.0); b.set(12, 19, 1.0) }
    b.set(12, 20, 0.0); for (s in intArrayOf(-1, 1)) { b.set(12 + s, 21, 0.0); b.set(12 + s * 2, 21, 0.0); b.set(12 + s * 3, 20, 0.0) }
    b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) { b.line(12 + s * 6, 19, 12 + s * 11, 18, 0.95); b.line(12 + s * 6, 21, 12 + s * 10, 22, 0.95) } }
    val wings = SMALL_FLIT[if (tk(t, if (on) 170.0 else 75.0) % (if (on) 3 else 2) == 0) 1 else 0]
    b.off(wide(mask { x, y -> (wings.getOrNull(y - rnd(fy))?.getOrNull(x - rnd(fx) + 3) ?: '.') != '.' }))
    b.art(wings, rnd(fx) - 3, rnd(fy), FLIT_KEY)
}

private fun noseS(b: Buf, t: Double) { // a butterfly over the word, a cat's eyes under it
    b.ink(Ink.MAGENTA) { b.sprite(if (tk(t, 170.0) % 2 == 0) listOf("##...##", "###.###", ".#####.", "..###..", ".##.##.") else listOf("..#.#..", "..###..", "..###..", "..###..", "..#.#.."), 9, 1 + rnd(sin(t / 260)), 1.0) }
    val shut = t % 1300 > 1080
    for (s in intArrayOf(-1, 1)) {
        val x = 12 + s * 5
        b.ink(Ink.LIME) { if (shut) for (k in -2..2) b.put(x + k, 20, 1.0) else b.sprite(listOf(".###.", "#####", "#####", ".###."), x - 2, 18, 0.9) }
        if (!shut) for (y in 18..20) b.set(x - s, y, 0.0)
    }
}

// --- butterflies: huge wings with an owl's eyes open before us -------------------------------------------------------------

private fun owl(b: Buf, t: Double) {
    val open = (0.16 + 0.84 * ease(up(t, 120.0, 330.0))) * (1 - 0.5 * sin(PI * up(t, 820.0, 260.0)) - 0.12 * (if (t > 1150) abs(sin((t - 1150) / 130)) else 0.0))
    Grid.each { x, y ->
        val u = abs(x - 12) / open
        if (u < 0.8 || u > 12.6) return@each
        val top = ((u - 6.8) / 6.6) * ((u - 6.8) / 6.6) + ((y - 6.0 + (u - 6) * 0.25) / 5.6) * ((y - 6.0 + (u - 6) * 0.25) / 5.6) <= 1
        val low = ((u - 6.2) / 6.2) * ((u - 6.2) / 6.2) + ((y - 16.6) / 6.6) * ((y - 16.6) / 6.6) <= 1
        val e = hypot(u - 6.4, y - 15.5)
        when {
            low && e <= 4.6 -> when { // the eye
                e > 3.6 -> b.put(x, y, 0.0)
                e > 2.4 -> b.ink(Ink.YELLOW) { b.put(x, y, 1.0) }
                else -> b.ink(Ink.WHITE) { if (hypot(u - 5.6, y - 14.5) < 0.9) b.put(x, y, 1.0) }
            }
            low -> b.ink(Ink.ORANGE) { b.put(x, y, if (hypot((u - 6.2) / 6.2, (y - 16.6) / 6.6) > 0.86) 0.8 else 0.35) }
            top && y < 11 -> b.ink(Ink.BROWN) { b.put(x, y, if (u > 10.5 || y < 2 + u * 0.12) 0.85 else if (abs(y - 8.2 + u * 0.35) < 0.6) 0.95 else 0.35) }
        }
    }
    b.ink(Ink.CREAM) { for (y in 5..19) b.set(12, y, 0.9); b.line(11, 4, 9, 1, 0.9); b.line(13, 4, 15, 1, 0.9) }
    if (open < 0.5) b.ink(Ink.CREAM) { for (y in 6..17) { b.put(11, y, 0.5); b.put(13, y, 0.5) } }
}

private fun owlS(b: Buf, t: Double) { // two wings with eyes on them open and shut over the word
    val q = 0.35 + 0.65 * abs(cos(t / 380))
    for (y in 0..7) for (x in 2..22) {
        val u = abs(x - 12) / q
        if (u < 1 || u > 9.5) continue
        val e = hypot(u - 5.0, y - 3.8)
        if (e > 3.9 + (if (u > 5) 0.6 else 0.0)) continue
        b.ink(if (e > 2.6) Ink.ORANGE else Ink.YELLOW) { b.put(x, y, if (e > 2.6) 0.5 else if (e > 1.1) 1.0 else 0.0) }
    }
    b.ink(Ink.CREAM) { for (y in 1..7) b.put(12, y, 0.9) }
}

// --- gems: a string of pearls, light runs over it --------------------------------------------------------------------------

private val PEARL = arrayOf(doubleArrayOf(0.8, 0.9, 0.35), doubleArrayOf(0.9, 0.6, 0.25), doubleArrayOf(0.35, 0.25, 0.1))

private fun pearls(b: Buf, t: Double) {
    val sway = 1.1 * sin(t / 230) * (1 - t / 2400)
    val run = t / 700 % 1.0
    /** [n] pearls [size] cells across hang between the shoulders on a bow [rx] wide and [depth] deep, evenly along it. */
    fun strand(n: Int, size: Int, rx: Double, depth: Double) {
        val pts = (0..200).map { val a = (it / 100.0 - 1) * 1.5; Pair(12 + rx * sin(a) + sway * cos(a), depth * cos(a)) }
        val far = DoubleArray(201).also { for (i in 1..200) it[i] = it[i - 1] + hypot(pts[i].first - pts[i - 1].first, pts[i].second - pts[i - 1].second) }
        for (i in 0 until n) {
            val want = far[200] * i / (n - 1)
            val (x, y) = pts[far.indexOfFirst { it >= want - 1e-6 }]
            val lit = abs(i.toDouble() / (n - 1) - (run * 1.4 - 0.2)) < 0.11
            val x0 = rnd(x - (size - 1) / 2.0)
            val y0 = rnd(y - (size - 1) / 2.0)
            for (dy in -1..size) for (dx in -1..size) if ((dx in 0 until size) != (dy in 0 until size)) b.set(x0 + dx, y0 + dy, 0.0)
            b.ink(if (lit) Ink.WHITE else Ink.CREAM) { for (dy in 0 until size) for (dx in 0 until size) b.set(x0 + dx, y0 + dy, if (lit) 1.0 else if (size == 3) PEARL[dy][dx] else 0.7 - 0.25 * (dx + dy)) }
        }
    }
    strand(8, 2, 5.6, 8.5)
    strand(11, 3, 10.3, 16.5)
    val drop = Mask().circle(12 + sway, 20.0, 3.6)
    b.front(drop, Ink.CREAM, 0.6)
    val shine = t in 780.0..1200.0
    b.ink(Ink.WHITE) { for ((dx, dy) in listOf(-1 to -1, -1 to -2, -2 to -1)) b.set(rnd(12 + sway) + dx, 20 + dy, 1.0) }
    if (shine) for (i in drop.m.indices) if (drop.m[i]) b.ink(Ink.WHITE) { b.set(i % Grid.N, i / Grid.N, 1.0) }
}

private fun pearlsS(b: Buf, t: Double) { // a string of pearls hangs under the word, light runs along
    val run = tk(t, 170.0) % 7
    for (i in 0..4) for (dy in 0..2) for (dx in 0..2) b.ink(if (i == run) Ink.WHITE else Ink.CREAM) {
        b.put(3 + i * 4 + dx, 17 + intArrayOf(0, 3, 4, 3, 0)[i] + dy, if (i == run) 1.0 else PEARL[dy][dx])
    }
}

// --- gems: crystals grow in a cluster --------------------------------------------------------------------------------------

/** Foot (x, y), lean, length, half width, start in ms. */
private val SHARDS = arrayOf(
    doubleArrayOf(8.0, 21.0, -0.95, 12.5, 2.2, 260.0), doubleArrayOf(16.0, 21.0, 0.95, 12.0, 2.2, 340.0),
    doubleArrayOf(9.5, 21.0, -0.42, 17.5, 2.6, 120.0), doubleArrayOf(15.0, 21.0, 0.45, 16.0, 2.6, 190.0), doubleArrayOf(12.0, 22.0, 0.0, 21.0, 3.2, 20.0),
)

private fun crystals(b: Buf, t: Double) {
    for ((i, s) in SHARDS.withIndex()) {
        val len = s[3] * (0.2 + 0.5 * ease(up(t, s[5] - 120, 300.0)) + 0.3 * ease(up(t, 700.0 + i * 50, 200.0)))
        if (len < 2) continue
        val ux = sin(s[2])
        val uy = -cos(s[2])
        fun along(x: Int, y: Int) = (x - s[0]) * ux + (y - s[1]) * uy
        fun across(x: Int, y: Int) = (x - s[0]) * -uy + (y - s[1]) * ux
        val m = mask { x, y -> val u = along(x, y); val v = across(x, y); u >= 0 && abs(v) <= s[4] && u + abs(v) * 1.3 <= len }
        b.off(wide(m))
        val glint = (t - 1000 - i * 60) / 350 * len
        Grid.each { x, y ->
            if (!m[x, y]) return@each
            val v = across(x, y) / s[4]
            val u = along(x, y)
            val tip = u > len - s[4] * 1.3 - 0.6
            val face = if (v < -0.35) 1.0 else if (v < 0.4) (if (tip) 0.8 else 0.48) else 0.22
            b.ink(if (v < -0.35) Ink.ICE else if (i % 2 == 0) Ink.VIOLET else Ink.CYAN) { b.set(x, y, if (abs(u - glint) < 1.3) 1.0 else face) }
        }
    }
    val rock = mask { x, y -> y >= 21 - (if ((x * 7) % 5 < 2) 1 else 0) && abs(x - 12) <= 9 }
    b.off(wide(rock))
    b.ink(Ink.INDIGO) { b.shade(rock, 0.3, over = true) }
}

private val SHARDS_S = listOf(5 to 4, 19 to 4, 8 to 5, 16 to 5, 12 to 6) // x, height

private fun crystalsS(b: Buf, t: Double) { // little crystals grow and shrink under the word
    for ((i, s) in SHARDS_S.withIndex()) {
        val h = rnd(s.second * (0.7 + 0.3 * sin(t / 260 + i * 1.4)))
        b.ink(if (i % 2 == 0) Ink.VIOLET else Ink.CYAN) { for (k in 0..h) for (dx in -1..1) if (k < h || dx == 0) b.put(s.first + dx, 23 - k, if (dx < 0 || k == h) 1.0 else if (dx == 0) 0.55 else 0.2) }
    }
    b.ink(Ink.INDIGO) { for (x in 4..20) b.put(x, 23, 0.4) }
}

// --- gems: a pickaxe knocks a gem out of the rock --------------------------------------------------------------------------

private val STONE = listOf("..aaaaaaa..", ".abcbabcba.", "aaaaaaaaaaa", ".bcabbbacb.", "..bcabacb..", "...bcabc...", "....bab....", ".....a.....")
private val STONE_KEY = mapOf('a' to (Ink.ICE to 1.0), 'b' to (Ink.CYAN to 0.6), 'c' to (Ink.BLUE to 0.28))

private val BIG_STONE = listOf(
    "...aaaaaaaaa...",
    "..abbcbabcbba..",
    ".abbcbbabbcbba.",
    "aaaaaaaaaaaaaaa",
    ".bccabbbbbaccb.",
    "..bccabbbaccb..",
    "...bccabaccb...",
    "....bccaccb....",
    ".....bcacb.....",
    "......bab......",
    ".......a.......",
)

/** A pickaxe with soft edges: the end of its shaft at ([px], [py]), turned by [a]; the head is a bow pointed at both ends. */
private fun Buf.pick(px: Double, py: Double, a: Double) {
    val c = cos(a)
    val s = sin(a)
    for (y in 0..24) for (x in 0..24) {
        var head = 0
        var shaft = 0
        for (i in -1..1) for (j in -1..1) {
            val dx = x + i / 3.0 - px
            val dy = y + j / 3.0 - py
            val u = dx * c + dy * s
            val v = -dx * s + dy * c
            if (abs(v) <= 7.5 && abs(u - 13 + v * v * 0.065) <= 1.5 - abs(v) * 0.11) head++ else if (u in 0.0..12.5 && abs(v) <= 0.95) shaft++
        }
        if (head >= 3) ink(Ink.SILVER) { set(x, y, if (head >= 5) 1.0 else 0.6) } else if (shaft >= 4) ink(Ink.AMBER) { set(x, y, 0.65) }
    }
}

private fun pickaxe(b: Buf, t: Double) {
    val blow = 600.0
    val since = t - blow
    // the rock: a dim mass on the right, a dark seam down it; the blow splits it there
    val rock = Mask().poly(8.5, 25.0, 10.0, 19.5, 13.0, 16.5, 18.0, 14.5, 22.0, 15.5, 25.0, 18.0, 25.0, 25.0)
    fun seam(y: Int) = 16 + intArrayOf(0, 0, 1, 1, 0, -1, -1, 0, 1, 1, 0)[(y - 14).coerceIn(0, 10)]
    val gap = if (since > 60) rnd(4 * ease(up(since, 60.0, 260.0))) else 0
    b.ink(Ink.BROWN) {
        b.shade(mask { x, y -> x + gap < seam(y) && rock[x + gap, y] }, 0.36)
        b.shade(mask { x, y -> x - gap > seam(y) && rock[x - gap, y] }, 0.36)
    }
    if (since < 330) { // raised, a little further back, down; then it is drawn away
        val q = if (t < 470) -0.12 * ease(up(t, 300.0, 170.0)) else -0.12 + 1.12 * Math.pow(up(t, 470.0, 130.0), 1.5)
        val out = 16 * Math.pow(up(since, 120.0, 210.0), 2.0)
        b.pick(8.5 - 7.5 * q - out, 18.5 - 8 * q, -PI / 2 + 1.72 * q)
    }
    if (since in 0.0..130.0) b.ink(Ink.YELLOW) { for (k in 0..2) { val a = -0.3 - k * 0.55; b.soft(13 + 4 * cos(a), 18 + 4 * sin(a), 13 + 8 * cos(a), 18 + 8 * sin(a), 1.0) } }
    if (since > 90) { // out comes the gem, large
        val q = ease(up(since, 90.0, 330.0))
        val x = rnd(9 - 4 * q)
        val y = rnd(16 - 11 * q)
        val m = mask { cx, cy -> (BIG_STONE.getOrNull(cy - y)?.getOrNull(cx - x) ?: '.') != '.' }
        b.off(wide(m))
        b.art(BIG_STONE, x, y, STONE_KEY)
        val g = (since - 480) / 18 // a glint crosses it
        b.ink(Ink.WHITE) { Grid.each { cx, cy -> if (m[cx, cy] && abs(cx - x + (cy - y) * 0.6 - g) < 1.3) b.set(cx, cy, 1.0) } }
    }
}

private fun pickaxeS(b: Buf, t: Double) { // a small pickaxe pecks at a stone with a gem under the word
    val p = t % 520
    if (p < 330) b.art(listOf(".sss..", "s..ss.", "....ws", "...w.s", "..w..s", ".w...."), 5, 17, mapOf('s' to (Ink.SILVER to 1.0), 'w' to (Ink.AMBER to 0.6)))
    else b.art(listOf("....s..", ".....s.", ".....ss", "wwwwwws", ".....ss", "....s.."), 5, 18, mapOf('s' to (Ink.SILVER to 1.0), 'w' to (Ink.AMBER to 0.6)))
    b.ink(Ink.BROWN) { b.sprite(listOf("..###.", ".#####", "######", "######"), 13, 19, 0.4) }
    b.ink(Ink.CYAN) { b.sprite(listOf("###", ".#."), 15, 20, if (p in 330.0..450.0) 1.0 else 0.75) }
}

// --- gems: a gem on a pedestal behind laser beams --------------------------------------------------------------------------

private fun lasers(b: Buf, t: Double) {
    val hit = t in 820.0..1180.0
    b.ink(Ink.RED) { // two beams slide up and down behind it, crossing
        val s = 7 * sin(t / 330)
        b.soft(0.0, 11 + s, 24.0, 11 - s, 0.8)
        b.soft(0.0, 18 - s, 24.0, 18 + s, 0.8)
    }
    val column = mask { x, y -> val d = abs(x - 12); y in 15..16 && d <= 7 || y in 17..24 && d <= 4 || y == 22 && d <= 5 || y >= 23 && d <= 6 }
    b.front(column, Ink.CREAM, 0.42)
    for (y in 18..21) for (x in intArrayOf(10, 12, 14)) b.set(x, y, 0.1)
    if (hit) { // one beam meets the stone: it is thrown out in a fan of colours
        val q = up(t, 820.0, 140.0)
        for (k in 0..6) { val a = -PI + k * PI / 6; b.ink(Ink.any(k)) { b.soft(12 + 6 * cos(a), 8 + 5 * sin(a), 12 + (6 + 7 * q) * cos(a), 8 + (5 + 7 * q) * sin(a), 1.0, 0.5) } }
    }
    val m = mask { x, y -> (STONE.getOrNull(y - 6)?.getOrNull(x - 7) ?: '.') != '.' }
    b.off(wide(m))
    b.art(STONE, 7, 6, STONE_KEY)
    val g = Math.floorMod(tk(t, 70.0), 16) // a glint runs over it
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (m[x, y] && (hit || (x - 7) + (y - 6) in g - 1..g)) b.set(x, y, if (hit) maxOf(0.6, b.a[y * 25 + x].toDouble()) else 1.0) } }
}

private fun lasersS(b: Buf, t: Double) { // a small gem under the word, two beams cross over it
    val s = 2.4 * sin(t / 260)
    b.ink(Ink.RED) { b.soft(3.0, 20.5 + s, 21.0, 20.5 - s, 0.7); b.soft(3.0, 20.5 - s, 21.0, 20.5 + s, 0.7) }
    b.art(listOf("_______", "_aabaa_", "_abbba_", "__aba__", ".._a_..", "..___.."), 9, 18, STONE_KEY)
    if (abs(s) < 0.7) b.ink(Ink.WHITE) { b.plus(12, 19, 1.0) }
    for (x in 0..24) b.a[16 * 25 + x] = 0f
}
