package n7.glyphkaraoke.beat

import kotlin.math.log10

/**
 * How much of the held, tuneful sound is in the band of the voice (250 Hz to 3.5 kHz), one value a spectrum, with the drums
 * taken out: a sound that holds over several spectra (a voice, a chord) is kept, a sound spread over many neighbouring
 * frequencies for an instant (a snare, a hi-hat) is not. That is the harmonic half of harmonic-percussive separation, done
 * with medians: over time for each frequency and over frequency for each moment.
 *
 * The median over time needs spectra on both sides of the moment it measures, so each value is of the spectrum [DELAY]
 * spectra back. Plain Kotlin: tests feed it made-up songs the same way the phone feeds it the real one.
 */
class VoiceBand {
    private var lo = 0
    private var hi = 0
    private var all0 = 0
    private var all1 = 0
    private var hist: Array<FloatArray>? = null
    private var filled = 0
    private var at = 0
    private val col = FloatArray(SPAN)
    private val near = FloatArray(2 * HALF_FREQ + 1)
    private val scratch = FloatArray(2 * HALF_FREQ + 1)
    private val shares = ArrayDeque<Double>()
    private val sortedShares = DoubleArray(SMOOTH)

    /**
     * One spectrum: [mags] linear magnitudes of bins 0 until n (0 Hz up to half of [sampleRate] Hz). Returns the level in dB
     * of the spectrum [DELAY] spectra back, or null while there are not yet enough of them.
     */
    fun feed(mags: FloatArray, sampleRate: Double): Double? {
        val n = mags.size
        val hz = sampleRate / 2 / n
        var h = hist
        if (h == null || h[0].size != n) {
            lo = (LOW_HZ / hz).toInt().coerceIn(1, n - 1)
            hi = (HIGH_HZ / hz).toInt().coerceIn(lo + 1, n)
            all0 = (ALL_LOW_HZ / hz).toInt().coerceIn(1, lo)
            all1 = (ALL_HIGH_HZ / hz).toInt().coerceIn(hi, n)
            h = Array(SPAN) { FloatArray(n) }
            hist = h
            filled = 0
            at = 0
        }
        mags.copyInto(h[at])
        at = (at + 1) % SPAN
        if (filled < SPAN) filled++
        if (filled < SPAN) return null
        // the spectrum in the middle of the ones kept
        val mid = h[(at + DELAY) % SPAN]
        var e = 0.0
        var total = 0.0
        for (i in all0 until all1) {
            for (k in 0 until SPAN) col[k] = h[k][i]
            val harm = median(col, SPAN)
            var m = 0
            for (j in i - HALF_FREQ..i + HALF_FREQ) if (j in 1 until n) near[m++] = mid[j]
            val perc = median(near, m)
            val v = mid[i].toDouble()
            val keep = if (harm + perc <= 0f) 0.0 else harm.toDouble() * harm / (harm.toDouble() * harm + perc.toDouble() * perc)
            val h = v * v * keep
            total += h
            if (i in lo until hi) e += h
        }
        // against all the held sound of the moment: the Visualizer scales every capture to its loudest sample, so a kick made
        // the whole spectrum dip; a share is not moved by that
        // and the median of the last few: a kick still dips it for a spectrum or two
        shares.addLast(10 * log10((e + 1e-9) / (total + 1e-9)))
        if (shares.size > SMOOTH) shares.removeFirst()
        if (shares.size < SMOOTH) return null
        for (k in 0 until SMOOTH) sortedShares[k] = shares[k]
        sortedShares.sort()
        return sortedShares[SMOOTH / 2]
    }

    /** The median of the first [size] values of [a] (left as they are): insertion sort in a buffer, 50 times a second, no garbage. */
    private fun median(a: FloatArray, size: Int): Float {
        val b = scratch
        for (i in 0 until size) {
            val x = a[i]
            var j = i - 1
            while (j >= 0 && b[j] > x) { b[j + 1] = b[j]; j-- }
            b[j + 1] = x
        }
        return if (size % 2 == 1) b[size / 2] else (b[size / 2 - 1] + b[size / 2]) / 2
    }

    companion object {
        /** Spectra a value looks at in time: 9 at 50 a second is 180 ms, longer than a drum hit, shorter than a sung syllable. */
        const val SPAN = 9
        /** The last this many values give their median. */
        const val SMOOTH = 5
        /** Each value is of the spectrum this many back: the middle of the [SPAN], then the middle of the [SMOOTH]. */
        const val DELAY = SPAN / 2 + SMOOTH / 2
        /** A spectrum is of the 1024 samples before it was read: its middle is this much earlier (at 44.1 kHz). */
        const val CAPTURE_HALF_MS = 11.6
        /** Neighbouring frequencies on each side a moment looks at: a hit lights many of them, a held note one or two. */
        const val HALF_FREQ = 8
        const val LOW_HZ = 250.0
        const val HIGH_HZ = 3500.0
        /** The whole held sound the voice band is a share of. */
        const val ALL_LOW_HZ = 40.0
        const val ALL_HIGH_HZ = 8000.0
    }
}
