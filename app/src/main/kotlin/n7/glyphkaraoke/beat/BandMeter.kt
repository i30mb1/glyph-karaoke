package n7.glyphkaraoke.beat

import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * The live equalizer of the pauses: [BANDS] bars from the bass to the cymbals, 0..1 each, and a cap over each bar. A bar jumps
 * up at once and sinks slowly; its cap is thrown up with it and falls back under gravity, like on an old music centre.
 *
 * Every band is measured against its own loudest of the last seconds (a quiet treble still moves), but never more than
 * [SPREAD] dB under the loudest band, so a band with next to nothing in it stays low. Plain Kotlin: the atlas feeds it a
 * made-up sound the same way the phone feeds it the real one.
 */
class BandMeter {
    private val peak = DoubleArray(BANDS) { Double.NEGATIVE_INFINITY }
    private val bar = FloatArray(BANDS)
    private val cap = FloatArray(BANDS)
    private val capSpeed = FloatArray(BANDS)

    /**
     * One spectrum: [mags] linear magnitudes of bins 0 until n (0 Hz up to half of [sampleRate] Hz), heard [dtMs] after the
     * last one. Returns the bars, then the caps: 2 × [BANDS] values.
     */
    fun feed(mags: FloatArray, sampleRate: Double, dtMs: Double): FloatArray {
        val n = mags.size
        val hzPerBin = sampleRate / 2 / n
        val db = DoubleArray(BANDS) { b ->
            val i0 = (EDGES[b] / hzPerBin).toInt().coerceIn(1, n - 1)
            val i1 = (EDGES[b + 1] / hzPerBin).toInt().coerceIn(i0 + 1, n)
            var s = 0.0
            for (i in i0 until i1) s += mags[i].toDouble() * mags[i]
            val mean = s / (i1 - i0)
            if (mean < 1e-9) Double.NEGATIVE_INFINITY else 10 * log10(mean)
        }
        return feedDb(db, dtMs)
    }

    /** The same from the loudness of each band in dB ([Double.NEGATIVE_INFINITY]: silence). */
    fun feedDb(db: DoubleArray, dtMs: Double): FloatArray {
        val dt = (dtMs / 1000).coerceIn(0.0, 0.25)
        for (b in 0 until BANDS) peak[b] = max(db[b], peak[b] - PEAK_FALL_DB * dt)
        val top = peak.max()
        for (b in 0 until BANDS) {
            val ref = max(peak[b], top - SPREAD) + HEADROOM
            val want = if (db[b].isInfinite()) 0f else ((db[b] - (ref - RANGE)) / RANGE).coerceIn(0.0, 1.0).toFloat()
            bar[b] = if (want >= bar[b]) bar[b] + (want - bar[b]) * min(1.0, dt / RISE).toFloat()
            else max(want, bar[b] - (BAR_FALL * dt).toFloat())
            if (bar[b] >= cap[b]) { cap[b] = bar[b]; capSpeed[b] = 0f } else {
                capSpeed[b] += (CAP_GRAVITY * dt).toFloat()
                cap[b] = max(bar[b], cap[b] - capSpeed[b] * dt.toFloat())
            }
        }
        return bar + cap
    }

    companion object {
        const val BANDS = 7
        /** Band edges in Hz, evenly spaced on a log scale: 40, 90, 204, 461 Hz, 1, 2.4, 5.3, 12 kHz. */
        val EDGES = DoubleArray(BANDS + 1) { 40.0 * 300.0.pow(it.toDouble() / BANDS) }
        /** A bar spans this many dB under the band's loudest: the empty bar to the full one. */
        const val RANGE = 30.0
        /** The loudest of the last seconds reaches this far under the top: a steady loud sound is not a wall of full bars. */
        const val HEADROOM = 3.0
        const val SPREAD = 18.0
        /** How fast the loudest of a band is forgotten, dB a second: a few seconds of a quiet part and the bars grow again. */
        const val PEAK_FALL_DB = 4.0
        /** A bar climbs to a new height in about this many seconds: it grows, it does not flick up. */
        const val RISE = 0.06
        /** A whole bar sinks in about 0.4 s: well down between two hits, but gliding. */
        const val BAR_FALL = 2.5
        /** Whole heights a second per second: a cap from the top lands in about 0.9 s. */
        const val CAP_GRAVITY = 2.5
    }
}
