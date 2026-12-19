package n7.glyphkaraoke.lyrics

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * lrclib.net: `/api/get` with title, artist, album and duration first (it matches ±2 s), then `/api/search` and the closest
 * duration within ±3 s that has timed lyrics. One request at a time; on 429/503 waits Retry-After once. Every answer is cached
 * in [dir] (last [MAX_FILES] tracks, a few MB); "not found" is cached for 7 days so a song LRCLIB lacks is not asked for on every play.
 *
 * [prefetch] looks up the songs waiting in the player's queue ahead of time. A queue gives no length, so it keeps every timed
 * match of the title and artist in `dir/ahead`; when the song comes, [lyricsFor] picks the one of its length from there with
 * no request, and the words are on at the first line even with a slow or lost connection.
 */
class Lrclib(private val dir: File, private val userAgent: String) {

    private val lock = Mutex()
    private val aheadLock = Mutex()
    private val aheadDir = File(dir, "ahead")

    /**
     * Looks up a queued song before it plays; quiet on any failure (the song is looked up again when it comes). True when
     * LRCLIB has timed words for it, false when it has none or the lookup failed (then the fallback is asked ahead).
     */
    suspend fun prefetch(title: String, artist: String): Boolean = withContext(Dispatchers.IO) {
        aheadLock.withLock {
            val (a, t) = LyricsFormats.query(title, artist)
            if (a.isBlank()) return@withLock false // a queue item without an artist: too unsure to match ahead
            val f = aheadFile(a, t)
            if (f.isFile && (f.length() > 2 || System.currentTimeMillis() - f.lastModified() < NOT_FOUND_TTL_MS)) return@withLock f.length() > 2
            try {
                fun timed(body: String?, sameArtist: Boolean): List<LrclibRecord> {
                    val arr = JSONArray(body ?: return emptyList())
                    return (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
                        .filter { !it.syncedLyrics.isNullOrBlank() || it.instrumental }
                        .filter { !sameArtist || LyricsFormats.sameArtist(it.artistName, a) }
                }
                var found = timed(get("/api/search", mapOf("track_name" to t, "artist_name" to a)), sameArtist = false)
                if (found.isEmpty()) found = timed(get("/api/search", mapOf("track_name" to t)), sameArtist = true)
                aheadDir.mkdirs()
                val arr = JSONArray()
                found.take(AHEAD_KEEP).forEach { arr.put(toJson(it)) }
                val tmp = File(aheadDir, f.name + ".tmp")
                tmp.writeText(arr.toString())
                tmp.renameTo(f)
                aheadDir.listFiles { x -> x.name.endsWith(".json") }?.sortedByDescending { it.lastModified() }?.drop(AHEAD_FILES)?.forEach { it.delete() }
                found.isNotEmpty()
            } catch (_: Exception) {
                false // offline or a bad answer: nothing kept, the song is looked up when it plays
            }
        }
    }

    /** The match for [track] among the songs looked up ahead, or null. */
    private fun fromAhead(artist: String, title: String, track: TrackInfo): LrclibRecord? {
        val f = aheadFile(artist, title)
        if (!f.isFile) return null
        return try {
            val arr = JSONArray(f.readText())
            val all = (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
            val sec = track.durationMs / 1000.0
            if (track.durationMs > 0) all.filter { abs(it.durationSec - sec) <= 2 }.minByOrNull { abs(it.durationSec - sec) }
            else all.firstOrNull { LyricsFormats.sameArtist(it.artistName, artist) }
        } catch (_: Exception) {
            null
        }
    }

    /** Looked up ahead not long ago and LRCLIB had nothing timed for it: the fallback is asked straight away. */
    private fun aheadSaysNone(artist: String, title: String): Boolean {
        val f = aheadFile(artist, title)
        return f.isFile && f.length() <= 2 && System.currentTimeMillis() - f.lastModified() < NOT_FOUND_TTL_MS
    }

    /** Where a song looked up ahead is kept, by the title and artist [LyricsFormats.query] makes of the player's. */
    internal fun aheadFile(artist: String, title: String): File {
        val key = "${artist.trim().lowercase()}|${title.trim().lowercase()}"
        val h = MessageDigest.getInstance("SHA-1").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(aheadDir, "$h.json")
    }

    suspend fun lyricsFor(track: TrackInfo, refresh: Boolean = false): Lyrics = withContext(Dispatchers.IO) {
        lock.withLock {
            if (!refresh) readCache(track)?.let { return@withLock it }
            val record = try {
                fetch(track, refresh)
            } catch (e: IOException) {
                return@withLock Lyrics.Unavailable
            } catch (_: org.json.JSONException) {
                return@withLock Lyrics.Unavailable
            }
            writeCache(track, record)
            record?.toLyrics() ?: Lyrics.NotFound
        }
    }

    private suspend fun fetch(track: TrackInfo, refresh: Boolean): LrclibRecord? {
        val (artist, title) = LyricsFormats.query(track.title, track.artist)
        // looked up ahead while it waited in the queue: no request, either way
        if (!refresh) fromAhead(artist, title, track)?.let { return it }
        if (!refresh && aheadSaysNone(artist, title)) return null
        val q = buildMap {
            put("track_name", title)
            put("artist_name", artist)
            if (track.album.isNotBlank()) put("album_name", track.album)
            if (track.durationMs > 0) put("duration", ((track.durationMs + 500) / 1000).toString())
        }
        get("/api/get", q)?.let { body -> return parse(JSONObject(body)) }
        val sec = track.durationMs / 1000.0
        fun pick(body: String?, sameArtist: Boolean): LrclibRecord? {
            val arr = JSONArray(body ?: return null)
            val timed = (0 until arr.length()).map { parse(arr.getJSONObject(it)) }.filter { !it.syncedLyrics.isNullOrBlank() || it.instrumental }
                .filter { !sameArtist || LyricsFormats.sameArtist(it.artistName, artist) }
            return if (track.durationMs > 0) timed.filter { abs(it.durationSec - sec) <= (if (sameArtist) 2 else 3) }.minByOrNull { abs(it.durationSec - sec) }
            else timed.firstOrNull()
        }
        pick(get("/api/search", mapOf("track_name" to title, "artist_name" to artist)), sameArtist = false)?.let { return it }
        // the player spells the artist differently (Latin / Cyrillic, "feat.", "&"): search by the title alone and keep only the
        // same artist and length, so a song of the same name by somebody else never comes up
        return pick(get("/api/search", mapOf("track_name" to title)), sameArtist = true)
    }

    /** Body of a 200 answer, null on 404; throws IOException on anything else so it is not cached. */
    private suspend fun get(path: String, query: Map<String, String>, retry: Boolean = true): String? {
        val qs = query.entries.joinToString("&") { (k, v) -> "$k=" + URLEncoder.encode(v, "UTF-8") }
        val conn = URL("https://lrclib.net$path?$qs").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8000
            conn.readTimeout = 12000
            conn.setRequestProperty("User-Agent", userAgent)
            conn.setRequestProperty("Accept", "application/json")
            when (val code = conn.responseCode) {
                200 -> return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                404 -> return null
                429, 503 -> {
                    if (!retry) throw IOException("lrclib $code")
                    val wait = conn.getHeaderField("Retry-After")?.toLongOrNull()?.coerceIn(1, 30) ?: 5
                    conn.disconnect()
                    delay(wait * 1000 + Random.nextLong(0, 2000))
                    return get(path, query, retry = false)
                }
                else -> throw IOException("lrclib $code")
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun parse(o: JSONObject) = LrclibRecord(
        id = o.optLong("id"),
        trackName = o.optString("trackName"),
        artistName = o.optString("artistName"),
        durationSec = o.optDouble("duration", 0.0),
        instrumental = o.optBoolean("instrumental"),
        syncedLyrics = o.optString("syncedLyrics").takeIf { o.has("syncedLyrics") && !o.isNull("syncedLyrics") && it.isNotBlank() },
        lyricsfile = o.optString("lyricsfile").takeIf { o.has("lyricsfile") && !o.isNull("lyricsfile") && it.isNotBlank() },
    )

    private fun file(track: TrackInfo): File {
        val h = MessageDigest.getInstance("SHA-1").digest(track.key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(dir, "$h.json")
    }

    private fun readCache(track: TrackInfo): Lyrics? {
        val f = file(track)
        if (!f.isFile) return null
        return try {
            val o = JSONObject(f.readText())
            if (o.optBoolean("notFound")) {
                val stale = System.currentTimeMillis() - f.lastModified() > NOT_FOUND_TTL_MS || o.optInt("search") != SEARCH_VERSION
                if (stale) { f.delete(); null } else Lyrics.NotFound
            } else {
                f.setLastModified(System.currentTimeMillis())
                parse(o).toLyrics()
            }
        } catch (e: Exception) {
            f.delete()
            null
        }
    }

    private fun writeCache(track: TrackInfo, record: LrclibRecord?) {
        dir.mkdirs()
        val o = if (record == null) JSONObject().put("notFound", true).put("search", SEARCH_VERSION) else toJson(record)
        val f = file(track)
        val tmp = File(dir, f.name + ".tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(f)
        dir.listFiles { x -> x.name.endsWith(".json") }?.sortedByDescending { it.lastModified() }?.drop(MAX_FILES)?.forEach { it.delete() }
    }

    private fun toJson(record: LrclibRecord) = JSONObject()
        .put("id", record.id).put("trackName", record.trackName).put("artistName", record.artistName)
        .put("duration", record.durationSec).put("instrumental", record.instrumental)
        .put("syncedLyrics", record.syncedLyrics ?: JSONObject.NULL).put("lyricsfile", record.lyricsfile ?: JSONObject.NULL)

    companion object {
        const val MAX_FILES = 500

        /** Matches kept per song looked up ahead: versions of other lengths (radio edit, live) are among them. */
        const val AHEAD_KEEP = 6

        /** Songs kept looked up ahead: up to ~60 KB each (several versions with their words), ~12 MB at most. */
        const val AHEAD_FILES = 200
        const val NOT_FOUND_TTL_MS = 7L * 24 * 3600 * 1000

        /** Raise when the search finds more: every "not found" made by an older search is asked again. */
        const val SEARCH_VERSION = 2
    }
}
