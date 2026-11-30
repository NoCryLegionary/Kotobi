package com.example.data

import android.util.Log
import kotlinx.coroutines.TimeoutCancellationException
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.UnknownHostException

object GeminiResponseParser {

    /**
     * Safely parses a Gemini JSON object response without ever throwing an uncaught JSONException.
     * Strips accidental whitespace or markdown fences if an unexpected edge response arrives.
     */
    fun parseJsonObjectSafely(rawText: String?, tag: String): JSONObject {
        val cleaned = rawText
            ?.trim()
            ?.removePrefix("```json")
            ?.removePrefix("```JSON")
            ?.removePrefix("```")
            ?.removeSuffix("```")
            ?.trim()
            .orEmpty()

        if (cleaned.isEmpty()) {
            Log.e(tag, "Gemini returned an empty response body.")
            throw IllegalStateException("Yapay zeka boş bir yanıt döndürdü. Lütfen tekrar dene.")
        }

        val jsonCandidate = if (cleaned.startsWith("{") && cleaned.endsWith("}")) {
            cleaned
        } else {
            val start = cleaned.indexOf('{')
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) {
                cleaned.substring(start, end + 1)
            } else {
                cleaned
            }
        }

        return try {
            JSONObject(jsonCandidate)
        } catch (e: JSONException) {
            Log.e(tag, "Failed to parse JSON response from Gemini: ${cleaned.take(240)}", e)
            throw IllegalStateException(
                "Yapay zeka yanıtı beklenmeyen bir formatta geldi. Lütfen tekrar dene.",
                e
            )
        }
    }

    /**
     * Converts technical exceptions into clear, polite Turkish user-facing warning messages.
     */
    fun toUserFriendlyTurkishError(error: Throwable, fallback: String): String {
        if (error is TimeoutCancellationException) {
            return "İstek zaman aşımına uğradı. İnternet bağlantını kontrol edip tekrar dene."
        }
        if (error is UnknownHostException || error is IOException) {
            return "İnternet bağlantısı kurulamadı. Bağlantını kontrol edip tekrar dene."
        }
        if (error is JSONException) {
            return "Yanıt işlenirken bir sorun oluştu. Lütfen tekrar dene."
        }

        val raw = error.message.orEmpty()
        val lower = raw.lowercase()
        return when {
            lower.contains("timeout") || lower.contains("zaman aşımı") ->
                "İstek zaman aşımına uğradı. Lütfen birkaç saniye sonra tekrar dene."
            lower.contains("unable to resolve host") || lower.contains("network") || lower.contains("connect") ->
                "Ağ bağlantısı kurulamadı. İnternet bağlantını kontrol edip tekrar dene."
            lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted") ->
                "Şu an yoğunluk yaşanıyor. Lütfen kısa bir süre bekleyip tekrar dene."
            lower.contains("403") || lower.contains("app check") || lower.contains("permission") ->
                "Yapay zeka servisine erişim doğrulanamadı. Uygulamayı yeniden başlatıp tekrar dene."
            lower.contains("safety") || lower.contains("blocked") ->
                "İstek güvenlik filtresine takıldı. Farklı bir ifade ile tekrar deneyebilirsin."
            raw.isNotBlank() && isTurkishMessage(raw) -> raw
            else -> fallback
        }
    }

    private fun isTurkishMessage(message: String): Boolean {
        val turkishIndicators = listOf(
            "Lütfen", "tekrar", "yanıt", "çeviri", "hikaye", "kelime", "çizim",
            "bağlantı", "zaman", "bulunamadı", "oluştur", "değerlendir"
        )
        return turkishIndicators.any { message.contains(it, ignoreCase = true) }
    }
}
