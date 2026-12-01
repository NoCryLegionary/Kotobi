package com.example.data

import android.content.Context
import com.example.model.AlternativeExpression
import com.example.model.GrammarTagType
import com.example.model.TranslationDirection
import com.example.model.TranslationResult
import com.example.model.TranslationTokenAnalysis
import com.example.model.TranslationTone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class StructuredJpPart(
    val surface: String,
    val reading: String,
    val romaji: String,
    val meaningTr: String,
    val grammarRoleTr: String,
    val tagType: GrammarTagType,
    val isPunctuation: Boolean = false
)

private data class LeadingGreetingMatch(
    val greetingTr: String,
    val remainder: String,
    val partsForTone: (TranslationTone) -> List<StructuredJpPart>
)

private data class ResolvedPhraseEntity(
    val surface: String,
    val reading: String,
    val romaji: String,
    val meaningTr: String,
    val grammarRoleTr: String,
    val tagType: GrammarTagType,
    val dictWord: DictWord? = null
)

/**
 * 100% offline Japanese <-> Turkish translator and grammar analyzer powered by
 * [OfflineDictionaryRepository] (6.3 MB `dictionary.json` with 39,004 words +
 * `dictionary_jlpt_core.json` particles & phrases), [TurkishKatakanaConverter] for proper
 * noun & unknown word preservation, and a natural Turkish -> Japanese pattern engine.
 */
class LocalDictionaryTranslator(private val context: Context) {

    private val trLocale = Locale("tr", "TR")

    suspend fun translateAndAnalyze(
        sourceText: String,
        direction: TranslationDirection,
        tone: TranslationTone
    ): TranslationResult = withContext(Dispatchers.Default) {
        val index = OfflineDictionaryRepository.getIndex(context)
        val cleaned = sourceText.trim()
        if (direction == TranslationDirection.JA_TO_TR) {
            translateJaToTr(cleaned, index)
        } else {
            translateTrToJa(cleaned, tone, index)
        }
    }

