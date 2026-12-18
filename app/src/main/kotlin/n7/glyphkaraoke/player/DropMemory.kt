package n7.glyphkaraoke.player

import kotlin.math.abs

/** Where the drops of the last songs were heard, ms from the start of the song: a clip can start just before one. Main thread. */
object DropMemory {
    private const val KEEP = 8
    private val heard = LinkedHashMap<String, List<Long>>()

    fun of(trackKey: String): List<Long> = heard[trackKey].orEmpty()

    /** The toy, the screen and the widget all report the same one: it counts once. */
    fun drop(trackKey: String, at: Long) {
        val list = of(trackKey)
        if (at < 0 || list.any { abs(it - at) < 2000 }) return
        heard.remove(trackKey)
        heard[trackKey] = (list + at).sorted()
        while (heard.size > KEEP) heard.remove(heard.keys.first())
    }

    /** The drop told about at most two seconds before [at] was none. */
    fun takeBack(trackKey: String, at: Long) { heard[trackKey]?.let { l -> heard[trackKey] = l.filter { at - it !in 0..2000 } } }
}
