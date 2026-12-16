package n7.glyphkaraoke.tools

import java.io.File
import java.util.Random
import kotlin.math.max
import kotlin.math.sqrt
import n7.glyphkaraoke.game.Buf
import n7.glyphkaraoke.game.DICT_FORMS
import n7.glyphkaraoke.game.FxType
import n7.glyphkaraoke.game.Grid
import n7.glyphkaraoke.game.LyricLine
import n7.glyphkaraoke.game.Manner
import n7.glyphkaraoke.game.PIC_LOOKS
import n7.glyphkaraoke.game.Pic
import n7.glyphkaraoke.game.Song
import n7.glyphkaraoke.game.SongOptions
import n7.glyphkaraoke.game.SongSource
import n7.glyphkaraoke.game.pict
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * The guard of variety (15.12.2026, the owner: "we must keep an eye on sameness" and "readability must stay"). Every test run checks:
 * - a picture has as many looks as its songs call for ([SONGS], counted on the owner's 291 songs, [need]);
 * - every big picture reads: big enough, bright enough, not a lit disc, up early;
 * - no two looks of one picture are nearly the same drawing;
 * - a made-up playlist with the owner's word frequencies seldom shows the same look again soon.
 *
 * On real songs: unpack the lyrics as for [WordStats], then `VARIETY=<folder of .txt> ./gradlew.bat :app:testDebugUnitTest --tests
 * n7.glyphkaraoke.tools.Variety --rerun -q` -> `app/build/variety.txt`: what comes back most often, to see what to draw next.
 */
class Variety {
    private val exempt = setOf(Pic.BOOM, Pic.FIRE) // the word itself blows up; the owner likes the fire as it is

    /** Less often in the counted songs, but the owner meets them all the time. */
    private val seenOften = setOf(Pic.STAR, Pic.TREE, Pic.FRIEND, Pic.CAR, Pic.MONEY, Pic.INF, Pic.BROKEN, Pic.DISCO, Pic.GLOBE,
        Pic.NAME, Pic.ROOM, Pic.FLOWER, Pic.LIPS, Pic.KISS)

    /** With three looks these came back most on the real songs (16.12.2026); no picture has fewer than six since. */
    private val often = setOf(Pic.GAME, Pic.GIFT, Pic.GIRL, Pic.BOY)

    private fun need(p: Pic) = (SONGS[p] ?: 0).let { if (it >= 60 || p in seenOften) 10 else if (p in often) 8 else 6 }

    @Test
    fun `frequent pictures have enough looks`() {
        val bad = Pic.entries.filter { it !in exempt && (PIC_LOOKS[it] ?: 1) < need(it) }
            .map { "$it: in ${SONGS[it]} songs of 291, ${PIC_LOOKS[it] ?: 1} looks, needs ${need(it)}" }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    private fun at(p: Pic, v: Int, t: Int): FloatArray = Buf().also { pict(p, it, t.toDouble(), 1700.0, v) }.a

    private fun flash(a: FloatArray) = a.count { it > 0.35f } > Grid.VIS.count { it } * 0.93

    /** The frame of a look that says most: the one with most light between 400 and 1400 ms, a flash aside. */
    private fun key(p: Pic, v: Int): FloatArray = (400..1400 step 100).map { at(p, v, it) }.let { l -> (l.filterNot(::flash).ifEmpty { l }).maxBy { it.sum() } }

    @Test
    fun `big pictures read`() {
        val bad = mutableListOf<String>()
        for (p in Pic.entries - exempt) for (v in 0 until (PIC_LOOKS[p] ?: 1)) {
            val a = key(p, v)
            val lit = a.indices.filter { a[it] > 0.1f }
            val w = lit.maxOf { it % 25 } - lit.minOf { it % 25 } + 1
            val h = lit.maxOf { it / 25 } - lit.minOf { it / 25 } + 1
            if (max(w, h) < 13) bad += "$p$v is small: $w x $h"
            // some moment of the story must be bright (a frosted pane is grey until the heart on it lights up)
            val bright = (300..1500 step 100).maxOf { t -> at(p, v, t).count { it >= 0.5f } }
            if (bright < 15) bad += "$p$v is dim: $bright bright cells"
            if (flash(a)) bad += "$p$v is a lit disc"
            if (at(p, v, 400).count { it > 0.1f } < 12) bad += "$p$v is still dark at 400 ms"
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    /** How alike two drawings are, -1..1: the correlation of their light, a little blurred so that a shift by a cell does not hide it. */
    private fun alike(a: FloatArray, b: FloatArray, blur: Boolean = true): Double {
        fun soft(s: FloatArray) = DoubleArray(625) { i ->
            if (!blur) return@DoubleArray s[i].toDouble()
            var sum = 0.0
            for (dy in -1..1) for (dx in -1..1) { val x = i % 25 + dx; val y = i / 25 + dy; if (x in 0..24 && y in 0..24) sum += s[y * 25 + x] }
            sum / 9
        }
        val idx = Grid.VIS.indices.filter { Grid.VIS[it] }
        val p = soft(a); val q = soft(b)
        val mp = idx.sumOf { p[it] } / idx.size; val mq = idx.sumOf { q[it] } / idx.size
        val c = idx.sumOf { (p[it] - mp) * (q[it] - mq) }
        return c / sqrt(idx.sumOf { (p[it] - mp) * (p[it] - mp) } * idx.sumOf { (q[it] - mq) * (q[it] - mq) } + 1e-9)
    }

    @Test
    fun `looks of a picture are different drawings`() {
        val bad = mutableListOf<String>()
        for (p in Pic.entries) {
            if (p in exempt) continue
            // over the whole story: many a heart ends as a full heart, but each gets there its own way
            val told = (0 until (PIC_LOOKS[p] ?: 1)).map { v -> listOf(300, 600, 900, 1200, 1500).map { at(p, v, it) } }
            for (i in told.indices) for (j in 0 until i) { val k = told[i].zip(told[j], ::alike).average(); if (k > SAME) bad += "$p$j and $p$i are alike: ${"%.2f".format(k)}" }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun `every manner suits enough pictures`() {
        val all = Pic.entries.flatMap { p -> (0 until (PIC_LOOKS[p] ?: 1)).map { p to it } }
        val fit = Manner.entries.associateWith { m -> all.filter { (p, v) -> m.fits(p, v) } }
        println("variety manners of ${all.size} looks: " + fit.entries.joinToString { (m, l) -> "$m ${l.size}" })
        for ((m, l) in fit) assertTrue("$m suits only ${l.size} of ${all.size} looks", l.size >= all.size * 0.12)
    }

    private class Shown(val song: Int, val pic: Pic, val look: Int, val manner: Manner)

    /** Plays [songs] one after another, each going on from the looks the last one showed, as the app does. */
    private fun play(songs: List<Pair<String, List<LyricLine>>>): List<Shown> {
        var shown = emptyMap<Pic, Int>()
        return songs.flatMapIndexed { n, (title, lines) ->
            val s = Song.build(SongSource(title, "", lines.last().s + 8000, lines), SongOptions(shown = shown, scenes = true))
            shown = s.shownAfter
            s.fx.filter { it.type == FxType.PICT }.map { Shown(n, it.pic!!, it.pv, it.manner) }
        }
    }

    /** The share of big pictures whose look was among the last [last] shown. */
    private fun repeats(all: List<Shown>, last: Int) = all.indices.count { i -> (max(0, i - last) until i).any { all[it].pic == all[i].pic && all[it].look == all[i].look } } / all.size.toDouble()

    /** The share that has to come back within [last] however the looks are dealt: there are too few of them. */
    private fun leastRepeats(all: List<Shown>, last: Int) = all.indices.count { i ->
        val n = PIC_LOOKS[all[i].pic] ?: 1
        (max(0, i - last) until i).count { all[it].pic == all[i].pic } >= n
    } / all.size.toDouble()

    /** The refrain of a made-up song comes three times, as in real ones: that is where the same looks came back. */
    @Test
    fun `a chorus does not bring the same looks again`() {
        val rnd = Random(9)
        val bag = SONGS.flatMap { (p, n) -> List(n) { p } }
        fun line() = List(2) { DICT_FORMS.getValue(bag[rnd.nextInt(bag.size)]).random(rnd) }.joinToString(" ")
        val songs = List(60) { n ->
            val chorus = List(4) { line() }
            val text = (1..3).flatMap { List(6) { line() } + chorus }
            "Песня $n" to text.mapIndexed { k, l -> LyricLine(k * 5000L, k * 5000L + 2500, l) }
        }
        val all = play(songs)
        val soon = repeats(all, 40)
        val least = leastRepeats(all, 40)
        println("variety with choruses: ${all.size} big pictures, the same look within the last 40: ${"%.1f".format(100 * soon)} %, at least ${"%.1f".format(100 * least)} %")
        assertTrue("${"%.1f".format(100 * soon)} % came back within 40, ${"%.1f".format(100 * least)} % had to", soon < least + 0.02)
    }

    @Test
    fun `a playlist seldom repeats itself`() {
        val rnd = Random(5)
        val bag = SONGS.flatMap { (p, n) -> List(n) { p } }
        val songs = List(60) { n -> "Песня $n" to List(12) { k -> LyricLine(k * 5000L, k * 5000L + 2500, DICT_FORMS.getValue(bag[rnd.nextInt(bag.size)]).random(rnd)) } }
        val all = play(songs)
        val soon = repeats(all, 40)
        println("variety: ${all.size} big pictures in 60 songs, the same look within the last 40: ${"%.1f".format(100 * soon)} %")
        assertTrue("the same look came back within 40 pictures in ${"%.1f".format(100 * soon)} % of cases", soon < 0.06)
    }

    /**
     * The first look of "want" was the same big star as "star", and "want" is sung eight times as often: the owner saw the star all
     * the time. So no two looks of different pictures may be the same drawing either.
     */
    @Test
    fun `different pictures are different drawings`() {
        val keys = (Pic.entries - exempt).flatMap { p -> (0 until (PIC_LOOKS[p] ?: 1)).map { v -> Triple(p, v, key(p, v)) } }
        val bad = mutableListOf<Pair<Double, String>>()
        for ((i, a) in keys.withIndex()) for (c in keys.subList(0, i)) {
            if (a.first == c.first || setOf(a.first, c.first) in meant) continue
            val k = alike(a.third, c.third, blur = false)
            if (k > SAME_PICTURE) bad += k to "${c.first}${c.second} and ${a.first}${a.second} are alike: ${"%.2f".format(k)}"
        }
        assertTrue(bad.sortedByDescending { it.first }.joinToString("\n") { it.second }, bad.isEmpty())
    }

    /** Alike on purpose: the same face in another mood, and the broken heart is a heart first. */
    private val meant = setOf(setOf(Pic.SMILE, Pic.SAD), setOf(Pic.HEART, Pic.BROKEN))

    private fun List<String>.random(r: Random) = this[r.nextInt(size)]

    @Test
    fun `report on real songs`() {
        val dir = System.getenv("VARIETY")
        assumeTrue(dir != null)
        val songs = File(dir!!).listFiles { f -> f.extension == "txt" }!!.sorted().map { f ->
            // with their times ("[01:02.34] words") the pauses are the real ones
            val timed = f.readLines().mapNotNull { Regex("""^\[(\d+):(\d+(?:\.\d+)?)]\s*(.*)$""").find(it)?.destructured }
                .map { (m, s, l) -> LyricLine(m.toLong() * 60_000 + (s.toDouble() * 1000).toLong(), null, l) }
            f.name to timed.ifEmpty { f.readLines().filter { it.isNotBlank() }.mapIndexed { k, l -> LyricLine(k * 4000L, k * 4000L + 2800, l) } }
        }.filter { (_, l) -> l.any { it.text.isNotBlank() } }
        // what the eye meets: every word with a picture, however often the chorus sings it
        val words = songs.flatMapIndexed { n, (title, lines) ->
            Song.build(SongSource(title, "", lines.last().s + 8000, lines), SongOptions(scenes = true)).items.mapNotNull { i -> i.pic?.let { n to it } }
        }
        val all = play(songs)
        val out = StringBuilder("songs ${songs.size}, big pictures ${all.size}; the same look within the last 20: ${"%.1f".format(100 * repeats(all, 20))} %, 40: ${"%.1f".format(100 * repeats(all, 40))} % (at least ${"%.1f".format(100 * leastRepeats(all, 40))} % with so many looks)\n")
        out.appendLine("\n# repeats within 40 by picture: repeats, shown, looks")
        all.indices.filter { i -> (max(0, i - 40) until i).any { all[it].pic == all[i].pic && all[it].look == all[i].look } }.groupingBy { all[it].pic }.eachCount()
            .entries.sortedByDescending { it.value }.take(25).forEach { (p, n) -> out.appendLine("$p\t$n\t${all.count { it.pic == p }}\t${PIC_LOOKS[p] ?: 1}") }
        out.appendLine("\n# manners\n" + all.groupingBy { it.manner }.eachCount().entries.sortedByDescending { it.value }.joinToString("\n") { "${it.value}\t${it.key}" })
        out.appendLine("\n# songs per look (high = draw more): pictures by how often one look comes back\npicture\tsongs\tshown\tlooks\tsongs per look")
        all.groupBy { it.pic }.map { (p, l) -> listOf(p, l.map { it.song }.toSet().size, l.size, PIC_LOOKS[p] ?: 1) }
            .sortedByDescending { (it[1] as Int).toDouble() / it[3] as Int }
            .forEach { out.appendLine("${it[0]}\t${it[1]}\t${it[2]}\t${it[3]}\t${"%.1f".format((it[1] as Int).toDouble() / it[3] as Int)}") }
        out.appendLine("\n# words with a picture (${words.size}): times, songs, times per song, looks, times per look")
        words.groupBy { it.second }.entries.sortedByDescending { it.value.size.toDouble() / (PIC_LOOKS[it.key] ?: 1) }.forEach { (p, l) ->
            val n = l.map { it.first }.toSet().size
            val looks = PIC_LOOKS[p] ?: 1
            out.appendLine("$p\t${l.size}\t$n\t${"%.1f".format(l.size.toDouble() / n)}\t$looks\t${"%.1f".format(l.size.toDouble() / looks)}")
        }
        File("build/variety.txt").writeText(out.toString())
    }

    private companion object {
        const val SAME = 0.88

        /** Two pictures at their fullest, cell for cell: the old star of "want" and the star itself were at 0.848. */
        const val SAME_PICTURE = 0.845

        /** In how many of the owner's 291 songs a picture's words are (WordStats, 15.12.2026). */
        val SONGS: Map<Pic, Int> = mapOf(
            Pic.HEART to 217, Pic.THINK to 201, Pic.EYES to 187, Pic.WISH to 169, Pic.CLOCK to 165, Pic.MOON to 151, Pic.SAY to 139, Pic.SUN to 137,
            Pic.ALONE to 88, Pic.RADAR to 88, Pic.NOTE to 85, Pic.FEEL to 84, Pic.SKY to 82, Pic.RAIN to 82, Pic.SNOW to 75, Pic.EAR to 74, Pic.BABY to 73,
            Pic.FIRE to 72, Pic.HOME to 72, Pic.HAND to 71, Pic.SMILE to 68, Pic.ANGEL to 66, Pic.LIGHT to 62, Pic.FRIEND to 59, Pic.GLOBE to 58,
            Pic.CITY to 54, Pic.CAR to 53, Pic.MONEY to 53, Pic.BELIEVE to 53, Pic.GAME to 52, Pic.DISCO to 50, Pic.BOY to 49, Pic.GIRL to 48,
            Pic.INF to 48, Pic.PHONE to 47, Pic.BROKEN to 45, Pic.KISS to 43, Pic.SAD to 42, Pic.SKULL to 38, Pic.STAR to 38, Pic.MAIL to 37,
            Pic.GLASS to 35, Pic.PAST to 34, Pic.SORRY to 33, Pic.NAME to 30, Pic.WINDOW to 30, Pic.VOICE to 30, Pic.GIFT to 29, Pic.MOM to 28,
            Pic.PEOPLE to 28, Pic.LIPS to 28, Pic.SEA to 27, Pic.SMOKE to 27, Pic.ROOM to 25, Pic.DICE to 24, Pic.STEPS to 23, Pic.MISS to 22,
            Pic.FLOWER to 18, Pic.WOUND to 18, Pic.DEVIL to 15, Pic.BLOOD to 15, Pic.RAINBOW to 15, Pic.CAT to 13, Pic.MOVIE to 13, Pic.RING to 12,
            Pic.GEM to 12, Pic.ROCKET to 12, Pic.CODE to 12, Pic.CAMERA to 11, Pic.HUG to 11, Pic.COFFEE to 9, Pic.TREE to 9, Pic.BFLY to 7,
            // 16.12.2026, counted on 250 songs
            Pic.LIFE to 77, Pic.AGAIN to 99, Pic.BEST to 50, Pic.GO to 71, Pic.TOGETHER to 69, Pic.WHY to 54, Pic.BYE to 54, Pic.LIE to 33, Pic.TRUTH to 25,
            Pic.WAIT to 50, Pic.STRONG to 40, Pic.BEAUTY to 40, Pic.WATER to 29, Pic.CRAZY to 36, Pic.STOP to 36, Pic.WEAR to 37, Pic.FEAR to 33,
        )
    }
}
