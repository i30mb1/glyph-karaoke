package n7.glyphkaraoke.lyrics

import n7.glyphkaraoke.game.LyricLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Made-up lines only: no real lyrics in the repo. */
class CjkTest {

    private fun line(s: Long, text: String, words: List<Pair<String, Long>>? = null) = LyricLine(s, s + 2000, text, words)

    @Test fun `chinese characters are read a syllable a word, punctuation goes, the marks stay`() {
        assertEquals(listOf("wo", "ai", "ni", "shi", "jie!"), Cjk.pinyinWords("我爱你，世界！"))
        assertEquals(listOf("ni", "hao", "OK", "ma?"), Cjk.pinyinWords("你好 OK 吗？"))
        // traditional characters too, and the readings songs sing: 长 cháng, 得 de
        assertEquals(listOf("ai", "chang", "ji", "de"), Cjk.pinyinWords("愛長記得"))
    }

    @Test fun `a timed chinese word shares its time out to its syllables`() {
        val l = Cjk.pinyinLine(LyricLine(1000, 2200, "我爱 你", listOf("我爱" to 1000L, "你" to 1600L)))
        assertEquals(listOf("wo" to 1000L, "ai" to 1300L, "ni" to 1600L), l.words)
        assertEquals("wo ai ni", l.text)
        val untimed = Cjk.pinyinLine(line(0, "月亮 Moon"))
        assertEquals("yue liang Moon", untimed.text)
        assertNull(untimed.words)
    }

    @Test fun `only chinese songs are spelled in pinyin`() {
        val zh = Lyrics.Synced(listOf(line(0, "我爱你"), line(3000, "Oh yeah")), wordSync = false)
        assertEquals(listOf("wo ai ni", "Oh yeah"), (Cjk.latin(zh) as Lyrics.Synced).lines.map { it.text })
        val ja = Lyrics.Synced(listOf(line(0, "星が光る"), line(3000, "夜に")), wordSync = false)
        assertSame(ja, Cjk.latin(ja))
        assertTrue(Cjk.japanese(ja.lines))
        assertFalse(Cjk.chinese(ja.lines))
        val ru = Lyrics.Synced(listOf(line(0, "Звезда")), wordSync = false)
        assertSame(ru, Cjk.latin(ru))
    }

    @Test fun `romaji morae become words that end after a particle`() {
        assertEquals("hoshiga hikaru yoruni", Cjk.romaji("ho shi ga hi ka ru yo ru ni"))
        // n, a long vowel and a repeated vowel join the mora before
        assertEquals("kyou sanpo aa", Cjk.romaji("kyo u sa n po a a"))
        // never longer than 6 letters, 8 with its particle
        assertEquals("tsuki miyo kosaba kuraga", Cjk.romaji("tsu ki mi yo ko sa ba ku ra ga"))
        // an English word in the line is a word of its own; brackets go, a question stays
        assertEquals("baby kimiwa? doko", Cjk.romaji("Baby 「ki mi wa?」 do ko"))
    }

    @Test fun `romaji shared out to timed japanese tokens keeps the times`() {
        val tokens = listOf("星" to 1000L, "が" to 1400L, "光" to 1600L, "る" to 2000L, "夜" to 2300L, "に" to 2700L)
        assertEquals(listOf("hoshiga" to 1000L, "hikaru" to 1600L, "yoruni" to 2300L),
            Cjk.align(tokens, "ho shi ga hi ka ru yo ru ni".split(' ')))
        // っ goes with the kana after it, は may be read wa
        assertEquals(listOf("matte" to 1000L), Cjk.align(listOf("待" to 1000L, "っ" to 1200L, "て" to 1300L), listOf("ma", "tte")))
        assertEquals(listOf("kimiwa" to 0L), Cjk.align(listOf("君" to 0L, "は" to 500L), listOf("ki", "mi", "wa")))
        // when they do not add up: null, the line gets the romaji with its own time
        assertNull(Cjk.align(listOf("星" to 0L, "が" to 400L), listOf("ho", "shi")))
    }

    @Test fun `netease japanese with word times takes its romaji word by word`() {
        val yrc = """
            [1000,2000](1000,400,0)星(1400,200,0)が(1600,400,0)光(2000,300,0)る
            [4000,1500](4000,500,0)Hello (4500,500,0)world
            [6000,1500](6000,400,0)夜(6400,400,0)に
        """.trimIndent()
        val roma = "[00:01.100]ho shi ga hi ka ru\n[00:04.000]Hello world\n[00:06.120]yo ru ni"
        val l = MoreFormats.netease(null, yrc, null, roma)
        assertEquals(listOf("hoshiga" to 1000L, "hikaru" to 1600L), l[0].words)
        assertEquals(listOf("Hello" to 4000L, "world" to 4500L), l[1].words)
        assertEquals(listOf("yoruni" to 6000L), l[2].words)
    }

    @Test fun `netease japanese without word times takes the romaji line`() {
        val lrc = "[00:00.00]作词 : 誰か\n[00:01.00]星が光る\n[00:04.00]夜に\n[00:07.00]まだ知らない"
        val roma = "[00:01.00]ho shi ga hi ka ru\n[00:04.00]yo ru ni"
        val l = MoreFormats.netease(lrc, null, roma, null)
        assertEquals(listOf("hoshiga hikaru", "yoruni", "まだ知らない"), l.map { it.text })
        assertTrue(l.all { it.words == null })
        // without romaji the song stays as it was
        assertEquals("星が光る", MoreFormats.netease(lrc, null)[0].text)
    }

    @Test fun `netease chinese keeps a time for every character`() {
        val yrc = "[1000,1500](1000,300,0)我(1300,300,0)爱(1600,300,0)你\n[3000,1000](3000,500,0)月(3500,500,0)亮"
        val l = Cjk.latin(Lyrics.Synced(MoreFormats.netease(null, yrc), wordSync = true)) as Lyrics.Synced
        assertEquals(listOf("wo" to 1000L, "ai" to 1300L, "ni" to 1600L), l.lines[0].words)
        assertEquals("yue liang", l.lines[1].text)
    }

    @Test fun `a song with romaji everywhere is fully spelled`() {
        assertEquals(0.0, Cjk.unspelled(listOf(line(0, "hoshiga"), line(1, "yoruni"))), 0.0)
        assertEquals(0.5, Cjk.unspelled(listOf(line(0, "hoshiga"), line(1, "夜に"))), 0.0)
    }
}
