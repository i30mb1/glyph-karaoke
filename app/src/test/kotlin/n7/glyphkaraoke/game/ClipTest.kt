package n7.glyphkaraoke.game

import n7.glyphkaraoke.clip.ClipLayout
import n7.glyphkaraoke.clip.ClipRaster
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The clip to share: which fifteen seconds it takes, its frames and how they become video. */
class ClipTest {

    private fun line(s: Long, vararg words: String) =
        LyricLine(s, s + 3500, words.joinToString(" "), words.mapIndexed { i, w -> w to s + i * 900L })

    /** Verse, chorus, verse, chorus, verse: made up, four seconds a line. */
    private val song = Song.build(SongSource("Song", "Band", 120_000, buildList {
        val middle = listOf("идём", "туда", "стоит", "сидит", "лежит", "пришла", "ушла", "нашла", "сама", "одна", "пошла", "могла")
        var v = 0
        fun verse(from: Long) = repeat(4) { add(line(from + it * 4000L, "мы", middle[v++], "там")) }
        fun chorus(from: Long) {
            add(line(from, "пой", "со", "мной"))
            add(line(from + 4000, "гори", "огонь", "гори"))
            add(line(from + 8000, "пой", "громче"))
            add(line(from + 12_000, "моя", "любовь"))
        }
        verse(10_000); chorus(30_000); verse(50_000); chorus(70_000); verse(92_000)
    }), SongOptions(scenes = true))

    private val bare = Song.build(SongSource("Song", "Band", 120_000, emptyList()), SongOptions(scenes = true))

    @Test
    fun `the clip opens with the first chorus`() = assertEquals(30_000 - ClipPick.LEAD_MS, ClipPick.best(song, emptyList()))

    @Test
    fun `without words it opens before the drop, or in the first half`() {
        assertEquals(46_000L, ClipPick.best(bare, listOf(50_000L)))
        assertTrue(ClipPick.best(bare, emptyList()) in 1..60_000)
    }

    @Test
    fun `every start fits the song and the slider goes to the nearest line`() {
        val all = ClipPick.starts(song, listOf(1000L, 119_000L))
        assertTrue(all.all { it in 0..105_000 })
        assertEquals(34_000 - ClipPick.LEAD_MS, ClipPick.near(all, 35_000))
        assertEquals(0L, ClipPick.last(Song.build(SongSource("", "", 9000, emptyList()), SongOptions())))
    }

    @Test
    fun `the frames are never dark and the same every time round`() {
        val play = ClipPlay(song, 30_000, emptyList(), 500.0)
        val colors = IntArray(625)
        val first = (0 until 450).map { play.at(it * 1000.0 / 30, colors).copyOf() }
        assertTrue(first.all { f -> f.sum() > 1 })
        for (k in 0 until 450 step 50) ClipPlay(song, 30_000, emptyList(), 500.0).let { p -> assertArrayEquals(first[k], p.at(k * 1000.0 / 30, colors), 0f) }
        assertArrayEquals(first[0], play.at(0.0, colors), 0f)
    }

    @Test
    fun `a drop heard bursts in the clip at its time`() {
        val with = ClipPlay(bare, 46_000, listOf(50_000), 500.0)
        val colors = IntArray(625)
        val lit = (0 until 300).map { k -> with.at(k * 1000.0 / 30, colors).count { it > 0.8f } }
        assertTrue("the flash: ${lit.subList(118, 125)}", lit.subList(118, 125).max() > 400)
        assertTrue("before it all draws together: ${lit[115]}", lit[115] < 200)
    }

    @Test
    fun `the video has the dots where they belong, in their colours`() {
        for (w in listOf(1080, 720)) {
            val l = ClipLayout(w)
            assertTrue(l.unit % 2 == 0 && l.left % 2 == 0 && l.top % 2 == 0 && l.top > 0 && l.bottom < l.h)
            val r = ClipRaster(l, IntArray(l.w * l.h) { 0xFF000000.toInt() })
            assertTrue(r.y.all { it == 16.toByte() } && r.u.all { it == 128.toByte() })
            val frame = FloatArray(625).also { it[12 * 25 + 12] = 1f; it[12 * 25 + 16] = 1f }
            val colors = IntArray(625) { Ink.WHITE }.also { it[12 * 25 + 16] = 0xFF0000 }
            r.paint(frame, colors, Grid.VIS)
            fun at(c: Int) = l.left + c * l.unit + l.unit / 2
            val y = l.top + 12 * l.unit + l.unit / 2
            assertEquals(235, r.y[y * w + at(12)].toInt() and 255)
            assertEquals(63, r.y[y * w + at(16)].toInt() and 255)
            assertEquals(240, r.v[y / 2 * (w / 2) + at(16) / 2].toInt() and 255)
            assertTrue((r.y[y * w + at(8)].toInt() and 255) in 30..45)
            // and back to off
            r.paint(FloatArray(625), colors, Grid.VIS)
            assertEquals(r.y[y * w + at(8)], r.y[y * w + at(16)])
        }
    }
}
