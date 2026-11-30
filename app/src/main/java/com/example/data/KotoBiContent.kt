package com.example.data

import com.example.model.JlptLevel
import com.example.model.PhraseEntry
import com.example.model.ReadingStory
import com.example.model.VocabCategory
import com.example.model.VocabItem
import com.example.model.WritingCharacter

object KotoBiContent {

    val vocabulary: List<VocabItem> = listOf(
        // ==================== JLPT N5 (10 Words) ====================
        VocabItem(
            id = "n5_1",
            level = JlptLevel.N5,
            category = VocabCategory.DAILY_LIFE,
            kanji = "水",
            reading = "みず",
            romaji = "mizu",
            meaningTr = "Su",
            partOfSpeechTr = "İsim",
            exampleJp = "冷たい水をください。",
            exampleReading = "つめたいみずをください。",
            exampleTr = "Lütfen soğuk su alabilir miyim?"
        ),
        VocabItem(
            id = "n5_2",
            level = JlptLevel.N5,
            category = VocabCategory.DAILY_LIFE,
            kanji = "本",
            reading = "ほん",
            romaji = "hon",
            meaningTr = "Kitap",
            partOfSpeechTr = "İsim",
            exampleJp = "静かな部屋で本を読みます。",
            exampleReading = "しずかなへやでほんをよみます。",
            exampleTr = "Sessiz odada kitap okuyorum."
        ),
        VocabItem(
            id = "n5_3",
            level = JlptLevel.N5,
            category = VocabCategory.DAILY_LIFE,
            kanji = "時間",
            reading = "じかん",
            romaji = "jikan",
            meaningTr = "Zaman, saat",
            partOfSpeechTr = "İsim",
            exampleJp = "今はあまり時間がありません。",
            exampleReading = "いまはあまりじかんがありません。",
            exampleTr = "Şu anda pek vaktim yok."
        ),
        VocabItem(
            id = "n5_4",
            level = JlptLevel.N5,
            category = VocabCategory.VERBS,
            kanji = "食べる",
            reading = "たべる",
            romaji = "taberu",
            meaningTr = "Yemek yemek",
            partOfSpeechTr = "Fiil",
            exampleJp = "毎朝七時に朝ごはんを食べます。",
            exampleReading = "まいあさしちじにあさごはんをたべます。",
            exampleTr = "Her sabah saat yedide kahvaltı yaparım."
        ),
        VocabItem(
            id = "n5_5",
            level = JlptLevel.N5,
            category = VocabCategory.VERBS,
            kanji = "行く",
            reading = "いく",
            romaji = "iku",
            meaningTr = "Gitmek",
            partOfSpeechTr = "Fiil",
            exampleJp = "週末に京都へ行きます。",
            exampleReading = "しゅうまつにきょうとへいきます。",
            exampleTr = "Hafta sonu Kyoto'ya gidiyorum."
        ),
        VocabItem(
            id = "n5_6",
            level = JlptLevel.N5,
            category = VocabCategory.VERBS,
            kanji = "読む",
            reading = "よむ",
            romaji = "yomu",
            meaningTr = "Okumak",
            partOfSpeechTr = "Fiil",
            exampleJp = "寝る前に日本の小説を読みます。",
            exampleReading = "ねるまえににほんのしょうせつをよみます。",
            exampleTr = "Uyumadan önce Japon romanı okuyorum."
        ),
        VocabItem(
            id = "n5_7",
            level = JlptLevel.N5,
            category = VocabCategory.ADJECTIVES,
            kanji = "新しい",
            reading = "あたらしい",
            romaji = "atarashii",
            meaningTr = "Yeni",
            partOfSpeechTr = "Sıfat",
            exampleJp = "新しいノートを買いました。",
            exampleReading = "あたらしいノートをかいました。",
            exampleTr = "Yeni bir defter satın aldım."
        ),
        VocabItem(
            id = "n5_8",
            level = JlptLevel.N5,
            category = VocabCategory.ADJECTIVES,
            kanji = "静か",
            reading = "しずか",
            romaji = "shizuka",
            meaningTr = "Sessiz, sakin",
            partOfSpeechTr = "Sıfat",
            exampleJp = "この公園は朝とても静かです。",
            exampleReading = "このこうえんはあさとてもしずかです。",
            exampleTr = "Bu park sabahları çok sessizdir."
        ),
        VocabItem(
            id = "n5_9",
            level = JlptLevel.N5,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "先生",
            reading = "せんせい",
            romaji = "sensei",
            meaningTr = "Öğretmen, hoca",
            partOfSpeechTr = "İsim",
            exampleJp = "田中先生はとても親切です。",
            exampleReading = "たなかせんせいはとてもしんせつです。",
            exampleTr = "Tanaka Öğretmen çok naziktir."
        ),
        VocabItem(
            id = "n5_10",
            level = JlptLevel.N5,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "勉強",
            reading = "べんきょう",
            romaji = "benkyou",
            meaningTr = "Ders çalışma, öğrenme",
            partOfSpeechTr = "İsim",
            exampleJp = "毎日二十分日本語を勉強します。",
            exampleReading = "まいにちにじゅっぷんにほんごをべんきょうします。",
            exampleTr = "Her gün yirmi dakika Japonca çalışıyorum."
        ),

        // ==================== JLPT N4 (10 Words) ====================
        VocabItem(
            id = "n4_1",
            level = JlptLevel.N4,
            category = VocabCategory.DAILY_LIFE,
            kanji = "約束",
            reading = "やくそく",
            romaji = "yakusoku",
            meaningTr = "Söz, randevu",
            partOfSpeechTr = "İsim",
            exampleJp = "友達とカフェで会う約束があります。",
            exampleReading = "ともだちとカフェであうやくそくがあります。",
            exampleTr = "Arkadaşımla kafede buluşma sözüm var."
        ),
        VocabItem(
            id = "n4_2",
            level = JlptLevel.N4,
            category = VocabCategory.DAILY_LIFE,
            kanji = "季節",
            reading = "きせつ",
            romaji = "kisetsu",
            meaningTr = "Mevsim",
            partOfSpeechTr = "İsim",
            exampleJp = "一番好きな季節は秋です。",
            exampleReading = "いちばんすきなきせつはあきです。",
            exampleTr = "En sevdiğim mevsim sonbahardır."
        ),
        VocabItem(
            id = "n4_3",
            level = JlptLevel.N4,
            category = VocabCategory.DAILY_LIFE,
            kanji = "景色",
            reading = "けしき",
            romaji = "keshiki",
            meaningTr = "Manzara",
            partOfSpeechTr = "İsim",
            exampleJp = "電車の窓から美しい景色が見えます。",
            exampleReading = "でんしゃのまどからうつくしいけしきがみえます。",
            exampleTr = "Tren penceresinden güzel bir manzara görünüyor."
        ),
        VocabItem(
            id = "n4_4",
            level = JlptLevel.N4,
            category = VocabCategory.VERBS,
            kanji = "届く",
            reading = "とどく",
            romaji = "todoku",
            meaningTr = "Ulaşmak, varmak",
            partOfSpeechTr = "Fiil",
            exampleJp = "日本からの手紙が今日届きました。",
            exampleReading = "にほんからのてがみがきょうとどきました。",
            exampleTr = "Japonya'dan gelen mektup bugün ulaştı."
        ),
        VocabItem(
            id = "n4_5",
            level = JlptLevel.N4,
            category = VocabCategory.VERBS,
            kanji = "選ぶ",
            reading = "えらぶ",
            romaji = "erabu",
            meaningTr = "Seçmek",
            partOfSpeechTr = "Fiil",
            exampleJp = "お土産に緑茶を選びました。",
            exampleReading = "おみやげにりょくちゃをえらびました。",
            exampleTr = "Hediyelik olarak yeşil çay seçtim."
        ),
        VocabItem(
            id = "n4_6",
            level = JlptLevel.N4,
            category = VocabCategory.VERBS,
            kanji = "準備する",
            reading = "じゅんびする",
            romaji = "junbi suru",
            meaningTr = "Hazırlık yapmak",
            partOfSpeechTr = "Fiil",
            exampleJp = "明日の旅行のために荷物を準備します。",
            exampleReading = "あしたのりょこうのためににもつをじゅんびします。",
            exampleTr = "Yarınki seyahat için eşyaları hazırlıyorum."
        ),
        VocabItem(
            id = "n4_7",
            level = JlptLevel.N4,
            category = VocabCategory.ADJECTIVES,
            kanji = "優しい",
            reading = "やさしい",
            romaji = "yasashii",
            meaningTr = "Nazik, şefkatli",
            partOfSpeechTr = "Sıfat",
            exampleJp = "彼女はいつも優しい声で話します。",
            exampleReading = "かのじょはいつもやさしいこえではなします。",
            exampleTr = "O her zaman nazik bir ses tonuyla konuşur."
        ),
        VocabItem(
            id = "n4_8",
            level = JlptLevel.N4,
            category = VocabCategory.ADJECTIVES,
            kanji = "複雑",
            reading = "ふくざつ",
            romaji = "fukuzatsu",
            meaningTr = "Karmaşık",
            partOfSpeechTr = "Sıfat",
            exampleJp = "東京の地下鉄は少し複雑です。",
            exampleReading = "とうきょうのちかてつはすこしふくざつです。",
            exampleTr = "Tokyo metrosu biraz karmaşıktır."
        ),
        VocabItem(
            id = "n4_9",
            level = JlptLevel.N4,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "会議",
            reading = "かいぎ",
            romaji = "kaigi",
            meaningTr = "Toplantı",
            partOfSpeechTr = "İsim",
            exampleJp = "午後二時から大切な会議があります。",
            exampleReading = "ごごにじからたいせつなかいぎがあります。",
            exampleTr = "Öğleden sonra saat ikide önemli bir toplantı var."
        ),
        VocabItem(
            id = "n4_10",
            level = JlptLevel.N4,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "経験",
            reading = "けいけん",
            romaji = "keiken",
            meaningTr = "Deneyim, tecrübe",
            partOfSpeechTr = "İsim",
            exampleJp = "海外で働くことは良い経験になります。",
            exampleReading = "かいがいではたらくことはよいけいけんになります。",
            exampleTr = "Yurt dışında çalışmak iyi bir deneyim olur."
        ),

        // ==================== JLPT N3 (10 Words) ====================
        VocabItem(
            id = "n3_1",
            level = JlptLevel.N3,
            category = VocabCategory.DAILY_LIFE,
            kanji = "習慣",
            reading = "しゅうかん",
            romaji = "shuukan",
            meaningTr = "Alışkanlık, gelenek",
            partOfSpeechTr = "İsim",
            exampleJp = "毎日少しずつ勉強する習慣をつけたい。",
            exampleReading = "まいにちすこしずつべんきょうするしゅうかんをつけたい。",
            exampleTr = "Her gün azar azar çalışma alışkanlığı edinmek istiyorum."
        ),
        VocabItem(
            id = "n3_2",
            level = JlptLevel.N3,
            category = VocabCategory.DAILY_LIFE,
            kanji = "記憶",
            reading = "きおく",
            romaji = "kioku",
            meaningTr = "Hafıza, anı",
            partOfSpeechTr = "İsim",
            exampleJp = "子供の頃の温かい記憶がよみがえる。",
            exampleReading = "こどものころのあたたかいきおくがよみがえる。",
            exampleTr = "Çocukluk dönemine ait sıcak anılar canlanıyor."
        ),
        VocabItem(
            id = "n3_3",
            level = JlptLevel.N3,
            category = VocabCategory.DAILY_LIFE,
            kanji = "偶然",
            reading = "ぐうぜん",
            romaji = "guuzen",
            meaningTr = "Tesadüf",
            partOfSpeechTr = "İsim / Zarf",
            exampleJp = "駅の前で偶然古い友人に会った。",
            exampleReading = "えきのまえでぐうぜんふるいゆうじんにあった。",
            exampleTr = "İstasyonun önünde tesadüfen eski bir arkadaşımla karşılaştım."
        ),
        VocabItem(
            id = "n3_4",
            level = JlptLevel.N3,
            category = VocabCategory.VERBS,
            kanji = "確認する",
            reading = "かくにんする",
            romaji = "kakunin suru",
            meaningTr = "Kontrol etmek, doğrulamak",
            partOfSpeechTr = "Fiil",
            exampleJp = "出発する前に電車の時間を確認します。",
            exampleReading = "しゅっぱつするまえにでんしゃのじかんをかくにんします。",
            exampleTr = "Yola çıkmadan önce tren saatini kontrol ediyorum."
        ),
        VocabItem(
            id = "n3_5",
            level = JlptLevel.N3,
            category = VocabCategory.VERBS,
            kanji = "伝える",
            reading = "つたえる",
            romaji = "tsutaeru",
            meaningTr = "İletmek, aktarmak",
            partOfSpeechTr = "Fiil",
            exampleJp = "自分の気持ちを素直に伝えたい。",
            exampleReading = "じぶんのきもちをすなおにつたえたい。",
            exampleTr = "Duygularımı içtenlikle aktarmak istiyorum."
        ),
        VocabItem(
            id = "n3_6",
            level = JlptLevel.N3,
            category = VocabCategory.VERBS,
            kanji = "気づく",
            reading = "きづく",
            romaji = "kizuku",
            meaningTr = "Fark etmek",
            partOfSpeechTr = "Fiil",
            exampleJp = "窓の外で雪が降り始めたことに気づいた。",
            exampleReading = "まどのそとでゆきがふりはじめたことにきづいた。",
            exampleTr = "Pencerenin dışında kar yağmaya başladığını fark ettim."
        ),
        VocabItem(
            id = "n3_7",
            level = JlptLevel.N3,
            category = VocabCategory.ADJECTIVES,
            kanji = "穏やか",
            reading = "おだやか",
            romaji = "odayaka",
            meaningTr = "Sakin, huzurlu",
            partOfSpeechTr = "Sıfat",
            exampleJp = "今朝は海も風もとても穏やかだ。",
            exampleReading = "けさはうみもかぜもとてもおだやかだ。",
            exampleTr = "Bu sabah hem deniz hem rüzgâr çok sakin."
        ),
        VocabItem(
            id = "n3_8",
            level = JlptLevel.N3,
            category = VocabCategory.ADJECTIVES,
            kanji = "確か",
            reading = "たしか",
            romaji = "tashika",
            meaningTr = "Kesin, emin, güvenilir",
            partOfSpeechTr = "Sıfat",
            exampleJp = "確かな情報をもとに判断しましょう。",
            exampleReading = "たしかなじょうほうをもとにほんだんしましょう。",
            exampleTr = "Kesin bilgilere dayanarak karar verelim."
        ),
        VocabItem(
            id = "n3_9",
            level = JlptLevel.N3,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "表現",
            reading = "ひょうげん",
            romaji = "hyougen",
            meaningTr = "İfade, anlatım",
            partOfSpeechTr = "İsim",
            exampleJp = "自然な日本語の表現を少しずつ増やしています。",
            exampleReading = "しぜんなにほんごのひょうげんをすこしずつふやしています。",
            exampleTr = "Doğal Japonca ifadelerimi azar azar artırıyorum."
        ),
        VocabItem(
            id = "n3_10",
            level = JlptLevel.N3,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "計画",
            reading = "けいかく",
            romaji = "keikaku",
            meaningTr = "Plan, tasarı",
            partOfSpeechTr = "İsim",
            exampleJp = "新しいプロジェクトの計画を立てました。",
            exampleReading = "あたらしいプロジェクトのけいかくをたてました。",
            exampleTr = "Yeni projenin planını hazırladım."
        ),

        // ==================== JLPT N2 (10 Words) ====================
        VocabItem(
            id = "n2_1",
            level = JlptLevel.N2,
            category = VocabCategory.DAILY_LIFE,
            kanji = "余韻",
            reading = "よいん",
            romaji = "yoin",
            meaningTr = "Yankı, geride kalan his",
            partOfSpeechTr = "İsim",
            exampleJp = "映画が終わった後も深い余韻が心に残った。",
            exampleReading = "えいががおわったあともふかいよいんがこころにのこった。",
            exampleTr = "Film bittikten sonra bile kalpte derin bir his kaldı."
        ),
        VocabItem(
            id = "n2_2",
            level = JlptLevel.N2,
            category = VocabCategory.DAILY_LIFE,
            kanji = "調和",
            reading = "ちょうわ",
            romaji = "chouwa",
            meaningTr = "Uyum, ahenk",
            partOfSpeechTr = "İsim",
            exampleJp = "自然と古い建築の調和が美しい。",
            exampleReading = "しぜんとふるいけんちくのちょうわがうつくしい。",
            exampleTr = "Doğa ile eski mimarinin uyumu çok güzel."
        ),
        VocabItem(
            id = "n2_3",
            level = JlptLevel.N2,
            category = VocabCategory.DAILY_LIFE,
            kanji = "日常",
            reading = "にちじょう",
            romaji = "nichijou",
            meaningTr = "Günlük yaşam",
            partOfSpeechTr = "İsim",
            exampleJp = "何気ない日常の中に小さな幸せがある。",
            exampleReading = "なにげないにちじょうのなかにちいさなしあわせがある。",
            exampleTr = "Sıradan günlük yaşamın içinde küçük mutluluklar vardır."
        ),
        VocabItem(
            id = "n2_4",
            level = JlptLevel.N2,
            category = VocabCategory.VERBS,
            kanji = "継続する",
            reading = "けいぞくする",
            romaji = "keizoku suru",
            meaningTr = "Sürdürmek, devam etmek",
            partOfSpeechTr = "Fiil",
            exampleJp = "語学学習では無理なく継続することが大切だ。",
            exampleReading = "ごがくがくしゅうではむりなくけいぞくすることがたいせつだ。",
            exampleTr = "Dil öğreniminde kendini yormadan devam etmek önemlidir."
        ),
        VocabItem(
            id = "n2_5",
            level = JlptLevel.N2,
            category = VocabCategory.VERBS,
            kanji = "克服する",
            reading = "こくふくする",
            romaji = "kokufuku suru",
            meaningTr = "Üstesinden gelmek, aşmak",
            partOfSpeechTr = "Fiil",
            exampleJp = "苦手だった漢字の読みを少しずつ克服した。",
            exampleReading = "にがてだったかんじのよみをすこしずつこくふくした。",
            exampleTr = "Zorlandığım kanji okumalarının yavaş yavaş üstesinden geldim."
        ),
        VocabItem(
            id = "n2_6",
            level = JlptLevel.N2,
            category = VocabCategory.VERBS,
            kanji = "把握する",
            reading = "はあくする",
            romaji = "haaku suru",
            meaningTr = "Kavramak, tam anlamak",
            partOfSpeechTr = "Fiil",
            exampleJp = "全体の状況を正確に把握する必要がある。",
            exampleReading = "ぜんたいのじょうきょうをせいかくにはあくするひつようがある。",
            exampleTr = "Genel durumu doğru biçimde kavramak gerekiyor."
        ),
        VocabItem(
            id = "n2_7",
            level = JlptLevel.N2,
            category = VocabCategory.ADJECTIVES,
            kanji = "繊細",
            reading = "せんさい",
            romaji = "sensai",
            meaningTr = "İnce, zarif, hassas",
            partOfSpeechTr = "Sıfat",
            exampleJp = "和紙の繊細な手触りに心が落ち着く。",
            exampleReading = "わしのせんさいなてざわりにこころがおちつく。",
            exampleTr = "Washi kağıdının zarif dokusu zihni sakinleştiriyor."
        ),
        VocabItem(
            id = "n2_8",
            level = JlptLevel.N2,
            category = VocabCategory.ADJECTIVES,
            kanji = "鮮やか",
            reading = "あざやか",
            romaji = "azayaka",
            meaningTr = "Canlı, parlak, berrak",
            partOfSpeechTr = "Sıfat",
            exampleJp = "秋の紅葉が鮮やかな赤色に染まっている。",
            exampleReading = "あきのもみじがあざやかなあかいろにそまっている。",
            exampleTr = "Sonbahar yaprakları canlı bir kızıl renge bürünmüş."
        ),
        VocabItem(
            id = "n2_9",
            level = JlptLevel.N2,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "提案",
            reading = "ていあん",
            romaji = "teian",
            meaningTr = "Öneri, teklif",
            partOfSpeechTr = "İsim",
            exampleJp = "会議で新しいデザインの提案を行いました。",
            exampleReading = "かいぎであたらしいデザインのていあんをおこないました。",
            exampleTr = "Toplantıda yeni tasarım önerisini sundum."
        ),
        VocabItem(
            id = "n2_10",
            level = JlptLevel.N2,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "分析",
            reading = "ぶんせき",
            romaji = "bunseki",
            meaningTr = "Analiz, çözümleme",
            partOfSpeechTr = "İsim",
            exampleJp = "調査の結果を詳しく分析しています。",
            exampleReading = "ちょうさのけっかをくわしくぶんせきしています。",
            exampleTr = "Araştırma sonuçlarını ayrıntılı olarak analiz ediyoruz."
        ),

        // ==================== JLPT N1 (10 Words) ====================
        VocabItem(
            id = "n1_1",
            level = JlptLevel.N1,
            category = VocabCategory.DAILY_LIFE,
            kanji = "静寂",
            reading = "せいじゃく",
            romaji = "seijaku",
            meaningTr = "Derin sessizlik, sükûnet",
            partOfSpeechTr = "İsim",
            exampleJp = "早朝の寺院は深い静寂に包まれていた。",
            exampleReading = "そうちょうのじいんはふかいせいじゃくにつつまれていた。",
            exampleTr = "Sabahın erken saatlerinde tapınak derin bir sükûnetle sarılıydı."
        ),
        VocabItem(
            id = "n1_2",
            level = JlptLevel.N1,
            category = VocabCategory.DAILY_LIFE,
            kanji = "趣",
            reading = "おもむき",
            romaji = "omomuki",
            meaningTr = "Zarif tat, estetik derinlik",
            partOfSpeechTr = "İsim",
            exampleJp = "古い石畳の路地には独特の趣がある。",
            exampleReading = "ふるいいしだたみのろじにはどくとくのおもむきがある。",
            exampleTr = "Eski taş döşeli ara sokakların kendine özgü bir zarafeti var."
        ),
        VocabItem(
            id = "n1_3",
            level = JlptLevel.N1,
            category = VocabCategory.DAILY_LIFE,
            kanji = "佇まい",
            reading = "たたずまい",
            romaji = "tatazumai",
            meaningTr = "Duruş, atmosfer, görünüm",
            partOfSpeechTr = "İsim",
            exampleJp = "木造の茶室の佇まいに心が引き込まれる。",
            exampleReading = "もくぞうのちゃしつのたたずまいにこころがひきこまれる。",
            exampleTr = "Ahşap çay odasının duruşu insanın ruhunu içine çekiyor."
        ),
        VocabItem(
            id = "n1_4",
            level = JlptLevel.N1,
            category = VocabCategory.VERBS,
            kanji = "培う",
            reading = "つちかう",
            romaji = "tsuchikau",
            meaningTr = "Geliştirmek, beslemek, yetiştirmek",
            partOfSpeechTr = "Fiil",
            exampleJp = "長い年月をかけて豊かな感性を培った。",
            exampleReading = "ながいねんげつをかけてゆたかなかんせいをつちかった。",
            exampleTr = "Uzun yıllar boyunca zengin bir duyarlılık geliştirdi."
        ),
        VocabItem(
            id = "n1_5",
            level = JlptLevel.N1,
            category = VocabCategory.VERBS,
            kanji = "貫く",
            reading = "つらぬく",
            romaji = "tsuranuku",
            meaningTr = "Sadık kalmak, sonuna dek sürdürmek",
            partOfSpeechTr = "Fiil",
            exampleJp = "困難な時も自分の信念を貫き通した。",
            exampleReading = "こんなんなときもじぶんのしんねんをつらぬきとおした。",
            exampleTr = "Zor zamanlarda bile kendi inancına sadık kaldı."
        ),
        VocabItem(
            id = "n1_6",
            level = JlptLevel.N1,
            category = VocabCategory.VERBS,
            kanji = "見極める",
            reading = "みきわめる",
            romaji = "mikiwameru",
            meaningTr = "Özünü kavramak, iyice ayırt etmek",
            partOfSpeechTr = "Fiil",
            exampleJp = "物事の本質を冷静に見極めることが重要だ。",
            exampleReading = "ものごとのほんしつをれいせいにみきわめることがじゅうようだ。",
            exampleTr = "Olayların özünü soğukkanlılıkla ayırt etmek önemlidir."
        ),
        VocabItem(
            id = "n1_7",
            level = JlptLevel.N1,
            category = VocabCategory.ADJECTIVES,
            kanji = "洗練された",
            reading = "せんれんされた",
            romaji = "senren sareta",
            meaningTr = "Rafine, incelikli, seçkin",
            partOfSpeechTr = "Sıfat",
            exampleJp = "簡潔で洗練された文章を書けるようになりたい。",
            exampleReading = "かんけつでせんれんされたぶんしょうをかけるようになりたい。",
            exampleTr = "Yalın ve incelikli metinler yazabilmek istiyorum."
        ),
        VocabItem(
            id = "n1_8",
            level = JlptLevel.N1,
            category = VocabCategory.ADJECTIVES,
            kanji = "緻密",
            reading = "ちみつ",
            romaji = "chimitsu",
            meaningTr = "Titiz, ince elenip sık dokunmuş",
            partOfSpeechTr = "Sıfat",
            exampleJp = "職人の緻密な技が器の細部に宿っている。",
            exampleReading = "しょくにんのちみつなわざがうつわのさいぶにやどっている。",
            exampleTr = "Zanaatkârın titiz ustalığı kabın en ince ayrıntısında yaşıyor."
        ),
        VocabItem(
            id = "n1_9",
            level = JlptLevel.N1,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "洞察",
            reading = "どうさつ",
            romaji = "dousatsu",
            meaningTr = "İçgörü, derin kavrayış",
            partOfSpeechTr = "İsim",
            exampleJp = "鋭い洞察によって課題の核心が明らかになった。",
            exampleReading = "するどいどうさつによってかだいのかくしんがあきらかになった。",
            exampleTr = "Keskin bir içgörü sayesinde sorunun özü netlik kazandı."
        ),
        VocabItem(
            id = "n1_10",
            level = JlptLevel.N1,
            category = VocabCategory.BUSINESS_ACADEMIC,
            kanji = "理念",
            reading = "りねん",
            romaji = "rinen",
            meaningTr = "İlke, felsefe, temel vizyon",
            partOfSpeechTr = "İsim",
            exampleJp = "持続可能な社会を築くという理念を共有している。",
            exampleReading = "じぞくかのうなしゃかいをきずくというりねんをきょうゆうしている。",
            exampleTr = "Sürdürülebilir bir toplum kurma ilkesini paylaşıyoruz."
        )
    )

