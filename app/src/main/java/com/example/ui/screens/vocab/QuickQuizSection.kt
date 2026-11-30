package com.example.ui.screens.vocab

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.R
import com.example.model.VocabItem
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.WashiCard
import com.example.ui.theme.JapaneseTextStyles
import com.example.ui.theme.NotoSansJpFontFamily

private data class QuizQuestion(
    val target: VocabItem,
    val options: List<VocabItem>
)

@Composable
fun QuickQuizSection(
    filteredWords: List<VocabItem>,
    fallbackPool: List<VocabItem>,
    speakingText: String?,
    quizResetKey: String,
    onCorrectAnswer: (VocabItem) -> Unit,
    onSpeakJapanese: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isJaToTr by remember { mutableStateOf(true) }
    var questions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var selectedOptionId by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    var quizFinished by remember { mutableStateOf(false) }

    fun startNewQuiz() {
        val distractorSource = (filteredWords + fallbackPool).distinctBy { it.id }
        if (filteredWords.isEmpty() || distractorSource.size < 4) {
            questions = emptyList()
            return
        }
        val selectedTargets = filteredWords.shuffled().take(10)
        questions = selectedTargets.map { target ->
            val distractors = distractorSource
                .filter { it.id != target.id && it.meaningTr != target.meaningTr }
                .shuffled()
                .take(3)
            QuizQuestion(
                target = target,
                options = (distractors + target).shuffled()
            )
        }
        currentIndex = 0
        selectedOptionId = null
        correctCount = 0
        quizFinished = false
    }

    LaunchedEffect(quizResetKey, filteredWords.size, isJaToTr) {
        startNewQuiz()
    }

    if (questions.isEmpty()) {
        WashiCard(modifier = modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.vocab_quiz_not_enough),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp)
            )
        }
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Direction toggle & live score
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { isJaToTr = !isJaToTr },
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("quiz_direction_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SwapHoriz,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (isJaToTr) {
                            stringResource(R.string.vocab_quiz_dir_ja_tr)
                        } else {
                            stringResource(R.string.vocab_quiz_dir_tr_ja)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            KotoBiPillBadge(
                text = stringResource(R.string.vocab_quiz_score_format, correctCount),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.secondary
            )
        }

        if (quizFinished) {
            val accuracy = if (questions.isEmpty()) 0 else (correctCount * 100) / questions.size
            WashiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_result_card"),
                contentPadding = PaddingValues(28.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "%$accuracy",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = stringResource(R.string.vocab_quiz_result_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.vocab_quiz_result_score,
                            correctCount,
                            questions.size
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { startNewQuiz() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("quiz_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.vocab_quiz_restart),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            return@Column
        }

        val currentQuestion = questions.getOrNull(currentIndex) ?: return@Column
        val target = currentQuestion.target
        val isAnswered = selectedOptionId != null
        val isCorrect = selectedOptionId == target.id

        // Question Prompt Card
        WashiCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quiz_question_card"),
            contentPadding = PaddingValues(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        R.string.vocab_quiz_question_format,
                        currentIndex + 1,
                        questions.size
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                KotoBiPillBadge(
                    text = target.category.labelTr,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (isJaToTr) {
                    stringResource(R.string.vocab_quiz_prompt_ja_tr)
                } else {
                    stringResource(R.string.vocab_quiz_prompt_tr_ja)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isJaToTr) {
                    if (target.reading != target.kanji) {
                        Text(
                            text = target.reading,
                            style = JapaneseTextStyles.Furigana,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = target.kanji,
                        fontFamily = NotoSansJpFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 38.sp,
                        lineHeight = 46.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    SpeakPillButton(
                        label = stringResource(R.string.vocab_listen_word),
                        contentDescription = stringResource(R.string.vocab_speak_word_cd),
                        isSpeaking = speakingText == target.kanji,
                        onClick = { onSpeakJapanese(target.kanji) },
                        modifier = Modifier.testTag("quiz_speak_prompt_button")
                    )
                } else {
                    Text(
                        text = target.meaningTr,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = target.partOfSpeechTr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 4 Answer Options
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            currentQuestion.options.forEachIndexed { idx, option ->
                val isThisSelected = selectedOptionId == option.id
                val isThisCorrect = option.id == target.id

                val (bgColor, borderColor, textColor) = when {
                    !isAnswered -> Triple(
                        MaterialTheme.colorScheme.surfaceContainerLowest,
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.colorScheme.onSurface
                    )
                    isThisCorrect -> Triple(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.secondary,
                        MaterialTheme.colorScheme.secondary
                    )
                    isThisSelected -> Triple(
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.error,
                        MaterialTheme.colorScheme.error
                    )
                    else -> Triple(
                        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    onClick = {
                        if (!isAnswered) {
                            selectedOptionId = option.id
                            if (option.id == target.id) {
                                correctCount++
                                onCorrectAnswer(target)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("quiz_option_$idx"),
                    shape = RoundedCornerShape(16.dp),
                    color = bgColor,
                    border = BorderStroke(if (isAnswered && (isThisCorrect || isThisSelected)) 1.5.dp else 1.dp, borderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            if (isJaToTr) {
                                Text(
                                    text = option.meaningTr,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = textColor
                                )
                            } else {
                                Text(
                                    text = option.kanji,
                                    style = JapaneseTextStyles.CardWord,
                                    color = textColor
                                )
                                Text(
                                    text = "${option.reading} • ${option.romaji}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor.copy(alpha = 0.8f)
                                )
                            }
                        }

                        if (isAnswered && isThisCorrect) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        } else if (isAnswered && isThisSelected) {
                            Icon(
                                imageVector = Icons.Filled.Cancel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Feedback + Next Button
        AnimatedVisibility(visible = isAnswered) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                WashiCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = if (isCorrect) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    },
                    borderColor = if (isCorrect) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                    },
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isCorrect) {
                                    stringResource(R.string.vocab_quiz_correct)
                                } else {
                                    stringResource(
                                        R.string.vocab_quiz_wrong,
                                        "${target.kanji} (${target.meaningTr})"
                                    )
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isCorrect) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.error
                                }
                            )
                            Text(
                                text = "${target.reading} • ${target.romaji}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        SpeakPillButton(
                            label = stringResource(R.string.vocab_listen_word),
                            contentDescription = stringResource(R.string.vocab_speak_word_cd),
                            isSpeaking = speakingText == target.kanji,
                            onClick = { onSpeakJapanese(target.kanji) },
                            compact = true
                        )
                    }

                    if (target.exampleJp.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = target.exampleJp,
                                    style = JapaneseTextStyles.Furigana,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = target.exampleTr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            SpeakPillButton(
                                label = stringResource(R.string.vocab_listen_sentence),
                                contentDescription = stringResource(R.string.vocab_speak_sentence_cd),
                                isSpeaking = speakingText == target.exampleJp,
                                onClick = { onSpeakJapanese(target.exampleJp) },
                                compact = true
                            )
                        }
                    }
                }

                val isLast = currentIndex >= questions.lastIndex
                Button(
                    onClick = {
                        if (isLast) {
                            quizFinished = true
                        } else {
                            currentIndex++
                            selectedOptionId = null
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("quiz_next_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (isLast) {
                            stringResource(R.string.vocab_quiz_finish)
                        } else {
                            stringResource(R.string.vocab_quiz_next)
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
