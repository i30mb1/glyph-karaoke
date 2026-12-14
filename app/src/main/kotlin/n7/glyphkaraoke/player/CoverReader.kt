package n7.glyphkaraoke.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import n7.glyphkaraoke.game.Cover

/** The player's album art made into a [Cover] for the matrix. Off the main thread: it reads every pixel. */
object CoverReader {

    /** Pictures bigger than this across are scaled down first: the matrix shows 25 cells, 300 is plenty to average from. */
    private const val MAX_SIDE = 300

    fun read(context: Context, art: Art): Cover? {
        val bitmap = art.bitmap ?: art.uri?.let { load(context, it) } ?: return null
        return try {
            var b = bitmap
            if (b.config == Bitmap.Config.HARDWARE) b = b.copy(Bitmap.Config.ARGB_8888, false) ?: return null
            val side = minOf(b.width, b.height)
            if (side > MAX_SIDE) {
                val k = MAX_SIDE.toDouble() / side
                b = Bitmap.createScaledBitmap(b, (b.width * k).toInt().coerceAtLeast(1), (b.height * k).toInt().coerceAtLeast(1), true)
            }
            val px = IntArray(b.width * b.height)
            b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
            Cover.fromArgb(b.width, b.height, px)
        } catch (_: Exception) {
            null
        }
    }

    /** A picture the player shares by address (`content:`); null when it is not ours to read. */
    private fun load(context: Context, uri: String): Bitmap? = try {
        val u = Uri.parse(uri)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (minOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        context.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    } catch (_: Exception) {
        null
    }
}
