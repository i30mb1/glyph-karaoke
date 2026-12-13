package n7.glyphkaraoke.lyrics

import n7.glyphkaraoke.game.LyricLine

/** Text formats of LRCLIB records, parsed by hand: no YAML or JSON dependency, so they run in plain unit tests. */
object LyricsFormats {

    private val LRC_TIME = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val WORD_TIME = Regex("""<(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?>""")

    private fun stampMs(min: String, sec: String, frac: String): Long {
        val ms = when (frac.length) { 0 -> 0L; 1 -> frac.toLong() * 100; 2 -> frac.toLong() * 10; else -> frac.toLong() }
        return min.toLong() * 60_000 + sec.toLong() * 1000 + ms
    }

    /** `[mm:ss.xx] text` lines, several stamps per line allowed (`[00:12.00][01:30.00] chorus`), sorted by time. */
    fun parseLrc(lrc: String): List<LyricLine> {
        val out = ArrayList<LyricLine>()
        for (raw in lrc.lineSequence()) {
            val stamps = ArrayList<Long>()
            var rest = raw.trim()
            while (true) {
                val m = LRC_TIME.matchAt(rest, 0) ?: break
                val frac = m.groupValues[3]
                val ms = when (frac.length) { 0 -> 0L; 1 -> frac.toLong() * 100; 2 -> frac.toLong() * 10; else -> frac.toLong() }
                stamps += m.groupValues[1].toLong() * 60_000 + m.groupValues[2].toLong() * 1000 + ms
                rest = rest.substring(m.range.last + 1)
            }
            // enhanced LRC: "<00:12.30>word <00:12.80>word" gives every word its own time
            val words = WORD_TIME.findAll(rest).map { m ->
                val w = rest.substring(m.range.last + 1).substringBefore('<').trim()
                w to stampMs(m.groupValues[1], m.groupValues[2], m.groupValues[3])
            }.filter { it.first.isNotEmpty() }.toList().let { tagged ->
                // "[00:12.30]first <00:12.80>second": the first word starts with the line
                val lead = rest.substringBefore('<').trim()
                if (tagged.isNotEmpty() && lead.isNotEmpty() && stamps.size == 1) listOf(lead to stamps[0]) + tagged else tagged
            }
            val text = if (words.isEmpty()) rest.trim() else words.joinToString(" ") { it.first }
            for (s in stamps) out += LyricLine(s, null, text, words.takeIf { it.size > 1 && stamps.size == 1 })
        }
        out.sortBy { it.s }
        return out
    }

    /**
     * The `lyricsfile` of a word-synced record: YAML with `lines: - text / start_ms / end_ms / words: - text / start_ms`.
     * Only that subset is read. Returns null when nothing with word times is found, so the caller falls back to LRC.
     */
    fun parseLyricsfile(yaml: String): List<LyricLine>? {
        class W(var text: String? = null, var s: Long? = null)
        class L(var text: String = "", var s: Long = -1, var e: Long? = null, val words: MutableList<W> = ArrayList())
        val lines = ArrayList<L>()
        var inLines = false
        var itemIndent = -1 // indent of "- " that starts a line
        for (rawLine in yaml.lineSequence()) {
            if (rawLine.isBlank() || rawLine.trimStart().startsWith("#")) continue
            val indent = rawLine.length - rawLine.trimStart().length
            var t = rawLine.trim()
            if (indent == 0 && !t.startsWith("- ")) { inLines = t == "lines:"; continue }
            if (!inLines) continue
            val item = t.startsWith("- ")
            if (item) t = t.substring(2).trimStart()
            val col = rawLine.length - t.length // column of the key
            if (item && itemIndent < 0) itemIndent = indent
            if (item && indent == itemIndent) lines += L()
            val line = lines.lastOrNull() ?: continue
            if (item && indent > itemIndent) line.words += W()
            if (':' !in t) continue
            val key = t.substringBefore(':').trim()
            val value = unquote(t.substringAfter(':').trim())
            if (col == itemIndent + 2) when (key) {
                "text" -> line.text = value
                "start_ms" -> line.s = value.toLongOrNull() ?: -1
                "end_ms" -> line.e = value.toLongOrNull()
            } else if (col > itemIndent + 2) {
                val w = line.words.lastOrNull() ?: continue
                when (key) {
                    "text" -> w.text = value
                    "start_ms" -> w.s = value.toLongOrNull()
                }
            }
        }
        val out = lines.filter { it.s >= 0 }.map { l ->
            val words = l.words.mapNotNull { w -> val tx = w.text?.trim(); val s = w.s; if (tx.isNullOrEmpty() || s == null) null else tx to s }
            LyricLine(l.s, l.e, l.text, words.ifEmpty { null })
        }
        return out.takeIf { o -> o.isNotEmpty() && o.any { it.words != null } }
    }

