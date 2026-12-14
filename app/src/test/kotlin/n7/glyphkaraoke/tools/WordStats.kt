package n7.glyphkaraoke.tools

import java.io.File
import n7.glyphkaraoke.game.Words
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Which words of real songs the dictionary misses, and which pictures come up most: run over the phone's lyrics cache, pulled
 * outside the repo (real lyrics never go in it):
 * `adb exec-out run-as n7.glyphkaraoke tar cf - files/lyrics files/lyrics_more > lyr.tar`, unpack, turn each answer into a
 * text file of its lines without times (one song a file, `.txt`), then `WORDSTATS=<that folder> ./gradlew.bat :app:testDebugUnitTest --tests n7.glyphkaraoke.tools.WordStats --rerun -q`
 * → `app/build/wordstats.txt`: words counted by the songs they are in (a chorus sung ten times counts once).
 */
class WordStats {
    @Test fun stats() {
        val dir = System.getenv("WORDSTATS")
        assumeTrue(dir != null)
        val songs = File(dir!!).listFiles { f -> f.extension == "txt" }!!.map { it.readLines().filter { l -> l.isNotBlank() } }
        val missed = HashMap<String, MutableSet<Int>>()
        val pics = HashMap<String, MutableSet<Int>>()
        val tricks = HashMap<String, MutableSet<Int>>()
        val words = HashMap<String, MutableSet<Int>>() // per picture: which words brought it
        var all = 0
        var hit = 0
        songs.forEachIndexed { si, lines ->
            for (line in lines) for (raw in line.split(Regex("\\s+")).filter { it.isNotBlank() }) {
                val tok = Words.tokens(raw).joinToString("-")
                if (tok.isEmpty()) continue
                all++
                val a = Words.accentOf(raw, line)
                if (a.pic != null || a.trick != null || a.wave) hit++
                a.pic?.let { pics.getOrPut(it.name) { HashSet() } += si; words.getOrPut(it.name + " " + tok) { HashSet() } += si }
                a.trick?.let { tricks.getOrPut(it.name) { HashSet() } += si }
                if (a.pic == null && a.trick == null && !a.wave) missed.getOrPut(tok) { HashSet() } += si
            }
        }
        val out = StringBuilder()
        out.appendLine("songs ${songs.size}, words $all, with a picture, trick or wave ${"%.1f".format(100.0 * hit / all)} %")
        out.appendLine("\n# pictures by songs").appendLine(pics.entries.sortedByDescending { it.value.size }.joinToString("\n") { "${it.value.size}\t${it.key}" })
        out.appendLine("\n# tricks by songs").appendLine(tricks.entries.sortedByDescending { it.value.size }.joinToString("\n") { "${it.value.size}\t${it.key}" })
        out.appendLine("\n# words that bring a picture, by songs").appendLine(words.entries.sortedByDescending { it.value.size }.take(150).joinToString("\n") { "${it.value.size}\t${it.key}" })
        out.appendLine("\n# words with nothing, by songs").appendLine(missed.entries.sortedByDescending { it.value.size }.take(1500).joinToString("\n") { "${it.value.size}\t${it.key}" })
        File("build/wordstats.txt").writeText(out.toString())
    }
}
