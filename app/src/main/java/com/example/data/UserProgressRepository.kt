package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlternativeExpression
import com.example.model.CompanionChatMessage
import com.example.model.CompanionEmotion
import com.example.model.CompanionTestPreset
import com.example.model.GrammarTagType
import com.example.model.JlptLevel
import com.example.model.KotoBiTab
import com.example.model.ReadingStory
import com.example.model.SrsCardRecord
import com.example.model.SrsRating
import com.example.model.SrsStatus
import com.example.model.StoryQuizQuestion
import com.example.model.StorySentence
import com.example.model.StoryToken
import com.example.model.TranslationDirection
import com.example.model.TranslationResult
import com.example.model.TranslationTokenAnalysis
import com.example.model.TranslationTone
import com.example.model.UserProgressState
import com.example.model.VocabCategory
import com.example.model.VocabItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private const val TAG = "UserProgressRepo"
private const val MILLIS_PER_DAY = 86_400_000L
private const val DEFAULT_DAILY_GOAL_MINUTES = 15
private const val DAILY_GOAL_SAKURA_COIN_REWARD = 5
private const val STORY_COMPLETE_SAKURA_COIN_REWARD = 15
private const val MAX_COMPANION_CHAT_MESSAGES = 20

private val Context.kotobiLocalStorage: DataStore<Preferences> by preferencesDataStore(
    name = "kotobi_local_storage"
)

class UserProgressRepository(private val context: Context) {

    private object Keys {
        val SELECTED_JLPT_LEVEL = stringPreferencesKey("selected_jlpt_level")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val DAILY_STUDY_SECONDS_JSON = stringPreferencesKey("daily_study_seconds_json")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_COMPLETED_DATE = stringPreferencesKey("last_completed_date")
        val POUT_DAYS_LEFT = intPreferencesKey("companion_pout_days_left")
        val COMPANION_CHAT_HISTORY_JSON = stringPreferencesKey("companion_chat_history_json")
        val SAKURA_COINS = intPreferencesKey("sakura_coins")
        val UNLOCKED_COSTUME_IDS = stringSetPreferencesKey("unlocked_costume_ids")
        val SELECTED_COSTUME_ID = stringPreferencesKey("selected_costume_id")
        val SHOW_FLOATING_COMPANION = booleanPreferencesKey("show_floating_companion")
        val AUTONOMOUS_ROAMING_ENABLED = booleanPreferencesKey("autonomous_roaming_enabled")
        val ANDROID_OVERLAY_ENABLED = booleanPreferencesKey("android_overlay_enabled")
        val LEARNED_WORD_IDS = stringSetPreferencesKey("learned_word_ids")
        val READ_STORY_IDS = stringSetPreferencesKey("read_story_ids")
        val PRACTICED_CHARACTER_IDS = stringSetPreferencesKey("practiced_character_ids")
        val SRS_RECORDS_JSON = stringPreferencesKey("srs_records_json")
        val CUSTOM_VOCAB_JSON = stringPreferencesKey("custom_vocab_json")
        val CUSTOM_STORIES_JSON = stringPreferencesKey("custom_stories_json")
        val TRANSLATION_HISTORY_JSON = stringPreferencesKey("translation_history_json")
        val LAST_READ_STORY_ID = stringPreferencesKey("last_read_story_id")
        val LAST_ACTIVITY_TAB = stringPreferencesKey("last_activity_tab")
        val LAST_ACTIVITY_TITLE = stringPreferencesKey("last_activity_title")
        val LAST_ACTIVITY_SUBTITLE = stringPreferencesKey("last_activity_subtitle")
    }

    fun todayDateKey(): String = dateKeyOffset(0)

    fun yesterdayDateKey(): String = dateKeyOffset(-1)

