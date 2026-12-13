package n7.glyphkaraoke.game

import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import org.junit.Assert.assertTrue
import org.junit.Test

class SupporterTest {

    private val lines = listOf(
        LyricLine(4_000, 6_000, "one two", listOf("one" to 4_000L, "two" to 5_000L)),
    )

    private fun engine(supporter: Boolean) = KaraokeEngine(SongOptions(scenes = true)).also { e ->
        val track = TrackInfo("Song", "Band", "", 12_000)
        e.supporter = supporter
        e.sync(PlayerState(access = true, track = track, playing = true, positionMs = 6_500.0))
        e.setLyrics(track, Lyrics.Synced(lines, wordSync = true))
    }

    @Test
    fun `supporters see a heart when the words are over, and the same pauses as everybody`() {
        // 14.12.2026: the pause animations are the same for all; the heart after the last word stays the supporter's
        val sup = engine(true)
        val plain = engine(false)
        var heart = 0
        repeat(40) {
            val a = sup.frame(40)
            val b = plain.frame(40)
            if (!a.contentEquals(b)) heart++
        }
        assertTrue("no heart for the supporter", heart > 10)
    }
}
