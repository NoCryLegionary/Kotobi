package com.example.ui.screens.translator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AlternativeExpression
import com.example.model.GrammarTagType
import com.example.model.TranslationDirection
import com.example.model.TranslationResult
import com.example.model.TranslationTokenAnalysis
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.WashiCard
import com.example.ui.theme.JapaneseTextStyles
import com.example.ui.theme.NotoSansJpFontFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslationOutputCard(
    result: TranslationResult,
    savedWordSurfaces: Set<String>,
    speakingText: String?,
    onSpeakJapanese: (String) -> Unit,
    onAddWord: (TranslationTokenAnalysis) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    var copiedMain by remember(result.id) { mutableStateOf(false) }

    LaunchedEffect(copiedMain) {
        if (copiedMain) {
            delay(1800L)
            copiedMain = false
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Primary Rich Translation Result Card
        WashiCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("translator_output_card"),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                KotoBiPillBadge(
                    text = stringResource(R.string.translator_result_label),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )

                if (result.direction == TranslationDirection.TR_TO_JA) {
                    KotoBiPillBadge(
                        text = "${result.tone.labelTr} • ${result.tone.jpTag}",
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    KotoBiPillBadge(
                        text = result.direction.labelTr,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (result.direction == TranslationDirection.TR_TO_JA) {
                // Japanese output: Kanji + Furigana above + Romaji below
                RubyJapaneseSentence(
                    result = result,
                    isPrimary = true
                )
            } else {
                // Turkish output prominently + Japanese Kanji/Furigana/Romaji reference
                Text(
                    text = result.turkishText,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.translator_japanese_reference),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                RubyJapaneseSentence(
                    result = result,
                    isPrimary = false
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            // Listen & Copy action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isSpeakingMain = speakingText == result.japaneseText
                Surface(
                    onClick = { onSpeakJapanese(result.japaneseText) },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("translator_output_speak"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSpeakingMain) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSpeakingMain) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.translator_listen),
                            tint = if (isSpeakingMain) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.translator_listen),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSpeakingMain) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }

                Surface(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(result.translatedText))
                        copiedMain = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("translator_output_copy"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (copiedMain) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        1.dp,
                        if (copiedMain) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (copiedMain) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.translator_copy),
                            tint = if (copiedMain) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (copiedMain) {
                                stringResource(R.string.translator_copied)
                            } else {
                                stringResource(R.string.translator_copy)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (copiedMain) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        // 2. Sentence Analysis (Grammar Breakdown)
        val analyzableTokens = remember(result.breakdown) {
            result.breakdown.filter { !it.isPunctuation && it.surface.isNotBlank() }
        }
        if (analyzableTokens.isNotEmpty()) {
            WashiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("translator_grammar_breakdown_card"),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Psychology,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.translator_analysis_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.translator_analysis_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    analyzableTokens.forEachIndexed { idx, token ->
                        val isSaved = savedWordSurfaces.contains(token.surface)
                        GrammarTokenRow(
                            index = idx,
                            token = token,
                            isSaved = isSaved,
                            isSpeaking = speakingText == token.surface,
                            onSpeak = { onSpeakJapanese(token.surface) },
                            onSave = { onAddWord(token) }
                        )
                    }
                }
            }
        }

        // 3. Alternative Natural Japanese Expressions
        if (result.alternatives.isNotEmpty()) {
            WashiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("translator_alternatives_card"),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.translator_alternatives_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.translator_alternatives_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    result.alternatives.forEachIndexed { idx, alt ->
                        AlternativeExpressionItem(
                            index = idx,
                            alternative = alt,
                            isSpeaking = speakingText == alt.japanese,
                            onSpeak = { onSpeakJapanese(alt.japanese) },
                            onCopy = { clipboardManager.setText(AnnotatedString(alt.japanese)) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RubyJapaneseSentence(
    result: TranslationResult,
    isPrimary: Boolean
) {
    val mainSize = if (isPrimary) 24.sp else 19.sp
    val mainLineHeight = if (isPrimary) 32.sp else 26.sp
    val rubySize = if (isPrimary) 11.5.sp else 10.sp

    if (result.breakdown.isNotEmpty()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            result.breakdown.forEach { token ->
                val hasRuby = !token.isPunctuation &&
                    token.reading.isNotBlank() &&
                    token.reading != token.surface
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 1.dp)
                ) {
                    Text(
                        text = if (hasRuby) token.reading else " ",
                        fontFamily = NotoSansJpFontFamily,
                        fontSize = rubySize,
                        lineHeight = (rubySize.value + 3f).sp,
                        color = if (hasRuby) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = token.surface,
                        fontFamily = NotoSansJpFontFamily,
                        fontWeight = if (isPrimary) FontWeight.Medium else FontWeight.Normal,
                        fontSize = mainSize,
                        lineHeight = mainLineHeight,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        if (result.japaneseReading.isNotBlank() && result.japaneseReading != result.japaneseText) {
            Text(
                text = result.japaneseReading,
                style = JapaneseTextStyles.Furigana,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
        }
        Text(
            text = result.japaneseText,
            style = if (isPrimary) JapaneseTextStyles.CardWord else JapaneseTextStyles.StoryBody,
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    if (result.japaneseRomaji.isNotBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = result.japaneseRomaji,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GrammarTokenRow(
    index: Int,
    token: TranslationTokenAnalysis,
    isSaved: Boolean,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onSave: () -> Unit
) {
    val (tagBg, tagFg) = grammarTagColors(token.tagType)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("translator_token_row_$index"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            1.dp,
            if (token.tagType == GrammarTagType.PARTICLE) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top row: Japanese token + colored grammar tag + listen + save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tagBg
                    ) {
                        Text(
                            text = token.surface,
                            fontFamily = NotoSansJpFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = tagFg,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        KotoBiPillBadge(
                            text = token.tagType.labelTr,
                            containerColor = tagBg,
                            contentColor = tagFg
                        )
                        val readingLine = buildString {
                            if (token.reading.isNotBlank() && token.reading != token.surface) {
                                append(token.reading)
                            }
                            if (token.romaji.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(token.romaji)
                            }
                        }
                        if (readingLine.isNotEmpty()) {
                            Text(
                                text = readingLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("translator_token_speak_$index")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.vocab_speak_word_cd),
                            tint = if (isSpeaking) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Surface(
                        onClick = { if (!isSaved) onSave() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("translator_token_save_$index"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSaved) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSaved) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSaved) {
                                    Icons.Filled.BookmarkAdded
                                } else {
                                    Icons.Outlined.BookmarkAdd
                                },
                                contentDescription = null,
                                tint = if (isSaved) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isSaved) {
                                    stringResource(R.string.translator_word_saved)
                                } else {
                                    stringResource(R.string.translator_add_word)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isSaved) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            // Meaning & grammatical role explanation
            if (token.meaningTr.isNotBlank()) {
                Text(
                    text = token.meaningTr,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (token.grammarRoleTr.isNotBlank()) {
                Text(
                    text = token.grammarRoleTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AlternativeExpressionItem(
    index: Int,
    alternative: AlternativeExpression,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    var copied by remember(alternative.japanese) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500L)
            copied = false
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("translator_alternative_$index"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (alternative.reading.isNotBlank() && alternative.reading != alternative.japanese) {
                        Text(
                            text = alternative.reading,
                            style = JapaneseTextStyles.Furigana,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = alternative.japanese,
                        style = JapaneseTextStyles.StoryBody.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (alternative.romaji.isNotBlank()) {
                        Text(
                            text = alternative.romaji,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("translator_alt_speak_$index")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.translator_listen),
                            tint = if (isSpeaking) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            onCopy()
                            copied = true
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("translator_alt_copy_$index")
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.translator_copy),
                            tint = if (copied) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (alternative.nuanceTr.isNotBlank()) {
                Text(
                    text = alternative.nuanceTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun grammarTagColors(tagType: GrammarTagType): Pair<Color, Color> {
    return when (tagType) {
        GrammarTagType.PARTICLE ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        GrammarTagType.VERB ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
        GrammarTagType.ADJECTIVE ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        GrammarTagType.NOUN ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurface
        GrammarTagType.ADVERB ->
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f) to MaterialTheme.colorScheme.tertiary
        GrammarTagType.AUXILIARY ->
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f) to MaterialTheme.colorScheme.onSecondaryContainer
        GrammarTagType.CONJUNCTION ->
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) to MaterialTheme.colorScheme.onPrimaryContainer
        else ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
}
