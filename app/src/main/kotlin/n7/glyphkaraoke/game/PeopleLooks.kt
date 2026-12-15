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

/** Looks of people, their bodies and thoughts. */
internal val PEOPLE_LOOKS: List<Look> = listOf(
    Look(Pic.FRIEND, 1, "брат* бро братан* привет respect bro brother* homie*", ::fistsS, ::fists),
    Look(Pic.FRIEND, 2, "кот* кош* пес собак* верн* cat dog best", ::petsS, ::pets),
    Look(Pic.GIRL, 1, "туфл* каблук* плать* красив* heels shoe* dress pretty beautiful", ::heelS, ::heel),
    Look(Pic.GIRL, 2, "танц* круж* балерин* dance* dancing spin*", ::ballerinaS, ::ballerina),
    Look(Pic.BOY, 1, "двор* улиц* скейт* крут* skate* street* cool", ::skateS, ::skate),
    Look(Pic.BOY, 2, "игра* гол футбол* мяч* побед* play* game* goal ball win*", ::goalS, ::goal),
    Look(Pic.PEOPLE, 1, "русск* разн* росси* семь* different family", ::dollsS, ::dolls),
    Look(Pic.PEOPLE, 2, "вместе рук* держ* мир* together hand* hold* peace", ::chainS, ::chain),
    Look(Pic.HAND, 3, "хорош* класс* отличн* good great fine alright", ::thumbS, ::thumb),
    Look(Pic.HAND, 4, "рок рок-н-ролл вверх выше концерт* rock up high party", ::hornsS, ::horns),
    Look(Pic.EYES, 5, "кош* кот* темнот* темно ноч* cat* dark* night", ::catEyesS, ::catEyes),
    Look(Pic.EYES, 6, "двер* тайн* секрет* замоч* door* secret* key*", ::keyholeS, ::keyhole),
    Look(Pic.EAR, 3, "музык* песн* стар* пластинк* music song* old record*", ::gramophoneS, ::gramophone),
    Look(Pic.VOICE, 1, "сообщен* запис* позвон* телефон* message* phone record*", ::voiceNoteS, ::voiceNote),
    Look(Pic.VOICE, 2, "крик* крич* громк* высок* разб* scream* loud* high break*", ::shatterS, ::shatter),
    Look(Pic.NAME, 1, "стен* напис* напиш* пиш* улиц* wall* write* wrote street*", ::sprayS, ::spray),
    Look(Pic.THINK, 5, "путь пути выход* найти найд* потеря* way find lost out", ::mazeS, ::maze),
    Look(Pic.THINK, 6, "мозг* голов* ума ум brain* head mind", ::brainS, ::brain),
    Look(Pic.BELIEVE, 1, "путь пути дорог* идти иду way road path follow* lead*", ::compassS, ::compass),
    Look(Pic.BELIEVE, 2, "шаг* ид* путь пропаст* step* walk* leap fall*", ::leapS, ::leap),
    Look(Pic.STEPS, 1, "ид* иду город* улиц* walk* street* city", ::walkS, ::walk),
    Look(Pic.WOUND, 1, "бол* леч* залеч* жал* heal* pain hurt*", ::bearS, ::bear),
)

private const val TAU = 2 * PI

private val HEART_S = listOf(".#.#.", "#####", "#####", ".###.", "..#..")
private val HEART_3 = listOf("#.#", "###", ".#.")

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()
private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)
private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }
private fun box(x0: Int, y0: Int, x1: Int, y1: Int) = mask { x, y -> x in x0..x1 && y in y0..y1 && !((x == x0 || x == x1) && (y == y0 || y == y1)) }
private fun mirror(m: Mask) = mask { x, y -> m[24 - x, y] }

/** [m] in front of what is there: a dark edge round it, then its body. */
private fun Buf.front(m: Mask, v: Double, holes: Mask? = null) {
    val w = wide(m)
    for (i in w.m.indices) if (w.m[i] && !m.m[i]) a[i] = 0f
    shade(m, v, holes, over = true)
}

// ---------- friend: two fists meet with a bang, twice ------------------------------------------------------------------------------

private val FIST_L = listOf("..###.", "######", "####.#", "######", "..###.")

private fun fistsS(b: Buf, t: Double) {
    val u = t % 900
    val gap = if (u < 250) rnd(4 * (1 - ease(u / 250))) else rnd(2.0 * up(u, 350.0, 400.0)) + (if (u > 750) 2 else 0)
    b.ink(Ink.SKIN) {
        b.sprite(FIST_L, 6 - gap, 18, 0.7)
        b.sprite(FIST_L.map { it.reversed() }, 13 + gap, 18, 0.7)
    }
    b.tint(Ink.BLUE) { x, y -> y > 17 && x < 8 - gap }
    b.tint(Ink.RED) { x, y -> y > 17 && x > 16 + gap }
    if (u in 250.0..480.0) b.ink(Ink.YELLOW) { b.put(12, 17, 1.0); b.put(10, 17, 0.6); b.put(14, 17, 0.6); b.put(12, 23, 0.8) }
}

private fun fists(b: Buf, t: Double) {
    val gap = rnd(when {
        t < 420 -> 8 * (1 - ease(t / 420))
        t < 1000 -> 4.0 * sin(up(t, 520.0, 480.0) * PI)
        else -> 2.0 * up(t, 1250.0, 350.0)
    })
    for (s in 0..1) {
        // the left one; the right is its mirror
        val m = box(4 - gap, 7, 11 - gap, 17).add(Mask().rect(0, 9, 4 - gap, 15))
        val holes = Mask()
        for (y in intArrayOf(12, 15)) for (x in 8..11) holes[x - gap, y] = true // between the fingers
        for ((x, y) in listOf(5 to 10, 6 to 10, 7 to 10, 8 to 10, 9 to 9, 10 to 9, 11 to 9)) holes[x - gap, y] = true // under the thumb
        for (y in 9..15) holes[3 - gap, y] = true // the cuff
        val mm = if (s == 0) m else mirror(m)
        val hh = if (s == 0) holes else mirror(holes)
        mm.cut(hh)
        b.ink(Ink.SKIN) { b.shade(mm, 0.65, hh) }
    }
    b.tint(Ink.BLUE) { x, _ -> x < 3 - gap }
    b.tint(Ink.RED) { x, _ -> x > 21 + gap }
    for (hit in doubleArrayOf(420.0, 1000.0)) if (t >= hit && t < hit + 330) {
        val q = (t - hit) / 330
        b.ink(Ink.YELLOW) {
            for (k in intArrayOf(-2, -1, 0, 1, 2)) for (s in intArrayOf(-1, 1)) {
                val a = k * 0.45
                val r0 = 6 + 4 * q
                b.soft(12 + r0 * sin(a), 12 + s * r0 * cos(a), 12 + (r0 + 2.5) * sin(a), 12 + s * (r0 + 2.5) * cos(a), 0.95 * (1 - 0.6 * q))
            }
        }
    }
}

// ---------- friend: a dog and a cat put their heads together -----------------------------------------------------------------------

private val DOG_S = listOf(".###.", "#####", "#.#.#", "#####", ".###.")
private val CAT_S = listOf("#...#", "#####", "#.#.#", "#####", ".###.")

private fun petsS(b: Buf, t: Double) {
    val k = tk(t, 300.0) % 2
    b.ink(Ink.BROWN) { b.sprite(DOG_S, 6, 18 + k, 0.75); b.put(5, 20 + k, 0.45); b.put(5, 21 + k, 0.45); b.put(11, 20 + k, 0.45) }
    b.ink(Ink.ORANGE) { b.sprite(CAT_S, 13, 19 - k, 0.75) }
}

private fun pets(b: Buf, t: Double) {
    val s = pop(t)
    val happy = t >= 750
    val dx = if (t > 500) 6 else 5
    val cx = if (t > 500) 18 else 19
    val ears = Mask().ellipse(dx - 4.9 * s, 12.5, 1.5, 4.6 * s).ellipse(dx + 4.9 * s, 12.5, 1.5, 4.6 * s)
    val dog = Mask().ellipse(dx.toDouble(), 14.0, 4.3 * s, 5.8 * s)
    val dh = Mask()
    val cat = Mask().ellipse(cx.toDouble(), 14.5, 5.4 * s, 5.0 * s)
        .poly(cx - 5.4, 14.0, cx - 5.4, 7.0, cx - 1.0, 11.0).poly(cx + 5.4, 14.0, cx + 5.4, 7.0, cx + 1.0, 11.0)
    val ch = Mask()
    if (t >= 140) {
        for ((h, x) in listOf(dh to dx, ch to cx)) for (k in intArrayOf(-1, 1)) {
            val e = k * (if (h === dh) 2 else 3)
            if (happy) h.cells(x + e - 1, 14, x + e, 13, x + e + 1, 14) else h.cells(x + e, 14, x + e, 13)
        }
        dh.cells(dx - 1, 16, dx, 16, dx + 1, 16, dx, 17)
        ch.cells(cx, 16, cx - 1, 17, cx + 1, 17)
    }
    b.ink(Ink.ORANGE) { b.shade(cat.cut(ch), 0.65, ch) }
    // the dog: a brown head, a light muzzle, light ears hanging down its sides
    b.ink(Ink.BROWN) { b.shade(dog, 0.5, dh, over = true) }
    b.ink(Ink.CREAM) {
        Grid.each { x, y -> if (t >= 140 && hypot((x - dx).toDouble(), (y - 17.5) * 1.1) <= 2.6 && dog[x, y]) b.set(x, y, 0.85) }
        b.shade(ears, 0.85, over = true)
    }
    Grid.each { x, y -> if (dh[x, y]) b.set(x, y, 0.0) }
    if (happy) b.ink(Ink.ROSE) { b.set(dx, 18, 0.35); b.set(dx, 19, 0.35) } // the tongue
    if (happy) b.ink(Ink.RED) { b.sprite(HEART_S, 10, if (tk(t, 220.0) % 2 == 0) 3 else 2, 1.0) }
}

