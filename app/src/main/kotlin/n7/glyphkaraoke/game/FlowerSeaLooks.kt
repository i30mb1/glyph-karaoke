package n7.glyphkaraoke.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** More looks of flowers, the sea and the rainbow (15.12.2026: what still came back on the owner's songs). */
internal val FLOWER_SEA_LOOKS: List<Look> = listOf(
    Look(Pic.FLOWER, 3, "солнц* пол* лет* август* sun* summer* field*", ::sunflowerS, ::sunflower),
    Look(Pic.FLOWER, 4, "весн* март* утр* spring* april* morning*", ::tulipS, ::tulip),
    Look(Pic.FLOWER, 5, "пчел* мед* сладк* летел* bee* honey* sweet*", ::beeBloomS, ::beeBloom),
    Look(Pic.FLOWER, 6, "ловушк* опасн* съе* укус* trap* danger* bite*", ::flytrapS, ::flytrap),
    Look(Pic.FLOWER, 7, "ветк* ветер* сад* лепест* branch* wind* garden* blossom*", ::sakuraS, ::sakura),
    Look(Pic.FLOWER, 8, "вод* пруд* тих* покой* water* pond* calm* peace*", ::lotusS, ::lotus),
    Look(Pic.FLOWER, 9, "люби* гада* не* love* loves* maybe*", ::daisyS, ::daisy),
    Look(Pic.SEA, 3, "волн* лет* скорост* wave* ride* summer* surf*", ::surferS, ::surfer),
    Look(Pic.SEA, 4, "дно* глубок* глубин* дыш* deep* bottom* breath* under*", ::diverS, ::diver),
    Look(Pic.SEA, 5, "берег* пляж* пес* beach* shore* sand*", ::crabS, ::crab),
    Look(Pic.RAINBOW, 2, "сказк* чуд* мечт* magic* dream* wonder*", ::unicornS, ::unicorn),
    Look(Pic.RAINBOW, 3, "рису* школ* лист* draw* paint* paper*", ::pencilsS, ::pencils),
    Look(Pic.RAINBOW, 4, "пляж* лет* жар* отпуск* beach* summer* hot* holiday*", ::parasolS, ::parasol),
    Look(Pic.RAINBOW, 5, "меня* друг* разн* change* different* blend*", ::chameleonS, ::chameleon),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }

/** [m] in front of what is there, a dark edge round it. */
private fun Buf.front(m: Mask, rgb: Int, v: Double, holes: Mask? = null) {
    val w = wide(m)
    for (i in w.m.indices) if (w.m[i]) a[i] = 0f
    ink(rgb) { shade(if (holes != null) Mask().add(m).cut(holes) else m, v, holes, over = true) }
}

/** Takes the middle band, where the word is, off a small look. */
private fun Buf.clearWord() { for (y in 8..16) for (x in 0 until Grid.N) a[y * Grid.N + x] = 0f }

/** A petal from ([bx], [by]), leaning [a] from straight up, [len] long, [w] wide, its widest place at [at] of the length. */
private fun petal(bx: Double, by: Double, a: Double, len: Double, w: Double, at: Double = 0.5): Mask {
    val dx = sin(a)
    val dy = -cos(a)
    val p = Math.log(0.5) / Math.log(at)
    return mask { x, y ->
        val u = ((x - bx) * dx + (y - by) * dy) / len
        val s = abs(-(x - bx) * dy + (y - by) * dx)
        u in 0.0..1.0 && s <= max(0.35, w / 2 * sin(PI * u.pow(p)))
    }
}

// --- flowers ----------------------------------------------------------------------------------------------------------------

/** A sunflower's head: [s] -1..1 is where it looks, [r] its size in cells. */
private fun Buf.sunHead(cx: Double, cy: Double, r: Double, s: Double, n: Int, spin: Double) {
    val k = cos(s * 0.75)
    val core = r * 0.42
    ink(Ink.YELLOW) {
        Grid.each { x, y ->
            val u = (x - cx) / k
            val v = y - cy
            val d = hypot(u, v)
            val q = (atan2(v, u) + spin) * n / (2 * PI)
            val off = abs(q - floor(q) - 0.5) * 2
            val reach = r - off * off * r * 0.32
            if (d > core + 1.6 && d < reach + 0.3) put(x, y, clamp((0.86 - off) * 2.6, 0.0, 1.0) * (0.72 + 0.28 * (d / r)))
        }
    }
    val sx = cx + s * r * 0.11
    ink(Ink.BROWN) {
        Grid.each { x, y ->
            val d = hypot((x - sx) / k, y - cy)
            if (d <= core) put(x, y, if ((x + y) % 2 == 0) 0.6 else 0.16)
        }
    }
}

private fun sunflower(b: Buf, t: Double) {
    val s = -cos(t * 2 * PI / 1700)
    b.sunHead(12 + s * 1.6, 12.0, 12.0 * min(1.0, pop(t)), s, 12, 0.13)
}

private fun sunflowerS(b: Buf, t: Double) {
    b.sunHead(12.0, 23.0, 7.0, 0.0, 12, 0.25 * sin(t * 2 * PI / 1600))
    b.clearWord()
}

private fun tulip(b: Buf, t: Double) {
    val q = ease(up(t, 250.0, 750.0))
    val sway = 0.05 * sin(t / 260)
    b.ink(Ink.GREEN) {
        b.shade(Mask().seg(12.0, 17.0, 12.0, 24.0, 1.2), 0.55)
        b.shade(petal(12.5, 25.0, 0.75, 11.0, 3.4), 0.4)
        b.shade(petal(11.5, 25.0, -0.75, 11.0, 3.4), 0.4)
    }
    val by = 17.5
    val long = 15.5
    for (s in listOf(-1, 1)) if (q > 0.4) b.front(petal(12.0, by, s * 0.24 * q + sway, long - 2.5, 4.6, 0.55), Ink.ROSE, 0.3)
    for (s in listOf(-1, 1)) b.front(petal(12.0 + s * 1.2, by, s * (0.16 + 0.5 * q) + sway, long, 6.4, 0.42), Ink.RED, 0.78)
    b.front(petal(12.0, by + 0.5, sway, long - 2.5 - 2 * q, 6.6, 0.42), Ink.PINK, 0.6)
}

private fun tulipS(b: Buf, t: Double) {
    for (k in 0..2) {
        val x = 5 + k * 7
        val y = if (k == 1) 18 else 17
        val open = (tk(t, 400.0) + k) % 3 != 0
        b.ink(listOf(Ink.RED, Ink.YELLOW, Ink.PINK)[k]) {
            b.sprite(if (open) listOf("#.#.#", "#####", "#####", ".###.") else listOf(".#.#.", ".###.", ".###.", ".###."), x - 2, y, 0.95)
        }
        b.ink(Ink.GREEN) {
            for (i in 4..6) b.put(x, y + i, 0.5)
            b.put(x - 1, y + 5, 0.4)
        }
    }
}

/** A bee looking right, [w] the wings' beat. */
private fun Buf.bee(cx: Int, cy: Int, w: Int, clip: (Int, Int) -> Boolean) {
    val body = mask { x, y -> ((x - cx) / 4.6).pow(2) + ((y - cy) / 2.7).pow(2) <= 1 && clip(x, y) }
    val edge = wide(body)
    for (i in edge.m.indices) if (edge.m[i] && clip(i % Grid.N, i / Grid.N)) a[i] = 0f
    Grid.each { x, y ->
        if (body[x, y]) {
            val stripe = (x - cx + 9) % 3 == 1 && x < cx + 3
            ink(Ink.AMBER) { set(x, y, if (stripe) 0.0 else if (x >= cx + 3) 0.7 else 1.0) }
        }
    }
    ink(Ink.ICE) {
        val wing = if (w == 0) listOf(-1 to -4, -2 to -4, -2 to -5, -3 to -5, -3 to -6, 1 to -4, 2 to -5, 1 to -5) else listOf(-1 to -4, -2 to -4, -3 to -4, -4 to -4, 1 to -4, 2 to -4, 3 to -4)
        for ((x, y) in wing) if (clip(cx + x, cy + y)) put(cx + x, cy + y, 0.6)
    }
}

private fun beeBloom(b: Buf, t: Double) {
    val inside = t > 1000
    val mx = 14.0 + (if (inside) sin(t / 45) * 0.4 else 0.0)
    val my = 13.0
    b.ink(Ink.VIOLET) {
        // five broad petals, a dark seam between each two
        val turn = 0.08 * sin(t / 260)
        b.shade(mask { x, y ->
            val d = hypot(x - mx, y - my)
            val q = (atan2(x - mx, my - y) - turn) * 5 / (2 * PI) + 10.5
            val off = abs(q - floor(q) - 0.5) * 2
            d > 4.8 && d <= 11.6 - 4.2 * off.pow(3) && (1 - off) * d * PI / 5 > 0.75
        }, 0.42)
    }
    fun hole(x: Int, y: Int) = hypot(x - mx, (y - my) * 1.15) <= 3.8
    Grid.each { x, y -> if (hole(x, y)) b.set(x, y, 0.0) }
    val q = ease(up(t, 150.0, 650.0))
    val into = ease(up(t, 850.0, 350.0))
    val bx = 5 + 2 * q + into * 5.0
    val by = 7 + 6 * q + (if (into < 0.1) sin(t / 90) * 0.9 else 0.0) + (if (inside) sin(t / 60) * 0.6 else 0.0)
    b.bee(rnd(bx), rnd(by), tk(t, 50.0) % 2) { x, y -> x < mx - 2.5 || hole(x, y) }
    if (inside) b.ink(Ink.YELLOW) {
        for (k in 0..3) {
            val f = ((t - 1000) / 450 + k * 0.27) % 1.0
            b.dot(6 - k - f * 2, 15 + f * 5 + k % 2, 1 - f)
        }
    }
}

private fun beeBloomS(b: Buf, t: Double) {
    val q = t / 1600 * 2 * PI
    val x = rnd(12 + 5 * sin(q))
    val y = rnd(4 + sin(q * 2))
    val right = cos(q) > 0
    b.ink(Ink.AMBER) { b.sprite(if (right) listOf("#.##.", "#.###", "#.##.") else listOf(".##.#", "###.#", ".##.#"), x - 2, y, 1.0) }
    b.ink(Ink.ICE) { b.put(x - 1 + tk(t, 60.0) % 2, y - 1, 0.6); b.put(x, y - 2 + tk(t, 60.0) % 2, 0.6) }
    b.ink(Ink.VIOLET) { b.sprite(listOf(".##.##.", "###.###", ".#...#.", "###.###", ".##.##."), 9, 18, 0.8) }
    b.ink(Ink.YELLOW) { b.put(12, 20, 1.0) }
}

private fun flytrap(b: Buf, t: Double) {
    val snap = up(t, 900.0, 70.0)
    val chew = if (t > 1050) 0.14 * max(0.0, sin((t - 1050) / 85)) else 0.0
    val gap = 1 - snap + chew + (if (t < 900) 0.05 * sin(t / 130) else 0.0)
    b.ink(Ink.GREEN) {
        b.shade(Mask().rect(11, 18, 13, 24).cut(Mask().rect(13, 18, 13, 24)), 0.5)
        b.shade(petal(12.0, 25.0, 1.1, 8.5, 2.8), 0.4)
        b.shade(petal(12.0, 25.0, -1.1, 8.5, 2.8), 0.4)
    }
    // each lobe: a crescent from the hinge up, its inner edge [inner] cells from the middle
    fun h(y: Int) = (18 - y) / 14.0
    fun inner(y: Int) = 1.6 + gap * 4.2 * sin(min(1.0, h(y) * 1.1) * PI / 2)
    fun thick(y: Int) = (5.0 + 0.8 * (1 - gap)) * sin(PI * clamp(h(y) * 0.86 + 0.12, 0.0, 1.0)).pow(0.7)
    val lobes = mask { x, y -> y in 4..18 && abs(x - 12) >= inner(y) - (if (y > 16) 2 else 0) && abs(x - 12) <= inner(y) + thick(y) }
    b.ink(Ink.GREEN) { b.shade(lobes, 0.4) }
    if (t < 930) {
        val q = ease(up(t, 300.0, 500.0))
        val fx = rnd(12 + (1 - q) * 4 * sin(t / 110))
        val fy = rnd(4 + q * 7 + (1 - q) * cos(t / 90))
        b.ink(Ink.WHITE) {
            b.put(fx, fy, 1.0); b.put(fx, fy + 1, 1.0); b.put(fx, fy + 2, 0.8)
            val f = tk(t, 40.0) % 2
            for (s in listOf(-1, 1)) { b.put(fx + s, fy + 1 - f, 0.6); b.put(fx + 2 * s, fy - f, 0.6) }
        }
    }
    b.ink(Ink.CREAM) {
        for (s in listOf(-1, 1)) for (k in 0..2) {
            val y = (if (s > 0) 5 else 7) + k * 4
            val x0 = rnd(inner(y))
            for (i in 0..3) b.set(12 + s * (x0 - i), y, 1.0)
        }
    }
}

private fun flytrapS(b: Buf, t: Double) {
    val c = t % 1600
    val shut = c > 900 && c < 1400
    b.ink(Ink.GREEN) {
        b.sprite(if (shut) listOf("..##.##..", ".###.###.", ".###.###.", "..##.##..", "....#....", "....#....")
            else listOf("##.....##", "###...###", ".###.###.", "..##.##..", "....#....", "....#...."), 8, 18, 0.55)
    }
    b.ink(Ink.CREAM) {
        if (shut) { b.put(12, 18, 1.0); b.put(12, 20, 1.0) } else { b.put(11, 18, 1.0); b.put(13, 18, 1.0); b.put(12, 20, 0.6) }
    }
    if (!shut) {
        val x = 12 + 5 * sin(c / 150)
        val y = 4 + 1.2 * cos(c / 110)
        b.dot(x, y, 1.0); b.dot(x - 1.4, y - 1, 0.6); b.dot(x + 1.4, y - 1, 0.6)
    }
}

/** A sakura blossom from the front: five petals with a nick in each. */
private fun Buf.blossom(cx: Double, cy: Double, r: Double, a0: Double, v: Double) {
    val body = Mask()
    for (k in 0 until 5) {
        val a = a0 + k * 2 * PI / 5
        body.circle(cx + r * 0.64 * sin(a), cy - r * 0.64 * cos(a), r * 0.37)
    }
    for (k in 0 until 5) {
        val a = a0 + k * 2 * PI / 5
        if (r > 4.5) body.cut(rnd(cx + r * 0.95 * sin(a)), rnd(cy - r * 0.95 * cos(a)))
    }
    front(body, Ink.PINK, v)
    ink(Ink.YELLOW) { put(rnd(cx), rnd(cy), 1.0) }
}

private fun sakura(b: Buf, t: Double) {
    val wind = 0.12 * sin(t / 240)
    b.ink(Ink.BROWN) {
        b.shade(Mask().seg(0.0, 21.0, 12.0, 15.0, 2.2).seg(12.0, 15.0, 24.0, 12.5, 1.6).seg(14.0, 15.0, 18.0, 20.0, 1.2), 0.4)
    }
    b.blossom(9.0, 8.5, 7.2 * min(1.0, pop(t)), wind, 0.8)
    if (t > 120) b.blossom(19.0, 7.5, 4.2, 0.4 - wind, 0.8)
    if (t > 240) b.blossom(19.0, 19.0, 4.0, 0.2 + wind, 0.8)
    b.ink(Ink.ROSE) {
        for (k in 0..3) {
            val f = up(t, 350.0 + k * 230, 1000.0)
            if (f > 0 && f < 1) {
                val x = 12 - k * 2.5 + 1.8 * sin(f * 7 + k)
                val y = 13 + f * 11
                b.dot(x, y, 1.0); b.dot(x + 1, y + (if (sin(f * 9 + k) > 0) 1 else 0), 0.8)
            }
        }
    }
}

private fun sakuraS(b: Buf, t: Double) {
    b.ink(Ink.PINK) { b.sprite(listOf("...#...", "..###..", "##.#.##", "###.###", ".#.#.#.", "..#.#..", ".##.##."), 9, 1 + tk(t, 400.0) % 2, 0.85) }
    b.ink(Ink.PINK) {
        for (k in 0..3) {
            val f = (t / 1500 + k * 0.25) % 1.0
            val x = 5 + k * 4.7 + 1.5 * sin(f * 6.3 + k)
            val y = 16.5 + f * 7.5
            b.dot(x, y, 0.95); b.dot(x + 1, y + 0.4, 0.6)
        }
    }
    b.clearWord()
}

private fun lotus(b: Buf, t: Double) {
    val q = 0.22 + 0.78 * ease(up(t, 150.0, 800.0))
    val by = 18.0
    b.ink(Ink.PINK) {}
    for (a in listOf(-0.36, 0.36)) b.front(petal(12.0, by, a * q, 15.0, 4.4, 0.55), Ink.ROSE, 0.42)
    b.front(petal(12.0, by, 0.0, 15.5, 4.8, 0.55), Ink.PINK, 0.75)
    for (s in listOf(-1, 1)) b.front(petal(12.0, by, s * 0.82 * q, 13.5, 4.6, 0.55), Ink.PINK, 0.8)
    for (s in listOf(-1, 1)) b.front(petal(12.0, by, s * 1.26 * q, 12.0, 4.0, 0.55), Ink.ROSE, 0.5)
    b.front(petal(12.0, by + 0.5, 0.0, 8.5, 6.2, 0.5), Ink.WHITE, 0.85)
    b.ink(Ink.SKY) {
        for (y in 19..24) for (x in 0 until Grid.N) b.set(x, y, 0.0)
        for (k in 0..2) {
            val y = 20 + k * 2
            val half = 9 - k * 2.5 + 1.2 * sin(t / 200 - k)
            Grid.each { x, yy -> if (yy == y && abs(x - 12) <= half && (x + k * 3 + tk(t, 130.0)) % 6 != 0) b.put(x, yy, 0.65 - k * 0.15) }
        }
    }
}

private fun lotusS(b: Buf, t: Double) {
    val bud = listOf("......#......", "....#.#.#....", "...##.#.##...", "...##.#.##...", "....#.#.#....", ".....###.....")
    val half = listOf("......#......", "...#.###.#...", "..##.###.##..", "..##.###.##..", "...##.#.##...", "....##.##....")
    val open = listOf("......#......", "..#..###..#..", "..##.###.##..", "#.##.###.##.#", "##.##.#.##.##", ".###.###.###.")
    val k = listOf(0, 1, 2, 2, 2, 1)[tk(t, 260.0) % 6]
    b.ink(if (k == 0) Ink.ROSE else Ink.PINK) { b.sprite(listOf(bud, half, open)[k], 6, 16 + 1, 0.85) }
    b.ink(Ink.SKY) { for (x in 6..18) if ((x + tk(t, 160.0)) % 5 != 0) b.put(x, 23, 0.5) }
}

private fun daisy(b: Buf, t: Double) {
    val cx = 12.0
    val cy = 10.5
    val n = 8
    b.ink(Ink.GREEN) { b.shade(Mask().seg(12.0, 15.0, 13.0, 25.0, 1.4).add(petal(13.0, 24.0, 1.0, 7.0, 3.0)), 0.4) }
    val gone = clamp(floor((t - 420) / 140), 0.0, 8.0).toInt()
    b.ink(Ink.WHITE) {
        for (k in 0 until n) {
            val a = k * 2 * PI / n + PI / n
            val order = (k * 3) % n
            if (order < gone) {
                val f = (t - 420 - (order + 1) * 140) / 520 + 0.1
                if (f < 1) {
                    val x = cx + 8 * sin(a) + 2 * sin(f * 6 + k)
                    val y = cy - 8 * cos(a) + f * f * 16
                    b.soft(x - 1.2, y - 0.6, x + 1.2, y + 0.6, 0.9 * (1 - f * 0.5))
                }
            } else {
                val p = petal(cx + 4.6 * sin(a), cy - 4.6 * cos(a), a, 7.6 * min(1.0, pop(t)), 4.2, 0.55)
                b.shade(p, 0.75)
            }
        }
    }
    // its heart: bright for "loves me", dim for "loves me not"
    val yes = gone % 2 == 0
    b.ink(if (yes) Ink.RED else Ink.SILVER) { b.sprite(listOf(".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."), 9, 8, if (yes) 1.0 else 0.4) }
}

private fun daisyS(b: Buf, t: Double) {
    val left = 8 - tk(t % 2000, 200.0)
    for (k in 0 until 8) {
        val a = k * PI / 4
        if (k < left) { b.dot(12 + 2.1 * sin(a), 4 - 2.1 * cos(a), 0.9); b.dot(12 + 3.1 * sin(a), 4 - 3.1 * cos(a), 1.0) } else {
            val f = (t % 2000 - (8 - k) * 200) / 800
            if (f in 0.0..1.0) { b.dot(5 + k * 2.0 + sin(f * 6), 17 + f * 6, 1 - f * 0.4); b.dot(6 + k * 2.0 + sin(f * 6), 17.3 + f * 6, 0.6) }
        }
    }
    b.ink(Ink.AMBER) { b.put(12, 4, 1.0) }
    b.clearWord()
}

// --- the sea ----------------------------------------------------------------------------------------------------------------

private fun surfer(b: Buf, t: Double) {
    val ix = 10.0
    val iy = 11.0
    val body = mask { x, y ->
        val d = hypot(x - ix, (y - iy) * 1.02)
        val a = atan2(y - iy, x - ix)
        (d > 8.2 && hypot(x - 12.5, y - 12.0) <= 12.5 && (a > -2.1 && a < 1.2)) || y >= 19.5 + 0.8 * sin(x / 2.2 + t / 130)
    }
    b.ink(Ink.BLUE) {
        Grid.each { x, y ->
            if (body[x, y]) {
                val d = hypot(x - ix, y - iy)
                val a = atan2(y - iy, x - ix)
                val s = sin(a * 4 + d * 0.5 + t / 110)
                b.put(x, y, if (d < 9.2 && y < 19) 0.8 else if (s > 0.35) 0.55 else 0.2)
            }
        }
    }
    b.ink(Ink.ICE) {
        for (k in 0..6) {
            val a = -2.15 + 0.16 * (k % 3)
            val r = 8.4 + hash(k) * 2.6
            b.disc(ix + r * cos(a) - 0.5, iy + r * sin(a) + 0.8 * sin(t / 90 + k * 2), 0.9, 1.0)
        }
        for (k in 0..4) {
            val f = (t / 420 + k * 0.2) % 1.0
            b.dot(ix - 4.5 - hash(k) * 2, 3.5 + f * 5, 0.8 * (1 - f))
        }
    }
    val sx = 10.5 + 1.2 * sin(t / 300) + 3 * (1 - ease(up(t, 0.0, 350.0)))
    val sy = 17.3 + 0.6 * sin(t / 170)
    val lean = 0.5 * sin(t / 210)
    b.ink(Ink.AMBER) {
        b.soft(sx - 5.5, sy - 1.2, sx - 3, sy, 1.0); b.soft(sx - 3, sy, sx + 4.5, sy, 1.0)
    }
    b.ink(Ink.WHITE) {
        val hx = sx + 0.8
        val hy = sy - 4.0
        b.soft(sx - 2.2, sy - 1, sx - 2.0, sy - 2.8, 0.9); b.soft(sx - 2.0, sy - 2.8, hx, hy, 0.9)
        b.soft(sx + 2.6, sy - 1, sx + 2.8, sy - 2.6, 0.9); b.soft(sx + 2.8, sy - 2.6, hx, hy, 0.9)
        val shx = sx - 0.3 + lean
        val shy = sy - 7.4
        b.soft(hx, hy, shx, shy, 1.0); b.soft(hx - 1, hy, shx - 1, shy, 0.8)
        b.soft(shx - 1, shy + 0.3, shx - 4.8, shy + 0.6 - lean * 2, 0.9)
        b.soft(shx, shy + 0.3, shx + 4.2, shy + 0.2 + lean * 2, 0.9)
        b.disc(shx - 0.8, shy - 2.6, 1.0, 1.0)
    }
}

private fun surferS(b: Buf, t: Double) {
    val f = (t % 1600) / 1600
    val x = 3 + f * 18
    fun wave(v: Double) = 21.5 + 1.1 * sin(v / 2.4 - t / 200)
    b.ink(Ink.BLUE) { Grid.each { i, y -> if (y >= wave(i.toDouble())) b.put(i, y, if (y - wave(i.toDouble()) < 1) 0.8 else 0.3) } }
    val y = wave(x) - 1.4
    b.ink(Ink.AMBER) { b.soft(x - 2.5, y, x + 2.5, y, 1.0) }
    b.dot(x, y - 1, 0.9); b.dot(x, y - 2, 0.9); b.dot(x - 1.4, y - 2.2, 0.7); b.dot(x + 1.4, y - 1.8, 0.7); b.dot(x, y - 3.2, 1.0)
    b.clearWord()
}

private fun diver(b: Buf, t: Double) {
    val bob = rnd(0.7 * sin(t / 280))
    val cy = 11.0 + bob
    val head = Mask().circle(12.0, cy, 8.4)
    b.ink(Ink.ORANGE) {
        b.shade(head, 0.34)
        val neck = mask { x, y -> y in (20 + bob)..(23 + bob) && abs(x - 12) <= 6 + (y - 20 - bob) * 1.3 }
        b.front(neck, Ink.AMBER, 0.6)
        for (x in listOf(8, 12, 16)) b.set(x, 22 + bob, 0.0)
        // side windows
        for (s in listOf(-1, 1)) {
            val m = mask { x, y -> ((x - 12 - s * 7.6) / 1.5).pow(2) + ((y - cy) / 2.4).pow(2) <= 1 }
            b.front(m, Ink.AMBER, 0.8)
        }
        // the valve on top
        b.ink(Ink.AMBER) { for (x in 11..13) b.set(x, 1 + bob, 0.9) }
    }
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - cy)
        if (d < 6.6) b.set(x, y, 0.0)
        if (d >= 4.5 && d < 5.6) b.ink(Ink.AMBER) { b.set(x, y, 1.0) }
    }
    // eyes behind the glass
    val look = listOf(0, -1, -1, 0, 1, 1, 0)[tk(t, 250.0) % 7]
    val shut = t % 900 in 700.0..800.0
    for (s in listOf(-1, 1)) {
        val x = 12 + s * 2 + look
        if (shut) b.put(x, rnd(cy), 0.7) else { b.put(x, rnd(cy) - 1, 0.9); b.put(x, rnd(cy), 0.9) }
    }
    b.ink(Ink.ICE) {
        for (k in 0..3) {
            val f = (t / 900 + k * 0.25) % 1.0
            val s = if (k % 2 == 0) -1 else 1
            b.ring(12 + s * (10.2 - 2.4 * f * f) + 0.5 * sin(f * 9), 17 - f * 16, 0.6 + f * 0.5, 0.8, 0.95)
        }
    }
}

