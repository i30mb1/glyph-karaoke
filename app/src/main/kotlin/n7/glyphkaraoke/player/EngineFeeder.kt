package n7.glyphkaraoke.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import n7.glyphkaraoke.Settings
import n7.glyphkaraoke.beat.BeatListener
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.game.PlayerState
import n7.glyphkaraoke.game.Song

/**
 * Keeps a [KaraokeEngine] in step with the player: the track, play/pause and the lyrics as they change, and the position
 * once a second (players report it only on play, pause and seek; between those the engine moves it on itself). Main thread.
 */
class EngineFeeder(context: Context, private val engine: KaraokeEngine) {
    private val app = context.applicationContext
    private val settings = Settings(app)
    private val supporter = n7.glyph.ui.support.Supporter.state(app)
    private val main = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null
    private var lyricsKey: Any? = null

    /** Where the sound went at the last [push] (asked once a second, not on every hit). */
    private var bluetoothNow = false

    /**
     * Every hit heard goes to the engine at once, to land when its sound reaches the ear: the hit is seen about
     * [HEARD_LATE_MS] after it starts, and the sound leaves the speaker (or Bluetooth) later still.
     */
    private val beat = BeatListener.Listener { at, hit, periodMs, level, drums ->
        if (!settings.beatSync) return@Listener
        engine.beatLevel = level
        val out = if (bluetoothNow) Settings.BT_DELAY_MS else SPEAKER_MS
        val delay = out - HEARD_LATE_MS - (SystemClock.elapsedRealtime() - at)
        if (hit) engine.kick(delay, periodMs)
        engine.drums(delay, drums.clap, drums.drop, drums.off, drums.breakMs)
        if (drums.drop || drums.off) Karaoke.state.value.playback?.let { p ->
            val pos = p.positionAt(at).toLong()
            if (drums.drop) DropMemory.drop(p.track.key, pos) else DropMemory.takeBack(p.track.key, pos)
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            push()
            main.postDelayed(this, RESYNC_MS)
        }
    }

    fun start() {
        if (scope != null) return
        Karaoke.start(app)
        // the pictures it shows go to the collection
        engine.onDiscovery = { n7.glyphkaraoke.PictureBook.discover(app, it) }
        engine.onPicture = { pic, look, word -> n7.glyphkaraoke.PictureBook.saw(app, pic, look, word) }
        // the looks of the pictures go on from song to song, the same on every surface
        engine.looks = n7.glyphkaraoke.PictureBook.shelf(app)
        // heard only with "Move to the beat" on: nobody else starts the listening
        engine.spectrum = BeatListener::spectrum
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = s
        s.launch { Karaoke.state.collect { push() } }
        BeatListener.listen(beat, true)
        main.postDelayed(tick, RESYNC_MS)
    }

    fun stop() {
        scope?.cancel() ?: return
        scope = null
        engine.onPicture = { _, _, _ -> }
        engine.onDiscovery = {}
        main.removeCallbacks(tick)
        BeatListener.listen(beat, false)
        BeatListener.hold(app, this, false)
        Karaoke.stop()
    }

    /** Settings changed on the app screen. */
    fun reloadSettings() = push()

    private fun push() {
        engine.supporter = supporter.owned
        // the toy and the widgets hear of a changed setting here, within a second; the same options change nothing
        engine.setOptions(settings.options())
        val st = Karaoke.state.value
        val p = st.playback
        engine.sync(
            PlayerState(
                access = NowPlaying.hasAccess(app),
                track = p?.track,
                playing = p?.playing == true,
                positionMs = p?.positionAt(SystemClock.elapsedRealtime()) ?: 0.0,
                speed = p?.speed ?: 1f,
            ),
        )
        val track = p?.track
        // before the words: they are built with it
        if (track != null && st.coverFor == track.key) engine.setCover(track.key, st.cover)
        if (track != null && st.lyricsFor?.key == track.key) {
            // a new Song is built only when the lyrics themselves change
            val key = track.key to st.lyrics
            if (key != lyricsKey || !engine.hasLyrics && st.lyrics != null) {
                lyricsKey = key
                engine.setLyrics(track, st.lyrics)
            }
            bluetoothNow = NowPlaying.bluetoothOutput(app)
            // Bluetooth's own delay, and how far the words are off the voice heard (none found: 0)
            engine.offsetMs = settings.delayMs(bluetoothNow) + VoiceSync.shiftFor(track.key)
        }
        if (settings.beatSync) VoiceSync.push(p, st.lyrics, st.lyricsFor?.key)
        // the beat, heard only while music plays and the owner turned it on
        BeatListener.hold(app, this, settings.beatSync && p?.playing == true)
    }

    companion object {
        private val ui = Handler(Looper.getMainLooper())
        private val songs = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        /** For [KaraokeEngine]: build songs on a background thread, hand them over on the main thread. */
        val background: (() -> Song?, (Song?) -> Unit) -> Unit = { job, done ->
            songs.launch {
                val s = job()
                ui.post { done(s) }
                s?.let(n7.glyphkaraoke.game.PicTime::warm)
            }
        }

        /** Loads the pictures before the first screen or song asks for them: some hundreds of looks, long on the main thread. */
        fun warmUp() { songs.launch { n7.glyphkaraoke.game.PIC_LOOKS.size } }

        private const val RESYNC_MS = 1000L
        /** From the output mix to the phone's speaker. */
        const val SPEAKER_MS = 40.0
        /** A hit is seen once the 21 ms window holds it: about this long after it starts. */
        const val HEARD_LATE_MS = 15.0
    }
}
