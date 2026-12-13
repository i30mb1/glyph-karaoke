package n7.glyphkaraoke.game

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

/*
 * Interludes after the other n7 apps, for supporters: the flame of Glyph Flame, the hourglass of Glyph Timer and a fish of
 * Glyph Fishing. Redrawn as pure functions of time like the rest of the karaoke engine (the originals keep state).
 * [f] fades the picture in and out over 200 ms at both ends, as every interlude does.
 */
internal fun familyInter(kind: Inter, b: Buf, t: Double, d: Double, f: Double) {
    when (kind) {
        Inter.FLAME -> flame(b, t, f)
        Inter.HOURGLASS -> hourglass(b, t, d, f)
        Inter.FISH -> fish(b, t, d, f)
        else -> {}
    }
}

/** Smooth value noise 0..1 on a hashed integer lattice. */
private fun noise(x: Double, y: Double): Double {
    val xi = floor(x)
    val yi = floor(y)
    val fx = x - xi
    val fy = y - yi
    val sx = fx * fx * (3 - 2 * fx)
    val sy = fy * fy * (3 - 2 * fy)
    fun h(i: Double, j: Double) = hash(i * 57.0 + j * 131.0)
    val top = h(xi, yi) + (h(xi + 1, yi) - h(xi, yi)) * sx
    val bottom = h(xi, yi + 1) + (h(xi + 1, yi + 1) - h(xi, yi + 1)) * sx
    return top + (bottom - top) * sy
}

/** Flames rise from the bottom of the disc and flicker; hottest in the middle. */
private fun flame(b: Buf, t: Double, f: Double) {
    Grid.each { x, y ->
        val rise = (y - 4) / 20.0 // 0 at the top, 1 at the bottom
        val n = noise(x * 0.45, y * 0.35 + t / 110) * 0.65 + noise(x * 0.9, y * 0.7 + t / 60) * 0.35
        val v = rise * 1.5 - 0.55 + (n - 0.5) * 0.9 - abs(x - 12) / 26.0
        if (v > 0.05) b.put(x, y, clamp(v * 1.6, 0.0, 1.0) * f)
    }
}

/** Sand runs from the top bulb into the bottom one over the length of the interlude. */
private fun hourglass(b: Buf, t: Double, d: Double, f: Double) {
    val p = clamp(t / d, 0.0, 1.0)
    // glass: top and bottom edges, sides to the neck
    for (x in 7..17) { b.put(x, 2, 0.45 * f); b.put(x, 22, 0.45 * f) }
    b.line(7, 2, 11, 11, 0.45 * f); b.line(17, 2, 13, 11, 0.45 * f)
    b.line(11, 13, 7, 22, 0.45 * f); b.line(13, 13, 17, 22, 0.45 * f)
    b.put(11, 12, 0.45 * f); b.put(13, 12, 0.45 * f)
    // top sand: its surface sinks from row 3 to the neck
    val surface = 3 + p * 9
    for (y in 3..11) {
        if (y < surface) continue
        val hw = rnd(3.6 * (11 - y) / 9.0)
        for (x in 12 - hw..12 + hw) b.put(x, y, f)
    }
    // bottom sand: a heap that grows from row 21 up
    val heap = 21 - p * 8
    for (y in 14..21) {
        if (y < heap) continue
        val hw = rnd(3.6 * (y - 13) / 9.0) - (if (y < heap + 1) 1 else 0)
        for (x in 12 - hw..12 + hw) b.put(x, y, f)
    }
    // the falling stream, grain by grain
    if (p < 0.98) for (y in 12 until rnd(heap)) if ((y + floor(t / 70).toInt()) % 2 == 0) b.put(12, y, 0.8 * f)
}

private val FISH = listOf(
    "...####...#",
    ".#######.##",
    "##.########",
    ".#######.##",
    "...####...#",
)

/** A fish swims across the disc, bobbing, with bubbles rising from its mouth. */
private fun fish(b: Buf, t: Double, d: Double, f: Double) {
    val p = t / d
    val x0 = rnd(-11 + 37 * p)
    val y0 = 10 + rnd(2 * sin(t / 280))
    // swimming right: the sprite faces left in the table, so draw it mirrored
    for (r in FISH.indices) for (k in FISH[r].indices) if (FISH[r][k] == '#') b.put(x0 + FISH[r].length - 1 - k, y0 + r, f)
    for (i in 0 until 4) {
        val born = i * 600.0 + hash(i * 3.0) * 300
        val age = (t - born) % 2400
        if (t < born || age > 1600) continue
        val bx = x0 + 11 + rnd(sin(age / 160 + i) * 0.8) - rnd(age / 1600 * 3)
        val by = y0 + 2 - rnd(age / 1600 * 12)
        b.put(bx, by, 0.6 * f)
    }
    // sand and weed at the bottom
    for (x in 0 until 25) b.put(x, 22 + (if (hash(x * 1.0) > 0.6) 0 else 1), 0.3 * f)
    for (k in 0 until 3) {
        val wx = 5 + k * 7
        for (h in 0 until 4) b.put(wx + rnd(sin(t / 400 + k + h * 0.6) * 0.8), 21 - h, 0.4 * f)
    }
}
