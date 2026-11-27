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
                    "loyaltyPoints" to 0,
                    "totalPointsEarned" to 0,
                    "freeDrinksRedeemed" to 0,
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

    suspend fun updateContactInfo(name: String, phone: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().take(30)
            require(cleanName.isNotEmpty()) { "Full name is required." }

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "phone" to cleanPhone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeEmail = auth.currentUser?.email?.trim()?.take(120) ?: ""
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "email" to safeEmail,
                        "phone" to cleanPhone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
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
        cardUrl: String
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().take(30)
            val cleanCardUrl = cardUrl.trim().take(300)
            require(cleanName.isNotEmpty()) { "Full name is required." }
            require(cleanPhone.isNotEmpty()) { "Registered mobile number is required." }

            val digitsOnly = cleanPhone.filter { it.isDigit() }
            val suffix = if (digitsOnly.length >= 4) {
                digitsOnly.takeLast(4)
            } else {
                Random.nextInt(1000, 10000).toString()
            }
            val memberId = "LL-$suffix"

            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "phone" to cleanPhone,
                        "loyaltyMemberId" to memberId,
                        "loyaltyName" to cleanName,
                        "loyaltyPhone" to cleanPhone,
                        "loyaltyCardUrl" to cleanCardUrl,
                        "loyaltyActive" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeEmail = auth.currentUser?.email?.trim()?.take(120) ?: ""
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "email" to safeEmail,
                        "phone" to cleanPhone,
                        "loyaltyMemberId" to memberId,
                        "loyaltyName" to cleanName,
                        "loyaltyPhone" to cleanPhone,
                        "loyaltyCardUrl" to cleanCardUrl,
                        "loyaltyActive" to true,
                        "loyaltyPoints" to 0,
                        "totalPointsEarned" to 0,
                        "freeDrinksRedeemed" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(memberId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addLoyaltyPoints(delta: Int): Result<Long> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeDelta = delta.coerceIn(1, 10)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            // Ensure profile exists before running point increment transaction
            ensureUserProfile(auth.currentUser?.displayName, auth.currentUser?.email)

            val nextPoints = db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentPoints = (snapshot.get("loyaltyPoints") as? Number)?.toLong() ?: 0L
                val currentTotal = (snapshot.get("totalPointsEarned") as? Number)?.toLong() ?: 0L
                val updatedPoints = (currentPoints + safeDelta).coerceAtMost(10000L)
                val actualAdded = (updatedPoints - currentPoints).coerceAtLeast(0L)
                val updatedTotal = (currentTotal + actualAdded).coerceAtMost(100000L)
                if (actualAdded > 0L) {
                    transaction.update(
                        docRef,
                        mapOf(
                            "loyaltyPoints" to updatedPoints,
                            "totalPointsEarned" to updatedTotal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                updatedPoints
            }.await()
            Result.success(nextPoints)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun redeemFreeDrink(): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)
                val currentPoints = (snapshot.get("loyaltyPoints") as? Number)?.toLong() ?: 0L
                val currentRedeemed = (snapshot.get("freeDrinksRedeemed") as? Number)?.toLong() ?: 0L
                if (currentPoints < MenuCatalog.POINTS_FOR_FREE_DRINK) {
                    throw IllegalStateException("Need ${MenuCatalog.POINTS_FOR_FREE_DRINK} points to redeem a free drink.")
                }
                transaction.update(
                    docRef,
                    mapOf(
                        "loyaltyPoints" to (currentPoints - MenuCatalog.POINTS_FOR_FREE_DRINK),
                        "freeDrinksRedeemed" to (currentRedeemed + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            val voucherCode = "FREE-LL-${Random.nextInt(1000, 10000)}"
            Result.success(voucherCode)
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
        memberId: String?,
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
            val cleanMemberId = memberId?.trim()?.take(32)?.takeIf { it.isNotEmpty() }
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
                "memberId" to cleanMemberId,
                "modeDetails" to cleanModeDetails,
                "itemsSummary" to cleanItemsSummary,
                "itemCount" to clampedCount,
                "subtotal" to clampedSubtotal,
                "deliveryFee" to clampedDeliveryFee,
                "total" to total,
                "paymentMethod" to cleanPayment,
                "orderSlip" to cleanSlip,
                "status" to "sent",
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
            require(newStatus == "completed" || newStatus == "cancelled") {
                "Order status must be completed or cancelled."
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
}
