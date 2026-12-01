package com.example.data

import com.example.model.JlptLevel
import com.example.model.ReadingStory
import com.example.model.StoryQuizQuestion
import com.example.model.StorySentence
import com.example.model.StoryToken

object ReadingContent {

    private fun t(
        surface: String,
        reading: String,
        romaji: String,
        meaningTr: String,
        roleTr: String
    ) = StoryToken(surface, reading, romaji, meaningTr, roleTr, isPunctuation = false)

    private fun p(mark: String) = StoryToken(mark, mark, "", "", "", isPunctuation = true)

    val stories: List<ReadingStory> = listOf(
        // ==================== N5 - Story 1 ====================
        ReadingStory(
            id = "story_n5_tea",
            level = JlptLevel.N5,
            titleJp = "朝のお茶",
            titleTr = "Sabah Çayı",
            summaryTr = "Güne serin sabah rüzgârı ve sıcak bir yeşil çayla başlamanın huzuru.",
            readMinutes = 2,
            sentences = listOf(
                StorySentence(
                    japanese = "朝、七時に起きます。",
                    reading = "あさ、しちじにおきます。",
                    turkish = "Sabah saat yedide uyanıyorum.",
                    tokens = listOf(
                        t("朝", "あさ", "asa", "Sabah", "İsim"),
                        p("、"),
                        t("七時", "しちじ", "shichiji", "Saat yedi", "Zaman ifadesi"),
                        t("に", "に", "ni", "-de / -da (zaman)", "Edat"),
                        t("起きます", "おきます", "okimasu", "Uyanmak", "Fiil (-masu)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "窓を開けると、涼しい風が入ります。",
                    reading = "まどをあけると、すずしいかぜがはいります。",
                    turkish = "Pencereyi açınca serin bir rüzgâr içeri giriyor.",
                    tokens = listOf(
                        t("窓", "まど", "mado", "Pencere", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("開けると", "あけると", "akeru to", "Açınca", "Fiil + koşul"),
                        p("、"),
                        t("涼しい", "すずしい", "suzushii", "Serin", "İ-Sıfatı"),
                        t("風", "かぜ", "kaze", "Rüzgâr", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("入ります", "はいります", "hairimasu", "İçeri girmek", "Fiil (-masu)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "台所で温かい緑茶を作ります。",
                    reading = "だいどころであたたかいりょくちゃをつくります。",
                    turkish = "Mutfakta sıcak yeşil çay demliyorum.",
                    tokens = listOf(
                        t("台所", "だいどころ", "daidokoro", "Mutfak", "İsim"),
                        t("で", "で", "de", "-de / -da (yer)", "Edat"),
                        t("温かい", "あたたかい", "atatakai", "Sıcak, ılık", "İ-Sıfatı"),
                        t("緑茶", "りょくちゃ", "ryokucha", "Yeşil çay", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("作ります", "つくります", "tsukurimasu", "Yapmak, hazırlamak", "Fiil (-masu)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "ゆっくりお茶を飲みながら、日本語のノートを開きます。",
                    reading = "ゆっくりおちゃをのみながら、にほんごのノートをひらきます。",
                    turkish = "Yavaşça çayımı yudumlarken Japonca defterimi açıyorum.",
                    tokens = listOf(
                        t("ゆっくり", "ゆっくり", "yukkuri", "Yavaşça, sakin sakin", "Zarf"),
                        t("お茶", "おちゃ", "ocha", "Çay", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("飲みながら", "のみながら", "nominagara", "İçerken", "Fiil (-nagara)"),
                        p("、"),
                        t("日本語", "にほんご", "nihongo", "Japonca", "İsim"),
                        t("の", "の", "no", "Tamlama eki", "Edat"),
                        t("ノート", "ノート", "nooto", "Defter", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("開きます", "ひらきます", "hirakimasu", "Açmak", "Fiil (-masu)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Anlatıcı sabah saat kaçta uyanıyor?",
                    options = listOf("Saat altıda", "Saat yedide", "Saat sekizde", "Saat dokuzda"),
                    correctIndex = 1,
                    explanationTr = "İlk cümlede '七時に起きます' (saat yedide uyanıyorum) deniyor."
                ),
                StoryQuizQuestion(
                    questionTr = "Anlatıcı mutfakta ne hazırlıyor?",
                    options = listOf("Sıcak kahve", "Soğuk su", "Sıcak yeşil çay", "Meyve suyu"),
                    correctIndex = 2,
                    explanationTr = "'温かい緑茶を作ります' ifadesi sıcak yeşil çay hazırladığını belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Çay içerken ne yapıyor?",
                    options = listOf("Televizyon izliyor", "Japonca defterini açıyor", "Dışarı çıkıyor", "Müzik dinliyor"),
                    correctIndex = 1,
                    explanationTr = "Son cümlede çayını içerken Japonca defterini açtığı anlatılıyor."
                )
            )
        ),

        // ==================== N5 - Story 2 ====================
        ReadingStory(
            id = "story_n5_bakery",
            level = JlptLevel.N5,
            titleJp = "駅のパン屋",
            titleTr = "İstasyondaki Fırın",
            summaryTr = "İstasyonun yanındaki fırından taze ekmek alıp arkadaşla paylaşma.",
            readMinutes = 2,
            sentences = listOf(
                StorySentence(
                    japanese = "駅の近くに小さいパン屋があります。",
                    reading = "えきのちかくにちいさいパンやがあります。",
                    turkish = "İstasyonun yakınında küçük bir fırın var.",
                    tokens = listOf(
                        t("駅", "えき", "eki", "İstasyon", "İsim"),
                        t("の", "の", "no", "Tamlama eki", "Edat"),
                        t("近く", "ちかく", "chikaku", "Yakın", "İsim"),
                        t("に", "に", "ni", "-de / -da", "Edat"),
                        t("小さい", "ちいさい", "chiisai", "Küçük", "İ-Sıfatı"),
                        t("パン屋", "パンや", "panya", "Fırın", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("あります", "あります", "arimasu", "Var olmak", "Fiil (-masu)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "毎朝とてもいい匂いがします。",
                    reading = "まいあさとてもいいにおいがします。",
                    turkish = "Her sabah çok güzel bir koku yayılıyor.",
                    tokens = listOf(
                        t("毎朝", "まいあさ", "maiasa", "Her sabah", "Zaman zarfı"),
                        t("とても", "とても", "totemo", "Çok", "Zarf"),
                        t("いい", "いい", "ii", "İyi, güzel", "İ-Sıfatı"),
                        t("匂い", "におい", "nioi", "Koku", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("します", "します", "shimasu", "Hissedilmek / gelmek", "Fiil (-masu)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "私はメロンパンを二つ買いました。",
                    reading = "わたしはメロンパンをふたつかいました。",
                    turkish = "İki tane melonpan aldım.",
                    tokens = listOf(
                        t("私", "わたし", "watashi", "Ben", "Zamir"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("メロンパン", "メロンパン", "meronpan", "Melonpan (tatlı Japon ekmeği)", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("二つ", "ふたつ", "futatsu", "İki adet", "Sayı"),
                        t("買いました", "かいました", "kaimashita", "Satın aldım", "Fiil (Geçmiş)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "一つは友達にあげます。",
                    reading = "ひとつはともだちにあげます。",
                    turkish = "Bir tanesini arkadaşıma vereceğim.",
                    tokens = listOf(
                        t("一つ", "ひとつ", "hitotsu", "Bir adet", "Sayı"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("友達", "ともだち", "tomodachi", "Arkadaş", "İsim"),
                        t("に", "に", "ni", "-e / -a", "Edat"),
                        t("あげます", "あげます", "agemasu", "Vermek", "Fiil (-masu)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Küçük fırın nerede bulunuyor?",
                    options = listOf("Parkın içinde", "İstasyonun yakınında", "Okulun karşısında", "Deniz kenarında"),
                    correctIndex = 1,
                    explanationTr = "'駅の近くに' ifadesi fırının istasyonun yakınında olduğunu söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Anlatıcı kaç tane melonpan satın aldı?",
                    options = listOf("Bir tane", "İki tane", "Üç tane", "Dört tane"),
                    correctIndex = 1,
                    explanationTr = "'二つ買いました' iki adet satın aldığını belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Ekmeğin bir tanesini kime verecek?",
                    options = listOf("Öğretmenine", "Kardeşine", "Arkadaşına", "Fırıncıya"),
                    correctIndex = 2,
                    explanationTr = "'友達にあげます' bir tanesini arkadaşına vereceğini ifade eder."
                )
            )
        ),

        // ==================== N5 - Story 3 ====================
        ReadingStory(
            id = "story_n5_park",
            level = JlptLevel.N5,
            titleJp = "公園の散歩",
            titleTr = "Parkta Yürüyüş",
            summaryTr = "Güneşli bir cumartesi günü parkta çiçekleri izleyip fotoğraf çekmek.",
            readMinutes = 2,
            sentences = listOf(
                StorySentence(
                    japanese = "土曜日はいい天気です。",
                    reading = "どようびはいいてんきです。",
                    turkish = "Cumartesi günü hava çok güzel.",
                    tokens = listOf(
                        t("土曜日", "どようび", "doyoubi", "Cumartesi", "İsim"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("いい", "いい", "ii", "İyi, güzel", "İ-Sıfatı"),
                        t("天気", "てんき", "tenki", "Hava durumu", "İsim"),
                        t("です", "です", "desu", "Olma fiili (kibar)", "Yardımcı fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "私は大きい公園を散歩します。",
                    reading = "わたしはおおきいこうえんをさんぽします。",
                    turkish = "Büyük parkta yürüyüş yapıyorum.",
                    tokens = listOf(
                        t("私", "わたし", "watashi", "Ben", "Zamir"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("大きい", "おおきい", "ookii", "Büyük", "İ-Sıfatı"),
                        t("公園", "こうえん", "kouen", "Park", "İsim"),
                        t("を", "を", "o", "İçinde (hareket alanı)", "Edat"),
                        t("散歩します", "さんぽします", "sanpo shimasu", "Yürüyüş yapmak", "Fiil (-masu)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "池の近くにきれいな花が咲いています。",
                    reading = "いけのちかくにきれいなはながさいています。",
                    turkish = "Göletin yakınında güzel çiçekler açmış.",
                    tokens = listOf(
                        t("池", "いけ", "ike", "Gölet", "İsim"),
                        t("の近く", "のちかく", "no chikaku", "Yakını", "İsim grubu"),
                        t("に", "に", "ni", "-de / -da", "Edat"),
                        t("きれいな", "きれいな", "kirei na", "Güzel, temiz", "Na-Sıfatı"),
                        t("花", "はな", "hana", "Çiçek", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("咲いています", "さいています", "saite imasu", "Açmış durumda", "Fiil (-te iru)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "カメラで写真を三枚撮りました。",
                    reading = "カメラでしゃしんをさんまいとりました。",
                    turkish = "Kamerayla üç tane fotoğraf çektim.",
                    tokens = listOf(
                        t("カメラ", "カメラ", "kamera", "Kamera", "İsim"),
                        t("で", "で", "de", "İle (araç)", "Edat"),
                        t("写真", "しゃしん", "shashin", "Fotoğraf", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("三枚", "さんまい", "sanmai", "Üç adet (düz nesne)", "Sayı"),
                        t("撮りました", "とりました", "torimashita", "Çektim", "Fiil (Geçmiş)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Anlatıcı hangi gün parkta yürüyüş yapıyor?",
                    options = listOf("Pazar", "Cumartesi", "Cuma", "Pazartesi"),
                    correctIndex = 1,
                    explanationTr = "'土曜日はいい天気です' olayın Cumartesi günü geçtiğini belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Güzel çiçekler nerede açmış?",
                    options = listOf("İstasyonun önünde", "Göletin yakınında", "Ev bahçesinde", "Okul kapısında"),
                    correctIndex = 1,
                    explanationTr = "'池の近くに' göletin yakınında çiçeklerin açtığını söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Anlatıcı kaç tane fotoğraf çekti?",
                    options = listOf("Bir tane", "İki tane", "Üç tane", "Beş tane"),
                    correctIndex = 2,
                    explanationTr = "'三枚撮りました' üç fotoğraf çektiğini ifade eder."
                )
            )
        ),

        // ==================== N4 - Story 1 ====================
        ReadingStory(
            id = "story_n4_kyoto",
            level = JlptLevel.N4,
            titleJp = "京都の雨の日",
            titleTr = "Kyoto'da Yağmurlu Bir Gün",
            summaryTr = "Yağmurla parlayan taş sokaklarda küçük bir kafeye sığınıp şehri izlemek.",
            readMinutes = 3,
            sentences = listOf(
                StorySentence(
                    japanese = "午後から静かな雨が降り始めました。",
                    reading = "ごごからしずかなあめがふりはじめました。",
                    turkish = "Öğleden sonra sakin bir yağmur yağmaya başladı.",
                    tokens = listOf(
                        t("午後", "ごご", "gogo", "Öğleden sonra", "İsim"),
                        t("から", "から", "kara", "-den itibaren", "Edat"),
                        t("静かな", "しずかな", "shizuka na", "Sakin, sessiz", "Na-Sıfatı"),
                        t("雨", "あめ", "ame", "Yağmur", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("降り始めました", "ふりはじめました", "furihajimemashita", "Yağmaya başladı", "Birleşik fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "古い石畳が雨に濡れてきれいに光っています。",
                    reading = "ふるいいしだたみがあめにぬれてきれいにひかっています。",
                    turkish = "Eski taş kaldırımlar yağmurla ıslanıp güzelce parlıyor.",
                    tokens = listOf(
                        t("古い", "ふるい", "furui", "Eski", "İ-Sıfatı"),
                        t("石畳", "いしだたみ", "ishidatami", "Taş kaldırım", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("雨に濡れて", "あめにぬれて", "ame ni nurete", "Yağmurla ıslanıp", "Fiil (-te)"),
                        t("きれいに", "きれいに", "kirei ni", "Güzelce", "Zarf"),
                        t("光っています", "ひかっています", "hikatte imasu", "Parlıyor", "Fiil (-te iru)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "小さな喫茶店に入って、窓のそばの席に座りました。",
                    reading = "ちいさなきっさてんにはいって、まどのそばのせきにすわりました。",
                    turkish = "Küçük bir kahve dükkanına girip pencere kenarındaki masaya oturdum.",
                    tokens = listOf(
                        t("小さな", "ちいさな", "chiisana", "Küçük", "Sıfat"),
                        t("喫茶店", "きっさてん", "kissaten", "Geleneksel kafe", "İsim"),
                        t("に", "に", "ni", "-e / -a", "Edat"),
                        t("入って", "はいって", "haitte", "Girip", "Fiil (-te)"),
                        p("、"),
                        t("窓のそば", "まどのそば", "mado no soba", "Pencere kenarı", "İsim tamlaması"),
                        t("の", "の", "no", "Tamlama eki", "Edat"),
                        t("席", "せき", "seki", "Yer, koltuk", "İsim"),
                        t("に", "に", "ni", "-e / -a", "Edat"),
                        t("座りました", "すわりました", "suwarimashita", "Oturdum", "Fiil (Geçmiş)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "外では傘をさした人がゆっくり歩いています。",
                    reading = "そとではかさをさしたひとがゆっくりあるいています。",
                    turkish = "Dışarıda şemsiye tutan insanlar yavaşça yürüyor.",
                    tokens = listOf(
                        t("外", "そと", "soto", "Dışarı", "İsim"),
                        t("では", "では", "de wa", "-de ise", "Edat"),
                        t("傘", "かさ", "kasa", "Şemsiye", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("さした", "さした", "sashita", "Açmış / tutan", "Fiil (Sıfatlaşmış)"),
                        t("人", "ひと", "hito", "İnsan", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("ゆっくり", "ゆっくり", "yukkuri", "Yavaşça", "Zarf"),
                        t("歩いています", "あるいています", "aruite imasu", "Yürüyor", "Fiil (-te iru)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Yağmur ne zaman yağmaya başladı?",
                    options = listOf("Sabah erken saatte", "Öğleden sonra", "Gece yarısı", "Akşamüstü"),
                    correctIndex = 1,
                    explanationTr = "'午後から静かな雨が降り始めました' öğleden sonra başladığını söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Anlatıcı kafede nereye oturdu?",
                    options = listOf("Kapı girişine", "Tezgâhın önüne", "Pencere kenarına", "Bahçeye"),
                    correctIndex = 2,
                    explanationTr = "'窓のそばの席' pencere kenarındaki masayı anlatır."
                ),
                StoryQuizQuestion(
                    questionTr = "Yağmurdan dolayı parlayan nedir?",
                    options = listOf("Ağaç yaprakları", "Eski taş kaldırımlar", "Çatı kiremitleri", "Büyük binalar"),
                    correctIndex = 1,
                    explanationTr = "'古い石畳' eski taş kaldırımların parladığını belirtir."
                )
            )
        ),

        // ==================== N4 - Story 2 ====================
        ReadingStory(
            id = "story_n4_catcafe",
            level = JlptLevel.N4,
            titleJp = "猫のいるカフェ",
            titleTr = "Kedili Kafe",
            summaryTr = "Hafta sonu sakin bir kafede uyuyan beyaz kediyle kitap okuma keyfi.",
            readMinutes = 3,
            sentences = listOf(
                StorySentence(
                    japanese = "日曜日に友達と新しいカフェへ行きました。",
                    reading = "にちようびにともだちとあたらしいカフェへいきました。",
                    turkish = "Pazar günü arkadaşımla yeni bir kafeye gittim.",
                    tokens = listOf(
                        t("日曜日", "にちようび", "nichiyoubi", "Pazar günü", "İsim"),
                        t("に", "に", "ni", "-de / -da", "Edat"),
                        t("友達", "ともだち", "tomodachi", "Arkadaş", "İsim"),
                        t("と", "と", "to", "İle", "Edat"),
                        t("新しい", "あたらしい", "atarashii", "Yeni", "İ-Sıfatı"),
                        t("カフェ", "カフェ", "kafe", "Kafe", "İsim"),
                        t("へ", "へ", "e", "-e / -a (yön)", "Edat"),
                        t("行きました", "いきました", "ikimashita", "Gittim", "Fiil (Geçmiş)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "店の隅で白い猫が気持ちよさそうに寝ていました。",
                    reading = "みせのすみでしろいねこがきもちよさそうにねていました。",
                    turkish = "Dükkanın köşesinde beyaz bir kedi huzurla uyuyordu.",
                    tokens = listOf(
                        t("店", "みせ", "mise", "Dükkan", "İsim"),
                        t("の", "の", "no", "Tamlama eki", "Edat"),
                        t("隅", "すみ", "sumi", "Köşe", "İsim"),
                        t("で", "で", "de", "-de / -da", "Edat"),
                        t("白い", "しろい", "shiroi", "Beyaz", "İ-Sıfatı"),
                        t("猫", "ねこ", "neko", "Kedi", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("気持ちよさそうに", "きもちよさそうに", "kimochi yosasou ni", "Huzurlu görünerek", "Zarf"),
                        t("寝ていました", "ねていました", "nete imashita", "Uyuyordu", "Fiil (Sürekli geçmiş)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "私達は抹茶ケーキを注文して、ゆっくり話しました。",
                    reading = "わたしたちはまっちゃケーキをちゅうもんして、ゆっくりはなしました。",
                    turkish = "Biz matcha keki sipariş edip sakin sakin sohbet ettik.",
                    tokens = listOf(
                        t("私達", "わたしたち", "watashitachi", "Biz", "Zamir"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("抹茶ケーキ", "まっちゃケーキ", "matcha keeki", "Matcha keki", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("注文して", "ちゅうもんして", "chuumon shite", "Sipariş edip", "Fiil (-te)"),
                        p("、"),
                        t("ゆっくり", "ゆっくり", "yukkuri", "Yavaşça, rahatça", "Zarf"),
                        t("話しました", "はなしました", "hanashimashita", "Konuştuk", "Fiil (Geçmiş)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Kafeye hangi gün gittiler?",
                    options = listOf("Cumartesi", "Pazar", "Cuma", "Pazartesi"),
                    correctIndex = 1,
                    explanationTr = "'日曜日に' ifadesi Pazar günü gittiklerini gösterir."
                ),
                StoryQuizQuestion(
                    questionTr = "Dükkanın köşesinde ne uyuyordu?",
                    options = listOf("Siyah bir köpek", "Beyaz bir kedi", "Turuncu bir kedi", "Küçük bir kuş"),
                    correctIndex = 1,
                    explanationTr = "'白い猫' beyaz bir kedinin uyuduğunu belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Kafede ne sipariş ettiler?",
                    options = listOf("Çikolatalı pasta", "Matcha keki", "Sıcak çorba", "Dondurma"),
                    correctIndex = 1,
                    explanationTr = "'抹茶ケーキを注文して' matcha keki sipariş ettiklerini söyler."
                )
            )
        ),

        // ==================== N4 - Story 3 ====================
        ReadingStory(
            id = "story_n4_festival",
            level = JlptLevel.N4,
            titleJp = "夏の夜祭り",
            titleTr = "Yaz Gece Festivali",
            summaryTr = "Yukata giyip fenerlerle aydınlanan yaz festivalinde havai fişekleri izlemek.",
            readMinutes = 3,
            sentences = listOf(
                StorySentence(
                    japanese = "八月の終わりに、町の神社で夏祭りがありました。",
                    reading = "はちがつのおわりに、まちのじんじゃでなつまつりがありました。",
                    turkish = "Ağustosun sonunda kasabadaki tapınakta yaz festivali yapıldı.",
                    tokens = listOf(
                        t("八月", "はちがつ", "hachigatsu", "Ağustos", "İsim"),
                        t("の終わり", "のおわり", "no owari", "Sonu", "İsim grubu"),
                        t("に", "に", "ni", "-de / -da", "Edat"),
                        p("、"),
                        t("神社", "じんじゃ", "jinja", "Şinto tapınağı", "İsim"),
                        t("で", "で", "de", "-de (etkinlik yeri)", "Edat"),
                        t("夏祭り", "なつまつり", "natsumatsuri", "Yaz festivali", "İsim"),
                        t("がありました", "がありました", "ga arimashita", "Yapıldı / vardı", "Fiil (Geçmiş)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "私は青い浴衣を着て、妹と一緒に出かけました。",
                    reading = "わたしはあおいゆかたをきて、いもうとといっしょにでかけました。",
                    turkish = "Mavi yukata giyip kız kardeşimle birlikte dışarı çıktım.",
                    tokens = listOf(
                        t("私", "わたし", "watashi", "Ben", "Zamir"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("青い", "あおい", "aoi", "Mavi", "İ-Sıfatı"),
                        t("浴衣", "ゆかた", "yukata", "Yazlık geleneksel kimono", "İsim"),
                        t("を着て", "をきて", "o kite", "Giyip", "Fiil (-te)"),
                        p("、"),
                        t("妹", "いもうと", "imouto", "Küçük kız kardeş", "İsim"),
                        t("と一緒に", "といっしょに", "to issho ni", "İle birlikte", "İfade"),
                        t("出かけました", "でかけました", "dekakemashita", "Dışarı çıktım", "Fiil (Geçmiş)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "夜空に大きな花火が上がったとき、みんな拍手しました。",
                    reading = "よぞらにおおきなはなびがあがったとき、みんなはくしゅしました。",
                    turkish = "Gece gökyüzünde büyük havai fişekler patladığında herkes alkışladı.",
                    tokens = listOf(
                        t("夜空", "よぞら", "yozora", "Gece gökyüzü", "İsim"),
                        t("に", "に", "ni", "-de / -e", "Edat"),
                        t("大きな", "おおきな", "ookina", "Büyük", "Sıfat"),
                        t("花火", "はなび", "hanabi", "Havai fişek", "İsim"),
                        t("が上がったとき", "があがったとき", "ga agatta toki", "Yükseldiğinde", "Zaman kalıbı"),
                        p("、"),
                        t("みんな", "みんな", "minna", "Herkes", "Zamir"),
                        t("拍手しました", "はくしゅしました", "hakushu shimashita", "Alkışladı", "Fiil (Geçmiş)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Yaz festivali nerede düzenlendi?",
                    options = listOf("Sahil kenarında", "Kasabadaki tapınakta", "Büyük okul bahçesinde", "İstasyon meydanında"),
                    correctIndex = 1,
                    explanationTr = "'町の神社で夏祭りがありました' festivalin kasabadaki tapınakta olduğunu söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Anlatıcı festivale kiminle gitti?",
                    options = listOf("Öğretmeniyle", "Küçük kız kardeşiyle", "Abisiyle", "Tek başına"),
                    correctIndex = 1,
                    explanationTr = "'妹と一緒に出かけました' küçük kız kardeşiyle birlikte gittiğini belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Gökyüzünde havai fişekler yükselince insanlar ne yaptı?",
                    options = listOf("Şarkı söyledi", "Alkışladı", "Fotoğraf sildi", "Eve döndü"),
                    correctIndex = 1,
                    explanationTr = "'みんな拍手しました' herkesin alkışladığını anlatır."
                )
            )
        ),

        // ==================== N3 - Story 1 ====================
        ReadingStory(
            id = "story_n3_bookshop",
            level = JlptLevel.N3,
            titleJp = "小さな本屋",
            titleTr = "Köşedeki Küçük Kitapçı",
            summaryTr = "Ahşap raflar ve kağıt kokusu arasında yaşlı kitapçıyla kısa ama sıcak bir sohbet.",
            readMinutes = 4,
            sentences = listOf(
                StorySentence(
                    japanese = "駅の近くに、木の棚が並ぶ小さな本屋があります。",
                    reading = "えきのちかくに、きのたながならぶちいさなほんやがあります。",
                    turkish = "İstasyonun yakınında ahşap rafların sıralandığı küçük bir kitapçı var.",
                    tokens = listOf(
                        t("駅の近く", "えきのちかく", "eki no chikaku", "İstasyon yakını", "İsim tamlaması"),
                        t("に", "に", "ni", "-de / -da", "Edat"),
                        p("、"),
                        t("木の棚", "きのたな", "ki no tana", "Ahşap raf", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("並ぶ", "ならぶ", "narabu", "Sıralanan", "Fiil (Sıfatlaşmış)"),
                        t("小さな", "ちいさな", "chiisana", "Küçük", "Sıfat"),
                        t("本屋", "ほんや", "honya", "Kitapçı", "İsim"),
                        t("があります", "があります", "ga arimasu", "Var", "Fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "そこに入るといつも紙の優しい香りがします。",
                    reading = "そこにはいるといつもかみのやさしいかおりがします。",
                    turkish = "Oraya her girdiğimde yumuşak bir kağıt kokusu karşılar.",
                    tokens = listOf(
                        t("そこ", "そこ", "soko", "Orası", "Zamir"),
                        t("に入る", "にはいる", "ni hairu", "Girmek", "Fiil"),
                        t("と", "と", "to", "-dığında", "Bağlaç"),
                        t("いつも", "いつも", "itsumo", "Her zaman", "Zarf"),
                        t("紙", "かみ", "kami", "Kağıt", "İsim"),
                        t("の", "の", "no", "Tamlama eki", "Edat"),
                        t("優しい", "やさしい", "yasashii", "Yumuşak, nazik", "İ-Sıfatı"),
                        t("香り", "かおり", "kaori", "Hoş koku, rayiha", "İsim"),
                        t("がします", "がします", "ga shimasu", "Hissedilir", "Fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "店主のおじいさんは「ゆっくり選んでくださいね」と穏やかに微笑みました。",
                    reading = "てんしゅのおじいさんは「ゆっくりえらんでくださいね」とおだやかにほほえみました。",
                    turkish = "Kitapçının yaşlı sahibi 'Lütfen acele etmeden seçin' diyerek huzurla gülümsedi.",
                    tokens = listOf(
                        t("店主", "てんしゅ", "tenshu", "Dükkan sahibi", "İsim"),
                        t("のおじいさん", "のおじいさん", "no ojiisan", "Yaşlı bey", "İsim"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        p("「"),
                        t("ゆっくり", "ゆっくり", "yukkuri", "Yavaşça, acele etmeden", "Zarf"),
                        t("選んでくださいね", "えらんでくださいね", "erande kudasai ne", "Lütfen seçin", "Rica formu"),
                        p("」"),
                        t("と", "と", "to", "Alıntı eki", "Edat"),
                        t("穏やかに", "おだやかに", "odayaka ni", "Sakin ve huzurla", "Zarf"),
                        t("微笑みました", "ほほえみました", "hohoemimashita", "Gülümsedi", "Fiil (Geçmiş)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Kitapçının rafları hangi malzemeden yapılmıştır?",
                    options = listOf("Metal", "Cam", "Ahşap", "Taş"),
                    correctIndex = 2,
                    explanationTr = "'木の棚' ahşap raflar anlamına gelir."
                ),
                StoryQuizQuestion(
                    questionTr = "İçeri girince hangi koku hissediliyor?",
                    options = listOf("Kahve kokusu", "Yumuşak kağıt kokusu", "Yağmur kokusu", "Çiçek kokusu"),
                    correctIndex = 1,
                    explanationTr = "'紙の優しい香り' yumuşak kağıt kokusunu anlatır."
                ),
                StoryQuizQuestion(
                    questionTr = "Dükkan sahibi müşteriye nasıl davrandı?",
                    options = listOf("Acele etmesini söyledi", "Huzurla gülümseyip rahatça seçmesini söyledi", "Bir kitap önerdi", "Hiç konuşmadı"),
                    correctIndex = 1,
                    explanationTr = "Yaşlı kitapçı sakin bir gülümsemeyle rahatça seçmesini söyledi."
                )
            )
        ),

        // ==================== N3 - Story 2 ====================
        ReadingStory(
            id = "story_n3_umbrella",
            level = JlptLevel.N3,
            titleJp = "電車の忘れ物",
            titleTr = "Trende Unutulan Şemsiye",
            summaryTr = "İstasyonda kayıp eşya bürosunda beklenmedik bir nezaketle karşılaşmak.",
            readMinutes = 4,
            sentences = listOf(
                StorySentence(
                    japanese = "昨日、帰宅する途中で電車に青い傘を忘れてしまいました。",
                    reading = "きのう、きたくするとちゅうででんしゃにあおいかさをわすれてしまいました。",
                    turkish = "Dün eve dönerken trende mavi şemsiyemi unuttum.",
                    tokens = listOf(
                        t("昨日", "きのう", "kinou", "Dün", "Zaman zarfı"),
                        p("、"),
                        t("帰宅する", "きたくする", "kitaku suru", "Eve dönmek", "Fiil"),
                        t("途中で", "とちゅうで", "tochuu de", "Yoldayken / sırasında", "İfade"),
                        t("電車", "でんしゃ", "densha", "Tren", "İsim"),
                        t("に", "に", "ni", "-de / içine", "Edat"),
                        t("青い", "あおい", "aoi", "Mavi", "İ-Sıfatı"),
                        t("傘", "かさ", "kasa", "Şemsiye", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("忘れてしまいました", "わすれてしまいました", "wasurete shimaimashita", "Unutuverdim", "Fiil (-te shimau)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "今朝、駅の窓口で確認すると、誰かが届けてくれていました。",
                    reading = "けさ、えきのまどぐちでかくにんすると、だれかがとどけてくれていました。",
                    turkish = "Bu sabah istasyon gişesinde kontrol edince birisinin teslim ettiğini öğrendim.",
                    tokens = listOf(
                        t("今朝", "けさ", "kesa", "Bu sabah", "Zaman zarfı"),
                        p("、"),
                        t("窓口", "まどぐち", "madoguchi", "Gişe, danışma", "İsim"),
                        t("で", "で", "de", "-de / -da", "Edat"),
                        t("確認すると", "かくにんすると", "kakunin suru to", "Kontrol edince", "Fiil + koşul"),
                        p("、"),
                        t("誰か", "だれか", "dareka", "Birisi", "Zamir"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("届けてくれていました", "とどけてくれていました", "todokete kurete imashita", "Teslim etmişti", "Fiil (-te kureru)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "見知らぬ人の親切さに触れて、心が温かくなりました。",
                    reading = "みしらぬひとのしんせつさにふれて、こころがあたたかくなりました。",
                    turkish = "Tanımadığım birinin nezaketini hissedince içim ısındı.",
                    tokens = listOf(
                        t("見知らぬ", "みしらぬ", "mishiranu", "Tanımadık, yabancı", "Sıfat"),
                        t("人", "ひと", "hito", "Kişi", "İsim"),
                        t("の", "の", "no", "Tamlama eki", "Edat"),
                        t("親切さ", "しんせつさ", "shinsetsusa", "Nezaket, iyilik", "İsim"),
                        t("に触れて", "にふれて", "ni furete", "Hissedince / dokununca", "Fiil (-te)"),
                        p("、"),
                        t("心", "こころ", "kokoro", "Kalp, iç", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("温かくなりました", "あたたかくなりました", "atatakaku narimashita", "Isındı", "Fiil (Değişim)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Anlatıcı trende neyini unuttu?",
                    options = listOf("Siyah çantasını", "Mavi şemsiyesini", "Kitabını", "Gözlüğünü"),
                    correctIndex = 1,
                    explanationTr = "'青い傘を忘れてしまいました' mavi şemsiyesini unuttuğunu belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Şemsiyeyi nerede sordu?",
                    options = listOf("Polis merkezinde", "İstasyon gişesinde", "Otobüste", "İş yerinde"),
                    correctIndex = 1,
                    explanationTr = "'駅の窓口で確認すると' istasyon gişesinde sorduğunu söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Şemsiyesinin bulunduğunu öğrenince ne hissetti?",
                    options = listOf("Şaşırdı ve üzüldü", "İçi ısındı, mutlu oldu", "Öfkelendi", "Endişelendi"),
                    correctIndex = 1,
                    explanationTr = "'心が温かくなりました' kalbinin ısındığını ifade eder."
                )
            )
        ),

        // ==================== N3 - Story 3 ====================
        ReadingStory(
            id = "story_n3_letter",
            level = JlptLevel.N3,
            titleJp = "手書きの手紙",
            titleTr = "El Yazısı Mektup",
            summaryTr = "Mesajlaşma çağında kırsaldaki büyükanneden gelen el yazısı mektubun sıcaklığı.",
            readMinutes = 4,
            sentences = listOf(
                StorySentence(
                    japanese = "最近はスマホで簡単に連絡できるが、先週久しぶりに手紙が届いた。",
                    reading = "さいきんはスマホでかんたんにれんらくできるが、せんしゅうひさしぶりにてがみがとどいた。",
                    turkish = "Son zamanlarda telefonla kolayca haberleşilebiliyor ama geçen hafta uzun zamandır ilk kez bir mektup geldi.",
                    tokens = listOf(
                        t("最近", "さいきん", "saikin", "Son zamanlarda", "Zaman zarfı"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("簡単に", "かんたんに", "kantan ni", "Kolayca", "Zarf"),
                        t("連絡できるが", "れんらくできるが", "renraku dekiru ga", "Haberleşilebiliyor ama", "Fiil + bağlaç"),
                        p("、"),
                        t("久しぶりに", "ひさしぶりに", "hisashiburi ni", "Uzun bir aradan sonra", "İfade"),
                        t("手紙", "てがみ", "tegami", "Mektup", "İsim"),
                        t("が届いた", "がとどいた", "ga todoita", "Ulaştı, geldi", "Fiil (Geçmiş)"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "差出人は田舎に住んでいる祖母で、丁寧な文字で季節の挨拶が書かれていた。",
                    reading = "さしだしにんはいなかにすんでいるそぼで、ていねいなもじできせつのあいさつがかかれていた。",
                    turkish = "Gönderen kırsalda yaşayan büyükannemdi; özenli bir el yazısıyla mevsim selamları yazmıştı.",
                    tokens = listOf(
                        t("差出人", "さしだしにん", "sashidashinin", "Gönderici", "İsim"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("田舎", "いなか", "inaka", "Kırsal, memleket", "İsim"),
                        t("に住んでいる", "にすんでいる", "ni sunde iru", "Yaşayan", "Fiil (-te iru)"),
                        t("祖母", "そぼ", "sobo", "Büyükanne", "İsim"),
                        t("で", "で", "de", "Olup", "Bağlama"),
                        p("、"),
                        t("丁寧な文字", "ていねいなもじ", "teinei na moji", "Özenli yazı", "İsim grubu"),
                        t("で", "で", "de", "İle", "Edat"),
                        t("挨拶", "あいさつ", "aisatsu", "Selamlama, hal hatır", "İsim"),
                        t("が書かれていた", "がかかれていた", "ga kakarete ita", "Yazılmıştı", "Edilgen geçmiş"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "封筒を開けた瞬間、懐かしい気持ちになり、すぐに返事を書くことにした。",
                    reading = "ふうとうをあけたしゅんかん、なつかしいきもちになり、すぐにへんじをかくことにした。",
                    turkish = "Zarfı açtığım anda içimi özlem kapladı ve hemen cevap yazmaya karar verdim.",
                    tokens = listOf(
                        t("封筒", "ふうとう", "fuutou", "Zarf", "İsim"),
                        t("を開けた瞬間", "をあけたしゅんかん", "o aketa shunkan", "Açtığım anda", "Zaman ifadesi"),
                        p("、"),
                        t("懐かしい", "なつかしい", "natsukashii", "Özlem uyandıran, nostaljik", "İ-Sıfatı"),
                        t("気持ちになり", "きもちになり", "kimochi ni nari", "Duygusuna kapılıp", "Fiil"),
                        p("、"),
                        t("すぐに", "すぐに", "sugu ni", "Hemen", "Zarf"),
                        t("返事", "へんじ", "henji", "Cevap, yanıt", "İsim"),
                        t("を書くことにした", "をかくことにした", "o kaku koto ni shita", "Yazmaya karar verdim", "N3 kalıp"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Mektubu gönderen kişi kimdir?",
                    options = listOf("Eski bir sınıf arkadaşı", "Kırsalda yaşayan büyükannesi", "Japonca öğretmeni", "Komşusu"),
                    correctIndex = 1,
                    explanationTr = "'差出人は田舎に住んでいる祖母' göndericinin kırsalda yaşayan büyükannesi olduğunu belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Mektupta ne yazıyordu?",
                    options = listOf("Yemek tarifi", "Özenli yazıyla mevsim selamları", "İş teklifi", "Alışveriş listesi"),
                    correctIndex = 1,
                    explanationTr = "'丁寧な文字で季節の挨拶が書かれていた' özenli yazıyla mevsim selamları yazıldığını söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Anlatıcı zarfı açtıktan sonra ne yapmaya karar verdi?",
                    options = listOf("Telefonla aramaya", "Hemen cevap mektubu yazmaya", "Fotoğraf göndermeye", "Mektubu saklayıp beklemeye"),
                    correctIndex = 1,
                    explanationTr = "'すぐに返事を書くことにした' hemen cevap yazmaya karar verdiğini ifade eder."
                )
            )
        ),

        // ==================== N2 - Story 1 ====================
        ReadingStory(
            id = "story_n2_seasons",
            level = JlptLevel.N2,
            titleJp = "季節の色",
            titleTr = "Mevsimlerin Rengi",
            summaryTr = "Japon dilinde mevsimlerin geçişini yansıtan zarif renkler ve doğa uyumu.",
            readMinutes = 5,
            sentences = listOf(
                StorySentence(
                    japanese = "日本の言葉には、季節の移ろいを繊細に表す表現が多く残っています。",
                    reading = "にほんのことばには、きせつのうつろいをせんさいにあらわすひょうげんがおおくのこっています。",
                    turkish = "Japoncada mevsimlerin geçişini incelikle anlatan pek çok ifade yaşamaya devam eder.",
                    tokens = listOf(
                        t("日本の言葉", "にほんのことば", "nihon no kotoba", "Japonca kelimeler", "İsim grubu"),
                        t("には", "には", "ni wa", "-de ise", "Edat"),
                        p("、"),
                        t("季節", "きせつ", "kisetsu", "Mevsim", "İsim"),
                        t("の", "の", "no", "Tamlama eki", "Edat"),
                        t("移ろい", "うつろい", "utsuroi", "Geçiş, değişim", "İsim"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("繊細に", "せんさいに", "sensai ni", "İncelikle, hassasça", "Zarf"),
                        t("表す", "あらわす", "arawasu", "İfade eden", "Fiil"),
                        t("表現", "ひょうげん", "hyougen", "İfade, anlatım", "İsim"),
                        t("が多く残っています", "がおおくのこっています", "ga ooku nokotte imasu", "Çokça kalmıştır", "Fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "春の桜色から秋の紅葉まで、自然との調和が暮らしのリズムを形作っています。",
                    reading = "はるのさくらいろからあきのもみじまで、しぜんとのちょうわがくらしのリズムをかたちづくっています。",
                    turkish = "Baharın kiraz çiçeği pembesinden sonbaharın kızıl yapraklarına kadar doğayla uyum, yaşamın ritmini şekillendirir.",
                    tokens = listOf(
                        t("桜色", "さくらいろ", "sakurairo", "Kiraz çiçeği pembesi", "İsim"),
                        t("から", "から", "kara", "-den", "Edat"),
                        t("紅葉", "もみじ", "momiji", "Sonbahar kızıl yaprakları", "İsim"),
                        t("まで", "まで", "made", "-e kadar", "Edat"),
                        p("、"),
                        t("自然", "しぜん", "shizen", "Doğa", "İsim"),
                        t("との", "との", "to no", "İle olan", "Edat"),
                        t("調和", "ちょうわ", "chouwa", "Uyum, ahenk", "İsim"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("暮らし", "くらし", "kurashi", "Günlük yaşam", "İsim"),
                        t("のリズム", "のリズム", "no rizumu", "Ritmi", "İsim"),
                        t("を形作っています", "をかたちづくっています", "o katachizukutte imasu", "Şekillendiriyor", "Fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "日常の小さな変化に気づくことで、同じ道も鮮やかに見えてきます。",
                    reading = "にちじょうのちいさなへんかにきづくことで、おなじみちもあざやかにみえてきます。",
                    turkish = "Günlük hayattaki küçük değişimleri fark ettikçe aynı yol bile daha canlı görünmeye başlar.",
                    tokens = listOf(
                        t("日常", "にちじょう", "nichijou", "Günlük yaşam", "İsim"),
                        t("の", "の", "no", "Tamlama eki", "Edat"),
                        t("変化", "へんか", "henka", "Değişim", "İsim"),
                        t("に気づくことで", "にきづくことで", "ni kizuku koto de", "Fark ederek", "Dilbilgisi kalıbı"),
                        p("、"),
                        t("同じ道", "おなじみち", "onaji michi", "Aynı yol", "İsim"),
                        t("も", "も", "mo", "Bile, de", "Edat"),
                        t("鮮やかに", "あざやかに", "azayaka ni", "Canlı ve berrak biçimde", "Zarf"),
                        t("見えてきます", "みえてきます", "miete kimasu", "Görünmeye başlar", "Fiil (-te kuru)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Metne göre Japoncada pek çok ifade neyi incelikle anlatır?",
                    options = listOf("Şehir mimarisini", "Mevsimlerin geçişini", "Modern teknolojiyi", "Deniz yolculuklarını"),
                    correctIndex = 1,
                    explanationTr = "'季節の移ろいを繊細に表す' mevsimlerin geçişini incelikle ifade ettiğini söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Yaşamın ritmini şekillendiren temel unsur nedir?",
                    options = listOf("Hızlı ulaşım", "Doğayla uyum", "İş toplantıları", "Büyük binalar"),
                    correctIndex = 1,
                    explanationTr = "'自然との調和が暮らしのリズムを形作っています' doğayla uyumun yaşam ritmini şekillendirdiğini belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Günlük hayattaki küçük değişimleri fark etmek neyi sağlar?",
                    options = listOf("Daha hızlı yürümeyi", "Aynı yolun bile daha canlı görünmesini", "Daha az uyumayı", "Yeni bir şehre taşınmayı"),
                    correctIndex = 1,
                    explanationTr = "Son cümlede aynı yolun bile canlı görünmeye başladığı ifade edilir."
                )
            )
        ),

        // ==================== N2 - Story 2 ====================
        ReadingStory(
            id = "story_n2_library",
            level = JlptLevel.N2,
            titleJp = "夜の図書館",
            titleTr = "Gece Kütüphanesi",
            summaryTr = "İş çıkışı uğranan sakin bir kütüphanede sayfaların arasında zihni dinlendirmek.",
            readMinutes = 5,
            sentences = listOf(
                StorySentence(
                    japanese = "仕事が終わった後、駅のそばにある図書館へ立ち寄るのが習慣になっている。",
                    reading = "しごとがおわったあと、えきのそばにあるとしょかんへたちよるのがしゅうかんになっている。",
                    turkish = "İş bittikten sonra istasyonun yanındaki kütüphaneye uğramak alışkanlığım oldu.",
                    tokens = listOf(
                        t("仕事", "しごと", "shigoto", "İş", "İsim"),
                        t("が終わった後", "がおわったあと", "ga owatta ato", "Bittikten sonra", "Zaman kalıbı"),
                        p("、"),
                        t("図書館", "としょかん", "toshokan", "Kütüphane", "İsim"),
                        t("へ", "へ", "e", "-e / -a", "Edat"),
                        t("立ち寄る", "たちよる", "tachiyoru", "Uğramak", "Fiil"),
                        t("のが", "のが", "no ga", "-mesi (adlaştırma)", "Dilbilgisi"),
                        t("習慣", "しゅうかん", "shuukan", "Alışkanlık", "İsim"),
                        t("になっている", "になっている", "ni natte iru", "Haline gelmiş", "Kalıp"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "照明の落ち着いた閲覧室では、ページをめくる音だけが静かに響く。",
                    reading = "しょうめいのおちついたえつらんしつでは、ページをめくるおとだけがしずかにひびく。",
                    turkish = "Işıkları dingin okuma salonunda yalnızca sayfa çevirme sesi sessizce yankılanır.",
                    tokens = listOf(
                        t("照明", "しょうめい", "shoumei", "Aydınlatma", "İsim"),
                        t("の落ち着いた", "のおちついた", "no ochitsuita", "Dingin, yumuşak", "Sıfatlaşmış fiil"),
                        t("閲覧室", "えつらんしつ", "etsuranshitsu", "Okuma salonu", "İsim"),
                        t("では", "では", "de wa", "-de", "Edat"),
                        p("、"),
                        t("ページをめくる", "ページをめくる", "peeji o mekuru", "Sayfa çevirmek", "Fiil grubu"),
                        t("音だけ", "おとだけ", "oto dake", "Sadece sesi", "İsim + edat"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("静かに響く", "しずかにひびく", "shizuka ni hibiku", "Sessizce yankılanır", "Fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "一日の疲れが少しずつほどけ、穏やかな余韻を抱えて家路につく。",
                    reading = "いちにちのつかれがすこしずつほどけ、おだやかなよいんをかかえていえじにつく。",
                    turkish = "Günün yorgunluğu yavaş yavaş çözülür, sakin bir huzur hissiyle eve doğru yola çıkarım.",
                    tokens = listOf(
                        t("一日の疲れ", "いちにちのつかれ", "ichinichi no tsukare", "Günün yorgunluğu", "İsim grubu"),
                        t("が", "が", "ga", "Özne eki", "Edat"),
                        t("ほどけ", "ほどけ", "hodoke", "Çözülüp", "Fiil (Bağlama)"),
                        p("、"),
                        t("穏やかな", "おだやかな", "odayaka na", "Sakin, huzurlu", "Na-Sıfatı"),
                        t("余韻", "よいん", "yoin", "Geride kalan hoş his", "İsim"),
                        t("を抱えて", "をかかえて", "o kakaete", "Taşıyarak", "Fiil (-te)"),
                        t("家路につく", "いえじにつく", "ieji ni tsuku", "Eve doğru yola çıkmak", "Deyim"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Anlatıcı kütüphaneye ne zaman uğruyor?",
                    options = listOf("Sabah işe gitmeden önce", "Öğle tatilinde", "İş bittikten sonra", "Sadece tatil günlerinde"),
                    correctIndex = 2,
                    explanationTr = "'仕事が終わった後' iş bittikten sonra uğradığını belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Okuma salonunda yalnızca hangi ses duyuluyor?",
                    options = listOf("Klavye sesi", "Yağmur sesi", "Sayfa çevirme sesi", "Tren sesi"),
                    correctIndex = 2,
                    explanationTr = "'ページをめくる音だけ' yalnızca sayfa çevirme sesinin yankılandığını söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Kütüphanede zaman geçirmek anlatıcıya nasıl etki ediyor?",
                    options = listOf("Uykusunu kaçırıyor", "Günün yorgunluğunu yavaşça gideriyor", "Stresini artırıyor", "Acıkmasına sebep oluyor"),
                    correctIndex = 1,
                    explanationTr = "'一日の疲れが少しずつほどけ' günün yorgunluğunun yavaşça çözüldüğünü anlatır."
                )
            )
        ),

        // ==================== N2 - Story 3 ====================
        ReadingStory(
            id = "story_n2_craft_tea",
            level = JlptLevel.N2,
            titleJp = "急須で淹れる時間",
            titleTr = "Kyusu ile Çay Demleme Zamanı",
            summaryTr = "Yoğun çalışma temposunda geleneksel demlikle çay hazırlayarak zihne ferahlık katmak.",
            readMinutes = 5,
            sentences = listOf(
                StorySentence(
                    japanese = "忙しい毎日ほど、意識して心に余裕を作ることが大切だと感じる。",
                    reading = "いそがしいまいにちほど、いしきしてこころによゆうをつくることがたいせつだとかんじる。",
                    turkish = "Günler ne kadar yoğun geçerse, bilinçli olarak zihinde ferahlık yaratmanın o kadar önemli olduğunu hissediyorum.",
                    tokens = listOf(
                        t("忙しい毎日ほど", "いそがしいまいにちほど", "isogashii mainichi hodo", "Yoğun günler arttıkça", "N2 kalıp (~hodo)"),
                        p("、"),
                        t("意識して", "いしきして", "ishiki shite", "Bilinçli olarak", "Fiil (-te)"),
                        t("余裕", "よゆう", "yoyuu", "Ferahlık, zaman/zihin genişliği", "İsim"),
                        t("を作ることが", "をつくることが", "o tsukuru koto ga", "Yaratmak", "Adlaştırma"),
                        t("大切だと感じる", "たいせつだとかんじる", "taisetsu da to kanjiru", "Önemli olduğunu hissediyorum", "Fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "お湯の温度を少し冷ましてから急須に注ぐと、茶葉の甘みが引き立つ。",
                    reading = "おゆのおんどをすこしさましてからきゅうすにそそぐと、ちゃばのあまみがひきたつ。",
                    turkish = "Sıcak suyun derecesini biraz düşürüp kyusu demliğine dökünce çay yapraklarının tatlı aroması ortaya çıkar.",
                    tokens = listOf(
                        t("お湯の温度", "おゆのおんど", "oyu no ondo", "Sıcak suyun derecesi", "İsim grubu"),
                        t("を冷ましてから", "をさましてから", "o samashite kara", "Soğuttuktan sonra", "Fiil (-te kara)"),
                        t("急須", "きゅうす", "kyuusu", "Yan saplı Japon çaydanlığı", "İsim"),
                        t("に注ぐと", "にそそぐと", "ni sosogu to", "İçine dökünce", "Fiil + koşul"),
                        p("、"),
                        t("茶葉", "ちゃば", "chaba", "Çay yaprağı", "İsim"),
                        t("の甘み", "のあまみ", "no amami", "Tatlı aroması", "İsim"),
                        t("が引き立つ", "がひきたつ", "ga hikitatsu", "Öne çıkar, belirginleşir", "Fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "わずか五分の工夫で、午後の作業にも驚くほど集中できるようになった。",
                    reading = "わずかごふんのくふうで、ごごのさぎょうにもおどろくほどしゅうちゅうできるようになった。",
                    turkish = "Yalnızca beş dakikalık bu küçük özen sayesinde öğleden sonraki işlerime şaşırtıcı derecede odaklanabilir oldum.",
                    tokens = listOf(
                        t("わずか五分", "わずかごふん", "wazuka gofun", "Yalnızca beş dakika", "İfade"),
                        t("の工夫で", "のくふうで", "no kufuu de", "Küçük yöntem/özen sayesinde", "İsim + edat"),
                        p("、"),
                        t("午後の作業", "ごごのさぎょう", "gogo no sagyou", "Öğleden sonraki çalışma", "İsim grubu"),
                        t("にも", "にも", "ni mo", "-e de", "Edat"),
                        t("驚くほど", "おどろくほど", "odoroku hodo", "Şaşırtıcı derecede", "N2 kalıp"),
                        t("集中できるようになった", "しゅうちゅうできるようになった", "shuuchuu dekiru you ni natta", "Odaklanabilir hale geldim", "Değişim kalıbı"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Anlatıcı yoğun günlerde neyin daha önemli olduğunu düşünüyor?",
                    options = listOf("Daha hızlı yemek yemenin", "Bilinçli olarak zihinde ferahlık yaratmanın", "Geç saatlere kadar çalışmanın", "Daha çok kahve içmenin"),
                    correctIndex = 1,
                    explanationTr = "'意識して心に余裕を作ることが大切' bilinçli olarak zihinde ferahlık yaratmanın önemini vurgular."
                ),
                StoryQuizQuestion(
                    questionTr = "Çay yapraklarının tatlı aromasını ortaya çıkarmak için ne yapılıyor?",
                    options = listOf("Kaynar su hemen dökülüyor", "Suyun sıcaklığı biraz düşürülüp demliğe dökülüyor", "Şeker ekleniyor", "Soğuk buz konuyor"),
                    correctIndex = 1,
                    explanationTr = "'お湯の温度を少し冷ましてから急須に注ぐ' suyun sıcaklığını biraz düşürmeyi anlatır."
                ),
                StoryQuizQuestion(
                    questionTr = "Bu beş dakikalık alışkanlık öğleden sonrayı nasıl etkiledi?",
                    options = listOf("Uykusunu getirdi", "İşlerine şaşırtıcı derecede odaklanmasını sağladı", "Zaman kaybı yarattı", "Hiçbir değişiklik olmadı"),
                    correctIndex = 1,
                    explanationTr = "Son cümlede öğleden sonraki çalışmaya şaşırtıcı ölçüde odaklanabildiği belirtilir."
                )
            )
        ),

        // ==================== N1 - Story 1 ====================
        ReadingStory(
            id = "story_n1_silence",
            level = JlptLevel.N1,
            titleJp = "静寂の美学",
            titleTr = "Sessizliğin Estetiği",
            summaryTr = "Japon estetiğinde boşluk (Ma) ve derin sessizliğin anlama kazandırdığı incelik.",
            readMinutes = 6,
            sentences = listOf(
                StorySentence(
                    japanese = "余白や静寂は、単なる空白ではなく、意味が呼吸するための大切な空間と考えられます。",
                    reading = "よはくやせいじゃくは、たんなるくうはくではなく、いみがこきゅうするためのたいせつなくうかんとかんがえられます。",
                    turkish = "Boşluk ve sessizlik, yalnızca bir eksiklik değil; anlamın nefes alması için kıymetli bir alan olarak görülür.",
                    tokens = listOf(
                        t("余白", "よはく", "yohaku", "Boşluk, kenar payı", "İsim"),
                        t("や", "や", "ya", "Ve / gibi", "Edat"),
                        t("静寂", "せいじゃく", "seijaku", "Derin sessizlik, sükûnet", "İsim"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        p("、"),
                        t("単なる", "たんなる", "tannaru", "Yalnızca, salt", "Sıfat"),
                        t("空白", "くうはく", "kuuhaku", "Boş alan, eksiklik", "İsim"),
                        t("ではなく", "ではなく", "de wa naku", "Değil de", "Olumsuz bağlama"),
                        p("、"),
                        t("意味", "いみ", "imi", "Anlam", "İsim"),
                        t("が呼吸する", "がこきゅうする", "ga kokyuu suru", "Nefes alan", "Fiil"),
                        t("大切な空間", "たいせつなくうかん", "taisetsu na kuukan", "Kıymetli alan", "İsim grubu"),
                        t("と考えられます", "とかんがえられます", "to kangaeraremasu", "Olarak düşünülür", "Edilgen fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "一語一語を丁寧に味わうことで、言葉の奥にある趣が自然と浮かび上がります。",
                    reading = "いちごいちごをていねいにあじわうことで、ことばのおくにあるおもむきがしぜんとうかびあがります。",
                    turkish = "Her bir kelimeyi özenle hissederek okuduğumuzda, sözcüklerin ardındaki zarafet kendiliğinden belirir.",
                    tokens = listOf(
                        t("一語一語", "いちごいちご", "ichigo ichigo", "Her bir kelime", "Dörtlü ifade"),
                        t("を", "を", "o", "Belirtme eki", "Edat"),
                        t("丁寧に", "ていねいに", "teinei ni", "Özenle, dikkatle", "Zarf"),
                        t("味わう", "あじわう", "ajiwau", "Tadına varmak, hissetmek", "Fiil"),
                        t("ことで", "ことで", "koto de", "Sayesinde", "Dilbilgisi"),
                        p("、"),
                        t("言葉の奥", "ことばのおく", "kotoba no oku", "Kelimelerin derinliği", "İsim grubu"),
                        t("にある", "にある", "ni aru", "İçinde bulunan", "Fiil"),
                        t("趣", "おもむき", "omomuki", "Zarif tat, estetik derinlik", "İsim"),
                        t("が自然と", "がしぜんと", "ga shizen to", "Kendiliğinden", "Zarf"),
                        t("浮かび上がります", "うかびあがります", "ukabiagarimasu", "Ortaya çıkar, belirir", "Birleşik fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "洗練された佇まいとは、飾り立てることではなく、本質を見極める姿勢に宿るのです。",
                    reading = "せんれんされたたたずまいとは、かざりたてることではなく、ほんしつをみきわめるしせいにやどるのです。",
                    turkish = "İncelikli bir duruş, aşırı süslemekte değil; özü kavrayabilen bir yaklaşımda hayat bulur.",
                    tokens = listOf(
                        t("洗練された", "せんれんされた", "senren sareta", "Rafine, incelikli", "Sıfatlaşmış fiil"),
                        t("佇まい", "たたずまい", "tatazumai", "Duruş, atmosfer", "İsim"),
                        t("とは", "とは", "to wa", "Dediğimiz şey", "Tanım edatı"),
                        p("、"),
                        t("飾り立てる", "かざりたてる", "kazaritateru", "Aşırı süslemek", "Fiil"),
                        t("ことではなく", "ことではなく", "koto de wa naku", "Olmayıp", "Kalıp"),
                        p("、"),
                        t("本質", "ほんしつ", "honshitsu", "Öz, hakikat", "İsim"),
                        t("を見極める", "をみきわめる", "o mikiwameru", "Özünü ayırt eden", "Fiil"),
                        t("姿勢", "しせい", "shisei", "Tutum, duruş", "İsim"),
                        t("に宿るのです", "にやどるのです", "ni yadoru no desu", "İçinde barınır / hayat bulur", "Vurgulu fiil"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Metne göre boşluk ve sessizlik nasıl değerlendiriliyor?",
                    options = listOf("Gereksiz bir eksiklik olarak", "Anlamın nefes aldığı kıymetli bir alan olarak", "Sadece müzikte kullanılan bir kural olarak", "Kaçınılması gereken bir durum olarak"),
                    correctIndex = 1,
                    explanationTr = "'意味が呼吸するための大切な空間' anlamın nefes alması için kıymetli bir alan olduğunu belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Kelimelerin ardındaki zarafet (趣) nasıl ortaya çıkar?",
                    options = listOf("Çok hızlı okuyarak", "Her bir kelimeyi özenle hissederek", "Sadece sözlük ezberleyerek", "Metni kısaltarak"),
                    correctIndex = 1,
                    explanationTr = "'一語一語を丁寧に味わうことで' her kelimeyi özenle hissederek ortaya çıktığını söyler."
                ),
                StoryQuizQuestion(
                    questionTr = "Yazar incelikli bir duruşun kaynağını neye bağlıyor?",
                    options = listOf("Gösterişli süslemelere", "Özü kavrayabilen tutuma", "Pahalı malzemelere", "Büyük boyutlara"),
                    correctIndex = 1,
                    explanationTr = "Son cümlede incelikli duruşun süslemede değil, özü ayırt edebilen yaklaşımda barındığı vurgulanır."
                )
            )
        ),

        // ==================== N1 - Story 2 ====================
        ReadingStory(
            id = "story_n1_washi",
            level = JlptLevel.N1,
            titleJp = "和紙の職人",
            titleTr = "Washi Kağıdı Ustası",
            summaryTr = "Soğuk dağ suyuyla el yapımı washi kağıdı üreten bir ustanın kuşaklar boyu süren emeği.",
            readMinutes = 6,
            sentences = listOf(
                StorySentence(
                    japanese = "冬の澄んだ湧き水を使い、職人は一枚ずつ丁寧に和紙を漉き上げる。",
                    reading = "ふゆのすんだわきみずをつかい、しょくにんはいちまいずつていねいにわしをすきあげる。",
                    turkish = "Kışın berrak kaynak suyunu kullanan usta, washi kağıdını tek tek özenle şekillendirir.",
                    tokens = listOf(
                        t("冬の澄んだ", "ふゆのすんだ", "fuyu no sunda", "Kışın berrak", "Sıfat grubu"),
                        t("湧き水", "わきみず", "wakimizu", "Kaynak suyu", "İsim"),
                        t("を使い", "をつかい", "o tsukai", "Kullanarak", "Fiil (Edebi bağlama)"),
                        p("、"),
                        t("職人", "しょくにん", "shokunin", "Zanaatkâr, usta", "İsim"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        t("一枚ずつ", "いちまいずつ", "ichimai zutsu", "Birer birer", "Zarf"),
                        t("和紙", "わし", "washi", "Geleneksel Japon kağıdı", "İsim"),
                        t("を漉き上げる", "をすきあげる", "o sukiageru", "Elekten geçirip kağıda dönüştürür", "Özel fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "長年にわたり培われた緻密な技には、自然への深い敬意が息づいている。",
                    reading = "ながねんにわたりつちかわれたちみつなわざには、しぜんへのふかいけいいがいきづいている。",
                    turkish = "Uzun yıllar boyunca geliştirilen bu titiz ustalıkta, doğaya duyulan derin bir saygı nefes alır.",
                    tokens = listOf(
                        t("長年にわたり", "ながねんにわたり", "naganen ni watari", "Uzun yıllar boyunca", "N1 kalıp"),
                        t("培われた", "つちかわれた", "tsuchikawareta", "Geliştirilmiş, beslenmiş", "Edilgen fiil"),
                        t("緻密な", "ちみつな", "chimitsu na", "Titiz, ince işçilikli", "Na-Sıfatı"),
                        t("技", "わざ", "waza", "Ustalık, zanaat", "İsim"),
                        t("には", "には", "ni wa", "-de", "Edat"),
                        p("、"),
                        t("自然への", "しぜんへの", "shizen e no", "Doğaya yönelik", "İsim + edat"),
                        t("深い敬意", "ふかいけいい", "fukai keii", "Derin saygı", "İsim grubu"),
                        t("が息づいている", "がいきづいている", "ga ikizuite iru", "Yaşamaktadır, nefes alır", "Edebi fiil"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "時代が移り変わっても、本物を追求する理念だけは揺るぐことなく受け継がれていく。",
                    reading = "じだいがうつりかわっても、ほんものをついきゅうするりねんだけはゆるぐことなくうけつがれていく。",
                    turkish = "Çağlar değişse de gerçeğin ve kalitenin peşinden gitme ilkesi sarsılmadan gelecek nesillere aktarılır.",
                    tokens = listOf(
                        t("時代", "じだい", "jidai", "Çağ, dönem", "İsim"),
                        t("が移り変わっても", "がうつりかわっても", "ga utsurikawatte mo", "Değişse bile", "Koşul kalıbı"),
                        p("、"),
                        t("本物", "ほんもの", "honmono", "Hakiki olan, özgün kalite", "İsim"),
                        t("を追求する", "をついきゅうする", "o tsuikyuu suru", "Peşinden giden", "Fiil"),
                        t("理念", "りねん", "rinen", "İlke, temel felsefe", "İsim"),
                        t("だけは", "だけは", "dake wa", "Yalnızca", "Vurgu edatı"),
                        t("揺るぐことなく", "ゆるぐことなく", "yurugu koto naku", "Sarsılmaksızın", "N1 kalıp"),
                        t("受け継がれていく", "うけつがれていく", "uketsugarete iku", "Devralınarak sürer", "Edilgen + süreklilik"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Usta washi kağıdını üretirken nasıl bir su kullanıyor?",
                    options = listOf("Sıcak kaplıca suyu", "Kışın berrak kaynak suyu", "Deniz suyu", "Yağmur suyu"),
                    correctIndex = 1,
                    explanationTr = "'冬の澄んだ湧き水' kışın berrak kaynak suyunu ifade eder."
                ),
                StoryQuizQuestion(
                    questionTr = "Ustanın titiz zanaatında neyin yaşadığı belirtiliyor?",
                    options = listOf("Hızlı üretim tutkusu", "Doğaya duyulan derin saygı", "Rekabet hırsı", "Şehir hayatı özlemi"),
                    correctIndex = 1,
                    explanationTr = "'自然への深い敬意が息づいている' doğaya duyulan derin saygıyı vurgular."
                ),
                StoryQuizQuestion(
                    questionTr = "Çağlar değişse bile sarsılmadan aktarılan nedir?",
                    options = listOf("Eski makineler", "Hakiki kaliteyi arama ilkesi", "Ticaret yolları", "Büyük atölyeler"),
                    correctIndex = 1,
                    explanationTr = "'本物を追求する理念' hakiki olanın peşinden gitme ilkesinin aktarıldığını anlatır."
                )
            )
        ),

        // ==================== N1 - Story 3 ====================
        ReadingStory(
            id = "story_n1_kintsugi",
            level = JlptLevel.N1,
            titleJp = "金継ぎの心",
            titleTr = "Kintsugi'nin Ruhu",
            summaryTr = "Kırılan seramiği altınla onaran kintsugi sanatının kusurluluğa ve zamana bakışı.",
            readMinutes = 6,
            sentences = listOf(
                StorySentence(
                    japanese = "割れた器を漆と金粉で修復する金継ぎは、欠けた跡をあえて隠さず新たな風情として生かす技法である。",
                    reading = "われたうつわをうるしときんぷんでしゅうふくするきんつぎは、かけたあとをあえてかくさずあらたなふぜいとしていかすぎほうである。",
                    turkish = "Kırılan kabı lake ve altın tozuyla onaran kintsugi, çatlak izlerini bilerek gizlemeden yeni bir zarafet olarak yaşatan bir tekniktir.",
                    tokens = listOf(
                        t("割れた器", "われたうつわ", "wareta utsuwa", "Kırılmış kap/seramik", "İsim grubu"),
                        t("を修復する", "をしゅうふくする", "o shuufuku suru", "Onaran, restore eden", "Fiil"),
                        t("金継ぎ", "きんつぎ", "kintsugi", "Altınla onarım sanatı", "İsim"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        p("、"),
                        t("あえて隠さず", "あえてかくさず", "aete kakusazu", "Bilerek gizlemeksizin", "N1 ifade"),
                        t("風情", "ふぜい", "fuzei", "Şiirsel hava, zarafet", "İsim"),
                        t("として生かす", "としていかす", "to shite ikasu", "Olarak değerlendiren", "Fiil"),
                        t("技法である", "ぎほうである", "gihou de aru", "Bir tekniktir", "Yazı dili"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "傷や不完全さを否定するのではなく、それらが紡いできた歳月を肯定する深い洞察が根底にある。",
                    reading = "きずやふかんぜんさをひていするのではなく、それらがつむいできたさいげつをこうていするふかいどうさつがこんていにある。",
                    turkish = "Temelinde, izleri ve kusurluluğu reddetmek yerine onların ördüğü yılları onaylayan derin bir içgörü yatar.",
                    tokens = listOf(
                        t("不完全さ", "ふかんぜんさ", "fukanzensa", "Kusurluluk, eksiklik", "İsim"),
                        t("を否定するのではなく", "をひていするのではなく", "o hitei suru no de wa naku", "Reddetmek yerine", "Karşıtlık kalıbı"),
                        p("、"),
                        t("紡いできた", "つむいできた", "tsumuide kita", "Örüp getirdiği", "Edebi fiil"),
                        t("歳月", "さいげつ", "saigetsu", "Yıllar, geçen zaman", "İsim"),
                        t("を肯定する", "をこうていする", "o koutei suru", "Onaylayan, kabul eden", "Fiil"),
                        t("洞察", "どうさつ", "dousatsu", "İçgörü", "İsim"),
                        t("が根底にある", "がこんていにある", "ga kontei ni aru", "Temelinde yatar", "İfade"),
                        p("。")
                    )
                ),
                StorySentence(
                    japanese = "一度損なわれたものさえ美へと昇華させる精神は、私たちの生き方にも静かな指針を与えてくれる。",
                    reading = "いちどそこなわれたものさえびへとしょうかさせるせいしんは、わたしたちのいきかたにもしずかなししんをあたえてくれる。",
                    turkish = "Bir kez hasar görmüş olanı bile güzelliğe yücelten bu ruh, kendi yaşam biçimimize de dingin bir rehberlik sunar.",
                    tokens = listOf(
                        t("一度損なわれた", "いちどそこなわれた", "ichido sokonawareta", "Bir kez zarar görmüş", "Edilgen fiil"),
                        t("ものさえ", "ものさえ", "mono sae", "Şeyleri bile", "Vurgu edatı"),
                        t("美へと", "びへと", "bi e to", "Güzelliğe doğru", "Edat grubu"),
                        t("昇華させる", "しょうかさせる", "shouka saseru", "Yücelten, dönüştüren", "Ettirgen fiil"),
                        t("精神", "せいしん", "seishin", "Ruh, zihniyet", "İsim"),
                        t("は", "は", "wa", "Konu eki", "Edat"),
                        p("、"),
                        t("生き方", "いきかた", "ikikata", "Yaşam biçimi", "İsim"),
                        t("にも", "にも", "ni mo", "-e de", "Edat"),
                        t("指針", "ししん", "shishin", "Rehber, pusula", "İsim"),
                        t("を与えてくれる", "をあたえてくれる", "o ataete kureru", "Sunar, kazandırır", "Fiil (-te kureru)"),
                        p("。")
                    )
                )
            ),
            quiz = listOf(
                StoryQuizQuestion(
                    questionTr = "Kintsugi tekniği seramikteki çatlak izlerine nasıl yaklaşır?",
                    options = listOf("Tamamen görünmez hale getirir", "Bilerek gizlemeden yeni bir zarafet olarak yaşatır", "Parçaları ayırıp atar", "Sadece boya ile kapatır"),
                    correctIndex = 1,
                    explanationTr = "'欠けた跡をあえて隠さず新たな風情として生かす' izleri gizlemeden yeni bir zarafet olarak yaşattığını belirtir."
                ),
                StoryQuizQuestion(
                    questionTr = "Kintsugi'nin temelinde hangi içgörü yer alıyor?",
                    options = listOf("Kusursuz üretim arayışı", "Kusurluluğu ve geçen yılları kabul edip onaylama", "Hızlı tüketim kültürü", "Eski eşyaları yenileriyle değiştirme"),
                    correctIndex = 1,
                    explanationTr = "İkinci cümlede kusurluluğu reddetmek yerine yılları onaylayan derin bir içgörü olduğu vurgulanır."
                ),
                StoryQuizQuestion(
                    questionTr = "Yazar bu ruhun insanlara ne kazandırdığını söylüyor?",
                    options = listOf("Ticari kazanç", "Yaşam biçimine dingin bir rehberlik", "Daha hızlı el becerisi", "Yeni bir meslek"),
                    correctIndex = 1,
                    explanationTr = "'私たちの生き方にも静かな指針を与えてくれる' yaşam biçimimize dingin bir rehberlik sunduğunu anlatır."
                )
            )
        )
    )

    @Volatile
    private var loadedJsonStories: List<ReadingStory>? = null

    fun initialize(context: android.content.Context) {
        if (loadedJsonStories == null) {
            val fromJson = StoriesRepository.loadStories(context)
            if (fromJson.isNotEmpty()) {
                loadedJsonStories = fromJson
            }
        }
    }

    val activeStories: List<ReadingStory>
        get() = loadedJsonStories ?: stories

    fun allStories(customStories: List<ReadingStory>): List<ReadingStory> =
        customStories + activeStories

    fun storiesFor(
        level: JlptLevel,
        customStories: List<ReadingStory> = emptyList()
    ): List<ReadingStory> = allStories(customStories).filter { it.level == level }
}
