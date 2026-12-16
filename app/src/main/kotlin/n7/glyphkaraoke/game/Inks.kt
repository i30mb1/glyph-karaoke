package n7.glyphkaraoke.game

/**
 * The colours of the pictures (owner, 15.12.2026: "цветной режим"): the widgets and the matrix on the phone's screen can show
 * them, the LEDs on the back are white. Colour never touches brightness: a cell is as bright as it was drawn, the ink only says
 * of what colour ([Buf.pen]). So the inks here are light and full: a dark ink would put out the small details. Words are white.
 */
internal object Ink {
    const val WHITE = 0xFFFFFF
    const val RED = 0xFF4538
    const val ROSE = 0xFF6F91
    const val PINK = 0xFF8FCB
    const val MAGENTA = 0xFF5FD2
    const val ORANGE = 0xFF8A2B
    const val AMBER = 0xFFB52E
    const val YELLOW = 0xFFDC45
    const val CREAM = 0xFFE9B8
    const val LIME = 0xB4EC4A
    const val GREEN = 0x52D869
    const val MINT = 0x5FE8C0
    const val CYAN = 0x55DCFF
    const val SKY = 0x86C5FF
    const val BLUE = 0x5A97FF
    const val INDIGO = 0x8A8CFF
    const val VIOLET = 0xB886FF
    const val SKIN = 0xFFC79A
    const val BROWN = 0xD08A50
    const val SILVER = 0xCBD6E6
    const val ICE = 0xC4ECFF

    /** The colours of the rainbow from its outer band in, for things of many colours (confetti, fireworks, lamps). */
    val RAINBOW = intArrayOf(RED, ORANGE, YELLOW, GREEN, CYAN, BLUE, VIOLET)

    /** One of the [RAINBOW], the same for the same [n]. */
    fun any(n: Int): Int = RAINBOW[Math.floorMod(n, RAINBOW.size)]

    /** [p] with light [pw] and [q] with light [qw] on one cell: the colour between, nearer the brighter. */
    fun mix(p: Int, pw: Float, q: Int, qw: Float): Int {
        if (p == q || qw <= 0f) return p
        if (pw <= 0f) return q
        val k = qw / (pw + qw)
        fun ch(s: Int): Int { val a = p shr s and 0xff; return (a + ((q shr s and 0xff) - a) * k + 0.5f).toInt() shl s }
        return ch(16) or ch(8) or ch(0)
    }

