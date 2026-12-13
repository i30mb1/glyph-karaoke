package n7.glyphkaraoke.lyrics

import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsFormatsTest {

    @Test
    fun `lrc with several stamps, metadata and fractions`() {
        val l = LyricsFormats.parseLrc("[ar:Band]\n[00:12.5]one\n[00:01.20][01:02.003] two \n")
        assertEquals(listOf(1200L, 12500L, 62003L), l.map { it.s })
        assertEquals(listOf("two", "one", "two"), l.map { it.text })
    }

    @Test
    fun `enhanced lrc gives every word its time`() {
        val l = LyricsFormats.parseLrc("[00:10.00]Hello <00:10.50>dear <00:11.00>world")
        assertEquals("Hello dear world", l[0].text)
        assertEquals(listOf("Hello" to 10000L, "dear" to 10500L, "world" to 11000L), l[0].words)
    }

    @Test
    fun `lyricsfile yaml with quoted words`() {
        val yaml = """
            version: '1.0'
            metadata:
              title: Song
            lines:
            - text: Ты, конечно
              start_ms: 7600
              end_ms: 9604
              words:
              - text: 'Ты, '
                start_ms: 7600
              - text: конечно
                start_ms: 7840
            - text: '''Cause I can'
              start_ms: 10000
              words:
              - text: '''Cause '
                start_ms: 10000
        """.trimIndent()
        val l = LyricsFormats.parseLyricsfile(yaml)!!
        assertEquals(2, l.size)
        assertEquals(listOf("Ты," to 7600L, "конечно" to 7840L), l[0].words)
        assertEquals(9604L, l[0].e)
        assertEquals("'Cause I can", l[1].text)
    }

    @Test
    fun `player titles are cleaned for the search`() {
        assertEquals("Blinding Lights", LyricsFormats.cleanTitle("Blinding Lights (Official Video)"))
        assertEquals("Song", LyricsFormats.cleanTitle("Song (feat. Someone)"))
        assertEquals("Song", LyricsFormats.cleanTitle("Song - Remastered 2011"))
        assertEquals("Artist", LyricsFormats.cleanArtist("Artist - Topic"))
    }

    // --- tags inside audio files

    private fun synchsafe(n: Int) = byteArrayOf((n shr 21 and 0x7f).toByte(), (n shr 14 and 0x7f).toByte(), (n shr 7 and 0x7f).toByte(), (n and 0x7f).toByte())

    private fun id3(vararg frames: Pair<String, ByteArray>): ByteArray {
        val body = ByteArrayOutputStream()
        for ((id, data) in frames) {
            body.write(id.toByteArray(Charsets.ISO_8859_1)); body.write(synchsafe(data.size)); body.write(byteArrayOf(0, 0)); body.write(data)
        }
        val b = body.toByteArray()
        return "ID3".toByteArray() + byteArrayOf(4, 0, 0) + synchsafe(b.size) + b + ByteArray(64) // then audio
    }

    private fun int32(n: Int) = byteArrayOf((n ushr 24).toByte(), (n ushr 16).toByte(), (n ushr 8).toByte(), n.toByte())

    @Test
    fun `id3 SYLT in ms, one part per word, line breaks start lines`() {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(3)); out.write("eng".toByteArray()); out.write(byteArrayOf(2, 1)); out.write(byteArrayOf(0)) // utf-8, ms, lyrics, empty descriptor
        for ((t, ms) in listOf("Я" to 1000, " люблю" to 1300, "\nтебя" to 2000, " всегда" to 2600)) {
            out.write(t.toByteArray(Charsets.UTF_8)); out.write(0); out.write(int32(ms))
        }
        val l = TagLyrics.fromAudio(id3("SYLT" to out.toByteArray()))!!
        assertEquals(listOf("Я люблю", "тебя всегда"), l.map { it.text })
        assertEquals(listOf(1000L, 2000L), l.map { it.s })
        assertEquals(listOf("тебя" to 2000L, "всегда" to 2600L), l[1].words)
    }

    @Test
    fun `id3 USLT holding lrc text, and plain text is not timed`() {
        fun uslt(text: String) = byteArrayOf(3) + "eng".toByteArray() + byteArrayOf(0) + text.toByteArray(Charsets.UTF_8)
        val l = TagLyrics.fromAudio(id3("TIT2" to byteArrayOf(3, 65), "USLT" to uslt("[00:05.00]Hello\n[00:07.00]World")))!!
        assertEquals(listOf("Hello", "World"), l.map { it.text })
        assertNull(TagLyrics.fromAudio(id3("USLT" to uslt("just words, no times"))))
        assertEquals(10 + 10 + 4 + 10, TagLyrics.tagSize(id3("USLT" to byteArrayOf(3, 1, 2, 3)).copyOf(10)))
    }

    @Test
    fun `flac vorbis comment LYRICS`() {
        fun le(n: Int) = byteArrayOf(n.toByte(), (n shr 8).toByte(), (n shr 16).toByte(), (n shr 24).toByte())
        val c = "LYRICS=[00:01.00]Raz\n[00:02.00]Dva".toByteArray()
        val vendor = "x".toByteArray()
        val block = le(vendor.size) + vendor + le(2) + le(5) + "A=bcd".toByteArray() + le(c.size) + c
        val streamInfo = ByteArray(34)
        val flac = "fLaC".toByteArray() + byteArrayOf(0, 0, 0, 34) + streamInfo + byteArrayOf((0x80 or 4).toByte(), 0, (block.size shr 8).toByte(), block.size.toByte()) + block
        val l = TagLyrics.fromAudio(flac)!!
        assertEquals(listOf("Raz", "Dva"), l.map { it.text })
    }

    @Test
    fun `file names match the song`() {
        assertTrue(LocalLyrics.norm("Хочешь") in LocalLyrics.norm("01. Земфира - Хочешь?"))
        assertTrue(LocalLyrics.norm("Ёлка") in LocalLyrics.norm("елка (remix)"))
    }
}

class ArtistMatchTest {
    @Test
    fun `same act across alphabets and features, other acts not`() {
        assertTrue(LyricsFormats.sameArtist("Скриптонит", "Skryptonite"))
        assertTrue(LyricsFormats.sameArtist("Земфира feat. Кто-то", "Земфира"))
        assertTrue(LyricsFormats.sameArtist("Artur", "ARTUR"))
        assertTrue(!LyricsFormats.sameArtist("Нурминский", "Artur"))
        assertTrue(!LyricsFormats.sameArtist("ARCHI", "Арсен Шахунц"))
    }

    @Test
    fun `videos carry the artist in the title`() {
        assertEquals("Lil Uzi Vert" to "What You Saying", LyricsFormats.query("Lil Uzi Vert - What You Saying [Official Music Video]", "Lil Uzi Vert"))
        assertEquals("Lil Uzi Vert" to "What You Saying", LyricsFormats.query("Lil Uzi Vert - What You Saying (Official Video)", "LilUziVertVEVO"))
        assertEquals("Земфира" to "Хочешь?", LyricsFormats.query("Земфира — Хочешь?", "Some Label Records"))
        // an ordinary title with a dash stays whole
        assertEquals("Queen" to "Love Of My Life", LyricsFormats.query("Love Of My Life - Remastered 2011", "Queen"))
        assertEquals("Band" to "Part One - Part Two", LyricsFormats.query("Part One - Part Two", "Band"))
    }
}
