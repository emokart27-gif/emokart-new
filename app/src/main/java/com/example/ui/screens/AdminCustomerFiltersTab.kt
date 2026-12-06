package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CatalogCategory
import com.example.model.CustomerActiveFilters
import com.example.model.CustomerFilterConfig
import com.example.model.CustomerFilterOption
import com.example.model.CustomerFilterType
import com.example.model.ProductSortOption
import com.example.model.StoreCategory
import com.example.viewmodel.EmoKartViewModel
import java.util.UUID

@Composable
fun AdminCustomerFiltersTab(
    vm: EmoKartViewModel,
    config: CustomerFilterConfig,
    categories: List<CatalogCategory>
) {
    var filtersBarEnabled by remember { mutableStateOf(config.filtersBarEnabled) }
    var showSortSection by remember { mutableStateOf(config.showSortSection) }
    var showDietarySection by remember { mutableStateOf(config.showDietarySection) }
    var showPriceRangeSection by remember { mutableStateOf(config.showPriceRangeSection) }
    var showRatingSection by remember { mutableStateOf(config.showRatingSection) }
    var showOffersOnlyToggle by remember { mutableStateOf(config.showOffersOnlyToggle) }
    var showFastDeliveryToggle by remember { mutableStateOf(config.showFastDeliveryToggle) }
    var maxPriceCapText by remember { mutableStateOf(config.maxPriceSliderCap.toInt().toString()) }
    var options by remember { mutableStateOf(config.customOptions.sortedBy { it.sortOrder }) }

    var editingOption by remember { mutableStateOf<CustomerFilterOption?>(null) }
    var showAddOptionDialog by remember { mutableStateOf(false) }

    LaunchedEffect(config) {
        filtersBarEnabled = config.filtersBarEnabled
        showSortSection = config.showSortSection
        showDietarySection = config.showDietarySection
        showPriceRangeSection = config.showPriceRangeSection
        showRatingSection = config.showRatingSection
        showOffersOnlyToggle = config.showOffersOnlyToggle
        showFastDeliveryToggle = config.showFastDeliveryToggle
        maxPriceCapText = config.maxPriceSliderCap.toInt().toString()
        options = config.customOptions.sortedBy { it.sortOrder }
    }

    val draftConfig = remember(
        filtersBarEnabled,
        showSortSection,
        showDietarySection,
        showPriceRangeSection,
        showRatingSection,
        showOffersOnlyToggle,
        showFastDeliveryToggle,
        maxPriceCapText,
        options
    ) {
        CustomerFilterConfig(
            filtersBarEnabled = filtersBarEnabled,
            showSortSection = showSortSection,
            showDietarySection = showDietarySection,
            showPriceRangeSection = showPriceRangeSection,
            showRatingSection = showRatingSection,
            showOffersOnlyToggle = showOffersOnlyToggle,
            showFastDeliveryToggle = showFastDeliveryToggle,
            maxPriceSliderCap = (maxPriceCapText.toDoubleOrNull() ?: 1000.0).coerceIn(100.0, 50000.0),
            customOptions = options.mapIndexed { idx, opt -> opt.copy(sortOrder = idx) }
        )
    }

    val availableCategories = remember(categories) {
        val base = StoreCategory.entries.map { it.name to it.label }.toMutableList()
        categories.forEach { cat ->
            if (base.none { it.first.equals(cat.code, ignoreCase = true) }) {
                base.add(cat.code to cat.name)
            }
        }
        base
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Customer Filter Bar Preview
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                "Live Customer Filter Bar Preview",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (draftConfig.filtersBarEnabled) {
                                    "${draftConfig.pinnedQuickOptions().size} pinned quick chips • ${draftConfig.orderedEnabledOptions().size} total active chips"
                                } else {
                                    "Customer filter bar is currently hidden"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (draftConfig.filtersBarEnabled) {
                        CustomerQuickFilterBar(
                            config = draftConfig,
                            activeFilters = CustomerActiveFilters(),
                            sortOption = ProductSortOption.RECOMMENDED,
                            onOpenFilterSheet = {},
                            onToggleOption = {},
                            onClearAll = {}
                        )
                    }
                }
            }
        }

        // Section Visibility & Global Filter Controls
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Customer Filter Controls & Sections",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Choose which filter sections and controls are visible in the Customer app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AdminFilterSwitchRow(
                        title = "Enable Customer Filters Bar",
                        subtitle = "Master switch for customer quick filters & filter bottom sheet",
                        checked = filtersBarEnabled,
                        onCheckedChange = { filtersBarEnabled = it },
                        testTag = "admin_filter_master_switch"
                    )
                    HorizontalDivider()
                    AdminFilterSwitchRow(
                        title = "Sort By Options",
                        subtitle = "Recommended, Top Rated, Price Low/High, Best Discounts, Fastest Prep",
                        checked = showSortSection,
                        onCheckedChange = { showSortSection = it },
                        testTag = "admin_filter_sort_switch"
                    )
                    AdminFilterSwitchRow(
                        title = "Dietary Filters (Veg / Non-Veg / Pure Veg)",
                        subtitle = "Veg & Non-Veg item toggles and Pure Veg store filter",
                        checked = showDietarySection,
                        onCheckedChange = { showDietarySection = it },
                        testTag = "admin_filter_dietary_switch"
                    )
                    AdminFilterSwitchRow(
                        title = "Minimum Rating Filter",
                        subtitle = "3.5★+, 4.0★+, and 4.5★+ rating filters",
                        checked = showRatingSection,
                        onCheckedChange = { showRatingSection = it },
                        testTag = "admin_filter_rating_switch"
                    )
                    AdminFilterSwitchRow(
                        title = "Price Budget Slider & Presets",
                        subtitle = "Allows customers to filter by maximum dish price",
                        checked = showPriceRangeSection,
                        onCheckedChange = { showPriceRangeSection = it },
                        testTag = "admin_filter_price_switch"
                    )
                    AdminFilterSwitchRow(
                        title = "Great Offers / Discounts Toggle",
                        subtitle = "Filter items with discounts off MRP",
                        checked = showOffersOnlyToggle,
                        onCheckedChange = { showOffersOnlyToggle = it },
                        testTag = "admin_filter_offers_switch"
                    )
                    AdminFilterSwitchRow(
                        title = "Fast Prep / Express Delivery Toggle",
                        subtitle = "Filter stores with prep time ≤ 25 mins",
                        checked = showFastDeliveryToggle,
                        onCheckedChange = { showFastDeliveryToggle = it },
                        testTag = "admin_filter_fast_prep_switch"
                    )

                    OutlinedTextField(
                        value = maxPriceCapText,
                        onValueChange = { maxPriceCapText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Max Price Slider Cap (₹100 – ₹50,000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_filter_price_cap_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val parsedCap = maxPriceCapText.toDoubleOrNull()
                                if (parsedCap == null || parsedCap < 100.0 || parsedCap > 50000.0) {
                                    vm.showMessage("Max price cap must be between ₹100 and ₹50,000", isError = true)
                                } else {
                                    vm.adminSaveCustomerFilterConfig(draftConfig)
                                }
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("admin_save_customer_filters_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save & Publish Live")
                        }
                        OutlinedButton(
                            onClick = {
                                val defaults = CustomerFilterConfig()
                                filtersBarEnabled = defaults.filtersBarEnabled
                                showSortSection = defaults.showSortSection
                                showDietarySection = defaults.showDietarySection
                                showPriceRangeSection = defaults.showPriceRangeSection
                                showRatingSection = defaults.showRatingSection
                                showOffersOnlyToggle = defaults.showOffersOnlyToggle
                                showFastDeliveryToggle = defaults.showFastDeliveryToggle
                                maxPriceCapText = defaults.maxPriceSliderCap.toInt().toString()
                                options = defaults.customOptions
                                vm.adminSaveCustomerFilterConfig(defaults)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_reset_customer_filters_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Defaults")
                        }
                    }
                }
            }
        }

        // Custom Filter Chips Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Custom Filter Chips (${options.size}/30)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Create, edit, pin, reorder, or toggle filter chips shown to customers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddOptionDialog = true },
                    enabled = options.size < 30,
                    modifier = Modifier.testTag("admin_add_filter_option_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Chip")
                }
            }
        }

        if (options.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No custom filter chips configured. Tap 'Add Chip' or 'Defaults' above.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        itemsIndexed(options, key = { _, opt -> opt.id }) { index, opt ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (opt.enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                filterTypeIcon(opt.typeEnum()),
                                contentDescription = null,
                                tint = if (opt.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    opt.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${opt.ruleSummary()} • ${if (opt.pinned) "Pinned to Quick Bar" else "Inside Filter Sheet"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = opt.enabled,
                            onCheckedChange = { checked ->
                                options = options.map { if (it.id == opt.id) it.copy(enabled = checked) else it }
                            },
                            modifier = Modifier.testTag("admin_toggle_filter_${opt.id}")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutable = options.toMutableList()
                                        val moved = mutable.removeAt(index)
                                        mutable.add(index - 1, moved)
                                        options = mutable.mapIndexed { i, item -> item.copy(sortOrder = i) }
                                    }
                                },
                                enabled = index > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                onClick = {
                                    if (index < options.lastIndex) {
                                        val mutable = options.toMutableList()
                                        val moved = mutable.removeAt(index)
                                        mutable.add(index + 1, moved)
                                        options = mutable.mapIndexed { i, item -> item.copy(sortOrder = i) }
                                    }
                                },
                                enabled = index < options.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                            }
                            FilterChip(
                                selected = opt.pinned,
                                onClick = {
                                    options = options.map { if (it.id == opt.id) it.copy(pinned = !it.pinned) else it }
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text(if (opt.pinned) "Pinned" else "Pin") }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { editingOption = opt },
                                modifier = Modifier.testTag("admin_edit_filter_${opt.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit filter chip")
                            }
                            IconButton(
                                onClick = {
                                    options = options.filterNot { it.id == opt.id }
                                        .mapIndexed { i, item -> item.copy(sortOrder = i) }
                                },
                                modifier = Modifier.testTag("admin_delete_filter_${opt.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete filter chip",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddOptionDialog) {
        AdminFilterOptionEditorDialog(
            initial = null,
            availableCategories = availableCategories,
            onDismiss = { showAddOptionDialog = false },
            onSave = { newOpt ->
                val updatedList = (options + newOpt.copy(sortOrder = options.size))
                    .mapIndexed { i, item -> item.copy(sortOrder = i) }
                options = updatedList
                showAddOptionDialog = false
                vm.adminSaveCustomerFilterConfig(draftConfig.copy(customOptions = updatedList))
            }
        )
    }

    editingOption?.let { current ->
        AdminFilterOptionEditorDialog(
            initial = current,
            availableCategories = availableCategories,
            onDismiss = { editingOption = null },
            onSave = { updated ->
                val updatedList = options.map { if (it.id == current.id) updated else it }
                    .mapIndexed { i, item -> item.copy(sortOrder = i) }
                options = updatedList
                editingOption = null
                vm.adminSaveCustomerFilterConfig(draftConfig.copy(customOptions = updatedList))
            }
        )
    }
}

@Composable
private fun AdminFilterSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminFilterOptionEditorDialog(
    initial: CustomerFilterOption?,
    availableCategories: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSave: (CustomerFilterOption) -> Unit
) {
    var label by remember(initial) { mutableStateOf(initial?.label.orEmpty()) }
    var selectedType by remember(initial) { mutableStateOf(initial?.typeEnum() ?: CustomerFilterType.MAX_PRICE) }
    var stringValue by remember(initial) { mutableStateOf(initial?.stringValue.orEmpty()) }
    var numericText by remember(initial) {
        mutableStateOf(
            if (initial != null && initial.numericValue > 0.0) {
                if (initial.numericValue % 1.0 == 0.0) initial.numericValue.toInt().toString()
                else initial.numericValue.toString()
            } else ""
        )
    }
    var enabled by remember(initial) { mutableStateOf(initial?.enabled ?: true) }
    var pinned by remember(initial) { mutableStateOf(initial?.pinned ?: true) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Customer Filter Chip" else "Edit Filter Chip") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; errorText = null },
                    label = { Text("Chip Label (shown to customers)") },
                    placeholder = { Text("e.g., Under ₹199, Biryani, 4.5★+") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_filter_label_input")
                )

                Text("Filter Rule Type:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CustomerFilterType.entries.forEach { ft ->
                        FilterChip(
                            selected = selectedType == ft,
                            onClick = {
                                selectedType = ft
                                errorText = null
                                when (ft) {
                                    CustomerFilterType.DIETARY -> if (stringValue.isBlank()) stringValue = "PURE_VEG"
                                    CustomerFilterType.SORT -> if (stringValue.isBlank()) stringValue = ProductSortOption.PRICE_LOW_TO_HIGH.name
                                    CustomerFilterType.CATEGORY -> if (stringValue.isBlank()) stringValue = availableCategories.firstOrNull()?.first ?: "FOOD"
                                    else -> Unit
                                }
                            },
                            label = { Text(ft.label) }
                        )
                    }
                }

                when (selectedType) {
                    CustomerFilterType.RATING_MIN,
                    CustomerFilterType.MAX_PRICE,
                    CustomerFilterType.MIN_PRICE,
                    CustomerFilterType.MIN_DISCOUNT,
                    CustomerFilterType.MAX_PREP_TIME -> {
                        OutlinedTextField(
                            value = numericText,
                            onValueChange = { numericText = it.filter { ch -> ch.isDigit() || ch == '.' }; errorText = null },
                            label = { Text(selectedType.label) },
                            placeholder = { Text(selectedType.valueHint) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_filter_numeric_input")
                        )
                    }

                    CustomerFilterType.DIETARY -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("PURE_VEG" to "Pure Veg Stores", "VEG" to "Veg Items", "NON_VEG" to "Non-Veg Items")
                                .forEach { (code, title) ->
                                    FilterChip(
                                        selected = stringValue.equals(code, ignoreCase = true),
                                        onClick = { stringValue = code },
                                        label = { Text(title) }
                                    )
                                }
                        }
                    }

                    CustomerFilterType.SORT -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProductSortOption.entries.forEach { opt ->
                                FilterChip(
                                    selected = stringValue.equals(opt.name, ignoreCase = true),
                                    onClick = { stringValue = opt.name },
                                    label = { Text(opt.label) }
                                )
                            }
                        }
                    }

                    CustomerFilterType.CATEGORY -> {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            availableCategories.forEach { (code, catLabel) ->
                                FilterChip(
                                    selected = stringValue.equals(code, ignoreCase = true),
                                    onClick = { stringValue = code },
                                    label = { Text(catLabel) }
                                )
                            }
                        }
                    }

                    CustomerFilterType.CUISINE_TAG -> {
                        OutlinedTextField(
                            value = stringValue,
                            onValueChange = { stringValue = it; errorText = null },
                            label = { Text("Cuisine or Keyword to Match") },
                            placeholder = { Text("e.g., Biryani, South Indian, Snacks") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_filter_keyword_input")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enabled for Customers")
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin to Quick Filter Bar")
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }

                if (!errorText.isNullOrBlank()) {
                    Text(
                        errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanLabel = label.trim()
                    if (cleanLabel.length < 2) {
                        errorText = "Please enter a label (at least 2 characters)."
                        return@Button
                    }
                    var numVal = 0.0
                    var strVal = stringValue.trim()
                    when (selectedType) {
                        CustomerFilterType.RATING_MIN -> {
                            val r = numericText.toDoubleOrNull()
                            if (r == null || r < 1.0 || r > 5.0) {
                                errorText = "Enter a valid rating between 1.0 and 5.0."
                                return@Button
                            }
                            numVal = r
                            strVal = ""
                        }
                        CustomerFilterType.MAX_PRICE, CustomerFilterType.MIN_PRICE -> {
                            val p = numericText.toDoubleOrNull()
                            if (p == null || p <= 0.0 || p > 50000.0) {
                                errorText = "Enter a valid price amount (₹1 – ₹50,000)."
                                return@Button
                            }
                            numVal = p
                            strVal = ""
                        }
                        CustomerFilterType.MIN_DISCOUNT -> {
                            val d = numericText.toDoubleOrNull()
                            if (d == null || d < 1.0 || d > 95.0) {
                                errorText = "Enter a discount percentage between 1 and 95."
                                return@Button
                            }
                            numVal = d
                            strVal = ""
                        }
                        CustomerFilterType.MAX_PREP_TIME -> {
                            val m = numericText.toDoubleOrNull()
                            if (m == null || m < 5.0 || m > 180.0) {
                                errorText = "Enter prep time between 5 and 180 minutes."
                                return@Button
                            }
                            numVal = m
                            strVal = ""
                        }
                        CustomerFilterType.CUISINE_TAG -> {
                            if (strVal.isBlank()) strVal = cleanLabel
                        }
                        CustomerFilterType.DIETARY -> {
                            if (strVal.isBlank()) strVal = "PURE_VEG"
                        }
                        CustomerFilterType.SORT -> {
                            if (strVal.isBlank()) strVal = ProductSortOption.PRICE_LOW_TO_HIGH.name
                        }
                        CustomerFilterType.CATEGORY -> {
                            if (strVal.isBlank()) strVal = availableCategories.firstOrNull()?.first ?: "FOOD"
                        }
                    }

                    val optId = initial?.id ?: "flt_${UUID.randomUUID().toString().replace("-", "").take(10)}"
                    onSave(
                        CustomerFilterOption(
                            id = optId,
                            label = cleanLabel.take(40),
                            filterType = selectedType.name,
                            stringValue = strVal.take(60),
                            numericValue = numVal,
                            enabled = enabled,
                            pinned = pinned,
                            sortOrder = initial?.sortOrder ?: 0
                        )
                    )
                },
                modifier = Modifier.testTag("admin_save_filter_chip_button")
            ) {
                Text("Save Chip")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
