package n7.glyphkaraoke.clip

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import n7.glyphkaraoke.game.Grid

/** What stays still in a clip: black, the name of the app, the dots that are off, the song and who sings it. */
internal object ClipArt {

    fun background(context: Context, l: ClipLayout, title: String, artist: String): Bitmap {
        val bitmap = Bitmap.createBitmap(l.w, l.h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        c.drawColor(Color.BLACK)
        val off = (255 * ClipLayout.OFF).toInt()
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(off, off, off) }
        for (i in 0 until 625) if (Grid.VIS[i]) {
            c.drawCircle(l.left + (i % 25 + 0.5f) * l.unit, l.top + (i / 25 + 0.5f) * l.unit, l.dot / 2, dot)
        }
        val side = l.w * 0.11f
        val width = (l.w - 2 * side).toInt()
        fun text(s: String, y: Float, size: Float, color: Int, font: Int, weight: Int, lines: Int): Float {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                textSize = l.w * size
                typeface = runCatching { ResourcesCompat.getFont(context, font) }.getOrNull() ?: Typeface.DEFAULT
                fontVariationSettings = "'wght' $weight"
            }
            val box = StaticLayout.Builder.obtain(s, 0, s.length, paint, width).setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END).setIncludePad(false).build()
            c.save()
            c.translate(side, y)
            box.draw(c)
            c.restore()
            return y + box.height
        }
        text("GLYPH KARAOKE", l.w * 0.165f, 0.040f, Color.rgb(0x9A, 0x9A, 0x9A), n7.glyph.ui.R.font.doto, 900, 1)
        val under = text(title, l.bottom + l.w * 0.07f, 0.060f, Color.WHITE, n7.glyph.ui.R.font.geist, 600, 2)
        if (artist.isNotBlank()) text(artist, under + l.w * 0.015f, 0.042f, Color.rgb(0x9A, 0x9A, 0x9A), n7.glyph.ui.R.font.geist, 400, 1)
        return bitmap
    }
}
