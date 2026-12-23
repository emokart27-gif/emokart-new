package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CommissionAuditLog
import com.example.model.CommissionEngineSettings
import com.example.model.DeliverySettings
import com.example.model.Order
import com.example.model.Vendor
import com.example.model.VendorCommissionCalculator
import com.example.model.VendorCommissionConfig
import com.example.model.WithdrawalRequest
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val COMMISSION_MODELS = listOf("PERCENTAGE" to "Percentage (%)", "FLAT" to "Flat Fee (₹)", "HYBRID" to "Hybrid (% + ₹)")
private val CALC_BASES = listOf("SUBTOTAL" to "Item Subtotal", "GROSS_ORDER_VALUE" to "Gross Order Value")
private val PAYOUT_CYCLES = listOf("DAILY" to "Daily", "WEEKLY" to "Weekly", "BI_WEEKLY" to "Bi-Weekly", "MANUAL" to "Manual")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminVendorCommissionTab(
    vm: EmoKartViewModel,
    config: VendorCommissionConfig,
    commissionEngine: CommissionEngineSettings,
    vendors: List<Vendor>,
    orders: List<Order>,
    withdrawals: List<WithdrawalRequest>,
    auditLogs: List<CommissionAuditLog>,
    deliverySettings: DeliverySettings = DeliverySettings()
) {
    val context = LocalContext.current
    var activeSection by remember { mutableStateOf("GLOBAL") } // GLOBAL, VENDORS, PAYOUTS, AUDIT
    var editingVendor by remember { mutableStateOf<Vendor?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Vendor Commission & Payouts",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Configure global defaults for all vendors, manage per-vendor custom overrides with effective dates, settle payouts, and inspect the audit trail.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = activeSection == "GLOBAL",
                        onClick = { activeSection = "GLOBAL" },
                        leadingIcon = { Icon(Icons.Rounded.Tune, null, Modifier.size(16.dp)) },
                        label = { Text("Global Rules") },
                        modifier = Modifier.testTag("vc_subtab_global")
                    )
                    FilterChip(
                        selected = activeSection == "VENDORS",
                        onClick = { activeSection = "VENDORS" },
                        leadingIcon = { Icon(Icons.Rounded.Storefront, null, Modifier.size(16.dp)) },
                        label = { Text("Vendors (${vendors.size})") },
                        modifier = Modifier.testTag("vc_subtab_vendors")
                    )
                    FilterChip(
                        selected = activeSection == "PAYOUTS",
                        onClick = { activeSection = "PAYOUTS" },
                        leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, null, Modifier.size(16.dp)) },
                        label = { Text("Payouts (${withdrawals.count { it.role == "VENDOR" }})") },
                        modifier = Modifier.testTag("vc_subtab_payouts")
                    )
                    FilterChip(
                        selected = activeSection == "AUDIT",
                        onClick = { activeSection = "AUDIT" },
                        leadingIcon = { Icon(Icons.Rounded.History, null, Modifier.size(16.dp)) },
                        label = { Text("Audit Log (${auditLogs.size})") },
                        modifier = Modifier.testTag("vc_subtab_audit")
                    )
                }
            }
        }

        when (activeSection) {
            "GLOBAL" -> {
                item {
                    GlobalVendorCommissionCard(
                        vm = vm,
                        config = config,
                        commissionEngine = commissionEngine,
                        vendorCount = vendors.size,
                        livePlatformFee = deliverySettings.platformFee
                    )
                }
            }

            "VENDORS" -> {
                item {
                    VendorDirectorySection(
                        vm = vm,
                        config = config,
                        vendors = vendors,
                        orders = orders,
                        withdrawals = withdrawals,
                        onEditVendor = { editingVendor = it }
                    )
                }
            }

            "PAYOUTS" -> {
                item {
                    VendorPayoutsDashboardSection(
                        vm = vm,
                        context = context,
                        config = config,
                        vendors = vendors,
                        orders = orders,
                        withdrawals = withdrawals
                    )
                }
            }

            "AUDIT" -> {
                if (auditLogs.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "No commission audit entries recorded yet. Save global rules or a per-vendor override to log changes here.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(auditLogs, key = { it.id }) { log ->
                        AuditLogCard(log)
                    }
                }
            }
        }
    }

    editingVendor?.let { vendor ->
        VendorCommissionOverrideDialog(
            vendor = vendor,
            globalConfig = config,
            onDismiss = { editingVendor = null },
            onResetToGlobal = {
                vm.adminResetVendorCommissionToGlobal(vendor)
                editingVendor = null
            },
            onSave = { useGlobal, model, pct, flat, base, cycle, minThresh, fromMs, toMs, note ->
                vm.adminSaveVendorCommissionOverride(
                    vendor = vendor,
                    useGlobal = useGlobal,
                    commissionModel = model,
                    commissionRate = pct,
                    flatCommissionFee = flat,
                    calculationBase = base,
                    payoutCycle = cycle,
                    minPayoutThreshold = minThresh,
                    effectiveFromMillis = fromMs,
                    effectiveToMillis = toMs,
                    note = note
                )
                editingVendor = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalVendorCommissionCard(
    vm: EmoKartViewModel,
    config: VendorCommissionConfig,
    commissionEngine: CommissionEngineSettings,
    vendorCount: Int,
    livePlatformFee: Double = 5.0
) {
    var model by remember(config) { mutableStateOf(config.commissionModel) }
    var pctText by remember(config) { mutableStateOf(config.defaultCommissionPercent.toString()) }
    var flatText by remember(config) { mutableStateOf(config.defaultFlatFeePerOrder.toString()) }
    var calcBase by remember(config) { mutableStateOf(config.calculationBase) }
    var payoutCycle by remember(config) { mutableStateOf(config.payoutCycle) }
    var minThresholdText by remember(config) { mutableStateOf(config.minPayoutThreshold.toString()) }
    var applyAllExisting by remember(config) { mutableStateOf(config.applyMode == "ALL_EXISTING") }

    val draftConfig = VendorCommissionConfig(
        commissionModel = model,
        defaultCommissionPercent = pctText.toDoubleOrNull() ?: 0.0,
        defaultFlatFeePerOrder = flatText.toDoubleOrNull() ?: 0.0,
        calculationBase = calcBase,
        payoutCycle = payoutCycle,
        minPayoutThreshold = minThresholdText.toDoubleOrNull() ?: 0.0,
        applyMode = if (applyAllExisting) "ALL_EXISTING" else "NEW_ONLY"
    )
    val preview = remember(draftConfig, commissionEngine, livePlatformFee) {
        VendorCommissionCalculator.calculate(
            vendor = Vendor(useGlobalCommission = true),
            globalConfig = draftConfig,
            subtotal = 500.0,
            packagingFee = 20.0,
            deliveryFee = 35.0,
            platformFee = livePlatformFee,
            engine = commissionEngine
        )
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Global Default Rules (All Vendors)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Applies to every vendor using Global Default. Individual vendors with Custom Overrides keep their custom terms unless you choose 'Apply to all existing vendors'.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text("Commission Model", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                COMMISSION_MODELS.forEach { (code, label) ->
                    FilterChip(
                        selected = model == code,
                        onClick = { model = code },
                        label = { Text(label) },
                        modifier = Modifier.testTag("global_model_$code")
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (model != "FLAT") {
                    OutlinedTextField(
                        value = pctText,
                        onValueChange = { pctText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Commission %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("global_comm_pct_input")
                    )
                }
                if (model != "PERCENTAGE") {
                    OutlinedTextField(
                        value = flatText,
                        onValueChange = { flatText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Flat Fee / Order (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("global_comm_flat_input")
                    )
                }
            }

            Text("Commissionable Base", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CALC_BASES.forEach { (code, label) ->
                    FilterChip(selected = calcBase == code, onClick = { calcBase = code }, label = { Text(label) })
                }
            }

            Text("Global Payout Schedule", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PAYOUT_CYCLES.forEach { (code, label) ->
                    FilterChip(selected = payoutCycle == code, onClick = { payoutCycle = code }, label = { Text(label) })
                }
            }

            OutlinedTextField(
                value = minThresholdText,
                onValueChange = { minThresholdText = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Minimum Payout Threshold (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("global_min_payout_input")
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Rollout Scope", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !applyAllExisting,
                            onClick = { applyAllExisting = false },
                            label = { Text("New & Global-Default Vendors Only") }
                        )
                        FilterChip(
                            selected = applyAllExisting,
                            onClick = { applyAllExisting = true },
                            label = { Text("Sync All Existing Vendors ($vendorCount)") }
                        )
                    }
                    Text(
                        if (applyAllExisting) "Warning: Resets all existing vendors (including custom overrides) to these global rules."
                        else "Preserves existing per-vendor custom overrides; future orders for global-default vendors use these rates.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Simulation Card
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Live Preview — Sample ₹500 Order (+₹20 Pkg, ₹35 Deliv, ₹10 Plat)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("Base: ${FormatUtils.inr(preview.commissionableBase)} • Platform Commission: -${FormatUtils.inr(preview.totalCommission)}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "GST/TCS/TDS: -${FormatUtils.inr(preview.gstOnCommission + preview.tcsAmount + preview.vendorTdsAmount)} • Net Vendor Payout: ${FormatUtils.inr(preview.netVendorEarnings)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = ZomatoEmerald
                    )
                }
            }

            Button(
                onClick = { vm.adminSaveVendorCommissionConfig(draftConfig, applyAllExisting) },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_global_vendor_commission_btn")
            ) {
                Text(if (applyAllExisting) "Save & Apply to All Vendors" else "Save Global Vendor Rules")
            }
        }
    }
}

@Composable
private fun VendorDirectorySection(
    vm: EmoKartViewModel,
    config: VendorCommissionConfig,
    vendors: List<Vendor>,
    orders: List<Order>,
    withdrawals: List<WithdrawalRequest>,
    onEditVendor: (Vendor) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, GLOBAL, CUSTOM

    val filtered = remember(vendors, search, filterMode) {
        vendors.filter { v ->
            val matchesQuery = search.isBlank() ||
                v.shopName.contains(search, ignoreCase = true) ||
                v.pinCode.contains(search, ignoreCase = true)
            val isCustom = !v.useGlobalCommission
            val matchesMode = when (filterMode) {
                "GLOBAL" -> !isCustom
                "CUSTOM" -> isCustom
                else -> true
            }
            matchesQuery && matchesMode
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Search vendor or PIN code...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("All (${vendors.size})") })
            FilterChip(
                selected = filterMode == "GLOBAL",
                onClick = { filterMode = "GLOBAL" },
                label = { Text("Global (${vendors.count { it.useGlobalCommission }})") }
            )
            FilterChip(
                selected = filterMode == "CUSTOM",
                onClick = { filterMode = "CUSTOM" },
                label = { Text("Custom (${vendors.count { !it.useGlobalCommission }})") }
            )
        }

        if (filtered.isEmpty()) {
            Text("No matching vendors found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            filtered.forEach { vendor ->
                val resolvedRule = VendorCommissionCalculator.resolveRule(vendor, config)
                val deliveredOrders = orders.filter { it.vendorId == vendor.id && it.status == "DELIVERED" }
                val totalNet = deliveredOrders.sumOf { it.vendorNetAmount }
                val withdrawn = withdrawals.filter { it.accountId == vendor.accountId && it.status !in listOf("REJECTED", "FAILED") }.sumOf { it.amount }
                val pendingBalance = (totalNet - withdrawn).coerceAtLeast(0.0)
                val isOverrideFlagged = !vendor.useGlobalCommission

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vendor.shopName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${vendor.category} • PIN ${vendor.pinCode} • Tier: ${vendor.merchantTier}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                color = if (isOverrideFlagged) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isOverrideFlagged) "Custom Override" else "Global Default",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOverrideFlagged) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            "Active Rule: ${VendorCommissionCalculator.formatRuleSummary(resolvedRule)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (isOverrideFlagged && (vendor.commissionEffectiveFromMillis != null || vendor.commissionEffectiveToMillis != null)) {
                            val fromLabel = vendor.commissionEffectiveFromMillis?.let { formatDateShort(it) } ?: "Immediate"
                            val toLabel = vendor.commissionEffectiveToMillis?.let { formatDateShort(it) } ?: "No expiry"
                            Text(
                                "Scheduled Effective Window: $fromLabel → $toLabel" +
                                    if (!resolvedRule.isCustomOverride) " (Currently outside window — using Global Default)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Delivered Net: ${FormatUtils.inr(totalNet)}", style = MaterialTheme.typography.labelMedium)
                            Text("Pending Bal: ${FormatUtils.inr(pendingBalance)}", style = MaterialTheme.typography.labelMedium, color = ZomatoEmerald, fontWeight = FontWeight.Bold)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onEditVendor(vendor) },
                                modifier = Modifier.weight(1f).testTag("edit_vendor_override_${vendor.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Configure Override")
                            }
                            if (isOverrideFlagged) {
                                OutlinedButton(
                                    onClick = { vm.adminResetVendorCommissionToGlobal(vendor) },
                                    modifier = Modifier.testTag("reset_vendor_global_${vendor.id}")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VendorPayoutsDashboardSection(
    vm: EmoKartViewModel,
    context: Context,
    config: VendorCommissionConfig,
    vendors: List<Vendor>,
    orders: List<Order>,
    withdrawals: List<WithdrawalRequest>
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var roleFilter by remember { mutableStateOf("VENDOR") } // VENDOR, PARTNER, ALL

    val roleWithdrawals = remember(withdrawals, roleFilter) {
        if (roleFilter == "ALL") withdrawals else withdrawals.filter { it.role.equals(roleFilter, ignoreCase = true) }
    }
    val filteredWithdrawals = remember(roleWithdrawals, statusFilter) {
        if (statusFilter == "ALL") roleWithdrawals
        else roleWithdrawals.filter { it.status.equals(statusFilter, ignoreCase = true) }
    }

    val pendingList = remember(roleWithdrawals) { roleWithdrawals.filter { it.status == "PENDING" } }
    val processingList = remember(roleWithdrawals) { roleWithdrawals.filter { it.status == "PROCESSING" } }
    val paidTotal = remember(roleWithdrawals) { roleWithdrawals.filter { it.status == "PAID" }.sumOf { it.amount } }
    val pendingTotal = remember(pendingList, processingList) { pendingList.sumOf { it.amount } + processingList.sumOf { it.amount } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Summary Dashboard Card
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Payouts & Settlement Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Pending / Processing", style = MaterialTheme.typography.labelSmall)
                        Text(FormatUtils.inr(pendingTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Total Paid Out", style = MaterialTheme.typography.labelSmall)
                        Text(FormatUtils.inr(paidTotal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ZomatoEmerald)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val csv = buildPayoutStatementCsv(vendors, orders, roleWithdrawals, config)
                            shareAndCopyCsv(context, csv)
                            vm.showMessage("CSV payout statement copied & ready to share!")
                        },
                        modifier = Modifier.weight(1f).testTag("export_payout_csv_btn")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export CSV")
                    }
                    if (pendingList.isNotEmpty()) {
                        Button(
                            onClick = {
                                vm.adminBatchUpdateWithdrawals(pendingList, "PROCESSING", "Queued in Admin batch payout")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Batch Process (${pendingList.size})")
                        }
                    }
                }
                if (processingList.isNotEmpty()) {
                    Button(
                        onClick = {
                            vm.adminBatchUpdateWithdrawals(processingList, "PAID", "Batch settled via NEFT/UPI")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ZomatoEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Settle All Processing (${processingList.size} • ${FormatUtils.inr(processingList.sumOf { it.amount })})")
                    }
                }
            }
        }

        // Pending Vendor Balances overview
        if (vendors.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Scheduled Vendor Balances", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    vendors.take(8).forEach { v ->
                        val rule = VendorCommissionCalculator.resolveRule(v, config)
                        val net = orders.filter { it.vendorId == v.id && it.status == "DELIVERED" }.sumOf { it.vendorNetAmount }
                        val committed = withdrawals.filter { it.accountId == v.accountId && it.status !in listOf("REJECTED", "FAILED") }.sumOf { it.amount }
                        val due = (net - committed).coerceAtLeast(0.0)
                        val eligible = due >= rule.minPayoutThreshold
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.shopName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text("${rule.payoutCycle} • Min ${FormatUtils.inr(rule.minPayoutThreshold)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(FormatUtils.inr(due), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (eligible) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(if (eligible) "Eligible" else "Below min", style = MaterialTheme.typography.labelSmall, color = if (eligible) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }

        // Role & Status Filters
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("VENDOR" to "Vendors", "PARTNER" to "Partners", "ALL" to "All Roles").forEach { (r, label) ->
                FilterChip(selected = roleFilter == r, onClick = { roleFilter = r }, label = { Text(label) })
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL", "PENDING", "PROCESSING", "PAID", "FAILED", "REJECTED").forEach { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { statusFilter = st },
                    label = { Text(st) }
                )
            }
        }

        if (filteredWithdrawals.isEmpty()) {
            Text("No payout requests match this filter.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            filteredWithdrawals.forEach { w ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${w.requesterName} (${w.role})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("To: ${w.upiOrBank} • Cycle: ${w.settlementCycle ?: "WEEKLY"}", style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(FormatUtils.inr(w.amount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                PayoutStatusBadge(w.status)
                            }
                        }
                        if (!w.payoutReference.isNullOrBlank() || !w.batchId.isNullOrBlank() || !w.adminNote.isNullOrBlank()) {
                            Text(
                                listOfNotNull(
                                    w.batchId?.let { "Batch: $it" },
                                    w.payoutReference?.let { "UTR: $it" },
                                    w.adminNote
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (w.status in listOf("PENDING", "PROCESSING", "APPROVED")) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (w.status == "PENDING") {
                                    OutlinedButton(onClick = { vm.adminUpdateWithdrawal(w, "PROCESSING", "Initiated bank/UPI transfer") }) {
                                        Text("Processing")
                                    }
                                }
                                Button(
                                    onClick = {
                                        val utr = "UTR${System.currentTimeMillis() % 10000000}"
                                        vm.adminUpdateWithdrawal(w, "PAID", "Settled via Admin Dashboard", payoutReference = utr)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ZomatoEmerald)
                                ) {
                                    Text("Mark Paid")
                                }
                                OutlinedButton(
                                    onClick = { vm.adminUpdateWithdrawal(w, "FAILED", "Bank/UPI transfer failed — balance unlocked") },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("Fail")
                                }
                                TextButton(
                                    onClick = { vm.adminUpdateWithdrawal(w, "REJECTED", "Rejected by Admin") }
                                ) {
                                    Text("Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PayoutStatusBadge(status: String) {
    val ext = com.example.ui.theme.LocalEmoKartExtendedColors.current
    val (bg, fg) = when (status.uppercase()) {
        "PAID" -> ext.statusSuccessBg to ext.onStatusSuccessBg
        "PROCESSING", "APPROVED" -> ext.statusWarningBg to ext.onStatusWarningBg
        "FAILED", "REJECTED" -> ext.statusErrorBg to ext.onStatusErrorBg
        else -> ext.statusWarningBg to ext.onStatusWarningBg
    }
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = status.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AuditLogCard(log: CommissionAuditLog) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    if (log.scope == "GLOBAL") "GLOBAL RULE UPDATE" else "VENDOR: ${log.vendorName ?: log.vendorId}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(FormatUtils.dateTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Before: ${log.previousSummary}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("After: ${log.newSummary}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            if (log.effectiveFromMillis != null || log.effectiveToMillis != null) {
                Text(
                    "Effective: ${log.effectiveFromMillis?.let { formatDateShort(it) } ?: "Now"} → ${log.effectiveToMillis?.let { formatDateShort(it) } ?: "Open"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            if (!log.note.isNullOrBlank()) {
                Text("Note: ${log.note}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VendorCommissionOverrideDialog(
    vendor: Vendor,
    globalConfig: VendorCommissionConfig,
    onDismiss: () -> Unit,
    onResetToGlobal: () -> Unit,
    onSave: (
        useGlobal: Boolean,
        model: String,
        pct: Double,
        flat: Double,
        base: String,
        cycle: String,
        minThresh: Double,
        fromMs: Long?,
        toMs: Long?,
        note: String?
    ) -> Unit
) {
    var useCustom by remember(vendor.id) { mutableStateOf(!vendor.useGlobalCommission) }
    var model by remember(vendor.id) { mutableStateOf(if (vendor.useGlobalCommission) globalConfig.commissionModel else vendor.commissionModel) }
    var pctText by remember(vendor.id) { mutableStateOf((if (vendor.useGlobalCommission) globalConfig.defaultCommissionPercent else vendor.commissionRate).toString()) }
    var flatText by remember(vendor.id) { mutableStateOf((if (vendor.useGlobalCommission) globalConfig.defaultFlatFeePerOrder else vendor.flatCommissionFee).toString()) }
    var calcBase by remember(vendor.id) { mutableStateOf(if (vendor.useGlobalCommission) globalConfig.calculationBase else vendor.calculationBase) }
    var cycle by remember(vendor.id) { mutableStateOf(if (vendor.useGlobalCommission) globalConfig.payoutCycle else vendor.payoutCycle) }
    var minThreshText by remember(vendor.id) { mutableStateOf((if (vendor.useGlobalCommission) globalConfig.minPayoutThreshold else vendor.minPayoutThreshold).toString()) }
    var startDateStr by remember(vendor.id) { mutableStateOf(vendor.commissionEffectiveFromMillis?.let { formatDateIso(it) } ?: "") }
    var endDateStr by remember(vendor.id) { mutableStateOf(vendor.commissionEffectiveToMillis?.let { formatDateIso(it) } ?: "") }
    var note by remember(vendor.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commission & Payout: ${vendor.shopName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Custom Override", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (useCustom) "Overrides global rules for future orders" else "Inheriting Global Default",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = useCustom, onCheckedChange = { useCustom = it })
                }

                if (!useCustom) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Global Default: ${VendorCommissionCalculator.formatRuleSummary(VendorCommissionCalculator.resolveRule(Vendor(useGlobalCommission = true), globalConfig))}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    Text("Commission Model", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        COMMISSION_MODELS.forEach { (code, label) ->
                            FilterChip(selected = model == code, onClick = { model = code }, label = { Text(label) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (model != "FLAT") {
                            OutlinedTextField(
                                value = pctText,
                                onValueChange = { pctText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Rate (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (model != "PERCENTAGE") {
                            OutlinedTextField(
                                value = flatText,
                                onValueChange = { flatText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Flat (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text("Base", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CALC_BASES.forEach { (code, label) ->
                            FilterChip(selected = calcBase == code, onClick = { calcBase = code }, label = { Text(label) })
                        }
                    }
                    Text("Payout Cycle", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PAYOUT_CYCLES.forEach { (code, label) ->
                            FilterChip(selected = cycle == code, onClick = { cycle = code }, label = { Text(label) })
                        }
                    }
                    OutlinedTextField(
                        value = minThreshText,
                        onValueChange = { minThreshText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Min Payout Threshold (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Effective Dates (Optional — YYYY-MM-DD)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startDateStr,
                            onValueChange = { startDateStr = it.take(10) },
                            label = { Text("Start Date") },
                            placeholder = { Text("2026-12-10") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endDateStr,
                            onValueChange = { endDateStr = it.take(10) },
                            label = { Text("End Date") },
                            placeholder = { Text("2027-03-31") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Audit Reason / Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!vendor.useGlobalCommission) {
                        OutlinedButton(onClick = onResetToGlobal, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("One-Click Reset to Global Default")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val fromMs = parseDateIsoToMillis(startDateStr, endOfDay = false)
                    val toMs = parseDateIsoToMillis(endDateStr, endOfDay = true)
                    onSave(
                        !useCustom,
                        model,
                        pctText.toDoubleOrNull() ?: globalConfig.defaultCommissionPercent,
                        flatText.toDoubleOrNull() ?: globalConfig.defaultFlatFeePerOrder,
                        calcBase,
                        cycle,
                        minThreshText.toDoubleOrNull() ?: globalConfig.minPayoutThreshold,
                        fromMs,
                        toMs,
                        note
                    )
                }
            ) { Text("Save Rule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun formatDateIso(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

private fun formatDateShort(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(millis))

private fun parseDateIsoToMillis(raw: String, endOfDay: Boolean): Long? {
    val clean = raw.trim()
    if (clean.length != 10) return null
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(clean)?.time ?: return null
        if (endOfDay) parsed + (24L * 60L * 60L * 1000L - 1000L) else parsed
    }.getOrNull()
}

private fun buildPayoutStatementCsv(
    vendors: List<Vendor>,
    orders: List<Order>,
    withdrawals: List<WithdrawalRequest>,
    config: VendorCommissionConfig
): String {
    val sb = StringBuilder()
    sb.appendLine("Type,ID,Name,RoleOrCategory,RuleMode,GrossOrAmount,Commission,Taxes,NetOrStatus,Destination,Cycle,Reference")
    vendors.forEach { v ->
        val rule = VendorCommissionCalculator.resolveRule(v, config)
        val delivered = orders.filter { it.vendorId == v.id && it.status == "DELIVERED" }
        val gross = delivered.sumOf { it.subtotal + it.packagingFee }
        val comm = delivered.sumOf { it.commissionAmount }
        val tax = delivered.sumOf { it.gstAmount + it.tcsAmount + it.vendorTdsAmount }
        val net = delivered.sumOf { it.vendorNetAmount }
        sb.appendLine("VENDOR_SUMMARY,${v.id},\"${v.shopName.replace("\"", "'")}\",${v.category},${if (rule.isCustomOverride) "CUSTOM" else "GLOBAL"},$gross,$comm,$tax,$net,,${rule.payoutCycle},")
    }
    withdrawals.forEach { w ->
        sb.appendLine("WITHDRAWAL,${w.id},\"${w.requesterName.replace("\"", "'")}\",${w.role},,${w.amount},0,0,${w.status},\"${w.upiOrBank.replace("\"", "'")}\",${w.settlementCycle ?: "WEEKLY"},${w.payoutReference ?: ""}")
    }
    return sb.toString()
}

private fun shareAndCopyCsv(context: Context, csv: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("Aaharee Payout Statement CSV", csv))
    }
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Aaharee Vendor Payout Statement")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Export Payout Statement (CSV)"))
    }
}
