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
    Look(Pic.THINK, 7, "счита* посчита* цифр* два четыре count* number* two four", ::sumS, ::sum),
    Look(Pic.THINK, 8, "урок* школ* учи* учу умн* школе school learn* lesson* smart class", ::gradS, ::grad),
    Look(Pic.THINK, 9, "запут* сложн* просто понял понятно ясно clear confus* simple complicated", ::tangleS, ::tangle),
    Look(Pic.EYES, 7, "букв* чита* слеп* blind read* letter*", ::chartS, ::chart),
    Look(Pic.EYES, 8, "бог* судьб* тайн* god fate mystery", ::pyramidS, ::pyramid),
    Look(Pic.EYES, 9, "красив* красот* горд* павлин* beautiful beauty pretty proud", ::peacockS, ::peacock),
    Look(Pic.HAND, 5, "игра* цирк* мяч* лов* play* catch* ball*", ::juggleS, ::juggleBig),
    Look(Pic.HAND, 6, "нажм* жми кнопк* включ* press* push* button*", ::pressS, ::press),
    Look(Pic.HAND, 7, "бей бить удар* бой драк* fight* punch* hit box*", ::gloveS, ::glove),
    Look(Pic.HAND, 8, "кост* кож* больниц* врач* насквозь bone* skin doctor* inside", ::xrayS, ::xray),
    Look(Pic.HAND, 9, "тен* стен* shadow* wall*", ::shadowS, ::shadowDog),
    Look(Pic.EAR, 4, "звон* колокол* bell* ring*", ::bellS, ::bell),
    Look(Pic.EAR, 5, "слон* больш* elephant* big", ::elephantS, ::elephant),
    Look(Pic.EAR, 6, "бас* громк* громч* качает bass loud* boom", ::speakerS, ::speaker),
    Look(Pic.EAR, 7, "звук* трек* студи* sound* track* studio mix*", ::fadersS, ::faders),
    Look(Pic.EAR, 8, "тон* нот* тих* тишин* tone note* quiet silence", ::forkS, ::fork),
    Look(Pic.EAR, 9, "гармон* баян* вальс* двор* деревн* accordion waltz folk village", ::accordionS, ::accordion),
    Look(Pic.SAY, 5, "пиш* напиш* книг* роман* истори* write* wrote story stories book", ::typeS, ::typewriter),
    Look(Pic.SAY, 6, "болта* врать врешь лгать рот talk* lie lies liar mouth", ::crackerS, ::cracker),
    Look(Pic.SAY, 7, "цитат* фраз* quote* phrase*", ::quotesS, ::quotes),
    Look(Pic.SAY, 8, "прием раци* связ* ответь copy over radio answer", ::walkieS, ::walkie),
    Look(Pic.SAY, 9, "стих* поэт* письм* poem* poet* letter*", ::quillS, ::quill),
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

// ==================================================================================================================================
// The second round (15.12.2026): think, eyes, hands, ear and talk up to ten looks, each drawn in another manner: a close-up, a
// scene, a flat icon, thin lines, a shadow on a lit disc, a view from above, big numbers.

/** The whole disc lit evenly: what is drawn on it is cut out dark. */
private fun Buf.lit(v: Double, r: Double = 12.6) = Grid.each { x, y -> if (hypot(x - 12.0, y - 12.0) <= r) put(x, y, v) }

/** [m] cut out of what is lit. */
private fun Buf.dark(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

/** A part of a ring of sound round ([cx], [cy]): where [on] says so. */
private inline fun Buf.arc(cx: Double, cy: Double, r: Double, v: Double, on: (Int, Int) -> Boolean) = Grid.each { x, y ->
    val c = clamp(1.1 - abs(hypot(x - cx, y - cy) - r), 0.0, 1.0)
    if (c > 0 && on(x, y)) put(x, y, v * c)
}

/** The character [c] of the big font with every cell [sc] x [sc]. */
private fun Buf.big(c: Char, x0: Int, y0: Int, sc: Int, v: Double) {
    val g = Font.glyph(c) ?: return
    for (r in g.indices) for (k in g[r].indices) if (g[r][k] == '#') for (i in 0 until sc) for (j in 0 until sc) set(x0 + k * sc + j, y0 + r * sc + i, v)
}

// ---------- think: a sum: 2 + 2, a moment, a huge 4 --------------------------------------------------------------------------------

private fun sumS(b: Buf, t: Double) {
    val u = t % 1800
    val one = { x: Int, c: Char, v: Double -> Small.draw(b, c.toString(), x, 1, v) }
    if (u < 1000) {
        one(7, '2', 0.9)
        b.ink(Ink.SKY) { b.put(12, 2, 0.8); b.put(11, 3, 0.8); b.put(12, 3, 0.8); b.put(13, 3, 0.8); b.put(12, 4, 0.8) }
        one(15, '2', 0.9)
    } else {
        one(11, '4', 1.0)
        val q = (u - 1000) / 800
        b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { b.put(12 + s * (5 + rnd(q * 3)), 2, 0.8 * (1 - q)); b.put(12 + s * (5 + rnd(q * 3)), 5, 0.8 * (1 - q)) } }
    }
}

private fun sum(b: Buf, t: Double) {
    val w = Font.glyph('2')!![0].length * 2
    if (t < 950) {
        b.ink(Ink.WHITE) { b.big('2', 11 - 1 - w, 5, 2, 0.85) }
        if (t >= 120) b.ink(Ink.SKY) { for (d in -1..1) { b.set(12 + d, 12, 1.0); b.set(12, 12 + d, 1.0) } }
        if (t >= 240) b.ink(Ink.WHITE) { b.big('2', 15, 5, 2, 0.85) }
        // it counts: a light runs under the sum
        if (t >= 400) b.ink(Ink.SKY) { for (x in 7..17) b.put(x, 21, if (abs(x - 12 - 5 * sin((t - 400) / 90)) < 1.2) 1.0 else 0.25) }
        return
    }
    val u = t - 950
    val r = 11.5
    b.ink(Ink.YELLOW) {
        if (u >= 80) for (k in 0 until 12) { // rays round it, by turns long and short
            val a = k * TAU / 12 + PI / 12
            val l = if ((k + tk(u, 200.0)) % 2 == 0) 2.6 else 1.2
            b.soft(12 + (r - l) * cos(a), 12 + (r - l) * sin(a), 12 + r * cos(a), 12 + r * sin(a), 0.7)
        }
        val four = Mask()
        val rows = Font.glyph('4')!!
        val sc = if (u < 80) 2 else 3
        val x0 = 12 - rows[0].length * sc / 2
        val y0 = 12 - 7 * sc / 2
        for (y in 0 until 7) for (x in rows[0].indices) if (rows[y][x] == '#') four.rect(x0 + x * sc, y0 + y * sc, x0 + x * sc + sc - 1, y0 + y * sc + sc - 1)
        b.front(four, if (u in 80.0..200.0) 1.0 else 0.8)
    }
}

// ---------- think: a graduate's cap drops on, its tassel swings ----------------------------------------------------------------------

private val CAP_S = listOf("....##....", "..######..", "##########", "..######.#", "...####..#", "...####..#")

