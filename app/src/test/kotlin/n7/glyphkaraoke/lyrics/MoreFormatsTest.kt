package n7.glyphkaraoke.lyrics

import n7.glyphkaraoke.lyrics.MoreFormats.Candidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Made-up songs only. */
class MoreFormatsTest {

    private val track = TrackInfo("Лунный кот", "Тихий Двор", "", 201_000)

    @Test
    fun `pick takes the same artist and length, never a cover`() {
        val results = listOf(
            Candidate("1", "Лунный кот", "Cover Band", 201_000), // same title and length, somebody else
            Candidate("2", "Lunnyi kot", "Tihiy Dvor", 203_500), // transliterated, 2.5 s off
            Candidate("3", "Лунный кот (Live)", "Тихий Двор", 260_000), // the live take
        )
        assertEquals("2", MoreFormats.pick(results, track)?.id)
    }

    @Test
    fun `pick gives nothing when only another song of the artist is found`() {
        val results = listOf(Candidate("1", "Другая песня", "Тихий Двор", 150_000))
        assertNull(MoreFormats.pick(results, track))
    }

    @Test
    fun `without a length the title decides`() {
        val noLength = track.copy(durationMs = 0)
        val results = listOf(Candidate("1", "Другая песня", "Тихий Двор", 0), Candidate("2", "Лунный Кот!", "Тихий Двор", 0))
        assertEquals("2", MoreFormats.pick(results, noLength)?.id)
    }

    @Test
    fun `yrc gives word times and glues word pieces`() {
        val yrc = """
            {"t":0,"c":[{"tx":"作词: "},{"tx":"Somebody"}]}
            [12000,2000](12000,300,0)Ла (12300,200,0)ла (12500,400,0)Blin(12900,300,0)ding (13200,500,0)(эй)
            [9000,1000](9000,1000,0)Начало
        """.trimIndent()
        val l = MoreFormats.parseYrc(yrc)
        assertEquals(listOf(9000L, 12000L), l.map { it.s })
        assertEquals(14000L, l[1].e)
        assertEquals("Ла ла Blinding (эй)", l[1].text)
        assertEquals(listOf("Ла" to 12000L, "ла" to 12300L, "Blinding" to 12500L, "(эй)" to 13200L), l[1].words)
        assertEquals(listOf("Начало" to 9000L), l[0].words)
    }

    @Test
    fun `chinese credit lines are dropped from a song that is not chinese`() {
        val lrc = "[00:00.00]作词 : Кто-то\n[00:01.00]作曲 : Кто-то\n" + (1..10).joinToString("\n") { "[00:${10 + it}.00]строка $it" }
        val l = MoreFormats.netease(lrc, "")
        assertEquals(10, l.size)
        assertEquals("строка 1", l[0].text)
    }

    @Test
    fun `lrc is used when yrc is empty`() {
        val l = MoreFormats.netease("[00:05.00]Один\n[00:07.50]Два", null)
        assertEquals(listOf(5000L, 7500L), l.map { it.s })
        assertNull(l[0].words)
    }
}
