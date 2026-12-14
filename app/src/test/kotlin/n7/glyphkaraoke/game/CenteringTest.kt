package n7.glyphkaraoke.game

import org.junit.Assert.assertTrue
import org.junit.Test

/** Pictures that stand alone sit in the middle of the round matrix: the owner saw the heart a row and a half too high. */
class CenteringTest {
    /** Middle of the box of everything lit over [d] ms, as offsets from the centre cell (12, 12). */
    private fun middle(d: Double, draw: (Buf, Double) -> Unit): Pair<Double, Double> {
        var x0 = 99; var y0 = 99; var x1 = -1; var y1 = -1
        var t = 0.0
        while (t < d) {
            val b = Buf(); draw(b, t)
            for (i in 0 until 625) if (b.a[i] > 0.05f) {
                val x = i % 25; val y = i / 25
                x0 = minOf(x0, x); x1 = maxOf(x1, x); y0 = minOf(y0, y); y1 = maxOf(y1, y)
            }
            t += 37.0
        }
        return (x0 + x1) / 2.0 - 12 to (y0 + y1) / 2.0 - 12
    }

    private val off = mutableListOf<String>()

    /** Notes [name] when it is off the middle; the test lists them all at the end. */
    private fun check(name: String, m: Pair<Double, Double>, vertical: Boolean) {
        if (kotlin.math.abs(m.first) > 0.5) off += "$name is ${m.first} cells off sideways"
        if (vertical && kotlin.math.abs(m.second) > 0.5) off += "$name is ${m.second} cells off up or down"
    }

    @Test
    fun `pictures and interludes are centred`() {
        // Fire, sea, car, sky, flower, rain, the house and the cigarette (smoke over them) and the glass (an olive drops in) and the waving hand (it rises from below), the rainbow (on its clouds) and the autumn leaves (falling to a heap), the two hugging, the mother and child and the one who feels (a chest from below) stand on the ground or hang from the sky; blood and crown sparkle above the shape.
        val upright = setOf(Pic.FIRE, Pic.SEA, Pic.CAR, Pic.SKY, Pic.FLOWER, Pic.RAIN, Pic.BLOOD, Pic.CROWN, Pic.NOTE, Pic.HOME, Pic.GLASS, Pic.SMOKE, Pic.HAND, Pic.RAINBOW, Pic.AUTUMN, Pic.HUG, Pic.MOM, Pic.FEEL)
        for (p in Pic.entries) check("$p", middle(1700.0) { b, t -> pict(p, b, t, 1700.0) }, p !in upright)
        // The equalizer, flame, the saucer, the sea with its boat and the pond (a drop falls into it) stand on a floor; the comet, fireworks and rain fly in from outside.
        val grounded = setOf(Inter.EQ, Inter.FLAME, Inter.FIREWORKS, Inter.ECG, Inter.UFO, Inter.COMET, Inter.WARP, Inter.RAIN, Inter.WAVE, Inter.RIPPLE,
            Inter.BIRDS, Inter.WHALE, Inter.CAT, Inter.ROCKET, Inter.LIGHTHOUSE,
            // the train runs on its rails, the wheel, the microphone and the jar stand on the ground
            Inter.TRAIN, Inter.WHEEL, Inter.MIC, Inter.JAR)
        // up to where it starts to leave: leaving, it moves off on purpose (sinks, slides, splits)
        for (k in Inter.entries) check("$k", middle(7500.0) { b, t -> inter(k, b, t, 8000.0, beat = t / 500) }, k !in grounded)
        assertTrue(off.joinToString("\n"), off.isEmpty())
    }
}
