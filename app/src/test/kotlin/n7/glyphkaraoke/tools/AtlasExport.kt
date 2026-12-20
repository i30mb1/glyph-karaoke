package n7.glyphkaraoke.tools

import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import n7.glyphkaraoke.beat.BandMeter
import n7.glyphkaraoke.game.BeatGrid
import n7.glyphkaraoke.game.Cover
import n7.glyphkaraoke.game.Drop
import n7.glyphkaraoke.game.Finale
import n7.glyphkaraoke.game.FxType
import n7.glyphkaraoke.game.drop
import n7.glyphkaraoke.game.finale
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
import n7.glyphkaraoke.game.ChorusDemo
import n7.glyphkaraoke.game.SongSource
import n7.glyphkaraoke.game.ToyMode
import n7.glyphkaraoke.game.Trick
import n7.glyphkaraoke.game.EXIT
import n7.glyphkaraoke.game.INTER_LOOKS
import n7.glyphkaraoke.game.Manner
import n7.glyphkaraoke.game.PIC_LOOKS
import n7.glyphkaraoke.game.WordFrame
import n7.glyphkaraoke.game.frameAt
import n7.glyphkaraoke.game.inter
import n7.glyphkaraoke.game.pict
import n7.glyphkaraoke.game.liveEq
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
 *   A clip whose frames changed gets the time of this export (to the minute), and the page marks only the clips of the last
 *   export: a day of edits gets one badge per round, not one for the whole day (the owner could not find what was new).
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
        Section("show", "Шоу Glyph", "Истории в паузах между строками. В короткой песне сразу виден финал. На двух повторах есть завязка, на трёх — ещё и середина."),
        Section("pairs", "Дуэты слов", "Два знакомых образа складываются в одну анимацию."),
        Section("moves", "Переходы", "Точки на матрице переходят от последнего слова строки к картинке."),
        Section("guests", "Спутники и вечеринка", "Настраиваются в разделе «Шоу Glyph»."),
        Section("secrets", "Секреты", "Иногда появляются в песнях. Четвёртая глава открывает один из пяти эффектов."),
        Section("words", "Слова и длинные слова", "Слово крупно в одну строку; не влезает — мелким шрифтом, потом крупно или мелко в две строки, потом мелко в три, и только потом бегущей строкой. Ниже — тот же набор слов во всех четырёх режимах настройки «Длинные слова»."),
        Section("rhythm", "Подача и ритм", "Без словаря: время слов, знаки, повторы (припев), рифмы, счёт, заикание, крик капсом. Строка без времени слов идёт по долям, если слышен ритм. Слово без своей картинки и фокуса двигается в такт — по-своему в каждой строке."),
        Section("trick", "Фокусы на словах", "Слово само делает то, что значит: падает, трескается, шепчет, мерцает. Вместе с картинкой, если она у слова тоже есть."),
        Section("pict", "Картинки на словах", "Слово остаётся ярким, картинка идёт над и под ним; если в строке было слово с картинкой и дальше пауза — большая картинка на всю матрицу до следующих слов (одна и та же — не чаще раза в 10 с). У пяти самых частых по три вида, песня показывает их по очереди."),
        Section("manner", "Манеры показа", "Та же большая картинка, показанная по-разному. В песне каждая вторая большая картинка обычная, между ними манеры идут по очереди, у каждой песни со своего места. Манера, в которой картинку не узнать, пропускается."),
        Section("pause", "Паузы между строками", "Пока песня играет, матрица не гаснет: короткая пауза держит последнее слово, длинная — анимация с отсчётом перед словами; отсчёты и вспышки сменяют друг друга."),
        Section("drop", "Дроп", "Только с «В такт музыке»: бас пропал на 3 с и больше, а потом вернулся. Перед дропом картинка паузы стягивается к центру, на дропе — взрыв на весь круг и сценка, до 5 с или до следующих слов. Сценки в песне чередуются."),
        Section("inter", "Анимации в паузах", "Одна на всю паузу без слов (от 3 с, не дольше 8 с); у каждой песни свой порядок. Все бьют в такт: здесь 120 BPM, с «В такт музыке» — доли играющей песни. У пяти, открытых с первого дня, по 2–3 вида — песня показывает их по очереди. Каждая уходит по-своему, следующая проявляется поверх."),
    )

    // ---------- the clips

    private fun clips(): List<Clip> = buildList {
        addAll(toy())
        fun story(id: String, word: String, title: String, caption: String) {
            val demo = ChorusDemo(word)
            add(Clip("${id}_story", "toy", "Три припева — $title", caption,
                (0L until ChorusDemo.LENGTH step STEP).map(demo::frame)))
        }
        story("star", "Звёзды", "одна история", "Демо до подключения плеера. Телескоп находит звёзды, вспыхивает созвездие, одна звезда попадает в банку.")
        story("heart", "Люблю", "два сердца", "Демо до подключения плеера. Стрела Амура зажигает сердце, два сердца встречаются, вспыхивает салют.")
        story("moon", "Луна", "лунная экспедиция", "Старт ракеты, месяц в забрале космонавта, флаг на Луне.")
        story("sea", "Море", "поиски клада", "Перископ поворачивается, подлодка освещает дно, открывается сундук.")
        story("cat", "Кот", "рыбалка", "Кот замечает рыбку, опускает в воду лапу и ловит один пузырь.")
        story("note", "Песня", "путь звука", "Со сцены в колонку, из колонки в наушники.")
        story("city", "Город", "вечер в парке", "Билет на аттракцион, колесо обозрения, салют над крышами.")
        story("rain", "Дождь", "после грозы", "Сверкает молния, лягушка прыгает на кувшинку, над холмами встаёт радуга.")
        addAll(showClips(PIC_RU.mapValues { it.value.first }, STEP))
        addAll(words())
        addAll(rhythm())
        addAll(grooves())
        addAll(tricks())
        addAll(pictures())
        addAll(manners())
        addAll(pauses())
        addAll(drops())
        // in the order they take turns in the app
        for (k in Inter.pool(own = true)) {
            add(Clip("inter_" + k.name.lowercase(), "inter", INTER_RU.getValue(k), (STAGE_RU[k]?.let { "$it " } ?: "") + leaves(k), draw(6000) { b, t -> inter(k, b, t, 6000.0, t / 500) }))
            // its other looks, dealt in turn through a song
            for (v in 1 until (INTER_LOOKS[k] ?: 1)) add(Clip("inter_" + k.name.lowercase() + "_" + (v + 1), "inter", INTER_RU.getValue(k) + " — вид ${v + 1}",
                INTER_LOOKS_RU.getValue(k)[v - 1] + " " + leaves(k), draw(6000) { b, t -> inter(k, b, t, 6000.0, t / 500, v) }))
            if (k == Inter.EQ) add(liveEqClip())
        }
    }

    /** The equalizer of the sound heard, on a made-up groove at 120 BPM: a kick on every beat, a snare on two and four, hats on the eighths. */
    private fun liveEqClip(): Clip {
        val meter = BandMeter()
        val rnd = Random(7)
        var melody = DoubleArray(3)
        val frames = ArrayList<FloatArray>()
        for (t in 0 until 6000L step 10) {
            if (t % 125 == 0L) melody = DoubleArray(3) { -24 + 12 * rnd.nextDouble() }
            val ph = (t % 500) / 500.0
            val beatNo = t / 500
            val kick = -40 + 36 * exp(-ph * 7)
            val snare = if (beatNo % 2 == 1L) -40 + 30 * exp(-ph * 9) else -40.0
            val hat = -40 + 26 * exp(-(t % 250) / 250.0 * 14)
            val bass = -22 + 5 * sin(t / 2000.0 * PI)
            val db = doubleArrayOf(kick, mix(kick - 4, bass), mix(bass, melody[0]), mix(melody[1], snare), mix(melody[2], snare - 3), mix(hat, snare - 8), hat - 3)
            val bars = meter.feedDb(db, 10.0)
            if (t % STEP == 0L) frames += Buf().also { liveEq(it, bars, t.toDouble(), 6000.0) }.a
        }
        return Clip("inter_eq_live", "inter", "Эквалайзер — живой",
            "С «В такт музыке» столбики показывают звук песни: слева бас, справа тарелки, шапочки падают медленнее. " +
                "Заменяет нарисованный эквалайзер, а в песне без слов идёт через одну анимацию. Здесь — выдуманный бит. " + leaves(Inter.EQ),
            frames)
    }

    /** What bursts out on a drop: 120 BPM, a clap on every second beat; and in the app's engine, the break before it and the words after. */
    private fun drops(): List<Clip> = Drop.entries.map { k ->
        Clip("drop_" + k.name.lowercase(), "drop", DROP_RU.getValue(k).first, DROP_RU.getValue(k).second,
            draw(4000) { b, t -> drop(k, b, t, t / 500, if (t < 500) 1e9 else (t - 500) % 1000, ((t - 500) / 1000).toInt()) })
    } + listOf(
        Clip("drop_song", "drop", "Дроп в песне", "Проигрыш: бас пропал, картинка стягивается; бас вернулся — взрыв и сценка; перед словами она уходит.",
            run(dropEngine(8000.0, listOf(line(1000, 2000, "Тише"), line(17_000, 18_500, "Мы", "поём" to 17_700))), 10_500) { e, t ->
                val left = 5000 - t
                if (left in 1..5000) e.drums(0.0, clap = false, drop = false, off = false, breakMs = 8000.0 - left)
                if (t == 5000L) e.drums(0.0, clap = false, drop = true, off = false, breakMs = 0.0)
                if (t > 5000 && (t - 5000) % 1000 == 500L) e.drums(0.0, clap = true, drop = false, off = false, breakMs = 0.0)
            }),
        Clip("drop_word", "drop", "Дроп на слове", "Если в этот миг поют, слово остаётся как есть: удар пробегает только по краю круга.",
            run(dropEngine(1000.0, listOf(line(1000, 3400, "Стоял"), line(3800, 5000, "Мы", "поём" to 4300))), 2300) { e, t ->
                if (t == 900L) e.drums(0.0, clap = false, drop = true, off = false, breakMs = 0.0)
            }),
    )

    /** In the middle of a made-up song at [at]; its time is far enough in for a drop. */
    private fun dropEngine(at: Double, lines: List<LyricLine>): KaraokeEngine {
        val shift = 10_000L
        val track = TrackInfo("Sing Along", "The Dots", "", 60_000)
        val moved = lines.map { l -> LyricLine(l.s + shift, l.e?.plus(shift), l.text, l.words?.map { (w, t) -> w to t + shift }) }
        return KaraokeEngine(SongOptions(scenes = true, noTitle = true)).apply {
            sync(PlayerState(access = true, track = track, playing = true, positionMs = at + shift))
            setLyrics(track, Lyrics.Synced(moved, wordSync = true))
        }
    }

    /** Two sounds in dB played together. */
    private fun mix(a: Double, b: Double) = 10 * log10(10.0.pow(a / 10) + 10.0.pow(b / 10))

    private fun leaves(k: Inter) = "Уходит: " + EXIT_RU.getValue(EXIT.getValue(k)) + "."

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
            Clip("toy_thanks", "toy", "Спасибо", "Поддержавшим: когда слова песни кончились, на всю матрицу выходит финал — у каждой песни свой, одна и та же песня кончается всегда одинаково. Все пять — ниже.",
                run(engine(on.copy(positionMs = 3500.0)).apply { supporter = true; setLyrics(track, Lyrics.Synced(lines, wordSync = true)) }, 3600)),
        ) + Finale.entries.map { k ->
            Clip("finale_" + k.name.lowercase(), "toy", "Финал: " + FINALE_RU.getValue(k).first, "Поддержавшим. " + FINALE_RU.getValue(k).second,
                draw(1700) { b, t -> finale(k, b, t, 1700.0) })
        }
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
        val entries = listOf("Сразу", "Снизу", "Сверху", "Точки", "Буквы", "Слева", "Каскад", "Шторка").mapIndexed { i, w -> line(300 + i * 1200L, 1300 + i * 1200L, w) }
        val entrySong = song(entries, 10_100)
        assertEquals("one line per entry style", Entry.entries.size, entries.size)
        // a line without word times: by syllables, or on the beat heard (here 120 BPM)
        val untimed = listOf(LyricLine(300, 3800, "Мы идём туда где нас нет", null), LyricLine(4300, 7800, "И никто не ждёт", null))
        val est = SongOptions(wordSync = false, noTitle = true, noInterlude = true)
        return listOf(
            Clip("entry", "rhythm", "Подача строки", "Каждая строка появляется по-своему: сразу, снизу, сверху, по точкам, по буквам, слева направо, буквы падают по очереди, половинки съезжаются.", frames(entrySong)),
            Clip("untimed_syll", "rhythm", "Без времени слов: по слогам", "У строки есть только начало: слова делят её время по числу слогов.",
                frames(song(untimed, 8400, est), null)),
            Clip("untimed_beat", "rhythm", "Без времени слов: по долям", "Слышен ритм: слог — доля такта (восьмая или шестнадцатая, под темп песни), слова сменяются в такт музыке.",
                frames(song(untimed, 8400, est.copy(grid = BeatGrid(500.0, 0.0))))),
            Clip("repeat", "rhythm", "Повтор слова", "Одно слово подряд: каждое ярче прежнего, на последнем вспыхивает край.",
                frames(song(listOf(line(300, 2400, "Эй", "эй" to 900, "эй" to 1500)), 3000))),
            Clip("count", "rhythm", "Счёт", "Числа подряд — большие цифры на весь круг.", frames(song(listOf(line(300, 2600, "Раз", "два" to 1000, "три" to 1700)), 3200))),
            Clip("dots", "rhythm", "Многоточие", "Слово с «...» гаснет, под ним по одной появляются точки.", frames(song(listOf(line(300, 2200, "Ну", "и..." to 800)), 2800))),
            Clip("caps", "rhythm", "Капсом", "Слово капсом в обычной строке: жирно ударяется и подчёркнуто.",
                frames(song(listOf(line(300, 2400, "Я", "СКАЗАЛ" to 700, "нет" to 1600)), 3000))),
            Clip("stutter", "rhythm", "Заикание", "«м-м-мама»: слово целиком, первая буква мигает столько раз.", frames(song(listOf(line(300, 1900, "м-м-мама")), 2500))),
            Clip("run", "rhythm", "Протяжная буква", "«Даааа»: тянущаяся буква идёт волной.", frames(song(listOf(line(300, 2300, "Даааа")), 2900))),
            Clip("seq", "rhythm", "Скороговорка", "Пять–девять быстрых слов: точки внизу отсчитывают слова строки.",
                frames(song(listOf(line(300, 2200, "Мы", "идём" to 580, "туда" to 860, "где" to 1140, "нас" to 1420, "нет" to 1700)), 2800))),
            Clip("wave", "rhythm", "Волна", "ла-ла, на-на, оу, эй, yeah: буквы прыгают волной.", frames(song(listOf(line(300, 2600, "Ла-ла", "оу" to 1400)), 3200))),
            Clip("exclaim", "rhythm", "Восклицание", "Слово с «!» трясётся.", frames(song(listOf(line(300, 1300, "Эй!")), 1900))),
            Clip("question", "rhythm", "Вопрос", "Слово с «?»: знак выезжает снизу.", frames(song(listOf(line(300, 1900, "Зачем?")), 2500))),
            Clip("held", "rhythm", "Тянется", "Слово дольше секунды: под ним растёт полоса, по буквам бежит волна: каждая по очереди загорается и приподнимается.", frames(song(listOf(line(300, 2800, "Ты")), 3400))),
            Clip("chorus", "rhythm", "Припев", "Повторённые строки — припев. Его первая строка горит инверсией (светится весь круг, буквы тёмные), дальше — как обычно, с картинками и фокусами; после каждой строки вспышка, всякий раз другая.",
                frames(song(listOf(
                    line(300, 2500, "Пожелай", "мне" to 1200, "удачи" to 1700),
                    line(3400, 5600, "Пожелай", "мне" to 4300, "удачи" to 4800),
                    line(6500, 8700, "Пожелай", "мне" to 7400, "удачи" to 7900)), 9600, SongOptions(noTitle = true, noInterlude = true)))),
            Clip("rhyme", "rhythm", "Рифма", "Последнее слово рифмуется с одной из трёх строк выше: над ним пробегает черта.", frames(song(listOf(
                line(300, 1400, "Не", "умирай" to 700), line(2000, 3200, "Сразу", "в рай" to 2600)), 3800))),
            Clip("glued", "rhythm", "Быстрые слова", "Слово короче 0,24 с склеивается со следующим.", frames(song(listOf(
                line(300, 2200, "А", "я" to 340, "не" to 380, "думаю" to 1100)), 2800))),
        )
    }

    private fun tricks(): List<Clip> = Trick.entries.map { k ->
        val (word, list) = TRICK_RU.getValue(k)
        val s = song(listOf(line(300, 2100, word)), 2700)
        assertEquals("«$word» should bring $k", k, s.items.single().trick)
        Clip("trick_" + k.name.lowercase(), "trick", word, list, frames(s))
    }

    private fun pictures(): List<Clip> = Pic.entries.flatMap { p ->
        val (word, list) = PIC_RU.getValue(p)
        val s = song(listOf(line(300, 1900, word)), 3900)
        assertEquals("«$word» should bring $p", p, s.items.single().pic)
        // its other looks: the same word every 11 s (one big picture in 10 s at most), the clip shows the k-th time
        val n = PIC_LOOKS[p] ?: 1
        val again = song((0 until n).map { k -> line(300 + k * 11_000L, 1900 + k * 11_000L, word) }, 3900 + (n - 1) * 11_000L, opt().copy(dealLooks = false))
        val looks = LOOKS_RU[p].orEmpty() + PACKS_RU[p].orEmpty()
        val first = if (looks.size == n) 0 else 1 // the packs of the newest pictures tell of their first look too
        assertEquals("captions of $p", n - first, looks.size)
        listOf(Clip("pic_" + p.name.lowercase(), "pict", word, if (first == 0) "$list. ${looks[0]}" else list, frames(s))) + (1 until n).map { v ->
            assertEquals("the ${v + 1}th $p is its look $v", v, again.items[v].pv)
            Clip("pic_" + p.name.lowercase() + "_" + (v + 1), "pict", "$word — вид ${v + 1}", looks[v - first],
                window(again, 300 + v * 11_000L, 3900 + v * 11_000L))
        }
    }

    private fun manners(): List<Clip> = Manner.entries.filter { it != Manner.PLAIN }.map { m ->
        val (p, v) = MANNER_PICS.getValue(m)
        assertTrue("$m does not fit $p$v", m.fits(p, v))
        val (name, list) = MANNER_RU.getValue(m)
        Clip("manner_" + m.name.lowercase(), "manner", name, list, draw(1700) { b, t -> m.draw(Buf().also { pict(p, it, t, 1700.0, v) }, b, t, 1700.0, 0xFFFFFF) })
    }

    /** The groove: five plain lines (no picture, no trick), the way each goes is its number in the song; 120 BPM. */
    private fun grooves(): List<Clip> {
        val text = listOf(listOf("Мы", "шли", "вперёд"), listOf("Ты", "был", "там"), listOf("Он", "стоял", "тут"), listOf("Вот", "наш", "двор"), listOf("Там", "был", "мост"))
        val lines = text.mapIndexed { k, w -> val a = 300 + k * 2400L; line(a, a + 1800, w[0], w[1] to a + 600, w[2] to a + 1200) }
        val s = song(lines, 12_300, opt().copy(grid = BeatGrid(500.0, 300.0)))
        assertTrue("plain words", s.items.all { it.pic == null && it.trick == null && !it.chorus })
        return GROOVE_RU.mapIndexed { k, (name, list) -> Clip("groove_$k", "rhythm", "В такт: $name", list, window(s, 300 + k * 2400L, 2400 + k * 2400L)) }
    }

    /** The song's frames from [from] to [to]. */
    private fun window(s: Song, from: Long, to: Long): List<FloatArray> = (from until to step STEP).map { s.frameAt(it.toDouble(), BeatGrid(500.0, 0.0).at(it.toDouble())) }

    private fun pauses(): List<Clip> {
        val withFx = SongOptions(noTitle = true)
        return listOf(
            Clip("pause_short", "pause", "Короткая пауза", "До 3 с: последнее слово остаётся, тускнеет вдвое и рассыпается перед следующей строкой.",
                frames(song(listOf(line(300, 1500, "Я", "иду" to 700), line(3600, 4800, "Ты", "ждёшь" to 4100)), 5400, withFx))),
            Clip("pause_pict", "pause", "Картинка до слов", "После строки со словом-картинкой картинка держится до следующей строки.",
                frames(song(listOf(line(300, 1500, "Моя", "любовь" to 800), line(4000, 5200, "Со", "мной" to 4500)), 5800, withFx))),
            Clip("pause_burst", "pause", "Конец строки припева", "Вспышка (по очереди: круги, салют, звёзды, калейдоскоп, спираль, тоннель), потом последнее слово до следующей строки.",
                frames(song(listOf(line(300, 1500, "Пожелай", "удачи" to 900), line(2600, 3800, "Пожелай", "удачи" to 3200),
                    line(6000, 7200, "В", "бою" to 6500)), 7800, withFx))),
            Clip("pause_long", "pause", "Длинная пауза", "От 3 с: слово рассыпается под анимацией, анимация уходит по-своему, за 1,5 с до слов — отсчёт: три квадрата гаснут.",
                frames(longPause("c"))),
            Clip("count_digits", "pause", "Отсчёт цифрами", "Следующая длинная пауза в песне отсчитывает 3-2-1.", frames(longPause("a"))),
            Clip("count_ring", "pause", "Отсчёт кольцом", "Ещё следующая: край круга тает, в центре мигает точка.", frames(longPause("b"))),
            Clip("pause_title", "pause", "Название песни", "В начале песни, если до слов есть время: «исполнитель — название» бегущей строкой.",
                frames(Song.build(SongSource("Sing Along", "The Dots", 13500 + TAIL, listOf(line(12000, 13000, "Поехали"))), SongOptions()), lead = true)),
            Clip("pause_cover", "pause", "Обложка альбома", "Плеер дал обложку и до слов не меньше 2,5 с: она раскрывается из центра, медленно отъезжает и дышит в такт, потом рассыпается под названием. Обложка выдуманная: закат над морем.",
                frames(Song.build(SongSource("Sing Along", "The Dots", 13500 + TAIL, listOf(line(12000, 13000, "Поехали")), madeUpCover()), SongOptions()), lead = true).take(90)),
            Clip("pause_cover_words", "pause", "Обложка до первых слов", "До слов меньше 6 с: обложка стоит до них, первое слово встаёт поверх неё.",
                frames(Song.build(SongSource("Sing Along", "The Dots", 5000 + TAIL, listOf(line(4200, 5000, "Поехали")), madeUpCover()), SongOptions()), lead = true)),
            Clip("pause_note", "pause", "До первой строки", "Название не влезает: нота ждёт первых слов.",
                frames(song(listOf(line(1600, 2800, "Начали")), 3400, withFx), lead = true)),
        )
    }

    /** A made-up album cover: a sun going down into the sea, its path of light on the water, one bright star. */
    private fun madeUpCover(): Cover {
        val n = 300
        val px = IntArray(n * n) { i ->
            val x = i % n
            val y = i / n
            val sea = 180
            var r: Int
            var g: Int
            var b: Int
            if (y < sea) {
                val k = y / sea.toDouble()
                r = (40 + 200 * k).toInt(); g = (20 + 100 * k).toInt(); b = (80 - 30 * k).toInt()
                if (Math.hypot(x - 150.0, y - 180.0) < 62) { r = 255; g = 230; b = 160 }
                if (Math.hypot(x - 70.0, y - 60.0) < 8) { r = 255; g = 255; b = 255 }
            } else {
                r = 12; g = 18; b = 40
                // the path of light: broken stripes, narrower further off
                val half = 20 + (y - sea) * 0.6
                if (kotlin.math.abs(x - 150) < half && (y - sea) % 18 < 7) { r = 230; g = 190; b = 120 }
            }
            (0xff shl 24) or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)
        }
        return Cover.fromArgb(n, n, px)!!
    }

    /** A long pause before words; the title only turns the rotation ("c", "a", "b": the three countdowns). */
    private fun longPause(title: String) = Song.build(SongSource(title, "", 9100 + TAIL, listOf(line(300, 1300, "Проигрыш"), line(7300, 8500, "Снова", "мы" to 7900))),
        SongOptions(noTitle = true))

    // ---------- drawing

    private fun opt(mode: LongWords = LongWords.MIX) = SongOptions(mode = mode, noTitle = true, noInterlude = true)

    /**
     * A made-up song of [end] ms. It runs on for [TAIL] more, which the clip leaves out: a song's last 1.2 s close like an iris,
     * once at the very end of a track, and in every clip it read as the way each thing ends; it only gets in the way of the effects
     * (owner, 13.12.2026).
     */
    private fun song(lines: List<LyricLine>, end: Long, o: SongOptions = opt()) = Song.build(SongSource("", "", end + TAIL, lines), o)

    /** A line whose first word is [first] at [s]; more words as (word, ms). */
    private fun line(s: Long, e: Long, first: String, vararg more: Pair<String, Long>): LyricLine {
        val w = listOf(first to s) + more
        return LyricLine(s, e, w.joinToString(" ") { it.first }, w)
    }

    /**
     * The song's frames from its first word up to its tail. Before the first words of a song without a title the matrix holds a
     * music note; a clip starting there opened on that note every time (owner, 13.12.2026). [lead]: keep the time before the
     * words, for the clips about it.
     */
    private fun frames(s: Song, beat: BeatGrid? = BeatGrid(500.0, 0.0), lead: Boolean = false): List<FloatArray> {
        val from = if (lead) 0L else s.items.firstOrNull()?.s?.toLong() ?: 0L
        return (from until s.end - TAIL step STEP).map { s.frameAt(it.toDouble(), beat?.at(it.toDouble())) }
    }

    private fun draw(len: Long, f: (Buf, Double) -> Unit): List<FloatArray> =
        (0 until len step STEP).map { t -> Buf().also { f(it, t.toDouble()) }.a }

    /** The engine for [len] ms; [step] runs before each frame at song time t. */
    private fun run(e: KaraokeEngine, len: Long, step: (KaraokeEngine, Long) -> Unit = { _, _ -> }): List<FloatArray> =
        (0 until len step STEP).map { t -> step(e, t); e.frame(STEP).map { it / KaraokeEngine.MAX.toFloat() }.toFloatArray() }

    private fun Song.firstFrame(): WordFrame = items.first().frames.first()

    private fun describe(f: WordFrame): String = when {
        f.marquee != null -> "Не влезает даже мелко в три строки: бегущая строка."
        f.lines.size == 3 -> "Не влезает в две строки: мелко в три, средняя шире всех, как круг: ${f.lines.joinToString(" / ")}."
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
        for ((k, n) in INTER_LOOKS) for (v in 1 until n) assertTrue("no atlas clip for look ${v + 1} of $k", "inter_${k.name.lowercase()}_${v + 1}" in ids)
        for (m in Manner.entries) assertTrue("no atlas clip for $m", m == Manner.PLAIN || "manner_" + m.name.lowercase() in ids)
        for (m in LongWords.entries) assertTrue("no atlas clip for $m", "mode_" + m.name.lowercase() in ids)
        for (k in Drop.entries) assertTrue("no atlas clip for drop $k", "drop_" + k.name.lowercase() in ids)
        for (k in Finale.entries) assertTrue("no atlas clip for finale $k", "finale_" + k.name.lowercase() in ids)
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
        val now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
        fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        val mask = Grid.VIS.joinToString("") { if (it) "1" else "0" }
        file.parentFile.mkdirs()
        // Clip by clip: the whole file as one string does not fit the memory of a test.
        file.bufferedWriter().use { out ->
            out.append("// Generated by app/src/test/kotlin/n7/glyphkaraoke/tools/AtlasExport.kt from the app's own engine. Do not edit.\n")
            out.append("window.ATLAS = {\n\"frameMs\":$STEP,\n\"mask\":\"$mask\",\n\"sections\":[\n")
            out.append(sections.joinToString(",\n") { "{\"id\":${q(it.id)},\"title\":${q(it.title)},\"text\":${q(it.text)}}" })
            out.append("\n],\n\"clips\":[\n")
            clips.forEachIndexed { i, c ->
                val upd = old[c.id]?.takeIf { it.second == c.code }?.first ?: now
                if (i > 0) out.append(",\n")
                out.append("{\"id\":${q(c.id)},\"sec\":${q(c.sec)},\"title\":${q(c.title)},\"text\":${q(c.text)},\"upd\":\"$upd\",\"f\":\"").append(c.code).append("\"}")
            }
            out.append("\n]};\n")
        }
    }

    private companion object {
        const val STEP = 50L
        /** The end of a song (its closing iris), left out of the clips. */
        val TAIL = Song.FINALE.toLong()
        const val HEX = "0123456789abcdef"

        /** What the scenes of the stage and the singers show. */
        val STAGE_RU = mapOf(
            Inter.BAND to "Маленькая сцена из зала: барабанщик бьёт палочками на каждую долю, на каждую четвёртую вспыхивает тарелка, бочка светится в такт. Гитарист качается, на восьмую долю прыгает с поднятой гитарой и приземляется на удар тарелки; прожекторы сверху качаются и скрещиваются во вспышке.",
            Inter.DJ to "Диджей в тёмных очках за пультом: крутятся две пластинки с огоньком, наушник прижат к уху. На каждую долю кивает и скретчит, индикаторы растут к дропу, над ним ходят лазеры. Каждые 8 долей — дроп: руки вверх, из-за спины веером бьют лучи.",
            Inter.CROWD to "Концерт изнутри толпы: на сцене силуэт певца на светлом экране, над головами огоньки телефонов качаются волной слева направо, по ним в такт бежит вспышка. На сильную долю сцена вспыхивает, каждые 8 долей сверху сыплется конфетти.",
            Inter.PET to "Цыплёнок из Glyph Pet танцует на светящемся полу: пружинит на каждую долю, каждые четыре доли новое движение — шаг в сторону, крылья вверх по очереди, кружится; моргает, ноты улетают вверх. На восьмую долю прыгает с улыбкой, вокруг искры, приземляется в облачке пыли.",
            Inter.CHOIR to "Три кота на заборе под луной поют по очереди: тянется вверх и открывает рот следующий, нота улетает к небу, хвосты качаются. На восьмую долю поют все разом, луна разгорается и пульсирует.",
            Inter.KARAOKE to "Певец с микрофоном перед экраном: мячик прыгает по словам-точкам в такт, свет бежит по слову, строки уезжают вверх; певец качается. На восьмую долю бьют два прожектора и он вскидывает микрофон.",
        )

        val DROP_RU = mapOf(
            Drop.SPEAKER to ("Колонка" to "Большой динамик бьёт на каждую долю, звук расходится дугами в обе стороны; маленький отвечает на хлопок."),
            Drop.HORNS to ("Коза" to "Рука с «козой» взлетает на каждую долю, за ней бьют лучи; на хлопок по бокам — молнии."),
            Drop.VOLCANO to ("Вулкан" to "На каждую долю вулкан выбрасывает лаву, она падает и стекает по склонам; на хлопок в дыму бьёт молния."),
            Drop.SUPERNOVA to ("Сверхновая" to "Звезда взрывается: на каждую долю от неё уходит кольцо, осколки летят мимо; на хлопок вспыхивают дальние звёзды."),
        )

        val FINALE_RU = mapOf(
            Finale.HEART to ("сердце" to "Большое сердце бьётся дважды."),
            Finale.CURTAIN to ("занавес" to "Кулисы в складках съезжаются с двух сторон, шов между ними вспыхивает и гаснет."),
            Finale.SALUTE to ("салют" to "Три ракеты взлетают одна за другой и рассыпаются искрами, искры оседают и мерцают."),
            Finale.STAR to ("звезда" to "Звёздочка взлетает снизу по дуге со шлейфом и раскрывается в большую звезду, вокруг мигают искры."),
            Finale.RECORD to ("пластинка" to "Пластинка замедляется и останавливается, блик на дорожках замирает, тонарм поднимается к краю."),
        )

        val INTER_RU = mapOf(
            Inter.RIPPLE to "Круги", Inter.VINYL to "Пластинка", Inter.EQ to "Эквалайзер", Inter.WARP to "Полёт сквозь звёзды",
            Inter.COMET to "Комета", Inter.FIREWORKS to "Салют", Inter.SPIRAL to "Галактика", Inter.ECG to "Кардиограмма",
            Inter.RAIN to "Гроза", Inter.CUBE to "Куб", Inter.WAVE to "Волна",
            Inter.TENNIS to "Теннис", Inter.GLOBE to "Глобус", Inter.RADAR to "Радар", Inter.MATRIX to "Цифровой дождь", Inter.DNA to "Спираль ДНК",
            Inter.LAVA to "Лава-лампа", Inter.SNAKE to "Змейка", Inter.CRADLE to "Маятник Ньютона", Inter.TUNNEL to "Тоннель", Inter.KALEIDO to "Калейдоскоп",
            Inter.UFO to "Тарелка", Inter.FLAME to "Пламя",
            Inter.BIRDS to "Птицы на проводах", Inter.WHALE to "Кит", Inter.CAT to "Кот на подоконнике", Inter.ROCKET to "Ракета",
            Inter.LIGHTHOUSE to "Маяк",
            Inter.JELLYFISH to "Медуза", Inter.TRAIN to "Ночной поезд", Inter.WHEEL to "Колесо обозрения", Inter.MIC to "Микрофон",
            Inter.JAR to "Светлячки в банке",
            Inter.BAND to "Рок-группа", Inter.DJ to "DJ", Inter.CROWD to "Зал",
            Inter.PET to "Питомец танцует", Inter.CHOIR to "Кошачий хор", Inter.KARAOKE to "Караоке-бар",
        )

        val EXIT_RU = mapOf(
            "shrink" to "сжимается в точку", "expand" to "разлетается", "sink" to "тонет вниз", "rise" to "уплывает вверх",
            "slide" to "уезжает вправо", "squash" to "сплющивается в линию", "split" to "половинки разъезжаются",
            "iris" to "круг закрывается", "sweep" to "стирается по кругу", "dissolve" to "рассыпается",
        )

        /** A word that does each trick, and what else does it. */
        val TRICK_RU = mapOf(
            Trick.GLITCH to ("Сбой" to "глюк, ошибка, безумие, с ума; glitch, insane: строки дёргаются"),
            Trick.CRACK to ("Разбил" to "сломал, осколки; broken: слово трескается"),
            Trick.FALL to ("Падаю" to "упал, вниз; fall, down: буквы падают"),
            Trick.RISE to ("Вверх" to "выше, подними; high, up: буквы взлетают"),
            Trick.ECHO to ("Снова" to "опять, эхо; again: слово отзывается эхом"),
            Trick.MIRROR to ("Зеркало" to "отражение; mirror: под словом отражение"),
            Trick.WIND to ("Ветер" to "дует, исчез; wind, gone: буквы сдувает"),
            Trick.FLIP to ("Кружит" to "вертится, крутится; spin: слово переворачивается"),
            Trick.DRUNK to ("Пьяный" to "кайф; drunk: буквы шатаются"),
            Trick.WHISPER to ("Тихо" to "тише, шёпот; whisper: слово тусклое"),
            Trick.LOUD to ("Громко" to "крик, ору; loud, scream: слово кричит"),
            Trick.FAST to ("Быстро" to "скорей, бегу; fast, run: слово проносится"),
            Trick.WAIT to ("Жду" to "ждать, подожди; wait: три точки"),
            Trick.JUMP to ("Прыгай" to "прыжок; jump: слово прыгает"),
            Trick.GROW to ("Большой" to "огромный, расту; big: слово растёт"),
            Trick.SHRINK to ("Мал" to "маленький, крошка, далеко; small, far away: слово сжимается"),
            Trick.SHIVER to ("Дрожу" to "дрожь, мурашки; shiver: буквы дрожат"),
            Trick.MELT to ("Таю" to "растаял; melt: буквы тают"),
            Trick.SLICE to ("Режу" to "нож, лезвие; cut: слово разрезано"),
            Trick.JOIN to ("Вместе" to "вдвоём, рядом; together: половинки сходятся"),
            Trick.PART to ("Прощай" to "расстались; goodbye: половинки расходятся"),
            Trick.PULSE to ("Живу" to "жизнь, живой, бьётся; alive: бьётся как сердце"),
            Trick.FLICKER to ("Темно" to "тьма, тень, неон; dark: мерцает как неон"),
            Trick.BACK to ("Назад" to "обратно, вернись; back: буквы задом наперёд"),
            Trick.NO to ("Нет" to "никогда; no, never: слово мотает головой"),
            Trick.NOD to ("Да" to "ага, конечно; yes: слово кивает"),
        )

        val MODE_RU = mapOf(
            LongWords.MIX to ("Режим: мельче или в две строки" to "Выбран по умолчанию. Мелкий шрифт, две строки, три строки мелко, бегущая — в этом порядке."),
            LongWords.CHUNKS to ("Режим: по слогам" to "ХО- → ЧЕШЬ: куски подряд, крупно, с дефисом."),
            LongWords.TWO to ("Режим: только две строки" to "Две строки, а что не влезает — по слогам."),
            LongWords.MARQUEE to ("Режим: только бегущая" to "Слово целиком едет справа налево за своё время."),
        )

        /** A word that brings each picture, and what else brings it. */
        val PIC_RU = mapOf(
            Pic.LIFE to ("Жизнь" to "жить, живу, живой; life, live, alive"),
            Pic.AGAIN to ("Снова" to "опять, вновь, заново, повтори; again, repeat"),
            Pic.BEST to ("Лучший" to "первый, победа, чемпион; best, first, champion"),
            Pic.GO to ("Идём" to "иду, пойдём, путь; walk, path"),
            Pic.TOGETHER to ("Вместе" to "рядом, вдвоём, двое; together, both"),
            Pic.WHY to ("Почему" to "зачем, вопрос; why, question"),
            Pic.BYE to ("Прощай" to "ухожу, уйти, ушла, уезжаю; leave, gone, goodbye"),
            Pic.LIE to ("Ложь" to "врать, обман, неправда; lie, liar"),
            Pic.TRUTH to ("Правда" to "правду; truth, true"),
            Pic.WAIT to ("Жду" to "ждать, подожди, ожидание; wait, waiting"),
            Pic.STRONG to ("Сильно" to "сила, сильный, сильнее; strong, power"),
            Pic.BEAUTY to ("Красиво" to "красивая, красота, прекрасно; beautiful, pretty"),
            Pic.WATER to ("Вода" to "река, капли, дно; water, river"),
            Pic.CRAZY to ("Безумно" to "псих, дурак, схожу с ума; crazy, mad, fool"),
            Pic.STOP to ("Хватит" to "стоп, стой, перестань; stop, enough"),
            Pic.WEAR to ("Платье" to "джинсы, худи, шарф, куртка, модный; dress, jeans, style"),
            Pic.FEAR to ("Боюсь" to "страх, страшно; afraid, scared, fear"),
            Pic.THINK to ("Знаю" to "думаю, мысли, в голове, помню, понимаю; know, think, mind, head. Над словом пузырьки мыслей, в облачке загорается свет; большое — рожица задумалась, глаза вверх, «хмм», пузырьки, загорается лампочка — и улыбка: придумал"),
            Pic.HAND to ("Руки" to "рука, ладони, пальцы; hand, hands, touch. Под словом машет ладошка; большое — ладонь поднимается и машет «привет», пальцы качаются"),
            Pic.CITY to ("Город" to "улицы, район, столица; city, town, street. Под словом силуэт домов, мигают окна; большое — дома вырастают, темнеет, окна загораются одно за другим, выходит месяц"),
            Pic.FRIEND to ("Друг" to "друзья, подруга, братан, бро; friend, bro, buddy. Под словом двое подпрыгивают и дают пять; большое — два друга сходятся, подпрыгивают, дают пять с искрой"),
            Pic.GIRL to ("Девочка" to "девушка, девчонка; girl, lady. Над словом бантик; большое — лицо в длинных волосах с чёлкой и бантом, моргает, бант подпрыгивает"),
            Pic.BOY to ("Парень" to "мальчик, пацан; boy, guy. Над словом кепка; большое — парень в кепке подмигивает и приподнимает её"),
            Pic.PEOPLE to ("Люди" to "толпа, народ; people, crowd. Под словом головы, руки поднимаются по очереди; большое — толпа на концерте, руки вверх волной, луч прожектора"),
            Pic.SORRY to ("Прости" to "извини, прощу; sorry, forgive. Под словом капает слеза; большое — умоляющие глаза, брови домиком, губа дрожит, катится слеза"),
            Pic.BELIEVE to ("Верю" to "поверь, вера; believe, faith, trust. Над словом огонёк свечи; большое — свеча, на фитиле загорается пламя, растёт и колышется, вокруг свет"),
            Pic.NAME to ("Имя" to "зовут; name. Под словом ручка пишет подпись; большое — бейджик, ручка расписывается"),
            Pic.VOICE to ("Голос" to "микрофон; voice, mic. Под словом волна голоса; большое — микрофон, от него расходятся волны"),
            Pic.WINDOW to ("Окно" to "окошко, подоконник; window. Над словом окошко со звездой; большое — шторы раздвигаются, за окном луна и звёзды"),
            Pic.ROOM to ("Комната" to "стены; room, wall. Над словом качается лампа; большое — комната, лампа качается и зажигается, свет на полу"),
            Pic.WOUND to ("Раны" to "шрам, пластырь; wound, scar. Над словом клеится пластырь; большое — царапина, прилетает пластырь и приклеивается наискось, края прижимаются"),
            Pic.STEPS to ("Следы" to "шаги; footsteps, steps. Под словом идут следы; большое — следы ступней идут вверх, левый, правый, потом тают"),
            Pic.MOVIE to ("Кино" to "фильм, Голливуд; movie, film. Под словом бежит киноплёнка; большое — хлопушка открывается и хлопает со вспышкой"),
            Pic.PAST to ("Прошлое" to "воспоминания, память, вчера; past, memories. Над словом проявляется фото; большое — полароид, на нём проявляются двое за руку и сердечко"),
            Pic.RAINBOW to ("Радуга" to "краски, цвет; rainbow, colors. Над словом дуга радуги; большое — радуга встаёт от облака к облаку, полосы переливаются"),
            Pic.AUTUMN to ("Осень" to "листопад, листья; autumn. Падают листья мимо слова; большое — с ветки падают листья, качаясь, и ложатся в кучу"),
            Pic.KISS to ("Поцелуй" to "целую, поцелуи; kiss. Над словом по очереди отпечатываются поцелуи-сердечки; большое — лицо жмурится, и на нём один за другим остаются отпечатки губ"),
            Pic.HUG to ("Обними" to "обнимаю, объятия; hug. Над словом двое сходятся и обнимаются, над ними сердечко; большое — два круглых бегут навстречу, обнимаются, жмурятся и сжимают друг друга, над ними выскакивает сердце"),
            Pic.RING to ("Кольцо" to "свадьба, невеста, жених, замуж; ring, wedding, marry. Над словом колечко, камень искрится; большое — кольцо с камнем поворачивается, камень вспыхивает"),
            Pic.MISS to ("Скучаю" to "тоскую, соскучилась; miss. Два сердечка по краям, искорка летит от одного к другому и зажигает его; большое — грустное сердечко вздыхает и смотрит вверх, в облачке мысли бьётся другое сердце"),
            Pic.BABY to ("Детка" to "малыш, малышка; baby, babe. Над словом глаза-сердечки бьются по очереди; большое — милое личико, глаза становятся сердечками и бьются, щёки краснеют"),
            Pic.MOM to ("Мама" to "мамочка, мамуля; mom, mama, mother. Под словом мама и малыш за руку, малыш подпрыгивает; большое — мама в платье держит малыша за руку, он прыгает, она склоняется, над ними сердце"),
            Pic.FEEL to ("Чувства" to "чувствую, почувствовать; feel, feeling, felt. Над словом бьётся сердечко, от него расходятся волны; большое — человек закрыл глаза, в груди загорается сердце и бьётся, по груди идут волны света"),
            Pic.HEART to ("Люблю" to "любовь, влюбилась, сердечко, нежность, милая; love, heart"),
            Pic.STAR to ("Звёзды" to "звезда, созвездие; star, starlight"),
            Pic.SUN to ("Солнце" to "солнечный, рассвет, закат, день, сегодня, утро, лето; sun, summer, day, today"),
            Pic.MOON to ("Ночь" to "полночь, луна, сны, засыпай; night, sleep, dream"),
            Pic.FIRE to ("Огонь" to "пламя, сгорю, искры; fire, burn"),
            Pic.RAIN to ("Слёзы" to "дождь, ливень, плакала; rain, tears, cry"),
            Pic.SEA to ("Море" to "волны, парус, океан; sea, ocean"),
            Pic.BOOM to ("Взрыв" to "взорву, бомба; boom, bomb: слово разлетается"),
            Pic.MONEY to ("Деньги" to "бабки, кэш, золото; money, cash, gold"),
            Pic.BLOOD to ("Кровь" to "кровавый; blood, bleed: с букв стекают капли"),
            Pic.SNOW to ("Снег" to "зима, метель, лёд, холод; snow, winter, cold"),
            Pic.LIGHT to ("Свет" to "яркий, сияет; light, shine: две вспышки, не чаще 3 в секунду"),
            Pic.EYES to ("Глаза" to "взгляд, смотри, видеть, лицо; eyes, look, see, face: моргают и косятся"),
            Pic.PHONE to ("Звони" to "звонок, телефон; call, phone: вибрирует"),
            Pic.CLOCK to ("Время" to "часы, минуты, год, поздно, скоро, давно; time, clock, year, late, soon: стрелки бегут"),
            Pic.CAR to ("Едем" to "машина, трасса; car, drive, road"),
            Pic.SKY to ("Небо" to "лечу, летят, крылья, птицы; sky, fly, wings"),
            Pic.SKULL to ("Смерть" to "умру, убью, кладбище; die, dead: стучит челюстью"),
            Pic.CROWN to ("Король" to "королева, принцесса; king, queen: корона садится на слово"),
            Pic.BOLT to ("Гром" to "молния; thunder, lightning"),
            Pic.SMILE to ("Смех" to "улыбка, ха-ха, хорошо, счастье; smile, laugh, happy: буквы смеются"),
            Pic.FLOWER to ("Розы" to "цветы, букет; flower, rose: распускается"),
            Pic.HOME to ("Домой" to "дом, дома, дверь; home, house, door: в окнах загорается свет"),
            Pic.NOTE to ("Песня" to "музыка, пою, гитара, ла-ла-ла, пластинки, вечеринка; music, song, party"),
            Pic.BROKEN to ("Боль" to "больно, разбил мне сердце; heartbreak, pain"),
            Pic.ANGEL to ("Ангел" to "рай, святой, бог, душа; angel, heaven, soul"),
            Pic.DEVIL to ("Дьявол" to "демон, чёрт, ад; devil, hell"),
            Pic.CAT to ("Котик" to "кот, кошка; cat, kitty"),
            Pic.GHOST to ("Призрак" to "привидение, вампир; ghost, haunted"),
            Pic.ROCKET to ("Космос" to "ракета, галактика; space, rocket"),
            Pic.GLOBE to ("Мир" to "земля, планета; world, earth"),
            Pic.GAME to ("Игра" to "играть, сыграем; game, play"),
            Pic.CODE to ("Код" to "хакер, компьютер, онлайн; code, online"),
            Pic.TREE to ("Ёлка" to "новый год, рождество; christmas"),
            Pic.GIFT to ("Подарок" to "праздник, сюрприз, торт; gift"),
            Pic.RADAR to ("Ищу" to "искала, найди, потерял; find, search, lost"),
            Pic.SMOKE to ("Дым" to "курю, сигарета, туман; smoke"),
            Pic.GLASS to ("Вино" to "бокал, виски, шампанское; drink, wine"),
            Pic.DOG to ("Собака" to "пёс, щенок; dog, puppy"),
            Pic.BFLY to ("Бабочки" to "мотылёк; butterfly"),
            Pic.GEM to ("Алмаз" to "бриллиант, кристалл, жемчуг; diamond, gem"),
            Pic.LIPS to ("Губы" to "помада; lips, lipstick. Над и под словом по очереди вспыхивают поцелуи; большое — губы складываются в поцелуй, вверх улетает сердечко"),
            Pic.SAY to ("Скажи" to "говорю, сказать, слова; say, tell, talk, words. Над словом облачко, в нём по очереди загораются три точки; большое — в облачке прыгают три точки, потом строка за строкой пишутся слова"),
            Pic.PLANE to ("Самолёт" to "рейс, пилот; plane, flight"),
            Pic.COFFEE to ("Кофе" to "чай, капучино, чашка; coffee, tea"),
            Pic.CAMERA to ("Фото" to "камера, селфи, кадр; photo, camera"),
            Pic.DICE to ("Удача" to "шанс, казино, карты; luck, chance"),
            Pic.INF to ("Навсегда" to "вечно, навеки; forever"),
            Pic.MAIL to ("Письмо" to "пишу, сообщение, смс; letter, message"),
            Pic.WISH to ("Хочу" to "хотел, желание, мечта; want, wanna, wish: падает звезда; большое — через всё небо летит комета с длинным хвостом"),
            Pic.SAD to ("Грустно" to "грусть, печаль, тоска, скучно; sad, blue: грустное лицо, катится слеза"),
            Pic.ALONE to ("Одна" to "один, одинокий, одиночество; alone, lonely: человек под фонарём"),
            Pic.EAR to ("Слушай" to "слышу, звук, наушники; listen, hear, sound"),
            Pic.DISCO to ("Танцуй" to "танец, танцевать, клуб; dance, club: диско-шар, буквы пляшут"),
        )

        /** The second and third looks of the frequent pictures: round the word; on the whole disc. */
        /** The other looks of a pause animation ([INTER_LOOKS]), from the second. */
        val INTER_LOOKS_RU = mapOf(
            Inter.RIPPLE to listOf("Пруд: рыбка плывёт по кругу и на долю делает рывок, в новом месте падает капля, от неё расходятся круги.", "Чёрная дыра: пылинки по спирали затягивает к светящемуся кольцу, на долю оно вспыхивает и бьют два луча."),
            Inter.EQ to listOf("Диктофон: из линии записи выходят столбики голоса, громкие на долю, тише между, каждые восемь долей вдох; мигает огонёк записи.", "Колонка: на долю диффузор толкается вперёд (на каждую четвёртую сильнее), загорается колпачок, от края уходит волна воздуха."),
            Inter.COMET to listOf("Звездопад: ночь над холмом с палаткой, на долю по небу чиркает звезда, каждая четвёртая крупная и рассыпается в конце."),
            Inter.RAIN to listOf("Снеговик: идёт снег, на долю порыв ветра, у снеговика подпрыгивает шляпа и машет рука; иногда моргает, сугроб растёт."),
            Inter.WAVE to listOf("Струна: медиатор опускается, оттягивает струну и отпускает на долю, струна дрожит и затихает; каждые четыре доли щиплет в новом месте.", "Желе: прыгает на долю, сплющивается при приземлении, вытягивается при прыжке, тень на полу сжимается; моргает."),
        )
        /** The looks of the packs (LookPacks.kt); a picture's looks go on from pack to pack in this order. */
        val PACKS_RU: Map<Pic, List<String>> = listOf(LOVE_LOOKS_RU, PEOPLE_LOOKS_RU, NATURE_LOOKS_RU, THING_LOOKS_RU, PLAY_LOOKS_RU,
            FIRE_TREE_LOOKS_RU, FRIEND_PAIN_LOOKS_RU, ROAD_MONEY_LOOKS_RU, WORLD_DANCE_LOOKS_RU,
            NAME_ROOM_LOOKS_RU, FLOWER_SEA_LOOKS_RU, LIPS_KISS_LOOKS_RU, GHOST_MOM_LOOKS_RU, CITY_RING_LOOKS_RU,
            LIFE_AGAIN_LOOKS_RU, BEST_STRONG_LOOKS_RU, TOGETHER_BYE_LOOKS_RU, LIE_FEAR_LOOKS_RU, TRUTH_LOOKS_RU, BEAUTY_WATER_LOOKS_RU,
            PARTY_GAME_LOOKS_RU, GIRL_BOY_LOOKS_RU, CAT_COFFEE_LOOKS_RU, SKY_CAMERA_LOOKS_RU, CHORUS_LOOKS_RU)
            .flatMap { it.entries }.groupBy({ it.key }, { it.value }).mapValues { it.value.flatten() }

        val MANNER_RU = mapOf(
            Manner.NEON to ("Неон" to "Светятся только края, внутри почти темно."),
            Manner.SHADOW to ("Тень" to "Круг горит, картинка стоит перед ним тёмная, глаза и щели просвечивают."),
            Manner.GLOW to ("Свет сзади" to "За картинкой мягкий свет, вокруг неё тёмная кайма."),
            Manner.IRIS to ("Диафрагма" to "Картинка раскрывается из середины кругом."),
            Manner.RISE to ("Снизу" to "Картинка выезжает снизу и встаёт на место."),
            Manner.DOTS to ("Из точек" to "Картинка собирается из рассыпанных точек."),
            Manner.HALVES to ("Половинки" to "Две половины съезжаются с боков."),
            Manner.STRIPES to ("Полосы" to "Строки въезжают навстречу: одни слева, другие справа."),
        )

        /** A picture to show each manner on. */
        val MANNER_PICS = mapOf(Manner.NEON to (Pic.HUG to 1), Manner.SHADOW to (Pic.CROWN to 0), Manner.GLOW to (Pic.STAR to 0), Manner.IRIS to (Pic.CAT to 0),
            Manner.RISE to (Pic.GHOST to 1), Manner.DOTS to (Pic.HEART to 0), Manner.HALVES to (Pic.KISS to 1), Manner.STRIPES to (Pic.SKULL to 0))

        val LOOKS_RU = mapOf(
            Pic.SAY to listOf("Над и под словом два облачка говорят по очереди; большое — одно облачко спрашивает, второе отвечает сердечком.",
                "Над словом маленький рупор, от него бегут волны; большое — рупор кричит, из раструба расходятся волны звука.",
                "Под словом две банки на нитке, по ней туда-сюда бежит огонёк; большое — телефон из банок: слово бежит по нитке, обратно приходит сердечко.",
                "Над словом болтает попугайчик; большое — попугай на жёрдочке слушает, потом поднимает хохолок и болтает, крыло вздрагивает."),
            Pic.LIPS to listOf("Под словом помада проводит черту; большое — с помады слетает колпачок, она выкручивается из тюбика и блестит.",
                "Под словом растягивается улыбка; большое — губы расходятся в широкую улыбку, на зубе вспыхивает блик."),
            Pic.SUN to listOf("Над словом из-за горизонта поднимается солнце; большое — сонное солнце встаёт из моря, просыпается и улыбается, по воде дрожит дорожка.",
                "Над словом солнышко в тёмных очках; большое — на солнце падают тёмные очки, оно ухмыляется, по стёклам бежит блик.",
                "Над словом солнышко, мимо плывёт облако; большое — облако сползает с солнца, оно выглядывает, улыбается и подмигивает."),
            Pic.THINK to listOf("Над словом крутится шестерёнка; большое — две шестерёнки стоят, сцепляются и крутятся всё быстрее, летят искры.",
                "Над словом лампочка: тёмная, потом загорается; большое — лампочка тёмная, мигает два раза и загорается по-настоящему, крутятся лучи.",
                "Над словом знак вопроса покачивается и становится восклицательным; большое — большой «?» качается и превращается в «!», расходится кольцо света.",
                "Под словом раскрытая книжка, листается страница; большое — раскрытая книга, страницы перелистываются одна за другой."),
            Pic.HAND to listOf("Под словом две ладошки съезжаются и берутся за руки, над ними сердечко; большое — руки тянутся с боков, ладони встречаются и сцепляются, над ними бьётся сердце.",
                "Под словом хлопают две ладошки; большое — две ладони хлопают три раза, в месте хлопка разлетается воздух."),
            Pic.EAR to listOf("С двух сторон к слову дугами приходит звук; большое — ухо слушает, к нему дугами идёт звук, и оно вспыхивает, когда волна доходит.",
                "Под словом радиоприёмник, стрелка ищет волну; большое — старый приёмник: стрелка ищет станцию, находит, антенна шлёт волны, динамик пульсирует."),
            Pic.SKY to listOf("Над словом пролетает бумажный самолётик с пунктиром следа; большое — самолётик летит, покачиваясь на воздухе, за ним штрихи следа, мимо проносятся облака.",
                "Над словом качается воздушный змей на нитке; большое — змей поднимается, качается на ветру, хвост с бантиками извивается."),
            Pic.RADAR to listOf("Над словом скользит лупа, ищет; большое — лупа бродит по следам и находит спрятанное сердечко, оно загорается.",
                "Под словом в темноте шарит луч фонарика; большое — фонарик в темноте водит лучом, находит сердце, луч замирает, сердце светится."),
            Pic.FIRE to listOf("Искры летят снизу вверх мимо слова и мерцают; большое — живое пламя как в Glyph Flame, из языков вылетают искры.", "Под словом горят три свечи, над ним вьётся дымок; большое — чиркает спичка: вспышка, и разгорается дрожащий огонёк."),
            Pic.HEART to listOf("Сердечки по углам загораются крест-накрест; большое — стеклянное сердце наполняется и бьётся.", "Стрела Амура летит сквозь сердечко; большое — маленькие сердечки всплывают, покачиваясь.", "Над словом на ниточке качается шарик-сердце; большое — шарик-сердце всплывает на ниточке и покачивается.", "Два сердечка над словом съезжаются и встречаются с искрой; большое — два сердца съезжаются, прижимаются друг к другу и бьются по очереди.", "Под словом бежит кардиограмма, сердечко над словом бьётся в такт; большое — кардиограмма рисует контур сердца, оно наливается и бьётся.", "Стрела Амура влетает и застревает в тусклом сердечке над словом, оно загорается; большое — тусклое сердце ждёт, стрела пробивает его насквозь и дрожит, сердце вспыхивает и бьётся.", "Над словом сердце-замочек: ключ входит, поворачивается, дужка отскакивает, сердце загорается; большое — ключ въезжает в замочек-сердце, поворачивается, дужка выскакивает, сердце светится и бьётся.", "Под словом палец рисует сердечко на запотевшем стекле, стекают капли, сквозь рисунок пробивается свет; большое — палец выводит сердце на запотевшем стекле, бегут капли, туман тает пятнами, контур светится.", "Две половинки-пазла сердечка над словом съезжаются и защёлкиваются с искрой; большое — половинки с выступом и пазом въезжают с боков, шов вспыхивает, сердце целое и бьётся.", "Сердечко над словом загружается по столбикам, под словом полоска, на 100 % вспышка; большое — сердце заполняется слева направо с заминками, внизу полоска загрузки, на 100 % вспышка, волна и стук.", "Под словом из земли проклёвывается росток и раскрывается сердечком; большое — росток тянется вверх, разворачивает два листа, бутон набухает и раскрывается сердцем, оно бьётся.", "Под словом ладошки держат сердечко, оно мерцает; большое — ладони поднимаются снизу, искра между ними вырастает в сердце, оно светится, от него расходятся круги света.", "Над словом взлетает ракета и рассыпается сердцем из искр; большое — ракета взлетает, хлопок, искры разлетаются сердцем, мерцают, оседают и гаснут.", "Над словом всплывают сердечки-пузыри и лопаются; большое — пузыри-сердечки с бликом всплывают, покачиваясь, большой лопается брызгами, за ним маленький.", "Под словом конверт: мигает печать, клапан открывается, разлетаются сердечки; большое — конверт с печатью-сердцем, клапан откидывается, из конверта поднимается сердце и бьётся."),
            Pic.NOTE to listOf("Нота качается над словом, под ним прыгает эквалайзер; большое — пластинка крутится, опускается игла.", "Ноты бегут по нотному стану; большое — ноты бегут по нотному стану.", "Под словом кассета, крутятся катушки; большое — кассета, катушки крутятся, из неё вылетают ноты."),
            Pic.MOON to listOf("Звёзды мерцают, одна падает; большое — полная луна с кратерами, перед ней проплывает облако.", "Сон: над словом всплывают z; большое — месяц спит, закрыв глаз, от него всплывают z.", "Над словом в темноте моргают совиные глаза; большое — сова на ветке озирается и моргает.", "Под словом овечки по одной прыгают через забор; большое — считаем овец: овечка перепрыгивает забор, за ней следующая."),
            Pic.EYES to listOf("Большой глаз смотрит влево-вправо и моргает; большое — огромный глаз оглядывается и моргает.", "Вокруг слова открываются и закрываются глаза; большое — опускаются тёмные очки, под ними ухмылка, по стёклам пробегает блик.", "Над словом бинокль поворачивается влево-вправо; большое — бинокль осматривается, по стёклам бежит блик.", "Из-под слова выглядывают глаза и озираются; большое — рожица выглядывает из-за забора, держится пальцами, озирается и моргает."),
            Pic.SMILE to listOf("Смайлики качаются над и под словом; большое — хохочет до слёз так близко, что видны только зажмуренные глаза и рот до ушей.", "«ХА» по очереди над и под словом; большое — влюблённый, вместо глаз бьются сердечки."),
            Pic.WISH to listOf("Из одуванчика под словом вверх летят пушинки; большое — одуванчик, порыв ветра уносит пушинки по одной.",
                "Над словом волшебная палочка, звезда мерцает, под словом сыплются искры; большое — взмах палочкой, звезда вспыхивает, разлетаются искры.", "Над словом крутится монетка, под словом расходятся круги; большое — монетку бросают в воду, всплеск, круги, загаданное мерцает.", "Под словом горит свечка, иногда её задувают; большое — свечку на кексе задувают, вьётся дымок."),
            Pic.CLOCK to listOf("Под словом песочные часы, песок пересыпается; большое — песочные часы, песок бежит струйкой и насыпается горкой.",
                "Под словом отрывной календарь, листки улетают; большое — отрывной календарь, листки один за другим загибаются вверх: 13, 14, 15 — дни идут.", "Под словом качается маятник; большое — карманные часы качаются на цепочке, стрелка тикает."),
            Pic.ALONE to listOf("Под словом качаются пустые качели; большое — пустые качели раскачиваются, мимо падает листок.",
                "Под словом ряд тёмных окон, горит одно; большое — ночной дом, светится одно окно, в нём появляется человек.", "Под словом на волнах покачивается лодочка; большое — одна лодка на ночной воде, в ней человек, луна и лунная дорожка."),
            Pic.RAIN to listOf("Над словом зонт, с краёв капает; большое — зонт раскрывается, капли отскакивают от него, с краёв течёт.",
                "По бокам слова по стеклу сползают капли; большое — окно ночью, капли сползают по стеклу и оставляют дорожки.", "Под словом в лужу падают капли, расходятся круги; большое — по луже плывёт бумажный кораблик, капли расходятся кругами."),
            Pic.SNOW to listOf("Над словом сосульки, с самой длинной капает; большое — на краю крыши растут сосульки, с самой длинной срывается капля.",
                "Под словом снежный шар, внутри кружат снежинки; большое — снежный шар встряхивают, снег кружится и оседает вокруг домика."),
        )

        /** The groove, its five ways: a name and what it does. */
        val GROOVE_RU = listOf(
            "эквалайзер" to "Слово без своей картинки и фокуса: под ним на каждую долю прыгает эквалайзер, над ним его отблеск.",
            "край вспыхивает" to "Край круга вспыхивает на каждую долю, на первой из четырёх ярче. Так же у слова в две строки.",
            "искры" to "На каждую долю от слова вверх и вниз разлетаются искры.",
            "бегущие огни" to "Два огонька бегут по краю: круг за четыре доли.",
            "черта бьётся" to "Слово стоит, под ним на долю сжимается черта.",
        )
    }
}
