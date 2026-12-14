package n7.glyphkaraoke.game

/*
 * Pause scenes for supporters only (owner, 15.12.2026, the perk of "Угостить кофе"): the Glyph Pet hero dancing, a choir of cats on a fence, a karaoke bar.
 * At the level of the app's own scenes (Scenes2.kt, Scenes3.kt): a hero, a little story, something on every beat; motion glides
 * ([glide]) and the beat shows as a pulse ([kick]); soft drawing between cells ([dot], [soft], [disc], [ring] in Grid.kt).
 * Pure functions of time: [t] ms into the pause of [d] ms, [beat] the beat count, [f] the fade in.
 */
internal fun stage2(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    when (kind) {
        Inter.PET -> pet(b, t, d, beat, f)
        Inter.CHOIR -> choir(b, t, d, beat, f)
        Inter.KARAOKE -> karaoke(b, t, d, beat, f)
        else -> {}
    }
}

// TODO: draw it. A placeholder: a dot that pulses on the beat.
@Suppress("UNUSED_PARAMETER")
private fun pet(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    b.put(12, 12, f * (0.5 + 0.5 * kick(beat)))
}

// TODO: draw it. A placeholder: a dot that pulses on the beat.
@Suppress("UNUSED_PARAMETER")
private fun choir(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    b.put(12, 12, f * (0.5 + 0.5 * kick(beat)))
}

// TODO: draw it. A placeholder: a dot that pulses on the beat.
@Suppress("UNUSED_PARAMETER")
private fun karaoke(b: Buf, t: Double, d: Double, beat: Double, f: Double) {
    b.put(12, 12, f * (0.5 + 0.5 * kick(beat)))
}
