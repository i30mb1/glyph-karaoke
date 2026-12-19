package n7.glyphkaraoke.lyrics

import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/** Only a private UTF-8 copy for the chosen track. Never store a provider URI or a permission. */
internal class LocalLyrics(private val dir: File) {
    private fun file(key: String): File {
        val name = MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).joinToString("") { "%02x".format(it) }
        return File(dir, "$name.lrc")
    }

    fun read(track: TrackInfo): Lyrics.Synced? {
        val f = file(track.key)
        if (!f.isFile) return null
        return try { f.inputStream().use { parse(it, track)?.lyrics } } catch (_: java.io.IOException) { null }
    }

    fun save(choice: Choice) {
        dir.mkdirs()
        val tmp = File.createTempFile("import", ".tmp", dir)
        try {
            tmp.writeText(choice.text)
            // not File.renameTo: on Windows, where the tests run, it does not replace a file
            Files.move(tmp.toPath(), file(choice.key).toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            tmp.delete()
        }
    }

    fun remove(key: String) {
        val f = file(key)
        check(!f.exists() || f.delete())
    }

    class Choice(val key: String, val text: String, val lyrics: Lyrics.Synced)

    companion object {
        private const val LIMIT = 256 * 1024

        fun parse(input: InputStream, track: TrackInfo): Choice? {
            val bytes = input.readNBytes(LIMIT + 1)
            if (bytes.size > LIMIT) return null
            val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
            if ('\u0000' in text || '\uFFFD' in text || text.lineSequence().any { it.length > 2048 }) return null
            val lines = LyricsFormats.parseLrc(text)
            if (lines.size > 2000 || lines.none { it.text.isNotBlank() && (track.durationMs <= 0 || it.s < track.durationMs) }) return null
            // Guard against accidental chapter files and malformed word stamps.
            if (lines.any { line ->
                line.s > 3_600_000L || line.words.orEmpty().any { it.second !in line.s..3_600_000L } ||
                    line.words.orEmpty().zipWithNext().any { (a, b) -> b.second < a.second }
            }) return null
            return Choice(track.key, text, Lyrics.Synced(lines, lines.any { it.words != null }, Lyrics.Source.LOCAL))
        }
    }
}
