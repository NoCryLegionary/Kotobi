package com.example.data

import com.example.model.JlptLevel
import com.example.model.WritingCharacter
import com.example.model.WritingMode

object WritingContent {

    val hiragana: List<WritingCharacter> = listOf(
        kana("h_a", "あ", "a", 3, WritingMode.HIRAGANA),
        kana("h_i", "い", "i", 2, WritingMode.HIRAGANA),
        kana("h_u", "う", "u", 2, WritingMode.HIRAGANA),
        kana("h_e", "え", "e", 2, WritingMode.HIRAGANA),
        kana("h_o", "お", "o", 3, WritingMode.HIRAGANA),
        kana("h_ka", "か", "ka", 3, WritingMode.HIRAGANA),
        kana("h_ki", "き", "ki", 4, WritingMode.HIRAGANA),
        kana("h_ku", "く", "ku", 1, WritingMode.HIRAGANA),
        kana("h_ke", "け", "ke", 3, WritingMode.HIRAGANA),
        kana("h_ko", "こ", "ko", 2, WritingMode.HIRAGANA),
        kana("h_sa", "さ", "sa", 3, WritingMode.HIRAGANA),
        kana("h_shi", "し", "shi", 1, WritingMode.HIRAGANA),
        kana("h_su", "す", "su", 2, WritingMode.HIRAGANA),
        kana("h_se", "せ", "se", 3, WritingMode.HIRAGANA),
        kana("h_so", "そ", "so", 1, WritingMode.HIRAGANA),
        kana("h_ta", "た", "ta", 4, WritingMode.HIRAGANA),
        kana("h_chi", "ち", "chi", 2, WritingMode.HIRAGANA),
        kana("h_tsu", "つ", "tsu", 1, WritingMode.HIRAGANA),
        kana("h_te", "て", "te", 1, WritingMode.HIRAGANA),
        kana("h_to", "と", "to", 2, WritingMode.HIRAGANA),
        kana("h_na", "な", "na", 4, WritingMode.HIRAGANA),
        kana("h_ni", "に", "ni", 3, WritingMode.HIRAGANA),
        kana("h_nu", "ぬ", "nu", 2, WritingMode.HIRAGANA),
        kana("h_ne", "ね", "ne", 2, WritingMode.HIRAGANA),
        kana("h_no", "の", "no", 1, WritingMode.HIRAGANA),
        kana("h_ha", "は", "ha", 3, WritingMode.HIRAGANA),
        kana("h_hi", "ひ", "hi", 1, WritingMode.HIRAGANA),
        kana("h_fu", "ふ", "fu", 4, WritingMode.HIRAGANA),
        kana("h_he", "へ", "he", 1, WritingMode.HIRAGANA),
        kana("h_ho", "ほ", "ho", 4, WritingMode.HIRAGANA),
        kana("h_ma", "ま", "ma", 3, WritingMode.HIRAGANA),
        kana("h_mi", "み", "mi", 2, WritingMode.HIRAGANA),
        kana("h_mu", "む", "mu", 3, WritingMode.HIRAGANA),
        kana("h_me", "め", "me", 2, WritingMode.HIRAGANA),
        kana("h_mo", "も", "mo", 3, WritingMode.HIRAGANA),
        kana("h_ya", "や", "ya", 3, WritingMode.HIRAGANA),
        kana("h_yu", "ゆ", "yu", 2, WritingMode.HIRAGANA),
        kana("h_yo", "よ", "yo", 2, WritingMode.HIRAGANA),
        kana("h_ra", "ら", "ra", 2, WritingMode.HIRAGANA),
        kana("h_ri", "り", "ri", 2, WritingMode.HIRAGANA),
        kana("h_ru", "る", "ru", 1, WritingMode.HIRAGANA),
        kana("h_re", "れ", "re", 2, WritingMode.HIRAGANA),
        kana("h_ro", "ろ", "ro", 1, WritingMode.HIRAGANA),
        kana("h_wa", "わ", "wa", 2, WritingMode.HIRAGANA),
        kana("h_wo", "を", "wo", 3, WritingMode.HIRAGANA),
        kana("h_n", "ん", "n", 1, WritingMode.HIRAGANA)
    )

