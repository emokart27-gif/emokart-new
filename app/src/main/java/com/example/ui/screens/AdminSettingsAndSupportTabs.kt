package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.LedgerTransaction
import com.example.model.LegalSettings
import com.example.model.MapsConfigSettings
import com.example.model.Order
import com.example.model.ReferEarnSettings
import com.example.model.ReferralRecord
import com.example.model.SupportTicket
import com.example.model.WithdrawalRequest
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

@Composable
fun AdminPayoutsAndLedgerTab(
    vm: EmoKartViewModel,
    withdrawals: List<WithdrawalRequest>,
    transactions: List<LedgerTransaction>
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Withdrawal Requests (${withdrawals.size})", style = MaterialTheme.typography.headlineSmall) }
        if (withdrawals.isEmpty()) {
            item { Text("No withdrawal requests yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(withdrawals, key = { it.id }) { w ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${w.requesterName} (${w.role})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(FormatUtils.inr(w.amount), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            PayoutStatusBadge(w.status)
                        }
                    }
                    Text("Destination: ${w.upiOrBank}", style = MaterialTheme.typography.bodySmall)
                    if (!w.settlementCycle.isNullOrBlank() || !w.payoutReference.isNullOrBlank() || !w.idempotencyKey.isNullOrBlank()) {
                        Text(
                            listOfNotNull(
                                "Cycle: ${w.settlementCycle ?: "INSTANT"}",
                                w.payoutReference?.let { "UTR: $it" },
                                "Token: ${w.idempotencyKey ?: w.id}"
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (w.status in listOf("PENDING", "PROCESSING", "APPROVED")) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (w.status == "PENDING") {
                                OutlinedButton(
                                    onClick = { vm.adminUpdateWithdrawal(w, "PROCESSING", "Transfer initiated by Admin") },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Process") }
                            }
                            Button(
                                onClick = {
                                    val utr = "UTR${System.currentTimeMillis() % 10000000}"
                                    vm.adminUpdateWithdrawal(w, "PAID", "Transferred by Admin", payoutReference = utr)
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Mark Paid") }
                            OutlinedButton(
                                onClick = { vm.adminUpdateWithdrawal(w, "FAILED", "Transfer failed") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f)
                            ) { Text("Fail") }
                        }
                    }
                }
            }
        }

        item { Text("Platform Transaction Ledger (${transactions.size})", style = MaterialTheme.typography.titleMedium) }
        items(transactions, key = { it.id }) { tx ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.type} • ${tx.direction}", style = MaterialTheme.typography.titleSmall)
                        Text(tx.description, style = MaterialTheme.typography.bodySmall)
                        Text(FormatUtils.dateTime(tx.createdAt), style = MaterialTheme.typography.labelSmall)
                    }
                    Text(FormatUtils.inr(tx.amount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AdminOrdersAndSupportTab(
    vm: EmoKartViewModel,
    orders: List<Order>,
    tickets: List<SupportTicket>,
    onOpenChat: (Order) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Live Orders (${orders.size})", style = MaterialTheme.typography.headlineSmall) }
        items(orders, key = { it.id }) { order ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${order.vendorName} → ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                        Text(order.status, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        "Total ${FormatUtils.inr(order.totalAmount)} (${order.paymentMethod}) • Comm ${FormatUtils.inr(order.commissionAmount)} (${order.commissionPercent}%) • PlatFee ${FormatUtils.inr(order.platformFee)} • Tax ${FormatUtils.inr(order.gstAmount + order.tcsAmount + order.vendorTdsAmount + order.riderTdsAmount)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (order.deliveryOtp.isNotBlank() || order.partnerName.isNotBlank()) {
                        Text(
                            "Rider: ${order.partnerName.ifBlank { "Unassigned" }} • OTP: ${order.deliveryOtp.ifBlank { "-" }} (${if (order.otpVerified) "Verified" else "Pending"})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onOpenChat(order) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Free Chat")
                        }
                        if (order.partnerAuthUid.isBlank() && order.status in listOf("PLACED", "ACCEPTED", "PREPARING", "READY_FOR_PICKUP")) {
                            OutlinedButton(onClick = { vm.dispatchNearestPartner(order) }, modifier = Modifier.weight(1f)) {
                                Text("Auto-Dispatch")
                            }
                        }
                        if (order.status !in listOf("DELIVERED", "CANCELLED", "REFUNDED")) {
                            Button(onClick = { vm.updateOrderStatus(order, "DELIVERED") }, modifier = Modifier.weight(1f)) {
                                Text("Delivered")
                            }
                        }
                        if (order.status != "REFUNDED") {
                            OutlinedButton(
                                onClick = { vm.adminRefundOrder(order, "Admin-issued refund") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Refund")
                            }
                        }
                    }
                }
            }
        }

        item { Text("Support Chat Requests (${tickets.size})", style = MaterialTheme.typography.titleMedium) }
        items(tickets, key = { it.id }) { t ->
            var reply by remember(t.id) { mutableStateOf(t.adminReply ?: "") }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${t.subject} (${t.userName} • ${t.userRole})", style = MaterialTheme.typography.titleSmall)
                    if (!t.disputeType.isNullOrBlank() || !t.orderId.isNullOrBlank() || !t.ledgerEntryId.isNullOrBlank()) {
                        Text(
                            "Dispute: ${t.disputeType ?: "PAYOUT"} • Order: ${t.orderId ?: "-"} • Ledger: ${t.ledgerEntryId ?: "-"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(t.message, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Admin Reply") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { vm.adminReplySupport(t.id, reply, resolved = true) }) {
                        Text("Send Reply & Resolve")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminReferEarnTab(
    vm: EmoKartViewModel,
    settings: ReferEarnSettings,
    referrals: List<ReferralRecord>
) {
    var enabled by remember(settings) { mutableStateOf(settings.referEnabled) }
    var referrerBonus by remember(settings) { mutableStateOf(settings.referrerBonus.toString()) }
    var refereeBonus by remember(settings) { mutableStateOf(settings.refereeBonus.toString()) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Refer & Earn Management", style = MaterialTheme.typography.headlineSmall)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Refer & Earn Program")
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    OutlinedTextField(value = referrerBonus, onValueChange = { referrerBonus = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Referrer Bonus (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = refereeBonus, onValueChange = { refereeBonus = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("New User Welcome Bonus (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.adminSaveReferEarn(enabled, referrerBonus.toDoubleOrNull() ?: 50.0, refereeBonus.toDoubleOrNull() ?: 30.0)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Refer & Earn Settings") }
                }
            }
        }
        item { Text("Referral Activity (${referrals.size})", style = MaterialTheme.typography.titleMedium) }
        items(referrals, key = { it.id }) { ref ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("${ref.refereeName} used ${ref.codeUsed}", style = MaterialTheme.typography.titleSmall)
                        Text(FormatUtils.dateTime(ref.createdAt), style = MaterialTheme.typography.labelSmall)
                    }
                    Text(FormatUtils.inr(ref.rewardAmount), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

@Composable
fun AdminMapsAndSecurityTab(vm: EmoKartViewModel, mapsConfig: MapsConfigSettings) {
    var apiKey by remember(mapsConfig) { mutableStateOf(mapsConfig.googleMapsApiKey) }
    var defaultCommission by remember(mapsConfig) { mutableStateOf(mapsConfig.defaultCommissionPercent.toString()) }

    var oldPass by remember { mutableStateOf("") }
    var newPass1 by remember { mutableStateOf("") }
    var newPass2 by remember { mutableStateOf("") }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Google Maps API Key Settings", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Leave blank to use EmoKart's Free Google Location & Live Route Tracker mode. Paste a Google Maps Embed/JS API key anytime to enable embedded map tiles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Google Maps API Key (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_maps_api_key_input")
                    )
                    OutlinedTextField(
                        value = defaultCommission,
                        onValueChange = { defaultCommission = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Default Store Commission (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { vm.adminSaveMapsConfig(apiKey, defaultCommission.toDoubleOrNull() ?: 12.0) },
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_maps_key_button")
                    ) { Text("Save Google Maps API Key") }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Change Admin Password", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Enter your current Admin password, then enter your new password twice to confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = oldPass,
                        onValueChange = { oldPass = it },
                        label = { Text("Old Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_old_password_input")
                    )
                    OutlinedTextField(
                        value = newPass1,
                        onValueChange = { newPass1 = it },
                        label = { Text("New Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_new_password_1_input")
                    )
                    OutlinedTextField(
                        value = newPass2,
                        onValueChange = { newPass2 = it },
                        label = { Text("Confirm New Password (Re-enter)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_new_password_2_input")
                    )
                    Button(
                        onClick = {
                            vm.adminChangePassword(oldPass, newPass1, newPass2)
                            oldPass = ""; newPass1 = ""; newPass2 = ""
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_change_password_button")
                    ) { Text("Update Admin Password") }
                }
            }
        }
    }
}

@Composable
fun AdminLegalPoliciesTab(vm: EmoKartViewModel, legal: LegalSettings) {
    var terms by remember(legal) { mutableStateOf(legal.termsAndConditions) }
    var privacy by remember(legal) { mutableStateOf(legal.privacyPolicy) }
    var refund by remember(legal) { mutableStateOf(legal.refundRules) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Legal & Policy Editor", style = MaterialTheme.typography.headlineSmall)
                    Text("Changes immediately update the mandatory registration agreements and profile legal view.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider()
                    OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Terms & Conditions") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = privacy, onValueChange = { privacy = it }, label = { Text("Privacy Policy") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = refund, onValueChange = { refund = it }, label = { Text("Refund Rules") }, minLines = 4, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { vm.adminSaveLegal(terms, privacy, refund) },
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_legal_button")
                    ) { Text("Save & Publish Policies") }
                }
            }
        }
    }
}
