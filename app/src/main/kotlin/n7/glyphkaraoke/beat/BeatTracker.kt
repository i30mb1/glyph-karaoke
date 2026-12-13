package n7.glyphkaraoke.beat

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Onset strength from spectra: how suddenly the sound got louder, mostly in the low bands where the kick and the bass are.
 * Feed it magnitude spectra in time order (any frame rate, gaps allowed).
 */
class OnsetDetector(private val bands: Int = 12) {
    private var prev: DoubleArray? = null
    private val recent = ArrayDeque<Double>()

    /** [mags] linear magnitudes of bins 0..n (0 Hz to half the sample rate), [sampleRate] in Hz. Returns onset >= 0. */
    fun process(mags: FloatArray, sampleRate: Double): Double {
        val n = mags.size
        val hzPerBin = sampleRate / 2 / n
        // log-spaced bands from 40 Hz to 8 kHz
        val e = DoubleArray(bands)
        for (b in 0 until bands) {
            val lo = 40.0 * Math.pow(200.0, b.toDouble() / bands)
            val hi = 40.0 * Math.pow(200.0, (b + 1.0) / bands)
            val i0 = (lo / hzPerBin).toInt().coerceIn(1, n - 1)
            val i1 = (hi / hzPerBin).toInt().coerceIn(i0 + 1, n)
            var s = 0.0
            for (i in i0 until i1) s += mags[i]
            e[b] = ln(1 + 100 * s / (i1 - i0))
        }
        val p = prev
        prev = e
        if (p == null) return 0.0
        var flux = 0.0
        for (b in 0 until bands) {
            val w = if (b < bands / 3) 2.0 else 1.0 // the low end carries the beat
            flux += w * max(0.0, e[b] - p[b])
        }
        // minus the local mean, so a loud passage is not one long onset
        recent.addLast(flux)
        if (recent.size > 8) recent.removeFirst()
        return max(0.0, flux - recent.average())
    }

    fun reset() { prev = null; recent.clear() }
}

/** The beat found: one every [periodMs], one of them at [anchorMs] (in the time base the onsets came in), how sure 0..1. */
data class Beat(val periodMs: Double, val anchorMs: Double, val confidence: Double) {
    val bpm: Double get() = 60_000 / periodMs

    /** Time since the last beat at [now]. */
    fun sinceBeat(now: Double): Double {
        val x = (now - anchorMs) / periodMs
        return (x - Math.floor(x)) * periodMs
    }
}

/**
 * Tempo and phase from onsets that arrive at uneven times (the Visualizer gives about 20 spectra a second, with gaps).
 *
 * Every onset is a vote on a circle for each candidate period: its time decides the angle, its strength the weight. Onsets on
 * the beat all point the same way, so the length of the sum says how well a period fits and its angle gives the phase. Half
 * beats (eighths) count half. A prior around 120 BPM settles the octave; a new tempo has to win twice in a row, so the beat
 * does not jump about. Recent onsets weigh more, so the phase follows the song.
 */
