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

/** A frame being drawn: brightness 0..1 per cell. Drawing keeps the brighter value, so layers add up like light. */
internal class Buf {
    val a = FloatArray(Grid.N * Grid.N)

    /** Like the prototype: a cell given by a fractional coordinate is not drawn at all. */
    fun put(x: Double, y: Double, v: Double) {
        if (x == floor(x) && y == floor(y)) put(x.toInt(), y.toInt(), v)
    }

    fun put(x: Int, y: Int, v: Double) {
        if (x < 0 || y < 0 || x >= Grid.N || y >= Grid.N) return
        val i = y * Grid.N + x
        if (!Grid.VIS[i]) return
        val f = if (v > 1.0) 1f else v.toFloat()
        if (f > a[i]) a[i] = f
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
