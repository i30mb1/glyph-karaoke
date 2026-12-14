package n7.glyphkaraoke.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

/**
 * A Glyph Matrix frame (625 values 0..4095) drawn as round dots on the disc, the way the matrix on the back of the phone looks:
 * unlit dots stay faintly visible. One bitmap reused for every frame: only the dots' brightness, one byte a pixel (the widget
 * tints it white), so each of the widget's 25 frames a second carries a quarter of what a colour picture would.
 */
class MatrixBitmap(private val cell: Int = 6) {
    private val size = cell * 25
    private val bitmap: Bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8)
    private val canvas = Canvas(bitmap)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun draw(values: IntArray): Bitmap {
        bitmap.eraseColor(Color.TRANSPARENT)
        val r = cell * 0.42f
        for (y in 0 until 25) for (x in 0 until 25) {
            if (!visible(x, y)) continue
            val v = values[y * 25 + x] / 4095f
            val a = (0.10f + 0.90f * v).coerceIn(0f, 1f)
            paint.color = Color.argb((a * 255).toInt(), 255, 255, 255)
            canvas.drawCircle(x * cell + cell / 2f, y * cell + cell / 2f, r, paint)
        }
        return bitmap
    }

    private companion object {
        val ROWS = intArrayOf(9, 7, 5, 4, 3, 2, 2, 1, 1, 0, 0, 0, 0, 0, 0, 0, 1, 1, 2, 2, 3, 4, 5, 7, 9)
        fun visible(x: Int, y: Int) = x >= ROWS[y] && x <= 24 - ROWS[y]
    }
}
