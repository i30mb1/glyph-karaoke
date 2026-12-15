package n7.glyphkaraoke.game

import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.sin

/** The round outline of the Phone (3) Glyph Matrix: 25x25 cells, visible x range per row. */
internal object Grid {
    const val N = 25
    private val ROWS = arrayOf(
        9 to 15, 7 to 17, 5 to 19, 4 to 20, 3 to 21, 2 to 22, 2 to 22, 1 to 23, 1 to 23,
        0 to 24, 0 to 24, 0 to 24, 0 to 24, 0 to 24, 0 to 24, 0 to 24,
        1 to 23, 1 to 23, 2 to 22, 2 to 22, 3 to 21, 4 to 20, 5 to 19, 7 to 17, 9 to 15,
    )
    val VIS = BooleanArray(N * N) { i -> val y = i / N; val x = i % N; x >= ROWS[y].first && x <= ROWS[y].second }

    fun vis(x: Int, y: Int) = x in 0 until N && y in 0 until N && VIS[y * N + x]

    /**
     * [dy] cut back towards 0 until the box [x0]..[x1] x [y]..[y]+[h]-1 moved by it is all on the disc (the disc is convex: its
     * corners are enough). A box that is off the disc where it stands is not moved at all.
     */
    fun fitDy(x0: Int, x1: Int, y: Int, h: Int, dy: Int): Int {
        fun on(d: Int) = vis(x0, y + d) && vis(x1, y + d) && vis(x0, y + d + h - 1) && vis(x1, y + d + h - 1)
        if (!on(0)) return 0
        var d = dy
        while (d != 0 && !on(d)) d -= if (d > 0) 1 else -1
        return d
    }

    /** Visible cells with a hidden neighbour, sorted by angle around the centre. */
    val RIM: List<RimCell> = buildList {
        for (y in 0 until N) for (x in 0 until N) {
            if (!vis(x, y)) continue
            if (!vis(x - 1, y) || !vis(x + 1, y) || !vis(x, y - 1) || !vis(x, y + 1)) {
                add(RimCell(x, y, atan2((y - 12).toDouble(), (x - 12).toDouble())))
            }
        }
    }.sortedBy { it.angle }

    /** Calls [fn] for every visible cell. */
    inline fun each(fn: (x: Int, y: Int) -> Unit) {
        for (y in 0 until N) for (x in 0 until N) if (VIS[y * N + x]) fn(x, y)
    }
}

internal class RimCell(val x: Int, val y: Int, val angle: Double)

/**
 * A frame being drawn: brightness 0..1 per cell ([a]) and its colour ([c], [Ink]). Drawing keeps the brighter value, so layers
 * add up like light, and the cell takes the colour of what was brighter there: the [pen] it was drawn with.
 */
internal class Buf(var pen: Int = Ink.WHITE) {
    val a = FloatArray(Grid.N * Grid.N)
    val c = IntArray(Grid.N * Grid.N) { Ink.WHITE }

    /** Like the prototype: a cell given by a fractional coordinate is not drawn at all. */
    fun put(x: Double, y: Double, v: Double) {
        if (x == floor(x) && y == floor(y)) put(x.toInt(), y.toInt(), v)
    }

    fun put(x: Int, y: Int, v: Double) {
        if (x < 0 || y < 0 || x >= Grid.N || y >= Grid.N) return
        val i = y * Grid.N + x
        if (!Grid.VIS[i]) return
        val f = if (v > 1.0) 1f else v.toFloat()
        if (f > a[i]) { a[i] = f; c[i] = pen }
    }

    /** Draws [draw] with the pen of colour [rgb], then takes the old pen back. */
    inline fun ink(rgb: Int, draw: () -> Unit) {
        val old = pen
        pen = rgb
        draw()
        pen = old
    }

    /** Colours what is drawn already, where [on] says so; the brightness stays. */
    inline fun tint(rgb: Int, on: (x: Int, y: Int) -> Boolean) {
        for (i in a.indices) if (a[i] > 0f && on(i % Grid.N, i / Grid.N)) c[i] = rgb
    }

    /** Puts the picture [src] over this one in its own colours, its brightness through [v]. */
    inline fun lay(src: Buf, v: (Double) -> Double = { it }) {
        for (i in a.indices) if (src.a[i] > 0) ink(src.c[i]) { put(i % Grid.N, i / Grid.N, v(src.a[i].toDouble())) }
    }
}

/** A stable pseudo-random number 0..1 for [n]: the same input always gives the same output (no Random state). */
internal fun hash(n: Double): Double {
    val s = sin(n * 12.9898 + 78.233) * 43758.5453
    return s - floor(s)
}

internal fun hash(n: Int): Double = hash(n.toDouble())

internal fun clamp(v: Double, lo: Double, hi: Double) = if (v < lo) lo else if (v > hi) hi else v

/** Rounds like the prototype's Math.round: halves go up. */
internal fun rnd(v: Double): Int = floor(v + 0.5).toInt()

/** The prototype's Math.floor as a cell index: rounds toward minus infinity, unlike toInt(). */
internal fun flr(v: Double): Int = floor(v).toInt()

