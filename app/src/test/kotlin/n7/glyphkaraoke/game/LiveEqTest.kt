package n7.glyphkaraoke.game

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveEqTest {
    private val live = FloatArray(14) { if (it < 7) 0.2f + 0.1f * it else 0.95f }

    @Test fun `a song without words shows the sound heard every other pause`() {
        val s = Song.build(SongSource("Hum", "Nobody", 120_000, emptyList()), SongOptions())
        assertTrue(s.items.isEmpty())
        val inters = s.fx.filter { it.type == FxType.INTER }
        assertTrue("pauses: ${inters.size}", inters.size >= 4)
        inters.forEachIndexed { i, f ->
            if (f.inter == Inter.EQ && f.pv == 0) return@forEachIndexed
            // the middle of a pause, away from the cross-fades
            val t = (f.s + f.e) / 2.0
            val changed = !s.frameAt(t, null, live).contentEquals(s.frameAt(t, null, null))
            if (i % 2 == 1) assertTrue("pause $i ${f.inter} shows the sound", changed) else assertFalse("pause $i ${f.inter} as drawn", changed)
        }
    }

    @Test fun `the live equalizer never goes dark`() {
        val b = Buf()
        liveEq(b, FloatArray(14), 1000.0, 6000.0)
        assertTrue(b.a.count { it > 0f } >= 14)
    }
}
