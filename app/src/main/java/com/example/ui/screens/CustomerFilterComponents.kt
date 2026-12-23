package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CustomerActiveFilters
import com.example.model.CustomerFilterConfig
import com.example.model.CustomerFilterOption
import com.example.model.CustomerFilterType
import com.example.model.ProductSortOption
import com.example.ui.theme.LocalEmoKartExtendedColors
import com.example.ui.theme.ZomatoEmerald
import com.example.ui.theme.ZomatoRed
import kotlin.math.roundToInt

internal fun filterTypeIcon(type: CustomerFilterType): ImageVector = when (type) {
    CustomerFilterType.RATING_MIN -> Icons.Rounded.Star
    CustomerFilterType.MAX_PRICE, CustomerFilterType.MIN_PRICE -> Icons.Rounded.CurrencyRupee
    CustomerFilterType.MIN_DISCOUNT -> Icons.Rounded.LocalOffer
    CustomerFilterType.DIETARY -> Icons.Rounded.Eco
    CustomerFilterType.MAX_PREP_TIME -> Icons.Rounded.Bolt
    CustomerFilterType.CUISINE_TAG -> Icons.Rounded.Restaurant
    CustomerFilterType.CATEGORY -> Icons.Rounded.Category
    CustomerFilterType.SORT -> Icons.Rounded.SwapVert
}

