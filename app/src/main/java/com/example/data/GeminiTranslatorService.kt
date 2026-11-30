package com.example.data

import android.util.Log
import com.example.model.AlternativeExpression
import com.example.model.GrammarTagType
import com.example.model.TranslationDirection
import com.example.model.TranslationResult
import com.example.model.TranslationTokenAnalysis
import com.example.model.TranslationTone
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiTranslatorService"

class GeminiTranslatorService {

    private val translationSchema = Schema.obj(
        properties = mapOf(
            "translatedText" to Schema.string(description = "Primary translated sentence in the target language"),
            "japaneseText" to Schema.string(description = "Full natural Japanese sentence with Kanji/Kana"),
            "japaneseReading" to Schema.string(description = "Complete Hiragana/Katakana reading of the Japanese sentence"),
            "japaneseRomaji" to Schema.string(description = "Hepburn romaji transcription of the Japanese sentence"),
            "turkishText" to Schema.string(description = "Full natural Turkish sentence"),
            "breakdown" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "surface" to Schema.string(description = "Exact segment (word, particle, or punctuation) from japaneseText"),
                        "reading" to Schema.string(description = "Hiragana/Katakana reading of this segment"),
                        "romaji" to Schema.string(description = "Hepburn romaji (empty for punctuation)"),
                        "meaningTr" to Schema.string(description = "Concise Turkish meaning of this segment in context"),
                        "grammarRoleTr" to Schema.string(description = "Clear Turkish explanation of grammatical role and nuance"),
                        "tagType" to Schema.enumeration(
                            values = listOf(
                                "particle",
                                "noun",
                                "verb",
                                "adjective",
                                "adverb",
                                "auxiliary",
                                "conjunction",
                                "expression",
                                "punctuation"
                            ),
                            description = "Grammatical category tag"
                        ),
                        "isPunctuation" to Schema.boolean(description = "True only for punctuation marks such as 、 。 ！ ？")
                    )
                ),
                description = "Ordered morphological and grammatical breakdown of japaneseText separating every word and particle (は, が, を, に, で, へ, と, の, も, から, まで, よ, ね, か, etc.)"
            ),
            "alternatives" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "japanese" to Schema.string(description = "Natural alternative Japanese phrasing with the same meaning"),
                        "reading" to Schema.string(description = "Hiragana/Katakana reading of the alternative phrasing"),
                        "romaji" to Schema.string(description = "Hepburn romaji of the alternative phrasing"),
                        "nuanceTr" to Schema.string(description = "Short Turkish note explaining when/how this alternative is used")
                    )
                ),
                description = "1 to 2 natural alternative Japanese expressions conveying the same meaning"
            )
        )
    )

    private val config = generationConfig {
        responseMimeType = "application/json"
        responseSchema = translationSchema
        temperature = 0.35f
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    suspend fun translateAndAnalyze(
        sourceText: String,
        direction: TranslationDirection,
        tone: TranslationTone
    ): TranslationResult {
        val cleanedInput = sourceText.trim()
        val prompt = when (direction) {
            TranslationDirection.TR_TO_JA -> """
                Sen uzman bir Japonca-Türkçe çevirmen ve Japonca dilbilgisi eğitmenisin.
                Aşağıdaki Türkçe metni doğal Japoncaya çevir ve cümleyi ayrıntılı olarak dilbilgisi parçalarına ayır.

                Kaynak Türkçe Metin: "$cleanedInput"
                Hedef Kibarlık / Ton: ${tone.labelTr} (${tone.jpTag}) — ${tone.descriptionTr}.

                Kurallar:
                - translatedText ve japaneseText alanları seçilen tona (${tone.jpTag}) birebir uygun doğal Japonca cümle olsun.
                - turkishText alanı kaynak Türkçe metni korusun.
                - japaneseReading yalnızca Hiragana/Katakana okunuşunu, japaneseRomaji ise Hepburn romaji okunuşunu içersin.
                - breakdown listesinde japaneseText içindeki HER kelimeyi ve HER edatı (は, が, を, に, で, へ, と, の, も, から, まで, よ, ね, か vb.) sırayla ayrı öğeler olarak ver; öğelerin surface alanları birleştirildiğinde japaneseText'i eksiksiz oluşturmalıdır.
                - Edatlar için tagType mutlaka "particle" olsun ve grammarRoleTr alanında Türkçe görevini net açıkla (örn. "Konu edatı", "Belirtme nesnesi edatı", "Eylem yeri edatı (-de/-da)").
                - alternatives listesinde aynı anlamı veren 2 adet doğal Japonca alternatif kullanım (farklı doğal ifade veya incelik) ve Türkçe nüans açıklaması ver.
                - Tüm açıklamalar açık, doğal ve doğru Türkçe olsun.
            """.trimIndent()

            TranslationDirection.JA_TO_TR -> """
                Sen uzman bir Japonca-Türkçe çevirmen ve Japonca dilbilgisi eğitmenisin.
                Aşağıdaki Japonca metni (veya Romaji/Kana metnini) doğal Türkçeye çevir ve Japonca cümleyi ayrıntılı olarak dilbilgisi parçalarına ayır.

                Kaynak Japonca Metin: "$cleanedInput"

                Kurallar:
                - translatedText ve turkishText alanları doğal, akıcı Türkçe çeviri olsun.
                - japaneseText alanı kaynak Japonca metnin standart Kanji/Kana yazımı olsun.
                - japaneseReading yalnızca Hiragana/Katakana okunuşunu, japaneseRomaji ise Hepburn romaji okunuşunu içersin.
                - breakdown listesinde japaneseText içindeki HER kelimeyi ve HER edatı (は, が, を, に, で, へ, と, の, も, から, まで, よ, ね, か vb.) sırayla ayrı öğeler olarak ver; öğelerin surface alanları birleştirildiğinde japaneseText'i eksiksiz oluşturmalıdır.
                - Edatlar için tagType mutlaka "particle" olsun ve grammarRoleTr alanında Türkçe görevini net açıkla.
                - alternatives listesinde aynı anlamı veren 2 adet doğal alternatif Japonca kullanım ve Türkçe nüans açıklaması ver.
                - Tüm açıklamalar açık, doğal ve doğru Türkçe olsun.
            """.trimIndent()
        }

        try {
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val root = GeminiResponseParser.parseJsonObjectSafely(response.text, TAG)
            val translatedText = root.optString("translatedText").trim()
            val japaneseText = root.optString("japaneseText").trim()
            val japaneseReading = root.optString("japaneseReading").trim()
            val japaneseRomaji = root.optString("japaneseRomaji").trim()
            val turkishText = root.optString("turkishText").trim()

            if (translatedText.isEmpty() && japaneseText.isEmpty() && turkishText.isEmpty()) {
                throw IllegalStateException("Çeviri sonucu alınamadı. Lütfen tekrar dene.")
            }

            val breakdownArr = root.optJSONArray("breakdown")
            val breakdown = mutableListOf<TranslationTokenAnalysis>()
            if (breakdownArr != null) {
                for (i in 0 until breakdownArr.length()) {
                    val obj = breakdownArr.optJSONObject(i) ?: continue
                    val surface = obj.optString("surface")
                    if (surface.isEmpty()) continue
                    val isPunct = obj.optBoolean("isPunctuation", false) ||
                        surface in setOf("。", "、", "！", "？", "「", "」", "・")
                    val tagType = if (isPunct) {
                        GrammarTagType.PUNCTUATION
                    } else {
                        GrammarTagType.fromCode(obj.optString("tagType"))
                    }
                    breakdown.add(
                        TranslationTokenAnalysis(
                            surface = surface,
                            reading = obj.optString("reading", surface).ifBlank { surface },
                            romaji = obj.optString("romaji", ""),
                            meaningTr = obj.optString("meaningTr", ""),
                            grammarRoleTr = obj.optString("grammarRoleTr", tagType.labelTr),
                            tagType = tagType,
                            isPunctuation = isPunct
                        )
                    )
                }
            }

            val altArr = root.optJSONArray("alternatives")
            val alternatives = mutableListOf<AlternativeExpression>()
            if (altArr != null) {
                for (i in 0 until altArr.length()) {
                    val obj = altArr.optJSONObject(i) ?: continue
                    val jp = obj.optString("japanese").trim()
                    if (jp.isEmpty()) continue
                    alternatives.add(
                        AlternativeExpression(
                            japanese = jp,
                            reading = obj.optString("reading", jp).trim().ifEmpty { jp },
                            romaji = obj.optString("romaji", "").trim(),
                            nuanceTr = obj.optString("nuanceTr", "").trim()
                        )
                    )
                }
            }

            val finalJapanese = japaneseText.ifEmpty {
                if (direction == TranslationDirection.TR_TO_JA) translatedText else cleanedInput
            }
            val finalTurkish = turkishText.ifEmpty {
                if (direction == TranslationDirection.JA_TO_TR) translatedText else cleanedInput
            }
            val finalTranslated = translatedText.ifEmpty {
                if (direction == TranslationDirection.TR_TO_JA) finalJapanese else finalTurkish
            }

            return TranslationResult(
                id = "tr_${UUID.randomUUID().toString().take(8)}",
                direction = direction,
                tone = tone,
                sourceText = cleanedInput,
                translatedText = finalTranslated,
                japaneseText = finalJapanese,
                japaneseReading = japaneseReading.ifEmpty { finalJapanese },
                japaneseRomaji = japaneseRomaji,
                turkishText = finalTurkish,
                breakdown = breakdown,
                alternatives = alternatives.take(2),
                timestampMillis = System.currentTimeMillis()
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Translation timed out", e)
            throw IllegalStateException("Çeviri zaman aşımına uğradı. Lütfen tekrar dene.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to translate with Gemini", e)
            throw e
        }
    }
}
