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

/** Looks of home, the city and things. */
internal val THING_LOOKS: List<Look> = listOf(
    Look(Pic.HOME, 1, "ключ* двер* открой* открыт* войди* вернусь вернись key* door* open* knock*", ::keyS, ::doorKey),
    Look(Pic.HOME, 2, "медленно тихо ползу slow slowly", ::snailS, ::snail),
    Look(Pic.HOME, 3, "тепл* камин* огонь огня уют* греет warm* fire* cozy", ::hearthS, ::hearth),
    Look(Pic.CITY, 1, "красный зеленый светофор* стой red green stop lights", ::trafficS, ::trafficLight),
    Look(Pic.CITY, 2, "где адрес* найди найду карт* where map address find", ::pinS, ::mapPin),
    Look(Pic.CAR, 1, "машин* дорог* car road ride", ::carS, ::sideCar),
    Look(Pic.CAR, 2, "скорост* быстр* газ* fast* speed* gas", ::gaugeS, ::speedometer),
    Look(Pic.MONEY, 1, "копил* коплю монет* коп* save saving coin* penny", ::piggyS, ::piggy),
    Look(Pic.MONEY, 2, "трат* улет* потратил* нет spend* spent blow fly", ::wingedS, ::wingedNote),
    Look(Pic.PHONE, 1, "трубк* старый старая ring ringing", ::handsetS, ::rotaryPhone),
    Look(Pic.PHONE, 2, "ответь возьми алло answer pick hello", ::callS, ::callButton),
    Look(Pic.CLOCK, 4, "полночь кукушк* птиц* midnight cuckoo", ::cuckooS, ::cuckoo),
    Look(Pic.CLOCK, 5, "утр* будильник* встать проснись вставай morning alarm wake", ::alarmS, ::alarm),
    Look(Pic.WINDOW, 1, "кот* кошк* cat cats", ::shuttersS, ::catOnSill),
    Look(Pic.ROOM, 1, "сплю спать сон кроват* постел* bed bedroom sleep*", ::bedS, ::bed),
    Look(Pic.MAIL, 1, "ящик* почт* жду mailbox post wait*", ::mailboxS, ::mailbox),
    Look(Pic.MAIL, 2, "море моря бутылк* волн* sea ocean bottle wave*", ::bottleS, ::bottle),
    Look(Pic.PAST, 1, "детств* кино телевизор* childhood tv show", ::tvS, ::oldTv),
    Look(Pic.PAST, 2, "верн* назад год* лет back return year* ago", ::rewindS, ::rewindYears),
    Look(Pic.GLASS, 1, "шампанск* праздн* champagne celebrate party", ::corkS, ::champagne),
    Look(Pic.COFFEE, 1, "чай чаю чая чайник* tea", ::teapotS, ::teapot),
    Look(Pic.CAMERA, 1, "селфи кадр* улыб* видео selfie smile* video film*", ::finderS, ::viewfinder),
    Look(Pic.MOVIE, 1, "попкорн* вечер* popcorn", ::popcornS, ::popcorn),
    Look(Pic.CODE, 1, "робот* robot* machine", ::robotS, ::robot),
    Look(Pic.PLANE, 1, "улет* взлет* аэропорт* leaving airport away fly", ::takeoffS, ::takeoff),
    Look(Pic.HOME, 4, "лес* поход* ночев* палатк* звезд* camp* tent woods", ::tentS, ::tent),
    Look(Pic.HOME, 5, "замок замк* корол* принцесс* castle king* queen*", ::castleS, ::castle),
    Look(Pic.HOME, 6, "рис* построю построим мечт* draw* build dream*", ::roofS, ::lineHouse),
    Look(Pic.HOME, 7, "дом дома домой home", ::lettersS, ::homeLetters),
    Look(Pic.HOME, 8, "окн* этаж* квартир* город* подъезд* window* city flat", ::blockS, ::block),
    Look(Pic.HOME, 9, "лес* сказк* изб* баб* forest tale* magic witch", ::hutS, ::hutOnLegs),
    Look(Pic.CLOCK, 6, "двенадцат* полночь тик* минут* midnight twelve tick* minute*", ::tickS, ::dialClose),
    Look(Pic.CLOCK, 7, "башн* бьют бьет куранты колокол* tower bell* strike*", ::towerS, ::tower),
    Look(Pic.CLOCK, 8, "секунд* стоп спеш* бегу беги second* stop hurry run*", ::stopwatchS, ::stopwatch),
    Look(Pic.CLOCK, 9, "ритм* такт* темп* rhythm tempo beat*", ::metronomeS, ::metronome),
    Look(Pic.LIGHT, 4, "ламп* вечер* комнат* включ* выключ* lamp* room evening turn", ::lampS, ::lamp),
    Look(Pic.LIGHT, 5, "праздн* цвет* огни огней огнями party color* lights", ::garlandS, ::garland),
    Look(Pic.LIGHT, 6, "конц* конец туннел* тоннел* end tunnel", ::tunnelS, ::tunnelEnd),
    Look(Pic.LIGHT, 7, "фар* дорог* машин* трасс* headlight* road* car drive*", ::headlightsS, ::headlights),
    Look(Pic.LIGHT, 8, "неон* вывеск* клуб* neon sign* club", ::neonS, ::neon),
    Look(Pic.LIGHT, 9, "глубин* дно дне море темнот* deep sea dark*", ::anglerS, ::angler),
    Look(Pic.RAIN, 4, "луж* прыга* гуля* бос* puddle* jump* walk*", ::bootsS, ::boots),
    Look(Pic.RAIN, 5, "капл* капель* слез* drop* tear tears", ::dropS, ::bigDrop),
    Look(Pic.RAIN, 6, "кран* кап* вода воды drip* water tap", ::tapS, ::tap),
    Look(Pic.RAIN, 7, "цвет* раст* сад* весн* flower* grow* garden spring", ::canS, ::wateringCan),
    Look(Pic.RAIN, 8, "дорог* машин* еду едем трасс* road* car drive* driving", ::wipersS, ::wipers),
    Look(Pic.RAIN, 9, "лес* гриб* тепл* солнц* forest mushroom* warm sun*", ::mushroomS, ::mushrooms),
)

private fun tk(t: Double, ms: Double) = floor(t / ms).toInt()

private fun up(t: Double, from: Double, ms: Double) = clamp((t - from) / ms, 0.0, 1.0)

private fun Buf.off(m: Mask) { for (i in m.m.indices) if (m.m[i]) a[i] = 0f }

private fun wide(m: Mask) = mask { x, y -> m[x, y] || m[x - 1, y] || m[x + 1, y] || m[x, y - 1] || m[x, y + 1] }

/** [m] in front of what is there, a dark edge round it. */
private fun Buf.front(m: Mask, v: Double, holes: Mask? = null) { off(wide(m)); shade(m, v, holes, over = true) }

private fun box(x0: Int, y0: Int, x1: Int, y1: Int) = mask { x, y -> x in x0..x1 && y in y0..y1 && !((x == x0 || x == x1) && (y == y0 || y == y1)) }

private fun Buf.over(rows: List<String>, x0: Int, y0: Int, v: Double) { for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') set(x0 + k, y0 + r, v) }

// ========== home

private val KEY_S = listOf("......###", "#########", "#.#...###")
private val KEY_TURNED = listOf("......###", ".########", "......###")

private fun keyS(b: Buf, t: Double) { // a key over the word slides into a lit keyhole and turns
    val u = t % 1500
    val x = 10 + rnd(5 * (1 - ease(u / 500)))
    val turned = u > 700
    b.ink(Ink.BROWN) { for (y in 1..6) for (xx in 6..9) b.put(xx, y, if (xx == 9 && y in 3..4) 0.0 else 0.4) }
    if (turned) b.ink(Ink.YELLOW) { b.put(7, 3, 1.0); b.put(7, 4, 1.0); b.put(8, 3, 0.8); b.put(8, 4, 0.8) }
    b.ink(Ink.AMBER) { b.sprite(if (turned) KEY_TURNED else KEY_S, x - 1, 3, 0.85) }
}

private fun doorKey(b: Buf, t: Double) {
    val open = ease((t - 750) / 350)
    b.ink(Ink.SILVER) { for (y in 3..22) for (x in 5..19) if (x == 5 || x == 19 || y == 3) b.put(x, y, 0.5) }
    // the light inside, someone at home waiting in it
    if (open > 0) b.ink(Ink.YELLOW) {
        for (y in 4..22) for (x in 6..18) b.put(x, y, 0.85 - 0.02 * abs(x - 13) - 0.01 * y)
        if (t > 950) {
            val who = Mask().circle(14.0, 10.5, 1.7).rect(13, 13, 15, 18).rect(13, 19, 13, 22).rect(15, 19, 15, 22)
            val wave = tk(t, 160.0) % 2
            who.cells(16, 13, 17, 12 - wave, 17, 11 - wave)
            b.off(who)
        }
    }
    val edge = rnd(18 - 9 * open)
    val leaf = Mask().rect(6, 4, edge, 22)
    b.off(leaf)
    val panels = Mask()
    if (open < 0.3) panels.rect(8, 6, 16, 6).rect(8, 19, 16, 19).rect(8, 6, 8, 19).rect(16, 6, 16, 10).rect(16, 16, 16, 19)
    b.ink(Ink.BROWN) { b.shade(leaf.cut(panels), 0.5, panels, over = true) }
    if (open > 0.3) return
    // the key comes, goes in and turns
    val x = 15 + rnd(10 * (1 - ease((t - 120) / 380)))
    val key = Mask()
    val rows = if (t > 600) KEY_TURNED else KEY_S
    for (r in rows.indices) for (k in rows[r].indices) if (rows[r][k] == '#') key[x + k - 4, 12 + r] = true
    b.ink(Ink.AMBER) { b.front(key, 0.95) }
}

private fun snailS(b: Buf, t: Double) { // a little snail crawls under the word
    val x = 14 - ((t / 190) % 11)
    for (k in 0..6) b.ink(Ink.LIME) { b.dot(x + k, 22.0, 0.6) }
    b.ink(Ink.LIME) { b.dot(x, 21.0, 0.6); b.dot(x - 1, 20.0, 0.8); b.dot(x + 1, 20.0, 0.8) }
    b.ink(Ink.ORANGE) { b.disc(x + 4, 20.0, 1.6, 0.8) }
}

private fun snail(b: Buf, t: Double) {
    val s = pop(t)
    val go = rnd(1.0 - t / 600)
    val reach = if (tk(t, 300.0) % 2 == 0) 1 else 0
    b.ink(Ink.LIME) {
        val foot = Mask().rect(4 + go - reach, 18, 21 + go, 20).cells(22 + go, 20, 23 + go, 20).cut(21 + go, 18)
            .poly(4.0 + go - reach, 18.0, 4.0 + go - reach, 12.0, 7.0 + go - reach, 12.0, 9.0 + go, 18.0)
        foot.cells(4 + go - reach, 11, 3 + go - reach, 10, 7 + go - reach, 11, 8 + go - reach, 10)
        b.shade(foot, 0.6)
        b.ink(Ink.WHITE) { b.set(3 + go - reach, 9, 1.0); b.set(8 + go - reach, 9, 1.0) }
        if (t >= 220) b.set(5 + go - reach, 15, 0.0) // a smile
        if (t >= 220) b.set(4 + go - reach, 14, 0.0)
    }
    val cx = 14.0 + go
    val shell = Mask().circle(cx, 12.0, 6.6 * s)
    b.ink(Ink.RED) { b.shade(Mask().rect(17 + go, 4, 18 + go, 8), 0.6) } // a chimney: it is a house
    // the spiral, a dark line winding in
    val line = Mask()
    if (t >= 140) { var a = 0.0; while (a < 4.3 * PI) { val r = 0.5 + a * 0.43; line[rnd(cx + 0.3 + r * cos(a)), rnd(12.0 + r * sin(a))] = true; a += 0.08 } }
    for (i in line.m.indices) if (!shell.m[i]) line.m[i] = false
    b.ink(Ink.ORANGE) { b.front(shell.cut(line), 0.7, line) }
    if (t > 200) for (k in 0..2) {
        val q = (t / 900 + k / 3.0) % 1.0
        b.ink(Ink.SILVER) { b.disc(17.5 + go + 2 * q + 0.6 * sin(t / 200 + k * 2), 3.5 - 4 * q, 0.5 + 0.8 * q, 0.6 * (1 - q)) }
    }
}

private fun flame(b: Buf, t: Double, cx: Double, foot: Int, half: Double, tall: Double) {
    for (y in foot - tall.toInt()..foot) for (x in 0 until 25) {
        val h = (foot - y) / tall
        val w = half * (1 - h).pow(0.7) * (0.75 + 0.5 * noise(y * 0.5 + t / 110, 3.0))
        val d = abs(x - cx - 1.4 * h * sin(t / 130 + y * 0.6)) / max(0.3, w)
        if (d > 1) continue
        val v = 1.0 - 0.45 * d - 0.35 * h
        b.ink(if (v > 0.8) Ink.YELLOW else if (v > 0.55) Ink.ORANGE else Ink.RED) { b.put(x, y, v) }
    }
}

private fun hearthS(b: Buf, t: Double) { // a campfire-sized hearth burns under the word
    b.ink(Ink.BROWN) { for (x in 7..17) b.put(x, 23, 0.5); for (y in 18..22) { b.put(7, y, 0.5); b.put(17, y, 0.5) }; b.put(8, 18, 0.5); b.put(16, 18, 0.5) }
    flame(b, t, 12.0, 22, 3.2, 4.5)
}

private fun hearth(b: Buf, t: Double) {
    val s = pop(t)
    val stone = Mask().rect(rnd(12 - 10 * s), 4, rnd(12 + 10 * s), 6).rect(4, 7, 7, 21).rect(17, 7, 20, 21).rect(7, 7, 17, 9).rect(2, 20, 22, 22)
    val joints = Mask()
    if (t >= 140) { for (y in intArrayOf(10, 13, 16)) joints.rect(4, y, 6, y).rect(18, y, 20, y); joints.cells(5, 11, 5, 12, 19, 11, 19, 12, 5, 17, 5, 18, 19, 17, 19, 18, 9, 8, 12, 8, 15, 8) }
    b.ink(Ink.BROWN) { b.shade(stone.cut(joints), 0.45, joints) }
    b.ink(Ink.SILVER) { if (t >= 140) b.front(Mask().rect(5, 2, 7, 3), 0.7) } // a frame on the shelf, a candle by it
    if (t >= 140) { b.ink(Ink.CREAM) { b.put(17, 3, 0.8); b.put(17, 2, 0.8) }; b.ink(Ink.YELLOW) { b.put(17, 1, 0.7 + 0.3 * sin(t / 60)) } }
    if (t < 200) return
    val grow = up(t, 200.0, 400.0)
    flame(b, t, 12.0, 18, 2.2 + 2.2 * grow, 3 + 5.5 * grow)
    b.ink(Ink.BROWN) { for (x in 9..15) b.set(x, 19, 0.6) }
    b.ink(Ink.YELLOW) { for (k in 0..2) { val q = (t / 700 + k / 3.0) % 1.0; b.dot(12 + 3 * sin(k * 2.2 + q * 3), 17 - 6 * q, 0.9 * (1 - q)) } }
}

// ========== city

private fun trafficS(b: Buf, t: Double) { // three lamps over the word: red, yellow, green
    val k = when { t % 1800 < 700 -> 0; t % 1800 < 1000 -> 1; else -> 2 }
    b.ink(Ink.SILVER) { for (x in 5..19) for (y in 1..6) if ((y == 1 || y == 6) && x in 7..17 || (x == 5 || x == 19) && y in 3..4) b.put(x, y, 0.3) }
    for (i in 0..2) b.ink(intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN)[i]) { for (x in 0..2) for (y in 0..2) if (x != 1 || y != 1 || i == k) b.put(7 + i * 4 + x, 2 + y, if (i == k) 1.0 else 0.2) }
}

private fun trafficLight(b: Buf, t: Double) {
    val s = pop(t)
    val k = when { t < 600 -> 0; t < 900 -> 1; else -> 2 }
    val body = box(rnd(12 - 5 * s), rnd(12 - 11 * s), rnd(12 + 5 * s), rnd(12 + 11 * s))
    val sockets = Mask()
    if (t >= 140) for (i in 0..2) sockets.circle(12.0, 5.0 + i * 7, 3.2)
    b.ink(Ink.SILVER) { b.shade(body.cut(sockets), 0.35, sockets) }
    if (t < 140) return
    b.ink(Ink.SILVER) { for (y in intArrayOf(4, 11, 18)) for (d in 0..2) { b.put(5 - d / 2, y + d, 0.3); b.put(19 + d / 2, y + d, 0.3) } } // visors
    for (i in 0..2) b.ink(intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN)[i]) {
        val lamp = Mask().circle(12.0, 5.0 + i * 7, 2.6)
        if (i == k) b.shade(lamp, 1.0) else Grid.each { x, y -> if (lamp[x, y]) b.put(x, y, 0.1) }
        // the light on spreads a glow
        if (i == k) { val q = (t % 500) / 500; Grid.each { x, y -> val d = hypot(x - 12.0, y - 5.0 - i * 7); if (abs(x - 12) > 5 && abs(d - 6 - q * 4) < 0.6) b.put(x, y, 0.6 * (1 - q)) } }
    }
}

