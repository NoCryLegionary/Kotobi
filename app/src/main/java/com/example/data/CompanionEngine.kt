package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.CompanionEmotion
import com.example.model.CompanionMood
import com.example.model.CompanionQuickReply
import com.example.model.CompanionReplyPayload
import com.example.model.UserProgressState
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

private const val TAG = "CompanionEngine"

private data class DialogueLine(
    val reply: String,
    val japanesePhrase: String,
    val romaji: String,
    val turkishHint: String,
    val emotion: CompanionEmotion
)

private data class CompanionDialoguePack(
    val quickReplies: Map<String, List<CompanionQuickReply>>,
    val intentKeywords: Map<String, List<String>>,
    val timeGreetings: Map<String, Map<String, List<DialogueLine>>>,
    val costumeReactions: Map<String, Map<String, List<DialogueLine>>>,
    val teachWordTemplates: Map<String, List<DialogueLine>>,
    val dialogues: Map<String, Map<String, List<DialogueLine>>>
)

/**
 * 100% offline, zero-AI Two-Layer Companion Behaviour & Dialogue Engine:
 *
 * - **Layer 1 (`companionDialogues.json`)**:
 *   Mood-aware (`pouting`, `neutral`, `flirty`) quick replies, hourly `timeGreetings`,
 *   4 costume reactions (`uniform`, `sailor`, `kimono`, `gacha`), 12 intent rules + dialogues,
 *   and `teachWordTemplates`. Interpolates `{streak}`, `{minutes}`, `{jlpt}`, `{costume}`,
 *   `{poutDays}`, `{wordKanji}`, `{wordKana}`, `{wordRomaji}`, `{wordTr}`, `{wordJlpt}`, and
 *   remembers the last 5 replies to avoid repetition.
 *
 * - **Layer 2 (Topic Extraction + 6.3 MB `dictionary.json` Instant Sentence Generator)**:
 *   Lazily indexes all 39,004+ offline words via [OfflineDictionaryRepository], normalizes
 *   Turkish diacritics & strips suffixes, answers `"X ne demek?"` / `"X japonca nasıl?"`,
 *   synthesizes POS & mood-aware contextual responses for `"X istiyorum"`, `"X seviyorum"`,
 *   `"X yedim/içtim/yaptım/gördüm"`, and keeps short-term memory (`lastTopic`, `lastWord`)
 *   for follow-ups (`"bir tane daha"`, `"okunuşu ne?"`, `"örnek ver"`).
 */
class CompanionEngine(private val context: Context) {

    @Volatile
    private var cachedPack: CompanionDialoguePack? = null

    private val recentReplies = ArrayDeque<String>(6)
    private var lastTopic: String? = null
    private var lastWord: DictWord? = null
    private var teachWordIndex: Int = 0

    private val stopWords = setOf(
        "ben", "sen", "biz", "siz", "bu", "su", "o", "bir", "ve", "ile", "icin", "gibi", "ama",
        "fakat", "cok", "az", "daha", "en", "mi", "mu", "mı", "mü", "ne", "nasil", "neden",
        "demek", "japonca", "turkce", "kelime", "kelimesi", "anlami", "nedir", "soyle", "yaz",
        "istiyorum", "isterim", "seviyorum", "severim", "bayiliyorum", "yedim", "ictim", "yaptim",
        "gordum", "aldim", "gittim", "okudum", "bugun", "dun", "yarin", "simdi", "biraz", "bana",
        "sana", "yuki", "lutfen", "hadi", "ya", "da", "de", "ki", "var", "yok", "oldu", "olsun"
    )

    private val drinkKeywords = setOf(
        "kahve", "cay", "su", "sut", "meyve suyu", "kola", "limonata", "matcha", "bira", "sarap",
        "sake", "espresso", "latte", "icecek", "soda", "ayran"
    )

    private val foodKeywords = setOf(
        "ramen", "susi", "sushi", "yemek", "pilav", "ekmek", "pasta", "kek", "dondurma", "elma",
        "muz", "cilek", "balık", "balik", "et", "tavuk", "corba", "pizza", "hamburger", "cikolata",
        "tatli", "kahvalti", "onigiri", "mochi", "udon", "soba", "tempura", "curry", "kori"
    )

    fun getQuickReplies(mood: CompanionMood): List<CompanionQuickReply> {
        val pack = loadPack()
        return pack.quickReplies[mood.code].orEmpty()
    }

    fun getTimeGreeting(state: UserProgressState): CompanionReplyPayload {
        val pack = loadPack()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val period = when (hour) {
            in 5..11 -> "morning"
            in 12..17 -> "afternoon"
            else -> "night"
        }
        val lines = pack.timeGreetings[state.companionMood.code]?.get(period).orEmpty()
        val chosen = pickNonRepeating(lines) ?: fallbackLineForMood(state.companionMood)
        return materialize(chosen, state)
    }

    fun getCostumeReaction(costumeId: String, state: UserProgressState): CompanionReplyPayload {
        val pack = loadPack()
        val lines = pack.costumeReactions[costumeId]?.get(state.companionMood.code).orEmpty()
        val chosen = pickNonRepeating(lines) ?: fallbackLineForMood(state.companionMood)
        return materialize(chosen, state)
    }

