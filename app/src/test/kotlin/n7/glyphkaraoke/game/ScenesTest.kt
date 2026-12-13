package n7.glyphkaraoke.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenesTest {
    @Test
    fun `scenes stay in range and visible, are drawn, and move with the beat`() {
        val dump = StringBuilder()
        for (k in Inter.SCENES) {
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
    fun `the beat lurch never runs back and the pool mixes scenes in`() {
        val g = BeatGrid(500.0, 120.0)
        for (n in 0..10) assertEquals(0.0, g.at(120.0 + n * 500).lurchMs(), 1e-6)
        assertTrue(g.at(120.0 + 100).lurchMs() > 100.0) // a lurch just after the beat
        var last = Double.NEGATIVE_INFINITY
        for (t in 0..3000) { val w = t + g.at(t.toDouble()).lurchMs(); assertTrue(w >= last - 1e-9); last = w }
        val pool = Inter.pool(scenes = true, supporter = false)
        assertEquals(Inter.UFO, pool[0])
        assertTrue(pool.containsAll(Inter.SCENES) && pool.containsAll(Inter.BASIC) && Inter.FAMILY.none { it in pool })
        assertEquals(Inter.BASIC, Inter.pool(scenes = false, supporter = false))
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