    private fun unquote(v: String): String = when {
        v.length >= 2 && v.startsWith('\'') && v.endsWith('\'') -> v.substring(1, v.length - 1).replace("''", "'")
        v.length >= 2 && v.startsWith('"') && v.endsWith('"') -> v.substring(1, v.length - 1).replace("\\\"", "\"").replace("\\\\", "\\")
        else -> v
    }

    private val NOISE = listOf(
        Regex("""\s*[(\[](feat\.?|ft\.?|featuring|with)\s[^)\]]*[)\]]""", RegexOption.IGNORE_CASE),
        Regex("""\s*[(\[][^)\]]*(official|video|audio|lyrics?|visuali[sz]er|remaster(ed)?|live|mono|stereo|explicit|clean|radio edit|hd|hq|4k)[^)\]]*[)\]]""", RegexOption.IGNORE_CASE),
        Regex("""\s+-\s+.*(remaster(ed)?|live|version|edit|mix|mono|stereo).*$""", RegexOption.IGNORE_CASE),
        Regex("""\s+(feat\.?|ft\.?)\s.*$""", RegexOption.IGNORE_CASE),
    )

    /** Strips what players add to a title and LRCLIB does not have: `(feat. …)`, `- Remastered 2011`, `(Official Video)`. */
    fun cleanTitle(title: String): String {
        var s = title
        for (r in NOISE) s = r.replace(s, "")
        return s.trim().ifEmpty { title.trim() }
    }

    private val CYR_LAT = mapOf(
        'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "e", 'ж' to "zh", 'з' to "z", 'и' to "i",
        'й' to "i", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t",
        'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "c", 'ч' to "ch", 'ш' to "sh", 'щ' to "sh", 'ъ' to "", 'ы' to "i", 'ь' to "",
        'э' to "e", 'ю' to "u", 'я' to "a",
    )

    /** A rough sound key of a name in either alphabet: "Dawg" and "Дог", "Скриптонит" and "Skryptonite" come close. */
    fun soundKey(name: String): String {
        val lat = buildString { for (c in name.lowercase()) append(CYR_LAT[c] ?: c.toString()) }
        return lat.replace("ph", "f").replace("ck", "k").replace("aw", "o").replace("ou", "u").replace("ee", "i")
            .map { c -> when (c) { 'w' -> 'v'; 'c', 'q' -> 'k'; 'y', 'j' -> 'i'; 'x' -> 'k'; else -> c } }
            .filter { it in 'a'..'z' || it in '0'..'9' }
            .joinToString("").replace(Regex("[aeiou]+"), "a").replace(Regex("(.)\\1+"), "$1").trimEnd('a')
    }

    /** True when two artist names are the same act: one holds the other after cleaning, by spelling or by sound. */
    fun sameArtist(a: String, b: String): Boolean {
        fun parts(s: String) = s.split(Regex("(?i)\\s*(,|&|\\bfeat\\.?|\\bft\\.?|\\bx\\b|;)\\s*")).map { it.trim() }.filter { it.isNotEmpty() }
        for (x in parts(a)) for (y in parts(b)) {
            val nx = x.lowercase().filter { it.isLetterOrDigit() }
            val ny = y.lowercase().filter { it.isLetterOrDigit() }
            if (nx.isNotEmpty() && nx == ny) return true
            val kx = soundKey(x)
            val ky = soundKey(y)
            if (kx.length >= 3 && kx == ky) return true
        }
        return false
    }

    /**
     * Artist and title to look for. Videos (YouTube, VK) put both into the title, "Lil Uzi Vert - What You Saying [Official
     * Music Video]", with the channel as the artist: then the part before the dash is the artist when it is the channel's act,
     * or when the channel is a label or VEVO.
     */
    fun query(title: String, artist: String): Pair<String, String> {
        val t = cleanTitle(title)
        val a = cleanArtist(artist)
        val m = Regex("""^(.+?)\s+[-–—]\s+(.+)$""").find(t) ?: return a to t
        val left = m.groupValues[1].trim()
        val right = cleanTitle(m.groupValues[2]).trim().trimEnd('-', ' ')
        val channel = a.isEmpty() || Regex("""(?i)vevo|records|music|official|label|channel|tv$""").containsMatchIn(artist)
        return if (right.isNotEmpty() && (channel || sameArtist(left, a))) left to right else a to t
    }

    /** YouTube Music gives "Artist - Topic"; several artists come as "A, B" or "A & B": LRCLIB knows the first one. */
    fun cleanArtist(artist: String): String {
        val s = artist.replace(Regex("""\s+-\s+Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*(VEVO|Official)$""", RegexOption.IGNORE_CASE), "").trim()
        return s.ifEmpty { artist.trim() }
    }
}
