package com.example.model

enum class JlptLevel(
    val code: String,
    val titleTr: String,
    val descriptionTr: String,
    val kanjiSymbol: String
) {
    N5(
        code = "N5",
        titleTr = "Başlangıç",
        descriptionTr = "Temel günlük ifadeler, Hiragana ve ilk Kanji karakterleri",
        kanjiSymbol = "初"
    ),
    N4(
        code = "N4",
        titleTr = "Temel",
        descriptionTr = "Günlük konuşmalar, kısa metinler ve temel dilbilgisi",
        kanjiSymbol = "歩"
    ),
    N3(
        code = "N3",
        titleTr = "Orta",
        descriptionTr = "Doğal günlük Japonca, kısa hikayeler ve deyimler",
        kanjiSymbol = "道"
    ),
    N2(
        code = "N2",
        titleTr = "Orta-İleri",
        descriptionTr = "Akıcı okuma, haber dili ve zengin ifade kalıpları",
        kanjiSymbol = "雅"
    ),
    N1(
        code = "N1",
        titleTr = "İleri",
        descriptionTr = "Edebi metinler, nüanslı ifadeler ve ileri seviye Japonca",
        kanjiSymbol = "極"
    );

    companion object {
        fun fromCode(code: String?): JlptLevel =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: N5
    }
}

enum class VocabCategory(
    val code: String,
    val labelTr: String
) {
    DAILY_LIFE("daily_life", "Günlük Hayat"),
    VERBS("verbs", "Fiiller"),
    ADJECTIVES("adjectives", "Sıfatlar"),
    BUSINESS_ACADEMIC("business_academic", "İş/Akademik");

    companion object {
        fun fromCode(code: String?): VocabCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DAILY_LIFE
    }
}

enum class VocabStudyMode {
    FLASHCARDS,
    QUIZ
}

enum class SrsRating {
    AGAIN,
    HARD,
    GOOD
}

enum class SrsStatus(val code: String, val labelTr: String) {
    NEW("new", "Yeni"),
    AGAIN("again", "Tekrar"),
    HARD("hard", "Zor"),
    MASTERED("mastered", "Biliyorum");

    companion object {
        fun fromCode(code: String?): SrsStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: NEW
    }
}

data class SrsCardRecord(
    val wordId: String,
    val status: SrsStatus = SrsStatus.NEW,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val nextReviewEpochDay: Long = 0L
)

enum class KotoBiTab(val route: String) {
    HOME("home"),
    VOCABULARY("vocabulary"),
    WRITING("writing"),
    READING("reading"),
    TRANSLATOR("translator");

    companion object {
        fun fromRoute(route: String?): KotoBiTab =
            entries.firstOrNull { it.route == route } ?: HOME
    }
}

data class VocabItem(
    val id: String,
    val level: JlptLevel,
    val category: VocabCategory,
    val kanji: String,
    val reading: String,
    val romaji: String,
    val meaningTr: String,
    val partOfSpeechTr: String,
    val exampleJp: String,
    val exampleReading: String,
    val exampleTr: String,
    val themeTag: String? = null,
    val isAiGenerated: Boolean = false
) {
    val isPersonalSaved: Boolean
        get() = !isAiGenerated && (
            id.startsWith("story_word_") ||
                id.startsWith("tr_word_") ||
                themeTag == "Hikayeden" ||
                themeTag == "Çeviriden"
            )
}

enum class WritingMode(val labelTr: String) {
    HIRAGANA("Hiragana"),
    KATAKANA("Katakana"),
    KANJI("Kanji")
}

enum class InkColorOption(val labelTr: String) {
    BLACK("Siyah"),
    DARK_BROWN("Koyu Kahve")
}

enum class BrushSizeOption(val labelTr: String, val strokeWidthPx: Float) {
    FINE("İnce", 10f),
    MEDIUM("Orta", 18f),
    BOLD("Kalın", 28f)
}

