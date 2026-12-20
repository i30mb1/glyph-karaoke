package n7.glyphkaraoke.tools

import n7.glyphkaraoke.game.*
import n7.glyphkaraoke.tools.AtlasExport.Clip

internal fun showClips(words: Map<Pic, String>, step: Long): List<Clip> = buildList {
    fun frames(len: Long, render: (Buf, Double) -> Unit) =
        (0L until len step step).map { time -> Buf().also { render(it, time.toDouble()) }.a }
    val labels = words + mapOf(Pic.RAIN to "Дождь", Pic.HEART to "Любовь", Pic.CAT to "Кот",
        Pic.MOON to "Ночь", Pic.FLOWER to "Цветок", Pic.CAR to "Машина", Pic.SMILE to "Улыбка",
        Pic.HOME to "Дом", Pic.PHONE to "Телефон", Pic.BOLT to "Молния")
    for ((pic, sample) in chapterNames) {
        val (word, story) = sample
        val demo = ChorusDemo(word, ShowOptions())
        add(Clip("show_story_$pic", "show", labels.getValue(pic), story,
            (0L until ChorusDemo.LENGTH step step).map(demo::frame)))
    }
    for (pair in PAIR_SCENES) {
        val title = labels.getValue(pair.subject) + " + " + labels.getValue(pair.effect)
        check(showSong(listOf(title.replace(" + ", " "))).fx.firstOrNull()?.cue?.pair == pair) { title }
        add(Clip("show_${pair.id}", "pairs", title, "Оба слова звучат в одной строке. Порядок может быть любым.",
            frames(1700) { b, t -> pair.draw(b, t, 1700.0) }))
    }
    val letters = Buf().also { Font.draw(it, "GO", 7, 9, 1.0) }
    val target = Buf().also { PicTime.big(Pic.HEART, it, 550.0, 1700.0, 0) }
    val moves = listOf("Вихрь", "Занавес", "Волна", "Дождь", "Орбита", "Сжатие", "Складка", "Фонтан", "Сканер", "Звёздная пыль")
    for (kind in Bridge.entries) {
        add(Clip("show_bridge_$kind", "moves", moves[kind.ordinal], "Превращение букв в рисунок. Здесь переход замедлен.",
            frames(1500) { b, t -> kind.draw(b, letters, target, (t - 200) / 950) }))
    }
    val guests = listOf("Кот", "Сова", "Лис", "Заяц", "Робот")
    for (kind in CompanionKind.entries) {
        add(Clip("show_guest_$kind", "guests", guests[kind.ordinal], "Спутник танцует в проигрышах и выглядывает рядом со словами.",
            frames(3000) { b, t -> kind.perform(b, t, 3000.0, BeatNow(t / 500, 500.0)) }))
    }
    val secrets = listOf("Комета", "Корона", "Сатурн", "Бабочка", "Конфетти")
    for (kind in Secret.entries) {
        add(Clip("show_secret_$kind", "secrets", secrets[kind.ordinal], "Редкая анимация поверх сцены. Найденные эффекты можно повторить в коллекции.",
            frames(1700) { b, t -> kind.draw(b, t / 1700) }))
    }
    val encore = showSong(List(4) { "Кофе" })
    add(Clip("show_encore", "show", "Четвёртый припев", "После трёх глав на четвёртом повторе появляется секрет.",
        (0L until 12000L step step).map { encore.frameAt((it / 3000 * 12000 + it % 3000).toDouble()) }))
    val party = showSong(listOf("Любовь огонь", "Кот песня"), ShowOptions(party = true))
    add(Clip("show_party", "guests", "Вечеринка", "В паузах включаются огни и танцевальные сцены.",
        (0L until 7500L step step).map { party.frameAt(it.toDouble(), BeatNow(it / 400.0, 400.0)) }))
}
