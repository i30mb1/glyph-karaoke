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
}
