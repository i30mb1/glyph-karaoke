package n7.glyphkaraoke.game

import kotlin.math.*

private val CompanionKind.ink get() = when (this) {
    CompanionKind.CAT -> Ink.AMBER
    CompanionKind.OWL -> Ink.CREAM
    CompanionKind.FOX -> Ink.ORANGE
    CompanionKind.BUNNY -> Ink.PINK
    CompanionKind.ROBOT -> Ink.CYAN
}

private val CompanionKind.mini get() = when (this) {
    CompanionKind.CAT -> listOf("#...#", "#####", "#.#.#", ".###.")
    CompanionKind.OWL -> listOf(".###.", "#.#.#", "#####", "..#..")
    CompanionKind.FOX -> listOf("#...#", "##.##", "#####", "..#..")
    CompanionKind.BUNNY -> listOf(".#.#.", ".#.#.", "#####", "#.#.#", ".###.")
    CompanionKind.ROBOT -> listOf("..#..", "#####", ".#.#.", "#####")
}

internal fun CompanionKind.accompany(b: Buf, beat: BeatNow, chorus: Boolean) {
    val x = 10 + rnd(4 * sin(beat.count * PI / 4))
    val hop = if (chorus) rnd(1.7 * sin(beat.phase * PI)) else 0
    b.ink(ink) { b.sprite(mini, x, 18 - hop + if (this == CompanionKind.BUNNY) 0 else 1, .77) }
}

/** Each partner has a different beat gesture. Long quiet breaks close the eyes. */
internal fun CompanionKind.perform(b: Buf, t: Double, length: Double, beat: BeatNow) {
    val sleepy = beat.level < .22 || (beat.periodMs >= 600 && t > length * .5)
    val wave = sin(PI * beat.count)
    val jump = if (sleepy) 0.0 else abs(wave)
    val x = 12 + rnd(wave * if (sleepy) .6 else 1.6)
    val y = 14 - rnd(jump * if (this == CompanionKind.BUNNY) 4 else 2)
    val closed = sleepy || beat.count % 4 in 3.75..3.98
    val tmp = Buf(ink)
    fun eyes(cx: Int, cy: Int) {
        if (closed) for (i in -1..1) tmp.set(cx + i, cy, .035)
        else {
            for (i in 0..1) for (j in -1..1) tmp.set(cx + i, cy + j, .02)
            tmp.ink(Ink.WHITE) { tmp.set(cx, cy - 1, .95) }
        }
    }
    when (this) {
        CompanionKind.CAT -> {
            val head = Mask().ellipse(x.toDouble(), y.toDouble(), 7.7, 6.4)
            for (s in -1..1 step 2) {
                val ear = x + s * 6
                for (i in 0..4) head.rect(ear - i / 2, y - 9 + i, ear + i / 2, y - 8 + i)
                for (i in -1..1) tmp.line(x + 6 * s, y + 2 + i, x + 10 * s, y + 1 + 2 * i, .95)
            }
            tmp.shade(head, .78)
            for (s in -1..1 step 2) eyes(x + 3 * s, y - 1)
            tmp.set(x, y + 1, .07)
            for (i in -1..1) tmp.set(x + i, y + 3 - abs(i), .1)
        }
        CompanionKind.OWL -> {
            tmp.shade(Mask().ellipse(x.toDouble(), y + 2.0, 7.0, 8.3), .61)
            for (s in -1..1 step 2) {
                tmp.ink(Ink.BROWN) { tmp.shade(Mask().seg(x + 5.0 * s, y + 1.0, x + 9.0 * s, y + 5 - 9 * jump, 3.0), .85) }
                val cx = x + s * 4
                tmp.ink(Ink.WHITE) { tmp.shade(Mask().circle(cx.toDouble(), y - 2.0, 4.1), .92, over = true) }
                eyes(cx - 1, y - 2)
            }
            tmp.ink(Ink.ORANGE) { tmp.sprite(listOf("###", ".#."), x - 1, y + 1, 1.0) }
        }
        CompanionKind.FOX -> {
            val head = Mask()
            for (r in 0..12) head.rect(x - 9 + r / 2, y - 5 + r, x + 9 - r / 2, y - 5 + r)
            for (s in -1..1 step 2) {
                head.seg(x + s * 6.0, y - 5.0, x + s * (6 + jump), y - 9.0, 3.0)
                tmp.ink(Ink.CREAM) { tmp.soft(x + 4.0 * s, y - 2.0, x + 1.0 * s, y + 4.0, 1.0) }
            }
            tmp.shade(head, .74)
            for (s in -1..1 step 2) {
                tmp.ink(Ink.CREAM) { tmp.shade(Mask().seg(x + 6.0 * s, y + 1.0, x + 1.0 * s, y + 5.0, 3.7), .95, over = true) }
                eyes(x + 4 * s, y - 2)
            }
            for (i in -1..1) tmp.set(x + i, y + 4, .04)
        }
        CompanionKind.BUNNY -> {
            for (s in -1..1 step 2) {
                val end = x + 4 * s + wave * 2
                tmp.shade(Mask().seg(x + 3.0 * s, y - 2.0, end, y - 9.0, 4.1), .8)
                tmp.ink(Ink.ROSE) { tmp.soft(x + 3.0 * s, y - 4.0, end, y - 8.0, 1.0) }
            }
            tmp.ink(Ink.WHITE) { tmp.shade(Mask().ellipse(x.toDouble(), y + 2.0, 7.6, 6.4), .85, over = true) }
            for (s in -1..1 step 2) eyes(x + 3 * s, y + 1)
            tmp.ink(Ink.ROSE) { tmp.set(x, y + 3, 1.0); tmp.set(x, y + 4, .18) }
        }
        CompanionKind.ROBOT -> {
            tmp.shade(Mask().rect(x - 8, y - 6, x + 8, y + 5).rect(x - 10, y - 2, x + 10, y + 1),
                .77, Mask().rect(x - 6, y - 4, x + 6, y + 3))
            tmp.line(x, y - 9, x, y - 6, .69)
            tmp.ink(Ink.RED) { tmp.plus(x, y - 10, .45 + .55 * jump) }
            for (s in -1..1 step 2) tmp.line(x + s * 3, y - 2, x + s * 3, y - if (closed) 2 else 0, .98)
            for (i in -3..3) tmp.dot(x + i.toDouble(), y + 2 + jump * sin(i * 2.0), .96)
        }
    }
    if (sleepy) tmp.ink(Ink.ICE) { tmp.sprite(listOf("###", ".#.", "###"), 17, 3, .92) }
    b.lay(tmp) { it * min(1.0, min((t + 80) / 260, (length - t) / 320).coerceAtLeast(0.0)) }
}
