package com.example.ui.screens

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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MenuCatalog
import com.example.data.MenuItem
import com.example.data.OrderMode
import com.example.data.UserProfile
import com.example.ui.LaLunaUiState
import com.example.ui.components.LaLunaVisualLoyaltyCard
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
import com.example.ui.theme.LunaEmberMid
import com.example.ui.theme.LunaEmerald
import com.example.ui.theme.LunaGold
import com.example.ui.theme.LunaGoldLight
import com.example.ui.theme.LunaGreen
import com.example.ui.theme.LunaMessenger
import com.example.ui.theme.LunaMessengerLight
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextMuted
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary
import kotlinx.coroutines.delay

@Composable
fun MenuScreen(
    uiState: LaLunaUiState,
    profile: UserProfile?,
    isCloudSynced: Boolean,
    listState: LazyListState,
    onModeChange: (OrderMode) -> Unit,
    onSearchChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onItemClick: (MenuItem) -> Unit,
    onQuickAdd: (MenuItem) -> Unit,
    onOpenRewards: () -> Unit,
    onOpenUrl: (String) -> Unit,
    hasFloatingCart: Boolean
) {
    val groupedItems by remember(uiState.searchQuery, uiState.selectedCategory) {
        derivedStateOf {
            val q = uiState.searchQuery.trim().lowercase()
            val filtered = MenuCatalog.items.filter { item ->
                val matchesSearch = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.category.lowercase().contains(q) ||
                    item.desc.lowercase().contains(q)
                if (!matchesSearch) return@filter false
                when (uiState.selectedCategory) {
                    "All" -> true
                    "★ Bestsellers" -> item.bestseller
                    else -> item.category == uiState.selectedCategory
                }
            }
            filtered.groupBy { it.category }.toList()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 900.dp -> 3
            maxWidth >= 580.dp -> 2
            else -> 1
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (hasFloatingCart) 104.dp else 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero & 3-Way Order Mode Switcher
            item(key = "hero_card") {
                HeroOrderModeCard(
                    orderMode = uiState.orderMode,
                    onModeChange = onModeChange,
                    onOpenRewards = onOpenRewards
                )
            }

            // Live Visual Loyalty Card Progress Widget (Always visible on dashboard)
            item(key = "loyalty_widget") {
                LaLunaVisualLoyaltyCard(
                    profile = profile,
                    isCloudSynced = isCloudSynced,
                    compactDashboard = true,
                    onCardClick = onOpenRewards
                )
            }

            // Search Input + Category Filter Pills
            item(key = "search_and_categories") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = LunaTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.cd_search),
                                tint = LunaOrangeLight,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = LunaTextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("menu_search_input"),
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

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(MenuCatalog.categories, key = { it }) { cat ->
                            val selected = uiState.selectedCategory == cat
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onCategorySelect(cat) }
                                    .testTag("category_chip_${cat.lowercase().replace(" ", "_")}"),
                                shape = CircleShape,
                                color = if (selected) LunaOrange else LunaCard,
                                border = BorderStroke(
                                    if (selected) 1.2.dp else 1.dp,
                                    if (selected) LunaGoldLight.copy(alpha = 0.6f) else LunaBorder
                                )
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) Color.White else LunaTextSecondary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Empty search state or grouped category sections
            if (groupedItems.isEmpty()) {
                item(key = "empty_search") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = LunaTextMuted,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = buildAnnotatedString {
                                append("No menu items found for ")
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                                    append("\"${uiState.searchQuery}\"")
                                }
                                append(".")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = LunaTextSecondary
                        )
                    }
                }
            } else {
                groupedItems.forEach { (category, items) ->
                    item(key = "header_$category") {
                        val isDrinkCategory = category in MenuCatalog.drinkCategories
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(20.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(LunaGoldLight, LunaOrange)
                                        )
                                    )
                            )
                            Text(
                                text = category.uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = Color.White
                            )
                            if (isDrinkCategory) {
                                Surface(
                                    shape = CircleShape,
                                    color = LunaGold.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "+1 PT",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = LunaGoldLight,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = LunaBorder
                            )
                            Text(
                                text = "${items.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaTextMuted
                            )
                        }
                    }

                    val rows = items.chunked(columns)
                    items(rows, key = { chunk -> "row_${chunk.first().id}" }) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { menuItem ->
                                MenuItemCard(
                                    item = menuItem,
                                    onClick = { onItemClick(menuItem) },
                                    onQuickAdd = {
                                        if (menuItem.requiresCustomization) {
                                            onItemClick(menuItem)
                                        } else {
                                            onQuickAdd(menuItem)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Branded Footer with Facebook & Messenger actions
            item(key = "menu_footer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = LunaBorder)
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenUrl(MenuCatalog.FB_PAGE_URL) }
                                .testTag("footer_facebook_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = LunaCard,
                            border = BorderStroke(1.dp, LunaBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Public,
                                    contentDescription = null,
                                    tint = LunaMessengerLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_facebook_page),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LunaTextPrimary
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenUrl(MenuCatalog.MESSENGER_BASE_URL) }
                                .testTag("footer_messenger_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = LunaMessenger.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, LunaMessenger.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    tint = LunaMessengerLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_message_laluna),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = LunaMessengerLight
                                )
                            }
                        }
                    }
                    Text(
                        text = buildAnnotatedString {
                            append("© 2026 ")
                            withStyle(SpanStyle(color = LunaTextPrimary, fontWeight = FontWeight.Bold)) {
                                append("LaLuna Grill + Cafe")
                            }
                            append(" • Digital Loyalty Powered by ")
                            withStyle(SpanStyle(color = LunaOrangeLight, fontWeight = FontWeight.Bold)) {
                                append("Stampee")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroOrderModeCard(
    orderMode: OrderMode,
    onModeChange: (OrderMode) -> Unit,
    onOpenRewards: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hero_ambient")
    val ambientAlpha by infiniteTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heroAmbientAlpha"
    )
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, LunaBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(LunaSurfaceDark, LunaEmberMid, LunaSurfaceDark)
                    )
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(LunaOrange.copy(alpha = ambientAlpha), Color.Transparent),
                            center = Offset(size.width * 0.92f, 0f),
                            radius = size.width * 0.55f
                        ),
                        radius = size.width * 0.55f,
                        center = Offset(size.width * 0.92f, 0f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(LunaGreen.copy(alpha = ambientAlpha * 0.6f), Color.Transparent),
                            center = Offset(0f, size.height),
                            radius = size.width * 0.45f
                        ),
                        radius = size.width * 0.45f,
                        center = Offset(0f, size.height)
                    )
                }
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Status + Rewards Badges
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LunaGreen.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, LunaGreen.copy(alpha = 0.48f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(LunaEmerald.copy(alpha = dotAlpha))
                            )
                            Text(
                                text = "OPEN NOW",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaEmerald
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenRewards)
                            .testTag("hero_rewards_badge"),
                        shape = CircleShape,
                        color = LunaOrange.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, LunaOrange.copy(alpha = 0.48f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CardGiftcard,
                                contentDescription = null,
                                tint = LunaGoldLight,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "10 PTS = FREE DRINK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaGoldLight
                            )
                        }
                    }
                }

                // Bold High-Impact Headline
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = buildAnnotatedString {
                            append("Craving ")
                            withStyle(SpanStyle(color = LunaOrangeLight, fontWeight = FontWeight.ExtraBold)) {
                                append("GRILL")
                            }
                            append(" & ")
                            withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                                append("CRAFT COFFEE")
                            }
                            append("?")
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = buildAnnotatedString {
                            append("Order ahead for ")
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
                            append(" — earn ")
                            withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                                append("LOYALTY POINTS")
                            }
                            append(" on every order!")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextSecondary
                    )
                }

                // 3-Way Order Mode Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, LunaBorder, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OrderMode.entries.forEach { mode ->
                        val active = orderMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onModeChange(mode) }
                                .testTag("hero_mode_${mode.wireValue}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) LunaOrange else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 11.dp, horizontal = 6.dp),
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
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = mode.displayLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (active) Color.White else LunaTextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                // Mode info strip with bold emphasis on key terms
                val primaryInfo = when (orderMode) {
                    OrderMode.DINE_IN -> buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append("Advance Dine-in: ")
                        }
                        append("Reserve your table & ")
                        withStyle(SpanStyle(color = LunaOrangeLight, fontWeight = FontWeight.Bold)) {
                            append("pre-order fresh")
                        }
                        append("!")
                    }
                    OrderMode.PICKUP -> buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.ExtraBold)) {
                            append("Self Pick-up: ")
                        }
                        append("Order ahead & ")
                        withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.Bold)) {
                            append("skip the line")
                        }
                        append(".")
                    }
                    OrderMode.DELIVERY -> buildAnnotatedString {
                        append("Delivery ")
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append("₱50")
                        }
                        append(" • ")
                        withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                            append("FREE")
                        }
                        append(" on orders ")
                        withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                            append("₱500+")
                        }
                    }
                }
                val highlightInfo = when (orderMode) {
                    OrderMode.DINE_IN -> "NO FEE"
                    OrderMode.PICKUP -> "15–25 MINS"
                    OrderMode.DELIVERY -> "25–40 MINS"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = primaryInfo,
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = highlightInfo,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (orderMode == OrderMode.DELIVERY) LunaGoldLight else LunaEmerald
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuItemCard(
    item: MenuItem,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var justAdded by remember { mutableStateOf(false) }

    LaunchedEffect(justAdded) {
        if (justAdded) {
            delay(750)
            justAdded = false
        }
    }

    val buttonColor by animateColorAsState(
        targetValue = if (justAdded) LunaGreen else LunaCardElevated,
        label = "quickAddBg"
    )

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("menu_item_card_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        color = LunaCard,
        border = BorderStroke(
            1.dp,
            if (item.bestseller) LunaGold.copy(alpha = 0.35f) else LunaBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (item.bestseller) {
                    Surface(
                        shape = CircleShape,
                        color = LunaGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Bestseller",
                                tint = LunaGoldLight,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "BESTSELLER",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaGoldLight
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.priceRangeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = LunaOrangeLight
                    )
                }

                if (item.desc.isNotBlank()) {
                    Text(
                        text = item.desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.06f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (item.requiresCustomization) "TAP TO CUSTOMIZE" else "QUICK ADD",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (item.requiresCustomization) LunaOrangeLight else LunaTextMuted
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (!item.requiresCustomization) justAdded = true
                            onQuickAdd()
                        }
                        .testTag("quick_add_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(buttonColor)
                            .border(
                                1.dp,
                                if (justAdded) LunaEmerald else LunaOrange.copy(alpha = 0.5f),
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (justAdded) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_quick_add),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
