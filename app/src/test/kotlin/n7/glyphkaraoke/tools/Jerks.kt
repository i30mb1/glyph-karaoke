package n7.glyphkaraoke.tools

import java.io.File
import kotlin.math.abs
import kotlin.math.max
import n7.glyphkaraoke.game.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Looks for jerks in real songs, played frame by frame as on the matrix (owner, 16.12.2026): `JERKS=<folder of .txt with times>`
 * -> build/jerks.txt. A twitch: the picture changes and is back two frames later. Who did it: the trick, the groove, the entry...
 */
class Jerks {
    private fun d(a: FloatArray, b: FloatArray): Double { var s = 0.0; for (i in a.indices) s += abs(a[i] - b[i]); return s }

    @Test
    fun `jerks in real songs`() {
        val dir = System.getenv("JERKS"); assumeTrue(dir != null)
        val songs = File(dir!!).listFiles { f -> f.extension == "txt" }!!.sorted().map { f ->
            f.name to f.readLines().mapNotNull { Regex("""^\[(\d+):(\d+(?:\.\d+)?)]\s*(.*)$""").find(it)?.destructured }
                .map { (m, s, l) -> LyricLine(m.toLong() * 60_000 + (s.toDouble() * 1000).toLong(), null, l) }
        }.filter { (_, l) -> l.any { it.text.isNotBlank() } }
        val out = StringBuilder()
        class Sum { var frames = 0; var twitch = 0; var size = 0.0; var dark = 0; var jump = 0; var ex = "" }
        val by = HashMap<String, Sum>()
        var total = 0
        val darks = ArrayList<String>()
        val words = ArrayList<Long>()
        val looksT = HashMap<String, Sum>()
        for ((n, p) in songs.withIndex()) {
            val (title, lines) = p
            val s = Song.build(SongSource(title, "", lines.last().s + 6000, lines), SongOptions(scenes = true))
            s.items.forEach { words += it.e - it.s }
            val grid = BeatGrid(480.0, 0.0)
            var a: FloatArray? = null; var b: FloatArray? = null
            val hist = ArrayDeque<FloatArray>()
            var t = 0.0
            while (t < s.end - 1300) {
                val c = s.frameAt(t, grid.at(t))
                val it = s.items.firstOrNull { i -> t - 40 >= i.s && t - 40 < i.e }
                val fx = s.fx.filter { f -> t - 40 >= f.s && t - 40 < f.e }
                val age = it?.let { i -> t - 40 - i.s } ?: 999.0
                val who = if (it != null) {
                    val acts = listOfNotNull(it.trick?.let { "trick $it" }, "picture".takeIf { _ -> it.pic != null }, "wave".takeIf { _ -> it.wave }, "held".takeIf { _ -> it.held }, "shout!".takeIf { _ -> it.ex && age < 400 },
                        "stutter".takeIf { _ -> it.stut > 0 }, "rhyme".takeIf { _ -> it.rhyme }, "chorus".takeIf { _ -> it.inv }, "reps".takeIf { _ -> it.reps > 0 })
                    "word: " + (if (age < 160) "entry ${it.style} " else "") + acts.joinToString("+").ifEmpty { "groove ${it.line % 5}" }
                } else "pause: " + fx.joinToString("+") { f -> f.type.name + (f.inter?.let { " $it" } ?: "") }
                if (a != null && b != null) {
                    val light = max(4.0, b.sum().toDouble())
                    val go = d(a, b); val back = d(b, c); val ret = d(a, c)
                    val e = by.getOrPut(who) { Sum() }
                    total++; e.frames++
                    // back where it was after one, two or three frames away
                    val away = (1..3).any { k ->
                        val x = hist.getOrNull(hist.size - k) ?: return@any false // the frame before it left
                        val y = hist.getOrNull(hist.size - k + 1) ?: b!!
                        val out1 = d(x, y)
                        out1 > 0.25 * light && back > 0.25 * light && d(x, c) < 0.35 * minOf(out1, back)
                    }
                    if (away) {
                        e.twitch++; e.size += go / light
                        if (e.ex.isEmpty()) e.ex = "song $n at ${(t / 1000).toInt()} s ${it?.text ?: ""}"
                        fx.firstOrNull { f -> f.type == FxType.PICT }?.let { f -> looksT.getOrPut("${f.pic}${f.pv}") { Sum() }.twitch++ }
                        if (it?.pic != null) looksT.getOrPut("small ${it.pic}${it.pv}") { Sum() }.twitch++
                    }
                    if (b.sum() < 1 && a.sum() > 4 && c.sum() > 4) darks += "$n@${t.toInt()} $who"
                    if (b.sum() < 1 && a.sum() > 4 && c.sum() > 4) e.dark++
                }
                b?.let { x -> hist.addLast(x); if (hist.size > 3) hist.removeFirst() }
                a = b; b = c; t += 40
            }
        }
        words.sort()
        out.appendLine("songs ${songs.size}, frames $total, twitches ${by.values.sumOf { it.twitch }} = one in ${total / max(1, by.values.sumOf { it.twitch }) * 40} ms; dark blinks ${by.values.sumOf { it.dark }}")
        out.appendLine("words: shorter than 160 ms ${words.count { it < 160 }}, 240: ${words.count { it < 240 }}, 320: ${words.count { it < 320 }}, of ${words.size}, median ${words[words.size / 2]}")
        out.appendLine("twitches\tframes\tper second\tdark\twho\texample")
        by.entries.sortedByDescending { it.value.twitch }.take(60).forEach { (k, v) -> out.appendLine("${v.twitch}\t${v.frames}\t${"%.2f".format(v.twitch * 25.0 / v.frames)}\t${v.dark}\t$k\t${v.ex}") }
        out.appendLine("\nlooks: " + looksT.entries.sortedByDescending { it.value.twitch }.take(40).joinToString { "${it.key} ${it.value.twitch}" })
        out.appendLine("dark: " + darks.joinToString("; "))
        File("build/jerks.txt").writeText(out.toString())
    }
}
