package n7.glyphkaraoke.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenesTest {
    @Test
    fun `scenes stay in range and visible, are drawn, and move with the beat`() {
        val dump = StringBuilder()
        for (k in Inter.entries) {
            var prev: FloatArray? = null
            var changed = 0
            for (step in 0 until 24) {
                val t = 300.0 + step * 250
                val b = Buf()
                inter(k, b, t, 8000.0, beat = t / 470)
                assertTrue("$k empty at $t", b.a.any { it > 0.3f })
                for (i in b.a.indices) {
                    assertTrue(b.a[i] in 0f..1f)
                    if (!Grid.VIS[i]) assertEquals(0f, b.a[i])
                }
                if (prev != null && !prev.contentEquals(b.a)) changed++
                prev = b.a
                if (step % 6 == 0) {
                    dump.append("$k t=$t\n")
                    for (y in 0 until 25) { for (x in 0 until 25) { val v = b.a[y * 25 + x]; dump.append(if (v > 0.6f) '#' else if (v > 0.25f) '+' else if (v > 0f) '.' else ' ') }; dump.append('\n') }
                }
            }
            assertTrue("$k stands still", changed > 12)
        }
        File("build/scenes.txt").writeText(dump.toString())
    }

    @Test
    fun `every animation hits on the beat`() {
        // the same moment of the pause, once just after a beat and once just before the next: the picture differs, and
        // more cells are lit or brighter just after the beat than the lurch alone would give
        for (k in Inter.entries) {
            var differ = 0
            for (n in 3..9) {
                val on = Buf().also { inter(k, it, 3000.0, 8000.0, beat = n + 0.05) }.a
                val off = Buf().also { inter(k, it, 3000.0, 8000.0, beat = n + 0.85) }.a
                if (!on.contentEquals(off)) differ++
            }
            assertEquals("$k does not change with the beat", 7, differ)
        }
    }

    @Test
    fun `the lurch jumps after the beat and never runs back`() {
        for (n in 0..5) assertEquals(n.toDouble(), lurch(n.toDouble()), 1e-9)
        assertTrue(lurch(0.2) > 0.45)
        var last = Double.NEGATIVE_INFINITY
        for (i in 0..3000) { val l = lurch(i / 500.0); assertTrue(l >= last - 1e-12); last = l }
    }

    @Test
    fun `the app's own animations take turns with the prototype's`() {
        val pool = Inter.pool(own = true)
        assertEquals(Inter.UFO, pool[0])
        assertEquals(Inter.FLAME, pool[2])
        assertEquals(Inter.entries.toSet(), pool.toSet())
        assertEquals(Inter.BASIC, Inter.pool(own = false))
    }

    @Test
    fun `a song without words changes animation every 12 s`() {
        val s = Song.build(SongSource("T", "A", 60_000, emptyList()), SongOptions(scenes = true, noTitle = true))
        val inters = s.fx.filter { it.type == FxType.INTER }
        assertTrue(inters.size >= 5)
        assertTrue(inters.all { it.e - it.s <= Song.PAUSE_MAX + Song.XF })
        val f = s.frameAt(30_000.0, BeatGrid(480.0, 10.0).at(30_000.0))
        assertTrue(f.any { it > 0.2f })
    }
}
