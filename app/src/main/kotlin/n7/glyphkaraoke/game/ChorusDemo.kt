package n7.glyphkaraoke.game

/** A made-up chorus, independent of playback, the collection and the user's look history. */
internal class ChorusDemo(word: String, show: ShowOptions? = null) {
    private val lines = List(3) { i ->
        val start = i * 12_000L
        LyricLine(start, start + 1300, word, listOf(word to start))
    }
    private val song = Song.build(SongSource("", "", 36_000, lines), SongOptions(noTitle = true, show = show))

    /** Skip the long instrumental sections between choruses in the short screen demo. */
    fun frame(ms: Long): FloatArray {
        val t = ms % LENGTH
        return song.frameAt((lines[(t / SCENE).toInt()].s + t % SCENE).toDouble())
    }

    companion object {
        const val SCENE = 3000L
        const val LENGTH = SCENE * 3
    }
}
