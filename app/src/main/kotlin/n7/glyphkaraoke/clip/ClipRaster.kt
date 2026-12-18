package n7.glyphkaraoke.clip

import kotlin.math.hypot
import kotlin.math.roundToInt

/** Where things are in a clip [w] px wide, 9:16. Clear of what TikTok and Reels lay over a video: the top, the bottom quarter. */
internal class ClipLayout(val w: Int) {
    val h = w * 16 / 9
    /** A cell of the matrix, px: even, so the colour (half the size) falls on whole pixels. */
    val unit = w / 60 * 2
    val left = (w - 25 * unit) / 4 * 2
    val top = (w * 0.70f).roundToInt() / 2 * 2 - 12 * unit - unit / 2 / 2 * 2
    val bottom = top + 25 * unit
    /** A dot, px across. */
    val dot = unit * 0.74f

    companion object {
        /** A dot that is off, 0..1 of white. */
        const val OFF = 0.10f
    }
}

/**
 * One frame of the clip in the colours of video (BT.709, limited range, a quarter of the colour): [y], [u] and [v], rewritten by
 * [paint]. Starts as [background] (ARGB, `w * h`); only the dots that changed are drawn again, so a frame takes a few ms.
 */
internal class ClipRaster(private val l: ClipLayout, background: IntArray) {
    val w = l.w
    val h = l.h
    val y = ByteArray(w * h)
    val u = ByteArray(w / 2 * (h / 2))
    val v = ByteArray(w / 2 * (h / 2))
    /** What each cell was drawn with: its light and colour; 1 is none of them (white at full light is -1). */
    private val was = IntArray(625) { 1 }

    /** How much of a pixel of a cell the dot covers, and how much of its glow falls on it. */
    private val core = FloatArray(l.unit * l.unit)
    private val glow = FloatArray(l.unit * l.unit)

    init {
        for (py in 0 until h) for (px in 0 until w) {
            val c = background[py * w + px]
            y[py * w + px] = luma(r(c), g(c), b(c))
            if (py % 2 == 0 && px % 2 == 0) chroma(py / 2 * (w / 2) + px / 2, r(c), g(c), b(c))
        }
        val n = l.unit
        for (py in 0 until n) for (px in 0 until n) {
            val d = hypot(px + 0.5f - n / 2f, py + 0.5f - n / 2f)
            core[py * n + px] = (l.dot / 2 - d + 0.5f).coerceIn(0f, 1f)
            // gone before the edge of the cell: cut off by it, the glow was a square
            glow[py * n + px] = (1 - (d - l.dot / 2) / (n / 2f - l.dot / 2)).coerceIn(0f, 1f).let { it * it } * 0.3f
        }
    }

    /** Draws [frame] (0..1 a cell; [seen]: the cells of the disc) in [colors], 0xRRGGBB. */
    fun paint(frame: FloatArray, colors: IntArray, seen: BooleanArray) {
        for (i in 0 until 625) {
            if (!seen[i]) continue
            val light = (frame[i].coerceIn(0f, 1f) * 255).roundToInt()
            val key = if (light == 0) 0 else (light shl 24) or (colors[i] and 0xFFFFFF)
            if (was[i] == key) continue
            was[i] = key
            cell(l.left + i % 25 * l.unit, l.top + i / 25 * l.unit, light / 255f, colors[i])
        }
    }

    private fun cell(x0: Int, y0: Int, light: Float, rgb: Int) {
        val n = l.unit
        val off = ClipLayout.OFF * 255 * (1 - light)
        val cr = r(rgb) * light
        val cg = g(rgb) * light
        val cb = b(rgb) * light
        for (py in 0 until n) for (px in 0 until n) {
            val a = core[py * n + px]
            val s = a + (1 - a) * glow[py * n + px]
            val red = a * off + s * cr
            val green = a * off + s * cg
            val blue = a * off + s * cb
            y[(y0 + py) * w + x0 + px] = luma(red, green, blue)
            if (py % 2 == 0 && px % 2 == 0) chroma((y0 + py) / 2 * (w / 2) + (x0 + px) / 2, red, green, blue)
        }
    }

    private fun luma(r: Float, g: Float, b: Float) = (16.5f + 0.1826f * r + 0.6142f * g + 0.0620f * b).toInt().coerceIn(16, 235).toByte()

    private fun chroma(i: Int, r: Float, g: Float, b: Float) {
        u[i] = (128.5f - 0.1006f * r - 0.3386f * g + 0.4392f * b).toInt().coerceIn(16, 240).toByte()
        v[i] = (128.5f + 0.4392f * r - 0.3989f * g - 0.0403f * b).toInt().coerceIn(16, 240).toByte()
    }

    private fun r(c: Int) = (c shr 16 and 255).toFloat()
    private fun g(c: Int) = (c shr 8 and 255).toFloat()
    private fun b(c: Int) = (c and 255).toFloat()
}
