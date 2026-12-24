package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.location.LocationTracker
import com.example.model.Account
import com.example.model.LegalSettings
import com.example.model.Order
import com.example.notifications.OrderAlertRinger
import com.example.ui.components.GoogleAddressAutocompleteField
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.components.ThemeSelectorCard
import com.example.ui.theme.ZomatoEmerald
import com.example.ui.theme.ZomatoRed
import com.example.util.FormatUtils
import com.example.util.GeoUtils
import com.example.util.ImageUtils
import com.example.util.PartnerPickupMatcher
import com.example.viewmodel.EmoKartViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IncomingOrderAlertModal(
    order: Order,
    partnerLat: Double,
    partnerLng: Double,
    timeoutSeconds: Int,
    codBlocked: Boolean,
    soundEnabled: Boolean,
    onAccept: () -> Unit,
    onDecline: (reason: String) -> Unit,
    onTimeout: () -> Unit
) {
    val context = LocalContext.current
    val totalSec = timeoutSeconds.coerceIn(15, 120)
    val initialRemaining = remember(order.id, order.offerExpiresAtMillis, totalSec) {
        if (order.offerExpiresAtMillis > 0L) {
            ((order.offerExpiresAtMillis - System.currentTimeMillis()) / 1000L).toInt().coerceIn(5, totalSec)
        } else {
            totalSec
        }
    }
    var remainingSec by remember(order.id) { mutableIntStateOf(initialRemaining) }
    var selectedReason by remember(order.id) { mutableStateOf("Too far") }
    var showDeclineReasons by remember(order.id) { mutableStateOf(false) }
    var ringMuted by remember(order.id) { mutableStateOf(false) }
    val ringKey = remember(order.id) { "partner_${order.id}" }

    // Continuous loud order ring + vibration until accepted, declined, timed out, or muted
    DisposableEffect(ringKey, soundEnabled, ringMuted) {
        if (soundEnabled && !ringMuted) {
            OrderAlertRinger.startRinging(context, ringKey)
        } else {
            OrderAlertRinger.stopIfKeyMatches(ringKey)
        }
        onDispose {
            OrderAlertRinger.stopIfKeyMatches(ringKey)
        }
    }

    // 1-second live countdown timer
    LaunchedEffect(order.id) {
        while (remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        OrderAlertRinger.stopRinging()
        onTimeout()
    }

    val fractionTarget = (remainingSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = fractionTarget,
        animationSpec = tween(durationMillis = 850, easing = LinearEasing),
        label = "offer_countdown"
    )

    val pickupKm = remember(partnerLat, partnerLng, order.vendorLat, order.vendorLng) {
        PartnerPickupMatcher.pickupDistanceKm(partnerLat, partnerLng, order.vendorLat, order.vendorLng)
    }
    val totalKm = remember(pickupKm, order.distanceKm) {
        kotlin.math.round(((pickupKm ?: 0.0) + order.distanceKm) * 10.0) / 10.0
    }
    val itemCount = remember(order.items) { order.parsedItems().sumOf { it.qty } }
    val basePayout = remember(order) {
        (order.partnerPayoutAmount - order.tipAmount).coerceAtLeast(0.0)
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("incoming_order_alert_modal"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, ZomatoRed),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with circular countdown ring
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(color = ZomatoRed.copy(alpha = 0.14f), shape = CircleShape, modifier = Modifier.size(42.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = ZomatoRed)
                            }
                        }
                        Column {
                            Text("New Delivery Request!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ZomatoRed)
                            Text("Order #${order.id.takeLast(6)} • ${order.paymentMethod}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) {
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.fillMaxSize(),
                            color = if (remainingSec <= 8) ZomatoRed else ZomatoEmerald,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeWidth = 5.dp,
                            strokeCap = StrokeCap.Round
                        )
                        Text("${remainingSec}s", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    }
                }

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = if (remainingSec <= 8) ZomatoRed else ZomatoEmerald,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )

                // Loud ring indicator + accessible Mute Ring toggle
                if (soundEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = if (ringMuted) MaterialTheme.colorScheme.surfaceVariant else ZomatoRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (ringMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = if (ringMuted) MaterialTheme.colorScheme.onSurfaceVariant else ZomatoRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (ringMuted) stringResource(R.string.order_ring_muted) else stringResource(R.string.order_ring_active_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ringMuted) MaterialTheme.colorScheme.onSurfaceVariant else ZomatoRed
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { ringMuted = !ringMuted },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("partner_incoming_mute_ring")
                        ) {
                            Icon(
                                imageVector = if (ringMuted) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = stringResource(if (ringMuted) R.string.order_ring_muted else R.string.order_ring_mute),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (ringMuted) "Unmute" else stringResource(R.string.order_ring_mute),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Earning Highlight Card
                Card(colors = CardDefaults.cardColors(containerColor = ZomatoEmerald.copy(alpha = 0.12f)), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Estimated Payout", style = MaterialTheme.typography.labelLarge, color = ZomatoEmerald, fontWeight = FontWeight.Bold)
                            Surface(color = ZomatoEmerald, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    "${order.surgeMultiplier}x • ${totalKm} km total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(FormatUtils.inr(order.partnerPayoutAmount), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = ZomatoEmerald)
                        Text(
                            "Base/Dist Pay: ${FormatUtils.inr(basePayout)} + Tip (100%): ${FormatUtils.inr(order.tipAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Pickup & Privacy-Safe Drop Summary
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Column {
                                val pickupLabel = pickupKm?.let { "$it km away" } ?: "PIN ${order.pinCode}"
                                Text("PICKUP • ${order.vendorName} ($pickupLabel)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "Store PIN ${order.pinCode} (${"%.4f".format(order.vendorLat)}, ${"%.4f".format(order.vendorLng)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = ZomatoEmerald, modifier = Modifier.size(18.dp))
                            Column {
                                Text("DROP AREA • PIN ${order.pinCode} (${order.distanceKm} km)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "Exact street address & phone unlock after Pickup for customer privacy.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$itemCount ${if (itemCount == 1) "item" else "items"}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text("Prep: ${order.status} • ETA ~${GeoUtils.estimateEtaMinutes(totalKm)} min", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (codBlocked) {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "COD Float limit reached — settle collected cash with Admin before accepting COD orders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (showDeclineReasons) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Quick Decline Reason:", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Too far", "Low payout", "Vehicle issue", "Break time").forEach { reason ->
                                FilterChip(
                                    selected = selectedReason == reason,
                                    onClick = { selectedReason = reason },
                                    label = { Text(reason) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                OrderAlertRinger.stopRinging()
                                onDecline(selectedReason)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("confirm_decline_order_button")
                        ) {
                            Text("Confirm Decline ($selectedReason)")
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (!showDeclineReasons) {
                                ringMuted = true
                                showDeclineReasons = true
                            } else {
                                OrderAlertRinger.stopRinging()
                                onDecline(selectedReason)
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).height(50.dp).testTag("incoming_reject_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (showDeclineReasons) "Decline" else "Reject")
                    }
                    Button(
                        onClick = {
                            OrderAlertRinger.stopRinging()
                            onAccept()
                        },
                        enabled = !codBlocked,
                        colors = ButtonDefaults.buttonColors(containerColor = ZomatoEmerald),
                        modifier = Modifier.weight(1.4f).height(50.dp).testTag("incoming_accept_button")
                    ) {
                        Icon(Icons.Rounded.DeliveryDining, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Accept Order", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OtpVerificationDialog(
    order: Order,
    onDismiss: () -> Unit,
    onVerifyAndDeliver: (otp: String, waitingMinutes: Int) -> Unit
) {
    var otpInput by remember(order.id) { mutableStateOf("") }
    var waitMinInput by remember(order.id) { mutableStateOf("0") }
    var localError by remember(order.id) { mutableStateOf<String?>(null) }
    val snap = order.partnerPayoutSnapshot

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = ZomatoEmerald)
                Text("Customer Delivery OTP")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Ask ${order.customerName} for their 4-digit delivery OTP shown in Track Orders to complete Order #${order.id.takeLast(6)}.",
                    style = MaterialTheme.typography.bodySmall
                )
                if (order.paymentMethod == "COD") {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Collect Cash: ${FormatUtils.inr(order.totalAmount)} before confirming.",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = otpInput,
                    onValueChange = { raw ->
                        localError = null
                        val digits = raw.filter(Char::isDigit).take(4)
                        otpInput = digits
                    },
                    label = { Text("Enter 4-digit OTP") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("partner_otp_input")
                )
                if (snap == null || snap.waitingPayEnabled) {
                    val grace = snap?.waitingGraceMinutes ?: 5
                    OutlinedTextField(
                        value = waitMinInput,
                        onValueChange = { raw -> waitMinInput = raw.filter(Char::isDigit).take(3) },
                        label = { Text("Shop Wait Time (min, $grace min grace)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("partner_wait_minutes_input")
                    )
                }
                if (!localError.isNullOrBlank()) {
                    Text(localError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (order.deliveryOtp.isNotBlank() && otpInput.trim() != order.deliveryOtp.trim()) {
                        localError = "Incorrect OTP. Please confirm the 4-digit code with the customer."
                    } else if (order.deliveryOtp.isNotBlank() && otpInput.trim().length < 4) {
                        localError = "Enter all 4 digits."
                    } else {
                        val waitMin = (waitMinInput.toIntOrNull() ?: 0).coerceIn(0, 240)
                        onVerifyAndDeliver(otpInput.trim(), waitMin)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ZomatoEmerald),
                modifier = Modifier.testTag("confirm_otp_deliver_button")
            ) {
                Text("Verify OTP & Deliver")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PartnerProfileScreenTab(
    vm: EmoKartViewModel,
    account: Account,
    legalSettings: LegalSettings,
    googleMapsApiKey: String,
    deliveredEarnings: Double,
    tipsEarned: Double,
    onOpenEarningsTab: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tracker = remember(context) { LocationTracker(context) }
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()

    var fullName by remember(account.id) { mutableStateOf(account.fullName) }
    var phone by remember(account.id) { mutableStateOf(account.phone) }
    var pinCode by remember(account.id) { mutableStateOf(account.pinCode) }
    var lastAutoPin by remember(account.id) { mutableStateOf(account.pinCode) }
    var address by remember(account.id) { mutableStateOf(account.address ?: "") }
    var vehicleType by remember(account.id) { mutableStateOf(account.vehicleType ?: "Bike") }
    var vehicleNumber by remember(account.id) { mutableStateOf(account.vehicleNumber ?: "") }
    var photoData by remember(account.id) { mutableStateOf(account.photoData) }
    var payoutUpiOrBank by remember(account.id) { mutableStateOf(account.payoutUpiOrBank ?: "") }
    var preferredZonePin by remember(account.id) { mutableStateOf(account.preferredZonePin ?: account.pinCode) }
    var shiftPreference by remember(account.id) { mutableStateOf(account.shiftPreference ?: "Flexible") }
    var preferredNavApp by remember(account.id) { mutableStateOf(account.preferredNavApp ?: "Google Maps") }
    var notificationsEnabled by remember(account.id) { mutableStateOf(account.notificationsEnabled) }
    var emergencyContact by remember(account.id) { mutableStateOf(account.emergencyContact ?: "112") }
    var confirmDelete by remember { mutableStateOf(false) }
    var showGpsRationale by remember { mutableStateOf(false) }
    var legalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            photoData = ImageUtils.encodeUriToBase64(context, uri)
        }
    }

    LaunchedEffect(pinCode) {
        if (pinCode.length == 6 && pinCode.all(Char::isDigit) && pinCode != lastAutoPin) {
            tracker.lookupLocationFromPin(pinCode)
                .onSuccess { loc ->
                    lastAutoPin = loc.pinCode
                    address = loc.fullAddress
                    vm.applyDetectedLocation(loc)
                }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            scope.launch {
                tracker.detectCurrentLocation().onSuccess { loc ->
                    if (loc.pinCode.length == 6 && loc.pinCode.all(Char::isDigit)) {
                        lastAutoPin = loc.pinCode
                        pinCode = loc.pinCode
                    }
                    address = loc.fullAddress
                    vm.applyDetectedLocation(loc)
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(2.dp, if (account.online == true) ZomatoEmerald else MaterialTheme.colorScheme.outline, CircleShape)
                            .clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = remember(photoData) { ImageUtils.decodeBase64ToImageBitmap(photoData) }
                        if (bmp != null) {
                            Image(bmp, contentDescription = account.fullName, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Icon(Icons.Rounded.Person, contentDescription = "Rider photo", modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.align(Alignment.BottomEnd).size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = "Upload photo", tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(account.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (account.approved) {
                                Icon(Icons.Rounded.Verified, contentDescription = "Verified Partner", tint = ZomatoEmerald, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            "Rider ID: #${account.id.takeLast(6).uppercase()} • @${account.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = ZomatoEmerald.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = ZomatoEmerald, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("${"%.1f".format(account.rating)}★", style = MaterialTheme.typography.labelMedium, color = ZomatoEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                color = if (account.online == true) ZomatoEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    if (account.online == true) "ONLINE" else "OFFLINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (account.online == true) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Day Mode / Night Mode / System Default Theme Selector
        item {
            ThemeSelectorCard(
                selectedMode = themeMode,
                onSelectMode = { vm.setThemeMode(it) }
            )
        }

        // 2. Performance & Earnings Snapshot
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Performance & Earnings Snapshot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("${account.totalDeliveries}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("Deliveries", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("${account.acceptanceRate.toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("Acceptance", style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text("${account.onTimeRate.toInt()}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                            Text("On-Time", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Delivered Earnings: ${FormatUtils.inr(deliveredEarnings)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Tips: ${FormatUtils.inr(tipsEarned)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onOpenEarningsTab,
                        modifier = Modifier.fillMaxWidth().testTag("profile_view_earnings_button")
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("View Earnings, Payouts & Tips")
                    }
                }
            }
        }

        // 3. Vehicle & KYC Details
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Vehicle & KYC Verification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KycStatusBadge(label = "Govt ID", verified = account.kycIdVerified)
                        KycStatusBadge(label = "Driving License", verified = account.kycLicenseVerified)
                        KycStatusBadge(label = "Bank / Payout", verified = account.kycBankVerified)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = vehicleType,
                            onValueChange = { vehicleType = it },
                            label = { Text("Vehicle Type") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = vehicleNumber,
                            onValueChange = { vehicleNumber = it.uppercase() },
                            label = { Text("Reg. Number") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = payoutUpiOrBank,
                        onValueChange = { payoutUpiOrBank = it },
                        label = { Text("Payout UPI ID / Bank Account") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 4. Shift, Zone, GPS & Navigation Preferences
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Shift & Zone Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Indian WhatsApp Number (+91)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pinCode,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinCode = it },
                            label = { Text("Active PIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = preferredZonePin,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) preferredZonePin = it },
                            label = { Text("Preferred Zone PIN") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                if (tracker.hasLocationPermission()) {
                                    scope.launch {
                                        tracker.detectCurrentLocation().onSuccess { loc ->
                                            if (loc.pinCode.length == 6 && loc.pinCode.all(Char::isDigit)) {
                                                lastAutoPin = loc.pinCode
                                                pinCode = loc.pinCode
                                            }
                                            address = loc.fullAddress
                                            vm.applyDetectedLocation(loc)
                                        }
                                    }
                                } else showGpsRationale = true
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = "Detect GPS Location", modifier = Modifier.size(18.dp))
                        }
                    }
                    GoogleAddressAutocompleteField(
                        value = address,
                        onValueChange = { address = it },
                        googleMapsApiKey = googleMapsApiKey,
                        label = "Rider Base Address (Google suggestions)",
                        onSuggestionSelected = { resolved ->
                            if (resolved.pinCode.length == 6 && resolved.pinCode.all(Char::isDigit)) {
                                lastAutoPin = resolved.pinCode
                                pinCode = resolved.pinCode
                            }
                            address = resolved.fullAddress
                            vm.applyDetectedLocation(resolved)
                        },
                        testTag = "partner_address_autocomplete"
                    )
                    Text("Shift Availability:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Morning", "Evening", "Night", "Flexible").forEach { s ->
                            FilterChip(selected = shiftPreference == s, onClick = { shiftPreference = s }, label = { Text(s) })
                        }
                    }
                    Text("Preferred Navigation App:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Google Maps", "Waze", "In-App Tracker").forEach { nav ->
                            FilterChip(
                                selected = preferredNavApp == nav,
                                onClick = { preferredNavApp = nav },
                                leadingIcon = { Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                label = { Text(nav) }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Order Sound & Vibration Alerts", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
                    }
                    OutlinedTextField(
                        value = emergencyContact,
                        onValueChange = { emergencyContact = it },
                        label = { Text("Emergency / SOS Contact") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            vm.updatePartnerFullProfile(
                                fullName = fullName,
                                phone = phone,
                                pinCode = pinCode,
                                address = address,
                                vehicleType = vehicleType,
                                vehicleNumber = vehicleNumber,
                                photoData = photoData,
                                payoutUpiOrBank = payoutUpiOrBank,
                                preferredZonePin = preferredZonePin,
                                shiftPreference = shiftPreference,
                                preferredNavApp = preferredNavApp,
                                notificationsEnabled = notificationsEnabled,
                                emergencyContact = emergencyContact
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("partner_save_profile_button")
                    ) { Text("Save Profile & Preferences") }
                }
            }
        }

        // 5. Support & Account Actions
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Support & Account Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Help & Rider Support Center")
                    }
                    OutlinedButton(
                        onClick = {
                            val dialNum = emergencyContact.ifBlank { "112" }
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$dialNum".toUri()))
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhoneInTalk, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Emergency / Safety SOS (${emergencyContact.ifBlank { "112" }})")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { legalDialog = "Partner Terms & Policies" to legalSettings.termsAndConditions }) {
                            Icon(Icons.Rounded.Policy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Terms & Policies")
                        }
                        TextButton(onClick = { legalDialog = "Privacy Policy" to legalSettings.privacyPolicy }) {
                            Text("Privacy")
                        }
                    }
                    HorizontalDivider()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.logoutRoleSession() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Logout")
                        }
                        Button(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete Account")
                        }
                    }
                }
            }
        }
    }

    if (showGpsRationale) {
        AlertDialog(
            onDismissRequest = { showGpsRationale = false },
            icon = {
                Icon(
                    Icons.Rounded.GpsFixed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Use Location for Rider Base Address?") },
            text = {
                Text(
                    "Aaharee uses your foreground location when you tap GPS to fill your 6-digit PIN code and base delivery zone. You can also enter your PIN and address manually."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGpsRationale = false
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showGpsRationale = false }) { Text("Enter Manually") }
            }
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Account & Data?") },
            text = {
                Text(
                    "Confirming submits permanent account deletion for @${account.username} and immediately signs you out.\n\n" +
                        "Data deleted: your rider profile, phone/WhatsApp number, vehicle info, emergency contact, payout details, and active session.\n\n" +
                        "Note: Completed payout ledger records may be retained strictly as required by applicable tax or financial regulations."
                )
            },
            confirmButton = {
                Button(onClick = { confirmDelete = false; vm.requestDeleteProfile() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("Delete Account") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } }
        )
    }

    legalDialog?.let { (t, b) ->
        LegalDocumentDialog(title = t, body = b, onDismiss = { legalDialog = null })
    }
}

@Composable
private fun KycStatusBadge(label: String, verified: Boolean) {
    val color = if (verified) ZomatoEmerald else MaterialTheme.colorScheme.tertiary
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                if (verified) Icons.Rounded.CheckCircle else Icons.Rounded.Pending,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                "$label: ${if (verified) "Verified" else "Pending"}",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
