package n7.glyphkaraoke

import n7.glyphkaraoke.Settings.Brightness
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrightnessTest {
    @Test fun `bright by day is the frame as drawn`() {
        assertEquals(1f, Settings.matrixGain(Brightness.HIGH, nightDim = true, hour = 12))
    }

    @Test fun `each step is dimmer`() {
        val g = Brightness.entries.map { Settings.matrixGain(it, nightDim = false, hour = 12) }
        assertTrue(g.zipWithNext().all { (a, b) -> b < a })
    }

    @Test fun `night runs from ten to seven and only when on`() {
        for (h in 0..23) {
            val night = h >= 22 || h < 7
            val on = Settings.matrixGain(Brightness.MEDIUM, nightDim = true, hour = h)
            val off = Settings.matrixGain(Brightness.MEDIUM, nightDim = false, hour = h)
            assertEquals("hour $h", Brightness.MEDIUM.gain, off)
            assertEquals("hour $h", if (night) Brightness.MEDIUM.gain * Settings.NIGHT_GAIN else Brightness.MEDIUM.gain, on)
        }
    }

    @Test fun `dimmest still lights a full cell`() {
        val g = Settings.matrixGain(Brightness.LOW, nightDim = true, hour = 2)
        assertTrue(4095 * g >= 200)
    }
}
