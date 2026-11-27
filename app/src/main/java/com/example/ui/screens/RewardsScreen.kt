package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalCafe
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.MenuCatalog
import com.example.data.UserProfile
import com.example.ui.components.LaLunaVisualLoyaltyCard
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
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
    isCloudSynced: Boolean,
    isSavingLoyalty: Boolean,
    isUpdatingPoints: Boolean,
    onCollectStamp: () -> Unit,
    onRedeemFreeDrink: () -> Unit,
    onOpenAccount: () -> Unit,
    onSaveLoyaltyCard: (name: String, phone: String, cardUrl: String, onSaved: () -> Unit) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    hasFloatingCart: Boolean
) {
    val hasActiveCard = profile != null && profile.loyaltyActive && profile.loyaltyMemberId.isNotBlank()
    var isEditing by remember { mutableStateOf(false) }
    var signupTabIndex by remember { mutableIntStateOf(0) } // 0 = Sign Up WebView, 1 = Save to Dashboard

    var nameInput by remember(profile?.loyaltyName, profile?.name) {
        mutableStateOf(profile?.loyaltyName?.ifBlank { profile.name } ?: "")
    }
    var phoneInput by remember(profile?.loyaltyPhone, profile?.phone) {
        mutableStateOf(profile?.loyaltyPhone?.ifBlank { profile.phone } ?: "")
    }
    var cardUrlInput by remember(profile?.loyaltyCardUrl) {
        mutableStateOf(profile?.loyaltyCardUrl.orEmpty())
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
                    text = "LALUNA × STAMPEE LOYALTY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = LunaOrangeLight
                )
                Text(
                    text = buildAnnotatedString {
                        append("My ")
                        withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                            append("Rewards")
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

        // Visual Loyalty Card with Firestore-backed Free Drink Progress
        LaLunaVisualLoyaltyCard(
            profile = profile,
            isCloudSynced = isCloudSynced,
            isUpdatingPoints = isUpdatingPoints,
            compactDashboard = false,
            onCollectStamp = onCollectStamp,
            onRedeemFreeDrink = onRedeemFreeDrink,
            onEditDetails = {
                signupTabIndex = 1
                isEditing = true
            }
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
                                    append("CLOUD-SYNC")
                                }
                                append(" your loyalty points across devices.")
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

        // How Points Work Mini-Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RewardRuleTile(
                icon = Icons.Filled.LocalCafe,
                title = "+1 PT",
                subtitle = "Per Drink",
                accent = LunaOrangeLight,
                modifier = Modifier.weight(1f)
            )
            RewardRuleTile(
                icon = Icons.Filled.CardGiftcard,
                title = "10 PTS",
                subtitle = "FREE Drink",
                accent = LunaGoldLight,
                modifier = Modifier.weight(1f)
            )
            RewardRuleTile(
                icon = Icons.Filled.Verified,
                title = "AUTO-LINK",
                subtitle = "On Orders",
                accent = LunaEmerald,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(color = LunaBorder)

        // Stampee Program Integration Section
        if (hasActiveCard && !isEditing && profile != null) {
            val activeUrl = profile.loyaltyCardUrl.ifBlank { MenuCatalog.STAMPEE_PUBLIC_SIGNUP_URL }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STAMPEE DIGITAL PASS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaEmerald
                    )
                    Text(
                        text = "Linked Member Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                TextButton(
                    onClick = {
                        signupTabIndex = 1
                        isEditing = true
                    },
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
                            text = profile.loyaltyPhone.ifBlank { profile.phone },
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
            }

            // Live Stampee Stamp Card WebView
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Stampee Stamp Card",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = LunaTextPrimary
                )
                TextButton(
                    onClick = { onOpenExternalUrl(activeUrl) },
                    modifier = Modifier.testTag("open_stampee_external_button")
                ) {
                    Text(
                        text = "Open in Browser",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = LunaOrangeLight
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        tint = LunaOrangeLight,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            StampeeEmbeddedWebView(
                url = activeUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
            )

            Text(
                text = buildAnnotatedString {
                    append("Your Member ID ")
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                        append("(${profile.loyaltyMemberId})")
                    }
                    append(" is ")
                    withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                        append("AUTOMATICALLY ATTACHED")
                    }
                    append(" to every Messenger order for double-synced stamping.")
                },
                style = MaterialTheme.typography.bodySmall,
                color = LunaTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            // Link Official Stampee Card Header
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "STAMPEE PARTNER INTEGRATION",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = LunaOrangeLight
                )
                Text(
                    text = "Link Your Stampee Digital Pass",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            // 2-Step Sign Up & Link to Dashboard Flow
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LunaSurfaceDark)
                    .border(1.dp, LunaBorder, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isJoin = signupTabIndex == 0
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { signupTabIndex = 0 }
                        .testTag("rewards_tab_signup"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isJoin) LunaOrange else Color.Transparent
                ) {
                    Text(
                        text = "1. SIGN UP",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isJoin) Color.White else LunaTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 11.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { signupTabIndex = 1 }
                        .testTag("rewards_tab_save"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (!isJoin) LunaOrange else Color.Transparent
                ) {
                    Text(
                        text = "2. LINK CARD",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (!isJoin) Color.White else LunaTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 11.dp)
                    )
                }
            }

            if (signupTabIndex == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildAnnotatedString {
                            append("Register below to get your official ")
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                append("LaLuna × Stampee")
                            }
                            append(" pass:")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onOpenExternalUrl(MenuCatalog.STAMPEE_PUBLIC_SIGNUP_URL) }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open in Browser",
                            tint = LunaOrangeLight,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                StampeeEmbeddedWebView(
                    url = MenuCatalog.STAMPEE_PUBLIC_SIGNUP_URL,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp)
                )

                Button(
                    onClick = { signupTabIndex = 1 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("rewards_done_signup_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunaOrange,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "DONE SIGNING UP? LINK TO MY CARD",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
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
                                append("Save your registered details below to ")
                                withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                                    append("AUTO-LINK")
                                }
                                append(" your Stampee Member ID with your ")
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                    append("Visual Loyalty Card")
                                }
                                append(" and all future orders!")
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
                    label = { Text("Registered Mobile Number *", fontWeight = FontWeight.SemiBold) },
                    placeholder = { Text("0917 123 4567", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    singleLine = true,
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
                    label = { Text("Personal Stampee Card Link (Optional)", fontWeight = FontWeight.SemiBold) },
                    placeholder = { Text("https://stampee.co/…", color = LunaTextSecondary.copy(alpha = 0.5f)) },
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
                        onSaveLoyaltyCard(nameInput, phoneInput, cardUrlInput) {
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
                            text = "PIN LOYALTY CARD TO DASHBOARD",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun StampeeEmbeddedWebView(
    url: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, LunaBorder)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadWithOverviewMode = true
                    settings.useWideViewPort = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean = false
                    }
                    loadUrl(url)
                }
            },
            update = { webView ->
                if (webView.url != url && url.startsWith("https://")) {
                    webView.loadUrl(url)
                }
            }
        )
    }
}
