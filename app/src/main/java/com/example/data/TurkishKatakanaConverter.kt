package com.example.data

import java.util.Locale

/**
 * Syllable-based Turkish -> Katakana (+ Romaji) transliterator for preserving proper nouns
 * (names, cities, brands, and unknown words) in offline Turkish -> Japanese translation.
 */
object TurkishKatakanaConverter {

    private val trLocale = Locale("tr", "TR")

    data class KatakanaResult(
        val katakana: String,
        val romaji: String
    )

    // High-accuracy overrides for common Turkish personal names, cities, and countries
    private val knownOverrides: Map<String, KatakanaResult> = mapOf(
        "ahmet" to KatakanaResult("アフメット", "Afumetto"),
        "mehmet" to KatakanaResult("メフメット", "Mefumetto"),
        "ali" to KatakanaResult("アリ", "Ari"),
        "ece" to KatakanaResult("エジェ", "Eje"),
        "zeynep" to KatakanaResult("ゼイネップ", "Zeineppu"),
        "ayse" to KatakanaResult("アイシェ", "Aishe"),
        "ayşe" to KatakanaResult("アイシェ", "Aishe"),
        "fatma" to KatakanaResult("ファトマ", "Fatoma"),
        "mustafa" to KatakanaResult("ムスタファ", "Musutafa"),
        "emre" to KatakanaResult("エムレ", "Emure"),
        "elif" to KatakanaResult("エリフ", "Erifu"),
        "deniz" to KatakanaResult("デニズ", "Denizu"),
        "can" to KatakanaResult("ジャン", "Jan"),
        "yusuf" to KatakanaResult("ユスフ", "Yusufu"),
        "omer" to KatakanaResult("オメル", "Omeru"),
        "ömer" to KatakanaResult("オメル", "Omeru"),
        "kerem" to KatakanaResult("ケレム", "Keremu"),
        "selin" to KatakanaResult("セリン", "Serin"),
        "berk" to KatakanaResult("ベルク", "Beruku"),
        "arda" to KatakanaResult("アルダ", "Aruda"),
        "mert" to KatakanaResult("メルト", "Meruto"),
        "burak" to KatakanaResult("ブラク", "Buraku"),
        "hakan" to KatakanaResult("ハカン", "Hakan"),
        "murat" to KatakanaResult("ムラット", "Muratto"),
        "cem" to KatakanaResult("ジェム", "Jemu"),
        "yemliha" to KatakanaResult("イェムリハ", "Yemuriha"),
        "esra" to KatakanaResult("エスラ", "Esura"),
        "merve" to KatakanaResult("メルヴェ", "Meruve"),
        "busra" to KatakanaResult("ビュシュラ", "Byushura"),
        "büşra" to KatakanaResult("ビュシュラ", "Byushura"),
        "yagmur" to KatakanaResult("ヤームル", "Yaamuru"),
        "yağmur" to KatakanaResult("ヤームル", "Yaamuru"),
        "doga" to KatakanaResult("ドアー", "Doaa"),
        "doğa" to KatakanaResult("ドアー", "Doaa"),
        "istanbul" to KatakanaResult("イスタンブール", "Isutanbuuru"),
        "i̇stanbul" to KatakanaResult("イスタンブール", "Isutanbuuru"),
        "ankara" to KatakanaResult("アンカラ", "Ankara"),
        "izmir" to KatakanaResult("イズミル", "Izumiru"),
        "i̇zmir" to KatakanaResult("イズミル", "Izumiru"),
        "antalya" to KatakanaResult("アンタルヤ", "Antaruya"),
        "bursa" to KatakanaResult("ブルサ", "Burusa"),
        "adana" to KatakanaResult("アダナ", "Adana"),
        "konya" to KatakanaResult("コンヤ", "Konya"),
        "trabzon" to KatakanaResult("トラブゾン", "Torabuzon"),
        "gaziantep" to KatakanaResult("ガジアンテプ", "Gajiantepu"),
        "eskisehir" to KatakanaResult("エスキシェヒル", "Esukishehuru"),
        "eskişehir" to KatakanaResult("エスキシェヒル", "Esukishehuru"),
        "turkiye" to KatakanaResult("トルコ", "Toruko"),
        "türkiye" to KatakanaResult("トルコ", "Toruko"),
        "japonya" to KatakanaResult("日本", "Nihon"),
        "tokyo" to KatakanaResult("東京", "Toukyou"),
        "kyoto" to KatakanaResult("京都", "Kyouto"),
        "osaka" to KatakanaResult("大阪", "Oosaka"),
        "kotobi" to KatakanaResult("コトビ", "Kotobi"),
        "yuki" to KatakanaResult("ユキ", "Yuki")
    )

    private val vowels = setOf('a', 'e', 'ı', 'i', 'o', 'ö', 'u', 'ü')

