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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Account
import com.example.model.CommissionEngineSettings
import com.example.model.DeliverySettings
import com.example.model.Order
import com.example.model.UpiConfigSettings
import com.example.model.Vendor
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

@Composable
fun AdminDeliverySettingsTab(
    vm: EmoKartViewModel,
    settings: DeliverySettings,
    upiConfig: UpiConfigSettings = UpiConfigSettings()
) {
    var enableShopWiseMinOrder by remember(settings) { mutableStateOf(settings.enableShopWiseMinOrder) }
    var globalMinOrder by remember(settings) { mutableStateOf(settings.globalMinOrderAmount.toString()) }
    var freeDeliveryAmt by remember(settings) { mutableStateOf(settings.freeDeliveryAmount.toString()) }
    var baseDeliveryCharge by remember(settings) { mutableStateOf(settings.baseDeliveryCharge.toString()) }
    var perKmCharge by remember(settings) { mutableStateOf(settings.perKmCharge.toString()) }
    var deliveryRadiusKm by remember(settings) { mutableStateOf(settings.deliveryRadiusKm.toString()) }
    var platformFee by remember(settings) { mutableStateOf(settings.platformFee.toString()) }
    var partnerDispatchRadiusKm by remember(settings) { mutableStateOf(settings.partnerDispatchRadiusKm.toString()) }
    var offerTimeoutSec by remember(settings) { mutableStateOf(settings.offerTimeoutSeconds.toString()) }
    var codEnabled by remember(settings) { mutableStateOf(settings.codEnabled) }

    var upiEnabled by remember(upiConfig) { mutableStateOf(upiConfig.upiEnabled) }
    var merchantUpiId by remember(upiConfig) { mutableStateOf(upiConfig.merchantUpiId) }
    var merchantPayeeName by remember(upiConfig) { mutableStateOf(upiConfig.merchantPayeeName) }
    var merchantCode by remember(upiConfig) { mutableStateOf(upiConfig.merchantCode) }
    var txNotePrefix by remember(upiConfig) { mutableStateOf(upiConfig.transactionNotePrefix) }

    val parsedBase = baseDeliveryCharge.toDoubleOrNull() ?: settings.baseDeliveryCharge
    val parsedPerKm = perKmCharge.toDoubleOrNull() ?: settings.perKmCharge
    val parsedFree = freeDeliveryAmt.toDoubleOrNull() ?: settings.freeDeliveryAmount
    val parsedPlatformFee = platformFee.toDoubleOrNull() ?: settings.platformFee
    val parsedMin = globalMinOrder.toDoubleOrNull() ?: settings.globalMinOrderAmount
    val parsedRadius = deliveryRadiusKm.toDoubleOrNull() ?: settings.deliveryRadiusKm

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (codEnabled) ZomatoEmerald else MaterialTheme.colorScheme.error
                )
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
                                Icons.Rounded.Payments,
                                contentDescription = null,
                                tint = if (codEnabled) ZomatoEmerald else MaterialTheme.colorScheme.error
                            )
                            Column {
                                Text(
                                    "Cash on Delivery (COD)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (codEnabled) "ON — Customers can place COD orders at checkout"
                                    else "OFF — COD hidden & blocked at customer checkout",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = codEnabled,
                            onCheckedChange = { enabled ->
                                codEnabled = enabled
                                vm.adminSetCodEnabled(enabled)
                            },
                            modifier = Modifier.testTag("admin_cod_enabled_switch")
                        )
                    }
                    Surface(
                        color = if (codEnabled) ZomatoEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (codEnabled) "COD Status: ENABLED (Instant live switch)"
                            else "COD Status: DISABLED — Only UPI & Online payments allowed",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (codEnabled) ZomatoEmerald else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Delivery & Checkout Rules", style = MaterialTheme.typography.headlineSmall)
                    }

                    Surface(
                        color = if (enableShopWiseMinOrder) ZomatoEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Enable Shop-wise Minimum Order Amount",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (enableShopWiseMinOrder)
                                        "The minimum order amount is managed dynamically by individual shops."
                                    else
                                        "The minimum order amount set below acts as a global rule for all orders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = enableShopWiseMinOrder,
                                onCheckedChange = { enableShopWiseMinOrder = it },
                                modifier = Modifier.testTag("admin_shop_wise_min_order_switch")
                            )
                        }
                    }

                    DecimalField(
                        value = globalMinOrder,
                        onValueChange = { globalMinOrder = it },
                        label = "Global Minimum Order Amount (₹)",
                        testTag = "admin_global_min_order_input"
                    )
                    DecimalField(
                        value = freeDeliveryAmt,
                        onValueChange = { freeDeliveryAmt = it },
                        label = "Free Delivery Amount (₹)",
                        testTag = "admin_free_delivery_input"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalField(
                            value = baseDeliveryCharge,
                            onValueChange = { baseDeliveryCharge = it },
                            label = "Base Delivery Charge (₹)",
                            modifier = Modifier.weight(1f),
                            testTag = "admin_base_delivery_input"
                        )
                        DecimalField(
                            value = perKmCharge,
                            onValueChange = { perKmCharge = it },
                            label = "Per KM Charge (₹)",
                            modifier = Modifier.weight(1f),
                            testTag = "admin_per_km_input"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalField(
                            value = deliveryRadiusKm,
                            onValueChange = { deliveryRadiusKm = it },
                            label = "Delivery Radius (KM)",
                            modifier = Modifier.weight(1f),
                            testTag = "admin_delivery_radius_input"
                        )
                        DecimalField(
                            value = platformFee,
                            onValueChange = { platformFee = it },
                            label = "Platform Fee (₹)",
                            modifier = Modifier.weight(1f),
                            testTag = "admin_platform_fee_input"
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DecimalField(
                            value = partnerDispatchRadiusKm,
                            onValueChange = { partnerDispatchRadiusKm = it },
                            label = "Rider Dispatch Radius (KM)",
                            modifier = Modifier.weight(1f),
                            testTag = "admin_dispatch_radius_input"
                        )
                        OutlinedTextField(
                            value = offerTimeoutSec,
                            onValueChange = { offerTimeoutSec = it.filter(Char::isDigit) },
                            label = { Text("Offer Alert Timeout (sec)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_offer_timeout_input")
                        )
                    }

                    Button(
                        onClick = {
                            vm.adminSaveDeliverySettings(
                                DeliverySettings(
                                    enableShopWiseMinOrder = enableShopWiseMinOrder,
                                    globalMinOrderAmount = globalMinOrder.toDoubleOrNull() ?: settings.globalMinOrderAmount,
                                    freeDeliveryAmount = freeDeliveryAmt.toDoubleOrNull() ?: settings.freeDeliveryAmount,
                                    baseDeliveryCharge = baseDeliveryCharge.toDoubleOrNull() ?: settings.baseDeliveryCharge,
                                    perKmCharge = perKmCharge.toDoubleOrNull() ?: settings.perKmCharge,
                                    deliveryRadiusKm = deliveryRadiusKm.toDoubleOrNull() ?: settings.deliveryRadiusKm,
                                    platformFee = platformFee.toDoubleOrNull() ?: settings.platformFee,
                                    partnerDispatchRadiusKm = partnerDispatchRadiusKm.toDoubleOrNull() ?: settings.partnerDispatchRadiusKm,
                                    offerTimeoutSeconds = (offerTimeoutSec.toIntOrNull() ?: settings.offerTimeoutSeconds).coerceIn(10, 180),
                                    codEnabled = codEnabled
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_delivery_settings_button")
                    ) {
                        Text("Save Delivery Settings")
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("UPI Payment Gateway Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Customer UPI Payments", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = upiEnabled,
                            onCheckedChange = { upiEnabled = it },
                            modifier = Modifier.testTag("admin_upi_enabled_switch")
                        )
                    }
                    OutlinedTextField(
                        value = merchantUpiId,
                        onValueChange = { merchantUpiId = it },
                        label = { Text("Merchant VPA / UPI ID (e.g., emokart@okaxis)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_upi_id_input")
                    )
                    OutlinedTextField(
                        value = merchantPayeeName,
                        onValueChange = { merchantPayeeName = it },
                        label = { Text("Payee Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = merchantCode,
                            onValueChange = { merchantCode = it },
                            label = { Text("Merchant Code (MCC)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = txNotePrefix,
                            onValueChange = { txNotePrefix = it },
                            label = { Text("Tx Note Prefix") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            vm.adminSaveUpiConfig(
                                UpiConfigSettings(
                                    upiEnabled = upiEnabled,
                                    merchantUpiId = merchantUpiId.trim().ifBlank { "emokart@okaxis" },
                                    merchantPayeeName = merchantPayeeName.trim().ifBlank { "EmoKart Marketplace" },
                                    merchantCode = merchantCode.trim().ifBlank { "5411" },
                                    transactionNotePrefix = txNotePrefix.trim().ifBlank { "EmoKart Order" }
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_upi_config_button")
                    ) {
                        Text("Save UPI Configuration")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Live Checkout Fee Preview (3.5 km order)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    val sampleFee = parsedBase + 3.5 * parsedPerKm
                    Text(
                        "• Cash on Delivery (COD): ${if (codEnabled) "ON (Available)" else "OFF (Disabled)"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "• Min Order Rule: ${if (enableShopWiseMinOrder) "Per-Shop Dynamic" else "Global ${FormatUtils.inr(parsedMin)}"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• Below ${FormatUtils.inr(parsedFree)}: Delivery ${FormatUtils.inr(sampleFee)} + Platform ${FormatUtils.inr(parsedPlatformFee)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• At/Above ${FormatUtils.inr(parsedFree)}: Delivery ₹0.00 (FREE) + Platform ${FormatUtils.inr(parsedPlatformFee)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "• Max Service Radius: ${"%.1f".format(parsedRadius)} km",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCommissionEngineTab(
    vm: EmoKartViewModel,
    settings: CommissionEngineSettings,
    vendors: List<Vendor>,
    accounts: List<Account>,
    orders: List<Order>
) {
    val partners = remember(accounts) { accounts.filter { it.role == "PARTNER" } }
    val deliveredOrders = remember(orders) { orders.filter { it.status == "DELIVERED" } }
    val totalPlatRev = remember(deliveredOrders) { deliveredOrders.sumOf { it.platformNetRevenue } }
    val totalTaxHeld = remember(deliveredOrders) {
        deliveredOrders.sumOf { it.gstAmount + it.tcsAmount + it.vendorTdsAmount + it.riderTdsAmount }
    }
    val totalCodFloat = remember(partners) { partners.sumOf { it.codFloatBalance } }

    // Editable engine state
    var foodComm by remember(settings) { mutableStateOf(settings.foodCommissionPercent.toString()) }
    var bakeryComm by remember(settings) { mutableStateOf(settings.bakeryCommissionPercent.toString()) }
    var groceryComm by remember(settings) { mutableStateOf(settings.groceryCommissionPercent.toString()) }
    var vegComm by remember(settings) { mutableStateOf(settings.vegetablesCommissionPercent.toString()) }
    var tierDiscount by remember(settings) { mutableStateOf(settings.tieredVolumeDiscountPercent.toString()) }
    var excludePackaging by remember(settings) { mutableStateOf(settings.excludePackagingFromCommission) }
    var promoPlatformShare by remember(settings) { mutableStateOf(settings.promoPlatformSharePercent.toString()) }

    var riderBaseFee by remember(settings) { mutableStateOf(settings.riderBasePickupFee.toString()) }
    var riderPerKm by remember(settings) { mutableStateOf(settings.riderPerKmRate.toString()) }
    var riderWaitPay by remember(settings) { mutableStateOf(settings.riderWaitingPayPerMin.toString()) }
    var surgeMult by remember(settings) { mutableStateOf(settings.defaultSurgeMultiplier.toString()) }
    var batchBonus by remember(settings) { mutableStateOf(settings.batchOrderBonus.toString()) }
    var streakTarget by remember(settings) { mutableStateOf(settings.streakTargetOrders.toString()) }
    var streakBonus by remember(settings) { mutableStateOf(settings.streakBonusAmount.toString()) }
    var hourlyGuarantee by remember(settings) { mutableStateOf(settings.hourlyGuaranteeAmount.toString()) }
    var tipPassThrough by remember(settings) { mutableStateOf(settings.tipPassThroughPercent.toString()) }
    var codLimit by remember(settings) { mutableStateOf(settings.codLimitAmount.toString()) }

    var gstPct by remember(settings) { mutableStateOf(settings.gstOnCommissionPercent.toString()) }
    var tcsPct by remember(settings) { mutableStateOf(settings.tcsPercent.toString()) }
    var vendorTdsPct by remember(settings) { mutableStateOf(settings.vendorTdsPercent.toString()) }
    var riderTdsPct by remember(settings) { mutableStateOf(settings.riderTdsPercent.toString()) }
    var vendorCycle by remember(settings) { mutableStateOf(settings.vendorSettlementCycle) }
    var partnerCycle by remember(settings) { mutableStateOf(settings.partnerSettlementCycle) }

    var sectionFilter by remember { mutableStateOf("ENGINE") }
    var settleCodPartner by remember { mutableStateOf<Account?>(null) }
    var showAdjustmentDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Partner Commission & Ledger Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Net Platform Rev", style = MaterialTheme.typography.labelSmall)
                            Text(FormatUtils.inr(totalPlatRev), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("GST / TCS / TDS Held", style = MaterialTheme.typography.labelSmall)
                            Text(FormatUtils.inr(totalTaxHeld), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Rider COD Float", style = MaterialTheme.typography.labelSmall)
                            Text(FormatUtils.inr(totalCodFloat), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = sectionFilter == "ENGINE", onClick = { sectionFilter = "ENGINE" }, label = { Text("Rules & Tax Engine") })
                FilterChip(selected = sectionFilter == "COD", onClick = { sectionFilter = "COD" }, label = { Text("COD & Adjustments (${partners.size})") })
                FilterChip(selected = sectionFilter == "TIERS", onClick = { sectionFilter = "TIERS" }, label = { Text("Merchant Tiers (${vendors.size})") })
            }
        }

        if (sectionFilter == "ENGINE") {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("1. Merchant Commission & Packaging Split", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(foodComm, { foodComm = it }, "Food %", Modifier.weight(1f))
                            DecimalField(bakeryComm, { bakeryComm = it }, "Bakery %", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(groceryComm, { groceryComm = it }, "Grocery %", Modifier.weight(1f))
                            DecimalField(vegComm, { vegComm = it }, "Vegetables %", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(tierDiscount, { tierDiscount = it }, "Gold/Plat Tier Disc %", Modifier.weight(1f))
                            DecimalField(promoPlatformShare, { promoPlatformShare = it }, "Promo Plat. Share %", Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Exclude packaging fee from commissionable base", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(checked = excludePackaging, onCheckedChange = { excludePackaging = it })
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text("2. Delivery Partner Payout & COD Matrix", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(riderBaseFee, { riderBaseFee = it }, "Base Pickup (₹)", Modifier.weight(1f))
                            DecimalField(riderPerKm, { riderPerKm = it }, "Per KM Rate (₹)", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(riderWaitPay, { riderWaitPay = it }, "Wait Pay (₹/min)", Modifier.weight(1f))
                            DecimalField(surgeMult, { surgeMult = it }, "Surge Multiplier (x)", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(batchBonus, { batchBonus = it }, "Batch Bonus (₹)", Modifier.weight(1f))
                            DecimalField(hourlyGuarantee, { hourlyGuarantee = it }, "Hourly Min (₹)", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = streakTarget,
                                onValueChange = { streakTarget = it.filter(Char::isDigit) },
                                label = { Text("Streak Orders") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            DecimalField(streakBonus, { streakBonus = it }, "Streak Bonus (₹)", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(tipPassThrough, { tipPassThrough = it }, "Tip Pass-Through %", Modifier.weight(1f))
                            DecimalField(codLimit, { codLimit = it }, "COD Float Limit (₹)", Modifier.weight(1f), testTag = "admin_cod_limit_input")
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text("3. Statutory Taxes & Settlement Cycles", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(gstPct, { gstPct = it }, "GST on Comm %", Modifier.weight(1f))
                            DecimalField(tcsPct, { tcsPct = it }, "TCS %", Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(vendorTdsPct, { vendorTdsPct = it }, "Vendor TDS %", Modifier.weight(1f))
                            DecimalField(riderTdsPct, { riderTdsPct = it }, "Rider TDS %", Modifier.weight(1f))
                        }
                        Text("Merchant Settlement Cycle:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("WEEKLY", "BI_WEEKLY", "INSTANT").forEach { c ->
                                FilterChip(selected = vendorCycle == c, onClick = { vendorCycle = c }, label = { Text(c) })
                            }
                        }
                        Text("Delivery Partner Settlement Cycle:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("DAILY", "INSTANT").forEach { c ->
                                FilterChip(selected = partnerCycle == c, onClick = { partnerCycle = c }, label = { Text(c) })
                            }
                        }
                        Button(
                            onClick = {
                                vm.adminSaveCommissionEngine(
                                    CommissionEngineSettings(
                                        foodCommissionPercent = foodComm.toDoubleOrNull() ?: settings.foodCommissionPercent,
                                        bakeryCommissionPercent = bakeryComm.toDoubleOrNull() ?: settings.bakeryCommissionPercent,
                                        groceryCommissionPercent = groceryComm.toDoubleOrNull() ?: settings.groceryCommissionPercent,
                                        vegetablesCommissionPercent = vegComm.toDoubleOrNull() ?: settings.vegetablesCommissionPercent,
                                        tieredVolumeDiscountPercent = tierDiscount.toDoubleOrNull() ?: settings.tieredVolumeDiscountPercent,
                                        excludePackagingFromCommission = excludePackaging,
                                        promoPlatformSharePercent = promoPlatformShare.toDoubleOrNull() ?: settings.promoPlatformSharePercent,
                                        riderBasePickupFee = riderBaseFee.toDoubleOrNull() ?: settings.riderBasePickupFee,
                                        riderPerKmRate = riderPerKm.toDoubleOrNull() ?: settings.riderPerKmRate,
                                        riderWaitingPayPerMin = riderWaitPay.toDoubleOrNull() ?: settings.riderWaitingPayPerMin,
                                        defaultSurgeMultiplier = surgeMult.toDoubleOrNull() ?: settings.defaultSurgeMultiplier,
                                        batchOrderBonus = batchBonus.toDoubleOrNull() ?: settings.batchOrderBonus,
                                        streakTargetOrders = streakTarget.toIntOrNull() ?: settings.streakTargetOrders,
                                        streakBonusAmount = streakBonus.toDoubleOrNull() ?: settings.streakBonusAmount,
                                        hourlyGuaranteeAmount = hourlyGuarantee.toDoubleOrNull() ?: settings.hourlyGuaranteeAmount,
                                        tipPassThroughPercent = tipPassThrough.toDoubleOrNull() ?: settings.tipPassThroughPercent,
                                        codLimitAmount = codLimit.toDoubleOrNull() ?: settings.codLimitAmount,
                                        gstOnCommissionPercent = gstPct.toDoubleOrNull() ?: settings.gstOnCommissionPercent,
                                        tcsPercent = tcsPct.toDoubleOrNull() ?: settings.tcsPercent,
                                        vendorTdsPercent = vendorTdsPct.toDoubleOrNull() ?: settings.vendorTdsPercent,
                                        riderTdsPercent = riderTdsPct.toDoubleOrNull() ?: settings.riderTdsPercent,
                                        vendorSettlementCycle = vendorCycle,
                                        partnerSettlementCycle = partnerCycle
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_save_commission_engine_button")
                        ) {
                            Text("Save Commission Engine Rules")
                        }
                    }
                }
            }
        } else if (sectionFilter == "COD") {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Ledger Adjustments & Clawbacks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Post partial item refunds, missing-item clawbacks, or surge bonuses directly to partner/merchant wallets & append-only ledger.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showAdjustmentDialog = true },
                            enabled = accounts.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().testTag("admin_open_adjustment_dialog_button")
                        ) {
                            Text("Record Adjustment / Clawback / Surge Bonus")
                        }
                    }
                }
            }
            item { Text("Partner COD Cash Float Reconciliation (Limit ${FormatUtils.inr(settings.codLimitAmount)})", style = MaterialTheme.typography.titleSmall) }
            if (partners.isEmpty()) {
                item { Text("No delivery partners registered yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(partners, key = { "cod_${it.id}" }) { partner ->
                val overLimit = settings.codLimitAmount > 0 && partner.codFloatBalance >= settings.codLimitAmount
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${partner.fullName} (@${partner.username})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "COD Float: ${FormatUtils.inr(partner.codFloatBalance)} / ${FormatUtils.inr(settings.codLimitAmount)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (overLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (overLimit) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                        OutlinedButton(
                            onClick = { settleCodPartner = partner },
                            enabled = partner.codFloatBalance > 0,
                            modifier = Modifier.testTag("settle_cod_${partner.id}")
                        ) { Text("Settle COD") }
                    }
                }
            }
        } else {
            item {
                Text("Merchant Volume Tiers & Packaging Fees", style = MaterialTheme.typography.titleSmall)
            }
            items(vendors, key = { "tier_${it.id}" }) { vendor ->
                var selectedTier by remember(vendor.id, vendor.merchantTier) { mutableStateOf(vendor.merchantTier) }
                var packText by remember(vendor.id, vendor.packagingFee) { mutableStateOf(vendor.packagingFee.toString()) }
                var minText by remember(vendor.id, vendor.minOrderAmount) { mutableStateOf(vendor.minOrderAmount.toString()) }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${vendor.shopName} • Comm ${vendor.commissionRate}%", style = MaterialTheme.typography.titleSmall)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("STANDARD", "GOLD", "PLATINUM").forEach { tier ->
                                FilterChip(selected = selectedTier == tier, onClick = { selectedTier = tier }, label = { Text(tier) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DecimalField(minText, { minText = it }, "Shop Min Order (₹)", Modifier.weight(1f))
                            DecimalField(packText, { packText = it }, "Packaging Fee (₹)", Modifier.weight(1f))
                        }
                        Button(
                            onClick = {
                                vm.adminSaveVendorDetails(
                                    vendor = vendor,
                                    shopName = vendor.shopName,
                                    categories = vendor.effectiveCategories(),
                                    dietaryType = vendor.dietaryType,
                                    pinCode = vendor.pinCode,
                                    extraPinsCsv = vendor.servicePinCodes.joinToString(", "),
                                    locality = vendor.locality,
                                    commissionRate = vendor.commissionRate,
                                    approved = vendor.approved,
                                    blocked = vendor.blocked,
                                    active = vendor.active,
                                    merchantTier = selectedTier,
                                    minOrderAmount = minText.toDoubleOrNull() ?: vendor.minOrderAmount,
                                    packagingFee = packText.toDoubleOrNull() ?: vendor.packagingFee
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Update Tier & Shop Rules") }
                    }
                }
            }
        }
    }

    settleCodPartner?.let { partner ->
        var amountText by remember(partner.id) { mutableStateOf(partner.codFloatBalance.toString()) }
        var note by remember { mutableStateOf("Cash deposited at hub") }
        AlertDialog(
            onDismissRequest = { settleCodPartner = null },
            title = { Text("Settle COD Cash: ${partner.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Outstanding COD Float: ${FormatUtils.inr(partner.codFloatBalance)}", style = MaterialTheme.typography.bodySmall)
                    DecimalField(amountText, { amountText = it }, "Amount Settled (₹)")
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Settlement Note") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminSettlePartnerCod(partner, amountText.toDoubleOrNull() ?: 0.0, note)
                    settleCodPartner = null
                }) { Text("Confirm Settlement") }
            },
            dismissButton = { TextButton(onClick = { settleCodPartner = null }) { Text("Cancel") } }
        )
    }

    if (showAdjustmentDialog && accounts.isNotEmpty()) {
        val partnerOrVendor = remember(accounts) { accounts.filter { it.role == "VENDOR" || it.role == "PARTNER" }.ifEmpty { accounts } }
        var target by remember { mutableStateOf(partnerOrVendor.first()) }
        var adjType by remember { mutableStateOf("ADJUSTMENT_CLAWBACK") }
        var direction by remember { mutableStateOf("DEBIT") }
        var amountText by remember { mutableStateOf("") }
        var orderIdText by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdjustmentDialog = false },
            title = { Text("Record Ledger Adjustment") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Target Account:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        partnerOrVendor.take(6).forEach { acc ->
                            FilterChip(selected = target.id == acc.id, onClick = { target = acc }, label = { Text("${acc.fullName} (${acc.role})") })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ADJUSTMENT_CLAWBACK" to "Clawback / Refund", "SURGE_BONUS" to "Surge / Streak Bonus").forEach { (code, lbl) ->
                            FilterChip(
                                selected = adjType == code,
                                onClick = {
                                    adjType = code
                                    direction = if (code == "SURGE_BONUS") "CREDIT" else "DEBIT"
                                },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("DEBIT", "CREDIT").forEach { dir ->
                            FilterChip(selected = direction == dir, onClick = { direction = dir }, label = { Text(dir) })
                        }
                    }
                    DecimalField(amountText, { amountText = it }, "Amount (₹)")
                    OutlinedTextField(value = orderIdText, onValueChange = { orderIdText = it }, label = { Text("Order ID (optional)") }, singleLine = true)
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason / Audit Note") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.adminRecordAdjustment(target, orderIdText, adjType, direction, amountText.toDoubleOrNull() ?: 0.0, reason)
                        showAdjustmentDialog = false
                    },
                    colors = if (direction == "DEBIT") ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) else ButtonDefaults.buttonColors()
                ) { Text("Post to Ledger") }
            },
            dismissButton = { TextButton(onClick = { showAdjustmentDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    testTag: String? = null
) {
    val mod = if (testTag != null) modifier.testTag(testTag) else modifier
    OutlinedTextField(
        value = value,
        onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() || it == '.' }) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = mod
    )
}
