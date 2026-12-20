package n7.glyphkaraoke.game

import kotlin.math.*

internal val PARTY_SCENES = listOf(Inter.DJ, Inter.CROWD, Inter.BAND, Inter.EQ, Inter.KARAOKE, Inter.FIREWORKS, Inter.KALEIDO)

private val QUIET_SCENES = listOf(Inter.WHALE, Inter.LIGHTHOUSE, Inter.JELLYFISH, Inter.RAIN, Inter.WAVE, Inter.BIRDS, Inter.JAR)
private val FAST_SCENES = listOf(Inter.WARP, Inter.EQ, Inter.TUNNEL, Inter.DJ, Inter.ROCKET, Inter.FIREWORKS, Inter.SPIRAL)

/** Decide once at build time. Live beats then animate the scene without changing it mid-shot. */
internal fun Song.interludes(): List<Inter> = when {
    opt.show == null || !opt.scenes -> Inter.pool(opt.scenes)
    opt.show.party -> PARTY_SCENES
    pulse.periodMs >= 600 -> QUIET_SCENES
    pulse.periodMs <= 420 -> FAST_SCENES
    else -> Inter.pool(true)
}

/** A short bridge inside the gap. It never changes when the words start or end. */
internal enum class Bridge {
    VORTEX, CURTAIN, WAVE, RAIN, ORBIT, ZOOM, FOLD, FOUNTAIN, SCAN, STARDUST;

    fun draw(b: Buf, letters: Buf, target: Buf, fraction: Double) {
        val u = fraction.coerceIn(0.0, 1.0)
        if (u == 1.0) { b.lay(target); return }
        val count = target.a.count { it > .15f }
        val source = letters.a.count { it > .1f }
        if (count == 0 || source == 0) { b.lay(letters) { it * (1 - u) }; b.lay(target) { it * u }; return }
        val p = u * u * (3 - 2 * u)
        val arc = sin(PI * p)
        b.lay(target) { it * p }
        // Match lit cells by their scan order. With unequal sizes several dots can land on one LED.
        var j = 0
        var n = -1
        var rank = 0
        for (i in letters.a.indices) {
            if (letters.a[i] <= .1f) continue
            val wanted = rank++ * count / source
            while (n < wanted && j < target.a.size) if (target.a[j++] > .15f) n++
            val k = j - 1
            val x = i % 25
            val y = i / 25
            val dx = x - 12.0
            val dy = y - 12.0
            var a = x + (k % 25 - x) * p
            var h = y + (k / 25 - y) * p
            when (this) {
                VORTEX -> { a -= dy * .66 * arc; h += dx * .66 * arc }
                CURTAIN -> a += sign(dx) * 5 * arc
                WAVE -> h += 4 * sin(x * .35 + p * 5) * arc
                RAIN -> h += 7 * hash(x) * arc
                ORBIT -> { a += 4 * sin(2 * PI * p) * arc; h += 4 * cos(2 * PI * p) * arc }
                ZOOM -> { a -= dx * arc; h -= dy * arc }
                FOLD -> h += sign(dy) * (8 - abs(dy)) * arc
                FOUNTAIN -> { h -= (8 - abs(dx) * .5) * arc; a += dx * .32 * arc }
                SCAN -> a += (if (y % 2 == 0) -6 else 6) * arc
                STARDUST -> { a += 9 * (hash(i) - .5) * arc; h += 9 * (hash(i + 625) - .5) * arc }
            }
            b.ink(if (p < .5) letters.c[i] else target.c[k]) { b.dot(a, h, letters.a[i] * (1 - p)) }
        }
    }
}

