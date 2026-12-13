package n7.glyphkaraoke

import android.content.Context
import androidx.core.content.edit
import n7.glyphkaraoke.game.LongWords
import n7.glyphkaraoke.game.SongOptions

/** The few things the owner can tune, in one SharedPreferences file shared by the toy and the app screen. */
class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("karaoke", Context.MODE_PRIVATE)

    var fx: Boolean
        get() = prefs.getBoolean(KEY_FX, true)
        set(v) = prefs.edit { putBoolean(KEY_FX, v) }

    var longWords: LongWords
        get() = prefs.getString(KEY_LONG, null)?.let { runCatching { LongWords.valueOf(it) }.getOrNull() } ?: LongWords.MIX
        set(v) = prefs.edit { putString(KEY_LONG, v.name) }

    /** Pause animations move on the beat of the music heard (needs the record-audio permission). */
    var beatSync: Boolean
        get() = prefs.getBoolean(KEY_BEAT, false)
        set(v) = prefs.edit { putBoolean(KEY_BEAT, v) }

    fun options() = SongOptions(mode = longWords, fx = fx, scenes = true)

    companion object {
        /** How late the sound is over Bluetooth: the words wait that long, with no switch for it. */
        const val BT_DELAY_MS = 200.0
        private const val KEY_FX = "fx_on"
        private const val KEY_LONG = "long_mode"
        private const val KEY_BEAT = "beat_sync"
    }
}
