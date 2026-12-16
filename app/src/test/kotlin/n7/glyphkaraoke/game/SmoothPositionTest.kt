package n7.glyphkaraoke.game

import kotlin.math.abs
import n7.glyphkaraoke.lyrics.TrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The song runs evenly while the player reports its position between the frames (owner, 16.12.2026: "it all lags a bit"). */
class SmoothPositionTest {
    private val track = TrackInfo("Song", "Band", "", 60_000)
    private fun at(ms: Double) = PlayerState(access = true, track = track, playing = true, positionMs = ms)

    @Test fun `a report between two frames does not jolt the song`() {
        val e = KaraokeEngine(SongOptions(), onToggle = {})
        e.sync(at(1000.0))
        var real = 1000.0
        var last = e.position
        for (n in 1..200) {
            // once a second the player's own position, somewhere between two frames
            if (n % 25 == 0) e.sync(at(real + (n * 7) % 40))
            real += 40
            e.frame(40)
            assertTrue("a step of ${e.position - last} ms at frame $n", abs(e.position - last - 40) < 5)
            assertTrue("${e.position - real} ms off at frame $n", abs(e.position - real) < 45)
            last = e.position
        }
    }

    @Test fun `a seek is taken at once`() {
        val e = KaraokeEngine(SongOptions(), onToggle = {})
        e.sync(at(1000.0))
        e.sync(at(30_000.0))
        assertEquals(30_000.0, e.position, 0.0)
    }

    @Test fun `a drift is made up for`() {
        val e = KaraokeEngine(SongOptions(), onToggle = {})
        e.sync(at(1000.0))
        e.sync(at(1300.0))
        repeat(75) { e.frame(40) }
        assertEquals(1300.0 + 75 * 40, e.position, 5.0)
    }

    /** Plays 60 s of a song without word times, a hit every [period] ms at that moment; returns how often the song was built. */
    private fun builds(period: (Int) -> Double): Int {
        var n = 0
        val e = KaraokeEngine(SongOptions(), onToggle = {}, build = { job, done -> n++; done(job()) })
        e.sync(at(0.0))
        e.setLyrics(track, n7.glyphkaraoke.lyrics.Lyrics.Synced((0 until 14).map { LyricLine(it * 4000L, null, "Слово за слово идёт рекой") }, wordSync = false))
        var hit = 0.0
        for (f in 0 until 1500) {
            val now = f * 40.0
            if (now >= hit) { e.kick(0.0, period(f)); hit += period(f) }
            e.frame(40)
        }
        return n
    }

    @Test fun `a tempo that wanders does not build the song again and again`() {
        val swings = doubleArrayOf(400.0, 460.0, 520.0, 560.0, 480.0)
        val n = builds { f -> swings[f / 50 % swings.size] } // another tempo every 2 s
        assertTrue("built $n times in a minute", n <= 2)
    }

    @Test fun `a steady beat still carries the words`() {
        val n = builds { 500.0 }
        assertTrue("built $n times", n in 2..4)
    }

    @Test fun `a word stands still while it is sung`() {
        // five plain lines, one for each way of the groove
        val s = Song.build(SongSource("Song", "Band", 14_000, (0..4).map { LyricLine(it * 2000L, it * 2000L + 1900, "река течёт домой") }), SongOptions())
        for (w in s.items) {
            val tops = (w.s + 200 until w.e step 20).map { t ->
                val text = Buf().also { drawItem(s, w, t.toDouble(), it, Buf()) }.a
                text.indices.first { text[it] > 0.3f } / Grid.N
            }.toSet()
            assertTrue("${w.text} in line ${w.line} hops between rows $tops", tops.size <= 1)
        }
    }
}
