package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.model.OrderStatus
import com.example.model.Product
import com.example.model.ProductAddon
import com.example.model.StoreCategory
import com.example.model.Vendor
import com.example.model.VendorDashboardMetricsCalculator
import com.example.model.VendorOrderStateMachine
import com.example.model.VendorScheduleUtils
import com.example.model.WithdrawalRequest
import com.example.ui.components.DietaryTypeBadge
import com.example.ui.components.OrderPrepTimePickerDialog
import com.example.ui.components.ProductOrVendorImage
import com.example.ui.components.VendorScheduleAndPrepDialog
import com.example.ui.theme.AahareeControlDefaults
import com.example.ui.theme.ZomatoAmber
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.util.ImageUtils
import com.example.viewmodel.EmoKartViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendorDashboardQueueTab(
    vm: EmoKartViewModel,
    vendor: Vendor?,
    orders: List<Order>,
    withdrawals: List<WithdrawalRequest>,
    defaultPackagingCharge: Double = 0.0,
    onOpenChat: (Order) -> Unit,
    onFlagDispute: (orderId: String) -> Unit
) {
    val metrics = remember(vendor, orders, withdrawals) {
        VendorDashboardMetricsCalculator.compute(vendor, orders, withdrawals)
    }

    var queueFilter by remember { mutableStateOf("ACTIVE") }
    var showPauseDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var prepTimeOrderTarget by remember { mutableStateOf<Order?>(null) }
    var pauseReasonInput by remember(vendor?.pauseReason) {
        mutableStateOf(vendor?.pauseReason ?: "High kitchen volume")
    }
    var cancelOrderTarget by remember { mutableStateOf<Order?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val filteredOrders = remember(orders, queueFilter) {
        when (queueFilter) {
            "ACTIVE" -> orders.filter {
                it.status in setOf("PLACED", "ACCEPTED", "PREPARING", "READY_FOR_PICKUP", "DRIVER_ASSIGNED", "REACHED_SHOP", "PICKED_UP", "OUT_FOR_DELIVERY")
            }
            "DELIVERED" -> orders.filter { it.status == "DELIVERED" }
            "CLOSED" -> orders.filter { it.status in setOf("CANCELLED", "REFUNDED") }
            else -> orders
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live Storefront Status & Rush-Hour Controls
        if (vendor != null) {
            item {
                val isLocked = vendor.isAdminOverrideLocked()
                val effectivelyOpen = vendor.isEffectivelyOpen(nowMillis)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            isLocked && vendor.adminStatusOverride == "FORCE_CLOSED" -> MaterialTheme.colorScheme.errorContainer
                            effectivelyOpen -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.tertiaryContainer
                        }
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("vendor_dashboard_status_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(
                                        if (isLocked) Icons.Rounded.Lock else Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (effectivelyOpen) ZomatoEmerald else MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        vendor.storeAvailabilityLabel(nowMillis),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    "${vendor.effectiveOperatingHoursLabel()} • Radius: ${vendor.deliveryRadiusKm} km • Prep: ${vendor.defaultPrepTimeMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = vendor.active,
                                enabled = !isLocked,
                                onCheckedChange = { open -> vm.vendorToggleStoreOpen(vendor, open) },
                                modifier = Modifier.testTag("vendor_quick_open_switch")
                            )
                        }

                        if (isLocked) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Admin Override (${vendor.adminStatusOverride}) is active. Contact Platform Admin to release store status lock.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (vendor.ordersPaused) {
                                    Button(
                                        onClick = { vm.vendorTogglePauseOrders(vendor, false, null) },
                                        modifier = Modifier.weight(1f).testTag("vendor_resume_orders_button")
                                    ) {
                                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Resume Orders",
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { showPauseDialog = true },
                                        enabled = vendor.active,
                                        modifier = Modifier.weight(1f).testTag("vendor_pause_orders_button")
                                    ) {
                                        Icon(Icons.Rounded.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Pause Orders",
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = if (vendor.fssaiVerified) ZomatoEmerald else ZomatoAmber
                                        )
                                        Text(
                                            if (vendor.fssaiVerified) "FSSAI Verified" else "KYC Pending",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            if (vendor.ordersPaused && !vendor.pauseReason.isNullOrBlank()) {
                                Text(
                                    "Pause Reason: ${vendor.pauseReason}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Quick Automatic Schedule & Order Preparation Time controls
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = ZomatoEmerald
                                )
                                Text(
                                    text = "Prep Time: ${vendor.defaultPrepTimeMinutes} mins",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { showScheduleDialog = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("vendor_dashboard_schedule_button")
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (vendor.autoScheduleEnabled) "Schedule ✓" else "Set Schedule",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            VendorScheduleUtils.PREP_TIME_PRESETS.forEach { preset ->
                                val isSelected = vendor.defaultPrepTimeMinutes == preset
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { vm.vendorUpdateDefaultPrepTime(vendor, preset) },
                                    colors = AahareeControlDefaults.filterChipColors(),
                                    border = AahareeControlDefaults.filterChipBorder(selected = isSelected),
                                    label = {
                                        Text(
                                            "${preset}m",
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("vendor_dashboard_prep_$preset")
                                )
                            }
                        }
                    }
                }
            }

            // 1b. Quick Delivery Packaging Charges Setup Card for Vendor
            item {
                VendorPackagingChargesCard(
                    vm = vm,
                    vendor = vendor,
                    defaultPackagingCharge = defaultPackagingCharge
                )
            }
        }

        // 2. Top Daily Operations KPI Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Daily Operations KPIs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VendorKpiCard(
                        title = "Today's Orders",
                        value = "${metrics.todayOrdersCount}",
                        subtitle = "${metrics.activeQueueCount} live in queue",
                        modifier = Modifier.weight(1f).testTag("kpi_today_orders")
                    )
                    VendorKpiCard(
                        title = "Gross Sales",
                        value = FormatUtils.inr(metrics.todayGrossSales),
                        subtitle = "All-time: ${FormatUtils.inr(metrics.totalGrossSales)}",
                        modifier = Modifier.weight(1f).testTag("kpi_gross_sales")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VendorKpiCard(
                        title = "Net Payout",
                        value = FormatUtils.inr(metrics.totalNetPayout),
                        subtitle = "Pending: ${FormatUtils.inr(metrics.pendingSettlementAmount)}",
                        valueColor = ZomatoEmerald,
                        modifier = Modifier.weight(1f).testTag("kpi_net_payout")
                    )
                    VendorKpiCard(
                        title = "Avg Prep Time",
                        value = "${metrics.avgPrepTimeMinutes} min",
                        subtitle = "${metrics.totalDeliveredOrders} delivered",
                        modifier = Modifier.weight(1f).testTag("kpi_avg_prep")
                    )
                }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("kpi_customer_rating")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = ZomatoAmber, modifier = Modifier.size(22.dp))
                            Column {
                                Text("Customer Rating", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (metrics.customerRating > 0.0) "${metrics.customerRating} / 5.0 (${metrics.ratingCount} ratings)" else "No customer ratings yet",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            "Comm Deducted: -${FormatUtils.inr(metrics.totalCommissionDeducted)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 3. Live Order Queue Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Live Order Queue (${filteredOrders.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "ACTIVE" to "Active (${metrics.activeQueueCount})",
                        "ALL" to "All (${orders.size})",
                        "DELIVERED" to "Delivered (${metrics.totalDeliveredOrders})",
                        "CLOSED" to "Cancelled / Refunded"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = queueFilter == key,
                            onClick = { queueFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("vendor_queue_filter_$key")
                        )
                    }
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No orders in this queue view right now.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(filteredOrders, key = { it.id }) { order ->
            VendorLiveOrderCard(
                order = order,
                onAdvance = { next -> vm.vendorAdvanceOrder(order, next) },
                onSetPrepTime = { prepTimeOrderTarget = order },
                onPingRider = { vm.dispatchNearestPartner(order) },
                onRequestCancel = { cancelOrderTarget = order },
                onOpenChat = { onOpenChat(order) },
                onFlagDispute = { onFlagDispute(order.id) }
            )
        }
    }

    if (showScheduleDialog && vendor != null) {
        VendorScheduleAndPrepDialog(
            vendor = vendor,
            nowMillis = nowMillis,
            onDismiss = { showScheduleDialog = false },
            onSave = { autoEnabled, openMin, closeMin, openDays, prepMin ->
                vm.vendorUpdateScheduleAndPrepTime(
                    vendor = vendor,
                    autoScheduleEnabled = autoEnabled,
                    openingTimeMinutes = openMin,
                    closingTimeMinutes = closeMin,
                    openDaysOfWeek = openDays,
                    defaultPrepTimeMinutes = prepMin
                )
            }
        )
    }

    prepTimeOrderTarget?.let { target ->
        OrderPrepTimePickerDialog(
            orderId = target.id,
            initialPrepMinutes = target.prepTimeMinutes ?: vendor?.defaultPrepTimeMinutes ?: VendorScheduleUtils.DEFAULT_PREP_MINUTES,
            onDismiss = { prepTimeOrderTarget = null },
            onConfirm = { newPrep -> vm.vendorUpdateOrderPrepTime(target, newPrep) }
        )
    }

    if (showPauseDialog && vendor != null) {
        AlertDialog(
            onDismissRequest = { showPauseDialog = false },
            title = { Text("Pause Incoming Orders?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Customers will temporarily see your store as paused during rush hours. Existing orders stay active.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("High kitchen volume", "Short staffed", "Ingredient restock").forEach { quick ->
                            FilterChip(
                                selected = pauseReasonInput == quick,
                                onClick = { pauseReasonInput = quick },
                                label = { Text(quick) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = pauseReasonInput,
                        onValueChange = { pauseReasonInput = it },
                        label = { Text("Pause Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.vendorTogglePauseOrders(vendor, true, pauseReasonInput)
                        showPauseDialog = false
                    },
                    modifier = Modifier.testTag("vendor_confirm_pause_button")
                ) { Text("Pause Orders") }
            },
            dismissButton = {
                TextButton(onClick = { showPauseDialog = false }) { Text("Cancel") }
            }
        )
    }

    cancelOrderTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelOrderTarget = null },
            title = { Text("Cancel Order #${target.id.takeLast(6)}?") },
            text = {
                Text("This cancels the order for ${target.customerName} before pickup and notifies the customer immediately.")
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        vm.vendorAdvanceOrder(target, "CANCELLED")
                        cancelOrderTarget = null
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Cancel Order") }
            },
            dismissButton = {
                TextButton(onClick = { cancelOrderTarget = null }) { Text("Keep Order") }
            }
        )
    }
}

@Composable
private fun VendorKpiCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = valueColor)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VendorLiveOrderCard(
    order: Order,
    onAdvance: (String) -> Unit,
    onSetPrepTime: () -> Unit,
    onPingRider: () -> Unit,
    onRequestCancel: () -> Unit,
    onOpenChat: () -> Unit,
    onFlagDispute: () -> Unit
) {
    val statusEnum = OrderStatus.fromRaw(order.status)
    val primaryNext = VendorOrderStateMachine.primaryVendorNextState(order.status)
    val canCancel = VendorOrderStateMachine.canVendorTransition(order.status, "CANCELLED")
    val canAdjustPrep = order.status in setOf("PLACED", "ACCEPTED", "PREPARING")

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("vendor_order_card_${order.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${order.customerName} (#${order.id.takeLast(6)})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${order.paymentMethod} • PIN ${order.pinCode}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                com.example.ui.components.OrderStatusBadge(statusRaw = order.status)
            }

            // Controlled Order State Pipeline Strip
            if (order.status !in setOf("CANCELLED", "REFUNDED")) {
                val stages = listOf(
                    "Placed" to 0,
                    "Accepted" to 1,
                    "Preparing" to 2,
                    "Ready" to 3,
                    "Picked Up" to 6,
                    "Delivered" to 8
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    stages.forEach { (lbl, idx) ->
                        val reached = statusEnum.stepIndex >= idx
                        Surface(
                            color = if (reached) ZomatoEmerald.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                lbl,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                                color = if (reached) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            } else if (!order.refundReason.isNullOrBlank()) {
                Text(
                    "Refund Reason: ${order.refundReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Text(
                order.parsedItems().joinToString(", ") { "${it.qty}× ${it.name}" },
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Subtotal: ${FormatUtils.inr(order.subtotal)} • Packaging: ${FormatUtils.inr(order.packagingFee)} • Comm (${order.commissionPercent}%): -${FormatUtils.inr(order.commissionAmount)}",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Net Merchant Payout: ${FormatUtils.inr(order.vendorNetAmount)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ZomatoEmerald,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        order.prepTimeMinutes?.let { prep ->
                            Spacer(Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(12.dp))
                                Text("${prep}m prep", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            if (order.partnerName.isNotBlank()) {
                Text(
                    "Assigned Rider: ${order.partnerName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ZomatoEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            } else if (order.offeredPartnerAuthUid.isNotBlank()) {
                Text(
                    "Dispatch offer sent to nearby rider... awaiting acceptance",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Controlled State Transition Action Buttons
            if (primaryNext != null) {
                val actionLabel = when (primaryNext) {
                    "ACCEPTED" -> "Accept Order"
                    "PREPARING" -> "Start Preparing"
                    "READY_FOR_PICKUP" -> "Ready for Pickup"
                    else -> primaryNext
                }
                Button(
                    onClick = { onAdvance(primaryNext) },
                    modifier = Modifier.fillMaxWidth().testTag("vendor_advance_${order.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel, maxLines = 1, softWrap = false)
                }
            } else if (order.status == "READY_FOR_PICKUP" && order.partnerAuthUid.isBlank()) {
                Button(
                    onClick = onPingRider,
                    modifier = Modifier.fillMaxWidth().testTag("vendor_ping_partner_${order.id}")
                ) { Text("Ping Nearby Rider", maxLines = 1, softWrap = false) }
            }

            val hasSecondaryActions = (order.status == "PREPARING" && order.partnerAuthUid.isBlank()) || canAdjustPrep || canCancel
            if (hasSecondaryActions) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (order.status == "PREPARING" && order.partnerAuthUid.isBlank()) {
                        OutlinedButton(
                            onClick = onPingRider,
                            modifier = Modifier.testTag("vendor_ping_partner_${order.id}")
                        ) { Text("Ping Rider", maxLines = 1, softWrap = false) }
                    }
                    if (canAdjustPrep) {
                        OutlinedButton(
                            onClick = onSetPrepTime,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("vendor_set_prep_${order.id}")
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = "Set Prep Time", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                order.prepTimeMinutes?.let { "Prep ${it}m" } ?: "Set Prep",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (canCancel) {
                        OutlinedButton(
                            onClick = onRequestCancel,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("vendor_cancel_${order.id}")
                        ) {
                            Icon(Icons.Rounded.Cancel, contentDescription = "Cancel Order", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cancel", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (OrderChatChannel.isOrderEligibleForFreeChat(order)) {
                    OutlinedButton(onClick = onOpenChat, modifier = Modifier.weight(1f).testTag("vendor_chat_${order.id}")) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Live Chat", maxLines = 1, softWrap = false)
                    }
                }
                OutlinedButton(
                    onClick = onFlagDispute,
                    modifier = if (OrderChatChannel.isOrderEligibleForFreeChat(order)) {
                        Modifier.testTag("vendor_dispute_${order.id}")
                    } else {
                        Modifier.fillMaxWidth().testTag("vendor_dispute_${order.id}")
                    }
                ) {
                    Icon(Icons.Rounded.Flag, contentDescription = "Flag Dispute", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Dispute", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendorMenuAndInventoryTab(
    vm: EmoKartViewModel,
    vendor: Vendor?,
    products: List<Product>
) {
    val dynamicCategories by vm.activeCategories.collectAsStateWithLifecycle()
    val dynamicSubCategories by vm.activeSubCategories.collectAsStateWithLifecycle()

    val categoryOptions = remember(dynamicCategories) {
        if (dynamicCategories.isNotEmpty()) {
            dynamicCategories.sortedBy { it.sortOrder }.map { it.code to it.name }
        } else {
            StoreCategory.entries.map { it.name to it.label }
        }
    }

    var menuFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    val filteredProducts = remember(products, menuFilter) {
        when (menuFilter) {
            "IN_STOCK" -> products.filter { it.available }
            "OUT_OF_STOCK" -> products.filter { !it.available }
            "PENDING" -> products.filter { !it.approved || it.pendingMenuReview }
            else -> products
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Menu & Inventory Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                if (vendor?.requireMenuApproval != false)
                                    "Admin approval is enabled for new items & price/name edits. Stock toggles apply instantly."
                                else
                                    "Instant menu editing enabled by Admin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("vendor_open_add_dish_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Item")
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "ALL" to "All (${products.size})",
                            "IN_STOCK" to "In Stock (${products.count { it.available }})",
                            "OUT_OF_STOCK" to "Out of Stock (${products.count { !it.available }})",
                            "PENDING" to "Pending Review (${products.count { !it.approved || it.pendingMenuReview }})"
                        ).forEach { (key, lbl) ->
                            FilterChip(
                                selected = menuFilter == key,
                                onClick = { menuFilter = key },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No items match this filter. Tap 'Add Item' to build your menu with prices, stock, and add-ons.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(filteredProducts, key = { it.id }) { prod ->
            val addons = remember(prod.addons) { prod.parsedAddons() }
            val menuExt = com.example.ui.theme.LocalEmoKartExtendedColors.current
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("vendor_dish_card_${prod.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ProductOrVendorImage(
                            prod.imageData,
                            prod.category,
                            prod.name,
                            Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (prod.category.equals("FOOD", ignoreCase = true) || prod.category.equals("BAKERY", ignoreCase = true)) {
                                    DietaryTypeBadge(prod.foodType)
                                }
                                Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            val discPct = prod.effectiveDiscountPercent()
                            Text(
                                buildString {
                                    append(prod.category)
                                    if (!prod.subCategory.isNullOrBlank()) append(" / ${prod.subCategory}")
                                    append(" • ${FormatUtils.inr(prod.price)}")
                                    prod.mrpPrice?.takeIf { it > prod.price }?.let { append(" (MRP ${FormatUtils.inr(it)})") }
                                    append(" • ${prod.unit}")
                                    prod.stockQty?.let { append(" • Stock: $it") }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (discPct > 0 || !prod.offerTag.isNullOrBlank()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (discPct > 0) {
                                        Surface(color = menuExt.amberAccent, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                "$discPct% OFF",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = menuExt.onAmberAccent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (!prod.offerTag.isNullOrBlank()) {
                                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                prod.offerTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                when {
                                    prod.pendingMenuReview -> "Pending Admin Review: ${prod.pendingChangeSummary ?: "Price/name update"}"
                                    !prod.approved -> "Awaiting Initial Admin Approval"
                                    else -> "Live in Marketplace"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (prod.approved && !prod.pendingMenuReview) menuExt.statusSuccess else menuExt.statusWarning,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (addons.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            addons.forEach { a ->
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        "+ ${a.name} (${FormatUtils.inr(a.price)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.example.ui.components.StockAvailabilityBadge(
                                available = prod.available,
                                stockQty = prod.stockQty
                            )
                            Switch(
                                checked = prod.available,
                                onCheckedChange = { vm.vendorToggleProductAvailability(prod.id, it) },
                                modifier = Modifier.testTag("vendor_dish_stock_switch_${prod.id}")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { editingProduct = prod },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("vendor_edit_dish_${prod.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                            IconButton(onClick = { vm.adminDeleteProduct(prod.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete dish", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && vendor != null) {
        VendorDishEditorDialog(
            title = "Add New Item",
            existing = null,
            defaultCategory = vendor.category,
            categoryOptions = categoryOptions,
            subCategories = dynamicSubCategories,
            requireMenuApproval = vendor.requireMenuApproval,
            onDismiss = { showAddDialog = false },
            onSave = { name, cat, sub, foodType, desc, price, mrp, discPct, offerTag, stock, unit, img, addons, _ ->
                vm.addVendorProduct(
                    vendor = vendor,
                    name = name,
                    category = cat,
                    subCategory = sub,
                    foodType = foodType,
                    description = desc,
                    price = price,
                    mrpPrice = mrp,
                    discountPercent = discPct,
                    offerTag = offerTag,
                    stockQty = stock,
                    unit = unit,
                    imageData = img,
                    addons = addons
                )
                showAddDialog = false
            }
        )
    }

    editingProduct?.let { prod ->
        if (vendor != null) {
            VendorDishEditorDialog(
                title = "Edit Dish, Discount & Offers",
                existing = prod,
                defaultCategory = prod.category,
                categoryOptions = categoryOptions,
                subCategories = dynamicSubCategories,
                requireMenuApproval = vendor.requireMenuApproval,
                onDismiss = { editingProduct = null },
                onSave = { name, cat, sub, foodType, desc, price, mrp, discPct, offerTag, stock, unit, img, addons, avail ->
                    vm.vendorEditProduct(
                        vendor = vendor,
                        product = prod,
                        name = name,
                        category = cat,
                        subCategory = sub,
                        foodType = foodType,
                        description = desc,
                        price = price,
                        mrpPrice = mrp,
                        discountPercent = discPct,
                        offerTag = offerTag,
                        stockQty = stock,
                        unit = unit,
                        imageData = img,
                        addons = addons,
                        available = avail
                    )
                    editingProduct = null
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VendorDishEditorDialog(
    title: String,
    existing: Product?,
    defaultCategory: String,
    categoryOptions: List<Pair<String, String>>,
    subCategories: List<com.example.model.CatalogSubCategory>,
    requireMenuApproval: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        subCategory: String?,
        foodType: String,
        description: String?,
        price: Double,
        mrpPrice: Double?,
        discountPercent: Int?,
        offerTag: String?,
        stockQty: Int?,
        unit: String,
        imageData: String?,
        addons: List<ProductAddon>,
        available: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: defaultCategory) }
    var subCategory by remember { mutableStateOf(existing?.subCategory.orEmpty()) }
    var foodType by remember { mutableStateOf(existing?.foodType ?: "VEG") }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var price by remember { mutableStateOf(existing?.price?.let { if (it > 0) it.toString() else "" }.orEmpty()) }
    var mrpPrice by remember { mutableStateOf(existing?.mrpPrice?.toString().orEmpty()) }
    var discountPercentText by remember {
        mutableStateOf(
            existing?.effectiveDiscountPercent()?.takeIf { it > 0 }?.toString().orEmpty()
        )
    }
    var offerTag by remember { mutableStateOf(existing?.offerTag.orEmpty()) }
    var stockQty by remember { mutableStateOf(existing?.stockQty?.toString().orEmpty()) }
    var unit by remember { mutableStateOf(existing?.unit ?: "1 plate") }
    var available by remember { mutableStateOf(existing?.available ?: true) }
    var pickedImageBase64 by remember { mutableStateOf(existing?.imageData) }

    var addons by remember { mutableStateOf(existing?.parsedAddons().orEmpty()) }
    var addonName by remember { mutableStateOf("") }
    var addonPrice by remember { mutableStateOf("") }

    val matchingSubs = remember(subCategories, category) {
        subCategories.filter { it.categoryCode.equals(category, ignoreCase = true) }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { pickedImageBase64 = ImageUtils.encodeUriToBase64(context, it) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (requireMenuApproval && existing?.approved == true) {
                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "Note: Changing price or dish name on a live item queues an Admin approval request while keeping your current live listing active.",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Dish / Product Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dish_editor_name")
                )
                Text("Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categoryOptions.forEach { (code, lbl) ->
                        FilterChip(
                            selected = category.equals(code, ignoreCase = true),
                            onClick = { category = code; subCategory = "" },
                            label = { Text(lbl) }
                        )
                    }
                }
                if (matchingSubs.isNotEmpty()) {
                    Text("Sub-Category (optional)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        matchingSubs.forEach { sc ->
                            FilterChip(
                                selected = subCategory == sc.name,
                                onClick = { subCategory = if (subCategory == sc.name) "" else sc.name },
                                label = { Text(sc.name) }
                            )
                        }
                    }
                }
                if (category.equals("FOOD", ignoreCase = true) || category.equals("BAKERY", ignoreCase = true)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = foodType == "VEG",
                            onClick = { foodType = "VEG" },
                            leadingIcon = { DietaryTypeBadge("VEG") },
                            label = { Text("Veg") }
                        )
                        FilterChip(
                            selected = foodType == "NON_VEG",
                            onClick = { foodType = "NON_VEG" },
                            leadingIcon = { DietaryTypeBadge("NON_VEG") },
                            label = { Text("Non-Veg") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { next ->
                            val clean = next.filter { ch -> ch.isDigit() || ch == '.' }
                            price = clean
                            val p = clean.toDoubleOrNull()
                            val m = mrpPrice.toDoubleOrNull()
                            if (p != null && m != null && m > p && p > 0) {
                                discountPercentText = (((m - p) / m) * 100.0).toInt().coerceIn(0, 95).toString()
                            }
                        },
                        label = { Text("Selling ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("dish_editor_price")
                    )
                    OutlinedTextField(
                        value = mrpPrice,
                        onValueChange = { next ->
                            val clean = next.filter { ch -> ch.isDigit() || ch == '.' }
                            mrpPrice = clean
                            val p = price.toDoubleOrNull()
                            val m = clean.toDoubleOrNull()
                            if (p != null && m != null && m > p && p > 0) {
                                discountPercentText = (((m - p) / m) * 100.0).toInt().coerceIn(0, 95).toString()
                            } else if (clean.isBlank()) {
                                discountPercentText = ""
                            }
                        },
                        label = { Text("MRP (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("dish_editor_mrp")
                    )
                    OutlinedTextField(
                        value = discountPercentText,
                        onValueChange = { next ->
                            val clean = next.filter(Char::isDigit).take(2)
                            discountPercentText = clean
                            val pct = clean.toIntOrNull()?.coerceIn(0, 95)
                            val m = mrpPrice.toDoubleOrNull()
                            val p = price.toDoubleOrNull()
                            if (pct != null && pct > 0) {
                                if (m != null && m > 0) {
                                    val discounted = kotlin.math.round(m * (1.0 - pct / 100.0))
                                    if (discounted > 0) price = discounted.toInt().toString()
                                } else if (p != null && p > 0) {
                                    val computedMrp = kotlin.math.round(p / (1.0 - pct / 100.0))
                                    if (computedMrp > p) mrpPrice = computedMrp.toInt().toString()
                                }
                            }
                        },
                        label = { Text("Off %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.75f).testTag("dish_editor_discount_pct")
                    )
                }

                // Vendor Product Offer Tag (Visible to Customers)
                Surface(
                    color = ZomatoEmerald.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ZomatoEmerald.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Product Discount & Offer (Shown to Customers)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ZomatoEmerald
                        )
                        OutlinedTextField(
                            value = offerTag,
                            onValueChange = { offerTag = it.take(60) },
                            label = { Text("Offer Label (e.g. Buy 1 Get 1, Flat ₹40 OFF)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("dish_editor_offer_tag")
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("Buy 1 Get 1", "Flat 20% OFF", "Combo Deal", "Chef's Special", "Today's Offer").forEach { preset ->
                                FilterChip(
                                    selected = offerTag == preset,
                                    onClick = { offerTag = if (offerTag == preset) "" else preset },
                                    label = { Text(preset) }
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit / Portion") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockQty,
                        onValueChange = { stockQty = it.filter(Char::isDigit) },
                        label = { Text("Stock Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Available / In Stock", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = available, onCheckedChange = { available = it })
                }

                // Customizable Add-ons Section
                HorizontalDivider()
                Text("Customizable Add-ons (${addons.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                if (addons.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        addons.forEachIndexed { idx, addon ->
                            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(999.dp)) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${addon.name} (+${FormatUtils.inr(addon.price)})", style = MaterialTheme.typography.labelSmall)
                                    IconButton(
                                        onClick = { addons = addons.filterIndexed { i, _ -> i != idx } },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove add-on", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = addonName,
                        onValueChange = { addonName = it },
                        label = { Text("Add-on (e.g. Extra Cheese)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = addonPrice,
                        onValueChange = { addonPrice = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                    OutlinedButton(
                        onClick = {
                            if (addonName.trim().length >= 2) {
                                addons = addons + ProductAddon(
                                    name = addonName.trim(),
                                    price = addonPrice.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                                )
                                addonName = ""
                                addonPrice = ""
                            }
                        },
                        modifier = Modifier.testTag("dish_add_addon_button")
                    ) { Text("+") }
                }

                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (pickedImageBase64 == null) "Upload Product Image" else "Product Image Attached ✓")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = price.toDoubleOrNull() ?: 0.0
                    val m = mrpPrice.toDoubleOrNull()?.takeIf { it > p }
                    val explicitDisc = discountPercentText.toIntOrNull()?.takeIf { it in 1..95 }
                        ?: if (m != null && m > p && p > 0) (((m - p) / m) * 100.0).toInt().coerceIn(0, 95) else null
                    val resolvedFoodType = if (category.equals("FOOD", ignoreCase = true) || category.equals("BAKERY", ignoreCase = true)) foodType else "VEG"
                    onSave(
                        name,
                        category,
                        subCategory.takeIf { it.isNotBlank() },
                        resolvedFoodType,
                        description.takeIf { it.isNotBlank() },
                        p,
                        m,
                        explicitDisc,
                        offerTag.trim().takeIf { it.isNotBlank() },
                        stockQty.toIntOrNull(),
                        unit.ifBlank { "1 plate" },
                        pickedImageBase64,
                        addons,
                        available
                    )
                },
                modifier = Modifier.testTag("dish_editor_save_button")
            ) { Text(if (existing == null) "Submit" else "Save Changes") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VendorPackagingChargesCard(
    vm: EmoKartViewModel,
    vendor: Vendor,
    defaultPackagingCharge: Double
) {
    val isCustomActive = vendor.packagingFee > 0.0
    var lastPositiveFee by remember {
        mutableStateOf(
            when {
                vendor.packagingFee > 0.0 -> vendor.packagingFee
                defaultPackagingCharge > 0.0 -> defaultPackagingCharge
                else -> 10.0
            }
        )
    }
    var feeInput by remember(vendor.packagingFee) {
        mutableStateOf(
            if (vendor.packagingFee % 1.0 == 0.0) vendor.packagingFee.toInt().toString()
            else String.format(java.util.Locale.US, "%.2f", vendor.packagingFee)
        )
    }
    if (vendor.packagingFee > 0.0) {
        lastPositiveFee = vendor.packagingFee
    }

    val parsedInput = feeInput.toDoubleOrNull()
    val isValidInput = parsedInput != null && parsedInput in 0.0..1000.0
    val presets = listOf(0.0, 5.0, 10.0, 15.0, 20.0, 30.0)
    val effectiveCharge = if (vendor.packagingFee > 0.0) vendor.packagingFee else defaultPackagingCharge.coerceAtLeast(0.0)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (effectiveCharge > 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vendor_packaging_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = if (effectiveCharge > 0.0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        Text(
                            "Delivery Packaging Charges",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Added per delivery order & shown in customer checkout and bill (₹0 – ₹1,000)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = isCustomActive,
                    onCheckedChange = { enabled ->
                        val nextFee = if (enabled) lastPositiveFee.coerceAtLeast(1.0) else 0.0
                        feeInput = if (nextFee % 1.0 == 0.0) nextFee.toInt().toString()
                        else String.format(java.util.Locale.US, "%.2f", nextFee)
                        vm.vendorSetPackagingCharge(vendor, nextFee)
                    },
                    modifier = Modifier.testTag("vendor_packaging_switch")
                )
            }

            Surface(
                color = if (effectiveCharge > 0.0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when {
                        isCustomActive -> "Store Packaging Charges: ${FormatUtils.inr(vendor.packagingFee)} per delivery order"
                        defaultPackagingCharge > 0.0 -> "Using Admin Default Packaging Charges: ${FormatUtils.inr(defaultPackagingCharge)} per order"
                        else -> "Packaging Charges: FREE (₹0.00 at checkout)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (effectiveCharge > 0.0) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Text(
                "Quick Presets",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    val isSelected = parsedInput != null && kotlin.math.abs(parsedInput - preset) < 0.01
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            feeInput = preset.toInt().toString()
                            vm.vendorSetPackagingCharge(vendor, preset)
                        },
                        label = {
                            Text(if (preset == 0.0) "₹0 (Free)" else "₹${preset.toInt()}")
                        },
                        modifier = Modifier.testTag("vendor_packaging_preset_${preset.toInt()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = feeInput,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            feeInput = filtered
                        }
                    },
                    label = { Text("Packaging Charges (₹)") },
                    singleLine = true,
                    isError = !isValidInput,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vendor_packaging_input")
                )
                Button(
                    onClick = {
                        parsedInput?.let { vm.vendorSetPackagingCharge(vendor, it) }
                    },
                    enabled = isValidInput,
                    modifier = Modifier.testTag("vendor_save_packaging_button")
                ) {
                    Text("Save")
                }
            }
        }
    }
}

