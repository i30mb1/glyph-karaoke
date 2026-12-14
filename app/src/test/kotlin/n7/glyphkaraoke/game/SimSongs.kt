package n7.glyphkaraoke.game

import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import org.junit.Assert.fail
import org.junit.Test

/**
 * Made-up songs of different kinds (a ballad, rap, a dance track with long breaks, a slow song, quick word-synced rock, a song
 * without words), played frame by frame through the engine at 25 fps: what shows how often, and what looks broken.
 *
 * - `made-up songs show no visual bugs`: never dark while a song plays, no word cut by the round rim, never the same pause
 *   animation twice in a row.
 * - The report (every line, effect, time shares, suspects): `SIM_OUT=<file> ./gradlew.bat :app:testDebugUnitTest --tests
 *   n7.glyphkaraoke.game.SimSongs --rerun -q`; `SIM_DUMP=<song>:<from ms>:<to ms>` writes those frames as text instead.
 */
class SimSongs {

    /** A song as LRCLIB would give it: lines on bars of [bpm], [gap] bars of no words where a section asks for it. */
    class Spec(val title: String, val artist: String, val bpm: Double, val wordSync: Boolean, val parts: List<Pair<Int, List<String>>>, val barsPerLine: Int = 2, val tail: Int = 8)

    private fun lines(s: Spec): Pair<List<LyricLine>, Long> {
        val bar = 4 * 60000.0 / s.bpm
        var t = 0.0
        val out = ArrayList<LyricLine>()
        for ((gapBars, ls) in s.parts) {
            t += gapBars * bar
            for (text in ls) {
                val start = t.roundToInt().toLong()
                val len = s.barsPerLine * bar
                val words = if (s.wordSync) {
                    val toks = text.split(' ').filter { it.isNotEmpty() }
                    val sy = toks.map { Words.syllables(it) }
                    val step = minOf(bar / 8, len * 0.8 / sy.sum())
                    var at = t
                    toks.mapIndexed { i, w -> (w to at.roundToInt().toLong()).also { at += step * sy[i] } }
                } else null
                out += LyricLine(start, if (s.wordSync) (t + len * 0.85).roundToInt().toLong() else null, text, words)
                t += len
            }
        }
        return out to (t + s.tail * bar).roundToInt().toLong()
    }