    val katakana: List<WritingCharacter> = listOf(
        kana("k_a", "ア", "a", 2, WritingMode.KATAKANA),
        kana("k_i", "イ", "i", 2, WritingMode.KATAKANA),
        kana("k_u", "ウ", "u", 3, WritingMode.KATAKANA),
        kana("k_e", "エ", "e", 3, WritingMode.KATAKANA),
        kana("k_o", "オ", "o", 3, WritingMode.KATAKANA),
        kana("k_ka", "カ", "ka", 2, WritingMode.KATAKANA),
        kana("k_ki", "キ", "ki", 3, WritingMode.KATAKANA),
        kana("k_ku", "ク", "ku", 2, WritingMode.KATAKANA),
        kana("k_ke", "ケ", "ke", 3, WritingMode.KATAKANA),
        kana("k_ko", "コ", "ko", 2, WritingMode.KATAKANA),
        kana("k_sa", "サ", "sa", 3, WritingMode.KATAKANA),
        kana("k_shi", "シ", "shi", 3, WritingMode.KATAKANA),
        kana("k_su", "ス", "su", 2, WritingMode.KATAKANA),
        kana("k_se", "セ", "se", 2, WritingMode.KATAKANA),
        kana("k_so", "ソ", "so", 2, WritingMode.KATAKANA),
        kana("k_ta", "タ", "ta", 3, WritingMode.KATAKANA),
        kana("k_chi", "チ", "chi", 3, WritingMode.KATAKANA),
        kana("k_tsu", "ツ", "tsu", 3, WritingMode.KATAKANA),
        kana("k_te", "テ", "te", 3, WritingMode.KATAKANA),
        kana("k_to", "ト", "to", 2, WritingMode.KATAKANA),
        kana("k_na", "ナ", "na", 2, WritingMode.KATAKANA),
        kana("k_ni", "ニ", "ni", 2, WritingMode.KATAKANA),
        kana("k_nu", "ヌ", "nu", 2, WritingMode.KATAKANA),
        kana("k_ne", "ネ", "ne", 4, WritingMode.KATAKANA),
        kana("k_no", "ノ", "no", 1, WritingMode.KATAKANA),
        kana("k_ha", "ハ", "ha", 2, WritingMode.KATAKANA),
        kana("k_hi", "ヒ", "hi", 2, WritingMode.KATAKANA),
        kana("k_fu", "フ", "fu", 1, WritingMode.KATAKANA),
        kana("k_he", "ヘ", "he", 1, WritingMode.KATAKANA),
        kana("k_ho", "ホ", "ho", 4, WritingMode.KATAKANA),
        kana("k_ma", "マ", "ma", 2, WritingMode.KATAKANA),
        kana("k_mi", "ミ", "mi", 3, WritingMode.KATAKANA),
        kana("k_mu", "ム", "mu", 2, WritingMode.KATAKANA),
        kana("k_me", "メ", "me", 2, WritingMode.KATAKANA),
        kana("k_mo", "モ", "mo", 3, WritingMode.KATAKANA),
        kana("k_ya", "ヤ", "ya", 2, WritingMode.KATAKANA),
        kana("k_yu", "ユ", "yu", 2, WritingMode.KATAKANA),
        kana("k_yo", "ヨ", "yo", 3, WritingMode.KATAKANA),
        kana("k_ra", "ラ", "ra", 2, WritingMode.KATAKANA),
        kana("k_ri", "リ", "ri", 2, WritingMode.KATAKANA),
        kana("k_ru", "ル", "ru", 2, WritingMode.KATAKANA),
        kana("k_re", "レ", "re", 1, WritingMode.KATAKANA),
        kana("k_ro", "ロ", "ro", 3, WritingMode.KATAKANA),
        kana("k_wa", "ワ", "wa", 2, WritingMode.KATAKANA),
        kana("k_wo", "ヲ", "wo", 3, WritingMode.KATAKANA),
        kana("k_n", "ン", "n", 2, WritingMode.KATAKANA)
    )