class BeatTracker(
    private val windowMs: Double = 8000.0,
    private val minBpm: Double = 78.0,
    private val maxBpm: Double = 180.0,
) {
    private val times = ArrayDeque<Double>()
    private val strengths = ArrayDeque<Double>()
    private var lastEstimate = -1e18
    private var lastOnset = -1e18
    private var candidate: Double? = null
    var beat: Beat? = null
        private set

    /** The best fit of the last estimate, beat or not (for the app screen and tests). */
    var lastScore = 0.0
        private set
    var lastBpm = 0.0
        private set

    fun reset() {
        times.clear(); strengths.clear(); beat = null; candidate = null; lastEstimate = -1e18
    }

    /** An onset of [strength] at [tMs]; re-estimates at most every 500 ms. Returns the current beat. */
    fun add(tMs: Double, strength: Double): Beat? {
        times.addLast(tMs); strengths.addLast(strength)
        if (strength > 0) lastOnset = tMs
        while (times.isNotEmpty() && tMs - times.first() > windowMs) { times.removeFirst(); strengths.removeFirst() }
        if (tMs - lastEstimate >= 500) { lastEstimate = tMs; estimate(tMs) }
        // silence (a break, the end of the song): forget the beat after 3 s
        if (tMs - lastOnset > 3000) beat = null
        return beat
    }

    private class Fit(val period: Double, val score: Double, val phase: Double)

    private fun fit(period: Double, now: Double): Fit {
        // every capture votes with how far its onset is above the average one: the captures come almost evenly (every
        // ~49 ms), and votes that do not cancel out would find that rhythm instead of the music's
        val ts = times.toList()
        val ws = strengths.toList()
        val rec = DoubleArray(ts.size) { exp((ts[it] - now) / 4000) } // the last few seconds count most
        var mean = 0.0; var rw = 0.0
        for (i in ts.indices) { mean += ws[i] * rec[i]; rw += rec[i] }
        mean /= rw
        var c = 0.0; var s = 0.0; var c2 = 0.0; var s2 = 0.0; var var2 = 0.0
        for (i in ts.indices) {
            val v = (ws[i] - mean) * rec[i]
            val a = 2 * PI * ts[i] / period
            c += v * cos(a); s += v * sin(a)
            c2 += v * cos(2 * a); s2 += v * sin(2 * a)
            var2 += v * v
        }
        if (var2 <= 1e-12) return Fit(period, 0.0, 0.0)
        // how many times above chance: random onsets give under 2.3, a steady beat 3 and more
        val z = (hypot(c, s) + 0.5 * hypot(c2, s2)) / (1.5 * sqrt(var2))
        val bpm = 60_000 / period
        val prior = exp(-0.5 * (ln(bpm / 120) / 0.45).let { it * it })
        return Fit(period, z * (0.7 + 0.3 * prior), atan2(s, c))
    }

    private fun estimate(now: Double) {
        if (times.size < 60) { beat = null; return }
        var best: Fit? = null
        var bpm = minBpm
        while (bpm <= maxBpm) {
            val f = fit(60_000 / bpm, now)
            if (best == null || f.score > best.score) best = f
            bpm += 0.5
        }
        // a finer look around the winner
        var fine = best!!
        var p = fine.period * 0.99
        while (p <= best.period * 1.01) { val f = fit(p, now); if (f.score > fine.score) fine = f; p += 1.0 }
        val cur = beat
        val chosen = if (cur != null && kotlin.math.abs(fine.period / cur.periodMs - 1) > 0.04) {
            // a different tempo: keep the old one (refined) unless the new one wins again next time and clearly
            val again = candidate?.let { kotlin.math.abs(it / fine.period - 1) < 0.03 } == true
            val old = refine(cur.periodMs, now)
            candidate = fine.period
            if (again && fine.score > old.score * 1.15) fine else old
        } else { candidate = null; fine }
        lastScore = chosen.score
        lastBpm = 60_000 / chosen.period
        if (chosen.score < MIN_SCORE) { beat = null; return }
        // phase: the angle at which the onsets gather is where the beats fall
        var anchor = chosen.phase / (2 * PI) * chosen.period
        anchor += Math.floor((now - anchor) / chosen.period) * chosen.period
        beat = Beat(chosen.period, anchor, ((chosen.score - MIN_SCORE) / 2).coerceIn(0.0, 1.0))
    }

    private fun refine(period: Double, now: Double): Fit {
        var best = fit(period, now)
        var p = period * 0.98
        while (p <= period * 1.02) { val f = fit(p, now); if (f.score > best.score) best = f; p += 1.0 }
        return best
    }

    companion object {
        /** Times above chance a beat has to be. */
        const val MIN_SCORE = 2.6
    }
}

/** Radix-2 FFT magnitudes of [x] (length a power of two, Hann window applied): bins 0 until n/2. */
fun fftMagnitudes(x: FloatArray): FloatArray {
    val n = x.size
    val re = DoubleArray(n) { x[it] * (0.5 - 0.5 * cos(2 * PI * it / (n - 1))) }
    val im = DoubleArray(n)
    var j = 0
    for (i in 1 until n) {
        var bit = n shr 1
        while (j and bit != 0) { j = j xor bit; bit = bit shr 1 }
        j = j or bit
        if (i < j) { val t = re[i]; re[i] = re[j]; re[j] = t }
    }
    var len = 2
    while (len <= n) {
        val ang = -2 * PI / len
        for (i in 0 until n step len) for (k in 0 until len / 2) {
            val wr = cos(ang * k); val wi = sin(ang * k)
            val ur = re[i + k]; val ui = im[i + k]
            val vr = re[i + k + len / 2] * wr - im[i + k + len / 2] * wi
            val vi = re[i + k + len / 2] * wi + im[i + k + len / 2] * wr
            re[i + k] = ur + vr; im[i + k] = ui + vi
            re[i + k + len / 2] = ur - vr; im[i + k + len / 2] = ui - vi
        }
        len = len shl 1
    }
    return FloatArray(n / 2) { (hypot(re[it], im[it]) / n).toFloat() }
}