// ---------- girl: a high-heeled shoe taps, a glint runs over it --------------------------------------------------------------------

private val HEEL_S = listOf("......##", "....####", "..####.#", "####...#", "##.....#")

private fun heelS(b: Buf, t: Double) {
    val tap = (t % 600) in 250.0..420.0
    b.ink(Ink.RED) { b.sprite(HEEL_S, 8, if (tap) 1 else 2, 0.8) }
    if (!tap) b.ink(Ink.YELLOW) { b.put(17, 6, 0.6); b.put(6, 6, 0.6) }
    if ((t % 1200) > 900) b.ink(Ink.WHITE) { b.plus(14, 2, 1.0) }
}

private fun heel(b: Buf, t: Double) {
    val drop = if (t < 160) -rnd(8 * (1 - t / 160)) else if (t in 420.0..560.0 || t in 760.0..900.0) -2 else 0
    val shoe = Mask().poly(1.6, 19.4, 1.6, 17.0, 5.0, 15.6, 9.0, 13.6, 12.5, 10.4, 15.0, 6.0, 21.4, 5.0, 22.4, 8.0, 21.6, 12.0, 21.4, 19.4, 19.6, 19.4, 18.8, 13.0, 16.0, 13.6, 13.0, 16.4, 9.6, 19.4).shift(0, drop)
    // the opening for the foot
    val inside = Mask().poly(15.6, 7.4, 20.0, 6.2, 20.4, 7.6, 16.0, 10.0, 14.0, 12.0).shift(0, drop)
    b.ink(Ink.RED) { b.shade(shoe, 0.7) }
    for (i in inside.m.indices) if (inside.m[i]) b.a[i] *= 0.35f
    b.ink(Ink.PINK) { b.front(Mask().cells(5, 14, 6, 15, 7, 14, 5, 16, 7, 16, 6, 14, 6, 16, 5, 15, 7, 15).shift(0, drop), 0.9) } // a bow
    for (hit in doubleArrayOf(160.0, 560.0, 900.0)) if (t >= hit && t < hit + 220) {
        val q = (t - hit) / 220
        b.ink(Ink.YELLOW) { for (x in intArrayOf(20, 5)) for (s in intArrayOf(-1, 1)) b.dot(x + s * (2 + 2.5 * q), 20.5 + 0.8 * q, 0.9 * (1 - q * 0.6)) }
    }
    if (t < 1000) return
    val g = 2 + (t - 1000) / 24
    b.ink(Ink.WHITE) { for (y in 0 until 25) for (x in 0 until 25) if (shoe[x, y] && !inside[x, y] && abs(x + (y - 12) * 0.5 - g) < 0.9) b.set(x, y, 1.0) }
    b.plus(17, 3, max(0.0, sin((t - 1150) / 150)))
}

// ---------- girl: a ballerina turns on a music box ---------------------------------------------------------------------------------

private fun ballerinaS(b: Buf, t: Double) {
    val s = if (tk(t, 220.0) % 2 == 0) 1 else -1
    b.ink(Ink.SKIN) { b.put(12, 1, 1.0); for (k in intArrayOf(-1, 1)) { b.put(12 + k * 2, 1, 0.6); b.put(12 + k * 2, 0, 0.6); b.put(12 + k, 2, 0.6) }; b.put(12, 6, 0.8); b.put(12, 7, 0.8); b.put(12 + s, 6, 0.7) }
    b.put(12, 2, 0.8); b.put(12, 3, 0.8)
    for (x in 11..13) b.put(x, 4, 0.7)
    for (x in 9..15) b.put(x, 5, if (x - 12 == s * 2) 1.0 else 0.6)
    b.ink(Ink.YELLOW) { b.dot(12 + 6 * cos(t / 200), 3.5 + 2 * sin(t / 200), 0.8) }
}

private fun ballerina(b: Buf, t: Double) {
    val s = pop(t)
    val rot = t / 170
    val bx = box(rnd(12 - 7 * s), 20, rnd(12 + 7 * s), 23)
    b.ink(Ink.VIOLET) { b.shade(bx, 0.5) }
    b.ink(Ink.AMBER) { for (x in 7..17) b.set(x, 20, if (floor((x + rot * 2) % 3).toInt() == 0) 0.95 else 0.35) } // the disc turns
    if (t < 140) return
    b.pen = Ink.SKIN
    val c = cos(rot)
    for (k in intArrayOf(-1, 1)) { // arms in a ring over the head
        b.soft(12 + k * 1.5, 9.0, 12 + k * 4.0, 6.0, 0.75)
        b.soft(12 + k * 4.0, 6.0, 12 + k * 3.0, 2.5, 0.75)
        b.soft(12 + k * 3.0, 2.5, 12 + k * 1.0, 1.0, 0.75)
    }
    for (y in 14..19) { b.set(12, y, 0.85) } // she stands on her toes
    b.soft(12.0, 14.0, 12 + 4 * c, 15.5, 0.8)
    b.soft(12 + 4 * c, 15.5, 12.5, 17.5, 0.8)
    b.shade(Mask().circle(12.0, 5.5, 1.9), 0.75, over = true)
    b.ink(Ink.BROWN) { b.set(12, 3, 0.7); b.set(11, 4, 0.55); b.set(12, 4, 0.55); b.set(13, 4, 0.55); b.dot(12 - 2.0 * c, 4.0, 0.6) }
    b.pen = Ink.PINK
    b.shade(Mask().rect(11, 8, 13, 12), 0.75, over = true)
    val skirt = Mask().ellipse(12.0, 13.0, 7.2 * s, 2.0)
    b.shade(skirt, 0.65, over = true)
    for (x in 4..20) for (y in 11..15) if (skirt[x, y] && abs(x - 12 - 6.5 * sin(rot)) < 1.2) b.set(x, y, 1.0) // the light on its folds
    if (t > 500) b.ink(Ink.YELLOW) { listOf(3 to 7, 21 to 9, 4 to 16, 20 to 4).forEachIndexed { i, (x, y) -> b.plus(x, y, max(0.0, sin(t / 160 - i * 1.5))) } }
}

// ---------- boy: a kickflip on a skateboard ----------------------------------------------------------------------------------------

private fun skateS(b: Buf, t: Double) {
    val u = t % 1200
    val x = 12 + 5 * sin(t / 1200 * TAU / 2)
    val h = if (u in 400.0..800.0) 3 * sin((u - 400) / 400 * PI) else 0.0
    val a = if (u in 400.0..800.0) (u - 400) / 400 * TAU else 0.0
    b.ink(Ink.ORANGE) { b.soft(x - 4 * cos(a), 21 - h - 4 * sin(a) * 0.5, x + 4 * cos(a), 21 - h + 4 * sin(a) * 0.5, 0.9) }
    if (h == 0.0) { b.ink(Ink.ORANGE) { b.dot(x - 5, 20.0, 0.8); b.dot(x + 5, 20.0, 0.8) }; b.ink(Ink.WHITE) { b.dot(x - 3, 22.0, 0.9); b.dot(x + 3, 22.0, 0.9) } }
    else b.ink(Ink.SILVER) { for (k in 8..16) b.put(k, 23, 0.25) }
}

