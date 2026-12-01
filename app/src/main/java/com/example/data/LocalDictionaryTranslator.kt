package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.AlternativeExpression
import com.example.model.GrammarTagType
import com.example.model.TranslationDirection
import com.example.model.TranslationResult
import com.example.model.TranslationTokenAnalysis
import com.example.model.TranslationTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale

private const val TAG = "LocalDictionaryTranslator"

private data class DictParticle(
    val surface: String,
    val reading: String,
    val romaji: String,
    val role: String,
    val tr: String
)

private data class DictWord(
    val id: String,
    val kanji: String,
    val kana: String,
    val romaji: String,
    val trList: List<String>,
    val pos: String,
    val jlpt: String,
    val category: String
) {
    val primaryTr: String get() = trList.firstOrNull().orEmpty()
}

private data class DictPhrase(
    val kanji: String,
    val kana: String,
    val romaji: String,
    val tr: String,
    val tone: String,
    val category: String
)

private data class DictAuxiliary(
    val surface: String,
    val reading: String,
    val romaji: String,
    val roleTr: String,
    val meaningTr: String,
    val tagType: GrammarTagType
)

private data class DictionaryIndex(
    val particles: List<DictParticle>,
    val words: List<DictWord>,
    val phrases: List<DictPhrase>,
    val jpSurfaceMap: Map<String, Any>,
    val jpSurfacesLongestFirst: List<String>
)

/**
 * 100% offline Japanese <-> Turkish translator and grammar analyzer backed by `dictionary.json`
 * (bundled from `app/src/data/dictionary.json`) and built-in KotoBi lexical tables.
 * Makes zero external network or AI API calls.
 */
class LocalDictionaryTranslator(private val context: Context) {

    @Volatile
    private var cachedIndex: DictionaryIndex? = null

    private val trLocale = Locale("tr", "TR")

    private val commonAuxiliaries: List<DictAuxiliary> = listOf(
        DictAuxiliary("ございます", "ございます", "gozaimasu", "Resmi yardımcı fiil", "saygılı bulunuş / nezaket eki", GrammarTagType.AUXILIARY),
        DictAuxiliary("でございます", "でございます", "de gozaimasu", "Resmi bildirme eki (Keigo)", "-dir / -dır (çok resmi)", GrammarTagType.AUXILIARY),
        DictAuxiliary("いたしました", "いたしました", "itashimashita", "Alçakgönüllü fiil (Keigo)", "yaptım (resmi)", GrammarTagType.AUXILIARY),
        DictAuxiliary("いたします", "いたします", "itashimasu", "Alçakgönüllü fiil (Keigo)", "yaparım / ediyorum (resmi)", GrammarTagType.AUXILIARY),
        DictAuxiliary("ていました", "ていました", "te imashita", "Şimdiki/sürekli geçmiş", "-yordu", GrammarTagType.AUXILIARY),
        DictAuxiliary("ています", "ています", "te imasu", "Şimdiki/sürekli zaman", "-yor / -makta", GrammarTagType.AUXILIARY),
        DictAuxiliary("ている", "ている", "te iru", "Sürekli durum (günlük)", "-yor / halinde", GrammarTagType.AUXILIARY),
        DictAuxiliary("ください", "ください", "kudasai", "Rica kalıbı", "lütfen ... yapınız", GrammarTagType.AUXILIARY),
        DictAuxiliary("ませんでした", "ませんでした", "masen deshita", "Kibar olumsuz geçmiş", "-madı / -medi", GrammarTagType.AUXILIARY),
        DictAuxiliary("ました", "ました", "mashita", "Kibar geçmiş zaman", "-dı / -di", GrammarTagType.AUXILIARY),
        DictAuxiliary("ません", "ません", "masen", "Kibar olumsuz", "-maz / -mez", GrammarTagType.AUXILIARY),
        DictAuxiliary("でしょう", "でしょう", "deshou", "Kibar tahmin eki", "olsa gerek / sanırım", GrammarTagType.AUXILIARY),
        DictAuxiliary("でした", "でした", "deshita", "Kibar geçmiş bildirme", "-idi", GrammarTagType.AUXILIARY),
        DictAuxiliary("ます", "ます", "masu", "Kibar fiil eki", "kibar geniş/şimdiki zaman", GrammarTagType.AUXILIARY),
        DictAuxiliary("です", "です", "desu", "Kibar bildirme eki", "-dir / -dır (kibar)", GrammarTagType.AUXILIARY),
        DictAuxiliary("たい", "たい", "tai", "İstek eki", "-mek istiyor", GrammarTagType.AUXILIARY),
        DictAuxiliary("ない", "ない", "nai", "Olumsuzluk eki", "değil / -ma", GrammarTagType.AUXILIARY),
        DictAuxiliary("だ", "だ", "da", "Günlük bildirme eki", "-dir (samimi)", GrammarTagType.AUXILIARY)
    )