    private val songs = listOf(
        Spec("Ночной трамвай", "Сонные окна", 100.0, false, listOf(
            6 to listOf("Я выхожу из дома в тишину", "Город спит и курит у окна", "Ты звонишь мне снова в два часа", "А я молчу, и падает луна"),
            0 to listOf("Скажи мне, где ты", "Скажи мне, с кем ты"),
            0 to listOf("Ночной трамвай увозит нас", "Туда, где горит огонь", "Не отпускай, не отпускай", "Держи меня за ладонь"),
            0 to listOf("Ночной трамвай увозит нас", "Туда, где горит огонь", "Не отпускай, не отпускай", "Держи меня за ладонь"),
            4 to listOf("Мы были как дети, мы были смешны", "Писали на стенах свои имена", "Теперь только ветер и эти сны", "И в каждом окне не моя весна"),
            0 to listOf("Скажи мне, где ты", "Скажи мне, с кем ты"),
            0 to listOf("Ночной трамвай увозит нас", "Туда, где горит огонь", "Не отпускай, не отпускай", "Держи меня за ладонь"),
            6 to listOf("Раз, два, три, четыре", "Я считаю до утра", "Ла-ла-ла, ла-ла-ла", "Ла-ла-ла, до утра"),
            2 to listOf("Ночной трамвай увозит нас", "Туда, где горит огонь", "Не отпускай, не отпускай", "Держи меня за ладонь"),
        )),
        Spec("Бетонный рай", "Кирпич", 92.0, false, listOf(
            2 to listOf(
                "Каждый день как будто бег по кругу, я не сплю", "Пацаны на районе снова делят эту землю",
                "Мама говорит, сынок, ну хватит, отдохни", "Я киваю, но внутри меня горят огни",
                "Деньги приходят и уходят, как вода", "А я остаюсь, я не сдамся никогда",
                "Мой телефон звонит, но я его не беру", "Я сам себе хозяин в этом бетонном раю",
                "Помню, как мы прыгали с гаражей во двор", "Помню, как отец ушёл и хлопнул дверью",
                "С тех пор я понял, что никто не спасёт", "Только я и мой район, только этот полёт",
            ),
            0 to listOf("Эй, эй, бетонный рай", "Эй, эй, не умирай", "Эй, эй, бетонный рай", "Эй, эй, не умирай"),
            0 to listOf(
                "Второй куплет, и я опять на этой сцене", "Мои слова как пули, они летят в цене",
                "Кто-то хейтит, кто-то любит, мне всё равно", "Я смотрю на этот город через грязное окно",
                "П-п-пацаны, держитесь, мы почти дошли", "Мы поднимались с самой нижней земли",
                "ДАААА, это мой голос, это мой ритм", "И этот бит меня никогда не убьёт",
            ),
            0 to listOf("Эй, эй, бетонный рай", "Эй, эй, не умирай", "Эй, эй, бетонный рай", "Эй, эй, не умирай"),
        ), barsPerLine = 1),
        Spec("Neon Hearts", "Glass Avenue", 124.0, false, listOf(
            16 to listOf("Lights go down, we come alive", "Neon hearts in the dark tonight", "Hold me close and close your eyes", "We're the stars in the city lights"),
            0 to listOf("Oh oh oh, oh oh oh", "Dance with me until the sun", "Oh oh oh, oh oh oh", "Dance with me, we're never done"),
            16 to listOf("Hey hey hey", "Hey hey hey", "Hey hey hey"),
            8 to listOf("Lights go down, we come alive", "Neon hearts in the dark tonight"),
            0 to listOf("Oh oh oh, oh oh oh", "Dance with me until the sun", "Oh oh oh, oh oh oh", "Dance with me, we're never done"),
        ), tail = 20),
        Spec("Slow Burn", "Mara Lee", 68.0, false, listOf(
            4 to listOf("I remember every word you said"),
            1 to listOf("Every promise falling like the rain"),
            1 to listOf("I'm still waiting by the door..."),
            1 to listOf("For the sound of you to call my name"),
            2 to listOf("So burn, burn slow", "Don't let me go"),
            1 to listOf("Burn, burn slow", "Never let me know"),
            4 to listOf("Yesterday I found your photograph"),
            1 to listOf("Underneath a pile of empty glasses"),
            1 to listOf("Everybody says that time will heal"),
            1 to listOf("But nobody tells you how it really feels"),
            2 to listOf("So burn, burn slow", "Don't let me go"),
            1 to listOf("Burn, burn slow", "Never let me know"),
        )),
        Spec("Garage Kings", "The Loud Neighbours", 150.0, true, listOf(
            8 to listOf("We don't care what the neighbours say", "Turn it up, turn it UP", "Broken strings and broken hearts", "Crash and burn, we start again"),
            0 to listOf("One, two, three, four", "Jump, jump, jump around", "We are the kings of the garage", "We are the kings, we never stop"),
            8 to listOf("Mama says I'm going crazy", "Daddy says I'm getting lazy", "I just want to play it loud", "I just want to scream and shout"),
            0 to listOf("One, two, three, four", "Jump, jump, jump around", "We are the kings of the garage", "We are the kings, we never stop"),
            16 to listOf("We are the kings, we never stop"),
        ), barsPerLine = 1),
        Spec("Пустые комнаты", "Северный ветер", 76.0, false, listOf(
            4 to listOf("Я снова один в этих пустых комнатах", "Холодный чай и пепел на подоконнике", "Мне снится сердце, которое разбито", "И твои глаза, и твой голос в телефоне"),
            2 to listOf("Прощай, прощай, моя любовь", "Я больше не вернусь"),
            2 to listOf("Прощай, прощай, моя любовь", "Я больше не вернусь"),
            8 to listOf("Падаю, падаю в темноту", "Тихо, тихо, шёпотом", "Кричу, но ты не слышишь меня"),
            2 to listOf("Прощай, прощай, моя любовь", "Я больше не вернусь"),
        )),
    )

    private class Stat {
        var frames = 0
        val label = LinkedHashMap<String, Int>()
        fun add(k: String) { label.merge(k, 1, Int::plus) }
    }

    private val silent = Spec("Тишина в эфире", "Без слов", 120.0, false, emptyList(), tail = 90)

    /** Every song for a new player (five animations open) and for a supporter (all of them). */
    private fun runAll(): Pair<String, List<String>> {
        val out = StringBuilder()
        val hard = ArrayList<String>()
        for (open in listOf<Set<Inter>?>(Unlocks.START.toSet(), null)) {
            out.appendLine("=================== open = ${open?.joinToString { it.name } ?: "ALL"}")
            for (spec in songs + silent) {
                val r = run(spec, open, noLyrics = spec === silent)
                out.append(r.first)
                hard += r.second.map { "${spec.title}: $it" }
            }
        }
        return out.toString() to hard
    }

    @Test
    fun `made-up songs show no visual bugs`() {
        val hard = runAll().second
        if (hard.isNotEmpty()) fail("${hard.size} visual bugs:\n" + hard.take(30).joinToString("\n"))
    }

    @Test
    fun simulate() {
        val path = System.getenv("SIM_OUT") ?: return
        if (System.getenv("SIM_DUMP") != null) return
        File(path).writeText(runAll().first)
    }

