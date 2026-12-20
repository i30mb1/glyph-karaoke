package n7.glyphkaraoke.game

/** A null show in SongOptions keeps the original song builder and renderer. */
data class ShowOptions(
    val companion: CompanionKind? = null,
    val party: Boolean = false,
    val aliases: Map<String, Pic> = emptyMap(),
)

enum class CompanionKind { CAT, OWL, FOX, BUNNY, ROBOT }

internal object ShowWords {
    private val extra = buildMap {
        fun words(pic: Pic, text: String) = text.split(' ').forEach { put(key(it), pic) }
        words(Pic.HEART, "amor corazón amour coeur cœur amore cuore liebe herz кохаю кохання серце 사랑 사랑해 사랑해요")
        words(Pic.MOON, "luna lune mond noche nuit nacht ніч місяць 달")
        words(Pic.STAR, "estrella estrellas étoile étoilés stella stern зірка зорі 별")
        words(Pic.SUN, "sol soleil sole sonne сонце 태양")
        words(Pic.SEA, "mar océano mer mare meer океан море 바다")
        words(Pic.RAIN, "lluvia pluie pioggia regen дощ")
        words(Pic.NOTE, "canción música chanson musique musica lied пісня музика 노래")
        words(Pic.CAT, "gato gata chaton gatto katze кіт кішка 고양이")
        words(Pic.FLOWER, "flor flores fleur fiore blume квітка 꽃")
        words(Pic.HOME, "casa maison haus дім 집")
        words(Pic.SKY, "cielo ciel himmel 하늘")
        words(Pic.FIRE, "fuego feu fuoco feuer вогонь 불")
    }
    fun key(word: String) = LookDeal.norm(Fold.fold(word.trim()))
    const val LIMIT = 32
    fun alias(word: String): String? = word.trim().takeIf { it.length in 1..32 && it.all(Char::isLetter) }
        ?.let(::key)?.takeIf { it.length in 1..32 }

    fun decode(entries: Set<String>): Map<String, Pic> = buildMap {
        for (entry in entries) {
            val word = alias(entry.substringBefore('|', "")) ?: continue
            val pic = Pic.entries.firstOrNull { it.name == entry.substringAfter('|') } ?: continue
            put(word, pic)
            if (size == LIMIT) break
        }
    }

    fun picture(raw: String, original: Pic?, aliases: Map<String, Pic>): Pic? {
        // Fast syllables may have been joined for display. Never join them into a new dictionary key.
        val keys = raw.split(' ').map(LookDeal::norm)
        return keys.firstNotNullOfOrNull { aliases[it] } ?: original ?: keys.firstNotNullOfOrNull { extra[it] }
    }
}

/** The first two chapters use existing illustrations. Each of the 20 conclusions is drawn in StoryEndings.
 * The third look supplies the decoration around the word. The fourth is a bonus chapter. */
internal data class Plot(val pic: Pic, val first: Int, val middle: Int, val end: Int, val encore: Int) {
    fun chapters(count: Int) = when (count) {
        1 -> listOf(end)
        2 -> listOf(first, end)
        3 -> listOf(first, middle, end)
        else -> listOf(first, middle, end, encore)
    }
}

