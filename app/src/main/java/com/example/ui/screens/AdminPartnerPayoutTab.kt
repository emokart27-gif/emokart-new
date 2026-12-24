package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CommissionEngineSettings
import com.example.model.Order
import com.example.model.PartnerPayoutCalculator
import com.example.model.PartnerPayoutSettings
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPartnerPayoutTab(
    vm: EmoKartViewModel,
    settings: PartnerPayoutSettings,
    commissionEngine: CommissionEngineSettings,
    orders: List<Order>
) {
    var basePayText by remember(settings) { mutableStateOf(settings.baseDeliveryAmount.toString()) }
    var thresholdKmText by remember(settings) { mutableStateOf(settings.baseDistanceThresholdKm.toString()) }
    var perKmText by remember(settings) { mutableStateOf(settings.perKmRate.toString()) }

    var incentivesEnabled by remember(settings) { mutableStateOf(settings.incentivesEnabled) }
    var dailyTargetText by remember(settings) { mutableStateOf(settings.dailyTargetOrders.toString()) }
    var dailyBonusText by remember(settings) { mutableStateOf(settings.dailyTargetBonus.toString()) }
    var peakBonusEnabled by remember(settings) { mutableStateOf(settings.peakHourBonusEnabled) }
    var peakBonusText by remember(settings) { mutableStateOf(settings.peakHourBonusAmount.toString()) }
    var batchBonusText by remember(settings) { mutableStateOf(settings.batchOrderBonus.toString()) }

    var commissionEnabled by remember(settings) { mutableStateOf(settings.partnerCommissionEnabled) }
    var commissionType by remember(settings) { mutableStateOf(settings.partnerCommissionType) }
    var commissionValText by remember(settings) { mutableStateOf(settings.partnerCommissionValue.toString()) }

    var surgeEnabled by remember(settings) { mutableStateOf(settings.surgeEnabled) }
    var surgeMultText by remember(settings) { mutableStateOf(settings.surgeMultiplier.toString()) }
    var rainBonusText by remember(settings) { mutableStateOf(settings.rainSurgeFlatBonus.toString()) }

    var waitingEnabled by remember(settings) { mutableStateOf(settings.waitingPayEnabled) }
    var waitGraceText by remember(settings) { mutableStateOf(settings.waitingGraceMinutes.toString()) }
    var waitPerMinText by remember(settings) { mutableStateOf(settings.waitingChargePerMin.toString()) }

    var tipsEnabled by remember(settings) { mutableStateOf(settings.tipsPassThroughEnabled) }
    var tipPassPctText by remember(settings) { mutableStateOf(settings.tipPassThroughPercent.toString()) }

    // Live Simulator Inputs
    var simDistanceText by remember { mutableStateOf("5.5") }
    var simWaitText by remember { mutableStateOf("8") }
    var simTipText by remember { mutableStateOf("25") }
    var simPeakHour by remember { mutableStateOf(false) }
    var simDailyGoalHit by remember { mutableStateOf(false) }

    val draftSettings = remember(
        basePayText, thresholdKmText, perKmText,
        incentivesEnabled, dailyTargetText, dailyBonusText, peakBonusEnabled, peakBonusText, batchBonusText,
        commissionEnabled, commissionType, commissionValText,
        surgeEnabled, surgeMultText, rainBonusText,
        waitingEnabled, waitGraceText, waitPerMinText,
        tipsEnabled, tipPassPctText
    ) {
        PartnerPayoutSettings(
            baseDeliveryAmount = basePayText.toDoubleOrNull() ?: settings.baseDeliveryAmount,
            baseDistanceThresholdKm = thresholdKmText.toDoubleOrNull() ?: settings.baseDistanceThresholdKm,
            perKmRate = perKmText.toDoubleOrNull() ?: settings.perKmRate,
            incentivesEnabled = incentivesEnabled,
            dailyTargetOrders = dailyTargetText.toIntOrNull() ?: settings.dailyTargetOrders,
            dailyTargetBonus = dailyBonusText.toDoubleOrNull() ?: settings.dailyTargetBonus,
            peakHourBonusEnabled = peakBonusEnabled,
            peakHourBonusAmount = peakBonusText.toDoubleOrNull() ?: settings.peakHourBonusAmount,
            batchOrderBonus = batchBonusText.toDoubleOrNull() ?: settings.batchOrderBonus,
            partnerCommissionEnabled = commissionEnabled,
            partnerCommissionType = commissionType,
            partnerCommissionValue = commissionValText.toDoubleOrNull() ?: settings.partnerCommissionValue,
            surgeEnabled = surgeEnabled,
            surgeMultiplier = surgeMultText.toDoubleOrNull() ?: settings.surgeMultiplier,
            rainSurgeFlatBonus = rainBonusText.toDoubleOrNull() ?: settings.rainSurgeFlatBonus,
            waitingPayEnabled = waitingEnabled,
            waitingGraceMinutes = waitGraceText.toIntOrNull() ?: settings.waitingGraceMinutes,
            waitingChargePerMin = waitPerMinText.toDoubleOrNull() ?: settings.waitingChargePerMin,
            tipsPassThroughEnabled = tipsEnabled,
            tipPassThroughPercent = tipPassPctText.toDoubleOrNull() ?: settings.tipPassThroughPercent
        )
    }

    val validationError = remember(
        basePayText, thresholdKmText, perKmText,
        commissionEnabled, commissionType, commissionValText,
        surgeEnabled, surgeMultText, tipPassPctText
    ) {
        val base = basePayText.toDoubleOrNull()
        val threshold = thresholdKmText.toDoubleOrNull()
        val perKm = perKmText.toDoubleOrNull()
        val commVal = commissionValText.toDoubleOrNull()
        val surge = surgeMultText.toDoubleOrNull()
        val tipPct = tipPassPctText.toDoubleOrNull()
        when {
            base == null || base < 0.0 -> "Enter a valid non-negative Base Delivery Amount."
            threshold == null || threshold < 0.0 -> "Enter a valid non-negative Base Distance Threshold (km)."
            perKm == null || perKm < 0.0 -> "Enter a valid non-negative Per-Kilometer Rate."
            commissionEnabled && (commVal == null || commVal < 0.0) -> "Enter a valid Commission value."
            commissionEnabled && commissionType == "PERCENTAGE" && commVal!! > 60.0 -> "Percentage commission cannot exceed 60%."
            surgeEnabled && (surge == null || surge < 1.0) -> "Surge multiplier must be at least 1.0x."
            tipPct == null || tipPct !in 0.0..100.0 -> "Tip pass-through must be between 0% and 100%."
            else -> null
        }
    }

    val simBreakdown = remember(
        draftSettings, simDistanceText, simWaitText, simTipText, simPeakHour, simDailyGoalHit, commissionEngine.riderTdsPercent
    ) {
        PartnerPayoutCalculator.calculate(
            settings = draftSettings,
            distanceKmRaw = simDistanceText.toDoubleOrNull() ?: 0.0,
            waitingMinutesRaw = simWaitText.toIntOrNull() ?: 0,
            tipAmountRaw = simTipText.toDoubleOrNull() ?: 0.0,
            completedOrdersCount = 0,
            isPeakHour = simPeakHour,
            applyDailyBonusOverride = simDailyGoalHit,
            riderTdsPercent = commissionEngine.riderTdsPercent
        )
    }

    val deliveredOrders = remember(orders) { orders.filter { it.status == "DELIVERED" } }
    val totalPaidToPartners = remember(deliveredOrders) { deliveredOrders.sumOf { it.partnerPayoutAmount } }
    val totalPartnerComm = remember(deliveredOrders) { deliveredOrders.sumOf { it.partnerCommissionAmount } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Overview Hero & Historical Snapshot Notice
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = "Partner Payouts", tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Delivery Partner Payout & Commission", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Configure rider base pay, distance threshold, incentives, extras & deductions", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Delivered Orders", style = MaterialTheme.typography.labelSmall)
                            Text("${deliveredOrders.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Partner Payouts", style = MaterialTheme.typography.labelSmall)
                            Text(FormatUtils.inr(totalPaidToPartners), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZomatoEmerald)
                        }
                        Column {
                            Text("Partner Comm.", style = MaterialTheme.typography.labelSmall)
                            Text(FormatUtils.inr(totalPartnerComm), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = ZomatoEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                "Historical Rate Isolation: Updates only apply to new orders. Existing and completed orders stay locked to their placement snapshot.",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        // 1. Base Delivery Pay & Distance Threshold
        item {
            PayoutSectionCard(
                icon = Icons.Rounded.Route,
                title = "1. Base Pay & Distance Matrix",
                subtitle = "Base covers first ${draftSettings.baseDistanceThresholdKm} km; extra distance billed per km"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PayoutDecimalField(
                        value = basePayText,
                        onValueChange = { basePayText = it },
                        label = "Base Delivery Pay (₹)",
                        modifier = Modifier.weight(1f),
                        testTag = "admin_payout_base_input"
                    )
                    PayoutDecimalField(
                        value = thresholdKmText,
                        onValueChange = { thresholdKmText = it },
                        label = "Base Threshold (km)",
                        modifier = Modifier.weight(1f),
                        testTag = "admin_payout_threshold_input"
                    )
                }
                PayoutDecimalField(
                    value = perKmText,
                    onValueChange = { perKmText = it },
                    label = "Per-Kilometer Rate after Threshold (₹/km)",
                    testTag = "admin_payout_per_km_input"
                )
            }
        }

        // 2. Incentive Rules
        item {
            PayoutSectionCard(
                icon = Icons.Rounded.EmojiEvents,
                title = "2. Incentive Rules",
                subtitle = "Reward daily order milestones and peak meal-hour deliveries",
                trailingSwitch = incentivesEnabled,
                onSwitchChange = { incentivesEnabled = it },
                switchTestTag = "admin_payout_incentives_switch"
            ) {
                AnimatedVisibility(visible = incentivesEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = dailyTargetText,
                                onValueChange = { dailyTargetText = it.filter(Char::isDigit) },
                                label = { Text("Milestone Every X Orders") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            PayoutDecimalField(
                                value = dailyBonusText,
                                onValueChange = { dailyBonusText = it },
                                label = "Milestone Bonus (₹)",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Enable Peak-Hour Bonus (12-2pm, 7-10pm)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Switch(checked = peakBonusEnabled, onCheckedChange = { peakBonusEnabled = it })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PayoutDecimalField(
                                value = peakBonusText,
                                onValueChange = { peakBonusText = it },
                                label = "Peak-Hour Bonus (₹)",
                                modifier = Modifier.weight(1f),
                                enabled = peakBonusEnabled
                            )
                            PayoutDecimalField(
                                value = batchBonusText,
                                onValueChange = { batchBonusText = it },
                                label = "Batch Order Bonus (₹)",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Platform Commission (% or Flat)
        item {
            PayoutSectionCard(
                icon = Icons.Rounded.Percent,
                title = "3. Platform Commission Deduction",
                subtitle = "Deducted from gross delivery earnings (never from customer tips)",
                trailingSwitch = commissionEnabled,
                onSwitchChange = { commissionEnabled = it },
                switchTestTag = "admin_payout_commission_switch"
            ) {
                AnimatedVisibility(visible = commissionEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = commissionType == "PERCENTAGE",
                                onClick = { commissionType = "PERCENTAGE" },
                                label = { Text("Percentage (%)") },
                                modifier = Modifier.testTag("admin_payout_comm_type_percentage")
                            )
                            FilterChip(
                                selected = commissionType == "FLAT",
                                onClick = { commissionType = "FLAT" },
                                label = { Text("Flat Fee (₹)") },
                                modifier = Modifier.testTag("admin_payout_comm_type_flat")
                            )
                        }
                        PayoutDecimalField(
                            value = commissionValText,
                            onValueChange = { commissionValText = it },
                            label = if (commissionType == "PERCENTAGE") "Platform Commission (%)" else "Flat Commission Deduction (₹/order)",
                            testTag = "admin_payout_comm_value_input"
                        )
                    }
                }
            }
        }

        // 4. Surge/Rain, Waiting Time & Customer Tips
        item {
            PayoutSectionCard(
                icon = Icons.Rounded.Bolt,
                title = "4. Surge, Waiting Charges & Tips",
                subtitle = "Configure dynamic weather/surge boosts, grace waiting pay, and tip pass-through"
            ) {
                // Surge / Rain
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(6.dp))
                            Text("Enable Surge / Rain Pay", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(
                            checked = surgeEnabled,
                            onCheckedChange = { surgeEnabled = it },
                            modifier = Modifier.testTag("admin_payout_surge_switch")
                        )
                    }
                }
                AnimatedVisibility(visible = surgeEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PayoutDecimalField(
                            value = surgeMultText,
                            onValueChange = { surgeMultText = it },
                            label = "Surge Multiplier (x)",
                            modifier = Modifier.weight(1f)
                        )
                        PayoutDecimalField(
                            value = rainBonusText,
                            onValueChange = { rainBonusText = it },
                            label = "Rain / Weather Bonus (₹)",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Waiting Time
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.AccessTime, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(6.dp))
                            Text("Enable Waiting Time Pay (after grace)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(
                            checked = waitingEnabled,
                            onCheckedChange = { waitingEnabled = it },
                            modifier = Modifier.testTag("admin_payout_waiting_switch")
                        )
                    }
                }
                AnimatedVisibility(visible = waitingEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = waitGraceText,
                            onValueChange = { waitGraceText = it.filter(Char::isDigit) },
                            label = { Text("Grace Period (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        PayoutDecimalField(
                            value = waitPerMinText,
                            onValueChange = { waitPerMinText = it },
                            label = "Pay After Grace (₹/min)",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Customer Tips
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(18.dp), tint = ZomatoEmerald)
                            Spacer(Modifier.width(6.dp))
                            Text("Pass Customer Tips to Partner (100%)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Switch(
                            checked = tipsEnabled,
                            onCheckedChange = { tipsEnabled = it },
                            modifier = Modifier.testTag("admin_payout_tip_switch")
                        )
                    }
                }
                AnimatedVisibility(visible = tipsEnabled) {
                    PayoutDecimalField(
                        value = tipPassPctText,
                        onValueChange = { tipPassPctText = it },
                        label = "Tip Pass-Through (%)"
                    )
                }
            }
        }

        // 5. Interactive Payout Formula Simulator
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Live Payout Formula Simulator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PayoutDecimalField(simDistanceText, { simDistanceText = it }, "Dist (km)", Modifier.weight(1f))
                        OutlinedTextField(
                            value = simWaitText,
                            onValueChange = { simWaitText = it.filter(Char::isDigit) },
                            label = { Text("Wait (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        PayoutDecimalField(simTipText, { simTipText = it }, "Tip (₹)", Modifier.weight(1f))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = simPeakHour,
                            onClick = { simPeakHour = !simPeakHour },
                            label = { Text("Peak Hour") }
                        )
                        FilterChip(
                            selected = simDailyGoalHit,
                            onClick = { simDailyGoalHit = !simDailyGoalHit },
                            label = { Text("Milestone Hit") }
                        )
                    }
                    Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SimBreakdownRow("Base Pay (first ${simBreakdown.baseDistanceThresholdKm} km)", FormatUtils.inr(simBreakdown.basePay))
                            SimBreakdownRow(
                                "Distance Pay (${simBreakdown.billableDistanceKm} billable km × ${FormatUtils.inr(simBreakdown.perKmRate)})",
                                FormatUtils.inr(simBreakdown.distancePay)
                            )
                            SimBreakdownRow("Incentives (Peak + Milestone)", FormatUtils.inr(simBreakdown.incentivePay))
                            SimBreakdownRow(
                                "Extras (Surge ${FormatUtils.inr(simBreakdown.surgePay)} + Wait ${FormatUtils.inr(simBreakdown.waitingPay)} + Tip ${FormatUtils.inr(simBreakdown.tipPay)})",
                                FormatUtils.inr(simBreakdown.extrasTotal)
                            )
                            val commLabel = if (simBreakdown.commissionType == "FLAT") "Platform Commission (Flat)" else "Platform Commission (${simBreakdown.commissionValueApplied}%)"
                            SimBreakdownRow(commLabel, "-${FormatUtils.inr(simBreakdown.commissionDeduction)}", isDeduction = true)
                            if (simBreakdown.tdsDeduction > 0.0) {
                                SimBreakdownRow("Rider TDS (${commissionEngine.riderTdsPercent}%)", "-${FormatUtils.inr(simBreakdown.tdsDeduction)}", isDeduction = true)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Net Partner Payout", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                Text(FormatUtils.inr(simBreakdown.netPayout), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ZomatoEmerald)
                            }
                        }
                    }
                }
            }
        }

        // Validation & Save Button
        item {
            if (validationError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = validationError,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Button(
                onClick = { vm.adminSavePartnerPayoutSettings(draftSettings) },
                enabled = validationError == null,
                colors = ButtonDefaults.buttonColors(containerColor = ZomatoEmerald),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_partner_payout_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Partner Payout & Commission Rules")
            }
        }
    }
}

@Composable
private fun PayoutSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingSwitch: Boolean? = null,
    onSwitchChange: ((Boolean) -> Unit)? = null,
    switchTestTag: String? = null,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(16.dp)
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
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (trailingSwitch != null && onSwitchChange != null) {
                    val switchMod = if (switchTestTag != null) Modifier.testTag(switchTestTag) else Modifier
                    Switch(checked = trailingSwitch, onCheckedChange = onSwitchChange, modifier = switchMod)
                }
            }
            content()
        }
    }
}

@Composable
private fun SimBreakdownRow(label: String, amountText: String, isDeduction: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(
            amountText,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isDeduction) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PayoutDecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    enabled: Boolean = true,
    testTag: String? = null
) {
    val mod = if (testTag != null) modifier.testTag(testTag) else modifier
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() || it == '.' }
            if (filtered.count { it == '.' } <= 1) onValueChange(filtered)
        },
        label = { Text(label) },
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = mod
    )
}
