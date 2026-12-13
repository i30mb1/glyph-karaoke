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
    fun `sung part grows word by word, or evenly without word times`() {
        assertEquals(LineAt("", 0, "Ты, конечно, знаешь"), LineAt.of(lines, 500.0))
        assertEquals(3, LineAt.of(lines, 1100.0)!!.sung)
        assertEquals("Ты, конечно,".length, LineAt.of(lines, 1500.0)!!.sung)
        assertEquals(LineAt("Ты, конечно, знаешь", 19, "без времени слов"), LineAt.of(lines, 3500.0))
        // between 5 s and 12 s without an end: half way through the line at 8.5 s
        assertEquals(8, LineAt.of(lines, 8500.0)!!.sung)
        assertEquals("без времени слов", LineAt.of(lines, 8500.0)!!.text)
        // the last line, then nothing more to come
        assertEquals(null, LineAt.of(lines, 13000.0)!!.next)
    }
}
