package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KotoBiContent
import com.example.model.TranslationDirection
import com.example.model.TranslationResult
import com.example.model.TranslationTokenAnalysis
import com.example.model.TranslationTone
import com.example.model.TranslationUiState
import com.example.model.UserProgressState
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.TranslationSkeletonLoader
import com.example.ui.components.WashiCard
import com.example.ui.components.WashiErrorBanner
import com.example.ui.components.WashiPageHeader
import com.example.ui.screens.translator.TranslationOutputCard
import com.example.ui.theme.JapaneseTextStyles

private val TrToJaSamples = listOf(
    "Bugün kütüphanede Japonca çalışıyorum.",
    "Affedersiniz, istasyona nasıl gidebilirim?",
    "Toplantıyı yarına erteleyebilir miyiz?",
    "Bu kafenin yeşil çayı çok lezzetli."
)

private val JaToTrSamples = listOf(
    "明日、京都へ旅行に行く予定です。",
    "このカフェの抹茶はとても美味しいです。",
    "お忙しいところ恐れ入りますが、ご確認ください。",
    "雨が降っているので、傘を持って行きます。"
)

@Composable
fun TranslatorScreen(
    state: UserProgressState,
    speakingText: String?,
    translationState: TranslationUiState,
    onTranslate: (String, TranslationDirection, TranslationTone) -> Unit,
    onSelectHistoryItem: (TranslationResult) -> Unit,
    onClearHistory: () -> Unit,
    onSpeakJapanese: (String) -> Unit,
    onAddWordFromTranslation: (TranslationTokenAnalysis, TranslationResult) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf(TranslationDirection.TR_TO_JA) }
    var selectedTone by remember { mutableStateOf(TranslationTone.POLITE) }

    val isLoading = translationState is TranslationUiState.Loading
    val savedWordSurfaces = remember(state.customWords) {
        state.customWords
            .filter { it.isPersonalSaved }
            .map { it.kanji }
            .toSet()
    }

    val samples = if (direction == TranslationDirection.TR_TO_JA) TrToJaSamples else JaToTrSamples

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("translator_screen"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            WashiPageHeader(
                title = stringResource(R.string.translator_title),
                subtitle = stringResource(R.string.translator_subtitle),
                japaneseAccent = "翻訳と文法解析"
            )
        }

        // Input & Controls Card
        item {
            WashiCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp)
            ) {
                // Bidirectional Swap Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (direction == TranslationDirection.TR_TO_JA) {
                                stringResource(R.string.translator_lang_tr)
                            } else {
                                stringResource(R.string.translator_lang_ja)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        onClick = {
                            if (!isLoading) {
                                val nextDir = if (direction == TranslationDirection.TR_TO_JA) {
                                    TranslationDirection.JA_TO_TR
                                } else {
                                    TranslationDirection.TR_TO_JA
                                }
                                direction = nextDir
                                if (translationState is TranslationUiState.Success) {
                                    inputText = translationState.result.translatedText
                                }
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("translator_swap_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = stringResource(R.string.translator_swap_cd),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = if (direction == TranslationDirection.TR_TO_JA) {
                                stringResource(R.string.translator_lang_ja)
                            } else {
                                stringResource(R.string.translator_lang_tr)
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                // Politeness / Tone Picker (visible for TR -> JA)
                AnimatedVisibility(
                    visible = direction == TranslationDirection.TR_TO_JA,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(modifier = Modifier.padding(top = 14.dp)) {
                        Text(
                            text = stringResource(R.string.translator_tone_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TranslationTone.entries.forEach { tone ->
                                val isSelected = selectedTone == tone
                                Surface(
                                    onClick = { if (!isLoading) selectedTone = tone },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("translator_tone_${tone.code}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = tone.labelTr,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tone.jpTag,
                                            style = JapaneseTextStyles.Furigana,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = selectedTone.descriptionTr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Source Input Field
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("translator_input"),
                    enabled = !isLoading,
                    minLines = 2,
                    maxLines = 5,
                    placeholder = {
                        Text(
                            text = if (direction == TranslationDirection.JA_TO_TR) {
                                stringResource(R.string.translator_placeholder_ja)
                            } else {
                                stringResource(R.string.translator_placeholder_tr)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (inputText.isNotEmpty() && !isLoading) {
                            IconButton(
                                onClick = { inputText = "" },
                                modifier = Modifier.testTag("translator_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = stringResource(R.string.translator_clear_cd),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Quick sample sentences
                Text(
                    text = stringResource(R.string.translator_quick_phrases),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    samples.forEachIndexed { idx, sample ->
                        Surface(
                            onClick = {
                                if (!isLoading) {
                                    inputText = sample
                                }
                            },
                            modifier = Modifier.testTag("translator_sample_$idx"),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Translate CTA Button
                Button(
                    onClick = { onTranslate(inputText, direction, selectedTone) },
                    enabled = !isLoading && inputText.trim().isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("translator_submit_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.translator_loading),
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.translator_translate_cta),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Skeleton Loader while Gemini translates & analyzes
        if (translationState is TranslationUiState.Loading) {
            item {
                TranslationSkeletonLoader(
                    statusText = stringResource(R.string.translator_loading)
                )
            }
        }

        // Error State Banner
        if (translationState is TranslationUiState.Error) {
            item {
                WashiErrorBanner(
                    message = translationState.message,
                    modifier = Modifier.testTag("translator_error_banner")
                )
            }
        }

        // Rich Translation Result + Grammar Breakdown + Alternatives
        if (translationState is TranslationUiState.Success) {
            item {
                TranslationOutputCard(
                    result = translationState.result,
                    savedWordSurfaces = savedWordSurfaces,
                    speakingText = speakingText,
                    onSpeakJapanese = onSpeakJapanese,
                    onAddWord = { token ->
                        onAddWordFromTranslation(token, translationState.result)
                    }
                )
            }
        }

        // Translation History Header (Last 20 stored locally)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(
                            R.string.translator_history_title,
                            state.translationHistory.size
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (state.translationHistory.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("translator_clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.translator_history_clear),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (state.translationHistory.isEmpty()) {
            item {
                WashiCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.translator_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(
                items = state.translationHistory,
                key = { it.id }
            ) { historyItem ->
                val isCurrentlyDisplayed =
                    translationState is TranslationUiState.Success &&
                        translationState.result.id == historyItem.id

                WashiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("translator_history_${historyItem.id}"),
                    borderColor = if (isCurrentlyDisplayed) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    contentPadding = PaddingValues(16.dp),
                    onClick = {
                        inputText = historyItem.sourceText
                        direction = historyItem.direction
                        selectedTone = historyItem.tone
                        onSelectHistoryItem(historyItem)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            KotoBiPillBadge(
                                text = historyItem.direction.labelTr,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (historyItem.direction == TranslationDirection.TR_TO_JA) {
                                KotoBiPillBadge(
                                    text = historyItem.tone.jpTag,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = historyItem.sourceText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = historyItem.translatedText,
                        style = if (historyItem.direction == TranslationDirection.TR_TO_JA) {
                            JapaneseTextStyles.StoryBody.copy(fontWeight = FontWeight.Medium)
                        } else {
                            MaterialTheme.typography.titleMedium
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
