package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MenuCatalog
import com.example.data.MenuItem
import com.example.ui.theme.LunaBorder
import com.example.ui.theme.LunaCard
import com.example.ui.theme.LunaCardElevated
import com.example.ui.theme.LunaOrange
import com.example.ui.theme.LunaOrangeLight
import com.example.ui.theme.LunaRed
import com.example.ui.theme.LunaRedSoft
import com.example.ui.theme.LunaSurfaceDark
import com.example.ui.theme.LunaTextPrimary
import com.example.ui.theme.LunaTextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemCustomizationSheet(
    item: MenuItem,
    onDismiss: () -> Unit,
    onConfirmAdd: (unitPrice: Int, qty: Int, details: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedVariantIdx by remember(item.id) { mutableIntStateOf(0) }
    var selectedFlavor1 by remember(item.id) {
        mutableStateOf(item.flavors.firstOrNull().orEmpty())
    }
    var selectedFlavor2 by remember(item.id) {
        mutableStateOf(item.flavors.getOrNull(1) ?: item.flavors.firstOrNull().orEmpty())
    }
    var selectedAddOns by remember(item.id) { mutableStateOf(emptySet<String>()) }
    var specialNotes by remember(item.id) { mutableStateOf("") }
    var qty by remember(item.id) { mutableIntStateOf(1) }

    val selectedVariant = item.variants.getOrNull(selectedVariantIdx)
    val is12PcsWings = selectedVariant?.label?.contains("12") == true
    val chosenAddOns = item.addOns.filter { it.label in selectedAddOns }
    val addOnsTotal = chosenAddOns.sumOf { it.price }
    val unitPrice = (selectedVariant?.price ?: item.price) + addOnsTotal
    val lineTotal = unitPrice * qty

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
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = LunaOrangeLight
                        )
                        if (item.bestseller) {
                            Surface(
                                color = LunaRed.copy(alpha = 0.2f),
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = LunaRedSoft,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Bestseller",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LunaRedSoft
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = LunaTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.desc.ifBlank { "Freshly prepared upon order at LaLuna Grill + Cafe." },
                        style = MaterialTheme.typography.bodySmall,
                        color = LunaTextSecondary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_item_modal_button")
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

            // Options scroll body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (item.variants.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "CHOOSE OPTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = LunaTextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item.variants.forEachIndexed { idx, variant ->
                                val isSelected = idx == selectedVariantIdx
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedVariantIdx = idx }
                                        .testTag("variant_option_${idx}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) LunaOrange.copy(alpha = 0.16f) else LunaSurfaceDark,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) LunaOrange else LunaBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = variant.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isSelected) Color.White else LunaTextSecondary
                                        )
                                        Text(
                                            text = "₱${variant.price}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = LunaOrangeLight,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (item.flavors.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (is12PcsWings) "FLAVOR 1 (6 PCS)" else "CHOOSE WING FLAVOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = LunaTextSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item.flavors.forEach { flavor ->
                                val selected = selectedFlavor1 == flavor
                                SelectableChip(
                                    label = flavor,
                                    selected = selected,
                                    onClick = { selectedFlavor1 = flavor },
                                    testTag = "flavor1_${flavor.lowercase().replace(" ", "_")}"
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = is12PcsWings) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "FLAVOR 2 (6 PCS)",
                                style = MaterialTheme.typography.labelSmall,
                                color = LunaTextSecondary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item.flavors.forEach { flavor ->
                                    val selected = selectedFlavor2 == flavor
                                    SelectableChip(
                                        label = flavor,
                                        selected = selected,
                                        onClick = { selectedFlavor2 = flavor },
                                        testTag = "flavor2_${flavor.lowercase().replace(" ", "_")}"
                                    )
                                }
                            }
                        }
                    }
                }

                if (item.addOns.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "OPTIONAL ADD-ONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = LunaTextSecondary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            item.addOns.forEach { addOn ->
                                val selected = addOn.label in selectedAddOns
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedAddOns = if (selected) {
                                                selectedAddOns - addOn.label
                                            } else {
                                                selectedAddOns + addOn.label
                                            }
                                        }
                                        .testTag("addon_${addOn.label.lowercase().replace(" ", "_")}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) LunaOrange.copy(alpha = 0.16f) else LunaSurfaceDark,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) LunaOrange else LunaBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(if (selected) LunaOrange else LunaCard)
                                                    .border(
                                                        1.dp,
                                                        if (selected) LunaOrange else LunaBorder,
                                                        RoundedCornerShape(6.dp)
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (selected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = addOn.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (selected) Color.White else LunaTextSecondary
                                            )
                                        }
                                        Text(
                                            text = "+₱${addOn.price}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = LunaOrangeLight
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SPECIAL INSTRUCTIONS (OPTIONAL)",
                        style = MaterialTheme.typography.labelSmall,
                        color = LunaTextSecondary
                    )
                    OutlinedTextField(
                        value = specialNotes,
                        onValueChange = { if (it.length <= 120) specialNotes = it },
                        placeholder = {
                            Text(
                                text = "e.g. Less ice, extra calamansi…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LunaTextSecondary.copy(alpha = 0.6f)
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_notes_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LunaOrange,
                            unfocusedBorderColor = LunaBorder,
                            focusedContainerColor = LunaSurfaceDark,
                            unfocusedContainerColor = LunaSurfaceDark,
                            focusedTextColor = LunaTextPrimary,
                            unfocusedTextColor = LunaTextPrimary
                        )
                    )
                }
            }

            HorizontalDivider(color = LunaBorder)

            // Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LunaSurfaceDark)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(LunaCard)
                        .border(1.dp, LunaBorder, RoundedCornerShape(14.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { qty = (qty - 1).coerceAtLeast(1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("modal_qty_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = stringResource(R.string.cd_decrease_qty),
                            tint = LunaTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "$qty",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(
                        onClick = { qty = (qty + 1).coerceAtMost(30) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("modal_qty_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_increase_qty),
                            tint = LunaTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val details = buildList {
                            if (selectedVariant != null) add(selectedVariant.label)
                            if (item.flavors.isNotEmpty()) {
                                if (is12PcsWings) {
                                    if (selectedFlavor1 == selectedFlavor2) {
                                        add("$selectedFlavor1 (All 12 pcs)")
                                    } else {
                                        add("$selectedFlavor1 + $selectedFlavor2")
                                    }
                                } else {
                                    add(selectedFlavor1)
                                }
                            }
                            if (chosenAddOns.isNotEmpty()) {
                                val labels = chosenAddOns.joinToString(", ") { it.label }
                                add("Add-ons: $labels (+₱$addOnsTotal)")
                            }
                            if (specialNotes.trim().isNotEmpty()) add("Note: ${specialNotes.trim()}")
                        }.joinToString(" • ")
                        onConfirmAdd(unitPrice, qty, details)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("confirm_add_to_order_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LunaOrange,
                        contentColor = Color.White
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.action_add_to_order),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "₱$lineTotal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) LunaOrange.copy(alpha = 0.16f) else LunaSurfaceDark,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) LunaOrange else LunaBorder
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else LunaTextSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
        )
    }
}