private fun diverS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) {
        b.sprite(listOf("..#####..", ".##...##.", "##.....##", "##.....##", ".##...##.", "..#####..", ".#######."), 8, 17, 0.75)
    }
    val x = listOf(0, 0, -1, 0, 1)[tk(t, 300.0) % 5]
    b.put(11 + x, 19, 1.0); b.put(13 + x, 19, 1.0); b.put(11 + x, 20, 1.0); b.put(13 + x, 20, 1.0)
    b.ink(Ink.ICE) {
        for (k in 0..2) {
            val f = (t / 1200 + k / 3.0) % 1.0
            b.ring(7 + k * 5 + sin(f * 7), 7.5 - f * 7, 0.7, 0.8, 0.9)
        }
    }
    b.clearWord()
}

private fun crab(b: Buf, t: Double) {
    val x0 = rnd(0.8 * sin(t / 200))
    val step = tk(t, 120.0) % 2
    b.ink(Ink.ORANGE) {
        for (s in listOf(-1, 1)) for (k in 0..2) {
            val y = 16.5 + k * 1.2
            val lift = if ((k + step) % 2 == 0) -0.7 else 0.5
            val kx = 12.0 + x0 + s * (8.6 - k * 1.5)
            b.soft(12.0 + x0 + s * 5, y, kx, y + k * 1.1 + lift - 0.5, 0.65)
            b.soft(kx, y + k * 1.1 + lift - 0.5, kx + s * 0.8, y + 2.4 + k * 1.1 + lift, 0.65)
        }
    }
    val body = mask { x, y -> ((x - 12 - x0) / 6.6).pow(2) + ((y - 15.5) / (if (y < 15) 3.6 else 4.6)).pow(2) <= 1 }
    val mouth = Mask().cells(9 + x0, 16, 10 + x0, 17, 11 + x0, 18, 12 + x0, 18, 13 + x0, 18, 14 + x0, 17, 15 + x0, 16)
    b.front(body, Ink.RED, 0.55, mouth)
    for (s in listOf(-1, 1)) {
        val ex = 12 + x0 + s * 2
        b.ink(Ink.RED) { b.put(ex, 11, 0.6); b.put(ex, 10, 0.6) }
        b.ink(Ink.WHITE) { for (dx in 0..1) for (dy in 0..1) b.put(ex + dx * s, 8 + dy, 1.0) }
        // the claw: a disc with a bite that opens and shuts
        val wave = sin(t / 130 + (if (s > 0) PI else 0.0))
        val cx = 12 + x0 + s * 7.6
        val cy = 6.2 - wave * 1.3
        b.ink(Ink.RED) { b.soft(12 + x0 + s * 6.2, 13.5, 12 + x0 + s * 9.3, 11.0, 0.7); b.soft(12 + x0 + s * 9.3, 11.0, cx + s * 0.6, cy + 2.5, 0.7) }
        val gape = if (wave > 0) 0.62 else 0.28
        val claw = mask { x, y ->
            val u = (x - cx) * -s
            val v = y - cy
            hypot(u, v) <= 3.5 && !(hypot(u, v) > 0.4 && abs(atan2(v, u) + 1.05) < gape)
        }
        b.front(claw, Ink.RED, 0.8)
    }
}

