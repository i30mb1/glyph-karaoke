package n7.glyphkaraoke.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The board of pause animations: every one is there and open from the start (owner, 14.12.2026: no more one a day). */
class TilesTest {

    @Test
    fun `every animation is on the board once`() {
        assertEquals(Tiles.ALL.size, Tiles.ALL.toSet().size)
        assertEquals(Inter.entries.toSet(), Tiles.ALL.toSet())
    }

    @Test
    fun `every tile has a picture to show`() {
        val dump = StringBuilder()
        fun draw(name: String, f: FloatArray) {
            dump.append(name).append('\n')
            for (y in 0 until 25) { for (x in 0 until 25) { val v = f[y * 25 + x]; dump.append(if (v > 0.6f) '#' else if (v > 0.25f) '+' else if (v > 0f) '.' else ' ') }; dump.append('\n') }
        }
        for (k in Tiles.ALL) {
            val f = Tiles.still(k)
            assertTrue("$k: a thin still", f.count { it > 0.2f } >= 10)
            draw("$k", f)
            // the loop on the tile is dark in its middle for a moment at most (the fireworks between two bursts)
            var t = 400.0
            var dark = 0
            var all = 0
            while (t < Tiles.LOOP_MS - 400) { all++; if (Tiles.frame(k, t).count { it > 0.1f } < 3) dark++; t += 137 }
            assertTrue("$k dark $dark of $all", dark * 10 <= all)
        }
        File("build/stills.txt").writeText(dump.toString())
    }
}
