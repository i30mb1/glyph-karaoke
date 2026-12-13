package n7.glyphkaraoke.beat

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BeatTrackerTest {

    /** A drum loop: kick on every beat, snare on 2 and 4, hi-hats on eighths, some noise; 48 kHz mono. */
    private fun song(bpm: Double, seconds: Double, seed: Int): FloatArray {
        val sr = 48_000
        val out = FloatArray((seconds * sr).toInt())
        val r = Random(seed)
        val beat = 60.0 / bpm
        val first = 0.137
        var k = 0
        while (first + k * beat / 2 < seconds) {
            val t0 = first + k * beat / 2
            val i0 = (t0 * sr).toInt()
            val onBeat = k % 2 == 0
            for (i in 0 until sr / 4) {
                val idx = i0 + i
                if (idx >= out.size) break
                val tt = i.toDouble() / sr
                var v = 0.0
                if (onBeat) v += 0.9 * sin(2 * PI * (55 + 60 * exp(-tt * 30)) * tt) * exp(-tt * 12) // kick
                if (onBeat && (k / 2) % 2 == 1) v += 0.4 * (r.nextDouble() * 2 - 1) * exp(-tt * 25) // snare
                v += 0.15 * (r.nextDouble() * 2 - 1) * exp(-tt * 80) // hat
                out[idx] += v.toFloat()
            }
            k++
        }
        // a pad underneath so it is not silence between hits
        for (i in out.indices) out[i] += (0.1 * sin(2 * PI * 220 * i / sr) + 0.02 * (r.nextDouble() * 2 - 1)).toFloat()
        return out
    }

    /** Like the Visualizer on the Phone (3): 1024-sample captures about 21 times a second, now and then one missing. */
    private fun track(audio: FloatArray, seed: Int): Pair<BeatTracker, Double> {
        val sr = 48_000.0
        val det = OnsetDetector()
        val tr = BeatTracker()
        val r = Random(seed)
        var t = 0.0
        while (true) {
            t += 50.0 + r.nextDouble() * 4 // 19 a second, as measured on the emulator
            if (r.nextDouble() < 0.05) continue
            val end = (t / 1000 * sr).toInt()
            if (end >= audio.size) break
            val frame = audio.copyOfRange(end - 1024, end)
            tr.add(t, det.process(fftMagnitudes(frame), sr))
        }
        return tr to t
    }

    @Test
    fun `finds tempo and phase of drum loops at 20 captures a second`() {
        for ((i, bpm) in listOf(92.0, 104.0, 120.0, 128.0, 140.0, 150.0, 171.0).withIndex()) {
            val (tr, end) = track(song(bpm, 20.0, i), i)
            println("bpm $bpm: score ${tr.lastScore} at ${tr.lastBpm}")
            val b = assertNotNullBeat(tr.beat, bpm)
            assertEquals("bpm for $bpm", bpm, b.bpm, bpm * 0.02)
            // the beat falls on the kicks, give or take one capture
            val period = 60_000 / bpm
            val kicks = 137.0
            val off = ((b.anchorMs - kicks) % period + period) % period
            val err = minOf(off, period - off)
            assertTrue("phase for $bpm off by $err ms", err < 60)
            assertTrue(end > 0)
            println("bpm $bpm -> ${b.bpm} conf ${b.confidence} phase err $err")
        }
    }

    private fun assertNotNullBeat(b: Beat?, bpm: Double): Beat { assertNotNull("no beat at $bpm", b); return b!! }

    @Test
    fun `no beat in noise or silence`() {
        for (seed in 0 until 6) {
            val r = Random(seed)
            // white noise, and noise swelling slowly like a pad
            val noise = FloatArray(48_000 * 12) { (0.3 * (r.nextDouble() * 2 - 1) * (1 + 0.5 * sin(it / 48_000.0 * 1.3))).toFloat() }
            val nb = track(noise, seed).first
            println("noise $seed -> ${nb.beat} score ${nb.lastScore} at ${nb.lastBpm}")
            assertNull(nb.beat)
        }
        assertNull(track(FloatArray(48_000 * 12), 2).first.beat)
    }

    @Test
    fun `fft puts a tone in its bin`() {
        val n = 1024
        val m = fftMagnitudes(FloatArray(n) { sin(2 * PI * 48 * it / n).toFloat() })
        assertEquals(48, m.indices.maxBy { m[it] })
        assertTrue(abs(m[200]) < 0.01)
    }
}
