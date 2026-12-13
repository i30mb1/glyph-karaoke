package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import n7.glyph.ui.toy.ToyEngine
import n7.glyph.ui.toy.ToySensors
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo

/** What the player reports. [positionMs] is where the song is at the moment of the call. */
data class PlayerState(
    val access: Boolean,
    val track: TrackInfo?,
    val playing: Boolean,
    val positionMs: Double,
    val speed: Float = 1f,
)

/** What the toy shows. */
enum class ToyMode { NO_ACCESS, IDLE, LOADING, LYRICS, NO_LYRICS, PAUSED }

/**
 * The Glyph Karaoke toy: the words of the playing song on the matrix. The host feeds it the player ([sync]) and the lyrics
 * ([setLyrics]); between syncs the engine moves the song position on by itself, so it never reads a clock.
 * Long press asks the host to play or pause the player ([onToggle]).
 */
class KaraokeEngine(
    private var options: SongOptions = SongOptions(),
    private val onToggle: () -> Unit = {},
) : ToyEngine {

    override val sensors: ToySensors get() = ToySensors.NONE

    /** Taken off the player position before drawing: positive shows the words later (the sound is late over Bluetooth). */
    var offsetMs = 0.0

    /** Bought Supporter: a heart fills the matrix when the words of a song are over, and three more interludes. */
    var supporter = false
        set(v) {
            if (v == field) return
            field = v
            rebuild()
        }

    var mode = ToyMode.NO_ACCESS
        private set

    // The beat: a count of beats that runs on by itself at about [beatPeriod] and is pulled onto every beat heard ([kick]).
    private var beatCount = 0.0
    private var beatPeriod = 500.0
    private var lastKick = Double.NEGATIVE_INFINITY
    private val dueKicks = ArrayDeque<Double>()

    /** How loud the music is, 0..1: the pause animations are dimmer when it is quiet. */
    var beatLevel = 1.0

    /**
     * A beat was heard; its sound reaches the ear in [delayMs] (it can be negative: already late). [periodMs]: the time
     * between beats lately, for the count to run on until the next one.
     */
    fun kick(delayMs: Double, periodMs: Double) {
        beatPeriod = periodMs.coerceIn(250.0, 1200.0)
        dueKicks.addLast(clock + delayMs)
    }

    private fun beatOn() = clock - lastKick < BEAT_LOST_MS

    private fun stepBeat(dtMs: Long) {
        if (beatOn()) beatCount += dtMs / beatPeriod
        while (dueKicks.isNotEmpty() && dueKicks.first() <= clock) {
            val at = dueKicks.removeFirst()
            val since = (clock - at) / beatPeriod
            val atKick = beatCount - since
            // on the beat: a little forward when it came late in the beat, back to the start of the same one when early;
            // the whole count never goes down, so a dancer's pose never flicks back
            val snapped = when {
                !beatOn() -> floor(beatCount) + 1
                atKick - floor(atKick) > 0.5 -> ceil(atKick)
                else -> floor(atKick)
            }
            beatCount = snapped + since
            lastKick = at
        }
    }

    /** The beat at the frame drawn now; null when none was heard lately (the scenes then keep 120 BPM). */
    internal fun beatNow(): BeatNow? =
        if (player.playing && beatOn()) BeatNow(beatCount, beatPeriod, beatLevel) else null

    private var player = PlayerState(access = false, track = null, playing = false, positionMs = 0.0)
    private var pos = 0.0
    private var clock = 0.0
    private var songKey: String? = null
    private var lyrics: Lyrics? = null
    private var song: Song? = null

    /** True once lyrics (or the news that there are none) are set for the current track. */
    val hasLyrics: Boolean get() = lyrics != null

    fun sync(state: PlayerState) {
        if (state.track?.key != player.track?.key) { lyrics = null; song = null; songKey = state.track?.key }
        // a jump in the song (seek, the next verse) cross-fades like any other change
        if (abs(state.positionMs - pos) > 1500) crossFade()
        player = state
        pos = state.positionMs
        updateMode()
    }

    /** Lyrics of [track]; null while they are being fetched. Ignored when the player has moved on to another track. */
    fun setLyrics(track: TrackInfo, lyrics: Lyrics?) {
        if (track.key != player.track?.key) return
        this.lyrics = lyrics
        val options = options.copy(supporter = supporter)
        song = when (lyrics) {
            null -> null
            is Lyrics.Synced -> Song.build(SongSource(track.title, track.artist, songEnd(track, lyrics), lyrics.lines), options.copy(wordSync = lyrics.wordSync && options.wordSync))
            // no words: the title once, then interludes back to back
            Lyrics.Untimed, Lyrics.NotFound -> Song.build(SongSource(track.title, track.artist, songEnd(track, null), emptyList()), options)
        }
        updateMode()
    }

    fun setOptions(options: SongOptions) {
        if (options == this.options) return
        this.options = options
        rebuild()
    }

    private fun rebuild() {
        player.track?.let { t -> lyrics?.let { setLyrics(t, it) } }
    }

    private fun songEnd(track: TrackInfo, lyrics: Lyrics.Synced?): Long {
        val last = lyrics?.lines?.maxOfOrNull { (it.e ?: it.s) + 3000 } ?: 0
        return maxOf(track.durationMs, last, if (track.durationMs > 0) 0 else 10 * 60_000L)
    }

    private fun updateMode() {
        mode = when {
            !player.access -> ToyMode.NO_ACCESS
            player.track == null -> ToyMode.IDLE
            !player.playing -> ToyMode.PAUSED
            lyrics == null -> ToyMode.LOADING
            lyrics is Lyrics.Synced -> ToyMode.LYRICS
            else -> ToyMode.NO_LYRICS
        }
    }

    override fun onLongPress() = onToggle()

    override fun frame(dtMs: Long): IntArray {
        clock += dtMs
        if (player.playing) pos += dtMs * (if (player.speed > 0f) player.speed else 1f)
        stepBeat(dtMs)
        return toInts(draw())
    }

    override fun still(): IntArray = toInts(draw())

    // What was on the matrix: when the mode or the song changes, it fades out under the new picture instead of a cut.
    private var last = FloatArray(625)
    private var fadeFrom: FloatArray? = null
    private var fadeAt = 0.0
    private var shown: Any? = null

    private fun crossFade() {
        fadeFrom = last.copyOf()
        fadeAt = clock
    }

    private fun draw(): FloatArray {
        val now = Pair(mode, song)
        if (now != shown) { if (shown != null) crossFade(); shown = now }
        val out = drawMode()
        val from = fadeFrom
        if (from != null) {
            val k = (clock - fadeAt) / FADE_MS
            if (k >= 1 || k < 0) fadeFrom = null
            else for (i in out.indices) out[i] = max(out[i] * min(1.0, k * 1.5).toFloat(), from[i] * (1 - k).toFloat())
        }
        last = out
        return out
    }

    private fun drawMode(): FloatArray {
        val s = song
        return when (mode) {
            ToyMode.NO_ACCESS -> drawNoAccess()
            ToyMode.IDLE -> drawIdle()
            ToyMode.LOADING -> Buf().also { comet(it, clock, 1.0); it.sprite(NOTE, 9, 7, 0.35) }.a
            ToyMode.LYRICS, ToyMode.NO_LYRICS -> s?.let(::drawSong) ?: FloatArray(625)
            ToyMode.PAUSED -> drawPaused(s)
        }
    }

    private fun drawSong(s: Song): FloatArray {
        val t = pos - offsetMs
        // before the song or past its end (the player runs on a little): the breathing note, never a dark matrix
        if (t < 0 || t >= s.end) return drawIdle()
        val out = s.frameAt(t, beatNow())
        val end = s.items.lastOrNull()?.e ?: return out
        if (supporter && t >= end && t < end + THANKS_MS) {
            val b = Buf()
            pict(Pic.HEART, b, t - end, THANKS_MS)
            for (i in out.indices) if (b.a[i] > out[i]) out[i] = b.a[i]
        }
        return out
    }

    private fun drawIdle(): FloatArray {
        val b = Buf()
        val v = 0.25 + 0.75 * (0.5 + 0.5 * sin(clock / 2400 * 2 * PI - PI / 2))
        b.sprite(NOTE, 9, 7, v)
        return b.a
    }

    private fun drawNoAccess(): FloatArray {
        val b = Buf()
        b.sprite(LOCK, 9, 1, 0.8)
        val text = "OPEN APP"
        val w = Font.width(text)
        val x = 25 - ((clock / 1000 * 16).toInt() % (w + 25))
        Font.draw(b, text, x, 10, 1.0)
        return b.a
    }

    private fun drawPaused(s: Song?): FloatArray {
        val out = s?.frameAt(pos - offsetMs) ?: FloatArray(625)
        for (i in out.indices) out[i] *= 0.3f
        if ((clock % 1000) < 600) {
            val b = Buf()
            b.sprite(PAUSE, 10, 18, 0.9)
            for (i in out.indices) if (b.a[i] > out[i]) out[i] = b.a[i]
        }
        return out
    }

    private fun toInts(f: FloatArray) = IntArray(f.size) { (f[it].coerceIn(0f, 1f) * MAX).roundToInt() }

    companion object {
        const val MAX = 4095
        private const val THANKS_MS = 1700.0
        private const val FADE_MS = 350.0

        /** No beat heard this long (a break, a quiet song, the switch off): the pauses run as drawn again. */
        const val BEAT_LOST_MS = 2500.0

        private val NOTE = listOf(
            "....###",
            "...####",
            "..##..#",
            "..#...#",
            "..#...#",
            "..#...#",
            "..#..##",
            "###.###",
            "###.###",
            "###....",
        )
        private val LOCK = listOf(
            "..###..",
            ".#...#.",
            ".#...#.",
            "#######",
            "###.###",
            "#######",
        )
        private val PAUSE = listOf("##.##", "##.##", "##.##", "##.##")
    }
}
