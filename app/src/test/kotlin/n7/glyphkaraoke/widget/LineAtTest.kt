package n7.glyphkaraoke.widget

import n7.glyphkaraoke.game.LyricLine
import org.junit.Assert.assertEquals
import org.junit.Test

class LineAtTest {
    private val lines = listOf(
        LyricLine(1000, 3000, "Ты, конечно, знаешь", listOf("Ты," to 1000L, "конечно," to 1400L, "знаешь" to 2200L)),
        LyricLine(5000, null, "без времени слов"),
        LyricLine(12000, null, "последняя"),
    )

    @Test
    fun `sung part grows word by word, with the matrix's times when the line has none`() {
        assertEquals(LineAt("", 0, "Ты, конечно, знаешь"), LineAt.of(lines, 500.0))
        assertEquals(3, LineAt.of(lines, 1100.0)!!.sung)
        assertEquals("Ты, конечно,".length, LineAt.of(lines, 1500.0)!!.sung)
        assertEquals(LineAt("Ты, конечно, знаешь", 19, "без времени слов"), LineAt.of(lines, 3500.0))
        // without word times the words come when the matrix shows them, spread by syllables (без 5 s, времени 5.34 s, слов 6.11 s)
        assertEquals("без".length, LineAt.of(lines, 5200.0)!!.sung)
        assertEquals("без времени".length, LineAt.of(lines, 5400.0)!!.sung)
        assertEquals("без времени слов".length, LineAt.of(lines, 6200.0)!!.sung)
        // long after it ends (6.45 s) only the line to come is left
        assertEquals(LineAt("", 0, "последняя"), LineAt.of(lines, 8500.0))
        // the last line, then nothing more to come
        assertEquals(null, LineAt.of(lines, 13000.0)!!.next)
    }
}
