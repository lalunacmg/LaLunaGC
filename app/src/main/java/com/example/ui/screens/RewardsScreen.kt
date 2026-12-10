package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MenuCatalog
import com.example.data.StampeeLiveCard
import com.example.data.StampeeService
import com.example.data.UserProfile
import com.example.ui.components.LaLunaVisualLoyaltyCard
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaGoldLight
import com.example.ui.theme.LunaGreen
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary

@Composable
fun RewardsScreen(
    profile: UserProfile?,
    liveCard: StampeeLiveCard?,
    isLoadingLiveCard: Boolean,
    isCloudSynced: Boolean,
    isSavingLoyalty: Boolean,
    syncError: String?,
    defaultName: String,
    defaultPhone: String,
    defaultEmail: String,
    completedCardsCount: Int = 0,
    reEnrollNotice: String? = null,
    lastCompletedCardUrl: String? = null,
    lastCompletedCardId: String? = null,
    onOpenAccount: () -> Unit,
    onSignUpWithStampee: (name: String, phone: String, email: String) -> Unit,
    onReEnrollLoyaltyCard: (name: String, phone: String, email: String, previousCardUrl: String, previousCard: StampeeLiveCard?, onFinished: () -> Unit) -> Unit,
    onRestorePreviousCard: (cardUrl: String) -> Unit,
    onMessageStaffForNewCard: (completedCardId: String, memberName: String, memberPhone: String) -> Unit,
    onRefreshLiveCard: (String) -> Unit,
    onSaveLoyaltyCard: (name: String, phone: String, cardUrl: String, onSaved: () -> Unit) -> Unit,
    onPinObservedCardUrl: (cardUrl: String, observedPhone: String, observedName: String) -> Unit,
    onResetToSignup: () -> Unit,
    hasFloatingCart: Boolean
) {
    val hasValidSavedUrl = profile?.loyaltyCardUrl?.let { MenuCatalog.isValidCustomerCardUrl(it) } == true
    val hasActiveCard = profile != null && profile.loyaltyActive && hasValidSavedUrl
    var isEditing by remember { mutableStateOf(false) }

    var nameInput by remember(profile?.loyaltyName, profile?.name) {
        mutableStateOf(profile?.loyaltyName?.ifBlank { profile.name } ?: "")
    }
    var phoneInput by remember(profile?.loyaltyPhone, profile?.phone) {
        mutableStateOf(
            profile?.loyaltyPhone?.ifBlank { profile.phone }?.takeUnless { it == "Pending" } ?: ""
        )
    }
    var cardUrlInput by remember(profile?.loyaltyCardUrl) {
        mutableStateOf(
            profile?.loyaltyCardUrl?.takeIf { MenuCatalog.isValidCustomerCardUrl(it) }.orEmpty()
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = if (hasFloatingCart) 104.dp else 28.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "LALUNA × STAMPEE DIGITAL CARD",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = LunaOrangeLight
                )
                Text(
                    text = buildAnnotatedString {
                        append("My ")
                        withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                            append("Stampee")
                        }
                        append(" Card")
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            if (isEditing && hasActiveCard) {
                TextButton(onClick = { isEditing = false }) {
                    Text("Cancel", fontWeight = FontWeight.Bold, color = LunaTextSecondary)
                }
            }
        }

        // Direct In-App Customer Loyalty Card & Stampee API Sync
        LaLunaVisualLoyaltyCard(
            profile = profile,
            liveCard = liveCard,
            isLoadingLiveCard = isLoadingLiveCard,
            isSavingLoyalty = isSavingLoyalty,
            syncError = syncError,
            defaultName = defaultName,
            defaultPhone = defaultPhone,
            defaultEmail = defaultEmail,
            isCloudSynced = isCloudSynced,
            completedCardsCount = completedCardsCount,
            reEnrollNotice = reEnrollNotice,
            lastCompletedCardUrl = lastCompletedCardUrl,
            lastCompletedCardId = lastCompletedCardId,
            onSignUpWithStampee = onSignUpWithStampee,
            onReEnrollLoyaltyCard = onReEnrollLoyaltyCard,
            onRestorePreviousCard = onRestorePreviousCard,
            onMessageStaffForNewCard = onMessageStaffForNewCard,
            onRefreshLiveCard = onRefreshLiveCard,
            onPinObservedCardUrl = onPinObservedCardUrl,
            onResetToSignup = onResetToSignup,
            onEditDetails = { isEditing = !isEditing }
        )

        // Optional Cloud Sync Prompt for Guest Mode
        if (!isCloudSynced) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenAccount)
                    .testTag("rewards_cloud_sync_prompt"),
                shape = RoundedCornerShape(16.dp),
                color = LunaCard,
                border = BorderStroke(1.dp, LunaOrange.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(LunaOrange.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = LunaOrangeLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = buildAnnotatedString {
                                append("Sign in with ")
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                    append("GOOGLE")
                                }
                                append(" to ")
                                withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                                    append("SYNC YOUR CARD")
                                }
                                append(" across devices.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = LunaTextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SIGN IN",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaOrangeLight
                    )
                }
            }
        }

        // Staff-Only Stamping Rules Mini-Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RewardRuleTile(
                icon = Icons.Filled.Lock,
                title = "STAFF ONLY",
                subtitle = "Verified Stamps",
                accent = LunaOrangeLight,
                modifier = Modifier.weight(1f)
            )
            RewardRuleTile(
                icon = Icons.Filled.CardGiftcard,
                title = "7 STAMPS",
                subtitle = "8th Drink FREE",
                accent = LunaGoldLight,
                modifier = Modifier.weight(1f)
            )
            RewardRuleTile(
                icon = Icons.Filled.Verified,
                title = "IN-APP",
                subtitle = "Direct Signup",
                accent = LunaEmerald,
                modifier = Modifier.weight(1f)
            )
        }

        if (hasActiveCard || isEditing) {
            HorizontalDivider(color = LunaBorder)
        }

        // Linked Member Summary OR Manual Link / Edit Card Form
        if (hasActiveCard && !isEditing && profile != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LINKED ACCOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaEmerald
                    )
                    Text(
                        text = "Member Card Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                TextButton(
                    onClick = { isEditing = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("edit_loyalty_details_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = LunaOrangeLight,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_edit_details),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaOrangeLight
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = LunaCard,
                border = BorderStroke(1.dp, LunaBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = profile.loyaltyName.ifBlank { profile.name },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = profile.loyaltyPhone.ifBlank { profile.phone }
                                    .takeUnless { it == "Pending" } ?: "Mobile not set",
                                style = MaterialTheme.typography.bodySmall,
                                color = LunaTextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LunaGreen.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, LunaGreen.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = profile.loyaltyMemberId,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = LunaEmerald,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (hasValidSavedUrl) {
                        Text(
                            text = "Card URL: ${profile.loyaltyCardUrl}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = LunaTextSecondary
                        )
                    }
                }
            }

            Text(
                text = buildAnnotatedString {
                    append("Your Member ID ")
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                        append("(${profile.loyaltyMemberId})")
                    }
                    append(" is attached to Messenger orders so ")
                    withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                        append("Cafe staff can stamp your card")
                    }
                    append(" on Stampee.")
                },
                style = MaterialTheme.typography.bodySmall,
                color = LunaTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (isEditing) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "MEMBER DETAILS",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = LunaOrangeLight
                )
                Text(
                    text = "Save Card & Contact Info",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = LunaGreen.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, LunaGreen.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        tint = LunaEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = buildAnnotatedString {
                            append("Sign up right inside the card frame above. Once issued, your ")
                            withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                                append("personal Stampee card")
                            }
                            append(" saves automatically here. You can also update your contact details below:")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextPrimary
                    )
                }
            }

            OutlinedTextField(
                value = nameInput,
                onValueChange = { if (it.length <= 80) nameInput = it },
                label = { Text("Full Name *", fontWeight = FontWeight.SemiBold) },
                placeholder = { Text("Juan Dela Cruz", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("loyalty_name_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LunaOrange,
                    unfocusedBorderColor = LunaBorder,
                    focusedContainerColor = LunaCard,
                    unfocusedContainerColor = LunaCard,
                    focusedTextColor = LunaTextPrimary,
                    unfocusedTextColor = LunaTextPrimary
                )
            )

            OutlinedTextField(
                value = phoneInput,
                onValueChange = { if (it.length <= 30) phoneInput = it },
                label = { Text("Registered Mobile Number * (Required)", fontWeight = FontWeight.SemiBold) },
                placeholder = { Text("0917 123 4567", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                singleLine = true,
                isError = phoneInput.isNotEmpty() && !StampeeService.isValidPhoneNumber(phoneInput),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("loyalty_phone_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LunaOrange,
                    unfocusedBorderColor = LunaBorder,
                    focusedContainerColor = LunaCard,
                    unfocusedContainerColor = LunaCard,
                    focusedTextColor = LunaTextPrimary,
                    unfocusedTextColor = LunaTextPrimary
                )
            )

            OutlinedTextField(
                value = cardUrlInput,
                onValueChange = { if (it.length <= 300) cardUrlInput = it },
                label = { Text("Personal Stampee Card URL (Auto-synced if blank)", fontWeight = FontWeight.SemiBold) },
                placeholder = { Text("https://stampee.co/la-luna-grill-cafe/…", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("loyalty_url_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LunaOrange,
                    unfocusedBorderColor = LunaBorder,
                    focusedContainerColor = LunaCard,
                    unfocusedContainerColor = LunaCard,
                    focusedTextColor = LunaTextPrimary,
                    unfocusedTextColor = LunaTextPrimary
                )
            )

            Button(
                onClick = {
                    val cleanUrl = cardUrlInput.trim()
                        .takeIf { MenuCatalog.isValidCustomerCardUrl(it) }
                        .orEmpty()
                    onSaveLoyaltyCard(nameInput, phoneInput, cleanUrl) {
                        isEditing = false
                    }
                },
                enabled = !isSavingLoyalty,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_loyalty_card_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LunaOrange,
                    contentColor = Color.White
                )
            ) {
                if (isSavingLoyalty) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SAVE & SYNC STAMPEE CARD ★",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun RewardRuleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = LunaCard,
        border = BorderStroke(1.dp, LunaBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = LunaTextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
