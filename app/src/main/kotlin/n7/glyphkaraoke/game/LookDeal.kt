package n7.glyphkaraoke.game

/**
 * Which look of its picture ([PIC_LOOKS]) a word gets (owner, 15.12.2026: «ратировать правильно а не рандомно»). Before,
 * every song dealt the looks in turn from the first, so the first heart of every song was the same one. Now, in this order:
 * 1. a hint in the line: «половинка» puts the puzzle heart on «сердце», «ключ» the padlock, «овцы» the sheep on the moon ([HINTS]);
 * 2. three unhinted returns of a chorus tell a story ([stories]), once in a round of the looks: while one of its scenes was
 *    shown big lately, the song gets the usual looks instead (else every song with «люблю» in its chorus had the same three hearts);
 *    otherwise the chorus gets the loud looks, the verse the quiet ones ([LOUD]; only where the looks differ that much);
 * 3. otherwise a look not shown yet, kept across songs ([LookShelf]): a new song goes on where the last one stopped, and all
 *    the looks come round before any comes again.
 * A hint works once a song: in a chorus it would bring the same look over and over.
 * The big picture after a line counts on its own: it takes the look longest not seen BIG. Before, every word of the chorus moved
 * the turn on, so the big pictures fell on the same looks by chance (on the owner's songs one in six came back within 40).
 * A picture never shows the same look twice in a row. The prototype deals in turn ([SongOptions.ownWords] off: the parity tests).
 */
internal object LookDeal {
    /** A picture has at most this many looks: [deal] keeps two sets of them in one Int. */
    const val MAX = 16

