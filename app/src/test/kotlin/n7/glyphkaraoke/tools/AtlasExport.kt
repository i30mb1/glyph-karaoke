package n7.glyphkaraoke.tools

import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt
import n7.glyphkaraoke.game.BeatGrid
import n7.glyphkaraoke.game.Buf
import n7.glyphkaraoke.game.Entry
import n7.glyphkaraoke.game.Grid
import n7.glyphkaraoke.game.Inter
import n7.glyphkaraoke.game.KaraokeEngine
import n7.glyphkaraoke.game.LongWords
import n7.glyphkaraoke.game.LyricLine
import n7.glyphkaraoke.game.Pic
import n7.glyphkaraoke.game.PlayerState
import n7.glyphkaraoke.game.Song
import n7.glyphkaraoke.game.SongOptions
import n7.glyphkaraoke.game.SongSource
import n7.glyphkaraoke.game.ToyMode
import n7.glyphkaraoke.game.WordFrame
import n7.glyphkaraoke.game.frameAt
import n7.glyphkaraoke.game.inter
import n7.glyphkaraoke.lyrics.Lyrics
import n7.glyphkaraoke.lyrics.TrackInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * The atlas: everything the matrix can show, drawn by the app's own engine and played back by `docs/design/atlas/index.html`
 * (the owner reviews looks there). Every state of the toy, every picture, every pause animation and scene, how words come in
 * and how long words fit. The songs are made up: no real lyrics in the repo.
 *
 * - `atlas is current` fails when the engine draws anything differently from `docs/design/atlas/atlas.js`, or when a picture,
 *   animation or toy state has no clip: re-export and look at what changed.
 * - Re-export: `ATLAS_WRITE=1 ./gradlew.bat :app:testDebugUnitTest --tests n7.glyphkaraoke.tools.AtlasExport --rerun -q`.
 *   A clip whose frames changed gets today's date, which the page marks.
 */
class AtlasExport {

    class Clip(val id: String, val sec: String, val title: String, val text: String, val frames: List<FloatArray>) {
        /** One hex digit (16 levels) per dot, 625 per frame. */
        val code: String by lazy {
            buildString(frames.size * 625) { for (f in frames) for (v in f) append(HEX[(v.coerceIn(0f, 1f) * 15).roundToInt()]) }
        }
    }

    private class Section(val id: String, val title: String, val text: String)

    private val sections = listOf(
        Section("toy", "Игрушка", "Что на матрице, пока песня не играет со словами. Смена состояния — плавная, 350 мс."),
        Section("words", "Слова и длинные слова", "Слово крупно в одну строку; не влезает — мелким шрифтом, потом крупно или мелко в две строки, и только потом бегущей строкой. Ниже — тот же набор слов во всех четырёх режимах настройки «Длинные слова»."),
        Section("rhythm", "Подача и ритм", "Без словаря: время слов, знаки, повторы (припев) и рифмы."),
        Section("pict", "Картинки на словах", "Слово остаётся ярким, картинка идёт над и под ним; если слово закрывает строку и дальше пауза — большая картинка на всю матрицу до следующих слов."),
        Section("pause", "Паузы между строками", "Пока песня играет, матрица не гаснет: короткая пауза держит последнее слово, длинная — анимация с отсчётом перед словами."),
        Section("inter", "Анимации в паузах", "Одна на всю паузу без слов (от 3 с, не дольше 12 с), по очереди; в такт, если слышен ритм."),
        Section("scene", "Сценки в такт", "Встают между анимациями, когда в настройках включён «Танец под ритм»; двигаются на каждую долю (здесь — 120 BPM)."),
        Section("family", "Для поддержавших", "Ещё три анимации по мотивам других приложений n7 — после покупки «Угостить кофе»."),
    )

    // ---------- the clips

    private fun clips(): List<Clip> = buildList {
        addAll(toy())
        addAll(words())
        addAll(rhythm())
        addAll(pictures())
        addAll(pauses())
        for (k in Inter.BASIC) add(Clip("inter_" + k.name.lowercase(), "inter", INTER_RU.getValue(k), "", draw(4200) { b, t -> inter(k, b, t, 4200.0) }))
        for (k in Inter.SCENES) add(Clip("scene_" + k.name.lowercase(), "scene", INTER_RU.getValue(k), "", draw(6000) { b, t -> inter(k, b, t, 6000.0, t / 500) }))
        for (k in Inter.FAMILY) add(Clip("family_" + k.name.lowercase(), "family", INTER_RU.getValue(k), "", draw(6000) { b, t -> inter(k, b, t, 6000.0) }))
    }

