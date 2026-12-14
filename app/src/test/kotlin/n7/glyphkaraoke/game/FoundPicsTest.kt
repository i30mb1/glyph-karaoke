package n7.glyphkaraoke.game

import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoundPicsTest {

    @Test fun `a picture is news once, a new look of it is news again, the first word and time stay`() {
        val b = FoundPics()
        assertTrue(b.saw(Pic.HEART, 0, "ЛЮБОВЬ", 1000))
        assertFalse(b.saw(Pic.HEART, 0, "ЛЮБЛЮ", 2000))
        assertTrue(b.saw(Pic.HEART, 2, "ЛЮБЛЮ", 3000))
        val f = b.all.getValue(Pic.HEART)
        assertEquals(Found(1000, "ЛЮБОВЬ", 0b101), f)
        assertEquals(2, f.looksSeen)
    }

    @Test fun `saved and read back the same, a word with a bar too`() {
        val f = Found(1_765_000_000_000, "A|B", 0b11)
        assertEquals(f, Found.decode(f.encode()))
        assertNull(Found.decode("garbage"))
    }

    @Test fun `latest first`() {
        val b = FoundPics()
        b.saw(Pic.STAR, 0, "ЗВЕЗДЫ", 10)
        b.saw(Pic.MOON, 0, "НОЧЬ", 30)
        b.saw(Pic.SUN, 0, "СОЛНЦЕ", 20)
        assertEquals(listOf(Pic.MOON, Pic.SUN, Pic.STAR), b.recent())
    }

    @Test fun `every picture has a still with something lit, and a dim outline`() {
        for (p in Pic.entries) {
            for (look in 0 until FoundPics.looks(p)) assertTrue("$p look $look is dark", PicTiles.still(p, look).any { it > 0.05f })
            val s = PicTiles.silhouette(p)
            assertTrue("$p outline", s.any { it > 0f } && s.all { it == 0f || it == PicTiles.SILHOUETTE })
        }
    }

    private fun line(s: Long, e: Long, vararg w: Pair<String, Long>) = LyricLine(s, e, w.joinToString(" ") { it.first }, w.toList())

    @Test fun `the engine tells of a word with a picture once while it plays, not while paused`() {
        val seen = ArrayList<Triple<Pic, Int, String>>()
        val e = KaraokeEngine()
        e.onPicture = { p, l, w -> seen += Triple(p, l, w) }
        val track = TrackInfo("T", "A", "", 20_000)
        val lyrics = Lyrics.Synced(listOf(line(500, 2500, "моя" to 500, "любовь" to 1000), line(4000, 6000, "под" to 4000, "звездами" to 4500)), wordSync = true)
        // paused: the song is drawn dimmed, nothing counts
        e.sync(PlayerState(access = true, track = track, playing = false, positionMs = 1200.0))
        e.setLyrics(track, lyrics)
        repeat(20) { e.frame(40) }
        assertTrue(seen.isEmpty())
        e.sync(PlayerState(access = true, track = track, playing = true, positionMs = 0.0))
        repeat(150) { e.frame(40) } // 6 s
        assertEquals(listOf(Pic.HEART, Pic.STAR), seen.map { it.first })
        assertEquals("ЛЮБОВЬ", seen[0].third)
        // still() is a preview: it does not count
        e.still()
        assertEquals(2, seen.size)
    }
}
