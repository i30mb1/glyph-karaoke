package n7.glyphkaraoke.game

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A long-held word: the light runs along its letters, and nothing hops or goes dark. */
class HeldWaveTest {

    private fun held(word: String, ms: Long = 3000) =
        Song.build(SongSource("", "", 8000, listOf(LyricLine(500, 500 + ms, word, listOf(word to 500L)))), SongOptions(noTitle = true, noInterlude = true))

    /** The word's own rows only: the bar under a held word stays out. */
    private fun word(s: Song, t: Double) = s.frameAt(t).copyOf(16 * 25)

    @Test
    fun `every letter gets the crest in turn`() {
        val n = 5
        val best = (0 until n).map { i -> (0..1500 step 10).maxBy { HeldWave.crest(i, n, it.toDouble()) } }
        assertEquals(best.sorted(), best)
        assertEquals(n, best.distinct().size)
    }

    @Test
    fun `read first, then it moves without a hop or a dark frame`() {
        for (w in listOf("Ты", "Стоял", "Secret", "Апельсинов")) {
            val s = held(w)
            assertTrue("$w is held", s.items.single().held)
            val still = word(s, 700.0)
            var most = 0.0
            var moved = 0.0
            var prev = still
            for (t in 700..3300 step 40) {
                val f = word(s, t.toDouble())
                val light = f.sum()
                assertTrue("$w dark at $t", light > 0.45 * still.sum())
                val step = f.indices.sumOf { abs(f[it] - prev[it]).toDouble() } / still.sum()
                most = maxOf(most, step)
                moved = maxOf(moved, f.indices.sumOf { abs(f[it] - still[it]).toDouble() } / still.sum())
                prev = f
            }
            println("$w: biggest step in a frame %.2f of the word, moved %.2f".format(most, moved))
            assertTrue("$w hops: $most", most < 0.45)
            assertTrue("$w stands still: $moved", moved > 0.2)
        }
    }
}
