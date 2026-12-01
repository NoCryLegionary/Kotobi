package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CompanionChatMessage
import com.example.model.CompanionChatUiState
import com.example.model.CompanionEmotion
import com.example.model.CompanionMood
import com.example.model.CompanionTestPreset
import com.example.model.UserProgressState
import com.example.ui.theme.JapaneseTextStyles
import kotlin.math.roundToInt

@Composable
fun FloatingCompanionOverlay(
    state: UserProgressState,
    emotion: CompanionEmotion,
    isSpeaking: Boolean,
    chatUiState: CompanionChatUiState,
    lookAtX: Float,
    lookAtY: Float,
    bottomInsetDp: Float,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismissChatError: () -> Unit,
    onApplyDevPreset: (CompanionTestPreset) -> Unit,
    onSpeakJapanese: (String) -> Unit,
    onOpenWardrobe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var isMinimized by remember { mutableStateOf(false) }
    var isChatOpen by remember { mutableStateOf(false) }
    var dragTilt by remember { mutableFloatStateOf(0f) }
    var greetingTrigger by remember { mutableIntStateOf(0) }

    val avatarWidthDp = 148.dp
    val avatarHeightDp = 178.dp
    val miniSizeDp = 52.dp

    // Trigger subtle character bounce whenever a new companion reply arrives or mood changes
    LaunchedEffect(state.companionChatHistory.size, state.companionMood, emotion) {
        greetingTrigger++
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val marginPx = with(density) { 10.dp.toPx() }
        val bottomPaddingPx = with(density) { bottomInsetDp.dp.toPx() }

        val activeWidthPx = with(density) { (if (isMinimized) miniSizeDp else avatarWidthDp).toPx() }
        val activeHeightPx = with(density) { (if (isMinimized) miniSizeDp else avatarHeightDp).toPx() }

        val maxOffsetX = (containerWidthPx - activeWidthPx - marginPx).coerceAtLeast(marginPx)
        val maxOffsetY = (containerHeightPx - activeHeightPx - bottomPaddingPx - marginPx).coerceAtLeast(marginPx)

        var offsetX by remember { mutableFloatStateOf(-1f) }
        var offsetY by remember { mutableFloatStateOf(-1f) }

        // Anchor to bottom-right initially and keep clamped on rotation / size change
        LaunchedEffect(maxOffsetX, maxOffsetY, isMinimized) {
            if (offsetX < 0f || offsetY < 0f) {
                offsetX = maxOffsetX
                offsetY = maxOffsetY
            } else {
                offsetX = offsetX.coerceIn(marginPx, maxOffsetX)
                offsetY = offsetY.coerceIn(marginPx, maxOffsetY)
            }
        }

        val chatMaxHeight = (maxHeight * 0.56f).coerceIn(300.dp, 470.dp)

        // Interactive AI Chat Panel positioned calmly above the companion
        AnimatedVisibility(
            visible = isChatOpen && !isMinimized,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
                .padding(
                    start = 14.dp,
                    end = 14.dp,
                    bottom = (bottomInsetDp + 168f).dp
                )
                .widthIn(max = 460.dp)
                .heightIn(min = 280.dp, max = chatMaxHeight)
        ) {
            CompanionChatPanel(
                state = state,
                chatUiState = chatUiState,
                isSpeaking = isSpeaking,
                onDismiss = { isChatOpen = false },
                onSendMessage = onSendMessage,
                onClearChat = onClearChat,
                onDismissChatError = onDismissChatError,
                onApplyDevPreset = { preset ->
                    greetingTrigger++
                    onApplyDevPreset(preset)
                },
                onSpeakJapanese = onSpeakJapanese,
                onOpenWardrobe = {
                    isChatOpen = false
                    onOpenWardrobe()
                }
            )
        }

        if (isMinimized) {
            // Compact minimized floating avatar badge
            Surface(
                onClick = {
                    isMinimized = false
                    greetingTrigger++
                },
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .size(miniSizeDp)
                    .pointerInput(maxOffsetX, maxOffsetY) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxOffsetX)
                            offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, maxOffsetY)
                        }
                    }
                    .testTag("companion_minimized_fab"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Face,
                        contentDescription = stringResource(R.string.companion_expand_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        } else {
            // Transparent floating 3D companion container with floating Mood Badge above head
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .size(width = avatarWidthDp, height = avatarHeightDp)
                    .pointerInput(maxOffsetX, maxOffsetY) {
                        detectDragGestures(
                            onDragEnd = { dragTilt = 0f },
                            onDragCancel = { dragTilt = 0f },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxOffsetX)
                                offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, maxOffsetY)
                                // Quantized horizontal tilt to avoid spamming WebView JS bridge at 120Hz
                                val rawTilt = (dragAmount.x / 18f).coerceIn(-1f, 1f)
                                val quantized = (rawTilt * 6f).roundToInt() / 6f
                                if (quantized != dragTilt) {
                                    dragTilt = quantized
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                greetingTrigger++
                                isChatOpen = !isChatOpen
                            }
                        )
                    }
                    .testTag("floating_companion_container")
            ) {
                // 3D VRM Avatar with facial expression & TTS lip-sync
                VrmAvatarCanvas(
                    costumeId = state.selectedCostumeId,
                    lookAtX = lookAtX,
                    lookAtY = lookAtY,
                    dragTilt = dragTilt,
                    greetingTrigger = greetingTrigger,
                    emotion = emotion,
                    isSpeaking = isSpeaking,
                    isShowcaseMode = false,
                    interceptTouchesInWebView = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 24.dp)
                )

                // Mood Badge hovering right above Yuki
                CompanionMoodPill(
                    mood = state.companionMood,
                    poutDaysLeft = state.poutDaysLeft,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp, end = 20.dp)
                        .testTag("companion_floating_mood_badge")
                )

                // Subtle top-right minimize pill (48dp touch area)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    isChatOpen = false
                                    isMinimized = true
                                }
                            )
                        }
                        .testTag("companion_minimize_button"),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .padding(top = 2.dp, end = 2.dp)
                            .size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = stringResource(R.string.companion_minimize_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompanionMoodPill(
    mood: CompanionMood,
    poutDaysLeft: Int,
    modifier: Modifier = Modifier
) {
    val label = when (mood) {
        CompanionMood.POUTING -> stringResource(R.string.companion_mood_pouting_format, poutDaysLeft.coerceAtLeast(1))
        CompanionMood.NEUTRAL -> stringResource(R.string.companion_mood_neutral)
        CompanionMood.FLIRTY -> stringResource(R.string.companion_mood_flirty)
    }
    val containerColor = when (mood) {
        CompanionMood.POUTING -> MaterialTheme.colorScheme.errorContainer
        CompanionMood.NEUTRAL -> MaterialTheme.colorScheme.secondaryContainer
        CompanionMood.FLIRTY -> MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = when (mood) {
        CompanionMood.POUTING -> MaterialTheme.colorScheme.error
        CompanionMood.NEUTRAL -> MaterialTheme.colorScheme.secondary
        CompanionMood.FLIRTY -> MaterialTheme.colorScheme.primary
    }
    val borderColor = contentColor.copy(alpha = 0.35f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(contentColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompanionChatPanel(
    state: UserProgressState,
    chatUiState: CompanionChatUiState,
    isSpeaking: Boolean,
    onDismiss: () -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismissChatError: () -> Unit,
    onApplyDevPreset: (CompanionTestPreset) -> Unit,
    onSpeakJapanese: (String) -> Unit,
    onOpenWardrobe: () -> Unit
) {
    var draftText by rememberSaveable { mutableStateOf("") }
    var isDevBarExpanded by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val isLoading = chatUiState is CompanionChatUiState.Loading
    val messages = state.companionChatHistory

    LaunchedEffect(messages.size, isLoading) {
        val targetIndex = (messages.size + if (isLoading) 1 else 0).coerceAtLeast(1) - 1
        if (messages.isNotEmpty() || isLoading) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    fun submitDraft() {
        val text = draftText.trim()
        if (text.isNotEmpty() && !isLoading) {
            draftText = ""
            onSendMessage(text)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("companion_chat_panel"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header: Yuki + Mood + Daily AI Quota + Dev Test Bar toggle + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = stringResource(R.string.companion_short_name),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CompanionMoodPill(
                        mood = state.companionMood,
                        poutDaysLeft = state.poutDaysLeft
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Collapsible Developer Test Bar Toggle
                    IconButton(
                        onClick = { isDevBarExpanded = !isDevBarExpanded },
                        modifier = Modifier.testTag("companion_dev_bar_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Science,
                            contentDescription = stringResource(R.string.companion_dev_toggle_cd),
                            tint = if (isDevBarExpanded) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("companion_clear_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.companion_clear_chat_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("companion_close_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.settings_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Collapsible Developer Test Bar (1-tap Trip / Normal Day 4 / Flirty Day 14)
            AnimatedVisibility(
                visible = isDevBarExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("companion_dev_test_bar"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.companion_dev_title),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DevMoodPresetChip(
                                label = stringResource(R.string.companion_dev_trip),
                                selected = state.companionMood == CompanionMood.POUTING,
                                onClick = { onApplyDevPreset(CompanionTestPreset.TRIP_BROKEN) },
                                modifier = Modifier.testTag("dev_preset_trip")
                            )
                            DevMoodPresetChip(
                                label = stringResource(R.string.companion_dev_normal),
                                selected = state.companionMood == CompanionMood.NEUTRAL,
                                onClick = { onApplyDevPreset(CompanionTestPreset.NORMAL_DAY_4) },
                                modifier = Modifier.testTag("dev_preset_normal")
                            )
                            DevMoodPresetChip(
                                label = stringResource(R.string.companion_dev_flirty),
                                selected = state.companionMood == CompanionMood.FLIRTY,
                                onClick = { onApplyDevPreset(CompanionTestPreset.FLIRTY_DAY_14) },
                                modifier = Modifier.testTag("dev_preset_flirty")
                            )
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // Optional Error Banner
            AnimatedVisibility(visible = chatUiState is CompanionChatUiState.Error) {
                val errorMsg = (chatUiState as? CompanionChatUiState.Error)?.message.orEmpty()
                Surface(
                    onClick = onDismissChatError,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("companion_chat_error_banner"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = errorMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Scrollable Chat History (persists last 20 messages)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item(key = "empty_mood_welcome") {
                        MoodAwareEmptyBubble(state = state)
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.isUser) {
                            UserChatBubble(message = msg)
                        } else {
                            CompanionReplyBubble(
                                message = msg,
                                isSpeaking = isSpeaking,
                                onSpeak = { onSpeakJapanese(msg.japanesePhrase) }
                            )
                        }
                    }
                }

                if (isLoading) {
                    item(key = "companion_loading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.companion_typing),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Quick Reaction Chips powered by local companionEngine
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompanionQuickChip(
                    label = stringResource(R.string.companion_action_greet),
                    icon = Icons.Filled.WavingHand,
                    enabled = !isLoading,
                    onClick = { onSendMessage("Merhaba Yuki! Bugün nasılsın?") },
                    modifier = Modifier.testTag("companion_greet_chip")
                )
                CompanionQuickChip(
                    label = stringResource(R.string.companion_action_motivate),
                    icon = Icons.Filled.AutoAwesome,
                    enabled = !isLoading,
                    onClick = { onSendMessage("Bugünkü Japonca çalışmam için motivasyon verir misin?") },
                    modifier = Modifier.testTag("companion_motivate_chip")
                )
                CompanionQuickChip(
                    label = stringResource(
                        if (state.companionMood == CompanionMood.POUTING) {
                            R.string.companion_action_apologize
                        } else {
                            R.string.companion_action_word_tip
                        }
                    ),
                    icon = Icons.Filled.Face,
                    enabled = !isLoading,
                    onClick = {
                        if (state.companionMood == CompanionMood.POUTING) {
                            onSendMessage("Özür dilerim Yuki, bugün hedefimi tamamlayıp barışalım!")
                        } else {
                            onSendMessage("Bana seviyeme uygun yeni bir Japonca kelime öğretir misin?")
                        }
                    },
                    modifier = Modifier.testTag("companion_mood_reaction_chip")
                )
                CompanionQuickChip(
                    label = stringResource(R.string.companion_action_wardrobe),
                    icon = Icons.Filled.Checkroom,
                    isAccent = true,
                    onClick = onOpenWardrobe,
                    modifier = Modifier.testTag("companion_wardrobe_chip")
                )
            }

            // Bottom Message Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("companion_chat_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.companion_input_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    textStyle = MaterialTheme.typography.bodySmall,
                    singleLine = true,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitDraft() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    )
                )

                val canSend = draftText.trim().isNotEmpty() && !isLoading
                Surface(
                    onClick = { submitDraft() },
                    enabled = canSend,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("companion_send_button"),
                    shape = CircleShape,
                    color = if (canSend) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.companion_send_cd),
                            tint = if (canSend) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodAwareEmptyBubble(state: UserProgressState) {
    val welcomeText = when (state.companionMood) {
        CompanionMood.POUTING -> stringResource(
            R.string.companion_empty_pouting,
            state.poutDaysLeft.coerceAtLeast(1)
        )
        CompanionMood.NEUTRAL -> stringResource(
            R.string.companion_empty_neutral,
            state.selectedLevel.code
        )
        CompanionMood.FLIRTY -> stringResource(
            R.string.companion_empty_flirty,
            state.streakDays
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = welcomeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Bugün ${state.formattedStudiedTime} / ${state.formattedGoalTime} dk • ${state.streakDays} gün seri",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun UserChatBubble(message: CompanionChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 280.dp),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Text(
                text = message.reply,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun CompanionReplyBubble(
    message: CompanionChatMessage,
    isSpeaking: Boolean,
    onSpeak: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = message.reply,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (message.japanesePhrase.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = message.japanesePhrase,
                                    style = JapaneseTextStyles.SubtleLabel.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (message.turkishHint.isNotBlank()) {
                                    Text(
                                        text = message.turkishHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                onClick = onSpeak,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("companion_msg_listen_${message.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSpeaking) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = stringResource(R.string.companion_listen_cd),
                                        tint = if (isSpeaking) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.companion_listen_label),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSpeaking) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevMoodPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompanionQuickChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isAccent: Boolean = false
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(12.dp),
        color = if (isAccent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isAccent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (isAccent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
