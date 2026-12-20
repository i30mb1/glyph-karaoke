package n7.glyphkaraoke

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import n7.glyphkaraoke.game.Found
import n7.glyphkaraoke.game.FoundPics
import n7.glyphkaraoke.game.Pic

/**
 * The collection of pictures on the device: every engine that plays a song (the toy, the widgets, the app screen) reports the
 * pictures it shows here, and one shared [FoundPics] keeps each once. Preferences file `pictures`: a key per picture,
 * `time|looks|word`. Nothing leaves the phone. Any thread: the toy draws on its own.
 */
object PictureBook {
    private const val FILE = "pictures"
    private const val LOOKS = "looks"

    private const val SHOW = "show_discoveries"
    private val awards = MutableStateFlow<Set<String>>(emptySet())
    val discoveries = awards.asStateFlow()

    fun discover(context: Context, id: String) = synchronized(this) {
        open(context)
        if (id !in awards.value) {
            awards.value = awards.value + id
            prefs(context).edit { putStringSet(SHOW, awards.value) }
        }
    }

    private var book: FoundPics? = null
    private var looks: n7.glyphkaraoke.game.LookShelf? = null

    /** Which looks of each picture the last songs showed: one for every engine, kept in the same file (key `looks`). */
    fun shelf(context: Context): n7.glyphkaraoke.game.LookShelf = synchronized(this) {
        looks ?: n7.glyphkaraoke.game.LookShelf().also { s ->
            val p = prefs(context)
            s.load(p.getString(LOOKS, null))
            s.onChange = { saved -> p.edit { putString(LOOKS, saved) } }
            looks = s
        }
    }
    private val _found = MutableStateFlow<Map<Pic, Found>>(emptyMap())

    /** The pictures found so far; loaded on the first [load] or [saw]. */
    val found: StateFlow<Map<Pic, Found>> = _found.asStateFlow()

    fun load(context: Context): StateFlow<Map<Pic, Found>> {
        synchronized(this) { open(context) }
        return found
    }

    /** [pic] in look [look] came up with [word]: saved when it is news. */
    fun saw(context: Context, pic: Pic, look: Int, word: String) {
        synchronized(this) {
            val b = open(context)
            if (!b.saw(pic, look, word, System.currentTimeMillis())) return
            val f = b.all.getValue(pic)
            prefs(context).edit { putString(pic.name, f.encode()) }
            _found.value = HashMap(b.all)
        }
    }

    private fun open(context: Context): FoundPics {
        book?.let { return it }
        val p = prefs(context)
        awards.value = p.getStringSet(SHOW, null).orEmpty().toSet()
        val map = HashMap<Pic, Found>()
        for (pic in Pic.entries) p.getString(pic.name, null)?.let(Found::decode)?.let { map[pic] = it }
        return FoundPics(map).also { book = it; _found.value = map }
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
