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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Inventory2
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
import com.example.model.Vendor
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPlatformFeeSetupCard(
    vm: EmoKartViewModel,
    settings: DeliverySettings
) {
    val isFeeActive = settings.platformFee > 0.0
    var lastPositiveFee by remember {
        mutableStateOf(if (settings.platformFee > 0.0) settings.platformFee else 5.0)
    }
    var feeInput by remember(settings.platformFee) {
        mutableStateOf(
            if (settings.platformFee % 1.0 == 0.0) settings.platformFee.toInt().toString()
            else String.format(java.util.Locale.US, "%.2f", settings.platformFee)
        )
    }
    if (settings.platformFee > 0.0) {
        lastPositiveFee = settings.platformFee
    }

    val parsedInput = feeInput.toDoubleOrNull()
    val isValidInput = parsedInput != null && parsedInput in 0.0..1000.0
    val presets = listOf(0.0, 5.0, 10.0, 15.0, 20.0, 25.0)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isFeeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_platform_fee_card")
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
                        Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = if (isFeeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        Text(
                            "Platform Fee Setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Applied live to every customer order at checkout (₹0 – ₹1,000)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = isFeeActive,
                    onCheckedChange = { enabled ->
                        val nextFee = if (enabled) lastPositiveFee.coerceAtLeast(1.0) else 0.0
                        feeInput = if (nextFee % 1.0 == 0.0) nextFee.toInt().toString()
                        else String.format(java.util.Locale.US, "%.2f", nextFee)
                        vm.adminSetPlatformFee(nextFee)
                    },
                    modifier = Modifier.testTag("admin_platform_fee_switch")
                )
            }

            Surface(
                color = if (isFeeActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isFeeActive) {
                        "Active Platform Fee: ${FormatUtils.inr(settings.platformFee)} per order"
                    } else {
                        "Platform Fee: OFF (₹0.00 — Waived at checkout)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isFeeActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    val label = if (preset == 0.0) "₹0 (Free)" else "₹${preset.toInt()}"
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            feeInput = preset.toInt().toString()
                            if (preset > 0.0) lastPositiveFee = preset
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_platform_fee_preset_${preset.toInt()}")
                    )
                }
            }

            DecimalField(
                value = feeInput,
                onValueChange = { feeInput = it },
                label = "Custom Platform Fee (₹)",
                testTag = "admin_platform_fee_input"
            )

            if (!isValidInput) {
                Text(
                    "Enter a valid amount between ₹0 and ₹1,000.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val valueToSave = parsedInput ?: return@Button
                    if (valueToSave > 0.0) lastPositiveFee = valueToSave
                    vm.adminSetPlatformFee(valueToSave)
                },
                enabled = isValidInput,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_platform_fee_button")
            ) {
                Text(
                    if (parsedInput != null && parsedInput == 0.0) "Save Platform Fee (Waive ₹0)"
                    else if (parsedInput != null) "Save Platform Fee (${FormatUtils.inr(parsedInput)})"
                    else "Save Platform Fee"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOrderGstSetupCard(
    vm: EmoKartViewModel,
    settings: DeliverySettings
) {
    val isGstActive = settings.orderGstPercent > 0.0
    var lastPositiveGst by remember {
        mutableStateOf(if (settings.orderGstPercent > 0.0) settings.orderGstPercent else 5.0)
    }
    var gstInput by remember(settings.orderGstPercent) {
        mutableStateOf(
            if (settings.orderGstPercent % 1.0 == 0.0) settings.orderGstPercent.toInt().toString()
            else String.format(java.util.Locale.US, "%.2f", settings.orderGstPercent)
        )
    }
    if (settings.orderGstPercent > 0.0) {
        lastPositiveGst = settings.orderGstPercent
    }

    val parsedInput = gstInput.toDoubleOrNull()
    val isValidInput = parsedInput != null && parsedInput in 0.0..28.0
    val presets = listOf(0.0, 5.0, 12.0, 18.0, 28.0)

    fun formatPercent(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isGstActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_order_gst_card")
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
                        Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = "Order GST Setup",
                        tint = if (isGstActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        Text(
                            "Order GST Setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Shown to customers at checkout & printed on downloadable PDF bills (0% – 28%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = isGstActive,
                    onCheckedChange = { enabled ->
                        val nextGst = if (enabled) lastPositiveGst.coerceAtLeast(1.0) else 0.0
                        gstInput = formatPercent(nextGst)
                        vm.adminSetOrderGstPercent(nextGst)
                    },
                    modifier = Modifier.testTag("admin_order_gst_switch")
                )
            }

            Surface(
                color = if (isGstActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val activePctStr = formatPercent(settings.orderGstPercent)
                val halfPctStr = formatPercent(settings.orderGstPercent / 2.0)
                Text(
                    text = if (isGstActive) {
                        "Active Order GST: $activePctStr% (CGST $halfPctStr% + SGST $halfPctStr%) on items & packaging"
                    } else {
                        "Order GST: OFF (0% — No GST charged at checkout)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isGstActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Text(
                "Quick Indian GST Slabs",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    val isSelected = parsedInput != null && kotlin.math.abs(parsedInput - preset) < 0.01
                    val label = if (preset == 0.0) "0% (Off)" else "${preset.toInt()}%"
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            gstInput = preset.toInt().toString()
                            if (preset > 0.0) lastPositiveGst = preset
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_order_gst_preset_${preset.toInt()}")
                    )
                }
            }

            DecimalField(
                value = gstInput,
                onValueChange = { gstInput = it },
                label = "Custom Order GST (%)",
                testTag = "admin_order_gst_input"
            )

            if (!isValidInput) {
                Text(
                    "Enter a valid GST percentage between 0% and 28%.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val valueToSave = parsedInput ?: return@Button
                    if (valueToSave > 0.0) lastPositiveGst = valueToSave
                    vm.adminSetOrderGstPercent(valueToSave)
                },
                enabled = isValidInput,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_order_gst_button")
            ) {
                Text(
                    if (parsedInput != null && parsedInput == 0.0) "Save Order GST (Disable 0%)"
                    else if (parsedInput != null) "Save Order GST (${formatPercent(parsedInput)}%)"
                    else "Save Order GST"
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPackagingChargeSetupCard(
    vm: EmoKartViewModel,
    settings: DeliverySettings
) {
    val isActive = settings.defaultPackagingCharge > 0.0
    var lastPositiveCharge by remember {
        mutableStateOf(if (settings.defaultPackagingCharge > 0.0) settings.defaultPackagingCharge else 10.0)
    }
    var chargeInput by remember(settings.defaultPackagingCharge) {
        mutableStateOf(
            if (settings.defaultPackagingCharge % 1.0 == 0.0) settings.defaultPackagingCharge.toInt().toString()
            else String.format(java.util.Locale.US, "%.2f", settings.defaultPackagingCharge)
        )
    }
    if (settings.defaultPackagingCharge > 0.0) {
        lastPositiveCharge = settings.defaultPackagingCharge
    }

    val parsedInput = chargeInput.toDoubleOrNull()
    val isValidInput = parsedInput != null && parsedInput in 0.0..1000.0
    val presets = listOf(0.0, 5.0, 10.0, 15.0, 20.0, 30.0)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_packaging_charge_card")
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
                        contentDescription = "Delivery Packaging Charges",
                        tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        Text(
                            "Packaging Charges Setup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Default delivery packing charge shown at checkout & customer bill (vendors can set shop-specific rates)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = isActive,
                    onCheckedChange = { enabled ->
                        val nextCharge = if (enabled) lastPositiveCharge.coerceAtLeast(1.0) else 0.0
                        chargeInput = if (nextCharge % 1.0 == 0.0) nextCharge.toInt().toString()
                        else String.format(java.util.Locale.US, "%.2f", nextCharge)
                        vm.adminSetDefaultPackagingCharge(nextCharge)
                    },
                    modifier = Modifier.testTag("admin_packaging_charge_switch")
                )
            }

            Surface(
                color = if (isActive) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isActive) {
                        "Active Default Packaging Charge: ${FormatUtils.inr(settings.defaultPackagingCharge)} per order"
                    } else {
                        "Default Packaging Charge: OFF (₹0.00 — Only vendor-set packing charges apply)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    val label = if (preset == 0.0) "₹0 (Free)" else "₹${preset.toInt()}"
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            chargeInput = preset.toInt().toString()
                            if (preset > 0.0) lastPositiveCharge = preset
                        },
                        label = { Text(label) },
                        modifier = Modifier.testTag("admin_packaging_preset_${preset.toInt()}")
                    )
                }
            }

            DecimalField(
                value = chargeInput,
                onValueChange = { chargeInput = it },
                label = "Default Packaging Charges (₹)",
                testTag = "admin_packaging_charge_input"
            )

            if (!isValidInput) {
                Text(
                    "Enter a valid packaging charge between ₹0 and ₹1,000.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val valueToSave = parsedInput ?: return@Button
                    if (valueToSave > 0.0) lastPositiveCharge = valueToSave
                    vm.adminSetDefaultPackagingCharge(valueToSave)
                },
                enabled = isValidInput,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("admin_save_packaging_charge_button")
            ) {
                Text(
                    if (parsedInput != null && parsedInput == 0.0) "Save Packaging Charges (Free ₹0)"
                    else if (parsedInput != null) "Save Packaging Charges (${FormatUtils.inr(parsedInput)})"
                    else "Save Packaging Charges"
                )
            }
        }
    }
}

@Composable
fun AdminDeliverySettingsTab(
    vm: EmoKartViewModel,
    settings: DeliverySettings
) {
    var enableShopWiseMinOrder by remember(settings) { mutableStateOf(settings.enableShopWiseMinOrder) }
    var globalMinOrder by remember(settings) { mutableStateOf(settings.globalMinOrderAmount.toString()) }
    var freeDeliveryAmt by remember(settings) { mutableStateOf(settings.freeDeliveryAmount.toString()) }
    var baseDeliveryCharge by remember(settings) { mutableStateOf(settings.baseDeliveryCharge.toString()) }
    var perKmCharge by remember(settings) { mutableStateOf(settings.perKmCharge.toString()) }
    var deliveryRadiusKm by remember(settings) { mutableStateOf(settings.deliveryRadiusKm.toString()) }
    var partnerDispatchRadiusKm by remember(settings) { mutableStateOf(settings.partnerDispatchRadiusKm.toString()) }
    var offerTimeoutSec by remember(settings) { mutableStateOf(settings.offerTimeoutSeconds.toString()) }
    var codEnabled by remember(settings) { mutableStateOf(settings.codEnabled) }

    val parsedBase = baseDeliveryCharge.toDoubleOrNull() ?: settings.baseDeliveryCharge
    val parsedPerKm = perKmCharge.toDoubleOrNull() ?: settings.perKmCharge
    val parsedFree = freeDeliveryAmt.toDoubleOrNull() ?: settings.freeDeliveryAmount
    val parsedPlatformFee = settings.platformFee
    val parsedPackagingCharge = settings.defaultPackagingCharge
    val parsedOrderGstPercent = settings.orderGstPercent
    val parsedMin = globalMinOrder.toDoubleOrNull() ?: settings.globalMinOrderAmount
    val parsedRadius = deliveryRadiusKm.toDoubleOrNull() ?: settings.deliveryRadiusKm

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminPlatformFeeSetupCard(vm = vm, settings = settings)
        }

        item {
            AdminPackagingChargeSetupCard(vm = vm, settings = settings)
        }

        item {
            AdminOrderGstSetupCard(vm = vm, settings = settings)
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (codEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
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
                                tint = if (codEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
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
                        color = if (codEnabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (codEnabled) "COD Status: ENABLED (Instant live switch)"
                            else "COD Status: DISABLED — Only Card/NetBanking/Wallet/ UPI online payments allowed",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (codEnabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer,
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
                        color = if (enableShopWiseMinOrder) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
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
                    DecimalField(
                        value = deliveryRadiusKm,
                        onValueChange = { deliveryRadiusKm = it },
                        label = "Delivery Radius (KM)",
                        testTag = "admin_delivery_radius_input"
                    )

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
                                    platformFee = settings.platformFee,
                                    defaultPackagingCharge = settings.defaultPackagingCharge,
                                    orderGstPercent = settings.orderGstPercent,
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
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Live Checkout Fee Preview (3.5 km order)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    val sampleFee = parsedBase + 3.5 * parsedPerKm
                    Text(
                        "• Platform Fee: ${if (parsedPlatformFee > 0.0) FormatUtils.inr(parsedPlatformFee) else "₹0.00 (Waived)"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "• Default Packaging Charges: ${if (parsedPackagingCharge > 0.0) FormatUtils.inr(parsedPackagingCharge) else "₹0.00 (Vendor-wise only)"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "• Order GST: ${if (parsedOrderGstPercent > 0.0) "${if (parsedOrderGstPercent % 1.0 == 0.0) parsedOrderGstPercent.toInt() else parsedOrderGstPercent}% (₹${"%.2f".format(300.0 * parsedOrderGstPercent / 100.0)} on ₹300 order)" else "0% (OFF)"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "• Cash on Delivery (COD): ${if (codEnabled) "ON (Available)" else "OFF (Disabled)"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "• Min Order Rule: ${if (enableShopWiseMinOrder) "Per-Shop Dynamic" else "Global ${FormatUtils.inr(parsedMin)}"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "• Below ${FormatUtils.inr(parsedFree)}: Delivery ${FormatUtils.inr(sampleFee)} + Platform ${FormatUtils.inr(parsedPlatformFee)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "• At/Above ${FormatUtils.inr(parsedFree)}: Delivery ₹0.00 (FREE) + Platform ${FormatUtils.inr(parsedPlatformFee)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        "• Max Service Radius: ${"%.1f".format(parsedRadius)} km",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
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
    orders: List<Order>,
    deliverySettings: DeliverySettings = DeliverySettings()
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
                AdminPlatformFeeSetupCard(vm = vm, settings = deliverySettings)
            }

            item {
                AdminOrderGstSetupCard(vm = vm, settings = deliverySettings)
            }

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
                Text("Merchant Volume Tiers & Packaging Charges", style = MaterialTheme.typography.titleSmall)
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
                            DecimalField(packText, { packText = it }, "Packaging Charges (₹)", Modifier.weight(1f))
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
