package n7.glyphkaraoke.beat

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Made-up songs, heard the way the phone hears the real ones: the Visualizer's 1024-sample 8-bit spectra 50 times a second
 * ([MadeUpSong.spectra]) go through [VoiceBand] into [ShiftFinder]. Drums, bass and chords play all the time, a voice only in
 * the lines; the words are given off by a known shift, and it must come back, or nothing when there is nothing to find.
 */
class ShiftFinderTest {

    private fun heard(song: MadeUpSong): Pair<DoubleArray, DoubleArray> {
        val band = VoiceBand()
        val t = ArrayList<Double>()
        val v = ArrayList<Double>()
        for ((ms, mags) in song.spectra()) {
            val l = band.feed(mags, MadeUpSong.RATE.toDouble()) ?: continue
            t += ms - VoiceBand.DELAY * MadeUpSong.POLL_MS - VoiceBand.CAPTURE_HALF_MS
            v += l
        }
        return t.toDoubleArray() to v.toDoubleArray()
    }

    @Test fun `print the voice band`() {
        val song = MadeUpSong(1)
        val (t, v) = heard(song)
        println("starts " + song.lineStarts.take(8))
        println((0 until 400 step 2).joinToString(" ") { "%.0f:%.1f".format(t[it], v[it]) })
    }

    @Test fun `the shift of the words comes back`() {
        val bad = ArrayList<String>()
        for ((seed, shift) in listOf(1 to 0L, 2 to 400L, 3 to -300L, 4 to 1500L, 5 to -1200L, 6 to 180L, 12 to 800L, 13 to -2000L)) {
            val song = MadeUpSong(seed)
            val (t, v) = heard(song)
            // the words say each line starts `shift` ms before the voice does
            val e = ShiftFinder.find(t, v, song.lineStarts.map { it - shift }) { println("seed $seed shift $shift: $it") }
            if (e == null || abs(e.shiftMs - shift) > 100) bad += "seed $seed shift $shift: $e"
        }
        assertEquals(bad.joinToString("\n"), 0, bad.size)
    }

    @Test fun `a voice buried under the chords gives the right shift or none, never a wrong one`() {
        var found = 0
        for ((seed, level) in listOf(20 to 0.8, 21 to 0.6, 22 to 0.5, 23 to 0.4, 24 to 0.3)) {
            val song = MadeUpSong(seed, voice = level, chords = 1.4)
            val (t, v) = heard(song)
            val e = ShiftFinder.find(t, v, song.lineStarts.map { it - 600 }) { println("buried $level: $it") } ?: continue
            found++
            assertEquals("voice $level", 600.0, e.shiftMs, 100.0)
        }
        println("buried: found $found of 5")
    }

    @Test fun `no voice, no shift`() {
        val song = MadeUpSong(8, voice = 0.0)
        val (t, v) = heard(song)
        assertNull(ShiftFinder.find(t, v, song.lineStarts) { println("no voice: $it") })
    }

    @Test fun `words of another song give no shift`() {
        val song = MadeUpSong(9)
        val other = MadeUpSong(10)
        val (t, v) = heard(song)
        assertNull(ShiftFinder.find(t, v, other.lineStarts) { println("other: $it") })
    }

    @Test fun `too few lines heard give no shift`() {
        val song = MadeUpSong(11)
        val (t, v) = heard(song)
        assertNull(ShiftFinder.find(t, v, song.lineStarts.take(3)))
    }
}

/**
 * A made-up song of [lengthMs] at 120 BPM: kick and snare, hi-hats on the eighths, a bass note a beat, chords that change
 * every two bars, and a voice that sings in lines of 1.5-4 s with 0.3-2 s between them, starting on an eighth, a syllable
 * every 200-350 ms with vibrato. [voice] and [chords] set how loud they are.
 */
class MadeUpSong(seed: Int, val lengthMs: Long = 45_000, private val voice: Double = 1.0, private val chords: Double = 1.0) {
    private val rnd = Random(seed)
    val lineStarts = ArrayList<Long>()
    private val lineEnds = ArrayList<Long>()
    private val syllables = ArrayList<Pair<Long, Double>>() // start, pitch Hz

    init {
        var t = 1000L + rnd.nextLong(0, 4) * 250
        while (t < lengthMs - 2000) {
            val len = rnd.nextLong(1500, 4000)
            lineStarts += t
            lineEnds += t + len
            var s = t
            while (s < t + len) {
                syllables += s to 160.0 * Math.pow(2.0, rnd.nextInt(0, 10) / 12.0)
                s += rnd.nextLong(200, 350)
            }
            // the next line on an eighth after a gap
            t = ((t + len + rnd.nextLong(300, 2000)) / 250 + 1) * 250
        }
    }

    private val samples: FloatArray by lazy { render() }

