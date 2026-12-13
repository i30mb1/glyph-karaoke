package n7.glyphkaraoke.game

import org.junit.Assert.assertTrue
import org.junit.Test

/** The owner saw the matrix go dark between lines: while a song plays something is always lit. A made-up song, no real lyrics. */
class NoDarkTest {
    private fun line(s: Long, e: Long, vararg w: String): LyricLine {
        val step = (e - s) / w.size
        return LyricLine(s, e, w.joinToString(" "), w.mapIndexed { i, x -> x to s + i * step })
    }

    // gaps between lines of 0.3, 0.8, 1.5, 2.9, 3.5, 5 and 20 s; an accent word (a picture), a chorus line (a flash)
    private val song = SongSource("Made Up", "Nobody", 70_000, listOf(
        line(1_000, 3_000, "раз", "два", "три"),
        line(3_300, 5_000, "мы", "идём"),
        line(5_800, 7_000, "домой", "сердце"),
        line(8_500, 10_000, "ла", "ла"),
        line(12_900, 14_000, "ла", "ла"),
        line(17_500, 19_000, "снег", "идёт"),
        line(24_000, 26_000, "тише", "тише"),
        line(46_000, 48_000, "конец", "песни"),
    ))

    @Test
    fun `nothing goes dark while the song plays`() {
        for (opt in listOf(SongOptions(), SongOptions(fx = false), SongOptions(scenes = true, supporter = true), SongOptions(noInterlude = true))) {
            for (beat in listOf(null, BeatGrid(470.0, 30.0))) {
                val s = Song.build(song, opt)
                var dark = 0.0
                var t = 300.0
                while (t < 69_000) {
                    val lit = s.frameAt(t, beat?.at(t)).count { it > 0.15f }
                    dark = if (lit < 4) dark + 20 else 0.0
                    assertTrue("dark for ${dark.toInt()} ms at ${t.toInt()} with $opt, beat $beat", dark <= 120)
                    t += 20
                }
            }
        }
    }
}
