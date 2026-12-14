package n7.glyphkaraoke.game

/*
 * Pause scenes for supporters only (owner, 15.12.2026, the perk of "Угостить кофе"): a rock band on a stage, a DJ at the decks, the hall of a concert.
 * At the level of the app's own scenes (Scenes2.kt, Scenes3.kt): a hero, a little story, something on every beat; motion glides
 * ([glide]) and the beat shows as a pulse ([kick]); soft drawing between cells ([dot], [soft], [disc], [ring] in Grid.kt).
 * Pure functions of time: [t] ms into the pause of [d] ms, [beat] the beat count, [f] the fade in.
 */
internal fun stage1(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when (kind) {
        Inter.BAND -> band(b, t, d, beat, f)
        Inter.DJ -> dj(b, t, d, beat, f)
        Inter.CROWD -> crowd(b, t, d, beat, f)
        else -> {}
    }
}

// TODO: draw it. A placeholder: a dot that pulses on the beat.
@Suppress("UNUSED_PARAMETER")
private fun band(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    b.put(12, 12, f * (0.5 + 0.5 * kick(beat)))
}

// TODO: draw it. A placeholder: a dot that pulses on the beat.
@Suppress("UNUSED_PARAMETER")
private fun dj(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    b.put(12, 12, f * (0.5 + 0.5 * kick(beat)))
}

// TODO: draw it. A placeholder: a dot that pulses on the beat.
@Suppress("UNUSED_PARAMETER")
private fun crowd(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    b.put(12, 12, f * (0.5 + 0.5 * kick(beat)))
}