    /**
     * Sets [Item.pv] of every word with a picture. [shown]: per picture, a bit per look already shown lately round a word, and
     * from bit [MAX] on a bit per look already shown big. Returns the same after this song, for the next one.
     */
    fun deal(lineItems: List<List<Item>>, shown: Map<Pic, Int>, songEnd: Long, adaptive: Boolean = false): Map<Pic, Int> {
        val mask = HashMap(shown)
        val prev = HashMap<Pic, Int>()
        val hintsUsed = HashSet<Pair<Pic, Int>>()
        val bigs = HashMap<Pic, ArrayList<Int>>() // the looks shown big in this song, the latest last
        // Only count lines that actually get a big picture. A fast repeat inside the
        // ten-second cooldown must not advance the story off screen.
        var lastBig: Pic? = null
        var lastBigAt = -1_000_000L
        val pictures = lineItems.mapIndexed { i, items ->
            val end = items.last().e
            val room = (lineItems.getOrNull(i + 1)?.first()?.s ?: songEnd) - end >= BIG_ROOM
            val big = if (!room) null else items.lastOrNull { it.pic != null && (it.pic != lastBig || end - lastBigAt > 10_000) }
            if (big != null) { lastBig = big.pic; lastBigAt = end }
            big
        }
        // A line with an explicit hint (such as a starfish by the sea) keeps its
        // own meaning. Allow one complete story per picture in the whole song.
        val story = mutableMapOf<Int, Int>()
        if (adaptive) {
            for ((i, item) in pictures.withIndex()) if (item != null) item.pair = pairScene(lineItems[i])
            planChapters(pictures, lineItems, shown, story)
        } else for ((pic, scenes) in stories) {
            val told = (shown[pic] ?: 0) ushr MAX
            if (scenes.any { told and (1 shl it) != 0 }) continue
            val repeats = pictures.indices.filter { pictures[it]?.let { p -> p.pic == pic && p.chorus } == true }
                .groupBy { i -> lineItems[i].map { norm(it.raw) } }
                .entries.firstOrNull { (words, indices) -> indices.size >= scenes.size && hints(pic, words, MAX).isEmpty() }
            if (repeats != null) story.putAll(repeats.value.zip(scenes))
        }
        // A short echo ("sun, sun") must not take the look of the next chapter.
        // Keep explicit hints and the classic rotation untouched.
        val reserved = HashMap<Item, Int>()
        if (adaptive && story.isNotEmpty()) {
            val prior = HashMap<Pic, Item>()
            for ((li, items) in lineItems.withIndex()) for (item in items) {
                val pic = item.pic ?: continue
                val echo = prior.put(pic, item) ?: continue
                if (item === pictures[li]) story[li]?.let { reserved[echo] = it }
            }
        }
        for ((li, items) in lineItems.withIndex()) {
            val words = items.map { norm(it.raw) }
            val big = pictures[li]
            for (item in items) {
                val p = item.pic ?: continue
                val n = PIC_LOOKS[p] ?: 1
                if (n <= 1) { item.pv = 0; continue }
                val full = (1 shl n) - 1
                val both = mask[p] ?: 0
                var small = both and full
                var large = (both ushr MAX) and full
                val last = prev[p]
                val before = bigs.getOrPut(p) { ArrayList() }
                val taken = if (item === big) large else small
                // the looks to choose from; of the big ones the longest not seen comes first
                val avoid = reserved[item]
                val fresh = (0 until n).filter { taken and (1 shl it) == 0 && it != last && it != avoid }
                    // a story's scenes wait for a chorus that can tell it whole
                    .let { l -> if (item === big) l.sortedWith(compareBy({ before.lastIndexOf(it) }, { it in stories[p].orEmpty() })) else l }
                val hinted = hints(p, words, n).filter { it != last }
                val loud = LOUD[p]
                val new = fresh.filter { small and (1 shl it) == 0 } // not seen at all yet, small or big
                val scene = story[li]?.takeIf { item === big && it != last && it < n }
                if (scene == null) {
                    item.conclusion = false
                    item.bonus = false
                }
                val pick = scene ?: hinted.firstOrNull { it in fresh } ?: hinted.firstOrNull { p to it !in hintsUsed && it !in before }
                    ?: new.firstOrNull { loud != null && (it in loud) == item.chorus } ?: new.firstOrNull()
                    ?: fresh.firstOrNull { loud != null && (it in loud) == item.chorus } ?: fresh.firstOrNull()
                    ?: (0 until n).firstOrNull { it != last && it != avoid }
                    ?: (0 until n).first { it != last }
                if (pick in hinted) hintsUsed += p to pick
                item.pv = pick
                prev[p] = pick
                small = small or (1 shl pick)
                if (small == full) small = 0
                if (item === big) {
                    before += pick
                    large = large or (1 shl pick)
                    // all seen: a new round, but the latest of this song wait for its second half
                    if (large == full) large = before.takeLast(n / 2).fold(0) { m, l -> m or (1 shl l) }
                }
                mask[p] = small or (large shl MAX)
            }
        }
        return mask
    }

    /** Count only gaps that will actually show a picture. Prefer a repeated phrase, then
     * the same subject across slightly different lines. A duet or a hint keeps its own scene. */
    private fun planChapters(
        pictures: List<Item?>, lines: List<List<Item>>, shown: Map<Pic, Int>, plan: MutableMap<Int, Int>,
    ) {
        val candidates = pictures.indices.filter { i ->
            val item = pictures[i] ?: return@filter false
            val pic = item.pic ?: return@filter false
            item.pair == null && pic in EXTENDED_PLOTS && hints(pic, lines[i].map { norm(it.raw) }, MAX).isEmpty()
        }.groupBy { pictures[it]!!.pic!! }
        for ((pic, indices) in candidates) {
            val plot = EXTENDED_PLOTS.getValue(pic)
            val repeated = indices.groupBy { i -> lines[i].map { norm(it.raw) } }.values.maxBy { it.size }
            val slots = if (repeated.size >= 2) repeated else indices
            val chapters = plot.chapters(slots.size)
            val seen = (shown[pic] ?: 0) ushr MAX
            if (chapters.any { seen and (1 shl it) != 0 }) continue
            for ((i, look) in slots.zip(chapters)) {
                plan[i] = look
                pictures[i]!!.apply {
                    conclusion = look == plot.end && pic in NEW_PLOTS
                    bonus = look == plot.encore
                }
            }
        }
    }