    val writingCharacters: List<WritingCharacter>
        get() = WritingContent.hiragana + WritingContent.katakana + WritingContent.kanji

    val stories: List<ReadingStory>
        get() = ReadingContent.stories

    val quickPhrases: List<PhraseEntry> = listOf(
        PhraseEntry("p1", "こんにちは", "こんにちは", "konnichiwa", "Merhaba", "Günlük"),
        PhraseEntry("p2", "ありがとうございます", "ありがとうございます", "arigatou gozaimasu", "Çok teşekkür ederim", "Nezaket"),
        PhraseEntry("p3", "すみません", "すみません", "sumimasen", "Afedersiniz / Pardon", "Nezaket"),
        PhraseEntry("p4", "お元気ですか", "おげんきですか", "o-genki desu ka", "Nasılsınız?", "Sohbet"),
        PhraseEntry("p5", "お茶をください", "おちゃをください", "ocha o kudasai", "Lütfen çay alabilir miyim", "Kafe"),
        PhraseEntry("p6", "日本語を勉強しています", "にほんごをべんきょうしています", "nihongo o benkyou shite imasu", "Japonca çalışıyorum", "Öğrenme"),
        PhraseEntry("p7", "よろしくお願いします", "よろしくおねがいします", "yoroshiku onegaishimasu", "Memnun oldum / Rica ederim", "Tanışma"),
        PhraseEntry("p8", "また明日", "またあした", "mata ashita", "Yarın görüşürüz", "Vedalaşma")
    )

    val suggestedAiThemes: List<String> = listOf(
        "Seyahat",
        "Yemek",
        "Teknoloji",
        "Doğa",
        "Kültür & Sanat",
        "Alışveriş"
    )

    fun allVocabulary(customWords: List<VocabItem>): List<VocabItem> =
        customWords + vocabulary

    fun vocabularyFor(
        level: JlptLevel,
        customWords: List<VocabItem> = emptyList(),
        category: VocabCategory? = null
    ): List<VocabItem> = allVocabulary(customWords).filter { item ->
        item.level == level && (category == null || item.category == category)
    }
}
