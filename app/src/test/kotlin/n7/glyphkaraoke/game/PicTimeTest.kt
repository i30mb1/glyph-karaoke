package n7.glyphkaraoke.game

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A picture tells its story in whatever time it has ([PicTime]; owner, 16.12.2026). */
class PicTimeTest {
    private val all = Pic.entries.flatMap { p -> (0 until (PIC_LOOKS[p] ?: 1)).map { p to it } }

    private fun big(l: Pair<Pic, Int>, t: Double, d: Double) = Buf().also { PicTime.big(l.first, it, t, d, l.second) }.a

    @Test
    fun `no picture fails at any time`() {
        val bad = LinkedHashSet<String>()
        for ((p, v) in all) for (t in 0..5000 step 40) {
            try { pict(p, Buf(), t.toDouble(), 5000.0, v) } catch (e: Exception) { bad += "$p$v big" }
            try { deco(p, Buf(), t.toDouble(), v) } catch (e: Exception) { bad += "$p$v small" }
        }
        assertEquals(emptySet<String>(), bad)
    }

    @Test
    fun `a short pause still reaches the point of the story`() {
        for ((p, v) in all) for (d in listOf(600.0, 800.0, 1000.0, 1300.0)) {
            val told = PicTime.told(p, v)
            val start = PicTime.story(0.0, d - 150, told)
            val end = PicTime.story(d - 150, d - 150, told)
            assertTrue("$p$v in $d ms ends at $end, told at $told", end >= told - 1)
            assertTrue("$p$v in $d ms is too fast", (end - start) / (d - 150) <= PicTime.FAST + 0.001)
        }
    }

    @Test
    fun `enough time leaves the story as it was drawn`() = assertEquals(700.0, PicTime.story(700.0, 1550.0, 1500.0), 0.0)

    @Test
    fun `a long pause does not stand still nor go dark`() {
        val bad = ArrayList<String>()
        for (l in all.filter { PicTime.ends(it.first, it.second) }) {
            val frames = (200..3200 step 50).map { big(l, it.toDouble(), 3400.0) }
            if (frames.any { f -> f.count { it > 0.05f } == 0 } && (200..1600 step 50).all { t -> pict(l) { t.toDouble() }.any { it > 0.05f } }) bad += "$l goes dark"
            val late = frames.drop(30).zipWithNext { a, b -> a.indices.sumOf { abs(a[it] - b[it]).toDouble() } }
            if (late.sum() < 1) bad += "$l stands still"
        }
        assertEquals(emptyList<String>(), bad)
    }

    private fun pict(l: Pair<Pic, Int>, t: () -> Double) = Buf().also { pict(l.first, it, t(), PicTime.STORY, l.second) }.a
}