    private val stories = CHORUS_LOOKS.groupBy({ it.pic }, { it.pv }) + mapOf(
        Pic.STAR to listOf(2, 1, 6), // telescope, constellation, star caught in a jar
        Pic.HEART to listOf(6, 4, 13), // Cupid's arrow, two hearts meet, heart-shaped fireworks
    )

    /** A pause this long after a line shows its picture big, ms ([Song]). */
    private const val BIG_ROOM = 600

    /** The looks of [p] its line asks for, in the order of [HINTS]. */
    fun hints(p: Pic, words: List<String>, n: Int): List<Int> {
        val table = HINTS[p].orEmpty() + PACK_HINTS[p].orEmpty()
        return table.filter { (look, keys) -> look < n && words.any { w -> keys.any { k -> matches(w, k) } } }.map { it.first }
    }

    /** "ключ*" is any word starting with it; "key" only that word. */
    private fun matches(w: String, k: String): Boolean = if (k.endsWith('*')) w.startsWith(k.dropLast(1)) else w == k

    fun norm(raw: String): String = raw.lowercase().replace('ё', 'е').filter { it.isLetter() }

    /**
     * The words in a line that ask for a look ("*": the word starts so), per picture. The heart's looks: 0 beats twice with a
     * wave, 1 a glass heart fills, 2 little hearts rise, 3 a balloon, 4 two hearts meet, 5 a heart trace, 6 Cupid's arrow,
     * 7 a padlock and key, 8 drawn on fogged glass, 9 two puzzle halves, 10 loading to 100 %, 11 a sprout, 12 cupped hands,
     * 13 fireworks, 14 bubbles, 15 a love letter. The other pictures' looks: AtlasExport's PIC_LOOKS_RU.
     */
    val HINTS: Map<Pic, List<Pair<Int, List<String>>>> = mapOf(
        Pic.HEART to listOf(
            6 to listOf("стрел*", "ранил*", "ранен*", "ранишь", "попал*", "амур*", "купидон*", "arrow*", "cupid", "shot"),
            7 to listOf("ключ*", "замок", "замке", "замка", "запер*", "закрыт*", "закрой", "открой*", "открыт*", "открыл*", "key", "keys", "lock*", "unlock*", "open"),
            8 to listOf("стекл*", "окн*", "рисую", "рисуй", "нарисую", "нарисовал*", "туман*", "glass", "window*", "draw*", "fog*", "foggy"),
            9 to listOf("половин*", "кусоч*", "часть", "части", "частичк*", "пазл*", "целое", "целый", "half", "halves", "piece*", "puzzle*", "missing", "complete"),
            10 to listOf("жду", "ждать", "ждешь", "жди", "подожди", "скоро", "загруз*", "wait*", "loading", "soon"),
            11 to listOf("расту", "растет", "растем", "вырос*", "расцв*", "цвет*", "весн*", "сад", "grow*", "bloom*", "spring", "flower*", "garden"),
            12 to listOf("держ*", "ладон*", "руках", "руки", "рука", "hold*", "hands", "hand", "keep"),
            13 to listOf("салют*", "взрыв*", "огни", "огнями", "праздник*", "firework*", "explode*", "boom", "fire"),
            14 to listOf("пузыр*", "мечт*", "воздух*", "лопн*", "bubble*", "dream*", "air", "pop"),
            15 to listOf("письм*", "напиш*", "пишу", "пиши", "конверт*", "сообщен*", "letter*", "write", "writing", "wrote", "message*", "text"),
            4 to listOf("вместе", "встреч*", "двое", "вдвоем", "together", "meet", "met"),
            5 to listOf("пульс*", "жив", "живой", "живая", "живу", "alive", "pulse", "breath*", "дыш*"),
            0 to listOf("бьет*", "бьется", "стучит", "стук*", "beat*", "pound*", "racing"),
            3 to listOf("шар*", "лететь", "лечу", "летим", "летать", "взлет*", "небо", "небе", "fly", "flying", "float*", "high", "sky"),
            1 to listOf("полна", "полно", "полное", "полный", "наполн*", "full", "fill*"),
        ),
        Pic.NOTE to listOf(
            1 to listOf("пластинк*", "винил*", "танц*", "record*", "vinyl", "dance*", "dancing"),
            3 to listOf("кассет*", "магнитофон*", "радио", "tape*", "mixtape", "radio", "cassette*"),
            2 to listOf("ноты", "нот", "пою", "петь", "пой", "sing", "singing", "sang"),
        ),
        Pic.MOON to listOf(
            4 to listOf("овц*", "овеч*", "считаю", "бессонниц*", "sheep", "count", "counting", "insomnia"),
            2 to listOf("сплю", "спать", "спи", "усн*", "засып*", "sleep*", "asleep"),
            3 to listOf("сова", "совы", "филин*", "owl*", "темнот*", "тьма", "dark", "darkness"),
            1 to listOf("звезд*", "star", "stars", "полнолун*"),
        ),
        Pic.EYES to listOf(
            2 to listOf("очки", "очках", "круто", "крутой", "cool", "glasses", "sunglasses", "shades"),
            3 to listOf("ищу", "искать", "ищешь", "найти", "найду", "далек*", "вдали", "search*", "find", "far", "looking"),
            4 to listOf("прятк*", "прячу", "прячешь", "спрят*", "тайком", "hide", "hiding", "peek*"),
        ),
        Pic.WISH to listOf(
            4 to listOf("рожден*", "свеч*", "торт*", "birthday", "candle*", "cake"),
            3 to listOf("монет*", "удач*", "фонтан*", "coin*", "luck*", "lucky", "fountain"),
            2 to listOf("волшеб*", "маги*", "чудо", "чудеса", "magic*", "miracle*"),
            1 to listOf("ветер", "ветра", "ветром", "wind", "blow*", "одуванчик*"),
        ),
        Pic.CLOCK to listOf(
            2 to listOf("дни", "дней", "днями", "недел*", "календар*", "days", "week*", "calendar"),
            3 to listOf("тик*", "минут*", "секунд*", "tick*", "minute*", "second*"),
            1 to listOf("песок", "песка", "утека*", "sand"),
        ),
        Pic.ALONE to listOf(
            3 to listOf("море", "моря", "морем", "морю", "волн*", "лодк*", "океан*", "берег*", "sea", "ocean", "boat", "wave*", "shore"),
            2 to listOf("окн*", "дом", "доме", "дома", "ночь", "ночью", "window*", "home", "house", "night"),
            1 to listOf("двор*", "детств*", "качел*", "парк*", "childhood", "swing*", "park", "playground"),
        ),
        Pic.RAIN to listOf(
            1 to listOf("зонт*", "umbrella*"),
            2 to listOf("стекл*", "окн*", "слез*", "glass", "window*", "tear", "tears"),
            3 to listOf("луж*", "кораблик*", "puddle*", "paper"),
        ),
        Pic.SNOW to listOf(
            2 to listOf("новогодн*", "рождеств*", "зим*", "шар*", "christmas", "winter", "globe"),
            1 to listOf("сосульк*", "капел*", "тает", "таю", "растаял*", "melt*", "крыш*", "roof*"),
        ),
        Pic.SMILE to listOf(
            2 to listOf("любов*", "люблю", "влюб*", "love", "crush"),
            1 to listOf("смех*", "смеюсь", "смеешься", "смешно", "ха", "хаха", "laugh*", "lol", "haha"),
        ),
        // 0 a bubble with typing dots, 1 two bubbles, 2 a megaphone, 3 tins on a string, 4 a parrot
        Pic.SAY to listOf(
            2 to listOf("громк*", "громче", "крик*", "крич*", "ору", "орешь", "всем", "loud*", "shout*", "scream*", "everybody", "everyone"),
            4 to listOf("снова", "опять", "повтор*", "птиц*", "болта*", "again", "repeat*", "bird*"),
            3 to listOf("далек*", "издалек*", "звон*", "слыш*", "шепч*", "шепт*", "far", "hear", "whisper*", "call*"),
            1 to listOf("друг", "другу", "спрос*", "ответ*", "вместе", "ask*", "answer*", "together"),
            0 to listOf("пиш*", "напиш*", "молч*", "жду", "text*", "waiting", "silence"),
        ),
        // 0 a kiss flies up, 1 a lipstick, 2 a wide smile
        Pic.LIPS to listOf(
            1 to listOf("помад*", "красн*", "lipstick", "lipgloss", "red"),
            2 to listOf("улыб*", "зуб*", "smil*", "teeth", "grin*"),
            0 to listOf("цел*", "поцел*", "kiss*"),
        ),
        // 0 the sun with its rays, 1 it rises from the sea, 2 in sunglasses, 3 from behind a cloud
        Pic.SUN to listOf(
            1 to listOf("утр*", "рассвет*", "заря", "зари", "зарю", "море", "моря", "встает", "morning*", "sunrise*", "sea", "ocean", "rise*", "rising"),
            2 to listOf("лето", "летом", "лета", "жар*", "пляж*", "круто", "summer*", "hot", "beach*", "cool"),
            3 to listOf("туч*", "облак*", "дожд*", "пасмурн*", "cloud*", "rain*", "grey", "gray"),
        ),
    )

