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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdminAuditLog
import com.example.model.Order
import com.example.model.Product
import com.example.model.Vendor
import com.example.model.VendorCommissionCalculator
import com.example.model.VendorCommissionConfig
import com.example.model.VendorDashboardMetricsCalculator
import com.example.model.WithdrawalRequest
import com.example.ui.components.ProductOrVendorImage
import com.example.ui.theme.AahareeControlDefaults
import com.example.ui.theme.ZomatoAmber
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminVendorDirectoryTab(
    vm: EmoKartViewModel,
    vendors: List<Vendor>,
    products: List<Product>,
    orders: List<Order>,
    withdrawals: List<WithdrawalRequest>,
    globalCommissionConfig: VendorCommissionConfig,
    auditLogs: List<AdminAuditLog>
) {
    var activeSubTab by remember { mutableStateOf("DIRECTORY") }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    var rejectTarget by remember { mutableStateOf<Vendor?>(null) }
    var suspendTarget by remember { mutableStateOf<Vendor?>(null) }
    var complianceTarget by remember { mutableStateOf<Vendor?>(null) }
    var commissionTarget by remember { mutableStateOf<Vendor?>(null) }
    var packagingTarget by remember { mutableStateOf<Vendor?>(null) }

    val pendingMenuProducts = remember(products) {
        products.filter { it.pendingMenuReview || !it.approved }
    }

    val filteredVendors = remember(vendors, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        vendors.filter { v ->
            val st = v.effectiveLifecycleStatus()
            val matchesStatus = statusFilter == "ALL" || st == statusFilter
            val matchesQuery = q.isEmpty() ||
                v.shopName.lowercase().contains(q) ||
                v.locality.lowercase().contains(q) ||
                v.pinCode.contains(q) ||
                (v.fssaiLicenseNumber?.lowercase()?.contains(q) == true) ||
                v.cuisineTags.any { it.lowercase().contains(q) }
            matchesStatus && matchesQuery
        }
    }

    val dateTimeFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-navigation chips
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = activeSubTab == "DIRECTORY",
                    onClick = { activeSubTab = "DIRECTORY" },
                    label = { Text("Vendor Directory (${vendors.size})") },
                    modifier = Modifier.testTag("admin_vd_subtab_directory")
                )
                FilterChip(
                    selected = activeSubTab == "MENU_REVIEW",
                    onClick = { activeSubTab = "MENU_REVIEW" },
                    leadingIcon = { Icon(Icons.Rounded.RestaurantMenu, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Menu Review (${pendingMenuProducts.size})") },
                    modifier = Modifier.testTag("admin_vd_subtab_menu_review")
                )
                FilterChip(
                    selected = activeSubTab == "AUDIT_LOG",
                    onClick = { activeSubTab = "AUDIT_LOG" },
                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Audit Log (${auditLogs.size})") },
                    modifier = Modifier.testTag("admin_vd_subtab_audit_log")
                )
            }
        }

        when (activeSubTab) {
            "DIRECTORY" -> {
                // Summary Strip
                item {
                    val pendingCount = vendors.count { it.effectiveLifecycleStatus() == "PENDING_APPROVAL" }
                    val activeCount = vendors.count { it.effectiveLifecycleStatus() == "ACTIVE" }
                    val suspendedCount = vendors.count { it.effectiveLifecycleStatus() == "SUSPENDED" }
                    val rejectedCount = vendors.count { it.effectiveLifecycleStatus() == "REJECTED" }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Platform Vendor Governance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Pending: $pendingCount • Active: $activeCount • Suspended: $suspendedCount • Rejected: $rejectedCount • Menu Reviews: ${pendingMenuProducts.size}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = { Text("Search vendor name, PIN, locality, FSSAI, or cuisine") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_vendor_search_input")
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "ALL" to "All (${vendors.size})",
                                    "PENDING_APPROVAL" to "Pending ($pendingCount)",
                                    "ACTIVE" to "Active ($activeCount)",
                                    "SUSPENDED" to "Suspended ($suspendedCount)",
                                    "REJECTED" to "Rejected ($rejectedCount)"
                                ).forEach { (key, label) ->
                                    val isSelected = statusFilter == key
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { statusFilter = key },
                                        colors = AahareeControlDefaults.filterChipColors(),
                                        border = AahareeControlDefaults.filterChipBorder(selected = isSelected),
                                        label = { Text(label, maxLines = 1, softWrap = false) },
                                        modifier = Modifier.testTag("admin_vendor_filter_$key")
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredVendors.isEmpty()) {
                    item {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "No vendors match your search or status filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                items(filteredVendors, key = { it.id }) { vendor ->
                    val vendorOrders = remember(orders, vendor.id) { orders.filter { it.vendorId == vendor.id } }
                    val vendorWithdrawals = remember(withdrawals, vendor.ownerAuthUid) {
                        withdrawals.filter { it.requesterAuthUid == vendor.ownerAuthUid && it.role == "VENDOR" }
                    }
                    val metrics = remember(vendor, vendorOrders, vendorWithdrawals) {
                        VendorDashboardMetricsCalculator.compute(vendor, vendorOrders, vendorWithdrawals)
                    }
                    val effectiveRule = remember(vendor, globalCommissionConfig) {
                        VendorCommissionCalculator.resolveRule(vendor, globalCommissionConfig)
                    }

                    AdminVendorGovernanceCard(
                        vendor = vendor,
                        metrics = metrics,
                        commissionSummary = VendorCommissionCalculator.formatRuleSummary(effectiveRule),
                        isCustomCommission = effectiveRule.isCustomOverride,
                        onApprove = { vm.adminApproveVendorApplication(vendor) },
                        onReject = { rejectTarget = vendor },
                        onSuspend = { suspendTarget = vendor },
                        onReactivate = { vm.adminSuspendOrReactivateVendor(vendor, suspend = false) },
                        onVerifyCompliance = { complianceTarget = vendor },
                        onToggleMenuApproval = { req -> vm.adminSetVendorMenuApprovalRequired(vendor, req) },
                        onConfigureCommission = { commissionTarget = vendor },
                        onConfigurePackaging = { packagingTarget = vendor }
                    )
                }
            }

            "MENU_REVIEW" -> {
                item {
                    Text(
                        "Flagged Menu Changes & New Dish Approvals (${pendingMenuProducts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (pendingMenuProducts.isEmpty()) {
                    item {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "All menu items and price updates are reviewed and up to date.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                items(pendingMenuProducts, key = { "review_${it.id}" }) { prod ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("admin_menu_review_${prod.id}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProductOrVendorImage(prod.imageData, prod.category, prod.name, Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${prod.vendorName} • ${prod.category} • Live: ${FormatUtils.inr(prod.price)}", style = MaterialTheme.typography.bodySmall)
                                    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            prod.pendingChangeSummary ?: if (!prod.approved) "New menu listing awaiting approval" else "Menu change pending review",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { vm.adminReviewMenuChange(prod, approve = true) },
                                    modifier = Modifier.weight(1f).testTag("admin_approve_menu_${prod.id}")
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve")
                                }
                                OutlinedButton(
                                    onClick = { vm.adminReviewMenuChange(prod, approve = false, note = "Rejected by Platform Admin") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f).testTag("admin_reject_menu_${prod.id}")
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }

            "AUDIT_LOG" -> {
                item {
                    Text(
                        "Immutable Admin Action Audit Log (${auditLogs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (auditLogs.isEmpty()) {
                    item {
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "All vendor approvals, rejections, compliance verifications, suspensions, menu reviews, and commission changes will appear here with timestamps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                items(auditLogs, key = { it.id }) { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        log.actionType.replace("_", " "),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    log.createdAt?.toDate()?.let { dateTimeFmt.format(it) } ?: "Just now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!log.targetVendorName.isNullOrBlank()) {
                                Text("Vendor: ${log.targetVendorName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            if (!log.details.isNullOrBlank()) {
                                Text("Details: ${log.details}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Actor: ${log.actorName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    // Reject Application Dialog
    rejectTarget?.let { v ->
        var reason by remember { mutableStateOf("Incomplete FSSAI / business compliance documentation") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Reject ${v.shopName}?") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rejection Reason (shown to Vendor)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        vm.adminRejectVendorApplication(v, reason)
                        rejectTarget = null
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Reject Vendor") }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Cancel") } }
        )
    }

    // Suspend Store Dialog
    suspendTarget?.let { v ->
        var note by remember { mutableStateOf("Policy violation / temporary compliance hold") }
        AlertDialog(
            onDismissRequest = { suspendTarget = null },
            title = { Text("Suspend ${v.shopName}?") },
            text = {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Suspension Note") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                OutlinedButton(
                    onClick = {
                        vm.adminSuspendOrReactivateVendor(v, suspend = true, note = note)
                        suspendTarget = null
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Suspend Store") }
            },
            dismissButton = { TextButton(onClick = { suspendTarget = null }) { Text("Cancel") } }
        )
    }

    // Compliance Verification Dialog
    complianceTarget?.let { v ->
        var verified by remember { mutableStateOf(v.fssaiVerified) }
        var notes by remember { mutableStateOf(v.complianceNotes.orEmpty()) }
        AlertDialog(
            onDismissRequest = { complianceTarget = null },
            title = { Text("Compliance & KYC Review") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(v.shopName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("FSSAI / License: ${v.fssaiLicenseNumber?.takeIf { it.isNotBlank() } ?: "Not submitted yet"}", style = MaterialTheme.typography.bodySmall)
                    Text("Bank / UPI: ${v.payoutUpiOrBank?.takeIf { it.isNotBlank() } ?: "Not submitted yet"}", style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Mark Compliance Verified", fontWeight = FontWeight.SemiBold)
                        Switch(checked = verified, onCheckedChange = { verified = it })
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Verification Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminVerifyVendorCompliance(v, verified, notes)
                    complianceTarget = null
                }) { Text("Save & Log") }
            },
            dismissButton = { TextButton(onClick = { complianceTarget = null }) { Text("Cancel") } }
        )
    }

    // Quick Vendor-Specific Commission & Payout Schedule Override Dialog
    commissionTarget?.let { v ->
        var useGlobal by remember { mutableStateOf(v.useGlobalCommission) }
        var model by remember { mutableStateOf(v.commissionModel.ifBlank { globalCommissionConfig.commissionModel }) }
        var pctText by remember { mutableStateOf(v.commissionRate.toString()) }
        var flatText by remember { mutableStateOf(v.flatCommissionFee.toString()) }
        var calcBase by remember { mutableStateOf(v.calculationBase.ifBlank { globalCommissionConfig.calculationBase }) }
        var cycle by remember { mutableStateOf(v.payoutCycle.ifBlank { globalCommissionConfig.payoutCycle }) }
        var minText by remember { mutableStateOf(v.minPayoutThreshold.toString()) }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { commissionTarget = null },
            title = { Text("Commission & Payout: ${v.shopName}") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Use Global Default", fontWeight = FontWeight.SemiBold)
                        Switch(checked = useGlobal, onCheckedChange = { useGlobal = it })
                    }
                    if (!useGlobal) {
                        Text("Commission Model", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("PERCENTAGE", "FLAT", "HYBRID").forEach { m ->
                                FilterChip(selected = model == m, onClick = { model = m }, label = { Text(m) })
                            }
                        }
                        if (model == "PERCENTAGE" || model == "HYBRID") {
                            OutlinedTextField(
                                value = pctText,
                                onValueChange = { pctText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Commission Rate (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (model == "FLAT" || model == "HYBRID") {
                            OutlinedTextField(
                                value = flatText,
                                onValueChange = { flatText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Flat Fee per Order (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Text("Calculation Base", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("SUBTOTAL" to "Item Subtotal", "GROSS_ORDER_VALUE" to "Gross Order").forEach { (b, lbl) ->
                                FilterChip(selected = calcBase == b, onClick = { calcBase = b }, label = { Text(lbl) })
                            }
                        }
                        Text("Payout Schedule", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("DAILY", "WEEKLY", "BI_WEEKLY", "MANUAL").forEach { c ->
                                FilterChip(selected = cycle == c, onClick = { cycle = c }, label = { Text(c) })
                            }
                        }
                        OutlinedTextField(
                            value = minText,
                            onValueChange = { minText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Min Payout Threshold (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Audit Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminSaveVendorCommissionOverride(
                        vendor = v,
                        useGlobal = useGlobal,
                        commissionModel = model,
                        commissionRate = pctText.toDoubleOrNull() ?: v.commissionRate,
                        flatCommissionFee = flatText.toDoubleOrNull() ?: v.flatCommissionFee,
                        calculationBase = calcBase,
                        payoutCycle = cycle,
                        minPayoutThreshold = minText.toDoubleOrNull() ?: v.minPayoutThreshold,
                        effectiveFromMillis = v.commissionEffectiveFromMillis,
                        effectiveToMillis = v.commissionEffectiveToMillis,
                        note = note
                    )
                    commissionTarget = null
                }) { Text("Save & Log") }
            },
            dismissButton = { TextButton(onClick = { commissionTarget = null }) { Text("Cancel") } }
        )
    }

    // Quick Vendor Packaging Charges Dialog
    packagingTarget?.let { v ->
        var packText by remember(v.id, v.packagingFee) {
            mutableStateOf(
                if (v.packagingFee % 1.0 == 0.0) v.packagingFee.toInt().toString()
                else String.format(Locale.US, "%.2f", v.packagingFee)
            )
        }
        val parsedPack = packText.toDoubleOrNull()
        val isValidPack = parsedPack != null && parsedPack in 0.0..10000.0
        val presets = listOf(0.0, 5.0, 10.0, 15.0, 20.0, 30.0)

        AlertDialog(
            onDismissRequest = { packagingTarget = null },
            title = { Text("Packaging Charges: ${v.shopName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Set delivery packaging charges for this shop. Shown to customers on checkout & bill. Set ₹0 to use the global default.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            val isSelected = parsedPack != null && kotlin.math.abs(parsedPack - preset) < 0.01
                            FilterChip(
                                selected = isSelected,
                                onClick = { packText = preset.toInt().toString() },
                                colors = AahareeControlDefaults.filterChipColors(),
                                border = AahareeControlDefaults.filterChipBorder(selected = isSelected),
                                label = { Text(if (preset == 0.0) "₹0 (Default)" else "₹${preset.toInt()}", maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("admin_vendor_pack_preset_${preset.toInt()}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = packText,
                        onValueChange = { packText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Packaging Charges (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_vendor_pack_dialog_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = isValidPack,
                    onClick = {
                        vm.adminSetVendorPackagingCharge(v, parsedPack ?: 0.0)
                        packagingTarget = null
                    },
                    modifier = Modifier.testTag("admin_vendor_pack_dialog_save")
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { packagingTarget = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminVendorGovernanceCard(
    vendor: Vendor,
    metrics: com.example.model.VendorDashboardMetrics,
    commissionSummary: String,
    isCustomCommission: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onSuspend: () -> Unit,
    onReactivate: () -> Unit,
    onVerifyCompliance: () -> Unit,
    onToggleMenuApproval: (Boolean) -> Unit,
    onConfigureCommission: () -> Unit,
    onConfigurePackaging: () -> Unit
) {
    val lifecycle = vendor.effectiveLifecycleStatus()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_vendor_card_${vendor.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ProductOrVendorImage(
                    vendor.logoData ?: vendor.imageData,
                    vendor.category,
                    vendor.shopName,
                    Modifier.size(48.dp).clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        vendor.shopName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "PIN ${vendor.pinCode} • ${vendor.locality} • ${vendor.effectiveOperatingHoursLabel()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = when (lifecycle) {
                        "ACTIVE" -> ZomatoEmerald.copy(alpha = 0.16f)
                        "PENDING_APPROVAL" -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.errorContainer
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        lifecycle.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when (lifecycle) {
                            "ACTIVE" -> ZomatoEmerald
                            "PENDING_APPROVAL" -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        },
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Performance Metrics Strip
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Delivered: ${metrics.totalDeliveredOrders} (Today: ${metrics.todayOrdersCount})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = ZomatoAmber, modifier = Modifier.size(14.dp))
                            Text(" ${if (metrics.customerRating > 0) metrics.customerRating else "New"}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                    Text(
                        "Gross: ${FormatUtils.inr(metrics.totalGrossSales)} • Net Payout: ${FormatUtils.inr(metrics.totalNetPayout)} • Avg Prep: ${metrics.avgPrepTimeMinutes}m",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        "Comm (${if (isCustomCommission) "Custom" else "Global"}): $commissionSummary • Packaging: ${if (vendor.packagingFee > 0.0) FormatUtils.inr(vendor.packagingFee) else "Global Default"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "FSSAI: ${vendor.fssaiLicenseNumber?.takeIf { it.isNotBlank() } ?: "Not provided"} (${if (vendor.fssaiVerified) "Verified ✓" else "Unverified"}) • Storefront: ${vendor.storeAvailabilityLabel()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Require Admin Approval for Menu/Price Changes",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = vendor.requireMenuApproval,
                    onCheckedChange = onToggleMenuApproval,
                    modifier = Modifier.testTag("admin_menu_policy_${vendor.id}")
                )
            }

            HorizontalDivider()

            // Primary Governance Actions
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (lifecycle == "PENDING_APPROVAL" || lifecycle == "REJECTED") {
                    Button(
                        onClick = onApprove,
                        modifier = Modifier.testTag("admin_approve_vendor_${vendor.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve")
                    }
                }
                if (lifecycle == "PENDING_APPROVAL") {
                    OutlinedButton(
                        onClick = onReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("admin_reject_vendor_${vendor.id}")
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject")
                    }
                }
                if (lifecycle == "ACTIVE") {
                    OutlinedButton(
                        onClick = onSuspend,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("admin_suspend_vendor_${vendor.id}")
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Suspend")
                    }
                } else if (lifecycle == "SUSPENDED") {
                    Button(
                        onClick = onReactivate,
                        modifier = Modifier.testTag("admin_reactivate_vendor_${vendor.id}")
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Re-activate")
                    }
                }
                OutlinedButton(
                    onClick = onVerifyCompliance,
                    modifier = Modifier.testTag("admin_compliance_vendor_${vendor.id}")
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (vendor.fssaiVerified) "Compliance ✓" else "Verify KYC/FSSAI")
                }
                OutlinedButton(
                    onClick = onConfigureCommission,
                    modifier = Modifier.testTag("admin_commission_vendor_${vendor.id}")
                ) {
                    Icon(Icons.Rounded.Percent, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Commission & Payout")
                }
                OutlinedButton(
                    onClick = onConfigurePackaging,
                    modifier = Modifier.testTag("admin_packaging_vendor_${vendor.id}")
                ) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Packaging Charges")
                }
            }
        }
    }
}
