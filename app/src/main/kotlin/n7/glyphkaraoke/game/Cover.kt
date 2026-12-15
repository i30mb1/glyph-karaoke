package n7.glyphkaraoke.game

import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow

/**
 * The album cover of the playing song, shown at its start (owner, 14.12.2026): its picture as brightness, [SIZE]×[SIZE] (three
 * samples across a cell, so it can glide softly between cells), levels stretched so a dark cover still shows. [fromArgb] makes
 * it from the player's picture.
 */
class Cover internal constructor(internal val v: FloatArray, internal val rgb: IntArray? = null) {

    /** The colour at ([u], [w]), as full as it is bright ([fromArgb]); white when the cover has none. */
    internal fun inkAt(u: Double, w: Double): Int {
        val i = floor(u).toInt()
        val j = floor(w).toInt()
        return if (rgb == null || i < 0 || j < 0 || i >= SIZE || j >= SIZE) Ink.WHITE else rgb[j * SIZE + i]
    }

    /** Brightness at ([u], [w]) in cover units (0..[SIZE]), bilinear; 0 off the cover. */
    internal fun at(u: Double, w: Double): Double {
        val x = u - 0.5
        val y = w - 0.5
        val x0 = floor(x).toInt()
        val y0 = floor(y).toInt()
        val fx = x - x0
        val fy = y - y0
        fun p(i: Int, j: Int) = if (i < 0 || j < 0 || i >= SIZE || j >= SIZE) 0.0 else v[j * SIZE + i].toDouble()
        return (p(x0, y0) * (1 - fx) + p(x0 + 1, y0) * fx) * (1 - fy) + (p(x0, y0 + 1) * (1 - fx) + p(x0 + 1, y0 + 1) * fx) * fy
    }

    companion object {
        const val SIZE = 75

        /** Colours are kept a cell of the matrix each: finer ones only shimmer as the cover glides. */
        private const val CELLS = 25

        /** How long the cover stays when there is room before the words: it opens, glides back a little and crumbles away. */
        const val SHOW_MS = 3200L

        /** Shorter than this before the first words: no cover, the words come first. */
        const val MIN_MS = 2500L
        internal const val OPEN_MS = 450.0
        internal const val LEAVE_MS = 600.0

        /**
         * The cover from a picture of [width]×[height] ARGB pixels: its middle square, averaged down to [SIZE]. Null when it is
         * about one colour (a flat disc says nothing) or too small.
         */
        fun fromArgb(width: Int, height: Int, argb: IntArray): Cover? {
            val side = min(width, height)
            if (side < 16 || argb.size < width * height) return null
            val x0 = (width - side) / 2
            val y0 = (height - side) / 2
            val sum = DoubleArray(SIZE * SIZE)
            val n = IntArray(SIZE * SIZE)
            val col = DoubleArray(CELLS * CELLS * 3)
            // light, not the numbers: the colours to linear light, the sum of light back to how bright it looks
            fun light(x: Int, y: Int): Double {
                val p = argb[(y0 + y) * width + x0 + x]
                return (0.2126 * lin(p shr 16 and 0xff) + 0.7152 * lin(p shr 8 and 0xff) + 0.0722 * lin(p and 0xff)) * (p ushr 24 and 0xff) / 255.0
            }
            for (y in 0 until side) for (x in 0 until side) {
                val k = y * SIZE / side * SIZE + x * SIZE / side
                sum[k] += light(x, y)
                n[k]++
                val p = argb[(y0 + y) * width + x0 + x]
                val q = (y * CELLS / side * CELLS + x * CELLS / side) * 3
                val al = (p ushr 24 and 0xff) / 255.0
                col[q] += lin(p shr 16 and 0xff) * al; col[q + 1] += lin(p shr 8 and 0xff) * al; col[q + 2] += lin(p and 0xff) * al
            }
            // a picture smaller than the cover leaves some of its cells without a pixel: those take the pixel under them
            val look = DoubleArray(SIZE * SIZE) {
                (if (n[it] == 0) light(it % SIZE * side / SIZE, it / SIZE * side / SIZE) else sum[it] / n[it]).pow(1 / 2.2)
            }
            // levels from what the round matrix shows: the disc inside the square
            val c = SIZE / 2.0
            val disc = look.indices.filter { hypot(it % SIZE + 0.5 - c, it / SIZE + 0.5 - c) <= c }.map { look[it] }.sorted()
            val lo = disc[(disc.size * 0.02).toInt()]
            val hi = disc[(disc.size * 0.98).toInt().coerceAtMost(disc.size - 1)]
            if (hi - lo < 0.12) return null
            // LEDs give light as it is: a grey that looks half bright needs about a third of the light
            // the colour of a cell of the matrix, its brightest channel full: how bright the cell is comes from the levels
            val rgb = IntArray(SIZE * SIZE) {
                val q = (it / SIZE * CELLS / SIZE * CELLS + it % SIZE * CELLS / SIZE) * 3
                val top = maxOf(col[q], col[q + 1], col[q + 2])
                fun ch(i: Int) = ((col[q + i] / top).pow(1 / 2.2) * 255 + 0.5).toInt().coerceIn(0, 255)
                if (top <= 0.0) Ink.WHITE else (ch(0) shl 16) or (ch(1) shl 8) or ch(2)
            }
            return Cover(FloatArray(SIZE * SIZE) { clamp((look[it] - lo) / (hi - lo), 0.0, 1.0).pow(1.8).toFloat() }, rgb)
        }

        private fun lin(c: Int): Double = (c / 255.0).pow(2.2)
    }
}

