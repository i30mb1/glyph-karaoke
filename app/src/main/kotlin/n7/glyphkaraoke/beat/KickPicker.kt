package n7.glyphkaraoke.beat

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Onset strength from spectra: how suddenly the sound got louder, mostly in the low bands where the kick and the bass are.
 * Feed it magnitude spectra in time order (any frame rate, gaps allowed).
 */
class OnsetDetector(private val bands: Int = 12) {
    private var prev: DoubleArray? = null
    private val recent = ArrayDeque<Double>()

    /** How loud the low end of the last spectrum was (log scale, 0 in silence). */
    var loud = 0.0
        private set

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
        loud = (0 until bands / 3).sumOf { e[it] } / (bands / 3)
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

    fun reset() { prev = null; recent.clear(); loud = 0.0 }
}

/**
 * The beats as they are heard, not guessed: a hit is an onset that stands out of the last [windowMs] (well over their mean
 * and near the loudest of them), on its rising edge, not too soon after the one before. Nothing is predicted, so the matrix
 * answers the music as it plays, like the cassette in Glyph Pet spins to the room's sound; the time between hits only
 * tells the matrix how fast to move on until the next one. Feed it onsets every ~20 ms in time order.
 */
class KickPicker(private val windowMs: Double = 1500.0) {
    private val times = ArrayDeque<Double>()
    private val onsets = ArrayDeque<Double>()
    private val gaps = ArrayDeque<Double>()
    private var lastKick = Double.NEGATIVE_INFINITY
    private var prev = 0.0
    private var peakLoud = 0.0

    /** The time between hits lately (median; a gap of two or three beats split, all folded into 300..1000 ms); 500 until a few are heard. */
    var periodMs = DEFAULT_PERIOD_MS
        private set

    /** How loud the music is against its loudest lately, 0..1: quick to rise, slow to fall. */
    var level = 0.0
        private set

    /** The threshold of the last onset (for the debug log). */
    var threshold = 0.0
        private set

    fun reset() {
        times.clear(); onsets.clear(); gaps.clear()
        lastKick = Double.NEGATIVE_INFINITY; prev = 0.0; peakLoud = 0.0; level = 0.0; periodMs = DEFAULT_PERIOD_MS
    }

    /** An [onset] at [tMs], the low end [loud] (from [OnsetDetector.loud]). True when it is a hit. */
    fun add(tMs: Double, onset: Double, loud: Double): Boolean {
        // the level: against the loudest lately, which fades by half in about 7 s
        peakLoud = max(loud, peakLoud * 0.998)
        val target = if (peakLoud < 0.05) 0.0 else ((loud / peakLoud - 0.4) / 0.6).coerceIn(0.0, 1.0)
        level += (target - level) * (if (target > level) 0.5 else 0.08)

        times.addLast(tMs); onsets.addLast(onset)
        while (tMs - times.first() > windowMs) { times.removeFirst(); onsets.removeFirst() }
        val mean = onsets.average()
        val sd = sqrt(onsets.sumOf { (it - mean) * (it - mean) } / onsets.size)
        threshold = maxOf(MIN_ONSET, mean + 2 * sd, 0.4 * onsets.max())
        val rising = onset > threshold && prev <= threshold
        prev = onset
        if (!rising || onsets.size < 10 || tMs - lastKick < max(MIN_GAP_MS, 0.4 * periodMs)) return false
        val gap = tMs - lastKick
        lastKick = tMs
        if (gap < 2000) {
            // a hit missed in between: two or three beats are one beat each
            var g = gap
            val beats = (g / periodMs).roundToInt()
            if (beats >= 2) g /= beats
            while (g < 300) g *= 2
            while (g > 1000) g /= 2
            gaps.addLast(g)
            if (gaps.size > 8) gaps.removeFirst()
            if (gaps.size >= 3) periodMs = gaps.sorted()[gaps.size / 2]
        }
        return true
    }

    companion object {
        const val DEFAULT_PERIOD_MS = 500.0
        /** Never two hits closer than this. */
        const val MIN_GAP_MS = 200.0
        /** An onset this small is never a hit, however quiet the rest: noise jitters up to ~2, a kick jumps 5 to 20. */
        const val MIN_ONSET = 2.0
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