    private fun dateKeyOffset(offsetDays: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun currentEpochDay(): Long = System.currentTimeMillis() / MILLIS_PER_DAY

    private fun isStreakBroken(
        lastCompletedDate: String,
        todayKey: String,
        yesterdayKey: String
    ): Boolean {
        if (lastCompletedDate.isBlank()) return false
        return lastCompletedDate != todayKey &&
            lastCompletedDate != yesterdayKey &&
            lastCompletedDate < yesterdayKey
    }

    val progressFlow: Flow<UserProgressState> = context.kotobiLocalStorage.data.map { prefs ->
        val todayKey = todayDateKey()
        val yesterdayKey = yesterdayDateKey()

        val level = JlptLevel.fromCode(prefs[Keys.SELECTED_JLPT_LEVEL])
        val goalMinutes = (prefs[Keys.DAILY_GOAL_MINUTES] ?: DEFAULT_DAILY_GOAL_MINUTES).coerceIn(5, 180)
        val dailyMap = parseDailyStudySeconds(prefs[Keys.DAILY_STUDY_SECONDS_JSON])
        val studiedSecondsToday = (dailyMap[todayKey] ?: 0).coerceAtLeast(0)

        val lastCompleted = prefs[Keys.LAST_COMPLETED_DATE] ?: ""
        val rawStreak = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0)
        val broken = isStreakBroken(lastCompleted, todayKey, yesterdayKey)
        val effectiveStreak = if (lastCompleted.isBlank() || broken) {
            0
        } else {
            rawStreak
        }
        val storedPoutDays = (prefs[Keys.POUT_DAYS_LEFT] ?: 0).coerceIn(0, 3)
        val effectivePoutDays = if (broken && rawStreak > 0) 3 else storedPoutDays

        val validCostumeIds = CostumeCatalog.costumes.map { it.id }.toSet()
        val unlockedCostumes = ((prefs[Keys.UNLOCKED_COSTUME_IDS] ?: emptySet()) intersect validCostumeIds) + CostumeCatalog.DEFAULT_COSTUME_ID
        val rawSelectedCostume = prefs[Keys.SELECTED_COSTUME_ID] ?: CostumeCatalog.DEFAULT_COSTUME_ID
        val selectedCostume = if (rawSelectedCostume in unlockedCostumes) {
            rawSelectedCostume
        } else {
            CostumeCatalog.DEFAULT_COSTUME_ID
        }

        UserProgressState(
            selectedLevel = level,
            dailyGoalMinutes = goalMinutes,
            todayStudiedSeconds = studiedSecondsToday,
            todayDateKey = todayKey,
            streakDays = effectiveStreak,
            lastCompletedDate = lastCompleted,
            poutDaysLeft = effectivePoutDays,
            companionChatHistory = parseCompanionChatHistory(prefs[Keys.COMPANION_CHAT_HISTORY_JSON]),
            sakuraCoins = (prefs[Keys.SAKURA_COINS] ?: 0).coerceAtLeast(0),
            unlockedCostumeIds = unlockedCostumes,
            selectedCostumeId = selectedCostume,
            showFloatingCompanion = prefs[Keys.SHOW_FLOATING_COMPANION] ?: true,
            autonomousRoamingEnabled = prefs[Keys.AUTONOMOUS_ROAMING_ENABLED] ?: true,
            androidOverlayEnabled = prefs[Keys.ANDROID_OVERLAY_ENABLED] ?: false,
            learnedWordIds = prefs[Keys.LEARNED_WORD_IDS] ?: emptySet(),
            readStoryIds = prefs[Keys.READ_STORY_IDS] ?: emptySet(),
            practicedCharacterIds = prefs[Keys.PRACTICED_CHARACTER_IDS] ?: emptySet(),
            srsRecords = parseSrsRecords(prefs[Keys.SRS_RECORDS_JSON]),
            customWords = parseCustomWords(prefs[Keys.CUSTOM_VOCAB_JSON]),
            customStories = parseCustomStories(prefs[Keys.CUSTOM_STORIES_JSON]),
            translationHistory = parseTranslationHistory(prefs[Keys.TRANSLATION_HISTORY_JSON]),
            lastReadStoryId = prefs[Keys.LAST_READ_STORY_ID] ?: "",
            lastActivityTab = KotoBiTab.fromRoute(prefs[Keys.LAST_ACTIVITY_TAB]),
            lastActivityTitle = prefs[Keys.LAST_ACTIVITY_TITLE] ?: "",
            lastActivitySubtitle = prefs[Keys.LAST_ACTIVITY_SUBTITLE] ?: "",
            isLoaded = true
        )
    }

    suspend fun selectJlptLevel(level: JlptLevel) {
        context.kotobiLocalStorage.edit { prefs ->
            prefs[Keys.SELECTED_JLPT_LEVEL] = level.code
        }
    }