private fun skate(b: Buf, t: Double) {
    val air = up(t, 480.0, 620.0)
    val h = if (air > 0 && air < 1) 7 * sin(air * PI) else 0.0
    val crouch = if (t in 300.0..480.0 || t in 1100.0..1280.0) 2.0 else 0.0
    val y = 19 - h
    // the ground runs by
    b.ink(Ink.SILVER) { for (x in 0 until 25) b.put(x, 22, if (Math.floorMod(x + tk(t, 30.0), 7) < 4) 0.45 else 0.15) }
    // the board: under him, in the air it turns right over
    val a = if (h > 0) clamp((air - 0.12) / 0.7, 0.0, 1.0) * TAU else 0.0
    val by = y + (if (h > 0) 1.2 * sin(air * PI) else 0.0)
    val c = cos(a)
    val sn = sin(a)
    fun px(u: Double, v: Double) = 12 + u * c - v * sn
    fun py(u: Double, v: Double) = by + u * sn * 0.6 + v * c
    b.ink(Ink.ORANGE) { b.shade(Mask().seg(px(-5.5, 0.0), py(-5.5, 0.0), px(5.5, 0.0), py(5.5, 0.0), 1.5).seg(px(5.5, 0.0), py(5.5, 0.0), px(7.5, -1.4), py(7.5, -1.4), 1.2).seg(px(-5.5, 0.0), py(-5.5, 0.0), px(-7.5, -1.4), py(-7.5, -1.4), 1.2), 0.85) }
    b.ink(Ink.WHITE) { b.disc(px(-4.0, 1.7), py(-4.0, 1.7), 0.6, 0.9); b.disc(px(4.0, 1.7), py(4.0, 1.7), 0.6, 0.9) }
    // the boy: knees bent, arms out
    val tuck = if (h > 0) 2.5 * sin(air * PI) else crouch
    val foot = y - 1.3 - (if (h > 0) 1.5 * sin(air * PI) else 0.0)
    val hip = foot - 5.5 + tuck
    val body = Mask()
    b.ink(Ink.BLUE) {
        for (k in intArrayOf(-1, 1)) body.seg(12.0, hip, 12 + k * 3.6, (hip + foot) / 2, 2.0).seg(12 + k * 3.6, (hip + foot) / 2, 12 + k * 3.2, foot, 2.0)
        b.shade(body, 0.55, over = true)
    }
    val lift = if (h > 0) 2.5 else 0.0
    b.ink(Ink.RED) { b.shade(Mask().seg(12.0, hip, 12.6, hip - 4.0, 3.2).seg(12.0, hip - 3.6, 7.0, hip - 2.5 - lift, 1.5).seg(13.0, hip - 3.6, 18.0, hip - 3.0 - lift, 1.5), 0.7, over = true) }
    b.ink(Ink.SKIN) { b.shade(Mask().circle(13.0, hip - 6.6, 1.9), 0.85, over = true) }
    b.ink(Ink.GREEN) { val k = rnd(hip - 8.0); for (x in 12..14) b.set(x, k, 0.8); for (x in 10..14) b.set(x, k + 1, 0.8) } // the cap, back to front
    if (t in 1100.0..1350.0) b.ink(Ink.YELLOW) { val q = (t - 1100) / 250; for (s in intArrayOf(-1, 1)) { b.dot(12 + s * (7 + 3 * q), 20 - 2 * q, 0.9 * (1 - q)); b.dot(12 + s * (6 + 3 * q), 21.0, 0.8 * (1 - q)) } }
}

// ---------- boy: a football flies into the net -------------------------------------------------------------------------------------

private fun ball(b: Buf, x: Double, y: Double, r: Double, a: Double) {
    val m = Mask().circle(x, y, r)
    b.ink(Ink.WHITE) { b.front(m, 0.85) }
    b.pen = Ink.INDIGO
    if (r < 1.6) return
    if (r < 3) { b.set(rnd(x + cos(a)), rnd(y + sin(a)), 0.1); b.set(rnd(x - cos(a)), rnd(y - sin(a)), 0.1); return }
    fun spot(sx: Double, sy: Double, q: Double) = Grid.each { px, py -> if (m[px, py] && hypot(px - sx, py - sy) <= q) b.set(px, py, 0.08) }
    spot(x, y, 1.1)
    for (k in 0 until 4) spot(x + r * 0.9 * cos(a + k * TAU / 4), y + r * 0.9 * sin(a + k * TAU / 4), 0.8)
}

private fun goalS(b: Buf, t: Double) {
    val u = t % 1100
    b.ink(Ink.SILVER) { for (y in 18..22) { b.put(18, y, 0.75); for (x in 16..18) if ((x + y) % 2 == 0) b.put(x, y, 0.3) }; for (x in 15..18) b.put(x, 18, 0.75); if (u > 620) { b.put(19, 20, 0.6) } }
    val q = min(1.0, u / 620)
    val x = 5 + 11 * q
    val y = 21 - abs(sin(q * PI * 2)) * 2.5 * (1 - q * 0.4)
    b.ink(Ink.WHITE) { b.disc(x, y, 1.0, 1.0) }
    if (u in 620.0..900.0) b.ink(Ink.YELLOW) { b.put(20, 18, 0.9); b.put(13, 18, 0.7) }
}

private fun goal(b: Buf, t: Double) {
    val inn = t >= 620
    val bulge = if (inn) decay((t - 620) / 260) else 0.0
    // the net, pushed out where the ball hits it
    b.ink(Ink.SILVER) {
        for (y in 7..19) for (x in 3..21) {
            val d = hypot(x - 16.5, y - 10.5)
            val w = bulge * 2.2 * max(0.0, 1 - d / 6)
            val gx = rnd(x + w) % 3 == 0
            val gy = rnd(y + w) % 3 == 1
            if (gx || gy) b.put(x, y, 0.2 + 0.35 * bulge * max(0.0, 1 - d / 7))
        }
    }
    b.ink(Ink.WHITE) { b.shade(Mask().rect(2, 5, 22, 6).rect(2, 7, 3, 19).rect(21, 7, 22, 19), 0.8, over = true) }
    b.ink(Ink.GREEN) { for (y in 20..24) for (x in 0 until 25) b.put(x, y, if (y == 20) 0.5 else if ((x + y * 2) % 5 == 0) 0.4 else 0.22) }
    if (!inn) {
        val q = up(t, 180.0, 440.0)
        ball(b, 9 + 7.5 * q, 19.5 - 9 * q - 2.5 * sin(q * PI), 4.6 - 2.0 * q, t / 110)
    } else {
        val f = min(8.0, ((t - 700).coerceAtLeast(0.0) / 130).pow(2))
        ball(b, 16.5 - f * 0.1, 10.5 + f * 0.85, 2.6, t / 400)
        b.pen = Ink.YELLOW
        // the stands go mad: the rim flashes
        for ((i, c) in Grid.RIM.withIndex()) if (c.y < 15 && (i + tk(t, 110.0)) % 4 == 0) b.ink(Ink.any(i / 4)) { b.put(c.x, c.y, 0.9) }
        if (t < 800) b.plus(16, 4, 1.0)
    }
}

private fun decay(x: Double) = exp(-x)

// ---------- people: nesting dolls come out one after another and hop ---------------------------------------------------------------

private val DOLL_S = listOf(".#.", "#.#", ".#.", "###", "###")

private fun dollsS(b: Buf, t: Double) {
    for (i in 0..3) {
        val hop = if (tk(t, 180.0) % 5 == i) 1 else 0
        b.ink(intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN, Ink.CYAN)[i]) { b.sprite(DOLL_S, 5 + i * 4, 18 - hop, 0.75) }
        b.ink(Ink.SKIN) { b.put(6 + i * 4, 19 - hop, 1.0) }
    }
}

private fun doll(b: Buf, cx: Double, floor: Int, h: Double, rgb: Int) {
    val w = h * 0.31
    val body = Mask().ellipse(cx, floor - h * 0.30, w, h * 0.34).ellipse(cx, floor - h * 0.74, w * 0.76, h * 0.27)
        .fill { x, y -> y in rnd(floor - h * 0.3)..floor && abs(x - cx) <= w * (1 - 0.25 * (y - floor + h * 0.3) / (h * 0.3)) }
    for (x in 0 until 25) for (y in floor + 1 until 25) body[x, y] = false
    b.ink(rgb) { b.front(body, 0.6) }
    // the face, the knot of the scarf, a flower on the apron
    val fy = floor - h * 0.74
    val r = h * 0.15
    b.ink(Ink.SKIN) { Grid.each { x, y -> if (hypot(x - cx, y - fy) <= r) b.set(x, y, 0.95) } }
    val ix = rnd(cx)
    val iy = rnd(fy)
    if (h > 10) { b.set(ix - 1, iy, 0.0); b.set(ix + 1, iy, 0.0) }
    val ay = rnd(floor - h * 0.28)
    b.ink(Ink.WHITE) { b.set(ix, ay, 0.15); for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) b.set(ix + dx, ay + dy, 0.95) }
}

private fun dolls(b: Buf, t: Double) {
    fun hop(i: Int) = if (t > 1000 && tk(t - 1000, 130.0) % 4 == i) 2 else 0
    if (t >= 600) { val q = ease((t - 600) / 220); doll(b, 14 + 7.0 * q, 20 - hop(2), 8.0, Ink.GREEN) }
    if (t >= 280) { val q = ease((t - 280) / 220); doll(b, 7 + 7.6 * q, 20 - hop(1), 12.0, Ink.YELLOW) }
    val s = pop(t)
    doll(b, 6.0, 20 - hop(0), 16.0 * s, Ink.RED)
    b.ink(Ink.BROWN) { for (x in 1..23) b.put(x, 21, 0.3) }
}

// ---------- people: a chain of paper people unfolds and does a wave ----------------------------------------------------------------

private val MAN_S = listOf("..#..", "#####", "..#..", ".#.#.")

private fun chainS(b: Buf, t: Double) {
    for (i in 0..3) {
        val lit = tk(t, 200.0) % 4 == i
        b.ink(if (i % 2 == 0) Ink.WHITE else Ink.CYAN) { b.sprite(MAN_S, 4 + i * 4, if (lit) 18 else 19, if (lit) 1.0 else 0.55) }
    }
}

