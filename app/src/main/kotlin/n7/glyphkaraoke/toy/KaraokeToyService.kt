package n7.glyphkaraoke.toy

import n7.glyph.ui.toy.ToyEngine
import n7.glyphkaraoke.Settings
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.player.EngineFeeder
import n7.glyphkaraoke.player.NowPlaying

/** The karaoke toy on the Glyph Matrix: declared in AndroidManifest.xml as one `<service>`. */
class KaraokeToyService : GlyphToyService() {
    private var feeder: EngineFeeder? = null

    override fun createEngine(): ToyEngine {
        feeder?.stop()
        val engine = KaraokeEngine(Settings(this).options(), onToggle = NowPlaying::togglePlayPause, build = EngineFeeder.background)
        feeder = EngineFeeder(this, engine).also { it.start() }
        return engine
    }

    override fun onDestroy() {
        feeder?.stop()
        feeder = null
        super.onDestroy()
    }
}
