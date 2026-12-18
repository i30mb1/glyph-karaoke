package n7.glyphkaraoke.beat

import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max

/**
 * Hears the drop and the claps (owner, 18.12.2026; the idea, "the kick comes back after three seconds without it", is from
 * Toaster by StopBanning, MIT). Feed it every spectrum in time order, about one each 20 ms.
 *
 * The Visualizer scales every capture to its loudest sample, so how loud the bass is cannot be told, but its share of the sound
 * can: while the kick and the bass play, the lowest two bins hold half of the energy and more, in a break next to nothing. A
 * drop: the bottom played for a while, was away for [BREAK_MS] or more while the music went on, and is back; or it comes in for
 * the first time after [FIRST_MS] of music. It is told after ~0.1 s of it; a single bass note of a piano starts the same way,
 * so [CHECK_MS] later, when the bottom has not stayed, the drop is taken back ([Heard.off]). Tuned on eight real tracks (the tool
 * test `Drops`): told from a kick's own loudness it took every piano note for one.
 */
class DrumEar {
    /**
     * What was heard in one spectrum. [clap]: a clap or a snare. [drop]: the drop, now; [off]: the last one was none after all.
     * [breakMs]: how long the bottom has been away, from [BREAK_MS] up (0 while it plays, or never did).
     */
    data class Heard(val clap: Boolean, val drop: Boolean, val off: Boolean, val breakMs: Double)

    private val shares = ArrayDeque<Double>()
    private val loud = ArrayDeque<Boolean>()
    private val highs = ArrayDeque<Double>()
    private val claps = ArrayDeque<Double>()
    private var clapAt = NEVER
    private var soundAt = NEVER
    private var lastAt = NEVER
    private var dropAt = NEVER
    private var checked = true
    private var held = 0
    private var heard = 0
    /** How long the bottom has been away, and how long it has played without a break. */
    private var away = 0.0
    private var plays = 0.0
    private var played = false
    /** False after a drop that was none: a song of single low notes; until its bottom plays on for real, no more drops. */
    private var trusted = true
    /** Its usual share while it plays. */
    private var level = 0.5

    fun reset() {
        shares.clear(); loud.clear(); highs.clear(); claps.clear()
        clapAt = NEVER; soundAt = NEVER; lastAt = NEVER
        checked = true
        away = 0.0; plays = 0.0; played = false; trusted = true; level = 0.5
    }

    /** [mags] from [spectrum] at [tMs], [sampleRate] in Hz. */
    fun add(tMs: Double, mags: FloatArray, sampleRate: Double): Heard {
        var off = false
        if (mags.any { it > 0f }) {
            // silence (a pause, the gap between two songs): what was heard before it is another story
            if (tMs - soundAt > SILENCE_MS) { off = !checked; reset() }
            soundAt = tMs
        } else return Heard(clap = false, drop = false, off = false, breakMs = 0.0)
        val dt = if (lastAt == NEVER) 20.0 else (tMs - lastAt).coerceIn(0.0, 100.0)
        lastAt = tMs

        var total = 1e-5
        for (m in mags) total += m.toDouble() * m
        val share = (mags[1].toDouble() * mags[1] + mags[2].toDouble() * mags[2]) / total
        // the presence of the bottom: nearly the highest share of the last second (a bass breathes between the kicks)
        val presence = if (shares.size < SECOND) 0.0 else shares.sorted()[(SECOND * 0.85).toInt()]
        val full = shares.size >= SECOND
        shares.addLast(share)
        if (shares.size > SECOND) shares.removeFirst()
        loud.addLast(share > max(LOUD, 0.7 * level))
        if (loud.size > 7) loud.removeFirst()

        var drop = false
        if (loud.count { it } >= 5 && away >= (if (played) BREAK_MS else FIRST_MS)) {
            if (trusted && away <= LOST_MS && tMs - dropAt >= AGAIN_MS) { drop = true; dropAt = tMs; checked = false; held = 0; heard = 0 }
            away = 0.0
        }
        if (!checked) {
            heard++
            if (share > LOUD) held++
            if (tMs - dropAt >= CHECK_MS) { checked = true; if (held < HELD * heard) { off = true; trusted = false } }
        }
        if (full) {
            if (presence < GONE) { away += dt; plays = 0.0 }
            else if (presence > HERE) {
                away = 0.0
                plays += dt
                level += 0.01 * (presence - level)
                if (plays >= PLAYED_MS) { played = true; trusted = true }
            }
        }
        return Heard(clap(tMs, mags, sampleRate), drop, off, if (played && away in BREAK_MS..LOST_MS) away else 0.0)
    }

    /** A sudden jump of the middle of the top (1.2-5 kHz), at least half of what the strong ones lately did: a hat is none. */
    private fun clap(tMs: Double, mags: FloatArray, sampleRate: Double): Boolean {
        val hz = sampleRate / 2 / mags.size
        val i0 = (1200 / hz).toInt().coerceIn(1, mags.size - 1)
        val i1 = (5000 / hz).toInt().coerceIn(i0, mags.size - 1)
        var s = 0.0
        for (i in i0..i1) s += mags[i]
        val v = ln(0.006 + s / (i1 - i0 + 1)) // the phone's spectrum comes in steps of 1/128: quieter is silence
        val rise = v - (highs.minOrNull() ?: v)
        highs.addLast(v)
        if (highs.size > 4) highs.removeFirst()
        val usual = if (claps.size < 4) 0.0 else claps.sorted()[claps.size * 3 / 4]
        if (rise < max(0.4, 0.55 * usual) || tMs - clapAt < CLAP_GAP_MS) return false
        clapAt = tMs
        claps.addLast(rise)
        if (claps.size > 12) claps.removeFirst()
        return true
    }

    companion object {
        /** The bottom away this long is a break. */
        const val BREAK_MS = 3000.0
        /** Music this long without any bottom: its first coming is a drop too. */
        const val FIRST_MS = 8000.0
        /** Away longer than this, its coming back is no drop any more: the song has gone somewhere else. */
        const val LOST_MS = 45_000.0
        /** Never two drops closer than this. */
        const val AGAIN_MS = 12_000.0
        /** This long after a drop it is looked at again. */
        const val CHECK_MS = 800.0
        private const val HELD = 0.4
        private const val SILENCE_MS = 700.0
        private const val PLAYED_MS = 4000.0
        private const val CLAP_GAP_MS = 180.0
        private const val SECOND = 50
        private const val LOUD = 0.42
        private const val HERE = 0.35
        private const val GONE = 0.22
        private const val NEVER = Double.NEGATIVE_INFINITY

        /**
         * Magnitudes of bins 0 until n/2 from the bytes of `Visualizer.getFft` (the real parts of 0 Hz and Nyquist, then real and
         * imaginary pairs), as if the sound had been through a Hann window: each bin less a quarter of both neighbours. The
         * Visualizer uses none, and without it a steady tone spills over the whole bottom.
         */
        fun spectrum(fft: ByteArray): FloatArray {
            val n = fft.size / 2
            fun re(k: Int) = if (k == 0) fft[0] / 128f else fft[2 * k] / 128f
            fun im(k: Int) = if (k == 0) 0f else fft[2 * k + 1] / 128f
            return FloatArray(n) { k ->
                if (k == 0 || k == n - 1) 0f
                else hypot(re(k) / 2 - (re(k - 1) + re(k + 1)) / 4, im(k) / 2 - (im(k - 1) + im(k + 1)) / 4)
            }
        }
    }
}
