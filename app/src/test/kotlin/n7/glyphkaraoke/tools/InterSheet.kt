package n7.glyphkaraoke.tools

import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import n7.glyphkaraoke.game.Buf
import n7.glyphkaraoke.game.Grid
import n7.glyphkaraoke.game.INTER_LOOKS
import n7.glyphkaraoke.game.Inter
import n7.glyphkaraoke.game.inter
import org.junit.Test

/**
 * Contact sheets of the pause animations: one PNG per animation and look, frames side by side as the round matrix shows
 * them, to judge a look at a glance (the atlas plays them; a sheet shows a beat's worth of frames at once).
 *
 * `SHEET=1 ./gradlew.bat :app:testDebugUnitTest --tests n7.glyphkaraoke.tools.InterSheet --rerun -q` writes `app/build/sheets/`.
 * Options (environment): `SHEET_DIR` another folder; `SHEET_ONLY=UFO,EQ2` only these (a name alone takes all its looks);
 * `SHEET_FRAMES` (16), `SHEET_STEP` ms between frames (125: four frames a beat at 120 BPM), `SHEET_START` ms into the
 * pause (1000), `SHEET_DUR` the pause (8000). Without `SHEET` or `SHEET_DIR` the test does nothing.
 */
class InterSheet {
    @Test
    fun sheets() {
        val dir = System.getenv("SHEET_DIR")?.let(::File) ?: if (System.getenv("SHEET") != null) File("build/sheets") else return
        dir.mkdirs()
        val only = System.getenv("SHEET_ONLY")?.split(',')?.map { it.trim().uppercase() }?.toSet()
        val frames = System.getenv("SHEET_FRAMES")?.toInt() ?: 16
        val step = System.getenv("SHEET_STEP")?.toDouble() ?: 125.0
        val start = System.getenv("SHEET_START")?.toDouble() ?: 1000.0
        val dur = System.getenv("SHEET_DUR")?.toDouble() ?: 8000.0
        val c = 6
        val fw = 25 * c + 6
        val perRow = (frames + 1) / 2
        for (k in Inter.entries) for (look in 0 until (INTER_LOOKS[k] ?: 1)) {
            val name = if (look == 0) k.name else "${k.name}$look"
            if (only != null && name !in only && k.name !in only) continue
            val img = BufferedImage(fw * perRow, fw * ((frames + perRow - 1) / perRow), BufferedImage.TYPE_INT_RGB)
            val g = img.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.color = Color(14, 14, 14)
            g.fillRect(0, 0, img.width, img.height)
            for (i in 0 until frames) {
                val t = start + i * step
                val b = Buf()
                inter(k, b, t, dur, t / 500, look)
                val ox = (i % perRow) * fw
                val oy = (i / perRow) * fw
                for (y in 0 until 25) for (x in 0 until 25) {
                    if (!Grid.VIS[y * 25 + x]) continue
                    val v = b.a[y * 25 + x]
                    val l = (30 + v * 225).toInt().coerceIn(0, 255)
                    g.color = if (v > 0) Color(l, l, l) else Color(32, 32, 32)
                    g.fillOval(ox + x * c, oy + y * c, c - 1, c - 1)
                }
            }
            ImageIO.write(img, "png", File(dir, "$name.png"))
        }
    }
}