private val PIN_S = listOf(".###.", "##.##", "#...#", "##.##", ".###.", "..#..")

private fun pinS(b: Buf, t: Double) { // a map pin hops over the word
    val h = rnd(1.4 * abs(sin(t / 260)))
    b.sprite(PIN_S, 10, 1 - h, 0.85)
    b.pen = Ink.RED
    b.tint(Ink.RED) { _, y -> y < 8 }
    if (h == 0) b.ink(Ink.YELLOW) { b.put(8, 6, 0.6); b.put(16, 6, 0.6); b.put(7, 5, 0.3); b.put(17, 5, 0.3) }
}

private fun mapPin(b: Buf, t: Double) {
    // the map: blocks with streets between, a river across
    Grid.each { x, y ->
        val street = x == 5 || x == 11 || x == 18 || y == 5 || y == 12 || y == 20 || abs(x - y) < 1
        val river = abs(y - 16.5 - 1.5 * sin(x / 3.5)) < 1.2
        if (river) b.ink(Ink.BLUE) { b.put(x, y, 0.4) } else if (!street) b.ink(Ink.GREEN) { b.put(x, y, 0.16) }
    }
    if (t < 100) return
    val fall = up(t, 100.0, 300.0)
    val land = t - 400
    val y = 19 - 22 * (1 - fall * fall) - (if (land in 0.0..260.0) 2.6 * sin(land / 260 * PI) else 0.0)
    if (land > 0) { val q = (land % 600) / 600; b.ink(Ink.YELLOW) { Grid.each { xx, yy -> val d = hypot(xx - 12.0, (yy - 19.0) * 2); val c = clamp(1.2 - abs(d - 3 - 8 * q), 0.0, 1.0); if (c > 0) b.put(xx, yy, 0.9 * c * (1 - q)) } } }
    val tip = rnd(y)
    val pin = Mask().circle(12.0, tip - 10.0, 5.2).poly(7.4, tip - 8.0, 16.6, tip - 8.0, 12.0, tip + 0.4)
    val hole = Mask().circle(12.0, tip - 10.0, 1.9)
    b.ink(Ink.RED) { b.front(pin.cut(hole), 0.8, hole) }
    b.ink(Ink.WHITE) { Grid.each { xx, yy -> if (hole[xx, yy]) b.set(xx, yy, 0.0) } }
}

// ========== car

private val CAR_S = listOf("...####....", "..##.#.#...", "###########", "###########", ".##.....##.")

private fun carS(b: Buf, t: Double) { // a little car drives under the word
    val x = (tk(t, 45.0) + 16) % 33 - 9 // it starts in the middle: a quick word still shows it
    val bob = tk(t, 130.0) % 2
    b.sprite(CAR_S.take(4), x, 18 - bob, 0.75)
    b.tint(Ink.RED) { _, y -> y in 17..21 }
    b.ink(Ink.SILVER) { for (k in intArrayOf(1, 2, 8, 9)) b.put(x + k, 22, 0.7) }
    b.ink(Ink.YELLOW) { b.put(x + 11, 20 - bob, 1.0) }
}

private fun sideCar(b: Buf, t: Double) {
    val x = -rnd(15 * (1 - ease(t / 300)))
    val bob = if (tk(t, 140.0) % 2 == 0) 1 else 0
    b.ink(Ink.SILVER) { for (xx in 0 until 25) if (Math.floorMod(xx + tk(t, 30.0), 8) < 4) b.put(xx, 22, 0.5) }
    // lamp posts run past behind
    b.ink(Ink.INDIGO) { val p = 28 - tk(t, 28.0) % 34; for (yy in 3..20) b.put(p, yy, 0.3); b.put(p - 1, 3, 0.3); b.ink(Ink.YELLOW) { b.put(p - 2, 4, 0.8) } }
    val body = box(2 + x, 12 - bob, 22 + x, 17 - bob).poly(5.5 + x, 12.0 - bob, 8.5 + x, 5.6 - bob, 15.5 + x, 5.6 - bob, 19.0 + x, 12.0 - bob)
    val glass = Mask().poly(8.0 + x, 11.0 - bob, 9.6 + x, 7.0 - bob, 11.4 + x, 7.0 - bob, 11.4 + x, 11.0 - bob).poly(13.0 + x, 11.0 - bob, 13.0 + x, 7.0 - bob, 14.8 + x, 7.0 - bob, 17.0 + x, 11.0 - bob)
    val arches = Mask().circle(7.0 + x, 18.0, 3.5).circle(17.0 + x, 18.0, 3.5)
    b.ink(Ink.RED) { b.front(body.cut(glass).cut(arches), 0.65, glass) }
    b.ink(Ink.CYAN) { Grid.each { xx, yy -> if (glass[xx, yy]) b.set(xx, yy, 0.15) } }
    b.ink(Ink.SKIN) { b.set(14 + x, 9 - bob, 0.8); b.set(14 + x, 10 - bob, 0.8) } // the driver
    for (cx in doubleArrayOf(7.0 + x, 17.0 + x)) {
        b.ink(Ink.SILVER) { b.shade(Mask().circle(cx, 18.5, 2.7), 0.45, over = true) }
        val a = t / 70
        b.ink(Ink.WHITE) { for (c in intArrayOf(1, -1)) b.set(rnd(cx + c * 1.3 * cos(a)), rnd(18.5 + c * 1.3 * sin(a)), 1.0) }
    }
    b.ink(Ink.YELLOW) { b.set(22 + x, 13 - bob, 1.0); b.set(22 + x, 14 - bob, 1.0); if (t > 380) { b.put(23, 13 - bob, 0.6); b.put(24, 13 - bob, 0.4); b.put(23, 14 - bob, 0.6) } }
}

private fun gaugeS(b: Buf, t: Double) { // a little gauge over the word, its needle climbing
    val q = ease((t % 1400) / 900)
    for (k in 0..14) { val a = PI + k * PI / 14; b.ink(if (k > 10) Ink.RED else Ink.CYAN) { b.put(rnd(12 + 6 * cos(a)), rnd(7 + 6 * sin(a)), if (k / 14.0 <= q) 0.8 else 0.3) } }
    val a = PI + q * PI * 0.95
    b.ink(Ink.WHITE) { b.soft(12.0, 7.0, 12 + 4.2 * cos(a), 7 + 4.2 * sin(a), 1.0) }
}

private fun speedometer(b: Buf, t: Double) {
    val q = if (t < 200) 0.0 else min(1.0, ease((t - 200) / 900)) * 0.93 + (if (t > 1000) 0.025 * sin(t / 28) else 0.0)
    val from = PI * 0.8
    val span = PI * 1.4
    // the scale: lit as far as the needle has got, red at its end
    Grid.each { x, y ->
        val d = hypot(x - 12.0, y - 13.0)
        if (d < 9.0 || d > 11.6) return@each
        var a = atan2(y - 13.0, x - 12.0)
        if (a < from - PI) a += 2 * PI
        if (a < 0) a += 2 * PI
        if (a < from && a < PI / 2) a += 2 * PI
        val p = (a - from) / span
        if (p < -0.01 || p > 1.01) return@each
        b.ink(if (p > 0.76) Ink.RED else if (p > 0.5) Ink.AMBER else Ink.CYAN) { b.put(x, y, if (p <= q) 0.85 else 0.22) }
    }
    val a = from + span * q
    b.ink(Ink.WHITE) { b.soft(12.0, 13.0, 12 + 7.4 * cos(a), 13 + 7.4 * sin(a), 1.0) }
    b.ink(Ink.SILVER) { b.shade(Mask().circle(12.0, 13.0, 1.5), 0.8, over = true) }
    val n = rnd(q * 215 / 10) * 10
    b.ink(Ink.WHITE) { Small.draw(b, n.toString(), (25 - Small.width(n.toString())) / 2, 18, 0.9) }
}

// ========== money

private val PIG_S = listOf("..#####.#.", ".########.", "#######.##", ".#########", ".########.", "..#....#..")

private fun piggyS(b: Buf, t: Double) { // a coin drops into a little pig under the word
    val u = t % 1000
    val hop = if (u in 520.0..680.0) 1 else 0
    b.ink(Ink.PINK) { b.sprite(PIG_S, 7, 18 - hop, 0.7) }
    b.ink(Ink.YELLOW) { if (u < 520) b.disc(11.5, 1.5 + 4.5 * u / 520, 1.2, 1.0) else { b.plus(6, 18, 0.8 * (1 - (u - 520) / 480)); b.plus(18, 19, 0.8 * (1 - (u - 520) / 480)) } }
}

private fun piggy(b: Buf, t: Double) {
    val s = pop(t)
    val fed = if (t > 620) (t - 620) % 620 else 999.0
    val hop = if (fed < 160) 1 else 0
    val y = 14.5 - hop
    val body = Mask().ellipse(11.5, y, 8.4 * s, 6.0 * s).ellipse(18.0, y - 0.5, 3.6 * s, 4.0 * s)
    if (t >= 140) body.poly(14.0, y - 4, 16.0, y - 8, 18.5, y - 3).rect(5, 18 - hop, 7, 22 - hop).rect(14, 18 - hop, 16, 22 - hop)
    val holes = Mask()
    if (t >= 140) { holes.rect(8, rnd(y - 5), 12, rnd(y - 5)); holes.cells(17, rnd(y - 2), if (fed < 260) 18 else 17, if (fed < 260) rnd(y - 2) else rnd(y - 1)) }
    b.ink(Ink.PINK) { b.shade(body.cut(holes), 0.65, holes) }
    if (t < 140) return
    b.ink(Ink.ROSE) { b.front(Mask().ellipse(21.5, y + 0.5, 1.7, 2.2), 0.85); b.set(21, rnd(y), 0.0); b.set(21, rnd(y + 1), 0.0) }
    b.ink(Ink.PINK) { for ((dx, dy) in listOf(2 to 0, 1 to -1, 2 to -2, 1 to -2)) b.put(dx, rnd(y) + dy, 0.7) } // the curl of its tail
    // coins drop through the slot
    val q = (if (t < 620) t - 140 else (t - 620) % 620) / (if (t < 620) 480 else 620)
    if (t < 1240) {
        val cy = -2 + 12 * q * q
        val coin = mask { xx, yy -> hypot(xx - 10.0, yy - cy) <= 2.5 && yy < rnd(y - 5) }
        b.ink(Ink.YELLOW) { b.off(coin); b.shade(coin, 0.9, over = true) }
    }
    if (t > 620) b.ink(Ink.YELLOW) { for ((i, p) in listOf(4 to 6, 16 to 3, 20 to 6).withIndex()) b.plus(p.first, p.second, 0.9 * max(0.0, sin((t - 620) / 140 - i))) }
}

private fun wingedS(b: Buf, t: Double) { // a banknote on little wings over the word
    val f = tk(t, 110.0) % 2
    val y = 3 + rnd(sin(t / 260))
    b.ink(Ink.GREEN) { for (x in 9..15) for (yy in y..y + 3) b.put(x, yy, if (x == 12 && yy in y + 1..y + 2) 0.0 else 0.7) }
    b.ink(Ink.WHITE) { for (s in intArrayOf(-1, 1)) for (k in 0..2) { b.put(12 + s * (4 + k), y + 1 + (if (f == 0) -k else k), 0.8); b.put(12 + s * (4 + k), y + 2 + (if (f == 0) -k else k), 0.45) } }
}

private fun wingedNote(b: Buf, t: Double) {
    val s = pop(t)
    val w = sin(t / 75)
    val cy = 12.5 - w * 0.8 - (if (t > 1350) (t - 1350) / 45 else 0.0)
    // the wings beat, wide at the note, their tips up and down
    if (t >= 140) b.ink(Ink.WHITE) {
        for (sd in intArrayOf(-1, 1)) {
            val tip = cy - 7.5 * w
            b.shade(Mask().poly(12.0 + sd * 4, cy - 2.5, 12.0 + sd * 12, tip, 12.0 + sd * 10.6, tip + 3.0 + w, 12.0 + sd * 8.5, cy + 2.6 - 3.0 * w, 12.0 + sd * 4, cy + 3.0), 0.7)
        }
    }
    val y = rnd(cy)
    val note = Mask().rect(rnd(12 - 5 * s), rnd(y - 4 * s), rnd(12 + 5 * s), rnd(y + 4 * s))
    val holes = Mask()
    if (t >= 140) { holes.add(mask { x, yy -> abs(hypot(x - 12.0, yy - y.toDouble()) - 2.8) < 0.5 }) }
    b.ink(Ink.GREEN) { b.front(note.cut(holes), 0.65, holes) }
    if (t >= 140) b.ink(Ink.YELLOW) { b.set(12, y, 1.0); b.set(12, y - 1, 1.0); b.set(12, y + 1, 1.0) }
}

// ========== phone

private fun handsetS(b: Buf, t: Double) { // an old telephone over the word, its handset hopping
    val ring = (t % 900) < 600
    val h = if (ring && tk(t, 80.0) % 2 == 0) 1 else 0
    b.pen = Ink.RED
    for (x in 7..17) b.put(x, 2 - h, 0.85); for (x in intArrayOf(7, 8, 16, 17)) b.put(x, 3 - h, 0.85)
    for (y in 4..7) for (x in 11 - (y - 4)..13 + (y - 4)) b.put(x, y, if (y == 5 && x == 12) 0.0 else 0.55)
    if (ring) b.ink(Ink.YELLOW) { b.put(5, 2, 0.7); b.put(19, 2, 0.7); b.put(5, 4, 0.5); b.put(19, 4, 0.5) }
}

private fun rotaryPhone(b: Buf, t: Double) {
    val s = pop(t)
    val ring = t >= 300 && (t - 300) % 800 < 560
    val j = if (ring && tk(t, 60.0) % 2 == 0) 1 else 0
    b.pen = Ink.RED
    val body = Mask().poly(12 - 5.0 * s, 10.5, 12 + 5.0 * s, 10.5, 12 + 8.5 * s, 19.0, 12 - 8.5 * s, 19.0).rect(rnd(12 - 8 * s), 19, rnd(12 + 8 * s), 21)
    val dial = Mask().circle(12.0, 15.5, 3.9)
    b.shade(body.cut(dial), 0.6, dial)
    if (t >= 140) b.ink(Ink.CREAM) {
        val turn = if (t > 300) 0.0 else t / 200
        for (k in 0 until 8) { val a = k * PI / 4 + turn; b.set(rnd(12 + 2.8 * cos(a)), rnd(15.5 + 2.8 * sin(a)), 0.85) }
        b.set(12, 15, 0.5); b.set(12, 16, 0.5)
    }
    // the handset, hopping on its cradle as it rings
    val y = 7.0 - 2 * j
    val tilt = if (j == 1) (if (tk(t, 120.0) % 2 == 0) 0.8 else -0.8) else 0.0
    val hand = Mask().seg(5.0, y - tilt, 19.0, y + tilt, 2.6).circle(4.5, y + 1.6 - tilt, 2.3).circle(19.5, y + 1.6 + tilt, 2.3)
    b.front(hand, 0.85)
    if (ring) b.ink(Ink.YELLOW) { for (sd in intArrayOf(-1, 1)) for (k in 0..1) { val x = 12 + sd * (9 + k * 2); b.put(x, 13 + k, 0.8 - 0.2 * j); b.put(x, 14 + k, 0.8 - 0.2 * j) }; b.put(12, 2 - j, 0.9); b.put(8, 2, 0.6); b.put(16, 2, 0.6) }
}

private val HANDSET = listOf("##....", "##....", "##....", ".##...", "..####", "...##.")

private fun callS(b: Buf, t: Double) { // a green call button over the word, rings round it
    b.ink(Ink.GREEN) { b.disc(12.0, 3.5, 2.8, 0.75) }
    for ((x, y) in listOf(11 to 2, 11 to 3, 12 to 4, 13 to 4)) b.set(x, y, 0.0)
    for (k in 0..1) { val q = (t / 800 + k * 0.5) % 1.0; b.ink(Ink.GREEN) { for (s in intArrayOf(-1, 1)) for (y in 2..5) b.dot(12 + s * (4.5 + 4 * q - abs(y - 3.5) * 0.4), y.toDouble(), 0.8 * (1 - q)) } }
}