/**
 * The cover at [tau] of [d] ms: an iris opens it from the middle (a song ends with one closing), it glides back from a little
 * closer the whole time and breathes on the beat [bc]; at the end it crumbles away cell by cell under what comes next
 * ([crumble]; right before the words it stays whole and the first word cuts in over it: crumbled, it left dark frames).
 */
internal fun cover(c: Cover, b: Buf, tau: Double, d: Double, bc: Double, crumble: Boolean = true) {
    val open = ease(tau / Cover.OPEN_MS)
    val r = 13.5 * open
    val zoom = 1.18 - 0.18 * ease(tau / d)
    val step = Cover.SIZE / 25.0 / zoom // cover units a cell
    val ph = bc - floor(bc)
    val pulse = 0.9 + 0.1 * (1 - ph).pow(3)
    val leave = if (!crumble) 0.0 else clamp((tau - (d - Cover.LEAVE_MS)) / Cover.LEAVE_MS, 0.0, 1.0)
    val mid = Cover.SIZE / 2.0
    // every cell is the mean of 3×3 points over it: a soft picture that glides instead of shimmering
    val raw = DoubleArray(Grid.N * Grid.N)
    Grid.each { x, y ->
        var s = 0.0
        for (j in -1..1) for (i in -1..1) s += c.at(mid + (x - 12 + i / 3.0) * step, mid + (y - 12 + j / 3.0) * step)
        raw[y * Grid.N + x] = s / 9
    }
    Grid.each { x, y ->
        val i = y * Grid.N + x
        // a little sharper than the mean, so shapes read on 25 cells
        var nb = 0.0
        var nn = 0
        for ((dx, dy) in NEAR) if (Grid.vis(x + dx, y + dy)) { nb += raw[(y + dy) * Grid.N + x + dx]; nn++ }
        var v = clamp(raw[i] + 0.6 * (raw[i] - if (nn > 0) nb / nn else raw[i]), 0.0, 1.0) * pulse
        if (v < 0.05) v = 0.0
        val dist = hypot(x - 12.0, y - 12.0)
        if (dist > r + 0.7) v = 0.0 else if (open < 1 && dist > r - 0.7) v = maxOf(v, 0.8)
        if (leave > 0) v *= 1 - clamp((leave - hash(i * 7.0 + 3) * 0.6) / 0.4, 0.0, 1.0)
        b.ink(c.inkAt(mid + (x - 12) * step, mid + (y - 12) * step)) { b.put(x, y, v) }
    }
}

private val NEAR = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