    val kanji: List<WritingCharacter> = listOf(
        // JLPT N5 (8)
        kanji("kj_n5_hi", "日", "Gün, güneş", "ニチ・ジツ", "ひ・か", "nichi / hi", 4, JlptLevel.N5),
        kanji("kj_n5_hon", "本", "Kitap, kök, kaynak", "ホン", "もと", "hon / moto", 5, JlptLevel.N5),
        kanji("kj_n5_mizu", "水", "Su", "スイ", "みず", "sui / mizu", 4, JlptLevel.N5),
        kanji("kj_n5_yama", "山", "Dağ", "サン", "やま", "san / yama", 3, JlptLevel.N5),
        kanji("kj_n5_kawa", "川", "Nehir, akarsu", "セン", "かわ", "sen / kawa", 3, JlptLevel.N5),
        kanji("kj_n5_ki", "木", "Ağaç, odun", "モク・ボク", "き・こ", "moku / ki", 4, JlptLevel.N5),
        kanji("kj_n5_hito", "人", "İnsan, kişi", "ジン・ニン", "ひと", "jin / hito", 2, JlptLevel.N5),
        kanji("kj_n5_tsuki", "月", "Ay, kamer", "ゲツ・ガツ", "つき", "getsu / tsuki", 4, JlptLevel.N5),

        // JLPT N4 (8)
        kanji("kj_n4_hana", "花", "Çiçek", "カ", "はな", "ka / hana", 7, JlptLevel.N4),
        kanji("kj_n4_kokoro", "心", "Kalp, ruh, zihin", "シン", "こころ", "shin / kokoro", 4, JlptLevel.N4),
        kanji("kj_n4_kaze", "風", "Rüzgâr, üslup", "フウ", "かぜ", "fuu / kaze", 9, JlptLevel.N4),
        kanji("kj_n4_sora", "空", "Gökyüzü, boş", "クウ", "そら・あ(く)", "kuu / sora", 8, JlptLevel.N4),
        kanji("kj_n4_haru", "春", "İlkbahar", "シュン", "はる", "shun / haru", 9, JlptLevel.N4),
        kanji("kj_n4_aki", "秋", "Sonbahar", "シュウ", "あき", "shuu / aki", 9, JlptLevel.N4),
        kanji("kj_n4_michi", "道", "Yol, öğreti", "ドウ・トウ", "みち", "dou / michi", 12, JlptLevel.N4),
        kanji("kj_n4_umi", "海", "Deniz", "カイ", "うみ", "kai / umi", 9, JlptLevel.N4),

        // JLPT N3 (8)
        kanji("kj_n3_wa", "和", "Uyum, barış, Japonya", "ワ・オ", "やわ(らぐ)・なご(む)", "wa / nagomu", 8, JlptLevel.N3),
        kanji("kj_n3_shizuka", "静", "Sessiz, dingin", "セイ・ジョウ", "しず(か)", "sei / shizuka", 14, JlptLevel.N3),
        kanji("kj_n3_yume", "夢", "Rüya, hayal", "ム", "ゆめ", "mu / yume", 13, JlptLevel.N3),
        kanji("kj_n3_hikari", "光", "Işık, parıltı", "コウ", "ひか(る)・ひかり", "kou / hikari", 6, JlptLevel.N3),
        kanji("kj_n3_tsutaeru", "伝", "İletmek, gelenek", "デン", "つた(える)", "den / tsutaeru", 6, JlptLevel.N3),
        kanji("kj_n3_kokorozashi", "志", "İdeal, azim, niyet", "シ", "こころざし", "shi / kokorozashi", 7, JlptLevel.N3),
        kanji("kj_n3_kaku", "覚", "Hatırlamak, uyanmak", "カク", "おぼ(える)・さ(める)", "kaku / oboeru", 12, JlptLevel.N3),
        kanji("kj_n3_tsunagu", "連", "Bağlamak, eşlik etmek", "レン", "つら(なる)・つ(れる)", "ren / tsureru", 10, JlptLevel.N3),

        // JLPT N2 (8)
        kanji("kj_n2_kiri", "霧", "Sis, pus", "ム", "きり", "mu / kiri", 19, JlptLevel.N2),
        kanji("kj_n2_kaori", "香", "Koku, rayiha", "コウ・キョウ", "かお(り)", "kou / kaori", 9, JlptLevel.N2),
        kanji("kj_n2_meguri", "巡", "Dolaşmak, devretmek", "ジュン", "めぐ(る)", "jun / meguru", 6, JlptLevel.N2),
        kanji("kj_n2_tsuzuku", "継", "Devralmak, sürdürmek", "ケイ", "つ(ぐ)", "kei / tsugu", 13, JlptLevel.N2),
        kanji("kj_n2_kagayaku", "輝", "Parıldamak, ışımak", "キ", "かがや(く)", "ki / kagayaku", 15, JlptLevel.N2),
        kanji("kj_n2_yutaka", "豊", "Bereketli, zengin", "ホウ", "ゆた(か)", "hou / yutaka", 13, JlptLevel.N2),
        kanji("kj_n2_saku", "咲", "Çiçek açmak", "ショウ", "さ(く)", "shou / saku", 9, JlptLevel.N2),
        kanji("kj_n2_miyabi", "雅", "Zarif, asil, incelikli", "ガ", "みや(び)", "ga / miyabi", 13, JlptLevel.N2),

        // JLPT N1 (8)
        kanji("kj_n1_omomuki", "趣", "Zarif tat, estetik", "シュ", "おもむき", "shu / omomuki", 15, JlptLevel.N1),
        kanji("kj_n1_hibiku", "響", "Yankılanmak, tınlamak", "キョウ", "ひび(く)", "kyou / hibiku", 20, JlptLevel.N1),
        kanji("kj_n1_tsuchikau", "培", "Beslemek, yetiştirmek", "バイ", "つちか(う)", "bai / tsuchikau", 11, JlptLevel.N1),
        kanji("kj_n1_tsuranuku", "貫", "Delip geçmek, sadık kalmak", "カン", "つらぬ(く)", "kan / tsuranuku", 11, JlptLevel.N1),
        kanji("kj_n1_sabi", "寂", "Sükûnet, dingin yalnızlık", "ジャク・セキ", "さび(しい)", "jaku / sabishii", 11, JlptLevel.N1),
        kanji("kj_n1_kiwameru", "極", "Zirve, uç nokta", "キョク・ゴク", "きわ(める)", "kyoku / kiwameru", 12, JlptLevel.N1),
        kanji("kj_n1_miwaku", "魅", "Büyülemek, cazibe", "ミ", "—", "mi", 15, JlptLevel.N1),
        kanji("kj_n1_inishie", "悠", "Sonsuz, sakin, dingin", "ユウ", "—", "yuu", 11, JlptLevel.N1)
    )