private fun gradS(b: Buf, t: Double) {
    val hop = if ((t % 1100) in 500.0..650.0) 1 else 0
    b.ink(Ink.INDIGO) { b.sprite(CAP_S, 7, 1 - hop, 0.75) }
    val k = if (tk(t, 260.0) % 2 == 0) 0 else 1
    b.ink(Ink.AMBER) { b.set(16, 4 - hop, 0.95); b.set(16, 5 - hop, 0.95); b.off16(6 - hop); b.put(16 + k, 6 - hop, 0.95); b.put(16 + k, 7 - hop, 0.95) }
}

private fun Buf.off16(y: Int) { if (y in 0..24) a[y * 25 + 16] = 0f }

private fun grad(b: Buf, t: Double) {
    // it falls, lands with a dip; near the end it is tossed up
    val dy = when {
        t < 260 -> -12 * (1 - (t / 260).pow(2))
        t < 380 -> 1.0
        t > 1000 && t < 1500 -> -3.0 * sin((t - 1000) / 500 * PI)
        else -> 0.0
    }
    val y = rnd(dy)
    b.ink(Ink.INDIGO) {
        b.shade(Mask().rect(6, 12 + y, 18, 18 + y).ellipse(12.0, 18.0 + y, 6.4, 2.2), 0.4)
        b.front(Mask().poly(12.0, 3.0 + y, 23.5, 9.5 + y, 12.0, 16.0 + y, 0.5, 9.5 + y), 0.7)
    }
    val sw = 2.4 * sin(t / 190) * (if (t < 1000) 1 - t / 1500 else 0.9)
    b.ink(Ink.AMBER) {
        for (m in listOf(Mask().seg(12.0, 9.5 + y, 20.0, 11.0 + y, 1.2), Mask().seg(20.0, 11.0 + y, 20.0 + sw * 0.6, 16.0 + y, 1.2))) for (i in m.m.indices) if (m.m[i]) b.set(i % 25, i / 25, 0.95)
        b.front(Mask().poly(19.4 + sw * 0.6, 16.0 + y, 20.6 + sw * 0.6, 16.0 + y, 21.8 + sw, 20.5 + y, 18.2 + sw, 20.5 + y), 0.9)
        b.shade(Mask().circle(12.0, 9.5 + y, 1.2), 1.0, over = true)
    }
}

// ---------- think: a tangle straightens into a clean ring, and it is clear -------------------------------------------------------------

private fun tangleXY(u: Double, q: Double, r: Double): Pair<Double, Double> {
    val k = 0.25 + 0.75 * abs(sin(u * 3.5 + 0.4))
    val mx = k * cos(u * 4 + 0.7) * 1.02
    val my = k * sin(u * 3 + 1.9 * sin(u)) * 1.02
    return r * (mx * (1 - q) + cos(u) * q) to r * (my * (1 - q) + sin(u) * q)
}

private fun tangleS(b: Buf, t: Double) { // a knotted thread over the word pulls straight
    val u = t % 1900
    val q = ease((u - 600) / 450)
    b.ink(Ink.CYAN) {
        for (k in 0..200) {
            val p = k / 200.0
            val a = p * TAU
            b.put(rnd(12 + (p - 0.5) * 13 + (1 - q) * 2.6 * sin(3 * a)), rnd(4 + (1 - q) * 3.0 * cos(3 * a)), 0.75)
        }
    }
    if (q >= 1) b.ink(Ink.WHITE) { b.put(rnd(5 + (u - 1050) / 850 * 14), 4, 1.0) }
}

private fun tangle(b: Buf, t: Double) {
    val q = ease((t - 480) / 480)
    b.ink(if (q < 1) Ink.CYAN else Ink.GREEN) {
        // the end of the thread runs along it while it is knotted
        val head = (t / 480) * TAU
        for (k in 0 until 420) {
            val a = k * TAU / 420
            val (x, y) = tangleXY(a, q, 10.2)
            val near = q < 0.05 && abs(a - head) < 0.25
            b.put(rnd(12 + x), rnd(12 + y), if (near) 1.0 else 0.6 + 0.25 * q)
        }
        if (q >= 1) b.ring(12.0, 12.0, 10.0, 1.4, 0.85)
    }
    if (t < 1020) return
    // a tick, drawn in one stroke
    val p = up(t, 1020.0, 220.0)
    val m = Mask().seg(6.5, 12.5, 6.5 + 4 * min(1.0, p * 3), 12.5 + 4 * min(1.0, p * 3), 2.3)
    if (p > 0.33) m.seg(10.5, 16.5, 10.5 + 7.5 * (p - 0.33) / 0.67, 16.5 - 9 * (p - 0.33) / 0.67, 2.3)
    b.ink(Ink.WHITE) { b.shade(m, 0.95, over = true) }
}

// ---------- eyes: an optician's chart, read row by row, the rows getting smaller -------------------------------------------------------

private val E_S = listOf("###", "#..", "##.", "#..", "###")

private fun chartS(b: Buf, t: Double) { // three letters E over the word, turned, read one after another
    val k = tk(t % 1500, 500.0)
    val down = listOf("#####", "#.#.#", "#.#.#")
    val left = E_S.map { it.reversed() }
    for ((i, e) in listOf(Triple(E_S, 5, 2), Triple(down, 10, 3), Triple(left, 17, 2)).withIndex()) b.ink(if (i == k) Ink.WHITE else Ink.SKY) { b.sprite(e.first, e.second, e.third, if (i == k) 1.0 else 0.4) }
}

private fun chart(b: Buf, t: Double) {
    val s = pop(t)
    val page = box(rnd(12 - 8 * s), rnd(12 - 11 * s), rnd(12 + 8 * s), rnd(12 + 11 * s))
    val ink = Mask()
    if (t >= 140) {
        ink.rect(9, 3, 10, 10).rect(9, 3, 15, 4).rect(9, 6, 14, 7).rect(9, 9, 15, 10) // E
        ink.rect(6, 12, 10, 12).rect(6, 12, 6, 15).rect(8, 12, 8, 15).rect(10, 12, 10, 15) // E lying, legs down
        ink.rect(18, 12, 18, 16).rect(14, 12, 18, 12).rect(14, 14, 18, 14).rect(14, 16, 18, 16) // E turned left
        for ((x, side) in listOf(6 to 0, 11 to 1, 16 to 2)) { // rings with a gap
            ink.rect(x, 18, x + 2, 20); ink[x + 1, 19] = false
            when (side) { 0 -> ink[x + 2, 19] = false; 1 -> ink[x + 1, 18] = false; else -> ink[x, 19] = false }
        }
    }
    page.cut(ink)
    val row = if (t < 250) -1 else min(2, tk(t - 250, 430.0))
    b.ink(Ink.ICE) { b.shade(page, 0.42, ink) }
    if (row < 0) return
    val (y0, y1) = listOf(2 to 11, 11 to 17, 17 to 21)[row]
    for (y in y0..y1) for (x in 0 until 25) if (page[x, y]) b.ink(Ink.WHITE) { b.set(x, y, 0.95) }
    // the pointer comes in from the right
    b.ink(Ink.RED) { val y = (y0 + y1) / 2; for (x in 21..24) b.set(x, y, 1.0); b.set(22, y - 1, 0.8); b.set(22, y + 1, 0.8) }
}

// ---------- eyes: the eye in the pyramid opens, looks round, rays go out ------------------------------------------------------------------

