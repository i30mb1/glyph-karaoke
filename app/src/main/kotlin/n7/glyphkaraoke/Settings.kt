package n7.glyphkaraoke

import android.content.Context
import androidx.core.content.edit
import n7.glyphkaraoke.game.CompanionKind
import n7.glyphkaraoke.game.ShowOptions
import n7.glyphkaraoke.game.ShowWords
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

    /** The album cover opens the song on the matrix; off, it starts with the title. */
    var cover: Boolean
        get() = prefs.getBoolean(KEY_COVER, true)
        set(v) = prefs.edit { putBoolean(KEY_COVER, v) }

    /** Pictures and animations in their own colours in the widgets and on the screen ([n7.glyphkaraoke.game.Ink]); see [colors]. */
    var colorPictures: Boolean
        get() = prefs.getBoolean(KEY_COLOR, true)
        set(v) = prefs.edit { putBoolean(KEY_COLOR, v) }

    /** Whether to show colours: a supporter who has not turned them off; white for everybody else. */
    fun colors(owned: Boolean): Boolean = colorOpen(owned) && colorPictures

    /** Whether the colours can be turned on: the supporters', and on the owner's debug build with [KEY_COLOR_OPEN] put by hand. */
    fun colorOpen(owned: Boolean): Boolean = owned || (BuildConfig.DEBUG && prefs.getBoolean(KEY_COLOR_OPEN, false))

    var showEnabled: Boolean
        get() = prefs.getBoolean("show_enabled", false)
        set(value) = prefs.edit { putBoolean("show_enabled", value) }

    var show: ShowOptions
        get() = ShowOptions(
            companion = CompanionKind.entries.firstOrNull { it.name == prefs.getString("companion", null) },
            party = prefs.getBoolean("party", false),
            aliases = ShowWords.decode(prefs.getStringSet("aliases", null).orEmpty()),
        )
        set(value) = prefs.edit {
            putString("companion", value.companion?.name)
            putBoolean("party", value.party)
            putStringSet("aliases", value.aliases.map { (word, pic) -> "$word|${pic.name}" }.toSet())
        }

    fun options() = SongOptions(mode = LongWords.MIX, fx = true, scenes = true, cover = cover,
        show = if (showEnabled) show else null)

    /** How much later to show the words: the sound reaches Bluetooth headphones about 200 ms late. */
    fun delayMs(bluetooth: Boolean): Double = if (bluetooth) BT_DELAY_MS else 0.0

    companion object {
        const val BT_DELAY_MS = 200.0
        private const val KEY_BEAT = "beat_sync"
        private const val KEY_COVER = "cover_start"
        private const val KEY_COLOR = "color_pictures"
        private const val KEY_COLOR_OPEN = "dot_color_open"
    }
}
