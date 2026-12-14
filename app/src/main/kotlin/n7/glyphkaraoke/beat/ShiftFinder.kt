package n7.glyphkaraoke.beat

import kotlin.math.abs
import kotlin.math.floor

/**
 * How far the words of a song are off the voice that sings them: the lyrics of LRCLIB can be timed on another edit of the
 * song, and players report their position a little off. A sung line starts where the voice comes in, so at the right shift
 * the voice band ([VoiceBand]) gets louder right at the starts of the lines; at a wrong one it does no more often than not.
 *
 * Every shift from -[RANGE_MS] to +[RANGE_MS] is scored by how much louder the voice is just after the line starts than just
 * before them, over all the lines heard. The best is taken only when it clearly stands out of the others (and of the second
 * best a little away from it): a song with little voice, the wrong words or a voice buried in the band gives none, and the
 * words stay as they were. Plain Kotlin.
 */
object ShiftFinder {

    /** The voice comes in [shiftMs] after the words say (negative: before); [strength]: how far it stands out of the others. */
    data class Estimate(val shiftMs: Double, val strength: Double, val lines: Int)

    const val RANGE_MS = 2500
    private const val STEP_MS = 20
    /** Before a line start and after it: the voice holds after a start, so the window after is longer than a drum hit. */
    private const val BEFORE_MS = 250
    private const val AFTER_MS = 300
    /** Fewer line starts heard than this: not enough to say. */
    const val MIN_LINES = 6
    /** How far the best must stand out of the scores of all shifts (in their spread), and how much lower the second best must be. */
    const val MIN_STRENGTH = 2.6
    const val MAX_SECOND = 0.7
    /** One line counts at most this many dB, so one loud entry does not outvote the rest. */
    private const val CLIP_DB = 12.0

    /**
     * [times] song time (ms) of each value in [levels] (dB, from [VoiceBand]), increasing; [starts] the line starts of the
     * words (ms, song time). Null when no shift stands out.
     */
    fun find(times: DoubleArray, levels: DoubleArray, starts: List<Long>, debug: ((String) -> Unit)? = null): Estimate? {
        if (times.size < 50) return null
        val t0 = times.first()
        val n = floor((times.last() - t0) / STEP_MS).toInt() + 1
        // the values on an even grid (a gap in them stays a gap: NaN), and running sums for the mean of any stretch
        val grid = DoubleArray(n) { Double.NaN }
        var k = 0
        for (i in 0 until n) {
            val t = t0 + i * STEP_MS
            while (k + 1 < times.size && times[k + 1] <= t) k++
            if (k + 1 < times.size && times[k + 1] - times[k] <= 3 * STEP_MS) {
                val f = (t - times[k]) / (times[k + 1] - times[k])
                grid[i] = levels[k] + (levels[k + 1] - levels[k]) * f.coerceIn(0.0, 1.0)
            }
        }
        val sum = DoubleArray(n + 1)
        val cnt = IntArray(n + 1)
        for (i in 0 until n) {
            sum[i + 1] = sum[i] + if (grid[i].isNaN()) 0.0 else grid[i]
            cnt[i + 1] = cnt[i] + if (grid[i].isNaN()) 0 else 1
        }
        fun mean(fromMs: Double, toMs: Double): Double? {
            val a = ((fromMs - t0) / STEP_MS).toInt()
            val b = ((toMs - t0) / STEP_MS).toInt()
            if (a < 0 || b > n || b <= a) return null
            val c = cnt[b] - cnt[a]
            if (c < (b - a) * 3 / 4) return null
            return (sum[b] - sum[a]) / c
        }
        // the starts that could be heard at every shift
        val use = starts.filter { it - RANGE_MS - BEFORE_MS >= t0 && it + RANGE_MS + AFTER_MS <= times.last() }
        if (use.size < MIN_LINES) return null
        val shifts = (-RANGE_MS..RANGE_MS step STEP_MS).toList()
        val score = DoubleArray(shifts.size)
        var lines = Int.MAX_VALUE
        for ((j, d) in shifts.withIndex()) {
            var s = 0.0
            var m = 0
            for (st in use) {
                val at = st + d.toDouble()
                val before = mean(at - BEFORE_MS, at) ?: continue
                val after = mean(at, at + AFTER_MS) ?: continue
                s += (after - before).coerceIn(-CLIP_DB, CLIP_DB)
                m++
            }
            lines = minOf(lines, m)
            score[j] = if (m == 0) 0.0 else s / m
        }
        if (lines < MIN_LINES) return null
        val best = score.indices.maxBy { score[it] }
        val sorted = score.sorted()
        val med = sorted[sorted.size / 2]
        val spread = score.map { abs(it - med) }.sorted()[score.size / 2] * 1.4826
        if (spread <= 1e-9) return null
        val strength = (score[best] - med) / spread
        // the best a little away from it (not its own slope)
        val far = score.indices.filter { abs(shifts[it] - shifts[best]) >= 300 }
        val second = far.maxOfOrNull { score[it] } ?: med
        debug?.invoke("lines $lines best ${shifts[best]} strength %.1f second %.2f".format(strength, (second - med) / (score[best] - med)) +
            " | " + shifts.indices.filter { it % 10 == 0 }.joinToString(" ") { "${shifts[it]}:%.2f".format(score[it]) })
        if (strength < MIN_STRENGTH || (second - med) > MAX_SECOND * (score[best] - med)) return null
        // between the steps: the top of a parabola through the best and its neighbours
        var shift = shifts[best].toDouble()
        if (best in 1 until score.size - 1) {
            val a = score[best - 1]
            val b = score[best]
            val c = score[best + 1]
            val den = a - 2 * b + c
            if (den < 0) shift += STEP_MS * 0.5 * (a - c) / den
        }
        return Estimate(shift, strength, lines)
    }
}