private fun pyramidS(b: Buf, t: Double) {
    b.ink(Ink.AMBER) { for (y in 0..7) { b.put(12 - y, y, 0.7); b.put(12 + y, y, 0.7) }; for (x in 5..19) b.put(x, 7, 0.5) }
    val shut = (t % 1500) < 200
    if (shut) { b.ink(Ink.WHITE) { for (x in 10..14) b.put(x, 5, 0.6) }; return }
    val k = listOf(0, -1, 0, 1)[tk(t, 350.0) % 4]
    b.ink(Ink.WHITE) { for ((x, y) in listOf(10 to 5, 11 to 4, 12 to 4, 13 to 4, 14 to 5, 11 to 6, 12 to 6, 13 to 6)) b.put(x, y, 0.6) }
    b.ink(Ink.CYAN) { b.put(12 + k, 5, 1.0) }
}

private fun pyramid(b: Buf, t: Double) {
    val s = pop(t)
    val body = Mask().poly(12.0, 13 - 12 * s, 12 + 10.6 * s, 13 + 7.6 * s, 12 - 10.6 * s, 13 + 7.6 * s)
    val open = if (t in 1150.0..1270.0) 0.0 else ease((t - 260) / 220)
    val eye = mask { x, y -> val u = (x - 12) / 6.0; abs(u) < 1 && abs(y - 14.0) <= 3.9 * open * (1 - u * u) + (if (open == 0.0) 0.4 else 0.0) }
    val socket = if (t >= 140) wide(eye) else Mask()
    b.ink(Ink.AMBER) { b.shade(Mask().add(body).cut(socket), 0.38, socket) }
    if (open > 0.5) {
        b.ink(Ink.WHITE) { for (y in 9..19) for (x in 5..19) if (eye[x, y]) b.set(x, y, 1.0) }
        val lx = when { t < 600 -> 0.0; t < 850 -> -2.4; t < 1150 -> 2.4; else -> 0.0 }
        Grid.each { x, y ->
            val d = hypot(x - 12 - lx, y - 14.0)
            if (eye[x, y] && d <= 2.3) b.ink(Ink.BLUE) { b.set(x, y, if (d <= 1.5) 0.0 else 0.3) }
        }
    }
    if (t < 480) return
    b.ink(Ink.YELLOW) { // rays off both slopes
        for (sgn in intArrayOf(-1, 1)) for (k in 0..2) {
            val x = 12 + sgn * (3.6 + k * 2.7)
            val y = 3.4 + k * 4.6
            val l = 2.0 + (if ((k + tk(t, 220.0)) % 2 == 0) 2.4 else 0.6)
            b.soft(x + sgn * 1.6, y - 0.9, x + sgn * (1.6 + l), y - 0.9 - l * 0.55, 0.85)
        }
    }
}

// ---------- eyes: a peacock spreads its tail, and every feather has an eye that looks round ------------------------------------------------

private fun peacockS(b: Buf, t: Double) {
    val look = intArrayOf(0, 1, 0, -1)[tk(t, 300.0) % 4]
    for (k in -2..2) {
        val x = 12 + k * 4
        val y = intArrayOf(5, 2, 1, 2, 5)[k + 2]
        b.ink(Ink.GREEN) { for (dx in -1..1) for (dy in -1..1) b.put(x + dx, y + dy, 0.75) }
        b.set(x + look, y, 0.0)
    }
    b.ink(Ink.BLUE) { for (y in 4..7) b.put(12, y, 1.0); b.put(11, 6, 1.0); b.put(13, 6, 1.0); b.put(11, 7, 1.0); b.put(13, 7, 1.0) }
}

/** Where the seven eyes of the open tail are: the middle of each. */
private val TAIL = listOf(19 to 18, 5 to 18, 22 to 11, 2 to 11, 19 to 4, 5 to 4, 12 to 2)

private fun peacock(b: Buf, t: Double) {
    val open = ease(t / 380)
    val look = when { t < 560 -> 0; t < 800 -> -1; t < 1060 -> 1; else -> 0 }
    b.ink(Ink.GREEN) { for ((x, y) in TAIL) b.soft(12.0, 15.0, 12 + (x - 12) * open * 0.7, 15 + (y - 15) * open * 0.7, 0.28) }
    for ((k, p) in TAIL.withIndex()) {
        val x = rnd(12 + (p.first - 12) * open)
        val y = rnd(15 + (p.second - 15) * open)
        b.ink(Ink.GREEN) { b.front(box(x - 2, y - 2, x + 2, y + 2), 0.75) }
        // the eye on it looks round; near the end they blink one after another
        val shut = t > 1080 && abs(t - 1120 - k * 60) < 60
        for (dx in -1..1) for (dy in -1..1) if (!shut || dy == 0) b.set(x + dx, y + dy, 0.0)
        if (!shut) b.ink(Ink.CYAN) { b.set(x + look, y, 1.0) }
    }
    b.ink(Ink.BLUE) {
        b.front(Mask().ellipse(12.0, 20.0, 3.4, 4.6).seg(12.0, 11.0, 12.0, 18.0, 2.6).rect(10, 9, 14, 11), 0.95)
        for (x in intArrayOf(10, 12, 14)) b.set(x, 7, 0.9)
    }
    b.set(11, 10, 0.0); b.set(13, 10, 0.0)
    b.ink(Ink.AMBER) { b.set(12, 11, 1.0); b.set(12, 12, 0.8) }
}

// ---------- hands: they juggle three balls ------------------------------------------------------------------------------------------------------

private val JUGGLE = intArrayOf(Ink.RED, Ink.YELLOW, Ink.CYAN)

/** Where ball [i] of three is at [t] (a throw takes [ms]), from hand to hand [h] high. */
private fun juggle(i: Int, t: Double, ms: Double, half: Double, y0: Double, h: Double): Pair<Double, Double> {
    val p = (t / ms + i * 2 / 3.0) % 2.0
    val q = p % 1.0
    val x = if (p < 1) 12 - half + 2 * half * q else 12 + half - 2 * half * q
    return x to y0 - 4 * h * q * (1 - q)
}

private fun juggleS(b: Buf, t: Double) {
    for (i in 0..2) { val (x, y) = juggle(i, t, 620.0, 5.0, 6.5, 5.5); b.ink(JUGGLE[i]) { b.disc(x, y, 0.8, 0.95) } }
    b.ink(Ink.SKIN) { for (x0 in intArrayOf(5, 15)) { for (x in x0..x0 + 4) b.put(x, 19, 0.7); b.put(x0 + 1, 20, 0.6); b.put(x0 + 2, 20, 0.6); b.put(x0 + 3, 20, 0.6) } }
}

private fun juggleBig(b: Buf, t: Double) {
    for (s in intArrayOf(-1, 1)) {
        // a hand dips as a ball lands in it
        val near = (0..2).any { i -> val (x, y) = juggle(i, t, 560.0, 6.5, 16.0, 13.5); abs(x - 12 - s * 6.5) < 1.6 && y > 13 }
        val y = if (near) 19 else 18
        val hand = Mask()
        for (yy in y - 1..y + 3) for (x in 0..8) {
            val dx = abs(x - 4)
            if (yy >= y + (if (dx <= 2) 1 else 0) && dx <= 4 - max(0, yy - y - 1)) hand[12 + s * 6 + (x - 4), yy] = true
        }
        hand[12 + s * 6 - s * 4, y - 1] = true // the thumb, inside
        b.ink(Ink.SKIN) { b.shade(hand, 0.65) }
        b.ink(Ink.BLUE) { for (x in -1..1) b.set(12 + s * 6 + x, y + 4, 0.6) }
    }
    for (i in 0..2) {
        val (x, y) = juggle(i, t, 560.0, 6.5, 16.0, 13.5)
        b.ink(JUGGLE[i]) { b.front(Mask().circle(x, y, 2.5), 0.85) }
        b.ink(Ink.WHITE) { b.set(rnd(x - 0.8), rnd(y - 0.8), 1.0) }
    }
}