private fun crabS(b: Buf, t: Double) {
    val x = 12 + rnd(3 * sin(t / 320))
    val a = tk(t, 220.0) % 2 == 0
    b.ink(Ink.RED) {
        b.sprite(if (a) listOf("#.#.......#.#", "###..#.#..###", ".##..#.#..##.", "..#########..", "...#######...", ".#.#######.#.", "#...#.#.#...#")
            else listOf(".##..#.#..##.", "###..#.#..###", ".#.........#.", "..#########..", "...#######...", "#..#######..#", ".#..#.#.#..#."), x - 6, 17, 0.8)
    }
    b.put(x - 1, 17, 1.0); b.put(x + 1, 17, 1.0)
}

// --- the rainbow ------------------------------------------------------------------------------------------------------------

private fun unicorn(b: Buf, t: Double) {
    val nod = rnd(0.6 * sin(t / 230))
    val y0 = nod.toDouble()
    // the mane: streams of colour blown back
    val ink = listOf(Ink.RED, Ink.AMBER, Ink.GREEN, Ink.SKY, Ink.VIOLET)
    for (k in 0 until 5) b.ink(ink[k]) {
        val sx = 14.0 + k * 0.9
        val sy = 5.0 + k * 4.0 + y0
        for (i in 0..24) {
            val f = i / 24.0
            val x = sx + f * 11
            val y = sy + f * 2.2 + (0.4 + f) * 1.1 * sin(f * 6.5 - t / 105 + k * 0.35)
            b.disc(x, y, 0.55, if (k % 2 == 0) 1.0 else 0.6)
        }
    }
    val head = Mask().poly(
        13.0, 5.0 + y0, 10.0, 7.0 + y0, 3.0, 13.5 + y0, 2.4, 16.0 + y0, 4.2, 17.8 + y0, 7.0, 17.2 + y0, 11.0, 15.0 + y0,
        11.0, 18.0 + y0, 8.6, 25.0, 18.0, 25.0, 17.0, 16.0 + y0, 15.6, 8.0 + y0,
    ).poly(13.0, 6.0 + y0, 14.6, 1.8 + y0, 15.6, 7.0 + y0)
    val eye = Mask().cells(9, 10 + nod, 10, 10 + nod, 10, 11 + nod, 4, 15 + nod)
    b.front(head, Ink.WHITE, 0.5, eye)
    b.ink(Ink.YELLOW) {
        val gl = tk(t, 90.0)
        for (i in 0..5) {
            val x = 9.2 - i * 0.75
            val y = 5.6 - i * 0.95 + y0
            b.disc(x, y, if (i < 2) 0.8 else 0.35, if ((i + gl) % 4 == 0) 0.7 else 1.0)
        }
    }
}

