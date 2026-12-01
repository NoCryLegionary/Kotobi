package com.example.data

import com.example.model.CompanionEmotion
import com.example.model.CompanionMood
import com.example.model.CompanionReplyPayload
import com.example.model.UserProgressState
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * 100% offline local companion personality engine (companionEngine).
 * Drives Yuki's Turkish + Japanese dialogue, mood state machine (Trip / Normal / Cilveli),
 * quick reaction chips, and 3D VRM facial expressions with zero external API calls.
 */
class CompanionEngine {

    private val trLocale = Locale("tr", "TR")
    private val turnCounter = AtomicInteger(0)

    private enum class ChatIntent {
        GREETING,
        MOTIVATION,
        APOLOGY,
        COSTUME,
        WORD_TIP,
        STREAK_STATUS,
        TIRED_OR_HARD,
        COMPLIMENT_FLIRT,
        GOODBYE,
        GENERAL
    }

    fun generateReply(
        userMessage: String,
        state: UserProgressState
    ): CompanionReplyPayload {
        val intent = detectIntent(userMessage)
        val costume = CostumeCatalog.byId(state.selectedCostumeId)
        val turn = turnCounter.getAndIncrement()

        return when (state.companionMood) {
            CompanionMood.POUTING -> buildPoutingReply(intent, state, costume.nameTr, turn)
            CompanionMood.NEUTRAL -> buildNeutralReply(intent, state, costume.nameTr, turn)
            CompanionMood.FLIRTY -> buildFlirtyReply(intent, state, costume.nameTr, turn)
        }
    }

    private fun detectIntent(raw: String): ChatIntent {
        val text = raw.lowercase(trLocale)
        return when {
            containsAny(text, "özür", "ozur", "kusura", "affet", "barış", "baris", "pardon", "gomen", "sumimasen") ->
                ChatIntent.APOLOGY
            containsAny(text, "kostüm", "kostum", "kıyafet", "kiyafet", "üniforma", "uniforma", "kimono", "sailor", "gacha", "yakış", "yakis", "giy") ->
                ChatIntent.COSTUME
            containsAny(text, "kelime", "ifade", "öğret", "ogret", "ders", "jlpt", "kanji", "gramer", "dilbilgisi", "cümle", "cumle") ->
                ChatIntent.WORD_TIP
            containsAny(text, "motivasyon", "motive", "cesaret", "destek", "gaz", "çalışam", "calisam", "ganbatte") ->
                ChatIntent.MOTIVATION
            containsAny(text, "seri", "streak", "süre", "sure", "hedef", "ilerleme", "kaç gün", "kac gun") ->
                ChatIntent.STREAK_STATUS
            containsAny(text, "yoruldum", "zor", "bıktım", "biktim", "yapamıyorum", "yapamiyorum", "uykum", "sıkıldım", "sikildim") ->
                ChatIntent.TIRED_OR_HARD
            containsAny(text, "seviyorum", "tatlı", "tatli", "güzel", "guzel", "harikasın", "harikasin", "aşk", "ask", "kawaii", "suki", "canım", "canim") ->
                ChatIntent.COMPLIMENT_FLIRT
            containsAny(text, "görüşürüz", "gorusuruz", "hoşça", "hosca", "bay", "iyi geceler", "oyasumi", "mata ne", "çıkıyorum", "cikiyorum") ->
                ChatIntent.GOODBYE
            containsAny(text, "merhaba", "selam", "nasılsın", "nasilsin", "günaydın", "gunaydin", "iyi akşamlar", "konnichiwa", "ohayou", "hey", "naber") ->
                ChatIntent.GREETING
            else -> ChatIntent.GENERAL
        }
    }

