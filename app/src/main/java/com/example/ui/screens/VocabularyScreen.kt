package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KotoBiContent
import com.example.model.JlptLevel
import com.example.model.PackGenerationUiState
import com.example.model.SrsRating
import com.example.model.StudyTimerStatus
import com.example.model.UserProgressState
import com.example.model.VocabCategory
import com.example.model.VocabItem
import com.example.model.VocabStudyMode
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.LiveStudyTimerBadge
import com.example.ui.components.WashiCard
import com.example.ui.components.WashiPageHeader
import com.example.ui.screens.vocab.FlashcardDeckSection
import com.example.ui.screens.vocab.GeneratePackDialog
import com.example.ui.screens.vocab.QuickQuizSection

private sealed interface VocabFilterMode {
    data object All : VocabFilterMode
    data object Saved : VocabFilterMode
    data class ByCategory(val category: VocabCategory) : VocabFilterMode
}

@Composable
fun VocabularyScreen(
    state: UserProgressState,
    timerStatus: StudyTimerStatus,
    speakingText: String?,
    packGenerationState: PackGenerationUiState,
    onSelectLevel: (JlptLevel) -> Unit,
    onReviewWord: (VocabItem, SrsRating) -> Unit,
    onQuizCorrect: (VocabItem) -> Unit,
    onSpeakJapanese: (String) -> Unit,
    onGeneratePack: (JlptLevel, String, VocabCategory?) -> Unit,
    onClearGenerationState: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filterMode by remember { mutableStateOf<VocabFilterMode>(VocabFilterMode.All) }
    var studyMode by remember { mutableStateOf(VocabStudyMode.FLASHCARDS) }
    var showGenerateDialog by remember { mutableStateOf(false) }

    val selectedCategory = (filterMode as? VocabFilterMode.ByCategory)?.category
    val isSavedFilter = filterMode is VocabFilterMode.Saved

    LaunchedEffect(packGenerationState) {
        if (packGenerationState is PackGenerationUiState.Success) {
            showGenerateDialog = false
            if (filterMode is VocabFilterMode.Saved) {
                filterMode = VocabFilterMode.All
            } else if (selectedCategory != null) {
                val matching = KotoBiContent.vocabularyFor(
                    level = state.selectedLevel,
                    customWords = state.customWords,
                    category = selectedCategory
                ).any { it.isAiGenerated && it.themeTag == packGenerationState.theme }
                if (!matching) {
                    filterMode = VocabFilterMode.All
                }
            }
        }
    }

    val personalSavedWords = remember(state.customWords) {
        state.customWords.filter { it.isPersonalSaved }
    }

    val levelWords = remember(state.selectedLevel, state.customWords) {
        KotoBiContent.vocabularyFor(
            level = state.selectedLevel,
            customWords = state.customWords,
            category = null
        )
    }

    val filteredWords = remember(levelWords, personalSavedWords, filterMode) {
        when (val mode = filterMode) {
            VocabFilterMode.All -> levelWords
            VocabFilterMode.Saved -> personalSavedWords
            is VocabFilterMode.ByCategory -> levelWords.filter { it.category == mode.category }
        }
    }

    val learnedCount = remember(state.learnedWordIds, filteredWords) {
        filteredWords.count { it.id in state.learnedWordIds }
    }
    val progress = if (filteredWords.isEmpty()) 0f
    else learnedCount.toFloat() / filteredWords.size.toFloat()

    val filterCode = when (val mode = filterMode) {
        VocabFilterMode.All -> "all"
        VocabFilterMode.Saved -> "saved"
        is VocabFilterMode.ByCategory -> mode.category.code
    }
    val deckResetKey = "${state.selectedLevel.code}_${filterCode}_${state.customWords.size}"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("vocabulary_screen"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        WashiPageHeader(
            title = stringResource(R.string.vocab_title),
            subtitle = if (isSavedFilter) {
                stringResource(R.string.vocab_saved_subtitle)
            } else {
                stringResource(R.string.vocab_subtitle, state.selectedLevel.code)
            },
            japaneseAccent = "単語",
            trailing = {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LiveStudyTimerBadge(
                        formattedTime = state.formattedStudiedTime,
                        timerStatus = timerStatus
                    )
                    KotoBiPillBadge(
                        text = stringResource(
                            R.string.vocab_learned_progress,
                            learnedCount,
                            filteredWords.size
                        ),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        )

        // Slim Matcha Progress Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }

        // Top JLPT Filter (N5 - N1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            JlptLevel.entries.forEach { level ->
                val isSelected = level == state.selectedLevel
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "vocab_jlpt_bg_${level.code}"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "vocab_jlpt_fg_${level.code}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable { onSelectLevel(level) }
                        .testTag("vocab_filter_${level.code.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = level.code,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = fg
                    )
                }
            }
        }

        // Category & Personal Saved Filter Row (Tümü, Kaydettiklerim, Günlük Hayat, Fiiller, Sıfatlar, İş/Akademik)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. All
            val isAllSelected = filterMode is VocabFilterMode.All
            Surface(
                onClick = { filterMode = VocabFilterMode.All },
                shape = RoundedCornerShape(50),
                color = if (isAllSelected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(
                    1.dp,
                    if (isAllSelected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("vocab_cat_all")
            ) {
                Text(
                    text = stringResource(R.string.vocab_category_all),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isAllSelected) {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            // 2. Kaydettiklerim (Personal Saved Words from Stories & Translator)
            Surface(
                onClick = { filterMode = VocabFilterMode.Saved },
                shape = RoundedCornerShape(50),
                color = if (isSavedFilter) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                },
                border = BorderStroke(
                    1.dp,
                    if (isSavedFilter) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("vocab_cat_saved")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isSavedFilter) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        tint = if (isSavedFilter) {
                            MaterialTheme.colorScheme.onSecondary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.vocab_category_saved)} (${personalSavedWords.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isSavedFilter) {
                            MaterialTheme.colorScheme.onSecondary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    )
                }
            }

            // 3. Built-in Categories
            VocabCategory.entries.forEach { category ->
                val isSelected = selectedCategory == category
                Surface(
                    onClick = { filterMode = VocabFilterMode.ByCategory(category) },
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("vocab_cat_${category.code}")
                ) {
                    Text(
                        text = category.labelTr,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Gemini AI Pack Generator CTA
        Button(
            onClick = {
                if (packGenerationState !is PackGenerationUiState.Loading) {
                    onClearGenerationState()
                }
                showGenerateDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("generate_vocab_pack_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.vocab_ai_button),
                style = MaterialTheme.typography.labelLarge
            )
        }

        // AI Pack Success Banner
        AnimatedVisibility(visible = packGenerationState is PackGenerationUiState.Success) {
            val success = packGenerationState as? PackGenerationUiState.Success
            if (success != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_pack_success_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.vocab_ai_success_banner,
                                    success.theme,
                                    success.level.code,
                                    success.count
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = onClearGenerationState) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.vocab_close),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Study Mode Switcher: Bilgi Kartları (Flashcards) vs Hızlı Quiz
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StudyModeTabButton(
                label = stringResource(R.string.vocab_mode_flashcards),
                icon = Icons.Filled.Style,
                selected = studyMode == VocabStudyMode.FLASHCARDS,
                onClick = { studyMode = VocabStudyMode.FLASHCARDS },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode_flashcards_tab")
            )
            StudyModeTabButton(
                label = stringResource(R.string.vocab_mode_quiz),
                icon = Icons.Filled.Quiz,
                selected = studyMode == VocabStudyMode.QUIZ,
                onClick = { studyMode = VocabStudyMode.QUIZ },
                modifier = Modifier
                    .weight(1f)
                    .testTag("mode_quiz_tab")
            )
        }

        // Active Study Mode View (with dedicated empty state when Kaydettiklerim has no words yet)
        if (isSavedFilter && filteredWords.isEmpty()) {
            WashiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vocab_saved_empty_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = stringResource(R.string.vocab_category_saved),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.vocab_saved_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            when (studyMode) {
                VocabStudyMode.FLASHCARDS -> FlashcardDeckSection(
                    words = filteredWords,
                    srsRecords = state.srsRecords,
                    speakingText = speakingText,
                    deckResetKey = deckResetKey,
                    onReviewWord = onReviewWord,
                    onSpeakJapanese = onSpeakJapanese
                )
                VocabStudyMode.QUIZ -> QuickQuizSection(
                    filteredWords = filteredWords,
                    fallbackPool = levelWords.ifEmpty { KotoBiContent.vocabulary },
                    speakingText = speakingText,
                    quizResetKey = deckResetKey,
                    onCorrectAnswer = onQuizCorrect,
                    onSpeakJapanese = onSpeakJapanese
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showGenerateDialog) {
        GeneratePackDialog(
            activeLevel = state.selectedLevel,
            initialCategory = selectedCategory,
            generationState = packGenerationState,
            onDismiss = {
                showGenerateDialog = false
                if (packGenerationState is PackGenerationUiState.Error) {
                    onClearGenerationState()
                }
            },
            onGenerate = onGeneratePack
        )
    }
}

@Composable
private fun StudyModeTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            Color.Transparent
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}