    private fun toy(): List<Clip> {
        val track = TrackInfo("Sing Along", "The Dots", "", 30_000)
        val lines = listOf(line(1000, 2600, "Тише", "ближе" to 1800), line(3200, 4800, "Мы", "поём" to 3900))
        fun engine(state: PlayerState) = KaraokeEngine().apply { sync(state) }
        val on = PlayerState(access = true, track = track, playing = true, positionMs = 0.0)
        return listOf(
            Clip("toy_no_access", "toy", "Нет доступа", "Нет доступа к уведомлениям: замок и «OPEN APP» бегущей строкой.",
                run(engine(on.copy(access = false)), 4000)),
            Clip("toy_idle", "toy", "Ничего не играет", "Нота дышит (она же иконка и превью игрушки); так же до начала и после конца песни.",
                run(engine(on.copy(track = null, playing = false)), 4800)),
            Clip("toy_loading", "toy", "Ищем слова", "Комета бежит по краю над тусклой нотой, пока слова грузятся.",
                run(engine(on), 3000)),
            Clip("toy_loaded", "toy", "Слова нашлись", "Загрузка плавно сменяется словами песни.",
                run(engine(on.copy(positionMs = 800.0)), 3500) { e, t -> if (t == 1000L) e.setLyrics(track, Lyrics.Synced(lines, wordSync = true)) }),
            Clip("toy_paused", "toy", "Пауза", "Слово гаснет до трети, внизу мигает знак паузы. Долгое нажатие Glyph-кнопки — пауза и продолжение.",
                run(engine(on.copy(playing = false, positionMs = 1500.0)).apply { setLyrics(track, Lyrics.Synced(lines, wordSync = true)) }, 3000)),
            Clip("toy_no_lyrics", "toy", "Песня без слов", "Слов не нашлось: название песни, потом анимации одна за другой.",
                run(engine(on).apply { setLyrics(track, Lyrics.NotFound) }, 9000)),
            Clip("toy_thanks", "toy", "Спасибо", "Поддержавшим: когда слова песни кончились, на всю матрицу выходит сердце.",
                run(engine(on.copy(positionMs = 3500.0)).apply { supporter = true; setLyrics(track, Lyrics.Synced(lines, wordSync = true)) }, 3600)),
        )
    }

    private fun words(): List<Clip> {
        val probe = listOf("Ты", "Secret", "Тук-тук", "Танцуешь", "Пожалуйста", "апельсинов", "ослепительных")
        val out = mutableListOf<Clip>()
        for (w in probe) {
            val s = song(listOf(line(300, 2300, w)), 2900)
            out += Clip("word_" + slug(w), "words", w, describe(s.firstFrame()), frames(s))
        }
        val long = listOf(line(300, 1500, "Хочешь"), line(1700, 3300, "Пожалуйста"), line(3500, 5100, "апельсинов"))
        for (m in LongWords.entries) {
            out += Clip("mode_" + m.name.lowercase(), "words", MODE_RU.getValue(m).first, MODE_RU.getValue(m).second,
                frames(song(long, 5700, opt(mode = m))))
        }
        return out
    }

    private fun rhythm(): List<Clip> {
        val entries = listOf("Тише", "Снизу", "Сверху", "Точки", "Буквы").mapIndexed { i, w -> line(300 + i * 1200L, 1300 + i * 1200L, w) }
        val entrySong = song(entries, 6500)
        assertEquals("one line per entry style", Entry.entries.size, entries.size)
        return listOf(
            Clip("entry", "rhythm", "Подача строки", "Каждая строка появляется по-своему: сразу, снизу, сверху, по точкам, по буквам.", frames(entrySong)),
            Clip("wave", "rhythm", "Волна", "ла-ла, на-на, оу, эй, yeah: буквы прыгают волной.", frames(song(listOf(line(300, 2600, "Ла-ла", "оу" to 1400)), 3200))),
            Clip("exclaim", "rhythm", "Восклицание", "Слово с «!» трясётся.", frames(song(listOf(line(300, 1300, "Эй!")), 1900))),
            Clip("question", "rhythm", "Вопрос", "Слово с «?»: знак выезжает снизу.", frames(song(listOf(line(300, 1900, "Зачем?")), 2500))),
            Clip("held", "rhythm", "Тянется", "Слово дольше секунды: под ним растёт полоса, последняя буква дрожит.", frames(song(listOf(line(300, 2800, "Ты")), 3400))),
            Clip("chorus", "rhythm", "Припев", "Повторённая строка горит инверсией: светится весь круг, буквы тёмные; в конце — круги.", frames(song(listOf(
                line(300, 2500, "Пожелай", "мне" to 1200, "удачи" to 1700),
                line(3400, 5600, "Пожелай", "мне" to 4300, "удачи" to 4800)), 6500))),
            Clip("rhyme", "rhythm", "Рифма", "Последнее слово рифмуется с одной из трёх строк выше: над ним пробегает черта.", frames(song(listOf(
                line(300, 1400, "Не", "умирай" to 700), line(2000, 3200, "Сразу", "в рай" to 2600)), 3800))),
            Clip("glued", "rhythm", "Быстрые слова", "Слово короче 0,24 с склеивается со следующим.", frames(song(listOf(
                line(300, 2200, "А", "я" to 340, "не" to 380, "думаю" to 1100)), 2800))),
        )
    }

