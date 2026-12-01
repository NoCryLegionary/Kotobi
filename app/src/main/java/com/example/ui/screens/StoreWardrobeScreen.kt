package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CostumeCatalog
import com.example.model.CompanionEmotion
import com.example.model.CostumeItem
import com.example.model.CostumePricing
import com.example.model.UserProgressState
import com.example.ui.components.KotoBiPillBadge
import com.example.ui.components.VrmAvatarCanvas
import com.example.ui.components.WashiCard
import com.example.ui.components.WashiPageHeader
import com.example.ui.theme.JapaneseTextStyles

@Composable
fun StoreWardrobeScreen(
    state: UserProgressState,
    emotion: CompanionEmotion = CompanionEmotion.NEUTRAL,
    isSpeaking: Boolean = false,
    lookAtX: Float,
    lookAtY: Float,
    isProcessingPurchase: Boolean,
    storeMessage: String?,
    onClearStoreMessage: () -> Unit,
    onEquipCostume: (String) -> Unit,
    onPurchaseWithCoins: (CostumeItem) -> Unit,
    onConfirmPremiumPurchase: (CostumeItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var previewCostumeId by remember(state.selectedCostumeId) {
        mutableStateOf(state.selectedCostumeId)
    }
    var pendingPremiumCostume by remember { mutableStateOf<CostumeItem?>(null) }
    var greetingTrigger by remember { mutableIntStateOf(0) }

    val previewCostume = remember(previewCostumeId) { CostumeCatalog.byId(previewCostumeId) }

    LaunchedEffect(state.selectedCostumeId) {
        previewCostumeId = state.selectedCostumeId
        greetingTrigger++
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("store_wardrobe_screen"),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        WashiPageHeader(
            title = stringResource(R.string.store_title),
            subtitle = stringResource(R.string.store_subtitle),
            japaneseAccent = "衣装と商店",
            trailing = {
                SakuraCoinBalancePill(coins = state.sakuraCoins)
            }
        )

        // Earn Sakura Coin hint banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFlorist,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.store_coin_earn_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Feedback message banner (unlock success or insufficient coins)
        AnimatedVisibility(visible = !storeMessage.isNullOrBlank()) {
            Surface(
                onClick = onClearStoreMessage,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("store_feedback_banner"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = storeMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Live 3D Wardrobe Showcase Stage (unobstructed full-body head-to-toe view)
        WashiCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("store_3d_stage_card"),
            contentPadding = PaddingValues(0.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                )
                            )
                        )
                ) {
                    // Subtle Japanese kanji watermark
                    Text(
                        text = previewCostume.accentLabelJp,
                        style = JapaneseTextStyles.Watermark,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 12.dp, end = 18.dp)
                    )

                    VrmAvatarCanvas(
                        costumeId = previewCostume.id,
                        lookAtX = lookAtX,
                        lookAtY = lookAtY,
                        dragTilt = 0f,
                        greetingTrigger = greetingTrigger,
                        emotion = emotion,
                        isSpeaking = isSpeaking,
                        isShowcaseMode = true,
                        interceptTouchesInWebView = true,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top-left previewing status badge
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isEquipped = previewCostume.id == state.selectedCostumeId
                        KotoBiPillBadge(
                            text = if (isEquipped) {
                                stringResource(R.string.store_equipped_badge)
                            } else {
                                stringResource(R.string.store_previewing_badge)
                            },
                            containerColor = if (isEquipped) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = if (isEquipped) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            icon = if (isEquipped) Icons.Filled.CheckCircle else Icons.Filled.Checkroom
                        )
                    }
                }

                // Title & lookAt interaction hint cleanly below the 3D stage (never covers shoes)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = previewCostume.nameTr,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = previewCostume.nameJp,
                            style = JapaneseTextStyles.SubtleLabel,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = stringResource(R.string.store_preview_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Developer-curated 4 Costume Cards (Zero external file upload)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            CostumeCatalog.costumes.forEach { costume ->
                val isUnlocked = costume.id in state.unlockedCostumeIds || costume.pricing is CostumePricing.Free
                val isEquipped = state.selectedCostumeId == costume.id
                val isPreviewing = previewCostumeId == costume.id

                CostumeStoreCard(
                    costume = costume,
                    isUnlocked = isUnlocked,
                    isEquipped = isEquipped,
                    isPreviewing = isPreviewing,
                    userCoins = state.sakuraCoins,
                    onPreview = {
                        previewCostumeId = costume.id
                        greetingTrigger++
                    },
                    onPrimaryAction = {
                        when {
                            isUnlocked -> {
                                previewCostumeId = costume.id
                                onEquipCostume(costume.id)
                            }
                            costume.pricing is CostumePricing.SakuraCoins -> {
                                previewCostumeId = costume.id
                                onPurchaseWithCoins(costume)
                            }
                            costume.pricing is CostumePricing.Premium -> {
                                previewCostumeId = costume.id
                                pendingPremiumCostume = costume
                            }
                            else -> Unit
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // Premium test-confirmation modal (routed through PurchaseService for future Google Play Billing)
    val premiumTarget = pendingPremiumCostume
    if (premiumTarget != null && premiumTarget.pricing is CostumePricing.Premium) {
        AlertDialog(
            onDismissRequest = { if (!isProcessingPurchase) pendingPremiumCostume = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.store_premium_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.store_premium_dialog_body,
                        premiumTarget.nameTr,
                        premiumTarget.pricing.displayPriceTr
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    enabled = !isProcessingPurchase,
                    onClick = {
                        onConfirmPremiumPurchase(premiumTarget)
                        pendingPremiumCostume = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("confirm_premium_purchase_button")
                ) {
                    if (isProcessingPurchase) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.store_premium_processing))
                    } else {
                        Text(stringResource(R.string.store_premium_confirm))
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isProcessingPurchase,
                    onClick = { pendingPremiumCostume = null }
                ) {
                    Text(
                        text = stringResource(R.string.home_goal_cancel),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        )
    }
}

@Composable
private fun SakuraCoinBalancePill(coins: Int) {
    Surface(
        modifier = Modifier.testTag("store_sakura_coin_balance"),
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFlorist,
                contentDescription = stringResource(R.string.store_sakura_coin_label),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$coins",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CostumeStoreCard(
    costume: CostumeItem,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    isPreviewing: Boolean,
    userCoins: Int,
    onPreview: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    val isPremium = costume.pricing is CostumePricing.Premium
    val borderColor = when {
        isEquipped -> MaterialTheme.colorScheme.secondary
        isPreviewing -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    WashiCard(
        onClick = onPreview,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("costume_card_${costume.id}"),
        borderColor = borderColor,
        contentPadding = PaddingValues(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = costume.nameTr,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = costume.nameJp,
                        style = JapaneseTextStyles.Furigana,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = costume.descriptionTr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            when (val pricing = costume.pricing) {
                CostumePricing.Free -> KotoBiPillBadge(
                    text = stringResource(R.string.store_free_badge),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.secondary
                )
                is CostumePricing.SakuraCoins -> KotoBiPillBadge(
                    text = "${pricing.amount} Coin",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    icon = Icons.Filled.LocalFlorist
                )
                is CostumePricing.Premium -> KotoBiPillBadge(
                    text = pricing.displayPriceTr,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    icon = Icons.Filled.WorkspacePremium
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPreview,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("costume_preview_${costume.id}"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.store_action_preview),
                    style = MaterialTheme.typography.labelMedium
                )
            }

            val canAffordCoins = costume.pricing !is CostumePricing.SakuraCoins ||
                userCoins >= costume.pricing.amount

            Button(
                onClick = onPrimaryAction,
                enabled = !isEquipped,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("costume_action_${costume.id}"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isEquipped -> MaterialTheme.colorScheme.secondaryContainer
                        isUnlocked -> MaterialTheme.colorScheme.secondary
                        isPremium -> MaterialTheme.colorScheme.primary
                        canAffordCoins -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = when {
                        isEquipped -> MaterialTheme.colorScheme.secondary
                        isUnlocked -> MaterialTheme.colorScheme.onSecondary
                        isPremium -> MaterialTheme.colorScheme.onPrimary
                        canAffordCoins -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    disabledContentColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Icon(
                    imageVector = when {
                        isEquipped -> Icons.Filled.CheckCircle
                        isUnlocked -> Icons.Filled.Checkroom
                        isPremium -> Icons.Filled.ShoppingBag
                        else -> Icons.Filled.Lock
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                val label = when {
                    isEquipped -> stringResource(R.string.store_action_wearing)
                    isUnlocked -> stringResource(R.string.store_action_wear)
                    costume.pricing is CostumePricing.SakuraCoins -> stringResource(
                        R.string.store_action_buy_coins,
                        costume.pricing.amount
                    )
                    costume.pricing is CostumePricing.Premium -> stringResource(
                        R.string.store_action_buy_premium,
                        costume.pricing.displayPriceTr
                    )
                    else -> stringResource(R.string.store_action_wear)
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
