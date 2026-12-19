package n7.glyphkaraoke.lyrics

import n7.glyphkaraoke.widget.LineAt
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalLyricsTest {
    @get:Rule val folder = TemporaryFolder()
    private val track = TrackInfo("Glass orbit", "Dots", "", 60_000)
    private fun parse(text: String) = LocalLyrics.parse(text.byteInputStream(), track)

    @Test fun wordTimingSurvivesImportAndReload() {
        val store = LocalLyrics(folder.newFolder())
        val choice = parse("\uFEFF[00:02.00]Собираю <00:03.00>звёзды\n[00:05.00]В карман")!!
        store.save(choice)
        val loaded = store.read(track)!!
        assertEquals(Lyrics.Source.LOCAL, loaded.source)
        assertTrue(loaded.wordSync)
        assertEquals(LineAt("Собираю звёзды", 7, "В карман"), LineAt.of(loaded.lines, 2500.0))
        assertEquals(14, LineAt.of(loaded.lines, 3100.0)!!.sung)
    }

    @Test fun choiceBelongsToOneTrackAndCanBeReplacedAndReset() {
        val store = LocalLyrics(folder.newFolder())
        store.save(parse("[00:02]First")!!)
        assertNull(store.read(track.copy(artist = "Different artist")))
        assertNull(store.read(track.copy(durationMs = 92_000)))
        val replacement = parse("[00:03][00:14]Second")!!
        assertFalse(replacement.lyrics.wordSync)
        store.save(replacement)
        assertEquals(listOf(3000L, 14000L), store.read(track)!!.lines.map { it.s })
        store.remove(track.key)
        assertNull(store.read(track))
    }

    @Test fun unusableInputIsRejectedBeforeSaving() {
        for (text in listOf("Untimed", "[00:01]  ", "[02:00]Too late", "[00:05]<00:03>A <00:07>B",
            "[00:00]A <00:03>B <00:02>C", "[00:00]bad\u0000", "[00:00]bad\uFFFD",
            "[00:01]"+ "a".repeat(2049), "[00:01]ok\n".repeat(2001), "[00:01]ok\n".repeat(30000))) {
            assertNull(text.take(20), parse(text))
        }
    }
}
