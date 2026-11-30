package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KotoBiContent
import com.example.data.ReadingContent
import com.example.data.WritingContent
import com.example.model.JlptLevel
import com.example.model.KotoBiTab
import com.example.model.ReadingStory
import com.example.model.StudyTimerStatus
import com.example.model.UserProgressState
import com.example.model.WritingMode
import com.example.model.formatDurationMmSs
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.WashiCard
import com.example.ui.components.WashiIconBadge
import com.example.ui.theme.JapaneseTextStyles

@Composable
fun HomeScreen(
    state: UserProgressState,
    timerStatus: StudyTimerStatus,
    onSelectLevel: (JlptLevel) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onContinueClick: () -> Unit,
    onNavigateToTab: (KotoBiTab) -> Unit,
    onOpenStory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showGoalDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val allWords = remember(state.customWords) {
        KotoBiContent.allVocabulary(state.customWords)
    }
    val personalSavedCount = remember(state.customWords) {
        state.customWords.count { it.isPersonalSaved }
    }
    val allStories = remember(state.customStories) {
        ReadingContent.allStories(state.customStories)
    }
    val totalWords = allWords.size
    val totalStories = allStories.size
    val levelWords = remember(state.selectedLevel, state.customWords) {
        KotoBiContent.vocabularyFor(state.selectedLevel, state.customWords)
    }
    val learnedInLevel = remember(state.learnedWordIds, levelWords) {
        levelWords.count { it.id in state.learnedWordIds }
    }

    val lastReadStory: ReadingStory? = remember(state.lastReadStoryId, state.readStoryIds, allStories) {
        if (state.lastReadStoryId.isNotBlank()) {
            allStories.firstOrNull { it.id == state.lastReadStoryId }
        } else {
            allStories.firstOrNull { it.id in state.readStoryIds }
        }
    }
    val shortcutStory: ReadingStory? = remember(lastReadStory, state.selectedLevel, allStories) {
        lastReadStory ?: allStories.firstOrNull { it.level == state.selectedLevel } ?: allStories.firstOrNull()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        val horizontalPadding = if (isWide) 32.dp else 20.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = horizontalPadding, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            HeroGreetingCard(
                streakDays = state.streakDays,
                isTodayStreakCompleted = state.isTodayStreakCompleted,
                selectedLevel = state.selectedLevel
            )

            JlptLevelSelectorCard(
                selectedLevel = state.selectedLevel,
                learnedInLevel = learnedInLevel,
                totalInLevel = levelWords.size,
                onSelectLevel = onSelectLevel
            )

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    DailyGoalCard(
                        state = state,
                        timerStatus = timerStatus,
                        onEditGoal = { showGoalDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    ContinueLearningCard(
                        state = state,
                        onContinueClick = onContinueClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                DailyGoalCard(
                    state = state,
                    timerStatus = timerStatus,
                    onEditGoal = { showGoalDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            StatsOverviewRow(
                learnedWordsCount = state.learnedWordIds.size,
                totalWordsCount = totalWords,
                savedWordsCount = personalSavedCount,
                readStoriesCount = state.readStoryIds.size,
                totalStoriesCount = totalStories,
                onWordsClick = { onNavigateToTab(KotoBiTab.VOCABULARY) },
                onStoriesClick = { onNavigateToTab(KotoBiTab.READING) }
            )

            // Strict Streak Counter Banner
            StreakCounterCard(
                streakDays = state.streakDays,
                isTodayStreakCompleted = state.isTodayStreakCompleted
            )

            if (shortcutStory != null) {
                LastReadStoryShortcutCard(
                    story = shortcutStory,
                    isPreviouslyRead = lastReadStory != null,
                    onOpenStory = { onOpenStory(shortcutStory.id) }
                )
            }

            // JLPT N5-N1 Overall Progress Bars (Cream/Matcha)
            JlptProgressOverviewCard(
                state = state,
                allWords = allWords,
                allStories = allStories,
                onSelectLevel = onSelectLevel
            )

            if (!isWide) {
                ContinueLearningCard(
                    state = state,
                    onContinueClick = onContinueClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            QuickPracticeModulesSection(
                practicedCharactersCount = state.practicedCharacterIds.size,
                totalCharactersCount = WritingContent.totalCount,
                onWritingClick = { onNavigateToTab(KotoBiTab.WRITING) },
                onTranslatorClick = { onNavigateToTab(KotoBiTab.TRANSLATOR) }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showGoalDialog) {
        DailyGoalPickerDialog(
            currentGoal = state.dailyGoalMinutes,
            onDismiss = { showGoalDialog = false },
            onConfirm = { newMinutes ->
                onUpdateDailyGoal(newMinutes)
                showGoalDialog = false
            }
        )
    }
}

@Composable
private fun HeroGreetingCard(
    streakDays: Int,
    isTodayStreakCompleted: Boolean,
    selectedLevel: JlptLevel
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_washi_landscape),
                contentDescription = stringResource(R.string.hero_banner_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Soft horizontal washi paper veil for effortless text legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                                0.56f to MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.84f),
                                1.0f to MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.12f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(22.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KotoBiPillBadge(
                            text = stringResource(R.string.home_streak_format, streakDays),
                            containerColor = if (isTodayStreakCompleted) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (isTodayStreakCompleted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            icon = Icons.Filled.LocalFireDepartment
                        )
                        KotoBiPillBadge(
                            text = "JLPT ${selectedLevel.code}",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Column {
                    Text(
                        text = "こんにちは",
                        style = JapaneseTextStyles.SubtleLabel,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.home_greeting),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "一期一会 • ${stringResource(R.string.home_daily_motto_tr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun JlptLevelSelectorCard(
    selectedLevel: JlptLevel,
    learnedInLevel: Int,
    totalInLevel: Int,
    onSelectLevel: (JlptLevel) -> Unit
) {
    WashiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("jlpt_selector_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_jlpt_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.home_jlpt_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = selectedLevel.kanjiSymbol,
                style = JapaneseTextStyles.CardWord,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Segmented Washi Pill Selector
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
                val isSelected = level == selectedLevel
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "jlpt_bg_${level.code}"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "jlpt_text_${level.code}"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(containerColor)
                        .clickable { onSelectLevel(level) }
                        .testTag("jlpt_level_${level.code.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = level.code,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = textColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${selectedLevel.code} • ${selectedLevel.titleTr}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = selectedLevel.descriptionTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            KotoBiPillBadge(
                text = "$learnedInLevel/$totalInLevel",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun DailyGoalCard(
    state: UserProgressState,
    timerStatus: StudyTimerStatus,
    onEditGoal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = state.dailyGoalFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "daily_goal_progress"
    )
    val isComplete = state.isTodayGoalReached

    WashiCard(
        modifier = modifier.testTag("daily_goal_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_daily_goal_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isComplete) {
                        stringResource(R.string.home_daily_goal_completed)
                    } else {
                        stringResource(
                            R.string.home_daily_goal_remaining,
                            formatDurationMmSs(state.remainingSeconds)
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isComplete) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            KotoBiPillBadge(
                text = "%${state.dailyGoalPercent}",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.secondary,
                icon = if (isComplete) Icons.Filled.CheckCircle else null
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = stringResource(
                    R.string.home_daily_goal_live_format,
                    state.formattedStudiedTime,
                    state.formattedGoalTime
                ),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("daily_goal_live_timer_text")
            )
            Text(
                text = "毎日の目標",
                style = JapaneseTextStyles.Furigana,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Matcha green serene progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        val isTimerActive = timerStatus == StudyTimerStatus.ACTIVE
        val statusLabel = when (timerStatus) {
            StudyTimerStatus.STANDBY -> stringResource(R.string.home_timer_standby)
            StudyTimerStatus.ACTIVE -> stringResource(R.string.home_timer_active)
            StudyTimerStatus.PAUSED_IDLE -> stringResource(R.string.home_timer_paused_idle)
            StudyTimerStatus.PAUSED_BACKGROUND -> stringResource(R.string.home_timer_paused_bg)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .testTag("study_timer_status_badge"),
                shape = RoundedCornerShape(12.dp),
                color = if (isTimerActive) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                if (isTimerActive) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                }
                            )
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isTimerActive) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedButton(
                onClick = onEditGoal,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("edit_daily_goal_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.home_edit_goal),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatsOverviewRow(
    learnedWordsCount: Int,
    totalWordsCount: Int,
    savedWordsCount: Int,
    readStoriesCount: Int,
    totalStoriesCount: Int,
    onWordsClick: () -> Unit,
    onStoriesClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        WashiCard(
            onClick = onWordsClick,
            modifier = Modifier
                .weight(1f)
                .testTag("stat_learned_words_card"),
            contentPadding = PaddingValues(16.dp)
        ) {
            WashiIconBadge(
                icon = Icons.Filled.Style,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                iconColor = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = learnedWordsCount.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.home_stat_words_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (savedWordsCount > 0) {
                    stringResource(R.string.home_saved_words_hint, savedWordsCount)
                } else {
                    stringResource(R.string.home_stat_words_subtitle, totalWordsCount)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        WashiCard(
            onClick = onStoriesClick,
            modifier = Modifier
                .weight(1f)
                .testTag("stat_read_stories_card"),
            contentPadding = PaddingValues(16.dp)
        ) {
            WashiIconBadge(
                icon = Icons.Filled.AutoStories,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                iconColor = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = readStoriesCount.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.home_stat_stories_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.home_stat_stories_subtitle, totalStoriesCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun StreakCounterCard(
    streakDays: Int,
    isTodayStreakCompleted: Boolean
) {
    val containerColor = if (isTodayStreakCompleted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val borderColor = if (isTodayStreakCompleted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    WashiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_streak_card"),
        containerColor = containerColor,
        borderColor = borderColor,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                WashiIconBadge(
                    icon = Icons.Filled.LocalFireDepartment,
                    containerColor = if (isTodayStreakCompleted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    iconColor = if (isTodayStreakCompleted) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                    size = 42.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_streak_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isTodayStreakCompleted) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = if (isTodayStreakCompleted) {
                            stringResource(R.string.home_streak_completed_banner)
                        } else {
                            stringResource(R.string.home_streak_pending_hint)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isTodayStreakCompleted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            KotoBiPillBadge(
                text = stringResource(R.string.home_streak_days_unit, streakDays),
                containerColor = if (isTodayStreakCompleted) {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (isTodayStreakCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
private fun LastReadStoryShortcutCard(
    story: ReadingStory,
    isPreviouslyRead: Boolean,
    onOpenStory: () -> Unit
) {
    WashiCard(
        onClick = onOpenStory,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_last_story_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            KotoBiPillBadge(
                text = if (isPreviouslyRead) {
                    stringResource(R.string.home_last_story_label)
                } else {
                    stringResource(R.string.home_recommended_story_label)
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                icon = Icons.Filled.AutoStories
            )
            KotoBiPillBadge(
                text = "JLPT ${story.level.code}",
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = story.titleJp,
                    style = JapaneseTextStyles.StoryBody.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = story.titleTr,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.home_open_story_cta),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun JlptProgressOverviewCard(
    state: UserProgressState,
    allWords: List<com.example.model.VocabItem>,
    allStories: List<ReadingStory>,
    onSelectLevel: (JlptLevel) -> Unit
) {
    WashiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_jlpt_progress_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Text(
            text = stringResource(R.string.home_jlpt_progress_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.home_jlpt_progress_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            JlptLevel.entries.forEach { level ->
                val levelVocab = allWords.filter { it.level == level }
                val levelStories = allStories.filter { it.level == level }
                val levelKanji = WritingContent.charactersFor(WritingMode.KANJI, level)

                val learnedVocab = levelVocab.count { it.id in state.learnedWordIds }
                val readStories = levelStories.count { it.id in state.readStoryIds }
                val practicedKanji = levelKanji.count { it.id in state.practicedCharacterIds }

                val totalItems = levelVocab.size + levelStories.size + levelKanji.size
                val completedItems = learnedVocab + readStories + practicedKanji
                val fraction = if (totalItems == 0) 0f else (completedItems.toFloat() / totalItems.toFloat()).coerceIn(0f, 1f)
                val percent = (fraction * 100).toInt()
                val isSelected = state.selectedLevel == level

                val animatedFraction by animateFloatAsState(
                    targetValue = fraction,
                    animationSpec = spring(stiffness = Spring.StiffnessLow),
                    label = "jlpt_progress_${level.code}"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            else Color.Transparent
                        )
                        .clickable { onSelectLevel(level) }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("home_progress_row_${level.code.lowercase()}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = level.code,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$learnedVocab/${levelVocab.size} kelime • $readStories/${levelStories.size} hikaye",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "%$percent",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    // Cream track + Matcha green fill bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFraction)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueLearningCard(
    state: UserProgressState,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasHistory = state.lastActivityTitle.isNotBlank()
    val cardTitle = if (hasHistory) {
        state.lastActivityTitle
    } else {
        "${state.selectedLevel.code} Kelime Çalışması"
    }
    val cardSubtitle = if (hasHistory) {
        state.lastActivitySubtitle
    } else {
        "${state.selectedLevel.titleTr} seviyesi için seçkin kartlarla hemen başla"
    }
    val ctaText = if (hasHistory) {
        stringResource(R.string.home_continue_cta)
    } else {
        stringResource(R.string.home_start_cta)
    }

    Surface(
        modifier = modifier.testTag("continue_learning_card"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle Japanese watermark in top-right corner
            Text(
                text = "言葉",
                style = JapaneseTextStyles.Watermark,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 16.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KotoBiPillBadge(
                    text = stringResource(R.string.home_continue_label),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = cardTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = cardSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onContinueClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("continue_learning_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = ctaText,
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

@Composable
private fun QuickPracticeModulesSection(
    practicedCharactersCount: Int,
    totalCharactersCount: Int,
    onWritingClick: () -> Unit,
    onTranslatorClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.home_quick_access),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WashiCard(
                onClick = onWritingClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_writing_card"),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WashiIconBadge(
                        icon = Icons.Filled.Edit,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        iconColor = MaterialTheme.colorScheme.onSurface,
                        size = 40.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_writing),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$practicedCharactersCount/$totalCharactersCount karakter",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            WashiCard(
                onClick = onTranslatorClick,
                modifier = Modifier
                    .weight(1f)
                    .testTag("quick_translator_card"),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WashiIconBadge(
                        icon = Icons.Filled.Translate,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        iconColor = MaterialTheme.colorScheme.onSurface,
                        size = 40.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_translator),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "JP ↔ TR sözlük",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyGoalPickerDialog(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val options = listOf(5, 10, 15, 30)
    var selected by remember { mutableIntStateOf(currentGoal) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = stringResource(R.string.home_goal_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.home_goal_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                options.forEach { minutes ->
                    val isSelected = selected == minutes
                    Surface(
                        onClick = { selected = minutes },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_option_$minutes"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.home_goal_minutes_option, minutes),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("goal_save_button")
            ) {
                Text(stringResource(R.string.home_goal_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.home_goal_cancel),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