    /**
     * Concise mood-appropriate greeting for Single Tap on the floating 3D companion.
     */
    fun getTapGreeting(state: UserProgressState): CompanionReplyPayload {
        val pool = when (state.companionMood) {
            CompanionMood.POUTING -> listOf(
                DialogueLine("Humph! Dokunup durma, ders çalış! ({poutDays} gün tribin var)", "ちょっと！勉強してよ！", "Chotto! Benkyou shite yo!", "Hey! Ders çalış artık!", CompanionEmotion.POUT),
                DialogueLine("B-baka! Serini kurtarmadan bana öyle sevimli davranma!", "バカ！もう知らない！", "Baka! Mou shiranai!", "Şapşal! Küsüm sana!", CompanionEmotion.ANGRY),
                DialogueLine("Gözüm üstünde... Bugün {minutes} dk yaptın, devam et!", "ちゃんと見てるからね！", "Chanto miteru kara ne!", "Seni yakından izliyorum!", CompanionEmotion.POUT)
            )
            CompanionMood.NEUTRAL -> listOf(
                DialogueLine("Merhaba! Bugün {jlpt} çalışmaya hazır mısın?", "こんにちは！頑張ろうね！", "Konnichiwa! Ganbarou ne!", "Merhaba! Gayret edelim!", CompanionEmotion.HAPPY),
                DialogueLine("Selam! İki kez dokunursan sohbeti açabiliriz!", "やあ！今日もいい調子だね！", "Yaa! Kyou mo ii choushi da ne!", "Selam! Bugün de harika gidiyorsun!", CompanionEmotion.HAPPY),
                DialogueLine("Yanındayım! Biraz kelime veya hikaye bakalım mı?", "一緒に勉強しよう！", "Issho ni benkyou shiyou!", "Birlikte çalışalım!", CompanionEmotion.HAPPY)
            )
            CompanionMood.FLIRTY -> listOf(
                DialogueLine("Hehe~ Beni çağırdığını biliyordum! {streak} günlük serimiz harika ✨", "呼んだ？会いたかったよ！", "Yonda? Aitakatta yo!", "Beni mi çağırdın? Seni özlemiştim!", CompanionEmotion.BLUSH),
                DialogueLine("Bana dokununca kalbim hızlanıyor~ Bugün de hep yanındayım!", "えへへ、ずっとそばにいるよ。", "Ehehe, zutto soba ni iru yo.", "Hehe, hep yanındayım.", CompanionEmotion.BLUSH),
                DialogueLine("Seninle çalışmak en sevdiğim şey~ 2 tıkla sohbete gel!", "今日も大好きだよ！", "Kyou mo daisuki da yo!", "Bugün de seni çok seviyorum!", CompanionEmotion.BLUSH)
            )
        }
        val chosen = pickNonRepeating(pool) ?: pool.first()
        return materialize(chosen, state)
    }

    fun generateReply(
        userMessage: String,
        state: UserProgressState
    ): CompanionReplyPayload {
        val pack = loadPack()
        val dict = OfflineDictionaryRepository.getIndex(context)
        val norm = OfflineDictionaryRepository.normalizeTurkish(userMessage)
        val ascii = OfflineDictionaryRepository.foldTurkishDiacritics(norm)

        // 0. Short-term memory follow-ups ("okunuşu ne?", "örnek ver", "bir tane daha")
        handleFollowUp(ascii, state, pack, dict)?.let { return it }

        // 1. Dictionary explicit query ("X ne demek?", "X japonca nasıl?", "japonca X")
        handleDictionaryQuery(userMessage, norm, ascii, state, dict)?.let { return it }

        // 2. Contextual pattern generator ("X istiyorum", "X seviyorum", "X yedim/içtim/yaptım/gördüm")
        handleContextualTopicSentence(norm, ascii, state, dict)?.let { return it }

        // 3. Layer 1: Intent detection against companionDialogues.json (12 intents)
        val matchedIntent = detectIntentFromPack(ascii, pack)
        if (matchedIntent != null) {
            if (matchedIntent == "teach_word") {
                return buildTeachWordReply(state, pack, dict)
            }
            if (matchedIntent == "compliment_outfit") {
                val costumeLines = pack.costumeReactions[state.selectedCostumeId]?.get(state.companionMood.code).orEmpty()
                val intentLines = pack.dialogues[state.companionMood.code]?.get("compliment_outfit").orEmpty()
                val combined = (costumeLines + intentLines)
                pickNonRepeating(combined)?.let { return materialize(it, state) }
            }
            val lines = pack.dialogues[state.companionMood.code]?.get(matchedIntent).orEmpty()
            pickNonRepeating(lines)?.let { return materialize(it, state) }
        }

        // 4. Layer 2 fallback: Extract any recognizable topic word from the 6.3 MB dictionary!
        extractTopicWord(norm, dict)?.let { (topicTr, word) ->
            lastTopic = topicTr
            lastWord = word
            return buildTopicCommentReply(topicTr, word, state)
        }

        // 5. Layer 1 fallback lines from companionDialogues.json
        val fallbackLines = pack.dialogues[state.companionMood.code]?.get("fallback").orEmpty()
        val chosen = pickNonRepeating(fallbackLines) ?: fallbackLineForMood(state.companionMood)
        return materialize(chosen, state)
    }

