package com.example

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.LaLunaRepository
import com.example.data.LocalGuestStore
import com.example.data.MenuCatalog
import com.example.data.MenuItem
import com.example.ui.LaLunaViewModel
import com.example.ui.UiState
import com.example.ui.components.CartCheckoutSheet
import com.example.ui.components.FreeDrinkVoucherDialog
import com.example.ui.components.ItemCustomizationSheet
import com.example.ui.components.LaLunaHorizontalLogo
import com.example.ui.components.OrderSuccessDialog
import com.example.ui.components.ProfileSheet
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.theme.LaLunaTheme
import com.example.ui.theme.LunaBg
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaGreen
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AppDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    MENU("menu", R.string.nav_menu, Icons.Filled.RestaurantMenu, Icons.Outlined.RestaurantMenu),
    REWARDS("rewards", R.string.nav_rewards, Icons.Filled.CardGiftcard, Icons.Outlined.CardGiftcard),
    ORDERS("orders", R.string.nav_orders, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            LaLunaTheme {
                AppRoot()
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val sessionKey = currentUser?.uid ?: "guest_session"
    key(sessionKey) {
        LaLunaAppShell(user = currentUser)
    }
}

@Composable
private fun LaLunaAppShell(user: FirebaseUser?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val sessionKey = user?.uid ?: "guest_session"
    val viewModel: LaLunaViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LaLunaViewModel(
                    repository = LaLunaRepository(db),
                    guestStore = LocalGuestStore(app),
                    currentUserId = user?.uid,
                    initialDisplayName = user?.displayName,
                    initialEmail = user?.email
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data

    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.MENU) }
    var activeItemModal by remember { mutableStateOf<MenuItem?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    val menuListState = rememberLazyListState()

    // Navigate back from Rewards/Orders to Menu on system back press
    BackHandler(enabled = currentDestination != AppDestination.MENU) {
        currentDestination = AppDestination.MENU
    }

    // Auto-dismiss interactive toast
    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(2200)
            viewModel.clearToast()
        }
    }

    // Bounce cart button when cart count changes
    var bounceCart by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.totalItemCount) {
        if (uiState.totalItemCount > 0) {
            bounceCart = true
            delay(220)
            bounceCart = false
        }
    }
    val cartScale by animateFloatAsState(
        targetValue = if (bounceCart) 1.18f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cartBounce"
    )

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("LaLuna Order Slip", text))
        viewModel.showToast("Order slip copied!")
    }

    fun openExternalUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.showToast("No browser or Messenger app found.")
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(LunaBg)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = LunaBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                LaLunaTopHeader(
                    compact = maxWidth < 400.dp,
                    firstName = (profile?.name?.ifBlank { user?.displayName } ?: user?.displayName ?: "Guest")
                        .split(" ")
                        .firstOrNull()
                        .orEmpty()
                        .ifBlank { "Guest" },
                    hasActiveLoyalty = profile?.loyaltyActive == true && profile.loyaltyMemberId.isNotBlank(),
                    loyaltyPoints = (profile?.loyaltyPoints ?: 0L).toInt(),
                    cartCount = uiState.totalItemCount,
                    cartScale = cartScale,
                    onLogoClick = {
                        currentDestination = AppDestination.MENU
                        scope.launch { menuListState.animateScrollToItem(0) }
                    },
                    onAccountClick = { showProfileSheet = true },
                    onRewardsClick = { currentDestination = AppDestination.REWARDS },
                    onCartClick = { showCartSheet = true }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = LunaSurfaceDark,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = LunaOrangeLight,
                                    selectedTextColor = LunaOrangeLight,
                                    indicatorColor = LunaOrange.copy(alpha = 0.16f),
                                    unselectedIconColor = LunaTextSecondary,
                                    unselectedTextColor = LunaTextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = LunaSurfaceDark,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = LunaOrangeLight,
                                        selectedTextColor = LunaOrangeLight,
                                        indicatorColor = LunaOrange.copy(alpha = 0.16f),
                                        unselectedIconColor = LunaTextSecondary,
                                        unselectedTextColor = LunaTextSecondary
                                    ),
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 1000.dp)
                                .fillMaxSize()
                        ) {
                            when (currentDestination) {
                                AppDestination.MENU -> {
                                    MenuScreen(
                                        uiState = uiState,
                                        profile = profile,
                                        isCloudSynced = user != null,
                                        listState = menuListState,
                                        onModeChange = viewModel::setOrderMode,
                                        onSearchChange = viewModel::setSearchQuery,
                                        onCategorySelect = viewModel::setSelectedCategory,
                                        onItemClick = { activeItemModal = it },
                                        onQuickAdd = viewModel::quickAddItem,
                                        onOpenRewards = { currentDestination = AppDestination.REWARDS },
                                        onOpenUrl = ::openExternalUrl,
                                        hasFloatingCart = uiState.totalItemCount > 0
                                    )
                                }

                                AppDestination.REWARDS -> {
                                    RewardsScreen(
                                        profile = profile,
                                        isCloudSynced = user != null,
                                        isSavingLoyalty = uiState.isSavingLoyalty,
                                        isUpdatingPoints = uiState.isUpdatingPoints,
                                        onCollectStamp = viewModel::collectCounterStamp,
                                        onRedeemFreeDrink = viewModel::redeemFreeDrink,
                                        onOpenAccount = { showProfileSheet = true },
                                        onSaveLoyaltyCard = viewModel::saveLoyaltyCard,
                                        onOpenExternalUrl = ::openExternalUrl,
                                        hasFloatingCart = uiState.totalItemCount > 0
                                    )
                                }

                                AppDestination.ORDERS -> {
                                    OrdersScreen(
                                        ordersState = ordersState,
                                        isCloudSynced = user != null,
                                        onBrowseMenu = { currentDestination = AppDestination.MENU },
                                        onCopySlip = ::copyToClipboard,
                                        onOpenMessenger = ::openExternalUrl,
                                        onMarkStatus = viewModel::markOrderStatus,
                                        hasFloatingCart = uiState.totalItemCount > 0
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Cart Bar
                AnimatedVisibility(
                    visible = uiState.totalItemCount > 0,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .widthIn(max = 560.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showCartSheet = true }
                            .testTag("floating_cart_bar"),
                        shape = RoundedCornerShape(18.dp),
                        color = LunaOrange,
                        shadowElevation = 10.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = "${uiState.totalItemCount}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.action_review_order),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "₱${uiState.grandTotal}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Interactive Toast Notification Pill
                AnimatedVisibility(
                    visible = uiState.toastMessage != null,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LunaSurfaceDark.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, LunaOrange.copy(alpha = 0.65f)),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(LunaGreen),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = uiState.toastMessage.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    // Item Customization Modal
    activeItemModal?.let { item ->
        ItemCustomizationSheet(
            item = item,
            onDismiss = { activeItemModal = null },
            onConfirmAdd = { unitPrice, qty, details ->
                viewModel.addToCart(item, unitPrice, qty, details)
                activeItemModal = null
            }
        )
    }

    // Cart & Messenger Checkout Sheet
    if (showCartSheet) {
        CartCheckoutSheet(
            uiState = uiState,
            profile = profile,
            onDismiss = { showCartSheet = false },
            onModeChange = viewModel::setOrderMode,
            onUpdateItemQty = viewModel::updateCartItemQty,
            onOpenRewards = { currentDestination = AppDestination.REWARDS },
            onNameChange = viewModel::updateCustomerName,
            onPhoneChange = viewModel::updateCustomerPhone,
            onDineDateChange = viewModel::updateDineDate,
            onDineTimeChange = viewModel::updateDineTime,
            onDinePaxDelta = viewModel::updateDinePax,
            onDineSeatingChange = viewModel::updateDineSeating,
            onPickupTypeChange = viewModel::setPickupScheduleType,
            onPickupTimeChange = viewModel::updatePickupTime,
            onDeliveryAddressChange = viewModel::updateDeliveryAddress,
            onDeliveryNotesChange = viewModel::updateDeliveryNotes,
            onPaymentMethodChange = viewModel::setPaymentMethod,
            onSubmitOrder = {
                viewModel.submitOrder(profile) { receipt ->
                    showCartSheet = false
                    copyToClipboard(receipt.orderSlip)
                    openExternalUrl(receipt.messengerUrl)
                }
            }
        )
    }

    // Order Confirmation Dialog
    uiState.lastReceipt?.let { receipt ->
        OrderSuccessDialog(
            receipt = receipt,
            onCopySlip = { copyToClipboard(receipt.orderSlip) },
            onOpenMessenger = { openExternalUrl(receipt.messengerUrl) },
            onDismiss = viewModel::clearReceipt
        )
    }

    // Free Drink Voucher Dialog (after redeeming 10 loyalty points)
    uiState.redeemedDrinkVoucher?.let { voucherCode ->
        val voucherMsg = buildString {
            append("🎉 LALUNA REWARDS — FREE DRINK VOUCHER 🎉\n")
            append("Voucher Code: $voucherCode\n")
            val mId = profile?.loyaltyMemberId
            if (!mId.isNullOrBlank()) append("Member ID: $mId\n")
            append("Redeeming 10 Loyalty Points for 1 FREE Signature Drink!")
        }
        FreeDrinkVoucherDialog(
            voucherCode = voucherCode,
            memberId = profile?.loyaltyMemberId?.takeIf { it.isNotBlank() },
            onCopyCode = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("LaLuna Free Drink Voucher", voucherCode))
                viewModel.showToast("Voucher $voucherCode copied!")
            },
            onClaimOnMessenger = {
                val url = "${MenuCatalog.MESSENGER_BASE_URL}?text=${Uri.encode(voucherMsg)}"
                openExternalUrl(url)
                viewModel.clearRedeemedVoucher()
            },
            onDismiss = viewModel::clearRedeemedVoucher
        )
    }

    // Account / Guest Profile Sheet
    if (showProfileSheet) {
        ProfileSheet(
            isSignedIn = user != null,
            displayName = user?.displayName ?: profile?.name.orEmpty(),
            email = user?.email.orEmpty(),
            profile = profile,
            isSaving = uiState.isSavingProfile,
            onSaveContact = { name, phone ->
                viewModel.saveProfileContact(name, phone) {
                    showProfileSheet = false
                }
            },
            onOpenRewards = { currentDestination = AppDestination.REWARDS },
            onSignInSuccess = {
                showProfileSheet = false
                viewModel.showToast("Signed in with Google!")
            },
            onSignOut = {
                showProfileSheet = false
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope
                )
            },
            onDismiss = { showProfileSheet = false }
        )
    }
}

@Composable
private fun LaLunaTopHeader(
    compact: Boolean,
    firstName: String,
    hasActiveLoyalty: Boolean,
    loyaltyPoints: Int,
    cartCount: Int,
    cartScale: Float,
    onLogoClick: () -> Unit,
    onAccountClick: () -> Unit,
    onRewardsClick: () -> Unit,
    onCartClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LunaSurfaceDark.copy(alpha = 0.96f))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onLogoClick)
                    .padding(vertical = 2.dp, horizontal = 2.dp)
                    .testTag("header_logo_button"),
                contentAlignment = Alignment.CenterStart
            ) {
                LaLunaHorizontalLogo(compact = compact)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Account Chip
                Surface(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAccountClick)
                        .testTag("header_account_button"),
                    shape = CircleShape,
                    color = LunaCard,
                    border = BorderStroke(1.dp, LunaBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = stringResource(R.string.cd_open_account),
                            tint = LunaOrangeLight,
                            modifier = Modifier.size(16.dp)
                        )
                        if (!compact) {
                            Text(
                                text = firstName.ifBlank { "Account" },
                                style = MaterialTheme.typography.labelMedium,
                                color = LunaTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 68.dp)
                            )
                        }
                    }
                }

                // Rewards Chip with Live Points Indicator
                val freeUnlocked = loyaltyPoints >= MenuCatalog.POINTS_FOR_FREE_DRINK
                Surface(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRewardsClick)
                        .testTag("header_rewards_button"),
                    shape = CircleShape,
                    color = if (freeUnlocked || hasActiveLoyalty) LunaGreen.copy(alpha = 0.18f) else LunaCard,
                    border = BorderStroke(
                        1.dp,
                        if (freeUnlocked || hasActiveLoyalty) LunaGreen.copy(alpha = 0.65f) else LunaOrange.copy(alpha = 0.55f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = stringResource(R.string.cd_open_rewards),
                            tint = if (freeUnlocked || hasActiveLoyalty) LunaEmerald else LunaOrangeLight,
                            modifier = Modifier.size(15.dp)
                        )
                        if (!compact) {
                            Text(
                                text = when {
                                    freeUnlocked -> "FREE!"
                                    loyaltyPoints > 0 -> "$loyaltyPoints/${MenuCatalog.POINTS_FOR_FREE_DRINK} PTS"
                                    hasActiveLoyalty -> "My Card"
                                    else -> "Rewards"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (freeUnlocked || hasActiveLoyalty) LunaEmerald else Color.White
                            )
                        }
                    }
                }

                // Cart Button with Emerald Badge
                Box(
                    modifier = Modifier
                        .scale(cartScale)
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LunaOrange)
                        .clickable(onClick = onCartClick)
                        .testTag("header_cart_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.ShoppingBag,
                        contentDescription = stringResource(R.string.cd_open_cart),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    if (cartCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 3.dp, end = 3.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(LunaGreen),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (cartCount > 99) "99" else "$cartCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = LunaBorder)
    }
}
