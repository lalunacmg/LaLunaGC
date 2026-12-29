package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CafeOrder
import com.example.data.CartItem
import com.example.data.CompletedLoyaltyCard
import com.example.data.LaLunaRepository
import com.example.data.LocalGuestStore
import com.example.data.LoyaltyCardRecord
import com.example.data.MenuCatalog
import com.example.data.MenuItem
import com.example.data.OrderMode
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PickupScheduleType
import com.example.data.SeatingArea
import com.example.data.StampeeLiveCard
import com.example.data.StampeeService
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val customerName: String = "",
    val customerPhone: String = "",
    val dineDate: String = defaultTodayDate(),
    val dineTime: String = "18:30",
    val dinePax: Int = 2,
    val dineSeating: SeatingArea = SeatingArea.INDOOR,
    val pickupTime: String = defaultPickupTime(),
    val deliveryAddress: String = "",
    val pinnedLatitude: Double? = null,
    val pinnedLongitude: Double? = null,
    val deliveryNotes: String = "",
    val isSubmittingOrder: Boolean = false,
    val isSavingLoyalty: Boolean = false,
    val isLoadingStampeeCard: Boolean = false,
    val stampeeLiveCard: StampeeLiveCard? = null,
    val stampeeSyncError: String? = null,
    val reEnrollNotice: String? = null,
    val lastCompletedCardUrl: String? = null,
    val lastCompletedCardId: String? = null,
    val isSavingProfile: Boolean = false,
    val toastMessage: String? = null,
    val checkoutValidationError: String? = null,
    val lastReceipt: SubmittedOrderReceipt? = null,
    val staffUpdateCountdowns: Map<String, Int> = emptyMap()
) {
    val totalItemCount: Int get() = cart.sumOf { it.qty }
    val subtotal: Int get() = cart.sumOf { it.lineTotal }
    val takeawayBoxCount: Int
        get() = if (orderMode == OrderMode.PICKUP || orderMode == OrderMode.DELIVERY) {
            cart.filter { MenuCatalog.hasTakeawayBoxFee(it.category) }.sumOf { it.qty }
        } else {
            0
        }
    val takeawayBoxFee: Int get() = takeawayBoxCount * MenuCatalog.TAKEAWAY_BOX_FEE_PER_ITEM
    val grandTotal: Int get() = subtotal + takeawayBoxFee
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

    private var lastFetchedCardId: String? = null
    private var lastSyncedStampKey: String? = null
    private var hasAppliedProfilePrefs = false
    private val staffSimulationJobs = mutableMapOf<String, Pair<OrderStatus, Job>>()

    private val _uiState = MutableStateFlow(
        LaLunaUiState(customerName = initialDisplayName?.trim().orEmpty())
    )
    val uiState: StateFlow<LaLunaUiState> = _uiState.asStateFlow()

    val completedLoyaltyCards: StateFlow<List<CompletedLoyaltyCard>> = guestStore.completedCardsFlow

    val loyaltyCardsState: StateFlow<UiState<List<LoyaltyCardRecord>>> = if (currentUserId != null) {
        repository.observeLoyaltyCards(currentUserId)
            .map<List<LoyaltyCardRecord>, UiState<List<LoyaltyCardRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing loyalty cards", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load loyalty cards"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    } else {
        guestStore.loyaltyCardsFlow
            .map<List<LoyaltyCardRecord>, UiState<List<LoyaltyCardRecord>>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Success(guestStore.loyaltyCardsFlow.value)
            )
    }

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
        viewModelScope.launch {
            ordersState.collect { state ->
                if (state is UiState.Success) {
                    syncStaffSimulations(state.data)
                }
            }
        }
    }

    private fun syncStaffSimulations(orders: List<CafeOrder>) {
        val activeIds = mutableSetOf<String>()
        orders.forEach { order ->
            val id = order.id
            if (id.isBlank()) return@forEach
            val currentStatus = order.resolvedStatus()
            val nextStatus = currentStatus.nextSimulatedStaffStatus()
            if (nextStatus != null) {
                activeIds += id
                val running = staffSimulationJobs[id]
                if (running == null || running.first != currentStatus || !running.second.isActive) {
                    running?.second?.cancel()
                    val orderMode = order.resolvedOrderMode()
                    val totalDelaySeconds = when {
                        currentStatus == OrderStatus.PENDING -> SIMULATED_CONFIRM_DELAY_SECONDS
                        currentStatus == OrderStatus.CONFIRMED && orderMode == OrderMode.DELIVERY -> SIMULATED_DELIVERY_PREP_DELAY_SECONDS
                        currentStatus == OrderStatus.CONFIRMED -> SIMULATED_READY_DELAY_SECONDS
                        else -> SIMULATED_CONFIRM_DELAY_SECONDS
                    }
                    val anchorMillis = (order.updatedAt ?: order.createdAt)?.toDate()?.time
                    val elapsedSeconds = if (anchorMillis != null) {
                        ((System.currentTimeMillis() - anchorMillis) / 1000L).coerceAtLeast(0L).toInt()
                    } else {
                        0
                    }
                    val remainingSeconds = (totalDelaySeconds - elapsedSeconds).coerceAtLeast(0)
                    val job = viewModelScope.launch {
                        runStaffStatusSimulation(
                            orderId = id,
                            orderRef = order.orderRef,
                            orderMode = orderMode,
                            targetStatus = nextStatus,
                            delaySeconds = remainingSeconds
                        )
                    }
                    staffSimulationJobs[id] = currentStatus to job
                }
            } else {
                cancelStaffSimulation(id)
            }
        }
        val staleIds = staffSimulationJobs.keys.filter { it !in activeIds }
        staleIds.forEach { cancelStaffSimulation(it) }
    }

    private suspend fun runStaffStatusSimulation(
        orderId: String,
        orderRef: String,
        orderMode: OrderMode,
        targetStatus: OrderStatus,
        delaySeconds: Int
    ) {
        try {
            for (remaining in delaySeconds downTo 1) {
                _uiState.update { state ->
                    state.copy(staffUpdateCountdowns = state.staffUpdateCountdowns + (orderId to remaining))
                }
                delay(1000L)
            }
            _uiState.update { state ->
                state.copy(staffUpdateCountdowns = state.staffUpdateCountdowns - orderId)
            }
            val result = persistOrderStatus(orderId, targetStatus.wireValue)
            if (result.isSuccess) {
                val toast = when (targetStatus) {
                    OrderStatus.CONFIRMED -> if (orderMode == OrderMode.DELIVERY) {
                        "$orderRef received in Messenger! Prep takes 20–30 mins before Out for Delivery."
                    } else {
                        "Cafe staff confirmed $orderRef — now preparing!"
                    }
                    OrderStatus.READY -> "$orderRef is now ${targetStatus.displayLabel(orderMode)}!"
                    else -> "$orderRef status updated"
                }
                showToast(toast)
            }
        } catch (e: CancellationException) {
            _uiState.update { state ->
                state.copy(staffUpdateCountdowns = state.staffUpdateCountdowns - orderId)
            }
            throw e
        }
    }

    private fun cancelStaffSimulation(orderId: String) {
        staffSimulationJobs.remove(orderId)?.second?.cancel()
        _uiState.update { state ->
            if (orderId in state.staffUpdateCountdowns) {
                state.copy(staffUpdateCountdowns = state.staffUpdateCountdowns - orderId)
            } else {
                state
            }
        }
    }

    private suspend fun persistOrderStatus(orderId: String, newStatus: String): Result<Unit> {
        return if (currentUserId != null) {
            withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                repository.updateOrderStatus(orderId, newStatus)
            } ?: Result.success(Unit)
        } else {
            guestStore.updateOrderStatus(orderId, newStatus)
        }
    }

    override fun onCleared() {
        super.onCleared()
        staffSimulationJobs.values.forEach { it.second.cancel() }
        staffSimulationJobs.clear()
    }

    private fun prefillContactFromProfile(profile: UserProfile) {
        _uiState.update { state ->
            val updatedName = if (state.customerName.isBlank()) {
                profile.loyaltyName.ifBlank { profile.name }
            } else {
                state.customerName
            }
            val updatedPhone = if (state.customerPhone.isBlank()) {
                profile.loyaltyPhone.ifBlank { profile.phone }.takeUnless { it == "Pending" }.orEmpty()
            } else {
                state.customerPhone
            }
            val updatedAddress = if (state.deliveryAddress.isBlank() && profile.defaultDeliveryAddress.isNotBlank()) {
                profile.defaultDeliveryAddress
            } else {
                state.deliveryAddress
            }
            val updatedNotes = if (state.deliveryNotes.isBlank() && profile.deliveryNotes.isNotBlank()) {
                profile.deliveryNotes
            } else {
                state.deliveryNotes
            }
            val updatedSeating = if (!hasAppliedProfilePrefs) {
                profile.resolvedSeatingArea() ?: state.dineSeating
            } else {
                state.dineSeating
            }
            val updatedPayment = if (!hasAppliedProfilePrefs) {
                profile.resolvedPaymentMethod() ?: state.paymentMethod
            } else {
                state.paymentMethod
            }
            hasAppliedProfilePrefs = true
            state.copy(
                customerName = updatedName,
                customerPhone = updatedPhone,
                deliveryAddress = updatedAddress,
                deliveryNotes = updatedNotes,
                dineSeating = updatedSeating,
                paymentMethod = updatedPayment
            )
        }
        val uniqueId = MenuCatalog.extractStampeeCardUniqueId(profile.loyaltyCardUrl)
        if (uniqueId != null && uniqueId != lastFetchedCardId) {
            refreshLiveStampeeCard(uniqueId)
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

    fun setPinnedDeliveryLocation(lat: Double, lng: Double, resolvedAddress: String?) {
        val coordLabel = String.format(Locale.US, "%.5f, %.5f", lat, lng)
        val cleanAddress = resolvedAddress?.trim().orEmpty()
        _uiState.update { state ->
            state.copy(
                pinnedLatitude = lat,
                pinnedLongitude = lng,
                deliveryAddress = cleanAddress.ifBlank { state.deliveryAddress.ifBlank { "Pinned Location ($coordLabel)" } },
                checkoutValidationError = null
            )
        }
    }

    fun clearPinnedDeliveryLocation() {
        _uiState.update { it.copy(pinnedLatitude = null, pinnedLongitude = null) }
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

    fun clearCheckoutValidationError() {
        _uiState.update { it.copy(checkoutValidationError = null) }
    }

    fun clearReEnrollNotice() {
        _uiState.update { it.copy(reEnrollNotice = null) }
    }

    fun refreshLiveStampeeCard(
        uniqueId: String,
        showFeedback: Boolean = false,
        silent: Boolean = false
    ) {
        val cleanId = uniqueId.trim()
        if (cleanId.isEmpty()) return
        lastFetchedCardId = cleanId
        viewModelScope.launch {
            val previousCard = _uiState.value.stampeeLiveCard
            if (!silent || previousCard == null) {
                _uiState.update { it.copy(isLoadingStampeeCard = true, stampeeSyncError = null) }
            }
            val result = StampeeService.fetchLiveCard(cleanId)
            _uiState.update { state ->
                result.fold(
                    onSuccess = { live ->
                        val prevStamps = previousCard?.takeIf { it.uniqueId == live.uniqueId }?.stamps
                        val stampsChanged = prevStamps != null && live.stamps != prevStamps
                        val updatedToast = when {
                            showFeedback -> "Stampee card synced (${live.stamps}/${live.totalStamps} stamps)"
                            stampsChanged && live.stamps >= live.totalStamps -> "🎉 8th Drink FREE unlocked on your Stampee card!"
                            stampsChanged -> "Stampee card updated: ${live.stamps}/${live.totalStamps} stamps!"
                            else -> state.toastMessage
                        }
                        state.copy(
                            isLoadingStampeeCard = false,
                            stampeeLiveCard = live,
                            stampeeSyncError = null,
                            toastMessage = updatedToast
                        )
                    },
                    onFailure = { err ->
                        state.copy(
                            isLoadingStampeeCard = false,
                            stampeeSyncError = if (silent && state.stampeeLiveCard != null) state.stampeeSyncError else err.message,
                            toastMessage = if (showFeedback) (err.message ?: "Unable to refresh Stampee card") else state.toastMessage
                        )
                    }
                )
            }
            result.getOrNull()?.let { live ->
                val syncKey = "${live.uniqueId}:${live.stamps}/${live.totalStamps}:${live.isCompleted}"
                val currentProfile = (profileState.value as? UiState.Success)?.data
                val needsDbSync = syncKey != lastSyncedStampKey ||
                    currentProfile?.loyaltyStamps?.toInt() != live.stamps ||
                    currentProfile.loyaltyCardUniqueId != live.uniqueId
                if (needsDbSync) {
                    lastSyncedStampKey = syncKey
                    if (currentUserId != null) {
                        withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                            repository.syncLiveLoyaltyStamps(live, currentProfile)
                        }
                    } else {
                        guestStore.syncLiveLoyaltyStamps(live)
                    }
                }
            }
        }
    }

    fun pinObservedStampeeCardUrl(
        cardUrl: String,
        profile: UserProfile?,
        observedPhone: String = "",
        observedName: String = ""
    ) {
        val cleanUrl = cardUrl.trim()
        val uniqueId = MenuCatalog.extractStampeeCardUniqueId(cleanUrl) ?: return
        val existingUrl = profile?.loyaltyCardUrl?.trim().orEmpty()
        val cleanObservedPhone = MenuCatalog.normalizePhoneInput(observedPhone)
        val currentSavedPhone = (profile?.loyaltyPhone?.ifBlank { profile.phone } ?: _uiState.value.customerPhone).trim()
        val resolvedPhone = cleanObservedPhone
            .ifBlank { MenuCatalog.normalizePhoneInput(currentSavedPhone) }
            .takeUnless { it.isBlank() || it == "Pending" }
            ?: "Pending"

        val resolvedName = observedName.trim()
            .ifBlank { profile?.loyaltyName?.ifBlank { profile.name } ?: _uiState.value.customerName }
            .trim()
            .ifBlank { "LaLuna Member" }

        if (existingUrl == cleanUrl && (!StampeeService.isValidPhoneNumber(cleanObservedPhone) || currentSavedPhone == cleanObservedPhone)) {
            refreshLiveStampeeCard(uniqueId)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingLoyalty = true, stampeeSyncError = null) }
            try {
                val result = if (currentUserId != null) {
                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                        repository.saveLoyaltyCard(resolvedName, resolvedPhone, cleanUrl)
                    } ?: Result.success("SYNCED")
                } else {
                    guestStore.saveLoyaltyCard(resolvedName, resolvedPhone, cleanUrl)
                }
                _uiState.update { state ->
                    state.copy(
                        isSavingLoyalty = false,
                        customerName = state.customerName.ifBlank { resolvedName },
                        customerPhone = if (resolvedPhone != "Pending" && state.customerPhone.isBlank()) resolvedPhone else state.customerPhone,
                        stampeeSyncError = result.exceptionOrNull()?.message,
                        toastMessage = if (result.isSuccess) "Synced with Stampee! Your card is live." else "Could not save card link."
                    )
                }
                if (result.isSuccess) {
                    lastFetchedCardId = null
                    refreshLiveStampeeCard(uniqueId)
                }
            } finally {
                _uiState.update { it.copy(isSavingLoyalty = false) }
            }
        }
    }

    fun resetToStampeeSignup(profile: UserProfile?) {
        val name = (profile?.loyaltyName?.ifBlank { profile.name } ?: _uiState.value.customerName)
            .trim()
            .ifBlank { "LaLuna Member" }
        val phone = (profile?.loyaltyPhone?.ifBlank { profile.phone } ?: _uiState.value.customerPhone)
            .trim()
            .ifBlank { "Pending" }
        lastFetchedCardId = null
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSavingLoyalty = true,
                    stampeeLiveCard = null,
                    stampeeSyncError = null
                )
            }
            try {
                val result = if (currentUserId != null) {
                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                        repository.saveLoyaltyCard(name, phone, "")
                    } ?: Result.success("")
                } else {
                    guestStore.saveLoyaltyCard(name, phone, "")
                }
                _uiState.update { state ->
                    state.copy(
                        isSavingLoyalty = false,
                        toastMessage = if (result.isSuccess) "Ready for new Stampee signup!" else "Could not reset card link."
                    )
                }
            } finally {
                _uiState.update { it.copy(isSavingLoyalty = false) }
            }
        }
    }

    fun reEnrollLoyaltyCard(
        name: String,
        phone: String,
        email: String = "",
        previousCardUrl: String = "",
        previousCard: StampeeLiveCard? = null,
        onFinished: () -> Unit = {}
    ) {
        if (_uiState.value.isSavingLoyalty) return
        val cleanName = name.trim()
        val cleanPhone = MenuCatalog.normalizePhoneInput(phone)
        val cleanEmail = email.trim()

        if (cleanName.isEmpty()) {
            val msg = "Please enter your Full Name."
            _uiState.update { it.copy(stampeeSyncError = msg, toastMessage = msg) }
            return
        }
        if (!StampeeService.isValidPhoneNumber(cleanPhone)) {
            val msg = "Mobile Number is required (at least 7 digits)."
            _uiState.update { it.copy(stampeeSyncError = msg, toastMessage = msg) }
            return
        }

        val previousUniqueId = previousCard?.uniqueId?.takeIf { it.isNotBlank() }
            ?: MenuCatalog.extractStampeeCardUniqueId(previousCardUrl).orEmpty()
        val archivedUrl = previousCardUrl.trim().ifBlank {
            if (previousUniqueId.isNotBlank()) "${StampeeService.PUBLIC_CARD_BASE_URL}$previousUniqueId" else ""
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingLoyalty = true, stampeeSyncError = null) }
            try {
                val signupResult = StampeeService.registerCustomer(cleanName, cleanPhone, cleanEmail)
                signupResult.fold(
                    onSuccess = { issued ->
                        val issuedDifferentCard = previousUniqueId.isBlank() || issued.uniqueId != previousUniqueId
                        if (issuedDifferentCard) {
                            if (previousUniqueId.isNotBlank()) {
                                val prevStamps = previousCard?.stamps ?: MenuCatalog.POINTS_FOR_FREE_DRINK
                                guestStore.recordCompletedLoyaltyCard(
                                    uniqueId = previousUniqueId,
                                    cardUrl = archivedUrl,
                                    stamps = prevStamps
                                )
                                if (currentUserId != null) {
                                    val curProfile = (profileState.value as? UiState.Success)?.data
                                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                                        repository.upsertLoyaltyCardRecord(
                                            memberId = curProfile?.loyaltyMemberId.orEmpty(),
                                            cardUniqueId = previousUniqueId,
                                            cardUrl = archivedUrl,
                                            customerName = cleanName,
                                            customerPhone = cleanPhone,
                                            customerEmail = cleanEmail,
                                            stampsEarned = prevStamps,
                                            maxStamps = previousCard?.totalStamps ?: 8,
                                            status = "archived"
                                        )
                                    }
                                }
                            }
                            val saveResult = if (currentUserId != null) {
                                withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                                    repository.saveLoyaltyCard(
                                        name = cleanName,
                                        phone = cleanPhone,
                                        cardUrl = issued.cardUrl,
                                        email = cleanEmail,
                                        stamps = 0,
                                        maxStamps = 8,
                                        status = "re_enrolled",
                                        incrementCompletedCards = previousUniqueId.isNotBlank()
                                    )
                                } ?: Result.success("SYNCED")
                            } else {
                                guestStore.saveLoyaltyCard(
                                    name = cleanName,
                                    phone = cleanPhone,
                                    cardUrl = issued.cardUrl,
                                    email = cleanEmail,
                                    stamps = 0,
                                    maxStamps = 8,
                                    status = "re_enrolled",
                                    incrementCompletedCards = previousUniqueId.isNotBlank()
                                )
                            }
                            _uiState.update { state ->
                                if (saveResult.isSuccess) {
                                    state.copy(
                                        isSavingLoyalty = false,
                                        stampeeSyncError = null,
                                        reEnrollNotice = null,
                                        lastCompletedCardUrl = archivedUrl.takeIf { it.isNotBlank() },
                                        lastCompletedCardId = previousUniqueId.takeIf { it.isNotBlank() },
                                        customerName = cleanName,
                                        customerPhone = cleanPhone,
                                        toastMessage = "🎉 Re-enrolled! Your new Loyalty Card is ready."
                                    )
                                } else {
                                    state.copy(
                                        isSavingLoyalty = false,
                                        stampeeSyncError = saveResult.exceptionOrNull()?.message
                                            ?: "Issued on Stampee, but failed to save locally.",
                                        toastMessage = "Could not save new loyalty card."
                                    )
                                }
                            }
                            if (saveResult.isSuccess) {
                                lastFetchedCardId = null
                                refreshLiveStampeeCard(issued.uniqueId)
                                onFinished()
                            }
                        } else {
                            // Stampee returned the same uniqueId — check if Stampee already reset stamps to 0
                            val freshCheck = StampeeService.fetchLiveCard(issued.uniqueId).getOrNull()
                            if (freshCheck != null && !freshCheck.isCompleted) {
                                val archivedCycleId = "$previousUniqueId-cycle-${System.currentTimeMillis() / 1000L}"
                                val prevStamps = previousCard?.stamps ?: MenuCatalog.POINTS_FOR_FREE_DRINK
                                guestStore.recordCompletedLoyaltyCard(
                                    uniqueId = archivedCycleId,
                                    cardUrl = archivedUrl,
                                    stamps = prevStamps
                                )
                                if (currentUserId != null) {
                                    val curProfile = (profileState.value as? UiState.Success)?.data
                                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                                        repository.upsertLoyaltyCardRecord(
                                            memberId = curProfile?.loyaltyMemberId.orEmpty(),
                                            cardUniqueId = archivedCycleId,
                                            cardUrl = archivedUrl,
                                            customerName = cleanName,
                                            customerPhone = cleanPhone,
                                            customerEmail = cleanEmail,
                                            stampsEarned = prevStamps,
                                            maxStamps = previousCard?.totalStamps ?: 8,
                                            status = "archived"
                                        )
                                        repository.saveLoyaltyCard(
                                            name = cleanName,
                                            phone = cleanPhone,
                                            cardUrl = issued.cardUrl,
                                            email = cleanEmail,
                                            stamps = freshCheck.stamps,
                                            maxStamps = freshCheck.totalStamps,
                                            status = "re_enrolled",
                                            incrementCompletedCards = true
                                        )
                                    }
                                } else {
                                    guestStore.saveLoyaltyCard(
                                        name = cleanName,
                                        phone = cleanPhone,
                                        cardUrl = issued.cardUrl,
                                        email = cleanEmail,
                                        stamps = freshCheck.stamps,
                                        maxStamps = freshCheck.totalStamps,
                                        status = "re_enrolled",
                                        incrementCompletedCards = true
                                    )
                                }
                                _uiState.update { state ->
                                    state.copy(
                                        isSavingLoyalty = false,
                                        stampeeLiveCard = freshCheck,
                                        stampeeSyncError = null,
                                        reEnrollNotice = null,
                                        customerName = cleanName,
                                        customerPhone = cleanPhone,
                                        toastMessage = "🎉 Loyalty Card renewed! Ready for your next 8 stamps."
                                    )
                                }
                                onFinished()
                            } else {
                                // Stampee still links this mobile number to the completed card:
                                // archive completed card & switch cleanly into Re-Enrollment Signup mode
                                if (previousUniqueId.isNotBlank()) {
                                    val prevStamps = previousCard?.stamps ?: MenuCatalog.POINTS_FOR_FREE_DRINK
                                    guestStore.recordCompletedLoyaltyCard(
                                        uniqueId = previousUniqueId,
                                        cardUrl = archivedUrl,
                                        stamps = prevStamps
                                    )
                                    if (currentUserId != null) {
                                        val curProfile = (profileState.value as? UiState.Success)?.data
                                        withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                                            repository.upsertLoyaltyCardRecord(
                                                memberId = curProfile?.loyaltyMemberId.orEmpty(),
                                                cardUniqueId = previousUniqueId,
                                                cardUrl = archivedUrl,
                                                customerName = cleanName,
                                                customerPhone = cleanPhone,
                                                customerEmail = cleanEmail,
                                                stampsEarned = prevStamps,
                                                maxStamps = previousCard?.totalStamps ?: 8,
                                                status = "archived"
                                            )
                                        }
                                    }
                                }
                                lastFetchedCardId = null
                                if (currentUserId != null) {
                                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                                        repository.saveLoyaltyCard(
                                            name = cleanName,
                                            phone = cleanPhone,
                                            cardUrl = "",
                                            email = cleanEmail,
                                            incrementCompletedCards = previousUniqueId.isNotBlank()
                                        )
                                    }
                                } else {
                                    guestStore.saveLoyaltyCard(
                                        name = cleanName,
                                        phone = cleanPhone,
                                        cardUrl = "",
                                        email = cleanEmail,
                                        incrementCompletedCards = previousUniqueId.isNotBlank()
                                    )
                                }
                                _uiState.update { state ->
                                    state.copy(
                                        isSavingLoyalty = false,
                                        stampeeLiveCard = null,
                                        stampeeSyncError = null,
                                        customerName = cleanName,
                                        customerPhone = cleanPhone,
                                        lastCompletedCardUrl = archivedUrl.takeIf { it.isNotBlank() },
                                        lastCompletedCardId = previousUniqueId.takeIf { it.isNotBlank() },
                                        reEnrollNotice = "Your completed 8-stamp card ($previousUniqueId) is still marked active on Stampee for this mobile number. Once Cafe staff redeems it, tap Create & Sync again — or re-enroll with another mobile/email, use the Stampee Web Form, or message staff to issue a new card.",
                                        toastMessage = "Completed card archived — ready to enroll your new card!"
                                    )
                                }
                                onFinished()
                            }
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Unable to re-enroll with Stampee right now."
                        _uiState.update {
                            it.copy(
                                isSavingLoyalty = false,
                                stampeeSyncError = msg,
                                toastMessage = msg
                            )
                        }
                    }
                )
            } finally {
                _uiState.update { it.copy(isSavingLoyalty = false) }
            }
        }
    }

    fun restorePreviousLoyaltyCard(cardUrl: String, profile: UserProfile?) {
        val cleanUrl = cardUrl.trim()
        val uniqueId = MenuCatalog.extractStampeeCardUniqueId(cleanUrl) ?: return
        val name = (profile?.loyaltyName?.ifBlank { profile.name } ?: _uiState.value.customerName)
            .trim()
            .ifBlank { "LaLuna Member" }
        val phone = (profile?.loyaltyPhone?.ifBlank { profile.phone } ?: _uiState.value.customerPhone)
            .trim()
            .takeUnless { it.isBlank() || it == "Pending" }
            ?: "Pending"
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingLoyalty = true, stampeeSyncError = null) }
            try {
                if (currentUserId != null) {
                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                        repository.saveLoyaltyCard(name, phone, cleanUrl)
                    }
                } else {
                    guestStore.saveLoyaltyCard(name, phone, cleanUrl)
                }
                _uiState.update {
                    it.copy(
                        isSavingLoyalty = false,
                        reEnrollNotice = null,
                        toastMessage = "Restored completed card ($uniqueId)."
                    )
                }
                lastFetchedCardId = null
                refreshLiveStampeeCard(uniqueId)
            } finally {
                _uiState.update { it.copy(isSavingLoyalty = false) }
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
                    category = item.category,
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

    fun removeCartItem(cartId: Long) {
        _uiState.update { state ->
            val removed = state.cart.find { it.cartId == cartId }
            val updated = state.cart.filterNot { it.cartId == cartId }
            state.copy(
                cart = updated,
                toastMessage = if (removed != null) "Removed ${removed.name}" else state.toastMessage
            )
        }
    }

    fun saveProfileDetails(
        name: String,
        phone: String,
        email: String,
        birthday: String,
        defaultDeliveryAddress: String,
        deliveryNotes: String,
        preferredSeatingArea: SeatingArea,
        preferredPaymentMethod: PaymentMethod,
        onSaved: () -> Unit
    ) {
        if (_uiState.value.isSavingProfile) return
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        val cleanEmail = email.trim()
        val cleanBirthday = birthday.trim()
        val cleanAddress = defaultDeliveryAddress.trim()
        val cleanNotes = deliveryNotes.trim()
        if (cleanName.isEmpty()) {
            showToast("Please enter your full name.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingProfile = true) }
            try {
                val result = if (currentUserId != null) {
                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                        repository.updateCustomerProfile(
                            name = cleanName,
                            phone = cleanPhone,
                            email = cleanEmail,
                            birthday = cleanBirthday,
                            defaultDeliveryAddress = cleanAddress,
                            deliveryNotes = cleanNotes,
                            preferredOrderMode = _uiState.value.orderMode,
                            preferredSeatingArea = preferredSeatingArea,
                            preferredPaymentMethod = preferredPaymentMethod
                        )
                    } ?: Result.success(Unit)
                } else {
                    guestStore.saveCustomerProfile(
                        name = cleanName,
                        phone = cleanPhone,
                        email = cleanEmail,
                        birthday = cleanBirthday,
                        defaultDeliveryAddress = cleanAddress,
                        deliveryNotes = cleanNotes,
                        preferredOrderMode = _uiState.value.orderMode,
                        preferredSeatingArea = preferredSeatingArea,
                        preferredPaymentMethod = preferredPaymentMethod
                    )
                }
                _uiState.update { state ->
                    state.copy(
                        isSavingProfile = false,
                        customerName = cleanName,
                        customerPhone = cleanPhone,
                        deliveryAddress = cleanAddress.ifBlank { state.deliveryAddress },
                        deliveryNotes = cleanNotes.ifBlank { state.deliveryNotes },
                        dineSeating = preferredSeatingArea,
                        paymentMethod = preferredPaymentMethod,
                        toastMessage = if (result.isSuccess) "Customer details saved!" else "Failed to save customer details"
                    )
                }
                if (result.isSuccess) onSaved()
            } finally {
                _uiState.update { it.copy(isSavingProfile = false) }
            }
        }
    }

    fun signUpWithStampee(
        name: String,
        phone: String,
        email: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSavingLoyalty) return
        val cleanName = name.trim()
        val cleanPhone = MenuCatalog.normalizePhoneInput(phone)
        val cleanEmail = email.trim()

        if (cleanName.isEmpty()) {
            val msg = "Please enter your Full Name."
            _uiState.update { it.copy(stampeeSyncError = msg, toastMessage = msg) }
            return
        }
        if (!StampeeService.isValidPhoneNumber(cleanPhone)) {
            val msg = "Mobile Number is required (at least 7 digits)."
            _uiState.update { it.copy(stampeeSyncError = msg, toastMessage = msg) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingLoyalty = true, stampeeSyncError = null) }
            try {
                val signupResult = StampeeService.registerCustomer(cleanName, cleanPhone, cleanEmail)
                signupResult.fold(
                    onSuccess = { issued ->
                        val saveResult = if (currentUserId != null) {
                            withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                                repository.saveLoyaltyCard(
                                    name = cleanName,
                                    phone = cleanPhone,
                                    cardUrl = issued.cardUrl,
                                    email = cleanEmail
                                )
                            } ?: Result.success("SYNCED")
                        } else {
                            guestStore.saveLoyaltyCard(
                                name = cleanName,
                                phone = cleanPhone,
                                cardUrl = issued.cardUrl,
                                email = cleanEmail
                            )
                        }
                        _uiState.update { state ->
                            if (saveResult.isSuccess) {
                                state.copy(
                                    isSavingLoyalty = false,
                                    stampeeSyncError = null,
                                    reEnrollNotice = null,
                                    customerName = cleanName,
                                    customerPhone = cleanPhone,
                                    toastMessage = if (issued.outcome == "redirect_existing") {
                                        "Existing Stampee card synced!"
                                    } else {
                                        "Signed up & synced with Stampee!"
                                    }
                                )
                            } else {
                                val saveErr = saveResult.exceptionOrNull()?.message
                                    ?: "Registered on Stampee, but failed to save locally."
                                state.copy(
                                    isSavingLoyalty = false,
                                    stampeeSyncError = saveErr,
                                    toastMessage = "Could not save loyalty card."
                                )
                            }
                        }
                        if (saveResult.isSuccess) {
                            lastFetchedCardId = null
                            refreshLiveStampeeCard(issued.uniqueId)
                            onSuccess()
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Unable to sync with Stampee. Please try again."
                        _uiState.update {
                            it.copy(
                                isSavingLoyalty = false,
                                stampeeSyncError = msg,
                                toastMessage = msg
                            )
                        }
                    }
                )
            } finally {
                _uiState.update { it.copy(isSavingLoyalty = false) }
            }
        }
    }

    fun saveLoyaltyCard(
        name: String,
        phone: String,
        cardUrl: String,
        email: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSavingLoyalty) return
        val cleanName = name.trim()
        val cleanPhone = MenuCatalog.normalizePhoneInput(phone)
        val cleanUrl = cardUrl.trim()

        if (cleanName.isEmpty() || !StampeeService.isValidPhoneNumber(cleanPhone)) {
            val msg = "Please enter your Full Name and a valid Mobile Number (required)."
            _uiState.update { it.copy(stampeeSyncError = msg, toastMessage = msg) }
            return
        }

        val uniqueId = MenuCatalog.extractStampeeCardUniqueId(cleanUrl)
        if (uniqueId == null) {
            signUpWithStampee(cleanName, cleanPhone, email, onSuccess)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSavingLoyalty = true, stampeeSyncError = null) }
            try {
                val result = if (currentUserId != null) {
                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                        repository.saveLoyaltyCard(
                            name = cleanName,
                            phone = cleanPhone,
                            cardUrl = cleanUrl,
                            email = email.trim()
                        )
                    } ?: Result.success("SYNCED")
                } else {
                    guestStore.saveLoyaltyCard(
                        name = cleanName,
                        phone = cleanPhone,
                        cardUrl = cleanUrl,
                        email = email.trim()
                    )
                }
                _uiState.update { state ->
                    if (result.isSuccess) {
                        state.copy(
                            isSavingLoyalty = false,
                            customerName = cleanName,
                            customerPhone = cleanPhone,
                            toastMessage = "Loyalty Card saved & synced!"
                        )
                    } else {
                        state.copy(
                            isSavingLoyalty = false,
                            stampeeSyncError = result.exceptionOrNull()?.message,
                            toastMessage = "Could not save loyalty card. Please try again."
                        )
                    }
                }
                if (result.isSuccess) {
                    lastFetchedCardId = null
                    refreshLiveStampeeCard(uniqueId)
                    onSuccess()
                }
            } finally {
                _uiState.update { it.copy(isSavingLoyalty = false) }
            }
        }
    }

    fun submitOrder(
        profile: UserProfile?,
        onReceiptReady: (SubmittedOrderReceipt) -> Unit
    ) {
        val state = _uiState.value
        if (state.isSubmittingOrder) return
        if (state.cart.isEmpty()) {
            val msg = "Your cart is empty."
            _uiState.update { it.copy(checkoutValidationError = msg, toastMessage = msg) }
            return
        }
        val name = state.customerName.trim()
        val phone = state.customerPhone.trim()
        if (name.isEmpty() || phone.isEmpty()) {
            val msg = "Please enter your Full Name and Mobile Number."
            _uiState.update { it.copy(checkoutValidationError = msg, toastMessage = msg) }
            return
        }

        val modeHeader: String
        val modeDetails: String
        when (state.orderMode) {
            OrderMode.DINE_IN -> {
                if (state.dineDate.isBlank() || state.dineTime.isBlank()) {
                    val msg = "Please select your Arrival Date and Time."
                    _uiState.update { it.copy(checkoutValidationError = msg, toastMessage = msg) }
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
                        val msg = "Please select your Preferred Pick-up Time."
                        _uiState.update { it.copy(checkoutValidationError = msg, toastMessage = msg) }
                        return
                    }
                    formatTime12h(state.pickupTime)
                }
                modeHeader = "🛍️ SELF PICK-UP"
                modeDetails = "⏰ Pick-up Time: $pTimeText"
            }
            OrderMode.DELIVERY -> {
                val addr = state.deliveryAddress.trim()
                val lat = state.pinnedLatitude
                val lng = state.pinnedLongitude
                if (addr.isEmpty() && (lat == null || lng == null)) {
                    val msg = "Please pin your location on the map or enter your Delivery Address."
                    _uiState.update {
                        it.copy(checkoutValidationError = msg, toastMessage = msg)
                    }
                    return
                }
                val resolvedAddr = addr.ifBlank {
                    String.format(Locale.US, "Pinned Location (%.5f, %.5f)", lat, lng)
                }
                val notes = state.deliveryNotes.trim()
                modeHeader = "🛵 DELIVERY"
                modeDetails = buildString {
                    append("📍 Address: $resolvedAddr")
                    if (lat != null && lng != null) {
                        append(String.format(Locale.US, "\n📌 Map Pin: https://maps.google.com/?q=%.6f,%.6f", lat, lng))
                    }
                    if (notes.isNotEmpty()) append("\n📝 Rider Notes: $notes")
                }
            }
        }

        val ref = "#LL-${Random.nextInt(1000, 10000)}"
        val subtotal = state.subtotal
        val takeawayBoxCount = state.takeawayBoxCount
        val takeawayBoxFee = state.takeawayBoxFee
        val deliveryFee = takeawayBoxFee
        val grandTotal = state.grandTotal
        val itemCount = state.totalItemCount
        val paymentLabel = when (state.paymentMethod) {
            PaymentMethod.CASH -> "Cash (${state.orderMode.cashPaymentLabel()})"
            PaymentMethod.GCASH_QRPH -> state.paymentMethod.label
            PaymentMethod.CREDIT_DEBIT_CARD -> "Credit/Debit Card (Tap on Terminal)"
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

        val takeawayBoxSummaryLine = if (takeawayBoxFee > 0) {
            "\nTakeaway Box ($takeawayBoxCount food item${if (takeawayBoxCount == 1) "" else "s"} × ₱${MenuCatalog.TAKEAWAY_BOX_FEE_PER_ITEM}): ₱$takeawayBoxFee"
        } else {
            ""
        }
        val deliverySummaryLine = if (state.orderMode == OrderMode.DELIVERY) {
            "\nDelivery Area: Catarman only (Brgy. Tangaro–Compol)" +
                "\nDelivery Fee: Confirmed in FB Messenger upon order confirmation"
        } else {
            ""
        }
        val totalSummaryLine = if (state.orderMode == OrderMode.DELIVERY) {
            "ITEMS TOTAL: ₱$grandTotal (+ Delivery Fee TBD in Messenger)"
        } else {
            "TOTAL: ₱$grandTotal"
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
            append("Subtotal: ₱$subtotal$takeawayBoxSummaryLine$deliverySummaryLine\n")
            append("$totalSummaryLine\n")
            append("💳 Payment: $paymentLabel\n")
            append("🎟️ Stampee Card: Staff will add stamp upon confirmation")
        }

        val messengerUrl = MenuCatalog.buildMessengerPrefillUrl(orderMessage)
        val receipt = SubmittedOrderReceipt(
            orderRef = ref,
            orderSlip = orderMessage,
            messengerUrl = messengerUrl
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingOrder = true, checkoutValidationError = null) }
            try {
                val customerEmail = profile?.loyaltyEmail?.ifBlank { profile.email }?.takeIf { it.isNotBlank() }
                val activeCardUniqueId = profile?.loyaltyCardUniqueId?.ifBlank {
                    MenuCatalog.extractStampeeCardUniqueId(profile.loyaltyCardUrl).orEmpty()
                }?.takeIf { it.isNotBlank() }
                val orderSeating = if (state.orderMode == OrderMode.DINE_IN) state.dineSeating.label else null
                val orderAddress = if (state.orderMode == OrderMode.DELIVERY) state.deliveryAddress.trim().takeIf { it.isNotBlank() } else null

                val result = if (currentUserId != null) {
                    // Bound Firestore server-ack wait so offline/slow networks never stick the Messenger CTA;
                    // Firestore SDK still commits locally and syncs automatically once online.
                    withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                        repository.createOrder(
                            orderRef = ref,
                            orderMode = state.orderMode,
                            customerName = name,
                            customerPhone = phone,
                            customerEmail = customerEmail,
                            memberId = activeMemberId,
                            loyaltyCardUniqueId = activeCardUniqueId,
                            seatingArea = orderSeating,
                            deliveryAddress = orderAddress,
                            modeDetails = modeDetails,
                            itemsSummary = itemsCompactSummary,
                            itemCount = itemCount,
                            subtotal = subtotal,
                            deliveryFee = deliveryFee,
                            paymentMethod = paymentLabel,
                            orderSlip = orderMessage
                        )
                    } ?: Result.success("queued_offline")
                } else {
                    guestStore.addOrder(
                        orderRef = ref,
                        orderMode = state.orderMode,
                        customerName = name,
                        customerPhone = phone,
                        customerEmail = customerEmail,
                        memberId = activeMemberId,
                        loyaltyCardUniqueId = activeCardUniqueId,
                        seatingArea = orderSeating,
                        deliveryAddress = orderAddress,
                        modeDetails = modeDetails,
                        itemsSummary = itemsCompactSummary,
                        itemCount = itemCount,
                        subtotal = subtotal,
                        deliveryFee = deliveryFee,
                        paymentMethod = paymentLabel,
                        orderSlip = orderMessage
                    )
                }
                // Record lifetime order statistics & remember customer preferences asynchronously
                if (currentUserId != null) {
                    viewModelScope.launch {
                        withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                            repository.recordOrderStats(
                                customerName = name,
                                customerPhone = phone,
                                orderMode = state.orderMode,
                                seatingArea = if (state.orderMode == OrderMode.DINE_IN) state.dineSeating else null,
                                paymentMethod = state.paymentMethod,
                                deliveryAddress = state.deliveryAddress,
                                deliveryNotes = state.deliveryNotes,
                                orderTotal = grandTotal
                            )
                        }
                    }
                } else {
                    guestStore.recordOrderStats(
                        customerName = name,
                        customerPhone = phone,
                        orderMode = state.orderMode,
                        seatingArea = if (state.orderMode == OrderMode.DINE_IN) state.dineSeating else null,
                        paymentMethod = state.paymentMethod,
                        deliveryAddress = state.deliveryAddress,
                        deliveryNotes = state.deliveryNotes,
                        orderTotal = grandTotal
                    )
                }
                _uiState.update {
                    it.copy(
                        isSubmittingOrder = false,
                        cart = emptyList(),
                        lastReceipt = receipt,
                        toastMessage = if (result.isSuccess) {
                            "Order $ref saved! Opening Messenger..."
                        } else {
                            "Order slip ready — opening Messenger"
                        }
                    )
                }
                onReceiptReady(receipt)
            } finally {
                _uiState.update { it.copy(isSubmittingOrder = false) }
            }
        }
    }

    fun simulateNextStaffUpdate(order: CafeOrder) {
        val orderId = order.id
        if (orderId.isBlank()) return
        val nextStatus = order.resolvedStatus().nextSimulatedStaffStatus() ?: return
        val mode = order.resolvedOrderMode()
        cancelStaffSimulation(orderId)
        viewModelScope.launch {
            val result = persistOrderStatus(orderId, nextStatus.wireValue)
            val toast = when (nextStatus) {
                OrderStatus.CONFIRMED -> if (mode == OrderMode.DELIVERY) {
                    "${order.orderRef} received in Messenger! Prep takes 20–30 mins before Out for Delivery."
                } else {
                    "Cafe staff confirmed ${order.orderRef} — now preparing!"
                }
                OrderStatus.READY -> "${order.orderRef} is now ${nextStatus.displayLabel(mode)}!"
                else -> "Order status updated"
            }
            showToast(if (result.isSuccess) toast else "Unable to update order status")
        }
    }

    fun markOrderStatus(orderId: String, newStatus: String) {
        if (newStatus == OrderStatus.COMPLETED.wireValue || newStatus == OrderStatus.CANCELLED.wireValue) {
            cancelStaffSimulation(orderId)
        }
        viewModelScope.launch {
            val result = persistOrderStatus(orderId, newStatus)
            val label = when (newStatus) {
                OrderStatus.CONFIRMED.wireValue -> "Order confirmed by Cafe staff"
                OrderStatus.READY.wireValue -> "Order is ready / out for delivery!"
                OrderStatus.COMPLETED.wireValue -> "Order marked completed"
                OrderStatus.CANCELLED.wireValue -> "Order cancelled"
                else -> "Order status updated"
            }
            showToast(if (result.isSuccess) label else "Unable to update order status")
        }
    }

    fun deleteOrder(orderId: String, orderRef: String) {
        if (orderId.isBlank()) return
        cancelStaffSimulation(orderId)
        viewModelScope.launch {
            val result = if (currentUserId != null) {
                withTimeoutOrNull(FIRESTORE_WRITE_TIMEOUT_MS) {
                    repository.deleteOrder(orderId)
                } ?: Result.success(Unit)
            } else {
                guestStore.deleteOrder(orderId)
            }
            val label = if (orderRef.isNotBlank()) "Deleted order $orderRef" else "Order deleted"
            showToast(if (result.isSuccess) label else "Unable to delete order")
        }
    }

    private companion object {
        const val TAG = "LaLunaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val FIRESTORE_WRITE_TIMEOUT_MS = 3500L
        const val SIMULATED_CONFIRM_DELAY_SECONDS = 8
        const val SIMULATED_READY_DELAY_SECONDS = 10
        const val SIMULATED_DELIVERY_PREP_DELAY_SECONDS = 25 * 60 // 20–30 mins delivery prep after Messenger confirmation
    }
}