    private fun handleFollowUp(
        ascii: String,
        state: UserProgressState,
        pack: CompanionDialoguePack,
        dict: DictionaryIndex
    ): CompanionReplyPayload? {
        val prevWord = lastWord
        val isAnother = ascii.contains("bir tane daha") || ascii.contains("baska kelime") ||
            ascii.contains("yenisini") || ascii == "daha" || ascii == "devam"
        if (isAnother) {
            return buildTeachWordReply(state, pack, dict)
        }

        val isReadingQuery = ascii.contains("okunusu") || ascii.contains("nasil okun") || ascii.contains("romaji") || ascii.contains("telaffuz")
        if (isReadingQuery && prevWord != null) {
            val romaji = prevWord.romaji.ifBlank { prevWord.kana }
            val reply = when (state.companionMood) {
                CompanionMood.POUTING -> "Az önce söyledim ya! **${prevWord.kanji}** kelimesi **${prevWord.kana}** (*$romaji*) diye okunur. Dikkatli dinle, baka!"
                CompanionMood.NEUTRAL -> "**${prevWord.kanji}** kelimesinin okunuşu **${prevWord.kana}** (*$romaji*). Anlamı: **${prevWord.primaryTr}**. Dinle butonuna basıp tekrar edebilirsin!"
                CompanionMood.FLIRTY -> "Senin için tekrar fısıldayayım~ **${prevWord.kanji}** → **${prevWord.kana}** (*$romaji*), anlamı **${prevWord.primaryTr}** ✨"
            }
            return recordAndReturn(
                CompanionReplyPayload(
                    reply = reply,
                    japanesePhrase = "${prevWord.kanji}（${prevWord.kana}）",
                    romaji = romaji,
                    turkishHint = "${prevWord.primaryTr} • Okunuş: $romaji",
                    emotion = defaultEmotionFor(state.companionMood)
                )
            )
        }

        val isExampleQuery = ascii.contains("ornek ver") || ascii.contains("cumle kur") || ascii.contains("cumle icinde")
        if (isExampleQuery && prevWord != null) {
            return buildContextualExampleForWord(prevWord, lastTopic ?: prevWord.primaryTr, state)
        }
        return null
    }

    private fun handleDictionaryQuery(
        rawMessage: String,
        norm: String,
        ascii: String,
        state: UserProgressState,
        dict: DictionaryIndex
    ): CompanionReplyPayload? {
        val isMeaningQuery = ascii.contains("ne demek") || ascii.contains("anlami ne") ||
            ascii.contains("japonca nasil") || ascii.contains("japoncasi ne") ||
            ascii.contains("japonca ne demek") || ascii.contains("turkcesi ne")
        if (!isMeaningQuery) return null

        // Strip question boilerplate to isolate target term
        val cleanedTarget = rawMessage
            .replace(Regex("(?i)(ne demek|anlamı ne|anlami ne|japonca nasıl denir|japonca nasil denir|japonca nasıl|japonca nasil|japoncası ne|japoncasi ne|türkçesi ne|turkcesi ne|japonca|demek|nedir|nasıl|nasil|\\?|\"|')"), " ")
            .trim()

        if (cleanedTarget.isEmpty()) return null

        // Check if target is Japanese script or romaji or Turkish
        val word = OfflineDictionaryRepository.findByJapaneseOrRomaji(cleanedTarget, dict)
            ?: OfflineDictionaryRepository.findBestTurkishWord(cleanedTarget, dict)
            ?: extractTopicWord(OfflineDictionaryRepository.normalizeTurkish(cleanedTarget), dict)?.second

        if (word != null) {
            lastTopic = word.primaryTr
            lastWord = word
            val meanings = word.trList.take(3).joinToString(", ")
            val romaji = word.romaji.ifBlank { word.kana }
            val reply = when (state.companionMood) {
                CompanionMood.POUTING -> "Bunu bilmen gerekirdi ama neyse... **${word.kanji}** (${word.kana} / $romaji) = **$meanings** [${word.pos}]. Hemen aklına yaz!"
                CompanionMood.NEUTRAL -> "Sözlüğümüzden hemen buldum: **${word.kanji}** (${word.kana} / $romaji) → **$meanings** (${word.pos}, ${word.jlpt}). İstersen \"örnek ver\" diyebilirsin!"
                CompanionMood.FLIRTY -> "Merak etmene bayılıyorum~ **${word.kanji}** (${word.kana} / $romaji) demek **$meanings** demek! Seninle yeni kelimeler keşfetmek çok güzel ✨"
            }
            val jpPhrase = when (state.companionMood) {
                CompanionMood.POUTING -> "${word.kanji}だよ！ちゃんと覚えて。"
                CompanionMood.NEUTRAL -> "${word.kanji}と言います。"
                CompanionMood.FLIRTY -> "${word.kanji}だよ、忘れないでね。"
            }
            val jpRomaji = when (state.companionMood) {
                CompanionMood.POUTING -> "$romaji da yo! Chanto oboete."
                CompanionMood.NEUTRAL -> "$romaji to iimasu."
                CompanionMood.FLIRTY -> "$romaji da yo, wasurenaide ne."
            }
            val trHint = when (state.companionMood) {
                CompanionMood.POUTING -> "\"$meanings\" demek! Düzgünce ezberle."
                CompanionMood.NEUTRAL -> "\"$meanings\" diye söylenir."
                CompanionMood.FLIRTY -> "\"$meanings\" demek, unutma olur mu?"
            }
            return recordAndReturn(
                CompanionReplyPayload(
                    reply = reply,
                    japanesePhrase = jpPhrase,
                    romaji = jpRomaji,
                    turkishHint = trHint,
                    emotion = defaultEmotionFor(state.companionMood)
                )
            )
        }
        return null
    }

