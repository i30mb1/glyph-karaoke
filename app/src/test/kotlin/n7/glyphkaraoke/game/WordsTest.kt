package n7.glyphkaraoke.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordsTest {

    @Test
    fun `every derived form finds its picture`() {
        val bad = mutableListOf<String>()
        for ((pic, forms) in DICT_FORMS) for (w in forms) {
            val got = Words.accentOf(w).first
            if (got != pic) bad += "$w: want $pic got $got"
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun `look-alikes bring no picture`() {
        val bad = DICT_NONE.filter { Words.accentOf(it).first != null }.map { "$it: ${Words.accentOf(it).first}" }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun `dictionary covers all pictures`() {
        assertEquals(Pic.entries.toSet(), DICT_FORMS.keys)
        assertTrue(DICT_FORMS.values.sumOf { it.size } >= 464)
    }

    @Test
    fun `long words break where Russian hyphenation allows`() {
        assertEquals(listOf("ХО-", "ЧЕШЬ"), Words.chunk("ХОЧЕШЬ", 25))
        assertEquals(listOf("А-", "ПЕЛЬ-", "СИНОВ"), Words.chunk("АПЕЛЬСИНОВ", 25))
        assertEquals("ЗВЕЗ" to "ДЫ", Words.twoLines("ЗВЕЗДЫ"))
        assertEquals("ТОЛЬ" to "КО", Words.twoLines("ТОЛЬКО"))
        assertEquals("ГРУП" to "ПА", Words.twoLines("ГРУППА"))
        assertNull("no A / ROUND", Words.twoLines("AROUND")?.takeIf { it.first == "A" })
    }

    @Test
    fun `text is cleaned for the font`() {
        val d = Words.display("Умиpай!") // Latin p inside a Cyrillic word
        assertEquals("УМИРАЙ", d.s)
        assertTrue(d.ex)
        assertEquals("I'VE", Words.display("I've").s)
        assertEquals("ЕЛКА", Words.display("Ёлка").s)
    }

    @Test
    fun `repeated la la makes the wave, a single na does not`() {
        assertTrue(Words.accentOf("ла", "ла ла ла").second)
        assertTrue(!Words.accentOf("на", "я на тебя").second)
    }

    @Test
    fun `a word too wide for the big font takes the small one before splitting or scrolling`() {
        // every character of the big font has a 5-row small glyph
        for (c in FONT_SRC.keys + FONT_SAME.keys) assertTrue("no small $c", Small.width("$c") > 0 || c == ' ')
        for ((c, rows) in SMALL_SRC) assertEquals("$c", 5, rows.split('/').size)
        val one = Words.layout("ХОЧЕШЬ", LongWords.MIX).single()
        assertTrue(one.small && one.lines == listOf("ХОЧЕШЬ"))
        val two = Words.layout("АПЕЛЬСИНОВ", LongWords.MIX).single()
        assertTrue(two.small && two.lines.size == 2 && two.marquee == null)
        // a word that still fits the big font keeps it
        assertTrue(!Words.layout("ДОМ", LongWords.MIX).single().small)
    }
}
