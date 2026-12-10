package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CafeOrder
import com.example.data.CartItem
import com.example.data.MenuCatalog
import com.example.data.OrderMode
import com.example.data.OrderStatus
import com.example.ui.UiState
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaGold
import com.example.ui.theme.LunaGreen
import com.example.ui.theme.LunaMessenger
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaRed
import com.example.ui.theme.LunaRedSoft
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextMuted
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun OrdersScreen(
    ordersState: UiState<List<CafeOrder>>,
    cart: List<CartItem>,
    takeawayBoxCount: Int,
    takeawayBoxFee: Int,
    cartGrandTotal: Int,
    isCloudSynced: Boolean,
    staffUpdateCountdowns: Map<String, Int>,
    onBrowseMenu: () -> Unit,
    onUpdateCartItemQty: (Long, Int) -> Unit,
    onRemoveCartItem: (Long) -> Unit,
    onOpenCheckout: () -> Unit,
    onCopySlip: (String) -> Unit,
    onOpenMessenger: (orderSlip: String, messengerUrl: String) -> Unit,
    onSimulateStaffUpdate: (CafeOrder) -> Unit,
    onMarkStatus: (orderId: String, newStatus: String) -> Unit,
    onDeleteOrder: (orderId: String, orderRef: String) -> Unit,
    hasFloatingCart: Boolean
) {
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val activeTrackingCount = orders.count { it.resolvedStatus().isActiveTracking }
    val showEmptyAll = ordersState is UiState.Success && orders.isEmpty() && cart.isEmpty()
    var orderPendingDelete by remember { mutableStateOf<CafeOrder?>(null) }

    when {
        ordersState is UiState.Loading && cart.isEmpty() -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = LunaOrange)
            }
        }

        ordersState is UiState.Error && cart.isEmpty() -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Unable to load your orders",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = ordersState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = LunaRedSoft,
                    textAlign = TextAlign.Center
                )
            }
        }

        showEmptyAll -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = LunaCard,
                    border = BorderStroke(1.dp, LunaBorder)
                ) {
                    Box(
                        modifier = Modifier.size(68.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = LunaOrangeLight,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No Orders Yet",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = buildAnnotatedString {
                        append("Place an order for ")
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append("Dine-in")
                        }
                        append(", ")
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append("Pick-up")
                        }
                        append(", or ")
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append("Delivery")
                        }
                        append(" to save your receipts. ")
                        withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                            append("Cafe staff")
                        }
                        append(" will stamp your ")
                        withStyle(SpanStyle(color = LunaOrangeLight, fontWeight = FontWeight.ExtraBold)) {
                            append("Stampee Card")
                        }
                        append(" upon confirmation.")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = LunaTextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onBrowseMenu,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunaOrange,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_orders_browse_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestaurantMenu,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "EXPLORE MENU",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 14.dp,
                    bottom = if (hasFloatingCart) 104.dp else 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (cart.isNotEmpty()) {
                    item(key = "current_cart_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "ACTIVE CART (${cart.sumOf { it.qty }} ITEM${if (cart.sumOf { it.qty } == 1) "" else "S"})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LunaEmerald
                                )
                                Text(
                                    text = "Current Cart",
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = "₱$cartGrandTotal",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = LunaOrangeLight
                            )
                        }
                    }

                    items(cart, key = { "cart_${it.cartId}" }) { item ->
                        OrdersCartItemCard(
                            item = item,
                            onDecrease = { onUpdateCartItemQty(item.cartId, -1) },
                            onIncrease = { onUpdateCartItemQty(item.cartId, 1) },
                            onDelete = { onRemoveCartItem(item.cartId) }
                        )
                    }

                    if (takeawayBoxFee > 0) {
                        item(key = "current_cart_takeaway_box") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LunaCard,
                                border = BorderStroke(1.dp, LunaOrange.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Takeaway Box ($takeawayBoxCount food item${if (takeawayBoxCount == 1) "" else "s"} × ₱${MenuCatalog.TAKEAWAY_BOX_FEE_PER_ITEM})",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = LunaOrangeLight
                                    )
                                    Text(
                                        text = "+₱$takeawayBoxFee",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LunaOrangeLight
                                    )
                                }
                            }
                        }
                    }

                    item(key = "current_cart_checkout_cta") {
                        Button(
                            onClick = onOpenCheckout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("orders_proceed_checkout_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LunaOrange,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ShoppingBag,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "REVIEW & CHECKOUT • ₱$cartGrandTotal",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                if (orders.isNotEmpty()) {
                    item(key = "orders_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (cart.isNotEmpty()) 8.dp else 0.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isCloudSynced) "LIVE ORDER TRACKER & HISTORY" else "LIVE ORDER TRACKER",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LunaOrangeLight
                                )
                                Text(
                                    text = buildAnnotatedString {
                                        append("Your ")
                                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                            append("Orders")
                                        }
                                        append(" ")
                                        withStyle(SpanStyle(color = LunaOrangeLight, fontWeight = FontWeight.ExtraBold)) {
                                            append("(${orders.size})")
                                        }
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                            if (activeTrackingCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = LunaEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, LunaEmerald.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PulsingDot(color = LunaEmerald)
                                        Text(
                                            text = "$activeTrackingCount LIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = LunaEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(orders, key = { it.id.ifBlank { it.orderRef } }) { order ->
                        OrderHistoryCard(
                            order = order,
                            countdownSeconds = staffUpdateCountdowns[order.id],
                            onCopySlip = { onCopySlip(order.orderSlip) },
                            onOpenMessenger = {
                                val url = MenuCatalog.buildMessengerPrefillUrl(order.orderSlip)
                                onOpenMessenger(order.orderSlip, url)
                            },
                            onSimulateStaffUpdate = { onSimulateStaffUpdate(order) },
                            onMarkCompleted = {
                                if (order.id.isNotBlank()) onMarkStatus(order.id, OrderStatus.COMPLETED.wireValue)
                            },
                            onCancelOrder = {
                                if (order.id.isNotBlank()) onMarkStatus(order.id, OrderStatus.CANCELLED.wireValue)
                            },
                            onDeleteOrder = { orderPendingDelete = order }
                        )
                    }
                } else if (ordersState is UiState.Loading) {
                    item(key = "orders_loading_inline") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = LunaOrange,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    orderPendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { orderPendingDelete = null },
            containerColor = LunaCard,
            titleContentColor = Color.White,
            textContentColor = LunaTextSecondary,
            shape = RoundedCornerShape(22.dp),
            icon = {
                Surface(
                    shape = CircleShape,
                    color = LunaRed.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LunaRed.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = LunaRedSoft,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            },
            title = {
                Text(
                    text = "Delete Order ${target.orderRef}?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "This will permanently remove ${target.orderRef} (₱${target.total}) from your order history. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LunaTextSecondary,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteOrder(target.id, target.orderRef)
                        orderPendingDelete = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunaRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("confirm_delete_order_button")
                ) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { orderPendingDelete = null },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cancel_delete_order_button")
                ) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelLarge,
                        color = LunaTextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

@Composable
private fun OrdersCartItemCard(
    item: CartItem,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("orders_cart_item_${item.cartId}"),
        shape = RoundedCornerShape(16.dp),
        color = LunaCard,
        border = BorderStroke(1.dp, LunaBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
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
                Text(
                    text = "₱${item.lineTotal}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Black,
                    color = LunaOrangeLight
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(LunaSurfaceDark)
                        .border(1.dp, LunaBorder, RoundedCornerShape(10.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDecrease,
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
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    IconButton(
                        onClick = onIncrease,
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
                    border = BorderStroke(1.dp, LunaRed.copy(alpha = 0.42f))
                ) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("orders_cart_delete_${item.cartId}")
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

@Composable
private fun PulsingDot(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "live_dot_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )
    Box(
        modifier = modifier
            .size(8.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun OrderStatusStepper(
    status: OrderStatus,
    mode: OrderMode,
    countdownSeconds: Int?,
    orderRef: String,
    onSimulateNextStep: () -> Unit,
    onMarkCompleted: () -> Unit
) {
    val activeColor = when (status) {
        OrderStatus.PENDING -> LunaGold
        OrderStatus.CONFIRMED -> LunaOrangeLight
        OrderStatus.READY, OrderStatus.COMPLETED -> LunaEmerald
        OrderStatus.CANCELLED -> LunaRedSoft
    }

    val readyIcon = when (mode) {
        OrderMode.PICKUP -> Icons.Filled.ShoppingBag
        OrderMode.DELIVERY -> Icons.Filled.DeliveryDining
        OrderMode.DINE_IN -> Icons.Filled.Restaurant
    }

    val step1Reached = status.stepIndex >= OrderStatus.PENDING.stepIndex
    val step2Reached = status.stepIndex >= OrderStatus.CONFIRMED.stepIndex
    val step3Reached = status.stepIndex >= OrderStatus.READY.stepIndex

    val line1Color by animateColorAsState(
        targetValue = if (step2Reached) LunaOrangeLight else LunaBorder,
        animationSpec = tween(400),
        label = "step_line_1"
    )
    val line2Color by animateColorAsState(
        targetValue = if (step3Reached) LunaEmerald else LunaBorder,
        animationSpec = tween(400),
        label = "step_line_2"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = LunaSurfaceDark,
        border = BorderStroke(
            width = 1.dp,
            color = if (status.isActiveTracking) activeColor.copy(alpha = 0.42f) else LunaBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_status_tracker_$orderRef")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (status.isActiveTracking) {
                        PulsingDot(color = activeColor)
                    }
                    Text(
                        text = if (status.isActiveTracking) "LIVE CAFE STAFF TRACKER" else "ORDER PROGRESS",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = activeColor,
                        letterSpacing = 0.6.sp
                    )
                }

                if (countdownSeconds != null && countdownSeconds > 0 && status.nextSimulatedStaffStatus() != null) {
                    val formattedTime = if (countdownSeconds >= 60) {
                        val mins = countdownSeconds / 60
                        val secs = countdownSeconds % 60
                        String.format(Locale.US, "%dm %02ds", mins, secs)
                    } else {
                        "${countdownSeconds}s"
                    }
                    val badgeText = when {
                        status == OrderStatus.PENDING -> "Confirming in $formattedTime"
                        mode == OrderMode.DELIVERY -> "20–30m prep • $formattedTime"
                        else -> "Ready in $formattedTime"
                    }
                    Surface(
                        shape = CircleShape,
                        color = activeColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, activeColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = activeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                } else if (status == OrderStatus.READY) {
                    Surface(
                        shape = CircleShape,
                        color = LunaEmerald.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, LunaEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (mode == OrderMode.DELIVERY) "OUT FOR DELIVERY" else "READY NOW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = LunaEmerald,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // 3-Stage Stepper Row: Pending -> Confirmed -> Ready for Pickup/Delivery
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                TrackerStepNode(
                    label = "Pending",
                    icon = Icons.Filled.Schedule,
                    isCompleted = status.stepIndex > OrderStatus.PENDING.stepIndex,
                    isCurrent = status == OrderStatus.PENDING,
                    accentColor = LunaGold,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .padding(top = 15.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(line1Color)
                )
                TrackerStepNode(
                    label = "Confirmed",
                    icon = Icons.Filled.LocalCafe,
                    isCompleted = status.stepIndex > OrderStatus.CONFIRMED.stepIndex,
                    isCurrent = status == OrderStatus.CONFIRMED,
                    accentColor = LunaOrangeLight,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .weight(0.55f)
                        .padding(top = 15.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(line2Color)
                )
                TrackerStepNode(
                    label = status.shortReadyStepLabel(mode),
                    icon = readyIcon,
                    isCompleted = status == OrderStatus.COMPLETED || (step3Reached && status == OrderStatus.READY),
                    isCurrent = status == OrderStatus.READY,
                    accentColor = LunaEmerald,
                    modifier = Modifier.weight(1.1f)
                )
            }

            // Staff status narrative message
            Text(
                text = status.staffUpdateMessage(mode),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = if (status == OrderStatus.READY) LunaEmerald else LunaTextSecondary
            )

            // Interactive staff update simulator CTA (excluding Delivery -> Out for Delivery; Mark Received once Ready)
            val nextStatus = status.nextSimulatedStaffStatus()
            val showSimulateButton = nextStatus != null && !(mode == OrderMode.DELIVERY && nextStatus == OrderStatus.READY)
            if (showSimulateButton) {
                val simButtonText = when (nextStatus) {
                    OrderStatus.CONFIRMED -> "Simulate Staff: Confirm Order"
                    OrderStatus.READY -> "Simulate Staff: ${nextStatus.displayLabel(mode)}"
                    else -> "Simulate Staff Update"
                }
                OutlinedButton(
                    onClick = onSimulateNextStep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("simulate_staff_update_$orderRef"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, activeColor.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = activeColor.copy(alpha = 0.10f),
                        contentColor = activeColor
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = simButtonText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else if (status == OrderStatus.READY) {
                Button(
                    onClick = onMarkCompleted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mark_order_received_$orderRef"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunaGreen,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Mark Order Received",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackerStepNode(
    label: String,
    icon: ImageVector,
    isCompleted: Boolean,
    isCurrent: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val circleBg by animateColorAsState(
        targetValue = when {
            isCompleted -> accentColor
            isCurrent -> accentColor.copy(alpha = 0.22f)
            else -> LunaCard
        },
        animationSpec = tween(350),
        label = "step_circle_bg"
    )
    val circleBorder by animateColorAsState(
        targetValue = if (isCompleted || isCurrent) accentColor else LunaBorder,
        animationSpec = tween(350),
        label = "step_circle_border"
    )
    val iconTint = when {
        isCompleted -> Color(0xFF0A0A0D)
        isCurrent -> accentColor
        else -> LunaTextMuted
    }
    val textColor = when {
        isCurrent -> Color.White
        isCompleted -> LunaTextPrimary
        else -> LunaTextMuted
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(circleBg)
                .border(1.5.dp, circleBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCompleted && !isCurrent) Icons.Filled.Check else icon,
                contentDescription = label.replace("\n", " "),
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = if (isCurrent || isCompleted) FontWeight.ExtraBold else FontWeight.Medium,
            color = textColor,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

@Composable
private fun OrderHistoryCard(
    order: CafeOrder,
    countdownSeconds: Int?,
    onCopySlip: () -> Unit,
    onOpenMessenger: () -> Unit,
    onSimulateStaffUpdate: () -> Unit,
    onMarkCompleted: () -> Unit,
    onCancelOrder: () -> Unit,
    onDeleteOrder: () -> Unit
) {
    var expanded by remember(order.id) { mutableStateOf(false) }
    val mode = order.resolvedOrderMode()
    val status = order.resolvedStatus()
    val timestamp = order.createdAt ?: order.updatedAt ?: Timestamp.now()
    val formattedDate = remember(timestamp) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US).format(timestamp.toDate())
    }

    val statusLabel = status.displayLabel(mode)
    val statusColor = when (status) {
        OrderStatus.PENDING -> LunaGold
        OrderStatus.CONFIRMED -> LunaOrangeLight
        OrderStatus.READY, OrderStatus.COMPLETED -> LunaEmerald
        OrderStatus.CANCELLED -> LunaRedSoft
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded }
            .testTag("order_card_${order.orderRef}"),
        shape = RoundedCornerShape(18.dp),
        color = LunaCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (status.isActiveTracking) statusColor.copy(alpha = 0.45f) else LunaBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = order.orderRef,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = LunaSurfaceDark,
                        border = BorderStroke(1.dp, LunaBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when (mode) {
                                    OrderMode.DINE_IN -> Icons.Filled.Restaurant
                                    OrderMode.PICKUP -> Icons.Filled.ShoppingBag
                                    OrderMode.DELIVERY -> Icons.Filled.DeliveryDining
                                },
                                contentDescription = null,
                                tint = LunaOrangeLight,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = mode.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = LunaTextPrimary
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = statusColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.48f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (status.isActiveTracking) {
                                PulsingDot(color = statusColor)
                            }
                            Text(
                                text = statusLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = statusColor
                            )
                        }
                    }

                    IconButton(
                        onClick = onDeleteOrder,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_order_${order.orderRef}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = LunaRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, LunaRed.copy(alpha = 0.35f))
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete_order),
                                    tint = LunaRedSoft,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (status != OrderStatus.CANCELLED) {
                OrderStatusStepper(
                    status = status,
                    mode = mode,
                    countdownSeconds = countdownSeconds,
                    orderRef = order.orderRef,
                    onSimulateNextStep = onSimulateStaffUpdate,
                    onMarkCompleted = onMarkCompleted
                )
            }

            Text(
                text = order.itemsSummary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = LunaTextPrimary,
                maxLines = if (expanded) 10 else 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextMuted
                    )
                    Text(
                        text = "${order.itemCount} item(s) • ${order.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "₱${order.total}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaOrangeLight
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) "Collapse receipt" else "Expand receipt",
                        tint = LunaTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = LunaBorder)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LunaSurfaceDark,
                        border = BorderStroke(1.dp, LunaBorder)
                    ) {
                        Text(
                            text = order.orderSlip,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = LunaTextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCopySlip,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LunaCardElevated,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_copy_slip), style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = onOpenMessenger,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LunaMessenger,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Messenger", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (!status.isTerminal) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onMarkCompleted,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, LunaGreen.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = LunaEmerald,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Received", style = MaterialTheme.typography.labelMedium, color = LunaEmerald)
                            }
                            OutlinedButton(
                                onClick = onCancelOrder,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, LunaRed.copy(alpha = 0.45f))
                            ) {
                                Text("Cancel", style = MaterialTheme.typography.labelMedium, color = LunaRedSoft)
                            }
                        }
                    }
                }
            }
        }
    }
}