    private fun handleContextualTopicSentence(
        norm: String,
        ascii: String,
        state: UserProgressState,
        dict: DictionaryIndex
    ): CompanionReplyPayload? {
        val patternType = when {
            ascii.contains("istiyorum") || ascii.contains("isterim") || ascii.contains("lazim") -> "want"
            ascii.contains("seviyorum") || ascii.contains("severim") || ascii.contains("bayiliyorum") || ascii.contains("hosuma gidiyor") -> "love"
            ascii.contains("ictim") || ascii.contains("iciyorum") -> "drank"
            ascii.contains("yedim") || ascii.contains("yiyorum") -> "ate"
            ascii.contains("yaptim") || ascii.contains("gordum") || ascii.contains("aldim") || ascii.contains("okudum") || ascii.contains("gittim") -> "did"
            else -> null
        } ?: return null

        val extracted = extractTopicWord(norm, dict) ?: return null
        val (topicTr, word) = extracted
        lastTopic = topicTr
        lastWord = word

        val isDrink = isDrinkWord(topicTr, word)
        val isFood = isFoodWord(topicTr, word)
        val isVerb = word.pos.contains("fiil", ignoreCase = true)
        val isAdj = word.pos.contains("sıfat", ignoreCase = true) || word.pos.contains("sifat", ignoreCase = true)
        val romaji = word.romaji.ifBlank { word.kana }

        val mood = state.companionMood
        val payload = when {
            isDrink -> when (mood) {
                CompanionMood.POUTING -> CompanionReplyPayload(
                    reply = "Hep $topicTr, hep $topicTr! Biraz da ${state.selectedLevel.code} çalışsan olmaz mı, baka?!",
                    japanesePhrase = "${word.kanji}ばかり飲んで、勉強してよ！",
                    romaji = "$romaji bakari nonde, benkyou shite yo!",
                    turkishHint = "Hep $topicTr içip durma, ders çalış artık!",
                    emotion = CompanionEmotion.ANGRY
                )
                CompanionMood.NEUTRAL -> CompanionReplyPayload(
                    reply = "${topicTr.replaceFirstChar { it.uppercase() }} harika fikir! Kısa bir mola alıp ardından birlikte devam edelim.",
                    japanesePhrase = "${word.kanji}、いいね！一緒に頑張ろう。",
                    romaji = "$romaji, ii ne! Issho ni ganbarou.",
                    turkishHint = "${topicTr.replaceFirstChar { it.uppercase() }}, ne güzel! Birlikte gayret edelim.",
                    emotion = CompanionEmotion.HAPPY
                )
                CompanionMood.FLIRTY -> CompanionReplyPayload(
                    reply = "Ben de seninle karşılıklı $topicTr içmek isterdim~ Yanında oturup çalışmak çok keyifli olurdu ✨",
                    japanesePhrase = "${word.kanji}、一緒に飲みたいな。",
                    romaji = "$romaji, issho ni nomitai na.",
                    turkishHint = "Seninle birlikte $topicTr içmek isterdim.",
                    emotion = CompanionEmotion.BLUSH
                )
            }
            isFood -> when (mood) {
                CompanionMood.POUTING -> CompanionReplyPayload(
                    reply = "$topicTr düşüneceğine önce bugünkü hedefini tamamla! Yemekten sonra hemen derse dönüyorsun, anlaştık mı?",
                    japanesePhrase = "${word.kanji}もいいけど、勉強忘れないでよ！",
                    romaji = "$romaji mo ii kedo, benkyou wasurenaide yo!",
                    turkishHint = "${topicTr.replaceFirstChar { it.uppercase() }} güzel de, ders çalışmayı unutma!",
                    emotion = CompanionEmotion.POUT
                )
                CompanionMood.NEUTRAL -> CompanionReplyPayload(
                    reply = "Afiyet olsun! Japonca'da \"$topicTr\" için **${word.kanji}** (*$romaji*) denir. Enerjini toplayıp devam edelim!",
                    japanesePhrase = "${word.kanji}、美味しそうだね！",
                    romaji = "$romaji, oishisou da ne!",
                    turkishHint = "${topicTr.replaceFirstChar { it.uppercase() }} çok lezzetli görünüyor!",
                    emotion = CompanionEmotion.HAPPY
                )
                CompanionMood.FLIRTY -> CompanionReplyPayload(
                    reply = "Mmm, $topicTr mı? Bir gün seninle beraber yiyelim~ Japonca'sı **${word.kanji}** (*$romaji*)!",
                    japanesePhrase = "今度一緒に${word.kanji}を食べようね！",
                    romaji = "Kondo issho ni $romaji o tabeyou ne!",
                    turkishHint = "Bir dahakine birlikte $topicTr yiyelim!",
                    emotion = CompanionEmotion.BLUSH
                )
            }
            patternType == "love" -> when (mood) {
                CompanionMood.POUTING -> CompanionReplyPayload(
                    reply = "Humph! ${topicTr.replaceFirstChar { it.uppercase() }} seviyorsun demek… Keşke serini de o kadar sevseydin!",
                    japanesePhrase = "${word.kanji}が好きなんだ？勉強も好きになってよ！",
                    romaji = "$romaji ga suki nanda? Benkyou mo suki ni natte yo!",
                    turkishHint = "${topicTr.replaceFirstChar { it.uppercase() }} seviyorsun demek? Ders çalışmayı da sev biraz!",
                    emotion = CompanionEmotion.POUT
                )
                CompanionMood.NEUTRAL -> CompanionReplyPayload(
                    reply = "Ne güzel! Japonca'da \"${topicTr} seviyorum\" demek için **${word.kanji}が好きです** diyebilirsin.",
                    japanesePhrase = "${word.kanji}が好きです！",
                    romaji = "$romaji ga suki desu!",
                    turkishHint = "${topicTr.replaceFirstChar { it.uppercase() }} seviyorum!",
                    emotion = CompanionEmotion.HAPPY
                )
                CompanionMood.FLIRTY -> CompanionReplyPayload(
                    reply = "${topicTr.replaceFirstChar { it.uppercase() }} sevmen çok tatlı~ Peki beni ne kadar seviyorsun bakalım?",
                    japanesePhrase = "${word.kanji}も素敵だけど、私のことも見てね。",
                    romaji = "$romaji mo suteki da kedo, watashi no koto mo mite ne.",
                    turkishHint = "${topicTr.replaceFirstChar { it.uppercase() }} da harika ama bana da bak olur mu?",
                    emotion = CompanionEmotion.BLUSH
                )
            }
            patternType == "want" -> {
                val jpSuffix = if (isVerb) "たい" else "が欲しい"
                val romajiSuffix = if (isVerb) "tai" else "ga hoshii"
                when (mood) {
                    CompanionMood.POUTING -> CompanionReplyPayload(
                        reply = "${topicTr.replaceFirstChar { it.uppercase() }} istiyorsan önce günlük ${state.dailyGoalMinutes} dk hedefini bitir, ödülünü hak et!",
                        japanesePhrase = "先に勉強を終わらせてからだよ！",
                        romaji = "Saki ni benkyou o owarasete kara da yo!",
                        turkishHint = "Önce dersini bitirdikten sonra!",
                        emotion = CompanionEmotion.POUT
                    )
                    CompanionMood.NEUTRAL -> CompanionReplyPayload(
                        reply = "Japonca'da bunu **${word.kanji}** (*$romaji*) kelimesiyle kolayca söyleyebilirsin! İşte kalıbı:",
                        japanesePhrase = "${word.kanji}${jpSuffix}です。",
                        romaji = "$romaji $romajiSuffix desu.",
                        turkishHint = "${topicTr.replaceFirstChar { it.uppercase() }} istiyorum.",
                        emotion = CompanionEmotion.HAPPY
                    )
                    CompanionMood.FLIRTY -> CompanionReplyPayload(
                        reply = "Sen iste yeter~ **${word.kanji}** (*$romaji*) kelimesini bugün senin için yıldızlı notlara ekledim ✨",
                        japanesePhrase = "${word.kanji}${jpSuffix}な、一緒に叶えようね。",
                        romaji = "$romaji $romajiSuffix na, issho ni kanaeyou ne.",
                        turkishHint = "Bunu birlikte gerçekleştirelim.",
                        emotion = CompanionEmotion.BLUSH
                    )
                }
            }
            else -> {
                val adjOrNounPhrase = if (isAdj) "${word.kanji}ね！" else "${word.kanji}、いいね！"
                val adjOrNounRomaji = if (isAdj) "$romaji ne!" else "$romaji, ii ne!"
                when (mood) {
                    CompanionMood.POUTING -> CompanionReplyPayload(
                        reply = "Hmm, \"$topicTr\" (**${word.kanji}** / *$romaji*)... Güzel kelime, bari bunu defterine not al da boşa gitmesin!",
                        japanesePhrase = "${word.kanji}をちゃんと覚えてよね！",
                        romaji = "$romaji o chanto oboete yo ne!",
                        turkishHint = "${word.kanji} kelimesini düzgünce ezberle!",
                        emotion = CompanionEmotion.POUT
                    )
                    CompanionMood.NEUTRAL -> CompanionReplyPayload(
                        reply = "Harika! \"$topicTr\" Japonca'da **${word.kanji}** (${word.kana} • *$romaji*). İstersen \"örnek ver\" de, cümle kuralım!",
                        japanesePhrase = adjOrNounPhrase,
                        romaji = adjOrNounRomaji,
                        turkishHint = "${topicTr.replaceFirstChar { it.uppercase() }} — harika!",
                        emotion = CompanionEmotion.HAPPY
                    )
                    CompanionMood.FLIRTY -> CompanionReplyPayload(
                        reply = "Bana gününden bahsetmeni çok seviyorum~ \"$topicTr\" Japonca'da **${word.kanji}** (*$romaji*) demek!",
                        japanesePhrase = "君の話、もっと聞かせてね！",
                        romaji = "Kimi no hanashi, motto kikasete ne!",
                        turkishHint = "Bana daha fazlasını anlat!",
                        emotion = CompanionEmotion.BLUSH
                    )
                }
            }
        }
        return recordAndReturn(payload)
    }

