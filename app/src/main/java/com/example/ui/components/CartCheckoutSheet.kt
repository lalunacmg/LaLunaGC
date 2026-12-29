package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MenuCatalog
import com.example.data.OrderMode
import com.example.data.PaymentMethod
import com.example.data.PickupScheduleType
import com.example.data.SeatingArea
import com.example.data.UserProfile
import com.example.ui.LaLunaUiState
import com.example.ui.formatTime12h
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaGold
import com.example.ui.theme.LunaGoldLight
import com.example.ui.theme.LunaGreen
import com.example.ui.theme.LunaMessenger
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaRed
import com.example.ui.theme.LunaRedSoft
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutSheet(
    uiState: LaLunaUiState,
    profile: UserProfile?,
    onDismiss: () -> Unit,
    onModeChange: (OrderMode) -> Unit,
    onUpdateItemQty: (Long, Int) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onOpenRewards: () -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onDineDateChange: (String) -> Unit,
    onDineTimeChange: (String) -> Unit,
    onDinePaxDelta: (Int) -> Unit,
    onDineSeatingChange: (SeatingArea) -> Unit,
    onPickupTypeChange: (PickupScheduleType) -> Unit,
    onPickupTimeChange: (String) -> Unit,
    onDeliveryAddressChange: (String) -> Unit,
    onPinDeliveryLocation: (Double, Double, String?) -> Unit,
    onClearDeliveryPin: () -> Unit,
    onDeliveryNotesChange: (String) -> Unit,
    onPaymentMethodChange: (PaymentMethod) -> Unit,
    onShowToast: (String) -> Unit,
    onSubmitOrder: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    var showDatePicker by remember { mutableStateOf(false) }
    var showDineTimePicker by remember { mutableStateOf(false) }
    var showPickupTimePicker by remember { mutableStateOf(false) }
    var showMapPicker by remember { mutableStateOf(false) }
    var isPinningGps by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.checkoutValidationError) {
        if (!uiState.checkoutValidationError.isNullOrBlank()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    fun pinCurrentGpsLocation() {
        if (isPinningGps) return
        scope.launch {
            isPinningGps = true
            try {
                val coords = fetchCurrentDeviceLocation(context)
                if (coords != null) {
                    val resolved = reverseGeocodeCoordinates(context, coords.first, coords.second)
                    onPinDeliveryLocation(coords.first, coords.second, resolved)
                    onShowToast("Location pinned! You can also adjust on the map.")
                } else {
                    onShowToast("GPS unavailable — tap 'Pick on Map' to pin manually.")
                    showMapPicker = true
                }
            } finally {
                isPinningGps = false
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            pinCurrentGpsLocation()
        } else {
            onShowToast("Permission denied — use 'Pick on Map' or enter address.")
            showMapPicker = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LunaCard,
        contentColor = LunaTextPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Top Header + Mode Switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Your Order",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        val modeSubtitle = when (uiState.orderMode) {
                            OrderMode.DINE_IN -> "Advance Dine-in Reservation"
                            OrderMode.PICKUP -> "Self Pick-up / Takeout Mode"
                            OrderMode.DELIVERY -> "Delivery Mode"
                        }
                        Text(
                            text = modeSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = LunaEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_cart_sheet_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(LunaCardElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = LunaTextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Inline 3-way Order Mode Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(LunaSurfaceDark)
                        .border(1.dp, LunaBorder, RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OrderMode.entries.forEach { mode ->
                        val active = uiState.orderMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable { onModeChange(mode) }
                                .testTag("cart_mode_${mode.wireValue}"),
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) LunaOrange else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when (mode) {
                                        OrderMode.DINE_IN -> Icons.Filled.Restaurant
                                        OrderMode.PICKUP -> Icons.Filled.ShoppingBag
                                        OrderMode.DELIVERY -> Icons.Filled.DeliveryDining
                                    },
                                    contentDescription = null,
                                    tint = if (active) Color.White else LunaTextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = mode.displayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) Color.White else LunaTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = LunaBorder)

            // Scrollable Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (uiState.cart.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            tint = LunaTextSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Your cart is empty.\nTap any item from the menu to start ordering!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunaTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    // Cart Items
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.cart.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = LunaSurfaceDark,
                                border = BorderStroke(1.dp, LunaBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.details.isNotBlank()) {
                                            Text(
                                                text = item.details,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = LunaTextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "₱${item.lineTotal}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = LunaOrangeLight
                                            )
                                            if ((uiState.orderMode == OrderMode.PICKUP || uiState.orderMode == OrderMode.DELIVERY) &&
                                                MenuCatalog.hasTakeawayBoxFee(item.category)
                                            ) {
                                                Text(
                                                    text = "+₱${item.qty * MenuCatalog.TAKEAWAY_BOX_FEE_PER_ITEM} box",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LunaGoldLight
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(LunaCard)
                                                .border(1.dp, LunaBorder, RoundedCornerShape(10.dp)),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = { onUpdateItemQty(item.cartId, -1) },
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Remove,
                                                    contentDescription = stringResource(R.string.cd_decrease_qty),
                                                    tint = LunaTextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = "${item.qty}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White
                                            )
                                            IconButton(
                                                onClick = { onUpdateItemQty(item.cartId, 1) },
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = stringResource(R.string.cd_increase_qty),
                                                    tint = LunaTextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = LunaRed.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, LunaRed.copy(alpha = 0.40f))
                                        ) {
                                            IconButton(
                                                onClick = { onRemoveItem(item.cartId) },
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .testTag("cart_delete_${item.cartId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.DeleteOutline,
                                                    contentDescription = stringResource(R.string.cd_remove_item),
                                                    tint = LunaRedSoft,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Stampee Loyalty Card Banner (Staff-Stamped Only)
                    val isStampeeSynced = profile?.let {
                        it.loyaltyActive && MenuCatalog.isValidCustomerCardUrl(it.loyaltyCardUrl)
                    } == true
                    val activeMemberId = profile?.takeIf { isStampeeSynced && it.loyaltyMemberId.isNotBlank() }?.loyaltyMemberId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LunaSurfaceDark,
                        border = BorderStroke(
                            1.dp,
                            if (isStampeeSynced) LunaGreen.copy(alpha = 0.5f) else LunaGold.copy(alpha = 0.4f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CardGiftcard,
                                    contentDescription = null,
                                    tint = if (isStampeeSynced) LunaEmerald else LunaGoldLight,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (activeMemberId != null) {
                                            "Stampee Card Synced ($activeMemberId)"
                                        } else {
                                            "LaLuna × Stampee (7 Stamps = 8th FREE)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Cafe staff updates your stamps upon order confirmation.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LunaTextSecondary
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onOpenRewards()
                                },
                                modifier = Modifier.testTag("cart_loyalty_action_button")
                            ) {
                                Text(
                                    text = if (activeMemberId != null) "MY CARD" else "VIEW CARD",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LunaOrangeLight
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = LunaBorder)

                    // Customer Details
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "CUSTOMER DETAILS",
                            style = MaterialTheme.typography.labelSmall,
                            color = LunaTextSecondary
                        )
                        LunaOutlinedField(
                            value = uiState.customerName,
                            onValueChange = onNameChange,
                            placeholder = "Full Name *",
                            testTag = "checkout_name_input"
                        )
                        LunaOutlinedField(
                            value = uiState.customerPhone,
                            onValueChange = onPhoneChange,
                            placeholder = "Mobile Number (e.g. 0917…) *",
                            keyboardType = KeyboardType.Phone,
                            testTag = "checkout_phone_input"
                        )
                    }

                    // Mode-Specific Section
                    when (uiState.orderMode) {
                        OrderMode.DINE_IN -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = LunaSurfaceDark,
                                border = BorderStroke(1.dp, LunaOrange.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Advance Dine-in Reservation",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LunaOrangeLight
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PickerChipBox(
                                            label = "Arrival Date *",
                                            value = uiState.dineDate,
                                            icon = Icons.Filled.CalendarToday,
                                            onClick = { showDatePicker = true },
                                            modifier = Modifier.weight(1f),
                                            testTag = "dine_date_picker_button"
                                        )
                                        PickerChipBox(
                                            label = "Arrival Time *",
                                            value = formatTime12h(uiState.dineTime),
                                            icon = Icons.Filled.AccessTime,
                                            onClick = { showDineTimePicker = true },
                                            modifier = Modifier.weight(1f),
                                            testTag = "dine_time_picker_button"
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Guests (Pax) *",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LunaTextSecondary
                                        )
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(LunaCard)
                                                .border(1.dp, LunaBorder, RoundedCornerShape(10.dp)),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = { onDinePaxDelta(-1) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Remove,
                                                    contentDescription = stringResource(R.string.cd_decrease_qty),
                                                    tint = LunaTextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = "${uiState.dinePax} pax",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp)
                                            )
                                            IconButton(
                                                onClick = { onDinePaxDelta(1) },
                                                modifier = Modifier.size(40.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Add,
                                                    contentDescription = stringResource(R.string.cd_increase_qty),
                                                    tint = LunaTextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Seating Area",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LunaTextSecondary
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            SeatingArea.entries.forEach { area ->
                                                val selected = uiState.dineSeating == area
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable { onDineSeatingChange(area) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (selected) LunaOrange.copy(alpha = 0.16f) else LunaCard,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (selected) LunaOrange else LunaBorder
                                                    )
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 6.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = when (area) {
                                                                SeatingArea.ANY -> "Any"
                                                                SeatingArea.INDOOR -> "Indoor AC"
                                                                SeatingArea.AL_FRESCO -> "Al Fresco"
                                                            },
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (selected) Color.White else LunaTextSecondary,
                                                            textAlign = TextAlign.Center,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        OrderMode.PICKUP -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = LunaSurfaceDark,
                                border = BorderStroke(1.dp, LunaGreen.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Pick-up Schedule",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LunaEmerald
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val isAsap = uiState.pickupScheduleType == PickupScheduleType.ASAP
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onPickupTypeChange(PickupScheduleType.ASAP) }
                                                .testTag("pickup_asap_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isAsap) LunaOrange.copy(alpha = 0.16f) else LunaCard,
                                            border = BorderStroke(1.dp, if (isAsap) LunaOrange else LunaBorder)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "ASAP (15–20 mins)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isAsap) LunaOrangeLight else LunaTextSecondary,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onPickupTypeChange(PickupScheduleType.SCHEDULED) }
                                                .testTag("pickup_scheduled_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (!isAsap) LunaOrange.copy(alpha = 0.16f) else LunaCard,
                                            border = BorderStroke(1.dp, if (!isAsap) LunaOrange else LunaBorder)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "Schedule Time",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (!isAsap) LunaOrangeLight else LunaTextSecondary,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (uiState.pickupScheduleType == PickupScheduleType.SCHEDULED) {
                                        PickerChipBox(
                                            label = "Preferred Pick-up Time *",
                                            value = formatTime12h(uiState.pickupTime),
                                            icon = Icons.Filled.AccessTime,
                                            onClick = { showPickupTimePicker = true },
                                            modifier = Modifier.fillMaxWidth(),
                                            testTag = "pickup_time_picker_button"
                                        )
                                    }
                                }
                            }
                        }

                        OrderMode.DELIVERY -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = LunaSurfaceDark,
                                border = BorderStroke(1.dp, LunaBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "DELIVERY LOCATION",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = LunaOrangeLight
                                        )
                                        if (uiState.pinnedLatitude != null && uiState.pinnedLongitude != null) {
                                            Text(
                                                text = "CLEAR PIN",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = LunaRedSoft,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable(onClick = onClearDeliveryPin)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    .testTag("clear_delivery_pin_button")
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = LunaGold.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.45f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = MenuCatalog.DELIVERY_COVERAGE_NOTE,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = LunaGoldLight
                                            )
                                            Text(
                                                text = MenuCatalog.DELIVERY_FEE_NOTICE,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LunaTextPrimary
                                            )
                                        }
                                    }

                                    // Pin GPS or Open Interactive Map Picker
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(enabled = !isPinningGps) {
                                                    if (hasLocationPermission(context)) {
                                                        pinCurrentGpsLocation()
                                                    } else {
                                                        locationPermissionLauncher.launch(
                                                            arrayOf(
                                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                                            )
                                                        )
                                                    }
                                                }
                                                .testTag("pin_current_location_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = LunaOrange.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, LunaOrange.copy(alpha = 0.65f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                if (isPinningGps) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(15.dp),
                                                        color = LunaOrangeLight,
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Filled.MyLocation,
                                                        contentDescription = null,
                                                        tint = LunaOrangeLight,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (isPinningGps) "PINNING…" else "PIN MY GPS",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = LunaOrangeLight,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { showMapPicker = true }
                                                .testTag("open_map_picker_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = LunaCard,
                                            border = BorderStroke(1.dp, LunaEmerald.copy(alpha = 0.55f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Map,
                                                    contentDescription = null,
                                                    tint = LunaEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (uiState.pinnedLatitude != null) "CHANGE ON MAP" else "PICK ON MAP",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = LunaEmerald,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    // Pinned Coordinate Badge
                                    if (uiState.pinnedLatitude != null && uiState.pinnedLongitude != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = LunaGreen.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, LunaEmerald.copy(alpha = 0.45f))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = null,
                                                    tint = LunaEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = String.format(
                                                        Locale.US,
                                                        "Pinned: %.5f, %.5f (tap Pick/Change to adjust)",
                                                        uiState.pinnedLatitude,
                                                        uiState.pinnedLongitude
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = LunaEmerald,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }

                                    LunaOutlinedField(
                                        value = uiState.deliveryAddress,
                                        onValueChange = onDeliveryAddressChange,
                                        placeholder = "Manual Address / House No. & Landmark *",
                                        singleLine = false,
                                        minLines = 2,
                                        testTag = "delivery_address_input"
                                    )
                                    LunaOutlinedField(
                                        value = uiState.deliveryNotes,
                                        onValueChange = onDeliveryNotesChange,
                                        placeholder = "Rider Notes (e.g. Gate color, call upon arrival)",
                                        testTag = "delivery_notes_input"
                                    )
                                }
                            }
                        }
                    }

                    // Payment Method (Cash, GCash/QRPh, Credit/Debit Card - Tap on Terminal)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "PAYMENT METHOD",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = LunaTextSecondary
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentMethod.entries.forEach { method ->
                                val active = uiState.paymentMethod == method
                                val subLabel = when (method) {
                                    PaymentMethod.CASH -> uiState.orderMode.cashPaymentLabel()
                                    PaymentMethod.GCASH_QRPH -> "Instant QR / E-Wallet"
                                    PaymentMethod.CREDIT_DEBIT_CARD -> "Tap on terminal • No card details needed"
                                }
                                val methodIcon = when (method) {
                                    PaymentMethod.CASH -> Icons.Rounded.Payments
                                    PaymentMethod.GCASH_QRPH -> Icons.Rounded.QrCode2
                                    PaymentMethod.CREDIT_DEBIT_CARD -> Icons.Rounded.Contactless
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onPaymentMethodChange(method) }
                                        .testTag("payment_${method.name.lowercase()}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) LunaOrange.copy(alpha = 0.14f) else LunaSurfaceDark,
                                    border = BorderStroke(
                                        if (active) 1.5.dp else 1.dp,
                                        if (active) LunaOrange else LunaBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (active) LunaOrange.copy(alpha = 0.22f) else LunaCardElevated
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = methodIcon,
                                                contentDescription = null,
                                                tint = if (active) LunaOrangeLight else LunaTextSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = method.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (active) LunaOrangeLight else Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) LunaTextPrimary else LunaTextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(if (active) LunaOrange else Color.Transparent)
                                                .border(
                                                    width = 1.5.dp,
                                                    color = if (active) LunaOrange else LunaBorder,
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (active) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                }
            }

            // Checkout Footer
            if (uiState.cart.isNotEmpty()) {
                HorizontalDivider(color = LunaBorder)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LunaSurfaceDark)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal", style = MaterialTheme.typography.bodyMedium, color = LunaTextSecondary)
                        Text("₱${uiState.subtotal}", style = MaterialTheme.typography.bodyMedium, color = LunaTextPrimary)
                    }
                    if (uiState.takeawayBoxFee > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Takeaway Box (${uiState.takeawayBoxCount} × ₱${MenuCatalog.TAKEAWAY_BOX_FEE_PER_ITEM})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LunaGoldLight,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "₱${uiState.takeawayBoxFee}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LunaGoldLight,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    if (uiState.orderMode == OrderMode.DELIVERY) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Delivery Fee", style = MaterialTheme.typography.bodyMedium, color = LunaTextSecondary)
                            Text(
                                text = "Confirmed in FB Messenger",
                                style = MaterialTheme.typography.labelMedium,
                                color = LunaGoldLight,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    HorizontalDivider(color = LunaBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (uiState.orderMode == OrderMode.DELIVERY) "ITEMS TOTAL" else "TOTAL",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            if (uiState.orderMode == OrderMode.DELIVERY) {
                                Text(
                                    text = "Catarman (Tangaro–Compol only) • Fee TBD in Messenger",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LunaTextSecondary
                                )
                            }
                        }
                        Text(
                            text = "₱${uiState.grandTotal}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = LunaGoldLight
                        )
                    }
                    // Always-visible Validation Error Banner above Messenger CTA
                    if (!uiState.checkoutValidationError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LunaRed.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, LunaRed.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("checkout_validation_error_banner")
                        ) {
                            Text(
                                text = uiState.checkoutValidationError,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = LunaRedSoft,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onSubmitOrder,
                        enabled = !uiState.isSubmittingOrder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("send_order_messenger_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LunaMessenger,
                            contentColor = Color.White
                        )
                    ) {
                        if (uiState.isSubmittingOrder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_send_messenger).uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                            fmt.timeZone = TimeZone.getTimeZone("UTC")
                            onDineDateChange(fmt.format(Date(millis)))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = LunaOrangeLight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = LunaTextSecondary)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDineTimePicker) {
        TimePickerModalDialog(
            initialTime = uiState.dineTime,
            onDismiss = { showDineTimePicker = false },
            onConfirm = { newTime ->
                onDineTimeChange(newTime)
                showDineTimePicker = false
            }
        )
    }

    if (showPickupTimePicker) {
        TimePickerModalDialog(
            initialTime = uiState.pickupTime,
            onDismiss = { showPickupTimePicker = false },
            onConfirm = { newTime ->
                onPickupTimeChange(newTime)
                showPickupTimePicker = false
            }
        )
    }

    if (showMapPicker) {
        DeliveryMapPickerDialog(
            initialLat = uiState.pinnedLatitude,
            initialLng = uiState.pinnedLongitude,
            initialAddress = uiState.deliveryAddress,
            onDismiss = { showMapPicker = false },
            onConfirmLocation = { lat, lng, addr ->
                onPinDeliveryLocation(lat, lng, addr)
                showMapPicker = false
                onShowToast("Delivery pin updated!")
            }
        )
    }
}

@Composable
private fun LunaOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = LunaTextSecondary.copy(alpha = 0.65f)
            )
        },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = LunaOrange,
            unfocusedBorderColor = LunaBorder,
            focusedContainerColor = LunaCard,
            unfocusedContainerColor = LunaCard,
            focusedTextColor = LunaTextPrimary,
            unfocusedTextColor = LunaTextPrimary
        )
    )
}

@Composable
private fun PickerChipBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = LunaTextSecondary
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick)
                .testTag(testTag),
            shape = RoundedCornerShape(12.dp),
            color = LunaCard,
            border = BorderStroke(1.dp, LunaBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LunaOrangeLight,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerModalDialog(
    initialTime: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val parts = initialTime.split(":")
    val initHour = parts.getOrNull(0)?.toIntOrNull() ?: 18
    val initMinute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val state = rememberTimePickerState(
        initialHour = initHour,
        initialMinute = initMinute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LunaCard,
        title = { Text("Select Time", color = Color.White) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(
                onClick = {
                    val formatted = String.format(Locale.US, "%02d:%02d", state.hour, state.minute)
                    onConfirm(formatted)
                }
            ) {
                Text("OK", color = LunaOrangeLight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LunaTextSecondary)
            }
        }
    )
}