// ---------- hands: a finger presses the big red button --------------------------------------------------------------------------------------------

private fun pressS(b: Buf, t: Double) {
    val down = (t % 900) in 350.0..600.0
    b.ink(Ink.SILVER) { for (x in 7..17) b.put(x, 23, 0.6) }
    b.ink(Ink.RED) { for (x in 9..15) b.put(x, 22, 0.95); if (!down) for (x in 10..14) b.put(x, 21, 0.8) }
    val y = if (down) 1 else 0
    b.ink(Ink.SKIN) { for (x in 9..15) for (yy in 0..3) b.put(x, yy + y - 1, 0.6); for (yy in 3..6) { b.put(11, yy + y, 0.85); b.put(12, yy + y, 0.85) } }
    if (down) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { b.put(12 + s * 7, 20, 0.9); b.put(12 + s * 9, 21, 0.7); b.put(12 + s * 5, 18, 0.7) } }
}

private fun press(b: Buf, t: Double) {
    val u = t % 800
    val down = t > 200 && u in 400.0..620.0
    val y = if (down) 3 else if (u < 400) rnd(3 * ease((u - 280) / 120)) else rnd(3 * (1 - ease((u - 620) / 130)))
    b.ink(Ink.SILVER) { b.shade(box(3, 21, 21, 23), 0.25) }
    b.ink(Ink.RED) {
        val top = if (down) 18.5 else 16.5
        b.front(mask { x, yy -> yy in rnd(top) - 1..19 && ((x - 12) / 6.6).pow(2) + ((yy - 19.5) / (20.5 - top + 0.2)).pow(2) <= 1 }, if (down) 1.0 else 0.75)
    }
    // a pointing hand, as on a road sign: the palm, the index finger down, three fingers folded beside it
    b.ink(Ink.SKIN) {
        for (x in 9..21) for (yy in -3..3) if (x < 20 || yy < 3) b.put(x, yy + y, 0.55)
        for (k in 0..2) for (x in 14 + k * 3..15 + k * 3) for (yy in 4..7 - k) b.put(x, yy + y, 0.55)
        for (x in 9..12) for (yy in 1..12) if (yy < 12 || x in 10..11) b.set(x, yy + y, 1.0)
        for (yy in 1..7) b.set(13, yy + y, 0.0)
    }
    if (down) b.ink(Ink.YELLOW) {
        val q = (u - 400) / 220
        for (j in 0..1) b.arc(12.0, 19.0, 8.5 + j * 3 + 2 * q, 0.95 - 0.4 * q) { x, yy -> yy in 9..18 && abs(x - 12) > 5 }
    }
}

// ---------- hands: a boxing glove punches, one, two ---------------------------------------------------------------------------------------------------

private val GLOVE_S = listOf("..###.", ".#####", "######", "#.####", ".####.", ".wwww.")

private fun gloveS(b: Buf, t: Double) {
    val u = t % 800
    val x = if (u < 250) 6 + rnd(6 * ease(u / 250)) else 12 - rnd(6 * ease((u - 400) / 300))
    b.ink(Ink.RED) { b.sprite(GLOVE_S, x, 1, 0.85) }
    b.ink(Ink.WHITE) { for (k in 1..4) b.put(x + k, 6, 0.8) }
    if (u in 230.0..420.0) b.ink(Ink.YELLOW) { b.plus(20, 3, 1.0); b.put(19, 1, 0.7); b.put(19, 5, 0.7) }
}

private fun glove(b: Buf, t: Double) {
    val u = t % 850
    // it draws back, shoots up and forward (bigger), shakes
    val hit = u in 330.0..560.0
    val k = if (hit) 1.16 else if (u < 200) pop(t).coerceAtMost(1.0) * 0.9 else 0.84
    val sh = if (hit && tk(u, 45.0) % 2 == 0) 1 else 0
    val cx = 12.5 + sh
    val cy = 11.5
    fun m(fn: (Double, Double) -> Boolean) = mask { x, y -> fn((x - cx) / k, (y - cy) / k) }
    if (hit) b.ink(Ink.YELLOW) {
        for (i in 0 until 12) {
            val a = i * TAU / 12 + 0.2
            b.soft(12 + 10 * cos(a), 12 + 10 * sin(a), 12 + 12.4 * cos(a), 12 + 12.4 * sin(a), if (i % 2 == 0) 1.0 else 0.6)
        }
    }
    val mitt = m { x, y -> hypot(x - 0.6, (y + 3) * 1.05) <= 6.4 || (x in -5.6..6.4 && y in -3.0..3.4) }
    b.ink(Ink.RED) { b.shade(mitt, 0.8, over = true) }
    b.ink(Ink.RED) { b.front(m { x, y -> (x + 5.2).pow(2) / 5.5 + (y + 0.6).pow(2) / 13.0 <= 1 }, 0.95) } // the thumb
    b.ink(Ink.WHITE) { b.front(m { x, y -> x in -4.2..5.2 && y in 5.0..8.6 }, 0.85) }
    b.ink(Ink.RED) { Grid.each { x, y -> if (abs((y - cy) / k - 6.8) < 0.5 && (x - cx) / k in -4.2..5.2) b.set(x, y, 0.4) } }
    b.ink(Ink.WHITE) { b.set(rnd(cx + 2 * k), rnd(cy - 7 * k), 1.0); b.set(rnd(cx + 3 * k), rnd(cy - 6.4 * k), 1.0) }
}

// ---------- hands: an x-ray: a flash, and the hand is all bones, its fingers play ------------------------------------------------------------

private val BONE_TOP = intArrayOf(3, 1, 0, 1, 3)

private fun xrayS(b: Buf, t: Double) = b.ink(Ink.ICE) {
    for (i in 0..4) {
        val x = 6 + i * 3
        val y = BONE_TOP[i] + (if (tk(t, 160.0) % 5 == i) 1 else 0)
        for (yy in y..6) if (yy != y + 2) b.put(x, yy, 0.9)
    }
    for (x in 8..16) b.put(x, 7, 0.6)
}

/** Finger [i] of the hand (0 the thumb) at [t]: where it starts at the wrist, its knuckle and its tip. */
private fun finger(i: Int, t: Double): DoubleArray {
    val sw = if (t > 340) sin((t - 340) / 130 - i * 0.9) * 1.3 else 0.0
    return when (i) {
        0 -> doubleArrayOf(9.0, 18.5, 6.0, 15.0, 1.6 + sw * 0.5, 10.0 + sw)
        1 -> doubleArrayOf(10.0, 18.0, 8.4, 12.5, 5.6 + sw, 3.6)
        2 -> doubleArrayOf(11.8, 17.5, 11.4, 11.5, 10.4 + sw, 1.2)
        3 -> doubleArrayOf(13.6, 17.5, 14.4, 11.5, 15.4 + sw, 1.6)
        else -> doubleArrayOf(15.4, 18.0, 17.4, 13.0, 20.2 + sw, 4.8)
    }
}

