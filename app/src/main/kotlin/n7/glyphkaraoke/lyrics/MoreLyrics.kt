package n7.glyphkaraoke.lyrics

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import n7.glyphkaraoke.game.LyricLine
import org.json.JSONArray
import org.json.JSONObject

/**
 * Where the words come from when LRCLIB has no timed ones: NetEase Cloud Music (word times for some
 * songs). Its own unofficial endpoints, used without an account: they may change or stop answering any day, and then the app
 * simply shows the title as before. Only the artist and title of the playing track are sent. A result counts only when
 * [MoreFormats.pick] finds it is the same song. Answers are cached in [dir] like LRCLIB's; "not found" for 7 days.
 * YouTube Music was tried and removed (14.12.2026): its terms forbid automated access, a risk for the whole Play account.
 */
class MoreLyrics(private val dir: File, private val userAgent: String) {

    private val lock = Mutex()
    private val aheadLock = Mutex()
    /** Songs looked up ahead ("ahead" held them read without romaji and pinyin: removed on the next look-up). */
    private val aheadDir = File(dir, "ahead2")

    /**
     * Looks up a queued song before it plays, for when LRCLIB has nothing timed: the same song in NetEase, in up to
     * [AHEAD_VERSIONS] versions of different lengths (a queue gives no length), each with its words. Quiet on any failure.
     */
    suspend fun prefetch(title: String, artist: String) = withContext(Dispatchers.IO) {
        aheadLock.withLock {
            File(dir, "ahead").takeIf { it.isDirectory }?.deleteRecursively()
            val (a, t) = LyricsFormats.query(title, artist)
            if (a.isBlank()) return@withLock
            val f = aheadFile(a, t)
            if (f.isFile && (f.length() > 2 || System.currentTimeMillis() - f.lastModified() < Lrclib.NOT_FOUND_TTL_MS)) return@withLock
            try {
                // the same artist, as [MoreFormats.pick] takes them when the song plays: the length chooses among them then
                val versions = search(a, t).filter { LyricsFormats.sameArtist(it.artist, a) }
                    .sortedByDescending { MoreFormats.sameTitle(it.title, t) }.distinctBy { it.durationMs / 3000 }.take(AHEAD_VERSIONS)
                val arr = JSONArray()
                for (v in versions) {
                    val lines = lyricOf(v.id) ?: continue
                    if (lines.none { it.text.isNotBlank() }) continue
                    arr.put(JSONObject().put("d", v.durationMs).put("t", v.title).put("lines", linesJson(lines)))
                }
                aheadDir.mkdirs()
                val tmp = File(aheadDir, f.name + ".tmp")
                tmp.writeText(arr.toString())
                tmp.renameTo(f)
                aheadDir.listFiles { x -> x.name.endsWith(".json") }?.sortedByDescending { it.lastModified() }?.drop(Lrclib.AHEAD_FILES)?.forEach { it.delete() }
            } catch (_: Exception) {
                // offline, blocked or a changed answer: nothing kept
            }
        }
    }

    /** The version of [track] looked up ahead: of its length within ±3 s, or the first when the player gives no length. */
    private fun fromAhead(track: TrackInfo): List<LyricLine>? {
        val (a, t) = LyricsFormats.query(track.title, track.artist)
        val f = aheadFile(a, t)
        if (!f.isFile) return null
        return try {
            val arr = JSONArray(f.readText())
            val all = (0 until arr.length()).map { arr.getJSONObject(it) }
            val v = if (track.durationMs > 0) all.filter { abs(it.optLong("d") - track.durationMs) <= 3000 }.minByOrNull { abs(it.optLong("d") - track.durationMs) }
            else all.firstOrNull { MoreFormats.sameTitle(it.optString("t"), t) }
            v?.let { linesOf(it.getJSONArray("lines")) }
        } catch (_: Exception) {
            null
        }
    }

    /** Looked up ahead not long ago and NetEase had no version of it: nothing to ask. */
    private fun aheadSaysNone(track: TrackInfo): Boolean {
        val (a, t) = LyricsFormats.query(track.title, track.artist)
        val f = aheadFile(a, t)
        return f.isFile && f.length() <= 2 && System.currentTimeMillis() - f.lastModified() < Lrclib.NOT_FOUND_TTL_MS
    }

    private fun aheadFile(artist: String, title: String): File {
        val key = "${artist.trim().lowercase()}|${title.trim().lowercase()}"
        val h = MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(aheadDir, "$h.json")
    }