/** Bresenham line between two cells, crisp. */
internal fun Buf.line(x0In: Int, y0In: Int, x1: Int, y1: Int, v: Double) {
    var x0 = x0In
    var y0 = y0In
    val dx = kotlin.math.abs(x1 - x0)
    val dy = -kotlin.math.abs(y1 - y0)
    val sx = if (x0 < x1) 1 else -1
    val sy = if (y0 < y1) 1 else -1
    var e = dx + dy
    while (true) {
        put(x0, y0, v)
        if (x0 == x1 && y0 == y1) break
        val e2 = 2 * e
        if (e2 >= dy) { e += dy; x0 += sx }
        if (e2 <= dx) { e += dx; y0 += sy }
    }
}

/** A small picture given as rows of '#'. */
internal fun Buf.sprite(rows: List<String>, x0: Int, y0: Int, v: Double) {
    for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') put(x0 + k, y0 + r, v)
}

/** A twinkle: a bright cell with four dimmer arms once it is bright enough. */
internal fun Buf.plus(x: Int, y: Int, v: Double) {
    put(x, y, v)
    if (v > 0.3) {
        put(x - 1, y, v * 0.5); put(x + 1, y, v * 0.5); put(x, y - 1, v * 0.5); put(x, y + 1, v * 0.5)
    }
}

// --- soft drawing: positions between cells ----------------------------------------------------------------------------------
// A dot that moves a cell at a time jumps; one shared out over the four cells round it glides (at 25 frames a second the
// matrix shows the in-between). The share is lifted (power 0.6) so a dot between cells is not dimmer than one on a cell.

/** A dot at a position between cells, shared out over the four cells round it. */
internal fun Buf.dot(x: Double, y: Double, v: Double) {
    val x0 = floor(x)
    val y0 = floor(y)
    val fx = x - x0
    val fy = y - y0
    val ix = x0.toInt()
    val iy = y0.toInt()
    fun s(w: Double) = if (w <= 0.0) 0.0 else Math.pow(w, 0.6)
    put(ix, iy, v * s((1 - fx) * (1 - fy)))
    put(ix + 1, iy, v * s(fx * (1 - fy)))
    put(ix, iy + 1, v * s((1 - fx) * fy))
    put(ix + 1, iy + 1, v * s(fx * fy))
}

/**
 * A soft line between two positions, [v0] at the start fading (or growing) to [v1] at the end: one cell thick, each step along it
 * shared between the two cells it falls between (Wu's line), so a slanted line is smooth instead of stair-stepped.
 */
internal fun Buf.soft(x0: Double, y0: Double, x1: Double, y1: Double, v0: Double, v1: Double = v0) {
    val dx = x1 - x0
    val dy = y1 - y0
    val steep = kotlin.math.abs(dy) > kotlin.math.abs(dx)
    val len = kotlin.math.max(kotlin.math.abs(dx), kotlin.math.abs(dy))
    if (len < 1e-9) { dot(x0, y0, v0); return }
    val a0 = if (steep) y0 else x0
    val a1 = if (steep) y1 else x1
    val lo = kotlin.math.ceil(kotlin.math.min(a0, a1) - 0.5).toInt()
    val hi = floor(kotlin.math.max(a0, a1) + 0.5).toInt()
    for (m in lo..hi) {
        val q = clamp((m - a0) / (a1 - a0), 0.0, 1.0)
        val minor = if (steep) x0 + dx * q else y0 + dy * q
        val v = v0 + (v1 - v0) * q
        // the ends fade with how much of the cell the line covers
        val cover = clamp(kotlin.math.min(m + 0.5 - kotlin.math.min(a0, a1), kotlin.math.max(a0, a1) - (m - 0.5)), 0.0, 1.0)
        val mf = floor(minor)
        val fr = minor - mf
        val w0 = Math.pow(1 - fr, 0.75) * cover
        val w1 = Math.pow(fr, 0.75) * cover
        if (steep) { put(mf.toInt(), m, v * w0); put(mf.toInt() + 1, m, v * w1) } else { put(m, mf.toInt(), v * w0); put(m, mf.toInt() + 1, v * w1) }
    }
}

/** A filled disc with a soft edge. */
internal fun Buf.disc(cx: Double, cy: Double, r: Double, v: Double) {
    for (y in floor(cy - r - 1).toInt()..kotlin.math.ceil(cy + r + 1).toInt()) for (x in floor(cx - r - 1).toInt()..kotlin.math.ceil(cx + r + 1).toInt()) {
        val c = clamp(r + 0.5 - kotlin.math.hypot(x - cx, y - cy), 0.0, 1.0)
        if (c > 0) put(x, y, v * c)
    }
}

/** A ring of radius [r], [w] cells thick, soft on both sides. */
internal fun Buf.ring(cx: Double, cy: Double, r: Double, w: Double, v: Double) {
    for (y in floor(cy - r - w - 1).toInt()..kotlin.math.ceil(cy + r + w + 1).toInt()) for (x in floor(cx - r - w - 1).toInt()..kotlin.math.ceil(cx + r + w + 1).toInt()) {
        val c = clamp(w / 2 + 0.5 - kotlin.math.abs(kotlin.math.hypot(x - cx, y - cy) - r), 0.0, 1.0)
        if (c > 0) put(x, y, v * c)
    }
}

/** Smooth value noise 0..1 on a hashed integer lattice. */
internal fun noise(x: Double, y: Double): Double {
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

/** Eases 0..1 in and out. */
internal fun ease(q: Double): Double { val c = clamp(q, 0.0, 1.0); return c * c * (3 - 2 * c) }
