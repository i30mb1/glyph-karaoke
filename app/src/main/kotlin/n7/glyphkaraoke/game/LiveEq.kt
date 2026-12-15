package n7.glyphkaraoke.game

import kotlin.math.floor
import kotlin.math.min

/**
 * The equalizer of the sound heard ([n7.glyphkaraoke.beat.BandMeter]): [live] holds the bars, then their caps, 0..1. Bars two
 * dots wide from the bass on the left to the cymbals on the right, on the floor of the drawn equalizer, their shine below it;
 * the top dot of a bar as bright as the bar reaches into it, so a bar grows smoothly. Every bar keeps its bottom dot: the
 * matrix never goes dark in a quiet bit. In and out like [inter] with the drawn one's way out.
 */
internal fun liveEq(b: Buf, live: FloatArray, t: Double, d: Double) {
    val x = min(500.0, d * 0.2)
    if (t <= d - x) { b.ink(Ink.of(Inter.EQ)) { liveEq0(b, live, t) }; return }
    val tmp = Buf(Ink.of(Inter.EQ))
    liveEq0(tmp, live, t)
    leave(EXIT.getValue(Inter.EQ), tmp, b, (t - (d - x)) / x)
}

private const val FLOOR = 18
private const val TOP = 12.0

private fun liveEq0(b: Buf, live: FloatArray, t: Double) {
    val f = clamp(t / 200, 0.0, 1.0)
    val n = live.size / 2
    val left = 12 - (n * 3 - 1) / 2
    for (i in 0 until n) {
        val h = 1 + live[i] * (TOP - 1)
        val cap = 1 + live[n + i] * (TOP - 1)
        val full = floor(h).toInt()
        for (w in 0 until 2) {
            val x = left + i * 3 + w
            for (j in 0 until full) b.ink(barInk(j)) { b.put(x, FLOOR - j, shadeAt(j) * f) }
            if (full < TOP) b.ink(barInk(full)) { b.put(x, FLOOR - full, (h - full) * shadeAt(full) * f) }
            if (cap > h + 0.6) b.ink(barInk(rnd(cap - 1))) { b.dot(x.toDouble(), FLOOR + 1 - cap, 0.75 * f) }
            for (j in 0 until min(full, 3)) b.put(x, FLOOR + 2 + j, 0.2 * (1 - j / 3.0) * (h / 11 + 0.3) * f)
        }
    }
}

/** The colour of a bar [j] dots above its foot, as on a mixing desk: green, yellow, red at the top. */
internal fun barInk(j: Int) = if (j < 5) Ink.GREEN else if (j < 9) Ink.YELLOW else Ink.RED

/** Darker at the foot of a bar, full at its top. */
private fun shadeAt(j: Int) = 0.35 + 0.65 * j / (TOP - 1)