    /** Timed lyrics, or null when no fallback has them (or the phone is offline). */
    suspend fun lyricsFor(track: TrackInfo, refresh: Boolean = false): Lyrics.Synced? = withContext(Dispatchers.IO) {
        lock.withLock {
            if (!refresh) readCache(track)?.let { return@withLock it.getOrNull() }
            // looked up ahead while it waited in the queue: no request
            if (!refresh) fromAhead(track)?.let { lines ->
                writeCache(track, Lyrics.Source.NETEASE, lines)
                return@withLock Lyrics.Synced(lines, wordSync = lines.any { it.words != null }, source = Lyrics.Source.NETEASE)
            }
            if (!refresh && aheadSaysNone(track)) { writeCache(track, null, emptyList()); return@withLock null }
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
        val song = MoreFormats.pick(search(artist, title), track) ?: return null
        return lyricOf(song.id)
    }

    private fun search(artist: String, title: String): List<MoreFormats.Candidate> {
        val form = mapOf("s" to "$artist $title", "type" to "1", "limit" to "10", "offset" to "0")
        val found = JSONObject(request("https://music.163.com/api/cloudsearch/pc", form = form, headers = NETEASE_HEADERS))
        val songs = found.optJSONObject("result")?.optJSONArray("songs") ?: return emptyList()
        return (0 until songs.length()).map { i ->
            val s = songs.getJSONObject(i)
            val ar = s.optJSONArray("ar") ?: JSONArray()
            MoreFormats.Candidate(
                id = s.optLong("id").toString(),
                title = s.optString("name"),
                artist = (0 until ar.length()).joinToString(", ") { ar.getJSONObject(it).optString("name") },
                durationMs = s.optLong("dt"),
            )
        }
    }

    private fun lyricOf(id: String): List<LyricLine>? {
        val q = "id=$id&lv=-1&kv=-1&tv=-1&yv=-1&rv=-1"
        val l = JSONObject(request("https://music.163.com/api/song/lyric/v1?$q", headers = NETEASE_HEADERS))
        if (l.optBoolean("pureMusic")) return null
        fun part(k: String) = l.optJSONObject(k)?.optString("lyric")?.takeIf { it.isNotBlank() }
        // romalrc: the romaji of a Japanese song for the LRC lines, yromalrc for the YRC ones (both a mora at a time)
        return MoreFormats.netease(part("lrc"), part("yrc"), part("romalrc"), part("yromalrc"))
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
            // an older version read the answer differently (before 2: Japanese without romaji, Chinese a word a line)
            if (o.optInt("v") != CACHE_VERSION) { f.delete(); return null }
            if (o.optBoolean("notFound")) {
                val stale = System.currentTimeMillis() - f.lastModified() > Lrclib.NOT_FOUND_TTL_MS
                return if (stale) { f.delete(); null } else Result.failure(NoSuchElementException())
            }
            val source = Lyrics.Source.valueOf(o.getString("source"))
            val lines = linesOf(o.getJSONArray("lines"))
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
            o.put("lines", linesJson(lines))
        }
        val f = file(track)
        val tmp = File(dir, f.name + ".tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(f)
        dir.listFiles { x -> x.name.endsWith(".json") }?.sortedByDescending { it.lastModified() }?.drop(Lrclib.MAX_FILES)?.forEach { it.delete() }
    }

    private fun linesJson(lines: List<LyricLine>) = JSONArray(lines.map { l ->
        JSONObject().put("s", l.s).put("t", l.text).apply {
            l.e?.let { put("e", it) }
            l.words?.let { w -> put("w", JSONArray(w.map { JSONArray().put(it.first).put(it.second) })) }
        }
    })

    private fun linesOf(arr: JSONArray) = (0 until arr.length()).map { i ->
        val l = arr.getJSONObject(i)
        val w = l.optJSONArray("w")
        LyricLine(l.getLong("s"), if (l.has("e")) l.getLong("e") else null, l.getString("t"),
            w?.let { (0 until it.length()).map { j -> it.getJSONArray(j).let { p -> p.getString(0) to p.getLong(1) } } })
    }

    private companion object {
        /** Versions of different lengths kept per song looked up ahead (each costs one more request). */
        const val AHEAD_VERSIONS = 3
        /** Raise when the search or the parsing finds more: older "not found" entries are asked again. */
        const val CACHE_VERSION = 2
        val NETEASE_HEADERS = mapOf("Referer" to "https://music.163.com/")
    }
}
