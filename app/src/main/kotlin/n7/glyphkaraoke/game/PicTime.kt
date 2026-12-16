package n7.glyphkaraoke.game

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Fits the story of a picture into the time it has (owner, 16.12.2026: "does the animation have time to show?"). The looks are
 * drawn as stories of [STORY] ms, but on the owner's songs half of the pauses are shorter and a word lasts half a second:
 * the point of the story (the bolt strikes, the jaws shut) was never reached. And in a pause longer than the story many
 * looks stood still. Now:
 * - too little time: the story goes faster, [FAST] times at most; what still does not fit is left out of its beginning;
 * - too much: a look that stands still or has gone by its end is slowed down a little or played again, the rounds melting into
 *   each other; a look that goes on by itself (a beating heart) is left alone.
 * When a story is told is found from its frames ([told]), so a new look needs no numbers.
 */
internal object PicTime {
    /** How long a look is drawn for, ms. */
    const val STORY = 1700.0

    /** Faster than this a story is a flicker. */
    const val FAST = 1.7

    /** The end of a big picture fades out, ms. */
    private const val FADE = 150.0
    private const val STEP = 50

    /** A second round begins here: the picture is already in. */
    private const val AGAIN = 200.0
    private const val MELT = 180.0

    private val bigTold = ConcurrentHashMap<Pair<Pic, Int>, Double>()
    private val smallTold = ConcurrentHashMap<Pair<Pic, Int>, Double>()
    private val ends = ConcurrentHashMap<Pair<Pic, Int>, Boolean>()

    /** The time by which the big picture has shown nearly all it has to show, ms. */
    fun told(pic: Pic, pv: Int): Double = bigTold.getOrPut(pic to pv) { measure { b, t -> pict(pic, b, t, 1e9, pv) } }

    /** The same for the small one round the word. */
    fun toldSmall(pic: Pic, pv: Int): Double = smallTold.getOrPut(pic to pv) { measure { b, t -> deco(pic, b, t, pv) } }

    /**
     * How new every frame is against all the frames before it, times its light: a beat that repeats is not new, an empty matrix
     * after the picture left neither. The story is told when nine tenths of that have been seen.
     */
    private fun measure(draw: (Buf, Double) -> Unit): Double {
        val frames = (0..STORY.toInt() step STEP).map { t -> Buf().also { draw(it, t.toDouble()) }.a }
        val light = frames.map { it.sum().toDouble() }
        val most = max(1e-6, light.max())
        val news = frames.indices.map { i -> if (i == 0) 0.0 else (0 until i).minOf { far(frames[i], frames[it]) } * light[i] / most }
        val all = news.sum()
        var sum = 0.0
        for (i in news.indices) { sum += news[i]; if (sum >= all * 0.9) return (i * STEP).toDouble() }
        return STORY
    }

    private fun far(a: FloatArray, b: FloatArray): Double { var s = 0.0; for (i in a.indices) s += abs(a[i] - b[i]); return s }

    /** Whether the big picture stands still, or has gone, once its story is over. */
    fun ends(pic: Pic, pv: Int): Boolean = ends.getOrPut(pic to pv) {
        fun at(t: Int) = Buf().also { pict(pic, it, t.toDouble(), 1e9, pv) }.a
        val full = (400..1400 step 200).maxOf { at(it).sum() }
        val after = (1700..4500 step 140).map(::at)
        after.any { it.sum() < full * 0.35 } || after.zipWithNext(::far).average() < full * 0.012
    }

    /** Finds the times of the pictures of [song] beforehand, off the main thread: some dozens of frames a look, a hitch when drawn. */
    fun warm(song: Song) {
        if (!song.opt.ownWords || !song.opt.fx) return
        val shots = song.fx.filter { it.type == FxType.PICT }.map { it.s to { told(it.pic!!, it.pv); if (it.e - it.s > STORY + 100) ends(it.pic, it.pv) } }
        val words = song.items.filter { it.pic != null }.map { it.s to { toldSmall(it.pic!!, it.pv); Unit } }
        (shots + words).sortedBy { it.first }.forEach { it.second() }
    }

    /** The time of the story at [t] ms of the [d] there are, for a story told at [told]. */
    fun story(t: Double, room: Double, told: Double): Double {
        if (told <= room) return t
        val speed = min(FAST, told / room)
        return max(0.0, told - room * speed) + t * speed
    }

    /** Draws the big picture at [t] ms of a pause of [d]. */
    fun big(pic: Pic, b: Buf, t: Double, d: Double, pv: Int) {
        val fade = clamp(min(t / 80, (d - t) / FADE), 0.0, 1.0)
        fun draw(to: Buf, at: Double) = pict(pic, to, at, STORY, pv, fade)
        val told = told(pic, pv)
        if (d - FADE < told) return draw(b, story(t, d - FADE, told))
        if (d <= STORY + 100 || !ends(pic, pv)) return pict(pic, b, t, d, pv)
        val rounds = max(1, rnd(d / 1900))
        val per = d / rounds
        val k = min(rounds - 1, (t / per).toInt())
        val u = t - k * per
        if (k == 0) return draw(b, u * STORY / per)
        val now = AGAIN + u * (STORY - AGAIN) / per
        if (u >= MELT) return draw(b, now)
        val q = (u / MELT).toFloat()
        val old = Buf(b.pen).also { draw(it, STORY) }
        val new = Buf(b.pen).also { draw(it, now) }
        for (i in new.a.indices) {
            if (old.a[i] * (1 - q) > new.a[i] * q) new.c[i] = old.c[i]
            new.a[i] = old.a[i] * (1 - q) + new.a[i] * q
        }
        b.lay(new)
    }

    /** Draws the small picture at [t] ms of a word of [d]. */
    fun small(pic: Pic, b: Buf, t: Double, d: Double, pv: Int) = deco(pic, b, story(t, d * 0.9, toldSmall(pic, pv)), pv)
}
