package n7.glyphkaraoke.widget

import n7.glyphkaraoke.game.LyricLine

/** The line being sung at a moment: its text, how many of its characters are sung already, and the line after it. */
data class LineAt(val text: String, val sung: Int, val next: String?) {
    companion object {
        /**
         * The line of [lines] sung at [t] ms. With word times the sung part grows word by word; without, it fills evenly
         * through the line. Before the first line: nothing sung yet and that line as the one to come.
         */
        fun of(lines: List<LyricLine>, t: Double): LineAt? {
            val shown = lines.filter { it.text.isNotBlank() }
            if (shown.isEmpty()) return null
            val k = shown.indexOfLast { it.s <= t }
            if (k < 0) return LineAt("", 0, shown.first().text)
            val line = shown[k]
            val next = shown.getOrNull(k + 1)
            val end = line.e?.toDouble() ?: next?.s?.toDouble() ?: (line.s + 4000.0)
            // a long silence after the line: it is over, show only what comes
            if (t > end + 1500 && next != null) return LineAt("", 0, next.text)
            val sung = when {
                t >= end -> line.text.length
                line.words != null && line.words.isNotEmpty() -> {
                    // the words are in the text in order: sung up to the end of the last word started
                    var pos = 0
                    var upTo = 0
                    for ((w, ws) in line.words) {
                        val at = line.text.indexOf(w, pos).takeIf { it >= 0 } ?: pos
                        pos = at + w.length
                        if (ws <= t) upTo = pos
                    }
                    upTo.coerceAtMost(line.text.length)
                }
                else -> ((t - line.s) / (end - line.s) * line.text.length).toInt().coerceIn(0, line.text.length)
            }
            return LineAt(line.text, sung, next?.text)
        }
    }
}