    private fun render(): FloatArray {
        val n = (lengthMs * RATE / 1000).toInt()
        val out = FloatArray(n)
        val beat = 0.5
        val noise = Random(99)
        var li = 0
        var si = 0
        var phase = 0.0
        val chordSets = listOf(listOf(220.0, 277.2, 329.6), listOf(196.0, 246.9, 293.7), listOf(174.6, 220.0, 261.6), listOf(246.9, 311.1, 370.0))
        var hatNoise = 0.0
        for (i in 0 until n) {
            val sec = i.toDouble() / RATE
            val inBeat = sec % beat
            val beatNo = (sec / beat).toInt()
            var x = 0.0
            // kick on 1 and 3, snare on 2 and 4
            if (beatNo % 2 == 0) x += 0.9 * sin(2 * PI * (50 + 70 * exp(-inBeat * 30)) * inBeat) * exp(-inBeat * 12)
            else x += (0.5 * (noise.nextDouble() * 2 - 1) + 0.3 * sin(2 * PI * 200 * inBeat)) * exp(-inBeat * 18)
            // hi-hat on the eighths: noise, quick
            val inEighth = sec % (beat / 2)
            val white = noise.nextDouble() * 2 - 1
            hatNoise = white - hatNoise * 0.5 // a crude high pass
            x += 0.15 * hatNoise * exp(-inEighth * 60)
            // bass: a saw a beat
            val bassHz = listOf(55.0, 55.0, 73.4, 65.4)[(beatNo / 4) % 4]
            x += 0.25 * (((sec * bassHz) % 1.0) * 2 - 1)
            // chords: held
            val ch = chordSets[(beatNo / 8) % chordSets.size]
            for (f in ch) x += chords * 0.08 * (sin(2 * PI * f * sec) + 0.5 * sin(4 * PI * f * sec))
            // the voice
            val ms = (sec * 1000).toLong()
            while (li < lineStarts.size && lineEnds[li] <= ms) li++
            while (si + 1 < syllables.size && syllables[si + 1].first <= ms) si++
            if (voice > 0 && li < lineStarts.size && ms >= lineStarts[li] && si < syllables.size && syllables[si].first <= ms) {
                val sinceSyl = (ms - syllables[si].first) / 1000.0
                val sinceLine = (ms - lineStarts[li]) / 1000.0
                val toEnd = (lineEnds[li] - ms) / 1000.0
                val env = minOf(1.0, sinceLine / 0.03, toEnd / 0.05) * (0.75 + 0.25 * minOf(1.0, sinceSyl / 0.04))
                val f0 = syllables[si].second * (1 + 0.012 * sin(2 * PI * 5.5 * sec))
                phase += 2 * PI * f0 / RATE
                var v = 0.0
                for (h in 1..12) {
                    val fh = f0 * h
                    // two formants: the vowel
                    val gain = exp(-((fh - 700) / 300).let { it * it }) + 0.7 * exp(-((fh - 1200) / 400).let { it * it }) + 0.15
                    v += gain * sin(phase * h) / h
                }
                x += voice * 0.35 * env * v
            }
            out[i] = (x * 0.35).toFloat()
        }
        return out
    }

    /** What the Visualizer gives 50 times a second: (song ms of the newest sample, magnitudes 0..1 of 512 bins). */
    fun spectra(): Sequence<Pair<Double, FloatArray>> = sequence {
        val s = samples
        val size = 1024
        var at = size
        val re = DoubleArray(size)
        val im = DoubleArray(size)
        while (at <= s.size) {
            // normalized scaling: the loudest sample of the capture is full scale; 8-bit samples like the Visualizer's
            var peak = 1e-6
            for (i in 0 until size) peak = max(peak, abs(s[at - size + i].toDouble()))
            for (i in 0 until size) { re[i] = (s[at - size + i] / peak * 127).roundToInt().toDouble(); im[i] = 0.0 }
            fft(re, im)
            // the Visualizer's bytes: real and imaginary parts / size, clipped to a byte
            val mags = FloatArray(size / 2)
            for (k in 1 until size / 2) {
                val r = (re[k] * 2 / size).roundToInt().coerceIn(-128, 127)
                val m = (im[k] * 2 / size).roundToInt().coerceIn(-128, 127)
                mags[k] = (hypot(r.toFloat(), m.toFloat()) / 128f)
            }
            yield(at * 1000.0 / RATE to mags)
            at += RATE * POLL_MS.toInt() / 1000
        }
    }

    companion object {
        const val RATE = 44100
        const val POLL_MS = 20.0

        fun fft(re: DoubleArray, im: DoubleArray) {
            val n = re.size
            var j = 0
            for (i in 1 until n) {
                var bit = n shr 1
                while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
                j = j xor bit
                if (i < j) { var t = re[i]; re[i] = re[j]; re[j] = t; t = im[i]; im[i] = im[j]; im[j] = t }
            }
            var len = 2
            while (len <= n) {
                val ang = -2 * PI / len
                for (i in 0 until n step len) for (k in 0 until len / 2) {
                    val wr = cos(ang * k)
                    val wi = sin(ang * k)
                    val ur = re[i + k]
                    val ui = im[i + k]
                    val vr = re[i + k + len / 2] * wr - im[i + k + len / 2] * wi
                    val vi = re[i + k + len / 2] * wi + im[i + k + len / 2] * wr
                    re[i + k] = ur + vr; im[i + k] = ui + vi
                    re[i + k + len / 2] = ur - vr; im[i + k + len / 2] = ui - vi
                }
                len = len shl 1
            }
        }
    }
}
