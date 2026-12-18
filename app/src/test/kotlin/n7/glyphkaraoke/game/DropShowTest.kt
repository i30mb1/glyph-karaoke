package n7.glyphkaraoke.game

import kotlin.math.abs
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The drop in the engine: it bursts over a pause, only goes round the rim of a word, and is taken back when it was none. */
class DropShowTest {

    private val track = TrackInfo("Song", "Band", "", 120_000)
    private val words = listOf(LyricLine(20_000, 24_000, "one two", listOf("one" to 20_000L, "two" to 22_000L)))

    private fun at(ms: Double, lines: List<LyricLine> = words) = KaraokeEngine(SongOptions(scenes = true, noTitle = true)).also {
        it.sync(PlayerState(access = true, track = track, playing = true, positionMs = ms))
        it.setLyrics(track, if (lines.isEmpty()) Lyrics.NotFound else Lyrics.Synced(lines, wordSync = true))
        repeat(12) { _ -> it.frame(40) }
    }

    private fun far(a: IntArray, b: IntArray) = a.indices.sumOf { abs(a[it] - b[it]).toLong() } / 4095.0

    @Test
    fun `a drop in a pause takes the matrix and gives it back before the words`() {
        val e = at(12_000.0); val plain = at(12_000.0)
        e.drums(0.0, clap = false, drop = true, off = false, breakMs = 0.0)
        var most = 0.0
        repeat(25) { most = maxOf(most, far(e.frame(40), plain.frame(40))) }
        assertTrue("$most", most > 100)
        repeat(110) { e.frame(40); plain.frame(40) } // past five seconds
        assertTrue(far(e.frame(40), plain.frame(40)) < 1)
    }

    @Test
    fun `over a word only the rim answers`() {
        val e = at(20_100.0); val plain = at(20_100.0)
        e.drums(0.0, clap = false, drop = true, off = false, breakMs = 0.0)
        var rim = 0
        repeat(10) {
            val a = e.frame(40); val b = plain.frame(40)
            for (y in 9..15) for (x in 7..17) assertTrue("the word changed at $x,$y", a[y * 25 + x] == b[y * 25 + x])
            if (Grid.RIM.count { c -> a[c.y * 25 + c.x] > b[c.y * 25 + c.x] } > 30) rim++
        }
        assertTrue("$rim", rim >= 5)
    }

    @Test
    fun `a drop taken back is gone in a quarter of a second`() {
        val e = at(12_000.0); val plain = at(12_000.0)
        e.drums(0.0, clap = false, drop = true, off = false, breakMs = 0.0)
        repeat(20) { e.frame(40); plain.frame(40) }
        e.drums(0.0, clap = false, drop = false, off = true, breakMs = 0.0)
        repeat(8) { e.frame(40); plain.frame(40) }
        assertArrayEquals(plain.frame(40), e.frame(40))
    }

    @Test
    fun `a break draws the pause together smoothly, never to the dark`() {
        val e = at(30_000.0, emptyList())
        var prev = e.frame(40)
        var edge = 0.0
        for (k in 0 until 200) {
            e.drums(0.0, clap = false, drop = false, off = false, breakMs = 3000.0 + k * 40)
            val f = e.frame(40)
            assertTrue("dark at $k", f.sum() > 4095)
            if (k > 150) edge = maxOf(edge, f.indices.filter { kotlin.math.hypot(it % 25 - 12.0, it / 25 - 12.0) > 9 }.sumOf { f[it] } / 4095.0)
            prev = f
        }
        assertTrue("the rim is empty before the drop: $edge", edge < 1)
        assertTrue(prev.isNotEmpty())
    }

    @Test
    fun `every drop is bright, fills the disc and never blinks out`() {
        for (k in Drop.entries) for (ms in 0..4000 step 40) {
            val b = Buf()
            drop(k, b, ms.toDouble(), ms / 480.0, (ms % 960).toDouble(), ms / 960)
            assertTrue("$k is thin at $ms", b.a.count { it > 0.15f } > 90)
            assertTrue("$k is dim at $ms", b.a.count { it > 0.7f } > 12)
        }
    }
}
