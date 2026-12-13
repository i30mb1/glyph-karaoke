package n7.glyphkaraoke.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The pause animations open one for every day of music; Supporter opens them all (owner, 13.12.2026). */
class UnlocksTest {

    @Test
    fun `every animation is on the board once and the family three are only a gift`() {
        assertEquals(Unlocks.DAILY.size, Unlocks.DAILY.toSet().size)
        assertEquals((Inter.BASIC + Inter.SCENES).toSet(), Unlocks.DAILY.toSet())
        assertEquals(Inter.entries.toSet(), (Unlocks.DAILY + Unlocks.GIFT).toSet())
        assertTrue(Unlocks.GIFT.none { it in Unlocks.DAILY })
    }

    @Test
    fun `five from the start, one more for every day of music, all of them for a supporter`() {
        assertEquals(Unlocks.START.toSet(), Unlocks.open(0, supporter = false))
        assertEquals(Unlocks.START.toSet() + Inter.UFO, Unlocks.open(1, supporter = false))
        for (d in 0..Unlocks.ORDER.size) assertEquals(Unlocks.START.size + d, Unlocks.open(d, supporter = false).size)
        assertEquals(Unlocks.DAILY.toSet(), Unlocks.open(Unlocks.ORDER.size, supporter = false))
        assertEquals(Unlocks.DAILY.toSet(), Unlocks.open(999, supporter = false))
        assertEquals(Inter.entries.toSet(), Unlocks.open(0, supporter = true))
    }

    @Test
    fun `a day counts once and never when the clock goes back`() {
        var days = 0
        var last: Long? = null
        fun play(today: Long) { val now = Unlocks.step(days, last, today); if (last == null || today > last!!) last = today; days = now }
        play(100); assertEquals(1, days)
        play(100); assertEquals(1, days)
        play(99); assertEquals(1, days)
        play(101); assertEquals(2, days)
        play(130); assertEquals(3, days) // days without music open nothing
        for (d in 131L..200L) play(d)
        assertEquals(Unlocks.ORDER.size, days)
    }

    @Test
    fun `days left to an animation`() {
        assertEquals(0, Unlocks.daysLeft(Inter.RIPPLE, 0))
        assertEquals(1, Unlocks.daysLeft(Inter.UFO, 0))
        assertEquals(0, Unlocks.daysLeft(Inter.UFO, 1))
        assertEquals(Unlocks.ORDER.size - 3, Unlocks.daysLeft(Inter.KALEIDO, 3))
        assertNull(Unlocks.daysLeft(Inter.FISH, 5))
    }

    @Test
    fun `a song takes its pause animations only from the open ones`() {
        val src = SongSource("Song", "Band", 300_000, emptyList())
        for (d in listOf(0, 1, 7, Unlocks.ORDER.size)) {
            val open = Unlocks.open(d, supporter = false)
            val pool = Inter.pool(scenes = true, supporter = false, open = open)
            assertEquals(open, pool.toSet())
            val used = Song.build(src, SongOptions(scenes = true, noTitle = true, open = open)).fx.mapNotNull { it.inter }.toSet()
            assertTrue("day $d: $used", used.isNotEmpty() && open.containsAll(used))
        }
        // an empty or foreign set never leaves the pauses without an animation
        assertEquals(Unlocks.START.toSet(), Inter.pool(scenes = true, supporter = false, open = emptySet()).toSet())
        assertEquals(Inter.pool(true, false), Inter.pool(scenes = true, supporter = false, open = null))
        assertTrue(Inter.pool(scenes = true, supporter = true, open = null).containsAll(Unlocks.GIFT))
    }

    @Test
    fun `every tile has a picture to show`() {
        val dump = StringBuilder()
        fun draw(name: String, f: FloatArray) {
            dump.append(name).append('\n')
            for (y in 0 until 25) { for (x in 0 until 25) { val v = f[y * 25 + x]; dump.append(if (v > 0.6f) '#' else if (v > 0.25f) '+' else if (v > 0f) '.' else ' ') }; dump.append('\n') }
        }
        for (k in Unlocks.DAILY + Unlocks.GIFT) {
            val f = Unlocks.still(k)
            assertTrue("$k: a thin still", f.count { it > 0.2f } >= 10)
            draw("$k", f)
            // the loop on the tile is never dark in its middle
            var t = 400.0
            while (t < Unlocks.LOOP_MS - 400) { assertTrue("$k dark at $t", Unlocks.frame(k, t).count { it > 0.1f } >= 4); t += 137 }
        }
        val q = Unlocks.locked()
        assertTrue(q.count { it > 0f } >= 20 && q.all { it <= 0.5f })
        draw("locked", q)
        File("build/stills.txt").writeText(dump.toString())
    }
}
