package n7.glyphkaraoke.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every look of every picture draws something of its own, small and big. */
class LookPacksTest {
    private fun frames(draw: (Buf, Double) -> Unit): List<List<Float>> = (0 until 1700 step 100).map { t -> Buf().also { draw(it, t.toDouble()) }.a.toList() }

    @Test
    fun `packs go on from the looks there were`() {
        assertTrue("LookDeal keeps at most ${LookDeal.MAX} looks of a picture", PIC_LOOKS.values.all { it <= LookDeal.MAX })
        assertEquals("a look is in two packs", LOVE_LOOKS.size + PEOPLE_LOOKS.size + NATURE_LOOKS.size + STAR_LOOKS.size + THING_LOOKS.size + PLAY_LOOKS.size +
            FIRE_TREE_LOOKS.size + FRIEND_PAIN_LOOKS.size + ROAD_MONEY_LOOKS.size + WORLD_DANCE_LOOKS.size +
            NAME_ROOM_LOOKS.size + FLOWER_SEA_LOOKS.size + LIPS_KISS_LOOKS.size + GHOST_MOM_LOOKS.size + CITY_RING_LOOKS.size +
            LIFE_AGAIN_LOOKS.size + BEST_STRONG_LOOKS.size + TOGETHER_BYE_LOOKS.size + LIE_FEAR_LOOKS.size + TRUTH_LOOKS.size + BEAUTY_WATER_LOOKS.size +
            PARTY_GAME_LOOKS.size + GIRL_BOY_LOOKS.size + CAT_COFFEE_LOOKS.size + SKY_CAMERA_LOOKS.size + CHORUS_LOOKS.size, PACKED.size)
        for ((p, n) in PIC_LOOKS) for (v in 1 until n) assertTrue("$p has no look $v", p == Pic.FIRE || (p to v) in OWN_LOOKS)
    }

    @Test
    fun `looks are lit and differ`() {
        val bad = mutableListOf<String>()
        for (p in Pic.entries) {
            val n = PIC_LOOKS[p] ?: 1
            if (n == 1) continue
            val big = (0 until n).map { v -> frames { b, t -> pict(p, b, t, 1700.0, v) } }
            val small = (0 until n).map { v -> frames { b, t -> deco(p, b, t, v) } }
            for (v in 1 until n) {
                // half of the frames or more: a picture that comes late or leaves early is a dark matrix in a short pause
                if (big[v].count { f -> f.count { it > 0.05f } >= 12 } < 14) bad += "$p$v big is mostly dark"
                if (small[v].count { f -> f.any { it > 0.05f } } < 12) bad += "$p$v small is mostly dark"
                if (big.indexOf(big[v]) != v) bad += "$p$v big is the same as another"
                if (small.indexOf(small[v]) != v) bad += "$p$v small is the same as another"
            }
        }
        assertTrue(bad.joinToString("\n"), bad.isEmpty())
    }
}