    private fun buildTopicCommentReply(
        topicTr: String,
        word: DictWord,
        state: UserProgressState
    ): CompanionReplyPayload {
        val romaji = word.romaji.ifBlank { word.kana }
        val payload = when (state.companionMood) {
            CompanionMood.POUTING -> CompanionReplyPayload(
                reply = "\"$topicTr\" kelimesini yakaladım! Japonca'sı **${word.kanji}** (${word.kana} / *$romaji*). Sohbet güzel de ${state.selectedLevel.code} çalışmayı unutma!",
                japanesePhrase = "${word.kanji}って言うんだよ、覚えて！",
                romaji = "$romaji tte iun da yo, oboete!",
                turkishHint = "$romaji diye söylenir, ezberle!",
                emotion = CompanionEmotion.POUT
            )
            CompanionMood.NEUTRAL -> CompanionReplyPayload(
                reply = "\"$topicTr\" deyince aklıma hemen Japonca karşılığı geldi: **${word.kanji}** (${word.kana} • *$romaji*). Anlamı: ${word.trList.take(2).joinToString(", ")}.",
                japanesePhrase = "${word.kanji}、いい言葉だね！",
                romaji = "$romaji, ii kotoba da ne!",
                turkishHint = "${word.kanji}, güzel bir kelime!",
                emotion = CompanionEmotion.HAPPY
            )
            CompanionMood.FLIRTY -> CompanionReplyPayload(
                reply = "\"$topicTr\" kelimesini Japonca'ya çevirdim senin için~ **${word.kanji}** (${word.kana} / *$romaji*) ✨ İstersen \"örnek ver\" diyebilirsin!",
                japanesePhrase = "${word.kanji}だよ、一緒に覚えようね。",
                romaji = "$romaji da yo, issho ni oboeyou ne.",
                turkishHint = "$romaji demek, birlikte ezberleyelim.",
                emotion = CompanionEmotion.BLUSH
            )
        }
        return recordAndReturn(payload)
    }

