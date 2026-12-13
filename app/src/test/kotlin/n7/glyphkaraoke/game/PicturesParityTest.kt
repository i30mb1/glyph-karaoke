package n7.glyphkaraoke.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** The pictures and interludes draw exactly what the prototype draws (fixture from docs/design/lyrics/fixtures.js). */
class PicturesParityTest {

    private class Case(val type: String, val kind: String, val t: Double, val d: Double, val cells: FloatArray)

    private fun load(): List<Case> {
        val stream = javaClass.classLoader!!.getResourceAsStream("parity.txt") ?: error("parity.txt not found")
        return stream.bufferedReader().readLines().mapNotNull { line ->
            val p = line.split('|')
            if (p.size < 5 || (p[0] != "pict" && p[0] != "inter")) return@mapNotNull null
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
        if (c.type == "pict") pict(Pic.valueOf(c.kind.uppercase()), b, c.t, c.d)
        else inter(Inter.valueOf(c.kind.uppercase()), b, c.t, c.d)
        return b
    }

    @Test
    fun picturesAndInterludesMatchThePrototype() {
        val cases = load()
        assertTrue("no pict/inter lines in parity.txt", cases.isNotEmpty())
        val failures = mutableListOf<String>()
        var picts = 0
        var inters = 0
        for (c in cases) {
            val b = render(c)
            val diffs = (0 until Grid.N * Grid.N).filter { abs(b.a[it] - c.cells[it]) > 0.002f }
            if (diffs.isEmpty()) {
                if (c.type == "pict") picts++ else inters++
                continue
            }
            val shown = diffs.take(8).joinToString(" ") { i ->
                "(${i % Grid.N},${i / Grid.N}) js=${c.cells[i]} kt=${"%.3f".format(b.a[i])}"
            }
            failures += "${c.type} ${c.kind} t=${c.t.toInt()} D=${c.d.toInt()}: ${diffs.size} cells differ: $shown"
        }
        val total = cases.size
        println("PicturesParityTest: pict passed $picts, inter passed $inters, of $total cases")
        assertEquals("${failures.size} of $total cases differ:\n" + failures.take(40).joinToString("\n"), 0, failures.size)
    }
}
