package n7.glyphkaraoke.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsFormatsTest {

    @Test
    fun `lrc with several stamps, metadata and fractions`() {
        val l = LyricsFormats.parseLrc("[ar:Band]\n[00:12.5]one\n[00:01.20][01:02.003] two \n")
        assertEquals(listOf(1200L, 12500L, 62003L), l.map { it.s })
        assertEquals(listOf("two", "one", "two"), l.map { it.text })
    }

    @Test
    fun `enhanced lrc gives every word its time`() {
        val l = LyricsFormats.parseLrc("[00:10.00]Hello <00:10.50>dear <00:11.00>world")
        assertEquals("Hello dear world", l[0].text)
        assertEquals(listOf("Hello" to 10000L, "dear" to 10500L, "world" to 11000L), l[0].words)
    }

    @Test
    fun `lyricsfile yaml with quoted words`() {
        val yaml = """
            version: '1.0'
            metadata:
              title: Song
            lines:
            - text: Ты, конечно
              start_ms: 7600
              end_ms: 9604
              words:
              - text: 'Ты, '
                start_ms: 7600
              - text: конечно
                start_ms: 7840
            - text: '''Cause I can'
              start_ms: 10000
              words:
              - text: '''Cause '
                start_ms: 10000
        """.trimIndent()
        val l = LyricsFormats.parseLyricsfile(yaml)!!
        assertEquals(2, l.size)
        assertEquals(listOf("Ты," to 7600L, "конечно" to 7840L), l[0].words)
        assertEquals(9604L, l[0].e)
        assertEquals("'Cause I can", l[1].text)
    }

    @Test
    fun `player titles are cleaned for the search`() {
        assertEquals("Blinding Lights", LyricsFormats.cleanTitle("Blinding Lights (Official Video)"))
        assertEquals("Song", LyricsFormats.cleanTitle("Song (feat. Someone)"))
        assertEquals("Song", LyricsFormats.cleanTitle("Song - Remastered 2011"))
        assertEquals("Artist", LyricsFormats.cleanArtist("Artist - Topic"))
    }

    // --- tags inside audio files

}

class ArtistMatchTest {
    @Test
    fun `same act across alphabets and features, other acts not`() {
        assertTrue(LyricsFormats.sameArtist("Скриптонит", "Skryptonite"))
        assertTrue(LyricsFormats.sameArtist("Земфира feat. Кто-то", "Земфира"))
        assertTrue(LyricsFormats.sameArtist("Artur", "ARTUR"))
        assertTrue(!LyricsFormats.sameArtist("Нурминский", "Artur"))
        assertTrue(!LyricsFormats.sameArtist("ARCHI", "Арсен Шахунц"))
    }

    @Test
    fun `videos carry the artist in the title`() {
        assertEquals("Lil Uzi Vert" to "What You Saying", LyricsFormats.query("Lil Uzi Vert - What You Saying [Official Music Video]", "Lil Uzi Vert"))
        assertEquals("Lil Uzi Vert" to "What You Saying", LyricsFormats.query("Lil Uzi Vert - What You Saying (Official Video)", "LilUziVertVEVO"))
        assertEquals("Земфира" to "Хочешь?", LyricsFormats.query("Земфира — Хочешь?", "Some Label Records"))
        // an ordinary title with a dash stays whole
        assertEquals("Queen" to "Love Of My Life", LyricsFormats.query("Love Of My Life - Remastered 2011", "Queen"))
        assertEquals("Band" to "Part One - Part Two", LyricsFormats.query("Part One - Part Two", "Band"))
    }
}
