package com.example.ui.screens.vocab

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.SrsCardRecord
import com.example.model.SrsRating
import com.example.model.SrsStatus
import com.example.model.VocabItem
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.WashiCard
import com.example.ui.theme.JapaneseTextStyles
import com.example.ui.theme.NotoSansJpFontFamily

@Composable
fun FlashcardDeckSection(
    words: List<VocabItem>,
    srsRecords: Map<String, SrsCardRecord>,
    speakingText: String?,
    deckResetKey: String,
    onReviewWord: (VocabItem, SrsRating) -> Unit,
    onSpeakJapanese: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFurigana by remember { mutableStateOf(true) }
    var isFlipped by remember { mutableStateOf(false) }
    var sessionIndex by remember { mutableIntStateOf(0) }
    val sessionQueue = remember { mutableStateListOf<VocabItem>() }

    fun rebuildQueue() {
        val sorted = words.sortedWith(
            compareBy<VocabItem> { item ->
                if (item.isAiGenerated && (srsRecords[item.id] == null)) -1
                else when (srsRecords[item.id]?.status ?: SrsStatus.NEW) {
                    SrsStatus.AGAIN -> 0
                    SrsStatus.NEW -> 1
                    SrsStatus.HARD -> 2
                    SrsStatus.MASTERED -> 3
                }
            }
        )
        sessionQueue.clear()
        sessionQueue.addAll(sorted)
        sessionIndex = 0
        isFlipped = false
    }

    LaunchedEffect(deckResetKey, words.size) {
        rebuildQueue()
    }

    if (words.isEmpty()) {
        WashiCard(modifier = modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.vocab_empty_filter),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp)
            )
        }
        return
    }

    val isRoundCompleted = sessionQueue.isNotEmpty() && sessionIndex >= sessionQueue.size

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Deck Controls: Card counter + Furigana toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val displayNumber = (sessionIndex + 1).coerceAtMost(sessionQueue.size.coerceAtLeast(1))
            Text(
                text = stringResource(
                    R.string.vocab_deck_progress_format,
                    displayNumber,
                    sessionQueue.size.coerceAtLeast(1)
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                onClick = { showFurigana = !showFurigana },
                shape = RoundedCornerShape(50),
                color = if (showFurigana) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    1.dp,
                    if (showFurigana) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("furigana_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (showFurigana) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = stringResource(R.string.vocab_furigana_label),
                        tint = if (showFurigana) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.vocab_furigana_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (showFurigana) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }

        if (isRoundCompleted) {
            WashiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("flashcard_round_complete"),
                contentPadding = PaddingValues(28.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.vocab_deck_complete_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.vocab_deck_complete_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { rebuildQueue() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("flashcard_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.vocab_deck_restart),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            return@Column
        }

        val currentCard = sessionQueue.getOrNull(sessionIndex) ?: return@Column
        val cardRecord = srsRecords[currentCard.id]

        FlippableVocabCard(
            item = currentCard,
            record = cardRecord,
            showFurigana = showFurigana,
            isFlipped = isFlipped,
            speakingText = speakingText,
            onFlip = { isFlipped = !isFlipped },
            onSpeak = onSpeakJapanese
        )

        // SRS Action Row: Tekrar Et / Zor / Biliyorum
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("srs_action_row"),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SrsActionButton(
                label = stringResource(R.string.vocab_srs_again),
                sublabel = "Şimdi",
                icon = Icons.Filled.Replay,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.error,
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                onClick = {
                    onReviewWord(currentCard, SrsRating.AGAIN)
                    // Re-insert soon in current session queue for immediate spaced repetition
                    val insertPos = (sessionIndex + 3).coerceAtMost(sessionQueue.size)
                    sessionQueue.add(insertPos, currentCard)
                    isFlipped = false
                    sessionIndex++
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("srs_again_button")
            )

            SrsActionButton(
                label = stringResource(R.string.vocab_srs_hard),
                sublabel = "1 gün",
                icon = Icons.Outlined.HelpOutline,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.tertiary,
                borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                onClick = {
                    onReviewWord(currentCard, SrsRating.HARD)
                    isFlipped = false
                    sessionIndex++
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("srs_hard_button")
            )

            val nextGoodDays = when ((cardRecord?.repetitions ?: 0) + 1) {
                1 -> 1
                2 -> 3
                3 -> 7
                4 -> 14
                else -> 30
            }
            SrsActionButton(
                label = stringResource(R.string.vocab_srs_good),
                sublabel = "$nextGoodDays gün",
                icon = Icons.Filled.Check,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                borderColor = MaterialTheme.colorScheme.secondary,
                onClick = {
                    onReviewWord(currentCard, SrsRating.GOOD)
                    isFlipped = false
                    sessionIndex++
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("srs_good_button")
            )
        }
    }
}

@Composable
private fun FlippableVocabCard(
    item: VocabItem,
    record: SrsCardRecord?,
    showFurigana: Boolean,
    isFlipped: Boolean,
    speakingText: String?,
    onFlip: () -> Unit,
    onSpeak: (String) -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "flashcard_flip"
    )
    val density = LocalDensity.current.density

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 320.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onFlip)
            .testTag("flashcard_surface"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = if (record?.status == SrsStatus.MASTERED) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        if (rotation <= 90f) {
            FlashcardFrontFace(
                item = item,
                record = record,
                showFurigana = showFurigana,
                isSpeakingWord = speakingText == item.kanji || speakingText == item.reading,
                onSpeakWord = { onSpeak(item.kanji) }
            )
        } else {
            Box(
                modifier = Modifier.graphicsLayer { rotationY = 180f }
            ) {
                FlashcardBackFace(
                    item = item,
                    speakingText = speakingText,
                    onSpeakWord = { onSpeak(item.kanji) },
                    onSpeakSentence = { onSpeak(item.exampleJp) }
                )
            }
        }
    }
}

@Composable
private fun FlashcardFrontFace(
    item: VocabItem,
    record: SrsCardRecord?,
    showFurigana: Boolean,
    isSpeakingWord: Boolean,
    onSpeakWord: () -> Unit
) {
    val status = record?.status ?: SrsStatus.NEW

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 320.dp)
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top metadata row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                KotoBiPillBadge(
                    text = item.category.labelTr,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.isAiGenerated && !item.themeTag.isNullOrBlank()) {
                    KotoBiPillBadge(
                        text = stringResource(R.string.vocab_ai_badge, item.themeTag),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                        icon = Icons.Filled.AutoAwesome
                    )
                }
            }

            val (badgeBg, badgeFg) = when (status) {
                SrsStatus.MASTERED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
                SrsStatus.HARD -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
                SrsStatus.AGAIN -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                SrsStatus.NEW -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
            }
            KotoBiPillBadge(
                text = status.labelTr,
                containerColor = badgeBg,
                contentColor = badgeFg
            )
        }

        // Center Kanji & optional Furigana + Audio button
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 20.dp)
        ) {
            if (showFurigana && item.reading != item.kanji) {
                Text(
                    text = item.reading,
                    style = JapaneseTextStyles.SubtleLabel,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Text(
                text = item.kanji,
                fontFamily = NotoSansJpFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 44.sp,
                lineHeight = 54.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            SpeakPillButton(
                label = stringResource(R.string.vocab_listen_word),
                contentDescription = stringResource(R.string.vocab_speak_word_cd),
                isSpeaking = isSpeakingWord,
                onClick = onSpeakWord,
                modifier = Modifier.testTag("flashcard_front_speak_button")
            )
        }

        // Tap hint
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.TouchApp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.vocab_tap_to_flip),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FlashcardBackFace(
    item: VocabItem,
    speakingText: String?,
    onSpeakWord: () -> Unit,
    onSpeakSentence: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 320.dp)
            .padding(22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.reading,
                        style = JapaneseTextStyles.Furigana,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = item.kanji,
                        style = JapaneseTextStyles.CardWord,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${item.romaji} • ${item.partOfSpeechTr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                SpeakPillButton(
                    label = stringResource(R.string.vocab_listen_word),
                    contentDescription = stringResource(R.string.vocab_speak_word_cd),
                    isSpeaking = speakingText == item.kanji,
                    onClick = onSpeakWord,
                    modifier = Modifier.testTag("flashcard_back_speak_word")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = item.meaningTr,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Example sentence card
            if (item.exampleJp.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.vocab_example_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SpeakPillButton(
                            label = stringResource(R.string.vocab_listen_sentence),
                            contentDescription = stringResource(R.string.vocab_speak_sentence_cd),
                            isSpeaking = speakingText == item.exampleJp,
                            onClick = onSpeakSentence,
                            compact = true,
                            modifier = Modifier.testTag("flashcard_back_speak_sentence")
                        )
                    }

                    Text(
                        text = item.exampleJp,
                        style = JapaneseTextStyles.SubtleLabel,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (item.exampleReading.isNotBlank()) {
                        Text(
                            text = item.exampleReading,
                            style = JapaneseTextStyles.Furigana,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = item.exampleTr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.vocab_tap_to_front),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )
    }
}

@Composable
fun SpeakPillButton(
    label: String,
    contentDescription: String,
    isSpeaking: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(50),
        color = if (isSpeaking) {
            MaterialTheme.colorScheme.primary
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
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 14.dp,
                vertical = if (compact) 6.dp else 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isSpeaking) Icons.Filled.GraphicEq else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = contentDescription,
                tint = if (isSpeaking) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(if (compact) 16.dp else 18.dp)
            )
            Text(
                text = label,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                color = if (isSpeaking) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun SrsActionButton(
    label: String,
    sublabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(66.dp),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1
                )
            }
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