    /**
     * Converts a single Turkish word or multi-word proper name into natural Japanese Katakana & Romaji.
     */
    fun turkishToKatakana(rawInput: String): KatakanaResult {
        val parts = rawInput.trim()
            .split(Regex("\\s+"))
            .map { it.trim(',', '.', '!', '?', ':', ';', '"', '\'', '(', ')') }
            .filter { it.isNotBlank() }

        if (parts.isEmpty()) return KatakanaResult("", "")
        if (parts.size > 1) {
            val converted = parts.map { convertSingleWord(it) }
            return KatakanaResult(
                katakana = converted.joinToString("・") { it.katakana },
                romaji = converted.joinToString(" ") { it.romaji }
            )
        }
        return convertSingleWord(parts.first())
    }

    private fun convertSingleWord(word: String): KatakanaResult {
        val cleaned = word.lowercase(trLocale)
            .replace("\u0307", "") // strip combining dot above from Turkish İ.lowercase
            .replace(Regex("[^a-zçğıöşü]"), "")
        if (cleaned.isEmpty()) return KatakanaResult(word, word)

        knownOverrides[cleaned]?.let { return it }
        val folded = OfflineDictionaryRepository.foldTurkishDiacritics(cleaned)
        knownOverrides[folded]?.let { return it }

        val kata = StringBuilder()
        val roma = StringBuilder()
        var i = 0
        val n = cleaned.length

        while (i < n) {
            val ch = cleaned[i]
            val next = if (i + 1 < n) cleaned[i + 1] else null

            // Turkish soft g (ğ) lengthens the preceding vowel
            if (ch == 'ğ') {
                if (kata.isNotEmpty() && kata.last() != 'ー') {
                    kata.append('ー')
                    if (roma.isNotEmpty()) roma.append(roma.last())
                }
                i++
                continue
            }

            // Pure vowel syllable
            if (ch in vowels) {
                val (k, r) = vowelToKatakana(ch)
                kata.append(k)
                roma.append(r)
                i++
                continue
            }

            // Doubled consonant (geminate ッ) except n/m/r/l
            if (next == ch && ch !in setOf('n', 'm', 'r', 'l', 'ğ')) {
                kata.append('ッ')
                roma.append(consonantGeminateLetter(ch))
                i++
                continue
            }

            // Consonant + Vowel syllable
            if (next != null && next in vowels) {
                val (k, r) = cvToKatakana(ch, next)
                kata.append(k)
                roma.append(r)
                i += 2
                continue
            }

            // Consonant coda (end of word or followed by another consonant)
            if (ch == 'n') {
                kata.append('ン')
                roma.append('n')
                i++
                continue
            }

            if (ch == 'm' && next in setOf('b', 'p')) {
                kata.append('ン')
                roma.append('n')
                i++
                continue
            }

            // Word-final -t / -p after a vowel often takes geminate ット / ップ in Japanese loanwords (Ahmet -> アフメット)
            val prev = if (i > 0) cleaned[i - 1] else null
            if (i == n - 1 && prev != null && prev in vowels && (ch == 't' || ch == 'p')) {
                if (ch == 't') {
                    kata.append("ット")
                    roma.append("tto")
                } else {
                    kata.append("ップ")
                    roma.append("ppu")
                }
                i++
                continue
            }

            val (ck, cr) = codaToKatakana(ch)
            kata.append(ck)
            roma.append(cr)
            i++
        }

        val finalRomaji = roma.toString().replaceFirstChar { it.uppercase(Locale.US) }
        return KatakanaResult(kata.toString(), finalRomaji)
    }

    private fun vowelToKatakana(v: Char): Pair<String, String> = when (v) {
        'a' -> "ア" to "a"
        'e' -> "エ" to "e"
        'i' -> "イ" to "i"
        'ı' -> "ウ" to "u"
        'o', 'ö' -> "オ" to "o"
        'u' -> "ウ" to "u"
        'ü' -> "ユ" to "yu"
        else -> "ア" to "a"
    }

