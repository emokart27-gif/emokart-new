package com.example.ui.screens

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.location.LocationTracker
import com.example.model.Account
import com.example.model.LedgerTransaction
import com.example.model.LegalSettings
import com.example.model.Order
import com.example.model.Rating
import com.example.model.ReferEarnSettings
import com.example.model.ReferralRecord
import com.example.ui.components.GoogleAddressAutocompleteField
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.components.LiveDeliveryTrackerCard
import com.example.ui.components.OrderStatusTimeline
import com.example.ui.components.RatingEditorDialog
import com.example.ui.components.SosEmergencyPillButton
import com.example.ui.components.ThemeSelectorCard
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentGatewayProvider
import com.example.payment.PaymentGatewayPublicConfig
import com.example.util.FormatUtils
import com.example.util.IndianLanguage
import com.example.util.LocalAppStrings
import com.example.viewmodel.EmoKartViewModel
import kotlinx.coroutines.launch

@Composable
fun CustomerTrackOrdersTab(
    orders: List<Order>,
    googleMapsApiKey: String,
    paymentGatewayConfig: PaymentGatewayPublicConfig = PaymentGatewayPublicConfig(),
    onOpenChat: (Order) -> Unit,
    onCancelOrder: (Order) -> Unit,
    onRetryPendingPayment: (Order, PaymentGatewayProvider, GatewayPaymentMethod) -> Unit = { _, _, _ -> },
    onOpenSos: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.trackOrders, style = MaterialTheme.typography.headlineSmall)
                SosEmergencyPillButton(onClick = onOpenSos)
            }
        }

        if (orders.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp)) {
                    Text("No orders yet. Add items from Market to start tracking live delivery!", modifier = Modifier.padding(16.dp))
                }
            }
        } else {
            items(orders, key = { it.id }) { order ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(order.vendorName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Order #${order.id.takeLast(6)} • ${FormatUtils.dateTime(order.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                FormatUtils.inr(order.totalAmount),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            order.parsedItems().joinToString(", ") { "${it.qty}× ${it.name}" },
                            style = MaterialTheme.typography.bodySmall
                        )

                        OrderStatusTimeline(statusRaw = order.status)

                        if (order.status == "PAYMENT_PENDING") {
                            val activeGateways = paymentGatewayConfig.checkoutSelectableGateways()
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth().testTag("pending_payment_card_${order.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Payment Pending — Order Not Confirmed Yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    if (!order.paymentFailureReason.isNullOrBlank()) {
                                        Text(
                                            order.paymentFailureReason,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (activeGateways.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            activeGateways.forEach { gw ->
                                                val method = paymentGatewayConfig.methodsFor(gw).firstOrNull() ?: GatewayPaymentMethod.UPI
                                                Button(
                                                    onClick = { onRetryPendingPayment(order, gw, method) },
                                                    modifier = Modifier.weight(1f).testTag("retry_order_${order.id}_${gw.code.lowercase()}")
                                                ) {
                                                    Text("Pay via ${gw.displayName}")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (order.status != "DELIVERED" && order.status != "CANCELLED") {
                            if (order.deliveryOtp.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth().testTag("customer_delivery_otp_${order.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Delivery Verification OTP",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "Share this 4-digit PIN with your rider at handover",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                                            )
                                        }
                                        Surface(color = MaterialTheme.colorScheme.secondary, shape = RoundedCornerShape(10.dp)) {
                                            Text(
                                                order.deliveryOtp,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSecondary,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (!order.upiTransactionRef.isNullOrBlank()) {
                                Text(
                                    "Payment Ref: ${order.upiTransactionRef} (${order.paymentGateway ?: order.paymentMethod} • ${order.paymentStatus})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LiveDeliveryTrackerCard(order = order, googleMapsApiKey = googleMapsApiKey)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOpenChat(order) },
                                modifier = Modifier.weight(1f).testTag("open_chat_${order.id}")
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Free Chat")
                            }
                            if (order.status == "PLACED" || order.status == "PAYMENT_PENDING") {
                                OutlinedButton(onClick = { onCancelOrder(order) }) {
                                    Text("Cancel")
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
fun CustomerHistoryAndRatingsTab(
    orders: List<Order>,
    transactions: List<LedgerTransaction>,
    ratings: List<Rating>,
    onOpenChat: (Order) -> Unit,
    onSubmitOrUpdateRating: (existing: Rating?, order: Order, stars: Int, comment: String) -> Unit
) {
    var filterTx by remember { mutableStateOf(false) }
    var ratingTarget by remember { mutableStateOf<Pair<Order, Rating?>?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Orders & Transactions", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = !filterTx, onClick = { filterTx = false }, label = { Text("Orders") })
                    FilterChip(selected = filterTx, onClick = { filterTx = true }, label = { Text("Ledger") })
                }
            }
        }

        if (!filterTx) {
            if (orders.isEmpty()) {
                item { Text("No order history yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(orders, key = { it.id }) { order ->
                val existingRating = ratings.firstOrNull { it.orderId == order.id }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${order.vendorName} (#${order.id.takeLast(6)})", style = MaterialTheme.typography.titleSmall)
                            Text(order.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(
                            order.parsedItems().joinToString(", ") { "${it.qty}× ${it.name}" },
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Total: ${FormatUtils.inr(order.totalAmount)} (Tip: ${FormatUtils.inr(order.tipAmount)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (existingRating != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Rated ${existingRating.stars}/5", style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Text("Not rated yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenChat(order) },
                                    modifier = Modifier.testTag("history_chat_${order.id}")
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = "Free Order Chat", modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Free Chat")
                                }
                                OutlinedButton(
                                    onClick = { ratingTarget = order to existingRating },
                                    modifier = Modifier.testTag("rate_order_${order.id}")
                                ) {
                                    Icon(
                                        if (existingRating == null) Icons.Rounded.Star else Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (existingRating == null) "Rate 5★" else "Edit Rating")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (transactions.isEmpty()) {
                item { Text("No financial transactions recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(transactions, key = { it.id }) { tx ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.type.replace("_", " "), style = MaterialTheme.typography.titleSmall)
                            Text(tx.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.dateTime(tx.createdAt), style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            "${if (tx.direction == "CREDIT") "+" else "-"}${FormatUtils.inr(tx.amount)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (tx.direction == "CREDIT") MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    ratingTarget?.let { (order, existing) ->
        RatingEditorDialog(
            vendorName = order.vendorName,
            existingRating = existing,
            onDismiss = { ratingTarget = null },
            onSubmit = { stars, comment ->
                onSubmitOrUpdateRating(existing, order, stars, comment)
                ratingTarget = null
            }
        )
    }
}

@Composable
fun CustomerProfileTab(
    vm: EmoKartViewModel,
    account: Account,
    googleMapsApiKey: String,
    referSettings: ReferEarnSettings,
    referrals: List<ReferralRecord>,
    legalSettings: LegalSettings,
    onOpenSupport: () -> Unit,
    onOpenLanguagePicker: () -> Unit = {},
    onOpenSos: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val tracker = remember(context) { LocationTracker(context) }
    val liveGpsEnabled by vm.liveGpsTrackingEnabled.collectAsStateWithLifecycle()
    val preferredLanguage by vm.preferredLanguage.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()

    var fullName by remember(account.id) { mutableStateOf(account.fullName) }
    var phone by remember(account.id) { mutableStateOf(account.phone) }
    var pinCode by remember(account.id) { mutableStateOf(account.pinCode) }
    var lastAutoPin by remember(account.id) { mutableStateOf(account.pinCode) }
    var address by remember(account.id) { mutableStateOf(account.address ?: "") }
    var pinLoading by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var legalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun detectGps() {
        scope.launch {
            tracker.detectCurrentLocation()
                .onSuccess { loc ->
                    if (loc.pinCode.length == 6 && loc.pinCode.all(Char::isDigit)) {
                        lastAutoPin = loc.pinCode
                        pinCode = loc.pinCode
                    }
                    address = loc.fullAddress
                    vm.applyDetectedLocation(loc)
                    if (loc.pinCode.length == 6) {
                        vm.showMessage("GPS updated: PIN ${loc.pinCode}")
                    }
                }
                .onFailure { vm.showMessage(it.localizedMessage ?: "Enable GPS", true) }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            detectGps()
            vm.setLiveGpsTracking(true)
        }
    }

    LaunchedEffect(pinCode) {
        if (pinCode.length == 6 && pinCode.all(Char::isDigit) && pinCode != lastAutoPin) {
            pinLoading = true
            tracker.lookupLocationFromPin(pinCode)
                .onSuccess { loc ->
                    lastAutoPin = loc.pinCode
                    address = loc.fullAddress
                    vm.applyDetectedLocation(loc)
                }
            pinLoading = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.profile, style = MaterialTheme.typography.headlineSmall)
                SosEmergencyPillButton(onClick = onOpenSos)
            }
        }

        // Day Mode / Night Mode / System Default Theme Selector
        item {
            ThemeSelectorCard(
                selectedMode = themeMode,
                onSelectMode = { vm.setThemeMode(it) }
            )
        }

        // Indian App Language Preference Card
        item {
            val currentLang = IndianLanguage.fromCode(preferredLanguage)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(strings.preferredLanguage, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${currentLang.nativeName} (${currentLang.englishName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenLanguagePicker,
                        modifier = Modifier.testTag("profile_change_language_button")
                    ) {
                        Text(strings.changeLanguage)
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
                    Text("@${account.username} • Wallet: ${FormatUtils.inr(account.walletBalance)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Indian WhatsApp Number (+91)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = if (liveGpsEnabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Live GPS Location Auto-Update", style = MaterialTheme.typography.labelLarge)
                            }
                            Switch(
                                checked = liveGpsEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && !tracker.hasLocationPermission()) {
                                        permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                                    } else {
                                        vm.setLiveGpsTracking(enable)
                                    }
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pinCode,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinCode = it },
                            label = { Text("PIN Code (auto-fetches location)") },
                            trailingIcon = {
                                if (pinLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (tracker.hasLocationPermission()) detectGps()
                                else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            },
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = "Detect GPS", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("GPS")
                        }
                    }
                    GoogleAddressAutocompleteField(
                        value = address,
                        onValueChange = { address = it },
                        googleMapsApiKey = googleMapsApiKey,
                        label = "Saved Delivery Address (Google suggestions)",
                        onSuggestionSelected = { resolved ->
                            if (resolved.pinCode.length == 6 && resolved.pinCode.all(Char::isDigit)) {
                                lastAutoPin = resolved.pinCode
                                pinCode = resolved.pinCode
                            }
                            address = resolved.fullAddress
                            vm.applyDetectedLocation(resolved)
                        },
                        testTag = "profile_address_autocomplete"
                    )
                    Button(
                        onClick = { vm.updateProfile(fullName, phone, pinCode, address) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Profile & Location")
                    }
                }
            }
        }

        // Refer & Earn Card
        if (referSettings.referEnabled) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(8.dp))
                            Text("Refer & Earn", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Share code ${account.referralCode} — You earn ${FormatUtils.inr(referSettings.referrerBonus)} & your friend gets ${FormatUtils.inr(referSettings.refereeBonus)}!",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("Total Referrals: ${referrals.size}", style = MaterialTheme.typography.labelMedium)
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join EmoKart India for fast Food, Grocery & Fresh Sabzi delivery! Use my referral code ${account.referralCode} to get ${FormatUtils.inr(referSettings.refereeBonus)} bonus!")
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share Referral Code")) }
                            }
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Code ${account.referralCode}")
                        }
                    }
                }
            }
        }

        // Help, Legal, Logout & Delete Request
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Help & Support FAQ / Chat")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { legalDialog = "Terms & Conditions" to legalSettings.termsAndConditions }) { Text("Terms") }
                        TextButton(onClick = { legalDialog = "Privacy Policy" to legalSettings.privacyPolicy }) { Text("Privacy") }
                        TextButton(onClick = { legalDialog = "Refund Rules" to legalSettings.refundRules }) { Text("Refunds") }
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.logoutRoleSession() },
                            modifier = Modifier.weight(1f).testTag("customer_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Logout")
                        }
                        Button(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).testTag("delete_profile_request_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete Profile")
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Request Profile Deletion?") },
            text = { Text("This submits a profile deletion request to Admin and logs you out of your EmoKart profile.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        vm.requestDeleteProfile()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Confirm Request") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }

    legalDialog?.let { (t, b) ->
        LegalDocumentDialog(title = t, body = b, onDismiss = { legalDialog = null })
    }
}
