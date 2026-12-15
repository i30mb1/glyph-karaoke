package n7.glyphkaraoke.game

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * The manner a big picture is shown in (15.12.2026, the owner: "maybe design them differently too"): the same drawing as a neon
 * outline, dark on a lit disc, or coming in its own way. Every other picture of a song is plain, the ones between take the manners
 * in turn, each song from its own place ([MannerDeal]). A manner a picture would not read in is passed over ([fits]).
 */
internal enum class Manner {
    PLAIN,
    /** Only its edges shine, the inside is nearly dark. */
    NEON,
    /** The disc is lit, the picture stands dark in front of it, its eyes and gaps shining through. */
    SHADOW,
    /** A soft light behind it, a dark edge round it. */
    GLOW,
    /** It opens from the middle like an iris. */
    IRIS,
    /** It comes up from below and settles. */
    RISE,
    /** It gathers out of scattered dots. */
    DOTS,
    /** Its two halves come together. */
    HALVES,
    /** Its rows slide in, one from the left, the next from the right. */
    STRIPES;

    /** Draws the frame [src] of a picture at [t] ms of [d] into [b]; [ink]: the picture's main colour. */
    fun draw(src: Buf, b: Buf, t: Double, d: Double, ink: Int) {
        val n = Grid.N
        fun at(x: Int, y: Int) = if (x in 0 until n && y in 0 until n) src.a[y * n + x] else 0f
        fun move(dx: (y: Int, x: Int) -> Int, dy: Int = 0) = Grid.each { x, y ->
            val sx = x - dx(y, x)
            val sy = y - dy
            if (sx in 0 until n && sy in 0 until n) { val i = sy * n + sx; if (src.a[i] > 0f) b.ink(src.c[i]) { b.put(x, y, src.a[i].toDouble()) } }
        }
        when (this) {
            PLAIN -> b.lay(src)
            NEON -> Grid.each { x, y ->
                val v = at(x, y)
                if (v > 0f) b.ink(src.c[y * n + x]) { b.put(x, y, if (isEdge(src, x, y)) min(1.0, v * 1.2 + 0.12) else v * 0.2) }
            }
            SHADOW -> {
                val on = LIT * clamp(min(t / 120, (d - t) / 150), 0.0, 1.0)
                b.ink(ink) { Grid.each { x, y -> b.put(x, y, on * (1 - min(1.0, at(x, y) / 0.4))) } }
            }
            GLOW -> {
                val on = clamp(min(t / 300, (d - t) / 150), 0.0, 1.0)
                b.ink(ink) {
                    Grid.each { x, y ->
                        val near = (-1..1).any { dy -> (-1..1).any { dx -> at(x + dx, y + dy) > 0.02f } }
                        if (!near) b.put(x, y, on * (0.24 - 0.11 * hypot(x - 12.0, y - 12.0) / 12))
                    }
                }
                b.lay(src)
            }
            IRIS -> {
                val r = 1.5 + 12 * ease(t / COME)
                Grid.each { x, y ->
                    val far = hypot(x - 12.0, y - 12.0)
                    val i = y * n + x
                    if (far <= r && src.a[i] > 0f) b.ink(src.c[i]) { b.put(x, y, src.a[i].toDouble()) }
                    if (t < COME && abs(far - r) < 0.6) b.ink(ink) { b.put(x, y, 0.5) }
                }
            }
            RISE -> { val q = min(1.0, t / COME); move({ _, _ -> 0 }, rnd(17 * (1 - q) * (1 - q)) - (if (t in COME..COME + 70) 1 else 0)) }
            DOTS -> Grid.each { x, y ->
                val i = y * n + x
                if (src.a[i] > 0f && hash(i * 3 + 1) < 0.12 + 0.9 * t / COME) b.ink(src.c[i]) { b.put(x, y, src.a[i].toDouble()) }
            }
            HALVES -> {
                val k = rnd(8 * (1 - ease(t / COME)))
                Grid.each { x, y ->
                    // each half shows only its own side of the drawing, moved out by k
                    val sx = if (x < 12) x + k else if (x > 12) x - k else x
                    if (x < 12 && sx > 12 || x > 12 && sx < 12 || x == 12 && k > 0) return@each
                    val i = y * n + sx
                    if (src.a[i] > 0f) b.ink(src.c[i]) { b.put(x, y, src.a[i].toDouble()) }
                }
            }
            STRIPES -> { val k = rnd(15 * (1 - ease(t / COME))); move({ y, _ -> if (y / 2 % 2 == 0) -k else k }) }
        }
    }

    /** Whether look [pv] of [pic] reads in this manner: judged by its own fullest frame. */
    fun fits(pic: Pic, pv: Int): Boolean = when (this) {
        NEON, SHADOW, GLOW -> this in FITS.getOrPut(pic to pv) { judge(pic, pv) }
        else -> true
    }

    companion object {
        /** How long a picture takes to come in, ms. */
        const val COME = 280.0
        private const val LIT = 0.6
        private val FITS = java.util.concurrent.ConcurrentHashMap<Pair<Pic, Int>, Set<Manner>>()

        /** An edge: the light falls away to one side, outward or into a gap (an eye, a line between two parts). */
        fun isEdge(src: Buf, x: Int, y: Int): Boolean {
            fun at(x: Int, y: Int) = if (x in 0 until Grid.N && y in 0 until Grid.N) src.a[y * Grid.N + x] else 0f
            val v = at(x, y)
            return min(min(at(x - 1, y), at(x + 1, y)), min(at(x, y - 1), at(x, y + 1))) < v * 0.5f
        }

        private fun judge(pic: Pic, pv: Int): Set<Manner> {
            val cells = Grid.VIS.count { it }
            var lit = 0.0
            var inside = 0.0
            var solid = 0.0
            var spread = 0.0
            val times = doubleArrayOf(500.0, 900.0, 1300.0)
            for (t in times) {
                val b = Buf().also { pict(pic, it, t, 1700.0, pv) }
                var rim = 0
                Grid.each { x, y ->
                    val v = b.a[y * Grid.N + x]
                    if (v > 0.05f) { lit++; if (!isEdge(b, x, y)) inside++ }
                    if (v >= 0.35f) solid++
                    if (v > 0.05f && hypot(x - 12.0, y - 12.0) > 11) rim++
                }
                spread = max(spread, rim.toDouble())
            }
            val share = lit / times.size / cells
            return buildSet {
                // an outline needs a body with an inside to empty
                if (inside / max(1.0, lit) > 0.35 && share > 0.2) add(NEON)
                // a silhouette: one solid thing, clear of the rim, the lit disc well seen round it
                if (share in 0.18..0.5 && solid / max(1.0, lit) > 0.8 && spread < 12) add(SHADOW)
                if (share in 0.12..0.5 && spread < 16) add(GLOW)
            }
        }
    }
}

/** Which manner the [n]th big picture (from 0) of the song named [title] is shown in. */
internal object MannerDeal {
    private val TURN = Manner.entries - Manner.PLAIN

    fun deal(title: String, n: Int, pic: Pic, pv: Int): Manner {
        if (n % 2 == 0) return Manner.PLAIN
        val from = Math.floorMod(title.hashCode(), TURN.size) + n / 2
        return TURN.indices.asSequence().map { TURN[(from + it) % TURN.size] }.first { it.fits(pic, pv) }
    }
}