private fun xray(b: Buf, t: Double) {
    val bones = t >= 300
    val flesh = Mask().poly(8.0, 12.5, 17.6, 12.5, 16.5, 19.5, 9.0, 19.5).rect(10, 18, 15, 24)
    for (i in 0..4) { val f = finger(i, t); flesh.seg(f[0], f[1], f[2], f[3], 2.4).seg(f[2], f[3], f[4], f[5], 2.3) }
    b.ink(if (bones) Ink.BLUE else Ink.SKIN) { if (bones) { for (i in flesh.m.indices) if (flesh.m[i]) b.set(i % 25, i / 25, 0.12) } else b.shade(flesh, 0.65) }
    if (!bones) return
    if (t < 370) { b.ink(Ink.WHITE) { b.lit(0.95) }; b.dark(flesh); return } // the flash
    b.ink(Ink.ICE) {
        fun bone(x0: Double, y0: Double, x1: Double, y1: Double) { val m = Mask().seg(x0, y0, x1, y1, 1.3); for (i in m.m.indices) if (m.m[i]) b.set(i % 25, i / 25, 1.0) }
        for (i in 0..4) {
            val f = finger(i, t)
            fun at(q: Double) = f[2] + (f[4] - f[2]) * q to f[3] + (f[5] - f[3]) * q
            bone(f[0], f[1], f[0] + (f[2] - f[0]) * 0.72, f[1] + (f[3] - f[1]) * 0.72)
            for ((q0, q1) in if (i == 0) listOf(0.1 to 0.42, 0.75 to 1.0) else listOf(0.06 to 0.3, 0.5 to 0.66, 0.86 to 1.0)) { val (x0, y0) = at(q0); val (x1, y1) = at(q1); bone(x0, y0, x1, y1) }
        }
        bone(11.0, 21.0, 11.0, 24.0); bone(14.0, 21.0, 14.0, 24.0)
    }
}

// ---------- hands: a shadow on the wall: fingers make a dog, it barks ----------------------------------------------------------------------------------

private val SHADOW_S = listOf("....#....", "...###...", "###.###..", "########.", "...#####.", "#######..", "...######")
private val SHADOW_S2 = listOf("....#....", "...###...", "###.###..", "########.", "########.", "...####..", "...######")

private fun shadowS(b: Buf, t: Double) { // a lit patch over the word, a shadow dog barks in it
    val rows = if (tk(t, 260.0) % 2 == 0) SHADOW_S else SHADOW_S2
    b.ink(Ink.CREAM) { for (y in 0..7) for (x in 3..21) b.put(x, y, 0.7) }
    for (r in rows.indices) for (c in rows[r].indices) if (rows[r][c] == '#') b.set(8 + c, 1 + r, 0.0)
}

private fun shadowDog(b: Buf, t: Double) {
    b.ink(Ink.CREAM) { b.lit(0.45 + 0.35 * up(t, 0.0, 160.0)) }
    val inn = 9 * (1 - ease(t / 300))
    val bark = t > 480 && tk(t - 480, 170.0) % 2 == 0
    val d = if (bark) 1.0 else 0.0
    val m = Mask()
        .ellipse(14.5, 11.0, 5.4, 5.0) // the palm: the head
        .poly(10.5, 7.0, 4.6, 8.6, 3.0, 9.6, 3.0, 12.4, 12.0, 13.4, 14.0, 8.0) // two fingers: the nose
        .poly(11.2, 8.0, 12.0 + d, 1.4, 14.4 + d, 2.2, 16.0, 8.0) // the thumb up: an ear
        .poly(10.5, 13.0, 18.0, 13.0, 19.5, 25.0, 12.5, 25.0) // the wrist
    if (bark) m.poly(13.0, 14.5, 13.0, 19.0, 5.2, 19.2, 4.4, 17.6).cut(Mask().poly(2.0, 12.9, 11.6, 14.0, 4.0, 17.2))
    else m.poly(13.0, 12.0, 13.0, 16.0, 5.0, 14.6, 5.0, 12.0) // the little finger: the jaw
    m.cut(Mask().rect(10, 9, 11, 10)) // the light between the fingers: an eye
    b.dark(m.shift(rnd(inn), rnd(inn)))
}

// ---------- ear: a bell swings, ding-dong -------------------------------------------------------------------------------------------------------------------

private val BELL_S = listOf("...#...", "..###..", ".#####.", ".#####.", "#######")

private fun bellS(b: Buf, t: Double) {
    val k = tk(t, 280.0) % 4
    val d = intArrayOf(-1, 0, 1, 0)[k]
    b.ink(Ink.AMBER) { for (r in BELL_S.indices) for (c in 0..6) if (BELL_S[r][c] == '#') b.put(9 + c + (if (r >= 2) d else 0), 1 + r, 0.8) }
    b.ink(Ink.SILVER) { b.put(12 - d, 6, 0.95); b.put(12 - d, 7, 0.6) }
    if (d != 0) b.ink(Ink.YELLOW) { val x = 12 + d * 6; b.put(x, 3, 0.9); b.put(x + d, 2, 0.7); b.put(x + d, 4, 0.7) }
}

private fun bell(b: Buf, t: Double) {
    val s = min(1.0, pop(t))
    val a = 0.42 * sin(t / 165)
    fun u(x: Int, y: Int) = ((x - 12.0) * cos(a) + (y - 3.0) * sin(a)) / s
    fun v(x: Int, y: Int) = (-(x - 12.0) * sin(a) + (y - 3.0) * cos(a)) / s
    b.ink(Ink.SILVER) { // the clapper hangs behind the rim, the other way
        val c = -0.9 * a
        b.shade(Mask().circle(12 + 17.2 * sin(-a + c * 0.35), 3 + 17.2 * cos(-a + c * 0.35), 2.0), 0.8)
    }
    val body = mask { x, y ->
        val vv = v(x, y)
        val w = when { vv < 1.5 -> -1.0; vv < 4.5 -> 4.6 * sqrt(1 - ((4.5 - vv) / 3.2).pow(2).coerceAtMost(1.0)); vv < 11 -> 4.6 + (vv - 4.5) * 0.18; vv < 14 -> 5.8 + (vv - 11) * 0.75; vv < 15.8 -> 8.6; else -> -1.0 }
        abs(u(x, y)) <= w
    }
    b.ink(Ink.AMBER) { b.front(body, 0.7) }
    for (y in 0..24) for (x in 0..24) if (body[x, y] && abs(v(x, y) - 12.9) < 0.5) b.a[y * 25 + x] *= 0.35f // a band round it
    b.ink(Ink.AMBER) { b.shade(mask { x, y -> hypot(u(x, y), v(x, y) - 0.3) in 0.9..2.2 }, 0.8) }
    // it rings at the end of every swing
    val q = ((t / 165 / PI) + 0.5) % 1.0
    val side = if (sin(t / 165 - q * PI / 2) > 0) -1 else 1
    if (t > 250) b.ink(Ink.YELLOW) { for (j in 0..1) b.arc(12.0, 12.0, 9.8 + j * 2.2 - 0.5 + q, 0.9 * (1 - q)) { x, y -> (x - 12) * side > 7 && abs(y - 10) < 6 && !body[x, y] } }
}

// ---------- ear: an elephant spreads its big ears and listens ---------------------------------------------------------------------------------------------------

private val ELE_S = listOf("###.###.###", "####.#.####", "####.#.####", "####.#.####", ".##.###.##.", "....###....", ".....#.....", ".....##....")
private val ELE_S2 = listOf("..#.###.#..", ".###.#.###.", ".###.#.###.", ".###.#.###.", "..#.###.#..", "....###....", ".....#.....", "....##.....")

