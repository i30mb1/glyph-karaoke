package n7.glyphkaraoke

import android.content.Context
import androidx.core.content.edit
import n7.glyphkaraoke.game.LongWords
import n7.glyphkaraoke.game.SongOptions

/**
 * The few things the owner can tune, in one SharedPreferences file shared by the toy and the app screen. Long words, the Bluetooth
 * delay and the per-song shift of the words are no longer settings (owner, 14.12.2026: not for an ordinary user): long words are
 * smaller or in two lines, Bluetooth always gets its delay, the shift is gone.
 */
class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("karaoke", Context.MODE_PRIVATE)
    private val unlocks = UnlockStore(context)

    var fx: Boolean
        get() = prefs.getBoolean(KEY_FX, true)
        set(v) = prefs.edit { putBoolean(KEY_FX, v) }

    /** Pause animations move on the beat of the music heard (needs the record-audio permission). */
    var beatSync: Boolean
        get() = prefs.getBoolean(KEY_BEAT, false)
        set(v) = prefs.edit { putBoolean(KEY_BEAT, v) }

    fun options() = SongOptions(mode = LongWords.MIX, fx = fx, scenes = true, open = unlocks.open())

    /** How much later to show the words: the sound reaches Bluetooth headphones about 200 ms late. */
    fun delayMs(bluetooth: Boolean): Double = if (bluetooth) BT_DELAY_MS else 0.0

    companion object {
        const val BT_DELAY_MS = 200.0
        private const val KEY_FX = "fx_on"
        private const val KEY_BEAT = "beat_sync"
    }
}
