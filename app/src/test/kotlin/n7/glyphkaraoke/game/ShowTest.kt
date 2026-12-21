package n7.glyphkaraoke.game

import n7.glyphkaraoke.tools.chapterNames
import n7.glyphkaraoke.tools.showSong
import org.junit.Assert.*
import org.junit.Test

class ShowTest {
    @Test fun allStoriesFitOneToFourGapsAndRespectRotation() {
        assertEquals(20, NEW_PLOTS.size)
        assertEquals(28, EXTENDED_PLOTS.size)
        val words = chapterNames.mapValues { it.value.first } + mapOf(
            Pic.HEART to "Люблю", Pic.STAR to "Звёзды", Pic.SEA to "Море", Pic.CAT to "Кот",
            Pic.MOON to "Луна", Pic.CITY to "Город", Pic.RAIN to "Дождь", Pic.NOTE to "Песня",
        )
        for ((pic, plot) in EXTENDED_PLOTS) for (count in 1..4) {
            val text = List(count) { words.getValue(pic) }
            val song = showSong(text)
            val hits = song.fx.filter { it.type == FxType.PICT }
            assertEquals("$pic x$count", plot.chapters(count), hits.map { it.pv })
            assertTrue(hits.all { it.pic == pic && it.pv in 0 until PIC_LOOKS.getValue(pic) })
            if (pic in NEW_PLOTS) assertEquals(pic.name, 1, hits.count { it.cue?.ending == pic })
            if (count == 4) assertNotNull(hits.last().cue?.secret)
            for (hit in hits) for (ms in 0..1550 step 100) {
                val frame = song.frameAt(hit.s + ms.toDouble())
                assertTrue("$pic x$count at $ms", frame.any { it > .08f })
                assertTrue(frame.all { it in 0f..1f })
            }
            if (count == 3) {
                val next = showSong(text, shown = song.shownAfter)
                assertFalse(next.fx.any { it.cue?.ending != null })
                assertNotEquals(pic.name, hits.map { it.pv }, next.fx.filter { it.type == FxType.PICT }.map { it.pv })
            }
        }
    }

    @Test fun noShiftAndNoEffectsInClassicMode() {
        val lyrics = listOf("Луна", "Песня", "Море", "Мой дом", "Кот", "Луна")
        val classic = showSong(lyrics, null)
        val show = showSong(lyrics, ShowOptions(CompanionKind.FOX, true))
        assertEquals(classic.items.map { it.s to it.e }, show.items.map { it.s to it.e })
        assertEquals(classic.fx.map { it.s to it.e }, show.fx.map { it.s to it.e })
        assertTrue(classic.fx.none { it.cue != null })
        assertEquals(7, showSong(listOf("Ключ сердца")).fx.first { it.type == FxType.PICT }.pv)
        assertEquals(1, showSong(List(3) { "Кофе" }, interval = 3000).fx.count { it.cue != null })
        assertTrue(showSong(List(3) { "Кофе" }, interval = 1600).fx.none { it.cue != null })
    }

    @Test fun languageAndPersonalAssociationsAreLocalToShow() {
        for (word in listOf("amor", "corazón", "кохаю", "사랑", "sarang", "Amour", "liebe")) {
            assertEquals(word, Pic.HEART, showSong(listOf(word)).items.single().pic)
        }
        val s = ShowOptions(aliases = mapOf("кот" to Pic.CROWN, "зоя" to Pic.GEM))
        assertEquals(Pic.GEM, showSong(listOf("Зоя!"), s).items.single().pic)
        assertEquals(Pic.CROWN, showSong(listOf("Кот"), s).items.single().pic)
        assertEquals(Pic.CAT, showSong(listOf("Кот"), null).items.single().pic)
    }

    @Test fun allPairsWorkInEitherOrderAndRemainVisible() {
        assertEquals(40, PAIR_SCENES.size)
        assertEquals(40, PAIR_SCENES.map { setOf(it.subject, it.effect) }.toSet().size)
        for (pair in PAIR_SCENES) {
            val opt = ShowOptions(aliases = mapOf("alpha" to pair.subject, "beta" to pair.effect))
            for (text in listOf("alpha beta", "beta alpha")) {
                val s = showSong(listOf(text), opt)
                assertEquals(pair, s.fx.first().cue?.pair)
                assertTrue(s.frameAt(2100.0).count { it > .15f } >= 12)
            }
        }
        assertEquals(Pic.FIRE, showSong(listOf("Любовь огонь")).fx.first().cue?.pair?.effect)
        assertEquals(Pic.RAIN, showSong(listOf("Ночь дождь")).fx.first().cue?.pair?.effect)
    }

    @Test fun allTenBridgesLandExactlyAndCharactersReallyMove() {
        val word = Buf().also { Font.draw(it, "GO", 7, 9, 1.0) }
        val target = Buf().also { it.disc(12.0, 12.0, 6.0, .9) }
        fun bridge(k: Bridge, t: Double) = Buf().also { k.draw(it, word, target, t) }.a
        assertEquals(10, Bridge.entries.map { bridge(it, .42).toList() }.distinct().size)
        for (k in Bridge.entries) assertArrayEquals(target.a, bridge(k, 1.0), 0f)
        fun companion(k: CompanionKind, t: Double) = Buf().also { k.perform(it, t, 4500.0, BeatNow(t / 500, 500.0)) }.a
        assertEquals(5, CompanionKind.entries.map { companion(it, 500.0).toList() }.distinct().size)
        for (k in CompanionKind.entries) assertFalse(companion(k, 400.0).contentEquals(companion(k, 750.0)))
    }
}
