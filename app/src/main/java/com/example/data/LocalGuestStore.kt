package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID
import kotlin.random.Random

/**
 * Device-local persistence for Guest mode using SharedPreferences so guests can
 * immediately browse, save contact details, pin their LaLuna x Stampee loyalty card,
 * and track order history without requiring Google Sign-In or touching Firestore.
 */
data class CompletedLoyaltyCard(
    val uniqueId: String,
    val cardUrl: String,
    val stamps: Int,
    val completedAtMillis: Long
)

class LocalGuestStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profileFlow = MutableStateFlow(loadProfile())
    val profileFlow: StateFlow<UserProfile?> = _profileFlow.asStateFlow()

    private val _ordersFlow = MutableStateFlow(loadOrders())
    val ordersFlow: StateFlow<List<CafeOrder>> = _ordersFlow.asStateFlow()

    private val _completedCardsFlow = MutableStateFlow(loadCompletedCards())
    val completedCardsFlow: StateFlow<List<CompletedLoyaltyCard>> = _completedCardsFlow.asStateFlow()

    fun recordCompletedLoyaltyCard(uniqueId: String, cardUrl: String, stamps: Int) {
        val cleanId = uniqueId.trim()
        val cleanUrl = cardUrl.trim()
        if (cleanId.isBlank() && cleanUrl.isBlank()) return
        val existing = _completedCardsFlow.value
        if (existing.any { it.uniqueId == cleanId && cleanId.isNotBlank() }) return
        val entry = CompletedLoyaltyCard(
            uniqueId = cleanId,
            cardUrl = cleanUrl,
            stamps = stamps.coerceAtLeast(MenuCatalog.POINTS_FOR_FREE_DRINK),
            completedAtMillis = System.currentTimeMillis()
        )
        val updated = listOf(entry) + existing
        persistCompletedCards(updated)
        _completedCardsFlow.value = updated
    }

    fun saveContactInfo(name: String, phone: String): Result<Unit> {
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.trim().take(30)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Full name is required."))

        val current = _profileFlow.value ?: UserProfile(id = GUEST_ID, userId = GUEST_ID)
        val updated = current.copy(
            id = GUEST_ID,
            userId = GUEST_ID,
            name = cleanName,
            phone = cleanPhone,
            updatedAt = Timestamp.now()
        )
        persistProfile(updated)
        _profileFlow.value = updated
        return Result.success(Unit)
    }

    fun saveLoyaltyCard(name: String, phone: String, cardUrl: String): Result<String> {
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.trim().take(30)
        val cleanCardUrl = cardUrl.trim().take(300)
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) {
            return Result.failure(IllegalArgumentException("Full name and mobile number are required."))
        }

        val digitsOnly = cleanPhone.filter { it.isDigit() }
        val suffix = if (digitsOnly.length >= 4) {
            digitsOnly.takeLast(4)
        } else {
            Random.nextInt(1000, 10000).toString()
        }
        val memberId = "LL-$suffix"

        val current = _profileFlow.value ?: UserProfile(id = GUEST_ID, userId = GUEST_ID)
        val updated = current.copy(
            id = GUEST_ID,
            userId = GUEST_ID,
            name = cleanName,
            phone = cleanPhone,
            loyaltyMemberId = memberId,
            loyaltyName = cleanName,
            loyaltyPhone = cleanPhone,
            loyaltyCardUrl = cleanCardUrl,
            loyaltyActive = true,
            updatedAt = Timestamp.now()
        )
        persistProfile(updated)
        _profileFlow.value = updated
        return Result.success(memberId)
    }

    fun addOrder(
        orderRef: String,
        orderMode: OrderMode,
        customerName: String,
        customerPhone: String,
        memberId: String?,
        modeDetails: String,
        itemsSummary: String,
        itemCount: Int,
        subtotal: Int,
        deliveryFee: Int,
        paymentMethod: String,
        orderSlip: String
    ): Result<String> {
        val orderId = "guest_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val now = Timestamp.now()
        val newOrder = CafeOrder(
            id = orderId,
            userId = GUEST_ID,
            orderRef = orderRef.trim().take(24),
            orderMode = orderMode.wireValue,
            customerName = customerName.trim().take(80),
            customerPhone = customerPhone.trim().take(30),
            memberId = memberId?.trim()?.take(32).orEmpty(),
            modeDetails = modeDetails.trim().take(400),
            itemsSummary = itemsSummary.trim().take(2000),
            itemCount = itemCount.coerceIn(1, 100).toLong(),
            subtotal = subtotal.coerceIn(1, 500000).toLong(),
            deliveryFee = deliveryFee.coerceIn(0, 10000).toLong(),
            total = (subtotal.coerceIn(1, 500000) + deliveryFee.coerceIn(0, 10000)).toLong(),
            paymentMethod = paymentMethod.trim().take(40),
            orderSlip = orderSlip.trim().take(4000),
            status = OrderStatus.PENDING.wireValue,
            createdAt = now,
            updatedAt = now
        )
        val updatedList = listOf(newOrder) + _ordersFlow.value
        persistOrders(updatedList)
        _ordersFlow.value = updatedList
        return Result.success(orderId)
    }

    fun updateOrderStatus(orderId: String, newStatus: String): Result<Unit> {
        val target = OrderStatus.entries.firstOrNull { it.wireValue == newStatus }
            ?: return Result.failure(IllegalArgumentException("Invalid status."))
        if (target == OrderStatus.PENDING) {
            return Result.failure(IllegalArgumentException("Cannot transition back to pending."))
        }
        var changed = false
        val updatedList = _ordersFlow.value.map { order ->
            val current = order.resolvedStatus()
            if (order.id == orderId && current.canTransitionTo(target)) {
                changed = true
                order.copy(status = target.wireValue, updatedAt = Timestamp.now())
            } else {
                order
            }
        }
        if (!changed) {
            return Result.failure(IllegalStateException("Order status transition not allowed."))
        }
        persistOrders(updatedList)
        _ordersFlow.value = updatedList
        return Result.success(Unit)
    }

    fun deleteOrder(orderId: String): Result<Unit> {
        if (orderId.isBlank()) {
            return Result.failure(IllegalArgumentException("Order ID must not be blank."))
        }
        val currentList = _ordersFlow.value
        val updatedList = currentList.filterNot { it.id == orderId }
        if (updatedList.size == currentList.size) {
            return Result.failure(IllegalStateException("Order not found."))
        }
        persistOrders(updatedList)
        _ordersFlow.value = updatedList
        return Result.success(Unit)
    }

    private fun loadProfile(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return try {
            val json = JSONObject(raw)
            UserProfile(
                id = GUEST_ID,
                userId = GUEST_ID,
                name = json.optString("name", ""),
                email = "",
                phone = json.optString("phone", ""),
                loyaltyMemberId = json.optString("loyaltyMemberId", ""),
                loyaltyName = json.optString("loyaltyName", ""),
                loyaltyPhone = json.optString("loyaltyPhone", ""),
                loyaltyCardUrl = json.optString("loyaltyCardUrl", ""),
                loyaltyActive = json.optBoolean("loyaltyActive", false),
                loyaltyPoints = json.optLong("loyaltyPoints", 0L),
                totalPointsEarned = json.optLong("totalPointsEarned", 0L),
                freeDrinksRedeemed = json.optLong("freeDrinksRedeemed", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun persistProfile(profile: UserProfile) {
        val json = JSONObject().apply {
            put("name", profile.name)
            put("phone", profile.phone)
            put("loyaltyMemberId", profile.loyaltyMemberId)
            put("loyaltyName", profile.loyaltyName)
            put("loyaltyPhone", profile.loyaltyPhone)
            put("loyaltyCardUrl", profile.loyaltyCardUrl)
            put("loyaltyActive", profile.loyaltyActive)
            put("loyaltyPoints", profile.loyaltyPoints)
            put("totalPointsEarned", profile.totalPointsEarned)
            put("freeDrinksRedeemed", profile.freeDrinksRedeemed)
        }
        prefs.edit().putString(KEY_PROFILE, json.toString()).apply()
    }

    private fun loadOrders(): List<CafeOrder> {
        val raw = prefs.getString(KEY_ORDERS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val createdMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    val updatedMillis = obj.optLong("updatedAtMillis", createdMillis)
                    add(
                        CafeOrder(
                            id = obj.optString("id", ""),
                            userId = GUEST_ID,
                            orderRef = obj.optString("orderRef", ""),
                            orderMode = obj.optString("orderMode", "delivery"),
                            customerName = obj.optString("customerName", ""),
                            customerPhone = obj.optString("customerPhone", ""),
                            memberId = obj.optString("memberId", ""),
                            modeDetails = obj.optString("modeDetails", ""),
                            itemsSummary = obj.optString("itemsSummary", ""),
                            itemCount = obj.optLong("itemCount", 1L),
                            subtotal = obj.optLong("subtotal", 0L),
                            deliveryFee = obj.optLong("deliveryFee", 0L),
                            total = obj.optLong("total", 0L),
                            paymentMethod = obj.optString("paymentMethod", "GCash"),
                            orderSlip = obj.optString("orderSlip", ""),
                            status = obj.optString("status", OrderStatus.PENDING.wireValue),
                            createdAt = Timestamp(Date(createdMillis)),
                            updatedAt = Timestamp(Date(updatedMillis))
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistOrders(orders: List<CafeOrder>) {
        val array = JSONArray()
        orders.take(100).forEach { order ->
            val obj = JSONObject().apply {
                put("id", order.id)
                put("orderRef", order.orderRef)
                put("orderMode", order.orderMode)
                put("customerName", order.customerName)
                put("customerPhone", order.customerPhone)
                put("memberId", order.memberId)
                put("modeDetails", order.modeDetails)
                put("itemsSummary", order.itemsSummary)
                put("itemCount", order.itemCount)
                put("subtotal", order.subtotal)
                put("deliveryFee", order.deliveryFee)
                put("total", order.total)
                put("paymentMethod", order.paymentMethod)
                put("orderSlip", order.orderSlip)
                put("status", order.status)
                put("createdAtMillis", order.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                put("updatedAtMillis", order.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_ORDERS, array.toString()).apply()
    }

    private fun loadCompletedCards(): List<CompletedLoyaltyCard> {
        val raw = prefs.getString(KEY_COMPLETED_CARDS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        CompletedLoyaltyCard(
                            uniqueId = obj.optString("uniqueId", ""),
                            cardUrl = obj.optString("cardUrl", ""),
                            stamps = obj.optInt("stamps", MenuCatalog.POINTS_FOR_FREE_DRINK),
                            completedAtMillis = obj.optLong("completedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistCompletedCards(cards: List<CompletedLoyaltyCard>) {
        val array = JSONArray()
        cards.take(50).forEach { card ->
            val obj = JSONObject().apply {
                put("uniqueId", card.uniqueId)
                put("cardUrl", card.cardUrl)
                put("stamps", card.stamps)
                put("completedAtMillis", card.completedAtMillis)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_COMPLETED_CARDS, array.toString()).apply()
    }

    private companion object {
        const val PREFS_NAME = "laluna_guest_prefs"
        const val KEY_PROFILE = "guest_profile_json"
        const val KEY_ORDERS = "guest_orders_json"
        const val KEY_COMPLETED_CARDS = "completed_loyalty_cards_json"
        const val GUEST_ID = "guest_local"
    }
}
