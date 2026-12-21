package n7.glyphkaraoke.widget

import n7.glyphkaraoke.game.LyricLine
import n7.glyphkaraoke.game.estimateWordTimes

/** The line being sung at a moment: its text, how many of its characters are sung already, and the line after it. */
data class LineAt(val text: String, val sung: Int, val next: String?) {
    /** Keep indices in the original UTF-16 text so timing and highlighting never shift. */
    fun challenge(): LineAt = copy(text = hideLast(text, sung), next = next?.let { hideLast(it, 0) })

    companion object {
        private val token = Regex("""\S+""")
        private val letter = Regex("""[\p{L}\p{M}\p{N}]""")

        private fun hideLast(line: String, sung: Int): String {
            val word = token.findAll(line).lastOrNull { letter.containsMatchIn(it.value) } ?: return line
            if (sung > word.range.first) return line
            return line.replaceRange(word.range, letter.replace(word.value) { "•".repeat(it.value.length) })
        }

        /**
         * The line of [lines] sung at [t] ms. The sung part grows word by word: by the word times, or without them by the
         * times the matrix gives the words (spread by syllables). Before the first line: nothing sung yet and that line as the one to come.
         */
        fun of(lines: List<LyricLine>, t: Double): LineAt? {
            val shown = lines.filter { it.text.isNotBlank() }
            if (shown.isEmpty()) return null
            val k = shown.indexOfLast { it.s <= t }
            if (k < 0) return LineAt("", 0, shown.first().text)
            val line = shown[k]
            val next = shown.getOrNull(k + 1)
            val nextS = next?.s ?: (line.s + 4000)
            val words = line.words?.takeIf { it.isNotEmpty() }
            val est = if (words == null) estimateWordTimes(line, nextS) else null
            val end = line.e?.toDouble() ?: est?.second?.toDouble() ?: nextS.toDouble()
            // a long silence after the line: it is over, show only what comes
            if (t > end + 1500 && next != null) return LineAt("", 0, next.text)
            val sung = when {
                t >= end -> line.text.length
                else -> {
                    // the words are in the text in order: sung up to the end of the last word started
                    var pos = 0
                    var upTo = 0
                    for ((w, ws) in words ?: est!!.first) {
                        val at = line.text.indexOf(w, pos).takeIf { it >= 0 } ?: pos
                        pos = at + w.length
                        if (ws <= t) upTo = pos
                    }
                    upTo.coerceAtMost(line.text.length)
                }
            }
            return LineAt(line.text, sung, next?.text)
        }
    }
}
