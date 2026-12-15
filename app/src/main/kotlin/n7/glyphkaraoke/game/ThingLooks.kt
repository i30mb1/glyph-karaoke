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
    val a = 0.36 + 0.14 * sin(t / 260)
    val cx = 11.5
    val cy = 11.5 + 1.2 * sin(t / 260 + 1)
    fun u(x: Int, y: Int) = ((x - cx) * cos(a) - (y - cy) * sin(a)) / s
    fun v(x: Int, y: Int) = ((x - cx) * sin(a) + (y - cy) * cos(a)) / s
    val glass = mask { x, y -> val uu = u(x, y); val w = abs(v(x, y)); (uu in -8.5..3.0 && w <= 4.1 && !(uu < -7.6 && w > 3.3)) || (uu in 3.0..5.2 && w <= 4.1 - (uu - 3.0) * 1.2) || (uu in 5.0..8.5 && w <= 1.6) }
    val inner = mask { x, y -> glass[x, y] && glass[x - 1, y] && glass[x + 1, y] && glass[x, y - 1] && glass[x, y + 1] }
    b.ink(Ink.MINT) { Grid.each { x, y -> if (glass[x, y]) b.put(x, y, if (inner[x, y]) 0.14 else 0.75) } }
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