private fun callButton(b: Buf, t: Double) {
    val taken = t >= 950
    val u = ease((t - 950) / 200)
    val r = 7.6 * pop(t) - 1.0 * u
    val cy = 12 - 4 * u
    val shake = if (!taken && (t % 500) < 280 && t > 220) (if (tk(t, 60.0) % 2 == 0) 1 else -1) else 0
    if (!taken && t > 140) for (k in 0..1) { val q = (t / 700 + k * 0.5) % 1.0; b.ink(Ink.GREEN) { b.ring(12.0, 12.0, 8.2 + 4 * q, 1.0, 0.65 * (1 - q)) } }
    val disc = Mask().circle(12.0, cy, r)
    val hand = Mask()
    val y0 = rnd(cy)
    // the handset, aslant: the two cups and the grip between them
    if (t >= 140) hand.seg(9.0 + shake, y0 - 2.0, 14.0 + shake, y0 + 3.0, 1.6).circle(9.4 + shake, y0 - 3.0, 1.5).circle(15.0 + shake, y0 + 2.6, 1.5).cut(11 + shake, y0 - 1).cut(12 + shake, y0)
    b.ink(Ink.GREEN) { b.shade(disc.cut(hand), 0.7, hand) }
    // answered: a voice runs under the button
    if (u >= 1) b.ink(Ink.WHITE) { for (k in -4..4) { val h = rnd(0.6 + 2.2 * abs(sin(t / 90 + k * 1.3)) * (1 - abs(k) / 7.0)); for (d in -h..h) b.put(12 + k * 2, 20 + d, 0.9) } }
}

// ========== clock

private fun cuckooS(b: Buf, t: Double) { // a birdhouse clock over the word: the bird pops out
    val out = (t % 900) < 450
    b.ink(Ink.BROWN) { for (y in 0..3) for (x in 12 - y * 2..12 + y * 2) b.put(x, y, 0.55); for (y in 4..7) for (x in 7..17) if (abs(x - 12) > 2) b.put(x, y, 0.4) }
    b.ink(Ink.YELLOW) { if (out) { b.disc(12.0, 4.5, 1.5, 0.95); b.ink(Ink.RED) { b.set(12, 5, 0.9) } } else b.put(12, 4, 0.35) }
}

private fun cuckoo(b: Buf, t: Double) {
    val s = pop(t)
    val out = t >= 420 && (t - 420) % 480 < 330
    b.ink(Ink.BROWN) {
        val wall = Mask().rect(rnd(12 - 6 * s), 8, rnd(12 + 6 * s), 18)
        val dial = Mask().circle(12.0, 14.0, 3.3)
        b.shade(wall.cut(dial), 0.45, dial)
    }
    b.ink(Ink.RED) { b.front(Mask().poly(12.0, 0.0, 12 + 9.5 * s, 9.0, 12 - 9.5 * s, 9.0).cut(Mask().poly(12.0, 3.4, 17.5, 9.2, 6.5, 9.2)), 0.65) }
    if (t < 140) return
    b.ink(Ink.CREAM) { Grid.each { x, y -> if (hypot(x - 12.0, y - 14.0) <= 3.3) b.put(x, y, 0.75) } }
    b.set(12, 14, 0.0); b.set(12, 13, 0.0); b.set(12, 12, 0.0); b.set(13, 14, 0.0)
    // the pendulum and the cones on their chains
    val a = 0.6 * sin(t / 160)
    b.ink(Ink.AMBER) { b.soft(12.0, 19.0, 12 + 4 * sin(a), 19 + 3 * cos(a), 0.5); b.disc(12 + 4 * sin(a), 19 + 3.4 * cos(a), 1.1, 0.95) }
    b.ink(Ink.BROWN) { for (y in 19..20) { b.put(7, y, 0.35); b.put(17, y + 1, 0.35) }; for (y in 20..22) b.put(7, y, 0.7); for (y in 21..22) b.put(17, y, 0.7) }
    // the little door under the gable: dark, then the bird leans out
    b.off(Mask().rect(10, 5, 14, 9))
    if (out) {
        val bird = Mask().circle(12.0, 6.5, 3.2)
        b.ink(Ink.YELLOW) { b.front(bird, 0.85) }
        b.set(10, 6, 0.0); b.set(14, 6, 0.0)
        b.ink(Ink.RED) { b.set(12, 7, 1.0); b.set(12, 8, if ((t - 420) % 240 < 120) 1.0 else 0.0) }
    } else b.ink(Ink.BROWN) { for (y in 6..9) { b.set(10, y, 0.3); b.set(14, y, 0.3) } }
}

private fun alarmS(b: Buf, t: Double) { // a little alarm clock rattles over the word
    val ring = (t % 1100) < 750
    val j = if (ring) (if (tk(t, 70.0) % 2 == 0) 0 else 1) else 0
    b.ink(Ink.RED) { b.put(9 + j, 1, 0.9); b.put(10 + j, 0, 0.9); b.put(9 + j, 2, 0.6); b.put(14 + j, 0, 0.9); b.put(15 + j, 1, 0.9); b.put(15 + j, 2, 0.6) }
    b.ink(Ink.CYAN) { b.ring(12.0 + j, 4.0, 2.8, 1.0, 0.7) }
    b.ink(Ink.WHITE) { b.put(12 + j, 4, 1.0); b.put(12 + j, 3, 1.0); b.put(13 + j, 4, 1.0) }
    if (ring) b.ink(Ink.YELLOW) { for (s in intArrayOf(-1, 1)) { b.put(12 + s * 6, 2 + j, 0.8); b.put(12 + s * 7, 4 - j, 0.6) } }
}

private fun alarm(b: Buf, t: Double) {
    val s = pop(t)
    val ring = t >= 400
    val j = if (ring && (t - 400) % 600 < 440) (if (tk(t, 55.0) % 2 == 0) 1 else -1) else 0
    val cx = 12.0 + j
    val legs = Mask().seg(7.0 + j, 19.0, 5.0 + j, 22.0, 1.8).seg(17.0 + j, 19.0, 19.0 + j, 22.0, 1.8)
    b.ink(Ink.SILVER) { b.shade(legs, 0.5) }
    b.ink(Ink.AMBER) {
        for (sd in intArrayOf(-1, 1)) b.shade(mask { x, y -> hypot(x - cx - sd * 5.5, y - 5.5) <= 3.4 && (x - cx) * sd * 0.6 - (y - 5.5) >= 5.5 * 0.6 - 0.8 }, 0.75)
        b.shade(Mask().rect(rnd(cx), 2, rnd(cx), 4), 0.8) // the hammer
    }
    b.ink(Ink.RED) { b.front(Mask().circle(cx, 13.5, 7.4 * s), 0.6) }
    if (t < 140) return
    b.ink(Ink.WHITE) { b.shade(Mask().circle(cx, 13.5, 5.4), 0.75, over = true) }
    // seven o'clock
    b.ink(Ink.BLUE) { for (k in 0..4) b.set(rnd(cx), 13 - k, if (k < 4) 0.0 else 0.75); for (k in 1..3) b.set(rnd(cx - k * 0.6), 13 + k, 0.0) }
    if (ring) b.ink(Ink.YELLOW) {
        for (k in 0..1) { val q = ((t - 400) / 400 + k * 0.5) % 1.0; Grid.each { x, y -> val d = hypot(x - 12.0, y - 11.0); if (abs(x - 12) > 8 && y < 13 && abs(d - 9.5 - 3.5 * q) < 0.6) b.put(x, y, 0.95 * (1 - q * 0.6)) } }
    }
}

// ========== window and room

private fun shuttersS(b: Buf, t: Double) { // a window over the word: its shutters open on the light
    val q = clamp(1.6 * abs(sin(t / 520 + 0.5)) - 0.3, 0.0, 1.0)
    b.ink(Ink.YELLOW) { for (y in 2..6) for (x in 9..15) if (x != 12 && y != 4) b.put(x, y, 0.25 + 0.65 * q) }
    val w = rnd(3 * q)
    b.ink(Ink.BROWN) { for (y in 2..6) for (k in 0..1) { b.put(8 - k - w, y, 0.6); b.put(16 + k + w, y, 0.6) }; for (x in 7..17) b.put(x, 7, 0.45) }
}

private fun catOnSill(b: Buf, t: Double) {
    val s = pop(t)
    // a lit window in the night, the moon in it
    b.ink(Ink.AMBER) { Grid.each { x, y -> if (x in rnd(12 - 8 * s)..rnd(12 + 8 * s) && y in 3..18) b.put(x, y, 0.72 - 0.012 * y) } }
    b.ink(Ink.WHITE) { if (t >= 140) b.shade(Mask().circle(17.0, 7.0, 2.3), 0.95, over = true) }
    b.ink(Ink.BROWN) { b.shade(Mask().rect(2, 19, 22, 20), 0.7) }
    if (t < 140) return
    // the cat, dark against it
    val look = t in 700.0..1250.0
    val hx = 10.0 + (if (look) 1 else 0)
    val cat = Mask().ellipse(10.5, 15.5, 3.8, 4.4).circle(hx, 10.4, 3.2).poly(hx - 3.3, 9.5, hx - 3.0, 5.0, hx - 0.2, 8.0).poly(hx + 3.3, 9.5, hx + 3.0, 5.0, hx + 0.2, 8.0)
    for (i in cat.m.indices) if (i / 25 > 18) cat.m[i] = false
    b.off(cat)
    if (t % 900 > 110) b.ink(Ink.LIME) { b.set(rnd(hx) - 1, 10, 1.0); b.set(rnd(hx) + 1, 10, 1.0) }
    // its tail hangs over the sill and sways
    b.ink(Ink.SILVER) {
        val sw = 1.8 * sin(t / 230)
        for (k in 0..3) { val x = rnd(14.0 + sw * k / 3); if (k == 0) { b.set(14, 19, 0.0); b.set(14, 20, 0.0) } else b.put(x, 20 + k, 0.65) }
    }
}

private val Z3 = listOf("###", ".#.", "###")

private fun bedS(b: Buf, t: Double) { // a little bed under the word, the blanket breathes
    val br = if (sin(t / 330) > 0) 1 else 0
    b.ink(Ink.BROWN) { for (y in 18..23) b.put(6, y, 0.6); for (x in 6..18) b.put(x, 22, 0.6); for (y in 20..23) b.put(18, y, 0.6) }
    b.ink(Ink.SKIN) { b.put(8, 20, 0.9); b.put(8, 19, 0.9); b.put(9, 20, 0.9) }
    b.ink(Ink.WHITE) { b.put(7, 21, 0.7); b.put(8, 21, 0.7); b.put(9, 21, 0.7) }
    b.ink(Ink.BLUE) { for (x in 10..17) for (y in 20 - (if (x in 11..14) br else 0)..21) b.put(x, y, 0.6) }
}

private fun bed(b: Buf, t: Double) {
    val s = pop(t)
    val br = sin((t - 200) / 280)
    b.ink(Ink.BROWN) { b.shade(Mask().rect(2, rnd(20 - 10 * s), 3, 20).rect(21, rnd(20 - 6 * s), 22, 20).rect(3, 18, 21, 19), 0.6) }
    b.ink(Ink.WHITE) { b.shade(Mask().rect(4, 15, 9, 17), 0.7) }
    if (t < 140) return
    val head = Mask().circle(7.0, 12.6, 2.7)
    b.ink(Ink.SKIN) { b.front(head, 0.8); b.set(6, 13, 0.0); b.set(8, 13, 0.0); b.set(7, 15, 0.2) }
    b.ink(Ink.BROWN) { for (x in 5..8) b.set(x, 10, 0.6); b.set(4, 11, 0.6); b.set(4, 12, 0.6) }
    // the blanket over the sleeper, rising and falling, a patch pattern on it
    val blanket = mask { x, y -> x in 10..20 && y <= 17 && y >= rnd(12.6 - 1.1 * br * exp2((x - 13) / 3.0) + 0.16 * (x - 10)) }
    b.ink(Ink.BLUE) { b.shade(blanket, 0.6) }
    b.ink(Ink.SKY) { Grid.each { x, y -> if (blanket[x, y] && (x - 10) % 3 == 1 && y % 3 == 0) b.set(x, y, 0.95) } }
    b.ink(Ink.CREAM) { b.shade(mask { x, y -> hypot(x - 18.0, y - 5.5) <= 3.3 && hypot(x - 19.9, y - 4.5) > 2.7 }, 0.85) }
    for (k in 0..1) { val q = (t / 1100 + k * 0.5) % 1.0; b.ink(Ink.SKY) { b.sprite(Z3, 9 + rnd(3 * q), 7 - rnd(5 * q), 0.9 * (1 - q * 0.8)) } }
}

private fun exp2(v: Double) = Math.exp(-v * v)

// ========== mail

private fun mailboxS(b: Buf, t: Double) { // a mailbox under the word: its flag goes up and down
    val up = (t % 1200) < 700
    b.ink(Ink.BLUE) { for (y in 18..21) for (x in 8..15) if (!(y == 18 && (x == 8 || x == 15))) b.put(x, y, 0.65) }
    b.set(9, 20, 0.0); b.set(10, 20, 0.0); b.set(11, 20, 0.0)
    b.ink(Ink.BROWN) { b.put(12, 22, 0.5); b.put(12, 23, 0.5); b.put(12, 24, 0.5) }
    b.ink(Ink.RED) { if (up) { for (y in 17..20) b.put(17, y, 0.9); b.put(18, 17, 0.9); b.put(19, 17, 0.9); b.put(18, 18, 0.9); b.put(19, 18, 0.9) } else for (x in 17..20) { b.put(x, 20, 0.6); if (x > 18) b.put(x, 21, 0.6) } }
}

private fun mailbox(b: Buf, t: Double) {
    val s = pop(t)
    val inside = t >= 720
    val flag = ease((t - 850) / 180)
    b.ink(Ink.BROWN) { b.shade(Mask().rect(12, 17, 14, 24), 0.45) }
    val mail = rnd(-9 + 17 * ease((t - 200) / 520))
    val hop = if (t in 720.0..800.0) 1 else 0
    val body = mask { x, y -> x in rnd(13 - 6 * s)..rnd(13 + 7 * s) && y in 7 - hop..16 && (y > 10 - hop || hypot((x - clamp(x.toDouble(), 10.0, 17.0)), y - 10.5 + hop) <= 3.6) }
    b.ink(Ink.BLUE) { b.shade(body, 0.6) }
    if (t < 140) return
    // the mouth: dark while open, its flap down; then shut
    if (!inside) {
        b.off(Mask().rect(7, 9, 9, 15))
        b.ink(Ink.SKY) { for (x in 3..6) b.put(x, 16, 0.6) }
        // the letter slides in; what is past the mouth is inside
        val letter = Mask().rect(mail, 10, mail + 7, 14)
        for (i in letter.m.indices) if (i % 25 > 9) letter.m[i] = false
        b.ink(Ink.WHITE) { b.off(letter); b.shade(letter, 0.85, over = true); for ((x, y) in listOf(1 to 11, 2 to 12, 3 to 13, 4 to 13, 5 to 12, 6 to 11)) if (letter[mail + x, y]) b.set(mail + x, y, 0.15) }
    } else b.ink(Ink.SKY) { for (y in 9..15) b.set(8, y, 0.85); b.set(9, 12, 0.0) }
    // the flag swings up
    val a = flag * PI / 2
    val fx = 16.0
    val fy = 12.0
    val pole = Mask().seg(fx, fy, fx + 8 * cos(a), fy - 8 * sin(a), 1.0)
    if (flag > 0.9) pole.rect(16, 2, 19, 4) else if (flag < 0.1) pole.rect(21, 12, 23, 14)
    b.ink(Ink.RED) { b.front(pole, 0.95) }
    if (flag >= 1) b.ink(Ink.YELLOW) { for (k in 0..2) { val a2 = -0.4 - k * 0.7; b.dot(17 + 5.5 * cos(a2), 3.5 - 4.0 * sin(a2 + PI) * 0.6, 0.8 * max(0.0, sin((t - 1030) / 110))) } }
}

private fun bottleS(b: Buf, t: Double) { // a bottle bobs on the waves under the word
    val y = 19 + (if (sin(t / 300) > 0) 1 else 0)
    b.ink(Ink.ICE) { for (x in 8..13) { b.put(x, y - 1, 0.6); b.put(x, y + 1, 0.6) }; b.put(7, y, 0.6); b.put(14, y, 0.6); b.put(15, y, 0.6) }
    b.ink(Ink.CREAM) { for (x in 9..12) b.put(x, y, 1.0) }
    b.ink(Ink.BROWN) { b.put(16, y, 0.9) }
    b.ink(Ink.BLUE) { for (x in 0 until 25) b.put(x, 21 + rnd(0.8 * sin(x * 0.8 + t / 200)) + 1, 0.5) }
}

