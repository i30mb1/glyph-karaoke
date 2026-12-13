package n7.glyphkaraoke.game

import kotlin.math.floor
import kotlin.random.Random
import n7.glyphkaraoke.lyrics.TrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineBeatTest {

    private fun playing() = KaraokeEngine().also {
        it.sync(PlayerState(access = true, track = TrackInfo("Песня", "Никто", "", 200_000), playing = true, positionMs = 1000.0))
    }

    @Test
    fun `each hit is one more beat, and the count never runs back`() {
        val e = playing()
        val r = Random(3)
        var clock = 0L
        var nextHit = 100.0
        var hits = 0
        var lastWhole = Double.NEGATIVE_INFINITY
        var lastCount = Double.NEGATIVE_INFINITY
        while (clock < 20_000) {
            if (clock >= nextHit) {
                // heard a little early or late, now and then one missed
                if (r.nextDouble() > 0.1) { e.kick(r.nextDouble() * 60 - 30, 480.0); hits++ }
                nextHit += 480
            }
            e.frame(16); clock += 16
            val b = e.beatNow() ?: continue
            assertTrue("whole beats back at $clock", floor(b.count) >= lastWhole)
            lastWhole = floor(b.count)
            lastCount = b.count
        }
        // missed hits are filled in by running on: about one beat per 480 ms in all
        assertEquals(20_000 / 480.0, lastCount, 3.0)
        assertTrue(hits > 30)
    }

    @Test
    fun `a hit lands when its sound is heard, not before`() {
        val e = playing()
        e.kick(0.0, 500.0)
        e.frame(16)
        val start = e.beatNow()!!.count
        e.frame(200) // 0.4 of a beat: the next hit, 100 ms ahead, has not landed yet
        e.kick(100.0, 500.0)
        e.frame(50)
        assertEquals(start + 0.5, e.beatNow()!!.count, 0.05)
        e.frame(60)
        // late in the beat: on to the next one
        assertEquals(floor(start) + 1, floor(e.beatNow()!!.count), 0.0)
        assertTrue(e.beatNow()!!.phase < 0.05)
        // early in the beat: back to its start, the same beat
        e.frame(100)
        e.kick(0.0, 500.0)
        e.frame(16)
        assertEquals(floor(start) + 1, floor(e.beatNow()!!.count), 0.0)
        assertTrue(e.beatNow()!!.phase < 0.05)
    }

    @Test
    fun `no hits for a while, no beat`() {
        val e = playing()
        assertNull(e.beatNow())
        e.kick(0.0, 500.0)
        e.frame(16)
        assertNotNull(e.beatNow())
        repeat(150) { e.frame(16) }
        assertNotNull(e.beatNow())
        repeat(20) { e.frame(16) }
        assertNull(e.beatNow())
    }
}
