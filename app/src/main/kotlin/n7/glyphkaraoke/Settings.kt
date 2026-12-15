package n7.glyphkaraoke

import android.content.Context
import androidx.core.content.edit
import n7.glyphkaraoke.game.LongWords
import n7.glyphkaraoke.game.SongOptions

/**
 * The few things the owner can tune, in one SharedPreferences file shared by the toy and the app screen. Long words, the Bluetooth
 * delay and the per-song shift of the words are no longer settings (owner, 14.12.2026: not for an ordinary user): long words are
 * smaller or in two lines, Bluetooth always gets its delay, the shift is gone. Pictures and animations are always on
 * (owner, 14.12.2026).
 */
class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("karaoke", Context.MODE_PRIVATE)

    /** Pause animations move on the beat of the music heard (needs the record-audio permission). */
    var beatSync: Boolean
        get() = prefs.getBoolean(KEY_BEAT, false)
        set(v) = prefs.edit { putBoolean(KEY_BEAT, v) }

    /** The colour of the widgets' dots and sung words ([DOT_COLORS]); only a supporter's choice is used ([dotColor] with owned). */
    var dotColor: Int
        get() = prefs.getInt(KEY_COLOR, DOT_COLORS[0]).takeIf { it in DOT_COLORS } ?: DOT_COLORS[0]
        set(v) = prefs.edit { putInt(KEY_COLOR, v) }

    /** The colour to draw with: the chosen one for a supporter, white for everybody else. */
    fun dotColor(owned: Boolean): Int = if (colorOpen(owned)) dotColor else DOT_COLORS[0]

    /** Whether the colour can be chosen: the supporters', and on the owner's debug build with [KEY_COLOR_OPEN] put by hand. */
    fun colorOpen(owned: Boolean): Boolean = owned || (BuildConfig.DEBUG && prefs.getBoolean(KEY_COLOR_OPEN, false))

    fun options() = SongOptions(mode = LongWords.MIX, fx = true, scenes = true)

    /** How much later to show the words: the sound reaches Bluetooth headphones about 200 ms late. */
    fun delayMs(bluetooth: Boolean): Double = if (bluetooth) BT_DELAY_MS else 0.0

    companion object {
        const val BT_DELAY_MS = 200.0
        private const val KEY_BEAT = "beat_sync"
        private const val KEY_COLOR = "dot_color"
        private const val KEY_COLOR_OPEN = "dot_color_open"

        /** The widget colours a supporter picks from (owner, 15.12.2026): white first, the one everybody has. */
        val DOT_COLORS = listOf(0xFFFFFFFF, 0xFFFF3B30, 0xFFFFB020, 0xFF4CD964, 0xFF40C8FF, 0xFFFF6EC7, 0xFFB08CFF).map { it.toInt() }
    }
}
