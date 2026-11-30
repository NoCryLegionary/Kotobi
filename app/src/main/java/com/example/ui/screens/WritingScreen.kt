package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WritingContent
import com.example.model.BrushSizeOption
import com.example.model.InkColorOption
import com.example.model.JlptLevel
import com.example.model.StudyTimerStatus
import com.example.model.UserProgressState
import com.example.model.WritingCharacter
import com.example.model.WritingEvaluationUiState
import com.example.model.WritingMode
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.LiveStudyTimerBadge
import com.example.ui.components.WashiCard
import com.example.ui.components.WashiPageHeader
import com.example.ui.screens.vocab.SpeakPillButton
import com.example.ui.screens.writing.DrawnStroke
import com.example.ui.screens.writing.HandwritingBitmapRenderer
import com.example.ui.screens.writing.WritingEvaluationCard
import com.example.ui.theme.JapaneseTextStyles
import com.example.ui.theme.NotoSansJpFontFamily
import com.example.ui.theme.SumiInkBlack
import com.example.ui.theme.SumiInkDarkBrown

@Composable
fun WritingScreen(
    state: UserProgressState,
    timerStatus: StudyTimerStatus,
    speakingText: String?,
    evaluationState: WritingEvaluationUiState,
    onSelectLevel: (JlptLevel) -> Unit,
    onMarkCharacterPracticed: (WritingCharacter) -> Unit,
    onEvaluateDrawing: (Bitmap, WritingCharacter, Int) -> Unit,
    onClearEvaluation: () -> Unit,
    onSpeakJapanese: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMode by remember { mutableStateOf(WritingMode.KANJI) }
    val characters = remember(selectedMode, state.selectedLevel) {
        WritingContent.charactersFor(selectedMode, state.selectedLevel)
    }
    var selectedChar by remember(characters) { mutableStateOf(characters.first()) }

    var showGuide by remember { mutableStateOf(true) }
    var brushSize by remember { mutableStateOf(BrushSizeOption.MEDIUM) }
    var inkOption by remember { mutableStateOf(InkColorOption.BLACK) }

    val strokes = remember(selectedChar.id) { mutableStateListOf<DrawnStroke>() }
    var activePoints by remember(selectedChar.id) { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(512, 512)) }
    var showEmptyHint by remember(selectedChar.id) { mutableStateOf(false) }

    LaunchedEffect(selectedChar.id) {
        onClearEvaluation()
    }

    val activeInkColor = when (inkOption) {
        InkColorOption.BLACK -> SumiInkBlack
        InkColorOption.DARK_BROWN -> SumiInkDarkBrown
    }
    val guideLineColor = MaterialTheme.colorScheme.outlineVariant
    val isPracticed = selectedChar.id in state.practicedCharacterIds
    val isEvaluating = evaluationState is WritingEvaluationUiState.Loading

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("writing_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        WashiPageHeader(
            title = stringResource(R.string.writing_title),
            subtitle = stringResource(R.string.writing_subtitle),
            japaneseAccent = "書き練習",
            trailing = {
                LiveStudyTimerBadge(
                    formattedTime = state.formattedStudiedTime,
                    timerStatus = timerStatus
                )
            }
        )

        // 1. Mode Selector: Hiragana / Katakana / Kanji
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WritingMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val bg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "mode_bg_${mode.name}"
                )
                val fg by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "mode_fg_${mode.name}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable { selectedMode = mode }
                        .testTag("writing_mode_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.labelTr,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = fg
                    )
                }
            }
        }

        // 2. JLPT N5-N1 Filter (active when Kanji mode is selected)
        AnimatedVisibility(visible = selectedMode == WritingMode.KANJI) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                JlptLevel.entries.forEach { level ->
                    val isSelected = level == state.selectedLevel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable { onSelectLevel(level) }
                            .testTag("writing_jlpt_${level.code.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = level.code,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }

        // 3. Scrollable Character Selector Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            characters.forEach { item ->
                val selected = item.id == selectedChar.id
                val done = item.id in state.practicedCharacterIds

                Surface(
                    onClick = { selectedChar = item },
                    modifier = Modifier
                        .size(56.dp)
                        .testTag("writing_char_${item.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        selected -> MaterialTheme.colorScheme.primary
                        done -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            selected -> MaterialTheme.colorScheme.primary
                            done -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = item.character,
                            style = JapaneseTextStyles.CardWord,
                            color = when {
                                selected -> MaterialTheme.colorScheme.onPrimary
                                done -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
        }

        // 4. Target Character Detail Card (Anlam, On'yomi, Kun'yomi, Vuruş Sayısı, TTS)
        CharacterInfoCard(
            character = selectedChar,
            drawnStrokeCount = strokes.size,
            isPracticed = isPracticed,
            isSpeaking = speakingText == selectedChar.character || speakingText == selectedChar.reading,
            onSpeak = { onSpeakJapanese(selectedChar.character) }
        )

        // 5. Square Japanese Notebook Canvas (Mouse & Touch Pointer Events + Dashed Crosshair + Trace)
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(24.dp)
                    )
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(selectedChar.id, brushSize, activeInkColor) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            showEmptyHint = false
                            val currentPoints = mutableListOf(down.position)
                            activePoints = currentPoints.toList()

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (change.pressed) {
                                    change.consume()
                                    val pos = change.position
                                    if (pos.x in 0f..size.width.toFloat() &&
                                        pos.y in 0f..size.height.toFloat()
                                    ) {
                                        currentPoints.add(pos)
                                        activePoints = currentPoints.toList()
                                    }
                                } else {
                                    break
                                }
                            }

                            if (currentPoints.isNotEmpty()) {
                                strokes.add(
                                    DrawnStroke(
                                        points = currentPoints.toList(),
                                        color = activeInkColor,
                                        widthPx = brushSize.strokeWidthPx
                                    )
                                )
                                activePoints = emptyList()
                            }
                        }
                    }
                    .testTag("writing_canvas"),
                contentAlignment = Alignment.Center
            ) {
                // Faint Trace Guide
                if (showGuide) {
                    Text(
                        text = selectedChar.character,
                        fontFamily = NotoSansJpFontFamily,
                        fontSize = 196.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
                    )
                }

                if (strokes.isEmpty() && activePoints.isEmpty()) {
                    Text(
                        text = stringResource(R.string.writing_canvas_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                    val margin = 20f

                    // Subtle inner square notebook border
                    drawRoundRect(
                        color = guideLineColor.copy(alpha = 0.55f),
                        topLeft = Offset(margin, margin),
                        size = Size(size.width - margin * 2, size.height - margin * 2),
                        cornerRadius = CornerRadius(24f, 24f),
                        style = Stroke(width = 1.5f)
                    )

                    // Traditional Japanese notebook dashed crosshair (+)
                    drawLine(
                        color = guideLineColor,
                        start = Offset(size.width / 2f, margin),
                        end = Offset(size.width / 2f, size.height - margin),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                    drawLine(
                        color = guideLineColor,
                        start = Offset(margin, size.height / 2f),
                        end = Offset(size.width - margin, size.height / 2f),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )

                    fun drawStrokePath(points: List<Offset>, color: Color, widthPx: Float) {
                        if (points.size == 1) {
                            drawCircle(
                                color = color,
                                radius = widthPx / 2f,
                                center = points.first()
                            )
                        } else if (points.size > 1) {
                            val path = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) {
                                    lineTo(points[i].x, points[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(
                                    width = widthPx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    strokes.forEach { stroke ->
                        drawStrokePath(stroke.points, stroke.color, stroke.widthPx)
                    }
                    if (activePoints.isNotEmpty()) {
                        drawStrokePath(activePoints, activeInkColor, brushSize.strokeWidthPx)
                    }
                }
            }
        }

        // 6. Calligraphy Toolbar Card: Brush thickness, Ink color, Trace toggle, Undo, Clear
        CalligraphyToolbarCard(
            brushSize = brushSize,
            inkOption = inkOption,
            showGuide = showGuide,
            canUndo = strokes.isNotEmpty(),
            onSelectBrush = { brushSize = it },
            onSelectInk = { inkOption = it },
            onToggleGuide = { showGuide = !showGuide },
            onUndo = {
                if (strokes.isNotEmpty()) {
                    strokes.removeAt(strokes.lastIndex)
                }
            },
            onClear = {
                strokes.clear()
                activePoints = emptyList()
                showEmptyHint = false
                onClearEvaluation()
            }
        )

        if (showEmptyHint) {
            Text(
                text = stringResource(R.string.writing_draw_first_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        // 7. Primary Gemini Vision Evaluation Button + Manual Practice Save
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    if (strokes.isEmpty()) {
                        showEmptyHint = true
                    } else {
                        showEmptyHint = false
                        val bitmap = HandwritingBitmapRenderer.renderToBitmap(
                            strokes = strokes.toList(),
                            canvasSize = canvasSize
                        )
                        onEvaluateDrawing(bitmap, selectedChar, strokes.size)
                    }
                },
                enabled = !isEvaluating,
                modifier = Modifier
                    .weight(1.4f)
                    .height(52.dp)
                    .testTag("writing_check_drawing_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.writing_check_drawing_cta),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = { onMarkCharacterPracticed(selectedChar) },
                modifier = Modifier
                    .weight(0.85f)
                    .height(52.dp)
                    .testTag("writing_complete_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (isPracticed) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isPracticed) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    contentColor = if (isPracticed) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                ),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isPracticed) "Kaydedildi" else "Kaydet",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }

        // 8. Gemini Vision Evaluation Result
        WritingEvaluationCard(evaluationState = evaluationState)

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun CharacterInfoCard(
    character: WritingCharacter,
    drawnStrokeCount: Int,
    isPracticed: Boolean,
    isSpeaking: Boolean,
    onSpeak: () -> Unit
) {
    WashiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("writing_character_info_card"),
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = character.character,
                        style = JapaneseTextStyles.HeroWord,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = character.meaningTr,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = character.romaji,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            SpeakPillButton(
                label = stringResource(R.string.vocab_listen_word),
                contentDescription = stringResource(R.string.vocab_speak_word_cd),
                isSpeaking = isSpeaking,
                onClick = onSpeak,
                compact = true,
                modifier = Modifier.testTag("writing_speak_button")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // Metadata Grid: On'yomi, Kun'yomi, Stroke count
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (character.mode == WritingMode.KANJI) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.writing_onyomi_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = character.onyomi,
                        style = JapaneseTextStyles.Furigana,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.writing_kunyomi_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = character.kunyomi,
                        style = JapaneseTextStyles.Furigana,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            } else {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.writing_romaji_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${character.mode.labelTr} • ${character.romaji}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                KotoBiPillBadge(
                    text = stringResource(
                        R.string.writing_drawn_strokes_format,
                        drawnStrokeCount,
                        character.strokes
                    ),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                if (isPracticed) {
                    Spacer(modifier = Modifier.height(6.dp))
                    KotoBiPillBadge(
                        text = stringResource(R.string.writing_completed_badge),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Filled.CheckCircle
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalligraphyToolbarCard(
    brushSize: BrushSizeOption,
    inkOption: InkColorOption,
    showGuide: Boolean,
    canUndo: Boolean,
    onSelectBrush: (BrushSizeOption) -> Unit,
    onSelectInk: (InkColorOption) -> Unit,
    onToggleGuide: () -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit
) {
    WashiCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("writing_toolbar_card"),
        contentPadding = PaddingValues(16.dp)
    ) {
        // Row 1: Brush Thickness + Ink Color Swatches (wraps cleanly on compact mobile screens)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Brush size selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.writing_brush_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BrushSizeOption.entries.forEach { option ->
                        val selected = option == brushSize
                        Surface(
                            onClick = { onSelectBrush(option) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("brush_size_${option.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                val dotSize = when (option) {
                                    BrushSizeOption.FINE -> 6.dp
                                    BrushSizeOption.MEDIUM -> 9.dp
                                    BrushSizeOption.BOLD -> 13.dp
                                }
                                Box(
                                    modifier = Modifier
                                        .size(dotSize)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                )
                                Text(
                                    text = option.labelTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Ink color swatches (Black / Dark Brown)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.writing_ink_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InkColorOption.entries.forEach { option ->
                        val selected = option == inkOption
                        val swatchColor = when (option) {
                            InkColorOption.BLACK -> SumiInkBlack
                            InkColorOption.DARK_BROWN -> SumiInkDarkBrown
                        }
                        Surface(
                            onClick = { onSelectInk(option) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("ink_color_${option.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(5.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // Row 2: Trace toggle, Undo, Clear
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onToggleGuide,
                modifier = Modifier
                    .weight(1.35f)
                    .height(46.dp)
                    .testTag("writing_guide_toggle"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (showGuide) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (showGuide) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (showGuide) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                ),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = if (showGuide) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showGuide) {
                            stringResource(R.string.writing_guide_hide)
                        } else {
                            stringResource(R.string.writing_guide_show)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

            OutlinedButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier
                    .weight(0.85f)
                    .height(46.dp)
                    .testTag("writing_undo_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = stringResource(R.string.writing_undo),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.writing_undo),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onClear,
                enabled = canUndo,
                modifier = Modifier
                    .weight(0.85f)
                    .height(46.dp)
                    .testTag("writing_clear_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.writing_clear),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.writing_clear),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
