package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class LaLunaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String): String {
        return raw.trim()
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(128)
            .ifBlank { "card_${System.currentTimeMillis()}" }
    }

    private fun computeTier(completedCards: Long, totalPoints: Long, lifetimeSpend: Long): String = when {
        completedCards >= 3L || totalPoints >= 50L || lifetimeSpend >= 10000L -> "LALUNA VIP"
        completedCards >= 1L || totalPoints >= 20L || lifetimeSpend >= 3000L -> "GOLDEN MOON"
        else -> "EMBER MEMBER"
    }

    private fun buildMemberId(cleanPhone: String): String {
        val digitsOnly = cleanPhone.filter { it.isDigit() }
        val suffix = if (digitsOnly.length >= 4) {
            digitsOnly.takeLast(4)
        } else {
            Random.nextInt(1000, 10000).toString()
        }
        return "LL-$suffix"
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLoyaltyCards(userId: String): Flow<List<LoyaltyCardRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/loyaltyCards"
        emitAll(
            db.collection("users").document(uid).collection("loyaltyCards")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LoyaltyCardRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.enrolledAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String?, email: String?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = displayName?.trim()?.take(80).takeUnless { it.isNullOrBlank() } ?: "LaLuna Member"
                val safeEmail = email?.trim()?.take(120) ?: ""
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "email" to safeEmail,
                    "phone" to "",
                    "loyaltyStatus" to "not_enrolled",
                    "loyaltyTier" to "EMBER MEMBER",
                    "loyaltyStamps" to 0,
                    "loyaltyMaxStamps" to 8,
                    "loyaltyPoints" to 0,
                    "totalPointsEarned" to 0,
                    "completedCardsCount" to 0,
                    "freeDrinksRedeemed" to 0,
                    "totalOrdersCount" to 0,
                    "lifetimeSpend" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCustomerProfile(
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().take(30)
            val cleanEmail = email.trim().take(120).ifBlank { auth.currentUser?.email?.trim()?.take(120).orEmpty() }
            val cleanBirthday = birthday.trim().take(20)
            val cleanAddress = defaultDeliveryAddress.trim().take(300)
            val cleanNotes = deliveryNotes.trim().take(200)
            require(cleanName.isNotEmpty()) { "Full name is required." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()

            val commonFields = mapOf<String, Any?>(
                "name" to cleanName,
                "email" to cleanEmail,
                "phone" to cleanPhone,
                "birthday" to cleanBirthday,
                "defaultDeliveryAddress" to cleanAddress,
                "deliveryNotes" to cleanNotes,
                "preferredOrderMode" to preferredOrderMode?.wireValue,
                "preferredSeatingArea" to preferredSeatingArea?.label,
                "preferredPaymentMethod" to preferredPaymentMethod?.label,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            if (existing.exists()) {
                docRef.update(commonFields).await()
            } else {
                val createPayload = commonFields + mapOf(
                    "userId" to uid,
                    "loyaltyStatus" to "not_enrolled",
                    "loyaltyTier" to "EMBER MEMBER",
                    "loyaltyStamps" to 0,
                    "loyaltyMaxStamps" to 8,
                    "loyaltyPoints" to 0,
                    "totalPointsEarned" to 0,
                    "completedCardsCount" to 0,
                    "freeDrinksRedeemed" to 0,
                    "totalOrdersCount" to 0,
                    "lifetimeSpend" to 0,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveLoyaltyCard(
        name: String,
        phone: String,
        cardUrl: String,
        email: String = "",
        stamps: Int = 0,
        maxStamps: Int = 8,
        status: String? = null,
        incrementCompletedCards: Boolean = false
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().take(30)
            val cleanCardUrl = cardUrl.trim().take(300)
            val cleanEmail = email.trim().take(120).ifBlank { auth.currentUser?.email?.trim()?.take(120).orEmpty() }
            require(cleanName.isNotEmpty()) { "Full name is required." }
            require(cleanPhone.isNotEmpty()) { "Registered mobile number is required." }

            val memberId = buildMemberId(cleanPhone)
            val uniqueId = MenuCatalog.extractStampeeCardUniqueId(cleanCardUrl)?.take(64).orEmpty()
            val hasValidCard = uniqueId.isNotBlank()
            val clampedMax = maxStamps.coerceIn(1, 20)
            val clampedStamps = stamps.coerceIn(0, 20)
            val resolvedStatus = status?.takeIf {
                it in setOf("not_enrolled", "active", "completed", "re_enrolled")
            } ?: when {
                !hasValidCard -> "not_enrolled"
                clampedStamps >= clampedMax -> "completed"
                else -> "active"
            }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()

            if (existing.exists()) {
                val existingCompleted = existing.getLong("completedCardsCount") ?: 0L
                val nextCompleted = if (incrementCompletedCards) existingCompleted + 1L else existingCompleted
                val existingTotalPoints = existing.getLong("totalPointsEarned") ?: 0L
                val existingSpend = existing.getLong("lifetimeSpend") ?: 0L
                val nextTier = computeTier(nextCompleted, existingTotalPoints, existingSpend)

                val updateMap = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "loyaltyMemberId" to memberId,
                    "loyaltyName" to cleanName,
                    "loyaltyPhone" to cleanPhone,
                    "loyaltyEmail" to cleanEmail,
                    "loyaltyCardUrl" to cleanCardUrl,
                    "loyaltyCardUniqueId" to uniqueId,
                    "loyaltyActive" to hasValidCard,
                    "loyaltyStatus" to resolvedStatus,
                    "loyaltyTier" to nextTier,
                    "loyaltyStamps" to clampedStamps,
                    "loyaltyMaxStamps" to clampedMax,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail.isNotBlank()) {
                    updateMap["email"] = cleanEmail
                }
                if (incrementCompletedCards) {
                    updateMap["completedCardsCount"] = nextCompleted
                }
                if (hasValidCard && existing.getTimestamp("loyaltyEnrolledAt") == null) {
                    updateMap["loyaltyEnrolledAt"] = FieldValue.serverTimestamp()
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "name" to cleanName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "loyaltyMemberId" to memberId,
                    "loyaltyName" to cleanName,
                    "loyaltyPhone" to cleanPhone,
                    "loyaltyEmail" to cleanEmail,
                    "loyaltyCardUrl" to cleanCardUrl,
                    "loyaltyCardUniqueId" to uniqueId,
                    "loyaltyActive" to hasValidCard,
                    "loyaltyStatus" to resolvedStatus,
                    "loyaltyTier" to "EMBER MEMBER",
                    "loyaltyStamps" to 0,
                    "loyaltyMaxStamps" to clampedMax,
                    "loyaltyPoints" to 0,
                    "totalPointsEarned" to 0,
                    "completedCardsCount" to 0,
                    "freeDrinksRedeemed" to 0,
                    "totalOrdersCount" to 0,
                    "lifetimeSpend" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (hasValidCard) {
                    createMap["loyaltyEnrolledAt"] = FieldValue.serverTimestamp()
                }
                docRef.set(createMap).await()
            }

            if (hasValidCard) {
                upsertLoyaltyCardRecord(
                    memberId = memberId,
                    cardUniqueId = uniqueId,
                    cardUrl = cleanCardUrl,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    customerEmail = cleanEmail,
                    stampsEarned = clampedStamps,
                    maxStamps = clampedMax,
                    status = if (clampedStamps >= clampedMax) "completed" else "active"
                )
            }

            Result.success(memberId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertLoyaltyCardRecord(
        memberId: String,
        cardUniqueId: String,
        cardUrl: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String = "",
        stampsEarned: Int = 0,
        maxStamps: Int = 8,
        status: String = "active"
    ): Result<Unit> {
        val cleanUniqueId = cardUniqueId.trim().take(64)
        if (cleanUniqueId.isEmpty()) return Result.success(Unit)
        val docId = sanitizeDocId(cleanUniqueId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/loyaltyCards/$docId"
        return try {
            val uid = requireUserId()
            val cleanName = customerName.trim().take(80).ifBlank { "LaLuna Member" }
            val cleanPhone = customerPhone.trim().take(30).ifBlank { "Pending" }
            val cleanEmail = customerEmail.trim().take(120)
            val cleanMemberId = memberId.trim().take(32).ifBlank { buildMemberId(cleanPhone) }
            val cleanUrl = cardUrl.trim().take(300)
            val clampedMax = maxStamps.coerceIn(1, 20)
            val clampedStamps = stampsEarned.coerceIn(0, 20)
            val safeStatus = status.takeIf { it in setOf("active", "completed", "redeemed", "archived") } ?: "active"

            val docRef = db.collection("users").document(uid).collection("loyaltyCards").document(docId)
            docPath = docRef.path
            val existing = docRef.get().await()

            if (existing.exists()) {
                val existingStatus = existing.getString("status") ?: "active"
                if (existingStatus in setOf("archived", "redeemed")) {
                    // Terminal state locked by security rules
                    return Result.success(Unit)
                }
                val updateMap = mutableMapOf<String, Any>(
                    "customerName" to cleanName,
                    "customerPhone" to cleanPhone,
                    "cardUrl" to cleanUrl,
                    "stampsEarned" to clampedStamps,
                    "maxStamps" to clampedMax,
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail.isNotBlank()) {
                    updateMap["customerEmail"] = cleanEmail
                }
                if (safeStatus in setOf("completed", "archived", "redeemed") && existing.getTimestamp("completedAt") == null) {
                    updateMap["completedAt"] = FieldValue.serverTimestamp()
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "memberId" to cleanMemberId,
                    "cardUniqueId" to cleanUniqueId,
                    "cardUrl" to cleanUrl,
                    "customerName" to cleanName,
                    "customerPhone" to cleanPhone,
                    "stampsEarned" to clampedStamps,
                    "maxStamps" to clampedMax,
                    "status" to safeStatus,
                    "rewardDescription" to "8th Drink FREE",
                    "enrolledAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail.isNotBlank()) {
                    createMap["customerEmail"] = cleanEmail
                }
                if (safeStatus in setOf("completed", "archived", "redeemed")) {
                    createMap["completedAt"] = FieldValue.serverTimestamp()
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncLiveLoyaltyStamps(
        liveCard: StampeeLiveCard,
        profile: UserProfile?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val clampedMax = liveCard.totalStamps.coerceIn(1, 20)
            val clampedStamps = liveCard.stamps.coerceIn(0, 20)
            val nextStatus = if (liveCard.isCompleted || clampedStamps >= clampedMax) "completed" else "active"
            val resolvedCardUrl = profile?.loyaltyCardUrl?.takeIf { it.isNotBlank() }
                ?: "${StampeeService.PUBLIC_CARD_BASE_URL}${liveCard.uniqueId}"

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "loyaltyCardUniqueId" to liveCard.uniqueId.take(64),
                    "loyaltyCardUrl" to resolvedCardUrl.take(300),
                    "loyaltyActive" to true,
                    "loyaltyStatus" to nextStatus,
                    "loyaltyStamps" to clampedStamps,
                    "loyaltyMaxStamps" to clampedMax,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (liveCard.customerName.isNotBlank()) {
                    updateMap["loyaltyName"] = liveCard.customerName.trim().take(80)
                }
                if (existing.getTimestamp("loyaltyEnrolledAt") == null) {
                    updateMap["loyaltyEnrolledAt"] = FieldValue.serverTimestamp()
                }
                docRef.update(updateMap).await()
            }

            val cardName = liveCard.customerName.ifBlank { profile?.loyaltyName?.ifBlank { profile.name } ?: "LaLuna Member" }
            val cardPhone = profile?.loyaltyPhone?.ifBlank { profile.phone }?.ifBlank { "Pending" } ?: "Pending"
            val cardEmail = profile?.loyaltyEmail?.ifBlank { profile.email }.orEmpty()
            val memberId = profile?.loyaltyMemberId?.ifBlank { buildMemberId(cardPhone) } ?: buildMemberId(cardPhone)

            upsertLoyaltyCardRecord(
                memberId = memberId,
                cardUniqueId = liveCard.uniqueId,
                cardUrl = resolvedCardUrl,
                customerName = cardName,
                customerPhone = cardPhone,
                customerEmail = cardEmail,
                stampsEarned = clampedStamps,
                maxStamps = clampedMax,
                status = nextStatus
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordOrderStats(
        customerName: String,
        customerPhone: String,
        orderMode: OrderMode,
        seatingArea: SeatingArea?,
        paymentMethod: PaymentMethod,
        deliveryAddress: String,
        deliveryNotes: String,
        orderTotal: Int
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (!existing.exists()) return Result.success(Unit)

            val prevOrders = existing.getLong("totalOrdersCount") ?: 0L
            val prevSpend = existing.getLong("lifetimeSpend") ?: 0L
            val addedTotal = orderTotal.coerceIn(0, 510000).toLong()

            val updateMap = mutableMapOf<String, Any>(
                "name" to customerName.trim().take(80).ifBlank { existing.getString("name") ?: "LaLuna Member" },
                "phone" to customerPhone.trim().take(30),
                "preferredOrderMode" to orderMode.wireValue,
                "preferredPaymentMethod" to paymentMethod.label,
                "totalOrdersCount" to (prevOrders + 1L),
                "lifetimeSpend" to (prevSpend + addedTotal),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (seatingArea != null) {
                updateMap["preferredSeatingArea"] = seatingArea.label
            }
            if (deliveryAddress.isNotBlank()) {
                updateMap["defaultDeliveryAddress"] = deliveryAddress.trim().take(300)
            }
            if (deliveryNotes.isNotBlank()) {
                updateMap["deliveryNotes"] = deliveryNotes.trim().take(200)
            }
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeOrders(userId: String): Flow<List<CafeOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/orders"
        emitAll(
            db.collection("users").document(uid).collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CafeOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrder(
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders"
        return try {
            val uid = requireUserId()
            val cleanRef = orderRef.trim().take(24)
            val cleanName = customerName.trim().take(80)
            val cleanPhone = customerPhone.trim().take(30)
            val cleanEmail = customerEmail?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            val cleanMemberId = memberId?.trim()?.take(32)?.takeIf { it.isNotEmpty() }
            val cleanCardId = loyaltyCardUniqueId?.trim()?.take(64)?.takeIf { it.isNotEmpty() }
            val cleanSeating = seatingArea?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
            val cleanAddress = deliveryAddress?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
            val cleanModeDetails = modeDetails.trim().take(400)
            val cleanItemsSummary = itemsSummary.trim().take(2000)
            val cleanPayment = paymentMethod.trim().take(40)
            val cleanSlip = orderSlip.trim().take(4000)
            val clampedCount = itemCount.coerceIn(1, 100)
            val clampedSubtotal = subtotal.coerceIn(1, 500000)
            val clampedDeliveryFee = deliveryFee.coerceIn(0, 10000)
            val total = clampedSubtotal + clampedDeliveryFee

            val docRef = db.collection("users").document(uid).collection("orders").document()
            docPath = docRef.path

            val rawPayload = mapOf<String, Any?>(
                "userId" to uid,
                "orderRef" to cleanRef,
                "orderMode" to orderMode.wireValue,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "customerEmail" to cleanEmail,
                "memberId" to cleanMemberId,
                "loyaltyCardUniqueId" to cleanCardId,
                "seatingArea" to cleanSeating,
                "deliveryAddress" to cleanAddress,
                "modeDetails" to cleanModeDetails,
                "itemsSummary" to cleanItemsSummary,
                "itemCount" to clampedCount,
                "subtotal" to clampedSubtotal,
                "deliveryFee" to clampedDeliveryFee,
                "total" to total,
                "paymentMethod" to cleanPayment,
                "orderSlip" to cleanSlip,
                "status" to OrderStatus.PENDING.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val payload = rawPayload.filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank()) { "Order ID must not be blank." }
            val allowedTargets = setOf(
                OrderStatus.CONFIRMED.wireValue,
                OrderStatus.READY.wireValue,
                OrderStatus.COMPLETED.wireValue,
                OrderStatus.CANCELLED.wireValue
            )
            require(newStatus in allowedTargets) {
                "Order status must be confirmed, ready, completed, or cancelled."
            }
            val docRef = db.collection("users").document(uid).collection("orders").document(orderId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderId"
        return try {
            val uid = requireUserId()
            require(orderId.isNotBlank()) { "Order ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("orders").document(orderId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
