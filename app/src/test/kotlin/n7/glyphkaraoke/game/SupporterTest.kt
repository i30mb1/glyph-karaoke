package n7.glyphkaraoke.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SupporterTest {

    private val song = SongSource("Song", "Band", 120_000, listOf(
        LyricLine(40_000, 42_000, "one two", listOf("one" to 40_000L, "two" to 41_000L)),
        LyricLine(90_000, 92_000, "three four", listOf("three" to 90_000L, "four" to 91_000L)),
    ))

    @Test
    fun `supporters get the family interludes, everybody else the prototype rotation`() {
        // one interlude per wordless pause, the rotation starting from the title: over a few songs every one comes up
        val titles = (0 until 24).map { "Song ${'a' + it}" } // the rotation is 24 long for a supporter: a song for every place to start it
        val plain = titles.flatMap { t -> Song.build(SongSource(t, song.artist, song.end, song.lines), SongOptions()).fx.mapNotNull { it.inter } }
        val sup = titles.flatMap { t -> Song.build(SongSource(t, song.artist, song.end, song.lines), SongOptions(supporter = true)).fx.mapNotNull { it.inter } }
        assertTrue(plain.isNotEmpty() && plain.none { it !in Inter.BASIC })
        assertTrue(sup.containsAll(listOf(Inter.FLAME, Inter.HOURGLASS, Inter.FISH)))
    }

    @Test
    fun `family interludes stay in range and visible, and are drawn`() {
        val dump = StringBuilder()
        for (k in listOf(Inter.FLAME, Inter.HOURGLASS, Inter.FISH)) for (t in listOf(300.0, 1500.0, 2900.0)) {
            val b = Buf()
            inter(k, b, t, 4200.0)
            assertTrue("$k empty at $t", b.a.any { it > 0f })
            for (i in b.a.indices) {
                assertTrue(b.a[i] in 0f..1f)
                if (!Grid.VIS[i]) assertEquals(0f, b.a[i])
            }
            dump.append("$k t=$t\n")
            for (y in 0 until 25) { for (x in 0 until 25) { val v = b.a[y * 25 + x]; dump.append(if (v > 0.6f) '#' else if (v > 0.25f) '+' else if (v > 0f) '.' else ' ') }; dump.append('\n') }
        }
        File("build/family.txt").writeText(dump.toString())
    }
}
