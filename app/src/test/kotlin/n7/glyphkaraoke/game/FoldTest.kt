package n7.glyphkaraoke.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Other alphabets come out as letters the font has, the same way the prototype spells them. */
class FoldTest {

    @Test
    fun `texts of other alphabets are spelled like in the prototype`() {
        val rows = javaClass.classLoader!!.getResourceAsStream("parity.txt")!!.bufferedReader(Charsets.UTF_8).readLines()
            .filter { it.startsWith("fold|") }.map { it.split('|') }
        assertTrue("no fold lines in parity.txt", rows.size >= 30)
        val bad = rows.filter { Words.display(it[1]).s != it[2] }.map { "${it[1]}: want ${it[2]} got ${Words.display(it[1]).s}" }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun `marks come off Latin letters and stay on Russian ones`() {
        assertEquals("CORAZON", Words.display("corazón").s)
        assertEquals("STRASSE", Words.display("Straße").s)
        assertEquals("ЕЛКА Й ЕЖ", Words.display("Ёлка й ёж").s)
        // й typed as и + a separate breve is still й
        assertEquals("МОЙ", Words.display("мой").s)
    }

    @Test
    fun `Ukrainian and Belarusian letters have glyphs in both fonts`() {
        for (c in "ІЇЄҐЎ") {
            assertEquals("$c big", 7, Font.glyph(c)!!.size)
            assertEquals("$c small", 5, Small.glyph(c)!!.size)
        }
        assertEquals("ВІН ЇДЕ В КИЇВ", Words.display("Він їде в Київ").s)
    }

    @Test
    fun `Korean is spelled in Latin letters`() {
        assertEquals("SARANGHAE", Words.display("사랑해").s)
        assertEquals("JOAHAEYO", Words.display("좋아해요").s)
        assertEquals("PPALLI", Words.display("빨리").s)
    }

    @Test
    fun `a word in Chinese characters is left out and the rest stays`() {
        assertEquals("", Words.display("君の名は").s)
        assertEquals("LOVE SARANG", Words.display("愛 love 사랑").s)
    }

    @Test
    fun `lines of another alphabet are not all taken for one chorus`() {
        val lines = listOf("사랑해 너를", "보고 싶어", "어디에 있니").mapIndexed { i, t -> LyricLine(5000L + i * 4000, null, t) }
        val song = Song.build(SongSource("T", "A", 30000, lines), SongOptions())
        assertEquals(3, song.lineItems.size)
        assertFalse(song.items.any { it.chorus })
        assertTrue(song.items.all { it.text.all { c -> c in 'A'..'Z' || c == ' ' } })
    }

    @Test
    fun `syllables are counted in the spelled word`() {
        assertEquals(4, Words.syllables("사랑해")) // sa-ra-nghae: a, a, a, e
        assertEquals(3, Words.syllables("corazón"))
    }
}