private fun bottle(b: Buf, t: Double) {
    val s = pop(t)
    // it lies flat and bobs by whole cells: turned a little, its thin outline came out ragged
    val cy = 11 + rnd(1.3 * sin(t / 260))
    fun u(x: Int, y: Int) = (x - 11) / s
    fun v(x: Int, y: Int) = (y - cy) / s
    val glass = mask { x, y -> val uu = u(x, y); val w = abs(v(x, y)); (uu in -8.5..3.0 && w <= 4.1 && !(uu < -7.6 && w > 3.3)) || (uu in 3.0..5.2 && w <= 4.1 - (uu - 3.0) * 1.2) || (uu in 5.0..8.5 && w <= 1.6) }
    val inner = mask { x, y -> glass[x, y] && glass[x - 1, y] && glass[x + 1, y] && glass[x, y - 1] && glass[x, y + 1] }
    b.ink(Ink.MINT) { Grid.each { x, y -> if (glass[x, y]) b.put(x, y, if (inner[x, y]) 0.25 else 0.8) } }
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (inner[x, y] && abs(v(x, y) + 2.6) < 0.5 && u(x, y) in -6.0..-3.0) b.put(x, y, 1.0) } } // a shine
    if (t >= 140) {
        val note = mask { x, y -> u(x, y) in -5.5..2.0 && abs(v(x, y)) <= 1.7 }
        b.ink(Ink.CREAM) { b.shade(note, 0.9, over = true) }
        b.ink(Ink.RED) { Grid.each { x, y -> if (note[x, y] && abs(u(x, y) + 1.7) < 0.55) b.set(x, y, 0.9) } } // a ribbon round it
        b.ink(Ink.BROWN) { b.shade(mask { x, y -> u(x, y) in 8.5..10.8 && abs(v(x, y)) <= 1.3 }, 0.8) }
    }
    // the sea in front of its lower side, a light crest on it
    Grid.each { x, y ->
        val top = 16.5 + 1.1 * sin(x * 0.55 + t / 190)
        if (y >= rnd(top)) b.ink(if (y == rnd(top)) Ink.ICE else Ink.BLUE) { b.set(x, y, if (y == rnd(top)) 0.75 else if ((y + tk(t, 400.0)) % 3 == 0) 0.2 else 0.32) }
    }
}

// ========== past

private fun tvS(b: Buf, t: Double) { // an old television over the word, snow on its screen
    b.ink(Ink.SILVER) { b.put(10, 0, 0.6); b.put(11, 1, 0.6); b.put(14, 0, 0.6); b.put(13, 1, 0.6) }
    b.ink(Ink.BROWN) { for (x in 7..17) for (y in 2..7) if (y == 2 || y == 7 || x == 7 || x >= 16) b.put(x, y, 0.55) }
    val f = tk(t, 80.0)
    b.ink(Ink.ICE) { for (x in 8..15) for (y in 3..6) b.put(x, y, 0.9 * hash(x * 7.0 + y * 31 + f * 13)) }
}

private val TV_FACE = listOf("..........", "..##..##..", "..##..##..", "..........", ".#......#.", "..#....#..", "...####...", "..........")

private fun oldTv(b: Buf, t: Double) {
    val s = pop(t)
    b.ink(Ink.SILVER) { if (t >= 140) { b.soft(11.0, 6.0, 7.0, 0.5, 0.6); b.soft(13.0, 6.0, 17.5, 0.5, 0.6) } }
    val case = box(rnd(12 - 10 * s), rnd(13.5 - 7 * s), rnd(12 + 10 * s), rnd(13.5 + 6 * s))
    val screen = box(4, 8, 16, 18)
    b.ink(Ink.BROWN) { b.shade(if (t >= 140) case.cut(screen) else case, 0.5, if (t >= 140) screen else null); b.shade(Mask().rect(5, 20, 6, 22).rect(18, 20, 19, 22), 0.4) }
    if (t < 140) return
    b.ink(Ink.AMBER) { b.set(19, 10, 1.0); b.set(19, 13, 0.8); for (y in 16..18) b.set(19, y, 0.1) }
    val on = t >= 620
    val roll = t in 620.0..760.0
    val f = tk(t, 60.0)
    Grid.each { x, y ->
        if (!screen[x, y]) return@each
        val snow = hash(x * 7.0 + y * 31 + f * 13)
        // a face from an old film comes out of the snow, lines run over it
        val cell = TV_FACE.getOrNull(y - 9 - (if (roll) 3 else 0))?.getOrNull(x - 5) == '#'
        val v = if (!on) 0.15 + 0.75 * snow * snow else if (cell) 0.0 else 0.62 + 0.12 * snow - (if ((y + tk(t, 70.0)) % 11 == 0) 0.3 else 0.0)
        b.ink(if (on) Ink.CREAM else Ink.ICE) { b.set(x, y, v) }
    }
}

private val BACK_S = listOf("...#...#", "..##..##", ".###.###", "..##..##", "...#...#")

private fun rewindS(b: Buf, t: Double) { // the rewind sign over the word runs to the left
    for (k in 0..2) { val on = 2 - tk(t, 150.0) % 3 == k; for (r in 0..4) for (c in 0..2) if (BACK_S[r][c + 1] == '#') b.ink(Ink.SKY) { b.put(7 + k * 4 + c, 2 + r, if (on) 1.0 else 0.4) } }
}

private fun rewindYears(b: Buf, t: Double) {
    // the years run back, fast, then stop on one; the rim turns against the clock
    val q = ease((t - 100) / 1150)
    val year = (2020 - rnd(35 * q)).toString()
    val stopped = q >= 1
    val turn = -(if (t < 1250) t / 130 else 1250 / 130.0)
    b.ink(Ink.SILVER) { for (c in Grid.RIM) { val p = ((c.angle - turn) / (2 * PI) * 12 % 1 + 1) % 1; if (p < 0.4) b.put(c.x, c.y, 0.55) } }
    val x = (25 - Font.width(year)) / 2
    val jump = if (!stopped && t > 100) tk(t, 50.0) % 2 else 0
    b.ink(if (stopped) Ink.YELLOW else Ink.WHITE) { Font.draw(b, year, x, 8 + jump, 1.0) }
    if (!stopped) b.ink(Ink.SKY) { for (k in 0..2) { val on = 2 - tk(t, 110.0) % 3 == k; for (r in 0..4) for (c in 0..2) if (BACK_S[r][c + 1] == '#') b.put(7 + k * 4 + c, 17 + r, if (on) 1.0 else 0.4) } }
    else b.ink(Ink.RED) { b.sprite(listOf(".#.#.", "#####", "#####", ".###.", "..#.."), 10, 17, if (tk(t, 180.0) % 2 == 0) 1.0 else 0.7) }
}

// ========== glass and coffee

private fun corkS(b: Buf, t: Double) { // a bottle lies under the word: its cork shoots off, foam after it
    val u = t % 1200
    b.ink(Ink.GREEN) { for (x in 4..10) for (y in 19..22) b.put(x, y, 0.55); for (x in 11..13) for (y in 20..21) b.put(x, y, 0.55) }
    b.ink(Ink.CREAM) { for (x in 6..8) for (y in 20..21) b.put(x, y, 0.8) }
    b.ink(Ink.AMBER) { if (u < 250) b.put(14, 20, 1.0) else b.dot(14 + (u - 250) / 45, 20 - 2 * sin(up(u, 250.0, 400.0) * PI), 1.0); if (u < 250) b.put(14, 21, 1.0) }
    if (u > 250) b.ink(Ink.WHITE) { for (k in 0..5) { val q = ((u - 250) / 420 + k / 6.0) % 1.0; b.dot(14 + 7 * q, 20.5 + (k - 2.5) * 0.8 * q + 2 * q * q, 0.9 * (1 - q)) } }
}

private fun champagne(b: Buf, t: Double) {
    val s = pop(t)
    val popAt = 480.0
    val j = if (t in 220.0..popAt) (if (tk(t, 55.0) % 2 == 0) 1 else -1) else 0
    val bottle = Mask().rect(rnd(12 - 4 * s) + j, 15, rnd(12 + 4 * s) + j, 24).poly(8.0 + j, 15.0, 10.6 + j, 11.0, 13.4 + j, 11.0, 16.0 + j, 15.0).rect(11 + j, 8, 13 + j, 12)
    b.ink(Ink.GREEN) { b.shade(bottle, 0.55) }
    if (t < 140) return
    b.ink(Ink.CREAM) { b.shade(Mask().rect(9 + j, 17, 15 + j, 20), 0.85, over = true) }
    b.ink(Ink.RED) { b.set(12 + j, 18, 0.9); b.set(11 + j, 19, 0.9); b.set(12 + j, 19, 0.9); b.set(13 + j, 19, 0.9) }
    b.ink(Ink.AMBER) { for (y in 9..12) for (x in 11..13) b.set(x + j, y, if (y % 2 == 0) 0.9 else 0.65) }
    val u = t - popAt
    val cork = if (u < 0) 5 else 5 - rnd(u / 22)
    b.ink(Ink.BROWN) { b.shade(Mask().rect(11 + j, cork + 1, 13 + j, cork + 2).rect(10 + j, cork - 1, 14 + j, cork), 0.85) }
    if (u < 0) return
    if (u < 110) b.ink(Ink.YELLOW) { for (k in 0 until 8) { val a = k * PI / 4; b.soft(12 + 3 * cos(a), 7 + 3 * sin(a), 12 + 6 * cos(a), 7 + 6 * sin(a), 1.0) } }
    // the foam: a fountain falling to both sides
    for (k in 0 until 40) {
        val q = u / 620 + hash(k + 3)
        if (q < hash(k + 3) * 1.0 + 0.02) continue
        val p = q % 1.0
        val vx = (hash(k * 3 + 1) - 0.5) * 17
        val top = 6 + 5 * hash(k * 5 + 2)
        b.ink(if (k % 3 == 0) Ink.YELLOW else Ink.WHITE) { b.disc(12 + vx * p, 7.5 - 4 * top * p * (1 - p) * 1.2 + 10 * p * p, 0.55, 1.0 - 0.25 * p) }
    }
}

private val POT_S = listOf("....#....", "..#####..", "#.######.", "#######.#", ".######.#", "..####.#.")
private val POT_TIP = listOf("...##....", ".######..", ".#######.", "#######.#", "#.#####.#", "#..###.#.")

private fun teapotS(b: Buf, t: Double) { // a teapot over the word tips and pours
    val tip = (t % 1300) > 350
    b.sprite(if (tip) POT_TIP else POT_S, 9, 1, 0.75)
    b.tint(Ink.SKY) { _, _ -> true }
    if (tip) b.ink(Ink.AMBER) { for (k in 0..2) b.put(8, 5 + (k + tk(t, 70.0)) % 3, 0.9 - 0.2 * k) }
    b.ink(Ink.CREAM) { for (y in 19..22) for (x in 6..10) if (y < 22 || x in 7..9) b.put(x, y, 0.65); b.put(11, 19, 0.65); b.put(12, 20, 0.65); b.put(11, 21, 0.65) }
    b.ink(Ink.AMBER) { for (x in 7..9) b.set(x, 19, 0.95) }
}

private fun teapot(b: Buf, t: Double) {
    val s = pop(t)
    val tip = ease((t - 180) / 250) * (1 - ease((t - 1250) / 200))
    val a = 0.5 * tip
    val cx = 8.0
    val cy = 7.8
    fun u(x: Int, y: Int) = ((x - cx) * cos(a) + (y - cy) * sin(a)) / s
    fun v(x: Int, y: Int) = (-(x - cx) * sin(a) + (y - cy) * cos(a)) / s
    val pot = mask { x, y ->
        val p = u(x, y); val q = v(x, y)
        (p / 4.7).pow(2) + (q / 4.0).pow(2) <= 1 || (p in 3.0..8.2 && abs(q - 1.6 + (p - 3) * 0.75) < 1.15) || (abs(p) < 0.9 && q in -5.8..-3.6) ||
            (p < -3.4 && abs(hypot(p + 4.6, q * 0.9) - 2.4) < 0.62)
    }
    b.ink(Ink.SKY) { b.shade(pot, 0.7) }
    if (t >= 140) b.ink(Ink.WHITE) { Grid.each { x, y -> if (abs(v(x, y) + 2.2) < 0.5 && abs(u(x, y)) < 3.4) b.set(x, y, 0.2) } } // the rim of the lid
    // the cup fills
    val full = up(t, 480.0, 750.0)
    val cup = Mask().poly(11.0, 15.0, 21.0, 15.0, 19.5, 21.0, 12.5, 21.0).rect(10, 22, 22, 22)
    cup.add(mask { x, y -> x > 20 && abs(hypot(x - 20.6, y - 17.5) - 1.9) < 0.55 })
    b.ink(Ink.CREAM) { b.front(cup, 0.55) }
    val level = 20.5 - 5.0 * full
    b.ink(Ink.AMBER) { for (y in 16..20) for (x in 12..20) if (cup[x - 1, y] && cup[x + 1, y] && x < 20 - (y - 15) / 4) b.set(x, y, if (y >= level) 0.95 else 0.08) }
    if (tip > 0.7 && t in 430.0..1290.0) b.ink(Ink.AMBER) { val sx = cx + 8.2 * cos(a) + 2.4 * sin(a); val sy = cy + 8.2 * sin(a) - 2.4 * cos(a); for (y in rnd(sy) + 1..rnd(level)) b.set(rnd(sx + 0.6), y, if ((y + tk(t, 45.0)) % 4 == 0) 1.0 else 0.75) }
    if (full > 0.8) b.ink(Ink.SILVER) { for (k in 0..1) for (y in 9..13) b.put(17 + k * 3 + rnd(0.8 * sin(y * 0.9 + t / 180 + k)), y, 0.12 * (y - 7)) }
}

// ========== camera, film, code, plane

private fun corners(b: Buf, x0: Int, y0: Int, x1: Int, y1: Int, n: Int, v: Double) {
    for (k in 0 until n) for ((x, dx) in listOf(x0 to 1, x1 to -1)) for ((y, dy) in listOf(y0 to 1, y1 to -1)) { b.put(x + dx * k, y, v); b.put(x, y + dy * k, v) }
}

private fun finderS(b: Buf, t: Double) { // a viewfinder closes in on the word, its red light on
    val u = t % 1400
    val k = if (u < 250) 0 else 1
    val lock = u > 500
    b.ink(if (lock) Ink.GREEN else Ink.WHITE) { corners(b, 5 + k, 3 + k, 19 - k, 21 - k, 3, if (lock) 0.95 else 0.65) }
    if (tk(t, 350.0) % 2 == 0) b.ink(Ink.RED) { b.put(12, 1, 1.0); b.put(11, 1, 0.8); b.put(12, 2, 0.8); b.put(11, 2, 0.8) }
}

private fun viewfinder(b: Buf, t: Double) {
    val shot = t - 1050
    if (shot in 0.0..90.0) { Grid.each { x, y -> b.put(x, y, 0.8) }; return }
    val lock = t >= 600
    val k = if (t < 250) 0 else if (t < 420) 2 else if (t < 600) 1 else 2
    b.ink(if (lock) Ink.GREEN else Ink.WHITE) { corners(b, 3 + k, 3 + k, 21 - k, 21 - k, 4, if (lock) 1.0 else 0.7) }
    if (tk(t, 300.0) % 2 == 0) b.ink(Ink.RED) { b.put(12, 1, 1.0); b.put(11, 1, 1.0); b.put(12, 2, 1.0); b.put(11, 2, 1.0) }
    // the face: a blur, then sharp
    b.pen = Ink.SKIN
    val blur = if (t < 250) 2.5 else if (t < 420) 1.2 else if (t < 600) 1.8 else 0.0
    if (blur > 0) { Grid.each { x, y -> val d = hypot(x - 12.0, y - 12.5); val c = clamp((5.4 + blur - d) / (2 * blur), 0.0, 1.0); if (c > 0) b.put(x, y, 0.55 * c) }; return }
    val holes = Mask().cells(10, 11, 10, 12, 14, 11, 14, 12)
    if (shot < 0) holes.cells(11, 15, 12, 15, 13, 15) else holes.fill { x, y -> y >= 14 && hypot(x - 12.0, y - 13.0) <= 3.2 }
    if (shot > 250) { holes.cut(14, 11); holes.cells(13, 12, 15, 12) }
    b.shade(Mask().circle(12.0, 12.5, 5.6).cut(holes), 0.7, holes)
    b.ink(Ink.BROWN) { Grid.each { x, y -> if (y <= 9 && hypot(x - 12.0, y - 12.5) <= 5.6) b.set(x, y, 0.45) } } // the hair
}

private val CORN_S = listOf("##", "##")

private fun popcornS(b: Buf, t: Double) { // popcorn hops over the word out of the bucket's edge
    for (k in 0..4) {
        val q = (t / 620 + k * 0.37) % 1.0
        b.ink(if (k % 2 == 0) Ink.CREAM else Ink.YELLOW) { b.sprite(CORN_S, 5 + k * 3 + (if (q > 0.5) 1 else 0), 6 - rnd(16 * q * (1 - q)), 0.85) }
    }
    for (x in 6..18) b.ink(if (x / 2 % 2 == 0) Ink.RED else Ink.WHITE) { for (y in 19..22) if (x in 6 + (y - 19) / 2..18 - (y - 19) / 2) b.put(x, y, if (x / 2 % 2 == 0) 0.7 else 0.35) }
}

