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

    /** Runs [ms] in frames of 16 ms; returns the biggest step of the count in one frame. */
    private fun KaraokeEngine.run(ms: Int): Double {
        var most = 0.0
        repeat(ms / 16) { val a = animBeat()!!.count; frame(16); most = maxOf(most, animBeat()!!.count - a) }
        return most
    }

    @Test
    fun `a hit is caught up with smoothly, not jumped to`() {
        val e = playing()
        e.run(800)
        // heard at 0.6 of a beat: the count runs faster till the beat is on the hit, never more than twice the pace a frame
        val at = e.animBeat()!!.count
        val ph = at - floor(at)
        e.kick(0.0, 500.0)
        val most = e.run(400)
        assertTrue("step $most", most <= 2 * 16 / 500.0 + 1e-9)
        val b = e.beatNow()!!
        // 400 ms after the hit: 0.8 of a beat past it
        val want = (if (ph > 0.5) floor(at) + 1 else floor(at)) + 0.8
        assertEquals(want, b.count, 0.03)
    }

    @Test
    fun `the count runs on with no beat heard, so a pause never jumps when one is found`() {
        val e = playing()
        assertNull(e.beatNow())
        val a = e.animBeat()!!.count
        e.run(1000)
        assertEquals(a + 2, e.animBeat()!!.count, 0.05)
        e.kick(0.0, 500.0)
        val most = e.run(500)
        assertTrue("step $most", most <= 2 * 16 / 500.0 + 1e-9)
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