    /**
     * Checks whether the streak was broken (lastCompletedDate older than yesterday) and resets it to 0.
     * Automatically activates Trip Mode (poutDaysLeft = 3) when a previously active streak is lost.
     */
    suspend fun validateStreakOnOpen(): Boolean {
        val todayKey = todayDateKey()
        val yesterdayKey = yesterdayDateKey()
        var streakBroken = false
        context.kotobiLocalStorage.edit { prefs ->
            val lastCompleted = prefs[Keys.LAST_COMPLETED_DATE] ?: ""
            val currentStreak = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0)
            if (lastCompleted.isBlank()) {
                if (currentStreak != 0) {
                    prefs[Keys.STREAK_DAYS] = 0
                }
            } else if (isStreakBroken(lastCompleted, todayKey, yesterdayKey)) {
                if (currentStreak > 0) {
                    streakBroken = true
                    prefs[Keys.POUT_DAYS_LEFT] = 3
                }
                prefs[Keys.STREAK_DAYS] = 0
            }
        }
        return streakBroken
    }

    /**
     * Persists today's active study seconds under YYYY-MM-DD and checks if the daily goal is met.
     * Increments streak by +1 AT MOST ONCE per day (guarded by lastCompletedDate != dateKey).
     * If in Trip Mode (poutDaysLeft > 0), decrements poutDaysLeft by 1 on each daily goal completion.
     */
    suspend fun persistStudySecondsForDate(dateKey: String, totalSeconds: Int): Boolean {
        val safeSeconds = totalSeconds.coerceAtLeast(0)
        val yesterdayKey = yesterdayDateKey()
        var justCompletedToday = false

        context.kotobiLocalStorage.edit { prefs ->
            val map = parseDailyStudySeconds(prefs[Keys.DAILY_STUDY_SECONDS_JSON]).toMutableMap()
            val previousForDay = map[dateKey] ?: 0
            val finalSeconds = maxOf(previousForDay, safeSeconds)
            map[dateKey] = finalSeconds
            prefs[Keys.DAILY_STUDY_SECONDS_JSON] = serializeDailyStudySeconds(map)

            val goalSeconds = ((prefs[Keys.DAILY_GOAL_MINUTES] ?: DEFAULT_DAILY_GOAL_MINUTES)
                .coerceIn(5, 180)) * 60
            val lastCompleted = prefs[Keys.LAST_COMPLETED_DATE] ?: ""

            if (finalSeconds >= goalSeconds && lastCompleted != dateKey) {
                val currentStreak = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0)
                val nextStreak = if (lastCompleted == yesterdayKey) currentStreak + 1 else 1
                prefs[Keys.STREAK_DAYS] = nextStreak
                prefs[Keys.LAST_COMPLETED_DATE] = dateKey
                prefs[Keys.SAKURA_COINS] =
                    (prefs[Keys.SAKURA_COINS] ?: 0).coerceAtLeast(0) + DAILY_GOAL_SAKURA_COIN_REWARD

                val currentPout = (prefs[Keys.POUT_DAYS_LEFT] ?: 0).coerceAtLeast(0)
                if (currentPout > 0) {
                    prefs[Keys.POUT_DAYS_LEFT] = (currentPout - 1).coerceAtLeast(0)
                }
                justCompletedToday = true
            }
        }
        return justCompletedToday
    }

    /**
     * Updates the user's daily goal (5 / 10 / 15 / 30 min).
     * If today's accumulated real study seconds already satisfy the updated goal, completes today's streak once.
     */
    suspend fun updateDailyGoal(minutes: Int): Boolean {
        val clamped = minutes.coerceIn(5, 180)
        val todayKey = todayDateKey()
        val yesterdayKey = yesterdayDateKey()
        var justCompletedToday = false

        context.kotobiLocalStorage.edit { prefs ->
            prefs[Keys.DAILY_GOAL_MINUTES] = clamped
            val map = parseDailyStudySeconds(prefs[Keys.DAILY_STUDY_SECONDS_JSON])
            val studiedToday = (map[todayKey] ?: 0).coerceAtLeast(0)
            val lastCompleted = prefs[Keys.LAST_COMPLETED_DATE] ?: ""
            if (studiedToday >= clamped * 60 && lastCompleted != todayKey) {
                val currentStreak = (prefs[Keys.STREAK_DAYS] ?: 0).coerceAtLeast(0)
                val nextStreak = if (lastCompleted == yesterdayKey) currentStreak + 1 else 1
                prefs[Keys.STREAK_DAYS] = nextStreak
                prefs[Keys.LAST_COMPLETED_DATE] = todayKey
                prefs[Keys.SAKURA_COINS] =
                    (prefs[Keys.SAKURA_COINS] ?: 0).coerceAtLeast(0) + DAILY_GOAL_SAKURA_COIN_REWARD

                val currentPout = (prefs[Keys.POUT_DAYS_LEFT] ?: 0).coerceAtLeast(0)
                if (currentPout > 0) {
                    prefs[Keys.POUT_DAYS_LEFT] = (currentPout - 1).coerceAtLeast(0)
                }
                justCompletedToday = true
            }
        }
        return justCompletedToday
    }

    suspend fun appendCompanionMessages(messages: List<CompanionChatMessage>) {
        if (messages.isEmpty()) return
        context.kotobiLocalStorage.edit { prefs ->
            val existing = parseCompanionChatHistory(prefs[Keys.COMPANION_CHAT_HISTORY_JSON])
            val merged = (existing + messages).takeLast(MAX_COMPANION_CHAT_MESSAGES)
            prefs[Keys.COMPANION_CHAT_HISTORY_JSON] = serializeCompanionChatHistory(merged)
        }
    }

    suspend fun clearCompanionChatHistory() {
        context.kotobiLocalStorage.edit { prefs ->
            prefs[Keys.COMPANION_CHAT_HISTORY_JSON] = "[]"
        }
    }

    /**
     * Developer Test Bar preset switcher to test Trip, Normal (Day 4), and Flirty (Day 14) moods instantly.
     */
    suspend fun applyMoodDevPreset(preset: CompanionTestPreset) {
        val todayKey = todayDateKey()
        val yesterdayKey = yesterdayDateKey()
        context.kotobiLocalStorage.edit { prefs ->
            when (preset) {
                CompanionTestPreset.TRIP_BROKEN -> {
                    prefs[Keys.STREAK_DAYS] = 0
                    prefs[Keys.POUT_DAYS_LEFT] = 3
                    prefs[Keys.LAST_COMPLETED_DATE] = ""
                }
                CompanionTestPreset.NORMAL_DAY_4 -> {
                    prefs[Keys.STREAK_DAYS] = 4
                    prefs[Keys.POUT_DAYS_LEFT] = 0
                    prefs[Keys.LAST_COMPLETED_DATE] = yesterdayKey
                }
                CompanionTestPreset.FLIRTY_DAY_14 -> {
                    prefs[Keys.STREAK_DAYS] = 14
                    prefs[Keys.POUT_DAYS_LEFT] = 0
                    prefs[Keys.LAST_COMPLETED_DATE] = todayKey
                }
            }
        }
    }

    suspend fun equipCostume(costumeId: String) {
        context.kotobiLocalStorage.edit { prefs ->
            val unlocked = (prefs[Keys.UNLOCKED_COSTUME_IDS] ?: emptySet()) + CostumeCatalog.DEFAULT_COSTUME_ID
            if (costumeId in unlocked) {
                prefs[Keys.SELECTED_COSTUME_ID] = costumeId
            }
        }
    }

    suspend fun purchaseCostumeWithCoins(costumeId: String, cost: Int): Boolean {
        var purchased = false
        context.kotobiLocalStorage.edit { prefs ->
            val unlocked = (prefs[Keys.UNLOCKED_COSTUME_IDS] ?: emptySet()) + CostumeCatalog.DEFAULT_COSTUME_ID
            if (costumeId in unlocked) {
                prefs[Keys.SELECTED_COSTUME_ID] = costumeId
                purchased = true
                return@edit
            }
            val currentCoins = (prefs[Keys.SAKURA_COINS] ?: 0).coerceAtLeast(0)
            if (currentCoins >= cost) {
                prefs[Keys.SAKURA_COINS] = currentCoins - cost
                prefs[Keys.UNLOCKED_COSTUME_IDS] = unlocked + costumeId
                prefs[Keys.SELECTED_COSTUME_ID] = costumeId
                purchased = true
            }
        }
        return purchased
    }

    suspend fun unlockPremiumCostume(costumeId: String) {
        context.kotobiLocalStorage.edit { prefs ->
            val unlocked = (prefs[Keys.UNLOCKED_COSTUME_IDS] ?: emptySet()) + CostumeCatalog.DEFAULT_COSTUME_ID
            prefs[Keys.UNLOCKED_COSTUME_IDS] = unlocked + costumeId
            prefs[Keys.SELECTED_COSTUME_ID] = costumeId
        }
    }

    suspend fun setShowFloatingCompanion(show: Boolean) {
        context.kotobiLocalStorage.edit { prefs ->
            prefs[Keys.SHOW_FLOATING_COMPANION] = show
        }
    }

    suspend fun setAutonomousRoamingEnabled(enabled: Boolean) {
        context.kotobiLocalStorage.edit { prefs ->
            prefs[Keys.AUTONOMOUS_ROAMING_ENABLED] = enabled
        }
    }

    suspend fun setAndroidOverlayEnabled(enabled: Boolean) {
        context.kotobiLocalStorage.edit { prefs ->
            prefs[Keys.ANDROID_OVERLAY_ENABLED] = enabled
        }
    }

    suspend fun reviewWordWithSrs(item: VocabItem, rating: SrsRating) {
        val todayEpoch = currentEpochDay()

        context.kotobiLocalStorage.edit { prefs ->
            val records = parseSrsRecords(prefs[Keys.SRS_RECORDS_JSON]).toMutableMap()
            val previous = records[item.id] ?: SrsCardRecord(wordId = item.id)

            val updatedRecord = when (rating) {
                SrsRating.AGAIN -> SrsCardRecord(
                    wordId = item.id,
                    status = SrsStatus.AGAIN,
                    intervalDays = 0,
                    repetitions = 0,
                    nextReviewEpochDay = todayEpoch
                )
                SrsRating.HARD -> SrsCardRecord(
                    wordId = item.id,
                    status = SrsStatus.HARD,
                    intervalDays = 1,
                    repetitions = (previous.repetitions).coerceAtLeast(1),
                    nextReviewEpochDay = todayEpoch + 1
                )
                SrsRating.GOOD -> {
                    val nextReps = previous.repetitions + 1
                    val nextInterval = when (nextReps) {
                        1 -> 1
                        2 -> 3
                        3 -> 7
                        4 -> 14
                        else -> 30
                    }
                    SrsCardRecord(
                        wordId = item.id,
                        status = SrsStatus.MASTERED,
                        intervalDays = nextInterval,
                        repetitions = nextReps,
                        nextReviewEpochDay = todayEpoch + nextInterval
                    )
                }
            }

            records[item.id] = updatedRecord
            prefs[Keys.SRS_RECORDS_JSON] = serializeSrsRecords(records)

            val learnedSet = prefs[Keys.LEARNED_WORD_IDS]?.toMutableSet() ?: mutableSetOf()
            when (rating) {
                SrsRating.GOOD -> learnedSet.add(item.id)
                SrsRating.AGAIN -> learnedSet.remove(item.id)
                SrsRating.HARD -> Unit
            }
            prefs[Keys.LEARNED_WORD_IDS] = learnedSet

            prefs[Keys.LAST_ACTIVITY_TAB] = KotoBiTab.VOCABULARY.route
            prefs[Keys.LAST_ACTIVITY_TITLE] = "${item.level.code} Bilgi Kartları"
            prefs[Keys.LAST_ACTIVITY_SUBTITLE] = "Son çalışılan: ${item.kanji} (${item.meaningTr})"
        }
    }

    suspend fun recordQuizCorrectAnswer(item: VocabItem) {
        val todayEpoch = currentEpochDay()
        context.kotobiLocalStorage.edit { prefs ->
            val learnedSet = prefs[Keys.LEARNED_WORD_IDS]?.toMutableSet() ?: mutableSetOf()
            learnedSet.add(item.id)
            prefs[Keys.LEARNED_WORD_IDS] = learnedSet

            val records = parseSrsRecords(prefs[Keys.SRS_RECORDS_JSON]).toMutableMap()
            val prev = records[item.id]
            if (prev == null || prev.status != SrsStatus.MASTERED) {
                records[item.id] = SrsCardRecord(
                    wordId = item.id,
                    status = SrsStatus.MASTERED,
                    intervalDays = 3,
                    repetitions = (prev?.repetitions ?: 0) + 1,
                    nextReviewEpochDay = todayEpoch + 3
                )
                prefs[Keys.SRS_RECORDS_JSON] = serializeSrsRecords(records)
            }

            prefs[Keys.LAST_ACTIVITY_TAB] = KotoBiTab.VOCABULARY.route
            prefs[Keys.LAST_ACTIVITY_TITLE] = "${item.level.code} Hızlı Quiz"
            prefs[Keys.LAST_ACTIVITY_SUBTITLE] = "Son doğru: ${item.kanji} (${item.meaningTr})"
        }
    }

    suspend fun addCustomVocabPack(words: List<VocabItem>, level: JlptLevel, theme: String) {
        if (words.isEmpty()) return
        context.kotobiLocalStorage.edit { prefs ->
            val existing = parseCustomWords(prefs[Keys.CUSTOM_VOCAB_JSON])
            val merged = words + existing
            prefs[Keys.CUSTOM_VOCAB_JSON] = serializeCustomWords(merged)
            prefs[Keys.LAST_ACTIVITY_TAB] = KotoBiTab.VOCABULARY.route
            prefs[Keys.LAST_ACTIVITY_TITLE] = "${level.code} • $theme Paketi"
            prefs[Keys.LAST_ACTIVITY_SUBTITLE] = "${words.size} yeni kelime destene eklendi"
        }
    }

    suspend fun addWordFromStory(
        token: StoryToken,
        level: JlptLevel,
        sentence: StorySentence
    ) {
        val cleanedKanji = token.surface.trim()
        if (cleanedKanji.isEmpty() || token.isPunctuation) return

        val category = when {
            token.grammarRoleTr.contains("Fiil", ignoreCase = true) -> VocabCategory.VERBS
            token.grammarRoleTr.contains("Sıfat", ignoreCase = true) -> VocabCategory.ADJECTIVES
            else -> VocabCategory.DAILY_LIFE
        }

        context.kotobiLocalStorage.edit { prefs ->
            val existing = parseCustomWords(prefs[Keys.CUSTOM_VOCAB_JSON])
            val alreadySaved = existing.any { it.kanji == cleanedKanji && it.isPersonalSaved }
            if (!alreadySaved) {
                val newItem = VocabItem(
                    id = "story_word_${UUID.randomUUID().toString().take(8)}",
                    level = level,
                    category = category,
                    kanji = cleanedKanji,
                    reading = token.reading.ifBlank { cleanedKanji },
                    romaji = token.romaji,
                    meaningTr = token.meaningTr.ifBlank { sentence.turkish },
                    partOfSpeechTr = token.grammarRoleTr.ifBlank { "İfade" },
                    exampleJp = sentence.japanese,
                    exampleReading = sentence.reading,
                    exampleTr = sentence.turkish,
                    themeTag = "Hikayeden",
                    isAiGenerated = false
                )
                prefs[Keys.CUSTOM_VOCAB_JSON] = serializeCustomWords(listOf(newItem) + existing)
            }
        }
    }

    suspend fun addCustomStory(story: ReadingStory) {
        context.kotobiLocalStorage.edit { prefs ->
            val existing = parseCustomStories(prefs[Keys.CUSTOM_STORIES_JSON])
            val merged = listOf(story) + existing
            prefs[Keys.CUSTOM_STORIES_JSON] = serializeCustomStories(merged)
            prefs[Keys.LAST_ACTIVITY_TAB] = KotoBiTab.READING.route
            prefs[Keys.LAST_ACTIVITY_TITLE] = story.titleTr
            prefs[Keys.LAST_ACTIVITY_SUBTITLE] = "JLPT ${story.level.code} • Yeni hikaye oluşturuldu"
        }
    }

    suspend fun saveTranslationToHistory(result: TranslationResult) {
        context.kotobiLocalStorage.edit { prefs ->
            val existing = parseTranslationHistory(prefs[Keys.TRANSLATION_HISTORY_JSON])
            val filtered = existing.filterNot {
                it.sourceText.equals(result.sourceText, ignoreCase = true) &&
                    it.direction == result.direction &&
                    it.tone == result.tone
            }
            val updated = (listOf(result) + filtered).take(20)
            prefs[Keys.TRANSLATION_HISTORY_JSON] = serializeTranslationHistory(updated)
            prefs[Keys.LAST_ACTIVITY_TAB] = KotoBiTab.TRANSLATOR.route
            prefs[Keys.LAST_ACTIVITY_TITLE] = "Çeviri Motoru (${result.direction.labelTr})"
            prefs[Keys.LAST_ACTIVITY_SUBTITLE] = result.translatedText.take(48)
        }
    }

    suspend fun clearTranslationHistory() {
        context.kotobiLocalStorage.edit { prefs ->
            prefs[Keys.TRANSLATION_HISTORY_JSON] = "[]"
        }
    }

    suspend fun addWordFromTranslation(
        token: TranslationTokenAnalysis,
        level: JlptLevel,
        result: TranslationResult
    ) {
        val cleanedKanji = token.surface.trim()
        if (cleanedKanji.isEmpty() || token.isPunctuation) return

        val category = when (token.tagType) {
            GrammarTagType.VERB -> VocabCategory.VERBS
            GrammarTagType.ADJECTIVE -> VocabCategory.ADJECTIVES
            else -> if (result.tone == TranslationTone.FORMAL) {
                VocabCategory.BUSINESS_ACADEMIC
            } else {
                VocabCategory.DAILY_LIFE
            }
        }

        context.kotobiLocalStorage.edit { prefs ->
            val existing = parseCustomWords(prefs[Keys.CUSTOM_VOCAB_JSON])
            val alreadySaved = existing.any { it.kanji == cleanedKanji && it.isPersonalSaved }
            if (!alreadySaved) {
                val newItem = VocabItem(
                    id = "tr_word_${UUID.randomUUID().toString().take(8)}",
                    level = level,
                    category = category,
                    kanji = cleanedKanji,
                    reading = token.reading.ifBlank { cleanedKanji },
                    romaji = token.romaji,
                    meaningTr = token.meaningTr.ifBlank { token.grammarRoleTr },
                    partOfSpeechTr = token.tagType.labelTr,
                    exampleJp = result.japaneseText,
                    exampleReading = result.japaneseReading,
                    exampleTr = result.turkishText,
                    themeTag = "Çeviriden",
                    isAiGenerated = false
                )
                prefs[Keys.CUSTOM_VOCAB_JSON] = serializeCustomWords(listOf(newItem) + existing)
            }
        }
    }

    suspend fun toggleWordLearned(wordId: String, wordTitle: String, level: JlptLevel) {
        context.kotobiLocalStorage.edit { prefs ->
            val current = prefs[Keys.LEARNED_WORD_IDS]?.toMutableSet() ?: mutableSetOf()
            if (current.contains(wordId)) {
                current.remove(wordId)
            } else {
                current.add(wordId)
            }
            prefs[Keys.LEARNED_WORD_IDS] = current
            prefs[Keys.LAST_ACTIVITY_TAB] = KotoBiTab.VOCABULARY.route
            prefs[Keys.LAST_ACTIVITY_TITLE] = "${level.code} Kelime Kartları"
            prefs[Keys.LAST_ACTIVITY_SUBTITLE] = "Son çalışılan: $wordTitle"
        }
    }

    /**
     * Marks a story as read and awards +15 Sakura Coin on its first-time completion.
     * @return true if this was the first time completing the story (and +15 coins were awarded).
     */
    suspend fun markStoryRead(storyId: String, storyTitle: String, readMinutes: Int): Boolean {
        var awardedCoins = false
        context.kotobiLocalStorage.edit { prefs ->
            val current = prefs[Keys.READ_STORY_IDS]?.toMutableSet() ?: mutableSetOf()
            val isFirstCompletion = current.add(storyId)
            prefs[Keys.READ_STORY_IDS] = current
            prefs[Keys.LAST_READ_STORY_ID] = storyId
            prefs[Keys.LAST_ACTIVITY_TAB] = KotoBiTab.READING.route
            prefs[Keys.LAST_ACTIVITY_TITLE] = storyTitle
            prefs[Keys.LAST_ACTIVITY_SUBTITLE] = "Okuma & Hikayeler • $readMinutes dk okuma"
            if (isFirstCompletion) {
                prefs[Keys.SAKURA_COINS] =
                    (prefs[Keys.SAKURA_COINS] ?: 0).coerceAtLeast(0) + STORY_COMPLETE_SAKURA_COIN_REWARD
                awardedCoins = true
            }
        }
        return awardedCoins
    }

    suspend fun markCharacterPracticed(charId: String, character: String, meaningTr: String) {
        context.kotobiLocalStorage.edit { prefs ->
            val current = prefs[Keys.PRACTICED_CHARACTER_IDS]?.toMutableSet() ?: mutableSetOf()
            current.add(charId)
            prefs[Keys.PRACTICED_CHARACTER_IDS] = current
            prefs[Keys.LAST_ACTIVITY_TAB] = KotoBiTab.WRITING.route
            prefs[Keys.LAST_ACTIVITY_TITLE] = "Yazma Pratiği: $character"
            prefs[Keys.LAST_ACTIVITY_SUBTITLE] = "Son karakter: $meaningTr"
        }
    }

    private fun parseDailyStudySeconds(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val dateKey = keys.next()
                val secs = root.optInt(dateKey, 0).coerceAtLeast(0)
                result[dateKey] = secs
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse daily study seconds", e)
            emptyMap()
        }
    }

    private fun serializeDailyStudySeconds(map: Map<String, Int>): String {
        val root = JSONObject()
        // Keep the latest 14 days so local storage stays clean and lightweight
        map.entries
            .sortedByDescending { it.key }
            .take(14)
            .forEach { (dateKey, secs) ->
                root.put(dateKey, secs.coerceAtLeast(0))
            }
        return root.toString()
    }

    private fun parseSrsRecords(raw: String?): Map<String, SrsCardRecord> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, SrsCardRecord>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = root.getJSONObject(id)
                result[id] = SrsCardRecord(
                    wordId = id,
                    status = SrsStatus.fromCode(obj.optString("status")),
                    intervalDays = obj.optInt("intervalDays", 0),
                    repetitions = obj.optInt("repetitions", 0),
                    nextReviewEpochDay = obj.optLong("nextReviewEpochDay", 0L)
                )
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse SRS records", e)
            emptyMap()
        }
    }

    private fun serializeSrsRecords(records: Map<String, SrsCardRecord>): String {
        val root = JSONObject()
        records.forEach { (id, rec) ->
            val obj = JSONObject().apply {
                put("status", rec.status.code)
                put("intervalDays", rec.intervalDays)
                put("repetitions", rec.repetitions)
                put("nextReviewEpochDay", rec.nextReviewEpochDay)
            }
            root.put(id, obj)
        }
        return root.toString()
    }

    private fun parseCustomWords(raw: String?): List<VocabItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<VocabItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    VocabItem(
                        id = obj.getString("id"),
                        level = JlptLevel.fromCode(obj.optString("level")),
                        category = VocabCategory.fromCode(obj.optString("category")),
                        kanji = obj.getString("kanji"),
                        reading = obj.optString("reading"),
                        romaji = obj.optString("romaji"),
                        meaningTr = obj.getString("meaningTr"),
                        partOfSpeechTr = obj.optString("partOfSpeechTr", "İsim"),
                        exampleJp = obj.optString("exampleJp"),
                        exampleReading = obj.optString("exampleReading"),
                        exampleTr = obj.optString("exampleTr"),
                        themeTag = obj.optString("themeTag").takeIf { it.isNotBlank() },
                        isAiGenerated = obj.optBoolean("isAiGenerated", true)
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse custom vocabulary", e)
            emptyList()
        }
    }

    private fun serializeCustomWords(words: List<VocabItem>): String {
        val array = JSONArray()
        words.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("level", item.level.code)
                put("category", item.category.code)
                put("kanji", item.kanji)
                put("reading", item.reading)
                put("romaji", item.romaji)
                put("meaningTr", item.meaningTr)
                put("partOfSpeechTr", item.partOfSpeechTr)
                put("exampleJp", item.exampleJp)
                put("exampleReading", item.exampleReading)
                put("exampleTr", item.exampleTr)
                put("themeTag", item.themeTag ?: "")
                put("isAiGenerated", item.isAiGenerated)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseCustomStories(raw: String?): List<ReadingStory> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<ReadingStory>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val sentencesArr = obj.optJSONArray("sentences") ?: JSONArray()
                val sentences = mutableListOf<StorySentence>()
                for (sIdx in 0 until sentencesArr.length()) {
                    val sObj = sentencesArr.getJSONObject(sIdx)
                    val tokensArr = sObj.optJSONArray("tokens") ?: JSONArray()
                    val tokens = mutableListOf<StoryToken>()
                    for (tIdx in 0 until tokensArr.length()) {
                        val tObj = tokensArr.getJSONObject(tIdx)
                        tokens.add(
                            StoryToken(
                                surface = tObj.optString("surface"),
                                reading = tObj.optString("reading"),
                                romaji = tObj.optString("romaji"),
                                meaningTr = tObj.optString("meaningTr"),
                                grammarRoleTr = tObj.optString("grammarRoleTr"),
                                isPunctuation = tObj.optBoolean("isPunctuation", false)
                            )
                        )
                    }
                    sentences.add(
                        StorySentence(
                            japanese = sObj.optString("japanese"),
                            reading = sObj.optString("reading"),
                            turkish = sObj.optString("turkish"),
                            tokens = tokens
                        )
                    )
                }

                val quizArr = obj.optJSONArray("quiz") ?: JSONArray()
                val quiz = mutableListOf<StoryQuizQuestion>()
                for (qIdx in 0 until quizArr.length()) {
                    val qObj = quizArr.getJSONObject(qIdx)
                    val optsArr = qObj.optJSONArray("options") ?: JSONArray()
                    val opts = (0 until optsArr.length()).map { optsArr.optString(it) }
                    quiz.add(
                        StoryQuizQuestion(
                            questionTr = qObj.optString("questionTr"),
                            options = opts,
                            correctIndex = qObj.optInt("correctIndex", 0),
                            explanationTr = qObj.optString("explanationTr")
                        )
                    )
                }

                list.add(
                    ReadingStory(
                        id = obj.getString("id"),
                        level = JlptLevel.fromCode(obj.optString("level")),
                        titleJp = obj.optString("titleJp"),
                        titleTr = obj.optString("titleTr"),
                        summaryTr = obj.optString("summaryTr"),
                        readMinutes = obj.optInt("readMinutes", 3),
                        sentences = sentences,
                        quiz = quiz,
                        topicTag = obj.optString("topicTag").takeIf { it.isNotBlank() },
                        isAiGenerated = obj.optBoolean("isAiGenerated", true)
                    )
                )
            }
            list
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse custom stories", e)
            emptyList()
        }
    }

    private fun serializeCustomStories(stories: List<ReadingStory>): String {
        val array = JSONArray()
        stories.forEach { story ->
            val sentencesArr = JSONArray()
            story.sentences.forEach { s ->
                val tokensArr = JSONArray()
                s.tokens.forEach { tok ->
                    tokensArr.put(
                        JSONObject().apply {
                            put("surface", tok.surface)
                            put("reading", tok.reading)
                            put("romaji", tok.romaji)
                            put("meaningTr", tok.meaningTr)
                            put("grammarRoleTr", tok.grammarRoleTr)
                            put("isPunctuation", tok.isPunctuation)
                        }
                    )
                }
                sentencesArr.put(
                    JSONObject().apply {
                        put("japanese", s.japanese)
                        put("reading", s.reading)
                        put("turkish", s.turkish)
                        put("tokens", tokensArr)
                    }
                )
            }

            val quizArr = JSONArray()
            story.quiz.forEach { q ->
                val optsArr = JSONArray()
                q.options.forEach { optsArr.put(it) }
                quizArr.put(
                    JSONObject().apply {
                        put("questionTr", q.questionTr)
                        put("options", optsArr)
                        put("correctIndex", q.correctIndex)
                        put("explanationTr", q.explanationTr)
                    }
                )
            }

            array.put(
                JSONObject().apply {
                    put("id", story.id)
                    put("level", story.level.code)
                    put("titleJp", story.titleJp)
                    put("titleTr", story.titleTr)
                    put("summaryTr", story.summaryTr)
                    put("readMinutes", story.readMinutes)
                    put("sentences", sentencesArr)
                    put("quiz", quizArr)
                    put("topicTag", story.topicTag ?: "")
                    put("isAiGenerated", story.isAiGenerated)
                }
            )
        }
        return array.toString()
    }

    private fun parseTranslationHistory(raw: String?): List<TranslationResult> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<TranslationResult>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val breakdownArr = obj.optJSONArray("breakdown") ?: JSONArray()
                val breakdown = mutableListOf<TranslationTokenAnalysis>()
                for (bIdx in 0 until breakdownArr.length()) {
                    val bObj = breakdownArr.getJSONObject(bIdx)
                    breakdown.add(
                        TranslationTokenAnalysis(
                            surface = bObj.optString("surface"),
                            reading = bObj.optString("reading"),
                            romaji = bObj.optString("romaji"),
                            meaningTr = bObj.optString("meaningTr"),
                            grammarRoleTr = bObj.optString("grammarRoleTr"),
                            tagType = GrammarTagType.fromCode(bObj.optString("tagType")),
                            isPunctuation = bObj.optBoolean("isPunctuation", false)
                        )
                    )
                }

                val altArr = obj.optJSONArray("alternatives") ?: JSONArray()
                val alternatives = mutableListOf<AlternativeExpression>()
                for (aIdx in 0 until altArr.length()) {
                    val aObj = altArr.getJSONObject(aIdx)
                    alternatives.add(
                        AlternativeExpression(
                            japanese = aObj.optString("japanese"),
                            reading = aObj.optString("reading"),
                            romaji = aObj.optString("romaji"),
                            nuanceTr = aObj.optString("nuanceTr")
                        )
                    )
                }

                list.add(
                    TranslationResult(
                        id = obj.getString("id"),
                        direction = TranslationDirection.fromCode(obj.optString("direction")),
                        tone = TranslationTone.fromCode(obj.optString("tone")),
                        sourceText = obj.optString("sourceText"),
                        translatedText = obj.optString("translatedText"),
                        japaneseText = obj.optString("japaneseText"),
                        japaneseReading = obj.optString("japaneseReading"),
                        japaneseRomaji = obj.optString("japaneseRomaji"),
                        turkishText = obj.optString("turkishText"),
                        breakdown = breakdown,
                        alternatives = alternatives,
                        timestampMillis = obj.optLong("timestampMillis", 0L)
                    )
                )
            }
            list.take(20)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse translation history", e)
            emptyList()
        }
    }

    private fun serializeTranslationHistory(items: List<TranslationResult>): String {
        val array = JSONArray()
        items.take(20).forEach { item ->
            val breakdownArr = JSONArray()
            item.breakdown.forEach { tok ->
                breakdownArr.put(
                    JSONObject().apply {
                        put("surface", tok.surface)
                        put("reading", tok.reading)
                        put("romaji", tok.romaji)
                        put("meaningTr", tok.meaningTr)
                        put("grammarRoleTr", tok.grammarRoleTr)
                        put("tagType", tok.tagType.code)
                        put("isPunctuation", tok.isPunctuation)
                    }
                )
            }
            val altArr = JSONArray()
            item.alternatives.forEach { alt ->
                altArr.put(
                    JSONObject().apply {
                        put("japanese", alt.japanese)
                        put("reading", alt.reading)
                        put("romaji", alt.romaji)
                        put("nuanceTr", alt.nuanceTr)
                    }
                )
            }
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("direction", item.direction.code)
                    put("tone", item.tone.code)
                    put("sourceText", item.sourceText)
                    put("translatedText", item.translatedText)
                    put("japaneseText", item.japaneseText)
                    put("japaneseReading", item.japaneseReading)
                    put("japaneseRomaji", item.japaneseRomaji)
                    put("turkishText", item.turkishText)
                    put("breakdown", breakdownArr)
                    put("alternatives", altArr)
                    put("timestampMillis", item.timestampMillis)
                }
            )
        }
        return array.toString()
    }

    private fun parseCompanionChatHistory(raw: String?): List<CompanionChatMessage> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<CompanionChatMessage>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val reply = obj.optString("reply")
                if (reply.isBlank()) continue
                list.add(
                    CompanionChatMessage(
                        id = obj.optString("id").ifBlank { "msg_$i" },
                        isUser = obj.optBoolean("isUser", false),
                        reply = reply,
                        japanesePhrase = obj.optString("japanesePhrase", ""),
                        romaji = obj.optString("romaji", ""),
                        turkishHint = obj.optString("turkishHint", ""),
                        emotion = CompanionEmotion.fromCode(obj.optString("emotion")),
                        timestampMillis = obj.optLong("timestampMillis", 0L)
                    )
                )
            }
            list.takeLast(MAX_COMPANION_CHAT_MESSAGES)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse companion chat history", e)
            emptyList()
        }
    }

    private fun serializeCompanionChatHistory(messages: List<CompanionChatMessage>): String {
        val array = JSONArray()
        messages.takeLast(MAX_COMPANION_CHAT_MESSAGES).forEach { msg ->
            array.put(
                JSONObject().apply {
                    put("id", msg.id)
                    put("isUser", msg.isUser)
                    put("reply", msg.reply)
                    put("japanesePhrase", msg.japanesePhrase)
                    put("romaji", msg.romaji)
                    put("turkishHint", msg.turkishHint)
                    put("emotion", msg.emotion.code)
                    put("timestampMillis", msg.timestampMillis)
                }
            )
        }
        return array.toString()
    }
}