    /** The looks loud enough for a chorus; the rest are for the verses. Only the heart has so many that it matters. */
    val LOUD: Map<Pic, Set<Int>> = mapOf(
        Pic.HEART to setOf(0, 4, 6, 9, 10, 13),
    )
}

/**
 * Which looks of each picture the last songs showed: the next song goes on from there ([LookDeal]). Every engine playing the
 * same track (the toy, the widgets, the app screen) gets the same start, so they show the same looks; the first one built
 * moves the shelf on. The app keeps one shelf and saves it ([save], [load]); without a shelf each song starts afresh.
 */
class LookShelf {
    private val shown = HashMap<Pic, Int>()
    private val given = LinkedHashMap<String, Map<Pic, Int>>()
    private val done = ArrayDeque<String>()

    /** Called with [save] after a song moves the shelf on. */
    var onChange: (String) -> Unit = {}

    @Synchronized
    internal fun startFor(trackKey: String): Map<Pic, Int> {
        given[trackKey]?.let { return it }
        val start = HashMap(shown)
        given[trackKey] = start
        while (given.size > KEEP) given.remove(given.keys.first())
        return start
    }

    @Synchronized
    internal fun ended(trackKey: String, after: Map<Pic, Int>) {
        if (trackKey in done) return
        done.addLast(trackKey)
        while (done.size > KEEP) done.removeFirst()
        shown.clear()
        shown.putAll(after)
        onChange(save())
    }

    /** "HEART:1234,MOON:5". */
    @Synchronized
    fun save(): String = shown.entries.filter { it.value != 0 }.joinToString(",") { "${it.key.name}:${it.value}" }

    @Synchronized
    fun load(saved: String?) {
        shown.clear()
        for (part in saved.orEmpty().split(',')) {
            val pic = runCatching { Pic.valueOf(part.substringBefore(':')) }.getOrNull() ?: continue
            part.substringAfter(':').toIntOrNull()?.let { shown[pic] = it }
        }
    }

    private companion object {
        const val KEEP = 8
    }
}
