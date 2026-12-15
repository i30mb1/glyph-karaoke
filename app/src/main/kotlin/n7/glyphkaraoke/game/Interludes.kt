package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** The animations of the pauses without words, in the order they take turns. */
enum class Inter {
    RIPPLE, VINYL, EQ, WARP, COMET, FIREWORKS, SPIRAL, ECG, RAIN, CUBE, WAVE,
    TENNIS, GLOBE, RADAR, MATRIX, DNA, LAVA, SNAKE, CRADLE, TUNNEL, KALEIDO,

    // The app's own, not in the prototype (Scenes.kt).
    UFO, FLAME,

    // More of the app's own scenes, 15.12.2026 (Scenes2.kt, Scenes3.kt).
    BIRDS, WHALE, CAT, ROCKET, LIGHTHOUSE,
    JELLYFISH, TRAIN, WHEEL, MIC, JAR,

    // For supporters only (owner, 15.12.2026: the perk of "Угостить кофе"), StageScenes1.kt and StageScenes2.kt.
    BAND, DJ, CROWD, PET, CHOIR, KARAOKE;

    companion object {
        /** The rotation of the prototype, in its order (the parity tests build songs with it). */
        val BASIC: List<Inter> = entries.take(21)

        /** The app's own animations: they join the rotation in the app. */
        val OWN = listOf(UFO, FLAME, BIRDS, WHALE, CAT, ROCKET, LIGHTHOUSE, JELLYFISH, TRAIN, WHEEL, MIC, JAR)

        /** The scenes a supporter gets on top: they join the rotation only after the purchase. */
        val SUPPORTER = listOf(BAND, DJ, CROWD, PET, CHOIR, KARAOKE)

        /**
         * What takes turns in the pauses: the app's own between the prototype's ([own] false: the prototype's alone), and the
         * supporters' scenes among the app's own when [supporter].
         */
        fun pool(own: Boolean, supporter: Boolean = false): List<Inter> = buildList {
            val extra = if (!own) emptyList() else if (supporter) OWN.zip(SUPPORTER + List(OWN.size - SUPPORTER.size) { null })
                .flatMap { (a, b) -> listOfNotNull(a, b) } else OWN
            for (i in 0 until maxOf(BASIC.size, extra.size)) { extra.getOrNull(i)?.let(::add); BASIC.getOrNull(i)?.let(::add) }
        }
    }
}

/** 0 on the beat, rising to 1 just before the next. */
internal fun phase(beat: Double) = beat - floor(beat)

/** How each animation leaves in its last half second (one fade-out for all read as the same ending every time). */
internal val EXIT: Map<Inter, String> = mapOf(
    Inter.RIPPLE to "shrink", Inter.VINYL to "slide", Inter.EQ to "sink", Inter.WARP to "expand", Inter.COMET to "slide",
    Inter.FIREWORKS to "sink", Inter.SPIRAL to "shrink", Inter.ECG to "squash", Inter.RAIN to "sink", Inter.CUBE to "shrink",
    Inter.WAVE to "squash", Inter.TENNIS to "split", Inter.GLOBE to "iris", Inter.RADAR to "sweep", Inter.MATRIX to "sink",
    Inter.DNA to "split", Inter.LAVA to "rise", Inter.SNAKE to "dissolve", Inter.CRADLE to "squash", Inter.TUNNEL to "expand",
    Inter.KALEIDO to "iris",
    // the app's own
    Inter.UFO to "rise", Inter.FLAME to "sink",
    Inter.BIRDS to "rise", Inter.WHALE to "sink", Inter.CAT to "iris", Inter.ROCKET to "rise", Inter.LIGHTHOUSE to "sweep",
    Inter.JELLYFISH to "rise", Inter.TRAIN to "slide", Inter.WHEEL to "sweep", Inter.MIC to "sink", Inter.JAR to "dissolve",
    // the supporters'
    Inter.BAND to "split", Inter.DJ to "slide", Inter.CROWD to "sink", Inter.PET to "rise", Inter.CHOIR to "dissolve", Inter.KARAOKE to "iris",
)

