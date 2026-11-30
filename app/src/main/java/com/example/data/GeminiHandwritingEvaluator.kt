package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.WritingCharacter
import com.example.model.WritingEvaluationResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiHandwritingEval"

class GeminiHandwritingEvaluator {

    private val evaluationSchema = Schema.obj(
        properties = mapOf(
            "score" to Schema.integer(
                description = "Overall handwriting accuracy, proportion, and neatness score from 0 to 100"
            ),
            "balanceComment" to Schema.string(
                description = "Concise, clear Turkish feedback (1-2 sentences) evaluating character balance, proportions, and centering"
            ),
            "strokeTips" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 short, specific, actionable Turkish bullet tips for improving stroke shape, angles, length, or order"
            ),
            "encouragement" to Schema.string(
                description = "Warm one-sentence encouraging closing remark in Turkish"
            )
        )
    )

    private val config = generationConfig {
        responseMimeType = "application/json"
        responseSchema = evaluationSchema
        temperature = 0.4f
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    suspend fun evaluateDrawing(
        bitmap: Bitmap,
        target: WritingCharacter,
        drawnStrokeCount: Int
    ): WritingEvaluationResult {
        val levelInfo = target.level?.let { "JLPT ${it.code} Kanji" } ?: target.mode.labelTr
        val prompt = """
            Sen sabırlı ve uzman bir Japonca kaligrafi (shodō) öğretmenisin.
            Ekteki görüntüde kullanıcının kare Japonca yazı defteri üzerine çizdiği karakter yer alıyor.

            Hedef karakter: ${target.character} ($levelInfo)
            Anlamı: ${target.meaningTr}
            Beklenen standart vuruş sayısı: ${target.strokes}
            Kullanıcının çizdiği vuruş sayısı: $drawnStrokeCount

            Görüntüyü hedef karakter "${target.character}" ile dikkatlice karşılaştır:
            - Karakter tamamen farklı veya tanınmaz durumdaysa puanı dürüstçe düşük ver (0-35).
            - Karakter tanınabilir ama oran/vuruş hataları varsa orta puan ver (40-75).
            - Orantılı, temiz ve doğru yapıdaysa yüksek puan ver (76-100).
            - Tüm yorum ve önerileri kısa, anlaşılır ve doğal Türkçe ile yaz.
            - strokeTips alanında 2 veya 3 kısa, somut vuruş iyileştirme maddesi ver.
        """.trimIndent()

        try {
            val response = withTimeout(60_000L) {
                model.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                )
            }
            val root = GeminiResponseParser.parseJsonObjectSafely(response.text, TAG)
            val score = root.optInt("score", 0).coerceIn(0, 100)
            val balanceComment = root.optString("balanceComment").trim()
                .ifEmpty { "Karakter genel oran ve denge açısından değerlendirildi." }
            val tipsArray = root.optJSONArray("strokeTips")
            val tips = mutableListOf<String>()
            if (tipsArray != null) {
                for (i in 0 until tipsArray.length()) {
                    val tip = tipsArray.optString(i).trim()
                    if (tip.isNotEmpty()) tips.add(tip)
                }
            }
            val encouragement = root.optString("encouragement").trim()

            return WritingEvaluationResult(
                score = score,
                balanceComment = balanceComment,
                strokeTips = tips,
                encouragement = encouragement
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Handwriting evaluation timed out", e)
            throw IllegalStateException("Çizim değerlendirmesi zaman aşımına uğradı. Lütfen tekrar dene.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Handwriting evaluation failed", e)
            throw e
        }
    }
}
