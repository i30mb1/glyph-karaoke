package n7.glyphkaraoke

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import n7.glyphkaraoke.game.Inter
import n7.glyphkaraoke.game.Unlocks

/**
 * The days of music that open the pause animations ([Unlocks]), in a SharedPreferences file of their own shared by the
 * toy and the app screen. A day counts once, when a song plays while the app shows it (on the matrix, in the widget or
 * on its screen).
 */
class UnlockStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("unlocks", Context.MODE_PRIVATE)

    /** Days of music so far, never more than there is to open. */
    val days: Int get() = prefs.getInt(KEY_DAYS, 0)

    /** The last day that counted (LocalDate.toEpochDay); null before the first. */
    val lastDay: Long? get() = if (prefs.contains(KEY_LAST)) prefs.getLong(KEY_LAST, 0) else null

    /** The animation a day of music opened on [today], null when none did. */
    fun openedOn(today: Long = today()): Inter? =
        if (prefs.contains(KEY_OPENED) && prefs.getLong(KEY_OPENED, 0) == today) Unlocks.ORDER.getOrNull(days - 1) else null

    /** What the days have opened; the purchase is added by the engine and the board. */
    fun open(): Set<Inter> = Unlocks.open(days, supporter = false)

    /** A song is playing and the app shows it: [today] counts, once. True when that opened a new animation. */
    fun used(today: Long = today()): Boolean {
        val last = lastDay
        if (last != null && today <= last) return false
        val before = days
        val now = Unlocks.step(before, last, today)
        prefs.edit {
            putInt(KEY_DAYS, now)
            putLong(KEY_LAST, today)
            if (now != before) putLong(KEY_OPENED, today)
        }
        _changes.value++
        return now != before
    }

    /** Debug builds: [days] days of music, as if none of them were today. */
    fun debugSet(days: Int) {
        prefs.edit { putInt(KEY_DAYS, days.coerceIn(0, Unlocks.ORDER.size)); remove(KEY_LAST); remove(KEY_OPENED) }
        _changes.value++
    }

    companion object {
        private const val KEY_DAYS = "days"
        private const val KEY_LAST = "last_day"
        private const val KEY_OPENED = "opened_day"
        private val _changes = MutableStateFlow(0)

        /** Grows whenever a store in this process writes: the board reads the days again. */
        val changes: StateFlow<Int> = _changes

        fun today(): Long = LocalDate.now().toEpochDay()
    }
}