private fun chain(b: Buf, t: Double) {
    val open = ease((t - 200) / 500)
    val m = Array(3) { Mask() }
    for (i in intArrayOf(0, 2, 1)) {
        val cx = 12 + (i - 1) * 8 * open
        val w = if (i == 1) 1.0 else max(0.25, open) // folded ones are seen edge on
        val hop = if (t > 850 && tk(t - 850, 160.0) % 3 == i) 2 else 0
        val y = 12 - hop
        m[i].ellipse(cx, y - 6.0, 2.3 * w, 2.3)
        m[i].poly(cx - 1.6 * w, y - 3.0, cx + 1.6 * w, y - 3.0, cx + 3.0 * w, y + 4.0, cx - 3.0 * w, y + 4.0)
        m[i].rect(rnd(cx - 4 * w), y - 2, rnd(cx + 4 * w), y - 1) // the arms, hand in hand
        for (k in intArrayOf(-1, 1)) m[i].rect(rnd(cx + k * 1.9 * w - 0.6), y + 4, rnd(cx + k * 1.9 * w + 0.4), y + 8)
        val holes = Mask()
        if (open >= 1) holes.cells(rnd(cx) - 1, y + 1, rnd(cx) + 1, y + 1, rnd(cx), y + 2, rnd(cx), y + 1) // a heart cut out
        b.ink(intArrayOf(Ink.SKY, Ink.WHITE, Ink.PINK)[i]) { b.shade(m[i].cut(holes), if (hop > 0) 0.9 else 0.65, holes, over = i == 1) }
    }
}

// ---------- hand: a thumb goes up --------------------------------------------------------------------------------------------------

private val THUMB_S = listOf("..##..", "..##..", "..##..", "######", "###...", "######", "######")

private fun thumbS(b: Buf, t: Double) {
    val k = if ((t % 700) < 350) 0 else 1
    b.sprite(THUMB_S, 9, k, 0.8)
    b.tint(Ink.BLUE) { x, y -> x == 9 && y < 9 }
    if (k == 0) b.ink(Ink.YELLOW) { b.put(15, 1, 0.9); b.put(8, 1, 0.9); b.put(7, 3, 0.6); b.put(17, 3, 0.6) }
}

private fun thumb(b: Buf, t: Double) {
    val dy = rnd(13 * (1 - ease(t / 260)))
    val pop = t >= 480
    val fist = box(8, 10, 20, 21)
    val holes = Mask()
    for (y in intArrayOf(13, 16, 19)) holes.rect(13, y, 20, y) // between the fingers
    holes.rect(12, 11, 12, 20)
    val stick = if (pop) (if (t < 560) 2 else if (t < 640) 5 else 4) else 10
    if (pop) fist.add(Mask().seg(11.5, stick + 1.0, 10.0, 12.0, 3.4))
    val h = holes.shift(0, dy)
    b.shade(fist.cut(holes).shift(0, dy), 0.68, h)
    b.ink(Ink.BLUE) { b.front(Mask().rect(3, 11, 6, 22).shift(0, dy), 0.6) }
    b.ink(Ink.WHITE) { b.set(5, 19 + dy, 1.0) }
    if (t > 600) b.ink(Ink.YELLOW) {
        val q = ((t - 600) % 550) / 550
        for (a in doubleArrayOf(-1.1, -0.45, 0.45, 1.1)) {
            val r = 4.5 + 2.5 * q
            b.soft(11.5 + r * sin(a), 7 - r * cos(a), 11.5 + (r + 1.6) * sin(a), 7 - (r + 1.6) * cos(a), 0.95 * (1 - 0.7 * q))
        }
    }
}

// ---------- hand: the horns: rock ---------------------------------------------------------------------------------------------------

private val HORNS_S = listOf("#...#", "#...#", "#.#.#", "#####", "#####", ".###.", ".###.")

private fun hornsS(b: Buf, t: Double) {
    val k = tk(t, 250.0) % 2
    b.sprite(HORNS_S, 10, k, 0.8)
    b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { b.put(12 + s * (4 + k), 2, 0.9); b.put(12 + s * (5 + k), 4, 0.6) } }
}

private fun horns(b: Buf, t: Double) {
    val up = rnd(12 * (1 - ease(t / 240)))
    val beat = t >= 350 && ((t - 350) % 400) < 130
    val dy = up + (if (beat) 1 else 0)
    val h = Mask().add(box(6, 12, 18, 20)).rect(6, 3, 8, 13).rect(16, 5, 18, 13).rect(9, 20, 15, 24)
    for (x in intArrayOf(6, 8)) h[x, 3] = false
    for (x in intArrayOf(16, 18)) h[x, 5] = false
    b.shade(h.shift(0, dy), 0.6)
    // the two folded fingers, the thumb laid across them
    b.front(box(9, 9, 11, 14).shift(0, dy), 0.75)
    b.front(box(13, 9, 15, 14).shift(0, dy), 0.75)
    b.front(Mask().seg(7.0, 17.0, 14.5, 15.5, 2.8).shift(0, dy), 0.85)
    b.ink(Ink.INDIGO) { b.shade(Mask().rect(8, 21, 16, 23).shift(0, dy), 0.35, over = true) }
    b.ink(Ink.WHITE) { for (x in 9..15 step 2) b.set(x, 22 + dy, 1.0) }
    if (t < 350) return
    // a bolt either side on every beat
    val q = ((t - 350) % 400) / 400
    b.ink(Ink.YELLOW) {
        val z = listOf(0 to 0, -1 to 1, -1 to 2, 0 to 3, 0 to 4, -1 to 5, -1 to 6)
        for ((x, y) in z) { b.put(3 + x, 9 + y, 1 - 0.8 * q); b.put(21 - x, 9 + y, 1 - 0.8 * q) }
        if (beat) { b.put(12, 2, 1.0); b.put(12, 4, 0.8); b.put(10, 3, 0.6); b.put(14, 3, 0.6) }
    }
}

// ---------- eyes: a cat's eyes open in the dark ------------------------------------------------------------------------------------

private fun catEyesS(b: Buf, t: Double) {
    val u = t % 1600
    b.pen = Ink.LIME
    if (u in 1300.0..1420.0) { for (x0 in intArrayOf(6, 14)) for (x in x0..x0 + 4) b.put(x, 4, 0.6); return }
    val look = if (u < 500) 0 else if (u < 900) -1 else 1
    for (x0 in intArrayOf(6, 14)) {
        for (x in x0 + 1..x0 + 3) { b.put(x, 2, 0.6); b.put(x, 6, 0.6) }
        for (y in 3..5) for (x in x0..x0 + 4) if (x != x0 + 2 + look) b.put(x, y, 0.85)
    }
}

private fun catEyes(b: Buf, t: Double) {
    val open = when { t < 120 -> 0.12; t < 380 -> 0.45; t in 900.0..980.0 -> 0.15; else -> 1.0 }
    val look = when { t < 450 -> 0; t < 680 -> -2; t < 900 -> 2; else -> 0 }
    val wide = t >= 980 // it has seen you
    // the head, barely there
    if (t > 380) b.ink(Ink.INDIGO) {
        val head = Mask().ellipse(12.0, 14.0, 11.6, 9.5).poly(1.5, 11.0, 2.5, 1.0, 9.5, 6.0).poly(22.5, 11.0, 21.5, 1.0, 14.5, 6.0)
        Grid.each { x, y -> if (head[x, y] && !(head[x - 1, y] && head[x + 1, y] && head[x, y - 1] && head[x, y + 1])) b.put(x, y, 0.22 * up(t, 380.0, 400.0)) }
        for (s in intArrayOf(-1, 1)) for (k in 0..1) b.soft(12.0 + s * 4, 18.5 + k, 12.0 + s * 8, 18.0 + k * 2.2, 0.28 * up(t, 500.0, 400.0))
    }
    for (s in intArrayOf(-1, 1)) {
        val cx = 12 + s * 5.6
        // almonds, their outer corners up
        val eye = mask { x, y ->
            val u = (x - cx) / 4.6
            abs(u) < 1 && abs(y - 12.0 + s * u * 1.6) <= 4.2 * open * (1 - u * u).pow(0.8) + 0.2
        }
        b.ink(Ink.LIME) { b.shade(eye, 0.85) }
        if (open < 0.3) continue
        val px = cx + look
        val pupil = if (wide) mask { x, y -> hypot(x - px, (y - 12.0) * 0.8) <= 2.3 } else mask { x, y -> abs(x - rnd(px)) <= 0 && abs(y - 12) <= 3 }
        Grid.each { x, y -> if (pupil[x, y] && eye[x, y]) b.set(x, y, 0.0) }
        b.ink(Ink.WHITE) { b.set(rnd(px) - 1, 10, 1.0) }
    }
    if (wide) b.ink(Ink.PINK) { for ((x, y) in listOf(11 to 17, 12 to 17, 13 to 17, 12 to 18)) b.put(x, y, 0.7) }
}

// ---------- eyes: somebody looks through the keyhole -------------------------------------------------------------------------------

