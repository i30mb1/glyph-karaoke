package n7.glyphkaraoke.game

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.LocalLyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import n7.glyphkaraoke.tools.showSong
import n7.glyphkaraoke.widget.LineAt
import org.junit.Assert.*
import org.junit.Test

class PlaybackShowTest {
    @Test fun demoButtonsPlayAllChaptersInBothLanguages() {
        for (locale in listOf("values", "values-ru")) {
            fun strings(file: String, id: String): List<String> {
                val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                    .parse(File("src/main/res/$locale/$file.xml"))
                val arrays = xml.getElementsByTagName("string-array")
                val items = (0 until arrays.length).map(arrays::item)
                    .single { it.attributes.getNamedItem("name").textContent == id }.childNodes
                return (0 until items.length).map(items::item).filter { it.nodeName == "item" }.map { it.textContent }
            }
            val stories = strings("show", "show_words") + strings("strings", "demo_words")
            val pics = stories.map { word ->
                val hits = showSong(List(3) { word }).fx.filter { it.type == FxType.PICT }
                val pic = requireNotNull(hits.firstOrNull()?.pic) { "No picture for $word" }
                assertEquals(word, EXTENDED_PLOTS.getValue(pic).chapters(3), hits.map { it.pv })
                pic
            }
            assertEquals(EXTENDED_PLOTS.keys, pics.toSet())
            assertEquals(28, pics.size)
            assertEquals(CompanionKind.entries.size + 1, strings("show", "guests").size)
            assertEquals(Secret.entries.size, strings("show", "secrets").size)
        }
    }

    @Test fun discoveryOnlyDuringPlaybackAndOncePerShot() {
        val track = TrackInfo("Test", "Studio", "", 12000)
        val state = PlayerState(true, track, true, 2000.0)
        val lyrics = Lyrics.Synced(listOf(LyricLine(0, 1300, "Кофе", listOf("Кофе" to 0L))), true)
        val e = KaraokeEngine(SongOptions(noTitle = true, show = ShowOptions()))
        val found = mutableListOf<String>()
        e.onDiscovery = { found.add(it) }
        e.sync(state)
        e.setLyrics(track, lyrics)
        e.still()
        e.sync(state.copy(playing = false))
        e.frame(20)
        e.supporter = true
        e.sync(state)
        e.frame(20)
        assertTrue(found.isEmpty())
        e.supporter = false
        repeat(5) { e.frame(20) }
        assertEquals(1, found.count { it == "story_COFFEE" })
    }

    @Test fun noSecretsInPreviewLinesAndRevealOnTheLastBeat() {
        val input = LineAt("До луны! 🎶", 2, "О-о, огонь…")
        assertEquals(LineAt("До ••••! 🎶", 2, "О-о, •••••…"), input.challenge())
        assertEquals(input.text, input.copy(sung = 7).challenge().text)
        assertEquals(LineAt("", 0, "••••"), LineAt("", 0, "Снег").challenge())
        assertEquals("••", LineAt("사랑", 0, null).challenge().text)
        assertEquals("♪", LineAt("♪", 0, null).challenge().text)
        val lines = listOf(LyricLine(0, 1500, "I sing", listOf("I" to 0L, "sing" to 900L)))
        assertEquals("I ••••", LineAt.of(lines, 899.0)!!.challenge().text)
        assertEquals("I sing", LineAt.of(lines, 900.0)!!.challenge().text)
    }

    @Test fun corruptOrOverlongEntriesDoNotOverrideTheDictionary() {
        assertEquals(mapOf("corazon" to Pic.CAT), ShowWords.decode(setOf("Corazón|CAT", "no", "|CAT", "two words|CAT", "x|BAD")))
        assertNull(ShowWords.alias("а".repeat(33)))
        assertNull(ShowWords.alias("🎶"))
        assertEquals(32, ShowWords.decode((1..45).map { "w${'а' + it}|SUN" }.toSet()).size)
    }

    @Test fun echoesAndAdditionalRepeatsDoNotDisplaceTheEnding() {
        for ((pic, sample) in n7.glyphkaraoke.tools.chapterNames) {
            val echo = "${sample.first} ${sample.first}"
            val once = showSong(listOf(echo))
            assertEquals(pic.name, pic, once.fx.first().cue?.ending)
            val repeated = showSong(List(6) { echo })
            assertEquals(pic.name, 1, repeated.fx.count { it.cue?.ending == pic })
            assertEquals(pic.name, NEW_PLOTS.getValue(pic).chapters(4),
                repeated.fx.filter { it.cue != null }.take(4).map { it.pv })
            assertTrue(repeated.items.zipWithNext().none { (first, second) -> first.pv == second.pv })
        }
    }

    @Test fun importedExampleKeepsTimingAndPlaysBothPlots() {
        val track = TrackInfo("Orbit", "Studio", "", 80000)
        val file = File("../docs/design/atlas/GlyphShow.lrc")
        val lyrics = file.inputStream().use { LocalLyrics.parse(it, track) }!!.lyrics
        assertTrue(lyrics.wordSync)
        val src = SongSource(track.title, track.artist, track.durationMs, lyrics.lines)
        val opt = SongOptions(scenes = true)
        val basic = Song.build(src, opt)
        val expanded = Song.build(src, opt.copy(show = ShowOptions(CompanionKind.OWL, party = true)))
        assertEquals(basic.items.map { it.s to it.e }, expanded.items.map { it.s to it.e })
        assertEquals(listOf(Pic.COFFEE, Pic.MAIL), expanded.fx.mapNotNull { it.cue?.ending })
        assertEquals(5, expanded.fx.count { it.cue?.pair != null })
        assertNotNull(expanded.fx.first { it.cue != null && it.s in 38000..43000 }.cue?.secret)
        assertEquals("Мне ••••", LineAt.of(lyrics.lines, 2100.0)!!.challenge().text)
        assertEquals("Мне кофе", LineAt.of(lyrics.lines, 2550.0)!!.challenge().text)
        for (t in 2000..74000 step 100) {
            val frame = expanded.frameAt(t.toDouble())
            assertTrue("out of range at $t", frame.all { it in 0f..1f })
        }
    }

    @Test fun partyAndTempoHaveSeparatePlaylists() {
        val s = showSong(listOf("Кофе"))
        s.pulse = BeatGrid(680.0, 0.0)
        assertTrue(Inter.WHALE in s.interludes())
        s.pulse = BeatGrid(370.0, 0.0)
        assertFalse(Inter.WHALE in s.interludes())
        assertTrue(Inter.ROCKET in s.interludes())
        val party = showSong(List(8) { "Кофе" }, ShowOptions(party = true))
        assertEquals(PARTY_SCENES.toSet(), party.fx.filter { it.type == FxType.INTER }.map { it.inter }.toSet())
    }
}
