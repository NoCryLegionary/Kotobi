package com.example.ui.screens.reading

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.JlptLevel
import com.example.model.ReadingStory
import com.example.model.StoryQuizQuestion
import com.example.model.StorySentence
import com.example.model.StoryToken
import com.example.model.StudyTimerStatus
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.LiveStudyTimerBadge
import com.example.ui.components.WashiCard
import com.example.ui.theme.JapaneseTextStyles
import com.example.ui.theme.NotoSansJpFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryReaderView(
    story: ReadingStory,
    formattedStudiedTime: String,
    timerStatus: StudyTimerStatus,
    isRead: Boolean,
    savedWordSurfaces: Set<String>,
    speakingText: String?,
    isPlayingStory: Boolean,
    activeStorySentenceIndex: Int?,
    onBack: () -> Unit,
    onMarkRead: () -> Unit,
    onAddWordFromStory: (StoryToken, JlptLevel, StorySentence) -> Unit,
    onSpeakJapanese: (String, Float) -> Unit,
    onPlayStoryAudio: (List<String>, Float) -> Unit,
    onStopAudio: () -> Unit
) {
    var showFurigana by remember(story.id) { mutableStateOf(true) }
    var showTurkish by remember(story.id) { mutableStateOf(true) }
    var isSideBySide by remember(story.id) { mutableStateOf(false) }
    var fontScale by remember(story.id) { mutableFloatStateOf(1.0f) }
    var speechRate by remember(story.id) { mutableFloatStateOf(1.0f) }

    var selectedTokenContext by remember(story.id) {
        mutableStateOf<Pair<StoryToken, StorySentence>?>(null)
    }

    val quizAnswers = remember(story.id) { mutableStateMapOf<Int, Int>() }
    val correctQuizCount = story.quiz.indices.count { idx ->
        quizAnswers[idx] == story.quiz[idx].correctIndex
    }

    BackHandler {
        onStopAudio()
        onBack()
    }

    DisposableEffect(story.id) {
        onDispose { onStopAudio() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("story_reader_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top navigation & story badges
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        onStopAudio()
                        onBack()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reading_back_button"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.reading_back_to_list),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.reading_back_to_list),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveStudyTimerBadge(
                        formattedTime = formattedStudiedTime,
                        timerStatus = timerStatus
                    )
                    KotoBiPillBadge(
                        text = "JLPT ${story.level.code}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                    if (isRead) {
                        KotoBiPillBadge(
                            text = stringResource(R.string.reading_read_badge),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.secondary,
                            icon = Icons.Filled.CheckCircle
                        )
                    }
                }
            }
        }

        // Story Title Header Card
        item {
            WashiCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                if (story.isAiGenerated) {
                    KotoBiPillBadge(
                        text = stringResource(
                            R.string.vocab_ai_badge,
                            story.topicTag ?: "Gemini"
                        ),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        icon = Icons.Filled.AutoAwesome
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Text(
                    text = story.titleJp,
                    style = JapaneseTextStyles.CardWord,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = story.titleTr,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = story.summaryTr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.reading_minutes_format, story.readMinutes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Quiz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.reading_questions_badge, story.quiz.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Reader Settings & Audio Control Bar
        item {
            ReaderControlBar(
                showFurigana = showFurigana,
                showTurkish = showTurkish,
                isSideBySide = isSideBySide,
                fontScale = fontScale,
                speechRate = speechRate,
                isPlayingStory = isPlayingStory,
                onToggleFurigana = { showFurigana = !showFurigana },
                onToggleTurkish = { showTurkish = !showTurkish },
                onToggleLayout = { isSideBySide = !isSideBySide },
                onDecreaseFont = { fontScale = (fontScale - 0.1f).coerceAtLeast(0.85f) },
                onIncreaseFont = { fontScale = (fontScale + 0.1f).coerceAtMost(1.35f) },
                onToggleSpeed = {
                    val newRate = if (speechRate < 0.9f) 1.0f else 0.75f
                    speechRate = newRate
                    if (isPlayingStory) {
                        onPlayStoryAudio(story.sentences.map { it.japanese }, newRate)
                    }
                },
                onTogglePlayStory = {
                    if (isPlayingStory) {
                        onStopAudio()
                    } else {
                        onPlayStoryAudio(story.sentences.map { it.japanese }, speechRate)
                    }
                }
            )
        }

        // Interactive Hint Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.reading_tap_word_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Interactive Sentences
        itemsIndexed(
            items = story.sentences,
            key = { index, _ -> "${story.id}_sentence_$index" }
        ) { index, sentence ->
            val isHighlighted =
                (isPlayingStory && activeStorySentenceIndex == index) ||
                    speakingText == sentence.japanese

            InteractiveSentenceCard(
                index = index,
                sentence = sentence,
                showFurigana = showFurigana,
                showTurkish = showTurkish,
                isSideBySide = isSideBySide,
                fontScale = fontScale,
                isActiveAudio = isHighlighted,
                selectedTokenSurface = selectedTokenContext?.first?.surface,
                onTokenClick = { token ->
                    selectedTokenContext = token to sentence
                },
                onSpeakSentence = {
                    onSpeakJapanese(sentence.japanese, speechRate)
                }
            )
        }

        // End-of-Story Comprehension Quiz
        if (story.quiz.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.reading_quiz_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.reading_quiz_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    KotoBiPillBadge(
                        text = stringResource(
                            R.string.reading_quiz_score_format,
                            correctQuizCount,
                            story.quiz.size
                        ),
                        containerColor = if (quizAnswers.size == story.quiz.size && correctQuizCount == story.quiz.size) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (quizAnswers.size == story.quiz.size && correctQuizCount == story.quiz.size) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            itemsIndexed(
                items = story.quiz,
                key = { idx, _ -> "${story.id}_quiz_$idx" }
            ) { qIndex, question ->
                StoryQuizQuestionCard(
                    questionNumber = qIndex + 1,
                    question = question,
                    selectedOptionIndex = quizAnswers[qIndex],
                    onSelectOption = { optIndex ->
                        if (!quizAnswers.containsKey(qIndex)) {
                            quizAnswers[qIndex] = optIndex
                        }
                    }
                )
            }
        }

        // Story Completion Action Button
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onMarkRead,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("story_complete_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRead) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRead) {
                        stringResource(R.string.reading_already_complete)
                    } else {
                        stringResource(R.string.reading_mark_complete)
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Word Popover Dialog when a token is tapped
    val activeSelection = selectedTokenContext
    if (activeSelection != null) {
        val (token, sentence) = activeSelection
        val isSaved = savedWordSurfaces.contains(token.surface)
        WordPopoverDialog(
            token = token,
            isSaved = isSaved,
            isSpeaking = speakingText == token.surface,
            onDismiss = { selectedTokenContext = null },
            onSpeak = { onSpeakJapanese(token.surface, speechRate) },
            onSaveWord = {
                onAddWordFromStory(token, story.level, sentence)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReaderControlBar(
    showFurigana: Boolean,
    showTurkish: Boolean,
    isSideBySide: Boolean,
    fontScale: Float,
    speechRate: Float,
    isPlayingStory: Boolean,
    onToggleFurigana: () -> Unit,
    onToggleTurkish: () -> Unit,
    onToggleLayout: () -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onToggleSpeed: () -> Unit,
    onTogglePlayStory: () -> Unit
) {
    WashiCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(14.dp)
    ) {
        // Row 1: Display Toggles
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReaderToggleChip(
                label = stringResource(R.string.reading_toggle_furigana),
                selected = showFurigana,
                icon = if (showFurigana) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                testTag = "reading_toggle_furigana",
                onClick = onToggleFurigana
            )

            ReaderToggleChip(
                label = stringResource(R.string.reading_toggle_translation),
                selected = showTurkish,
                icon = Icons.Outlined.Translate,
                testTag = "reading_toggle_translation",
                onClick = onToggleTurkish
            )

            if (showTurkish) {
                ReaderToggleChip(
                    label = if (isSideBySide) {
                        stringResource(R.string.reading_layout_side_by_side)
                    } else {
                        stringResource(R.string.reading_layout_stacked)
                    },
                    selected = isSideBySide,
                    icon = if (isSideBySide) Icons.Outlined.ViewColumn else Icons.Outlined.ViewStream,
                    testTag = "reading_toggle_layout",
                    onClick = onToggleLayout
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // Row 2: Audio Controls & Font Scale (wraps cleanly on compact mobile widths)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Audio Play/Stop + Speed
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onTogglePlayStory,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reading_play_story_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlayingStory) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isPlayingStory) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlayingStory) {
                            stringResource(R.string.reading_stop_story)
                        } else {
                            stringResource(R.string.reading_play_story)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Surface(
                    onClick = onToggleSpeed,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reading_speed_toggle"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (speechRate < 0.9f) "0.75x" else "1x",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Font Size A- / A+
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDecreaseFont,
                        enabled = fontScale > 0.86f,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("reading_font_decrease")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Remove,
                            contentDescription = stringResource(R.string.reading_font_smaller_cd),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "${(fontScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onIncreaseFont,
                        enabled = fontScale < 1.34f,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("reading_font_increase")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.reading_font_larger_cd),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderToggleChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveSentenceCard(
    index: Int,
    sentence: StorySentence,
    showFurigana: Boolean,
    showTurkish: Boolean,
    isSideBySide: Boolean,
    fontScale: Float,
    isActiveAudio: Boolean,
    selectedTokenSurface: String?,
    onTokenClick: (StoryToken) -> Unit,
    onSpeakSentence: () -> Unit
) {
    WashiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("story_sentence_card_$index"),
        containerColor = if (isActiveAudio) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        borderColor = if (isActiveAudio) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        contentPadding = PaddingValues(16.dp)
    ) {
        // Sentence number + listen icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isActiveAudio) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Text(
                    text = "${index + 1}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isActiveAudio) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }

            IconButton(
                onClick = onSpeakSentence,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("story_sentence_speak_$index")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = stringResource(R.string.vocab_speak_sentence_cd),
                    tint = if (isActiveAudio) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (showTurkish && isSideBySide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                TokenizedJapaneseFlow(
                    tokens = sentence.tokens,
                    showFurigana = showFurigana,
                    fontScale = fontScale,
                    selectedTokenSurface = selectedTokenSurface,
                    onTokenClick = onTokenClick,
                    modifier = Modifier.weight(1.15f)
                )
                VerticalDivider(
                    modifier = Modifier.fillMaxHeight(),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Text(
                    text = sentence.turkish,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = (14f * fontScale).sp,
                        lineHeight = (22f * fontScale).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.85f)
                )
            }
        } else {
            TokenizedJapaneseFlow(
                tokens = sentence.tokens,
                showFurigana = showFurigana,
                fontScale = fontScale,
                selectedTokenSurface = selectedTokenSurface,
                onTokenClick = onTokenClick,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = showTurkish,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = sentence.turkish,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = (14f * fontScale).sp,
                            lineHeight = (22f * fontScale).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TokenizedJapaneseFlow(
    tokens: List<StoryToken>,
    showFurigana: Boolean,
    fontScale: Float,
    selectedTokenSurface: String?,
    onTokenClick: (StoryToken) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tokens.forEach { token ->
            if (token.isPunctuation) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.padding(top = if (showFurigana) (13f * fontScale).dp else 0.dp)
                ) {
                    Text(
                        text = token.surface,
                        fontFamily = NotoSansJpFontFamily,
                        fontSize = (19f * fontScale).sp,
                        lineHeight = (26f * fontScale).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                val hasRuby = showFurigana &&
                    token.reading.isNotBlank() &&
                    token.reading != token.surface
                val isSelected = selectedTokenSurface == token.surface

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onTokenClick(token) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (showFurigana) {
                            Text(
                                text = if (hasRuby) token.reading else " ",
                                fontFamily = NotoSansJpFontFamily,
                                fontSize = (10.5f * fontScale).sp,
                                lineHeight = (13f * fontScale).sp,
                                color = if (hasRuby) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f)
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = token.surface,
                            fontFamily = NotoSansJpFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = (19f * fontScale).sp,
                            lineHeight = (25f * fontScale).sp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WordPopoverDialog(
    token: StoryToken,
    isSaved: Boolean,
    isSpeaking: Boolean,
    onDismiss: () -> Unit,
    onSpeak: () -> Unit,
    onSaveWord: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("story_word_popover"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Grammar badge + Close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KotoBiPillBadge(
                        text = "${stringResource(R.string.reading_popover_grammar)}: ${token.grammarRoleTr}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("word_popover_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.vocab_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Word Display
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (token.reading.isNotBlank() && token.reading != token.surface) {
                        Text(
                            text = token.reading,
                            style = JapaneseTextStyles.Furigana,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = token.surface,
                        style = JapaneseTextStyles.HeroWord,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (token.romaji.isNotBlank()) {
                        Text(
                            text = token.romaji,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Turkish Meaning
                Text(
                    text = token.meaningTr,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Action Buttons: Listen & Add to Vocabulary
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onSpeak,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("word_popover_speak"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSpeaking) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSpeaking) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = stringResource(R.string.vocab_speak_word_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.vocab_listen_word),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Button(
                        onClick = { if (!isSaved) onSaveWord() },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("word_popover_add_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSaved) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSaved) {
                                stringResource(R.string.reading_popover_word_saved)
                            } else {
                                stringResource(R.string.reading_popover_add_word)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryQuizQuestionCard(
    questionNumber: Int,
    question: StoryQuizQuestion,
    selectedOptionIndex: Int?,
    onSelectOption: (Int) -> Unit
) {
    val isAnswered = selectedOptionIndex != null
    val optionLetters = listOf("A", "B", "C", "D")

    WashiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("story_quiz_card_$questionNumber"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = "Soru $questionNumber",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = question.questionTr,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.options.forEachIndexed { optIndex, optionText ->
                val isSelected = selectedOptionIndex == optIndex
                val isCorrect = optIndex == question.correctIndex

                val containerColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    isCorrect -> MaterialTheme.colorScheme.secondaryContainer
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                }

                val borderColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.outlineVariant
                    isCorrect -> MaterialTheme.colorScheme.secondary
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                val textColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.onSurface
                    isCorrect -> MaterialTheme.colorScheme.onSecondaryContainer
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }

                Surface(
                    onClick = { onSelectOption(optIndex) },
                    enabled = !isAnswered,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("story_quiz_${questionNumber}_option_$optIndex"),
                    shape = RoundedCornerShape(14.dp),
                    color = containerColor,
                    border = BorderStroke(1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isAnswered && isCorrect -> MaterialTheme.colorScheme.secondary
                                        isAnswered && isSelected && !isCorrect -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isAnswered && isCorrect) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text(
                                    text = optionLetters.getOrElse(optIndex) { "${optIndex + 1}" },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isAnswered && isSelected && !isCorrect) {
                                        MaterialTheme.colorScheme.onError
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }

                        Text(
                            text = optionText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor,
                            modifier = Modifier.weight(1f)
                        )

                        if (isAnswered && isCorrect) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        } else if (isAnswered && isSelected && !isCorrect) {
                            Icon(
                                imageVector = Icons.Outlined.Cancel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isAnswered && question.explanationTr.isNotBlank(),
            enter = fadeIn() + expandVertically()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            ) {
                Text(
                    text = question.explanationTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
