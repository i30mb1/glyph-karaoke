package n7.glyphkaraoke.beat

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BandMeterTest {
    private val rate = 44_100.0
    private val n = 512

    /** Magnitudes of a tone at [hz] (a narrow peak) over a faint floor. */
    private fun tone(hz: Double, floor: Float = 0.001f): FloatArray {
        val bin = hz / (rate / 2 / n)
        return FloatArray(n) { i -> if (abs(i - bin) < 1.5) 0.8f else floor }
    }

    private fun band(hz: Double) = BandMeter.EDGES.indexOfLast { it <= hz }

    @Test fun `a bass tone fills the bass bar and leaves the treble low`() {
        val m = BandMeter()
        var out = FloatArray(0)
        repeat(50) { out = m.feed(tone(60.0), rate, 20.0) }
        assertEquals(0, band(60.0))
        assertTrue("bass ${out[0]}", out[0] > 0.85f)
        for (b in 3 until BandMeter.BANDS) assertTrue("band $b ${out[b]}", out[b] < 0.2f)
    }

    @Test fun `bars sink slowly and caps fall slower still`() {
        val m = BandMeter()
        repeat(50) { m.feed(tone(1500.0), rate, 20.0) }
        val b = band(1500.0)
        var out = m.feed(FloatArray(n), rate, 20.0)
        assertTrue("one frame after: ${out[b]}", out[b] > 0.75f)
        repeat(10) { out = m.feed(FloatArray(n), rate, 20.0) }
        assertTrue("bar ${out[b]} under cap ${out[BandMeter.BANDS + b]}", out[b] < out[BandMeter.BANDS + b])
        repeat(100) { out = m.feed(FloatArray(n), rate, 20.0) }
        assertTrue(out.all { it == 0f })
    }

    @Test fun `a beat makes the bass bar bounce`() {
        val m = BandMeter()
        val heights = (0 until 200).map { k ->
            val ph = (k * 20 % 500) / 500.0
            val kick = (sin(PI * (1 - ph)).let { if (ph < 0.15) 1.0 else 0.05 }).toFloat()
            m.feed(FloatArray(n) { i -> if (i in 1..3) kick else 0.01f }, rate, 20.0)[0]
        }.drop(50)
        assertTrue("bass ranges ${heights.min()}..${heights.max()}", heights.max() > 0.85f && heights.min() < 0.4f)
    }
}