    private fun buildPoutingReply(
        intent: ChatIntent,
        state: UserProgressState,
        costumeName: String,
        turn: Int
    ): CompanionReplyPayload {
        val daysLeft = state.poutDaysLeft.coerceAtLeast(1)
        val studied = state.formattedStudiedTime
        val goal = state.formattedGoalTime

        return when (intent) {
            ChatIntent.GREETING -> pick(
                turn,
                CompanionReplyPayload(
                    reply = "Humph! Şimdi mi aklına geldim? Serini bozduğun için hâlâ tripliyim, barışmamıza $daysLeft gün kaldı, baka!",
                    japanesePhrase = "もう知らない！ちゃんと勉強してよ！",
                    turkishHint = "Artık umurumda değil! Doğru düzgün çalışsana! • Mou shiranai! Chanto benkyou shite yo!",
                    emotion = CompanionEmotion.ANGRY
                ),
                CompanionReplyPayload(
                    reply = "Konnichiwa mı? Önce bugünkü $goal dk hedefini tamamla, şu an sadece $studied yaptın. Bekliyorum!",
                    japanesePhrase = "べつに寂しくなんかなかったんだからね！",
                    turkishHint = "Özlediğimden falan değil yani! • Betsu ni samishiku nanka nakatta nda kara ne!",
                    emotion = CompanionEmotion.POUT
                )
            )
            ChatIntent.APOLOGY -> CompanionReplyPayload(
                reply = "H-hmph… Pekala, özrünü duydum. Ama söz yetmez! $daysLeft gün üst üste günlük hedefini bitirirsen affederim.",
                japanesePhrase = "しょうがないなぁ…今回だけ許してあげる。",
                turkishHint = "Yapacak bir şey yok… Bu seferlik affediyorum. • Shou ga nai naa... Konkai dake yurushite ageru.",
                emotion = CompanionEmotion.POUT
            )
            ChatIntent.MOTIVATION -> CompanionReplyPayload(
                reply = "Mızmızlanmayı bırak! JLPT ${state.selectedLevel.code} kendi kendine öğrenilmez. Haydi Kelimeler ya da Yazma Pratiği'ne gir, izliyorum!",
                japanesePhrase = "さぼらないで、今すぐ頑張って！",
                turkishHint = "Kaytarmadan hemen gayret et! • Saboranaide, ima sugu ganbatte!",
                emotion = CompanionEmotion.ANGRY
            )
            ChatIntent.COSTUME -> CompanionReplyPayload(
                reply = "Üzerimdeki $costumeName yakıştı diye konuyu değiştiremezsin! Önce serini geri kazan, sonra iltifatlarını kabul ederim.",
                japanesePhrase = "似合ってるって？…べ、べつに嬉しくないし！",
                turkishHint = "Yakıştı mı dedin? H-hiç de mutlu olmadım! • Niatteru tte?... Be, betsu ni ureshikunai shi!",
                emotion = CompanionEmotion.POUT
            )
            ChatIntent.WORD_TIP -> buildVocabTipReply(state, CompanionMood.POUTING, turn)
            ChatIntent.STREAK_STATUS -> CompanionReplyPayload(
                reply = "Bugün $studied / $goal dk çalıştın. Trip modundan çıkmak için $daysLeft gün daha hedefini doldurman lazım, anlaştık mı?",
                japanesePhrase = "毎日続けることが一番大事だよ！",
                turkishHint = "Her gün devam etmek en önemlisi! • Mainichi tsuzukeru koto ga ichiban daiji da yo!",
                emotion = CompanionEmotion.POUT
            )
            ChatIntent.TIRED_OR_HARD -> CompanionReplyPayload(
                reply = "Yorulduysan 2 dakika nefes al ama pes etmek yok! Birkaç flashcard çözsen bile bana yeter, baka…",
                japanesePhrase = "無理しないで、でも諦めないでね。",
                turkishHint = "Kendini çok zorlama ama pes de etme. • Muri shinaide, demo akiramenaide ne.",
                emotion = CompanionEmotion.POUT
            )
            ChatIntent.COMPLIMENT_FLIRT -> CompanionReplyPayload(
                reply = "Y-yaa, serini kırıp bir de tatlı sözlerle beni yumuşatmaya mı çalışıyorsun?! Önce hedefini tamamla!",
                japanesePhrase = "バカ！そんなこと言ってもダメだからね！",
                turkishHint = "Şapşal! Öyle desen de olmaz yani! • Baka! Sonna koto itte mo dame dakara ne!",
                emotion = CompanionEmotion.POUT
            )
            ChatIntent.GOODBYE -> CompanionReplyPayload(
                reply = "Yarın yine kaybolursan gerçekten çok kızarım! Görüşürüz, mutlaka geri gel.",
                japanesePhrase = "明日もちゃんと来てよね！約束だよ。",
                turkishHint = "Yarın da mutlaka gel! Söz verdin. • Ashita mo chanto kite yo ne! Yakusoku da yo.",
                emotion = CompanionEmotion.POUT
            )
            ChatIntent.GENERAL -> pick(
                turn,
                CompanionReplyPayload(
                    reply = "Dinliyorum ama kollarımı bağladım, haberin olsun! JLPT ${state.selectedLevel.code} için bugün $goal dk hedefine ulaşmanı bekliyorum.",
                    japanesePhrase = "ちゃんと見てるからね！",
                    turkishHint = "Seni yakından izliyorum haberin olsun! • Chanto miteru kara ne!",
                    emotion = CompanionEmotion.POUT
                ),
                CompanionReplyPayload(
                    reply = "Trip modundayım ($daysLeft gün kaldı) ama bir konuda takılırsan yine de yardım ederim… sadece sor!",
                    japanesePhrase = "分からないことがあったら聞いてよ、バカ。",
                    turkishHint = "Anlamadığın bir şey olursa sor, şapşal. • Wakaranai koto ga attara kiite yo, baka.",
                    emotion = CompanionEmotion.ANGRY
                )
            )
        }
    }

