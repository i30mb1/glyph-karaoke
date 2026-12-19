package n7.glyphkaraoke.game

/*
 * The big revision of the looks (15.12.2026, the owner: "go over them all, make very many variants, and different ones"): counted on
 * the owner's 291 songs, the more songs a picture is in, the more looks it has. They are kept in packs by theme: a look is one
 * entry here instead of a line in five `when`s.
 */

/**
 * Look [pv] of [pic] (from 1; from 0 when all its looks are in the packs). [small] draws round the word (rows 0-7 and 17-24, over and over for as long as the word lasts), [big]
 * the picture after the line (up to 1.7 s, a little story). [hints]: the words in a line that ask for this look, as in
 * [LookDeal.HINTS] ("ключ*": starts so), separated by spaces.
 */
internal class Look(val pic: Pic, val pv: Int, val hints: String = "", val small: (Buf, Double) -> Unit, val big: (Buf, Double) -> Unit)

internal val PACKED: Map<Pair<Pic, Int>, Look> =
    (LOVE_LOOKS + PEOPLE_LOOKS + NATURE_LOOKS + STAR_LOOKS + THING_LOOKS + PLAY_LOOKS +
        FIRE_TREE_LOOKS + FRIEND_PAIN_LOOKS + ROAD_MONEY_LOOKS + WORLD_DANCE_LOOKS +
        NAME_ROOM_LOOKS + FLOWER_SEA_LOOKS + LIPS_KISS_LOOKS + GHOST_MOM_LOOKS + CITY_RING_LOOKS +
        LIFE_AGAIN_LOOKS + BEST_STRONG_LOOKS + TOGETHER_BYE_LOOKS + LIE_FEAR_LOOKS + TRUTH_LOOKS + BEAUTY_WATER_LOOKS +
        PARTY_GAME_LOOKS + GIRL_BOY_LOOKS + CAT_COFFEE_LOOKS + SKY_CAMERA_LOOKS + CHORUS_LOOKS).associateBy { it.pic to it.pv }

/** The hints of the packs, per picture, as [LookDeal.HINTS] has them. */
internal val PACK_HINTS: Map<Pic, List<Pair<Int, List<String>>>> =
    PACKED.values.filter { it.hints.isNotBlank() }.groupBy { it.pic }.mapValues { (_, l) -> l.map { it.pv to it.hints.trim().split(Regex("\\s+")) } }