    private fun cvToKatakana(c: Char, v: Char): Pair<String, String> {
        val nv = when (v) {
            'ı' -> 'u'
            'ö' -> 'o'
            'ü' -> 'u'
            else -> v
        }
        return when (c) {
            'k', 'q' -> when (nv) {
                'a' -> "カ" to "ka"
                'i' -> "キ" to "ki"
                'u' -> if (v == 'ü') "キュ" to "kyu" else "ク" to "ku"
                'e' -> "ケ" to "ke"
                else -> "コ" to "ko"
            }
            'g' -> when (nv) {
                'a' -> "ガ" to "ga"
                'i' -> "ギ" to "gi"
                'u' -> if (v == 'ü') "ギュ" to "gyu" else "グ" to "gu"
                'e' -> "ゲ" to "ge"
                else -> "ゴ" to "go"
            }
            's' -> when (nv) {
                'a' -> "サ" to "sa"
                'i' -> "シ" to "shi"
                'u' -> "ス" to "su"
                'e' -> "セ" to "se"
                else -> "ソ" to "so"
            }
            'ş' -> when (nv) {
                'a' -> "シャ" to "sha"
                'i' -> "シ" to "shi"
                'u' -> "シュ" to "shu"
                'e' -> "シェ" to "she"
                else -> "ショ" to "sho"
            }
            'z' -> when (nv) {
                'a' -> "ザ" to "za"
                'i' -> "ジ" to "ji"
                'u' -> "ズ" to "zu"
                'e' -> "ゼ" to "ze"
                else -> "ゾ" to "zo"
            }
            't' -> when (nv) {
                'a' -> "タ" to "ta"
                'i' -> "ティ" to "ti"
                'u' -> "トゥ" to "tu"
                'e' -> "テ" to "te"
                else -> "ト" to "to"
            }
            'd' -> when (nv) {
                'a' -> "ダ" to "da"
                'i' -> "ディ" to "di"
                'u' -> "ドゥ" to "du"
                'e' -> "デ" to "de"
                else -> "ド" to "do"
            }
            'c', 'j' -> when (nv) {
                'a' -> "ジャ" to "ja"
                'i' -> "ジ" to "ji"
                'u' -> "ジュ" to "ju"
                'e' -> "ジェ" to "je"
                else -> "ジョ" to "jo"
            }
            'ç' -> when (nv) {
                'a' -> "チャ" to "cha"
                'i' -> "チ" to "chi"
                'u' -> "チュ" to "chu"
                'e' -> "チェ" to "che"
                else -> "チョ" to "cho"
            }
            'n' -> when (nv) {
                'a' -> "ナ" to "na"
                'i' -> "ニ" to "ni"
                'u' -> "ヌ" to "nu"
                'e' -> "ネ" to "ne"
                else -> "ノ" to "no"
            }
            'h' -> when (nv) {
                'a' -> "ハ" to "ha"
                'i' -> "ヒ" to "hi"
                'u' -> "フ" to "fu"
                'e' -> "ヘ" to "he"
                else -> "ホ" to "ho"
            }
            'f' -> when (nv) {
                'a' -> "ファ" to "fa"
                'i' -> "フィ" to "fi"
                'u' -> "フ" to "fu"
                'e' -> "フェ" to "fe"
                else -> "フォ" to "fo"
            }
            'b' -> when (nv) {
                'a' -> "バ" to "ba"
                'i' -> "ビ" to "bi"
                'u' -> if (v == 'ü') "ビュ" to "byu" else "ブ" to "bu"
                'e' -> "ベ" to "be"
                else -> "ボ" to "bo"
            }
            'p' -> when (nv) {
                'a' -> "パ" to "pa"
                'i' -> "ピ" to "pi"
                'u' -> "プ" to "pu"
                'e' -> "ペ" to "pe"
                else -> "ポ" to "po"
            }
            'm' -> when (nv) {
                'a' -> "マ" to "ma"
                'i' -> "ミ" to "mi"
                'u' -> "ム" to "mu"
                'e' -> "メ" to "me"
                else -> "モ" to "mo"
            }
            'y' -> when (nv) {
                'a' -> "ヤ" to "ya"
                'i' -> "イ" to "i"
                'u' -> "ユ" to "yu"
                'e' -> "イェ" to "ye"
                else -> "ヨ" to "yo"
            }
            'r', 'l' -> when (nv) {
                'a' -> "ラ" to "ra"
                'i' -> "リ" to "ri"
                'u' -> "ル" to "ru"
                'e' -> "レ" to "re"
                else -> "ロ" to "ro"
            }
            'v', 'w' -> when (nv) {
                'a' -> "ヴァ" to "va"
                'i' -> "ヴィ" to "vi"
                'u' -> "ヴ" to "vu"
                'e' -> "ヴェ" to "ve"
                else -> "ヴォ" to "vo"
            }
            'x' -> "クス" to "kusu"
            else -> vowelToKatakana(v)
        }
    }

    private fun codaToKatakana(c: Char): Pair<String, String> = when (c) {
        'k', 'q' -> "ク" to "ku"
        'g' -> "グ" to "gu"
        's' -> "ス" to "su"
        'ş' -> "シュ" to "shu"
        'z' -> "ズ" to "zu"
        't' -> "ト" to "to"
        'd' -> "ド" to "do"
        'c', 'j' -> "ジュ" to "ju"
        'ç' -> "チ" to "chi"
        'h', 'f' -> "フ" to "fu"
        'b' -> "ブ" to "bu"
        'p' -> "プ" to "pu"
        'm' -> "ム" to "mu"
        'r', 'l' -> "ル" to "ru"
        'v', 'w' -> "ヴ" to "vu"
        'y' -> "イ" to "i"
        'x' -> "クス" to "kusu"
        else -> "" to ""
    }

    private fun consonantGeminateLetter(c: Char): String = when (c) {
        'c', 'j' -> "j"
        'ç' -> "c"
        'ş' -> "s"
        else -> c.toString()
    }
}