    private fun buildContextualExampleForWord(
        word: DictWord,
        topicTr: String,
        state: UserProgressState
    ): CompanionReplyPayload {
        val romaji = word.romaji.ifBlank { word.kana }
        val isVerb = word.pos.contains("fiil", ignoreCase = true)
        val isAdj = word.pos.contains("sıfat", ignoreCase = true) || word.pos.contains("sifat", ignoreCase = true)
        val (jp, rj, tr) = when {
            isDrinkWord(topicTr, word) -> Triple(
                "毎日${word.kanji}を飲みます。",
                "Mainichi $romaji o nomimasu.",
                "Her gün $topicTr içerim."
            )
            isFoodWord(topicTr, word) -> Triple(
                "この${word.kanji}はとても美味しいです。",
                "Kono $romaji wa totemo oishii desu.",
                "Bu $topicTr çok lezzetli."
            )
            isVerb -> Triple(
                "今日も一緒に${word.kanji}。",
                "Kyou mo issho ni $romaji.",
                "Bugün de birlikte ($topicTr)."
            )
            isAdj -> Triple(
                "今日はとても${word.kanji}ですね。",
                "Kyou wa totemo $romaji desu ne.",
                "Bugün gerçekten çok $topicTr, değil mi?"
            )
            else -> Triple(
                "これは私の${word.kanji}です。",
                "Kore wa watashi no $romaji desu.",
                "Bu benim $topicTr."
            )
        }
        val reply = when (state.companionMood) {
            CompanionMood.POUTING -> "Al bakalım örnek cümle, bunu sesli tekrar et: **$jp** ($tr)"
            CompanionMood.NEUTRAL -> "**${word.kanji}** ($topicTr) için günlük örnek cümle:"
            CompanionMood.FLIRTY -> "Senin için şirin bir örnek cümle hazırladım~ Dinle butonuna basıp birlikte söyleyelim ✨"
        }
        return recordAndReturn(
            CompanionReplyPayload(
                reply = reply,
                japanesePhrase = jp,
                romaji = rj,
                turkishHint = tr,
                emotion = defaultEmotionFor(state.companionMood)
            )
        )
    }

    private fun buildTeachWordReply(
        state: UserProgressState,
        pack: CompanionDialoguePack,
        dict: DictionaryIndex
    ): CompanionReplyPayload {
        val levelCode = state.selectedLevel.code
        val bucket = dict.jlptWordsByLevel[levelCode].orEmpty().ifEmpty { dict.words }
        val word = bucket[Math.floorMod(teachWordIndex++, bucket.size)]
        lastWord = word
        lastTopic = word.primaryTr

        val templates = pack.teachWordTemplates[state.companionMood.code].orEmpty()
        val chosen = pickNonRepeating(templates) ?: DialogueLine(
            reply = "İşte {wordJlpt} seviyenden bir kelime: **{wordKanji}** ({wordKana} / {wordRomaji}) → **{wordTr}**.",
            japanesePhrase = "一緒に覚えよう！",
            romaji = "Issho ni oboeyou!",
            turkishHint = "Birlikte ezberleyelim!",
            emotion = defaultEmotionFor(state.companionMood)
        )
        return materialize(chosen, state, word)
    }

