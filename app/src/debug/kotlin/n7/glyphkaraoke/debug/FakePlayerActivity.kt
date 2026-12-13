package n7.glyphkaraoke.debug

import android.app.Activity
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.SystemClock

/**
 * Debug builds only. Pretends to be a music player: publishes a media session with the given track, playing from the given
 * position, with no sound. `adb shell am start -n n7.glyphkaraoke/.debug.FakePlayerActivity --es title T --es artist A
 * --el duration MS --el position MS`; `--ez stop true` ends it. `--ei bpm 128` also plays a drum loop at that tempo (to test
 * "Move to the beat" on the emulator).
 */
class FakePlayerActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        session?.release()
        session = null
        drums?.let { it.stop(); it.release() }
        drums = null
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
        val bpm = intent.getIntExtra("bpm", 0)
        if (bpm > 0) drums = drumLoop(bpm)
        finish()
    }

    /** Kick on every beat, snare on 2 and 4, hats on eighths, looped: one bar of 16-bit mono at 48 kHz. */
    private fun drumLoop(bpm: Int): AudioTrack {
        val sr = 48_000
        val beat = 60.0 / bpm
        val bar = FloatArray((4 * beat * sr).toInt())
        val r = java.util.Random(1)
        for (k in 0 until 8) {
            val i0 = (k * beat / 2 * sr).toInt()
            for (i in 0 until sr / 4) {
                val idx = i0 + i
                if (idx >= bar.size) break
                val t = i.toDouble() / sr
                var v = 0.0
                if (k % 2 == 0) v += 0.8 * sin(2 * PI * (55 + 60 * exp(-t * 30)) * t) * exp(-t * 12)
                if (k == 2 || k == 6) v += 0.35 * (r.nextDouble() * 2 - 1) * exp(-t * 25)
                v += 0.12 * (r.nextDouble() * 2 - 1) * exp(-t * 80)
                bar[idx] += v.toFloat()
            }
        }
        val pcm = ShortArray(bar.size) { (bar[it].coerceIn(-1f, 1f) * 32000).toInt().toShort() }
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .build()
        track.write(pcm, 0, pcm.size)
        track.setLoopPoints(0, pcm.size, -1)
        track.play()
        return track
    }

    companion object {
        private var session: MediaSession? = null
        private var drums: AudioTrack? = null
    }
}
