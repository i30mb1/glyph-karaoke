package n7.glyphkaraoke.debug

import android.app.Activity
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.SystemClock

/**
 * Debug builds only. Pretends to be a music player: publishes a media session with the given track, playing from the given
 * position, with no sound. `adb shell am start -n n7.glyphkaraoke/.debug.FakePlayerActivity --es title T --es artist A
 * --el duration MS --el position MS`; `--ez stop true` ends it.
 */
class FakePlayerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session?.release()
        session = null
        if (intent.getBooleanExtra("stop", false)) { finish(); return }
        val s = MediaSession(applicationContext, "fake")
        val playing = !intent.getBooleanExtra("paused", false)
        s.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, intent.getStringExtra("title") ?: "Blinding Lights")
                .putString(MediaMetadata.METADATA_KEY_ARTIST, intent.getStringExtra("artist") ?: "The Weeknd")
                .putString(MediaMetadata.METADATA_KEY_ALBUM, intent.getStringExtra("album") ?: "")
                .putLong(MediaMetadata.METADATA_KEY_DURATION, intent.getLongExtra("duration", 200_000))
                .build(),
        )
        s.setPlaybackState(
            PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE)
                .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, intent.getLongExtra("position", 0), 1f, SystemClock.elapsedRealtime())
                .build(),
        )
        s.isActive = true
        session = s
        finish()
    }

    companion object {
        private var session: MediaSession? = null
    }
}