private fun elephantS(b: Buf, t: Double) = b.ink(Ink.SKY) { b.sprite(if (tk(t, 260.0) % 2 == 0) ELE_S else ELE_S2, 7, 0, 0.75) }

private fun elephant(b: Buf, t: Double) {
    val s = pop(t)
    val w = if (t < 300) 4.2 else 3.6 + 1.7 * (0.5 + 0.5 * sin((t - 300) / 115))
    b.ink(Ink.SKY) {
        for (sgn in intArrayOf(-1, 1)) {
            val ear = Mask().ellipse(12 + sgn * (4.6 + w) * s, 9.0, w * s + 0.5, 7.4 * s)
            b.shade(ear, 0.45)
            if (t >= 140) b.ink(Ink.PINK) { b.shade(Mask().ellipse(12 + sgn * (4.9 + w), 9.5, w * 0.55, 4.8), 0.75, over = true) }
        }
        b.front(Mask().ellipse(12.0, 9.0, 5.0 * s, 6.6 * s), 0.7)
        if (t < 140) return@ink
        // the trunk, rings on it, its tip swaying and turning up
        val trunk = Mask()
        val sway = 2.6 * sin(t / 210)
        for (k in 0..24) { val q = k / 24.0; trunk.circle(12 + sway * q * q + (if (q > 0.8) (q - 0.8) * 9 * (if (sway < 0) -1 else 1) else 0.0), 12 + 10.5 * q - (if (q > 0.8) (q - 0.8) * 5 else 0.0), 2.3 - 0.9 * q) }
        b.front(trunk, 0.8)
        for (y in intArrayOf(14, 17, 20)) for (x in 0..24) if (trunk[x, y]) b.a[y * 25 + x] *= 0.5f
    }
    b.ink(Ink.WHITE) { for (sgn in intArrayOf(-1, 1)) { b.set(12 + sgn * 4, 15, 1.0); b.set(12 + sgn * 4, 16, 1.0); b.set(12 + sgn * 5, 17, 0.9) } }
    if (t % 1100 > 110) for (x in intArrayOf(9, 15)) { b.set(x, 8, 0.0); b.set(x, 9, 0.0) } else for (x in intArrayOf(9, 15)) b.set(x, 9, 0.0)
}

// ---------- ear: a loudspeaker, very close: the cone thumps on the beat ---------------------------------------------------------------------------------------------

private fun speakerS(b: Buf, t: Double) {
    val beat = (t % 480) < 130
    for (x0 in intArrayOf(7, 17)) {
        b.ink(Ink.SILVER) { b.ring(x0 + 0.0, 4.0, 3.0, 1.0, 0.55) }
        b.ink(Ink.ORANGE) { b.disc(x0 + 0.0, 4.0, if (beat) 1.4 else 0.6, if (beat) 1.0 else 0.7) }
    }
    if (beat) b.ink(Ink.YELLOW) { for (y in intArrayOf(2, 4, 6)) b.put(12, y, 0.7) }
}

private fun speaker(b: Buf, t: Double) {
    val u = t % 440
    val k = if (u < 150) sin(u / 150 * PI) else 0.0
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - 12.0)
        val light = 1 + 0.35 * ((12 - x) * 0.5 + (12 - y) * 0.86) / 12
        when {
            d > 10.4 -> b.ink(Ink.SILVER) { b.put(x, y, 0.7 * light) }
            d > 9.2 -> {}
            d > 4.6 + 1.2 * k -> { // the cone: its ribs run outwards as it thumps
                val rib = (d - 2.2 * k) % 2.4 < 1.3
                b.ink(Ink.ORANGE) { b.put(x, y, (if (rib) 0.5 + 0.4 * k else 0.14) * (2 - light)) }
            }
            d > 3.5 + 1.2 * k -> {}
            else -> b.ink(Ink.ORANGE) { b.put(x, y, (0.65 + 0.3 * k) * light) }
        }
    }
    for (a in 0..3) { val r = PI / 4 + a * PI / 2; val x = rnd(12 + 11.4 * cos(r)); val y = rnd(12 + 11.4 * sin(r)); b.set(x, y, 0.0) } // the screws
    b.ink(Ink.WHITE) { b.set(11, 10 - rnd(k), 1.0) }
}

// ---------- ear: a mixing desk from above, the faders ride by themselves -----------------------------------------------------------------------------------------------

private val FADERS = intArrayOf(Ink.RED, Ink.AMBER, Ink.YELLOW, Ink.GREEN, Ink.CYAN)

private fun fadersS(b: Buf, t: Double) {
    for (i in 0..4) {
        val x = 4 + i * 4
        b.ink(FADERS[i]) {
            for (y in 18..22) if (Grid.vis(x, y)) b.put(x, y, 0.25)
            val y = 20 + 1.9 * sin(t / 230 + i * 1.5)
            for (dx in -1..1) b.dot(x + dx.toDouble(), y, 0.9)
        }
    }
}

private fun faders(b: Buf, t: Double) {
    val half = intArrayOf(5, 8, 9, 8, 5)
    for (i in 0..4) {
        val x = 2 + i * 5
        val h = half[i]
        val y = rnd(12 + (h - 2) * (if (t < 150) 0.9 else sin(t / (190 + i * 23) + i * 1.9)))
        b.ink(FADERS[i]) {
            for (yy in 12 - h..12 + h) b.put(x, yy, if (yy > y) 0.8 else 0.2)
            b.front(Mask().rect(x - 1, y - 1, x + 1, y + 1), 0.9)
            for (dx in -1..1) b.set(x + dx, y, 0.15)
        }
    }
}

// ---------- ear: a tuning fork is struck and sings ---------------------------------------------------------------------------------------------------------------------------

private fun forkS(b: Buf, t: Double) {
    val k = tk(t, 70.0) % 2
    b.ink(Ink.ICE) { for (x in 6..12) { b.put(x, 2 - 0, 0.8); b.put(x, 6, 0.8) }; b.put(13, 3, 0.8); b.put(13, 5, 0.8); for (x in 14..18) b.put(x, 4, 0.8) }
    b.ink(Ink.CYAN) { b.put(5 - k, 2, 0.7); b.put(5 - k, 6, 0.7); val q = (t % 600) / 600; for (y in intArrayOf(3, 4, 5)) b.put(rnd(9 - q * 4), y, 0.8 * (1 - q)) }
}

private fun fork(b: Buf, t: Double) {
    val s = pop(t)
    val hit = t >= 320
    val amp = if (hit) 1.3 * exp(-(t - 320) / 900) else 0.0
    val k = if (tk(t, 45.0) % 2 == 0) 1 else -1
    val m = Mask()
    for (sgn in intArrayOf(-1, 1)) for (y in rnd(12 - 10 * s)..12) { // the prongs bend more to the tips
        val x = 12 + sgn * 4 + rnd(sgn * k * amp * (12 - y) / 8.0)
        m[x, y] = true; m[x + sgn, y] = true
    }
    m.fill { x, y -> y > 12 && hypot(x - 12.0, y - 12.0) in 3.5..5.5 }
    m.rect(11, 17, 13, 21).circle(12.0, 21.5, 2.0)
    b.ink(Ink.ICE) { b.shade(m, 0.75) }
    if (!hit) return
    b.ink(Ink.CYAN) {
        for (j in 0..2) {
            val q = ((t - 320) / 520 + j / 3.0) % 1.0
            if ((t - 320) / 520 < 1 - j / 3.0 && j > 0) continue
            b.arc(12.0, 7.0, 6.5 + q * 6, 0.9 * (1 - q * 0.8)) { x, y -> abs(x - 12) > 6 && abs(y - 7) < 5 }
        }
    }
    if (t < 420) b.ink(Ink.YELLOW) { b.plus(18, 3, 1.0) }
}

