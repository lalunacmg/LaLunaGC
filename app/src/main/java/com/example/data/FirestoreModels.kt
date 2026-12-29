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
    val birthday: String = "",
    val defaultDeliveryAddress: String = "",
    val deliveryNotes: String = "",
    val preferredOrderMode: String = "",
    val preferredSeatingArea: String = "",
    val preferredPaymentMethod: String = "",
    val loyaltyMemberId: String = "",
    val loyaltyName: String = "",
    val loyaltyPhone: String = "",
    val loyaltyEmail: String = "",
    val loyaltyCardUrl: String = "",
    val loyaltyCardUniqueId: String = "",
    val loyaltyActive: Boolean = false,
    val loyaltyStatus: String = "not_enrolled",
    val loyaltyTier: String = "EMBER MEMBER",
    val loyaltyStamps: Long = 0L,
    val loyaltyMaxStamps: Long = 8L,
    val loyaltyPoints: Long = 0L,
    val totalPointsEarned: Long = 0L,
    val completedCardsCount: Long = 0L,
    val freeDrinksRedeemed: Long = 0L,
    val totalOrdersCount: Long = 0L,
    val lifetimeSpend: Long = 0L,
    val loyaltyEnrolledAt: Timestamp? = null,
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
            completedCardsCount >= 3L || totalPointsEarned >= 50L || lifetimeSpend >= 10000L -> "LALUNA VIP"
            completedCardsCount >= 1L || totalPointsEarned >= 20L || lifetimeSpend >= 3000L -> "GOLDEN MOON"
            loyaltyTier.isNotBlank() -> loyaltyTier
            else -> "EMBER MEMBER"
        }

    fun resolvedOrderMode(): OrderMode? =
        OrderMode.entries.firstOrNull { it.wireValue == preferredOrderMode }

    fun resolvedSeatingArea(): SeatingArea? =
        SeatingArea.entries.firstOrNull { it.label == preferredSeatingArea }

    fun resolvedPaymentMethod(): PaymentMethod? =
        PaymentMethod.entries.firstOrNull { it.label == preferredPaymentMethod }
}

@Keep
@IgnoreExtraProperties
data class LoyaltyCardRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberId: String = "",
    val cardUniqueId: String = "",
    val cardUrl: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val stampsEarned: Long = 0L,
    val maxStamps: Long = 8L,
    val status: String = "active",
    val rewardDescription: String = "8th Drink FREE",
    val enrolledAt: Timestamp? = null,
    val completedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class OrderStatus(
    val wireValue: String,
    val stepIndex: Int
) {
    PENDING("pending", 0),
    CONFIRMED("confirmed", 1),
    READY("ready", 2),
    COMPLETED("completed", 3),
    CANCELLED("cancelled", -1);

    val isActiveTracking: Boolean
        get() = this == PENDING || this == CONFIRMED || this == READY

    val isTerminal: Boolean
        get() = this == COMPLETED || this == CANCELLED

    fun displayLabel(mode: OrderMode): String = when (this) {
        PENDING -> "Pending"
        CONFIRMED -> "Confirmed"
        READY -> when (mode) {
            OrderMode.PICKUP -> "Ready for Pickup"
            OrderMode.DELIVERY -> "Out for Delivery"
            OrderMode.DINE_IN -> "Ready to Serve"
        }
        COMPLETED -> "Completed"
        CANCELLED -> "Cancelled"
    }

    fun shortReadyStepLabel(mode: OrderMode): String = when (mode) {
        OrderMode.PICKUP -> "Ready for\nPickup"
        OrderMode.DELIVERY -> "Out for\nDelivery"
        OrderMode.DINE_IN -> "Ready to\nServe"
    }

    fun staffUpdateMessage(mode: OrderMode): String = when (this) {
        PENDING -> if (mode == OrderMode.DELIVERY) {
            "Sent via Messenger — waiting for Cafe staff to receive & confirm (20–30 mins prep once confirmed)."
        } else {
            "Order sent to LaLuna counter — waiting for staff confirmation…"
        }
        CONFIRMED -> if (mode == OrderMode.DELIVERY) {
            "Received through Messenger! Preparing your order — usually takes 20–30 mins before Out for Delivery."
        } else {
            "Cafe staff confirmed! Kitchen & barista are preparing your order."
        }
        READY -> when (mode) {
            OrderMode.PICKUP -> "Your order is freshly packed & ready for pickup at the counter!"
            OrderMode.DELIVERY -> "Your order is Out for Delivery! Rider is on the way to your location."
            OrderMode.DINE_IN -> "Your order is freshly prepared & ready at your table!"
        }
        COMPLETED -> "Order received — thank you for choosing LaLuna Grill + Cafe!"
        CANCELLED -> "This order has been cancelled."
    }

    fun nextSimulatedStaffStatus(): OrderStatus? = when (this) {
        PENDING -> CONFIRMED
        CONFIRMED -> READY
        else -> null
    }

    fun canTransitionTo(target: OrderStatus): Boolean = when (this) {
        PENDING -> target == CONFIRMED || target == READY || target == COMPLETED || target == CANCELLED
        CONFIRMED -> target == READY || target == COMPLETED || target == CANCELLED
        READY -> target == COMPLETED || target == CANCELLED
        COMPLETED, CANCELLED -> false
    }

    companion object {
        fun fromWire(raw: String?): OrderStatus = when (raw?.trim()?.lowercase()) {
            "pending", "sent", "", null -> PENDING
            "confirmed" -> CONFIRMED
            "ready" -> READY
            "completed" -> COMPLETED
            "cancelled" -> CANCELLED
            else -> PENDING
        }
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
    val customerEmail: String = "",
    val memberId: String = "",
    val loyaltyCardUniqueId: String = "",
    val seatingArea: String = "",
    val deliveryAddress: String = "",
    val modeDetails: String = "",
    val itemsSummary: String = "",
    val itemCount: Long = 0L,
    val subtotal: Long = 0L,
    val deliveryFee: Long = 0L,
    val total: Long = 0L,
    val paymentMethod: String = "GCash",
    val orderSlip: String = "",
    val status: String = OrderStatus.PENDING.wireValue,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedOrderMode(): OrderMode =
        OrderMode.entries.firstOrNull { it.wireValue == orderMode } ?: OrderMode.DELIVERY

    fun resolvedStatus(): OrderStatus = OrderStatus.fromWire(status)
}