private fun keyholeS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { for (y in 0..7) for (x in 8..16) if (!((x == 8 || x == 16) && (y == 0 || y == 7))) b.put(x, y, 0.5) }
    for ((x, y) in listOf(11 to 1, 12 to 1, 13 to 1, 10 to 2, 11 to 2, 12 to 2, 13 to 2, 14 to 2, 10 to 3, 11 to 3, 12 to 3, 13 to 3, 14 to 3, 11 to 4, 12 to 4, 13 to 4, 12 to 5, 11 to 6, 12 to 6, 13 to 6)) b.set(x, y, 0.0)
    val u = t % 1500
    if (u < 1350) b.ink(Ink.CYAN) { val x = if (u < 450) 11 else if (u < 900) 13 else 12; b.set(x, 2, 1.0); b.set(x, 3, 1.0) }
}

private fun keyhole(b: Buf, t: Double) {
    val s = pop(t)
    val plate = box(rnd(12 - 7.6 * s), rnd(12 - 10.6 * s), rnd(12 + 7.6 * s), rnd(12 + 10.6 * s))
    val hole = if (t < 140) Mask() else Mask().circle(12.0, 9.0, 4.9).poly(10.4, 12.0, 13.6, 12.0, 15.4, 20.0, 8.6, 20.0)
    b.ink(Ink.AMBER) {
        b.shade(plate.cut(hole), 0.6, hole)
        if (t >= 140) for ((x, y) in listOf(6 to 3, 18 to 3, 6 to 21, 18 to 21)) b.set(x, y, 0.15) // screws
    }
    if (t < 300) return
    // the eye comes up to it, looks round, blinks
    val come = ease((t - 300) / 250)
    if (t in 1080.0..1190.0) { b.ink(Ink.SKIN) { for (x in 8..16) b.put(x, 9, 0.8) }; return }
    val dx = when { t < 650 -> 0.0; t < 860 -> -1.8; t < 1080 -> 1.8; else -> 0.0 }
    Grid.each { x, y ->
        if (!hole[x, y] || y > 13) return@each
        val d = hypot(x - 12 - dx, y - 9.0)
        val inEye = abs(y - 9.0) <= 4.2 * come * (1 - ((x - 12.0) / 6.2).pow(2))
        if (!inEye) return@each
        when {
            d <= 1.1 -> b.set(x, y, 0.0)
            d <= 2.5 -> b.ink(Ink.CYAN) { b.set(x, y, 0.65) }
            else -> b.ink(Ink.WHITE) { b.set(x, y, 0.95) }
        }
    }
    b.ink(Ink.WHITE) { b.set(rnd(11 + dx), 8, 1.0) }
}

// ---------- ear: a gramophone sings ------------------------------------------------------------------------------------------------

private val NOTE_S = listOf(".##", ".#.", ".#.", "##.", "##.")
private val GRAM_S = listOf("....##", "..####", ".#.###", "#...##", "#.....", "#####.", "#####.")

private fun gramophoneS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { b.sprite(GRAM_S, 7, 17, 0.7) }
    b.tint(Ink.BROWN) { x, y -> y >= 22 && x in 6..12 }
    for (j in 0..1) { val q = (t / 900 + j * 0.5) % 1.0; b.ink(if (j == 0) Ink.CYAN else Ink.PINK) { b.dot(14 + 4 * q, 19 - 1.5 * sin(q * PI), 0.95 * (1 - 0.6 * q)); b.dot(14 + 4 * q, 20 - 1.5 * sin(q * PI), 0.95 * (1 - 0.6 * q)) } }
}

private fun gramophone(b: Buf, t: Double) {
    val s = pop(t)
    val beat = t > 350 && ((t - 350) % 400) < 130
    b.ink(Ink.BROWN) { b.shade(box(rnd(11 - 8 * s), 18, rnd(11 + 8 * s), 22), 0.6) }
    b.ink(Ink.AMBER) { for (x in 5..17 step 3) b.set(x, 20, 0.95) }
    b.ink(Ink.VIOLET) { for (x in 4..18) b.set(x, 17, if (Math.floorMod(x - tk(t, 60.0), 5) == 0) 0.9 else 0.35) } // the record, edge on
    if (t < 140) return
    // the horn: from the needle up into a wide flower of brass
    b.ink(Ink.SILVER) { b.shade(Mask().seg(6.0, 16.0, 4.6, 12.0, 1.4).seg(4.6, 12.0, 7.0, 9.6, 1.4), 0.75, over = true) }
    b.ink(Ink.AMBER) { b.shade(Mask().poly(6.0, 9.0, 7.6, 11.0, 14.0, 14.0, 12.0, 3.0), 0.45, over = true) }
    val r = if (beat) 7.0 else 6.3
    val petals = mask { x, y -> hypot(x - 14.5, y - 8.0) <= r - 0.7 * abs(sin(atan2(y - 8.0, x - 14.5) * 4)) }
    val throat = Mask().circle(14.5, 8.0, 1.8)
    b.ink(Ink.AMBER) {
        b.front(petals.cut(throat), 0.8, throat)
        Grid.each { x, y -> if (petals[x, y] && abs(sin(atan2(y - 8.0, x - 14.5) * 4)) > 0.86) b.set(x, y, 0.28) } // the seams
    }
    for (i in throat.m.indices) if (throat.m[i]) b.a[i] = 0f
    if (t < 400) return
    for (j in 0..2) {
        val q = ((t - 400) / 900 + j / 3.0) % 1.0
        if (t - 400 < j * 300) continue
        b.ink(intArrayOf(Ink.CYAN, Ink.PINK, Ink.LIME)[j]) { val n = mask { x, y -> NOTE_S.getOrNull(y - rnd(13 - 13 * q))?.getOrNull(x - (if (j == 1) 3 else 20) - rnd(sin(q * 7))) == '#' }; b.front(n, 0.95) }
    }
}

// ---------- voice: a voice message plays -------------------------------------------------------------------------------------------

private val BARS = intArrayOf(1, 2, 1, 2, 0, 2, 1)

private fun voiceNoteS(b: Buf, t: Double) {
    val q = (t % 1500) / 1500 * 7
    b.ink(Ink.GREEN) { for ((x, y) in listOf(5 to 18, 5 to 19, 5 to 20, 5 to 21, 5 to 22, 6 to 19, 6 to 20, 6 to 21, 7 to 20)) b.put(x, y, 0.9) }
    for (i in 0 until 6) { val h = intArrayOf(0, 1, 2, 1, 2, 0)[i]; for (y in 20 - h..20 + h) b.ink(if (i < q) Ink.WHITE else Ink.GREEN) { b.put(9 + i * 2, y, if (i < q) 1.0 else 0.35) } }
}

private fun voiceNote(b: Buf, t: Double) {
    val s = pop(t)
    val play = t >= 420
    val body = box(rnd(12 - 11 * s), rnd(11 - 5 * s), rnd(12 + 11 * s), rnd(11 + 5 * s))
    if (t >= 140) body.poly(17.0, 16.0, 21.0, 16.0, 21.0, 20.0)
    val inner = if (t < 140) Mask() else box(3, 8, 21, 14)
    // the bubble: a lit frame, the message in its dark middle
    b.shade(body.cut(inner), 0.6, inner)
    b.tint(Ink.GREEN) { _, _ -> true }
    if (t < 140) return
    b.ink(Ink.WHITE) {
        if (!play) b.shade(Mask().poly(4.0, 8.4, 4.0, 13.6, 7.6, 11.0), 0.95, over = true)
        else for (y in 9..13) { b.set(4, y, 0.95); b.set(6, y, 0.95) }
        if (t in 420.0..520.0) b.ring(5.0, 11.0, 3.4, 1.0, 0.7)
    }
    val q = up(t, 450.0, 1100.0) * 7
    for (i in 0 until 7) {
        val on = play && i < q
        val live = on && i + 1 >= q // the one sounding now moves
        val h = min(2, BARS[i] + (if (live && tk(t, 70.0) % 2 == 0) 1 else 0))
        b.ink(if (on) Ink.CYAN else Ink.SILVER) { for (y in 11 - h..11 + h) b.set(8 + i * 2, y, if (on) 1.0 else 0.3) }
    }
    if (t > 1500) b.ink(Ink.RED) { b.sprite(HEART_3, 5, 18, 1.0) }
}

// ---------- voice: a high note breaks a glass --------------------------------------------------------------------------------------

private fun shatterS(b: Buf, t: Double) {
    val u = t % 1500
    val dx = if (u > 400 && u < 950) (if (tk(u, 60.0) % 2 == 0) 1 else 0) else 0
    b.pen = Ink.ICE
    if (u < 950) {
        for (y in 1..3) { b.put(10 + dx, y, 0.8); b.put(14 + dx, y, 0.8) }
        for (x in 11..13) b.put(x + dx, 4, 0.8)
        b.put(12 + dx, 5, 0.6); b.put(12 + dx, 6, 0.6)
        if (u > 650) b.ink(Ink.WHITE) { b.put(12 + dx, 2, 1.0); b.put(13 + dx, 3, 1.0) }
    } else { val q = (u - 950) / 550; for (k in 0 until 8) { val a = k * TAU / 8 + 0.2; b.dot(12 + (2 + 5 * q) * cos(a), 3 + (1 + 3 * q) * sin(a), 0.95 * (1 - 0.5 * q)) } }
    for (x in 10..14) b.put(x, 7, 0.7)
    b.pen = Ink.VIOLET
    if (u < 950) for (j in 0..1) { val q = (u / 400 + j * 0.5) % 1.0; for (s in intArrayOf(-1, 1)) for (y in 2..4) b.dot(12 + s * (9 - 4 * q), y.toDouble(), 0.4 + 0.5 * q) }
}

