package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/*
 * More looks of the pause animations everybody has from the first day (14.12.2026: a new player has five, and a slow song
 * showed the same five twenty times over). A song deals the looks in turn, like the looks of a picture ([PIC_LOOKS]); each
 * hits on the beat like its first look and leaves the same way ([EXIT]).
 *
 * To add one: raise the count here, a branch in [interLook], a clip in the atlas (AtlasExport: INTER_LOOKS_RU). The looks
 * themselves are drawn in StarterArt.kt.
 */
internal val INTER_LOOKS: Map<Inter, Int> = mapOf(Inter.RIPPLE to 3, Inter.EQ to 3, Inter.COMET to 2, Inter.RAIN to 2, Inter.WAVE to 3)

/** [kind]'s look [look] (from 1) at [t] ms of a pause of [d] ms; [beat] the beat count, [f] the fade-in. */
internal fun interLook(kind: Inter, look: Int, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when ("${kind.name}$look") {
        "RIPPLE1" -> fishPond(b, beat, f)
        "RIPPLE2" -> blackHole(b, beat, f)
        "EQ1" -> recorder(b, beat, f)
        "EQ2" -> speaker(b, beat, f)
        "COMET1" -> nightSky(b, beat, f)
        "RAIN1" -> snowman(b, t, d, beat, f)
        "WAVE1" -> guitar(b, beat, f)
        "WAVE2" -> jelly(b, beat, f)
    }
}