    private fun translateJaToTr(
        input: String,
        index: DictionaryIndex
    ): TranslationResult {
        val normInput = stripJapanesePunctuation(input)

        val exactPhrase = index.phrases.firstOrNull {
            stripJapanesePunctuation(it.kanji) == normInput ||
                stripJapanesePunctuation(it.kana) == normInput
        }

        val exactWord = if (exactPhrase == null) {
            OfflineDictionaryRepository.findByJapaneseOrRomaji(normInput, index)
        } else null

        val breakdown = analyzeJapaneseSentence(input, index)
        val joinedReading = when {
            exactPhrase != null -> exactPhrase.kana
            exactWord != null -> exactWord.kana
            else -> breakdown.joinToString("") { it.reading.ifBlank { it.surface } }
        }

        val joinedRomaji = when {
            exactPhrase != null -> exactPhrase.romaji
            exactWord != null -> exactWord.romaji
            else -> breakdown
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
        // 1. Extract leading greeting if the sentence continues afterward (e.g. "Merhaba ben Ahmet")
        val leadingGreeting = extractLeadingGreeting(input)
        val bodyRaw = leadingGreeting?.remainder ?: input

        // 2. Try Natural Turkish -> Japanese Pattern Engine first (with tone support & zero word loss)
        val patternBuilder = matchTurkishPattern(bodyRaw, index)
        if (patternBuilder != null) {
            val primaryParts = composeWithGreeting(leadingGreeting, patternBuilder, tone)
            val primary = renderParts(primaryParts)
            val alternatives = TranslationTone.entries
                .filter { it != tone }
                .map { altTone ->
                    val alt = renderParts(composeWithGreeting(leadingGreeting, patternBuilder, altTone))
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
                translatedText = primary.first,
                japaneseText = primary.first,
                japaneseReading = primary.second,
                japaneseRomaji = primary.third,
                turkishText = input,
                breakdown = partsToBreakdown(primaryParts),
                alternatives = alternatives,
                timestampMillis = System.currentTimeMillis()
            )
        }

        // 3. Exact or high-confidence fixed phrase lookup (when there's no separate greeting prefix)
        val normBody = OfflineDictionaryRepository.normalizeTurkish(bodyRaw)
        val asciiBody = OfflineDictionaryRepository.foldTurkishDiacritics(normBody)
        val preferredToneCode = when (tone) {
            TranslationTone.CASUAL -> "gunluk"
            TranslationTone.POLITE -> "kibar"
            TranslationTone.FORMAL -> "resmi"
        }

        val phraseMatches = index.phrases.mapNotNull { phrase ->
            val pNorm = OfflineDictionaryRepository.normalizeTurkish(phrase.tr)
            val pAscii = OfflineDictionaryRepository.foldTurkishDiacritics(pNorm)
            val cleanedPhraseBase = pNorm.substringBefore("(").trim()
            val cleanedPhraseAscii = OfflineDictionaryRepository.foldTurkishDiacritics(cleanedPhraseBase)
            val score = when {
                normBody == pNorm || normBody == cleanedPhraseBase -> 100
                asciiBody == pAscii || asciiBody == cleanedPhraseAscii -> 95
                pNorm.split("/").any { OfflineDictionaryRepository.normalizeTurkish(it) == normBody } -> 92
                pAscii.split("/").any { OfflineDictionaryRepository.foldTurkishDiacritics(OfflineDictionaryRepository.normalizeTurkish(it)) == asciiBody } -> 88
                else -> 0
            }
            if (score >= 88) {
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
            val greetParts = leadingGreeting?.partsForTone?.invoke(tone).orEmpty()
            val greetRendered = if (greetParts.isNotEmpty()) renderParts(greetParts) else null
            val finalJp = if (greetRendered != null) "${greetRendered.first}${adapted.first}" else adapted.first
            val finalKana = if (greetRendered != null) "${greetRendered.second}${adapted.second}" else adapted.second
            val finalRomaji = if (greetRendered != null) {
                "${greetRendered.third} ${adapted.third}".trim()
            } else {
                adapted.third
            }

            val bodyBreakdown = analyzeJapaneseSentence(adapted.first, index)
            val fullBreakdown = partsToBreakdown(greetParts) + bodyBreakdown
            val alternatives = buildTrToJaAlternatives(
                primaryJapanese = finalJp,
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
                translatedText = finalJp,
                japaneseText = finalJp,
                japaneseReading = finalKana,
                japaneseRomaji = finalRomaji,
                turkishText = input,
                breakdown = fullBreakdown,
                alternatives = alternatives,
                timestampMillis = System.currentTimeMillis()
            )
        }

        // 4. Single word or short 2-word dictionary / Katakana lookup (NEVER drops unknown words!)
        val bodyTokens = bodyRaw.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (leadingGreeting == null && bodyTokens.size <= 2) {
            val exactWord = OfflineDictionaryRepository.findBestTurkishWord(normBody, index)
            if (exactWord != null) {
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
        }

        // 5. General zero-swallow word-by-word composer (unknown/proper nouns -> Katakana!)
        val resolvedEntries = resolveAllWordsWithoutSwallowing(bodyRaw, index)
        val isQuestion = input.trim().endsWith("?") || containsTurkishQuestionWord(normBody)
        val primaryParts = composeFromResolvedEntities(
            leadingGreeting = leadingGreeting,
            entities = resolvedEntries,
            tone = tone,
            isQuestion = isQuestion
        )
        val primary = renderParts(primaryParts)
        val altTones = TranslationTone.entries.filter { it != tone }.take(2).map { altTone ->
            val alt = renderParts(
                composeFromResolvedEntities(
                    leadingGreeting = leadingGreeting,
                    entities = resolvedEntries,
                    tone = altTone,
                    isQuestion = isQuestion
                )
            )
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
            translatedText = primary.first,
            japaneseText = primary.first,
            japaneseReading = primary.second,
            japaneseRomaji = primary.third,
            turkishText = input,
            breakdown = partsToBreakdown(primaryParts),
            alternatives = altTones,
            timestampMillis = System.currentTimeMillis()
        )
    }

    // -------------------------------------------------------------------------
    // Leading Greeting Extractor
    // -------------------------------------------------------------------------

    private fun extractLeadingGreeting(rawInput: String): LeadingGreetingMatch? {
        val trimmed = rawInput.trim()
        val rules: List<Pair<Regex, (TranslationTone) -> List<StructuredJpPart>>> = listOf(
            Regex("^(günaydın|gunaydin)[,!\\s]+(.+)$", RegexOption.IGNORE_CASE) to { tone ->
                val isCasual = tone == TranslationTone.CASUAL
                listOf(
                    StructuredJpPart(
                        surface = if (isCasual) "おはよう" else "おはようございます",
                        reading = if (isCasual) "おはよう" else "おはようございます",
                        romaji = if (isCasual) "Ohayou" else "Ohayou gozaimasu",
                        meaningTr = "Günaydın",
                        grammarRoleTr = "Selamlaşma",
                        tagType = GrammarTagType.EXPRESSION
                    ),
                    jpCommaPart()
                )
            },
            Regex("^(iyi\\s+akşamlar|iyi\\s+aksamlar)[,!\\s]+(.+)$", RegexOption.IGNORE_CASE) to { _ ->
                listOf(
                    StructuredJpPart(
                        surface = "こんばんは",
                        reading = "こんばんは",
                        romaji = "Konbanwa",
                        meaningTr = "İyi akşamlar",
                        grammarRoleTr = "Selamlaşma",
                        tagType = GrammarTagType.EXPRESSION
                    ),
                    jpCommaPart()
                )
            },
            Regex("^(iyi\\s+geceler)[,!\\s]+(.+)$", RegexOption.IGNORE_CASE) to { tone ->
                val isCasual = tone == TranslationTone.CASUAL
                listOf(
                    StructuredJpPart(
                        surface = if (isCasual) "おやすみ" else "おやすみなさい",
                        reading = if (isCasual) "おやすみ" else "おやすみなさい",
                        romaji = if (isCasual) "Oyasumi" else "Oyasuminasai",
                        meaningTr = "İyi geceler",
                        grammarRoleTr = "Selamlaşma",
                        tagType = GrammarTagType.EXPRESSION
                    ),
                    jpCommaPart()
                )
            },
            Regex("^(merhabalar|merhaba|selamlar|selam)[,!\\s]+(.+)$", RegexOption.IGNORE_CASE) to { _ ->
                listOf(
                    StructuredJpPart(
                        surface = "こんにちは",
                        reading = "こんにちは",
                        romaji = "Konnichiwa",
                        meaningTr = "Merhaba",
                        grammarRoleTr = "Selamlaşma",
                        tagType = GrammarTagType.EXPRESSION
                    ),
                    jpCommaPart()
                )
            }
        )

        for ((regex, builder) in rules) {
            val match = regex.matchEntire(trimmed)
            if (match != null) {
                val greet = match.groupValues[1].trim()
                val rest = match.groupValues[2].trim()
                if (rest.isNotBlank()) {
                    return LeadingGreetingMatch(greet, rest, builder)
                }
            }
        }
        return null
    }

    // -------------------------------------------------------------------------
    // Natural Turkish -> Japanese Pattern Engine
    // -------------------------------------------------------------------------

    private fun matchTurkishPattern(
        rawBody: String,
        index: DictionaryIndex
    ): ((TranslationTone) -> List<StructuredJpPart>)? {
        val cleaned = rawBody.trim().trimEnd('.', '!', '?').trim()
        if (cleaned.isBlank()) return null

        // Pattern 1: Self-introduction — "ben [İsim]" / "adım [İsim]" / "benim adım [İsim]" / "ismim [İsim]"
        val introMatch = Regex(
            "^(?:benim\\s+(?:adım|adim|ismim)|(?:adım|adim|ismim)|ben)\\s+(.+)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(cleaned)
        if (introMatch != null) {
            val candidateName = introMatch.groupValues[1].trim()
            val candidateLower = OfflineDictionaryRepository.foldTurkishDiacritics(
                OfflineDictionaryRepository.normalizeTurkish(candidateName)
            )
            // Make sure "ben [X] seviyorum / istiyorum / geldim" falls through to those dedicated patterns!
            val isActionClause = candidateLower.endsWith("seviyorum") ||
                candidateLower.endsWith("severim") ||
                candidateLower.endsWith("bayiliyorum") ||
                candidateLower.endsWith("istiyorum") ||
                candidateLower.endsWith("isterim") ||
                candidateLower.endsWith("geldim") ||
                candidateLower.endsWith("geliyorum") ||
                candidateLower.contains("nerede") ||
                candidateLower.contains("ne kadar")

            val startsWithExplicitName = Regex(
                "^(?:benim\\s+(?:adım|adim|ismim)|(?:adım|adim|ismim))\\s+",
                RegexOption.IGNORE_CASE
            ).containsMatchIn(cleaned)

            if (!isActionClause && candidateName.isNotBlank() && candidateName.split(Regex("\\s+")).size <= 3) {
                val dictCheck = if (startsWithExplicitName) {
                    null
                } else {
                    OfflineDictionaryRepository.findBestTurkishWord(
                        OfflineDictionaryRepository.normalizeTurkish(candidateName),
                        index
                    )
                }
                // Treat as self-introduction if explicitly "adım/ismim", OR if word isn't a common verb/adjective in dictionary
                val isProperOrNoun = startsWithExplicitName ||
                    dictCheck == null ||
                    mapPosToGrammarTag(dictCheck.pos) == GrammarTagType.NOUN

                if (isProperOrNoun) {
                    val entity = if (dictCheck != null && !startsWithExplicitName && !isLikelyTurkishProperNoun(candidateName)) {
                        ResolvedPhraseEntity(
                            surface = dictCheck.kanji,
                            reading = dictCheck.kana,
                            romaji = dictCheck.romaji.ifBlank { kanaToRomaji(dictCheck.kana) },
                            meaningTr = candidateName,
                            grammarRoleTr = "İsim (${dictCheck.jlpt})",
                            tagType = GrammarTagType.NOUN,
                            dictWord = dictCheck
                        )
                    } else {
                        val kata = TurkishKatakanaConverter.turkishToKatakana(candidateName)
                        ResolvedPhraseEntity(
                            surface = kata.katakana,
                            reading = kata.katakana,
                            romaji = kata.romaji,
                            meaningTr = "$candidateName (Özel isim)",
                            grammarRoleTr = "Özel İsim (Katakana)",
                            tagType = GrammarTagType.NOUN
                        )
                    }

                    return { tone ->
                        val parts = mutableListOf(
                            StructuredJpPart("私", "わたし", "watashi", "Ben", "Zamir", GrammarTagType.NOUN),
                            StructuredJpPart("は", "は", "wa", "Konu edatı", "Konu Edatı", GrammarTagType.PARTICLE),
                            StructuredJpPart(
                                entity.surface,
                                entity.reading,
                                entity.romaji,
                                entity.meaningTr,
                                entity.grammarRoleTr,
                                entity.tagType
                            )
                        )
                        when (tone) {
                            TranslationTone.CASUAL -> {
                                parts += StructuredJpPart("だよ", "だよ", "da yo", "-dır / -im (samimi)", "Yardımcı Ek", GrammarTagType.AUXILIARY)
                            }
                            TranslationTone.POLITE -> {
                                parts += StructuredJpPart("です", "です", "desu", "-dır / -im (kibar)", "Yardımcı Fiil", GrammarTagType.AUXILIARY)
                            }
                            TranslationTone.FORMAL -> {
                                parts += StructuredJpPart("と申します", "ともうします", "to moushimasu", "denir / adım ... (resmi)", "Saygı Fiili", GrammarTagType.VERB)
                            }
                        }
                        parts += jpPeriodPart()
                        parts
                    }
                }
            }
        }

        // Pattern 2: Origin — "[Yer]'den / [Yer]den / [Yer]dan / [Yer]ten / [Yer]tan geldim / geliyorum"
        val originMatch = Regex(
            "^(?:ben\\s+)?(.+?)(?:'(?:den|dan|ten|tan)|(?:den|dan|ten|tan))\\s+(?:geldim|geliyorum)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(cleaned)
        if (originMatch != null) {
            val rawPlace = originMatch.groupValues[1].trim()
            if (rawPlace.isNotBlank()) {
                val placeEntity = resolveEntityOrKatakana(rawPlace, index, preferPlace = true)
                return { tone ->
                    val parts = mutableListOf(
                        StructuredJpPart(
                            placeEntity.surface,
                            placeEntity.reading,
                            placeEntity.romaji,
                            placeEntity.meaningTr,
                            placeEntity.grammarRoleTr,
                            placeEntity.tagType
                        ),
                        StructuredJpPart("から", "から", "kara", "-den / -dan", "Ayrılma Edatı", GrammarTagType.PARTICLE)
                    )
                    when (tone) {
                        TranslationTone.CASUAL -> {
                            parts += StructuredJpPart("来た", "きた", "kita", "Geldim (günlük)", "Fiil", GrammarTagType.VERB)
                        }
                        TranslationTone.POLITE -> {
                            parts += StructuredJpPart("来ました", "きました", "kimashita", "Geldim (kibar)", "Fiil", GrammarTagType.VERB)
                        }
                        TranslationTone.FORMAL -> {
                            parts += StructuredJpPart("参りました", "まいりました", "mairimashita", "Geldim (resmi/tevazu)", "Saygı Fiili", GrammarTagType.VERB)
                        }
                    }
                    parts += jpPeriodPart()
                    parts
                }
            }
        }

        // Pattern 3: Liking — "[X] seviyorum / severim / bayılıyorum"
        val likeMatch = Regex(
            "^(?:ben\\s+)?(.+?)\\s+(?:çok\\s+|cok\\s+)?(?:seviyorum|severim|bayılıyorum|bayiliyorum)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(cleaned)
        if (likeMatch != null) {
            val rawTarget = likeMatch.groupValues[1].trim()
            val isVery = cleaned.lowercase(trLocale).contains("çok ") || cleaned.lowercase(trLocale).contains("cok ")
            if (rawTarget.isNotBlank()) {
                val targetEntity = resolveEntityOrKatakana(stripTurkishAccusative(rawTarget), index)
                return { tone ->
                    val parts = mutableListOf(
                        StructuredJpPart(
                            targetEntity.surface,
                            targetEntity.reading,
                            targetEntity.romaji,
                            targetEntity.meaningTr,
                            targetEntity.grammarRoleTr,
                            targetEntity.tagType
                        ),
                        StructuredJpPart("が", "が", "ga", "Özne / nesne edatı", "Edat", GrammarTagType.PARTICLE),
                        StructuredJpPart(
                            surface = if (isVery) "大好き" else "好き",
                            reading = if (isVery) "だいすき" else "すき",
                            romaji = if (isVery) "daisuki" else "suki",
                            meaningTr = if (isVery) "Çok sevmek" else "Sevmek / hoşlanmak",
                            grammarRoleTr = "Na-Sıfat",
                            tagType = GrammarTagType.ADJECTIVE
                        )
                    )
                    when (tone) {
                        TranslationTone.CASUAL -> {
                            parts += StructuredJpPart("だよ", "だよ", "da yo", "-dır (günlük)", "Yardımcı Ek", GrammarTagType.AUXILIARY)
                        }
                        TranslationTone.POLITE -> {
                            parts += StructuredJpPart("です", "です", "desu", "-dır (kibar)", "Yardımcı Fiil", GrammarTagType.AUXILIARY)
                        }
                        TranslationTone.FORMAL -> {
                            parts += StructuredJpPart("でございます", "でございます", "de gozaimasu", "-dır (resmi)", "Saygı Eki", GrammarTagType.AUXILIARY)
                        }
                    }
                    parts += jpPeriodPart()
                    parts
                }
            }
        }

        // Pattern 4: Wanting — "[X] istiyorum / isterim" (handles BOTH verb -> -たい and noun -> が欲しい)
        val wantMatch = Regex(
            "^(?:ben\\s+)?(.+?)\\s+(?:istiyorum|isterim)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(cleaned)
        if (wantMatch != null) {
            val rawTarget = wantMatch.groupValues[1].trim()
            if (rawTarget.isNotBlank()) {
                val targetTokens = rawTarget.split(Regex("\\s+")).filter { it.isNotBlank() }
                val lastWordNorm = OfflineDictionaryRepository.normalizeTurkish(targetTokens.last())
                val looksLikeInfinitive = lastWordNorm.endsWith("mak") || lastWordNorm.endsWith("mek")
                val lastDict = OfflineDictionaryRepository.findBestTurkishWord(lastWordNorm, index)

                if (looksLikeInfinitive || (lastDict != null && mapPosToGrammarTag(lastDict.pos) == GrammarTagType.VERB)) {
                    val verbWord = lastDict ?: OfflineDictionaryRepository.findBestTurkishWord(
                        lastWordNorm.removeSuffix("mak").removeSuffix("mek"),
                        index
                    )
                    if (verbWord != null && mapPosToGrammarTag(verbWord.pos) == GrammarTagType.VERB) {
                        val objectPrefix = targetTokens.dropLast(1).joinToString(" ").trim()
                        val objectEntity = if (objectPrefix.isNotBlank()) {
                            resolveEntityOrKatakana(stripTurkishAccusative(objectPrefix), index)
                        } else null
                        val taiForm = conjugateVerbToTai(verbWord)
                        return { tone ->
                            val parts = mutableListOf<StructuredJpPart>()
                            if (objectEntity != null) {
                                parts += StructuredJpPart(
                                    objectEntity.surface,
                                    objectEntity.reading,
                                    objectEntity.romaji,
                                    objectEntity.meaningTr,
                                    objectEntity.grammarRoleTr,
                                    objectEntity.tagType
                                )
                                parts += StructuredJpPart("を", "を", "o", "Nesne edatı", "Nesne Edatı", GrammarTagType.PARTICLE)
                            }
                            parts += StructuredJpPart(
                                surface = taiForm.first,
                                reading = taiForm.second,
                                romaji = taiForm.third,
                                meaningTr = "${verbWord.primaryTr} istemek",
                                grammarRoleTr = "Fiil (-たい istek kipi)",
                                tagType = GrammarTagType.VERB
                            )
                            when (tone) {
                                TranslationTone.CASUAL -> Unit
                                TranslationTone.POLITE -> {
                                    parts += StructuredJpPart("です", "です", "desu", "Kibarlık eki", "Yardımcı Fiil", GrammarTagType.AUXILIARY)
                                }
                                TranslationTone.FORMAL -> {
                                    parts += StructuredJpPart("と思っております", "とおもっております", "to omotte orimasu", "İstiyorum (resmi)", "Saygı İfadesi", GrammarTagType.AUXILIARY)
                                }
                            }
                            parts += jpPeriodPart()
                            parts
                        }
                    }
                }

                // Noun wanting: "[X] istiyorum" -> "[X]が欲しいです。"
                val nounEntity = resolveEntityOrKatakana(stripTurkishAccusative(rawTarget), index)
                return { tone ->
                    val parts = mutableListOf(
                        StructuredJpPart(
                            nounEntity.surface,
                            nounEntity.reading,
                            nounEntity.romaji,
                            nounEntity.meaningTr,
                            nounEntity.grammarRoleTr,
                            nounEntity.tagType
                        )
                    )
                    when (tone) {
                        TranslationTone.CASUAL -> {
                            parts += StructuredJpPart("が", "が", "ga", "Özne / nesne edatı", "Edat", GrammarTagType.PARTICLE)
                            parts += StructuredJpPart("欲しい", "ほしい", "hoshii", "İstemek", "İ-Sıfat", GrammarTagType.ADJECTIVE)
                        }
                        TranslationTone.POLITE -> {
                            parts += StructuredJpPart("が", "が", "ga", "Özne / nesne edatı", "Edat", GrammarTagType.PARTICLE)
                            parts += StructuredJpPart("欲しい", "ほしい", "hoshii", "İstemek", "İ-Sıfat", GrammarTagType.ADJECTIVE)
                            parts += StructuredJpPart("です", "です", "desu", "Kibarlık eki", "Yardımcı Fiil", GrammarTagType.AUXILIARY)
                        }
                        TranslationTone.FORMAL -> {
                            parts += StructuredJpPart("を", "を", "o", "Nesne edatı", "Nesne Edatı", GrammarTagType.PARTICLE)
                            parts += StructuredJpPart("いただきたいです", "いただきたいです", "itadakitai desu", "Almak/istemek (resmi)", "Saygı Fiili", GrammarTagType.VERB)
                        }
                    }
                    parts += jpPeriodPart()
                    parts
                }
            }
        }

        // Pattern 5: Location question — "[X] nerede?"
        val whereMatch = Regex(
            "^(.+?)\\s+nerede(?:dir)?$",
            RegexOption.IGNORE_CASE
        ).matchEntire(cleaned)
        if (whereMatch != null) {
            val rawTarget = whereMatch.groupValues[1].trim()
            if (rawTarget.isNotBlank()) {
                val targetEntity = resolveEntityOrKatakana(rawTarget, index, preferPlace = true)
                return { tone ->
                    val parts = mutableListOf(
                        StructuredJpPart(
                            targetEntity.surface,
                            targetEntity.reading,
                            targetEntity.romaji,
                            targetEntity.meaningTr,
                            targetEntity.grammarRoleTr,
                            targetEntity.tagType
                        ),
                        StructuredJpPart("は", "は", "wa", "Konu edatı", "Konu Edatı", GrammarTagType.PARTICLE)
                    )
                    when (tone) {
                        TranslationTone.CASUAL -> {
                            parts += StructuredJpPart("どこ", "どこ", "doko", "Nerede", "Soru Zamiri", GrammarTagType.NOUN)
                        }
                        TranslationTone.POLITE -> {
                            parts += StructuredJpPart("どこ", "どこ", "doko", "Nerede", "Soru Zamiri", GrammarTagType.NOUN)
                            parts += StructuredJpPart("ですか", "ですか", "desu ka", "Soru eki (kibar)", "Yardımcı Fiil", GrammarTagType.AUXILIARY)
                        }
                        TranslationTone.FORMAL -> {
                            parts += StructuredJpPart("どちら", "どちら", "dochira", "Nerede (resmi)", "Soru Zamiri", GrammarTagType.NOUN)
                            parts += StructuredJpPart("でございますか", "でございますか", "de gozaimasu ka", "Soru eki (resmi)", "Saygı Eki", GrammarTagType.AUXILIARY)
                        }
                    }
                    parts += jpQuestionPart()
                    parts
                }
            }
        }

        // Pattern 6: Price question — "[X] ne kadar?" / "[X] kaç para?" / "[X] kaç lira?"
        val priceMatch = Regex(
            "^(.+?)\\s+(?:ne\\s+kadar|kaç\\s+para|kac\\s+para|kaç\\s+lira|kac\\s+lira)$",
            RegexOption.IGNORE_CASE
        ).matchEntire(cleaned)
        if (priceMatch != null) {
            val rawTarget = priceMatch.groupValues[1].trim()
            if (rawTarget.isNotBlank()) {
                val targetEntity = resolveEntityOrKatakana(rawTarget, index)
                return { tone ->
                    val parts = mutableListOf(
                        StructuredJpPart(
                            targetEntity.surface,
                            targetEntity.reading,
                            targetEntity.romaji,
                            targetEntity.meaningTr,
                            targetEntity.grammarRoleTr,
                            targetEntity.tagType
                        ),
                        StructuredJpPart("は", "は", "wa", "Konu edatı", "Konu Edatı", GrammarTagType.PARTICLE)
                    )
                    when (tone) {
                        TranslationTone.CASUAL -> {
                            parts += StructuredJpPart("いくら", "いくら", "ikura", "Ne kadar", "Soru Kelimesi", GrammarTagType.NOUN)
                        }
                        TranslationTone.POLITE -> {
                            parts += StructuredJpPart("いくら", "いくら", "ikura", "Ne kadar", "Soru Kelimesi", GrammarTagType.NOUN)
                            parts += StructuredJpPart("ですか", "ですか", "desu ka", "Soru eki (kibar)", "Yardımcı Fiil", GrammarTagType.AUXILIARY)
                        }
                        TranslationTone.FORMAL -> {
                            parts += StructuredJpPart("おいくら", "おいくら", "o-ikura", "Ne kadar (resmi)", "Soru Kelimesi", GrammarTagType.NOUN)
                            parts += StructuredJpPart("でございますか", "でございますか", "de gozaimasu ka", "Soru eki (resmi)", "Saygı Eki", GrammarTagType.AUXILIARY)
                        }
                    }
                    parts += jpQuestionPart()
                    parts
                }
            }
        }

        return null
    }

    // -------------------------------------------------------------------------
    // Entity Resolution (Dictionary + Proper Noun / Unknown Word -> Katakana)
    // -------------------------------------------------------------------------

    private fun resolveEntityOrKatakana(
        rawPhrase: String,
        index: DictionaryIndex,
        preferPlace: Boolean = false
    ): ResolvedPhraseEntity {
        val cleaned = rawPhrase.trim().trim(',', '.', '!', '?', '\'', '"')
        val norm = OfflineDictionaryRepository.normalizeTurkish(cleaned)

        // Direct dictionary lookup first (including common Turkish suffixes)
        val exact = OfflineDictionaryRepository.findBestTurkishWord(norm, index)
        if (exact != null && (!isLikelyTurkishProperNoun(cleaned) || preferPlace)) {
            val tag = mapPosToGrammarTag(exact.pos)
            return ResolvedPhraseEntity(
                surface = exact.kanji,
                reading = exact.kana,
                romaji = exact.romaji.ifBlank { kanaToRomaji(exact.kana) },
                meaningTr = exact.primaryTr.ifBlank { cleaned },
                grammarRoleTr = "${exact.pos.replaceFirstChar { it.uppercase(trLocale) }} (${exact.jlpt})",
                tagType = tag,
                dictWord = exact
            )
        }

        // If multi-word phrase (e.g. "kırmızı elma"), try resolving sub-tokens cleanly
        val words = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size in 2..3) {
            val subResolved = words.map { w ->
                val wNorm = OfflineDictionaryRepository.normalizeTurkish(w)
                val hit = OfflineDictionaryRepository.findBestTurkishWord(wNorm, index)
                if (hit != null && !isLikelyTurkishProperNoun(w)) {
                    ResolvedPhraseEntity(
                        surface = hit.kanji,
                        reading = hit.kana,
                        romaji = hit.romaji.ifBlank { kanaToRomaji(hit.kana) },
                        meaningTr = hit.primaryTr.ifBlank { w },
                        grammarRoleTr = "${hit.pos.replaceFirstChar { it.uppercase(trLocale) }} (${hit.jlpt})",
                        tagType = mapPosToGrammarTag(hit.pos),
                        dictWord = hit
                    )
                } else {
                    val kata = TurkishKatakanaConverter.turkishToKatakana(w)
                    ResolvedPhraseEntity(
                        surface = kata.katakana,
                        reading = kata.katakana,
                        romaji = kata.romaji,
                        meaningTr = "$w (Özel isim / Katakana)",
                        grammarRoleTr = "Özel İsim (Katakana)",
                        tagType = GrammarTagType.NOUN
                    )
                }
            }
            if (subResolved.any { it.dictWord != null }) {
                val joinedSurface = subResolved.joinToString("") { it.surface }
                val joinedReading = subResolved.joinToString("") { it.reading }
                val joinedRomaji = subResolved.joinToString(" ") { it.romaji }
                return ResolvedPhraseEntity(
                    surface = joinedSurface,
                    reading = joinedReading,
                    romaji = joinedRomaji,
                    meaningTr = cleaned,
                    grammarRoleTr = "İsim Tamlaması",
                    tagType = GrammarTagType.NOUN
                )
            }
        }

        // Fallback: NEVER drop! Convert cleanly to Katakana
        val kata = TurkishKatakanaConverter.turkishToKatakana(cleaned)
        return ResolvedPhraseEntity(
            surface = kata.katakana,
            reading = kata.katakana,
            romaji = kata.romaji,
            meaningTr = "$cleaned (Özel isim / Katakana)",
            grammarRoleTr = "Özel İsim (Katakana)",
            tagType = GrammarTagType.NOUN
        )
    }

    /**
     * Resolves EVERY word in a Turkish sentence into either a dictionary hit or a Katakana
     * transliteration — NEVER silently drops proper nouns or unknown words.
     */
    private fun resolveAllWordsWithoutSwallowing(
        rawBody: String,
        index: DictionaryIndex
    ): List<Pair<String, ResolvedPhraseEntity>> {
        val rawTokens = rawBody.trim()
            .split(Regex("\\s+"))
            .map { it.trim(',', '.', '!', '?') }
            .filter { it.isNotBlank() }

        val result = mutableListOf<Pair<String, ResolvedPhraseEntity>>()
        var i = 0
        while (i < rawTokens.size) {
            var matched: Pair<String, ResolvedPhraseEntity>? = null

            // Check 2-word dictionary expression first
            if (i + 1 < rawTokens.size) {
                val rawBigram = "${rawTokens[i]} ${rawTokens[i + 1]}"
                val normBigram = OfflineDictionaryRepository.normalizeTurkish(rawBigram)
                val w2 = OfflineDictionaryRepository.findBestTurkishWord(normBigram, index)
                if (w2 != null) {
                    matched = rawBigram to ResolvedPhraseEntity(
                        surface = w2.kanji,
                        reading = w2.kana,
                        romaji = w2.romaji.ifBlank { kanaToRomaji(w2.kana) },
                        meaningTr = w2.primaryTr.ifBlank { rawBigram },
                        grammarRoleTr = "${w2.pos.replaceFirstChar { it.uppercase(trLocale) }} (${w2.jlpt})",
                        tagType = mapPosToGrammarTag(w2.pos),
                        dictWord = w2
                    )
                    i += 2
                }
            }

            if (matched == null) {
                val rawWord = rawTokens[i]
                val normWord = OfflineDictionaryRepository.normalizeTurkish(rawWord)
                val w1 = OfflineDictionaryRepository.findBestTurkishWord(normWord, index)
                matched = if (w1 != null && !isLikelyTurkishProperNoun(rawWord)) {
                    rawWord to ResolvedPhraseEntity(
                        surface = w1.kanji,
                        reading = w1.kana,
                        romaji = w1.romaji.ifBlank { kanaToRomaji(w1.kana) },
                        meaningTr = w1.primaryTr.ifBlank { rawWord },
                        grammarRoleTr = "${w1.pos.replaceFirstChar { it.uppercase(trLocale) }} (${w1.jlpt})",
                        tagType = mapPosToGrammarTag(w1.pos),
                        dictWord = w1
                    )
                } else {
                    val kata = TurkishKatakanaConverter.turkishToKatakana(rawWord)
                    rawWord to ResolvedPhraseEntity(
                        surface = kata.katakana,
                        reading = kata.katakana,
                        romaji = kata.romaji,
                        meaningTr = "$rawWord (Özel isim / Katakana)",
                        grammarRoleTr = "Özel İsim (Katakana)",
                        tagType = GrammarTagType.NOUN
                    )
                }
                i += 1
            }

            result += matched
        }
        return result
    }

    private fun composeFromResolvedEntities(
        leadingGreeting: LeadingGreetingMatch?,
        entities: List<Pair<String, ResolvedPhraseEntity>>,
        tone: TranslationTone,
        isQuestion: Boolean
    ): List<StructuredJpPart> {
        val parts = mutableListOf<StructuredJpPart>()
        if (leadingGreeting != null) {
            parts += leadingGreeting.partsForTone(tone)
        }
        if (entities.isEmpty()) return parts

        val verbs = entities.filter { it.second.tagType == GrammarTagType.VERB }
        val nonVerbs = entities.filter { it.second.tagType != GrammarTagType.VERB }
        val ordered = nonVerbs + verbs

        ordered.forEachIndexed { idx, (trRaw, entity) ->
            val trLower = OfflineDictionaryRepository.foldTurkishDiacritics(
                OfflineDictionaryRepository.normalizeTurkish(trRaw)
            )
            parts += StructuredJpPart(
                surface = entity.surface,
                reading = entity.reading,
                romaji = entity.romaji,
                meaningTr = entity.meaningTr,
                grammarRoleTr = entity.grammarRoleTr,
                tagType = entity.tagType
            )

            if (idx < ordered.lastIndex) {
                val nextTag = ordered[idx + 1].second.tagType
                when {
                    idx == 0 && trLower in setOf("ben", "sen", "o", "biz", "bu", "bugun", "yarin", "dun") -> {
                        parts += StructuredJpPart("は", "は", "wa", "Konu edatı", "Konu Edatı", GrammarTagType.PARTICLE)
                    }
                    entity.tagType == GrammarTagType.NOUN && nextTag == GrammarTagType.VERB -> {
                        val isLocation = trLower.endsWith("de") || trLower.endsWith("da") || trLower.endsWith("te") || trLower.endsWith("ta")
                        val isDirection = trLower.endsWith("e") || trLower.endsWith("a")
                        val particle = when {
                            isLocation -> StructuredJpPart("で", "で", "de", "-de / -da (yer)", "Yer Edatı", GrammarTagType.PARTICLE)
                            isDirection -> StructuredJpPart("に", "に", "ni", "-e / -a (yön)", "Yönelme Edatı", GrammarTagType.PARTICLE)
                            else -> StructuredJpPart("を", "を", "o", "Nesne edatı", "Nesne Edatı", GrammarTagType.PARTICLE)
                        }
                        parts += particle
                    }
                    entity.tagType == GrammarTagType.NOUN && nextTag == GrammarTagType.NOUN -> {
                        parts += StructuredJpPart("の", "の", "no", "Aitlik / tamlama edatı", "Aitlik Edatı", GrammarTagType.PARTICLE)
                    }
                }
            }
        }

        val lastEntity = ordered.last().second
        val lastIsVerb = lastEntity.tagType == GrammarTagType.VERB
        when (tone) {
            TranslationTone.CASUAL -> {
                parts += if (isQuestion) jpQuestionPart() else jpPeriodPart()
            }
            TranslationTone.POLITE -> {
                if (lastIsVerb && lastEntity.surface.endsWith("ます")) {
                    if (isQuestion) {
                        parts += StructuredJpPart("か", "か", "ka", "Soru edatı", "Soru Edatı", GrammarTagType.PARTICLE)
                    }
                } else {
                    parts += StructuredJpPart(
                        surface = if (isQuestion) "ですか" else "です",
                        reading = if (isQuestion) "ですか" else "です",
                        romaji = if (isQuestion) "desu ka" else "desu",
                        meaningTr = if (isQuestion) "Soru / kibarlık eki" else "Kibarlık eki",
                        grammarRoleTr = "Yardımcı Fiil",
                        tagType = GrammarTagType.AUXILIARY
                    )
                }
                parts += if (isQuestion) jpQuestionPart() else jpPeriodPart()
            }
            TranslationTone.FORMAL -> {
                parts += StructuredJpPart(
                    surface = if (isQuestion) "でございますか" else "でございます",
                    reading = if (isQuestion) "でございますか" else "でございます",
                    romaji = if (isQuestion) "de gozaimasu ka" else "de gozaimasu",
                    meaningTr = if (isQuestion) "Resmi soru eki" else "Resmi kibarlık eki",
                    grammarRoleTr = "Saygı Eki",
                    tagType = GrammarTagType.AUXILIARY
                )
                parts += if (isQuestion) jpQuestionPart() else jpPeriodPart()
            }
        }

        return parts
    }

    private fun composeWithGreeting(
        greeting: LeadingGreetingMatch?,
        bodyBuilder: (TranslationTone) -> List<StructuredJpPart>,
        tone: TranslationTone
    ): List<StructuredJpPart> {
        val list = mutableListOf<StructuredJpPart>()
        if (greeting != null) {
            list += greeting.partsForTone(tone)
        }
        list += bodyBuilder(tone)
        return list
    }

    private fun renderParts(parts: List<StructuredJpPart>): Triple<String, String, String> {
        val jp = parts.joinToString("") { it.surface }
        val reading = parts.joinToString("") { it.reading.ifBlank { it.surface } }
        val romajiBuilder = StringBuilder()
        parts.forEach { p ->
            when {
                p.surface == "、" -> romajiBuilder.append(", ")
                p.surface == "。" -> romajiBuilder.append(".")
                p.surface == "？" -> romajiBuilder.append("?")
                p.romaji.isNotBlank() -> {
                    if (romajiBuilder.isNotEmpty() && !romajiBuilder.endsWith(" ")) {
                        romajiBuilder.append(' ')
                    }
                    romajiBuilder.append(p.romaji)
                }
            }
        }
        val finalRomaji = romajiBuilder.toString()
            .replace(" ,", ",")
            .replace(" .", ".")
            .replace(" ?", "?")
            .trim()
            .replaceFirstChar { it.uppercase(Locale.US) }
        return Triple(jp, reading, finalRomaji)
    }

    private fun partsToBreakdown(parts: List<StructuredJpPart>): List<TranslationTokenAnalysis> =
        parts.map { p ->
            TranslationTokenAnalysis(
                surface = p.surface,
                reading = p.reading,
                romaji = p.romaji,
                meaningTr = p.meaningTr,
                grammarRoleTr = p.grammarRoleTr,
                tagType = p.tagType,
                isPunctuation = p.isPunctuation
            )
        }

    private fun jpCommaPart() = StructuredJpPart(
        surface = "、",
        reading = "、",
        romaji = "",
        meaningTr = "Virgül",
        grammarRoleTr = "Noktalama",
        tagType = GrammarTagType.PUNCTUATION,
        isPunctuation = true
    )

    private fun jpPeriodPart() = StructuredJpPart(
        surface = "。",
        reading = "。",
        romaji = "",
        meaningTr = "Nokta",
        grammarRoleTr = "Noktalama",
        tagType = GrammarTagType.PUNCTUATION,
        isPunctuation = true
    )

    private fun jpQuestionPart() = StructuredJpPart(
        surface = "？",
        reading = "？",
        romaji = "",
        meaningTr = "Soru işareti",
        grammarRoleTr = "Noktalama",
        tagType = GrammarTagType.PUNCTUATION,
        isPunctuation = true
    )

    private fun conjugateVerbToTai(verb: DictWord): Triple<String, String, String> {
        val k = verb.kanji
        val r = verb.kana.ifBlank { k }
        val stemK: String
        val stemR: String
        when {
            k.endsWith("ます") -> {
                stemK = k.removeSuffix("ます")
                stemR = r.removeSuffix("ます")
            }
            k.endsWith("する") -> {
                stemK = k.removeSuffix("する") + "し"
                stemR = r.removeSuffix("する") + "し"
            }
            k == "来る" || k == "くる" -> {
                stemK = "来"
                stemR = "き"
            }
            k.endsWith("る") && (r.endsWith("える") || r.endsWith("いる") || r.endsWith("ける") || r.endsWith("べる") || r.endsWith("める") || r.endsWith("てる") || r.endsWith("見る") || r == "みる") -> {
                stemK = k.dropLast(1)
                stemR = r.dropLast(1)
            }
            else -> {
                val uToI = mapOf(
                    'う' to 'い', 'く' to 'き', 'ぐ' to 'ぎ', 'す' to 'し',
                    'つ' to 'ち', 'ぬ' to 'に', 'ぶ' to 'び', 'む' to 'み', 'る' to 'り'
                )
                val lastK = k.lastOrNull()
                val mappedK = uToI[lastK]
                if (mappedK != null) {
                    stemK = k.dropLast(1) + mappedK
                    val lastR = r.lastOrNull()
                    stemR = r.dropLast(1) + (uToI[lastR] ?: lastR ?: "")
                } else {
                    stemK = k
                    stemR = r
                }
            }
        }
        val taiK = "${stemK}たい"
        val taiR = "${stemR}たい"
        return Triple(taiK, taiR, kanaToRomaji(taiR))
    }

    private fun stripTurkishAccusative(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.length <= 3) return trimmed
        // Strip Turkish apostrophe suffixes like "İstanbul'u", "Ahmet'i"
        val noApostrophe = trimmed.substringBefore("'")
        if (noApostrophe.length >= 2 && noApostrophe.length < trimmed.length) {
            return noApostrophe
        }
        val lower = trimmed.lowercase(trLocale)
        // Strip trailing accusative vowel only on multi-syllable words not ending in common roots
        val suffixes = listOf("yı", "yi", "yu", "yü")
        for (suf in suffixes) {
            if (lower.endsWith(suf) && trimmed.length > suf.length + 2) {
                return trimmed.dropLast(suf.length)
            }
        }
        return trimmed
    }

    private fun isLikelyTurkishProperNoun(word: String): Boolean {
        val cleaned = word.trim()
        if (cleaned.isEmpty()) return false
        val lower = OfflineDictionaryRepository.foldTurkishDiacritics(
            OfflineDictionaryRepository.normalizeTurkish(cleaned)
        )
        return lower in setOf(
            "ahmet", "mehmet", "ali", "ece", "zeynep", "ayse", "fatma", "mustafa", "emre",
            "elif", "can", "yusuf", "omer", "kerem", "selin", "berk", "arda", "mert",
            "burak", "hakan", "murat", "cem", "yemliha", "esra", "merve", "busra",
            "istanbul", "ankara", "izmir", "antalya", "bursa", "adana", "konya", "trabzon"
        )
    }

    private fun containsTurkishQuestionWord(norm: String): Boolean =
        Regex("\\b(mi|mı|mu|mü|ne|nerede|nasıl|nasil|neden|kim|kaç|kac|hangi)\\b").containsMatchIn(norm)

    // -------------------------------------------------------------------------
    // Japanese Sentence Analyzer (Fast O(N * maxLen) HashMap Longest-Match)
    // -------------------------------------------------------------------------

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
            val isKatakanaOnly = raw.all { it in '\u30A0'..'\u30FF' || it == 'ー' || it == '・' }
            tokens += TranslationTokenAnalysis(
                surface = raw,
                reading = raw,
                romaji = kanaToRomaji(raw),
                meaningTr = if (isKatakanaOnly) "Özel isim / yabancı kelime" else "Metin parçası / çekim",
                grammarRoleTr = if (isKatakanaOnly) "Katakana İsim" else "İfade",
                tagType = if (isKatakanaOnly) GrammarTagType.NOUN else GrammarTagType.EXPRESSION,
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
            var matchedEntry: Any? = null
            val maxLen = minOf(index.maxSurfaceLength, sentence.length - pos)
            for (len in maxLen downTo 1) {
                val sub = sentence.substring(pos, pos + len)
                val hit = index.jpSurfaceMap[sub]
                if (hit != null) {
                    matchedSurface = sub
                    matchedEntry = hit
                    break
                }
            }

            if (matchedSurface != null && matchedEntry != null) {
                flushUnknown()
                when (matchedEntry) {
                    is DictParticle -> {
                        tokens += TranslationTokenAnalysis(
                            surface = matchedEntry.surface,
                            reading = matchedEntry.reading,
                            romaji = matchedEntry.romaji,
                            meaningTr = matchedEntry.tr,
                            grammarRoleTr = matchedEntry.role,
                            tagType = GrammarTagType.PARTICLE
                        )
                    }
                    is DictAuxiliary -> {
                        tokens += TranslationTokenAnalysis(
                            surface = matchedEntry.surface,
                            reading = matchedEntry.reading,
                            romaji = matchedEntry.romaji,
                            meaningTr = matchedEntry.meaningTr,
                            grammarRoleTr = matchedEntry.roleTr,
                            tagType = matchedEntry.tagType
                        )
                    }
                    is DictWord -> {
                        val tag = mapPosToGrammarTag(matchedEntry.pos)
                        tokens += TranslationTokenAnalysis(
                            surface = matchedSurface,
                            reading = matchedEntry.kana,
                            romaji = matchedEntry.romaji.ifBlank { kanaToRomaji(matchedEntry.kana) },
                            meaningTr = matchedEntry.trList.take(2).joinToString(", "),
                            grammarRoleTr = "${matchedEntry.pos.replaceFirstChar { it.uppercase(trLocale) }} (${matchedEntry.jlpt})",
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
        if (targetTone == TranslationTone.FORMAL && sourceTone != "resmi" && kanji.endsWith("です")) {
            return Triple(
                kanji.removeSuffix("です") + "でございます",
                kana.removeSuffix("です") + "でございます",
                romaji.removeSuffix("desu").trim() + " de gozaimasu"
            )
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
                    alts += AlternativeExpression(p.kanji, p.kana, p.romaji, "${p.tr} (${p.tone})")
                }
        } else if (matchedWord != null) {
            val bucket = index.jlptWordsByLevel[matchedWord.jlpt] ?: index.words.take(150)
            bucket
                .asSequence()
                .filter { it.kanji != matchedWord.kanji && it.pos == matchedWord.pos }
                .take(2)
                .forEach { w ->
                    alts += AlternativeExpression(w.kanji, w.kana, w.romaji, "${w.primaryTr} (${w.jlpt})")
                }
        } else {
            index.phrases
                .filter { it.kanji != sourceJapanese }
                .take(2)
                .forEach { p ->
                    alts += AlternativeExpression(p.kanji, p.kana, p.romaji, "Benzer günlük ifade: ${p.tr}")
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
                result += AlternativeExpression(p.kanji, p.kana, p.romaji, "${p.tr} (${p.tone})")
            }
        if (result.isEmpty()) {
            index.phrases
                .filter { it.category == basePhrase.category && it.kanji != primaryJapanese }
                .take(2)
                .forEach { p ->
                    result += AlternativeExpression(p.kanji, p.kana, p.romaji, "${p.tr} (${p.tone})")
                }
        }
        if (result.isEmpty() && targetTone != TranslationTone.POLITE) {
            result += AlternativeExpression(basePhrase.kanji, basePhrase.kana, basePhrase.romaji, "Standart kibar kullanım")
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

    private fun stripJapanesePunctuation(text: String): String =
        text.replace(Regex("[。、！？!?,\\.\\s「」『』・]"), "")

    private fun isJapaneseOrAsciiPunctuation(c: Char): Boolean =
        c in "。、！？!?,.・「」『』()[]~～"

    private fun kanaToRomaji(kana: String): String {
        val map = mapOf(
            "きゃ" to "kya", "きゅ" to "kyu", "きょ" to "kyo",
            "しゃ" to "sha", "しゅ" to "shu", "しょ" to "sho", "しぇ" to "she",
            "ちゃ" to "cha", "ちゅ" to "chu", "ちょ" to "cho", "ちぇ" to "che",
            "にゃ" to "nya", "にゅ" to "nyu", "にょ" to "nyo",
            "ひゃ" to "hya", "ひゅ" to "hyu", "ひょ" to "hyo",
            "みゃ" to "mya", "みゅ" to "myu", "みょ" to "myo",
            "りゃ" to "rya", "りゅ" to "ryu", "りょ" to "ryo",
            "ぎゃ" to "gya", "ぎゅ" to "gyu", "ぎょ" to "gyo",
            "じゃ" to "ja", "じゅ" to "ju", "じょ" to "jo", "じぇ" to "je",
            "びゃ" to "bya", "びゅ" to "byu", "びょ" to "byo",
            "ぴゃ" to "pya", "ぴゅ" to "pyu", "ぴょ" to "pyo",
            "ふぁ" to "fa", "ふぃ" to "fi", "ふぇ" to "fe", "ふぉ" to "fo",
            "てぃ" to "ti", "でぃ" to "di", "とぅ" to "tu", "どぅ" to "du",
            "いぇ" to "ye", "う゛ぁ" to "va", "う゛ぃ" to "vi", "う゛ぇ" to "ve", "う゛ぉ" to "vo",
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
            "だ" to "da", "ぢ" to "ji", "づ" to "zu", "で" to "de", "ど" to "do",
            "ば" to "ba", "び" to "bi", "ぶ" to "bu", "べ" to "be", "ぼ" to "bo",
            "ぱ" to "pa", "ぴ" to "pi", "ぷ" to "pu", "ぺ" to "pe", "ぽ" to "po"
        )
        val normalized = buildString {
            for (ch in kana) {
                when {
                    ch == 'ヴ' -> append("う゛")
                    ch in '\u30A1'..'\u30F6' -> append((ch.code - 0x60).toChar())
                    else -> append(ch)
                }
            }
        }
        val sb = StringBuilder()
        var idx = 0
        while (idx < normalized.length) {
            if (normalized[idx] == 'ー') {
                if (sb.isNotEmpty()) sb.append(sb.last())
                idx++
                continue
            }
            if (normalized[idx] == 'っ' && idx + 1 < normalized.length) {
                val next = map[normalized.substring(idx + 1, minOf(idx + 3, normalized.length))]
                    ?: map[normalized[idx + 1].toString()]
                if (!next.isNullOrEmpty()) sb.append(next.first())
                idx++
                continue
            }
            val three = if (idx + 3 <= normalized.length) normalized.substring(idx, idx + 3) else ""
            val threeHit = map[three]
            if (threeHit != null) {
                sb.append(threeHit)
                idx += 3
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
