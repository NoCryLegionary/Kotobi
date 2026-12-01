package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ReadingContent
import com.example.model.JlptLevel
import com.example.model.ReadingStory
import com.example.model.StorySentence
import com.example.model.StoryToken
import com.example.model.StudyTimerStatus
import com.example.model.UserProgressState
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.WashiCard
import com.example.ui.components.WashiPageHeader
import com.example.ui.screens.reading.StoryReaderView
import com.example.ui.theme.JapaneseTextStyles

@Composable
fun ReadingScreen(
    state: UserProgressState,
    timerStatus: StudyTimerStatus,
    speakingText: String?,
    isPlayingStory: Boolean,
    activeStorySentenceIndex: Int?,
    pendingOpenStoryId: String?,
    onStoryOpenChanged: (Boolean) -> Unit,
    onConsumePendingOpenStory: () -> Unit,
    onSelectLevel: (JlptLevel) -> Unit,
    onMarkStoryRead: (ReadingStory) -> Unit,
    onAddWordFromStory: (StoryToken, JlptLevel, StorySentence) -> Unit,
    onSpeakJapanese: (String, Float) -> Unit,
    onPlayStoryAudio: (List<String>, Float) -> Unit,
    onStopAudio: () -> Unit
) {
    var activeStory by remember { mutableStateOf<ReadingStory?>(null) }

    // Study timer runs in Reading ONLY while a story is open
    val isStoryCurrentlyOpen = activeStory != null
    LaunchedEffect(isStoryCurrentlyOpen) {
        onStoryOpenChanged(isStoryCurrentlyOpen)
    }
    DisposableEffect(Unit) {
        onDispose {
            onStoryOpenChanged(false)
        }
    }

    // Open story directly when navigated via Home's "Son Okunan Hikaye" shortcut
    LaunchedEffect(pendingOpenStoryId, state.customStories) {
        if (!pendingOpenStoryId.isNullOrBlank()) {
            val target = ReadingContent.allStories(state.customStories)
                .firstOrNull { it.id == pendingOpenStoryId }
            if (target != null) {
                activeStory = target
            }
            onConsumePendingOpenStory()
        }
    }

    val savedWordSurfaces = remember(state.customWords) {
        state.customWords
            .filter { it.isPersonalSaved }
            .map { it.kanji }
            .toSet()
    }

    val currentStory = activeStory
    if (currentStory != null) {
        StoryReaderView(
            story = currentStory,
            formattedStudiedTime = state.formattedStudiedTime,
            timerStatus = timerStatus,
            isRead = state.readStoryIds.contains(currentStory.id),
            savedWordSurfaces = savedWordSurfaces,
            speakingText = speakingText,
            isPlayingStory = isPlayingStory,
            activeStorySentenceIndex = activeStorySentenceIndex,
            onBack = { activeStory = null },
            onMarkRead = { onMarkStoryRead(currentStory) },
            onAddWordFromStory = onAddWordFromStory,
            onSpeakJapanese = onSpeakJapanese,
            onPlayStoryAudio = onPlayStoryAudio,
            onStopAudio = onStopAudio
        )
    } else {
        val levelStories = remember(state.selectedLevel, state.customStories) {
            ReadingContent.storiesFor(state.selectedLevel, state.customStories)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("reading_library_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                WashiPageHeader(
                    title = stringResource(R.string.reading_title),
                    subtitle = stringResource(R.string.reading_subtitle),
                    japaneseAccent = "読解と物語"
                )
            }

            // JLPT Level Filter Bar (N5 - N1)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JlptLevel.entries.forEach { level ->
                        val isSelected = state.selectedLevel == level
                        val levelCount = remember(level, state.customStories) {
                            ReadingContent.storiesFor(level, state.customStories).size
                        }
                        Surface(
                            onClick = { onSelectLevel(level) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("reading_level_filter_${level.code.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = level.code,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Text(
                                    text = "$levelCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (levelStories.isEmpty()) {
                item {
                    WashiCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.reading_empty_level),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(levelStories, key = { it.id }) { story ->
                    val isRead = state.readStoryIds.contains(story.id)
                    StoryLibraryCard(
                        story = story,
                        isRead = isRead,
                        onClick = { activeStory = story }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StoryLibraryCard(
    story: ReadingStory,
    isRead: Boolean,
    onClick: () -> Unit
) {
    WashiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("story_card_${story.id}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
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
            } else {
                KotoBiPillBadge(
                    text = stringResource(R.string.reading_unread_badge),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = story.titleJp,
            style = JapaneseTextStyles.CardWord,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = story.titleTr,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = story.summaryTr,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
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

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}