internal class ShowCue(
    private val last: Item,
    val pair: PairScene?,
    val ending: Pic?,
    val bridge: Bridge,
    val secret: Secret?,
) {
    fun discoveries(): List<String> = listOfNotNull(pair?.id, ending?.let { "story_$it" }, secret?.let { "secret_$it" })

    companion object {
        fun create(last: Item, chosen: Item, seed: Int, index: Int): ShowCue {
            val surprise = chosen.bonus || Math.floorMod(seed + index, 17) == 7
            return ShowCue(last, chosen.pair, chosen.pic.takeIf { chosen.conclusion },
                Bridge.entries[Math.floorMod(index + seed, Bridge.entries.size)],
                if (surprise) Secret.entries[Math.floorMod(seed + 3 * index, Secret.entries.size)] else null)
        }
    }

    fun draw(song: Song, out: Buf, art: Buf, t: Double, duration: Double, beat: BeatNow?) {
        val pulse = beat ?: song.pulse.at(t + last.e)
        val period = pulse.periodMs.coerceIn(300.0, 760.0)
        val length = min(duration * .38, period * .68)
        if (t < length) {
            val letters = Buf()
            drawItem(song, last, last.e - 1.0, letters, Buf())
            bridge.draw(out, letters, art, t / length)
        } else out.lay(art)
        if (secret != null && t >= length) secret.draw(out, (t - length) / (duration - length))
        if (song.opt.show?.party == true || period < 430) {
            val strength = (1 - pulse.phase).pow(3) * pulse.level.coerceIn(0.0, 1.0)
            out.ink(Ink.any(flr(pulse.count))) {
                for (i in Grid.RIM.indices step 3) {
                    val cell = Grid.RIM[i]
                    out.put(cell.x, cell.y, strength * .76)
                }
            }
        }
    }
}

/** Unlockable accents. The seed belongs to the song, so seeking and exporting reproduce them. */
internal enum class Secret {
    COMET, CROWN, SATURN, BUTTERFLY, CONFETTI;

    fun draw(b: Buf, u: Double) {
        val t = u.coerceIn(0.0, 1.0)
        val a = t * 2 * PI
        val v = min(1.0, sin(PI * t) * 4)
        when (this) {
            COMET -> b.ink(Ink.CYAN) {
                for (i in 0..15) b.disc(12 - 10 * cos(a - i * .075), 12 - 10 * sin(a - i * .075), if (i == 0) 1.45 else .67, v * (1 - i / 16.0))
            }
            CROWN -> b.ink(Ink.YELLOW) {
                val y = 2 + rnd(1.2 * cos(a))
                for (x in 8..16) b.line(x, y + 3, x, y + 2 - abs(x % 4 - 2), v)
                b.plus(12, y, v)
            }
            SATURN -> b.ink(Ink.VIOLET) {
                for (i in 0..64) {
                    val w = i * PI / 32
                    b.dot(12 + 11 * cos(w), 12 + 4 * sin(w + a), v * .74)
                }
                b.disc(12 + 11 * cos(a), 12 + 4 * sin(2 * a), 1.8, v)
            }
            BUTTERFLY -> b.ink(Ink.PINK) {
                val x = 5 + 14 * t
                val y = 8 - 3 * sin(a)
                for (s in -1..1 step 2) {
                    b.disc(x + s * (1.3 + .8 * cos(a * 4)), y - 1, 1.5, v)
                    b.dot(x + s, y + 1, v)
                }
            }
            CONFETTI -> for (i in 0..19) b.ink(Ink.any(i)) {
                b.soft(2 + hash(i) * 20, (t * 29 + hash(i + 40) * 15) % 25, 3 + hash(i) * 20, (t * 29 + hash(i + 40) * 15) % 25 + 1, v)
            }
        }
    }
}

/** Reserve some sky or side space while retaining the brightest detail in each cell. */
private fun Buf.inset(scale: Double, down: Int) = Buf().also { out ->
    for (i in a.indices) if (a[i] > 0) {
        val x = 12 + rnd((i % 25 - 12) * scale)
        val y = 12 + rnd((i / 25 - 12) * scale) + down
        out.ink(c[i]) { out.put(x, y, a[i].toDouble()) }
    }
}