data class WritingCharacter(
    val id: String,
    val character: String,
    val mode: WritingMode,
    val reading: String,
    val romaji: String,
    val meaningTr: String,
    val onyomi: String,
    val kunyomi: String,
    val strokes: Int,
    val level: JlptLevel? = null
)

data class WritingEvaluationResult(
    val score: Int,
    val balanceComment: String,
    val strokeTips: List<String>,
    val encouragement: String
)

sealed interface WritingEvaluationUiState {
    data object Idle : WritingEvaluationUiState
    data object Loading : WritingEvaluationUiState
    data class Success(val result: WritingEvaluationResult) : WritingEvaluationUiState
    data class Error(val message: String) : WritingEvaluationUiState
}

data class StoryToken(
    val surface: String,
    val reading: String,
    val romaji: String,
    val meaningTr: String,
    val grammarRoleTr: String,
    val isPunctuation: Boolean = false
)

data class StorySentence(
    val japanese: String,
    val reading: String,
    val turkish: String,
    val tokens: List<StoryToken>
)

data class StoryQuizQuestion(
    val questionTr: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationTr: String
)

enum class StoryLengthOption(val code: String, val labelTr: String, val sentenceCount: Int) {
    SHORT("short", "Kısa (3 cümle)", 3),
    MEDIUM("medium", "Orta (5 cümle)", 5),
    LONG("long", "Uzun (7 cümle)", 7)
}

data class ReadingStory(
    val id: String,
    val level: JlptLevel,
    val titleJp: String,
    val titleTr: String,
    val summaryTr: String,
    val readMinutes: Int,
    val sentences: List<StorySentence>,
    val quiz: List<StoryQuizQuestion>,
    val topicTag: String? = null,
    val isAiGenerated: Boolean = false
)

sealed interface StoryGenerationUiState {
    data object Idle : StoryGenerationUiState
    data object Loading : StoryGenerationUiState
    data class Success(val story: ReadingStory) : StoryGenerationUiState
    data class Error(val message: String) : StoryGenerationUiState
}

enum class TranslationDirection(val code: String, val labelTr: String) {
    TR_TO_JA("tr_ja", "Türkçe → Japonca"),
    JA_TO_TR("ja_tr", "Japonca → Türkçe");

    companion object {
        fun fromCode(code: String?): TranslationDirection =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: TR_TO_JA
    }
}

enum class TranslationTone(
    val code: String,
    val labelTr: String,
    val jpTag: String,
    val descriptionTr: String
) {
    CASUAL(
        code = "casual",
        labelTr = "Günlük",
        jpTag = "タメ口",
        descriptionTr = "Arkadaşlar ve yakın çevre için samimi Japonca"
    ),
    POLITE(
        code = "polite",
        labelTr = "Kibar",
        jpTag = "です/ます",
        descriptionTr = "Günlük hayatta nazik ve standart kullanım"
    ),
    FORMAL(
        code = "formal",
        labelTr = "Resmi / İş",
        jpTag = "敬語",
        descriptionTr = "İş ortamı ve resmi görüşmeler için saygılı dil"
    );

    companion object {
        fun fromCode(code: String?): TranslationTone =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: POLITE
    }
}

enum class GrammarTagType(val code: String, val labelTr: String) {
    PARTICLE("particle", "Edat"),
    NOUN("noun", "İsim"),
    VERB("verb", "Fiil"),
    ADJECTIVE("adjective", "Sıfat"),
    ADVERB("adverb", "Zarf"),
    AUXILIARY("auxiliary", "Ek / Yardımcı"),
    CONJUNCTION("conjunction", "Bağlaç"),
    EXPRESSION("expression", "İfade"),
    PUNCTUATION("punctuation", "Noktalama");

    companion object {
        fun fromCode(code: String?): GrammarTagType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EXPRESSION
    }
}