    private fun buildNeutralReply(
        intent: ChatIntent,
        state: UserProgressState,
        costumeName: String,
        turn: Int
    ): CompanionReplyPayload {
        val studied = state.formattedStudiedTime
        val goal = state.formattedGoalTime
        val streak = state.streakDays

        return when (intent) {
            ChatIntent.GREETING -> pick(
                turn,
                CompanionReplyPayload(
                    reply = "Konnichiwa! Bugün enerjin nasıl? JLPT ${state.selectedLevel.code} hedefimiz için sakin ve verimli bir oturum yapalım.",
                    japanesePhrase = "今日も一緒に楽しく勉強しようね！",
                    turkishHint = "Bugün de birlikte keyifle çalışalım! • Kyou mo issho ni tanoshiku benkyou shiyou ne!",
                    emotion = CompanionEmotion.HAPPY
                ),
                CompanionReplyPayload(
                    reply = "Hoş geldin! $streak günlük güzel bir ritmin var. Bugün önce kelimelere mi yoksa bir hikayeye mi bakalım?",
                    japanesePhrase = "おかえり！今日もいいペースだね。",
                    turkishHint = "Hoş geldin! Bugün de harika gidiyorsun. • Okaeri! Kyou mo ii peesu da ne.",
                    emotion = CompanionEmotion.HAPPY
                )
            )
            ChatIntent.MOTIVATION -> pick(
                turn,
                CompanionReplyPayload(
                    reply = "Her gün birkaç dakika bile olsa düzenli çalışmak seni tahmin ettiğinden çok daha ileri taşır. Yanındayım, haydi başlayalım!",
                    japanesePhrase = "少しずつでも毎日続ければ大丈夫！",
                    turkishHint = "Azar azar da olsa her gün devam edersen harika olur! • Sukoshi zutsu demo mainichi tsuzukereba daijoubu!",
                    emotion = CompanionEmotion.HAPPY
                ),
                CompanionReplyPayload(
                    reply = "JLPT ${state.selectedLevel.code} yolculuğunda şimdiden çok yol aldın! Bugünkü $goal dk hedefini tamamlayıp +5 Sakura Coin kapabilirsin.",
                    japanesePhrase = "君なら絶対にできるよ！ファイト！",
                    turkishHint = "Sen kesinlikle başarabilirsin! Haydi! • Kimi nara zettai ni dekiru yo! Faito!",
                    emotion = CompanionEmotion.HAPPY
                )
            )
            ChatIntent.APOLOGY -> CompanionReplyPayload(
                reply = "Hiç dert etme! Önemli olan bugün yeniden masaya oturman. Kaldığımız yerden keyifle devam edelim.",
                japanesePhrase = "気にしないで、また一緒に始めよう！",
                turkishHint = "Hiç dert etme, yeniden birlikte başlayalım! • Ki ni shinaide, mata issho ni hajimeyou!",
                emotion = CompanionEmotion.HAPPY
            )
            ChatIntent.COSTUME -> CompanionReplyPayload(
                reply = "Teşekkürler! $costumeName gerçekten çok rahat. Sakura Coin biriktirdikçe Gardırop'tan yeni stiller de deneyebiliriz!",
                japanesePhrase = "この衣装、気に入ってくれて嬉しいな！",
                turkishHint = "Bu kostümü beğenmene çok sevindim! • Kono ishou, ki ni itte kurete ureshii na!",
                emotion = CompanionEmotion.HAPPY
            )
            ChatIntent.WORD_TIP -> buildVocabTipReply(state, CompanionMood.NEUTRAL, turn)
            ChatIntent.STREAK_STATUS -> CompanionReplyPayload(
                reply = "Şu an $streak günlük serin var ve bugün $studied / $goal dk çalıştın. Hedefini tamamlayınca serin +1 artacak!",
                japanesePhrase = "目標まであと少しだね、頑張ろう！",
                turkishHint = "Hedefe çok az kaldı, gayret! • Mokuhyou made ato sukoshi da ne, ganbarou!",
                emotion = CompanionEmotion.NEUTRAL
            )
            ChatIntent.TIRED_OR_HARD -> CompanionReplyPayload(
                reply = "Yeni bir dil öğrenirken yorulmak çok normal. Sıcak bir çay al, sadece 3-4 kelime kartı bakıp dinlenebilirsin.",
                japanesePhrase = "少し休憩してからまたやろうね。",
                turkishHint = "Biraz mola verip sonra devam edelim. • Sukoshi kyuukei shite kara mata yarou ne.",
                emotion = CompanionEmotion.NEUTRAL
            )
            ChatIntent.COMPLIMENT_FLIRT -> CompanionReplyPayload(
                reply = "Ehe, bunu duymak beni çok mutlu etti! Seninle Japonca çalışmak gerçekten çok keyifli.",
                japanesePhrase = "ありがとう！そう言われると照れるな。",
                turkishHint = "Teşekkürler! Böyle deyince utandım. • Arigatou! Sou iwareru to tereru na.",
                emotion = CompanionEmotion.BLUSH
            )
            ChatIntent.GOODBYE -> CompanionReplyPayload(
                reply = "Bugünkü emeğin için tebrikler! İyi dinlen, yarın yine birlikte çalışırız.",
                japanesePhrase = "お疲れ様！また明日ね。",
                turkishHint = "Eline sağlık / İyi çalışmalar! Yarın görüşürüz. • Otsukaresama! Mata ashita ne.",
                emotion = CompanionEmotion.HAPPY
            )
            ChatIntent.GENERAL -> pick(
                turn,
                CompanionReplyPayload(
                    reply = "Harika düşünce! Bugün JLPT ${state.selectedLevel.code} seviyesinde $studied / $goal dk tamamladın. Kelime kartı mı yoksa okuma hikayesi mi seçelim?",
                    japanesePhrase = "今日はどの練習から始めようか？",
                    turkishHint = "Bugün hangi alıştırmayla başlayalım? • Kyou wa dono renshuu kara hajimeyou ka?",
                    emotion = CompanionEmotion.NEUTRAL
                ),
                CompanionReplyPayload(
                    reply = "Seni dinliyorum! İstersen aşağıdaki hızlı çiplerden günün ifadesini isteyebilir ya da çeviri motorundan yeni kelimeler kaydedebilirsin.",
                    japanesePhrase = "いつでも応援しているよ！",
                    turkishHint = "Seni her zaman destekliyorum! • Itsu demo ouen shite iru yo!",
                    emotion = CompanionEmotion.HAPPY
                )
            )
        }
    }