/** Draws [src] leaving [how] into [b]; [q] 0..1 how far it has gone. */
internal fun leave(how: String, src: Buf, b: Buf, q: Double) {
    var rgb = Ink.WHITE // of the cell looked up last
    fun at(x: Int, y: Int): Double = if (x in 0 until 25 && y in 0 until 25) { rgb = src.c[y * 25 + x]; src.a[y * 25 + x].toDouble() } else 0.0
    val w = q * q // moves off slowly, then faster
    for (y in 0 until 25) for (x in 0 until 25) {
        val i = y * 25 + x
        if (!Grid.VIS[i]) continue
        val v = when (how) {
            "shrink" -> { val k = 1 - w; if (k > 0.08) at(rnd(12 + (x - 12) / k), rnd(12 + (y - 12) / k)) else 0.0 }
            "expand" -> { val k = 1 + 2 * w; at(rnd(12 + (x - 12) / k), rnd(12 + (y - 12) / k)) * (1 - q) }
            "sink" -> at(x, y - rnd(w * 25))
            "rise" -> at(x, y + rnd(w * 25))
            "slide" -> at(x - rnd(w * 25), y)
            "squash" -> { val k = 1 - w; if (k > 0.08) at(x, rnd(12 + (y - 12) / k)) else 0.0 }
            "split" -> if (x < 12) at(x + rnd(w * 13), y) else if (x > 12) at(x - rnd(w * 13), y) else 0.0
            "iris" -> if (hypot(x - 12.0, y - 12.0) > 13.5 * (1 - w)) 0.0 else at(x, y)
            "sweep" -> if (((atan2(x - 12.0, 12.0 - y) / (2 * PI)) + 1) % 1 < q) 0.0 else at(x, y)
            else -> if (hash(i * 7 + 3) < q) 0.0 else at(x, y)
        }
        if (v > 0) b.ink(rgb) { b.put(x, y, v) }
    }
}

/** A kick: 1 on the beat, dying out quickly. */
internal fun kick(beat: Double) = exp(-phase(beat) * 5)

/**
 * Beats so far, gliding: a little faster right after each beat, a little slower into the next, never stopping; the same as
 * [beat] on every beat. Things that turn or run go by it and pulse with [kick]. It was a jolt on the beat and a stop before
 * the next: the owner found it jerky (14.12.2026, "земля вертится и пульсации в такт").
 */
internal fun glide(beat: Double) = beat + SURGE * sin(2 * PI * beat) / (2 * PI)

/** How much faster than average right on the beat (and slower half a beat later). */
private const val SURGE = 0.25

/** The pulse of the heart trace, one sample per column, 12 columns a beat: the spike on the beat. */
private val ECG_BEAT = intArrayOf(4, 18, 11, 12, 12, 11, 11, 12, 12, 12, 12, 10)
private const val ECG_COLS = 12

/**
 * The pause animations: [t] ms into a pause of [d] ms, [beat] the beat count (with the fraction; the beats heard when the
 * music is, else 120 BPM). The prototype's first eleven hit on the beat, each in its own way; the shapes come from the
 * prototype, the timing is the app's own (since 14.12.2026). In for 200 ms, out the animation's own way ([EXIT]) in its last
 * half second.
 */
internal fun inter(kind: Inter, b: Buf, t: Double, d: Double, beat: Double = t / 500, look: Int = 0) {
    val x = min(500.0, d * 0.2)
    val rgb = Ink.of(kind, look)
    if (t <= d - x) { b.ink(rgb) { inter0(kind, b, t, d, beat, look) }; return }
    val tmp = Buf(rgb)
    inter0(kind, tmp, t, d, beat, look)
    leave(EXIT[kind] ?: "dissolve", tmp, b, (t - (d - x)) / x)
}