    /** The main colour of a picture: what is drawn with no ink of its own. */
    fun of(pic: Pic, look: Int = 0): Int = when (pic) {
        Pic.HEART, Pic.BROKEN, Pic.BLOOD, Pic.KISS, Pic.LIPS, Pic.FEEL, Pic.HUG -> RED
        Pic.MISS, Pic.BABY, Pic.MOM -> ROSE
        Pic.GIRL, Pic.FLOWER -> PINK
        Pic.STAR, Pic.SUN, Pic.BOLT, Pic.LIGHT, Pic.CROWN, Pic.SMILE, Pic.DISCO -> YELLOW
        Pic.MONEY -> GREEN
        Pic.MOON -> if (look == 3) BROWN else CREAM
        Pic.FIRE, Pic.BOOM, Pic.AUTUMN -> ORANGE
        Pic.DEVIL, Pic.GIFT, Pic.CAR -> RED
        Pic.BELIEVE, Pic.ROOM, Pic.WINDOW, Pic.HOME, Pic.CITY -> AMBER
        Pic.RAIN, Pic.SORRY, Pic.SAD, Pic.SEA -> BLUE
        Pic.SNOW, Pic.ANGEL, Pic.GHOST -> ICE
        Pic.SKY, Pic.PLANE, Pic.EYES -> SKY
        Pic.GEM, Pic.INF, Pic.PHONE -> CYAN
        Pic.ALONE -> INDIGO
        Pic.WISH, Pic.NOTE, Pic.VOICE, Pic.PEOPLE -> if (pic == Pic.WISH) YELLOW else VIOLET
        Pic.SKULL, Pic.CLOCK, Pic.CAMERA, Pic.MOVIE, Pic.SMOKE, Pic.DICE -> SILVER
        Pic.ROCKET -> SILVER
        Pic.GLOBE -> BLUE
        Pic.TREE, Pic.CODE, Pic.RADAR -> GREEN
        Pic.GAME -> LIME
        Pic.CAT -> ORANGE
        Pic.DOG, Pic.COFFEE -> BROWN
        Pic.BFLY, Pic.RAINBOW -> MAGENTA
        Pic.GLASS -> ROSE
        Pic.MAIL, Pic.NAME, Pic.PAST -> CREAM
        Pic.THINK -> if (look == 1) SILVER else if (look == 4) CREAM else YELLOW
        Pic.HAND, Pic.EAR, Pic.BOY, Pic.WOUND, Pic.STEPS -> SKIN
        Pic.FRIEND -> MINT
        Pic.RING -> AMBER
        Pic.LIFE, Pic.WEAR -> GREEN
        Pic.AGAIN, Pic.WAIT -> SKY
        Pic.BEST, Pic.WHY, Pic.CRAZY -> YELLOW
        Pic.GO, Pic.BYE -> AMBER
        Pic.TOGETHER -> MINT
        Pic.LIE -> SKIN
        Pic.TRUTH -> CREAM
        Pic.STRONG, Pic.STOP -> RED
        Pic.BEAUTY -> PINK
        Pic.WATER -> CYAN
        Pic.FEAR -> VIOLET
        Pic.SAY -> when (look) { 2 -> RED; 3 -> SILVER; 4 -> GREEN; else -> SKY }
    }

    /** The main colour of a pause animation. */
    fun of(kind: Inter, look: Int = 0): Int = when (kind) {
        Inter.RIPPLE -> if (look == 2) VIOLET else CYAN
        Inter.VINYL -> VIOLET
        Inter.EQ -> if (look == 1) RED else GREEN
        Inter.WARP -> SKY
        Inter.COMET -> if (look == 1) CREAM else YELLOW
        Inter.FIREWORKS -> MAGENTA
        Inter.SPIRAL, Inter.KALEIDO -> VIOLET
        Inter.ECG -> RED
        Inter.RAIN -> if (look == 1) ICE else BLUE
        Inter.CUBE -> CYAN
        Inter.WAVE -> if (look == 2) LIME else if (look == 1) AMBER else BLUE
        Inter.TENNIS -> LIME
        Inter.GLOBE -> BLUE
        Inter.RADAR, Inter.MATRIX, Inter.SNAKE -> GREEN
        Inter.DNA -> MINT
        Inter.LAVA -> ORANGE
        Inter.CRADLE, Inter.MIC -> SILVER
        Inter.TUNNEL, Inter.TRAIN -> AMBER
        Inter.UFO -> MINT
        Inter.FLAME, Inter.CAT -> ORANGE
        Inter.BIRDS -> SKY
        Inter.WHALE -> BLUE
        Inter.ROCKET -> SILVER
        Inter.LIGHTHOUSE -> YELLOW
        Inter.JELLYFISH -> MAGENTA
        Inter.WHEEL -> PINK
        Inter.JAR -> LIME
        Inter.BAND, Inter.CROWD -> VIOLET
        Inter.DJ, Inter.KARAOKE -> MAGENTA
        Inter.PET -> SKIN
        Inter.CHOIR -> ORANGE
    }

    /** The main colour of the end of a song. */
    fun of(kind: Finale): Int = when (kind) {
        Finale.HEART, Finale.CURTAIN -> RED
        Finale.SALUTE -> MAGENTA
        Finale.STAR -> YELLOW
        Finale.RECORD -> VIOLET
    }
}