// ---------- ear: an accordion, its bellows go in and out ------------------------------------------------------------------------------------

/** An accordion [w] to each side of the middle, rows [y0]..[y1], its ends [e] wide. */
private fun Buf.squeeze(w: Double, y0: Int, y1: Int, e: Int) {
    val l = rnd(12 - w)
    val r = 24 - l
    val n = if (e > 2) 4 else 3 // the folds only move apart, there are always as many
    ink(Ink.RED) {
        for (y in y0 + 1 until y1) for (x in l + e + 1 until r - e) put(x, y, 0.1)
        for (k in 0..n) { val x = rnd(l + e + 1 + k * (r - l - 2 * e - 2) / n.toDouble()); for (y in y0..y1) set(x, y, 0.8) }
    }
    ink(Ink.AMBER) { shade(box(l, y0 - 1, l + e - 1, y1 + 1), 0.5) }
    ink(Ink.WHITE) { shade(box(r - e + 1, y0 - 1, r, y1 + 1), 0.95) }
}

private fun accordionS(b: Buf, t: Double) = b.squeeze(6.6 + 1.6 * sin(t / 190), 18, 21, 2)

private fun accordion(b: Buf, t: Double) {
    val w = 10.0 - 1.9 * cos(t / 180)
    val l = rnd(12 - w)
    b.squeeze(w, 7, 18, 4)
    for (k in 0..3) { b.set(l + 1, 8 + k * 3, 0.0); b.set(l + 2, 9 + k * 3, 0.0) } // the buttons
    val on = tk(t, 120.0) * 3 % 5
    for (k in 0..4) { // the keys: dark lines between them, the one that is down is dark
        val y = 8 + k * 2 + (if (k > 2) 1 else 0)
        for (x in 21 - l..24 - l) b.set(x, y, 0.0)
        if (k == on) for (x in 22 - l..24 - l) b.set(x, y + 1, 0.15)
    }
    if (t < 200) return
    val q = ((t - 200) / 560) % 1.0 // a note flies up off the bellows
    val x = if (tk(t - 200, 560.0) % 2 == 0) 8 else 14
    b.ink(Ink.YELLOW) { b.sprite(listOf(".###", ".#.#", "##.#", "##.."), x, rnd(2 - q * 3), 1.0 - 0.3 * q) }
}

// ---------- talk: a typewriter taps out a page ---------------------------------------------------------------------------------------------------------------------------------------------

private fun typeS(b: Buf, t: Double) {
    val n = tk(t % 1700, 110.0)
    b.ink(Ink.WHITE) { for (x in 8..16) for (y in 0..3) b.put(x, y, 0.35); for (i in 0 until min(n, 7)) b.put(9 + i, 1, 1.0); for (i in 0 until (n - 7).coerceIn(0, 5)) b.put(9 + i, 3, 1.0) }
    b.ink(Ink.SILVER) { for (x in 5..19) b.put(x, 4, 0.8) }
    b.ink(Ink.RED) { for (x in 7..17) for (y in 5..7) b.put(x, y, if (y != 5 && (x + y) % 2 == 0) 0.9 else 0.4) }
}

private fun typewriter(b: Buf, t: Double) {
    val s = min(1.0, pop(t))
    val n = tk(t - 180, 62.0) // letters so far, eight to a line
    val line = (n / 8).coerceIn(0, 2)
    val up = line * 3 // the page goes up a line at a time
    val page = Mask().rect(6, 9 - rnd(3 * s) - up, 18, 12)
    val ink = Mask()
    if (n >= 0) for (i in 0..min(n, 23)) { val y = 10 + i / 8 * 3 - up; ink[8 + i % 8 + (if (i % 8 > 3) 1 else 0), y] = true }
    page.cut(ink)
    b.ink(Ink.WHITE) { b.shade(page, 0.75, ink) }
    // the roller and its knobs, the body, three rows of round keys
    b.ink(Ink.SILVER) { b.front(Mask().rect(3, 12, 21, 13).rect(1, 11, 2, 14).rect(22, 11, 23, 14), 0.8) }
    b.ink(Ink.RED) { b.shade(Mask().poly(5.0, 15.0, 19.0, 15.0, 21.5, 24.0, 2.5, 24.0), 0.2, over = true) }
    val press = if (n in 0..23) Math.floorMod(n * 5, 14) else -1
    var i = 0
    b.ink(Ink.WHITE) { for ((y, xs) in listOf(17 to (6..18 step 3), 19 to (4..20 step 4), 21 to (6..18 step 4))) for (x in xs) { if (i % 14 == press) { b.set(x, y, 0.1) } else b.set(x, y, 1.0); i++ } }
    if (n >= 0 && n % 8 == 7) b.ink(Ink.YELLOW) { b.set(20, 9, 1.0); b.set(21, 8, 0.8); b.set(21, 10, 0.8) } // ding
}

// ---------- talk: a wooden nutcracker chatters with its hinged jaw -------------------------------------------------------------------------

private fun crackerS(b: Buf, t: Double) {
    val open = if (tk(t, 170.0) % 2 == 0) 1 else 0
    b.ink(Ink.SKIN) { for (x in 8..16) for (y in 17..20) b.put(x, y, 0.55) }
    for (x in intArrayOf(10, 14)) for (y in 17..18) b.set(x, y, 0.0)
    b.ink(Ink.WHITE) { for (x in 9..15) if (x != 12) b.set(x, 20, 1.0) }
    b.ink(Ink.RED) { for (x in 10..14) for (y in 22..23) b.put(x, y + open - 1, 0.85) }
}

private fun cracker(b: Buf, t: Double) {
    val low = rnd(-9 * (1 - ease(t / 200)))
    val jaw = if (t > 300 && tk(t - 300, 130.0) % 2 == 0) 3 else 0
    // a tall hat with a badge
    b.ink(Ink.RED) { b.shade(Mask().rect(7, low, 17, 4 + low), 0.6) }
    b.ink(Ink.AMBER) { b.shade(Mask().rect(5, 5 + low, 19, 6 + low), 0.95, over = true); b.shade(Mask().circle(12.0, 2.0 + low, 1.3), 1.0, over = true) }
    // the face; white hair down both sides
    val face = Mask().rect(6, 8 + low, 18, 17 + low)
    b.ink(Ink.SKIN) { b.shade(face, 0.42) }
    b.ink(Ink.WHITE) {
        b.shade(Mask().rect(2, 8 + low, 4, 18 + low).rect(20, 8 + low, 22, 18 + low), 0.6)
        for (x in intArrayOf(8, 14)) { // eyes: white, the pupils look ahead
            for (xx in x - 1..x + 3) for (y in 8..12) b.set(xx, y + low, 0.0)
            for (xx in x..x + 2) for (y in 9..11) b.set(xx, y + low, 1.0)
            b.set(x + 1, 10 + low, 0.0)
        }
        // the moustache, its tips up
        b.front(Mask().rect(7, 14 + low, 17, 15 + low).cells(6, 13 + low, 18, 13 + low, 6, 14 + low, 18, 14 + low).cut(Mask().cells(12, 15 + low)), 1.0)
    }
    b.ink(Ink.PINK) { for (x in 11..13) b.set(x, 13 + low, 0.8) }
    // the mouth: dark, upper teeth, and the jaw that drops
    for (x in 7..17) for (y in 16..24) b.set(x, y + low, 0.0)
    b.ink(Ink.WHITE) { if (jaw > 0) for (x in 8..16) if (x % 2 == 0) b.set(x, 17 + low, 1.0) }
    b.ink(Ink.SKIN) { b.shade(Mask().rect(8, 18 + jaw + low, 16, 21 + jaw + low), 0.75) }
    b.ink(Ink.WHITE) { for (x in 10..14) for (y in 20..21) b.set(x, y + jaw + low, 1.0) } // its beard
}

