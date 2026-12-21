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
 *
 * [build] runs the building of a song (tens of ms on a phone, and the screen and the widget each have an engine): the app
 * runs the job on a background thread and hands the result back on the main thread; by default it is built at once. The
 * song on the matrix stays until the new one is ready.
 */
class KaraokeEngine(
    private var options: SongOptions = SongOptions(),
    private val onToggle: () -> Unit = {},
    private val build: (job: () -> Song?, done: (Song?) -> Unit) -> Unit = { job, done -> done(job()) },
) : ToyEngine {

    override val sensors: ToySensors get() = ToySensors.NONE

    /** Taken off the player position before drawing: positive shows the words later (the sound is late over Bluetooth). */
    var offsetMs = 0.0

    /** Bought "Угостить кофе": a finale fills the matrix when the words of a song are over ([Finale], each song its own). */
    var supporter = false

    /** Which looks of each picture the last songs showed, shared by the app's engines; null: every song starts afresh. */
    var looks: LookShelf? = null

    var mode = ToyMode.NO_ACCESS
        private set

    // The beat: a count of beats that runs on by itself at about [beatPeriod] and is pulled onto every beat heard ([kick]).
    private var beatCount = 0.0
    private var beatPeriod = 500.0
    private var lastKick = Double.NEGATIVE_INFINITY
    private val dueKicks = ArrayDeque<Double>()

    /** The equalizer of the sound heard right now ([n7.glyphkaraoke.beat.BandMeter]), asked every frame; null: none. */
    var spectrum: () -> FloatArray? = { null }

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

    private val drops = DropShow()

    /**
     * The drums besides the beat ([n7.glyphkaraoke.beat.DrumEar]), their sound at the ear in [delayMs]: a [clap], the [drop] (or
     * [off]: the last one was none after all), and how long the bass has been away ([breakMs], 0 while it plays).
     */
    fun drums(delayMs: Double, clap: Boolean, drop: Boolean, off: Boolean, breakMs: Double) {
        // the first bass of a song that follows another without a gap is its start, not a drop
        drops.heard(clock + delayMs, clap, drop && pos > DROP_FROM_MS, off, breakMs)
    }

    /** The beat the words of the current song were laid on (lines without word times); null: by syllables. */
    private var wordGrid: BeatGrid? = null
    private var gridAt = Double.NEGATIVE_INFINITY
    /** The tempo heard lately and since when it holds. */
    private var heldPeriod = 0.0
    private var heldSince = 0.0

    /**
     * A song whose lines have no word times is built again on the beat once a steady one is heard, and again when the tempo
     * moves by more than 4 % or the beat by more than an eighth of it. The tempo heard wanders (400..560 ms within one song), and a
     * song built again on every turn of it swam all the time (owner, 16.12.2026: "it all lags"): a tempo counts only once it has
     * held for a while, and the words are laid anew seldom, between two words ([settle]). A beat lost keeps the last one. The
     * grid is the beat count's own, in song time: its last beat was [BeatNow.phase] of a period ago.
     */
    private fun regrid() {
        val l = lyrics as? Lyrics.Synced ?: return
        if (l.wordSync && options.wordSync) return
        val b = beatNow() ?: return
        if (heldPeriod == 0.0 || abs(b.periodMs / heldPeriod - 1) > 0.04) { heldPeriod = b.periodMs; heldSince = clock }
        if (clock - heldSince < (if (wordGrid == null) HELD_FIRST_MS else HELD_MS)) return
        val g = BeatGrid(b.periodMs, pos - offsetMs - b.phase * b.periodMs)
        val old = wordGrid
        if (old != null) {
            val dp = abs(g.periodMs / old.periodMs - 1)
            val d = ((g.anchorMs - old.anchorMs) % g.periodMs + g.periodMs) % g.periodMs
            if (dp <= 0.04 && minOf(d, g.periodMs - d) <= g.periodMs / 8) return
        }
        if (old != null && clock - gridAt < REGRID_MS) return
        wordGrid = g
        gridAt = clock
        rebuild(relaid = true)
    }

    /** The song with its words laid on the beat anew, waiting for a moment when the change is not seen. */
    private var relaidSong: Song? = null

    /** Takes over [relaidSong] when both songs show the same word, or neither shows anything of its own: no jump, no cross-fade. */
    private fun settle() {
        val new = relaidSong ?: return
        val old = song
        val t = pos - offsetMs
        if (old != null) {
            fun word(s: Song) = s.items.firstOrNull { t >= it.s && t < it.e }
            fun busy(s: Song) = s.fx.any { it.type == FxType.PICT && t >= it.s && t < it.e }
            val a = word(old)
            val b = word(new)
            if (a?.line != b?.line || a?.raw != b?.raw || a == null && (busy(old) || busy(new))) return
        }
        relaidSong = null
        song = new
        if (shown != null) shown = Pair(mode, song)
    }

    private fun beatOn() = clock - lastKick < BEAT_LOST_MS

    /** Beats the count is still to gain (+) or lose (-) to sit on the last beat heard: made up over the next frames. */
    private var beatErr = 0.0

    /**
     * The count always runs, at the last tempo heard (120 BPM before any), so the pause animations never jump when a beat is
     * found or lost. A beat heard pulls it onto itself: a little forward when it came late in the beat, back to the start of
     * the same one when early, but not at once (that jerked every picture on every beat): the count runs up to twice as
     * fast or down to half as fast till it is there, so it never jumps and never runs back.
     */
    private fun stepBeat(dtMs: Long) {
        val even = dtMs / beatPeriod
        val fix = (beatErr * min(1.0, dtMs / CATCH_MS)).coerceIn(-even / 2, even)
        beatCount += even + fix
        beatErr -= fix
        while (dueKicks.isNotEmpty() && dueKicks.first() <= clock) {
            val at = dueKicks.removeFirst()
            val since = (clock - at) / beatPeriod
            val atKick = beatCount + beatErr - since
            val target = (if (atKick - floor(atKick) > 0.5) ceil(atKick) else floor(atKick)) + since
            beatErr = target - beatCount
            lastKick = at
        }
    }

    /** The beat heard at the frame drawn now; null when none was heard lately. */
    internal fun beatNow(): BeatNow? =
        if (player.playing && beatOn()) BeatNow(beatCount, beatPeriod, beatLevel) else null

    /** The beat the pauses move to: the one heard, else the count running on at its own pace, full bright. */
    internal fun animBeat(): BeatNow? =
        if (player.playing) BeatNow(beatCount, beatPeriod, if (beatOn()) beatLevel else 1.0) else null

    private var player = PlayerState(access = false, track = null, playing = false, positionMs = 0.0)
    private var pos = 0.0
    internal val position: Double get() = pos
    /** How far [pos] is still from the player's own position. */
    private var posErr = 0.0
    private var clock = 0.0
    private var songKey: String? = null
    private var lyrics: Lyrics? = null
    private var song: Song? = null

    /** True once lyrics (or the news that there are none) are set for the current track, or their song is being built. */
    val hasLyrics: Boolean get() = lyrics != null || building

    private var building = false
    private var buildGen = 0

    fun sync(state: PlayerState) {
        if (state.track?.key != player.track?.key) { lyrics = null; song = null; songKey = state.track?.key; wordGrid = null; relaidSong = null; heldPeriod = 0.0; buildGen++; building = false; drops.reset() }
        // a jump in the song (seek, the next verse) cross-fades like any other change
        val off = state.positionMs - pos
        if (abs(off) > 1500) crossFade()
        // the player's position comes between two frames, once a second: set at once, that frame jumped by up to two steps. A small
        // difference is taken over little by little ([frame]); another track, a start or a real jump at once.
        val runs = player.playing && state.playing && state.track?.key == player.track?.key
        player = state
        if (runs && abs(off) <= EASE_MS) posErr = off else { pos = state.positionMs; posErr = 0.0 }
        updateMode()
    }

    // The album cover of the track [coverKey] (null: it has none) and the last lyrics asked for, to build them again with it.
    private var coverKey: String? = null
    private var coverNow: Cover? = null
    private var asked: Pair<TrackInfo, Lyrics?>? = null

    /**
     * The album cover of the track [trackKey], or null when it has none. It opens the song ([FxType.COVER]); a cover that comes
     * after the words is built in while the start of the song is still to come, never later (a new song cross-fades).
     */
    fun setCover(trackKey: String, cover: Cover?) {
        if (trackKey == coverKey && cover === coverNow) return
        coverKey = trackKey
        coverNow = cover
        val (t, l) = asked ?: return
        if (t.key == trackKey && t.key == player.track?.key && l != null && pos - offsetMs < Cover.SHOW_MS) setLyrics(t, l)
    }

    /** Lyrics of [track]; null while they are being fetched. Ignored when the player has moved on to another track. */
    fun setLyrics(track: TrackInfo, lyrics: Lyrics?) = setLyrics(track, lyrics, relaid = false)

    private fun setLyrics(track: TrackInfo, lyrics: Lyrics?, relaid: Boolean) {
        if (track.key != player.track?.key) return
        asked = track to lyrics
        // the job reads only what is captured here: it may run on another thread
        val options = options
        val grid = wordGrid
        val cover = if (coverKey == track.key) coverNow else null
        val shelf = looks
        val shown = shelf?.startFor(track.key) ?: emptyMap()
        val end = songEnd(track, lyrics as? Lyrics.Synced)
        val gen = ++buildGen
        building = true
        build({
            when (lyrics) {
                null -> null
                // lines without word times go on the beat heard, if there is one
                is Lyrics.Synced -> Song.build(SongSource(track.title, track.artist, end, lyrics.lines, cover),
                    options.copy(wordSync = lyrics.wordSync && options.wordSync, grid = if (lyrics.wordSync && options.wordSync) null else grid,
                        shown = shown))
                // no words: the title once, then interludes back to back
                Lyrics.Untimed, Lyrics.NotFound, Lyrics.Unavailable -> Song.build(SongSource(track.title, track.artist, end, emptyList(), cover), options.copy(shown = shown))
            }
        }) { built ->
            // a newer song was asked for, or the player moved on
            if (gen != buildGen || track.key != player.track?.key) return@build
            building = false
            if (built != null) shelf?.ended(track.key, built.shownAfter)
            this.lyrics = lyrics
            if (relaid && built != null && song != null) relaidSong = built else { song = built; relaidSong = null }
            updateMode()
        }
    }

    /** [now] false: the song on the matrix stays as it was built, the next one gets the new options. */
    fun setOptions(options: SongOptions, now: Boolean = true) {
        if (options == this.options) return
        this.options = options
        if (now) rebuild()
    }

    private fun rebuild(relaid: Boolean = false) {
        player.track?.let { t -> lyrics?.let { setLyrics(t, it, relaid) } }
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

    /**
     * A word with a picture came up while the song played: its picture, which look ([PIC_LOOKS]) and the word as shown. Once
     * per word, from [frame] only (a matrix someone sees), not from [still]. For the collection of pictures.
     */
    var onPicture: (pic: Pic, look: Int, word: String) -> Unit = { _, _, _ -> }
    private var pictured: Any? = null

    override fun frame(dtMs: Long): IntArray {
        clock += dtMs
        if (player.playing) {
            val part = posErr * min(1.0, dtMs / EASE_OVER_MS)
            pos += dtMs * (if (player.speed > 0f) player.speed else 1f) + part
            posErr -= part
        }
        stepBeat(dtMs)
        drops.step(clock, dtMs, beatCount)
        regrid()
        settle()
        val out = toInts(draw())
        notePicture()
        return out
    }

    internal var onDiscovery: (String) -> Unit = {}
    private var discovered: ShowCue? = null

    private fun notePicture() {
        val s = song ?: return
        if (mode != ToyMode.LYRICS || !s.opt.fx) return
        val t = pos - offsetMs
        // Record only art that has made it past its transition during actual playback.
        if (s.opt.show != null && player.playing && t < s.end && (!supporter || t < (s.items.lastOrNull()?.e ?: 0))) {
            val cue = s.fx.firstOrNull {
                it.cue != null && t < it.e && t >= it.s + min(550.0, (it.e - it.s) * .60)
            }?.cue
            if (cue != null && cue !== discovered) {
                discovered = cue
                cue.discoveries().forEach(onDiscovery)
            }
        }
        val it = s.items.firstOrNull { t >= it.s && t < it.e } ?: return
        val pic = it.pic ?: return
        if (it === pictured) return
        pictured = it
        onPicture(pic, it.pv, it.text)
    }

    override fun still(): IntArray { pos += posErr; posErr = 0.0; return toInts(draw()) }

    /**
     * The colour of every cell of the last frame, 0xRRGGBB ([Ink]): for a screen that shows colours; the matrix on the back is
     * white. The same array every time, rewritten by [frame] and [still].
     */
    val colors = IntArray(625) { Ink.WHITE }
    private val lastColors = IntArray(625) { Ink.WHITE }
    private val fadeColors = IntArray(625) { Ink.WHITE }

    // What was on the matrix: when the mode or the song changes, it fades out under the new picture instead of a cut.
    /** Reuse the screen frame for widget previews without advancing the engine or seeking. */
    internal fun previewFrame(): FloatArray = last.copyOf()

    private var last = FloatArray(625)
    private var fadeFrom: FloatArray? = null
    private var fadeAt = 0.0
    private var shown: Any? = null

    private fun crossFade() {
        fadeFrom = last.copyOf()
        lastColors.copyInto(fadeColors)
        fadeAt = clock
    }

    private fun draw(): FloatArray {
        val now = Pair(mode, song)
        if (now != shown) { if (shown != null) crossFade(); shown = now }
        colors.fill(Ink.WHITE)
        val out = drawMode()
        val from = fadeFrom
        if (from != null) {
            val k = (clock - fadeAt) / FADE_MS
            if (k >= 1 || k < 0) fadeFrom = null
            else for (i in out.indices) {
                val a = out[i] * min(1.0, k * 1.5).toFloat()
                val b = from[i] * (1 - k).toFloat()
                colors[i] = Ink.mix(colors[i], a, fadeColors[i], b)
                out[i] = max(a, b)
            }
        }
        last = out
        colors.copyInto(lastColors)
        return out
    }

    private fun drawMode(): FloatArray {
        val s = song
        return when (mode) {
            ToyMode.NO_ACCESS -> drawNoAccess()
            ToyMode.IDLE -> drawIdle()
            ToyMode.LOADING -> shown(Buf().also { comet(it, clock, 1.0); it.ink(Ink.of(Pic.NOTE)) { it.sprite(NOTE, 9, 7, 0.35) } })
            ToyMode.LYRICS, ToyMode.NO_LYRICS -> s?.let(::drawSong) ?: FloatArray(625)
            ToyMode.PAUSED -> drawPaused(s)
        }
    }

    private fun drawSong(s: Song): FloatArray {
        val t = pos - offsetMs
        // before the song or past its end (the player runs on a little): the breathing note, never a dark matrix
        if (t < 0 || t >= s.end) return drawIdle()
        val beat = if (s.opt.show != null && !beatOn()) null else animBeat()
        val out = s.frameAt(t, beat, if (player.playing) spectrum() else null, colors)
        if (s.opt.fx) drops.draw(s, t, clock, beatCount, beatPeriod, out, colors)
        val end = s.items.lastOrNull()?.e ?: return out
        // the song's own picture or flash after its last word is covered by the finale past its end (the finale fades out into
        // what comes next), so it never peeps out after it
        val thanks = s.fx.filter { (it.type == FxType.PICT || it.type == FxType.BURST) && it.s < end + 300 && it.e > end }
            .maxOfOrNull { it.e + 250.0 }?.let { max(it, end + THANKS_MS) } ?: (end + THANKS_MS)
        if (supporter && t >= end && t < thanks) {
            // the finale takes the whole matrix: laid over the song's own picture or animation it made a blob of both (owner,
            // 13.12.2026). It cross-fades in from the last word and back out into whatever the song shows next.
            val b = Buf()
            finale(Finale.of(s.title), b, t - end, thanks - end)
            val w = (min(1.0, (t - end) / 200) * min(1.0, (thanks - t) / 250)).toFloat()
            for (i in out.indices) {
                colors[i] = Ink.mix(colors[i], out[i] * (1 - w), b.c[i], b.a[i] * w)
                out[i] = out[i] * (1 - w) + b.a[i] * w
            }
        }
        return out
    }

    /** [b] as the whole frame, with its colours. */
    private fun shown(b: Buf): FloatArray {
        b.c.copyInto(colors)
        return b.a
    }

    private fun drawIdle(): FloatArray {
        val b = Buf(Ink.of(Pic.NOTE))
        val v = 0.25 + 0.75 * (0.5 + 0.5 * sin(clock / 2400 * 2 * PI - PI / 2))
        b.sprite(NOTE, 9, 7, v)
        return shown(b)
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
        val out = s?.frameAt(pos - offsetMs, ink = colors) ?: FloatArray(625)
        for (i in out.indices) out[i] *= 0.3f
        if ((clock % 1000) < 600) {
            val b = Buf()
            b.sprite(PAUSE, 10, 18, 0.9)
            for (i in out.indices) if (b.a[i] > out[i]) { out[i] = b.a[i]; colors[i] = b.c[i] }
        }
        return out
    }

    private fun toInts(f: FloatArray) = IntArray(f.size) { (f[it].coerceIn(0f, 1f) * MAX).roundToInt() }

    companion object {
        const val MAX = 4095

        /** How long the song of [track] is: as the player says, at least to its last words. */
        internal fun songEnd(track: TrackInfo, lyrics: Lyrics.Synced?): Long {
            val last = lyrics?.lines?.maxOfOrNull { (it.e ?: it.s) + 3000 } ?: 0
            return maxOf(track.durationMs, last, if (track.durationMs > 0) 0 else 10 * 60_000L)
        }
        private const val THANKS_MS = 1700.0

        /** No drop in the first seconds of a song. */
        private const val DROP_FROM_MS = 6000.0

        /** How long a tempo holds before the words are laid on it: the first one, another one; and how seldom that may be, ms. */
        private const val HELD_FIRST_MS = 1500.0
        private const val HELD_MS = 4000.0
        private const val REGRID_MS = 12_000.0

        /** The player's position is this far off at most to be taken over smoothly, and how long that takes, ms. */
        private const val EASE_MS = 400.0
        private const val EASE_OVER_MS = 600.0
        private const val FADE_MS = 350.0

        /** No beat heard this long (a break, a quiet song, the switch off): the pauses run as drawn again. */
        const val BEAT_LOST_MS = 2500.0

        /** A beat heard is caught up with in about this long. */
        private const val CATCH_MS = 150.0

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
