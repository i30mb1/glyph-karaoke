package n7.glyphkaraoke.game

import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InkTest {

    @Test
    fun `a cell takes the colour of what is brightest on it`() {
        val b = Buf()
        b.ink(Ink.RED) { b.put(12, 12, 0.5) }
        b.ink(Ink.BLUE) { b.put(12, 12, 0.3) }
        assertEquals(Ink.RED, b.c[12 * 25 + 12])
        b.put(12, 12, 0.9)
        assertEquals(Ink.WHITE, b.c[12 * 25 + 12])
    }

    @Test
    fun `words are white, the picture after them is not`() {
        val lines = listOf(LyricLine(1_000, 2_000, "люблю", listOf("люблю" to 1_000L)), LyricLine(12_000, 13_000, "один", listOf("один" to 12_000L)))
        val s = Song.build(SongSource("Song", "Band", 20_000, lines), SongOptions())
        val ink = IntArray(625)
        val f = s.fx.first { it.type == FxType.PICT }
        val out = s.frameAt((f.s + f.e) / 2.0, ink = ink)
        assertTrue(out.indices.any { out[it] > 0.3f && ink[it] != Ink.WHITE })
        val w = s.frameAt(1_500.0, ink = ink)
        assertTrue(w.indices.any { w[it] > 0.9f && ink[it] == Ink.WHITE })
    }

    @Test
    fun `the engine hands out the colours of its frame, and unlit cells are white`() {
        val e = KaraokeEngine(SongOptions(scenes = true))
        val track = TrackInfo("Song", "Band", "", 60_000)
        e.sync(PlayerState(access = true, track = track, playing = true, positionMs = 9_000.0))
        e.setLyrics(track, Lyrics.Synced(listOf(LyricLine(30_000, 31_000, "one", listOf("one" to 30_000L))), wordSync = true))
        repeat(40) { e.frame(40) }
        val v = e.frame(40)
        assertTrue(v.indices.any { v[it] > 0 && e.colors[it] != Ink.WHITE })
    }

    @Test
    fun `a cover keeps its colours`() {
        // a red half and a blue half, each with a light stripe so there is something to show
        val px = IntArray(100 * 100) { val y = it / 100; val k = if (y % 20 < 10) 1 else 0; if (it % 100 < 50) (0xFF000000 or (if (k == 1) 0xFF2020 else 0x500808)).toInt() else (0xFF000000 or (if (k == 1) 0x3060FF else 0x081850)).toInt() }
        val c = Cover.fromArgb(100, 100, px)!!
        val l = c.inkAt(15.0, 37.0)
        val r = c.inkAt(60.0, 37.0)
        assertTrue((l shr 16 and 0xff) > 200 && (l and 0xff) < 100)
        assertTrue((r and 0xff) > 200 && (r shr 16 and 0xff) < 100)
    }
}
