package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.KotoBiTab
import com.example.model.StudyTimerStatus
import com.example.model.UserProgressState
import com.example.overlay.AndroidOverlayBridge
import com.example.ui.components.FloatingCompanionOverlay
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.KotoBiSettingsDialog
import com.example.ui.components.KotobiLogoBadge
import com.example.ui.components.WashiIconBadge
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.screens.StoreWardrobeScreen
import com.example.ui.screens.TranslatorScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.screens.WritingScreen
import com.example.ui.theme.JapaneseTextStyles

private data class NavDestination(
    val tab: KotoBiTab,
    val labelRes: Int,
    val shortLabelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val KotoBiDestinations = listOf(
    NavDestination(
        tab = KotoBiTab.HOME,
        labelRes = R.string.nav_home,
        shortLabelRes = R.string.nav_home_short,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    NavDestination(
        tab = KotoBiTab.VOCABULARY,
        labelRes = R.string.nav_vocabulary,
        shortLabelRes = R.string.nav_vocabulary_short,
        selectedIcon = Icons.Filled.Style,
        unselectedIcon = Icons.Outlined.Style
    ),
    NavDestination(
        tab = KotoBiTab.WRITING,
        labelRes = R.string.nav_writing,
        shortLabelRes = R.string.nav_writing_short,
        selectedIcon = Icons.Filled.Edit,
        unselectedIcon = Icons.Outlined.Edit
    ),
    NavDestination(
        tab = KotoBiTab.READING,
        labelRes = R.string.nav_reading,
        shortLabelRes = R.string.nav_reading_short,
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories
    ),
    NavDestination(
        tab = KotoBiTab.TRANSLATOR,
        labelRes = R.string.nav_translator,
        shortLabelRes = R.string.nav_translator_short,
        selectedIcon = Icons.Filled.Translate,
        unselectedIcon = Icons.Outlined.Translate
    ),
    NavDestination(
        tab = KotoBiTab.STORE,
        labelRes = R.string.nav_store,
        shortLabelRes = R.string.nav_store_short,
        selectedIcon = Icons.Filled.Checkroom,
        unselectedIcon = Icons.Outlined.Checkroom
    )
)

@Composable
fun KotoBiApp(
    overlayOpenChatNonce: Int = 0,
    overlayReturnedNonce: Int = 0,
    viewModel: KotoBiViewModel = viewModel()
) {
    val context = LocalContext.current
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val timerStatus by viewModel.timerStatus.collectAsStateWithLifecycle()
    val streakBannerVisible by viewModel.streakCompletedBannerVisible.collectAsStateWithLifecycle()
    val storyRewardBannerVisible by viewModel.storyRewardBannerVisible.collectAsStateWithLifecycle()
    val openChatNonce by viewModel.openChatFromOverlayNonce.collectAsStateWithLifecycle()
    val returnedFromOverlayNonce by viewModel.returnedFromOverlayNonce.collectAsStateWithLifecycle()
    val lookAt by viewModel.companionLookAt.collectAsStateWithLifecycle()
    val companionEmotion by viewModel.companionEmotion.collectAsStateWithLifecycle()
    val companionChatState by viewModel.companionChatState.collectAsStateWithLifecycle()
    val speakingText by viewModel.speakingText.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showSettingsDialog by remember { mutableStateOf(false) }
    var logoPerchBounds by remember { mutableStateOf<Rect?>(null) }
    var hasOverlayPermission by remember {
        mutableStateOf(AndroidOverlayBridge.canDrawOverlays(context))
    }
    val latestProgressState by rememberUpdatedState(progressState)

    LaunchedEffect(overlayOpenChatNonce) {
        if (overlayOpenChatNonce > 0) {
            viewModel.handleOverlayIntent(openChat = true, returnedFromOverlay = false)
        }
    }

    LaunchedEffect(overlayReturnedNonce) {
        if (overlayReturnedNonce > 0) {
            viewModel.handleOverlayIntent(openChat = false, returnedFromOverlay = true)
        }
    }

    LaunchedEffect(showSettingsDialog) {
        viewModel.setSettingsOpen(showSettingsDialog)
        if (showSettingsDialog) {
            hasOverlayPermission = AndroidOverlayBridge.canDrawOverlays(context)
        }
    }

    // Pause study timer in background & seamlessly hand off 3D companion to Android Overlay if enabled
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.onAppForegroundChanged(true)
                    hasOverlayPermission = AndroidOverlayBridge.canDrawOverlays(context)
                    // Stop external overlay while inside KotoBi so in-app companion has sole ownership
                    AndroidOverlayBridge.setOverlayEnabled(context, enabled = false)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onAppForegroundChanged(false)
                }
                Lifecycle.Event.ON_STOP -> {
                    viewModel.onAppForegroundChanged(false)
                    val s = latestProgressState
                    if (s.androidOverlayEnabled && AndroidOverlayBridge.canDrawOverlays(context)) {
                        AndroidOverlayBridge.setOverlayEnabled(
                            context = context,
                            enabled = true,
                            costumeId = s.selectedCostumeId,
                            mood = s.companionMood,
                            streakDays = s.streakDays,
                            poutDaysLeft = s.poutDaysLeft,
                            roamingEnabled = s.autonomousRoamingEnabled
                        )
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler(enabled = selectedTab != KotoBiTab.HOME) {
        viewModel.selectTab(KotoBiTab.HOME)
    }

    val companionQuickReplies = remember(progressState.companionMood) {
        viewModel.getCompanionQuickReplies(progressState.companionMood)
    }
    val companionOpeningGreeting = remember(
        progressState.companionMood,
        progressState.streakDays,
        progressState.poutDaysLeft,
        progressState.selectedCostumeId
    ) {
        viewModel.getCompanionTimeGreeting(progressState)
    }

    // Observe all user touch/key interactions without consuming them to reset idle timer AND drive 3D LookAt
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        viewModel.recordUserInteraction()
                        val pos = event.changes.firstOrNull()?.position
                        if (pos != null && size.width > 0 && size.height > 0) {
                            val nx = (pos.x / size.width.toFloat()) * 2f - 1f
                            val ny = -((pos.y / size.height.toFloat()) * 2f - 1f)
                            viewModel.updateCompanionLookAt(nx, ny)
                        }
                    }
                }
            }
            .onPreviewKeyEvent {
                viewModel.recordUserInteraction()
                false
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val useSidebar = maxWidth >= 700.dp

            if (useSidebar) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    KotoBiDesktopSidebar(
                        selectedTab = selectedTab,
                        state = progressState,
                        onSelectTab = viewModel::selectTab,
                        onOpenSettings = { showSettingsDialog = true },
                        onLogoBoundsChanged = { logoPerchBounds = it }
                    )
                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        KotoBiTabContent(
                            selectedTab = selectedTab,
                            state = progressState,
                            timerStatus = timerStatus,
                            lookAtX = lookAt.first,
                            lookAtY = lookAt.second,
                            viewModel = viewModel,
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 960.dp)
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        KotoBiMobileTopBar(
                            state = progressState,
                            onOpenSettings = { showSettingsDialog = true },
                            onLogoBoundsChanged = { logoPerchBounds = it }
                        )
                    },
                    bottomBar = {
                        KotoBiMobileBottomBar(
                            selectedTab = selectedTab,
                            onSelectTab = viewModel::selectTab
                        )
                    }
                ) { innerPadding ->
                    KotoBiTabContent(
                        selectedTab = selectedTab,
                        state = progressState,
                        timerStatus = timerStatus,
                        lookAtX = lookAt.first,
                        lookAtY = lookAt.second,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }

            // Floating 3D Companion Overlay (hidden on Store tab since the big 3D wardrobe showcase is active)
            if (progressState.showFloatingCompanion && selectedTab != KotoBiTab.STORE) {
                FloatingCompanionOverlay(
                    state = progressState,
                    emotion = companionEmotion,
                    isSpeaking = speakingText != null,
                    chatUiState = companionChatState,
                    quickReplies = companionQuickReplies,
                    openingGreeting = companionOpeningGreeting,
                    onRequestTapGreeting = { viewModel.getCompanionTapGreeting(latestProgressState) },
                    lookAtX = lookAt.first,
                    lookAtY = lookAt.second,
                    bottomInsetDp = if (useSidebar) 20f else 92f,
                    logoPerchBounds = logoPerchBounds,
                    externalOpenChatNonce = openChatNonce,
                    externalDismissedFromOverlayNonce = returnedFromOverlayNonce,
                    onSendMessage = viewModel::sendCompanionMessage,
                    onClearChat = viewModel::clearCompanionChat,
                    onDismissChatError = viewModel::clearCompanionChatError,
                    onApplyDevPreset = viewModel::applyMoodDevPreset,
                    onSpeakJapanese = { text -> viewModel.speakJapanese(text) },
                    onOpenWardrobe = { viewModel.selectTab(KotoBiTab.STORE) },
                    onTripleTapReturnHome = { viewModel.selectTab(KotoBiTab.HOME) }
                )
            }
        }

        // Celebratory terracotta notification when today's streak goal or a story (+15 Sakura Coin) is completed
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = streakBannerVisible,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                StreakCompletedNotificationBanner(
                    streakDays = progressState.streakDays,
                    onDismiss = viewModel::dismissStreakBanner
                )
            }

            AnimatedVisibility(
                visible = storyRewardBannerVisible,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut()
            ) {
                StoryRewardNotificationBanner(
                    onDismiss = viewModel::dismissStoryRewardBanner
                )
            }
        }
    }

    if (showSettingsDialog) {
        KotoBiSettingsDialog(
            showFloatingCompanion = progressState.showFloatingCompanion,
            autonomousRoamingEnabled = progressState.autonomousRoamingEnabled,
            androidOverlayEnabled = progressState.androidOverlayEnabled,
            hasOverlayPermission = hasOverlayPermission,
            dailyGoalMinutes = progressState.dailyGoalMinutes,
            onToggleFloatingCompanion = viewModel::setShowFloatingCompanion,
            onToggleAutonomousRoaming = viewModel::setAutonomousRoamingEnabled,
            onToggleAndroidOverlay = { enabled ->
                viewModel.setAndroidOverlayEnabled(enabled)
                if (!enabled) {
                    AndroidOverlayBridge.setOverlayEnabled(context, enabled = false)
                }
            },
            onRequestOverlayPermission = {
                AndroidOverlayBridge.openOverlayPermissionSettings(context)
            },
            onSelectDailyGoal = viewModel::updateDailyGoal,
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun StreakCompletedNotificationBanner(
    streakDays: Int,
    onDismiss: () -> Unit
) {
    Surface(
        onClick = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("streak_completed_banner"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WashiIconBadge(
                icon = Icons.Filled.LocalFireDepartment,
                containerColor = MaterialTheme.colorScheme.primary,
                iconColor = MaterialTheme.colorScheme.onPrimary,
                size = 40.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_streak_completed_banner),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.home_streak_format, streakDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_streak_banner_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.home_goal_cancel),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StoryRewardNotificationBanner(
    onDismiss: () -> Unit
) {
    Surface(
        onClick = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("story_reward_banner"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WashiIconBadge(
                icon = Icons.Filled.LocalFlorist,
                containerColor = MaterialTheme.colorScheme.secondary,
                iconColor = MaterialTheme.colorScheme.onSecondary,
                size = 40.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.story_reward_banner),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = stringResource(R.string.store_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_story_reward_banner_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.home_goal_cancel),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun KotoBiTabContent(
    selectedTab: KotoBiTab,
    state: UserProgressState,
    timerStatus: StudyTimerStatus,
    lookAtX: Float,
    lookAtY: Float,
    viewModel: KotoBiViewModel,
    modifier: Modifier = Modifier
) {
    if (selectedTab == KotoBiTab.STORE) {
        val isProcessingPurchase by viewModel.isProcessingPurchase.collectAsStateWithLifecycle()
        val storeMessage by viewModel.storeMessage.collectAsStateWithLifecycle()
        val companionEmotion by viewModel.companionEmotion.collectAsStateWithLifecycle()
        val speakingText by viewModel.speakingText.collectAsStateWithLifecycle()
        Box(modifier = modifier) {
            StoreWardrobeScreen(
                state = state,
                emotion = companionEmotion,
                isSpeaking = speakingText != null,
                lookAtX = lookAtX,
                lookAtY = lookAtY,
                isProcessingPurchase = isProcessingPurchase,
                storeMessage = storeMessage,
                onClearStoreMessage = viewModel::clearStoreMessage,
                onEquipCostume = viewModel::equipCostume,
                onPurchaseWithCoins = viewModel::purchaseCostumeWithCoins,
                onConfirmPremiumPurchase = viewModel::purchasePremiumCostume
            )
        }
        return
    }

    Crossfade(
        targetState = selectedTab,
        animationSpec = tween(durationMillis = 200),
        label = "kotobi_tab_transition",
        modifier = modifier
    ) { tab ->
        when (tab) {
            KotoBiTab.HOME -> HomeScreen(
                state = state,
                timerStatus = timerStatus,
                onSelectLevel = viewModel::selectJlptLevel,
                onUpdateDailyGoal = viewModel::updateDailyGoal,
                onContinueClick = viewModel::continueLastActivity,
                onNavigateToTab = viewModel::selectTab,
                onOpenStory = viewModel::openStoryFromHome
            )
            KotoBiTab.VOCABULARY -> {
                val speakingText by viewModel.speakingText.collectAsStateWithLifecycle()
                VocabularyScreen(
                    state = state,
                    timerStatus = timerStatus,
                    speakingText = speakingText,
                    onSelectLevel = viewModel::selectJlptLevel,
                    onReviewWord = viewModel::reviewWordWithSrs,
                    onQuizCorrect = viewModel::recordQuizCorrectAnswer,
                    onSpeakJapanese = viewModel::speakJapanese
                )
            }
            KotoBiTab.WRITING -> {
                val speakingText by viewModel.speakingText.collectAsStateWithLifecycle()
                val evaluationState by viewModel.writingEvaluationState.collectAsStateWithLifecycle()
                WritingScreen(
                    state = state,
                    timerStatus = timerStatus,
                    speakingText = speakingText,
                    evaluationState = evaluationState,
                    onSelectLevel = viewModel::selectJlptLevel,
                    onMarkCharacterPracticed = viewModel::markCharacterPracticed,
                    onEvaluateDrawing = viewModel::evaluateHandwriting,
                    onClearEvaluation = viewModel::clearWritingEvaluation,
                    onSpeakJapanese = viewModel::speakJapanese
                )
            }
            KotoBiTab.READING -> {
                val speakingText by viewModel.speakingText.collectAsStateWithLifecycle()
                val isPlayingStory by viewModel.isPlayingStory.collectAsStateWithLifecycle()
                val activeStorySentenceIndex by viewModel.activeStorySentenceIndex.collectAsStateWithLifecycle()
                val pendingOpenStoryId by viewModel.pendingOpenStoryId.collectAsStateWithLifecycle()
                ReadingScreen(
                    state = state,
                    timerStatus = timerStatus,
                    speakingText = speakingText,
                    isPlayingStory = isPlayingStory,
                    activeStorySentenceIndex = activeStorySentenceIndex,
                    pendingOpenStoryId = pendingOpenStoryId,
                    onStoryOpenChanged = viewModel::setReadingStoryOpen,
                    onConsumePendingOpenStory = viewModel::consumePendingOpenStory,
                    onSelectLevel = viewModel::selectJlptLevel,
                    onMarkStoryRead = viewModel::markStoryRead,
                    onAddWordFromStory = viewModel::addWordFromStory,
                    onSpeakJapanese = viewModel::speakJapanese,
                    onPlayStoryAudio = viewModel::playStoryAudio,
                    onStopAudio = viewModel::stopAudio
                )
            }
            KotoBiTab.TRANSLATOR -> {
                val speakingText by viewModel.speakingText.collectAsStateWithLifecycle()
                val translationState by viewModel.translationState.collectAsStateWithLifecycle()
                TranslatorScreen(
                    state = state,
                    speakingText = speakingText,
                    translationState = translationState,
                    onTranslate = viewModel::translateText,
                    onSelectHistoryItem = viewModel::selectHistoryTranslation,
                    onClearHistory = viewModel::clearTranslationHistory,
                    onSpeakJapanese = { text -> viewModel.speakJapanese(text) },
                    onAddWordFromTranslation = viewModel::addWordFromTranslation
                )
            }
            KotoBiTab.STORE -> Unit
        }
    }
}

@Composable
private fun KotoBiMobileTopBar(
    state: UserProgressState,
    onOpenSettings: () -> Unit,
    onLogoBoundsChanged: (Rect) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KotobiLogoBadge(
                    size = 38.dp,
                    cornerRadius = 11.dp,
                    onBoundsChanged = onLogoBoundsChanged
                )
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.kotobi_brand_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KotoBiPillBadge(
                    text = "${state.sakuraCoins}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    icon = Icons.Filled.LocalFlorist
                )
                KotoBiPillBadge(
                    text = state.selectedLevel.code,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
    }
}

@Composable
private fun KotoBiMobileBottomBar(
    selectedTab: KotoBiTab,
    onSelectTab: (KotoBiTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            KotoBiDestinations.forEach { destination ->
                val isSelected = selectedTab == destination.tab
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectTab(destination.tab) },
                    modifier = Modifier.testTag("bottom_nav_${destination.tab.route}"),
                    icon = {
                        Icon(
                            imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = stringResource(destination.labelRes)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(destination.shortLabelRes),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun KotoBiDesktopSidebar(
    selectedTab: KotoBiTab,
    state: UserProgressState,
    onSelectTab: (KotoBiTab) -> Unit,
    onOpenSettings: () -> Unit,
    onLogoBoundsChanged: (Rect) -> Unit
) {
    Column(
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(horizontal = 18.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            // Brand Header + Settings
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    KotobiLogoBadge(
                        size = 42.dp,
                        cornerRadius = 12.dp,
                        onBoundsChanged = onLogoBoundsChanged
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.kotobi_brand_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("sidebar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.settings_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Sidebar Navigation Items
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                KotoBiDestinations.forEach { destination ->
                    val isSelected = selectedTab == destination.tab
                    Surface(
                        onClick = { onSelectTab(destination.tab) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("sidebar_nav_${destination.tab.route}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = stringResource(destination.labelRes),
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(destination.labelRes),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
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
        }

        // Calm Footer Progress Summary
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "JLPT ${state.selectedLevel.code}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "%${state.dailyGoalPercent}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(state.dailyGoalFraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
                Text(
                    text = stringResource(
                        R.string.home_daily_goal_live_format,
                        state.formattedStudiedTime,
                        state.formattedGoalTime
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
