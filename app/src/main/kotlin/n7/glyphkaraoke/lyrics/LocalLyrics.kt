package n7.glyphkaraoke.lyrics

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import n7.glyphkaraoke.game.LyricLine

/**
 * The fallback when LRCLIB has no timed words: the music folder the owner picked once (Storage Access Framework, so no
 * storage permission). Looks for `<song>.lrc` and for lyrics inside MP3 (ID3 SYLT/USLT) and FLAC files whose name holds the
 * song title. The file list is kept for [INDEX_TTL_MS] so a library of thousands of files is walked rarely.
 */
class LocalLyrics(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("karaoke", Context.MODE_PRIVATE)
    private val resolver: ContentResolver = app.contentResolver

    private class Entry(val uri: Uri, val path: String, val name: String, val ext: String)

    private var index: List<Entry> = emptyList()
    private var indexedAt = 0L
    private var indexedFor: String? = null

    var folder: Uri?
        get() = prefs.getString(KEY_FOLDER, null)?.let(Uri::parse)
        set(v) = prefs.edit { if (v == null) remove(KEY_FOLDER) else putString(KEY_FOLDER, v.toString()) }

    /** Takes the folder the owner picked and keeps the access across restarts. */
    fun choose(uri: Uri) {
        folder?.let { old -> runCatching { resolver.releasePersistableUriPermission(old, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
        resolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        folder = uri
        indexedFor = null
    }

    fun forget() {
        folder?.let { old -> runCatching { resolver.releasePersistableUriPermission(old, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } }
        folder = null
        index = emptyList()
        indexedFor = null
    }

    /** A readable name of the folder for the app screen. */
    fun folderName(): String? = folder?.let { DocumentsContract.getTreeDocumentId(it).substringAfterLast(':').ifEmpty { "/" } }

    suspend fun find(track: TrackInfo): Lyrics.Synced? = withContext(Dispatchers.IO) {
        val root = folder ?: return@withContext null
        if (resolver.persistedUriPermissions.none { it.uri == root && it.isReadPermission }) return@withContext null
        val files = try { files(root) } catch (e: Exception) { return@withContext null }
        val (qa, qt) = LyricsFormats.query(track.title, track.artist)
        val title = norm(qt)
        if (title.length < 2) return@withContext null
        val artist = norm(qa)
        // the title must be in the file name; the artist in the name or a folder above lifts it
        val candidates = files.filter { title in norm(it.name) }
            .sortedByDescending { (if (artist.isNotEmpty() && artist in norm(it.path)) 2 else 0) + (if (it.ext == "lrc") 1 else 0) }
        for (c in candidates.take(MAX_TRIES)) {
            val lines = try { read(c) } catch (e: Exception) { null } ?: continue
            if (lines.any { it.text.isNotBlank() }) return@withContext Lyrics.Synced(lines, wordSync = lines.any { it.words != null }, source = Lyrics.Source.FILE)
        }
        null
    }

    private fun read(e: Entry): List<LyricLine>? {
        if (e.ext == "lrc") {
            val text = resolver.openInputStream(e.uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: return null
            return LyricsFormats.parseLrc(text.removePrefix("\uFEFF")).takeIf { l -> l.any { it.text.isNotBlank() } }
        }
        resolver.openInputStream(e.uri)?.use { input ->
            val first = ByteArray(10)
            if (input.readNBytes(first, 0, 10) < 10) return null
            val total = TagLyrics.tagSize(first) ?: FLAC_HEAD
            val rest = ByteArray(minOf(total, MAX_TAG) - 10)
            val n = input.readNBytes(rest, 0, rest.size)
            return TagLyrics.fromAudio(first + rest.copyOf(n))
        }
        return null
    }

    /** Every .lrc and audio file under the folder, walked again every [INDEX_TTL_MS]. */
    private fun files(root: Uri): List<Entry> {
        val now = SystemClock.elapsedRealtime()
        if (indexedFor == root.toString() && now - indexedAt < INDEX_TTL_MS) return index
        val out = ArrayList<Entry>()
        val stack = ArrayDeque<Pair<String, String>>()
        stack += DocumentsContract.getTreeDocumentId(root) to ""
        var dirs = 0
        while (stack.isNotEmpty() && dirs < MAX_DIRS && out.size < MAX_FILES) {
            val (doc, path) = stack.removeLast()
            dirs++
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(root, doc)
            resolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE), null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0) ?: continue
                    val name = c.getString(1) ?: continue
                    if (c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) { stack += id to "$path/$name"; continue }
                    val ext = name.substringAfterLast('.', "").lowercase()
                    if (ext in EXTS) out += Entry(DocumentsContract.buildDocumentUriUsingTree(root, id), "$path/$name", name.substringBeforeLast('.'), ext)
                }
            }
        }
        index = out
        indexedAt = now
        indexedFor = root.toString()
        return out
    }

    companion object {
        private const val KEY_FOLDER = "music_folder"
        private val EXTS = setOf("lrc", "mp3", "flac")
        private const val INDEX_TTL_MS = 30 * 60_000L
        private const val MAX_DIRS = 5000
        private const val MAX_FILES = 50_000
        private const val MAX_TRIES = 6
        private const val MAX_TAG = 4 shl 20
        private const val FLAC_HEAD = 1 shl 20

        /** Lower case, ё as е, letters and digits only: "Хочешь?" and "01. Хочешь" both hold "хочешь". */
        fun norm(s: String) = s.lowercase().replace('ё', 'е').filter { it.isLetterOrDigit() }
    }
}
