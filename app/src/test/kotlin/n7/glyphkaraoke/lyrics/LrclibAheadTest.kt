package n7.glyphkaraoke.lyrics

import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

/** A song looked up ahead (from the player's queue) is taken from the kept matches by its length, with no request. */
class LrclibAheadTest {

    private fun record(id: Long, artist: String, sec: Double, lrc: String) = JSONObject()
        .put("id", id).put("trackName", "Paper Moon").put("artistName", artist).put("duration", sec).put("instrumental", false)
        .put("syncedLyrics", lrc).put("lyricsfile", JSONObject.NULL)

    private fun lrclibWithAhead(vararg records: JSONObject): Lrclib {
        val dir = Files.createTempDirectory("lrclib").toFile()
        // the user agent points nowhere: a request would fail, so a found song proves it came from the kept matches
        val client = Lrclib(dir, "test")
        val f = client.aheadFile("Glass Owls", "Paper Moon")
        f.parentFile.mkdirs()
        f.writeText(JSONArray().apply { records.forEach { put(it) } }.toString())
        return client
    }

    private fun firstLine(l: Lyrics) = (l as Lyrics.Synced).lines.first().text

    @Test
    fun `the kept match of the same length is used`() = runBlocking {
        val client = lrclibWithAhead(
            record(1, "Glass Owls", 241.0, "[00:10.00]radio edit"),
            record(2, "Glass Owls", 198.0, "[00:10.00]album version"),
        )
        assertEquals("album version", firstLine(client.lyricsFor(TrackInfo("Paper Moon", "Glass Owls", "", 199_000))))
    }

    @Test
    fun `a length the kept matches do not have is not guessed`() {
        val dir = Files.createTempDirectory("lrclib").toFile()
        val client = Lrclib(dir, "test")
        val f = client.aheadFile("Glass Owls", "Paper Moon")
        f.parentFile.mkdirs()
        f.writeText(JSONArray().put(record(1, "Glass Owls", 241.0, "[00:10.00]radio edit")).toString())
        // 3 minutes is far from 4: the kept match is skipped and the song is asked for as usual
        val m = Lrclib::class.java.getDeclaredMethod("fromAhead", String::class.java, String::class.java, TrackInfo::class.java)
        m.isAccessible = true
        assertEquals(null, m.invoke(client, "Glass Owls", "Paper Moon", TrackInfo("Paper Moon", "Glass Owls", "", 180_000)))
    }
}