private fun unicornS(b: Buf, t: Double) {
    val d = tk(t, 300.0) % 2
    b.sprite(listOf("....#..", "...###.", "..####.", "######.", "##.###.", "...###."), 8, 1 + d, 0.7)
    b.ink(Ink.YELLOW) { b.put(9, 1 + d, 1.0); b.put(8, d, 1.0); b.put(10, 2 + d, 1.0) }
    b.set(11, 3 + d, 0.0)
    for (k in 0..1) b.ink(listOf(Ink.RED, Ink.SKY)[k]) {
        for (i in 0..4) b.put(16 + i, 2 + k * 3 + d + (if (sin(i * 1.3 - t / 130) > 0) 1 else 0), 1.0 - i * 0.1)
    }
    for (k in 0 until 5) b.ink(Ink.RAINBOW[k % Ink.RAINBOW.size]) {
        val v = max(0.0, sin(t / 260 + k * 1.9))
        b.plus(4 + k * 4, 19 + (k * 2) % 4, v)
    }
    b.clearWord()
}

/** A thick pencil from ([px], [py]) leaning [a], between [r0] and [r1] from there, its point up. */
private fun Buf.pencil(px: Double, py: Double, a: Double, r0: Double, r1: Double, rgb: Int) {
    val dx = sin(a)
    val dy = -cos(a)
    // first the dark edge that keeps it apart from the pencil behind it
    for (pass in 0..1) Grid.each { x, y ->
        val u = (x - px) * dx + (y - py) * dy
        val s = -(x - px) * dy + (y - py) * dx
        val cone = 5.2
        val half = if (u > r1 - cone) 2.6 * (r1 - u) / cone + 0.25 else 2.6
        if (u in r0..r1 + (1 - pass) && abs(s) <= half + (1 - pass) * 1.1) {
            if (pass == 0) set(x, y, 0.0)
            else if (u > r1 - 2.2) ink(rgb) { set(x, y, 1.0) }
            else if (u > r1 - cone) ink(Ink.CREAM) { set(x, y, 0.25) }
            else ink(rgb) { set(x, y, if (s < -0.9) 0.95 else if (s < 0.9) 0.6 else 0.35) }
        }
    }
}

