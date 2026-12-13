package n7.glyphkaraoke.beat

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KickPickerTest {

    private val sr = 48_000

    /** A drum loop: kick on every beat, snare on 2 and 4, hi-hats on eighths, a pad under it; 48 kHz mono. */
    private fun song(bpm: Double, seconds: Double, seed: Int, drums: Boolean = true): FloatArray {
        val out = FloatArray((seconds * sr).toInt())
        val r = Random(seed)
        val beat = 60.0 / bpm
        var k = 0
        while (drums && FIRST + k * beat / 2 < seconds) {
            val i0 = ((FIRST + k * beat / 2) * sr).toInt()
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
        // a pad underneath, slowly swelling, so it is not silence between hits
        for (i in out.indices) out[i] += (0.1 * (1 + 0.5 * sin(i * 1.3 / sr)) * sin(2 * PI * 220 * i / sr) + 0.02 * (r.nextDouble() * 2 - 1)).toFloat()
        return out
    }

    private class Heard(val kicks: List<Double>, val picker: KickPicker, val levels: List<Double>)

    /** As [BeatListener] reads the Visualizer: the last 1024 samples every ~20 ms. */
    private fun listen(audio: FloatArray, seed: Int): Heard {
        val det = OnsetDetector()
        val kp = KickPicker()
        val r = Random(seed)
        val kicks = ArrayList<Double>()
        val levels = ArrayList<Double>()
        var t = 30.0
        while (true) {
            t += 19.0 + r.nextDouble() * 3
            val end = (t / 1000 * sr).toInt()
            if (end >= audio.size) break
            val on = det.process(fftMagnitudes(audio.copyOfRange(end - 1024, end)), sr.toDouble())
            if (kp.add(t, on, det.loud)) kicks += t
            levels += kp.level
        }
        return Heard(kicks, kp, levels)
    }

    @Test
    fun `hears the kicks of drum loops as they come`() {
        for ((i, bpm) in listOf(92.0, 104.0, 120.0, 128.0, 140.0, 150.0, 171.0).withIndex()) {
            val seconds = 20.0
            val h = listen(song(bpm, seconds, i), i)
            val beat = 60_000 / bpm
            val beats = generateSequence(FIRST * 1000) { it + beat }.takeWhile { it < seconds * 1000 - 100 }.filter { it > 2000 }.toList()
            val late = h.kicks.filter { it > 2000 - 50 }
            // a hit is heard once the window holds it: up to ~25 ms after the kick starts
            val found = beats.count { b -> late.any { it - b in -5.0..35.0 } }
            val stray = late.count { k -> beats.none { k - it in -5.0..35.0 } }
            println("bpm $bpm: ${found}/${beats.size} kicks, $stray stray, period ${h.picker.periodMs}")
            assertTrue("bpm $bpm: found $found of ${beats.size}", found >= beats.size * 0.9)
            assertTrue("bpm $bpm: $stray stray", stray <= beats.size * 0.1)
            assertEquals("period at $bpm", beat, h.picker.periodMs, beat * 0.03)
        }
    }

    @Test
    fun `hardly a hit in noise, a pad or silence`() {
        for (seed in 0 until 4) {
            val r = Random(seed)
            val noise = FloatArray(sr * 12) { (0.3 * (r.nextDouble() * 2 - 1) * (1 + 0.5 * sin(it / 48_000.0 * 1.3))).toFloat() }
            val n = listen(noise, seed).kicks.size
            val pad = listen(song(120.0, 12.0, seed, drums = false), seed)
            println("noise $seed: $n hits, pad: ${pad.kicks.size} hits, level ${pad.levels.last()}")
            assertTrue("noise $seed: $n hits in 12 s", n <= 6)
            assertTrue("pad $seed: ${pad.kicks.size} hits in 12 s", pad.kicks.size <= 3)
            assertTrue("pad $seed is heard", pad.levels.last() > 0.3)
        }
        val quiet = listen(FloatArray(sr * 12), 2)
        assertEquals(0, quiet.kicks.size)
        assertEquals(0.0, quiet.levels.last(), 1e-9)
    }

    @Test
    fun `fft puts a tone in its bin`() {
        val n = 1024
        val m = fftMagnitudes(FloatArray(n) { sin(2 * PI * 48 * it / n).toFloat() })
        assertEquals(48, m.indices.maxBy { m[it] })
        assertTrue(abs(m[200]) < 0.01)
    }

    private companion object {
        const val FIRST = 0.137
    }
}
