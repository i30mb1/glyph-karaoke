package n7.glyphkaraoke.lyrics

import n7.glyphkaraoke.game.LyricLine

/**
 * Lyrics stored inside audio files, parsed by hand (no tag library): ID3v2 SYLT (timed) and USLT (often holds LRC text) in MP3,
 * and LYRICS / SYNCEDLYRICS / UNSYNCEDLYRICS Vorbis comments in FLAC. Only timed lyrics are returned; plain text gives null.
 */
object TagLyrics {

    /** Timed lines from the start of an audio file ([head]: its first bytes, enough to hold the tag). */
    fun fromAudio(head: ByteArray): List<LyricLine>? = when {
        head.startsWith("ID3") -> id3(head)
        head.startsWith("fLaC") -> flac(head)
        else -> null
    }

    /** How many bytes of the file to read so the whole tag is in [fromAudio]'s input; null when there is no tag. */
    fun tagSize(first10: ByteArray): Int? = when {
        first10.size >= 10 && first10.startsWith("ID3") -> 10 + synchsafe(first10, 6) + 10
        first10.size >= 4 && first10.startsWith("fLaC") -> null // FLAC blocks are walked block by block: read a fixed amount
        else -> null
    }

    private fun ByteArray.startsWith(s: String) = size >= s.length && s.indices.all { this[it] == s[it].code.toByte() }

    private fun synchsafe(b: ByteArray, at: Int) =
        ((b[at].toInt() and 0x7f) shl 21) or ((b[at + 1].toInt() and 0x7f) shl 14) or ((b[at + 2].toInt() and 0x7f) shl 7) or (b[at + 3].toInt() and 0x7f)

    private fun int32(b: ByteArray, at: Int) =
        ((b[at].toInt() and 0xff) shl 24) or ((b[at + 1].toInt() and 0xff) shl 16) or ((b[at + 2].toInt() and 0xff) shl 8) or (b[at + 3].toInt() and 0xff)

    private fun le32(b: ByteArray, at: Int) =
        (b[at].toInt() and 0xff) or ((b[at + 1].toInt() and 0xff) shl 8) or ((b[at + 2].toInt() and 0xff) shl 16) or ((b[at + 3].toInt() and 0xff) shl 24)

    private fun id3(b: ByteArray): List<LyricLine>? {
        if (b.size < 10) return null
        val version = b[3].toInt()
        if (version !in 3..4) return null
        val end = minOf(b.size, 10 + synchsafe(b, 6))
        var p = 10
        if (b[5].toInt() and 0x40 != 0) p += if (version == 4) synchsafe(b, 10) else int32(b, 10) + 4 // extended header
        var uslt: List<LyricLine>? = null
        while (p + 10 <= end) {
            val id = String(b, p, 4, Charsets.ISO_8859_1)
            if (id[0] == '\u0000') break
            val size = if (version == 4) synchsafe(b, p + 4) else int32(b, p + 4)
            val body = p + 10
            if (size <= 0 || body + size > end) break
            when (id) {
                "SYLT" -> sylt(b, body, size)?.let { return it }
                "USLT" -> if (uslt == null) uslt = uslt(b, body, size)
            }
            p = body + size
        }
        return uslt
    }

    private fun charset(enc: Int) = when (enc) {
        1 -> Charsets.UTF_16
        2 -> Charsets.UTF_16BE
        3 -> Charsets.UTF_8
        else -> Charsets.ISO_8859_1
    }

    /** End of a terminated string in [enc] starting at [from] (index of the terminator), or [to]. */
    private fun term(b: ByteArray, from: Int, to: Int, enc: Int): Int {
        var i = from
        if (enc == 1 || enc == 2) {
            while (i + 1 < to) { if (b[i].toInt() == 0 && b[i + 1].toInt() == 0) return i; i += 2 }
            return to
        }
        while (i < to) { if (b[i].toInt() == 0) return i; i++ }
        return to
    }

    private fun termLen(enc: Int) = if (enc == 1 || enc == 2) 2 else 1