internal fun PairScene.draw(b: Buf, t: Double, d: Double) {
    val original = Buf()
    // A lantern in the night rain, rather than a second moon decorating a cloud.
    if (subject == Pic.MOON && effect == Pic.RAIN) PicTime.big(Pic.LIGHT, original, t, d, 1)
    else PicTime.big(subject, original, t, d, look)
    val subjectArt = when (effect) {
        Pic.HEART, Pic.NOTE, Pic.FLOWER -> original.inset(.75, 0)
        Pic.MOON, Pic.SUN, Pic.FIRE -> original.inset(.8, 3)
        else -> original
    }
    val back = Buf(Ink.of(effect))
    val q = t / 1000
    when (effect) {
        Pic.RAIN -> for (i in 1..16) {
            val x = 2 + hash(i) * 21
            val y = (q * 25 + 25 * hash(25 + i)) % 29 - 2
            back.soft(x, y, x - 1, y + 2, .22, .94)
        }
        Pic.SNOW -> for (i in 1..20) back.dot(2 + hash(i) * 20 + 1.6 * sin(q * 3 + i), (q * 7 + hash(i + 52) * 25) % 25, .92)
        Pic.FIRE -> for (x in 1..23) {
            val y = (0..24).firstOrNull { subjectArt.a[it * 25 + x] > .24f } ?: continue
            val h = 2 + noise(x * .5, q * 8) * 6
            back.ink(Ink.ORANGE) { back.soft(x.toDouble(), y.toDouble(), x + sin(x + q * 8), y - h, 1.0, .34) }
            back.ink(Ink.YELLOW) { back.soft(x.toDouble(), y.toDouble(), x.toDouble(), y - h * .5, 1.0, .72) }
        }
        Pic.STAR -> for (i in 1..10) back.plus(2 + rnd(20 * hash(i)), 2 + rnd(19 * hash(i + 2)), .58 + .42 * sin(i + q * 5))
        Pic.HEART, Pic.NOTE, Pic.FLOWER -> for (i in 0..3) {
            val x = if (i % 2 == 0) 3 else 21
            val y = 21 - rnd((q * 7 + i * 5) % 18)
            when (effect) {
                Pic.HEART -> back.sprite(listOf("#.#", "###", ".#."), x - 1, y - 1, .95)
                Pic.NOTE -> back.sprite(listOf(".##", ".#.", "##."), x - 1, y - 1, 1.0)
                else -> { back.plus(x, y, 1.0); back.ink(Ink.LIME) { back.line(x, y + 2, x, y + 3, .7) } }
            }
        }
        Pic.MOON -> {
            back.shade(Mask().circle(16.0, 5.0, 4.1).cut(Mask().circle(14.5, 3.7, 3.7)), .98)
            back.plus(7, 4, .65 + .35 * sin(q * 5))
        }
        Pic.BOLT -> {
            val x = if (q % .95 < .48) 6 else 18
            val v = .83 + .17 * cos(q * 13)
            back.line(x + 2, 2, x - 2, 8, v); back.line(x - 2, 8, x + 1, 8, v); back.line(x + 1, 8, x - 2, 14, v)
        }
        Pic.SUN -> {
            val y = 10 - 5 * (t / 1300).coerceIn(0.0, 1.0)
            back.disc(8.0, y, 3.4, .98)
            for (i in 0..7) back.dot(8 + 5.2 * sin(q + i * PI / 4), y + 5.2 * cos(q + i * PI / 4), .86)
        }
        else -> error("Unknown effect $effect")
    }
    if (effect == Pic.BOLT) {
        // Leave a one-dot outline around the flash, even against a bright skyline.
        for (i in back.a.indices) if (back.a[i] > 0) {
            for (dx in -1..1) for (dy in -1..1) subjectArt.set(i % 25 + dx, i / 25 + dy, 0.0)
        }
    }
    for (i in back.a.indices) if (subjectArt.a[i] > .12f) back.a[i] = 0f
    b.lay(back)
    b.lay(subjectArt)
}
