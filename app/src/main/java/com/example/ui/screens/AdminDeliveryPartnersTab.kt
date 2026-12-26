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
import androidx.compose.material.icons.rounded.AssignmentInd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.Account
import com.example.model.Order
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDeliveryPartnersTab(
    vm: EmoKartViewModel,
    accounts: List<Account>,
    orders: List<Order>,
    codLimitAmount: Double
) {
    val partners = remember(accounts) { accounts.filter { it.role == "PARTNER" } }
    val onlineCount = remember(partners) { partners.count { it.online == true && it.approved && !it.blocked } }
    val pendingKycCount = remember(partners) {
        partners.count { !it.kycIdVerified || !it.kycLicenseVerified || !it.kycBankVerified }
    }
    val openOrders = remember(orders) {
        orders.filter { it.status !in listOf("DELIVERED", "CANCELLED") }
    }

    var editingPartner by remember { mutableStateOf<Account?>(null) }
    var assignOrderTarget by remember { mutableStateOf<Order?>(null) }
    var showAddPartnerDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                "Delivery Partner Fleet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { showAddPartnerDialog = true }, modifier = Modifier.testTag("admin_add_partner_button")) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Rider", maxLines = 1, softWrap = false)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total: ${partners.size}", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                        Text("Online: $onlineCount", style = MaterialTheme.typography.labelLarge, color = ZomatoEmerald, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        Text("Pending KYC: $pendingKycCount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        if (openOrders.isNotEmpty()) {
            item { Text("Live Order Dispatch & Assignment (${openOrders.size})", style = MaterialTheme.typography.titleMedium) }
            items(openOrders.take(8), key = { "disp_${it.id}" }) { ord ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${ord.vendorName} → ${ord.customerName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                ord.status.replace("_", " "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Text(
                            "PIN ${ord.pinCode} • Rider: ${ord.partnerName.ifBlank { "Unassigned" }} • Payout ${FormatUtils.inr(ord.partnerPayoutAmount)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.dispatchNearestPartner(ord) },
                                modifier = Modifier.weight(1f).testTag("admin_auto_dispatch_${ord.id}")
                            ) {
                                Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Auto-Dispatch", maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { assignOrderTarget = ord },
                                enabled = partners.any { it.approved && !it.blocked },
                                modifier = Modifier.weight(1f).testTag("admin_manual_assign_${ord.id}")
                            ) {
                                Icon(Icons.Rounded.AssignmentInd, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Assign Rider")
                            }
                        }
                    }
                }
            }
        }

        item { Text("Registered Delivery Partners (${partners.size})", style = MaterialTheme.typography.titleMedium) }
        if (partners.isEmpty()) {
            item {
                Text("No delivery partners registered yet. Tap 'Add Rider' above to create one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        items(partners, key = { "adm_part_${it.id}" }) { p ->
            val kycDone = p.kycIdVerified && p.kycLicenseVerified && p.kycBankVerified
            val overCod = codLimitAmount > 0 && p.codFloatBalance >= codLimitAmount
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(p.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (kycDone) {
                                    Icon(Icons.Rounded.Verified, contentDescription = "KYC Complete", tint = ZomatoEmerald, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                "@${p.username} • ${p.phone} • ${p.vehicleType ?: "Bike"} ${p.vehicleNumber.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = when {
                                p.blocked -> MaterialTheme.colorScheme.errorContainer
                                p.online == true -> ZomatoEmerald
                                p.approved -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.tertiaryContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                when {
                                    p.blocked -> "BLOCKED"
                                    p.online == true -> "ONLINE"
                                    p.approved -> "APPROVED"
                                    else -> "PENDING"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (p.online == true && !p.blocked) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        "Zone PIN ${p.preferredZonePin ?: p.pinCode} • Shift: ${p.shiftPreference ?: "Flexible"} • ${"%.1f".format(p.rating)}★ (${p.totalDeliveries} deliveries)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Comm: ${p.partnerCommissionRate}% • Wallet: ${FormatUtils.inr(p.walletBalance)} • COD Float: ${FormatUtils.inr(p.codFloatBalance)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (overCod) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PartnerKycMiniPill("ID", p.kycIdVerified)
                        PartnerKycMiniPill("License", p.kycLicenseVerified)
                        PartnerKycMiniPill("Bank", p.kycBankVerified)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { editingPartner = p },
                            modifier = Modifier.weight(1f).testTag("admin_edit_partner_${p.id}")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit / KYC")
                        }
                        if (!p.approved) {
                            OutlinedButton(
                                onClick = {
                                    vm.adminUpdateAccount(p, p.fullName, p.phone, p.pinCode, approved = true, blocked = p.blocked, walletBalance = p.walletBalance)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Approve")
                            }
                        } else if (p.codFloatBalance > 0) {
                            OutlinedButton(
                                onClick = { vm.adminSettlePartnerCod(p, p.codFloatBalance, "Settled by Admin") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Clear COD")
                            }
                        }
                    }
                }
            }
        }
    }

    editingPartner?.let { partner ->
        AdminEditPartnerDialog(
            partner = partner,
            onDismiss = { editingPartner = null },
            onSave = { fullName, phone, pin, vType, vNum, zonePin, shift, payout, comm, wallet, codFloat, rating, totalDeliv, approved, blocked, kycId, kycLic, kycBank ->
                vm.adminUpdatePartnerFull(
                    partner = partner,
                    fullName = fullName,
                    phone = phone,
                    pinCode = pin,
                    vehicleType = vType,
                    vehicleNumber = vNum,
                    preferredZonePin = zonePin,
                    shiftPreference = shift,
                    payoutUpiOrBank = payout,
                    commissionRate = comm,
                    walletBalance = wallet,
                    codFloatBalance = codFloat,
                    rating = rating,
                    totalDeliveries = totalDeliv,
                    approved = approved,
                    blocked = blocked,
                    kycIdVerified = kycId,
                    kycLicenseVerified = kycLic,
                    kycBankVerified = kycBank
                )
                editingPartner = null
            }
        )
    }

    assignOrderTarget?.let { ord ->
        val eligible = partners.filter { it.approved && !it.blocked }
        AlertDialog(
            onDismissRequest = { assignOrderTarget = null },
            title = { Text("Assign Rider for #${ord.id.takeLast(6)}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${ord.vendorName} → ${ord.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider()
                    eligible.forEach { p ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${p.fullName} (${if (p.online == true) "Online" else "Offline"})", style = MaterialTheme.typography.titleSmall)
                                    Text("PIN ${p.pinCode} • ${p.vehicleType ?: "Bike"} • ${"%.1f".format(p.rating)}★", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(onClick = {
                                    vm.adminManualAssignPartner(ord, p)
                                    assignOrderTarget = null
                                }) { Text("Assign") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assignOrderTarget = null }) { Text("Close") }
            }
        )
    }

    if (showAddPartnerDialog) {
        var username by remember { mutableStateOf("") }
        var fullName by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var pinCode by remember { mutableStateOf("400001") }
        var vehicleType by remember { mutableStateOf("Bike") }
        var vehicleNumber by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddPartnerDialog = false },
            title = { Text("Admin: Onboard Delivery Partner") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, singleLine = true)
                    OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password (min 6)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = pinCode, onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinCode = it }, label = { Text("Base PIN Code") }, singleLine = true)
                    OutlinedTextField(value = vehicleType, onValueChange = { vehicleType = it }, label = { Text("Vehicle Type (Bike/EV)") }, singleLine = true)
                    OutlinedTextField(value = vehicleNumber, onValueChange = { vehicleNumber = it.uppercase() }, label = { Text("Vehicle Reg. Number") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminAddUserVendorPartner(
                        username = username,
                        fullName = fullName,
                        phone = phone,
                        password = password,
                        role = "PARTNER",
                        pinCode = pinCode,
                        address = null,
                        vehicleType = vehicleType,
                        vehicleNumber = vehicleNumber
                    )
                    showAddPartnerDialog = false
                }) { Text("Create & Approve") }
            },
            dismissButton = { TextButton(onClick = { showAddPartnerDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminEditPartnerDialog(
    partner: Account,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        phone: String,
        pinCode: String,
        vehicleType: String,
        vehicleNumber: String,
        preferredZonePin: String,
        shiftPreference: String,
        payoutUpiOrBank: String,
        commissionRate: Double,
        walletBalance: Double,
        codFloatBalance: Double,
        rating: Double,
        totalDeliveries: Int,
        approved: Boolean,
        blocked: Boolean,
        kycIdVerified: Boolean,
        kycLicenseVerified: Boolean,
        kycBankVerified: Boolean
    ) -> Unit
) {
    var fullName by remember(partner) { mutableStateOf(partner.fullName) }
    var phone by remember(partner) { mutableStateOf(partner.phone) }
    var pinCode by remember(partner) { mutableStateOf(partner.pinCode) }
    var vehicleType by remember(partner) { mutableStateOf(partner.vehicleType ?: "Bike") }
    var vehicleNumber by remember(partner) { mutableStateOf(partner.vehicleNumber ?: "") }
    var preferredZonePin by remember(partner) { mutableStateOf(partner.preferredZonePin ?: partner.pinCode) }
    var shiftPreference by remember(partner) { mutableStateOf(partner.shiftPreference ?: "Flexible") }
    var payoutUpiOrBank by remember(partner) { mutableStateOf(partner.payoutUpiOrBank ?: "") }
    var commissionRate by remember(partner) { mutableStateOf(partner.partnerCommissionRate.toString()) }
    var walletBalance by remember(partner) { mutableStateOf(partner.walletBalance.toString()) }
    var codFloatBalance by remember(partner) { mutableStateOf(partner.codFloatBalance.toString()) }
    var rating by remember(partner) { mutableStateOf(partner.rating.toString()) }
    var totalDeliveries by remember(partner) { mutableStateOf(partner.totalDeliveries.toString()) }
    var approved by remember(partner) { mutableStateOf(partner.approved) }
    var blocked by remember(partner) { mutableStateOf(partner.blocked) }
    var kycId by remember(partner) { mutableStateOf(partner.kycIdVerified) }
    var kycLicense by remember(partner) { mutableStateOf(partner.kycLicenseVerified) }
    var kycBank by remember(partner) { mutableStateOf(partner.kycBankVerified) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Rider: ${partner.fullName}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pinCode, onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinCode = it }, label = { Text("PIN Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = preferredZonePin, onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) preferredZonePin = it }, label = { Text("Zone PIN") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = vehicleType, onValueChange = { vehicleType = it }, label = { Text("Vehicle") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = vehicleNumber, onValueChange = { vehicleNumber = it.uppercase() }, label = { Text("Reg No.") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = payoutUpiOrBank, onValueChange = { payoutUpiOrBank = it }, label = { Text("Payout UPI / Bank") }, singleLine = true)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Morning", "Evening", "Night", "Flexible").forEach { s ->
                        FilterChip(selected = shiftPreference == s, onClick = { shiftPreference = s }, label = { Text(s) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = commissionRate, onValueChange = { commissionRate = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Comm %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = walletBalance, onValueChange = { walletBalance = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Wallet ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = codFloatBalance, onValueChange = { codFloatBalance = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("COD Float ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rating, onValueChange = { rating = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Rating (0-5)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = totalDeliveries, onValueChange = { totalDeliveries = it.filter(Char::isDigit) }, label = { Text("Deliveries") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                HorizontalDivider()
                Text("KYC Verification Badges", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Govt ID Verified", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = kycId, onCheckedChange = { kycId = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Driving License Verified", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = kycLicense, onCheckedChange = { kycLicense = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Bank / Payout Verified", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = kycBank, onCheckedChange = { kycBank = it })
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Account Approved", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = approved, onCheckedChange = { approved = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Blocked", modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = blocked, onCheckedChange = { blocked = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        fullName,
                        phone,
                        pinCode,
                        vehicleType,
                        vehicleNumber,
                        preferredZonePin,
                        shiftPreference,
                        payoutUpiOrBank,
                        commissionRate.toDoubleOrNull() ?: partner.partnerCommissionRate,
                        walletBalance.toDoubleOrNull() ?: partner.walletBalance,
                        codFloatBalance.toDoubleOrNull() ?: partner.codFloatBalance,
                        rating.toDoubleOrNull() ?: partner.rating,
                        totalDeliveries.toIntOrNull() ?: partner.totalDeliveries,
                        approved,
                        blocked,
                        kycId,
                        kycLicense,
                        kycBank
                    )
                },
                modifier = Modifier.testTag("admin_save_partner_button")
            ) { Text("Save Partner") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PartnerKycMiniPill(label: String, verified: Boolean) {
    val color = if (verified) ZomatoEmerald else MaterialTheme.colorScheme.tertiary
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(6.dp)) {
        Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(
                if (verified) Icons.Rounded.CheckCircle else Icons.Rounded.Pending,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
        }
    }
}
