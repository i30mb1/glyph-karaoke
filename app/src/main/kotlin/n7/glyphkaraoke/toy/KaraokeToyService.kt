package n7.glyphkaraoke.toy

import android.os.SystemClock
import java.time.LocalTime
import n7.glyph.ui.toy.ToyEngine
import n7.glyphkaraoke.Settings
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.player.EngineFeeder
import n7.glyphkaraoke.player.NowPlaying

/** The karaoke toy on the Glyph Matrix: declared in AndroidManifest.xml as one `<service>`. */
class KaraokeToyService : GlyphToyService() {
    private var feeder: EngineFeeder? = null
    private val settings by lazy { Settings(this) }
    private var gainNow = 1f
    private var gainAt = Long.MIN_VALUE

    /** The brightness setting and the hour, looked up once a second: a change on the app screen shows on the matrix at once. */
    override fun gain(): Float {
        val now = SystemClock.uptimeMillis()
        if (now - gainAt >= 1000) {
            gainAt = now
            gainNow = settings.matrixGain(LocalTime.now().hour)
        }
        return gainNow
    }

    override fun createEngine(): ToyEngine {
        feeder?.stop()
        val engine = KaraokeEngine(settings.options(), onToggle = NowPlaying::togglePlayPause, build = EngineFeeder.background)
        feeder = EngineFeeder(this, engine).also { it.start() }
        return engine
    }

    override fun onDestroy() {
        feeder?.stop()
        feeder = null
        super.onDestroy()
    }
}
