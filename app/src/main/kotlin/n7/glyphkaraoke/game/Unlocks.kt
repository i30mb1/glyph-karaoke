package n7.glyphkaraoke.game

import kotlin.math.floor

/**
 * The pause animations open one by one: five from the start, one more on every day the app showed a playing song (the
 * first of them on the very first day). Supporter opens them all at once, with the three family ones that are only theirs.
 * Pure: [n7.glyphkaraoke.UnlockStore] keeps the days, the board on the app screen shows what is open.
 */
object Unlocks {
    /** Open from the first start. */
    val START: List<Inter> = listOf(Inter.RIPPLE, Inter.EQ, Inter.COMET, Inter.RAIN, Inter.WAVE)

    /** The order the rest open in, a day of music each: scenes and big pictures spread between the calm ones. */
    val ORDER: List<Inter> = listOf(
        Inter.UFO, Inter.VINYL, Inter.TENNIS, Inter.DANCER, Inter.FIREWORKS, Inter.GLOBE, Inter.SNAKE, Inter.BUNNIES, Inter.SPIRAL,
        Inter.DNA, Inter.SPEAKERS, Inter.CUBE, Inter.LAVA, Inter.WARP, Inter.DISCO, Inter.RADAR, Inter.ECG, Inter.CRADLE, Inter.MATRIX,
        Inter.TUNNEL, Inter.KALEIDO,
    )

    /** Everything a day of music can open, in the order of the board. */
    val DAILY: List<Inter> = START + ORDER

    /** Only for supporters, whatever the days. */
    val GIFT: List<Inter> = Inter.FAMILY

    /** What is open after [days] days of music. */
    fun open(days: Int, supporter: Boolean): Set<Inter> =
        if (supporter) (DAILY + GIFT).toSet() else (START + ORDER.take(days.coerceAtLeast(0))).toSet()

    /** The days of music after a song played on [today] (a day number that grows by one a day); [lastDay] is the last day that counted. */
    fun step(days: Int, lastDay: Long?, today: Long): Int =
        if (lastDay != null && today <= lastDay) days else minOf(days + 1, ORDER.size)

    /** How many more days of music until [kind] opens; 0 when it is open, null when days never open it. */
    fun daysLeft(kind: Inter, days: Int): Int? {
        if (kind in START) return 0
        val i = ORDER.indexOf(kind)
        return if (i < 0) null else maxOf(0, i + 1 - days)
    }

    /** One loop of a tile's animation, ms. */
    const val LOOP_MS = 6000.0

    /** [kind] at [t] ms of its loop, for a tile of the board: 625 values 0..1. */
    fun frame(kind: Inter, t: Double): FloatArray = Buf().also { inter(kind, it, t, LOOP_MS, beat = t / 500) }.a

    /** When in its loop [kind] looks most like itself: the picture of its tile. */
    private val STILL_MS = mapOf(
        Inter.FIREWORKS to 950.0, Inter.COMET to 800.0, Inter.UFO to 2600.0, Inter.SNAKE to 1500.0, Inter.CRADLE to 1450.0,
        Inter.HOURGLASS to 2500.0, Inter.TENNIS to 1200.0,
    )

    fun still(kind: Inter): FloatArray = frame(kind, STILL_MS[kind] ?: 1700.0)

    /** The tile of an animation not opened yet: a dim question mark, twice the font's size. */
    fun locked(): FloatArray {
        val b = Buf()
        val g = Font.glyph('?') ?: return b.a
        val x0 = floor((25 - g[0].length * 2) / 2.0).toInt()
        for (r in g.indices) for (k in g[r].indices) if (g[r][k] == '#') {
            for (a in 0 until 2) for (q in 0 until 2) b.put(x0 + k * 2 + a, 5 + r * 2 + q, 0.5)
        }
        return b.a
    }
}
