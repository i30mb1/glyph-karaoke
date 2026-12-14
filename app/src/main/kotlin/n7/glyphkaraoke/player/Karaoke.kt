package n7.glyphkaraoke.player

import android.content.Context
import android.util.Log
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import n7.glyphkaraoke.BuildConfig
import n7.glyphkaraoke.game.Cover
import n7.glyphkaraoke.lyrics.Cjk
import n7.glyphkaraoke.lyrics.Lrclib
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.MoreLyrics
import n7.glyphkaraoke.lyrics.TrackInfo

/**
 * The playing track and its lyrics ([lyrics] null while they are fetched); the album cover of the track with the key [coverFor]
 * ([cover] null: it has none the matrix can show).
 */
data class KaraokeState(val playback: Playback?, val lyricsFor: TrackInfo?, val lyrics: Lyrics?, val coverFor: String? = null, val cover: Cover? = null)

/**
 * The playing song with its lyrics, shared by the toy and the app screen: follows [NowPlaying] and fetches the lyrics of every
 * new track once: LRCLIB, then [MoreLyrics]; the songs waiting in the player's queue are looked up ahead
 * ([Lrclib.prefetch]). Main thread. Lives as long as anyone holds a [start] lease.
 */
object Karaoke {

    private val _state = MutableStateFlow(KaraokeState(null, null, null))
    val state: StateFlow<KaraokeState> = _state.asStateFlow()

    private var users = 0
    private var scope: CoroutineScope? = null
    private var fetch: Job? = null
    private var ahead: Job? = null
    private var lrclib: Lrclib? = null
    private var more: MoreLyrics? = null
    private const val MAX_SONG_MS = 15 * 60_000L
    private const val TAG = "Karaoke"

    fun start(context: Context) {
        NowPlaying.start(context)
        users++
        if (users > 1) return
        val app = context.applicationContext
        val ua = "GlyphKaraoke/${BuildConfig.VERSION_NAME} (https://github.com/i30mb1/glyph-karaoke)"
        lrclib = Lrclib(File(app.filesDir, "lyrics"), ua)
        more = MoreLyrics(File(app.filesDir, "lyrics_more"), ua)
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = s
        s.launch {
            NowPlaying.state.collect { p -> _state.value = _state.value.copy(playback = p) }
        }
        s.launch {
            NowPlaying.state.distinctUntilChangedBy { it?.track?.key }.collect { p -> onTrack(p?.track) }
        }
        s.launch { NowPlaying.upNext.collect(::lookAhead) }
        // the album cover, made into brightness off the main thread
        s.launch {
            NowPlaying.art.collectLatest { art ->
                if (art == null) return@collectLatest
                val c = withContext(Dispatchers.Default) { CoverReader.read(app, art) }
                if (BuildConfig.DEBUG) Log.d(TAG, "cover of ${art.trackKey}: ${if (c != null) "yes" else "none"} (picture ${art.bitmap != null}, uri ${art.uri})")
                _state.value = _state.value.copy(coverFor = art.trackKey, cover = c)
            }
        }
    }

    /** Looks up the songs waiting in the queue, after the playing one has its words: they are on at once when they come. */
    private fun lookAhead(songs: List<QueuedSong>) {
        ahead?.cancel()
        val client = lrclib ?: return
        if (songs.isEmpty()) return
        ahead = scope?.launch {
            fetch?.join()
            if (BuildConfig.DEBUG) Log.d(TAG, "looking ahead: " + songs.joinToString { "${it.artist} — ${it.title}" })
            // LRCLIB first; where it has nothing timed, the fallback, so that song too is on at once
            for (song in songs) if (!client.prefetch(song.title, song.artist)) more?.prefetch(song.title, song.artist)
        }
    }

    fun stop() {
        if (users == 0) return
        users--
        NowPlaying.stop()
        if (users > 0) return
        scope?.cancel()
        scope = null
        fetch = null
        ahead = null
    }

    private fun onTrack(track: TrackInfo?) {
        fetch?.cancel()
        _state.value = _state.value.copy(lyricsFor = track, lyrics = null)
        if (track == null) return
        val client = lrclib ?: return
        // podcasts, audiobooks and hour-long mixes: no song words to look for
        if (track.durationMs > MAX_SONG_MS) { _state.value = _state.value.copy(lyrics = Lyrics.NotFound); return }
        launchFetch(track, client)
    }

    /** Looks again for the words of the playing track (a music folder was just chosen). */
    fun retry() {
        val track = _state.value.lyricsFor ?: return
        if (_state.value.lyrics is Lyrics.Synced) return
        val client = lrclib ?: return
        launchFetch(track, client)
    }

    private fun launchFetch(track: TrackInfo, client: Lrclib) {
        fetch?.cancel()
        fetch = scope?.launch {
            val t0 = android.os.SystemClock.elapsedRealtime()
            var lyrics = client.lyricsFor(track)
            if (BuildConfig.DEBUG) Log.d(TAG, "words of ${track.artist} — ${track.title} in ${android.os.SystemClock.elapsedRealtime() - t0} ms: ${lyrics::class.simpleName}")
            // LRCLIB has no timed words: the owner's own files, if a music folder is chosen
            // nowhere of our own: NetEase
            val first = lyrics
            if (first !is Lyrics.Synced) more?.lyricsFor(track)?.let { lyrics = it }
            else if (Cjk.japanese(first.lines)) {
                // Japanese from LRCLIB: kanji the matrix cannot read. Its words at once, NetEase's romaji of the same song
                // in their place when it has them
                if (_state.value.lyricsFor?.key == track.key) _state.value = _state.value.copy(lyrics = first)
                more?.lyricsFor(track)?.takeIf { Cjk.unspelled(it.lines) < Cjk.unspelled(first.lines) }?.let { lyrics = it }
            }
            if (BuildConfig.DEBUG) Log.d(TAG, "words in all: ${android.os.SystemClock.elapsedRealtime() - t0} ms, ${(lyrics as? Lyrics.Synced)?.source ?: lyrics::class.simpleName}")
            // Chinese in pinyin
            if (_state.value.lyricsFor?.key == track.key) _state.value = _state.value.copy(lyrics = Cjk.latin(lyrics))
        }
    }
}
