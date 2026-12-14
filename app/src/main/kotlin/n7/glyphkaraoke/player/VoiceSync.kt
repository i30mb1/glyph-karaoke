package n7.glyphkaraoke.player

import android.os.SystemClock
import android.util.Log
import kotlin.math.abs
import n7.glyphkaraoke.BuildConfig
import n7.glyphkaraoke.beat.BeatListener
import n7.glyphkaraoke.beat.ShiftFinder
import n7.glyphkaraoke.lyrics.Lyrics

/**
 * Puts the words on the voice by itself, with nothing to set (owner, 14.12.2026): while «В такт музыке» listens to the sound,
 * every [EVERY_MS] the voice band of the last [WINDOW_MS] ([BeatListener.VoiceTrace]) is laid against the line starts of the
 * words ([ShiftFinder]). Two estimates in a row that agree move the words; a shift under [MIN_SHIFT_MS] is left alone (the
 * estimate is not finer than that). Each track keeps its shift while the app runs, so the next time it starts right.
 *
 * The sound is timed by `elapsedRealtime`, the words by the song: every [push] notes where the song is at that moment, and a
 * value heard is placed by the note just before it. Main thread.
 */
object VoiceSync {
    private class Note(val at: Long, val pos: Double, val key: String, val speed: Double)

    private const val TAG = "VoiceSync"
    const val EVERY_MS = 5000L
    const val WINDOW_MS = 45_000L
    /** The estimate is not finer than about this, and a smaller shift is not seen anyway. */
    const val MIN_SHIFT_MS = 150.0
    /** Two estimates that differ by more than this do not agree. */
    const val AGREE_MS = 150.0
    private const val MAX_TRACKS = 200

    private val notes = ArrayDeque<Note>()
    private var lastRun = 0L
    private var lastEstimate: Pair<String, Double>? = null
    private val shifts = object : LinkedHashMap<String, Double>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Double>?) = size > MAX_TRACKS
    }

    /** How much later the words go than they say, ms, for the track with [key] (0: none found). */
    fun shiftFor(key: String): Double = shifts[key] ?: 0.0

    /** The player as it is now, and the words of its track; looks again every [EVERY_MS]. */
    fun push(playback: Playback?, lyrics: Lyrics?, lyricsKey: String?) {
        val now = SystemClock.elapsedRealtime()
        if (playback == null || !playback.playing) return
        val key = playback.track.key
        val last = notes.lastOrNull()
        if (last == null || now - last.at >= 300 || last.key != key) {
            notes.addLast(Note(now, playback.positionAt(now), key, (if (playback.speed > 0f) playback.speed else 1f).toDouble()))
        }
        while (notes.isNotEmpty() && now - notes.first().at > WINDOW_MS + 5000) notes.removeFirst()
        if (now - lastRun < EVERY_MS) return
        lastRun = now
        val synced = lyrics as? Lyrics.Synced ?: return
        if (lyricsKey != key) return
        look(key, synced, now)
    }

    private fun look(key: String, lyrics: Lyrics.Synced, now: Long) {
        val (at, levels) = BeatListener.VoiceTrace.since(now - WINDOW_MS)
        if (at.isEmpty()) return
        val times = ArrayList<Double>(at.size)
        val vals = ArrayList<Double>(at.size)
        var n = 0
        val list = notes.toList()
        for (i in at.indices) {
            // the note just before this value, of this track, not long before (paused or another track in between: left out)
            while (n + 1 < list.size && list[n + 1].at <= at[i]) n++
            val note = list.getOrNull(n) ?: continue
            if (note.at > at[i] || note.key != key || at[i] - note.at > 2000) continue
            // a jump between this note and the next (a seek): the values in between are not placed
            val next = list.getOrNull(n + 1)
            if (next != null && next.key == key && abs((next.pos - note.pos) - (next.at - note.at) * note.speed) > 300) continue
            val pos = note.pos + (at[i] - note.at) * note.speed
            if (times.isNotEmpty() && pos <= times.last()) continue
            times += pos
            vals += levels[i]
        }
        val starts = lyrics.lines.filter { it.text.isNotBlank() }.map { it.s }
        val e = ShiftFinder.find(times.toDoubleArray(), vals.toDoubleArray(), starts) { if (BuildConfig.DEBUG) Log.d(TAG, it) }
        val before = lastEstimate
        lastEstimate = e?.let { key to it.shiftMs }
        if (e == null || before == null || before.first != key || abs(before.second - e.shiftMs) > AGREE_MS) {
            if (BuildConfig.DEBUG) Log.d(TAG, "$key: ${e?.let { "%.0f ms (strength %.1f, %d lines), waiting for a second one".format(it.shiftMs, it.strength, it.lines) } ?: "nothing stands out"}")
            return
        }
        val target = (before.second + e.shiftMs) / 2
        val want = if (abs(target) < MIN_SHIFT_MS) 0.0 else target
        val had = shiftFor(key)
        if (abs(want - had) < MIN_SHIFT_MS) return
        shifts[key] = want
        if (BuildConfig.DEBUG) Log.d(TAG, "$key: the words move %.0f ms later (were %.0f)".format(want, had))
    }
}
