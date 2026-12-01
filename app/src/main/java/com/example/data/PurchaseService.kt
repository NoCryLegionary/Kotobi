package com.example.data

import com.example.model.CostumeItem
import com.example.model.CostumePricing
import kotlinx.coroutines.delay

/**
 * Isolated billing service abstraction (equivalent to purchaseService.ts).
 * Designed so Google Play BillingClient can be plugged directly into [completePremiumPurchase]
 * without touching UI or ViewModel layers.
 */
sealed interface PurchaseResult {
    data class Success(val costumeId: String, val orderId: String) : PurchaseResult
    data class Error(val messageTr: String) : PurchaseResult
}

class PurchaseService {

    /**
     * Completes a premium costume purchase after user confirmation.
     * Currently runs in test-unlock mode; replace the body with Google Play BillingClient
     * launchBillingFlow + acknowledgePurchase when publishing to Play Console.
     */
    suspend fun completePremiumPurchase(costume: CostumeItem): PurchaseResult {
        val premium = costume.pricing as? CostumePricing.Premium
            ?: return PurchaseResult.Error("Bu kostüm premium satın alma ürünü değil.")

        // Simulate brief store verification handshake
        delay(350L)

        val testOrderId = "TEST_PLAY_${premium.productId}_${System.currentTimeMillis()}"
        return PurchaseResult.Success(
            costumeId = costume.id,
            orderId = testOrderId
        )
    }
}
