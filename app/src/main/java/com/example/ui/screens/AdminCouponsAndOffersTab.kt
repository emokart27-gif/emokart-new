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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CatalogCategory
import com.example.model.CouponOffer
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCouponsAndOffersTab(
    vm: EmoKartViewModel,
    coupons: List<CouponOffer>,
    categories: List<CatalogCategory>
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, ACTIVE, INACTIVE, LOCATION
    var editingCoupon by remember { mutableStateOf<CouponOffer?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CouponOffer?>(null) }

    val activeCount = remember(coupons) { coupons.count { it.active } }
    val locationTargetedCount = remember(coupons) { coupons.count { it.locationScope != "ALL" } }
    val totalRedemptions = remember(coupons) { coupons.sumOf { it.usedCount } }

    val filtered = remember(coupons, searchQuery, filterMode) {
        val q = searchQuery.trim().lowercase()
        coupons.filter { c ->
            val matchesFilter = when (filterMode) {
                "ACTIVE" -> c.active
                "INACTIVE" -> !c.active
                "LOCATION" -> c.locationScope != "ALL"
                else -> true
            }
            val matchesQuery = q.isBlank() ||
                c.code.lowercase().contains(q) ||
                c.title.lowercase().contains(q) ||
                c.targetPinCodes.any { it.contains(q) } ||
                c.targetCityAreas.any { it.lowercase().contains(q) }
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Coupons, Offers & Location Discounts",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Create pan-India or PIN/City-specific offers. Customers see eligible offers and apply them at checkout.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        editingCoupon = null
                        showCreateDialog = true
                    },
                    modifier = Modifier.testTag("admin_create_coupon_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Create")
                }
            }
        }

        // KPI Summary Strip
        item {
            val ext = com.example.ui.theme.LocalEmoKartExtendedColors.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CouponKpiCard("Total", "${coupons.size}", MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                CouponKpiCard("Active", "$activeCount", ext.statusSuccess, Modifier.weight(1f))
                CouponKpiCard("Location", "$locationTargetedCount", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                CouponKpiCard("Uses", "$totalRedemptions", ext.statusWarning, Modifier.weight(1f))
            }
        }

        // Search & Filter Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_coupon_search_input"),
                    placeholder = { Text("Search code, title, PIN code or city...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ALL" to "All (${coupons.size})",
                        "ACTIVE" to "Active ($activeCount)",
                        "INACTIVE" to "Paused (${coupons.size - activeCount})",
                        "LOCATION" to "Location-Based ($locationTargetedCount)"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("admin_coupon_filter_$key")
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            if (coupons.isEmpty()) "No coupons created yet" else "No matching coupons",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Tap 'Create' to launch a location-based or all-India discount coupon for Aaharee users.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { coupon ->
                AdminCouponCard(
                    coupon = coupon,
                    onToggleActive = { active -> vm.adminToggleCouponActive(coupon.id, active) },
                    onEdit = {
                        editingCoupon = coupon
                        showCreateDialog = true
                    },
                    onDelete = { pendingDelete = coupon }
                )
            }
        }
    }

    if (showCreateDialog) {
        AdminCouponEditorDialog(
            existing = editingCoupon,
            categories = categories,
            onDismiss = { showCreateDialog = false },
            onSave = { code, title, desc, type, value, maxDisc, minOrder, scope, pinsCsv, areasCsv, catCode, usageLimit, expiryDays, active, badge ->
                vm.adminSaveCouponOffer(
                    existingId = editingCoupon?.id,
                    code = code,
                    title = title,
                    description = desc,
                    discountType = type,
                    discountValue = value,
                    maxDiscountAmount = maxDisc,
                    minOrderAmount = minOrder,
                    locationScope = scope,
                    targetPinCodesCsv = pinsCsv,
                    targetCityAreasCsv = areasCsv,
                    applicableCategoryCode = catCode,
                    usageLimit = usageLimit,
                    expiresInDays = expiryDays,
                    active = active,
                    badgeText = badge
                )
                showCreateDialog = false
            }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete Coupon '${target.code}'?") },
            text = { Text("Customers will no longer see or be able to apply this coupon at checkout. Historical orders remain unchanged.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.adminDeleteCouponOffer(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("admin_confirm_delete_coupon")
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CouponKpiCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCouponCard(
    coupon: CouponOffer,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isExpired = coupon.isExpired()
    val statusColor = when {
        isExpired -> MaterialTheme.colorScheme.error
        coupon.active -> ZomatoEmerald
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_coupon_card_${coupon.code}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (coupon.active) ZomatoEmerald.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            coupon.code,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ZomatoEmerald.copy(alpha = 0.14f)
                    ) {
                        Text(
                            coupon.headlineBenefit(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ZomatoEmerald
                        )
                    }
                }
                Switch(
                    checked = coupon.active,
                    onCheckedChange = onToggleActive,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ZomatoEmerald),
                    modifier = Modifier.testTag("admin_coupon_toggle_${coupon.code}")
                )
            }

            Text(coupon.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!coupon.description.isNullOrBlank()) {
                Text(coupon.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(3.dp))
                        Text(coupon.locationSummary(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (coupon.minOrderAmount > 0.0) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            "Min ${FormatUtils.inr(coupon.minOrderAmount)}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (coupon.maxDiscountAmount > 0.0 && coupon.discountType == "PERCENTAGE") {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            "Cap ${FormatUtils.inr(coupon.maxDiscountAmount)}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (!coupon.applicableCategoryCode.isNullOrBlank()) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text(
                            "Category: ${coupon.applicableCategoryCode}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(8.dp), color = statusColor.copy(alpha = 0.12f)) {
                    Text(
                        when {
                            isExpired -> "EXPIRED"
                            coupon.usageLimit > 0 -> "Used ${coupon.usedCount}/${coupon.usageLimit}"
                            else -> "Used ${coupon.usedCount} • Unlimited"
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("admin_edit_coupon_${coupon.code}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit")
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("admin_delete_coupon_${coupon.code}")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Coupon", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminCouponEditorDialog(
    existing: CouponOffer?,
    categories: List<CatalogCategory>,
    onDismiss: () -> Unit,
    onSave: (
        code: String,
        title: String,
        description: String?,
        discountType: String,
        discountValue: Double,
        maxDiscountAmount: Double,
        minOrderAmount: Double,
        locationScope: String,
        targetPinCodesCsv: String,
        targetCityAreasCsv: String,
        applicableCategoryCode: String?,
        usageLimit: Int,
        expiresInDays: Int?,
        active: Boolean,
        badgeText: String?
    ) -> Unit
) {
    var code by remember(existing) { mutableStateOf(existing?.code ?: "") }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var description by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var badgeText by remember(existing) { mutableStateOf(existing?.badgeText ?: "") }
    var discountType by remember(existing) { mutableStateOf(existing?.discountType ?: "PERCENTAGE") }
    var discountValue by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.discountValue > 0.0) existing.discountValue.toInt().toString() else "20"
        )
    }
    var maxDiscount by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.maxDiscountAmount > 0.0) existing.maxDiscountAmount.toInt().toString() else "100"
        )
    }
    var minOrder by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.minOrderAmount > 0.0) existing.minOrderAmount.toInt().toString() else "199"
        )
    }
    var locationScope by remember(existing) { mutableStateOf(existing?.locationScope ?: "ALL") }
    var pinCodesCsv by remember(existing) { mutableStateOf(existing?.targetPinCodes?.joinToString(", ") ?: "") }
    var cityAreasCsv by remember(existing) { mutableStateOf(existing?.targetCityAreas?.joinToString(", ") ?: "") }
    var selectedCategory by remember(existing) { mutableStateOf(existing?.applicableCategoryCode ?: "ALL") }
    var usageLimitText by remember(existing) { mutableStateOf(existing?.usageLimit?.takeIf { it > 0 }?.toString() ?: "") }
    var expiryDaysText by remember(existing) { mutableStateOf("") }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create Coupon / Offer" else "Edit Coupon '${existing.code}'") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(24) },
                    label = { Text("Coupon Code * (e.g. WELCOME50)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("coupon_editor_code")
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Offer Headline * (e.g. Mumbai Monsoon Feast)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("coupon_editor_title")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Offer Details (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = badgeText,
                    onValueChange = { badgeText = it.take(40) },
                    label = { Text("Highlight Badge (e.g. FESTIVE DEAL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Discount Type", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "PERCENTAGE" to "% Off",
                        "FLAT" to "Flat ₹ Off",
                        "FREE_DELIVERY" to "Free Delivery"
                    ).forEach { (typeKey, label) ->
                        FilterChip(
                            selected = discountType == typeKey,
                            onClick = { discountType = typeKey },
                            label = { Text(label) }
                        )
                    }
                }

                if (discountType != "FREE_DELIVERY") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = discountValue,
                            onValueChange = { discountValue = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(if (discountType == "PERCENTAGE") "Discount %" else "Flat ₹ Off") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("coupon_editor_value")
                        )
                        if (discountType == "PERCENTAGE") {
                            OutlinedTextField(
                                value = maxDiscount,
                                onValueChange = { maxDiscount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Max Cap ₹") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minOrder,
                        onValueChange = { minOrder = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Min Order ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = usageLimitText,
                        onValueChange = { usageLimitText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Usage Limit (0=∞)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Location Targeting", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ALL" to "All Locations",
                        "PIN_CODES" to "Specific PIN Codes",
                        "CITY_AREA" to "City / Locality"
                    ).forEach { (scopeKey, label) ->
                        FilterChip(
                            selected = locationScope == scopeKey,
                            onClick = { locationScope = scopeKey },
                            label = { Text(label) },
                            modifier = Modifier.testTag("coupon_scope_$scopeKey")
                        )
                    }
                }

                if (locationScope == "PIN_CODES") {
                    OutlinedTextField(
                        value = pinCodesCsv,
                        onValueChange = { pinCodesCsv = it },
                        label = { Text("6-Digit Indian PIN Codes (comma-separated)") },
                        placeholder = { Text("e.g. 400001, 751001, 560001") },
                        modifier = Modifier.fillMaxWidth().testTag("coupon_editor_pins")
                    )
                } else if (locationScope == "CITY_AREA") {
                    OutlinedTextField(
                        value = cityAreasCsv,
                        onValueChange = { cityAreasCsv = it },
                        label = { Text("City / Area Names (comma-separated)") },
                        placeholder = { Text("e.g. Mumbai, Bhubaneswar, Fort") },
                        modifier = Modifier.fillMaxWidth().testTag("coupon_editor_areas")
                    )
                }

                if (categories.isNotEmpty()) {
                    Text("Applicable Category (Optional)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(
                            selected = selectedCategory == "ALL",
                            onClick = { selectedCategory = "ALL" },
                            label = { Text("All Categories") }
                        )
                        categories.filter { it.active }.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat.code,
                                onClick = { selectedCategory = cat.code },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = expiryDaysText,
                    onValueChange = { expiryDaysText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Valid for Days (blank = no expiry)") },
                    placeholder = { Text("e.g. 30") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Coupon Active", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Switch(checked = active, onCheckedChange = { active = it })
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanCode = code.trim().uppercase()
                    val cleanTitle = title.trim()
                    val valueNum = discountValue.toDoubleOrNull() ?: 0.0
                    val maxCapNum = maxDiscount.toDoubleOrNull() ?: 0.0
                    val minOrdNum = minOrder.toDoubleOrNull() ?: 0.0
                    val limitNum = usageLimitText.toIntOrNull() ?: 0
                    val expDays = expiryDaysText.toIntOrNull()

                    when {
                        cleanCode.length !in 3..24 -> errorMsg = "Coupon code must be 3–24 letters/numbers."
                        cleanTitle.length < 2 -> errorMsg = "Offer headline is required."
                        discountType == "PERCENTAGE" && (valueNum <= 0.0 || valueNum > 100.0) ->
                            errorMsg = "Percentage must be between 1 and 100."
                        discountType == "FLAT" && valueNum <= 0.0 ->
                            errorMsg = "Flat discount amount must be greater than ₹0."
                        locationScope == "PIN_CODES" && pinCodesCsv.split(",").none { FormatUtils.isValidIndianPin(it.trim()) } ->
                            errorMsg = "Enter at least one valid 6-digit Indian PIN code."
                        locationScope == "CITY_AREA" && cityAreasCsv.trim().length < 2 ->
                            errorMsg = "Enter at least one city or locality name."
                        else -> {
                            errorMsg = null
                            onSave(
                                cleanCode,
                                cleanTitle,
                                description.takeIf { it.isNotBlank() },
                                discountType,
                                if (discountType == "FREE_DELIVERY") 0.0 else valueNum,
                                maxCapNum,
                                minOrdNum,
                                locationScope,
                                pinCodesCsv,
                                cityAreasCsv,
                                selectedCategory.takeIf { it != "ALL" },
                                limitNum,
                                expDays,
                                active,
                                badgeText.takeIf { it.isNotBlank() }
                            )
                        }
                    }
                },
                modifier = Modifier.testTag("coupon_editor_save_button")
            ) {
                Text(if (existing == null) "Create Coupon" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
