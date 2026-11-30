package com.example.data

import android.util.Log
import com.example.model.JlptLevel
import com.example.model.ReadingStory
import com.example.model.StoryLengthOption
import com.example.model.StoryQuizQuestion
import com.example.model.StorySentence
import com.example.model.StoryToken
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "GeminiStoryGenerator"

class GeminiStoryGenerator {

    private val storySchema = Schema.obj(
        properties = mapOf(
            "titleJp" to Schema.string(description = "Natural Japanese story title"),
            "titleTr" to Schema.string(description = "Natural Turkish translation of the story title"),
            "summaryTr" to Schema.string(description = "One-sentence Turkish summary of the story"),
            "readMinutes" to Schema.integer(description = "Estimated reading time in minutes (1 to 6)"),
            "sentences" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "japanese" to Schema.string(description = "Full natural Japanese sentence"),
                        "reading" to Schema.string(description = "Full Hiragana/Katakana reading of the sentence"),
                        "turkish" to Schema.string(description = "Natural Turkish translation of the sentence"),
                        "tokens" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "surface" to Schema.string(description = "Exact word, phrase, or punctuation mark as written in the sentence"),
                                    "reading" to Schema.string(description = "Hiragana/Katakana reading of this token"),
                                    "romaji" to Schema.string(description = "Hepburn romaji (empty string for punctuation)"),
                                    "meaningTr" to Schema.string(description = "Clear Turkish meaning in context (empty string for punctuation)"),
                                    "grammarRoleTr" to Schema.string(description = "Turkish grammatical role such as İsim, Fiil, Sıfat, Zarf, Edat (empty for punctuation)"),
                                    "isPunctuation" to Schema.boolean(description = "True if the token is Japanese punctuation such as 、 or 。")
                                )
                            ),
                            description = "Sequential clickable tokens composing the Japanese sentence"
                        )
                    )
                ),
                description = "List of sentences making up the story"
            ),
            "quiz" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "questionTr" to Schema.string(description = "Comprehension question in Turkish about the story"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer options in Turkish"
                        ),
                        "correctIndex" to Schema.integer(description = "Zero-based index (0 to 3) of the correct option"),
                        "explanationTr" to Schema.string(description = "Short Turkish explanation referencing the story")
                    )
                ),
                description = "Exactly 3 multiple-choice comprehension questions in Turkish"
            )
        )
    )

    private val config = generationConfig {
        responseMimeType = "application/json"
        responseSchema = storySchema
        temperature = 0.75f
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    suspend fun generateStory(
        level: JlptLevel,
        topic: String,
        length: StoryLengthOption
    ): ReadingStory {
        val prompt = """
            Sen uzman bir Japonca-Türkçe hikaye yazarı ve dil öğretmenisin.
            JLPT ${level.code} (${level.titleTr}) seviyesinin dilbilgisi ve kelime dağarcığına tamamen uygun, doğal ve akıcı bir Japonca kısa hikaye yaz.

            Konu: "$topic"
            Cümle sayısı: Tam ${length.sentenceCount} cümle.

            Kurallar:
            - Her cümleyi (sentences) anlamlı, tıklanabilir parçalara (tokens) böl. Token'lar birleştirildiğinde cümlenin tamamını oluşturmalıdır.
            - Her token için okunuş (reading - yalnızca Hiragana/Katakana), Hepburn romaji, bağlama uygun Türkçe anlam (meaningTr) ve Türkçe dilbilgisi rolü (grammarRoleTr: İsim, Fiil, Sıfat, Zarf, Edat vb.) ver.
            - Noktalama işaretleri (、 。 「 」 vb.) için isPunctuation = true olsun.
            - Metnin sonunda hikaye ile ilgili tam 3 adet 4 şıklı Türkçe anlama sorusu (quiz) hazırla.
            - Tüm başlık, özet, çeviri, kelime açıklamaları ve sorular doğal ve doğru Türkçe olsun.
        """.trimIndent()

        try {
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val root = GeminiResponseParser.parseJsonObjectSafely(response.text, TAG)
            val titleJp = root.optString("titleJp").trim()
            val titleTr = root.optString("titleTr").trim()
            val summaryTr = root.optString("summaryTr").trim()
            val readMinutes = root.optInt("readMinutes", length.sentenceCount.coerceIn(2, 6)).coerceIn(1, 10)

            val sentencesArray = root.optJSONArray("sentences")
                ?: throw IllegalStateException("Üretilen hikayede cümle listesi bulunamadı. Lütfen tekrar dene.")
            val sentences = mutableListOf<StorySentence>()
            for (i in 0 until sentencesArray.length()) {
                val sObj = sentencesArray.optJSONObject(i) ?: continue
                val jp = sObj.optString("japanese").trim()
                if (jp.isEmpty()) continue
                val reading = sObj.optString("reading").trim().ifEmpty { jp }
                val tr = sObj.optString("turkish").trim()

                val tokensArray = sObj.optJSONArray("tokens")
                val tokens = mutableListOf<StoryToken>()
                if (tokensArray != null) {
                    for (tIdx in 0 until tokensArray.length()) {
                        val tObj = tokensArray.optJSONObject(tIdx) ?: continue
                        val surface = tObj.optString("surface")
                        if (surface.isEmpty()) continue
                        val isPunct = tObj.optBoolean("isPunctuation", false) ||
                            surface in setOf("。", "、", "！", "？", "「", "」")
                        tokens.add(
                            StoryToken(
                                surface = surface,
                                reading = tObj.optString("reading", surface).ifEmpty { surface },
                                romaji = tObj.optString("romaji", ""),
                                meaningTr = tObj.optString("meaningTr", ""),
                                grammarRoleTr = tObj.optString("grammarRoleTr", ""),
                                isPunctuation = isPunct
                            )
                        )
                    }
                }
                if (tokens.isEmpty()) {
                    tokens.add(
                        StoryToken(
                            surface = jp,
                            reading = reading,
                            romaji = "",
                            meaningTr = tr,
                            grammarRoleTr = "Cümle",
                            isPunctuation = false
                        )
                    )
                }

                sentences.add(
                    StorySentence(
                        japanese = jp,
                        reading = reading,
                        turkish = tr,
                        tokens = tokens
                    )
                )
            }

            if (sentences.isEmpty()) {
                throw IllegalStateException("Üretilen hikayede geçerli cümle bulunamadı. Lütfen tekrar dene.")
            }

            val quizArray = root.optJSONArray("quiz")
            val quiz = mutableListOf<StoryQuizQuestion>()
            if (quizArray != null) {
                for (qIdx in 0 until quizArray.length()) {
                    val qObj = quizArray.optJSONObject(qIdx) ?: continue
                    val qText = qObj.optString("questionTr").trim()
                    val optArray = qObj.optJSONArray("options")
                    val options = mutableListOf<String>()
                    if (optArray != null) {
                        for (oIdx in 0 until optArray.length()) {
                            val opt = optArray.optString(oIdx).trim()
                            if (opt.isNotEmpty()) options.add(opt)
                        }
                    }
                    if (qText.isNotEmpty() && options.size >= 2) {
                        val correct = qObj.optInt("correctIndex", 0).coerceIn(0, options.lastIndex)
                        quiz.add(
                            StoryQuizQuestion(
                                questionTr = qText,
                                options = options,
                                correctIndex = correct,
                                explanationTr = qObj.optString("explanationTr").trim()
                            )
                        )
                    }
                }
            }

            return ReadingStory(
                id = "ai_story_${level.code.lowercase()}_${UUID.randomUUID().toString().take(8)}",
                level = level,
                titleJp = titleJp.ifEmpty { "新しい物語" },
                titleTr = titleTr.ifEmpty { topic },
                summaryTr = summaryTr.ifEmpty { "$topic hakkında JLPT ${level.code} seviyesinde özgün hikaye." },
                readMinutes = readMinutes,
                sentences = sentences,
                quiz = quiz,
                topicTag = topic.trim(),
                isAiGenerated = true
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Story generation timed out", e)
            throw IllegalStateException("Hikaye üretimi zaman aşımına uğradı. Lütfen tekrar dene.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate story with Gemini", e)
            throw e
        }
    }
}