private fun inter0(kind: Inter, b: Buf, t: Double, d: Double, beat: Double, look: Int) {
    val f = clamp(t / 200, 0.0, 1.0)
    if (look > 0) { interLook(kind, look, b, t, d, beat, f); return }
    val ph = phase(beat)
    val k = kick(beat)
    when (kind) {
        Inter.RIPPLE -> pond(b, beat, f)
        Inter.VINYL -> vinyl(b, beat, f)
        // the bars leap to new heights on every beat and sink till the next; the caps fall slower
        Inter.EQ -> {
            val n = floor(beat).toInt()
            for (i in 0 until 6) {
                val top = 3 + hash(n * 7 + i * 13) * 9
                val h = max(2, rnd(2 + (top - 2) * exp(-ph * 2.2)))
                // the caps are thrown up with the bar and fall back under gravity
                val cap = max(h + 0.0, top + 1.2 - 14 * ph * ph)
                for (w in 0 until 2) {
                    val x = 4 + i * 3 + w
                    for (j in 0 until h) b.ink(barInk(j)) { b.put(x, 18 - j, (0.35 + 0.65 * j / max(1, h - 1)) * f) }
                    if (cap > h + 0.4) b.ink(barInk(rnd(cap))) { b.dot(x.toDouble(), 18 - cap, 0.75 * f) }
                    // the shine on the floor
                    for (j in 0 until min(h, 3)) b.put(x, 20 + j, 0.2 * (1 - j / 3.0) * (h / 11.0 + 0.3) * f)
                }
            }
        }
        Inter.WARP -> cockpit(b, beat, f)
        Inter.COMET -> orbit(b, beat, f)
        Inter.FIREWORKS -> fireworks(b, beat, f)
        Inter.SPIRAL -> galaxy(b, beat, f)
        Inter.ECG -> monitor(b, beat, f)
        Inter.RAIN -> storm(b, beat, f)
        Inter.CUBE -> hypercube(b, beat, f)
        // the wave swells on the beat and calms till the next, running on smoothly
        Inter.WAVE -> sea(b, beat, f)
        Inter.TENNIS -> pong(b, beat, f)
        Inter.GLOBE -> globe(b, beat, f)
        Inter.RADAR -> radar(b, beat, f)
        Inter.LAVA -> lava(b, t, beat, f)
        Inter.SNAKE -> snakeGame(b, beat, f)
        Inter.CRADLE -> cradle(b, beat, f)
        Inter.DNA -> helix(b, beat, f)
        Inter.TUNNEL -> subway(b, beat, f)
        Inter.KALEIDO -> kaleidoscope(b, beat, f)
        Inter.MATRIX -> matrix(b, glide(beat) * 500, f * (0.7 + 0.3 * k))
        Inter.UFO, Inter.FLAME -> scene(kind, b, t, d, beat, f)
        Inter.BIRDS, Inter.WHALE, Inter.CAT, Inter.ROCKET, Inter.LIGHTHOUSE -> scene2(kind, b, t, d, beat, f)
        Inter.JELLYFISH, Inter.TRAIN, Inter.WHEEL, Inter.MIC, Inter.JAR -> scene3(kind, b, t, beat, f)
        Inter.BAND, Inter.DJ, Inter.CROWD -> stage1(kind, b, t, d, beat, f)
        Inter.PET, Inter.CHOIR, Inter.KARAOKE -> stage2(kind, b, t, d, beat, f)
    }
}

/**
 * The digital rain: the picture of "code" for a whole pause, fed a time that glides on ([glide]), a little faster on the
 * beat. Every other pause animation is drawn with its own little story (PauseArt.kt, StarterArt.kt, LateArt.kt).
 */
private fun matrix(b: Buf, t: Double, f: Double) {
    val tmp = Buf()
    pict(Pic.CODE, tmp, t, 1e9)
    b.lay(tmp) { it * f }
}

/** Rings running out from the middle, smoothly, three at a time (the flash on a word, as the prototype draws it). */
internal fun ripple(b: Buf, t: Double, d: Double) {
    val f = clamp(min(t / 200, (d - t) / 200), 0.0, 1.0)
    Grid.each { x, y ->
        val dist = hypot(x - 12.0, y - 12.0)
        var v = 0.0
        for (k in 0 until 3) {
            val r = (t * 0.012 + k * 5) % 15
            v = max(v, max(0.0, 1 - abs(dist - r) * 1.2) * (1 - r / 15))
        }
        if (v > 0.1) b.ink(Ink.of(Inter.RIPPLE)) { b.put(x, y, v * f) }
    }
}

/** A bright tail running round the rim; one lap in 1.3 s (the toy while the words load). */
internal fun comet(b: Buf, t: Double, f: Double) {
    val n = Grid.RIM.size
    val head = flr(((t / 1300) % 1) * n)
    for (j in 0 until 14) {
        val c = Grid.RIM[(head - j + n) % n]
        b.put(c.x, c.y, (1 - j / 14.0) * f)
    }
}

// --- the comet round its sun ----------------------------------------------------------------------------------------------