// ---------- talk: two huge quotation marks pop up, then turn to close the phrase ------------------------------------------------------------------------------------------------------------------------

private val QUOTE_S = listOf("..#..#", ".#..#.", "##.##.", "##.##.")

private fun quotesS(b: Buf, t: Double) { // quotes open before the word and close after it
    val k = (t % 1200) < 600
    b.sprite(QUOTE_S, 5, 2, if (k) 1.0 else 0.5)
    b.sprite(QUOTE_S.reversed().map { it.reversed() }, 14, 19, if (k) 0.5 else 1.0)
}

private fun quotes(b: Buf, t: Double) {
    val turned = t >= 900
    fun mark(cx: Double, s: Double, dy: Int): Mask = mask { x0, y0 ->
        val x = ((if (turned) 24 - x0 else x0) - cx) / s
        val y = ((if (turned) 24 - y0 else y0) - dy - 14.5) / s
        // the round head below, its tail curling up and to the right
        hypot(x, y) <= 3.9 || (y < 0 && y > -9.5 && hypot(x - 4.6, y - 0.6) <= 8.6 && hypot(x - 7.2, y - 0.2) > 7.4 && x < 4)
    }
    val hop = tk(t, 300.0) % 2
    val u = if (turned) t - 900 else t
    b.ink(if (turned) Ink.AMBER else Ink.SKY) {
        b.shade(mark(6.4, pop(u), if (hop == 0) 0 else 1), 0.8)
        if (u > 130 || turned) b.shade(mark(16.6, pop(if (turned) u else u - 130), if (hop == 1) 0 else 1), 0.8)
    }
}

// ---------- talk: a walkie-talkie: the red lamp, over, the green one ------------------------------------------------------------------------------------------------------------------------------------------

private val WALKIE_S = listOf("..#..", "..#..", "#####", "#...#", "#####", "#.#.#", "#####")

private fun walkieS(b: Buf, t: Double) {
    val on = (t % 1000) < 600
    b.ink(Ink.SILVER) { b.sprite(WALKIE_S, 10, 1, 0.65) }
    b.ink(if (on) Ink.GREEN else Ink.RED) { for (x in 11..13) b.put(x, 4, 0.95) }
    if (on) b.ink(Ink.YELLOW) { val k = tk(t, 150.0) % 2; for (s in intArrayOf(-1, 1)) { b.put(12 + s * (4 + k * 2), 2, 0.9); b.put(12 + s * (4 + k * 2), 1, 0.9); b.put(12 + s * (3 + k * 2), 0, 0.9); b.put(12 + s * (4 + k * 2), 3, 0.9) } }
}

private fun walkie(b: Buf, t: Double) {
    val send = t % 1150 < 700 && t > 200
    val dx = if (send && tk(t, 60.0) % 2 == 0) 1 else 0
    val low = rnd(10 * (1 - ease(t / 180)))
    b.ink(Ink.SILVER) { b.shade(Mask().rect(11 + dx, 3 + low, 13 + dx, 9 + low).cells(12 + dx, 2 + low), 0.7); b.shade(box(6 + dx, 9 + low, 18 + dx, 26), 0.6) }
    if (t < 140) return
    // the screen, the grille, the key on its side
    Grid.each { x, y -> if (x in 8 + dx..16 + dx && (y in 11..15 || (y in intArrayOf(17, 19, 21) && x != 12 + dx))) b.set(x, y, 0.0) }
    b.ink(if (send) Ink.GREEN else Ink.RED) { for (k in 0..3) { val h = if (send) tk(t + k * 130, 80.0) % 4 else 0; for (y in 14 - h..14) b.set(9 + k * 2 + dx, y, 1.0) } }
    b.ink(Ink.AMBER) { for (y in 12..16) b.set((if (send) 5 else 4) + dx, y, 0.95) }
    if (!send) return
    b.ink(Ink.YELLOW) { for (j in 0..1) b.arc(12.0, 4.0, 5.2 + j * 3.2, if ((tk(t, 130.0) + j) % 2 == 0) 1.0 else 0.35) { x, y -> abs(x - 12) > 2 && abs(y - 4) <= abs(x - 12) * 0.75 } }
}

// ---------- talk: a quill writes a curly line -----------------------------------------------------------------------------------------------------------------------------------------------------------------------

/** The loops the quill writes, [q] 0..1 along the line. */
private fun curl(q: Double): Pair<Double, Double> { val a = q * TAU * 3; return 4.2 + 14 * q + 2.5 * sin(a) to 19.0 + 2.6 * cos(a) }

private fun quillS(b: Buf, t: Double) {
    val q = min(1.0, (t % 1700) / 1300)
    val x = 4 + 13 * q
    b.ink(Ink.SKY) { for (k in 4..rnd(x)) b.put(k, 21 + intArrayOf(0, 1, 0, -1)[k % 4], 0.75) }
    val y = 21 + intArrayOf(0, 1, 0, -1)[rnd(x) % 4] - 1
    b.ink(Ink.WHITE) { b.sprite(listOf("...##", "..###", ".###.", ".##..", "#...."), rnd(x), y - 4, 0.95) }
}

private fun quill(b: Buf, t: Double) {
    val q = ease((t - 80) / 1250)
    b.ink(Ink.SKY) { val n = (q * 240).toInt(); for (k in 0..n) { val (x, y) = curl(k / 240.0); b.put(rnd(x), rnd(y), 0.8) } }
    val (tx, ty) = curl(q)
    val a = -1.0 - 0.5 * q // it leans to the right, and stands up by the end of the line
    fun along(x: Int, y: Int) = (x - tx) * cos(a) + (y - ty) * sin(a)
    fun off(x: Int, y: Int) = -(x - tx) * sin(a) + (y - ty) * cos(a)
    val vane = mask { x, y ->
        val l = along(x, y)
        l in 4.0..18.0 && abs(off(x, y)) <= 3.7 * sin(clamp((l - 3.5) / 15, 0.0, 1.0).pow(0.8) * PI)
    }
    val shaft = mask { x, y -> along(x, y) in 4.0..13.5 && abs(off(x, y)) < 0.55 }
    b.ink(Ink.WHITE) { b.front(vane, 0.85, shaft) }
    Grid.each { x, y -> if (shaft[x, y]) b.set(x, y, 0.0) }
    b.ink(Ink.AMBER) { b.soft(tx, ty, tx + 4 * cos(a), ty + 4 * sin(a), 1.0) }
}