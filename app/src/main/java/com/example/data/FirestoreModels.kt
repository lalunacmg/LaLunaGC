package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val loyaltyMemberId: String = "",
    val loyaltyName: String = "",
    val loyaltyPhone: String = "",
    val loyaltyCardUrl: String = "",
    val loyaltyActive: Boolean = false,
    val loyaltyPoints: Long = 0L,
    val totalPointsEarned: Long = 0L,
    val freeDrinksRedeemed: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val canRedeemFreeDrink: Boolean
        get() = loyaltyPoints >= MenuCatalog.POINTS_FOR_FREE_DRINK

    val pointsRemainingForFreeDrink: Int
        get() = (MenuCatalog.POINTS_FOR_FREE_DRINK - loyaltyPoints.toInt()).coerceAtLeast(0)

    val freeDrinkProgressFraction: Float
        get() = (loyaltyPoints.toFloat() / MenuCatalog.POINTS_FOR_FREE_DRINK.toFloat()).coerceIn(0f, 1f)

    val loyaltyTierLabel: String
        get() = when {
            totalPointsEarned >= 50L -> "LALUNA VIP"
            totalPointsEarned >= 20L -> "GOLDEN MOON"
            else -> "EMBER MEMBER"
        }
}

@Keep
@IgnoreExtraProperties
data class CafeOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderRef: String = "",
    val orderMode: String = "delivery",
    val customerName: String = "",
    val customerPhone: String = "",
    val memberId: String = "",
    val modeDetails: String = "",
    val itemsSummary: String = "",
    val itemCount: Long = 0L,
    val subtotal: Long = 0L,
    val deliveryFee: Long = 0L,
    val total: Long = 0L,
    val paymentMethod: String = "GCash",
    val orderSlip: String = "",
    val status: String = "sent",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedOrderMode(): OrderMode =
        OrderMode.entries.firstOrNull { it.wireValue == orderMode } ?: OrderMode.DELIVERY
}
