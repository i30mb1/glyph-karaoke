package n7.glyphkaraoke.game

/** One picture found: first seen at [at] (epoch ms), brought by [word] (as the matrix showed it), its looks seen as bits ([looks]). */
data class Found(val at: Long, val word: String, val looks: Int) {
    /** How many of its looks were seen. */
    val looksSeen: Int get() = Integer.bitCount(looks)

    fun encode(): String = "$at|$looks|$word"

    companion object {
        fun decode(s: String): Found? {
            val p = s.split('|', limit = 3)
            if (p.size < 3) return null
            return Found(p[0].toLongOrNull() ?: return null, p[2], p[1].toIntOrNull() ?: return null)
        }
    }
}

/**
 * The collection of pictures (owner, 14.12.2026): which word pictures ([Pic]) have come up on a matrix while a song played.
 * Nothing is locked by it: it only records. Pure; the app keeps it in preferences ([n7.glyphkaraoke.PictureBook]).
 */
class FoundPics(found: Map<Pic, Found> = emptyMap()) {
    private val map = HashMap(found)

    val all: Map<Pic, Found> get() = map

    /**
     * [pic] in its look [look] came up with [word] at [now]. True when that is news: a picture or a look not seen before (then
     * it is to be saved). The first word and time stay.
     */
    fun saw(pic: Pic, look: Int, word: String, now: Long): Boolean {
        val bit = 1 shl look.coerceIn(0, 30)
        val had = map[pic]
        if (had == null) { map[pic] = Found(now, word, bit); return true }
        if (had.looks and bit != 0) return false
        map[pic] = had.copy(looks = had.looks or bit)
        return true
    }

    /** The pictures found, the latest first. */
    fun recent(): List<Pic> = map.entries.sortedByDescending { it.value.at }.map { it.key }

    companion object {
        /** Every picture a song can bring. */
        val TOTAL: Int get() = Pic.entries.size

        /** How many looks [pic] has ([PIC_LOOKS]). */
        fun looks(pic: Pic): Int = PIC_LOOKS[pic] ?: 1
    }
}

/** The pictures drawn on their own, for the tiles of the collection: the big picture after a line, in any of its looks. */
object PicTiles {
    /** One play of a picture on its tile: as long as it stays after a line. */
    const val PLAY_MS = 1700.0

    /** [pic] in look [look] at [t] ms of its [PLAY_MS]: 625 values 0..1. */
    fun frame(pic: Pic, look: Int, t: Double): FloatArray = Buf().also { pict(pic, it, t, PLAY_MS, look) }.a

    /**
     * One frame that shows it well: the brightest from the middle of the play (it starts and ends faded), but not a flash that
     * fills most of the disc (the explosion's white-out said nothing on a tile).
     */
    fun still(pic: Pic, look: Int = 0): FloatArray {
        var best: FloatArray? = null
        var score = -1.0
        var t = 300.0
        while (t <= 1400.0) {
            val f = frame(pic, look, t)
            val lit = f.count { it > 0.05f }
            val sum = f.sumOf { it.toDouble() }
            if (lit in 1..FLOOD && sum > score) { best = f; score = sum }
            t += 100.0
        }
        return best ?: frame(pic, look, 600.0)
    }

    /** More cells lit than this is a flash, not the picture: about 55 % of the disc. */
    private const val FLOOD = 260

    /** A picture not found yet: only its outline, every lit cell at one dim level, nothing moves. */
    fun silhouette(pic: Pic): FloatArray = still(pic).let { f -> FloatArray(f.size) { if (f[it] > 0.05f) SILHOUETTE else 0f } }

    const val SILHOUETTE = 0.24f
}
