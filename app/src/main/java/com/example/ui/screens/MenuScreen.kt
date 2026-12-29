package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Blender
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiFoodBeverage
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Icecream
import androidx.compose.material.icons.rounded.KebabDining
import androidx.compose.material.icons.rounded.LocalBar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.RamenDining
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.RiceBowl
import androidx.compose.material.icons.rounded.SetMeal
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TakeoutDining
import androidx.compose.material.icons.rounded.Tapas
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.LaLunaUiState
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
import com.example.ui.theme.LunaRed
import com.example.ui.theme.LunaRedSoft
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextMuted
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun MenuScreen(
    uiState: LaLunaUiState,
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
        val columns = if (maxWidth >= 900.dp) 3 else 2

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 12.dp,
                bottom = if (hasFloatingCart) 104.dp else 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero & 3-Way Order Mode Switcher
            item(key = "hero_card") {
                HeroOrderModeCard(
                    orderMode = uiState.orderMode,
                    onModeChange = onModeChange,
                    onOpenRewards = onOpenRewards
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
                                style = MaterialTheme.typography.titleLarge,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                                color = Color.White
                            )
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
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

private fun isStoreOpenNow(): Boolean {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return hour in 11 until 21
}

@Composable
private fun HeroOrderModeCard(
    orderMode: OrderMode,
    onModeChange: (OrderMode) -> Unit,
    onOpenRewards: () -> Unit
) {
    var isOpenNow by remember { mutableStateOf(isStoreOpenNow()) }

    LaunchedEffect(Unit) {
        while (true) {
            isOpenNow = isStoreOpenNow()
            delay(30_000L)
        }
    }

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
                        modifier = Modifier.testTag("hero_open_status_badge"),
                        shape = CircleShape,
                        color = if (isOpenNow) LunaGreen.copy(alpha = 0.18f) else LunaRed.copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            if (isOpenNow) LunaGreen.copy(alpha = 0.48f) else LunaRed.copy(alpha = 0.45f)
                        )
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
                                    .background(
                                        if (isOpenNow) LunaEmerald.copy(alpha = dotAlpha) else LunaRedSoft
                                    )
                            )
                            Text(
                                text = if (isOpenNow) "OPEN NOW" else "CLOSED • 11AM–9PM",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isOpenNow) LunaEmerald else LunaRedSoft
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
                                text = "STAMPEE LOYALTY",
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
                            append(" — ")
                            withStyle(SpanStyle(color = LunaEmerald, fontWeight = FontWeight.ExtraBold)) {
                                append("CAFE STAFF")
                            }
                            append(" stamps your Stampee card!")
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
                            append("Self Pick-up / Takeout: ")
                        }
                        append("Order ahead & skip the line. ")
                        withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.Bold)) {
                            append("+₱5 box/food item")
                        }
                        append(" (Snacks, Pasta, Rice Meals).")
                    }
                    OrderMode.DELIVERY -> buildAnnotatedString {
                        append("Delivery fee ")
                        withStyle(SpanStyle(color = LunaOrangeLight, fontWeight = FontWeight.ExtraBold)) {
                            append("confirmed in FB Messenger")
                        }
                        append(" • ")
                        withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.Bold)) {
                            append("+₱5 box/food item")
                        }
                        append(" (Snacks, Pasta, Rice Meals).\n")
                        withStyle(SpanStyle(color = LunaGoldLight, fontWeight = FontWeight.ExtraBold)) {
                            append("Note: We only deliver within Catarman, Brgy. Tangaro–Compol.")
                        }
                    }
                }
                val highlightInfo = when (orderMode) {
                    OrderMode.DINE_IN -> "NO FEE"
                    OrderMode.PICKUP -> "15–25 MINS"
                    OrderMode.DELIVERY -> "TANGARO–COMPOL"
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

private data class MenuItemVisual(
    val icon: ImageVector,
    val accent: Color,
    @DrawableRes val imageRes: Int? = null
)

private fun menuItemVisual(item: MenuItem): MenuItemVisual = when (item.id) {
    // Snacks (high-res studio food photos matched to reference screenshot)
    "sn1" -> MenuItemVisual(Icons.Rounded.Fastfood, Color(0xFFFBBF24), R.drawable.menu_food_sn1)
    "sn2" -> MenuItemVisual(Icons.Rounded.TakeoutDining, Color(0xFFFB7185), R.drawable.menu_food_sn2)
    "sn3" -> MenuItemVisual(Icons.Rounded.Tapas, Color(0xFFF59E0B), R.drawable.menu_food_sn3)
    "sn4" -> MenuItemVisual(Icons.Rounded.BakeryDining, Color(0xFFFBBF24), R.drawable.menu_food_sn4)
    "sn5" -> MenuItemVisual(Icons.Rounded.LocalFireDepartment, Color(0xFFEF4444), R.drawable.menu_food_sn5)
    "sn6" -> MenuItemVisual(Icons.Rounded.LunchDining, Color(0xFFF59E0B), R.drawable.menu_food_sn6)
    "sn7" -> MenuItemVisual(Icons.Rounded.LunchDining, Color(0xFFF97316), R.drawable.menu_food_sn7)

    // Pasta (high-res studio food photos matched to reference screenshot)
    "pa1" -> MenuItemVisual(Icons.Rounded.RamenDining, Color(0xFFFDE047), R.drawable.menu_food_pa1)
    "pa2" -> MenuItemVisual(Icons.Rounded.SetMeal, Color(0xFFF87171), R.drawable.menu_food_pa2)
    "pa3" -> MenuItemVisual(Icons.Rounded.DinnerDining, Color(0xFF34D399), R.drawable.menu_food_pa3)

    // Mains (high-res studio food photos matched to reference screenshot)
    "ma1" -> MenuItemVisual(Icons.Rounded.LocalFireDepartment, Color(0xFFF97316), R.drawable.menu_food_ma1)
    "ma3" -> MenuItemVisual(Icons.Rounded.KebabDining, Color(0xFFEA580C), R.drawable.menu_food_ma3)

    // Rice Meals (high-res studio food photos matched to reference screenshot)
    "rm1" -> MenuItemVisual(Icons.Rounded.OutdoorGrill, Color(0xFFF97316), R.drawable.menu_food_rm1)
    "rm2" -> MenuItemVisual(Icons.Rounded.OutdoorGrill, Color(0xFFFB923C), R.drawable.menu_food_rm2)
    "rm3" -> MenuItemVisual(Icons.Rounded.RiceBowl, Color(0xFFFBBF24), R.drawable.menu_food_rm3)
    "rm4" -> MenuItemVisual(Icons.Rounded.DinnerDining, Color(0xFFD97706), R.drawable.menu_food_rm4)
    "rm5" -> MenuItemVisual(Icons.Rounded.TakeoutDining, Color(0xFFFBBF24), R.drawable.menu_food_rm5)

    // Add-Ons
    "ao1" -> MenuItemVisual(Icons.Rounded.RiceBowl, Color(0xFFFDE68A), R.drawable.menu_food_ao1)
    "ao2" -> MenuItemVisual(Icons.Rounded.DinnerDining, Color(0xFFFBBF24), R.drawable.menu_food_ao2)

    // Coffee (high-res studio drink photos matched to reference screenshot)
    "cf1" -> MenuItemVisual(Icons.Rounded.LocalCafe, Color(0xFFD97706), R.drawable.menu_food_cf1)
    "cf2" -> MenuItemVisual(Icons.Rounded.Coffee, Color(0xFFF59E0B), R.drawable.menu_food_cf2)
    "cf3" -> MenuItemVisual(Icons.Rounded.LocalCafe, Color(0xFFFBBF24), R.drawable.menu_food_cf3)
    "cf4" -> MenuItemVisual(Icons.Rounded.Coffee, Color(0xFFFDE047), R.drawable.menu_food_cf4)
    "cf5" -> MenuItemVisual(Icons.Rounded.LocalCafe, Color(0xFFFB923C), R.drawable.menu_food_cf5)
    "cf6" -> MenuItemVisual(Icons.Rounded.Coffee, Color(0xFFF59E0B), R.drawable.menu_food_cf6)
    "cf7" -> MenuItemVisual(Icons.Rounded.LocalCafe, Color(0xFFFBBF24), R.drawable.menu_food_cf7)
    "cf8" -> MenuItemVisual(Icons.Rounded.Coffee, Color(0xFFFB923C), R.drawable.menu_food_cf8)
    "cf9" -> MenuItemVisual(Icons.Rounded.Coffee, Color(0xFFEA580C), R.drawable.menu_food_cf9)
    "cf10" -> MenuItemVisual(Icons.Rounded.LocalCafe, Color(0xFFFDE68A), R.drawable.menu_food_cf10)

    // Ube Series (high-res studio drink photos matched to reference screenshot)
    "ub1" -> MenuItemVisual(Icons.Rounded.LocalCafe, Color(0xFFA855F7), R.drawable.menu_food_ub1)
    "ub2" -> MenuItemVisual(Icons.Rounded.Coffee, Color(0xFFC084FC), R.drawable.menu_food_ub2)
    "ub3" -> MenuItemVisual(Icons.Rounded.Blender, Color(0xFFA855F7), R.drawable.menu_food_ub3)
    "ub5" -> MenuItemVisual(Icons.Rounded.Blender, Color(0xFF9333EA), R.drawable.menu_food_ub5)
    "ub4" -> MenuItemVisual(Icons.Rounded.AcUnit, Color(0xFFD8B4FE), R.drawable.menu_food_ub4)

    // Frappe (high-res studio drink photos matched to reference screenshot)
    "fr1" -> MenuItemVisual(Icons.Rounded.Cookie, Color(0xFFF59E0B), R.drawable.menu_food_fr1)
    "fr2" -> MenuItemVisual(Icons.Rounded.Blender, Color(0xFFEA580C), R.drawable.menu_food_fr2)
    "fr3" -> MenuItemVisual(Icons.Rounded.LocalDrink, Color(0xFFFBBF24), R.drawable.menu_food_fr3)
    "fr4" -> MenuItemVisual(Icons.Rounded.Blender, Color(0xFFD97706), R.drawable.menu_food_fr4)
    "fr5" -> MenuItemVisual(Icons.Rounded.AcUnit, Color(0xFF93C5FD), R.drawable.menu_food_fr5)

    // Fruit Shakes (high-res studio drink photos matched to reference screenshot)
    "fs1" -> MenuItemVisual(Icons.Rounded.LocalBar, Color(0xFFFACC15), R.drawable.menu_food_fs1)
    "fs2" -> MenuItemVisual(Icons.Rounded.Spa, Color(0xFF4ADE80), R.drawable.menu_food_fs2)
    "fs3" -> MenuItemVisual(Icons.Rounded.Eco, Color(0xFF10B981), R.drawable.menu_food_fs3)

    // Milktea (high-res studio drink photos matched to reference screenshot)
    "mt1" -> MenuItemVisual(Icons.Rounded.EmojiFoodBeverage, Color(0xFFC084FC), R.drawable.menu_food_mt1)
    "mt2" -> MenuItemVisual(Icons.Rounded.EmojiFoodBeverage, Color(0xFFF59E0B), R.drawable.menu_food_mt2)
    "mt3" -> MenuItemVisual(Icons.Rounded.EmojiFoodBeverage, Color(0xFF2DD4BF), R.drawable.menu_food_mt3)
    "mt4" -> MenuItemVisual(Icons.Rounded.EmojiFoodBeverage, Color(0xFFF97316), R.drawable.menu_food_mt4)
    "mt5" -> MenuItemVisual(Icons.Rounded.Cookie, Color(0xFFE4E4E7), R.drawable.menu_food_mt5)

    // Dessert (high-res studio food photos matched to reference screenshot)
    "ds1" -> MenuItemVisual(Icons.Rounded.Icecream, Color(0xFFFDE047), R.drawable.menu_food_ds1)
    "ds2" -> MenuItemVisual(Icons.Rounded.Icecream, Color(0xFFE879F9), R.drawable.menu_food_ds2)
    "ds3" -> MenuItemVisual(Icons.Rounded.Cake, Color(0xFFFB923C), R.drawable.menu_food_ds3)

    else -> MenuItemVisual(Icons.Rounded.Restaurant, LunaOrangeLight)
}

@Composable
private fun MenuItemCard(
    item: MenuItem,
    onClick: () -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    var justAdded by remember { mutableStateOf(false) }
    val visual = remember(item.id) { menuItemVisual(item) }

    LaunchedEffect(justAdded) {
        if (justAdded) {
            delay(750)
            justAdded = false
        }
    }

    val buttonColor by animateColorAsState(
        targetValue = if (justAdded) LunaGreen else Color(0xD9121217),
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
            if (item.bestseller) LunaGold.copy(alpha = 0.45f) else LunaBorder
        )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Visual Stage: uniform proportionate 4:3 dark studio food & drink photography
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(Color(0xFF13151B)),
                contentAlignment = Alignment.Center
            ) {
                if (visual.imageRes != null) {
                    Image(
                        painter = painterResource(id = visual.imageRes),
                        contentDescription = item.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Subtle bottom gradient so the dark studio photo transitions seamlessly into the card
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, LunaCard)
                                )
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        visual.accent.copy(alpha = 0.28f),
                                        visual.accent.copy(alpha = 0.10f)
                                    )
                                )
                            )
                            .border(
                                1.2.dp,
                                visual.accent.copy(alpha = 0.55f),
                                RoundedCornerShape(20.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = item.name,
                            tint = visual.accent,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                // Top-left Bestseller badge overlay
                if (item.bestseller) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp),
                        shape = CircleShape,
                        color = Color(0xD9121216),
                        border = BorderStroke(1.dp, LunaGold.copy(alpha = 0.70f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Bestseller",
                                tint = LunaGoldLight,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "BEST",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                color = LunaGoldLight
                            )
                        }
                    }
                }

                // Top-right + Quick-Add button overlay (48dp accessible hit area, sleek 30dp visual)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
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
                            .size(30.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(buttonColor)
                            .border(
                                1.2.dp,
                                if (justAdded) LunaEmerald else LunaOrange.copy(alpha = 0.80f),
                                RoundedCornerShape(9.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (justAdded) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_quick_add),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Bottom Details Section: full-width bold name, fitted description, and price/options footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-0.25).sp,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.5.sp
                    )

                    if (item.desc.isNotBlank()) {
                        Text(
                            text = item.desc,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            lineHeight = 14.5.sp,
                            color = LunaTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.priceRangeLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Black,
                        color = LunaOrangeLight,
                        maxLines = 1
                    )
                    if (item.requiresCustomization) {
                        Surface(
                            shape = CircleShape,
                            color = LunaCardElevated,
                            border = BorderStroke(1.dp, LunaBorder)
                        ) {
                            Text(
                                text = "OPTIONS",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LunaTextSecondary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