    private fun pictures(): List<Clip> = Pic.entries.map { p ->
        val (word, list) = PIC_RU.getValue(p)
        val s = song(listOf(line(300, 1900, word)), 3900)
        assertEquals("«$word» should bring $p", p, s.items.single().pic)
        Clip("pic_" + p.name.lowercase(), "pict", word, list, frames(s))
    }

    private fun pauses(): List<Clip> {
        val withFx = SongOptions(noTitle = true)
        return listOf(
            Clip("pause_short", "pause", "Короткая пауза", "До 3 с: последнее слово остаётся, тускнеет вдвое и рассыпается перед следующей строкой.",
                frames(song(listOf(line(300, 1500, "Я", "иду" to 700), line(3600, 4800, "Ты", "ждёшь" to 4100)), 5400, withFx))),
            Clip("pause_pict", "pause", "Картинка до слов", "После слова с картинкой она держится до следующей строки.",
                frames(song(listOf(line(300, 1500, "Моя", "любовь" to 800), line(4000, 5200, "Со", "мной" to 4500)), 5800, withFx))),
            Clip("pause_burst", "pause", "Конец строки припева", "Вспышка кругами, потом последнее слово до следующей строки.",
                frames(song(listOf(line(300, 1500, "Пожелай", "удачи" to 900), line(2600, 3800, "Пожелай", "удачи" to 3200),
                    line(6000, 7200, "В", "бою" to 6500)), 7800, withFx))),
            Clip("pause_long", "pause", "Длинная пауза", "От 3 с: слово рассыпается под анимацией, за 1,5 с до слов — отсчёт тремя точками.",
                frames(song(listOf(line(300, 1300, "Проигрыш"), line(7300, 8500, "Снова", "мы" to 7900)), 9100, withFx))),
            Clip("pause_title", "pause", "Название песни", "В начале песни, если до слов есть время: «исполнитель — название» бегущей строкой.",
                frames(Song.build(SongSource("Sing Along", "The Dots", 13500, listOf(line(12000, 13000, "Поехали"))), SongOptions()))),
            Clip("pause_note", "pause", "До первой строки", "Название не влезает: нота ждёт первых слов.",
                frames(song(listOf(line(1600, 2800, "Начали")), 3400, withFx))),
        )
    }

    // ---------- drawing

    private fun opt(mode: LongWords = LongWords.MIX) = SongOptions(mode = mode, noTitle = true, noInterlude = true)

    private fun song(lines: List<LyricLine>, end: Long, o: SongOptions = opt()) = Song.build(SongSource("", "", end, lines), o)

    /** A line whose first word is [first] at [s]; more words as (word, ms). */
    private fun line(s: Long, e: Long, first: String, vararg more: Pair<String, Long>): LyricLine {
        val w = listOf(first to s) + more
        return LyricLine(s, e, w.joinToString(" ") { it.first }, w)
    }

    private fun frames(s: Song, beat: BeatGrid? = BeatGrid(500.0, 0.0)): List<FloatArray> =
        (0 until s.end step STEP).map { s.frameAt(it.toDouble(), beat?.at(it.toDouble())) }

    private fun draw(len: Long, f: (Buf, Double) -> Unit): List<FloatArray> =
        (0 until len step STEP).map { t -> Buf().also { f(it, t.toDouble()) }.a }

    /** The engine for [len] ms; [step] runs before each frame at song time t. */
    private fun run(e: KaraokeEngine, len: Long, step: (KaraokeEngine, Long) -> Unit = { _, _ -> }): List<FloatArray> =
        (0 until len step STEP).map { t -> step(e, t); e.frame(STEP).map { it / KaraokeEngine.MAX.toFloat() }.toFloatArray() }

