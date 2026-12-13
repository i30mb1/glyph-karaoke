package n7.glyphkaraoke.game

import java.text.Normalizer

/**
 * Other alphabets: everything becomes letters the font has. Latin letters lose their marks (é -> e), Cyrillic letters of
 * Kazakh, Serbian, Macedonian and Tajik are drawn with the nearest ones, Korean and Japanese kana are spelled in Latin
 * letters. Ukrainian and Belarusian letters stay: the font has them. Port of `fold` in the prototype, letter for letter.
 */
internal object Fold {
    /** Latin letters that have no plain twin under a mark, and the Cyrillic ones the font does not have. */
    private val MAP: Map<Char, String> = buildMap {
        put('ß', "ss"); put('ẞ', "SS"); put('Æ', "AE"); put('æ', "ae"); put('Œ', "OE"); put('œ', "oe"); put('Ø', "O"); put('ø', "o")
        put('Ł', "L"); put('ł', "l"); put('Đ', "D"); put('đ', "d"); put('Ð', "D"); put('ð', "d"); put('Þ', "TH"); put('þ', "th"); put('ı', "i")
        val cyr = mapOf(
            'Ә' to "А", 'Ғ' to "Г", 'Қ' to "К", 'Ң' to "Н", 'Ө' to "О", 'Ұ' to "У", 'Ү' to "У", 'Һ' to "Х", 'Ј' to "Й", 'Љ' to "ЛЬ",
            'Њ' to "НЬ", 'Ћ' to "Ч", 'Ђ' to "ДЖ", 'Џ' to "ДЖ", 'Ѓ' to "Г", 'Ќ' to "К", 'Ѕ' to "ДЗ", 'Ӣ' to "И", 'Ӯ' to "У", 'Ҳ' to "Х",
            'Ҷ' to "Ч", 'Ѐ' to "Е", 'Ѝ' to "И",
        )
        for ((k, v) in cyr) { put(k, v); put(k.lowercaseChar(), v.lowercase()) }
    }

    // Korean: every syllable block is first consonant + vowel + last consonant (Revised Romanization, without sound changes
    // across syllables other than the last consonant moving over to a vowel: 좋아해 -> joahae, 없어 -> eopseo)
    private val H_L = listOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
    private val H_V = listOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
    private val H_T = listOf("", "k", "k", "k", "n", "n", "n", "t", "l", "k", "m", "l", "l", "l", "p", "l", "m", "p", "p", "t", "t", "ng", "t", "t", "k", "t", "p", "t")
    private val H_LINK = listOf("", "g", "kk", "ks", "n", "nj", "n", "d", "r", "lg", "lm", "lb", "ls", "lt", "lp", "r", "m", "b", "ps", "s", "ss", "ng", "j", "ch", "k", "t", "p", "")

    private fun hangul(s: String): String {
        val out = StringBuilder()
        var ll = false
        for (i in s.indices) {
            val c = s[i].code - 0xAC00
            if (c !in 0..11171) { out.append(s[i]); ll = false; continue }
            val l = c / 588
            val v = c % 588 / 28
            val t = c % 28
            val n = if (i + 1 < s.length) s[i + 1].code - 0xAC00 else -1
            val nl = if (n in 0..11171) n / 588 else -1
            out.append(if (ll) "l" else H_L[l]).append(H_V[v]).append(if (nl == 11) H_LINK[t] else H_T[t])
            ll = t == 8 && nl == 5 // ㄹ + ㄹ is "ll"
        }
        return out.toString()
    }

    // Japanese kana (Hepburn); katakana is read as hiragana. Kanji cannot be read without a dictionary.
    private val KANA: Map<Char, String> = (
        "あa いi うu えe おo かka きki くku けke こko さsa しshi すsu せse そso たta ちchi つtsu てte とto なna にni ぬnu ねne のno " +
            "はha ひhi ふfu へhe ほho まma みmi むmu めme もmo やya ゆyu よyo らra りri るru れre ろro わwa をo んn " +
            "がga ぎgi ぐgu げge ごgo ざza じji ずzu ぜze ぞzo だda ぢji づzu でde どdo ばba びbi ぶbu べbe ぼbo ぱpa ぴpi ぷpu ぺpe ぽpo " +
            "ゔvu ゐi ゑe ゃya ゅyu ょyo ぁa ぃi ぅu ぇe ぉo ゎwa"
        ).split(' ').associate { it[0] to it.substring(1) }

    /** The character at [i] with katakana turned into hiragana; 0 past the end. */
    private fun hira(s: String, i: Int): Char {
        if (i >= s.length) return '\u0000'
        val c = s[i]
        return if (c.code in 0x30A1..0x30F6) (c.code - 0x60).toChar() else c
    }

    private fun kana(s: String): String {
        val out = StringBuilder()
        var dbl = false
        var i = 0
        while (i < s.length) {
            val c = hira(s, i)
            if (c == 'ー') { // a long vowel
                if (out.isNotEmpty() && out.last() in "aeiou") out.append(out.last())
                i++; continue
            }
            if (c == 'っ') { dbl = true; i++; continue }
            var r = KANA[c]
            if (r == null) { out.append(s[i]); dbl = false; i++; continue }
            val n = hira(s, i + 1)
            val y = "ゃゅょ".indexOf(n)
            val sv = "ぁぃぅぇぉ".indexOf(n)
            if (y >= 0 && r.length > 1 && r.endsWith('i')) { // きゃ kya, しゅ shu
                val stem = r.dropLast(1)
                r = stem + (if (stem == "sh" || stem == "ch" || stem == "j") "" else "y") + "auo"[y]
                i++
            } else if (sv >= 0) { // ファ fa, ティ ti, ウィ wi
                r = (if (r == "u") "w" else r.dropLast(1)) + "aiueo"[sv]
                i++
            }
            if (dbl && r[0] !in "aeiou") r = (if (r.startsWith("ch")) "t" else r.substring(0, 1)) + r // っ doubles the next consonant
            dbl = false
            out.append(r)
            i++
        }
        return out.toString()
    }

    private val PLAIN = Regex("[^\\u0000-\\u007F\\u0401\\u0410-\\u044F\\u0451]")
    private val HAN = Regex("[\\u3400-\\u9FFF\\uF900-\\uFAFF々〆]")
    private val MARKS = Regex("[\\u0300-\\u036F]")
    private val LATIN = Regex("^[A-Za-z]+$")

    /** What the font can show of a text in any alphabet. Russian and English come through untouched. */
    fun fold(raw: String): String {
        var s = Normalizer.normalize(raw, Normalizer.Form.NFC)
        if (!PLAIN.containsMatchIn(s)) return s
        // a word with Chinese characters cannot be read out: it is left out whole
        s = kana(hangul(s.split(' ').joinToString(" ") { w -> if (HAN.containsMatchIn(w)) "" else w }))
        val out = StringBuilder()
        for (c in s) {
            val m = MAP[c]
            if (m != null) out.append(m)
            else if (c in 'À'..'ɏ' || c in 'Ḁ'..'ỿ') {
                val b = MARKS.replace(Normalizer.normalize(c.toString(), Normalizer.Form.NFD), "")
                if (LATIN.matches(b)) out.append(b)
            } else out.append(c)
        }
        return out.toString()
    }
}