/**
 * A sun in the middle flares on every beat; a comet goes round it on a long orbit, a lap in four beats, quick as it swings
 * past the sun and slow far out (as comets do), its tail always pointing away from the sun and longest close to it. Faint
 * stars round about, a few of them twinkling on the beat.
 */
private fun orbit(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val n = floor(beat).toInt()
    // the stars
    b.pen = Ink.SKY
    for (i in 0 until 12) {
        val x = 2 + flr(hash(i * 17) * 21)
        val y = 2 + flr(hash(i * 29 + 5) * 21)
        if (hypot(x - 12.0, y - 12.0) < 5) continue
        val tw = if (hash(n * 13 + i) > 0.7) k else 0.0
        b.put(x, y, (0.12 + 0.5 * tw) * f)
    }
    // the sun: a bright disc and a corona that flares on the beat
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - 12.0)
        if (r < 1.6) b.ink(Ink.YELLOW) { b.put(x, y, f) }
        else if (r < 2.6 + 0.9 * k) b.ink(Ink.ORANGE) { b.put(x, y, (0.35 + 0.45 * k) * (1 - (r - 1.6) / 2.6) * f) }
    }
    // the orbit: an ellipse with the sun at a focus, nearest it below, farthest up near the rim; Kepler's equation by Newton
    val a = 8.0
    val e = 0.55
    val m = 2 * PI * glide(beat) / 4
    var ea = m
    repeat(5) { ea -= (ea - e * sin(ea) - m) / (1 - e * cos(ea)) }
    val px = 12 + a * sqrt(1 - e * e) * sin(ea)
    val py = 12 + a * (cos(ea) - e)
    val dist = hypot(px - 12, py - 12)
    val ux = (px - 12) / dist
    val uy = (py - 12) / dist
    b.pen = Ink.CYAN
    // the tail, away from the sun, longer close to it and on the beat
    val len = 3 + 7 * clamp(1 - dist / 12.4, 0.0, 1.0) + 2 * k
    var j = 1.0
    while (j <= len) {
        val v = (1 - j / (len + 1)) * 0.75
        val spread = j / len * 0.9
        val tx = px + ux * j
        val ty = py + uy * j
        b.put(rnd(tx), rnd(ty), v * f)
        if (j > 2) { b.put(rnd(tx - uy * spread), rnd(ty + ux * spread), v * 0.45 * f); b.put(rnd(tx + uy * spread), rnd(ty - ux * spread), v * 0.45 * f) }
        j += 0.7
    }
    b.pen = Ink.WHITE
    b.plus(rnd(px), rnd(py), f)
}

// --- the galaxy -----------------------------------------------------------------------------------------------------------

/**
 * Two broad arms of light wound round a bright core, turning smoothly, a sixth of a turn a beat; on every beat the core flares
 * and a wave of light runs out along the arms to the rim.
 */
private fun galaxy(b: Buf, beat: Double, f: Double) {
    val k = kick(beat)
    val ph = phase(beat)
    val n = floor(beat).toInt()
    val rot = -glide(beat) * PI / 3
    Grid.each { x, y ->
        val r = hypot(x - 12.0, y - 12.0)
        val a = atan2(y - 12.0, x - 12.0)
        // how far (in cells) this cell is from the middle of the nearest arm
        var d = 99.0
        for (arm in 0 until 2) {
            val da = abs((((a - (arm * PI + r * 0.33 + rot)) % (2 * PI)) + 3 * PI) % (2 * PI) - PI)
            d = min(d, da * max(r, 1.0))
        }
        // arms broad near the core, narrowing out to the rim
        val w = 3.2 + 3.5 * (1 - r / 13)
        val on = exp(-d * d / w)
        val wave = max(0.0, 1 - abs(r - ph * 15) / 2.2) * (1 - ph)
        val star = if (hash(x * 31 + y * 7 + n * 13) > 0.92) 0.45 * k else 0.0
        val v = on * (0.18 + 0.5 * (1 - r / 13) + 0.55 * wave + star)
        b.pen = Ink.mix(Ink.MAGENTA, max(0.0, 11 - r).toFloat(), Ink.BLUE, max(0.0, r - 3).toFloat())
        if (v > 0.08) b.put(x, y, min(1.0, v) * f)
        if (r < 2.3 + 0.8 * k) b.ink(Ink.CREAM) { b.put(x, y, (0.55 + 0.45 * k) * (1 - r / (3.5 + k)) * f) }
    }
}

