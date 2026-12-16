package n7.glyphkaraoke.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverTest {

    /** A made-up cover: dark, with a bright square in the middle. */
    private fun squareCover(): Cover {
        val n = 120
        val px = IntArray(n * n) { i -> val x = i % n; val y = i / n; if (x in 40..80 && y in 40..80) 0xffffffff.toInt() else 0xff101010.toInt() }
        return Cover.fromArgb(n, n, px)!!
    }

    private fun line(s: Long, e: Long, w: String) = LyricLine(s, e, w, listOf(w to s))

    @Test fun `a cover of one colour is not shown`() {
        assertNull(Cover.fromArgb(64, 64, IntArray(64 * 64) { 0xff3366cc.toInt() }))
        assertNull(Cover.fromArgb(4, 4, IntArray(16)))
    }

    @Test fun `a dark cover is stretched to full light`() {
        val n = 64
        val px = IntArray(n * n) { i -> if (i % n > 32) 0xff303030.toInt() else 0xff080808.toInt() }
        val c = Cover.fromArgb(n, n, px)!!
        assertEquals(1f, c.v.max(), 0.01f)
        assertEquals(0f, c.v.min(), 0.01f)
    }

    @Test fun `the cover opens a song with a long intro, the title runs after it`() {
        val s = Song.build(SongSource("Song", "Band", 20_000, listOf(line(12_000, 13_000, "Слово")), squareCover()), SongOptions())
        val c = s.fx.single { it.type == FxType.COVER }
        assertEquals(0L, c.s)
        assertEquals(Cover.SHOW_MS, c.e)
        val title = s.fx.single { it.type == FxType.TITLE }
        assertEquals(Cover.SHOW_MS - Cover.LEAVE_MS.toLong(), title.s)
    }

    @Test fun `a short intro keeps the cover up to the words, a very short one has none`() {
        val s = Song.build(SongSource("Song", "Band", 10_000, listOf(line(4200, 5000, "Слово")), squareCover()), SongOptions())
        val c = s.fx.single { it.type == FxType.COVER }
        assertEquals(4200L, c.e)
        assertTrue(c.toWords)
        val none = Song.build(SongSource("Song", "Band", 10_000, listOf(line(2000, 3000, "Слово")), squareCover()), SongOptions())
        assertTrue(none.fx.none { it.type == FxType.COVER })
    }

    @Test fun `with the cover turned off the song opens with its title`() {
        val s = Song.build(SongSource("Song", "Band", 20_000, listOf(line(12_000, 13_000, "Слово")), squareCover()), SongOptions(cover = false))
        assertTrue(s.fx.none { it.type == FxType.COVER })
        assertEquals(0L, s.fx.single { it.type == FxType.TITLE }.s)
    }

    @Test fun `no dark frame from the cover to the words`() {
        for (first in listOf(2600L, 4200L, 6500L, 12_000L)) {
            val s = Song.build(SongSource("Song", "Band", first + 3000, listOf(line(first, first + 1000, "Слово")), squareCover()), SongOptions(scenes = true))
            var t = 0L
            while (t < first + 500) {
                val f = s.frameAt(t.toDouble(), BeatGrid(500.0, 0.0).at(t.toDouble()))
                // the iris opens from one cell: past the first 100 ms something is always lit
                if (t >= 100) assertTrue("dark at $t ms (words at $first)", f.any { it > 0.05f })
                t += 20
            }
        }
    }

    @Test fun `a song without a cover is drawn as before`() {
        val src = listOf(line(12_000, 13_000, "Слово"))
        val a = Song.build(SongSource("Song", "Band", 20_000, src), SongOptions())
        assertTrue(a.fx.none { it.type == FxType.COVER })
        assertEquals(0L, a.fx.single { it.type == FxType.TITLE }.s)
    }
}
