package n7.glyphkaraoke.game

import java.util.Locale
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/**
 * The app draws exactly what the approved mockup draws: the same items, effects and frames as docs/design/lyrics/engine.js
 * for a made-up song (fixture written by docs/design/lyrics/fixtures.js; rerun it after changing the prototype).
 */
class SongParityTest {

    private val rows: List<List<String>> by lazy {
        javaClass.classLoader!!.getResourceAsStream("parity.txt")!!.bufferedReader(Charsets.UTF_8).readLines()
            .filter { it.isNotBlank() }.map { it.split('|') }
    }

    private val source: SongSource by lazy {
        val src = rows.first { it[0] == "src" }
        val lines = rows.filter { it[0] == "line" }.map { r ->
            LyricLine(r[1].toLong(), r[2].toLong(), r[3], r[4].split(';').map { w -> w.substringBefore('~') to w.substringAfter('~').toLong() })
        }
        SongSource(src[1], src[2], src[3].toLong(), lines)
    }

    private fun options(variant: String): SongOptions {
        val p = variant.split('-')
        // "grid": no word times, the beat of fixtures.js heard
        return SongOptions(mode = LongWords.valueOf(p[0].uppercase()), wordSync = p[1] == "sync", fx = p[2] == "fx",
            grid = if (p[1] == "grid") BeatGrid(480.0, 130.0) else null, ownWords = false)
    }

    private val variants get() = rows.filter { it[0] == "item" }.map { it[1] }.distinct()

    private fun Item.row(variant: String): String = listOf(
        "item", variant, text, s, e, pic?.name?.lowercase() ?: "-", if (wave) 1 else 0, style.name.lowercase(),
        if (inv) 1 else 0, if (rhyme) 1 else 0, if (held) 1 else 0, if (adlib) 1 else 0,
        trick?.name?.lowercase() ?: "-", num, if (reps > 0) "$rep/$reps" else "-",
        ((if (dots) "d" else "") + (if (caps) "c" else "") + (if (stut > 0) "s$stut" else "") + (run?.let { "r${it.first}-${it.second}" } ?: "") +
            (if (seqN > 0) "q$seq/$seqN" else "")).ifEmpty { "-" },
        frames.joinToString("+") { f -> f.marquee?.let { "~$it" } ?: ((if (f.small) "_" else "") + f.lines.joinToString("/") + "@" + String.format(Locale.US, "%.4f", f.f)) },
    ).joinToString("|")

    private fun Fx.row(variant: String): String {
        val kind = pic?.name?.lowercase() ?: inter?.name?.lowercase() ?: if (type == FxType.COUNT) Song.COUNTS[count] else "-"
        return listOf("fx", variant, type.name.lowercase(), kind, s, e).joinToString("|")
    }

    @Test
    fun `items match the prototype`() {
        for (v in variants) {
            val song = Song.build(source, options(v))
            val want = rows.filter { it[0] == "item" && it[1] == v }.map { it.joinToString("|") }
            assertEquals("items of $v", want.joinToString("\n"), song.items.joinToString("\n") { it.row(v) })
        }
    }

    @Test
    fun `effects match the prototype`() {
        for (v in variants) {
            val song = Song.build(source, options(v))
            val want = rows.filter { it[0] == "fx" && it[1] == v }.map { it.joinToString("|") }
            assertEquals("fx of $v", want.joinToString("\n"), song.fx.joinToString("\n") { it.row(v) })
        }
    }

    @Test
    fun `frames match the prototype`() {
        val bad = mutableListOf<String>()
        var checked = 0
        for (v in variants) {
            val song = Song.build(source, options(v))
            for (r in rows.filter { it[0] == "frame" && it[1] == v }) {
                val t = r[2].toDouble()
                // the pause animations hit on the beat since 14.12.2026 and are the app's own: the atlas shows them
                if (song.fx.any { it.type == FxType.INTER && t >= it.s - Song.XF && t < it.e + Song.XF }) continue
                // and so do the chorus flashes drawn with them (the rings stay the prototype's)
                if (song.fx.any { it.type == FxType.BURST && it.inter != Inter.RIPPLE && t >= it.s && t < it.e }) continue
                // and the big pictures the app draws its own way (a lone pause shows the note)
                if (song.fx.any { t >= it.s && t < it.e && ((it.type == FxType.PICT && (if (it.pv == 0) it.pic in OWN_PICS else (it.pic!! to it.pv) in OWN_LOOKS)) || (it.type == FxType.REST && it.lone)) }) continue
                val want = FloatArray(625)
                if (r[3].isNotEmpty()) r[3].split(',').forEach { c -> want[c.substringBefore(':').toInt()] = c.substringAfter(':').toInt() / 1000f }
                val got = song.frameAt(t)
                val diff = (0 until 625).filter { abs(got[it] - want[it]) > 0.002f }
                checked++
                if (diff.isNotEmpty() && bad.size < 20) bad += "$v t=$t cells " + diff.take(6).joinToString { "$it want ${want[it]} got ${got[it]}" }
            }
        }
        if (bad.isNotEmpty()) fail("${bad.size}+ of $checked frames differ:\n" + bad.joinToString("\n"))
    }
}