    /** The report of [spec], and its bugs that fail the check. */
    private fun run(spec: Spec, open: Set<Inter>?, noLyrics: Boolean = false): Pair<String, List<String>> {
        val (ls, end) = lines(spec)
        val period = 60000.0 / spec.bpm
        val grid = BeatGrid(period, 0.0)
        val opt = SongOptions(mode = LongWords.MIX, fx = true, scenes = true, open = open, wordSync = true, grid = if (spec.wordSync) null else grid)
        val song = Song.build(SongSource(spec.title, spec.artist, end, if (noLyrics) emptyList() else ls), opt)
        val sb = StringBuilder()
        sb.appendLine("\n### ${spec.artist} - ${spec.title}  (${spec.bpm.roundToInt()} BPM, ${end / 1000}s, ${ls.size} lines, wordSync=${spec.wordSync})")

        // --- lines: how each comes in and what it does
        val entries = HashMap<String, Int>()
        for ((k, line) in song.lineItems.withIndex()) {
            val st = line[0].style
            entries.merge(st.name, 1, Int::plus)
            val gk = k % 5
            val notes = line.mapNotNull { i ->
                listOfNotNull(i.pic?.let { "pic:$it${if (i.pv > 0) "/${i.pv}" else ""}" }, i.trick?.let { "trick:$it" }, if (i.wave) "wave" else null,
                    if (i.num >= 0) "num" else null, if (i.reps > 0) "rep${i.rep}/${i.reps}" else null, if (i.rhyme) "rhyme" else null,
                    if (i.caps) "caps" else null, if (i.stut > 0) "stut" else null, if (i.run != null) "run" else null, if (i.dots) "dots" else null,
                    if (i.held) "held" else null, if (i.seqN > 0) "patter" else null, if (i.frames[0].marquee != null) "marquee" else if (i.frames[0].lines.size > 1) "2lines" else if (i.frames[0].small) "small" else null,
                ).takeIf { it.isNotEmpty() }?.let { "${i.text}(${it.joinToString(",")})" }
            }
            sb.appendLine("  L%02d %6.1fs %-8s g%d %s%s | %s".format(k, line[0].s / 1000.0, st, gk, if (line[0].inv) "INV " else "", if (line[0].chorus) "ch" else "  ",
                line.joinToString(" ") { it.text } + if (notes.isEmpty()) "" else "  ⟶ " + notes.joinToString("; ")))
        }
        sb.appendLine("  fx:")
        for (f in song.fx) sb.appendLine("    %6.1f–%6.1f %-5s %s".format(f.s / 1000.0, f.e / 1000.0, f.type, when (f.type) {
            FxType.PICT -> "${f.pic}${if (f.pv > 0) "/${f.pv}" else ""}"
            FxType.BURST -> "${f.inter}"
            FxType.INTER -> "${f.inter}${if (f.pv > 0) "/${f.pv}" else ""}"
            FxType.COUNT -> Song.COUNTS[f.count]
            FxType.REST -> if (f.lone) "note" else "hold '${f.after?.text}'"
            FxType.TITLE -> ""
        }))

        // --- frame by frame at 25 fps
        val dt = 40.0
        var prev: FloatArray? = null
        var prev2: FloatArray? = null
        val bugs = ArrayList<String>()
        val hard = ArrayList<String>()
        var dark = 0
        var darkRun = 0
        var maxDark = 0
        val kind = Stat()
        val bigJumps = ArrayList<String>()
        var t = 0.0
        while (t < end - Song.FINALE) {
            val beat = grid.at(t)
            val f = song.frameAt(t, beat)
            val sum = f.sum()
            if (sum < 0.5f) {
                dark++; darkRun++; maxDark = max(maxDark, darkRun)
                val msg = "%.2fs dark (word=%s fx=%s)".format(t / 1000, song.items.firstOrNull { t >= it.s && t < it.e }?.text, song.fx.filter { t >= it.s && t < it.e }.map { it.type })
                bugs += msg
                // the very start fades in from what the toy showed before (KaraokeEngine cross-fades)
                if (t >= 200) hard += msg
            } else darkRun = 0
            // what is on: the word, or the effects
            val it = song.items.firstOrNull { t >= it.s && t < it.e }
            val active = song.fx.filter { t >= it.s && t < it.e }.map { it.type.name + (it.inter?.let { i -> ":$i" } ?: it.pic?.let { p -> ":$p" } ?: "") }
            kind.add(if (it != null) "WORD" else if (active.isEmpty()) "glow/none" else active.first().substringBefore(':'))
            if (active.count { a -> a.startsWith("INTER") || a.startsWith("PICT") || a.startsWith("BURST") } > 2) bugs += "%.2fs three effects at once: %s".format(t / 1000, active)
            // a one-frame pop: a big change that goes straight back
            if (prev != null && prev2 != null) {
                val d1 = l1(prev, prev2)
                val d2 = l1(f, prev)
                val back = l1(f, prev2)
                if (d1 > 40 && d2 > 40 && back < 0.35 * d1) bugs += "%.2fs one-frame pop (%.0f then back, word=%s tau=%.0f trick=%s pic=%s style=%s inv=%s, fx=%s)".format((t - dt) / 1000, d1, it?.text, it?.let { t - dt - it.s }, it?.trick, it?.pic, it?.style, it?.inv, active)
            }
            if (prev != null) {
                val d = l1(f, prev)
                if (d > 120) bigJumps += "%.2fs Δ%.0f word=%s fx=%s".format(t / 1000, d, it?.text, active)
            }
            prev2 = prev
            prev = f
            t += dt
            kind.frames++
        }
        // words cut by the round edge, too short to read
        for (i in song.items) {
            val d = i.e - i.s
            if (d < 160) bugs += "%.2fs word '%s' on for only %d ms".format(i.s / 1000.0, i.text, d)
            if (i.trick != null || i.pic == Pic.BOOM || i.num >= 0) continue
            val tm = i.s + d * 0.5
            val tx = Buf()
            drawItem(song, i, tm, tx, Buf())
            val lit = tx.a.count { it > 0 }
            val want = i.frames.firstOrNull { it.marquee == null }?.let { fr -> fr.lines.sumOf { l -> glyphCells(if (fr.small) Small else Font, l) } }
            if (want != null && i.frames.size == 1 && lit < want) "%.2fs word '%s' clipped: %d of %d cells lit".format(i.s / 1000.0, i.text, lit, want).let { bugs += it; hard += it }
        }
        // pauses: the same animation twice in a row
        val inters = song.fx.filter { it.type == FxType.INTER }
        for (k in 1 until inters.size) if (inters[k].inter == inters[k - 1].inter) "%.1fs %s twice in a row".format(inters[k].s / 1000.0, inters[k].inter).let { bugs += it; hard += it }

        sb.appendLine("  time share: " + kind.label.entries.sortedByDescending { it.value }.joinToString { "${it.key} ${"%.0f".format(100.0 * it.value / kind.frames)}%" })
        sb.appendLine("  entries: $entries")
        val accents = song.items.count { it.pic != null || it.trick != null }
        sb.appendLine("  words ${song.items.size}, with pic/trick $accents (${"%.0f".format(100.0 * accents / max(1, song.items.size))}%), pause animations ${inters.size}: ${inters.map { "${it.inter}${if (it.pv > 0) "/${it.pv}" else ""}" }}, distinct looks ${inters.map { it.inter to it.pv }.distinct().size}")
        sb.appendLine("  dark frames $dark (longest ${maxDark * 40} ms)")
        sb.appendLine("  big jumps (Δ>120): ${bigJumps.size}")
        bigJumps.take(12).forEach { sb.appendLine("    $it") }
        sb.appendLine("  BUGS ${bugs.size}:")
        bugs.take(40).forEach { sb.appendLine("    $it") }
        return sb.toString() to hard
    }