private fun pencils(b: Buf, t: Double) {
    val q = 0.35 + 0.65 * ease(up(t, 40.0, 300.0))
    val ink = listOf(Ink.RED, Ink.YELLOW, Ink.SKY)
    for (k in listOf(0, 2, 1)) {
        val jump = if (t > 350) 2.0 * max(0.0, sin((t - 350) / 160 - k * 1.5)) else 0.0
        b.pencil(12.0, 26.0, (k - 1) * 0.6 * q, 2.0, (if (k == 1) 23.2 else 21.0) + jump, ink[k])
    }
}

private fun pencilsS(b: Buf, t: Double) {
    for (k in 0 until 5) {
        val y = 18 - rnd(0.5 + 0.9 * sin(t / 200 - k * 0.9)) + abs(k - 2) / 2
        val x = 4 + k * 4
        b.ink(Ink.RAINBOW[k % Ink.RAINBOW.size]) {
            b.put(x, y, 1.0)
            for (i in 2..6) for (dx in -1..1) b.put(x + dx, y + i, if (dx < 0) 0.8 else 0.5)
        }
        b.ink(Ink.CREAM) { for (dx in -1..1) b.put(x + dx, y + 1, 0.3) }
    }
    b.clearWord()
}

private fun Buf.canopy(cx: Double, cy: Double, r: Double, spin: Double, n: Int) {
    Grid.each { x, y ->
        val d = hypot(x - cx, y - cy)
        val q = (atan2(y - cy, x - cx) + spin) * n / (2 * PI)
        val k = floor(q)
        val off = abs(q - k - 0.5) * 2
        val i = Math.floorMod(k.toInt(), n)
        // the cloth hangs in a little between two ribs
        val edge = r * cos(PI / n) / cos((1 - off) * PI / n)
        if (d <= edge && d > 1.6) {
            val rim = r > 6 && d > edge - 1.1
            ink(if (i % 2 == 0) Ink.RAINBOW[(i / 2) % Ink.RAINBOW.size] else Ink.CREAM) { set(x, y, if (i % 2 == 0) 0.95 else if (rim) 0.6 else 0.2) }
        }
    }
    ink(Ink.WHITE) { put(rnd(cx), rnd(cy), 1.0) }
}

