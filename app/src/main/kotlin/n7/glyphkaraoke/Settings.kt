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

    /** Extra delay while the sound goes to Bluetooth. */
    var bluetoothDelay: Boolean
        get() = prefs.getBoolean(KEY_BT, true)
        set(v) = prefs.edit { putBoolean(KEY_BT, v) }

    /** Pause animations move on the beat of the music heard (needs the record-audio permission). */
    var beatSync: Boolean
        get() = prefs.getBoolean(KEY_BEAT, false)
        set(v) = prefs.edit { putBoolean(KEY_BEAT, v) }

    /** Per-song shift of the words, ms: positive shows them later. */
    fun offset(trackKey: String): Int = prefs.getInt(KEY_OFFSET + trackKey, 0)

    fun setOffset(trackKey: String, ms: Int) = prefs.edit { if (ms == 0) remove(KEY_OFFSET + trackKey) else putInt(KEY_OFFSET + trackKey, ms) }

    fun options() = SongOptions(mode = longWords, fx = fx, scenes = true)

    /** Total shift for a song: its own offset plus the Bluetooth delay when it applies. */
    fun totalOffset(trackKey: String, bluetooth: Boolean): Double = offset(trackKey) + if (bluetooth && bluetoothDelay) BT_DELAY_MS else 0.0

    companion object {
        const val BT_DELAY_MS = 200.0
        private const val KEY_FX = "fx_on"
        private const val KEY_LONG = "long_mode"
        private const val KEY_BT = "bt_delay"
        private const val KEY_BEAT = "beat_sync"
        private const val KEY_OFFSET = "offset_"
    }
}
