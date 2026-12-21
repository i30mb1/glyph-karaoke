package n7.glyphkaraoke.tools

import n7.glyphkaraoke.game.*

internal val chapterNames = mapOf(
    Pic.SUN to ("Солнце" to "Петух будит солнце. Тень на солнечных часах отсчитывает день."),
    Pic.FLOWER to ("Цветок" to "Тюльпан раскрывается, прилетает пчела, мёд капает в банку."),
    Pic.CAR to ("Едем" to "Стрелка спидометра, обгон и победный кубок."),
    Pic.HOME to ("Дому" to "Ключ открывает дверь. У камина уже ждут тёплые тапочки."),
    Pic.TREE to ("Ёлка" to "Ёлку привозят, украшают игрушками и ставят звезду на макушку."),
    Pic.SNOW to ("Снег" to "Мороз, варежка и снежный ангел, который машет крыльями."),
    Pic.SKY to ("Небо" to "С воздушного шара на парашюте прямо на поляну."),
    Pic.COFFEE to ("Кофе" to "Кофемолка, кофеварка, молочное сердце на пенке."),
    Pic.DOG to ("Собака" to "Пёс выходит из будки, роет яму и находит косточку."),
    Pic.MAIL to ("Письмо" to "Печать, почтовый голубь и записка из конверта."),
    Pic.PHONE to ("Звони" to "Будка, звонок, две реплики в ответ."),
    Pic.CLOCK to ("Время" to "Секундомер запущен. Песок сыплется до последней секунды."),
    Pic.GIFT to ("Подарок" to "День рождения, хлопушка и торт с гаснущими свечками."),
    Pic.CAMERA to ("Фото" to "Фокус, диафрагма и проявляющийся снимок."),
    Pic.PLANE to ("Самолёт" to "Взлёт, бочка и посадка между огнями полосы."),
    Pic.ROCKET to ("Космос" to "Запуск, первый сигнал и встреча с летающей тарелкой."),
    Pic.SMILE to ("Улыбка" to "Смайлик подмигивает и заливается румянцем."),
    Pic.LIGHT to ("Свет" to "Щелчок выключателя, гирлянда и вывеска с бегущими огнями."),
    Pic.RAINBOW to ("Радуга" to "Карандаши и палитра оживают. Кисть ведёт по небу радугу."),
    Pic.AUTUMN to ("Осень" to "Улетают гуси. Под опавшей листвой прорастает побег."),
)

internal fun showSong(
    words: List<String>, show: ShowOptions? = ShowOptions(), shown: Map<Pic, Int> = emptyMap(),
    title: String = "", interval: Long = 12000L, end: Long = interval * words.size,
): Song {
    val lines = words.mapIndexed { i, text ->
        val s = i * interval
        LyricLine(s, s + 1300, text, text.split(' ').mapIndexed { j, w -> w to s + 600 * j })
    }
    return Song.build(SongSource(title, "", end, lines), SongOptions(noTitle = true, scenes = true, show = show, shown = shown))
}
