package n7.glyphkaraoke.game

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow

/**
 * A long-held word comes alive letter by letter (owner, 18.12.2026): a crest of light runs along it, every letter in turn
 * glows up and rises a cell, then the next one. The word is read first, all bright and still; it glides between the rows, so
 * nothing hops. The crest comes round again while the word is held.
 */
internal object HeldWave {
    /** The word stands still and bright this long, then sinks to [REST] while the first crest comes in. */
    const val READ_MS = 250.0
    /** The crest takes this long from a letter to the next. */
    private const val STEP_MS = 135.0
    /** Letters the crest is away from the word between two rounds. */
    private const val AWAY = 3.0
    /** The brightness of a letter the crest is not on. */
    private const val REST = 0.58

    /** How much of the crest is on letter [i] of [n], 0..1, [tau] ms into the word. */
    fun crest(i: Int, n: Int, tau: Double): Double {
        val u = (tau - READ_MS) / STEP_MS
        if (u <= 0) return 0.0
        val at = u % (n + AWAY) - AWAY / 2
        val off = (i - at) / 0.95
        return exp(-off * off)
    }

    /**
     * Draws [s] with its top-left at ([x0], [y0]), letter 0 being number [first] of the [n] letters of the word. [lift]: the
     * letters rise too (a word of two lines has no row to spare: there they only glow).
     */
    fun draw(face: Face, b: Buf, s: String, x0: Int, y0: Int, v: Double, tau: Double, first: Int, n: Int, lift: Boolean) {
        var x = x0
        var i = first
        for (c in s) {
            val g = face.glyph(c) ?: continue
            val w = crest(i, n, tau)
            val rest = 1 - (1 - REST) * ease((tau - READ_MS) / 300)
            val light = v * (rest + (1 - rest) * w)
            // between two rows a letter is shared out over both, lifted like [dot] so it is not dimmer on its way
            val up = if (lift && Grid.fitDy(x, x + g[0].length - 1, y0, g.size, -1) == -1) ease(w) else 0.0
            for (r in g.indices) for (k in g[r].indices) if (g[r][k] == '#') {
                b.put(x + k, y0 + r, light * (1 - up).pow(0.6))
                if (up > 0.02) b.put(x + k, y0 + r - 1, light * max(0.0, up).pow(0.6))
            }
            x += g[0].length + 1
            i++
        }
    }
}
