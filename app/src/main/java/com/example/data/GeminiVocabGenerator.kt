package com.example.data

import android.util.Log
import com.example.model.JlptLevel
import com.example.model.VocabCategory
import com.example.model.VocabItem
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiVocabGenerator"

class GeminiVocabGenerator {

    private val vocabPackSchema = Schema.obj(
        properties = mapOf(
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "kanji" to Schema.string(description = "Japanese word in standard Kanji/Kana script"),
                        "reading" to Schema.string(description = "Full Hiragana or Katakana reading of the word"),
                        "romaji" to Schema.string(description = "Hepburn romaji transcription"),
                        "meaningTr" to Schema.string(description = "Natural, accurate Turkish meaning"),
                        "partOfSpeechTr" to Schema.string(description = "Part of speech in Turkish such as İsim, Fiil, Sıfat, İfade"),
                        "category" to Schema.enumeration(
                            values = listOf("daily_life", "verbs", "adjectives", "business_academic"),
                            description = "Category matching the word"
                        ),
                        "exampleJp" to Schema.string(description = "Natural Japanese example sentence appropriate for the JLPT level"),
                        "exampleReading" to Schema.string(description = "Full Hiragana/Katakana reading of the Japanese example sentence"),
                        "exampleTr" to Schema.string(description = "Natural Turkish translation of the example sentence")
                    )
                ),
                description = "List of exactly 5 authentic Japanese-Turkish vocabulary items"
            )
        )
    )

    private val config = generationConfig {
        responseMimeType = "application/json"
        responseSchema = vocabPackSchema
        temperature = 0.7f
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    suspend fun generateVocabularyPack(
        level: JlptLevel,
        theme: String,
        preferredCategory: VocabCategory?,
        existingKanji: Set<String>
    ): List<VocabItem> {
        val categoryGuidance = if (preferredCategory != null) {
            "Tüm kelimelerin category alanı '${preferredCategory.code}' (${preferredCategory.labelTr}) olmalıdır."
        } else {
            "Her kelime için en uygun category değerini seç: daily_life, verbs, adjectives veya business_academic."
        }

        val avoidList = existingKanji.take(30).joinToString(", ")

        val prompt = """
            Sen uzman bir Japonca-Türkçe dil öğretmenisin.
            JLPT ${level.code} (${level.titleTr}) seviyesinde ve "$theme" temasına uygun, gerçek ve günlük/doğal kullanıma sahip tam 5 adet Japonca-Türkçe kelime üret.
            $categoryGuidance
            Şu kelimeleri tekrar etme: $avoidList

            Kurallar:
            - kanji: Standart Japonca yazımı (Kanji veya gerekiyorsa Kana)
            - reading: Kelimenin tamamının Hiragana/Katakana okunuşu (Kanji içerme)
            - romaji: Doğru Hepburn Romaji yazımı
            - meaningTr: Doğal, açık ve doğru Türkçe anlamı
            - partOfSpeechTr: Türkçe sözcük türü (İsim, Fiil, Sıfat, İfade vb.)
            - exampleJp: JLPT ${level.code} seviyesine uygun doğal Japonca örnek cümle
            - exampleReading: Örnek cümlenin tamamının Hiragana/Katakana okunuşu
            - exampleTr: Örnek cümlenin doğal Türkçe çevirisi
        """.trimIndent()

        try {
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val root = GeminiResponseParser.parseJsonObjectSafely(response.text, TAG)
            val wordsArray = root.optJSONArray("words")
                ?: throw IllegalStateException("Üretilen pakette geçerli kelime listesi bulunamadı. Lütfen tekrar dene.")
            val generated = mutableListOf<VocabItem>()

            for (i in 0 until wordsArray.length()) {
                val obj = wordsArray.optJSONObject(i) ?: continue
                val kanji = obj.optString("kanji").trim()
                val reading = obj.optString("reading").trim()
                val meaningTr = obj.optString("meaningTr").trim()
                if (kanji.isEmpty() || meaningTr.isEmpty()) continue

                val category = preferredCategory ?: VocabCategory.fromCode(obj.optString("category"))
                generated.add(
                    VocabItem(
                        id = "ai_${level.code.lowercase()}_${UUID.randomUUID().toString().take(8)}",
                        level = level,
                        category = category,
                        kanji = kanji,
                        reading = reading.ifEmpty { kanji },
                        romaji = obj.optString("romaji").trim(),
                        meaningTr = meaningTr,
                        partOfSpeechTr = obj.optString("partOfSpeechTr", "İsim").trim(),
                        exampleJp = obj.optString("exampleJp").trim(),
                        exampleReading = obj.optString("exampleReading").trim(),
                        exampleTr = obj.optString("exampleTr").trim(),
                        themeTag = theme.trim(),
                        isAiGenerated = true
                    )
                )
            }

            if (generated.isEmpty()) {
                throw IllegalStateException("Üretilen pakette geçerli kelime bulunamadı. Lütfen tekrar dene.")
            }

            return generated
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vocabulary pack generation timed out", e)
            throw IllegalStateException("Kelime paketi üretimi zaman aşımına uğradı. Lütfen tekrar dene.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate vocabulary pack with Firebase AI Logic", e)
            throw e
        }
    }
}
