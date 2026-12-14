package n7.glyphkaraoke.game

/** The tiles of the board of pause animations on the app screen: every animation, its picture and its loop. All are open. */
object Tiles {
    /** Every pause animation, in the order of the board: scenes and big pictures spread between the calm ones. */
    val ALL: List<Inter> = listOf(
        Inter.RIPPLE, Inter.EQ, Inter.COMET, Inter.RAIN, Inter.WAVE,
        Inter.UFO, Inter.VINYL, Inter.TENNIS, Inter.FLAME, Inter.FIREWORKS, Inter.GLOBE, Inter.SNAKE, Inter.SPIRAL, Inter.DNA,
        Inter.CUBE, Inter.LAVA, Inter.WARP, Inter.RADAR, Inter.ECG, Inter.CRADLE, Inter.MATRIX, Inter.TUNNEL, Inter.KALEIDO,
    )

    /** One loop of a tile's animation, ms. */
    const val LOOP_MS = 6000.0

    /** [kind] at [t] ms of its loop, for a tile of the board: 625 values 0..1. */
    fun frame(kind: Inter, t: Double): FloatArray = Buf().also { inter(kind, it, t, LOOP_MS, beat = t / 500) }.a

    /** When in its loop [kind] looks most like itself: the picture of its tile. */
    private val STILL_MS = mapOf(
        Inter.FIREWORKS to 1150.0, Inter.COMET to 800.0, Inter.UFO to 2600.0, Inter.SNAKE to 1500.0, Inter.CRADLE to 1450.0,
        Inter.TENNIS to 1200.0,
    )

    fun still(kind: Inter): FloatArray = frame(kind, STILL_MS[kind] ?: 1700.0)
}
