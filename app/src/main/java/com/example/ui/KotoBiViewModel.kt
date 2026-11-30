package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.JapaneseSpeechHelper
import com.example.data.GeminiHandwritingEvaluator
import com.example.data.GeminiResponseParser
import com.example.data.GeminiStoryGenerator
import com.example.data.GeminiTranslatorService
import com.example.data.GeminiVocabGenerator
import com.example.data.KotoBiContent
import com.example.data.UserProgressRepository
import com.example.model.JlptLevel
import com.example.model.KotoBiTab
import com.example.model.PackGenerationUiState
import com.example.model.ReadingStory
import com.example.model.SrsRating
import com.example.model.StoryGenerationUiState
import com.example.model.StoryLengthOption
import com.example.model.StorySentence
import com.example.model.StoryToken
import com.example.model.StudyTimerStatus
import com.example.model.TranslationDirection
import com.example.model.TranslationResult
import com.example.model.TranslationTokenAnalysis
import com.example.model.TranslationTone
import com.example.model.TranslationUiState
import com.example.model.UserProgressState
import com.example.model.VocabCategory
import com.example.model.VocabItem
import com.example.model.WritingCharacter
import com.example.model.WritingEvaluationUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "KotoBiViewModel"
private const val IDLE_TIMEOUT_MS = 120_000L // 2 minutes without interaction pauses the timer
private const val PERSIST_INTERVAL_SECONDS = 5
private const val STREAK_BANNER_DURATION_MS = 6_000L

private data class LiveTimerSnapshot(
    val dateKey: String,
    val seconds: Int,
    val initialized: Boolean
)

class KotoBiViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UserProgressRepository(application.applicationContext)
    private val speechHelper = JapaneseSpeechHelper(application.applicationContext)
    private val geminiVocabGenerator = GeminiVocabGenerator()
    private val geminiHandwritingEvaluator = GeminiHandwritingEvaluator()
    private val geminiStoryGenerator = GeminiStoryGenerator()
    private val geminiTranslatorService = GeminiTranslatorService()

    private val _repoProgress: StateFlow<UserProgressState> = repository.progressFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserProgressState()
    )

    private val _liveTimer = MutableStateFlow(
        LiveTimerSnapshot(
            dateKey = repository.todayDateKey(),
            seconds = 0,
            initialized = false
        )
    )

    val progressState: StateFlow<UserProgressState> = combine(
        _repoProgress,
        _liveTimer
    ) { repo, live ->
        if (!live.initialized) {
            repo
        } else if (live.dateKey == repo.todayDateKey) {
            repo.copy(todayStudiedSeconds = maxOf(repo.todayStudiedSeconds, live.seconds))
        } else {
            // Date rolled over at midnight before DataStore refreshed
            repo.copy(
                todayDateKey = live.dateKey,
                todayStudiedSeconds = live.seconds
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserProgressState()
    )

    private val _isForeground = MutableStateFlow(true)
    private val _isStoryOpen = MutableStateFlow(false)
    private val lastInteractionMs = AtomicLong(System.currentTimeMillis())
    private var lastPersistedSeconds: Int = -1
    private var lastPersistedDateKey: String = ""

    private val _timerStatus = MutableStateFlow(StudyTimerStatus.STANDBY)
    val timerStatus: StateFlow<StudyTimerStatus> = _timerStatus.asStateFlow()

    private val _streakCompletedBannerVisible = MutableStateFlow(false)
    val streakCompletedBannerVisible: StateFlow<Boolean> = _streakCompletedBannerVisible.asStateFlow()
    private var streakBannerDismissJob: Job? = null

    private val _selectedTab = MutableStateFlow(KotoBiTab.HOME)
    val selectedTab: StateFlow<KotoBiTab> = _selectedTab.asStateFlow()

    val speakingText: StateFlow<String?> = speechHelper.speakingText
    val isPlayingStory: StateFlow<Boolean> = speechHelper.isPlayingSequence
    val activeStorySentenceIndex: StateFlow<Int?> = speechHelper.activeSequenceIndex

    private val _packGenerationState = MutableStateFlow<PackGenerationUiState>(PackGenerationUiState.Idle)
    val packGenerationState: StateFlow<PackGenerationUiState> = _packGenerationState.asStateFlow()

    private val _writingEvaluationState =
        MutableStateFlow<WritingEvaluationUiState>(WritingEvaluationUiState.Idle)
    val writingEvaluationState: StateFlow<WritingEvaluationUiState> =
        _writingEvaluationState.asStateFlow()

    private val _storyGenerationState =
        MutableStateFlow<StoryGenerationUiState>(StoryGenerationUiState.Idle)
    val storyGenerationState: StateFlow<StoryGenerationUiState> =
        _storyGenerationState.asStateFlow()

    private val _translationState =
        MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val translationState: StateFlow<TranslationUiState> =
        _translationState.asStateFlow()

    private val _pendingOpenStoryId = MutableStateFlow<String?>(null)
    val pendingOpenStoryId: StateFlow<String?> = _pendingOpenStoryId.asStateFlow()

    init {
        startStudyTimerLoop()
    }

    private fun isInActivePractice(
        tab: KotoBiTab = _selectedTab.value,
        storyOpen: Boolean = _isStoryOpen.value
    ): Boolean {
        return when (tab) {
            KotoBiTab.VOCABULARY -> true
            KotoBiTab.WRITING -> true
            KotoBiTab.READING -> storyOpen
            KotoBiTab.HOME, KotoBiTab.TRANSLATOR -> false
        }
    }

    private fun startStudyTimerLoop() {
        viewModelScope.launch {
            repository.validateStreakOnOpen()
            val initial = _repoProgress.first { it.isLoaded }
            val startDate = initial.todayDateKey.ifBlank { repository.todayDateKey() }
            _liveTimer.value = LiveTimerSnapshot(
                dateKey = startDate,
                seconds = initial.todayStudiedSeconds,
                initialized = true
            )
            lastPersistedDateKey = startDate
            lastPersistedSeconds = initial.todayStudiedSeconds
            lastInteractionMs.set(System.currentTimeMillis())

            while (isActive) {
                delay(1_000L)

                val currentLive = _liveTimer.value
                val nowDate = repository.todayDateKey()

                // Midnight rollover check: reset today's timer to 0 and validate streak
                if (nowDate != currentLive.dateKey) {
                    flushLiveSeconds(currentLive.dateKey, currentLive.seconds)
                    repository.validateStreakOnOpen()
                    _liveTimer.value = LiveTimerSnapshot(
                        dateKey = nowDate,
                        seconds = 0,
                        initialized = true
                    )
                    lastPersistedDateKey = nowDate
                    lastPersistedSeconds = 0
                    repository.persistStudySecondsForDate(nowDate, 0)
                    continue
                }

                if (!_isForeground.value) {
                    if (_timerStatus.value != StudyTimerStatus.PAUSED_BACKGROUND) {
                        _timerStatus.value = StudyTimerStatus.PAUSED_BACKGROUND
                    }
                    continue
                }

                // Never run timer on Home, Translator, or Reading library list
                if (!isInActivePractice()) {
                    if (_timerStatus.value != StudyTimerStatus.STANDBY) {
                        _timerStatus.value = StudyTimerStatus.STANDBY
                        flushLiveSeconds(currentLive.dateKey, currentLive.seconds)
                    }
                    continue
                }

                val idleDurationMs = System.currentTimeMillis() - lastInteractionMs.get()
                if (idleDurationMs >= IDLE_TIMEOUT_MS) {
                    if (_timerStatus.value != StudyTimerStatus.PAUSED_IDLE) {
                        _timerStatus.value = StudyTimerStatus.PAUSED_IDLE
                        flushLiveSeconds(currentLive.dateKey, currentLive.seconds)
                    }
                    continue
                }

                if (_timerStatus.value != StudyTimerStatus.ACTIVE) {
                    _timerStatus.value = StudyTimerStatus.ACTIVE
                }

                val nextSeconds = currentLive.seconds + 1
                _liveTimer.value = currentLive.copy(seconds = nextSeconds)

                val currentRepo = _repoProgress.value
                val reachedGoalNow =
                    nextSeconds >= currentRepo.dailyGoalSeconds && !currentRepo.isTodayStreakCompleted

                if (reachedGoalNow || nextSeconds % PERSIST_INTERVAL_SECONDS == 0) {
                    flushLiveSeconds(nowDate, nextSeconds)
                }
            }
        }
    }

    private fun flushLiveSecondsAsync() {
        val snapshot = _liveTimer.value
        if (snapshot.initialized) {
            viewModelScope.launch {
                withContext(NonCancellable) {
                    flushLiveSeconds(snapshot.dateKey, snapshot.seconds)
                }
            }
        }
    }

    private suspend fun flushLiveSeconds(dateKey: String, seconds: Int) {
        if (dateKey.isBlank()) return
        if (dateKey == lastPersistedDateKey && seconds <= lastPersistedSeconds) return
        val justCompletedToday = repository.persistStudySecondsForDate(dateKey, seconds)
        lastPersistedDateKey = dateKey
        lastPersistedSeconds = seconds
        if (justCompletedToday) {
            triggerStreakCompletedBanner()
        }
    }

    private fun triggerStreakCompletedBanner() {
        _streakCompletedBannerVisible.value = true
        streakBannerDismissJob?.cancel()
        streakBannerDismissJob = viewModelScope.launch {
            delay(STREAK_BANNER_DURATION_MS)
            _streakCompletedBannerVisible.value = false
        }
    }

    fun dismissStreakBanner() {
        streakBannerDismissJob?.cancel()
        _streakCompletedBannerVisible.value = false
    }

    fun recordUserInteraction() {
        lastInteractionMs.set(System.currentTimeMillis())
        if (_isForeground.value && isInActivePractice() && _timerStatus.value == StudyTimerStatus.PAUSED_IDLE) {
            _timerStatus.value = StudyTimerStatus.ACTIVE
        }
    }

    fun setReadingStoryOpen(isOpen: Boolean) {
        val wasPracticing = isInActivePractice()
        _isStoryOpen.value = isOpen
        val nowPracticing = isInActivePractice()

        if (wasPracticing && !nowPracticing) {
            _timerStatus.value = StudyTimerStatus.STANDBY
            flushLiveSecondsAsync()
        } else if (!wasPracticing && nowPracticing) {
            lastInteractionMs.set(System.currentTimeMillis())
            if (_isForeground.value) {
                _timerStatus.value = StudyTimerStatus.ACTIVE
            }
        }
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        val wasForeground = _isForeground.value
        _isForeground.value = inForeground

        if (!inForeground) {
            _timerStatus.value = StudyTimerStatus.PAUSED_BACKGROUND
            flushLiveSecondsAsync()
        } else {
            lastInteractionMs.set(System.currentTimeMillis())
            _timerStatus.value = if (isInActivePractice()) {
                StudyTimerStatus.ACTIVE
            } else {
                StudyTimerStatus.STANDBY
            }
            if (!wasForeground) {
                viewModelScope.launch {
                    val nowDate = repository.todayDateKey()
                    val snapshot = _liveTimer.value
                    repository.validateStreakOnOpen()
                    if (snapshot.initialized && nowDate != snapshot.dateKey) {
                        _liveTimer.value = LiveTimerSnapshot(
                            dateKey = nowDate,
                            seconds = 0,
                            initialized = true
                        )
                        lastPersistedDateKey = nowDate
                        lastPersistedSeconds = 0
                        repository.persistStudySecondsForDate(nowDate, 0)
                    }
                }
            }
        }
    }

    fun selectTab(tab: KotoBiTab) {
        recordUserInteraction()
        val wasPracticing = isInActivePractice()
        if (_selectedTab.value != tab) {
            speechHelper.stop()
            if (_selectedTab.value == KotoBiTab.READING && tab != KotoBiTab.READING) {
                _isStoryOpen.value = false
            }
        }
        _selectedTab.value = tab
        val nowPracticing = isInActivePractice()

        if (wasPracticing && !nowPracticing) {
            _timerStatus.value = StudyTimerStatus.STANDBY
            flushLiveSecondsAsync()
        } else if (!wasPracticing && nowPracticing) {
            lastInteractionMs.set(System.currentTimeMillis())
            if (_isForeground.value) {
                _timerStatus.value = StudyTimerStatus.ACTIVE
            }
        }
    }

    fun selectJlptLevel(level: JlptLevel) {
        recordUserInteraction()
        viewModelScope.launch {
            repository.selectJlptLevel(level)
        }
    }

    fun updateDailyGoal(minutes: Int) {
        recordUserInteraction()
        viewModelScope.launch {
            val snapshot = _liveTimer.value
            if (snapshot.initialized) {
                flushLiveSeconds(snapshot.dateKey, snapshot.seconds)
            }
            val justCompletedToday = repository.updateDailyGoal(minutes)
            if (justCompletedToday) {
                triggerStreakCompletedBanner()
            }
        }
    }

    fun reviewWordWithSrs(item: VocabItem, rating: SrsRating) {
        viewModelScope.launch {
            repository.reviewWordWithSrs(item, rating)
        }
    }

    fun recordQuizCorrectAnswer(item: VocabItem) {
        viewModelScope.launch {
            repository.recordQuizCorrectAnswer(item)
        }
    }

    fun generateVocabularyPack(
        level: JlptLevel,
        theme: String,
        preferredCategory: VocabCategory?
    ) {
        val cleanedTheme = theme.trim()
        if (cleanedTheme.isEmpty()) {
            _packGenerationState.value = PackGenerationUiState.Error("Lütfen bir tema adı yaz veya seç.")
            return
        }

        viewModelScope.launch {
            _packGenerationState.value = PackGenerationUiState.Loading
            try {
                val existingKanji = KotoBiContent.allVocabulary(progressState.value.customWords)
                    .map { it.kanji }
                    .toSet()

                val newWords = geminiVocabGenerator.generateVocabularyPack(
                    level = level,
                    theme = cleanedTheme,
                    preferredCategory = preferredCategory,
                    existingKanji = existingKanji
                )

                repository.addCustomVocabPack(
                    words = newWords,
                    level = level,
                    theme = cleanedTheme
                )
                _packGenerationState.value = PackGenerationUiState.Success(
                    count = newWords.size,
                    theme = cleanedTheme,
                    level = level
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini vocabulary pack generation failed", e)
                _packGenerationState.value = PackGenerationUiState.Error(
                    GeminiResponseParser.toUserFriendlyTurkishError(
                        e,
                        "Kelime paketi üretilemedi. Lütfen tekrar dene."
                    )
                )
            }
        }
    }

    fun clearPackGenerationState() {
        _packGenerationState.value = PackGenerationUiState.Idle
    }

    fun speakJapanese(text: String, speechRate: Float = 0.9f) {
        speechHelper.speakJapanese(text, speechRate)
    }

    fun playStoryAudio(sentences: List<String>, speechRate: Float) {
        speechHelper.speakSequence(sentences, speechRate)
    }

    fun stopAudio() {
        speechHelper.stop()
    }

    fun markStoryRead(story: ReadingStory) {
        viewModelScope.launch {
            repository.markStoryRead(
                storyId = story.id,
                storyTitle = story.titleTr,
                readMinutes = story.readMinutes
            )
        }
    }

    fun addWordFromStory(
        token: StoryToken,
        level: JlptLevel,
        sentence: StorySentence
    ) {
        viewModelScope.launch {
            repository.addWordFromStory(token, level, sentence)
        }
    }

    fun generateStory(
        level: JlptLevel,
        topic: String,
        length: StoryLengthOption
    ) {
        val cleanedTopic = topic.trim()
        if (cleanedTopic.isEmpty()) {
            _storyGenerationState.value = StoryGenerationUiState.Error("Lütfen bir hikaye konusu yaz veya seç.")
            return
        }

        viewModelScope.launch {
            _storyGenerationState.value = StoryGenerationUiState.Loading
            try {
                val story = geminiStoryGenerator.generateStory(
                    level = level,
                    topic = cleanedTopic,
                    length = length
                )
                repository.addCustomStory(story)
                repository.selectJlptLevel(level)
                _storyGenerationState.value = StoryGenerationUiState.Success(story)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini story generation failed", e)
                _storyGenerationState.value = StoryGenerationUiState.Error(
                    GeminiResponseParser.toUserFriendlyTurkishError(
                        e,
                        "Hikaye oluşturulamadı. Lütfen tekrar dene."
                    )
                )
            }
        }
    }

    fun clearStoryGenerationState() {
        _storyGenerationState.value = StoryGenerationUiState.Idle
    }

    fun markCharacterPracticed(character: WritingCharacter) {
        viewModelScope.launch {
            repository.markCharacterPracticed(
                charId = character.id,
                character = character.character,
                meaningTr = character.meaningTr
            )
        }
    }

    fun evaluateHandwriting(
        bitmap: Bitmap,
        character: WritingCharacter,
        drawnStrokeCount: Int
    ) {
        viewModelScope.launch {
            _writingEvaluationState.value = WritingEvaluationUiState.Loading
            try {
                val result = geminiHandwritingEvaluator.evaluateDrawing(
                    bitmap = bitmap,
                    target = character,
                    drawnStrokeCount = drawnStrokeCount
                )
                _writingEvaluationState.value = WritingEvaluationUiState.Success(result)
                if (result.score >= 60) {
                    repository.markCharacterPracticed(
                        charId = character.id,
                        character = character.character,
                        meaningTr = character.meaningTr
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini handwriting evaluation failed", e)
                _writingEvaluationState.value = WritingEvaluationUiState.Error(
                    GeminiResponseParser.toUserFriendlyTurkishError(
                        e,
                        "Çizim değerlendirilemedi. Lütfen tekrar dene."
                    )
                )
            }
        }
    }

    fun clearWritingEvaluation() {
        _writingEvaluationState.value = WritingEvaluationUiState.Idle
    }

    fun translateText(
        sourceText: String,
        direction: TranslationDirection,
        tone: TranslationTone
    ) {
        val cleaned = sourceText.trim()
        if (cleaned.isEmpty()) {
            _translationState.value = TranslationUiState.Error("Lütfen çevirmek istediğin metni yaz.")
            return
        }

        viewModelScope.launch {
            _translationState.value = TranslationUiState.Loading
            try {
                val result = geminiTranslatorService.translateAndAnalyze(
                    sourceText = cleaned,
                    direction = direction,
                    tone = tone
                )
                repository.saveTranslationToHistory(result)
                _translationState.value = TranslationUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini translation failed", e)
                _translationState.value = TranslationUiState.Error(
                    GeminiResponseParser.toUserFriendlyTurkishError(
                        e,
                        "Çeviri yapılamadı. Lütfen tekrar dene."
                    )
                )
            }
        }
    }

    fun openStoryFromHome(storyId: String) {
        _pendingOpenStoryId.value = storyId
        selectTab(KotoBiTab.READING)
    }

    fun consumePendingOpenStory() {
        _pendingOpenStoryId.value = null
    }

    fun selectHistoryTranslation(result: TranslationResult) {
        _translationState.value = TranslationUiState.Success(result)
    }

    fun clearTranslationState() {
        _translationState.value = TranslationUiState.Idle
    }

    fun clearTranslationHistory() {
        viewModelScope.launch {
            repository.clearTranslationHistory()
        }
    }

    fun addWordFromTranslation(
        token: TranslationTokenAnalysis,
        result: TranslationResult
    ) {
        viewModelScope.launch {
            repository.addWordFromTranslation(
                token = token,
                level = progressState.value.selectedLevel,
                result = result
            )
        }
    }

    fun continueLastActivity() {
        val target = progressState.value.lastActivityTab
        selectTab(if (target == KotoBiTab.HOME) KotoBiTab.VOCABULARY else target)
    }

    override fun onCleared() {
        super.onCleared()
        speechHelper.shutdown()
    }
}
