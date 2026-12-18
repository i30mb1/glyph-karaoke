package n7.glyphkaraoke.tools

import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import n7.glyphkaraoke.game.Buf
import n7.glyphkaraoke.game.Drop
import n7.glyphkaraoke.game.Finale
import n7.glyphkaraoke.game.LyricLine
import n7.glyphkaraoke.game.Song
import n7.glyphkaraoke.game.SongOptions
import n7.glyphkaraoke.game.SongSource
import n7.glyphkaraoke.game.drop
import n7.glyphkaraoke.game.frameAt
import n7.glyphkaraoke.game.Grid
import n7.glyphkaraoke.game.INTER_LOOKS
import n7.glyphkaraoke.game.Inter
import n7.glyphkaraoke.game.Ink
import n7.glyphkaraoke.game.Manner
import n7.glyphkaraoke.game.PIC_LOOKS
import n7.glyphkaraoke.game.Pic
import n7.glyphkaraoke.game.deco
import n7.glyphkaraoke.game.finale
import n7.glyphkaraoke.game.inter
import n7.glyphkaraoke.game.pict
import org.junit.Test

/**
 * Contact sheets of the pause animations and of the big pictures shown after a line: one PNG per animation (picture) and look, frames side by side as the round matrix shows
 * them, to judge a look at a glance (the atlas plays them; a sheet shows a beat's worth of frames at once).
 *
 * `SHEET=1 ./gradlew.bat :app:testDebugUnitTest --tests n7.glyphkaraoke.tools.InterSheet --rerun -q` writes `app/build/sheets/`.
 * Options (environment): `SHEET_DIR` another folder; `SHEET_ONLY=UFO,EQ2` only these (a name alone takes all its looks);
 * `SHEET_FRAMES` (16), `SHEET_STEP` ms between frames (125: four frames a beat at 120 BPM), `SHEET_START` ms into the
 * pause (1000), `SHEET_DUR` the pause (8000). `SHEET_PICS=1`: the big pictures instead (`pic_HEART.png`, ...; from 0 ms
 * through 1700 ms, the longest they show, unless SHEET_START / SHEET_DUR say otherwise). `SHEET_FINALES=1`: the supporters'
 * song finales the same way (`fin_CURTAIN.png`, ...). `SHEET_DECOS=1`: the small pictures round a word (`deco_HEART.png`, ...).
 * `SHEET_MANNER=NEON`: the big pictures in that [Manner], whether it fits them or not.
 * `SHEET_DROPS=1`: what bursts out on a drop (`drop_HORNS.png`, ...), a clap on every second beat. `SHEET_WORD=word`: that word held for
 * SHEET_DUR (`WORD.png`).
 * `SHEET_COLOR=1`: in the colours of the widgets and the screen ([n7.glyphkaraoke.game.Ink]). Without `SHEET` or `SHEET_DIR` the
 * test does nothing.
 */
class InterSheet {
    private fun heldWord(w: String, ms: Double) =
        Song.build(SongSource("", "", ms.toLong() + 3000, listOf(LyricLine(0, ms.toLong(), w, listOf(w to 0L)))), SongOptions(noTitle = true, noInterlude = true))

    @Test
    fun sheets() {
        val dir = System.getenv("SHEET_DIR")?.let(::File) ?: if (System.getenv("SHEET") != null) File("build/sheets") else return
        dir.mkdirs()
        val only = System.getenv("SHEET_ONLY")?.split(',')?.map { it.trim().uppercase() }?.toSet()
        val frames = System.getenv("SHEET_FRAMES")?.toInt() ?: 16
        val fins = System.getenv("SHEET_FINALES") != null
        val drops = System.getenv("SHEET_DROPS") != null
        val word = System.getenv("SHEET_WORD")
        val decos = System.getenv("SHEET_DECOS") != null
        val pics = fins || decos || drops || word != null || System.getenv("SHEET_PICS") != null
        val color = System.getenv("SHEET_COLOR") != null
        val manner = System.getenv("SHEET_MANNER")?.let { Manner.valueOf(it) }
        val dur = System.getenv("SHEET_DUR")?.toDouble() ?: if (pics) 1700.0 else 8000.0
        val start = System.getenv("SHEET_START")?.toDouble() ?: if (pics) 0.0 else 1000.0
        val stepMs = System.getenv("SHEET_STEP")?.toDouble() ?: if (pics) dur / frames else 125.0
        val c = 6
        val fw = 25 * c + 6
        val perRow = (frames + 1) / 2
        val jobs: List<Triple<String, String, (Buf, Double) -> Unit>> =
            if (fins) Finale.entries.map { k -> Triple(k.name, k.name, { b: Buf, t: Double -> finale(k, b, t, dur) }) }
            else if (drops) Drop.entries.map { k -> Triple(k.name, k.name, { b: Buf, t: Double -> drop(k, b, t, t / 500, if (t < 500) 1e9 else (t - 500) % 1000, ((t - 500) / 1000).toInt()) }) }
            else if (word != null) listOf(Triple("WORD", "WORD", { b: Buf, t: Double -> heldWord(word, dur).frameAt(t).copyInto(b.a); Unit }))
            else if (pics) Pic.entries.flatMap { p -> (0 until (PIC_LOOKS[p] ?: 1)).map { v -> Triple(p.name, if (v == 0) p.name else "${p.name}$v", { b: Buf, t: Double -> if (decos) deco(p, b, t, v) else if (manner == null) pict(p, b, t, dur, v) else manner.draw(Buf().also { pict(p, it, t, dur, v) }, b, t, dur, Ink.of(p, v)) }) } }
            else Inter.entries.flatMap { k -> (0 until (INTER_LOOKS[k] ?: 1)).map { v -> Triple(k.name, if (v == 0) k.name else "${k.name}$v", { b: Buf, t: Double -> inter(k, b, t, dur, t / 500, v) }) } }
        for ((base, name, draw) in jobs) {
            if (only != null && name !in only && base !in only) continue
            val img = BufferedImage(fw * perRow, fw * ((frames + perRow - 1) / perRow), BufferedImage.TYPE_INT_RGB)
            val g = img.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.color = Color(14, 14, 14)
            g.fillRect(0, 0, img.width, img.height)
            for (i in 0 until frames) {
                val t = start + i * stepMs
                val b = Buf()
                draw(b, t)
                val ox = (i % perRow) * fw
                val oy = (i / perRow) * fw
                for (y in 0 until 25) for (x in 0 until 25) {
                    if (!Grid.VIS[y * 25 + x]) continue
                    val v = b.a[y * 25 + x]
                    val rgb = if (color) b.c[y * 25 + x] else 0xFFFFFF
                    fun ch(s: Int) = (30 + v * ((rgb shr s and 0xff) - 30)).toInt().coerceIn(0, 255)
                    g.color = if (v > 0) Color(ch(16), ch(8), ch(0)) else Color(32, 32, 32)
                    g.fillOval(ox + x * c, oy + y * c, c - 1, c - 1)
                }
            }
            ImageIO.write(img, "png", File(dir, (if (fins) "fin_" else if (drops) "drop_" else if (word != null) "" else if (decos) "deco_" else if (pics) "pic_" else "") + "$name.png"))
        }
    }
}
