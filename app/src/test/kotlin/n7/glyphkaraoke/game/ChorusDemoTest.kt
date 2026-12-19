package n7.glyphkaraoke.game

import n7.glyphkaraoke.DemoPlaylist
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

    /** The same word in the chorus of song after song: the story comes round, the other looks come in between. */
    @Test fun aStoryComesOnceInARound() {
        for ((word, pic) in listOf("Люблю" to Pic.HEART, "Звёзды" to Pic.STAR, "Луна" to Pic.MOON, "Дождь" to Pic.RAIN, "Кот" to Pic.CAT)) {
            var shown = emptyMap<Pic, Int>()
            val songs = List(24) {
                val lines = List(3) { i -> LyricLine(i * 12_000L, i * 12_000L + 1300, word) }
                val song = Song.build(SongSource("", "", 29_000, lines), SongOptions(shown = shown))
                shown = song.shownAfter
                song.fx.filter { it.pic == pic }.map { it.pv }
            }
            val story = songs.first()
            val told = songs.indices.filter { songs[it] == story }
            println("story of $word: songs $told of $songs")
            assertTrue("$word: told only in songs $told", told.size >= 3)
            assertTrue("$word: told again at once, songs $told", told.zipWithNext().all { (a, b) -> b - a >= PIC_LOOKS.getValue(pic) / 4 })
            assertEquals("$word: looks never shown", PIC_LOOKS[pic], songs.flatten().distinct().size)
        }
    }

    private val newStories = mapOf(
        Pic.MOON to listOf("Луна", "Moon"), Pic.SEA to listOf("Море", "Sea"),
        Pic.CAT to listOf("Кот", "Cat"), Pic.NOTE to listOf("Песня", "Song"),
        Pic.CITY to listOf("Город", "City"), Pic.RAIN to listOf("Дождь", "Rain"),
    )

    @Test fun everyChorusPlaysThreeDistinctNewLooksInOrder() {
        for ((pic, words) in newStories) {
            val looks = CHORUS_LOOKS.filter { it.pic == pic }.map { it.pv }
            assertEquals(3, looks.distinct().size)
            for (word in words) assertEquals(word, looks, pictures(word, 0, 12000, 24000, pic = pic))
        }
        assertEquals(8, pictures("Pirate sea", 0, 12000, 24000, pic = Pic.SEA).first())
        assertEquals(11, pictures("Пруд и дождь", 0, 12000, 24000, pic = Pic.RAIN).first())
    }

    @Test fun miniatureMotionStaysClearOfTheWord() {
        for (look in CHORUS_LOOKS) {
            val frames = (0..1700 step 50).map { ms -> Buf().also { look.small(it, ms.toDouble()) }.a }
            val name = "${look.pic} ${look.pv}"
            assertTrue(name, frames.all { a -> a.any { it > .25f } && (200 until 425).all { a[it] == 0f } })
            assertTrue(name, frames.any { !frames.first().contentEquals(it) })
        }
    }

    @Test fun skippingRestartsTheSelectedStoryAndWrapsBothWays() {
        val playlist = DemoPlaylist(newStories.values.map { it.first() })
        val length = ChorusDemo.LENGTH
        assertEquals(5 * length, playlist.skip(2200, -1))
        assertEquals(0L, playlist.skip(6 * length - 1, 1))
        assertArrayEquals(ChorusDemo("Море").frame(0), playlist.frame(playlist.skip(1400, 1)), 0f)
    }

    @Test fun demoLoopsInBothLanguages() {
        for (word in listOf("Звёзды", "Stars", "Люблю", "Love") + newStories.values.flatten()) {
            val demo = ChorusDemo(word)
            for (ms in 0L until ChorusDemo.LENGTH step 50) {
                val frame = demo.frame(ms)
                assertTrue("$word dark at $ms", frame.any { it > 0.1f })
                assertArrayEquals(frame, demo.frame(ms + ChorusDemo.LENGTH), 0f)
            }
        }
    }
}
