package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.rounded.Contactless
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.LoyaltyCardRecord
import com.example.data.PaymentMethod
import com.example.data.SeatingArea
import com.example.data.StampeeLiveCard
import com.example.data.UserProfile
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaGold
import com.example.ui.theme.LunaGoldLight
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaRed
import com.example.ui.theme.LunaRedSoft
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    isSignedIn: Boolean,
    displayName: String,
    email: String,
    profile: UserProfile?,
    loyaltyCards: List<LoyaltyCardRecord>,
    liveCard: StampeeLiveCard?,
    ordersCount: Int,
    lifetimeSpend: Long,
    isSaving: Boolean,
    onSaveProfileDetails: (
        name: String,
        phone: String,
        email: String,
        birthday: String,
        defaultDeliveryAddress: String,
        deliveryNotes: String,
        preferredSeatingArea: SeatingArea,
        preferredPaymentMethod: PaymentMethod
    ) -> Unit,
    onOpenRewards: () -> Unit,
    onSignInSuccess: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nameInput by remember(profile?.name, displayName) {
        mutableStateOf(profile?.name?.ifBlank { displayName } ?: displayName)
    }
    var phoneInput by remember(profile?.phone, profile?.loyaltyPhone) {
        mutableStateOf(profile?.phone?.ifBlank { profile.loyaltyPhone }.orEmpty())
    }
    var emailInput by remember(profile?.email, profile?.loyaltyEmail, email) {
        mutableStateOf(profile?.email?.ifBlank { profile.loyaltyEmail }?.ifBlank { email } ?: email)
    }
    var birthdayInput by remember(profile?.birthday) {
        mutableStateOf(profile?.birthday.orEmpty())
    }
    var addressInput by remember(profile?.defaultDeliveryAddress) {
        mutableStateOf(profile?.defaultDeliveryAddress.orEmpty())
    }
    var notesInput by remember(profile?.deliveryNotes) {
        mutableStateOf(profile?.deliveryNotes.orEmpty())
    }
    var selectedSeating by remember(profile?.preferredSeatingArea) {
        mutableStateOf(profile?.resolvedSeatingArea() ?: SeatingArea.INDOOR)
    }
    var selectedPayment by remember(profile?.preferredPaymentMethod) {
        mutableStateOf(profile?.resolvedPaymentMethod() ?: PaymentMethod.CASH)
    }
    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }

    val initial = nameInput.trim().firstOrNull()?.uppercase() ?: if (isSignedIn) "L" else "G"
    val linkedMemberId = profile?.takeIf { it.loyaltyMemberId.isNotBlank() }?.loyaltyMemberId
    val liveStamps = liveCard?.stamps ?: profile?.loyaltyStamps?.toInt() ?: 0
    val liveMaxStamps = liveCard?.totalStamps ?: profile?.loyaltyMaxStamps?.toInt()?.coerceAtLeast(1) ?: 8
    val completedCardsTotal = maxOf(
        profile?.completedCardsCount?.toInt() ?: 0,
        loyaltyCards.count { it.status in setOf("completed", "archived", "redeemed") }
    )
    val totalOrdersDisplay = maxOf(profile?.totalOrdersCount?.toInt() ?: 0, ordersCount)
    val totalSpendDisplay = maxOf(profile?.lifetimeSpend ?: 0L, lifetimeSpend)
    val tierLabel = profile?.loyaltyTierLabel ?: "EMBER MEMBER"

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LunaOrange,
        unfocusedBorderColor = LunaBorder,
        focusedContainerColor = LunaSurfaceDark,
        unfocusedContainerColor = LunaSurfaceDark,
        focusedTextColor = LunaTextPrimary,
        unfocusedTextColor = LunaTextPrimary
    )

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
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isSignedIn) "CLOUD DATABASE PROFILE" else "CUSTOMER PROFILE",
                        style = MaterialTheme.typography.labelSmall,
                        color = LunaOrangeLight
                    )
                    Text(
                        text = if (isSignedIn) "Customer & Loyalty Record" else "Customer & Loyalty Info",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_profile_sheet_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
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

            HorizontalDivider(color = LunaBorder)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Customer Identity & Database Sync Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LunaSurfaceDark,
                    border = BorderStroke(1.dp, LunaBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(LunaOrange.copy(alpha = 0.2f))
                                    .border(1.5.dp, LunaOrange, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = LunaOrangeLight,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = nameInput.ifBlank { if (isSignedIn) "LaLuna Member" else "Guest Customer" },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = LunaGold.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = tierLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = LunaGoldLight,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = emailInput.ifBlank { "No email saved yet" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LunaTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = phoneInput.ifBlank { "No mobile linked yet" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LunaEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSignedIn) LunaEmerald.copy(alpha = 0.12f) else LunaCardElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isSignedIn) LunaEmerald.copy(alpha = 0.35f) else LunaBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSignedIn) Icons.Filled.CloudDone else Icons.Filled.Smartphone,
                                    contentDescription = null,
                                    tint = if (isSignedIn) LunaEmerald else LunaGoldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isSignedIn) {
                                        "Synced to Cloud Firestore Database (Profile, Loyalty & Orders)"
                                    } else {
                                        "Saved locally on device • Sign in with Google for Cloud Sync"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSignedIn) LunaEmerald else LunaTextSecondary
                                )
                            }
                        }
                    }
                }

                // Loyalty Program & Order Database Metrics Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = LunaSurfaceDark,
                    border = BorderStroke(
                        1.dp,
                        if (linkedMemberId != null) LunaEmerald.copy(alpha = 0.45f) else LunaGold.copy(alpha = 0.4f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "LALUNA × STAMPEE LOYALTY DATABASE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LunaTextSecondary
                                )
                                Text(
                                    text = if (linkedMemberId != null) {
                                        "Member $linkedMemberId • ${profile?.loyaltyStatus?.uppercase() ?: "ACTIVE"}"
                                    } else {
                                        "Not enrolled yet — enroll in Rewards tab"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (linkedMemberId != null) LunaEmerald else LunaGoldLight
                                )
                            }
                            Text(
                                text = "$liveStamps/$liveMaxStamps",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = LunaOrangeLight
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProfileStatTile(
                                label = "STAMPS",
                                value = "$liveStamps/$liveMaxStamps",
                                accent = LunaOrangeLight,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatTile(
                                label = "CARDS DONE",
                                value = "$completedCardsTotal",
                                accent = LunaGoldLight,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatTile(
                                label = "ORDERS",
                                value = "$totalOrdersDisplay",
                                accent = LunaEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatTile(
                                label = "SPEND",
                                value = "₱$totalSpendDisplay",
                                accent = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (loyaltyCards.isNotEmpty()) {
                            HorizontalDivider(color = LunaBorder)
                            Text(
                                text = "SAVED LOYALTY CARDS (${loyaltyCards.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaTextSecondary
                            )
                            loyaltyCards.take(3).forEach { card ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${card.memberId.ifBlank { "LL" }} • ${card.cardUniqueId.take(12)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LunaTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${card.stampsEarned}/${card.maxStamps} • ${card.status.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when (card.status) {
                                            "active" -> LunaEmerald
                                            "completed" -> LunaGoldLight
                                            else -> LunaTextSecondary
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "CUSTOMER DETAILS (AUTO-FILLS CHECKOUT & LOYALTY)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = LunaTextSecondary
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 80) nameInput = it },
                    label = { Text("Full Name *") },
                    placeholder = { Text("Juan Dela Cruz", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { if (it.length <= 30) phoneInput = it },
                    label = { Text("Mobile Number *") },
                    placeholder = { Text("0917 123 4567", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_phone_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { if (it.length <= 120) emailInput = it },
                    label = { Text("Email Address (Loyalty Receipts)") },
                    placeholder = { Text("juan@example.com", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_email_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = birthdayInput,
                    onValueChange = { if (it.length <= 20) birthdayInput = it },
                    label = { Text("Birthday (Optional, e.g. 1996-05-14)") },
                    placeholder = { Text("YYYY-MM-DD", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_birthday_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = addressInput,
                    onValueChange = { if (it.length <= 300) addressInput = it },
                    label = { Text("Default Delivery Address (Catarman)") },
                    placeholder = { Text("Brgy. Tangaro–Compol, Landmark...", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_address_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { if (it.length <= 200) notesInput = it },
                    label = { Text("Default Rider / Order Notes") },
                    placeholder = { Text("Near blue gate, call on arrival...", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_notes_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors
                )

                // Preferred Seating Area (aligned 2-button row)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PREFERRED SEATING AREA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaTextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SeatingArea.entries.forEach { area ->
                            val isSelected = selectedSeating == area
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedSeating = area }
                                    .testTag("profile_seating_${area.name.lowercase()}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) LunaOrange.copy(alpha = 0.16f) else LunaSurfaceDark,
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) LunaOrange else LunaBorder
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                    Text(
                                        text = area.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelected) LunaOrangeLight else LunaTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                // Preferred Payment Method (aligned equal full-width cards matching checkout)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PREFERRED PAYMENT METHOD",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaTextSecondary
                    )
                    PaymentMethod.entries.forEach { method ->
                        val isSelected = selectedPayment == method
                        val subtitle = when (method) {
                            PaymentMethod.CASH -> "Cash on delivery, counter, or table"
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
                                .heightIn(min = 64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedPayment = method }
                                .testTag("profile_payment_${method.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) LunaOrange.copy(alpha = 0.14f) else LunaSurfaceDark,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) LunaOrange else LunaBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(
                                            if (isSelected) LunaOrange.copy(alpha = 0.22f) else LunaCardElevated
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = methodIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) LunaOrangeLight else LunaTextSecondary,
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
                                        color = if (isSelected) LunaOrangeLight else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) LunaTextPrimary else LunaTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) LunaOrange else Color.Transparent)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isSelected) LunaOrange else LunaBorder,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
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

                Button(
                    onClick = {
                        onSaveProfileDetails(
                            nameInput,
                            phoneInput,
                            emailInput,
                            birthdayInput,
                            addressInput,
                            notesInput,
                            selectedSeating,
                            selectedPayment
                        )
                    },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_profile_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunaOrange,
                        contentColor = Color.White
                    )
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Save Customer & Loyalty Details", style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenRewards()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_open_loyalty_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, LunaOrange.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LunaOrange.copy(alpha = 0.12f),
                        contentColor = LunaOrangeLight
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open My LaLuna Loyalty Card", style = MaterialTheme.typography.labelLarge)
                }

                HorizontalDivider(color = LunaBorder)

                if (!isSignedIn) {
                    Text(
                        text = buildAnnotatedString {
                            append("Sign in with ")
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                append("GOOGLE")
                            }
                            append(" to back up your ")
                            withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                                append("CUSTOMER DATABASE, LOYALTY CARDS")
                            }
                            append(" and ")
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                append("ORDER HISTORY")
                            }
                            append(" in Cloud Firestore across devices.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextSecondary
                    )

                    if (!signInError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LunaRed.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, LunaRed.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = signInError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = LunaRedSoft,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            signInError = null
                            isSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onSignInSuccess()
                                },
                                onAuthError = { msg ->
                                    isSigningIn = false
                                    signInError = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isSigningIn = false
                                }
                            )
                        },
                        enabled = !isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("profile_google_sign_in_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF18181C)
                        )
                    ) {
                        if (isSigningIn) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = LunaOrange,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Login,
                                contentDescription = null,
                                tint = LunaOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_sign_in_google),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LunaCardElevated,
                            contentColor = LunaTextSecondary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_sign_out), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = LunaCard,
        border = BorderStroke(1.dp, LunaBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LunaTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