private fun popcorn(b: Buf, t: Double) {
    val s = pop(t)
    // the bits that jump, behind and over the heap
    if (t > 200) for (k in 0 until 7) {
        val q = ((t - 200) / 560 + hash(k + 11)) % 1.0
        val x = 12 + (hash(k * 3 + 5) - 0.5) * 8 + (hash(k * 7 + 2) - 0.5) * 12 * q
        val y = 10 - 34 * (0.55 + 0.45 * hash(k + 1)) * q * (1 - q)
        b.ink(Ink.CREAM) { b.disc(x, y, 1.0, 0.95) }
    }
    val heap = Mask()
    for ((x, y, r) in listOf(Triple(6.5, 10.0, 1.9), Triple(9.5, 8.6, 2.1), Triple(12.8, 7.8, 2.3), Triple(16.0, 9.0, 2.0), Triple(18.0, 10.4, 1.7), Triple(11.0, 10.4, 2.0), Triple(14.5, 10.6, 2.0))) {
        val m = Mask().circle(12 + (x - 12) * s, y, r * s)
        b.ink(if (x.toInt() % 2 == 0) Ink.CREAM else Ink.YELLOW) { b.shade(m, 0.7, over = true) }
        heap.add(m)
    }
    val bucket = Mask().poly(12 - 7.4 * s, 11.6, 12 + 7.4 * s, 11.6, 12 + 5.2 * s, 23.0, 12 - 5.2 * s, 23.0)
    b.ink(Ink.RED) { b.shade(bucket, 0.65, over = true) }
    Grid.each { x, y -> if (bucket[x, y]) { val c = (x - 12) / (7.4 - (y - 11.6) * 0.19); val st = floor((c + 1) * 3.5).toInt(); if (st % 2 == 1) b.ink(Ink.WHITE) { b.set(x, y, 1.0) } else b.a[y * 25 + x] *= 0.6f } }
}

private val BOT_S = listOf("....#....", "..#####..", "#.#.#.#.#", "###.#.###", "#.#####.#", "..#...#..", "..#####..")

private fun robotS(b: Buf, t: Double) { // a little robot over the word, its eyes blinking
    b.ink(Ink.SILVER) { b.sprite(BOT_S, 8, 1, 0.6) }
    val k = tk(t, 260.0)
    b.ink(Ink.CYAN) { for (x in intArrayOf(11, 13)) { b.set(x, 3, if (k % 5 == 4) 0.0 else 1.0); b.set(x, 4, if (k % 2 == 0) 1.0 else 0.4) } }
    b.ink(Ink.RED) { b.set(12, 1, if (k % 2 == 0) 1.0 else 0.3) }
}

private fun robot(b: Buf, t: Double) {
    val s = pop(t)
    val on = t >= 650
    val bob = if (on && (t - 650) % 440 < 130) 1 else 0
    b.ink(Ink.SILVER) {
        b.shade(Mask().rect(2, 12 - bob, 3, 16 - bob).rect(21, 12 - bob, 22, 16 - bob).rect(12, 4 - bob, 12, 6 - bob), 0.5)
        val head = box(rnd(12 - 8 * s), rnd(13.5 - 7 * s) - bob, rnd(12 + 8 * s), rnd(13.5 + 7 * s) - bob)
        val holes = Mask()
        if (t >= 140) holes.rect(6, 9 - bob, 10, 13 - bob).rect(14, 9 - bob, 18, 13 - bob).rect(7, 16 - bob, 17, 18 - bob)
        b.shade(head.cut(holes), 0.55, holes)
    }
    b.ink(Ink.RED) { b.shade(Mask().circle(12.0, 2.6 - bob, 1.4), if (tk(t, 160.0) % 2 == 0) 1.0 else 0.45) }
    if (t < 140) return
    b.pen = Ink.CYAN
    if (!on) { // it boots: a bar loads in its mouth, the eyes flicker
        for (x in 7..7 + rnd(10 * up(t, 180.0, 420.0))) b.put(x, 17, 0.9)
        if (tk(t, 90.0) % 3 == 0) for (x in intArrayOf(8, 16)) b.put(x, 11, 0.5)
        return
    }
    val look = if (t > 1150) 1 else 0
    if (look == 1) for (cx in intArrayOf(8, 16)) for ((dx, dy) in listOf(-2 to 1, -1 to 0, 0 to -1, 1 to 0, 2 to 1)) { b.put(cx + dx, 11 + dy - bob, 1.0); b.put(cx + dx, 12 + dy - bob, 0.5) } // glad
    else for (cx in intArrayOf(8, 16)) for (dx in -1..1) for (dy in -1..1) b.put(cx + dx, 11 + dy - bob, 1.0)
    for (k in 0..5) { val h = tk(t, 80.0) * 5 + k * 3; for (y in 16..18) if (y == 17 || hash(h + y) > 0.5) b.put(7 + k * 2, y - bob, 0.85) }
}

private val JET_S = listOf("#......", "##.....", "#######", "..##...", "..#....")

private fun takeoffS(b: Buf, t: Double) { // lights run along a runway under the word, a plane lifts off over it
    b.ink(Ink.AMBER) { for (x in 4..20) if (Math.floorMod(x - tk(t, 60.0), 4) == 0) b.put(x, 22, 0.95) else b.put(x, 22, 0.2) }
    val q = (t % 1500) / 1500
    b.ink(Ink.WHITE) { b.sprite(JET_S, 3 + rnd(18 * q), 4 - rnd(5 * q * q), 0.85) }
}

private fun takeoff(b: Buf, t: Double) {
    val lift = ease((t - 350) / 900)
    val a = 0.42 * ease((t - 350) / 350)
    val cx = 10.5 + 2.5 * lift
    val cy = 17.0 - 7.0 * lift
    fun u(x: Int, y: Int) = (x - cx) * cos(a) - (y - cy) * sin(a)
    fun w(x: Int, y: Int) = -(x - cx) * sin(a) - (y - cy) * cos(a)
    // the runway falls away, its lights rushing back
    val ry = 21 + rnd(2 * lift)
    b.ink(Ink.SILVER) { for (x in 0 until 25) b.put(x, ry, 0.25) }
    b.ink(Ink.AMBER) { for (x in 0 until 25) if (Math.floorMod(x + tk(t, 28.0), 6) < 2) b.put(x, ry, 0.95) }
    if (lift > 0.3) b.ink(Ink.SKY) { for ((k, p) in listOf(5 to 5.0, 18 to 18.0).withIndex()) { val x = 27 - ((t / 40 + p.first * 2) % 32); b.shade(Mask().circle(x, p.second, 1.5).circle(x + 2, p.second - 0.6, 1.8).circle(x + 4, p.second, 1.3), 0.25 + 0.05 * k) } }
    val hull = mask { x, y -> val p = u(x, y); val q = w(x, y); abs(p) <= 9.6 && abs(q) <= 2.8 * (1 - (max(0.0, abs(p) - 5.0) / 4.8).pow(2)) || p in -9.8..-5.5 && q in 0.0..6.2 && q <= (-5.0 - p) * 1.35 + 0.6 }
    val wing = mask { x, y -> val p = u(x, y); val q = w(x, y); q in -4.8..-0.9 && p <= 3.0 + q * 1.1 && p >= -1.6 + q * 0.75 }
    val ports = mask { x, y -> hull[x, y] && abs(w(x, y) - 0.9) < 0.5 && u(x, y) in -4.5..5.5 && Math.floorMod(rnd(u(x, y)), 2) == 0 }
    b.ink(Ink.WHITE) { b.front(hull.cut(ports), 0.7, ports) }
    b.ink(Ink.RED) { Grid.each { x, y -> if (hull[x, y] && w(x, y) > 1.5 && u(x, y) < -5.5) b.set(x, y, 0.8) } }
    b.ink(Ink.CYAN) { b.shade(wing, 0.5, over = true) }
    if (lift < 0.15) b.ink(Ink.SILVER) { b.put(rnd(cx) + 4, 20, 0.7); b.put(rnd(cx) - 2, 20, 0.7) }
    else b.ink(Ink.ICE) { for (k in 1..5) { val p = -10.5 - k * 1.3; b.dot(cx + p * cos(a), cy - p * sin(a), 0.6 - 0.1 * k) } }
}

// ========== home, the second round: a tent, a castle, a house in one line, HOME in letters, a block of flats, a hut on chicken legs

private val TENT_S = listOf("....#....", "...###...", "..##.##..", ".##...##.", "##.....##")

private fun tentS(b: Buf, t: Double) { // a little tent under the word, a light flickers in it
    b.ink(Ink.ORANGE) { b.sprite(TENT_S, 8, 18, 0.65) }
    val v = if (tk(t, 170.0) % 4 == 0) 0.6 else 1.0
    b.ink(Ink.YELLOW) { b.put(12, 20, v); for (x in 11..13) b.put(x, 21, v); for (x in 11..13) b.put(x, 22, v * 0.8) }
}

private fun tent(b: Buf, t: Double) {
    val lit = t >= 260
    val s = pop(t)
    b.ink(Ink.GREEN) { b.shade(Mask().rect(0, 21, 24, 22), 0.35) }
    b.ink(Ink.ICE) { for ((i, p) in listOf(4 to 8, 19 to 6, 6 to 4, 21 to 11).withIndex()) b.put(p.first, p.second, 0.35 + 0.35 * sin(t / 170 + i * 2)) }
    b.ink(Ink.ORANGE) { b.shade(Mask().poly(12.0, 20 - 17 * s, 12 - 11.5 * s, 20.5, 12 + 11.5 * s, 20.5), if (lit) 0.6 else 0.45, over = true) }
    if (t < 140) return
    b.ink(Ink.BROWN) { b.set(11, 2, 0.7); b.set(13, 2, 0.7) } // the poles cross on top
    // the door is full of light; then it is zipped up from below, and only the seam is left
    val shut = rnd(13 * ease((t - 900) / 420))
    val door = Mask().poly(12.0, 8.0, 7.2, 20.5, 16.8, 20.5).cut(mask { x, y -> y > 20 - shut && abs(x - 12) > 0 })
    b.off(wide(door))
    if (lit) b.ink(Ink.YELLOW) { Grid.each { x, y -> if (door[x, y]) b.set(x, y, if (tk(t, 120.0) % 5 == 0) 0.85 else 1.0) } }
}

private val CASTLE_S = listOf("#.#...#.#", "###.#.###", "#########", "###...###", "###...###")

private fun castleS(b: Buf, t: Double) { // a little castle under the word, its flag flying
    b.ink(Ink.SILVER) { b.sprite(CASTLE_S, 8, 18, 0.65) }
    b.ink(Ink.RED) { b.put(12, 18, 0.6); b.put(12, 17, 0.9); b.put(13, 17, 0.9); b.put(14, if (tk(t, 180.0) % 2 == 0) 17 else 18, 0.9) }
}

private fun castle(b: Buf, t: Double) {
    val h = rnd(18 * (1 - ease(t / 330)))
    fun tower(x0: Int, x1: Int, y0: Int, y1: Int): Mask {
        val m = Mask().rect(x0, y0 + 2 + h, x1, y1)
        for (x in x0..x1 step 2) for (y in y0..y0 + 1) m[x, y + h] = true
        return m
    }
    b.pen = Ink.SILVER
    b.shade(tower(8, 16, 6, 20), 0.5)
    b.front(tower(6, 18, 12, 20), 0.6)
    b.front(tower(3, 7, 8, 20), 0.75)
    b.front(tower(17, 21, 8, 20), 0.75)
    b.ink(Ink.GREEN) { b.shade(Mask().rect(0, 21, 24, 23), 0.35, over = true) }
    if (t < 330) return
    b.off(Mask().rect(5, 12, 5, 13).rect(19, 12, 19, 13)) // the loopholes
    // the gate goes up, light behind it
    val gate = Mask().rect(10, 16, 14, 20).rect(11, 15, 13, 15)
    b.off(gate)
    val up = rnd(6 * ease((t - 750) / 400))
    b.ink(Ink.YELLOW) { Grid.each { x, y -> if (gate[x, y] && y > 20 - up) b.set(x, y, 1.0) } }
    b.ink(Ink.BROWN) { Grid.each { x, y -> if (gate[x, y] && y <= 20 - up && (x % 2 == 0 || y % 2 == 0)) b.set(x, y, 0.4) } }
    // the flag runs up and flies
    val fy = 5 - rnd(4 * up(t, 330.0, 300.0))
    b.ink(Ink.SILVER) { for (y in fy..5) b.put(12, y, 0.7) }
    b.ink(Ink.RED) { for (k in 1..5) for (r in 0..2) b.set(12 + k, fy + r + rnd(0.7 * sin(k * 1.2 - t / 90)), if (r == 0) 1.0 else 0.8) }
}

/** The part [q] (0..1) of the line through [p], and where its end is. */
private fun Buf.trace(p: List<Pair<Double, Double>>, q: Double, v: Double): Pair<Double, Double> {
    val len = p.zipWithNext { a, c -> hypot(c.first - a.first, c.second - a.second) }
    var left = len.sum() * clamp(q, 0.0, 1.0)
    var end = p[0]
    for (i in len.indices) {
        if (left <= 0) break
        val k = min(1.0, left / len[i])
        end = p[i].first + (p[i + 1].first - p[i].first) * k to p[i].second + (p[i + 1].second - p[i].second) * k
        soft(p[i].first, p[i].second, end.first, end.second, v)
        dot(p[i].first, p[i].second, v)
        left -= len[i]
    }
    return end
}

private fun roofS(b: Buf, t: Double) { // a line draws a roof over the word and a floor under it: the word is at home
    val u = t % 2000
    val end = b.trace(listOf(3.0 to 7.0, 12.0 to 1.0, 15.0 to 3.0, 15.0 to 1.0, 17.0 to 1.0, 17.0 to 4.0, 21.0 to 7.0), u / 700, 0.8)
    if (u < 700) b.dot(end.first, end.second, 1.0)
    b.trace(listOf(5.0 to 20.0, 19.0 to 20.0), (u - 600) / 350, 0.7)
    if (u > 1000) b.ink(Ink.SILVER) { val q = (u - 1000) / 1000; b.dot(16 + sin(q * 6), -q * 2 + 0.5, 0.6 * (1 - q)) }
}

private fun lineHouse(b: Buf, t: Double) {
    val done = t > 1080
    val v = if (done && t < 1180) 1.0 else 0.85
    val wall = listOf(1.0 to 20.0, 5.0 to 20.0, 5.0 to 11.0, 2.0 to 11.0, 12.0 to 2.0, 15.0 to 5.0, 15.0 to 2.0, 18.0 to 2.0, 18.0 to 8.0, 22.0 to 11.0, 19.0 to 11.0, 19.0 to 20.0, 23.0 to 20.0)
    val door = listOf(13.0 to 20.0, 13.0 to 14.0, 16.0 to 14.0, 16.0 to 20.0)
    b.pen = Ink.ICE
    val e1 = b.trace(wall, 0.25 + t / 900, v)
    val e2 = b.trace(door, (t - 700) / 200, v)
    val pane = listOf(8.0 to 14.0, 11.0 to 14.0, 11.0 to 17.0, 8.0 to 17.0, 8.0 to 14.0)
    val e3 = b.trace(pane, (t - 900) / 180, v)
    if (!done) { val e = if (t < 700) e1 else if (t < 900) e2 else e3; b.ink(Ink.WHITE) { b.disc(e.first, e.second, 0.9, 1.0) }; return }
    b.ink(Ink.YELLOW) { for (x in 9..10) for (y in 15..16) b.set(x, y, 1.0); for (x in 14..15) for (y in 15..20) b.set(x, y, 0.5) } // somebody is in
    b.ink(Ink.YELLOW) { for (x in 11..13) for (y in 7..9) b.set(x, y, if (tk(t, 300.0) % 2 == 0) 1.0 else 0.8) }
}

private val HOME_H = listOf("##....##", "##....##", "##....##", "########", "########", "##....##", "##....##", "##....##")
private val HOME_O = listOf("...##...", "..####..", ".######.", "########", ".######.", ".##..##.", ".##..##.", ".##..##.")
private val HOME_M = listOf("##....##", "###..###", "########", "##.##.##", "##....##", "##....##", "##....##", "##....##")
private val HOME_E = listOf("########", "########", "##......", "######..", "######..", "##......", "########", "########")

private fun lettersS(b: Buf, t: Double) { // HOME under the word, its O a little house that hops
    val hop = if (tk(t, 250.0) % 2 == 0) 1 else 0
    b.ink(Ink.CREAM) {
        b.sprite(listOf("#.#", "#.#", "###", "#.#", "#.#"), 3, 16, 0.7)
        b.sprite(listOf("#...#", "##.##", "#.#.#", "#...#", "#...#"), 13, 16, 0.7)
        b.sprite(listOf("##", "#.", "##", "#.", "##"), 19, 16, 0.7)
    }
    b.ink(Ink.RED) { b.sprite(listOf("..#..", ".###."), 7, 17 - hop, 0.95) }
    b.ink(Ink.ORANGE) { b.sprite(listOf("#####", ".#.#."), 7, 19 - hop, 0.85) }
}

