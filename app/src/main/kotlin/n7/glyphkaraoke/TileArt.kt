package n7.glyphkaraoke

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import java.util.concurrent.ConcurrentHashMap
import n7.glyph.ui.matrix.GlyphMatrixSpec
import n7.glyph.ui.theme.N7Colors
import n7.glyphkaraoke.game.Pic
import n7.glyphkaraoke.game.PicTiles

/**
 * The still pictures of the collection, drawn once into small bitmaps off the main thread and kept for the life of the app
 * (owner, 15.12.2026: the tiles stuttered while scrolling). A tile coming into view used to pick its still out of a dozen
 * frames of the animation and draw the matrix's 480 unlit LEDs again, on the main thread, for every row scrolled in; now it
 * only shows a ready bitmap. Drawn like [n7.glyph.ui.components.GlyphMatrix] without lens and glow.
 */
object TileArt {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    /** Look [look] of [pic] when found, else its silhouette ([found] false), [px] across; null until [draw] made it. */
    fun cached(pic: Pic, look: Int, found: Boolean, px: Int): ImageBitmap? = cache[key(pic, look, found, px)]

    /** The same, drawn now if it is not yet: off the main thread. */
    fun draw(pic: Pic, look: Int, found: Boolean, px: Int): ImageBitmap = cache.getOrPut(key(pic, look, found, px)) {
        render(if (found) PicTiles.still(pic, look) else PicTiles.silhouette(pic), px)
    }

    private fun key(pic: Pic, look: Int, found: Boolean, px: Int) = "${pic.name}|${if (found) look else -1}|$px"

    private val ramp: IntArray by lazy { IntArray(RAMP + 1) { lerp(N7Colors.LedOff, N7Colors.LedOn, it / RAMP.toFloat()).toArgb() } }

    private fun render(frame: FloatArray, px: Int): ImageBitmap {
        val size = px.coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val unit = size / 25f
        val r = 0.38f * unit
        for (y in 0 until GlyphMatrixSpec.SIZE) for (x in GlyphMatrixSpec.rowRange(y)) {
            val v = frame[y * GlyphMatrixSpec.SIZE + x]
            // as on the tiles before: a lit LED is never dimmer than 0.12, so a faint cell still reads as lit
            paint.color = if (v > 0f) ramp[(v.coerceIn(0.12f, 1f) * RAMP + 0.5f).toInt()] else ramp[0]
            canvas.drawCircle((x + 0.5f) * unit, (y + 0.5f) * unit, r, paint)
        }
        return bmp.asImageBitmap()
    }

    private const val RAMP = 255
}
