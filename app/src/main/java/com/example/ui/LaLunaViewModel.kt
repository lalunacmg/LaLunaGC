package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CafeOrder
import com.example.data.CartItem
import com.example.data.LaLunaRepository
import com.example.data.LocalGuestStore
import com.example.data.MenuCatalog
import com.example.data.MenuItem
import com.example.data.OrderMode
import com.example.data.PaymentMethod
import com.example.data.PickupScheduleType
import com.example.data.SeatingArea
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SubmittedOrderReceipt(
    val orderRef: String,
    val orderSlip: String,
    val messengerUrl: String
)

data class LaLunaUiState(
    val orderMode: OrderMode = OrderMode.DELIVERY,
    val pickupScheduleType: PickupScheduleType = PickupScheduleType.ASAP,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val cart: List<CartItem> = emptyList(),
    val paymentMethod: PaymentMethod = PaymentMethod.GCASH,
    val customerName: String = "",
    val customerPhone: String = "",
    val dineDate: String = defaultTodayDate(),
    val dineTime: String = "18:30",
    val dinePax: Int = 2,
    val dineSeating: SeatingArea = SeatingArea.ANY,
    val pickupTime: String = defaultPickupTime(),
    val deliveryAddress: String = "",
    val deliveryNotes: String = "",
    val isSubmittingOrder: Boolean = false,
    val isSavingLoyalty: Boolean = false,
    val isSavingProfile: Boolean = false,
    val isUpdatingPoints: Boolean = false,
    val toastMessage: String? = null,
    val checkoutValidationError: String? = null,
    val lastReceipt: SubmittedOrderReceipt? = null,
    val redeemedDrinkVoucher: String? = null
) {
    val totalItemCount: Int get() = cart.sumOf { it.qty }
    val subtotal: Int get() = cart.sumOf { it.lineTotal }
    val deliveryFee: Int
        get() = if (orderMode == OrderMode.DELIVERY && subtotal > 0) {
            if (subtotal >= MenuCatalog.FREE_DELIVERY_THRESHOLD) 0 else MenuCatalog.DELIVERY_FEE
        } else {
            0
        }
    val grandTotal: Int get() = subtotal + deliveryFee
    val estimatedPointsToEarn: Int get() = MenuCatalog.calculateCartLoyaltyPoints(cart)
}

private fun defaultTodayDate(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date())
}

private fun defaultPickupTime(): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.MINUTE, 30)
    val h = cal.get(Calendar.HOUR_OF_DAY)
    val m = cal.get(Calendar.MINUTE)
    return String.format(Locale.US, "%02d:%02d", h, m)
}

fun formatTime12h(time24: String): String {
    val parts = time24.split(":")
    if (parts.size != 2) return time24
    val hr = parts[0].toIntOrNull() ?: return time24
    val min = parts[1].toIntOrNull() ?: return time24
    val hour12 = when {
        hr == 0 -> 12
        hr > 12 -> hr - 12
        else -> hr
    }
    val amPm = if (hr >= 12) "PM" else "AM"
    return String.format(Locale.US, "%d:%02d %s", hour12, min, amPm)
}

