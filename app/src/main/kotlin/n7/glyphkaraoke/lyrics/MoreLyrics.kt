package n7.glyphkaraoke.lyrics

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import n7.glyphkaraoke.game.LyricLine
import org.json.JSONArray
import org.json.JSONObject

/**
 * Where the words come from when LRCLIB and the music folder have no timed ones: NetEase Cloud Music (word times for some
 * songs). Its own unofficial endpoints, used without an account: they may change or stop answering any day, and then the app
 * simply shows the title as before. Only the artist and title of the playing track are sent. A result counts only when
 * [MoreFormats.pick] finds it is the same song. Answers are cached in [dir] like LRCLIB's; "not found" for 7 days.
 * YouTube Music was tried and removed (14.12.2026): its terms forbid automated access, a risk for the whole Play account.
 */
class MoreLyrics(private val dir: File, private val userAgent: String) {

    private val lock = Mutex()

    /** Timed lyrics, or null when no fallback has them (or the phone is offline). */
    suspend fun lyricsFor(track: TrackInfo): Lyrics.Synced? = withContext(Dispatchers.IO) {
        lock.withLock {
            readCache(track)?.let { return@withLock it.getOrNull() }
            var failed = false
            for ((source, fetch) in listOf(Lyrics.Source.NETEASE to ::netease)) {
                val lines = try {
                    fetch(track)
                } catch (e: Exception) { // offline, blocked or the answer changed shape: cache nothing
                    failed = true
                    null
                }
                if (lines != null && lines.any { it.text.isNotBlank() }) {
                    writeCache(track, source, lines)
                    return@withLock Lyrics.Synced(lines, wordSync = lines.any { it.words != null }, source = source)
                }
            }
            if (!failed) writeCache(track, null, emptyList())
            null
        }
    }

    // ---------------- NetEase Cloud Music ----------------

    private fun netease(track: TrackInfo): List<LyricLine>? {
        val (artist, title) = LyricsFormats.query(track.title, track.artist)
        val form = mapOf("s" to "$artist $title", "type" to "1", "limit" to "10", "offset" to "0")
        val found = JSONObject(request("https://music.163.com/api/cloudsearch/pc", form = form, headers = NETEASE_HEADERS))
        val songs = found.optJSONObject("result")?.optJSONArray("songs") ?: return null
        val results = (0 until songs.length()).map { i ->
            val s = songs.getJSONObject(i)
            val ar = s.optJSONArray("ar") ?: JSONArray()
            MoreFormats.Candidate(
                id = s.optLong("id").toString(),
                title = s.optString("name"),
                artist = (0 until ar.length()).joinToString(", ") { ar.getJSONObject(it).optString("name") },
                durationMs = s.optLong("dt"),
            )
        }
        val song = MoreFormats.pick(results, track) ?: return null
        val q = "id=${song.id}&lv=-1&kv=-1&tv=-1&yv=-1&rv=-1"
        val l = JSONObject(request("https://music.163.com/api/song/lyric/v1?$q", headers = NETEASE_HEADERS))
        if (l.optBoolean("pureMusic")) return null
        return MoreFormats.netease(l.optJSONObject("lrc")?.optString("lyric"), l.optJSONObject("yrc")?.optString("lyric"))
    }

    // ---------------- HTTP ----------------

    /** GET, or POST of [form]; the body of a 200 answer, IOException on anything else. */
    private fun request(url: String, form: Map<String, String>? = null, headers: Map<String, String>): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8000
            conn.readTimeout = 12000
            conn.setRequestProperty("User-Agent", userAgent)
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            val body = when {
                form != null -> form.entries.joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, "UTF-8") }
                    .also { conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded") }
                else -> null
            }
            if (body != null) {
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            if (code != 200) throw IOException("$url $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    // ---------------- cache ----------------

    private fun file(track: TrackInfo): File {
        val h = MessageDigest.getInstance("SHA-1").digest(track.key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(dir, "$h.json")
    }

    /** null: not cached; a failure: cached "not found". */
    private fun readCache(track: TrackInfo): Result<Lyrics.Synced>? {
        val f = file(track)
        if (!f.isFile) return null
        return try {
            val o = JSONObject(f.readText())
            if (o.optBoolean("notFound")) {
                val stale = System.currentTimeMillis() - f.lastModified() > Lrclib.NOT_FOUND_TTL_MS || o.optInt("v") != CACHE_VERSION
                return if (stale) { f.delete(); null } else Result.failure(NoSuchElementException())
            }
            val source = Lyrics.Source.valueOf(o.getString("source"))
            val arr = o.getJSONArray("lines")
            val lines = (0 until arr.length()).map { i ->
                val l = arr.getJSONObject(i)
                val w = l.optJSONArray("w")
                LyricLine(l.getLong("s"), if (l.has("e")) l.getLong("e") else null, l.getString("t"),
                    w?.let { (0 until it.length()).map { j -> it.getJSONArray(j).let { p -> p.getString(0) to p.getLong(1) } } })
            }
            f.setLastModified(System.currentTimeMillis())
            Result.success(Lyrics.Synced(lines, wordSync = lines.any { it.words != null }, source = source))
        } catch (e: Exception) {
            f.delete()
            null
        }
    }

    private fun writeCache(track: TrackInfo, source: Lyrics.Source?, lines: List<LyricLine>) {
        dir.mkdirs()
        val o = JSONObject().put("v", CACHE_VERSION)
        if (source == null) o.put("notFound", true) else {
            o.put("source", source.name)
            o.put("lines", JSONArray(lines.map { l ->
                JSONObject().put("s", l.s).put("t", l.text).apply {
                    l.e?.let { put("e", it) }
                    l.words?.let { w -> put("w", JSONArray(w.map { JSONArray().put(it.first).put(it.second) })) }
                }
            }))
        }
        val f = file(track)
        val tmp = File(dir, f.name + ".tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(f)
        dir.listFiles { x -> x.name.endsWith(".json") }?.sortedByDescending { it.lastModified() }?.drop(Lrclib.MAX_FILES)?.forEach { it.delete() }
    }

    private companion object {
        /** Raise when the search or the parsing finds more: older "not found" entries are asked again. */
        const val CACHE_VERSION = 1
        val NETEASE_HEADERS = mapOf("Referer" to "https://music.163.com/")
    }
}