    private fun Song.firstFrame(): WordFrame = items.first().frames.first()

    private fun describe(f: WordFrame): String = when {
        f.marquee != null -> "Не влезает даже мелко в две строки: бегущая строка."
        f.lines.size == 2 && f.small -> "Мелким шрифтом в две строки: ${f.lines.joinToString(" / ")}."
        f.lines.size == 2 -> "Крупно в две строки: ${f.lines.joinToString(" / ")}."
        f.small -> "Крупно не влезает: мелкий шрифт (5 точек в высоту) в одну строку."
        else -> "Крупный шрифт (7 точек в высоту) в одну строку."
    }

    private fun slug(w: String) = w.lowercase().filter { it.isLetterOrDigit() }

    // ---------- the file

    @Test
    fun `atlas is current`() {
        val clips = clips()
        checkComplete(clips)
        val file = atlasFile()
        val old = read(file)
        if (System.getenv("ATLAS_WRITE") != null) {
            write(file, clips, old)
            println("atlas: ${clips.size} clips -> $file")
            return
        }
        val stale = clips.filter { old[it.id]?.second != it.code }.map { it.id } + (old.keys - clips.map { it.id }.toSet())
        if (stale.isNotEmpty()) fail(
            "The atlas is out of date (${stale.size}: ${stale.take(12).joinToString()}). Re-export it and look at the changes:\n" +
                "ATLAS_WRITE=1 ./gradlew.bat :app:testDebugUnitTest --tests n7.glyphkaraoke.tools.AtlasExport --rerun -q",
        )
    }

    /** A new picture, animation or toy state is not done until the atlas shows it. */
    private fun checkComplete(clips: List<Clip>) {
        val ids = clips.map { it.id }.toSet()
        assertEquals("clip ids are unique", clips.size, ids.size)
        for (p in Pic.entries) assertTrue("no atlas clip for $p", "pic_" + p.name.lowercase() in ids)
        for (k in Inter.entries) assertTrue("no atlas clip for $k", ids.any { it.endsWith("_" + k.name.lowercase()) })
        for (m in LongWords.entries) assertTrue("no atlas clip for $m", "mode_" + m.name.lowercase() in ids)
        val modes = mapOf(ToyMode.NO_ACCESS to "toy_no_access", ToyMode.IDLE to "toy_idle", ToyMode.LOADING to "toy_loading",
            ToyMode.LYRICS to "toy_loaded", ToyMode.NO_LYRICS to "toy_no_lyrics", ToyMode.PAUSED to "toy_paused")
        for (m in ToyMode.entries) assertTrue("no atlas clip for $m", modes[m] in ids)
        for (c in clips) {
            assertTrue("${c.id} has no frames", c.frames.isNotEmpty())
            assertTrue("${c.id} is dark", c.frames.any { f -> f.any { it > 0.05f } })
            assertTrue("${c.id} belongs to no section", sections.any { it.id == c.sec })
        }
    }

    private fun atlasFile(): File {
        val here = File(System.getProperty("user.dir") ?: ".")
        val root = if (File(here, "src/main/AndroidManifest.xml").exists()) here.parentFile else here
        return File(root, "docs/design/atlas/atlas.js")
    }

    /** id -> (date of the last change, frames) of the atlas on disk. */
    private fun read(file: File): Map<String, Pair<String, String>> {
        if (!file.exists()) return emptyMap()
        val re = Regex("""^\{"id":"([^"]+)".*"upd":"([^"]+)","f":"([0-9a-f]*)"\},?$""")
        return file.readLines().mapNotNull { re.find(it) }.associate { it.groupValues[1] to (it.groupValues[2] to it.groupValues[3]) }
    }

    private fun write(file: File, clips: List<Clip>, old: Map<String, Pair<String, String>>) {
        val today = LocalDate.now().toString()
        fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        val mask = Grid.VIS.joinToString("") { if (it) "1" else "0" }
        file.parentFile.mkdirs()
        file.writeText(buildString {
            append("// Generated by app/src/test/kotlin/n7/glyphkaraoke/tools/AtlasExport.kt from the app's own engine. Do not edit.\n")
            append("window.ATLAS = {\n\"frameMs\":$STEP,\n\"mask\":\"$mask\",\n\"sections\":[\n")
            append(sections.joinToString(",\n") { "{\"id\":${q(it.id)},\"title\":${q(it.title)},\"text\":${q(it.text)}}" })
            append("\n],\n\"clips\":[\n")
            append(clips.joinToString(",\n") { c ->
                val upd = old[c.id]?.takeIf { it.second == c.code }?.first ?: today
                "{\"id\":${q(c.id)},\"sec\":${q(c.sec)},\"title\":${q(c.title)},\"text\":${q(c.text)},\"upd\":\"$upd\",\"f\":\"${c.code}\"}"
            })
            append("\n]};\n")
        })
    }

