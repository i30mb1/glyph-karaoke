package n7.glyphkaraoke.widget

import android.graphics.Bitmap
import java.nio.ByteBuffer
import kotlin.math.hypot

/**
 * A Glyph Matrix frame (625 values 0..4095) drawn as round dots on the disc, the way the matrix on the back of the phone looks:
 * unlit dots stay faintly visible. One bitmap reused for every frame. A white frame is only the dots' brightness, one byte a
 * pixel (the widget tints it white), so each of the widget's 25 frames a second carries a quarter of what a colour one does.
 */
class MatrixBitmap(private val cell: Int = 6) {
    private val size = cell * 25
    private val white by lazy { Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8) }
    private val color by lazy { Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888) }
    private val bytes by lazy { ByteArray(white.rowBytes * size) }
    private val pixels by lazy { IntArray(size * size) }

    /** One dot with a soft edge, 0..1 a pixel: drawn once and stamped (five hundred round dots a frame were most of the widget's work). */
    private val dot = FloatArray(cell * cell) { i ->
        var n = 0
        for (a in 0 until 8) for (b in 0 until 8) if (hypot(i % cell + (a + 0.5) / 8 - cell / 2.0, i / cell + (b + 0.5) / 8 - cell / 2.0) <= cell * 0.42) n++
        n / 64f
    }

    /** The frame [values] (0..4095 a cell), white or in [colors] (0xRRGGBB a cell); an unlit cell is always a faint white. */
    fun draw(values: IntArray, colors: IntArray? = null): Bitmap {
        for (y in 0 until 25) for (x in 0 until 25) {
            if (!visible(x, y)) continue
            val v = values[y * 25 + x] / 4095f
            val a = (0.10f + 0.90f * v).coerceIn(0f, 1f)
            val rgb = if (colors == null || values[y * 25 + x] == 0) 0xFFFFFF else colors[y * 25 + x]
            for (i in dot.indices) {
                val alpha = (a * dot[i] * 255).toInt()
                val px = x * cell + i % cell
                val py = y * cell + i / cell
                if (colors == null) bytes[py * white.rowBytes + px] = alpha.toByte() else pixels[py * size + px] = (alpha shl 24) or rgb
            }
        }
        if (colors == null) return white.also { it.copyPixelsFromBuffer(ByteBuffer.wrap(bytes)) }
        return color.also { it.setPixels(pixels, 0, size, 0, 0, size, size) }
    }

    private companion object {
        val ROWS = intArrayOf(9, 7, 5, 4, 3, 2, 2, 1, 1, 0, 0, 0, 0, 0, 0, 0, 1, 1, 2, 2, 3, 4, 5, 7, 9)
        fun visible(x: Int, y: Int) = x >= ROWS[y] && x <= 24 - ROWS[y]
    }
}