private fun shatter(b: Buf, t: Double) {
    val s = pop(t)
    val broke = t >= 1000
    val amp = up(t, 350.0, 600.0)
    val dx = if (!broke && amp > 0) rnd(1.3 * amp * sin(t / 13)) else 0
    val gx = 15.0
    val bowl = mask { x, y -> y in 3..12 && abs(x - gx) <= 4.8 * s * (1 - max(0.0, (y - 7.0) / 5.6).pow(2)).coerceAtLeast(0.0).pow(0.5) }
    val stem = Mask().rect(15, 13, 15, 19).rect(11, 20, 19, 20).rect(13, 19, 17, 19)
    b.pen = Ink.ICE
    if (!broke) {
        val edge = mask { x, y -> bowl[x, y] && (!bowl[x - 1, y] || !bowl[x + 1, y] || !bowl[x, y + 1]) }
        val wine = mask { x, y -> bowl[x, y] && !edge[x, y] && y >= 7 + rnd(amp * sin(t / 30 + x)) }
        b.shade(edge.shift(dx, 0), 0.85)
        b.ink(Ink.ROSE) { b.shade(wine.shift(dx, 0), 0.4) }
        b.shade(stem, 0.7)
        // the crack grows
        if (t > 700) b.ink(Ink.WHITE) { listOf(12 to 4, 13 to 5, 13 to 6, 14 to 7, 15 to 7, 15 to 8, 16 to 9, 15 to 10, 16 to 11).take(tk(t - 700, 32.0)).forEach { (x, y) -> b.set(x + dx, y, 1.0) } }
        b.pen = Ink.VIOLET
        for (j in 0..2) {
            val q = (t / 420 + j / 3.0) % 1.0
            Grid.each { x, y -> if (x < 9 && abs(y - 8.0) < 6.5) { val c = clamp(1.1 - abs(hypot(x + 5.0, y - 8.0) - (4 + q * 10)), 0.0, 1.0); if (c > 0) b.put(x, y, c * (0.35 + 0.55 * amp)) } }
        }
        return
    }
    b.shade(stem, 0.7)
    b.put(14, 12, 0.8); b.put(16, 12, 0.8); b.put(13, 11, 0.7); b.put(17, 10, 0.7)
    val q = (t - 1000) / 700
    for (k in 0 until 16) {
        val a = k * TAU / 16 + hash(k) * 0.4
        val r = 2 + (6 + 7 * hash(k + 40)) * (1 - (1 - q).pow(2))
        val x = gx + r * cos(a)
        val y = 8 + r * sin(a) + 8 * q * q
        b.ink(if (k % 3 == 0) Ink.ROSE else Ink.ICE) { if (k % 2 == 0) b.soft(x, y, x + 1.6 * cos(a + q * 5), y + 1.6 * sin(a + q * 5), 0.95) else b.dot(x, y, 0.95) }
    }
    if (q < 0.15) b.ink(Ink.WHITE) { b.disc(gx, 8.0, 3.5, 0.9) }
}

// ---------- name: a spray can leaves its tag on a wall -----------------------------------------------------------------------------

/** The tag: a W-like scrawl with an underline, in the order it is sprayed. */
private val TAG = listOf(3.0 to 8.0, 5.5 to 14.0, 8.0 to 9.0, 10.5 to 14.0, 13.0 to 7.0, 16.0 to 8.0, 14.0 to 11.0, 17.0 to 14.0, 19.0 to 16.0, 11.0 to 17.5, 4.0 to 17.0)

private fun along(pts: List<Pair<Double, Double>>, q: Double): Pair<Double, Double> {
    val len = (1 until pts.size).map { hypot(pts[it].first - pts[it - 1].first, pts[it].second - pts[it - 1].second) }
    var d = q * len.sum()
    for ((i, l) in len.withIndex()) {
        if (d <= l || i == len.lastIndex) { val k = clamp(d / l, 0.0, 1.0); return pts[i].first + (pts[i + 1].first - pts[i].first) * k to pts[i].second + (pts[i + 1].second - pts[i].second) * k }
        d -= l
    }
    return pts.last()
}

private fun sprayS(b: Buf, t: Double) {
    val x = 5 + min(1.0, (t % 1600) / 1150) * 12
    for (k in 5..rnd(x)) b.ink(Ink.any(k / 2)) { b.put(k, 21 + (if (k / 2 % 2 == 0) 0 else 1), 0.85) }
    b.ink(Ink.SILVER) { b.dot(x + 1, 17.0, 0.9); for (y in 18..20) { b.dot(x + 1, y.toDouble(), 0.7); b.dot(x + 2, y.toDouble(), 0.5) } }
}

private fun spray(b: Buf, t: Double) {
    // the wall: bricks, dim
    b.ink(Ink.BROWN) { Grid.each { x, y -> if (y % 4 == 3 || (x + (if (y / 4 % 2 == 0) 0 else 3)) % 6 == 0) b.put(x, y, 0.13) } }
    val q = up(t, 180.0, 950.0)
    val n = rnd(q * 60)
    val line = Mask()
    for (i in 0..n) { val (x, y) = along(TAG, i / 60.0); line.circle(x, y, 1.1) }
    if (q > 0) { b.shade(line, 0.9, over = true); Grid.each { x, y -> if (line[x, y]) b.tint(if (y >= 16) Ink.CYAN else Ink.MAGENTA) { px, py -> px == x && py == y } } }
    val (x, y) = along(TAG, q)
    if (q < 1) {
        if (q > 0) for (k in 0 until 5) b.ink(Ink.PINK) { b.put(rnd(x + 5 * (hash(tk(t, 40.0) * 7 + k) - 0.5)), rnd(y + 5 * (hash(tk(t, 40.0) * 5 + k + 9) - 0.5)), 0.6) }
        val cx = rnd(x) + 3
        val cy = rnd(y)
        b.ink(Ink.SILVER) { b.front(Mask().rect(cx, cy + 1, cx + 4, cy + 8), 0.7) }
        b.ink(Ink.MAGENTA) { for (yy in cy + 3..cy + 5) for (xx in cx..cx + 4) b.set(xx, yy, 0.8) }
        b.ink(Ink.WHITE) { for (xx in cx + 1..cx + 3) b.set(xx, cy, 0.5); b.set(cx + 1, cy - 1, 1.0); b.set(cx + 2, cy - 1, 1.0) }
        return
    }
    // a crown over it, the paint runs
    b.ink(Ink.YELLOW) { if (t > 1200) { for ((cx, cy) in listOf(7 to 2, 10 to 1, 13 to 2, 7 to 3, 8 to 4, 9 to 3, 10 to 2, 10 to 3, 11 to 3, 12 to 4, 13 to 3, 7 to 4, 9 to 4, 10 to 4, 11 to 4, 13 to 4)) b.set(cx, cy, 0.95) } }
    val run = rnd(5 * up(t, 1150.0, 450.0))
    b.ink(Ink.CYAN) { for (k in 0..run) { b.put(7, 18 + k, 0.7); if (k <= run - 2) b.put(15, 17 + k, 0.7) } }
}

// ---------- think: a light finds its way out of a maze -----------------------------------------------------------------------------

private const val MZ = 6

/** A maze of [MZ] x [MZ] rooms: the open doors between rooms, and the way from the left side to the right. */
private val MAZE: Pair<Set<Pair<Int, Int>>, List<Int>> by lazy { (1L..200L).map(::digMaze).first { it.second.size in 15..17 } }

private fun digMaze(seed: Long): Pair<Set<Pair<Int, Int>>, List<Int>> {
    val r = java.util.Random(seed)
    val doors = HashSet<Pair<Int, Int>>()
    val from = IntArray(MZ * MZ) { -2 }
    val stack = ArrayDeque<Int>()
    val start = 3 * MZ
    from[start] = -1
    stack.addLast(start)
    while (stack.isNotEmpty()) {
        val c = stack.last()
        val x = c % MZ
        val y = c / MZ
        val next = listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1).filter { (a, d) -> a in 0 until MZ && d in 0 until MZ && from[d * MZ + a] == -2 }
        if (next.isEmpty()) { stack.removeAt(stack.lastIndex); continue }
        val (a, d) = next[r.nextInt(next.size)]
        val n = d * MZ + a
        from[n] = c
        doors += min(c, n) to max(c, n)
        stack.addLast(n)
    }
    val way = ArrayList<Int>()
    var c = 2 * MZ + MZ - 1
    while (c >= 0) { way += c; c = from[c] }
    return doors to way.reversed()
}

private fun mazeS(b: Buf, t: Double) {
    // a meander under the word, a light running along it
    val path = ArrayList<Pair<Int, Int>>()
    for (k in 0..3) { val x = 4 + k * 4; for (y in 21 downTo 18) path += x to y; path += x + 1 to 18; for (y in 18..21) path += x + 2 to y; path += x + 3 to 21 }
    for ((x, y) in path) b.put(x, y, 0.28)
    val n = tk(t, 45.0) % (path.size + 6)
    b.ink(Ink.YELLOW) { for (k in 0..4) path.getOrNull(n - k)?.let { (x, y) -> b.put(x, y, 1.0 - 0.15 * k) } }
}