class LaLunaViewModel(
    private val repository: LaLunaRepository,
    private val guestStore: LocalGuestStore,
    private val currentUserId: String?,
    initialDisplayName: String?,
    initialEmail: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LaLunaUiState(customerName = initialDisplayName?.trim().orEmpty())
    )
    val uiState: StateFlow<LaLunaUiState> = _uiState.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = if (currentUserId != null) {
        repository.observeProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { profile ->
                if (profile != null) {
                    prefillContactFromProfile(profile)
                }
                UiState.Success(profile)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    } else {
        guestStore.profileFlow
            .map<UserProfile?, UiState<UserProfile?>> { profile ->
                if (profile != null) {
                    prefillContactFromProfile(profile)
                }
                UiState.Success(profile)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(guestStore.profileFlow.value)
            )
    }

    val ordersState: StateFlow<UiState<List<CafeOrder>>> = if (currentUserId != null) {
        repository.observeOrders(currentUserId)
            .map<List<CafeOrder>, UiState<List<CafeOrder>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing orders", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load orders"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    } else {
        guestStore.ordersFlow
            .map<List<CafeOrder>, UiState<List<CafeOrder>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(guestStore.ordersFlow.value)
            )
    }

    init {
        if (currentUserId != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(initialDisplayName, initialEmail)
            }
        } else {
            guestStore.profileFlow.value?.let { prefillContactFromProfile(it) }
        }
    }

    private fun prefillContactFromProfile(profile: UserProfile) {
        _uiState.update { state ->
            val updatedName = if (state.customerName.isBlank()) {
                profile.loyaltyName.ifBlank { profile.name }
            } else {
                state.customerName
            }
            val updatedPhone = if (state.customerPhone.isBlank()) {
                profile.loyaltyPhone.ifBlank { profile.phone }
            } else {
                state.customerPhone
            }
            state.copy(customerName = updatedName, customerPhone = updatedPhone)
        }
    }

    fun setOrderMode(mode: OrderMode) {
        _uiState.update { it.copy(orderMode = mode, checkoutValidationError = null) }
    }

    fun setPickupScheduleType(type: PickupScheduleType) {
        _uiState.update { it.copy(pickupScheduleType = type, checkoutValidationError = null) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSelectedCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setPaymentMethod(method: PaymentMethod) {
        _uiState.update { it.copy(paymentMethod = method) }
    }

    fun updateCustomerName(value: String) {
        _uiState.update { it.copy(customerName = value, checkoutValidationError = null) }
    }

    fun updateCustomerPhone(value: String) {
        _uiState.update { it.copy(customerPhone = value, checkoutValidationError = null) }
    }

    fun updateDineDate(value: String) {
        _uiState.update { it.copy(dineDate = value, checkoutValidationError = null) }
    }

    fun updateDineTime(value: String) {
        _uiState.update { it.copy(dineTime = value, checkoutValidationError = null) }
    }

    fun updateDinePax(delta: Int) {
        _uiState.update { it.copy(dinePax = (it.dinePax + delta).coerceIn(1, 50)) }
    }

    fun updateDineSeating(seating: SeatingArea) {
        _uiState.update { it.copy(dineSeating = seating) }
    }

    fun updatePickupTime(value: String) {
        _uiState.update { it.copy(pickupTime = value, checkoutValidationError = null) }
    }

    fun updateDeliveryAddress(value: String) {
        _uiState.update { it.copy(deliveryAddress = value, checkoutValidationError = null) }
    }

    fun updateDeliveryNotes(value: String) {
        _uiState.update { it.copy(deliveryNotes = value) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun clearReceipt() {
        _uiState.update { it.copy(lastReceipt = null) }
    }

    fun clearRedeemedVoucher() {
        _uiState.update { it.copy(redeemedDrinkVoucher = null) }
    }

    fun collectCounterStamp() {
        if (_uiState.value.isUpdatingPoints) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingPoints = true) }
            val result = if (currentUserId != null) {
                repository.addLoyaltyPoints(1)
            } else {
                guestStore.addLoyaltyPoints(1)
            }
            _uiState.update { state ->
                val newTotal = result.getOrNull()
                val msg = when {
                    result.isFailure -> "Could not add stamp right now. Please try again."
                    newTotal != null && newTotal >= MenuCatalog.POINTS_FOR_FREE_DRINK ->
                        "FREE DRINK UNLOCKED! ($newTotal/${MenuCatalog.POINTS_FOR_FREE_DRINK} pts)"
                    newTotal != null ->
                        "+1 Stamp added! ($newTotal/${MenuCatalog.POINTS_FOR_FREE_DRINK} pts)"
                    else -> "+1 Stamp added!"
                }
                state.copy(isUpdatingPoints = false, toastMessage = msg)
            }
        }
    }

    fun redeemFreeDrink() {
        if (_uiState.value.isUpdatingPoints) return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingPoints = true) }
            val result = if (currentUserId != null) {
                repository.redeemFreeDrink()
            } else {
                guestStore.redeemFreeDrink()
            }
            _uiState.update { state ->
                val voucher = result.getOrNull()
                if (voucher != null) {
                    state.copy(
                        isUpdatingPoints = false,
                        redeemedDrinkVoucher = voucher,
                        toastMessage = "FREE DRINK Voucher Ready!"
                    )
                } else {
                    state.copy(
                        isUpdatingPoints = false,
                        toastMessage = "Collect ${MenuCatalog.POINTS_FOR_FREE_DRINK} points to unlock a free drink."
                    )
                }
            }
        }
    }

    fun quickAddItem(item: MenuItem) {
        addToCart(
            item = item,
            unitPrice = item.price,
            qty = 1,
            details = ""
        )
    }

    fun addToCart(
        item: MenuItem,
        unitPrice: Int,
        qty: Int,
        details: String
    ) {
        val safeQty = qty.coerceAtLeast(1)
        _uiState.update { state ->
            val existingIdx = state.cart.indexOfFirst {
                it.menuItemId == item.id && it.unitPrice == unitPrice && it.details == details
            }
            val newCart = if (existingIdx >= 0) {
                state.cart.mapIndexed { idx, cartItem ->
                    if (idx == existingIdx) cartItem.copy(qty = cartItem.qty + safeQty) else cartItem
                }
            } else {
                state.cart + CartItem(
                    cartId = System.nanoTime(),
                    menuItemId = item.id,
                    name = item.name,
                    unitPrice = unitPrice,
                    qty = safeQty,
                    details = details
                )
            }
            val label = if (safeQty > 1) "Added ${safeQty}x ${item.name}" else "Added ${item.name}"
            state.copy(cart = newCart, toastMessage = label)
        }
    }

    fun updateCartItemQty(cartId: Long, delta: Int) {
        _uiState.update { state ->
            val updated = state.cart.mapNotNull { item ->
                if (item.cartId == cartId) {
                    val nextQty = item.qty + delta
                    if (nextQty <= 0) null else item.copy(qty = nextQty)
                } else {
                    item
                }
            }
            state.copy(cart = updated)
        }
    }

    fun saveProfileContact(name: String, phone: String, onSaved: () -> Unit) {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isEmpty()) {
            showToast("Please enter your full name.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true) }
            val result = if (currentUserId != null) {
                repository.updateContactInfo(cleanName, cleanPhone)
            } else {
                guestStore.saveContactInfo(cleanName, cleanPhone)
            }
            _uiState.update { state ->
                state.copy(
                    isSavingProfile = false,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    toastMessage = if (result.isSuccess) "Profile updated" else "Failed to save profile"
                )
            }
            if (result.isSuccess) onSaved()
        }
    }

    fun saveLoyaltyCard(name: String, phone: String, cardUrl: String, onSuccess: () -> Unit = {}) {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        val cleanUrl = cardUrl.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) {
            showToast("Please enter your Full Name and Registered Mobile Number.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingLoyalty = true) }
            val result = if (currentUserId != null) {
                repository.saveLoyaltyCard(cleanName, cleanPhone, cleanUrl)
            } else {
                guestStore.saveLoyaltyCard(cleanName, cleanPhone, cleanUrl)
            }
            _uiState.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        isSavingLoyalty = false,
                        customerName = state.customerName.ifBlank { cleanName },
                        customerPhone = state.customerPhone.ifBlank { cleanPhone },
                        toastMessage = "Loyalty Card pinned to dashboard!"
                    )
                } else {
                    state.copy(
                        isSavingLoyalty = false,
                        toastMessage = "Could not save loyalty card. Please try again."
                    )
                }
            }
            if (result.isSuccess) onSuccess()
        }
    }

    fun submitOrder(
        profile: UserProfile?,
        onReceiptReady: (SubmittedOrderReceipt) -> Unit
    ) {
        val state = _uiState.value
        if (state.cart.isEmpty()) {
            _uiState.update { it.copy(checkoutValidationError = "Your cart is empty.") }
            return
        }
        val name = state.customerName.trim()
        val phone = state.customerPhone.trim()
        if (name.isEmpty() || phone.isEmpty()) {
            _uiState.update { it.copy(checkoutValidationError = "Please enter your Full Name and Mobile Number.") }
            return
        }

        val modeHeader: String
        val modeDetails: String
        when (state.orderMode) {
            OrderMode.DINE_IN -> {
                if (state.dineDate.isBlank() || state.dineTime.isBlank()) {
                    _uiState.update { it.copy(checkoutValidationError = "Please select your Arrival Date and Time.") }
                    return
                }
                modeHeader = "🍽️ ADVANCE DINE-IN"
                modeDetails = buildString {
                    append("📅 Date: ${state.dineDate}\n")
                    append("⏰ Arrival Time: ${formatTime12h(state.dineTime)}\n")
                    append("👥 Guests: ${state.dinePax} pax\n")
                    append("🪑 Seating: ${state.dineSeating.label}")
                }
            }
            OrderMode.PICKUP -> {
                val pTimeText = if (state.pickupScheduleType == PickupScheduleType.ASAP) {
                    "ASAP (15–20 mins)"
                } else {
                    if (state.pickupTime.isBlank()) {
                        _uiState.update { it.copy(checkoutValidationError = "Please select your Preferred Pick-up Time.") }
                        return
                    }
                    formatTime12h(state.pickupTime)
                }
                modeHeader = "🛍️ SELF PICK-UP"
                modeDetails = "⏰ Pick-up Time: $pTimeText"
            }
            OrderMode.DELIVERY -> {
                val addr = state.deliveryAddress.trim()
                if (addr.isEmpty()) {
                    _uiState.update { it.copy(checkoutValidationError = "Please enter your Complete Delivery Address & Landmark.") }
                    return
                }
                val notes = state.deliveryNotes.trim()
                modeHeader = "🛵 DELIVERY"
                modeDetails = buildString {
                    append("📍 Address: $addr")
                    if (notes.isNotEmpty()) append("\n📝 Rider Notes: $notes")
                }
            }
        }

        val ref = "#LL-${Random.nextInt(1000, 10000)}"
        val subtotal = state.subtotal
        val deliveryFee = state.deliveryFee
        val grandTotal = state.grandTotal
        val itemCount = state.totalItemCount
        val paymentLabel = if (state.paymentMethod == PaymentMethod.CASH) {
            state.orderMode.cashPaymentLabel()
        } else {
            state.paymentMethod.label
        }

        val itemsLines = state.cart.joinToString("\n") { item ->
            val detailLine = if (item.details.isNotBlank()) "\n   (${item.details})" else ""
            "• ${item.qty}x ${item.name} — ₱${item.lineTotal}$detailLine"
        }
        val itemsCompactSummary = state.cart.joinToString(", ") { item ->
            "${item.qty}x ${item.name}"
        }

        val activeMemberId = profile?.takeIf { it.loyaltyActive && it.loyaltyMemberId.isNotBlank() }?.loyaltyMemberId
        val loyaltyLine = if (activeMemberId != null) {
            val lPhone = profile.loyaltyPhone.ifBlank { phone }
            "\n🎟️ Stampee Member: $activeMemberId ($lPhone)"
        } else {
            ""
        }

        val earnedPoints = MenuCatalog.calculateCartLoyaltyPoints(state.cart)
        val deliverySummaryLine = if (state.orderMode == OrderMode.DELIVERY) {
            val feeText = if (deliveryFee == 0) "FREE" else "₱$deliveryFee"
            "\nDelivery Fee: $feeText"
        } else {
            ""
        }

        val orderMessage = buildString {
            append("🔥 LALUNA GRILL + CAFE — NEW ORDER 🔥\n")
            append("Ref: $ref\n")
            append("Type: $modeHeader\n\n")
            append("👤 Customer: $name\n")
            append("📱 Mobile: $phone$loyaltyLine\n")
            append("$modeDetails\n\n")
            append("📋 ORDER ITEMS:\n")
            append("$itemsLines\n\n")
            append("💰 SUMMARY:\n")
            append("Subtotal: ₱$subtotal$deliverySummaryLine\n")
            append("TOTAL: ₱$grandTotal\n")
            append("💳 Payment: $paymentLabel\n")
            append("⭐ Loyalty Points Earned: +$earnedPoints pt(s)")
        }

        val messengerUrl = "${MenuCatalog.MESSENGER_BASE_URL}?text=${Uri.encode(orderMessage)}"
        val receipt = SubmittedOrderReceipt(
            orderRef = ref,
            orderSlip = orderMessage,
            messengerUrl = messengerUrl
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingOrder = true, checkoutValidationError = null) }
            val result = if (currentUserId != null) {
                repository.createOrder(
                    orderRef = ref,
                    orderMode = state.orderMode,
                    customerName = name,
                    customerPhone = phone,
                    memberId = activeMemberId,
                    modeDetails = modeDetails,
                    itemsSummary = itemsCompactSummary,
                    itemCount = itemCount,
                    subtotal = subtotal,
                    deliveryFee = deliveryFee,
                    paymentMethod = paymentLabel,
                    orderSlip = orderMessage
                )
            } else {
                guestStore.addOrder(
                    orderRef = ref,
                    orderMode = state.orderMode,
                    customerName = name,
                    customerPhone = phone,
                    memberId = activeMemberId,
                    modeDetails = modeDetails,
                    itemsSummary = itemsCompactSummary,
                    itemCount = itemCount,
                    subtotal = subtotal,
                    deliveryFee = deliveryFee,
                    paymentMethod = paymentLabel,
                    orderSlip = orderMessage
                )
            }
            // Award loyalty points towards a FREE DRINK
            if (earnedPoints > 0) {
                if (currentUserId != null) {
                    repository.addLoyaltyPoints(earnedPoints)
                } else {
                    guestStore.addLoyaltyPoints(earnedPoints)
                }
            }
            // Remember customer's contact details if not yet saved
            if (currentUserId != null) {
                if (profile != null && profile.phone.isBlank() && phone.isNotBlank()) {
                    repository.updateContactInfo(name, phone)
                }
            } else {
                if (profile == null || profile.phone.isBlank()) {
                    guestStore.saveContactInfo(name, phone)
                }
            }
            _uiState.update {
                it.copy(
                    isSubmittingOrder = false,
                    cart = emptyList(),
                    lastReceipt = receipt,
                    toastMessage = if (result.isSuccess) {
                        "Order $ref saved! +$earnedPoints Loyalty Pt(s) earned!"
                    } else {
                        "Order slip ready — opening Messenger"
                    }
                )
            }
            onReceiptReady(receipt)
        }
    }

    fun markOrderStatus(orderId: String, newStatus: String) {
        viewModelScope.launch {
            val result = if (currentUserId != null) {
                repository.updateOrderStatus(orderId, newStatus)
            } else {
                guestStore.updateOrderStatus(orderId, newStatus)
            }
            val label = if (newStatus == "completed") "Order marked completed" else "Order cancelled"
            showToast(if (result.isSuccess) label else "Unable to update order status")
        }
    }

    private companion object {
        const val TAG = "LaLunaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
