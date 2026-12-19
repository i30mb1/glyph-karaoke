package n7.glyphkaraoke.game

import org.junit.Assert.*
import org.junit.Test

class ChorusDemoTest {
    private fun pictures(text: String, vararg times: Long, pic: Pic = Pic.STAR): List<Int> {
        val lines = times.map { LyricLine(it, it + 1300, text) }
        val song = Song.build(SongSource("", "", times.last() + 5000, lines), SongOptions())
        return song.fx.filter { it.pic == pic }.map { it.pv }
    }

    @Test fun storyCountsVisibleScenesOnly() {
        for (text in listOf("Звёзды", "Stars")) {
            assertEquals(listOf(2, 1, 6), pictures(text, 0, 4000, 12000, 24000))
        }
        assertEquals(3, pictures("Море звёзд", 0, 12000, 24000).first())
        assertNotEquals(listOf(2, 1), pictures("Stars", 0, 12000))
    }

    @Test fun heartsMeetUnlessTheLineAsksForAnotherPicture() {
        for (text in listOf("Люблю", "Love")) {
            assertEquals(listOf(6, 4, 13), pictures(text, 0, 12000, 24000, pic = Pic.HEART))
        }
        assertEquals(7, pictures("Ключ от сердца", 0, 12000, 24000, pic = Pic.HEART).first())
    }

    @Test fun demoLoopsInBothLanguages() {
        for (word in listOf("Звёзды", "Stars", "Люблю", "Love")) {
            val demo = ChorusDemo(word)
            for (ms in 0L until ChorusDemo.LENGTH step 50) {
                val frame = demo.frame(ms)
                assertTrue("$word dark at $ms", frame.any { it > 0.1f })
                assertArrayEquals(frame, demo.frame(ms + ChorusDemo.LENGTH), 0f)
            }
        }
    }
}