internal val NEW_PLOTS = listOf(
    Plot(Pic.SUN, 4, 1, 0, 2),       // the rooster, sunrise, a sundial
    Plot(Pic.FLOWER, 4, 5, 0, 7),    // blossom, bee, honey
    Plot(Pic.CAR, 2, 4, 9, 7),       // speed, race, trophy
    Plot(Pic.HOME, 1, 3, 0, 8),      // unlock, fireplace, slippers
    Plot(Pic.TREE, 5, 1, 0, 2),      // tree, ornaments, star
    Plot(Pic.SNOW, 6, 4, 3, 9),      // frost, mitten, snow angel
    Plot(Pic.SKY, 3, 5, 0, 4),       // balloon, parachute, landing
    Plot(Pic.COFFEE, 5, 2, 3, 0),    // grind, brew, latte art
    Plot(Pic.DOG, 3, 5, 1, 2),       // doghouse, digging, bone
    Plot(Pic.MAIL, 3, 4, 0, 1),      // seal, pigeon, message
    Plot(Pic.PHONE, 3, 1, 2, 5),     // phone box, call, conversation
    Plot(Pic.CLOCK, 8, 1, 0, 5),     // stopwatch, hourglass, time runs out
    Plot(Pic.GIFT, 4, 1, 0, 2),      // candles, confetti, cake
    Plot(Pic.CAMERA, 1, 4, 0, 2),    // focus, aperture, print
    Plot(Pic.PLANE, 1, 4, 5, 2),     // takeoff, roll, runway
    Plot(Pic.ROCKET, 0, 2, 4, 5),    // launch, signal, first contact
    Plot(Pic.SMILE, 7, 3, 2, 1),     // emoticon, wink, blush
    Plot(Pic.LIGHT, 2, 5, 1, 3),     // switch, garland, marquee
    Plot(Pic.RAINBOW, 3, 1, 0, 5),   // pencils, palette, painted landscape
    Plot(Pic.AUTUMN, 5, 3, 0, 1),    // migrating geese, raking, a new shoot
).associateBy { it.pic }

internal val EXTENDED_PLOTS = NEW_PLOTS + CHORUS_LOOKS.groupBy { it.pic }.mapValues { (p, looks) ->
    Plot(p, looks[0].pv, looks[1].pv, looks[2].pv, 0)
} + listOf(Plot(Pic.STAR, 2, 1, 6, 7), Plot(Pic.HEART, 6, 4, 13, 15)).associateBy { it.pic }

/** Recognise concepts in either order. The subject supplies the silhouette, the second picture its surroundings. */
internal data class PairScene(val subject: Pic, val look: Int, val effect: Pic) {
    val id get() = "pair_${subject.name}_${effect.name}"
}

internal val PAIR_SCENES = buildList {
    fun withEffect(effect: Pic, vararg subjects: Pair<Pic, Int>) =
        subjects.forEach { (pic, look) -> add(PairScene(pic, look, effect)) }
    withEffect(Pic.RAIN, Pic.MOON to 1, Pic.CITY to 4, Pic.CAR to 1, Pic.HOME to 0)
    withEffect(Pic.SNOW, Pic.TREE to 0, Pic.HOME to 9, Pic.CITY to 3, Pic.DOG to 3)
    withEffect(Pic.FIRE, Pic.HEART to 0, Pic.ROCKET to 0, Pic.CROWN to 0, Pic.NOTE to 5)
    withEffect(Pic.STAR, Pic.SKY to 3, Pic.SEA to 0, Pic.CAT to 1, Pic.PLANE to 3)
    withEffect(Pic.HEART, Pic.MAIL to 0, Pic.COFFEE to 0, Pic.CAT to 0, Pic.GIFT to 0)
    withEffect(Pic.NOTE, Pic.CAT to 0, Pic.DOG to 0, Pic.CITY to 8, Pic.PHONE to 1)
    withEffect(Pic.MOON, Pic.SEA to 0, Pic.HOME to 4, Pic.CITY to 8, Pic.SKY to 8)
    withEffect(Pic.BOLT, Pic.CAR to 1, Pic.SEA to 0, Pic.CITY to 4, Pic.SKY to 6)
    withEffect(Pic.SUN, Pic.SEA to 0, Pic.SKY to 2, Pic.DOG to 4, Pic.COFFEE to 2)
    withEffect(Pic.FLOWER, Pic.CAT to 0, Pic.HEART to 0, Pic.HOME to 0, Pic.GIFT to 0)
}

private val bySubjects = PAIR_SCENES.flatMap { listOf((it.subject to it.effect) to it, (it.effect to it.subject) to it) }.toMap()

internal fun pairScene(items: List<Item>): PairScene? {
    var last: Pic? = null
    for (item in items.asReversed()) {
        val pic = item.pic ?: continue
        if (last == null) last = pic
        else bySubjects[last to pic]?.let { return it }
    }
    return null
}