data class TranslationTokenAnalysis(
    val surface: String,
    val reading: String,
    val romaji: String,
    val meaningTr: String,
    val grammarRoleTr: String,
    val tagType: GrammarTagType = GrammarTagType.EXPRESSION,
    val isPunctuation: Boolean = false
)

data class AlternativeExpression(
    val japanese: String,
    val reading: String,
    val romaji: String,
    val nuanceTr: String
)

data class TranslationResult(
    val id: String,
    val direction: TranslationDirection,
    val tone: TranslationTone,
    val sourceText: String,
    val translatedText: String,
    val japaneseText: String,
    val japaneseReading: String,
    val japaneseRomaji: String,
    val turkishText: String,
    val breakdown: List<TranslationTokenAnalysis>,
    val alternatives: List<AlternativeExpression>,
    val timestampMillis: Long
)

sealed interface TranslationUiState {
    data object Idle : TranslationUiState
    data object Loading : TranslationUiState
    data class Success(val result: TranslationResult) : TranslationUiState
    data class Error(val message: String) : TranslationUiState
}

data class PhraseEntry(
    val id: String,
    val japanese: String,
    val reading: String,
    val romaji: String,
    val turkish: String,
    val categoryTr: String
)

sealed interface PackGenerationUiState {
    data object Idle : PackGenerationUiState
    data object Loading : PackGenerationUiState
    data class Success(val count: Int, val theme: String, val level: JlptLevel) : PackGenerationUiState
    data class Error(val message: String) : PackGenerationUiState
}

enum class StudyTimerStatus {
    STANDBY,
    ACTIVE,
    PAUSED_IDLE,
    PAUSED_BACKGROUND
}

fun formatDurationMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}

data class UserProgressState(
    val selectedLevel: JlptLevel = JlptLevel.N5,
    val dailyGoalMinutes: Int = 15,
    val todayStudiedSeconds: Int = 0,
    val todayDateKey: String = "",
    val streakDays: Int = 0,
    val lastCompletedDate: String = "",
    val learnedWordIds: Set<String> = emptySet(),
    val readStoryIds: Set<String> = emptySet(),
    val practicedCharacterIds: Set<String> = emptySet(),
    val srsRecords: Map<String, SrsCardRecord> = emptyMap(),
    val customWords: List<VocabItem> = emptyList(),
    val customStories: List<ReadingStory> = emptyList(),
    val translationHistory: List<TranslationResult> = emptyList(),
    val lastReadStoryId: String = "",
    val lastActivityTab: KotoBiTab = KotoBiTab.VOCABULARY,
    val lastActivityTitle: String = "",
    val lastActivitySubtitle: String = "",
    val isLoaded: Boolean = false
) {
    val dailyGoalSeconds: Int
        get() = (dailyGoalMinutes.coerceAtLeast(1)) * 60

    val todayStudiedMinutes: Int
        get() = todayStudiedSeconds / 60

    val dailyGoalFraction: Float
        get() = if (dailyGoalSeconds <= 0) 0f
        else (todayStudiedSeconds.toFloat() / dailyGoalSeconds.toFloat()).coerceIn(0f, 1f)

    val dailyGoalPercent: Int
        get() = (dailyGoalFraction * 100).toInt()

    val remainingSeconds: Int
        get() = (dailyGoalSeconds - todayStudiedSeconds).coerceAtLeast(0)

    val remainingMinutes: Int
        get() = (remainingSeconds + 59) / 60

    val isTodayGoalReached: Boolean
        get() = todayStudiedSeconds >= dailyGoalSeconds

    val isTodayStreakCompleted: Boolean
        get() = lastCompletedDate.isNotBlank() &&
            todayDateKey.isNotBlank() &&
            lastCompletedDate == todayDateKey

    val formattedStudiedTime: String
        get() = formatDurationMmSs(todayStudiedSeconds)

    val formattedGoalTime: String
        get() = formatDurationMmSs(dailyGoalSeconds)
}
