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
        // more cells are lit or brighter just after the beat than the glide alone would give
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
    fun `the band, the DJ and the hall have a big moment every eight beats`() {
        // the guitarist's jump (up in the air through the eighth beat), the drop and the confetti (just after it): the frame of
        // the big moment is far from the same moment of an ordinary beat
        for ((k, at) in listOf(Inter.BAND to 7.5, Inter.DJ to 8.3, Inter.CROWD to 8.3)) {
            val big = Buf().also { inter(k, it, 4000.0, 8000.0, beat = at) }.a
            val plain = Buf().also { inter(k, it, 4000.0, 8000.0, beat = at - 3) }.a
            val moved = big.indices.count { kotlin.math.abs(big[it] - plain[it]) > 0.25f }
            assertTrue("$k: only $moved cells change on the eighth beat", moved > 25)
        }
    }

    @Test
    fun `the glide never stops and never jumps`() {
        for (n in 0..5) assertEquals(n.toDouble(), glide(n.toDouble()), 1e-9)
        // a frame of 40 ms at 120 BPM moves it between 0.6 and 1.4 times the even pace: no stop before the beat, no leap after
        var last = glide(0.0)
        for (i in 1..3000) {
            val l = glide(i * 0.08)
            val step = (l - last) / 0.08
            assertTrue("step $step at ${i * 0.08}", step in 0.6..1.4)
            last = l
        }
    }

    @Test
    fun `the app's own animations take turns with the prototype's`() {
        val pool = Inter.pool(own = true)
        assertEquals(Inter.UFO, pool[0])
        assertEquals(Inter.FLAME, pool[2])
        assertEquals(Inter.entries.toSet() - Inter.SUPPORTER.toSet(), pool.toSet())
        assertEquals(Inter.BASIC, Inter.pool(own = false))
    }

    @Test
    fun `the supporters' scenes come only with the purchase`() {
        assertEquals(Inter.entries.toSet(), Inter.pool(own = true, supporter = true).toSet())
        assertTrue(Inter.SUPPORTER.none { it in Inter.pool(own = true) })
        val opt = SongOptions(scenes = true, noTitle = true)
        fun inters(o: SongOptions) = Song.build(SongSource("T", "A", 600_000, emptyList()), o).fx.filter { it.type == FxType.INTER }.map { it.inter }.toSet()
        assertTrue(Inter.SUPPORTER.none { it in inters(opt) })
        assertTrue(Inter.SUPPORTER.any { it in inters(opt.copy(supporter = true)) })
    }

    @Test
    fun `the pet, the choir and the karaoke bar have their big moment on the eighth beat`() {
        fun frame(k: Inter, beat: Double) = Buf().also { inter(k, it, 3000.0, 8000.0, beat = beat) }.a
        fun meanY(a: FloatArray): Double { var s = 0.0; var n = 0; for (i in a.indices) if (a[i] > 0.3f) { s += i / 25; n++ }; return s / n }
        fun sum(a: FloatArray, x0: Int, x1: Int, y0: Int, y1: Int): Double { var s = 0.0; for (y in y0..y1) for (x in x0..x1) s += a[y * 25 + x]; return s }
        for (p in 0..2) {
            val off = p * 8.0
            // the chick jumps: everything lit goes up
            assertTrue(meanY(frame(Inter.PET, off + 7.5)) < meanY(frame(Inter.PET, off + 3.5)) - 1.5)
            // the cats all sing: the moon swells and glows
            assertTrue(sum(frame(Inter.CHOIR, off + 7.4), 14, 23, 0, 9) > sum(frame(Inter.CHOIR, off + 3.4), 14, 23, 0, 9) * 1.5)
            // the spotlights hit the singer: the stage below the screen lights up
            assertTrue(sum(frame(Inter.KARAOKE, off + 7.3), 0, 24, 8, 21) > sum(frame(Inter.KARAOKE, off + 3.3), 0, 24, 8, 21) * 1.3)
        }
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
