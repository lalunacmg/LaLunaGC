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
 * immediately browse, save customer & loyalty details, pin their LaLuna x Stampee
 * loyalty card history, and track order history without requiring Google Sign-In.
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

    private val _loyaltyCardsFlow = MutableStateFlow(loadLoyaltyCards())
    val loyaltyCardsFlow: StateFlow<List<LoyaltyCardRecord>> = _loyaltyCardsFlow.asStateFlow()

    fun recordCompletedLoyaltyCard(uniqueId: String, cardUrl: String, stamps: Int) {
        val cleanId = uniqueId.trim()
        val cleanUrl = cardUrl.trim()
        if (cleanId.isBlank() && cleanUrl.isBlank()) return
        val existing = _completedCardsFlow.value
        if (existing.none { it.uniqueId == cleanId && cleanId.isNotBlank() }) {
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

        val currentProfile = _profileFlow.value
        upsertLoyaltyCardRecord(
            memberId = currentProfile?.loyaltyMemberId.orEmpty().ifBlank { "LL-GUEST" },
            cardUniqueId = cleanId.ifBlank { "archived_${System.currentTimeMillis()}" },
            cardUrl = cleanUrl,
            customerName = currentProfile?.loyaltyName?.ifBlank { currentProfile.name }.orEmpty().ifBlank { "LaLuna Member" },
            customerPhone = currentProfile?.loyaltyPhone?.ifBlank { currentProfile.phone }.orEmpty().ifBlank { "Pending" },
            customerEmail = currentProfile?.loyaltyEmail?.ifBlank { currentProfile.email }.orEmpty(),
            stampsEarned = stamps.coerceIn(0, 20),
            maxStamps = currentProfile?.loyaltyMaxStamps?.toInt()?.coerceIn(1, 20) ?: 8,
            status = "archived"
        )
    }

    fun upsertLoyaltyCardRecord(
        memberId: String,
        cardUniqueId: String,
        cardUrl: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String = "",
        stampsEarned: Int = 0,
        maxStamps: Int = 8,
        status: String = "active"
    ) {
        val cleanUniqueId = cardUniqueId.trim().take(64)
        if (cleanUniqueId.isEmpty()) return
        val now = Timestamp.now()
        val existingList = _loyaltyCardsFlow.value
        val existingMatch = existingList.firstOrNull { it.cardUniqueId == cleanUniqueId }
        val updatedRecord = if (existingMatch != null) {
            if (existingMatch.status in setOf("archived", "redeemed")) return
            existingMatch.copy(
                memberId = memberId.trim().take(32).ifBlank { existingMatch.memberId },
                cardUrl = cardUrl.trim().take(300).ifBlank { existingMatch.cardUrl },
                customerName = customerName.trim().take(80).ifBlank { existingMatch.customerName },
                customerPhone = customerPhone.trim().take(30).ifBlank { existingMatch.customerPhone },
                customerEmail = customerEmail.trim().take(120).ifBlank { existingMatch.customerEmail },
                stampsEarned = stampsEarned.coerceIn(0, 20).toLong(),
                maxStamps = maxStamps.coerceIn(1, 20).toLong(),
                status = status,
                completedAt = if (status in setOf("completed", "archived", "redeemed")) existingMatch.completedAt ?: now else existingMatch.completedAt,
                updatedAt = now
            )
        } else {
            LoyaltyCardRecord(
                id = cleanUniqueId,
                userId = GUEST_ID,
                memberId = memberId.trim().take(32).ifBlank { "LL-GUEST" },
                cardUniqueId = cleanUniqueId,
                cardUrl = cardUrl.trim().take(300),
                customerName = customerName.trim().take(80).ifBlank { "LaLuna Member" },
                customerPhone = customerPhone.trim().take(30).ifBlank { "Pending" },
                customerEmail = customerEmail.trim().take(120),
                stampsEarned = stampsEarned.coerceIn(0, 20).toLong(),
                maxStamps = maxStamps.coerceIn(1, 20).toLong(),
                status = status,
                rewardDescription = "8th Drink FREE",
                enrolledAt = now,
                completedAt = if (status in setOf("completed", "archived", "redeemed")) now else null,
                updatedAt = now
            )
        }
        val nextList = listOf(updatedRecord) + existingList.filterNot { it.cardUniqueId == cleanUniqueId }
        persistLoyaltyCards(nextList)
        _loyaltyCardsFlow.value = nextList
    }

    fun saveCustomerProfile(
        name: String,
        phone: String,
        email: String = "",
        birthday: String = "",
        defaultDeliveryAddress: String = "",
        deliveryNotes: String = "",
        preferredOrderMode: OrderMode? = null,
        preferredSeatingArea: SeatingArea? = null,
        preferredPaymentMethod: PaymentMethod? = null
    ): Result<Unit> {
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.trim().take(30)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Full name is required."))

        val current = _profileFlow.value ?: UserProfile(id = GUEST_ID, userId = GUEST_ID)
        val updated = current.copy(
            id = GUEST_ID,
            userId = GUEST_ID,
            name = cleanName,
            email = email.trim().take(120),
            phone = cleanPhone,
            birthday = birthday.trim().take(20),
            defaultDeliveryAddress = defaultDeliveryAddress.trim().take(300),
            deliveryNotes = deliveryNotes.trim().take(200),
            preferredOrderMode = preferredOrderMode?.wireValue ?: current.preferredOrderMode,
            preferredSeatingArea = preferredSeatingArea?.label ?: current.preferredSeatingArea,
            preferredPaymentMethod = preferredPaymentMethod?.label ?: current.preferredPaymentMethod,
            updatedAt = Timestamp.now()
        )
        persistProfile(updated)
        _profileFlow.value = updated
        return Result.success(Unit)
    }

    fun saveLoyaltyCard(
        name: String,
        phone: String,
        cardUrl: String,
        email: String = "",
        stamps: Int = 0,
        maxStamps: Int = 8,
        status: String? = null,
        incrementCompletedCards: Boolean = false
    ): Result<String> {
        val cleanName = name.trim().take(80)
        val cleanPhone = phone.trim().take(30)
        val cleanCardUrl = cardUrl.trim().take(300)
        val cleanEmail = email.trim().take(120)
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
        val uniqueId = MenuCatalog.extractStampeeCardUniqueId(cleanCardUrl)?.take(64).orEmpty()
        val hasValidCard = uniqueId.isNotBlank()
        val clampedMax = maxStamps.coerceIn(1, 20)
        val clampedStamps = stamps.coerceIn(0, 20)
        val resolvedStatus = status ?: when {
            !hasValidCard -> "not_enrolled"
            clampedStamps >= clampedMax -> "completed"
            else -> "active"
        }

        val current = _profileFlow.value ?: UserProfile(id = GUEST_ID, userId = GUEST_ID)
        val nextCompleted = if (incrementCompletedCards) current.completedCardsCount + 1L else current.completedCardsCount
        val now = Timestamp.now()
        val updated = current.copy(
            id = GUEST_ID,
            userId = GUEST_ID,
            name = cleanName,
            email = cleanEmail.ifBlank { current.email },
            phone = cleanPhone,
            loyaltyMemberId = memberId,
            loyaltyName = cleanName,
            loyaltyPhone = cleanPhone,
            loyaltyEmail = cleanEmail.ifBlank { current.loyaltyEmail },
            loyaltyCardUrl = cleanCardUrl,
            loyaltyCardUniqueId = uniqueId,
            loyaltyActive = hasValidCard,
            loyaltyStatus = resolvedStatus,
            loyaltyStamps = clampedStamps.toLong(),
            loyaltyMaxStamps = clampedMax.toLong(),
            completedCardsCount = nextCompleted,
            loyaltyEnrolledAt = if (hasValidCard) current.loyaltyEnrolledAt ?: now else current.loyaltyEnrolledAt,
            updatedAt = now
        )
        persistProfile(updated)
        _profileFlow.value = updated

        if (hasValidCard) {
            upsertLoyaltyCardRecord(
                memberId = memberId,
                cardUniqueId = uniqueId,
                cardUrl = cleanCardUrl,
                customerName = cleanName,
                customerPhone = cleanPhone,
                customerEmail = updated.loyaltyEmail,
                stampsEarned = clampedStamps,
                maxStamps = clampedMax,
                status = if (clampedStamps >= clampedMax) "completed" else "active"
            )
        }
        return Result.success(memberId)
    }

    fun syncLiveLoyaltyStamps(liveCard: StampeeLiveCard) {
        val current = _profileFlow.value ?: UserProfile(id = GUEST_ID, userId = GUEST_ID)
        val clampedMax = liveCard.totalStamps.coerceIn(1, 20)
        val clampedStamps = liveCard.stamps.coerceIn(0, 20)
        val nextStatus = if (liveCard.isCompleted || clampedStamps >= clampedMax) "completed" else "active"
        val resolvedCardUrl = current.loyaltyCardUrl.takeIf { it.isNotBlank() }
            ?: "${StampeeService.PUBLIC_CARD_BASE_URL}${liveCard.uniqueId}"
        val updated = current.copy(
            loyaltyCardUniqueId = liveCard.uniqueId.take(64),
            loyaltyCardUrl = resolvedCardUrl.take(300),
            loyaltyName = liveCard.customerName.ifBlank { current.loyaltyName },
            loyaltyActive = true,
            loyaltyStatus = nextStatus,
            loyaltyStamps = clampedStamps.toLong(),
            loyaltyMaxStamps = clampedMax.toLong(),
            loyaltyEnrolledAt = current.loyaltyEnrolledAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        persistProfile(updated)
        _profileFlow.value = updated

        upsertLoyaltyCardRecord(
            memberId = updated.loyaltyMemberId.ifBlank { "LL-GUEST" },
            cardUniqueId = liveCard.uniqueId,
            cardUrl = resolvedCardUrl,
            customerName = updated.loyaltyName.ifBlank { updated.name.ifBlank { "LaLuna Member" } },
            customerPhone = updated.loyaltyPhone.ifBlank { updated.phone.ifBlank { "Pending" } },
            customerEmail = updated.loyaltyEmail.ifBlank { updated.email },
            stampsEarned = clampedStamps,
            maxStamps = clampedMax,
            status = nextStatus
        )
    }

    fun recordOrderStats(
        customerName: String,
        customerPhone: String,
        orderMode: OrderMode,
        seatingArea: SeatingArea?,
        paymentMethod: PaymentMethod,
        deliveryAddress: String,
        deliveryNotes: String,
        orderTotal: Int
    ) {
        val current = _profileFlow.value ?: UserProfile(id = GUEST_ID, userId = GUEST_ID)
        val updated = current.copy(
            id = GUEST_ID,
            userId = GUEST_ID,
            name = customerName.trim().take(80).ifBlank { current.name },
            phone = customerPhone.trim().take(30).ifBlank { current.phone },
            defaultDeliveryAddress = deliveryAddress.trim().take(300).ifBlank { current.defaultDeliveryAddress },
            deliveryNotes = deliveryNotes.trim().take(200).ifBlank { current.deliveryNotes },
            preferredOrderMode = orderMode.wireValue,
            preferredSeatingArea = seatingArea?.label ?: current.preferredSeatingArea,
            preferredPaymentMethod = paymentMethod.label,
            totalOrdersCount = current.totalOrdersCount + 1L,
            lifetimeSpend = current.lifetimeSpend + orderTotal.coerceAtLeast(0).toLong(),
            updatedAt = Timestamp.now()
        )
        persistProfile(updated)
        _profileFlow.value = updated
    }

    fun addOrder(
        orderRef: String,
        orderMode: OrderMode,
        customerName: String,
        customerPhone: String,
        customerEmail: String? = null,
        memberId: String? = null,
        loyaltyCardUniqueId: String? = null,
        seatingArea: String? = null,
        deliveryAddress: String? = null,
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
            customerEmail = customerEmail?.trim()?.take(120).orEmpty(),
            memberId = memberId?.trim()?.take(32).orEmpty(),
            loyaltyCardUniqueId = loyaltyCardUniqueId?.trim()?.take(64).orEmpty(),
            seatingArea = seatingArea?.trim()?.take(40).orEmpty(),
            deliveryAddress = deliveryAddress?.trim()?.take(300).orEmpty(),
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
            val enrolledMillis = json.optLong("loyaltyEnrolledAtMillis", 0L)
            UserProfile(
                id = GUEST_ID,
                userId = GUEST_ID,
                name = json.optString("name", ""),
                email = json.optString("email", ""),
                phone = json.optString("phone", ""),
                birthday = json.optString("birthday", ""),
                defaultDeliveryAddress = json.optString("defaultDeliveryAddress", ""),
                deliveryNotes = json.optString("deliveryNotes", ""),
                preferredOrderMode = json.optString("preferredOrderMode", ""),
                preferredSeatingArea = json.optString("preferredSeatingArea", ""),
                preferredPaymentMethod = json.optString("preferredPaymentMethod", ""),
                loyaltyMemberId = json.optString("loyaltyMemberId", ""),
                loyaltyName = json.optString("loyaltyName", ""),
                loyaltyPhone = json.optString("loyaltyPhone", ""),
                loyaltyEmail = json.optString("loyaltyEmail", ""),
                loyaltyCardUrl = json.optString("loyaltyCardUrl", ""),
                loyaltyCardUniqueId = json.optString("loyaltyCardUniqueId", ""),
                loyaltyActive = json.optBoolean("loyaltyActive", false),
                loyaltyStatus = json.optString("loyaltyStatus", "not_enrolled"),
                loyaltyTier = json.optString("loyaltyTier", "EMBER MEMBER"),
                loyaltyStamps = json.optLong("loyaltyStamps", 0L),
                loyaltyMaxStamps = json.optLong("loyaltyMaxStamps", 8L),
                loyaltyPoints = json.optLong("loyaltyPoints", 0L),
                totalPointsEarned = json.optLong("totalPointsEarned", 0L),
                completedCardsCount = json.optLong("completedCardsCount", 0L),
                freeDrinksRedeemed = json.optLong("freeDrinksRedeemed", 0L),
                totalOrdersCount = json.optLong("totalOrdersCount", 0L),
                lifetimeSpend = json.optLong("lifetimeSpend", 0L),
                loyaltyEnrolledAt = if (enrolledMillis > 0L) Timestamp(Date(enrolledMillis)) else null
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun persistProfile(profile: UserProfile) {
        val json = JSONObject().apply {
            put("name", profile.name)
            put("email", profile.email)
            put("phone", profile.phone)
            put("birthday", profile.birthday)
            put("defaultDeliveryAddress", profile.defaultDeliveryAddress)
            put("deliveryNotes", profile.deliveryNotes)
            put("preferredOrderMode", profile.preferredOrderMode)
            put("preferredSeatingArea", profile.preferredSeatingArea)
            put("preferredPaymentMethod", profile.preferredPaymentMethod)
            put("loyaltyMemberId", profile.loyaltyMemberId)
            put("loyaltyName", profile.loyaltyName)
            put("loyaltyPhone", profile.loyaltyPhone)
            put("loyaltyEmail", profile.loyaltyEmail)
            put("loyaltyCardUrl", profile.loyaltyCardUrl)
            put("loyaltyCardUniqueId", profile.loyaltyCardUniqueId)
            put("loyaltyActive", profile.loyaltyActive)
            put("loyaltyStatus", profile.loyaltyStatus)
            put("loyaltyTier", profile.loyaltyTier)
            put("loyaltyStamps", profile.loyaltyStamps)
            put("loyaltyMaxStamps", profile.loyaltyMaxStamps)
            put("loyaltyPoints", profile.loyaltyPoints)
            put("totalPointsEarned", profile.totalPointsEarned)
            put("completedCardsCount", profile.completedCardsCount)
            put("freeDrinksRedeemed", profile.freeDrinksRedeemed)
            put("totalOrdersCount", profile.totalOrdersCount)
            put("lifetimeSpend", profile.lifetimeSpend)
            put("loyaltyEnrolledAtMillis", profile.loyaltyEnrolledAt?.toDate()?.time ?: 0L)
        }
        prefs.edit().putString(KEY_PROFILE, json.toString()).apply()
    }

    private fun loadLoyaltyCards(): List<LoyaltyCardRecord> {
        val raw = prefs.getString(KEY_LOYALTY_CARDS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val enrolledMillis = obj.optLong("enrolledAtMillis", System.currentTimeMillis())
                    val completedMillis = obj.optLong("completedAtMillis", 0L)
                    val updatedMillis = obj.optLong("updatedAtMillis", enrolledMillis)
                    add(
                        LoyaltyCardRecord(
                            id = obj.optString("id", obj.optString("cardUniqueId", "")),
                            userId = GUEST_ID,
                            memberId = obj.optString("memberId", ""),
                            cardUniqueId = obj.optString("cardUniqueId", ""),
                            cardUrl = obj.optString("cardUrl", ""),
                            customerName = obj.optString("customerName", ""),
                            customerPhone = obj.optString("customerPhone", ""),
                            customerEmail = obj.optString("customerEmail", ""),
                            stampsEarned = obj.optLong("stampsEarned", 0L),
                            maxStamps = obj.optLong("maxStamps", 8L),
                            status = obj.optString("status", "active"),
                            rewardDescription = obj.optString("rewardDescription", "8th Drink FREE"),
                            enrolledAt = Timestamp(Date(enrolledMillis)),
                            completedAt = if (completedMillis > 0L) Timestamp(Date(completedMillis)) else null,
                            updatedAt = Timestamp(Date(updatedMillis))
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistLoyaltyCards(cards: List<LoyaltyCardRecord>) {
        val array = JSONArray()
        cards.take(50).forEach { card ->
            val obj = JSONObject().apply {
                put("id", card.id)
                put("memberId", card.memberId)
                put("cardUniqueId", card.cardUniqueId)
                put("cardUrl", card.cardUrl)
                put("customerName", card.customerName)
                put("customerPhone", card.customerPhone)
                put("customerEmail", card.customerEmail)
                put("stampsEarned", card.stampsEarned)
                put("maxStamps", card.maxStamps)
                put("status", card.status)
                put("rewardDescription", card.rewardDescription)
                put("enrolledAtMillis", card.enrolledAt?.toDate()?.time ?: System.currentTimeMillis())
                put("completedAtMillis", card.completedAt?.toDate()?.time ?: 0L)
                put("updatedAtMillis", card.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_LOYALTY_CARDS, array.toString()).apply()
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
                            customerEmail = obj.optString("customerEmail", ""),
                            memberId = obj.optString("memberId", ""),
                            loyaltyCardUniqueId = obj.optString("loyaltyCardUniqueId", ""),
                            seatingArea = obj.optString("seatingArea", ""),
                            deliveryAddress = obj.optString("deliveryAddress", ""),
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
                put("customerEmail", order.customerEmail)
                put("memberId", order.memberId)
                put("loyaltyCardUniqueId", order.loyaltyCardUniqueId)
                put("seatingArea", order.seatingArea)
                put("deliveryAddress", order.deliveryAddress)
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
        const val KEY_LOYALTY_CARDS = "guest_loyalty_cards_json"
        const val GUEST_ID = "guest_local"
    }
}