private fun parasol(b: Buf, t: Double) {
    // a towel and the feet of the one who lies under it
    val wig = sin(t / 110)
    for (s in listOf(-1, 1)) {
        val x = 12 + s * 2.4
        val lean = if (s > 0) wig else -wig
        b.ink(Ink.SKIN) {
            b.shade(Mask().rect(rnd(x - 0.6), 17, rnd(x + 0.6), 20), 0.5)
            b.shade(Mask().ellipse(x + s * 0.5 + lean * 0.5, 22.0, 1.6, 2.2), 0.9)
        }
    }
    val m = Mask().circle(12.0, 9.6, 10.2)
    for (i in m.m.indices) if (m.m[i]) b.a[i] = 0f
    b.canopy(12.0, 9.6, 10.4 * min(1.0, pop(t)), t / 900, 8)
}

private fun parasolS(b: Buf, t: Double) {
    b.canopy(12.0, 4.0, 4.6, t / 500, 8)
    val wig = tk(t, 250.0) % 2
    b.ink(Ink.SKIN) { b.sprite(listOf("##...##", "##...##", ".#...#.", ".#...#."), 9, 18 + wig, 0.9) }
    b.clearWord()
}

private fun chameleon(b: Buf, t: Double) {
    b.ink(Ink.BROWN) { b.shade(Mask().seg(0.0, 20.5, 12.5, 18.0, 1.8).seg(5.0, 19.5, 8.0, 23.0, 1.2), 0.35) }
    val body = Mask().poly(6.0, 12.0, 8.5, 7.0, 12.5, 4.6, 16.5, 6.0, 19.5, 10.0, 21.0, 14.0, 17.0, 14.8, 12.0, 15.2, 8.0, 14.6)
        .poly(9.6, 4.0, 4.4, 7.0, 0.8, 11.6, 2.0, 13.6, 7.0, 14.6, 10.0, 12.0, 11.0, 7.0)
    // legs on the twig
    body.seg(9.5, 14.0, 8.0, 18.0, 1.8).seg(13.5, 14.0, 11.5, 17.5, 1.8)
    val edge = wide(body)
    for (i in edge.m.indices) if (edge.m[i]) b.a[i] = 0f
    Grid.each { x, y ->
        if (body[x, y]) {
            val p = x + (y - 10) * 0.35 - t / 70
            val k = floor(p / 5.0)
            val lit = p - k * 5.0 < 1.8 && x > 9
            val rgb = Ink.RAINBOW[Math.floorMod(k.toInt(), Ink.RAINBOW.size)]
            b.ink(rgb) { b.set(x, y, if (lit) 1.0 else if (x <= 9) 0.5 else 0.34) }
        }
    }
    // the tail, a curl under the twig
    b.ink(Ink.GREEN) {
        for (i in 0..90) {
            val f = i / 90.0
            val a = -1.0 + f * 9.6
            val r = 4.4 * (1 - f * 0.85)
            val p = floor(f * 9 - t / 160)
            b.put(rnd(17.6 + r * cos(a)), rnd(18.4 + r * sin(a)), if (Math.floorMod(p.toInt(), 3) == 0) 1.0 else 0.6)
        }
    }
    // the turret eye
    Grid.each { x, y -> if (hypot(x - 5.5, y - 9.5) <= 3.0) b.set(x, y, 0.0) }
    b.ring(5.5, 9.5, 1.9, 0.9, 1.0)
    b.set(5 + tk(t, 350.0) % 2, 9 + tk(t, 500.0) % 2, 0.0)
}

private fun chameleonS(b: Buf, t: Double) {
    val rows = listOf(
        "..###..####....",
        ".#...#######...",
        "##.#.########..",
        ".#...#########.",
        "..####.##.##.##",
        "....#....#.#..#",
        "###########.##.",
    )
    for (y in rows.indices) for (x in rows[y].indices) if (rows[y][x] == '#') {
        if (y == 6 && x < 11) b.ink(Ink.BROWN) { b.put(5 + x, 17 + y, 0.35) } else {
            val p = x - t / 110
            val k = floor(p / 4.0)
            b.ink(Ink.RAINBOW[Math.floorMod(k.toInt(), Ink.RAINBOW.size)]) { b.put(5 + x, 17 + y, if (x < 6) 0.8 else if (p - k * 4 < 1.4) 1.0 else 0.35) }
        }
    }
}