private fun maze(b: Buf, t: Double) {
    val (doors, way) = MAZE
    val shown = up(t, 0.0, 220.0) * 17
    fun wall(x: Int, y: Int): Boolean {
        val px = x - 3
        val py = y - 3
        if (px !in 0..18 || py !in 0..18) return false
        val mx = px % 3 == 0
        val my = py % 3 == 0
        if (mx && my) return true
        if (!mx && !my) return false
        val cx = px / 3
        val cy = py / 3
        if (mx) { // between (cx-1) and cx
            if (cx == 0) return cy != 3
            if (cx == MZ) return cy != 2
            return (cy * MZ + cx - 1 to cy * MZ + cx) !in doors
        }
        if (cy == 0 || cy == MZ) return true
        return ((cy - 1) * MZ + cx to cy * MZ + cx) !in doors
    }
    b.ink(Ink.BLUE) { Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= shown && wall(x, y)) b.put(x, y, 0.42) } }
    if (t < 220) return
    val pts = listOf(1.5 to 13.5) + way.map { 4.5 + (it % MZ) * 3 to 4.5 + (it / MZ) * 3 } + listOf(23.5 to 10.5)
    val q = up(t, 260.0, 1000.0)
    for (k in 0..rnd(q * 90)) {
        val (x, y) = along(pts, k / 90.0)
        b.ink(Ink.AMBER) { for (dx in 0..1) for (dy in 0..1) b.put(floor(x).toInt() + dx, floor(y).toInt() + dy, 0.6) }
    }
    val (x, y) = along(pts, q)
    b.ink(Ink.YELLOW) { for (dx in 0..1) for (dy in 0..1) b.set(floor(x).toInt() + dx, floor(y).toInt() + dy, 1.0) }
    if (q >= 1) { // out: the whole way lights
        val on = tk(t - 1260, 130.0) % 2 == 0
        for (k in 0..90) { val (wx, wy) = along(pts, k / 90.0); b.ink(Ink.YELLOW) { for (dx in 0..1) for (dy in 0..1) b.set(floor(wx).toInt() + dx, floor(wy).toInt() + dy, if (on) 1.0 else 0.7) } }
    }
}

// ---------- think: a brain, thoughts flash through its folds, then all of it lights ------------------------------------------------

private val BRAIN_S = listOf("..##.##..", ".#.##.##.", "##.#.##.#", "#.##.#.##", ".##.###..", "....##...")

private val FOLDS = listOf(
    listOf(2 to 12, 6 to 11, 8 to 13, 13 to 13, 17 to 11), listOf(13 to 2, 12 to 5, 14 to 7, 13 to 10), listOf(6 to 5, 8 to 7, 7 to 9, 9 to 10),
    listOf(17 to 4, 17 to 7, 20 to 9), listOf(8 to 16, 11 to 15, 14 to 16), listOf(19 to 12, 21 to 13), listOf(10 to 3, 9 to 5),
)

private fun brainS(b: Buf, t: Double) {
    val k = tk(t, 140.0)
    b.ink(Ink.PINK) { b.sprite(BRAIN_S, 8, 1, 0.6) }
    b.ink(Ink.YELLOW) { val (x, y) = listOf(10 to 1, 14 to 2, 9 to 3, 12 to 4, 15 to 3, 11 to 2)[k % 6]; b.plus(x, y, 1.0) }
}

private fun brain(b: Buf, t: Double) {
    val s = pop(t)
    fun c(m: Mask, x: Double, y: Double, r: Double) = m.circle(12 + (x - 12) * s, 11 + (y - 11) * s, r * s)
    val body = Mask()
    for ((x, y, r) in listOf(Triple(6.5, 10.5, 5.3), Triple(10.5, 7.6, 5.6), Triple(15.5, 7.8, 5.6), Triple(19.0, 11.5, 4.6), Triple(12.0, 12.5, 5.4), Triple(8.0, 13.5, 3.6))) c(body, x, y, r)
    val holes = Mask()
    if (t >= 140) for (f in FOLDS) for (i in 1 until f.size) holes.seg(f[i - 1].first.toDouble(), f[i - 1].second.toDouble(), f[i].first.toDouble(), f[i].second.toDouble(), 1.0)
    val idea = t >= 1050
    b.ink(if (idea) Ink.YELLOW else Ink.PINK) {
        b.shade(body.cut(holes), if (idea) 0.95 else 0.58, holes)
    }
    if (t < 140) return
    b.ink(Ink.ROSE) {
        val small = Mask().ellipse(17.5, 18.0, 3.6, 2.4)
        b.front(small, 0.5)
        for (x in 14..20 step 2) for (y in 16..20) if (small[x, y]) b.set(x, y, 0.2)
        b.front(Mask().poly(11.6, 18.0, 14.4, 18.0, 14.6, 23.0, 12.6, 23.0), 0.5)
    }
    // sparks run along the folds, faster and faster
    if (!idea) for ((i, f) in FOLDS.withIndex()) {
        val q = ((t - 200) / (520.0 - 0.28 * t) + i * 0.37) % 1.0
        if (t < 250 + i * 60) continue
        val (x, y) = along(f.map { it.first.toDouble() to it.second.toDouble() }, q)
        b.ink(Ink.CYAN) { b.set(rnd(x), rnd(y), 1.0); val (x1, y1) = along(f.map { it.first.toDouble() to it.second.toDouble() }, max(0.0, q - 0.2)); b.set(rnd(x1), rnd(y1), 0.6) }
    }
    else if (t < 1400) b.ink(Ink.YELLOW) { val q = (t - 1050) / 350; b.ring(12.0, 11.0, 9 + 5 * q, 1.0, 0.8 * (1 - q)) }
}

// ---------- believe: a compass: the needle swings about, finds its way and shines ----------------------------------------------------

private fun compassS(b: Buf, t: Double) { // a little needle over the word swings, steadies and lights its mark
    val u = t % 1700
    val a = if (u < 800) 1.3 * cos(u / 110) * (1 - u / 800) else 0.0
    val sure = u >= 800
    b.ink(Ink.AMBER) { b.ring(12.0, 4.0, 3.6, 0.8, 0.45) }
    b.ink(Ink.WHITE) { b.soft(12.0, 4.0, 12 - 2.2 * sin(a), 4 + 2.2 * cos(a), 0.6) }
    b.ink(Ink.RED) { b.soft(12.0, 4.0, 12 + 2.4 * sin(a), 4 - 2.4 * cos(a), 1.0) }
    if (sure) b.ink(Ink.YELLOW) { val v = 1 - up(u, 1100.0, 600.0); b.put(6, 3, 0.8 * v); b.put(18, 3, 0.8 * v); b.put(7, 1, 0.6 * v); b.put(17, 1, 0.6 * v) }
}

private fun compass(b: Buf, t: Double) {
    val s = pop(t)
    val sure = t >= 1000
    // the needle swings about, less and less, and stays on the way
    val a = 0.7 + (if (sure) 0.0 else 2.4 * cos(t / 135) * (1 - t / 1000))
    b.ink(Ink.AMBER) { b.shade(mask { x, y -> hypot(x - 12.0, y - 12.0) in 8.7 * s..11.2 * s }, 0.65) }
    if (t < 140) return
    b.ink(Ink.BLUE) { Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) < 8.2) b.put(x, y, if (sure) 0.2 else 0.1) } }
    b.ink(Ink.WHITE) { for ((x, y) in listOf(12 to 5, 19 to 12, 12 to 19, 5 to 12)) b.set(x, y, 0.8) } // north, east, south, west
    fun half(sgn: Int) = mask { x, y ->
        val along = sgn * ((x - 12) * sin(a) - (y - 12) * cos(a))
        val off = abs((x - 12) * cos(a) + (y - 12) * sin(a))
        along in 0.0..7.6 && off <= 2.3 * (1 - along / 7.9)
    }
    b.ink(Ink.SILVER) { b.shade(half(-1), 0.55, over = true) }
    b.ink(Ink.RED) { b.shade(half(1), if (sure && tk(t, 160.0) % 2 == 0) 1.0 else 0.85, over = true) }
    b.set(12, 12, 0.0)
    // the way lights up on the rim where it points
    if (sure) {
        val x = 12 + 10.0 * sin(a)
        val y = 12 - 10.0 * cos(a)
        b.ink(Ink.WHITE) { b.disc(x, y, 1.3, 1.0) }
    }
}

// ---------- believe: a step into the void, and a stone lights under the foot -------------------------------------------------------

private fun leapS(b: Buf, t: Double) {
    val u = t % 2000
    val n = min(4, tk(u, 400.0))
    val q = u % 400 / 400
    for (i in 0..4) if (i <= n) b.ink(Ink.CYAN) { for (x in 4 + i * 4 - 1..4 + i * 4 + 1) b.put(x, 22, if (i == n) 1.0 else 0.4) }
    val x = 4.0 + n * 4 - 4 * (1 - min(1.0, q * 1.8)) * (if (n == 0) 0 else 1)
    val y = 21 - (if (n > 0) 1.5 * sin(min(1.0, q * 1.8) * PI) else 0.0)
    b.ink(Ink.SKIN) { b.dot(x, y - 3.0, 1.0); b.dot(x, y - 4.0, 0.7) }
    b.ink(Ink.WHITE) { for (d in -1..1) b.dot(x + d, y - 2, 0.8); b.dot(x, y - 1, 0.8); b.dot(x - 1, y, 0.7); b.dot(x + 1, y, 0.7) }
}