    /** USLT: encoding, language, descriptor, text. Many taggers put LRC in it. */
    private fun uslt(b: ByteArray, at: Int, size: Int): List<LyricLine>? {
        val end = at + size
        val enc = b[at].toInt()
        val descEnd = term(b, at + 4, end, enc)
        val start = minOf(end, descEnd + termLen(enc))
        val text = String(b, start, end - start, charset(enc)).trimEnd('\u0000')
        return LyricsFormats.parseLrc(text).takeIf { lines -> lines.any { it.text.isNotBlank() } }
    }

    /** SYLT: encoding, language, time format (2 = ms), content type, descriptor, then [text, 4-byte time] pairs. */
    private fun sylt(b: ByteArray, at: Int, size: Int): List<LyricLine>? {
        val end = at + size
        val enc = b[at].toInt()
        if (b[at + 4].toInt() != 2) return null // MPEG frame stamps: no way to turn them into ms without decoding
        var p = term(b, at + 6, end, enc) + termLen(enc)
        val parts = ArrayList<Pair<String, Long>>()
        while (p < end) {
            if (enc == 1 && p + 1 < end && (b[p].toInt() and 0xff) in intArrayOf(0xff, 0xfe) && (b[p + 1].toInt() and 0xff) in intArrayOf(0xff, 0xfe)) {
                // each UTF-16 string carries its own BOM
            }
            val tEnd = term(b, p, end, enc)
            val text = String(b, p, tEnd - p, charset(enc))
            val ts = tEnd + termLen(enc)
            if (ts + 4 > end) break
            parts += text to int32(b, ts).toLong()
            p = ts + 4
        }
        if (parts.isEmpty()) return null
        // A part that starts with a line break begins a new line; the parts of a line are its words.
        val lines = ArrayList<LyricLine>()
        var words = ArrayList<Pair<String, Long>>()
        fun flush() {
            if (words.isEmpty()) return
            val text = words.joinToString(" ") { it.first.trim() }.replace(Regex("\\s+"), " ").trim()
            if (text.isNotEmpty()) lines += LyricLine(words[0].second, null, text, words.filter { it.first.isNotBlank() }.map { it.first.trim() to it.second }.takeIf { it.size > 1 })
            words = ArrayList()
        }
        val perLine = parts.none { it.first.startsWith("\n") || it.first.startsWith("\r") }
        for ((t, ms) in parts) {
            if (perLine || t.startsWith("\n") || t.startsWith("\r")) flush()
            words += t.trim('\n', '\r') to ms
        }
        flush()
        return lines.takeIf { it.isNotEmpty() }
    }

    private fun flac(b: ByteArray): List<LyricLine>? {
        var p = 4
        while (p + 4 <= b.size) {
            val header = b[p].toInt() and 0xff
            val last = header and 0x80 != 0
            val type = header and 0x7f
            val len = ((b[p + 1].toInt() and 0xff) shl 16) or ((b[p + 2].toInt() and 0xff) shl 8) or (b[p + 3].toInt() and 0xff)
            val body = p + 4
            if (body + len > b.size) return null
            if (type == 4) return vorbis(b, body, body + len)
            if (last) return null
            p = body + len
        }
        return null
    }

    private fun vorbis(b: ByteArray, from: Int, to: Int): List<LyricLine>? {
        var p = from
        val vendor = le32(b, p)
        p += 4 + vendor
        if (p + 4 > to) return null
        val count = le32(b, p)
        p += 4
        val found = HashMap<String, String>()
        repeat(count) {
            if (p + 4 > to) return@repeat
            val len = le32(b, p)
            p += 4
            if (len < 0 || p + len > to) return@repeat
            val c = String(b, p, len, Charsets.UTF_8)
            p += len
            val key = c.substringBefore('=').uppercase()
            if (key in setOf("SYNCEDLYRICS", "LYRICS", "UNSYNCEDLYRICS")) found[key] = c.substringAfter('=')
        }
        for (key in listOf("SYNCEDLYRICS", "LYRICS", "UNSYNCEDLYRICS")) {
            val text = found[key] ?: continue
            LyricsFormats.parseLrc(text).takeIf { lines -> lines.any { it.text.isNotBlank() } }?.let { return it }
        }
        return null
    }
}
