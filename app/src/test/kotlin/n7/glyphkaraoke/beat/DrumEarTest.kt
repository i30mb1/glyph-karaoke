package n7.glyphkaraoke.beat

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Made-up tracks through [PhoneEar]. Real ones: the tool test `Drops`. */
class DrumEarTest {
    private val sr = 48_000

    private class Part(val seconds: Double, val drums: Boolean, val clap: Boolean, val sound: Boolean = true, val piano: Boolean = false)

    private class Track(val audio: FloatArray, val claps: List<Double>, val starts: List<Double>)

    /** Parts one after another: a kick and a bass, a clap on two and four, hats on the eighths, chords over them. */
    private fun track(bpm: Double, seed: Int, vararg parts: Part): Track {
        val r = Random(seed)
        val beat = 60.0 / bpm
        val out = FloatArray((parts.sumOf { it.seconds } * sr).toInt())
        val claps = ArrayList<Double>(); val starts = ArrayList<Double>()
        var from = 0.0
        fun add(at: Double, ms: Int, f: (Double) -> Double) {
            val i0 = (at * sr).toInt()
            for (i in 0 until ms * sr / 1000) if (i0 + i < out.size) out[i0 + i] += f(i.toDouble() / sr).toFloat()
        }
        for (p in parts) {
            starts += from * 1000
            var k = 0
            while (k * beat / 2 < p.seconds - 0.05) {
                val at = from + k * beat / 2
                if (p.drums && k % 2 == 0) add(at, 250) { 0.9 * sin(2 * PI * (50 + 70 * exp(-it * 35)) * it) * exp(-it * 13) }
                if (p.drums && k % 2 == 1) add(at, 200) { 0.4 * sin(2 * PI * 55 * it) * exp(-it * 4) }
                if (p.clap && k % 4 == 2) { claps += at * 1000; add(at, 150) { 0.5 * (r.nextDouble() * 2 - 1) * exp(-it * 25) } }
                var old = 0.0
                if (p.sound && !p.piano) add(at, 60) { val x = r.nextDouble() * 2 - 1; val hat = 0.06 * (x - old) * exp(-it * 80); old = x; hat }
                // a piano: a low note now and then, its sound dying away under the chord
                if (p.piano && k % 9 == 0) add(at, 900) { 0.5 * sin(2 * PI * 65 * it) * exp(-it * 9) }
                k++
            }
            if (p.sound) for (i in (from * sr).toInt() until minOf(out.size, ((from + p.seconds) * sr).toInt())) {
                val t = i.toDouble() / sr
                out[i] += (0.12 * sin(2 * PI * 220 * t) * (0.7 + 0.3 * sin(t * 2)) + 0.1 * sin(2 * PI * 330 * t) + 0.015 * (r.nextDouble() * 2 - 1)).toFloat()
            }
            from += p.seconds
        }
        return Track(out, claps, starts)
    }

    private fun near(a: List<Double>, b: Double, ms: Double) = a.any { it - b in -5.0..ms }

    @Test
    fun `the drop is told as the bass comes back after a break, once`() {
        for ((i, bpm) in listOf(92.0, 110.0, 124.0, 128.0, 140.0, 150.0).withIndex()) {
            val t = track(bpm, i, Part(12.0, true, true), Part(7.0, false, i % 2 == 0), Part(10.0, true, true))
            val h = PhoneEar(t.audio)
            println("bpm $bpm: drops ${h.real.map { (it - t.starts[2]).toInt() }} ms after it, longest break ${h.longest.toInt()}")
            assertEquals("bpm $bpm: ${h.real}", 1, h.real.size)
            assertTrue("bpm $bpm at ${h.real[0]}", near(h.real, t.starts[2], 250.0))
            assertTrue("${h.longest}", h.longest in 4500.0..7500.0)
        }
    }

    @Test
    fun `the first coming of the bass after a long start is a drop too`() {
        val t = track(124.0, 3, Part(12.0, false, false), Part(12.0, true, true))
        val h = PhoneEar(t.audio)
        assertEquals(1, h.real.size)
        assertTrue(near(h.real, t.starts[1], 250.0))
    }

    @Test
    fun `no drop in a steady song, a short fill, the next song, a piano or a song without bass`() {
        val cases = mapOf(
            "steady" to track(124.0, 1, Part(28.0, true, true)),
            "fill" to track(124.0, 2, Part(12.0, true, true), Part(2.0, false, true), Part(10.0, true, true)),
            "next song" to track(124.0, 4, Part(12.0, true, true), Part(4.0, false, false, sound = false), Part(12.0, true, true)),
            "no bass" to track(124.0, 5, Part(26.0, false, true)),
            "piano" to track(80.0, 6, Part(34.0, false, false, piano = true)),
        )
        for ((name, t) in cases) assertEquals(name, emptyList<Double>(), PhoneEar(t.audio).real)
    }

    @Test
    fun `claps are heard, hats are not taken for them`() {
        for ((i, bpm) in listOf(100.0, 124.0, 140.0).withIndex()) {
            val t = track(bpm, i, Part(20.0, true, true))
            val h = PhoneEar(t.audio)
            val claps = t.claps.filter { it > 2000 }
            val found = claps.count { near(h.claps, it, 90.0) }
            val stray = h.claps.count { c -> c > 2000 && t.claps.none { c - it in -5.0..90.0 } }
            println("bpm $bpm: claps $found/${claps.size}, $stray stray")
            assertTrue("bpm $bpm: $found of ${claps.size}", found >= 0.8 * claps.size)
            assertTrue("bpm $bpm: $stray stray", stray <= 0.25 * claps.size)
        }
    }
}