private fun homeLetters(b: Buf, t: Double) {
    // four big letters fall into place, the O is a house: the light goes on in its door
    val hop = if (t > 700 && tk(t - 700, 250.0) % 2 == 0) 1 else 0
    for ((i, l) in listOf(HOME_H, HOME_O, HOME_M, HOME_E).withIndex()) {
        val fall = rnd(14 * (1 - ease((t - i * 70) / 170)))
        val house = i == 1
        val x0 = if (i % 2 == 0) 4 else 13
        val y0 = (if (i < 2) 4 else 14) - fall - (if (house) hop else 0)
        val m = mask { x, y -> l.getOrNull(y - y0)?.getOrNull(x - x0) == '#' }
        b.ink(if (house) Ink.ORANGE else Ink.CREAM) { if (house) b.shade(m, 0.8) else Grid.each { x, y -> if (m[x, y]) b.put(x, y, 0.7) } }
        if (house && t > 500) b.ink(Ink.YELLOW) { for (y in 5..7) for (x in 3..4) b.set(x0 + x, y0 + y, 1.0) }
        if (house && t > 500) for (y in 5..7) { b.set(x0 + 2, y0 + y, 0.0); b.set(x0 + 5, y0 + y, 0.0) }
    }
}

private val HEART_WINDOWS = listOf("........", ".##..##.", "########", "########", ".######.", "..####..", "...##...", "........")

private fun blockS(b: Buf, t: Double) { // windows of a block light up over and under the word
    b.pen = Ink.YELLOW
    for ((r, y) in intArrayOf(1, 4, 19, 22).withIndex()) for (c in 0..6) {
        if (c !in (if (r == 0 || r == 3) 1..5 else 0..6)) continue
        val on = hash(r * 9.0 + c * 3.7 + tk(t, 500.0) * (1 + (r + c) % 2)) > 0.45
        for (dy in 0..1) for (dx in 0..1) b.put(2 + c * 3 + dx, y + dy, if (on) 0.85 else 0.15)
    }
}

private fun block(b: Buf, t: Double) {
    // a block of flats close up; at night its lit windows make a heart
    val beat = if (tk(t, 220.0) % 2 == 0) 1.0 else 0.8
    for (r in 0..7) for (c in 0..7) {
        val heart = HEART_WINDOWS[r][c] == '#'
        val turned = t > 480 + 320 * hash(r * 5.3 + c * 1.7)
        val on = if (turned) heart else hash(r * 3.1 + c * 7.9) > 0.5
        b.ink(if (turned && heart) Ink.RED else if (on) Ink.YELLOW else Ink.INDIGO) {
            val v = (if (!on) 0.1 else if (turned) beat else 0.8) * min(1.0, 0.5 + t / 250)
            for (dy in 0..1) for (dx in 0..1) b.put(1 + c * 3 + dx, 1 + r * 3 + dy, v)
        }
    }
}

private fun hutS(b: Buf, t: Double) { // a hut on chicken legs walks to and fro under the word
    val x = 8 + rnd(4 * sin(t / 480))
    val step = tk(t, 150.0) % 2
    b.ink(Ink.RED) { b.sprite(listOf("...#...", ".#####."), x, 16 + step, 0.8) }
    b.ink(Ink.BROWN) { b.sprite(listOf(".#####.", ".#.#.#."), x, 18 + step, 0.7) }
    b.ink(Ink.YELLOW) { b.put(x + 2, 19 + step, 1.0); b.put(x + 4, 19 + step, 1.0) }
    b.ink(Ink.ORANGE) { for ((i, lx) in intArrayOf(1, 4).withIndex()) { val up = if (i == step) 1 else 0; for (y in 20 + step..22 - up) b.put(x + lx, y, 0.8); b.put(x + lx + 1, 22 - up, 0.8) } }
}

private fun hutOnLegs(b: Buf, t: Double) {
    // it sits; it gets up on its chicken legs, looks round and walks
    val rise = ease((t - 180) / 260)
    val walk = t > 620
    val step = if (walk) tk(t, 170.0) % 2 else -1
    val d = rnd(6 * (1 - rise)) + (if (walk && tk(t, 85.0) % 2 == 0) 1 else 0)
    b.ink(Ink.GREEN) { for (x in 0 until 25) b.put(x, 23, if (Math.floorMod(x + (if (walk) tk(t, 70.0) else 0), 5) == 0) 0.7 else 0.3) }
    b.ink(Ink.ORANGE) {
        for ((i, x) in intArrayOf(6, 17).withIndex()) {
            val up = if (i == step) 2 else 0
            val leg = Mask().rect(x, 14, x + 1, 21 - up).rect(x - 1, 21 - up, x + 2, 21 - up).cells(x - 2, 22 - up, x, 22 - up, x + 1, 22 - up, x + 3, 22 - up)
            b.shade(leg, 0.75)
        }
    }
    val wall = Mask().rect(5, 8 + d, 19, 15 + d)
    val logs = mask { x, y -> wall[x, y] && (y == 10 + d || y == 13 + d) && x !in 7..17 }
    b.ink(Ink.BROWN) { b.front(wall.cut(logs), 0.45, logs) }
    b.ink(Ink.RED) { b.front(Mask().poly(1.0, 8.0 + d, 12.0, 0.0 + d, 23.0, 8.0 + d).cut(Mask().rect(0, 8 + d, 24, 8 + d)), 0.75) }
    // its windows are its eyes
    val look = if (t < 620) 0 else if (tk(t, 340.0) % 2 == 0) 1 else 0
    val shut = t in 480.0..560.0
    for (x in intArrayOf(7, 14)) {
        b.off(Mask().rect(x, 9 + d, x + 3, 13 + d))
        b.ink(Ink.YELLOW) { if (shut) for (k in 0..3) b.set(x + k, 11 + d, 0.9) else for (y in 10..13) for (k in 0..3) b.set(x + k, y + d, 1.0) }
        if (!shut) for (y in 11..12) b.set(x + 1 + look, y + d, 0.0)
    }
}

// ========== clock, the second round: twelve close up, a tower, a stopwatch, a metronome

private fun tickS(b: Buf, t: Double) { // marks of a dial round the word, the second goes from one to the next
    val k = tk(t, 250.0) % 12
    for (i in 0..11) {
        val a = i * PI / 6
        val on = i == k
        b.ink(if (on) Ink.RED else Ink.CREAM) { for (r in 9..11) { val x = rnd(12 + r * sin(a)); val y = rnd(12 - r * cos(a)); if ((y < 8 || y > 16) && (on || r > 9)) b.put(x, y, if (on) 1.0 else 0.45) } }
    }
}

private val BIG_12 = listOf("..##...######.", ".###..########", "####..##....##", "..##........##", "..##......###.", "..##....###...", "..##...##.....", "..##..########", "..##..########")

private fun dialClose(b: Buf, t: Double) {
    // the top of a dial close up: a thick hand comes to twelve, tick by tick, and past it
    val n = t / 190
    val k = tk(t, 190.0)
    val kick = clamp((n - k) * 3.2, 0.0, 1.0)
    val a = (-4.0 + min(8.0, k - 1 + kick)) * PI / 26
    b.ink(Ink.CREAM) {
        for (i in -6..6) {
            val m = i * PI / 26
            val near = abs(m - a) < 0.06
            for (r in 0..1) b.put(rnd(12 + (24.5 - r) * sin(m)), rnd(25 - (24.5 - r) * cos(m)), if (near) 1.0 else 0.35)
        }
        b.sprite(BIG_12, 5, 3, 0.85)
        b.sprite(listOf("#.#", "#.#", "#.#", "#.#", "#.#"), 1, 9, 0.5)
        b.sprite(listOf("#", "#", "#", "#", "#"), 22, 9, 0.5)
    }
    val hand = Mask().seg(12.0, 25.0, 12 + 10.5 * sin(a), 25 - 10.5 * cos(a), 3.2).seg(12.0, 25.0, 12 + 12.0 * sin(a), 25 - 12.0 * cos(a), 1.0).circle(12.0, 24.0, 3.4)
    b.ink(Ink.RED) { b.off(wide(hand)); Grid.each { x, y -> if (hand[x, y]) b.set(x, y, 0.95) } }
}

private fun towerS(b: Buf, t: Double) { // a clock tower over the word, it strikes
    b.ink(Ink.BROWN) { b.sprite(listOf("..#..", ".###.", "#####", "#...#", "#...#", "#...#", "#####"), 10, 0, 0.6) }
    b.ink(Ink.YELLOW) { for (y in 3..5) for (x in 11..13) b.put(x, y, 0.9) }
    b.set(12, 4, 0.0); if (tk(t, 400.0) % 2 == 0) b.set(12, 3, 0.0) else b.set(13, 4, 0.0)
    val q = (t % 800) / 800
    b.ink(Ink.CREAM) { for (s in intArrayOf(-1, 1)) for (dy in -1..1) b.dot(12 + s * (4 + 4 * q - 0.5 * abs(dy)), 4.0 + dy, 0.8 * (1 - q)) }
}

private fun tower(b: Buf, t: Double) {
    val struck = t >= 700
    b.ink(Ink.BROWN) {
        b.shade(Mask().rect(1, 20, 5, 24).rect(19, 19, 23, 24), 0.25) // the town at its foot
        b.shade(Mask().rect(9, 17, 15, 24), 0.5)
        b.front(Mask().rect(6, 5, 18, 16), 0.6)
    }
    b.ink(Ink.RED) { b.front(Mask().poly(4.6, 4.4, 12.0, -1.0, 19.4, 4.4).cut(mask { _, y -> y > 4 }), 0.8) }
    b.off(Mask().rect(11, 18, 13, 22).cells(12, 17))
    // the dial and its hands, which meet on twelve
    b.off(mask { x, y -> hypot(x - 12.0, y - 10.0) <= 5.2 })
    b.ink(Ink.YELLOW) { Grid.each { x, y -> if (hypot(x - 12.0, y - 10.0) <= 4.3) b.set(x, y, 1.0) } }
    val m = -2.4 * (1 - ease(t / 700))
    for (k in 0..6) b.set(rnd(12 + k * 0.6 * sin(m)), rnd(10 - k * 0.6 * cos(m)), 0.0)
    for (k in 0..2) b.set(rnd(12 + k * sin(m / 3)), rnd(10 - k * cos(m / 3)), 0.0)
    if (!struck) return
    // it strikes: the bell swings in the arch, the sound goes out on both sides
    val u = (t - 700) / 500
    b.ink(Ink.AMBER) { val s = rnd(1.2 * sin(u * 2 * PI)); b.set(12, 18, 0.9); for (x in 11..13) for (y in 19..20) b.set(min(13, max(11, x + (if (y == 20) s else 0))), y, 0.9) }
    b.ink(Ink.CREAM) {
        for (j in 0..1) {
            val q = (u + j * 0.5)
            if (q < 0.5 && j == 1 || u + j * 0.5 - 0.5 < 0 && j == 1) continue
            val r = 8 + 6 * (q % 1.0)
            Grid.each { x, y -> if (abs(y - 10) <= 5 && abs(x - 12) > 7 && abs(hypot(x - 12.0, y - 10.0) - r) < 0.7) b.put(x, y, 1 - 0.6 * (q % 1.0)) }
        }
    }
}

private fun stopwatchS(b: Buf, t: Double) { // the rim round the word is a timer running down
    val q = (t % 2400) / 2400
    b.ink(Ink.AMBER) { for (c in Grid.RIM) if (c.y < 8 || c.y > 16) b.put(c.x, c.y, if ((((c.angle / (2 * PI)) + 0.25) % 1 + 1) % 1 >= q) 0.85 else 0.2) }
    b.ink(Ink.SILVER) { for (x in 11..13) b.put(x, if (t % 2400 < 150) 2 else 1, 0.9) }
}

private fun stopwatch(b: Buf, t: Double) {
    val s = pop(t)
    val stop = t >= 1150
    val cy = 13.5
    val press = if (t in 180.0..300.0 || t in 1150.0..1280.0) 1 else 0
    b.ink(Ink.SILVER) {
        b.shade(Mask().rect(11, 2 + press, 13, 4).rect(9, 0 + press, 15, 1 + press), 0.85)
        b.shade(Mask().circle(20.5, 5.5, 1.4), 0.7)
        b.shade(mask { x, y -> hypot(x - 12.0, y - cy) in 8.2 * s..10.3 * s }, 0.7, over = true)
    }
    if (t < 140) return
    // the time that went fills the dial
    val q = up(t, 250.0, 900.0)
    val blink = stop && tk(t - 1150, 170.0) % 2 == 0
    b.ink(if (stop) Ink.LIME else Ink.AMBER) {
        Grid.each { x, y ->
            val d = hypot(x - 12.0, y - cy)
            val a = ((atan2(x - 12.0, cy - y) / (2 * PI)) % 1 + 1) % 1
            if (d < 7.3) b.set(x, y, if (a <= q && q > 0) (if (blink) 1.0 else 0.6) else 0.0)
        }
    }
    b.ink(Ink.WHITE) { for (k in 0..3) { val a = k * PI / 2; b.set(rnd(12 + 6.6 * sin(a)), rnd(cy - 6.6 * cos(a)), 0.9) } }
    val h = 2 * PI * q
    b.ink(Ink.RED) { for (k in 0..13) b.set(rnd(12 + k * 0.5 * sin(h)), rnd(cy - k * 0.5 * cos(h)), 1.0) }
}

private fun metronomeS(b: Buf, t: Double) { // a metronome under the word ticks from side to side
    val a = 0.75 * sin(t / 500 * PI)
    b.ink(Ink.BROWN) { for (x in 8..16) b.put(x, 23, 0.6); for (x in 9..15) b.put(x, 22, 0.4) }
    b.ink(Ink.WHITE) { b.soft(12.0, 22.0, 12 + 5 * sin(a), 22 - 5 * cos(a), 0.75) }
    b.ink(Ink.RED) { b.disc(12 + 3.8 * sin(a), 22 - 3.8 * cos(a), 0.8, 1.0) }
}

private fun metronome(b: Buf, t: Double) {
    val s = pop(t)
    val body = Mask().poly(12 - 3 * s, 2.0, 12 + 3 * s, 2.0, 12 + 7.5 * s, 18.5, 12 - 7.5 * s, 18.5)
    b.ink(Ink.BROWN) {
        b.shade(body, 0.42)
        b.shade(Mask().rect(4, 20, 20, 22), 0.7)
    }
    if (t < 140) return
    // the window in its front, the scale in it
    val pane = Mask().poly(11.0, 4.0, 13.0, 4.0, 15.5, 17.0, 8.5, 17.0)
    b.off(wide(pane))
    b.ink(Ink.CREAM) { for (y in 5..15 step 2) b.set(12, y, 0.4) }
    val a = 0.62 * sin((t - 140) / 440 * PI)
    val tipX = 12 + 16.5 * sin(a)
    val tipY = 18 - 16.5 * cos(a)
    for (k in 0..33) { val x = 12 + k * 0.5 * sin(a); val y = 18 - k * 0.5 * cos(a); b.set(rnd(x), rnd(y), 0.0); b.set(rnd(x) - 1, rnd(y), 0.0); b.set(rnd(x) + 1, rnd(y), 0.0) }
    b.ink(Ink.WHITE) { b.soft(12.0, 18.0, tipX, tipY, 0.95) }
    b.ink(Ink.RED) { b.front(Mask().circle(12 + 11.5 * sin(a), 18 - 11.5 * cos(a), 2.0), 0.95) }
    // the tick: a mark at the side it reaches
    if (abs(a) > 0.5) b.ink(Ink.YELLOW) { val sg = if (a > 0) 1 else -1; for (dy in intArrayOf(-2, 0, 2)) b.put(12 + sg * (10 - abs(dy) / 2), 8 + dy, 1.0) }
}

// ========== light, the second round: a table lamp, a garland, the end of a tunnel, headlights, a neon ON, an anglerfish

private fun lampS(b: Buf, t: Double) { // a table lamp under the word, its chain is pulled: off and on
    val u = t % 2000
    val on = u > 420 || u < 120
    b.ink(Ink.YELLOW) { b.sprite(listOf("..###..", ".#####.", "#######"), 9, 17, if (on) 1.0 else 0.25) }
    b.ink(Ink.BROWN) { b.put(12, 20, 0.6); b.put(12, 21, 0.6); for (x in 10..14) b.put(x, 22, 0.6) }
    b.ink(Ink.SILVER) { b.put(15, 20, 0.6); if (u in 120.0..420.0) b.put(15, 21, 0.9) }
    if (on) b.ink(Ink.CREAM) { for (k in 0..2) { b.put(7 - k, 20 + k, 0.5 - 0.1 * k); b.put(17 + k, 20 + k, 0.5 - 0.1 * k) } }
}