    private fun extractTopicWord(normMessage: String, dict: DictionaryIndex): Pair<String, DictWord>? {
        val tokens = normMessage.split(Regex("\\s+")).filter { it.length >= 2 }
        // Try 2-word topics first (e.g., "yeşil çay", "meyve suyu")
        for (i in 0 until tokens.size - 1) {
            val bigram = "${tokens[i]} ${tokens[i + 1]}"
            val asciiBigram = OfflineDictionaryRepository.foldTurkishDiacritics(bigram)
            if (asciiBigram in stopWords) continue
            OfflineDictionaryRepository.findBestTurkishWord(bigram, dict)?.let { return bigram to it }
        }
        // Then meaningful single-word topics (longest non-stopword first)
        val candidates = tokens
            .filter { OfflineDictionaryRepository.foldTurkishDiacritics(it) !in stopWords }
            .sortedByDescending { it.length }
        for (token in candidates) {
            OfflineDictionaryRepository.findBestTurkishWord(token, dict)?.let { return token to it }
            OfflineDictionaryRepository.findByJapaneseOrRomaji(token, dict)?.let { return it.primaryTr to it }
        }
        return null
    }

    private fun detectIntentFromPack(asciiMessage: String, pack: CompanionDialoguePack): String? {
        var bestIntent: String? = null
        var bestLength = 0
        for ((intent, keywords) in pack.intentKeywords) {
            for (kw in keywords) {
                val foldedKw = OfflineDictionaryRepository.foldTurkishDiacritics(kw.lowercase(Locale.US))
                if (foldedKw.isNotEmpty() && asciiMessage.contains(foldedKw) && foldedKw.length > bestLength) {
                    bestIntent = intent
                    bestLength = foldedKw.length
                }
            }
        }
        return bestIntent
    }

    private fun isDrinkWord(topicTr: String, word: DictWord): Boolean {
        val folded = OfflineDictionaryRepository.foldTurkishDiacritics(topicTr)
        if (drinkKeywords.any { folded.contains(it) }) return true
        return word.kanji in setOf("コーヒー", "お茶", "緑茶", "水", "牛乳", "紅茶", "ジュース", "お酒", "ビール")
    }

    private fun isFoodWord(topicTr: String, word: DictWord): Boolean {
        val folded = OfflineDictionaryRepository.foldTurkishDiacritics(topicTr)
        if (foodKeywords.any { folded.contains(it) }) return true
        return word.kanji in setOf("ラーメン", "寿司", "ご飯", "パン", "ケーキ", "りんご", "カレー", "うどん", "そば", "おにぎり")
    }

    private fun materialize(
        line: DialogueLine,
        state: UserProgressState,
        word: DictWord? = null
    ): CompanionReplyPayload {
        val costumeName = CostumeCatalog.byId(state.selectedCostumeId).nameTr
        fun fill(raw: String): String {
            var out = raw
                .replace("{streak}", state.streakDays.toString())
                .replace("{minutes}", state.todayStudiedMinutes.toString())
                .replace("{jlpt}", state.selectedLevel.code)
                .replace("{costume}", costumeName)
                .replace("{poutDays}", state.poutDaysLeft.coerceAtLeast(1).toString())
            if (word != null) {
                out = out
                    .replace("{wordKanji}", word.kanji)
                    .replace("{wordKana}", word.kana)
                    .replace("{wordRomaji}", word.romaji.ifBlank { word.kana })
                    .replace("{wordTr}", word.primaryTr)
                    .replace("{wordJlpt}", word.jlpt)
            }
            return out
        }
        return recordAndReturn(
            CompanionReplyPayload(
                reply = fill(line.reply),
                japanesePhrase = fill(line.japanesePhrase),
                romaji = fill(line.romaji),
                turkishHint = fill(line.turkishHint),
                emotion = line.emotion
            )
        )
    }

    private fun pickNonRepeating(options: List<DialogueLine>): DialogueLine? {
        if (options.isEmpty()) return null
        val fresh = options.filter { it.reply !in recentReplies }
        val pool = fresh.ifEmpty { options }
        return pool.random()
    }

    private fun recordAndReturn(payload: CompanionReplyPayload): CompanionReplyPayload {
        synchronized(recentReplies) {
            recentReplies.addLast(payload.reply)
            while (recentReplies.size > 5) {
                recentReplies.removeFirst()
            }
        }
        return payload
    }

    private fun defaultEmotionFor(mood: CompanionMood): CompanionEmotion = when (mood) {
        CompanionMood.POUTING -> CompanionEmotion.POUT
        CompanionMood.NEUTRAL -> CompanionEmotion.HAPPY
        CompanionMood.FLIRTY -> CompanionEmotion.BLUSH
    }

