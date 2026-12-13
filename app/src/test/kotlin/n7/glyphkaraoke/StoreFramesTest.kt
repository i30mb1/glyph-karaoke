package n7.glyphkaraoke

import java.io.File
import n7.glyph.ui.matrix.MatrixCanvas
import n7.glyphkaraoke.game.Buf
import n7.glyphkaraoke.game.Inter
import n7.glyphkaraoke.game.inter
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.game.Pic
import n7.glyphkaraoke.game.pict
import n7.glyphkaraoke.game.LyricLine
import n7.glyphkaraoke.game.PlayerState
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Renders the pictures of the store listing and the launcher icon with the REAL engine and writes them to
 * `app/build/store/frames.json` (`{"name": [625 ints], ...}`), which the store kit (`n7-glyph-ui/store/render.py`) reads.
 * Also writes `frames.txt`, an ASCII dump of the same frames: if a picture is not recognisable there, it will not be on the phone.
 * The song is made up: store pictures never show real lyrics.
 */
class StoreFramesTest {

    private val track = TrackInfo("Sing Along", "Glyph", "", 60_000)
    private val lines = listOf(
        LyricLine(2000, 4000, "Звёзды сияют", listOf("Звёзды" to 2000L, "сияют" to 3000L)),
        LyricLine(5000, 6500, "Sing along", listOf("Sing" to 5000L, "along" to 5600L)),
        LyricLine(9000, 10000, "Моя любовь", listOf("Моя" to 9000L, "любовь" to 9400L)),
        LyricLine(13000, 14500, "Secret", listOf("Secret" to 13000L)),
    )

    /** The engine at [ms] into the made-up song. */
    private fun at(ms: Long): IntArray {
        val e = KaraokeEngine()
        e.sync(PlayerState(access = true, track = track, playing = true, positionMs = 0.0))
        e.setLyrics(track, Lyrics.Synced(lines, wordSync = true))
        var t = 0L
        while (t + 40 <= ms) { e.frame(40); t += 40 }
        return e.frame(ms - t)
    }

    private fun frames(): Map<String, IntArray> = linkedMapOf<String, IntArray>(
        // The icon and the toy preview: the note that breathes while nothing plays.
        "icon" to KaraokeEngine().run { sync(PlayerState(access = true, track = null, playing = false, positionMs = 0.0)); frame(1200) },
        // A long word on two lines: ЗВЕЗ / ДЫ.
        "two_lines" to at(2500),
        // English too: SING with notes above and below.
        "word" to at(5300),
        // The big heart after «любовь».
        "heart" to at(10900),
    ) + mapOf(Pic.STAR to 900.0, Pic.FIRE to 900.0, Pic.RAIN to 900.0, Pic.MONEY to 600.0, Pic.LIGHT to 900.0, Pic.MOON to 900.0).entries.associate { (p, t) ->
        // The accent pictures for the grid shot, each at the moment it looks most like itself (the coin shows its $ at 600 ms).
        p.name.lowercase() to Buf().also { pict(p, it, t, 1700.0) }.a.map { v -> Math.round(v * MatrixCanvas.MAX) }.toIntArray()
    } + mapOf(
        // The pause animations for the "to the beat" shot, each just after a beat: the cow halfway up the beam, a rocket bursting.
        Inter.UFO to 3.4, Inter.FLAME to 4.05, Inter.FIREWORKS to 5.3, Inter.EQ to 6.05, Inter.VINYL to 2.0, Inter.RIPPLE to 3.3,
    ).entries.associate { (k, beat) ->
        "scene_" + k.name.lowercase() to Buf().also { inter(k, it, 3000.0, 8000.0, beat) }.a.map { v -> Math.round(v * MatrixCanvas.MAX) }.toIntArray()
    } + linkedMapOf(
        // A word too long for the big font, whole in the small one.
        "small" to at(13260),
    )

    @Test
    fun `writes the store frames`() {
        val frames = frames()
        val dir = File(moduleDir(), "build/store").apply { mkdirs() }
        val json = frames.entries.joinToString(",\n", "{\n", "\n}\n") { (name, frame) ->
            "  \"$name\": [${frame.joinToString(",")}]"
        }
        File(dir, "frames.json").writeText(json)
        File(dir, "frames.txt").writeText(frames.entries.joinToString("\n") { (name, frame) -> "$name\n${ascii(frame)}" })
        print(File(dir, "frames.txt").readText())

        for ((name, frame) in frames) {
            assertEquals(name, 625, frame.size)
            assertTrue("$name is empty", frame.any { it > 0 })
            assertTrue("$name out of range", frame.all { it in 0..MatrixCanvas.MAX })
        }
    }

    /** The app module: Gradle runs unit tests in it, an IDE may run them from the project root. */
    private fun moduleDir(): File {
        val here = File(System.getProperty("user.dir") ?: ".")
        return if (File(here, "src/main/AndroidManifest.xml").exists()) here else File(here, "app")
    }

    /** `#` above 60% brightness, `+` above 25%, `.` dimmer but lit, space off. */
    private fun ascii(frame: IntArray): String = buildString {
        for (y in 0 until MatrixCanvas.SIZE) {
            for (x in 0 until MatrixCanvas.SIZE) {
                val v = frame[y * MatrixCanvas.SIZE + x]
                append(
                    when {
                        v > MatrixCanvas.MAX * 0.6 -> '#'
                        v > MatrixCanvas.MAX * 0.25 -> '+'
                        v > 0 -> '.'
                        else -> ' '
                    },
                )
            }
            append('\n')
        }
    }
}
