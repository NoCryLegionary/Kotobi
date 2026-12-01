package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.JlptLevel
import com.example.model.ReadingStory
import com.example.model.StoryQuizQuestion
import com.example.model.StorySentence
import com.example.model.StoryToken
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "StoriesRepository"

/**
 * Loads all 15 bundled JLPT N5–N1 stories directly from `stories.json` packaged in APK assets.
 * Falls back gracefully to [ReadingContent.fallbackStories] only if the asset cannot be opened.
 */
object StoriesRepository {

    @Volatile
    private var cachedStories: List<ReadingStory>? = null

    fun loadStories(context: Context): List<ReadingStory> {
        cachedStories?.let { return it }
        synchronized(this) {
            cachedStories?.let { return it }
            val parsed = parseStoriesAsset(context.applicationContext)
            val result = parsed.ifEmpty { ReadingContent.stories }
            cachedStories = result
            return result
        }
    }

    private fun parseStoriesAsset(context: Context): List<ReadingStory> {
        return try {
            val rawJson = context.assets.open("stories.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val root = JSONObject(rawJson)
            val storiesArr = root.optJSONArray("stories") ?: return emptyList()
            val result = ArrayList<ReadingStory>(storiesArr.length())

            for (i in 0 until storiesArr.length()) {
                val obj = storiesArr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isEmpty()) continue
                val level = JlptLevel.fromCode(obj.optString("level"))
                val titleJp = obj.optString("titleJp").trim()
                val titleKana = obj.optString("titleKana").trim()
                val titleTr = obj.optString("titleTr").trim()
                val category = obj.optString("category", "Hikaye").trim()
                val readMinutes = obj.optInt("estimatedMinutes", 3).coerceAtLeast(1)

                val paragraphsArr = obj.optJSONArray("paragraphs") ?: JSONArray()
                val sentences = ArrayList<StorySentence>(paragraphsArr.length())
                for (pIdx in 0 until paragraphsArr.length()) {
                    val pObj = paragraphsArr.optJSONObject(pIdx) ?: continue
                    val jp = pObj.optString("jp").trim()
                    val tr = pObj.optString("tr").trim()
                    val tokensArr = pObj.optJSONArray("tokens") ?: JSONArray()
                    val tokens = ArrayList<StoryToken>(tokensArr.length())

                    for (tIdx in 0 until tokensArr.length()) {
                        val tObj = tokensArr.optJSONObject(tIdx) ?: continue
                        val surface = tObj.optString("text").trim()
                        if (surface.isEmpty()) continue
                        val reading = tObj.optString("reading", surface).trim()
                        val romaji = tObj.optString("romaji", "").trim()
                        val meaningTr = tObj.optString("meaningTr", "").trim()
                        val pos = tObj.optString("pos", "isim").trim()
                        val isPunct = surface.length == 1 && surface[0] in "。、！？!?,.・「」『』"
                        val saveable = tObj.optBoolean("saveable", !isPunct)
                        tokens += StoryToken(
                            surface = surface,
                            reading = reading.ifEmpty { surface },
                            romaji = romaji,
                            meaningTr = meaningTr,
                            grammarRoleTr = pos.replaceFirstChar { it.uppercase() },
                            isPunctuation = isPunct,
                            saveable = saveable
                        )
                    }

                    val sentenceReading = tokens.joinToString("") { it.reading.ifBlank { it.surface } }
                    sentences += StorySentence(
                        japanese = jp,
                        reading = sentenceReading.ifBlank { jp },
                        turkish = tr,
                        tokens = tokens
                    )
                }

                val quizArr = obj.optJSONArray("quiz") ?: JSONArray()
                val quiz = ArrayList<StoryQuizQuestion>(quizArr.length())
                for (qIdx in 0 until quizArr.length()) {
                    val qObj = quizArr.optJSONObject(qIdx) ?: continue
                    val optsArr = qObj.optJSONArray("options") ?: JSONArray()
                    val options = (0 until optsArr.length()).map { optsArr.optString(it) }
                    quiz += StoryQuizQuestion(
                        questionTr = qObj.optString("questionTr").trim(),
                        options = options,
                        correctIndex = qObj.optInt("correctIndex", 0),
                        explanationTr = qObj.optString("explanationTr").trim()
                    )
                }

                val firstSentenceTr = sentences.firstOrNull()?.turkish.orEmpty()
                val summaryTr = buildString {
                    if (category.isNotBlank()) append("$category • ")
                    if (firstSentenceTr.isNotBlank()) append(firstSentenceTr)
                    else if (titleKana.isNotBlank()) append(titleKana)
                }

                result += ReadingStory(
                    id = id,
                    level = level,
                    titleJp = titleJp,
                    titleTr = titleTr,
                    summaryTr = summaryTr,
                    readMinutes = readMinutes,
                    sentences = sentences,
                    quiz = quiz,
                    topicTag = category.takeIf { it.isNotBlank() },
                    isAiGenerated = false
                )
            }
            Log.i(TAG, "Loaded ${result.size} stories from stories.json")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse stories.json", e)
            emptyList()
        }
    }
}