private fun lamp(b: Buf, t: Double) {
    // a table lamp, big and plain; its chain is pulled, click, and the light falls up and down out of the shade
    val on = t >= 330
    val s = pop(t)
    val g = ease((t - 330) / 160)
    if (on) b.ink(Ink.CREAM) {
        Grid.each { x, y ->
            val half = if (y <= 3) 4.0 + (3 - y) * 1.6 else if (y >= 13) 8.5 + (y - 13) * 0.8 else -1.0
            if (abs(x - 12) <= half) b.put(x, y, (if (y <= 3) 0.4 else 0.42 - 0.012 * (y - 13)) * g)
        }
    }
    val stand = Mask().rect(11, 13, 13, 20).rect(7, 21, 17, 22).rect(9, 20, 15, 20)
    b.ink(Ink.BROWN) { b.front(stand, 0.75) }
    val shade = Mask().poly(12 - 3.6 * s, 3.6, 12 + 3.6 * s, 3.6, 12 + 8.4 * s, 12.5, 12 - 8.4 * s, 12.5)
    b.ink(Ink.YELLOW) { b.off(wide(shade)); if (on) Grid.each { x, y -> if (shade[x, y]) b.set(x, y, 1.0) } else b.shade(shade, 0.35, over = true) }
    val pull = if (t in 200.0..420.0) 2 else 0
    val chain = Mask().rect(17, 13, 17, 15 + pull)
    val bead = Mask().rect(16, 16 + pull, 18, 17 + pull)
    b.off(wide(chain)); b.off(wide(bead))
    b.ink(Ink.SILVER) { for (y in 13..15 + pull) b.set(17, y, 0.7); Grid.each { x, y -> if (bead[x, y]) b.set(x, y, 0.95) } }
    if (t < 650) return
    // a moth comes to the light, dark on the shade
    val a = t / 210
    val mx = rnd(12 + 4 * cos(a))
    val my = rnd(8.5 + 1.8 * sin(a * 1.7))
    b.set(mx, my, 0.0)
    val w = if (tk(t, 80.0) % 2 == 0) -1 else 0
    b.set(mx - 1, my + w, 0.0); b.set(mx + 1, my + w, 0.0)
}

private fun garlandS(b: Buf, t: Double) { // strings of bulbs over and under the word, the light runs along
    for ((r, y0) in intArrayOf(2, 19).withIndex()) {
        b.ink(Ink.GREEN) { for (x in 3..21) b.dot(x.toDouble(), y0 + 2 * (1 - ((x - 12) / 9.0).pow(2)), 0.3) }
        for (i in 0..4) b.ink(intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN, Ink.CYAN, Ink.PINK)[i]) {
            val x = 4 + i * 4
            val y = rnd(y0 + 2 * (1 - ((x - 12) / 9.0).pow(2))) + 1
            val v = if (Math.floorMod(i + r - tk(t, 220.0), 3) != 0) 1.0 else 0.2
            b.put(x, y, v); b.put(x, y + 1, v); b.put(x + 1, y, v); b.put(x + 1, y + 1, v)
        }
    }
}

private fun garland(b: Buf, t: Double) {
    // three strings of bulbs across the whole disc: they catch one after another, then the light runs
    val ink = intArrayOf(Ink.RED, Ink.YELLOW, Ink.GREEN, Ink.CYAN, Ink.PINK)
    for (r in 0..2) {
        val half = if (r == 1) 12.0 else 11.0
        fun wire(x: Double) = 2.0 + r * 7 + 2.6 * (1 - ((x - 12) / half).pow(2)) + 0.5 * sin(t / 260 + r * 2)
        b.ink(Ink.GREEN) { for (x in 0 until 25) b.dot(x.toDouble(), wire(x.toDouble()), 0.28) }
        val n = if (r == 1) 4 else 3
        for (i in 0..n) {
            val x = if (r == 1) 2.0 + i * 5 else 4.5 + i * 5
            val y = wire(x) + 2.2
            val on = if (t < 650) t > 80 + 520 * hash(r * 4.0 + i * 2.3) else Math.floorMod(i + r - tk(t, 230.0), 3) != 0
            b.ink(Ink.SILVER) { b.put(rnd(x), rnd(y) - 2, 0.5) }
            b.ink(ink[(i + r * 2) % 5]) { b.disc(x, y, 1.55, if (on) 1.0 else 0.16) }
        }
    }
}

private fun tunnelS(b: Buf, t: Double) { // arches of light come nearer round the word
    b.pen = Ink.CREAM
    for (k in 0..1) {
        val q = (t / 1000 + k * 0.5) % 1.0
        val r = 8.5 + 4 * q
        Grid.each { x, y -> if (y < 8 || y > 16) { val c = clamp(1 - abs(hypot(x - 12.0, y - 12.0) - r), 0.0, 1.0); if (c > 0) b.put(x, y, 0.9 * c * (1 - 0.6 * q)) } }
    }
}

private val WALKER = listOf(
    listOf(".#.", "###", ".#.", "#.#") to listOf(".#.", "###", ".#.", ".#."),
    listOf(".###.", ".###.", "#####", "#####", ".###.", ".#.#.", ".#.#.") to listOf(".###.", ".###.", "#####", "#####", ".###.", "..#..", "..#.."),
    listOf("..###..", "..###..", "...#...", ".#####.", "#######", "#.###.#", "#.###.#", "..###..", "..#.#..", ".##.##.", ".#...#.") to
        listOf("..###..", "..###..", "...#...", ".#####.", ".#####.", ".#####.", "..###..", "..###..", "..###..", "..#.#..", "..#.#.."),
)

private fun tunnelEnd(b: Buf, t: Double) {
    val g = ease(t / 1300)
    val w = 4.0 + 4.6 * g
    val foot = 14 + rnd(5 * g)
    val top = foot - 8.0 - 8.5 * g
    fun inArch(x: Int, y: Int, k: Double) = if (y <= top + w) hypot(x - 12.0, y - (top + w)) <= w + k + 0.2 else abs(x - 12) <= w + k && y <= foot + k * 0.6
    // the arches of the wall run past, dim
    b.ink(Ink.AMBER) {
        for (j in 0..2) {
            val k = 2.2 + ((t / 900 + j / 3.0) % 1.0).pow(1.5) * 11
            Grid.each { x, y -> if (inArch(x, y, k) && !inArch(x, y, k - 1.0)) b.put(x, y, 0.22) }
        }
    }
    b.ink(Ink.CREAM) {
        Grid.each { x, y -> if (inArch(x, y, 0.0)) b.set(x, y, 1.0) else if (inArch(x, y, 1.2)) b.set(x, y, 0.0) }
        // the light lies on the floor
        Grid.each { x, y -> if (y > foot + 1 && abs(x - 12) <= w + (y - foot) * 0.7) b.put(x, y, 0.35 - 0.03 * (y - foot)) }
    }
    // a walker goes into it, black against the light
    val man = WALKER[if (g < 0.22) 0 else if (g < 0.55) 1 else 2].let { if (tk(t, 170.0) % 2 == 0) it.first else it.second }
    b.over(man, 12 - man[0].length / 2, foot - man.size + 1, 0.0)
}

private fun headlightsS(b: Buf, t: Double) { // two headlights under the word, flashing a hello
    val on = (t % 1800) !in 300.0..450.0
    b.pen = Ink.YELLOW
    for (x in intArrayOf(8, 16)) {
        b.disc(x.toDouble(), 20.0, 1.5, if (on) 1.0 else 0.3)
        if (on) b.ring(x.toDouble(), 20.0, 2.8, 0.8, 0.3 + 0.15 * sin(t / 120))
    }
    b.ink(Ink.SILVER) { for (x in 11..13) b.put(x, 21, 0.4) }
}

private fun headlights(b: Buf, t: Double) {
    val g = ease(t / 800)
    val k = 0.22 + 0.78 * g
    val on = t !in 1050.0..1180.0
    // the car grows out of the dark: the roof and the windscreen, the bonnet, the bumper
    val cy = 9 + 4 * g
    if (g > 0.35) {
        val v = up(t, 300.0, 600.0)
        b.ink(Ink.BLUE) {
            b.shade(Mask().poly(12 - 6 * k, cy - 9 * k, 12 + 6 * k, cy - 9 * k, 12 + 9 * k, cy - 3 * k, 12 - 9 * k, cy - 3 * k).cut(Mask().poly(12 - 4.6 * k, cy - 7.4 * k, 12 + 4.6 * k, cy - 7.4 * k, 12 + 6.6 * k, cy - 4 * k, 12 - 6.6 * k, cy - 4 * k)), 0.5 * v)
            b.shade(box(rnd(12 - 11 * k), rnd(cy - 2 * k), rnd(12 + 11 * k), rnd(cy + 5 * k)), 0.3 * v)
        }
        b.ink(Ink.SILVER) {
            for (y in rnd(cy)..rnd(cy + 3 * k)) if ((y - rnd(cy)) % 2 == 0) for (x in rnd(12 - 2 * k)..rnd(12 + 2 * k)) b.set(x, y, 0.65 * v)
            b.shade(Mask().rect(rnd(12 - 10 * k), rnd(cy + 6 * k), rnd(12 + 10 * k), rnd(cy + 7 * k)), 0.5 * v)
        }
        b.ink(Ink.SILVER) { b.shade(Mask().rect(rnd(12 - 9 * k), rnd(cy + 8 * k), rnd(12 - 6 * k), rnd(cy + 9 * k)).rect(rnd(12 + 6 * k), rnd(cy + 8 * k), rnd(12 + 9 * k), rnd(cy + 9 * k)), 0.25 * v) }
    }
    for (sg in intArrayOf(-1, 1)) {
        val x = 12 + sg * 7.0 * k
        val lamp = Mask().circle(x, cy + 1.5 * k, 3.4 * k)
        b.off(wide(lamp))
        b.ink(Ink.YELLOW) {
            Grid.each { xx, y -> if (lamp[xx, y]) b.set(xx, y, if (on) 1.0 else 0.25) }
            if (on && t < 800) for (i in 0..3) { val a = i * PI / 2 + PI / 4; b.soft(x + 4.6 * k * cos(a), cy + 4.6 * k * sin(a), x + 7 * k * cos(a), cy + 7 * k * sin(a), 0.5 * (1 - g) + 0.1) }
        }
    }
}

private val NEON_O = listOf(".######.", "########", "##....##", "##....##", "##....##", "##....##", "##....##", "##....##", "##....##", "########", ".######.")
private val NEON_N = listOf("##....##", "###...##", "####..##", "####..##", "##.##.##", "##.##.##", "##..####", "##..####", "##...###", "##....##", "##....##")

private fun neonS(b: Buf, t: Double) { // a neon ON over the word catches after a flicker
    val u = t % 2000
    val v = if (u < 120 || u in 230.0..420.0) 0.3 else 1.0
    b.ink(Ink.MAGENTA) { b.sprite(listOf("###.#..#", "#.#.##.#", "#.#.#.##", "#.#.#..#", "###.#..#"), 8, 1, v) }
    b.ink(Ink.CYAN) { for (x in 6..18) b.put(x, 19, v * 0.6) }
}

private fun neon(b: Buf, t: Double) {
    // the tubes: dark at first, the O catches, the N after a flicker of its own, then the frame
    val o = if (t in 180.0..240.0 || t > 420) 1.0 else 0.2
    val n = if (t in 520.0..570.0 || t in 800.0..Double.MAX_VALUE) 1.0 else 0.2
    val all = t > 1000
    if (all) b.ink(Ink.MAGENTA) { Grid.each { x, y -> val r = hypot(x - 12.0, (y - 12.0) * 1.15); if (r < 12) b.put(x, y, 0.13) } }
    b.ink(Ink.MAGENTA) { b.over(NEON_O, 3, 7, o); b.over(NEON_N, 14, 7, n) }
    b.off(mask { x, y -> all && !(x in 3..10 && NEON_O.getOrNull(y - 7)?.getOrNull(x - 3) == '#') && !(x in 14..21 && NEON_N.getOrNull(y - 7)?.getOrNull(x - 14) == '#') && y in 6..18 })
    val f = if (all) (if (tk(t, 170.0) % 2 == 0) 1.0 else 0.75) else 0.15
    b.ink(Ink.CYAN) { for (x in 6..18) { b.set(x, 3, f); b.set(x, 21, f) } }
    if (o == 1.0 && t < 420 || t in 520.0..570.0) b.ink(Ink.WHITE) { b.plus(12, 12, 0.9) }
}

private fun anglerS(b: Buf, t: Double) { // a little anglerfish under the word, its lamp swings over it
    val x = 9 + rnd(1.2 * sin(t / 400))
    b.ink(Ink.INDIGO) { b.sprite(listOf("..####...", ".######.#", "..#######", ".######.#", "..####..."), x, 18, 0.5) }
    b.ink(Ink.WHITE) { b.put(x + 3, 19, 1.0); b.put(x, 20, 0.8); b.put(x + 1, 21, 0.8) }
    val v = 0.7 + 0.3 * sin(t / 130)
    b.ink(Ink.INDIGO) { b.put(x + 1, 17, 0.4); b.put(x, 17, 0.4) }
    b.ink(Ink.YELLOW) { b.disc(x - 1.5, 18.0, 0.8, v); b.disc(12 + 5 * sin(t / 600), 4.0, 1.0, v); b.ring(12 + 5 * sin(t / 600), 4.0, 2.4, 0.8, 0.3 * v) }
}

private fun angler(b: Buf, t: Double) {
    val glow = 0.25 + 0.75 * up(t, 120.0, 250.0)
    val shut = t in 1180.0..1330.0
    b.pen = Ink.INDIGO
    val fish = Mask().ellipse(12.5, 14.8, 7.8, 6.9).poly(17.5, 14.8, 24.5, 9.5, 24.5, 20.0).cut(Mask().poly(21.5, 14.8, 25.0, 12.5, 25.0, 17.0))
    // the mouth: a wide wedge from the left
    val mouth = mask { x, y -> x <= 11 && abs(y - 16.5) <= (12.0 - x) * 0.55 * (if (shut) 0.1 else 1.0) + 0.2 }
    val eye = Mask().circle(13.0, 11.0, 2.2)
    b.shade(fish.cut(mouth), 0.5 * glow, over = true)
    b.off(wide(eye))
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (eye[x, y]) b.set(x, y, glow) } }
    b.set(12, 11, 0.0); b.set(12, 12, 0.0)
    // the teeth, long needles from both jaws
    b.ink(Ink.WHITE) {
        if (shut) for (x in 5..11 step 2) { b.set(x, 16, 1.0); b.set(x, 17, 1.0) }
        else for ((x, n) in listOf(5 to 2, 7 to 2, 9 to 1)) { val e = rnd((12 - x) * 0.55); for (k in 0 until n) { b.set(x, 16 - e + k, glow); b.set(x, 17 + e - k, glow) } }
    }
    // the rod and the lamp on it
    val lx = 4.6 + 0.7 * sin(t / 210)
    val ly = 7.0 + 0.5 * sin(t / 260 + 1)
    b.ink(Ink.INDIGO) { b.soft(12.0, 7.5, 10.0, 3.0, 0.6); b.soft(10.0, 3.0, 6.0, 2.5, 0.6); b.soft(6.0, 2.5, lx, ly - 2, 0.6) }
    b.ink(Ink.YELLOW) { b.ring(lx, ly, 3.3, 0.9, 0.35 * glow); b.disc(lx, ly, 1.9, if (t < 120) 0.6 else 1.0) }
    // a little fish swims up to the light, and is gone
    if (t in 450.0..1180.0) b.ink(Ink.CYAN) { val x = rnd(-2 + 8 * ease((t - 450) / 600)); for ((dx, dy) in listOf(0 to 0, 1 to 0, 2 to 0, 1 to 1, 0 to 1, -1 to -1, -1 to 2)) b.set(x + dx, 16 + dy, 0.95) }
}

// ========== rain, the second round: boots, one big drop, a tap, a watering can, wipers, mushrooms

private fun bootM(x: Int, y: Int) = Mask().rect(x, y, x + 4, y + 8).rect(x, y + 9, x + 7, y + 11).cells(x + 5, y + 8)

private fun bootsS(b: Buf, t: Double) { // little rubber boots hop in a puddle under the word
    val u = (t % 800) / 800
    val y = if (u < 0.5) rnd(2 * sin(u * 2 * PI)) else 0
    b.ink(Ink.YELLOW) { for (x in intArrayOf(8, 13)) b.sprite(listOf("##.", "##.", "##.", "###"), x, 19 - y, 0.85) }
    b.ink(Ink.BLUE) { for (x in 6..18) b.put(x, 23, 0.5); if (u in 0.5..0.85) { val q = ((u - 0.5) * 8).toInt(); for (s in intArrayOf(-1, 1)) { b.put(12 + s * (5 + q), 22 - min(q, 2), 0.9); b.put(12 + s * (6 + q), 21, 0.6) } } }
}