    private companion object {
        const val STEP = 50L
        const val HEX = "0123456789abcdef"

        val INTER_RU = mapOf(
            Inter.RIPPLE to "Круги", Inter.VINYL to "Пластинка", Inter.EQ to "Эквалайзер", Inter.WARP to "Полёт сквозь звёзды",
            Inter.COMET to "Комета", Inter.FIREWORKS to "Салют", Inter.SPIRAL to "Спираль", Inter.ECG to "Кардиограмма",
            Inter.RAIN to "Ливень", Inter.CUBE to "Куб", Inter.WAVE to "Волна",
            Inter.FLAME to "Пламя", Inter.HOURGLASS to "Песочные часы", Inter.FISH to "Рыбка",
            Inter.UFO to "Тарелка", Inter.DANCER to "Танцор", Inter.BUNNIES to "Зайцы", Inter.SPEAKERS to "Колонки", Inter.DISCO to "Диско-шар",
        )

        val MODE_RU = mapOf(
            LongWords.MIX to ("Режим: мельче или в две строки" to "Выбран по умолчанию. Мелкий шрифт, две строки, бегущая — в этом порядке."),
            LongWords.CHUNKS to ("Режим: по слогам" to "ХО- → ЧЕШЬ: куски подряд, крупно, с дефисом."),
            LongWords.TWO to ("Режим: только две строки" to "Две строки, а что не влезает — по слогам."),
            LongWords.MARQUEE to ("Режим: только бегущая" to "Слово целиком едет справа налево за своё время."),
        )

        /** A word that brings each picture, and what else brings it. */
        val PIC_RU = mapOf(
            Pic.HEART to ("Люблю" to "любовь, влюбилась, сердечко, целую; love, kiss"),
            Pic.STAR to ("Звёзды" to "звезда, созвездие; star, starlight"),
            Pic.SUN to ("Солнце" to "солнечный, рассвет, закат; sun, summer"),
            Pic.MOON to ("Ночь" to "полночь, луна, сны, засыпай; night, sleep, dream"),
            Pic.FIRE to ("Огонь" to "пламя, сгорю, искры; fire, burn"),
            Pic.RAIN to ("Слёзы" to "дождь, ливень, плакала; rain, tears, cry"),
            Pic.SEA to ("Море" to "волны, парус, океан; sea, ocean"),
            Pic.BOOM to ("Взрыв" to "взорву, бомба; boom, bomb: слово разлетается"),
            Pic.MONEY to ("Деньги" to "бабки, кэш, золото; money, cash, gold"),
            Pic.BLOOD to ("Кровь" to "кровавый; blood, bleed: с букв стекают капли"),
            Pic.SNOW to ("Снег" to "зима, метель, лёд; snow, winter, cold"),
            Pic.LIGHT to ("Свет" to "яркий, сияет; light, shine: две вспышки, не чаще 3 в секунду"),
            Pic.EYES to ("Глаза" to "взгляд, смотри; eyes, look: моргают и косятся"),
            Pic.PHONE to ("Звони" to "звонок, телефон; call, phone: вибрирует"),
            Pic.CLOCK to ("Время" to "часы, минуты; time, clock: стрелки бегут"),
            Pic.CAR to ("Едем" to "машина, трасса; car, drive, road"),
            Pic.SKY to ("Небо" to "лечу, крылья, птицы; sky, fly, wings"),
            Pic.SKULL to ("Смерть" to "умру, убью; die, dead: стучит челюстью"),
            Pic.CROWN to ("Король" to "королева, принцесса; king, queen: корона садится на слово"),
            Pic.BOLT to ("Гром" to "молния; thunder, lightning"),
            Pic.SMILE to ("Смех" to "улыбка, ха-ха; smile, laugh: буквы смеются"),
            Pic.FLOWER to ("Розы" to "цветы, букет; flower, rose: распускается"),
            Pic.HOME to ("Домой" to "дом, дома; home, house: в окнах загорается свет"),
            Pic.NOTE to ("Песня" to "музыка, пою, гитара; music, song, sing"),
        )
    }
}
