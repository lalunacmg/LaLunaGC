package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Login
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.MenuCatalog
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
    isSaving: Boolean,
    onSaveContact: (name: String, phone: String) -> Unit,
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
    var phoneInput by remember(profile?.phone) {
        mutableStateOf(profile?.phone.orEmpty())
    }
    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }

    val initial = nameInput.trim().firstOrNull()?.uppercase() ?: if (isSignedIn) "L" else "G"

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
                        text = if (isSignedIn) "LALUNA ACCOUNT" else "GUEST ACCESS",
                        style = MaterialTheme.typography.labelSmall,
                        color = LunaOrangeLight
                    )
                    Text(
                        text = if (isSignedIn) "My Account" else "Guest Profile",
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
                // Profile Summary Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LunaSurfaceDark,
                    border = BorderStroke(1.dp, LunaBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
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
                            Text(
                                text = nameInput.ifBlank { if (isSignedIn) "LaLuna Member" else "Guest Customer" },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isSignedIn && email.isNotBlank()) {
                                    email
                                } else {
                                    "Saved on this device • No sign-in required"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = LunaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile?.phone?.ifBlank { "No mobile linked yet" } ?: "No mobile linked yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = LunaEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Loyalty Points Quick Summary Strip
                val pts = (profile?.loyaltyPoints ?: 0L).toInt()
                val redeemed = (profile?.freeDrinksRedeemed ?: 0L).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = LunaSurfaceDark,
                        border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "LOYALTY POINTS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaTextSecondary
                            )
                            Text(
                                text = "$pts / ${MenuCatalog.POINTS_FOR_FREE_DRINK} PTS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (pts >= MenuCatalog.POINTS_FOR_FREE_DRINK) LunaEmerald else LunaGoldLight
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = LunaSurfaceDark,
                        border = BorderStroke(1.dp, LunaBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "FREE DRINKS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaTextSecondary
                            )
                            Text(
                                text = "$redeemed CLAIMED",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaEmerald
                            )
                        }
                    }
                }

                // Editable Name & Mobile Number (saved locally in Guest mode or to Firestore when signed in)
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 80) nameInput = it },
                    label = { Text("Full Name") },
                    placeholder = { Text("Juan Dela Cruz", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LunaOrange,
                        unfocusedBorderColor = LunaBorder,
                        focusedContainerColor = LunaSurfaceDark,
                        unfocusedContainerColor = LunaSurfaceDark,
                        focusedTextColor = LunaTextPrimary,
                        unfocusedTextColor = LunaTextPrimary
                    )
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { if (it.length <= 30) phoneInput = it },
                    label = { Text("Mobile Number") },
                    placeholder = { Text("0917 123 4567", color = LunaTextSecondary.copy(alpha = 0.5f)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_phone_input"),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LunaOrange,
                        unfocusedBorderColor = LunaBorder,
                        focusedContainerColor = LunaSurfaceDark,
                        unfocusedContainerColor = LunaSurfaceDark,
                        focusedTextColor = LunaTextPrimary,
                        unfocusedTextColor = LunaTextPrimary
                    )
                )

                Button(
                    onClick = { onSaveContact(nameInput, phoneInput) },
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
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
                        Text("Save Contact Details", style = MaterialTheme.typography.labelLarge)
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
                            append("Optional: Sign in with ")
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                append("GOOGLE")
                            }
                            append(" to ")
                            withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                                append("SYNC LOYALTY POINTS")
                            }
                            append(" and ")
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                append("ORDER HISTORY")
                            }
                            append(" in Firestore across devices.")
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