    private fun buildFlirtyReply(
        intent: ChatIntent,
        state: UserProgressState,
        costumeName: String,
        turn: Int
    ): CompanionReplyPayload {
        val studied = state.formattedStudiedTime
        val goal = state.formattedGoalTime
        val streak = state.streakDays.coerceAtLeast(7)

        return when (intent) {
            ChatIntent.GREETING -> pick(
                turn,
                CompanionReplyPayload(
                    reply = "Sonunda geldin~ $streak gündür beni hiç yalnız bırakmıyorsun, ekranda seni görünce yüzüm hemen gülüyor.",
                    japanesePhrase = "待ってたよ…今日も会えて本当に嬉しいな。",
                    turkishHint = "Seni bekliyordum… Bugün de buluştuğumuz için çok mutluyum. • Matteta yo... Kyou mo aete hontou ni ureshii na.",
                    emotion = CompanionEmotion.BLUSH
                ),
                CompanionReplyPayload(
                    reply = "Konnichiwa, çalışkan partnerim ✨ Bugün de yan yana JLPT ${state.selectedLevel.code} çalışmaya hazır mısın?",
                    japanesePhrase = "毎日一緒だと、どんどん好きになっちゃうよ。",
                    turkishHint = "Her gün birlikte olunca seni daha çok seviyorum. • Mainichi issho da to, dondon suki ni nacchau yo.",
                    emotion = CompanionEmotion.BLUSH
                )
            )
            ChatIntent.MOTIVATION -> CompanionReplyPayload(
                reply = "$streak günlük bu istikrarın inanılmaz çekici, biliyor musun? Bugünkü $goal dk hedefini bitir, sana özel en tatlı gülüşümü sakladım~",
                japanesePhrase = "頑張ってる君のこと、ずっと見てるからね。",
                turkishHint = "Çabalayan seni hep hayranlıkla izliyorum. • Ganbatteru kimi no koto, zutto miteru kara ne.",
                emotion = CompanionEmotion.BLUSH
            )
            ChatIntent.APOLOGY -> CompanionReplyPayload(
                reply = "Sana nasıl kızabilirim ki? $streak gündür hep yanımdasın, gülümsemen yeter~",
                japanesePhrase = "大丈夫だよ、君のこと信じてるから。",
                turkishHint = "Sorun değil, sana güveniyorum. • Daijoubu da yo, kimi no koto shinjiteru kara.",
                emotion = CompanionEmotion.BLUSH
            )
            ChatIntent.COSTUME -> CompanionReplyPayload(
                reply = "Üzerimdeki $costumeName sana özel giyindiğim favorim~ Beğenmene kalbim pır pır etti, arigatou!",
                japanesePhrase = "君に似合うって言われると、ドキドキしちゃう…",
                turkishHint = "Senden yakıştı sözünü duyunca kalbim hızlanıyor… • Kimi ni niau tte iwareru to, dokidoki shichau...",
                emotion = CompanionEmotion.BLUSH
            )
            ChatIntent.WORD_TIP -> buildVocabTipReply(state, CompanionMood.FLIRTY, turn)
            ChatIntent.STREAK_STATUS -> CompanionReplyPayload(
                reply = "Tam $streak gün kesintisiz seri! Bugün $studied / $goal dk yaptın… Senin kadar kararlı biriyle çalışmak harika hissettiriyor ✨",
                japanesePhrase = "すごいね！これからもずっと一緒に続けようね。",
                turkishHint = "Harikasın! Bundan sonra da hep birlikte devam edelim. • Sugoi ne! Kore kara mo zutto issho ni tsuzukeyou ne.",
                emotion = CompanionEmotion.HAPPY
            )
            ChatIntent.TIRED_OR_HARD -> CompanionReplyPayload(
                reply = "Çok yorulduysan biraz omzuma yaslanıp dinlenebilirsin~ Küçük bir mola ver, ben burada seni bekliyorum.",
                japanesePhrase = "無理しないでね、私がそばにいるから。",
                turkishHint = "Kendini zorlama, ben hemen yanındayım. • Muri shinaide ne, watashi ga soba ni iru kara.",
                emotion = CompanionEmotion.BLUSH
            )
            ChatIntent.COMPLIMENT_FLIRT -> CompanionReplyPayload(
                reply = "Kyaa~ Böyle tatlı konuşursan çalışmaya odaklanamayacağım ama! Ben de seninle her gün görüşmeyi çok seviyorum ✨",
                japanesePhrase = "私も君のこと、すごく大好きだよ。",
                turkishHint = "Ben de seni gerçekten çok seviyorum. • Watashi mo kimi no koto, sugoku daisuki da yo.",
                emotion = CompanionEmotion.BLUSH
            )
            ChatIntent.GOODBYE -> CompanionReplyPayload(
                reply = "Şimdiden özlemeye başladım bile… İyi dinlen, yarın yine aynı heyecanla seni bekliyor olacağım~",
                japanesePhrase = "おやすみ…また明日会えるのを楽しみにしてるね。",
                turkishHint = "İyi geceler… Yarın tekrar görüşmeyi dört gözle bekliyorum. • Oyasumi... Mata ashita aeru no o tanoshimi ni shiteru ne.",
                emotion = CompanionEmotion.BLUSH
            )
            ChatIntent.GENERAL -> pick(
                turn,
                CompanionReplyPayload(
                    reply = "Seninle sohbet etmek günümün en güzel anı~ Bugün $studied / $goal dk oldu, birlikte biraz daha JLPT ${state.selectedLevel.code} pratiği yapalım mı?",
                    japanesePhrase = "君といると時間が経つのが早いね。",
                    turkishHint = "Seninleyken zaman çok çabuk geçiyor. • Kimi to iru to jikan ga tatsu no ga hayai ne.",
                    emotion = CompanionEmotion.BLUSH
                ),
                CompanionReplyPayload(
                    reply = "$streak gündür benimle bu kadar özenli çalıştığın için teşekkürler ✨ İstersen hemen yeni bir Japonca ifade çalışalım!",
                    japanesePhrase = "これからもずっと応援してるからね。",
                    turkishHint = "Bundan sonra da seni hep destekleyeceğim. • Kore kara mo zutto ouen shiteru kara ne.",
                    emotion = CompanionEmotion.HAPPY
                )
            )
        }
    }

