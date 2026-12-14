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

    /** How bright the toy lights the Glyph Matrix. The widget is not touched: the launcher draws it at the screen's brightness. */
    var brightness: Brightness
        get() = Brightness.entries.getOrNull(prefs.getInt(KEY_BRIGHT, 0)) ?: Brightness.HIGH
        set(v) = prefs.edit { putInt(KEY_BRIGHT, v.ordinal) }

    /** Dimmer still from [NIGHT_FROM] to [NIGHT_TO] o'clock: a full matrix glares in a dark room. */
    var nightDim: Boolean
        get() = prefs.getBoolean(KEY_NIGHT, true)
        set(v) = prefs.edit { putBoolean(KEY_NIGHT, v) }

    /** What the toy multiplies every matrix frame by at [hour] (0..23). */
    fun matrixGain(hour: Int): Float = matrixGain(brightness, nightDim, hour)

    fun options() = SongOptions(mode = LongWords.MIX, fx = fx, scenes = true, open = unlocks.open())

    /** How much later to show the words: the sound reaches Bluetooth headphones about 200 ms late. */
    fun delayMs(bluetooth: Boolean): Double = if (bluetooth) BT_DELAY_MS else 0.0

    /** Steps far enough apart to see: the matrix's light is not linear to the eye, the top half looks almost the same. */
    enum class Brightness(val gain: Float) { HIGH(1f), MEDIUM(0.45f), LOW(0.18f) }

    companion object {
        const val BT_DELAY_MS = 200.0
        const val NIGHT_FROM = 22
        const val NIGHT_TO = 7
        /** At night, on top of the chosen level. */
        const val NIGHT_GAIN = 0.35f

        fun night(hour: Int) = hour >= NIGHT_FROM || hour < NIGHT_TO

        fun matrixGain(level: Brightness, nightDim: Boolean, hour: Int): Float =
            level.gain * (if (nightDim && night(hour)) NIGHT_GAIN else 1f)
        private const val KEY_FX = "fx_on"
        private const val KEY_BEAT = "beat_sync"
        private const val KEY_BRIGHT = "matrix_brightness"
        private const val KEY_NIGHT = "matrix_night_dim"
    }
}
