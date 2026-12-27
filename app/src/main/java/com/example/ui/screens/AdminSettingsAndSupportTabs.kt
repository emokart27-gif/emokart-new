package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.edit
import androidx.core.net.toUri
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Share
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.FilterChip
import com.example.model.Fast2SmsAuthMode
import com.example.model.LedgerTransaction
import com.example.model.LegalSettings
import com.example.model.MapsConfigSettings
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.model.ReferEarnSettings
import com.example.model.ReferralRecord
import com.example.model.SupportTicket
import com.example.model.WhatsAppAuthConfig
import com.example.model.WithdrawalRequest
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

@OptIn(ExperimentalLayoutApi::class)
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
                        Text(
                            "${w.requesterName} (${w.role})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(FormatUtils.inr(w.amount), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (w.status == "PENDING") {
                                OutlinedButton(
                                    onClick = { vm.adminUpdateWithdrawal(w, "PROCESSING", "Transfer initiated by Admin") }
                                ) { Text("Process", maxLines = 1, softWrap = false) }
                            }
                            Button(
                                onClick = {
                                    val utr = "UTR${System.currentTimeMillis() % 10000000}"
                                    vm.adminUpdateWithdrawal(w, "PAID", "Transferred by Admin", payoutReference = utr)
                                }
                            ) { Text("Mark Paid", maxLines = 1, softWrap = false) }
                            OutlinedButton(
                                onClick = { vm.adminUpdateWithdrawal(w, "FAILED", "Transfer failed") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                            ) { Text("Fail", maxLines = 1, softWrap = false) }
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

@OptIn(ExperimentalLayoutApi::class)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${order.vendorName} → ${order.customerName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            order.status.replace("_", " "),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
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
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (OrderChatChannel.isOrderEligibleForFreeChat(order)) {
                            OutlinedButton(
                                onClick = { onOpenChat(order) },
                                modifier = Modifier.testTag("admin_chat_${order.id}")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Live Chat", maxLines = 1, softWrap = false)
                            }
                        }
                        if (order.partnerAuthUid.isBlank() && order.status in listOf("PLACED", "ACCEPTED", "PREPARING", "READY_FOR_PICKUP")) {
                            OutlinedButton(onClick = { vm.dispatchNearestPartner(order) }) {
                                Text("Auto-Dispatch", maxLines = 1, softWrap = false)
                            }
                        }
                        if (order.status !in listOf("DELIVERED", "CANCELLED", "REFUNDED")) {
                            Button(onClick = { vm.updateOrderStatus(order, "DELIVERED") }) {
                                Text("Delivered", maxLines = 1, softWrap = false)
                            }
                        }
                        if (order.status != "REFUNDED") {
                            OutlinedButton(
                                onClick = { vm.adminRefundOrder(order, "Admin-issued refund") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                            ) {
                                Text("Refund", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        item { Text("Support Tickets (${tickets.size})", style = MaterialTheme.typography.titleMedium) }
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
                        Text("Enable Refer & Earn Program", modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    OutlinedTextField(value = referrerBonus, onValueChange = { referrerBonus = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Referrer Bonus (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = refereeBonus, onValueChange = { refereeBonus = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("New User Welcome Bonus (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            vm.adminSaveReferEarn(enabled, referrerBonus.toDoubleOrNull() ?: 50.0, refereeBonus.toDoubleOrNull() ?: 30.0)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Refer & Earn Settings", maxLines = 1, softWrap = false) }
                }
            }
        }
        item { Text("Referral Activity (${referrals.size})", style = MaterialTheme.typography.titleMedium) }
        items(referrals, key = { it.id }) { ref ->
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${ref.refereeName} used ${ref.codeUsed}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(FormatUtils.dateTime(ref.createdAt), style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(FormatUtils.inr(ref.rewardAmount), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

private const val DEFAULT_WEB_ADMIN_URL = "https://gen-lang-client-0185568464.web.app/admin"
private const val WEB_ADMIN_PREFS = "emokart_admin_web_prefs"
private const val KEY_WEB_ADMIN_URL = "web_admin_url"

private fun isValidHttpsWebUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("https://", ignoreCase = true)) return false
    val parsed = trimmed.toUri()
    return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminMapsAndSecurityTab(
    vm: EmoKartViewModel,
    mapsConfig: MapsConfigSettings,
    whatsAppAuthConfig: WhatsAppAuthConfig = WhatsAppAuthConfig()
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val prefs = remember(context) { context.getSharedPreferences(WEB_ADMIN_PREFS, Context.MODE_PRIVATE) }

    var webAdminUrl by remember {
        mutableStateOf(prefs.getString(KEY_WEB_ADMIN_URL, DEFAULT_WEB_ADMIN_URL) ?: DEFAULT_WEB_ADMIN_URL)
    }
    var webUrlError by remember { mutableStateOf<String?>(null) }

    var waEnabled by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.enabled) }
    var waRequireReg by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.requireOnRegistration) }
    var waMode by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.resolvedMode()) }
    var waOtpTemplateId by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.otpTemplateId) }
    var waMessageId by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.whatsappMessageId) }
    var waPhoneNumberId by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.whatsappPhoneNumberId) }
    var waMetaTemplateName by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.metaTemplateName) }
    var waMetaLang by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.metaLanguageCode) }
    var waMetaVersion by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.metaApiVersion) }
    var waOtpLength by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.effectiveOtpLength().toString()) }
    var waExpiryMin by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.effectiveExpiryMinutes().toString()) }
    var waCooldownSec by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.effectiveCooldownSeconds().toString()) }
    var waProxyUrl by remember(whatsAppAuthConfig) { mutableStateOf(whatsAppAuthConfig.backendProxyBaseUrl) }

    var apiKey by remember(mapsConfig) { mutableStateOf(mapsConfig.googleMapsApiKey) }
    var defaultCommission by remember(mapsConfig) { mutableStateOf(mapsConfig.defaultCommissionPercent.toString()) }

    var oldPass by remember { mutableStateOf("") }
    var newPass1 by remember { mutableStateOf("") }
    var newPass2 by remember { mutableStateOf("") }

    val draftWaConfig = WhatsAppAuthConfig(
        enabled = waEnabled,
        requireOnRegistration = waRequireReg,
        apiMode = waMode.code,
        otpTemplateId = waOtpTemplateId,
        whatsappMessageId = waMessageId,
        whatsappPhoneNumberId = waPhoneNumberId,
        metaTemplateName = waMetaTemplateName,
        metaLanguageCode = waMetaLang,
        metaApiVersion = waMetaVersion,
        otpLength = waOtpLength.toIntOrNull() ?: 6,
        otpExpiryMinutes = waExpiryMin.toIntOrNull() ?: 5,
        resendCooldownSeconds = waCooldownSec.toIntOrNull() ?: 30,
        backendProxyBaseUrl = waProxyUrl
    )
    val waReady = vm.isWhatsAppAuthReady(draftWaConfig)
    val waStatusText = vm.whatsAppAuthStatusSummary(draftWaConfig)

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Admin Web Login Link (Any Device)", style = MaterialTheme.typography.headlineSmall)
                    }
                    Text(
                        "Open or share your cross-device Web Admin Portal link to sign in with your authorized Admin Google account from any phone, tablet, or PC browser.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = webAdminUrl,
                        onValueChange = {
                            webAdminUrl = it
                            webUrlError = null
                        },
                        label = { Text("Web Admin Portal URL (HTTPS)") },
                        isError = webUrlError != null,
                        supportingText = {
                            Text(webUrlError ?: "Default Firebase Hosting URL: $DEFAULT_WEB_ADMIN_URL")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_web_portal_url_input")
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cleaned = webAdminUrl.trim()
                                if (!isValidHttpsWebUrl(cleaned)) {
                                    webUrlError = "Please enter a valid https:// URL"
                                    return@OutlinedButton
                                }
                                prefs.edit { putString(KEY_WEB_ADMIN_URL, cleaned) }
                                clipboard.setText(AnnotatedString(cleaned))
                                Toast.makeText(context, "Admin web link copied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).testTag("admin_web_copy_link_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy")
                        }
                        OutlinedButton(
                            onClick = {
                                val cleaned = webAdminUrl.trim()
                                if (!isValidHttpsWebUrl(cleaned)) {
                                    webUrlError = "Please enter a valid https:// URL"
                                    return@OutlinedButton
                                }
                                prefs.edit { putString(KEY_WEB_ADMIN_URL, cleaned) }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Aaharee Admin Web Login")
                                    putExtra(Intent.EXTRA_TEXT, "Aaharee Admin Web Portal: $cleaned")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Admin Web Link"))
                            },
                            modifier = Modifier.weight(1f).testTag("admin_web_share_link_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Share")
                        }
                        Button(
                            onClick = {
                                val cleaned = webAdminUrl.trim()
                                if (!isValidHttpsWebUrl(cleaned)) {
                                    webUrlError = "Please enter a valid https:// URL"
                                    return@Button
                                }
                                prefs.edit { putString(KEY_WEB_ADMIN_URL, cleaned) }
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, cleaned.toUri()))
                                }.onFailure {
                                    Toast.makeText(context, "No browser app found", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("admin_web_open_link_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open")
                        }
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, tint = ZomatoEmerald)
                        Text("WhatsApp OTP Auth (Fast2SMS)", style = MaterialTheme.typography.headlineSmall)
                    }
                    Surface(
                        color = if (waReady) ZomatoEmerald.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (waReady) ZomatoEmerald.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Status: $waStatusText",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (waReady) ZomatoEmerald else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (vm.isWhatsAppClientKeyConfigured()) {
                                    "FAST2SMS_API_KEY is detected from AI Studio Secrets. For Play Store production, you can also set an HTTPS Backend Proxy URL below."
                                } else {
                                    "Keep your Fast2SMS API Key secure: set FAST2SMS_API_KEY in the AI Studio Secrets panel (or on your HTTPS backend server). Never store secret keys in Firestore."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable WhatsApp OTP Login & Reset", style = MaterialTheme.typography.titleSmall)
                            Text("Allow Customers, Vendors & Partners to sign in via fast2sms.com WhatsApp OTP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = waEnabled, onCheckedChange = { waEnabled = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Require WhatsApp OTP on Signup", style = MaterialTheme.typography.titleSmall)
                            Text("Enforce OTP verification before creating new accounts (active when configured)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = waRequireReg, onCheckedChange = { waRequireReg = it })
                    }

                    Text("Fast2SMS Delivery Mode", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Fast2SmsAuthMode.entries.forEach { mode ->
                            FilterChip(
                                selected = waMode == mode,
                                onClick = { waMode = mode },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("admin_wa_mode_${mode.code}")
                            )
                        }
                    }
                    Text(
                        waMode.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when (waMode) {
                        Fast2SmsAuthMode.SMART_OTP -> {
                            OutlinedTextField(
                                value = waOtpTemplateId,
                                onValueChange = { waOtpTemplateId = it },
                                label = { Text("Fast2SMS Smart OTP Template ID (otp_id)") },
                                supportingText = { Text("10-character Template ID from Fast2SMS Smart OTP Dashboard") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_wa_otp_template_id_input")
                            )
                        }
                        Fast2SmsAuthMode.WHATSAPP_TEMPLATE -> {
                            OutlinedTextField(
                                value = waMessageId,
                                onValueChange = { waMessageId = it },
                                label = { Text("Fast2SMS WhatsApp Message ID (message_id)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_wa_message_id_input")
                            )
                            OutlinedTextField(
                                value = waPhoneNumberId,
                                onValueChange = { waPhoneNumberId = it },
                                label = { Text("WhatsApp Phone Number ID (phone_number_id)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_wa_phone_number_id_input")
                            )
                        }
                        Fast2SmsAuthMode.META_CLOUD -> {
                            OutlinedTextField(
                                value = waPhoneNumberId,
                                onValueChange = { waPhoneNumberId = it },
                                label = { Text("WhatsApp Phone Number ID") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_wa_meta_phone_id_input")
                            )
                            OutlinedTextField(
                                value = waMetaTemplateName,
                                onValueChange = { waMetaTemplateName = it },
                                label = { Text("Approved Meta Auth Template Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_wa_meta_template_input")
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = waMetaLang,
                                    onValueChange = { waMetaLang = it },
                                    label = { Text("Language") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = waMetaVersion,
                                    onValueChange = { waMetaVersion = it },
                                    label = { Text("API Version") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = waOtpLength,
                            onValueChange = { waOtpLength = it.filter(Char::isDigit).take(1) },
                            label = { Text("Digits (4–8)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waExpiryMin,
                            onValueChange = { waExpiryMin = it.filter(Char::isDigit).take(2) },
                            label = { Text("Expiry (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waCooldownSec,
                            onValueChange = { waCooldownSec = it.filter(Char::isDigit).take(3) },
                            label = { Text("Resend (s)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = waProxyUrl,
                        onValueChange = { waProxyUrl = it },
                        label = { Text("Optional HTTPS Backend Proxy URL") },
                        supportingText = { Text("Recommended for Play Store production — routes OTP via /api/auth/whatsapp/* so FAST2SMS_API_KEY stays off-device") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_wa_proxy_url_input")
                    )

                    Button(
                        onClick = { vm.adminSaveWhatsAppAuthConfig(draftWaConfig) },
                        modifier = Modifier.fillMaxWidth().testTag("admin_save_whatsapp_auth_button")
                    ) { Text("Save Fast2SMS WhatsApp Auth Settings") }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Google Maps API Key Settings", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Leave blank to use Aaharee's Free Google Location & Live Route Tracker mode. Paste a Google Maps Embed/JS API key anytime to enable embedded map tiles.",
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