private fun leap(b: Buf, t: Double) {
    // two cliffs, a gulf between them
    b.ink(Ink.BROWN) {
        b.shade(mask { x, y -> y >= 17 && x <= 5 - (y - 17) / 3 }, 0.55)
        b.shade(mask { x, y -> y >= 17 && x >= 19 + (y - 17) / 3 }, 0.55)
    }
    val start = 250.0
    val per = 230.0
    val xs = doubleArrayOf(3.0, 8.0, 12.0, 16.0, 20.0)
    val k = if (t < start) 0 else min(4, tk(t - start, per) + 1)
    val q = if (t < start || t >= start + 4 * per) 1.0 else ((t - start) % per) / per
    // a stone comes up to light under each step
    for (i in 1..3) if (k > i || (k == i && q > 0.45)) {
        val fresh = k == i
        val st = Mask().rect(xs[i].toInt() - 1, 17, xs[i].toInt() + 1, 18).cells(xs[i].toInt(), 19)
        b.ink(Ink.CYAN) { b.shade(st, if (fresh) 1.0 else 0.6); if (fresh) b.ring(xs[i], 18.0, 2.2 + q, 0.7, 0.3) }
    }
    val x = if (k == 0) xs[0] else xs[k - 1] + (xs[k] - xs[k - 1]) * ease(q)
    val y = 16 - (if (k > 0 && q < 1) 2.2 * sin(q * PI) else 0.0)
    val stride = if (k > 0 && q < 1) 2.6 * sin(q * PI) else 0.6
    val done = t > start + 4 * per + 60
    b.ink(Ink.BLUE) { b.shade(Mask().seg(x, y - 5, x - stride, y, 1.6).seg(x, y - 5, x + stride, y, 1.6), 0.65, over = true) }
    b.ink(Ink.WHITE) {
        val arm = if (done) -4.0 else 1.0
        b.shade(Mask().seg(x, y - 9, x, y - 5, 2.6).seg(x, y - 8.5, x - 3.4, y - 8 + arm, 1.2).seg(x, y - 8.5, x + 3.4, y - 8 + arm, 1.2), 0.75, over = true)
    }
    b.ink(Ink.SKIN) { b.shade(Mask().circle(rnd(x).toDouble(), rnd(y - 11.5).toDouble(), 1.6), 0.95, over = true) }
    b.ink(Ink.YELLOW) { for ((i, p) in listOf(5 to 5, 11 to 3, 8 to 8, 15 to 6).withIndex()) b.put(p.first, p.second, 0.25 + 0.35 * max(0.0, sin(t / 200 + i * 1.7))) }
}

// ---------- steps: legs in sneakers walk past --------------------------------------------------------------------------------------

private val SHOE_S = listOf("##...", "####.", "#####")

private fun walkS(b: Buf, t: Double) {
    for (i in 0..1) {
        val q = (t / 700 + i * 0.5) % 1.0
        val (x, y) = if (q < 0.5) 12 + 8 * (0.5 - 2 * q) to 0.0 else 12 + 8 * (2 * q - 1.5) to 2.2 * sin((q - 0.5) * TAU)
        b.ink(if (i == 0) Ink.RED else Ink.CYAN) { b.sprite(SHOE_S, rnd(x) - 2, 20 - rnd(y), 0.85) }
    }
    b.ink(Ink.SILVER) { for (x in 6..18) b.put(x, 23, if (Math.floorMod(x + tk(t, 45.0), 5) < 2) 0.5 else 0.15) }
}

private fun walk(b: Buf, t: Double) {
    b.ink(Ink.SILVER) { for (x in 0 until 25) { b.put(x, 21, if (Math.floorMod(x + tk(t, 45.0), 8) < 5) 0.5 else 0.2); if (Math.floorMod(x + tk(t, 45.0), 11) == 0) b.put(x, 22, 0.5) } }
    for (i in intArrayOf(1, 0)) { // the far leg first
        val q = (t / 760 + i * 0.5) % 1.0
        val stance = q < 0.5
        val x = if (stance) 12 + 14 * (0.5 - 2 * q) else 12 + 14 * (2 * q - 1.5)
        val lift = if (stance) 0.0 else 4.5 * sin((q - 0.5) * TAU)
        val ax = x - 2
        val ay = 16 - lift
        val knee = if (stance) 0.0 else 2.6 * sin((q - 0.5) * TAU)
        val leg = Mask().seg(11.5, -1.0, (11.5 + ax) / 2 + knee + 0.6, 7.5 - lift * 0.4, 4.2).seg((11.5 + ax) / 2 + knee + 0.6, 7.5 - lift * 0.4, ax, ay - 1.5, 3.6)
        val w = wide(leg)
        if (i == 0) for (k in w.m.indices) if (w.m[k]) b.a[k] = 0f
        b.ink(Ink.BLUE) { b.shade(leg, if (i == 0) 0.6 else 0.3, over = true) }
        // the sneaker: white toe and sole, a stripe
        val sx = rnd(ax)
        val sy = rnd(ay)
        val shoe = Mask().rect(sx - 2, sy, sx + 2, sy + 1).rect(sx - 2, sy + 2, sx + 5, sy + 3).cells(sx + 3, sy + 1, sx + 4, sy + 1)
        val sole = Mask().rect(sx - 2, sy + 4, sx + 6, sy + 4).cells(sx + 6, sy + 3, sx + 5, sy + 2)
        b.ink(if (i == 0) Ink.RED else Ink.ROSE) { if (i == 0) b.front(shoe, 0.85) else b.shade(shoe, 0.45, over = true) }
        b.ink(Ink.WHITE) { b.shade(sole, if (i == 0) 1.0 else 0.5, over = true); b.set(sx + 1, sy + 1, 1.0); b.set(sx + 2, sy + 2, 1.0) }
    }
}

// ---------- wound: a teddy bear gets a bandage round its head and cheers up --------------------------------------------------------

private val BEAR_S = listOf("##...##", "#######", ".#.#.#.", ".##.##.", ".#####.", "..###..")

private fun bearS(b: Buf, t: Double) {
    b.sprite(BEAR_S, 9, 1, 0.6)
    b.tint(Ink.BROWN) { _, y -> y < 8 }
    b.ink(Ink.WHITE) { for ((x, y) in listOf(13 to 1, 14 to 2, 15 to 3)) b.set(x, y, 1.0) }
    val q = (t % 1100) / 1100
    b.ink(Ink.RED) { b.sprite(HEART_3, 18, rnd(5 - 3 * q), 0.95 * (1 - 0.6 * q)); }
}

private fun bear(b: Buf, t: Double) {
    val s = pop(t)
    val well = t >= 950
    val head = Mask().ellipse(12.0, 13.5, 9.4 * s, 8.0 * s)
    val ears = Mask().circle(12 - 7.2 * s, 13.5 - 7.4 * s, 3.3 * s).circle(12 + 7.2 * s, 13.5 - 7.4 * s, 3.3 * s)
    val holes = Mask()
    if (t >= 140) {
        if (well) holes.cells(6, 13, 7, 12, 8, 13, 16, 13, 17, 12, 18, 13) else holes.cells(7, 12, 7, 13, 17, 12, 17, 13)
        holes.cells(11, 15, 12, 15, 13, 15, 12, 16) // the nose
        if (well) holes.cells(9, 17, 10, 18, 11, 19, 12, 18, 13, 19, 14, 18, 15, 17, 12, 19) else holes.cells(10, 19, 11, 18, 12, 18, 13, 18, 14, 19)
    }
    b.ink(Ink.BROWN) {
        b.shade(ears.cut(head), 0.5)
        b.shade(head.cut(holes), 0.58, holes)
    }
    if (t >= 140) b.ink(Ink.CREAM) { Grid.each { x, y -> if (((x - 12.0) / 4.8).pow(2) + ((y - 17.0) / 3.6).pow(2) <= 1 && !holes[x, y]) b.set(x, y, 0.85) } }
    if (!well && t > 200) b.ink(Ink.CYAN) { b.set(7, 14 + min(4, tk(t - 200, 130.0)), 1.0) } // a tear
    // the bandage winds round, over one ear
    val w = up(t, 350.0, 500.0) * 26
    if (w > 0) b.ink(Ink.WHITE) {
        Grid.each { x, y ->
            val d = y - (4.6 + x * 0.36)
            if (x < w && d >= 0 && d < 3.2 && (head[x, y] || holes[x, y] || ears[x, y])) b.set(x, y, if (Math.floorMod(x + y * 2, 5) == 0) 0.7 else 1.0)
        }
        if (w >= 26) b.ink(Ink.RED) { for ((x, y) in listOf(8 to 8, 7 to 8, 9 to 8, 8 to 7, 8 to 9)) b.set(x, y, 0.75) }
    }
}
