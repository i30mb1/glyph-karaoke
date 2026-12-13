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
}