    /** SIM_DUMP="<song>:<from ms>:<to ms>": the frames as text, 40 ms apart. */
    @Test
    fun dump() {
        val arg = System.getenv("SIM_DUMP") ?: return
        val (n, a, b) = arg.split(':')
        val spec = songs[n.toInt()]
        val (ls, end) = lines(spec)
        val grid = BeatGrid(60000.0 / spec.bpm, 0.0)
        val song = Song.build(SongSource(spec.title, spec.artist, end, ls), SongOptions(scenes = true, grid = if (spec.wordSync) null else grid))
        val sb = StringBuilder()
        var t = a.toDouble()
        while (t <= b.toDouble()) {
            val f = song.frameAt(t, grid.at(t))
            val it = song.items.firstOrNull { t >= it.s && t < it.e }
            sb.appendLine("t=$t word=${it?.text} tau=${it?.let { t - it.s }}")
            for (y in 0 until 25) sb.appendLine((0 until 25).joinToString("") { x -> val v = f[y * 25 + x]; if (v <= 0f) "." else if (v < 0.4f) "-" else if (v < 0.75f) "+" else "#" })
            t += 40
        }
        File(System.getenv("SIM_OUT") ?: "build/dump.txt").writeText(sb.toString())
    }

    private fun l1(a: FloatArray, b: FloatArray): Float { var s = 0f; for (i in a.indices) s += abs(a[i] - b[i]); return s }

    private fun glyphCells(face: Face, s: String): Int = s.sumOf { c -> face.glyph(c)?.sumOf { r -> r.count { it == '#' } } ?: 0 }
}