    private fun fallbackLineForMood(mood: CompanionMood): DialogueLine = when (mood) {
        CompanionMood.POUTING -> DialogueLine(
            "Humph! Hâlâ {poutDays} gün tribin var. Bugünkü {jlpt} hedefini bitir de göreyim!",
            "ちゃんと勉強してよ！",
            "Chanto benkyou shite yo!",
            "Doğru düzgün çalış artık!",
            CompanionEmotion.POUT
        )
        CompanionMood.NEUTRAL -> DialogueLine(
            "Bugün {jlpt} çalışmaya hazır mısın? İstersen bir kelime sor ya da sohbet edelim!",
            "今日も一緒に頑張ろうね！",
            "Kyou mo issho ni ganbarou ne!",
            "Bugün de birlikte gayret edelim!",
            CompanionEmotion.HAPPY
        )
        CompanionMood.FLIRTY -> DialogueLine(
            "{streak} günlük serinle harikasın~ Seninle Japonca çalışmak çok keyifli ✨",
            "今日も会えて嬉しいな。",
            "Kyou mo aete ureshii na.",
            "Bugün de seninle buluştuğum için çok mutluyum.",
            CompanionEmotion.BLUSH
        )
    }

    private fun loadPack(): CompanionDialoguePack {
        cachedPack?.let { return it }
        synchronized(this) {
            cachedPack?.let { return it }
            val parsed = parsePackFromAssets()
            cachedPack = parsed
            return parsed
        }
    }

    private fun parsePackFromAssets(): CompanionDialoguePack {
        return try {
            val raw = context.applicationContext.assets.open("companionDialogues.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val root = JSONObject(raw)

            // quickReplies
            val quickMap = mutableMapOf<String, List<CompanionQuickReply>>()
            root.optJSONObject("quickReplies")?.let { qrObj ->
                qrObj.keys().forEach { mood ->
                    val arr = qrObj.optJSONArray(mood) ?: JSONArray()
                    val list = mutableListOf<CompanionQuickReply>()
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val label = item.optString("label").trim()
                        val text = item.optString("text").trim()
                        if (label.isNotEmpty() && text.isNotEmpty()) {
                            list += CompanionQuickReply(label, text)
                        }
                    }
                    quickMap[mood] = list
                }
            }

            // intentKeywords
            val intentMap = mutableMapOf<String, List<String>>()
            root.optJSONObject("intentKeywords")?.let { ikObj ->
                ikObj.keys().forEach { intent ->
                    val arr = ikObj.optJSONArray(intent) ?: JSONArray()
                    intentMap[intent] = (0 until arr.length()).mapNotNull { arr.optString(it).trim().takeIf { s -> s.isNotEmpty() } }
                }
            }

            // timeGreetings
            val timeMap = mutableMapOf<String, Map<String, List<DialogueLine>>>()
            root.optJSONObject("timeGreetings")?.let { tgObj ->
                tgObj.keys().forEach { mood ->
                    val periodsObj = tgObj.optJSONObject(mood) ?: return@forEach
                    val inner = mutableMapOf<String, List<DialogueLine>>()
                    periodsObj.keys().forEach { period ->
                        inner[period] = parseDialogueArray(periodsObj.optJSONArray(period))
                    }
                    timeMap[mood] = inner
                }
            }

            // costumeReactions
            val costumeMap = mutableMapOf<String, Map<String, List<DialogueLine>>>()
            root.optJSONObject("costumeReactions")?.let { crObj ->
                crObj.keys().forEach { costumeId ->
                    val moodObj = crObj.optJSONObject(costumeId) ?: return@forEach
                    val inner = mutableMapOf<String, List<DialogueLine>>()
                    moodObj.keys().forEach { mood ->
                        inner[mood] = parseDialogueArray(moodObj.optJSONArray(mood))
                    }
                    costumeMap[costumeId] = inner
                }
            }

            // teachWordTemplates
            val teachMap = mutableMapOf<String, List<DialogueLine>>()
            root.optJSONObject("teachWordTemplates")?.let { twObj ->
                twObj.keys().forEach { mood ->
                    teachMap[mood] = parseDialogueArray(twObj.optJSONArray(mood))
                }
            }

            // dialogues
            val dialoguesMap = mutableMapOf<String, Map<String, List<DialogueLine>>>()
            root.optJSONObject("dialogues")?.let { dObj ->
                dObj.keys().forEach { mood ->
                    val intentsObj = dObj.optJSONObject(mood) ?: return@forEach
                    val inner = mutableMapOf<String, List<DialogueLine>>()
                    intentsObj.keys().forEach { intent ->
                        inner[intent] = parseDialogueArray(intentsObj.optJSONArray(intent))
                    }
                    dialoguesMap[mood] = inner
                }
            }

            CompanionDialoguePack(
                quickReplies = quickMap,
                intentKeywords = intentMap,
                timeGreetings = timeMap,
                costumeReactions = costumeMap,
                teachWordTemplates = teachMap,
                dialogues = dialoguesMap
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse companionDialogues.json", e)
            CompanionDialoguePack(emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap(), emptyMap())
        }
    }

    private fun parseDialogueArray(arr: JSONArray?): List<DialogueLine> {
        if (arr == null) return emptyList()
        val list = mutableListOf<DialogueLine>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val reply = obj.optString("reply").trim()
            if (reply.isEmpty()) continue
            list += DialogueLine(
                reply = reply,
                japanesePhrase = obj.optString("japanesePhrase").trim(),
                romaji = obj.optString("romaji").trim(),
                turkishHint = obj.optString("turkishHint").trim(),
                emotion = CompanionEmotion.fromCode(obj.optString("emotion"))
            )
        }
        return list
    }
}
