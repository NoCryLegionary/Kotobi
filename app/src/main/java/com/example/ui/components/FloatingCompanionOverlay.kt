package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CompanionChatUiState
import com.example.model.CompanionEmotion
import com.example.model.CompanionQuickReply
import com.example.model.CompanionReplyPayload
import com.example.model.CompanionTestPreset
import com.example.model.UserProgressState
import com.example.model.VrmPoseMode
import com.example.ui.theme.JapaneseTextStyles
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class RoamPhase {
    IDLE,
    WALKING,
    HOPPING_TO_PERCH,
    PERCHED
}

private const val MULTI_TAP_WINDOW_MS = 350L
private const val SINGLE_TAP_BUBBLE_MS = 3_200L

@Composable
fun FloatingCompanionOverlay(
    state: UserProgressState,
    emotion: CompanionEmotion,
    isSpeaking: Boolean,
    chatUiState: CompanionChatUiState,
    quickReplies: List<CompanionQuickReply>,
    openingGreeting: CompanionReplyPayload,
    onRequestTapGreeting: () -> CompanionReplyPayload,
    lookAtX: Float,
    lookAtY: Float,
    bottomInsetDp: Float,
    logoPerchBounds: Rect?,
    externalOpenChatNonce: Int,
    externalDismissedFromOverlayNonce: Int,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismissChatError: () -> Unit,
    onApplyDevPreset: (CompanionTestPreset) -> Unit,
    onSpeakJapanese: (String) -> Unit,
    onOpenWardrobe: () -> Unit,
    onTripleTapReturnHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    var isMinimized by remember { mutableStateOf(false) }
    var isReturnedToApp by remember { mutableStateOf(false) }
    var isChatOpen by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }

    var dragTilt by remember { mutableFloatStateOf(0f) }
    var walkFacing by remember { mutableFloatStateOf(0f) }
    var poseMode by remember { mutableStateOf(VrmPoseMode.IDLE) }
    var roamPhase by remember { mutableStateOf(RoamPhase.IDLE) }
    var roamLookOffsetX by remember { mutableFloatStateOf(0f) }
    var roamLookOffsetY by remember { mutableFloatStateOf(0f) }

    var greetingTrigger by remember { mutableIntStateOf(0) }
    var waveTrigger by remember { mutableIntStateOf(0) }
    var manualPerchRequestNonce by remember { mutableIntStateOf(0) }

    var tapSpeechBubble by remember { mutableStateOf<CompanionReplyPayload?>(null) }
    var tapBubbleJob by remember { mutableStateOf<Job?>(null) }

    // 1 / 2 / 3 tap detector state (350ms window)
    var pendingTapCount by remember { mutableIntStateOf(0) }
    var tapWindowJob by remember { mutableStateOf<Job?>(null) }

    // Cheerful jump + shrink pop-out animation on 3 taps
    val popScale = remember { Animatable(1f) }
    val popJumpOffsetY = remember { Animatable(0f) }
    var isPlayingPopOut by remember { mutableStateOf(false) }

    val latestLogoBounds by rememberUpdatedState(logoPerchBounds)
    val latestOnRequestTapGreeting by rememberUpdatedState(onRequestTapGreeting)
    val latestOnSpeakJapanese by rememberUpdatedState(onSpeakJapanese)
    val latestOnTripleTapReturnHome by rememberUpdatedState(onTripleTapReturnHome)

    val avatarWidthDp = 168.dp
    val avatarHeightDp = 280.dp
    val miniSizeDp = 52.dp

    // Trigger subtle character bounce whenever a new companion reply arrives or mood changes
    LaunchedEffect(state.companionChatHistory.size, state.companionMood, emotion) {
        greetingTrigger++
    }

    // Handle Android Overlay -> KotoBi app actions
    LaunchedEffect(externalOpenChatNonce) {
        if (externalOpenChatNonce > 0) {
            isReturnedToApp = false
            isMinimized = false
            isChatOpen = true
            greetingTrigger++
        }
    }

    LaunchedEffect(externalDismissedFromOverlayNonce) {
        if (externalDismissedFromOverlayNonce > 0) {
            isChatOpen = false
            isReturnedToApp = true
            poseMode = VrmPoseMode.IDLE
            roamPhase = RoamPhase.IDLE
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val marginPx = with(density) { 10.dp.toPx() }
        val bottomPaddingPx = with(density) { bottomInsetDp.dp.toPx() }
        val perchSnapRadiusPx = with(density) { 115.dp.toPx() }
        val hopArcPx = with(density) { 42.dp.toPx() }
        val popJumpPx = with(density) { 36.dp.toPx() }

        val activeWidthPx = with(density) { (if (isMinimized) miniSizeDp else avatarWidthDp).toPx() }
        val activeHeightPx = with(density) { (if (isMinimized) miniSizeDp else avatarHeightDp).toPx() }

        val maxOffsetX = (containerWidthPx - activeWidthPx - marginPx).coerceAtLeast(marginPx)
        val maxOffsetY = (containerHeightPx - activeHeightPx - bottomPaddingPx - marginPx).coerceAtLeast(marginPx)
        val minOffsetY = marginPx * 0.25f

        var offsetX by remember { mutableFloatStateOf(-1f) }
        var offsetY by remember { mutableFloatStateOf(-1f) }
        var nextPerchEligibleAtMs by remember {
            mutableLongStateOf(System.currentTimeMillis() + Random.nextLong(15_000L, 25_000L))
        }

        // Helper to compute exact top-edge perch coordinates on the Kotobi logo
        fun computePerchPosition(bounds: Rect?): Pair<Float, Float>? {
            if (bounds == null) return null
            if (bounds.width < 12f || bounds.height < 12f) return null
            if (bounds.bottom <= 0f || bounds.top >= containerHeightPx - activeHeightPx * 0.4f) return null
            val targetX = (bounds.center.x - activeWidthPx * 0.5f).coerceIn(marginPx, maxOffsetX)
            // Position Yuki's seated hips directly on the Kotobi logo's top border with swinging feet visible below
            val targetY = (bounds.top - activeHeightPx * 0.58f).coerceIn(minOffsetY, maxOffsetY)
            return targetX to targetY
        }

        // Anchor to bottom-right initially and keep clamped on rotation / size change
        LaunchedEffect(maxOffsetX, maxOffsetY, isMinimized) {
            if (offsetX < 0f || offsetY < 0f) {
                offsetX = maxOffsetX
                offsetY = maxOffsetY
            } else if (roamPhase != RoamPhase.PERCHED) {
                offsetX = offsetX.coerceIn(marginPx, maxOffsetX)
                offsetY = offsetY.coerceIn(minOffsetY, maxOffsetY)
            }
        }

        // Keep Yuki aligned if the Kotobi logo shifts slightly while she is perched on it
        LaunchedEffect(logoPerchBounds, roamPhase, isDragging) {
            if (roamPhase == RoamPhase.PERCHED && !isDragging) {
                val perchPos = computePerchPosition(logoPerchBounds)
                if (perchPos != null) {
                    offsetX = perchPos.first
                    offsetY = perchPos.second
                } else {
                    // Logo scrolled or disappeared -> smoothly stand up
                    roamPhase = RoamPhase.IDLE
                    poseMode = VrmPoseMode.IDLE
                }
            }
        }

        // Manual perch triggered when user drags & drops Yuki near the Kotobi logo
        LaunchedEffect(manualPerchRequestNonce) {
            if (manualPerchRequestNonce == 0) return@LaunchedEffect
            val perchPos = computePerchPosition(latestLogoBounds) ?: return@LaunchedEffect
            roamPhase = RoamPhase.HOPPING_TO_PERCH
            poseMode = VrmPoseMode.IDLE
            walkFacing = 0f
            dragTilt = 0f

            val startX = offsetX
            val startY = offsetY
            val durationMs = 420L
            val startTime = System.currentTimeMillis()
            while (isActive && !isDragging) {
                val t = ((System.currentTimeMillis() - startTime).toFloat() / durationMs).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                offsetX = startX + (perchPos.first - startX) * eased
                offsetY = startY + (perchPos.second - startY) * eased - kotlin.math.sin(t * Math.PI).toFloat() * (hopArcPx * 0.55f)
                if (t >= 1f) break
                delay(16L)
            }
            if (!isDragging && isActive) {
                offsetX = perchPos.first
                offsetY = perchPos.second
                roamPhase = RoamPhase.PERCHED
                poseMode = VrmPoseMode.SIT_SWING
                waveTrigger++
                // Stay perched 12-20 seconds unless dragged away
                val sitDurationMs = Random.nextLong(12_000L, 20_000L)
                val sitStart = System.currentTimeMillis()
                while (isActive && roamPhase == RoamPhase.PERCHED && !isDragging) {
                    if (System.currentTimeMillis() - sitStart >= sitDurationMs) break
                    delay(200L)
                }
                if (isActive && roamPhase == RoamPhase.PERCHED && !isDragging) {
                    roamPhase = RoamPhase.IDLE
                    poseMode = VrmPoseMode.IDLE
                    nextPerchEligibleAtMs = System.currentTimeMillis() + Random.nextLong(15_000L, 25_000L)
                }
            }
        }

        // Autonomous Roaming & Periodic Kotobi Logo Perching Loop
        LaunchedEffect(
            state.autonomousRoamingEnabled,
            isMinimized,
            isReturnedToApp,
            isChatOpen,
            isDragging,
            isPlayingPopOut,
            maxOffsetX,
            maxOffsetY
        ) {
            if (!state.autonomousRoamingEnabled || isMinimized || isReturnedToApp || isChatOpen || isDragging || isPlayingPopOut) {
                if (roamPhase != RoamPhase.PERCHED || isDragging || isMinimized || isReturnedToApp) {
                    poseMode = if (roamPhase == RoamPhase.PERCHED && isChatOpen) VrmPoseMode.SIT_SWING else VrmPoseMode.IDLE
                    if (!isDragging) {
                        walkFacing = 0f
                        dragTilt = 0f
                    }
                    roamLookOffsetX = 0f
                    roamLookOffsetY = 0f
                }
                return@LaunchedEffect
            }

            // Wait until initial bottom-right anchor is settled
            while (offsetX < 0f || offsetY < 0f) {
                delay(50L)
            }

            while (isActive) {
                // If already perched from a manual drop, wait until manual perch completes
                if (roamPhase == RoamPhase.PERCHED || roamPhase == RoamPhase.HOPPING_TO_PERCH) {
                    delay(250L)
                    continue
                }

                // 1. Check whether it's time to hop up onto the Kotobi logo (every 15-25s)
                val nowMs = System.currentTimeMillis()
                val perchTarget = if (nowMs >= nextPerchEligibleAtMs) computePerchPosition(latestLogoBounds) else null

                if (perchTarget != null) {
                    roamPhase = RoamPhase.HOPPING_TO_PERCH
                    poseMode = VrmPoseMode.WALK
                    val startX = offsetX
                    val startY = offsetY
                    val dx = perchTarget.first - startX
                    walkFacing = if (dx >= 0f) 0.55f else -0.55f
                    dragTilt = if (dx >= 0f) 0.35f else -0.35f

                    val hopDurationMs = 760L
                    val hopStart = System.currentTimeMillis()
                    while (isActive) {
                        val t = ((System.currentTimeMillis() - hopStart).toFloat() / hopDurationMs).coerceIn(0f, 1f)
                        val eased = if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f) * (-2f * t + 2f) / 2f
                        offsetX = startX + (perchTarget.first - startX) * eased
                        offsetY = startY + (perchTarget.second - startY) * eased -
                            kotlin.math.sin(t * Math.PI).toFloat() * hopArcPx
                        if (t >= 1f) break
                        delay(16L)
                    }

                    // Land softly on the logo top edge and start swinging legs!
                    offsetX = perchTarget.first
                    offsetY = perchTarget.second
                    walkFacing = 0f
                    dragTilt = 0f
                    roamPhase = RoamPhase.PERCHED
                    poseMode = VrmPoseMode.SIT_SWING
                    greetingTrigger++

                    val sitDurationMs = Random.nextLong(12_000L, 20_000L)
                    val sitStart = System.currentTimeMillis()
                    while (isActive && roamPhase == RoamPhase.PERCHED) {
                        if (System.currentTimeMillis() - sitStart >= sitDurationMs) break
                        delay(200L)
                    }

                    // Hop down gracefully to a bottom-side position and resume roaming
                    if (isActive && roamPhase == RoamPhase.PERCHED) {
                        roamPhase = RoamPhase.WALKING
                        poseMode = VrmPoseMode.WALK
                        val downStartX = offsetX
                        val downStartY = offsetY
                        val landX = if (Random.nextBoolean()) {
                            marginPx + Random.nextFloat() * ((maxOffsetX - marginPx) * 0.35f).coerceAtLeast(1f)
                        } else {
                            maxOffsetX - Random.nextFloat() * ((maxOffsetX - marginPx) * 0.35f).coerceAtLeast(1f)
                        }.coerceIn(marginPx, maxOffsetX)
                        val landY = (maxOffsetY - Random.nextFloat() * with(density) { 48.dp.toPx() })
                            .coerceIn(minOffsetY, maxOffsetY)
                        val downDurationMs = 820L
                        val downStart = System.currentTimeMillis()
                        walkFacing = if (landX >= downStartX) 0.5f else -0.5f
                        dragTilt = if (landX >= downStartX) 0.25f else -0.25f
                        while (isActive) {
                            val t = ((System.currentTimeMillis() - downStart).toFloat() / downDurationMs).coerceIn(0f, 1f)
                            val eased = 1f - (1f - t) * (1f - t)
                            offsetX = downStartX + (landX - downStartX) * eased
                            offsetY = downStartY + (landY - downStartY) * eased -
                                kotlin.math.sin(t * Math.PI).toFloat() * (hopArcPx * 0.65f)
                            if (t >= 1f) break
                            delay(16L)
                        }
                        walkFacing = 0f
                        dragTilt = 0f
                        roamPhase = RoamPhase.IDLE
                        poseMode = VrmPoseMode.IDLE
                        nextPerchEligibleAtMs = System.currentTimeMillis() + Random.nextLong(15_000L, 25_000L)
                    }
                    continue
                }

                // 2. Idle pause (2–4 seconds): breathe & look around calmly
                roamPhase = RoamPhase.IDLE
                poseMode = VrmPoseMode.IDLE
                walkFacing = 0f
                dragTilt = 0f
                roamLookOffsetX = Random.nextFloat() * 0.7f - 0.35f
                roamLookOffsetY = Random.nextFloat() * 0.35f - 0.1f
                delay(Random.nextLong(2_000L, 4_000L))
                roamLookOffsetX = 0f
                roamLookOffsetY = 0f

                // 3. Pick a random bottom/side edge target and smoothly glide/walk for 4–8 seconds
                val sideChoice = Random.nextInt(3)
                val bandHeightPx = (maxOffsetY - minOffsetY).coerceAtLeast(1f)
                val targetX: Float
                val targetY: Float
                when (sideChoice) {
                    0 -> { // Bottom edge stroll
                        targetX = marginPx + Random.nextFloat() * (maxOffsetX - marginPx).coerceAtLeast(1f)
                        targetY = (maxOffsetY - Random.nextFloat() * (bandHeightPx * 0.16f)).coerceIn(minOffsetY, maxOffsetY)
                    }
                    1 -> { // Left side edge
                        targetX = (marginPx + Random.nextFloat() * with(density) { 26.dp.toPx() }).coerceIn(marginPx, maxOffsetX)
                        targetY = (maxOffsetY - bandHeightPx * (0.12f + Random.nextFloat() * 0.38f)).coerceIn(minOffsetY, maxOffsetY)
                    }
                    else -> { // Right side edge
                        targetX = (maxOffsetX - Random.nextFloat() * with(density) { 26.dp.toPx() }).coerceIn(marginPx, maxOffsetX)
                        targetY = (maxOffsetY - bandHeightPx * (0.12f + Random.nextFloat() * 0.38f)).coerceIn(minOffsetY, maxOffsetY)
                    }
                }

                val startX = offsetX
                val startY = offsetY
                val dx = targetX - startX
                val dy = targetY - startY
                val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()

                if (dist > 14f) {
                    roamPhase = RoamPhase.WALKING
                    poseMode = VrmPoseMode.WALK
                    val dirSign = if (dx >= 0f) 1f else -1f
                    walkFacing = (dirSign * (kotlin.math.abs(dx) / dist).coerceIn(0.35f, 1f))
                    // Subtle lean into walking direction to drive VRM SpringBone hair & skirt sway
                    dragTilt = (walkFacing * 0.36f)

                    val walkDurationMs = Random.nextLong(4_000L, 8_000L)
                    val walkStart = System.currentTimeMillis()
                    while (isActive) {
                        val t = ((System.currentTimeMillis() - walkStart).toFloat() / walkDurationMs).coerceIn(0f, 1f)
                        val eased = if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f) * (-2f * t + 2f) / 2f
                        offsetX = (startX + dx * eased).coerceIn(marginPx, maxOffsetX)
                        offsetY = (startY + dy * eased).coerceIn(minOffsetY, maxOffsetY)
                        if (t >= 1f) break
                        delay(16L)
                    }
                    walkFacing = 0f
                    dragTilt = 0f
                    roamPhase = RoamPhase.IDLE
                    poseMode = VrmPoseMode.IDLE
                }
            }
        }

        fun executeSingleTap() {
            waveTrigger++
            greetingTrigger++
            val greeting = latestOnRequestTapGreeting()
            tapSpeechBubble = greeting
            if (greeting.japanesePhrase.isNotBlank()) {
                latestOnSpeakJapanese(greeting.japanesePhrase)
            }
            tapBubbleJob?.cancel()
            tapBubbleJob = coroutineScope.launch {
                delay(SINGLE_TAP_BUBBLE_MS)
                tapSpeechBubble = null
            }
        }

        fun executeDoubleTap() {
            tapBubbleJob?.cancel()
            tapSpeechBubble = null
            greetingTrigger++
            isChatOpen = !isChatOpen
        }

        fun executeTripleTap() {
            if (isPlayingPopOut) return
            tapBubbleJob?.cancel()
            tapSpeechBubble = null
            isChatOpen = false
            isPlayingPopOut = true
            coroutineScope.launch {
                try {
                    // 350ms cheerful jump + shrink pop-out animation
                    val jumpJob = launch {
                        popJumpOffsetY.animateTo(
                            targetValue = -popJumpPx,
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                        )
                        popJumpOffsetY.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                        )
                    }
                    popScale.animateTo(
                        targetValue = 1.14f,
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                    )
                    popScale.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
                    )
                    jumpJob.join()
                    isReturnedToApp = true
                    roamPhase = RoamPhase.IDLE
                    poseMode = VrmPoseMode.IDLE
                    latestOnTripleTapReturnHome()
                } finally {
                    popScale.snapTo(1f)
                    popJumpOffsetY.snapTo(0f)
                    isPlayingPopOut = false
                }
            }
        }

        fun registerCompanionTap() {
            if (isPlayingPopOut) return
            pendingTapCount++
            tapWindowJob?.cancel()
            if (pendingTapCount >= 3) {
                pendingTapCount = 0
                executeTripleTap()
                return
            }
            tapWindowJob = coroutineScope.launch {
                delay(MULTI_TAP_WINDOW_MS)
                val count = pendingTapCount
                pendingTapCount = 0
                when (count) {
                    1 -> executeSingleTap()
                    2 -> executeDoubleTap()
                    else -> if (count >= 3) executeTripleTap()
                }
            }
        }

        val chatMaxHeight = (maxHeight * 0.56f).coerceIn(300.dp, 470.dp)

        // Interactive Offline Chat Panel positioned calmly above the companion
        AnimatedVisibility(
            visible = isChatOpen && !isMinimized && !isReturnedToApp,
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
                quickReplies = quickReplies,
                openingGreeting = openingGreeting,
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

        if (isReturnedToApp) {
            // Compact summon pill shown after 3-tap return to KotoBi Home
            Surface(
                onClick = {
                    isReturnedToApp = false
                    isMinimized = false
                    waveTrigger++
                    greetingTrigger++
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = (bottomInsetDp + 12f).dp)
                    .minimumInteractiveComponentSize()
                    .testTag("companion_summon_pill"),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                shadowElevation = 5.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.companion_returned_pill),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 260.dp)
                    )
                }
            }
        } else if (isMinimized) {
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
                            offsetY = (offsetY + dragAmount.y).coerceIn(minOffsetY, maxOffsetY)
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
            // Single-tap 3-second floating speech bubble positioned cleanly relative to Yuki
            val bubble = tapSpeechBubble
            AnimatedVisibility(
                visible = bubble != null && !isChatOpen,
                enter = fadeIn() + scaleIn(initialScale = 0.9f),
                exit = fadeOut() + scaleOut(targetScale = 0.9f),
                modifier = Modifier.offset {
                    val bubbleWidthPx = with(density) { 216.dp.toPx() }
                    val bubbleX = (offsetX + activeWidthPx * 0.5f - bubbleWidthPx * 0.5f)
                        .coerceIn(marginPx, (containerWidthPx - bubbleWidthPx - marginPx).coerceAtLeast(marginPx))
                    val preferBelow = offsetY < with(density) { 100.dp.toPx() }
                    val bubbleY = if (preferBelow) {
                        (offsetY + activeHeightPx + with(density) { 4.dp.toPx() })
                            .coerceAtMost(containerHeightPx - bottomPaddingPx - with(density) { 80.dp.toPx() })
                    } else {
                        (offsetY - with(density) { 78.dp.toPx() }).coerceAtLeast(marginPx)
                    }
                    IntOffset(bubbleX.roundToInt(), bubbleY.roundToInt())
                }
            ) {
                if (bubble != null) {
                    SingleTapGreetingBubble(
                        payload = bubble,
                        modifier = Modifier.testTag("companion_single_tap_bubble")
                    )
                }
            }

            // Transparent floating 3D companion container with floating Mood Badge & 1/2/3 tap + drag + perch support
            val effectiveLookX = (lookAtX + roamLookOffsetX).coerceIn(-1f, 1f)
            val effectiveLookY = (lookAtY + roamLookOffsetY).coerceIn(-1f, 1f)

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            offsetX.roundToInt(),
                            (offsetY + popJumpOffsetY.value).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = popScale.value
                        scaleY = popScale.value
                    }
                    .size(width = avatarWidthDp, height = avatarHeightDp)
                    .pointerInput(maxOffsetX, maxOffsetY, minOffsetY) {
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                                pendingTapCount = 0
                                tapWindowJob?.cancel()
                                if (roamPhase == RoamPhase.PERCHED || roamPhase == RoamPhase.HOPPING_TO_PERCH) {
                                    // Immediately stand back up when picked up from the Kotobi logo
                                    roamPhase = RoamPhase.IDLE
                                    poseMode = VrmPoseMode.IDLE
                                }
                                walkFacing = 0f
                            },
                            onDragEnd = {
                                isDragging = false
                                dragTilt = 0f
                                // If released near the Kotobi logo, settle cleanly onto its top edge
                                val bounds = latestLogoBounds
                                if (bounds != null && bounds.width > 12f) {
                                    val seatX = offsetX + activeWidthPx * 0.5f
                                    val seatY = offsetY + activeHeightPx * 0.60f
                                    val distToLogo = hypot(
                                        (seatX - bounds.center.x).toDouble(),
                                        (seatY - bounds.top).toDouble()
                                    ).toFloat()
                                    if (distToLogo <= perchSnapRadiusPx) {
                                        manualPerchRequestNonce++
                                    }
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                                dragTilt = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, maxOffsetX)
                                offsetY = (offsetY + dragAmount.y).coerceIn(minOffsetY, maxOffsetY)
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
                            onTap = { registerCompanionTap() }
                        )
                    }
                    .testTag("floating_companion_container")
            ) {
                // 3D VRM Avatar with skeletal poses (idle / walk / sit_swing), wave, expressions & lip-sync
                VrmAvatarCanvas(
                    costumeId = state.selectedCostumeId,
                    lookAtX = effectiveLookX,
                    lookAtY = effectiveLookY,
                    dragTilt = dragTilt,
                    walkFacing = walkFacing,
                    poseMode = poseMode,
                    greetingTrigger = greetingTrigger,
                    waveTrigger = waveTrigger,
                    emotion = emotion,
                    isSpeaking = isSpeaking,
                    isShowcaseMode = false,
                    interceptTouchesInWebView = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 24.dp)
                )

                // Mood Badge or Logo Perch indicator hovering cleanly above Yuki
                if (roamPhase == RoamPhase.PERCHED) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp, end = 16.dp)
                            .testTag("companion_perch_badge"),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shadowElevation = 2.dp
                    ) {
                        Text(
                            text = stringResource(R.string.companion_perch_badge),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    CompanionMoodPill(
                        mood = state.companionMood,
                        poutDaysLeft = state.poutDaysLeft,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 2.dp, end = 20.dp)
                            .testTag("companion_floating_mood_badge")
                    )
                }

                // Subtle top-right minimize pill (48dp touch area)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    isChatOpen = false
                                    tapSpeechBubble = null
                                    roamPhase = RoamPhase.IDLE
                                    poseMode = VrmPoseMode.IDLE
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
private fun SingleTapGreetingBubble(
    payload: CompanionReplyPayload,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.widthIn(min = 160.dp, max = 224.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.97f),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = payload.reply,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (payload.japanesePhrase.isNotBlank()) {
                Text(
                    text = payload.japanesePhrase,
                    style = JapaneseTextStyles.Furigana.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
