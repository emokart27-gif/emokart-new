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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.GooglePayConfigSettings
import com.example.payment.GatewayEnvironmentMode
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentGatewayProvider
import com.example.payment.PaymentGatewayPublicConfig
import com.example.payment.PaymentGatewaySecretVault
import com.example.payment.PaymentTransactionLog
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPaymentGatewaysTab(
    vm: EmoKartViewModel,
    publicConfig: PaymentGatewayPublicConfig,
    secretVault: PaymentGatewaySecretVault,
    vaultSecretMask: String,
    paymentLogs: List<PaymentTransactionLog>,
    googlePayConfig: GooglePayConfigSettings = GooglePayConfigSettings()
) {
    var subTab by remember { mutableIntStateOf(0) } // 0 = Gateway Settings, 1 = Transaction & Payment Logs
    var refundTargetLog by remember { mutableStateOf<PaymentTransactionLog?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-navigation segmented pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                label = { Text("Gateway Settings") },
                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f).testTag("admin_gw_subtab_settings")
            )
            FilterChip(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                label = { Text("Payment Logs (${paymentLogs.size})") },
                leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f).testTag("admin_gw_subtab_logs")
            )
        }

        if (subTab == 0) {
            AdminGatewaySettingsPanel(
                vm = vm,
                publicConfig = publicConfig,
                secretVault = secretVault,
                vaultSecretMask = vaultSecretMask,
                googlePayConfig = googlePayConfig
            )
        } else {
            AdminPaymentLogsPanel(
                paymentLogs = paymentLogs,
                onInitiateRefund = { refundTargetLog = it }
            )
        }
    }

    refundTargetLog?.let { log ->
        AdminGatewayRefundDialog(
            log = log,
            onDismiss = { refundTargetLog = null },
            onConfirmRefund = { amount, reason ->
                vm.adminInitiateGatewayRefund(log, amount, reason)
                refundTargetLog = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminGatewaySettingsPanel(
    vm: EmoKartViewModel,
    publicConfig: PaymentGatewayPublicConfig,
    secretVault: PaymentGatewaySecretVault,
    vaultSecretMask: String,
    googlePayConfig: GooglePayConfigSettings
) {
    val clipboard = LocalClipboardManager.current

    var gpayEnabled by remember(googlePayConfig) { mutableStateOf(googlePayConfig.googlePayEnabled) }
    var gpayEnv by remember(googlePayConfig) { mutableStateOf(googlePayConfig.environment) }
    var gpayMerchantId by remember(googlePayConfig) { mutableStateOf(googlePayConfig.merchantId) }
    var gpayMerchantName by remember(googlePayConfig) { mutableStateOf(googlePayConfig.merchantName) }
    var gpayMerchantVpa by remember(googlePayConfig) { mutableStateOf(googlePayConfig.merchantVpa) }
    var gpayGatewayName by remember(googlePayConfig) { mutableStateOf(googlePayConfig.gatewayName) }
    var gpayGatewayMerchantId by remember(googlePayConfig) { mutableStateOf(googlePayConfig.gatewayMerchantId) }
    var gpayMcc by remember(googlePayConfig) { mutableStateOf(googlePayConfig.merchantCategoryCode) }
    var gpayTxPrefix by remember(googlePayConfig) { mutableStateOf(googlePayConfig.transactionNotePrefix) }

    var rzpEnabled by remember { mutableStateOf(publicConfig.razorpayEnabled) }
    var rzpMode by remember { mutableStateOf(publicConfig.razorpayMode) }
    var rzpKeyId by remember { mutableStateOf(publicConfig.razorpayKeyId) }
    var rzpMethods by remember { mutableStateOf(publicConfig.razorpayMethods.toSet()) }
    var newRzpSecret by remember { mutableStateOf("") }
    var newRzpWebhookSecret by remember { mutableStateOf("") }
    var showRzpSecrets by remember { mutableStateOf(false) }

    var ptmEnabled by remember { mutableStateOf(publicConfig.paytmEnabled) }
    var ptmMode by remember { mutableStateOf(publicConfig.paytmMode) }
    var ptmMid by remember { mutableStateOf(publicConfig.paytmMerchantId) }
    var ptmWebsite by remember { mutableStateOf(publicConfig.paytmWebsite) }
    var ptmIndustry by remember { mutableStateOf(publicConfig.paytmIndustryType) }
    var ptmMethods by remember { mutableStateOf(publicConfig.paytmMethods.toSet()) }
    var newPtmMerchantKey by remember { mutableStateOf("") }
    var newPtmWebhookSecret by remember { mutableStateOf("") }
    var showPtmSecrets by remember { mutableStateOf(false) }

    var primaryGateway by remember { mutableStateOf(publicConfig.primaryGateway) }
    var allowCustomerChoice by remember { mutableStateOf(publicConfig.allowCustomerChoice) }
    var backendUrl by remember { mutableStateOf(publicConfig.paymentBackendBaseUrl) }
    var newVaultSecret by remember { mutableStateOf("") }
    var showVaultSecret by remember { mutableStateOf(false) }

    LaunchedEffect(publicConfig) {
        rzpEnabled = publicConfig.razorpayEnabled
        rzpMode = publicConfig.razorpayMode
        rzpKeyId = publicConfig.razorpayKeyId
        rzpMethods = publicConfig.razorpayMethods.toSet()
        ptmEnabled = publicConfig.paytmEnabled
        ptmMode = publicConfig.paytmMode
        ptmMid = publicConfig.paytmMerchantId
        ptmWebsite = publicConfig.paytmWebsite
        ptmIndustry = publicConfig.paytmIndustryType
        ptmMethods = publicConfig.paytmMethods.toSet()
        primaryGateway = publicConfig.primaryGateway
        allowCustomerChoice = publicConfig.allowCustomerChoice
        backendUrl = publicConfig.paymentBackendBaseUrl
    }

    val draftConfig = PaymentGatewayPublicConfig(
        razorpayEnabled = rzpEnabled,
        razorpayMode = rzpMode,
        razorpayKeyId = rzpKeyId.trim(),
        razorpayMethods = rzpMethods.toList().ifEmpty { GatewayPaymentMethod.defaultCodes },
        paytmEnabled = ptmEnabled,
        paytmMode = ptmMode,
        paytmMerchantId = ptmMid.trim(),
        paytmWebsite = ptmWebsite.trim().ifBlank { if (ptmMode == "LIVE") "DEFAULT" else "WEBSTAGING" },
        paytmIndustryType = ptmIndustry.trim().ifBlank { "Retail" },
        paytmMethods = ptmMethods.toList().ifEmpty { GatewayPaymentMethod.defaultCodes },
        primaryGateway = primaryGateway,
        allowCustomerChoice = allowCustomerChoice,
        paymentBackendBaseUrl = backendUrl.trim()
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Google Pay Integration System (Live + Future API Ready)
        item {
            val gpayDraft = GooglePayConfigSettings(
                googlePayEnabled = gpayEnabled,
                environment = gpayEnv,
                merchantId = gpayMerchantId.trim(),
                merchantName = gpayMerchantName.trim().ifBlank { "EmoKart Marketplace" },
                merchantVpa = gpayMerchantVpa.trim(),
                gatewayName = gpayGatewayName.trim(),
                gatewayMerchantId = gpayGatewayMerchantId.trim(),
                merchantCategoryCode = gpayMcc.trim().ifBlank { "5411" },
                transactionNotePrefix = gpayTxPrefix.trim().ifBlank { "EmoKart Order" }
            )
            val statusSummary = when {
                !gpayEnabled -> "DISABLED • Hidden from customer checkout"
                gpayDraft.hasDirectGpayVpa() && gpayDraft.hasFutureApiIntegration() ->
                    "ACTIVE ($gpayEnv) • Google Pay App + API Credentials Ready"
                gpayDraft.hasDirectGpayVpa() ->
                    "ACTIVE ($gpayEnv) • Google Pay App Checkout Ready"
                gpayDraft.hasFutureApiIntegration() ->
                    "CONFIGURED ($gpayEnv) • Future Google Pay Business API Saved (add Business VPA for instant GPay app launch)"
                else ->
                    "PENDING SETUP • Enter Google Pay Business VPA or Merchant ID below to activate"
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (gpayEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth().testTag("admin_google_pay_config_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    "Google Pay Integration System",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (gpayEnabled) "ENABLED • $gpayEnv" else "DISABLED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (gpayEnabled) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = gpayEnabled,
                            onCheckedChange = { gpayEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("admin_gpay_enabled_switch")
                        )
                    }

                    Surface(
                        color = if (gpayDraft.isReadyForCheckout()) {
                            ZomatoEmerald.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusSummary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (gpayDraft.isReadyForCheckout()) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    Text("Google Pay Environment", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("TEST" to "TEST (Sandbox)", "PRODUCTION" to "PRODUCTION (Live)").forEach { (code, label) ->
                            FilterChip(
                                selected = gpayEnv == code,
                                onClick = { gpayEnv = code },
                                label = { Text(label) },
                                modifier = Modifier.testTag("admin_gpay_env_${code.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = gpayMerchantName,
                        onValueChange = { gpayMerchantName = it },
                        label = { Text("Merchant Display Name") },
                        placeholder = { Text("EmoKart Marketplace") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_gpay_merchant_name_input")
                    )

                    OutlinedTextField(
                        value = gpayMerchantVpa,
                        onValueChange = { gpayMerchantVpa = it },
                        label = { Text("Google Pay Business VPA / Payee Address") },
                        placeholder = { Text("e.g. emokart@okicici or merchant@okaxis") },
                        supportingText = {
                            Text("Launches the Google Pay app directly at customer checkout. Leave blank until your GPay Business account is active.")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_gpay_vpa_input")
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        "Future Google Pay Business API & Processor Credentials (Optional)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    OutlinedTextField(
                        value = gpayMerchantId,
                        onValueChange = { gpayMerchantId = it },
                        label = { Text("Google Pay Merchant ID (Google Pay Business Console)") },
                        placeholder = { Text("e.g. BCR2DN4T...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_gpay_merchant_id_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gpayGatewayName,
                            onValueChange = { gpayGatewayName = it },
                            label = { Text("Processor / Gateway") },
                            placeholder = { Text("razorpay / stripe") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_gpay_gateway_name_input")
                        )
                        OutlinedTextField(
                            value = gpayGatewayMerchantId,
                            onValueChange = { gpayGatewayMerchantId = it },
                            label = { Text("Gateway Merchant ID") },
                            placeholder = { Text("Processor MID") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_gpay_gateway_mid_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = gpayMcc,
                            onValueChange = { gpayMcc = it.filter(Char::isDigit).take(6) },
                            label = { Text("Merchant Code (MCC)") },
                            placeholder = { Text("5411") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_gpay_mcc_input")
                        )
                        OutlinedTextField(
                            value = gpayTxPrefix,
                            onValueChange = { gpayTxPrefix = it },
                            label = { Text("Tx Note Prefix") },
                            placeholder = { Text("EmoKart Order") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_gpay_tx_prefix_input")
                        )
                    }

                    Button(
                        onClick = { vm.adminSaveGooglePayConfig(gpayDraft) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_save_google_pay_config_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Save Google Pay Integration", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 1. Global Routing & Checkout Behaviour
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            "Multi-Gateway Routing & Checkout Control",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "Customers only see active gateways below. Secrets are AES-256-GCM encrypted in an Admin-only Firestore vault.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Default / Primary Gateway", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PaymentGatewayProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = primaryGateway == provider.code,
                                onClick = { primaryGateway = provider.code },
                                label = { Text(provider.displayName) },
                                modifier = Modifier.testTag("admin_primary_gw_${provider.code.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text("Allow Customer Gateway Choice", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (allowCustomerChoice) "When both Razorpay & Paytm are ON, customers can choose either at checkout."
                                else "Checkout uses only the Primary Gateway (with fallback if disabled).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = allowCustomerChoice,
                            onCheckedChange = { allowCustomerChoice = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("admin_gw_allow_customer_choice_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        value = backendUrl,
                        onValueChange = { backendUrl = it },
                        label = { Text("Payment Server HTTPS Base URL") },
                        placeholder = { Text("https://payments.yourdomain.com") },
                        supportingText = {
                            Text("Used for server-side order creation, signature verification, webhooks & refunds.")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_gw_backend_url_input")
                    )

                    // Copyable webhook endpoints
                    WebhookEndpointRow(
                        label = "Razorpay Webhook URL",
                        url = draftConfig.webhookUrlFor(PaymentGatewayProvider.RAZORPAY),
                        events = "payment.captured, payment.failed, refund.processed",
                        onCopy = {
                            clipboard.setText(AnnotatedString(draftConfig.webhookUrlFor(PaymentGatewayProvider.RAZORPAY)))
                            vm.showMessage("Copied Razorpay webhook URL")
                        }
                    )
                    WebhookEndpointRow(
                        label = "Paytm Webhook / Callback URL",
                        url = draftConfig.webhookUrlFor(PaymentGatewayProvider.PAYTM),
                        events = "TXN_SUCCESS, TXN_FAILURE, REFUND_SUCCESS",
                        onCopy = {
                            clipboard.setText(AnnotatedString(draftConfig.webhookUrlFor(PaymentGatewayProvider.PAYTM)))
                            vm.showMessage("Copied Paytm webhook URL")
                        }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // PAYMENT_VAULT_SECRET — Admin-managed master encryption passphrase (set anytime)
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
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (vaultSecretMask.isNotBlank()) ZomatoEmerald else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Vault Master Key (PAYMENT_VAULT_SECRET)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (vaultSecretMask.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    newVaultSecret = ""
                                    vm.adminClearPaymentVaultSecret()
                                },
                                modifier = Modifier.testTag("admin_gw_vault_secret_clear_button")
                            ) {
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    Surface(
                        color = if (vaultSecretMask.isNotBlank()) {
                            ZomatoEmerald.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (vaultSecretMask.isNotBlank()) {
                                "Active Vault Key: $vaultSecretMask • Stored locally in hardware Android Keystore (never uploaded to Firestore)."
                            } else {
                                "Optional for now — you can enter PAYMENT_VAULT_SECRET later after activating your payment gateway. Existing keys will automatically re-encrypt when you set it."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (vaultSecretMask.isNotBlank()) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    OutlinedTextField(
                        value = newVaultSecret,
                        onValueChange = { newVaultSecret = it },
                        label = { Text("PAYMENT_VAULT_SECRET") },
                        placeholder = {
                            Text(
                                if (vaultSecretMask.isNotBlank()) "Enter new secret to rotate (min 8 chars)"
                                else "Set anytime after gateway activation (min 8 chars)"
                            )
                        },
                        supportingText = {
                            Text("Must match PAYMENT_VAULT_SECRET on your payment server so it can decrypt Razorpay & Paytm secrets. Leave blank to keep current.")
                        },
                        singleLine = true,
                        visualTransformation = if (showVaultSecret) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showVaultSecret = !showVaultSecret }) {
                                Icon(
                                    imageVector = if (showVaultSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showVaultSecret) "Hide vault secret" else "Show vault secret"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_gw_vault_secret_input")
                    )
                }
            }
        }

        // 2. Razorpay Configuration Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (rzpEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Razorpay", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    if (rzpEnabled) "ACTIVE • ${GatewayEnvironmentMode.fromCode(rzpMode).label}" else "INACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (rzpEnabled) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = rzpEnabled,
                            onCheckedChange = { rzpEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("admin_razorpay_toggle")
                        )
                    }

                    Text("Environment Mode", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GatewayEnvironmentMode.entries.forEach { m ->
                            FilterChip(
                                selected = rzpMode == m.code,
                                onClick = { rzpMode = m.code },
                                label = { Text(m.label) },
                                modifier = Modifier.testTag("admin_rzp_mode_${m.code.lowercase()}")
                            )
                        }
                    }

                    Text("Enabled Checkout Methods", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GatewayPaymentMethod.entries.forEach { method ->
                            val selected = method.code in rzpMethods
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    rzpMethods = if (selected && rzpMethods.size > 1) rzpMethods - method.code else rzpMethods + method.code
                                },
                                label = { Text(method.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = rzpKeyId,
                        onValueChange = { rzpKeyId = it },
                        label = { Text("Razorpay Key ID") },
                        placeholder = { Text(if (rzpMode == "LIVE") "rzp_live_..." else "rzp_test_...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_rzp_key_id_input")
                    )

                    EncryptedSecretField(
                        value = newRzpSecret,
                        onValueChange = { newRzpSecret = it },
                        label = "Razorpay Key Secret (AES-256 Encrypted)",
                        savedMask = secretVault.razorpayKeySecretMask,
                        visible = showRzpSecrets,
                        onToggleVisible = { showRzpSecrets = !showRzpSecrets },
                        testTag = "admin_rzp_key_secret_input"
                    )

                    EncryptedSecretField(
                        value = newRzpWebhookSecret,
                        onValueChange = { newRzpWebhookSecret = it },
                        label = "Razorpay Webhook Secret (AES-256 Encrypted)",
                        savedMask = secretVault.razorpayWebhookSecretMask,
                        visible = showRzpSecrets,
                        onToggleVisible = { showRzpSecrets = !showRzpSecrets },
                        testTag = "admin_rzp_webhook_secret_input"
                    )
                }
            }
        }

        // 3. Paytm Configuration Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (ptmEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Paytm Payment Gateway", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    if (ptmEnabled) "ACTIVE • ${GatewayEnvironmentMode.fromCode(ptmMode).label}" else "INACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ptmEnabled) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = ptmEnabled,
                            onCheckedChange = { ptmEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("admin_paytm_toggle")
                        )
                    }

                    Text("Environment Mode", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GatewayEnvironmentMode.entries.forEach { m ->
                            FilterChip(
                                selected = ptmMode == m.code,
                                onClick = {
                                    ptmMode = m.code
                                    if (m == GatewayEnvironmentMode.SANDBOX && ptmWebsite == "DEFAULT") ptmWebsite = "WEBSTAGING"
                                    if (m == GatewayEnvironmentMode.LIVE && ptmWebsite == "WEBSTAGING") ptmWebsite = "DEFAULT"
                                },
                                label = { Text(m.label) },
                                modifier = Modifier.testTag("admin_ptm_mode_${m.code.lowercase()}")
                            )
                        }
                    }

                    Text("Enabled Checkout Methods", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GatewayPaymentMethod.entries.forEach { method ->
                            val selected = method.code in ptmMethods
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    ptmMethods = if (selected && ptmMethods.size > 1) ptmMethods - method.code else ptmMethods + method.code
                                },
                                label = { Text(method.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = ptmMid,
                        onValueChange = { ptmMid = it },
                        label = { Text("Paytm Merchant ID (MID)") },
                        placeholder = { Text("e.g. EMOKAR1234567890") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_ptm_mid_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ptmWebsite,
                            onValueChange = { ptmWebsite = it },
                            label = { Text("Website") },
                            placeholder = { Text("WEBSTAGING / DEFAULT") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_ptm_website_input")
                        )
                        OutlinedTextField(
                            value = ptmIndustry,
                            onValueChange = { ptmIndustry = it },
                            label = { Text("Industry Type") },
                            placeholder = { Text("Retail") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("admin_ptm_industry_input")
                        )
                    }

                    EncryptedSecretField(
                        value = newPtmMerchantKey,
                        onValueChange = { newPtmMerchantKey = it },
                        label = "Paytm Merchant Key (AES-256 Encrypted)",
                        savedMask = secretVault.paytmMerchantKeyMask,
                        visible = showPtmSecrets,
                        onToggleVisible = { showPtmSecrets = !showPtmSecrets },
                        testTag = "admin_ptm_merchant_key_input"
                    )

                    EncryptedSecretField(
                        value = newPtmWebhookSecret,
                        onValueChange = { newPtmWebhookSecret = it },
                        label = "Paytm Webhook Secret (Optional / Encrypted)",
                        savedMask = secretVault.paytmWebhookSecretMask,
                        visible = showPtmSecrets,
                        onToggleVisible = { showPtmSecrets = !showPtmSecrets },
                        testTag = "admin_ptm_webhook_secret_input"
                    )
                }
            }
        }

        // Save Action Button
        item {
            Button(
                onClick = {
                    vm.adminSavePaymentGateways(
                        publicConfig = draftConfig,
                        newRazorpayKeySecret = newRzpSecret,
                        newRazorpayWebhookSecret = newRzpWebhookSecret,
                        newPaytmMerchantKey = newPtmMerchantKey,
                        newPaytmWebhookSecret = newPtmWebhookSecret,
                        newPaymentVaultSecret = newVaultSecret
                    )
                    newRzpSecret = ""
                    newRzpWebhookSecret = ""
                    newPtmMerchantKey = ""
                    newPtmWebhookSecret = ""
                    newVaultSecret = ""
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_payment_gateways_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Payment Gateways & Encrypt Keys", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WebhookEndpointRow(
    label: String,
    url: String,
    events: String,
    onCopy: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    url,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Events: $events",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EncryptedSecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    savedMask: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (savedMask.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = ZomatoEmerald, modifier = Modifier.size(14.dp))
                Text(
                    "Stored encrypted: $savedMask (leave blank to keep existing)",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZomatoEmerald
                )
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(if (savedMask.isNotBlank()) "Enter new secret to rotate key" else "Enter secret key") },
            singleLine = true,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (visible) "Hide secret" else "Show secret"
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminPaymentLogsPanel(
    paymentLogs: List<PaymentTransactionLog>,
    onInitiateRefund: (PaymentTransactionLog) -> Unit
) {
    var statusFilter by remember { mutableStateOf("ALL") }
    var gatewayFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(paymentLogs, statusFilter, gatewayFilter) {
        paymentLogs.filter { log ->
            val matchStatus = statusFilter == "ALL" || log.status.equals(statusFilter, ignoreCase = true)
            val matchGw = gatewayFilter == "ALL" || log.gateway.equals(gatewayFilter, ignoreCase = true)
            matchStatus && matchGw
        }
    }

    val capturedVolume = remember(paymentLogs) {
        paymentLogs.filter { it.status in listOf("CAPTURED", "PARTIAL_REFUND") }.sumOf { it.amount }
    }
    val refundedVolume = remember(paymentLogs) {
        paymentLogs.sumOf { it.refundAmount }
    }
    val failedCount = remember(paymentLogs) {
        paymentLogs.count { it.status in listOf("FAILED", "CANCELLED") }
    }

    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // KPI Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaymentMetricCard(
                    title = "Captured",
                    value = FormatUtils.inr(capturedVolume),
                    accent = ZomatoEmerald,
                    modifier = Modifier.weight(1f)
                )
                PaymentMetricCard(
                    title = "Refunded",
                    value = FormatUtils.inr(refundedVolume),
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                PaymentMetricCard(
                    title = "Failed/Can.",
                    value = "$failedCount",
                    accent = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Gateway & Status Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "GOOGLE_PAY", "RAZORPAY", "PAYTM").forEach { gw ->
                        FilterChip(
                            selected = gatewayFilter == gw,
                            onClick = { gatewayFilter = gw },
                            label = {
                                Text(
                                    when (gw) {
                                        "ALL" -> "All Gateways"
                                        "GOOGLE_PAY" -> "Google Pay"
                                        else -> gw
                                    }
                                )
                            }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "CAPTURED", "PENDING", "FAILED", "CANCELLED", "REFUNDED", "PARTIAL_REFUND").forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.replace("_", " ")) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("No payment logs match these filters", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Transactions, webhook updates, failures, and refunds appear here automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id.ifBlank { "${it.orderId}_${it.gatewayOrderId}_${it.hashCode()}" } }) { log ->
            val statusColor = when (log.status) {
                "CAPTURED" -> ZomatoEmerald
                "REFUNDED", "PARTIAL_REFUND" -> MaterialTheme.colorScheme.tertiary
                "FAILED", "CANCELLED" -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.secondary
            }
            val timestampLabel = log.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Just now"
            val canRefund = log.status == "CAPTURED" || (log.status == "PARTIAL_REFUND" && log.refundAmount < log.amount - 0.01)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("admin_payment_log_card_${log.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Order #${log.orderId.takeLast(8).uppercase()}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${log.customerName.ifBlank { "Customer" }} • ${log.vendorName.ifBlank { "Store" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                FormatUtils.inr(log.amount),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = statusColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    log.status.replace("_", " "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                "${log.gateway} (${log.mode})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                log.paymentMethod,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        if (log.signatureVerified) {
                            Surface(color = ZomatoEmerald.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ZomatoEmerald, modifier = Modifier.size(12.dp))
                                    Text("Verified", style = MaterialTheme.typography.labelSmall, color = ZomatoEmerald)
                                }
                            }
                        }
                        Text(
                            timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 3.dp)
                        )
                    }

                    if (log.gatewayPaymentId.isNotBlank() || log.gatewayOrderId.isNotBlank()) {
                        Text(
                            "GW Order: ${log.gatewayOrderId.ifBlank { "—" }}  |  Pay ID: ${log.gatewayPaymentId.ifBlank { "—" }}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!log.webhookEvent.isNullOrBlank()) {
                        Text(
                            "Webhook Event: ${log.webhookEvent}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (!log.failureReason.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                            Text(
                                log.failureReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    if (!log.refundId.isNullOrBlank() || log.refundAmount > 0.0) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    "Refunded ${FormatUtils.inr(log.refundAmount)} • ID: ${log.refundId.orEmpty()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                if (!log.refundReason.isNullOrBlank()) {
                                    Text(
                                        log.refundReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (canRefund) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(
                                onClick = { onInitiateRefund(log) },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("admin_refund_log_button_${log.id}")
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Issue Refund")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentMetricCard(
    title: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = accent)
        }
    }
}

@Composable
private fun AdminGatewayRefundDialog(
    log: PaymentTransactionLog,
    onDismiss: () -> Unit,
    onConfirmRefund: (Double, String) -> Unit
) {
    val maxRefundable = (log.amount - log.refundAmount).coerceAtLeast(0.0)
    var amountText by remember(log.id) { mutableStateOf("%.2f".format(maxRefundable)) }
    var reason by remember(log.id) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Issue ${log.gateway} Refund") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Order #${log.orderId.takeLast(8).uppercase()} • Max refundable: ${FormatUtils.inr(maxRefundable)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Refund Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_refund_amount_input")
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Refund Reason") },
                    placeholder = { Text("e.g. Order cancelled / item missing") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_refund_reason_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: maxRefundable
                    onConfirmRefund(amt, reason.ifBlank { "Admin initiated refund" })
                },
                modifier = Modifier.testTag("admin_confirm_refund_button")
            ) {
                Text("Process Refund")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