private fun boots(b: Buf, t: Double) {
    val land = 520.0
    val u = (t - 160) / (land - 160)
    val y = when { t < 160 -> 0; u < 1 -> rnd(6 * sin(PI * u)); t in 1080.0..1330.0 -> rnd(4 * sin(PI * (t - 1080) / 250)); else -> 0 }
    b.ink(Ink.BLUE) { b.shade(Mask().ellipse(12.0, 21.5, 11.0, 2.0), 0.4) }
    val top = 9 - y
    // the splash: sheets of drops fly up at both sides and between
    for ((at, tall) in listOf(land to 15.0, 1330.0 to 12.0)) {
        val q = (t - at) / 500
        if (q !in 0.0..1.0) continue
        b.ink(Ink.CYAN) {
            for ((x0, dx, h) in listOf(Triple(3.5, -2.0, 1.0), Triple(5.5, -3.5, 0.65), Triple(11.5, -1.0, 1.1), Triple(12.0, 1.5, 0.85), Triple(19.5, 2.0, 1.0), Triple(18.0, 4.0, 0.65))) {
                val yy = 20 - 4 * tall * h * q * (1 - q)
                b.disc(x0 + dx * q, yy, 1.05, 1.0)
                b.dot(x0 + dx * q * 0.8, yy + 2, 0.6)
            }
        }
    }
    b.ink(Ink.YELLOW) {
        for (x in intArrayOf(3, 13)) {
            b.front(bootM(x, top), 0.72)
            for (k in 0..4) b.set(x + k, top + 2, 0.0) // the rim
            b.ink(Ink.WHITE) { for (k in 4..7) b.set(x + 1, top + k, 1.0) }
        }
    }
}

private fun dropS(b: Buf, t: Double) { // one drop falls past the word and rings go out under it
    val u = t % 1300
    b.pen = Ink.CYAN
    if (u < 300) { b.disc(12.0, 1 + u / 60, 1.1, 0.95); b.dot(12.0, -1 + u / 60, 0.6) }
    val q = (u - 420) / 800
    if (q in 0.0..1.0) { for (k in 0..1) { val r = 1 + 8 * q - k * 3; if (r > 0) for (s in intArrayOf(-1, 1)) { b.dot(12 + s * r, 21.0, 0.95 * (1 - q)); b.dot(12 + s * r * 0.7, 22.0, 0.6 * (1 - q)); b.dot(12 + s * r * 0.7, 20.0, 0.6 * (1 - q)) } }; b.dot(12.0, 20 - 3 * sin(q * PI), 0.9 * (1 - q)) }
    if (u in 300.0..420.0) b.disc(12.0, 18 + (u - 300) / 50, 1.0, 0.95)
    b.ink(Ink.BLUE) { for (x in 7..17) b.put(x, 23, 0.35) }
}

private fun bigDrop(b: Buf, t: Double) {
    val hit = 520.0
    b.ink(Ink.BLUE) { Grid.each { x, y -> if (y >= 19) b.put(x, y, if (y == 19) 0.45 else 0.22) } }
    if (t < hit) {
        // one huge drop hangs, shivers and falls
        val cy = 10 + 11 * (max(0.0, t - 260) / 260).pow(2)
        val s = pop(t)
        val w = 6.2 * s
        val drop = mask { x, y -> y < 20 && (hypot(x - 12.0, y - cy) <= w || y < cy && y > cy - 2.1 * w && abs(x - 12) <= w * 0.88 * ((y - cy + 2.1 * w) / (1.6 * w)).coerceIn(0.0, 1.0)) }
        b.ink(Ink.CYAN) { b.front(drop, 0.7) }
        if (t >= 140) b.ink(Ink.WHITE) { for ((dx, dy) in listOf(-4 to -1, -4 to 0, -3 to 2, -3 to 1)) if (drop[12 + dx, rnd(cy) + dy]) b.set(12 + dx, rnd(cy) + dy, 1.0) }
        return
    }
    // the crown of the splash rises, its points let go of drops, and it falls back
    val q = (t - hit) / 780
    val h = 11.5 * sin(PI * min(1.0, q * 0.95))
    if (q < 1) b.ink(Ink.CYAN) {
        val wall = Mask()
        for (k in -2..2) {
            val x0 = 12 + k * 2.9
            val x1 = 12 + k * (3.2 + 1.6 * q)
            val top = 19 - h * (if (k % 2 == 0) 1.0 else 0.72)
            wall.seg(x0, 19.0, x1, top, 1.5)
        }
        wall.add(mask { x, y -> y in rnd(19 - h * 0.35)..19 && abs(x - 12) <= 6.4 + 2 * q })
        b.shade(wall, 0.7, over = true)
        for (k in -2..2) b.ink(Ink.WHITE) { b.disc(12 + k * (3.4 + 2.2 * q), 19 - h * (if (k % 2 == 0) 1.0 else 0.72) - 2.5 * q - 1, 1.0, 0.95) }
    }
    for (k in 0..1) { val r = 6 + (t - hit) / 90 - k * 4; if (r > 2) b.ink(Ink.ICE) { for (s in intArrayOf(-1, 1)) for (d in 0..1) b.dot(12 + s * (r - d), 20.5 + d, 0.8) } }
    if (q >= 1) b.ink(Ink.CYAN) { b.disc(12.0, 14 + 5 * (q - 1) * 3, 1.4, 0.95) }
}

private fun tapS(b: Buf, t: Double) { // a tap over the word drips, the drop lands under it
    b.ink(Ink.SILVER) { b.sprite(listOf("...###..", "....#...", ".#######", "########", "##......", "##......"), 9, 0, 0.7) }
    val u = t % 900
    b.ink(Ink.CYAN) {
        if (u < 450) b.dot(9.5, 6.0 + u / 450, 0.9)
        else if (u > 600) { val q = (u - 600) / 300; b.put(10, 21, 1 - q); b.dot(10 - 4 * q, 21 - 2 * sin(q * PI), 0.9 * (1 - q * 0.5)); b.dot(10 + 4 * q, 21 - 2 * sin(q * PI), 0.9 * (1 - q * 0.5)) }
        for (x in 6..14) b.put(x, 22, 0.4)
    }
}

private fun tap(b: Buf, t: Double) {
    val s = pop(t)
    val gush = t >= 900
    val turn = t in 760.0..1000.0
    b.ink(Ink.SILVER) {
        val pipe = Mask().rect(rnd(12 - 4 * s), 7, 21, 10).rect(4, 8, 8, 14).cells(5, 7, 6, 7, 7, 7).rect(3, 13, 9, 14).cut(4, 8).cut(4, 7)
        b.shade(pipe, 0.65)
        b.shade(Mask().rect(20, 4, 22, 13), 0.85, over = true) // the plate on the wall
        b.shade(Mask().rect(13, 4, 14, 6), 0.5)
    }
    b.ink(Ink.RED) { b.shade(if (turn && tk(t, 60.0) % 2 == 0) Mask().rect(11, 2, 16, 3) else Mask().rect(9, 2, 18, 3), 0.8) }
    if (t < 140) return
    b.pen = Ink.CYAN
    if (gush) {
        val len = min(22.0, 15 + (t - 900) / 18)
        val water = Mask().rect(5, 15, 7, rnd(len))
        b.shade(water, 0.75)
        for (y in 15..rnd(len)) if ((y + 12 - tk(t, 45.0) % 4) % 4 == 0) b.ink(Ink.WHITE) { b.set(6, y, 1.0) }
        if (len >= 22) { b.ink(Ink.BLUE) { for (x in 3..20) b.put(x, 22, 0.6) }; for (k in 0..4) { val q = ((t - 1000) / 330 + k * 0.2) % 1.0; b.dot(6 + (if (k % 2 == 0) 1 else -1) * (1.5 + 5 * q), 21 - 6 * q * (1 - q) * 2, 0.9 * (1 - 0.6 * q)) } }
        return
    }
    // a fat drop swells and falls, twice
    val u = (t - 140) % 400
    val y = if (u < 180) 16.0 else 16 + 8 * ((u - 180) / 200).pow(2)
    val r = if (u < 180) 0.6 + 1.1 * u / 180 else 1.7
    b.disc(6.0, y, r, 0.95)
    if (u > 60) b.dot(6.0, y - r - 0.8, 0.7)
    b.ink(Ink.BLUE) { for (x in 1..11) b.put(x, 22, if (u > 380 || u < 60) 0.6 else 0.35) }
}

private fun canS(b: Buf, t: Double) { // a watering can over the word, a sprout under it grows
    b.ink(Ink.GREEN) { b.sprite(listOf("....##..", "#..#..#.", "##.####.", ".######.", "..####.."), 11, 1, 0.7) }
    b.ink(Ink.CYAN) { for (k in 0..2) { val q = (t / 500 + k / 3.0) % 1.0; b.dot(10 - 2 * q - k % 2, 2 + 5 * q, 0.9) } }
    val h = min(3, tk(t % 1800, 350.0))
    b.ink(Ink.LIME) { for (k in 0..h) b.put(8, 22 - k, 0.8); if (h >= 1) b.put(7, 20, 0.7); if (h >= 2) b.put(9, 19, 0.7) }
    if (h >= 3) b.ink(Ink.PINK) { for ((x, y) in listOf(8 to 17, 7 to 18, 9 to 18, 8 to 18)) b.put(x, y, 1.0) }
    b.ink(Ink.BROWN) { for (x in 5..11) b.put(x, 23, 0.5) }
}

private fun wateringCan(b: Buf, t: Double) {
    val s = pop(t)
    val a = 0.5 * ease((t - 160) / 220)
    val ox = 16.0
    val oy = 8.5
    fun u(x: Int, y: Int) = ((x - ox) * cos(a) - (y - oy) * sin(a)) / s
    fun v(x: Int, y: Int) = ((x - ox) * sin(a) + (y - oy) * cos(a)) / s
    fun near(x: Int, y: Int, x0: Double, y0: Double, x1: Double, y1: Double, w: Double): Boolean {
        val q = clamp(((u(x, y) - x0) * (x1 - x0) + (v(x, y) - y0) * (y1 - y0)) / ((x1 - x0).pow(2) + (y1 - y0).pow(2)), 0.0, 1.0)
        return hypot(u(x, y) - x0 - (x1 - x0) * q, v(x, y) - y0 - (y1 - y0) * q) <= w
    }
    val grip = mask { x, y -> hypot(u(x, y) - 1.5, v(x, y) + 3.0) in 3.4..4.9 && v(x, y) < -2 }
    val spout = mask { x, y -> near(x, y, -3.5, 3.0, -8.0, -2.5, 1.1) || near(x, y, -10.0, -2.0, -7.2, -4.4, 1.1) }
    val body = mask { x, y -> abs(u(x, y)) <= 4.2 && v(x, y) in -2.8..4.8 }
    b.ink(Ink.GREEN) { b.shade(grip, 0.5); b.shade(spout, 0.75); b.front(body, 0.65) }
    b.ink(Ink.BROWN) { b.shade(Mask().rect(0, 22, 24, 24), 0.4) }
    if (t < 360) return
    val fx = 6
    // what it waters comes up and opens
    val g = ease((t - 560) / 450)
    val top = 21 - rnd(4 * g)
    b.ink(Ink.CYAN) {
        for (k in 0..5) {
            val x = 3.0 + (k % 3) * 2.6
            val q = (t - 360) / 340 + hash(k * 5.0)
            if (q >= 1) b.ink(Ink.CYAN) { val y = 12.5 + 9 * (q % 1.0); b.dot(x, y, 1.0); b.dot(x, y - 1, 1.0); b.dot(x, y - 2, 0.5) }
        }
    }
    if (g <= 0) return
    b.ink(Ink.LIME) { val st = Mask().rect(fx, top, fx, 21); if (g > 0.5) st.cells(fx + 1, 20, fx + 2, 19, fx - 1, 20, fx - 2, 19); b.front(st, 0.9) }
    if (g > 0.85) { b.ink(Ink.PINK) { b.front(Mask().circle(fx.toDouble(), top - 1.0, 2.3), 1.0) }; b.set(fx, top - 1, 0.0) }
}

private fun wipersS(b: Buf, t: Double) { // wipers under the word swing, drops gather over it
    val a = 1.0 * sin(t / 280)
    b.ink(Ink.SILVER) { for (x in intArrayOf(8, 15)) b.soft(x.toDouble(), 23.0, x + 6 * sin(a), 23 - 6 * cos(a), 0.9) }
    b.ink(Ink.CYAN) { for (k in 0..5) { val q = (t / 900 + hash(k * 3.0)) % 1.0; b.dot(7.0 + k * 2, 1 + 6 * q, 0.8 * (1 - q * 0.6)) } }
}

private fun wipers(b: Buf, t: Double) {
    // the glass seen from the driver's seat, all in drops; the wiper goes over and back and leaves it clean
    val wide = 1.15
    val pass = t / 560
    val a = -wide * cos(pass * PI)
    b.ink(Ink.CYAN) {
        Grid.each { x, y ->
            val h = hash(x * 3.1 + y * 17.3)
            if (h < 0.6 || y > 20) return@each
            val at = atan2(x - 12.0, 23.0 - y)
            var age = 9.0
            if (hypot(x - 12.0, y - 23.0) < 18.5 && abs(at) < wide + 0.05) {
                val ph = kotlin.math.acos(clamp(-at / wide, -1.0, 1.0)) / PI
                val p = pass % 2.0
                val ago = min(((p - ph) % 2 + 2) % 2, ((p - (2 - ph)) % 2 + 2) % 2)
                if (ago <= pass) age = ago // not wiped yet: still wet
            }
            if (age > 0.45 + 0.6 * hash(x * 7.0 + y)) b.put(x, y, 0.35 + 0.4 * h)
        }
    }
    val arm = Mask().seg(12.0, 23.0, 12 + 18 * sin(a), 23 - 18 * cos(a), 2.6)
    b.off(wide(arm))
    b.ink(Ink.WHITE) { Grid.each { x, y -> if (arm[x, y]) b.set(x, y, 1.0) } }
    // the wheel under it
    b.off(mask { x, y -> hypot(x - 12.0, y - 28.5) <= 8.6 })
    b.ink(Ink.INDIGO) { b.shade(mask { x, y -> hypot(x - 12.0, y - 28.5) in 5.6..7.6 }, 0.6) }
}

private fun mushroomS(b: Buf, t: Double) { // drops over the word, mushrooms pop up under it
    val u = t % 2000
    b.ink(Ink.CYAN) { for (k in 0..3) { val q = (t / 600 + k * 0.27) % 1.0; b.dot(7 + k * 3.4, 1 + 6 * q, 0.8) } }
    for ((i, x) in intArrayOf(12, 6, 17).withIndex()) {
        val h = min(if (i == 0) 5 else 4, tk(u - i * 300 + 130, 65.0))
        if (h <= 0) continue
        val top = 23 - h
        b.ink(Ink.RED) { for (dx in -1..1) b.put(x + dx, top, 0.85); if (h > 1) for (dx in -2..2) b.put(x + dx, top + 1, if (dx == 0) 0.2 else 0.85) }
        b.ink(Ink.CREAM) { for (y in top + 2..22) b.put(x, y, 0.7) }
    }
}

private fun toadstool(b: Buf, cx: Double, foot: Int, k: Double, face: Boolean, t: Double) {
    val capY = foot - 8 * k
    val stem = mask { x, y -> y >= capY && y <= foot && abs(x - cx) <= 4.1 * k + 0.6 * max(0.0, (y - capY) / (8 * k) - 0.4) * 2 }
    b.ink(Ink.CREAM) { b.off(wide(stem)); Grid.each { x, y -> if (stem[x, y]) b.set(x, y, 0.75) } }
    val cap = mask { x, y -> y <= capY + 0.5 && ((x - cx) / (9.2 * k)).pow(2) + ((y - capY) / (9.0 * k)).pow(2) <= 0.97 }
    b.ink(Ink.RED) { b.front(cap, 0.5) }
    b.ink(Ink.WHITE) { for ((dx, dy, r) in listOf(Triple(-4.5, -3.0, 1.4), Triple(0.5, -6.0, 1.6), Triple(4.8, -2.5, 1.3))) Grid.each { x, y -> if (cap[x, y] && hypot(x - cx - dx * k, y - capY - dy * k) <= r * k) b.set(x, y, 1.0) } }
    if (face) { val e = rnd(capY) + 3; val c = rnd(cx); if (t % 900 > 110) for (dy in 0..1) { b.set(c - 2, e + dy, 0.0); b.set(c + 2, e + dy, 0.0) }; for (dx in -1..1) b.set(c + dx, e + 4, 0.0); b.set(c - 2, e + 3, 0.0); b.set(c + 2, e + 3, 0.0) }
}

private fun mushrooms(b: Buf, t: Double) {
    b.ink(Ink.CYAN) { for (k in 0..8) { val x = 1 + k * 2.9; val q = (t / 520 + hash(k * 4.0)) % 1.0; val y = -2 + 24 * q; b.soft(x, y, x, y + 2, 0.4, 0.8) } } // the warm rain
    b.off(mask { _, y -> y >= 21 })
    b.ink(Ink.GREEN) { b.shade(Mask().rect(0, 22, 24, 23), 0.4) }
    val k = when { t < 90 -> 0.3; t < 180 -> 0.55; t < 270 -> 0.85; t < 360 -> 1.08; else -> 1.0 }
    toadstool(b, 10.0, 21, k, t > 400, t)
    val k2 = when { t < 750 -> 0.0; t < 830 -> 0.2; t < 910 -> 0.42; t < 1000 -> 0.52; else -> 0.47 }
    if (k2 > 0) toadstool(b, 20.0, 21, k2, false, t)
}