    val totalCount: Int
        get() = hiragana.size + katakana.size + kanji.size

    fun charactersFor(mode: WritingMode, level: JlptLevel): List<WritingCharacter> = when (mode) {
        WritingMode.HIRAGANA -> hiragana
        WritingMode.KATAKANA -> katakana
        WritingMode.KANJI -> kanji.filter { it.level == level }
    }

    private fun kana(
        id: String,
        char: String,
        romaji: String,
        strokes: Int,
        mode: WritingMode
    ) = WritingCharacter(
        id = id,
        character = char,
        mode = mode,
        reading = char,
        romaji = romaji,
        meaningTr = "${mode.labelTr} '$romaji' hecesi",
        onyomi = "—",
        kunyomi = char,
        strokes = strokes,
        level = null
    )

    private fun kanji(
        id: String,
        char: String,
        meaningTr: String,
        onyomi: String,
        kunyomi: String,
        romaji: String,
        strokes: Int,
        level: JlptLevel
    ) = WritingCharacter(
        id = id,
        character = char,
        mode = WritingMode.KANJI,
        reading = kunyomi.takeIf { it != "—" } ?: onyomi,
        romaji = romaji,
        meaningTr = meaningTr,
        onyomi = onyomi,
        kunyomi = kunyomi,
        strokes = strokes,
        level = level
    )
}
