package n7.glyphkaraoke.clip

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import n7.glyph.ui.support.Supporter
import n7.glyphkaraoke.BuildConfig
import n7.glyphkaraoke.PictureBook
import n7.glyphkaraoke.Settings
import n7.glyphkaraoke.beat.BeatListener
import n7.glyphkaraoke.game.ClipPick
import n7.glyphkaraoke.game.ClipPlay
import n7.glyphkaraoke.game.Grid
import n7.glyphkaraoke.game.Ink
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.game.PicTime
import n7.glyphkaraoke.game.Song
import n7.glyphkaraoke.game.SongSource
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import n7.glyphkaraoke.player.DropMemory
import n7.glyphkaraoke.player.Karaoke

/** The song the clip is made of: the one that played when the screen opened; it stays when the player goes on to the next. */
internal class ClipSong(
    val track: TrackInfo,
    val song: Song,
    private val lyrics: Lyrics.Synced?,
    val drops: List<Long>,
    val periodMs: Double,
    val best: Long,
    val last: Long,
    /** What stays still in the clip, as wide as the video. */
    val still: Bitmap,
) {
    val lengthMs: Long = minOf(ClipPick.LENGTH_MS, song.end)
    private val starts = ClipPick.starts(song, drops)

    /** Where the clip starts with the slider at [want]: at the line (or the drop) nearest to it. */
    fun start(want: Long): Long = ClipPick.near(starts, want).coerceIn(0, last)

    /** The line the clip opens with. */
    fun line(start: Long): String? = lyrics?.lines?.firstOrNull { it.text.isNotBlank() && it.s >= start }?.takeIf { it.s < start + lengthMs }?.text

    fun play(start: Long) = ClipPlay(song, start, drops, periodMs)
}

/** Keeps the clip's song, the place chosen and the video being made through a turn or a fold of the phone. */
internal class ClipModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {

    private val _song = MutableStateFlow<ClipSong?>(null)
    val song: StateFlow<ClipSong?> = _song.asStateFlow()

    /** Where the slider stands, ms of the song; null: at the place proposed. Kept with the song it belongs to. */
    private val _want = MutableStateFlow<Long?>(null)
    val want: StateFlow<Long?> = _want.asStateFlow()

    /** How much of the video is made, 0..1; null: none is being made. */
    private val _progress = MutableStateFlow<Float?>(null)
    val progress: StateFlow<Float?> = _progress.asStateFlow()

    private val _failed = MutableStateFlow(false)
    val failed: StateFlow<Boolean> = _failed.asStateFlow()

    /** The video is ready to share; the screen takes it once ([shared]). */
    private val _ready = MutableStateFlow<File?>(null)
    val ready: StateFlow<File?> = _ready.asStateFlow()

    private var making: Job? = null

    init {
        viewModelScope.launch {
            Karaoke.start(app)
            try {
                val state = Karaoke.state.first { s -> s.playback != null && s.lyrics != null && s.lyricsFor?.key == s.playback.track.key }
                load(state.playback!!.track, state.lyrics!!)
            } finally {
                Karaoke.stop()
            }
        }
    }

    private suspend fun load(track: TrackInfo, lyrics: Lyrics) {
        val app = getApplication<Application>()
        val shown = PictureBook.shelf(app).startFor(track.key) // the same looks of the pictures as on the matrix
        val options = Settings(app).options()
        val drops = DropMemory.of(track.key)
        val period = BeatListener.state.value.beat?.periodMs ?: 500.0
        val ready = withContext(Dispatchers.Default) {
            val timed = lyrics as? Lyrics.Synced
            val source = SongSource(track.title, track.artist, KaraokeEngine.songEnd(track, timed), timed?.lines.orEmpty())
            val song = Song.build(source, options.copy(wordSync = timed?.wordSync == true, shown = shown))
            val still = ClipArt.background(app, ClipLayout(runCatching { ClipVideo.width() }.getOrDefault(720)), track.title, track.artist)
            ClipSong(track, song, timed, drops, period, ClipPick.best(song, drops), ClipPick.last(song), still)
        }
        if (saved.get<String>(KEY_SONG) == track.key) _want.value = saved.get<Long>(KEY_WANT)
        _song.value = ready
        withContext(Dispatchers.Default) { PicTime.warm(ready.song) } // else the preview finds them while it draws
    }

    fun place(ms: Long?) {
        _want.value = ms
        saved[KEY_SONG] = _song.value?.track?.key
        saved[KEY_WANT] = ms
    }

    /** Makes the video from [start], in the colours of the pictures when they are on. */
    fun make(start: Long) {
        val s = _song.value ?: return
        if (_progress.value != null) return
        val app = getApplication<Application>()
        val colored = Settings(app).colors(Supporter.owned(app))
        _failed.value = false
        _progress.value = 0f
        making = viewModelScope.launch {
            try {
                _ready.value = withContext(Dispatchers.Default) {
                    val t0 = System.nanoTime()
                    val dir = File(app.cacheDir, "clips").apply { mkdirs() }
                    // the clips shared before are taken by now; one younger than an hour may still be on its way
                    dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 3_600_000 }?.forEach { it.delete() }
                    val file = File(dir, "glyph-karaoke-${System.currentTimeMillis()}.mp4")
                    val l = ClipLayout(s.still.width)
                    val raster = ClipRaster(l, IntArray(l.w * l.h).also { s.still.getPixels(it, 0, l.w, 0, 0, l.w, l.h) })
                    val play = s.play(start)
                    val colors = IntArray(625)
                    val frames = (s.lengthMs * ClipVideo.FPS / 1000).toInt()
                    try {
                        ClipVideo.write(file, raster, frames, progress = { k -> ensureActive(); _progress.value = k / frames.toFloat() }) { k ->
                            val f = play.at(k * 1000.0 / ClipVideo.FPS, colors)
                            if (!colored) colors.fill(Ink.WHITE)
                            raster.paint(f, colors, Grid.VIS)
                        }
                    } catch (e: Throwable) {
                        file.delete()
                        throw e
                    }
                    if (BuildConfig.DEBUG) Log.d(TAG, "clip of $frames frames, ${file.length() / 1024} KB in ${(System.nanoTime() - t0) / 1_000_000} ms")
                    file
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "no clip", e)
                _failed.value = true
            } finally {
                _progress.value = null
            }
        }
    }

    fun cancel() { making?.cancel() }

    fun shared() { _ready.value = null }

    private companion object {
        const val TAG = "Clip"
        const val KEY_SONG = "song"
        const val KEY_WANT = "want"
    }
}
