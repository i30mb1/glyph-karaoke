package n7.glyphkaraoke.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Fifteen seconds of a song for a clip to share (owner, 13.12.2026 and 18.12.2026): which ones to propose ([best]) and their frames,
 * one after another ([ClipPlay]). Only the picture: the sound is added by the person in TikTok or Reels.
 */
object ClipPick {
    const val LENGTH_MS = 15_000L
    /** The clip starts this much before the line: the word comes in, not cut in half. */
    const val LEAD_MS = 250L
    /** Before a drop: the pause drawn together, then the burst. */
    private const val BEFORE_DROP_MS = 4000L

    /** Where a clip of [song] can start at the latest. */
    fun last(song: Song): Long = max(0L, song.end - LENGTH_MS)

    /** The starts worth offering: every line, and every drop heard. */
    fun starts(song: Song, drops: List<Long>): List<Long> =
        (song.lineItems.map { it.first().s - LEAD_MS } + drops.map { it - BEFORE_DROP_MS }).map { it.coerceIn(0L, last(song)) }.distinct().sorted()

    /** The start among [starts] nearest to [want]; [want] itself in a song without any. */
    fun near(starts: List<Long>, want: Long): Long = starts.minByOrNull { abs(it - want) } ?: want

    /**
     * The best start: the most chorus, pictures and held words in its fifteen seconds, a little more for one that opens a chorus
     * and for a drop inside; of equal ones the earliest. Without words: before the first drop, else a third into the song.
     */
    fun best(song: Song, drops: List<Long>): Long {
        val all = starts(song, drops)
        if (all.isEmpty()) return min(last(song), song.end / 3)
        val opens = song.lineItems.filterIndexed { i, l -> l.first().chorus && song.lineItems.getOrNull(i - 1)?.first()?.chorus != true }
            .map { (it.first().s - LEAD_MS).coerceIn(0L, last(song)) }.toSet()
        return all.maxBy { a -> // the first of equal ones
            val b = a + LENGTH_MS
            var score = if (a in opens) 3000.0 else 0.0
            for (it in song.items) {
                val sung = min(b, it.e) - max(a, it.s)
                if (sung <= 0) continue
                score += sung * (if (it.chorus) 1.0 else 0.5) + (if (it.pic != null) 400 else 0) + (if (it.held) 200 else 0)
            }
            score + drops.count { it in a + 1000..b - 3000 } * 4000
        }
    }
}

/**
 * The frames of a clip of [song] from [startMs]: the words, pictures and pauses as on the matrix, with the [drops] heard in it. The
 * pauses move at [periodMs] a beat. Ask for times in order ([at]); going back starts it again.
 */
class ClipPlay(private val song: Song, private val startMs: Long, private val drops: List<Long>, private val periodMs: Double) {
    private var show = DropShow()
    private var last = -1.0

    /** The frame [ms] into the clip, 0..1 a cell; its colours into [colors] (0xRRGGBB). */
    fun at(ms: Double, colors: IntArray): FloatArray {
        if (ms < last) { show = DropShow(); last = -1.0 }
        val t = (startMs + ms).coerceIn(0.0, song.end - 1.0)
        val before = if (last < 0) t - 1 else startMs + last
        colors.fill(Ink.WHITE)
        val count = (t - startMs) / periodMs
        val out = song.frameAt(t, BeatNow(count, periodMs), null, colors)
        if (drops.isNotEmpty()) {
            // what was heard then: the bass away for a while, then back
            val next = drops.firstOrNull { it > t }
            val away = if (next != null && next - t < AWAY_MS) AWAY_MS - (next - t) else 0.0
            show.heard(t, clap = false, drop = drops.any { it > before && it <= t }, off = false, breakMs = away)
            show.step(t, (t - before).toLong().coerceAtLeast(0), count)
            show.draw(song, t, t, count, periodMs, out, colors)
        }
        last = ms
        return out
    }

    private companion object { const val AWAY_MS = 9000.0 }
}