    suspend fun translateAndAnalyze(
        sourceText: String,
        direction: TranslationDirection,
        tone: TranslationTone
    ): TranslationResult = withContext(Dispatchers.Default) {
        val index = loadIndex()
        val cleaned = sourceText.trim()
        if (direction == TranslationDirection.JA_TO_TR) {
            translateJaToTr(cleaned, index)
        } else {
            translateTrToJa(cleaned, tone, index)
        }
    }

    private fun loadIndex(): DictionaryIndex {
        cachedIndex?.let { return it }
        synchronized(this) {
            cachedIndex?.let { return it }
            val particles = mutableListOf<DictParticle>()
            val words = mutableListOf<DictWord>()
            val phrases = mutableListOf<DictPhrase>()

            try {
                val jsonText = context.assets.open("dictionary.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                val root = JSONObject(jsonText)

                val pArr = root.optJSONArray("particles")
                if (pArr != null) {
                    for (i in 0 until pArr.length()) {
                        val obj = pArr.optJSONObject(i) ?: continue
                        val surface = obj.optString("surface").trim()
                        if (surface.isNotEmpty()) {
                            particles += DictParticle(
                                surface = surface,
                                reading = obj.optString("reading", surface).trim(),
                                romaji = obj.optString("romaji").trim(),
                                role = obj.optString("role", "Edat").trim(),
                                tr = obj.optString("tr").trim()
                            )
                        }
                    }
                }

                val wArr = root.optJSONArray("words")
                if (wArr != null) {
                    for (i in 0 until wArr.length()) {
                        val obj = wArr.optJSONObject(i) ?: continue
                        val kanji = obj.optString("kanji").trim()
                        val kana = obj.optString("kana", kanji).trim()
                        val trArr = obj.optJSONArray("tr")
                        val trList = buildList {
                            if (trArr != null) {
                                for (j in 0 until trArr.length()) {
                                    val t = trArr.optString(j).trim()
                                    if (t.isNotEmpty()) add(t)
                                }
                            } else {
                                val single = obj.optString("tr").trim()
                                if (single.isNotEmpty()) add(single)
                            }
                        }
                        if ((kanji.isNotEmpty() || kana.isNotEmpty()) && trList.isNotEmpty()) {
                            words += DictWord(
                                id = obj.optString("id", "w_$i"),
                                kanji = kanji.ifEmpty { kana },
                                kana = kana.ifEmpty { kanji },
                                romaji = obj.optString("romaji").trim(),
                                trList = trList,
                                pos = obj.optString("pos", "isim").trim(),
                                jlpt = obj.optString("jlpt", "N5").trim(),
                                category = obj.optString("category", "Genel").trim()
                            )
                        }
                    }
                }

                val phArr = root.optJSONArray("phrases")
                if (phArr != null) {
                    for (i in 0 until phArr.length()) {
                        val obj = phArr.optJSONObject(i) ?: continue
                        val kanji = obj.optString("kanji").trim()
                        val kana = obj.optString("kana", kanji).trim()
                        val tr = obj.optString("tr").trim()
                        if ((kanji.isNotEmpty() || kana.isNotEmpty()) && tr.isNotEmpty()) {
                            phrases += DictPhrase(
                                kanji = kanji.ifEmpty { kana },
                                kana = kana.ifEmpty { kanji },
                                romaji = obj.optString("romaji").trim(),
                                tr = tr,
                                tone = obj.optString("tone", "kibar").trim(),
                                category = obj.optString("category", "Günlük").trim()
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load dictionary.json from assets", e)
            }

            // Merge built-in KotoBi vocabulary and phrases as supplementary offline entries
            val existingKanji = words.map { it.kanji }.toHashSet()
            KotoBiContent.vocabulary.forEach { v ->
                if (v.kanji !in existingKanji) {
                    words += DictWord(
                        id = v.id,
                        kanji = v.kanji,
                        kana = v.reading,
                        romaji = v.romaji,
                        trList = v.meaningTr.split(",", "/", ";").map { it.trim() }.filter { it.isNotEmpty() },
                        pos = v.partOfSpeechTr.lowercase(trLocale),
                        jlpt = v.level.code,
                        category = v.category.labelTr
                    )
                    existingKanji += v.kanji
                }
            }

            val existingPhrases = phrases.map { it.kanji }.toHashSet()
            KotoBiContent.quickPhrases.forEach { p ->
                if (p.japanese !in existingPhrases) {
                    phrases += DictPhrase(
                        kanji = p.japanese,
                        kana = p.reading,
                        romaji = p.romaji,
                        tr = p.turkish,
                        tone = "kibar",
                        category = p.categoryTr
                    )
                    existingPhrases += p.japanese
                }
            }

            // Build longest-match lookup map for Japanese tokenization
            val surfaceMap = LinkedHashMap<String, Any>()
            words.forEach { w ->
                surfaceMap.putIfAbsent(w.kanji, w)
                if (w.kana != w.kanji && w.kana.length >= 2) {
                    surfaceMap.putIfAbsent(w.kana, w)
                }
            }
            commonAuxiliaries.forEach { aux ->
                surfaceMap.putIfAbsent(aux.surface, aux)
            }
            particles.forEach { p ->
                surfaceMap[p.surface] = p
            }

            val sortedSurfaces = surfaceMap.keys.sortedByDescending { it.length }
            val built = DictionaryIndex(
                particles = particles,
                words = words,
                phrases = phrases,
                jpSurfaceMap = surfaceMap,
                jpSurfacesLongestFirst = sortedSurfaces
            )
            cachedIndex = built
            return built
        }
    }

    private fun translateJaToTr(
        input: String,
        index: DictionaryIndex
    ): TranslationResult {
        val normInput = stripJapanesePunctuation(input)

        // 1. Direct phrase match
        val exactPhrase = index.phrases.firstOrNull {
            stripJapanesePunctuation(it.kanji) == normInput ||
                stripJapanesePunctuation(it.kana) == normInput
        }

        // 2. Direct single-word match
        val exactWord = if (exactPhrase == null) {
            index.words.firstOrNull {
                it.kanji == normInput || it.kana == normInput || it.romaji.equals(normInput, ignoreCase = true)
            }
        } else null

        val breakdown = analyzeJapaneseSentence(input, index)
        val joinedReading = if (exactPhrase != null) {
            exactPhrase.kana
        } else if (exactWord != null) {
            exactWord.kana
        } else {
            breakdown.joinToString("") { it.reading.ifBlank { it.surface } }
        }

        val joinedRomaji = if (exactPhrase != null) {
            exactPhrase.romaji
        } else if (exactWord != null) {
            exactWord.romaji
        } else {
            breakdown
                .filterNot { it.isPunctuation }
                .mapNotNull { it.romaji.takeIf { r -> r.isNotBlank() } }
                .joinToString(" ")
        }

        val turkishTranslation = when {
            exactPhrase != null -> exactPhrase.tr
            exactWord != null -> exactWord.trList.joinToString(" / ")
            else -> buildTurkishGlossFromTokens(breakdown)
        }

        val detectedTone = when {
            exactPhrase?.tone == "gunluk" -> TranslationTone.CASUAL
            exactPhrase?.tone == "resmi" || input.contains("ございま") || input.contains("いたしま") -> TranslationTone.FORMAL
            input.contains("です") || input.contains("ます") -> TranslationTone.POLITE
            else -> TranslationTone.CASUAL
        }

        val alternatives = buildJaAlternatives(
            sourceJapanese = input,
            matchedPhrase = exactPhrase,
            matchedWord = exactWord,
            index = index
        )

        return TranslationResult(
            id = "tr_local_${System.currentTimeMillis()}",
            direction = TranslationDirection.JA_TO_TR,
            tone = detectedTone,
            sourceText = input,
            translatedText = turkishTranslation,
            japaneseText = input,
            japaneseReading = joinedReading,
            japaneseRomaji = joinedRomaji,
            turkishText = turkishTranslation,
            breakdown = breakdown,
            alternatives = alternatives,
            timestampMillis = System.currentTimeMillis()
        )
    }

    private fun translateTrToJa(
        input: String,
        tone: TranslationTone,
        index: DictionaryIndex
    ): TranslationResult {
        val normInput = normalizeTurkish(input)
        val asciiInput = foldTurkishDiacritics(normInput)
        val preferredToneCode = when (tone) {
            TranslationTone.CASUAL -> "gunluk"
            TranslationTone.POLITE -> "kibar"
            TranslationTone.FORMAL -> "resmi"
        }

        // 1. Phrase matching (exact or high keyword similarity, prioritizing requested tone)
        val phraseMatches = index.phrases.mapNotNull { phrase ->
            val pNorm = normalizeTurkish(phrase.tr)
            val pAscii = foldTurkishDiacritics(pNorm)
            val cleanedPhraseBase = pNorm.substringBefore("(").trim()
            val cleanedPhraseAscii = foldTurkishDiacritics(cleanedPhraseBase)
            val score = when {
                normInput == pNorm || normInput == cleanedPhraseBase -> 100
                asciiInput == pAscii || asciiInput == cleanedPhraseAscii -> 95
                pNorm.split("/").any { normalizeTurkish(it) == normInput } -> 92
                pAscii.split("/").any { foldTurkishDiacritics(normalizeTurkish(it)) == asciiInput } -> 88
                normInput.length >= 4 && (cleanedPhraseBase.contains(normInput) || normInput.contains(cleanedPhraseBase)) && cleanedPhraseBase.length >= 4 -> 72
                else -> tokenOverlapScore(asciiInput, cleanedPhraseAscii)
            }
            if (score >= 60) {
                val toneBonus = when {
                    phrase.tone == preferredToneCode -> 12
                    tone == TranslationTone.FORMAL && phrase.tone == "kibar" -> 6
                    else -> 0
                }
                Triple(phrase, score + toneBonus, score)
            } else null
        }.sortedByDescending { it.second }

        val bestPhrase = phraseMatches.firstOrNull()?.first
        if (bestPhrase != null) {
            val adapted = adaptJapaneseTone(
                kanji = bestPhrase.kanji,
                kana = bestPhrase.kana,
                romaji = bestPhrase.romaji,
                sourceTone = bestPhrase.tone,
                targetTone = tone
            )
            val breakdown = analyzeJapaneseSentence(adapted.first, index)
            val alternatives = buildTrToJaAlternatives(
                primaryJapanese = adapted.first,
                basePhrase = bestPhrase,
                phraseCandidates = phraseMatches.map { it.first },
                targetTone = tone,
                index = index
            )
            return TranslationResult(
                id = "tr_local_${System.currentTimeMillis()}",
                direction = TranslationDirection.TR_TO_JA,
                tone = tone,
                sourceText = input,
                translatedText = adapted.first,
                japaneseText = adapted.first,
                japaneseReading = adapted.second,
                japaneseRomaji = adapted.third,
                turkishText = input,
                breakdown = breakdown,
                alternatives = alternatives,
                timestampMillis = System.currentTimeMillis()
            )
        }

        // 2. Single-word or multi-word compositional dictionary translation
        val exactWord = findBestTurkishWordMatch(normInput, asciiInput, index)
        if (exactWord != null && normInput.split(" ").size <= 2) {
            val composed = applyToneToWord(exactWord, tone)
            val breakdown = analyzeJapaneseSentence(composed.first, index)
            val alternatives = buildWordToneAlternatives(exactWord, tone)
            return TranslationResult(
                id = "tr_local_${System.currentTimeMillis()}",
                direction = TranslationDirection.TR_TO_JA,
                tone = tone,
                sourceText = input,
                translatedText = composed.first,
                japaneseText = composed.first,
                japaneseReading = composed.second,
                japaneseRomaji = composed.third,
                turkishText = input,
                breakdown = breakdown,
                alternatives = alternatives,
                timestampMillis = System.currentTimeMillis()
            )
        }

        // 3. Multi-word Turkish sentence composition using local dictionary
        val rawWords = normInput.split(Regex("\\s+")).filter { it.isNotBlank() }
        val matchedEntries = mutableListOf<Pair<String, DictWord>>()
        var i = 0
        while (i < rawWords.size) {
            var matched: Pair<String, DictWord>? = null
            // Try 2-word Turkish expressions first (e.g. "yeşil çay", "çok güzel")
            if (i + 1 < rawWords.size) {
                val bigram = "${rawWords[i]} ${rawWords[i + 1]}"
                val w2 = findBestTurkishWordMatch(bigram, foldTurkishDiacritics(bigram), index)
                if (w2 != null) {
                    matched = bigram to w2
                    i += 2
                }
            }
            if (matched == null) {
                val token = rawWords[i]
                val w1 = findBestTurkishWordMatch(token, foldTurkishDiacritics(token), index)
                if (w1 != null) {
                    matched = token to w1
                }
                i += 1
            }
            if (matched != null) {
                matchedEntries += matched
            }
        }

        if (matchedEntries.isEmpty()) {
            val fallbackMsg = "Bu ifade yerel sözlükte birebir bulunamadı; daha sade kelimelerle (ör. \"Merhaba\", \"su\", \"Japonca çalışmak\") deneyebilirsin."
            val suggestionAlts = index.phrases.take(2).map { p ->
                AlternativeExpression(
                    japanese = p.kanji,
                    reading = p.kana,
                    romaji = p.romaji,
                    nuanceTr = "Sık kullanılan örnek: ${p.tr}"
                )
            }
            return TranslationResult(
                id = "tr_local_${System.currentTimeMillis()}",
                direction = TranslationDirection.TR_TO_JA,
                tone = tone,
                sourceText = input,
                translatedText = fallbackMsg,
                japaneseText = "",
                japaneseReading = "",
                japaneseRomaji = "",
                turkishText = input,
                breakdown = emptyList(),
                alternatives = suggestionAlts,
                timestampMillis = System.currentTimeMillis()
            )
        }

        val composedSentence = composeJapaneseFromWords(matchedEntries, tone, input.endsWith("?"))
        val breakdown = analyzeJapaneseSentence(composedSentence.first, index)
        val altTones = TranslationTone.entries.filter { it != tone }.take(2).map { altTone ->
            val alt = composeJapaneseFromWords(matchedEntries, altTone, input.endsWith("?"))
            AlternativeExpression(
                japanese = alt.first,
                reading = alt.second,
                romaji = alt.third,
                nuanceTr = "${altTone.labelTr} (${altTone.jpTag}) tonunda kullanım"
            )
        }

        return TranslationResult(
            id = "tr_local_${System.currentTimeMillis()}",
            direction = TranslationDirection.TR_TO_JA,
            tone = tone,
            sourceText = input,
            translatedText = composedSentence.first,
            japaneseText = composedSentence.first,
            japaneseReading = composedSentence.second,
            japaneseRomaji = composedSentence.third,
            turkishText = input,
            breakdown = breakdown,
            alternatives = altTones,
            timestampMillis = System.currentTimeMillis()
        )
    }

    private fun analyzeJapaneseSentence(
        sentence: String,
        index: DictionaryIndex
    ): List<TranslationTokenAnalysis> {
        val tokens = mutableListOf<TranslationTokenAnalysis>()
        var pos = 0
        val unknownBuffer = StringBuilder()

        fun flushUnknown() {
            if (unknownBuffer.isEmpty()) return
            val raw = unknownBuffer.toString()
            unknownBuffer.clear()
            tokens += TranslationTokenAnalysis(
                surface = raw,
                reading = raw,
                romaji = kanaToRomaji(raw),
                meaningTr = "Metin parçası / çekim",
                grammarRoleTr = "İfade",
                tagType = GrammarTagType.EXPRESSION,
                isPunctuation = false
            )
        }

        while (pos < sentence.length) {
            val ch = sentence[pos]
            if (ch.isWhitespace()) {
                flushUnknown()
                pos++
                continue
            }
            if (isJapaneseOrAsciiPunctuation(ch)) {
                flushUnknown()
                tokens += TranslationTokenAnalysis(
                    surface = ch.toString(),
                    reading = ch.toString(),
                    romaji = "",
                    meaningTr = "Noktalama",
                    grammarRoleTr = "Noktalama",
                    tagType = GrammarTagType.PUNCTUATION,
                    isPunctuation = true
                )
                pos++
                continue
            }

            var matchedSurface: String? = null
            for (candidate in index.jpSurfacesLongestFirst) {
                if (candidate.length <= sentence.length - pos && sentence.startsWith(candidate, pos)) {
                    matchedSurface = candidate
                    break
                }
            }

            if (matchedSurface != null) {
                flushUnknown()
                val entry = index.jpSurfaceMap[matchedSurface]
                when (entry) {
                    is DictParticle -> {
                        tokens += TranslationTokenAnalysis(
                            surface = entry.surface,
                            reading = entry.reading,
                            romaji = entry.romaji,
                            meaningTr = entry.tr,
                            grammarRoleTr = entry.role,
                            tagType = GrammarTagType.PARTICLE
                        )
                    }
                    is DictAuxiliary -> {
                        tokens += TranslationTokenAnalysis(
                            surface = entry.surface,
                            reading = entry.reading,
                            romaji = entry.romaji,
                            meaningTr = entry.meaningTr,
                            grammarRoleTr = entry.roleTr,
                            tagType = entry.tagType
                        )
                    }
                    is DictWord -> {
                        val tag = mapPosToGrammarTag(entry.pos)
                        tokens += TranslationTokenAnalysis(
                            surface = matchedSurface,
                            reading = entry.kana,
                            romaji = entry.romaji.ifBlank { kanaToRomaji(entry.kana) },
                            meaningTr = entry.trList.take(2).joinToString(", "),
                            grammarRoleTr = "${entry.pos.replaceFirstChar { it.uppercase(trLocale) }} (${entry.jlpt})",
                            tagType = tag
                        )
                    }
                }
                pos += matchedSurface.length
            } else {
                unknownBuffer.append(ch)
                pos++
            }
        }
        flushUnknown()
        return tokens
    }

    private fun buildTurkishGlossFromTokens(tokens: List<TranslationTokenAnalysis>): String {
        val meaningful = tokens.filterNot { it.isPunctuation }
        if (meaningful.isEmpty()) return "Yerel sözlükte eşleşme bulunamadı."

        val contentParts = mutableListOf<String>()
        meaningful.forEach { token ->
            when (token.tagType) {
                GrammarTagType.PARTICLE -> {
                    when (token.surface) {
                        "か" -> contentParts += "?"
                        "の" -> contentParts += "(aitlik)"
                        "と" -> contentParts += "ve"
                        "も" -> contentParts += "da"
                        "から" -> contentParts += "(-den/çünkü)"
                        "まで" -> contentParts += "(-e kadar)"
                        else -> Unit
                    }
                }
                GrammarTagType.AUXILIARY -> {
                    when (token.surface) {
                        "ません", "ない", "ませんでした" -> contentParts += "(olumsuz)"
                        "たい" -> contentParts += "istiyorum"
                        "ください" -> contentParts += "lütfen"
                        else -> Unit
                    }
                }
                else -> {
                    if (token.meaningTr != "Metin parçası / çekim") {
                        contentParts += token.meaningTr.substringBefore(",").trim()
                    }
                }
            }
        }

        if (contentParts.isEmpty()) {
            return "Sözlükte tam eşleşme bulunamadı; aşağıdaki kelime analizini inceleyebilirsin."
        }
        return contentParts
            .joinToString(" ")
            .replace(" ?", "?")
            .replaceFirstChar { it.uppercase(trLocale) }
    }

    private fun findBestTurkishWordMatch(
        normToken: String,
        asciiToken: String,
        index: DictionaryIndex
    ): DictWord? {
        if (normToken.length < 2) return null
        val stems = buildTurkishStemCandidates(normToken)
        val asciiStems = stems.map { foldTurkishDiacritics(it) }.toSet()

        // 1. Exact Turkish meaning match
        index.words.firstOrNull { w ->
            w.trList.any { tr ->
                val nt = normalizeTurkish(tr)
                nt in stems || foldTurkishDiacritics(nt) in asciiStems
            }
        }?.let { return it }

        // 2. Match against romaji if user typed Japanese in Latin script
        index.words.firstOrNull { w ->
            w.romaji.equals(asciiToken, ignoreCase = true)
        }?.let { return it }

        // 3. Prefix/contains match for longer Turkish words
        if (asciiToken.length >= 4) {
            return index.words.firstOrNull { w ->
                w.trList.any { tr ->
                    val at = foldTurkishDiacritics(normalizeTurkish(tr))
                    at.length >= 4 && (at == asciiToken || at.startsWith(asciiToken) || asciiToken.startsWith(at))
                }
            }
        }
        return null
    }

    private fun buildTurkishStemCandidates(word: String): List<String> {
        val candidates = linkedSetOf(word)
        val suffixes = listOf(
            "iyorum", "ıyorum", "uyorum", "üyorum",
            "iyorsun", "ıyorsun", "uyor", "iyor", "ıyor", "üyor",
            "mek", "mak", "ler", "lar", "leri", "ları",
            "den", "dan", "ten", "tan",
            "de", "da", "te", "ta",
            "im", "ım", "um", "üm", "in", "ın",
            "ye", "ya", "yi", "yı", "e", "a", "i", "ı", "u", "ü"
        )
        for (suffix in suffixes) {
            if (word.endsWith(suffix) && word.length - suffix.length >= 3) {
                val stem = word.removeSuffix(suffix)
                candidates += stem
                candidates += "${stem}mek"
                candidates += "${stem}mak"
            }
        }
        return candidates.toList()
    }

    private fun composeJapaneseFromWords(
        matched: List<Pair<String, DictWord>>,
        tone: TranslationTone,
        isQuestion: Boolean
    ): Triple<String, String, String> {
        val verbs = matched.filter { mapPosToGrammarTag(it.second.pos) == GrammarTagType.VERB }
        val nonVerbs = matched.filter { mapPosToGrammarTag(it.second.pos) != GrammarTagType.VERB }
        val ordered = nonVerbs + verbs

        val kanjiParts = mutableListOf<String>()
        val kanaParts = mutableListOf<String>()
        val romajiParts = mutableListOf<String>()

        ordered.forEachIndexed { idx, (trRaw, word) ->
            kanjiParts += word.kanji
            kanaParts += word.kana
            romajiParts += word.romaji.ifBlank { kanaToRomaji(word.kana) }

            if (idx < ordered.lastIndex) {
                val tag = mapPosToGrammarTag(word.pos)
                val nextTag = mapPosToGrammarTag(ordered[idx + 1].second.pos)
                when {
                    idx == 0 && (trRaw == "ben" || trRaw == "sen" || trRaw == "bu" || trRaw == "bugun" || trRaw == "bugün" || trRaw == "yarin" || trRaw == "yarın") -> {
                        kanjiParts += "は"
                        kanaParts += "は"
                        romajiParts += "wa"
                    }
                    tag == GrammarTagType.NOUN && nextTag == GrammarTagType.VERB -> {
                        val isLocation = trRaw.endsWith("de") || trRaw.endsWith("da") || trRaw.endsWith("te") || trRaw.endsWith("ta")
                        val isDirection = trRaw.endsWith("e") || trRaw.endsWith("a")
                        val p = when {
                            isLocation -> Triple("で", "で", "de")
                            isDirection -> Triple("に", "に", "ni")
                            else -> Triple("を", "を", "o")
                        }
                        kanjiParts += p.first
                        kanaParts += p.second
                        romajiParts += p.third
                    }
                    tag == GrammarTagType.NOUN && nextTag == GrammarTagType.NOUN -> {
                        kanjiParts += "の"
                        kanaParts += "の"
                        romajiParts += "no"
                    }
                }
            }
        }

        val lastWord = ordered.last().second
        val lastIsVerb = mapPosToGrammarTag(lastWord.pos) == GrammarTagType.VERB
        val ending = when (tone) {
            TranslationTone.CASUAL -> if (isQuestion) Triple("？", "？", "?") else Triple("。", "。", "")
            TranslationTone.POLITE -> when {
                lastIsVerb && lastWord.kanji.endsWith("ます") -> if (isQuestion) Triple("か。", "か。", "ka") else Triple("。", "。", "")
                isQuestion -> Triple("ですか。", "ですか。", "desu ka")
                else -> Triple("です。", "です。", "desu")
            }
            TranslationTone.FORMAL -> when {
                isQuestion -> Triple("でございますか。", "でございますか。", "de gozaimasu ka")
                else -> Triple("でございます。", "でございます。", "de gozaimasu")
            }
        }

        kanjiParts += ending.first
        kanaParts += ending.second
        if (ending.third.isNotBlank()) romajiParts += ending.third

        return Triple(
            kanjiParts.joinToString(""),
            kanaParts.joinToString(""),
            romajiParts.joinToString(" ").trim()
        )
    }

    private fun applyToneToWord(word: DictWord, tone: TranslationTone): Triple<String, String, String> {
        val baseRomaji = word.romaji.ifBlank { kanaToRomaji(word.kana) }
        return when (tone) {
            TranslationTone.CASUAL -> Triple(word.kanji, word.kana, baseRomaji)
            TranslationTone.POLITE -> Triple("${word.kanji}です", "${word.kana}です", "$baseRomaji desu")
            TranslationTone.FORMAL -> Triple("${word.kanji}でございます", "${word.kana}でございます", "$baseRomaji de gozaimasu")
        }
    }

    private fun adaptJapaneseTone(
        kanji: String,
        kana: String,
        romaji: String,
        sourceTone: String,
        targetTone: TranslationTone
    ): Triple<String, String, String> {
        if (targetTone == TranslationTone.FORMAL && sourceTone != "resmi") {
            if (kanji.endsWith("です")) {
                return Triple(
                    kanji.removeSuffix("です") + "でございます",
                    kana.removeSuffix("です") + "でございます",
                    romaji.removeSuffix("desu").trim() + " de gozaimasu"
                )
            }
        }
        return Triple(kanji, kana, romaji)
    }

    private fun buildJaAlternatives(
        sourceJapanese: String,
        matchedPhrase: DictPhrase?,
        matchedWord: DictWord?,
        index: DictionaryIndex
    ): List<AlternativeExpression> {
        val alts = mutableListOf<AlternativeExpression>()
        if (matchedPhrase != null) {
            index.phrases
                .filter { it.category == matchedPhrase.category && it.kanji != matchedPhrase.kanji }
                .take(2)
                .forEach { p ->
                    alts += AlternativeExpression(
                        japanese = p.kanji,
                        reading = p.kana,
                        romaji = p.romaji,
                        nuanceTr = "${p.tr} (${p.tone})"
                    )
                }
        } else if (matchedWord != null) {
            index.words
                .filter { it.category == matchedWord.category && it.kanji != matchedWord.kanji }
                .take(2)
                .forEach { w ->
                    alts += AlternativeExpression(
                        japanese = w.kanji,
                        reading = w.kana,
                        romaji = w.romaji,
                        nuanceTr = "${w.primaryTr} (${w.category} • ${w.jlpt})"
                    )
                }
        } else {
            index.phrases
                .filter { it.kanji != sourceJapanese }
                .take(2)
                .forEach { p ->
                    alts += AlternativeExpression(
                        japanese = p.kanji,
                        reading = p.kana,
                        romaji = p.romaji,
                        nuanceTr = "Benzer günlük ifade: ${p.tr}"
                    )
                }
        }
        return alts
    }

    private fun buildTrToJaAlternatives(
        primaryJapanese: String,
        basePhrase: DictPhrase,
        phraseCandidates: List<DictPhrase>,
        targetTone: TranslationTone,
        index: DictionaryIndex
    ): List<AlternativeExpression> {
        val result = mutableListOf<AlternativeExpression>()
        phraseCandidates
            .filter { it.kanji != primaryJapanese }
            .take(2)
            .forEach { p ->
                result += AlternativeExpression(
                    japanese = p.kanji,
                    reading = p.kana,
                    romaji = p.romaji,
                    nuanceTr = "${p.tr} (${p.tone})"
                )
            }
        if (result.isEmpty()) {
            index.phrases
                .filter { it.category == basePhrase.category && it.kanji != primaryJapanese }
                .take(2)
                .forEach { p ->
                    result += AlternativeExpression(
                        japanese = p.kanji,
                        reading = p.kana,
                        romaji = p.romaji,
                        nuanceTr = "${p.tr} (${p.tone})"
                    )
                }
        }
        if (result.isEmpty() && targetTone != TranslationTone.POLITE) {
            result += AlternativeExpression(
                japanese = basePhrase.kanji,
                reading = basePhrase.kana,
                romaji = basePhrase.romaji,
                nuanceTr = "Standart kibar kullanım"
            )
        }
        return result.take(2)
    }

    private fun buildWordToneAlternatives(word: DictWord, currentTone: TranslationTone): List<AlternativeExpression> {
        return TranslationTone.entries
            .filter { it != currentTone }
            .take(2)
            .map { altTone ->
                val adapted = applyToneToWord(word, altTone)
                AlternativeExpression(
                    japanese = adapted.first,
                    reading = adapted.second,
                    romaji = adapted.third,
                    nuanceTr = "${altTone.labelTr} (${altTone.jpTag}) tonunda ifade"
                )
            }
    }

    private fun mapPosToGrammarTag(posRaw: String): GrammarTagType {
        val p = posRaw.lowercase(trLocale)
        return when {
            p.contains("edat") -> GrammarTagType.PARTICLE
            p.contains("fiil") -> GrammarTagType.VERB
            p.contains("sıfat") || p.contains("sifat") -> GrammarTagType.ADJECTIVE
            p.contains("zarf") -> GrammarTagType.ADVERB
            p.contains("bağlaç") || p.contains("baglac") -> GrammarTagType.CONJUNCTION
            p.contains("isim") || p.contains("zamir") || p.contains("sayı") || p.contains("sayi") -> GrammarTagType.NOUN
            p.contains("yardımcı") -> GrammarTagType.AUXILIARY
            else -> GrammarTagType.EXPRESSION
        }
    }

    private fun tokenOverlapScore(a: String, b: String): Int {
        val setA = a.split(" ").filter { it.length >= 2 }.toSet()
        val setB = b.split(" ").filter { it.length >= 2 }.toSet()
        if (setA.isEmpty() || setB.isEmpty()) return 0
        val overlap = (setA intersect setB).size
        if (overlap == 0) return 0
        return ((overlap.toFloat() / maxOf(setA.size, setB.size)) * 85f).toInt()
    }

    private fun normalizeTurkish(text: String): String =
        text.lowercase(trLocale)
            .replace(Regex("[.,!?;:\"'()\\[\\]]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun foldTurkishDiacritics(text: String): String =
        text.replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')

    private fun stripJapanesePunctuation(text: String): String =
        text.replace(Regex("[。、！？!?,\\.\\s「」『』・]"), "")

    private fun isJapaneseOrAsciiPunctuation(c: Char): Boolean =
        c in "。、！？!?,.・「」『』()[]~～ー"

    private fun kanaToRomaji(kana: String): String {
        val map = mapOf(
            "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
            "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho",
            "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho",
            "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
            "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
            "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
            "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
            "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
            "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo",
            "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
            "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
            "あ" to "a", "い" to "i", "う" to "u", "え" to "e", "お" to "o",
            "か" to "ka", "き" to "ki", "く" to "ku", "け" to "ke", "こ" to "ko",
            "さ" to "sa", "し" to "shi", "す" to "su", "せ" to "se", "そ" to "so",
            "た" to "ta", "ち" to "chi", "つ" to "tsu", "て" to "te", "と" to "to",
            "な" to "na", "に" to "ni", "ぬ" to "nu", "ね" to "ne", "の" to "no",
            "は" to "ha", "ひ" to "hi", "ふ" to "fu", "へ" to "he", "ほ" to "ho",
            "ま" to "ma", "み" to "mi", "む" to "mu", "め" to "me", "も" to "mo",
            "や" to "ya", "ゆ" to "yu", "よ" to "yo",
            "ら" to "ra", "り" to "ri", "る" to "ru", "れ" to "re", "ろ" to "ro",
            "わ" to "wa", "を" to "o", "ん" to "n",
            "が" to "ga", "ぎ" to "gi", "ぐ" to "gu", "げ" to "ge", "ご" to "go",
            "ざ" to "za", "じ" to "ji", "ず" to "zu", "ぜ" to "ze", "ぞ" to "zo",
            "だ" to "da", "ぢ" to "ji", "づ" to "zu", "де" to "de", "で" to "de", "ど" to "do",
            "ば" to "ba", "び" to "bi", "ぶ" to "bu", "べ" to "be", "ぼ" to "bo",
            "ぱ" to "pa", "ぴ" to "pi", "ぷ" to "pu", "ぺ" to "pe", "ぽ" to "po"
        )
        // Normalize Katakana to Hiragana first
        val normalized = buildString {
            for (ch in kana) {
                if (ch in '\u30A1'..'\u30F6') {
                    append((ch.code - 0x60).toChar())
                } else {
                    append(ch)
                }
            }
        }
        val sb = StringBuilder()
        var idx = 0
        while (idx < normalized.length) {
            if (normalized[idx] == 'っ' && idx + 1 < normalized.length) {
                val next = map[normalized.substring(idx + 1, minOf(idx + 3, normalized.length))]
                    ?: map[normalized[idx + 1].toString()]
                if (!next.isNullOrEmpty()) sb.append(next.first())
                idx++
                continue
            }
            val two = if (idx + 2 <= normalized.length) normalized.substring(idx, idx + 2) else ""
            val twoHit = map[two]
            if (twoHit != null) {
                sb.append(twoHit)
                idx += 2
            } else {
                val one = normalized[idx].toString()
                sb.append(map[one] ?: one)
                idx++
            }
        }
        return sb.toString()
    }
}