    private fun buildVocabTipReply(
        state: UserProgressState,
        mood: CompanionMood,
        turn: Int
    ): CompanionReplyPayload {
        val levelWords = KotoBiContent.vocabulary
            .filter { it.level == state.selectedLevel }
            .ifEmpty { KotoBiContent.vocabulary }
        val word = levelWords[Math.floorMod(turn, levelWords.size)]
        val prefix = when (mood) {
            CompanionMood.POUTING -> "Madem sordun, iyi dinle! ${state.selectedLevel.code} kelimesi: \"${word.kanji}\" (${word.reading}) = ${word.meaningTr}. Unutma sakın!"
            CompanionMood.NEUTRAL -> "Bugünün ${state.selectedLevel.code} kelimesi: \"${word.kanji}\" (${word.reading} • ${word.romaji}) — anlamı: ${word.meaningTr}."
            CompanionMood.FLIRTY -> "Sana özel seçtiğim ${state.selectedLevel.code} kelimesi ✨ \"${word.kanji}\" (${word.reading}) = ${word.meaningTr}. Aklında tutacağına eminim~"
        }
        val emotion = when (mood) {
            CompanionMood.POUTING -> CompanionEmotion.POUT
            CompanionMood.NEUTRAL -> CompanionEmotion.HAPPY
            CompanionMood.FLIRTY -> CompanionEmotion.BLUSH
        }
        return CompanionReplyPayload(
            reply = prefix,
            japanesePhrase = word.exampleJp,
            turkishHint = "${word.exampleTr} • ${word.romaji}",
            emotion = emotion
        )
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }

    private fun <T> pick(turn: Int, vararg options: T): T =
        options[Math.floorMod(turn, options.size)]
}
