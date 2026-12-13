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

    private val tick = object : Runnable {
        override fun run() {
            push()
            main.postDelayed(this, RESYNC_MS)
        }
    }

    fun start() {
        if (scope != null) return
        Karaoke.start(app)
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = s
        s.launch { Karaoke.state.collect { push() } }
        main.postDelayed(tick, RESYNC_MS)
    }

    fun stop() {
        scope?.cancel() ?: return
        scope = null
        main.removeCallbacks(tick)
        BeatListener.hold(app, this, false)
        Karaoke.stop()
    }

    /** Settings changed on the app screen. */
    fun reloadSettings() {
        engine.setOptions(settings.options())
        push()
    }

    private fun push() {
        engine.supporter = supporter.owned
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
        if (track != null && st.lyricsFor?.key == track.key) {
            // a new Song is built only when the lyrics themselves change
            val key = track.key to st.lyrics
            if (key != lyricsKey || !engine.hasLyrics && st.lyrics != null) {
                lyricsKey = key
                engine.setLyrics(track, st.lyrics)
            }
            engine.offsetMs = settings.totalOffset(track.key, NowPlaying.bluetoothOutput(app))
        }
        // the beat, heard only while music plays and the owner turned it on
        BeatListener.hold(app, this, settings.beatSync && p?.playing == true)
        val heard = BeatListener.heard(if (NowPlaying.bluetoothOutput(app)) Settings.BT_DELAY_MS else SPEAKER_MS)
        engine.setBeat(heard?.first, heard?.second ?: 0.0)
    }

    private companion object {
        const val RESYNC_MS = 1000L
        /** From the output mix to the phone's speaker. */
        const val SPEAKER_MS = 40.0
    }
}