// --- the heart monitor ----------------------------------------------------------------------------------------------------

private val HEART_S = listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#...")
private val HEART_L = listOf(".###.###.", "#########", "#########", "#########", ".#######.", "..#####..", "...###...", "....#....")

/**
 * A heart beats at the top, lub-dub on every beat; below it the monitor's trace sweeps on, its spike drawn on the beat,
 * the line glowing where it is fresh and fading behind.
 */
private fun monitor(b: Buf, beat: Double, f: Double) {
    val ph = phase(beat)
    // lub (big) on the beat, dub (big again, dimmer) a moment later
    val lub = ph < 0.14
    val dub = ph in 0.24..0.34
    if (lub || dub) b.sprite(HEART_L, 8, 1, (if (lub) 1.0 else 0.7) * f)
    else b.sprite(HEART_S, 9, 2, 0.55 * f)
    b.pen = Ink.GREEN
    val idx = floor(beat * ECG_COLS).toInt()
    val head = ((idx % 25) + 25) % 25
    fun y(i: Int) = 16 + rnd((ECG_BEAT[((i % ECG_COLS) + ECG_COLS) % ECG_COLS] - 12) * 0.8)
    for (j in 1 until 22) {
        val x = (head - j + 25) % 25
        if (x == 24) continue
        b.line(x, y(idx - j), x + 1, y(idx - j + 1), (1 - j / 22.0) * f)
    }
    b.pen = Ink.LIME
    b.plus(head, y(idx), f)
}

// --- the storm ------------------------------------------------------------------------------------------------------------

private val BOLT_X = intArrayOf(0, 1, -1, 1, 2, 0, -1, 1, 0, -1, 1, 0, 0)

/**
 * A cloud hangs at the top; on every beat a shower leaves it and splashes on the ground a beat later. Every fourth beat
 * lightning: the cloud lights up and a bolt zigzags to the ground.
 */
private fun storm(b: Buf, beat: Double, f: Double) {
    val n = floor(beat).toInt()
    val ph = phase(beat)
    val k = kick(beat)
    val flash = if (((n % 4) + 4) % 4 == 0 && ph < 0.3) k else 0.0
    // the cloud: puffs, brighter at their tops, lit by the lightning
    b.pen = Ink.SILVER
    Grid.each { x, y ->
        if (y > 9) return@each
        val c = max(max(3.4 - hypot(x - 8.0, y - 5.5), 4.0 - hypot(x - 12.5, y - 4.0)), max(3.4 - hypot(x - 17.0, y - 5.5), 3.0 - hypot(x - 12.0, y - 7.0)))
        if (c > 0) b.put(x, y, (0.18 + min(0.2, c * 0.08) + 0.7 * flash) * f)
    }
    // the ground
    b.pen = Ink.GREEN
    for (x in 4..20) b.put(x, 21, 0.18 * f)
    b.pen = Ink.BLUE
    // the drops: each beat's shower falls in 0.8 of a beat, then splashes
    for (m in n - 1..n) {
        for (x in 5..19) {
            if (hash(m * 31 + x) < 0.55) continue
            val age = beat - m - hash(m * 17 + x) * 0.3
            if (age < 0) continue
            val fall = age / 0.8
            if (fall < 1) {
                val y = 9 + rnd(fall * 11)
                b.put(x, y, 0.85 * f); b.put(x, y - 1, 0.35 * f)
            } else if (fall < 1.45) {
                val s = (fall - 1) / 0.45
                val v = (1 - s) * 0.6 * f
                b.ink(Ink.CYAN) { b.put(x - 1 - rnd(s), 20 - rnd(s), v); b.put(x + 1 + rnd(s), 20 - rnd(s), v) }
            }
        }
    }
    // the bolt
    if (flash > 0.05) {
        b.pen = Ink.YELLOW
        var x = 9 + flr(hash(n * 3) * 7)
        for (i in BOLT_X.indices) {
            val y = 9 + i
            x += if (hash(n * 11 + i) > 0.5) BOLT_X[i] else -BOLT_X[i]
            b.put(x, y, flash * f)
        }
    }
}
