package n7.glyphkaraoke.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * The pictures, the decorations round a word and the groove draw exactly what the prototype draws (fixture from
 * docs/design/lyrics/fixtures.js). The pause animations hit on the beat since 14.12.2026 and are the app's own, so their cases
 * are skipped, and so are the big pictures the app draws its own way ([OWN_PICS], small ones [OWN_DECOS]); how they look is in the atlas.
 */
class PicturesParityTest {

    private class Case(val type: String, val kind: String, val t: Double, val d: Double, val cells: FloatArray)

    private fun load(): List<Case> {
        val stream = javaClass.classLoader!!.getResourceAsStream("parity.txt") ?: error("parity.txt not found")
        return stream.bufferedReader().readLines().mapNotNull { line ->
            val p = line.split('|')
            if (p.size < 5 || p[0] !in setOf("pict", "deco", "groove")) return@mapNotNull null
            val cells = FloatArray(Grid.N * Grid.N)
            if (p[4].isNotEmpty()) for (c in p[4].split(',')) {
                val (i, v) = c.split(':')
                cells[i.toInt()] = v.toInt() / 1000f
            }
            Case(p[0], p[1], p[2].toDouble(), p[3].toDouble(), cells)
        }
    }

    private fun render(c: Case): Buf {
        val b = Buf()
        // "heart:1": the second look of the heart
        val pic = c.kind.substringBefore(':').uppercase()
        val pv = c.kind.substringAfter(':', "0").toInt()
        when (c.type) {
            "pict" -> pict(Pic.valueOf(pic), b, c.t, c.d, pv)
            "deco" -> deco(Pic.valueOf(pic), b, c.t, pv)
            // the groove: kind is the way (0..4, "s" for the small font), t is the step through two beats
            "groove" -> { val q = c.t.toInt(); groove(c.kind.take(1).toInt(), b, (q % 6) / 6.0, (q / 6) * 3 - 1, c.kind.endsWith("s")) }
            else -> error(c.type)
        }
        return b
    }

    @Test
    fun picturesAndInterludesMatchThePrototype() {
        val cases = load()
        assertTrue("no pict/inter lines in parity.txt", cases.isNotEmpty())
        val failures = mutableListOf<String>()
        var picts = 0
        var inters = 0
        var decos = 0
        for (c in cases) {
            // the big pictures the app draws its own way (BigPics.kt, 14.12.2026): the atlas shows them
            if (c.type == "pict") {
                val p = Pic.valueOf(c.kind.substringBefore(':').uppercase())
                val v = c.kind.substringAfter(':', "0").toInt()
                if (if (v == 0) p in OWN_PICS else (p to v) in OWN_LOOKS) continue
            }
            if (c.type == "deco" && OWN_DECOS.any { it.name.lowercase() == c.kind }) continue
            val b = render(c)
            val diffs = (0 until Grid.N * Grid.N).filter { abs(b.a[it] - c.cells[it]) > 0.002f }
            if (diffs.isEmpty()) {
                when (c.type) { "pict" -> picts++; "deco", "groove" -> decos++; else -> inters++ }
                continue
            }
            val shown = diffs.take(8).joinToString(" ") { i ->
                "(${i % Grid.N},${i / Grid.N}) js=${c.cells[i]} kt=${"%.3f".format(b.a[i])}"
            }
            failures += "${c.type} ${c.kind} t=${c.t.toInt()} D=${c.d.toInt()}: ${diffs.size} cells differ: $shown"
        }
        val total = cases.size
        println("PicturesParityTest: pict passed $picts, deco passed $decos, inter passed $inters, of $total cases")
        assertEquals("${failures.size} of $total cases differ:\n" + failures.take(40).joinToString("\n"), 0, failures.size)
    }
}