@Composable
fun CustomerQuickFilterBar(
    config: CustomerFilterConfig,
    activeFilters: CustomerActiveFilters,
    sortOption: ProductSortOption,
    onOpenFilterSheet: () -> Unit,
    onToggleOption: (CustomerFilterOption) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!config.filtersBarEnabled) return

    val activeCount = remember(config, activeFilters, sortOption) {
        activeFilters.activeCount(config, sortOption)
    }
    val pinnedOptions = remember(config) {
        config.pinnedQuickOptions().filter { opt ->
            config.showSortSection || opt.typeEnum() != CustomerFilterType.SORT
        }
    }

    val ext = LocalEmoKartExtendedColors.current
    val chipShape = RoundedCornerShape(20.dp)
    val chipBorder = FilterChipDefaults.filterChipBorder(
        enabled = true,
        selected = false,
        borderColor = ext.chipBorder,
        selectedBorderColor = MaterialTheme.colorScheme.primary,
        borderWidth = 1.2.dp,
        selectedBorderWidth = 1.5.dp
    )

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("customer_quick_filter_bar"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item(key = "all_filters_trigger") {
            FilterChip(
                selected = activeCount > 0,
                onClick = onOpenFilterSheet,
                shape = chipShape,
                border = chipBorder,
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = "Open all filters",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Filters", fontWeight = FontWeight.SemiBold)
                        if (activeCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    "$activeCount",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag("customer_open_filters_button")
            )
        }

        if (activeCount > 0) {
            item(key = "clear_all_filters") {
                FilterChip(
                    selected = false,
                    onClick = onClearAll,
                    shape = chipShape,
                    border = chipBorder,
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear all filters",
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = { Text("Clear") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.testTag("customer_clear_filters_chip")
                )
            }
        }

        items(pinnedOptions, key = { it.id }) { option ->
            val isSelected = if (option.typeEnum() == CustomerFilterType.SORT) {
                sortOption == ProductSortOption.fromRaw(option.stringValue)
            } else {
                option.id in activeFilters.activeOptionIds
            }
            val iconTint = when (option.typeEnum()) {
                CustomerFilterType.RATING_MIN -> ext.starGold
                CustomerFilterType.MIN_DISCOUNT -> ext.nonVegRed
                CustomerFilterType.DIETARY -> ext.vegGreen
                else -> MaterialTheme.colorScheme.primary
            }
            FilterChip(
                selected = isSelected,
                onClick = { onToggleOption(option) },
                shape = chipShape,
                border = chipBorder,
                leadingIcon = {
                    Icon(
                        filterTypeIcon(option.typeEnum()),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(15.dp)
                    )
                },
                label = { Text(option.label) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedLeadingIconColor = iconTint
                ),
                modifier = Modifier.testTag("customer_filter_chip_${option.id}")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomerFilterBottomSheet(
    config: CustomerFilterConfig,
    activeFilters: CustomerActiveFilters,
    sortOption: ProductSortOption,
    matchingProductsCount: Int,
    onApply: (CustomerActiveFilters, ProductSortOption) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftFilters by remember(activeFilters) { mutableStateOf(activeFilters) }
    var draftSort by remember(sortOption) { mutableStateOf(sortOption) }

    val customNonSortOptions = remember(config) {
        config.orderedEnabledOptions().filter { it.typeEnum() != CustomerFilterType.SORT }
    }
    val sliderCap = config.maxPriceSliderCap.coerceIn(100.0, 50000.0).toFloat()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Filter & Sort",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close filters")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Sort By Section
                if (config.showSortSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Sort By",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProductSortOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = draftSort == opt,
                                    onClick = { draftSort = opt },
                                    label = { Text(opt.label) },
                                    modifier = Modifier.testTag("filter_sheet_sort_${opt.name}")
                                )
                            }
                        }
                    }
                }

                // 2. Quick Toggles (Dietary, Offers, Fast Prep)
                if (config.showDietarySection || config.showOffersOnlyToggle || config.showFastDeliveryToggle) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Store & Deal Preferences",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (config.showDietarySection) {
                            FilterToggleRow(
                                icon = Icons.Rounded.Eco,
                                iconTint = ZomatoEmerald,
                                title = "Pure Veg Stores Only",
                                subtitle = "Show only vegetarian kitchens & restaurants",
                                checked = draftFilters.pureVegStoresOnly,
                                onCheckedChange = { draftFilters = draftFilters.copy(pureVegStoresOnly = it) },
                                testTag = "filter_sheet_pure_veg_switch"
                            )
                        }
                        if (config.showOffersOnlyToggle) {
                            FilterToggleRow(
                                icon = Icons.Rounded.LocalOffer,
                                iconTint = com.example.ui.theme.LocalEmoKartExtendedColors.current.amberText,
                                title = "Great Offers & Discounts",
                                subtitle = "Show items with active discounts off MRP",
                                checked = draftFilters.offersOnly,
                                onCheckedChange = { draftFilters = draftFilters.copy(offersOnly = it) },
                                testTag = "filter_sheet_offers_switch"
                            )
                        }
                        if (config.showFastDeliveryToggle) {
                            FilterToggleRow(
                                icon = Icons.Rounded.Bolt,
                                iconTint = MaterialTheme.colorScheme.tertiary,
                                title = "Fast Prep (≤ 25 mins)",
                                subtitle = "Kitchens with quick default prep times",
                                checked = draftFilters.fastPrepOnly,
                                onCheckedChange = { draftFilters = draftFilters.copy(fastPrepOnly = it) },
                                testTag = "filter_sheet_fast_prep_switch"
                            )
                        }
                    }
                }

                // 3. Rating Section
                if (config.showRatingSection) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Minimum Rating",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val ratingPresets = listOf<Pair<String, Double?>>(
                                "Any" to null,
                                "3.5★+" to 3.5,
                                "4.0★+" to 4.0,
                                "4.5★+" to 4.5
                            )
                            ratingPresets.forEach { (label, ratingVal) ->
                                FilterChip(
                                    selected = draftFilters.minRating == ratingVal,
                                    onClick = { draftFilters = draftFilters.copy(minRating = ratingVal) },
                                    leadingIcon = if (ratingVal != null) {
                                        { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                    } else null,
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("filter_sheet_rating_${ratingVal ?: "any"}")
                                )
                            }
                        }
                    }
                }

                // 4. Price Budget Section
                if (config.showPriceRangeSection) {
                    val currentCap = (draftFilters.maxPrice?.toFloat() ?: sliderCap).coerceIn(50f, sliderCap)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Max Item Price",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (draftFilters.maxPrice == null) "Any Price"
                                else "Up to ₹${draftFilters.maxPrice?.roundToInt()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = currentCap,
                            onValueChange = { v ->
                                val rounded = ((v / 25f).roundToInt() * 25).coerceIn(50, sliderCap.toInt()).toDouble()
                                draftFilters = draftFilters.copy(
                                    maxPrice = if (rounded >= sliderCap.toDouble()) null else rounded
                                )
                            },
                            valueRange = 50f..sliderCap,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("filter_sheet_price_slider")
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val presets = listOf(null, 150.0, 250.0, 400.0, 600.0)
                                .filter { it == null || it <= config.maxPriceSliderCap }
                            presets.forEach { cap ->
                                FilterChip(
                                    selected = draftFilters.maxPrice == cap,
                                    onClick = { draftFilters = draftFilters.copy(maxPrice = cap) },
                                    label = { Text(if (cap == null) "Any" else "Under ₹${cap.toInt()}") }
                                )
                            }
                        }
                    }
                }

                // 5. Admin-Configured Custom Filter Chips
                if (customNonSortOptions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Curated Filters",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            customNonSortOptions.forEach { opt ->
                                val selected = opt.id in draftFilters.activeOptionIds
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) {
                                            draftFilters.activeOptionIds - opt.id
                                        } else {
                                            draftFilters.activeOptionIds + opt.id
                                        }
                                        draftFilters = draftFilters.copy(activeOptionIds = next)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            filterTypeIcon(opt.typeEnum()),
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = { Text(opt.label) },
                                    modifier = Modifier.testTag("filter_sheet_custom_${opt.id}")
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onClearAll()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("filter_sheet_reset_button")
                ) {
                    Text("Reset All")
                }
                Button(
                    onClick = {
                        onApply(draftFilters, draftSort)
                        onDismiss()
                    },
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier
                        .weight(1.6f)
                        .testTag("filter_sheet_apply_button")
                ) {
                    Text("Apply Filters ($matchingProductsCount)")
                }
            }
        }
    }
}

@Composable
private fun FilterToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
