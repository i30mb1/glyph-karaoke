package n7.glyphkaraoke.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Made-up lines only. */
class LookDealTest {

    private fun song(vararg lines: String, shown: Map<Pic, Int> = emptyMap()): Song {
        val ls = lines.mapIndexed { i, text -> LyricLine(4000L + i * 3000, 4000L + i * 3000 + 2500, text) }
        return Song.build(SongSource("Made Up", "Nobody", 4000L + lines.size * 3000 + 4000, ls), SongOptions(wordSync = false, shown = shown))
    }

    private fun hearts(s: Song) = s.items.filter { it.pic == Pic.HEART }

    private val plain = listOf("Моё сердце с тобой", "Моя любовь навеки", "Это сердце поёт", "Снова любовь пришла",
        "Твоё сердце горит", "Вся любовь до конца", "Наше сердце одно", "Эта любовь сейчас")

    @Test fun `a hint in the line picks the look`() {
        val s = song("Ключ от сердца моего", "Половинка сердца моего", "Стрела в моём сердце", "Я держу твоё сердце")
        assertEquals(listOf(7, 9, 6, 12), hearts(s).map { it.pv })
    }

    @Test fun `the same look never twice in a row, and all of them before any comes again`() {
        val s = song(*(plain + plain.map { "$it опять" }).toTypedArray())
        val pv = hearts(s).map { it.pv }
        assertEquals(16, pv.size)
        for (i in 1 until pv.size) assertNotEquals(pv[i - 1], pv[i])
        assertEquals(16, pv.toSet().size)
    }

    @Test fun `the next song goes on where the last stopped`() {
        val a = song(*plain.take(5).toTypedArray())
        val first = hearts(a).map { it.pv }.toSet()
        val b = song(*plain.take(5).toTypedArray(), shown = a.shownAfter)
        val next = hearts(b).map { it.pv }.toSet()
        assertTrue("$first $next", first.intersect(next).isEmpty())
        // without the shelf every song started on the same look
        assertEquals(hearts(a)[0].pv, hearts(song(*plain.take(5).toTypedArray()))[0].pv)
    }

    @Test fun `the chorus gets a loud look, a verse a quiet one`() {
        val s = song("Тихо бьётся моё сердце в ночи".replace("бьётся ", ""), "Любовь любовь любовь", "Любовь любовь любовь")
        val h = hearts(s)
        val loud = LookDeal.LOUD.getValue(Pic.HEART)
        val verse = h.first { !it.chorus }
        val chorus = h.first { it.chorus }
        assertTrue("${verse.pv}", verse.pv !in loud)
        assertTrue("${chorus.pv}", chorus.pv in loud)
    }

    @Test fun `every engine playing the track starts the same, the shelf moves on once`() {
        val shelf = LookShelf()
        val start = shelf.startFor("track A")
        shelf.ended("track A", mapOf(Pic.HEART to 0b111))
        assertEquals(start, shelf.startFor("track A"))
        shelf.ended("track A", mapOf(Pic.HEART to 0b1))
        assertEquals(mapOf(Pic.HEART to 0b111), shelf.startFor("track B"))
        val saved = shelf.save()
        assertEquals(mapOf(Pic.HEART to 0b111), LookShelf().also { it.load(saved) }.startFor("track C"))
    }
}
