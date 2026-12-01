package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.JapaneseSpeechHelper
import com.example.data.CompanionEngine
import com.example.data.DrawnStroke
import com.example.data.LocalDictionaryTranslator
import com.example.data.LocalHandwritingEvaluator
import com.example.data.OfflineDictionaryRepository
import com.example.data.PurchaseResult
import com.example.data.PurchaseService
import com.example.data.ReadingContent
import com.example.data.UserProgressRepository
import com.example.model.CompanionChatMessage
import com.example.model.CompanionChatUiState
import com.example.model.CompanionEmotion
import com.example.model.CompanionMood
import com.example.model.CompanionQuickReply
import com.example.model.CompanionReplyPayload
import com.example.model.CompanionTestPreset
import com.example.model.CostumeItem
import com.example.model.CostumePricing
import com.example.model.JlptLevel
import com.example.model.KotoBiTab
import com.example.model.ReadingStory
import com.example.model.SrsRating
import com.example.model.StorySentence
import com.example.model.StoryToken
import com.example.model.StudyTimerStatus
import com.example.model.TranslationDirection
import com.example.model.TranslationResult
import com.example.model.TranslationTokenAnalysis
import com.example.model.TranslationTone
import com.example.model.TranslationUiState
import com.example.model.UserProgressState
import com.example.model.VocabItem
import com.example.model.WritingCharacter
import com.example.model.WritingEvaluationUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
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
import java.util.concurrent.ConcurrentHashMap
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
    private val localHandwritingEvaluator = LocalHandwritingEvaluator(application.applicationContext)
    private val localDictionaryTranslator = LocalDictionaryTranslator(application.applicationContext)
    private val companionEngine = CompanionEngine(application.applicationContext)
    private val purchaseService = PurchaseService()

    private val translationCache = ConcurrentHashMap<String, TranslationResult>()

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
    private val _isSettingsOpen = MutableStateFlow(false)
    private val lastInteractionMs = AtomicLong(System.currentTimeMillis())
    private var lastPersistedSeconds: Int = -1
    private var lastPersistedDateKey: String = ""

    private val _timerStatus = MutableStateFlow(StudyTimerStatus.STANDBY)
    val timerStatus: StateFlow<StudyTimerStatus> = _timerStatus.asStateFlow()

    private val _streakCompletedBannerVisible = MutableStateFlow(false)
    val streakCompletedBannerVisible: StateFlow<Boolean> = _streakCompletedBannerVisible.asStateFlow()
    private var streakBannerDismissJob: Job? = null

    private val _storyRewardBannerVisible = MutableStateFlow(false)
    val storyRewardBannerVisible: StateFlow<Boolean> = _storyRewardBannerVisible.asStateFlow()
    private var storyRewardBannerDismissJob: Job? = null

    private val _openChatFromOverlayNonce = MutableStateFlow(0)
    val openChatFromOverlayNonce: StateFlow<Int> = _openChatFromOverlayNonce.asStateFlow()

    private val _returnedFromOverlayNonce = MutableStateFlow(0)
    val returnedFromOverlayNonce: StateFlow<Int> = _returnedFromOverlayNonce.asStateFlow()

    private val _companionLookAt = MutableStateFlow(0f to 0f)
    val companionLookAt: StateFlow<Pair<Float, Float>> = _companionLookAt.asStateFlow()
    private val lastLookAtUpdateMs = AtomicLong(0L)

    private val _isProcessingPurchase = MutableStateFlow(false)
    val isProcessingPurchase: StateFlow<Boolean> = _isProcessingPurchase.asStateFlow()

    private val _storeMessage = MutableStateFlow<String?>(null)
    val storeMessage: StateFlow<String?> = _storeMessage.asStateFlow()

    private val _companionEmotionOverride = MutableStateFlow<CompanionEmotion?>(null)
    val companionEmotion: StateFlow<CompanionEmotion> = combine(
        progressState,
        _companionEmotionOverride
    ) { state, override ->
        override ?: state.defaultEmotionForMood
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CompanionEmotion.NEUTRAL
    )

    private val _companionChatState = MutableStateFlow<CompanionChatUiState>(CompanionChatUiState.Idle)
    val companionChatState: StateFlow<CompanionChatUiState> = _companionChatState.asStateFlow()

    private val _selectedTab = MutableStateFlow(KotoBiTab.HOME)
    val selectedTab: StateFlow<KotoBiTab> = _selectedTab.asStateFlow()

    val speakingText: StateFlow<String?> = speechHelper.speakingText
    val isPlayingStory: StateFlow<Boolean> = speechHelper.isPlayingSequence
    val activeStorySentenceIndex: StateFlow<Int?> = speechHelper.activeSequenceIndex

    private val _writingEvaluationState =
        MutableStateFlow<WritingEvaluationUiState>(WritingEvaluationUiState.Idle)
    val writingEvaluationState: StateFlow<WritingEvaluationUiState> =
        _writingEvaluationState.asStateFlow()

    private val _translationState =
        MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val translationState: StateFlow<TranslationUiState> =
        _translationState.asStateFlow()

    private val _pendingOpenStoryId = MutableStateFlow<String?>(null)
    val pendingOpenStoryId: StateFlow<String?> = _pendingOpenStoryId.asStateFlow()

    init {
        ReadingContent.initialize(application.applicationContext)
        viewModelScope.launch(Dispatchers.IO) {
            OfflineDictionaryRepository.getIndex(application.applicationContext)
        }
        startStudyTimerLoop()
    }

    private fun isInActivePractice(
        tab: KotoBiTab = _selectedTab.value,
        storyOpen: Boolean = _isStoryOpen.value,
        settingsOpen: Boolean = _isSettingsOpen.value
    ): Boolean {
        if (settingsOpen) return false
        return when (tab) {
            KotoBiTab.VOCABULARY -> true
            KotoBiTab.WRITING -> true
            KotoBiTab.READING -> storyOpen
            KotoBiTab.HOME, KotoBiTab.TRANSLATOR, KotoBiTab.STORE -> false
        }
    }

    private fun startStudyTimerLoop() {
        viewModelScope.launch {
            if (repository.validateStreakOnOpen()) {
                _companionEmotionOverride.value = CompanionEmotion.POUT
            }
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
                    if (repository.validateStreakOnOpen()) {
                        _companionEmotionOverride.value = CompanionEmotion.POUT
                    } else {
                        _companionEmotionOverride.value = null
                    }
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
            _companionEmotionOverride.value = CompanionEmotion.HAPPY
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

    private fun triggerStoryRewardBanner() {
        _storyRewardBannerVisible.value = true
        storyRewardBannerDismissJob?.cancel()
        storyRewardBannerDismissJob = viewModelScope.launch {
            delay(5_000L)
            _storyRewardBannerVisible.value = false
        }
    }

    fun dismissStoryRewardBanner() {
        storyRewardBannerDismissJob?.cancel()
        _storyRewardBannerVisible.value = false
    }

    fun handleOverlayIntent(openChat: Boolean, returnedFromOverlay: Boolean) {
        if (openChat) {
            _openChatFromOverlayNonce.value = _openChatFromOverlayNonce.value + 1
        }
        if (returnedFromOverlay) {
            selectTab(KotoBiTab.HOME)
            _returnedFromOverlayNonce.value = _returnedFromOverlayNonce.value + 1
        }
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
                    val broken = repository.validateStreakOnOpen()
                    if (broken) {
                        _companionEmotionOverride.value = CompanionEmotion.POUT
                    }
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
            val awardedCoins = repository.markStoryRead(
                storyId = story.id,
                storyTitle = story.titleTr,
                readMinutes = story.readMinutes
            )
            if (awardedCoins) {
                _companionEmotionOverride.value = CompanionEmotion.HAPPY
                triggerStoryRewardBanner()
            }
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

    fun markCharacterPracticed(character: WritingCharacter) {
        viewModelScope.launch {
            repository.markCharacterPracticed(
                charId = character.id,
                character = character.character,
                meaningTr = character.meaningTr
            )
        }
    }

    /**
     * 100% offline local handwriting accuracy evaluation (0 API cost).
     */
    fun evaluateHandwriting(
        strokes: List<DrawnStroke>,
        canvasSize: IntSize,
        guideTextSizePx: Float,
        character: WritingCharacter
    ) {
        viewModelScope.launch {
            _writingEvaluationState.value = WritingEvaluationUiState.Loading
            try {
                val result = withContext(Dispatchers.Default) {
                    localHandwritingEvaluator.evaluate(
                        strokes = strokes,
                        canvasSize = canvasSize,
                        guideTextSizePx = guideTextSizePx,
                        target = character
                    )
                }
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
                Log.e(TAG, "Local handwriting evaluation failed", e)
                _writingEvaluationState.value = WritingEvaluationUiState.Error(
                    "Çizim kontrol edilemedi. Lütfen tekrar dene."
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

        val normalizedTone = if (direction == TranslationDirection.TR_TO_JA) tone.code else "any"
        val cacheKey = "${direction.code}|$normalizedTone|${cleaned.lowercase()}"

        // 1. Check in-memory and local history cache first
        val cachedResult = translationCache[cacheKey]
            ?: progressState.value.translationHistory.firstOrNull { item ->
                item.direction == direction &&
                    (direction == TranslationDirection.JA_TO_TR || item.tone == tone) &&
                    item.sourceText.trim().equals(cleaned, ignoreCase = true)
            }
        if (cachedResult != null) {
            translationCache[cacheKey] = cachedResult
            _translationState.value = TranslationUiState.Success(cachedResult)
            return
        }

        // 2. 100% offline local dictionary translation & grammar analysis
        viewModelScope.launch {
            _translationState.value = TranslationUiState.Loading
            try {
                val result = localDictionaryTranslator.translateAndAnalyze(
                    sourceText = cleaned,
                    direction = direction,
                    tone = tone
                )
                translationCache[cacheKey] = result
                repository.saveTranslationToHistory(result)
                _translationState.value = TranslationUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Local dictionary translation failed", e)
                _translationState.value = TranslationUiState.Error(
                    "Çeviri yapılamadı. Lütfen tekrar dene."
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

    fun setSettingsOpen(isOpen: Boolean) {
        val wasPracticing = isInActivePractice()
        _isSettingsOpen.value = isOpen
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

    fun updateCompanionLookAt(nx: Float, ny: Float) {
        val now = System.currentTimeMillis()
        if (now - lastLookAtUpdateMs.get() < 65L) return
        val clampedX = nx.coerceIn(-1f, 1f)
        val clampedY = ny.coerceIn(-1f, 1f)
        val (prevX, prevY) = _companionLookAt.value
        if (kotlin.math.abs(clampedX - prevX) < 0.03f && kotlin.math.abs(clampedY - prevY) < 0.03f) {
            return
        }
        lastLookAtUpdateMs.set(now)
        _companionLookAt.value = clampedX to clampedY
    }

    fun setShowFloatingCompanion(show: Boolean) {
        viewModelScope.launch {
            repository.setShowFloatingCompanion(show)
        }
    }

    fun setAutonomousRoamingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutonomousRoamingEnabled(enabled)
        }
    }

    fun setAndroidOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAndroidOverlayEnabled(enabled)
        }
    }

    fun getCompanionQuickReplies(mood: CompanionMood): List<CompanionQuickReply> =
        companionEngine.getQuickReplies(mood)

    fun getCompanionTimeGreeting(state: UserProgressState): CompanionReplyPayload =
        companionEngine.getTimeGreeting(state)

    fun getCompanionTapGreeting(state: UserProgressState): CompanionReplyPayload =
        companionEngine.getTapGreeting(state)

    private suspend fun postCostumeReaction(costumeId: String) {
        val currentState = progressState.value.copy(selectedCostumeId = costumeId)
        val payload = withContext(Dispatchers.Default) {
            companionEngine.getCostumeReaction(costumeId, currentState)
        }
        val now = System.currentTimeMillis()
        val msg = CompanionChatMessage(
            id = "costume_${costumeId}_$now",
            isUser = false,
            reply = payload.reply,
            japanesePhrase = payload.japanesePhrase,
            romaji = payload.romaji,
            turkishHint = payload.turkishHint,
            emotion = payload.emotion,
            timestampMillis = now
        )
        repository.appendCompanionMessages(listOf(msg))
        _companionEmotionOverride.value = payload.emotion
    }

    fun equipCostume(costumeId: String) {
        viewModelScope.launch {
            val previousId = progressState.value.selectedCostumeId
            repository.equipCostume(costumeId)
            if (costumeId != previousId) {
                postCostumeReaction(costumeId)
            }
        }
    }

    fun purchaseCostumeWithCoins(costume: CostumeItem) {
        val pricing = costume.pricing as? CostumePricing.SakuraCoins ?: return
        viewModelScope.launch {
            val currentCoins = progressState.value.sakuraCoins
            if (currentCoins < pricing.amount) {
                val missing = pricing.amount - currentCoins
                _storeMessage.value = "Yeterli Sakura Coin yok. $missing Coin daha gerekiyor."
                return@launch
            }
            val success = repository.purchaseCostumeWithCoins(costume.id, pricing.amount)
            if (success) {
                _storeMessage.value = "${costume.nameTr} açıldı ve giyildi!"
                postCostumeReaction(costume.id)
            } else {
                val missing = (pricing.amount - progressState.value.sakuraCoins).coerceAtLeast(1)
                _storeMessage.value = "Yeterli Sakura Coin yok. $missing Coin daha gerekiyor."
            }
        }
    }

    fun purchasePremiumCostume(costume: CostumeItem) {
        if (_isProcessingPurchase.value) return
        viewModelScope.launch {
            _isProcessingPurchase.value = true
            try {
                when (val result = purchaseService.completePremiumPurchase(costume)) {
                    is PurchaseResult.Success -> {
                        repository.unlockPremiumCostume(result.costumeId)
                        _storeMessage.value = "${costume.nameTr} açıldı ve giyildi!"
                        postCostumeReaction(result.costumeId)
                    }
                    is PurchaseResult.Error -> {
                        _storeMessage.value = result.messageTr
                    }
                }
            } finally {
                _isProcessingPurchase.value = false
            }
        }
    }

    fun clearStoreMessage() {
        _storeMessage.value = null
    }

    fun sendCompanionMessage(userText: String) {
        val cleaned = userText.trim()
        if (cleaned.isEmpty() || _companionChatState.value is CompanionChatUiState.Loading) return

        viewModelScope.launch {
            _companionChatState.value = CompanionChatUiState.Loading
            try {
                val now = System.currentTimeMillis()
                val userMsg = CompanionChatMessage(
                    id = "usr_${now}",
                    isUser = true,
                    reply = cleaned,
                    timestampMillis = now
                )
                val snapshot = progressState.value
                val payload = withContext(Dispatchers.Default) {
                    companionEngine.generateReply(
                        userMessage = cleaned,
                        state = snapshot
                    )
                }
                val botMsg = CompanionChatMessage(
                    id = "yuki_${now + 1}",
                    isUser = false,
                    reply = payload.reply,
                    japanesePhrase = payload.japanesePhrase,
                    romaji = payload.romaji,
                    turkishHint = payload.turkishHint,
                    emotion = payload.emotion,
                    timestampMillis = now + 1
                )
                repository.appendCompanionMessages(listOf(userMsg, botMsg))
                _companionEmotionOverride.value = payload.emotion
                _companionChatState.value = CompanionChatUiState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Offline companion reply failed", e)
                _companionChatState.value = CompanionChatUiState.Idle
            }
        }
    }

    fun clearCompanionChatError() {
        if (_companionChatState.value is CompanionChatUiState.Error) {
            _companionChatState.value = CompanionChatUiState.Idle
        }
    }

    fun clearCompanionChat() {
        viewModelScope.launch {
            repository.clearCompanionChatHistory()
            _companionEmotionOverride.value = null
            _companionChatState.value = CompanionChatUiState.Idle
        }
    }

    fun applyMoodDevPreset(preset: CompanionTestPreset) {
        viewModelScope.launch {
            repository.applyMoodDevPreset(preset)
            _companionChatState.value = CompanionChatUiState.Idle
            val (emotion, reply, jp, hint) = when (preset) {
                CompanionTestPreset.TRIP_BROKEN -> Quadruple(
                    CompanionEmotion.ANGRY,
                    "Humph! Serini kırdığını görmedim sanma… 3 gün üst üste hedefini tamamlayana kadar sana trip atıyorum, baka!",
                    "もう知らない！ちゃんと勉強してよ！",
                    "Artık umurumda değil! Doğru düzgün çalışsana! • Mou shiranai! Chanto benkyou shite yo!"
                )
                CompanionTestPreset.NORMAL_DAY_4 -> Quadruple(
                    CompanionEmotion.HAPPY,
                    "4 gündür harika bir ritim yakaladın! Bugün de birlikte sakin sakin çalışalım, yanındayım.",
                    "今日も一緒に楽しく勉強しようね！",
                    "Bugün de birlikte keyifle çalışalım! • Kyou mo issho ni tanoshiku benkyou shiyou ne!"
                )
                CompanionTestPreset.FLIRTY_DAY_14 -> Quadruple(
                    CompanionEmotion.BLUSH,
                    "14 gündür beni hiç yalnız bırakmadın… Bu kadar istikrarlı olman kalbimi hızlandırıyor, sugoi ne~",
                    "毎日一緒にいられて本当に嬉しいな…大好きだよ。",
                    "Her gün birlikte olabilmek beni çok mutlu ediyor… Seni çok seviyorum. • Mainichi issho ni irarete hontou ni ureshii na..."
                )
            }
            _companionEmotionOverride.value = emotion
            val reaction = CompanionChatMessage(
                id = "preset_${System.currentTimeMillis()}",
                isUser = false,
                reply = reply,
                japanesePhrase = jp,
                turkishHint = hint,
                emotion = emotion,
                timestampMillis = System.currentTimeMillis()
            )
            repository.appendCompanionMessages(listOf(reaction))
        }
    }

    fun continueLastActivity() {
        val target = progressState.value.lastActivityTab
        selectTab(if (target == KotoBiTab.HOME || target == KotoBiTab.STORE) KotoBiTab.VOCABULARY else target)
    }

    override fun onCleared() {
        super.onCleared()
        speechHelper.shutdown()
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
